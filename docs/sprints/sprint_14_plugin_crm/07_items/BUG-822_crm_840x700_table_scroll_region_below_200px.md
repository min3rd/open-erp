# [BUG-822] Viewport 840×700: filter toolbar 301px (không có toggle thu gọn) làm vùng cuộn bảng chỉ còn 89px (< 200px) trên Leads/Orders

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-822 / Bug UI layout (Data View / Scroll Reachability) / Sprint 14 (2026-12-23) |
| Severity / trạng thái | **Medium** / **Verified** (QA retest vòng 2 2026-12-23 — `TR-S14-001` 1.2) (owner `sdlc-developer`; phát hiện khi QA retest `BUG-814` theo `TASK-813` §4C — viewport matrix bắt buộc 840×700; bảng vẫn cuộn được nhưng vùng nhìn chỉ ~2 dòng, cần chồng lấn với fix `shortViewport` hiện tại) |
| Reporter / owner-agent / reviewer | `sdlc-qa` / `sdlc-developer` / QA |
| Cập nhật / baseline / môi trường | 2026-12-23 / branch `docs/sprint-14-crm-monolith-rework`, HEAD `9bf01cbb6ab0f1c474667f99cd3f981122a8c735` + working tree Phase 1/2A/2B/2C + QA + `TASK-814` + `TASK-815` (chưa commit) / image rebuild từ working tree: `openerp/openerp-backend:sme-local` `c353167ad755` (00:19:24 +07), `openerp/openerp-web:sme-local` `5a25aaa82588` (00:20:53 +07), token `3a3e73eae15a5e18`; tenant QA `qa-s14-crm`, Playwright Chromium headless viewport `840×700` |
| Input / dependency / write scope | `TASK-813` §4C (retest `BUG-814`: viewport matrix 6 kích thước, vùng cuộn bảng ≥200px mặc định, kiểm cả trạng thái mở filters), `CONF-S14-001` 3.0 `AC-18`, `ui_ux_standards.md` §7.3 (vùng cuộn đủ lớn ở 840×700, không bị bóp còn vài px khi viewport thấp do header/tab/filter chiếm hết chiều cao), `TR-S14-001` 1.1 §4.11; liên quan `BUG-814`; write scope gợi ý: `plugins/crm/web/src/app/components/crm-data-view.component.ts/.html` (ngưỡng `shortViewport`) + `plugins/crm/web/src/styles.css` |

## 1. Hiện tượng và hệ quả

Sau fix vòng 1 `BUG-814` (`shortViewport = matchMedia('(max-height: 640px)')`, toggle lọc chỉ hiện ở chiều cao ≤ 640px và mobile `< 640px`), tại viewport **`840×700`** (thuộc ma trận bắt buộc, dải rail 768–1023px):

- Filter toolbar `#crm-lead-filter-toolbar` cao **301px** (filters wrap nhiều dòng), toggle `#crm-lead-filters-toggle` **có trong DOM nhưng ẩn** (`shortViewport=false` vì 700 > 640, mobile collapse tắt vì 840 ≥ 640) → không có cách thu gọn filter.
- Vùng cuộn bảng `#crm-lead-list-scroll` chỉ còn **`clientHeight = 89px`** (scrollHeight 1629) trên Leads và **`clientHeight = 89px`** (scrollHeight 381) trên Orders — dưới ngưỡng ≥200px của tiêu chí retest `BUG-814` và "vùng cuộn phải đủ lớn để sử dụng" (`ui_ux_standards` §7.3, kiểm tối thiểu 840×700).
- Footer phân trang vẫn hiển thị trong viewport (top 629 → bottom 687 ≤ 700), sticky header đúng, chỉ content cuộn, `overflowPx=0`, control desktop 32/40px — **không tái hiện lại lỗi footer ngoài viewport của `BUG-814`**.

Hệ quả: ở tablet/rail 840×700 người dùng chỉ nhìn được ~2 dòng dữ liệu mỗi lần cuộn; bảng vẫn dùng được (cuộn trong 89px) nên xếp **Medium**, nhưng chưa đạt tiêu chí "vùng cuộn bảng ≥200px mặc định" của `BUG-814` retest.

## 2. Tái hiện

1. Đăng nhập admin tenant `qa-s14-crm`.
2. Đặt viewport `840×700`, mở `/settings/apps/crm/leads` (hoặc `/settings/apps/crm/orders`).
3. Đo `#crm-lead-filter-toolbar`, `#crm-lead-list-scroll` (`clientHeight`), `#crm-lead-list-footer`, `#crm-lead-filters-toggle` (visible) và `document.documentElement.scrollHeight`.

## 3. Actual và expected

- **Actual:** toolbar 301px; toggle ẩn; `#crm-lead-list-scroll` `clientHeight=89` (Leads scrollHeight 1629; Orders `clientHeight=89`, scrollHeight 381); footer 629–687 trong viewport 700; `overflowPx=0`.
- **Expected (`TASK-813` §4C / `ui_ux_standards` §7.3):** tại 840×700 vùng cuộn bảng ≥200px mặc định (hoặc có toggle thu gọn filter hoạt động) để bảng còn đủ chiều cao sử dụng; footer vẫn trong viewport; chỉ content cuộn.
- **Evidence:** `.tmp/qa-s14-retest/results-browser-viewports.json` (`vp.840x700.leads.scroller` FAIL `clientHeight=89 scrollHeight=1629`, `vp.840x700.orders.scroller` FAIL `clientHeight=89 scrollHeight=381`; các check footer/sticky/overflow/controls đều Pass), ảnh `evidence/qa-2026-12-23/vp-840x700-leads.png`, `probe-840x700-leads.png` (đo header 193–238, context bar 119–193, toolbar 238–539 h301, scroller 540–629 h89, footer 629–687, toggle hidden, docScrollH 700).

## 4. Sửa và re-test

| Lần / baseline / môi trường / lệnh-bước | Actual / expected | Kết quả | Evidence / QA / ngày |
| :--- | :--- | :--- | :--- |
| Lần 1 / HEAD `9bf01cbb` + working tree + `TASK-814`/`TASK-815`; image backend `c353167ad755`, web `5a25aaa82588`; token `3a3e73eae15a5e18`; tenant `qa-s14-crm`; `browser-viewports.mjs` viewport 840×700 | Leads/Orders scroller `clientHeight=89` (< 200), toolbar 301px, toggle ẩn; footer 629–687 trong viewport / kỳ vọng vùng cuộn ≥200px mặc định | **Fail** | `results-browser-viewports.json`, `vp-840x700-leads.png`, `probe-840x700-leads.png` / `sdlc-qa` / 2026-12-23 |
| Lần 2 (Fix vòng 2 `TASK-816`) / baseline HEAD `9bf01cbb` + working tree Fix vòng 2; local dist token `87d8c2df8df42cf7`; probe local dist :8091 proxy :8088 (Playwright, đọc tenant QA) | Leads/Orders default: toggle hiển thị, toolbar thu gọn (`toolbarH=0`), scroller `clientHeight=467` (Leads scrollH=1629; Orders 467), footer 645→687 ≤ 700, overflow 0, sticky true; mở filters `?filters=1`: toolbar 61px, scroller `clientHeight=406`, footer 645→687 trong viewport; 911×433/840×560/1366×768/1440×1000/390×844 default không hồi quy / toggle hoạt động, vùng cuộn ≥200px, footer trong viewport | **Fixed — chờ QA retest** | `.tmp/dev-816/probe-results.json` (106/106 pass), `.tmp/dev-816/probe.log` / `sdlc-developer` / 2026-12-23 |
| Lần 3 (QA retest vòng 2 `TR-S14-001` 1.2) / HEAD `9bf01cbb` + working tree + `TASK-814`/`TASK-815`/`TASK-816`; image backend `d5e1542ae1a9`, web `8b7d34223576`; token `c7c511cb9cb9192e`; tenant `qa-s14-crm`; `browser-viewports.mjs` 6 viewport + `probe-822.mjs` | `840×700` Leads/Orders: toggle hiển thị, toolbar thu gọn (`toolbarH=0`), scroller `clientHeight=467` (Leads scrollH 1885; Orders 467), footer 645–687 ≤ 700, overflow 0, sticky true; mở filters toolbar 61px, scroller 406px, footer 645–687, đóng filters URL sạch/toolbar 0; viewport matrix **169/169 Pass** (911×433 200/139, 840×560 327/266, 1366×768 304, 1440×1000 536, 390×844 default 375/filters-open 206 không hồi quy) / toggle hiển thị/hoạt động, vùng cuộn ≥200px mặc định, footer trong viewport | **Verified** | `results-browser-viewports.json` `vp.840x700.*`, `vp-840x700-leads.png`, `vp-840x700-leads-filters-open.png`, `probe-840x700-leads.png` / `sdlc-qa` / 2026-12-23 |

## 5. Bàn giao

- **QA retest vòng 2 (2026-12-23, `TR-S14-001` 1.2):** rebuild container backend `d5e1542ae1a9` + web `8b7d34223576`, token `c7c511cb9cb9192e`; `840×700` toggle hiển thị, toolbar thu gọn (0px), vùng cuộn bảng 467px mặc định / 406px khi mở filters, footer 645–687 trong viewport; 6 viewport matrix 169/169 Pass; **Verified**.

- Chuyển `sdlc-developer` mở rộng ngưỡng thu gọn filter (ví dụ theo chiều cao viewport thực tế hoặc `max-height` lớn hơn 640px / theo chiều cao khả dụng của toolbar) để tại `840×700` vùng cuộn bảng ≥200px mặc định, đồng thời không phá `911×433`/`840×560`/`390×844`/`1440×1000`.
- QA retest 6 viewport + trạng thái mở/đóng filters, cập nhật cùng `TR-S14-001` (tăng version, ảnh mới).
- Không chặn `BUG-814` (phần footer ngoài viewport `911×433`/`840×560` đã được QA xác nhận Verified); bug này là tồn đọng mới ở `840×700`, mức **Medium**.
- **Dev handoff Fix vòng 2 (2026-12-23):** sửa `plugins/crm/web/src/app/components/crm-data-view.component.ts` (`shortViewport` dùng `matchMedia('(max-height: 720px)')`) và `plugins/crm/web/src/styles.css` (`@media (max-height: 720px)`); probe local dist xác nhận 840×700 default toggle hiển thị, toolbar 0, scroller 467px, footer 645–687; mở filters toolbar 61px, scroller 406px, footer trong viewport; không hồi quy các viewport còn lại. Chờ QA rebuild backend+web, retest cùng `TR-S14-001` (tăng version, ảnh mới) và xác nhận Verified/Closed.
- **PM verification 2026-12-23:** `TASK-816` §4C — đọc diff `shortViewport` `max-height: 720px` + media compact 720px; Dev probe local dist `840×700` toggle hiển thị, scroller 467px, footer 645–687; PM `i18n:check` exit 0, `audit:shared-ids` PASS, dist token `87d8c2df8df42cf7`. Trạng thái giữ `Fixed — chờ QA retest`.
