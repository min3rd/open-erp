# [DES-DB-S16-001] Thiết Kế Cơ Sở Dữ Liệu, RLS, Trigger Bất Biến & System Seed Templates (`plugins/document-template`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | DES-DB-S16-001 / Thiết kế cơ sở dữ liệu / Sprint 16 |
| Trạng thái / phiên bản / cập nhật | Design Ready — Pending Owner Approval (Self-reviewed; `DR-S16-01/05/07/08` đã đóng ở mức tài liệu, chờ review độc lập) / 0.4 / 2026-12-05 |
| Owner / reviewer | Solution Architect / Self-reviewed (chờ Chủ dự án duyệt) |
| Đầu vào | [DES-ARCH-S16-001](../arch/01_DES-ARCH-S16-001_components_and_flows.md) 0.3, [ADR-S16-002](../../05_solutions/03_ADR-S16-002_three_tier_inheritance_and_unified_merge_context.md)–[ADR-S16-004](../../05_solutions/05_ADR-S16-004_async_batch_kafka_and_mail_merge_outbox.md) 0.2, [OPENQ-S16-001](../../04_confirmation/02_OPENQ-S16-001_pre_solution_gap_analysis.md) 1.0 |
| Đọc trước / đọc tiếp | [DES-ARCH-S16-001](../arch/01_DES-ARCH-S16-001_components_and_flows.md) / [DES-API-S16-001](../api/01_DES-API-S16-001_document_template_api.md) |

---

## 1. Quy ước lưu trữ, cô lập Tenant & ERD tổng thể (16 bảng)

### 1.1. Quyết định topology lưu trữ (`DR-S16-01` — Closed)

**Topology được chọn: Schema-per-(Tenant, Plugin)** theo đúng cơ chế nền tảng đang chạy, **không dùng shared schema** cho plugin này.

| Hạng mục | Quyết định & căn cứ |
| :--- | :--- |
| Tên schema vật lý | `tenant_<id8>_document_template`, trong đó `<id8>` là 8 ký tự đầu UUID tenant không dấu gạch nối. Đây là kết quả của `TenantDatasourceService.ensureDatasource(tenantId, "document-template")` (`src/backend/.../datasource/TenantDatasourceService.java`) và `openerp.plugin.datasource.schema-prefix=tenant_`. |
| Provisioning | Core `PluginSchemaBootstrap` tạo schema + role `<schema>_app` khi plugin ở trạng thái `ACTIVE` trong `tenant_plugins`, rồi chạy migration trong `plugin.json.migrations[]` bằng `PluginMigrationExecutor`. Plugin container **không** chạy Flyway và không giữ credential DB. |
| Cô lập nhiều lớp | Schema riêng + role least-privilege (REVOKE `public`) là lớp 1; mọi bảng vẫn có `tenant_id UUID NOT NULL` + RLS `tenant_id = current_setting('app.tenant_id', true)::uuid` là lớp 2; mọi API lấy tenant từ `TenantContext`/service token đã xác thực là lớp 3. |
| SYSTEM seed | Mỗi schema tenant nhận bản sao SYSTEM seed idempotent do `V1.0.1` chạy trong chính schema đó. Vì schema đã cô lập theo tenant, bản ghi SYSTEM dùng **chính `tenant_id` của schema** + `scope_level = 'SYSTEM'` + `is_system_readonly = TRUE`; **không** dùng UUID system xuyên schema (UUID `00000000-0000-0000-0000-000000000001` chỉ dành cho catalog/tenant platform). RLS thuần tenant; `WITH CHECK` chặn tenant ghi bản `SYSTEM`. |
| Thứ tự migration | `V9.1.0` (Core slot) → `V1.0.0__document_template_schema.sql` (16 bảng, index, RLS, trigger) → `V1.0.1__system_seeded_templates.sql` (2 seed) → `PluginEntityRegistrar` đăng ký 16 entity. Không migration nào phụ thuộc schema của plugin khác. |
| Rollback / backup | `rollback_strategy = SNAPSHOT_RESTORE`: trước mỗi lần nâng version, `pg_dump -n tenant_<id8>_document_template -Fc`; rollback = dừng plugin, restore dump vào đúng schema, set `installed_version` cũ trong `tenant_plugins`. Gỡ plugin **không** `DROP SCHEMA` (giữ dữ liệu/audit); purge chỉ qua quy trình backup + `DROP SCHEMA ... CASCADE` có phê duyệt. Chi tiết lệnh tại §5. |

> [!IMPORTANT]
> Vì mỗi tenant có schema riêng, **không** tồn tại một bảng SYSTEM dùng chung toàn hệ thống. “SYSTEM” là một tầng logic được seed lặp lại trong từng schema; khi nâng cấp seed phải bump `V1.0.x` và dùng `ON CONFLICT DO UPDATE` chỉ trên bản ghi `is_system_readonly = TRUE`. Trigger `fn_doctpl_guard_system_seed()` chỉ cho role **sở hữu schema** (Core migration) sửa seed; tenant runtime role `<schema>_app` không phải owner nên bị chặn — không dùng GUC hay cờ do client điều khiển.

- **Cô lập Multi-Tenant (`AC-01`, `BR-D01`)**:
  - Toàn bộ **16 bảng** đều có `tenant_id UUID NOT NULL` và bật **PostgreSQL Row-Level Security (RLS)** kiểm tra `tenant_id = current_setting('app.tenant_id', true)::uuid`.
  - Dữ liệu `SYSTEM` nằm trong schema tenant với `tenant_id` của chính tenant, `scope_level = 'SYSTEM'` và `is_system_readonly = TRUE` (chỉ đọc từ phía tenant).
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
   - **Unique Index**: `uq_doctpl_tpl_scope_active ON plg_doctpl_templates (tenant_id, scope_level, COALESCE(branch_id, '00000000-0000-0000-0000-000000000000'::uuid), entity_type, template_code, lang) WHERE status = 'ACTIVE'` — bắt buộc có `scope_level` để `SYSTEM`, `TENANT` và từng `BRANCH` cùng `template_code` tồn tại song song (nếu thiếu, Tenant không thể override SYSTEM).
   - **Check**: `(scope_level = 'BRANCH' AND branch_id IS NOT NULL) OR (scope_level IN ('SYSTEM','TENANT') AND branch_id IS NULL)`.

2. **`plg_doctpl_template_versions`** — Phiên bản mẫu (Bản `PUBLISHED` đã dùng xuất file bị khóa bất biến — `BR-D10`)
   - `id UUID PK`, `tenant_id UUID NOT NULL`, `template_id UUID NOT NULL FK`, `version_number INTEGER NOT NULL`, `version_status VARCHAR(24) NOT NULL` (`DRAFT|PENDING_APPROVAL|PUBLISHED|REJECTED|ARCHIVED`), `source_format VARCHAR(16)` (`DOCX|XLSX|HTML_DSL`), `source_storage_key VARCHAR(512)`, `source_sha256 VARCHAR(64)`, **`linked_office_doc_id UUID NULL`**, **`linked_office_doc_version INTEGER NULL`** *(ủy thác S12 `Q-S16-24`)*, `visual_layout JSONB`, `paper_config JSONB NOT NULL`, `signature_config JSONB`, `watermark_policy JSONB NOT NULL`, `email_template_config JSONB`, `merge_fields_used JSONB NOT NULL DEFAULT '[]'`, `validation_errors JSONB NOT NULL DEFAULT '[]'`, `block_editable_export_on_draft BOOLEAN NOT NULL DEFAULT TRUE`, `track_reprint_copy BOOLEAN NOT NULL DEFAULT TRUE`, `enable_qr_verification BOOLEAN NOT NULL DEFAULT TRUE`, `change_note VARCHAR(500)`, `is_locked_immutable BOOLEAN NOT NULL DEFAULT FALSE`, **`is_system_readonly BOOLEAN NOT NULL DEFAULT FALSE`**, `created_by UUID NOT NULL`, `approved_by UUID`, `published_at TIMESTAMPTZ`, `created_at TIMESTAMPTZ`, `updated_at TIMESTAMPTZ`.
   - **Unique**: `(tenant_id, template_id, version_number)`.

3. **`plg_doctpl_runtime_param_bindings`** — Gắn Form Tham số từ `plugins/form` theo 3 tầng (`AC-22`)
   - `id UUID PK`, `tenant_id UUID NOT NULL`, `template_code VARCHAR(80) NOT NULL`, `entity_type VARCHAR(120) NOT NULL`, `scope_level VARCHAR(16) NOT NULL`, `branch_id UUID NULL`, `form_id UUID NOT NULL`, `pinned_form_version INTEGER NULL`, `system_locked_fields JSONB NOT NULL DEFAULT '[]'`, `is_active BOOLEAN NOT NULL DEFAULT TRUE`, `created_by UUID`, `updated_at TIMESTAMPTZ`.
   - **Unique active**: `(tenant_id, scope_level, COALESCE(branch_id, '00000000-0000-0000-0000-000000000000'::uuid), template_code, entity_type) WHERE is_active = TRUE`; **Check**: `(scope_level = 'BRANCH' AND branch_id IS NOT NULL) OR (scope_level IN ('SYSTEM','TENANT') AND branch_id IS NULL)`. Resolve 3 tầng không được trả >1 binding active cho cùng khóa.

4. **`plg_doctpl_data_sources`** — Binding nguồn dữ liệu **theo phiên bản mẫu** cho Consumer (`ADR-S16-002`, `DR-S16-08`)
   - `id UUID PK`, `tenant_id UUID NOT NULL`, `template_id UUID NOT NULL`, `template_version_id UUID NOT NULL`, `source_key VARCHAR(64) NOT NULL`, `source_kind VARCHAR(16) NOT NULL` (`ENTITY|FORM|WORKFLOW|PARAM|COMPUTED`), `plugin_key VARCHAR(64) NOT NULL`, `entity_type VARCHAR(120) NOT NULL`, `named_query_id VARCHAR(160) NOT NULL`, `query_version INTEGER NOT NULL`, `schema_hash VARCHAR(64) NOT NULL`, `cardinality VARCHAR(8) NOT NULL` (`ONE|MANY`), `join_type VARCHAR(8) NULL` (`INNER` / `LEFT`), `join_path JSONB NOT NULL DEFAULT '[]'`, `field_aliases JSONB NOT NULL DEFAULT '{}'`, `field_schema JSONB NOT NULL DEFAULT '[]'`, `default_sort JSONB NOT NULL DEFAULT '[]'`, `max_rows INTEGER NOT NULL DEFAULT 1000`, `timeout_ms INTEGER NOT NULL DEFAULT 5000`, `is_required BOOLEAN NOT NULL DEFAULT FALSE`, `on_missing VARCHAR(16) NOT NULL DEFAULT 'FAIL'` (`FAIL|EMPTY`), `status VARCHAR(16) NOT NULL DEFAULT 'DRAFT'` (`DRAFT|VALIDATED|STALE|DISABLED`), `validation_errors JSONB NOT NULL DEFAULT '[]'`, `provenance_policy JSONB NOT NULL DEFAULT '{}'`, **`is_system_readonly BOOLEAN NOT NULL DEFAULT FALSE`**, `row_version INTEGER NOT NULL DEFAULT 0`, `created_by UUID NOT NULL`, `updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()`.
   - **Unique**: `(tenant_id, template_version_id, source_key)` — một mẫu có thể khai báo nhiều nguồn `ONE`/`MANY`, không còn ràng buộc đơn nguồn theo `entity_type`.

### 2.1a. Hợp đồng nhiều nguồn dữ liệu trên một phiên bản mẫu (`AC-03`, `AC-15`, `AC-22`, `DR-S16-08` — Closed)

`plg_doctpl_data_sources` là binding theo `template_version_id` và `source_key`, không phải descriptor đơn nguồn theo `entity_type`. Một phiên bản mẫu có thể khai báo nhiều nguồn `ONE` và `MANY`; nguồn chỉ được dùng khi `status = 'VALIDATED'` và `schema_hash`/`query_version` còn khớp manifest hiện hành.

**DDL ràng buộc & index bắt buộc (`V1.0.0`):**

```sql
ALTER TABLE plg_doctpl_data_sources
  ADD CONSTRAINT ck_doctpl_ds_cardinality CHECK (cardinality IN ('ONE','MANY')),
  ADD CONSTRAINT ck_doctpl_ds_join CHECK (
      (cardinality = 'ONE' AND join_type IS NULL AND join_path = '[]'::jsonb)
      OR (cardinality = 'MANY' AND join_type IN ('INNER','LEFT') AND jsonb_array_length(join_path) BETWEEN 1 AND 3)
  ),
  ADD CONSTRAINT ck_doctpl_ds_status CHECK (status IN ('DRAFT','VALIDATED','STALE','DISABLED')),
  ADD CONSTRAINT ck_doctpl_ds_missing CHECK (on_missing IN ('FAIL','EMPTY')),
  ADD CONSTRAINT ck_doctpl_ds_limits CHECK (max_rows BETWEEN 1 AND 50000 AND timeout_ms BETWEEN 200 AND 30000),
  ADD CONSTRAINT ck_doctpl_ds_query CHECK (
      named_query_id ~ '^[a-z0-9_-]+\.[a-z0-9_.]+$' AND query_version >= 1
  ),
  ADD CONSTRAINT ck_doctpl_ds_schema_hash CHECK (schema_hash ~ '^[a-f0-9]{64}$');

CREATE UNIQUE INDEX uq_doctpl_ds_version_source
  ON plg_doctpl_data_sources (tenant_id, template_version_id, source_key);
CREATE INDEX idx_doctpl_ds_version_status
  ON plg_doctpl_data_sources (tenant_id, template_version_id, status);
CREATE INDEX idx_doctpl_ds_query
  ON plg_doctpl_data_sources (tenant_id, plugin_key, named_query_id, query_version);

ALTER TABLE plg_doctpl_data_sources ENABLE ROW LEVEL SECURITY;
CREATE POLICY pol_doctpl_ds_tenant ON plg_doctpl_data_sources
  USING (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid)
  WITH CHECK (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid);
```

**Quy tắc ngữ nghĩa bắt buộc:**

| Thuộc tính | Quy tắc |
| :--- | :--- |
| `source_key`, `source_kind`, `plugin_key` | Định danh ổn định, `[a-z][a-z0-9_]{1,63}`; unique trong `(tenant_id, template_version_id)`; `plugin_key` phải có entity/query tương ứng trong Entity Registry và manifest plugin đó. |
| `named_query_id`, `query_version`, `schema_hash` | Chỉ named query `mode: READ` nằm trong allowlist `doctpl.grpc.allowed-queries`; `query_version`/`schema_hash` lấy từ `PluginDataServiceGrpc` descriptor và bị pin tại thời điểm Validate. Lệch hash ⇒ `status = STALE`, Publish bị chặn. |
| `cardinality`, `join_type`, `join_path` | `ONE` trả scalar/object và không có join; `MANY` trả mảng, bắt buộc `default_sort` xác định và `max_rows`. Join chỉ `INNER` / `LEFT`, path tối đa 3 cấp, mỗi cấp tham chiếu `source_key.field` đã khai báo; join vòng hoặc thiếu khóa ⇒ lỗi compile, không tự bỏ qua. |
| `field_aliases`, `field_schema` | Alias toàn cục trong một version; trùng alias hoặc trùng `field_path` là `DOCTPL_DATA_SOURCE_ALIAS_CONFLICT`. `field_schema` là mảng field descriptor (xem `ADR-S16-002` §2.2a); mọi field template dùng phải có trong schema. |
| `max_rows`, `timeout_ms`, `on_missing` | `MANY` bắt buộc `pageThrough` tới exhaustion trong `max_rows`; vượt ⇒ `DOCTPL_DATA_SOURCE_ROW_LIMIT_EXCEEDED`. Timeout/circuit-breaker: nguồn bắt buộc ⇒ `FAIL`; nguồn tùy chọn và `on_missing = EMPTY` ⇒ trả rỗng có ghi chú provenance. Không cắt cụt âm thầm. |
| RLS & branch authorization | Mọi truy vấn chạy dưới `app.tenant_id` đã xác thực; `branch_id` trong plan phải nằm trong `effectiveBranchIds` của người dùng. Descriptor không chứa `tenant_id`/`branch_id` do client tự chọn ngoài ngữ cảnh đã kiểm tra. |
| `row_version` | Optimistic concurrency cho `PUT`; request phải gửi `If-Match`/`row_version`, lệch trả `409 DOCTPL_DATA_SOURCE_VERSION_CONFLICT`. |

**Ví dụ execution plan đã compile (dùng lại cho validate/preview/render/email):**

```json
{
  "plan_id": "de1f00b2-48c0-4d9f-a6d2-2f7a3f00c001",
  "template_version_id": "0b6d2a11-3a4e-4a91-9d2a-6f2b6f3c0001",
  "as_of": "2026-12-05T09:30:00Z",
  "query_manifest_version": "2026-12-05.1",
  "sources": [
    {
      "source_key": "order",
      "source_kind": "ENTITY",
      "plugin_key": "purchasing",
      "named_query_id": "purchasing.po.get",
      "query_version": 3,
      "schema_hash": "9b7c...e1",
      "cardinality": "ONE",
      "join_type": null,
      "max_rows": 1,
      "timeout_ms": 3000,
      "on_missing": "FAIL",
      "params": { "id": "$record.id" }
    },
    {
      "source_key": "lines",
      "source_kind": "ENTITY",
      "plugin_key": "purchasing",
      "named_query_id": "purchasing.po.lines.list",
      "query_version": 5,
      "schema_hash": "3ad0...77",
      "cardinality": "MANY",
      "join_type": "INNER",
      "join_path": [{ "from": "lines.po_id", "to": "order.id" }],
      "default_sort": [{ "field": "line_no", "direction": "ASC" }],
      "max_rows": 500,
      "timeout_ms": 8000,
      "on_missing": "FAIL",
      "params": { "po_id": "$order.id", "page": "$cursor.page", "size": "$cursor.size" }
    },
    {
      "source_key": "approval",
      "source_kind": "WORKFLOW",
      "plugin_key": "workflow",
      "named_query_id": "workflow.instance.list",
      "query_version": 2,
      "schema_hash": "c11a...09",
      "cardinality": "MANY",
      "join_type": "LEFT",
      "join_path": [{ "from": "approval.source_ref", "to": "order.id" }],
      "default_sort": [{ "field": "acted_at", "direction": "ASC" }],
      "max_rows": 100,
      "timeout_ms": 4000,
      "on_missing": "EMPTY",
      "params": { "source_ref": "$order.id" }
    }
  ],
  "total_row_budget": 2000,
  "plan_hash": "sha256:5d0c…"
}
```

`plan_hash` được tính trên JSON canonical (sort key, bỏ field runtime) và lưu vào snapshot; preview/render/email chỉ tái sử dụng plan khi hash và `as_of` khớp. Negative test bắt buộc: nguồn không tồn tại, sai schema hash, alias trùng, join thiếu, vượt `max_rows`, timeout, `branch_id` ngoài quyền, và record thuộc tenant khác.

`plg_doctpl_output_snapshots` phải lưu provenance manifest bất biến: `source_key`, `query_version`, `schema_hash`, row count, record IDs và fingerprint từng nguồn. Manifest này là căn cứ giải thích lineage/QR `STALE_MODIFIED`; preview/render/email của cùng một lần thực thi dùng cùng `as_of`/source versions.

### 2.2. Nhóm Bảo Mật Bản Giấy, Bộ Đếm In & Kiểm Toán 4 Tầng Bất Biến (7 bảng)

5. **`plg_doctpl_approval_logs`** *(Append-only — Tầng 1)*
   - `id UUID PK`, `tenant_id UUID NOT NULL`, `target_type VARCHAR(32) NOT NULL` (`TEMPLATE_VERSION|REPRINT_OVERRIDE|MAIL_CHANNEL|BRAND_ASSET|TENANT_POLICY`), `target_id UUID NOT NULL`, `workflow_instance_id UUID`, `action VARCHAR(24) NOT NULL` (`SUBMIT|APPROVE / REJECT|ARCHIVE|SOD_RELAXED|SOD_ENFORCED`), `maker_user_id UUID NOT NULL`, `checker_user_id UUID`, `comment TEXT`, `created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()`.

6. **`plg_doctpl_template_diffs`** *(Append-only — Tầng 2)*
   - `id UUID PK`, `tenant_id UUID NOT NULL`, `template_id UUID NOT NULL`, `from_version_id UUID`, `to_version_id UUID NOT NULL`, `changed_fields JSONB NOT NULL`, `before_json JSONB`, `after_json JSONB NOT NULL`, `before_blob_sha256 VARCHAR(64)`, `after_blob_sha256 VARCHAR(64)`, `actor_id UUID NOT NULL`, `created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()`.

7. **`plg_doctpl_output_snapshots`** *(Append-only — Tầng 3, `SHA-256` & `QR Verify`)*
   - `id UUID PK`, `tenant_id UUID NOT NULL`, `branch_id UUID`, `source_plugin_key VARCHAR(64) NOT NULL`, `source_entity_type VARCHAR(120) NOT NULL`, `source_record_id UUID NOT NULL`, `source_doc_code VARCHAR(100)`, `source_status VARCHAR(40) NOT NULL`, `source_fingerprint_sha256 VARCHAR(64) NOT NULL`, `template_id UUID NOT NULL`, `template_version_id UUID NOT NULL`, `template_version_number INTEGER NOT NULL`, `form_id UUID`, `form_version INTEGER`, `runtime_params_data JSONB NOT NULL DEFAULT '{}'`, `output_format VARCHAR(16) NOT NULL` (`PDF|DOCX|XLSX|HTML`), `action_mode VARCHAR(24) NOT NULL` (`EXPORT|PRINT|EMAIL_ATTACHMENT|BATCH`), `watermark_applied VARCHAR(32) NOT NULL` (`NONE|DRAFT|PENDING_APPROVAL|CANCELLED|COPY_N`), `copy_number INTEGER NOT NULL DEFAULT 0`, `is_official_original BOOLEAN NOT NULL DEFAULT FALSE`, `page_count INTEGER NOT NULL DEFAULT 1`, `file_size_bytes BIGINT NOT NULL`, `sha256_hash VARCHAR(64) NOT NULL`, `storage_key VARCHAR(512) NOT NULL`, `qr_verify_token_hash VARCHAR(64)`, `reprint_override_id UUID`, **`execution_plan_hash VARCHAR(72) NOT NULL`**, **`provenance_manifest JSONB NOT NULL DEFAULT '{}'`**, `created_by UUID NOT NULL`, `created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()`.
   - **Indexes**: `(tenant_id, source_entity_type, source_record_id, created_at DESC)`, `(tenant_id, qr_verify_token_hash)`, `(tenant_id, sha256_hash)`, `(tenant_id, template_version_id, created_at DESC)`.
   - **Provenance manifest tối thiểu**: `{ as_of, plan_hash, query_manifest_version, sources: [{ source_key, query_version, schema_hash, row_count, record_ids, fingerprint_sha256, status }] }`. Manifest append-only cùng snapshot; render lại từ snapshot cũ dùng đúng manifest, không đọc lại source hiện tại trừ khi người dùng yêu cầu kiểm tra `STALE_MODIFIED`.

8. **`plg_doctpl_output_revocations`** *(Append-only — thu hồi QR không UPDATE snapshot)*
   - `id UUID PK`, `tenant_id UUID NOT NULL`, `snapshot_id UUID NOT NULL FK`, `reason TEXT NOT NULL`, `revoked_by UUID NOT NULL`, `revoked_at TIMESTAMPTZ NOT NULL DEFAULT NOW()`.

9. **`plg_doctpl_print_counters`** *(Atomic Copy Counter — `F-09`)*
   - `id UUID PK`, `tenant_id UUID NOT NULL`, `entity_type VARCHAR(120) NOT NULL`, `record_id UUID NOT NULL`, `template_code VARCHAR(80) NOT NULL`, `print_count INTEGER NOT NULL DEFAULT 0`, `last_printed_by UUID`, `last_printed_at TIMESTAMPTZ`.
   - **Unique**: `(tenant_id, entity_type, record_id, template_code)`.

10. **`plg_doctpl_reprint_overrides`** *(Ngoại lệ In Lại Bản Gốc `SoD`)*
    - `id UUID PK`, `tenant_id UUID NOT NULL`, `entity_type VARCHAR(120) NOT NULL`, `record_id UUID NOT NULL`, `template_code VARCHAR(80) NOT NULL`, `reason TEXT NOT NULL`, `status VARCHAR(24) NOT NULL` (`PENDING|APPROVED|REJECTED|CONSUMED`), `requested_by UUID NOT NULL`, `approved_by UUID`, `workflow_instance_id UUID`, `consumed_snapshot_id UUID`, `created_at TIMESTAMPTZ`, `decided_at TIMESTAMPTZ`.

11. **`plg_doctpl_distribution_ledger`** *(Append-only — Tầng 4, dedup webhook bằng unique partial index)*
    - `id UUID PK`, `tenant_id UUID NOT NULL`, `branch_id UUID`, `snapshot_id UUID`, `batch_job_id UUID`, `email_log_id UUID`, **`mail_channel_id UUID`**, **`provider_event_id VARCHAR(255)`**, `event_type VARCHAR(32) NOT NULL` (`PREVIEW_EXPORT|DOWNLOAD|PRINT_ORIGINAL|PRINT_COPY|EMAIL_QUEUED|EMAIL_SENT|EMAIL_DELIVERED|EMAIL_FAILED|EMAIL_BOUNCED|EMAIL_COMPLAINT|QR_VERIFIED|BATCH_GENERATED`), `copy_number INTEGER`, `actor_id UUID`, `ip_address VARCHAR(64)`, `user_agent VARCHAR(255)`, `reason TEXT`, `metadata JSONB NOT NULL DEFAULT '{}'`, `created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()`.
    - **Unique dedup**: `CREATE UNIQUE INDEX uq_doctpl_ledger_provider_event ON plg_doctpl_distribution_ledger (tenant_id, mail_channel_id, provider_event_id) WHERE provider_event_id IS NOT NULL;` — mọi webhook event ghi ledger trước khi cập nhật `email_logs`; `INSERT ... ON CONFLICT DO NOTHING` + `RETURNING id` rỗng nghĩa là replay và phải trả `200` idempotent, không cập nhật trạng thái lần hai.

### 2.3. Nhóm Email (Provider Webhook), Batch Jobs & Chính Sách Tenant (5 bảng)

12. **`plg_doctpl_email_logs`** — Hàng đợi & Nhật ký gửi Email
    - `id UUID PK`, `tenant_id UUID NOT NULL`, `branch_id UUID`, `mail_channel_id UUID`, `snapshot_id UUID NOT NULL`, `parent_email_log_id UUID NULL`, `trigger_mode VARCHAR(24) NOT NULL` (`MANUAL|WORKFLOW_AUTO|RESEND`), `source_entity_type VARCHAR(120) NOT NULL`, `source_record_id UUID NOT NULL`, `to_addresses JSONB NOT NULL`, `cc_addresses JSONB NOT NULL DEFAULT '[]'`, `bcc_addresses JSONB NOT NULL DEFAULT '[]'`, `subject VARCHAR(500) NOT NULL`, `body_html TEXT NOT NULL`, `extra_attachments JSONB NOT NULL DEFAULT '[]'`, `status VARCHAR(24) NOT NULL` (`QUEUED|SENDING|SENT|DELIVERED|FAILED|BOUNCED|COMPLAINT`), `retry_count INTEGER NOT NULL DEFAULT 0`, `provider_message_id VARCHAR(255)`, `error_code VARCHAR(80)`, `error_detail TEXT`, **`bounce_type VARCHAR(32)`**, **`bounce_reason TEXT`**, **`delivered_at TIMESTAMPTZ`**, **`bounced_at TIMESTAMPTZ`**, **`last_provider_event_at TIMESTAMPTZ`**, **`provider_event_count INTEGER NOT NULL DEFAULT 0`**, `idempotency_key VARCHAR(120) NOT NULL`, `sent_by UUID`, `sent_at TIMESTAMPTZ`, `created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()`.
    - **Unique**: `(tenant_id, idempotency_key)`; index `(tenant_id, provider_message_id)` để webhook tra log theo message id.

13. **`plg_doctpl_batch_jobs`** — Lệnh In gộp PDF / Xuất ZIP hàng loạt
    - `id UUID PK`, `tenant_id UUID NOT NULL`, `branch_id UUID`, `job_type VARCHAR(24) NOT NULL` (`MERGED_PDF|BULK_ZIP`), `entity_type VARCHAR(120) NOT NULL`, `template_code VARCHAR(80) NOT NULL`, `output_format VARCHAR(16) NOT NULL`, `duplex_padding BOOLEAN NOT NULL DEFAULT FALSE`, `file_name_pattern VARCHAR(200)`, `record_ids JSONB NOT NULL`, `total_count INTEGER NOT NULL`, `processed_count INTEGER NOT NULL DEFAULT 0`, `failed_count INTEGER NOT NULL DEFAULT 0`, `error_items JSONB NOT NULL DEFAULT '[]'`, `status VARCHAR(24) NOT NULL` (`QUEUED|PROCESSING|COMPLETED|PARTIAL_FAILED|FAILED`), `result_storage_key VARCHAR(512)`, `result_sha256 VARCHAR(64)`, `result_size_bytes BIGINT`, `expires_at TIMESTAMPTZ`, `requested_by UUID NOT NULL`, `created_at TIMESTAMPTZ`, `completed_at TIMESTAMPTZ`.

14. **`plg_doctpl_mail_channels`** — Cấu hình SMTP & Provider Webhook theo Tenant/Branch (`Q-S16-26`)
    - `id UUID PK`, `tenant_id UUID NOT NULL`, `scope_level VARCHAR(16) NOT NULL`, `branch_id UUID NULL`, **`provider_type VARCHAR(24) NOT NULL`** (`SYSTEM_DEFAULT|SMTP|SENDGRID|AWS_SES|MAILGUN|POSTMARK`), `host VARCHAR(255)`, `port INTEGER`, `use_tls BOOLEAN NOT NULL DEFAULT TRUE`, `username VARCHAR(255)`, `password_enc TEXT`, **`api_key_enc TEXT`**, **`webhook_channel_token VARCHAR(64) UNIQUE`**, **`webhook_secret_enc TEXT`**, **`webhook_secret_prev_enc TEXT`**, **`webhook_secret_rotated_at TIMESTAMPTZ`**, **`webhook_tolerance_seconds INTEGER NOT NULL DEFAULT 300`**, **`provider_config JSONB NOT NULL DEFAULT '{}'`**, **`supports_bounce_webhook BOOLEAN NOT NULL DEFAULT FALSE`**, `sender_name VARCHAR(200)`, `sender_email VARCHAR(320)`, `status VARCHAR(24) NOT NULL` (`DRAFT|PENDING_APPROVAL|ACTIVE|INACTIVE`), `created_by UUID NOT NULL`, `approved_by UUID`, `updated_at TIMESTAMPTZ`.
    - **Check**: `webhook_tolerance_seconds BETWEEN 60 AND 900`; `provider_type IN ('SYSTEM_DEFAULT','SMTP')` bắt buộc `supports_bounce_webhook = FALSE`; nhóm provider webhook bắt buộc `webhook_channel_token`, `webhook_secret_enc` khác null.
    - **Secret rotation**: khi đổi secret, secret cũ chuyển sang `webhook_secret_prev_enc` và chỉ được chấp nhận trong `webhook_tolerance_seconds`; sau đó job dọn null hóa. Không log secret; mọi thay đổi đi qua `SoD` + `plg_doctpl_approval_logs`.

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

-- Trigger append-only cho 5 bảng kiểm toán được sinh trong khối DO bên dưới.

-- SYSTEM seed bất biến: chặn sửa/xóa khi cờ readonly bật
CREATE OR REPLACE FUNCTION fn_doctpl_guard_system_seed()
RETURNS TRIGGER AS $$
DECLARE
    v_owner name;
BEGIN
    -- Chỉ role sở hữu schema (Core migration) được upsert seed SYSTEM.
    -- Tenant runtime role `<schema>_app` không phải owner nên luôn bị chặn.
    SELECT tableowner INTO v_owner
      FROM pg_tables
     WHERE schemaname = TG_TABLE_SCHEMA AND tablename = TG_TABLE_NAME;
    IF OLD.is_system_readonly AND NOT pg_has_role(current_user, v_owner, 'member') THEN
        RAISE EXCEPTION 'DOCTPL_SYSTEM_TEMPLATE_IMMUTABLE: table % row is system readonly', TG_TABLE_NAME
            USING ERRCODE = '42501';
    END IF;
    RETURN OLD;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_doctpl_templates_system_guard
    BEFORE UPDATE OR DELETE ON plg_doctpl_templates
    FOR EACH ROW EXECUTE FUNCTION fn_doctpl_guard_system_seed();
CREATE TRIGGER trg_doctpl_versions_system_guard
    BEFORE UPDATE OR DELETE ON plg_doctpl_template_versions
    FOR EACH ROW EXECUTE FUNCTION fn_doctpl_guard_system_seed();
CREATE TRIGGER trg_doctpl_datasources_system_guard
    BEFORE UPDATE OR DELETE ON plg_doctpl_data_sources
    FOR EACH ROW EXECUTE FUNCTION fn_doctpl_guard_system_seed();

-- V1.0.1 chạy dưới role sở hữu schema (Core migration) nên được upsert seed SYSTEM;
-- role runtime <schema>_app bị trigger chặn. Không cần GUC/cờ client.

-- Policy tenant + append-only trigger cho đủ 16 bảng được sinh trong khối DO bên dưới.
```

> [!IMPORTANT]
> Vì SYSTEM seed dùng `tenant_id` của chính tenant, **mọi bảng dùng policy thuần `tenant_id = app.tenant_id`**, không có ngoại lệ SYSTEM. Bảo vệ bản SYSTEM nằm ở `WITH CHECK scope_level <> 'SYSTEM'` + service-layer guard + trigger/role; test âm bắt buộc: tenant `UPDATE/DELETE` bản `SYSTEM` phải bị `42501` hoặc `403 DOCTPL_SYSTEM_TEMPLATE_IMMUTABLE`. Khi thêm seed mới phải chạy lại `V1.0.x` idempotent và không nhân bản bản ghi.

**DDL áp đủ 16 bảng (không chỉ ví dụ):**

```sql
DO $$
DECLARE
    t text;
    tables text[] := ARRAY[
        'plg_doctpl_templates','plg_doctpl_template_versions','plg_doctpl_runtime_param_bindings',
        'plg_doctpl_data_sources','plg_doctpl_approval_logs','plg_doctpl_template_diffs',
        'plg_doctpl_output_snapshots','plg_doctpl_output_revocations','plg_doctpl_print_counters',
        'plg_doctpl_reprint_overrides','plg_doctpl_distribution_ledger','plg_doctpl_email_logs',
        'plg_doctpl_batch_jobs','plg_doctpl_mail_channels','plg_doctpl_brand_assets',
        'plg_doctpl_tenant_policies'
    ];
BEGIN
    FOREACH t IN ARRAY tables LOOP
        EXECUTE format('ALTER TABLE %I ENABLE ROW LEVEL SECURITY', t);
        IF t = 'plg_doctpl_templates' THEN
            EXECUTE format($f$
                CREATE POLICY pol_%1$s_tenant ON %1$I
                USING (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid)
                WITH CHECK (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid
                            AND scope_level <> 'SYSTEM')$f$, t);
        ELSIF t IN ('plg_doctpl_template_versions','plg_doctpl_data_sources') THEN
            EXECUTE format($f$
                CREATE POLICY pol_%1$s_tenant ON %1$I
                USING (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid)
                WITH CHECK (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid
                            AND NOT is_system_readonly)$f$, t);
        ELSE
            EXECUTE format($f$
                CREATE POLICY pol_%1$s_tenant ON %1$I
                USING (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid)
                WITH CHECK (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid)$f$, t);
        END IF;
    END LOOP;
END $$;

DO $$
DECLARE t text;
BEGIN
    FOREACH t IN ARRAY ARRAY[
        'plg_doctpl_approval_logs','plg_doctpl_template_diffs','plg_doctpl_output_snapshots',
        'plg_doctpl_output_revocations','plg_doctpl_distribution_ledger'
    ] LOOP
        EXECUTE format('CREATE TRIGGER trg_%1$s_immutable
                        BEFORE UPDATE OR DELETE ON %1$I
                        FOR EACH ROW EXECUTE FUNCTION fn_doctpl_prevent_mutation()', t);
    END LOOP;
END $$;
```

---

## 4. Danh mục 2 System Seeded Templates trong Sprint 16 (`Q-S16-25`, `F-04`)

Theo quyết định `Q-S16-19` và `Q-S16-25` tại [OPENQ-S16-001](../../04_confirmation/02_OPENQ-S16-001_pre_solution_gap_analysis.md) 1.0, migration `V1.0.1__system_seeded_templates.sql` của Sprint 16 **chỉ seed 2 mẫu thuộc các plugin đã tồn tại trong repo**:

| STT | Phân hệ nguồn | `template_code` | Tên mẫu chuẩn | Chế độ & Khổ mặc định | Companion Email |
| :---: | :--- | :--- | :--- | :--- | :---: |
| 1 | `employee` (Sprint 07) | `HR_LABOR_CONTRACT` | Hợp Đồng Lao Động & Quyết Định Nhân Sự | `OFFICE_FILE` (`.docx` -> DOCX/PDF) | Có |
| 2 | `form` (Sprint 08) | `FORM_DYNAMIC_REQUEST` | Phiếu Đề Xuất Động Tổng Quát (`32` trường + Workflow) | `VISUAL_PRINT` (`A4`, PDF) | Có |

**Binding nguồn seed bắt buộc cho 2 mẫu S16 (query ID thật trong repo):**

| `template_code` | `source_key` | `named_query_id` | Cardinality | Field chính |
| :--- | :--- | :--- | :---: | :--- |
| `HR_LABOR_CONTRACT` | `employee` | `employee.get` | ONE | `full_name`, `employee_code`, `job_title`, `department_name`, `hire_date` |
| `HR_LABOR_CONTRACT` | `branch` | `branch.get` | ONE | `name`, `tax_code`, `address`, `phone`, `logo_url` |
| `HR_LABOR_CONTRACT` | `employee_assignments` | `employee.assignment.list` | MANY | `position_title`, `start_date`, `end_date` |
| `FORM_DYNAMIC_REQUEST` | `form_response` | `form.response.get` | ONE | `answers`, `submitted_at`, `responder_email` |
| `FORM_DYNAMIC_REQUEST` | `form_files` | `form.file.get` | MANY | `file_name`, `mime_type`, `size_bytes`, `checksum_sha256`; bytes qua Core `InternalPluginFileProxyResource` |
| `FORM_DYNAMIC_REQUEST` | `approval` | `instance.list` | MANY | `status`, `completed_at`; bổ sung `event.list_by_instance` nếu cần chữ ký từng bước |

Các query trên phải được thêm vào `plugin.json.queries[]` của S16 dưới dạng allowlist (`mode: READ`); nếu plugin nguồn đổi `query_version`/`schema_hash`, seed chuyển `STALE` và QA phải chạy lại.

> [!NOTE]
> **Quy ước đóng góp Seed cho Sprint 13, 14, 15**: Các mẫu cho Kho (`INV_GOODS_RECEIPT`, `INV_GOODS_ISSUE`, `INV_STOCK_TRANSFER`, `INV_BARCODE_LABEL_50X30`), CRM (`CRM_QUOTATION_PROPOSAL`, `CRM_SALES_ORDER`, `CRM_B2B_CONTRACT`, `CRM_DEBT_STATEMENT`) và Mua hàng (`PUR_RFQ_REQUEST`, `PUR_PURCHASE_ORDER`, `PUR_SERVICE_ACCEPTANCE`, `PUR_SUPPLIER_RETURN_DN`) sẽ do **chính migration/bootstrap của Sprint 13, Sprint 14 và Sprint 15 đóng góp** vào `plg_doctpl_templates` & `plg_doctpl_data_sources` khi các phân hệ đó được triển khai.

---

## 5. Migration, Backup, Rollback & Entity Registry (`DR-S16-01`, `DR-S16-07` — Closed)

### 5.1. Thứ tự migration & provisioning theo tenant

| Bước | Chủ thể chạy | Nội dung | Điều kiện dừng |
| :---: | :--- | :--- | :--- |
| 1 | Core | Migration `V9.1.0__document_template_slot.sql` seed slot `core.document.print-actions` (idempotent `ON CONFLICT DO NOTHING`). | Chạy sạch trên PostgreSQL thật; slot xuất hiện đúng 1 lần. |
| 2 | Core `PluginSchemaBootstrap` | Tạo schema `tenant_<id8>_document_template` + role `<schema>_app` (least privilege, REVOKE `public`), ghi `tenant_plugins.storage_schema`. | Schema/role tồn tại; role chỉ có quyền trong schema của mình. |
| 3 | Core `PluginMigrationExecutor` | Chạy `V1.0.0__document_template_schema.sql` trong schema tenant: 16 bảng, check/index, RLS, trigger append-only. | 16 bảng + trigger + policy đủ; migration version ghi nhận. |
| 4 | Core `PluginMigrationExecutor` | Chạy `V1.0.1__system_seeded_templates.sql` **dưới role sở hữu schema**: upsert 2 SYSTEM template + descriptor/data-source seed trong schema tenant. | Đúng 2 template SYSTEM, `is_system_readonly = TRUE`; chạy lại không nhân bản; trigger vẫn chặn tenant runtime (`<schema>_app`) sửa seed. |
| 5 | Core `PluginEntityRegistrar` | Đọc `plugin.json.entities[]` và UPSERT `sys_entity_registry` theo `(plugin_id, entity_name)`. | Đủ 16 dòng registry, không orphan. |
| 6 | Tenant mới | Lặp bước 2–5 khi `tenant_plugins` chuyển `ACTIVE`; không cần thao tác tay. | Tenant resolve được mẫu SYSTEM ngay sau cài. |

**Không** chạy migration plugin bằng tay ngoài Core; plugin container không có credential DB. Mọi migration phải idempotent và **không** đọc/ghi chéo schema plugin khác.

### 5.2. Backup, rollback & purge

```bash
# Backup trước nâng cấp (mỗi tenant)
pg_dump -h $PGHOST -U $PGUSER -Fc \
  -n "tenant_<id8>_document_template" \
  -f "doctpl_<id8>_<version>_$(date +%Y%m%d%H%M).dump"

# Rollback SNAPSHOT_RESTORE: dừng plugin, restore đúng schema, hạ installed_version
psql -h $PGHOST -U $PGUSER -c "UPDATE tenant_plugins SET status='INACTIVE' WHERE plugin_key='document-template' AND tenant_id='<tenantId>';"
pg_restore -h $PGHOST -U $PGUSER -d $PGDATABASE \
  --schema="tenant_<id8>_document_template" --clean --if-exists \
  "doctpl_<id8>_<version>_<timestamp>.dump"
psql -h $PGHOST -U $PGUSER -c "UPDATE tenant_plugins SET installed_version='<oldVersion>', status='ACTIVE' WHERE plugin_key='document-template' AND tenant_id='<tenantId>';"
```

- **Uninstall mặc định không drop schema** (giữ audit/bản phát hành); purge chỉ qua phiếu phê duyệt có backup + `DROP SCHEMA "tenant_<id8>_document_template" CASCADE`. Không purge nếu còn `plg_doctpl_output_snapshots` chưa hết thời hạn lưu trữ pháp lý.
- **Blob**: backup MinIO prefix `<tenantId>/document-template/` tương ứng trước khi purge; checksum đối chiếu `sha256_hash` trong snapshot.
- **Kiểm chứng rollback**: chạy lại integration test resolve 3 tầng + đọc snapshot cũ + QR verify sau restore; nếu fail, dừng release.

### 5.3. Danh mục 16 entity ↔ bảng ↔ migration ↔ Entity Registry (`DR-S16-07` — Closed)

Cơ chế đăng ký thực tế của nền tảng là **manifest-driven**: `PluginEntityRegistrar` đọc `plugin.json.entities[]` và UPSERT `sys_entity_registry` theo `(plugin_id, entity_name)`; **không dùng** annotation `@RegisterEntity` cho plugin container (Jandex của Core không quét class trong container). Mỗi entity khai báo `name`, `table`, `storage_scope`, `public_fields`, `relations`.

| # | Entity (`plugin.json`) | Bảng vật lý | Scope | Migration | Registry key | Public fields cho plugin khác |
| :---: | :--- | :--- | :---: | :--- | :--- | :--- |
| 1 | `DocumentTemplate` | `plg_doctpl_templates` | TENANT | `V1.0.0` | `document-template/DocumentTemplate` | `id`, `template_code`, `entity_type`, `scope_level`, `branch_id`, `lang`, `status` |
| 2 | `DocumentTemplateVersion` | `plg_doctpl_template_versions` | TENANT | `V1.0.0` | `document-template/DocumentTemplateVersion` | `id`, `template_id`, `version_number`, `version_status`, `published_at` |
| 3 | `RuntimeParamBinding` | `plg_doctpl_runtime_param_bindings` | TENANT | `V1.0.0` | `document-template/RuntimeParamBinding` | `id`, `template_code`, `scope_level`, `form_id` |
| 4 | `MergeDataSource` | `plg_doctpl_data_sources` | TENANT | `V1.0.0` | `document-template/MergeDataSource` | `id`, `template_version_id`, `source_key`, `plugin_key`, `named_query_id`, `status` |
| 5 | `ApprovalLog` | `plg_doctpl_approval_logs` | TENANT | `V1.0.0` | `document-template/ApprovalLog` | `id`, `target_type`, `target_id`, `action`, `created_at` |
| 6 | `TemplateDiff` | `plg_doctpl_template_diffs` | TENANT | `V1.0.0` | `document-template/TemplateDiff` | `id`, `template_id`, `to_version_id`, `created_at` |
| 7 | `OutputSnapshot` | `plg_doctpl_output_snapshots` | TENANT | `V1.0.0` | `document-template/OutputSnapshot` | `id`, `source_entity_type`, `source_record_id`, `output_format`, `sha256_hash`, `created_at` |
| 8 | `OutputRevocation` | `plg_doctpl_output_revocations` | TENANT | `V1.0.0` | `document-template/OutputRevocation` | `id`, `snapshot_id`, `revoked_at` |
| 9 | `PrintCounter` | `plg_doctpl_print_counters` | TENANT | `V1.0.0` | `document-template/PrintCounter` | `entity_type`, `record_id`, `template_code`, `print_count` |
| 10 | `ReprintOverride` | `plg_doctpl_reprint_overrides` | TENANT | `V1.0.0` | `document-template/ReprintOverride` | `id`, `entity_type`, `record_id`, `status` |
| 11 | `DistributionLedgerEntry` | `plg_doctpl_distribution_ledger` | TENANT | `V1.0.0` | `document-template/DistributionLedgerEntry` | `id`, `snapshot_id`, `event_type`, `created_at` |
| 12 | `EmailLog` | `plg_doctpl_email_logs` | TENANT | `V1.0.0` | `document-template/EmailLog` | `id`, `snapshot_id`, `status`, `sent_at` |
| 13 | `BatchJob` | `plg_doctpl_batch_jobs` | TENANT | `V1.0.0` | `document-template/BatchJob` | `id`, `job_type`, `status`, `result_storage_key` |
| 14 | `MailChannel` | `plg_doctpl_mail_channels` | TENANT | `V1.0.0` | `document-template/MailChannel` | `id`, `scope_level`, `provider_type`, `status` (không lộ secret) |
| 15 | `BrandAsset` | `plg_doctpl_brand_assets` | TENANT | `V1.0.0` | `document-template/BrandAsset` | `id`, `asset_type`, `scope_level`, `sha256_hash`, `status` |
| 16 | `TenantPolicy` | `plg_doctpl_tenant_policies` | TENANT | `V1.0.0` | `document-template/TenantPolicy` | `id`, `sod_mode`, `mask_public_verify`, `updated_at` |

**Query names công bố cho Consumer (`plugin.json.queries[]`, toàn bộ `mode: READ`, `tenant_scope: TENANT`):** `doctpl.template.resolve`, `doctpl.template.get`, `doctpl.template.list`, `doctpl.version.get`, `doctpl.output.get`, `doctpl.output.list`, `doctpl.datasource.get`, `doctpl.datasource.list`. Consumer chỉ được đọc qua các query này; mọi mutation đi qua API plugin, không cross-write.

> [!NOTE]
> `SYSTEM` không phải entity riêng: cùng 16 bảng, bản ghi SYSTEM nằm trong schema tenant với `tenant_id` của chính tenant, `scope_level = 'SYSTEM'`, `is_system_readonly = TRUE`. RLS policy thuần tenant cho phép đọc; `WITH CHECK scope_level <> 'SYSTEM'` và trigger `fn_doctpl_guard_system_seed()` chặn mọi sửa/xóa bản SYSTEM. UUID `00000000-0000-0000-0000-000000000001` không xuất hiện trong dữ liệu plugin.

---

## 6. Lịch sử phiên bản

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-11-27 | Thiết kế 15 bảng, RLS, Trigger append-only và 14 Seed Templates | Solution Architect |
| 0.2 | 2026-11-27 | Cập nhật thành 16 bảng (thêm `plg_doctpl_tenant_policies`, cột `linked_office_doc_id`, Email Provider Webhook & bounce fields); rút `V1.0.1` về đúng 2 seed (`employee`, `form`) theo `Q-S16-25` | Solution Architect |
| 0.3 | 2026-12-05 | Bổ sung binding đa nguồn theo `template_version_id/source_key`, provenance manifest và field schema | Solution Architect |
| 0.4 | 2026-12-05 | Đóng `DR-S16-01/05/07/08`: chốt topology schema-per-tenant-plugin + migration/rollback runbook; DDL/check/index/RLS cho data sources; dedup webhook bằng unique partial index + secret rotation; bảng 16 entity ↔ registry ↔ query names; bổ sung cột provenance/`execution_plan_hash` | Solution Architect |
