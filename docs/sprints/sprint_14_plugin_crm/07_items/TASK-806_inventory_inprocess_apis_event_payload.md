# [TASK-806] Inventory in-process APIs — InventoryAvailabilityApi, InventoryReservationApi, InventoryVoucherApi & payload event inventory.voucher.posted (additive) (Sprint 14 — `FEAT-88`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `TASK-806` / Task triển khai (Bước 07) / Sprint 14 — `sprint_14_plugin_crm` |
| Severity / trạng thái | **High** / **To Do — Ready sau TASK-804 (PM chưa dispatch Dev)** |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-qa` (kiểm sau handoff) / PM Gate DoD; independent reviewer **Pending** |
| Ngày / input version | 2026-12-22 / `READ-S14-001` 2.1; `CONF-S14-001` 3.0; `SOL-S14-001` 1.1; `ADR-S14-001` 1.1; `ADR-S14-002` 1.1; `DES-ARCH/DB/API/UI-S14-001` 1.1; `TRACE-S14-001` 1.1; `REV-S14-002` 1.0 (PM Gate DES PASS có điều kiện); baseline code `origin/develop` `2df114d8` (chưa gồm tài liệu Sprint 14; chốt commit sau khi PR #178/#179 merge) |
| depends_on / blocks | depends_on: `TASK-804` · blocks: `TASK-808`, `TASK-809`, `TASK-812`, `TASK-813` · parent: [`FEAT-88`](./FEAT-88_crm_module_11_inprocess.md) |
| Write scope (dự kiến) | Chỉ các đường dẫn dưới đây + cập nhật chính file item này và handoff/bằng chứng Dev theo quy định; **không** sửa ngoài scope, không sửa migration cũ, không `.spec.ts`, không H2/mock DB |

## 1. Mục tiêu & phạm vi

Bổ sung contract in-process còn thiếu ở module `inventory` đúng `ADR-S14-002` 1.1: `InventoryAvailabilityApi` (phân trang `PageResult`, không fix `size=100`), `InventoryReservationApi` (reserve/release cùng JTA/hỗ trợ rollback), `InventoryVoucherApi.createReturnIn`; mở rộng additive payload event `inventory.voucher.posted` (giữ key cũ, thêm `voucher_type`, `voucher_id`, `reference_type`, `reference_id`, `reference_code`, lines) để CRM phân biệt `DELIVERY_OUT`/`RETURN_IN`; fail-closed module tắt; test PostgreSQL/Redis thật. Không import ngược CRM; không đổi REST/DB hiện hữu ngoài additive được duyệt.

**Nguồn & hợp đồng:** [CONF-S14-001 3.0](../04_confirmation/01_CONF-S14-001_sprint_14_scope_and_ac.md) (AC `AC-02, AC-07, AC-09, AC-10, AC-11, AC-14, AC-25, AC-26`), [DES-ARCH/DB/API/UI](../06_designs/01_TRACE-S14-001_crm_traceability.md) 1.1, [REV-S14-002](../09_review/02_REV-S14-002_design_gate.md) 1.0, `AGENTS.md` + rule hiện hành; docs-only hiện tại, **chưa dispatch Dev** (chờ chỉ thị triển khai).

**Write scope đường dẫn cụ thể:**

- `plugins/inventory/src/main/java/com/vn9melody/openerp/plugins/inventory/api/** (thêm interface + DTO record `InventoryAvailabilityApi`, `InventoryReservationApi`, `InventoryVoucherApi`)`
- `plugins/inventory/src/main/java/com/vn9melody/openerp/plugins/inventory/service/ReservationService.java (bổ sung/điều chỉnh transaction `MANDATORY`/caller transaction theo ADR-002, không phá luồng hiện hữu)`
- `plugins/inventory/src/main/java/com/vn9melody/openerp/plugins/inventory/service/InventoryOutboxPublisher.java (payload additive; giữ key cũ)`
- `plugins/inventory/src/main/java/com/vn9melody/openerp/plugins/inventory/service/** (adapter/implementation API mới nếu cần; không đổi behavior 10 module cũ ngoài additive)`
- `plugins/inventory/src/test/java/** (test contract mới + regression inventory hiện hữu)`
- `docs/sprints/sprint_14_plugin_crm/07_items/TASK-806_inventory_inprocess_apis_event_payload.md`

## 2. Deliverables / Output cần bàn giao

- 3 interface công bố trong `inventory.api` với DTO record định kiểu, transaction/JTA semantics rõ, idempotency key, `ModuleStatusPort` fail-closed 403 `MODULE_DISABLED_FOR_TENANT`; `PageResult` dùng `pageThrough` (không đọc trang 1/fix size).
- Payload `inventory.voucher.posted` additive có `voucher_type` (`DELIVERY_OUT`/`RETURN_IN`...), `voucher_id`, `reference_type`, `reference_id`, `reference_code`, `lines[]` (sku/base_qty/uom...) và giữ nguyên key cũ; test cả event cũ/consumer hiện hữu không vỡ.
- Test tích hợp PostgreSQL/Redis thật: reserve cùng JTA rollback khi thiếu hàng; release; createReturnIn; module disabled; idempotency; payload event.
- Regression inventory hiện hữu pass; ghi rõ lệnh/kết quả/handoff; cập nhật item file.

## 3. Cách kiểm chứng & điều kiện hoàn thành (DoD task)

- `mvn -f plugins/pom.xml -pl inventory test` (hoặc lệnh tương ứng) trên PostgreSQL & Redis thật; ghi DB/Redis test riêng, không reset dữ liệu chung.
- Kiểm transaction: gọi reserve trong transaction CRM giả lập (hoặc test tích hợp) khi thiếu hàng → rollback toàn bộ, không tăng Pending Exposure; cancel release; `RETURN_IN` tạo phiếu nháp theo hợp đồng.
- Kiểm event payload thật từ `InventoryOutboxPublisher` có đủ key mới + key cũ; consumer/test cũ pass; không log PII/payload.
- Kiểm kiến trúc: `plugins/inventory` không import bất kỳ class CRM nào; không REST nội bộ; `ModulStatusPort` fail-closed; không H2.

- Ghi rõ lệnh đã chạy/chưa chạy, môi trường (PostgreSQL/Redis thật, schema/DB test riêng, không reset dữ liệu chung), kết quả thực tế; cập nhật trạng thái item + handoff; không tuyên bố QA Done/Closed thay QA/Owner.
- Không commit/push/PR nếu chưa có chỉ thị rõ ràng của người dùng/PM.

## 4. Lưu ý & giới hạn

- Không tự ý đổi contract/REST/Permission hiện hữu của `inventory`; chỉ additive trong package `api/` và payload event theo `ADR-S14-002`.
- Nếu phát hiện contract `ADR-S14-002` chưa đủ chi tiết, ghi blocker/đề xuất cho PM/Architect thay vì bịa symbol; không chờ CRM code.
- TASK-806 có thể chạy song song TASK-805/807 sau TASK-804; không sửa file của TASK-807.
- Quy tắc chung: tenant `tenant_id` từ phiên đã xác thực + RLS fail-closed dưới `openerp_app`; không import internal module khác; API 4 khuôn mẫu + `code` UPPER_SNAKE_CASE + `ResponseKey` + DTO record + `@JsonProperty` snake_case; 100% i18n/Zero-Emoji; stable ID; không `.spec.ts`; test PostgreSQL/Redis thật; không sửa code/DB ngoài phạm vi.
- `REV-S14-002` là **PM Gate DES PASS có điều kiện**; independent reviewer **Pending**; điều kiện Gate phải được giữ trong handoff/QA/closure.

## 5. Lịch sử

| Phiên bản | Ngày | Owner | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-22 | `sdlc-pm` | Tạo item sau Owner confirmation 2026-12-22 + PM Gate DES `REV-S14-002`; xác định scope/dependency/output/kiểm chứng; **chưa dispatch Dev** | **To Do — Ready sau TASK-804 (PM chưa dispatch Dev)** |
