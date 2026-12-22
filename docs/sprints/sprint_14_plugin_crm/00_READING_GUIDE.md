# Sprint 14 Reading Guide — Module CRM (Module thứ 11 in-process, `plugins/crm` legacy path)

| Thuộc tính | Giá trị |
| :--- | :--- |
| ID | `READ-S14-001` |
| Sprint | Sprint 14 — `sprint_14_plugin_crm` |
| Trạng thái | **CONF delta APPROVED 2026-12-22 (Owner interactive)**; **PM Gate DES PASS có điều kiện (`REV-S14-002`)**; **07_items đã mở** (`FEAT-88` + `TASK-804..813`); **TP-S14-001 đã tạo**; code/DB/UI **chưa triển khai**; QA/TR **chưa chạy/tạo**; independent reviewer **Pending** |
| Phiên bản | `2.1` |
| Ngày cập nhật | `2026-12-22` |
| Owner / reviewer | `sdlc-pm` (điều phối, tổng hợp) / Owner Decision A + Owner confirmation delta 2026-12-22 (interactive, `CONF-S14-001` 3.0); independent design reviewer **Pending**; PM không tự ký thay reviewer/khách hàng |
| Tài liệu nền tảng | [AGENTS.md](../../../AGENTS.md) · [core_sdlc.md](../../../.agents/rules/core_sdlc.md) · [ui_ux_standards.md](../../../.agents/rules/ui_ux_standards.md) · [api_standards.md](../../../.agents/rules/api_standards.md) · [agent_qa.md](../../../.agents/rules/agent_qa.md) · [documentation_standards.md](../../../.agents/rules/documentation_standards.md) |
| Quyết định nguồn | Owner decision A 2026-12-22 (CRM là module thứ 11 in-process) + Owner interactive confirmation 2026-12-22 (`CONF-S14-001` 3.0: chọn TẤT CẢ gap Q1/Q5/RMA/CSAT; Referral "Chỉ lưu người giới thiệu"; chọn CẢ HAI 3 vai trò CFO/Kế toán trưởng, Quản lý Chi nhánh, Kiểm toán + Tenant config US-24; xác nhận toàn bộ delta AC/NFR) |

---

## 1. Mục Tiêu & Phạm Vi Sprint 14

Xây dựng **Module Quản Lý Khách Hàng & Nghiệp Vụ Với Khách Hàng (`crm`)** trong mô hình **Modular Monolith SME**:

- **Vị trí kiến trúc:** module thứ **11** in-process trong một backend Quarkus fast-jar duy nhất, cùng Core + 10 module hiện hữu (`catalog`, `org-structure`, `employee`, `form`, `workflow`, `attendance`, `document-template`, `in-app-notification`, `office-webapp`, `inventory`). Legacy path `plugins/crm`, package `com.vn9melody.openerp.plugins.crm.*`; **không** runtime/container/plugin lifecycle riêng.
- **Dữ liệu:** schema thống nhất `public` dưới `tenant_id` + RLS fail-closed dưới `openerp_app`, Entity Registry `@RegisterEntity(moduleKey="crm")`, persistence unit `pu-crm`, Flyway additive `V12.14.0`/`V12.15.0`; **41 bảng `crm_*`** (không bảng hoa hồng), 149 entity/151 bảng RLS; 63 permission `crm:*` → 157 module/159 tổng permission.
- **Tích hợp:** chỉ in-process qua interface CDI `api/` (DTO record) hoặc outbox `module_outbox_events` (idempotent `event_id`); **không** REST nội bộ/RPC/broker nội bộ/`/api/v1/internal/*`, không import internal module khác. Inventory hiện chưa có API công bố available/reserve/release — contract `PROPOSED` tại `ADR-S14-002` thuộc `TASK-806`; document-template/notification/workflow/form thuộc `TASK-807`.
- **UI:** một web dist same-origin, bundle `/modules/crm/main.js`, route `/apps/crm`; route-driven/anti-modal, shared `@shared/*`, 100% i18n, Zero-Emoji, stable ID, Context Continuity, static cache/build-token và served==local.
- **Phạm vi nghiệp vụ:** 10 luồng; Lead/Customer 360/Referral chỉ lưu thông tin, Pipeline/Forecast, Price/Quotation versioning, Sales Order/Credit/Inventory/Pre-order Q5, Contract/AR/Aging, RMA 3 phương thức, Ticket/SLA/CSAT, Activities/Tasks, DOA/SoD & 4-layer audit, Tenant config US-24 + 3 vai trò mới, Dynamic Form Builder, document-template output/email.
- **Đợt 2026-12-22 là docs-only:** đã hoàn tất phân tích 00–04, thiết kế 05–06, Owner confirmation delta, PM Gate DES, mở `07_items/` + `TP-S14-001`; **chưa** viết code `plugins/crm`, **chưa** sửa `ModuleKey`/`ModuleRegistry`/tests/AGENTS/rules/migration/UI, **chưa** dispatch Dev/QA, **chưa** có TR/evidence.

---

## 2. Bản Đồ Tài Liệu & Trình Tự Đọc (Bước 00–09)

| Bước | Mã tài liệu | Tệp | Nội dung chính | Phiên bản | Trạng thái |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `00` | `READ-S14-001` | [00_READING_GUIDE.md](./00_READING_GUIDE.md) | Định hướng đọc, bản đồ tài liệu, quyết định nguồn, gate checklist, ID reservation/backlog | `2.1` | Active |
| `01` | `RAW-S14-001` | [01_RAW-S14-001_crm_customer_requirements.md](./01_raw_notes/01_RAW-S14-001_crm_customer_requirements.md) | Yêu cầu gốc CRM: 8 trụ cột + 2 nhóm nền tảng, 9 vai trò, module #11 in-process, Referral chỉ lưu người giới thiệu; giữ lịch sử 0.4/1.0 | `1.1` | Owner-confirmed 2026-12-22 |
| `02` | `ANL-S14-001` | [01_ANL-S14-001_crm_customer_workflows.md](./02_analysis/01_ANL-S14-001_crm_customer_workflows.md) | Customer 360, sổ công nợ, 10 luồng, `BR-C01..C24`, 13 EC, 32 US, Referral/UI §6, ma trận Desktop/Mobile; giữ lịch sử 0.4/1.0 | `1.1` | Owner-confirmed 2026-12-22 |
| `03` | `BENCH-S14-001` | [01_BENCH-S14-001_crm_customer_benchmarks.md](./03_benchmarks/01_BENCH-S14-001_crm_customer_benchmarks.md) | Đối sánh 10 hệ thống CRM/ERP, nguồn/ngày truy cập, 13 bài học in-process (có L13 Referral); giữ lịch sử 0.1/1.0 | `1.1` | Owner-confirmed 2026-12-22 |
| `04` | `CONF-S14-001` | [01_CONF-S14-001_sprint_14_scope_and_ac.md](./04_confirmation/01_CONF-S14-001_sprint_14_scope_and_ac.md) | Q1–Q14 chốt cụ thể, scope in/out, **34 AC (`AC-01..AC-34`)**, ma trận Dual-Mode, phụ lục trace 34/32/24/13; lịch sử `1.0 APPROVED 2026-11-15`, `2.0 rework` | `3.0` | **APPROVED delta — Owner interactive 2026-12-22**; independent reviewer Pending |
| `05` | `SOL-S14-001` | [01_SOL-S14-001_crm_module_solution.md](./05_solutions/01_SOL-S14-001_crm_module_solution.md) | Giải pháp tổng thể module CRM in-process, phạm vi/không phạm vi, trade-off, §5.6 Referral, rủi ro, giai đoạn | `1.1` | Design Ready — PM Gate DES PASS có điều kiện (`REV-S14-002`) |
| `05` | `ADR-S14-001` | [02_ADR-S14-001_crm_module_11_modular_monolith.md](./05_solutions/02_ADR-S14-001_crm_module_11_modular_monolith.md) | ADR mở rộng 10 → 11 module in-process; `ModuleKey.CRM`, 63 permission, role seed 3 vai trò mới + mapping 9 vai trò, danh sách thay đổi implementation/test/migration | `1.1` | Design Ready — PM Gate DES PASS có điều kiện |
| `05` | `ADR-S14-002` | [03_ADR-S14-002_crm_inprocess_integration_contracts.md](./05_solutions/03_ADR-S14-002_crm_inprocess_integration_contracts.md) | ADR contract in-process với `inventory`, `workflow`, `form`, `document-template`, `in-app-notification`, `employee`/`org-structure`/`catalog`; Referral validate/no PII; API/event `PROPOSED` | `1.1` | Design Ready — PM Gate DES PASS có điều kiện |
| `06` | `TRACE-S14-001` | [01_TRACE-S14-001_crm_traceability.md](./06_designs/01_TRACE-S14-001_crm_traceability.md) | Ma trận **34 AC ↔ 32 US ↔ 24 BR ↔ 10 luồng ↔ 13 EC ↔ DES ↔ test**; 0 mồ côi; test plan/Not Run | `1.1` | Design Ready — PM Gate DES PASS có điều kiện |
| `06` | `DES-ARCH-S14-001` | [01_DES-ARCH-S14-001_crm_module_architecture.md](./06_designs/architecture/01_DES-ARCH-S14-001_crm_module_architecture.md) | Kiến trúc module, dependency graph, ports/outbox, transaction/tenant GUC/RLS, module toggle/off, `CrmReferrerService`, ma trận data scope 9 vai trò, UI bundle/route, bảo mật/hiệu năng | `1.1` | Design Ready — PM Gate DES PASS có điều kiện |
| `06` | `DES-DB-S14-001` | [01_DES-DB-S14-001_crm_database_design.md](./06_designs/db/01_DES-DB-S14-001_crm_database_design.md) | Schema `public`, Flyway additive, 41 bảng `crm_*`, **Referral 6 cột/constraint/FK**, RLS ENABLE/FORCE + grant `openerp_app`, append-only, `pu-crm`, Entity Registry, backup/rollback, notch-table hoa hồng | `1.1` | Design Ready — PM Gate DES PASS có điều kiện |
| `06` | `DES-API-S14-001` | [01_DES-API-S14-001_crm_api_design.md](./06_designs/api/01_DES-API-S14-001_crm_api_design.md) | 4 khuôn mẫu response, `code` UPPER_SNAKE_CASE, DTO record, `ResponseKey`, `@JsonProperty`, enum `ReferrerType`, error Referral, **§1.5 ma trận 9 vai trò/permission/data scope**, endpoint A–P, contract in-process, test matrix PG/Redis thật | `1.1` | Design Ready — PM Gate DES PASS có điều kiện |
| `06` | `DES-UI-S14-001` | [01_DES-UI-S14-001_crm_ui_design.md](./06_designs/ui/01_DES-UI-S14-001_crm_ui_design.md) | Route/alias map, URL state, Customer 360 nested, shared component, header/copy/alignment, table 100/context menu/scroll, **Referral form/IDs/i18n**, mobile, stable ID, Context Continuity, static cache, viewport matrix | `1.1` | Design Ready — PM Gate DES PASS có điều kiện |
| `07` | `FEAT-88` + `TASK-804..813` | [FEAT-88_crm_module_11_inprocess.md](./07_items/FEAT-88_crm_module_11_inprocess.md) · [TASK-804](./07_items/TASK-804_module_11_platform_registry_permissions_build.md) … [TASK-813](./07_items/TASK-813_crm_qa_dual_mode_tr_canonical.md) | Feature tổng + 10 task riêng: platform/roles, DB, inventory contracts, doctpl/notification/workflow/form, backend foundation, backend commercial/AR/RMA/Ticket, UI core, UI remaining/mobile, build/docs/handoff, QA | `1.0` | **Đã mở — To Do/Blocked; PM chưa dispatch Dev/QA** |
| `08` | `TP-S14-001` / `TR-S14-001` | [01_TP-S14-001_crm_module_test_plan.md](./08_testing/01_TP-S14-001_crm_module_test_plan.md) | QA plan: backend PG/Redis thật, Dual-Mode viewport, static cache/served==local, evidence/bug/regression; **một TR canonical duy nhất** `TR-S14-001` (reserved, **chưa tạo**) | `1.0` | TP Ready for execution after Dev handoff — **chưa chạy/chưa tạo TR** |
| `09` | `REV-S14-001` | [01_REV-S14-001_sprint_14_analysis_design_review.md](./09_review/01_REV-S14-001_sprint_14_analysis_design_review.md) | Biên bản review phân tích/thiết kế ban đầu (F-01..F-15) + **Phụ lục 1.1** Owner confirmation/Gate DES; giữ lịch sử 1.0 | `1.1` | Completed review record (không phải Gate DoD/closure) |
| `09` | `REV-S14-002` | [02_REV-S14-002_design_gate.md](./09_review/02_REV-S14-002_design_gate.md) | **PM Gate DES** (Bước 06): checklist 12 mục, phát hiện G-01..G-09 & sửa G-01..G-08, quyết định PASS có điều kiện C-01..C-06 | `1.0` | **PASS CÓ ĐIỀU KIỆN — PM Gate DES (2026-12-22)**; independent reviewer **Pending** |
| `09` | `REV-S14-003` (dự kiến) | *Chưa tạo* | Gate DoD/closure chỉ lập sau QA Pass + Owner acceptance + PR merge; không ghi đè `REV-S14-001`/`REV-S14-002` | — | Chưa mở |

> **Thứ tự đọc chuẩn:** `00 → 01 → 02 → 03 → 04 (CONF 3.0) → 05 (SOL → ADR-S14-001 → ADR-S14-002) → 06 (TRACE → DES-ARCH → DES-DB → DES-API → DES-UI) → 09/REV-S14-002 (Gate DES) → 07_items (FEAT-88 + TASK-804..813) → 08_testing/TP-S14-001`; QA TR/evidence và closure chỉ sau Dev handoff/QA/Owner.

---

## 3. Liên Kết Phụ Thuộc Module Hiện Hữu & Ràng Buộc Tích Hợp

| Module / nền tảng | Vai trò với module `crm` | Ràng buộc tích hợp in-process |
| :--- | :--- | :--- |
| **Core Platform & IAM** | Xác thực `tenant_id`, RBAC chức năng + Data Scope (`OWN/TEAM/BRANCH/ALL`), Audit log, Entity Registry, Module Registry & bật/tắt module theo tenant, role seed | Tenant context đã xác thực; RLS fail-closed `openerp_app`; module tắt `403 MODULE_DISABLED_FOR_TENANT`; `ModuleKey.CRM` + `ModuleRegistry` 11 + `@RegisterEntity(moduleKey="crm")`; 3 role mới `CFO`/`BRANCH_MANAGER`/`AUDITOR` + mapping 9 role |
| **`org-structure`** | Chi nhánh / Phòng ban / Nhóm Kinh doanh (`branch_id`, `team_id`), data scope và báo cáo | Interface CDI `api/` hoặc Core scope projection; legacy package `plugins/organization` giữ nguyên, tên hiện hành `org-structure` |
| **`catalog`** | Master data dùng chung (nhóm khách, nguồn, ngành nghề, tiền tệ, điều khoản thanh toán, lý do, loại Ticket) | CDI `api/`/projection; không hardcode/fix `size=100`; phân trang chuẩn/`pageThrough` |
| **`employee`** | Nhân viên kinh doanh/duyệt/CSKH; validate Referral employee active/trong phạm vi | Mapping `employee_id`; đọc qua `api/`/port; không import internal repository; không PII trong outbox/log |
| **`form`** | Dynamic Form Builder cho Lead/Customer/Opportunity/Quotation/SO/Contract/RMA/Ticket/CSAT; 3 tầng System→Tenant→Branch | CDI/API hoặc snapshot đọc; giữ System Locked Core Fields, `custom_fields_data` JSONB + `form_version`; không tự dựng form engine riêng |
| **`workflow`** | Duyệt chiết khấu, `Credit Override`, RMA/hoàn tiền, hợp đồng, thay đổi hạn mức/điều khoản, đảo phiếu thu, merge, reassign | API/outbox `workflow`; 8 definition key CRM (TASK-807); kiểm SoD `actor_id`; không cây duyệt ad-hoc |
| **`document-template`** | Kết xuất Quotation, SO, Contract B2B, AR statement + VietQR, RMA; Watermark/QR Verify/Email; event `doctpl.email.sent` | Contract CDI/outbox của module; không dựng engine PDF/DOCX/mail riêng; không dùng event email cũ đã bãi bỏ |
| **`in-app-notification`** | Nhắc follow-up, cảnh báo Lead quá hạn, Báo giá hết hạn, công nợ quá hạn, SLA Ticket, leo thang, CSAT nội bộ | Event in-process qua `ModuleEventPublisher`; consumer idempotent; không hàng đợi ngoài |
| **`inventory`** | Nguồn chân lý SKU, tồn khả dụng, giữ/nhả hàng, phiếu `DELIVERY_OUT`/`RETURN_IN`, event outbox thật | Chưa có API công bố available/reserve/RETURN_IN; `ADR-S14-002` đề xuất 3 API + payload event additive thuộc `TASK-806`; CRM nghe `inventory.voucher.posted` phân biệt voucher type; không REST nội bộ/đọc bảng kho |
| **`attendance`** | Liên kết tuỳ chọn Check-in/lịch làm việc nếu bật | Chỉ dùng `api/` công bố khi triển khai; không chặn luồng cốt lõi |
| **`office-webapp`** | Liên kết tuỳ chọn mở/tệp đính kèm văn phòng | Dùng contract in-process công bố; không import internal |

---

## 4. Quyết Định Nguồn & Bảng Kiểm Tra Xác Nhận (Gate Checklist)

> [!IMPORTANT]
> **Owner confirmation delta — 2026-12-22 (interactive):** Chủ dự án xác nhận toàn bộ delta `CONF-S14-001` 3.0: chọn **TẤT CẢ** gap Q1/Q5 (A+B)/RMA/CSAT; Referral **"Chỉ lưu người giới thiệu"** (không công thức/phiếu/ledger hoa hồng); chọn **CẢ HAI** 3 vai trò `CFO/Kế toán trưởng`, `Quản lý Chi nhánh`, `Kiểm toán` + Tenant config US-24; **"Xác nhận toàn bộ delta"** AC-24..AC-33 + AC sửa + AC-34. Đây là xác nhận của Chủ dự án; **independent reviewer vẫn Pending**; không phải QA Pass/DoD/Closed.

| Hạng mục | Mô tả kiểm tra | Trạng thái | Nguồn / ghi chú |
| :--- | :--- | :--- | :--- |
| `OWNER-S14-A` | Kiến trúc CRM = module thứ 11 in-process, tiếp tục Sprint 14 | **Recorded — Owner decision A 2026-12-22** | Chủ dự án phiên chính 2026-12-22 |
| `CONF-S14-001` (delta) | Q1–Q14, 34 AC (`AC-01..AC-34`), scope in/out, Referral partial, 3 vai trò + US-24 | **APPROVED 3.0 — Owner interactive 2026-12-22** | `CONF-S14-001` 3.0 §5–§6; lịch sử 1.0 APPROVED 2026-11-15 + 2.0 rework giữ nguyên |
| `RAW-S14-001` | Yêu cầu gốc CRM: 8 trụ cột + 2 nhóm nền tảng, 9 vai trò, Referral | `1.1` Owner-confirmed 2026-12-22 | Lịch sử 0.4/1.0 giữ |
| `BENCH-S14-001` | 10 đối thủ, nguồn/ngày truy cập, 13 bài học in-process | `1.1` Owner-confirmed 2026-12-22 | Lịch sử 0.1/1.0 giữ |
| `ANL-S14-001` | 10 luồng, 24 BR, 13 EC, 32 US, UI/UX mới, Referral, contract in-process | `1.1` Owner-confirmed 2026-12-22 | Lịch sử 0.4/1.0 giữ |
| `SOL-S14-001` / `ADR-S14-001` / `ADR-S14-002` | Giải pháp tổng thể, ADR 10 → 11 module, ADR contract in-process, role seed/Referral | `1.1` Design Ready — PM Gate DES PASS có điều kiện | `REV-S14-002`; independent reviewer **Pending** |
| `DES-ARCH/DB/API/UI-S14-001` & `TRACE-S14-001` | Kiến trúc, DB 41 bảng + Referral, API §1.5 role matrix + Referral, UI Referral/ID/i18n, trace 34/32/24/13 | `1.1` Design Ready — PM Gate DES PASS có điều kiện | Đã sửa G-01..G-08 trước khi PASS (`REV-S14-002` §3) |
| `Gate DES` | Đủ thiết kế để mở item/TP; không còn blocker Critical/High thiết kế | **PASS CÓ ĐIỀU KIỆN — `REV-S14-002` 1.0 (PM, 2026-12-22)** | Điều kiện `C-01..C-06`; independent design reviewer **Pending** |
| `07_items` | `FEAT-88` + 10 task (`TASK-804..813`) có scope/dependency/output/DoD | **Đã mở — To Do/Blocked; chưa dispatch** | [FEAT-88](./07_items/FEAT-88_crm_module_11_inprocess.md) + task files |
| `08_testing` | `TP-S14-001` 1.0 đã tạo; một TR canonical `TR-S14-001` | **TP tạo — chưa chạy; TR chưa tạo** | [TP-S14-001](./08_testing/01_TP-S14-001_crm_module_test_plan.md); `TR-S14-001` reserved |
| Code/DB/UI CRM | ModuleKey/Registry, migration, backend, UI `@shared`, tests thực tế | **Chưa triển khai** | Đợt docs-only; theo `TASK-804..812` |
| Reviewer độc lập | Review độc lập thiết kế/sản phẩm | **Pending** | Không ghi nhận đã review độc lập; PM Gate không thay thế |
| QA/Product acceptance | QA Pass, Owner acceptance, DoD/closure | **Chưa có / Pending** | Chỉ sau Dev handoff + QA + Owner acceptance + PR merge |

---

## 5. Danh Mục ID, Reservation & Backlog/Kế Hoạch

> Reservation là cấp số toàn repo, không reset theo sprint, không tái sử dụng; reservation chưa dùng giữ trạng thái `Reserved`. Trạng thái thực tế nằm tại item riêng trong `07_items/`.

### 5.1. ID đã dùng trong đợt Rework/Confirmation/Gate DES 2026-12-22

| Nhóm ID | ID | Mục đích | Trạng thái |
| :--- | :--- | :--- | :--- |
| Reading guide | `READ-S14-001` | Index Sprint 14 | `2.1` Active |
| Yêu cầu / phân tích / benchmark | `RAW-S14-001`, `ANL-S14-001`, `BENCH-S14-001` | Rewrite 00–04 theo Owner A + rule mới + Owner confirmation | `1.1` Owner-confirmed 2026-12-22 |
| Confirmation | `CONF-S14-001` | Scope & AC; lịch sử 1.0/2.0 + bản 3.0 APPROVED delta | `3.0` **APPROVED delta — Owner interactive 2026-12-22** |
| Solution / ADR | `SOL-S14-001`, `ADR-S14-001`, `ADR-S14-002` | Solution + ADR module #11 + role seed/Referral + contract in-process | `1.1` Design Ready — Gate DES PASS có điều kiện |
| Design | `DES-ARCH-S14-001`, `DES-DB-S14-001`, `DES-API-S14-001`, `DES-UI-S14-001` | Kiến trúc/DB/API/UI (gồm Referral, role matrix, Tenant config) | `1.1` Design Ready — Gate DES PASS có điều kiện |
| Traceability | `TRACE-S14-001` | Ma trận 34 AC ↔ 32 US ↔ 24 BR ↔ 10 luồng ↔ 13 EC ↔ DES ↔ test | `1.1` Design Ready |
| Review record | `REV-S14-001` | Biên bản review phân tích/thiết kế ban đầu + Phụ lục 1.1 | `1.1` Completed (review record; không phải Gate DoD/closure) |
| Design gate | `REV-S14-002` | PM Gate DES (Bước 06) + điều kiện C-01..C-06 | `1.0` **PASS CÓ ĐIỀU KIỆN (PM, 2026-12-22)**; independent reviewer Pending |
| Feature tổng | `FEAT-88` | Feature module CRM #11 in-process (chỉ link task con) | **Open — To Do; chưa dispatch** — [FEAT-88](./07_items/FEAT-88_crm_module_11_inprocess.md) |
| Task triển khai | `TASK-804` … `TASK-813` | 10 task platform/DB/contract/backend/UI/build-QA | **Đã tạo file — To Do/Blocked; chưa dispatch** (bảng §5.2) |
| QA plan | `TP-S14-001` | Kế hoạch kiểm thử Sprint 14 | `1.0` Ready for execution after Dev handoff — chưa chạy |
| Global process task | `TASK-802` | PM: Rework 00–04, tạo 05–06, Owner confirmation, Gate DES, items/TP (docs-only) | **In Review** — PR #178; [TASK-802](../../project_management/07_items/TASK-802_sprint_14_crm_rework_analysis_design.md) |

### 5.2. Task triển khai đã mở (`TASK-804` – `TASK-813`)

| Task | Owner | Nội dung ngắn | Trạng thái | depends_on |
| :--- | :--- | :--- | :--- | :--- |
| [`TASK-804`](./07_items/TASK-804_module_11_platform_registry_permissions_build.md) | `sdlc-developer` | Module #11 platform, ModuleKey/Registry, 63 permission, role seed 3 vai trò mới + mapping 9 vai trò, POM/PU/build config, test registry/permission | **To Do — Ready (chưa dispatch)** | `FEAT-88` |
| [`TASK-805`](./07_items/TASK-805_crm_database_migrations_rls_seed.md) | `sdlc-developer` | Flyway V12.14.0/V12.15.0, 41 bảng + RLS/FORCE, grant, append-only, Referral columns/FK/index, backfill, backup/rollback | **To Do — Ready sau 804** | `TASK-804` |
| [`TASK-806`](./07_items/TASK-806_inventory_inprocess_apis_event_payload.md) | `sdlc-developer` | `inventory` 3 API in-process (`Availability/Reservation/Voucher`) + payload `inventory.voucher.posted` additive | **To Do — Ready sau 804** | `TASK-804` |
| [`TASK-807`](./07_items/TASK-807_doctpl_notification_workflow_form_contracts.md) | `sdlc-developer` | `document-template` CDI/outbox event, notification consumer, workflow 8 definition key, `FormDefinitionQueryApi` | **To Do — Ready sau 804** | `TASK-804` |
| [`TASK-808`](./07_items/TASK-808_crm_backend_foundation_customer_lead_referral.md) | `sdlc-developer` | CRM backend foundation: 41 entity/repo, settings US-24, Lead/Customer/Contact/Referral, Pipeline/Opportunity, Price/Quotation, Activity/Task, Audit/Form | **Blocked — chờ 804/805/806/807** | `TASK-804`, `TASK-805`, `TASK-806`, `TASK-807` |
| [`TASK-809`](./07_items/TASK-809_crm_backend_sales_ar_rma_ticket_reports.md) | `sdlc-developer` | Sales Order/Credit/Inventory, Contract/AR/Aging, RMA variants, Ticket/SLA/CSAT, Reports, Document/Email, outbox handlers | **Blocked — chờ 808** | `TASK-808` |
| [`TASK-810`](./07_items/TASK-810_crm_web_ui_core_customer360_referral.md) | `sdlc-developer` | CRM Web UI core: shell/routes/aliases, Leads/Customers/Customer 360 nested, Referral UI, Pipeline/Opportunity/Quotation/Activity, table/Context Continuity | **Blocked — chờ 804** | `TASK-804` |
| [`TASK-811`](./07_items/TASK-811_crm_web_ui_commercial_mobile_static_cache.md) | `sdlc-developer` | UI Orders/AR/RMA/Tickets/CSAT/Reports/Settings/DocOutput/Audit/Forms, Mobile Ionic & static cache | **Blocked — chờ 810** | `TASK-810` |
| [`TASK-812`](./07_items/TASK-812_crm_build_docs_i18n_handoff.md) | `sdlc-developer` | Build 11 module, i18n, test counts 10→11/94→157/96→159/108→149/110→151, 3 bộ docs, regression, Dev handoff | **Blocked — chờ 804/809/811** | `TASK-804`, `TASK-809`, `TASK-811` |
| [`TASK-813`](./07_items/TASK-813_crm_qa_dual_mode_tr_canonical.md) | `sdlc-qa` | QA Dual-Mode E2E, 1 TR canonical `TR-S14-001`, evidence mới 100%/cross-dir md5 0, regression, bugs | **Blocked — chờ 812** | `TASK-812` |

### 5.3. Reservation còn lại & Backlog/Kế hoạch kế tiếp

| Nhóm ID | Dải / số lượng | Mục đích dự kiến | Trạng thái |
| :--- | :--- | :--- | :--- |
| `BUG-810` … `BUG-820` | 11 | Defect QA Sprint 14 (nếu phát sinh; chưa dùng) | Reserved |
| `REFACTOR-32` … `REFACTOR-34` | 3 | Refactor trong phạm vi CRM nếu được duyệt | Reserved |
| `TR-S14-001` | 1 (canonical) | Một TR canonical duy nhất; cập nhật tại chỗ theo version/lịch sử | Reserved — **chưa tạo** |
| `REV-S14-003` (dự kiến) | 1 | Gate DoD/closure sau QA + Owner acceptance + PR merge (không ghi đè REV-001/002) | Reserved — chưa lập |
| `TASK-803` | 1 | F-19 `.claude/agents` — đã xử lý ở nhánh/PR #179 riêng, **không** thuộc Sprint 14/PR #178 | Ngoài phạm vi nhánh này (không đụng PR #179) |

**Việc tiếp theo (chờ quyết định người dùng/PM):**
1. **Quyết định merge PR #178** (docs Sprint 14) và PR #179 (F-19 agents) theo chỉ thị; PM không tự merge/force-push; PR #178 hiện docs-only, chưa merge.
2. **Quyết định dispatch Dev:** nếu duyệt, PM giao work order `TASK-804` trước, sau đó `805/806/807` (805 sau 804; 806/807 song song sau 804), rồi `808` → `809`/`810` → `811` → `812` → QA `TASK-813`; **chưa dispatch trong đợt docs-only này**.
3. **Independent reviewer:** chưa có reviewer độc lập; cần chỉ định/review thật cho thiết kế và sản phẩm; PM không ký thay.
4. **QA/Closure:** sau Dev handoff, QA chạy `TP-S14-001` và tạo **một** `TR-S14-001`; chỉ mở Gate DoD/closure khi QA Pass + 0 Critical/High + 3 bộ docs + Owner acceptance + PR merge.

---

## 6. Lịch Sử Phiên Bản

| Phiên bản | Ngày | Nguồn / Owner | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| `1.0` | `2026-11-15` | AI BA & Coordinator; Chủ dự án phê duyệt baseline cũ | Bộ 00–04 baseline: kiến trúc plugin cũ, RAW 0.4, ANL 0.4, BENCH 0.1, CONF 1.0 (23 AC), tuyên bố mở bước 05 | **Lịch sử — đã thay thế** bởi Rework 2.0; không còn là baseline hiện hành |
| `2.0` | `2026-12-22` | Owner decision A 2026-12-22; PM tổng hợp theo review 2026-12-22 | Rewrite 00–04 theo Modular Monolith module #11 in-process + rule follow-up 4/5/PR #177 đã merge; tạo 05–06 (SOL/ADR/DES/TRACE); ghi nhận delta AC/NFR Pending Owner; thêm review record `REV-S14-001`; giữ lịch sử 1.0 trong từng tài liệu | **REWORKED — Analysis Pending Owner review; Design Draft Pending Gate DES; delta AC/NFR Pending Owner confirmation** |
| `2.1` | `2026-12-22` | Owner interactive confirmation 2026-12-22; PM Gate DES `REV-S14-002` 1.0 | Ghi nhận **Owner confirmation delta** (`CONF-S14-001` 3.0: Q1/Q5/RMA/CSAT, Referral "Chỉ lưu người giới thiệu" bổ sung `AC-34`/`BR-C24`/`US-32`/`EC-13`, 3 vai trò mới + Tenant config US-24); cập nhật 00–06 lên 1.1/3.0 + TRACE 1.1 (34 AC/32 US/24 BR/13 EC); **PM Gate DES PASS có điều kiện** (`REV-S14-002`, phát hiện G-01..G-09, sửa G-01..G-08); mở `07_items/` (`FEAT-88` + `TASK-804..813`) và `TP-S14-001`; `TR-S14-001` reserved chưa tạo; code/QA chưa triển khai; independent reviewer **Pending** | **CONF delta APPROVED 2026-12-22; Gate DES PASS có điều kiện; 07_items mở; TP tạo; code chưa triển khai; QA/TR chưa chạy/tạo; independent reviewer Pending** |
