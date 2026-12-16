# [BUG-373] Mobile 390×844: context menu từ nút "Thao tác nhanh" (⋮) không mở / bị sticky thead chặn click

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint | BUG-373 / Sprint 13 — rework 2 QA (2026-12-16) |
| Severity / trạng thái | **High** / **Verified/Done (QA retest Pass tại TR-S13-001 4.1, re-verify Pass tại 4.2)** — PM đối soát đóng item; C1 shared `scroll` listener vẫn là dependency riêng |
| Reporter / owner-agent | `sdlc-qa` (chạy lại FL-01/02/08 sạch sau khi dọn tiến trình nền) / `sdlc-developer` |
| AC / dependency | AC-18 (Context menu đầy đủ chức năng, fallback Mobile ≥40px), AC-19 / `DES-UI-S13-001` 0.5 §11.1–§11.3, §12.2 #2 |
| Input / baseline | HEAD `f5bbe582` + working tree rework 2; bundle `:8088` md5 `29c23234b36b1f671a839db1405057dc`; web `:4200`; PG `openerp_qa_s13`; Redis thật. `.tmp/s13-rework2-browser-results.json`, `.tmp/s13-rework2-qa-fullrun.log`, `.tmp/s13-rework2-retest-clean.log` |

## 1. Hiện tượng và bước tái hiện

1. Mở Playwright Mobile emulation `390×844` (`isMobile`, `hasTouch`), đăng nhập `qa-s13-inventory@example.com`, vào `/settings/apps/inventory/apps/inventory/warehouses`.
2. Ở dòng kho bất kỳ bấm nút `#inventory-warehouse-row-menu-<key>` (biểu tượng ⋮) — tương tự màn `/skus`, `/stock`.
3. Quan sát `#inventory-context-menu`.

**Kỳ vọng:** menu mở ngay với các item i18n ("Xem chi tiết", "Lọc theo giá trị này", "Cột hiển thị", "Xem thẻ kho"...); chọn "Lọc theo giá trị này" cập nhật `?q=`; chọn "Xem thẻ kho" mở đúng `/stock-card?sku_id=...`.

**Thực tế:**
- `/warehouses` và `/skus`: sau khi bấm ⋮, Playwright chờ `#inventory-context-menu` **visible** nhưng hết hạn 10 s (FL-01 mobile bước 06/07/17); lặp lại ở lần chạy sạch, không còn tiến trình nền — loại trừ nhiễu.
- `/stock`: click vào `#inventory-stock-row-menu-<key>` bị chặn 30 s; Playwright ghi rõ `<th id="inventory-stock-list-table-col-actions"> … from <thead class="sticky top-0 z-10 …"> subtree intercepts pointer events` (FL-02 mobile bước 08/09, FL-08 mobile bước 06).

## 2. Nguyên nhân khả nghi (chưa sửa, chỉ đề xuất)

- `inventory-data-view.component.html` đặt nút ⋮ trong `<td>` của bảng nằm trong `.inventory-table-scroll`; CSS `styles.css` đặt `thead th { position: sticky; top: 0; z-index: 10 }`. Khi script cuộn nút vào vùng nhìn, nút nằm dưới header dính → header chặn pointer events.
- `context-menu.component.ts` đăng ký `document.addEventListener('scroll', close, true)` (capture) và `focusActive()` trong `afterRenderEffect`; thao tác cuộn/focus ngay lúc mở menu có thể gửi sự kiện `scroll` làm menu đóng tức thì trên mobile.
- Cả hai đều là luồng AC-18 bắt buộc trên mobile; desktop dùng chuột phải vẫn Pass nên không có workaround trên thiết bị cảm ứng.

## 3. Bằng chứng

- Ảnh: `08_testing/evidence/rework2-2026-12-16/FL-01-step-06-context-menu-kho-mobile.png`, `FL-01-step-17-context-menu-sku-mobile.png`, `FL-02-step-08-context-menu-ton-kho-mobile.png`, `FL-08-step-06-vao-tu-context-menu-stock-mobile.png` (nhúng trong TR-S13-001 4.0).
- Log: `.tmp/s13-rework2-browser-results.json` (step FL-01/mobile/06,07,17; FL-02/mobile/08,09; FL-08/mobile/06), `.tmp/s13-rework2-qa-fullrun.log`, `.tmp/s13-rework2-retest-clean.log`.
- Chạy sạch lại `fl01`/`one fl02` sau khi terminate các tiến trình nền cũ: lỗi vẫn lặp → không phải nhiễu môi trường.

## 4. Điều kiện Done

- Desktop **và** Mobile: bấm ⋮ mở `#inventory-context-menu` với item i18n đầy đủ; "Lọc theo giá trị này" cập nhật URL `q`; "Xem thẻ kho" mở đúng route/filter; header dính không chặn pointer events vào nút dòng; QA retest FL-01/02/08 Pass bằng ảnh số đo mới trong cùng TR canonical.

## 5. Triển khai Developer (2026-12-16, DES-UI 0.5 §11.10.1)

- `plugins/inventory/web/src/styles.css`: `.inventory-table-scroll` thêm `scroll-padding-top: 2rem`; `tr`/`button` trong vùng cuộn thêm `scroll-margin-top: 2rem` (class-based, không selector `#id`) → nút ⋮ không bị thead dính chặn pointer events; mobile hitbox ⋮ ≥40×40px giữ từ rule touch floor trước đó.
- `inventory-data-view.component.ts`: `openRowMenu()` defer `contextMenu.open()` đúng 1 macrotask (`setTimeout(..., 0)`) để sự kiện `scroll` đang chờ từ thao tác cuộn nút vào vùng nhìn được dispatch khi menu còn đóng — tránh menu đóng tức thì (FL-01 mobile 06). Stable ID `inventory-<screen>-row-menu-<key>` / `inventory-context-menu` / item `inventory-<prefix>-context-menu-*` giữ nguyên.
- **C1/dependency cho PM (không tự sửa):** listener `document.addEventListener('scroll', close, true)` nằm trong `@shared/app-context-menu`; chuyển sang `pointerdown` ngoài/Esc thuộc trách nhiệm Core/shared owner, ngoài write scope plugin. Plugin chỉ mitigates tại call-site; QA cần retest xác nhận thực tế trên mobile.
- Kiểm chứng Dev: build EXIT 0 (`.tmp/s13-rework3-build.log`), static check `scroll-padding-top-rule=1`, `row-menu-scroll-margin=1`, bundle deploy md5 `511eafbc...` khớp served asset. **QA full-flow FL-01/02/08 mobile: Not Run** (tại thời điểm Dev bàn giao).

## 6. QA retest TR-S13-001 4.1 (2026-12-16) — Pass / Verified

- Baseline bundle `:8088` `main.js` md5 `511eafbc01de971dc982fe2141950b77` = source (kiểm chứng trước khi chạy); `/q/health` 200, login 200, web `:4200` 200, PG/Redis thật.
- FL-01 **mobile** bước 06/07/17 (context-menu kho + SKU), FL-02 **mobile** bước 08/09 (context-menu tồn + lọc theo giá trị), FL-08 **mobile** bước 06 (vào thẻ kho từ context-menu) — **đều Pass** trong `.tmp/s13-rework2-browser-results.json`; không còn timeout/hết hạn mở menu.
- `.tmp/s13-rework2-mobile-click.log`: mọi tap `#…-row-menu-…` có `ok=true`, `timedOut=false`, `topId` chính là nút ⋮ (không phải `<th>`/thead). Metrics FL-13 mobile `touchTargets.under40Count=0` → hitbox ⋮ ≥40px.
- Ảnh full-viewport nhúng TR 4.0/4.1: `FL-01-step-06/07/17-…-mobile.png`, `FL-02-step-08/09-…-mobile.png`, `FL-08-step-06-…-mobile.png` (trong `08_testing/evidence/rework2-2026-12-16/`).
- Kết luận: tiêu chí Done đạt. QA dùng từ **Verified/Done** cho kết quả kiểm chứng; PM tự quyết đóng item. C1 (listener `scroll` trong `@shared/app-context-menu`) vẫn tách riêng, không tự sửa shared.

## 7. Re-verify TR-S13-001 4.2 (2026-12-16) — vẫn Pass

- Chạy lại `fl01`+`flows` trên bundle CSS mới (`main.js` md5 `511eafbc…`, `styles.css` md5 `503db0f7…` = source; `/q/health` 200). FL-01 **mobile** bước 06/07/17 **Pass** (menu kho + SKU, "Lọc theo giá trị này" cập nhật `?q=`); `.tmp/s13-rework2-mobile-click.log` mọi tap ⋮ `ok=true timedOut=false topId=` chính nút. FL-13 mobile `touchTargets.under40Count=0` (hitbox ⋮ ≥40px). Không còn timeout mở menu.
- FL-02 mobile 08/09 trong 4.2 Fail là do **dòng `SP-001@KHO-HCM` vắng ở bảng `size=20`** (probe `.tmp/s13-rework2-probe-size-42.log` chứng minh `/stock?size=200` trả đủ 71 dòng) — **không phải** ⋮ bị thead chặn hay menu không mở; không làm suy yếu item này.
- Giữ **Verified/Done**; PM tự quyết đóng item. C1 shared `scroll` listener tách riêng. Bằng chứng: TR 4.2 §4/§5.2, ảnh `evidence/rework2-2026-12-16/FL-01-step-06/07/17-*-mobile.png`.

## 8. Re-verify TR-S13-001 4.3 (2026-12-16) — vẫn Verified/Done

- Baseline không đổi bundle: `main.js` md5 `511eafbc01de971dc982fe2141950b77`, `styles.css` md5 `503db0f7cc539ce4bb6e19de8e26f825` (served = source); health 200, login 200, web `:4200` 200, PG/Redis thật. Re-seed pending fixtures mới, harness giữ `size=200`.
- FL-01 **mobile** bước 06/07/17 (context-menu kho + SKU, lọc theo giá trị) **Pass**; FL-02 **mobile** bước 08/09 (context-menu tồn + lọc giá trị) **Pass** — FL-02 bước 01 giờ thấy dòng `SP-001@KHO-HCM` nhờ mọi `page.goto('stock')` mang `?size=200`.
- `.tmp/s13-rework2-mobile-click.log`: 9 lượt tap mobile, `ok=true`, **0** `timedOut=true`; `topId` đúng nút ⋮/`row-view-detail`. `.tmp/s13-rework2-visual-metrics.json` FL-13 mobile `under40Count=0`.
- Ảnh full-viewport mới trong `evidence/rework2-2026-12-16/` (nhúng TR 4.3 §4): `FL-01-step-06/07/17-*-mobile.png`, `FL-02-step-08/09-*-mobile.png`.
- Kết luận: **Verified/Done**, PM tự đóng item. C1 `@shared/app-context-menu` scroll-listener vẫn tách riêng; QA không sửa shared.
