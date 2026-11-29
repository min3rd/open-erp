# BUG-212: Ribbon tràn lề ngang ở `1280px` không có nút `...` thu gọn; Single-Line `Home` thiếu `Line Spacing` & `More`; menu caret không clamp viewport

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-212` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug |
| **Mức độ** | `High` |
| **Trạng thái** | `Done` (QA — 2026-11-29) |
| **Phụ thuộc** | [TASK-523](./TASK-523_word_365_web_ui_and_interactions.md) |
| **Owner** | Developer Agent |
| **Người báo cáo** | QA Audit (`2026-11-26`) |
| **Bằng chứng** | [word-audit-1280-home-light.png](../08_testing/evidence/word-audit-1280-home-light.png), [word-audit-1280-view-dark.png](../08_testing/evidence/word-audit-1280-view-dark.png), [word-web-365-classic-ribbon.png](../08_testing/evidence/word-web-365-classic-ribbon.png), [word-web-365-find-replace.png](../08_testing/evidence/word-web-365-find-replace.png), [word-365-gap-audit-report.json](../08_testing/evidence/word-365-gap-audit-report.json) |

## 1. Mô tả lỗi & Tác động

Kiểm thử trực tiếp trên viewport laptop chuẩn `1280×800` cho thấy nhiều khuyết điểm bố cục Ribbon và Panel nghiêm trọng so với Word 365 Web:
1. **4/7 tab Ribbon bị tràn và cắt xén âm thầm ở `1280px`** (không có thanh cuộn hiển thị, không có nút tràn `...`):
   - `Trang chủ`: `scrollW = 1494px > 1280px` (tràn `+214px`) → cắt mất nút kiểu `Tiêu đề lớn` (`Heading 1`), nút `Tìm` (`Find`) và mũi tên thu gọn Ribbon bên phải ([word-audit-1280-home-light.png](../08_testing/evidence/word-audit-1280-home-light.png)).
   - `Bố cục`: tràn `+153px` (`scrollW = 1433px`).
   - `Xem lại`: tràn `+143px` (`scrollW = 1423px`).
   - `Xem`: tràn `+74px` (`scrollW = 1354px`) → cắt nửa chữ nút `Đổi nền` ([word-audit-1280-view-dark.png](../08_testing/evidence/word-audit-1280-view-dark.png)).
2. **Single-Line `Home` thiếu `Line Spacing` và `More (...)` dù HTML/Popover đã viết**: Người dùng ở chế độ mặc định không tìm thấy giãn dòng (`spacingMenu`) và bảng tùy chọn `moreHome` (`Gạch ngang`, `Chỉ số trên/dưới`, `Đổi hoa/thường`, `Tùy chọn đoạn`, `Đánh dấu ¶`, `Thay thế`, `Chọn tất cả`).
3. **Classic Ribbon Styles chỉ hiện 2 thẻ + kế thừa nhầm `font-size` heading**: Trong [word-web-365-classic-ribbon.png](../08_testing/evidence/word-web-365-classic-ribbon.png), khung gallery Kiểu chỉ hiện `Thường` và `Không giãn cách` (cắt `Tiêu đề lớn`), và ghi `"Calibri, 20"` theo kích thước heading đang chọn thay vì cỡ chuẩn `11pt` của style `Normal`.
4. **Right Drawer đè lên nội dung trang và thước kẻ khi Nav Pane cũng đang mở** ([word-web-365-find-replace.png](../08_testing/evidence/word-web-365-find-replace.png)).
5. **Menu caret không giới hạn mép màn hình**: `openRibbonCaret()` đặt tọa độ trực tiếp theo `rect.left`, dễ bị tràn khỏi cạnh phải/dưới trình duyệt ở các nút cuối ribbon (`Find`, `Accept`, `Reject`).

## 2. Nguyên nhân gốc (File & Dòng mã)

- `plugins/office-webapp/web/src/styles.css:375-380`: `.op-ribbon-word { overflow-x: auto; scrollbar-width: none; }` ẩn thanh cuộn và không cài cơ chế collapse nhóm thành nút overflow `...`.
- `plugins/office-webapp/web/src/app/core/office/word-ribbon.ts:735-793`: `WORD_SINGLE_LINE_RIBBON.home` bỏ sót `spacingMenu` và `moreHome` trong khi template HTML (`office-webapp.component.html:451-459, 594-600, 5012-5030`) vẫn giữ `@case` và popover chết không bao giờ được gọi.
- `plugins/office-webapp/web/src/styles.css:684, 675, 710, 726, 781, 2115`: Chèn khoảng trống giả `padding-left: 56px` ở `Review > Proofing` và nhiều pixel offset cứng khớp cho tiếng Việt.
- `plugins/office-webapp/web/src/app/office-webapp.component.ts:8932-8935` (`openRibbonCaret`): Không clamp `x/y` theo `window.innerWidth/innerHeight` như `openPopover` (`10343`).

## 3. Các bước tái hiện

1. Đặt cửa sổ trình duyệt ở độ rộng `1280×800`.
2. Lần lượt click qua `Trang chủ`, `Bố cục`, `Xem lại`, `Xem` và đo `rb.scrollWidth - rb.clientWidth` (`+214px`, `+153px`, `+143px`, `+74px`).
3. Tìm `[data-id="spacingMenu"]` và `[data-id="moreHome"]` trên Single-Line `Trang chủ` → đều trả về `false`.

## 4. Kết quả thực tế vs. Kỳ vọng chuẩn Word 365 Web

| Hạng mục | Thực tế | Kỳ vọng chuẩn Word 365 Web |
| :--- | :--- | :--- |
| Độ rộng `1280px` | Cắt cụt nút bên phải ở 4/7 tab, mất nút chevron chế độ Ribbon | Tự động thu gọn nút/nhóm dư vào nút tràn `...` ở cuối Ribbon; nút Ribbon Display Options luôn ghim cố định bên phải |
| Single-Line `Home` | Thiếu Giãn dòng và nút `...` thêm tùy chọn | Có đầy đủ nút Giãn dòng (`spacingMenu`) và nút `...` (`moreHome`) như Word Web |
| Vị trí `openRibbonCaret` | Có thể tràn mép phải/dưới | Tự động lật/clamp trong viewport giống `openPopover` |

## 5. Tiêu chí nghiệm thu (AC)

- **AC-1**: Bổ sung cơ chế Ribbon Overflow (`...`) co giãn đáp ứng theo độ rộng container cho mọi tab (Single-Line & Classic) tại `1280px` (0px bị cắt ẩn, chevron Display Options luôn hiển thị).
- **AC-2**: Đưa lại `spacingMenu` và `moreHome` vào `WORD_SINGLE_LINE_RIBBON.home`; dọn sạch CSS `padding-left: 56px` khoảng trống giả và các offset cứng.
- **AC-3**: Sửa Classic Ribbon Styles gallery hiển thị đủ tile `Thường`, `Không giãn cách`, `Tiêu đề lớn` và hiển thị font/size thật của từng style thay vì kế thừa đoạn đang chọn.
- **AC-4**: Clamp tọa độ `openRibbonCaret()` trong viewport; điều chỉnh layout khi mở đồng thời Nav Pane trái & Drawer phải để không che khuất trang ở `1280px–1440px`.

## 6. Kết quả sửa (Developer Agent, 2026-11-27)

| AC | Cách xử lý | Bằng chứng E2E |
| :--- | :--- | :--- |
| AC-1 | Cơ chế overflow thật: `scheduleRibbonOverflowMeasure()` đo `.op-rb-group.offsetWidth` theo `clientWidth` (chừa 76 px cho nút hiển thị/overflow), ẩn nhóm cuối bằng `.op-rb-hidden-group`, thêm nút `...` (`data-id="ribbonOverflow"`); menu liệt kê mọi item của nhóm ẩn và click lại chính nút gốc (`ribbonItem:<id>`) nên cả control như Font/Line Spacing đều hoạt động; đo lại khi đổi tab/chế độ/resize | 1280 px: cả **7 tab overflow = 0** (Home từng +214), `displayOptions=true`, `hiddenGroups=[styles,editing]`, menu `Kiểu đoạn / Tìm / Tùy chọn khác` |
| AC-2 | `spacingMenu` (control) và `moreHome` thêm lại vào `WORD_SINGLE_LINE_RIBBON.home`; bỏ `padding-left: 56px` giả của nhóm `proofing` | `spacingMenu=true`, `moreHome=true` trên Home single-line |
| AC-3 | `stylePreview()` dùng **cỡ chuẩn của từng style** (Normal/NoSpacing 11, Heading1 16, Title 28…) thay vì run đầu tài liệu (18) | Classic gallery: 3 thẻ `Normal: Calibri, 11`, `NoSpacing: Calibri, 11`, `Title: Calibri, 28`; `classicOverflow=0` |
| AC-4 | `openRibbonCaret` clamp `x ∈ [8, innerWidth-248]`, `y ≤ innerHeight-260`; kiểm tra layout Nav trái + Drawer phải | Menu overflow tại 1280: `right=1200 ≤ 1280`, `bottom=204 ≤ 800`; `stageRight=936 < commentsLeft=948` (không đè) |

Gate: smoke **535/535**, i18n **1057 keys / 0 missing**, build PASS, parity **exit 0** (`ribbonOverflowCheck` + toàn bộ check cũ), ảnh `word-audit-1280-home-light.png` cập nhật. Trạng thái `Resolved`, chờ QA xác nhận `Done`.

