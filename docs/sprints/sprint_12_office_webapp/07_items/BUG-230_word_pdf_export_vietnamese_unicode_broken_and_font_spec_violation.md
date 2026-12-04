# BUG-230: Xuất PDF hỏng hoàn toàn bảng mã `ToUnicode` cho chữ tiếng Việt (> `U+00FF`) và thiếu `/FontFile2`

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-230` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug |
| **Mức độ** | `High` |
| **Trạng thái** | `Done` (QA — 2026-11-29) |
| **Phụ thuộc** | [BUG-217](./BUG-217_word_pdf_export_text_layer_offset_and_docx_save_roundtrip.md) |
| **Owner** | Frontend Developer Agent |
| **Người báo cáo** | QA Forensic Audit (`2026-11-26`) |
| **Bằng chứng** | [04_TR-S12-004_word_365_web_audit_and_tickets.md](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md) |

## 1. Mô tả lỗi & Tác động

Ngoài lỗi lệch hệ tọa độ `1.333x` đã ghi nhận tại `BUG-217`, lớp text PDF xuất ra từ `word-pdf.ts` (`imagesToPdf`) bị hỏng nặng với toàn bộ văn bản **tiếng Việt có dấu và mọi ký tự Unicode > `U+00FF`**:

1. **Vi phạm đặc tả `ToUnicode` CMap (ISO 32000-1 §9.10.3)**: Dòng `68` ghi một dải duy nhất `1 beginbfrange\n<0000> <FFFF> <0000>\nendbfrange\n`. Theo chuẩn PDF (và Adobe Tech Note #5411), `beginbfrange` **chỉ được phép tăng byte cuối cùng** và không bao giờ được vượt ranh giới 256 mã `0xXX00..0xXXFF` (`lastByte(dst) <= 255 - (srcCode2 - srcCode1)`). Do đó PDFium (Chrome/Edge), Poppler (`pdftotext`) và Acrobat từ chối CMap hoặc chỉ giữ byte thấp -> **copy/paste hoặc Ctrl+F tìm kiếm chữ tiếng Việt (`ă`, `đ`, `ơ`, `ư`, `ế`, `ệ`, `ộ`, `ữ`...) ra toàn ký tự sai/rác**.
2. **Khai báo `/CIDFontType2 /BaseFont /OpenERPText` thiếu `/FontFile2`**: `/FontDescriptor` không nhúng luồng TrueType `/FontFile2`, vi phạm ISO 32000-1 nên các trình đọc PDF nghiêm ngặt (Acrobat, macOS Preview) báo lỗi thiếu font khi trích xuất văn bản.
3. **`/DW 1000` cố định 1-em & thay ký tự ngoài BMP thành `?`**: Toàn bộ glyph bị gắn độ rộng 1000 đơn vị (~rộng gấp đôi chữ thường khi bôi đen chọn văn bản); `utf16Hex` ép mọi ký tự > `U+FFFF` (hoặc surrogate pair) thành `?` (`0x3F`).

## 2. Nguyên nhân gốc (File & Dòng mã)

- `plugins/office-webapp/web/src/app/core/office/word-pdf.ts:59-81`:
  - Dòng `59-63`: font `/Subtype /CIDFontType2 /BaseFont /OpenERPText /DW 1000` không có `/FontFile2`.
  - Dòng `68`: `1 beginbfrange\n<0000> <FFFF> <0000>\nendbfrange\n`.
  - Dòng `78`: `utf16Hex` thay ký tự `> 0xFFFF` bằng `0x3F`.

## 3. Các bước tái hiện

1. Tạo hoặc mở file `.docx` có văn bản tiếng Việt: `"Tiếng Việt: ă đ ơ ư ế ệ ộ"`.
2. Xuất sang PDF (`Tệp -> Tải xuống PDF`).
3. Mở PDF bằng Chrome PDF viewer hoặc Adobe Acrobat / chạy `pdftotext`: thử `Ctrl+F` tìm `"Việt"` hoặc bôi đen copy-paste đoạn văn vừa xuất.

## 4. Kết quả thực tế vs. Kỳ vọng

| Hạng mục | Thực tế | Kỳ vọng |
| :--- | :--- | :--- |
| Tìm kiếm (`Ctrl+F`) & Copy/Paste tiếng Việt trong PDF | Sai ký tự hoặc không tìm thấy dấu tiếng Việt (`U+0102`..`U+1EF9`) | Copy/Paste và `Ctrl+F` trích xuất chính xác 100% chuỗi tiếng Việt Unicode |
| Tuân thủ ISO 32000-1 `ToUnicode` CMap | `<0000> <FFFF>` vượt ranh giới 256 byte | Sinh `beginbfchar` / `beginbfrange` hợp lệ theo từng khối tối đa `0xXX00..0xXXFF` (hoặc ánh xạ đúng GID/charCode), hỗ trợ UTF-16BE đầy đủ |
| Độ rộng `/W` khi bôi đen | Cố định `/DW 1000` | Tính tỷ lệ `/W` bám sát độ rộng chữ thực tế (phối hợp sửa đơn vị point trong `BUG-217`) |

## 5. Tiêu chí nghiệm thu (AC)

- **AC-1**: Thay thế dải `<0000> <FFFF>` không hợp lệ bằng bảng `beginbfchar` hoặc các `beginbfrange` từng trang `0xXX00..0xXXFF` chuẩn ISO 32000-1 (hỗ trợ cả ký tự ngoài BMP qua UTF-16BE surrogate pair), cùng font/font descriptor hợp chuẩn PDF.
- **AC-2**: Kiểm chứng bằng `pdftotext` hoặc PDFium thực tế trên tài liệu tiếng Việt (`Tệp -> Tải xuống PDF`): văn bản trích xuất và tọa độ tìm kiếm (`BUG-217`) khớp 100% với nội dung gốc.


## 6. Ghi nhận xử lý & Kiểm chứng (Developer — 2026-11-27)

- **Cách xử lý (theo kiến trúc ONLYOFFICE `core/PdfWriter`)**: Viết `buildMinimalTrueTypeFont()` thuần TypeScript trong `word-pdf.ts` phát luồng SFNT `/FontFile2` hợp chuẩn (`OS/2`, `cmap`, `glyf`, `head` kèm `checkSumAdjustment`, `hhea`, `hmtx`, `loca`, `maxp`, `name`, `post`), luồng `/CIDToGIDMap` ánh xạ BMP CID + PUA non-BMP CID sang GID nén, mảng `/W` độ rộng từng CID, toán tử `Tz` co giãn độ rộng dòng và `ToUnicode` CMap `beginbfchar` chuẩn ISO 32000-1 (hỗ trợ cả tiếng Việt dấu tổ hợp/sẵn và UTF-16BE surrogate pair ngoài BMP).
- **Kiểm chứng**: Smoke `BUG-230 PdfWriter emits /FontFile2 SFNT stream, /CIDToGIDMap, /W, Tz scaling & ISO 32000-1 ToUnicode for Vietnamese + non-BMP` (`hasFontFile2: true`) PASS (**568/568**); kiểm tra thực tế bằng Python `pypdf.PdfReader.extract_text()` trích đúng chuỗi `'Tiếng Việt: ă đ ơ ư ế ệ ộ'`; `qa-word-web-365-parity.mjs` (`pdfMagicOk: true`) PASS. Trạng thái: `Resolved`, chờ QA xác nhận `Done`.
