# Sprint 15 Reading Guide — Module Mua Hàng & Cung Ứng (`purchasing`, Module #12 In-Process)

| Thuộc tính | Giá trị |
| :--- | :--- |
| ID | `READ-S15-001` |
| Sprint | Sprint 15 — `sprint_15_plugin_purchasing` |
| Trạng thái | **`CLOSED` (`2027-01-01`) — PR #230 Open (Pending Owner merge to `develop`)** · **CONF 1.0 APPROVED (2026-11-15) + Delta 1.1 Implemented** · **Carry-over fix Sprint 14: `TASK-824..829` Done/QA verified — PR #221 merged (`bc70675a`)** |
| Phiên bản | `2.0` |
| Ngày cập nhật | `2027-01-01` |
| Điều phối / Cập nhật | `sdlc-pm` (thực hiện tuần tự BA/SA theo chỉ thị người dùng; Self-reviewed) |
| Tài liệu nền tảng | [AGENTS.md](../../../AGENTS.md) · [core_sdlc.md](../../../.agents/rules/core_sdlc.md) · [ui_ux_standards.md](../../../.agents/rules/ui_ux_standards.md) · [api_standards.md](../../../.agents/rules/api_standards.md) · [ADR-S22-001](../sprint_22_modular_monolith/05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md) |

> [!IMPORTANT]
> **Cổng Review 2 Điểm Cho Chủ Dự Án (Chỉ cần review đúng 2 tài liệu này trước khi tách item lập trình):**
> 1. **Điểm Review 1 — BA (Luồng nghiệp vụ chi tiết theo từng thao tác `FL01-S01`..`FL15-S04` — 71 bước + Công thức + 4 Phụ lục Biểu mẫu/Danh mục/Quy trình/Dữ liệu mẫu SME):** [01_ANL-S15-001_purchasing_supply_workflows.md](./02_analysis/01_ANL-S15-001_purchasing_supply_workflows.md) (`v1.1`, theo [BA_ANALYSIS_TEMPLATE.md](../../system/templates/BA_ANALYSIS_TEMPLATE.md))
> 2. **Điểm Review 2 — SA (Thiết kế từng màn hình `SCR-S15-00..16` & từng nút bấm `ACT-S15-*` ánh xạ 1-1 đủ 71/71 thao tác BA):** [01_DES-UI-S15-001_purchasing_ui_ux.md](./06_designs/ui/01_DES-UI-S15-001_purchasing_ui_ux.md) (`v0.2`, theo [SA_UI_DESIGN_TEMPLATE.md](../../system/templates/SA_UI_DESIGN_TEMPLATE.md))

---

## 1. Mục Tiêu Sprint 15 & Đồng Bộ Kiến Trúc Modular Monolith SME

Xây dựng **Module Quản Lý Mua Hàng & Cung Ứng (`purchasing`, module thứ 12 in-process)** theo chu trình **Procure-to-Pay (`P2P`)** phục vụ đồng thời 3 hình thái doanh nghiệp:
1. **Sản xuất (`Manufacturing`)**: mua nguyên vật liệu, bao bì, vật tư bảo trì (`MRO`), `AVL`, `Blanket Order`, `MOQ` & `Lead-time`, QC đầu vào và `Landed Cost`.
2. **Thương mại & Phân phối (`Trading & Distribution`)**: bổ sung tồn dưới `Min`, mua thẳng theo đơn bán (`Back-to-Back`), bảng giá bậc số lượng, trả hàng lỗi NCC.
3. **Dịch vụ & Mua sắm nội bộ (`Services & Indirect Spend`)**: nghiệm thu bằng `Service Entry Sheet (SES)` và kiểm soát ngân sách phòng ban.

**Lưu ý kiến trúc hiện hành (`ADR-S22-001` 1.0, áp dụng từ `2026-12-17`):**
- Backend: một Fast-JAR Quarkus duy nhất chứa Core + module `purchasing` (`plugins/purchasing` legacy path, package `com.vn9melody.openerp.plugins.purchasing.*`, `ModuleKey.PURCHASING`, `@PersistenceUnit("pu-purchasing")`).
- Database: một schema PostgreSQL `public`, **41 bảng `pur_*`**, `tenant_id UUID NOT NULL` + RLS `ENABLE/FORCE` fail-closed dưới `openerp_app`, Flyway `V12.16.0` & `V12.17.0`.
- Tích hợp liên module: **chỉ in-process** qua interface CDI trong `api/` (DTO `record`) và outbox `module_outbox_events` (idempotent theo `event_id`). Cấm REST/gRPC/Kafka nội bộ.
- Frontend: một web dist same-origin `/modules/purchasing/main.js`, API trực tiếp `/api/v1/purchasing/**`, tuân thủ `ui_ux_standards.md` §1–§13.

*(Delta kiến trúc từ plugin-container/gRPC/Kafka trong `CONF-S15-001` 1.0 lịch sử sang Modular Monolith SME được ghi rõ tại [SOL-S15-001](./05_solutions/01_SOL-S15-001_purchasing_architecture_solution.md) §1 để Chủ dự án xác nhận cùng Review 2 điểm; phạm vi nghiệp vụ và 23 AC không đổi.)*

---

## 2. Bản Đồ Tài Liệu & Trình Tự Đọc (Bước 00–09)

| Thứ tự | Bước | Mã tài liệu | Tệp | Nội dung chính | Phiên bản | Trạng thái |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `00.01` | `00` | `READ-S15-001` | [00_READING_GUIDE.md](./00_READING_GUIDE.md) | Định hướng đọc, Cổng Review 2 Điểm, danh mục ID & cổng kiểm soát | `2.0` | Closed |
| `01.01` | `01` | `RAW-S15-001` | [01_RAW-S15-001_purchasing_supply_requirements.md](./01_raw_notes/01_RAW-S15-001_purchasing_supply_requirements.md) | Yêu cầu gốc 3 mô hình DN + yêu cầu bổ sung Gói Khởi tạo DN nhỏ (2026-12-28) | `0.5` | Updated (Delta Pending) |
| `02.01` | `02` | `ANL-S15-001` | [01_ANL-S15-001_purchasing_supply_workflows.md](./02_analysis/01_ANL-S15-001_purchasing_supply_workflows.md) | **Điểm Review 1 (BA):** 15 luồng `FL01`–`FL15`, 71 bước 8 cột, công thức §1.5, **4 Phụ lục A–D** (7 biểu mẫu, 6 mẫu in, 7 danh mục, 9 quy trình SME, bộ dữ liệu mẫu Minh An), `BR-P01..P24`, `EC-01..14`, `31 US` | `1.1` | In Review — Pending Owner Review |
| `03.01` | `03` | `BENCH-S15-001` | [01_BENCH-S15-001_purchasing_supply_benchmarks.md](./03_benchmarks/01_BENCH-S15-001_purchasing_supply_benchmarks.md) | Đối sánh 10 hệ thống Mua hàng/SCM/ERP + 12 bài học | `0.1` | Approved (Baseline) |
| `04.01` | `04` | `CONF-S15-001` | [01_CONF-S15-001_sprint_15_scope_and_ac.md](./04_confirmation/01_CONF-S15-001_sprint_15_scope_and_ac.md) | `Q1`–`Q13` & `AC-01..23` (v1.0 APPROVED) + **Delta v1.1** (`Q14`–`Q17`, `AC-24..27`, `ADR-S22-001`) | `1.1` | v1.0 APPROVED; Delta 1.1 Pending |
| `05.01` | `05` | `SOL-S15-001` | [01_SOL-S15-001_purchasing_architecture_solution.md](./05_solutions/01_SOL-S15-001_purchasing_architecture_solution.md) | Giải pháp Module #12 in-process, delta `ADR-S22-001`, 6 seeders Lớp A/B (`DEC-S15-09/10`), hợp đồng CDI | `0.2` | Draft (Self-reviewed) |
| `06.01` | `06` | `DES-ARCH-S15-001` | [01_DES-ARCH-S15-001_purchasing_module_architecture.md](./06_designs/architecture/01_DES-ARCH-S15-001_purchasing_module_architecture.md) | Đăng ký `ModuleRegistry`, cấu trúc gói, 6 seeders, outbox (`kyc.expiring_soon`), cache, sequence diagrams | `0.2` | Draft (Self-reviewed) |
| `06.02` | `06` | `DES-DB-S15-001` | [01_DES-DB-S15-001_purchasing_database_design.md](./06_designs/db/01_DES-DB-S15-001_purchasing_database_design.md) | ERD & **41 bảng `pur_*`**, cột `is_demo_data`, RLS fail-closed, trigger bất biến, Flyway `V12.16.0`/`V12.17.0` | `0.2` | Draft (Self-reviewed) |
| `06.03` | `06` | `DES-API-S15-001` | [01_DES-API-S15-001_purchasing_api_design.md](./06_designs/api/01_DES-API-S15-001_purchasing_api_design.md) | Contract `/api/v1/purchasing/**` (gồm `kyc-documents`, `requote`, `delivery-schedules`, `rerun-match`, `reverse`, `refund-receipt`, `readiness`, `bootstrap-defaults`, `demo-data`) | `0.2` | Draft (Self-reviewed) |
| `06.04` | `06` | `DES-UI-S15-001` | [01_DES-UI-S15-001_purchasing_ui_ux.md](./06_designs/ui/01_DES-UI-S15-001_purchasing_ui_ux.md) | **Điểm Review 2 (SA):** 17 màn hình `SCR-S15-00..16`, ánh xạ 1-1 đủ **71/71 `FLxx-Syy`** sang nút bấm `ACT-S15-*` & `#purchasing-*` | `0.2` | Draft — Pending Owner Review |
| `06.05` | `06` | `TRACE-S15-001` | [01_TRACE-S15-001_requirements_traceability.md](./06_designs/01_TRACE-S15-001_requirements_traceability.md) | Ma trận truy vết `US/BR -> FLxx-Syy -> AC-01..27 -> SOL/DES -> SCR/ACT/#id` | `0.2` | Draft (Self-reviewed) |
| `07` | `07` | `FEAT/TASK-*` | [`FEAT-89`](./07_items/FEAT-89_purchasing_module_12_inprocess.md) + [`TASK-830..836`](./07_items/) (GitHub `#222..#229`) + carry-over Sprint 14 `TASK-824..829` (PR #221 merged) | Core, schema 41 bảng, CDI contracts, backend P2P, shared UI **13 ngôn ngữ bản ngữ (`439` key/locale)**, 13 drawer căn chỉnh `0px`, deep extensions, PG/Redis tests & Docker SME | `2.0` | **Done (Closed — PR #230 Pending merge)** |
| `08` | `08` | `TR-S15-001` | [01_TR-S15-001_purchasing_acceptance.md](./08_testing/01_TR-S15-001_purchasing_acceptance.md) | Một TR canonical duy nhất + Backend PG16/Redis7 + API **35/35** + Dual-Mode Browser R3 **39/39** (15 ảnh R3 nhúng) | `2.0` | **PASS** |
| `09` | `09` | `REV-S15-001` | [01_REV-S15-001_sprint_review.md](./09_review/01_REV-S15-001_sprint_review.md) | Nghiệm thu Sprint DoD Gate (`CLOSED`, PR #230 Open — Pending Owner merge) | `2.0` | **CLOSED** |
| `09.02` | `09` | `REV-S15-002` | [02_REV-S15-002_independent_review.md](./09_review/02_REV-S15-002_independent_review.md) | Review độc lập read-only (0 Critical, 0 High; `M-02`/`M-03`/`M-04(a)`/`L-02`/`L-03` đã sửa & verify) | `1.0` | **Completed** |

---

## 3. Cổng Kiểm Soát Riêng Biệt (Separate Gates)

| Gate | Trạng thái | Người quyết định | Nguồn / Phiên bản / Ngày |
| :--- | :--- | :--- | :--- |
| Scope approval | **Approved 1.0** | Chủ dự án | `CONF-S15-001` 1.0 (2026-11-15); delta transport `ADR-S22-001` chờ xác nhận kèm Review 2 điểm |
| Điểm Review 1 — BA Operational Flows (`ANL-S15-001`) | **Pending Owner Review** | Chủ dự án | `ANL-S15-001` 1.0 (2026-12-28, Self-reviewed) |
| Điểm Review 2 — SA Screen & Button Design (`DES-UI-S15-001`) | **Pending Owner Review** | Chủ dự án | `DES-UI-S15-001` 0.1 (2026-12-28, Self-reviewed) |
| Design ready (`SOL` + `DES-*`) | **Draft — Self-reviewed** | Architect / Independent Reviewer | Pending Owner & Independent Review |
| QA sign-off (`TR-S15-001`) | **PASS** | `sdlc-qa` | `TR-S15-001` 2.0 (2027-01-01): Backend 15/15, API **35/35**, Browser R3 **39/39** (0 console/page errors, `maxTopDelta=0px`, 13/13 locales, `leakedEn=0`) |
| Independent review (`REV-S15-002`) | **Completed (0 Crit/High)** | `research` subagent | `REV-S15-002` 1.0 (2027-01-01): sửa `M-02`/`M-03`/`M-04(a)`/`L-02`/`L-03`; Medium/Low còn lại chuyển backlog |
| PM đánh giá DoD | **PASS — `CLOSED`** | `sdlc-pm` | `REV-S15-001` 2.0 (2027-01-01, 0 Critical/High open) |
| Owner acceptance / Closure | **Recorded** | Chủ dự án | Chỉ thị `2027-01-01`: *"vẫn thiếu i18n cho các ngôn ngữ khác. nhiều modal các field bị lệch. hoàn thành các mục mở rộng sâu đi rồi đóng sprint"* |
| PR Merge | **Open — Pending Owner merge** | Chủ dự án | PR #230 (`feat/sprint-15-purchasing` -> `develop`), không tự merge |

---

## 4. Liên Kết Phụ Thuộc Hệ Thống & Các Sprint Khác

| Module / Sprint | Vai trò với `purchasing` | Ràng buộc tích hợp |
| :--- | :--- | :--- |
| **Core Platform & IAM** | Xác thực `tenant_id`, RBAC, Data Scope, `ModuleRegistry`, Entity Registry | RLS fail-closed `openerp_app`; module tắt `403 MODULE_DISABLED_FOR_TENANT` |
| **`org-structure`, `catalog`, `employee`** | Chi nhánh/phòng ban, UoM/tiền tệ/thuế/nhóm NCC, nhân viên | Interface CDI `api/`, phân trang trọn vẹn (cấm cắt cứng `size = 100`) |
| **`form` (Sprint 08)** | Biểu mẫu động 3 tầng + `GRID` + `IMAGE_UPLOAD` + `SIGNATURE` | `FormDefinitionQueryApi`; bảo vệ trường lõi, lưu `form_version` |
| **`workflow` (Sprint 08)** | Phê duyệt đa cấp `DOA/SoD` | 9 definition key `PUR_*` (bổ sung khi triển khai) |
| **`document-template` (Sprint 16)** | In/xuất PDF/DOCX/XLSX, `Watermark`, `QR Verify`, gửi email hàng loạt | `DocumentOutputApi`, `DocumentEmailApi`, outbox `doctpl.email.sent` |
| **`inventory` (Sprint 13)** | Nguồn SKU, tồn dưới `Min`, chờ nhập `Incoming`, `PURCHASE_IN` (+ QC), `SUPPLIER_RETURN`, `Landed Cost` | Tái sử dụng `InventoryAvailabilityApi`/`VoucherApi` + bổ sung hợp đồng `PROPOSED` tại [SOL-S15-001](./05_solutions/01_SOL-S15-001_purchasing_architecture_solution.md) §2 |
| **`crm` (Sprint 14)** | Nhu cầu mua thẳng theo đơn bán (`BACK_TO_BACK`) | Hợp đồng `PROPOSED` `CrmBackToBackDemandApi` |
| **`in-app-notification`** | Cảnh báo duyệt, `PO` quá hạn, `Blanket >= 85%`, nợ NCC tới hạn | Outbox `module_outbox_events` |

---

## 5. Danh Mục ID (`ID Registry`)

| ID | File / Reservation | Owner | Trạng thái |
| :--- | :--- | :--- | :--- |
| `READ-S15-001` | `00_READING_GUIDE.md` | `sdlc-pm` | Used |
| `RAW-S15-001` | `01_raw_notes/01_RAW-S15-001_purchasing_supply_requirements.md` | `sdlc-ba` | Used |
| `ANL-S15-001` | `02_analysis/01_ANL-S15-001_purchasing_supply_workflows.md` | `sdlc-ba` | Used (v1.0) |
| `BENCH-S15-001` | `03_benchmarks/01_BENCH-S15-001_purchasing_supply_benchmarks.md` | `sdlc-ba` | Used |
| `CONF-S15-001` | `04_confirmation/01_CONF-S15-001_sprint_15_scope_and_ac.md` | `sdlc-ba` / Owner | Used (v1.0 APPROVED) |
| `SOL-S15-001` | `05_solutions/01_SOL-S15-001_purchasing_architecture_solution.md` | `sdlc-architect` | Used (v0.1) |
| `DES-ARCH-S15-001` | `06_designs/architecture/01_DES-ARCH-S15-001_purchasing_module_architecture.md` | `sdlc-architect` | Used (v0.1) |
| `DES-DB-S15-001` | `06_designs/db/01_DES-DB-S15-001_purchasing_database_design.md` | `sdlc-architect` | Used (v0.1) |
| `DES-API-S15-001` | `06_designs/api/01_DES-API-S15-001_purchasing_api_design.md` | `sdlc-architect` | Used (v0.1) |
| `DES-UI-S15-001` | `06_designs/ui/01_DES-UI-S15-001_purchasing_ui_ux.md` | `sdlc-architect` | Used (v0.1) |
| `TRACE-S15-001` | `06_designs/01_TRACE-S15-001_requirements_traceability.md` | `sdlc-pm` | Used (v0.1) |
| `TR-S15-001` | `08_testing/01_TR-S15-001_purchasing_acceptance.md` (một TR canonical) | `sdlc-qa` | Used (`v2.0` PASS) |
| `REV-S15-001` | `09_review/01_REV-S15-001_sprint_review.md` | `sdlc-pm` | Used (`v2.0` CLOSED) |
| `REV-S15-002` | `09_review/02_REV-S15-002_independent_review.md` | Independent Reviewer (`research`) | Used (`v1.0` Completed — 0 Crit/High) |
| `FEAT-89` | `07_items/FEAT-89_purchasing_module_12_inprocess.md` | `sdlc-pm` | Used (`#222`) |
| `TASK-830` | `07_items/TASK-830_purchasing_core_registry_and_flyway_schema.md` | `sdlc-developer` | Done (`#223`) |
| `TASK-831` | `07_items/TASK-831_purchasing_cross_module_inprocess_contracts.md` | `sdlc-architect` + `sdlc-developer` | Done (`#224`) |
| `TASK-832` | `07_items/TASK-832_purchasing_backend_foundation_entities_seeders.md` | `sdlc-developer` | Done (`#225`) |
| `TASK-833` | `07_items/TASK-833_purchasing_backend_sourcing_and_orders.md` | `sdlc-developer` | Done (`#226`) |
| `TASK-834` | `07_items/TASK-834_purchasing_backend_execution_ap_returns_settings.md` | `sdlc-developer` | Done (`#227`) |
| `TASK-835` | `07_items/TASK-835_purchasing_frontend_web_mobile_ui.md` | `sdlc-developer` | Done (`#228`) |
| `TASK-836` | `07_items/TASK-836_purchasing_tests_qa_guides_and_pr.md` | `sdlc-qa` + `sdlc-pm` | Done (`#229`) |
| `TASK-824` | `07_items/TASK-824_fix_bug_815_inventory_bin_aware_availability_reservation.md` | `sdlc-architect` + `sdlc-developer` | Done — QA verified vòng 11 (carry-over `BUG-815`, #214) |
| `TASK-825` | `07_items/TASK-825_fix_bug_832_receivables_aging_processed_events_race.md` | `sdlc-architect` + `sdlc-developer` | Done — QA verified vòng 11 (carry-over `BUG-832`, #215) |
| `TASK-826` | `07_items/TASK-826_fix_bug_835_page_header_mobile_h1_truncate.md` | `sdlc-developer` | Done — QA verified vòng 11 (carry-over `BUG-835`, #216) |
| `TASK-827` | `07_items/TASK-827_reconcile_bug_836_ac21_des_api_trace_wording.md` | `sdlc-ba` + `sdlc-architect` | Done — QA verified vòng 11 (carry-over `BUG-836`, #217) |
| `TASK-828` | `07_items/TASK-828_fix_bug_837_tailwind_content_scope_host_image.md` | `sdlc-architect` + `sdlc-developer` | Done — QA verified vòng 11 (carry-over `BUG-837`, #218) |
| `TASK-829` | `07_items/TASK-829_fix_bug_842_page_header_mobile_action_buttons.md` | `sdlc-developer` | Done — QA verified vòng 11 (carry-over `BUG-842`, #220) |


---

## 6. Backlog Rollover từ Sprint 14 (ghi nhận 2026-12-28)

> **Phạm vi ghi nhận:** Đây là **carry-over fix** theo PM Gate DoD Sprint 14 (`REV-S14-003` / `TR-S14-001`) và chỉ thị người dùng 2026-12-28 *"fix hết các ticket còn tồn đọng rồi tạo PR đi"* — **không phải scope/AC mới** của Sprint 15 và không tạo approval mới. Theo `core_sdlc.md` §4 ("Bug mới từ sprint đã đóng theo dõi trong sprint hiện hành, dẫn sprint nguồn"), công việc fix được theo dõi tại Sprint 15 bằng `TASK-824..829` (file riêng trong `07_items/`) và giữ nguyên ID gốc `BUG-815`/`BUG-832`/`BUG-835`/`BUG-836`/`BUG-837`/`BUG-842` trong Sprint 14 `07_items/` (không tái sử dụng ID). Các task này **không mở khóa** implementation purchasing của Sprint 15 (vẫn chờ duyệt Điểm 1 & Điểm 2); QA retest carry-over cập nhật `TR-S14-001` (TR nguồn, bản **1.12**) với evidence mới nhúng đủ, không tạo report thứ hai.

| Nguồn | ID | Severity | Mô tả | Owner | Đích / Workaround | Trạng thái |
| :--- | :--- | :---: | :--- | :--- | :--- | :--- |
| Sprint 14 (`docs/sprints/sprint_14_plugin_crm/07_items/`) | [`BUG-815`](../sprint_14_plugin_crm/07_items/BUG-815_inventory_bin_mode_availability_reservation_mismatch.md) | Medium | Kho `bin_mode=SIMPLE`: `InventoryAvailabilityApi` báo còn hàng nhưng `InventoryReservationApi` chỉ khóa dòng `bin_id IS NULL` → CRM confirm 422 `CRM_ORDER_INSUFFICIENT_STOCK`; cần thống nhất bin-aware availability/reservation (hoặc validate chặn ở availability). | `sdlc-architect` + `sdlc-developer` | Fix thật (Sprint 15 carry-over); workaround `bin_mode=NONE` lịch sử; GitHub [#212](https://github.com/min3rd/open-erp/issues/212) / [`TASK-824`](../sprint_15_plugin_purchasing/07_items/TASK-824_fix_bug_815_inventory_bin_aware_availability_reservation.md) #214 | **Verified — QA retest vòng 11 (`TR-S14-001` 1.12)** |
| Sprint 14 (`docs/sprints/sprint_14_plugin_crm/07_items/`) | [`BUG-832`](../sprint_14_plugin_crm/07_items/BUG-832_crm_receivables_aging_race_processed_events_500.md) | Medium | Race `CrmSlaService.evaluateReceivables` ghi trùng `uq_crm_processed_events` khi UI Receivables gọi song song `aging/summary` + `aging/customers` lần đầu có khoản quá hạn → HTTP 500 `aging/customers` + 1 `console.error`; cần idempotency/khóa theo tenant-event + test đồng thời PostgreSQL/Redis thật. | `sdlc-architect` + `sdlc-developer` | Fix thật (Sprint 15 carry-over); workaround reload lịch sử; GitHub [#213](https://github.com/min3rd/open-erp/issues/213) / [`TASK-825`](../sprint_15_plugin_purchasing/07_items/TASK-825_fix_bug_832_receivables_aging_processed_events_race.md) #215 | **Verified — QA retest vòng 11 (`TR-S14-001` 1.12)** |
| Sprint 14 (`docs/sprints/sprint_14_plugin_crm/07_items/`) | [`BUG-835`](../sprint_14_plugin_crm/07_items/BUG-835_page_header_mobile_h1_truncated.md) | Low | `<h1>` mobile `390×844` trong `PageHeader` bị `truncate` (`KHÁCH H...`) — `REV-S14-005` `IR-04`; ảnh r5-34; chưa có item/owner trước đây. | `sdlc-developer` | Fix thật (Sprint 15 carry-over); GitHub [#200](https://github.com/min3rd/open-erp/issues/200) / [`TASK-826`](../sprint_15_plugin_purchasing/07_items/TASK-826_fix_bug_835_page_header_mobile_h1_truncate.md) #216 | **Verified — QA retest vòng 11 (`TR-S14-001` 1.12)** |
| Sprint 14 (`docs/sprints/sprint_14_plugin_crm/07_items/`) | [`BUG-836`](../sprint_14_plugin_crm/07_items/BUG-836_ac21_account_merge_wording_reconciliation.md) | Low | AC-21 / `DES-API-S14-001` wording account merge: code `CrmAccountService` chỉ vào SoD/workflow khi có công nợ mở; AC-21 chưa có điều kiện này — `REV-S14-005` `IR-05`; đồng bộ văn bản AC/DES-API/TRACE. | `sdlc-ba` + `sdlc-architect` | Docs reconcile (Sprint 15 carry-over); GitHub [#201](https://github.com/min3rd/open-erp/issues/201) / [`TASK-827`](../sprint_15_plugin_purchasing/07_items/TASK-827_reconcile_bug_836_ac21_des_api_trace_wording.md) #217 | **Verified — QA retest vòng 11 (`TR-S14-001` 1.12)** |
| Sprint 14 (`docs/sprints/sprint_14_plugin_crm/07_items/`) | [`BUG-837`](../sprint_14_plugin_crm/07_items/BUG-837_host_dist_tailwind_deviation.md) | Low (deviation) | Host dist `index.html`/`styles.css` khác image/served (Tailwind `hostOnlySelectors=80`, `imageOnlySelectors=0`; served==image 100%) — `REV-S14-005` `IR-06`; cố định phạm vi quét Tailwind hoặc chốt deviation văn bản. | `sdlc-architect` + `sdlc-developer` | Fix thật content scope Tailwind (Sprint 15 carry-over); GitHub [#202](https://github.com/min3rd/open-erp/issues/202) / [`TASK-828`](../sprint_15_plugin_purchasing/07_items/TASK-828_fix_bug_837_tailwind_content_scope_host_image.md) #218 | **Verified — QA retest vòng 11 (`TR-S14-001` 1.12)** |
| Sprint 14 (`docs/sprints/sprint_14_plugin_crm/07_items/`) | [`BUG-842`](../sprint_14_plugin_crm/07_items/BUG-842_mobile_receivables_page_header_h1_collapsed_regression.md) | High (regression) | Hồi quy từ fix `BUG-835`: CRM Receivables mobile `390×844` h1 co width 0/cao 260px 13 dòng, header 273px, footer 875–985 > viewport; QA r10 phát hiện. | `sdlc-developer` | Fix shared PageHeader (Sprint 15 carry-over); GitHub [#219](https://github.com/min3rd/open-erp/issues/219) / [`TASK-829`](../sprint_15_plugin_purchasing/07_items/TASK-829_fix_bug_842_page_header_mobile_action_buttons.md) #220 | **Verified — QA retest vòng 11 (`TR-S14-001` 1.12)** |

- **Nguồn bằng chứng:** `docs/sprints/sprint_14_plugin_crm/08_testing/01_TR-S14-001_crm_module_acceptance.md` (bản hiện hành); `REV-S14-003`; `REV-S14-005` 1.0 (`IR-04`–`IR-06`); `BUG-815`/`BUG-832`/`BUG-835`/`BUG-836`/`BUG-837` giữ nguyên trong Sprint 14 `07_items/` và liên kết chéo tại đây; khi Sprint 15 mở item/design cần lập file item riêng/đối chiếu ID reservation toàn repo (không tái sử dụng ID).
- **Không thay đổi:** `CONF-S15-001` 1.0 (`AC-01..AC-23`), phạm vi Sprint 15 và các bước `05`–`09` giữ nguyên.
- **GitHub Issues (đồng bộ 2026-12-28):** đã tạo/track #200 (`BUG-835`), #201 (`BUG-836`), #202 (`BUG-837`), #212 (`BUG-815`), #213 (`BUG-832`), #219 (`BUG-842`), #214–#218/#220 (`TASK-824..829`). QA retest vòng 11 PASS xác nhận 6 BUG Verified + 6 TASK Done; PM đã xác minh 2026-12-28 và đóng 12 issue (#200–#202, #212–#213, #219 BUG; #214–#218, #220 TASK); PR #221 open (chưa merge).
- **QA retest:** cập nhật `TR-S14-001` **1.12** (TR canonical nguồn) — QA retest vòng 10 **FAIL** (chỉ `BUG-835` do hồi quy High `BUG-842` trên CRM Receivables mobile) → PM cấp `BUG-842`/`TASK-829`, Developer sửa shared PageHeader (`min-w-24` + `max-w-full`) → QA retest vòng 11 **PASS** (baseline `0f9a9ed0`; 6/6 ticket Verified/Done; browser 95/95, API 47/47, static 37/37, cache 9/9, backend r10 162 test kế thừa; evidence `evidence/qa-2026-12-28-r10/` 16 ảnh + `evidence/qa-2026-12-28-r11/` 26 ảnh mới, md5 unique/cross-dir overlap 0); không tạo report thứ hai. **Sprint 15 purchasing hiện chưa có TP/TR riêng** — `TR-S15-001` vẫn Reserved.
