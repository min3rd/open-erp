# [DES-ARCH-S10-001] Thiết Kế Kiến Trúc Module, Ranh Giới In-Process & Luồng Tích Hợp (`payroll`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `DES-ARCH-S10-001` / Thiết kế kiến trúc module / Sprint 10 (`sprint_10_plugin_payroll`) |
| Trạng thái / phiên bản / cập nhật | Draft / Self-reviewed — Pending Owner Review / `0.1` / `2026-12-28` |
| Owner / reviewer | `sdlc-architect` (PM thực hiện tuần tự) / Self-reviewed; Pending Owner & Independent Review |
| Đầu vào | [SOL-S10-001](../../05_solutions/01_SOL-S10-001_payroll_architecture_solution.md) (v0.1), [ANL-S10-001](../../02_analysis/01_ANL-S10-001_payroll_plugin.md) (v1.0) |
| Đọc trước / đọc tiếp | Đọc trước: [SOL-S10-001](../../05_solutions/01_SOL-S10-001_payroll_architecture_solution.md) / Đọc tiếp: [DES-DB-S10-001](../db/01_DES-DB-S10-001_payroll_database_design.md) -> [DES-API-S10-001](../api/01_DES-API-S10-001_payroll_api_design.md) -> [DES-UI-S10-001](../ui/01_DES-UI-S10-001_payroll_ui_ux.md) |

---

## 1. Đăng Ký Module (`ModuleRegistry`) & Cấu Trúc Gói

- **Module Key:** `ModuleKey.PAYROLL` (`"payroll"`), Module thứ **15** in-process.
- **Đường dẫn legacy:** `plugins/payroll/`, package `com.vn9melody.openerp.plugins.payroll.*`.
- **Persistence Unit:** `@PersistenceUnit("pu-payroll")`, schema `public`, **34 bảng `pay_*`**, role `openerp_app` qua `TenantGucTransaction`.
- **Nền tảng:** `DESKTOP` (`/apps/payroll/home`, 16 màn hình `SCR-S10-00..15`); `MOBILE` (`/apps/payroll/mobile/*`, 5 tác vụ tối giản).
- **Module tắt (`INACTIVE`):** ẩn khỏi `ui-manifest`; API trả `403 MODULE_DISABLED_FOR_TENANT` (`params.module = "payroll"`), giữ nguyên dữ liệu `pay_*`.

```mermaid
flowchart TD
    UI["Web /modules/payroll/main.js & Mobile Ionic"] --> API["/api/v1/payroll/** (JAX-RS + DTO Record)"]
    API --> SVC["Payroll Services + FormulaAstEngine + TaxEngine + PaySodGuard"]
    SVC --> REPO["Typed Panache Repositories (pu-payroll, RLS)"]
    REPO --> PG[("PostgreSQL 16 (public.pay_*, 34 bảng, RLS FORCE)")]
    SVC --> REDIS[("Redis 7 (Cache policy/tax/ins/components)")]
    SVC -->|"CDI api/"| MODS["Core / employee / attendance / form / workflow / document-template"]
    SVC -->|"ModuleEventPublisher"| OB[("module_outbox_events")]
    OB -->|"pay_inbox_events idempotent"| TARGETS["in-app-notification / accounting"]
```

```text
com.vn9melody.openerp.plugins.payroll
├── api/          # Interface CDI, DTO record, enum, PayrollErrorCode, PayrollResponseKey
├── entity/       # @Entity @RegisterEntity(moduleKey = "payroll", schema = "public")
├── repository/   # PanacheRepositoryBase (typed Criteria)
├── engine/       # FormulaAstEngine, TaxEngine, NetToGrossSolver (pure Java BigDecimal)
├── service/      # Structure, Decision, Run, Advance, Payslip, Analytics, Export, PaySodGuard, AuditWriter
├── resource/     # JAX-RS /api/v1/payroll/**
├── event/        # ModuleEventHandler (attendance.timesheet.locked, workflow, doctpl, accounting)
└── bootstrap/    # PayrollModuleRegistrar, RolePermissionSeeder, 7 seeders Lớp A/B
```

---

## 2. Danh Mục Sự Kiện Outbox & Chiến Lược Cache Redis

| Event Type | Chiều | Nguồn / Đích | Khóa idempotent |
| :--- | :--- | :--- | :--- |
| `payroll.run.locked` | Publish | `payroll` -> `accounting` (S17), `in-app-notification` | `pay-lock:<runId>:<ver>` |
| `payroll.payslip.published` | Publish | `payroll` -> `in-app-notification` | `pay-pub:<payslipId>:<ver>` |
| `payroll.approval.requested` | Publish | `payroll` -> `in-app-notification` | `pay-apr:<docType>:<docId>` |
| `attendance.timesheet.locked` | Subscribe | `attendance` (S09) -> `payroll` | `pay_inbox_events.event_id` |
| `accounting.advance.payroll_deduct` | Subscribe | `accounting` (S17) -> `payroll` | `pay_inbox_events.event_id` |
| `workflow.instance.decided` | Subscribe | `workflow` -> `payroll` | `pay_inbox_events.event_id` |
| `doctpl.email.sent` | Subscribe | `document-template` -> `payroll` | `pay_inbox_events.event_id` |

- **Redis Cache:** `tenant:{t}:payroll:policy` (15p), `tenant:{t}:payroll:tax-ins` (30p), `tenant:{t}:payroll:components` (30p); xóa cache ngay khi cập nhật. Khóa đồng thời dùng `SELECT ... FOR UPDATE` trên `pay_payroll_runs`.

---

## 3. Ba Biểu Đồ Tuần Tự Trọng Tâm

### 3.1. Nhận Công `attendance` -> Tính `Gross <-> Net` -> Khóa Kỳ (`FL04-S02`, `FL05-S01`, `FL05-S04`)
```mermaid
sequenceDiagram
    autonumber
    actor CB as Chuyen vien C&B
    actor ADM as Admin / HR Manager
    participant API as PayrollRunResource
    participant ENG as Tax & Formula Engine
    participant DB as PostgreSQL (RLS)
    participant OB as module_outbox_events

    CB->>API: POST /runs/{id}/sync-attendance (idempotent)
    API->>DB: Luu pay_attendance_snapshots
    CB->>API: POST /runs/{id}/calculate
    API->>ENG: Gross->Net & Net->Gross (BigDecimal, <= 1 VND)
    ENG-->>DB: Luu pay_run_lines + pay_run_line_items
    ADM->>API: POST /runs/{id}/decide (APPROVED) -> /lock
    API->>DB: SELECT FOR UPDATE, doi LOCKED
    API->>OB: Publish payroll.run.locked
```

### 3.2. Quyết Định Lương `Effective-Dated` (`FL02-S01` -> `FL02-S03`)
```mermaid
sequenceDiagram
    autonumber
    actor CB as C&B
    actor MGR as HR Manager
    participant WF as Workflow (S08)
    participant DB as PostgreSQL

    CB->>WF: Tao SalaryDecision (effective_from)
    MGR->>WF: Duyet (SoD: approver != creator)
    WF-->>DB: Tao pay_employee_assignments moi tu effective_from (giu lich su cu)
```

### 3.3. Sinh `Payslip` -> Batch Mail-Merge `S16` -> Xác Nhận Nhân Viên (`FL07-S01..S04`)
```mermaid
sequenceDiagram
    autonumber
    actor CB as C&B
    participant DOC as DocumentEmailApi (S16)
    actor EMP as Nhan vien
    participant DB as PostgreSQL

    CB->>DB: POST /runs/{id}/publish-payslips (pin version)
    CB->>DOC: Batch Mail-Merge PDF rieng tung NV
    EMP->>DB: GET /my-payslips (ghi pay_access_logs)
    EMP->>DB: POST /payslips/{id}/confirm (CONFIRMED / DISPUTED)
```

---

## 4. Lịch Sử Phiên Bản

| Phiên bản | Ngày | Thay đổi | Người thực hiện / Trạng thái |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-28 | Khởi tạo thiết kế kiến trúc Module #15 in-process, outbox events, cache Redis & 3 sequence diagrams | `sdlc-architect` (PM tuần tự) / Draft — Self-reviewed |
