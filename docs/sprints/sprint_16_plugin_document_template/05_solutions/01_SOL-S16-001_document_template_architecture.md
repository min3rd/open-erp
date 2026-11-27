# [SOL-S16-001] Giải pháp tổng thể: Plugin Thiết Kế & Kết Xuất Tài Liệu (`plugins/document-template`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | SOL-S16-001 / Giải pháp tổng thể / Sprint 16 |
| Trạng thái / phiên bản / cập nhật | In Review (Self-reviewed — chờ Chủ dự án duyệt Design Ready) / 0.1 / 2026-11-27 |
| Owner / reviewer | Solution Architect / Self-reviewed (chờ Chủ dự án duyệt) |
| Đầu vào | [CONF-S16-001](../04_confirmation/01_CONF-S16-001_sprint_16_scope_and_ac.md) 1.0 (APPROVED), [ANL-S16-001](../02_analysis/01_ANL-S16-001_document_template_workflows.md) 0.1, [BENCH-S16-001](../03_benchmarks/01_BENCH-S16-001_document_template_benchmarks.md) 0.1 |
| Đọc trước / đọc tiếp | [CONF-S16-001](../04_confirmation/01_CONF-S16-001_sprint_16_scope_and_ac.md) / [ADR-S16-001](02_ADR-S16-001_dual_render_engine_and_vietnamese_pdf.md), [DES-ARCH-S16-001](../06_designs/arch/01_DES-ARCH-S16-001_components_and_flows.md) |

---

## 1. Mục đích, phạm vi và bối cảnh nền tảng

Tài liệu này xác lập kiến trúc giải pháp tổng thể cho plugin **`document-template`** (`plugins/document-template/`), đóng vai trò **hạ tầng nền tảng ngang (Horizontal Document Generation, Paper Security & Distribution Engine)** phục vụ toàn bộ hệ sinh thái Open-ERP và được **ưu tiên triển khai trước Sprint 13 (`inventory`), Sprint 14 (`crm`) và Sprint 15 (`purchasing`)** theo quyết định `Q1` tại [CONF-S16-001](../04_confirmation/01_CONF-S16-001_sprint_16_scope_and_ac.md).

Sau khi đọc tài liệu này, Architect và Developer nắm được:
- Ranh giới giữa **Core Platform**, **`plugins/document-template`**, các plugin nền tảng (`org-structure`, `catalog`, `employee`, `form`, `workflow`, `office-webapp`, `in-app-notification`) và các consumer nghiệp vụ (`inventory`, `crm`, `purchasing`).
- Kiến trúc 7 phân hệ kỹ thuật đáp ứng trọn vẹn `22 AC` (`AC-01`–`AC-22`), `18 BR` (`BR-D01`–`BR-D18`) và `10 Edge Cases` (`EC-01`–`EC-10`).

### 1.1. Phân tách hiện trạng đã kiểm chứng trong repo vs Đề xuất Sprint 16

| Thành phần | Trạng thái | Chi tiết đã kiểm chứng trong repo / Đề xuất cho Sprint 16 |
| :--- | :--- | :--- |
| **Plugin Runtime & Parent POM** | Đã kiểm chứng | `plugins/pom.xml` dùng Java 21, Quarkus `3.15.1`, Apache POI `5.5.1`; mỗi plugin có `plugin.json` (`schema_version: "2.0"`), thư mục `migrations/`, backend Quarkus, frontend Web Component (`entry: "/plugins-runtime/<id>/main.js"`). |
| **Core Gateway & Tenant Isolation** | Đã kiểm chứng | `PluginRuntimeGatewayResource` (`/api/v1/plugins/runtime/{pluginKey}/**`) xác thực JWT, ép `X-Tenant-Id`, `X-User-Id`, permissions, roles, `effectiveBranchIds`; hỗ trợ passthrough HMAC TTL cho đường dẫn chứa `/signed-documents/`. |
| **Cross-Plugin Data (`PluginDataServiceGrpc`)** | Đã kiểm chứng | `PluginDataClient` (`plugins/sdk`) gọi `PluginDataServiceGrpc` (mTLS + service token). `PluginDataExecutor.resolve()` phân giải query theo tiền tố `<pluginKey>.<queryId>`, **chỉ cho phép `mode: READ` cross-plugin** và chặn `WRITE` chéo. |
| **Event Hub & Workflow Proxy** | Đã kiểm chứng | `PluginEventPublisher` gửi `POST /api/v1/internal/plugin-events`; Core relay tới subscriber `POST /api/v1/internal/events`. `InternalWorkflowProxyResource` cung cấp `/api/v1/internal/workflow/instances` & `/tasks/{id}/actions`. |
| **Plugin IDs thực tế trong repo** | Đã kiểm chứng | `org-structure` (`plg_organization_branches`, `plg_organization_departments`, `plg_organization_memberships`), `catalog`, `employee` (`plg_employee_profiles`), `form` (`plg_form_definitions`, `plg_form_definitions_versions`, `plg_form_responses`, `plg_form_files`), `workflow` (`plg_workflow_definitions`, `plg_workflow_instances`, `plg_workflow_tasks`, `plg_workflow_events`), `in-app-notification`, `office-webapp` (`op-office-webapp-app`, `OfficeBlobStore` S3 SigV4 + local fallback). |
| **Public Access & Rate Limiter** | Đã kiểm chứng | Core đã có mẫu `PublicFormPageResource` + `PluginPublicRateLimiter` cho truy cập công khai có giới hạn tần suất. |
| **Shared UI (`@shared/*`)** | Đã kiểm chứng | Đã có `app-table`, `app-table-columns`, `app-table-sort`, `app-pagination`, `app-filter-strip`, `app-drawer`, `ContextMenuService`, `app-version-timeline`, `app-request-timeline`, `app-sharp-*`, `PluginSlot` / `ContributionOutlet`, `ColorVariant`, `SizeVariant`, `ShapeVariant`. |
| **Đề xuất mới cho Sprint 16** | Đề xuất | (1) Thêm module `plugins/document-template/` + schema `tenant_<id8>_document_template`; (2) Thêm `PublicDocumentVerifyResource` tại Core (`/api/v1/public/document-verify/{token}`) theo đúng mẫu `PublicFormPageResource`; (3) Thêm Docker Compose profile `doc-render` (Gotenberg `512M` RAM) kèm fallback OpenHTMLToPDF in-JVM khi dev chạy tối giản; (4) Đóng gói `<op-doctpl-output-drawer>` gắn vào slot `core.document.print-actions` để S13–S15 dùng ngay. |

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
│  │   * <op-office-webapp-app>   │  │ - Stacked Drawer: Audit & Lineage 4 tầng     │ │
│  │ - Output / Mail / Batch Logs │  │ - Mobile Ionic: Quick PDF, Email, QR Scanner │ │
│  └──────────────┬───────────────┘  └──────────────────────┬───────────────────────┘ │
└─────────────────┼─────────────────────────────────────────┼─────────────────────────┘
                  │ HTTPS + Bearer JWT                      │ Public QR Verify (Rate-limited)
                  ▼                                         ▼
┌─────────────────────────────────────────┐   ┌───────────────────────────────────────┐
│ Core PluginRuntimeGateway               │   │ Core PublicDocumentVerifyResource     │
│ /api/v1/plugins/runtime/document-template│  │ GET /api/v1/public/document-verify/{t}│
└─────────────────┬───────────────────────┘   └───────────────────┬───────────────────┘
                  │ X-Tenant-Id, X-User-Id, Branch/Permissions    │ Service Token / Proxy
                  ▼                                               ▼
┌─────────────────────────────────────────────────────────────────────────────────────┐
│                BACKEND PLUGIN: plugins/document-template (Quarkus Java 21)          │
│                                                                                     │
│  1. Template Registry & 3-Tier Resolver (Branch -> Tenant -> System + Redis Cache) │
│  2. Unified Merge Context Graph (PluginDataServiceGrpc + pageThrough:               │
│     org-structure + Entity Registry + form[form_version] + workflow + S13/14/15)   │
│  3. Dual Render Engine:                                                             │
│     - OOXML Engine (Apache POI 5.5.1: RunCoalescer, RowShifter, FormulaExpander)    │
│     - Paged PDF Engine (Gotenberg profile doc-render / Fallback OpenHTMLToPDF)      │
│     - VN Formatters (num2words_vi/en, VietQR, ZXing Barcode/QR, Image Compressor)   │
│  4. Paper Security & 4-Layer Immutable Audit:                                       │
│     - Watermark (DRAFT/PENDING/CANCELLED/COPY #N) + Atomic Print Counter            │
│     - HMAC QR Verify + SHA-256 Lineage + DB Trigger Append-Only Audit               │
│  5. Mail-Merge Outbox & Async Batch Worker:                                         │
│     - SMTP Encrypted Config (AES-256-GCM) / Mailpit Dev + Workflow Auto-Send        │
│     - Batch Merged PDF (PDFBox + Duplex Padding) & Bulk ZIP (Kafka + DB Fallback)   │
└───────┬──────────────────────────┬─────────────────────────┬────────────────────────┘
        │                          │                         │
        ▼                          ▼                         ▼
┌───────────────┐        ┌───────────────────┐     ┌──────────────────────────────────┐
│ PostgreSQL    │        │ MinIO / LocalBlob │     │ Core Event Hub / Kafka / Mailer  │
│ tenant_<id8>_ │        │ <tenantId>/doctpl/│     │ - in-app-notification            │
│ document_tpl  │        │ Signed URL (HMAC) │     │ - workflow (SoD Approvals/Auto)  │
└───────────────┘        └───────────────────┘     └──────────────────────────────────┘
```

### 2.1. Tóm tắt 7 phân hệ và quyết định kiến trúc liên quan

1. **Template Registry & Kế thừa 3 tầng (`ADR-S16-002`)**: Phân giải chính xác `Branch Published -> Tenant Published -> System Seed Default` theo `(tenant_id, branch_id, entity_type, template_code, lang)`; bộ mẫu `SYSTEM` khóa `is_system_readonly = true` và chỉ cho Clone Override.
2. **Unified Merge Context Graph (`ADR-S16-002`)**: Hợp nhất 5 lớp biến `org`, `doc`, `custom` (32 loại trường `plugins/form` theo đúng `form_version`, gồm `GRID`, `IMAGE_UPLOAD`, `SIGNATURE`), `approval` (`plugins/workflow`) và `params` (`Runtime Parameter Form`). Nạp dữ liệu liên plugin 100% qua `PluginDataServiceGrpc` với `pageThrough` (tuyệt đối không hardcode `size = 100` và không gọi REST chéo).
3. **Dual-Mode Designer (`DES-UI-S16-001`)**:
   - **Office File Mode (`.docx` / `.xlsx`)**: Upload file mẫu hoặc chỉnh sửa trực tiếp trên trình duyệt qua Web Component `<op-office-webapp-app>` (Sprint 12) nhúng trong Split-View bên cạnh Cây Biến Trộn `Merge Field Picker` (giao tiếp sự kiện DOM `doctpl:insert-tag` để chèn nhanh `{{tag}}`).
   - **Visual Print & Label Studio**: Thiết kế trực quan mẫu `A4`, `A5`, cuộn nhiệt `K80/K58`, và tem nhãn mã vạch kích thước `mm` (`50x30`, `100x80`), hỗ trợ Header/Footer lặp trang, `Trang X / Y`, khối chữ ký 2–5 cột, `VietQR` và `QR Verify`.
4. **Dual Render Engine (`ADR-S16-001`)**:
   - **OOXML (`DOCX`/`XLSX`)**: Apache POI 5.5.1 tự xây lớp `DocxRunCoalescer` (gộp XML `<w:r>/<w:t>` bị Word chia cắt) và `XlsxRowShifter` (dịch dòng + nới công thức `=SUM(...)`), chuyển đổi sang `.pdf` qua Gotenberg/LibreOffice worker (có fallback nhẹ khi dev không bật `doc-render`).
   - **HTML/CSS Paged Media → PDF**: `@page`, `thead { display: table-header-group }`, `.signature-block { break-inside: avoid }`, nhúng bộ font Unicode tiếng Việt đầy đủ, nén ảnh `IMAGE_UPLOAD` theo DPI (`150 DPI` Email / `300 DPI` Print).
5. **Paper Security & 4-Layer Immutable Audit (`ADR-S16-003`)**:
   - Đóng `Watermark` tự động theo trạng thái chứng từ nguồn và khóa xuất file Word/Excel có thể sửa khi chứng từ chưa duyệt (`EC-04`).
   - Đếm bản in nguyên tử (`ORIGINAL` lần 1 vs `BẢN SAO LẦN N` từ lần 2), ngoại lệ `Original Reprint Override` duyệt `SoD` qua `plugins/workflow`.
   - `QR Verify` ký HMAC-SHA256 đối chiếu live trạng thái và `source_fingerprint_sha256` trên ERP (`EC-10`).
   - 4 tầng lưu vết bất biến (bảo vệ bằng trigger PostgreSQL cấm `UPDATE/DELETE`) + lưu tệp tại MinIO (`SHA-256` + Signed URL).
6. **Mail-Merge Outbox & Async Batch Worker (`ADR-S16-004`)**:
   - Trộn Email `Subject + HTML Body` đa ngôn ngữ kèm file đính kèm (gửi thủ công trên Drawer hoặc tự động khi `workflow.instance.completed` đạt `APPROVED`), log `QUEUED/SENT/FAILED/BOUNCED` + `Resend`.
   - In gộp `Merged PDF` (hỗ trợ `Duplex Blank Page Padding` chèn trang trắng cho chứng từ lẻ trang) và xuất `Bulk ZIP`; `<= 20` phiếu chạy đồng bộ, `21..500` phiếu chạy bất đồng bộ qua Kafka (có fallback DB-polling worker khi dev tối giản) + thông báo `in-app-notification`.
7. **Chiến lược Consumer Integration cho Sprint 13, 14, 15 (`DES-ARCH-S16-001`)**:
   - Mọi phân hệ (`inventory`, `crm`, `purchasing`, `employee`, `form`) chỉ cần: (a) khai báo READ queries trong `plugin.json` của phân hệ đó và đăng ký `MergeDataSourceDescriptor`; (b) nhúng `<op-doctpl-output-drawer>` qua `PluginSlot` (`core.document.print-actions`) hoặc mở `?drawer=doc-output&entityType=...&recordId=...`.

---

## 3. Phân tích rủi ro kỹ thuật & Biện pháp giảm thiểu

| Rủi ro | Mức độ | Biện pháp thiết kế trong Sprint 16 |
| :--- | :--- | :--- |
| Chạy Gotenberg/Kafka/MinIO làm nặng máy dev khi chỉ chạy `npm run infra` | High | `doc-render`, `kafka`, `storage`, `mail` đều tách thành Docker Compose profiles riêng (`AGENTS.md` #8). Backend có adapter fallback in-JVM (`OpenHTMLToPDF`, DB-polling batch worker, local blob disk, Quarkus Mailer/Mailpit) và ghi rõ giới hạn kiểm chứng trên môi trường tối giản. |
| Word cắt rời XML run `<w:t>` giữa thẻ `{{doc.code}}` gây lỗi trộn `.docx` (`EC-02`) | High | Xây dựng `DocxRunCoalescer` chuẩn hóa các `<w:r>` cùng định dạng hoặc trải đều văn bản đoạn trước khi quét biểu thức `{{...}}`, bảo toàn style của run đầu tiên. |
| Lệch dữ liệu giữa chứng từ cũ (`form_version = 1`) và Form mới (`v3`) (`EC-01`) | High | Lưu `form_version` trong snapshot chứng từ và gọi `form.version.list` lấy đúng schema lịch sử để dựng cây nhãn/bảng `GRID`; biến khuyết trong bản phát hành xuất chuỗi rỗng sạch (`BR-D11`). |
| Race condition bấm In đồng thời làm 2 người cùng nhận nhãn `BẢN GỐC` (`BR-D08`) | High | Dùng bảng `plg_doctpl_print_counters` với atomic `INSERT ... ON CONFLICT DO UPDATE SET copy_count = copy_count + 1 RETURNING copy_count` trong transaction PostgreSQL. |
| PDF nặng quá giới hạn SMTP (`40 MB`) do ảnh chụp Mobile `IMAGE_UPLOAD` (`EC-06`) | Medium | Bộ tiền xử lý ảnh (`ImageResizer`) tự downscale & nén JPEG theo target DPI (`150 DPI` Email, `300 DPI` Print) trước khi nhúng vào HTML/OOXML. |
| Rò rỉ dữ liệu Tenant qua MinIO key, Signed URL hoặc QR Verify công khai (`AC-01`, `AC-10`) | Critical | Prefix object key `<tenantId>/document-template/...`, xác thực HMAC + TTL trên passthrough Gateway, QR Verify công khai qua rate limiter chỉ trả metadata whitelist (che/ẩn thông tin nhạy cảm theo cấu hình). |
| Vi phạm Bất kiêm nhiệm (`SoD`) khi tự sửa mẫu/SMTP rồi tự Publish (`AC-21`) | Critical | Chặn ở tầng Service (`creator_id == currentUserId` -> `403 DOCTPL_SOD_VIOLATION`) lẫn cấu hình `plugins/workflow` (`Maker != Checker`). |

---

## 4. Ma trận truy vết nhanh AC → Giải pháp / ADR

| AC | Chủ đề chính | Tài liệu giải pháp & Thiết kế đáp ứng |
| :--- | :--- | :--- |
| `AC-01` | Cô lập Tenant & MinIO Signed URL | [SOL-S16-001](./01_SOL-S16-001_document_template_architecture.md), [ADR-S16-003](./04_ADR-S16-003_paper_security_qr_verify_and_four_layer_audit.md), [DES-DB-S16-001](../06_designs/db/01_DES-DB-S16-001_document_template_schema.md) |
| `AC-02` | Kế thừa 3 tầng `Branch -> Tenant -> System` | [ADR-S16-002](./03_ADR-S16-002_three_tier_inheritance_and_unified_merge_context.md), [DES-DB-S16-001](../06_designs/db/01_DES-DB-S16-001_document_template_schema.md) |
| `AC-03` | Cây biến trộn `Entity + 32 Form Fields + Workflow` | [ADR-S16-002](./03_ADR-S16-002_three_tier_inheritance_and_unified_merge_context.md), [DES-UI-S16-001](../06_designs/ui/01_DES-UI-S16-001_document_template_ui.md) |
| `AC-04` | Thiết kế `.docx/.xlsx` & `office-webapp` + Validator | [ADR-S16-001](./02_ADR-S16-001_dual_render_engine_and_vietnamese_pdf.md), [DES-UI-S16-001](../06_designs/ui/01_DES-UI-S16-001_document_template_ui.md) |
| `AC-05` | Visual Print & Label Studio (`A4/A5/K80/Tem mm`) | [ADR-S16-001](./02_ADR-S16-001_dual_render_engine_and_vietnamese_pdf.md), [DES-UI-S16-001](../06_designs/ui/01_DES-UI-S16-001_document_template_ui.md) |
| `AC-06` | PDF Unicode tiếng Việt, lặp `thead`, keep-together chữ ký | [ADR-S16-001](./02_ADR-S16-001_dual_render_engine_and_vietnamese_pdf.md) |
| `AC-07` | Kết xuất `DOCX` & `XLSX` giữ công thức `=SUM(...)` | [ADR-S16-001](./02_ADR-S16-001_dual_render_engine_and_vietnamese_pdf.md) |
| `AC-08` | `num2words_vi/en`, ảnh `IMAGE_UPLOAD`/`SIGNATURE`, `VietQR` | [ADR-S16-001](./02_ADR-S16-001_dual_render_engine_and_vietnamese_pdf.md) |
| `AC-09` | Watermark trạng thái & Đếm bản in `ORIGINAL` / `COPY #N` | [ADR-S16-003](./04_ADR-S16-003_paper_security_qr_verify_and_four_layer_audit.md) |
| `AC-10` | `QR Verify` xác thực bản giấy & cảnh báo sửa đổi | [ADR-S16-003](./04_ADR-S16-003_paper_security_qr_verify_and_four_layer_audit.md), [DES-API-S16-001](../06_designs/api/01_DES-API-S16-001_document_template_api.md) |
| `AC-11` | Mail-Merge thủ công & tự động `Workflow Event`, `Resend` | [ADR-S16-004](./05_ADR-S16-004_async_batch_kafka_and_mail_merge_outbox.md), [DES-API-S16-001](../06_designs/api/01_DES-API-S16-001_document_template_api.md) |
| `AC-12` | Batch `Merged PDF` (`<=20` sync) & `.zip` (`>20` Kafka) | [ADR-S16-004](./05_ADR-S16-004_async_batch_kafka_and_mail_merge_outbox.md) |
| `AC-13` | 14 System Seeded Templates & Slot UI cho S13/S14/S15 | [DES-ARCH-S16-001](../06_designs/arch/01_DES-ARCH-S16-001_components_and_flows.md), [DES-DB-S16-001](../06_designs/db/01_DES-DB-S16-001_document_template_schema.md) |
| `AC-14` | Bảo toàn Snapshot phiên bản cũ (`form_version`, `template_version`) | [ADR-S16-002](./03_ADR-S16-002_three_tier_inheritance_and_unified_merge_context.md), [ADR-S16-003](./04_ADR-S16-003_paper_security_qr_verify_and_four_layer_audit.md) |
| `AC-15` | Giao tiếp liên plugin 100% `PluginDataServiceGrpc` (`pageThrough`) & Kafka | [ADR-S16-002](./03_ADR-S16-002_three_tier_inheritance_and_unified_merge_context.md), [DES-ARCH-S16-001](../06_designs/arch/01_DES-ARCH-S16-001_components_and_flows.md) |
| `AC-16` | Nén ảnh tự động (`EC-06`) & Graceful Missing Field (`BR-D11`) | [ADR-S16-001](./02_ADR-S16-001_dual_render_engine_and_vietnamese_pdf.md) |
| `AC-17` | 4 khuôn mẫu API chuẩn, `UPPER_SNAKE_CASE`, `record` DTO, `ResponseKey` | [DES-API-S16-001](../06_designs/api/01_DES-API-S16-001_document_template_api.md) |
| `AC-18` | Data View, `@shared/*` Sticky Scroll Table & Context Menu | [DES-UI-S16-001](../06_designs/ui/01_DES-UI-S16-001_document_template_ui.md) |
| `AC-19` | Anti-Modal, Route-Driven State, 100% i18n, Zero-Emoji, 0 `.spec.ts` | [DES-UI-S16-001](../06_designs/ui/01_DES-UI-S16-001_document_template_ui.md) |
| `AC-20` | Kế hoạch kiểm chứng thực dụng (PG/Redis/MinIO thật + Dual-Mode QA) | [PLAN-S16-001](./06_PLAN-S16-001_sprint_16_delivery_direction.md), [DES-UI-S16-001](../06_designs/ui/01_DES-UI-S16-001_document_template_ui.md) |
| `AC-21` | `SoD` `Maker != Checker` & Lưu vết 4 tầng bất biến (`SHA-256`) | [ADR-S16-003](./04_ADR-S16-003_paper_security_qr_verify_and_four_layer_audit.md), [DES-DB-S16-001](../06_designs/db/01_DES-DB-S16-001_document_template_schema.md) |
| `AC-22` | Form Tham số động 3 tầng qua `plugins/form` (`{{params.*}}`) | [ADR-S16-002](./03_ADR-S16-002_three_tier_inheritance_and_unified_merge_context.md), [DES-UI-S16-001](../06_designs/ui/01_DES-UI-S16-001_document_template_ui.md) |

---

## 5. Lịch sử phiên bản

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-11-27 | Khởi tạo giải pháp tổng thể Sprint 16 từ `CONF-S16-001` 1.0 & hiện trạng repo | Solution Architect |
