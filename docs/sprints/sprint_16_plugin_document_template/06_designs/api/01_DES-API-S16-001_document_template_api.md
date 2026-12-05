# [DES-API-S16-001] Thiết Kế API Contract, Enums, ResponseKey & Error Codes (`plugins/document-template`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | DES-API-S16-001 / Thiết kế API Contract / Sprint 16 |
| Trạng thái / phiên bản / cập nhật | Design Ready — Pending Owner Approval (Self-reviewed; `DR-S16-02/03/04/05/08/09` đã đóng ở mức tài liệu, chờ review độc lập) / 0.4 / 2026-12-05 |
| Owner / reviewer | Solution Architect / Self-reviewed (chờ Chủ dự án duyệt) |
| Đầu vào | [DES-ARCH-S16-001](../arch/01_DES-ARCH-S16-001_components_and_flows.md) 0.4, [DES-DB-S16-001](../db/01_DES-DB-S16-001_document_template_schema.md) 0.4, [api_standards.md](../../../../../.agents/rules/api_standards.md), [CONF-S16-001](../../04_confirmation/01_CONF-S16-001_sprint_16_scope_and_ac.md) 1.1 (`AC-17`), [OPENQ-S16-001](../../04_confirmation/02_OPENQ-S16-001_pre_solution_gap_analysis.md) 1.0 |
| Đọc trước / đọc tiếp | [DES-DB-S16-001](../db/01_DES-DB-S16-001_document_template_schema.md) / [DES-UI-S16-001](../ui/01_DES-UI-S16-001_document_template_ui.md) |

---

## 1. Quy ước bất biến (`api_standards.md`)

- **Runtime Base Path**: `/api/v1/plugins/runtime/document-template` (qua Core `PluginRuntimeGatewayResource`, JWT Bearer, `tenant_id` lấy từ `TenantContext` đã xác thực — tuyệt đối không tin `tenant_id` từ client).
- **Public Routes (Core)**:
  - `GET /api/v1/public/document-verify/{token}` (rate-limited qua `PluginPublicRateLimiter`).
  - `POST /api/v1/public/document-mail-webhooks/{channelToken}` (rate-limited + xác thực chữ ký Provider Webhook theo `Q-S16-26`).
- **4 Khuôn mẫu phản hồi bắt buộc**: Single, Paginated (`0-indexed page`, `{ items, page, size, total_items, total_pages }`), List (`{ items }`), Error (`{ success: false, code, message, params, errors: [{ field, code, params }], timestamp }`).
- **Nghiêm cấm**: `Map<String, Object>` trong Service/Resource; chuỗi key JSON cứng (bắt buộc dùng `DocumentTemplateResponseKey`); trả message tiếng Việt cứng trong `errors`.

### 1.1. Hợp đồng Signed Download Passthrough (`DR-S16-02` — Closed, `Q-S16-23`)

Đây là contract **thực tế** của Core `PluginRuntimeGatewayResource` (đã kiểm chứng trong code), không phải presign MinIO:

| Hạng mục | Quy định |
| :--- | :--- |
| Route & chủ sở hữu | `GET /api/v1/plugins/runtime/document-template/signed-documents/{downloadToken}?tenant_id={tenantId}&sig={sig}&exp={epochSeconds}`. Route thuộc Core Gateway; plugin sở hữu `downloadToken` và object resolution. |
| Điều kiện passthrough | Core chỉ bỏ qua bearer gate khi method `GET`, có đủ `tenant_id`, `sig`, và path chứa `/signed-documents/`; mọi trường hợp khác đi luồng JWT + `TenantContext` thông thường. |
| Nguồn tenant | Với request signed, Core lấy `tenant_id` từ query (vì không có bearer) và truyền `X-Tenant-Id` xuống plugin; plugin **không tin** header/query nếu chữ ký không hợp lệ. Với mọi API khác, tenant luôn lấy từ `TenantContext` đã xác thực, cấm nhận `tenant_id` client gửi. |
| Canonical HMAC input | `dtv-signed-v1\n/api/v1/plugins/runtime/document-template\n{tenantId}\n{downloadToken}\n{exp}` (UTF-8, LF, không khoảng trắng thừa). `sig = base64url(HMAC-SHA256(secret, canonical))`. Secret `@ConfigProperty(name="doctpl.signed.hmac-secret")`, xoay theo mùa qua secret manager, không log. |
| TTL | Tải tức thời (snapshot download): `exp = now + 300s`. Batch result (`MERGED_PDF` / `BULK_ZIP`): `exp = now + 86400s` và phải khớp `batch_jobs.expires_at`. QR verify token **không** dùng cơ chế này; có HMAC riêng `dtv1`. |
| Ràng buộc token | `downloadToken` là opaque 128-bit base64url, ánh xạ 1-1 tới `(tenant_id, storage_key, snapshot_id hoặc batch_job_id, exp)`. Plugin kiểm tra token chưa dùng cho mục đích khác, `tenant_id` khớp bản ghi, object key nằm dưới prefix tenant, và snapshot chưa bị revoke nếu là official output. |
| Response thành công | `200`, stream bytes, `Content-Type` từ metadata đã lưu, `Content-Disposition: attachment; filename*=UTF-8''...`, `X-Content-Type-Options: nosniff`, `Cache-Control: private, no-store`. |
| Response lỗi | `401 DOCTPL_SIGNED_URL_INVALID` (sai/thiếu sig, tenant không khớp token), `410 DOCTPL_SIGNED_URL_EXPIRED` (quá `exp`), `404 DOCTPL_SNAPSHOT_NOT_FOUND` (object không tồn tại), `403 DOCTPL_OUTPUT_REVOKED` (snapshot bị thu hồi). Error body luôn theo khuôn mẫu Error JSON, không trả HTML. |
| Idempotency & audit | `GET` an toàn, không tăng `print_count`; mỗi lần tải ghi `distribution_ledger` event `DOWNLOAD` với `snapshot_id`, `actor_id` (nếu xác định được từ token issuer) và IP. Signed URL hết hạn không được tái sử dụng; client phải xin URL mới qua `POST /outputs/{snapshotId}/download-url`. |

> [!IMPORTANT]
> Không có endpoint nào khác nhận `tenant_id` từ client. `tenant_id` chỉ xuất hiện trên route signed vì bản thân nó nằm trong canonical HMAC; sửa `tenant_id` làm chữ ký vô hiệu. Đây là điều kiện đóng `DR-S16-02`.

---

## 2. Danh mục Endpoint chi tiết (9 nhóm)

### 2.1. Kho Mẫu, Phiên Bản, Kế Thừa 3 Tầng & Ủy Thác `office-webapp` (`Q-S16-24`)

| Method & Path | Quyền | Request / Query | Response Archetype & Code | Lỗi chính |
| :--- | :--- | :--- | :--- | :--- |
| `GET /templates` | `doctpl:template:read` | `module, entity_type, scope_level, branch_id, lang, status, q, sort, page, size` | Paginated `TemplateSummaryDto` / `DOCTPL_TEMPLATE_LIST_SUCCESS` | — |
| `GET /templates/resolve` | `doctpl:template:read` | `entity_type, template_code?, branch_id?, lang?` | Single `ResolvedTemplateDto` / `DOCTPL_TEMPLATE_RESOLVED_SUCCESS` | `DOCTPL_TEMPLATE_NOT_FOUND` |
| `GET /templates/{id}` | `doctpl:template:read` | `version_id?` | Single `TemplateDetailDto` / `DOCTPL_TEMPLATE_GET_SUCCESS` | `DOCTPL_TEMPLATE_NOT_FOUND` |
| `POST /templates` | `doctpl:template:manage` | `CreateTemplateRequest` | Single `TemplateDetailDto` / `DOCTPL_TEMPLATE_CREATED` | `DOCTPL_TEMPLATE_CODE_CONFLICT`, `DOCTPL_SYSTEM_SCOPE_FORBIDDEN` |
| `POST /templates/{id}/clone-override` | `doctpl:template:manage` | `{ target_scope: TENANT\|BRANCH, branch_id?, lang?, name? }` | Single `TemplateDetailDto` / `DOCTPL_TEMPLATE_CLONED` | `DOCTPL_BRANCH_REQUIRED`, `DOCTPL_TEMPLATE_CODE_CONFLICT` |
| `POST /templates/{id}/versions` | `doctpl:template:manage` | `{ based_on_version_id?, change_note? }` | Single `TemplateVersionDto` / `DOCTPL_VERSION_CREATED` | `DOCTPL_SYSTEM_TEMPLATE_IMMUTABLE` |
| `PUT /templates/{id}/versions/{versionId}` | `doctpl:template:manage` | `UpdateTemplateVersionRequest` | Single `TemplateVersionDto` / `DOCTPL_VERSION_UPDATED` | `DOCTPL_VERSION_IMMUTABLE` |
| `POST /templates/{id}/versions/{versionId}/upload-office` | `doctpl:template:manage` | Multipart `.docx` / `.xlsx` (max 15MB, magic bytes `PK`) | Single `TemplateUploadResultDto` / `DOCTPL_OFFICE_TEMPLATE_UPLOADED` | `DOCTPL_INVALID_OFFICE_FILE`, `DOCTPL_ZIP_BOMB_DETECTED` |
| `POST /templates/{id}/versions/{versionId}/office-session` | `doctpl:template:manage` | `{ office_doc_id?, expected_version?, force_recreate? }` — tạo/attach `OfficeDocument` qua Core Internal Proxy (`Q-S16-24`) | Single `OfficeDelegationSessionDto` / `DOCTPL_OFFICE_SESSION_READY` | `DOCTPL_OFFICE_DELEGATION_UNAVAILABLE`, `DOCTPL_OFFICE_SYNC_FAILED` |
| `POST /templates/{id}/versions/{versionId}/sync-from-office` | `doctpl:template:manage` | `{ office_doc_id, expected_office_version }` — kéo bytes mới qua proxy + `DocxRunCoalescer` + Validate | Single `TemplateUploadResultDto` / `DOCTPL_OFFICE_TEMPLATE_SYNCED` | `DOCTPL_OFFICE_VERSION_CONFLICT`, `DOCTPL_OFFICE_SYNC_FAILED`, `DOCTPL_INVALID_OFFICE_FILE` |
| `POST /templates/{id}/versions/{versionId}/archive` | `doctpl:template:manage` | `{ reason }` | Single `TemplateVersionDto` / `DOCTPL_VERSION_ARCHIVED` | `DOCTPL_SYSTEM_TEMPLATE_IMMUTABLE` |

### 2.1a. Hợp đồng ủy thác `office-webapp` thật (`DR-S16-04` — Closed)

**Baseline S12 đạt PM DoD PASS (2026-12-04):** Sprint 12 đạt `REV-S12-001` “SẴN SÀNG ĐÓNG”, 0 bug `Critical/High/Medium` mở; API lưu trữ thật nằm tại `plugins/office-webapp` version `1.0.0`:

| Thành phần S12 (thật) | Giá trị |
| :--- | :--- |
| Resource path | `/api/v1/office/documents` (`OfficeDocumentResource`) |
| Qua Core Gateway | `/api/v1/plugins/runtime/office-webapp/api/v1/office/documents` |
| Auth & quyền | JWT + `office:document:read` / `office:document:write` / `office:document:delete`; tenant do `TenantContext` của Gateway ép, không nhận từ body |
| Tạo tài liệu | `POST /documents` — `CreateOfficeDocumentRequest { title, original_filename, file_extension, doc_type, mime_type, size_bytes }` → `OfficeDocumentDto` |
| Ghi nội dung | `PUT /documents/{id}/content` — multipart `file` + `expected_version?` + `change_note?`; tối đa **25 MB**; trả `OfficeDocumentDto` |
| Đọc nội dung | `GET /documents/{id}/content?version={n}` — octet-stream, headers `ETag` (sha256), `X-Document-Version` |
| Metadata | `GET /documents/{id}`; `GET /documents/{id}/versions` |
| Lỗi S12 dùng để map | `OFFICE_VERSION_CONFLICT` (409), `OFFICE_FILE_TOO_LARGE` (400), `OFFICE_UNSUPPORTED_EXTENSION` / `OFFICE_DOC_EXTENSION_MISMATCH` (400), `OFFICE_INVALID_MAGIC_BYTES` (400), `OFFICE_FORBIDDEN` (403), `OFFICE_DOCUMENT_NOT_FOUND` (404) |
| Giới hạn đã biết | `<op-office-webapp-app>` không có `@Input/@Output`, không có API chèn tag tại con trỏ; chỉ mở file local hoặc `?docId=`; `?docId=` không phải contract ổn định cho S16 nên S16 chỉ dùng API lưu trữ, không nhúng editor bằng `?docId=` làm đường bắt buộc |

**Quyết định tuân thủ `AGENTS.md` #24:** `document-template` **không gọi REST S12 trực tiếp**. Core cung cấp `InternalOfficeDelegationProxyResource` (thêm trong `V9.1.0`):

| Proxy endpoint (Core) | Chuyển tiếp tới S12 | Kiểm soát |
| :--- | :--- | :--- |
| `POST /api/v1/internal/office-delegation/documents` | `POST /api/v1/plugins/runtime/office-webapp/api/v1/office/documents` | `X-Plugin-Service-Token` hợp lệ, `X-Plugin-Key = document-template`, `X-Tenant-Id` đã xác thực; chỉ cho `doc_type ∈ {WORD, EXCEL}` và `.docx/.xlsx` |
| `PUT /api/v1/internal/office-delegation/documents/{officeDocId}/content` | `PUT .../documents/{id}/content` | Multipart giới hạn 25 MB; chuyển `expected_version`; map lỗi S12 sang error code S16 |
| `GET /api/v1/internal/office-delegation/documents/{officeDocId}/content` | `GET .../documents/{id}/content` | Chỉ đọc trong tenant; trả bytes + `X-Document-Version` + `ETag` |
| `GET /api/v1/internal/office-delegation/documents/{officeDocId}` | `GET .../documents/{id}` | Metadata để phát hiện version/checksum trước khi sync |

**Hợp đồng `office-session` (idempotent):**

1. Nếu `template_version.linked_office_doc_id` đã tồn tại và proxy `GET` metadata còn sống → trả lại session hiện tại, không tạo bản ghi mới.
2. Nếu chưa có → `POST` tạo `OfficeDocument` (`title = template.name`, `original_filename = <template_code>.docx|xlsx`, `doc_type = WORD|EXCEL`, `mime_type` chuẩn) rồi `PUT content` bằng bytes hiện tại của MinIO (nếu version đã có source); lưu `linked_office_doc_id`, `linked_office_doc_version` vào `template_versions`.
3. Idempotency key: `office-session:{templateVersionId}:{sourceSha256|empty}`; gọi lặp trả cùng `office_doc_id`.
4. `OfficeDelegationSessionDto` gồm `office_doc_id`, `office_doc_version`, `editor_route` (`/apps/office?docId=<id>` — chỉ là deep-link tiện dụng, không phải contract nhúng), `delegation_mode` (`PROXY` | `DIRECT_UPLOAD_ONLY`), `adapter_status` (`AVAILABLE|UNAVAILABLE`) và `warnings[]` i18n code.
5. Khi proxy/S12 không khả dụng: trả `503 DOCTPL_OFFICE_DELEGATION_UNAVAILABLE` kèm `params.retry_after`; UI tự chuyển `DIRECT_UPLOAD_ONLY`; **không** đánh dấu version hỏng và không chặn Upload/Download trực tiếp.

**Hợp đồng `sync-from-office`:**

1. Bắt buộc `office_doc_id` khớp `linked_office_doc_id` của `template_version_id`; nếu khác trả `409 DOCTPL_OFFICE_SYNC_FAILED`.
2. `expected_office_version` bắt buộc; proxy đọc metadata/Content; nếu version hiện tại lớn hơn expected → `409 DOCTPL_OFFICE_VERSION_CONFLICT` (không tự ghi đè).
3. Tải bytes qua proxy, kiểm tra magic `PK`, giới hạn 25 MB/15 MB cấu hình, tính `sha256`; nếu trùng `source_sha256` cũ → `200` no-op `DOCTPL_OFFICE_TEMPLATE_SYNCED` với `changed=false`.
4. Chạy `DocxRunCoalescer`/`XlsxRowShifter` + `TemplateTagValidator`; lưu MinIO, cập nhật `source_storage_key`, `source_sha256`, `linked_office_doc_version`, ghi `template_diffs`.
5. Response `TemplateUploadResultDto` thêm `changed`, `source_sha256`, `validation_errors[]`, `office_doc_version`; mọi lỗi validation không xóa bản nháp hiện tại.

**Fallback & không cam kết:** S16 chỉ cam kết những gì S12 thật có — tạo/đọc/ghi bytes, metadata, version conflict, share không dùng. Không cam kết tag insertion, không cam kết nhúng editor hai chiều, không cam kết realtime sync. Đây là điều kiện đóng `DR-S16-04`.

### 2.2. Cây Biến Trộn, Validation & Live Preview

| Method & Path | Quyền | Request / Query | Response Archetype & Code | Lỗi chính |
| :--- | :--- | :--- | :--- | :--- |
| `GET /merge-fields` | `doctpl:template:read` | `entity_type, template_version_id?, form_id?, form_version?, source_key?` | Single `MergeFieldTreeDto` / `DOCTPL_MERGE_FIELDS_SUCCESS` | `DOCTPL_SOURCE_NOT_CONFIGURED` |
| `POST /templates/{id}/versions/{versionId}/validate` | `doctpl:template:manage` | `{}` | Single `TemplateValidationDto` / `DOCTPL_TEMPLATE_VALIDATED` | — |
| `POST /templates/{id}/versions/{versionId}/preview` | `doctpl:output:preview` | `{ entity_type, record_id?, sample_override?, runtime_params?, format?: PDF\|HTML }` | Binary `application/pdf` hoặc JSON Single `PreviewResultDto` / `DOCTPL_PREVIEW_READY` | `DOCTPL_TEMPLATE_SYNTAX_ERROR` |

### 2.3. Kết Xuất, In Ấn, Tải Xuống & Ngoại Lệ Bản Gốc (`Q-S16-17`, `Q-S16-23`)

| Method & Path | Quyền | Request / Query | Response Archetype & Code | Lỗi chính |
| :--- | :--- | :--- | :--- | :--- |
| `POST /outputs/render` | `doctpl:output:export` / `print` | `RenderDocumentRequest { entity_type, record_id, branch_id?, template_id?, template_code?, lang?, format, action_mode, runtime_params, idempotency_key }` *(mỗi `action_mode = PRINT` tăng `print_count`)* | Single `OutputSnapshotDto` (kèm `signed_download_url`) / `DOCTPL_OUTPUT_RENDERED` | `DOCTPL_DRAFT_EXPORT_BLOCKED`, `DOCTPL_TEMPLATE_NOT_PUBLISHED`, `DOCTPL_SOURCE_RECORD_NOT_FOUND` |
| `GET /outputs` | `doctpl:output:preview` | `entity_type?, record_id?, branch_id?, format?, action_mode?, from?, to?, page, size` | Paginated `OutputSnapshotDto` / `DOCTPL_OUTPUT_LIST_SUCCESS` | — |
| `GET /outputs/{snapshotId}` | `doctpl:output:preview` | — | Single `OutputSnapshotDto` / `DOCTPL_OUTPUT_GET_SUCCESS` | `DOCTPL_SNAPSHOT_NOT_FOUND` |
| `POST /outputs/{snapshotId}/download-url` | `doctpl:output:export` | `{ reason? }` (ghi nhận Ledger `DOWNLOAD`) | Single `SignedUrlDto` / `DOCTPL_SIGNED_URL_ISSUED` | `DOCTPL_SNAPSHOT_NOT_FOUND` |
| `GET /signed-documents/{downloadToken}` | Public Passthrough (HMAC + TTL) | `tenant_id, sig, exp` | Binary stream (`Content-Disposition`, `X-Content-Type-Options: nosniff`, `Cache-Control: private, no-store`) | `DOCTPL_SIGNED_URL_INVALID`, `DOCTPL_SIGNED_URL_EXPIRED`, `DOCTPL_SNAPSHOT_NOT_FOUND`, `DOCTPL_OUTPUT_REVOKED` |
| `POST /outputs/reprint-override` | `doctpl:output:reprint_override` | `{ entity_type, record_id, template_code, reason }` | Single `ReprintOverrideDto` / `DOCTPL_REPRINT_OVERRIDE_SUBMITTED` | `DOCTPL_REASON_TOO_SHORT` |

### 2.4. Xác Thực Bản Giấy QR Verify (`AC-10`)

| Method & Path | Quyền | Request / Query | Response Archetype & Code | Lỗi chính |
| :--- | :--- | :--- | :--- | :--- |
| `GET /api/v1/public/document-verify/{token}` *(Core)* | Public (Rate-limited) | Path `token` (`dtv1.<40B>.<16B>`) | Single `QrVerifyResultDto` / `DOCTPL_QR_VERIFY_SUCCESS` | `DOCTPL_QR_TOKEN_INVALID`, `DOCTPL_RATE_LIMITED` |
| `GET /verify/{token}` *(Authenticated)* | `doctpl:output:preview` | Path `token` | Single `QrVerifyResultDto` / `DOCTPL_QR_VERIFY_SUCCESS` | `DOCTPL_QR_TOKEN_INVALID` |
| `POST /outputs/{snapshotId}/revoke` | `doctpl:template:approve` | `{ reason }` | Single `OutputRevocationDto` / `DOCTPL_OUTPUT_REVOKED` | `DOCTPL_OUTPUT_ALREADY_REVOKED` |

### 2.5. Trộn & Gửi Email Đối Tác / Khách Hàng & Provider Webhook (`AC-11`, `Q-S16-26`)

| Method & Path | Quyền | Request / Query | Response Archetype & Code | Lỗi chính |
| :--- | :--- | :--- | :--- | :--- |
| `POST /emails/preview` | `doctpl:email:send` | `{ entity_type, record_id, template_id?, lang?, runtime_params? }` | Single `EmailDraftPreviewDto` / `DOCTPL_EMAIL_PREVIEW_READY` | — |
| `POST /emails/send` | `doctpl:email:send` | `SendEmailRequest { entity_type, record_id, template_id?, snapshot_id?, to[], cc[], bcc[], subject, body_html, extra_attachment_keys[], idempotency_key }` | Single `EmailLogDto` / `DOCTPL_EMAIL_QUEUED` | `DOCTPL_EMAIL_RECIPIENT_INVALID`, `DOCTPL_TEMPLATE_NOT_PUBLISHED` |
| `GET /emails` | `doctpl:output:preview` | `status?, trigger_mode?, entity_type?, record_id?, from?, to?, page, size` | Paginated `EmailLogDto` / `DOCTPL_EMAIL_LIST_SUCCESS` | — |
| `POST /emails/{emailLogId}/resend` | `doctpl:email:resend` | `{ to[]?, cc[]?, bcc[]?, subject?, body_html? }` | Single `EmailLogDto` / `DOCTPL_EMAIL_RESEND_QUEUED` | `DOCTPL_EMAIL_NOT_RETRYABLE` |
| `POST /api/v1/public/document-mail-webhooks/{channelToken}` *(Core)* | Public (Provider Signature + Rate-limited) | Raw JSON provider webhook (`SendGrid`/`AWS_SES`/`Mailgun`/`Postmark`) + signature headers | Single `WebhookResultDto { processed_events, duplicates, ignored, received_at }` / `DOCTPL_WEBHOOK_PROCESSED` | `DOCTPL_WEBHOOK_SIGNATURE_INVALID`, `DOCTPL_WEBHOOK_TIMESTAMP_INVALID`, `DOCTPL_CHANNEL_NOT_FOUND`, `DOCTPL_CHANNEL_DISABLED` |

### 2.5a. Hợp đồng Provider Webhook theo từng provider (`DR-S16-05` — Closed)

**Envelope & xác thực:**

| Provider | Header chữ ký | Canonical input | Timestamp / skew | Mapping event → chuẩn |
| :--- | :--- | :--- | :--- | :--- |
| `SENDGRID` | `X-Twilio-Email-Event-Webhook-Signature` (ECDSA P-256), `X-Twilio-Email-Event-Webhook-Timestamp` | `timestamp + raw_body` xác thực bằng public key của SendGrid (cấu hình trong `provider_config.public_key`) | Timestamp bắt buộc; skew ≤ `webhook_tolerance_seconds` (mặc định 300s) | `delivered` → `DELIVERED`; `bounce`/`dropped` → `BOUNCED` (hard/soft theo `bounce.type`); `spamreport` → `COMPLAINT`; `processed`/`deferred` → ghi nhận, không đổi trạng thái cuối |
| `AWS_SES` | `X-Amz-Sns-Message-Type`, `X-Amz-Sns-Message-Id`, `X-Amz-Sns-Topic-Arn`, `X-Amz-Sns-Subscription-Arn` + SNS signature trong JSON | Canonical SNS `SigningCertURL` + `Signature` theo chuẩn AWS SNS; xác minh topic ARN khớp `provider_config.topic_arn` | `Timestamp` trong message; skew ≤ tolerance; `MessageId` là dedup key | Notification `Delivery` → `DELIVERED`; `Bounce` (`Permanent`/`Transient`) → `BOUNCED`; `Complaint` → `COMPLAINT` |
| `MAILGUN` | `X-Mailgun-Signature` = HMAC-SHA256(secret, `timestamp + token`), headers `X-Mailgun-Timestamp`, `X-Mailgun-Token` | `timestamp + token` với secret trong `webhook_secret_enc`; constant-time compare | Timestamp bắt buộc; skew ≤ tolerance; `token` là dedup key | `delivered` → `DELIVERED`; `failed` (`permanent`/`temporary`) → `BOUNCED`; `complained` → `COMPLAINT` |
| `POSTMARK` | `X-Postmark-Signature` = HMAC-SHA256(secret, raw_body) | Raw body với secret `webhook_secret_enc` | Body `ReceivedAt`/`Date`; skew ≤ tolerance; `MessageID + Recipient + RecordType` là dedup key | `Delivery` → `DELIVERED`; `Bounce` (`HardBounce`/`SoftBounce`) → `BOUNCED`; `SpamComplaint` → `COMPLAINT` |

**Quy tắc xử lý chung:**

1. Core `PublicDocumentMailWebhookResource` chuyển **raw body + header gốc**; plugin không parse lại trước khi verify. `401 DOCTPL_WEBHOOK_SIGNATURE_INVALID` nếu sai; `401 DOCTPL_WEBHOOK_TIMESTAMP_INVALID` nếu thiếu/lệch skew; `404 DOCTPL_CHANNEL_NOT_FOUND`; `410 DOCTPL_CHANNEL_DISABLED`.
2. Dedup key ghi vào `distribution_ledger.provider_event_id`; unique partial index `(tenant_id, mail_channel_id, provider_event_id)`. Trùng ⇒ `200` với `duplicates += 1`, **không** cập nhật `email_logs` lần hai. Đây là replay protection bền vững qua restart.
3. `provider_event_id` canonical: SendGrid `sg_event_id`; SES `MessageId`; Mailgun `token`; Postmark `MessageID + Recipient + RecordType`.
4. Cập nhật trạng thái chỉ theo thứ tự tiến: `QUEUED → SENDING → SENT → DELIVERED`; `BOUNCED/COMPLAINT` có thể thay `SENT/DELIVERED` nhưng không quay lại trạng thái trước; `FAILED` chỉ từ lỗi gửi đồng bộ.
5. Secret rotation: dùng `webhook_secret_enc`; nếu fail, thử `webhook_secret_prev_enc` trong `webhook_tolerance_seconds` rồi từ chối; mọi rotation ghi `approval_logs` (`MAIL_CHANNEL`) và audit `provider_config` không chứa secret.
6. Response luôn JSON trong 2s; provider retry nhận `200` idempotent. Nếu xử lý nội bộ lỗi tạm thời, trả `503` kèm `Retry-After: 60` để provider retry; **không** trả `4xx` cho lỗi transient (tránh mất event).
7. Audit: mỗi event ghi `distribution_ledger` (`EMAIL_DELIVERED|EMAIL_BOUNCED|EMAIL_COMPLAINT`) với `metadata.provider`, `provider_event_id`, `occurred_at`; `EMAIL_BOUNCED/COMPLAINT` phát event `doctpl.email.bounced` tới `in-app-notification`.

**Ví dụ canonical response:**

```json
{
  "success": true,
  "code": "DOCTPL_WEBHOOK_PROCESSED",
  "message": "Webhook processed.",
  "params": { "processed_events": 1, "duplicates": 0, "ignored": 0 },
  "data": { "channel_token": "wh_7f3a…", "received_at": "2026-12-05T09:30:00Z" }
}
```

### 2.6. In Gộp & Xuất Hàng Loạt (`AC-12`, `Q-S16-16`)

| Method & Path | Quyền | Request / Query | Response Archetype & Code | Lỗi chính |
| :--- | :--- | :--- | :--- | :--- |
| `POST /batch-jobs` | `doctpl:batch:run` | `CreateBatchJobRequest { job_type, entity_type, template_code?, output_format, duplex_padding, file_name_pattern?, record_ids[], runtime_params? }` | `201` (<=20) hoặc `202` (>20) Single `BatchJobDto` / `DOCTPL_BATCH_COMPLETED` / `DOCTPL_BATCH_QUEUED` | `DOCTPL_BATCH_LIMIT_EXCEEDED`, `DOCTPL_BATCH_EMPTY` |
| `GET /batch-jobs` | `doctpl:batch:run` | `status?, job_type?, page, size` | Paginated `BatchJobDto` / `DOCTPL_BATCH_LIST_SUCCESS` | — |
| `GET /batch-jobs/{jobId}` | `doctpl:batch:run` | — | Single `BatchJobDto` / `DOCTPL_BATCH_GET_SUCCESS` | `DOCTPL_BATCH_NOT_FOUND` |

### 2.7. Phê Duyệt `SoD` & Kiểm Toán 4 Tầng (`AC-21`)

| Method & Path | Quyền | Request / Query | Response Archetype & Code | Lỗi chính |
| :--- | :--- | :--- | :--- | :--- |
| `POST /templates/{id}/versions/{versionId}/submit` | `doctpl:template:manage` | `{ comment? }` | Single `ApprovalActionDto` / `DOCTPL_APPROVAL_SUBMITTED` | `DOCTPL_TEMPLATE_SYNTAX_ERROR` |
| `POST /approvals/{targetType}/{targetId}/decide` | `doctpl:template:approve` / `reprint_override` | `{ decision: APPROVE\|REJECT, comment }` | Single `ApprovalActionDto` / `DOCTPL_APPROVAL_DECIDED` | `DOCTPL_SOD_VIOLATION`, `DOCTPL_APPROVAL_COMMENT_REQUIRED` |
| `GET /audit/lineage` | `doctpl:audit:read` | `entity_type?, record_id?, template_id?, tab?, page, size` | Paginated `AuditLineageItemDto` / `DOCTPL_AUDIT_LINEAGE_SUCCESS` | — |
| `GET /templates/{id}/diff` | `doctpl:audit:read` | `from_version_id?, to_version_id` | Single `TemplateDiffDto` / `DOCTPL_TEMPLATE_DIFF_SUCCESS` | — |

### 2.8. Kênh Email, Brand Assets, Chính Sách `SoD` Tenant, Form Tham Số & Nguồn Dữ Liệu (`Q-S16-21`, `Q-S16-26`)

| Method & Path | Quyền | Request / Query | Response Archetype & Code | Lỗi chính |
| :--- | :--- | :--- | :--- | :--- |
| `GET/POST /mail-channels` & `POST /mail-channels/{id}/submit` | `doctpl:settings:manage` | `MailChannelRequest { provider_type, host?, port?, username?, password?, api_key?, webhook_secret?, sender_name, sender_email }` *(không trả bí mật khi `GET`; trả `webhook_url` cho provider webhook)* | List / Single / `DOCTPL_MAIL_CHANNEL_SAVED` | `DOCTPL_SMTP_INVALID_CONFIG` |
| `GET/POST /brand-assets` | `doctpl:settings:manage` | Multipart PNG/SVG/JPG + `scope_level, branch_id, asset_type` | List / Single / `DOCTPL_BRAND_ASSET_UPLOADED` | `DOCTPL_INVALID_ASSET_TYPE` |
| `GET /settings/policy` | `doctpl:settings:manage` | — | Single `TenantPolicyDto { sod_mode, active_approver_count, can_relax_sod, sod_relaxed_reason, mask_public_verify }` / `DOCTPL_POLICY_GET_SUCCESS` | — |
| `PUT /settings/policy/sod` | **`doctpl:sod:configure`** | `{ sod_mode: ENFORCED\|RELAXED_SINGLE_APPROVER, reason }` *(kiểm tra `< 2` approver nếu tắt `SoD` + ghi `plg_doctpl_approval_logs`)* | Single `TenantPolicyDto` / `DOCTPL_POLICY_SOD_UPDATED` | `DOCTPL_SOD_RELAX_DENIED_MULTI_APPROVER`, `DOCTPL_REASON_TOO_SHORT` |
| `GET/PUT /runtime-param-bindings` | `doctpl:settings:manage` | `{ template_code, entity_type, scope_level, branch_id?, form_id, pinned_form_version? }` | List / Single / `DOCTPL_PARAM_BINDING_SAVED` | — |
| ~~`GET/PUT /data-sources`~~ | — | **Đã thay thế** bằng API theo `template_version` tại §2.8a: `GET /data-source-catalog` + CRUD `/templates/{id}/versions/{versionId}/data-sources/{sourceKey}` | — | Không dùng endpoint descriptor đơn nguồn toàn cục; mọi binding phải gắn `template_version_id` |

### 2.8a. Data Source Registry, Field Schema & Execution Plan (`AC-03`, `AC-15`, `AC-22`)

| Method & Path | Quyền | Request / Response DTO định kiểu | Quy tắc |
| :--- | :--- | :--- | :--- |
| `GET /data-source-catalog` | `doctpl:template:read` | Query `plugin_key?`, `entity_type?`, `source_kind?`, `q?` → Paginated `DataSourceCatalogItemDto { plugin_key, entity_type, display_name, named_query_id, query_version, schema_hash, cardinality_hint, source_kind, required_permissions[] }` | Chỉ trả named query `mode: READ` trong allowlist + Entity Registry; ẩn plugin không cài; dùng cho bước 1 của Data Source Designer |
| `GET /templates/{id}/versions/{versionId}/data-sources` | `doctpl:template:read` | Paginated `MergeDataSourceDescriptorDto` | Trả `source_key`, plugin/query/schema version, cardinality, scope, status và provenance metadata |
| `POST /templates/{id}/versions/{versionId}/data-sources` | `doctpl:template:manage` | `DataSourceBindingDto` → `201 MergeDataSourceDescriptorDto` | Tạo source mới; `source_key` unique trong version; luôn tạo ở `DRAFT` rồi Validate; idempotent theo `(versionId, source_key)` trả `409` nếu đã tồn tại |
| `GET /templates/{id}/versions/{versionId}/data-sources/{sourceKey}` | `doctpl:template:read` | Single `MergeDataSourceDescriptorDto` | 404 theo tenant nếu không thuộc version |
| `PUT /templates/{id}/versions/{versionId}/data-sources/{sourceKey}` | `doctpl:template:manage` | `DataSourceBindingDto` + `If-Match`/`row_version` | Optimistic concurrency; không ghi nếu schema/version đã stale; alias/join sai trả `422`; thành công reset `VALIDATED → DRAFT` |
| `DELETE /templates/{id}/versions/{versionId}/data-sources/{sourceKey}` | `doctpl:template:manage` | `200` `{ deleted: true }` / 404 | Chặn xóa nếu field đang được template sử dụng; trả `409 DOCTPL_DATA_SOURCE_IN_USE` kèm danh sách field |
| `POST /templates/{id}/versions/{versionId}/data-sources/validate` | `doctpl:template:manage` | `DataSourceExecutionPlanDto` | Không tạo snapshot/output; kiểm tra allowlist, quyền, join, alias collision và limits; lưu `status`/`validation_errors`/`schema_hash` của draft và trả diagnostics + `plan_hash` |
| `POST /templates/{id}/versions/{versionId}/data-sources/preview` | `doctpl:output:preview` | `DataSourcePreviewDto` | Có `sample_context`, `source_key`, field schema, row count và provenance; không phát hành snapshot |

**DTO định kiểu mạnh (Java `record`, TS interface 1-1; cấm `Map<String,Object>`):**

```java
record MergeDataSourceDescriptorDto(
    UUID id, UUID templateVersionId, String sourceKey, SourceKind sourceKind,
    String pluginKey, String entityType, String namedQueryId, int queryVersion,
    String schemaHash, Cardinality cardinality, JoinType joinType,
    List<JoinPathStepDto> joinPath, Map<String, String> fieldAliases,
    List<MergeFieldDescriptorDto> fieldSchema, List<SortSpecDto> defaultSort,
    int maxRows, int timeoutMs, boolean required, MissingPolicy onMissing,
    DataSourceStatus status, List<DiagnosticDto> validationErrors,
    ProvenancePolicyDto provenancePolicy, int rowVersion, Instant updatedAt) {}

record DataSourceBindingDto(
    String sourceKey, MergeSourceKind sourceKind, String pluginKey, String entityType,
    String namedQueryId, int queryVersion, String schemaHash,
    MergeCardinality cardinality, MergeJoinType joinType,
    List<JoinPathStepDto> joinPath, Map<String, String> fieldAliases,
    List<MergeFieldDescriptorDto> fieldSchema, List<SortSpecDto> defaultSort,
    int maxRows, int timeoutMs, boolean required, MergeMissingPolicy onMissing,
    ProvenancePolicyDto provenancePolicy, int rowVersion) {}

record JoinPathStepDto(String from, String to) {}
record SortSpecDto(String field, String direction) {}
record ProvenancePolicyDto(boolean includeRecordIds, boolean includeRowCounts,
                           List<String> fingerprintFields) {}

record MergeFieldDescriptorDto(
    String fieldId, String sourceKey, String alias, String fieldPath,
    FieldType fieldType, Cardinality cardinality, boolean nullable,
    SensitivityLevel sensitivity, String permission, String formatter,
    JsonNode formatterParamsSchema, boolean deprecated) {}

record DataSourceExecutionPlanDto(
    UUID planId, UUID templateVersionId, Instant asOf, String queryManifestVersion,
    List<DataSourcePlanStepDto> sources, int totalRowBudget, String planHash) {}

record DataSourcePlanStepDto(
    String sourceKey, SourceKind sourceKind, String pluginKey, String namedQueryId,
    int queryVersion, String schemaHash, Cardinality cardinality, JoinType joinType,
    List<JoinPathStepDto> joinPath, List<SortSpecDto> defaultSort,
    int maxRows, int timeoutMs, MissingPolicy onMissing, Map<String, String> params) {}

record DataSourcePreviewDto(
    String sourceKey, List<MergeFieldDescriptorDto> fields, int rowCount,
    List<Map<String, Object>> sampleRows, ProvenanceDto provenance,
    List<DiagnosticDto> diagnostics) {}

record DiagnosticDto(String code, String sourceKey, String fieldPath,
                     String severity, Map<String, Object> params) {}
```

`GET /merge-fields` và `/preview` trả `source_key`, alias, cardinality và `field_id` thay vì cây field không nguồn. Nguồn `MANY` dùng `pageThrough` tới hết trong `max_rows`; thứ tự deterministic theo `default_sort`; nếu `default_sort` rỗng mà `cardinality = MANY` thì Validate trả `DOCTPL_DATA_SOURCE_SORT_REQUIRED`.

**Mã lỗi/chẩn đoán bổ sung (typed):** `DOCTPL_DATA_SOURCE_NOT_FOUND`, `DOCTPL_DATA_SOURCE_SCHEMA_MISMATCH`, `DOCTPL_DATA_SOURCE_JOIN_INVALID`, `DOCTPL_DATA_SOURCE_ALIAS_CONFLICT`, `DOCTPL_DATA_SOURCE_SORT_REQUIRED`, `DOCTPL_DATA_SOURCE_FETCH_TIMEOUT`, `DOCTPL_DATA_SOURCE_ROW_LIMIT_EXCEEDED`, `DOCTPL_DATA_SOURCE_FORBIDDEN`, `DOCTPL_DATA_SOURCE_VERSION_CONFLICT`, `DOCTPL_DATA_SOURCE_QUERY_NOT_ALLOWED`, `DOCTPL_DATA_SOURCE_IN_USE`. `FAIL|EMPTY|PARTIAL_FAILURE` là trạng thái có kiểu trong `DiagnosticDto.severity`/`status`; mọi response vẫn theo bốn archetype API. Preview binary trả capability/download DTO hoặc Error envelope có metadata, không trộn binary với error JSON.

Signed capability không nhận `tenant_id` do client cung cấp: Core ký tenant/object identity trong payload canonical, kiểm tra audience/expiry/revocation và bind vào TenantContext. Bổ sung negative test cross-tenant, stale/version conflict, missing source/form version và preview no-side-effect.

**Ví dụ response lỗi multi-source (422):**

```json
{
  "success": false,
  "code": "DOCTPL_DATA_SOURCE_ROW_LIMIT_EXCEEDED",
  "message": "Data source exceeds the configured row limit.",
  "params": { "max_rows": 500 },
  "errors": [
    { "field": "lines", "code": "DOCTPL_DATA_SOURCE_ROW_LIMIT_EXCEEDED", "params": { "source_key": "lines", "row_count": 812 } },
    { "field": "approval", "code": "DOCTPL_DATA_SOURCE_SCHEMA_MISMATCH", "params": { "source_key": "approval", "expected": "c11a…09", "actual": "f00d…12" } }
  ],
  "timestamp": "2026-12-05T09:30:00Z"
}
```

### 2.9. Internal Event Hub (`POST /api/v1/internal/events`)

- Bảo vệ bằng `X-Plugin-Fanout-Token` / `X-Plugin-Service-Token` + `X-Tenant-Id`.
- Xử lý sự kiện `workflow.instance.completed`, `org-structure.branch.updated`, `form.definition.published` theo cơ chế idempotent (`200 OK`).

---

### 2.10. Danh mục DTO, HTTP Status, Validation & Idempotency (`DR-S16-03` — Closed)

### 2.10.1. Quy ước trạng thái dùng chung

| Nhóm | HTTP | Khi nào |
| :--- | :---: | :--- |
| Đọc danh sách/chi tiết | `200` | Thành công, kể cả rỗng (`items: []`). |
| Tạo resource đồng bộ | `201` | `POST /templates`, `/outputs/render`, `/emails/send` (đã queue), `/batch-jobs` (≤ 20). Kèm `Location`. |
| Tác vụ bất đồng bộ | `202` | `POST /batch-jobs` (> 20); body trả `BatchJobDto.status = QUEUED`. |
| Hành động không tạo resource | `200` | Validate, preview JSON, submit/decide, archive, revoke, resend, download-url. |
| Binary | `200` | `GET /preview?format=PDF` hoặc signed download; lỗi luôn JSON. |
| Validation sai | `400` | Thiếu field bắt buộc, sai kiểu, vượt max length, multipart sai. Body Error có `errors[]` từng field. |
| Chưa xác thực / sai chữ ký | `401` | Thiếu JWT, JWT hết hạn, webhook signature sai, signed URL sai HMAC. |
| Không có quyền / `SoD` | `403` | Thiếu permission, `SYSTEM` readonly, `DOCTPL_SOD_VIOLATION`, draft export bị chặn. |
| Không tồn tại | `404` | Template/version/snapshot/email/batch/channel/object không tồn tại **trong tenant context**. |
| Xung đột | `409` | Trùng `template_code`, version conflict, immutable, `If-Match` lệch. |
| Hết hạn / không còn hiệu lực | `410` | Signed URL quá TTL, webhook channel `INACTIVE` (`DOCTPL_CHANNEL_DISABLED`). |
| Vi phạm nghiệp vụ / giới hạn | `422` | Row limit, multi-source schema mismatch, batch limit, email không retryable, thiếu source bắt buộc. |
| Quá tải | `429` | `PluginPublicRateLimiter`; kèm `Retry-After`. |
| Lỗi hệ thống | `500` | Lỗi không mong đợi; không lộ stack/SQL. |
| Phụ thuộc không sẵn sàng | `503` | S12 proxy/MinIO/SMTP/provider down; kèm `params.retry_after`. |

**Idempotency bắt buộc:** `POST /outputs/render`, `/emails/send`, `/batch-jobs` nhận `idempotency_key` (UUID/ULID, 8–120 ký tự). Khóa theo `(tenant_id, endpoint, idempotency_key)` lưu 24h; request lặp trả đúng resource cũ với `200` và header `Idempotent-Replayed: true`, không tạo snapshot/email/job mới. `POST /office-session` idempotent theo `(template_version_id, source_sha256)`. `PUT /data-sources` và `PUT /settings/*` dùng `If-Match`/`row_version`, lệch trả `409`.

### 2.10.2. DTO theo nhóm endpoint

| Nhóm | Request DTO — bắt buộc / tùy chọn | Response DTO — field chính | Validation chính |
| :--- | :--- | :--- | :--- |
| Templates | `CreateTemplateRequest`: `template_code*`, `name*`, `module_code*`, `entity_type*`, `scope_level*`, `branch_id?`, `lang?`, `designer_mode*`, `paper_preset*`, `form_id?` | `TemplateSummaryDto`: `template_id`, `template_code`, `name`, `scope_level`, `branch_name`, `designer_mode`, `lang`, `active_version_number`, `version_status`, `updated_at`; `TemplateDetailDto` thêm `versions[]`, `resolved_from`, `capabilities[]` | `template_code` `[A-Z0-9_]{3,80}`; `BRANCH` bắt buộc `branch_id`; `SYSTEM` chỉ owner; `paper_preset` theo `designer_mode` |
| Versions | `UpdateTemplateVersionRequest`: `change_note?`, `paper_config*`, `signature_config?`, `watermark_policy*`, `email_template_config?` | `TemplateVersionDto`: `version_id`, `version_number`, `version_status`, `source_format`, `source_sha256`, `linked_office_doc_id`, `linked_office_doc_version`, `merge_fields_used[]`, `validation_errors[]`, `published_at` | Version `PUBLISHED` immutable; `paper_config` hợp lệ theo preset; upload `.docx/.xlsx` magic `PK`, ≤ 15 MB |
| Upload/S12 | Multipart `file*`, `change_note?`; session `office_doc_id?`, `expected_version?`, `force_recreate?`; sync `office_doc_id*`, `expected_office_version*` | `TemplateUploadResultDto`: `source_sha256`, `changed`, `validation_errors[]`, `office_doc_id?`, `office_doc_version?`; `OfficeDelegationSessionDto` như §2.1a | Magic bytes; zip-bomb ratio; size; version conflict 409; proxy 503 |
| Merge fields | Query: `entity_type*`, `form_id?`, `form_version?`, `source_key?` | `MergeFieldTreeDto`: `sources[]` (mỗi source có `source_key`, `plugin_key`, `cardinality`, `fields[]`), `formatters[]`, `diagnostics[]` | `form_version` tồn tại; source thuộc tenant; field `field_id` unique |
| Validate | `{}` | `TemplateValidationDto`: `valid`, `unresolved_tags[]`, `unused_fields[]`, `source_diagnostics[]`, `validated_at`, `schema_hash` | Không tạo snapshot; lưu validation result của draft; pin query/schema version |
| Preview | `entity_type*`, `record_id?`, `sample_override?`, `runtime_params?`, `format?` (`PDF` / `HTML`), `sources?` | Binary PDF/HTML hoặc `PreviewResultDto`: `preview_token`, `format`, `page_count`, `diagnostics[]`, `provenance`, `expires_at` | `record_id` thuộc tenant/branch; preview không tạo snapshot, không tăng `print_count` |
| Render | `entity_type*`, `record_id*`, `branch_id?`, `template_id?` **hoặc** `template_code?`, `lang?`, `format*`, `action_mode*`, `runtime_params?`, `idempotency_key*`, `sources?` | `OutputSnapshotDto`: `snapshot_id`, `source_doc_code`, `template_version_number`, `output_format`, `action_mode`, `watermark_applied`, `copy_number`, `page_count`, `sha256_hash`, `signed_download_url`, `provenance_manifest`, `created_at` | Draft export 403; template phải `PUBLISHED`; PRINT tăng counter nguyên tử; idempotency |
| Outputs | Query `entity_type?`, `record_id?`, `branch_id?`, `format?`, `action_mode?`, `from?`, `to?`, `page`, `size` | `OutputSnapshotDto` (rút gọn danh sách) | `page ≥ 0`, `1 ≤ size ≤ 100` |
| Download URL | `{ reason? }` | `SignedUrlDto`: `url`, `expires_at`, `expires_in_seconds`, `sha256_hash` | Snapshot chưa revoke; TTL 300s |
| QR Verify | Path `token*` | `QrVerifyResultDto`: `status`, `document_code`, `source_status`, `issued_at`, `verified_at`, `masked_fields`, `warnings[]` | Token `dtv1.<40B>.<16B>`; rate limit; không lộ PII khi `mask_public_verify` |
| Email preview/send | `SendEmailRequest`: `entity_type*`, `record_id*`, `template_id?`, `snapshot_id?`, `to[]*`, `cc[]`, `bcc[]`, `subject*`, `body_html*`, `extra_attachment_keys[]`, `idempotency_key*` | `EmailDraftPreviewDto`: `subject`, `body_html`, `attachments[]`, `warnings[]`; `EmailLogDto`: `email_log_id`, `status`, `provider_type`, `provider_message_id`, `retry_count`, `bounce_type`, `bounce_reason`, `sent_at` | Email RFC 5322; tối đa 50 người nhận; attachment thuộc tenant; body đã sanitize |
| Webhook | Raw provider JSON + signature headers | `WebhookResultDto`: `processed_events`, `duplicates`, `ignored`, `channel_token`, `received_at` | Chữ ký, timestamp skew, dedup; luôn JSON |
| Batch | `CreateBatchJobRequest`: `job_type*`, `entity_type*`, `template_code?`, `output_format*`, `duplex_padding?`, `file_name_pattern?`, `record_ids[]*` (1–500), `runtime_params?`, `idempotency_key*` | `BatchJobDto`: `job_id`, `status`, `total_count`, `processed_count`, `failed_count`, `error_items[]`, `result_storage_key`, `result_sha256`, `expires_at`, `signed_download_url?` | ≤ 20 sync, 21–500 async, > 500 422; record thuộc tenant/branch |
| Approval | `{ comment? }`; decide `{ decision*: APPROVE / REJECT, comment* }` | `ApprovalActionDto`: `target_type`, `target_id`, `action`, `maker_user_id`, `checker_user_id`, `workflow_instance_id`, `decided_at` | `ENFORCED` maker≠checker; comment bắt buộc khi reject/relax; lưu append-only |
| Audit | Query `entity_type?`, `record_id?`, `template_id?`, `tab?`, `page`, `size` | `AuditLineageItemDto`: `event_type`, `occurred_at`, `actor`, `snapshot_id`, `sha256_hash`, `metadata`; `TemplateDiffDto`: `from_version`, `to_version`, `changed_fields[]`, `before_sha256`, `after_sha256` | Chỉ đọc; tenant-scoped |
| Settings mail | `MailChannelRequest`: `scope_level*`, `branch_id?`, `provider_type*`, `host?`, `port?`, `use_tls?`, `username?`, `password?`, `api_key?`, `webhook_secret?`, `sender_name*`, `sender_email*` | `MailChannelDto`: `id`, `provider_type`, `webhook_url`, `supports_bounce_webhook`, `status`, `active_approver_count`; **không trả secret** | Provider bắt buộc field tương ứng; email hợp lệ; thay đổi qua `SoD` |
| Settings policy | `{ sod_mode*: ENFORCED / RELAXED_SINGLE_APPROVER, reason* }` | `TenantPolicyDto`: `sod_mode`, `active_approver_count`, `can_relax_sod`, `sod_relaxed_reason`, `mask_public_verify` | Quyền `doctpl:sod:configure`; `< 2` approver; reason ≥ 10; audit |
| Data sources | `DataSourceBindingDto` (như §2.8a) + `If-Match` | `MergeDataSourceDescriptorDto`, `DataSourceExecutionPlanDto`, `DataSourcePreviewDto` | Allowlist query; schema hash; alias unique; join path; limits; RLS/branch |

### 2.10.3. Ví dụ request/response & lỗi theo nhóm

```json
// POST /templates — 201 Created
{ "success": true, "code": "DOCTPL_TEMPLATE_CREATED", "message": "Template created.", "params": {},
  "data": { "template_id": "0b6d…0001", "template_code": "HR_LABOR_CONTRACT", "scope_level": "TENANT",
            "designer_mode": "OFFICE_FILE", "paper_preset": "A4", "lang": "vi", "active_version_number": 1,
            "version_status": "DRAFT", "updated_at": "2026-12-05T09:30:00Z" } }
```

```json
// PUT /templates/{id}/versions/{vid}/data-sources — 409 stale schema
{ "success": false, "code": "DOCTPL_DATA_SOURCE_VERSION_CONFLICT", "message": "Data source binding is stale.",
  "params": { "row_version": 4, "current_row_version": 6 },
  "errors": [ { "field": "row_version", "code": "VALIDATION_ROW_VERSION_STALE", "params": { "expected": 6 } } ],
  "timestamp": "2026-12-05T09:30:00Z" }
```

```json
// POST /batch-jobs — 202 Accepted khi 21..500
{ "success": true, "code": "DOCTPL_BATCH_QUEUED", "message": "Batch job queued.", "params": { "total_count": 25 },
  "data": { "job_id": "b7a1…0009", "status": "QUEUED", "total_count": 25, "processed_count": 0, "failed_count": 0 } }
```

### 2.10.4. Endpoint đặc biệt & trạng thái tương ứng

| Endpoint | Thành công | Lỗi có thể trả |
| :--- | :--- | :--- |
| `GET /templates/resolve` | `200 ResolvedTemplateDto` (`resolved_from`, `template_version_id`, `fallback_chain[]`) | `404 DOCTPL_TEMPLATE_NOT_FOUND`, `403 DOCTPL_BRANCH_FORBIDDEN` |
| `POST /templates/{id}/clone-override` | `201 TemplateDetailDto` | `400 DOCTPL_BRANCH_REQUIRED`, `409 DOCTPL_TEMPLATE_CODE_CONFLICT`, `403 DOCTPL_SYSTEM_SCOPE_FORBIDDEN` |
| `POST /templates/{id}/versions/{vid}/archive` | `200 TemplateVersionDto` | `409 DOCTPL_VERSION_IMMUTABLE`, `403 DOCTPL_SYSTEM_TEMPLATE_IMMUTABLE` |
| `POST /outputs/{snapshotId}/revoke` | `200 OutputRevocationDto` | `404 DOCTPL_SNAPSHOT_NOT_FOUND`, `409 DOCTPL_OUTPUT_ALREADY_REVOKED`, `403` |
| `GET /verify/{token}` | `200 QrVerifyResultDto` | `404 DOCTPL_QR_TOKEN_INVALID`, `429 DOCTPL_RATE_LIMITED` |
| `GET /templates/{id}/diff` | `200 TemplateDiffDto` | `404 DOCTPL_TEMPLATE_NOT_FOUND`, `422` nếu version không cùng template |
| `GET /mail-channels` | `200 { items }` (không secret) | `403` |
| `POST /mail-channels/{id}/submit` | `200 ApprovalActionDto` | `409 DOCTPL_SOD_VIOLATION`, `422 DOCTPL_REASON_TOO_SHORT` |
| `GET /brand-assets` | `200 { items }` | `403` |
| `POST /brand-assets` | `201 BrandAssetDto` | `400 DOCTPL_INVALID_ASSET_TYPE`, `413` quá dung lượng |
| `GET /runtime-param-bindings` | `200 Paginated` | `403` |
| `PUT /runtime-param-bindings` | `200 RuntimeParamBindingDto` | `409` stale form version, `422` form không tồn tại |
| `POST /api/v1/internal/events` | `200 { accepted: true }` (idempotent theo event id) | `401` service token sai, `400` envelope sai, `409` event conflict |
| `GET /signed-documents/{token}` | `200` binary | `401 DOCTPL_SIGNED_URL_INVALID`, `410 DOCTPL_SIGNED_URL_EXPIRED`, `404 DOCTPL_SNAPSHOT_NOT_FOUND`, `403 DOCTPL_OUTPUT_REVOKED` |

> [!NOTE]
> Mọi bảng DTO trên là hợp đồng bắt buộc cho `DES-UI`/Frontend models; field optional mặc định `null`, không dùng `undefined` trong JSON. `422` dành cho lỗi nghiệp vụ có thể hiển thị theo `source_key`/`field`; `400` chỉ dành cho shape/type/format sai. Không endpoint nào trả `content`/`total_elements` thay `items`/`total_items`.

### 2.11. Internal Plugin File Fetch (ảnh/chữ ký đa nguồn)

- **Endpoint (Core)**: `GET /api/v1/internal/plugin-files/{pluginKey}/{fileId}`. Chỉ service-to-service, `X-Plugin-Service-Token` + `X-Plugin-Key=document-template` + `X-Tenant-Id` đã xác thực; `pluginKey` hiện allowlist `form` (mở rộng qua cấu hình khi consumer đăng ký).
- **Quyền & ràng buộc**: kiểm tra quyền đọc của plugin sở hữu (`form:response:read`), file phải thuộc record trong tenant/branch đã xác thực; `fileId` không được là storage key; giới hạn `10 MB`, MIME allowlist `image/png|image/jpeg|image/webp`, trả `X-Checksum-SHA256`, `X-Content-Type-Options: nosniff`, `Cache-Control: no-store`.
- **Response**: `200` binary + `X-File-Name`/`X-Checksum-SHA256`; `401` service token sai; `403` sai quyền/khác tenant; `404` file không tồn tại; `413` quá dung lượng; `415` MIME không hỗ trợ; `503` plugin nguồn down.
- **Audit**: mỗi lần đọc ghi `distribution_ledger`? Không — đây là dữ liệu nguồn, không phải output; ghi audit nội bộ Core (`plugin_file_access`) gồm `tenant_id`, `plugin_key`, `file_id`, `actor_plugin`, `occurred_at`, không ghi nội dung file.
- **Không** cấp quyền truy cập bucket trực tiếp, không trả signed URL của plugin nguồn cho frontend.

## 3. Đồng bộ 23 Enum Java ↔ TypeScript (1-1) & `ResponseKey` / `ErrorCode`

| Tên Enum | Giá trị chuẩn (Java & TypeScript khớp 100%) |
| :--- | :--- |
| `TemplateScopeLevel` | `SYSTEM`, `TENANT`, `BRANCH` |
| `TemplateDesignerMode` | `OFFICE_FILE`, `VISUAL_PRINT`, `VISUAL_LABEL` |
| `TemplateVersionStatus` | `DRAFT`, `PENDING_APPROVAL`, `PUBLISHED`, `REJECTED`, `ARCHIVED` |
| `DocumentOutputFormat` | `PDF`, `DOCX`, `XLSX`, `HTML` |
| `PaperSizePreset` | `A4`, `A5`, `K80`, `K58`, `LABEL_MM` |
| `WatermarkType` | `NONE`, `DRAFT`, `PENDING_APPROVAL`, `CANCELLED`, `COPY_N` |
| `PrintCopyMode` | `ORIGINAL`, `COPY` |
| `QrVerifyStatus` | `VALID`, `STALE_MODIFIED`, `SOURCE_CANCELLED`, `REVOKED`, `INVALID_TOKEN` |
| `MailProviderType` | `SYSTEM_DEFAULT`, `SMTP`, `SENDGRID`, `AWS_SES`, `MAILGUN`, `POSTMARK` |
| `EmailDeliveryStatus` | `QUEUED`, `SENDING`, `SENT`, `DELIVERED`, `FAILED`, `BOUNCED`, `COMPLAINT` |
| `EmailTriggerMode` | `MANUAL`, `WORKFLOW_AUTO`, `RESEND` |
| `BatchJobType` | `MERGED_PDF`, `BULK_ZIP` |
| `BatchJobStatus` | `QUEUED`, `PROCESSING`, `COMPLETED`, `PARTIAL_FAILED`, `FAILED` |
| `ApprovalTargetType` | `TEMPLATE_VERSION`, `REPRINT_OVERRIDE`, `MAIL_CHANNEL`, `BRAND_ASSET`, `TENANT_POLICY` |
| `TenantSodMode` | `ENFORCED`, `RELAXED_SINGLE_APPROVER` |
| `AuditEventType` | `PREVIEW_EXPORT`, `DOWNLOAD`, `PRINT_ORIGINAL`, `PRINT_COPY`, `EMAIL_QUEUED`, `EMAIL_SENT`, `EMAIL_DELIVERED`, `EMAIL_FAILED`, `EMAIL_BOUNCED`, `EMAIL_COMPLAINT`, `QR_VERIFIED`, `BATCH_GENERATED` |
| `MergeSourceKind` | `ENTITY`, `FORM`, `WORKFLOW`, `PARAM`, `COMPUTED` |
| `MergeCardinality` | `ONE`, `MANY` |
| `MergeJoinType` | `INNER`, `LEFT` |
| `MergeMissingPolicy` | `FAIL`, `EMPTY` |
| `MergeDataSourceStatus` | `DRAFT`, `VALIDATED`, `STALE`, `DISABLED` |
| `MergeFieldType` | `STRING`, `NUMBER`, `DECIMAL`, `BOOLEAN`, `DATE`, `DATETIME`, `ENUM`, `IMAGE`, `SIGNATURE`, `GRID`, `JSON` |
| `MergeSensitivityLevel` | `PUBLIC`, `INTERNAL`, `PII`, `FINANCIAL`, `SECRET` |

- **`DocumentTemplateResponseKey`** (snake_case mapping qua `@JsonProperty`):
  `TEMPLATE_ID`, `TEMPLATE_CODE`, `VERSION_ID`, `VERSION_NUMBER`, `OFFICE_DOC_ID`, `OFFICE_DOC_VERSION`, `EDITOR_ROUTE`, `DELEGATION_MODE`, `ADAPTER_STATUS`, `SCOPE_LEVEL`, `BRANCH_ID`, `LANG`, `SNAPSHOT_ID`, `SHA256_HASH`, `SIGNED_DOWNLOAD_URL`, `COPY_NUMBER`, `WATERMARK_APPLIED`, `QR_VERIFY_TOKEN`, `VERIFY_STATUS`, `EMAIL_LOG_ID`, `BOUNCE_TYPE`, `BOUNCE_REASON`, `WEBHOOK_URL`, `SUPPORTS_BOUNCE_WEBHOOK`, `SOD_MODE`, `ACTIVE_APPROVER_COUNT`, `CAN_RELAX_SOD`, `BATCH_JOB_ID`, `SOURCE_KEY`, `SOURCE_KIND`, `NAMED_QUERY_ID`, `QUERY_VERSION`, `SCHEMA_HASH`, `FIELD_ID`, `FIELD_PATH`, `FIELD_TYPE`, `CARDINALITY`, `SENSITIVITY`, `FORMATTER`, `ROW_VERSION`, `PLAN_HASH`, `PROVENANCE_MANIFEST`, `ITEMS`, `PAGE`, `SIZE`, `TOTAL_ITEMS`, `TOTAL_PAGES`.
- **`DocumentTemplateErrorCode`** (`UPPER_SNAKE_CASE`):
  `DOCTPL_TEMPLATE_NOT_FOUND`, `DOCTPL_TEMPLATE_CODE_CONFLICT`, `DOCTPL_SYSTEM_TEMPLATE_IMMUTABLE`, `DOCTPL_SYSTEM_SCOPE_FORBIDDEN`, `DOCTPL_VERSION_IMMUTABLE`, `DOCTPL_INVALID_OFFICE_FILE`, `DOCTPL_ZIP_BOMB_DETECTED`, `DOCTPL_OFFICE_SYNC_FAILED`, `DOCTPL_OFFICE_DELEGATION_UNAVAILABLE`, `DOCTPL_OFFICE_VERSION_CONFLICT`, `DOCTPL_TEMPLATE_SYNTAX_ERROR`, `DOCTPL_DRAFT_EXPORT_BLOCKED`, `DOCTPL_TEMPLATE_NOT_PUBLISHED`, `DOCTPL_SOD_VIOLATION`, `DOCTPL_SOD_RELAX_DENIED_MULTI_APPROVER`, `DOCTPL_APPROVAL_COMMENT_REQUIRED`, `DOCTPL_REASON_TOO_SHORT`, `DOCTPL_QR_TOKEN_INVALID`, `DOCTPL_OUTPUT_REVOKED`, `DOCTPL_OUTPUT_ALREADY_REVOKED`, `DOCTPL_EMAIL_RECIPIENT_INVALID`, `DOCTPL_EMAIL_NOT_RETRYABLE`, `DOCTPL_WEBHOOK_SIGNATURE_INVALID`, `DOCTPL_WEBHOOK_TIMESTAMP_INVALID`, `DOCTPL_WEBHOOK_REPLAY`, `DOCTPL_CHANNEL_NOT_FOUND`, `DOCTPL_CHANNEL_DISABLED`, `DOCTPL_BATCH_LIMIT_EXCEEDED`, `DOCTPL_BATCH_EMPTY`, `DOCTPL_BATCH_NOT_FOUND`, `DOCTPL_DATA_FETCH_LIMIT_EXCEEDED`, `DOCTPL_DATA_SOURCE_NOT_FOUND`, `DOCTPL_DATA_SOURCE_SCHEMA_MISMATCH`, `DOCTPL_DATA_SOURCE_JOIN_INVALID`, `DOCTPL_DATA_SOURCE_ALIAS_CONFLICT`, `DOCTPL_DATA_SOURCE_SORT_REQUIRED`, `DOCTPL_DATA_SOURCE_FETCH_TIMEOUT`, `DOCTPL_DATA_SOURCE_ROW_LIMIT_EXCEEDED`, `DOCTPL_DATA_SOURCE_FORBIDDEN`, `DOCTPL_DATA_SOURCE_VERSION_CONFLICT`, `DOCTPL_DATA_SOURCE_QUERY_NOT_ALLOWED`, `DOCTPL_SIGNED_URL_INVALID`, `DOCTPL_SIGNED_URL_EXPIRED`, `DOCTPL_SNAPSHOT_NOT_FOUND`, `DOCTPL_RATE_LIMITED`, `DOCTPL_BRANCH_FORBIDDEN`, `DOCTPL_BRANCH_REQUIRED`, `DOCTPL_INVALID_ASSET_TYPE`, `DOCTPL_PARAM_BINDING_STALE`, `DOCTPL_IMMUTABLE_AUDIT_VIOLATION`.

---

## 4. Ví dụ JSON theo 4 khuôn mẫu chuẩn (Minh họa)

```json
// 1. Single Resource (POST /outputs/render)
{
  "success": true,
  "code": "DOCTPL_OUTPUT_RENDERED",
  "message": "Document output generated successfully.",
  "params": { "copy_number": 0 },
  "data": {
    "snapshot_id": "a1b2c3d4-0000-4000-a000-000000000001",
    "output_format": "PDF",
    "watermark_applied": "NONE",
    "copy_number": 0,
    "sha256_hash": "e3b0c44298fc1c149afbf4c8996fb924...",
    "signed_download_url": "/api/v1/plugins/runtime/document-template/signed-documents/tok...?tenant_id=...&sig=...&exp=..."
  }
}

// 2. Paginated List (GET /templates?page=0&size=20)
{
  "success": true,
  "code": "DOCTPL_TEMPLATE_LIST_SUCCESS",
  "message": "Templates retrieved successfully.",
  "params": {},
  "data": {
    "items": [
      { "template_id": "...", "template_code": "HR_LABOR_CONTRACT", "scope_level": "SYSTEM", "lang": "vi", "active_version_number": 1 }
    ],
    "page": 0,
    "size": 20,
    "total_items": 2,
    "total_pages": 1
  }
}

// 4. Error Response (409 SoD Relax Denied when >= 2 approvers exist)
{
  "success": false,
  "code": "DOCTPL_SOD_RELAX_DENIED_MULTI_APPROVER",
  "message": "Cannot relax SoD when tenant has two or more active approvers.",
  "params": { "active_approver_count": 3 },
  "errors": [
    { "field": "sod_mode", "code": "VALIDATION_SOD_MULTI_APPROVER_PRESENT", "params": { "min_required": 2 } }
  ],
  "timestamp": "2026-11-27T18:30:00Z"
}
```

---

## 5. Lịch sử phiên bản

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-11-27 | Đặc tả API 9 nhóm endpoint, 14 Enums, `ResponseKey`, `ErrorCode` | Solution Architect |
| 0.2 | 2026-11-27 | Bổ sung API ủy thác S12 (`office-session`, `sync-from-office`), Provider Webhook (`document-mail-webhooks`), Tenant `SoD` policy (`settings/policy/sod`), 16 Enums | Solution Architect |
| 0.3 | 2026-12-05 | Bổ sung Data Source Registry/Execution Plan DTO, field diagnostics và typed source errors | Solution Architect |
| 0.4 | 2026-12-05 | Đóng `DR-S16-02/03/04/05/08/09`: hợp đồng Signed URL canonical HMAC; adapter S12 thật qua Core Internal Proxy + fallback; danh mục DTO/HTTP status/idempotency toàn bộ endpoint; webhook theo provider + dedup/secret rotation; DTO/execution plan đa nguồn và 23 Enums | Solution Architect |
