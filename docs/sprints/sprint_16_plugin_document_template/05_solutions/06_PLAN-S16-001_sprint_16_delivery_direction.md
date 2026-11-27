# [PLAN-S16-001] Hướng Triển Khai Sprint 16 (`plugins/document-template`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | PLAN-S16-001 / Kế hoạch triển khai kỹ thuật / Sprint 16 |
| Trạng thái / phiên bản / cập nhật | In Review (Self-reviewed — đã cập nhật theo OPENQ-S16-001 1.0, chờ Chủ dự án duyệt Design Ready) / 0.2 / 2026-11-27 |
| Owner / reviewer | Solution Architect / Self-reviewed (chờ Chủ dự án duyệt) |
| Đầu vào | [SOL-S16-001](./01_SOL-S16-001_document_template_architecture.md) 0.2, [ADR-S16-001](./02_ADR-S16-001_dual_render_engine_and_vietnamese_pdf.md)–[ADR-S16-004](./05_ADR-S16-004_async_batch_kafka_and_mail_merge_outbox.md) 0.2, [OPENQ-S16-001](../04_confirmation/02_OPENQ-S16-001_pre_solution_gap_analysis.md) 1.0 |
| Đọc trước / đọc tiếp | [DES-ARCH-S16-001](../06_designs/arch/01_DES-ARCH-S16-001_components_and_flows.md) / [HANDOFF-S16-001](../06_designs/02_HANDOFF-S16-001_design_to_dev_handoff.md) |

---

## 1. Mục đích và nguyên tắc điều phối

Tài liệu này đề xuất thứ tự triển khai kỹ thuật trọn một lượt theo **7 mốc (`M0`–`M6`)** (`Q-S16-13`) để làm cơ sở phân rã thành các file `FEAT-*` và `TASK-*` trong `07_items/` **sau khi Chủ dự án duyệt Gate Design Ready (`SOL` + `DES`)**.

> [!IMPORTANT]
> Sprint 16 được ưu tiên hoàn thành trước Sprint 13 (`inventory`), Sprint 14 (`crm`) và Sprint 15 (`purchasing`). Toàn bộ hợp đồng tích hợp Backend (`MergeDataSourceDescriptor`) và Frontend (`core.document.print-actions` + `<op-doctpl-output-drawer>`) phải ổn định tại `M2`–`M5` để 3 phân hệ kia cắm thẳng vào sử dụng khi triển khai.

---

## 2. Lộ trình 7 mốc triển khai (`M0`–`M6`)

| Mốc | Gói công việc chính | Thành phần đầu ra chính | Phụ thuộc | Tiêu chí xong mốc |
| :--- | :--- | :--- | :--- | :--- |
| **`M0`** | **Nền tảng Plugin, Enums, Core Public Routes & Slot Migration** | Khung `plugins/document-template/` (`pom.xml` với `POI 5.5.1`, `PDFBox`, `ZXing`; `plugin.json` v2.0 với 13 quyền gồm `doctpl:sod:configure`), Shared Java/TS Enums, `ResponseKey`, `ErrorCode`; Core `PublicDocumentVerifyResource`, `PublicDocumentMailWebhookResource`, migration Core `V6.x__document_template_slot.sql` (`core.document.print-actions`). *(Không thêm Gotenberg vào `docker-compose.yml`)*. | Thiết kế Bước 06 được duyệt | `mvn compile` sạch trên `plugins/document-template` & `src/backend`; migration Core chạy sạch; validate `plugin.json` thành công. |
| **`M1`** | **Schema Migration (16 bảng), 2 System Seed Templates, Blob Store & 3-Tier Registry** | `V1.0.0__document_template_schema.sql` (**16 bảng** gồm `plg_doctpl_tenant_policies` + RLS + Trigger append-only), `V1.0.1__system_seeded_templates.sql` (**2 mẫu chuẩn** `HR_LABOR_CONTRACT`, `FORM_DYNAMIC_REQUEST` — `Q-S16-25`), `DocTplBlobStore` (MinIO SigV4 + local fallback + HMAC passthrough Signed URL), CRUD Kho mẫu & 3-Tier Resolver (`Redis` cache). | `M0` | Migration chạy sạch trên PostgreSQL thật; CRUD + 3-Tier Resolve pass RestAssured tests; chặn sửa/xóa bản `SYSTEM`. |
| **`M2`** | **Unified Merge Context (`gRPC pageThrough`) & Tag Validator** | `GrpcPageThroughHelper`, nạp `org-structure`, `catalog`, `employee`, `form` (theo `form_version`, 32 loại trường), `workflow`, `Entity Registry`, `MergeDataSourceDescriptor` & `TemplateTagValidator`. | `M1` | Nạp đủ `> 250` dòng qua nhiều trang gRPC; giải mã đúng `form_version` cũ (`EC-01`); Validator bắt đúng lỗi thẻ `{{...}}`. |
| **`M3.0` (Spike)** | **Cổng Spike Kiểm Chứng In-House Layout Engine (3–5 ngày, `Q-S16-22`)** | Dựng prototype `InHousePdfLayoutEngine` (`DocLayoutAst` + TTF font metrics + `PDFBox` writer) và chạy thử trên **3 fixture thật** (`.docx` 10–15 trang, `.xlsx` 120 dòng, Visual `A4` + Tem `50x30 mm`). | `M2` | Đạt tiêu chí dung sai tại `ADR-S16-001` §4; nếu phát hiện sai lệch bố cục nghiêm trọng phải báo Chủ dự án trước khi khóa `M3`. |
| **`M3`** | **Hoàn thiện In-House Render Engine & Formatters** | `DocxRunCoalescer` (`EC-02`), `XlsxRowShifter` + `FormulaExpander` (`EC-09`), `DocxLayoutMapper`, `XlsxLayoutMapper`, `VisualDslLayoutMapper`, `InHousePdfLayoutEngine` (lặp `thead`, `keep-together` khối chữ ký, `Trang X/Y`, Watermark), `num2words_vi/en`, `VietQR`, ZXing `Barcode/QR`, `ImageResizer` (`EC-06`), `MissingFieldPolicy`. | `M3.0` Pass | Render `PDF` Unicode tiếng Việt chuẩn xác trên mọi khổ `A4/A5/K80/Tem mm` và bộ fixture; xuất `DOCX` & `XLSX` giữ công thức `=SUM(...)`. |
| **`M4`** | **Paper Security, Tenant `SoD`, 4-Layer Audit, Mail Webhook & Hybrid Batch** | Atomic `PrintCounter` (`print_count`, `action_mode = PRINT`), `Original Reprint Override`, Tenant `SoD` toggle (`plg_doctpl_tenant_policies` + `< 2` approvers guard), `QR Verify` HMAC 40B+16B, 4 tầng Audit trigger, Mail-Merge Outbox + **Provider Webhook (`DELIVERED/BOUNCED/COMPLAINT`)**, Batch `PDFBox` Duplex Padding & ZIP (`Kafka` + DB `FOR UPDATE SKIP LOCKED` fallback + `in-app-notification`). | `M3` | JUnit 5 + RestAssured trên **PostgreSQL, Redis, MinIO, Mailpit** thật đều Pass (`403`/`409` `SoD`, `COPY #1`, `QR STALE_MODIFIED`, Webhook signature `BOUNCED`, `Batch 21+`). |
| **`M5`** | **Frontend Web (`@shared/*`, Studio, S12 Storage Bridge, Sticky Tables, Slot Drawer) & Mobile Ionic** | `<op-document-template-app>` + `<op-doctpl-output-drawer>` (`core.document.print-actions`): 4 Sticky Tables + Context Menu + URL Sync; Dual-Mode Studio (`office-webapp` ủy thác lưu trữ `?docId=` + copy/paste tag + Sync Draft, Visual/Label Studio, Live PDF Preview); Settings (Mail Provider Webhook & Tenant `SoD` toggle); Audit 4-Layer Drawer; Mobile Ionic (`390x844`: Quick PDF, Email, QR Scanner, Approve). | `M1`–`M4` (shell song song từ `M2`) | Angular Web & Mobile build PASS; **0 file `.spec.ts`**; **0 emoji Unicode**; **100% `vi.json`/`en.json`**; 100% URL sync. |
| **`M6`** | **Kiểm Thử Thực Dụng, Dual-Mode QA, Guides & PM DoD Gate** | Backend Integration Tests (PG/Redis/MinIO/Mailpit); Dual-Mode Browser QA (`>= 1280px` & `390x844`, `overflow = 0`, `touch >= 40px`, `0 console.error` + ảnh nghiệm thu); kiểm chứng `AC-13` trên registry + `<op-doctpl-output-drawer>` + 2 mẫu `employee`/`form` *(tích hợp S13–S15 kiểm chứng ở Sprint 13–15)*; hoàn thiện 3 bộ tài liệu User/Deployment/Developer Guides. | `M4`, `M5` | Toàn bộ `AC-01`–`AC-22` có bằng chứng Pass theo phạm vi chốt; 0 bug Critical/High; đủ bộ 3 tài liệu. |

---

## 3. Ràng buộc & Rủi ro cần theo dõi khi lập `07_items/`

1. **Rủi ro từ Sprint 12 (`office-webapp`, `OPENQ-S16-001` §2 & `F-01`)**: Sprint 12 hiện còn 10 bug `Critical` Open và `TASK-514` (bố cục từng trang). Vì Sprint 16 tích hợp qua **ủy thác lưu trữ (`OfficeDocument` + `?docId=` + API S12)**, mọi tính năng Upload/Download/Visual Studio của Sprint 16 **không bị chặn** nếu người dùng chọn thao tác trực tiếp bằng `.docx/.xlsx` offline; đồng thời ghi nhận rõ rủi ro phụ thuộc khi người dùng bấm sửa trực tuyến trên S12.
2. **Đóng gói tách biệt `PdfLayoutEngine`**: Developer phải đặt `InHousePdfLayoutEngine` sau interface để có thể tối ưu hoặc thay thế từng phần mà không phá vỡ API/DB.
3. **Kiểm chứng thực dụng (`AC-20`)**: Không dùng H2/mock repository; CI/QA bật đủ `storage` (MinIO) và `mail` (Mailpit) cùng PostgreSQL + Redis thật.

---

## 4. Lịch sử phiên bản

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-11-27 | Lập lộ trình triển khai 7 mốc `M0`–`M6` cho Sprint 16 | Solution Architect |
| 0.2 | 2026-11-27 | Cập nhật theo `OPENQ-S16-001` 1.0: bỏ Gotenberg, thêm Core slot migration, rút còn 2 seed & 16 bảng, thêm Spike `M3.0`, thêm Mail Webhook + Tenant `SoD`, đổi S12 sang ủy thác lưu trữ | Solution Architect |
