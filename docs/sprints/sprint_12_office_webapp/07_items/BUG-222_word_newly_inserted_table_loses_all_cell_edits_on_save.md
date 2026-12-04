# BUG-222: Bảng vừa chèn (`insertWordTable`) và block Bibliography/Mail-Merge thiếu `xmlNode`, làm mất sạch nội dung ô bảng khi lưu `.docx`

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-222` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug |
| **Mức độ** | `Critical` |
| **Trạng thái** | `Done` (QA — 2026-11-29) |
| **Phụ thuộc** | [TASK-524](./TASK-524_word_reading_rendering_editing_365_completion.md) |
| **Owner** | Frontend Developer Agent |
| **Người báo cáo** | QA Forensic Audit (`2026-11-26`) |
| **Bằng chứng** | [04_TR-S12-004_word_365_web_audit_and_tickets.md](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md) |

## 1. Mô tả lỗi & Tác động

Khi người dùng chèn một bảng mới vào tài liệu Word thông qua `insertWordTable` (ví dụ bảng 3x3), hàm tạo cấu trúc `<w:tc><w:p/></w:tc>` trong `document.xml` nhưng lại push `{ runs: [] }` vào `modelCells` mà **không gắn thuộc tính `xmlNode`** trỏ tới phần tử `<w:p>` vừa tạo. Do đó, mọi thao tác gõ chữ hoặc định dạng trong bất kỳ ô nào của bảng mới tạo đều gọi `syncParagraphRunsFromDom` -> `rewriteParagraphRuns`, và thoát ra ngay vì `paragraph.xmlNode` là `undefined`. Người dùng vẫn thấy chữ trên màn hình, nhưng khi lưu `.docx` và mở lại thì **toàn bộ bảng trống trơn (mất 100% dữ liệu vừa nhập)**.

Lỗi cùng mẫu (`missing xmlNode`) cũng xảy ra tại:
- `insertBibliography` (`word-citations.ts`): các đoạn tiêu đề và mục tài liệu tham khảo không gắn `xmlNode` -> sửa xong không lưu xuống `.docx`.
- `insertLabels` và `pageBreakBlock` (`word-mailmerge.ts`): các ô nhãn thư và ngắt trang không gắn `xmlNode` -> chỉnh sửa ô nhãn bị mất khi lưu `.docx`.

## 2. Nguyên nhân gốc (File & Dòng mã)

- `plugins/office-webapp/web/src/app/core/office/word-insert.ts:60-73` (`insertWordTable`):
  ```ts
  const pNode: XmlNode = { name: 'w:p', attrs: {}, text: '', children: [] }; // hiện tạo inline không lưu biến
  modelCells.push([{ runs: [] }]); // xmlNode bị bỏ trống (undefined)!
  ```
- `plugins/office-webapp/web/src/app/core/office/word-runs.ts:348-349` (`rewriteParagraphRuns`): bỏ qua khi `!paragraph.xmlNode`.
- `plugins/office-webapp/web/src/app/core/office/word-citations.ts:132-135` (`insertBibliography`).
- `plugins/office-webapp/web/src/app/core/office/word-mailmerge.ts:317-319, 397-402` (`pageBreakBlock`, `insertLabels`).

## 3. Các bước tái hiện

1. Mở bất kỳ file `.docx` nào -> chọn `Chèn -> Bảng` (ví dụ 3x3).
2. Click vào các ô trong bảng mới vừa chèn và gõ dữ liệu văn bản, in đậm một vài ô.
3. Lưu file `.docx` (Save / Export / Save to ERP) rồi mở lại file vừa lưu.

## 4. Kết quả thực tế vs. Kỳ vọng chuẩn Word 365 Web

| Hạng mục | Thực tế | Kỳ vọng chuẩn Word 365 Web |
| :--- | :--- | :--- |
| Chèn bảng mới rồi nhập liệu và Save | Bảng lưu ra có đủ khung 3x3 nhưng 100% ô đều trống rỗng | Mỗi `WordParagraph` trong `modelCells` trỏ đúng `xmlNode` `<w:p>` tương ứng; toàn bộ chữ và format trong ô được ghi đầy đủ vào `document.xml` |
| Chèn Bibliography / Labels / Page Break | Các `WordParagraph` sinh ra thiếu `xmlNode` | Mọi block được sinh từ authoring tools phải đồng bộ 2 chiều với `xmlNode` trong `w:body` |

## 5. Tiêu chí nghiệm thu (AC)

- **AC-1**: Sửa `insertWordTable` gắn đúng `xmlNode: cellP` cho từng `WordParagraph` ô bảng; đảm bảo chèn hàng/cột và nhập liệu/định dạng ngay sau khi chèn bảng mới đều lưu tròn vòng sang `.docx`.
- **AC-2**: Bổ sung `xmlNode` đầy đủ và đồng bộ `w:body.children` cho `insertBibliography` (`word-citations.ts`), `insertLabels` và `pageBreakBlock` (`word-mailmerge.ts`).
- **AC-3**: Bổ sung unit test round-trip: `insertWordTable` -> `rewriteParagraphRuns` trên từng ô -> `saveDocx` -> `parseDocx` xác nhận dữ liệu văn bản và định dạng còn nguyên vẹn.

## 6. Kết quả sửa (Developer Agent, 2026-11-27)

| AC | Cách xử lý trong mã | Bằng chứng (smoke) |
| :--- | :--- | :--- |
| AC-1 | `insertWordTable` gắn `xmlNode: cellP` cho **từng** `WordParagraph` ô bảng (`word-insert.ts:77`); `insertTableRow`/`insertTableColumn` cũng trỏ model vào `<w:p>` mới (`word-tables.ts:249-255, 300`) | test cũ `BUG-222 insertWordTable cell edits persist after saveDocx -> parseDocx` + **test mới** `BUG-222 new table keeps cell formatting and an inserted row after save` → ô `Bold cell` giữ `bold: true`, hàng chèn thêm giữ `New row` |
| AC-2 | `insertBibliography` gắn `xmlNode` cho tiêu đề/mục; `insertLabels` gắn `xmlNode: cellP` cho từng ô nhãn (`word-mailmerge.ts:465`); `pageBreakBlock(xmlNode)` nhận node thật từ `pageBreakNode()` | test cũ `…parseDocx` (tiêu đề “Tài liệu tham khảo” còn sau save) + **test mới** `BUG-222 insertLabels cell edits persist after saveDocx -> parseDocx` → ` X«Ten»` (chữ sửa còn, merge field còn) |
| AC-3 | 3 test round-trip: chữ trong ô, **định dạng + hàng chèn**, **ô nhãn** | `npm run office:test` → **522 passed, 0 failed** |

Ghi chú kỹ thuật: run `mergeField` được xem là **non-text** (atomic), nên chèn text vào ô nhãn rơi **trước** field — test khẳng định đúng điều đó (` X` + `«Ten»`), không phải bug. Trạng thái `Resolved`, chờ QA xác nhận `Done`.

