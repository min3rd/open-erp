# [DES-ARCH-S18-001] Thiết Kế Kiến Trúc Module, Ranh Giới In-Process & Luồng Tích Hợp (`project-task`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `DES-ARCH-S18-001` / Thiết kế kiến trúc module / Sprint 18 (`sprint_18_plugin_project_task`) |
| Trạng thái / phiên bản / cập nhật | Draft / Self-reviewed — Pending Owner Review / `0.1` / `2026-12-28` |
| Owner / reviewer | `sdlc-architect` (PM thực hiện tuần tự) / Self-reviewed; Pending Owner & Independent Review |
| Đầu vào | [SOL-S18-001](../../05_solutions/01_SOL-S18-001_project_task_architecture_solution.md) (v0.1), [ANL-S18-001](../../02_analysis/01_ANL-S18-001_project_task_kpi_workflows.md) (v1.0), [CONF-S18-001](../../04_confirmation/01_CONF-S18-001_sprint_18_scope_and_ac.md) (v1.0 + Delta v1.1) |
| Đọc trước / đọc tiếp | Đọc trước: [SOL-S18-001](../../05_solutions/01_SOL-S18-001_project_task_architecture_solution.md) / Đọc tiếp: [DES-DB-S18-001](../db/01_DES-DB-S18-001_project_task_database_design.md) -> [DES-API-S18-001](../api/01_DES-API-S18-001_project_task_api_design.md) -> [DES-UI-S18-001](../ui/01_DES-UI-S18-001_project_task_ui_ux.md) |

---

## 1. Đăng Ký Module (`ModuleRegistry`) & Cấu Trúc Gói

- **Module Key:** `ModuleKey.PROJECT_TASK` (`"project-task"`), Module thứ **14** in-process trong artifact Fast-JAR duy nhất.
- **Đường dẫn legacy:** `plugins/project-task/` (Maven classifier `lib`, package `com.vn9melody.openerp.plugins.projecttask.*`).
- **Persistence Unit:** `@PersistenceUnit("pu-project-task")`, schema `public`, **48 bảng `pt_*`**, role runtime `openerp_app` qua `TenantGucTransaction`.
- **Phụ thuộc module:** `org-structure`, `catalog`, `employee`, `form`, `workflow`, `document-template`, `in-app-notification` (tích hợp mềm qua CDI/outbox với `attendance`, `office-webapp`, `crm`, `purchasing`, `payroll`, `kpi`, `accounting`).
- **Nền tảng khai báo:**
  - `DESKTOP`: `/apps/project-task/home`, API `/api/v1/project-task/**` (đầy đủ 20 màn hình `SCR-S18-00..19`).
  - `MOBILE`: `/apps/project-task/mobile/*` (6 tác vụ hiện trường tại `SCR-S18-19`: `My Day`, `Daily Shift Runbook`, `Quick Dispatch`, `Timer & Handover`, `Duyệt nhanh`, `My KPI & PDF`).
- **Trạng thái module tắt (`INACTIVE`):** ẩn khỏi `/api/v1/modules/ui-manifest`; mọi API `/api/v1/project-task/**` trả `403 MODULE_DISABLED_FOR_TENANT` (`params.module = "project-task"`), giữ nguyên 100% dữ liệu `pt_*`.

```mermaid
flowchart TD
    UI["Web /modules/project-task/main.js & Mobile Ionic"] --> API["/api/v1/project-task/** (JAX-RS + DTO Record)"]
    API --> SVC["Domain Services + PtSodGuard + GanttEngine + KpiEngine"]
    SVC --> REPO["Typed Panache Repositories (pu-project-task, RLS)"]
    REPO --> PG[("PostgreSQL 16 (public.pt_*, 48 bảng, RLS FORCE)")]
    SVC --> REDIS[("Redis 7 (Cache templates/matrix/policy)")]
    SVC -->|"CDI api/ (in-process)"| CORE["Core APIs + employee / form / workflow / document-template / attendance"]
    SVC -->|"ModuleEventPublisher"| OB[("module_outbox_events")]
    OB -->|"ModuleEventHandler (pt_inbox_events idempotent)"| HANDLERS["in-app-notification / kpi / payroll / crm / accounting"]
```

### 1.1. Cấu trúc package nội bộ
```text
com.vn9melody.openerp.plugins.projecttask
├── api/          # CHỈ interface CDI, DTO record, enum, ProjectTaskErrorCode, ProjectTaskResponseKey
├── entity/       # @Entity @RegisterEntity(moduleKey = "project-task", schema = "public")
├── repository/   # PanacheRepositoryBase (typed Criteria, cấm SQL string builder)
├── service/      # Container, WorkflowEngine, FieldMatrix, Gantt, Sprint, Recurring, Runbook, SpotCheck, Sla, Worklog, TaskToKpiEngine, Automation, PtSodGuard, AuditWriter
├── resource/     # JAX-RS /api/v1/project-task/** (4 khuôn mẫu api_standards.md)
├── event/        # ModuleEventHandler (nghe crm/employee/inventory/accounting/workflow/doctpl)
├── scheduler/    # MorningSubstitutionJob, AutoExpireRunbookJob, SlaEscalationJob
└── bootstrap/    # ProjectTaskModuleRegistrar, RolePermissionSeeder, 7 seeders Lớp A/B
```

---

## 2. Danh Mục Sự Kiện Outbox (`module_outbox_events`) & Idempotency

| Event Type | Chiều | Nguồn / Đích | Payload tối thiểu | Khóa idempotent |
| :--- | :--- | :--- | :--- | :--- |
| `project_task.kpi_actuals.computed` | Publish | `project-task` -> `kpi` (S11 `PROPOSED`) | `{ tenantId, periodKey, employeeId, kpiCode, actual, snapshotId, evidenceUrl }` | `SHA256(tenant+period+emp+kpi+ver)` |
| `project_task.timesheets.period_closed` | Publish | `project-task` -> `payroll` (S10) / `accounting` (S17) | `{ tenantId, periodKey, projectId, employeeId, billableHours, nonBillableHours }` | `pt-ts:<period>:<emp>:<proj>` |
| `project_task.milestone.accepted` | Publish | `project-task` -> `crm` (S14) / `accounting` (S17) | `{ tenantId, projectId, milestoneId, contractId, amountHint }` | `pt-ms:<milestoneId>` |
| `project_task.sla.alert` | Publish | `project-task` -> `in-app-notification` | `{ tenantId, ticketId, thresholdPct, assigneeUserId, leadUserId }` | `pt-sla:<ticketId>:<pct>` |
| `project_task.substitution.applied` | Publish | `project-task` -> `in-app-notification` | `{ tenantId, occurrenceId, primaryUserId, backupUserId, workDate }` | `pt-sub:<occurrenceId>` |
| `project_task.runbook.missed` | Publish | `project-task` -> `in-app-notification` | `{ tenantId, runbookId, operatorUserId, managerUserId, cutoffAt }` | `pt-miss:<runbookId>` |
| `crm.contract.won` | Subscribe | `crm` -> `project-task` (`PROPOSED`) | `{ eventId, tenantId, contractId, customerId, milestones[] }` | `pt_inbox_events.event_id` |
| `employee.onboarded` / `offboarded` | Subscribe | `employee` -> `project-task` (`PROPOSED`) | `{ eventId, tenantId, employeeId, departmentId, effectiveDate }` | `pt_inbox_events.event_id` |
| `workflow.instance.decided` | Subscribe | `workflow` -> `project-task` | `{ eventId, tenantId, definitionKey, businessKey, decision, actorUserId }` | `pt_inbox_events.event_id` |
| `doctpl.email.sent` | Subscribe | `document-template` -> `project-task` | `{ eventId, tenantId, entityType, recordId, emailLogId }` | `pt_inbox_events.event_id` |

---

## 3. Chiến Lược Cache Redis & Khóa Đồng Thời

| Key Pattern | Dữ liệu | TTL | Mục đích / Invalidation |
| :--- | :--- | :--- | :--- |
| `tenant:{tenantId}:pt:policy` | `pt_tenant_policies` | 15 phút | Xóa khi `PUT /settings/policy` |
| `tenant:{tenantId}:pt:matrix:{trackerId}` | `pt_field_permission_matrix` | 30 phút | Xóa khi cập nhật ma trận trường |
| `tenant:{tenantId}:pt:templates` | `pt_project_templates` | 30 phút | Xóa khi sửa mẫu dự án |

- Nguồn chân lý đồng thời: **`SELECT ... FOR UPDATE`** trực tiếp trên PostgreSQL khi chốt Baseline, duyệt `WeeklyRoutineSignOff`, hoặc đóng băng `TaskKpiLedgerSnapshot`.

---

## 4. Ba Biểu Đồ Tuần Tự Trọng Tâm (Sequence Diagrams)

### 4.1. Chốt Baseline & Duyệt `Baseline Change Request` (`FL03-S05` -> `FL03-S06`)
```mermaid
sequenceDiagram
    autonumber
    actor PM as Project Manager
    actor EMP as Assignee
    participant API as ProjectTaskController
    participant WF as Workflow (S08)
    participant DB as PostgreSQL (RLS)

    PM->>API: POST /containers/{id}/baseline/lock
    API->>DB: SELECT container FOR UPDATE, chup pt_baseline_snapshots
    Note over DB: Field Matrix khoa baseline_* voi Assignee
    EMP->>API: POST /work-items/{id}/baseline-cr (dueDate moi + ly do)
    API->>WF: Khoi tao project_task.baseline_cr
    PM->>WF: Duyet (chon RESET_KPI_BASELINE hoac KEEP_ORIGINAL_BASELINE)
    WF-->>API: workflow.instance.decided (APPROVED)
    API->>DB: Cap nhat effective_* (va baseline_* neu RESET), ghi pt_field_diffs
```

### 4.2. `Auto-Substitution`, `Daily Runbook`, `Auto-Expire` & `Weekly Spot-Check` (`FL06-S05`, `FL07-S03..S05`)
```mermaid
sequenceDiagram
    autonumber
    participant JOB as Shift Scheduler
    participant ATT as Attendance (S09)
    participant DB as PostgreSQL (RLS)
    actor OP as Shift Operator
    actor MGR as Dept Manager

    JOB->>ATT: Lay don nghi phep hom nay
    alt Primary dang nghi phep
        JOB->>DB: Doi phien sang SUBSTITUTED -> Backup 1/2
    end
    OP->>DB: Nop phieu Runbook truoc expiration_cutoff
    JOB->>DB: Qua cutoff -> Auto-Expire phien chua nop (MISSED_OCCURRENCE)
    MGR->>DB: Mo Weekly Batch -> he thong chon ngau nhien 15% mau Spot-Check
    alt Phat hien tick khong
        MGR->>DB: Gan SPOT_CHECK_FAILED (phat -3x, tang mau 50% trong 4 tuan)
    else Dat
        MGR->>DB: Duyet gop ca lo (APPROVED_BATCH -> KPI-WRK-07)
    end
```

### 4.3. Tổng Hợp 7 Công Thức `Task-to-KPI` -> Snapshot Bất Biến -> Outbox `kpi` S11 (`FL11-S02..S04`)
```mermaid
sequenceDiagram
    autonumber
    actor HR as HR KPI Auditor
    participant ENG as TaskToKpiEngine
    participant DB as pt_kpi_snapshots (Append-Only)
    participant OB as module_outbox_events
    participant KPI as KPI Module (S11)

    HR->>ENG: POST /kpi/preview (periodKey)
    ENG->>DB: Tinh 7 cong thuc KPI-WRK-01..07 + Mix + Double-Count Guard
    HR->>ENG: POST /kpi/freeze
    ENG->>DB: SELECT FOR UPDATE -> Dong bang FROZEN + snapshot_items
    ENG->>OB: Publish project_task.kpi_actuals.computed (idempotencyKey + evidenceUrl)
    OB->>KPI: Cap nhat actual_value & gan link ?drawer=kpi-evidence
```

---

## 5. Lịch Sử Phiên Bản

| Phiên bản | Ngày | Thay đổi | Người thực hiện / Trạng thái |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-28 | Khởi tạo thiết kế kiến trúc Module #14 in-process, outbox events, Redis cache & 3 sequence diagrams | `sdlc-architect` (PM tuần tự) / Draft — Self-reviewed |
