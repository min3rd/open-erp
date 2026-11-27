# [SOL-S16-001] Giải pháp tổng thể: Plugin Thiết Kế & Kết Xuất Tài Liệu (`plugins/document-template`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | SOL-S16-001 / Giải pháp tổng thể / Sprint 16 |
| Trạng thái / phiên bản / cập nhật | In Review (Self-reviewed — đã cập nhật theo OPENQ-S16-001 1.0, chờ Chủ dự án duyệt Design Ready) / 0.2 / 2026-11-27 |
| Owner / reviewer | Solution Architect / Self-reviewed (chờ Chủ dự án duyệt) |
| Đầu vào | [CONF-S16-001](../04_confirmation/01_CONF-S16-001_sprint_16_scope_and_ac.md) 1.1 (APPROVED), [OPENQ-S16-001](../04_confirmation/02_OPENQ-S16-001_pre_solution_gap_analysis.md) 1.0 (APPROVED), [ANL-S16-001](../02_analysis/01_ANL-S16-001_document_template_workflows.md) 0.1, [BENCH-S16-001](../03_benchmarks/01_BENCH-S16-001_document_template_benchmarks.md) 0.1 |
| Đọc trước / đọc tiếp | [OPENQ-S16-001](../04_confirmation/02_OPENQ-S16-001_pre_solution_gap_analysis.md) / [ADR-S16-001](02_ADR-S16-001_dual_render_engine_and_vietnamese_pdf.md), [DES-ARCH-S16-001](../06_designs/arch/01_DES-ARCH-S16-001_components_and_flows.md) |

---

## 1. Mục đích, phạm vi và bối cảnh nền tảng

Tài liệu này xác lập kiến trúc giải pháp tổng thể cho plugin **`document-template`** (`plugins/document-template/`), đóng vai trò **hạ tầng nền tảng ngang (Horizontal Document Generation, Paper Security & Distribution Engine)** phục vụ toàn bộ hệ sinh thái Open-ERP và được **ưu tiên triển khai trước Sprint 13 (`inventory`), Sprint 14 (`crm`) và Sprint 15 (`purchasing`)** theo quyết định `Q1` tại [CONF-S16-001](../04_confirmation/01_CONF-S16-001_sprint_16_scope_and_ac.md) và 14 quyết định chốt mới tại [OPENQ-S16-001](../04_confirmation/02_OPENQ-S16-001_pre_solution_gap_analysis.md).

Sau khi đọc tài liệu này, Architect và Developer nắm được:
- Ranh giới giữa **Core Platform**, **`plugins/document-template`**, các plugin nền tảng (`org-structure`, `catalog`, `employee`, `form`, `workflow`, `office-webapp`, `in-app-notification`) và các consumer nghiệp vụ (`inventory`, `crm`, `purchasing`).
- Kiến trúc 7 phân hệ kỹ thuật đáp ứng trọn vẹn `22 AC` (`AC-01`–`AC-22`), `18 BR` (`BR-D01`–`BR-D18`), `10 Edge Cases` (`EC-01`–`EC-10`) và `Q-S16-13`–`Q-S16-26`.

### 1.1. Phân tách hiện trạng đã kiểm chứng trong repo vs Đề xuất Sprint 16

| Thành phần | Trạng thái | Chi tiết đã kiểm chứng trong repo / Đề xuất cho Sprint 16 |
| :--- | :--- | :--- |
| **Plugin Runtime & Parent POM** | Đã kiểm chứng | `plugins/pom.xml` dùng Java 21, Quarkus `3.15.1`, Apache POI `5.5.1`; mỗi plugin có `plugin.json` (`schema_version: "2.0"`), thư mục `migrations/`, backend Quarkus, frontend Web Component (`entry: "/plugins-runtime/<id>/main.js"`). |
| **Core Gateway & Signed Passthrough** | Đã kiểm chứng | `PluginRuntimeGatewayResource` (`/api/v1/plugins/runtime/{pluginKey}/**`) xác thực JWT, ép `X-Tenant-Id`, `X-User-Id`, permissions, roles, `effectiveBranchIds`; **đã có sẵn** passthrough HMAC TTL cho đường dẫn chứa `/signed-documents/` (`Q-S16-23`). |
| **Cross-Plugin Data (`PluginDataServiceGrpc`)** | Đã kiểm chứng | `PluginDataClient` (`plugins/sdk`) gọi `PluginDataServiceGrpc` (mTLS + service token). `PluginDataExecutor.resolve()` phân giải query theo tiền tố `<pluginKey>.<queryId>`, **chỉ cho phép `mode: READ` cross-plugin** và chặn `WRITE` chéo. |
| **Event Hub & Workflow Proxy** | Đã kiểm chứng | `PluginEventPublisher` gửi `POST /api/v1/internal/plugin-events`; Core relay tới subscriber `POST /api/v1/internal/events`. `InternalWorkflowProxyResource` cung cấp `/api/v1/internal/workflow/instances` & `/tasks/{id}/actions`. |
| **Plugin IDs & Core Slots thực tế** | Đã kiểm chứng | `org-structure`, `catalog`, `employee`, `form` (có `form.version.list`), `workflow` (có `workflow.instance.list`, `workflow.event.list_by_instance`), `in-app-notification`, `office-webapp` (`<op-office-webapp-app>` mở file local hoặc qua `?docId=`, **không có `@Input`/`@Output` hay API chèn tag tại con trỏ**; còn 10 bug `Critical` open). Core hiện có `core.layout.header.actions`, `core.settings.system.tabs` (`V6.0.0__plugin_ui_slots_v1.sql`), **chưa có** `core.document.print-actions`. |
| **Public Access & Rate Limiter** | Đã kiểm chứng | Core đã có mẫu `PublicFormPageResource` + `PluginPublicRateLimiter` cho truy cập công khai có giới hạn tần suất. |
| **Shared UI (`@shared/*`)** | Đã kiểm chứng | Đã có `app-table`, `app-table-columns`, `app-table-sort`, `app-pagination`, `app-filter-strip`, `app-drawer`, `ContextMenuService`, `app-version-timeline`, `app-request-timeline`, `app-sharp-*`, `PluginSlot` / `ContributionOutlet`, `ColorVariant`, `SizeVariant`, `ShapeVariant`. |
| **Đề xuất mới cho Sprint 16** | Đề xuất | (1) Thêm module `plugins/document-template/` + schema `tenant_<id8>_document_template` (**16 bảng**); (2) Không dùng container render ngoài (Gotenberg) — tự xây **`InHousePdfLayoutEngine`** trong JVM trên nền `Apache POI 5.5.1` + `Apache PDFBox` + `ZXing` (`Q-S16-15`, `Q-S16-22`); (3) Core thêm migration `V6.x__document_template_slot.sql` (seed slot `core.document.print-actions`), `PublicDocumentVerifyResource` (`/api/v1/public/document-verify/{token}`) và `PublicDocumentMailWebhookResource` (`/api/v1/public/document-mail-webhooks/{channelToken}`); (4) Tích hợp `office-webapp` bằng **ủy thác lưu trữ (`OfficeDocument` + `?docId=` + API S12)** (`Q-S16-24`); (5) Sprint 16 chỉ seed **2 mẫu chuẩn** (`HR_LABOR_CONTRACT`, `FORM_DYNAMIC_REQUEST`), S13–S15 tự đóng góp seed sau (`Q-S16-25`). |

---

## 2. Kiến trúc tổng thể 7 phân hệ

```
┌─────────────────────────────────────────────────────────────────────────────────────┐
│                      TRÌNH DUYỆT (Angular >= 22 Web & Ionic 8 Mobile)               │
│                                                                                     │
│  ┌──────────────────────────────┐  ┌──────────────────────────────────────────────┐ │
│  │ Trang Quản trị Document Tpl  │  │ Cross-Plugin Slot: core.document.print-actions│ │
│  │ - Templates Registry (Sticky)│  │ - <op-doctpl-output-drawer> (S13/S14/S15/HR) │ │
│  │ - Dual-Mode Studio Split-View│  │ - Form Tham số động (plugins/form + @shared) │ │
│  │   * Visual Print/Label Studio│  │ - Live PDF Preview / Print / Export / Email  │ │
│  │   * S12 Storage Bridge       │  │ - Stacked Drawer: Audit & Lineage 4 tầng     │ │
│  │     (OfficeDocument ?docId=) │  │ - Mobile Ionic: Quick PDF, Email, QR Scanner │ │
│  └──────────────┬───────────────┘  └──────────────────────┬───────────────────────┘ │
└─────────────────┼─────────────────────────────────────────┼─────────────────────────┘
                  │ HTTPS + Bearer JWT                      │ Public QR Verify / Mail Webhook
                  ▼                                         ▼
┌─────────────────────────────────────────┐   ┌───────────────────────────────────────┐
│ Core PluginRuntimeGateway               │   │ Core Public Resources (Rate-limited)  │
│ /api/v1/plugins/runtime/document-template│  │ - /api/v1/public/document-verify/{t}  │
│ (bao gom /signed-documents HMAC + TTL)  │   │ - /api/v1/public/document-mail-webhooks│
└─────────────────┬───────────────────────┘   └───────────────────┬───────────────────┘
                  │ X-Tenant-Id, X-User-Id, Branch/Permissions    │ Service Token / Proxy
                  ▼                                               ▼
┌─────────────────────────────────────────────────────────────────────────────────────┐
│                BACKEND PLUGIN: plugins/document-template (Quarkus Java 21)          │
│                                                                                     │
│  1. Template Registry & 3-Tier Resolver (Branch -> Tenant -> System + Redis Cache) │
│  2. Unified Merge Context Graph (PluginDataServiceGrpc + pageThrough:               │
│     org-structure + Entity Registry + form[form_version] + workflow + S13/14/15)   │
│  3. In-House Render & Layout Engine (100% Apache-2.0, 0 container render ngoai):   │
│     - OOXML Engine (Apache POI 5.5.1: RunCoalescer, RowShifter, FormulaExpander)    │
│     - In-House PdfLayoutEngine (DocLayoutAst -> TTF Measure/Wrap/Paginate -> PDFBox)│
│     - VN Formatters (num2words_vi/en, VietQR, ZXing Barcode/QR, ImageResizer)       │
│  4. Paper Security, Tenant SoD Policy & 4-Layer Immutable Audit:                    │
│     - Watermark + Atomic PrintCounter (print_count) + QR Verify HMAC + SHA-256      │
│     - Tenant SoD Toggle (< 2 approvers + doctpl:sod:configure + Audit Log)          │
│  5. Mail-Merge Outbox (SMTP / Provider Webhook BOUNCED) & Batch Worker:             │
│     - PDFBox Merged PDF (+ Duplex Padding) & ZIP (Kafka + DB FOR UPDATE SKIP LOCKED)│
└───────┬──────────────────────────┬─────────────────────────┬────────────────────────┘
        │                          │                         │
        ▼                          ▼                         ▼
┌───────────────┐        ┌───────────────────┐     ┌──────────────────────────────────┐
│ PostgreSQL    │        │ MinIO / LocalBlob │     │ Core Event Hub / Kafka / Mailer  │
│ tenant_<id8>_ │        │ <tenantId>/doctpl/│     │ - in-app-notification            │
│ document_tpl  │        │ (Signed passthrough│    │ - workflow (SoD Approvals/Auto)  │
│ (16 bang)     │        │  HMAC + TTL Core) │     │ - External Mail Provider Webhook │
└───────────────┘        └───────────────────┘     └──────────────────────────────────┘
```

### 2.1. Tóm tắt 7 phân hệ và quyết định kiến trúc mới (`0.2`)

1. **Template Registry & Kế thừa 3 tầng (`ADR-S16-002`)**: Phân giải `Branch Published -> Tenant Published -> System Seed Default` theo `(tenant_id, branch_id, entity_type, template_code, lang)`; Sprint 16 seed sẵn **2 mẫu cho plugin đã có** (`HR_LABOR_CONTRACT`, `FORM_DYNAMIC_REQUEST`); S13–S15 tự đóng góp seed khi triển khai (`Q-S16-25`).
2. **Unified Merge Context Graph (`ADR-S16-002`)**: Hợp nhất 5 lớp biến `org`, `doc`, `custom` (32 loại trường `plugins/form` theo `form_version`), `approval` (`plugins/workflow`) và `params` (`Runtime Parameter Form`). Nạp liên plugin 100% qua `PluginDataServiceGrpc` + `GrpcPageThroughHelper`.
3. **Dual-Mode Designer (`DES-UI-S16-001`, `Q-S16-24`)**:
   - **Office File Mode (`.docx` / `.xlsx`)**: Upload/tải file mẫu trực tiếp; khi cần sửa online dùng **ủy thác lưu trữ sang `plugins/office-webapp`**: tạo/cập nhật `OfficeDocument` bên S12, mở `<op-office-webapp-app>` bằng `?docId=<id>` đặt cạnh Merge Field Picker (người dùng **copy thẻ `{{...}}` và dán `Ctrl+V`**), rồi bấm **Sync Draft** lấy bytes mới từ API S12 và chạy Validator.
   - **Visual Print & Label Studio**: Thiết kế mẫu `A4`, `A5`, `K80/K58`, và tem nhãn `mm` (`50x30`, `100x80`).
4. **In-House Render & Layout Engine (`ADR-S16-001`, `Q-S16-15`, `Q-S16-22`)**:
   - Không phụ thuộc Gotenberg hay OpenHTMLToPDF; toàn bộ pipeline OOXML trộn dữ liệu (`Apache POI 5.5.1`) và dàn trang `DOCX/XLSX/Visual DSL → PDF` (`InHousePdfLayoutEngine` + `Apache PDFBox` + `ZXing` — 100% Apache-2.0) chạy nội bộ trong JVM, tách sau interface `PdfLayoutEngine` và qua cổng **Spike 3–5 ngày (`M3.0`)** trên 3 fixture thật.
5. **Paper Security, Tenant `SoD` & 4-Layer Immutable Audit (`ADR-S16-003`)**:
   - Watermark trạng thái, khóa xuất `.docx/.xlsx` nháp (`EC-04`), Atomic `PrintCounter` (`action_mode = PRINT`, `copy_number = 0` = `ORIGINAL`, `>= 1` = `COPY #N`), `QR Verify` token 40-byte payload + 16-byte HMAC, 4 tầng Audit trigger append-only, Signed URL bằng **HMAC passthrough Core** (`/signed-documents/...`), và cấu hình **`SoD` theo Tenant (`Q-S16-21`)**.
6. **Mail-Merge Outbox (Provider Webhook) & Hybrid Batch Worker (`ADR-S16-004`)**:
   - Hỗ trợ SMTP 3 tầng và **Email Provider Webhook (`SendGrid/SES/Mailgun/Postmark`)** qua Core `PublicDocumentMailWebhookResource` để cập nhật `DELIVERED / BOUNCED / COMPLAINT` (`Q-S16-26`); tenant dùng SMTP thuần chỉ cam kết tới `QUEUED/SENT/FAILED`.
   - Batch Merged PDF (PDFBox + Duplex Padding `EC-05`) & Bulk ZIP (`<= 20` sync, `21..500` Kafka hoặc DB `FOR UPDATE SKIP LOCKED` fallback).
7. **Chiến lược Consumer Integration (`DES-ARCH-S16-001`)**:
   - S13/S14/S15 cắm qua `MergeDataSourceDescriptor` + Core Slot `core.document.print-actions` (`<op-doctpl-output-drawer>`); kiểm chứng tích hợp đầy đủ với S13–S15 thực hiện khi 3 sprint đó triển khai (`F-02`).

---

## 3. Phân tích rủi ro kỹ thuật & Biện pháp giảm thiểu

| Rủi ro | Mức độ | Biện pháp thiết kế trong Sprint 16 |
| :--- | :--- | :--- |
| **Tự xây toàn bộ `InHousePdfLayoutEngine` (`.docx/.xlsx → PDF`) có khối lượng lớn & dễ lệch trang (`Q-S16-22`)** | Critical | Tách `PdfLayoutEngine` sau interface nội bộ; bắt buộc chạy **Spike `M3.0` (3–5 ngày)** với 3 fixture `.docx/.xlsx` thật ngay đầu `M3`, đối chiếu sai lệch với Word/LibreOffice; giới hạn cam kết `AC-06` theo bộ fixture đã thống nhất. |
| **Phụ thuộc `office-webapp` (Sprint 12 đang còn 10 bug `Critical` Open + chưa khớp phân trang từng trang)** | High | Đóng gói tích hợp S12 thành **ủy thác lưu trữ lỏng (`OfficeDocument` + `?docId=`)** — người dùng luôn có đường dẫn Upload/Download `.docx/.xlsx` trực tiếp mà không bị chặn bởi bug S12; ghi rõ rủi ro trong `HANDOFF`. |
| Word cắt rời XML run `<w:t>` giữa thẻ `{{doc.code}}` (`EC-02`) | High | `DocxRunCoalescer` hợp nhất `<w:r>/<w:t>` cùng đoạn/ô/header/footer trước khi match `{{...}}`. |
| Lệch dữ liệu giữa chứng từ cũ (`form_version = 1`) và Form mới (`v3`) (`EC-01`) | High | Đọc đúng `form_version` lịch sử qua `form.version.list`; biến khuyết khi phát hành render chuỗi rỗng sạch (`BR-D11`). |
| Race condition bấm In đồng thời (`BR-D08`) | High | `INSERT ... ON CONFLICT DO UPDATE SET print_count = print_count + 1 RETURNING print_count` nguyên tử trong PostgreSQL. |
| PDF nặng quá giới hạn SMTP (`EC-06`) | Medium | `ImageResizer` (JDK `ImageIO`) downscale & nén JPEG theo profile (`150 DPI` Email / `300 DPI` Print). |
| Rò rỉ dữ liệu Tenant qua Signed URL, QR Verify hoặc Mail Webhook (`AC-01`, `AC-10`, `Q-S16-26`) | Critical | Prefix `<tenantId>/document-template/...`, HMAC passthrough TTL, `PluginPublicRateLimiter`, xác thực chữ ký provider webhook theo `webhook_secret_enc` từng tenant. |
| Tenant chỉ có 1 người duyệt bị kẹt bởi `SoD` (`Q-S16-21`) | Medium | Cho phép bật `RELAXED_SINGLE_APPROVER` qua quyền `doctpl:sod:configure` **chỉ khi tenant có `< 2` user duyệt**, bắt buộc lý do & ghi Audit Log bất biến. |

---

## 4. Ma trận truy vết nhanh AC → Giải pháp / ADR

| AC | Chủ đề chính | Tài liệu giải pháp & Thiết kế đáp ứng |
| :--- | :--- | :--- |
| `AC-01` | Cô lập Tenant & Signed URL HMAC passthrough | [SOL-S16-001](./01_SOL-S16-001_document_template_architecture.md), [ADR-S16-003](./04_ADR-S16-003_paper_security_qr_verify_and_four_layer_audit.md), [DES-DB-S16-001](../06_designs/db/01_DES-DB-S16-001_document_template_schema.md) |
| `AC-02` | Kế thừa 3 tầng `Branch -> Tenant -> System` | [ADR-S16-002](./03_ADR-S16-002_three_tier_inheritance_and_unified_merge_context.md), [DES-DB-S16-001](../06_designs/db/01_DES-DB-S16-001_document_template_schema.md) |
| `AC-03` | Cây biến trộn `Entity + 32 Form Fields + Workflow` | [ADR-S16-002](./03_ADR-S16-002_three_tier_inheritance_and_unified_merge_context.md), [DES-UI-S16-001](../06_designs/ui/01_DES-UI-S16-001_document_template_ui.md) |
| `AC-04` | Thiết kế `.docx/.xlsx` & Ủy thác `office-webapp` (`?docId=`) + Copy/Paste | [ADR-S16-001](./02_ADR-S16-001_dual_render_engine_and_vietnamese_pdf.md), [DES-ARCH-S16-001](../06_designs/arch/01_DES-ARCH-S16-001_components_and_flows.md), [DES-UI-S16-001](../06_designs/ui/01_DES-UI-S16-001_document_template_ui.md) |
| `AC-05` | Visual Print & Label Studio (`A4/A5/K80/Tem mm`) | [ADR-S16-001](./02_ADR-S16-001_dual_render_engine_and_vietnamese_pdf.md), [DES-UI-S16-001](../06_designs/ui/01_DES-UI-S16-001_document_template_ui.md) |
| `AC-06` | In-House PDF Unicode tiếng Việt, lặp `thead`, keep-together chữ ký (theo fixture) | [ADR-S16-001](./02_ADR-S16-001_dual_render_engine_and_vietnamese_pdf.md) |
| `AC-07` | Kết xuất `DOCX` & `XLSX` giữ công thức `=SUM(...)` | [ADR-S16-001](./02_ADR-S16-001_dual_render_engine_and_vietnamese_pdf.md) |
| `AC-08` | `num2words_vi/en`, ảnh `IMAGE_UPLOAD`/`SIGNATURE`, `VietQR` | [ADR-S16-001](./02_ADR-S16-001_dual_render_engine_and_vietnamese_pdf.md) |
| `AC-09` | Watermark & Đếm bản in `action_mode = PRINT` (`copy_number` 0-based) | [ADR-S16-003](./04_ADR-S16-003_paper_security_qr_verify_and_four_layer_audit.md) |
| `AC-10` | `QR Verify` xác thực bản giấy & cảnh báo sửa đổi | [ADR-S16-003](./04_ADR-S16-003_paper_security_qr_verify_and_four_layer_audit.md), [DES-API-S16-001](../06_designs/api/01_DES-API-S16-001_document_template_api.md) |
| `AC-11` | Mail-Merge (Thủ công/Auto) + Provider Webhook `BOUNCED` | [ADR-S16-004](./05_ADR-S16-004_async_batch_kafka_and_mail_merge_outbox.md), [DES-API-S16-001](../06_designs/api/01_DES-API-S16-001_document_template_api.md) |
| `AC-12` | Batch `Merged PDF` (`<=20` sync) & `.zip` (`>20` Kafka/DB fallback) | [ADR-S16-004](./05_ADR-S16-004_async_batch_kafka_and_mail_merge_outbox.md) |
| `AC-13` | 2 System Seeded Templates + Core Slot `core.document.print-actions` | [DES-ARCH-S16-001](../06_designs/arch/01_DES-ARCH-S16-001_components_and_flows.md), [DES-DB-S16-001](../06_designs/db/01_DES-DB-S16-001_document_template_schema.md) |
| `AC-14` | Bảo toàn Snapshot phiên bản cũ (`form_version`, `template_version`) | [ADR-S16-002](./03_ADR-S16-002_three_tier_inheritance_and_unified_merge_context.md), [ADR-S16-003](./04_ADR-S16-003_paper_security_qr_verify_and_four_layer_audit.md) |
| `AC-15` | Giao tiếp liên plugin 100% `PluginDataServiceGrpc` (`pageThrough`) & Kafka | [ADR-S16-002](./03_ADR-S16-002_three_tier_inheritance_and_unified_merge_context.md), [DES-ARCH-S16-001](../06_designs/arch/01_DES-ARCH-S16-001_components_and_flows.md) |
| `AC-16` | Nén ảnh tự động (`EC-06`) & Graceful Missing Field (`BR-D11`) | [ADR-S16-001](./02_ADR-S16-001_dual_render_engine_and_vietnamese_pdf.md) |
| `AC-17` | 4 khuôn mẫu API chuẩn, `UPPER_SNAKE_CASE`, `record` DTO, `ResponseKey` | [DES-API-S16-001](../06_designs/api/01_DES-API-S16-001_document_template_api.md) |
| `AC-18` | Data View, `@shared/*` Sticky Scroll Table & Context Menu | [DES-UI-S16-001](../06_designs/ui/01_DES-UI-S16-001_document_template_ui.md) |
| `AC-19` | Anti-Modal, Route-Driven State, 100% i18n, Zero-Emoji, 0 `.spec.ts` | [DES-UI-S16-001](../06_designs/ui/01_DES-UI-S16-001_document_template_ui.md) |
| `AC-20` | Kế hoạch kiểm chứng thực dụng (PG/Redis/MinIO/Mailpit thật + Dual-Mode QA) | [PLAN-S16-001](./06_PLAN-S16-001_sprint_16_delivery_direction.md), [DES-UI-S16-001](../06_designs/ui/01_DES-UI-S16-001_document_template_ui.md) |
| `AC-21` | `SoD` cấu hình theo Tenant & Lưu vết 4 tầng bất biến (`SHA-256`) | [ADR-S16-003](./04_ADR-S16-003_paper_security_qr_verify_and_four_layer_audit.md), [DES-DB-S16-001](../06_designs/db/01_DES-DB-S16-001_document_template_schema.md) |
| `AC-22` | Form Tham số động 3 tầng qua `plugins/form` (`{{params.*}}`) | [ADR-S16-002](./03_ADR-S16-002_three_tier_inheritance_and_unified_merge_context.md), [DES-UI-S16-001](../06_designs/ui/01_DES-UI-S16-001_document_template_ui.md) |

---

## 5. Lịch sử phiên bản

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-11-27 | Khởi tạo giải pháp tổng thể Sprint 16 từ `CONF-S16-001` 1.0 | Solution Architect |
| 0.2 | 2026-11-27 | Cập nhật theo `OPENQ-S16-001` 1.0 (`InHousePdfLayoutEngine`, ủy thác S12, 2 seed, Provider Webhook, Tenant `SoD`, Core slot migration) | Solution Architect |
