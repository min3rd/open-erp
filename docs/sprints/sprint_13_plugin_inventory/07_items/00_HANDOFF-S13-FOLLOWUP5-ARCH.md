# [HANDOFF-S13-FOLLOWUP5-ARCH] Work order PM → `sdlc-architect` — Thiết kế Context Continuity & Minimal Actions (FEAT-87, Owner-directed 2026-12-21)

| Trường | Giá trị |
| :--- | :--- |
| ID / phiên bản / trạng thái | HANDOFF-S13-FOLLOWUP5-ARCH / 0.1 / **Issued — Ready for `sdlc-architect`** |
| Ngày / owner / người giao | 2026-12-21 / `sdlc-pm` → `sdlc-architect` |
| Input hiện hành | [ANL-S13-010](../02_analysis/10_ANL-S13-010_context_continuity_minimal_actions.md) 0.1 · [CONF-S13-006](../04_confirmation/06_CONF-S13-006_context_continuity_minimal_actions_scope_and_ac.md) 0.1 · [FEAT-87](./FEAT-87_context_continuity_minimal_actions.md) 0.1 · [HANDOFF-S13-FOLLOWUP5-BA](./00_HANDOFF-S13-FOLLOWUP5-BA.md) · baseline HEAD `bbd537719d81b50a68de4eb83bb8dd563f85c012` + follow-up 3/4 working tree (không sửa code/UI đang phát triển) |
| depends_on / blocks | depends: BA documents (ANL-S13-010/CONF-S13-006/FEAT-87 đã xong) · blocks: Dev follow-up 5 (`HANDOFF-S13-FOLLOWUP5-DEV`); chỉ docs/rules/design, không sửa code/TR/TP/evidence/BUG files/reading guide/guides/logs/`agent_qa.md` |

## 1. Mục tiêu

Chuyển [CONF-S13-006](../04_confirmation/06_CONF-S13-006_context_continuity_minimal_actions_scope_and_ac.md) / [ANL-S13-010](../02_analysis/10_ANL-S13-010_context_continuity_minimal_actions.md) thành thiết kế triển khai được cho **FEAT-87 Context Continuity & Minimal Actions** (tối giản thao tác lặp toàn hệ thống; ưu tiên inventory P0; quick wins P1 nếu khả thi), **không đổi API/DB/DTO/backend** trừ khi thật cần (localStorage scoped tenant+user là đủ cho ngữ cảnh UI; server preference/API/DB ngoài scope/P2). Phải trả lời/chốt các câu hỏi mở BA `Q-F87-*`, đặc biệt URL-first, ALL/forget, whitelist smart defaults, branch scope fallback, priority P1.

## 2. Việc phải làm (docs/rules/design only)

- Tạo tài liệu thiết kế (ví dụ `06_designs/ui/05_DES-UI-S13-005_context_continuity_minimal_actions.md` hoặc `05_solutions/...` + ID phù hợp; giữ DES-UI-S13-004 và lịch sử): contract kỹ thuật chi tiết:
  - **Working context store** dùng chung `@shared`/inventory: key localStorage scope `tenant_id + user_id` (không lưu token/PII/nghiệp vụ nhạy cảm), schema/version + whitelist field, fallback khi storage lỗi/bị chặn; URL precedence cao nhất (`?warehouse=CODE` thắng bộ nhớ; deep link B không nháy A; dùng `replaceUrl` khi hydrate); "Tất cả kho" lưu tường minh; nút xóa/quên ngữ cảnh; validation kho tồn tại + quyền (`warehouse:read`/scope) trước khi áp, fallback sạch khi backend trả `INV_WAREHOUSE_FORBIDDEN` (xóa key, về ALL/chọn, retry tối đa 1 lần, không hiện lỗi forbidden do bộ nhớ); màn không lọc kho chỉ chip, không âm thầm lọc.
  - **Inventory P0 (`AC-S13-006-01..06`):** KEEP_WAREHOUSE_SCREENS mở rộng/xử lý context xuyên 14 màn + rời module/settings/org quay lại/F5/logout-login; context picker + chip + clear; smart defaults form tạo mới (kho, loại phiếu nhập/xuất, kho đích chuyển, loại/bin mode kho, đơn vị cơ bản, chi nhánh theo kho, ngày hôm nay thống nhất; whitelist an toàn, không lưu số lượng/giá/lý do/serial/lô/reference); "Tạo phiếu mới cùng kho" sau lưu/ghi sổ; quick actions chi tiết kho (Nhập/Xuất/Kiểm kê/Xem tồn theo quyền); dòng tồn/SKU/lô → phiếu/stock card giữ SKU+kho (sửa lỗi dòng SKU thẻ kho mất kho); home quick/scan dùng context; giữ filter/sort/page sau drawer/save; stable ID/URL contract/i18n/Zero-Emoji; không nới authorization server.
  - **P1 quick wins:** chốt phạm vi thực tế làm được trong đợt (attendance/catalog/document-template/employee + core settings modules/sample-records; hoặc ghi rõ phần chuyển backlog P2) theo BA `AC-S13-006-07..08`; ưu tiên thứ tự, không phá route-driven state/URL/ID/QA script; nếu module cần schema khác nêu rõ.
  - **QA đo được:** kịch bản E2E kho A (chọn 1 lần → nhập kho → lưu/ghi sổ → Tổng quan/Danh mục/Xuất kho/Tồn kho → quay lại Nhập kho → F5 → logout-login cùng trình duyệt vẫn giữ A), "Tạo phiếu mới cùng kho", "Tất cả kho", deep link `?warehouse=B` thắng, user/tenant khác không lộ context, tài khoản không quyền kho A không tự áp, URL/F5/Back/Forward đúng; before/after số click/selection; shared controls.
- Cập nhật `.agents/rules/ui_ux_standards.md` thêm mục **Context Continuity & Minimal Actions** (ngữ cảnh làm việc nhớ đúng tenant/user, URL-first, hiển thị rõ ngữ cảnh + cách xóa, cấm bắt chọn lại cùng ngữ cảnh, form tạo mới prefill ngữ cảnh hợp lệ, không lưu dữ liệu nhạy cảm) và nếu cần `agent_ba.md`/`documentation_standards.md`. Không sửa `agent_qa.md` (QA/PM phối hợp sau; ghi đề xuất checklist).
- Ghi rõ quyết định cho từng `Q-F87-*`; nêu rõ API/DB impact = **không đổi** (nếu có đề xuất khác phải ghi rõ ngoài scope/P2); rủi ro, limitation, migration/backward compat dữ liệu localStorage, test/QA script ảnh hưởng.
- Chạy `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory docs/06_user_guides/sprint_13_inventory_user_guide.md`; ghi kết quả; không commit/push; không sửa file ngoài docs/rules/design (không sửa FEAT/CONF/ANL/reading guide/guides/logs/TR/TP/evidence/code).

## 3. Output bàn giao

- File thiết kế đã tạo + rule cập nhật; contract chốt cho Dev (context store/helper, key localStorage, flow inventory P0, P1 scope, fallback/validation, stable ID/URL), ma trận AC→giải pháp→kiểm chứng, quyết định `Q-F87-*`, rủi ro/limitation, check-docs result. Báo PM ngắn gọn để phát work order Dev follow-up 5.
