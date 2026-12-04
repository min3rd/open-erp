# BUG-217: Lớp text ẩn xuất PDF sai hệ tọa độ pixel/point (1.333×); xuất DOCX rơi quan hệ comment, mất `w:rStyle`/`w:b w:val="0"` & lệch vị trí footnote

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-217` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug |
| **Mức độ** | `High` |
| **Trạng thái** | `Done` (QA — 2026-11-29) |
| **Phụ thuộc** | [TASK-524](./TASK-524_word_reading_rendering_editing_365_completion.md) |
| **Owner** | Developer Agent |
| **Người báo cáo** | QA Audit (`2026-11-26`) |
| **Bằng chứng** | [04_TR-S12-004_word_365_web_audit_and_tickets.md](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md) |

## 1. Mô tả lỗi & Tác động

Hai nhóm lỗi xuất file (Export PDF & Save DOCX):
1. **Xuất PDF (`File > Export > PDF` & `PDF with comments`)**:
   - Lớp text tìm kiếm ẩn trong PDF đặt sai tỉ lệ tọa độ (`1.333×`): kích thước trang và cỡ chữ đã nhân `0.75` về hệ PDF point (`612×792` pt), nhưng tọa độ `x` và `y` vẫn lấy trực tiếp bằng CSS pixel (`height = 1056 px`), khiến **text phần đầu trang nằm vọt ra ngoài MediaBox (`y ≈ 948 > 792`)** và lệch sang phải 33%. Khi bôi đen/tìm kiếm chữ trong PDF ở Chrome/Acrobat, vùng highlight bị lệch hoàn toàn khỏi hình ảnh chữ hiển thị.
   - Các trang nội dung bị rasterize thành ảnh JPEG qua `SVG foreignObject` (làm mờ chữ, mất link clickable, mất font nhúng); ký tự Unicode ngoài BMP (ví dụ emoji) bị biến thành `?`; danh sách bình luận dài dồn vào 1 trang quá khổ không phân trang.
2. **Lưu `.docx` (`saveDocx` / `runNode` / `ensureNote` / `splitWordParagraph`)**:
   - Khi xóa hết comment, `docx-save.ts` xóa file `word/comments.xml` & `commentsExtended.xml` nhưng để lại `<Relationship>` & `<Override>` mồ côi trong `.rels` và `[Content_Types].xml`, khiến Microsoft Word báo cảnh báo sửa lỗi file.
   - `runNode` bỏ sót `w:rStyle` (mất character style), thiếu `w:eastAsia` trong `w:rFonts`, và không xuất `<w:b w:val="0"/>`/`<w:i w:val="0"/>` khi người dùng tắt đậm/nghiêng cục bộ trên đoạn Heading → mở lại chữ tự đậm/nghiêng trở lại.
   - `ensureNote` luôn nối `<w:footnoteReference>` vào **cuối đoạn** XML dù đã chèn vào giữa câu trong model; `footnotes.xml`/`endnotes.xml` thiếu tag `<w:footnoteRef/>`/`<w:endnoteRef/>`.
   - `splitWordParagraph` nhân bản nguyên xi XML node gốc nên sinh trùng `<w:sectPr>` và trùng ID `commentRangeStart/End`, `bookmarkStart/End` trên cả 2 đoạn sau khi nhấn Enter.

## 2. Nguyên nhân gốc (File & Dòng mã)

- `plugins/office-webapp/web/src/app/office-webapp.component.ts:2796-2893` (`rasterizeWordPage`, `pdfTextLines`), `2759-2794` (`buildCommentsExportPage`), `4934-4944` (`splitWordParagraph`).
- `plugins/office-webapp/web/src/app/core/office/word-pdf.ts:59-92`.
- `plugins/office-webapp/web/src/app/core/office/docx-save.ts:57-62`.
- `plugins/office-webapp/web/src/app/core/office/word-runs.ts:450-494` (`runNode`).
- `plugins/office-webapp/web/src/app/core/office/word-notes.ts:65-95` (`ensureNote`).

## 3. Các bước tái hiện

1. Xuất bất kỳ file Word nào thành `.pdf`, mở trong Edge/Chrome/Acrobat và bấm `Ctrl+F` tìm một từ ở đầu trang → hộp tô sáng tìm kiếm lệch vị trí hoặc không hiện trên chữ.
2. Xóa toàn bộ comment trong tài liệu rồi lưu `.docx`; hoặc chèn Footnote ở giữa đoạn văn, lưu `.docx` và mở lại → footnote nhảy xuống cuối câu; hoặc tắt đậm cho 1 từ trong Heading 1, lưu & mở lại → từ đó tự in đậm trở lại.

## 4. Kết quả thực tế vs. Kỳ vọng chuẩn Word 365 Web

| Hạng mục | Thực tế | Kỳ vọng chuẩn Word 365 Web |
| :--- | :--- | :--- |
| PDF text layer (`x`, `y`) | Trộn CSS px vào tọa độ PDF point (`y > MediaBox.height`), bôi đen/search lệch 1.333× | Nhân đồng bộ `0.75` cho `x` và `height * 0.75 - (top + size) * 0.75`, bôi đen/tìm kiếm khớp từng dòng |
| Xuất PDF bình luận dài | Nhồi tất cả bình luận vào 1 trang quá khổ | Phân trang bình luận sạch theo khổ giấy chuẩn |
| Lưu `.docx` | Rels mồ côi khi xóa comment; mất `w:rStyle` & `val="0"`; footnote nhảy cuối câu; Enter nhân bản ID | File `.docx` sạch 100% theo schema OOXML, giữ đúng vị trí footnote, `val="0"` và không trùng ID |

## 5. Tiêu chí nghiệm thu (AC)

- **AC-1**: Quy đổi chính xác toàn bộ tọa độ `pdfTextLines` (`x * 0.75`, `y = Math.max(0, (height - top - lineH) * 0.75)`) + phân trang danh sách bình luận khi export `-comments.pdf` (kiểm chứng bằng `pypdf` & bôi đen trên Chrome).
- **AC-2**: `docx-save.ts` dọn sạch `<Relationship>` và `<Override>` tương ứng khi xóa part `comments.xml`/`commentsExtended.xml`.
- **AC-3**: `runNode` ghi đầy đủ `w:rStyle`, `w:eastAsia`, và `<w:b w:val="0"/>` / `<w:i w:val="0"/>` khi định dạng bị tắt đè so với style đoạn.
- **AC-4**: `ensureNote` chèn `w:footnoteReference` đúng offset run + `<w:footnoteRef/>` trong `footnotes.xml`; `splitWordParagraph` chỉ giữ `<w:sectPr>` ở đoạn thứ 2 (hoặc gốc tùy chuẩn Word) và không nhân bản trùng ID `bookmark`/`commentRange`.


## 6. Ghi nhận xử lý & Kiểm chứng (Developer — 2026-11-27)

- **Cách xử lý**:
  - **PDF Export (`office-webapp.component.ts`, `word-pdf.ts`)**: quy đổi chuẩn `px * 0.75` + `width` dòng để xuất `Tz` horizontal scaling chuẩn `PdfWriter` và phân trang danh sách bình luận nhiều trang (`buildCommentsExportPages`, khổ `816x1056`).
  - **DOCX Round-trip (`docx-save.ts`, `word-runs.ts`, `word-notes.ts`)**: dọn `comments*.xml` rels/ContentTypes khi rỗng; `runNode()` xuất đủ `w:rStyle`, `w:eastAsia`, `w:b val="0"`/`w:i val="0"`; `ensureNote()` thêm `<w:footnoteRef/>`/`<w:endnoteRef/>` và chèn `w:footnoteReference` đúng offset qua `rewriteParagraphRuns`; `splitWordParagraph()` loại bỏ `<w:sectPr>` và ID `bookmark`/`commentRange` trùng khỏi đoạn tách.
- **Kiểm chứng**: Smoke `BUG-217 saveDocx cleans orphan comment refs, writes w:eastAsia/w:b val=0, places footnote mid-paragraph + w:footnoteRef` PASS (**568/568**); `qa-word-web-365-parity.mjs` (`pdfMagicOk: true`) & `qa-word-authoring-e2e.mjs` (`COM_OK=True paras=14 tables=1`) exit `0`. Trạng thái: `Resolved`, chờ QA xác nhận `Done`.
