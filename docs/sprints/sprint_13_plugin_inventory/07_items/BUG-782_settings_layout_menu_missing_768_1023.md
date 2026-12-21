# [BUG-782] Mất menu layout tổng (settings rail) ở viewport 768–1023px khi vào plugin kho

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-782 / Bug UI layout — Core `settings-layout` breakpoint / Sprint 13 — follow-up 2 (2026-12-21) |
| Severity / trạng thái | **High** / **Verified — Done** (QA retest browser thật Pass 2026-12-21 — TR 8.3 §22.4.2) |
| Reporter / owner-agent | Chủ dự án phản hồi trực tiếp 2026-12-21 (Edge DevTools dock phải ~840px CSS); PM tái hiện Playwright 2026-12-21 / `sdlc-developer` sửa; `sdlc-qa` retest |
| AC / flow / mức | Bất biến layout/menu theo `ui_ux_standards.md` §7/§8; hồi quy Rework 5 `TASK-775` (tab/nav phân tầng), flow `R5-F01`/`R5-F11` (settings/menu) · **High** (menu layout tổng biến mất trên dải 768–1023px, người dùng phải dùng nút "Menu" nhỏ thay rail) |
| Cập nhật / input version | 2026-12-21 / [TR-S13-001 **8.2**](../08_testing/01_TR-S13-001_inventory_acceptance.md) §21 · [HANDOFF-S13-FOLLOWUP2-DEV](./00_HANDOFF-S13-FOLLOWUP2-DEV.md) 0.1 · [TR-S13-001 **8.3 §22.4.2**](../08_testing/01_TR-S13-001_inventory_acceptance.md) (QA retest Pass 2026-12-21) · [HANDOFF-S13-FOLLOWUP2-QA](./00_HANDOFF-S13-FOLLOWUP2-QA.md) 0.1 |
| Input / baseline | Nhánh `feat/sprint-13-rework4-inventory`, HEAD `a68f7244` + working tree sạch; 4 container healthy (web mới md5 `dae0ab10…`); lỗi tái hiện trên bundle mới ở 768–1023px |
| depends / blocks / parent | parent: [FEAT-86](./FEAT-86_inventory_feedback_2026_12_19_rework5.md); blocks: QA retest `TASK-787` |

## 1. Vấn đề

Khi người dùng mở plugin Quản lý kho trên cửa sổ Edge ~1536×824 có DevTools dock phải (~696px), vùng CSS còn ~840px (< breakpoint `lg` 1024px). Ở mọi viewport CSS 768–1023px (vd `840×700`, `900×800`, `911×433`), `settings-layout` ẩn `<aside>` rail bằng `hidden lg:block`; chỉ còn thanh nút "Menu" nhỏ (`settings-mobile-nav-btn`) — người dùng thấy toàn bộ **menu layout tổng biến mất** khi vào plugin kho.

## 2. Kỳ vọng (Expected)

- Ở 768–1023px (`md` trở lên): `settings-layout` hiển thị rail/menu layout tổng như desktop (`settings-layout-nav-2` hoặc bar/drawer theo preference), dùng được, không tràn ngang; Role Matrix/settings screens ở 840px không vỡ layout.
- Dưới 768px: giữ nguyên off-canvas hiện hành (`?settingsNav=1` trên plugin route, `?nav=1` route settings thường), nút mở menu mobile; không trùng ID `settings-nav-mobile-*`, giữ dual-mode `390×844` `overflow=0`/touch `>=40px`.
- `?settingsNav=1`/`?nav=1`/platform `?platformNav=1` không hồi quy (BUG-767).

## 3. Thực tế (Actual) & nguyên nhân

- `src/frontend/web/src/app/features/settings/settings-layout.component.html`: aside `hidden lg:block`; `navTop`/`navDrawer` bar `hidden ... lg:block`; mobile toggle bar `lg:hidden`; wrapper `lg:flex-row`/`lg:flex-row-reverse`; aside border `lg:border-*`.
- `settings-layout.component.ts:122`: `railWidth()` trả `lg:w-12`/`lg:w-64`.
- Ở 768–1023px các class `lg:` khiến rail/bar/drawer ẩn hoàn toàn còn thanh mobile toggle hiện (`lg:hidden` đúng cho mobile nhưng dải 768–1023px bị coi như mobile trong khi không đủ hẹp để dùng off-canvas thay thế). Ở 1440×1000/1920×950 rail OK nên QA cũ không bắt được.

## 4. Bước tái hiện

1. Đăng nhập `qa4-v1@example.com` (V1) trên Web local; đặt viewport CSS `840×700` (hoặc `900×800`, `911×433`).
2. Mở `/settings/apps/inventory/warehouses` (hoặc `/settings/roles`).
3. Quan sát: `<aside>` `settings-layout-nav-2` bị ẩn (`display:none`); chỉ còn nút `settings-mobile-nav-btn`; menu layout tổng không hiển thị.

## 5. Đề xuất xử lý & tiêu chí retest

- Chuyển breakpoint hiển thị rail/menu layout tổng từ `lg` (1024px) xuống `md` (768px) đồng bộ: aside, navTop bar, navDrawer button, mobile toggle bar (`md:hidden`), wrapper `md:flex-row`/`md:flex-row-reverse`, aside border, `railWidth()` `md:w-12`/`md:w-64`; cân nhắc `platform-layout` cùng mẫu (`md:flex-row`/`md:block`/`md:w-56`) nếu hợp lý và không phá platform/mobile.
- Không phá dual-mode <768px, không trùng ID, không `.spec.ts`, không emoji, giữ i18n/stable ID.
- Retest: `840×700`, `900×800`: rail/menu layout tổng hiện đủ, dùng được, không tràn ngang; `390×844`: giữ off-canvas + 1 menu mobile, `overflow=0`, touch `>=40px`; `1440×1000`: không hồi quy; Role Matrix và màn settings khác ở 840px không vỡ; 0 `console.error`.

## 6. Triển khai Developer

**Người thực hiện / ngày:** `sdlc-developer` / 2026-12-21. **Baseline:** nhánh `feat/sprint-13-rework4-inventory`, HEAD `a68f7244` + working tree follow-up 2 chưa commit (không commit/push).

### 6.1 Nguyên nhân

- `src/frontend/web/src/app/features/settings/settings-layout.component.html` dùng breakpoint `lg` (1024px) cho `<aside>` (`hidden lg:block`), thanh `navTop`/`navDrawer` (`hidden ... lg:block`), thanh toggle mobile (`lg:hidden`), wrapper (`lg:flex-row`/`lg:flex-row-reverse`), viền aside (`lg:border-b-0`, `lg:border-s`/`lg:border-e`).
- `src/frontend/web/src/app/features/settings/settings-layout.component.ts` `railWidth()` trả `lg:w-12`/`lg:w-64`.
- Ở 768–1023px (`md` nhưng < `lg`): rail/bar/drawer bị ẩn, chỉ còn nút "Menu" nhỏ (`settings-mobile-nav-btn`); người dùng mất menu layout tổng khi vào plugin kho.

### 6.2 Thay đổi

| File | Thay đổi |
| :--- | :--- |
| `src/frontend/web/src/app/features/settings/settings-layout.component.html` | Chuyển đồng bộ breakpoint hiển thị rail/menu layout tổng `lg:` → `md:` (768px): toggle mobile `md:hidden`; thanh `navTop` `hidden md:block`; nút `navDrawer` `hidden md:block`; wrapper `md:flex-row`/`md:flex-row-reverse`; aside `hidden md:block md:shrink-0 border-b md:border-b-0` và viền `md:border-s`/`md:border-e`. Giữ nguyên ID (`settings-mobile-nav-btn`, `settings-layout-nav-1/2/3`, `settings-layout-nav-mobile`, `settings-nav-mobile-*`), route-driven state `?settingsNav=1`/`?nav=1`, drawer mobile. |
| `src/frontend/web/src/app/features/settings/settings-layout.component.ts` | `railWidth()` đổi `lg:w-12`/`lg:w-64` → `md:w-12`/`md:w-64` (48px/256px từ 768px). Không đổi logic menu/quyền/state. |
| `src/frontend/web/src/app/features/platform/platform-layout.component.html` + `.ts` | **Không đổi (giữ `lg`)** — rà soát: `platform-topbar.component.html` (ngoài write scope) gắn nút menu `platform-mobile-nav-btn` với `lg:hidden`; nếu đổi aside sang `md` thì 768–1023px sẽ hiện đồng thời rail + nút menu trùng chức năng. Platform hiện vẫn có nút menu mở drawer `?platformNav=1`/`?nav=1` nên không mất menu; giữ nguyên tránh hồi quy BUG-767. |
| `plugins/inventory/web/src/app/components/inventory-data-view.component.html`, `plugins/inventory/web/src/app/screens/inventory-list-screen.component.html`, `plugins/inventory/web/src/styles.css` | Thêm class `inventory-dv-toolbar`/`inventory-dv-breadcrumb`/`inventory-dv-subtitle`/`inventory-warehouse-context` và rule chiều cao thấp (xem [BUG-783](./BUG-783_inventory_table_footer_clipped_low_viewport.md)) để 768–1023px + viewport thấp khi rail hiện không tràn ngang/vỡ bố cục. |

Không thêm thư viện, không `.spec.ts`, không inline template, không emoji, không selector `#id` CSS, không đổi backend/API/DB/migration; không thêm key i18n (giữ parity `vi/en`).

### 6.3 Kiểm chứng thật

| Lệnh / kiểm tra | Kết quả | Bằng chứng |
| :--- | :--- | :--- |
| `npm run web:build` | **EXIT 0** (280s, log `done in 278.4s`, 10 module bundles merged). Cảnh báo sẵn có: bundle initial budget vượt ngưỡng (web + office-webapp) và Node `DEP0190` từ `scripts/build-web-sme.mjs`; 0 lỗi compile. | `.tmp/s13-followup2-dev-web-build.log`, `.tmp/s13-followup2-dev-web-build.exit` |
| Compiled core CSS/JS | `styles-XF4QTTT5.css` chứa `md\:w-64`, `md\:w-12`, `md\:flex-row`, `md\:flex-row-reverse`, `md\:hidden`, `md\:block`, `md\:border-b-0`, `md\:border-s`, `md\:border-e`, `md\:shrink-0`; **0** `lg\:w-64`; chunk `chunk-XTlCYkuA.js` chứa `settings-layout-nav-2` + `md:flex-row`/`md:hidden`/`md:w-64`. | kiểm tra Node trong phiên |
| Static diff | 0 `.spec.ts` mới; 0 inline template; 0 emoji; 0 selector `#id` CSS mới; `npm run i18n:check` **EXIT 0** (`vi` 100%, các locale khác thiếu sẵn có ngoài phạm vi). | `git diff`, `.tmp/s13-followup2-dev-i18n-check.log` |
| Playwright self-check (local dist qua static proxy :8090) | `840×700`, `768×700`, `900×800`, `1023×700`: `aside` hiển thị (256px; bản thu gọn 48px), `settings-layout-nav-2` hiển thị, `settings-mobile-nav-btn` ẩn, `overflowX=0`, 0 ID trùng, 0 `console.error`; preference `top`/`right`/`drawer` tại 840×700: `top` hiện thanh `settings-layout-nav-1`, `right` đặt rail 256px bên phải (main 584px, footer trọn), `drawer` hiện nút `settings-menu-drawer-btn` và bấm mở panel 448×700; `/settings/roles` và `/settings/modules` tại 840×700 không tràn ngang (main 584px). | `.tmp/s13-followup2-dev-verify-localcheck.json`, `.tmp/s13-followup2-dev-layouts-check.mjs` (output phiên), ảnh `.tmp/s13-followup2-dev-verify-shots/` |
| Playwright self-check mobile | `390×844`: aside ẩn, nút `settings-mobile-nav-btn` hiện; bấm mở `?settingsNav=1` (`settings-mobile-nav-panel` hiển thị, 1 section nav visible), 0 ID trùng, `overflowX=0`, 0 touch <40px, 0 `console.error`; `/settings/roles` mở `?nav=1`. | `.tmp/s13-followup2-dev-verify-localcheck.json` |
| Rebuild/redeploy chỉ `web` | `docker compose build web` **EXIT 0** (319s); `docker compose up -d --no-deps web` **EXIT 0** (6s, chỉ recreate `openerp-web`; không đụng postgres/redis/backend). Sau redeploy: đủ 4 container healthy (`openerp-web`, `openerp-backend`, `openerp-postgres-primary`, `openerp-redis`), `GET http://localhost:8080/healthz` = 200. | `.tmp/s13-followup2-dev-docker-build-web.log`/`.result`/`.exit`, `.tmp/s13-followup2-dev-docker-up-web.log`/`.exit` |
| Đối chiếu bundle served vs local | `modules/inventory/main.js` md5 served `50c430849673d6f8ccb5cc9fa7444a83` = local (1,166,863 bytes); `index.html` `18ef4ad910ccfa3fe48a42fb832b7ce5` = local; core `styles-XF4QTTT5.css` `38f84f45d0b6d77e2f3857d91308f176` = local; settings chunk `chunk-XTlCYkuA.js` `4dbff4bc84587c250666508662633f0b` = local (`settings-layout-nav-2` + `md:flex-row`/`md:flex-row-reverse`/`md:hidden`/`md:block`/`md:w-64`, 0 `lg:w-64`); `chunk-BkaVDcRF.js` `9a2a464021524c8a29ca159e2f661521` = local, còn `hostAttrs: [block, w-full, min-w-0]` cho `app-pagination`; served core CSS chứa `md:w-64/w-12/flex-row/flex-row-reverse/hidden/block/border-b-0/border-s/border-e/shrink-0`, 0 `lg:w-64`. | `.tmp/s13-followup2-dev-served-compare.json` |
| Playwright self-check trên bundle served (`localhost:8080`) | 25 case, 0 case lỗi, 0 `console.error`/`pageerror`, `overflowX=0`, 0 ID trùng: `840×700`/`768×700`/`900×800`/`1023×700` rail 256px + `settings-layout-nav-2` hiện, nút mobile ẩn, footer trọn; `top`/`drawer`/collapsed (48px) đúng preference; `390×844` off-canvas `?settingsNav=1` mở đúng, touchUnder 0 trên màn inventory; `/settings/roles` mở `?nav=1`. Lưu ý: nút Edit/Delete inline 15px trong danh sách role ở `/settings/roles` mobile là tồn tại sẵn ngoài scope `settings-layout`. | `.tmp/s13-followup2-dev-verify-served.json`, ảnh `.tmp/s13-followup2-dev-verify-shots/served-*` |

### 6.4 Giới hạn / rủi ro

- Chưa chạy bộ browser retest chính thức của QA; kết quả trên là self-check Developer trên bundle build local/container mới, chờ `sdlc-qa` retest (`TASK-787`).
- `platform-layout` giữ `lg` có chủ đích (đồng bộ `platform-topbar` `lg:hidden`); không nằm trong lỗi báo cáo và không đổi hành vi `?platformNav=1`/`?nav=1`.
- `app-section-nav` (shared) vẫn dùng `lg:min-h-8` nên mục rail ở 768–1023px cao 40px (touch-friendly) thay vì 32px; không vỡ layout, không đổi shared ngoài write scope.

## 7. Lịch sử / retest

| Phiên bản | Ngày | Người cập nhật | Trạng thái | Nội dung |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-21 | `sdlc-pm` | **To Do** | Cấp ID theo phản hồi trực tiếp Chủ dự án 2026-12-21; chẩn đoán breakpoint `lg` trong `settings-layout` (tái hiện 768–1023px); giao `sdlc-developer` (`HANDOFF-S13-FOLLOWUP2-DEV` 0.1) |
| 0.2 | 2026-12-21 | `sdlc-developer` | **Fixed — chờ QA retest** | Chuyển đồng bộ `lg` → `md` cho rail/navTop/navDrawer/toggle/wrapper/aside border + `railWidth()`; giữ nguyên ID/state `?settingsNav=1`/`?nav=1`; platform giữ `lg` (đồng bộ topbar); `web:build` EXIT 0 (280s); `docker compose build web` EXIT 0 (319s) + `up -d --no-deps web` EXIT 0, 4 container healthy, `/healthz` 200; served `modules/inventory/main.js` md5 `50c430849673d6f8ccb5cc9fa7444a83` = local, core settings chunk `chunk-XTlCYkuA.js` md5 `4dbff4bc84587c250666508662633f0b` = local, core CSS `styles-XF4QTTT5.css` md5 `38f84f45d0b6d77e2f3857d91308f176` = local; Playwright self-check served 25 case 0 lỗi xác nhận rail hiện tại 768–1023px, mobile 390×844 off-canvas không hồi quy, 0 tràn ngang/0 ID trùng/0 lỗi console; chờ QA retest `TASK-787` |
| 1.0 | 2026-12-21 | `sdlc-qa` | **Verified — Done** | Retest follow-up 2 theo [TR-S13-001 **8.3 §22**](../08_testing/01_TR-S13-001_inventory_acceptance.md) (§22.4.2, ảnh §22.9.1): QA browser thật Dual-Mode trên bundle served md5 `0cea61c5…` == local — Pass; evidence mới 100% `08_testing/evidence/followup2-2026-12-21/`; không sửa code; xem §9. |

## 8. Kết quả QA retest (2026-12-21 — follow-up 2) — **Pass → Verified — Done**

- **Thời điểm/baseline:** 2026-12-21, branch `feat/sprint-13-rework4-inventory`, HEAD `a68f7244` + working tree fix gói 1+2 chưa commit; 4 container healthy; tenant `qa-s22-demo`; md5 served==local inventory `main.js` `0cea61c562eddf13f273eb983ee01fad`; không reset DB/Redis/volume; QA không sửa code.
- **Nguồn:** [TR-S13-001 **8.3 §22**](../08_testing/01_TR-S13-001_inventory_acceptance.md) — §22.4.2 (kết quả retest từng bug) và §22.9.1 (ảnh nhúng đầy đủ); evidence `08_testing/evidence/followup2-2026-12-21/` (149 ảnh mới 100%).
- **Expected:** giữ nguyên kỳ vọng §2 của bug này.
- **Actual:** Rail/menu layout tổng hiện đủ trong toàn dải lỗi: 768×700 (aside 256px, main 512px), 840×700 (256/584), 900×800 (256/644), 1440×1000 (256/1184): `settings-layout-nav-2` hiển thị, nhóm "Quản lý kho" + mục con (Danh mục kho, Hàng hóa lưu kho, Tồn kho…) hiển thị, nút mobile/drawer ẩn, overflow 0, 0 ID trùng, 0 console.error. Luồng menu 840×700: mở nhóm → Danh mục kho → drawer kho (panel 560×569, x=268); menu → SKU; `/settings/roles` (Role Matrix) + `/settings/modules` tại 840×700 không vỡ. Mobile 390×844: off-canvas giữ nguyên — đóng mặc định, mở `?settingsNav=1` thấy nhóm + mục con, điều hướng SKU panel đóng, `/settings/roles` mở `?nav=1`; touch <40 = 0 (plugin 53 touch, page 71 touch).
- **Kết luận:** **Pass → Verified — Done** (High); QA không sửa code; không tự ký thay PM/khách hàng.

![BUG-782 — 840×700 — rail + menu layout tổng hiện đủ tại Danh mục kho — ../08_testing/evidence/followup2-2026-12-21/f01-layout-menu/840x700/01-rail-layout-inventory-warehouses.png](../08_testing/evidence/followup2-2026-12-21/f01-layout-menu/840x700/01-rail-layout-inventory-warehouses.png)

*Hình 782.1 — 840×700 — rail + menu layout tổng hiện đủ tại Danh mục kho.*

![BUG-782 — 840×700 — điều hướng menu layout tổng → Quản lý kho → Danh mục kho — ../08_testing/evidence/followup2-2026-12-21/f01-layout-menu/840x700/02-menu-inventory-warehouses-list.png](../08_testing/evidence/followup2-2026-12-21/f01-layout-menu/840x700/02-menu-inventory-warehouses-list.png)

*Hình 782.2 — 840×700 — điều hướng menu layout tổng → Quản lý kho → Danh mục kho.*

![BUG-782 — 840×700 — mở drawer chi tiết kho từ menu — ../08_testing/evidence/followup2-2026-12-21/f01-layout-menu/840x700/03-menu-inventory-warehouse-drawer-open.png](../08_testing/evidence/followup2-2026-12-21/f01-layout-menu/840x700/03-menu-inventory-warehouse-drawer-open.png)

*Hình 782.3 — 840×700 — mở drawer chi tiết kho từ menu.*

![BUG-782 — 840×700 — Role Matrix không vỡ, không tràn ngang — ../08_testing/evidence/followup2-2026-12-21/f01-layout-menu/840x700/04-settings-roles-role-matrix.png](../08_testing/evidence/followup2-2026-12-21/f01-layout-menu/840x700/04-settings-roles-role-matrix.png)

*Hình 782.4 — 840×700 — Role Matrix không vỡ, không tràn ngang.*

![BUG-782 — 900×800 — rail + menu layout tổng hiện đủ — ../08_testing/evidence/followup2-2026-12-21/f01-layout-menu/900x800/01-rail-layout-inventory-warehouses.png](../08_testing/evidence/followup2-2026-12-21/f01-layout-menu/900x800/01-rail-layout-inventory-warehouses.png)

*Hình 782.5 — 900×800 — rail + menu layout tổng hiện đủ.*

![BUG-782 — 390×844 — mobile off-canvas `?settingsNav=1` giữ nguyên — ../08_testing/evidence/followup2-2026-12-21/f01-layout-menu/390x844/02-mobile-offcanvas-open-settings-nav.png](../08_testing/evidence/followup2-2026-12-21/f01-layout-menu/390x844/02-mobile-offcanvas-open-settings-nav.png)

*Hình 782.6 — 390×844 — mobile off-canvas `?settingsNav=1` giữ nguyên.*

- **Tham chiếu đầy đủ:** [TR-S13-001 **8.3 §22**](../08_testing/01_TR-S13-001_inventory_acceptance.md) (toàn bộ viewport, số đếm request, ảnh 149 mới); bug không còn mở.
- **Bổ sung 8.4 (2026-12-21, QA — chạy lại + chụp lại ảnh trên bundle cuối):** baseline bundle cuối `modules/inventory/main.js` md5 `e402d8f6950677a31ccc25fa029ea2f7` (served == local), 4 container healthy, 6/6 login 200; bug **giữ Verified — Done** (0 hồi quy). F01 chạy lại trên bundle cuối: 14 Pass / 0 Fail; rail 256px + `settings-layout-nav-2` hiện tại 768×700/840×700/900×800/1440×1000; Role Matrix/settings 840×700 và mobile off-canvas Pass (0 hồi quy). Toàn bộ 157 ảnh evidence follow-up 2 ngày 2026-12-21 được chụp lại mới 100% trên bundle cuối (thay 12 ảnh trùng md5 evidence cũ bằng trạng thái UI hợp lệ khác biệt; **cross-dir md5 overlap = 0**; 157 PNG / 142 md5 duy nhất); xem [TR-S13-001 **8.4 §22**](../08_testing/01_TR-S13-001_inventory_acceptance.md) (đã cập nhật/chụp lại) + §23 (addendum retest `BUG-786` + chụp lại ảnh).

- **Bổ sung 8.5 (2026-12-21, QA — regression trên bundle cuối):** baseline bundle cuối `index.html` `ba0f7cc00b2a60848536811d73e9e02b`, `workflow/main.js` `05a8d322…`, `form/main.js` `f6166014…`, `inventory/main.js` `e402d8f6…` (served==local), 4 container healthy, 6/6 login 200; bug **giữ Verified — Done** (0 hồi quy). Trên bundle cuối: matrix core + inventory tại 840×700 (rail 256px + settings 5 màn core Pass, 0 overflow/clip; inventory 14 route 0 clip/overflow); 0 console/pageerror/write; ảnh f08 12–16 (module desktop/mobile); xem [TR-S13-001 **8.5 §24**](../08_testing/01_TR-S13-001_inventory_acceptance.md) (§24.6 regression, §22.9.8 22 ảnh f08) + [TR-S13-001 **8.5 §22.9**](../08_testing/01_TR-S13-001_inventory_acceptance.md).
