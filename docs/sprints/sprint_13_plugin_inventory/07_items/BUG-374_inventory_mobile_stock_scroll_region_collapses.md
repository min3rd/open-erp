# [BUG-374] Mobile 390×844: vùng cuộn bảng Tồn kho chỉ 45px, thu viewport 720px thì về 0px

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint | BUG-374 / Sprint 13 — rework 2 QA (2026-12-16) |
| Severity / trạng thái | **High** / **Verified/Done (QA retest Pass tại TR-S13-001 4.1, re-verify Pass tại 4.2)** — PM đối soát đóng item; sidebar Core 218px/nút 28×28 vẫn C1 riêng |
| Reporter / owner-agent | `sdlc-qa` / `sdlc-developer` |
| AC / dependency | AC-18 (bảng scroll nội dung, sticky header/footer), AC-20 (Dual-Mode render) / `DES-UI-S13-001` 0.5 §11.1, §12.2 #1 |
| Input / baseline | HEAD `f5bbe582` + working tree rework 2; `.tmp/s13-rework2-visual-metrics.json` (FL-13), `.tmp/s13-ui-diagnosis-metrics.json` (trước sửa), ảnh `evidence/diagnosis-2026-12-16/inventory-stock-mobile.png` và `evidence/rework2-2026-12-16/FL-13-step-01-visual-stock-layout-mobile.png` |

## 1. Số đo trước / sau

| Chỉ số | Trước sửa (diagnosis 10:04, HEAD `f5bbe582`) | Sau rework 2 (QA 10:59, FL-13) | Kỳ vọng |
| :--- | :--- | :--- | :--- |
| Mobile `/stock` vùng cuộn | `MAIN` client 582 / scroll 788; bảng `679px` bị cắt `289px`, bắt đầu `y=639` | `#inventory-stock-scroll` **clientHeight=45px**, scrollHeight=1740px, bottomGap=1668px, tỉ lệ bảng/viewport **0.017** | Bảng + footer phủ vùng nội dung, tỉ lệ đáng kể, không chỉ 1 dòng |
| Resize `390×844 → 390×720` | — | clientHeight `45 → 0` → FL-13 mobile bước 03 **Fail** (`resize did not shrink scroll region 45->0`) | Chiều cao co tương ứng nhưng vẫn >0, thead dính |

## 2. Bước tái hiện

1. Mobile emulation `390×844`, mở `/settings/apps/inventory/apps/inventory/stock?size=100` (38 dòng tồn thật).
2. Đo `.inventory-table-scroll.clientHeight/scrollHeight` và `getBoundingClientRect()`.
3. Đổi viewport còn `390×720`, đo lại.

**Kỳ vọng:** vùng dữ liệu đủ cao để đọc/cuộn; sau resize vùng bảng co nhưng không biến mất; footer dính đáy (DES-UI §11.1 #9/#10, §12.2 #1).

**Thực tế:** 45px (~1 dòng) tại 844px, 0px tại 720px; dữ liệu 1740px bị ép trong 45px. Sticky "sticky-ok" trong step 02 chỉ có ý nghĩa hình thức vì vùng cuộn gần như không tồn tại — **không được coi là nghiệm thu thị giác**.

## 3. Phân tích

Màn `/warehouses` cùng baseline đo được `clientHeight=366px` (scroll 525) — tốt hơn nhiều; vậy lỗi tập trung vào chuỗi flex của màn `/stock` (nhiều toolbar/tab/filter hơn) làm `.inventory-table-scroll` bị ép. Sidebar Core mở rộng (C1, ngoài scope plugin) góp phần nhưng không giải thích được sự khác biệt giữa hai màn.

## 4. Bằng chứng

- `.tmp/s13-rework2-visual-metrics.json`: `screens["mobile-stock"].layout`, `screens["mobile-warehouses"].layout`, `resize.mobile`, `sticky.mobile`.
- `.tmp/s13-rework2-browser-results.json`: FL-13/mobile/step-01 (Pass nhưng số đo 45/1740), step-03 Fail, step-02 sticky "ok" với vùng 45px.
- Ảnh full-viewport FL-13 mobile trong `evidence/rework2-2026-12-16/` (nhúng TR 4.0) + ảnh before `baseline-inventory-stock-mobile.png`.

## 5. Điều kiện Done

- Mobile 390×844: `/stock` vùng cuộn đủ cao (không phải 45px), resize 720 vẫn >0; sticky đo thật `scrollTop>=60`, `|headDeltaTop|<=1`; QA retest FL-13 mobile step 01/03 Pass với số đo và ảnh mới trong TR canonical.

## 6. Triển khai Developer (2026-12-16, DES-UI 0.5 §11.10.2)

- `inventory-data-view.component.html`: thêm class plugin-owned `inventory-stats`, `inventory-section-bar`, `inventory-filters`, `inventory-filter-field` (không đổi stable ID, không API/route).
- `styles.css` mobile (`max-width:639px`): ẩn stat cards + section bar; filter row thành dải cuộn ngang một hàng (`flex-nowrap`, `overflow-x:auto`, padding/gap co); `.inventory-table-scroll { min-height: 30vh }` — floor thực tế (844→~253px, 720→~216px, đều ≥120) nhưng **tỷ lệ theo vh** nên resize vẫn co (`h1<h0`), footer vẫn `shrink-0` dính ngoài vùng cuộn. Chọn `30vh` thay đề xuất `min(40vh,240px)` vì bản đề xuất bị chạm trần 240px ở cả 2 viewport → resize không co, assertion QA `h1<h0` fails.
- `/warehouses` vẫn giữ filter/id/stats nguyên (chỉ bị ảnh hưởng bởi rule mobile dùng chung cho filter wrap, không làm xấu màn 366px). Sidebar Core 218px / nút 28×28 vẫn C1 ngoài scope.
- Kiểm chứng Dev: build EXIT 0; static check rule CSS hiện diện; **số đo clientHeight thực tế/chụp ảnh: Not Run** — QA đo FL-13 step 01/03 trong TR canonical (xem §7).

## 7. QA retest TR-S13-001 4.1 (2026-12-16) — Pass / Verified

- Dataset sticky riêng KHO-VIS/SP-VIS: `sticky` seed tạo **33 dòng tồn** (`state.stickyDataset`, `/stock?size=100&warehouse_id=<KHO-VIS>`), KHO-HCM giữ 37 dòng, không rò rỉ.
- FL-13 **mobile** step 01/02/03/04/05 **đều Pass** (10/10 cả 2 mode). Số đo `.tmp/s13-rework2-visual-metrics.json`:
  - `/stock` mobile `scrollRegion.clientHeight` **344px** (trước: 45px) ≥120; `scrollHeight=1515`, `hasRowsToScroll=true`; `rowCount=33`.
  - Resize `390×844 → 390×720`: `scrollClientHeightBefore=344 → After=220px` (**>0**, trước: 45→0).
  - Sticky `verdict=sticky-ok`, `scrolledBy=220` (≥60), `headDeltaTop=-1`, `footDeltaTop=0` (|Δ|≤1); footer dính dưới vùng cuộn.
  - `touchCriterion.mobile.applicable=true`, `under40Count=0`; desktop `result="N/A — high-density 36px có chủ đích"`.
- Ảnh full-viewport: `FL-13-step-01-visual-stock-layout-mobile.png`, `FL-13-step-02-visual-sticky-(before-scroll|scroll)-mobile.png`, `FL-13-step-03-visual-resize-mobile.png` (nhúng TR 4.1 §4); đối chứng `baseline-inventory-stock-mobile.png` (45px trước sửa).
- Kết luận: tiêu chí Done đạt → **Verified/Done**. Sidebar Core 218px và nút 28×28 vẫn là C1/ngoài write scope plugin (ghi dependency cho PM), không cản nghiệm thu plugin.

## 8. Re-verify TR-S13-001 4.2 (2026-12-16) — vẫn Pass

- Chạy lại `flows` trên bundle CSS mới (`styles.css` md5 `503db0f7…`, breadcrumb viewport fix); dataset sticky KHO-VIS 33 dòng giữ nguyên, không re-seed.
- FL-13 **mobile** 01/02/03 lại **Pass**: `.tmp/s13-rework2-visual-metrics.json` `mobile-stock.scrollRegion.clientHeight=344px` (≥120), `scrollHeight=1515`, `hasRowsToScroll=true`; resize `390×844 → 390×720` `344 → 220px (>0)`; sticky `verdict=sticky-ok scrolledBy=220 headDeltaTop=-1 footDeltaTop=0`. FL-13 desktop 01/02/03 cũng Pass (`597 → 317px`).
- Giữ **Verified/Done**; sidebar Core/nút 28×28 vẫn C1 riêng. Bằng chứng: TR 4.2 §4/§5.2, ảnh `FL-13-step-01/02/03-visual-*-mobile.png`.

## 9. Re-verify TR-S13-001 4.3 (2026-12-16) — vẫn Verified/Done

- Bundle không đổi (`styles.css` md5 `503db0f7cc539ce4bb6e19de8e26f825` = served/source), health 200, login 200; dataset sticky KHO-VIS/SP-VIS **33 dòng** giữ nguyên sau re-seed `phase1`/`phase2` (không xoá, không abort guard).
- FL-13 **mobile** bước 01/02/03 **Pass**: `/stock?size=100&warehouse_id=KHO-VIS` `scrollRegion.clientHeight=344px` (≥120), `scrollHeight=1515px`, `hasRowsToScroll=true`, `rowCount=33`; resize `390×844 → 390×720` `344 → 220px (>0)`; sticky `verdict=sticky-ok scrolledBy=220 headDeltaTop=-1 footDeltaTop=0`. Desktop cùng 3 bước Pass (`597 → 317px`).
- Số đo trong `.tmp/s13-rework2-visual-metrics.json` (`screens['mobile-stock']`, `sticky.mobile`, `resize.mobile`, `expected`/`actual`); ảnh full-viewport `FL-13-step-01/02/03-visual-*-{desktop,mobile}.png` nhúng TR 4.3 §4.
- Kết luận: **Verified/Done**; sidebar Core 218px/nút thu gọn 28×28 vẫn C1/ngoài write scope plugin, ghi dependency cho PM.
