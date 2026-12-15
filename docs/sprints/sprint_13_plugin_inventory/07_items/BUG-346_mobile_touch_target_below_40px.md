# [BUG-346] Mobile touch target < 40px (15/37 phần tử) — plugin inventory

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint / sprint nguồn | BUG-346 / Sprint 13 / Sprint 13 (`feat/sprint-13-plugin-inventory`) |
| Severity / trạng thái | **Medium** / **Done (phạm vi plugin)** — QA retest Pass tại `TR-S13-001` 2.1: 0 phần tử <40px trong `#inventory-root`; 1 nút 28x28 của Core host chuyển backlog C1 |
| Reporter / owner-agent | TR-S13-001 v2.0 finding M1 (§5, §8) / `sdlc-developer` — gói `D-13-DEV-M1M2` |
| AC / dependency | AC-18 (Mobile touch fallback), AC-20 (browser) / TR-S13-001 v2.0, DES-UI §4 |
| Môi trường | Web `:4200`, backend Quarkus inprocess `:8088` QA DB `openerp_qa_s13`, Playwright Chromium Desktop `1440x1000` + Mobile `390x844`, Windows 10 |

## 1. Hiện tượng và bằng chứng (baseline QA v2.0)

`node scripts/qa/inventory-touch-check.mjs` (token QA thật, `openerp_lang=vi`) đo được trên mobile `390x844`: `TOUCH total=37 under40=15`:

- 10 nav link `a` của `app-section-nav[variant=bar]` do plugin render: `32px` (shared template dùng `min-h-8`).
- 2 checkbox lọc `inventory-stock-filter-below_min` / `-near_expiry`: `16x40` (class `h-4 w-4`).
- 2 nút `inventory-stock-btn-reset-columns` / `-btn-refresh`: `30x40` (icon-only, thiếu `min-w`).
- 1 nút thu gọn sidebar `28x28` "Thu gọn menu" — **thuộc Core shell** (`settings-layout.component.html` → shared `SectionNavComponent`), nằm ngoài `#inventory-root`.

Desktop `1440x1000`: `under40=24` (cộng thêm `core-user-menu-btn`, 6 link settings sidebar, language switcher). Bằng chứng: `08_testing/evidence/s13-touch-check.log` (TR v2.0, E9).

## 2. Expected / Actual

- **Expected:** mọi phần tử tương tác do plugin render trên mobile `390x844` có `>= 40x40px`; `overflow=0`; `0 console.error`.
- **Actual (trước fix):** 15/37 phần tử mobile < 40px, trong đó 14 phần tử thuộc plugin.

## 3. Fix (chỉ trong write scope `plugins/inventory/web/**`)

- `web/src/app/inventory-plugin-shell.component.html`: root `<div id="inventory-shell">` thêm class `inventory-embed` để rule touch của plugin áp dụng cho cả nav bar + language switcher.
- `web/src/styles.css`: rule `.inventory-embed button/[role=button]/a/summary/select/input` đổi từ chỉ `min-height: 2.5rem` sang `min-height: 2.5rem; min-width: 2.5rem` (giữ ASCII kebab-case, không đổi design token enum).
- `web/src/app/components/inventory-data-view.component.html`: checkbox toggle `h-4 w-4` → `h-4 w-4 min-h-10 min-w-10`; 2 nút icon `…-btn-reset-columns` / `…-btn-refresh` thêm `min-w-10 items-center justify-center`.

Không đụng `src/main/java/**`, `plugin.json`, component shared, TR/evidence hay script QA gốc.

## 4. Kiểm chứng

| Lần / lệnh (2026-12-15) | Desktop `under40` | Mobile `under40` | `pluginUnder40` | Overflow / console.error | Log |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Baseline QA v2.0 `scripts/qa/inventory-touch-check.mjs` | 24 | **15** | 14 | 0 / 0 | `08_testing/evidence/s13-touch-check.log` |
| Sau fix, script QA gốc (server-served bundle) | **9** | **1** | **0** | 0 / 0 | `.tmp/s13-touch-fix.log` |
| Sau fix, fresh bundle override (xác nhận mã nguồn đã rebuild) | **9** | **1** | **0** | 0 / 0 | `.tmp/s13-verify-fresh-assets.log`, ảnh `.tmp/s13-fresh-assets-*.png` |

- Build: `npm run inventory:ui:build` → `BUILD EXIT=0`, output `plugins/inventory/src/main/resources/META-INF/resources` (`.tmp/s13-touch-i18n-uibuild2.log`).
- Các build rule có mặt trong CSS/main.js đã kiểm bằng grep (`min-width:2.5rem`, `loadDictionaries(),…setDictionary`).
- Script QA gốc **không bị sửa**; mọi script/phụ trợ nằm trong `.tmp/**`.

## 5. Residual / cần PM quyết

- Mobile vẫn còn **1** phần tử < 40px: nút "Thu gọn menu" `28x28` của **Core shell** (ngoài write scope `plugins/inventory/web/**`). Không tự sửa; đề xuất PM giao Core/shared UI owner hoặc chấp nhận backlog. Do đó chưa đạt `0 phần tử < 40px` toàn document — chỉ đạt `0` trong phạm vi plugin.
- Desktop còn 9 phần tử host < 40px (user menu, settings sidebar links, plugin-section link) — cùng nhóm Core shell, ngoài scope gói này.
- Không tự đánh QA Pass/Done; chờ QA retest TR-S13-001 (một TR canonical, tăng version).
