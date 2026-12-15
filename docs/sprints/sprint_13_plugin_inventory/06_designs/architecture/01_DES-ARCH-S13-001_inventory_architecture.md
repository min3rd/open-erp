# [DES-ARCH-S13-001] Kiến Trúc & Luồng Tích Hợp `plugins/inventory`

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | DES-ARCH-S13-001 / Thiết kế Kiến trúc (Bước 06) / Sprint 13 |
| Trạng thái / phiên bản / cập nhật | Design Ready — In Review (`Self-reviewed`; chờ PM/khách hàng) / 0.1 / 2026-12-15 |
| Owner / reviewer | Solution Architect (`sdlc-architect`) / Self-reviewed (gate độc lập `Pending`) |
| Đầu vào | [SOL-S13-001](../../05_solutions/01_SOL-S13-001_inventory_solution.md) 0.1 · [ADR-S13-001](../../05_solutions/02_ADR-S13-001_tenant_and_plugin_boundary.md) 0.1 · [ADR-S13-002](../../05_solutions/03_ADR-S13-002_ledger_and_concurrency.md) 0.1 · [ADR-S13-003](../../05_solutions/04_ADR-S13-003_cross_plugin_and_printing.md) 0.1 · [CONF-S13-001](../../04_confirmation/01_CONF-S13-001_sprint_13_scope_and_ac.md) 1.0 · repo pattern `plugins/catalog`, `plugins/document-template`, `plugins/sdk` |
| Đọc trước / đọc tiếp | ADR-S13-001..003 / [DES-DB-S13-001](../db/01_DES-DB-S13-001_inventory_schema.md), [DES-API-S13-001](../api/01_DES-API-S13-001_inventory_api.md), [DES-UI-S13-001](../ui/01_DES-UI-S13-001_inventory_ui.md) |

---

## 1. Ranh Giới Core vs Plugin

| Lớp | Thành phần | Trách nhiệm | Không làm |
| :--- | :--- | :--- | :--- |
| **Core** | IAM/Auth, Account, RBAC, Data-scope (`warehouse_ids` qua scope projection), Entity Registry, Plugin Manager, `PluginRuntimeGatewayResource`, Core-owned read views `api_*_v`/`core_read.*`, Kafka broker, mTLS service token | Xác thực `tenant_id/user_id/permissions`, mount Web component, grant read view có audit | Đụng bảng stock, tính tồn, lập phiếu kho |
| **Plugin `inventory`** | Quarkus backend (`pu-inventory`), Web component `op-inventory-app`, Mobile screens, schema `tenant_<8hex>_inventory`, Kafka producer/consumer, gRPC receiver | Toàn bộ nghiệp vụ kho + master data + ledger + report | Định nghĩa user/tenant/role, gọi REST dữ liệu plugin khác, DDL runtime |
| **Plugin khác** | `organization`, `catalog`, `employee`, `form`, `workflow`, `in-app-notification`, `document-template` (S16) | Cung cấp read view / gRPC / event / slot in | Bị inventory gọi REST mang dữ liệu |

Luồng HTTP của người dùng luôn đi **Core Gateway** `/api/v1/plugins/runtime/inventory/api/v1/inventory/...`, JWT Bearer; Gateway ép `X-Tenant-Id` từ token đã xác thực. Frontend inventory **chỉ** gọi Backend inventory qua `ApiService` (@shared), không fetch()/gọi chéo plugin.

## 2. Sơ Đồ Thành Phần (component map)

```mermaid
flowchart TB
    subgraph Shell[Core Shell - Web/Mobile]
      GW[PluginRuntimeGatewayResource<br/>JWT + tenant guard]
      REG[Entity Registry + Plugin Manager]
      SLOT[core.document.print-actions slot]
    end
    subgraph Inv[plugins/inventory]
      UI[op-inventory-app Web + Ionic screens]
      RES[Resources @RequirePermission]
      GUARD[InventoryPermissionGuard + SodGuard]
      POST[InventoryPostingService - transaction]
      CORE[Domain: Reservation/Inbound/Outbound/<br/>Transfer/Stocktake/Reversal/PeriodLock/Costing]
      REPO[Typed Panache Repos pu-inventory]
      GRPC[gRPC receivers - CrossPluginCommandService.Dispatch]
      OUT[InventoryOutbox/Inbox + Kafka publisher]
    end
    subgraph Ext[External plugins - no REST data]
      CAT[catalog read views api_catalog_*_v]
      ORG[organization api_org_*_v]
      EMP[employee gRPC/ api_employee_profile_v]
      WF[workflow gRPC + WorkflowInstanceCompleted]
      FORM[form api_form_response_v / GetFormResponse]
      NOTI[in-app-notification Kafka]
      DOC[document-template op-doctpl-output-drawer + Kafka]
    end
    UI --> GW --> RES --> GUARD --> CORE --> POST --> REPO
    CORE --> OUT --> NOTI
    CORE --> OUT --> DOC
    CORE --> GRPC
    GRPC -.->|mTLS Dispatch| EXT
    CORE -.->|read view| CAT
    CORE -.->|read view| ORG
    CORE -.->|gRPC| EMP
    CORE -.->|gRPC| WF
    CORE -.->|gRPC/read view| FORM
    SLOT --> DOC
    REG -.-> REPO
```

## 3. Luồng Tích Hợp (sequence) — ZERO REST cho dữ liệu

### 3.1. Giữ hàng có concurrency (AC-06/AC-07) — sequence

```mermaid
sequenceDiagram
    participant C as Requester(Web/plugin qua gRPC)
    participant R as InventoryResource / gRPC Dispatch
    participant G as InventoryPermissionGuard + SodGuard
    participant S as InventoryPostingService
    participant DB as PostgreSQL(pu-inventory) FOR UPDATE
    participant RD as Redis lock
    participant OB as Outbox/Kafka
    C->>R: ReserveStock(sku, qty, warehouse, reference_*, idempotency_key)
    R->>G: context().tenantId() + warehouse scope + permission
    G-->>R: OK (fail-closed nếu thiếu)
    R->>RD: SET NX PX inv:{tenant}:{wh}:{sku}
    R->>DB: SELECT stock_balances FOR UPDATE (order wh,sku,lot)
    DB-->>R: on_hand, reserved, available
    alt available >= qty
      R->>DB: INSERT reservation(ACTIVE) + UPDATE balance(reserved+, available-)
      R->>OB: inventory.reservation.created (idempotency_key)
      R-->>C: 200 Single INV_RESERVATION_CREATED
    else available < qty
      R-->>C: 422 ERR_INSUFFICIENT_AVAILABLE_STOCK (params: available, requested)
    end
    Note over S,DB: cùng transaction; Redis timeout -> 503 INV_LOCK_UNAVAILABLE
    Note over OB: hold_expires_at quá hạn -> scheduler release -> inventory.reservation.released
```

### 3.2. Nhập kho + QC + Backorder (AC-05) — data flow

1. `POST /receipts` → `inventory_vouchers(DRAFT)` + lines (`expected_qty`, `uom_id`, `lot/serial`). Trả Single `INV_RECEIPT_CREATED`.
2. (P1) Nếu bật workflow → gRPC `WorkflowCommandService.CreateInstance` → voucher `PENDING_APPROVAL`; callback `WorkflowInstanceCompleted` → `READY_TO_RECEIVE`.
3. `POST /receipts/{id}/receive` (Mobile quét) → `actual_qty`, lot/serial, QC: nếu `require_qc` → `QUARANTINE` (`available=0`, `incoming` giảm), chờ QC split; Pass → `on_hand/available` tăng, Fail → kho lỗi.
4. Nếu `actual < expected` + chọn `BACKORDER` → `InventoryPostingService.post` phần thực nhận (`POSTED`) + sinh voucher `PURCHASE_IN` mới `parent_voucher_id` cho phần thiếu (`BACKORDER`). Nếu `COMPLETE_SHORT` → chốt phần nhận, không backorder.
5. Mỗi bước ghi `stock_ledger_entries`, `stock_balances`, `inventory_lineage`, `inventory_outbox`, `inventory_audit_logs`.

### 3.3. Chuyển kho 2 bước (AC-10) — state/ledger conservation

| Bước | Trạng thái voucher | Ledger & balance | Bảo toàn |
| :--- | :--- | :--- | :--- |
| Xuất chuyển (source) | `READY_TO_DISPATCH → IN_TRANSIT` | source `on_hand -= q`; target `in_transit += q` | `Δon_hand_source + Δin_transit_target = 0` |
| Nhận đủ (target) | `IN_TRANSIT → COMPLETED` | target `in_transit -= q`; target `on_hand += q` | `in_transit = 0` |
| Nhận thiếu/hỏng | `IN_TRANSIT → RECEIVED_WITH_DISCREPANCY → COMPLETED` | nhận tốt `on_hand += received`; phần lệch ghi `transfer_discrepancies` + `DISPOSAL_OUT/ADJUST` | `in_transit = 0` sạch |

### 3.4. Kiểm kê & Blind Count (AC-11)

`POST /stocktakes` → snapshot `system_qty` từ `stock_balances.on_hand` tại `snapshot_at` (lưu trong `stocktake_lines.system_qty`), `blind_count` flag. `GET /stocktakes/{id}/lines` trả DTO **bỏ hẳn field** `system_qty`/`variance` khi `blind_count=true` và session `COUNTING`. Nhiều counter cộng dồn (`counted_qty`, `counter_ids`). Chốt → `REVIEWING` → (P1 workflow) → sinh `STOCKTAKE_GAIN`/`STOCKTAKE_LOSS` qua `InventoryPostingService`.

### 3.5. Đảo & khóa kỳ (AC-12/AC-13)

`POST /vouchers/{id}/reverse` → kiểm tra `posting_at > closed_until`, running balance không âm, `maker != checker` → tạo `REVERSAL` voucher + ledger dấu ngược. `POST /period-locks` → `period_locks` row; mọi post/reverse sau đó có `posting_at <= closed_until` → `ERR_PERIOD_CLOSED`.

### 3.6. In/email & notification (AC-16/AC-23 — P1)

`InventoryPostingService` phát `inventory.voucher.posted` vào outbox → Kafka → `in-app-notification` (cảnh báo) và `document-template` (render). UI mở `?drawer=doc-output` → mount `op-doctpl-output-drawer` (S16) qua slot; payload merge core + `custom_fields_data` + `form_version`; watermark DRAFT/REVERSED; blind count không truyền `system_qty`. **Không có bước HTTP mang dữ liệu giữa hai plugin.**

## 4. Entity Registry — đăng ký đầy đủ

Mọi entity dùng `@RegisterEntity(entityName, pluginId="inventory", table, schemaPattern="^tenant_[0-9a-f]{8}_inventory$", repositorySignature, fields)`. Danh sách 25 entity + bảng + repository cụ thể tại [DES-DB-S13-001](../db/01_DES-DB-S13-001_inventory_schema.md) §7. Không entity nào được định nghĩa mà thiếu đăng ký (AGENTS #6). Cross-plugin chỉ tham chiếu `public_fields` đã khai báo; read view do Core grant.

## 5. Tenant Isolation — chứng minh

| Bộ lọc | Điểm áp dụng | Nguồn giá trị |
| :--- | :--- | :--- |
| `tenant_id` | RLS mọi bảng + mọi repository query (Panache `find(...'tenantId', ctx)`) | `guard.context().tenantId()` (JWT) |
| `warehouse_ids` scope | `InventoryPermissionGuard.requireWarehouse(...)` trước mọi read/write | Core scope projection / `TenantContext.branchIds()` + mapping warehouse |
| Cache key | `TenantScopedCache` key `(tenant_id, ...)` | SDK cache invalidation event |
| Kafka/outbox/inbox | `tenant_id` + `idempotency_key` từ outbox, consumer re-auth metadata | Outbox đã xác thực, không tin payload |
| gRPC | `x-openerp-tenant-id`, `x-openerp-plugin-key`, mTLS service token | Core mint, receiver `GrpcCallerMetadata` |
| Platform admin | scope riêng, audit riêng; **không** dùng scope platform để bỏ lọc tenant | `TenantContext.platform()` chỉ cho control-plane |

Kết luận: không có đường nào lấy `tenant_id` từ client; mọi truy vấn/mutation/cache/message đều gắn context đã xác thực; cross-tenant lookup = 0 (AC-01).

## 6. SoD & Lưu Vết 4 Tầng — sơ đồ

```mermaid
flowchart LR
  M[Maker - userId từ JWT] --> SOD[SodGuard: maker!=checker]
  SOD -->|vi pham| DENY[403 SOD_VIOLATION]
  SOD -->|hop le| WF[workflow DOA - gRPC]
  WF --> L1[(1 approval_history)]
  M -->|doi policy Kho/SKU/Lot| L2[(2 inventory_audit_logs<br/>before/after + reason)]
  WF --> L3[(3 inventory_lineage<br/>source->reservation->voucher->ledger->reversal)]
  WF --> L4[(4 stock_ledger_entries + period_locks)]
  L1 & L2 & L3 & L4 --> DRW[Stacked Drawer ?drawer=audit<br/>auditTab=approval|diff|lineage]
```

## 7. Read-after-write & Fail-closed

- Ghi luôn primary `pu-inventory`. Đọc danh sách tồn/ledger cho UI có thể dùng replica **chỉ khi** đo được lag <= ngưỡng và read-after-write đảm bảo; nếu lag/lỗi/không đo được → đọc primary hoặc trả `503 INV_REPLICA_LAG` — không âm thầm trả số cũ.
- App stateless theo request; pool `max_pool_size=5` theo `(tenant, plugin)`; Kafka partition >= consumer target; scheduled release/reservation expiry chạy single-leader (Redis lock) để không double-release.

## 8. Điểm Kiểm Chứng (QA)

| Hạng mục | Cách kiểm | AC |
| :--- | :--- | :--- |
| Ranh giới | Code review: 0 REST call plugin→plugin, 0 `tenant_id` từ body, 0 entity thiếu `@RegisterEntity` | AC-01, AC-02 |
| Luồng | IT trên PG/Redis thật: 10 request giữ hàng → 1 success; transfer conservation; reversal chặn âm | AC-06, AC-10, AC-12 |
| Tích hợp | gRPC Dispatch có mTLS; pageThrough > 250; outbox idempotent duplicate ack | AC-02, AC-17 |
| SoD/audit | `maker==checker` → `SOD_VIOLATION`; 4 tầng có bản ghi; Drawer 3 tab | AC-21 |
| Hiệu năng | Phép thử tải scale-out có evidence nhúng TR canonical | AC-20 |

## 9. Trạng Thái

`Self-reviewed`. Gate reviewer/khách hàng `Pending`. Blueprint là kiến trúc mục tiêu, không phải hệ thống đã chạy/đã kiểm chứng.
