# [TASK-809] CRM backend commercial/AR/service — Sales Order/Credit/Inventory, Contract/AR/Aging, RMA variants, Ticket/SLA/CSAT, Reports, Document/Email & outbox handlers (Sprint 14 — `FEAT-88`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `TASK-809` / Task triển khai (Bước 07) / Sprint 14 — `sprint_14_plugin_crm` |
| Severity / trạng thái | **High** / **Blocked — chờ TASK-808 (PM chưa dispatch Dev)** |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-qa` (kiểm sau handoff) / PM Gate DoD; independent reviewer **Pending** |
| Ngày / input version | 2026-12-22 / `READ-S14-001` 2.1; `CONF-S14-001` 3.0; `SOL-S14-001` 1.1; `ADR-S14-001` 1.1; `ADR-S14-002` 1.1; `DES-ARCH/DB/API/UI-S14-001` 1.1; `TRACE-S14-001` 1.1; `REV-S14-002` 1.0 (PM Gate DES PASS có điều kiện); baseline code `origin/develop` `2df114d8` (chưa gồm tài liệu Sprint 14; chốt commit sau khi PR #178/#179 merge) |
| depends_on / blocks | depends_on: `TASK-808` · blocks: `TASK-812`, `TASK-813` · parent: [`FEAT-88`](./FEAT-88_crm_module_11_inprocess.md) |
| Write scope (dự kiến) | Chỉ các đường dẫn dưới đây + cập nhật chính file item này và handoff/bằng chứng Dev theo quy định; **không** sửa ngoài scope, không sửa migration cũ, không `.spec.ts`, không H2/mock DB |

## 1. Mục tiêu & phạm vi

Hoàn tất backend CRM cho các nhóm giao dịch: Sales Order/Credit concurrency/Confirm/Cancel/Pre-order Backup; Contract & Payment Milestones/Receipts/Allocation/AR Ledger/Aging; RMA 3 hình thức/restocking fee/RETURN_IN settlement; Ticket SLA/CSAT; Reports; Document output/email integration; outbox handlers (`inventory.voucher.posted`, `workflow.instance.completed`, `doctpl.email.sent`, `doctpl.output.issued`) & idempotency; toàn bộ test backend integration trên PostgreSQL/Redis thật.

**Nguồn & hợp đồng:** [CONF-S14-001 3.0](../04_confirmation/01_CONF-S14-001_sprint_14_scope_and_ac.md) (AC `AC-02, AC-09..AC-15, AC-17, AC-18, AC-20, AC-21, AC-23, AC-25..AC-27, AC-28, AC-33`), [DES-ARCH/DB/API/UI](../06_designs/01_TRACE-S14-001_crm_traceability.md) 1.1, [REV-S14-002](../09_review/02_REV-S14-002_design_gate.md) 1.0, `AGENTS.md` + rule hiện hành; docs-only hiện tại, **chưa dispatch Dev** (chờ chỉ thị triển khai).

**Write scope đường dẫn cụ thể:**

- `plugins/crm/src/main/java/com/vn9melody/openerp/plugins/crm/dto/** (nhóm F–P & các phần liên quan)`
- `plugins/crm/src/main/java/com/vn9melody/openerp/plugins/crm/service/** (Sales Order/Credit/Reservation, Contract/AR/Receipt, RMA/Settlement, Ticket/SLA/CSAT, Report, Document/Email, outbox handlers; nếu cần bổ sung repository/entity từ TASK-808 ghi rõ)`
- `plugins/crm/src/main/java/com/vn9melody/openerp/plugins/crm/resource/** (nhóm F–P: Sales Orders, Contracts, Receivables/Payments, RMA, Tickets/CSAT, Reports, Documents/Emails; các subresource customer360 orders/debt/tickets/activities nếu chưa có)`
- `plugins/crm/src/test/java/com/vn9melody/openerp/plugins/crm/** (CrmSalesOrderApiIntegrationTest, CrmCreditConcurrencyIntegrationTest, CrmContractArApiIntegrationTest, CrmRmaApiIntegrationTest, CrmTicketApiIntegrationTest, CrmDocumentApiIntegrationTest, CrmReportApiIntegrationTest, CrmOutboxIdempotencyIntegrationTest, CrmApiContractIntegrationTest đầy đủ)`
- `docs/sprints/sprint_14_plugin_crm/07_items/TASK-809_crm_backend_sales_ar_rma_ticket_reports.md`

## 2. Deliverables / Output cần bàn giao

- Sales Order: credit lock `SELECT FOR UPDATE` `crm_credit_snapshots`; reserve in-process cùng JTA; thiếu hàng rollback + 422 `CRM_ORDER_INSUFFICIENT_STOCK`; Pre-order/Backorder Q5 không reserve/không Pending Exposure; cancel release khi `delivered_qty=0`, chặn hủy khi đã giao; event handling `DELIVERY_OUT` idempotent.
- Contract/AR: milestones, receipt/allocation, append-only ledger, aging 5 rổ, reversal workflow; không sửa/xóa ledger.
- RMA: cap trả, 3 method `CREDIT_NOTE`/`REFUND`/`EXCHANGE`, restocking_fee/accepted_return_amount, `RETURN_IN` event mới settle, exchange sinh SO giao bù; state machine đúng; không giảm nợ trước kho nhận.
- Ticket/SLA/CSAT: pause `WAITING_CUSTOMER`, warning 75/100 qua notification, close → CSAT, tenant tắt CSAT không gửi/không chặn đóng, audit correction; Reports phễu/doanh số/AR/CSAT/SLA; Document/Email qua doctpl API/outbox; module disabled fail-closed.
- Toàn bộ test endpoint/subresource/negative/concurrency/idempotency/outbox trên PostgreSQL & Redis thật; không 500; evidence + cập nhật item.

## 3. Cách kiểm chứng & điều kiện hoàn thành (DoD task)

- Chạy toàn bộ test backend CRM (mới + TASK-808) trên PostgreSQL & Redis thật với dữ liệu seeded/migrated; ghi lệnh/kết quả/DB test riêng; không H2/mock DB.
- Test 5 request xác nhận SO đồng thời cùng account còn 1 slot → đúng 1 thành công/credit override, 0 vượt trần, kiểm `crm_credit_snapshots`.
- Test RMA `RETURN_IN` event thật/mô phỏng outbox đúng contract TASK-806; không ghi giảm nợ trước event; exchange sinh SO giao bù; restocking fee.
- Test `CrmApiContractIntegrationTest`: mọi endpoint list/detail/subresource 200 đúng 4 khuôn mẫu, enum/filter invalid 400, 401/403 scope/module disabled, 404/409/422 đúng, không 500; JSON snake_case khớp UI.
- Test outbox/idempotency: rollback không event; event_id trùng không double ledger; email event ghi timeline; module tắt fail-closed; regression 10 module cũ không đổi.

- Ghi rõ lệnh đã chạy/chưa chạy, môi trường (PostgreSQL/Redis thật, schema/DB test riêng, không reset dữ liệu chung), kết quả thực tế; cập nhật trạng thái item + handoff; không tuyên bố QA Done/Closed thay QA/Owner.
- Không commit/push/PR nếu chưa có chỉ thị rõ ràng của người dùng/PM.

## 4. Lưu ý & giới hạn

- Làm sau TASK-808; không sửa file `resource/service` của nhóm A–E/Settings/Forms ngoài phần bổ sung cần thiết và ghi rõ; nếu cần sửa file TASK-808 phải phối hợp PM để tránh 2 writer.
- Không tự tạo REST hoặc giao thức/hàng đợi nội bộ; chỉ gọi API CDI/outbox đã có ở TASK-806/807; không đọc bảng inventory.
- Không tạo/sửa TR/evidence QA; chỉ handoff Dev ở `00_HANDOFF-S14-DEV.md` (TASK-812).
- Quy tắc chung: tenant `tenant_id` từ phiên đã xác thực + RLS fail-closed dưới `openerp_app`; không import internal module khác; API 4 khuôn mẫu + `code` UPPER_SNAKE_CASE + `ResponseKey` + DTO record + `@JsonProperty` snake_case; 100% i18n/Zero-Emoji; stable ID; không `.spec.ts`; test PostgreSQL/Redis thật; không sửa code/DB ngoài phạm vi.
- `REV-S14-002` là **PM Gate DES PASS có điều kiện**; independent reviewer **Pending**; điều kiện Gate phải được giữ trong handoff/QA/closure.

## 5. Lịch sử

| Phiên bản | Ngày | Owner | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-22 | `sdlc-pm` | Tạo item sau Owner confirmation 2026-12-22 + PM Gate DES `REV-S14-002`; xác định scope/dependency/output/kiểm chứng; **chưa dispatch Dev** | **Blocked — chờ TASK-808 (PM chưa dispatch Dev)** |
