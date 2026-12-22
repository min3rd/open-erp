# [TASK-810] CRM Web UI core — shell/routes/aliases, shared components, Leads/Customers/Customer 360 nested, Referral UI, Opportunities/Quotations/Activities/Tasks, table & Context Continuity (Sprint 14 — `FEAT-88`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `TASK-810` / Task triển khai (Bước 07) / Sprint 14 — `sprint_14_plugin_crm` |
| Severity / trạng thái | **High** / **Blocked — chờ TASK-804 (PM chưa dispatch Dev)** |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-qa` (kiểm sau handoff) / PM Gate DoD; independent reviewer **Pending** |
| Ngày / input version | 2026-12-22 / `READ-S14-001` 2.1; `CONF-S14-001` 3.0; `SOL-S14-001` 1.1; `ADR-S14-001` 1.1; `ADR-S14-002` 1.1; `DES-ARCH/DB/API/UI-S14-001` 1.1; `TRACE-S14-001` 1.1; `REV-S14-002` 1.0 (PM Gate DES PASS có điều kiện); baseline code `origin/develop` `2df114d8` (chưa gồm tài liệu Sprint 14; chốt commit sau khi PR #178/#179 merge) |
| depends_on / blocks | depends_on: `TASK-804` · blocks: `TASK-811` · parent: [`FEAT-88`](./FEAT-88_crm_module_11_inprocess.md) |
| Write scope (dự kiến) | Chỉ các đường dẫn dưới đây + cập nhật chính file item này và handoff/bằng chứng Dev theo quy định; **không** sửa ngoài scope, không sửa migration cũ, không `.spec.ts`, không H2/mock DB |

## 1. Mục tiêu & phạm vi

Triển khai UI CRM lõi trong `plugins/crm/web` theo `DES-UI-S14-001` 1.1: Angular project `crm-plugin` custom element `op-crm-app`, route `/apps/crm` + alias/trailing slash/`/settings/apps/crm`, Home, Leads, Customers, Customer 360 nested `/apps/crm/customers/:id/overview` + child routes, Opportunities (Kanban/Table), Quotations, Activities/Tasks; form Lead/Customer gồm Referral fields; shared components `@shared/*`; table mặc định 100/20-50-100-200/sticky/context menu/scroll reachability; URL-driven state; Context Continuity; 100% i18n vi/en; Zero-Emoji; stable ID; không `.spec.ts`; không native fetch.

**Nguồn & hợp đồng:** [CONF-S14-001 3.0](../04_confirmation/01_CONF-S14-001_sprint_14_scope_and_ac.md) (AC `AC-03..AC-08, AC-17..AC-19, AC-29..AC-32, AC-34`), [DES-ARCH/DB/API/UI](../06_designs/01_TRACE-S14-001_crm_traceability.md) 1.1, [REV-S14-002](../09_review/02_REV-S14-002_design_gate.md) 1.0, `AGENTS.md` + rule hiện hành; docs-only hiện tại, **chưa dispatch Dev** (chờ chỉ thị triển khai).

**Write scope đường dẫn cụ thể:**

- `plugins/crm/web/** (source Angular, templates `.html` riêng, styles, i18n module, route config, services/models dùng `HttpClient`/`ApiService` `@shared`)`
- `src/frontend/shared/enums/crm.enum.ts (nếu chưa có; đồng bộ 1-1 Java enum)`
- `src/frontend/shared/components/** (chỉ bổ sung additive nếu shared thiếu inputId/buttonId/panelId/hostId/table/context/filter; ghi rõ và regression shared)`
- `docs/sprints/sprint_14_plugin_crm/07_items/TASK-810_crm_web_ui_core_customer360_referral.md`

## 2. Deliverables / Output cần bàn giao

- Angular project `crm-plugin` build được (thay placeholder TASK-804), route alias đúng (trailing slash, `/apps/crm/home`, `/settings/apps/crm`), deep link/F5/Back/Forward đúng, 0 push thừa, đúng 1 request overview; Customer 360 nested route/children.
- Leads/Customers/Customer 360/Referral UI: field điều kiện 4 loại, picker tên+mã, validation 1 nơi không xô lệch layout, fallback "Không còn hiệu lực", hiển thị referrer trên bảng/Customer 360; stable ID đúng inventory §6.2; không khu vực hoa hồng.
- Bảng dùng `@shared` table: mặc định 100/size explicit, ẩn/hiện/đổi thứ tự cột, lọc/sort/filter URL, context menu chuột phải đầy đủ, sticky header/footer, scroll reachability, mobile 390×844 ≥40px/overflow 0.
- Context Continuity `openerp.ctx.v1.crm.<tenantId>.<userId>` ≤2048 byte URL-first/whitelist/clear/fallback sạch; 100% component `.html` riêng; i18n parity; Zero-Emoji; stable ID; 0 `.spec.ts`/native fetch.
- Dev build/smoke nội bộ (không thay QA) + cập nhật item; không tạo TR/evidence QA.

## 3. Cách kiểm chứng & điều kiện hoàn thành (DoD task)

- Build `crm-plugin` / web tối thiểu pass; `npm run i18n:check` hoặc tương đương parity vi/en pass; không lỗi template inline/emoji/raw key trong phạm vi đã làm.
- Smoke route/alias/Customer 360/Referral/table/context menu/Context Continuity trên browser local nếu môi trường cho phép; ghi rõ lệnh/kết quả; không tuyên bố QA Pass.
- Kiểm không `.spec.ts`, không native `fetch()`, không thư viện UI/test ngoài; shared component dùng đúng `inputId`/`buttonId`/`panelId`/`hostId`; stable ID quét không trùng trong phạm vi.
- Phối hợp TASK-804/808: API schema có thể chưa chạy đầy đủ; dùng contract `DES-API` và ghi blocker nếu API chưa sẵn; không mock DB backend.

- Ghi rõ lệnh đã chạy/chưa chạy, môi trường (PostgreSQL/Redis thật, schema/DB test riêng, không reset dữ liệu chung), kết quả thực tế; cập nhật trạng thái item + handoff; không tuyên bố QA Done/Closed thay QA/Owner.
- Không commit/push/PR nếu chưa có chỉ thị rõ ràng của người dùng/PM.

## 4. Lưu ý & giới hạn

- TASK-810 có thể chạy song song TASK-808/809 sau TASK-804; không sửa file backend/Core/ModuleRegistry; nếu cần thay đổi contract API ghi blocker cho PM/Architect.
- TASK-811 kế thừa code UI này (cùng thư mục `plugins/crm/web/**` nhưng tuần tự sau TASK-810); không viết trước màn giao dịch/AR/RMA/Ticket/Report/Settings của TASK-811.
- Không hardcode text/URL frontend; dùng i18n + `@ConfigProperty` backend link; giữ shared UI.
- Quy tắc chung: tenant `tenant_id` từ phiên đã xác thực + RLS fail-closed dưới `openerp_app`; không import internal module khác; API 4 khuôn mẫu + `code` UPPER_SNAKE_CASE + `ResponseKey` + DTO record + `@JsonProperty` snake_case; 100% i18n/Zero-Emoji; stable ID; không `.spec.ts`; test PostgreSQL/Redis thật; không sửa code/DB ngoài phạm vi.
- `REV-S14-002` là **PM Gate DES PASS có điều kiện**; independent reviewer **Pending**; điều kiện Gate phải được giữ trong handoff/QA/closure.

## 5. Lịch sử

| Phiên bản | Ngày | Owner | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-22 | `sdlc-pm` | Tạo item sau Owner confirmation 2026-12-22 + PM Gate DES `REV-S14-002`; xác định scope/dependency/output/kiểm chứng; **chưa dispatch Dev** | **Blocked — chờ TASK-804 (PM chưa dispatch Dev)** |
