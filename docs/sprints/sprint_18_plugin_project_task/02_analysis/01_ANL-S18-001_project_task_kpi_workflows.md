# [ANL-S18-001] Phân Tích Nghiệp Vụ Chi Tiết Theo Từng Thao Tác — Quản Lý Dự Án, Việc Hàng Ngày, Lặp Lại & Liên Thông KPI (`project-task`)

> **Điểm Review 1 của Chủ dự án / Khách hàng:** Tài liệu này được chuẩn hóa theo [BA_ANALYSIS_TEMPLATE.md](../../../system/templates/BA_ANALYSIS_TEMPLATE.md) và là **một trong hai điểm review trọng tâm** (cùng [DES-UI-S18-001](../06_designs/ui/01_DES-UI-S18-001_project_task_ui_ux.md) — **Điểm Review 2**). Toàn bộ **16 luồng (`FL01`–`FL16`) / 77 thao tác (`FL01-S01`..`FL16-S04`)** được đặc tả đủ 8 cột kèm trọn bộ công thức `PM-01..05` & `KPI-WRK-01..07` (§1.5) và **4 Phụ lục Gói Khởi tạo DN nhỏ (SME Starter & Test Pack)**.

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `ANL-S18-001` / Phân tích nghiệp vụ (BA — Điểm Review 1) / Sprint 18 (`sprint_18_plugin_project_task`) |
| Trạng thái / phiên bản / cập nhật | In Review — Pending Owner Review (Self-reviewed) / `1.0` / `2026-12-28` |
| Owner / reviewer | `sdlc-ba` (PM thực hiện tuần tự theo vai trò) / Self-reviewed; Pending Owner Review |
| Đầu vào | [RAW-S18-001](../01_raw_notes/01_RAW-S18-001_project_task_management_requirements.md) (v0.3), [BENCH-S18-001](../03_benchmarks/01_BENCH-S18-001_project_task_jira_redmine_benchmarks.md) (v0.2), [CONF-S18-001](../04_confirmation/01_CONF-S18-001_sprint_18_scope_and_ac.md) (v1.0 APPROVED + Delta v1.1 Pending) |
| Đọc trước / đọc tiếp | Đọc trước: [00_READING_GUIDE.md](../00_READING_GUIDE.md) -> [RAW-S18-001](../01_raw_notes/01_RAW-S18-001_project_task_management_requirements.md) / Đọc tiếp: [CONF-S18-001](../04_confirmation/01_CONF-S18-001_sprint_18_scope_and_ac.md) -> [DES-UI-S18-001](../06_designs/ui/01_DES-UI-S18-001_project_task_ui_ux.md) (Điểm Review 2) |

---

## 1. Bối Cảnh, Phạm Vi, Vai Trò, Trạng Thái & Bộ Công Thức `PM / Task-to-KPI`

### 1.1. Bối Cảnh, 3 Không Gian Công Việc & 4 Mô Hình Vận Hành
Module **`project-task` (Module #14 in-process trong Modular Monolith SME theo `ADR-S22-001` 1.0)** kết hợp chiều sâu Jira + Redmine với hệ điều hành **Việc Hàng ngày, Tác vụ Lặp lại (`Daily Shift Runbook`) & Động cơ Liên thông KPI (`Task-to-KPI -> kpi S11`)** trên **3 Không gian Công việc độc lập**:
1. **`PROJECT_WORKSPACE`**: Dự án/Hợp đồng có ngày bắt đầu–kết thúc, ngân sách, cột mốc (`AGILE_SCRUM`, `KANBAN`, `WATERFALL_GANTT`, `HYBRID`).
2. **`DEPARTMENT_ROUTINE_STREAM`**: Luồng công việc thường xuyên liên tục gắn trực tiếp `department_id`/`branch_id` (Kế toán, HCNS, Kho, Cửa hàng, Trực ca) — **không ép tạo dự án giả**.
3. **`DAILY_DIRECT_AND_MY_DAY`**: Giao việc nhanh 1 chạm (`Quick Dispatch`), phiếu phối hợp liên phòng ban (`Inter-Dept Request` kèm `Internal CSAT`), và bảng kế hoạch ngày cá nhân (`My Day` & `Shift Handover`).

- **Trong phạm vi (`In-Scope`):** 12 nhóm tính năng tại `CONF-S18-001` §2.1 + Gói Khởi tạo DN nhỏ 2 lớp (`Q20`–`Q23`, `AC-33`–`AC-36`).
- **Ngoài phạm vi (`Out-of-Scope`):** tích hợp hai chiều Git/CI-CD webhook; dự toán bóc tách khối lượng xây lắp `BOQ`; trợ lý AI dự báo trễ hạn ML; cổng khách hàng ngoài white-label.

### 1.2. Ma Trận Vai Trò, Quyền Hạn & Phạm Vi Dữ Liệu (`Actors & Data Scope`)

| Vai trò (Actor) | Mã vai trò | Phạm vi dữ liệu | Thao tác chính được phép | Giới hạn / Bất kiêm nhiệm (`SoD`) |
| :--- | :--- | :--- | :--- | :--- |
| Quản trị PMO | `pmo_admin` | `ALL` | Quản lý `Project Templates`, `Tracker`, `Workflow`, Ma trận `Role x Tracker x Status`, `Standard Weight Catalog`, Automation Rules, SME Starter Pack | Không tự duyệt `Baseline CR` của chính mình nếu có vai trò thực thi |
| Quản lý dự án (`PM`) | `project_manager` | `PROJECT` | Tạo dự án/WBS/Sprint/Gantt, chốt `Baseline`, tạo `PR` mua sắm, nghiệm thu Milestone, xuất báo cáo tiến độ | Không tự duyệt `Baseline CR` vượt ngưỡng DOA |
| Trưởng phòng / Đơn vị | `dept_manager` | `DEPT / BRANCH` | Quản lý `Department Routine Stream`, `Backup Matrix`, duyệt `Weekly Batch & Spot-Check 10–20%`, duyệt `Worklog` ngoại lệ | Không tự duyệt phiên định kỳ do mình trực tiếp thực hiện |
| Trưởng nhóm (`Lead`) | `team_lead` | `PROJECT / DEPT` | Sắp xếp Backlog, lập Sprint, cân bằng tải `Workload Heatmap`, gán việc nhanh `Quick Dispatch`, duyệt lý do `Blocked` | Tuân thủ `Assignee != Reviewer` khi nghiệm thu KPI |
| Người thực thi (`Assignee`) | `assignee_executor` | `OWN / PROJECT` | Thực hiện `My Day`, bắt đầu việc, hoàn thành Checklist `DoD`, gửi `IN_REVIEW`, log `Worklog`, xin `Baseline CR` | Không sửa `baseline_*` khi thoát `TO_DO`; không tự `Accept` tính KPI |
| Người nghiệm thu (`QA / Reviewer`) | `reviewer_qa` | `PROJECT / DEPT` | Kiểm tra kết quả, chấm `Q_i`, chuyển `ACCEPTED` hoặc trả `REOPENED` kèm mức độ lỗi | **Bắt buộc `reviewer_user_id != assignee_user_id`** (`SoD`) |
| Nhân viên trực ca / kho | `shift_operator` | `OWN / BRANCH` | Tick `Daily Shift Runbook`, chụp ảnh/số đo hiện trường trong khung giờ, bàn giao ca `Shift Handover` | Bị khóa tick bù sau `expiration_cutoff` (`Auto-Expire`) |
| Nhân viên Service Desk | `service_desk_agent` | `DEPT / QUEUE` | Xử lý Ticket SLA, tạm dừng SLA chờ khách hàng, leo thang sự cố | Không tự đóng `DUPLICATE` để né phạt SLA khi chưa có lý do |
| Kiểm toán / HR KPI | `hr_kpi_auditor` | `ALL` | Cấu hình `KPI Mix Profiles`, xem `TaskKpiLedgerSnapshot`, đẩy `KPI Actuals` sang `kpi` (S11), kiểm tra Audit 4 tầng | `Read-Only` trên dữ liệu thực thi gốc; snapshot bất biến |

### 1.3. Ranh Giới Tích Hợp Liên Module (`Modular Monolith SME — In-Process`)
Mọi giao tiếp đồng bộ dùng interface CDI trong package `api/` (DTO `record`, cấm lộ `@Entity`); bất đồng bộ dùng `ModuleEventPublisher` / `module_outbox_events` (idempotent qua `pt_inbox_events`). Cấm REST nội bộ, gRPC hay Kafka data plane.

| Module / Nền tảng | Dữ liệu / Trách nhiệm | Chiều tích hợp với `project-task` | Xử lý khi module đích `INACTIVE` / chưa cài |
| :--- | :--- | :--- | :--- |
| Core (`IAM / Org / Registry`) | `tenant_id`, RBAC, Data Scope, `ModuleRegistry` | Đọc `TenantContext`, `IamDirectoryApi`, `ScopeProjectionService` | Nền tảng luôn bật |
| `employee` (S07) | Nhân sự, phòng ban, chức vụ, quản lý trực tiếp | Đọc CDI `api/` (phân trang trọn vẹn) | Khóa giao việc thiếu hồ sơ nhân sự |
| `form` (S08) | Biểu mẫu 3 tầng (`GRID`, `IMAGE_UPLOAD`, `FILE_UPLOAD`) | `FormDefinitionQueryApi` (**đã có thật**) | Fallback khung trường lõi KPI mặc định |
| `workflow` (S08) | Phê duyệt `DOA/SoD` (8 key `project_task.*`) | `WorkflowProjectTaskDefinitionSeeder` (`PROPOSED`) | Khóa gửi duyệt `Baseline CR`/`Charter`, báo rõ |
| `attendance` (S09) | Ca làm việc, ngày lễ, nghỉ phép đã duyệt, giờ công thực tế & OT | CDI `api/` (**PROPOSED**) cho `Working Calendar`, `Auto-Substitution`, `Worklog Cross-Check` | Dùng lịch T2–T6 mặc định; tạm tắt đối chiếu công & nghỉ phép tự động |
| `payroll` (S10) | Tiếp nhận giờ công dự án `Billable/Non-billable` | Phát `project_task.timesheets.period_closed` (**PROPOSED**) | Vẫn khóa & xuất Excel Timesheet |
| `kpi` (S11) | Nhận chỉ số `KPI-WRK-01..07` + link minh chứng | Phát `project_task.kpi_actuals.computed` (**PROPOSED**) | Vẫn đóng băng `TaskKpiLedgerSnapshot` & xuất PDF đối soát |
| `office-webapp` (S12) | Đính kèm/xem trước PRD, bản vẽ, biên bản | Proxy tài liệu đính kèm | Lưu file cơ bản qua hệ thống tệp |
| `document-template` (S16) | Kết xuất PDF/DOCX/XLSX & email (6 mẫu `PT_TPL_*`) | `DocumentOutputApi`, `DocumentEmailApi` (**đã có thật**) | Khóa nút in/gửi mẫu, giữ luồng nghiệp vụ |
| `crm` (S14) / `purchasing` (S15) / `accounting` (S17) | Hợp đồng thắng, `PR/PO` vật tư, `Milestone Billing / Project P&L` | Outbox 2 chiều (**PROPOSED**) | Cho phép tạo dự án thủ công & ghi nhận chi phí cơ bản |
| `in-app-notification` | Nhắc hạn, `SLA 75/90/100%`, `Auto-Substitution`, `Reopen` | Outbox `module_outbox_events` | Bỏ qua thông báo, không rollback nghiệp vụ |

### 1.4. Mô Hình Trạng Thái (`Entity State Machines`)

| Đối tượng | Chuỗi trạng thái | Điều kiện chuyển & Ai thực hiện | Sửa / Xóa |
| :--- | :--- | :--- | :--- |
| `WorkContainer` | `DRAFT` -> `ACTIVE` -> `ON_HOLD` -> `COMPLETED` / `CANCELLED` | `PM` / `dept_manager` | Cấm xóa khi đã có `WorkItem` |
| `Sprint` | `FUTURE` -> `ACTIVE` (chụp `Commitment`) -> `CLOSED` | `team_lead` / `PM` | Không sửa `Commitment` sau `Start` |
| `Milestone` | `PLANNED` -> `IN_PROGRESS` -> `PENDING_ACCEPTANCE` -> `ACCEPTED` / `CANCELLED` | `PM` + ký duyệt biên bản (nếu `is_billing`) | Cấm xóa khi đã `ACCEPTED` |
| `WorkItem` | `StatusCategory`: `TO_DO` -> `IN_PROGRESS` <-> `WAITING_BLOCKED` -> `IN_REVIEW` -> `DONE` (`Resolution` bắt buộc) / `CANCELLED` | `Assignee` chỉ tới `IN_REVIEW`; `Reviewer != Assignee` mới vào `DONE` | Khóa `baseline_*` khi thoát `TO_DO` |
| `BaselineChangeRequest` | `DRAFT` -> `PENDING_APPROVAL` -> `APPROVED` (`RESET_KPI`/`KEEP_KPI`) / `REJECTED` | `workflow` (`Maker != Checker`) | Bất biến sau quyết định |
| `DailyShiftRunbook` | `OPEN` -> `IN_PROGRESS` -> `SUBMITTED` -> `VERIFIED` / `EXPIRED_MISSED` / `SPOT_CHECK_FAILED` | Quá `expiration_cutoff` tự khóa `EXPIRED_MISSED` | Cấm tick bù sau khóa |
| `RecurringOccurrence` | `SCHEDULED` -> `SUBSTITUTED` (nếu nghỉ phép) -> `DONE` / `MISSED_OCCURRENCE` | Scheduler `attendance` (S09) + `Auto-Expire` | Cấm xóa lịch sử |
| `WeeklyRoutineSignOff` | `PENDING_REVIEW` -> `SPOT_CHECKING` -> `APPROVED_BATCH` / `REJECTED_PENALIZED` | Chọn ngẫu nhiên `10–20%` phiên có minh chứng | Bất biến sau `APPROVED_BATCH` |
| `ServiceTicket` | `NEW` -> `TRIAGED` -> `IN_PROGRESS` <-> `WAITING_FOR_REQUESTER` (pause SLA) -> `RESOLVED` -> `CLOSED` | Kiểm `First Response` & `Resolution SLA` | Giữ lịch sử đồng hồ SLA |
| `TaskKpiLedgerSnapshot` | `PREVIEW` -> `FROZEN` -> `SYNCED_KPI` | Chốt kỳ tạo snapshot bất biến (`Append-only`) | **Cấm sửa/xóa** (chỉ bút toán điều chỉnh kỳ sau) |

### 1.5. Bộ Công Thức, Ngưỡng Nghiệp Vụ & Chống Gian Lận 7 Tầng

1. **5 Chỉ số Điều hành (`PM-01`–`PM-05`):**
   - `PM-01 SPI = EV_progress / PV_baseline` (`< 1.0` cảnh báo chậm tiến độ).
   - `PM-02 Milestone On-Time % = Milestone ACCEPTED đúng hạn / Tổng Milestone đến hạn * 100%`.
   - `PM-03 Scope Creep / Sprint Churn % = (Points_Added + Points_Removed sau Start) / Committed_Points * 100%`.
   - `PM-04 Resource Utilization % = (Project_Hours + Routine_Hours) / (Attendance_Hours - Leave_Hours) * 100%` (`> 110%` báo đỏ).
   - `PM-05 Bottleneck & Missed Rate = AVG(Aging Hours tại IN_REVIEW/BLOCKED)` và `Missed Occurrences / Total Occurrences * 100%`.
2. **7 Công thức `Task-to-KPI` (`KPI-WRK-01`–`KPI-WRK-07`):**
   - **`KPI-WRK-01 Weighted OTD %`:** `SUM(W_i * F_time_i) / SUM(W_i) * 100%`; với `F_time_i`: đúng hạn `= 1.0`; trễ `<= 1 ngày làm việc (hoặc <= 15%)` `= 0.7`; trễ `> 1 đến <= 3 ngày` `= 0.4`; trễ `> 3 ngày` hoặc `Overdue Open` tại ngày chốt kỳ `= 0.0`. Loại trừ `WONT_DO/DUPLICATE` và thời gian `BLOCKED_EXTERNAL` đã duyệt.
   - **`KPI-WRK-02 Accepted Weighted Output`:** `SUM(W_i * R_contrib_i * Q_i)` với `SUM(R_contrib) == 100%`, `Q_i in [0.5, 1.2]` (mặc định `1.0`). Áp `Double-Count Guard` (cấm cộng trùng Story cha + Sub-task con).
   - **`KPI-WRK-03 Effort Efficiency %`:** `MIN(Cap, SUM(H_est_i) / SUM(H_actual_i) * 100%)` với `Cap = 120%` (tắt nếu phòng ban không log Worklog).
   - **`KPI-WRK-04 FTR % & Weighted Rework Ratio`:** `FTR = Task đạt ngay lần đầu (reopen_count = 0) / Tổng task trình * 100%`; `ReworkRatio = (SUM(ReopenPenalty) + SUM(BugWeight)) / MAX(1, SUM(W_i))` với `Critical=5, High=3, Medium=1, Low=0.25` (`LOWER_IS_BETTER`).
   - **`KPI-WRK-05 SLA Compliance %`:** `Ticket đạt cả First Response & Resolution SLA / Tổng Ticket đóng hợp lệ * 100%` (loại `DUPLICATE/CANCELLED`).
   - **`KPI-WRK-06 PM Delivery & EVM Score`:** Tổng hợp `% Milestone đúng hạn`, `SPI` bình quân có trọng số hợp đồng/ngân sách, `CPI` (nếu nối `accounting` S17).
   - **`KPI-WRK-07 Daily & Routine Discipline %`:** `SUM(W_j * C_window_j * C_verify_j) / SUM(W_j) * 100%`; với `C_window`: đúng khung giờ `= 1.0`, muộn trước khóa `= 0.5`, `MISSED_OCCURRENCE` `= 0.0`; `C_verify`: đạt `= 1.0`, phát hiện tick khống khi hậu kiểm `= -3.0` (`Spot-Check Penalty 3x` và nâng mẫu cá nhân lên `50%` trong 4 tuần). Loại phiên nghỉ phép đã chuyển `Auto-Substitution`.
3. **Tỷ trọng Hỗn hợp (`KPI Source Mix`):** Dự án/R&D `80% Project / 20% Routine`; Back-office `30% Ad-hoc / 70% Routine`; Ca/Kho/Cửa hàng `10% Ad-hoc / 90% Runbook`.
4. **Cuộn WBS (`Weighted Rollup`):** `start_date = MIN(con)`, `due_date = MAX(con)`, `est_hours = SUM(con)`, `done_ratio = SUM(done_i * est_i) / MAX(1, SUM(est_i))`.
5. **Tách 2 lớp dữ liệu & `SoD` đội siêu nhỏ:** Lớp A (`is_demo_data = false`, 0 giao dịch giả); Lớp B (`is_demo_data = true` / `DEMO-*`, reset chỉ xóa bản ghi mẫu). `sod_relaxed_small_team = false` mặc định; bật `true` bắt buộc lý do `>= 20` ký tự + log `CRITICAL`.

---

## 2. Danh Mục 16 Luồng Nghiệp Vụ (`Business Flow Index`)

| Mã luồng | Tên luồng nghiệp vụ | Vai trò chính | Kết quả sau luồng | Nền tảng | Liên kết `US / BR / AC` |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `FL01` | Templates, `Tracker`, Workflow Jira, Ma trận Redmine & Trọng số | `pmo_admin` | Nền tảng cấu hình chuẩn hóa | Desktop | `US-WRK-01..03`, `BR-W02..04`, `AC-01/04/05` |
| `FL02` | Tạo Dự án, Nested Sub-project, `CRM` & `Dept Routine Stream` | `project_manager`, `dept_manager` | Không gian công việc + `Project Charter` | Desktop | `US-WRK-04..06/36`, `BR-W01/23`, `AC-01/02/12/27` |
| `FL03` | Phân rã WBS, Gantt (`FS/SS/FF/SF`), `Baseline Lock` & `CR` | `project_manager`, `team_lead` | Lịch đường găng, Baseline bất biến | Desktop | `US-WRK-07/08/16`, `BR-W05/06/08/09`, `AC-06/07` |
| `FL04` | Agile `Backlog`, `Sprint`, `Scope Change` & `Kanban WIP` | `team_lead`, `assignee_executor` | Sprint Baseline, Velocity, Burndown | Desktop | `US-WRK-09/10`, `BR-W02`, `AC-08` |
| `FL05` | Thực thi Vòng đời `WorkItem`, `Blocked`, Nghiệm thu `SoD` & `Reopen` | `assignee_executor`, `reviewer_qa` | Hoàn thành có kiểm soát & tính KPI | Desktop | `US-WRK-14/15/17`, `BR-W03/07/15/16`, `AC-04/16/18` |
| `FL06` | `My Day`, `Quick Dispatch`, `Inter-Dept CSAT`, `Handover` & Thế chỗ | `assignee_executor`, `dept_manager` | Vận hành hàng ngày thông suốt | Desktop & Mobile | `US-WRK-31..33`, `BR-W23/25/28`, `AC-27/29/30` |
| `FL07` | 4 Mô hình Lặp lại, `Runbook Ca`, `Auto-Expire` & `Spot-Check` | `dept_manager`, `shift_operator` | Phiếu Runbook gộp, duyệt tuần + hậu kiểm | Desktop & Mobile | `US-WRK-22/34/35`, `BR-W24/26/27`, `AC-14/28/29/31` |
| `FL08` | `Service Desk Ticket` & `Dual SLA Clocks` | `service_desk_agent`, `pmo_admin` | Ticket SLA Pause & báo cáo `KPI-WRK-05` | Desktop | `US-WRK-23`, `BR-W10/18`, `AC-15` |
| `FL09` | `Workload Heatmap`, `Worklog Timer`, Đối soát `S09` & Đẩy `S10/S17` | `team_lead`, `assignee_executor` | Cân bằng tải & khóa giờ công | Desktop & Mobile | `US-WRK-11/18/19`, `BR-W11/12`, `AC-09/10/11` |
| `FL10` | `RAID Log`, Mua sắm `S15`, Nghiệm thu Milestone & Cockpit | `project_manager`, `dept_manager` | Liên thông `PR/PO`, xuất hóa đơn & báo cáo | Desktop | `US-WRK-20/21/28`, `BR-W20`, `AC-12/13` |
| `FL11` | Động cơ `Task-to-KPI` (7 công thức), `Snapshot` & Đẩy `kpi` S11 | `hr_kpi_auditor`, Hệ thống | Snapshot bất biến + minh chứng | Desktop | `US-WRK-24..26`, `BR-W13..19`, `AC-17..21/32` |
| `FL12` | `Automation Rules`, Kiểm toán 4 tầng & Chính sách Tenant | `pmo_admin`, `hr_kpi_auditor` | Quy tắc không lặp vô hạn + audit 4 tầng | Desktop | `US-WRK-27/29`, `BR-W22/31`, `AC-22/24` |
| `FL13` | Biểu mẫu động (`form` S08) & Xuất tài liệu (`document-template` S16) | `pmo_admin`, `project_manager` | Form 3 tầng khóa lõi + PDF/Email | Desktop & Mobile | `US-WRK-04`, `BR-W21`, `AC-03/13` |
| `FL14` | JQL Filter, `Sticky Table`, `Bulk Edit` & `Context Menu` | Tất cả vai trò | Bảng 100 dòng/trang đồng bộ URL | Desktop | `US-WRK-12/13`, `AC-23/24` |
| `FL15` | Trải nghiệm Di động Ionic (`390x844`, `>= 40px`) | `shift_operator`, `assignee_executor`, `dept_manager` | Thực thi & duyệt hiện trường | Mobile | `US-WRK-30`, `AC-25` |
| `FL16` | Gói Khởi tạo DN nhỏ & Dữ liệu mẫu test 2 lớp (`Minh An`) | Hệ thống, `pmo_admin` | Lớp A sẵn sàng; Lớp B nạp/reset sạch | Desktop | `US-WRK-37..40`, `BR-W29..32`, `AC-33..36` |

---

## 3. Đặc Tả Chi Tiết Từng Luồng Theo Từng Thao Tác (`77 Thao Tác: FL01-S01 .. FL16-S04`)

### 3.1. `FL01` — Cấu Hình `Project Templates`, `Tracker`, Workflow Jira, Ma Trận Redmine & Trọng Số
- **Mục tiêu:** Thiết lập luật chơi chung (mẫu dự án, loại đầu việc, quy trình trạng thái, phân quyền trường và trọng số chuẩn) mà không rơi vào "rừng Scheme" phức tạp.
- **Điều kiện tiên quyết:** Vai trò `pmo_admin`; module `project-task` đang `ACTIVE`.
- **Kết quả sau luồng:** Các mẫu, workflow, ma trận `Role x Tracker x Status` và danh mục trọng số sẵn sàng áp dụng.
- **Liên kết:** `US-WRK-01..03`, `BR-W02..04`, `AC-01`, `AC-04`, `AC-05`.

```mermaid
flowchart LR
    S01["FL01-S01: Project Templates"] --> S02["FL01-S02: Tracker"]
    S02 --> S03["FL01-S03: Workflow Jira"]
    S03 --> S04["FL01-S04: Ma trận Redmine"]
    S04 --> S05["FL01-S05: Trọng số chuẩn"]
```

**Bảng Thao Tác Chi Tiết (`FL01`):**

| Mã thao tác (OP ID) | Vai trò & Nền tảng | Điểm vào / Ngữ cảnh màn hình | Thao tác cụ thể của người dùng | Dữ liệu đầu vào & Ràng buộc nghiệp vụ | Xử lý hệ thống & Tích hợp | Kết quả hiển thị & Trạng thái sau thao tác | Nhánh lỗi & Ngoại lệ |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL01-S01` | `pmo_admin` · Desktop | Cài đặt -> Mẫu Dự án (`Templates`) | Bấm **Tạo/Sửa mẫu dự án**, bật/tắt module (`Sprint`, `Kanban`, `Gantt`, `Timesheet`, `SLA`, `Billing`), bấm **Lưu** | Tên mẫu, mã duy nhất, kiểu vận hành (`AGILE_SCRUM`/`KANBAN`/`WATERFALL_GANTT`/`OPERATIONS_DESK`) | Lưu `pt_project_templates` theo `tenant_id`, xóa cache mẫu | Mẫu xuất hiện khi khởi tạo dự án mới | Trùng mã mẫu -> `409`; chưa chọn module -> lỗi inline |
| `FL01-S02` | `pmo_admin` · Desktop | Cài đặt -> Loại công việc (`Trackers`) | Bấm **Thêm loại việc**, đặt cờ `Tính KPI`, `Bắt buộc SoD`, biểu mẫu `form` liên kết, bấm **Lưu** | Mã `Tracker` duy nhất (`EPIC/STORY/TASK/BUG/TICKET/DELIVERABLE/RUNBOOK/SUBTASK`) | Lưu `pt_trackers`, gắn cờ `requires_kpi_acceptance` | Danh mục Tracker sẵn sàng gắn vào workflow | Xóa Tracker đã có công việc -> chặn `409` |
| `FL01-S03` | `pmo_admin` · Desktop | Cài đặt -> Quy trình Trạng thái | Tạo trạng thái ánh xạ vào `StatusCategory`, cấu hình `Resolution` bắt buộc, `Conditions`, `Validators`, `Transition Screen`, `Post-Functions`, bấm **Xuất bản** | Mỗi trạng thái thuộc 1 `StatusCategory` chuẩn; vào `DONE`/`CANCELLED` bắt buộc chọn `Resolution` | Lưu `pt_workflow_defs` + `pt_workflow_transitions` | Sơ đồ luồng hiển thị rõ các bước chuyển & kiểm tra hợp lệ | Không có đường tới `DONE` -> cảnh báo/chặn xuất bản |
| `FL01-S04` | `pmo_admin` · Desktop | Cài đặt -> Ma trận Phân quyền Trường | Chọn `Tracker`, tick `READ_ONLY`/`REQUIRED`/`EDITABLE` theo từng ô `(Role x Status)` cho các trường `due_date`, `estimated_hours`, `story_points`, `weight`, bấm **Lưu ma trận** | Khóa mặc định `baseline_*` là `READ_ONLY` với `assignee_executor` khi rời `TO_DO` | Lưu `pt_field_permission_matrix`, áp dụng cả UI lẫn API backend | Backend & UI đồng bộ khóa trường theo đúng vai trò/trạng thái | Thiếu cấu hình -> dùng quy tắc chặt mặc định |
| `FL01-S05` | `pmo_admin` · Desktop | Cài đặt -> Định mức Trọng số Chuẩn | Thêm/sửa khung điểm `Standard Task Weight` (VD: Nhỏ `1`, TB `3`, Lớn `5`, Rất lớn `8`) để chống xé task ảo, bấm **Lưu** | Điểm `> 0`, gắn `Tracker` và khung giờ ước lượng tham khảo | Lưu `pt_weight_catalog` | Hiển thị gợi ý điểm khi tạo đầu việc mới | Trọng số âm/bằng `0` -> lỗi inline |

### 3.2. `FL02` — Khởi Tạo `Project Workspace`, Nested Sub-project, `CRM` & `Department Routine Stream`
- **Mục tiêu:** Tạo nhanh cả không gian dự án/hợp đồng lẫn luồng việc thường xuyên phòng ban không cần dự án giả.
- **Điều kiện tiên quyết:** Đã có mẫu dự án hoặc danh mục phòng ban `org-structure`.
- **Kết quả sau luồng:** Dự án/Luồng phòng ban hoạt động kèm `Project Charter` và `Billing Milestones` (nếu từ `CRM`).
- **Liên kết:** `US-WRK-04..06`, `US-WRK-36`, `BR-W01`, `BR-W23`, `AC-01`, `AC-02`, `AC-12`, `AC-27`.

```mermaid
flowchart LR
    S01["FL02-S01: Tạo Project / Sub-project"] --> S04["FL02-S04: Project Charter (form)"]
    S02["FL02-S02: Tự sinh từ CRM Won"] --> S04
    S04 --> S05["FL02-S05: Duyệt & Xuất PDF"]
    S03["FL02-S03: Dept Routine Stream"]
```

**Bảng Thao Tác Chi Tiết (`FL02`):**

| Mã thao tác (OP ID) | Vai trò & Nền tảng | Điểm vào / Ngữ cảnh màn hình | Thao tác cụ thể của người dùng | Dữ liệu đầu vào & Ràng buộc nghiệp vụ | Xử lý hệ thống & Tích hợp | Kết quả hiển thị & Trạng thái sau thao tác | Nhánh lỗi & Ngoại lệ |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL02-S01` | `project_manager` · Desktop | Không gian -> Dự án -> Ngăn Tạo mới | Bấm **Tạo dự án**, chọn `Template`, (tùy chọn) chọn `Dự án cha`, tick `Kế thừa thành viên`, nhập PM, ngày dự kiến, bấm **Lưu** | Mã dự án duy nhất, ngày kết thúc `>=` ngày bắt đầu | Lưu `pt_work_containers` (`PROJECT_WORKSPACE`), kế thừa `pt_container_members` nếu bật | Dự án xuất hiện đúng nhánh cây mẹ-con với module theo mẫu | Trùng mã -> `409`; chu trình cha-con -> `400` |
| `FL02-S02` | Hệ thống (tự động) · Desktop | Danh sách Dự án (nhãn `Từ hợp đồng`) | Không bấm tay; khi `crm` (S14) phát `crm.contract.won`, hệ thống tự sinh Dự án triển khai & các `Billing Milestones` | Idempotent theo `event_id` trong `pt_inbox_events` | Tạo `pt_work_containers`, ánh xạ `crm_contract_id`, sinh `pt_milestones` (`is_billing=true`) | Dự án mới hiện ở trạng thái `Nháp / Chờ kích hoạt` kèm thông báo cho PM | `crm` tắt/chưa nối -> bỏ qua, tạo thủ công bình thường |
| `FL02-S03` | `dept_manager` · Desktop | Không gian -> Luồng Phòng ban -> Tạo mới | Bấm **Tạo luồng việc phòng ban**, gắn phòng ban/chi nhánh/cửa hàng, chọn lịch làm việc & ca (`attendance` S09), bấm **Lưu** | `container_type = DEPARTMENT_ROUTINE_STREAM`, không cần ngày kết thúc/hợp đồng | Lưu `pt_work_containers`, gắn `department_id` & `branch_id` | Luồng xuất hiện ngay trên cây phòng ban, sẵn sàng tạo `RecurringTemplate` | Thiếu phòng ban -> lỗi inline |
| `FL02-S04` | `project_manager` · Desktop | Dự án -> Thẻ `Project Charter` | Điền mục tiêu, phạm vi, ngân sách, cột mốc chính và các trường tùy biến qua biểu mẫu động (`form` S08), bấm **Lưu & Gửi duyệt** | Lưu `form_id`, `form_version`, `custom_fields_data JSONB`; khóa trường lõi | Khởi tạo `workflow` `project_task.charter` nếu vượt ngưỡng ngân sách | Trạng thái `Chờ duyệt` hoặc `Đang triển khai` nếu dưới ngưỡng | Thiếu trường bắt buộc -> lỗi inline 1 nơi |
| `FL02-S05` | `dept_manager`, `project_manager` · Desktop | Dự án -> Ngăn `?drawer=doc-output` | Sau khi duyệt Charter, bấm **Xuất PDF Project Charter** (chọn mẫu `PT_TPL_CHARTER`), tải xuống hoặc gửi email đội dự án | Kiểm quyền `read` dự án | Gọi `DocumentOutputApi` / `DocumentEmailApi` (`document-template` S16) | Hiển thị bản xem trước PDF có `QR Verify` | `document-template` tắt -> khóa nút xuất, báo rõ |

### 3.3. `FL03` — Phân Rã WBS, Gantt (`FS/SS/FF/SF`), `Baseline Lock` & `Baseline Change Request`
- **Mục tiêu:** Hoạch định tiến độ WBS/Gantt chặt chẽ, chống chu trình lặp, khóa kế hoạch gốc và kiểm soát mọi lần lùi hạn.
- **Điều kiện tiên quyết:** Dự án đang ở chế độ có `Gantt/WBS`.
- **Kết quả sau luồng:** Đường găng chính xác, `% Done` cuộn trọng số, Baseline khóa bất biến và `Baseline CR` có lưu vết.
- **Liên kết:** `US-WRK-07`, `US-WRK-08`, `US-WRK-16`, `BR-W05`, `BR-W06`, `BR-W08`, `BR-W09`, `AC-06`, `AC-07`.

```mermaid
flowchart LR
    S01["FL03-S01: WBS & Shared Milestone"] --> S02["FL03-S02: Dependency & Cycle Guard"]
    S02 --> S03["FL03-S03: Critical Path & Rollup"]
    S03 --> S04["FL03-S04: Auto-Reschedule Preview"]
    S03 --> S05["FL03-S05: Chốt Baseline Lock"]
    S05 --> S06["FL03-S06: Baseline Change Request"]
```

**Bảng Thao Tác Chi Tiết (`FL03`):**

| Mã thao tác (OP ID) | Vai trò & Nền tảng | Điểm vào / Ngữ cảnh màn hình | Thao tác cụ thể của người dùng | Dữ liệu đầu vào & Ràng buộc nghiệp vụ | Xử lý hệ thống & Tích hợp | Kết quả hiển thị & Trạng thái sau thao tác | Nhánh lỗi & Ngoại lệ |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL03-S01` | `project_manager`, `team_lead` · Desktop | Dự án -> Thẻ WBS / Danh sách | Tạo `Phase -> Milestone -> Task -> Sub-task`; với dự án mẹ có thể tick **Chia sẻ Milestone xuống dự án con**, bấm **Lưu** | `parent_id` cùng `tenant_id`; `Milestone` chia sẻ chỉ `PM` dự án mẹ chốt cuối | Lưu `pt_work_items` & `pt_milestones`, kiểm phạm vi cây phân cấp | Cây WBS hiển thị đúng cấp bậc và biểu tượng cột mốc dùng chung | Gắn Milestone ngoài cây -> chặn `403` |
| `FL03-S02` | `project_manager` · Desktop | Dự án -> Thẻ Gantt | Kéo nối hoặc chọn thêm phụ thuộc giữa 2 việc (`FS`/`SS`/`FF`/`SF` + `lag_days`), bấm **Tạo liên kết** | Không tạo vòng lặp (`A -> B -> A`) | Chạy DFS kiểm chu trình đồ thị; lưu `pt_work_item_relations` | Đường mũi tên phụ thuộc hiển thị ngay trên biểu đồ Gantt | Phát hiện vòng lặp -> chặn `422 PT_CIRCULAR_DEPENDENCY` |
| `FL03-S03` | `project_manager` · Desktop | Dự án -> Thẻ Gantt | Bật **Hiện đường găng** & **Tự động cuộn tiến độ**; kiểm tổng `est_hours` và `% Done` có trọng số của `Phase`/Task cha | Theo công thức §1.5 (`Weighted Rollup`) | Tính `Critical Path` & cập nhật rollup từ lá lên gốc | Đường găng tô nổi rõ ràng, `% Hoàn thành` cha tự tính chuẩn xác | Task con `est_hours = 0` -> chia trọng số đều |
| `FL03-S04` | `project_manager` · Desktop | Dự án -> Thẻ Gantt | Kéo đổi ngày `Task A` -> bấm **Xem trước ảnh hưởng dây chuyền**, rà soát `N` việc bị đẩy theo lịch làm việc (`S09`), bấm **Áp dụng** | Giữ nguyên việc đã `DONE` hoặc có cờ `pin_manual_schedule = true` | Duyệt đồ thị phụ thuộc theo `Working Calendar`, cảnh báo xung đột | Hiển thị rõ bảng `Trước | Sau | Độ lệch` trước khi lưu | Xung đột việc ghim cố định -> cảnh báo đỏ |
| `FL03-S05` | `project_manager` · Desktop | Dự án -> Gantt / WBS -> Chốt Baseline | Bấm **Chốt kế hoạch gốc (`Lock Baseline`)**, đặt tên phiên bản (VD `BL-v1.0`), bấm **Xác nhận** | Khóa `SELECT FOR UPDATE` trên container; không cho sửa đè snapshot cũ | Lưu `pt_baseline_snapshots` & sao chép `baseline_*` trên mọi `WorkItem` | Huy hiệu `Baseline đã chốt`, kích hoạt khóa trường với `Assignee` | Đã có việc sai ngày (`start > due`) -> chặn `400` |
| `FL03-S06` | `assignee_executor`, `project_manager` · Desktop | Chi tiết việc -> Ngăn `Baseline CR` | Nhấn **Đề nghị đổi hạn / điểm**, chọn 1 trong 5 nguyên nhân & giải trình; PM/Quản lý chọn **`RESET_KPI_BASELINE`** hoặc **`KEEP_ORIGINAL_BASELINE`** rồi bấm **Duyệt** | Không tự duyệt CR do chính mình nộp (`SoD`) | Chạy `workflow` `project_task.baseline_cr`, cập nhật lịch & ghi diff Tầng 2 | Cập nhật `effective_due_date` và chỉ đổi `kpi_target` nếu chọn `RESET` | Tự duyệt -> `403 SoD`; thiếu nguyên nhân -> lỗi inline |

### 3.4. `FL04` — Agile `Product Backlog`, `Sprint`, `Scope Change` & `Kanban WIP Limit`
- **Mục tiêu:** Điều phối chu kỳ Agile minh bạch cam kết đầu kỳ, theo dõi biến động phạm vi giữa chừng và tránh nghẽn cổ chai Kanban.
- **Điều kiện tiên quyết:** Dự án bật module `Sprint` và/hoặc `Kanban`.
- **Kết quả sau luồng:** `Sprint Commitment Baseline` bất biến, cảnh báo `WIP Limit`, biểu đồ `Burndown/Velocity/CFD`.
- **Liên kết:** `US-WRK-09`, `US-WRK-10`, `BR-W02`, `AC-08`.

```mermaid
flowchart LR
    S01["FL04-S01: Backlog Ranking"] --> S02["FL04-S02: Sprint Planning & Capacity"]
    S02 --> S03["FL04-S03: Start Sprint (Commitment)"]
    S03 --> S04["FL04-S04: Scope Change & WIP Limit"]
    S04 --> S05["FL04-S05: Complete Sprint & Charts"]
```

**Bảng Thao Tác Chi Tiết (`FL04`):**

| Mã thao tác (OP ID) | Vai trò & Nền tảng | Điểm vào / Ngữ cảnh màn hình | Thao tác cụ thể của người dùng | Dữ liệu đầu vào & Ràng buộc nghiệp vụ | Xử lý hệ thống & Tích hợp | Kết quả hiển thị & Trạng thái sau thao tác | Nhánh lỗi & Ngoại lệ |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL04-S01` | `team_lead`, `project_manager` · Desktop | Dự án -> Thẻ Backlog | Kéo thả sắp xếp thứ tự ưu tiên `Backlog`, gán `Story Points` từ danh mục trọng số, lọc `Chưa ước lượng` | Chỉ việc cấp `Story/Task/Bug` được xếp vào Sprint | Cập nhật `rank_order` bền vững trên DB | Thứ tự ưu tiên giữ nguyên khi tải lại trang | Trùng vị trí -> tự tái cân bằng chỉ số rank |
| `FL04-S02` | `team_lead` · Desktop | Dự án -> Backlog -> Sprint nháp | Tạo `Sprint` (1–4 tuần), kéo hạng mục vào Sprint, đối chiếu thanh **Năng lực nhóm (`Capacity`)** đã trừ ngày nghỉ phép (`S09`) | Ngày kết thúc `>` ngày bắt đầu | Tính `SUM(est_hours)` vs `Available Team Hours` (`attendance` S09) | Thanh năng lực đổi màu cảnh báo nếu nạp vượt `100%` | `attendance` tắt -> dùng chuẩn `8h/ngày` T2–T6 |
| `FL04-S03` | `team_lead`, `project_manager` · Desktop | Dự án -> Sprint nháp | Bấm **Bắt đầu Sprint (`Start Sprint`)**, xác nhận mục tiêu Sprint | Mỗi bảng chỉ chạy 1 Sprint `ACTIVE` (hoặc theo cấu hình song song) | Chụp `committed_points` & `committed_item_ids`, đổi `ACTIVE`, khóa `baseline_*` | Sprint chuyển `Đang chạy`, mở `Burndown` từ mốc cam kết | Sprint rỗng -> chặn `400` |
| `FL04-S04` | `team_lead`, `assignee_executor` · Desktop | Dự án -> Bảng Kanban | Kéo thẻ giữa các cột (tôn trọng **`WIP Limit`** cột) hoặc thêm/rút thẻ giữa Sprint | Thẻ thêm/rút sau `Start` tự gắn cờ `ADDED_MID_SPRINT` / `REMOVED_MID_SPRINT` | Kiểm `WIP Limit`, chạy `Validators` workflow khi đổi cột | Hiện cảnh báo/chặn vượt `WIP Limit`, cập nhật chỉ số `Sprint Churn %` | Vượt `WIP Limit` (chế độ chặn) -> trả thẻ về cột cũ |
| `FL04-S05` | `team_lead`, `project_manager` · Desktop | Dự án -> Sprint -> Hoàn tất | Bấm **Hoàn tất Sprint**, chọn chuyển việc chưa xong sang Sprint mới hoặc về Backlog; xem `Burndown`, `Burnup`, `Velocity`, `CFD` | Việc chưa `ACCEPTED` tự tăng `carryover_count += 1` | Đóng Sprint `CLOSED`, ghi lịch sử vận tốc nhóm (`Velocity`) | Biểu đồ `Burndown/Velocity` cập nhật ngay & sẵn sàng Sprint mới | Sprint còn việc ở `IN_REVIEW` -> cảnh báo nhắc nghiệm thu |

### 3.5. `FL05` — Thực Thi Vòng Đời `WorkItem`, `Blocked`, Nghiệm Thu `SoD` & `Reopen`
- **Mục tiêu:** Đảm bảo chất lượng đầu ra thật qua `Validators`, `Checklist DoD`, kiểm soát `Blocked` và tách người làm với người nghiệm thu.
- **Điều kiện tiên quyết:** Đã có `WorkItem` được giao và cấu hình Workflow/SoD.
- **Kết quả sau luồng:** WorkItem đạt `ACCEPTED` (ghi nhận sản lượng KPI) hoặc `REOPENED`/`CANCELLED` có lý do rõ ràng.
- **Liên kết:** `US-WRK-14`, `US-WRK-15`, `US-WRK-17`, `BR-W03`, `BR-W07`, `BR-W15`, `BR-W16`, `AC-04`, `AC-16`, `AC-18`.

```mermaid
flowchart LR
    S01["FL05-S01: Start Progress"] --> S02["FL05-S02: WAITING_BLOCKED"]
    S01 --> S03["FL05-S03: Checklist DoD & IN_REVIEW"]
    S03 --> S04["FL05-S04: Accept (SoD) & Q_i"]
    S03 --> S05["FL05-S05: Reopen & Link Bug"]
    S01 --> S06["FL05-S06: Đóng Hủy / Trùng"]
```

**Bảng Thao Tác Chi Tiết (`FL05`):**

| Mã thao tác (OP ID) | Vai trò & Nền tảng | Điểm vào / Ngữ cảnh màn hình | Thao tác cụ thể của người dùng | Dữ liệu đầu vào & Ràng buộc nghiệp vụ | Xử lý hệ thống & Tích hợp | Kết quả hiển thị & Trạng thái sau thao tác | Nhánh lỗi & Ngoại lệ |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL05-S01` | `assignee_executor` · Desktop | Chi tiết việc / Kanban | Bấm **Bắt đầu làm (`Start Progress`)** | Không bị chặn bởi liên kết `IS_BLOCKED_BY` chưa đóng | Kiểm `Validators`, ghi `actual_started_at`, kích hoạt `Field Matrix` khóa `baseline_*` | Trạng thái `Đang thực hiện`; các trường hạn/điểm chuyển chỉ đọc với người làm | Còn blocker mở -> chặn `422` kèm mã việc chặn |
| `FL05-S02` | `assignee_executor`, `dept_manager` · Desktop | Chi tiết việc -> Ngăn `Báo tắc nghẽn` | Chọn chuyển `WAITING_BLOCKED`, nhập lý do (`CLIENT_DELAY`/`PROCUREMENT_DELAY`/`DEPENDENCY`), gắn link minh chứng; Quản lý bấm **Xác nhận miễn trừ** | Bắt buộc nhập lý do & link; chỉ miễn trừ độ trễ KPI khi Quản lý xác nhận | Ghi khoảng thời gian tạm dừng vào `pt_pause_logs`, tạm dừng đồng hồ SLA/OTD nếu được duyệt | Hiện nhãn `Đang bị chặn (Chờ xác nhận / Đã xác nhận)` | Bỏ trống lý do -> lỗi inline; tự xác nhận -> `403 SoD` |
| `FL05-S03` | `assignee_executor` · Desktop | Chi tiết việc -> Thẻ Checklist | Tích đủ `100%` mục `Definition of Done`, đính kèm minh chứng (`office-webapp` S12), kiểm tỷ lệ đóng góp cộng tác (`SUM == 100%`), bấm **Gửi nghiệm thu** | `Checklist == 100%`, `SUM(contribution_ratio) == 100%` | Kiểm `Validators`, chuyển `IN_REVIEW`, gửi thông báo cho `Reviewer` | Trạng thái `Chờ nghiệm thu`, khóa sửa nội dung chính | Checklist chưa đủ -> chặn `422`; tổng `% != 100%` -> lỗi inline |
| `FL05-S04` | `reviewer_qa`, `dept_manager` · Desktop | Chi tiết việc -> Hàng đợi Nghiệm thu | Kiểm kết quả, chấm hệ số chất lượng **`Q_i` (`0.5–1.2`)**, chọn `Resolution = COMPLETED/FIXED`, bấm **Xác nhận đạt (`Accept`)** | **`reviewer_user_id != assignee_user_id`** (`SoD`, trừ khi bật `sod_relaxed_small_team`) | Kiểm `PtSodGuard`, đổi `DONE`/`ACCEPTED`, ghi `completed_at` & sự kiện tích lũy KPI | Huy hiệu `Đã nghiệm thu`, cập nhật `Weighted Rollup` lên task cha | Tự duyệt -> `403 PT_SOD_VIOLATION`; thiếu `Q_i`/note khi `!= 1.0` -> lỗi inline |
| `FL05-S05` | `reviewer_qa` · Desktop | Chi tiết việc -> Ngăn Trả lại | Bấm **Trả lại sửa (`Reopen`)**, nhập nguyên nhân, (tùy chọn) gắn/tạo `Bug` liên kết `CAUSED_BY` chọn mức độ (`Critical/High/Medium/Low`) | Bắt buộc nhập nguyên nhân; mức độ Bug dùng cho `KPI-WRK-04` | Tăng `reopen_count += 1`, xóa `Resolution`, trả về `REOPENED`, báo `Assignee` | Hiện nhãn số lần `Reopen`, trừ điểm `FTR %` và cộng phạt `ReworkRatio` | Bỏ trống nguyên nhân -> lỗi inline |
| `FL05-S06` | `project_manager`, `team_lead` · Desktop | Chi tiết việc -> Menu ngữ cảnh | Chọn **Đóng Hủy / Trùng lặp**, chọn `Resolution` (`WONT_DO`, `DUPLICATE`, `CANCELLED_BY_CLIENT`), nhập lý do, bấm **Xác nhận** | Nếu `DUPLICATE` bắt buộc chọn mã việc gốc | Chuyển `CANCELLED`/`DONE` kèm `Resolution`, tự động loại khỏi mẫu số `OTD`/KPI | Trạng thái đóng kèm nhãn rõ lý do hủy/trùng | Thiếu mã việc gốc cho `DUPLICATE` -> lỗi inline |

### 3.6. `FL06` — `My Day`, `Quick Dispatch`, `Inter-Dept CSAT`, `Shift Handover` & `Auto-Substitution`
- **Mục tiêu:** Giải quyết trọn vẹn 70–80% khối lượng việc hàng ngày phát sinh & phối hợp chéo mà không cần mở Dự án.
- **Điều kiện tiên quyết:** Nhân sự thuộc phòng ban/ca làm việc.
- **Kết quả sau luồng:** `My Day` gọn rõ, phối hợp liên phòng ban có điểm `Internal CSAT`, giao ca thông suốt và tự động thế chỗ khi nghỉ phép.
- **Liên kết:** `US-WRK-31..33`, `BR-W23`, `BR-W25`, `BR-W28`, `AC-27`, `AC-29`, `AC-30`.

```mermaid
flowchart LR
    S01["FL06-S01: My Day & Morning Focus"] --> S02["FL06-S02: Quick Dispatch"]
    S02 --> S03["FL06-S03: Inter-Dept & CSAT"]
    S01 --> S04["FL06-S04: Shift Handover"]
    S05["FL06-S05: Auto-Substitution (S09)"] --> S01
```

**Bảng Thao Tác Chi Tiết (`FL06`):**

| Mã thao tác (OP ID) | Vai trò & Nền tảng | Điểm vào / Ngữ cảnh màn hình | Thao tác cụ thể của người dùng | Dữ liệu đầu vào & Ràng buộc nghiệp vụ | Xử lý hệ thống & Tích hợp | Kết quả hiển thị & Trạng thái sau thao tác | Nhánh lỗi & Ngoại lệ |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL06-S01` | `assignee_executor`, `shift_operator` · Desktop | Việc hôm nay (`My Day`) | Mở màn `My Day`, xem gom đủ 4 nhóm (Lặp hôm nay, Dự án đến hạn, Phối hợp mới, Quá hạn); ghim tối đa 5 việc vào **`Morning Focus`** | Lọc mặc định theo `current_user_id` & `today` | Tổng hợp `pt_work_items` + `pt_daily_runbooks` + `pt_recurring_occurrences` | Danh sách gọn mật độ cao, hiện đếm ngược khung giờ còn lại | Rỗng -> trạng thái sạch kèm CTA tạo việc nhanh |
| `FL06-S02` | `dept_manager`, `team_lead` · Desktop | `My Day` -> Ngăn Giao việc nhanh | Bấm **Giao việc nhanh**, nhập tiêu đề, người nhận, hạn trong ngày/tuần, trọng số & kết quả mong đợi, bấm **Giao ngay** | Không bắt buộc chọn `Project` (`DAILY_DIRECT_AND_MY_DAY`) | Tạo `pt_work_items` (`container_type=DAILY_DIRECT`), bắn thông báo tức thì | Việc hiện ngay trên `My Day` người nhận | Giao trúng ngày nghỉ phép (`S09`) -> cảnh báo đỏ + gợi ý người thay |
| `FL06-S03` | Tất cả vai trò · Desktop | `My Day` -> Thẻ Phối hợp liên phòng ban | Gửi phiếu nhờ phòng ban khác (VD: KD nhờ KT xuất HĐ); khi phòng nhận hoàn tất, người đặt yêu cầu xác nhận & chấm **`Internal CSAT (1–5 sao)`** | Bắt buộc chọn phòng ban nhận & nội dung kết quả cần trả | Lưu `pt_work_items` (`inter_dept_flag=true`), điểm `CSAT` chuyển thành hệ số chất lượng `Q_i` (`Mode 3`) | Phản hồi minh bạch chất lượng dịch vụ nội bộ | Người làm tự chấm `CSAT` -> chặn `403 SoD` |
| `FL06-S04` | `shift_operator`, `assignee_executor` · Desktop | `My Day` -> Ngăn Bàn giao ca | Cuối ca/cuối ngày, chọn việc còn dở -> bấm **Bàn giao ca sau**, nhập hiện trạng, chia `%` đóng góp (nếu có), chọn người nhận ca, bấm **Xác nhận** | Giữ nguyên `baseline_due_at` gốc; ghi `handover_log` | Cập nhật `pt_handover_logs`, chuyển sang `My Day` người nhận ca; xuất `Sổ Giao Ca PDF` (`S16`) | Ca sau thấy ngay ghi chú bàn giao & không bị đứt việc | Thiếu người nhận ca -> lỗi inline |
| `FL06-S05` | Hệ thống (tự động) · Desktop (giám sát) | Lịch điều phối định kỳ | Đầu ngày/đầu ca, scheduler kiểm đơn nghỉ phép (`attendance` S09); nếu `Primary` nghỉ -> tự chuyển cho `Backup 1 -> Backup 2 -> Round-Robin` | Theo `pt_backup_matrices`; cả `Primary` & `Backup 1` nghỉ thì leo tới `Backup 2` hoặc báo `dept_manager` (`EC-13`) | Đổi phiên sang `SUBSTITUTED`, ghi log, miễn phạt `OTD` người nghỉ, cộng KPI cho người thay | Thông báo rõ cho người làm thay & người quản lý | `attendance` tắt -> giữ `Primary`, hiện thông báo |

### 3.7. `FL07` — 4 Mô Hình Lặp Lại, `Daily Shift Runbook`, `Auto-Expire` & `Weekly Spot-Check`
- **Mục tiêu:** Quản lý việc định kỳ hiệu quả mà không sinh Issue rác, chặn tick bù cuối tháng và giảm tải duyệt cho quản lý.
- **Điều kiện tiên quyết:** Đã có `Department Routine Stream` hoặc `Project Workspace`.
- **Kết quả sau luồng:** Phiếu Runbook ca gộp sạch sẽ, phiên trễ tự khóa `MISSED_OCCURRENCE`, duyệt gộp tuần có hậu kiểm `10–20%`.
- **Liên kết:** `US-WRK-22`, `US-WRK-34`, `US-WRK-35`, `BR-W24`, `BR-W26`, `BR-W27`, `AC-14`, `AC-28`, `AC-29`, `AC-31`.

```mermaid
flowchart LR
    S01["FL07-S01: Mẫu 4 chế độ lặp"] --> S02["FL07-S02: Backup Matrix"]
    S01 --> S03["FL07-S03: Thực thi Runbook Ca"]
    S03 --> S04["FL07-S04: Auto-Expire Cutoff"]
    S03 --> S05["FL07-S05: Duyệt tuần & Spot-Check"]
```

**Bảng Thao Tác Chi Tiết (`FL07`):**

| Mã thao tác (OP ID) | Vai trò & Nền tảng | Điểm vào / Ngữ cảnh màn hình | Thao tác cụ thể của người dùng | Dữ liệu đầu vào & Ràng buộc nghiệp vụ | Xử lý hệ thống & Tích hợp | Kết quả hiển thị & Trạng thái sau thao tác | Nhánh lỗi & Ngoại lệ |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL07-S01` | `dept_manager` · Desktop | Luồng Phòng ban -> Mẫu việc lặp | Bấm **Tạo mẫu việc lặp**, chọn 1 trong 4 mô hình (`CALENDAR_SHIFT`, `ROLLING_AFTER_COMPLETE`, `EVENT_SOP_BUNDLE`, `DAILY_RUNBOOK_CONSOLIDATED`), đặt `Holiday Shift Policy` & `expiration_cutoff`, bấm **Kích hoạt** | Nếu `DAILY_RUNBOOK`: khai các dòng kiểm tra theo khung giờ (`08:00`, `12:00`, `17:30`) | Lưu `pt_recurring_templates` & đăng ký sinh phiên theo lịch làm việc (`S09`) | Mẫu ở trạng thái `Đang hoạt động`, hiển thị lịch 5 kỳ kế tiếp dự kiến | Thiếu khung giờ/chính sách lễ -> lỗi inline |
| `FL07-S02` | `dept_manager` · Desktop | Mẫu việc lặp -> Thẻ Người làm thay | Thiết lập **`Backup Assignee Matrix`**: `Primary -> Backup 1 -> Backup 2` (hoặc `Round-Robin`), bấm **Lưu** | `Backup != Primary`, đều đang hoạt động trong `employee` | Lưu `pt_backup_matrices` | Hiển thị chuỗi dự phòng khi nghỉ phép rõ ràng | Trùng người chính và người thay -> lỗi inline |
| `FL07-S03` | `shift_operator` · Desktop | `Runbook Ca` -> Phiếu hôm nay | Mở **1 Phiếu Runbook Ca** (thay vì 20 việc lẻ), điền số đo / đính kèm ảnh minh chứng từng khung giờ, bấm **Nộp phiếu ca** | Đang trong cửa sổ thời gian hợp lệ (`<= expiration_cutoff`) | Lưu `pt_daily_runbooks` + `pt_runbook_items`, tự tính `% Hoàn thành Ca` | Phiếu chuyển `Đã nộp`, sẵn sàng vào Bảng Nghiệm thu Tuần | Quá hạn -> chặn `422 PT_PERIOD_EXPIRED` |
| `FL07-S04` | Hệ thống (tự động) · Desktop (giám sát) | `Runbook Ca` / Việc định kỳ | Khi qua `expiration_cutoff` (VD `23:59` + 30p dung sai), scheduler tự khóa mọi phiên/dòng chưa nộp | Cấm mở lại để tick bù về sau (`Anti-Backdating`) | Chuyển trạng thái `MISSED_OCCURRENCE` (`C_window = 0.0`), cập nhật `PM-05` | Hiển thị nhãn đỏ `Bỏ lỡ kỳ`, khóa nút `Nộp`/`Hoàn thành` | Nhân sự cố gọi API nộp muộn -> `422 PT_PERIOD_EXPIRED` |
| `FL07-S05` | `dept_manager`, `reviewer_qa` · Desktop | Nghiệm thu Tuần (`Weekly Sign-off`) | Mở bảng gom toàn bộ phiên đã nộp trong tuần; kiểm tra **`10–20%` mẫu ngẫu nhiên được đánh dấu tự động (`Spot-Check`)** -> bấm **Duyệt gộp cả lô** hoặc đánh dấu **`Gian lận / Tick khống`** | Tỷ lệ lấy mẫu tối thiểu theo cấu hình (`15%` mặc định); sai phạm bắt buộc lý do | Duyệt lô -> `KPI-WRK-07`; sai phạm -> phạt **`-3x`**, ghi `pt_spot_check_audits`, tăng mẫu cá nhân lên `50%` trong 4 tuần | Toàn bộ tuần chốt sạch trong 1 click hoặc ghi phạt minh bạch (`EC-15`) | Chưa xem hết mẫu `Spot-Check` -> khóa nút `Duyệt gộp` |

### 3.8. `FL08` — `Service Desk Ticket` & `Dual SLA Clocks`
- **Mục tiêu:** Tiếp nhận và xử lý yêu cầu hỗ trợ nội bộ/CSKH theo đúng cam kết giờ làm việc (`First Response` & `Resolution`).
- **Điều kiện tiên quyết:** Đã bật module `SLA Desk` và cấu hình `SLA Policy`.
- **Kết quả sau luồng:** SLA đếm chuẩn, dừng đúng lúc, leo thang kịp thời và cấp số liệu cho `KPI-WRK-05`.
- **Liên kết:** `US-WRK-23`, `BR-W10`, `BR-W18`, `AC-15`.

```mermaid
flowchart LR
    S01["FL08-S01: SLA Policy"] --> S02["FL08-S02: Portal Ticket"]
    S02 --> S03["FL08-S03: Clock Pause & Escalate"]
    S03 --> S04["FL08-S04: Báo cáo KPI-WRK-05"]
```

**Bảng Thao Tác Chi Tiết (`FL08`):**

| Mã thao tác (OP ID) | Vai trò & Nền tảng | Điểm vào / Ngữ cảnh màn hình | Thao tác cụ thể của người dùng | Dữ liệu đầu vào & Ràng buộc nghiệp vụ | Xử lý hệ thống & Tích hợp | Kết quả hiển thị & Trạng thái sau thao tác | Nhánh lỗi & Ngoại lệ |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL08-S01` | `pmo_admin` · Desktop | Service Desk -> Chính sách SLA | Tạo/sửa chính sách SLA theo `(Tracker, Priority P0–P3)`, đặt hạn `First Response` & `Resolution` (phút/giờ làm việc), chọn danh sách trạng thái **Tạm dừng SLA**, bấm **Lưu** | Lấy lịch làm việc & ngày lễ từ `attendance` (S09) | Lưu `pt_sla_policies` | Bảng SLA rõ ràng theo từng mức độ ưu tiên | Hạn `<= 0` -> lỗi inline |
| `FL08-S02` | Tất cả nhân viên · Desktop | Service Desk -> Gửi yêu cầu | Chọn loại sự cố/yêu cầu, mức ưu tiên, điền biểu mẫu `form` (S08) & ảnh đính kèm, bấm **Gửi Ticket** | Tự động gán `SLA Policy` phù hợp | Tạo `pt_work_items` (`TICKET`) + `pt_sla_instances`, bắt đầu đếm `First Response SLA` | Mã Ticket + đồng hồ đếm ngược SLA trực quan | Thiếu trường bắt buộc -> lỗi inline |
| `FL08-S03` | `service_desk_agent` · Desktop | Service Desk -> Hàng đợi Ticket | Phản hồi lần đầu (dừng `First Response`); khi chờ người gửi/NCC thì chuyển `WAITING_FOR_REQUESTER` để **tạm dừng `Resolution SLA`**; xử lý xong bấm **Giải quyết** | Hệ thống tự bắn cảnh báo `75%`, `90%`, `100% (Breached)` qua `in-app-notification` | Ghi nhật ký từng phiên chạy/dừng trong `pt_sla_pause_logs` | Đồng hồ đổi màu theo ngưỡng, hiện huy hiệu `Đang tạm dừng` rõ ràng | Bị leo thang `100%` -> tự gửi nhắc Trưởng nhóm |
| `FL08-S04` | `dept_manager`, `hr_kpi_auditor` · Desktop | Service Desk -> Báo cáo SLA | Chọn kỳ & hàng đợi, xem tỷ lệ đạt `First Response %`, `Resolution %`, `SLA Compliance (KPI-WRK-05)` | Loại trừ Ticket `DUPLICATE`/`CANCELLED_BY_REQUESTER` | Tổng hợp từ `pt_sla_instances` theo công thức §1.5 | Biểu đồ & bảng chi tiết từng Ticket vi phạm SLA | Kỳ chưa có Ticket -> hiển thị trạng thái rỗng |

### 3.9. `FL09` — `Workload Heatmap`, `Worklog Timer`, Đối Soát `S09` & Đẩy `S10/S17`
- **Mục tiêu:** Tránh giao việc quá tải và chống khai khống giờ công dự án.
- **Điều kiện tiên quyết:** Nhân sự có lịch làm việc (mặc định hoặc từ `attendance` S09).
- **Kết quả sau luồng:** Tải công việc cân bằng, Worklog sạch đối soát `S09`, kỳ công khóa gửi sang `payroll` & `accounting`.
- **Liên kết:** `US-WRK-11`, `US-WRK-18`, `US-WRK-19`, `BR-W11`, `BR-W12`, `AC-09`, `AC-10`, `AC-11`.

```mermaid
flowchart LR
    S01["FL09-S01: Workload Heatmap"] --> S02["FL09-S02: Kéo thả cân tải"]
    S03["FL09-S03: Timer & Worklog vs S09"] --> S04["FL09-S04: Khóa kỳ S10/S17"]
```

**Bảng Thao Tác Chi Tiết (`FL09`):**

| Mã thao tác (OP ID) | Vai trò & Nền tảng | Điểm vào / Ngữ cảnh màn hình | Thao tác cụ thể của người dùng | Dữ liệu đầu vào & Ràng buộc nghiệp vụ | Xử lý hệ thống & Tích hợp | Kết quả hiển thị & Trạng thái sau thao tác | Nhánh lỗi & Ngoại lệ |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL09-S01` | `team_lead`, `project_manager` · Desktop | Nguồn lực -> `Workload Heatmap` | Chọn khoảng tuần/tháng & phòng ban/dự án; xem ô tải từng nhân sự (gộp **Việc dự án + Việc định kỳ** vs giờ công trừ **Nghỉ phép `S09`**) | `PM-04`: `> 110%` tô đỏ quá tải | Tổng hợp từ `pt_work_items`, `pt_recurring_templates` & lịch nghỉ `S09` | Heatmap trực quan hiển thị đúng ngày nghỉ phép & điểm quá tải | `attendance` tắt -> hiển thị tải theo giờ chuẩn `8h/ngày` |
| `FL09-S02` | `team_lead`, `project_manager` · Desktop | Nguồn lực -> `Workload Heatmap` | Kéo thả đầu việc từ ô quá tải sang nhân sự còn trống công suất; kiểm cảnh báo ngày nghỉ phép và bấm **Lưu điều phối** | Kiểm tra ngày nghỉ & quyền `Assign` | Cập nhật `assignee_user_id`, ghi `handover_log` & thông báo cho 2 nhân sự | Heatmap cập nhật lại `%` tải ngay lập tức | Chuyển vào người đang nghỉ phép -> cảnh báo đỏ xác nhận |
| `FL09-S03` | `assignee_executor` · Desktop | Chi tiết việc / Bảng Timesheet | Bấm **`Live Timer`** (chạy/dừng) hoặc nhập nhanh `Worklog` (`spent_on`, `hours`, `activity`, `Billable`), bấm **Ghi giờ công** | Đối chiếu tổng `Worklog` ngày `spent_on` với `(Giờ chấm công thực tế + OT duyệt)` (`S09`) | Lưu `pt_time_entries` (append-only sau duyệt), gắn cờ `VALID`/`PENDING_AUDIT`/`BLOCKED` | Dòng Worklog hiện trạng thái đối soát; chặn/cảnh báo nếu log ngày nghỉ phép | Vượt giờ công theo chế độ `STRICT` -> chặn `422 PT_WORKLOG_EXCEEDS_ATTENDANCE` |
| `FL09-S04` | `project_manager`, `hr_kpi_auditor` · Desktop | Nguồn lực -> Khóa kỳ Timesheet | Rà soát & duyệt các dòng Worklog ngoại lệ, bấm **Khóa kỳ Worklog** để gửi tổng hợp `Billable/Non-billable` | Không còn dòng `PENDING_AUDIT` chưa xử lý | Khóa bất biến kỳ Worklog, phát `project_task.timesheets.period_closed` sang `payroll` & `accounting` | Kỳ chuyển `Đã khóa`, có thể xuất Excel đối chiếu | Còn dòng ngoại lệ -> nhắc xử lý trước khi khóa |

### 3.10. `FL10` — `RAID Log`, Mua Sắm `S15`, Nghiệm Thu Milestone & `PM Cockpit`
- **Mục tiêu:** Liên thông chặt chẽ dự án với rủi ro, mua sắm vật tư, doanh thu cột mốc và báo cáo lãnh đạo.
- **Điều kiện tiên quyết:** Dự án đang `ACTIVE`.
- **Kết quả sau luồng:** Rủi ro có chủ sở hữu, `PR/PO` gắn mã dự án, Milestone nghiệm thu kích hoạt xuất hóa đơn và báo cáo tuần.
- **Liên kết:** `US-WRK-20`, `US-WRK-21`, `US-WRK-28`, `BR-W20`, `AC-12`, `AC-13`.

```mermaid
flowchart LR
    S01["FL10-S01: RAID Log"] --> S04["FL10-S04: PM Cockpit 5 chỉ số"]
    S02["FL10-S02: Tạo PR mua sắm (S15)"] --> S04
    S03["FL10-S03: Nghiệm thu Milestone"] --> S04
    S04 --> S05["FL10-S05: Báo cáo tiến độ (S16)"]
```

**Bảng Thao Tác Chi Tiết (`FL10`):**

| Mã thao tác (OP ID) | Vai trò & Nền tảng | Điểm vào / Ngữ cảnh màn hình | Thao tác cụ thể của người dùng | Dữ liệu đầu vào & Ràng buộc nghiệp vụ | Xử lý hệ thống & Tích hợp | Kết quả hiển thị & Trạng thái sau thao tác | Nhánh lỗi & Ngoại lệ |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL10-S01` | `project_manager` · Desktop | Dự án -> Thẻ `RAID Log` | Bấm **Thêm mục RAID**, chọn loại (`Risk`/`Assumption`/`Issue`/`Dependency`), mức tác động, phương án giảm thiểu & người phụ trách, bấm **Lưu** | Gắn `project_id` và `WorkItem` liên quan (nếu có) | Lưu `pt_raid_items`, nhắc hạn xử lý mục `HIGH` | Bảng `RAID` theo dõi rủi ro tập trung của dự án | Thiếu người phụ trách -> lỗi inline |
| `FL10-S02` | `project_manager` · Desktop | Dự án / WBS -> Ngăn Tạo đề nghị mua | Bấm **Tạo PR vật tư / thuê ngoài** gắn `project_id` + `wbs_task_id`, nhập danh sách cần mua, bấm **Gửi sang Mua hàng** | Yêu cầu module `purchasing` `ACTIVE` | Gọi API/outbox sang `purchasing` (S15), theo dõi trạng thái `PO`/nhận hàng ngược lại | Task đang chờ vật tư tự mở khóa khi hàng về kho | `purchasing` tắt -> khóa nút gửi, ghi chú rõ |
| `FL10-S03` | `project_manager`, `dept_manager` · Desktop | Dự án -> Thẻ `Milestones` | Khi mọi việc thuộc cột mốc đã `DONE`, bấm **Trình nghiệm thu Milestone**, xuất `Biên bản Nghiệm thu` (`S16`), sau khi ký xác nhận chuyển **`ACCEPTED`** | Cấm nghiệm thu nếu còn việc bắt buộc chưa `DONE` | Phát `project_task.milestone.accepted` sang `crm` (S14) & `accounting` (S17) đề nghị xuất hóa đơn | Milestone chuyển `Đã nghiệm thu`, mở khóa ghi nhận doanh thu đợt | Còn việc mở -> chặn `409` chỉ rõ mã việc |
| `FL10-S04` | `project_manager`, `dept_manager` · Desktop | Tổng quan Dự án (`PM Cockpit`) | Lọc theo danh mục/chi nhánh/dự án; xem **5 chỉ số `PM-01..05`** (`SPI`, `Milestone On-Time`, `Sprint Churn`, `Utilization`, `Bottleneck & Missed Rate`) | Đồng bộ bộ lọc URL | Truy vấn `GET /api/v1/project-task/overview` | 5 thẻ chỉ số + cảnh báo dự án trễ/nhân sự quá tải | Không có quyền -> `403` |
| `FL10-S05` | `project_manager` · Desktop | Dự án -> Ngăn `?drawer=doc-output` | Bấm **Xuất báo cáo tiến độ tuần/tháng** (mẫu `PT_TPL_STATUS_REPORT`), chọn PDF/DOCX và gửi email cho khách hàng/ban lãnh đạo | Kiểm quyền xuất báo cáo | Gọi `DocumentOutputApi` / `DocumentEmailApi` (Sprint 16) | Bản báo cáo chuẩn đẹp kèm biểu đồ tóm tắt & rủi ro | `document-template` tắt -> khóa nút xuất |

### 3.11. `FL11` — Động Cơ `Task-to-KPI` (7 Công Thức), `Snapshot` & Đẩy `kpi` (S11)
- **Mục tiêu:** Chuyển hóa toàn bộ kết quả thực thi dự án & việc lặp hàng ngày thành điểm KPI định lượng minh bạch không thể chối cãi.
- **Điều kiện tiên quyết:** Đã cấu hình ánh xạ `KPI-WRK-01..07` và `KPI Mix Profile`.
- **Kết quả sau luồng:** `TaskKpiLedgerSnapshot` bất biến, đồng bộ tự động sang `plugins/kpi` (S11) và phiếu đối soát cá nhân.
- **Liên kết:** `US-WRK-24..26`, `BR-W13..19`, `AC-17..21`, `AC-32`.

```mermaid
flowchart LR
    S01["FL11-S01: Map 7 KPI & Mix"] --> S02["FL11-S02: Preview & Cutoff"]
    S02 --> S03["FL11-S03: Freeze Snapshot"]
    S03 --> S04["FL11-S04: Push Outbox -> KPI S11"]
    S03 --> S05["FL11-S05: Evidence Drawer & PDF"]
    S03 --> S06["FL11-S06: Reopen Adjustment"]
```

**Bảng Thao Tác Chi Tiết (`FL11`):**

| Mã thao tác (OP ID) | Vai trò & Nền tảng | Điểm vào / Ngữ cảnh màn hình | Thao tác cụ thể của người dùng | Dữ liệu đầu vào & Ràng buộc nghiệp vụ | Xử lý hệ thống & Tích hợp | Kết quả hiển thị & Trạng thái sau thao tác | Nhánh lỗi & Ngoại lệ |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL11-S01` | `hr_kpi_auditor`, `pmo_admin` · Desktop | KPI Công việc -> Ánh xạ & Tỷ trọng | Chọn vị trí/phòng ban, cấu hình **Tỷ trọng Hỗn hợp** (`Project %` + `Daily/Routine % = 100%`), ánh xạ `KPI-WRK-01..07` sang mã KPI bên `kpi` (S11), bấm **Lưu** | Tổng tỷ trọng hỗn hợp bắt buộc bằng `100%` | Lưu `pt_kpi_mix_profiles` & `pt_kpi_mappings` | Bảng ánh xạ rõ ràng từng công thức thuận/ngược (`LOWER_IS_BETTER`) | Tổng tỷ trọng `!= 100%` -> lỗi inline |
| `FL11-S02` | `hr_kpi_auditor` · Desktop | KPI Công việc -> Xem trước kỳ | Chọn kỳ (`MONTHLY`/`QUARTERLY`), bấm **Chạy tính thử KPI** để rà soát `Overdue Open Cutoff`, `Double-Count Guard`, `Spot-Check Penalty` | Áp dụng đầy đủ 7 công thức §1.5 | Chạy engine tính toán lưu tạm bản `PREVIEW`, hiển thị cảnh báo bất thường | Bảng điểm từng nhân viên kèm 7 cột chỉ số và cờ ngoại lệ | Thiếu cấu hình ánh xạ -> báo mã KPI thiếu |
| `FL11-S03` | `hr_kpi_auditor` · Desktop | KPI Công việc -> Chốt kỳ | Kiểm xong bản xem trước -> bấm **Chốt & Đóng băng Snapshot (`Freeze`)**, xác nhận | Khóa bất biến `TaskKpiLedgerSnapshot` (cấm sửa/xóa) | Tạo `pt_kpi_snapshots` + `pt_kpi_snapshot_items` gắn đủ mã `WorkItem`/`Runbook` cấu thành | Trạng thái `Đã đóng băng`, sinh mã `snapshotId` duy nhất | Đã đóng băng kỳ -> chặn chạy đè `409` |
| `FL11-S04` | `hr_kpi_auditor`, Hệ thống · Desktop | KPI Công việc -> Đồng bộ sang `kpi` S11 | Bấm **Đẩy số liệu sang KPI (S11)** (hoặc tự chạy sau khi Freeze) | `idempotency_key = SHA256(tenant+period+emp+kpi+ver)` | Phát `project_task.kpi_actuals.computed` qua `module_outbox_events` kèm `evidenceUrl` | Trạng thái `Đã đồng bộ KPI S11` từng nhân sự | `kpi` S11 tắt -> giữ `FROZEN`, chờ đồng bộ lại sau |
| `FL11-S05` | `assignee_executor`, `hr_kpi_auditor` · Desktop | Bảng KPI -> Ngăn `?drawer=kpi-evidence` | Nhấp vào con số KPI -> mở **Ngăn Minh chứng** liệt kê từng task/runbook, `baseline_due_date`, `completed_at`, `Q_i`, `Spot-Check`; bấm **Xuất phiếu đối soát** | Đọc trực tiếp từ `pt_kpi_snapshot_items` bất biến | Gọi `DocumentOutputApi` xuất `PT_TPL_KPI_SLIP` (S16) | Minh bạch tuyệt đối nguồn gốc từng điểm KPI | Không có quyền xem KPI người khác -> `403` |
| `FL11-S06` | `reviewer_qa`, `hr_kpi_auditor` · Desktop | KPI Công việc -> Điều chỉnh sau chốt kỳ | Khi task thuộc kỳ đã chốt bị `Reopen` (`EC-05`), hệ thống tự sinh **Bút toán điều chỉnh trừ bù (`KPI Adjustment`)** vào kỳ đang mở | Cấm sửa Snapshot cũ đã chốt | Ghi dòng `pt_kpi_adjustments` gắn `ref_snapshot_id` & `target_open_period` | Hiện rõ điều chỉnh kỳ trước trong bảng tính kỳ hiện tại | Không có kỳ mở -> cảnh báo tạo kỳ kế tiếp |

### 3.12. `FL12` — `No-Code Automation Rules`, Kiểm Toán 4 Tầng & Chính Sách Tenant
- **Mục tiêu:** Tự động hóa thao tác lặp không cần code nhưng chống lặp vô hạn, và bảo đảm lưu vết kiểm toán toàn diện.
- **Điều kiện tiên quyết:** Vai trò `pmo_admin` / `hr_kpi_auditor`.
- **Kết quả sau luồng:** Quy tắc chạy an toàn (`Max Depth = 5`), Audit 4 tầng đầy đủ và chính sách Tenant cập nhật cache tức thì.
- **Liên kết:** `US-WRK-27`, `US-WRK-29`, `BR-W22`, `BR-W31`, `AC-22`, `AC-24`.

```mermaid
flowchart LR
    S01["FL12-S01: Automation Rule"] --> S02["FL12-S02: Giám sát log chạy"]
    S03["FL12-S03: Audit 4 tầng"] --> S04["FL12-S04: Chính sách Tenant"]
```

**Bảng Thao Tác Chi Tiết (`FL12`):**

| Mã thao tác (OP ID) | Vai trò & Nền tảng | Điểm vào / Ngữ cảnh màn hình | Thao tác cụ thể của người dùng | Dữ liệu đầu vào & Ràng buộc nghiệp vụ | Xử lý hệ thống & Tích hợp | Kết quả hiển thị & Trạng thái sau thao tác | Nhánh lỗi & Ngoại lệ |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL12-S01` | `pmo_admin` · Desktop | Cài đặt -> Tự động hóa (`Automation`) | Bấm **Tạo quy tắc**, chọn `Trigger -> Condition -> Action` (VD: mọi Sub-task `DONE` -> cha `IN_REVIEW`; `Reopen >= 2` -> gắn `HIGH_RISK`), bấm **Bật** | Giới hạn cứng `max_depth = 5` chống lặp vô hạn | Lưu `pt_automation_rules`, kiểm tĩnh cú pháp điều kiện | Quy tắc hiển thị trạng thái `Đang chạy` | Cấu hình rỗng -> lỗi inline |
| `FL12-S02` | `pmo_admin` · Desktop | Cài đặt -> Tự động hóa -> Nhật ký | Lọc lịch sử thực thi quy tắc theo dự án/kết quả (`OK`/`STOPPED_MAX_DEPTH`/`FAILED`) | Chỉ đọc | Đọc `pt_automation_logs` | Hiển thị rõ thời gian, bản ghi nguồn và hành động đã chạy | Chạm `max_depth` -> cảnh báo tắt quy tắc |
| `FL12-S03` | `hr_kpi_auditor`, `project_manager` · Desktop | Mọi bản ghi -> Ngăn `?drawer=audit` | Chuyển 4 thẻ: **Chuyển bước & Duyệt**, **Diff Baseline/Điểm**, **Chuỗi liên kết (`Lineage`)**, **KPI & Spot-Check Ledger** | Kiểm quyền đọc audit | Đọc 4 bảng bất biến (`pt_audit_logs`, `pt_field_diffs`, `pt_document_lineage`, `pt_kpi_snapshot_items`) | Hiển thị đầy đủ lịch sử bất biến kèm link nhảy chứng từ gốc | Thiếu quyền -> ẩn nút/403 |
| `FL12-S04` | `pmo_admin` · Desktop | Cài đặt -> Chính sách `project-task` | Chỉnh `Efficiency Cap`, tỷ lệ `Spot-Check` mặc định, hệ số phạt, chế độ kiểm Worklog vs `S09`, và cờ `sod_relaxed_small_team`, bấm **Lưu** | Bật `sod_relaxed_small_team` bắt buộc lý do `>= 20` ký tự | Lưu `pt_tenant_policies`, ghi diff Tầng 2 (`CRITICAL`), xóa cache Redis | Toast thành công, áp dụng ngay cho giao dịch mới | Thiếu lý do nới `SoD` -> lỗi inline `400` |

### 3.13. `FL13` — Biểu Mẫu Động (`form` S08) & Xuất Tài Liệu (`document-template` S16)
- **Mục tiêu:** Tái sử dụng 100% hạ tầng Form Builder & Document Template cho mọi chứng từ dự án, runbook và phiếu KPI.
- **Điều kiện tiên quyết:** Module `form` và/hoặc `document-template` đang `ACTIVE`.
- **Kết quả sau luồng:** Biểu mẫu 3 tầng bảo toàn Core KPI Fields; bản in/email đúng mẫu lịch sử.
- **Liên kết:** `US-WRK-04`, `BR-W21`, `AC-03`, `AC-13`.

```mermaid
flowchart LR
    S01["FL13-S01: Form 3 tầng (S08)"] --> S02["FL13-S02: Render form_version"]
    S02 --> S03["FL13-S03: Drawer doc-output (S16)"]
```

**Bảng Thao Tác Chi Tiết (`FL13`):**

| Mã thao tác (OP ID) | Vai trò & Nền tảng | Điểm vào / Ngữ cảnh màn hình | Thao tác cụ thể của người dùng | Dữ liệu đầu vào & Ràng buộc nghiệp vụ | Xử lý hệ thống & Tích hợp | Kết quả hiển thị & Trạng thái sau thao tác | Nhánh lỗi & Ngoại lệ |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL13-S01` | `pmo_admin` · Desktop | Cài đặt -> Biểu mẫu | Bấm **Mở thiết kế biểu mẫu** bên cạnh 1 trong 7 biểu mẫu mặc định | Khóa cứng Core KPI Fields (`tracker`, `status`, `due_date`, `estimated_hours`, `story_points`, `weight`) | Điều hướng sang `/apps/form` với `moduleKey=project-task` | Trường mở rộng lưu `custom_fields_data JSONB` | `form` tắt -> khóa nút mở, báo fallback |
| `FL13-S02` | Tất cả vai trò · Desktop & Mobile | Mọi ngăn chi tiết công việc / Runbook | Mở lại bản ghi cũ có `form_version` lịch sử để tra cứu | Đọc `form_id`, `form_version` gắn trên bản ghi | Gọi `FormDefinitionQueryApi` (in-process) dựng đúng nhãn/cấu trúc phiên bản cũ | Dữ liệu trường tùy biến hiển thị chính xác | Mất version cũ -> hiện key-value localize an toàn |
| `FL13-S03` | `project_manager`, `dept_manager`, `hr_kpi_auditor` · Desktop & Mobile | Mọi đối tượng -> Ngăn `?drawer=doc-output` | Chọn mẫu (`Charter`, `Nghiệm thu`, `Báo cáo tuần`, `Sổ giao ca`, `Timesheet`, `Phiếu KPI`), chọn PDF/DOCX/XLSX, bấm **Tải tệp / Gửi email** | Kiểm quyền đọc dữ liệu nguồn | Gọi `DocumentOutputApi` / `DocumentEmailApi` (Sprint 16) | Xem trước/tải tệp có `QR Verify` & `Watermark` | `document-template` tắt -> khóa nút xuất |

### 3.14. `FL14` — Bộ Lọc JQL, `Sticky Scroll Table`, `Bulk Edit` & `Context Menu`
- **Mục tiêu:** Đảm bảo trải nghiệm xử lý danh sách công việc tốc độ cao, mật độ cao, đồng bộ URL 2 chiều.
- **Điều kiện tiên quyết:** Có dữ liệu `WorkItem`.
- **Kết quả sau luồng:** Lọc nhanh/lưu view, tùy biến cột bền vững, sửa hàng loạt an toàn và thao tác chuột phải đầy đủ.
- **Liên kết:** `US-WRK-12`, `US-WRK-13`, `AC-23`, `AC-24`.

```mermaid
flowchart LR
    S01["FL14-S01: JQL & Saved Views"] --> S02["FL14-S02: Sticky Table & Cột"]
    S02 --> S03["FL14-S03: Bulk Edit"]
    S02 --> S04["FL14-S04: Context Menu"]
```

**Bảng Thao Tác Chi Tiết (`FL14`):**

| Mã thao tác (OP ID) | Vai trò & Nền tảng | Điểm vào / Ngữ cảnh màn hình | Thao tác cụ thể của người dùng | Dữ liệu đầu vào & Ràng buộc nghiệp vụ | Xử lý hệ thống & Tích hợp | Kết quả hiển thị & Trạng thái sau thao tác | Nhánh lỗi & Ngoại lệ |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL14-S01` | Tất cả vai trò · Desktop | Danh sách Công việc | Nhập bộ lọc nhanh hoặc biểu thức JQL (VD: `assignee = me AND overdue = true`), bấm **Lưu bộ lọc** | Đồng bộ 100% query lên URL (`?q=...`) | Parser an toàn không SQL injection, lưu `pt_saved_views` | Danh sách lọc tức thì, F5 giữ nguyên điều kiện | Cú pháp sai -> báo lỗi inline ngay dưới ô lọc |
| `FL14-S02` | Tất cả vai trò · Desktop | Danh sách Công việc | Mở **Tùy chỉnh cột** để ẩn/hiện & đổi thứ tự cột, đổi số dòng/trang (`20/50/100/200`, mặc định `100`) | Header & Footer cố định, chỉ cuộn nội dung | Lưu cấu hình cá nhân, gửi `size` tường minh lên API | Bảng mật độ cao, chân bảng phân trang luôn hiển thị đủ | Lọc không có kết quả -> trạng thái rỗng + nút `Xóa lọc` |
| `FL14-S03` | `team_lead`, `project_manager` · Desktop | Danh sách Công việc (chọn nhiều dòng) | Tích chọn nhiều việc -> bấm **Sửa hàng loạt** (đổi `Assignee`, `Priority`, `Sprint`, `Milestone`), bấm **Áp dụng** | Tôn trọng `Field Matrix` từng dòng & quyền từng dự án | Áp dụng transaction, trả báo cáo dòng thành công / dòng bị khóa quyền | Toast tóm tắt rõ `X thành công / Y bỏ qua` | Dòng đã khóa `baseline_*` -> bỏ qua và báo lý do |
| `FL14-S04` | Tất cả vai trò · Desktop | Danh sách / Kanban / Runbook | Chuột phải dòng/thẻ -> chọn hành động (*Bắt đầu làm, Pin to My Day, Log Work, Bàn giao ca, Gửi Review, Báo Blocked, Xem KPI Impact, Xuất PDF*) | Chỉ hiện mục đủ quyền & hợp lệ trạng thái | Dùng `ContextMenuService` `@shared/*` (100% i18n, 0 emoji) | Thao tác thực thi tức thì không cần mở trang chi tiết | Không có quyền -> ẩn hoặc khóa kèm lý do |

### 3.15. `FL15` — Trải Nghiệm Di Động Ionic (`390x844px`, Touch Target `>= 40px`)
- **Mục tiêu:** Đảm bảo 6 thao tác thực thi hàng ngày & hiện trường chạy mượt trên điện thoại, `overflow = 0`.
- **Điều kiện tiên quyết:** Thiết bị emulating `390x844px`.
- **Kết quả sau luồng:** Thực thi `My Day`, tick `Runbook` + ảnh, giao việc nhanh, bấm Timer/giao ca, duyệt nhanh và xem `My KPI`.
- **Liên kết:** `US-WRK-30`, `AC-25`.

```mermaid
flowchart LR
    S01["FL15-S01: Mobile My Day"] --> S02["FL15-S02: Runbook & Camera"]
    S01 --> S03["FL15-S03: Quick Dispatch"]
    S01 --> S04["FL15-S04: Timer & Handover"]
    S01 --> S05["FL15-S05: Duyệt nhanh"]
    S01 --> S06["FL15-S06: My KPI & PDF"]
```

**Bảng Thao Tác Chi Tiết (`FL15`):**

| Mã thao tác (OP ID) | Vai trò & Nền tảng | Điểm vào / Ngữ cảnh màn hình | Thao tác cụ thể của người dùng | Dữ liệu đầu vào & Ràng buộc nghiệp vụ | Xử lý hệ thống & Tích hợp | Kết quả hiển thị & Trạng thái sau thao tác | Nhánh lỗi & Ngoại lệ |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL15-S01` | `assignee_executor`, `shift_operator` · Mobile | Mobile -> Tab `My Day` | Xem thẻ việc hôm nay, chạm đổi ưu tiên/mở chi tiết | Mọi control `>= 40x40px`, `overflow = 0` | Gọi `GET /my-day` | Thẻ gọn, hiển thị rõ đếm ngược khung giờ | Mất mạng -> nút `Thử lại` |
| `FL15-S02` | `shift_operator` · Mobile | Mobile -> Tab `Runbook` | Tick từng khung giờ, chụp ảnh/nhập số đo trực tiếp từ camera, bấm **Nộp phiếu ca** | Chặn sau `expiration_cutoff` | Upload ảnh, gọi `POST /runbooks/{id}/submit` | Hiển thị `% Hoàn thành Ca` và thumbnail ảnh | Quá giờ -> báo khóa `MISSED_OCCURRENCE` |
| `FL15-S03` | `dept_manager`, `team_lead` · Mobile | Mobile -> Nút `Giao nhanh (+)` | Nhập tiêu đề, chọn người nhận, hạn trong ngày, bấm **Giao ngay** | Form rút gọn `>= 40px` | Gọi `POST /work-items/quick-dispatch` | Thẻ gửi đi thành công + thông báo người nhận | Giao trùng nghỉ phép -> cảnh báo đỏ |
| `FL15-S04` | `assignee_executor`, `shift_operator` · Mobile | Mobile -> Thanh Timer / Bàn giao ca | Chạm bật/dừng `One-Tap Worklog Timer` hoặc bấm **Bàn giao ca** cuối giờ | Kiểm đối soát `S09` như Desktop | Gọi `POST /time-entries` / `POST /handover` | Cập nhật giờ thực làm & giao ca sạch | Vượt giờ công `S09` -> cảnh báo/chặn rõ |
| `FL15-S05` | `dept_manager`, `reviewer_qa` · Mobile | Mobile -> Tab `Cần duyệt` | Mở thẻ chờ duyệt (`Baseline CR`, `Weekly Batch Sign-off`, `Acceptance`), bấm **Duyệt / Từ chối** | Kiểm `SoD` đầy đủ | Gọi API quyết định tương ứng | Cập nhật số đếm hàng đợi ngay | Tự duyệt -> chặn `403 SoD` |
| `FL15-S06` | Tất cả vai trò · Mobile | Mobile -> Action Sheet `...` | Chạm `...` (`>= 40px`) -> xem **Tiến độ KPI của tôi** hoặc **Chia sẻ PDF** | Kiểm quyền đọc | Mở drawer tóm tắt KPI / `DocumentOutputApi` | Hiển thị điểm 7 chỉ số cá nhân & PDF | `document-template` tắt -> khóa mục PDF |

### 3.16. `FL16` — Gói Khởi Tạo DN Nhỏ (`SME Starter Pack`) & Dữ Liệu Mẫu Test 2 Lớp
- **Mục tiêu:** Doanh nghiệp nhỏ bật `project-task` dùng ngay không phải cấu hình tay; QA/chủ DN nạp & xóa dữ liệu mẫu an toàn.
- **Điều kiện tiên quyết:** Module `project-task` được bật cho tenant mới.
- **Kết quả sau luồng:** Lớp A sẵn sàng 0 giao dịch giả; Lớp B (`Công ty Minh An`) nạp/xóa sạch `is_demo_data = true`.
- **Liên kết:** `US-WRK-37..40`, `BR-W29..32`, `AC-33..36`.

```mermaid
flowchart LR
    S01["FL16-S01: Tự động bootstrap Lớp A"] --> S02["FL16-S02: Readiness & Đồng bộ thiếu"]
    S02 --> S03["FL16-S03: Nạp mẫu Lớp B (Minh An)"]
    S03 --> S04["FL16-S04: Xóa sạch DEMO (giữ thật)"]
```

**Bảng Thao Tác Chi Tiết (`FL16`):**

| Mã thao tác (OP ID) | Vai trò & Nền tảng | Điểm vào / Ngữ cảnh màn hình | Thao tác cụ thể của người dùng | Dữ liệu đầu vào & Ràng buộc nghiệp vụ | Xử lý hệ thống & Tích hợp | Kết quả hiển thị & Trạng thái sau thao tác | Nhánh lỗi & Ngoại lệ |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL16-S01` | Hệ thống (tự động) | Cài đặt -> Gói Khởi tạo SME | Không bấm tay; chạy tự động khi bật module | Idempotent (`ON CONFLICT DO NOTHING`); **0 giao dịch giả** | Chạy 6 seeders Lớp A (`Catalog`, `Templates/Mix`, `Policy`, `Form`, `DocumentTemplate`, `Workflow`) | 6 hạng mục báo `Sẵn sàng` trên danh sách kiểm tra | Module phụ thuộc tắt -> đánh dấu `Chờ đồng bộ` |
| `FL16-S02` | `pmo_admin` · Desktop | Cài đặt -> Gói Khởi tạo SME | Xem **`SME Readiness Checklist`**, bấm **Đồng bộ cấu hình mặc định còn thiếu** | Không ghi đè bản doanh nghiệp đã chỉnh | Gọi `POST /api/v1/project-task/settings/bootstrap-defaults` | Hiện số lượng đã bổ sung từng nhóm | Lỗi DB -> rollback nhóm lỗi, giữ phần đã có |
| `FL16-S03` | `pmo_admin` · Desktop | Cài đặt -> Ngăn Nạp dữ liệu mẫu | Bấm **Nạp dữ liệu mẫu dùng thử**, đọc xác nhận (`Công ty TNHH TM & SX Minh An` — `DEMO-*`), bấm **Xác nhận nạp** | Cấm tự chạy ở production; mọi bản ghi gắn `is_demo_data = true` | Gọi `POST /api/v1/project-task/settings/demo-data/seed` | Toast thành công, hiện số lượng dữ liệu mẫu & nút `Xóa sạch dữ liệu mẫu` | Đã nạp -> idempotent không nhân đôi |
| `FL16-S04` | `pmo_admin` · Desktop | Cài đặt -> Ngăn Xóa dữ liệu mẫu | Bấm **Xóa sạch dữ liệu mẫu**, nhập cụm xác nhận ngắn, bấm **Xác nhận xóa** | CHỈ xóa `is_demo_data = true` thuộc tenant hiện tại | Gọi `POST /api/v1/project-task/settings/demo-data/reset` đúng thứ tự FK | Báo số bản ghi đã xóa, giữ nguyên 100% dữ liệu thật | Có dữ liệu thật tham chiếu trực tiếp bản ghi `DEMO` -> chặn xóa phần vướng FK & báo rõ |

---

## 4. Bộ Quy Tắc Nghiệp Vụ (`BR-W01`–`BR-W32`), Tình Huống Biên (`EC-01`–`EC-19`) & User Stories (`US-WRK-01`–`US-WRK-40`)

### 4.1. Quy Tắc Nghiệp Vụ (`BR-W01` – `BR-W32`)
- `BR-W01` đến `BR-W28`: **giữ nguyên 100% định nghĩa đã duyệt kèm `CONF-S18-001` v1.0** (`Tenant & Scope`, `Hybrid Mode`, `Status vs Resolution`, `Field Matrix`, `Baseline Lock`, `Change Reason KPI`, `SoD`, `Gantt Cycle Guard`, `Weighted Rollup`, `Working Calendar`, `Attendance Cross-Check`, `Leave Conflict`, `Weighted OTD`, `Efficiency Cap 120%`, `Quality & Rework Penalty`, `Multi-Assignee Split`, `Task Splitting Guard`, `SLA Clock Pause`, `KPI Period Lock & Snapshot`, `Cross-Module In-Process Bridge` — cập nhật theo `ADR-S22-001` CDI/outbox, `Custom Form Protection`, `Append-Only Ledger`, `3 Work Containers`, `Holiday Shift Policy`, `Auto-Substitution`, `Auto-Expire Guard`, `Weekly Spot-Check`, `Mix & Shift Handover`).
- **`BR-W29` (Auto-Bootstrap Lớp A không giao dịch giả):** Bật module tự tạo đủ 6 nhóm cấu hình SME mặc định (7 form, 6 mẫu in, 8 danh mục, 4 template, 3 KPI Mix Profiles, 8 quy trình `project_task.*`), 0 giao dịch giả (`FL16-S01`).
- **`BR-W30` (An toàn không ghi đè tùy biến):** Chạy lại `bootstrap-defaults` chỉ bổ sung mục còn thiếu, cấm ghi đè cấu hình đã chỉnh (`FL16-S02`).
- **`BR-W31` (`SoD` đội siêu nhỏ có kiểm toán):** Mặc định `sod_relaxed_small_team = false`; chỉ bật khi đội `< 2` người duyệt kèm lý do `>= 20` ký tự và log kiểm toán Tầng 2 mức `CRITICAL` (`FL12-S04`).
- **`BR-W32` (Cách ly dữ liệu mẫu Lớp B):** Toàn bộ dữ liệu mẫu gắn `is_demo_data = true` / `DEMO-*`; reset chỉ xóa `is_demo_data = true`, bảo toàn 100% dữ liệu thật (`FL16-S03`, `FL16-S04`).

### 4.2. Tình Huống Biên (`EC-01` – `EC-19`)
- `EC-01` đến `EC-15`: giữ nguyên 15 tình huống biên từ bản `v0.2` (`Cross-Period Task`, `Double Counting Story/Sub-task`, `Mid-Task Handover`, `Nghỉ phép đột xuất`, `Reopen sau khi đóng kỳ KPI`, `Worklog ca đêm/OT`, `Urgent P0`, `Hủy hợp đồng CRM`, `Gantt vòng lặp/ghim cố định`, `Phòng ban không log Worklog`, `Shared Milestone`, `Outbox trùng lặp`, `Cả Primary & Backup 1 đều nghỉ`, `Nghỉ Tết dài ngày`, `Spot-Check Failure phạt -3x & nâng mẫu 50%`).
- **`EC-16` (Bootstrap khi `form`/`workflow`/`document-template` tắt):** ghi `Chờ đồng bộ` để đồng bộ lại khi bật module phụ thuộc (`FL16-S01`).
- **`EC-17` (Công việc thật tham chiếu `DEMO`):** lệnh reset chặn xóa riêng bản ghi đang vướng FK thật và báo rõ danh sách (`FL16-S04`).
- **`EC-18` (Hai người duyệt bấm cùng lúc `Weekly Batch` / `Baseline CR`):** khóa bi quan `SELECT FOR UPDATE` đảm bảo chỉ 1 giao dịch thắng (`FL03-S06`, `FL07-S05`).
- **`EC-19` (Automation Rule kích hoạt chéo nhau):** đếm `execution_depth`; vượt `max_depth = 5` tự ngắt và ghi `STOPPED_MAX_DEPTH` (`FL12-S01`, `FL12-S02`).

### 4.3. Danh Sách 40 User Stories (`US-WRK-01` – `US-WRK-40`)
- **`US-WRK-01` – `US-WRK-36`:** giữ nguyên 36 user stories tại `ANL-S18-001` v0.2 (`FL01`–`FL15`).
- **`US-WRK-37`** (*Quản trị PMO*): Tôi muốn bật module là có sẵn **7 biểu mẫu & 6 mẫu in mặc định** dùng ngay (`FL16-S01`, `AC-33`).
- **`US-WRK-38`** (*Quản trị PMO*): Tôi muốn có sẵn **8 nhóm danh mục, 4 `Project Templates`, 3 `KPI Mix Profiles` & chính sách SME** kiểm tra được qua `SME Readiness Checklist` (`FL16-S02`, `AC-34`).
- **`US-WRK-39`** (*Chủ doanh nghiệp nhỏ*): Tôi muốn có sẵn **8 quy trình phê duyệt chuẩn SME** và tùy chọn nới `SoD` có kiểm toán cho đội `<2` người duyệt (`FL12-S04`, `FL16-S01`, `AC-35`).
- **`US-WRK-40`** (*Admin / QA*): Tôi muốn nạp **Bộ dữ liệu mẫu Công ty Minh An** để test trọn 7 công thức KPI & Runbook rồi bấm **Xóa sạch dữ liệu mẫu** mà không chạm dữ liệu thật (`FL16-S03`, `FL16-S04`, `AC-36`).

---

## 5. Yêu Cầu Giao Diện, Copy Nghiệp Vụ & Tiêu Chí Phi Chức Năng (`NFR Upfront`)

Tuân thủ [agent_ba.md](../../../../.agents/rules/agent_ba.md) §4–§5 và [ui_ux_standards.md](../../../../.agents/rules/ui_ux_standards.md) §7–§13:
1. **Copy thuần nghiệp vụ:** 100% nhãn, placeholder, tooltip, lỗi, empty/toast dùng ngôn ngữ người dùng cuối (`vi`/`en` parity 100%, 0 emoji Unicode, 0 thuật ngữ kỹ thuật).
2. **Header, Alignment & Data View:** mỗi màn đúng 1 `<h1>`; control desktop `32±1px`, mobile `>= 40px`; footer không che trường cuối; bảng cố định header/footer, mặc định `100` dòng/trang (`20/50/100/200`), ẩn/hiện & đổi thứ tự cột, `ContextMenuService` chuột phải (fallback mobile `>= 40px`).
3. **Context Continuity, URL & Static Cache:** key `openerp.ctx.v1.project-task.<tenantId>.<userId>`, URL-first `replaceUrl`, đồng bộ tab/view/filter/sort/page/drawer lên URL; ID ổn định `project-task-*`; `index.html` & `/modules/**` `no-cache`, asset root hash `immutable`, served == local.
4. **Ma trận thao tác Desktop Web vs Mobile Ionic (`390x844`):**

| Nhóm luồng | Desktop (`1440x1000`, `1366x768`, `840x700`) | Mobile (`390x844`, low `911x433`) | Ghi chú phạm vi |
| :--- | :---: | :---: | :--- |
| `FL01`–`FL04`, `FL08`, `FL10`–`FL12`, `FL14`, `FL16` | Đầy đủ | Xem tóm tắt / khóa cấu hình | Gantt, JQL, Ma trận giữ trên Desktop |
| `FL06`, `FL07`, `FL09`, `FL15` (`My Day`, `Runbook`, `Timer`, `Handover`) | Đầy đủ | Đầy đủ `>= 40px` | Tối ưu hiện trường & camera ảnh |
| `FL05` (Duyệt/Nghiệm thu), `FL13-S03` (Xem/Chia sẻ PDF) | Đầy đủ | Rút gọn `>= 40px` | Qua tab `Cần duyệt` & Action Sheet |

### Ghi chú kỹ thuật (không hiển thị UI)
- Module #14 `project-task`, `@PersistenceUnit("pu-project-task")`, schema `public`, **48 bảng `pt_*`** + RLS `ENABLE/FORCE` fail-closed dưới `openerp_app`, Flyway `V12.20.0`/`V12.21.0`.
- Khóa bi quan `SELECT FOR UPDATE` khi chốt Baseline/Sprint, duyệt `Weekly Batch`, và đóng băng `TaskKpiLedgerSnapshot`; `PtSodGuard` luôn chuẩn hóa so sánh theo `userId`.

---

## Phụ Lục A — 7 Biểu Mẫu Mặc Định (`form`) & 6 Mẫu In/Email Mặc Định (`document-template`)

### A.1. 7 Biểu Mẫu Nhập Liệu Mặc Định (Lớp A)
| Mã biểu mẫu | Đối tượng áp dụng | Trường lõi bị khóa (`system_locked`) | Trường mở rộng SME sẵn dùng (`custom_fields_data`) |
| :--- | :--- | :--- | :--- |
| `PT_CHARTER_FORM` | Hồ sơ khởi động dự án | Mã dự án, tên, PM, ngày bắt đầu/kết thúc, ngân sách | Mục tiêu kinh doanh, phạm vi ngoài, bên liên quan chính, tệp đính kèm |
| `PT_TASK_FORM` | Task / Story / Deliverable | Tracker, tiêu đề, trạng thái, `Resolution`, hạn, điểm/giờ ước lượng, người làm/duyệt | Nhóm sản phẩm, link tài liệu tham khảo, hướng dẫn kiểm thử |
| `PT_BUG_FORM` | Lỗi (`Bug`) | Tracker, mức độ nghiêm trọng, liên kết `CAUSED_BY`, trạng thái | Môi trường lỗi, bước tái hiện, ảnh chụp màn hình (`IMAGE_UPLOAD`) |
| `PT_TICKET_FORM` | Yêu cầu Service Desk | Tracker, ưu tiên (`P0–P3`), người gửi, chính sách SLA | Bộ phận yêu cầu, vị trí thiết bị, số điện thoại liên hệ |
| `PT_RUNBOOK_FORM` | Phiếu Kiểm tra Ca (`Runbook`) | Ca làm việc, khung giờ, `expiration_cutoff`, người trực | Lưới `GRID` từng hạng mục kiểm tra, số đo thực tế, ảnh minh chứng (`IMAGE_UPLOAD`) |
| `PT_WORKLOG_FORM` | Ghi nhận giờ công (`Worklog`) | Ngày làm (`spent_on`), số giờ, loại hoạt động, cờ `Billable` | Kết quả đầu ra ngắn, liên kết commit/tài liệu |
| `PT_BASELINE_CR_FORM` | Yêu cầu đổi Baseline | Công việc/Dự án, ngày/điểm cũ vs mới, mã nguyên nhân, chính sách KPI | Phân tích tác động tiến độ, đính kèm xác nhận khách hàng |

### A.2. 6 Mẫu In & Email Mặc Định (`document-template`, Lớp A)
| Mã mẫu | Tên mẫu nghiệp vụ | Định dạng | Đặc tính động |
| :--- | :--- | :--- | :--- |
| `PT_TPL_CHARTER` | Tuyên bố Khởi động Dự án (`Project Charter`) | PDF / DOCX | Đổ mục tiêu, cột mốc, thành viên, `QR Verify` |
| `PT_TPL_MILESTONE_SIGNOFF` | Biên bản Nghiệm thu Giai đoạn / Bàn giao | PDF / DOCX | Danh sách hạng mục hoàn thành, chữ ký số đa cấp |
| `PT_TPL_STATUS_REPORT` | Báo cáo Tiến độ Dự án Tuần / Tháng | PDF | 5 chỉ số `PM-01..05`, danh sách rủi ro `RAID` |
| `PT_TPL_SHIFT_HANDOVER` | Sổ Giao Ca / Bảng Kiểm Hàng Ngày (`Runbook`) | PDF | Toàn bộ dòng kiểm tra, ảnh minh chứng, người giao/nhận ca |
| `PT_TPL_TIMESHEET` | Bảng Tổng hợp Giờ công (`Timesheet`) | XLSX / PDF | Tách `Billable/Non-billable`, trạng thái đối soát `S09` |
| `PT_TPL_KPI_SLIP` | Phiếu Đối soát Hiệu suất Công việc & KPI Cá nhân | PDF + Email | 7 chỉ số `KPI-WRK-01..07`, chi tiết từng task/runbook & penalty |

---

## Phụ Lục B — 8 Nhóm Danh Mục, 4 `Project Templates`, 3 `KPI Mix Profiles` & Chính Sách SME

### B.1. 8 Nhóm Danh Mục Mặc Định (`catalog` + seed nội bộ, Lớp A)
1. `PT_RESOLUTION`: Kết cục đóng việc (`COMPLETED`, `FIXED`, `WONT_DO`, `DUPLICATE`, `CANNOT_REPRODUCE`, `CANCELLED_BY_CLIENT`).
2. `PT_BLOCKER_REASON`: Lý do tắc nghẽn (`CLIENT_DELAY`, `PROCUREMENT_DELAY`, `DEPENDENCY_BLOCKED`, `TECHNICAL_RISK`, `WAITING_APPROVAL`).
3. `PT_BASELINE_CR_REASON`: Lý do đổi Baseline (`CLIENT_SCOPE_CHANGE`, `CLIENT_DELAY`, `INTERNAL_DEPENDENCY`, `TECHNICAL_RISK`, `EXECUTION_DELAY`).
4. `PT_WORKLOG_ACTIVITY`: Hoạt động giờ công (`ANALYSIS`, `DESIGN`, `DEVELOPMENT`, `TESTING`, `DEPLOYMENT`, `OPERATIONS`, `MEETING`, `ON_SITE`).
5. `PT_RAID_CATEGORY`: Phân loại rủi ro (`SCOPE`, `SCHEDULE`, `COST`, `QUALITY`, `RESOURCE`, `VENDOR`).
6. `PT_TICKET_PRIORITY`: Mức ưu tiên (`P0_CRITICAL`, `P1_HIGH`, `P2_MEDIUM`, `P3_LOW`).
7. `PT_HOLIDAY_SHIFT_POLICY`: Chính sách dịch ngày lễ (`SHIFT_TO_PREVIOUS_WORKDAY`, `SHIFT_TO_NEXT_WORKDAY`, `KEEP_EXACT_DATE`).
8. `PT_STANDARD_WEIGHT`: Định mức trọng số chuẩn (`XS=0.5`, `S=1`, `M=3`, `L=5`, `XL=8`).

### B.2. 4 `Project Templates` & 3 `KPI Mix Profiles` Mặc Định
- **4 `Project Templates`:** `AGILE_SCRUM` (`Backlog/Sprint/Kanban/Timesheet`), `KANBAN_OPS` (`Kanban WIP/Quick Dispatch`), `WATERFALL_GANTT` (`WBS/Gantt/Baseline/Milestone Billing/RAID`), `SERVICE_DESK_SLA` (`Ticket Portal/Dual SLA`).
- **3 `KPI Mix Profiles`:**
  1. `MIX_PROJECT_RD`: `80% Project (KPI-WRK-01..04, 06) / 20% Routine (KPI-WRK-07)`.
  2. `MIX_BACKOFFICE`: `30% Ad-hoc (KPI-WRK-01, 02, 04) / 70% Routine (KPI-WRK-07)`.
  3. `MIX_SHIFT_STORE`: `10% Ad-hoc / 90% Daily Shift Runbook (KPI-WRK-07)`.

### B.3. Chính Sách SME Mặc Định (`pt_tenant_policies`)
- `efficiency_cap_pct = 120.00`; `spot_check_sample_pct = 15.00`; `spot_check_penalty_multiplier = 3.00`; `spot_check_escalated_pct = 50.00` (4 tuần).
- `worklog_attendance_policy = AUDIT_FLAG` (chọn đổi sang `STRICT_BLOCK`); `worklog_tolerance_minutes = 15`.
- `automation_max_depth = 5`; `overdue_grace_minutes = 30`; `sod_relaxed_small_team = false`.

---

## Phụ Lục C — 8 Quy Trình Phê Duyệt Cơ Bản Mặc Định (`workflow`, Lớp A)

| Definition Key | Nghiệp vụ áp dụng | Luồng duyệt mặc định DN nhỏ (`PUBLISHED v1`) | SLA |
| :--- | :--- | :--- | :--- |
| `project_task.charter` | Phê duyệt `Project Charter` | PM lập -> Giám đốc/Trưởng đơn vị duyệt (khi vượt ngưỡng ngân sách) | 24h |
| `project_task.baseline_cr` | Điều chỉnh Baseline (`CR`) | Assignee/PM đề xuất -> Trưởng đơn vị/PMO duyệt + chọn chính sách KPI | 24h |
| `project_task.blocker_waiver` | Xác nhận miễn trừ `WAITING_BLOCKED` | Assignee báo -> Quản lý trực tiếp xác nhận nguyên nhân khách quan | 8h |
| `project_task.task_acceptance` | Nghiệm thu chất lượng (`SoD`) | Assignee gửi -> Reviewer/QA (`!= Assignee`) chấm `Q_i` & duyệt | 24h |
| `project_task.milestone_signoff` | Nghiệm thu Cột mốc Thanh toán | PM trình -> Trưởng đơn vị/Ban GĐ xác nhận phát hành hóa đơn | 48h |
| `project_task.weekly_routine_batch` | Nghiệm thu gộp tuần & `Spot-Check` | Nhân sự nộp -> Trưởng phòng kiểm `15%` mẫu & duyệt gộp | 24h |
| `project_task.worklog_exception` | Duyệt Worklog vượt giờ công `S09` | Nhân sự giải trình -> Quản lý kiểm tra & duyệt ngoại lệ | 24h |
| `project_task.kpi_snapshot_freeze` | Chốt kỳ `TaskKpiLedgerSnapshot` | HR KPI lập -> Trưởng đơn vị/GĐ xác nhận trước khi đẩy sang `kpi` S11 | 24h |

---

## Phụ Lục D — Bộ Dữ Liệu Mẫu Test 2 Lớp (`Công ty TNHH TM & SX Minh An` — Lớp B)

> Đồng nhất với Sprint 15 & Sprint 17. Toàn bộ bản ghi mang **`is_demo_data = true`** và tiền tố mã **`DEMO-*`**, **KHÔNG chạy trong Flyway production**, chỉ nạp opt-in qua `FL16-S03` và xóa sạch an toàn qua `FL16-S04`.

- **2 Dự án mẫu:**
  - `DEMO-PRJ-WF`: Triển khai Kho vận mới (`WATERFALL_GANTT` — 2 Phase, 2 Billing Milestones, 8 task phụ thuộc `FS/SS`, có sẵn `Baseline v1.0` & 1 `Baseline CR` chờ duyệt).
  - `DEMO-PRJ-SC`: Nâng cấp Cổng đặt hàng B2B (`AGILE_SCRUM` — 1 Active Sprint, 6 Story/Task/Bug có 1 `Bug CAUSED_BY`, `WIP Limit = 3`, 1 task `REOPENED` lần 1).
- **2 `Department Routine Streams`:** `DEMO-STR-KHO` (Luồng Vận hành Kho — `Daily Shift Runbook` 8 dòng khung giờ `08:00/12:00/17:00`, `1` dòng quá hạn `MISSED_OCCURRENCE`) & `DEMO-STR-KT` (Luồng Kế toán — mẫu lặp chốt sổ cuối tháng `SHIFT_TO_PREVIOUS_WORKDAY` + `Backup Matrix` 2 cấp).
- **Ticket Service Desk:** `3` Ticket `P1/P2/P3` (`1` đang `WAITING_FOR_REQUESTER` pause SLA, `1` sắp chạm `90%`).
- **Nghiệm thu tuần & KPI Snapshot:** `1` phiếu `Weekly Routine Sign-off` có sẵn mẫu `Spot-Check` (`15%`) và `1` bản `PREVIEW` đủ cả **7 chỉ số `KPI-WRK-01..07`** để kiểm thử đối soát & minh chứng ngay.

---

## 6. Checklist Cổng Review Điểm 1 (BA Operational Flow Gate)

- [x] Mọi luồng có mã `FL01`–`FL16` (Phần 2) và bảng thao tác 8 cột đầy đủ (Phần 3).
- [x] Đúng **77** bước thao tác có `OP ID` duy nhất (`FL01-S01`..`FL16-S04`), rõ vai trò, màn hình, trường nhập, nút bấm, xử lý, kết quả và nhánh lỗi.
- [x] Đủ 5 chỉ số `PM-01..05`, 7 công thức `KPI-WRK-01..07`, Chống gian lận 7 tầng, `BR-W01..32`, `EC-01..19`, `US-WRK-01..40`.
- [x] Đủ 4 Phụ lục Gói Khởi tạo DN nhỏ (7 form, 6 mẫu in, 8 danh mục/4 template/3 mix, 8 quy trình, bộ dữ liệu mẫu Minh An 2 lớp).
- [x] 0 emoji Unicode; 0 từ kỹ thuật trong copy người dùng đề xuất; sẵn sàng ánh xạ 1-1 sang `DES-UI-S18-001` (Điểm Review 2).

---

## 7. Lịch Sử Phiên Bản

| Phiên bản | Ngày | Thay đổi | Người thực hiện / Trạng thái review |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-11-15 | Khởi tạo phân tích dự án & liên thông KPI | `sdlc-ba` / Superseded by 0.2 |
| 0.2 | 2026-11-15 | Mở rộng 3 không gian việc, 4 mô hình lặp, 7 công thức KPI, 12 luồng, `BR-W01..28`, `EC-01..15`, `US-WRK-01..36` | `sdlc-ba` / Approved via `CONF-S18-001` 1.0 |
| 1.0 | 2026-12-28 | Chuẩn hóa theo `BA_ANALYSIS_TEMPLATE.md` (**Điểm Review 1**): đồng bộ `ADR-S22-001` 1.0 (Module #14), chi tiết hóa **16 luồng / 77 thao tác `FL01-S01..FL16-S04`**, mở rộng `BR-W29..32`, `EC-16..19`, `US-WRK-37..40`, và thêm **4 Phụ lục A–D Gói Khởi tạo DN nhỏ** | `sdlc-ba` (PM tuần tự) / In Review — Pending Owner Review (Self-reviewed) |
