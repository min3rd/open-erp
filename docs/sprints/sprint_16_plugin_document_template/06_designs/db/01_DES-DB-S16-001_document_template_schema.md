# [DES-DB-S16-001] Thiết Kế Cơ Sở Dữ Liệu, RLS, Trigger Bất Biến & System Seed Templates (`plugins/document-template`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | DES-DB-S16-001 / Thiết kế cơ sở dữ liệu / Sprint 16 |
| Trạng thái / phiên bản / cập nhật | In Review (Self-reviewed — đã cập nhật theo OPENQ-S16-001 1.0, chờ Chủ dự án duyệt Design Ready) / 0.2 / 2026-11-27 |
| Owner / reviewer | Solution Architect / Self-reviewed (chờ Chủ dự án duyệt) |
| Đầu vào | [DES-ARCH-S16-001](../arch/01_DES-ARCH-S16-001_components_and_flows.md) 0.2, [ADR-S16-002](../../05_solutions/03_ADR-S16-002_three_tier_inheritance_and_unified_merge_context.md)–[ADR-S16-004](../../05_solutions/05_ADR-S16-004_async_batch_kafka_and_mail_merge_outbox.md) 0.2, [OPENQ-S16-001](../../04_confirmation/02_OPENQ-S16-001_pre_solution_gap_analysis.md) 1.0 |
| Đọc trước / đọc tiếp | [DES-ARCH-S16-001](../arch/01_DES-ARCH-S16-001_components_and_flows.md) / [DES-API-S16-001](../api/01_DES-API-S16-001_document_template_api.md) |

---

## 1. Quy ước lưu trữ, cô lập Tenant & ERD tổng thể (16 bảng)

- **Schema vật lý**: `tenant_<id8>_document_template`.
- **Cô lập Multi-Tenant (`AC-01`, `BR-D01`)**:
  - Toàn bộ **16 bảng** đều có `tenant_id UUID NOT NULL` và bật **PostgreSQL Row-Level Security (RLS)** kiểm tra `tenant_id = current_setting('app.tenant_id', true)::uuid`.
  - Dữ liệu `SYSTEM` dùng tenant chuẩn `00000000-0000-0000-0000-000000000001` kèm `is_system_readonly = TRUE` (chỉ đọc từ phía tenant).
- **Bảo vệ bất biến 4 tầng (`AC-21`, `BR-D16`)**: Trigger `fn_doctpl_prevent_mutation()` chặn mọi `UPDATE`/`DELETE` trên 5 bảng kiểm toán: `plg_doctpl_approval_logs`, `plg_doctpl_template_diffs`, `plg_doctpl_output_snapshots`, `plg_doctpl_output_revocations`, `plg_doctpl_distribution_ledger`.

```mermaid
erDiagram
    plg_doctpl_templates ||--o{ plg_doctpl_template_versions : "has_versions"
    plg_doctpl_template_versions ||--o{ plg_doctpl_template_diffs : "records_diff"
    plg_doctpl_template_versions ||--o{ plg_doctpl_output_snapshots : "renders"
    plg_doctpl_output_snapshots ||--o| plg_doctpl_output_revocations : "may_revoke"
    plg_doctpl_output_snapshots ||--o{ plg_doctpl_distribution_ledger : "logs_events"
    plg_doctpl_output_snapshots ||--o{ plg_doctpl_email_logs : "attaches"
    plg_doctpl_mail_channels ||--o{ plg_doctpl_email_logs : "sends_via"
    plg_doctpl_batch_jobs ||--o{ plg_doctpl_output_snapshots : "aggregates"
    plg_doctpl_templates ||--o{ plg_doctpl_runtime_param_bindings : "binds_form"
    plg_doctpl_tenant_policies ||--o{ plg_doctpl_approval_logs : "audits_sod"
```

---

## 2. Đặc tả chi tiết 16 bảng (`V1.0.0__document_template_schema.sql`)

### 2.1. Nhóm Kho Mẫu, Phiên Bản & Form Tham Số (4 bảng)

1. **`plg_doctpl_templates`** — Định danh mẫu tài liệu (3 tầng `SYSTEM | TENANT | BRANCH`)
   - `id UUID PK`, `tenant_id UUID NOT NULL`, `template_code VARCHAR(80) NOT NULL`, `name VARCHAR(200) NOT NULL`, `module_code VARCHAR(40) NOT NULL`, `entity_type VARCHAR(120) NOT NULL`, `form_id UUID`, `scope_level VARCHAR(16) NOT NULL` (`SYSTEM|TENANT|BRANCH`), `branch_id UUID NULL`, `lang VARCHAR(10) NOT NULL DEFAULT 'vi'`, `designer_mode VARCHAR(24) NOT NULL` (`OFFICE_FILE|VISUAL_PRINT|VISUAL_LABEL`), `paper_preset VARCHAR(24) NOT NULL` (`A4|A5|K80|K58|LABEL_MM`), `is_system_readonly BOOLEAN NOT NULL DEFAULT FALSE`, `parent_template_id UUID NULL`, `active_version_id UUID NULL`, `status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE'` (`ACTIVE|ARCHIVED`), `created_by UUID`, `created_at TIMESTAMPTZ`, `updated_at TIMESTAMPTZ`.
   - **Unique Index**: `uq_doctpl_tpl_scope_active ON plg_doctpl_templates (tenant_id, COALESCE(branch_id, '00000000-0000-0000-0000-000000000000'::uuid), entity_type, template_code, lang) WHERE status = 'ACTIVE'`.
   - **Check**: `(scope_level = 'BRANCH' AND branch_id IS NOT NULL) OR (scope_level IN ('SYSTEM','TENANT') AND branch_id IS NULL)`.

2. **`plg_doctpl_template_versions`** — Phiên bản mẫu (Bản `PUBLISHED` đã dùng xuất file bị khóa bất biến — `BR-D10`)
   - `id UUID PK`, `tenant_id UUID NOT NULL`, `template_id UUID NOT NULL FK`, `version_number INTEGER NOT NULL`, `version_status VARCHAR(24) NOT NULL` (`DRAFT|PENDING_APPROVAL|PUBLISHED|REJECTED|ARCHIVED`), `source_format VARCHAR(16)` (`DOCX|XLSX|HTML_DSL`), `source_storage_key VARCHAR(512)`, `source_sha256 VARCHAR(64)`, **`linked_office_doc_id UUID NULL`**, **`linked_office_doc_version INTEGER NULL`** *(ủy thác S12 `Q-S16-24`)*, `visual_layout JSONB`, `paper_config JSONB NOT NULL`, `signature_config JSONB`, `watermark_policy JSONB NOT NULL`, `email_template_config JSONB`, `merge_fields_used JSONB NOT NULL DEFAULT '[]'`, `validation_errors JSONB NOT NULL DEFAULT '[]'`, `block_editable_export_on_draft BOOLEAN NOT NULL DEFAULT TRUE`, `track_reprint_copy BOOLEAN NOT NULL DEFAULT TRUE`, `enable_qr_verification BOOLEAN NOT NULL DEFAULT TRUE`, `change_note VARCHAR(500)`, `is_locked_immutable BOOLEAN NOT NULL DEFAULT FALSE`, `created_by UUID NOT NULL`, `approved_by UUID`, `published_at TIMESTAMPTZ`, `created_at TIMESTAMPTZ`, `updated_at TIMESTAMPTZ`.
   - **Unique**: `(tenant_id, template_id, version_number)`.

3. **`plg_doctpl_runtime_param_bindings`** — Gắn Form Tham số từ `plugins/form` theo 3 tầng (`AC-22`)
   - `id UUID PK`, `tenant_id UUID NOT NULL`, `template_code VARCHAR(80) NOT NULL`, `entity_type VARCHAR(120) NOT NULL`, `scope_level VARCHAR(16) NOT NULL`, `branch_id UUID NULL`, `form_id UUID NOT NULL`, `pinned_form_version INTEGER NULL`, `system_locked_fields JSONB NOT NULL DEFAULT '[]'`, `is_active BOOLEAN NOT NULL DEFAULT TRUE`, `created_by UUID`, `updated_at TIMESTAMPTZ`.

4. **`plg_doctpl_data_sources`** — Hợp đồng ánh xạ nguồn dữ liệu cho Consumer (`ADR-S16-002`)
   - `id UUID PK`, `tenant_id UUID NOT NULL`, `plugin_key VARCHAR(64) NOT NULL`, `entity_type VARCHAR(120) NOT NULL`, `header_query_id VARCHAR(120) NOT NULL`, `lines_query_id VARCHAR(120)`, `field_mapping JSONB NOT NULL`, `schema_fields JSONB NOT NULL DEFAULT '[]'`, `is_active BOOLEAN NOT NULL DEFAULT TRUE`, `updated_at TIMESTAMPTZ`.
   - **Unique**: `(tenant_id, entity_type)`.

### 2.2. Nhóm Bảo Mật Bản Giấy, Bộ Đếm In & Kiểm Toán 4 Tầng Bất Biến (7 bảng)

5. **`plg_doctpl_approval_logs`** *(Append-only — Tầng 1)*
   - `id UUID PK`, `tenant_id UUID NOT NULL`, `target_type VARCHAR(32) NOT NULL` (`TEMPLATE_VERSION|REPRINT_OVERRIDE|MAIL_CHANNEL|BRAND_ASSET|TENANT_POLICY`), `target_id UUID NOT NULL`, `workflow_instance_id UUID`, `action VARCHAR(24) NOT NULL` (`SUBMIT|APPROVE|REJECT|ARCHIVE|SOD_RELAXED|SOD_ENFORCED`), `maker_user_id UUID NOT NULL`, `checker_user_id UUID`, `comment TEXT`, `created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()`.

6. **`plg_doctpl_template_diffs`** *(Append-only — Tầng 2)*
   - `id UUID PK`, `tenant_id UUID NOT NULL`, `template_id UUID NOT NULL`, `from_version_id UUID`, `to_version_id UUID NOT NULL`, `changed_fields JSONB NOT NULL`, `before_json JSONB`, `after_json JSONB NOT NULL`, `before_blob_sha256 VARCHAR(64)`, `after_blob_sha256 VARCHAR(64)`, `actor_id UUID NOT NULL`, `created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()`.

7. **`plg_doctpl_output_snapshots`** *(Append-only — Tầng 3, `SHA-256` & `QR Verify`)*
   - `id UUID PK`, `tenant_id UUID NOT NULL`, `branch_id UUID`, `source_plugin_key VARCHAR(64) NOT NULL`, `source_entity_type VARCHAR(120) NOT NULL`, `source_record_id UUID NOT NULL`, `source_doc_code VARCHAR(100)`, `source_status VARCHAR(40) NOT NULL`, `source_fingerprint_sha256 VARCHAR(64) NOT NULL`, `template_id UUID NOT NULL`, `template_version_id UUID NOT NULL`, `template_version_number INTEGER NOT NULL`, `form_id UUID`, `form_version INTEGER`, `runtime_params_data JSONB NOT NULL DEFAULT '{}'`, `output_format VARCHAR(16) NOT NULL` (`PDF|DOCX|XLSX|HTML`), `action_mode VARCHAR(24) NOT NULL` (`EXPORT|PRINT|EMAIL_ATTACHMENT|BATCH`), `watermark_applied VARCHAR(32) NOT NULL` (`NONE|DRAFT|PENDING_APPROVAL|CANCELLED|COPY_N`), `copy_number INTEGER NOT NULL DEFAULT 0`, `is_official_original BOOLEAN NOT NULL DEFAULT FALSE`, `page_count INTEGER NOT NULL DEFAULT 1`, `file_size_bytes BIGINT NOT NULL`, `sha256_hash VARCHAR(64) NOT NULL`, `storage_key VARCHAR(512) NOT NULL`, `qr_verify_token_hash VARCHAR(64)`, `reprint_override_id UUID`, `created_by UUID NOT NULL`, `created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()`.
   - **Indexes**: `(tenant_id, source_entity_type, source_record_id, created_at DESC)`, `(tenant_id, qr_verify_token_hash)`, `(tenant_id, sha256_hash)`.

8. **`plg_doctpl_output_revocations`** *(Append-only — thu hồi QR không UPDATE snapshot)*
   - `id UUID PK`, `tenant_id UUID NOT NULL`, `snapshot_id UUID NOT NULL FK`, `reason TEXT NOT NULL`, `revoked_by UUID NOT NULL`, `revoked_at TIMESTAMPTZ NOT NULL DEFAULT NOW()`.

9. **`plg_doctpl_print_counters`** *(Atomic Copy Counter — `F-09`)*
   - `id UUID PK`, `tenant_id UUID NOT NULL`, `entity_type VARCHAR(120) NOT NULL`, `record_id UUID NOT NULL`, `template_code VARCHAR(80) NOT NULL`, `print_count INTEGER NOT NULL DEFAULT 0`, `last_printed_by UUID`, `last_printed_at TIMESTAMPTZ`.
   - **Unique**: `(tenant_id, entity_type, record_id, template_code)`.

10. **`plg_doctpl_reprint_overrides`** *(Ngoại lệ In Lại Bản Gốc `SoD`)*
    - `id UUID PK`, `tenant_id UUID NOT NULL`, `entity_type VARCHAR(120) NOT NULL`, `record_id UUID NOT NULL`, `template_code VARCHAR(80) NOT NULL`, `reason TEXT NOT NULL`, `status VARCHAR(24) NOT NULL` (`PENDING|APPROVED|REJECTED|CONSUMED`), `requested_by UUID NOT NULL`, `approved_by UUID`, `workflow_instance_id UUID`, `consumed_snapshot_id UUID`, `created_at TIMESTAMPTZ`, `decided_at TIMESTAMPTZ`.

11. **`plg_doctpl_distribution_ledger`** *(Append-only — Tầng 4)*
    - `id UUID PK`, `tenant_id UUID NOT NULL`, `branch_id UUID`, `snapshot_id UUID`, `batch_job_id UUID`, `email_log_id UUID`, `event_type VARCHAR(32) NOT NULL` (`PREVIEW_EXPORT|DOWNLOAD|PRINT_ORIGINAL|PRINT_COPY|EMAIL_QUEUED|EMAIL_SENT|EMAIL_DELIVERED|EMAIL_FAILED|EMAIL_BOUNCED|EMAIL_COMPLAINT|QR_VERIFIED|BATCH_GENERATED`), `copy_number INTEGER`, `actor_id UUID`, `ip_address VARCHAR(64)`, `user_agent VARCHAR(255)`, `reason TEXT`, `metadata JSONB NOT NULL DEFAULT '{}'`, `created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()`.

### 2.3. Nhóm Email (Provider Webhook), Batch Jobs & Chính Sách Tenant (5 bảng)

12. **`plg_doctpl_email_logs`** — Hàng đợi & Nhật ký gửi Email
    - `id UUID PK`, `tenant_id UUID NOT NULL`, `branch_id UUID`, `mail_channel_id UUID`, `snapshot_id UUID NOT NULL`, `parent_email_log_id UUID NULL`, `trigger_mode VARCHAR(24) NOT NULL` (`MANUAL|WORKFLOW_AUTO|RESEND`), `source_entity_type VARCHAR(120) NOT NULL`, `source_record_id UUID NOT NULL`, `to_addresses JSONB NOT NULL`, `cc_addresses JSONB NOT NULL DEFAULT '[]'`, `bcc_addresses JSONB NOT NULL DEFAULT '[]'`, `subject VARCHAR(500) NOT NULL`, `body_html TEXT NOT NULL`, `extra_attachments JSONB NOT NULL DEFAULT '[]'`, `status VARCHAR(24) NOT NULL` (`QUEUED|SENDING|SENT|DELIVERED|FAILED|BOUNCED|COMPLAINT`), `retry_count INTEGER NOT NULL DEFAULT 0`, `provider_message_id VARCHAR(255)`, `error_code VARCHAR(80)`, `error_detail TEXT`, **`bounce_type VARCHAR(32)`**, **`bounce_reason TEXT`**, **`delivered_at TIMESTAMPTZ`**, **`bounced_at TIMESTAMPTZ`**, `idempotency_key VARCHAR(120) NOT NULL`, `sent_by UUID`, `sent_at TIMESTAMPTZ`, `created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()`.
    - **Unique**: `(tenant_id, idempotency_key)`.

13. **`plg_doctpl_batch_jobs`** — Lệnh In gộp PDF / Xuất ZIP hàng loạt
    - `id UUID PK`, `tenant_id UUID NOT NULL`, `branch_id UUID`, `job_type VARCHAR(24) NOT NULL` (`MERGED_PDF|BULK_ZIP`), `entity_type VARCHAR(120) NOT NULL`, `template_code VARCHAR(80) NOT NULL`, `output_format VARCHAR(16) NOT NULL`, `duplex_padding BOOLEAN NOT NULL DEFAULT FALSE`, `file_name_pattern VARCHAR(200)`, `record_ids JSONB NOT NULL`, `total_count INTEGER NOT NULL`, `processed_count INTEGER NOT NULL DEFAULT 0`, `failed_count INTEGER NOT NULL DEFAULT 0`, `error_items JSONB NOT NULL DEFAULT '[]'`, `status VARCHAR(24) NOT NULL` (`QUEUED|PROCESSING|COMPLETED|PARTIAL_FAILED|FAILED`), `result_storage_key VARCHAR(512)`, `result_sha256 VARCHAR(64)`, `result_size_bytes BIGINT`, `expires_at TIMESTAMPTZ`, `requested_by UUID NOT NULL`, `created_at TIMESTAMPTZ`, `completed_at TIMESTAMPTZ`.

14. **`plg_doctpl_mail_channels`** — Cấu hình SMTP & Provider Webhook theo Tenant/Branch (`Q-S16-26`)
    - `id UUID PK`, `tenant_id UUID NOT NULL`, `scope_level VARCHAR(16) NOT NULL`, `branch_id UUID NULL`, **`provider_type VARCHAR(24) NOT NULL`** (`SYSTEM_DEFAULT|SMTP|SENDGRID|AWS_SES|MAILGUN|POSTMARK`), `host VARCHAR(255)`, `port INTEGER`, `use_tls BOOLEAN NOT NULL DEFAULT TRUE`, `username VARCHAR(255)`, `password_enc TEXT`, **`api_key_enc TEXT`**, **`webhook_channel_token VARCHAR(64) UNIQUE`**, **`webhook_secret_enc TEXT`**, **`supports_bounce_webhook BOOLEAN NOT NULL DEFAULT FALSE`**, `sender_name VARCHAR(200)`, `sender_email VARCHAR(320)`, `status VARCHAR(24) NOT NULL` (`DRAFT|PENDING_APPROVAL|ACTIVE|INACTIVE`), `created_by UUID NOT NULL`, `approved_by UUID`, `updated_at TIMESTAMPTZ`.

15. **`plg_doctpl_brand_assets`** — Logo / Con dấu / Chữ ký mẫu theo Tenant/Branch (`SoD` approval)
    - `id UUID PK`, `tenant_id UUID NOT NULL`, `scope_level VARCHAR(16) NOT NULL`, `branch_id UUID NULL`, `asset_type VARCHAR(24) NOT NULL` (`LOGO|STAMP|SIGNATURE`), `name VARCHAR(200) NOT NULL`, `storage_key VARCHAR(512) NOT NULL`, `sha256_hash VARCHAR(64) NOT NULL`, `mime_type VARCHAR(100) NOT NULL`, `status VARCHAR(24) NOT NULL` (`PENDING_APPROVAL|ACTIVE|ARCHIVED`), `created_by UUID NOT NULL`, `approved_by UUID`, `created_at TIMESTAMPTZ`.

16. **`plg_doctpl_tenant_policies`** — Chính sách `SoD` & Bảo mật cấp Tenant (`Q-S16-21`, `F-05`)
    - `id UUID PK`, `tenant_id UUID NOT NULL UNIQUE`, **`sod_mode VARCHAR(32) NOT NULL DEFAULT 'ENFORCED'`** (`ENFORCED|RELAXED_SINGLE_APPROVER`), `sod_relaxed_reason TEXT`, `mask_public_verify BOOLEAN NOT NULL DEFAULT FALSE`, `default_watermark_policy JSONB NOT NULL DEFAULT '{}'`, `updated_by UUID NOT NULL`, `updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()`.
    - **Check**: `sod_mode IN ('ENFORCED', 'RELAXED_SINGLE_APPROVER')` và `(sod_mode = 'ENFORCED' OR LENGTH(TRIM(COALESCE(sod_relaxed_reason, ''))) >= 10)`.

---

## 3. DDL mẫu cốt lõi (`V1.0.0` — RLS & Append-Only Trigger)

```sql
CREATE OR REPLACE FUNCTION fn_doctpl_prevent_mutation()
RETURNS TRIGGER AS $$
BEGIN
    RAISE EXCEPTION 'DOCTPL_IMMUTABLE_AUDIT_VIOLATION: table % is append-only', TG_TABLE_NAME
        USING ERRCODE = '42501';
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_doctpl_snapshots_immutable
    BEFORE UPDATE OR DELETE ON plg_doctpl_output_snapshots
    FOR EACH ROW EXECUTE FUNCTION fn_doctpl_prevent_mutation();

ALTER TABLE plg_doctpl_templates ENABLE ROW LEVEL SECURITY;
CREATE POLICY pol_doctpl_templates_tenant ON plg_doctpl_templates
    USING (
        tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid
        OR (scope_level = 'SYSTEM' AND is_system_readonly = TRUE)
    )
    WITH CHECK (
        tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid
        AND scope_level <> 'SYSTEM'
    );
```

---

## 4. Danh mục 2 System Seeded Templates trong Sprint 16 (`Q-S16-25`, `F-04`)

Theo quyết định `Q-S16-19` và `Q-S16-25` tại [OPENQ-S16-001](../../04_confirmation/02_OPENQ-S16-001_pre_solution_gap_analysis.md) 1.0, migration `V1.0.1__system_seeded_templates.sql` của Sprint 16 **chỉ seed 2 mẫu thuộc các plugin đã tồn tại trong repo**:

| STT | Phân hệ nguồn | `template_code` | Tên mẫu chuẩn | Chế độ & Khổ mặc định | Companion Email |
| :---: | :--- | :--- | :--- | :--- | :---: |
| 1 | `employee` (Sprint 07) | `HR_LABOR_CONTRACT` | Hợp Đồng Lao Động & Quyết Định Nhân Sự | `OFFICE_FILE` (`.docx` -> DOCX/PDF) | Có |
| 2 | `form` (Sprint 08) | `FORM_DYNAMIC_REQUEST` | Phiếu Đề Xuất Động Tổng Quát (`32` trường + Workflow) | `VISUAL_PRINT` (`A4`, PDF) | Có |

> [!NOTE]
> **Quy ước đóng góp Seed cho Sprint 13, 14, 15**: Các mẫu cho Kho (`INV_GOODS_RECEIPT`, `INV_GOODS_ISSUE`, `INV_STOCK_TRANSFER`, `INV_BARCODE_LABEL_50X30`), CRM (`CRM_QUOTATION_PROPOSAL`, `CRM_SALES_ORDER`, `CRM_B2B_CONTRACT`, `CRM_DEBT_STATEMENT`) và Mua hàng (`PUR_RFQ_REQUEST`, `PUR_PURCHASE_ORDER`, `PUR_SERVICE_ACCEPTANCE`, `PUR_SUPPLIER_RETURN_DN`) sẽ do **chính migration/bootstrap của Sprint 13, Sprint 14 và Sprint 15 đóng góp** vào `plg_doctpl_templates` & `plg_doctpl_data_sources` khi các phân hệ đó được triển khai.

---

## 5. Chiến lược Migration, Backup, Rollback & Entity Registry

- **Migration & Rollback**: `migration_policy: "COMPATIBLE"`, `rollback_strategy: "SNAPSHOT_RESTORE"`.
- **Entity Registry**: Toàn bộ **16 entities** trên được khai báo trong `plugin.json` (`entities[]`) và gắn `@RegisterEntity(pluginId = "document-template", ...)` để `EntityRegistryService` tự upsert vào `sys_entity_registry` ([Entity Registry](../../../../system/entity_registry/README.md)).

---

## 6. Lịch sử phiên bản

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-11-27 | Thiết kế 15 bảng, RLS, Trigger append-only và 14 Seed Templates | Solution Architect |
| 0.2 | 2026-11-27 | Cập nhật thành 16 bảng (thêm `plg_doctpl_tenant_policies`, cột `linked_office_doc_id`, Email Provider Webhook & bounce fields); rút `V1.0.1` về đúng 2 seed (`employee`, `form`) theo `Q-S16-25` | Solution Architect |
