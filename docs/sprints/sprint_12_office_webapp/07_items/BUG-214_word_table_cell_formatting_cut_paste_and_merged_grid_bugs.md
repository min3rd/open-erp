# BUG-214: Định dạng đoạn văn & `Ctrl+X` trong ô bảng sửa nhầm đoạn văn bản ngoài bảng; thao tác bảng làm hỏng `gridSpan`/`vMerge`; Style Options ghi đè style bảng

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-214` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug |
| **Mức độ** | `High` |
| **Trạng thái** | `In Progress` |
| **Phụ thuộc** | [TASK-524](./TASK-524_word_reading_rendering_editing_365_completion.md), [TASK-520](./TASK-520_word_table_editing_commands.md), [TASK-521](./TASK-521_word_merged_cells.md) |
| **Owner** | Developer Agent |
| **Người báo cáo** | QA Audit (`2026-11-26`) |
| **Bằng chứng** | [04_TR-S12-004_word_365_web_audit_and_tickets.md](../08_testing/04_TR-S12-004_word_365_web_audit_and_tickets.md) |

## 1. Mô tả lỗi & Tác động

4 nhóm lỗi nghiêm trọng khi chỉnh sửa và định dạng trong bảng Word:
1. **Định dạng đoạn văn (`Căn lề`, `Danh sách`, `Thụt lề`, `Giãn dòng`), `Ctrl+X` (`onWordNativeCut`), `Xóa định dạng`, `Đổi chữ hoa/thường`, `Format Painter`, `Bình luận`, `Liên kết`, `Chú thích`, `Công thức`**: Không xử lý khi con trỏ nằm trong ô bảng (`activeWordCellParagraph()`), hoặc rơi nhầm về `selectedParagraph()` khiến **đoạn văn bản cuối cùng từng chọn ngoài bảng bị sửa/cắt oan** trong khi ô bảng không đổi. Đồng thời `applyWordRunFormat` bỏ qua vùng ô được kéo chọn (`wordCellSelection`) và bỏ qua bảng trong `wordMultiSelection`.
2. **Các tùy chọn kiểu bảng (`Banded Rows`, `First Column`, `Banded Columns`, `Last Row`)**: Không hoạt động như các cờ boolean độc lập (`w:tblLook`) mà ghi đè thay thế toàn bộ table style hiện tại (làm mất preset đang chọn và xung đột lẫn nhau).
3. **Thao tác cấu trúc bảng phá vỡ lưới OOXML có ô gộp (`w:gridSpan`/`w:vMerge`)**:
   - `deleteTableColumn` xóa luôn cả ô đang gộp ngang (`gridSpan > 1`) thay vì giảm `gridSpan` đi 1 → tạo hàng thiếu cột lệch bảng.
   - `insertTableColumn` chèn ô thừa ra ngoài ô gộp thay vì tăng `gridSpan`.
   - `deleteTableRow`/`insertTableRow` bỏ qua `w:vMerge` (`restart`/`continue`), làm ô `continue` bị mồ côi và không cập nhật chỉ số hàng trong `block.nested`.
   - `splitTableCells` tách 1 ô theo chiều ngang nhưng không cập nhật `w:tblGrid` và `w:gridSpan` của các hàng khác.
4. **Định dạng ô đánh chỉ số sai khi hàng có ô gộp trước đó**: `setTableColumnWidthPx`, `applyTableCellBorder`, `applyTableCellShading`, `setRowVerticalAlign` truy cập `w:tc` bằng chỉ số thô `cellIndex` thay vì vị trí cột lưới `cellAtColumn` → tô màu/viền/đổi rộng nhầm sang ô bên cạnh.

## 2. Nguyên nhân gốc (File & Dòng mã)

- `plugins/office-webapp/web/src/app/office-webapp.component.ts`: `4250-4271` (`onWordNativeCut`), `7791-7816` (`applyWordParagraphFormat`), `8167-8196` (`clearWordFormatting`), `8414-8453` (`changeWordCase`), `8568-8602` (`copyWordFormat`/`applyWordPainter`), `8623-8680` (`applyWordRunFormat`), `8207-8216` (`Style Options`).
- `plugins/office-webapp/web/src/app/office-webapp.component.html:736-771`: Nút Style Options gọi `runWordTableStyle(...)` / thay toàn bộ preset thay vì toggle cờ `tblLook`.
- `plugins/office-webapp/web/src/app/core/office/word-format.ts:108-111, 508-511`; `comments.ts:203-206`; `word-link.ts:8-10`; `word-notes.ts:55-59`; `word-equation.ts:25-29`: Chặn `if (block.kind !== 'paragraph') return false;`.
- `plugins/office-webapp/web/src/app/core/office/word-tables.ts`: `165-182`, `233-361`, `408-441`, `1023-1144`, `1323-1407`.

## 3. Các bước tái hiện

1. Click vào một đoạn văn ngoài bảng (nhớ vị trí), sau đó click vào một ô bảng bất kỳ, bôi đen chữ và bấm **Căn giữa** hoặc nhấn **Ctrl+X** → quan sát đoạn văn ngoài bảng bị đổi/cắt trong khi ô bảng đứng yên.
2. Bôi đen 1 hàng bằng cách kéo chọn chuột giữa các ô (`wordCellSelection`) rồi bấm **Đậm (B)** → chữ trong hàng không in đậm.
3. Tạo bảng 3×3, gộp `(row 0, col 0..1)`, chọn `(row 1, col 0)` rồi bấm **Xóa cột** hoặc chọn `(row 0, col 2)` để đổi màu nền → hàng bị lệch số cột hoặc tô sai ô.

## 4. Kết quả thực tế vs. Kỳ vọng chuẩn Word 365 Web

| Hạng mục | Thực tế | Kỳ vọng chuẩn Word 365 Web |
| :--- | :--- | :--- |
| Format đoạn văn / Cut / Link / Clear / Painter trong ô bảng | Bỏ qua ô bảng hoặc sửa nhầm đoạn văn bản ngoài bảng | Thực thi trực tiếp trên `activeWordCellParagraph()` hoặc `wordCellSelection` |
| Style Options bảng | Ghi đè mất preset style hiện có | Toggle từng cờ `firstRow`/`firstCol`/`lastRow`/`noHBand`/`noVBand` của `w:tblLook` giữ nguyên preset |
| Insert/Delete hàng-cột & tô màu/độ rộng trên bảng có merge | Lệch lưới cột, gãy `vMerge`, tô/chỉnh nhầm ô | Ánh xạ theo cột lưới thực tế (`gridSpan`/`vMerge`/`tblGrid`), giữ nguyên hình học bảng |

## 5. Tiêu chí nghiệm thu (AC)

- **AC-1**: `applyWordParagraphFormat`, `onWordNativeCut`, `applyWordRunFormat`, `clearWordFormatting`, `changeWordCase`, Format Painter và Insert Link/Comment hoạt động chính xác bên trong ô bảng đơn, nhiều đoạn trong ô và vùng chọn `wordCellSelection`.
- **AC-2**: `Banded Rows`, `First Column`, `Banded Columns`, `Last Row` toggle cờ `w:tblLook` trên preset đang active mà không phá hủy style.
- **AC-3**: Toàn bộ lệnh trong `word-tables.ts` tính theo grid column thật và xử lý đầy đủ `w:gridSpan`, `w:vMerge`, `w:tblGrid` và `block.nested`.
- **AC-4**: Có unit/smoke tests cho toàn bộ ca merge + insert/delete/split/shading/width và E2E test chỉnh sửa ô bảng.

## 6. Kết quả sửa (Developer Agent, 2026-11-27)

| AC | Cách xử lý | Bằng chứng |
| :--- | :--- | :--- |
| AC-1 | `applyWordParagraphFormat`/`applyWordRunFormat` thêm nhánh **ô bảng**: caret trong ô dùng `activeWordCellParagraph` + `applyParagraphFormatToParagraph` (tách từ `applyParagraphFormat`), vùng kéo chọn `wordCellSelection` áp cho mọi paragraph trong ô; `onWordNativeCut` cắt đúng `activeWordCellSelection` (không rơi về paragraph ngoài bảng); `captureWordSelection` giữ ngữ cảnh ô khi focus rời sang ribbon/popover | E2E `tableCellCheck`: Ctrl+E trong ô → ô `text-align:center`, paragraph ngoài giữ nguyên align/text; cut trong ô → ô mất chữ, text ngoài bảng nguyên vẹn |
| AC-2 | `setTableLookFlag` toggle từng cờ `w:tblLook`, giữ preset | Test có sẵn `word table options are independent flags` / `round-trip` + repaint preset vẫn PASS |
| AC-3 | `word-tables.ts`: `setGridSpan`; delete column co `gridSpan` thay vì xoá ô; insert column vào giữa merge thì tăng `gridSpan`; delete row promote `vMerge` continuation + dời `nested`; insert row nối `vMerge` + dời `nested`; split cells thêm `w:tblGrid` và nới `gridSpan` hàng khác; `rangeCellIndexes` cho shading/border/vertical-align; `setTableColumnWidthPx` map theo cột lưới | 6 test BUG-214 PASS: delete column `spans [2,2,2,2]`; insert column `spans [4,4,4,4]` row0 2 ô; delete vMerge row `restart` + nested 2; split `columns 4 / spans [4,4,4,4]`; shading merged theo cột lưới; width `w:w=1800` |
| AC-4 | 6 smoke test + E2E `tableCellCheck` | `npm run office:test` → **547 passed**, 2 failed **thuộc BUG-235** (xem ghi chú); parity **exit 0** |

**Ghi chú gate**: 2 test fail còn lại là `BUG-235 parseEquations scans tables…` và `BUG-235 spell avoids …` — **không thuộc BUG-214**, xuất hiện sau khi `smoke.mts` bị sửa lúc `03:26Z` (bộ test BUG-235 mới thêm, `BUG-235_*.md` là file mới) bởi tiến trình khác đang làm song song. Toàn bộ 6 test BUG-214 PASS; build PASS, i18n **1057/0**, parity **exit 0**. Giữ `In Progress` cho tới khi bộ test BUG-235 kia xanh để gate chung 0 failed.

