# [BUG-794] Shared CSS `min-h-10` không reset ở `sm`: button footer/toolbar/input-group cao 40px trên desktop và hàng toggle 40px lệch baseline

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-794 / Bug UI/UX shared CSS (root cause của BUG-792/793) / Sprint 13 — follow-up 4 (2026-12-21) |
| Severity / trạng thái | **High** / **Verified — Done** (2026-12-21; QA retest 8.8 trên bundle follow-up 4C — xem §5; đã QA Verified) |
| Reporter / owner-agent | `sdlc-qa` (HANDOFF-S13-FOLLOWUP4-QA 0.1, retest 8.7); đề nghị `sdlc-developer` sửa shared CSS |
| AC / flow / mức | DES-UI-S13-004 §5.3 (C: action button ≤ control ±1px desktop) + §6.4 (D: footer/toggle/input-group button 32±1px desktop, toggle control row khớp sibling ±1px, mobile ≥40px) · **High** (toàn bộ toolbar/footer/form/input-group/toggle desktop; trực tiếp làm BUG-792 và BUG-793 fail) |
| Cập nhật / input version | 2026-12-21 / [TR-S13-001 8.7 §26](../08_testing/01_TR-S13-001_inventory_acceptance.md) · [HANDOFF-S13-FOLLOWUP4-QA](../07_items/00_HANDOFF-S13-FOLLOWUP4-QA.md) 0.1 · DES-UI-S13-004 0.1 |
| depends_on / blocks / parent | blocks `BUG-792`, `BUG-793`; parent: [FEAT-86](./FEAT-86_inventory_feedback_2026_12_19_rework5.md) |

## 1. Hiện tượng (đo thực tế trên bundle follow-up 4)

- **Root cause:** các wrapper dùng utility `[&_button]:min-h-10 … sm:[&_button]:h-8`. Ở desktop (`sm`), `min-height: 2.5rem` (40px, từ `min-h-10`) vẫn thắng `height: 2rem` (32px, từ `sm:h-8`) → mọi button con luôn cao **40px** thay vì 32px. Tương tự `sharp-toggle` dùng hàng `flex min-h-10 items-center gap-2 sm:h-8` (thiếu `sm:min-h-0`) → hàng control toggle cao 40px, toggle 32px bị căn giữa lệch baseline.
- **File gốc (working tree follow-up 4):**
  - `src/frontend/shared/components/drawer/drawer.component.html:58` — footer drawer `[&_button]:min-h-10 sm:[&_button]:h-8`.
  - `src/frontend/shared/components/filter-toolbar/filter-toolbar.component.html:11` — `[&_button]:min-h-10 max-sm:[&_button]:w-full sm:[&_button]:h-8`.
  - `src/frontend/shared/components/form-actions/form-actions.component.ts:28` — `[&_button]:min-h-10 sm:[&_button]:h-8`.
  - `src/frontend/shared/components/input-group/input-group.component.ts:22` — `[&_button]:min-h-10 sm:[&_button]:h-8`.
  - `src/frontend/shared/components/page-header/page-header.component.html:32` — `[&_button]:min-h-10 sm:[&_button]:h-8`.
  - `src/frontend/shared/components/sharp-toggle/sharp-toggle.component.html:32` — `flex min-h-10 items-center gap-2 sm:h-8`.
  - `plugins/catalog/web/src/app/features/catalog/catalog-admin.component.html:171` — button `catalog-admin-api` dùng `min-h-10` không có `sm:min-h-0` (cùng pattern).
- **Đo C (filter/toolbar):** 44/146 row test fail (23 row `1440×1000` + 23 row `840×700`, 390×844 = 0 fail) do action button `h=40` thay vì `32±1`; **27 button duy nhất trên 20 màn** (workflow 3 toolbar, form 2, attendance 5, document-template 7, organization 2, core-modules 1, office-erp/recent 2). Ví dụ: `workflow-screen-btn-3/4/6/22`, `form-screen-btn-3`, `attendance-screen-footer-btn-1/2`, `attendance-screen-btn-create-timesheet`, `attendance-screen-cols-btn-1/2/3`, `doctpl-*-btn-columns/refresh/add/new`, `organization-org-members-btn-1`, `organization-org-branch-access-btn-1`, `module-admin-refresh`, `office-erp-btn-columns`, `office-recent-btn-columns`.
- **Đo D (form/drawer):** **47/127 row** có button desktop cao 40 (footer `inventory-warehouse-drawer-save/close`, `inventory-sku-btn-*`, `inventory-lot-btn-hold`, `attendance-screen-footer-btn-1..16` request drawer 2 nút, `form-screen-btn-33/34`, `doctpl-batch-create-cancel/run`, `doctpl-outputs-drawer-close/download`, `catalog-*-drawer-btn-*`, `organization-*-drawer-btn-*`, `settings-roles-role-form-drawer-btn-*`, `module-admin-drawer-cancel/confirm`…); **13 row** toggle lệch `label-control delta = 24` (thay vì ~20) và `row top control spread 20/4` (warehouse create allow-negative/require-qc, stocktake threshold, attendance bulk select-all, form-builder tgl, doctpl settings-sod mask, batch-create duplex, office auto-save, catalog-type toggles, org-members/branch-access toggles, core-system notification toggle); **4 row** input-group `heightDelta=8` (warehouse map search: input 32 vs nút "Tìm vị trí" 40; SKU detail "Thêm đơn vị" 40 vs input 32; workflow builder "Tự sinh mã" 40 vs input 32).
- **Không lỗi ở mobile:** toàn bộ 38 row C và 45/49 row D tại `390×844` đạt (touch ≥40px); chỉ 4 row D fail vì lý do khác (`BUG-796`/`BUG-798`).

## 2. Kết quả mong đợi

- Desktop (`sm` trở lên): control, action button, footer button, nút trong `app-input-group` đều `h-8` (32±1px); hàng toggle `h-8` (32px) → toggle cùng baseline với sibling (delta ~20px, spread ≤1px).
- Mobile: giữ ≥40px (touch target).
- Sửa gợi ý: đổi các wrapper sang `max-sm:min-h-10 sm:min-h-0 sm:h-8` (hoặc `[&_button]:min-h-10 sm:[&_button]:min-h-0 sm:[&_button]:h-8`); `sharp-toggle` hàng control thành `min-h-10 sm:min-h-0 sm:h-8`; `catalog-admin-api` dùng `app-sharp-button` hoặc thêm `sm:min-h-8`.

## 3. Bước tái hiện & evidence

- Mở `/settings/apps/document-template` (1440×1000): đo `doctpl-templates-btn-columns` `getBoundingClientRect().height = 40` trong khi `doctpl-templates-filter-q` = 32 → toolbar lệch 8px.
- Mở `/settings/apps/inventory/warehouses?drawer=warehouse` (1440×1000): `inventory-warehouse-drawer-save/close` h=40; toggle `inventory-warehouse-drawer-input-allow-negative` label top 436.3 → control top 460.3 (delta 24, input kế bên delta 20); map search group `inventory-warehouse-map-input-search` h=32 vs `inventory-warehouse-map-btn-search` h=40 (`heightDelta=8`).
- Mở `/settings/apps/inventory/skus?drawer=sku&id=2231d362-041e-4e4c-9a56-1b75305f86dc` (1440×1000): UoM inputs h=32, nút `inventory-sku-drawer-btn-add-uom` ("Thêm đơn vị") h=40, cùng hàng (`topDelta=0`, `heightDelta=8`).
- Evidence: `08_testing/evidence/followup4-2026-12-21/data/filters-c.json` (44 row fail), `data/forms-d.json` (47 btn40 + 13 toggle + 4 input-group), `data/d-rerun.json`; ảnh `f03-forms-d/1440x1000/001-inv-warehouse-create.png`, `003-inv-sku-detail.png`, `f01-matrix-ab/1440x1000/20-document-template.png`, `f02-filters-c/1440x1000/036-doctpl-templates.png` (và ảnh theo filter-c scenes).

## 4. Dev xử lý 4C (2026-12-21) — Fixed — chờ QA retest

- **Root cause:** wrapper dùng `[&_button]:min-h-10 … sm:[&_button]:h-8` không reset `min-height` ở desktop (`min-h-10` thắng `sm:h-8`); `sharp-toggle` hàng control `min-h-10 sm:h-8` thiếu `sm:min-h-0`; raw button `catalog-admin-api` và view-mode `min-h-10` thiếu reset `sm`.
- **Đã sửa:** `src/frontend/shared/components/drawer/drawer.component.html:58`, `filter-toolbar/filter-toolbar.component.html:11`, `form-actions/form-actions.component.ts:28`, `input-group/input-group.component.ts:22`, `page-header/page-header.component.html:32` → `[&_button]:min-h-10 sm:[&_button]:min-h-0 sm:[&_button]:h-8`; `sharp-toggle/sharp-toggle.component.html:32` → `min-h-10 sm:min-h-0 sm:h-8` (button `h-10 w-10 sm:h-8 sm:w-8`); `plugins/catalog/web/src/app/features/catalog/catalog-admin.component.html` nút `catalog-admin-api` + view mode → `sm:min-h-0 sm:min-w-0 sm:h-8`; giữ nguyên ID/label/aria.
- **Tự kiểm bundle served (token `eb0ffb0ef2dfea89`):** desktop 1440×1000 action header `inventory-warehouse-btn-create`/`inventory-sku-btn-create`/`-stocktake-btn-create`/`-report-btn-export`/`-period-btn-close` = **32px**; columns/reset/refresh = 32px; drawer footer close/save = 32px; input-group `inventory-warehouse-map-input-search`/`-btn-search` cùng top 929.3 h32; `inventory-sku-drawer-input-uom-code`/`-uom-factor`/`-btn-add-uom` cùng top 451.3 h32; toggle `inventory-warehouse-drawer-input-allow-negative` 32px, label top 436.3 → control top 456.3 (delta 20, gap 4). Mobile 390×844 filter controls/toggle 40×40; overflow 0.
- **Kiểm chứng:** `npm run web:build` EXIT 0; `npm run i18n:check` EXIT 0; deploy web/backend EXIT 0; QA retest matrix C/D đề nghị chạy lại đầy đủ.

## 5. QA retest 8.8 (2026-12-21) — **Pass → Verified — Done**

- **Baseline:** branch `feat/sprint-13-rework4-inventory`, HEAD `bbd537719d81b50a68de4eb83bb8dd563f85c012` + working tree follow-up 3+4B+4C chưa commit (QA không sửa code/config/nginx/loader/DB; không commit/push); 4 container healthy; served `index.html` md5 `d901572470c90ed68f10cf0c4e6d9f5e`; token served == recompute 10 styles (mask trong evidence); 10/10 module `main.js` served==local; tenant `qa-s22-demo`; QA read-only 0 write. Chi tiết + ảnh: [TR-S13-001 8.8 §27](../08_testing/01_TR-S13-001_inventory_acceptance.md).
- **Đo thật (`docs/sprints/sprint_13_plugin_inventory/08_testing/evidence/followup4d-2026-12-21/data/filters-c.json`, `docs/sprints/sprint_13_plugin_inventory/08_testing/evidence/followup4d-2026-12-21/data/forms-d.json`):** shared CSS reset desktop 32px / mobile ≥40px hoạt động: C **146/146 Pass, 0 row button 40px**; D **btn40=0** (47 row trước đây 40px đã đạt 32±1), **toggle height 40px = 0**, input-group 0 lệch, footer drawer 32px. Mobile 390×844 giữ ≥40px (C 38/38 Pass; D touch ≥40; form-builder toggle mobile 17/17 button source-editor ≥40).
- **Residual (không thuộc root cause BUG-794):** 2 row `form-builder` 1440×1000/840×700 còn `row top control spread 20` do toggle wrapper không có label row (markup form-builder) → theo dõi ở [BUG-793](./BUG-793_form_drawer_layout_field_alignment.md) (Reopened 8.8 Fail).
- **Kết luận:** `BUG-794` **Pass → Verified — Done** (đóng); giữ lịch sử Reopened 8.7.
