# [DES-API-S18-001] Thiết Kế API Contract, Enums, `ResponseKey` & Error Codes (`project-task`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `DES-API-S18-001` / Thiết kế API Contract / Sprint 18 (`sprint_18_plugin_project_task`) |
| Trạng thái / phiên bản / cập nhật | Draft / Self-reviewed — Pending Owner Review / `0.1` / `2026-12-28` |
| Owner / reviewer | `sdlc-architect` (PM thực hiện tuần tự) / Self-reviewed; Pending Owner & Independent Review |
| Đầu vào | [DES-DB-S18-001](../db/01_DES-DB-S18-001_project_task_database_design.md) (v0.1), [ANL-S18-001](../../02_analysis/01_ANL-S18-001_project_task_kpi_workflows.md) (v1.0), [api_standards.md](../../../../../.agents/rules/api_standards.md) §1–§6 |
| Đọc trước / đọc tiếp | Đọc trước: [DES-DB-S18-001](../db/01_DES-DB-S18-001_project_task_database_design.md) / Đọc tiếp: [DES-UI-S18-001](../ui/01_DES-UI-S18-001_project_task_ui_ux.md) |

---

## 1. Quy Ước Bất Biến (`api_standards.md` §1–§6)

- **Base Path trực tiếp:** **`/api/v1/project-task`** (Modular Monolith SME).
- **4 khuôn mẫu response:** Single, Paginated (`page` 0-based, UI gửi `size` tường minh `20/50/100/200`), List, Error (`UPPER_SNAKE_CASE`, cấm text Việt cứng).
- **DTO `record` định kiểu mạnh + `@JsonProperty("snake_case")`**; cấm `Map<String, Object>`; dùng `ProjectTaskResponseKey`.
- **Enum sai -> `400 PT_INVALID_FILTER_ENUM`**; module tắt -> **`403 MODULE_DISABLED_FOR_TENANT`** (`params.module = "project-task"`).

---

## 2. Enums Đồng Bộ Java <-> TypeScript (`1-1`)

- `ContainerType`: `PROJECT_WORKSPACE | DEPARTMENT_ROUTINE_STREAM | DAILY_DIRECT`
- `ExecutionMode`: `AGILE_SCRUM | KANBAN_OPS | WATERFALL_GANTT | SERVICE_DESK_SLA`
- `StatusCategory`: `TO_DO | IN_PROGRESS | WAITING_BLOCKED | IN_REVIEW | DONE | CANCELLED`
- `ResolutionCode`: `COMPLETED | FIXED | WONT_DO | DUPLICATE | CANNOT_REPRODUCE | CANCELLED_BY_CLIENT`
- `FieldAccessMode`: `READ_ONLY | REQUIRED | EDITABLE`
- `DependencyKind`: `FS | SS | FF | SF`
- `RelationType`: `BLOCKS | PRECEDES | CAUSES | DUPLICATES | RELATES_TO`
- `KpiBaselinePolicy`: `RESET_KPI_BASELINE | KEEP_ORIGINAL_BASELINE`
- `PointsMode`: `PARENT_OWNS | SUM_FROM_CHILDREN`
- `SprintStatus`: `FUTURE | ACTIVE | CLOSED`
- `RecurrenceArchetype`: `CALENDAR_SHIFT | ROLLING_AFTER_COMPLETE | EVENT_SOP_BUNDLE | DAILY_RUNBOOK_CONSOLIDATED`
- `HolidayShiftPolicy`: `SHIFT_TO_PREVIOUS_WORKDAY | SHIFT_TO_NEXT_WORKDAY | KEEP_EXACT_DATE`
- `OccurrenceStatus`: `SCHEDULED | SUBSTITUTED | DONE | MISSED_OCCURRENCE`
- `RunbookStatus`: `OPEN | IN_PROGRESS | SUBMITTED | VERIFIED | EXPIRED_MISSED | SPOT_CHECK_FAILED`
- `SignOffStatus`: `PENDING_REVIEW | SPOT_CHECKING | APPROVED_BATCH | REJECTED_PENALIZED`
- `SpotCheckResult`: `PASS | FAIL_FABRICATED`
- `TicketPriority`: `P0_CRITICAL | P1_HIGH | P2_MEDIUM | P3_LOW`
- `WorklogCheckStatus`: `VALID | PENDING_AUDIT | BLOCKED`
- `KpiFormulaCode`: `KPI_WRK_01 | KPI_WRK_02 | KPI_WRK_03 | KPI_WRK_04 | KPI_WRK_05 | KPI_WRK_06 | KPI_WRK_07`
- `KpiSnapshotStatus`: `PREVIEW | FROZEN | SYNCED_KPI`
- `RaidType`: `RISK | ASSUMPTION | ISSUE | DEPENDENCY`
- `AuditTabType`: `APPROVAL | DIFF | LINEAGE | KPI_LEDGER`

---

## 3. Danh Mục Endpoints (`/api/v1/project-task`)

### 3.1. Tổng quan, Cấu hình, Templates, Workflow & SME Starter Pack (`FL01`, `FL10-S04`, `FL12`, `FL16`)
| Method & Path | Quyền | Response | Lỗi chính |
| :--- | :--- | :--- | :--- |
| `GET /overview` | `project-task:view` | Single `PtOverviewDto` | `MODULE_DISABLED_FOR_TENANT` |
| `GET /settings/policy` · `PUT /settings/policy` | `project-task:admin` | Single `PtPolicyDto` | `400 PT_SOD_REASON_REQUIRED` |
| `GET /settings/readiness` | `project-task:admin` | Single `PtReadinessDto` | — |
| `POST /settings/bootstrap-defaults` | `project-task:admin` | Single `BootstrapResultDto` | — |
| `POST /settings/demo-data/seed` | `project-task:admin` | Single `DemoSeedResultDto` | `403` prod |
| `POST /settings/demo-data/reset` | `project-task:admin` | Single `DemoResetResultDto` | `409 PT_DEMO_REFERENCED_BY_REAL` |
| `GET /templates` · `POST /templates` · `PUT /templates/{id}` | `project-task:admin` | List / Single | `409` trùng mã |
| `GET /trackers` · `POST /trackers` · `PUT /trackers/{id}` | `project-task:admin` | List / Single | `409` đã có việc |
| `GET /workflows` · `POST /workflows` · `PUT /workflows/{id}/publish` | `project-task:admin` | List / Single | `400` thiếu đường tới `DONE` |
| `GET /field-matrix` · `PUT /field-matrix` | `project-task:admin` | List / Single | — |
| `GET /weights` · `POST /weights` · `PUT /weights/{id}` | `project-task:admin` | List / Single | `400` điểm `<= 0` |
| `GET /automation-rules` · `POST /automation-rules` · `GET /automation-logs` | `project-task:admin` | Paginated / Single | `400` cấu hình rỗng |
| `GET /audit/{entityType}/{entityId}` | `project-task:audit:read` | Single `PtAuditViewDto` | `403` |

### 3.2. Containers, WBS, Gantt, Baseline, Sprint & Kanban (`FL02`–`FL05`)
| Method & Path | Quyền | Response | Lỗi chính |
| :--- | :--- | :--- | :--- |
| `GET /containers` · `POST /containers` · `PUT /containers/{id}/charter` | `project-task:container:read/manage` | Paginated / Single | `409` trùng mã |
| `POST /containers/{id}/milestones` · `POST /milestones/{id}/accept` | `project-task:project:manage` | Single | `409` còn việc mở |
| `POST /containers/{id}/baseline/lock` · `GET /containers/{id}/baselines` | `project-task:project:manage` | Single / List | `400` sai ngày |
| `POST /containers/{id}/gantt/preview-reschedule` · `POST /containers/{id}/gantt/apply-reschedule` | `project-task:project:manage` | Single | `422 PT_CIRCULAR_DEPENDENCY` |
| `GET /containers/{id}/sprints` · `POST /containers/{id}/sprints` · `POST /sprints/{id}/start` · `POST /sprints/{id}/complete` | `project-task:sprint:manage` | List / Single | `400` sprint rỗng |
| `GET /work-items` · `POST /work-items` · `PUT /work-items/{id}` · `POST /work-items/bulk-edit` | `project-task:item:read/write` | Paginated / Single | `403 PT_FIELD_READ_ONLY` |
| `POST /work-items/{id}/transition` · `POST /work-items/{id}/accept` · `POST /work-items/{id}/reopen` | `project-task:item:write/review` | Single | `403 PT_SOD_VIOLATION`, `422 PT_CHECKLIST_INCOMPLETE` |
| `POST /work-items/{id}/relations` · `POST /work-items/{id}/blocker` · `POST /blockers/{id}/waive` | `project-task:item:write/approve` | Single | `422 PT_CIRCULAR_DEPENDENCY` |
| `POST /work-items/{id}/baseline-cr` · `POST /baseline-cr/{id}/decide` | `project-task:item:write/approve` | Single | `403 PT_SOD_VIOLATION` |
| `GET /saved-views` · `POST /saved-views` | `project-task:view` | List / Single | `400` sai JQL |

### 3.3. `My Day`, Việc lặp lại, `Runbook Ca`, `Spot-Check`, `SLA`, `Workload` & `KPI` (`FL06`–`FL11`, `FL13`, `FL15`)
| Method & Path | Quyền | Response | Lỗi chính |
| :--- | :--- | :--- | :--- |
| `GET /my-day` · `POST /work-items/quick-dispatch` · `POST /work-items/{id}/csat` · `POST /handover` | `project-task:view/write` | Single / List | `403 PT_SOD_VIOLATION` |
| `GET /recurring-templates` · `POST /recurring-templates` · `PUT /recurring-templates/{id}/backups` | `project-task:routine:manage` | Paginated / Single | `400` trùng người thay |
| `GET /runbooks` · `POST /runbooks/{id}/submit` | `project-task:runbook:execute` | Paginated / Single | `422 PT_PERIOD_EXPIRED` |
| `GET /weekly-signoffs` · `POST /weekly-signoffs/{id}/spot-check` · `POST /weekly-signoffs/{id}/approve-batch` | `project-task:routine:review` | Paginated / Single | `409` chưa kiểm hết mẫu |
| `GET /sla-policies` · `POST /sla-policies` · `POST /tickets` · `GET /reports/sla` | `project-task:sla:read/manage` | List / Single | `400` hạn `<= 0` |
| `GET /workload/heatmap` · `POST /workload/reassign` | `project-task:resource:manage` | Single | — |
| `GET /time-entries` · `POST /time-entries` · `POST /time-entries/lock-period` | `project-task:time:write/manage` | Paginated / Single | `422 PT_WORKLOG_EXCEEDS_ATTENDANCE` |
| `GET /raid` · `POST /raid` · `POST /containers/{id}/purchasing-pr` | `project-task:project:manage` | Paginated / Single | `403 MODULE_DISABLED_FOR_TENANT` |
| `GET /kpi/profiles` · `PUT /kpi/mappings` · `POST /kpi/preview` · `POST /kpi/freeze` · `POST /kpi/sync` · `GET /kpi/snapshots/{id}/evidence` | `project-task:kpi:read/manage` | Single / Paginated | `409` đã đóng băng |
| `POST /documents/{entityType}/{id}/render` · `POST /documents/{entityType}/{id}/email` | `project-task:view` | Single | `403 MODULE_DISABLED_FOR_TENANT` |

---

## 4. Bộ Mã Lỗi `UPPER_SNAKE_CASE` & Ma Trận Kiểm Thử Backend

- Mã lỗi chính: `PT_INVALID_FILTER_ENUM`, `PT_SOD_VIOLATION`, `PT_SOD_REASON_REQUIRED`, `PT_FIELD_READ_ONLY`, `PT_CIRCULAR_DEPENDENCY`, `PT_CHECKLIST_INCOMPLETE`, `PT_PERIOD_EXPIRED`, `PT_WORKLOG_EXCEEDS_ATTENDANCE`, `PT_DEMO_REFERENCED_BY_REAL`, `MODULE_DISABLED_FOR_TENANT`.
- **JUnit 5 + RestAssured (PostgreSQL 16 + Redis 7 thật, cấm H2):** RLS cô lập tenant; Ma trận `Role x Tracker x Status` chặn API `403`; `PtSodGuard` với `userId != employeeId`; Gantt DFS chặn chu trình; `Weighted Rollup`; `Auto-Substitution` + `Double Leave`; `Auto-Expire`; `Weekly Spot-Check` phạt `-3x` & tăng mẫu `50%`; 7 công thức `KPI-WRK-01..07` + `Double-Count Guard` + `Overdue Cutoff`; outbox idempotency; `bootstrap-defaults` không ghi đè; `demo-data/reset` giữ 100% dữ liệu thật.

---

## 5. Lịch Sử Phiên Bản

| Phiên bản | Ngày | Thay đổi | Người thực hiện / Trạng thái |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-28 | Khởi tạo API Contract `/api/v1/project-task`, enums 1-1, endpoints phủ `FL01`–`FL16` và mã lỗi chuẩn | `sdlc-architect` (PM tuần tự) / Draft — Self-reviewed |
