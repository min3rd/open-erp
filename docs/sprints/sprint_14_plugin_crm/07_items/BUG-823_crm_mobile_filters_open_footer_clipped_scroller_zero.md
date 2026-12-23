# [BUG-823] Mobile 390×844 khi mở filters (`?filters=1`): footer phân trang bị cắt (bottom 867 > 844), vùng cuộn bảng 0px, bảng 2278px không cuộn tới được

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-823 / Bug UI layout (Data View / Sticky Footer / Scroll Reachability — mobile) / Sprint 14 (2026-12-23) |
| Severity / trạng thái | **High** / **Verified** (QA retest vòng 2 2026-12-23 — `TR-S14-001` 1.2) (owner `sdlc-developer`; phát hiện khi QA retest `BUG-814` kiểm trạng thái mở filters trên mobile theo `TASK-813` §4C + Data View invariant; footer bị che + dữ liệu không cuộn tới được khi filters mở) |
| Reporter / owner-agent / reviewer | `sdlc-qa` / `sdlc-developer` / QA |
| Cập nhật / baseline / môi trường | 2026-12-23 / branch `docs/sprint-14-crm-monolith-rework`, HEAD `9bf01cbb6ab0f1c474667f99cd3f981122a8c735` + working tree Phase 1/2A/2B/2C + QA + `TASK-814` + `TASK-815` (chưa commit) / image rebuild từ working tree: `openerp/openerp-backend:sme-local` `c353167ad755` (00:19:24 +07), `openerp/openerp-web:sme-local` `5a25aaa82588` (00:20:53 +07), token `3a3e73eae15a5e18`; tenant QA `qa-s14-crm`, Playwright Chromium headless viewport `390×844` (isMobile/hasTouch/DPR 3) |
| Input / dependency / write scope | `TASK-813` §4C (retest `BUG-814`: "kiểm cả trạng thái mở filters ở viewport thấp/mobile theo Data View invariant — nếu còn defect tạo bug mới"), `CONF-S14-001` 3.0 `AC-18` ("footer luôn hiển thị đủ kể cả mobile `390×844`", Scroll Reachability), `AGENTS.md` Data View invariant ("footer phân trang/tổng hợp luôn hiển thị đầy đủ, không bị che trên mọi bảng (kể cả mobile)"), `ui_ux_standards.md` §7.2 (Footer không bao giờ bị che), §7.3; liên quan `BUG-814`; write scope gợi ý: `plugins/crm/web/src/app/components/crm-data-view.component.html/.ts` + `plugins/crm/web/src/styles.css` (block `@media (max-width: 639px)` / filter mở) |

## 1. Hiện tượng và hệ quả

Tại mobile `390×844`, khi filter toolbar mở rộng (`?filters=1` hoặc bấm `#crm-lead-filters-toggle`):

| Phần tử | Giá trị đo | Nhận xét |
| :--- | :--- | :--- |
| Toolbar `#crm-lead-filter-toolbar` | top 349 → bottom 756 (h 407) | Mở đầy đủ; toggle `#crm-lead-filters-toggle` hiển thị, cao 40px |
| Vùng cuộn `#crm-lead-list-scroll` | top 757 → bottom 757 (**clientHeight = 0**) | Không còn vùng cuộn |
| Bảng `#crm-lead-list-table` | top 757 → bottom 3035 (h 2278, rộng 2027) | Bị cắt, các dòng dưới 844 không cuộn tới được |
| Footer `#crm-lead-list-footer` | top 757 → bottom **867** (h 110) | Vượt viewport 844 **23px** → `footerVisible=false`, không hiển thị đủ |
| Trang | `docScrollH = 844 = innerH` | Trang không cuộn được; `overflowPx = 0` |
| Touch | 156 control, 0 control < 40px | Đạt |

Trạng thái mặc định (filters thu gọn) vẫn đạt: footer 725→835 ≤ 844, vùng cuộn 375px. Sau khi bấm toggle đóng filters: URL bỏ `filters=1`, footer 725→835 hiển thị đủ, vùng cuộn 375px.

Hệ quả: khi người dùng mobile mở bộ lọc để lọc dữ liệu, **footer phân trang bị cắt khỏi viewport và các dòng bảng ngoài 844px không thể cuộn tới** (bảng nằm trong vùng `clientHeight=0`, trang không cuộn). Đóng filters khôi phục được nhưng không phải workaround cho việc vừa lọc vừa xem dữ liệu; vi phạm trực tiếp `AC-18` ("footer luôn hiển thị đủ kể cả mobile `390×844`") và Scroll Reachability → **High** (cùng nhóm lỗi với `BUG-814` High trước đó; Dev handoff `TASK-814` ghi rõ "mobile 390×844 filters-open giữ hành vi cũ").

## 2. Tái hiện

1. Đăng nhập admin tenant `qa-s14-crm`.
2. Viewport `390×844` (mobile), mở `/settings/apps/crm/leads?filters=1` (hoặc `/leads` rồi bấm `#crm-lead-filters-toggle`).
3. Đo `#crm-lead-filter-toolbar`, `#crm-lead-list-scroll` (`clientHeight`), `#crm-lead-list-table`, `#crm-lead-list-footer` (`getBoundingClientRect`), `document.documentElement.scrollHeight`, `window.innerHeight`.
4. Thử cuộn trang/`#crm-lead-list-scroll` → không cuộn được; footer bottom 867 > 844.
5. Bấm lại `#crm-lead-filters-toggle` → URL bỏ `filters=1`, footer 725–835, vùng cuộn 375px.

## 3. Actual và expected

- **Actual:** `?filters=1` tại `390×844`: scroller `clientHeight=0`; bảng 2278px bị cắt; footer top 757/bottom 867 (h 110) > 844; trang `scrollHeight=844`; `footerVisible=false`.
- **Expected (`AC-18` / Data View invariant / `ui_ux_standards` §7.2):** footer phân trang luôn hiển thị đủ trong viewport mobile `390×844` ở mọi trạng thái; khi filters mở vùng bảng/dữ liệu vẫn còn chiều cao sử dụng và cuộn được tới toàn bộ dòng; không cắt nội dung bằng `overflow-hidden` không có vùng cuộn.
- **Evidence:** `.tmp/qa-s14-retest/results-browser-viewports.json` (`vp.390x844.filters-open` + `vp.390x844.filters-open.footer-visible` FAIL: `footerVisible=false`, `footerRect={top:757,bottom:867,h:110}`, `scrollerClientH=0`, `innerH=844`, `docScrollH=844`; `vp.390x844.filters-open.touch` Pass 156/0 bad), ảnh `evidence/qa-2026-12-23/vp-390x844-filters-open.png` (filters mở — footer bị cắt), `vp-390x844-leads.png` (mặc định — footer 725–835 hiển thị đủ).

## 4. Sửa và re-test

| Lần / baseline / môi trường / lệnh-bước | Actual / expected | Kết quả | Evidence / QA / ngày |
| :--- | :--- | :--- | :--- |
| Lần 1 / HEAD `9bf01cbb` + working tree + `TASK-814`/`TASK-815`; image backend `c353167ad755`, web `5a25aaa82588`; token `3a3e73eae15a5e18`; tenant `qa-s14-crm`; `browser-viewports.mjs` viewport 390×844 filters-open | scroller 0, footer 757–867 (cắt 23px), bảng 2278px không cuộn tới được, `docScrollH=844` / footer hiển thị đủ + vùng bảng cuộn được | **Fail** | `results-browser-viewports.json`, `vp-390x844-filters-open.png` / `sdlc-qa` / 2026-12-23 |
| Lần 2 (Fix vòng 2 `TASK-816`) / baseline HEAD `9bf01cbb` + working tree Fix vòng 2; local dist token `87d8c2df8df42cf7`; probe local dist :8091 proxy :8088 (Playwright mobile 390×844 DPR 3, đọc tenant QA) | `?filters=1`: toolbar giới hạn 169px + tự cuộn, scroller `clientHeight=206` (scrollH=2278), cuộn tới cuối `scrollTop=2072` + `lastRowVisible=true`, footer 725→835 ≤ 844, overflow 0, touch 156/0 bad, 0 console.error; default giữ scroller 375, footer 725→835; 840×560/911×433 filters-open scroller 266/139, footer trong viewport / footer luôn hiển thị đủ, vùng bảng cuộn được tới toàn bộ dòng | **Fixed — chờ QA retest** | `.tmp/dev-816/probe-results.json` (106/106 pass), `.tmp/dev-816/probe.log` / `sdlc-developer` / 2026-12-23 |
| Lần 3 (QA retest vòng 2 `TR-S14-001` 1.2) / HEAD `9bf01cbb` + working tree + `TASK-814`/`TASK-815`/`TASK-816`; image backend `d5e1542ae1a9`, web `8b7d34223576`; token `c7c511cb9cb9192e`; tenant `qa-s14-crm`; `browser-viewports.mjs` + `probe-822.mjs` | `390×844` `?filters=1`: toolbar 169px tự cuộn, scroller `clientHeight=206` (scrollH 2638), cuộn tới dòng cuối `scrollTop=2432` `lastRowVisible=true`, footer 725–835 ≤ 844 hiển thị đủ (trước/sau cuộn), toggle 40px, overflow 0, touch 172/0 bad, 0 console.error; default 390×844 footer 725–835/scroller 375; đóng filters scroller 375; 840×560/911×433 filters-open 266/139 footer trong viewport / footer hiển thị đủ + vùng bảng cuộn được tới toàn bộ dòng | **Verified** | `results-browser-viewports.json` `vp.390x844.filters-open.*`, `vp-390x844-filters-open.png`, `probe-390x844-filters-open.png` / `sdlc-qa` / 2026-12-23 |

## 5. Bàn giao

- **QA retest vòng 2 (2026-12-23, `TR-S14-001` 1.2):** rebuild container backend `d5e1542ae1a9` + web `8b7d34223576`, token `c7c511cb9cb9192e`; `390×844` `?filters=1` toolbar 169px tự cuộn, vùng cuộn bảng 206px, cuộn tới dòng cuối OK, footer 725–835 hiển thị đủ, overflow 0, touch 172/0 bad, 0 console.error; mặc định 390×844 không hồi quy; **Verified**.

- Chuyển `sdlc-developer` xử lý layout mobile khi filter toolbar mở: toolbar phải cuộn/nội bộ hoặc giới hạn chiều cao để vùng bảng còn ≥200px và footer luôn nằm trọn trong `390×844` (không đẩy footer ra ngoài, không để scroller 0px); giữ toggle ≥40px, overflow 0; kiểm lại cả `840×560`/`911×433` filters-open (hiện scroller 139/266px, footer trong viewport — cần không hồi quy).
- QA retest `390×844` mặc định + `?filters=1` + đóng filters, 6 viewport, cập nhật cùng `TR-S14-001` (tăng version, ảnh mới).
- **High — chặn QA Pass/DoD** cho đến khi sửa + retest Pass (hoặc PM/Owner quyết định deviation có ghi nguồn).
- **Dev handoff Fix vòng 2 (2026-12-23):** sửa `plugins/crm/web/src/styles.css` (`@media (max-width: 639px)`: `.crm-dv-toolbar` `max-height: min(11rem, 20dvh)`, `overflow-y: auto`, `overscroll-behavior: contain`) để filter stack mobile tự cuộn trong khung giới hạn, bảng còn vùng cuộn 206px và footer luôn trong viewport; probe local dist xác nhận cuộn tới toàn bộ dòng, touch ≥40px, overflow 0, 0 console.error; không hồi quy `840×560`/`911×433` filters-open. Chờ QA rebuild backend+web, retest cùng `TR-S14-001` (tăng version, ảnh mới) và xác nhận Verified/Closed.
- **PM verification 2026-12-23:** `TASK-816` §4C — đọc diff `.crm-dv-toolbar` mobile `max-height: min(11rem, 20dvh)` + `overflow-y: auto`; Dev probe local dist `390×844` `?filters=1` scroller 206px, cuộn tới cuối, footer 725–835 ≤ 844, touch 156/0 bad; PM `i18n:check` exit 0, `audit:shared-ids` PASS, dist token `87d8c2df8df42cf7`. Trạng thái giữ `Fixed — chờ QA retest`.
