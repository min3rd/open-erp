# BUG-206: Bật danh sách bullet/numbered trên file .docx đã có numbering làm hỏng XML `word/numbering.xml`

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-206` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug |
| **Mức độ** | `Critical` |
| **Trạng thái** | `Done` (QA — 2026-11-29) |
| **Phụ thuộc** | [TASK-524](./TASK-524_word_reading_rendering_editing_365_completion.md) |
| **Owner** | Developer Agent |
| **Người báo cáo** | QA Audit (`2026-11-26`) |
| **Bằng chứng** | [word-365-gap-audit-report.json](../08_testing/evidence/word-365-gap-audit-report.json), [04_TR-S12-004_word_365_web_audit_and_tickets.md](../08_testing/04_TR-S12-004_word_365_web_audit_and_tickets.md) |

## 1. Mô tả lỗi & Tác động

Khi người dùng mở bất kỳ file `.docx` nào vốn đã chứa part `word/numbering.xml` (nhưng chưa có sẵn `w:numId="9001"`) và bấm bật danh sách **Bullets** hoặc **Numbering** (hay áp dụng Multilevel List ở tài liệu có sẵn `word/numbering.xml`), hàm tạo định nghĩa danh sách chèn thẻ `<w:abstractNum w:abstractNumId="9001">` **vào trước thẻ gốc `<w:numbering>`**, tạo ra XML có nhiều root node bất hợp lệ (`<?xml ...?><w:abstractNum ...>...<w:numbering ...>`). File `.docx` xuất ra bị hỏng cấu trúc OOXML và bị Microsoft Word báo lỗi không thể mở khi mở lại.

## 2. Nguyên nhân gốc (File & Dòng mã)

- `plugins/office-webapp/web/src/app/core/office/word-format.ts:408-421` (`ensureNumberingPart`):
  - Dòng `410` tìm vị trí chèn với `const firstNum = xml.indexOf('<w:num');`.
  - Vì thẻ gốc của file là `<w:numbering xmlns:w="...">`, chuỗi con `<w:num` **khớp ngay tại thẻ mở `<w:numbering`** (chỉ số trước root element) thay vì thẻ `<w:num ` hoặc `<w:num>`.
  - Dòng `412` (`xml = xml.slice(0, firstNum) + abs + xml.slice(firstNum);`) chèn toàn bộ `abstractNumbering()` ra ngoài và trước thẻ gốc `<w:numbering>`.

## 3. Các bước tái hiện

1. Mở một file `.docx` có sẵn `word/numbering.xml` (ví dụ `sample-real-proposal.docx` hoặc bất kỳ file Word thật nào có danh sách/heading đánh số).
2. Đặt con trỏ vào một đoạn văn bản thường và bấm **Bullets** hoặc **Numbering** trên Ribbon Home.
3. Xuất/tải file `.docx` về máy hoặc kiểm tra nội dung `word/numbering.xml` bằng bộ đọc.
4. Quan sát kết quả đã kiểm chứng bằng Node repro (`word-365-gap-audit-report.json` → `numberingCorruptRepro`):
   - `abstractIdx = 38`, `rootOpenIdx = 487` (`prependedBeforeRoot = true`).
   - Đầu file trở thành: `<?xml version="1.0" encoding="UTF-8"?><w:abstractNum w:abstractNumId="9001">...<w:numbering ...>`.

## 4. Kết quả thực tế vs. Kỳ vọng chuẩn Word 365 Web

| Hạng mục | Thực tế | Kỳ vọng chuẩn Word 365 Web |
| :--- | :--- | :--- |
| Chèn định nghĩa list vào `word/numbering.xml` có sẵn | `<w:abstractNum>` bị chèn trước thẻ gốc `<w:numbering>`, làm hỏng XML, Word không mở lại được file đã lưu | Mọi `<w:abstractNum>` phải nằm **bên trong** `<w:numbering>` và đứng **trước** toàn bộ các thẻ `<w:num ...>` theo đúng schema `CT_Numbering` |

## 5. Tiêu chí nghiệm thu (AC)

- **AC-1**: Sửa `ensureNumberingPart` để khớp chính xác thẻ `<w:num ` / `<w:num>` (hoặc thao tác bằng `parseXml`/`serializeXml` hoặc regex `/<w:num[\s>]/`) đảm bảo toàn bộ `<w:abstractNum>` nằm sau `<w:numbering ...>` và trước `<w:num ...>`.
- **AC-2**: Kiểm tra tương tự vòng `MULTILEVEL_DEFS` (`lines 422-436`) và tránh đụng độ `abstractNumId`/`numId` `9001..9005` nếu file gốc đã dùng ID trùng.
- **AC-3**: Bổ sung test trong `smoke.mts` tạo `.docx` có sẵn `word/numbering.xml`, bật Bullet/Numbering, chạy `saveDocx` -> `parseXml` / `parseDocx` thành công và kiểm chứng mở lại sạch trên Microsoft Word 16 COM.

## 6. Kết quả sửa (Developer Agent, 2026-11-27)

| AC | Cách xử lý | Bằng chứng |
| :--- | :--- | :--- |
| AC-1 | `ensureNumberingPart` chèn `<w:abstractNum>` bằng `/<w:num[\s>]/` (không còn `indexOf('<w:num')` khớp nhầm thẻ gốc `<w:numbering`), nên mọi abstractNum nằm **sau `<w:numbering …>` và trước `<w:num …>`**; nếu part chỉ có abstractNum thì chèn trước `</w:numbering>` | test `BUG-206 ensureNumberingPart keeps abstractNum inside w:numbering and before w:num` |
| AC-2 | `allocateId` quét toàn bộ `w:abstractNumId`/`w:numId` đang dùng; nếu `9001..9005` đã bị chiếm thì cấp id mới `max(9006, ids)+1` và **không sửa** định nghĩa gốc | test `BUG-206 reserved id collision allocates a fresh numId and keeps the original list` |
| AC-3 | Test tạo `.docx` có sẵn `word/numbering.xml` (cả trường hợp id thường và trường hợp trùng 9001), bật Bullet, `saveDocx` → `parseDocx` lại và kiểm tra root `w:numbering` duy nhất + `<w:num w:numId="<id mới>">` | test `BUG-206 saved docx reparses numbering with one w:numbering root and the fresh id`; `npm run office:test` → **518 passed, 0 failed** |

Ghi chú: kiểm chứng mở lại bằng **Microsoft Word 16 COM** nằm trong kịch bản QA (không chạy được trong CI headless); phần cấu trúc OOXML đã được phủ bằng parse/save round-trip. Trạng thái `Resolved`, chờ QA xác nhận `Done`.

