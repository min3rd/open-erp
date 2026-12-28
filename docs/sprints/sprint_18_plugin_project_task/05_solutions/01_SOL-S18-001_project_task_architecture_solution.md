# [SOL-S18-001] Giải Pháp Kiến Trúc Tổng Thể — Module Dự Án, Việc Hàng Ngày & Liên Thông KPI (`project-task`, Module #14 In-Process)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `SOL-S18-001` / Giải pháp tổng thể / Sprint 18 (`sprint_18_plugin_project_task`) |
| Trạng thái / phiên bản / cập nhật | Draft / Self-reviewed — Pending Owner Review / `0.1` / `2026-12-28` |
| Owner / reviewer | `sdlc-architect` (PM thực hiện tuần tự) / Self-reviewed; Pending Owner & Independent Review |
| Đầu vào | [CONF-S18-001](../04_confirmation/01_CONF-S18-001_sprint_18_scope_and_ac.md) (v1.0 APPROVED + Delta v1.1 Pending), [ANL-S18-001](../02_analysis/01_ANL-S18-001_project_task_kpi_workflows.md) (v1.0 — Điểm Review 1), [ADR-S22-001](../../sprint_22_modular_monolith/05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md) (v1.0), [SOL-S17-001](../../sprint_17_plugin_accounting/05_solutions/01_SOL-S17-001_accounting_architecture_solution.md) (v0.1) |
| Đọc trước / đọc tiếp | Đọc trước: [ANL-S18-001](../02_analysis/01_ANL-S18-001_project_task_kpi_workflows.md) / Đọc tiếp: [DES-ARCH-S18-001](../06_designs/architecture/01_DES-ARCH-S18-001_project_task_module_architecture.md), [DES-DB-S18-001](../06_designs/db/01_DES-DB-S18-001_project_task_database_design.md), [DES-API-S18-001](../06_designs/api/01_DES-API-S18-001_project_task_api_design.md), [DES-UI-S18-001](../06_designs/ui/01_DES-UI-S18-001_project_task_ui_ux.md) (Điểm Review 2) |

---

## 1. Mục Đích, Phạm Vi & Delta Kiến Trúc So Với `CONF-S18-001` 1.0

Tài liệu xác lập giải pháp kiến trúc cho **module `project-task`** theo mô hình **Modular Monolith SME (`ADR-S22-001` 1.0)** — trở thành **module nghiệp vụ thứ 14 chạy in-process** trong cùng backend Quarkus fast-jar và cùng web dist same-origin.

| Khía cạnh | Quy định lịch sử (`CONF-S18-001` 1.0, 2026-11-15) | Kiến trúc hiện hành áp dụng (`ADR-S22-001` 1.0, 2026-12-17) | Trạng thái |
| :--- | :--- | :--- | :--- |
| Đóng gói backend | Plugin container độc lập | Module in-process `plugins/project-task` (`ModuleKey.PROJECT_TASK`), package `com.vn9melody.openerp.plugins.projecttask.*` | Delta kiến trúc — chờ Owner xác nhận Delta 1.1 |
| Cơ sở dữ liệu | Schema riêng theo tenant/plugin | Một schema `public`, **48 bảng `pt_*`**, `tenant_id UUID NOT NULL` + RLS `ENABLE/FORCE` fail-closed dưới `openerp_app`, `@PersistenceUnit("pu-project-task")`, Flyway `V12.20.0`/`V12.21.0` | Delta kiến trúc |
| Giao tiếp liên module | `PluginDataServiceGrpc` + Kafka | Interface CDI công bố trong package `api/` (DTO `record`, cấm lộ `@Entity`) + outbox `module_outbox_events` (idempotent qua `pt_inbox_events`). ZERO REST/gRPC/Kafka nội bộ | Delta kiến trúc |
| Frontend & API | `/plugins-runtime/project-task/main.js` | Same-origin `/modules/project-task/main.js`, manifest `GET /api/v1/modules/ui-manifest`, API trực tiếp `/api/v1/project-task/**` | Delta kiến trúc |
| Phạm vi nghiệp vụ & `AC-01..32` | 3 không gian việc, 4 mô hình, Jira+Redmine, Runbook, 7 KPI, Chống gian lận 7 tầng | **Giữ nguyên 100%** phạm vi nghiệp vụ và 32 AC v1.0 | Không đổi |

---

## 2. Đánh Giá Hiện Trạng Hợp Đồng Liên Module (Đã Có Thật vs `PROPOSED`)

Kiểm chứng trực tiếp tại codebase `origin/develop` (`e58f556b`):

| Module đích | Interface CDI / Outbox **đã có thật trong repo** | Phần **`PROPOSED` additive** cần bổ sung khi triển khai Sprint 18 | Hành vi khi module đích `INACTIVE` / chưa cài |
| :--- | :--- | :--- | :--- |
| Core (`IAM / Org / Registry`) | `TenantContext`, `IamDirectoryApi`, `ScopeProjectionService`, `ModuleRegistry`, `ModuleEventPublisher` | Thêm `ModuleKey.PROJECT_TASK` (Module #14), permissions `project-task:*`, seed vai trò | Nền tảng luôn bật |
| `document-template` (S16) | `DocumentOutputApi`, `DocumentEmailApi`, outbox `doctpl.email.sent` | Seed **6 mẫu `PT_TPL_*`** (`Charter`, `Signoff`, `Status`, `ShiftHandover`, `Timesheet`, `KpiSlip`) | Khóa nút in/gửi mẫu, giữ luồng nghiệp vụ |
| `form` (S08) | `FormDefinitionQueryApi` | Đăng ký **7 entity types `PT_*`** kèm khóa Core KPI Fields | Fallback khung trường lõi mặc định |
| `workflow` (S08) | Pattern seeder `WorkflowCrmDefinitionSeeder` | Bổ sung `WorkflowProjectTaskDefinitionSeeder` cho **8 key `project_task.*`** (`PUBLISHED v1`) | Khóa gửi duyệt `Charter`/`Baseline CR` |
| `attendance` (S09) | Module đã có trong monolith (chưa công bố API lịch/nghỉ phép/OT cho `project-task`) | **PROPOSED**: `AttendanceCalendarApi` (ca làm, ngày lễ, nghỉ phép đã duyệt, giờ công thực tế & OT theo ngày) | Dùng lịch T2–T6 `8h/ngày`; tạm tắt `Auto-Substitution` & đối soát Worklog |
| `kpi` (S11) | Chưa triển khai module `kpi` trên `develop` | **PROPOSED**: outbox `project_task.kpi_actuals.computed` (`employeeId`, `kpiCode`, `actual`, `evidenceUrl`) | Vẫn đóng băng `TaskKpiLedgerSnapshot` & xuất PDF đối soát |
| `payroll` (S10) | Chưa triển khai module `payroll` trên `develop` | **PROPOSED**: outbox `project_task.timesheets.period_closed` | Vẫn khóa kỳ & xuất Excel Timesheet |
| `crm` (S14) / `purchasing` (S15) / `accounting` (S17) | `crm` đã có code (chưa phát `crm.contract.won`); `purchasing` & `accounting` mới xong tài liệu | **PROPOSED**: outbox `crm.contract.won`, `project_task.milestone.accepted`, CDI tạo `PR` sang `purchasing` | Tạo dự án thủ công; tạm khóa nút tạo `PR` nếu `purchasing` tắt |
| `in-app-notification` | Outbox consumer hiện hữu | Đăng ký `project_task.sla.alert`, `project_task.substitution`, `project_task.reopened`, `project_task.runbook.missed` | Bỏ qua thông báo, không rollback nghiệp vụ |

---

## 3. 12 Quyết Định Kỹ Thuật Trọng Tâm (`DEC-S18-01` – `DEC-S18-12`)

| Mã quyết định | Chủ đề | Phương án chọn | Lý do & Trade-off |
| :--- | :--- | :--- | :--- |
| `DEC-S18-01` | Cô lập dữ liệu & Migration | Schema `public` thống nhất + **48 bảng `pt_*`** + RLS `ENABLE/FORCE` fail-closed + Flyway `V12.20.0` (schema) & `V12.21.0` (seed `tenant_modules`) | Tuân thủ `ADR-S22-001`, 0 schema động |
| `DEC-S18-02` | Chống race condition Baseline / Weekly Batch / KPI Freeze | Khóa bi quan dòng DB (`SELECT ... FOR UPDATE`) trên `pt_work_containers`, `pt_weekly_signoffs`, `pt_kpi_snapshots` | Bảo đảm duy nhất 1 giao dịch thắng (`EC-18`) |
| `DEC-S18-03` | Chống chu trình Gantt | Chạy DFS / Topological Sort trong Java trước khi lưu `pt_work_item_relations`; từ chối `422 PT_CIRCULAR_DEPENDENCY` | Ngăn vòng lặp `Auto-Reschedule` vô hạn |
| `DEC-S18-04` | Bất kiêm nhiệm `PtSodGuard` | Chuẩn hóa so sánh theo **`userId`** (ánh xạ `employeeId -> userId`) cho `Assignee != Reviewer`, `Requester != CSAT`, `Maker != Checker` | Ngăn tái diễn `BUG-821` (Sprint 14) |
| `DEC-S18-05` | Chống gian lận `Auto-Expire` & `Spot-Check` | Scheduler đóng băng phiên quá `expiration_cutoff` sang `MISSED_OCCURRENCE`; chọn ngẫu nhiên có hạt giống lưu audit (`10–20%`, tăng `50%` khi sai phạm) | Minh bạch, không thể chạy lại để né mẫu hậu kiểm |
| `DEC-S18-06` | Lưu vết bất biến 4 tầng cấp DB | Trigger `public.fn_pt_prevent_mutation()` chặn `UPDATE`/`DELETE` trên `pt_audit_logs`, `pt_field_diffs`, `pt_document_lineage`, `pt_kpi_snapshot_items`, `pt_spot_check_audits` | Bất biến cấp CSDL (`BR-W22`) |
| `DEC-S18-07` | `Hybrid Form Schema` | Giữ cột cứng cho mọi Core KPI Fields (`system_locked`); trường động lưu `custom_fields_data JSONB` + `form_id` + `form_version` | Đảm bảo không hỏng công thức KPI (`AC-03`) |
| `DEC-S18-08` | Chống `Double-Count` KPI | Ràng buộc `points_mode` (`PARENT_OWNS` vs `SUM_FROM_CHILDREN`) ở `pt_work_items` khi chạy engine `KPI-WRK-02` | Không bao giờ cộng trùng Story + Sub-task (`EC-02`) |
| `DEC-S18-09` | An toàn `Automation Rules` | Đếm `execution_depth` trên context thực thi; vượt `max_depth = 5` tự ngắt & ghi `STOPPED_MAX_DEPTH` | Chống vòng lặp vô hạn quy tắc tự động (`EC-19`) |
| `DEC-S18-10` | JQL Filter Parser an toàn | Parser AST chuyển thành Typed Criteria / JPQL parameterized query (cấm nối chuỗi SQL thô) | Chống SQL Injection tuyệt đối |
| `DEC-S18-11` | **Kiến trúc Seed 2 Lớp (7 Seeders)** | **Lớp A (6 seeders)**: chạy tự động idempotent khi bật module (7 form, 6 mẫu in, 8 danh mục, 4 template + 3 KPI Mix, chính sách SME, 8 quy trình `project_task.*`, **0 giao dịch giả**). **Lớp B (`ProjectTaskDemoDataSeeder`)**: Công ty Minh An, opt-in, `is_demo_data = true` / `DEMO-*` | DN nhỏ dùng ngay; production sạch 100% |
| `DEC-S18-12` | Static Cache & Same-Origin UI | `/modules/project-task/main.js`, `styles.css?v=<build-token>`, `no-cache` cho `/modules/**` và `index.html`, `immutable` cho asset root có hash | Ngăn lỗi stale cache (`BUG-789`), `served == local` |

### 3.2. Danh Mục 7 Seeder / Bootstrap Chuẩn Hóa (`Lớp A` vs `Lớp B`)
| Seeder Component | Lớp | Trigger | Dữ liệu khởi tạo (đối chiếu `ANL-S18-001` v1.0 Phụ lục A–D) | Idempotent |
| :--- | :---: | :--- | :--- | :---: |
| `CatalogProjectTaskSeeder` | Lớp A | Bật module / `bootstrap-defaults` | 8 nhóm danh mục (`PT_RESOLUTION`..`PT_STANDARD_WEIGHT`) | `ON CONFLICT DO NOTHING` |
| `ProjectTaskTemplateAndMixSeeder` | Lớp A | Bật module / `bootstrap-defaults` | 4 `Project Templates` + 3 `KPI Mix Profiles` | Không ghi đè bản đã sửa |
| `ProjectTaskPolicySeeder` | Lớp A | Bật module / `bootstrap-defaults` | `pt_tenant_policies` mặc định SME | `ON CONFLICT DO NOTHING` |
| `FormProjectTaskDefinitionSeeder` | Lớp A | Bật module / `bootstrap-defaults` | 7 biểu mẫu `form` (`PT_CHARTER_FORM`..`PT_BASELINE_CR_FORM`) | Không ghi đè bản đã sửa |
| `DocumentTemplateProjectTaskSeeder` | Lớp A | Bật module / `bootstrap-defaults` | 6 mẫu in/email `document-template` (`PT_TPL_CHARTER`..`PT_TPL_KPI_SLIP`) | Không ghi đè bản đã sửa |
| `WorkflowProjectTaskDefinitionSeeder` | Lớp A | Bật module / `bootstrap-defaults` | 8 quy trình `project_task.*` (`PUBLISHED v1`) | Không ghi đè bản đã sửa |
| `ProjectTaskDemoDataSeeder` | **Lớp B** | **Chỉ khi Admin/QA bấm nút `Nạp dữ liệu mẫu`** | Công ty Minh An (2 Dự án, 2 Streams, Runbook, Ticket SLA, KPI Snapshot 7 chỉ số) | Bỏ qua nếu đã nạp; Reset chỉ xóa `is_demo_data = true` |

---

## 4. Rủi Ro Chính & Biện Pháp Giảm Thiểu

| Rủi ro | Mức độ | Biện pháp giảm thiểu |
| :--- | :--- | :--- |
| Các module tích hợp (`kpi` S11, `payroll` S10, `purchasing` S15, `accounting` S17) chưa có code trên `develop` | High | Outbox consumer/producer độc lập + fallback sạch khi module đích chưa bật; không chặn vận hành lõi `project-task` |
| `Auto-Reschedule` Gantt dây chuyền trên dự án lớn (> 500 task) | Medium | Chạy `Impact Preview` trong bộ nhớ từ đồ thị nạp theo `container_id`, chỉ ghi DB khi bấm `Áp dụng` |
| Lẫn dữ liệu `DEMO` vào điểm KPI thật | High | Lọc cứng `is_demo_data = false` mặc định khi đẩy `project_task.kpi_actuals.computed` sang `kpi` (trừ chế độ sandbox test) |
| Nhân viên gian lận ảnh chụp `Daily Shift Runbook` | Medium | Chống tick bù bằng `Auto-Expire` + bắt buộc timestamp server + hậu kiểm `10–20%` phạt `-3x` |

---

## 5. Lịch Sử Phiên Bản

| Phiên bản | Ngày | Thay đổi | Người thực hiện / Trạng thái |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-28 | Khởi tạo giải pháp kiến trúc Module #14 in-process theo `ADR-S22-001` 1.0, 12 quyết định và 7 seeders Lớp A/B | `sdlc-architect` (PM tuần tự) / Draft — Self-reviewed |
