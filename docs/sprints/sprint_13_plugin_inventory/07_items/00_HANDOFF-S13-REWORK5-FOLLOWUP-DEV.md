# [HANDOFF-S13-REWORK5-FOLLOWUP-DEV] Work order PM → `sdlc-developer`: sửa `BUG-781` footer bảng inventory dồn trái (`app-pagination` host width)

| Trường | Giá trị |
| :--- | :--- |
| ID / scope / phiên bản | HANDOFF-S13-REWORK5-FOLLOWUP-DEV / Sprint 13 — follow-up 2026-12-21 / **0.1** |
| Trạng thái tài liệu / handoff | Draft (PM lập) / **Issued — Ready for `sdlc-developer`** |
| Ngày giao / người giao / người nhận | 2026-12-21 / `sdlc-pm` / `sdlc-developer`; kết quả báo PM (`TASK-785`, `REV-S13-007`) |
| Nguồn quyết định | Phản hồi trực tiếp Chủ dự án 2026-12-21 (phiên chính): *"phần footer trong bảng bố cục chưa đúng, đang bị đẩy hết sang trái"*; chẩn đoán CSS + ảnh QA 8.1 đối chứng; Owner-directed cho phép commit/push/PR theo `TASK-786` |
| Input bắt buộc đọc | [BUG-781](./BUG-781_table_footer_pagination_left_clustered.md) 0.1 · [TR-S13-001 8.1 §19](../08_testing/01_TR-S13-001_inventory_acceptance.md) · [ui_ux_standards.md](../../../../.agents/rules/ui_ux_standards.md) §7.2, §8 · [agent_developer.md](../../../../.agents/rules/agent_developer.md) · [HANDOFF-S13-REWORK5-FIX1-WEB](./00_HANDOFF-S13-REWORK5-FIX1-WEB.md) (ngữ cảnh footer FIX1) |
| Baseline kỹ thuật | Nhánh `feat/sprint-13-rework4-inventory`, HEAD `486e18f52bc802a9e2686e60ba436b4854bab4f0` + working tree Rework 5 + FIX1 + follow-up **chưa commit**; Docker Desktop **STOPPED** (localhost:8080/8088 không phản hồi) → chỉ build/static verification, không browser smoke; `src/frontend/web/node_modules` và `e2e/node_modules` có sẵn |

## 1. Mục tiêu / AC

- Sửa `BUG-781` (Medium): footer bảng inventory phải dàn trái–phải như Core module-admin; không hồi quy consumer `app-pagination` khác.
- AC:
  - `PaginationComponent` có host class `block w-full min-w-0` (hoặc giải pháp tương đương tối thiểu) để `<app-pagination>` luôn full-width kể cả trong flex wrapper.
  - Wrapper footer inventory (`inventory-data-view.component.html`) bỏ `flex flex-wrap items-center` thừa, giữ class `inventory-data-view-footer` (safe-area CSS) + `w-full min-w-0`.
  - Không thêm thư viện, không `.spec.ts`, không sửa selector `#id` trong CSS, giữ i18n/Zero-Emoji/stable ID.
  - Kiểm tra các consumer khác (`catalog`, `document-template`, `attendance`, `settings/module-admin`, `platform/*`, `sample-records`, `mobile/roles`) không bị ảnh hưởng tiêu cực về layout (đọc markup/class; nếu cần chỉ sửa trong write scope, nêu rõ consumer nào cần QA xác nhận lại).

## 2. Phạm vi / giới hạn (write scope)

Chỉ được sửa:
- `src/frontend/shared/components/pagination/pagination.component.ts` (và `pagination.component.html` nếu thật cần)
- `plugins/inventory/web/src/app/components/inventory-data-view.component.html`
- `docs/sprints/sprint_13_plugin_inventory/07_items/BUG-781_table_footer_pagination_left_clustered.md` (mục §7, §8)
- `docs/sprints/sprint_13_plugin_inventory/07_items/00_HANDOFF-S13-REWORK5-FOLLOWUP-DEV.md` (§5 phản hồi)

Không sửa: TR/TP/evidence/rules/template/reading guide/REV/guide, backend, migration, API, DB, item khác; không reset/dừng container/DB/Redis/volume; không `git commit`/`git push`; không tạo file tạm ngoài `.tmp/` (ignored).

## 3. Cách kiểm chứng / môi trường / điều kiện hoàn thành

- Chạy thật tối thiểu:
  - `npm run inventory:ui:build` → ghi EXIT code, lỗi cảnh báo nếu có (log `.tmp/...`, không commit).
  - `npm run web:build` → ghi EXIT code, kích thước/md5 `modules/inventory/main.js` nếu có.
  - Static nhanh: xác nhận 0 `.spec.ts` mới, 0 emoji, 0 inline template, 0 selector `#id` CSS mới; grep class host `block w-full min-w-0` xuất hiện trong bundle output nếu kiểm được.
- Docker STOPPED → ghi trung thực **browser smoke/retest: Blocked/Not Run do môi trường**, không tuyên bố Verified/Done; QA sẽ ghi trạng thái tương ứng trong TR 8.2.
- Cập nhật `BUG-781` §7 (nguyên nhân/sửa/file/kiểm chứng/lệnh+EXIT) + §8 trạng thái `Fixed — chờ QA retest (browser Blocked môi trường)`; ghi §5 handoff Accepted + kết quả; báo lại PM tóm tắt file đã sửa, lệnh/EXIT, giới hạn.

## 4. Output bàn giao

- Code đã sửa đúng write scope; `BUG-781` cập nhật đầy đủ; §5 handoff ghi phản hồi; báo cáo PM ngắn gọn có thể kiểm chứng.

## 5. Phản hồi người nhận

| Người nhận | Ngày | Accepted/Returned | Lý do/hành động |
| :--- | :--- | :--- | :--- |
| `sdlc-developer` | 2026-12-21 | Accepted — đã bàn giao | Đã sửa `BUG-781` trong write scope: `src/frontend/shared/components/pagination/pagination.component.ts` thêm `host: { class: 'block w-full min-w-0' }`; `plugins/inventory/web/src/app/components/inventory-data-view.component.html` đổi wrapper footer thành `class="inventory-data-view-footer w-full min-w-0"`; rà 7 nhóm consumer (`settings/modules`, `platform/*`, `sample-records`, `catalog`, `catalog-item-detail-drawer`, `document-template`, `attendance`, mobile `roles`) không xung đột. Kiểm chứng thật: `npm run inventory:ui:build` EXIT 0 (130s, log `.tmp/s13-followup-dev-inventory-ui-build.log`); `npm run web:build` EXIT 0 (215s, log `.tmp/s13-followup-dev-web-build.log`, marker `.tmp/s13-followup-dev-web-build.exit`); bundle `modules/inventory/main.js` 1,166,760 B md5 `dae0ab1081c9ed0f18ca31590a01799f`, web app bundle có `hostAttrs:[block,w-full,min-w-0]`; static 0 `.spec.ts`/inline template/emoji/`#id` CSS mới. Browser smoke/retest **Blocked/Not Run do môi trường Docker STOPPED**; chờ QA retest. Không commit/push, không sửa file ngoài write scope. Chi tiết tại [BUG-781](./BUG-781_table_footer_pagination_left_clustered.md) §7–§8. |
