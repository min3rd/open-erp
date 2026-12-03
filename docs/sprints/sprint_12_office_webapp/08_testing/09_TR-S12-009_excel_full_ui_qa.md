# TR-S12-009: QA toàn diện Excel Web bằng thao tác thật & Kiểm toán thị giác — 10 BUG + 1 FEAT / 8 TASK ghi nhận

> **Cập nhật `2026-12-03`**: Toàn bộ item trong báo cáo này đã được sửa và QA sign-off tại [TR-S12-011](./11_TR-S12-011_excel_defect_fix_signoff.md) — **Excel gate PASS**. Nội dung dưới đây giữ nguyên làm baseline lịch sử.

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `TR-S12-009` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Test Report (QA thao tác thật trên giao diện + Visual audit + Coverage gap audit) |
| **Ngày chạy** | `2026-12-01` |
| **Người chạy** | QA Agent |
| **Yêu cầu gốc** | Chủ dự án: *"QA và test lại toàn bộ giao diện, chức năng của excel. Thao tác tất cả chức năng trên giao diện. Viết bug/task/feature còn thiếu, chưa đạt."* |
| **Tài liệu đối chiếu** | [TASK-475](../07_items/TASK-475_excel_canvas_grid_web_worker_calc.md) (`475-F01`–`F62`), [AUDIT-S12-001](../03_benchmarks/04_AUDIT-S12-001_m365_web_command_coverage.md) (`X-A01`–`X-A35`), [BENCH-S12-003](../03_benchmarks/03_BENCH-S12-003_m365_feature_matrix.md) |
| **Phạm vi** | Excel Web (8 tab: `Trang chủ` → `Trợ giúp`, Classic + Single-Line, Formula Bar, Canvas Grid, Panels, Popovers, Context Menu, Sheet Tabs, Viewing Mode, Route-Driven State, Export `.xlsx`/`.csv`, Desktop `1440×900` & `1280×800`, Dark Mode, Mobile `390×844` cảm ứng) |
| **Phương pháp** | **Thao tác người dùng thật 100% qua CDP** (`Input.dispatchMouseEvent` có kiểm tra `elementFromPoint`, `Input.dispatchKeyEvent`, `Input.insertText`, `Input.dispatchTouchEvent`, `DOM.setFileInputFiles`). Kiểm chứng kép mọi điểm fail vào mã nguồn (`plugins/office-webapp/web/src/app/**`) để loại trừ hoàn toàn dương tính giả. |
| **Driver** | [`plugins/office-webapp/web/scripts/qa-excel-full-ui-audit.mjs`](../../../../plugins/office-webapp/web/scripts/qa-excel-full-ui-audit.mjs) (6 phase: `inventory`, `authoring`, `ribbon_sweep`, `shell_and_modes`, `persist`, `visual_mobile_dark`) |
| **Bằng chứng** | [`excel-full-qa-report.json`](./evidence/excel-full-qa-report.json) và 9 ảnh chụp tại [`08_testing/evidence/excel-qa/`](./evidence/excel-qa/excel-qa-desktop-1440.png) |
| **Kết luận** | **KHÔNG ĐẠT gate Excel**: Còn **1 `Critical`** (`BUG-261`: sheet mới/`+` thiếu `xmlRoot`/`path` làm mất dữ liệu sheet mới khi lưu `.xlsx` & vô hiệu hóa Protect/DV/CF), **4 `High`** (`BUG-262`..`BUG-265`), **4 `Medium`** (`BUG-266`..`BUG-269`), **1 `Low`** (`BUG-270`); và **1 Feature (`FEAT-52`) + 8 Task (`TASK-539`..`TASK-546`)** cho các nhóm chức năng Excel 365 client còn thiếu/chưa hoàn thiện. |

---

## 1. Phương pháp đảm bảo thao tác thật & khử dương tính giả

| Tiêu chí | Cách thực hiện | Ghi chú khử dương tính giả |
| :--- | :--- | :--- |
| Click thật có hit-test | Mọi thao tác chuột đi qua `Input.dispatchMouseEvent` tại tâm `getBoundingClientRect()`, đối chiếu `document.elementFromPoint(cx, cy)`. | Phát hiện ngay 11 nút bị che/tràn ra ngoài màn hình ở Single-Line 1440px (`BUG-262`). |
| Phím thật vs IME | `typeAsciiReal()` gửi từng `keyDown`/`keyUp` ASCII (không lặp `char` event), tách riêng `insertImeText()` (`Input.insertText`) cho tiếng Việt. | Xác minh `Hello123` -> `Hello123`, `Doanh thu Quý 4 Đạt` không rơi hay nhân đôi ký tự. |
| Mobile cảm ứng | `Emulation.setDeviceMetricsOverride(390, 844, mobile: true, hasTouch: true)` + `Input.dispatchTouchEvent`. | Đo 76 control hiển thị, 5 control chính nhỏ hơn 40px (`BUG-265`). |
| Kiểm chứng Viewing Mode | Đọc trực tiếp nhãn `"office.rb.viewing": "Chỉ xem"` và kiểm tra `[data-mode="viewing"]`, độ hiển thị ribbon (`offsetParent`) và `.op-sheet-ctx`. | Loại dương tính giả về ribbon (vì ribbon đã ẩn khi Chỉ xem), xác nhận lỗ hổng thật ở menu chuột phải Sheet Tab (`BUG-263`). |
| Kiểm chứng ZIP `.xlsx` | Mở trực tiếp bytes ZIP của `Untitled.xlsx` xuất ra (`inflateRawSync`) và kiểm tra `xlsx-save.ts`. | Xác nhận `Untitled.xlsx` vẫn sinh `sheet1.xml` (1.989 B), còn **sheet thêm bằng nút `+`** trên workbook có sẵn bị bỏ qua ở `xlsx-save.ts:51` (`BUG-261`). |

---

## 2. Tổng hợp kết quả 6 phase

| Phase | Phạm vi | Số mục kiểm | Pass | Fail / Finding | Nhận xét chính |
| :--- | :--- | ---: | ---: | ---: | :--- |
| `inventory` | 8 tab Classic @1440 + `1280×800` clipping | 84 nút | 80 | **4 nút bị cắt @1280** | `ribScrollW = 1439 > clientW = 1254`, `hasOverflowBtn = false` (`BUG-262`). |
| `authoring` | 19 kịch bản thao tác soạn thảo, công thức, DV, Pivot, Chart, Protect | 19 bước | 14 | **5 bước Fail** | Hỏng `Alt+Enter` (`BUG-266`), `Ctrl+;` hiện `46357` (`BUG-269`), DV stale range/no stop (`BUG-264`), Protect vô hiệu trên sheet mới (`BUG-261`, `BUG-263`). |
| `ribbon_sweep` | Bấm thật 83 nút Classic + 83 nút Single-Line @1440 (`0` console error) | 166 lần bấm | 155 | **11 `HIT_TEST_FAIL`** | 83/83 Classic OK; ở Single-Line `Trang chủ`, caret `^` đè `.0+` (idx 32) và 10 nút cuối (idx 34..43) tràn >1440px (`BUG-262`). |
| `shell_and_modes` | `Alt+Q`, Context Menu góc phải dưới, Chế độ `Chỉ xem`, F5 Route State | 4 nhóm | 2 | **2 nhóm hổng** | `Alt+Q` & Context Menu clamp OK; Viewing Mode không khóa menu tab sheet (`BUG-263`); View toggles không sync URL (`BUG-268`). |
| `persist` | Export `.xlsx` (có sheet `+`), Export `.csv`, Export `Untitled.xlsx` | 4 mục | 2 | **1 `Critical` + thiếu phần** | `sample.csv` có UTF-8 BOM (`198 B`, BOM OK); `Untitled.xlsx` chỉ lưu text thô, mất sạch style/DV/CF/Protect; sheet `+` thiếu `path`/`xmlRoot` bị bỏ qua ở `xlsx-save.ts:51` (`BUG-261`). |
| `visual_mobile_dark` | Layer A đo computed style + Layer B duyệt 9 ảnh PNG (Light/Dark/1280/Mobile) | 4 viewport | — | **Desktop 4 + Mobile 5** | `0` lỗi tràn ngang `overflowX`, `0` lỗi contrast `< 3.0`, `0` emoji/raw key; nhưng Desktop có scrollbar đè nhãn nhóm, Mobile 5 control `< 40px` + cắt chữ tab & ribbon (`BUG-262`, `BUG-265`, `BUG-270`). |

---

## 3. Chi tiết kết quả hành trình soạn thảo (`authoring`)

| # | Kịch bản thao tác thật | Kết quả | Chi tiết đo được | Item liên quan |
| :-: | :--- | :---: | :--- | :--- |
| 1 | `File ▸ Mới ▸ Excel trống` rồi gõ `BlankOK` | PASS | Menu mở `Word trống / Excel trống / PowerPoint trống`; `A1 = 'BlankOK'` | — |
| 2 | Gõ phím ASCII trực tiếp `Hello123` vào `A1` | PASS | Không nhân đôi, không rơi ký tự đầu: `got = 'Hello123'` | — |
| 3 | Bấm `F2`, gõ thêm `XYZ`, nhấn `Escape` | PASS | Giữ nguyên `'Hello123'` | — |
| 4 | Double-click `A1`, nhập tiếng Việt IME `'Doanh thu Quý 4 Đạt'` | PASS | Inline editor mở, nhận đủ tiếng Việt có dấu | — |
| 5 | Trong inline editor gõ `Dong 1` + `Alt+Enter` + `Dong 2` | **FAIL** | Giá trị commit là `"Dong 1Dong 2"` (mất ký tự xuống dòng `\n`) | [`BUG-266`](../07_items/BUG-266_excel_inline_editor_alt_enter_drops_newline.md) |
| 6 | Nhấn `Ctrl+;` chèn ngày hiện tại | **FAIL** | Formula Bar hiển thị serial thô `'46357'` thay vì ngày dễ đọc | [`BUG-269`](../07_items/BUG-269_excel_formula_bar_displays_raw_date_serial_on_date_input.md) |
| 7 | Chọn `B1:B3`, nhập `150` + `Ctrl+Enter` | PASS | Tổng vùng `450` (3 ô đều điền `150`) | — |
| 8 | Bấm tiêu đề cột `B` | **PARTIAL** | Trên sheet có sẵn `maxRow=3` chọn `B1:B3`; trên sheet trống chỉ chọn `B1` | [`BUG-267`](../07_items/BUG-267_excel_column_autofit_dblclick_dead_and_header_select_incomplete.md) |
| 9 | Bấm thật nhóm nút Home (B, I, U, U2, S, Align, VMiddle, Wrap, %) | PASS | `aria-pressed="true"`, `numFmt="0%"` | — |
| 10 | Merge `C2:D2` & Cell Styles popover (`Good`) | PASS | Popover 5 kiểu ô hoạt động | — |
| 11 | Thêm sheet `+` & double-click đổi tên thành `QA_Clean` | PASS | Đổi tên trực tiếp inline thành công | — |
| 12 | Gõ `=SU` Autocomplete + Param Hint + kéo chọn `A1:A3` + `F4` | PASS | `ac=true`, hint `SUM(number1, ...)`, `=SUM(A1:$A$3)` = `60` | — |
| 13 | Double-click Fill Handle `B1:B2` auto-fill theo cột `A1:A4` | PASS | Điền tự động xuống hàng 4 (`-105`) | — |
| 14 | Trace Precedents + Remove Arrows + Hộp tìm `fx` (`XLOOKUP`) | PASS | Vẽ mũi tên xanh chuẩn xác (`excel-qa-formulas-trace.png`); tìm `XLOOKUP` ra 1 kết quả | — |
| 15 | Tạo Data Validation `list` trên `D1:D3` và chọn từ dropdown ô | **FAIL** | `hasDvBtn = false`, `val = ''` do `dvRange` kẹt `'A2:A10'` và sheet mới thiếu `xmlRoot` | [`BUG-261`](../07_items/BUG-261_excel_new_sheet_and_blank_workbook_missing_xml_root_data_loss.md), [`BUG-264`](../07_items/BUG-264_excel_data_validation_panel_stale_range_no_stop_alert_ui.md) |
| 16 | Data Validation `whole (1..10)` trên `E1:E2` nhập `999` | **FAIL** | Trên sheet mới/range cũ `E1` nhận luôn `'999'`; thiếu lựa chọn `Stop/Warning/Info` | [`BUG-264`](../07_items/BUG-264_excel_data_validation_panel_stale_range_no_stop_alert_ui.md) |
| 17 | Chèn Biểu đồ (`A1:B4` chọn sẵn) | PASS (hiện panel) / Defect UI | Panel hiện SVG nhưng **bỏ qua `A1:B4` đang chọn** (hardcode `A2:A4`/`B2:B4`) | [`BUG-270`](../07_items/BUG-270_excel_chart_panel_hardcoded_range_negative_bars_and_small_desktop_targets.md) |
| 18 | Chèn PivotTable (`Pivot`) | PASS | Hiện chip kéo-thả Hàng/Cột/Giá trị & bảng xem trước | (`TASK-542` cho persist `pivotTable*.xml` đa sheet) |
| 19 | Bật `Bảo vệ sheet` trên `QA_Clean` rồi gõ ô + xem nút Bold | **FAIL** | `blockedTyping = false`, `boldDisabled = false` vì `addExcelSheet()` thiếu `xmlRoot` | [`BUG-261`](../07_items/BUG-261_excel_new_sheet_and_blank_workbook_missing_xml_root_data_loss.md), [`BUG-263`](../07_items/BUG-263_excel_sheet_tab_ctx_unguarded_in_viewing_and_sheet_protect_fails_new_sheets.md) |

---

## 4. Kết quả Ribbon Sweep & Đa kích thước

- **Classic `1440×900`**: **83/83 nút** nằm trong tầm nhìn và pass `elementFromPoint` hit-test (`0` `HIT_TEST_FAIL`, 2 disabled mặc định là Undo/Redo lúc chưa sửa, 1 `SKIP_PRINT`, 51 đổi state/UI trực tiếp, 29 thao tác ô). **Tuy nhiên** chiều rộng nội dung nhóm tab `Trang chủ` lớn hơn khung chứa khiến thanh cuộn ngang xuất hiện cắt ngang nửa dưới nhãn các nhóm (`Phông chữ`, `Căn chỉnh`, `Định dạng số`, `Kiểu`, `Ô`).
- **Desktop `1280×800`**: `scrollWidth = 1439 > clientWidth = 1254`, `hasOverflowBtn = false` → **4 nút bên phải bị cắt hẳn khỏi màn hình** (`excelAutoSum` right 1310, `excelClear`/`excelSort`/`excelFind` right 1411 so với ribRight 1268). Xem [`excel-qa-1280-home.png`](./evidence/excel-qa/excel-qa-1280-home.png).
- **Single-Line `1440×900`**: Tab `Trang chủ` xếp nguyên 44 control trên 1 hàng (`44px`), không thu gọn thành nhóm overflow như Word → **11/44 nút thất bại hit-test**: `idx 32` (`excelDecInc`) bị chevron `^` đè lên (`hit=false, rightOk=true`), và 10 nút cuối (`idx 34..43`: `excelCf`, `excelTableFmt`, `excelCellStyles`, `excelInsert`, `excelDelete`, `excelFormat`, `excelAutoSum`, `excelClear`, `excelSort`, `excelFind`) tràn khỏi 1440px (`rightOk=false`). Tab `Trợ giúp` Single-Line bị cắt chữ nhãn (`Thông tin...`, `Thống kê ...`). Xem [`excel-qa-single-line-home.png`](./evidence/excel-qa/excel-qa-single-line-home.png).

---

## 5. Đánh giá thị giác (Layer A + Layer B)

| Bề mặt | Overflow X | Targets dưới chuẩn | Contrast < 3.0 | Emoji / Raw key | Đánh giá Layer B (mở ảnh PNG) |
| :--- | :---: | :---: | :---: | :---: | :--- |
| **Desktop `1440×900` Light** ([ảnh](./evidence/excel-qa/excel-qa-desktop-1440.png)) | `0` | **4** (`20×10px` combo arrows, `96×16px` zoom) | `0` | `0 / 0` | Giao diện sắc nét, màu Excel `#107c41` chuẩn M365; trừ điểm **scrollbar ngang cắt nhãn nhóm ribbon** & **caret `^` đè cụm `Sắp xếp & Lọc`**. |
| **Desktop `1280×800` Light** ([ảnh](./evidence/excel-qa/excel-qa-1280-home.png)) | `0` | **4** | `0` | `0 / 0` | Mất hoàn toàn 4 nút `AutoSum / Xóa / Sắp xếp / Tìm` ngoài lề phải; thiếu nút overflow `...` (`BUG-262`). |
| **Single-Line `1440×900`** ([ảnh](./evidence/excel-qa/excel-qa-single-line-home.png)) | `0` | — | `0` | `0 / 0` | Tràn 10 nút bên phải & `^` che `.0+` ở tab Trang chủ (`BUG-262`). |
| **Dark Mode `1440×900`** ([ảnh](./evidence/excel-qa/excel-qa-dark-1440.png)) | `0` | **4** | `0` | `0 / 0` | Màu nền/chữ lưới và chrome đọc rõ ràng (`contrastCount = 0`), giữ nguyên lỗi scrollbar cắt nhãn nhóm ở ribbon Home. |
| **Mobile `390×844` Touch** ([ảnh](./evidence/excel-qa/excel-qa-mobile-390.png)) | `0` | **5** (`< 40px`: `22–24px`) | `0` | `0 / 0` | Không tràn document nhưng tab `Dữ` bị cắt giữa chữ, ô `Calibri` bị cắt đôi ngoài mép ribbon, 5 input/combobox chỉ cao `22–24px` khó chạm (`BUG-265`). |
| **Formulas Trace / Chart / Pivot** ([trace](./evidence/excel-qa/excel-qa-formulas-trace.png), [chart](./evidence/excel-qa/excel-qa-chart-panel.png), [pivot](./evidence/excel-qa/excel-qa-pivot-panel.png)) | `0` | — | — | `0 / 0` | Trace arrows rõ ràng; Pivot panel hoạt động đẹp; Chart panel bỏ qua vùng đang chọn và cột giá trị âm lơ lửng không trục `0` (`BUG-270`). |

---

## 6. Đối chiếu độ phủ `AUDIT-S12-001` (`X-A01..X-A35`) & `TASK-475` (`475-F01..F62`)

*(Loại trừ 5 nhóm `SERVICE` cần dịch vụ Microsoft ngoài: `X-A16` Insert Python, `X-A18` Data from Picture/Power BI/Stocks/Analyze Data, `X-A23` Show Changes, `X-A30` Data Type Icons, `X-A32` Automate/Office Scripts.)*

| Nhóm `AUDIT` | Mô tả | `TASK-475` | Trạng thái QA | Chi tiết thiếu / bug mở |
| :--- | :--- | :--- | :---: | :--- |
| `X-A01..A03` | Home: Clipboard, Font, Alignment, Borders, Wrap, Merge | `F01, F02, F27, F59` | **PARTIAL / BUG** | Có đủ nút cơ bản; thiếu **Paste Special** & **Fill Series** (`TASK-539`), `Alt+Enter` mất xuống dòng (`BUG-266`), scrollbar/clipping ribbon (`BUG-262`). |
| `X-A04` | Number Format, Accounting, %, `,`, Decimal, Cell Styles, Table | `F26, F44, F56` | **PARTIAL** | Đã có preset cơ bản & Custom; chưa hỗ trợ parser/format nâng cao fraction/scientific, `Ctrl+;` hiện serial (`BUG-269`). |
| `X-A05` | Conditional Formatting 5 nhóm + Manage/Clear | `F32, F33` | **PARTIAL** | Có 4 loại đơn (`cellIs`, `containsText`, `dataBar`, `colorScale`); **thiếu `Top/Bottom`, `Icon Sets`, tùy chỉnh fill/font/border, `Stop if true`, đổi thứ tự rule** (`TASK-540`), hỏng trên sheet `+` (`BUG-261`). |
| `X-A06` | Insert/Delete/Format cells, AutoSum, Clear, Sort & Filter, Find & Select | `F28..F30, F36, F59, F60` | **PARTIAL / BUG** | Có insert/delete row/col, Find; **thiếu Find & Replace, Go To Special**, AutoFit double-click hỏng (`BUG-267`), header select trên sheet trống chỉ chọn 1 ô (`BUG-267`). |
| `X-A07` | Insert: PivotTable | `F43` | **PARTIAL** | Có panel kéo-thả & preview; chưa đầy đủ group date/number, multi-sheet pivot table XML persist (`TASK-542`). |
| `X-A08` | Insert: Table, Forms, Checkbox | `F44` | **PARTIAL** | Có Table cơ bản; **thiếu Forms, Checkbox cell, Total Row UX hoàn chỉnh** (`TASK-542`); `writeTableParts` chỉ ghi `sheets[0]` (`xlsx-save.ts:150`). |
| `X-A09..A12` | Pictures, Shapes, Text Box, Charts (8 nhóm), Slicer, Link, Comment | `F45..F47, F53, F55` | **PARTIAL / MISSING** | Có 4 loại Chart cơ bản (còn lỗi UI `BUG-270`) & Comments phẳng; **thiếu Pictures/Shapes/TextBox, Slicer, Scatter/Combo/Stat Chart, Hyperlinks UI** (`TASK-542`). |
| `X-A13` | Page Layout (Margins, Orientation, Size, Print Area, Breaks, RTL) | `F57` | **MISSING** | Tab Page Layout chỉ có Gridlines/Headings/PageLayout/Print; thiếu toàn bộ cấu hình `pageSetup`, Print Area, Breaks, RTL (`TASK-543`). |
| `X-A14..A15` | Formulas: 505 hàm, AutoSum, Name Manager, Trace, Show Formulas, Calc | `F16..F25, F54, F61` | **PASS / PARTIAL** | 505 hàm client + dynamic spill + trace arrows + Autocomplete/Hint/F4 đạt chuẩn cao; **thiếu 6 dropdown Function Library theo nhóm**, **thiếu Web Worker 10k ô & file `task-475-functions.csv` / `perf.json`** (`TASK-539`, `TASK-546`). |
| `X-A17, A19..A21` | Data: Sort 3 khóa, AutoFilter cột, Split Text, Flash Fill, Remove Dup, DV 3 tab, Group/Subtotal | `F29, F30, F34..F36, F48, F49, F58` | **PARTIAL / BUG** | Lỗi `toggleDv()` stale range & thiếu Stop/Warning/Info (`BUG-264`); **thiếu AutoFilter dropdown theo cột, Sort dialog 3 khóa, Text to Columns, Flash Fill, Remove Duplicates, Group/Subtotal, Workbook Links local** (`TASK-541`). |
| `X-A22, A24..A26` | Review: Comments thread, Spelling, A11y, Performance, Stats, Protect chi tiết | `F47, F50, F59` | **PARTIAL / BUG** | Có Stats & Protect toggle (hỏng trên sheet `+`, Viewing không khóa sheet menu `BUG-261`, `BUG-263`); **thiếu Threaded Comment Reply/Resolve, Spelling, Accessibility, Performance, Protect password + quyền chi tiết** (`TASK-544`). |
| `X-A27..A29, A31, A33` | View & Draw: Sheet Views, New Window, Focus Cell, Navigation, Immersive, Draw/Ink | `F14, F15, F51, F52` | **MISSING / BUG** | View Show toggles chưa sync URL (`BUG-268`); **thiếu Sheet Views, Focus Cell, New Window, Navigation Pane, Immersive Reader, Full Screen & toàn bộ tab Draw/Ink** (`TASK-545`). |
| `X-A34..A35` + `475-F05/F41` | 505 hàm + đọc `.xls` legacy | `F05, F23..F25, F41` | **PARTIAL** | 505 hàm + CSV BOM đạt; **thiếu trình đọc `.xls` (OLE2 BIFF read-only + cảnh báo nâng cấp `.xlsx`)** (`TASK-543`). |

---

## 7. Danh sách Bug / Feature / Task mới mở

### 7.1 Bugs (`BUG-261`..`BUG-270`)

| ID | Mức độ | Tiêu đề | File |
| :--- | :---: | :--- | :--- |
| `BUG-261` | `Critical` | Sheet thêm mới (`+`) và sổ trống thiếu `xmlRoot`/`path` — mất sheet mới khi lưu `.xlsx` và hỏng Protect/DV/CF | [BUG-261](../07_items/BUG-261_excel_new_sheet_and_blank_workbook_missing_xml_root_data_loss.md) |
| `BUG-262` | `High` | Ribbon Excel xuất hiện thanh cuộn ngang đè nhãn nhóm @1440, cắt 4 nút @1280 và tràn 11 nút @1440 Single-Line | [BUG-262](../07_items/BUG-262_excel_ribbon_horizontal_scrollbar_overlap_and_1280_single_clipping.md) |
| `BUG-263` | `High` | Chế độ Chỉ xem không khóa menu chuột phải Sheet Tab & 22 nút ribbon chưa bind `[disabled]="excelReadOnly()"` | [BUG-263](../07_items/BUG-263_excel_sheet_tab_ctx_unguarded_in_viewing_and_sheet_protect_fails_new_sheets.md) |
| `BUG-264` | `High` | Data Validation `toggleDv()` giữ phạm vi cũ thay vì vùng chọn, cho phép ghi đè giá trị sai và thiếu kiểu cảnh báo Stop/Warning/Info | [BUG-264](../07_items/BUG-264_excel_data_validation_panel_stale_range_no_stop_alert_ui.md) |
| `BUG-265` | `High` | Mobile 390×844 có 5 vùng chạm `< 40px` (`22–24px`), cắt chữ thanh tab (`Dữ`) và cắt giữa ô `Calibri` | [BUG-265](../07_items/BUG-265_excel_mobile_390_touch_targets_below_40px_and_tab_ribbon_clipping.md) |
| `BUG-266` | `Medium` | Inline editor `Alt+Enter` bị mất ký tự xuống dòng `\n` khi gõ tiếp và commit (`"Dong 1Dong 2"`) | [BUG-266](../07_items/BUG-266_excel_inline_editor_alt_enter_drops_newline.md) |
| `BUG-267` | `Medium` | Double-click mép tiêu đề cột để Auto-Fit vô hiệu (`PointerEvent.detail === 0`) và click tiêu đề cột trên sheet trống chỉ chọn 1 ô | [BUG-267](../07_items/BUG-267_excel_column_autofit_dblclick_dead_and_header_select_incomplete.md) |
| `BUG-268` | `Medium` | Các nút ẩn/hiện ở tab View (`Gridlines`, `Headings`, `Formula Bar`, `View Mode`) không đồng bộ URL và mất khi F5 | [BUG-268](../07_items/BUG-268_excel_view_toggles_not_synced_to_url_lost_on_reload.md) |
| `BUG-269` | `Medium` | Formula Bar hiển thị mã số serial thô (`46357`) sau khi nhập ngày hoặc nhấn `Ctrl+;` | [BUG-269](../07_items/BUG-269_excel_formula_bar_displays_raw_date_serial_on_date_input.md) |
| `BUG-270` | `Low` | Chart panel hardcode `A2:A4`/`B2:B4`, cột âm thiếu trục `0`; nút mũi tên ribbon `20×10px` và nhãn Single-Line Help bị cắt | [BUG-270](../07_items/BUG-270_excel_chart_panel_hardcoded_range_negative_bars_and_small_desktop_targets.md) |

### 7.2 Feature & Tasks hoàn thiện tính năng (`FEAT-52` + `TASK-539`..`TASK-546`)

| ID | Ưu tiên | Tiêu đề | File |
| :--- | :---: | :--- | :--- |
| `FEAT-52` | `High` | Hoàn thiện toàn diện tính năng & giao diện Excel Web đạt chuẩn M365 Web (theo `TASK-475` & `AUDIT-S12-001`) | [FEAT-52](../07_items/FEAT-52_excel_365_web_full_parity_and_missing_features.md) |
| `TASK-539` | `High` | Ribbon Overflow `...`, 6 nhóm Function Library, Find & Replace, Go To Special, Paste Special & Fill Series | [TASK-539](../07_items/TASK-539_excel_ribbon_overflow_function_library_find_replace_and_paste_special.md) |
| `TASK-540` | `High` | Conditional Formatting đủ 5 nhóm (`Top/Bottom`, `Icon Sets`), chọn Style tùy biến, `Stop If True` & `Manage Rules` | [TASK-540](../07_items/TASK-540_excel_conditional_formatting_five_groups_and_manage_rules.md) |
| `TASK-541` | `High` | Data Validation 3 tab, AutoFilter dropdown theo cột, Sort 3 khóa, Text to Columns, Flash Fill, Remove Duplicates, Group/Subtotal & Links | [TASK-541](../07_items/TASK-541_excel_data_validation_three_tabs_autofilter_dropdown_and_data_tools.md) |
| `TASK-542` | `High` | PivotTable đa sheet/group/persist, Table/Forms/Checkbox/Slicer, 8 nhóm Chart, Pictures/Shapes/TextBox & Hyperlinks UI | [TASK-542](../07_items/TASK-542_excel_tables_slicers_full_charts_media_objects_and_hyperlinks_ui.md) |
| `TASK-543` | `Medium` | Tab Page Layout (`Margins/Orientation/Size/Print Area/Breaks/Print Titles/RTL`) & Trình đọc `.xls` legacy | [TASK-543](../07_items/TASK-543_excel_page_layout_print_setup_and_legacy_xls_reader.md) |
| `TASK-544` | `Medium` | Tab Review (Spelling, Accessibility, Performance, Threaded Comments Reply/Resolve, Protect mật khẩu & quyền chi tiết) | [TASK-544](../07_items/TASK-544_excel_review_proofing_accessibility_threaded_comments_and_granular_protection.md) |
| `TASK-545` | `Medium` | Tab View (Sheet Views, New Window, Focus Cell, Navigation, Immersive Reader, Full Screen) & Tab Draw / Ink | [TASK-545](../07_items/TASK-545_excel_view_sheet_views_focus_cell_navigation_immersive_and_draw_ink.md) |
| `TASK-546` | `High` | Web Worker tính toán nền `office-calc.worker.ts` (< 300ms / 10.000 ô), chuẩn bị bằng chứng CSV/Trace 505 hàm & Visual Gate Excel | [TASK-546](../07_items/TASK-546_excel_calc_web_worker_10k_perf_and_function_matrix_evidence.md) |
