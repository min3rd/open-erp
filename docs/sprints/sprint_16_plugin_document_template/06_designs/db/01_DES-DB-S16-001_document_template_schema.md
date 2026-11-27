# [DES-DB-S16-001] Thiết Kế Cơ Sở Dữ Liệu, RLS, Trigger Bất Biến & System Seed Templates (`plugins/document-template`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | DES-DB-S16-001 / Thiết kế cơ sở dữ liệu / Sprint 16 |
| Trạng thái / phiên bản / cập nhật | In Review (Self-reviewed — chờ Chủ dự án duyệt Design Ready) / 0.1 / 2026-11-27 |
| Owner / reviewer | Solution Architect / Self-reviewed (chờ Chủ dự án duyệt) |
| Đầu vào | [DES-ARCH-S16-001](../arch/01_DES-ARCH-S16-001_components_and_flows.md) 0.1, [ADR-S16-002](../../05_solutions/03_ADR-S16-002_three_tier_inheritance_and_unified_merge_context.md) 0.1, [ADR-S16-003](../../05_solutions/04_ADR-S16-003_paper_security_qr_verify_and_four_layer_audit.md) 0.1, [CONF-S16-001](../../04_confirmation/01_CONF-S16-001_sprint_16_scope_and_ac.md) 1.0 |
| Đọc trước / đọc tiếp | [DES-ARCH-S16-001](../arch/01_DES-ARCH-S16-001_components_and_flows.md) / [DES-API-S16-001](../api/01_DES-API-S16-001_document_template_api.md) |

---

## 1. Quy ước lưu trữ, cô lập Tenant & ERD tổng thể

- **Schema vật lý**: `tenant_<id8>_document_template` (tạo và migrate tự động khi cài plugin theo cơ chế Plugin Platform).
- **Cô lập Multi-Tenant (`AC-01`, `BR-D01`)**:
  - 100% bảng đều có cột `tenant_id UUID NOT NULL`.
  - Bật **PostgreSQL Row-Level Security (RLS)** kiểm tra `tenant_id = current_setting('app.tenant_id', true)::uuid` kết hợp `WHERE tenant_id = :tenantId` trong mọi truy vấn ứng dụng.
  - Dữ liệu `SYSTEM` dùng tenant chuẩn hệ thống `00000000-0000-0000-0000-000000000001` kèm cờ `is_system_readonly = TRUE`; RLS cho phép `SELECT` các bản ghi `scope_level = 'SYSTEM' AND is_system_readonly = TRUE`, nhưng chặn hoàn toàn `INSERT/UPDATE/DELETE` từ tenant thường.
- **Bảo vệ bất biến 4 tầng (`AC-21`, `BR-D16`)**: Trigger `fn_doctpl_prevent_mutation()` chặn mọi `UPDATE`/`DELETE` trên 5 bảng kiểm toán: `plg_doctpl_approval_logs`, `plg_doctpl_template_diffs`, `plg_doctpl_output_snapshots`, `plg_doctpl_output_revocations`, `plg_doctpl_distribution_ledger`.

```mermaid
erDiagram
    plg_doctpl_templates ||--o{ plg_doctpl_template_versions : "has_versions"
    plg_doctpl_template_versions ||--o{ plg_doctpl_template_diffs : "records_diff"
    plg_doctpl_template_versions ||--o{ plg_doctpl_output_snapshots : "renders"
    plg_doctpl_output_snapshots ||--o| plg_doctpl_output_revocations : "may_revoke"
    plg_doctpl_output_snapshots ||--o{ plg_doctpl_distribution_ledger : "logs_events"
    plg_doctpl_output_snapshots ||--o{ plg_doctpl_email_logs : "attaches"
    plg_doctpl_batch_jobs ||--o{ plg_doctpl_output_snapshots : "aggregates"
    plg_doctpl_templates ||--o{ plg_doctpl_runtime_param_bindings : "binds_form"
```

---

## 2. Đặc tả chi tiết 15 bảng (`V1.0.0__document_template_schema.sql`)

### 2.1. Nhóm Kho Mẫu, Phiên Bản & Form Tham Số (4 bảng)

1. **`plg_doctpl_templates`** — Định danh mẫu tài liệu (cho phép override ở từng tầng)
   - `id UUID PK`, `tenant_id UUID NOT NULL`, `template_code VARCHAR(80) NOT NULL`, `name VARCHAR(200) NOT NULL`, `module_code VARCHAR(40) NOT NULL`, `entity_type VARCHAR(120) NOT NULL`, `form_id UUID`, `scope_level VARCHAR(16) NOT NULL` (`SYSTEM|TENANT|BRANCH`), `branch_id UUID NULL`, `lang VARCHAR(10) NOT NULL DEFAULT 'vi'`, `designer_mode VARCHAR(24) NOT NULL` (`OFFICE_FILE|VISUAL_PRINT|VISUAL_LABEL`), `paper_preset VARCHAR(24) NOT NULL` (`A4|A5|K80|K58|LABEL_MM`), `is_system_readonly BOOLEAN NOT NULL DEFAULT FALSE`, `parent_template_id UUID NULL`, `active_version_id UUID NULL`, `status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE'` (`ACTIVE|ARCHIVED`), `created_by UUID`, `created_at TIMESTAMPTZ`, `updated_at TIMESTAMPTZ`.
   - **Unique Indexes**: Partial Unique Index bảo đảm không trùng bản active cùng phạm vi & ngôn ngữ:
     `uq_doctpl_tpl_scope_active ON plg_doctpl_templates (tenant_id, COALESCE(branch_id, '00000000-0000-0000-0000-000000000000'::uuid), entity_type, template_code, lang) WHERE status = 'ACTIVE'`.
   - **Check**: `scope_level = 'BRANCH'` bắt buộc `branch_id IS NOT NULL`; `scope_level IN ('SYSTEM','TENANT')` bắt buộc `branch_id IS NULL`.

2. **`plg_doctpl_template_versions`** — Phiên bản mẫu (Bản `PUBLISHED` đã dùng xuất file bị khóa bất biến — `BR-D10`)
   - `id UUID PK`, `tenant_id UUID NOT NULL`, `template_id UUID NOT NULL FK`, `version_number INTEGER NOT NULL`, `version_status VARCHAR(24) NOT NULL` (`DRAFT|PENDING_APPROVAL|PUBLISHED|REJECTED|ARCHIVED`), `source_format VARCHAR(16)` (`DOCX|XLSX|HTML_DSL`), `source_storage_key VARCHAR(512)`, `source_sha256 VARCHAR(64)`, `visual_layout JSONB`, `paper_config JSONB NOT NULL`, `signature_config JSONB`, `watermark_policy JSONB NOT NULL`, `email_template_config JSONB`, `merge_fields_used JSONB NOT NULL DEFAULT '[]'`, `validation_errors JSONB NOT NULL DEFAULT '[]'`, `block_editable_export_on_draft BOOLEAN NOT NULL DEFAULT TRUE`, `track_reprint_copy BOOLEAN NOT NULL DEFAULT TRUE`, `enable_qr_verification BOOLEAN NOT NULL DEFAULT TRUE`, `change_note VARCHAR(500)`, `is_locked_immutable BOOLEAN NOT NULL DEFAULT FALSE`, `created_by UUID NOT NULL`, `approved_by UUID`, `published_at TIMESTAMPTZ`, `created_at TIMESTAMPTZ`, `updated_at TIMESTAMPTZ`.
   - **Unique**: `(tenant_id, template_id, version_number)`.

3. **`plg_doctpl_runtime_param_bindings`** — Gắn Form Tham số từ `plugins/form` theo 3 tầng (`AC-22`)
   - `id UUID PK`, `tenant_id UUID NOT NULL`, `template_code VARCHAR(80) NOT NULL`, `entity_type VARCHAR(120) NOT NULL`, `scope_level VARCHAR(16) NOT NULL`, `branch_id UUID NULL`, `form_id UUID NOT NULL`, `pinned_form_version INTEGER NULL`, `system_locked_fields JSONB NOT NULL DEFAULT '[]'`, `is_active BOOLEAN NOT NULL DEFAULT TRUE`, `created_by UUID`, `updated_at TIMESTAMPTZ`.

4. **`plg_doctpl_data_sources`** — Hợp đồng ánh xạ nguồn dữ liệu cho Consumer S13/S14/S15 (`ADR-S16-002`)
   - `id UUID PK`, `tenant_id UUID NOT NULL`, `plugin_key VARCHAR(64) NOT NULL`, `entity_type VARCHAR(120) NOT NULL`, `header_query_id VARCHAR(120) NOT NULL`, `lines_query_id VARCHAR(120)`, `field_mapping JSONB NOT NULL`, `schema_fields JSONB NOT NULL DEFAULT '[]'`, `is_active BOOLEAN NOT NULL DEFAULT TRUE`, `updated_at TIMESTAMPTZ`.
   - **Unique**: `(tenant_id, entity_type)`.

### 2.2. Nhóm Bảo Mật Bản Giấy, Bộ Đếm In & Kiểm Toán 4 Tầng Bất Biến (7 bảng)

5. **`plg_doctpl_approval_logs`** *(Append-only — Tầng 1)*
   - `id UUID PK`, `tenant_id UUID NOT NULL`, `target_type VARCHAR(32) NOT NULL` (`TEMPLATE_VERSION|REPRINT_OVERRIDE|MAIL_CHANNEL|BRAND_ASSET`), `target_id UUID NOT NULL`, `workflow_instance_id UUID`, `action VARCHAR(24) NOT NULL` (`SUBMIT|APPROVE|REJECT|ARCHIVE`), `maker_user_id UUID NOT NULL`, `checker_user_id UUID`, `comment TEXT`, `created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()`.

6. **`plg_doctpl_template_diffs`** *(Append-only — Tầng 2)*
   - `id UUID PK`, `tenant_id UUID NOT NULL`, `template_id UUID NOT NULL`, `from_version_id UUID`, `to_version_id UUID NOT NULL`, `changed_fields JSONB NOT NULL`, `before_json JSONB`, `after_json JSONB NOT NULL`, `before_blob_sha256 VARCHAR(64)`, `after_blob_sha256 VARCHAR(64)`, `actor_id UUID NOT NULL`, `created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()`.

7. **`plg_doctpl_output_snapshots`** *(Append-only — Tầng 3, `SHA-256` & `QR Verify`)*
   - `id UUID PK`, `tenant_id UUID NOT NULL`, `branch_id UUID`, `source_plugin_key VARCHAR(64) NOT NULL`, `source_entity_type VARCHAR(120) NOT NULL`, `source_record_id UUID NOT NULL`, `source_doc_code VARCHAR(100)`, `source_status VARCHAR(40) NOT NULL`, `source_fingerprint_sha256 VARCHAR(64) NOT NULL`, `template_id UUID NOT NULL`, `template_version_id UUID NOT NULL`, `template_version_number INTEGER NOT NULL`, `form_id UUID`, `form_version INTEGER`, `runtime_params_data JSONB NOT NULL DEFAULT '{}'`, `output_format VARCHAR(16) NOT NULL` (`PDF|DOCX|XLSX|HTML`), `action_mode VARCHAR(24) NOT NULL` (`EXPORT|PRINT|EMAIL_ATTACHMENT|BATCH`), `watermark_applied VARCHAR(32) NOT NULL` (`NONE|DRAFT|PENDING_APPROVAL|CANCELLED|COPY_N`), `copy_number INTEGER NOT NULL DEFAULT 0`, `is_official_original BOOLEAN NOT NULL DEFAULT FALSE`, `page_count INTEGER NOT NULL DEFAULT 1`, `file_size_bytes BIGINT NOT NULL`, `sha256_hash VARCHAR(64) NOT NULL`, `storage_key VARCHAR(512) NOT NULL`, `qr_verify_token_hash VARCHAR(64)`, `reprint_override_id UUID`, `created_by UUID NOT NULL`, `created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()`.
   - **Indexes**: `(tenant_id, source_entity_type, source_record_id, created_at DESC)`, `(tenant_id, qr_verify_token_hash)`, `(tenant_id, sha256_hash)`.

8. **`plg_doctpl_output_revocations`** *(Append-only — thu hồi QR mà không UPDATE snapshot)*
   - `id UUID PK`, `tenant_id UUID NOT NULL`, `snapshot_id UUID NOT NULL FK`, `reason TEXT NOT NULL`, `revoked_by UUID NOT NULL`, `revoked_at TIMESTAMPTZ NOT NULL DEFAULT NOW()`.

9. **`plg_doctpl_print_counters`** *(Atomic Copy Counter)*
   - `id UUID PK`, `tenant_id UUID NOT NULL`, `entity_type VARCHAR(120) NOT NULL`, `record_id UUID NOT NULL`, `template_code VARCHAR(80) NOT NULL`, `print_count INTEGER NOT NULL DEFAULT 0`, `last_printed_by UUID`, `last_printed_at TIMESTAMPTZ`.
   - **Unique**: `(tenant_id, entity_type, record_id, template_code)`.

10. **`plg_doctpl_reprint_overrides`** *(Ngoại lệ In Lại Bản Gốc `SoD`)*
    - `id UUID PK`, `tenant_id UUID NOT NULL`, `entity_type VARCHAR(120) NOT NULL`, `record_id UUID NOT NULL`, `template_code VARCHAR(80) NOT NULL`, `reason TEXT NOT NULL`, `status VARCHAR(24) NOT NULL` (`PENDING|APPROVED|REJECTED|CONSUMED`), `requested_by UUID NOT NULL`, `approved_by UUID`, `workflow_instance_id UUID`, `consumed_snapshot_id UUID`, `created_at TIMESTAMPTZ`, `decided_at TIMESTAMPTZ`.

11. **`plg_doctpl_distribution_ledger`** *(Append-only — Tầng 4)*
    - `id UUID PK`, `tenant_id UUID NOT NULL`, `branch_id UUID`, `snapshot_id UUID`, `batch_job_id UUID`, `email_log_id UUID`, `event_type VARCHAR(32) NOT NULL` (`PREVIEW_EXPORT|DOWNLOAD|PRINT_ORIGINAL|PRINT_COPY|EMAIL_QUEUED|EMAIL_SENT|EMAIL_FAILED|QR_VERIFIED|BATCH_GENERATED`), `copy_number INTEGER`, `actor_id UUID`, `ip_address VARCHAR(64)`, `user_agent VARCHAR(255)`, `reason TEXT`, `metadata JSONB NOT NULL DEFAULT '{}'`, `created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()`.

### 2.3. Nhóm Email, Batch Jobs & Cấu hình Tenant/Branch (4 bảng)

12. **`plg_doctpl_email_logs`** — Hàng đợi & Nhật ký gửi Email
    - `id UUID PK`, `tenant_id UUID NOT NULL`, `branch_id UUID`, `snapshot_id UUID NOT NULL`, `parent_email_log_id UUID NULL`, `trigger_mode VARCHAR(24) NOT NULL` (`MANUAL|WORKFLOW_AUTO|RESEND`), `source_entity_type VARCHAR(120) NOT NULL`, `source_record_id UUID NOT NULL`, `to_addresses JSONB NOT NULL`, `cc_addresses JSONB NOT NULL DEFAULT '[]'`, `bcc_addresses JSONB NOT NULL DEFAULT '[]'`, `subject VARCHAR(500) NOT NULL`, `body_html TEXT NOT NULL`, `extra_attachments JSONB NOT NULL DEFAULT '[]'`, `status VARCHAR(24) NOT NULL` (`QUEUED|SENDING|SENT|FAILED|BOUNCED`), `retry_count INTEGER NOT NULL DEFAULT 0`, `provider_message_id VARCHAR(255)`, `error_code VARCHAR(80)`, `error_detail TEXT`, `idempotency_key VARCHAR(120) NOT NULL`, `sent_by UUID`, `sent_at TIMESTAMPTZ`, `created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()`.
    - **Unique**: `(tenant_id, idempotency_key)`.

13. **`plg_doctpl_batch_jobs`** — Lệnh In gộp PDF / Xuất ZIP hàng loạt
    - `id UUID PK`, `tenant_id UUID NOT NULL`, `branch_id UUID`, `job_type VARCHAR(24) NOT NULL` (`MERGED_PDF|BULK_ZIP`), `entity_type VARCHAR(120) NOT NULL`, `template_code VARCHAR(80) NOT NULL`, `output_format VARCHAR(16) NOT NULL`, `duplex_padding BOOLEAN NOT NULL DEFAULT FALSE`, `file_name_pattern VARCHAR(200)`, `record_ids JSONB NOT NULL`, `total_count INTEGER NOT NULL`, `processed_count INTEGER NOT NULL DEFAULT 0`, `failed_count INTEGER NOT NULL DEFAULT 0`, `error_items JSONB NOT NULL DEFAULT '[]'`, `status VARCHAR(24) NOT NULL` (`QUEUED|PROCESSING|COMPLETED|PARTIAL_FAILED|FAILED`), `result_storage_key VARCHAR(512)`, `result_sha256 VARCHAR(64)`, `result_size_bytes BIGINT`, `expires_at TIMESTAMPTZ`, `requested_by UUID NOT NULL`, `created_at TIMESTAMPTZ`, `completed_at TIMESTAMPTZ`.

14. **`plg_doctpl_mail_channels`** — Cấu hình SMTP theo Tenant/Branch (`SoD` approval)
    - `id UUID PK`, `tenant_id UUID NOT NULL`, `scope_level VARCHAR(16) NOT NULL`, `branch_id UUID NULL`, `provider_type VARCHAR(24) NOT NULL` (`SYSTEM_DEFAULT|SMTP`), `host VARCHAR(255)`, `port INTEGER`, `use_tls BOOLEAN NOT NULL DEFAULT TRUE`, `username VARCHAR(255)`, `password_enc TEXT`, `sender_name VARCHAR(200)`, `sender_email VARCHAR(320)`, `status VARCHAR(24) NOT NULL` (`DRAFT|PENDING_APPROVAL|ACTIVE|INACTIVE`), `created_by UUID NOT NULL`, `approved_by UUID`, `updated_at TIMESTAMPTZ`.

15. **`plg_doctpl_brand_assets`** — Logo / Con dấu / Chữ ký mẫu theo Tenant/Branch (`SoD` approval)
    - `id UUID PK`, `tenant_id UUID NOT NULL`, `scope_level VARCHAR(16) NOT NULL`, `branch_id UUID NULL`, `asset_type VARCHAR(24) NOT NULL` (`LOGO|STAMP|SIGNATURE`), `name VARCHAR(200) NOT NULL`, `storage_key VARCHAR(512) NOT NULL`, `sha256_hash VARCHAR(64) NOT NULL`, `mime_type VARCHAR(100) NOT NULL`, `status VARCHAR(24) NOT NULL` (`PENDING_APPROVAL|ACTIVE|ARCHIVED`), `created_by UUID NOT NULL`, `approved_by UUID`, `created_at TIMESTAMPTZ`.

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

-- Áp dụng cho 5 bảng bất biến (ví dụ minh họa cho output_snapshots)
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

## 4. Danh mục 14 System Seeded Templates (`V1.0.1__system_seeded_templates.sql`)

| STT | Phân hệ | `template_code` | Tên mẫu chuẩn | Chế độ & Khổ mặc định | Companion Email |
| :---: | :--- | :--- | :--- | :--- | :---: |
| 1 | `inventory` (S13) | `INV_GOODS_RECEIPT` | Phiếu Nhập Kho & Kiểm định QC (TT200) | `VISUAL_PRINT` (`A4`, PDF/XLSX) | Có |
| 2 | `inventory` (S13) | `INV_GOODS_ISSUE` | Phiếu Xuất Kho & Picking List | `VISUAL_PRINT` (`A4`/`A5`, PDF) | Có |
| 3 | `inventory` (S13) | `INV_STOCK_TRANSFER` | Phiếu Điều Chuyển Kho & Biên Bản Kiểm Kê | `VISUAL_PRINT` (`A4`, PDF) | Không |
| 4 | `inventory` (S13) | `INV_BARCODE_LABEL_50X30` | Tem Nhãn Mã Vạch / QR Lô-HSD-Serial | `VISUAL_LABEL` (`50x30 mm`, Barcode 1D/QR) | Không |
| 5 | `crm` (S14) | `CRM_QUOTATION_PROPOSAL` | Báo Giá Khách Hàng (kèm ảnh SP & VietQR) | `VISUAL_PRINT` (`A4`, PDF) | Có |
| 6 | `crm` (S14) | `CRM_SALES_ORDER` | Đơn Đặt Hàng Bán (`Sales Order`) | `VISUAL_PRINT` (`A4`/`K80`, PDF) | Có |
| 7 | `crm` (S14) | `CRM_B2B_CONTRACT` | Hợp Đồng Kinh Tế B2B Chuẩn | `OFFICE_FILE` (`.docx` -> DOCX/PDF) | Có |
| 8 | `crm` (S14) | `CRM_DEBT_STATEMENT` | Thông Báo Công Nợ & Đề Nghị Thanh Toán (`VietQR`) | `VISUAL_PRINT` (`A4`, PDF/XLSX) | Có |
| 9 | `purchasing` (S15) | `PUR_RFQ_REQUEST` | Thư Mời Chào Giá (`RFQ`) | `VISUAL_PRINT` (`A4`, PDF/XLSX) | Có |
| 10 | `purchasing` (S15) | `PUR_PURCHASE_ORDER` | Đơn Đặt Hàng Mua (`PO / Blanket Release`) | `VISUAL_PRINT` (`A4`, PDF) | Có |
| 11 | `purchasing` (S15) | `PUR_SERVICE_ACCEPTANCE` | Biên Bản Nghiệm Thu Dịch Vụ (`SES`) | `VISUAL_PRINT` (`A4`, PDF) | Có |
| 12 | `purchasing` (S15) | `PUR_SUPPLIER_RETURN_DN` | Phiếu Trả Hàng NCC & `Debit Note` | `VISUAL_PRINT` (`A4`, PDF) | Có |
| 13 | `employee` (S07) | `HR_LABOR_CONTRACT` | Hợp Đồng Lao Động & Quyết Định Nhân Sự | `OFFICE_FILE` (`.docx` -> DOCX/PDF) | Có |
| 14 | `form` (S08) | `FORM_DYNAMIC_REQUEST` | Phiếu Đề Xuất Động Tổng Quát (`32` trường + Workflow) | `VISUAL_PRINT` (`A4`, PDF) | Có |

---

## 5. Chiến lược Migration, Backup, Rollback & Entity Registry

- **Migration & Rollback**: Khai báo `migration_policy: "COMPATIBLE"` và `rollback_strategy: "SNAPSHOT_RESTORE"` trong `plugin.json`. Trước khi nâng cấp schema, Plugin Manager chụp snapshot DB và bucket MinIO theo quy chuẩn Sprint 03/06.
- **Entity Registry**: Cả 15 entity trên được khai báo trong `plugin.json` (`entities[]`) và gắn `@RegisterEntity(pluginId = "document-template", ...)` để `EntityRegistryService` tự upsert vào `sys_entity_registry` (xem [Entity Registry](../../../../system/entity_registry/README.md)). Không tự ý thêm bất kỳ truy vấn `WRITE` chéo plugin nào.

---

## 6. Lịch sử phiên bản

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-11-27 | Thiết kế chi tiết 15 bảng, RLS, Trigger append-only và danh mục 14 System Seeded Templates | Solution Architect |
