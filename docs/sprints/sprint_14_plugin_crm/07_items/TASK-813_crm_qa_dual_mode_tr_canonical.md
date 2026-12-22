# [TASK-813] QA Dual-Mode E2E, 1 TR canonical TR-S14-001, evidence mới 100%/cross-dir md5 0, regression & defect verification (Sprint 14 — `FEAT-88`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `TASK-813` / Task triển khai (Bước 07) / Sprint 14 — `sprint_14_plugin_crm` |
| Severity / trạng thái | **High** / **Blocked — chờ Dev handoff TASK-812 (PM chưa dispatch QA)** |
| Owner/agent / reviewer | `sdlc-qa` / `sdlc-qa` (kiểm sau handoff) / PM Gate DoD; independent reviewer **Pending** |
| Ngày / input version | 2026-12-22 / `READ-S14-001` 2.1; `CONF-S14-001` 3.0; `SOL-S14-001` 1.1; `ADR-S14-001` 1.1; `ADR-S14-002` 1.1; `DES-ARCH/DB/API/UI-S14-001` 1.1; `TRACE-S14-001` 1.1; `REV-S14-002` 1.0 (PM Gate DES PASS có điều kiện); baseline code `origin/develop` `2df114d8` (chưa gồm tài liệu Sprint 14; chốt commit sau khi PR #178/#179 merge) |
| depends_on / blocks | depends_on: `TASK-812` · blocks: — · parent: [`FEAT-88`](./FEAT-88_crm_module_11_inprocess.md) |
| Write scope (dự kiến) | Chỉ các đường dẫn dưới đây + cập nhật chính file item này và handoff/bằng chứng Dev theo quy định; **không** sửa ngoài scope, không sửa migration cũ, không `.spec.ts`, không H2/mock DB |

## 1. Mục tiêu & phạm vi

Thực thi QA theo `TP-S14-001` 1.0 sau khi Dev handoff: chạy/kiểm backend test suite PostgreSQL/Redis thật (CRM + regression 10 module), API contract, module lifecycle/toggle, roles/data scope, Referral/EC-13, 10 luồng nghiệp vụ end-to-end trên browser thật Desktop + Mobile Ionic, static cache/served==local (11/11), viewport matrix, Context Continuity, table/context menu/stable ID/i18n/Zero-Emoji; tạo/ cập nhật **một TR canonical duy nhất** `08_testing/01_TR-S14-001_crm_module_acceptance.md` với ảnh nghiệm thu mới 100% nhúng trong TR, `## 0 Tài khoản test và dữ liệu test`, bug files `BUG-810..820` nếu có; không Pass cho Not Run/Blocked; không sign-off nếu còn Critical/High.

**Nguồn & hợp đồng:** [CONF-S14-001 3.0](../04_confirmation/01_CONF-S14-001_sprint_14_scope_and_ac.md) (AC `AC-01..AC-34`), [DES-ARCH/DB/API/UI](../06_designs/01_TRACE-S14-001_crm_traceability.md) 1.1, [REV-S14-002](../09_review/02_REV-S14-002_design_gate.md) 1.0, `AGENTS.md` + rule hiện hành; docs-only hiện tại, **chưa dispatch Dev** (chờ chỉ thị triển khai).

**Write scope đường dẫn cụ thể:**

- `docs/sprints/sprint_14_plugin_crm/08_testing/01_TP-S14-001_crm_module_test_plan.md (cập nhật kế hoạch nếu thực tế khác, giữ lịch sử)`
- `docs/sprints/sprint_14_plugin_crm/08_testing/01_TR-S14-001_crm_module_acceptance.md (tạo mới — **TR canonical duy nhất**; mọi retest cập nhật cùng file + version/lịch sử)`
- `docs/sprints/sprint_14_plugin_crm/08_testing/evidence/** (ảnh mới 100% mỗi build/lượt, cross-dir md5 overlap 0, nhúng ảnh vào TR; không sửa evidence cũ)`
- `docs/sprints/sprint_14_plugin_crm/07_items/BUG-810..820_*.md (chỉ tạo khi QA phát hiện defect thật; giữ reservation)`
- `docs/sprints/sprint_14_plugin_crm/07_items/TASK-813_crm_qa_dual_mode_tr_canonical.md`

## 2. Deliverables / Output cần bàn giao

- `TR-S14-001` canonical duy nhất: metadata version/ngày/baseline build/commit; `## 0 Tài khoản test và dữ liệu test` (tenant/tài khoản/role/nguồn credential không ghi token/mật khẩu; fixture/cách seed lại); kết quả từng AC-01..AC-34, flow E2E actual/expected, viewport matrix, backend/API/static cache/regression; ảnh mới 100% nhúng trong TR; lịch sử nếu retest.
- Báo cáo bug riêng `BUG-810..820` (nếu có) kèm severity/evidence; retest cập nhật cùng TR; kết luận Pass/Fail/Blocked trung thực; không Pass cho Not Run/Blocked; không ký thay Owner/khách hàng.
- Chứng minh pre-flight served==local 11/11 module/header/md5/build-token; evidence fresh+warm/persistent+old-cache; regression bug đã Verified + matrix 10 module cũ/core settings; `check-docs` EXIT 0; 0 Critical/High mở mới đủ điều kiện Pass.
- Cập nhật TP + item TASK-813; chuyển kết quả/limitations cho PM làm Gate DoD/closure (không tự đóng Sprint/FEAT).

## 3. Cách kiểm chứng & điều kiện hoàn thành (DoD task)

- Chạy backend suite CRM + regression trên PostgreSQL & Redis thật (không H2/mock DB); kiểm API 4 khuôn mẫu/subresource/filter enum 200-400/401-403/404/409-422/không 500; module toggle 403; roles/data scope 9 vai trò; Referral/EC-13.
- QA Dual-Mode browser thật: viewport `1440×1000`, `1366×768`, `840×700`, `840×560`, `911×433`, `390×844`; 0 console.error, overflow 0, touch ≥40px; E2E 10 flow + Referral + Tenant config + role/auditor; không test rời rạc.
- Pre-flight: local dist == served (md5 index/module main.js/styles token, header cache-control, 11/11 module `main.js`, 404 module không SPA fallback); fresh + warm + old-cache; evidence mới 100% mỗi build/lượt, cross-dir md5 0; nhúng ảnh trong TR.
- Regression bug Verified liên quan + 10 module cũ/core settings/platform modules; ghi rõ Not Run/Blocked lý do; `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_14_plugin_crm docs/project_management` EXIT 0.

- Ghi rõ lệnh đã chạy/chưa chạy, môi trường (PostgreSQL/Redis thật, schema/DB test riêng, không reset dữ liệu chung), kết quả thực tế; cập nhật trạng thái item + handoff; không tuyên bố QA Done/Closed thay QA/Owner.
- Không commit/push/PR nếu chưa có chỉ thị rõ ràng của người dùng/PM.

## 4. Lưu ý & giới hạn

- Chỉ bắt đầu sau khi TASK-812 có handoff Dev đầy đủ và baseline build/commit rõ; PM sẽ giao work order QA khi có chỉ thị triển khai.
- **Tuyệt đối không** tạo TR thứ hai; không tách ảnh nghiệm thu ra ngoài TR; không sửa evidence cũ; không viết `.spec.ts`; không dùng H2/mock DB; không tự sửa code/DB/rule ngoài scope QA.
- PM ghi `REV-S14-002` là Gate DES PASS có điều kiện; QA Pass không đồng nghĩa Owner acceptance/Closed; FEAT-88 chỉ Done sau QA Pass + 0 Critical/High + Owner acceptance + PR merge theo quy trình.
- Quy tắc chung: tenant `tenant_id` từ phiên đã xác thực + RLS fail-closed dưới `openerp_app`; không import internal module khác; API 4 khuôn mẫu + `code` UPPER_SNAKE_CASE + `ResponseKey` + DTO record + `@JsonProperty` snake_case; 100% i18n/Zero-Emoji; stable ID; không `.spec.ts`; test PostgreSQL/Redis thật; không sửa code/DB ngoài phạm vi.
- `REV-S14-002` là **PM Gate DES PASS có điều kiện**; independent reviewer **Pending**; điều kiện Gate phải được giữ trong handoff/QA/closure.

## 5. Lịch sử

| Phiên bản | Ngày | Owner | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-22 | `sdlc-pm` | Tạo item sau Owner confirmation 2026-12-22 + PM Gate DES `REV-S14-002`; xác định scope/dependency/output/kiểm chứng; **chưa dispatch Dev** | **Blocked — chờ Dev handoff TASK-812 (PM chưa dispatch QA)** |
