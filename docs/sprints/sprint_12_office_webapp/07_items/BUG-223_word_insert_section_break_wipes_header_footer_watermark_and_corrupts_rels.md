# BUG-223: `insertSectionBreak` xóa sạch Header/Footer/Watermark chưa lưu, tạo `r:id` treo và nhân bản xung đột quan hệ giữa các Section

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-223` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug |
| **Mức độ** | `Critical` |
| **Trạng thái** | `Done` (QA — 2026-11-29) |
| **Phụ thuộc** | [TASK-524](./TASK-524_word_reading_rendering_editing_365_completion.md) |
| **Owner** | Frontend Developer Agent |
| **Người báo cáo** | QA Forensic Audit (`2026-11-26`) |
| **Bằng chứng** | [04_TR-S12-004_word_365_web_audit_and_tickets.md](../08_testing/04_TR-S12-004_word_365_web_audit_and_tickets.md) |

## 1. Mô tả lỗi & Tác động

1. **Xóa sạch chỉnh sửa Header/Footer/Watermark và gây corrupt file `.docx`**: Các hàm `ensureHeaderFooter`, `setHeaderFooterText`, `insertPageNumberField` và `setWatermark` chỉ sửa in-memory `ref.xmlRoot` chứ không serialize ngược lại `document.packageEntries` (`word/headerN.xml`, `word/footerN.xml`). Khi gọi `insertSectionBreak`, hàm ngay lập tức chạy `parseSections(document, document.packageEntries)`, đọc lại dữ liệu cũ từ `packageEntries`:
   - Mọi chỉnh sửa chưa lưu trên Header/Footer/Watermark bị **hoàn tác mất sạch**.
   - Với Header/Footer mới tạo chưa có mặt trong `packageEntries`, `findZipEntry` trả về `null` khiến `HeaderFooterRef` biến mất khỏi `document.sections`, trong khi `<w:headerReference r:id="rIdHdr1"/>` và `<Relationship Target="header1.xml"/>` vẫn nằm lại thành **quan hệ treo**, làm Microsoft Word báo lỗi file hỏng khi mở.
2. **Nhân bản `r:id` trùng giữa 2 Section**: `cloneNode(finalSection)` sao chép nguyên `w:headerReference`/`w:footerReference` với cùng `r:id`, làm cả 2 section trỏ chung một file XML và ghi đè lẫn nhau.
3. **Lỗi `addRelationship` & đường dẫn `.rels` cứng**: `word-section.ts` dùng `rIdHdrN`/`rIdFtrN` gán cứng nhưng lại bỏ qua `rId` thực sự do `insertRelationshipXml` trả về khi trùng ID, không đảm bảo `xmlns:r` trên root, và hardcode `word/_rels/document.xml.rels` (bỏ qua các tài liệu có `mainDocumentPath` khác như `word/document2.xml`).

## 2. Nguyên nhân gốc (File & Dòng mã)

- `plugins/office-webapp/web/src/app/core/office/word-section.ts:134-147` (`ensureHeaderFooter`), `278-295` (`insertSectionBreak`), `468` (`word/_rels/document.xml.rels`), `479-485` (`addRelationship`).

## 3. Các bước tái hiện

1. Mở file `.docx` chưa có Header -> thêm Header (hoặc Watermark) mới -> nhập nội dung.
2. Gọi `insertSectionBreak` (`Bố cục -> Ngắt -> Section Break`).
3. Quan sát Header vừa tạo biến mất; bấm Lưu `.docx` -> mở bằng Microsoft Word.

## 4. Kết quả thực tế vs. Kỳ vọng chuẩn Word 365 Web

| Hạng mục | Thực tế | Kỳ vọng chuẩn Word 365 Web |
| :--- | :--- | :--- |
| Thêm Header/Watermark rồi chèn Section Break | Mất chỉnh sửa Header/Footer/Watermark; lưu ra `.docx` có `r:id` trỏ tới `header1.xml` không tồn tại | Serialize ngay mọi part Header/Footer đang sửa vào `packageEntries` (hoặc giữ reference sống), không để dangling `r:id` |
| `addRelationship` & `mainDocumentPath` | Bỏ qua `rId` trả về nếu đụng ID; hardcode `document.xml.rels` | Dùng đúng `rId` trả về từ `insertRelationshipXml`, giải quyết `.rels` động theo `document.mainDocumentPath` |

## 5. Tiêu chí nghiệm thu (AC)

- **AC-1**: Đồng bộ `serializeSections` / cập nhật `document.packageEntries` ngay trước khi `insertSectionBreak` re-parse (hoặc không xóa mất in-memory `HeaderFooterRef`), bảo toàn 100% nội dung Header/Footer/Watermark.
- **AC-2**: Cập nhật `ensureHeaderFooter` & `addRelationship` sử dụng `rId` thực tế trả về từ `insertRelationshipXml`, bổ sung `xmlns:r` khi thiếu và đọc `.rels` theo `mainDocumentPath`.
- **AC-3**: Có test round-trip tạo Header + Watermark -> `insertSectionBreak` -> `saveDocx` -> `parseDocx` kiểm chứng XML/ZIP không có `r:id` mồ côi.

## 6. Kết quả sửa (Developer Agent, 2026-11-27)

| AC | Cơ chế trong mã | Bằng chứng (smoke) |
| :--- | :--- | :--- |
| AC-1 | `insertSectionBreak` gọi `headerFooterParts(document)` và **ghi mọi part Header/Footer đang sửa vào `packageEntries` trước khi** `parseSections` đọc lại; `saveDocx` cũng flush `headerFooterParts` nên chỉnh sửa Header/Footer/Watermark không cần chèn section break vẫn được lưu | `BUG-223 insertSectionBreak preserves unsaved header without dangling rId` → `UnsavedHeaderKeep` còn ở section 0; `BUG-223 watermark survives insertSectionBreak and save -> parse` → `watermark = CONFIDENTIAL`, 2 section |
| AC-2 | `ensureHeaderFooter` dùng `actualRelId` trả về từ `addRelationship`/`insertRelationshipXml` (không dùng id gán cứng), thêm `xmlns:r` cho root khi thiếu, `.rels` lấy theo `relsPathForDocument(document)` (tôn trọng `mainDocumentPath`) | `BUG-223 custom mainDocumentPath writes header rels to document2.xml.rels` → path `word/document2.xml`, id va chạm `rIdHdr1` nên cấp `rId1`, `Target = header1.xml` |
| AC-3 | 3 test round-trip `saveDocx -> parseDocx`; `parseSections` chỉ trả `HeaderFooterRef` khi `r:id` phân giải được, nên ref rỗng = không có `r:id` mồ côi | `npm run office:test` → **533 passed, 0 failed** |

Ghi chú: phần mã đã đúng từ trước (nằm trong đợt chuẩn hoá schema BUG-232); lỗ hổng còn lại là **thiếu test cho `mainDocumentPath` khác tên và cho Watermark**, đã bổ sung. Trạng thái `Resolved`, chờ QA xác nhận `Done`.

