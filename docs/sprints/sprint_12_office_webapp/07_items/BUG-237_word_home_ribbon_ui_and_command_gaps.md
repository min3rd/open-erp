# BUG-237: Ribbon tab Trang chủ (Word) — entry overflow chết, popover neo sai, gallery/Editing bị cắt, icon mờ và thiếu lệnh

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-237` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug (UI + chức năng) |
| **Mức độ** | `High` |
| **Trạng thái** | `Resolved` (Developer — 2026-11-29; QA evidence đã gắn, chờ QA Agent ký `Done`) |
| **Phụ thuộc** | [TASK-526](./TASK-526_word_ribbon_overflow_classic_parity_and_missing_commands.md), [TASK-523](./TASK-523_word_365_web_ui_and_interactions.md) |
| **Owner** | Frontend Developer Agent |
| **Người báo cáo** | Chủ dự án (yêu cầu trực tiếp `2026-11-29`: "sửa giao diện và các chức năng của ribbon trang chủ") |
| **Bằng chứng** | 6 screenshot trong `08_testing/evidence/word-home-ribbon-*.png`; `word-web-365-parity-report.json` |

## 1. Mô tả lỗi & Tác động

Khảo sát trực tiếp ribbon **Trang chủ** (single-line, classic, 1280/1440/1600 px) phát hiện 13 lỗi độc lập, cộng thêm lỗi icon mờ phát hiện khi đối chiếu ảnh 2× (tổng 14). Nhóm nặng nhất làm **lệnh không chạy được** (menu `...` có entry bấm không phản ứng) và **popover mở sai vị trí** đè lên vùng thanh tab; nhóm còn lại làm ribbon lệch Word 365 (gallery bị cắt, nhóm Editing bị ẩn, launcher giả `...`), icon bị mờ/nhạt và thiếu lệnh soạn thảo.

| # | Loại | Lỗi xác nhận | Bằng chứng trước khi sửa |
| :-- | :-- | :-- | :-- |
| 1 | Chức năng | Ở 1440 px nhóm `styles` + `editing` bị ẩn vào nút `...`, nhưng entry “Kiểu đoạn” trong menu **không làm gì** (single-line không render `[data-id="style"]`) | click thật → `afterStyleEntry: null` |
| 2 | Giao diện | Entry “Tùy chọn khác” mở popover tại `(8,8)`, đè thanh tab/tiêu đề, vì trigger đang `display:none` nên `getBoundingClientRect()` = 0×0 | rect `[8,8,176,455]` |
| 3 | Giao diện | Classic 1440: gallery Styles cắt mất card thứ 3 và nút mở gallery (`right=1466` > group right `1273`) | `getBoundingClientRect` |
| 4 | Giao diện | Classic 1440: nhóm `editing` (Tìm/Thay thế/Chọn) bị ẩn dù còn ~167 px trống (reserve cứng 76 px) | `hidden: editing` |
| 5 | Giao diện | Nút launcher nhóm render như dấu `...` ngay trong ribbon single-line, trùng hình với nút overflow thật (2 nút `...` cạnh nhau ở 1440) | ảnh chụp |
| 6 | Giao diện | Card style cắt chữ (“Không giãn cách”); single-line không có chỗ cho gallery ở 1440 | ảnh chụp |
| 7 | Chức năng | Format Painter không có phản hồi armed (không active, không đổi cursor) | `painterActive:false`, `cursor:auto` |
| 8 | Chức năng | Mỗi lần mở tài liệu phát 2 request 404 (`/word-calibration/<hash>.json`, `/samples/<name>-calibration.json`) → 2 `console.error` | console log |
| 9 | Giao diện | Menu căn lề lặp lại “Giảm/Tăng thụt lề” (đã có nút riêng trên ribbon) | popover text |
| 10 | i18n | `office.rb.checklist` = “Danh sách kiểm” (thiếu “tra”); `office.rb.groupOptions` = “Tuỳ chọn nhóm” lệch với “Tùy chọn khác” cùng màn hình | `vi.json` |
| 11 | Chức năng | Single-line thiếu Gạch ngang / Chỉ số dưới / Chỉ số trên trong nhóm Phông chữ | `WORD_SINGLE_LINE_RIBBON.home` |
| 12 | Giao diện | Classic 1440: nhóm `editing` rộng 84 px nhưng hàng nút intrinsic 108 px → nút “Chọn” + caret tràn 6 px ra ngoài border; caption “Chỉnh sửa” thấp hơn đáy ribbon 3 px, đè lên thước | `over:["op-rb-split@1307,167"]`, caption `[167..181]` vs group bottom `178` |
| 13 | Giao diện | **Toàn bộ icon ribbon bị mờ / nhạt**: glyph lấy từ artwork Word viewBox `2048×2048`, riêng Italic/Underline/Strike/Subscript dùng ảnh pixel-trace (`viewBox 0 0 13 14` với hàng trăm `<path d="M5 1h1v1h-1z" fill="rgb(84,84,84)">`) nên ở ô 16 px thành khối xám; các glyph có `fill` cứng màu nhạt | `italic` = `viewBox="0 0 14 14"` + 140 path 1×1 px; `undo`/`paste`/`bold` = `viewBox="0 0 2048 2048"`; ảnh `word-home-icons-before*.png` |

Ghi chú phạm vi: palette **Tô sáng** giữ **6 màu + Không màu** vì Word web dùng đúng 6 màu (khác Word desktop 15 màu); `office.word.style.title` = “Tiêu đề lớn” giữ nguyên theo bản Word VI tham chiếu — hai điểm này **không** phải lỗi.

## 2. Nguyên nhân gốc (File & Dòng mã)

- `plugins/office-webapp/web/src/app/office-webapp.component.ts`
  - `openPopover()` neo theo `event.currentTarget.getBoundingClientRect()`; với entry overflow, trigger nằm trong nhóm `display:none` → rect 0×0 → rơi về `(8,8)`.
  - `ribbonOverflowEntries()` phát `ribbonItem:<id>`; các item là *control* (`style`, `moreHome`, `fontName`, …) không có `[data-id]` riêng nên `runCaretEntry()` click vào khoảng không.
  - `measureRibbonOverflowNow()` trừ cứng `76 px` cho nút hiển thị ribbon → ẩn nhóm `editing` sớm hơn nhu cầu thực ~87 px.
  - `loadDocumentCalibration()` luôn GET `<hash>.json` và fallback `/samples/<stem>-calibration.json` dù file không tồn tại → 404 + `console.error`.
- `plugins/office-webapp/web/src/app/office-webapp.component.html`
  - `@case ('style')` render 3 card cho mọi layout → single-line không đủ chỗ, gallery bị cắt.
  - Popover `align` còn 2 mục thụt lề trùng nút ribbon.
- `plugins/office-webapp/web/src/styles.css`
  - `.op-rb-launcher` hiển thị cả ở single-line (padding-right 26 px bù), trùng hình với `op-rb-overflow`.
  - `.op-rb-styles` classic rộng cố định 202 px/card + `overflow:hidden` của `.op-rb-row` → cắt card và nút gallery.
  - `[data-group='editing']` classic bị ép `width:84px` trong khi hàng nút + caret cần 108 px; body `margin-top:-7px` không đủ cho 3 hàng 26 px + caption 14 px trong hộp 92 px.
- `plugins/office-webapp/web/src/app/core/office/word-ribbon.ts`: `WORD_SINGLE_LINE_RIBBON.home` thiếu `strike`/`subscript`/`superscript`.
- `plugins/office-webapp/web/src/app/core/office/word-ribbon.ts` (`wordIconSvg`) + `word-ms-icons.ts` + `word-ms-icon-fills.ts`: icon ribbon ưu tiên artwork Word 2048×2048 và bộ `fills` (một phần là ảnh pixel-trace 13×14 với `fill` cứng) → ở ô 16 px không thể sắc nét và bị nhạt màu.

## 3. Các bước tái hiện

1. `npm run office:ui:build`, chạy `node plugins/office-webapp/web/scripts/serve-qa.mjs 4399`, mở `http://127.0.0.1:4399/?office=word&qa=1`, nạp `plugins/office-webapp/web/samples/word-authored-sample.docx`.
2. Thu hẹp còn 1280 px → nút `...` xuất hiện; bấm `...` → chọn “Kiểu đoạn”: không có popover nào mở.
3. Chọn “Tùy chọn khác”: popover mở tại góc trên-trái `(8,8)`.
4. Chuyển ribbon sang “Dải công cụ cổ điển” ở 1440 px: gallery chỉ còn 2 card rưỡi, nút gallery tràn khỏi nhóm; nhóm Editing bị ẩn.
5. Đo `.op-rb-group[data-group='editing']`: group 84×92, hàng nút 108 px, caption `bottom = 181` > `group bottom = 178`.

## 4. Kết quả thực tế vs. Kỳ vọng

| Hạng mục | Trước | Sau |
| :--- | :--- | :--- |
| Entry overflow “Kiểu đoạn” | không phản ứng | mở popover `styles` tại `(841,121)`, 11 dòng |
| Entry “Tùy chọn khác” | `(8,8)` | neo dưới trigger: `(897,121)` 176×483, mục đầu “Phông chữ” |
| Single-line 1440 | ẩn `styles` + `editing`, 2 nút `...` | đủ 5 nhóm (right `1367` ≤ `1428`), 0 launcher, 0 overflow |
| Classic 1440 gallery | cắt card 3 + nút gallery tràn | 5 card 64×56 (Thường/Không giãn cách/Tiêu đề lớn/Phụ đề/Tiêu đề 1) + nút gallery trong nhóm |
| Classic 1440 Editing | bị ẩn | hiện, 88×92, caption nằm trong hộp (`164..178`) |
| Console khi mở tài liệu | 2 × 404 | 0 lỗi |
| Single-line Font | thiếu strike/sub/sup | có đủ (28 px/nút), font box 118 px để giữ đủ 5 nhóm |
| Icon ribbon (7 tab) | artwork 2048 + pixel-trace 13×14, nhiều `fill` xám nhạt | 94 glyph Fluent trên lưới 16 px (8 glyph dùng lưới 20 px vì Fluent không có bản 16), 0 icon off-grid/pixel-trace, một `currentColor` cho cả light & dark |
| Mobile 390×844 | — | `documentElement.scrollWidth - clientWidth = 0`, touch target ≥ 40 px |

## 5. Tiêu chí nghiệm thu (AC)

- **AC-1**: Mọi entry của menu `...` thực thi đúng lệnh; control không có `[data-id]` mở đúng popover và **neo dưới ribbon**, clamp trong viewport.
- **AC-2**: Single-line ở ≥1440 px hiển thị đủ 5 nhóm Trang chủ (Clipboard, Phông chữ, Đoạn văn, Kiểu, Chỉnh sửa), không có nút launcher giả `...`; ở 1280 px nhóm dư xuống menu `...` và mọi entry vẫn chạy.
- **AC-3**: Classic 1440 hiển thị đủ 5 style card + nút gallery trong border nhóm; nhóm Editing hiện, nút và caption nằm trọn trong hộp 92 px.
- **AC-4**: Mở tài liệu không phát sinh `console.error`/`pageerror`; không còn request 404 calibration khi hash không được ship.
- **AC-5**: Format Painter có trạng thái armed (nút active, `cursor: copy` trên stages) và tự tắt sau lần bôi đầu tiên.
- **AC-6**: `office:test` 578/578, `i18n:check:strict` 0 missing, `qa-word-web-365-parity.mjs` exit 0 (desktop + mobile 390×844).
- **AC-7**: Mọi icon ribbon/shell là vector trên lưới 16 px (hoặc lưới 20/24 px khi Fluent không có bản 16), dùng `currentColor` để đạt cùng độ tương phản ở light/dark; không còn glyph `viewBox 2048` hoặc ảnh pixel-trace trong ribbon.

## 6. Ghi nhận xử lý (Developer — 2026-11-29)

- **Overflow & popover**: thêm `RIBBON_CONTROL_POPOVERS` + `ribbonMenuAnchor`; `openRibbonCaret()` lưu rect trigger, `ribbonOverflowEntries()` phát `ribbonControl:<control>`, `runCaretEntry()` mở popover qua `openPopoverAt()`; `openPopover()` fallback sang `ribbonAnchorRect()` khi trigger 0×0.
- **Đo lại overflow thích ứng**: `measureRibbonOverflowNow()` chạy 2 lượt `fit(46)` → `fit(80)` (chỉ trả giá nút `...` khi thật sự phải ẩn) thay cho reserve cứng `76`.
- **Single-line**: `@case ('style')` render style pill (`data-id="styles"` + `data-style-pill`) thay 3 card, gallery vẫn nằm trong popover `styles` (11 dòng); ẩn `.op-rb-launcher` (`display:none`), bù bằng mục “Phông chữ” trong `moreHome`; thu font box về 118 px; thêm `strike`/`subscript`/`superscript` vào `WORD_SINGLE_LINE_RIBBON.home`.
- **Classic**: gallery 5 card 64×56 (`width: 362px`, gap 4) + nút gallery 56 px; nhóm `editing` 88×92, caret 16 px, `row { width:100%; min-width:0 }`, body classic `margin-top:-10px` để 3 hàng 26 px + caption 14 px vừa đúng hộp.
- **Format Painter**: class `op-word-painter-armed` trên `.op-word-stage` → `cursor: copy !important` cho mọi phần tử con; nút painter nhận trạng thái active.
- **Calibration 404**: sinh `src/frontend/web/public/word-calibration/manifest.json` (+ bản copy trong `META-INF/resources/word-calibration/`), `loadDocumentCalibration()` chỉ GET khi hash có trong manifest; fallback `/samples/*-calibration.json` chỉ chạy với `?calib=1`.
- **Menu căn lề**: bỏ 2 mục thụt lề trùng.
- **i18n**: `office.rb.checklist` → “Danh sách kiểm tra”, `office.rb.groupOptions` → “Tùy chọn nhóm” trong 4 bản `vi.json` (plugin src, plugin resources, web public, mobile public).
- **Icon sắc nét (yêu cầu bổ sung của chủ dự án)**: thay artwork 2048/pixel-trace bằng **Fluent UI System Icons (MIT, microsoft/fluentui-system-icons)** — chính bộ icon Microsoft dùng cho Office trên web — vendored thành dữ liệu SVG trên lưới 16 px tại `word-ribbon-icons.ts` (94 glyph ribbon + 57 glyph shell), sinh bằng `npm run icons:word` (`scripts/gen-word-ribbon-icons.mjs`); `wordIconSvg()` ưu tiên bộ mới, `uiIcon()` dùng `WORD_UI_ICONS`; path để trống `fill` để luôn ăn `currentColor` (nút màu Phông chữ/Tô sáng/Đổ màu giữ thanh màu bằng `.op-icon-swatch::after`). Chỉ dùng glyph vector của Fluent vì artwork trong sản phẩm Office 365 web là tài sản độc quyền của Microsoft, không thể copy vào repo.

## 7. Kiểm chứng (QA evidence — 2026-11-29)

| Gate | Kết quả |
| :--- | :--- |
| `npm run office:ui:build` | PASS (chỉ còn cảnh báo budget 2,48 MB có sẵn) |
| `npm run office:test` | **578 passed, 0 failed** |
| `npm run i18n:check:strict` | web & mobile **0 missing / 0 extra** |
| `node plugins/office-webapp/web/scripts/qa-word-web-365-parity.mjs` | exit **0**; `pageErrors: []`, `consoleErrors: []`; mobile 390×844 `overflow 0`, `minTouchH 40` |
| Browser 1440×900 single-line | 5 nhóm, `hidden 0`, không nút overflow, strike/sub/sup 28 px, font box 118 px |
| Browser 1440×900 classic | 6 nhóm, Editing 88×92 caption `164..178`, 5 card 64×56 |
| Browser 1280×800 classic | 5 card + nút gallery, `scrollWidth === clientWidth` |
| Browser 1280×800 single-line | 2 nhóm ẩn, menu `...` tại `[1032,119,1200,214]` với `ribbonControl:style`, `ribbonItem:find`, `ribbonControl:moreHome` |
| Browser 390×844 | `pageOverflowX 0`, `minTouchH 40` |
| Screenshot | `word-home-ribbon-single-1440.png`, `word-home-ribbon-classic-1440.png`, `word-home-ribbon-classic-1280.png`, `word-home-ribbon-overflow-1280.png`, `word-home-ribbon-more-options-1280.png`, `word-home-ribbon-mobile-390x844.png` |
| Icon (2× capture) | `word-home-icons-before.png` / `word-home-icons-before-font.png` (trước) vs `word-home-icons-after-classic.png` / `word-home-icons-after-single.png` / `word-home-icons-after-font.png` (sau) |
| Icon audit | Quét DOM cả 7 tab: `0` svg có `viewBox` 2048, `0` svg nhiều hơn 6 path; Home classic 33/39 icon trên lưới 16 (6 còn lại là 20 px: grow/shrink/justify/border/margins/size) |

QA Agent cần ký `Done` sau khi đối chiếu bộ screenshot trên với capture Word 365 trong `08_testing/evidence/word-ui-365-ribbon-home*.png`.
