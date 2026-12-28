# [DES-ARCH-S15-001] Thiết Kế Kiến Trúc Module, Ranh Giới In-Process & Luồng Tích Hợp (`purchasing`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `DES-ARCH-S15-001` / Thiết kế kiến trúc module / Sprint 15 (`sprint_15_plugin_purchasing`) |
| Trạng thái / phiên bản / cập nhật | Draft / Self-reviewed — Pending Owner Review / `0.2` / `2026-12-28` |
| Owner / reviewer | `sdlc-architect` (PM thực hiện tuần tự) / Self-reviewed; Pending Owner & Independent Review |
| Đầu vào | [SOL-S15-001](../../05_solutions/01_SOL-S15-001_purchasing_architecture_solution.md) (v0.1), [ANL-S15-001](../../02_analysis/01_ANL-S15-001_purchasing_supply_workflows.md) (v1.0), [CONF-S15-001](../../04_confirmation/01_CONF-S15-001_sprint_15_scope_and_ac.md) (v1.0) |
| Đọc trước / đọc tiếp | Đọc trước: [SOL-S15-001](../../05_solutions/01_SOL-S15-001_purchasing_architecture_solution.md) / Đọc tiếp: [DES-DB-S15-001](../db/01_DES-DB-S15-001_purchasing_database_design.md) → [DES-API-S15-001](../api/01_DES-API-S15-001_purchasing_api_design.md) → [DES-UI-S15-001](../ui/01_DES-UI-S15-001_purchasing_ui_ux.md) |

---

## 1. Đăng Ký Module (`ModuleRegistry`) & Kiến Trúc Gói

- **Module Key:** `ModuleKey.PURCHASING` (`"purchasing"`), Module thứ **12** in-process trong artifact Fast-JAR duy nhất.
- **Đường dẫn legacy:** `plugins/purchasing/` (Maven classifier `lib`, package `com.vn9melody.openerp.plugins.purchasing.*`).
- **Persistence Unit:** `@PersistenceUnit("pu-purchasing")`, schema `public`, role runtime `openerp_app` qua `TenantGucTransaction`.
- **Phụ thuộc module (`dependencies`):** `org-structure`, `catalog`, `employee`, `form`, `workflow`, `inventory`, `document-template`, `in-app-notification` (tích hợp mềm với `crm` cho luồng `BACK_TO_BACK`).
- **Nền tảng khai báo:**
  - `DESKTOP`: `/apps/purchasing/home`, API `/api/v1/purchasing/**` (16 màn hình đầy đủ).
  - `MOBILE`: `/apps/purchasing/mobile/*` (5 tác vụ tối giản: tạo `PR` nhanh, duyệt `PR/PO/Chọn thầu`, nghiệm thu `SES` kèm ảnh/chữ ký, tra cứu NCC/Scorecard, xem/chia sẻ PDF).
- **Trạng thái module tắt (`INACTIVE`):** ẩn khỏi `/api/v1/modules/ui-manifest` và thanh điều hướng; mọi API `/api/v1/purchasing/**` trả `403 MODULE_DISABLED_FOR_TENANT` (`params.module = "purchasing"`), giữ nguyên 100% dữ liệu trong `pur_*`.

```mermaid
flowchart TD
    UI["Web /modules/purchasing/main.js & Mobile Ionic"] --> API["/api/v1/purchasing/** (JAX-RS + DTO Record)"]
    API --> SVC["Purchasing Domain Services + PurSodGuard"]
    SVC --> REPO["Typed Panache Repositories (pu-purchasing, RLS)"]
    REPO --> PG[("PostgreSQL 16 (public.pur_*, RLS FORCE)")]
    SVC --> REDIS[("Redis 7 (Cache + Lock trợ giúp)")]
    SVC -->|"CDI api/ (in-process)"| CORE["Core APIs: IamDirectoryApi / ScopeProjection / TenantContext"]
    SVC -->|"CDI api/ (in-process)"| MODS["inventory / crm / form / workflow / document-template / catalog / org-structure / employee"]
    SVC -->|"ModuleEventPublisher"| OB[("module_outbox_events")]
    OB -->|"ModuleEventHandler (idempotent)"| HANDLERS["in-app-notification / purchasing consumers"]
```

### 1.1. Cấu trúc package nội bộ (Tuân thủ `ModuleBoundaryArchitectureTest`)
```text
com.vn9melody.openerp.plugins.purchasing
├── api/                 # CHỈ interface CDI, DTO record, enum, PurchasingErrorCode, PurchasingResponseKey
├── entity/              # @Entity @RegisterEntity(moduleKey = "purchasing", schema = "public")
├── repository/          # PanacheRepositoryBase (không SQL string builder, không Map)
├── service/             # Nghiệp vụ, PurSodGuard, ThreeWayMatchEngine, LandedCostCalculator, AuditWriter
├── resource/            # JAX-RS /api/v1/purchasing/** (chỉ trả 4 khuôn mẫu api_standards.md)
├── event/               # ModuleEventHandler (nghe inventory.voucher.posted, workflow.task.decided, doctpl.email.sent)
└── bootstrap/           # PurchasingModuleRegistrar, PurchasingRolePermissionSeeder, 6 seeders Lớp A/B (Catalog/Policy/Form/DocTpl/Workflow/DemoData)
```
- **Cấm tuyệt đối:** import `entity/`, `repository/`, `service/`, `resource/` của module khác; cấm gọi REST nội bộ, gRPC, Kafka, `/api/v1/internal/*`.

---

## 2. Danh Mục Sự Kiện Outbox (`module_outbox_events`) & Idempotency

| Event Type | Chiều | Nguồn / Đích | Payload tối thiểu (không PII thừa) | Khóa idempotent |
| :--- | :--- | :--- | :--- | :--- |
| `purchasing.approval.requested` | Publish | `purchasing` → `in-app-notification` | `{ tenantId, docType, docId, docCode, approverUserIds, amount }` | `pur-apr-req:<docType>:<docId>:<step>` |
| `purchasing.po.overdue` | Publish | `purchasing` (job định kỳ) → `in-app-notification` | `{ tenantId, poId, poCode, supplierId, expectedDate, daysOverdue }` | `pur-po-overdue:<poId>:<date>` |
| `purchasing.blanket.threshold` | Publish | `purchasing` → `in-app-notification` | `{ tenantId, blanketId, blanketCode, usedPercent, validTo }` | `pur-bpa-thr:<blanketId>:<tier>` |
| `purchasing.bill.due_soon` | Publish | `purchasing` (job định kỳ) → `in-app-notification` | `{ tenantId, billId, billNo, supplierId, dueDate, remainingAmount, earlyDiscountUntil }` | `pur-bill-due:<billId>:<date>` |
| `purchasing.kyc.expiring_soon` | Publish | `purchasing` (job định kỳ) → `in-app-notification` | `{ tenantId, supplierId, supplierCode, docType, docNumber, expiryDate, daysLeft }` | `pur-kyc-exp:<docId>:<date>` |
| `inventory.voucher.posted` | Subscribe | `inventory` → `purchasing` | `{ eventId, tenantId, voucherType, voucherId, referenceType, referenceId, lines[] }` (`PURCHASE_IN` + `SUPPLIER_RETURN`) | `eventId` (bảng inbox/unique) |
| `workflow.instance.decided` | Subscribe | `workflow` → `purchasing` | `{ eventId, tenantId, definitionKey, businessKey, decision, actorUserId, comment }` | `eventId` |
| `doctpl.email.sent` | Subscribe | `document-template` → `purchasing` | `{ eventId, tenantId, entityType, recordId, emailLogId, recipientCount, sentAt }` | `eventId` |

---

## 3. Chiến Lược Cache Redis & Khóa Đồng Thời

| Key Pattern | Dữ liệu | TTL | Xóa cache / Mục đích |
| :--- | :--- | :--- | :--- |
| `tenant:{tenantId}:purchasing:policy` | Cấu hình `pur_tenant_policies` | 15 phút | Xóa ngay khi `PUT /api/v1/purchasing/settings/policy` |
| `tenant:{tenantId}:purchasing:supplier:{id}:summary` | Tóm tắt tên/mã/trạng thái/Scorecard | 5 phút | Xóa khi cập nhật NCC, duyệt đổi STK, tính lại Scorecard |
| `tenant:{tenantId}:purchasing:scorecard:{supplierId}:{period}` | Điểm kỳ đánh giá | 10 phút | Xóa khi có sự kiện `GR/SES/Match` mới |

- **Lưu ý tính đúng đắn:** KHÔNG dùng Redis làm khóa duy nhất cho Ngân sách (`BR-P04`) hay Trần Hợp đồng khung (`BR-P06`). Nguồn chân lý chống vượt trần là **`SELECT ... FOR UPDATE`** trực tiếp trên bảng PostgreSQL trong cùng JTA transaction.

---

## 4. Biểu Đồ Tuần Tự Luồng Trọng Tâm (Sequence Diagrams)

### 4.1. Luồng Duyệt `PO`, Khóa Ngân Sách & Đồng Bộ Kho (`FL07-S02`)
```mermaid
sequenceDiagram
    autonumber
    actor Mgr as Quản lý mua hàng
    participant UI as Web /modules/purchasing
    participant API as PurchasingOrderResource
    participant SOD as PurSodGuard
    participant DB as PostgreSQL (RLS)
    participant INV as Inventory API (CDI)
    participant OB as module_outbox_events

    Mgr->>UI: Bấm "Phê duyệt" đơn PO
    UI->>API: POST /api/v1/purchasing/orders/{id}/approve
    API->>SOD: Kiểm tra approverUserId != creatorUserId & != prRequesterUserId
    SOD-->>API: Hợp lệ (sai -> 403 PURCHASING_SOD_VIOLATION)
    API->>DB: SELECT pur_department_budgets FOR UPDATE
    DB-->>API: remaining >= poTotal (sai -> 409 PURCHASING_BUDGET_EXCEEDED)
    API->>DB: Cộng Committed, ghi pur_budget_ledger, đổi PO = CONFIRMED, ghi Audit T1/T3
    alt PO có dòng STOCKABLE
        API->>INV: syncPurchaseIncoming(poId, lines) (module tắt -> 403 rollback)
        INV-->>API: incomingScheduleId
    end
    API->>OB: Publish purchasing.po.confirmed / notification
    API-->>UI: 200 OK (Single DTO)
```

### 4.2. Luồng Trả Hàng NCC & Tự Sinh `Debit Note` (`FL11-S01`–`FL11-S02`)
```mermaid
sequenceDiagram
    autonumber
    actor Buyer as Buyer / Thủ kho
    participant API as PurchaseReturnService
    participant INV as InventoryVoucherApi (CDI)
    participant OB as module_outbox_events
    participant AP as DebitNote & AP Ledger

    Buyer->>API: Gửi duyệt / gửi kho Purchase Return (kiểm SL <= đã nhận - đã trả)
    API->>INV: createSupplierReturn(referenceId=returnId, idempotencyKey)
    INV-->>API: voucherId (DRAFT / WAITING_WAREHOUSE)
    Note over API,AP: Chưa sinh Debit Note ở bước này
    INV->>OB: Publish inventory.voucher.posted (voucherType=SUPPLIER_RETURN)
    OB->>API: Dispatch PurchaseReturnEventHandler (idempotent theo eventId)
    API->>AP: Sinh Debit Note POSTED + ghi Nợ (-) pur_ap_ledger (hoặc Vendor Advance Balance)
```

---

## 5. Bảo Mật, Quan Sát & Danh Mục Entity Registry

- **Đăng ký Entity Registry:** toàn bộ **41 bảng `pur_*`** (xem [DES-DB-S15-001](../db/01_DES-DB-S15-001_purchasing_database_design.md)) gắn `@RegisterEntity(moduleKey = "purchasing", schema = "public", table = "pur_*")`.
- **Không lộ dữ liệu chéo:** không nhận `tenant_id` từ client payload/query; mọi truy vấn đi qua `TenantGucTransaction` dưới role `openerp_app`.
- **Chống PII trong log/outbox:** không ghi số tài khoản ngân hàng đầy đủ hoặc nội dung đính kèm vào outbox/application log; `pur_supplier_bank_accounts` che số tài khoản trên danh sách nếu thiếu quyền xem chi tiết.

---

## 6. Lịch Sử Phiên Bản

| Phiên bản | Ngày | Thay đổi | Người thực hiện / Trạng thái |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-28 | Khởi tạo kiến trúc module #12 in-process, outbox, cache và sequence diagrams | `sdlc-architect` (PM tuần tự) / Draft — Self-reviewed |
| 0.2 | 2026-12-28 | Đồng bộ `ANL-S15-001` v1.1: bổ sung 6 bootstrap seeders Lớp A/B, event `purchasing.kyc.expiring_soon`, cập nhật 41 bảng `pur_*` | `sdlc-architect` (PM tuần tự) / Draft — Self-reviewed |
