# [HANDOFF-S13-FOLLOWUP2-DEV] Work order PM → `sdlc-developer`: sửa `BUG-782` (mất menu layout 768–1023px) + `BUG-783` (footer bảng bị cắt viewport thấp), rebuild/redeploy web

| Trường | Giá trị |
| :--- | :--- |
| ID / scope / phiên bản | HANDOFF-S13-FOLLOWUP2-DEV / Sprint 13 — follow-up 2 (2026-12-21) / **0.1** |
| Trạng thái tài liệu / handoff | Draft (PM lập) / **Issued — Ready for `sdlc-developer`** |
| Ngày giao / người giao / người nhận | 2026-12-21 / `sdlc-pm` / `sdlc-developer`; kết quả báo PM (`TASK-788`), QA retest `TASK-787` |
| Nguồn quyết định | Phản hồi trực tiếp Chủ dự án 2026-12-21 (phiên chính): *"lỗi vào plugin quản lý kho phát mất menu layout tổng luôn???? table thì bị che luôn footer. sao càng làm càng lỗi vậy, fix rồi commit và push đi"* (Owner-directed); PM đã tái hiện Playwright (viewports 768–1023px và chiều cao thấp) |
| Input bắt buộc đọc | [BUG-782](./BUG-782_settings_layout_menu_missing_768_1023.md) 0.1 · [BUG-783](./BUG-783_inventory_table_footer_clipped_low_viewport.md) 0.1 · [BUG-781](./BUG-781_table_footer_pagination_left_clustered.md) · [TR-S13-001 8.2](../08_testing/01_TR-S13-001_inventory_acceptance.md) §21 · [ui_ux_standards.md](../../../../.agents/rules/ui_ux_standards.md) §7.2/§8 · [agent_developer.md](../../../../.agents/rules/agent_developer.md) |
| Baseline kỹ thuật | Nhánh `feat/sprint-13-rework4-inventory`, HEAD `a68f7244` + working tree sạch; Docker Desktop ĐANG CHẠY, 4 container healthy: `openerp-web` :8080 (bundle cũ md5 inventory `dae0ab1081c9ed0f18ca31590a01799f`), `openerp-backend` :8088, `openerp-postgres-primary` :5432, `openerp-redis` :6379; tenant `qa-s22-demo` dữ liệu QA giữ nguyên (KHÔNG reset/xóa volume/DB/Redis) |

## 1. Mục tiêu / AC

- **`BUG-782` (High):** ở viewport CSS 768–1023px (vd `840×700`, `900×800`, `911×433`), `settings-layout` phải hiển thị **menu layout tổng** dạng rail/bar/drawer theo preference (không chỉ còn nút "Menu" nhỏ); dưới 768px giữ nguyên off-canvas hiện hành (`?settingsNav=1` trên plugin route, `?nav=1` settings thường, platform `?platformNav=1`).
  - Nguyên nhân: `src/frontend/web/src/app/features/settings/settings-layout.component.html` dùng `lg:` cho aside (`hidden lg:block`), `navTop`/`navDrawer` bar (`hidden ... lg:block`), mobile toggle bar (`lg:hidden`), wrapper (`lg:flex-row`/`lg:flex-row-reverse`), aside border; `settings-layout.component.ts` `railWidth()` dùng `lg:w-12`/`lg:w-64`.
  - Hướng sửa: chuyển đồng bộ các breakpoint hiển thị rail/menu layout từ `lg` (1024px) → `md` (768px) (aside `hidden md:block md:shrink-0 ... md:border-*`, navTop/navDrawer bar `hidden ... md:block`, mobile toggle bar `md:hidden`, wrapper `md:flex-row`/`md:flex-row-reverse`, `railWidth()` `md:w-12`/`md:w-64`); cân nhắc `src/frontend/web/src/app/features/platform/platform-layout.component.html` cùng mẫu (`md:flex-row`/`md:block`/`md:w-56`) nếu hợp lý và không phá platform/mobile; giữ nguyên ID stable/dual-mode (không trùng `settings-nav-mobile-*`, `settings-mobile-nav-btn`, `settings-layout-nav-2`...), không phá `?settingsNav=1`/`?nav=1`.
  - Rà Role Matrix/other settings screens ở 840px không tràn ngang/vỡ layout; có thể chỉnh filters/stats breakpoint inventory (`sm/lg` → `md`) nếu cần để bố cục hợp lý ở 768–1023px nhưng không phá mobile 390×844.
- **`BUG-783` (High):** footer bảng inventory (`inventory-*-footer`) phải luôn nằm trọn trong `main`/viewport, không bị cắt/che ở viewport thấp (`911×433`, `900×450`, `860×440`, `800×420`, `390×420`); dàn trái–phải (`BUG-781` giữ đúng).
  - Nguyên nhân: khối đầu trang `shrink-0` (toolbar ~66 + section-bar ~24 + filters ~164 ở 640–1023px do `sm:grid-cols-2` + `inventory-navbar` ~63 ≈ 317px) + footer (58/106px) vượt chiều cao `main` có `overflow-hidden`; `.inventory-table-scroll` co về `clientHeight=0`.
  - Hướng sửa: trong `plugins/inventory/web/src/styles.css` (và/hoặc template `inventory-data-view.component.html` nếu cần) thêm media rule chiều cao thấp (vd `@media (max-height: 640px)` cùng pattern mobile: ẩn `.inventory-section-bar`/`.inventory-stats` hoặc thu gọn filters thành 1 hàng cuộn ngang `flex-nowrap overflow-x-auto`, giảm chiều cao navbar) và rào chắn `min-height`/cơ chế để bảng luôn có tối thiểu scroll area + footer không bao giờ vượt khỏi `main`/bị cắt (nếu viewport cực thấp thì cho phép cuộn dọc vùng chứa thay vì cắt mất footer). Giữ bất biến: chỉ vùng dữ liệu cuộn khi đủ chiều cao; header sticky, footer cố định; footer dàn trái–phải; không dùng selector `#id` trong CSS.
- Ràng buộc chung: không đổi backend/API/DB/migration; không thêm thư viện; không `.spec.ts`; không emoji/raw key; giữ 100% i18n, Zero-Emoji, stable ID; mobile `390×844` `overflow=0`, touch `>=40px`.

## 2. Write scope

Chỉ được sửa:
- `src/frontend/web/src/app/features/settings/settings-layout.component.html`
- `src/frontend/web/src/app/features/settings/settings-layout.component.ts`
- `src/frontend/web/src/app/features/platform/platform-layout.component.html` (và `.ts` nếu thật cần)
- `plugins/inventory/web/src/styles.css`
- `plugins/inventory/web/src/app/components/inventory-data-view.component.html` (và template inventory khác nếu thật cần cho breakpoint/footer)
- `docs/sprints/sprint_13_plugin_inventory/07_items/BUG-782_settings_layout_menu_missing_768_1023.md`
- `docs/sprints/sprint_13_plugin_inventory/07_items/BUG-783_inventory_table_footer_clipped_low_viewport.md`
- `docs/sprints/sprint_13_plugin_inventory/07_items/00_HANDOFF-S13-FOLLOWUP2-DEV.md` (§5)

Không sửa file khác (không TR/TP/evidence/rules/template/reading guide/REV/guide/item khác/backend/DB). Không `git commit`/`git push`; script/log tạm chỉ `.tmp/` (ignored).

## 3. Kiểm chứng / rebuild / redeploy

- Host build: `npm run web:build` (hoặc tối thiểu `npm run inventory:ui:build` nếu đủ; ghi EXIT thật; `web:build` cần cho core `settings-layout`). Log `.tmp/s13-followup2-dev-*.log`.
- Static: 0 `.spec.ts` mới, 0 inline template, 0 emoji mới, 0 selector `#id` CSS mới.
- **Rebuild + redeploy web (bắt buộc để QA test đúng bundle):** `docker compose build web` → `docker compose up -d --no-deps web` (KHÔNG `down -v`, không reset volume/DB/Redis; không rebuild backend nếu không cần). Chờ `openerp-web` healthy; kiểm `docker ps` vẫn đủ 4 container healthy; `curl http://localhost:8080/healthz` 200.
- **Đối chiếu bundle served:** tải `http://localhost:8080/modules/inventory/main.js` so md5 với local `src/frontend/web/dist/web/browser/modules/inventory/main.js`; kiểm web core chunk served (chứa `app-pagination` host + `settings-layout` breakpoint mới; vd tìm chunk chứa `app-settings-layout`/`settings-layout-nav-2`) khớp local/md5; ghi md5 served và xác nhận bundle chứa class/breakpoint mới (`md:` thay `lg:` trong compiled CSS/HTML; `app-pagination` host vẫn `block w-full min-w-0`). Nếu md5 không khớp do build env, ghi số liệu thật + bằng chứng nội dung.
- Kiểm nhanh bằng Node/Playwright nếu khả thi (không bắt buộc thay QA): 840×700 rail hiện; 911×433 footer không bị cắt; ghi trung thực nếu chưa test browser.
- Cập nhật `BUG-782`/`BUG-783` §6 (nguyên nhân/sửa/file/build/redeploy/md5/giới hạn) + §7 lịch sử trạng thái **Fixed — chờ QA retest**; ghi §5 handoff `sdlc-developer | 2026-12-21 | Accepted — đã bàn giao ...`; báo PM tóm tắt file sửa, build EXIT, docker md5, giới hạn.

## 4. Output bàn giao

- Code đã sửa đúng write scope; web image/container mới đã redeploy healthy; `BUG-782/783` cập nhật đầy đủ; handoff §5; báo cáo PM ngắn gọn kiểm chứng được.

## 5. Phản hồi người nhận

| Người nhận | Ngày | Accepted/Returned | Lý do/hành động |
| :--- | :--- | :--- | :--- |
| `sdlc-developer` | 2026-12-21 | Accepted — đã bàn giao | Đã sửa `BUG-782` (settings-layout `lg`→`md` đồng bộ, giữ ID/state `?settingsNav=1`/`?nav=1`, platform giữ `lg` đồng bộ `platform-topbar`) và `BUG-783` (media `max-height:640px` thu gọn stats/section-bar/filters 1 hàng/nav/warehouse context/toolbar/footer, sàn `min-height` `app-table`, vùng cuộn dọc dự phòng `app-inventory-data-view`; thêm class `inventory-dv-*`/`inventory-warehouse-context`). `npm run web:build` EXIT 0 (280s); `docker compose build web` EXIT 0 (319s); `docker compose up -d --no-deps web` EXIT 0 (6s); 4 container healthy, `/healthz` 200; served `modules/inventory/main.js` md5 `50c430849673d6f8ccb5cc9fa7444a83` = local, core settings chunk `4dbff4bc84587c250666508662633f0b` = local, core CSS `38f84f45d0b6d77e2f3857d91308f176` = local, `app-pagination` host `block w-full min-w-0` giữ nguyên; `modules/inventory/styles.css` served `ec27c5c042ba65bc85953ce486526dea` khác local do quét Tailwind nhưng đủ rule mới; Playwright self-check served 25 case 0 lỗi (rail hiện 768–1023px, footer trọn 911×433/900×450/860×440/800×420/390×420 + warehouses/skus, `1440×1000`/`390×844` không hồi quy). Không commit/push; chờ QA retest `TASK-787`. |
