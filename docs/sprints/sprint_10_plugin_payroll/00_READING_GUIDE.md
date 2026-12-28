# [00] Sprint 10 — Module Tiền Lương (`payroll` — Module #15 in-process)

| Trường | Giá trị |
| :--- | :--- |
| ID / phiên bản / cập nhật | `READ-S10-001` / `1.0` / `2026-12-28` |
| Trạng thái tài liệu / sprint | **READY FOR 2-POINT OWNER REVIEW + DELTA 1.2 SME STARTER PACK** — Scope nền `v1.0`/`v1.1` đã duyệt; bộ docs `01–06` hoàn tất theo `ADR-S22-001` 1.0 (Self-reviewed); chưa có `07_items/`/code |
| Owner / reviewer | `sdlc-pm` (thực hiện tuần tự BA -> Architect) / Chờ Chủ dự án duyệt Điểm Review 1, Điểm Review 2 & Delta 1.2 |
| Đầu vào / đọc trước | [RAW-S10-001](01_raw_notes/01_RAW-S10-001_payroll_plugin_requirements.md) (v0.3) · [ADR-S22-001](../sprint_22_modular_monolith/05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md) 1.0 · [Sprint 09](../sprint_09_plugin_attendance_timesheet/00_READING_GUIDE.md) · [Sprint 16](../sprint_16_plugin_document_template/00_READING_GUIDE.md) |
| Đọc tiếp (2 Điểm Review) | **Điểm Review 1 (BA):** [ANL-S10-001](02_analysis/01_ANL-S10-001_payroll_plugin.md) (v1.0) -> **Điểm Review 2 (SA UI):** [DES-UI-S10-001](06_designs/ui/01_DES-UI-S10-001_payroll_ui_ux.md) (v0.1) |

> **Review 2 Điểm cho Chủ dự án:** Bạn chỉ cần duyệt **(1)** [ANL-S10-001](02_analysis/01_ANL-S10-001_payroll_plugin.md) v1.0 (`14` luồng / **`58` thao tác `FL01-S01`..`FL14-S04`**, công thức pháp lý 2026 & **Gói Khởi tạo DN nhỏ 2 lớp**) và **(2)** [DES-UI-S10-001](06_designs/ui/01_DES-UI-S10-001_payroll_ui_ux.md) v0.1 (**`16` màn hình `SCR-S10-00..15`**, **`58/58` ánh xạ 1-1** nút bấm `ACT-S10-001..058`), cùng **Delta 1.2** tại [CONF-S10-001](04_confirmation/01_CONF-S10-001_sprint_10_scope_and_ac.md).

## 1. Tóm Tắt Điều Hướng & Kiến Trúc Hiện Hành

Sprint 10 xây dựng **module `payroll` (#15 in-process)** trong Modular Monolith SME:
- **Backend:** `@PersistenceUnit("pu-payroll")`, schema `public`, **34 bảng `pay_*`** + RLS `ENABLE/FORCE` fail-closed dưới `openerp_app`, Flyway `V12.22.0`/`V12.23.0`, base API **`/api/v1/payroll/**`**.
- **Frontend:** `@shared/module-host` tĩnh same-origin `/modules/payroll/main.js`, route `/apps/payroll/*` & `/m/payroll/*`.
- **Liên module in-process:** nhận công từ `attendance` (S09 — đề xuất `AttendanceTimesheetQueryApi` hoặc outbox `attendance.timesheet.locked`), dùng `form` (S08) cho 5 biểu mẫu, `workflow` (S08) cho 6 quy trình duyệt, `document-template` (S16) cho `Payslip PDF + Batch Mail-Merge` / `SalaryDecision` / `Excel kế toán`, và phát `payroll.run.locked` sang `accounting` (S17).
- **Gói Khởi tạo DN nhỏ (2 lớp):** Lớp A tự nạp 6 nhóm cấu hình mặc định (**0 giao dịch giả**); Lớp B nạp/xóa sạch bộ dữ liệu mẫu **Công ty TNHH TM & SX Minh An** (`is_demo_data = true` / `DEMO-*`).

## 2. Lộ Trình Đọc (`00–09`)

| Thứ tự | ID | Link file | Nội dung chính | Owner | Trạng thái |
| :--- | :--- | :--- | :--- | :--- | :--- |
| 01.01 | `RAW-S10-001` | [Yêu cầu gốc](01_raw_notes/01_RAW-S10-001_payroll_plugin_requirements.md) | Nguyên văn R1–R4, 16 câu đã chốt + §8 yêu cầu Module #15, 2 điểm review & SME Starter Pack | BA | `0.3` |
| 02.01 | `ANL-S10-001` | [Phân tích chi tiết (Điểm Review 1)](02_analysis/01_ANL-S10-001_payroll_plugin.md) | 6 vai trò, công thức §1.5, **14 luồng / 58 thao tác**, `BR-P01..20`, `E01..15`, 29 US, Phụ lục A–D | BA | `1.0` — Chờ duyệt |
| 03.01 | `BENCH-S10-001` | [Đối chuẩn payroll](03_benchmarks/01_BENCH-S10-001_payroll_benchmarks.md) | 10 sản phẩm/nhóm, 7 chủ đề, 12 bài học | BA | `0.1` |
| 04.01 | `CONF-S10-001` | [Scope, AC & Delta 1.2](04_confirmation/01_CONF-S10-001_sprint_10_scope_and_ac.md) | Giữ nguyên phê duyệt `1.0`/`1.1` (`28` AC nền) + Phụ lục Delta `1.2` (`Q17–Q20`, `AC-D01..04`) | BA + Chủ dự án | `1.2` — Delta chờ duyệt |
| 05.01 | `SOL-S10-001` | [Giải pháp kiến trúc](05_solutions/01_SOL-S10-001_payroll_architecture_solution.md) | Delta `ADR-S22-001`, contract thật vs `PROPOSED`, `DEC-S10-01..12`, 7 seeders | Architect | `0.1` — Self-reviewed |
| 06.01 | `DES-ARCH-S10-001` | [Kiến trúc module](06_designs/architecture/01_DES-ARCH-S10-001_payroll_module_architecture.md) | `ModuleKey.PAYROLL`, `pu-payroll`, outbox/`pay_inbox_events`, Redis, 3 sequence diagrams | Architect | `0.1` — Self-reviewed |
| 06.02 | `DES-DB-S10-001` | [Thiết kế CSDL](06_designs/db/01_DES-DB-S10-001_payroll_database_design.md) | ERD & **34 bảng `pay_*`** (8 nhóm), RLS fail-closed, `V12.22.0`/`V12.23.0` | Architect | `0.1` — Self-reviewed |
| 06.03 | `DES-API-S10-001` | [Thiết kế API Contract](06_designs/api/01_DES-API-S10-001_payroll_api_design.md) | `/api/v1/payroll/**`, enums 1-1 Java/TS, 4 response archetypes, mã lỗi, PG/Redis test matrix | Architect | `0.1` — Self-reviewed |
| 06.04 | `DES-UI-S10-001` | [Thiết kế màn hình & nút bấm (Điểm Review 2)](06_designs/ui/01_DES-UI-S10-001_payroll_ui_ux.md) | **16 màn hình (`SCR-S10-00..15`)**, **58/58 ánh xạ 1-1 (`ACT-S10-001..058`)**, Stable ID, Mobile `>=40px` | Architect | `0.1` — Chờ duyệt |
| 06.05 | `TRACE-S10-001` | [Ma trận truy vết](06_designs/01_TRACE-S10-001_requirements_traceability.md) | Phủ `58/58` OP, `32/32` AC, `29/29` US, `20/20` BR, `15/15` EC, `34/34` bảng | Architect | `0.1` — Self-reviewed |
| 07.01+ | `FEAT/TASK` | *(Chưa tạo)* | Chỉ cấp số sau khi Chủ dự án duyệt Điểm Review 1, Điểm Review 2 & Delta 1.2 | Developer | Chờ cổng thiết kế |
| 08.01+ | `TP/TR-S10-001` | *(Chưa tạo)* | Kế hoạch & báo cáo kiểm thử canonical (1 TR duy nhất) | QA | Chờ code |
| 09.01 | `REV-S10-001` | *(Chưa tạo)* | DoD Gate & biên bản đóng sprint | PM | Chờ QA |

## 3. Gate Riêng Biệt

| Gate | Trạng thái | Người quyết định | Nguồn / Phiên bản / Ngày |
| :--- | :--- | :--- | :--- |
| Scope & AC nền (`CONF-S10-001` v1.0/v1.1) | **APPROVED** (bảo toàn lịch sử) | Chủ dự án | `CONF-S10-001` 1.0 (`2026-11-02`), 1.1 (`2026-11-15`) |
| Delta 1.2 SME Starter Pack (`Q17–Q20`, `AC-D01..04`) | **Pending Owner Confirmation** | Chủ dự án | `CONF-S10-001` 1.2 (`2026-12-28`) |
| Điểm Review 1 — BA (`ANL-S10-001` v1.0) | **Pending Owner Review** (Self-reviewed) | Chủ dự án | `ANL-S10-001` 1.0 (`2026-12-28`) |
| Điểm Review 2 — SA UI (`DES-UI-S10-001` v0.1) | **Pending Owner Review** (Self-reviewed) | Chủ dự án | `DES-UI-S10-001` 0.1 (`2026-12-28`) |
| Implementation (`07_items/` & `src/`) | Pending | Developer | — |
| QA sign-off (`TR-S10-001`) | Pending | QA | — |
| PM DoD / Customer acceptance / Closure | Pending | PM + Chủ dự án | — |

## 4. Danh Mục ID Đã Cấp

| TYPE / ID | Đường dẫn | Owner | Trạng thái |
| :--- | :--- | :--- | :--- |
| `READ-S10-001` | [00_READING_GUIDE.md](00_READING_GUIDE.md) | PM | Used — `1.0` |
| `RAW-S10-001` | [01_raw_notes/](01_raw_notes/) | BA | Used — `0.3` |
| `ANL-S10-001` | [02_analysis/](02_analysis/) | BA | Used — `1.0` (Điểm Review 1) |
| `BENCH-S10-001` | [03_benchmarks/](03_benchmarks/) | BA | Used — `0.1` |
| `CONF-S10-001` | [04_confirmation/](04_confirmation/) | BA + Chủ dự án | Used — `1.2` (`1.0`/`1.1` Approved, Delta `1.2` Pending) |
| `SOL-S10-001` | [05_solutions/](05_solutions/) | Architect | Used — `0.1` |
| `DES-ARCH/DB/API/UI-S10-001`, `TRACE-S10-001` | [06_designs/](06_designs/) | Architect | Used — `0.1` (`DES-UI` là Điểm Review 2) |
| `FEAT/TASK/BUG` | *(Chưa cấp)* | Developer / QA | Cấp sau khi duyệt Design Gate |

## 5. Liên Hệ Các Sprint / Module Khác

| Nguồn | Tài sản sử dụng | Cách tích hợp (in-process) |
| :--- | :--- | :--- |
| Core IAM / RBAC / Scope | `IamDirectoryApi`, `ScopeProjectionService`, `TenantContext` | Phân quyền `payroll:read` vs `payroll:self:read`, phạm vi `DEPT` |
| Sprint 05 (`catalog`) | Loại hợp đồng, chức danh | Gán cấu trúc lương & `PayBand` |
| Sprint 07 (`employee`) | Hồ sơ nhân viên, ngày vào/nghỉ | Đối tượng tính lương & người phụ thuộc |
| Sprint 08 (`form`, `workflow`) | `FormDefinitionQueryApi`, Workflow engine | 5 biểu mẫu động 3 tầng & 6 quy trình `payroll.*` |
| Sprint 09 (`attendance`) | `attendance.timesheet.locked` + `AttendanceTimesheetQueryApi` (`PROPOSED`) | Nguồn công đã khóa & `ot_minutes` |
| Sprint 16 (`document-template`) | `DocumentOutputApi`, `DocumentEmailApi` | `Payslip PDF + Batch Mail-Merge`, `SalaryDecision`, `Excel kế toán/BHXH/Analytics` |
| Sprint 17 (`accounting`) | Outbox `payroll.run.locked` | Chuyển bảng lương đã khóa sang hạch toán tự động |
| Sprint 11 (`kpi`) / Sprint 18 (`project-task`) | Kênh input thưởng `KPI` mở (`POST /inputs/kpi-channel`) | Nạp điểm/thưởng quy đổi không phụ thuộc cứng |

## 6. Lịch Sử Phiên Bản

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| `0.1`–`0.4` | `2026-11-02`–`2026-11-15` | Khởi tạo Sprint-Pack, trả lời 16/16 câu, `CONF-S10-001` `1.0` APPROVED & liên kết Sprint 16 `document-template` | BA Agent + Chủ dự án |
| `1.0` | `2026-12-28` | Hoàn thiện toàn bộ tài liệu bước `01–06` theo `ADR-S22-001` 1.0 (Module #15, 34 bảng `pay_*`, `V12.22.0`/`V12.23.0`), chuẩn hóa **2 Điểm Review (`ANL` 1.0 + `DES-UI` 0.1, 58/58 ánh xạ 1-1)** & **Delta 1.2 SME Starter Pack** | `sdlc-pm` (tuần tự BA -> Architect) — Self-reviewed |
