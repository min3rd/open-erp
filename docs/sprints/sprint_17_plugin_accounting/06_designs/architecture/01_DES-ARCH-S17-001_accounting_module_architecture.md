# [DES-ARCH-S17-001] Thiết Kế Kiến Trúc Module, Ranh Giới In-Process & Luồng Tích Hợp (`accounting`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `DES-ARCH-S17-001` / Thiết kế kiến trúc module / Sprint 17 (`sprint_17_plugin_accounting`) |
| Trạng thái / phiên bản / cập nhật | Draft / Self-reviewed — Pending Owner Review / `0.1` / `2026-12-28` |
| Owner / reviewer | `sdlc-architect` (PM thực hiện tuần tự) / Self-reviewed; Pending Owner & Independent Review |
| Đầu vào | [SOL-S17-001](../../05_solutions/01_SOL-S17-001_accounting_architecture_solution.md) (v0.1), [ANL-S17-001](../../02_analysis/01_ANL-S17-001_accounting_finance_workflows.md) (v1.0), [CONF-S17-001](../../04_confirmation/01_CONF-S17-001_sprint_17_scope_and_ac.md) (v1.0 + Delta v1.1) |
| Đọc trước / đọc tiếp | Đọc trước: [SOL-S17-001](../../05_solutions/01_SOL-S17-001_accounting_architecture_solution.md) / Đọc tiếp: [DES-DB-S17-001](../db/01_DES-DB-S17-001_accounting_database_design.md) -> [DES-API-S17-001](../api/01_DES-API-S17-001_accounting_api_design.md) -> [DES-UI-S17-001](../ui/01_DES-UI-S17-001_accounting_ui_ux.md) |

---

## 1. Đăng Ký Module (`ModuleRegistry`) & Cấu Trúc Gói

- **Module Key:** `ModuleKey.ACCOUNTING` (`"accounting"`), Module thứ **13** in-process trong artifact Fast-JAR duy nhất.
- **Đường dẫn legacy:** `plugins/accounting/` (Maven classifier `lib`, package `com.vn9melody.openerp.plugins.accounting.*`).
- **Persistence Unit:** `@PersistenceUnit("pu-accounting")`, schema `public`, **50 bảng `acc_*`**, role runtime `openerp_app` qua `TenantGucTransaction`.
- **Phụ thuộc module:** `org-structure`, `catalog`, `employee`, `form`, `workflow`, `document-template`, `in-app-notification` (tích hợp mềm qua outbox với `inventory`, `crm`, `purchasing`, `payroll`).
- **Nền tảng khai báo:**
  - `DESKTOP`: `/apps/accounting/home`, API `/api/v1/accounting/**` (đầy đủ 20 màn hình `SCR-S17-00..19`).
  - `MOBILE`: `/apps/accounting/mobile/*` (5 tác vụ tối giản tại `SCR-S17-19`: xem thanh khoản, tạo đề nghị/ảnh hóa đơn, duyệt nhanh `DOA`, thủ quỹ xuất quỹ + chữ ký, Action Sheet PDF).
- **Trạng thái module tắt (`INACTIVE`):** ẩn khỏi `/api/v1/modules/ui-manifest` và thanh điều hướng; mọi API `/api/v1/accounting/**` trả `403 MODULE_DISABLED_FOR_TENANT` (`params.module = "accounting"`), giữ nguyên 100% dữ liệu `acc_*`.

```mermaid
flowchart TD
    UI["Web /modules/accounting/main.js & Mobile Ionic"] --> API["/api/v1/accounting/** (JAX-RS + DTO Record)"]
    API --> SVC["Accounting Domain Services + AccSodGuard"]
    SVC --> REPO["Typed Panache Repositories (pu-accounting, RLS)"]
    REPO --> PG[("PostgreSQL 16 (public.acc_*, 50 bảng, RLS FORCE)")]
    SVC --> REDIS[("Redis 7 (Cache policy/COA/matrix/snapshot)")]
    SVC -->|"CDI api/ (in-process)"| CORE["Core APIs: IamDirectoryApi / ScopeProjection / TenantContext"]
    SVC -->|"CDI api/ (in-process)"| MODS["form / workflow / document-template / catalog / org-structure / employee"]
    SVC -->|"ModuleEventPublisher"| OB[("module_outbox_events")]
    OB -->|"ModuleEventHandler (acc_inbox_events idempotent)"| HANDLERS["in-app-notification / crm / purchasing / payroll"]
```

### 1.1. Cấu trúc package nội bộ (Tuân thủ `ModuleBoundaryArchitectureTest`)
```text
com.vn9melody.openerp.plugins.accounting
├── api/          # CHỈ interface CDI, DTO record, enum, AccountingErrorCode, AccountingResponseKey
├── entity/       # @Entity @RegisterEntity(moduleKey = "accounting", schema = "public")
├── repository/   # PanacheRepositoryBase (không SQL string builder, không Map)
├── service/      # Treasury, Advance, BankRecon, ArAp, AutoPostingEngine, Gl, Asset, Vat, Closing, FsEngine, Ipo, AccSodGuard, AuditWriter
├── resource/     # JAX-RS /api/v1/accounting/** (4 khuôn mẫu api_standards.md)
├── event/        # ModuleEventHandler (nghe crm/inventory/purchasing/payroll/workflow/doctpl)
└── bootstrap/    # AccountingModuleRegistrar, RolePermissionSeeder, 7 seeders Lớp A/B
```

---

## 2. Danh Mục Sự Kiện Outbox (`module_outbox_events`) & Idempotency

| Event Type | Chiều | Nguồn / Đích | Payload tối thiểu | Khóa idempotent |
| :--- | :--- | :--- | :--- | :--- |
| `accounting.approval.requested` | Publish | `accounting` -> `in-app-notification` | `{ tenantId, docType, docId, docCode, approverUserIds, amount }` | `acc-apr:<docType>:<docId>:<step>` |
| `accounting.advance.overdue` | Publish | `accounting` (job) -> `in-app-notification` | `{ tenantId, advanceId, advanceCode, employeeId, daysOverdue, openAmount }` | `acc-adv-od:<advanceId>:<date>` |
| `accounting.ar_ap.due_soon` | Publish | `accounting` (job) -> `in-app-notification` | `{ tenantId, itemType, itemId, partnerId, dueDate, openAmount }` | `acc-due:<itemId>:<date>` |
| `accounting.disclosure.due_soon` | Publish | `accounting` (job) -> `in-app-notification` | `{ tenantId, filingId, periodKey, dueDate, triggerReasons }` | `acc-tt96:<filingId>:<date>` |
| `accounting.ar.payment_allocated` | Publish | `accounting` -> `crm` (`PROPOSED`) | `{ tenantId, invoiceRefId, allocatedAmount, remainingAmount, status }` | `acc-ar-alloc:<allocId>` |
| `accounting.ap.payment_executed` | Publish | `accounting` -> `purchasing` (`PROPOSED`) | `{ tenantId, billRefId, paidAmount, remainingAmount, status }` | `acc-ap-pay:<allocId>` |
| `accounting.advance.payroll_deduct` | Publish | `accounting` -> `payroll` (`PROPOSED`) | `{ tenantId, employeeId, claimId, deductAmount, targetPeriod }` | `acc-adv-ded:<claimId>` |
| `crm.invoice.posted` / `crm.rma_credit.posted` | Subscribe | `crm` -> `accounting` | `{ eventId, tenantId, docId, partnerId, currency, fxRate, lines[] }` | `acc_inbox_events.event_id` |
| `inventory.voucher.posted` | Subscribe | `inventory` -> `accounting` | `{ eventId, tenantId, voucherType, voucherId, valueDelta, productionOrderRef }` | `acc_inbox_events.event_id` |
| `purchasing.bill.posted` / `debit_note.posted` / `landed_cost.posted` | Subscribe | `purchasing` -> `accounting` | `{ eventId, tenantId, docId, supplierId, lines[], taxLines[] }` | `acc_inbox_events.event_id` |
| `payroll.run.locked` | Subscribe | `payroll` -> `accounting` | `{ eventId, tenantId, runId, periodKey, gross, net, bhxh, pit, advanceOffset }` | `acc_inbox_events.event_id` |
| `workflow.instance.decided` | Subscribe | `workflow` -> `accounting` | `{ eventId, tenantId, definitionKey, businessKey, decision, actorUserId, comment }` | `acc_inbox_events.event_id` |
| `doctpl.email.sent` | Subscribe | `document-template` -> `accounting` | `{ eventId, tenantId, entityType, recordId, emailLogId, recipientCount }` | `acc_inbox_events.event_id` |

---

## 3. Chiến Lược Cache Redis & Khóa Đồng Thời

| Key Pattern | Dữ liệu | TTL | Xóa cache / Mục đích |
| :--- | :--- | :--- | :--- |
| `tenant:{tenantId}:accounting:policy` | Cấu hình `acc_tenant_policies` | 15 phút | Xóa ngay khi `PUT /api/v1/accounting/settings/policy` |
| `tenant:{tenantId}:accounting:coa` | Cây tài khoản `acc_accounts` | 30 phút | Xóa khi duyệt sửa/thêm `COA` |
| `tenant:{tenantId}:accounting:matrix` | Quy tắc `acc_posting_rules` | 30 phút | Xóa khi duyệt thay đổi `Auto-Posting Matrix` |
| `tenant:{tenantId}:accounting:fs:{dossierId}` | Snapshot `B01/B02/B03/B09` đã khóa | 60 phút | Chỉ cache khi `PUBLISHED_PRE_AUDIT` hoặc `AUDITED_PUBLISHED` |

- **Lưu ý tính đúng đắn:** KHÔNG dùng Redis làm khóa duy nhất cho tồn quỹ, kỳ kế toán hay cân bằng sổ cái. Nguồn chân lý là **`SELECT ... FOR UPDATE`** trực tiếp trên bảng PostgreSQL trong JTA transaction.

---

## 4. Ba Biểu Đồ Tuần Tự Trọng Tâm (Sequence Diagrams)

### 4.1. Duyệt Phiếu Chi -> Thủ Quỹ Thực Xuất -> Auto-Post `GL` (`FL02-S04` -> `FL02-S05`)
```mermaid
sequenceDiagram
    autonumber
    actor KT as Ke toan
    actor TQ as Thu quy
    participant API as AccountingVoucherResource
    participant SOD as AccSodGuard
    participant DB as PostgreSQL (RLS)
    participant GL as AutoPostingEngine

    KT->>API: POST /vouchers/{id}/decide (APPROVED)
    API->>DB: SELECT acc_cash_accounts FOR UPDATE
    API->>DB: Check Available Liquidity, tang Committed Outflow
    API-->>KT: 200 OK (APPROVED - chua tru Physical Balance)
    TQ->>API: POST /vouchers/{id}/execute (actualCashDate)
    API->>SOD: Check cashierUserId != preparerUserId (4-Eyes)
    API->>DB: SELECT acc_cash_accounts & acc_fiscal_periods FOR UPDATE
    API->>DB: Giam Committed, cap nhat Physical Balance, doi EXECUTED
    API->>GL: Tao JournalEntry (SUM debit == SUM credit), ghi Lineage T3
    API-->>TQ: 200 OK (EXECUTED, mo in dau DA CHI TIEN)
```

### 4.2. Outbox Auto-Posting Liên Module (`FL06-S02`)
```mermaid
sequenceDiagram
    autonumber
    participant OB as module_outbox_events
    participant H as AccountingEventHandler
    participant DB as acc_inbox_events
    participant M as AutoPostingEngine
    participant GL as acc_journal_entries/lines

    OB->>H: Deliver event (crm / inventory / purchasing / payroll)
    H->>DB: INSERT event_id (ON CONFLICT DO NOTHING)
    alt Da xu ly truoc do
        H-->>OB: Ack idempotent (bo qua)
    else Su kien moi
        H->>M: Lookup acc_posting_rules theo mode + eventType
        M->>GL: Insert POSTED entry (Nợ == Có) + ghi acc_document_lineage
        H-->>OB: Ack
    end
```

### 4.3. Đóng Sổ -> Hồ Sơ BCTC -> `AJE/RJE` & Ngưỡng `TT96` (`FL09`–`FL12`)
```mermaid
sequenceDiagram
    autonumber
    actor KTT as Ke toan truong
    actor AUD as Kiem toan vien
    participant FS as FsDossierService
    participant DOC as DocumentOutputApi (S16)
    participant NOTI as module_outbox_events

    KTT->>FS: POST /fs-dossiers (SELF_PREPARED)
    FS-->>KTT: Kiem tra B01 == 0 & B03 == 0, tu tach Ngan/Dai han
    KTT->>FS: Duyet 3 cap -> PUBLISHED_PRE_AUDIT (snapshot bat bien)
    AUD->>FS: POST /fs-dossiers/{id}/adjustments (AJE/RJE)
    FS->>FS: Tinh Delta LNST sau KT vs Tu lap
    alt is_public_listed_company && |Delta LNST| >= 5%
        FS->>NOTI: Tao du thao Disclosure TT96 + canh bao
    end
    KTT->>DOC: Dong quyen PDF/DOCX/XLSX (B01..B09 + QR Verify)
```

---

## 5. Lịch Sử Phiên Bản

| Phiên bản | Ngày | Thay đổi | Người thực hiện / Trạng thái |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-28 | Khởi tạo thiết kế kiến trúc Module #13 in-process, 7 seeders, outbox events, Redis cache & 3 sequence diagrams | `sdlc-architect` (PM tuần tự) / Draft — Self-reviewed |
