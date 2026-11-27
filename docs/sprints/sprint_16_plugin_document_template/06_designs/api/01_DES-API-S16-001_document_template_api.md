# [DES-API-S16-001] Thiết Kế API Contract, Enums, ResponseKey & Error Codes (`plugins/document-template`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | DES-API-S16-001 / Thiết kế API Contract / Sprint 16 |
| Trạng thái / phiên bản / cập nhật | In Review (Self-reviewed — chờ Chủ dự án duyệt Design Ready) / 0.1 / 2026-11-27 |
| Owner / reviewer | Solution Architect / Self-reviewed (chờ Chủ dự án duyệt) |
| Đầu vào | [DES-ARCH-S16-001](../arch/01_DES-ARCH-S16-001_components_and_flows.md) 0.1, [DES-DB-S16-001](../db/01_DES-DB-S16-001_document_template_schema.md) 0.1, [api_standards.md](../../../../../.agents/rules/api_standards.md), [CONF-S16-001](../../04_confirmation/01_CONF-S16-001_sprint_16_scope_and_ac.md) AC-17 |
| Đọc trước / đọc tiếp | [DES-DB-S16-001](../db/01_DES-DB-S16-001_document_template_schema.md) / [DES-UI-S16-001](../ui/01_DES-UI-S16-001_document_template_ui.md) |

---

## 1. Quy ước bất biến (`api_standards.md`)

- **Runtime Base Path**: `/api/v1/plugins/runtime/document-template` (qua Core `PluginRuntimeGatewayResource`, JWT Bearer, `tenant_id` lấy từ `TenantContext` đã xác thực — tuyệt đối không tin `tenant_id` từ client body/query).
- **Public Route (Core)**: `GET /api/v1/public/document-verify/{token}` (rate-limited qua `PluginPublicRateLimiter`).
- **Signed Download Passthrough**: `GET /api/v1/plugins/runtime/document-template/signed-documents/{downloadToken}?tenant_id=...&sig=...&exp=...` (xác thực HMAC + TTL).
- **4 Khuôn mẫu phản hồi bắt buộc**:
  1. Single: `{ "success": true, "code": "<UPPER_SNAKE_CASE>", "message": "...", "params": {}, "data": { ... } }`
  2. Paginated (`0-indexed page`): `{ "success": true, "code": "...", "message": "...", "params": {}, "data": { "items": [...], "page": 0, "size": 20, "total_items": 100, "total_pages": 5 } }`
  3. Non-Paginated List: `{ "success": true, "code": "...", "message": "...", "params": {}, "data": { "items": [...] } }`
  4. Error (`4xx/5xx`): `{ "success": false, "code": "...", "message": "...", "params": {}, "errors": [{ "field": "...", "code": "...", "params": {} }], "timestamp": "2026-11-27T10:00:00Z" }`
- **Nghiêm cấm**: `Map<String, Object>` trong Service/Resource; chuỗi key JSON cứng (bắt buộc dùng `DocumentTemplateResponseKey`); trả message tiếng Việt cứng trong `errors`.

---

## 2. Danh mục Endpoint chi tiết (9 nhóm)

### 2.1. Kho Mẫu, Phiên Bản & Kế Thừa 3 Tầng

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
| `POST /templates/{id}/versions/{versionId}/archive` | `doctpl:template:manage` | `{ reason }` | Single `TemplateVersionDto` / `DOCTPL_VERSION_ARCHIVED` | `DOCTPL_SYSTEM_TEMPLATE_IMMUTABLE` |

### 2.2. Cây Biến Trộn, Validation & Live Preview

| Method & Path | Quyền | Request / Query | Response Archetype & Code | Lỗi chính |
| :--- | :--- | :--- | :--- | :--- |
| `GET /merge-fields` | `doctpl:template:read` | `entity_type, form_id?, form_version?` | Single `MergeFieldTreeDto` / `DOCTPL_MERGE_FIELDS_SUCCESS` | `DOCTPL_SOURCE_NOT_CONFIGURED` |
| `POST /templates/{id}/versions/{versionId}/validate` | `doctpl:template:manage` | `{}` | Single `TemplateValidationDto` / `DOCTPL_TEMPLATE_VALIDATED` | — |
| `POST /templates/{id}/versions/{versionId}/preview` | `doctpl:output:preview` | `{ entity_type, record_id?, sample_override?, runtime_params?, format?: PDF\|HTML }` | Binary `application/pdf` hoặc JSON Single `PreviewResultDto` / `DOCTPL_PREVIEW_READY` | `DOCTPL_TEMPLATE_SYNTAX_ERROR` |

### 2.3. Kết Xuất, In Ấn, Tải Xuống & Ngoại Lệ Bản Gốc

| Method & Path | Quyền | Request / Query | Response Archetype & Code | Lỗi chính |
| :--- | :--- | :--- | :--- | :--- |
| `POST /outputs/render` | `doctpl:output:export` / `print` | `RenderDocumentRequest { entity_type, record_id, branch_id?, template_id?, template_code?, lang?, format, action_mode, runtime_params, idempotency_key }` | Single `OutputSnapshotDto` (kèm `signed_download_url`) / `DOCTPL_OUTPUT_RENDERED` | `DOCTPL_DRAFT_EXPORT_BLOCKED`, `DOCTPL_TEMPLATE_NOT_PUBLISHED`, `DOCTPL_SOURCE_RECORD_NOT_FOUND` |
| `GET /outputs` | `doctpl:output:preview` | `entity_type?, record_id?, branch_id?, format?, action_mode?, from?, to?, page, size` | Paginated `OutputSnapshotDto` / `DOCTPL_OUTPUT_LIST_SUCCESS` | — |
| `GET /outputs/{snapshotId}` | `doctpl:output:preview` | — | Single `OutputSnapshotDto` / `DOCTPL_OUTPUT_GET_SUCCESS` | `DOCTPL_SNAPSHOT_NOT_FOUND` |
| `POST /outputs/{snapshotId}/download-url` | `doctpl:output:export` | `{ reason? }` (ghi nhận Ledger `DOWNLOAD`) | Single `SignedUrlDto` / `DOCTPL_SIGNED_URL_ISSUED` | `DOCTPL_SNAPSHOT_NOT_FOUND` |
| `GET /signed-documents/{downloadToken}` | Public Passthrough (HMAC + TTL) | `tenant_id, sig, exp` | Binary stream (`Content-Disposition`, `X-Content-Type-Options: nosniff`) | `DOCTPL_SIGNED_URL_INVALID`, `DOCTPL_SIGNED_URL_EXPIRED` |
| `POST /outputs/reprint-override` | `doctpl:output:reprint_override` | `{ entity_type, record_id, template_code, reason }` | Single `ReprintOverrideDto` / `DOCTPL_REPRINT_OVERRIDE_SUBMITTED` | `DOCTPL_REASON_TOO_SHORT` |

### 2.4. Xác Thực Bản Giấy QR Verify (`AC-10`)

| Method & Path | Quyền | Request / Query | Response Archetype & Code | Lỗi chính |
| :--- | :--- | :--- | :--- | :--- |
| `GET /api/v1/public/document-verify/{token}` *(Core)* | Public (Rate-limited) | Path `token` | Single `QrVerifyResultDto` / `DOCTPL_QR_VERIFY_SUCCESS` | `DOCTPL_QR_TOKEN_INVALID`, `DOCTPL_RATE_LIMITED` |
| `GET /verify/{token}` *(Authenticated)* | `doctpl:output:preview` | Path `token` | Single `QrVerifyResultDto` (đủ chi tiết nội bộ) / `DOCTPL_QR_VERIFY_SUCCESS` | `DOCTPL_QR_TOKEN_INVALID` |
| `POST /outputs/{snapshotId}/revoke` | `doctpl:template:approve` | `{ reason }` | Single `OutputRevocationDto` / `DOCTPL_OUTPUT_REVOKED` | `DOCTPL_OUTPUT_ALREADY_REVOKED` |

### 2.5. Trộn & Gửi Email Đối Tác / Khách Hàng (`AC-11`)

| Method & Path | Quyền | Request / Query | Response Archetype & Code | Lỗi chính |
| :--- | :--- | :--- | :--- | :--- |
| `POST /emails/preview` | `doctpl:email:send` | `{ entity_type, record_id, template_id?, lang?, runtime_params? }` | Single `EmailDraftPreviewDto` / `DOCTPL_EMAIL_PREVIEW_READY` | — |
| `POST /emails/send` | `doctpl:email:send` | `SendEmailRequest { entity_type, record_id, template_id?, snapshot_id?, to[], cc[], bcc[], subject, body_html, extra_attachment_keys[], idempotency_key }` | Single `EmailLogDto` / `DOCTPL_EMAIL_QUEUED` | `DOCTPL_EMAIL_RECIPIENT_INVALID`, `DOCTPL_TEMPLATE_NOT_PUBLISHED` |
| `GET /emails` | `doctpl:output:preview` | `status?, entity_type?, record_id?, from?, to?, page, size` | Paginated `EmailLogDto` / `DOCTPL_EMAIL_LIST_SUCCESS` | — |
| `POST /emails/{emailLogId}/resend` | `doctpl:email:resend` | `{ to[]?, cc[]?, bcc[]?, subject?, body_html? }` | Single `EmailLogDto` / `DOCTPL_EMAIL_RESEND_QUEUED` | `DOCTPL_EMAIL_NOT_RETRYABLE` |

### 2.6. In Gộp & Xuất Hàng Loạt (`AC-12`)

| Method & Path | Quyền | Request / Query | Response Archetype & Code | Lỗi chính |
| :--- | :--- | :--- | :--- | :--- |
| `POST /batch-jobs` | `doctpl:batch:run` | `CreateBatchJobRequest { job_type, entity_type, template_code?, output_format, duplex_padding, file_name_pattern?, record_ids[], runtime_params? }` | `200` (<=20) hoặc `202` (>20) Single `BatchJobDto` / `DOCTPL_BATCH_COMPLETED` / `DOCTPL_BATCH_QUEUED` | `DOCTPL_BATCH_LIMIT_EXCEEDED`, `DOCTPL_BATCH_EMPTY` |
| `GET /batch-jobs` | `doctpl:batch:run` | `status?, job_type?, page, size` | Paginated `BatchJobDto` / `DOCTPL_BATCH_LIST_SUCCESS` | — |
| `GET /batch-jobs/{jobId}` | `doctpl:batch:run` | — | Single `BatchJobDto` (kèm `signed_download_url` khi hoàn tất) / `DOCTPL_BATCH_GET_SUCCESS` | `DOCTPL_BATCH_NOT_FOUND` |

### 2.7. Phê Duyệt `SoD` & Kiểm Toán 4 Tầng (`AC-21`)

| Method & Path | Quyền | Request / Query | Response Archetype & Code | Lỗi chính |
| :--- | :--- | :--- | :--- | :--- |
| `POST /templates/{id}/versions/{versionId}/submit` | `doctpl:template:manage` | `{ comment? }` | Single `ApprovalActionDto` / `DOCTPL_APPROVAL_SUBMITTED` | `DOCTPL_TEMPLATE_SYNTAX_ERROR` |
| `POST /approvals/{targetType}/{targetId}/decide` | `doctpl:template:approve` / `reprint_override` | `{ decision: APPROVE\|REJECT, comment }` | Single `ApprovalActionDto` / `DOCTPL_APPROVAL_DECIDED` | `DOCTPL_SOD_VIOLATION`, `DOCTPL_APPROVAL_COMMENT_REQUIRED` |
| `GET /audit/lineage` | `doctpl:audit:read` | `entity_type?, record_id?, template_id?, tab?, page, size` | Paginated (hoặc Single tổng hợp 4 tầng) / `DOCTPL_AUDIT_LINEAGE_SUCCESS` | — |
| `GET /templates/{id}/diff` | `doctpl:audit:read` | `from_version_id?, to_version_id` | Single `TemplateDiffDto` / `DOCTPL_TEMPLATE_DIFF_SUCCESS` | — |

### 2.8. Kênh Email, Brand Assets, Form Tham Số & Nguồn Dữ Liệu S13–S15

| Method & Path | Quyền | Request / Query | Response Archetype & Code | Lỗi chính |
| :--- | :--- | :--- | :--- | :--- |
| `GET/POST /mail-channels` & `POST /mail-channels/{id}/submit` | `doctpl:settings:manage` | `MailChannelRequest` (`password` chỉ nhận lúc ghi, không trả lại khi `GET`) | List / Single / `DOCTPL_MAIL_CHANNEL_SAVED` | `DOCTPL_SMTP_INVALID_CONFIG` |
| `GET/POST /brand-assets` | `doctpl:settings:manage` | Multipart PNG/SVG/JPG + `scope_level, branch_id, asset_type` | List / Single / `DOCTPL_BRAND_ASSET_UPLOADED` | `DOCTPL_INVALID_ASSET_TYPE` |
| `GET/PUT /runtime-param-bindings` | `doctpl:settings:manage` | `{ template_code, entity_type, scope_level, branch_id?, form_id, pinned_form_version? }` | List / Single / `DOCTPL_PARAM_BINDING_SAVED` | — |
| `GET/PUT /data-sources` | `doctpl:settings:manage` | `MergeDataSourceDescriptorDto` | List / Single / `DOCTPL_DATA_SOURCE_SAVED` | — |

### 2.9. Internal Event Hub (`POST /api/v1/internal/events`)

- Bảo vệ bằng `X-Plugin-Fanout-Token` / `X-Plugin-Service-Token` + `X-Tenant-Id`.
- Xử lý sự kiện `workflow.instance.completed`, `org-structure.branch.updated`, `form.definition.published` theo cơ chế idempotent (`200 OK`).

---

## 3. Đồng bộ Enum Java ↔ TypeScript (1-1) & `ResponseKey` / `ErrorCode`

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
| `EmailDeliveryStatus` | `QUEUED`, `SENDING`, `SENT`, `FAILED`, `BOUNCED` |
| `EmailTriggerMode` | `MANUAL`, `WORKFLOW_AUTO`, `RESEND` |
| `BatchJobType` | `MERGED_PDF`, `BULK_ZIP` |
| `BatchJobStatus` | `QUEUED`, `PROCESSING`, `COMPLETED`, `PARTIAL_FAILED`, `FAILED` |
| `ApprovalTargetType` | `TEMPLATE_VERSION`, `REPRINT_OVERRIDE`, `MAIL_CHANNEL`, `BRAND_ASSET` |
| `AuditEventType` | `PREVIEW_EXPORT`, `DOWNLOAD`, `PRINT_ORIGINAL`, `PRINT_COPY`, `EMAIL_QUEUED`, `EMAIL_SENT`, `EMAIL_FAILED`, `QR_VERIFIED`, `BATCH_GENERATED` |

- **`DocumentTemplateResponseKey`** (trích nhóm chính, 100% snake_case mapping với `@JsonProperty`):
  `TEMPLATE_ID`, `TEMPLATE_CODE`, `VERSION_ID`, `VERSION_NUMBER`, `SCOPE_LEVEL`, `BRANCH_ID`, `LANG`, `SNAPSHOT_ID`, `SHA256_HASH`, `SIGNED_DOWNLOAD_URL`, `COPY_NUMBER`, `WATERMARK_APPLIED`, `QR_VERIFY_TOKEN`, `VERIFY_STATUS`, `EMAIL_LOG_ID`, `BATCH_JOB_ID`, `ITEMS`, `PAGE`, `SIZE`, `TOTAL_ITEMS`, `TOTAL_PAGES`.
- **`DocumentTemplateErrorCode`** (nhóm mã lỗi chính `UPPER_SNAKE_CASE`):
  `DOCTPL_TEMPLATE_NOT_FOUND`, `DOCTPL_TEMPLATE_CODE_CONFLICT`, `DOCTPL_SYSTEM_TEMPLATE_IMMUTABLE`, `DOCTPL_VERSION_IMMUTABLE`, `DOCTPL_INVALID_OFFICE_FILE`, `DOCTPL_ZIP_BOMB_DETECTED`, `DOCTPL_TEMPLATE_SYNTAX_ERROR`, `DOCTPL_DRAFT_EXPORT_BLOCKED`, `DOCTPL_TEMPLATE_NOT_PUBLISHED`, `DOCTPL_SOD_VIOLATION`, `DOCTPL_APPROVAL_COMMENT_REQUIRED`, `DOCTPL_QR_TOKEN_INVALID`, `DOCTPL_OUTPUT_REVOKED`, `DOCTPL_EMAIL_RECIPIENT_INVALID`, `DOCTPL_BATCH_LIMIT_EXCEEDED`, `DOCTPL_DATA_FETCH_LIMIT_EXCEEDED`, `DOCTPL_SIGNED_URL_EXPIRED`, `DOCTPL_IMMUTABLE_AUDIT_VIOLATION`.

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
      { "template_id": "...", "template_code": "PUR_PURCHASE_ORDER", "scope_level": "BRANCH", "lang": "vi", "active_version_number": 2 }
    ],
    "page": 0,
    "size": 20,
    "total_items": 14,
    "total_pages": 1
  }
}

// 4. Error Response (403 SoD Violation)
{
  "success": false,
  "code": "DOCTPL_SOD_VIOLATION",
  "message": "Maker cannot approve their own template version.",
  "params": { "maker_user_id": "u-01", "checker_user_id": "u-01" },
  "errors": [
    { "field": "checker_user_id", "code": "VALIDATION_SOD_SAME_ACTOR", "params": {} }
  ],
  "timestamp": "2026-11-27T10:30:00Z"
}
```

---

## 5. Lịch sử phiên bản

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-11-27 | Hoàn thiện đặc tả API 9 nhóm endpoint, 15 Java/TS Enums, `ResponseKey` và `ErrorCode` | Solution Architect |
