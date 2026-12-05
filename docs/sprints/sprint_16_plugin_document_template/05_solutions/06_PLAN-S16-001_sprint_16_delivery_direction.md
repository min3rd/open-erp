# [PLAN-S16-001] Hướng Triển Khai Sprint 16 (`plugins/document-template`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | PLAN-S16-001 / Kế hoạch triển khai kỹ thuật / Sprint 16 |
| Trạng thái / phiên bản / cập nhật | Design Ready — Pending Owner Approval (Self-reviewed; `DR-S16-01/06` đã đóng ở mức tài liệu, chờ review độc lập) / 0.3 / 2026-12-05 |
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
| **`M0`** | **Nền tảng Plugin, Enums, Core Public Routes & Slot Migration** | Khung `plugins/document-template/` (`pom.xml` với `POI 5.5.1`, `PDFBox`, `ZXing`; `plugin.json` v2.0 với 13 quyền gồm `doctpl:sod:configure`), Shared Java/TS Enums, `ResponseKey`, `ErrorCode`; Core `PublicDocumentVerifyResource`, `PublicDocumentMailWebhookResource`, migration Core `V9.1.0__document_template_slot.sql` (`core.document.print-actions`). *(Không thêm Gotenberg vào `docker-compose.yml`)*. | Thiết kế Bước 06 được duyệt | `mvn compile` sạch trên `plugins/document-template` & `src/backend`; migration Core chạy sạch; validate `plugin.json` thành công. |
| **`M1`** | **Schema Migration (16 bảng), 2 System Seed Templates, Blob Store & 3-Tier Registry** | `V1.0.0__document_template_schema.sql` (**16 bảng** gồm `plg_doctpl_tenant_policies` + RLS + Trigger append-only + DDL data sources/provenance/dedup), `V1.0.1__system_seeded_templates.sql` (**2 mẫu chuẩn** `HR_LABOR_CONTRACT`, `FORM_DYNAMIC_REQUEST` — `Q-S16-25`), `DocTplBlobStore` (MinIO SigV4 + local fallback + HMAC passthrough Signed URL), CRUD Kho mẫu & 3-Tier Resolver (`Redis` cache). | `M0` | Theo runbook `DES-DB-S16-001` §5.1: schema `tenant_<id8>_document_template` do Core tạo, migration idempotent, đủ 16 bảng/trigger/policy, 2 seed, 16 entity registry; backup/restore thử trên PostgreSQL thật; CRUD + 3-Tier Resolve pass; chặn sửa/xóa bản `SYSTEM`. |
| **`M2`** | **Unified Merge Context đa nguồn (`gRPC pageThrough`), Source Compiler & Tag Validator** | `GrpcPageThroughHelper`, nạp `org-structure`, `catalog`, `employee`, `form` (theo `form_version`, 32 loại trường), `workflow`, `Entity Registry`; `MergeDataSourceRegistry`, `DataSourceExecutionPlanCompiler` (6 pha), `MergeFieldRegistry`, `TemplateTagValidator`. | `M1` | Nạp đủ `> 250` dòng qua nhiều trang gRPC; 2 nguồn `ONE` + 1 `MANY` + join + alias; diagnostics `UNKNOWN_FIELD`/`ALIAS_CONFLICT`/`ROW_LIMIT_EXCEEDED`; `plan_hash` ổn định; giải mã đúng `form_version` cũ (`EC-01`). |
| **`M3.0` (Spike)** | **Cổng Spike Kiểm Chứng In-House Layout Engine (3–5 ngày, `Q-S16-22`)** | Prototype `InHousePdfLayoutEngine` (`DocLayoutAst` + TTF font metrics + `PDFBox` writer) trên `FIX-S16-M30-01..03`; report `spike-report-s16-m30.md` + checksum + decision record. | `M2` | Theo `ADR-S16-001` §4.1: `GO` khi đạt dung sai; `GO_WITH_LIMITS` phải ghi danh sách giới hạn; `NO_GO` giữ `M3`/`AC-06` chưa khóa, không mở code đại trà, Chủ dự án quyết định hướng tiếp. |
| **`M3`** | **Hoàn thiện In-House Render Engine & Formatters** | `DocxRunCoalescer` (`EC-02`), `XlsxRowShifter` + `FormulaExpander` (`EC-09`), `DocxLayoutMapper`, `XlsxLayoutMapper`, `VisualDslLayoutMapper`, `InHousePdfLayoutEngine` (lặp `thead`, `keep-together` khối chữ ký, `Trang X/Y`, Watermark), `num2words_vi/en`, `VietQR`, ZXing `Barcode/QR`, `ImageResizer` (`EC-06`), `MissingFieldPolicy`. | `M3.0` Pass | Render `PDF` Unicode tiếng Việt chuẩn xác trên mọi khổ `A4/A5/K80/Tem mm` và bộ fixture; xuất `DOCX` & `XLSX` giữ công thức `=SUM(...)`. |
| **`M4`** | **Paper Security, Tenant `SoD`, 4-Layer Audit, Mail Webhook & Hybrid Batch** | Atomic `PrintCounter` (`print_count`, `action_mode = PRINT`), `Original Reprint Override`, Tenant `SoD` toggle (`plg_doctpl_tenant_policies` + `< 2` approvers guard), `QR Verify` HMAC 40B+16B, 4 tầng Audit trigger, Mail-Merge Outbox + **Provider Webhook per provider (verify/dedup/rotation/mapping)**, Batch `PDFBox` Duplex Padding & ZIP (`Kafka` + DB `FOR UPDATE SKIP LOCKED` fallback + `in-app-notification`). | `M3` | JUnit 5 + RestAssured trên **PostgreSQL, Redis, MinIO, Mailpit** thật đều Pass (`403`/`409` `SoD`, `COPY #1`, `QR STALE_MODIFIED`, webhook replay trả `duplicates=1` không đổi trạng thái, `Batch 21+`). |
| **`M5`** | **Frontend Web (`@shared/*`, Studio, Data Source Designer, S12 Adapter, Sticky Tables, Slot Drawer) & Mobile Ionic** | `<op-document-template-app>` + `<op-doctpl-output-drawer>` (`core.document.print-actions`): 4 Sticky Tables + Context Menu + URL Sync; Dual-Mode Studio + **Data Source Designer 3 vùng/5 bước** (thêm/sửa nguồn, alias/join/limit, diagnostics, publish gate); `office-session` qua Core Proxy + copy/paste tag + Sync Draft + fallback `DIRECT_UPLOAD_ONLY`; Visual/Label Studio; Live PDF Preview; Settings (Mail Provider Webhook & Tenant `SoD`); Audit 4-Layer Drawer; Mobile Ionic (`390x844`: Quick PDF, Email, QR Scanner, Approve). | `M1`–`M4` (shell song song từ `M2`) | Angular Web & Mobile build PASS; **0 file `.spec.ts`**; **0 emoji Unicode**; **100% `vi.json`/`en.json`**; 100% URL sync; 6 kịch bản `UI-DS-01..06` PASS. |
| **`M6`** | **Kiểm Thử Thực Dụng, Dual-Mode QA, Guides & PM DoD Gate** | Backend Integration Tests (PG/Redis/MinIO/Mailpit); Dual-Mode Browser QA (`>= 1280px` & `390x844`, `overflow = 0`, `touch >= 40px`, `0 console.error` + ảnh nghiệm thu); kiểm chứng `AC-13` trên registry + `<op-doctpl-output-drawer>` + 2 mẫu `employee`/`form` *(tích hợp S13–S15 kiểm chứng ở Sprint 13–15)*; hoàn thiện 3 bộ tài liệu User/Deployment/Developer Guides. | `M4`, `M5` | Toàn bộ `AC-01`–`AC-22` có bằng chứng Pass theo phạm vi chốt; 0 bug Critical/High; đủ bộ 3 tài liệu. |

---

## 3. Ràng buộc & Rủi ro cần theo dõi khi lập `07_items/`

1. **Sprint 12 (`office-webapp`) đạt PM DoD PASS (SẴN SÀNG ĐÓNG)**: `REV-S12-001` ngày 2026-12-04, 0 bug `Critical/High/Medium` mở; API lưu trữ `1.0.0` (`/api/v1/office/documents`) là baseline. Sprint 16 vẫn giữ **Upload/Download trực tiếp** làm đường độc lập và chỉ dùng S12 qua **Core Internal Proxy**; rủi ro còn lại là proxy/S12 downtime trong lúc sửa online — đã có fallback `DIRECT_UPLOAD_ONLY` và mã lỗi `DOCTPL_OFFICE_DELEGATION_UNAVAILABLE`, không chặn nghiệp vụ chính.
2. **Đóng gói tách biệt `PdfLayoutEngine`**: Developer phải đặt `InHousePdfLayoutEngine` sau interface để có thể tối ưu hoặc thay thế từng phần mà không phá vỡ API/DB.
3. **Kiểm chứng thực dụng (`AC-20`)**: Không dùng H2/mock repository; CI/QA bật đủ `storage` (MinIO) và `mail` (Mailpit) cùng PostgreSQL + Redis thật.
4. **Migration an toàn**: Mọi thay đổi schema chạy theo runbook `DES-DB-S16-001` §5.1–5.2; bắt buộc backup `pg_dump` theo tenant trước nâng version và diễn tập restore trước Gate Design Ready.
5. **Spike `M3.0` là cổng chặn**: Không mở task layout đại trà khi chưa có decision `GO`/`GO_WITH_LIMITS`; `NO_GO` giữ `AC-06` ở `Not Run` và chuyển Chủ dự án quyết định hướng, không tự đổi scope.

---

## 4. Lịch sử phiên bản

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-11-27 | Lập lộ trình triển khai 7 mốc `M0`–`M6` cho Sprint 16 | Solution Architect |
| 0.2 | 2026-11-27 | Cập nhật theo `OPENQ-S16-001` 1.0: bỏ Gotenberg, thêm Core slot migration, rút còn 2 seed & 16 bảng, thêm Spike `M3.0`, thêm Mail Webhook + Tenant `SoD`, đổi S12 sang ủy thác lưu trữ | Solution Architect |
| 0.3 | 2026-12-05 | Đóng `DR-S16-01/06`: runbook migration/backup/restore, fixture/report/decision `M3.0`; thêm Source Compiler `M2`, Data Source Designer `M5`; cập nhật S12 đạt PM DoD PASS (SẴN SÀNG ĐÓNG) và fallback proxy | Solution Architect |
