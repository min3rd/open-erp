# [BUG-366] Mobile 390×844: header bảng cuộn theo trang, bảng vượt khung, tab bị cắt, sidebar mở full-width

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint | BUG-366 / Sprint 13 — rework 2 (2026-12-16) |
| Severity / trạng thái | **High** / **Verified — Done (historical)** — PM reconciliation 2026-12-22 (xem ghi chú cuối file) |
| Reporter / owner-agent | `sdlc-pm` (chẩn đoán browser thật) / `sdlc-developer` |
| AC / dependency | AC-18, AC-20 / `DES-UI-S13-001` bản mới · `REFACTOR-13` |
| Input / baseline | `.tmp/s13-ui-diagnosis-metrics.json` (capture 2026-12-16T03:00Z, HEAD `f5bbe582`); ảnh `08_testing/evidence/diagnosis-2026-12-16/inventory-stock-mobile.png`, `inventory-warehouse-mobile.png` |

## 1. Bằng chứng nhìn thấy được (Mobile emulation `390×844`, isMobile/hasTouch)

- Sidebar Core mở rộng **full-width 390×218px** (`y=44..262`), chiếm ~26% viewport trước khi vào nội dung plugin.
- Plugin tab strip: `scrollWidth=972px` / `clientWidth=374px` → **bị cắt ngang**, người dùng không thấy đủ 10 tab; không có indicator cuộn rõ ràng.
- Bảng: `x=9, w=679px` trên viewport `390px`; cột bị ép gập dòng (mã `KHO-CT`, tên kho, trạng thái gập 2–3 dòng). Cuộn trang `206px`: header bảng `top 639 → 433`, footer `1232 → 1026` — **header/footer cuộn đi cùng trang**, vi phạm Sticky Table. Scroll container thực tế là `MAIN.flex-1.overflow-y-auto` của host, không phải `.inventory-table-scroll` do plugin sở hữu.
- `safeArea.bottomBarPaddingBottom = 0px` ở footer plugin và thanh điều hướng → thiếu `env(safe-area-inset-bottom)`.
- Bảng bắt đầu ở `y=639` (dưới 3/4 màn) — người dùng thấy sidebar/filter trước, dữ liệu bị đẩy xuống dưới màn hình.

## 2. Yêu cầu sửa

- Mobile: thu gọn sidebar mặc định (không chiếm full-width), tab strip cuộn được trong wrapper có chỉ báo hoặc wrap； đảm bảo 10 tab tới được bằng thao tác vuốt/không bị cắt mù.
- Data view mobile nằm trọn trong vùng scroll riêng của plugin: `thead` sticky trong chính vùng đó; kiểm bằng cuộn thật (`headDeltaTop≈0`). Không để `MAIN` của host cuộn thay.
- Bảng: dùng `min-width` hợp lý cho số cột tối thiểu + horizontal scroll trong `.inventory-table-scroll`; ô `white-space:nowrap` + ellipsis/toolip cho mã/tên/trạng thái thay vì gập chữ; badge không gập dòng.
- Safe-area: padding-bottom `env(safe-area-inset-bottom, 0px)` cho footer/plugin bottom bar, scope trong plugin.
- Giữ stable ID và fallback row-menu `>=40px` cho context menu.

## 3. Điều kiện Done

- Capture lại `390×844` sau sửa: sidebar thu gọn, tab strip vuốt tới tab cuối, header dính khi cuộn nội dung, không gập dòng ô dữ liệu, `overflow` trang = 0, touch target plugin-owned `>=40px`.
- QA đo trước/sau và nhúng ảnh đối chứng vào **một TR canonical** `TR-S13-001` bản mới; không dùng lại ảnh 3.1 làm bằng chứng.

## 4. Triển khai Developer (2026-12-16)

- Trạng thái: **In Review** — đã sửa code/build, chờ QA; KHÔNG tự đánh Pass/Done.
- Baseline: HEAD `f5bbe582` + working tree rework 2 (chưa commit). Input: `DES-UI-S13-001` 0.5, `.tmp/s13-ui-diagnosis-metrics.json`.
- File đã sửa: `plugins/inventory/web/src/styles.css` (nav `overscroll-behavior-x: contain`, edge mask mobile, bảng `width: max-content/min-width:100%`, touch floor mobile, th 12px); `plugin-index.html` (`viewport-fit=cover`); chuỗi flex ở `inventory-list-screen.component.html` + `inventory-data-view.component.{ts,html}`.
- Kiểm chứng đã chạy: `npm run inventory:ui:build` EXIT 0 (log `.tmp/s13-rework2-build.log`); static self-check 0 native control / 0 inline template / 0 `fetch(` / 0 emoji / 0 `unknown-` / 0 raw FEFO-FIFO label (log `.tmp/s13-rework2-static-check.log`).
- Chưa chạy: QA Dual-Mode browser, sticky đo thật, ảnh nghiệm thu — thuộc `TASK-665` / `sdlc-qa`.
- Ghi chú: Sidebar Core full-width 218px và nút thu gọn 28×28 là C1 ngoài scope; plugin bảo đảm nội dung nằm trong vùng scroll riêng.

## PM reconciliation 2026-12-22 — Sprint 13 closure readiness

- **Trạng thái hiện hành:** Verified — Done (historical). `REV-S13-004` 1.0 PASS phạm vi P0 ghi `BUG-365..376`/`REFACTOR-13` Verified/Done; `TR-S13-001` 4.4 Pass 198/198; UI sau đó được tái chuẩn hóa bởi Rework 4/5.
