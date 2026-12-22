# [TASK-808] CRM backend foundation — 41 entity/repository, tenant/RLS, settings US-24, Lead/Customer/Contact/Referral, Pipeline/Opportunity, Price/Quotation, Activity/Task, Audit & form integration (Sprint 14 — `FEAT-88`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `TASK-808` / Task triển khai (Bước 07) / Sprint 14 — `sprint_14_plugin_crm` |
| Severity / trạng thái | **High** / **Blocked — chờ TASK-804, TASK-805, TASK-806, TASK-807 (PM chưa dispatch Dev)** |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-qa` (kiểm sau handoff) / PM Gate DoD; independent reviewer **Pending** |
| Ngày / input version | 2026-12-22 / `READ-S14-001` 2.1; `CONF-S14-001` 3.0; `SOL-S14-001` 1.1; `ADR-S14-001` 1.1; `ADR-S14-002` 1.1; `DES-ARCH/DB/API/UI-S14-001` 1.1; `TRACE-S14-001` 1.1; `REV-S14-002` 1.0 (PM Gate DES PASS có điều kiện); baseline code `origin/develop` `2df114d8` (chưa gồm tài liệu Sprint 14; chốt commit sau khi PR #178/#179 merge) |
| depends_on / blocks | depends_on: `TASK-804`, `TASK-805`, `TASK-806`, `TASK-807` · blocks: `TASK-809`, `TASK-810` · parent: [`FEAT-88`](./FEAT-88_crm_module_11_inprocess.md) |
| Write scope (dự kiến) | Chỉ các đường dẫn dưới đây + cập nhật chính file item này và handoff/bằng chứng Dev theo quy định; **không** sửa ngoài scope, không sửa migration cũ, không `.spec.ts`, không H2/mock DB |

## 1. Mục tiêu & phạm vi

Triển khai nền tảng backend CRM: 41 entity `@RegisterEntity(moduleKey="crm")` + repository `pu-crm`; API/service/DTO/ResponseKey/enum cho Workspace/Overview, Settings Tenant config US-24, Leads/Accounts/Contacts & Customer 360 core, Referral (`CrmReferrerService`), Duplicate/Routing/Convert/direct path Q1, Pipelines/Opportunities/Kanban guardrails/forecast, Price List/Quotation versioning/discount workflow, Activities/Tasks, Audit & Lineage/Field diffs, Form schema/snapshots; áp data scope 9 vai trò + SoD guard; không gồm Sales Order/AR/RMA/Ticket/Document/Report (TASK-809). Test PostgreSQL/Redis thật.

**Nguồn & hợp đồng:** [CONF-S14-001 3.0](../04_confirmation/01_CONF-S14-001_sprint_14_scope_and_ac.md) (AC `AC-01..AC-08, AC-16..AC-22, AC-24, AC-28, AC-29..AC-32, AC-34`), [DES-ARCH/DB/API/UI](../06_designs/01_TRACE-S14-001_crm_traceability.md) 1.1, [REV-S14-002](../09_review/02_REV-S14-002_design_gate.md) 1.0, `AGENTS.md` + rule hiện hành; docs-only hiện tại, **chưa dispatch Dev** (chờ chỉ thị triển khai).

**Write scope đường dẫn cụ thể:**

- `plugins/crm/src/main/java/com/vn9melody/openerp/plugins/crm/entity/** (41 entity)`
- `plugins/crm/src/main/java/com/vn9melody/openerp/plugins/crm/repository/** (PanacheRepositoryBase, `@PersistenceUnit("pu-crm")`)`
- `plugins/crm/src/main/java/com/vn9melody/openerp/plugins/crm/enums/**`
- `plugins/crm/src/main/java/com/vn9melody/openerp/plugins/crm/dto/** (các nhóm A–E, L, O; gồm Referral DTO/Request/Response)`
- `plugins/crm/src/main/java/com/vn9melody/openerp/plugins/crm/api/** (`CrmResponseKey`...); `service/**` (settings/US-24, data scope, SoD, referrer, lead/account/contact/duplicate/convert, pipeline/opportunity, price/quotation, activity/task, audit/lineage, form adapter)`
- `plugins/crm/src/main/java/com/vn9melody/openerp/plugins/crm/resource/** (nhóm API A–E, L, O, Settings/Forms theo `DES-API` §5; chưa làm SO/AR/RMA/Ticket/Report/Document)`
- `plugins/crm/src/test/java/com/vn9melody/openerp/plugins/crm/** (CrmLeadApiIntegrationTest, CrmAccountApiIntegrationTest, CrmOpportunityApiIntegrationTest, CrmQuotationApiIntegrationTest, CrmSettingsApiIntegrationTest, CrmFormIntegrationTest, CrmAuditApiIntegrationTest — phần liên quan)`
- `docs/sprints/sprint_14_plugin_crm/07_items/TASK-808_crm_backend_foundation_customer_lead_referral.md`

## 2. Deliverables / Output cần bàn giao

- 41 entity đúng `DES-DB` 1.1 (gồm Referral columns/constraint; không entity/table hoa hồng), đăng ký Entity Registry `moduleKey="crm"`, repository typed, tenant GUC/RLS qua `pu-crm`.
- API/service/DTO cho các nhóm trên: 4 khuôn mẫu, `code` UPPER_SNAKE_CASE, `ResponseKey`/`CrmResponseKey`, `@JsonProperty` snake_case, DTO record, enum Java↔TS 1-1, `@ConfigProperty` cho URL frontend, pagination mặc định UI 100/size explicit, filter enum 200/400, module disabled 403.
- Referral: validate 4 loại, data scope employee/account, self-reference 422, lỗi 400/403/422 không ghi một phần, audit Before/After, convert copy/keep rule, fallback snapshot; không PII trong outbox.
- Role seed/data scope: 9 vai trò theo `DES-API` §1.5; SoD guard actor≠maker/owner; 3 vai trò mới hoạt động thực tế; settings US-24 validate/audit/hiệu lực cho thao tác mới.
- Unit/integration test PostgreSQL/Redis thật cho các nhóm trên (không H2/mock DB); evidence lệnh/kết quả + cập nhật item.

## 3. Cách kiểm chứng & điều kiện hoàn thành (DoD task)

- `mvn -f plugins/pom.xml -pl crm -am test` (hoặc lệnh tương ứng) trên PostgreSQL & Redis thật; ghi DB test riêng; toàn bộ endpoint nhóm trên có test 200/4xx đúng khuôn mẫu, không 500, snake_case khớp model.
- Test RLS/scope: Sales Rep OWN, Manager TEAM, Branch Manager BRANCH, AR/CFO/Auditor ALL theo permission; Auditor không ghi/duyệt; tenant A không thấy tenant B; Referral employee/account ngoài scope bị chặn.
- Test Lead/Account/Referral: duplicate, routing, convert 3-trong-1, direct path Q1, Referral 4 loại + EC-13 fallback; audit diff ghi đủ.
- Test Quotation versioning/discount workflow (dùng contract workflow thật TASK-807), Form 3 tầng (TASK-807), Settings US-24 validate/audit; module tắt fail-closed 403.
- Không import internal module khác; không REST nội bộ; không fix `size=100`; không log PII/payload.

- Ghi rõ lệnh đã chạy/chưa chạy, môi trường (PostgreSQL/Redis thật, schema/DB test riêng, không reset dữ liệu chung), kết quả thực tế; cập nhật trạng thái item + handoff; không tuyên bố QA Done/Closed thay QA/Owner.
- Không commit/push/PR nếu chưa có chỉ thị rõ ràng của người dùng/PM.

## 4. Lưu ý & giới hạn

- Chỉ làm phần foundation/nghiệp vụ nhóm A–E, Settings/Forms/Audit; **không** làm trước Sales Order/AR/RMA/Ticket/Report/Document của TASK-809 để tránh xung đột file.
- Dùng API `inventory`/`workflow`/`form`/`doctpl` đã có ở TASK-806/807; nếu phát hiện thiếu contract ghi blocker, không tự bịa symbol/stub DB.
- Cập nhật `ModuleBoundaryArchitectureTest` entity/resource count phối hợp TASK-812; không nới assertion; test bằng dữ liệu seeded/migrated thật.
- Quy tắc chung: tenant `tenant_id` từ phiên đã xác thực + RLS fail-closed dưới `openerp_app`; không import internal module khác; API 4 khuôn mẫu + `code` UPPER_SNAKE_CASE + `ResponseKey` + DTO record + `@JsonProperty` snake_case; 100% i18n/Zero-Emoji; stable ID; không `.spec.ts`; test PostgreSQL/Redis thật; không sửa code/DB ngoài phạm vi.
- `REV-S14-002` là **PM Gate DES PASS có điều kiện**; independent reviewer **Pending**; điều kiện Gate phải được giữ trong handoff/QA/closure.

## 5. Lịch sử

| Phiên bản | Ngày | Owner | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-22 | `sdlc-pm` | Tạo item sau Owner confirmation 2026-12-22 + PM Gate DES `REV-S14-002`; xác định scope/dependency/output/kiểm chứng; **chưa dispatch Dev** | **Blocked — chờ TASK-804, TASK-805, TASK-806, TASK-807 (PM chưa dispatch Dev)** |
