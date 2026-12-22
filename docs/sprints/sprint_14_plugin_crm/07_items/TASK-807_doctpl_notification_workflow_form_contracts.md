# [TASK-807] In-process contracts — document-template CDI/email event, in-app-notification consumer, workflow 8 definition keys, form definition API (Sprint 14 — `FEAT-88`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `TASK-807` / Task triển khai (Bước 07) / Sprint 14 — `sprint_14_plugin_crm` |
| Severity / trạng thái | **High** / **To Do — Ready sau TASK-804 (PM chưa dispatch Dev)** |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-qa` (kiểm sau handoff) / PM Gate DoD; independent reviewer **Pending** |
| Ngày / input version | 2026-12-22 / `READ-S14-001` 2.1; `CONF-S14-001` 3.0; `SOL-S14-001` 1.1; `ADR-S14-001` 1.1; `ADR-S14-002` 1.1; `DES-ARCH/DB/API/UI-S14-001` 1.1; `TRACE-S14-001` 1.1; `REV-S14-002` 1.0 (PM Gate DES PASS có điều kiện); baseline code `origin/develop` `2df114d8` (chưa gồm tài liệu Sprint 14; chốt commit sau khi PR #178/#179 merge) |
| depends_on / blocks | depends_on: `TASK-804` · blocks: `TASK-808`, `TASK-809`, `TASK-812`, `TASK-813` · parent: [`FEAT-88`](./FEAT-88_crm_module_11_inprocess.md) |
| Write scope (dự kiến) | Chỉ các đường dẫn dưới đây + cập nhật chính file item này và handoff/bằng chứng Dev theo quy định; **không** sửa ngoài scope, không sửa migration cũ, không `.spec.ts`, không H2/mock DB |

## 1. Mục tiêu & phạm vi

Triển khai các contract in-process còn thiếu theo `ADR-S14-002` 1.1: `document-template` CDI `DocumentOutputApi`/`DocumentEmailApi` + publish outbox `doctpl.email.sent` & `doctpl.output.issued`; `in-app-notification` consumer các event CRM idempotent; `workflow` 8 definition key CRM (`crm.discount_approval`, `crm.credit_override`, `crm.rma_approval`, `crm.contract_approval`, `crm.payment_reversal`, `crm.customer_merge`, `crm.credit_limit_change`, `crm.owner_reassign`) + map `workflow.instance.completed`; `form` bổ sung `FormDefinitionQueryApi` (resolve 3 tầng) và xác nhận `FormResponseQueryPort`; test PostgreSQL/Redis thật + regression 4 module; không import internal CRM.

**Nguồn & hợp đồng:** [CONF-S14-001 3.0](../04_confirmation/01_CONF-S14-001_sprint_14_scope_and_ac.md) (AC `AC-02, AC-12, AC-15, AC-22, AC-23, AC-27, AC-28`), [DES-ARCH/DB/API/UI](../06_designs/01_TRACE-S14-001_crm_traceability.md) 1.1, [REV-S14-002](../09_review/02_REV-S14-002_design_gate.md) 1.0, `AGENTS.md` + rule hiện hành; docs-only hiện tại, **chưa dispatch Dev** (chờ chỉ thị triển khai).

**Write scope đường dẫn cụ thể:**

- `plugins/document-template/src/main/java/com/vn9melody/openerp/plugins/doctpl/api/** (hoặc package `api/` hiện hữu) + service/adapter cho `DocumentOutputApi`, `DocumentEmailApi`, publish `doctpl.email.sent`, `doctpl.output.issued``
- `plugins/document-template/src/test/java/**`
- `plugins/in-app-notification/src/main/java/com/vn9melody/openerp/plugins/notification/** (consumer event CRM idempotent; không đổi consumer hiện hữu)`
- `plugins/in-app-notification/src/test/java/**`
- `plugins/workflow/src/main/java/** (constants/seed definition key CRM nếu thuộc module; map callback event; không đổi workflow engine hiện hữu)`
- `plugins/workflow/src/test/java/**`
- `plugins/form/src/main/java/** (`FormDefinitionQueryApi` CDI nếu chưa có; xác nhận `FormResponseQueryPort`)`
- `plugins/form/src/test/java/**`
- `docs/sprints/sprint_14_plugin_crm/07_items/TASK-807_doctpl_notification_workflow_form_contracts.md`

## 2. Deliverables / Output cần bàn giao

- document-template: CDI render/email API công bố (record DTO, không lộ entity), fail-closed module tắt, idempotency; publish outbox `doctpl.email.sent` + `doctpl.output.issued` qua `ModuleEventPublisher` trong transaction/outbox Core; test render/email event.
- in-app-notification: consumer map các event `crm.lead.sla_warning/breached`, `crm.contract.renewal_due`, `crm.receivable.overdue`, `crm.ticket.sla_warning/breached`, `crm.csat.requested` (và event liên quan) idempotent theo `event_id`; test.
- workflow: 8 definition key CRM và mapping `workflow.instance.completed` (outcome/status/error) sẵn sàng cho CRM; test mở/duyệt/callback; thiếu definition → lỗi chuẩn rõ (CRM map 409 `CRM_WORKFLOW_DEFINITION_MISSING`).
- form: `FormDefinitionQueryApi` resolve system→tenant→branch + system locked fields + form version; test 3 tầng; không tự dựng form engine trong CRM.
- Bằng chứng test 4 module trên PostgreSQL/Redis thật + regression module hiện hữu; cập nhật item file.

## 3. Cách kiểm chứng & điều kiện hoàn thành (DoD task)

- Chạy test từng module `document-template`, `in-app-notification`, `workflow`, `form` trên PostgreSQL & Redis thật (không H2); ghi lệnh/kết quả.
- Kiểm publish `doctpl.email.sent` thực sự có row `module_outbox_events` sau commit; rollback không để event; consumer idempotent `event_id`.
- Kiểm 8 definition key tồn tại/seed theo tenant nếu cần; workflow callback map đúng; form resolve 3 tầng đúng thứ tự Branch→Tenant→System.
- Kiểm module disabled fail-closed, không import internal module khác, không REST nội bộ; regression module hiện hữu pass.

- Ghi rõ lệnh đã chạy/chưa chạy, môi trường (PostgreSQL/Redis thật, schema/DB test riêng, không reset dữ liệu chung), kết quả thực tế; cập nhật trạng thái item + handoff; không tuyên bố QA Done/Closed thay QA/Owner.
- Không commit/push/PR nếu chưa có chỉ thị rõ ràng của người dùng/PM.

## 4. Lưu ý & giới hạn

- Không đổi contract/REST/permission hiện hữu ngoài additive; không sửa DB migration (nếu cần cột mới phải báo PM/Architect, tránh DDL runtime).
- Nếu `workflow` definition key cần seed DB, làm idempotent trong phạm vi cho phép và ghi rõ; không sửa V12.x cũ.
- TASK-807 có thể chạy song song TASK-805/806 sau TASK-804; không sửa file của TASK-806.
- Quy tắc chung: tenant `tenant_id` từ phiên đã xác thực + RLS fail-closed dưới `openerp_app`; không import internal module khác; API 4 khuôn mẫu + `code` UPPER_SNAKE_CASE + `ResponseKey` + DTO record + `@JsonProperty` snake_case; 100% i18n/Zero-Emoji; stable ID; không `.spec.ts`; test PostgreSQL/Redis thật; không sửa code/DB ngoài phạm vi.
- `REV-S14-002` là **PM Gate DES PASS có điều kiện**; independent reviewer **Pending**; điều kiện Gate phải được giữ trong handoff/QA/closure.

## 5. Lịch sử

| Phiên bản | Ngày | Owner | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-22 | `sdlc-pm` | Tạo item sau Owner confirmation 2026-12-22 + PM Gate DES `REV-S14-002`; xác định scope/dependency/output/kiểm chứng; **chưa dispatch Dev** | **To Do — Ready sau TASK-804 (PM chưa dispatch Dev)** |
