# [BUG-814] Viewport thấp 911×433 và 840×560: filter toolbar 301px làm vùng cuộn bảng co về 0, footer phân trang bị đẩy ra ngoài viewport và không thể cuộn tới

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-814 / Bug UI layout (Scroll Reachability / Sticky Footer) / Sprint 14 (2026-12-22) |
| Severity / trạng thái | **High** / **Verified** (QA retest 2026-12-23 — `TR-S14-001` 1.1) (owner `sdlc-developer`; QA phát hiện ở viewport matrix bắt buộc 911×433 & 840×560; bảng + footer phân trang không hiển thị/không truy cập được) |
| Reporter / owner-agent / reviewer | `sdlc-qa` / `sdlc-developer` / QA |
| Cập nhật / baseline / môi trường | 2026-12-22 / branch `docs/sprint-14-crm-monolith-rework`, HEAD `9bf01cbb6ab0f1c474667f99cd3f981122a8c735` + working tree (96 file) / stack QA local (`openerp-web` :8080), tenant `qa-s14-crm`, Playwright Chromium 1440/1366/840/911/390 |
| Input / dependency / write scope | `CONF-S14-001` 3.0 (Data View/Sticky Footer, viewport matrix), `DES-UI-S14-001` §3/§7 (bảng cố định header/footer, chỉ cuộn content), `TP-S14-001` §4.2, `TR-S14-001` 1.0 §Viewport; write scope gợi ý: `plugins/crm/web/src/app/components/crm-data-view.component.html` / `src/frontend/shared/components/filter-toolbar` |

## 1. Hiện tượng và hệ quả

Ở viewport `911×433` và `840×560` (thuộc ma trận bắt buộc), filter toolbar của màn Leads/Orders mở đầy đủ cao **301px** (filters wrap nhiều dòng; nút thu gọn `#crm-lead-filters-toggle` chỉ hiển thị dưới `sm` < 640px nên tại 840/911px không có cách thu gọn). Vùng cuộn bảng `#crm-lead-list-scroll` bị co còn **0px**, footer phân trang `#crm-lead-list-footer` bị đẩy xuống ngoài viewport:

| Viewport | Toolbar | Scroll area | Footer rect | Viewport | Page scrollHeight | Footer truy cập được |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| 911×433 | top 209 → bottom 510 (h=301) | top 511, bottom 511 (h=0) | top 511, bottom 569 | 433 | 433 (= innerHeight, không cuộn được) | **Không** |
| 840×560 | top 238 → bottom 539 (h=301) | top 540, bottom 540 (h=0) | top 540, bottom 598 | 560 | 560 (không cuộn được) | **Không** |
| 1366×768 (đối chứng) | h=179 | h=304 | top 697, bottom 755 | 768 | 768 | Có |
| 390×844 (đối chứng) | h=0 (thu gọn) | h=375 | top 725, bottom 835 | 844 | 844 | Có |

Hệ quả: người dùng ở màn hình thấp (điện thoại ngang 911×433, tablet nhỏ 840×560) **không thấy bảng dữ liệu và footer phân trang**, không cuộn trang được (`scrollTo` không thay đổi `scrollTop`), vi phạm "footer phân trang/tổng hợp luôn hiển thị đầy đủ, không bị che trên mọi bảng" và Scroll Reachability.

## 2. Tái hiện

1. Đăng nhập admin tenant `qa-s14-crm`.
2. Mở viewport `911×433` (hoặc `840×560`), vào `/settings/apps/crm/leads` (hoặc `/settings/apps/crm/orders`).
3. Đo `#crm-lead-filter-toolbar`, `#crm-lead-list-scroll`, `#crm-lead-list-footer` và `document.documentElement.scrollHeight`.
4. Thử `window.scrollTo(0, 99999)` → `scrollTop` vẫn 0; footer bottom 569 > 433 (hoặc 598 > 560).

## 3. Actual và expected

- **Actual:** toolbar 301px + không có nút thu gọn ở 840–911px → vùng cuộn bảng 0px, footer nằm ngoài viewport, trang không cuộn → bảng/footer không truy cập được (ảnh `vp-911x433-leads.png`, `vp-840x560-leads.png`).
- **Expected (Data View invariant / TP §4.2):** footer phân trang luôn hiển thị đầy đủ trong viewport trên mọi kích thước; vùng bảng co giãn còn chiều cao tối thiểu (≥200px) và chỉ content bên trong cuộn; filter toolbar phải thu gọn/cuộn được hoặc có nút toggle ở các viewport thấp thay vì đẩy bảng/footer ra ngoài.
- **Evidence:** `.tmp/qa-s14/results-browser-viewports.json` (`vp.840x560.leads.footer`, `vp.840x560.orders.footer`, `vp.911x433.leads.footer`, `vp.911x433.orders.footer`), `.tmp/qa-s14/probe-footer.mjs` output, ảnh `evidence/qa-2026-12-22/vp-911x433-leads.png`, `vp-840x560-leads.png`.

## 4. Sửa và re-test

| Lần / baseline / môi trường / lệnh-bước | Actual / expected | Kết quả | Evidence / QA / ngày |
| :--- | :--- | :--- | :--- |
| Lần 1 / HEAD `9bf01cbb` + working tree / stack QA local / viewport matrix 6 kích thước | 911×433 & 840×560: scroll area 0, footer ngoài viewport, không cuộn được / footer hiển thị đủ, bảng ≥200px | **Fail** | `results-browser-viewports.json`, `vp-911x433-leads.png` / `sdlc-qa` / 2026-12-22 |
| Fix vòng 1 / HEAD `9bf01cbb` + working tree (2026-12-22) / build local `ng build crm-plugin` + `build-web-sme` + probe Playwright local dist ở 911×433, 840×560, 1366×768, 1440×1000, 390×844 (Leads + Orders) | Trước: toolbar 301px, scroll 0, footer 569/598 > viewport. Sau: `CrmDataViewComponent` dùng `matchMedia('(max-height: 640px)')` đưa nút toggle lọc vào header actions (vẫn ID `#crm-*-filters-toggle`), toolbar mặc định thu gọn; `styles.css` thêm block `@media (max-height: 640px)` compact header/toolbar/footer + control footer 32px. Đo thật: **911×433** header 33, toggle 32, scroll 200px (scrollH 605), footer 378→420 (trong viewport 433), overflowX 0; **840×560** scroll 327px, footer 505→547 (trong viewport 560), overflowX 0; **1366×768/1440×1000** giữ nguyên (scroll 304/536, footer trong viewport, toolbar 179px); **390×844** giữ nguyên (default scroll 375, footer 725→835 trong viewport, overflowX 0, touch toggle 40) | **Fixed — chờ QA retest** (probe local dist; khi mở filters ở 911×433 toolbar 61px → scroll 139px nhưng footer vẫn trong viewport; mobile 390×844 filters-open giữ hành vi cũ) | `.tmp/dev-814/probe2.log` / `sdlc-developer` / 2026-12-22 |
| QA retest 2026-12-23 (`TR-S14-001` 1.1) / HEAD `9bf01cbb` + working tree + `TASK-814`/`TASK-815`; image backend `c353167ad755`, web `5a25aaa82588`; token `3a3e73eae15a5e18`; tenant `qa-s14-crm`; `browser-viewports.mjs` 6 viewport | 911×433: mặc định scroller 200px, footer 378–420 trong viewport; filters-open scroller 139px, footer vẫn trong viewport. 840×560: scroller 327px, footer 505–547; filters-open scroller 266px, footer trong viewport. Toggle filter hiển thị/hoạt động ở viewport thấp; chỉ content cuộn; overflow 0; mobile 390×844 mặc định footer 725–835, scroller 375, touch 140/0 bad. **Tồn đọng mới:** 840×700 scroller 89px → `BUG-822` (Medium); 390×844 filters-open footer 757–867 bị cắt, scroller 0 → `BUG-823` (High) / kỳ vọng footer trong viewport + vùng cuộn ≥200px mặc định ở 6 viewport; phần lỗi gốc 911×433/840×560 đã hết | **Verified** (phần lỗi gốc; phát sinh `BUG-822`, `BUG-823`) | `results-browser-viewports.json` (154/157), `vp-911x433-*.png`, `vp-840x560-*.png`, `vp-840x700-leads.png`, `vp-390x844-filters-open.png` / `sdlc-qa` / 2026-12-23 |

## 5. Bàn giao

- Chuyển `sdlc-developer` xử lý layout màn danh sách CRM ở viewport thấp: giới hạn/cho phép thu gọn filter toolbar (hoặc đặt toggle theo chiều cao viewport), đảm bảo vùng cuộn bảng tối thiểu và footer luôn trong viewport; kiểm tra cả Leads/Orders và các màn list khác.
- **Fix vòng 1 (2026-12-22) — `sdlc-developer`:** sửa `plugins/crm/web/src/app/components/crm-data-view.component.ts` (signal `shortViewport` theo `max-height: 640px`), `.html` (chuyển nút toggle lọc vào header actions khi viewport thấp, giữ stable ID; toolbar vẫn render và thu gọn), `plugins/crm/web/src/styles.css` (compact nav/context/header/toolbar/footer, control footer 32px, `.crm-filters-collapsed` ẩn ở viewport thấp). Áp dụng qua shared `app-crm-data-view` cho Leads/Orders và các màn data-view CRM khác; không sửa shared `filter-toolbar`/Core. QA retest 6 viewport + sticky header/footer tại 1440/1366/390; lưu ý khi mở filters tại 911×433 vùng scroll còn 139px (footer vẫn hiển thị) — nếu QA yêu cầu ≥200px cả khi mở filters cần thêm thay đổi Core chrome ngoài write scope. Cập nhật cùng `TR-S14-001` + ảnh mới.
- QA re-test lại 6 viewport, cập nhật cùng `TR-S14-001` + ảnh mới; regression sticky header/footer tại 1440/1366/390.
