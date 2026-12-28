# Sprint 18 Reading Guide — Module Quản Lý Dự Án, Việc Hàng Ngày, Lặp Lại & Liên Thông KPI (`project-task`, Module #14 In-Process)

| Thuộc tính | Giá trị |
| :--- | :--- |
| ID | `READ-S18-001` |
| Sprint | Sprint 18 — `sprint_18_plugin_project_task` |
| Trạng thái | **CONF 1.0 APPROVED (2026-11-15) + Delta 1.1 PENDING (2026-12-28)** · **Đã hoàn thiện Điểm Review 1 (`ANL-S18-001` 1.0 — 77 bước + 4 Phụ lục SME) & Điểm Review 2 (`DES-UI-S18-001` 0.1 — ánh xạ 1-1 đủ 77/77) + trọn bộ `SOL/DES` 0.1 — Chờ Chủ dự án review (Self-reviewed)** |
| Phiên bản | `1.1` |
| Ngày cập nhật | `2026-12-28` |
| Điều phối / Cập nhật | `sdlc-pm` (thực hiện tuần tự BA/SA theo chỉ thị người dùng; Self-reviewed) |
| Tài liệu nền tảng | [AGENTS.md](../../../AGENTS.md) · [core_sdlc.md](../../../.agents/rules/core_sdlc.md) · [ui_ux_standards.md](../../../.agents/rules/ui_ux_standards.md) · [api_standards.md](../../../.agents/rules/api_standards.md) · [ADR-S22-001](../sprint_22_modular_monolith/05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md) |

> [!IMPORTANT]
> **Cổng Review 2 Điểm Cho Chủ Dự Án (Chỉ cần review đúng 2 tài liệu này trước khi tách item lập trình):**
> 1. **Điểm Review 1 — BA (Luồng nghiệp vụ chi tiết theo từng thao tác `FL01-S01`..`FL16-S04` — 77 bước + Công thức `PM/Task-to-KPI` §1.5 + 4 Phụ lục SME):** [01_ANL-S18-001_project_task_kpi_workflows.md](./02_analysis/01_ANL-S18-001_project_task_kpi_workflows.md) (`v1.0`, theo [BA_ANALYSIS_TEMPLATE.md](../../system/templates/BA_ANALYSIS_TEMPLATE.md))
> 2. **Điểm Review 2 — SA (Thiết kế 20 màn hình `SCR-S18-00..19` & 77 nút bấm `ACT-S18-001..077` ánh xạ 1-1 đủ 77/77 thao tác BA):** [01_DES-UI-S18-001_project_task_ui_ux.md](./06_designs/ui/01_DES-UI-S18-001_project_task_ui_ux.md) (`v0.1`, theo [SA_UI_DESIGN_TEMPLATE.md](../../system/templates/SA_UI_DESIGN_TEMPLATE.md))

---

## 1. Mục Tiêu Sprint 18 & Đồng Bộ Kiến Trúc Modular Monolith SME

Xây dựng **Module Quản Lý & Điều Hành Dự Án, Công Việc Hàng Ngày, Tác Vụ Lặp Lại & Liên Thông KPI (`project-task`, module thứ 14 in-process)** trên **3 Không gian Công việc** (`PROJECT_WORKSPACE`, `DEPARTMENT_ROUTINE_STREAM`, `DAILY_DIRECT_AND_MY_DAY`) và **4 Mô hình vận hành** (`Agile Scrum / Kanban`, `Waterfall WBS / Gantt`, `Daily Work / Recurring / Runbook`, `Service Desk SLA`), kết hợp tinh hoa Jira + Redmine và **7 công thức `Task-to-KPI` (`KPI-WRK-01..07`)**.

**Lưu ý kiến trúc hiện hành (`ADR-S22-001` 1.0, áp dụng từ `2026-12-17`):**
- Backend: một Fast-JAR Quarkus duy nhất chứa Core + module `project-task` (`plugins/project-task` legacy path, package `com.vn9melody.openerp.plugins.projecttask.*`, `ModuleKey.PROJECT_TASK`, `@PersistenceUnit("pu-project-task")`).
- Database: một schema PostgreSQL `public`, **48 bảng `pt_*`**, `tenant_id UUID NOT NULL` + RLS `ENABLE/FORCE` fail-closed dưới `openerp_app`, Flyway `V12.20.0__project_task_module_schema.sql` & `V12.21.0__project_task_module_seed.sql`.
- Tích hợp liên module: **chỉ in-process** qua interface CDI trong package `api/` (DTO `record`) và outbox `module_outbox_events` (idempotent qua `pt_inbox_events`). Cấm REST nội bộ, gRPC hay Kafka data plane.
- Frontend: một web dist same-origin `/modules/project-task/main.js`, API trực tiếp `/api/v1/project-task/**`, tuân thủ `ui_ux_standards.md` §1–§13.

---

## 2. Bản Đồ Tài Liệu & Trình Tự Đọc (Bước 00–09)

| Thứ tự | Bước | Mã tài liệu | Tệp | Nội dung chính | Phiên bản | Trạng thái |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `00.01` | `00` | `READ-S18-001` | [00_READING_GUIDE.md](./00_READING_GUIDE.md) | Định hướng đọc, Cổng Review 2 Điểm, danh mục ID & cổng kiểm soát | `1.1` | Active |
| `01.01` | `01` | `RAW-S18-001` | [01_RAW-S18-001_project_task_management_requirements.md](./01_raw_notes/01_RAW-S18-001_project_task_management_requirements.md) | Yêu cầu gốc 3 không gian/4 mô hình + yêu cầu hoàn thiện & Gói SME (2026-12-28) | `0.3` | Updated (Delta Pending) |
| `02.01` | `02` | `ANL-S18-001` | [01_ANL-S18-001_project_task_kpi_workflows.md](./02_analysis/01_ANL-S18-001_project_task_kpi_workflows.md) | **Điểm Review 1 (BA):** 16 luồng `FL01`–`FL16`, **77 thao tác** bảng 8 cột, công thức `PM/KPI`, **4 Phụ lục A–D** SME, `BR-W01..32`, `EC-01..19`, `40 US` | `1.0` | In Review — Pending Owner Review |
| `03.01` | `03` | `BENCH-S18-001` | [01_BENCH-S18-001_project_task_jira_redmine_benchmarks.md](./03_benchmarks/01_BENCH-S18-001_project_task_jira_redmine_benchmarks.md) | Phân tích `REA` Jira & Redmine + đối sánh 12 nền tảng + 16 bài học | `0.2` | Approved (Baseline) |
| `04.01` | `04` | `CONF-S18-001` | [01_CONF-S18-001_sprint_18_scope_and_ac.md](./04_confirmation/01_CONF-S18-001_sprint_18_scope_and_ac.md) | `Q1`–`Q19` & `AC-01..32` (v1.0 APPROVED) + **Delta 1.1** (`Q20`–`Q23`, `AC-33..36`, `ADR-S22-001`) | `1.1` | v1.0 APPROVED; Delta 1.1 Pending |
| `05.01` | `05` | `SOL-S18-001` | [01_SOL-S18-001_project_task_architecture_solution.md](./05_solutions/01_SOL-S18-001_project_task_architecture_solution.md) | Giải pháp Module #14 in-process, 12 quyết định `DEC-S18-01..12`, 7 seeders Lớp A/B | `0.1` | Draft (Self-reviewed) |
| `06.01` | `06` | `DES-ARCH-S18-001` | [01_DES-ARCH-S18-001_project_task_module_architecture.md](./06_designs/architecture/01_DES-ARCH-S18-001_project_task_module_architecture.md) | Đăng ký `ModuleRegistry`, cấu trúc gói, outbox events, Redis cache, 3 sequence diagrams | `0.1` | Draft (Self-reviewed) |
| `06.02` | `06` | `DES-DB-S18-001` | [01_DES-DB-S18-001_project_task_database_design.md](./06_designs/db/01_DES-DB-S18-001_project_task_database_design.md) | ERD & **48 bảng `pt_*`** (10 nhóm), `is_demo_data`, RLS fail-closed, Flyway `V12.20.0`/`V12.21.0` | `0.1` | Draft (Self-reviewed) |
| `06.03` | `06` | `DES-API-S18-001` | [01_DES-API-S18-001_project_task_api_design.md](./06_designs/api/01_DES-API-S18-001_project_task_api_design.md) | Contract `/api/v1/project-task/**`, enums 1-1, mã lỗi `PT_*`, ma trận test PG/Redis thật | `0.1` | Draft (Self-reviewed) |
| `06.04` | `06` | `DES-UI-S18-001` | [01_DES-UI-S18-001_project_task_ui_ux.md](./06_designs/ui/01_DES-UI-S18-001_project_task_ui_ux.md) | **Điểm Review 2 (SA):** 20 màn hình `SCR-S18-00..19`, ánh xạ 1-1 đủ **77/77 `FLxx-Syy`** sang `ACT-S18-001..077` & `#project-task-*` | `0.1` | Draft — Pending Owner Review |
| `06.05` | `06` | `TRACE-S18-001` | [01_TRACE-S18-001_requirements_traceability.md](./06_designs/01_TRACE-S18-001_requirements_traceability.md) | Ma trận truy vết `US/BR/EC -> FLxx-Syy -> AC-01..36 -> SOL/DES -> SCR/ACT` | `0.1` | Draft (Self-reviewed) |
| `07` | `07` | `FEAT/TASK-*` | Chưa tạo (`07_items/`) | Chỉ tách item lập trình sau khi Chủ dự án duyệt Điểm 1 & Điểm 2 | — | Locked (Pending 2-Point Review) |
| `08` | `08` | `TP/TR-S18-001` | Chưa tạo (`08_testing/`) | Một TR canonical duy nhất `TR-S18-001` + Dual-Mode QA | — | Locked |
| `09` | `09` | `REV-S18-*` | Chưa tạo (`09_review/`) | Nghiệm thu Sprint DoD Gate | — | Locked |

---

## 3. Cổng Kiểm Soát Riêng Biệt (Separate Gates)

| Gate | Trạng thái | Người quyết định | Nguồn / Phiên bản / Ngày |
| :--- | :--- | :--- | :--- |
| Scope approval | **Approved 1.0** | Chủ dự án | `CONF-S18-001` 1.0 (2026-11-15); Delta 1.1 chờ xác nhận kèm Review 2 điểm |
| Điểm Review 1 — BA Operational Flows (`ANL-S18-001`) | **Pending Owner Review** | Chủ dự án | `ANL-S18-001` 1.0 (2026-12-28, Self-reviewed) |
| Điểm Review 2 — SA Screen & Button Design (`DES-UI-S18-001`) | **Pending Owner Review** | Chủ dự án | `DES-UI-S18-001` 0.1 (2026-12-28, Self-reviewed) |
| Design ready (`SOL` + `DES-*`) | **Draft — Self-reviewed** | Architect / Independent Reviewer | Pending Owner & Independent Review |
| QA sign-off (`TR-S18-001`) | Pending | QA | Chưa tạo |
| PM đánh giá DoD | Pending | PM | Chưa tạo |
| Customer acceptance | Pending | Khách hàng | Chưa có |
| Closure | Pending | PM sau nghiệm thu | Chưa có |

---

## 4. Liên Kết Phụ Thuộc Hệ Thống & 10 Module Liên Quan (Modular Monolith SME)

| Module / Sprint | Vai trò với `project-task` | Ràng buộc tích hợp |
| :--- | :--- | :--- |
| **Core Platform & IAM** | Xác thực `tenant_id`, RBAC, Data Scope, `ModuleRegistry`, Entity Registry | RLS fail-closed `openerp_app`; module tắt `403 MODULE_DISABLED_FOR_TENANT` |
| **`employee` (S07)** | Hồ sơ nhân sự, phòng ban, quản lý trực tiếp | Interface CDI `api/` |
| **`form` (S08)** | 7 biểu mẫu động 3 tầng (`GRID`, `IMAGE_UPLOAD`) | `FormDefinitionQueryApi`; khóa Core KPI Fields |
| **`workflow` (S08)** | 8 quy trình duyệt `project_task.*` | Pattern `WorkflowProjectTaskDefinitionSeeder` |
| **`attendance` (S09)** | Ca làm, ngày lễ, nghỉ phép, giờ công thực tế & OT | `AttendanceCalendarApi` (`PROPOSED`) |
| **`payroll` (S10)** | Nhận giờ công `Billable/Non-billable` | Outbox `PROPOSED` |
| **`kpi` (S11)** | Đích nhận `KPI-WRK-01..07` + link minh chứng | Outbox `PROPOSED` idempotent |
| **`office-webapp` (S12)** | Đính kèm/xem trước tài liệu, bản vẽ, biên bản | Proxy tài liệu |
| **`crm` (S14) / `purchasing` (S15) / `accounting` (S17)** | Hợp đồng thắng, `PR/PO`, `Milestone Billing / Project P&L` | CDI / Outbox `PROPOSED` |
| **`document-template` (S16)** | 6 mẫu in/email (`Charter`, `Signoff`, `Status`, `ShiftHandover`, `Timesheet`, `KpiSlip`) | `DocumentOutputApi`, `DocumentEmailApi` |
| **`in-app-notification`** | Cảnh báo SLA, thế chỗ, `Reopen`, `Runbook` quá hạn | Outbox `module_outbox_events` |

---

## 5. Danh Mục ID (`ID Registry`)

| ID | File / Reservation | Owner | Trạng thái |
| :--- | :--- | :--- | :--- |
| `READ-S18-001` | `00_READING_GUIDE.md` | `sdlc-pm` | Used (`v1.1`) |
| `RAW-S18-001` | `01_raw_notes/01_RAW-S18-001_project_task_management_requirements.md` | `sdlc-ba` | Used (`v0.3`) |
| `ANL-S18-001` | `02_analysis/01_ANL-S18-001_project_task_kpi_workflows.md` | `sdlc-ba` | Used (`v1.0`) |
| `BENCH-S18-001` | `03_benchmarks/01_BENCH-S18-001_project_task_jira_redmine_benchmarks.md` | `sdlc-ba` | Used (`v0.2`) |
| `CONF-S18-001` | `04_confirmation/01_CONF-S18-001_sprint_18_scope_and_ac.md` | `sdlc-ba` / Owner | Used (`v1.1`) |
| `SOL-S18-001` | `05_solutions/01_SOL-S18-001_project_task_architecture_solution.md` | `sdlc-architect` | Used (`v0.1`) |
| `DES-ARCH-S18-001` | `06_designs/architecture/01_DES-ARCH-S18-001_project_task_module_architecture.md` | `sdlc-architect` | Used (`v0.1`) |
| `DES-DB-S18-001` | `06_designs/db/01_DES-DB-S18-001_project_task_database_design.md` | `sdlc-architect` | Used (`v0.1`) |
| `DES-API-S18-001` | `06_designs/api/01_DES-API-S18-001_project_task_api_design.md` | `sdlc-architect` | Used (`v0.1`) |
| `DES-UI-S18-001` | `06_designs/ui/01_DES-UI-S18-001_project_task_ui_ux.md` | `sdlc-architect` | Used (`v0.1`) |
| `TRACE-S18-001` | `06_designs/01_TRACE-S18-001_requirements_traceability.md` | `sdlc-pm` | Used (`v0.1`) |
| `TR-S18-001` | `08_testing/01_TR-S18-001_project_task_acceptance.md` (một TR canonical) | `sdlc-qa` | Reserved |
