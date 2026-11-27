# [DES-ARCH-S16-001] Thiết Kế Kiến Trúc, Thành Phần & Luồng Xử Lý: Plugin `document-template`

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | DES-ARCH-S16-001 / Thiết kế kiến trúc / Sprint 16 |
| Trạng thái / phiên bản / cập nhật | In Review (Self-reviewed — chờ Chủ dự án duyệt Design Ready) / 0.1 / 2026-11-27 |
| Owner / reviewer | Solution Architect / Self-reviewed (chờ Chủ dự án duyệt) |
| Đầu vào | [SOL-S16-001](../../05_solutions/01_SOL-S16-001_document_template_architecture.md) 0.1, [ADR-S16-001](../../05_solutions/02_ADR-S16-001_dual_render_engine_and_vietnamese_pdf.md)–[ADR-S16-004](../../05_solutions/05_ADR-S16-004_async_batch_kafka_and_mail_merge_outbox.md), [CONF-S16-001](../../04_confirmation/01_CONF-S16-001_sprint_16_scope_and_ac.md) 1.0 |
| Đọc trước / đọc tiếp | [SOL-S16-001](../../05_solutions/01_SOL-S16-001_document_template_architecture.md) / [DES-DB-S16-001](../db/01_DES-DB-S16-001_document_template_schema.md) |

---

## 1. Mục đích và cấu trúc module trong Repo

Tài liệu đặc tả cấu trúc vật lý của `plugins/document-template/`, manifest `plugin.json` v2.0, các điểm chạm tối thiểu ở Core/Infra, 6 Sequence Diagrams chuẩn hóa và Hợp đồng tích hợp cho các Consumer (`inventory` S13, `crm` S14, `purchasing` S15).

### 1.1. Cấu trúc thư mục dự kiến

```
plugins/document-template/
├── plugin.json                                  # Manifest schema_version 2.0 (id: document-template)
├── pom.xml                                      # Parent plugins-parent (Quarkus 3.15.1, Java 21, POI 5.5.1)
├── deploy/Dockerfile                            # Multi-stage container image cho plugin runtime
├── migrations/
│   ├── V1.0.0__document_template_schema.sql     # 13 bảng + RLS + Append-only trigger
│   └── V1.0.1__system_seeded_templates.sql      # 14 System Seeded Templates cho S13, S14, S15, HR/Form
├── src/main/
│   ├── resources/
│   │   ├── application.properties               # @ConfigProperty defaults (Gotenberg, MinIO, Crypto, Batch)
│   │   └── fonts/                               # LiberationSerif, LiberationSans, Roboto, Inter (.ttf)
│   └── java/com/vn9melody/openerp/plugins/doctpl/
│       ├── api/                                 # DocumentTemplateErrorCode, DocumentTemplateResponseKey
│       ├── enums/                               # 14 Java Enums đồng bộ 1-1 TypeScript
│       ├── dto/                                 # Java record Request/Response DTOs (cấm Map<String, Object>)
│       ├── model/                               # @RegisterEntity Panache/POJO metadata
│       ├── resource/                            # REST Resources: Templates, Merge, Render, Verify, Mail, Batch, Audit, Settings, Internal
│       ├── service/
│       │   ├── TemplateRegistryService.java     # CRUD, 3-Tier Resolver, Redis cache, Clone Override, SoD
│       │   ├── UnifiedMergeContextService.java  # GrpcPageThroughHelper + org/doc/form/workflow/params
│       │   ├── DocxOoxmlEngine.java             # POI + DocxRunCoalescer + TagValidator + ImageResizer
│       │   ├── XlsxOoxmlEngine.java             # POI + XlsxRowShifter + FormulaExpander
│       │   ├── VisualPdfRenderService.java      # DSL -> HTML/CSS Paged Media -> Gotenberg / OpenHTMLToPDF
│       │   ├── VietnameseFormatterService.java  # num2words_vi/en, formatCurrency, VietQR, ZXing Barcode/QR
│       │   ├── PaperSecurityService.java        # Watermark, Atomic PrintCounter, Reprint Override, QR Verify HMAC
│       │   ├── MailMergeService.java            # Encrypted SMTP, Manual/Auto Mail Outbox, Resend
│       │   ├── BatchExportService.java          # PDFBox Merged PDF + Duplex Padding, ZIP, Kafka + DB fallback
│       │   └── AuditLineageService.java         # 4-Layer Immutable Audit & JSON/Blob Diff
│       └── storage/
│           └── DocTplBlobStore.java             # MinIO S3 SigV4 + local fallback + Signed URL HMAC
└── web/
    ├── package.json                             # Không cài thư viện UI/test ngoài; alias @shared/*
    ├── tsconfig.json
    └── src/
        ├── plugin-main.ts                       # Custom Elements: <op-document-template-app>, <op-doctpl-output-drawer>, <op-doctpl-verify-page>
        ├── assets/i18n/{vi,en}.json             # 100% i18n, Zero-Emoji
        └── app/
            ├── models/                          # TS Enums & Interfaces khớp 1-1 Java DTO/Enum
            ├── services/                        # ApiService/HttpClient wrappers, URL state sync, localStorage prefs
            ├── pages/                           # TemplatesRegistry, DualModeStudio, OutputHistory, MailLog, BatchJobs, Settings, VerifyPage
            ├── studio/                          # MergeFieldPicker, VisualPrintLabelStudio, OfficeWebappBridge, LivePdfPreview, EmailCompanionEditor
            ├── drawers/                         # OutputPrintEmailDrawer (reusable S13-15), AuditLineageDrawer (4 tabs)
            └── mobile/                          # Ionic QuickPdfViewer, QuickMailSheet, QrVerifyScanner, MobileApprovalView
```

### 1.2. Điểm chạm tối thiểu ngoài `plugins/document-template/`

| Vị trí | Thành phần chạm tới | Lý do bắt buộc & Ràng buộc |
| :--- | :--- | :--- |
| `plugins/pom.xml` | Khai báo `<module>document-template</module>` | Biên dịch cùng hệ plugin Maven. |
| `src/backend/.../eventhub/resource/` | Thêm `PublicDocumentVerifyResource.java` (`/api/v1/public/document-verify/{token}`) | Theo mẫu `PublicFormPageResource` + `PluginPublicRateLimiter`; chuyển tiếp vào plugin kiểm chứng HMAC, không chứa logic nghiệp vụ tài liệu tại Core. |
| `src/frontend/shared/` | Đăng ký slot chuẩn `core.document.print-actions` trong `PluginHost` nếu chưa có hằng tên slot; tái dùng `app-table`, `app-drawer`, `ContextMenuService` | Không đưa logic in ấn/email vào Core Shared; chỉ định nghĩa tên slot dùng chung. |
| `docker-compose.yml` | Thêm service `gotenberg` (`image: gotenberg/gotenberg:8`, `profiles: ["full", "doc-render"]`, RAM limit `512M`) & mount `./plugins/document-template/migrations` vào `backend-dev` | Giữ `npm run infra` mặc định chỉ chạy `postgres-primary` + `redis` (`AGENTS.md` #8). |
| `deployments/k8s/` | Deployment/Service manifest cho `document-template` & sidecar/deployment `gotenberg` trong overlay | Tuân thủ bộ tài liệu deployment. |

---

## 2. Đặc tả `plugin.json` (Manifest v2.0)

| Thuộc tính | Giá trị thiết kế |
| :--- | :--- |
| `schema_version` / `id` / `version` | `"2.0"` / `"document-template"` / `"1.0.0"` |
| `dependencies` | `[{"key": "org-structure", "min_version": "1.1.0"}, {"key": "catalog", "min_version": "1.0.0"}, {"key": "form", "min_version": "1.0.8"}, {"key": "workflow", "min_version": "1.0.13"}]` *(tùy chọn runtime: `employee`, `office-webapp`, `in-app-notification`)* |
| `migration_policy` / `rollback_strategy` | `"COMPATIBLE"` / `"SNAPSHOT_RESTORE"` |
| `public_access` | `true` *(chỉ cho phép truy vấn công khai `GET /api/v1/public/document-verify/{token}` qua Core Rate Limiter và `signed-documents` HMAC TTL)* |
| **Permissions (12 quyền)** | `doctpl:template:read`, `doctpl:template:manage`, `doctpl:template:approve`, `doctpl:output:preview`, `doctpl:output:export`, `doctpl:output:print`, `doctpl:output:reprint_override`, `doctpl:email:send`, `doctpl:email:resend`, `doctpl:batch:run`, `doctpl:audit:read`, `doctpl:settings:manage` |
| `platforms.desktop.features` | Đầy đủ 12 quyền trên + Studio Dual-Mode, Batch PDF/ZIP, Audit 4 tầng |
| `platforms.mobile.features` | `doctpl:template:read`, `doctpl:output:preview`, `doctpl:email:send`, `doctpl:template:approve`, `doctpl:output:reprint_override` |
| `event_publications` | `doctpl.template.published`, `doctpl.output.issued`, `doctpl.batch.completed`, `doctpl.email.sent`, `doctpl.email.failed` |
| `event_subscriptions` | `workflow.instance.completed` (Auto-Mail & đồng bộ trạng thái duyệt mẫu/ngoại lệ in lại), `org-structure.branch.updated`, `form.definition.published` |
| `kafka_events.publishes` / `subscribes` | `openerp.doctpl.batch.requested` / `openerp.doctpl.batch.requested` *(khi `kafka-enabled=true`)* |
| `ui_manifest.screens` | Route `/apps/document-template` (`tag_name: "op-document-template-app"`, `entry: "/plugins-runtime/document-template/main.js"`, `platforms: ["desktop", "mobile"]`), Nested Routes `/studio/:id`, `/outputs`, `/emails`, `/batch-jobs`, `/settings`, và Public Route `/document-template/verify/:token` |
| `ui_manifest.contributions` | 1. Slot `core.document.print-actions` (`tag_name: "op-doctpl-output-drawer"`, `platforms: ["desktop", "mobile"]`)<br>2. Slot `core.settings.system.tabs` (`id: "doctpl-settings"`, `permission: "doctpl:settings:manage"`, `platforms: ["desktop"]`) |
| `entities` & `queries` | Đăng ký 13 entity (phạm vi `TENANT`) tại [DES-DB-S16-001](../db/01_DES-DB-S16-001_document_template_schema.md) và danh sách READ/WRITE named queries cho `PluginDataServiceGrpc` |

---

## 3. Sáu luồng xử lý chuẩn (Sequence Diagrams)

### 3.1. Luồng 1 — Thiết kế mẫu `.docx`/`.xlsx` tích hợp `plugins/office-webapp` & Live Preview (`AC-03`, `AC-04`)

```mermaid
sequenceDiagram
    actor Designer
    participant Studio as DualModeStudio (S16 UI)
    participant Office as op-office-webapp-app (S12)
    participant GW as Core Gateway
    participant BE as DocumentTemplate BE
    participant gRPC as PluginDataServiceGrpc

    Designer->>Studio: Mo /apps/document-template/studio/:id
    Studio->>GW: GET /templates/:id + GET /merge-fields?entityType=...&formId=...
    GW->>BE: Xac thuc JWT + tenant_id
    BE->>gRPC: Doc Entity Registry + form.version.list + workflow metadata
    gRPC-->>BE: MergeFieldTree (Core + 32 Form Fields + GRID + Workflow)
    BE-->>Studio: TemplateDetail + MergeFieldTree
    alt Che do File Office (.docx/.xlsx)
        Studio->>Office: Mount Web Component cung file blob tu Signed URL
        Designer->>Studio: Click bien {{doc.code}} hoac {{#each custom.fields.grid}}
        Studio->>Office: Dispatch DOM event doctpl:insert-tag
        Designer->>Studio: Bam Luu Phien ban nhap (Save Draft)
        Office-->>Studio: Emit bytes OOXML qua doctpl:content-exported
        Studio->>BE: PUT /templates/:id/draft-content (multipart .docx/.xlsx)
        BE->>BE: DocxRunCoalescer + TemplateTagValidator
        BE-->>Studio: ValidationResult (valid / danh sach tag loi)
    end
    Designer->>Studio: Bam Live Preview (chon 1 record_id that)
    Studio->>BE: POST /templates/:id/preview { record_id }
    BE-->>Studio: Stream PDF Preview (toi sang bien loi neu co)
```

### 3.2. Luồng 2 — Kết xuất, đóng Watermark, Atomic Copy #N, QR Verify & Lưu vết 4 tầng (`AC-06`..`AC-10`, `AC-21`)

```mermaid
sequenceDiagram
    actor User
    participant Drawer as op-doctpl-output-drawer
    participant BE as DocumentTemplate BE
    participant gRPC as PluginDataServiceGrpc
    participant Render as DualRenderEngine (Gotenberg/POI)
    participant Store as MinIO / LocalBlob
    participant DB as PostgreSQL (tenant schema)

    User->>Drawer: Mo tu chung tu S13/14/15 -> Nhap Form Tham so (plugins/form)
    User->>Drawer: Bam In hoac Xuat PDF/DOCX/XLSX
    Drawer->>BE: POST /outputs/render { entity_type, record_id, format, action_mode, runtime_params }
    BE->>DB: Phan giai 3 tang (Branch -> Tenant -> System) + Redis cache
    BE->>gRPC: Nap UnifiedMergeContext (pageThrough: org + doc + form_version + workflow)
    alt Chung tu chua APPROVED va muon xuat DOCX/XLSX khoa
        BE-->>Drawer: 403 DOCTPL_DRAFT_EXPORT_BLOCKED
    else Hop le
        alt action_mode == PRINT va track_reprint_copy == true
            BE->>DB: Atomic INSERT ON CONFLICT plg_doctpl_print_counters -> copy_number
        end
        BE->>BE: Tinh source_fingerprint_sha256 + sinh QR Verify token (HMAC)
        BE->>Render: Tron OOXML / HTML Paged Media + Watermark + Compress Images -> bytes
        Render-->>BE: Output bytes + pageCount
        BE->>Store: Put object <tenantId>/document-template/outputs/... -> sha256_hash
        BE->>DB: INSERT plg_doctpl_output_snapshots + plg_doctpl_distribution_ledger
        BE-->>Drawer: 201 OutputSnapshotDto + Signed Download URL (TTL 5m)
    end
```

### 3.3. Luồng 3 — Quét QR Verify xác thực bản giấy (`AC-10`, `EC-10`)

```mermaid
sequenceDiagram
    actor Verifier as Thu kho / Kiem toan / Khach hang
    participant App as Mobile Scanner / Public Web
    participant Core as Core PublicDocumentVerifyResource
    participant BE as DocumentTemplate BE
    participant DB as PostgreSQL
    participant gRPC as PluginDataServiceGrpc

    Verifier->>App: Quet ma QR tren ban giay (token dtv1...)
    App->>Core: GET /api/v1/public/document-verify/{token}
    Core->>Core: PluginPublicRateLimiter check IP/Token
    Core->>BE: Forward kem service token + tenant_id giai ma tu token
    BE->>BE: Kiem tra HMAC-SHA256 & tra qr_verify_token_hash
    BE->>DB: Doc plg_doctpl_output_snapshots & plg_doctpl_output_revocations
    BE->>gRPC: Doc trang thai & cac truong loi hien tai cua source_record_id
    BE->>BE: So sanh source_fingerprint_sha256 hien tai vs luc in
    BE-->>App: SingleResponse QrVerifyResultDto (VALID | STALE_MODIFIED | SOURCE_CANCELLED | REVOKED)
```

### 3.4. Luồng 4 — Trộn & Gửi Email (Thủ công & Tự động từ Workflow Event) (`AC-11`, `EC-07`)

```mermaid
sequenceDiagram
    participant WF as plugins/workflow
    participant Hub as Core Event Hub
    participant BE as DocumentTemplate BE
    participant Mail as SMTP / Mailpit
    participant Noti as in-app-notification

    WF->>Hub: Publish workflow.instance.completed (outcome=APPROVED, source_ref)
    Hub->>BE: POST /api/v1/internal/events
    BE->>BE: Kiem tra Auto-Mail Binding + Idempotency (wf:instanceId)
    BE->>BE: Render PDF ban chinh thuc -> Luu MinIO + Snapshot
    BE->>Mail: Gui Email HTML + File dinh kem (To, CC)
    alt SMTP OK
        BE->>BE: Update plg_doctpl_email_logs = SENT + ghi Distribution Ledger
    else SMTP / Bounce Loi (EC-07)
        BE->>BE: Update plg_doctpl_email_logs = FAILED/BOUNCED (khong rollback chung tu)
        BE->>Hub: Publish doctpl.email.failed -> in-app-notification canh bao nguoi tao
    end
```

### 3.5. Luồng 5 — Batch Print (`Merged PDF` + `Duplex Padding`) & `Bulk ZIP` (`AC-12`, `EC-05`)

```mermaid
sequenceDiagram
    actor User
    participant Table as Shared Sticky Table (S13/14/15)
    participant BE as DocumentTemplate BE
    participant Queue as Kafka / DB Fallback Worker
    participant Store as MinIO (TTL 24h)
    participant Hub as Core Event Hub -> in-app-notification

    User->>Table: Tick chon N dong -> Context Menu -> In gop / Tai ZIP
    Table->>BE: POST /batch-jobs { job_type, entity_type, record_ids[], duplex_padding }
    alt N > 500
        BE-->>Table: 400 DOCTPL_BATCH_LIMIT_EXCEEDED
    else N <= 20 (Sync)
        BE->>BE: Render tung phieu + PDFBox merge (+ trang trang neu duplex_padding) / Zip
        BE->>Store: Luu ket qua -> Signed URL
        BE-->>Table: 200 COMPLETED + download_url
    else 21 <= N <= 500 (Async)
        BE->>BE: INSERT plg_doctpl_batch_jobs (QUEUED)
        BE->>Queue: Day message openerp.doctpl.batch.requested
        BE-->>Table: 202 Accepted { job_id }
        Queue->>BE: Worker xu ly tung phieu, cap nhat progress_count
        BE->>Store: Luu file tong hop (TTL 24h)
        BE->>Hub: Publish doctpl.batch.completed -> chuong thong bao kem link tai
    end
```

### 3.6. Luồng 6 — Phê duyệt `Maker-Checker` (`SoD`) & Ngoại lệ in lại Bản gốc (`AC-21`)

```mermaid
sequenceDiagram
    actor Maker as Designer / Nhan vien
    actor Checker as Phap che / Ke toan truong
    participant BE as DocumentTemplate BE
    participant WF as InternalWorkflowProxy (/api/v1/internal/workflow)

    Maker->>BE: POST /templates/:id/submit-approval (hoac POST /outputs/reprint-override)
    BE->>BE: Ghi plg_doctpl_approval_logs (SUBMIT) + Template Diff
    BE->>WF: Mo WorkflowInstance (definition_key = doctpl_publish | doctpl_reprint_override)
    Checker->>BE: POST /approvals/:id/decide { action: APPROVE, comment }
    alt Checker == Maker
        BE-->>Checker: 403 DOCTPL_SOD_VIOLATION
    else Checker != Maker
        BE->>WF: Forward action APPROVE
        BE->>BE: Publish version (khoa bat bien) hoac cap 1 luot Reprint Override + Audit Log
    end
```

---

## 4. Hợp đồng tích hợp cho các Consumer (`Sprint 13`, `Sprint 14`, `Sprint 15`)

Để Sprint 13 (`inventory`), Sprint 14 (`crm`), Sprint 15 (`purchasing`) sử dụng ngay Sprint 16 mà không tự viết logic in hay gửi mail:

1. **Tích hợp Backend (Zero Cross-REST)**:
   - Plugin tiêu thụ khai báo query `READ` trong `plugin.json` (VD: `inventory.gr.get`, `inventory.gr.lines.list`) và cấu hình dòng trong `plg_doctpl_data_sources` (hoặc đăng ký lúc startup).
   - Mọi query danh sách dòng chi tiết phải hỗ trợ tham số `page`, `size` để `document-template` duyệt đủ 100% qua `GrpcPageThroughHelper`.
   - Đối với **Auto-Mail sau duyệt**: Plugin tiêu thụ chỉ cần gắn quy trình duyệt qua `plugins/workflow` kèm `source_ref = { plugin_key, entity_type, record_id, branch_id }`; khi `workflow` phát `workflow.instance.completed`, `document-template` tự động xử lý tiếp.
2. **Tích hợp Frontend (`<op-doctpl-output-drawer>`)**:
   - Màn hình chi tiết chứng từ hoặc Context Menu của `@shared/table` tại S13/S14/S15 nhúng slot `core.document.print-actions` hoặc cập nhật URL Query Params:
     `?drawer=doc-output&entityType=purchasing.PurchaseOrder&recordId=<uuid>&branchId=<uuid>`
   - Danh sách nhiều dòng dùng nút Batch trên Toolbar/Context Menu truyền `{ entityType, recordIds[] }` sang `POST /api/v1/plugins/runtime/document-template/batch-jobs`.

---

## 5. Lịch sử phiên bản

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-11-27 | Hoàn thiện thiết kế kiến trúc module, manifest v2.0, 6 sequence diagrams và Consumer Contract S13–S15 | Solution Architect |
