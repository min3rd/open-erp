# [DES-ARCH-S16-001] Thiết Kế Kiến Trúc, Thành Phần & Luồng Xử Lý: Plugin `document-template`

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | DES-ARCH-S16-001 / Thiết kế kiến trúc / Sprint 16 |
| Trạng thái / phiên bản / cập nhật | Design Ready — Pending Owner Approval (Self-reviewed; `DR-S16-04/07/08` đã đóng ở mức tài liệu, chờ review độc lập) / 0.4 / 2026-12-05 |
| Owner / reviewer | Solution Architect / Self-reviewed (chờ Chủ dự án duyệt) |
| Đầu vào | [SOL-S16-001](../../05_solutions/01_SOL-S16-001_document_template_architecture.md) 0.2, [ADR-S16-001](../../05_solutions/02_ADR-S16-001_dual_render_engine_and_vietnamese_pdf.md)–[ADR-S16-004](../../05_solutions/05_ADR-S16-004_async_batch_kafka_and_mail_merge_outbox.md) 0.2, [CONF-S16-001](../../04_confirmation/01_CONF-S16-001_sprint_16_scope_and_ac.md) 1.1, [OPENQ-S16-001](../../04_confirmation/02_OPENQ-S16-001_pre_solution_gap_analysis.md) 1.0 |
| Đọc trước / đọc tiếp | [SOL-S16-001](../../05_solutions/01_SOL-S16-001_document_template_architecture.md) / [DES-DB-S16-001](../db/01_DES-DB-S16-001_document_template_schema.md) |

---

## 1. Mục đích và cấu trúc module trong Repo

Tài liệu đặc tả cấu trúc vật lý của `plugins/document-template/`, manifest `plugin.json` v2.0, các điểm chạm tối thiểu ở Core/Infra, 6 Sequence Diagrams chuẩn hóa theo 14 quyết định tại [OPENQ-S16-001](../../04_confirmation/02_OPENQ-S16-001_pre_solution_gap_analysis.md) 1.0 và Hợp đồng tích hợp cho các Consumer (`inventory` S13, `crm` S14, `purchasing` S15).

### 1.1. Cấu trúc thư mục dự kiến

```
plugins/document-template/
├── plugin.json                                  # Manifest schema_version 2.0 (id: document-template)
├── pom.xml                                      # Parent plugins-parent (Quarkus 3.15.1, Java 21, POI 5.5.1, PDFBox, ZXing)
├── deploy/Dockerfile                            # Multi-stage container image cho plugin runtime
├── migrations/
│   ├── V1.0.0__document_template_schema.sql     # 16 bảng + RLS + Append-only trigger
│   └── V1.0.1__system_seeded_templates.sql      # 2 System Seeded Templates (employee, form)
├── src/main/
│   ├── resources/
│   │   ├── application.properties               # @ConfigProperty defaults (MinIO, Verify HMAC, Crypto, Batch)
│   │   └── fonts/                               # LiberationSerif, LiberationSans, Roboto, Inter (.ttf)
│   └── java/com/vn9melody/openerp/plugins/doctpl/
│       ├── api/                                 # DocumentTemplateErrorCode, DocumentTemplateResponseKey
│       ├── enums/                               # 23 Java Enums đồng bộ 1-1 TypeScript
│       ├── dto/                                 # Java record Request/Response DTOs (cấm Map<String, Object>)
│       ├── model/                               # Manifest entities (16) — đăng ký qua plugin.json, không annotation
│       ├── resource/                            # REST Resources: Templates, Merge, Render, Verify, Mail, Webhook, Batch, Audit, Settings, Internal
│       ├── layout/                              # In-House PdfLayoutEngine (Q-S16-15, Q-S16-22):
│       │   ├── PdfLayoutEngine.java             # Interface tách rời implementation khỏi API/DB
│       │   ├── DocLayoutAst.java                # Intermediate model (PageSpec, Band, Table, KeepTogether, Image)
│       │   ├── DocxLayoutMapper.java            # Map OOXML DOCX -> DocLayoutAst
│       │   ├── XlsxLayoutMapper.java            # Map OOXML XLSX PrintArea -> DocLayoutAst
│       │   ├── VisualDslLayoutMapper.java       # Map visual_layout JSONB -> DocLayoutAst
│       │   ├── InHousePdfLayoutEngine.java      # TTF metrics, VN word-wrap, pagination, thead repeat, Trang X/Y
│       │   └── PdfBoxStreamWriter.java          # Ghi PDF stream (Apache PDFBox), TTF subset + ToUnicode + Watermark
│       └── service/
│           ├── TemplateRegistryService.java     # CRUD, 3-Tier Resolver, Redis cache, Clone Override
│           ├── OfficeDelegationService.java     # Ủy thác lưu trữ S12 (OfficeDocument + ?docId= + Sync bytes)
│           ├── UnifiedMergeContextService.java  # GrpcPageThroughHelper + org/doc/form/workflow/params
│           ├── DocxOoxmlEngine.java             # POI + DocxRunCoalescer + TagValidator + ImageResizer
│           ├── XlsxOoxmlEngine.java             # POI + XlsxRowShifter + FormulaExpander
│           ├── VietnameseFormatterService.java  # num2words_vi/en, formatCurrency, VietQR, ZXing Barcode/QR
│           ├── PaperSecurityService.java        # Watermark, Atomic PrintCounter (print_count), Reprint Override, QR Verify HMAC
│           ├── TenantPolicyService.java         # Chính sách SoD theo Tenant (< 2 approvers guard + Audit)
│           ├── MailMergeService.java            # Encrypted SMTP / Provider API, Manual & Workflow Auto Outbox, Resend
│           ├── MailWebhookService.java          # Xác thực chữ ký & xử lý DELIVERED / BOUNCED / COMPLAINT
│           ├── BatchExportService.java          # PDFBox Merged PDF + Duplex Padding, ZIP, Kafka + DB FOR UPDATE SKIP LOCKED
│           └── AuditLineageService.java         # 4-Layer Immutable Audit & JSON/Blob Diff
│       └── storage/
│           └── DocTplBlobStore.java             # MinIO S3 SigV4 + local fallback + Signed URL HMAC passthrough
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
            ├── studio/                          # MergeFieldPicker (Copy Tag), VisualPrintLabelStudio, OfficeDelegationHost (?docId=), LivePdfPreview, EmailCompanionEditor
            ├── drawers/                         # OutputPrintEmailDrawer (reusable S13-15), AuditLineageDrawer (4 tabs)
            └── mobile/                          # Ionic QuickPdfViewer, QuickMailSheet, QrVerifyScanner, MobileApprovalView
```

### 1.2. Điểm chạm tối thiểu ngoài `plugins/document-template/`

| Vị trí | Thành phần chạm tới | Lý do bắt buộc & Ràng buộc |
| :--- | :--- | :--- |
| `plugins/pom.xml` | Khai báo `<module>document-template</module>` | Biên dịch cùng hệ plugin Maven. |
| `src/backend/.../migrations/` | Thêm migration Core `V9.1.0__document_template_slot.sql` | Đăng ký slot `core.document.print-actions` (`F-02` — hiện `V9.0.2` chưa có slot này). |
| `src/backend/.../eventhub/resource/` | 1. `PublicDocumentVerifyResource.java` (`/api/v1/public/document-verify/{token}`)<br>2. `PublicDocumentMailWebhookResource.java` (`/api/v1/public/document-mail-webhooks/{channelToken}`) | Theo mẫu `PublicFormPageResource` + `PluginPublicRateLimiter`; chuyển tiếp vào plugin kiểm chứng HMAC QR hoặc chữ ký Email Provider Webhook (`Q-S16-26`), không chứa logic nghiệp vụ tại Core. |
| `src/backend/.../office/` | `InternalOfficeDelegationProxyResource.java` (`/api/v1/internal/office-delegation/**`) | Adapter service-to-service duy nhất tới S12 `OfficeDocumentResource` (`AGENTS.md` #24). Xác thực `X-Plugin-Service-Token` + `X-Plugin-Key=document-template` + tenant; giới hạn `.docx/.xlsx` ≤ 25 MB; map lỗi S12 sang `DOCTPL_OFFICE_*`. Không chứa logic template. |
| `src/backend/.../files/` | `InternalPluginFileProxyResource.java` (`/api/v1/internal/plugin-files/{pluginKey}/{fileId}`) | Cấp bytes ảnh/chữ ký `IMAGE_UPLOAD`/`SIGNATURE` từ `plugins/form` (và consumer tương lai) mà không mở bucket/REST chéo. Xác thực service token + tenant + quyền `form:response:read`; chỉ trả file thuộc record/tenant đã xác thực; giới hạn 10 MB/file, `Content-Type` allowlist, checksum trả kèm; audit mỗi lần đọc. |
| `plugins/document-template/src/main/java/.../service/` | `OfficeDelegationService.java` | Chỉ gọi proxy nội bộ; không gọi REST S12 trực tiếp. Chịu trách nhiệm idempotency `office-session`, kiểm tra version conflict và fallback `DIRECT_UPLOAD_ONLY`. |
| `src/frontend/shared/` | Hằng tên slot `core.document.print-actions` trong `PluginHost` nếu cần; tái dùng `app-table`, `app-drawer`, `ContextMenuService` | Không đưa logic in ấn/email vào Core Shared. |
| `docker-compose.yml` | Mount `./plugins/document-template/migrations` vào `backend-dev` | **Không thêm Gotenberg** (`Q-S16-15`); `npm run infra` giữ tối giản PostgreSQL + Redis (`storage`/`mail`/`kafka` bật qua profile có sẵn). |
| `deployments/k8s/` | Deployment/Service manifest cho `document-template` | Không cần sidecar render ngoài. |

---

## 2. Đặc tả `plugin.json` (Manifest v2.0)

| Thuộc tính | Giá trị thiết kế |
| :--- | :--- |
| `schema_version` / `id` / `version` | `"2.0"` / `"document-template"` / `"1.0.0"` |
| `dependencies` | `[{"key": "org-structure", "min_version": "1.1.0"}, {"key": "catalog", "min_version": "1.0.0"}, {"key": "form", "min_version": "1.0.8"}, {"key": "workflow", "min_version": "1.0.13"}]` *(phụ thuộc mềm runtime: `employee`, `office-webapp`, `in-app-notification`)* |
| `migration_policy` / `rollback_strategy` | `"COMPATIBLE"` / `"SNAPSHOT_RESTORE"` |
| `public_access` | `true` *(cho `/api/v1/public/document-verify/{token}`, `/api/v1/public/document-mail-webhooks/{channelToken}` và Gateway `/signed-documents/`)* |
| **Permissions (13 quyền)** | `doctpl:template:read`, `doctpl:template:manage`, `doctpl:template:approve`, `doctpl:output:preview`, `doctpl:output:export`, `doctpl:output:print`, `doctpl:output:reprint_override`, `doctpl:email:send`, `doctpl:email:resend`, `doctpl:batch:run`, `doctpl:audit:read`, `doctpl:settings:manage`, **`doctpl:sod:configure`** |
| `platforms.desktop.features` | Đầy đủ 13 quyền trên + Studio Dual-Mode, Batch PDF/ZIP, Audit 4 tầng, Mail Webhook & Tenant `SoD` Settings |
| `platforms.mobile.features` | `doctpl:template:read`, `doctpl:output:preview`, `doctpl:email:send`, `doctpl:template:approve`, `doctpl:output:reprint_override` |
| `event_publications` | `doctpl.template.published`, `doctpl.output.issued`, `doctpl.batch.completed`, `doctpl.email.sent`, `doctpl.email.failed`, `doctpl.email.bounced` |
| `event_subscriptions` | `workflow.instance.completed`, `org-structure.branch.updated`, `form.definition.published` |
| `kafka_events.publishes` / `subscribes` | `openerp.doctpl.batch.requested` / `openerp.doctpl.batch.requested` *(khi `kafka-enabled=true`)* |
| `ui_manifest.screens` | Route `/apps/document-template` (`tag_name: "op-document-template-app"`, `entry: "/plugins-runtime/document-template/main.js"`, `platforms: ["desktop", "mobile"]`), Nested Routes `/studio/:id`, `/outputs`, `/emails`, `/batch-jobs`, `/settings`, và Public Route `/document-template/verify/:token` |
| `ui_manifest.contributions` | 1. Slot `core.document.print-actions` (`tag_name: "op-doctpl-output-drawer"`, `platforms: ["desktop", "mobile"]`)<br>2. Slot `core.settings.system.tabs` (`id: "doctpl-settings"`, `permission: "doctpl:settings:manage"`, `platforms: ["desktop"]`) |
| `entities` & `queries` | Đăng ký **16 entities** (phạm vi `TENANT`) đúng danh mục tại [DES-DB-S16-001 §5.3](../db/01_DES-DB-S16-001_document_template_schema.md); mỗi entity có `name`, `table`, `storage_scope: TENANT`, `public_fields`, `relations`. **8 named queries READ** công bố cho consumer: `doctpl.template.resolve`, `doctpl.template.get`, `doctpl.template.list`, `doctpl.version.get`, `doctpl.output.get`, `doctpl.output.list`, `doctpl.datasource.get`, `doctpl.datasource.list`. Mutation chỉ qua REST nội bộ plugin; không cross-write. |
| `migrations` | `[{version:"1.0.0", file:"V1.0.0__document_template_schema.sql", checksum:"sha256:<record khi đóng gói>"}, {version:"1.0.1", file:"V1.0.1__system_seeded_templates.sql", checksum:"sha256:<record khi đóng gói>"}]`<br>Core `PluginMigrationExecutor` chạy trong schema `tenant_<id8>_document_template`; checksum do CI tính và chặn nếu lệch. |

---

## 3. Sáu luồng xử lý chuẩn (Sequence Diagrams)

### 3.1. Luồng 1 — Thiết kế mẫu `.docx`/`.xlsx` theo mô hình Ủy thác lưu trữ `office-webapp` (`Q-S16-24`, `F-01`)

> [!NOTE]
> **Sprint 12 đạt PM DoD PASS (`REV-S12-001`, 2026-12-04, SẴN SÀNG ĐÓNG): 0 bug `Critical/High/Medium` mở**, PowerPoint ngoài phạm vi đóng. `<op-office-webapp-app>` vẫn không cung cấp `@Input`/`@Output` hay API chèn tag tại con trỏ, nên Sprint 16 giữ mô hình **Ủy thác lưu trữ + Copy/Paste + Sync Draft**. Tuy nhiên S16 **không gọi REST S12 trực tiếp** và **không dùng `?docId=` làm contract nhúng**; mọi thao tác lưu trữ đi qua Core `InternalOfficeDelegationProxyResource` (xem `DES-API-S16-001` §2.1a). `editor_route` chỉ là deep-link tiện dụng; nếu proxy/S12 không khả dụng, UI chuyển `DIRECT_UPLOAD_ONLY` và Upload/Download `.docx/.xlsx` trực tiếp vẫn hoạt động độc lập.

```mermaid
sequenceDiagram
    actor Designer
    participant Studio as DualModeStudio (S16 UI)
    participant BE as DocumentTemplate BE
    participant Proxy as Core InternalOfficeDelegationProxy
    participant S12 as office-webapp OfficeDocumentResource
    participant Office as op-office-webapp-app (deep-link)

    Designer->>Studio: Mo /apps/document-template/studio/:id
    Studio->>BE: GET /templates/:id + GET /merge-fields?entityType=...&formId=...
    BE-->>Studio: TemplateDetail + MergeFieldTree (Nut Copy {{tag}})
    alt Uy thac luu tru qua Core Internal Proxy
        Designer->>Studio: Bam Mo tren Office WebApp
        Studio->>BE: POST /templates/:id/versions/:vid/office-session
        BE->>Proxy: POST /api/v1/internal/office-delegation/documents (service token)
        Proxy->>S12: POST /api/v1/plugins/runtime/office-webapp/api/v1/office/documents
        S12-->>Proxy: OfficeDocumentDto { id, current_version }
        Proxy-->>BE: OfficeDocumentDto
        BE->>Proxy: PUT .../documents/{id}/content (bytes hien tai, expected_version)
        Proxy->>S12: PUT /documents/{id}/content
        BE-->>Studio: { office_doc_id, office_doc_version, editor_route, delegation_mode }
        Studio->>Office: Mo deep-link ?docId=<office_doc_id> (tien dung, khong bat buoc)
        Designer->>Studio: Bam Copy {{doc.code}} tren Merge Field Picker
        Designer->>Office: Dan Ctrl+V va chinh sua, bam Luu tren S12
        Designer->>Studio: Bam Dong bo & Kiem tra the (Sync Draft)
        Studio->>BE: POST /templates/:id/versions/:vid/sync-from-office { office_doc_id, expected_office_version }
        BE->>Proxy: GET .../documents/{id}/content
        Proxy->>S12: GET /documents/{id}/content
        S12-->>Proxy: bytes + X-Document-Version + ETag
        BE->>BE: DocxRunCoalescer + TemplateTagValidator -> luu MinIO
        BE-->>Studio: TemplateUploadResultDto (changed, sha256, validation_errors)
    else Proxy/S12 unavailable hoac Designer chon file truc tiep
        BE-->>Studio: 503 DOCTPL_OFFICE_DELEGATION_UNAVAILABLE
        Studio->>Studio: Chuyen DIRECT_UPLOAD_ONLY, hien tooltip i18n
        Designer->>Studio: Upload .docx/.xlsx -> POST /upload-office -> Validate
    end
```

### 3.2. Luồng 2 — Kết xuất In-House PDF/OOXML, Watermark, Atomic `print_count`, QR Verify & Audit (`AC-06`..`AC-10`)

```mermaid
sequenceDiagram
    actor User
    participant Drawer as op-doctpl-output-drawer
    participant BE as DocumentTemplate BE
    participant gRPC as PluginDataServiceGrpc
    participant Engine as InHousePdfLayoutEngine / POI
    participant Store as MinIO / LocalBlob
    participant DB as PostgreSQL (tenant schema)

    User->>Drawer: Mo tu chung tu -> Nhap Form Tham so (plugins/form)
    User->>Drawer: Bam In (PRINT) hoac Xuat (EXPORT)
    Drawer->>BE: POST /outputs/render { entity_type, record_id, format, action_mode, runtime_params }
    BE->>DB: Phan giai 3 tang (Branch -> Tenant -> System) + Redis cache
    BE->>gRPC: Nap UnifiedMergeContext (pageThrough: org + doc + form_version + workflow)
    alt Chung tu chua APPROVED va muon xuat DOCX/XLSX khoa
        BE-->>Drawer: 403 DOCTPL_DRAFT_EXPORT_BLOCKED
    else Hop le
        alt action_mode == PRINT va track_reprint_copy == true
            BE->>DB: Atomic INSERT ON CONFLICT plg_doctpl_print_counters (print_count) -> copy_number
        end
        BE->>BE: Tinh source_fingerprint_sha256 + sinh QR Verify token (40B+16B HMAC)
        BE->>Engine: POI Merge + DocLayoutAst + InHousePdfLayoutEngine + PDFBox + Watermark
        Engine-->>BE: Output bytes + pageCount
        BE->>Store: Put object <tenantId>/document-template/outputs/... -> sha256_hash
        BE->>DB: INSERT plg_doctpl_output_snapshots + plg_doctpl_distribution_ledger
        BE-->>Drawer: 201 OutputSnapshotDto + Signed URL (Core HMAC passthrough /signed-documents)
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

### 3.4. Luồng 4 — Trộn & Gửi Email (Thủ công, Workflow Auto & Provider Webhook `BOUNCED`) (`AC-11`, `Q-S16-26`)

```mermaid
sequenceDiagram
    participant WF as plugins/workflow
    participant Hub as Core Event Hub
    participant BE as DocumentTemplate BE
    participant Mail as Mail Provider / SMTP
    participant CoreWH as Core PublicDocumentMailWebhookResource
    participant Noti as in-app-notification

    WF->>Hub: Publish workflow.instance.completed (outcome=APPROVED, source_ref)
    Hub->>BE: POST /api/v1/internal/events
    BE->>BE: Kiem tra Auto-Mail Binding + Idempotency (wf:instanceId)
    BE->>BE: Render PDF ban chinh thuc -> Luu MinIO + Snapshot
    BE->>Mail: Gui Email qua kenh 3 tang (Provider API hoac SMTP)
    alt Gui thanh cong toi gateway/SMTP
        BE->>BE: Update plg_doctpl_email_logs = SENT + provider_message_id
    else Loi ket noi / 5xx tuc thoi
        BE->>BE: Update plg_doctpl_email_logs = FAILED
        BE->>Hub: Publish doctpl.email.failed -> in-app-notification
    end
    opt Kenh co Email Provider Webhook (SendGrid/SES/Mailgun/Postmark)
        Mail->>CoreWH: POST /api/v1/public/document-mail-webhooks/{channelToken}
        CoreWH->>BE: Forward raw payload + signature headers
        BE->>BE: Verify webhook_secret_enc + chong replay
        alt Event DELIVERED
            BE->>BE: Update status = DELIVERED + delivered_at
        else Event BOUNCED / COMPLAINT
            BE->>BE: Update status = BOUNCED/COMPLAINT + bounce_reason
            BE->>Hub: Publish doctpl.email.bounced -> in-app-notification bao nguoi gui
        end
    end
```

### 3.5. Luồng 5 — Batch Print (`Merged PDF` + `Duplex Padding`) & `Bulk ZIP` (`AC-12`, `Q-S16-16`)

```mermaid
sequenceDiagram
    actor User
    participant Table as Shared Sticky Table
    participant BE as DocumentTemplate BE
    participant Queue as Kafka / DB SKIP LOCKED Worker
    participant Store as MinIO (TTL 24h)
    participant Hub as Core Event Hub -> in-app-notification

    User->>Table: Tick chon N dong -> Context Menu -> In gop / Tai ZIP
    Table->>BE: POST /batch-jobs { job_type, entity_type, record_ids[], duplex_padding }
    alt N > 500
        BE-->>Table: 422 DOCTPL_BATCH_LIMIT_EXCEEDED
    else N <= 20 (Sync)
        BE->>BE: Render tung phieu + PDFBox merge (+ trang trang neu duplex_padding) / Zip
        BE->>Store: Luu ket qua -> Signed URL (HMAC passthrough)
        BE-->>Table: 201 COMPLETED + signed_download_url
    else 21 <= N <= 500 (Async)
        BE->>BE: INSERT plg_doctpl_batch_jobs (QUEUED)
        BE->>Queue: Kafka openerp.doctpl.batch.requested (hoac DB Scheduler poll)
        BE-->>Table: 202 Accepted { job_id }
        Queue->>BE: Worker xu ly tung phieu, cap nhat processed_count
        BE->>Store: Luu file tong hop (TTL 24h)
        BE->>Hub: Publish doctpl.batch.completed -> chuong thong bao kem link tai
    end
```

### 3.6. Luồng 6 — Phê duyệt `SoD` theo Chính sách Tenant & Ngoại lệ Bản gốc (`AC-21`, `Q-S16-21`)

```mermaid
sequenceDiagram
    actor Maker as Designer / Nhan vien
    actor Checker as Phap che / Ke toan truong
    participant BE as DocumentTemplate BE
    participant WF as InternalWorkflowProxy (/api/v1/internal/workflow)

    Maker->>BE: POST /templates/:id/versions/:vid/submit (hoac /outputs/reprint-override)
    BE->>BE: Ghi plg_doctpl_approval_logs (SUBMIT) + Template Diff
    BE->>WF: Mo WorkflowInstance
    Checker->>BE: POST /approvals/:type/:id/decide { decision: APPROVE, comment }
    BE->>BE: Doc plg_doctpl_tenant_policies.sod_mode
    alt sod_mode == ENFORCED va Checker == Maker
        BE-->>Checker: 403 DOCTPL_SOD_VIOLATION
    else sod_mode == RELAXED_SINGLE_APPROVER (da kiem < 2 approvers & co audit) hoac Checker != Maker
        BE->>WF: Forward action APPROVE
        BE->>BE: Publish version (khoa bat bien) hoac cap 1 luot Reprint Override + Audit Log
    end
```

---

### 3.7. Execution contract cho UnifiedMergeContext đa nguồn (`AC-03`, `AC-15`, `AC-22`)

`UnifiedMergeContextService` compile execution plan theo thứ tự binding đã Validate. Mỗi lần gọi `PluginDataServiceGrpc` phải truyền verified tenant/branch/user context; không tin `X-Tenant-Id` do caller cung cấp và chỉ gọi named query allowlist đã pin `query_version`/`schema_hash`.

**Thuật toán compile 6 pha (deterministic, không side effect):**

1. **Load & scope**: đọc `plg_doctpl_data_sources` của đúng `template_version_id`, chỉ lấy `status = VALIDATED`; sắp theo `source_key` để hash ổn định.
2. **Allowlist & schema pin**: đối chiếu `plugin_key → named_query_id → query_version` với manifest `PluginDataServiceGrpc`; tính `schema_hash` từ descriptor; lệch ⇒ `DOCTPL_DATA_SOURCE_SCHEMA_MISMATCH`/`QUERY_NOT_ALLOWED`, dừng compile.
3. **Alias & field registry**: dựng namespace `source_key.alias.field_path`; trùng alias/path ⇒ `DOCTPL_DATA_SOURCE_ALIAS_CONFLICT`; field template dùng nhưng không có trong `field_schema` ⇒ diagnostic `UNKNOWN_FIELD` (FAIL khi source bắt buộc).
4. **Join graph**: kiểm tra `join_path` chỉ tham chiếu source đã khai báo, tối đa 3 cấp, không vòng, `ONE` không join; sai ⇒ `DOCTPL_DATA_SOURCE_JOIN_INVALID`.
5. **Limits & order**: bắt buộc `MANY` có `default_sort` xác định; tính `total_row_budget = min(configured, sum(max_rows))`; timeout mỗi bước hữu hạn; vượt budget ⇒ `ROW_LIMIT_EXCEEDED`, không cắt cụt.
6. **Plan seal**: canonical JSON (sort key, bỏ `params` runtime) → `plan_hash`; trả `DataSourceExecutionPlanDto`. Preview/render/email chỉ dùng plan có cùng `plan_hash` + `as_of`; snapshot lưu cả hai.

- Nguồn `MANY` dùng `pageThrough` đến exhaustion, không fix `size = 100` và không chỉ đọc trang đầu; áp dụng giới hạn từng nguồn và tổng payload.
- Join chỉ `INNER|LEFT`, thứ tự kết quả deterministic; alias collision là lỗi compile. Nguồn bắt buộc dùng `FAIL`, nguồn tùy chọn dùng `EMPTY`; timeout/circuit-breaker/cancellation không làm lộ dữ liệu nguồn khác.
- Preview/render/email dùng cùng `as_of` và source versions; provenance manifest được ghi vào snapshot/audit. Preview không có side effect.
- Khi source bị forbidden, schema mismatch, deleted hoặc vượt row limit, trả typed diagnostic theo `source_key` và không phát hành output partial nếu policy là `FAIL`.
- **Không cache dữ liệu nguồn qua tenant**: cache descriptor/plan theo `(tenant_id, template_version_id, plan_hash)`; dữ liệu record luôn đọc trong request context và không ghiRedis/Kafka payload chứa PII.
- **Ngắt mạch theo source**: circuit-breaker key `tenant_id+plugin_key+named_query_id`; mở mạch chỉ ảnh hưởng source đó, trả `PARTIAL_FAILURE` nếu policy cho phép, không fallback sang tenant khác.

Luồng tối thiểu phải kiểm chứng 2 nguồn `ONE` + 1 nguồn `MANY`, join thiếu, alias trùng, timeout, forbidden, row-limit và cross-tenant rejection. Consumer S13–S15 chỉ cung cấp named-query/seed/descriptor manifest theo contract, không kéo các plugin đó vào scope Sprint 16.

## 4. Hợp đồng tích hợp cho các Consumer (`Sprint 13`, `Sprint 14`, `Sprint 15`)

1. **Tích hợp Backend (Zero Cross-REST)**:
   - Consumer tự khai báo query `READ` trong `plugin.json`, đăng ký nguồn vào `plg_doctpl_data_sources` và **tự đóng góp mẫu chuẩn (`System Seed`)** qua migration của chính sprint đó (`Q-S16-25`).
2. **Tích hợp Frontend (`core.document.print-actions`)**:
   - Core seed slot `core.document.print-actions` qua `V9.1.0__document_template_slot.sql` (`F-02`).
   - Sprint 13/14/15 gắn `<op-doctpl-output-drawer>` qua `PluginSlot` hoặc mở URL `?drawer=doc-output&entityType=...&recordId=...&branchId=...`; việc kiểm chứng tích hợp E2E với màn hình kho/bán/mua sẽ thực hiện tại Sprint 13–15 (`AC-13`).

---

## 5. Lịch sử phiên bản

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-11-27 | Thiết kế kiến trúc module, manifest v2.0, 6 sequence diagrams | Solution Architect |
| 0.2 | 2026-11-27 | Cập nhật theo `OPENQ-S16-001` 1.0: `InHousePdfLayoutEngine`, ủy thác lưu trữ S12 (`?docId=`), Core slot migration, `PublicDocumentMailWebhookResource`, `doctpl:sod:configure` (13 quyền, 16 entities) | Solution Architect |
| 0.3 | 2026-12-05 | Bổ sung execution contract UnifiedMergeContext đa nguồn, field/alias/join/provenance | Solution Architect |
| 0.4 | 2026-12-05 | Đóng `DR-S16-04/07/08`: adapter S12 thật qua Core Internal Proxy + fallback, S12 đạt PM DoD PASS (SẴN SÀNG ĐÓNG); danh mục 16 entity/query names; thuật toán compile execution plan 6 pha + cache/circuit-breaker | Solution Architect |
