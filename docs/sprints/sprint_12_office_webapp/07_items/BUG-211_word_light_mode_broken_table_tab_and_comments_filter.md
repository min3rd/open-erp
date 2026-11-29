# BUG-211: Giao diện Sáng (Light Mode) vỡ hoàn toàn tab Bảng & Format Picture; filter Bình luận lặp mũi tên; banner cảnh báo giả & Dark Page làm chói chữ

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-211` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug |
| **Mức độ** | `High` |
| **Trạng thái** | `Done` (QA — 2026-11-29) |
| **Phụ thuộc** | [TASK-523](./TASK-523_word_365_web_ui_and_interactions.md) |
| **Owner** | Developer Agent |
| **Người báo cáo** | QA Audit (`2026-11-26`) |
| **Bằng chứng** | [word-audit-1280-table-light.png](../08_testing/evidence/word-audit-1280-table-light.png), [word-audit-1280-home-light.png](../08_testing/evidence/word-audit-1280-home-light.png), [word-web-365-comment-card.png](../08_testing/evidence/word-web-365-comment-card.png), [word-365-gap-audit-report.json](../08_testing/evidence/word-365-gap-audit-report.json) |

## 1. Mô tả lỗi & Tác động

So sánh ảnh chụp thực tế của theme Sáng (mặc định khi mới mở app) và theme Tối phát hiện 5 lỗi thị giác rõ rệt làm giao diện thiếu chuyên nghiệp và không đọc được nhãn lệnh:
1. **Tab `Bảng` ở Light Mode không đọc được và hỏng hình thu nhỏ** (`word-audit-1280-table-light.png`):
   - 5 nhãn nhóm `Style Options` (*Header Row*, *First Column*, *Banded Rows*, *Banded Columns*, *Last Row*) bị tô chữ trắng trên nền trắng → **biến mất hoàn toàn** chỉ còn 5 ô icon nhỏ.
   - 4 thumbnail `Plain Table 2..5` (`tableStylePlain2..5`) đều trả về `backgroundImage: "none"` → 4 ô trông **giống hệt nhau** dạng lưới trắng 4×3 trơn.
   - Nút `Đường viền` (`Borders`) có biểu tượng gần như tàng hình và mũi tên `▾` bị rớt xuống dòng lẻ loi dưới chữ `"viền"`; đồng thời 2 nhóm liên tiếp trùng tên `Thiết kế bảng` và 2 nhóm bên phải trùng tên `Bố cục`.
2. **Pane `Định dạng ảnh` (Format Picture) cứng màu tối trong Light Mode**: menu `...` (`.op-fp-menu`) và các mũi tên spinner / thumb thanh kéo cứng màu `#252423`, `#c9c7c5`, `#141414` tạo mảng đen lạc lõng khi đang dùng Light Mode.
3. **Nút lọc trong bảng `Bình luận` vẽ đè 4 mũi tên `▾▾▾▾` lên chữ `"Tất cả"`** (`word-web-365-comment-card.png`).
4. **Banner vàng cảnh báo `"Lưu ý tương thích khi mở tài liệu này"` hiện mặc định ngay trên file `.docx` chuẩn sạch (`sample.docx`)**, chiếm ~34px chiều cao thừa phía dưới thước kẻ (trong Word 365 Web banner vàng chỉ hiện khi file thực sự có tương thích cũ `.doc`/legacy hoặc cảnh báo bảo mật).
5. **Dark Document Mode áp `filter: brightness(1.65)` lên tiêu đề**: làm bệt và bạc màu các màu chữ vốn đã sáng.

## 2. Nguyên nhân gốc (File & Dòng mã)

- `plugins/office-webapp/web/src/styles.css:586-620, 749-762`: Các rule SVG line art cho `tableStyleWordGrid`, `tableStyleGridLight`, `tableStyleNone`, `tableStylePlain2..5` bị gói bên trong selector `.op-shell-dark`, bỏ trống Light Mode.
- `plugins/office-webapp/web/src/styles.css:522-533, 545-549, 1176`: `.op-fp-menu`, spinner arrows và `.op-reading-bar` gán mã màu tối cố định không có biến theme / Light Mode override.
- `plugins/office-webapp/web/src/styles.css:2232-2234`: Gắn `filter: brightness(1.65)` vào mọi `span` của tiêu đề trong chế độ trang tối.
- `plugins/office-webapp/web/src/styles.css` / `office-webapp.component.html`: `.op-comments-filter` dùng CSS background lặp (`repeat`) hoặc ghép cả custom arrow lẫn native chevron; caption nhóm của tab Bảng trong `word-ribbon.ts` đặt nhãn trùng.

## 3. Các bước tái hiện

1. Mở `sample.docx` ở Light Mode (mặc định).
2. Click vào một ô trong bảng rồi mở tab `Bảng` → quan sát ảnh [word-audit-1280-table-light.png](../08_testing/evidence/word-audit-1280-table-light.png).
3. Bấm nút `Bình luận` góc phải trên tab strip → quan sát bộ lọc `Tất cả` trong [word-web-365-comment-card.png](../08_testing/evidence/word-web-365-comment-card.png).

## 4. Kết quả thực tế vs. Kỳ vọng chuẩn Word 365 Web

| Vùng | Thực tế | Kỳ vọng chuẩn Word 365 Web |
| :--- | :--- | :--- |
| Tab `Bảng` (Light Mode) | Nhãn `Style Options` trắng trên trắng; `Plain 2..5` trống trơn giống hệt nhau; `Borders` caret rớt dòng; trùng nhãn nhóm | Thumbnail nét tối (`#4b5563` / `#1f2937`) rõ nét riêng từng preset; nhãn `Style Options` tương phản rõ; không lặp tên nhóm; nút `Borders` cân 1 khối |
| `Định dạng ảnh` (Light Mode) | Nền `#252423` tối xì trên giao diện sáng | Tuân theo CSS token sáng của Word Light Mode |
| Bộ lọc Bình luận | 4 dấu `v` lặp chồng lên chữ `"Tất cả"` | Chỉ 1 icon mũi tên sạch bên phải text (`appearance: none`, `background-repeat: no-repeat`) |
| Banner cảnh báo `.docx` | Hiện trên mọi `.docx` bình thường | Chỉ hiển thị banner khi thực sự có cảnh báo mở định dạng cũ/mất tính năng |

## 5. Tiêu chí nghiệm thu (AC)

- **AC-1**: Bổ sung bộ SVG thumbnail line art sắc nét tương phản cao cho Light Mode ở cả 7 preset bảng và đặt màu chữ/icon chuẩn cho `Style Options`, `Borders`, Format Picture menu/slider, Reading bar.
- **AC-2**: Sửa CSS filter `<select>` trong bảng Bình luận (`background-repeat: no-repeat` / `appearance: none` đúng chuẩn) để không bao giờ lặp mũi tên.
- **AC-3**: Sửa nhãn nhóm trên tab Bảng (không trùng `"Thiết kế bảng"` / `"Bố cục"`).
- **AC-4**: Không phát sinh cảnh báo tương thích giả cho file `.docx` OOXML chuẩn hợp lệ; thay `filter: brightness(1.65)` trong Dark Page bằng hàm đảo độ tương phản màu thông minh.

## 6. Kết quả sửa (Developer Agent, 2026-11-27)

| AC | Cách xử lý | Bằng chứng |
| :--- | :--- | :--- |
| AC-1 | Light Mode có **7 preview riêng biệt** (`tableStyleWordGrid` lưới đậm, `GridLight` lưới nhạt, `None` không lưới, `Plain2` lưới + header, `Plain3` chỉ dòng ngang, `Plain4` chỉ cột dọc, `Plain5` viền dày) bằng gradient `#4b5563`/`#374151`; thêm `tableStylePlain5` vào gallery (trước chỉ 6 ô); `.op-fp-menu` + spinner + `.op-reading-bar` dùng token `--op-word-*` (dark có override riêng); caret split-button tab Bảng nằm trong ô 52 px thay vì rớt xuống 12 px | E2E `lightModeCheck`: `thumbsDistinct=true` (3 gradient + `none|2px`), `bordersH=52`, `styleOption.color=rgb(36,36,36)`; screenshot `word-audit-1280-table-light.png` |
| AC-2 | Select lọc bình luận: `--op-filter-arrow` + `background-image !important`, `background-repeat: no-repeat`, `appearance: none` (dark dùng biến arrow xám riêng) | `filterAppearance=none`, `filterRepeat=no-repeat`, `filterArrows=1` |
| AC-3 | Nhãn nhóm tab Bảng tách theo chức năng: Kiểu bảng / Màu bảng / Tùy chọn kiểu / Đường viền / Hàng & Cột / Gộp ô / Kích thước ô / Căn chỉnh / Dữ liệu / Tùy chọn khác (thêm key i18n `tableColor`, `tableCellSize`, `tableData`) | `labelsUnique=true`; danh sách đầy đủ trong `lightModeCheck.labels` |
| AC-4 | Banner chỉ hiện khi `compatibilityWarnings()` (mã `OFFICE_LEGACY_*`, `OFFICE_DOC_*`, `OFFICE_TEMPLATE_*`, `OFFICE_MACRO_*`, `OFFICE_OLE2_*`, `OFFICE_PARTIAL_RECOVERY`) hoặc `readOnlyLegacy`; thay `brightness(1.65)` bằng **lift theo độ chói từng span** (`--op-dark-lift`, 1…1.7, màu sáng ≥0.42 giữ nguyên) | `banner=false` trên `sample.docx`; heading `#1F4E79` có `lift=1.40`, `filter=brightness(1.4)` (không còn 1.65) |

Gate: smoke **535/535**, i18n **1057 keys / 0 missing**, build PASS, parity **exit 0** (`lightModeCheck` + các check cũ), screenshot light-mode đã cập nhật. Trạng thái `Resolved`, chờ QA xác nhận `Done`.

