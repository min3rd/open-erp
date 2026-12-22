# [FEAT-88] Module Quản Lý Khách Hàng & Nghiệp Vụ Với Khách Hàng (`crm`) — Module Thứ 11 In-Process (Sprint 14)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `FEAT-88` / Feature tổng module CRM #11 in-process (chỉ dẫn link task con; **không tự Done**) / Sprint 14 — `sprint_14_plugin_crm` |
| Severity / trạng thái | **High** / **Open — To Do (PM chưa dispatch Dev)** — Owner xác nhận delta 2026-12-22; PM Gate DES `REV-S14-002` PASS có điều kiện; code/DB/UI chưa triển khai; independent reviewer **Pending** |
| Owner/agent / reviewer | `sdlc-pm` (điều phối) / `sdlc-developer`, `sdlc-qa`; independent reviewer **Pending**; Owner acceptance/khách hàng **Pending** |
| Ngày / input version | 2026-12-22 / `READ-S14-001` 2.1; `CONF-S14-001` 3.0; `SOL-S14-001` 1.1; `ADR-S14-001` 1.1; `ADR-S14-002` 1.1; `DES-ARCH/DB/API/UI-S14-001` 1.1; `TRACE-S14-001` 1.1; `REV-S14-002` 1.0 (PM Gate DES PASS có điều kiện); baseline code `origin/develop` `2df114d8` (chưa gồm tài liệu Sprint 14; chốt commit sau khi PR #178/#179 merge) |
| depends_on / blocks | depends_on: Owner confirmation `CONF-S14-001` 3.0 + Gate DES `REV-S14-002` (PM PASS có điều kiện) / blocks: triển khai `TASK-804..813`, QA `TR-S14-001`, nghiệm thu/closure Sprint 14 |
| Write scope | Theo từng task con; PM chỉ cấp work order khi có chỉ thị triển khai; không sửa code/DB/ModuleKey/tests/AGENTS/rules trong đợt docs-only hiện tại |

## 1. Mục tiêu & phạm vi

- **Nguồn:** Owner decision A 2026-12-22 (CRM là module thứ 11 in-process) + Owner interactive confirmation 2026-12-22 toàn bộ delta `CONF-S14-001` 3.0: chọn TẤT CẢ gap Q1/Q5 (A+B)/RMA/CSAT; Referral **"Chỉ lưu người giới thiệu"** (không công thức/phiếu/ledger hoa hồng); chọn CẢ HAI 3 vai trò `CFO/Kế toán trưởng`, `Quản lý Chi nhánh`, `Kiểm toán` + Tenant config US-24; xác nhận toàn bộ delta AC/NFR.
- **Phạm vi:** module `crm` #11 in-process — 41 bảng `crm_*` schema `public` + RLS/FORCE + grant `openerp_app`, 149 entity/151 bảng RLS, 63 permission `crm:*` (157 module/159 tổng), flyway `V12.14.0`/`V12.15.0`, UI `/modules/crm/main.js` + route `/apps/crm`, 10 luồng nghiệp vụ, `AC-01..AC-34` (gồm `AC-34` Referral), `US-S14-01..32`, `BR-C01..C24`, `EC-01..EC-13`.
- **Ngoài phạm vi:** tính/thu chi hoa hồng tham chiếu (công thức/phiếu/ledger), kho vật lý/GL/eInvoice/automation VoIP; integration `PROPOSED` ở inventory/document-template/workflow/form/notification triển khai theo task con.

## 2. Phân rã task con (PM đã cấp file `TASK-804..813`)

| Task | Owner | Nội dung | Severity | Trạng thái | depends_on |
| :--- | :--- | :--- | :---: | :--- | :--- |
| [`TASK-804`](./TASK-804_module_11_platform_registry_permissions_build.md) | `sdlc-developer` | Module #11 platform — ModuleKey/ModuleRegistry, 63 permission, role seed, POM/build config & baseline tests | High | **To Do — Ready (PM chưa dispatch Dev)** | `FEAT-88` |
| [`TASK-805`](./TASK-805_crm_database_migrations_rls_seed.md) | `sdlc-developer` | CRM database — Flyway V12.14.0/V12.15.0, 41 bảng + RLS/FORCE, grant, append-only, Referral columns, seed & backup/rollback verification | High | **To Do — Ready sau TASK-804 (PM chưa dispatch Dev)** | `TASK-804` |
| [`TASK-806`](./TASK-806_inventory_inprocess_apis_event_payload.md) | `sdlc-developer` | Inventory in-process APIs — InventoryAvailabilityApi, InventoryReservationApi, InventoryVoucherApi & payload event inventory.voucher.posted (additive) | High | **To Do — Ready sau TASK-804 (PM chưa dispatch Dev)** | `TASK-804` |
| [`TASK-807`](./TASK-807_doctpl_notification_workflow_form_contracts.md) | `sdlc-developer` | In-process contracts — document-template CDI/email event, in-app-notification consumer, workflow 8 definition keys, form definition API | High | **To Do — Ready sau TASK-804 (PM chưa dispatch Dev)** | `TASK-804` |
| [`TASK-808`](./TASK-808_crm_backend_foundation_customer_lead_referral.md) | `sdlc-developer` | CRM backend foundation — 41 entity/repository, tenant/RLS, settings US-24, Lead/Customer/Contact/Referral, Pipeline/Opportunity, Price/Quotation, Activity/Task, Audit & form integration | High | **Blocked — chờ TASK-804, TASK-805, TASK-806, TASK-807 (PM chưa dispatch Dev)** | `TASK-804`, `TASK-805`, `TASK-806`, `TASK-807` |
| [`TASK-809`](./TASK-809_crm_backend_sales_ar_rma_ticket_reports.md) | `sdlc-developer` | CRM backend commercial/AR/service — Sales Order/Credit/Inventory, Contract/AR/Aging, RMA variants, Ticket/SLA/CSAT, Reports, Document/Email & outbox handlers | High | **Blocked — chờ TASK-808 (PM chưa dispatch Dev)** | `TASK-808` |
| [`TASK-810`](./TASK-810_crm_web_ui_core_customer360_referral.md) | `sdlc-developer` | CRM Web UI core — shell/routes/aliases, shared components, Leads/Customers/Customer 360 nested, Referral UI, Opportunities/Quotations/Activities/Tasks, table & Context Continuity | High | **Blocked — chờ TASK-804 (PM chưa dispatch Dev)** | `TASK-804` |
| [`TASK-811`](./TASK-811_crm_web_ui_commercial_mobile_static_cache.md) | `sdlc-developer` | CRM Web UI remaining — Orders/AR/RMA/Tickets/CSAT/Reports/Settings/DocOutput/Audit/Forms, Mobile Ionic & static cache | High | **Blocked — chờ TASK-810 (PM chưa dispatch Dev)** | `TASK-810` |
| [`TASK-812`](./TASK-812_crm_build_docs_i18n_handoff.md) | `sdlc-developer` | Build 11 module, i18n, test baseline counts, 3 bộ tài liệu (User/Deployment/Developer), regression & Dev handoff | High | **Blocked — chờ TASK-804, TASK-809, TASK-811 (PM chưa dispatch Dev)** | `TASK-804`, `TASK-809`, `TASK-811` |
| [`TASK-813`](./TASK-813_crm_qa_dual_mode_tr_canonical.md) | `sdlc-qa` | QA Dual-Mode E2E, 1 TR canonical TR-S14-001, evidence mới 100%/cross-dir md5 0, regression & defect verification | High | **Blocked — chờ Dev handoff TASK-812 (PM chưa dispatch QA)** | `TASK-812` |

- **Thứ tự triển khai khuyến nghị:** `TASK-804` → (`TASK-805`, `TASK-806`, `TASK-807`) → `TASK-808` → `TASK-809`; `TASK-810` sau `TASK-804` → `TASK-811` → `TASK-812` (chốt build/docs/counts/handoff) → `TASK-813` QA. `806`/`807` có thể song song sau `804`; `810` có thể song song `808/809` nhưng E2E chờ backend.
- **QA plan:** [`TP-S14-001`](../08_testing/01_TP-S14-001_crm_module_test_plan.md) 1.0 đã tạo; **chưa có TR**; QA chỉ tạo/cập nhật **một** `TR-S14-001` canonical sau Dev handoff.

## 3. Điều kiện Done của FEAT-88 (không áp dụng bây giờ)

- Tất cả task con `Done — Verified` theo QA/PM gate; `TR-S14-001` canonical Pass toàn bộ `AC-01..AC-34` (Not Run/Blocked ghi rõ, không Pass khống); **0 Critical/High** mở; evidence mới 100%/cross-dir md5 0 nhúng TR; regression 10 module/core settings pass.
- Đủ 3 bộ tài liệu User/Deployment/Developer cập nhật; `check-docs` EXIT 0; Owner acceptance + independent reviewer **Pending** ghi rõ; PR triển khai merge theo chỉ thị; PM Gate DoD/closure riêng. **Hiện tại chưa đạt** — FEAT giữ Open/To Do.

## 4. Liên kết

- [READ-S14-001](../00_READING_GUIDE.md) · [CONF-S14-001](../04_confirmation/01_CONF-S14-001_sprint_14_scope_and_ac.md) 3.0 · [TRACE-S14-001](../06_designs/01_TRACE-S14-001_crm_traceability.md) 1.1 · [REV-S14-002](../09_review/02_REV-S14-002_design_gate.md) 1.0 · [TP-S14-001](../08_testing/01_TP-S14-001_crm_module_test_plan.md) 1.0

## 5. Lịch sử

| Phiên bản | Ngày | Owner | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-22 | `sdlc-pm` | Mở FEAT-88 sau Owner confirmation delta 2026-12-22 + PM Gate DES `REV-S14-002`; cấp `TASK-804..813`, liên kết `TP-S14-001`; chưa dispatch Dev | **Open — To Do (PM chưa dispatch Dev)** |
