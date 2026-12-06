# [TASK-S16-005] Live Preview và Render PDF/DOCX/XLSX/HTML

| Thuộc tính | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-S16-005 / Task / Sprint 16 |
| Trạng thái | **Done — PASS LIVE (2026-12-06)** — render PDF/DOCX/XLSX/HTML qua plugin thật; PDF 23–24 KB, signed URL 24.576 bytes |
| Thuộc | FEAT-S16-002 |
| Output | `PdfLayoutEngine`, `DocumentRenderService`, `OutputService`, `TemplateExpressions`, `FormatterService` |

## Kiểm chứng
- 8 unit test PASS: number-to-words VI/EN, currency/date/bytes, VietQR, loop/sum/formatter, tag collection, missing path.
- Preview client-side cùng layout; nút PDF lấy binary từ backend; watermark + QR; provenance/plan hash lưu snapshot.
- Live: `POST /versions/{id}/preview` PDF 23–24 KB, HTML 4.7 KB; render PRINT/EXPORT/BATCH/EMAIL_ATTACHMENT; ảnh tại [TR-S16-001](../08_testing/01_TR-S16-001_sprint_16_qa.md).
