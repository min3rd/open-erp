# Sprint 17 Reading Guide — Module Thu Chi & Kế Toán Doanh Nghiệp (`accounting`, Module #13 In-Process)

| Thuộc tính | Giá trị |
| :--- | :--- |
| ID | `READ-S17-001` |
| Sprint | Sprint 17 — `sprint_17_plugin_accounting` |
| Trạng thái | **CLOSED (2027-01-02)** — `PR #241 Open — Pending Owner merge` (`FEAT-90`, `TASK-837..843` Done; `0` Critical / `0` High mở; đã nâng cấp liên kết 11 module & xem trực tiếp Office WebApp) |
| Phiên bản | `1.4` |
| Ngày cập nhật | `2027-01-02` |
| Điều phối / Cập nhật | `sdlc-pm` (thực hiện tuần tự BA/SA theo chỉ thị người dùng; Self-reviewed) |
| Tài liệu nền tảng | [AGENTS.md](../../../AGENTS.md) · [core_sdlc.md](../../../.agents/rules/core_sdlc.md) · [ui_ux_standards.md](../../../.agents/rules/ui_ux_standards.md) · [api_standards.md](../../../.agents/rules/api_standards.md) · [ADR-S22-001](../sprint_22_modular_monolith/05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md) |

> [!IMPORTANT]
> **Cổng Review 2 Điểm Cho Chủ Dự Án (Chỉ cần review đúng 2 tài liệu này trước khi tách item lập trình):**
> 1. **Điểm Review 1 — BA (Luồng nghiệp vụ chi tiết theo từng thao tác `FL01-S01`..`FL16-S04` — 80 bước + Công thức §1.5 + 4 Phụ lục Biểu mẫu/Danh mục/COA/Matrix/Quy trình/Dữ liệu mẫu SME):** [01_ANL-S17-001_accounting_finance_workflows.md](./02_analysis/01_ANL-S17-001_accounting_finance_workflows.md) (`v1.0`, theo [BA_ANALYSIS_TEMPLATE.md](../../system/templates/BA_ANALYSIS_TEMPLATE.md))
> 2. **Điểm Review 2 — SA (Thiết kế từng màn hình `SCR-S17-00..19` & từng nút bấm `ACT-S17-001..080` ánh xạ 1-1 đủ 80/80 thao tác BA):** [01_DES-UI-S17-001_accounting_ui_ux.md](./06_designs/ui/01_DES-UI-S17-001_accounting_ui_ux.md) (`v0.1`, theo [SA_UI_DESIGN_TEMPLATE.md](../../system/templates/SA_UI_DESIGN_TEMPLATE.md))

---

## 1. Mục Tiêu Sprint 17 & Đồng Bộ Kiến Trúc Modular Monolith SME

Xây dựng **Module Quản Lý Thu Chi, Ngân Quỹ & Kế Toán Doanh Nghiệp (`accounting`, module thứ 13 in-process)** đóng vai trò **Trung tâm Tài chính & Sổ cái Hợp nhất** phục vụ đồng thời **5 loại hình doanh nghiệp** (*Thương mại & Phân phối*, *Sản xuất*, *Dịch vụ / Dự án*, *SME Thu-Chi tinh gọn `CASHBOOK_ONLY`*, và *Doanh nghiệp Đại chúng / Đã IPO / Niêm yết `HOSE/HNX/UPCoM` & Tập đoàn Mẹ - Con*).

**Lưu ý kiến trúc hiện hành (`ADR-S22-001` 1.0, áp dụng từ `2026-12-17`):**
- Backend: một Fast-JAR Quarkus duy nhất chứa Core + module `accounting` (`plugins/accounting` legacy path, package `com.vn9melody.openerp.plugins.accounting.*`, `ModuleKey.ACCOUNTING`, `@PersistenceUnit("pu-accounting")`).
- Database: một schema PostgreSQL `public`, **50 bảng `acc_*`**, `tenant_id UUID NOT NULL` + RLS `ENABLE/FORCE` fail-closed dưới `openerp_app`, Flyway `V12.18.0__accounting_module_schema.sql` & `V12.19.0__accounting_module_seed.sql`.
- Tích hợp liên module: **chỉ in-process** qua interface CDI trong package `api/` (DTO `record`) và outbox `module_outbox_events` (idempotent qua `acc_inbox_events`). Cấm REST nội bộ, gRPC hay Kafka data plane.
- Frontend: một web dist same-origin `/modules/accounting/main.js`, API trực tiếp `/api/v1/accounting/**`, tuân thủ `ui_ux_standards.md` §1–§13.

---

## 2. Bản Đồ Tài Liệu & Trình Tự Đọc (Bước 00–09)

| Thứ tự | Bước | Mã tài liệu | Tệp | Nội dung chính | Phiên bản | Trạng thái |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `00.01` | `00` | `READ-S17-001` | [00_READING_GUIDE.md](./00_READING_GUIDE.md) | Định hướng đọc, Cổng Review 2 Điểm, danh mục ID & cổng kiểm soát | `1.1` | Active |
| `01.01` | `01` | `RAW-S17-001` | [01_RAW-S17-001_accounting_finance_requirements.md](./01_raw_notes/01_RAW-S17-001_accounting_finance_requirements.md) | Yêu cầu gốc 5 hình thái DN + yêu cầu hoàn thiện & Gói Khởi tạo DN nhỏ (2026-12-28) | `0.3` | Updated (Delta Pending) |
| `02.01` | `02` | `ANL-S17-001` | [01_ANL-S17-001_accounting_finance_workflows.md](./02_analysis/01_ANL-S17-001_accounting_finance_workflows.md) | **Điểm Review 1 (BA):** 16 luồng `FL01`–`FL16`, **80 thao tác** bảng 8 cột, công thức §1.5, **4 Phụ lục A–D** (8 form, 10 mẫu in, 8 danh mục/COA/18 matrix, 10 quy trình SME, bộ dữ liệu mẫu Minh An), `BR-A01..28`, `EC-01..18`, `37 US` | `1.0` | In Review — Pending Owner Review |
| `03.01` | `03` | `BENCH-S17-001` | [01_BENCH-S17-001_accounting_finance_benchmarks.md](./03_benchmarks/01_BENCH-S17-001_accounting_finance_benchmarks.md) | Đối sánh 12 hệ thống Tài chính/Kế toán/Hợp nhất/IPO + 14 bài học | `0.2` | Approved (Baseline) |
| `04.01` | `04` | `CONF-S17-001` | [01_CONF-S17-001_sprint_17_scope_and_ac.md](./04_confirmation/01_CONF-S17-001_sprint_17_scope_and_ac.md) | `Q1`–`Q16` & `AC-01..27` (v1.0 APPROVED) + **Delta 1.1** (`Q17`–`Q20`, `AC-28..31`, `ADR-S22-001`) | `1.1` | v1.0 APPROVED; Delta 1.1 Pending |
| `05.01` | `05` | `SOL-S17-001` | [01_SOL-S17-001_accounting_architecture_solution.md](./05_solutions/01_SOL-S17-001_accounting_architecture_solution.md) | Giải pháp Module #13 in-process, 12 quyết định `DEC-S17-01..12`, 7 seeders Lớp A/B | `0.1` | Draft (Self-reviewed) |
| `06.01` | `06` | `DES-ARCH-S17-001` | [01_DES-ARCH-S17-001_accounting_module_architecture.md](./06_designs/architecture/01_DES-ARCH-S17-001_accounting_module_architecture.md) | Đăng ký `ModuleRegistry`, cấu trúc gói, outbox events, cache Redis, 3 sequence diagrams | `0.1` | Draft (Self-reviewed) |
| `06.02` | `06` | `DES-DB-S17-001` | [01_DES-DB-S17-001_accounting_database_design.md](./06_designs/db/01_DES-DB-S17-001_accounting_database_design.md) | ERD & **50 bảng `acc_*`** (10 nhóm), `is_demo_data`, RLS fail-closed, Flyway `V12.18.0`/`V12.19.0` | `0.1` | Draft (Self-reviewed) |
| `06.03` | `06` | `DES-API-S17-001` | [01_DES-API-S17-001_accounting_api_design.md](./06_designs/api/01_DES-API-S17-001_accounting_api_design.md) | Contract `/api/v1/accounting/**`, enums 1-1, mã lỗi `UPPER_SNAKE_CASE`, ma trận test PG/Redis thật | `0.1` | Draft (Self-reviewed) |
| `06.04` | `06` | `DES-UI-S17-001` | [01_DES-UI-S17-001_accounting_ui_ux.md](./06_designs/ui/01_DES-UI-S17-001_accounting_ui_ux.md) | **Điểm Review 2 (SA):** 20 màn hình `SCR-S17-00..19`, ánh xạ 1-1 đủ **80/80 `FLxx-Syy`** sang `ACT-S17-001..080` & `#accounting-*` | `0.1` | Draft — Pending Owner Review |
| `06.05` | `06` | `TRACE-S17-001` | [01_TRACE-S17-001_requirements_traceability.md](./06_designs/01_TRACE-S17-001_requirements_traceability.md) | Ma trận truy vết `US/BR/EC -> FLxx-Syy -> AC-01..31 -> SOL/DES -> SCR/ACT` | `0.1` | Draft (Self-reviewed) |
| `07` | `07` | `FEAT-90`, `TASK-837..843` | [07_items/](./07_items/FEAT-90_accounting_module_13_inprocess.md) | 8 file tracking độc lập (GitHub Issues `#233`–`#240`) | `1.0` | **Done** |
| `08` | `08` | `TR-S17-001` | [01_TR-S17-001_accounting_acceptance.md](./08_testing/01_TR-S17-001_accounting_acceptance.md) | Một TR canonical duy nhất + 12 ảnh r2 nhúng (Office WebApp PDF/CSV, 11 module) + ma trận `AC-01..31` | `2.0` | **PASS** |
| `09` | `09` | `REV-S17-001`, `REV-S17-002` | [01_REV-S17-001_sprint_review.md](./09_review/01_REV-S17-001_sprint_review.md) · [02_REV-S17-002_independent_review.md](./09_review/02_REV-S17-002_independent_review.md) | Đánh giá độc lập R1+R2 (`0` Critical / `0` High) & biên bản đóng Sprint DoD Gate (PR `#241`) | `2.0`/`2.0` | **CLOSED / PASS** |

---

## 3. Cổng Kiểm Soát Riêng Biệt (Separate Gates)

| Gate | Trạng thái | Người quyết định | Nguồn / Phiên bản / Ngày |
| :--- | :--- | :--- | :--- |
| Scope approval | **Approved 1.0** | Chủ dự án | `CONF-S17-001` 1.0 (2026-11-15); Delta 1.1 chờ xác nhận kèm Review 2 điểm |
| Điểm Review 1 — BA Operational Flows (`ANL-S17-001`) | **Pending Owner Review** | Chủ dự án | `ANL-S17-001` 1.0 (2026-12-28, Self-reviewed) |
| Điểm Review 2 — SA Screen & Button Design (`DES-UI-S17-001`) | **Pending Owner Review** | Chủ dự án | `DES-UI-S17-001` 0.1 (2026-12-28, Self-reviewed) |
| Design ready (`SOL` + `DES-*`) | **Draft — Self-reviewed** | Architect / Independent Reviewer | Pending Owner & Independent Review |
| QA sign-off (`TR-S17-001`) | **PASS** | QA (`sdlc-qa`) | `TR-S17-001` v2.0 (2027-01-02): PG16+Redis7 4/4, Arch/Reg 12/12, API v2 28/28, Browser v2 15/15 |
| Independent review (`REV-S17-002`) | **PASS (0 Critical / 0 High)** | Subagent `research` độc lập | `REV-S17-002` v2.0 (2027-01-02): Round 1 (`V12.20.0` + 9 High) & Round 2 (Blob download, outbox TX, PDF watermark `"NONE"`) verified |
| PM đánh giá DoD (`REV-S17-001`) | **PASS / CLOSED** | PM (`sdlc-pm`) | `REV-S17-001` v2.0 (2027-01-02) |
| Customer acceptance | Pending Owner PR merge | Chủ dự án | PR nhắm `develop` (không tự động merge) |
| Closure | **CLOSED (PR Open)** | PM sau nghiệm thu | 2027-01-02; xem [User Guide](../../06_user_guides/sprint_17_accounting_user_guide.md), [Deployment Guide](../../07_deployment_guides/accounting_deployment_guide.md), [Developer Guide](../../08_developer_guides/accounting_developer_guide.md), [Entity Registry](../../system/entity_registry/README.md) |

---

## 4. Liên Kết Phụ Thuộc Hệ Thống & Các Module Khác (Modular Monolith SME)

| Module / Sprint | Vai trò với `accounting` | Ràng buộc tích hợp |
| :--- | :--- | :--- |
| **Core Platform & IAM** | Xác thực `tenant_id`, RBAC, Data Scope, `ModuleRegistry`, Entity Registry | RLS fail-closed `openerp_app`; module tắt `403 MODULE_DISABLED_FOR_TENANT` |
| **`org-structure`, `catalog`, `employee`** | Chi nhánh, phòng ban (`Cost Center`), tiền tệ/thuế/ngân hàng BIN, nhân viên | Interface CDI `api/`, phân trang trọn vẹn |
| **`form` (Sprint 08)** | 8 biểu mẫu động 3 tầng (`GRID`, `IMAGE_UPLOAD`, `SIGNATURE`) | `FormDefinitionQueryApi`; khóa `System Locked Core Fields`, lưu `form_version` |
| **`workflow` (Sprint 08)** | 10 quy trình duyệt `DOA/SoD` (`accounting.*`) | Pattern `WorkflowAccountingDefinitionSeeder` |
| **`office-webapp`** | Xem trực tiếp chứng từ kết xuất PDF/DOCX/XLSX & bảng tính CSV (Trial Balance, P&L, Aging, VAT, BCTC) ngay trong ứng dụng | `@shared/office` (`openOfficeTarget` / `/settings/apps/office-webapp?fileUrl=...`) |
| **`document-template` (Sprint 16)** | 10 mẫu in/email (`ACC_TPL_*`, auto-seed qua `AccountingTemplateBootstrapApi`) + lịch sử render | `DocumentOutputApi`, `DocumentEmailApi`, `AccountingTemplateBootstrapApi` |
| **`inventory` (Sprint 13)** | Biến động giá trị tồn kho, giá vốn `632`, dự phòng `2294` | Outbox `inventory.*` -> `AccountingOutboxEventHandler` |
| **`crm` (Sprint 14)** | Khách hàng, đơn bán/phải thu `AR` (`131`) & picker đối tác | `CrmAccountingLookupApi` + outbox `crm.*` |
| **`purchasing` (Sprint 15)** | Nhà cung cấp, `Vendor Bill` (`331`) & picker đối tác | `PurchasingAccountingLookupApi` + outbox `purchasing.vendor_bill.posted` |
| **`payroll` (Sprint 10)** | Chi phí lương/BHXH/TNCN, cấn trừ tạm ứng `141` | Outbox `PROPOSED` (dành cho giai đoạn kế tiếp khi module payroll hoạt động) |
| **`in-app-notification`** | Thông báo duyệt đề nghị, hoàn ứng, đóng sổ, CBTT `TT96` | `AccountingEventPublisher` -> `AccountingNotificationEventHandler` |

---

## 5. Danh Mục ID (`ID Registry`)

| ID | File / Reservation | Owner | Trạng thái |
| :--- | :--- | :--- | :--- |
| `READ-S17-001` | `00_READING_GUIDE.md` | `sdlc-pm` | Used (`v1.1`) |
| `RAW-S17-001` | `01_raw_notes/01_RAW-S17-001_accounting_finance_requirements.md` | `sdlc-ba` | Used (`v0.3`) |
| `ANL-S17-001` | `02_analysis/01_ANL-S17-001_accounting_finance_workflows.md` | `sdlc-ba` | Used (`v1.0`) |
| `BENCH-S17-001` | `03_benchmarks/01_BENCH-S17-001_accounting_finance_benchmarks.md` | `sdlc-ba` | Used (`v0.2`) |
| `CONF-S17-001` | `04_confirmation/01_CONF-S17-001_sprint_17_scope_and_ac.md` | `sdlc-ba` / Owner | Used (`v1.1`) |
| `SOL-S17-001` | `05_solutions/01_SOL-S17-001_accounting_architecture_solution.md` | `sdlc-architect` | Used (`v0.1`) |
| `DES-ARCH-S17-001` | `06_designs/architecture/01_DES-ARCH-S17-001_accounting_module_architecture.md` | `sdlc-architect` | Used (`v0.1`) |
| `DES-DB-S17-001` | `06_designs/db/01_DES-DB-S17-001_accounting_database_design.md` | `sdlc-architect` | Used (`v0.1`) |
| `DES-API-S17-001` | `06_designs/api/01_DES-API-S17-001_accounting_api_design.md` | `sdlc-architect` | Used (`v0.1`) |
| `DES-UI-S17-001` | `06_designs/ui/01_DES-UI-S17-001_accounting_ui_ux.md` | `sdlc-architect` | Used (`v0.1`) |
| `TRACE-S17-001` | `06_designs/01_TRACE-S17-001_requirements_traceability.md` | `sdlc-pm` | Used (`v0.1`) |
| `TR-S17-001` | `08_testing/01_TR-S17-001_accounting_acceptance.md` (một TR canonical) | `sdlc-qa` | Used (`v2.0` PASS) |
| `REV-S17-001` | `09_review/01_REV-S17-001_sprint_review.md` | `sdlc-pm` | Used (`v2.0` CLOSED) |
| `REV-S17-002` | `09_review/02_REV-S17-002_independent_review.md` | Independent Reviewer | Used (`v2.0` PASS) |
