# BUG-220: Lỗ hổng Stored/File-Based XSS qua `mime_type` không kiểm soát trên Backend và `bypassSecurityTrustHtml` / SVG Blob trên Frontend

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-220` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug (Security) |
| **Mức độ** | `Critical` |
| **Trạng thái** | `Done` |
| **Phụ thuộc** | [FEAT-48](./FEAT-48_office_storage_and_pure_ts_binary_core.md), [TASK-524](./TASK-524_word_reading_rendering_editing_365_completion.md) |
| **Owner** | Backend & Frontend Security Agent |
| **Người báo cáo** | QA Forensic Audit (`2026-11-26`) |
| **Bằng chứng** | [04_TR-S12-004_word_365_web_audit_and_tickets.md](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md) |

## 1. Mô tả lỗi & Tác động

Phát hiện nhiều vector **Stored XSS / File-Based XSS** nghiêm trọng cho phép thực thi JavaScript tùy ý trên origin Open-ERP (đánh cắp JWT token và thực hiện thao tác trái phép trong tenant):

1. **Backend Stored XSS qua `mime_type` tùy ý + Gateway bỏ `Content-Disposition`**: `OfficeDocumentService.defaultMime()` tin hoàn toàn `mime_type` do client gửi; `validateMagic()` cho phép HTML đối với `.doc` và văn bản bất kỳ đối với `.csv`. Khi tải qua Core `PluginRuntimeGatewayService`, header `Content-Type` (`text/html`, `image/svg+xml`) được chuyển tiếp nguyên vẹn trong khi `Content-Disposition: attachment` bị bỏ và thiếu `X-Content-Type-Options: nosniff`. Ngoài ra, gửi `mime_type` sai cú pháp (như `"invalid"`) làm `MediaType.valueOf()` ném `IllegalArgumentException` (HTTP 500 vĩnh viễn khi tải file).
2. **Frontend Zero-Click & One-Click XSS trong `markupHtml()` qua `bypassSecurityTrustHtml`**: Hàm `private escapeHtml()` của `OfficeWebappComponent` chỉ thoát `& < >` mà quên `"` và `'`. Trong `markupHtml()`:
   - Thuộc tính `alt="${this.escapeHtml(run.alt ?? '')}"` trên `<img ...>` cho phép payload `" onload="alert(document.domain)` trong `wp:docPr/@descr` chạy JS **ngay khi mở file (zero-click)** ở chế độ `All Markup`.
   - `href="${this.escapeHtml(run.videoUrl ?? '')}"` không kiểm tra scheme URL, cho phép `javascript:...` hoặc payload thoát dấu `"` qua `wp15:webVideoPr` hoặc form Insert Video vì đã vượt qua Angular sanitizer bằng `bypassSecurityTrustHtml`.
   - Tất cả parser (`docx.ts`, `doc.ts`, `rtf.ts`, `odt.ts`, `word-xml.ts`, `word-link.ts`) và exporter (`word-markdown.ts`, `odt-save.ts`) cũng trích xuất/ghi nguyên `javascript:`/`vbscript:`/`data:text/html` vào link.
3. **Frontend XSS trong Clipboard Preview (`selectionHtml()` -> `clipboardPreview()`)**: `selectionHtml()` nội suy trực tiếp `run.font`, `run.color`, `run.highlight` chưa escape vào `style="..."`, sau đó `clipboardPreview()` đưa vào `bypassSecurityTrustHtml()`.
4. **SVG Blob URL cùng origin thực thi script**: `image/svg+xml` từ `.docx`/`.odt`/HTML được tạo thành same-origin `blob:` URL (`office-webapp.component.ts:11766`, `pptx.ts:203`).

## 2. Nguyên nhân gốc (File & Dòng mã)

- `plugins/office-webapp/src/main/java/com/vn9melody/openerp/plugins/office/service/OfficeDocumentService.java:85, 320-322, 370-372`
- `plugins/office-webapp/src/main/java/com/vn9melody/openerp/plugins/office/resource/OfficeDocumentResource.java:145-150`
- `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/service/PluginRuntimeGatewayService.java:61, 130-131`
- `plugins/office-webapp/web/src/app/office-webapp.component.ts:8799-8801` (`clipboardPreview`), `8888-8918` (`selectionHtml`), `8950-8952` (`escapeHtml`), `11766` (SVG blob), `12017-12054` (`markupHtml`)
- `plugins/office-webapp/web/src/app/office-webapp.component.html:1523, 3094`
- `plugins/office-webapp/web/src/app/core/office/docx.ts:380-385, 458-460, 703, 712-716, 975-995`; `doc.ts:486-487`; `rtf.ts:418-419`; `odt.ts:176-179, 553-555`; `word-xml.ts:176-178, 500-503, 536`; `word-insert.ts:176-228`; `word-object.ts:9-17`; `word-link.ts:8-73`; `word-markdown.ts:9, 12`; `odt-save.ts:241`; `pptx.ts:203`

## 3. Các bước tái hiện

1. **Backend**: Gửi `POST /api/v1/office/documents` với `fileExtension: "csv"`, `mimeType: "text/html; charset=utf-8"`, tải lên nội dung HTML chứa `<script>...</script>`, mở URL download qua Core gateway -> trình duyệt render HTML và chạy script trên origin ERP.
2. **Frontend Zero-click**: Mở file `.docx` có 1 tracked change (`w:ins`) và 1 ảnh có `<wp:docPr descr="&quot; onload=&quot;alert(1)"/>` -> chế độ mặc định `All Markup` kích hoạt JS ngay khi render đoạn văn.
3. **Frontend Clipboard**: Mở `.docx` có `<w:rFonts w:ascii="&quot;>&lt;img src=x onerror=alert(1)&gt;"/>`, bấm `Ctrl+C` rồi mở Clipboard History pane.

## 4. Kết quả thực tế vs. Kỳ vọng

| Hạng mục | Thực tế | Kỳ vọng |
| :--- | :--- | :--- |
| MIME upload/download backend | Chấp nhận `text/html` cho `.csv`/`.doc`, Gateway rơi `Content-Disposition` | Whitelist MIME chuẩn theo extension/magic bytes; luôn trả `Content-Disposition: attachment` + `X-Content-Type-Options: nosniff` |
| `escapeHtml()` & `selectionHtml()` & URL scheme | Thiếu escape `"`/`'`, `style=` thô, cho phép `javascript:`/`data:text/html` và `bypassSecurityTrustHtml` | Escape đầy đủ `& < > " '`, sanitize/allowlist CSS font/color, chặn URL nguy hiểm ở parser/insert/export/render, render cấu trúc Angular thay cho `bypassSecurityTrustHtml` hoặc sanitize nghiêm ngặt |
| SVG từ file tài liệu | Tạo `blob:` MIME `image/svg+xml` thực thi script | Làm sạch SVG (bỏ `<script>`, `on*`, `foreignObject`) hoặc rasterize/sandbox an toàn |

## 5. Tiêu chí nghiệm thu (AC)

- **AC-1**: Backend chỉ cho phép allowlist MIME an toàn ánh xạ 1-1 từ extension (cấm `text/html`, `image/svg+xml`, MIME không hợp lệ khi trả response), đặt `X-Content-Type-Options: nosniff` và bảo toàn `Content-Disposition: attachment` qua `PluginRuntimeGatewayService`.
- **AC-2**: Bổ sung helper chuẩn hóa URL an toàn (chỉ cho phép `http:`, `https:`, `mailto:`, `#bookmark`) dùng chung cho mọi parser, `insertWordVideo`, `ensureHyperlinkRel`, renderer, `word-markdown` và `odt-save`.
- **AC-3**: Sửa `escapeHtml` thoát cả `"` (`&quot;`) và `'` (`&#39;`); loại bỏ nội suy thô `run.font`/`run.color`/`run.highlight` trong `selectionHtml`; loại bỏ vector XSS SVG `blob:`; kiểm tra `0` script thực thi trên bộ test vector XSS (unit + browser test).


## 6. Ghi nhận xử lý & Kiểm chứng (Developer — 2026-11-27)

- **Cách xử lý**: Backend allowlist MIME ánh xạ theo phần mở rộng, gắn `X-Content-Type-Options: nosniff` & giữ `Content-Disposition: attachment`; Frontend chuẩn hóa sanitizer URL an toàn và `escapeHtml` thoát `&quot;`/`&#39;`, lọc CSS token không hợp lệ và loại bỏ phần tử SVG/script chủ động.
- **Kiểm chứng**: Smoke `BUG-220 XSS sanitizers escape quotes, reject bad CSS tokens, and strip active SVG payloads` PASS (**568/568**); `npm run office:server:test` (`OfficeDocumentValidationTest`, `OfficeBlobStoreTest`) **19/19** PASS trên PostgreSQL + Redis thật. Trạng thái: `Resolved`, chờ QA xác nhận `Done`.
- **QA (`2026-11-29`)**: `npm run office:test` **578/578** gồm các ca sanitizer XSS (escape `"`/`'`, CSS token, SVG payload); `npm run office:server:test` **20/20, 0 skip** trên PostgreSQL 16 + MinIO thật — `OfficeDocumentValidationTest` xác nhận allowlist MIME/magic bytes, `OfficeDocumentResourceGatewayTest` xác nhận create `.docx` với `mime_type=text/html` được chuẩn hóa và download trả `Content-Disposition: attachment` + `X-Content-Type-Options: nosniff`. Ký tại [TR-S12-005](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md).
