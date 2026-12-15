# [ADR-S13-003] Tích Hợp Liên Plugin, Form Động & Ủy Quyền In/Email (`plugins/inventory`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | ADR-S13-003 / Architecture Decision Record (Bước 05) / Sprint 13 |
| Trạng thái / phiên bản / cập nhật | Draft — In Review (`Self-reviewed`; chờ PM/khách hàng) / 0.1 / 2026-12-15 |
| Owner / reviewer | Solution Architect (`sdlc-architect`) / Self-reviewed (gate độc lập `Pending`) |
| Đầu vào | [SOL-S13-001](./01_SOL-S13-001_inventory_solution.md) 0.1 · [CONF-S13-001](../04_confirmation/01_CONF-S13-001_sprint_13_scope_and_ac.md) 1.0 (`Q8`,`Q12`,`Q13`,`AC-16`,`AC-17`,`AC-21`,`AC-22`,`AC-23`) · [ANL-S13-001](../02_analysis/01_ANL-S13-001_inventory_workflows.md) 0.6 (`BR-W15`,`W18`,`W19`) · repo `plugins/sdk/src/main/proto/cross_plugin_v1.proto`, `plugins/document-template/plugin.json` (slot `core.document.print-actions`, `op-doctpl-output-drawer`) |
| Đọc trước / đọc tiếp | ADR-S13-001, ADR-S13-002 / [DES-ARCH-S13-001](../06_designs/architecture/01_DES-ARCH-S13-001_inventory_architecture.md), [DES-API-S13-001](../06_designs/api/01_DES-API-S13-001_inventory_api.md), [DES-UI-S13-001](../06_designs/ui/01_DES-UI-S13-001_inventory_ui.md) |

---

## 1. Bối cảnh

`Q8` chốt dùng `workflow` + `in-app-notification`; `Q12` chốt dùng `plugins/form` (32 loại trường, `GRID`, `SIGNATURE`) kế thừa 3 tầng; `Q13` chốt ủy quyền toàn bộ in/PDF/email cho `document-template` (S16, làm trước). `AGENTS.md` #24 cấm REST mang dữ liệu liên plugin. Cần một cơ chế tích hợp vừa type-safe vừa không tạo phụ thuộc ngược.

## 2. Quyết Định

### D3.1 — Ma trận cơ chế (không có REST dữ liệu)

| Hướng | Plugin | Cơ chế | Hợp đồng cụ thể |
| :--- | :--- | :--- | :--- |
| inventory → core | Core | mTLS service token + `TenantContext` | `X-Plugin-Key=inventory`, `x-openerp-tenant-id` do Core mint |
| inventory ← `organization`/`catalog`/`employee`/`form`/`workflow` | read | DB view `api_*_v` do Core sở hữu (`security_barrier=true`), khai báo `cross_plugin_reads`; hoặc gRPC `PluginCrossPluginDataService.GetEmployeeAssignment/GetFormResponse` | fields typed, `pageThrough` exhaustion |
| inventory → `workflow` | lệnh | gRPC `WorkflowCommandService.CreateInstance`, `WorkflowCommandService.Act` (APPROVE/REJECT/DELEGATE/CLAIM), `WorkflowQueryService.GetInstance` | `definition_key`, `business_key=INV-<voucherNo>`, `initiated_by=userId`; callback Kafka `WorkflowInstanceCompleted` |
| inventory → `in-app-notification` | event | Kafka `EventDeliveryEnvelope` + `inventory_outbox`: `inventory.low_stock`, `inventory.lot_near_expiry`, `inventory.transit_stale` | `event_id`, `idempotency_key`, `tenant_id` từ outbox, DLQ + retry |
| plugin ngoài → inventory (giữ hàng/xuất) | lệnh | gRPC `CrossPluginCommandService.Dispatch` (typed `RecordRef.typed_dto`), receiver authorize từ mTLS metadata | `target_plugin=inventory`, `target_entity=StockReservation|InventoryVoucher`, `idempotency_key` |
| inventory → `document-template` (S16) | in/email | **Không gọi REST dữ liệu.** Phát event `inventory.voucher.posted` → S16 consume → render; UI nhúng component `op-doctpl-output-drawer` qua slot `core.document.print-actions`, route `?drawer=doc-output&templateId=...&format=...` | merge fields = core fields + `custom_fields_data` + `form_version`; `watermark` khi `DRAFT/REVERSED`; **không truyền `system_qty`/`variance` khi Blind Count** (`BR-W09`, `BR-W19`) |

> HTTP điều khiển thuần túy (health, backup control-plane, cấp/xoay credential) nằm trong allowlist riêng, **không** mang payload nghiệp vụ. Không dựng lại REST proxy. Rollback dùng gateway mode + feature flag.

### D3.2 — Form động 3 tầng (`plugins/form`)

- Resolve theo `(branch_id / warehouse_id) → tenant_id → System Default`; lưu `form_key`, `form_version`, `custom_fields_data JSONB` trên `inventory_vouchers`, `skus`, `warehouses`, `stocktake_sessions`; component fields lõi `sku_id/warehouse_id/bin_id/qty/uom_id/lot/serial` `system_locked=true` (không cho xóa/đổi kiểu).
- Chứng từ cũ mở lại đúng `form_version` qua `inventory_form_snapshots` (schema + data snapshot). custom field dùng được làm biến điều kiện `workflow` và cột lọc Sticky Table.
- Mức Sprint 13: P0 lưu cột + khóa core fields; P1 resolve thật qua `plugins/form` (xem SOL §6.2).

### D3.3 — SoD & lưu vết 4 tầng

- `SodGuard` kiểm tra `actor_id` từ `TenantContext.userId()` (JWT), so với creator/counter/approver: `maker == approver` → `403 SOD_VIOLATION`; `ALLOW_NEGATIVE` / `Period Unlock` → Maker-Checker 2 mắt.
- 4 tầng: (1) `approval_history` (SUBMIT/APPROVE/REJECT/DELEGATE/ESCALATE từ `workflow`), (2) `inventory_audit_logs` (before/after snapshot + reason khi đổi policy Kho/SKU/Lot QC), (3) `inventory_lineage` (source ref → reservation → voucher → ledger → reversal), (4) `stock_ledger_entries` append-only + `period_locks`. Hiển thị trong Stacked Drawer `?drawer=audit&auditTab=approval|diff|lineage`.

### D3.4 — Fail-closed & idempotency

- Mọi gRPC: tenant từ metadata đã xác thực, service token bắt buộc; thiếu → `UNAUTHENTICATED`/`PERMISSION_DENIED`, không có transport-only bypass (theo `GrpcCallerMetadata` của `document-template`).
- Kafka consumer: `inventory_inbox` unique `(tenant_id, event_id, idempotency_key)`; duplicate = ack `DISPATCH_ACK_DUPLICATE`, không apply lại. Partition >= consumer mục tiêu; DLQ + replay có audit.
- PageThrough cho mọi nạp danh mục/đối tượng từ plugin khác; `size` động, không fix cứng.

## 3. Lý Do (nguồn)

- `Q8/Q12/Q13` trong CONF (chốt theo đề xuất BA), `BR-W15/W18/W19`, `ANL` Luồng 8/9/9.3, `BENCH-S13-001` `L10`.
- `agent_architect.md` §2.7 (ZERO REST, gRPC/outbox, read view), `AGENTS.md` #24/#25/#26/#35.

## 4. Hệ Quả & Kiểm Chứng

- P0 vẫn chạy độc lập nếu workflow/form/doc-template chưa sẵn: phát event + lưu snapshot + dựng điểm nối UI, không fake Done.
- Kiểm chứng: `AC-16` (sự kiện phát ra), `AC-17` (workflow callback), `AC-21` (`SOD_VIOLATION`, 4 tầng), `AC-22` (resolve 3 tầng, core fields khóa, mở lại form_version), `AC-23` (watermark, ẩn blind qty, batch print, email NCC — qua S16). Chi tiết tại TRACE.

## 5. Điều Kiện Lỗi / Rỗng / Quyền

- Workflow unavailable → voucher ở `PENDING_APPROVAL`, không tự post; error `ERR_WORKFLOW_UNAVAILABLE` 503 + `params.retry_after`.
- Form response rỗng/mất `form_version` → dùng System Default, ghi warning code (không văn bản hardcode), vẫn cho nhập core fields.
- Doc-template chưa GA → nút `?drawer=doc-output` disabled kèm tooltip i18n `inventory.doc.unavailable`, không tự render PDF nội bộ.
- Blind Count → merge fields sang S16 **không có** `system_qty`/`variance` (kiểm tra unit test ở P1).

## 6. Trạng Thái Review

`Self-reviewed` bởi Solution Architect. Reviewer độc lập/khách hàng chưa có — gate `Pending`. Không tự đánh `Approved`.
