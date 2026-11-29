# BUG-238: Layout tổng thể + ribbon 9 tab còn lại (Word) — dải công cụ bị cắt, tab cổ điển mất ~40 % lệnh, 19/34 control không có dispatcher, thiếu tab Vẽ/Thiết kế/Thư tín

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-238` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug (UI + chức năng) |
| **Mức độ** | `High` |
| **Trạng thái** | `Resolved` (Developer — 2026-11-29; QA evidence đã gắn, chờ QA Agent ký `Done`) |
| **Phụ thuộc** | [BUG-237](./BUG-237_word_home_ribbon_ui_and_command_gaps.md), [TASK-523](./TASK-523_word_365_web_ui_and_interactions.md), [TASK-526](./TASK-526_word_ribbon_overflow_classic_parity_and_missing_commands.md) |
| **Owner** | Frontend Developer Agent |
| **Người báo cáo** | Chủ dự án (yêu cầu trực tiếp `2026-11-29`: "chỉnh sửa layout tổng thể và các ribbon của các tab còn lại") |
| **Bằng chứng** | 21 screenshot `08_testing/evidence/word-ui-365-tab-*.png` (10 tab × classic/single-line @1440 + mobile 390) và `word-web-365-parity-report.json` |

## 1. Mô tả lỗi & Tác động

Sau khi tab **Trang chủ** được sửa ở `BUG-237`, khảo sát trực tiếp 9 tab còn lại (single-line và classic, 1440 px) cho thấy lỗi **mang tính hệ thống của layout engine**, không phải lỗi từng control: dải công cụ cắt mất nội dung, tab cổ điển chỉ còn một phần lệnh so với Word 365, gần 2/3 control không có phản hồi khi bấm, và bộ tab vẫn thiếu 3 tab Word 365 có sẵn.

| # | Loại | Lỗi xác nhận | Bằng chứng trước khi sửa |
| :-- | :-- | :-- | :-- |
| 1 | Giao diện | Single-line cao **44 px** nhưng nội dung cần **60 px** (`scrollHeight 60`), lại bị `overflow:hidden` → đáy glyph và caret bị cắt ở mọi tab | `scrollHeight 60` vs `clientHeight 44` |
| 2 | Giao diện | Các tab khác Trang chủ có nhóm **tràn/cắt** trong dải 44 px (mỗi tab một kiểu: Chèn mất nhóm cuối, Tham chiếu mất hàng chú thích, Bố cục mất 3 hàng) | `group.right > band.right`, `offsetHeight` |
| 3 | Chức năng | Tab cổ điển **mất ~40 % lệnh**: `wordClassicGroups()` lấy lại item của dải một dòng (tập con) thay vì tập desktop `WORD_RIBBON` → ví dụ Chèn classic thiếu hẳn 2 nhóm, Tham chiếu thiếu 2 lệnh chú thích, Bố cục thiếu 6 lệnh thiết lập trang | so `data-id` classic vs `WORD_RIBBON` |
| 4 | Chức năng | **19/34** control grep được nhưng **không có dispatcher**: bấm không phản hồi (không popover, không action) — rơi vào `@case` mặc định | quét `RIBBON_CONTROL_POPOVERS`/`RIBBON_CONTROL_ACTIONS` vs `data-id` |
| 5 | Chức năng | Bộ tab dừng ở **7 tab**, thiếu **Vẽ / Thiết kế / Thư tín** so với Word 365 (10 tab); không có chỗ cho 3 tab này dù engine đã có ink/theme/mailings | `WORD_WEB_BASE_TABS.length = 7` |
| 6 | Giao diện | Classic nhóm không khai báo `row`: mọi item dồn vào **một hàng `nowrap`** → nhãn co lại và **chồng lên nhau**. Cụ thể: Bố cục `pageSetup` render thành dãy chip combobox (Lề/Hướng giấy/Khổ giấy/Cột cao 19 px, chữ đè lên nhau), Xem lại `reviewComments` nhãn "Bình luận/Đánh dấu" chồng nhau, Tham chiếu `notes` bị cắt hàng thứ 3, Bố cục còn 1 ô "Tùy chọn cột" có viền lạ | ảnh `tmp-classic-layout.png`, đo `over:["op-rb-split@…"]` |
| 7 | Giao diện | Nhóm **Sắp xếp** (Bố cục) và **Kiểm tra/Tracking** (Xem lại) cao 18–19 px/hàng thay vì 24 px chuẩn Word → icon và nhãn sát nhau, baseline lệch giữa các cột | `h:18`, pitch 19 px |
| 8 | Chức năng | `<select>` Thu phóng (tab Xem) luôn hiển thị **50 %** dù tỉ lệ thật khác, vì `<option>` không có `[selected]` nên browser giữ option đầu | `zoom() = 100` nhưng select value `50` |
| 9 | i18n | Mục "không có trên web" của các lệnh desktop-only chưa có key `office.rb.notOnWeb` → hiện raw key ở 10 tab | `vi.json` thiếu key |
| 10 | Giao diện | Chiều cao chrome không đồng bộ: ribbon classic khai 92 px trong khi nội dung cần 104 px (caption bị ép ra ngoài, đè thước), thước 18 px và status bar 26 px lệch so với Word | `band 92` vs `scrollHeight 104` |

Ghi chú phạm vi: yêu cầu được duyệt là **ribbon + chrome + vùng trang** với mức **parity_plus** — bổ sung 3 tab còn thiếu và bỏ giới hạn 7 tab, **không** mở rộng sang gallery sâu của từng tab mới (xem mục 8).

## 2. Nguyên nhân gốc (File & Dòng mã)

- `plugins/office-webapp/web/src/app/core/office/word-ribbon.ts`
  - `wordClassicGroups()` dựng nhóm cổ điển từ item của `WORD_SINGLE_LINE_RIBBON` (tập con dành cho dải một dòng) rồi vá từng nhóm bằng `CLASSIC_EXTRA_ITEMS` → classic **không bao giờ** đạt tập lệnh desktop `WORD_RIBBON`, và mọi lần thêm lệnh phải vá tay 2 nơi.
- `plugins/office-webapp/web/src/app/office-webapp.component.html`
  - Không có binding nào cho kiểu xếp **cột** của Word; mọi nhóm dùng `.op-rb-row` (`flex-wrap: wrap` hàng ngang) nên nhóm không khai báo `row` bị dồn 1 hàng.
  - `[class.op-rb-large]` thiếu ở 8 `@case` (marginsMenu, orientationMenu, pageSizeMenu, columnsMenu, breaksMenu, pageColorMenu, markup, zoom) → tile lớn render như chip 19 px.
  - `<option>` của `zoom` thiếu `[selected]`.
- `plugins/office-webapp/web/src/app/office-webapp.component.ts`
  - `WORD_WEB_BASE_TABS` chỉ 7 tab.
  - `RIBBON_CONTROL_POPOVERS`/`RIBBON_CONTROL_ACTIONS` phủ 15/34 control; `runCaretEntry()` không có nhánh cho các control còn lại.
  - `measureRibbonOverflowNow()` đo theo hàng ngang nên không phát hiện tràn **dọc** của dải 44 px.
- `plugins/office-webapp/web/src/styles.css`
  - `.op-ribbon-word` single-line: `height: 44px` + `overflow: hidden` nhưng nội dung (icon 20–24 + nhãn + caret) cần 60 px.
  - Classic: nhóm bị ép `width`/`height` cứng theo từng `data-group`; `flex: 0 0 Npx` đặt trên `.op-rb` lại là **width** khi nằm trong `.op-rb-split` (row-direction) → nút bị bóp ngang thay vì cao 72 px.
  - Còn rule legacy `.op-shell-word … .op-rb-group[data-group='reviewComments'] .op-rb-row { flex-wrap: nowrap }` (5 class) và `top: -11px` từ thời sửa tay tab Xem lại/Tham chiếu.
- `src/frontend/*/public/i18n` + `plugins/office-webapp/src/main/resources/…/i18n` (4 bản mirror): thiếu `office.rb.notOnWeb`.

## 3. Các bước tái hiện

1. `npm run office:ui:build`, `node plugins/office-webapp/web/scripts/serve-qa.mjs 4399`, mở `http://127.0.0.1:4399/index.html`, nạp `plugins/office-webapp/web/samples/qa-formats-rich.docx`.
2. Đo `document.querySelector('.op-ribbon-word').scrollHeight` → **60** trong khi `clientHeight` **44**; chuyển tab Chèn → nhóm cuối nằm ngoài `right` của band.
3. Bấm nút hiển thị ribbon → "Dải công cụ cổ điển": tab Bố cục hiện 4 chip `Lề/Hướng giấy/Khổ giấy/Cột` cao 19 px với nhãn chồng nhau; tab Tham chiếu thiếu hàng chú thích thứ 3.
4. So `[data-group]` của classic với `WORD_RIBBON.insert` → classic thiếu 2 nhóm, thiếu 11 lệnh.
5. Bấm lần lượt 34 control ở 7 tab → 19 control không mở popover và không đổi trạng thái.
6. Tab Xem: `select` Thu phóng hiển thị 50 % trong khi `zoom()` = 100 %.

## 4. Kết quả thực tế vs. Kỳ vọng

| Hạng mục | Trước | Sau |
| :--- | :--- | :--- |
| Dải single-line | 44 px, nội dung 60 px, cắt đáy | 44 px, `clip:false` ở **10/10 tab**, nhãn bị cắt `0` |
| Dải classic | 92 px (ép), caption đè thước | **104 px**, `clip:false` 10/10 tab, `classicRadius 8`, `classicOverflow 0` |
| Bộ tab | 7 tab | **10 tab** (thêm Vẽ, Thiết kế, Thư tín) — `tabCount 10` trong gate |
| Lệnh classic | tập con của single-line | dùng đúng tập desktop `WORD_RIBBON`; **42 nhóm / 216 control** trên 10 tab |
| Dispatcher control | 15/34 | **35 control, 31 popover + 5 action**, `uncapturedGroups 0`, `commands 252` |
| Nhóm kiểu Word | 1 hàng `nowrap`, nhãn chồng | xếp **cột** (1 tile lớn hoặc 3 hàng 24 px / cột), `74 px`/cột |
| Nhóm Sắp xếp / Tracking | hàng 18–19 px | hàng 24 px, cột 74 px |
| Thu phóng | luôn 50 % | đúng `zoom()` hiện tại |
| i18n | thiếu `office.rb.notOnWeb` | đủ 13 locale × 4 bản mirror (`i18n:check:strict` 0 missing) |
| Mobile 390×844 | band tràn | `overflow 0`, `minTouchH 40`, `minTouchW 40` |

## 5. Tiêu chí nghiệm thu (AC)

- **AC-1**: Ở cả hai chế độ (single-line 44 px, classic 104 px), **10/10 tab** render đủ nhóm, không cắt nội dung (`clip:false`), không nhãn bị cắt, caption không đè thước.
- **AC-2**: Tab classic dùng đúng tập lệnh desktop `WORD_RIBBON` (không còn tập con của single-line, không còn `CLASSIC_EXTRA_ITEMS` vá tay); mọi nhóm xếp theo cột như Word, nhãn không chồng lấn.
- **AC-3**: Mọi control ribbon có dispatcher: hoặc mở popover, hoặc chạy action; audit tĩnh `qa-ribbon-audit.mjs` trả `uncapturedGroups 0`, `failures []`.
- **AC-4**: Bộ tab = 10 tab Word 365 (Trang chủ, Chèn, Vẽ, Thiết kế, Bố cục, Tham chiếu, Thư tín, Xem lại, Xem, Trợ giúp) và tab ngữ cảnh (Bảng) vẫn xuất hiện khi chèn bảng.
- **AC-5**: Mọi chuỗi mới (kể cả trạng thái "không có trên web") đi qua i18n ở 13 locale × 4 bản mirror; `i18n:check:strict` **0 missing / 0 extra**.
- **AC-6**: Mobile 390×844 không tràn ngang (`overflow 0`), touch target ≥ 40 px, 0 `console.error`.
- **AC-7**: `office:ui:build` PASS, `office:test` **578/578**, `qa-word-web-365-parity.mjs` exit **0**.

## 6. Ghi nhận xử lý (Developer — 2026-11-29)

- **Layout engine viết lại (`styles.css`)**: dải single-line `grid` 44 px + caption ghim đáy; dải classic **104 px** (body 74 px + caption 16 px), thước 18 px, status bar 26 px; bỏ toàn bộ `width`/`height` cứng theo `data-group` và các hack `top: -11px`, `flex-wrap: nowrap` legacy.
- **Xếp cột kiểu Word (`.op-rb-row-flow`)**: `flex-flow: column wrap; height: 74px` → mỗi cột chứa 1 nút lớn (72–74 px) hoặc 3 hàng 24 px; `ribbonRowFlow(group)` bật cho nhóm không khai báo `row` và tắt với `RIBBON_FLOW_EXCLUDED_GROUPS` (`styles`, `tableStyle`, `tableStyleOptions`, `pictureStyle`, `pictureStyles`) để giữ gallery.
- **`CLASSIC_GROUP_OVERRIDES` (`word-ribbon.ts`)**: Bố cục `pageSetup` → 4 tile lớn (Lề, Hướng giấy, Khổ giấy, Cột) + 3 hàng phụ; Bố cục `paragraphLayout` → 4 metric spinner + nút giãn cách; Tham chiếu `notes` → 2 tile + 3 hàng. `CLASSIC_EXTRA_ITEMS` và `wordClassicGroups()` cũ **đã xoá** — classic lấy thẳng từ `WORD_RIBBON`.
- **10 tab**: thêm `draw`, `design`, `mailings` vào `WORD_WEB_BASE_TABS` với nhóm lấy từ dữ liệu ribbon có sẵn (Bút; Định dạng tài liệu + Nền trang; 5 nhóm Trộn thư).
- **Phủ dispatcher**: `RIBBON_CONTROL_POPOVERS` + `RIBBON_CONTROL_ACTIONS` mở rộng (thêm `spacing`, `hyphenation`), `runCaretEntry()` xử lý nhánh toggle; audit tĩnh `qa-ribbon-audit.mjs` chặn hồi quy.
- **Tiles lớn**: `[class.op-rb-large]` gắn cho 8 `@case` menu/tile; CSS tile 72 px căn giữa (`justify-content/align-content: center`), bỏ `flex: 0 0 Npx` trên `.op-rb` (nguyên nhân bóp ngang trong `.op-rb-split`).
- **Thu phóng**: `[selected]="value === zoom()"`.
- **i18n**: thêm `office.rb.notOnWeb` cho 13 locale × 4 bản mirror.
- **Gate mở rộng**: `qa-word-web-365-parity.mjs` thêm `ribbonTabsCheck` (10 tab × 2 chế độ: chiều cao, `clip`, nhãn bị cắt, caption), `tabCount === 10`, `classicInsertCommands`; bằng chứng per-tab `word-ui-365-tab-*.png`.

## 7. Kiểm chứng (QA evidence — 2026-11-29)

| Gate | Kết quả |
| :--- | :--- |
| `npm run office:ui:build` | PASS |
| `npm run office:test` | **578 passed, 0 failed** |
| `npm run i18n:check:strict` | web & mobile **0 missing / 0 extra** |
| `node plugins/office-webapp/web/scripts/qa-ribbon-audit.mjs` | exit **0** — `controls 35`, `popoverControls 31`, `actionControls 5`, `items 261`, `commands 252`, `labelKeys 121`, `uncapturedGroups 0`, `failures []` |
| `node plugins/office-webapp/web/scripts/qa-word-web-365-parity.mjs` | exit **0** — `ribbonTabsCheck`: 10 tab × {classic **104 px**, single **44 px**} đều `clip:false`, `labelClip 0`, `bad []`; `classicCheck 104`/`radius 8`; `classicOverflow 0`; `tableInsertedCheck` bảng **1 → 2** + tab ngữ cảnh "Bảng"; `pageErrors []`, `consoleErrors []` |
| Browser 1440×900 classic | 42 nhóm / 216 control trên 10 tab; `pageSetup` 4 tile 72 px + 3 hàng 24 px; Bố cục 5 nhóm, Tham chiếu 5, Xem lại 5, Thư tín 5, Xem 5 |
| Browser 1440×900 single-line | 10/10 tab cao 44 px, không cắt, không có nút overflow sai |
| Browser 390×844 | `overflow 0`, `minTouchH 40`, `minTouchW 40`, 21 nút hiển thị |
| Screenshot | `word-ui-365-tab-{home,insert,draw,design,layout,references,mailings,review,view,help}-1440.png` và `…-1440-single.png` (20 ảnh) + `word-ui-365-tab-mobile-390.png`, `word-ui-365-tab-mobile-390-full.png` |

QA Agent cần đối chiếu bộ 21 ảnh trên với capture Word 365 trong `08_testing/evidence/word-ui-365-*.png` rồi ký `Done`.

## 8. Tồn đọng đã biết (ngoài phạm vi đã duyệt)

> **Cập nhật 2026-11-29 (BUG-239/TASK-534)**: 4 tồn đọng dưới đây đã xử lý — tab **Vẽ** nay có 3 nhóm (Bút / Chọn / Công cụ nét), tab **Thiết kế** có gallery Kiểu + giãn cách dòng (3 nhóm), Trộn thư chạy **wizard 4 bước** đồng bộ `?mergeStep=`, và nhóm **Văn bản** của tab Chèn hiển thị đủ tại 1440 px. Xem [TASK-534](./TASK-534_word_draw_design_mailings_depth_and_insert_overflow.md) và [BUG-239](./BUG-239_word_panel_shell_overlay_and_editor_layout.md).

- Tab **Vẽ** trước đây chỉ có nhóm **Bút** (13 control) — đã bổ sung nhóm Chọn (Chọn, Chọn bằng lasso) và nhóm Công cụ nét (Vẽ bằng chuột/cảm ứng, Thước, Xoá nét).
- Tab **Thư tín** có đủ 5 nhóm; wizard Trộn thư đã chạy trọn 4 bước.
- Tab **Thiết kế** đã có gallery Kiểu; dữ liệu theme/Designer thật của Word 365 vẫn chưa có (tồn đọng chuyển sang TASK-534 §6).
- Insert ở đúng 1440 px đã hiển thị đủ 8 nhóm; tồn đọng chuyển sang TASK-534 §6 chỉ còn canvas nét độc lập và mail-merge hàng loạt.
