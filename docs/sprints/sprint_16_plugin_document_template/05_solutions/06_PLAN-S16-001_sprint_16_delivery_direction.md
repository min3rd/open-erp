# [PLAN-S16-001] Hướng Triển Khai Sprint 16 (`plugins/document-template`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | PLAN-S16-001 / Kế hoạch triển khai kỹ thuật / Sprint 16 |
| Trạng thái / phiên bản / cập nhật | In Review (Self-reviewed — chờ Chủ dự án duyệt Design Ready) / 0.1 / 2026-11-27 |
| Owner / reviewer | Solution Architect / Self-reviewed (chờ Chủ dự án duyệt) |
| Đầu vào | [SOL-S16-001](./01_SOL-S16-001_document_template_architecture.md) 0.1, [ADR-S16-001](./02_ADR-S16-001_dual_render_engine_and_vietnamese_pdf.md)–[ADR-S16-004](./05_ADR-S16-004_async_batch_kafka_and_mail_merge_outbox.md) |
| Đọc trước / đọc tiếp | [DES-ARCH-S16-001](../06_designs/arch/01_DES-ARCH-S16-001_components_and_flows.md) / [HANDOFF-S16-001](../06_designs/02_HANDOFF-S16-001_design_to_dev_handoff.md) |

---

## 1. Mục đích và nguyên tắc điều phối

Tài liệu này đề xuất thứ tự triển khai kỹ thuật theo **7 mốc (`M0`–`M6`)** để làm cơ sở phân rã thành các file `FEAT-*` và `TASK-*` trong `07_items/` **chỉ sau khi Chủ dự án duyệt Gate Design Ready (`SOL` + `DES`)**.

> [!IMPORTANT]
> Sprint 16 được ưu tiên hoàn thành trước Sprint 13 (`inventory`), Sprint 14 (`crm`) và Sprint 15 (`purchasing`). Toàn bộ hợp đồng tích hợp Backend (`MergeDataSourceDescriptor`) và Frontend (`<op-doctpl-output-drawer>` slot `core.document.print-actions`) phải ổn định tại mốc `M2`–`M5` để 3 phân hệ kia cắm thẳng vào sử dụng.

---

## 2. Lộ trình 7 mốc triển khai (`M0`–`M6`)

| Mốc | Gói công việc chính | Thành phần đầu ra chính | Phụ thuộc | Tiêu chí xong mốc |
| :--- | :--- | :--- | :--- | :--- |
| **`M0`** | **Nền tảng Plugin, Enums, Core Public Route & Infra Profile** | Khung `plugins/document-template/` (`pom.xml`, `plugin.json` v2.0), Shared Java/TS Enums, `ResponseKey`, `ErrorCode`; Core `PublicDocumentVerifyResource` + `PluginPublicRateLimiter`; profile `doc-render` (Gotenberg `512M`) trong `docker-compose.yml`. | Thiết kế Bước 06 được duyệt | `mvn compile` sạch trên `plugins/document-template` & `src/backend`; validate `plugin.json` thành công. |
| **`M1`** | **Schema Migration, System Seed Templates, MinIO Store & 3-Tier Registry** | `V1.0.0__document_template_schema.sql` (13 bảng + RLS + Trigger append-only), `V1.0.1__system_seeded_templates.sql` (14 mẫu chuẩn S13/14/15/HR), `DocTplBlobStore` (MinIO SigV4 + local fallback + HMAC Signed URL), CRUD Kho mẫu & 3-Tier Resolver (`Redis` cache). | `M0` | Migration chạy sạch trên PostgreSQL thật; CRUD + 3-Tier Resolve pass RestAssured tests; không đụng sửa được mẫu `SYSTEM`. |
| **`M2`** | **Unified Merge Context (`gRPC pageThrough`) & Tag Validator** | `GrpcPageThroughHelper`, nạp `org-structure`, `catalog`, `employee`, `form` (theo `form_version`, 32 loại trường), `workflow`, `Entity Registry`, `MergeDataSourceDescriptor` & `TemplateTagValidator`. | `M1` | Nạp đủ `> 250` dòng qua nhiều trang gRPC; giải mã đúng `form_version` cũ (`EC-01`); Validator bắt đúng lỗi thẻ `{{...}}`. |
| **`M3`** | **Dual Render Engine & Vietnamese Formatters** | `DocxRunCoalescer` (`EC-02`), `XlsxRowShifter` + `FormulaExpander` (`EC-09`), HTML/CSS Paged Media compiler (lặp `thead`, `break-inside: avoid`), Gotenberg client + OpenHTMLToPDF fallback (font VN), `num2words_vi/en`, `VietQR`, ZXing `Barcode/QR`, `ImageResizer` (`EC-06`), `MissingFieldPolicy`. | `M2` | Render `PDF` Unicode tiếng Việt chuẩn xác trên mọi khổ `A4/A5/K80/Tem mm`; xuất `DOCX` & `XLSX` giữ công thức `=SUM(...)`. |
| **`M4`** | **Paper Security, SoD Approvals, 4-Layer Audit, Mail-Merge & Batch Worker** | Watermark Engine (`EC-04`), Atomic `PrintCounter`, `Original Reprint Override` (`SoD`), `QR Verify` HMAC, 4 tầng Audit trigger, Mail-Merge Outbox (SMTP encrypted + Workflow Auto-Send + `Resend`), Batch Merged PDF (PDFBox + Duplex Padding `EC-05`) & Bulk ZIP (`Kafka` + DB fallback + `in-app-notification`). | `M3` | Toàn bộ JUnit 5 + RestAssured tests trên **PostgreSQL, Redis, MinIO, Mailpit** thật đều Pass (`403 SOD_VIOLATION`, `COPY #N`, `QR STALE_MODIFIED`, `Batch 21+`). |
| **`M5`** | **Frontend Web (`@shared/*`, Dual-Mode Studio, Sticky Tables, S13–15 Drawer) & Mobile Ionic** | Web Component `<op-document-template-app>` + `<op-doctpl-output-drawer>`: 4 Sticky Scroll Tables + Context Menu chuột phải + URL Sync; Split-View Studio (`office-webapp` bridge + Visual/Label Studio + Live PDF Preview); Audit 4-Layer Drawer; Mobile Ionic (`390x844`: Quick PDF, Email, QR Camera/Manual Scanner, Workflow Approve). | `M1`–`M4` (UI song song phần shell từ `M2`) | Angular Web & Mobile build PASS; **0 file `.spec.ts`**; **0 emoji Unicode**; **100% `vi.json`/`en.json`**; 100% URL sync. |
| **`M6`** | **Kiểm Thử Dual-Mode QA, Tài Liệu Vận Hành & PM DoD Gate** | Chạy Dual-Mode Browser Testing (`>= 1280px` & Ionic `390x844`, `overflow = 0`, `touch >= 40px`, `0 console.error`) + ảnh nghiệm thu; hoàn thiện User Guide (kèm screenshots), Deployment Guide (profile `doc-render`, MinIO, Kafka, SMTP master key) & Developer Guide (`S13–S15` Consumer Guide). | `M4`, `M5` | Toàn bộ `AC-01`–`AC-22` có bằng chứng Pass; 0 bug Critical/High; đủ bộ 3 tài liệu. |

---

## 3. Ràng buộc & Điểm cần lưu ý trước khi Developer nhận việc (Bước 07)

1. **Không chia worktree chạm cùng shared contract**: Core `PublicDocumentVerifyResource`, `docker-compose.yml` và `src/frontend/shared/` phải có owner rõ ràng tại `M0` trước khi chia song song Backend Engine (`M2`–`M4`) và Frontend Studio (`M5`).
2. **Tích hợp `plugins/office-webapp` (`M5`)**: Hiện Sprint 12 đang có một số ticket hoàn thiện/sửa lỗi mở trong `sprint_12_office_webapp`. Khi triển khai `M5`, Developer tích hợp qua hợp đồng Web Component công khai (`<op-office-webapp-app>` + custom events `doctpl:insert-tag` / `doctpl:request-export`), không sửa chéo vào internal engine của `office-webapp` nếu không qua điều phối.
3. **Kiểm chứng thực dụng (`AC-20`)**: Tuyệt đối không dùng H2/mock repository; phải có fixture seed thật trên PostgreSQL/Redis/MinIO và Mailpit để kiểm tra cả file `.docx`, `.xlsx`, `.pdf` đầu ra bằng trình đọc thật (POI / PDFBox).

---

## 4. Lịch sử phiên bản

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-11-27 | Lập lộ trình triển khai 7 mốc `M0`–`M6` cho Sprint 16 | Solution Architect |
