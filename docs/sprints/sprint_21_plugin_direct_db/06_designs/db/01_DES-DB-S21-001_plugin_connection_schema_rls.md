# Thiết Kế CSDL — Schema, Role, View, RLS, Migration và Credential

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | DES-DB-S21-001 / Design (Database) / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Trạng thái / phiên bản / cập nhật | **Draft — Proposed, Pending PM đối soát + reviewer/DBA độc lập re-check; KHÔNG Design ready, KHÔNG Approved** — **0.16 thêm §17.1.3 sealed query contract (reversal (b))**: mọi runtime data access qua JPQL/Criteria/Panache trên `@Entity`, **0 SQL-string bảng/cột**, cấm `createNativeQuery`; schema/role/RLS/view/migration/backup proof giữ nguyên (không object/schema mới); 0.15 chọn Hướng A (publish artifact SPI + Panache/PanacheRepositoryBase) để gỡ gap TASK-636; bổ sung §17.1.2 POM mẫu + 6 bước kích hoạt 9 plugin + Entity Registry `@RegisterEntity` (giữ 0.14 schema `(tenant, plugin)`/F-03, 0.13 reopen); backup proof gate Q13 giữ nguyên / **0.16** / 2026-12-14 |
| Owner / reviewer | `sdlc-architect` / `sdlc-pm` đối soát; reviewer kỹ thuật/DBA **Pending re-check `REV-S21-003` 1.1**; Design ready **Pending** |
| Đầu vào | [ADR-S21-001](../../05_solutions/02_ADR-S21-001_plugin_db_access_model.md) 0.9; [ADR-S21-002](../../05_solutions/03_ADR-S21-002_credential_migration_ownership.md) 0.8; [ADR-S21-003](../../05_solutions/04_ADR-S21-003_protocol_disposition_rule_amendment.md) 1.2; [SOL-S21-001](../../05_solutions/01_SOL-S21-001_plugin_direct_db_solution.md) 1.0; [DES-ARCH-S21-001](../architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) 0.12; [DES-API-S21-001](../api/01_DES-API-S21-001_plugin_connection_contract.md) 1.4; [CONF-S21-001](../../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) 1.3; [HANDOFF-S21-028](../../05_solutions/09_HANDOFF-S21-028_architect_100pct_design.md) 1.0; [REV-S21-001](../../09_review/01_REV-S21-001_independent_design_review.md) 1.5; [TR-S21-001](../../08_testing/02_TR-S21-001_plugin_direct_db_qa.md) 1.4; [HANDOFF-S21-027](../../05_solutions/08_HANDOFF-S21-027_architect_task625_direct_query_decision.md) 1.0; [TASK-625](../../07_items/TASK-625_direct_read_named_query_gap.md) 0.1; [TASK-627](../../07_items/TASK-627_cross_plugin_contract_view_pii_gap.md); [TASK-621](../../07_items/TASK-621_form_plugin_outbox_producer_target_consumer.md) 0.3; [TASK-622](../../07_items/TASK-622_core_cross_plugin_write_companion.md) 0.2; [TASK-623](../../07_items/TASK-623_target_plugin_entity_write_applier.md) 0.2; evidence [S21-021_07_shadow_runtime.log](../../08_testing/evidence/logs/S21-021_07_shadow_runtime.log) |
| Đọc trước / đọc tiếp | [ADR-S21-001](../../05_solutions/02_ADR-S21-001_plugin_db_access_model.md) / [DES-ARCH-S21-001](../architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) · [DES-API-S21-001](../api/01_DES-API-S21-001_plugin_connection_contract.md) |

> [!IMPORTANT]
> **Draft (Proposed), chưa phải Design ready.** SQL dưới đây là **ví dụ thiết kế**, không phải script chạy nguyên trạng. Q13/Q14 đã chốt tại CONF 1.1 (CONF 1.2 bổ sung residual atomicity TASK-621 ngày 2026-12-09): mục 3.8–3.12/4.3–4.5/5.1/5.6/11/13 mô tả backup/restore/health + proof gate. Bản 0.6 sửa **M-06** theo evidence runtime reviewer `evidence_rev_1_2` (read-only): (a) `pg_restore` drill và production đều phải có `--role=<schema>_owner` (giữ `--no-owner --no-privileges --schema`); (b) trước production restore Core phải drop contract view `api_*_v`, sau restore reprovision + **re-grant toàn bộ ACL** (vì `--no-privileges` không restore grant) rồi mới `VERIFIED`; (c) preflight kiểm DB/schema/owner/membership `SET`, toàn bộ object owner, legacy owner → `PLUGIN_DB_RESTORE_OWNER_NOT_MIGRATED`, `REVOKE CREATE, CONNECT ON DATABASE ... FROM PUBLIC`; (d) `DROP ROLE prs_*` sau run phải thành công. M-07 giữ nguyên 0.5 (không thiết kế lại). SQL vẫn cần Developer triển khai, reviewer/DBA xác nhận. Q14 là chuẩn bước 08, không phải bằng chứng hiện tại. Không code trước khi PM chốt Design ready + cấp item. Bản 0.7 đóng **S-23** bằng grant sequence + policy audit cho `openerp_verifier` (giữ audit trực tiếp, không thêm function) và **xác nhận S-24** bằng catalog-first/SQLSTATE `3D000`; actual PostgreSQL 16.16 trong `06_designs/db/evidence_0_7/`. Bản 0.8 đóng **S-26**: chọn hướng (a) — 3 action `RESTORE_CONTRACT_VIEW_DROP`/`_REPROVISION`/`_REPROVISION_SKIPPED` là **action first-class** trong CHECK + Java/TS enum; `action` nới `varchar(40)` → `varchar(64)` (chuỗi dài nhất 41 ký tự) bằng migration idempotent; **không** dùng `detail.error_code` thay cho `action` (detail chỉ giữ mã lỗi gốc khi skip/fail). Actual PostgreSQL 16.16 trong `06_designs/db/evidence_0_8/`. S-25 sửa version refs tại header/input; nội dung 0.6/0.7 đã đạt giữ nguyên.
>
> **Version/hash note (S-16):** bản 0.4 không có history entry cho thay đổi hash giữa lần review 1.1; 0.5 ghi M-06/M-07 + S-11…S-22; 0.6 ghi M-06 remediation/evidence runtime tại mục 17. Bản 0.7 đóng **S-23** (grant `USAGE, SELECT` sequence + policy audit cho `openerp_verifier`, giữ `VERIFIER_ROLE_USED` ghi trực tiếp bằng verifier) và **xác nhận S-24** (catalog `pg_database` trước `has_database_privilege`; DB thiếu raise `3D000`, map `PLUGIN_DB_RESTORE_DRILL_UNAVAILABLE`, V-API-32); actual PostgreSQL 16.16 tại `evidence_0_7/`. Bản 0.8 đóng **S-26** (3 action contract-view first-class; `varchar(64)`; migration idempotent) và **S-25** (refs ADR-001/ADR-002/DES-DB/DES-API/DES-ARCH/REV/HANDOFF-004); actual tại `evidence_0_8/`. Reviewer không PASS dựa trên hash 0.5/0.6; mọi kết luận phải đọc 0.10.
>
> **Bản 0.9 (2026-12-09, TASK-621):** thêm §10.5 migration plugin-owned cho form response async entity-write (`PENDING` + `entity_write_event_id` + partial index) và §10.6 unique partial index settlement `event_outbox` (một ack/request). Không tạo form-owned outbox, không đổi role/grant/RLS hiện hành. SQL vẫn là ví dụ thiết kế; Developer triển khai và reviewer/DBA xác nhận.
>
> **Bản 0.10 (2026-12-09, remediation REV-S21-001 1.4):** **S-27** chốt numbering thực tế `V11.0.0` control plane (đã gồm backup/restore/health/attestation), `V11.0.1` data access mode, `V11.0.2` core-read contract views, `V11.0.3` event consumer retry, `V11.0.4` settlement; schema-owner backfill là dynamic provisioning, không phải Flyway migration; không tái sử dụng số đã có. **M-13** ghi rõ duplicate settlement: cùng loại → 200 `_DUPLICATE`, khác loại → 409 `_ALREADY_SETTLED`, unique race 23505 map theo loại. **S-29** bổ sung query/index status. **S-31** checkpoint chỉ sau apply+settlement. **S-32** thêm §10.8 PII at-rest. Không đổi bảng/cột/RLS hiện hành.
>
> **Bản 0.11 (2026-12-09, TASK-625):** thêm §7.7 **contract view gap** cho 12 cross-plugin read; ở bản 0.11 chưa được duyệt.
>
> **Bản 0.12 (2026-12-12, HANDOFF-S21-028 & CONF-S21-001 1.3):** hoàn thiện 100% thiết kế CSDL & hạ tầng sau khi người dùng duyệt `CONF-S21-001` 1.3: (1) **A2 `TASK-627` (§7.4/§7.7):** chốt toàn bộ 10 contract views và 2 PII allowlists (`api_employee_profile_v` 32 cột chuẩn thay `api_employee_document_v`, `api_form_response_v` 11 cột, `api_catalog_type_v`/`api_catalog_item_v` `TENANT_OR_SYSTEM` 18 cột, `api_org_branch_v`, `api_org_department_v`, `api_workflow_instance_v`), kèm quy tắc `DROP VIEW IF EXISTS ...; CREATE VIEW ...` khi đổi cột view hiện hữu và test `V-DB-627-01..06`; (2) **A1 `M-12` Phương án B (§10.6):** giữ nguyên `uq_event_outbox_cross_plugin_settlement`, không migration `late_applied`; (3) **A3 Hạ tầng (§5.3/§10.7/§11.1/§13.1):** PgBouncer `pool_mode=session` + `auth_query` (cổng `6432`), MinIO/S3 artifact verifier + `pg_dump` TOC filter, S-30 target inbox reuse. Đồng bộ `SOL` 1.0, `ADR-001` 0.9, `ADR-003` 1.2, `DES-ARCH` 0.12, `DES-API` 1.4. Chờ `REV-S21-001` 1.6 xác nhận.

## 1. Mục đích, phạm vi, giả định

Tài liệu chốt:

1. Schema/role/grant cho direct DB.
2. Bảng control plane `core_meta.*`.
3. Hàm ánh xạ tenant, view Core-read, contract view cross-plugin.
4. RLS/policy, fail-closed.
5. Migration history/checksum/lock/rollback.
6. Credential rotation/revocation, backup/restore/health theo Q13 + backup proof gate.
7. Audit/log, index, test SQL, verification Q14.
8. **M-06:** restore drill/restore contract: DB/schema target pre-provisioned, `prs_*` chỉ DDL trong schema target, `pg_restore --role=<schema>_owner --schema=...`; không `--clean` khi drill, không `--clean` thiếu `--schema`; production drop/reprovision `api_*_v` + post-restore grant.
9. **M-07:** proof attestation/token do Core verifier phát sau khi kiểm storage HEAD/checksum/key; gate bắt buộc token, dùng một lần, TTL ngắn; kiểm lại metadata/fingerprint/key tại thời điểm DDL.
10. **S-23/S-24:** `openerp_verifier` ghi `VERIFIER_ROLE_USED` trực tiếp nên phải có `USAGE, SELECT` sequence audit và policy audit INSERT/SELECT; preflight restore kiểm catalog `pg_database` trước, không gọi `has_database_privilege` trên DB thiếu (SQLSTATE `3D000` → `PLUGIN_DB_RESTORE_DRILL_UNAVAILABLE`).
11. **S-26 (0.8):** 3 action `RESTORE_CONTRACT_VIEW_DROP`/`_REPROVISION`/`_REPROVISION_SKIPPED` là action first-class trong CHECK + enum Java/TS; `action varchar(64)` (chuỗi dài nhất 41 ký tự); migration idempotent cho bảng đã tạo từ draft cũ; `detail.error_code` chỉ giữ mã lỗi gốc, không thay `action`.

**Giả định:** PostgreSQL 16; một database shared mặc định; tenant `DEDICATED` có database riêng theo ADR-S19-005; schema plugin `tenant_<id8>_<plugin>`; `id8` là 8 hex đầu UUID tenant; `plugin` là key sanitize `[a-z0-9_]`, tối đa 40 ký tự. Tên role direct dùng hash plugin để không vượt 63 byte.

## 2. Mô hình object

| Schema | Owner | Mục đích | Ai truy cập |
| :--- | :--- | :--- | :--- |
| `public` | Core owner | Bảng Core hiện hữu | Core runtime; plugin **không** |
| `core_meta` | `openerp_meta` | Credential/binding/policy/audit/migration/backup/restore/health | Core control plane (`openerp_app`), platform (`openerp_platform`), `openerp_meta` |
| `core_read` | `openerp_meta` | View read-only bảng Core | `tenant_<id8>_reader` |
| `tenant_<id8>_<plugin>` | `<schema>_owner` (migration `openerp_migrator` member `SET TRUE`) | Dữ liệu plugin | `<schema>_app`, `pdb_*`, `pbk_*` (SELECT), `prs_*` (restore), `openerp_meta` (view) |
| `tenant_<id8>_reader` (role) | — | Nhóm quyền đọc Core | Role direct của tenant |

**Không tạo schema per tenant cho `core_read`**: một schema `core_read` toàn cục, view lọc theo `session_user`. Điều này tránh N schema và vẫn cô lập nhờ mapping.

## 3. Bảng `core_meta`

```sql
CREATE SCHEMA IF NOT EXISTS core_meta;
CREATE SCHEMA IF NOT EXISTS core_read;
REVOKE ALL ON SCHEMA core_meta, core_read FROM PUBLIC;
```

### 3.1. `core_meta.plugin_db_credential`

```sql
CREATE TABLE IF NOT EXISTS core_meta.plugin_db_credential (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id uuid NOT NULL,
    plugin_key varchar(100) NOT NULL,
    role_name varchar(63) NOT NULL,
    schema_name varchar(63) NOT NULL,
    generation integer NOT NULL CHECK (generation > 0),
    status varchar(16) NOT NULL
        CHECK (status IN ('ACTIVE','ROTATING','REVOKED','EXPIRED')),
    secret_ref varchar(255) NOT NULL,
    secret_fingerprint varchar(128) NOT NULL,
    issued_at timestamptz NOT NULL DEFAULT now(),
    expires_at timestamptz NOT NULL,
    last_used_at timestamptz,
    revoked_at timestamptz,
    revoke_reason varchar(255),
    created_by varchar(128) NOT NULL,
    CONSTRAINT uq_plugin_db_credential_generation
        UNIQUE (tenant_id, plugin_key, generation),
    CONSTRAINT uq_plugin_db_credential_role UNIQUE (role_name),
    CONSTRAINT fk_plugin_db_credential_ledger
        FOREIGN KEY (tenant_id, plugin_key)
        REFERENCES public.tenant_plugins (tenant_id, plugin_key)
        ON DELETE RESTRICT
);

CREATE INDEX IF NOT EXISTS idx_plugin_db_credential_status
    ON core_meta.plugin_db_credential (tenant_id, plugin_key, status);
CREATE INDEX IF NOT EXISTS idx_plugin_db_credential_expiry
    ON core_meta.plugin_db_credential (expires_at)
    WHERE status IN ('ACTIVE','ROTATING');
```

- `secret_ref` là tham chiếu secret store; **không** là password.
- `secret_fingerprint` là HMAC/one-way để phát hiện leak; không đủ để dùng credential.
- Không lưu plaintext.
- Credential chỉ được tạo sau khi secret đã ghi (sau DBA settings + `LOGIN`); trạng thái chờ DBA nằm ở `plugin_db_role_binding.settings_status`/`status='PENDING'`, không tạo credential rác.

### 3.2. `core_meta.plugin_db_secret`

```sql
CREATE TABLE IF NOT EXISTS core_meta.plugin_db_secret (
    credential_id uuid PRIMARY KEY
        REFERENCES core_meta.plugin_db_credential (id) ON DELETE CASCADE,
    tenant_id uuid NOT NULL,
    ciphertext bytea NOT NULL,
    nonce bytea NOT NULL,
    key_version integer NOT NULL DEFAULT 1 CHECK (key_version > 0),
    created_at timestamptz NOT NULL DEFAULT now(),
    rotated_at timestamptz
);
```

- Chỉ dùng cho `EncryptedDatabaseSecretStore`; Vault provider có thể không dùng bảng này.
- Không grant cho plugin role; `openerp_app` DML; `openerp_meta` owner.

### 3.3. `core_meta.plugin_db_role_binding`

```sql
CREATE TABLE IF NOT EXISTS core_meta.plugin_db_role_binding (
    role_name varchar(63) PRIMARY KEY,
    tenant_id uuid NOT NULL,
    plugin_key varchar(100) NOT NULL,
    schema_name varchar(63) NOT NULL,
    credential_id uuid
        REFERENCES core_meta.plugin_db_credential (id) ON DELETE SET NULL,
    status varchar(16) NOT NULL CHECK (status IN ('PENDING','ACTIVE','REVOKED')),
    settings_status varchar(16) NOT NULL DEFAULT 'PENDING_DBA'
        CHECK (settings_status IN ('PENDING_DBA','APPLIED')),
    settings_applied_at timestamptz,
    settings_applied_by varchar(128),
    valid_until timestamptz,
    created_at timestamptz NOT NULL DEFAULT now(),
    revoked_at timestamptz
);

CREATE INDEX IF NOT EXISTS idx_plugin_db_role_binding_tenant
    ON core_meta.plugin_db_role_binding (tenant_id, plugin_key, status);
CREATE INDEX IF NOT EXISTS idx_plugin_db_role_binding_settings
    ON core_meta.plugin_db_role_binding (settings_status, created_at)
    WHERE status = 'PENDING';
```

- `role_name` là `session_user` của direct role.
- `status='ACTIVE'` + `valid_until > now()` mới được `op_plugin_tenant()` trả tenant; `PENDING` trả `NULL` (fail-closed).
- **M-02:** `pdb_*` tạo với binding `PENDING`/`settings_status='PENDING_DBA'`; DBA settings job áp GUC SUSET rồi set `APPLIED`; control-plane chỉ `LOGIN`/cấp secret sau đó. `pbk_*`/`prs_*` dùng `plugin_db_backup`/`plugin_db_restore_run.role_settings_status` thay vì binding (không map tenant).
- Khi migrate dữ liệu legacy (nếu có binding `ACTIVE` trước 0.4), backfill `settings_status='APPLIED'` + `settings_applied_at` sau khi xác nhận role đã có GUC SUSET; không để binding `ACTIVE` nhưng `PENDING_DBA`.
- Không grant cho plugin role.

### 3.4. `core_meta.plugin_db_policy`

```sql
CREATE TABLE IF NOT EXISTS core_meta.plugin_db_policy (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id uuid,
    plugin_key varchar(100),
    max_connections integer NOT NULL DEFAULT 5 CHECK (max_connections > 0),
    max_pool_size integer NOT NULL DEFAULT 5 CHECK (max_pool_size > 0),
    statement_timeout_ms integer NOT NULL DEFAULT 3000 CHECK (statement_timeout_ms > 0),
    lock_timeout_ms integer NOT NULL DEFAULT 2000 CHECK (lock_timeout_ms > 0),
    idle_in_transaction_timeout_ms integer NOT NULL DEFAULT 10000
        CHECK (idle_in_transaction_timeout_ms > 0),
    max_rows integer NOT NULL DEFAULT 1000 CHECK (max_rows > 0),
    credential_ttl_seconds integer NOT NULL DEFAULT 900
        CHECK (credential_ttl_seconds BETWEEN 60 AND 3600),
    read_replica_enabled boolean NOT NULL DEFAULT false,
    strict_replica boolean NOT NULL DEFAULT false,
    read_after_write_window_ms integer NOT NULL DEFAULT 2000
        CHECK (read_after_write_window_ms >= 0),
    enabled boolean NOT NULL DEFAULT true,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now()
);

-- Đúng một default toàn cục (tenant NULL + plugin NULL); NULL không tự chặn unique.
CREATE UNIQUE INDEX IF NOT EXISTS uq_plugin_db_policy_global_default
    ON core_meta.plugin_db_policy ((1))
    WHERE tenant_id IS NULL AND plugin_key IS NULL;
-- Đúng một default theo plugin (tenant NULL + plugin NOT NULL).
CREATE UNIQUE INDEX IF NOT EXISTS uq_plugin_db_policy_global_plugin
    ON core_meta.plugin_db_policy (plugin_key)
    WHERE tenant_id IS NULL AND plugin_key IS NOT NULL;
CREATE UNIQUE INDEX IF NOT EXISTS uq_plugin_db_policy_tenant_default
    ON core_meta.plugin_db_policy ((1))
    WHERE tenant_id IS NOT NULL AND plugin_key IS NULL;
CREATE UNIQUE INDEX IF NOT EXISTS uq_plugin_db_policy_tenant
    ON core_meta.plugin_db_policy (tenant_id, plugin_key)
    WHERE tenant_id IS NOT NULL AND plugin_key IS NOT NULL;
```

- `tenant_id NULL` + `plugin_key NULL` = default toàn cục; `plugin_key` có thể null để default plugin.
- Hai partial unique riêng thay cho index `(plugin_key) WHERE tenant_id IS NULL` cũ: index cũ cho phép nhiều row `plugin_key NULL` vì PostgreSQL coi NULL khác nhau, và không chặn được default toàn cục trùng.
- Policy cụ thể `(tenant, plugin)` thắng default; service merge theo thứ tự.
- **Seed:** không seed credential/secret. Một policy global default (`tenant_id NULL, plugin_key NULL`) có thể seed bằng migration idempotent `ON CONFLICT DO NOTHING` sau khi PM duyệt; nếu không seed, service dùng giá trị default trong code. Không seed dữ liệu tenant/plugin.

#### 3.4.1. Cột backup/restore/health bổ sung (Q13)

```sql
ALTER TABLE core_meta.plugin_db_policy
    ADD COLUMN IF NOT EXISTS backup_enabled boolean NOT NULL DEFAULT true,
    ADD COLUMN IF NOT EXISTS backup_provider varchar(16) NOT NULL DEFAULT 'FILESYSTEM'
        CHECK (backup_provider IN ('S3','MINIO','FILESYSTEM')),
    ADD COLUMN IF NOT EXISTS backup_root varchar(512),
    ADD COLUMN IF NOT EXISTS backup_key_id varchar(128),
    ADD COLUMN IF NOT EXISTS backup_retention_days integer NOT NULL DEFAULT 30
        CHECK (backup_retention_days BETWEEN 7 AND 365),
    ADD COLUMN IF NOT EXISTS backup_proof_max_age_hours integer NOT NULL DEFAULT 24
        CHECK (backup_proof_max_age_hours BETWEEN 1 AND 168),
    ADD COLUMN IF NOT EXISTS restore_drill_interval_days integer NOT NULL DEFAULT 90
        CHECK (restore_drill_interval_days BETWEEN 7 AND 365),
    ADD COLUMN IF NOT EXISTS restore_drill_max_age_days integer NOT NULL DEFAULT 180
        CHECK (restore_drill_max_age_days BETWEEN 30 AND 730),
    ADD COLUMN IF NOT EXISTS backup_deadline_minutes integer NOT NULL DEFAULT 60
        CHECK (backup_deadline_minutes BETWEEN 5 AND 240),
    ADD COLUMN IF NOT EXISTS restore_window_days integer NOT NULL DEFAULT 7
        CHECK (restore_window_days BETWEEN 1 AND 90),
    ADD COLUMN IF NOT EXISTS backup_immutable_retention boolean NOT NULL DEFAULT true;
```

- `backup_root`/`backup_key_id` để trống thì lấy từ config Core (`openerp.plugin.db.backup.*`); policy cụ thể có thể override.
- `backup_retention_days` là retention tối thiểu của artifact; storage lifecycle không xóa trước `retention_until`.
- `restore_window_days` là khoảng an toàn yêu cầu trước khi proof hết hạn; proof gate kiểm `retention_until > now() + restore_window_days`.
- Không đặt key/secret trong policy; `backup_key_id` chỉ là tham chiếu key version.

### 3.5. `core_meta.plugin_db_audit`

```sql
CREATE TABLE IF NOT EXISTS core_meta.plugin_db_audit (
    id bigserial PRIMARY KEY,
    tenant_id uuid NOT NULL,
    plugin_key varchar(100) NOT NULL,
    credential_id uuid,
    generation integer,
    action varchar(64) NOT NULL CHECK (action IN (
        'ISSUE','ROTATE','REVOKE','DENY','EXPIRE','LEAK_DETECTED',
        'POLICY_VIOLATION','MODE_CHANGE','VIEW_GRANT','VIEW_REVOKE',
        'BACKUP_STARTED','BACKUP_COMPLETED','BACKUP_VERIFIED','BACKUP_FAILED',
        'BACKUP_EXPIRED','BACKUP_PROOF_CHECK','BACKUP_PROOF_DENIED',
        'BACKUP_PROOF_ATTESTED','BACKUP_PROOF_TOKEN_REJECTED',
        'BACKUP_ROLE_ISSUED','BACKUP_ROLE_REVOKED',
        'RESTORE_STARTED','RESTORE_SUCCEEDED','RESTORE_FAILED',
        'RESTORE_DRILL_SUCCEEDED','RESTORE_DRILL_FAILED',
        'RESTORE_ROLE_ISSUED','RESTORE_ROLE_REVOKED',
        'RESTORE_CONTRACT_VIEW_DROP','RESTORE_CONTRACT_VIEW_REPROVISION',
        'RESTORE_CONTRACT_VIEW_REPROVISION_SKIPPED',
        'HEALTH_REPORT','HEALTH_STALE',
        'CONTROL_ROLE_USED','MIGRATION_ROLE_USED','META_ROLE_USED','VERIFIER_ROLE_USED',
        'LOG_SETTINGS_APPLIED','LOG_SETTINGS_PENDING','PROVISIONER_NOT_READY',
        'PLATFORM_ACCESS'
    )),
    actor varchar(128) NOT NULL,
    trace_id varchar(64),
    detail jsonb NOT NULL DEFAULT '{}'::jsonb,
    created_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_plugin_db_audit_tenant_time
    ON core_meta.plugin_db_audit (tenant_id, plugin_key, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_plugin_db_audit_brin
    ON core_meta.plugin_db_audit USING brin (created_at);
```

- `detail` không chứa secret/PII; chỉ mã lỗi, generation, policy id, trace.
- Append-only: `openerp_app`/`openerp_migrator`/`openerp_verifier` chỉ `INSERT, SELECT`; không `UPDATE/DELETE`.
- **M-04:** `id bigserial` tạo sequence `core_meta.plugin_db_audit_id_seq`; phải grant `USAGE, SELECT` trên sequence cho `openerp_app`/`openerp_migrator` (mục 5.5); thiếu grant → mọi audit insert fail.
- **S-23 (0.7):** `openerp_verifier` cũng `INSERT` audit (`VERIFIER_ROLE_USED`, mục 5.1/5.5/14) nên phải có `USAGE, SELECT` trên cùng sequence; bảng audit `FORCE RLS` nên verifier cần thêm policy `INSERT WITH CHECK (true)` và `SELECT USING (true)` (mục 8). Thiếu sequence hoặc policy → `VERIFIER_ROLE_USED` fail; actual PG16.16: thiếu sequence `permission denied for sequence`, thiếu policy `new row violates row-level security policy`, đủ cả hai `INSERT ... RETURNING id` rc=0 (`06_designs/db/evidence_0_7/`).
- **S-26 (0.8) — chọn hướng (a):** 3 action `RESTORE_CONTRACT_VIEW_DROP`/`RESTORE_CONTRACT_VIEW_REPROVISION`/`RESTORE_CONTRACT_VIEW_REPROVISION_SKIPPED` là action first-class trong CHECK và enum `PluginDbCredentialAction` (DES-API §14.3). Lý do: (i) audit cần truy vấn được theo `action` cho M-08; (ii) map sang action khác rồi nhét mã vào `detail.error_code` làm mất ngữ nghĩa/khó kiểm tra và không giải quyết giới hạn 41 ký tự nếu vẫn muốn giữ tên; (iii) CHECK vẫn liệt kê đầy đủ giá trị hợp lệ, không mở free-text. `detail.error_code` **chỉ** giữ mã lỗi gốc (`PLUGIN_DB_*`) khi `_REPROVISION_SKIPPED`/fail; **không** dùng `detail.error_code` thay `action`.
- **S-26 migration idempotent (nâng bảng đã tạo từ draft cũ `varchar(40)`):** chạy bằng owner schema `openerp_meta`/`openerp_migrator` trong transaction ngắn; `varchar(40)` → `varchar(64)` là nới độ dài (metadata-only, không rewrite bảng). `DROP CONSTRAINT IF EXISTS` + `ADD CONSTRAINT` làm chạy lại an toàn; fresh DDL ở trên đã là `varchar(64)` nên cùng block chạy trên bảng mới cũng rc=0. **Lưu ý repo:** `src/backend/src/main/resources/db/migration/V11.0.0__plugin_direct_db_control_plane.sql` (Wave 1) hiện tạo bảng với `varchar(40)`/CHECK cũ; nếu migration đó đã chạy ở môi trường nào thì Developer phải thêm migration `V11.0.x` idempotent (không sửa migration đã phát hành), còn nếu chưa chạy thì cập nhật V11.0.0 theo 0.8. Không sửa DB production ngoài migration. SQL đầy đủ:
  ```sql
  BEGIN;
  SET LOCAL lock_timeout = '5s';
  ALTER TABLE core_meta.plugin_db_audit
      DROP CONSTRAINT IF EXISTS plugin_db_audit_action_check;
  ALTER TABLE core_meta.plugin_db_audit
      ALTER COLUMN action TYPE varchar(64);
  ALTER TABLE core_meta.plugin_db_audit
      ADD CONSTRAINT plugin_db_audit_action_check CHECK (action IN (
          'ISSUE','ROTATE','REVOKE','DENY','EXPIRE','LEAK_DETECTED',
          'POLICY_VIOLATION','MODE_CHANGE','VIEW_GRANT','VIEW_REVOKE',
          'BACKUP_STARTED','BACKUP_COMPLETED','BACKUP_VERIFIED','BACKUP_FAILED',
          'BACKUP_EXPIRED','BACKUP_PROOF_CHECK','BACKUP_PROOF_DENIED',
          'BACKUP_PROOF_ATTESTED','BACKUP_PROOF_TOKEN_REJECTED',
          'BACKUP_ROLE_ISSUED','BACKUP_ROLE_REVOKED',
          'RESTORE_STARTED','RESTORE_SUCCEEDED','RESTORE_FAILED',
          'RESTORE_DRILL_SUCCEEDED','RESTORE_DRILL_FAILED',
          'RESTORE_ROLE_ISSUED','RESTORE_ROLE_REVOKED',
          'RESTORE_CONTRACT_VIEW_DROP','RESTORE_CONTRACT_VIEW_REPROVISION',
          'RESTORE_CONTRACT_VIEW_REPROVISION_SKIPPED',
          'HEALTH_REPORT','HEALTH_STALE',
          'CONTROL_ROLE_USED','MIGRATION_ROLE_USED','META_ROLE_USED','VERIFIER_ROLE_USED',
          'LOG_SETTINGS_APPLIED','LOG_SETTINGS_PENDING','PROVISIONER_NOT_READY',
          'PLATFORM_ACCESS'
      ));
  COMMIT;
  ```
- **S-26 rollback:** audit là append-only; sau khi đã có row mang 3 action mới, rollback về `varchar(40)`/CHECK cũ **không** thực hiện (sẽ fail với `_SKIPPED` 41 ký tự và không được xóa audit). Trước khi có row mới, rollback = drop constraint, kiểm `SELECT count(*) FROM core_meta.plugin_db_audit WHERE action IN ('RESTORE_CONTRACT_VIEW_DROP','RESTORE_CONTRACT_VIEW_REPROVISION','RESTORE_CONTRACT_VIEW_REPROVISION_SKIPPED');` phải `0`, `ALTER COLUMN action TYPE varchar(40)`, add lại CHECK cũ. Production ưu tiên forward-only; nếu buộc rollback phải có quyết định PM/ops và backup.
- **S-26 actual PG16.16:** migration chạy 2 lần rc=0; `action_type_len=64`; 3 action insert rc=0 (độ dài 26/33/41); `_REPROVISION_SKIPPED` 41 ký tự thành công; action lạ vẫn vi phạm CHECK; app/migrator/verifier `INSERT` rc=0, `UPDATE/DELETE` denied, sequence `USAGE` đủ; evidence `06_designs/db/evidence_0_8/01_s26_audit_action.log`.

### 3.6. `core_meta.plugin_migration_run`

```sql
CREATE TABLE IF NOT EXISTS core_meta.plugin_migration_run (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id uuid NOT NULL,
    plugin_key varchar(100) NOT NULL,
    schema_name varchar(63) NOT NULL,
    version varchar(32) NOT NULL,
    direction varchar(8) NOT NULL CHECK (direction IN ('UP','DOWN')),
    checksum varchar(80) NOT NULL,
    status varchar(16) NOT NULL
        CHECK (status IN ('STARTED','SUCCEEDED','FAILED','ROLLED_BACK')),
    started_at timestamptz NOT NULL DEFAULT now(),
    finished_at timestamptz,
    execution_ms bigint,
    applied_by varchar(63) NOT NULL,
    backup_ref varchar(255),
    error_code varchar(80),
    error_detail text,
    trace_id varchar(64)
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_plugin_migration_run_success
    ON core_meta.plugin_migration_run (tenant_id, plugin_key, version, direction)
    WHERE status = 'SUCCEEDED';
CREATE INDEX IF NOT EXISTS idx_plugin_migration_run_tenant
    ON core_meta.plugin_migration_run (tenant_id, plugin_key, started_at DESC);
```

- Mỗi lần chạy là một row; retry sau fail được phép; success unique.
- `error_detail` không chứa secret; chỉ message/stack ngắn.

### 3.7. `core_meta.plugin_cross_plugin_grant`

```sql
CREATE TABLE IF NOT EXISTS core_meta.plugin_cross_plugin_grant (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id uuid NOT NULL,
    consumer_plugin varchar(100) NOT NULL,
    producer_plugin varchar(100) NOT NULL,
    contract_name varchar(120) NOT NULL,
    contract_version varchar(16) NOT NULL,
    view_name varchar(63) NOT NULL,
    columns jsonb NOT NULL,
    status varchar(16) NOT NULL CHECK (status IN ('ACTIVE','REVOKED')),
    granted_at timestamptz NOT NULL DEFAULT now(),
    granted_by varchar(128) NOT NULL,
    revoked_at timestamptz
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_plugin_cross_plugin_grant
    ON core_meta.plugin_cross_plugin_grant
       (tenant_id, consumer_plugin, producer_plugin, contract_name, contract_version);
```

- Dùng để audit/verify grant; `PluginDbContractViewService` tạo view/grant từ manifest + row này.
- Không grant bảng gốc.

### 3.8. `core_meta.plugin_db_backup` (Q13)

```sql
CREATE TABLE IF NOT EXISTS core_meta.plugin_db_backup (
    id uuid PRIMARY KEY,                         -- backup_id do Core sinh khi mở backup run
    tenant_id uuid NOT NULL,
    plugin_key varchar(100) NOT NULL,
    schema_name varchar(63) NOT NULL,
    scope varchar(16) NOT NULL DEFAULT 'SCHEMA'
        CHECK (scope IN ('SCHEMA')),
    format varchar(32) NOT NULL DEFAULT 'PG_DUMP_CUSTOM'
        CHECK (format IN ('PG_DUMP_CUSTOM')),
    compression varchar(16) NOT NULL DEFAULT 'ZSTD'
        CHECK (compression IN ('ZSTD','GZIP','NONE')),
    encryption varchar(32) NOT NULL
        CHECK (encryption IN ('AGE_X25519','AES_256_GCM')),
    key_id varchar(128) NOT NULL,
    location_uri varchar(512) NOT NULL,
    backup_role_name varchar(63) NOT NULL,
    role_settings_status varchar(16) NOT NULL DEFAULT 'PENDING_DBA'
        CHECK (role_settings_status IN ('PENDING_DBA','APPLIED','FAILED')),
    role_settings_applied_at timestamptz,
    artifact_sha256 varchar(64) NOT NULL,
    manifest_sha256 varchar(64),
    artifact_size_bytes bigint NOT NULL CHECK (artifact_size_bytes >= 0),
    storage_etag varchar(256),
    storage_version_id varchar(256),
    artifact_checked_at timestamptz,
    schema_fingerprint varchar(80) NOT NULL,
    table_count integer NOT NULL DEFAULT 0 CHECK (table_count >= 0),
    taken_at timestamptz NOT NULL,
    deadline_at timestamptz NOT NULL,
    retention_days integer NOT NULL DEFAULT 30
        CHECK (retention_days BETWEEN 7 AND 365),
    retention_until timestamptz NOT NULL,
    status varchar(16) NOT NULL
        CHECK (status IN ('REQUESTED','RUNNING','VERIFIED','FAILED','EXPIRED','RESTORED')),
    verification_method varchar(32)
        CHECK (verification_method IN ('CHECKSUM_RECOMPUTE','STORAGE_DIGEST')),
    verified_at timestamptz,
    verified_by varchar(128),
    restore_tested_at timestamptz,
    restore_test_status varchar(16)
        CHECK (restore_test_status IN ('PASS','FAIL','SKIPPED')),
    created_by varchar(128) NOT NULL,
    created_at timestamptz NOT NULL DEFAULT now(),
    error_code varchar(80),
    trace_id varchar(64),
    -- S-18: backstop DB; Core/service vẫn phải enforce retention_until >= taken_at + retention_days.
    CONSTRAINT ck_plugin_db_backup_retention_until
        CHECK (retention_until > taken_at)
);

CREATE INDEX IF NOT EXISTS idx_plugin_db_backup_tenant_time
    ON core_meta.plugin_db_backup (tenant_id, plugin_key, taken_at DESC);
CREATE INDEX IF NOT EXISTS idx_plugin_db_backup_proof
    ON core_meta.plugin_db_backup (tenant_id, plugin_key, schema_name, status, taken_at DESC)
    WHERE status IN ('VERIFIED','RESTORED');
CREATE INDEX IF NOT EXISTS idx_plugin_db_backup_retention
    ON core_meta.plugin_db_backup (retention_until)
    WHERE status IN ('VERIFIED','RESTORED');
```

- `id` do **Core** sinh khi mở backup run; plugin không tự đặt backup_id để tránh trùng/giả mạo.
- `location_uri` là tham chiếu storage; **không** chứa credential/password; Core không lưu dump trong DB.
- `artifact_sha256` là SHA-256 trên ciphertext; `manifest_sha256` trên manifest JSON; `verified_at` chỉ set sau khi verifier tính lại/digest khớp. `storage_etag`/`storage_version_id`/`artifact_checked_at` là bằng chứng HEAD/digest tại thời điểm verify; **không** thay thế attestation proof gate (mục 4.5).
- `schema_fingerprint` do Core tính qua `op_schema_fingerprint` tại thời điểm mở run/verify; dùng cho proof gate.
- **S-18:** `retention_days` lấy từ policy; Core **tính** `retention_until = taken_at + retention_days` (server-side, không tin client) và kiểm `retention_until >= taken_at + retention_days`; DB CHECK `retention_until > taken_at` chỉ là backstop. `retention_until` không được trước `taken_at + retention_days`; storage lifecycle không xóa trước hạn. Test application + DB backstop.
- `key_id` phải tồn tại và `status='ACTIVE'` trong `core_meta.plugin_db_backup_key` (mục 3.11) tại thời điểm mở run/verify/gate; key đã rotate/revoke → backup mới fail `PLUGIN_DB_BACKUP_KEY_UNAVAILABLE`, proof cũ fail `_UNVERIFIABLE`. Không đặt FK cứng để giữ lịch sử key đã retire; verifier/gate kiểm registry.
- `restore_test_status` phản ánh drill gần nhất; AC-S21-14 yêu cầu `PASS` trước khi coi plugin sẵn sàng production.
- `backup_role_name` là role `pbk_*` của run; `role_settings_status` là gate DBA SUSET (M-02); control-plane chỉ `LOGIN`/cấp secret khi `APPLIED`.
- **M-07:** `status='VERIFIED'` **không đủ** cho proof gate; gate yêu cầu attestation/token do Core verifier phát sau khi kiểm storage HEAD/checksum/key (mục 4.4/4.5). Metadata backup bị sửa sau verify (checksum/key/location/size) → attestation/gate fail `_CHECKSUM_MISMATCH`/`_UNVERIFIABLE`.
- Append-only với plugin role; chỉ Core control plane/verifier/`openerp_verifier` cập nhật status; plugin không có `INSERT/UPDATE/DELETE` trên bảng.

### 3.9. `core_meta.plugin_db_restore_run` (Q13)

```sql
CREATE TABLE IF NOT EXISTS core_meta.plugin_db_restore_run (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    backup_id uuid NOT NULL REFERENCES core_meta.plugin_db_backup (id) ON DELETE RESTRICT,
    tenant_id uuid NOT NULL,
    plugin_key varchar(100) NOT NULL,
    schema_name varchar(63) NOT NULL,
    mode varchar(8) NOT NULL CHECK (mode IN ('RESTORE','DRILL')),
    target_database varchar(128) NOT NULL,
    target_schema varchar(63) NOT NULL,
    restore_role_name varchar(63) NOT NULL,
    role_settings_status varchar(16) NOT NULL DEFAULT 'PENDING_DBA'
        CHECK (role_settings_status IN ('PENDING_DBA','APPLIED','FAILED')),
    role_settings_applied_at timestamptz,
    status varchar(16) NOT NULL
        CHECK (status IN ('REQUESTED','RUNNING','SUCCEEDED','FAILED','ABORTED','VERIFIED')),
    requested_at timestamptz NOT NULL DEFAULT now(),
    started_at timestamptz,
    finished_at timestamptz,
    restored_at timestamptz,
    restored_by varchar(63),
    schema_fingerprint_before varchar(80),
    schema_fingerprint_after varchar(80),
    error_code varchar(80),
    trace_id varchar(64),
    requested_by varchar(128) NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_plugin_db_restore_run_backup
    ON core_meta.plugin_db_restore_run (backup_id, requested_at DESC);
CREATE INDEX IF NOT EXISTS idx_plugin_db_restore_run_tenant
    ON core_meta.plugin_db_restore_run (tenant_id, plugin_key, requested_at DESC);
```

- `mode=DRILL` bắt buộc `target_database` là database drill riêng do Core cấp, không phải database production; `mode=RESTORE` dùng database của tenant.
- `VERIFIED` chỉ sau khi Core chạy schema verifier/Entity Registry và (nếu production) reissue credential; `SUCCEEDED` là plugin báo restore xong, chưa verified.
- `restore_role_name` là role `prs_*` của run; `role_settings_status` là gate DBA SUSET (M-02); control-plane chỉ `LOGIN`/cấp key khi `APPLIED`.
- `backup_id` FK `RESTRICT`: không xóa backup còn restore run.

### 3.10. `core_meta.plugin_db_health` (Q13)

```sql
CREATE TABLE IF NOT EXISTS core_meta.plugin_db_health (
    tenant_id uuid NOT NULL,
    plugin_key varchar(100) NOT NULL,
    status varchar(16) NOT NULL
        CHECK (status IN ('UP','DEGRADED','DOWN','UNKNOWN')),
    mode varchar(16) NOT NULL
        CHECK (mode IN ('GATEWAY','DIRECT','SHADOW_READ')),
    db_reachable boolean,
    pool_active integer,
    pool_max integer,
    last_query_at timestamptz,
    last_error_code varchar(80),
    last_backup_id uuid,
    last_backup_at timestamptz,
    last_backup_status varchar(16),
    backup_age_hours numeric(10,2),
    last_restore_drill_at timestamptz,
    restore_drill_status varchar(16),
    schema_fingerprint varchar(80),
    source varchar(16) NOT NULL DEFAULT 'PLUGIN'
        CHECK (source IN ('PLUGIN','CORE')),
    reported_at timestamptz NOT NULL,
    stale_after timestamptz NOT NULL,
    trace_id varchar(64),
    PRIMARY KEY (tenant_id, plugin_key)
);
```

- Plugin push report; Core upsert theo `(tenant_id, plugin_key)`; `reported_at`/`stale_after` quyết định aggregate.
- `last_backup_id` không FK cứng để health report không fail khi backup bị retention; Core join mềm.
- Không lưu secret/PII; `last_error_code` là mã chuẩn hóa.
- Core aggregate: `now() > stale_after` → trả `UNKNOWN`/`DEGRADED` bất kể `status` report; alert.

### 3.11. `core_meta.plugin_db_backup_key` (M-07)

```sql
CREATE TABLE IF NOT EXISTS core_meta.plugin_db_backup_key (
    key_id varchar(128) PRIMARY KEY,
    tenant_id uuid NOT NULL,
    plugin_key varchar(100) NOT NULL,
    encryption varchar(32) NOT NULL
        CHECK (encryption IN ('AGE_X25519','AES_256_GCM')),
    status varchar(16) NOT NULL
        CHECK (status IN ('ACTIVE','ROTATED','REVOKED')),
    kms_ref varchar(255) NOT NULL,          -- tham chiếu secret store/KMS; KHÔNG chứa key
    key_version integer NOT NULL DEFAULT 1 CHECK (key_version > 0),
    created_at timestamptz NOT NULL DEFAULT now(),
    retired_at timestamptz,
    created_by varchar(128) NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_plugin_db_backup_key_scope
    ON core_meta.plugin_db_backup_key (tenant_id, plugin_key, status);
```

- `kms_ref` chỉ là tham chiếu; private key không nằm trong DB/docs/log. Plugin role không có quyền đọc/ghi bảng này.
- Verifier kiểm `key_id` thuộc đúng tenant/plugin và `status='ACTIVE'` trước khi phát attestation; gate kiểm lại tại thời điểm DDL.
- Key rotate/revoke: set `status='ROTATED'/'REVOKED'` + `retired_at`; backup cũ vẫn đọc được metadata nhưng proof gate fail `_UNVERIFIABLE` (phải backup/key mới).
- Chỉ Core control plane ghi; `openerp_verifier` chỉ `SELECT`.

### 3.12. `core_meta.plugin_db_backup_attestation` (M-07)

```sql
CREATE TABLE IF NOT EXISTS core_meta.plugin_db_backup_attestation (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    token_hash char(64) NOT NULL UNIQUE,     -- sha256(token) hex; KHÔNG lưu token thô
    backup_id uuid NOT NULL
        REFERENCES core_meta.plugin_db_backup (id) ON DELETE CASCADE,
    tenant_id uuid NOT NULL,
    plugin_key varchar(100) NOT NULL,
    schema_name varchar(63) NOT NULL,
    operation varchar(32) NOT NULL
        CHECK (operation IN ('DROP_SCHEMA','ALTER_SCHEMA','UNINSTALL','MIGRATION_DESTRUCTIVE')),
    artifact_sha256 char(64) NOT NULL,
    artifact_size_bytes bigint NOT NULL CHECK (artifact_size_bytes >= 0),
    location_uri varchar(512) NOT NULL,
    key_id varchar(128) NOT NULL,
    storage_etag varchar(256),
    storage_version_id varchar(256),
    schema_fingerprint varchar(80) NOT NULL,
    verification_method varchar(32) NOT NULL
        CHECK (verification_method IN ('STORAGE_HEAD_SHA256','STORAGE_DIGEST_HEAD')),
    checked_at timestamptz NOT NULL,
    issued_at timestamptz NOT NULL DEFAULT now(),
    expires_at timestamptz NOT NULL,
    consumed_at timestamptz,
    consumed_by varchar(128),
    issued_by varchar(128) NOT NULL,
    trace_id varchar(64),
    CONSTRAINT ck_plugin_db_backup_attestation_ttl
        CHECK (expires_at > issued_at)
);

CREATE INDEX IF NOT EXISTS idx_plugin_db_backup_attestation_expiry
    ON core_meta.plugin_db_backup_attestation (expires_at)
    WHERE consumed_at IS NULL;
CREATE INDEX IF NOT EXISTS idx_plugin_db_backup_attestation_backup
    ON core_meta.plugin_db_backup_attestation (backup_id, issued_at DESC);
```

- Attestation là **bằng chứng ngắn hạn** rằng verifier đã kiểm artifact tại storage/HEAD, checksum/digest, `key_id` và fingerprint **tại thời điểm phát**; không phải metadata do plugin tự khai.
- `token_hash` là SHA-256 của token 256-bit; token thô chỉ trả cho caller nội bộ trong bộ nhớ, không log/không API response/không DB.
- TTL mặc định **300 giây** (`openerp.plugin.db.backup.proof-token-ttl-seconds`, min 60, max 900); hết hạn → `_TOKEN_EXPIRED`.
- Dùng một lần: gate set `consumed_at`/`consumed_by`; gọi lại → `_TOKEN_CONSUMED`. Gate + DDL cùng transaction: nếu DDL rollback, token chưa bị consume và có thể retry trong TTL (không có DDL phá hủy nào commit); nếu muốn chặt hơn, caller gọi gate ở transaction riêng trước DDL và re-issue khi fail.
- Ràng buộc scope: `tenant_id/plugin_key/schema_name/operation/backup_id` phải khớp caller; sai → `_TOKEN_MISMATCH`.
- **Trust boundary:** chỉ `openerp_verifier` được ghi attestation (qua hàm mục 4.5); plugin role/`openerp_platform` không có quyền. `openerp_explorer`/superuser DB admin vẫn có thể sửa mọi thứ — ngoài mô hình đe dọa plugin semi-trusted; ghi residual.
- Audit `BACKUP_PROOF_ATTESTED` khi phát; `BACKUP_PROOF_CHECK`/`BACKUP_PROOF_DENIED` khi gate; `VERIFIER_ROLE_USED` khi `SET LOCAL ROLE openerp_verifier`.

## 4. Hàm và trigger

### 4.1. `public.op_plugin_tenant()`

```sql
CREATE OR REPLACE FUNCTION public.op_plugin_tenant()
RETURNS uuid
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = pg_catalog, core_meta
AS $$
    SELECT b.tenant_id
    FROM core_meta.plugin_db_role_binding b
    WHERE b.role_name = session_user::text
      AND b.status = 'ACTIVE'
      AND (b.valid_until IS NULL OR b.valid_until > now())
$$;

REVOKE ALL ON FUNCTION public.op_plugin_tenant() FROM PUBLIC;
GRANT EXECUTE ON FUNCTION public.op_plugin_tenant() TO tenant_<id8>_reader;
```

- `SECURITY DEFINER` owner `openerp_meta`; `search_path` khóa.
- `session_user` không đổi khi `SET ROLE`; plugin không thể spoof.
- `STABLE` cho phép optimizer; không ghi dữ liệu.
- Trả `NULL` nếu không mapping/revoked/hết hạn → view 0 dòng.

### 4.2. `core_meta.enforce_tenant_column()` (đề xuất defense-in-depth)

```sql
CREATE OR REPLACE FUNCTION core_meta.enforce_tenant_column()
RETURNS trigger
LANGUAGE plpgsql
SECURITY INVOKER
SET search_path = pg_catalog, public, core_meta
AS $$
DECLARE expected uuid;
BEGIN
    IF pg_has_role(session_user, 'openerp_migrator', 'MEMBER') THEN
        RETURN NEW;
    END IF;
    expected := public.op_plugin_tenant();
    IF expected IS NULL OR NEW.tenant_id IS DISTINCT FROM expected THEN
        RAISE EXCEPTION 'PLUGIN_DB_TENANT_COLUMN_MISMATCH' USING ERRCODE = '42501';
    END IF;
    RETURN NEW;
END;
$$;
```

- Gắn trigger `BEFORE INSERT OR UPDATE` cho bảng plugin có `tenant_id`:
  ```sql
  CREATE TRIGGER trg_enforce_tenant_column
  BEFORE INSERT OR UPDATE ON tenant_<id8>_<plugin>.<table>
  FOR EACH ROW EXECUTE FUNCTION core_meta.enforce_tenant_column();
  ```
- Bypass cho `openerp_migrator` (migration seed); plugin role không phải member.
- Đề xuất bật cho direct-mode; nếu không bật, schema isolation vẫn chặn cross-tenant nhưng dữ liệu có thể mislabel `tenant_id` trong schema riêng. Cần đo overhead trước khi bật toàn bộ.

### 4.3. `core_meta.op_schema_fingerprint(text)` (Q13)

```sql
CREATE OR REPLACE FUNCTION core_meta.op_schema_fingerprint(p_schema text)
RETURNS text
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = pg_catalog, core_meta
AS $$
    SELECT encode(sha256(convert_to(coalesce(string_agg(
        c.relname || ':' || a.attname || ':' ||
        format_type(a.atttypid, a.atttypmod) || ':' || a.attnotnull::text,
        '|' ORDER BY c.relname, a.attnum), ''), 'UTF8')), 'hex')
    FROM pg_class c
    JOIN pg_namespace n ON n.oid = c.relnamespace
    JOIN pg_attribute a ON a.attrelid = c.oid AND a.attnum > 0 AND NOT a.attisdropped
    WHERE n.nspname = p_schema
      AND c.relkind IN ('r','p','S')
      AND c.relname <> 'plugin_schema_history';
$$;

ALTER FUNCTION core_meta.op_schema_fingerprint(text) OWNER TO openerp_meta;
REVOKE ALL ON FUNCTION core_meta.op_schema_fingerprint(text) FROM PUBLIC;
GRANT EXECUTE ON FUNCTION core_meta.op_schema_fingerprint(text)
    TO openerp_app, openerp_migrator, openerp_control;
```

- Hash bảng/cột/kiểu/`NOT NULL`/sequence; loại `plugin_schema_history` (thay đổi khi migration) để fingerprint phản ánh schema nghiệp vụ.
- `SECURITY DEFINER` owner `openerp_meta`; `search_path` khóa; chỉ đọc catalog; không nhận SQL động.
- Plugin role **không** có EXECUTE; Core tính fingerprint khi mở backup run/verify/gate.
- Nếu schema có bảng mới/cột đổi kiểu sau backup → fingerprint khác → proof gate fail-closed (phải backup lại).

### 4.4. `core_meta.op_assert_backup_proof(uuid, text, text, text, text)` (Q13, M-07)

```sql
CREATE OR REPLACE FUNCTION core_meta.op_assert_backup_proof(
    p_tenant uuid,
    p_plugin text,
    p_schema text,
    p_operation text,
    p_proof_token text
)
RETURNS uuid
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = pg_catalog, core_meta
AS $$
DECLARE
    v_att record;
    v_backup record;
    v_max_age integer := 24;
    v_restore_window integer := 7;
    v_token_hash text;
BEGIN
    SELECT coalesce(p.backup_proof_max_age_hours, v_max_age),
           coalesce(p.restore_window_days, v_restore_window)
      INTO v_max_age, v_restore_window
      FROM core_meta.plugin_db_policy p
     WHERE (p.tenant_id = p_tenant AND p.plugin_key = p_plugin)
        OR (p.tenant_id = p_tenant AND p.plugin_key IS NULL)
        OR (p.tenant_id IS NULL AND p.plugin_key = p_plugin)
        OR (p.tenant_id IS NULL AND p.plugin_key IS NULL)
     ORDER BY (p.tenant_id IS NOT NULL) DESC, (p.plugin_key IS NOT NULL) DESC
     LIMIT 1;

    -- M-07: bắt buộc attestation do verifier phát; metadata backup đơn thuần không đủ.
    v_token_hash := encode(sha256(convert_to(coalesce(p_proof_token, ''), 'UTF8')), 'hex');
    SELECT * INTO v_att
      FROM core_meta.plugin_db_backup_attestation a
     WHERE a.token_hash = v_token_hash
     FOR UPDATE;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'PLUGIN_DB_BACKUP_PROOF_TOKEN_REQUIRED'
            USING ERRCODE = 'P0001',
                  DETAIL = format('operation=%s tenant=%s plugin=%s schema=%s',
                                  p_operation, p_tenant, p_plugin, p_schema);
    END IF;
    IF v_att.consumed_at IS NOT NULL THEN
        RAISE EXCEPTION 'PLUGIN_DB_BACKUP_PROOF_TOKEN_CONSUMED'
            USING ERRCODE = 'P0001', DETAIL = format('attestation_id=%s', v_att.id);
    END IF;
    IF v_att.expires_at <= now() THEN
        RAISE EXCEPTION 'PLUGIN_DB_BACKUP_PROOF_TOKEN_EXPIRED'
            USING ERRCODE = 'P0001',
                  DETAIL = format('attestation_id=%s expires_at=%s', v_att.id, v_att.expires_at);
    END IF;
    IF v_att.tenant_id IS DISTINCT FROM p_tenant
       OR v_att.plugin_key IS DISTINCT FROM p_plugin
       OR v_att.schema_name IS DISTINCT FROM p_schema
       OR v_att.operation IS DISTINCT FROM p_operation THEN
        RAISE EXCEPTION 'PLUGIN_DB_BACKUP_PROOF_TOKEN_MISMATCH'
            USING ERRCODE = 'P0001', DETAIL = format('attestation_id=%s', v_att.id);
    END IF;

    SELECT * INTO v_backup
      FROM core_meta.plugin_db_backup b
     WHERE b.id = v_att.backup_id;

    IF NOT FOUND OR v_backup.status NOT IN ('VERIFIED','RESTORED') THEN
        RAISE EXCEPTION 'PLUGIN_DB_BACKUP_PROOF_UNVERIFIABLE'
            USING ERRCODE = 'P0001',
                  DETAIL = format('attestation_id=%s backup_id=%s', v_att.id, v_att.backup_id);
    END IF;
    IF v_backup.tenant_id IS DISTINCT FROM p_tenant
       OR v_backup.plugin_key IS DISTINCT FROM p_plugin
       OR v_backup.schema_name IS DISTINCT FROM p_schema THEN
        RAISE EXCEPTION 'PLUGIN_DB_BACKUP_PROOF_MISMATCH'
            USING ERRCODE = 'P0001', DETAIL = format('backup_id=%s', v_backup.id);
    END IF;
    -- Metadata backup bị sửa sau attestation (checksum/size/location/key) -> checksum mismatch.
    IF v_backup.artifact_sha256 IS DISTINCT FROM v_att.artifact_sha256
       OR v_backup.artifact_size_bytes IS DISTINCT FROM v_att.artifact_size_bytes
       OR v_backup.location_uri IS DISTINCT FROM v_att.location_uri
       OR v_backup.key_id IS DISTINCT FROM v_att.key_id THEN
        RAISE EXCEPTION 'PLUGIN_DB_BACKUP_PROOF_CHECKSUM_MISMATCH'
            USING ERRCODE = 'P0001', DETAIL = format('backup_id=%s', v_backup.id);
    END IF;
    IF v_backup.artifact_sha256 !~ '^[0-9a-f]{64}$'
       OR v_backup.verified_at IS NULL
       OR v_backup.verification_method IS NULL THEN
        RAISE EXCEPTION 'PLUGIN_DB_BACKUP_PROOF_UNVERIFIABLE'
            USING ERRCODE = 'P0001', DETAIL = format('backup_id=%s', v_backup.id);
    END IF;
    -- M-07: key phải còn ACTIVE đúng tenant/plugin tại thời điểm gate.
    IF NOT EXISTS (
        SELECT 1
          FROM core_meta.plugin_db_backup_key k
         WHERE k.key_id = v_backup.key_id
           AND k.tenant_id = p_tenant
           AND k.plugin_key = p_plugin
           AND k.status = 'ACTIVE'
    ) THEN
        RAISE EXCEPTION 'PLUGIN_DB_BACKUP_PROOF_UNVERIFIABLE'
            USING ERRCODE = 'P0001',
                  DETAIL = format('backup_id=%s key_id=%s not_active', v_backup.id, v_backup.key_id);
    END IF;
    IF v_backup.taken_at < now() - make_interval(hours => v_max_age) THEN
        RAISE EXCEPTION 'PLUGIN_DB_BACKUP_PROOF_STALE'
            USING ERRCODE = 'P0001', DETAIL = format('backup_id=%s', v_backup.id);
    END IF;
    IF v_backup.taken_at > now() + interval '5 minutes' THEN
        RAISE EXCEPTION 'PLUGIN_DB_BACKUP_PROOF_UNVERIFIABLE'
            USING ERRCODE = 'P0001', DETAIL = format('backup_id=%s future_taken_at', v_backup.id);
    END IF;
    IF v_backup.retention_until <= now() + make_interval(days => v_restore_window) THEN
        RAISE EXCEPTION 'PLUGIN_DB_BACKUP_PROOF_EXPIRED'
            USING ERRCODE = 'P0001', DETAIL = format('backup_id=%s', v_backup.id);
    END IF;
    IF v_backup.schema_fingerprint IS DISTINCT FROM v_att.schema_fingerprint
       OR v_backup.schema_fingerprint IS DISTINCT FROM
          core_meta.op_schema_fingerprint(p_schema) THEN
        RAISE EXCEPTION 'PLUGIN_DB_BACKUP_PROOF_MISMATCH'
            USING ERRCODE = 'P0001', DETAIL = format('backup_id=%s', v_backup.id);
    END IF;

    UPDATE core_meta.plugin_db_backup_attestation
       SET consumed_at = now(), consumed_by = session_user::text
     WHERE id = v_att.id;

    RETURN v_backup.id;
END;
$$;

ALTER FUNCTION core_meta.op_assert_backup_proof(uuid, text, text, text, text)
    OWNER TO openerp_meta;
REVOKE ALL ON FUNCTION core_meta.op_assert_backup_proof(uuid, text, text, text, text) FROM PUBLIC;
GRANT EXECUTE ON FUNCTION core_meta.op_assert_backup_proof(uuid, text, text, text, text)
    TO openerp_app, openerp_migrator, openerp_control;
```

- Gọi trong transaction DDL trước `DROP/ALTER SCHEMA`/destructive migration; trả `backup_id` hợp lệ hoặc raise.
- **M-07:** không có tham số bypass; `p_proof_token` bắt buộc. Token do `op_issue_backup_proof_attestation` (mục 4.5) phát sau khi Core verifier kiểm storage HEAD/checksum/key. Metadata `plugin_db_backup` giả (checksum 64 hex, `verified_at`, `key_id`/`location_uri` không tồn tại) **không** qua được gate.
- Mã lỗi: `_TOKEN_REQUIRED`, `_TOKEN_CONSUMED`, `_TOKEN_EXPIRED`, `_TOKEN_MISMATCH`, `_REQUIRED`, `_STALE`, `_MISMATCH`, `_CHECKSUM_MISMATCH`, `_UNVERIFIABLE`, `_EXPIRED`.
- **Audit denial:** vì exception rollback transaction, caller (`PluginMigrationExecutor`/lifecycle) phải ghi `BACKUP_PROOF_CHECK`/`BACKUP_PROOF_DENIED` bằng transaction riêng (`REQUIRES_NEW`) trước khi rethrow; test bắt buộc kiểm audit tồn tại sau denial. Gate denial cũng có thể ghi `BACKUP_PROOF_TOKEN_REJECTED` với `detail` chỉ mã lỗi/attestation id (không token).
- Chỉ Core role (`openerp_app`, `openerp_migrator`, `openerp_control`) có EXECUTE; **không** grant cho plugin role/`PUBLIC`; plugin không thể tự gọi để dò metadata.
- `p_operation` được bind cứng vào attestation (`DROP_SCHEMA`, `ALTER_SCHEMA`, `UNINSTALL`, `MIGRATION_DESTRUCTIVE`); token phát cho operation A không dùng cho operation B.
- Gate + DDL cùng transaction: nếu DDL rollback, `consumed_at` rollback theo, token còn dùng được trong TTL; nếu DDL commit, token bị consume. Không gọi gate ở transaction tách rời trước DDL trừ khi caller chấp nhận re-issue khi DDL fail.

### 4.5. `core_meta.op_issue_backup_proof_attestation(...)` (M-07)

Hàm này chỉ ghi attestation; **không** tự kiểm storage (PostgreSQL không truy cập S3/MinIO/filesystem). Core verifier (`PluginDbBackupProofService`) phải HEAD artifact, tính lại/digest checksum, kiểm `key_id` trong secret store/KMS, rồi mới gọi hàm. Hàm kiểm lại metadata/fingerprint/key registry để chống gọi sai.

```sql
CREATE OR REPLACE FUNCTION core_meta.op_issue_backup_proof_attestation(
    p_backup_id uuid,
    p_operation text,
    p_token_hash text,
    p_storage_etag text,
    p_storage_version_id text,
    p_verification_method text,
    p_checked_at timestamptz,
    p_ttl_seconds integer,
    p_issued_by text,
    p_trace_id text
)
RETURNS uuid
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = pg_catalog, core_meta
AS $$
DECLARE
    v_backup record;
    v_max_age integer := 24;
    v_restore_window integer := 7;
    v_att_id uuid;
BEGIN
    IF p_token_hash !~ '^[0-9a-f]{64}$' THEN
        RAISE EXCEPTION 'PLUGIN_DB_BACKUP_PROOF_TOKEN_INVALID' USING ERRCODE = 'P0001';
    END IF;
    IF p_ttl_seconds NOT BETWEEN 60 AND 900 THEN
        RAISE EXCEPTION 'PLUGIN_DB_BACKUP_PROOF_TOKEN_INVALID'
            USING ERRCODE = 'P0001', DETAIL = 'ttl_seconds out of range';
    END IF;
    IF p_operation NOT IN ('DROP_SCHEMA','ALTER_SCHEMA','UNINSTALL','MIGRATION_DESTRUCTIVE') THEN
        RAISE EXCEPTION 'PLUGIN_DB_BACKUP_PROOF_TOKEN_INVALID'
            USING ERRCODE = 'P0001', DETAIL = 'operation invalid';
    END IF;
    IF p_verification_method NOT IN ('STORAGE_HEAD_SHA256','STORAGE_DIGEST_HEAD') THEN
        RAISE EXCEPTION 'PLUGIN_DB_BACKUP_PROOF_TOKEN_INVALID'
            USING ERRCODE = 'P0001', DETAIL = 'verification_method invalid';
    END IF;
    IF p_checked_at < now() - interval '5 minutes'
       OR p_checked_at > now() + interval '1 minute' THEN
        RAISE EXCEPTION 'PLUGIN_DB_BACKUP_PROOF_UNVERIFIABLE'
            USING ERRCODE = 'P0001', DETAIL = 'storage check timestamp invalid';
    END IF;

    SELECT coalesce(p.backup_proof_max_age_hours, v_max_age),
           coalesce(p.restore_window_days, v_restore_window)
      INTO v_max_age, v_restore_window
      FROM core_meta.plugin_db_policy p
     WHERE (p.tenant_id = (SELECT tenant_id FROM core_meta.plugin_db_backup WHERE id = p_backup_id)
            AND p.plugin_key = (SELECT plugin_key FROM core_meta.plugin_db_backup WHERE id = p_backup_id))
        OR (p.tenant_id = (SELECT tenant_id FROM core_meta.plugin_db_backup WHERE id = p_backup_id)
            AND p.plugin_key IS NULL)
        OR (p.tenant_id IS NULL
            AND p.plugin_key = (SELECT plugin_key FROM core_meta.plugin_db_backup WHERE id = p_backup_id))
        OR (p.tenant_id IS NULL AND p.plugin_key IS NULL)
     ORDER BY (p.tenant_id IS NOT NULL) DESC, (p.plugin_key IS NOT NULL) DESC
     LIMIT 1;

    SELECT * INTO v_backup FROM core_meta.plugin_db_backup b WHERE b.id = p_backup_id;
    IF NOT FOUND OR v_backup.status NOT IN ('VERIFIED','RESTORED') THEN
        RAISE EXCEPTION 'PLUGIN_DB_BACKUP_PROOF_UNVERIFIABLE'
            USING ERRCODE = 'P0001', DETAIL = format('backup_id=%s not_verified', p_backup_id);
    END IF;
    IF v_backup.taken_at < now() - make_interval(hours => v_max_age)
       OR v_backup.taken_at > now() + interval '5 minutes' THEN
        RAISE EXCEPTION 'PLUGIN_DB_BACKUP_PROOF_STALE'
            USING ERRCODE = 'P0001', DETAIL = format('backup_id=%s', p_backup_id);
    END IF;
    IF v_backup.retention_until <= now() + make_interval(days => v_restore_window) THEN
        RAISE EXCEPTION 'PLUGIN_DB_BACKUP_PROOF_EXPIRED'
            USING ERRCODE = 'P0001', DETAIL = format('backup_id=%s', p_backup_id);
    END IF;
    IF v_backup.schema_fingerprint IS DISTINCT FROM
       core_meta.op_schema_fingerprint(v_backup.schema_name) THEN
        RAISE EXCEPTION 'PLUGIN_DB_BACKUP_PROOF_MISMATCH'
            USING ERRCODE = 'P0001', DETAIL = format('backup_id=%s', p_backup_id);
    END IF;
    IF NOT EXISTS (
        SELECT 1 FROM core_meta.plugin_db_backup_key k
         WHERE k.key_id = v_backup.key_id
           AND k.tenant_id = v_backup.tenant_id
           AND k.plugin_key = v_backup.plugin_key
           AND k.status = 'ACTIVE'
    ) THEN
        RAISE EXCEPTION 'PLUGIN_DB_BACKUP_PROOF_UNVERIFIABLE'
            USING ERRCODE = 'P0001', DETAIL = format('backup_id=%s key not active', p_backup_id);
    END IF;

    INSERT INTO core_meta.plugin_db_backup_attestation (
        token_hash, backup_id, tenant_id, plugin_key, schema_name, operation,
        artifact_sha256, artifact_size_bytes, location_uri, key_id,
        storage_etag, storage_version_id, schema_fingerprint,
        verification_method, checked_at, expires_at, issued_by, trace_id
    ) VALUES (
        p_token_hash, v_backup.id, v_backup.tenant_id, v_backup.plugin_key,
        v_backup.schema_name, p_operation, v_backup.artifact_sha256,
        v_backup.artifact_size_bytes, v_backup.location_uri, v_backup.key_id,
        p_storage_etag, p_storage_version_id, v_backup.schema_fingerprint,
        p_verification_method, p_checked_at,
        now() + make_interval(secs => p_ttl_seconds), p_issued_by, p_trace_id
    ) RETURNING id INTO v_att_id;

    INSERT INTO core_meta.plugin_db_audit
        (tenant_id, plugin_key, action, actor, trace_id, detail)
    VALUES
        (v_backup.tenant_id, v_backup.plugin_key, 'BACKUP_PROOF_ATTESTED',
         session_user::text, p_trace_id,
         jsonb_build_object('backup_id', v_backup.id, 'attestation_id', v_att_id,
                            'operation', p_operation, 'verification_method', p_verification_method));
    RETURN v_att_id;
END;
$$;

ALTER FUNCTION core_meta.op_issue_backup_proof_attestation(
    uuid, text, text, text, text, text, timestamptz, integer, text, text
) OWNER TO openerp_meta;
REVOKE ALL ON FUNCTION core_meta.op_issue_backup_proof_attestation(
    uuid, text, text, text, text, text, timestamptz, integer, text, text
) FROM PUBLIC;
GRANT EXECUTE ON FUNCTION core_meta.op_issue_backup_proof_attestation(
    uuid, text, text, text, text, text, timestamptz, integer, text, text
) TO openerp_verifier;
```

- Verifier service: `SET LOCAL ROLE openerp_verifier`; gọi hàm; commit; trả token thô cho caller nội bộ trong bộ nhớ. Audit `VERIFIER_ROLE_USED`.
- `openerp_app` **không** có EXECUTE trực tiếp; chỉ qua `SET LOCAL ROLE openerp_verifier` (`INHERIT FALSE, SET TRUE`).
- Không lưu token thô; `token_hash` SHA-256 hex; token 256-bit random (Base64URL) do verifier sinh.
- Hàm không thay thế kiểm tra storage; nếu verifier bị compromise, có thể phát attestation giả — ngoài mô hình đe dọa plugin semi-trusted; audit/least privilege/alert.
- Test bắt buộc: fake checksum/key/location → verifier fail, không attestation; token expired/reused/wrong scope → gate fail; valid artifact → token pass; metadata đổi sau token → `_CHECKSUM_MISMATCH`.

## 5. Role và grant

### 5.1. Role

**Quy ước tên:** `tenant8` = 8 hex đầu UUID tenant; `pluginhash8` = 8 hex đầu SHA-256(`plugin_key`); `gen8` = generation dạng 8 chữ số (ví dụ `g00000003`). Tổng chiều dài role `pdb_<tenant8>_<pluginhash8>_<gen8>` không vượt 63 byte.

| Role | Thuộc tính | Grant chính | Không được |
| :--- | :--- | :--- | :--- |
| `openerp_meta` | `NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE` | Owner `core_meta`, `core_read`; SELECT cột nguồn; EXECUTE function | Login; grant cho plugin; DML bảng nghiệp vụ |
| `openerp_control` | `NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB CREATEROLE`; member `pg_signal_backend` | `CREATE/ALTER/DROP ROLE`, `pg_terminate_backend`; admin option trên role ổn định do nó tạo; set GUC **user-settable** (`search_path`, `statement_timeout`, `lock_timeout`, `idle_in_transaction_session_timeout`, `application_name`) và membership | Login; plugin/runtime dùng trực tiếp; sở hữu bảng/schema; **set GUC SUSET** (M-02) |
| `openerp_migrator` | `NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE` | Member `<schema>_owner` với `SET TRUE, INHERIT FALSE`; member `openerp_meta` (`SET TRUE, INHERIT FALSE`, chỉ provisioning contract view); DDL migration qua `SET LOCAL ROLE <schema>_owner`; INSERT/SELECT `plugin_migration_run`; INSERT audit | Runtime HTTP; login; DDL ngoài schema được cấp |
| `openerp_provisioner` (M-05) | `LOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE CONNECTION LIMIT <small>`; password secret store; `VALID UNTIL` do ops; **S-15:** `search_path=pg_catalog` | Member `openerp_migrator` với `INHERIT FALSE, SET TRUE`; connection chỉ backend/migration job (loopback/network policy); `application_name=openerp-provisioner`; audit `MIGRATION_ROLE_USED` | Runtime HTTP/plugin; sở hữu object; `CREATEROLE`/`CREATEDB`; login từ mạng ngoài; `search_path` chứa `public`/`"$user"` |
| `openerp_verifier` (M-07, S-23) | `NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE` | `USAGE core_meta`; `SELECT` `plugin_db_backup`/`plugin_db_policy`/`plugin_db_backup_key`; `INSERT/SELECT` `plugin_db_audit` + `USAGE, SELECT` sequence `plugin_db_audit_id_seq`; policy audit INSERT/SELECT (mục 8); `EXECUTE` `op_schema_fingerprint` và `op_issue_backup_proof_attestation` (hàm `SECURITY DEFINER` ghi attestation; verifier **không** `INSERT` trực tiếp); chỉ dùng qua `SET LOCAL ROLE` bởi `PluginDbBackupProofService`; audit `VERIFIER_ROLE_USED` | Login; DML backup/plugin/credential/secret; phát attestation ngoài service; grant cho plugin |
| `<schema>_owner` | `NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE` | Owner schema/bảng/sequence/function của đúng schema; cấp membership cho `openerp_migrator` (`SET TRUE, INHERIT FALSE`) và `prs_*` tạm (`SET TRUE, INHERIT FALSE`) | Login; role khác; schema khác |
| `<schema>_backup` | `NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE` | `USAGE` schema; `SELECT` bảng/sequence | DML; DDL; `public` |
| `pbk_<tenant8>_<pluginhash8>_<run8>` | tạo `NOLOGIN`; sau DBA settings → `LOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE CONNECTION LIMIT 1 VALID UNTIL '<ts>'` | Member `<schema>_backup`; dùng `pg_dump`; binding `PENDING` → `ACTIVE` sau settings | DML; DDL; role khác; schema khác |
| `prs_<tenant8>_<pluginhash8>_<run8>` | tạo `NOLOGIN`; sau DBA settings → `LOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE CONNECTION LIMIT 1 VALID UNTIL '<ts>'` | Member `<schema>_owner` đúng schema (`SET TRUE, INHERIT FALSE`); chỉ cấp khi `RESTORING`; DB/schema target **pre-provisioned**; chạy `pg_restore --role=<schema>_owner --schema=...` (drill no `--clean`) | `CREATE DATABASE`/`CREATE SCHEMA`; `openerp_migrator`; schema khác; runtime thường |
| `<schema>_app` | `NOLOGIN` (khuyến nghị; container legacy có thể `LOGIN` để giữ hành vi S20), `NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE` | `USAGE` schema; `SELECT/INSERT/UPDATE/DELETE` bảng; `USAGE/SELECT` sequence; `USAGE` schema producer + `SELECT` contract view (grant ổn định) | `CREATE`; owner; `TRUNCATE`; `REFERENCES`; `TRIGGER`; `public` |
| `pdb_<tenant8>_<pluginhash8>_<gen8>` | tạo `NOLOGIN`, sau DBA settings → `LOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE INHERIT CONNECTION LIMIT <n> VALID UNTIL '<ts>'` | Member `<schema>_app` + `tenant_<id8>_reader`; **không** nhận grant contract trực tiếp | Grant trực tiếp; role khác; DDL |
| `tenant_<id8>_reader` | `NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE` | `USAGE core_read`; `SELECT` view Core; EXECUTE `op_plugin_tenant()` | Bảng gốc; schema plugin; DDL |
| `openerp_app` | `LOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE` (hiện hành) | Core runtime; `USAGE core_meta`; DML control plane; member `openerp_control` với `INHERIT FALSE, SET TRUE` (PG16) | Plugin schema; direct role; `CREATEROLE` trực tiếp |
| `openerp_platform` | `LOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE` | Platform admin; SELECT/UPDATE policy/credential status (không secret) qua policy tên | Plugin data; `BYPASSRLS` |

`openerp_platform` có thể chưa tồn tại ở deployment cũ; migration/runbook Sprint 19 phải tạo trước khi cấp quyền platform. Nếu không có platform role, chỉ dùng `openerp_app` cho tenant và không mở endpoint platform.

```sql
-- DBA/superuser bootstrap (một lần). Không nằm trong migration openerp_app.
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'openerp_meta') THEN
        CREATE ROLE openerp_meta NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'openerp_migrator') THEN
        CREATE ROLE openerp_migrator NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'openerp_control') THEN
        CREATE ROLE openerp_control NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB CREATEROLE;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'openerp_provisioner') THEN
        CREATE ROLE openerp_provisioner LOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE
            CONNECTION LIMIT 4;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'openerp_verifier') THEN
        CREATE ROLE openerp_verifier NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
    END IF;
END $$;

GRANT pg_signal_backend TO openerp_control;
GRANT openerp_control TO openerp_app WITH INHERIT FALSE, SET TRUE;
GRANT openerp_migrator TO openerp_provisioner WITH INHERIT FALSE, SET TRUE;
-- M-07: verifier chỉ dùng qua SET LOCAL ROLE; app không INSERT attestation trực tiếp.
GRANT openerp_verifier TO openerp_app WITH INHERIT FALSE, SET TRUE;

-- M-02: GUC SUSET do DBA/superuser set; openerp_control không set được.
ALTER ROLE openerp_provisioner SET log_statement = 'ddl';
ALTER ROLE openerp_provisioner SET log_parameter_max_length = 0;
ALTER ROLE openerp_provisioner SET log_min_duration_statement = -1;
ALTER ROLE openerp_provisioner SET statement_timeout = 0;
-- S-15: bỏ default "$user", public; chỉ pg_catalog (schema đích được qualify/SET trong transaction).
ALTER ROLE openerp_provisioner SET search_path = pg_catalog;
-- openerp_control/openerp_migrator/openerp_meta là NOLOGIN; role setting không áp dụng
-- khi SET ROLE từ session_user khác. Audit control-plane/migration/meta ở application layer.
-- Role động pdb_*/pbk_*/prs_*: DBA settings job áp cùng bộ giá trị sau khi role tạo NOLOGIN.

-- Remediation D01/D05: role cũ có thể đang BYPASSRLS; hạ về NOBYPASSRLS.
ALTER ROLE openerp_meta NOBYPASSRLS;
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'openerp_platform') THEN
        ALTER ROLE openerp_platform NOBYPASSRLS;
    END IF;
END $$;
```

- `openerp_control` do DBA/bootstrap tạo bằng role có `CREATEROLE`; nếu role chạy migration không có `CREATEROLE`, DBA chạy runbook trước và migration chỉ verify tồn tại, fail-closed nếu thiếu.
- **`openerp_provisioner`** là connection identity duy nhất cho migration/provisioning (M-05); DBA đặt password từ secret manager bằng `ALTER ROLE openerp_provisioner PASSWORD '<secret>'` (không ghi secret vào docs/repo/image), rotate theo ops; `pg_hba`/network chỉ cho backend/migration job. `openerp_migrator`/`openerp_control`/`openerp_meta`/`openerp_verifier` vẫn `NOLOGIN`.
- **S-15:** `openerp_provisioner` có `search_path=pg_catalog` (không `"$user", public`); migration/contract provisioning phải qualify schema hoặc `SET LOCAL search_path` trong transaction; test `SHOW search_path`.
- **M-07 `openerp_verifier`:** chỉ verifier service dùng qua `SET LOCAL ROLE openerp_verifier` trong transaction ngắn; audit `VERIFIER_ROLE_USED`; không login; không DML backup/plugin; `openerp_app` không có `INSERT` attestation trực tiếp.
- **DBA settings job (M-02):** job do DBA/ops sở hữu credential superuser, chạy ngoài Core app, poll `plugin_db_role_binding WHERE status='PENDING'` (cho `pdb_*`) và `plugin_db_backup`/`plugin_db_restore_run WHERE role_settings_status='PENDING_DBA'` (cho `pbk_*`/`prs_*`), chỉ áp đúng bộ `ALTER ROLE ... SET log_statement/log_parameter_max_length/log_min_duration_statement` cho role name khớp `^(pdb|pbk|prs)_[a-f0-9]{8}_[a-f0-9]{8}_[a-z0-9]{8}$`, cập nhật `settings_status='APPLIED'`/`role_settings_status='APPLIED'` + audit; **không** nhận SQL tự do từ bảng khác. Job dừng → fail-closed.
- `GRANT pg_signal_backend` và `GRANT <role> TO <member> WITH INHERIT FALSE, SET TRUE` yêu cầu PostgreSQL 16 (đúng giả định đầu tài liệu); nếu deployment <16, phải nâng cấp hoặc dùng cơ chế control-plane tương đương có audit — không hạ chuẩn xuống `openerp_app` có `CREATEROLE`.
- `openerp_meta` không login; `openerp_migrator` không login; `openerp_control` không login; cả ba không dùng cho runtime HTTP.
- `openerp_control` chỉ được dùng qua `SET LOCAL ROLE openerp_control` trong transaction ngắn của `PluginDbRoleControlService`; `RESET ROLE` trước commit; audit `PLUGIN_DB_CONTROL_ROLE_USED`.
- Membership `openerp_control` → `<schema>_app`/`tenant_<id8>_reader` phải có `INHERIT FALSE` (kiểm `pg_auth_members.inherit_option`); nếu PostgreSQL cấp admin option kèm inherit khi tạo role, chạy lại `GRANT <schema>_app TO openerp_control WITH ADMIN TRUE, INHERIT FALSE, SET FALSE` (và tương tự cho `tenant_<id8>_reader`) để control role không tự có DML plugin. `pg_signal_backend` giữ inherit để `pg_terminate_backend` hoạt động khi `SET ROLE`.
- Với role ổn định do `openerp_control` tạo, PostgreSQL cấp admin option cho creator; với role legacy do DBA tạo, DBA phải chạy `GRANT <schema>_app TO openerp_control WITH ADMIN OPTION, INHERIT FALSE, SET FALSE` (hoặc grant membership tương đương) trước khi control-plane cấp generation. Preflight kiểm `pg_auth_members.admin_option`; thiếu → fail-closed.
- Thứ tự thực thi migration: tạo role → tạo schema → tạo bảng/function/view → `ALTER OWNER` → grant/RLS. Không tạo bảng trước role owner.

**Khởi tạo owner (migration):**

```sql
ALTER SCHEMA core_meta OWNER TO openerp_meta;
ALTER SCHEMA core_read OWNER TO openerp_meta;
ALTER TABLE core_meta.plugin_db_credential OWNER TO openerp_meta;
ALTER TABLE core_meta.plugin_db_secret OWNER TO openerp_meta;
ALTER TABLE core_meta.plugin_db_role_binding OWNER TO openerp_meta;
ALTER TABLE core_meta.plugin_db_policy OWNER TO openerp_meta;
ALTER TABLE core_meta.plugin_db_audit OWNER TO openerp_meta;
ALTER TABLE core_meta.plugin_migration_run OWNER TO openerp_meta;
ALTER TABLE core_meta.plugin_cross_plugin_grant OWNER TO openerp_meta;
ALTER TABLE core_meta.plugin_db_backup OWNER TO openerp_meta;
ALTER TABLE core_meta.plugin_db_restore_run OWNER TO openerp_meta;
ALTER TABLE core_meta.plugin_db_health OWNER TO openerp_meta;
ALTER FUNCTION public.op_plugin_tenant() OWNER TO openerp_meta;
ALTER FUNCTION core_meta.enforce_tenant_column() OWNER TO openerp_meta;
ALTER FUNCTION core_meta.op_schema_fingerprint(text) OWNER TO openerp_meta;
ALTER FUNCTION core_meta.op_assert_backup_proof(uuid, text, text, text, text) OWNER TO openerp_meta;
ALTER FUNCTION core_meta.op_issue_backup_proof_attestation(
    uuid, text, text, text, text, text, timestamptz, integer, text, text
) OWNER TO openerp_meta;
ALTER TABLE core_meta.plugin_db_backup_key OWNER TO openerp_meta;
ALTER TABLE core_meta.plugin_db_backup_attestation OWNER TO openerp_meta;
-- Schema dữ liệu plugin (Q13): owner per schema, migrator chỉ membership SET TRUE.
ALTER SCHEMA tenant_<id8>_<plugin> OWNER TO <schema>_owner;
ALTER TABLE tenant_<id8>_<plugin>.<table> OWNER TO <schema>_owner;
ALTER SEQUENCE tenant_<id8>_<plugin>.<sequence> OWNER TO <schema>_owner;
```

- `openerp_meta` phải tồn tại trước (DBA runbook/migration); `openerp_migrator` chỉ tạo object rồi chuyển owner.
- Production: DBA runbook tạo object với owner `openerp_meta` hoặc cấp quyền `ALTER OWNER` tạm thời. `openerp_migrator` chỉ được grant `openerp_meta` với `INHERIT FALSE, SET TRUE` (PG16) để provisioning contract view trong transaction ngắn; **không** grant thường trực/không `INHERIT`; `openerp_meta` đã `NOBYPASSRLS` nên không lấy được bypass trần.
- Không cấp `openerp_meta` quyền login.

### 5.2. Grant schema plugin

```sql
-- Chạy bằng openerp_control/DBA khi provision schema mới.
CREATE ROLE <schema>_owner NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
CREATE ROLE <schema>_backup NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
ALTER SCHEMA tenant_<id8>_<plugin> OWNER TO <schema>_owner;
GRANT <schema>_owner TO openerp_migrator WITH INHERIT FALSE, SET TRUE;
GRANT USAGE ON SCHEMA tenant_<id8>_<plugin> TO <schema>_backup;
GRANT SELECT ON ALL TABLES IN SCHEMA tenant_<id8>_<plugin> TO <schema>_backup;
GRANT SELECT ON ALL SEQUENCES IN SCHEMA tenant_<id8>_<plugin> TO <schema>_backup;
ALTER DEFAULT PRIVILEGES FOR ROLE <schema>_owner IN SCHEMA tenant_<id8>_<plugin>
    GRANT SELECT ON TABLES TO <schema>_backup;
ALTER DEFAULT PRIVILEGES FOR ROLE <schema>_owner IN SCHEMA tenant_<id8>_<plugin>
    GRANT SELECT ON SEQUENCES TO <schema>_backup;
```

- Schema/object legacy vẫn thuộc `openerp_migrator`; migration/backfill chạy `ALTER SCHEMA/ALTER TABLE/ALTER SEQUENCE/ALTER VIEW ... OWNER TO <schema>_owner` cho schema, bảng, sequence, function, view; sau đó `openerp_migrator` chỉ là member `SET TRUE`. Chưa backfill xong → **không** cấp `prs_*` và chặn restore (`PLUGIN_DB_RESTORE_OWNER_NOT_MIGRATED`).
- `<schema>_owner` không login; không grant cho plugin runtime; chỉ `openerp_migrator`/`prs_*` membership.
- `pg_dump` chạy bằng `pbk_*` (member `<schema>_backup`), không dùng `openerp_migrator`/`openerp_app`.
- Khi chạy migration/provisioning, connection là `openerp_provisioner`; `SET LOCAL ROLE openerp_migrator` rồi `SET LOCAL ROLE <schema>_owner` trong transaction; `RESET ROLE` về provisioner trước commit; audit `MIGRATION_ROLE_USED` ghi **ngoài** transaction DDL, bằng `openerp_migrator`/`openerp_app`, không bằng owner (S-17; mục 7.6).

```sql
-- Chạy bằng openerp_control/DBA; role ổn định.
GRANT USAGE ON SCHEMA tenant_<id8>_<plugin> TO <schema>_app;
REVOKE CREATE ON SCHEMA tenant_<id8>_<plugin> FROM <schema>_app;
REVOKE ALL ON SCHEMA public FROM <schema>_app;

GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA tenant_<id8>_<plugin>
    TO <schema>_app;
GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA tenant_<id8>_<plugin>
    TO <schema>_app;
ALTER DEFAULT PRIVILEGES FOR ROLE <schema>_owner IN SCHEMA tenant_<id8>_<plugin>
    GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO <schema>_app;
ALTER DEFAULT PRIVILEGES FOR ROLE <schema>_owner IN SCHEMA tenant_<id8>_<plugin>
    GRANT USAGE, SELECT ON SEQUENCES TO <schema>_app;
```

- **Không** `GRANT ALL PRIVILEGES` (tránh `TRUNCATE/REFERENCES/TRIGGER`).
- **Không** `GRANT CREATE` trên schema.
- **Không** grant `public`.
- `pdb_*` không nhận grant trực tiếp; membership `<schema>_app`.
- Role direct cần `USAGE` schema producer cho contract view; grant riêng theo contract.

### 5.3. Grant role direct

```sql
-- Bước A1 — openerp_app (tenant context từ token): tạo binding PENDING.
INSERT INTO core_meta.plugin_db_role_binding
    (role_name, tenant_id, plugin_key, schema_name, status, settings_status,
     valid_until, credential_id)
VALUES ('pdb_<tenant8>_<pluginhash8>_<gen8>', '<tenant>', '<plugin>',
        'tenant_<id8>_<plugin>', 'PENDING', 'PENDING_DBA', '<timestamp>', NULL);

-- Bước A2 — PluginDbRoleControlService (openerp_control, qua SET LOCAL ROLE):
-- Chỉ role attributes + membership + GUC user-settable. Role tạo NOLOGIN.
BEGIN;
SET LOCAL ROLE openerp_control;
CREATE ROLE pdb_<tenant8>_<pluginhash8>_<gen8>
    NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE
    INHERIT CONNECTION LIMIT <n> VALID UNTIL '<timestamp>';
GRANT <schema>_app TO pdb_<tenant8>_<pluginhash8>_<gen8>;
GRANT tenant_<id8>_reader TO pdb_<tenant8>_<pluginhash8>_<gen8>;
-- M-03: search_path là danh sách schema; KHÔNG quote cả danh sách.
ALTER ROLE pdb_<tenant8>_<pluginhash8>_<gen8>
    SET search_path = tenant_<id8>_<plugin>, pg_catalog;
ALTER ROLE pdb_<tenant8>_<pluginhash8>_<gen8>
    SET statement_timeout = '<n>ms';
ALTER ROLE pdb_<tenant8>_<pluginhash8>_<gen8>
    SET lock_timeout = '<n>ms';
ALTER ROLE pdb_<tenant8>_<pluginhash8>_<gen8>
    SET idle_in_transaction_session_timeout = '<n>ms';
ALTER ROLE pdb_<tenant8>_<pluginhash8>_<gen8>
    SET application_name = 'openerp:<tenant8>:<plugin>';
RESET ROLE;
COMMIT;

-- Bước B — DBA/superuser settings job (SUSET; ngoài openerp_control):
ALTER ROLE pdb_<tenant8>_<pluginhash8>_<gen8> SET log_statement = 'all';
ALTER ROLE pdb_<tenant8>_<pluginhash8>_<gen8> SET log_parameter_max_length = 0;
ALTER ROLE pdb_<tenant8>_<pluginhash8>_<gen8> SET log_min_duration_statement = -1;
UPDATE core_meta.plugin_db_role_binding
   SET settings_status = 'APPLIED', settings_applied_at = now(),
       settings_applied_by = 'openerp_dba_job'
 WHERE role_name = 'pdb_...' AND settings_status = 'PENDING_DBA';

-- Bước C — sau khi đọc settings_status='APPLIED':
-- C1. openerp_control (SET LOCAL ROLE): ALTER ROLE pdb_... LOGIN; RESET ROLE; COMMIT.
-- C2. openerp_app: ghi secret; INSERT credential ACTIVE; cập nhật binding ACTIVE.
INSERT INTO core_meta.plugin_db_credential (...) VALUES (... status 'ACTIVE' ...);
UPDATE core_meta.plugin_db_role_binding SET status = 'ACTIVE', credential_id = ...
 WHERE role_name = 'pdb_...';
```

- `VALID UNTIL` phải khớp `expires_at + grace`.
- `CONNECTION LIMIT` theo policy.
- `openerp_control` **không** set `log_statement`/`log_parameter_max_length`/`log_min_duration_statement` (SUSET) — sẽ `permission denied` (M-02). Nếu job chưa `APPLIED` trong `settings_deadline` → drop role, audit `LOG_SETTINGS_PENDING`, lỗi `PLUGIN_DB_LOG_SETTINGS_PENDING`; không trả descriptor.
- Không `ALTER ROLE <role> SET role`/`search_path` chứa `public`/schema khác.
- Role direct có thể `SET ROLE <schema>_app`/`tenant_<id8>_reader`; không role khác.
- Role direct **không** nhận `GRANT SELECT` contract view trực tiếp; quyền đến qua membership `<schema>_app` đã được grant ổn định (D04). Rotation không cần grant lại contract.

**PgBouncer (S-03/S-11 — thiết kế đã chốt cổng `6432`):** mặc định descriptor trỏ endpoint PostgreSQL trực tiếp (`5432` primary, `5433` replica). Khi bật PgBouncer (`docker/pgbouncer/pgbouncer.ini`), **bắt buộc** chuyển từ `pool_mode = transaction` + `userlist.txt` tĩnh sang:
- `pool_mode = session` (giữ nguyên `session_user = pdb_*`, `public.op_plugin_tenant()`, role default GUCs `search_path`/`statement_timeout`/`log_statement` và `CONNECTION LIMIT`).
- `auth_type = scram-sha-256`, `auth_user = pgbouncer_auth`, `auth_query = SELECT usename, passwd FROM pg_catalog.op_pgbouncer_lookup($1)` (hàm `SECURITY DEFINER` do DBA sở hữu chỉ cấp `EXECUTE` cho `pgbouncer_auth`; **cấm** expose `pg_shadow` hay function này cho role plugin/`openerp_app`).
- `ignore_startup_parameters = extra_float_digits`, `server_reset_query = DISCARD ALL`.
- **Kiểm chứng bắt buộc trong `TR-S21-001`:** kết nối hai tenant A/B qua cổng `6432` kiểm tra `session_user`, `op_plugin_tenant()`, role GUC, `CONNECTION LIMIT`, và xác nhận tái sử dụng connection server không làm rò dữ liệu tenant A sang B (`S-11`).

### 5.4. Tenant reader

```sql
CREATE ROLE tenant_<id8>_reader
    NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
GRANT USAGE ON SCHEMA core_read TO tenant_<id8>_reader;
GRANT SELECT ON core_read.user_scope_v,
                 core_read.user_manager_edge_v,
                 core_read.department_closure_v
    TO tenant_<id8>_reader;
GRANT EXECUTE ON FUNCTION public.op_plugin_tenant() TO tenant_<id8>_reader;
```

- Tạo lazily khi plugin direct đầu tiên của tenant được cấp.
- Revoke khi tenant `DISABLED`/không còn plugin direct; không drop nếu còn role direct.

### 5.5. Grant `core_meta`

```sql
GRANT USAGE ON SCHEMA core_meta TO openerp_app, openerp_platform, openerp_migrator, openerp_verifier;
GRANT SELECT, INSERT, UPDATE, DELETE
    ON core_meta.plugin_db_credential,
       core_meta.plugin_db_secret,
       core_meta.plugin_db_role_binding,
       core_meta.plugin_db_policy,
       core_meta.plugin_cross_plugin_grant,
       core_meta.plugin_migration_run,
       core_meta.plugin_db_backup,
       core_meta.plugin_db_restore_run,
       core_meta.plugin_db_health,
       core_meta.plugin_db_backup_key
    TO openerp_app;
-- M-07: app chỉ đọc attestation; ghi qua hàm SECURITY DEFINER của openerp_verifier.
GRANT SELECT ON core_meta.plugin_db_backup_attestation TO openerp_app;
GRANT SELECT, INSERT
    ON core_meta.plugin_db_audit TO openerp_app;
-- M-04/S-23: plugin_db_audit.id là bigserial; mọi role INSERT audit (app/migrator/verifier)
-- phải có sequence grant, nếu không INSERT audit fail.
GRANT USAGE, SELECT ON SEQUENCE core_meta.plugin_db_audit_id_seq
    TO openerp_app, openerp_migrator, openerp_verifier;
GRANT SELECT
    ON core_meta.plugin_db_credential,
       core_meta.plugin_db_role_binding,
       core_meta.plugin_db_audit,
       core_meta.plugin_cross_plugin_grant,
       core_meta.plugin_migration_run,
       core_meta.plugin_db_backup,
       core_meta.plugin_db_restore_run,
       core_meta.plugin_db_health
    TO openerp_platform;
GRANT SELECT, INSERT, UPDATE
    ON core_meta.plugin_db_policy TO openerp_platform;
GRANT INSERT, SELECT
    ON core_meta.plugin_migration_run TO openerp_migrator;
GRANT SELECT, INSERT, UPDATE
    ON core_meta.plugin_cross_plugin_grant TO openerp_migrator;
GRANT SELECT ON core_meta.plugin_db_backup,
                 core_meta.plugin_db_restore_run
    TO openerp_migrator;
GRANT INSERT, SELECT ON core_meta.plugin_db_audit TO openerp_migrator;
-- M-07: verifier đọc backup/policy/key, ghi audit, gọi hàm phát attestation.
GRANT SELECT ON core_meta.plugin_db_backup,
                 core_meta.plugin_db_policy,
                 core_meta.plugin_db_backup_key
    TO openerp_verifier;
GRANT INSERT, SELECT ON core_meta.plugin_db_audit TO openerp_verifier;
GRANT EXECUTE ON FUNCTION core_meta.op_issue_backup_proof_attestation(
    uuid, text, text, text, text, text, timestamptz, integer, text, text
) TO openerp_verifier;
REVOKE ALL ON SCHEMA core_meta FROM PUBLIC;
```

- `openerp_app` không có `UPDATE/DELETE` trên `plugin_db_audit` (append-only).
- **M-04:** `GRANT USAGE, SELECT ON SEQUENCE core_meta.plugin_db_audit_id_seq` là bắt buộc cho `openerp_app` và `openerp_migrator`; nếu chuyển `id` sang `identity`/UUID phải cập nhật grant tương ứng. Test `INSERT ... RETURNING id` + `UPDATE/DELETE` denied.
- **S-23 (0.7):** `openerp_verifier` ghi `VERIFIER_ROLE_USED` bằng chính role verifier (S-17) nên cũng nhận `USAGE, SELECT` sequence; **không** cấp `UPDATE/DELETE` bảng audit. Sequence grant một mình chưa đủ vì `plugin_db_audit` `FORCE RLS`: cần policy audit INSERT/SELECT cho verifier (mục 8). Actual PG16.16: trước grant `RC=3 permission denied for sequence`; sau grant thiếu policy `RC=3 new row violates row-level security policy`; đủ grant + policy `RC=0`, `INSERT ... RETURNING id` trả id, `UPDATE/DELETE` denied, app/migrator insert rc=0.
- `openerp_platform` không có quyền trên `plugin_db_secret` (không xem ciphertext).
- `openerp_migrator` chỉ ghi/đọc `plugin_migration_run`, đọc backup/restore proof, ghi audit denial; **không** đọc credential/policy/secret.
- **M-07:** `openerp_verifier` chỉ `SELECT` backup/policy/key, `INSERT/SELECT` audit, `USAGE, SELECT` sequence audit (S-23), `EXECUTE` hàm phát attestation; **không** có `INSERT` trực tiếp `plugin_db_backup_attestation` (chỉ hàm SECURITY DEFINER ghi) và **không** có DML `plugin_db_backup`/credential/secret. `openerp_app` chỉ `SELECT` attestation, không `INSERT/UPDATE/DELETE`; gate `op_assert_backup_proof` (SECURITY DEFINER) là nơi duy nhất consume token.
- `plugin_db_backup_key` chỉ control plane/verifier; plugin role không đọc/ghi. `kms_ref` không phải key material.
- Plugin role không có `USAGE core_meta`; plugin chỉ push health/proof qua API control plane.
- **Trust boundary:** plugin semi-trusted + ops lỗi metadata; superuser/Core DB admin có thể sửa bảng/function và nằm ngoài mô hình đe dọa — ghi residual, không tuyên bố chống được DB admin độc hại.

### 5.6. Role backup/restore tạm (Q13, M-06)

```sql
-- Backup run: openerp_control tạo role tạm NOLOGIN, member <schema>_backup.
CREATE ROLE pbk_<tenant8>_<pluginhash8>_<run8>
    NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE
    CONNECTION LIMIT 1 VALID UNTIL '<deadline>';
GRANT <schema>_backup TO pbk_<tenant8>_<pluginhash8>_<run8>;
-- M-03: search_path là danh sách; KHÔNG quote cả danh sách.
ALTER ROLE pbk_<tenant8>_<pluginhash8>_<run8>
    SET search_path = tenant_<id8>_<plugin>, pg_catalog;
ALTER ROLE pbk_<tenant8>_<pluginhash8>_<run8>
    SET statement_timeout = '0';  -- pg_dump có thể chạy lâu; deadline/TTL là chặn cứng
ALTER ROLE pbk_<tenant8>_<pluginhash8>_<run8>
    SET application_name = 'openerp-backup:<tenant8>:<plugin>:<run8>';
-- DBA settings job: log_statement='all', log_parameter_max_length=0,
-- log_min_duration_statement=-1; set plugin_db_backup.role_settings_status='APPLIED'.
-- Sau đó openerp_control: ALTER ROLE pbk_... LOGIN; cấp secret/run descriptor.
-- Kết thúc run: terminate backend, DROP ROLE; audit BACKUP_ROLE_REVOKED.

-- M-06 — PRE-PROVISION target TRƯỚC khi cấp prs_* (role prs_* chưa tồn tại ở bước này).
-- Drill DB/schema do DBA/ops (hoặc Core owner có CREATEDB) tạo; KHÔNG do prs_*.
CREATE DATABASE <drill_db> OWNER <drill_owner>;          -- DBA/superuser; pg_database.owner <> prs_*
-- M-06: chặn PUBLIC tạo schema/kết nối; role thật được grant CONNECT tường minh sau.
REVOKE CREATE, CONNECT ON DATABASE <drill_db> FROM PUBLIC;
-- Kết nối <drill_db>:
CREATE SCHEMA tenant_<id8>_<plugin> AUTHORIZATION <schema>_owner;  -- owner đúng; không phải prs_*
-- Production: DB/schema target phải được pre-provision tương tự TRƯỚC khi restore run.
REVOKE CREATE, CONNECT ON DATABASE <tenant_db> FROM PUBLIC;
-- Production schema đã tồn tại owner <schema>_owner; không drop/create schema trong restore.
-- Chạy PREFLIGHT target-level (bước 0–2, 4–5 dưới đây) TRƯỚC khi tạo prs_*; fail → không tạo role.

-- Restore run: openerp_control tạo role tạm NOLOGIN, member <schema>_owner đúng schema.
CREATE ROLE prs_<tenant8>_<pluginhash8>_<run8>
    NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE
    CONNECTION LIMIT 1 VALID UNTIL '<deadline>';
-- GRANT CONNECT sau khi role tồn tại (target DB đã pre-provisioned ở trên).
GRANT CONNECT ON DATABASE <target_db> TO prs_<tenant8>_<pluginhash8>_<run8>;
-- M-06: --role=<schema>_owner chỉ hoạt động khi membership có SET TRUE.
-- INHERIT FALSE để prs_* không có quyền owner ngoài lúc pg_restore chủ động SET ROLE.
GRANT <schema>_owner TO prs_<tenant8>_<pluginhash8>_<run8> WITH INHERIT FALSE, SET TRUE;
ALTER ROLE prs_<tenant8>_<pluginhash8>_<run8>
    SET search_path = tenant_<id8>_<plugin>, pg_catalog;
ALTER ROLE prs_<tenant8>_<pluginhash8>_<run8>
    SET statement_timeout = '0';
ALTER ROLE prs_<tenant8>_<pluginhash8>_<run8>
    SET application_name = 'openerp-restore:<tenant8>:<plugin>:<run8>';
-- DBA settings job áp log_statement='all' + plugin_db_restore_run.role_settings_status='APPLIED';
-- sau đó openerp_control mới LOGIN và cấp prs_* + key/location.
-- Kết thúc run: terminate backend; REVOKE ALL ON DATABASE <target_db> FROM prs_*; DROP ROLE;
-- audit RESTORE_ROLE_REVOKED. (Database CONNECT grant là dependency của DROP ROLE.)

-- M-06 — PREFLIGHT fail-closed (chạy bằng Core/DBA, không phải prs_*).
-- Target-level (0–2, 4–5) chạy TRƯỚC khi tạo prs_*; role-level (3) chạy sau khi tạo role,
-- TRƯỚC khi cấp key/location. Fail bất kỳ bước → không tạo prs_*/không trả key.
-- 0) Kiểm catalog trước; has_database_privilege() ném SQLSTATE 3D000 nếu DB không tồn tại (không trả f).
SELECT count(*) FROM pg_database WHERE datname = '<target_db>';                    -- phải 1
SELECT pg_get_userbyid(datdba) FROM pg_database WHERE datname = '<target_db>';     -- phải <> prs_*
-- 1) Quyền database của prs_*: không CREATE schema/database; có CONNECT tường minh.
SELECT has_database_privilege('prs_...', '<target_db>', 'CREATE');                 -- phải f
SELECT has_database_privilege('prs_...', '<target_db>', 'CONNECT');                -- phải t
-- 2) Schema target tồn tại và owner đúng.
SELECT nspowner::regrole FROM pg_namespace WHERE nspname = 'tenant_<id8>_<plugin>'; -- = <schema>_owner
-- 3) Membership SET TRUE cho --role (INHERIT FALSE nên has_schema_privilege có thể f; dùng pg_has_role).
SELECT pg_has_role('prs_...', '<schema>_owner', 'SET');                            -- phải t
-- 4) Toàn bộ object nghiệp vụ (bảng/partition/sequence/index/matview/foreign table) owner đúng.
SELECT count(*) FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace
 WHERE n.nspname = 'tenant_<id8>_<plugin>'
   AND c.relkind IN ('r','p','S','i','m','f')
   AND c.relowner <> '<schema>_owner'::regrole;                                     -- phải 0
SELECT count(*) FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace
 WHERE n.nspname = 'tenant_<id8>_<plugin>' AND c.relkind = 'v'
   AND c.relname NOT LIKE 'api\_%\_v' AND c.relowner <> '<schema>_owner'::regrole;  -- phải 0
SELECT count(*) FROM pg_proc p JOIN pg_namespace n ON n.oid = p.pronamespace
 WHERE n.nspname = 'tenant_<id8>_<plugin>' AND p.proowner <> '<schema>_owner'::regrole; -- phải 0
SELECT count(*) FROM pg_type t JOIN pg_namespace n ON n.oid = t.typnamespace
 WHERE n.nspname = 'tenant_<id8>_<plugin>' AND t.typrelid = 0 AND t.typelem = 0
   AND t.typowner <> '<schema>_owner'::regrole;                                      -- phải 0 (domain/enum)
-- 5) Contract view api_*_v (nếu có) thuộc openerp_meta; không trộn owner khác.
SELECT count(*) FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace
 WHERE n.nspname = 'tenant_<id8>_<plugin>' AND c.relkind = 'v'
   AND c.relname LIKE 'api\_%\_v' AND c.relowner <> 'openerp_meta'::regrole;        -- phải 0
-- Thiếu DB/schema/owner/membership/connect hoặc còn object legacy →
-- PLUGIN_DB_RESTORE_DRILL_UNAVAILABLE / _SCHEMA_NOT_READY / _OWNER_NOT_MIGRATED /
-- _ROLE_UNAVAILABLE; không tạo prs_*, không trả key/location.
```

**Lệnh restore đã kiểm chứng trên PostgreSQL 16.16 (disposable DB `s21_arch06_*`, 2026-12-08):**

```bash
# DRILL — schema pre-created & EMPTY; KHÔNG --clean; --schema + --role bắt buộc.
pg_restore -U prs_<...> -d <drill_db> \
  --role=tenant_<id8>_<plugin>_owner \
  --no-owner --no-privileges --schema=tenant_<id8>_<plugin> -j 1 <artifact.dump>
# Actual PG16.16: exit 0; 4 row; table/sequence/index owner = <schema>_owner;
# source fingerprint before=after; drill DB drop; prs_* DROP ROLE thành công.

# PRODUCTION RESTORE — schema target đã tồn tại, object thuộc <schema>_owner.
# BƯỚC BẮT BUỘC TRƯỚC RESTORE: Core drop contract view api_*_v (owner openerp_meta) trong schema,
# nếu không DROP TABLE của --clean sẽ fail vì view phụ thuộc (đã tái hiện PG16.16).
pg_restore -U prs_<...> -d <tenant_db> \
  --role=tenant_<id8>_<plugin>_owner \
  --no-owner --no-privileges --schema=tenant_<id8>_<plugin> --clean --if-exists -j 1 <artifact.dump>
# Actual PG16.16 (có dependent view, đã drop trước): exit 0; 4 row; schema OID không đổi;
# object owner = <schema>_owner; contract view reprovision owner openerp_meta; view trả 4 row.
# Không drop trước view: exit 1 "cannot drop table ... because other objects depend on it".
```

- **M-06 `--role`:** `pg_restore` chạy `SET ROLE <schema>_owner` sau khi kết nối; mọi DDL/object được tạo dưới owner. `prs_*` phải là member `<schema>_owner` với `SET TRUE`; `INHERIT FALSE` là least privilege. Giữ `--no-owner --no-privileges` để không phụ thuộc `ALTER OWNER`/`SET SESSION AUTHORIZATION` trong dump; **không** bỏ `--no-owner` để "sửa" ownership.
- **Contract view trước/sau production restore:** Core ghi nhận định nghĩa/grant từ `core_meta.plugin_cross_plugin_grant`; `SET LOCAL ROLE openerp_meta` (qua chain `openerp_provisioner → openerp_migrator`) `DROP VIEW api_*_v` trong transaction ngắn có `lock_timeout`; nếu lock fail → abort restore trước khi đụng dữ liệu. Trong cửa sổ restore, consumer thấy view missing và fail-closed (plugin `RESTORING`). Sau restore owner schema cấp tạm `CREATE` cho `openerp_meta`, `SET ROLE openerp_meta` tạo lại view `security_barrier=true`, thu hồi `CREATE`, grant lại consumer. Drop/reprovision là thao tác metadata Core-owned, không phải dữ liệu tenant; audit `RESTORE_CONTRACT_VIEW_DROP`/`_REPROVISION` (không cần proof token); nếu restore fail sau drop view, audit `RESTORE_CONTRACT_VIEW_REPROVISION_SKIPPED` — **S-26:** cả 3 là action first-class, `action varchar(64)`, không map sang action khác.
- **Post-restore grant (bắt buộc):** `--no-privileges` bỏ toàn bộ ACL của dump; actual PG16.16 sau restore: `has_table_privilege(openerp_meta, table, 'SELECT')=f`, query qua view `permission denied for table`, `app_select=f`. Core phải re-grant `USAGE` schema + `SELECT` cột nguồn cho `openerp_meta` (nếu producer có contract), `USAGE` schema + DML bảng/sequence cho `<schema>_app`, và `SELECT` contract view cho consumer app. Verify `has_table_privilege` + `SELECT count(*)` bằng role thật trước khi `VERIFIED`; actual sau regrant: `meta_view_rows=4`, `app_table_rows=4`, `app_view_rows=4`; thiếu grant → `PLUGIN_DB_RESTORE_VERIFY_FAILED`, giữ `RESTORING`/`DEGRADED`.
- **CẤM:** `pg_restore --clean` **không** có `--schema`; lệnh cũ `--clean --if-exists` (không filter) drop schema rồi `CREATE SCHEMA` bằng `prs_*` → `permission denied for database`, và có thể mất schema. Đã tái hiện trên PG16.16; runbook/QA phải grep không còn mẫu này.
- **CẤM:** drill/production restore thiếu `--role=<schema>_owner`; lệnh `--no-owner` không có `--role` tạo object thuộc `prs_*`, `DROP ROLE` sau run fail (đã tái hiện: table owner `prs_*`, drop role lỗi object dependency).
- **CẤM:** `prs_*` tự `CREATE SCHEMA`/`CREATE DATABASE`, dùng superuser, hoặc `SET ROLE openerp_migrator`.
- Drill DB/schema phải **pre-provisioned** (DBA/ops hoặc Core owner có `CREATEDB`) và schema **rỗng**; nếu không, fail-closed `PLUGIN_DB_RESTORE_DRILL_UNAVAILABLE`. Core không dùng `prs_*` để tạo schema/DB.
- Production schema đã tồn tại; mọi object nghiệp vụ phải thuộc `<schema>_owner` (backfill trước); nếu còn object legacy thuộc `openerp_migrator`/owner khác → `PLUGIN_DB_RESTORE_OWNER_NOT_MIGRATED`, chặn restore trước khi cấp `prs_*`/key.
- **S-24 (0.7):** preflight **bắt buộc** chạy bước 0 catalog `pg_database` trước `has_database_privilege`. Trên PostgreSQL 16.16, `has_database_privilege('<role>', '<missing_db>', 'CREATE')` **raise ERROR `3D000` `database ... does not exist`**, không trả `f`; caller phải map DB thiếu → `PLUGIN_DB_RESTORE_DRILL_UNAVAILABLE` trước khi gọi hàm, hoặc catch `SQLSTATE 3D000` nếu gọi. Actual evidence: `S24_MISSING_DB_SQLSTATE=3D000` tại `evidence_0_7/01_s23_s24_runtime.log`; đóng S-24.
- `prs_*` **không** có `CREATE` trên database; `CREATE SCHEMA`/`CREATE DATABASE` phải fail (test thật, không chỉ `has_database_privilege`). `REVOKE CREATE, CONNECT ON DATABASE ... FROM PUBLIC` là bắt buộc ở pre-provision/runbook. Sau revoke, mọi login role cần DB (`pdb_*`, `pbk_*`, `prs_*`, `openerp_provisioner`, `openerp_app` nếu kết nối tenant DB) phải nhận `GRANT CONNECT` tường minh; preflight/QA kiểm, thiếu → fail-closed (tránh role hiện hữu mất kết nối do revoke PUBLIC).
- `pg_restore` luôn `--no-owner --no-privileges --schema=<schema> -j 1`; `prs_*` chỉ DDL trong schema target; contract view `api_*_v` không có trong dump, Core drop trước/reprovision sau restore.
- Tạo/drop role qua `SET LOCAL ROLE openerp_control` trong transaction ngắn có audit `BACKUP_ROLE_ISSUED`/`BACKUP_ROLE_REVOKED`/`RESTORE_ROLE_ISSUED`/`RESTORE_ROLE_REVOKED`; GUC SUSET do DBA settings job (M-02), không do control.
- Role `pbk_*`/`prs_*` tạo `NOLOGIN`; login chỉ sau `settings_status='APPLIED'`; quá deadline → drop role, audit `LOG_SETTINGS_PENDING`, run fail-closed.
- Password của `pbk_*`/`prs_*` sinh một lần, lưu secret store (TTL = deadline), trả trong run descriptor với `Cache-Control: no-store`; không log/trace; không lưu DB plaintext.
- `pbk_*`/`prs_*` `VALID UNTIL` = `deadline_at`; job dọn role quá hạn mỗi 5 phút; nếu còn backend → terminate.
- **S-13:** `VALID UNTIL` chỉ kiểm lúc login; local socket `trust`/session đang mở bỏ qua. Production **bắt buộc** `scram-sha-256`/mTLS cho `pdb_*`/`pbk_*`/`prs_*`/`openerp_provisioner`, không `trust`; revoke/expire phải `pg_terminate_backend` + `ALTER ROLE ... VALID UNTIL 'now'` + `DROP ROLE` sau grace. Test network auth trong TP/TR.
- `prs_*` chỉ được cấp khi `tenant_plugins.status='RESTORING'`, backup nguồn `VERIFIED`, không có credential direct `ACTIVE`; Core revoke/terminate credential trực tiếp trước khi cấp.
- `prs_*` **không** member `openerp_migrator`/`openerp_control`/`tenant_<id8>_reader`/schema khác; chỉ DDL trong schema target.
- Không cấp `CREATEROLE`/`CREATEDB`/`BYPASSRLS`/`SUPERUSER`; không login thường trực.
- Audit `MIGRATION_ROLE_USED`/`RESTORE_*`/`BACKUP_*` ghi bằng role có `INSERT` audit (`openerp_migrator`/`openerp_app`), **không** ghi khi đang `SET LOCAL ROLE <schema>_owner` (S-17); xem mục 7.6.

## 6. Core-read views

### 6.1. `core_read.user_scope_v`

```sql
CREATE OR REPLACE VIEW core_read.user_scope_v
WITH (security_barrier = true)
AS
SELECT s.user_id,
       s.primary_branch_id,
       s.primary_department_id,
       s.member_branch_ids,
       s.managed_branch_ids,
       s.department_ids,
       s.version,
       s.updated_at
FROM public.core_user_scope s
WHERE s.tenant_id = public.op_plugin_tenant();

ALTER VIEW core_read.user_scope_v OWNER TO openerp_meta;
REVOKE ALL ON core_read.user_scope_v FROM PUBLIC;
GRANT SELECT ON core_read.user_scope_v TO tenant_<id8>_reader;
```

### 6.2. `core_read.user_manager_edge_v`

```sql
CREATE OR REPLACE VIEW core_read.user_manager_edge_v
WITH (security_barrier = true)
AS
SELECT e.manager_user_id,
       e.subordinate_user_id,
       e.source,
       e.updated_at
FROM public.core_user_manager_edge e
WHERE e.tenant_id = public.op_plugin_tenant();

ALTER VIEW core_read.user_manager_edge_v OWNER TO openerp_meta;
REVOKE ALL ON core_read.user_manager_edge_v FROM PUBLIC;
GRANT SELECT ON core_read.user_manager_edge_v TO tenant_<id8>_reader;
```

### 6.3. `core_read.department_closure_v`

```sql
CREATE OR REPLACE VIEW core_read.department_closure_v
WITH (security_barrier = true)
AS
SELECT c.ancestor_id,
       c.descendant_id,
       c.depth
FROM public.core_department_closure c
WHERE c.tenant_id = public.op_plugin_tenant();

ALTER VIEW core_read.department_closure_v OWNER TO openerp_meta;
REVOKE ALL ON core_read.department_closure_v FROM PUBLIC;
GRANT SELECT ON core_read.department_closure_v TO tenant_<id8>_reader;
```

### 6.4. Grant nguồn cho `openerp_meta`

```sql
GRANT USAGE ON SCHEMA public TO openerp_meta;
GRANT SELECT (tenant_id, user_id, primary_branch_id, primary_department_id,
              member_branch_ids, managed_branch_ids, department_ids, version, updated_at)
    ON public.core_user_scope TO openerp_meta;
GRANT SELECT (tenant_id, manager_user_id, subordinate_user_id, source, updated_at)
    ON public.core_user_manager_edge TO openerp_meta;
GRANT SELECT (tenant_id, ancestor_id, descendant_id, depth)
    ON public.core_department_closure TO openerp_meta;
```

- `openerp_meta` **không** `BYPASSRLS`; grant cột tối thiểu. Trên mỗi bảng Core nguồn có RLS, tạo policy **tên** chỉ cho `openerp_meta` đọc (owner view cần đọc để lọc lại theo tenant):
  ```sql
  CREATE POLICY pol_core_user_scope_meta_read ON public.core_user_scope
      FOR SELECT TO openerp_meta USING (true);
  CREATE POLICY pol_core_user_manager_edge_meta_read ON public.core_user_manager_edge
      FOR SELECT TO openerp_meta USING (true);
  CREATE POLICY pol_core_department_closure_meta_read ON public.core_department_closure
      FOR SELECT TO openerp_meta USING (true);
  ```
  Policy này **không** grant cho plugin; plugin chỉ đọc view đã lọc `tenant_id = op_plugin_tenant()`. Nếu bảng chưa bật RLS, **bỏ qua** `CREATE POLICY` (PostgreSQL lỗi nếu RLS chưa bật) và giữ grant cột; preflight đọc `pg_class.relrowsecurity` và test view trả đúng tenant. Không tự bật RLS trên bảng Core ngoài scope Sprint 21.
- View owner `openerp_meta`; plugin không sở hữu view.
- `security_barrier=true` chặn pushdown/leak qua function; cần đo hiệu năng.

## 7. Contract view cross-plugin

### 7.1. Quy tắc chung

| Quy tắc | Giá trị |
| :--- | :--- |
| Vị trí | Schema producer `tenant_<id8>_<producer>` |
| Tên | `api_<contract>_v` (ví dụ `api_employee_identity_v`) |
| Owner | `openerp_meta` |
| Filter | `tenant_id = public.op_plugin_tenant()` |
| Grant | `USAGE` schema producer + `SELECT` view cho **role ổn định** `<consumer_schema>_app`; generation chỉ membership; **không** bảng gốc |
| Version | `contract_version` trong manifest + `plugin_cross_plugin_grant`; lệch → fail |
| Audit | `log_statement='all'` (theo phân loại dữ liệu, xem 14); `plugin_cross_plugin_grant`; metric |
| Write | Không; chỉ SELECT |
| Owner quyền | `openerp_meta` cần `USAGE` schema producer (thường trực) + `SELECT` cột nguồn (thường trực) + `CREATE` tạm khi tạo/thay view; provisioning revoke `CREATE` ngay sau commit |
| Provisioning | `openerp_migrator` + `SET LOCAL ROLE <schema>_owner` chạy transaction: preflight → grant tạm → `SET LOCAL ROLE openerp_meta` → `CREATE OR REPLACE VIEW` → `RESET ROLE` → revoke `CREATE` → grant consumer ổn định → ghi `plugin_cross_plugin_grant` |

### 7.2. Ví dụ employee identity (attendance)

```sql
CREATE OR REPLACE VIEW tenant_<id8>_employee.api_employee_identity_v
WITH (security_barrier = true)
AS
SELECT p.id AS employee_id,
       p.employee_code,
       p.full_name,
       p.user_id,
       p.status,
       p.employee_type,
       p.exit_date,
       p.updated_at
FROM tenant_<id8>_employee.plg_employee_profiles p
WHERE p.tenant_id = public.op_plugin_tenant();

ALTER VIEW tenant_<id8>_employee.api_employee_identity_v OWNER TO openerp_meta;
REVOKE ALL ON tenant_<id8>_employee.api_employee_identity_v FROM PUBLIC;
-- Grant ổn định cho consumer, không theo generation (D04).
GRANT USAGE ON SCHEMA tenant_<id8>_employee TO tenant_<id8>_attendance_app;
GRANT SELECT ON tenant_<id8>_employee.api_employee_identity_v
    TO tenant_<id8>_attendance_app;
```

Provisioning đầy đủ (preflight/grant tạm/revoke) theo mục 7.5; ví dụ trên chỉ minh họa định nghĩa view và đích grant ổn định. Với catalog, grant cho `openerp_meta` phải gồm `tenant_id` + các cột `id, code, name_key, description_key, hierarchy_mode, status, attributes_schema, updated_at`; consumer ổn định là `tenant_<id8>_form_app`.

`document-template` dùng `api_employee_profile_v` (32 cột PII allowlist được duyệt tại `CONF-S21-001` 1.3 A2 và `ADR-S21-001` 0.9, thay thế hoàn toàn draft `api_employee_document_v`) thay vì view identity; không dùng chung view identity cho PII.

### 7.3. Ví dụ catalog type (`TENANT_OR_SYSTEM` — chốt 1.3 A2)

```sql
-- Khi mở rộng view đã tồn tại phải DROP VIEW trước để tránh lỗi SQLSTATE 42P16 của CREATE OR REPLACE VIEW
DROP VIEW IF EXISTS tenant_<id8>_catalog.api_catalog_type_v;
CREATE VIEW tenant_<id8>_catalog.api_catalog_type_v
WITH (security_barrier = true)
AS
SELECT t.id,
       t.tenant_id,
       t.code,
       t.name_key,
       t.description_key,
       t.hierarchy_mode,
       t.allowed_relations,
       t.allowed_parent_types,
       t.max_depth,
       t.min_parents,
       t.allow_free_text,
       t.versioned,
       t.effective_dated,
       t.attributes_schema,
       t.status,
       t.created_at,
       t.updated_at,
       t.system_type_id
FROM tenant_<id8>_catalog.catalog_types t
WHERE t.tenant_id IS NULL
   OR t.tenant_id = public.op_plugin_tenant();

ALTER VIEW tenant_<id8>_catalog.api_catalog_type_v OWNER TO openerp_meta;
REVOKE ALL ON tenant_<id8>_catalog.api_catalog_type_v FROM PUBLIC;
-- Grant ổn định cho consumer, không theo generation (D04).
GRANT USAGE ON SCHEMA tenant_<id8>_catalog TO tenant_<id8>_form_app;
GRANT SELECT ON tenant_<id8>_catalog.api_catalog_type_v
    TO tenant_<id8>_form_app;
```

### 7.4. Danh sách 10 contract view đã chốt (`CONF-S21-001` 1.3 A2 — `TASK-627`)

| Producer | View | Consumer | Phân loại | Filter & Cột allowlist chính xác |
| :--- | :--- | :--- | :--- | :--- |
| `employee` | `api_employee_identity_v` | `attendance` | `INTERNAL` | `tenant_id = public.op_plugin_tenant()`: `id AS employee_id`, `employee_code`, `full_name`, `user_id`, `status`, `employee_type`, `exit_date`, `updated_at` (8 cột). |
| `employee` | `api_employee_assignment_v` | `attendance`, `document-template` | `INTERNAL` | `tenant_id = public.op_plugin_tenant()`: `id`, `employee_id`, `branch_id`, `department_id`, `job_title`, `manager_employee_id`, `is_primary`, `valid_from`, `valid_to`, `status`, `updated_at` (11 cột). |
| `employee` | `api_employee_profile_v` | `document-template` | `PII` (A2) | `tenant_id = public.op_plugin_tenant()` (**thay thế draft `api_employee_document_v`**): **32 cột allowlist** `id`, `employee_code`, `user_id`, `status`, `employee_type`, `full_name`, `date_of_birth`, `gender`, `nationality`, `marital_status`, `national_id`, `national_id_issue_date`, `national_id_issue_place`, `tax_code`, `social_insurance_no`, `health_insurance_no`, `personal_email`, `work_email`, `phone`, `current_address`, `permanent_address`, `emergency_contact_name`, `emergency_contact_relationship`, `emergency_contact_phone`, `education_level`, `school`, `major`, `graduation_year`, `exit_date`, `exit_reason`, `created_at`, `updated_at`. |
| `form` | `api_form_response_v` | `document-template` | `PII` (A2) | `tenant_id = public.op_plugin_tenant()`: **11 cột allowlist** `id`, `form_id`, `form_version`, `status`, `responder_email`, `submitted_by_user_id`, `submitted_at`, `answers`, `entity_write_status`, `entity_write_error`, `entity_write_event_id`. |
| `form` | `api_form_file_v` | `document-template` | `INTERNAL`/`PII` | `tenant_id = public.op_plugin_tenant()`: `id`, `form_id`, `response_id`, `storage_key`, `original_name`, `content_type`, `size_bytes`, `scan_status`, `created_at` (9 cột). |
| `catalog` | `api_catalog_type_v` | `form` | `INTERNAL` | **`TENANT_OR_SYSTEM`** (`t.tenant_id IS NULL OR t.tenant_id = public.op_plugin_tenant()`): 18 cột (`id`, `tenant_id`, `code`, `name_key`, `description_key`, `hierarchy_mode`, `allowed_relations`, `allowed_parent_types`, `max_depth`, `min_parents`, `allow_free_text`, `versioned`, `effective_dated`, `attributes_schema`, `status`, `created_at`, `updated_at`, `system_type_id`). |
| `catalog` | `api_catalog_item_v` | `form` | `INTERNAL` | **`TENANT_OR_SYSTEM`** (`i.tenant_id IS NULL OR i.tenant_id = public.op_plugin_tenant()`): 18 cột (`id`, `tenant_id`, `type_id`, `version_group_id`, `version`, `code`, `name`, `name_en`, `description`, `attributes`, `sort_order`, `status`, `valid_from`, `valid_to`, `supersedes_item_id`, `system_item_id`, `created_at`, `updated_at`). |
| `org-structure` | `api_org_branch_v` | `attendance`, `document-template` | `INTERNAL` | `tenant_id = public.op_plugin_tenant()` trên `plg_organization_branches`: 9 cột (`id`, `code`, `name`, `phone`, `address`, `is_default`, `status`, `created_at`, `updated_at`). |
| `org-structure` | `api_org_department_v` | `attendance` | `INTERNAL` | `tenant_id = public.op_plugin_tenant()` trên `plg_organization_departments`: 9 cột (`id`, `branch_id`, `parent_id`, `code`, `name`, `manager_user_id`, `status`, `created_at`, `updated_at`). |
| `workflow` | `api_workflow_instance_v` | `document-template` | `INTERNAL` | `tenant_id = public.op_plugin_tenant()` trên `plg_workflow_instances`: 10 cột (`id`, `definition_id`, `definition_version`, `status`, `outcome`, `trigger_type`, `source_ref`, `initiated_by`, `created_at`, `completed_at`). |

**Không cấp (loại trừ tường minh):** bảng gốc; `plg_employee_contracts` (lương/HĐLĐ), `plg_employee_documents`, `plg_employee_consents`, `plg_employee_privacy_requests`; các cột `plg_employee_profiles` (`tenant_id`, `photo_url`, `notes`, `scope_sync_status`, `archived_at`, `version`); các cột `plg_form_responses` (`tenant_id`, `ip_hash`, `idempotency_key`, `workflow_instance_id`); `plg_workflow_instances.context`/`idempotency_key`; `catalog_items.created_by`/`updated_by`; draft `api_employee_document_v` (được thay thế bởi `api_employee_profile_v`).

**Bản 0.12:** danh sách 10 view trên đã được người dùng chốt ở `CONF-S21-001` 1.3 (A2); chi tiết kiểm chứng và chiến lược `DROP VIEW + CREATE VIEW` xem tại §7.7.

### 7.5. SQL provisioning contract view (D03)

Chạy bằng connection **`openerp_provisioner`** (M-05), transaction DDL có advisory lock; dùng `SET LOCAL ROLE` theo chuỗi. `openerp_migrator` vẫn `NOLOGIN`; không có "connection `openerp_migrator`". Bước bootstrap và preflight tách riêng (S-01). **S-17:** audit `MIGRATION_ROLE_USED`/`META_ROLE_USED` ghi ở transaction riêng trước/sau transaction DDL (mục 7.6), không ghi khi đang `<schema>_owner`.

**Phase 0 — bootstrap/steady-state (một lần cho mỗi producer schema):**

```sql
-- DBA/bootstrap, một lần; PG16. Không grant thường trực ngoài mục đích provisioning.
GRANT openerp_meta TO openerp_migrator WITH INHERIT FALSE, SET TRUE;
-- openerp_provisioner đã được DBA tạo + member openerp_migrator (mục 5.1).
```

Khi provision/migration producer schema, `openerp_provisioner` chạy `SET LOCAL ROLE openerp_migrator; SET LOCAL ROLE <producer_schema>_owner;` và cấp **steady-state** cho owner view:

```sql
-- Producer schema bootstrap (không phải contract provisioning).
GRANT USAGE ON SCHEMA tenant_<id8>_<producer> TO openerp_meta;
-- Luôn gồm tenant_id (view WHERE dùng cột này) + toàn bộ cột allowlist.
GRANT SELECT (tenant_id, <allowlist_columns>)
    ON tenant_<id8>_<producer>.<source_table> TO openerp_meta;
```

**Phase 1 — preflight fail-closed (chỉ verify, không grant):** consumer role tồn tại; producer schema/role tồn tại; `openerp_meta` có `USAGE` schema + `SELECT` **tất cả** cột allowlist (từ Phase 0); `openerp_migrator` có membership `SET TRUE` tới `openerp_meta`. Thiếu bất kỳ điều kiện nào → `PLUGIN_DB_CONTRACT_PREFLIGHT_FAILED`, rollback; **không** tự grant cột nguồn trong bước này (S-01).

Template concrete cho `employee.api_employee_identity_v` → `attendance` (session_user `openerp_provisioner`):

```sql
BEGIN;
SELECT pg_advisory_xact_lock(hashtext('plugin_contract_view:tenant_<id8>_employee'));

-- 0) Preflight fail-closed: consumer role tồn tại; openerp_meta có USAGE schema + SELECT từng cột; membership SET TRUE.
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'tenant_<id8>_attendance_app') THEN
        RAISE EXCEPTION 'PLUGIN_DB_CONTRACT_PREFLIGHT_FAILED: consumer role missing';
    END IF;
    IF NOT has_schema_privilege('openerp_meta', 'tenant_<id8>_employee', 'USAGE') THEN
        RAISE EXCEPTION 'PLUGIN_DB_CONTRACT_PREFLIGHT_FAILED: meta schema usage missing';
    END IF;
    IF NOT has_column_privilege('openerp_meta', 'tenant_<id8>_employee.plg_employee_profiles', 'tenant_id', 'SELECT')
       OR NOT has_column_privilege('openerp_meta', 'tenant_<id8>_employee.plg_employee_profiles', 'id', 'SELECT')
       OR NOT has_column_privilege('openerp_meta', 'tenant_<id8>_employee.plg_employee_profiles', 'full_name', 'SELECT') THEN
        RAISE EXCEPTION 'PLUGIN_DB_CONTRACT_PREFLIGHT_FAILED: source column grant missing';
    END IF;
    IF NOT EXISTS (
        SELECT 1
        FROM pg_auth_members m
        JOIN pg_roles granted ON granted.oid = m.roleid
        JOIN pg_roles member ON member.oid = m.member
        WHERE granted.rolname = 'openerp_meta'
          AND member.rolname = 'openerp_migrator'
          AND m.set_option
    ) THEN
        RAISE EXCEPTION 'PLUGIN_DB_CONTRACT_PREFLIGHT_FAILED: migrator cannot SET ROLE openerp_meta';
    END IF;
    IF NOT EXISTS (
        SELECT 1 FROM pg_roles
        WHERE rolname = 'openerp_provisioner' AND rolcanlogin
    ) THEN
        RAISE EXCEPTION 'PLUGIN_DB_CONTRACT_PREFLIGHT_FAILED: provisioner role missing';
    END IF;
    IF NOT EXISTS (
        SELECT 1
        FROM pg_auth_members m
        JOIN pg_roles granted ON granted.oid = m.roleid
        JOIN pg_roles member ON member.oid = m.member
        WHERE granted.rolname = 'openerp_migrator'
          AND member.rolname = 'openerp_provisioner'
          AND m.set_option
    ) THEN
        RAISE EXCEPTION 'PLUGIN_DB_CONTRACT_PREFLIGHT_FAILED: provisioner cannot SET ROLE openerp_migrator';
    END IF;
    IF current_setting('log_statement') <> 'ddl' THEN
        RAISE EXCEPTION 'PLUGIN_DB_CONTRACT_PREFLIGHT_FAILED: provisioner log_statement not ddl';
    END IF;
END $$;

-- 1) Quyền owner view: USAGE thường trực; CREATE tạm (bởi owner schema).
SET LOCAL ROLE openerp_migrator;
SET LOCAL ROLE tenant_<id8>_employee_owner;
GRANT USAGE ON SCHEMA tenant_<id8>_employee TO openerp_meta;
GRANT CREATE ON SCHEMA tenant_<id8>_employee TO openerp_meta;
RESET ROLE;  -- về openerp_provisioner

-- 2) Tạo view bằng owner openerp_meta (qua migrator).
SET LOCAL ROLE openerp_migrator;
SET LOCAL ROLE openerp_meta;
CREATE OR REPLACE VIEW tenant_<id8>_employee.api_employee_identity_v
WITH (security_barrier = true)
AS
SELECT p.id AS employee_id,
       p.employee_code,
       p.full_name,
       p.user_id,
       p.status,
       p.employee_type,
       p.exit_date,
       p.updated_at
FROM tenant_<id8>_employee.plg_employee_profiles p
WHERE p.tenant_id = public.op_plugin_tenant();
RESET ROLE;  -- về openerp_provisioner

-- 3) Thu hồi CREATE ngay; giữ USAGE + SELECT cột cho owner view.
SET LOCAL ROLE openerp_migrator;
SET LOCAL ROLE tenant_<id8>_employee_owner;
REVOKE CREATE ON SCHEMA tenant_<id8>_employee FROM openerp_meta;
-- 4) USAGE schema producer cho role ổn định consumer do owner schema grant.
GRANT USAGE ON SCHEMA tenant_<id8>_employee TO tenant_<id8>_attendance_app;
RESET ROLE;

-- 5) SELECT view cho consumer do owner view grant.
SET LOCAL ROLE openerp_migrator;
SET LOCAL ROLE openerp_meta;
GRANT SELECT ON tenant_<id8>_employee.api_employee_identity_v
    TO tenant_<id8>_attendance_app;
RESET ROLE;

-- 6) Ghi audit/contract (migrator có INSERT/UPDATE); idempotent theo unique key.
SET LOCAL ROLE openerp_migrator;
INSERT INTO core_meta.plugin_cross_plugin_grant
    (tenant_id, consumer_plugin, producer_plugin, contract_name, contract_version,
     view_name, columns, status, granted_by)
VALUES
    ('<tenant_uuid>', 'attendance', 'employee', 'employee.identity', '1.0',
     'api_employee_identity_v',
     '["employee_id","employee_code","full_name","user_id","status","employee_type","exit_date","updated_at"]'::jsonb,
     'ACTIVE', current_user)
ON CONFLICT (tenant_id, consumer_plugin, producer_plugin, contract_name, contract_version)
DO UPDATE SET status = 'ACTIVE', revoked_at = NULL, granted_at = now(), granted_by = current_user;
RESET ROLE;

COMMIT;
```

- **S-01:** Phase 0 (bootstrap grant) khác Phase 1 (preflight) khác Phase 2 (grant tạm `CREATE` + view + grant consumer + verify). Preflight không grant cột nguồn; nếu thiếu → fail-closed và trả lỗi yêu cầu chạy producer schema bootstrap, không tự grant.
- Sau khi grant consumer, chạy `has_table_privilege(consumer, view, 'SELECT')` và `SELECT count(*)` bằng role consumer (hoặc `SET LOCAL ROLE`) để verify; fail → rollback toàn transaction.
- Nếu view đã tồn tại nhưng đổi **tên/kiểu** cột, `CREATE OR REPLACE VIEW` không đủ: `DROP VIEW` rồi tạo lại trong transaction, sau đó grant lại consumer; ghi audit `VIEW_REVOKE`/`VIEW_GRANT`. Không drop ngoài transaction.
- **M-05:** `SET LOCAL ROLE` chuỗi phải bắt đầu từ `openerp_provisioner`; `RESET ROLE` quay về provisioner, nên mỗi phase phải set lại `openerp_migrator` rồi role đích. Không dùng `SET SESSION AUTHORIZATION`; audit `MIGRATION_ROLE_USED`/`META_ROLE_USED`.
- **S-06:** membership `openerp_migrator` → `openerp_meta` chỉ dùng cho provisioning; ưu tiên revoke sau khi hoàn tất contract provisioning (DBA runbook). Nếu giữ, audit mọi `SET ROLE openerp_meta` (`META_ROLE_USED`), giới hạn `openerp_provisioner` connection và ghi residual: migrator có thể đọc cột nguồn allowlist và tạo/thay contract view.
- Consumer role `<consumer_schema>_app` phải tồn tại trước (TenantDatasourceService tạo schema/role); không tự tạo role trong provisioning contract.
- `openerp_meta` owner view không login; `REVOKE ALL ... FROM PUBLIC`; `openerp_platform` không nhận grant.

### 7.6. Điểm ghi audit `MIGRATION_ROLE_USED` (S-17)

Audit **không** ghi khi đang `SET LOCAL ROLE <schema>_owner`: owner schema không có `INSERT` trên `core_meta.plugin_db_audit`, và nếu ghi trong transaction DDL thì audit bị rollback khi DDL fail. Thiết kế bắt buộc tách transaction:

| Phase | Transaction | Role ghi | Hành vi |
| :--- | :--- | :--- | :--- |
| 1. Preflight + audit start | `T1` riêng, commit | `openerp_provisioner` → `SET LOCAL ROLE openerp_migrator` | `INSERT` audit `MIGRATION_ROLE_USED` với `detail.phase='STARTED'`, tenant/plugin/schema/version/trace; `RESET ROLE`; commit. |
| 2. DDL/migration | `T2` riêng (advisory lock, `SET LOCAL ROLE openerp_migrator` → `<schema>_owner`) | `<schema>_owner` chạy DDL; **không** audit insert | DDL commit/rollback độc lập. |
| 3. Audit result | `T3` riêng, commit | `openerp_provisioner` → `SET LOCAL ROLE openerp_migrator` | `INSERT` audit `MIGRATION_ROLE_USED` với `detail.phase='SUCCEEDED'/'FAILED'`, error_code (nếu có); commit kể cả khi T2 fail. |
| 4. Contract view | `T4` riêng | `openerp_provisioner` → `SET LOCAL ROLE openerp_migrator` → `openerp_meta` | Audit `META_ROLE_USED` **trước** khi `SET LOCAL ROLE openerp_meta`; `RESET ROLE`; commit. |

- `session_user` = `openerp_provisioner`; `current_user` = `openerp_migrator` khi ghi audit. Không dùng `SET SESSION AUTHORIZATION`.
- Test: chạy DDL fail cố ý; `MIGRATION_ROLE_USED` `FAILED` vẫn tồn tại trong audit (transaction riêng); thử ghi audit khi đang owner → `permission denied for schema core_meta` (đúng như reviewer gặp), thiết kế không làm vậy.
- Audit backup/restore/proof dùng cùng nguyên tắc: ghi bằng `openerp_app`/`openerp_migrator` transaction riêng trước/sau run, không ghi trong transaction DDL của owner.

### 7.7. Contract view cho DIRECT read — `TASK-627` (APPROVED DESIGN — `CONF-S21-001` 1.3 A2)

Bản 0.12 chốt toàn bộ contract view đáp ứng 12 cross-plugin read ID của `TASK-625` theo quyết định A2 (`CONF-S21-001` 1.3 ngày 2026-12-12) và `TASK-627`, đồng bộ danh mục `PluginDbContractCatalog`, `PluginDbContractViewService` và manifest `plugin.json` producer/consumer:

| Consumer | Producer | Query ID | Contract View (v1.0) | Thiết kế đã chốt (`CONF-S21-001` 1.3 A2) | Trạng thái |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `form` | `catalog` | `catalog.types.visible`, `catalog.types.by.code` | `api_catalog_type_v` (`catalog.type`) | `TENANT_OR_SYSTEM`: `WHERE t.tenant_id IS NULL OR t.tenant_id = public.op_plugin_tenant()`; 18 cột gồm `tenant_id`, `allowed_relations`, `allowed_parent_types`, `max_depth`, `min_parents`, `allow_free_text`, `versioned`, `effective_dated`, `created_at`, `system_type_id`. | **Approved design** |
| `form` | `catalog` | `catalog.items.by.type` | `api_catalog_item_v` (`catalog.item`) | `TENANT_OR_SYSTEM`: `WHERE i.tenant_id IS NULL OR i.tenant_id = public.op_plugin_tenant()`; 18 cột gồm `tenant_id`, `version_group_id`, `version`, `name_en`, `description`, `supersedes_item_id`, `system_item_id`, `created_at` (loại trừ `created_by`, `updated_by`). | **Approved design** |
| `attendance` | `employee` | `employee.assignment.list` | `api_employee_assignment_v` (`employee.assignment`) | 11 cột; lọc `tenant_id = public.op_plugin_tenant()`. Đồng bộ manifest `cross_plugin_reads` của `attendance`. | **Approved design** |
| `attendance` | `org-structure` | `org-structure.branch.list`, `org-structure.department.list` | `api_org_branch_v` (`organization.branch`), `api_org_department_v` (`organization.department`) | Producer schema `tenant_<id8>_org_structure` (bảng `plg_organization_branches` & `plg_organization_departments`); mỗi view 9 cột; đồng bộ manifest `org-structure` & `attendance`. | **Approved design** |
| `document-template` | `employee` | `employee.get` | `api_employee_profile_v` (`employee.profile`, PII) | **Canonical 32 cột allowlist A2** (thay thế draft `api_employee_document_v`), **cấm `SELECT *`**, loại trừ `tenant_id`, `photo_url`, `notes`, `scope_sync_status`, `archived_at`, `version` và bảng `contracts`/`documents`/`consents`/`privacy_requests`; đồng bộ manifest `employee` & `document-template`. | **Approved design** |
| `document-template` | `employee` | `employee.assignment.list` | `api_employee_assignment_v` (`employee.assignment`) | 11 cột; đồng bộ manifest `document-template`. | **Approved design** |
| `document-template` | `form` | `form.response.get` | `api_form_response_v` (`form.response`, PII) | **11 cột allowlist A2** gồm `responder_email`, `answers`, `entity_write_status`, `entity_write_error`, `entity_write_event_id`; loại trừ `tenant_id`, `ip_hash`, `idempotency_key`, `workflow_instance_id`; đồng bộ manifest `form` & `document-template`. | **Approved design** |
| `document-template` | `form` | `form.file.get` | `api_form_file_v` (`form.file`) | 9 cột gồm `response_id`, `created_at`; đồng bộ manifest `document-template`. | **Approved design** |
| `document-template` | `workflow` | `instance.list` | `api_workflow_instance_v` (`workflow.instance`) | 10 cột từ `plg_workflow_instances` (loại trừ `context` JSONB, `idempotency_key`); đồng bộ manifest `workflow` & `document-template`. | **Approved design** |
| `document-template` | `org-structure` | `org-structure.branch.list` | `api_org_branch_v` (`organization.branch`) | 9 cột từ `plg_organization_branches`; đồng bộ manifest `org-structure` & `document-template`. | **Approved design** |

**Quy tắc triển khai và mở rộng view (`PluginDbContractViewService`):**

1. **System rows & tenant isolation:** view `TENANT_OR_SYSTEM` (`catalog`) dùng `WHERE t.tenant_id IS NULL OR t.tenant_id = public.op_plugin_tenant()` và expose `tenant_id` (`NULL` cho system, `op_plugin_tenant()` cho tenant — không bao giờ trả tenant khác). Các view còn lại dùng `WHERE <alias>.tenant_id = public.op_plugin_tenant()`.
2. **Chiến lược mở rộng cột trên view đã tồn tại (`DROP VIEW` + `CREATE VIEW`):** PostgreSQL từ chối `CREATE OR REPLACE VIEW` nếu chèn/đổi thứ tự cột (`SQLSTATE 42P16`). Do đó `PluginDbContractViewService` bắt buộc thực thi trong **một** transaction DDL §7.5 (qua `openerp_provisioner` → `openerp_migrator` → `<schema>_owner`/`openerp_meta`, `SET LOCAL lock_timeout = '3000ms'`):
   - Bước A: `SET LOCAL ROLE openerp_meta;` → `DROP VIEW IF EXISTS tenant_<id8>_<producer>.<view_name>;`
   - Bước B: `CREATE VIEW tenant_<id8>_<producer>.<view_name> WITH (security_barrier = true) AS SELECT <explicit_allowlist> ...;` → `ALTER VIEW ... OWNER TO openerp_meta;` → `REVOKE ALL ... FROM PUBLIC;`
   - Bước C: Re-grant `SELECT` trên view mới cho các `<consumer_schema>_app` ổn định đang `ACTIVE`, `RESET ROLE`, ghi audit `VIEW_REVOKE`/`VIEW_GRANT` ở transaction riêng.
   - Cũng có thể drop draft cũ `api_employee_document_v` (nếu từng provision trước đó) sau khi mọi consumer đã chuyển sang `api_employee_profile_v`.
3. **Không `SELECT *` & bảo vệ PII:** danh sách cột trong DDL `CREATE VIEW` và `PluginDbContractCatalog` phải liệt kê tường minh từng cột; cột PII (`api_employee_profile_v`, `api_form_response_v`) phải khai báo `data_classification='PII'` trong catalog/manifest và tuân thủ audit `log_statement='all'` + PII log scan.
4. **Kiểm chứng parity (`V-DB-627-01..06`):** role consumer `SELECT` từng view (10 view) khớp tập cột `information_schema.columns` và row count/order với gateway trên PostgreSQL 16 thật; `catalog` trả đúng cả system rows (`tenant_id IS NULL`) + tenant A (không thấy tenant B); `op_plugin_tenant()` NULL trả 0 row (riêng `TENANT_OR_SYSTEM` fail-closed hoặc chặn bởi role không có mapping); `SELECT` bảng gốc hoặc cột bị loại trừ (`notes`, `photo_url`, `ip_hash`, `plg_employee_contracts`) → `permission denied` / `column does not exist`.

| Mã | Kịch bản kiểm chứng `TASK-627` | Kỳ vọng |
| :--- | :--- | :--- |
| `V-DB-627-01` | `api_catalog_type_v` & `api_catalog_item_v` (`form` role) | Trả system rows (`tenant_id IS NULL`) + tenant A; không thấy tenant B; không thấy `created_by`/`updated_by`. |
| `V-DB-627-02` | `api_org_branch_v` & `api_org_department_v` (`attendance`/`document-template`) | Trả 9 cột đúng schema `org-structure` tenant A; tenant B = 0 row; `SELECT plg_organization_branches` → `permission denied`. |
| `V-DB-627-03` | `api_workflow_instance_v` (`document-template`) | Trả 10 cột; không có `context` JSONB / `idempotency_key`; tenant A/B cô lập. |
| `V-DB-627-04` | `api_employee_profile_v` (`document-template`) | Đúng 32 cột allowlist A2; thiếu `notes`/`photo_url`/`scope_sync_status`/`tenant_id`; `attendance` role không được grant `api_employee_profile_v` (`permission denied`). |
| `V-DB-627-05` | `api_form_response_v` & `api_form_file_v` (`document-template`) | `api_form_response_v` đủ 11 cột (có `responder_email`, `entity_write_*`); không có `ip_hash`/`idempotency_key`/`tenant_id`; `api_form_file_v` đủ 9 cột. |
| `V-DB-627-06` | Nâng cấp view cũ (`DROP VIEW + CREATE VIEW`) | Chạy migration/reprovision trên schema đã có view bản 0.11 → không lỗi `42P16`, consumer `<schema>_app` giữ được quyền `SELECT` qua re-grant, audit `VIEW_GRANT` đầy đủ. |

## 8. RLS trên `core_meta`

```sql
ALTER TABLE core_meta.plugin_db_credential ENABLE ROW LEVEL SECURITY;
ALTER TABLE core_meta.plugin_db_credential FORCE ROW LEVEL SECURITY;
CREATE POLICY pol_plugin_db_credential_tenant ON core_meta.plugin_db_credential
    FOR ALL TO openerp_app
    USING (tenant_id = public.op_current_tenant())
    WITH CHECK (tenant_id = public.op_current_tenant());
CREATE POLICY pol_plugin_db_credential_meta ON core_meta.plugin_db_credential
    FOR ALL TO openerp_meta USING (true) WITH CHECK (true);
```

- Lặp cho `plugin_db_secret`, `plugin_db_role_binding`, `plugin_db_policy`, `plugin_db_audit`, `plugin_migration_run`, `plugin_cross_plugin_grant`, `plugin_db_backup`, `plugin_db_restore_run`, `plugin_db_health`, `plugin_db_backup_key`, `plugin_db_backup_attestation`. Với `openerp_meta` (owner, `NOBYPASSRLS` + `FORCE RLS`), mỗi bảng cần policy `FOR ALL TO openerp_meta USING (true) WITH CHECK (true)`; `openerp_meta` không có `BYPASSRLS`.
- **M-07:** `plugin_db_backup_attestation` cần policy `TO openerp_verifier USING (true) WITH CHECK (true)` (verifier control-plane toàn cục, audit `VERIFIER_ROLE_USED`); `plugin_db_backup_key` policy `TO openerp_verifier FOR SELECT USING (true)`. `openerp_app` chỉ `SELECT` attestation theo tenant qua policy `USING (tenant_id = public.op_current_tenant())`; không `INSERT/UPDATE/DELETE`. Gate `SECURITY DEFINER` owner `openerp_meta` đọc/ghi attestation trong transaction DDL.
- **S-23 (0.7):** bảng `plugin_db_audit` `FORCE RLS`; `openerp_verifier` cần policy `FOR INSERT TO openerp_verifier WITH CHECK (true)` và `FOR SELECT TO openerp_verifier USING (true)` (chỉ INSERT/SELECT; không cấp `UPDATE/DELETE`). Thiếu policy, dù đã grant sequence, `VERIFIER_ROLE_USED` vẫn fail `new row violates row-level security policy` (actual PG16.16; `evidence_0_7/`). `openerp_app`/`openerp_migrator` giữ policy tenant/`true` như cũ; không đổi cô lập tenant của app.
- `openerp_platform` **không** `BYPASSRLS`; cần policy tên cho đúng bảng được grant:
  ```sql
  CREATE POLICY pol_plugin_db_credential_platform ON core_meta.plugin_db_credential
      FOR SELECT TO openerp_platform USING (true);
  CREATE POLICY pol_plugin_db_role_binding_platform ON core_meta.plugin_db_role_binding
      FOR SELECT TO openerp_platform USING (true);
  CREATE POLICY pol_plugin_db_policy_platform ON core_meta.plugin_db_policy
      FOR ALL TO openerp_platform USING (true) WITH CHECK (true);
  CREATE POLICY pol_plugin_db_audit_platform ON core_meta.plugin_db_audit
      FOR SELECT TO openerp_platform USING (true);
  CREATE POLICY pol_plugin_migration_run_platform ON core_meta.plugin_migration_run
      FOR SELECT TO openerp_platform USING (true);
  CREATE POLICY pol_plugin_cross_plugin_grant_platform ON core_meta.plugin_cross_plugin_grant
      FOR SELECT TO openerp_platform USING (true);
  CREATE POLICY pol_plugin_db_backup_platform ON core_meta.plugin_db_backup
      FOR SELECT TO openerp_platform USING (true);
  CREATE POLICY pol_plugin_db_restore_run_platform ON core_meta.plugin_db_restore_run
      FOR SELECT TO openerp_platform USING (true);
  CREATE POLICY pol_plugin_db_health_platform ON core_meta.plugin_db_health
      FOR SELECT TO openerp_platform USING (true);
  -- Không policy cho plugin_db_secret: platform không được grant.
  ```
  Policy `USING (true)` là quyết định có chủ đích cho platform-admin toàn cục; phải audit truy cập platform và không cấp role này cho tenant runtime/plugin.
- **S-20 (`PLATFORM_ACCESS`):** mọi platform API đọc/ghi (`GET db-health/db-backups/db-restore-runs/credentials`, policy, rotate/revoke/mode) bắt buộc ghi `core_meta.plugin_db_audit` action `PLATFORM_ACCESS` (hoặc `MODE_CHANGE` khi đổi mode) ở **application layer** (`PluginDbAuditService`, không string literal — dùng enum `PluginDbCredentialAction.PLATFORM_ACCESS`/`MODE_CHANGE` khớp CHECK `V11.0.0`) kèm actor/role/trace/endpoint/tenant filter + tăng metric `plugin_db_platform_access_total{endpoint,action}`. Không tạo policy platform cho `plugin_db_secret`/`plugin_db_backup_attestation`/`plugin_db_backup_key`. QA kiểm chứng `PLATFORM_ACCESS` & `MODE_CHANGE` trong `TP-S21-001`/`TR-S21-001`.
- `plugin_db_policy` global (`tenant_id NULL`): policy đọc cho `openerp_app` `tenant_id = op_current_tenant() OR tenant_id IS NULL`; ghi tenant.
- `plugin_db_audit`: `openerp_app` chỉ `INSERT/SELECT`; policy `WITH CHECK` tenant; không update/delete.
- `plugin_db_secret`: không grant `openerp_platform`; chỉ `openerp_app` DML; `openerp_meta` owner.
- `plugin_migration_run`: thêm policy `TO openerp_migrator USING (true) WITH CHECK (true)` để migration executor ghi audit xuyên tenant; `openerp_meta` policy `USING (true)` nếu cần đọc.
- `plugin_db_audit`/`plugin_db_backup`/`plugin_db_restore_run`: `openerp_migrator` cần INSERT audit denial và đọc proof; grant `SELECT` trên backup/restore, `INSERT` trên audit; policy tương ứng `TO openerp_migrator USING (true) WITH CHECK (true)`. Không grant `UPDATE/DELETE`.
- `plugin_db_health`: `openerp_app` DML theo tenant; `openerp_platform` SELECT; `openerp_meta` owner; plugin role không có quyền bảng (chỉ push qua API).
- `plugin_cross_plugin_grant`: thêm policy `TO openerp_migrator FOR ALL USING (true) WITH CHECK (true)` để provisioning ghi/revoke contract; `openerp_migrator` chỉ có `SELECT/INSERT/UPDATE` (không DELETE), audit `VIEW_GRANT`/`VIEW_REVOKE`.
- **Không** bật RLS trên bảng plugin; cô lập schema/role.
- `PluginDbConnectionService` phải set `app.current_tenant_id` bằng `set_config('app.current_tenant_id', :tenant_id, true)` trong transaction từ **tenant đã xác thực trong token**, trước khi ghi `core_meta`; không đọc GUC/tenant từ client. Nếu thiếu tenant → fail-closed trước khi query.

## 9. Thay đổi `tenant_plugins` và provisioning

### 9.1. `tenant_plugins.data_access_mode`

```sql
ALTER TABLE public.tenant_plugins
    ADD COLUMN IF NOT EXISTS data_access_mode varchar(16) NOT NULL DEFAULT 'GATEWAY';
ALTER TABLE public.tenant_plugins
    ADD CONSTRAINT chk_tenant_plugin_data_access_mode
    CHECK (data_access_mode IN ('GATEWAY','DIRECT','SHADOW_READ'));
CREATE INDEX IF NOT EXISTS idx_tenant_plugins_data_access_mode
    ON public.tenant_plugins (plugin_key, data_access_mode);
```

- Backfill mặc định `GATEWAY`; không đổi dữ liệu khác.
- Platform admin đổi mode qua API; audit.
- Global kill switch đọc config, không cần cột.
- Khi `TenantDatasourceService` tạo `<schema>_app`/`tenant_<id8>_reader`, phải tạo qua `SET LOCAL ROLE openerp_control` (hoặc DBA đã grant admin option trên role legacy) để control-plane về sau grant membership generation; nếu không, `GRANT <schema>_app TO pdb_*` sẽ fail. Schema mới tạo với owner `<schema>_owner`; bảng/sequence/function do `openerp_migrator` `SET LOCAL ROLE <schema>_owner` tạo. Với role legacy do DBA tạo, chạy một lần:
  ```sql
  GRANT tenant_<id8>_reader TO openerp_control
      WITH ADMIN TRUE, INHERIT FALSE, SET FALSE;
  GRANT tenant_<id8>_<plugin>_app TO openerp_control
      WITH ADMIN TRUE, INHERIT FALSE, SET FALSE;
  GRANT <schema>_owner TO openerp_control
      WITH ADMIN TRUE, INHERIT FALSE, SET FALSE;
  GRANT <schema>_backup TO openerp_control
      WITH ADMIN TRUE, INHERIT FALSE, SET FALSE;
  ```

### 9.2. `TenantDatasourceService` thay đổi

| Hiện trạng | Sprint 21 |
| :--- | :--- |
| `GRANT USAGE, CREATE ON SCHEMA` | `GRANT USAGE`; `REVOKE CREATE` |
| `GRANT ALL PRIVILEGES ON ALL TABLES` | `GRANT SELECT, INSERT, UPDATE, DELETE` |
| `GRANT ALL PRIVILEGES ON ALL SEQUENCES` | `GRANT USAGE, SELECT` |
| `ALTER DEFAULT PRIVILEGES` đang grant `ALL` | Chuyển sang DML/sequence |
| Container role `LOGIN` | Giữ `<schema>_app` như hiện hành để không phá S20; direct dùng `pdb_*` |
| In-process `NOLOGIN` | Giữ `<schema>_app` NOLOGIN; direct dùng `pdb_*` |
| Không có reader | Tạo `tenant_<id8>_reader` lazily |
| Không có direct role | `PluginDbCredentialService` tạo `pdb_*` qua `openerp_control` |
| Chưa có contract grant | Grant `USAGE` schema producer + `SELECT` view cho `<consumer_schema>_app` ổn định; generation chỉ membership (D04) |
| Chưa có role control-plane | DBA/bootstrap tạo `openerp_control`; `openerp_app` không `CREATEROLE` |
| Schema owner `openerp_migrator` (legacy) | Tạo `<schema>_owner`, chuyển owner object, grant `openerp_migrator` `SET TRUE, INHERIT FALSE`; chưa xong → chặn restore |
| Chưa có backup/restore role | Tạo `<schema>_backup`; `pbk_*`/`prs_*` cấp tạm theo run; không login thường trực |
| Chưa có backup/restore/health metadata | Tạo `plugin_db_backup`/`plugin_db_restore_run`/`plugin_db_health` + key registry/attestation + proof gate/issuance function; storage/key/drill DB config |

### 9.3. `PluginMigrationExecutor` thay đổi

- Dùng connection **`openerp_provisioner`** (M-05), **không** `openerp_app`; `SET LOCAL ROLE openerp_migrator; SET LOCAL ROLE <schema>_owner` trong transaction migration. `openerp_migrator` vẫn `NOLOGIN`.
- Preflight: role `openerp_provisioner` tồn tại/`rolcanlogin`, member `openerp_migrator` `SET TRUE`, GUC SUSET đã set (`log_statement='ddl'`, `log_parameter_max_length=0`); thiếu → `PLUGIN_DB_PROVISIONER_NOT_READY`, không chạy migration; audit `PROVISIONER_NOT_READY`.
- Advisory lock; `plugin_schema_history` columns mới; insert `core_meta.plugin_migration_run`; audit `MIGRATION_ROLE_USED`.
- Verify `plugin.json`/bundle checksum; rollback file; **lấy proof token từ `PluginDbBackupProofService` rồi gọi `op_assert_backup_proof(..., token)` trước migration destructive/`requires_backup` và trước `DROP/ALTER SCHEMA`**; thiếu/sai token → fail-closed, audit denial transaction riêng (M-07).
- Sau migration: `PluginSchemaVerifier` so `information_schema` với manifest; `PluginEntityRegistrar` registry; cập nhật `core_meta.plugin_db_health.schema_fingerprint` nếu cần.

## 10. Migration history, lock, rollback

### 10.1. `plugin_schema_history` mở rộng

```sql
ALTER TABLE tenant_<id8>_<plugin>.plugin_schema_history
    ADD COLUMN IF NOT EXISTS rollback_file varchar(255),
    ADD COLUMN IF NOT EXISTS rollback_checksum varchar(80),
    ADD COLUMN IF NOT EXISTS destructive boolean NOT NULL DEFAULT false,
    ADD COLUMN IF NOT EXISTS applied_by varchar(63),
    ADD COLUMN IF NOT EXISTS execution_ms bigint,
    ADD COLUMN IF NOT EXISTS status varchar(16) NOT NULL DEFAULT 'APPLIED',
    ADD COLUMN IF NOT EXISTS backup_ref varchar(255);
```

- `status` `APPLIED|ROLLED_BACK|FAILED`; append-only; rollback update status + insert `plugin_migration_run`.
- `version` PK hiện hành; giữ.
- `checksum` SHA-256 normalized.

### 10.2. Advisory lock

```sql
SELECT pg_advisory_xact_lock(hashtext('plugin_migration:' || '<schema>'));
```

- Trong transaction migration; timeout theo config; fail `PLUGIN_MIGRATION_LOCK_TIMEOUT`.
- Kết hợp `tenant_plugins.status=UPGRADING` + `PluginOperationLockService`.

### 10.3. Thứ tự migration Core

| Thứ tự | Migration | Nội dung | Rollback |
| ---: | :--- | :--- | :--- |
| 1 | `V11.0.0__plugin_direct_db_control_plane.sql` | `core_meta`, `core_read`, role `openerp_meta`/`openerp_control`/`openerp_provisioner`/`openerp_verifier` (DBA prerequisite), function, **bảng backup/restore/health/key/attestation** (`plugin_db_backup`/`plugin_db_restore_run`/`plugin_db_health`/`plugin_db_backup_key`/`plugin_db_backup_attestation`, `op_schema_fingerprint`/`op_issue_backup_proof_attestation`/`op_assert_backup_proof`), bảng control, RLS/policy, grant, **grant sequence `plugin_db_audit_id_seq` cho app/migrator/verifier (M-04, S-23)** + policy audit verifier INSERT/SELECT; **S-26:** `plugin_db_audit.action varchar(64)` + 3 action contract-view trong CHECK; nếu bảng đã tồn tại từ draft cũ, chạy block migration idempotent §3.5 | Drop schema/role/function; không dữ liệu plugin; không rollback audit action width nếu đã có row mới |
| 2 | `V11.0.1__plugin_data_access_mode.sql` | `tenant_plugins.data_access_mode` + index/check | Drop cột/index/check |
| 3 | `V11.0.2__plugin_core_read_contract_views.sql` | View `core_read.*` và contract view theo ma trận Q1/cross-plugin; grant/owner `openerp_meta` | Drop view; giữ bảng nguồn |
| 4 | `V11.0.3__event_consumer_retry.sql` | `public.event_consumer_retry` (RETRY/DLQ), RLS tenant + relay, grant job | Drop bảng sau khi dừng retry job |
| 5 | `V11.0.4__cross_plugin_write_settlement.sql` | Unique partial index `uq_event_outbox_cross_plugin_settlement` trên `event_outbox(aggregate_id)` cho `form.entity.write.applied/failed`; fail-fast nếu dữ liệu cũ trùng | `DROP INDEX` sau khi dừng dispatcher/timeout |
| 6 | Dynamic provisioning (không phải Flyway) | Tạo `<schema>_owner`/`<schema>_backup`, chuyển owner object legacy, `tenant_<id8>_reader`, `pdb_*`, `core_read`/contract grant, backup/restore role tạm | Revoke/drop role/view; giữ owner mới (rollback owner không khuyến nghị) |
| 7 | Backfill job (không phải Flyway) | Revoke `CREATE`/`ALL` legacy; verify direct role; verify backup proof/health | Re-grant nếu rollback (không khuyến nghị) |

**S-27 — số migration chốt theo cây nguồn sau Sprint 20:** baseline `V10.3.3`; Sprint 21 dùng liên tục `V11.0.0` → `V11.0.4` đúng như bảng trên. `V11.0.0` đã gộp backup/restore/health/attestation nên **không** tạo `V11.0.3__plugin_db_backup_restore_health.sql`; schema-owner backfill không phải migration Flyway mà là bước provisioning động. `V11.0.5+` để trống cho sprint sau, không tái sử dụng/tái đánh số. Deployment order bắt buộc: `V11.0.0` → `.1` → `.2` → `.3` → `.4`; `V11.0.4` yêu cầu `V10.1.0` (outbox) và `V11.0.3` (retry) đã apply. TASK-622 và deployment guide phải tham chiếu đúng `V11.0.4__cross_plugin_write_settlement.sql`.

**Prerequisite DBA (D02):** role chạy Flyway của Core thường không có `CREATEROLE`; vì vậy `openerp_meta`, `openerp_migrator`, `openerp_control`, `openerp_provisioner`, `openerp_verifier` phải được tạo theo runbook bootstrap trước migration. Migration `V11.0.0` chỉ `DO` verify role tồn tại và fail-closed `PLUGIN_DB_CONTROL_ROLE_MISSING`/`PLUGIN_DB_PROVISIONER_NOT_READY` nếu thiếu; không cấp `CREATEROLE` cho `openerp_app`. Grant sequence audit (`M-04`, `S-23` cho verifier) nằm trong migration 1 hoặc migration grant riêng; DBA settings job phải chạy trước khi role động `LOGIN`.

### 10.4. Rollback

- Migration down file nếu có; chạy transaction nếu `transactional=true`.
- Nếu không transaction: backup `VERIFIED` trước; restore nếu fail.
- Rollback không xóa lịch sử; ghi `ROLLED_BACK`.
- Destructive migration: `destructive=true` + `requires_backup=true`; **bắt buộc proof token + `op_assert_backup_proof` pass** trước DDL; thiếu token/stale/mismatch/checksum → `PLUGIN_DB_BACKUP_PROOF_*`, không chạy; audit denial.
- Uninstall: giữ schema (hành vi hiện hành); drop role/credential/view; không drop/alter dữ liệu nếu chưa backup proof + duyệt.
- Restore: chỉ từ backup `VERIFIED`; role `prs_*` tạm; sau restore chạy verifier/registry, reissue credential; fail → `RESTORING`/`ROLLBACK_FAILED`, không drop schema.

### 10.5. Migration plugin-owned — form response async entity-write (TASK-621)

**Quyết định:** không tạo form-owned outbox. Schema form chỉ thêm cột/constraint phục vụ trạng thái async; event/outbox nằm ở Core theo DES-ARCH §16.

```sql
-- plugins/form/migrations/V1.1.0__form_entity_write_async.sql
-- Additive, transactional, non-destructive.
ALTER TABLE plg_form_responses
    DROP CONSTRAINT IF EXISTS ck_form_entity_write_status;
ALTER TABLE plg_form_responses
    ADD CONSTRAINT ck_form_entity_write_status
    CHECK (entity_write_status IN ('SKIPPED', 'PENDING', 'OK', 'FAILED'));

ALTER TABLE plg_form_responses
    ADD COLUMN IF NOT EXISTS entity_write_event_id uuid;

CREATE INDEX IF NOT EXISTS idx_form_responses_entity_pending
    ON plg_form_responses (tenant_id, submitted_at)
    WHERE entity_write_status = 'PENDING';
```

| Hạng mục | Quy định |
| :--- | :--- |
| Ownership | Migration do plugin form đóng gói; Core `PluginMigrationExecutor` chạy bằng `openerp_provisioner` → `SET LOCAL ROLE openerp_migrator` → `SET LOCAL ROLE <schema>_owner`; plugin không tự DDL runtime |
| Manifest | Thêm `migrations[]` version `1.1.0`, `file=V1.1.0__form_entity_write_async.sql`, checksum SHA-256 do build tính, `rollback_file=V1.1.0__form_entity_write_async.down.sql`, `rollback_checksum`, `destructive=false`, `requires_backup=false`, `transactional=true`; tăng version plugin theo release |
| Quyền | `<schema>_app`/`pdb_*` đã có `SELECT/INSERT/UPDATE/DELETE` trên bảng schema mình; `pbk_*` SELECT; không grant mới, không RLS mới (plugin schema cô lập bằng schema/role) |
| Tenant | Mọi query/update vẫn lọc `tenant_id` từ `TenantContext` (defense-in-depth); `entity_write_event_id` không có FK cross-schema |
| Index | Partial index chỉ row `PENDING`; phục vụ refresh/ops; không thay index hiện hữu |
| Thứ tự | Migration chạy trước khi form code dùng cột/constraint; nếu chưa apply, insert `PENDING` fail `23514` → plugin phải fail-closed, không fallback ghi sai |
| Rollback | Down script: `UPDATE ... SET entity_write_status='FAILED', entity_write_error='MIGRATION_ROLLBACK' WHERE entity_write_status='PENDING'`; drop index; drop column; drop/restore CHECK cũ (`SKIPPED`,`OK`,`FAILED`). Ghi `plugin_schema_history` `ROLLED_BACK`; không xóa lịch sử |
| Backup | Không destructive/requires_backup; vẫn nằm trong backup schema định kỳ; rollback không cần proof token |

**Manifest/descriptor (đề xuất):**

- `entities[FormResponse].fields`: thêm `entity_write_event_id` type `uuid`, optional; `validators` enum `entity_write_status` thêm `PENDING`.
- Thêm query `form.response.entity_write_update` (WRITE/UPDATE) values `entity_write_status`, `entity_write_error` (optional/allow_null), `entity_write_event_id` (optional/allow_null); filters `id` EQ `response_id` + `entity_write_status` EQ parameter `expected_status` (giá trị `PENDING`). Ack handler parse `form:<response_id>` từ `idempotency_key` để lấy `response_id`; chỉ update row `PENDING`; duplicate ack không đổi.
- `form.response.insert` giữ nguyên; cột mới nullable, không cần truyền khi insert.
- Khi form chuyển `DIRECT`, service dùng `PluginDbClient.update(...)` với cùng điều kiện `tenant_id = ... AND idempotency_key = ... AND entity_write_status='PENDING'`; descriptor bị retire theo `PLUGIN_DATA_PROTOCOL_RETIRED` (TASK-611).

**Kiểm chứng SQL (PostgreSQL thật):**

```sql
-- 1. Constraint nhận PENDING, từ chối giá trị lạ
INSERT INTO plg_form_responses (tenant_id, form_id, form_version, answers, idempotency_key,
                                entity_write_status)
VALUES ('<tenant>', '<form>', 1, '{}'::jsonb, 'k1', 'PENDING'); -- OK
INSERT INTO plg_form_responses (tenant_id, form_id, form_version, answers, idempotency_key,
                                entity_write_status)
VALUES ('<tenant>', '<form>', 1, '{}'::jsonb, 'k2', 'UNKNOWN'); -- 23514

-- 2. Update có điều kiện PENDING; update lại là no-op
UPDATE plg_form_responses SET entity_write_status='OK'
 WHERE tenant_id='<tenant>' AND idempotency_key='k1' AND entity_write_status='PENDING'; -- 1
UPDATE plg_form_responses SET entity_write_status='FAILED'
 WHERE tenant_id='<tenant>' AND idempotency_key='k1' AND entity_write_status='PENDING'; -- 0

-- 3. Không thấy tenant khác
UPDATE plg_form_responses SET entity_write_status='OK'
 WHERE tenant_id='<tenant_B>' AND idempotency_key='k1' AND entity_write_status='PENDING'; -- 0
```

### 10.6. Core outbox — settlement uniqueness (TASK-621)

Mỗi `form.entity.write.requested` chỉ có **một** settlement (`applied` hoặc `failed`), kể cả khi timeout job và target applier chạy đua:

```sql
-- V11.0.4__cross_plugin_write_settlement.sql (S-27: số đã chốt sau V11.0.3 event_consumer_retry)
-- Fail-fast nếu dữ liệu cũ đã có nhiều settlement cho cùng request.
DO $$
DECLARE
    v_duplicates integer;
BEGIN
    SELECT count(*) INTO v_duplicates
    FROM (
        SELECT aggregate_id
        FROM public.event_outbox
        WHERE event_type IN ('form.entity.write.applied', 'form.entity.write.failed')
          AND aggregate_id IS NOT NULL
        GROUP BY aggregate_id
        HAVING count(*) > 1
    ) d;
    IF v_duplicates > 0 THEN
        RAISE EXCEPTION 'CROSS_PLUGIN_WRITE_DUPLICATE_SETTLEMENT_EXISTS count=%', v_duplicates;
    END IF;
END;
$$;

CREATE UNIQUE INDEX IF NOT EXISTS uq_event_outbox_cross_plugin_settlement
    ON public.event_outbox (aggregate_id)
    WHERE event_type IN ('form.entity.write.applied', 'form.entity.write.failed');
```

| Hạng mục | Quy định |
| :--- | :--- |
| Vị trí | `public.event_outbox` Core-owned (V10.1.0); TASK-621 không tạo bảng outbox mới trong schema form; chỉ thêm unique partial index dưới đây |
| Ý nghĩa | `aggregate_id` của row settlement = `event_id` của request; unique partial index chặn settlement thứ hai ở tầng DB |
| Code — cùng loại | `CrossPluginWriteService.settleFromRequest` kiểm settlement hiện hữu trước khi enqueue; **cùng event_type** (applied lặp/applied, failed lặp/failed) → trả **200 `CROSS_PLUGIN_WRITE_DUPLICATE`**, `data.created=false`, audit `SETTLE_DUPLICATE`, không ghi thêm row |
| Code — khác loại | Settlement **khác loại** (applied sau failed hoặc ngược lại) → **409 `CROSS_PLUGIN_WRITE_ALREADY_SETTLED`**, audit conflict, không ghi đè |
| Unique race | Vi phạm `23505` trên `uq_event_outbox_cross_plugin_settlement` phải reload settlement và map: cùng loại → 200 `_DUPLICATE`; khác loại → 409 `_ALREADY_SETTLED`; không được trả 500 |
| Timeout/late ack | Timeout job chỉ settle khi chưa có settlement; chọn mã theo request status: `DLQ` → `OUTBOX_DLQ`, còn lại → `ACK_TIMEOUT`; late settlement cùng loại → 200 duplicate, khác loại → 409; form giữ `FAILED`; **late-success thực sự là M-12 blocker chưa duyệt** (DES-ARCH §16.11), không tự reconcile |
| Query status (S-29) | Request: `tenant_id` + `idempotency_key` + `event_type='form.entity.write.requested'`, payload `producer` khớp JWT. Settlement: `tenant_id` + `aggregate_id = request.id::text` + `event_type IN (applied,failed)`. Hai truy vấn dùng unique index request và unique partial index settlement; không full scan; tenant GUC set trước query |
| Idempotent | Migration chạy lại an toàn (`IF NOT EXISTS`); duplicate check chỉ đọc |
| Rollback | `DROP INDEX IF EXISTS uq_event_outbox_cross_plugin_settlement`; không xóa row |
| RLS/grant | Không đổi; index do role migration/Core owner tạo; status API dùng tenant GUC hiện hành |
| Retention | `event_outbox` retention phải phủ cửa sổ status (168 giờ); purge sớm → status `NOT_FOUND`; payload PII at-rest theo §10.8 |

**Kiểm chứng SQL:**

```sql
-- Cùng request: applied + failed thứ hai phải vi phạm unique
INSERT INTO public.event_outbox (id, tenant_id, event_type, aggregate_id, payload,
                                 idempotency_key, status)
VALUES (gen_random_uuid(), '<tenant>', 'form.entity.write.applied', '<request_event_id>',
        '{}'::jsonb, 'cross-plugin-write:applied:<request_event_id>', 'PENDING'); -- OK
INSERT INTO public.event_outbox (id, tenant_id, event_type, aggregate_id, payload,
                                 idempotency_key, status)
VALUES (gen_random_uuid(), '<tenant>', 'form.entity.write.failed', '<request_event_id>',
        '{}'::jsonb, 'cross-plugin-write:failed:<request_event_id>', 'PENDING'); -- 23505

-- Request khác cùng aggregate_id? Không xảy ra vì aggregate_id là UUID request.
```

**M-12 (`CONF-S21-001` 1.3 A1 — Đã chốt Phương án B):** giữ nguyên `uq_event_outbox_cross_plugin_settlement` và không thêm migration `late_applied`; ack muộn không tự đổi `FAILED -> OK`. Quy trình ops replay có kiểm soát đối chiếu `plg_<plugin>_cross_plugin_inbox` trước khi replay event (`DES-ARCH` 0.12 §16.11).

### 10.7. Target applier inbox — plugin-owned migration (TASK-621)

Mỗi target plugin (employee, catalog hoặc target khác có mapping) cần idempotency bền vững theo `event_id` cho applier in-process/HTTP (và cho cả legacy endpoint `POST /api/v1/internal/entity-write` trong kịch bản rollback `S-30`/`T21-08` theo `(tenant_id, idempotency_key)` khi `entity-write-proxy-retired=false`, dùng `event_id = deterministic/UUIDv5` hoặc mapping từ `idempotency_key`). Bảng inbox nằm trong schema của target, không phải Core:

```sql
-- plugins/<target>/migrations/V1.x.0__cross_plugin_write_inbox.sql
-- Additive, transactional, non-destructive.
CREATE TABLE IF NOT EXISTS plg_<plugin>_cross_plugin_inbox (
    event_id uuid PRIMARY KEY,
    tenant_id uuid NOT NULL,
    idempotency_key varchar(160) NOT NULL,
    target_entity varchar(120) NOT NULL,
    aggregate_id varchar(120),
    applied_at timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT uq_<plugin>_inbox_idempotency UNIQUE (tenant_id, idempotency_key)
);

CREATE INDEX IF NOT EXISTS idx_<plugin>_inbox_tenant_applied
    ON plg_<plugin>_cross_plugin_inbox (tenant_id, applied_at DESC);
```

| Hạng mục | Quy định |
| :--- | :--- |
| Quy ước | `<plugin>` sanitize `[a-z0-9_]`; tên constraint/index không vượt 63 byte; dùng prefix `plg_<plugin>_` |
| Ghi | Applier mở transaction target; `INSERT ... ON CONFLICT (event_id) DO NOTHING`; nếu insert 1 row → thực hiện nghiệp vụ + cập nhật `aggregate_id`; nếu 0 row → đọc row cũ, trả `aggregate_id`, không ghi lại |
| Tenant | `tenant_id` từ `TenantContext`/dispatch; mọi query lọc `tenant_id`; schema target cô lập tenant |
| Quyền | `<schema>_app`/`pdb_*` DML trên bảng schema mình; `pbk_*` SELECT; không grant Core; không RLS mới |
| Manifest | Migration plugin-owned, version riêng của target, `destructive=false`, `requires_backup=false`, `transactional=true`, checksum/rollback theo schema 2.1 |
| Thứ tự | Migration trước khi target applier code/endpoint hoạt động; nếu chưa apply → applier fail-closed, Core retry/DLQ, không ghi nghiệp vụ |
| Dọn dẹp | Retention inbox theo policy target (đề xuất ≥ outbox retention + 30 ngày); không xóa row đang được retry |
| Test | Duplicate `event_id` → một row nghiệp vụ; `idempotency_key` khác nhưng event_id trùng → vẫn một; tenant A/B tách biệt; constraint/unique đúng; producer/field M-11 sai → 403, không inbox/nghiệp vụ |

### 10.8. PII at-rest cho payload cross-plugin (S-32)

`event_outbox.payload` và `event_consumer_retry.payload` chứa `record` đã map — có thể là PII theo `data_classification` của entity. Thiết kế không coi payload là secret nhưng bắt buộc kiểm soát:

| Hạng mục | Quy định |
| :--- | :--- |
| Tối thiểu hóa | Chỉ field đã map/allowlist (M-11); không chứa toàn bộ `answers`, không chứa token/credential/secret; `event_consumer_retry.payload` chỉ copy payload request cần replay |
| Role read | `openerp_app` chỉ đọc/ghi row tenant qua RLS; `openerp_outbox_relay` là role `NOLOGIN` chỉ job Core dùng; plugin role `pdb_*`/`<schema>_app`/`pbk_*` **không** có grant trên `event_outbox`/`event_consumer_retry`; không grant `SELECT` payload cho role khác |
| Retention/purge | `event_outbox` retention ≥ status window 168 giờ rồi purge theo job; `event_consumer_retry` purge row `DLQ`/`RETRY` hết hạn sau khi replay/đóng; target inbox retention ≥ outbox + 30 ngày (DES-ARCH §16.4); không xóa row đang retry |
| At-rest encryption | Yêu cầu hạ tầng: PostgreSQL data volume/TDE hoặc disk encryption của cluster; backup DB (nếu có) theo chính sách Q13; deployment guide ghi rõ. Nếu môi trường chưa có encryption, ghi residual + owner DBA/platform trong TR — không tuyên bố đã mã hóa |
| Không log/audit | Không đưa `record`/`answers`/payload vào log, audit `detail`, metric, error message, DLQ reason; chỉ event id/tenant/target/entity/status/error_code |
| QA (S-32) | T21-09: scan log + `plugin_operation_logs.detail` + metadata DB; xác nhận plugin role không đọc được payload; kiểm retention/purge; ghi evidence trong `TR-S21-001`. Residual encryption (nếu thiếu) ghi owner/đích cụ thể, không Pass khống |

## 11. Backup/restore/health theo Q13

### 11.1. Phân quyền và artifact

| Hạng mục | Quyết định |
| :--- | :--- |
| Owner nghiệp vụ | Plugin tự backup/restore/health schema/DB của mình; Core cấp hạ tầng + proof gate/audit, **không** sở hữu nội dung backup. |
| Công cụ | `pg_dump --format=custom --schema=tenant_<id8>_<plugin> --exclude-table='api_*_v' --no-owner --no-privileges --compress=zstd`; dùng role `pbk_*` member `<schema>_backup` (SELECT-only), **không** superuser. Contract view `api_*_v` do `openerp_meta` sở hữu, không backup/restore bởi plugin; Core reprovision sau restore. **S-21:** client tool cùng major PostgreSQL với server (16.x); ghi `tool_version`/`pg_version` trong manifest/TR; QA chạy `pg_restore --list` xác nhận không có `api_*_v`; nếu pattern không khớp view thật, lọc TOC/reprovision, không bỏ qua. |
| Định dạng artifact | Custom dump + manifest JSON sidecar (`contract_version`, `backup_id`, tenant/plugin/schema, `format`, `compression`, `encryption`, `key_id`, `taken_at`, `schema_fingerprint`, `artifact_sha256`, `artifact_size_bytes`, `table_count`, tool/version, `storage_etag`/`storage_version_id` nếu có). `plugin_schema_history` nằm trong schema; backup/restore kèm nhưng Core **không tin** history restore để quyết định migration — `op_schema_fingerprint` loại bảng này; sau restore Core verify/đối chiếu history/checksum. |
| Mã hóa | Client-side `AGE_X25519` (khuyến nghị) hoặc `AES_256_GCM` trước upload; private key trong Core secret store/KMS; `key_id` theo `(tenant, plugin)`; plugin chỉ nhận public key khi backup và decryption key một lần khi restore. |
| Vị trí | Core cấp `storage_provider` (`S3`/`MINIO`/`FILESYSTEM`) + `location_uri` prefix `<tenant_id>/<plugin_key>/<backup_id>/` (chứa `backup.dump` + `manifest.json`); upload credential create-only (presigned/scoped S3 policy với `openerp-minio` profile `storage`/`full`), TTL ngắn; on-prem filesystem root ngoài schema/DB. |
| Checksum/verify | `artifact_sha256` trên ciphertext; verifier (`PluginDbBackupArtifactVerifier`) hỗ trợ cả `FILE` và `MINIO`/`S3` adapter: HEAD `backup.dump` + `manifest.json` tại `location_uri`, đối chiếu `artifact_size_bytes`, streaming recompute SHA-256 (`CHECKSUM_RECOMPUTE`) hoặc kiểm `STORAGE_DIGEST`/`ETag` + `version_id` (**cấm** trả `VERIFIED` chỉ từ metadata hoặc stub `_STORAGE_UNAVAILABLE` khi đã cấu hình MinIO), kiểm `key_id` `ACTIVE` trong `plugin_db_backup_key`/secret store, rồi mới set `VERIFIED` + ghi `storage_etag`/`storage_version_id`/`artifact_checked_at`. Core không lưu dump trong DB/log. |
| Retention | Mặc định 30 ngày (min 7, max 365) theo policy; `retention_until`; immutable/versioning trong retention; plugin không delete; Core retention job xóa sau hạn + audit. |
| Temp file | Plugin dùng temp dir ephemeral (không trong schema/volume bền), xóa artifact/decrypted sau run; không log path chứa secret; crash/restart cleanup job. |

### 11.2. Luồng backup

```mermaid
sequenceDiagram
    participant P as Plugin runtime
    participant C as Core backup control plane
    participant S as Storage (S3/MinIO/FS)
    participant V as Verifier
    P->>C: POST /internal/plugin-db/{plugin}/backup-runs
    C->>C: verify token/ledger; policy; schema_fingerprint; create backup REQUESTED
    C-->>P: backup_id, location_uri, key_id/public key, deadline, retention_until
    Note over C: tạo pbk_* NOLOGIN + role_settings_status=PENDING_DBA; DBA job APPLIED; mới LOGIN
    P->>P: pg_dump as pbk_*; encrypt; compute sha256; build manifest
    P->>S: upload artifact + manifest (create-only scoped credential)
    P->>C: POST /backup-runs/{id}/complete (checksum, size, taken_at, fingerprint)
    C->>V: HEAD artifact/manifest; size; checksum/digest; scope; fingerprint; key ACTIVE; retention
    V-->>C: OK/FAIL + storage_etag/version_id
    C->>C: status VERIFIED/FAILED; audit
```

- Plugin **không** tự ghi `plugin_db_backup`; Core là writer duy nhất.
- **M-07:** `VERIFIED` chỉ sau khi verifier HEAD artifact thật, đối chiếu checksum/size, kiểm `key_id`; metadata plugin gửi không được tin. `storage_etag`/`storage_version_id`/`artifact_checked_at` lưu lại để điều tra; proof gate vẫn cần attestation mới (mục 11.4).
- `--exclude-table='api_*_v'` là mặc định; nếu `pg_dump` phiên bản không match view theo pattern, lọc TOC/list trước restore và để Core reprovision contract view.
- Nếu upload/verify fail → `FAILED` + `error_code`; plugin nhận mã lỗi; không dùng cho proof gate.
- Core phát `BACKUP_VERIFIED`/`BACKUP_FAILED` event/alert; health report cập nhật `last_backup_*`.

### 11.3. Luồng restore và drill

| Bước | Production restore | Drill |
| :--- | :--- | :--- |
| 1 | `POST /restore-runs` với `backup_id`, `mode=RESTORE`; Core kiểm backup `VERIFIED`/retention, ledger, không migration/rotation. | `mode=DRILL`; Core chọn drill DB **pre-provisioned** (hoặc tạo bằng owner nếu có quyền), không dùng database production. |
| 2 | Core set `tenant_plugins.status='RESTORING'`; revoke/terminate direct credential; **preflight** DB target tồn tại, DB/schema owner đúng, membership `pg_has_role(prs, owner, 'SET')=t`, toàn bộ object owner `<schema>_owner`, contract view `api_*_v` owner `openerp_meta`, `REVOKE CREATE, CONNECT ON DATABASE ... FROM PUBLIC` đã áp; sau đó tạo `prs_*` NOLOGIN → DBA settings `APPLIED` → `LOGIN` → cấp key + location. | Như production nhưng target database drill; DB/schema **pre-created & rỗng**; production credential không đổi; cùng gate `role_settings_status`. |
| 3 | **Trước restore:** Core drop contract view `api_*_v` trong schema target (owner `openerp_meta`) để `--clean` không fail vì dependent view. Plugin decrypt, verify checksum; chạy `pg_restore --role=<schema>_owner --no-owner --no-privileges --schema=tenant_<id8>_<plugin> --clean --if-exists -j 1` (schema đã tồn tại; **không** drop/create schema; object do `<schema>_owner` sở hữu); yêu cầu exit 0, không "errors ignored". | Plugin decrypt/verify; chạy `pg_restore --role=<schema>_owner --no-owner --no-privileges --schema=tenant_<id8>_<plugin> -j 1` (**không** `--clean`) vào schema rỗng pre-created; kiểm row count/fingerprint trong drill DB. |
| 4 | Plugin báo `complete` (`SUCCEEDED`/`FAILED`, restored_at, fingerprint_after, error). | Như production; Core ghi `restore_test_status` vào backup gần nhất. |
| 5 | Core chạy `PluginSchemaVerifier`/Entity Registry; **re-grant ACL** (vì `--no-privileges`): `openerp_meta` source SELECT, `<schema>_app` DML/sequence, consumer contract SELECT; reprovision contract view `api_*_v` (owner `openerp_meta`, `security_barrier=true`) và grant consumer; verify bằng role thật; nếu OK → `VERIFIED`, reissue credential, `ACTIVE`; nếu fail → `RESTORE_FAILED`/`DEGRADED`, giữ backup. | Core verify drill, reprovision contract view trong drill DB (nếu cần), hủy database drill + role + key grant; audit `RESTORE_DRILL_*`. |
| 6 | Audit `RESTORE_STARTED/SUCCEEDED/FAILED`; alert; runbook. | Audit; cập nhật `restore_drill_interval_days`/health; production fingerprint **không đổi**. |

- **M-06:** Drill DB/schema do DBA/ops (hoặc Core owner có `CREATEDB`) pre-provision; `prs_*` **không** `CREATE DATABASE`/`CREATE SCHEMA`, chỉ DDL trong schema target. Thiếu DB/schema/owner/membership/connect → `PLUGIN_DB_RESTORE_DRILL_UNAVAILABLE`/`_SCHEMA_NOT_READY`/`_OWNER_NOT_MIGRATED`/`_ROLE_UNAVAILABLE`; không cấp role/key.
- **M-06:** `--schema=<schema>` và `--role=<schema>_owner` bắt buộc cho cả drill và production; drill **không** `--clean` (schema rỗng); production dùng `--clean --if-exists` **kèm** `--schema` (pg_restore không drop/create schema — đã test schema OID không đổi; TOC vẫn liệt kê SCHEMA nhưng `--schema` giới hạn đối tượng restore). Cấm `--clean` thiếu `--schema` — đã tái hiện lỗi drop schema + `permission denied for database` trên PG16.16. Cấm `--no-owner` thiếu `--role` — tái hiện object owner `prs_*`, `DROP ROLE` fail.
- **M-06 contract view:** trước production restore Core drop `api_*_v`; nếu không, `--clean` fail `cannot drop table ... because other objects depend on it`. Sau restore reprovision view + grant consumer; view owner `openerp_meta`; drop/reprovision audited, không phải proof gate. **S-26:** action `RESTORE_CONTRACT_VIEW_DROP`/`RESTORE_CONTRACT_VIEW_REPROVISION`/`RESTORE_CONTRACT_VIEW_REPROVISION_SKIPPED` là action first-class trong CHECK/enum (`varchar(64)`); `detail` giữ `view_name`/`contract_name`/`backup_id`/`restore_run_id` và `error_code` gốc khi skip, không chứa SQL/secret. Nếu restore fail sau khi drop view, **không** reprovision trên schema partial: giữ plugin `RESTORING`/`DEGRADED`, consumer fail-closed, retry restore/rollback theo runbook, audit `RESTORE_CONTRACT_VIEW_REPROVISION_SKIPPED`.
- **M-06 post-restore grant:** `--no-privileges` bỏ ACL; Core phải re-grant `openerp_meta` source SELECT, `<schema>_app` DML/sequence, consumer contract SELECT trước khi `VERIFIED`; test actual `contract_view_rows=4`, `app_can_select/insert/update/delete=t`.
- Restore role `prs_*` chỉ member `<schema>_owner` đúng schema (`SET TRUE, INHERIT FALSE`); không member `openerp_migrator`; `CONNECTION LIMIT 1`, TTL ngắn; terminate/drop sau run. `DROP ROLE` phải thành công sau `REVOKE ALL ON DATABASE <target_db> FROM prs_*` (test actual rc=0).
- Không restore từ backup `FAILED`/`EXPIRED`/không verify; không restore chéo tenant/plugin.
- Temp file decrypt/restore nằm trong ephemeral volume, xóa sau run; không giữ lại trên đĩa/không log.
- Drill DB phải là database riêng, cùng PostgreSQL version; hủy sau drill; không copy dữ liệu drill ra ngoài; production schema fingerprint before/after phải bằng nhau.

### 11.4. Backup proof gate (M-07)

**Luồng hai bước (trust boundary rõ):**

1. **Verifier kiểm thật:** `PluginDbBackupProofService` (Core, dùng `SET LOCAL ROLE openerp_verifier`) nhận yêu cầu proof cho `(tenant, plugin, schema, operation)`; kiểm backup `VERIFIED`/`RESTORED`, scope/freshness/retention, `schema_fingerprint` hiện tại; **HEAD** artifact + manifest tại `location_uri`, đối chiếu `artifact_size_bytes`, tính lại SHA-256 hoặc storage digest, kiểm `key_id` `ACTIVE` trong `plugin_db_backup_key`/secret store. Đạt → gọi `op_issue_backup_proof_attestation` (mục 4.5) phát token 256-bit, lưu `token_hash`, TTL mặc định 300s; audit `BACKUP_PROOF_ATTESTED`. Không đạt → không phát token; audit/alert.
2. **Gate tại DDL:** `core_meta.op_assert_backup_proof(p_tenant, p_plugin, p_schema, p_operation, p_proof_token)` (mục 4.4) được gọi trong transaction DDL trước `DROP SCHEMA`/`ALTER SCHEMA`, gỡ plugin có drop/alter schema, migration `destructive=true`/`requires_backup=true`. Gate kiểm token tồn tại/chưa consume/chưa hết hạn/đúng scope/operation; đọc lại backup row và so khớp `artifact_sha256`, `artifact_size_bytes`, `location_uri`, `key_id`, `schema_fingerprint` với attestation; kiểm key còn `ACTIVE`; kiểm freshness/retention/fingerprint hiện tại; consume token (`consumed_at`) và trả `backup_id`.

**Điều kiện proof (cả hai bước):**

| # | Điều kiện | Thiếu/sai → |
| ---: | :--- | :--- |
| 1 | Có backup `status IN ('VERIFIED','RESTORED')`, đúng `tenant_id/plugin_key/schema_name`; verifier đã HEAD/checksum/key. | `PLUGIN_DB_BACKUP_PROOF_REQUIRED`/`_UNVERIFIABLE` |
| 2 | Có attestation hợp lệ, chưa consume, chưa hết hạn, đúng scope/operation. | `_TOKEN_REQUIRED`/`_TOKEN_CONSUMED`/`_TOKEN_EXPIRED`/`_TOKEN_MISMATCH` |
| 3 | `taken_at >= now() - proof_max_age_hours` (mặc định 24); không ở tương lai. | `_STALE`/`_UNVERIFIABLE` |
| 4 | `retention_until > now() + restore_window` (mặc định 7 ngày). | `_EXPIRED` |
| 5 | Checksum/artifact/key: attestation khớp backup row; artifact tồn tại/size/checksum tại thời điểm phát; key `ACTIVE` tại gate. | `_CHECKSUM_MISMATCH`/`_UNVERIFIABLE` |
| 6 | `schema_fingerprint` trong backup + attestation khớp `op_schema_fingerprint(schema)` tại gate. | `_MISMATCH` |

- **Fail-closed:** mọi mã trên chặn DDL/schema drop; không override; audit `BACKUP_PROOF_CHECK`/`BACKUP_PROOF_DENIED` transaction riêng; `detail` không chứa token/secret.
- **Quan hệ với restore (M-06):** proof gate áp cho `DROP/ALTER SCHEMA`/uninstall/destructive migration, **không** thay thế preflight restore. Production restore vẫn phải preflight owner/membership/contract view và post-restore regrant; drop/reprovision `api_*_v` là metadata Core-owned, không phải dữ liệu tenant, nên không cần proof token. Restore từ backup `VERIFIED` + preflight/verify là chuỗi riêng; thiếu preflight → fail-closed trước khi cấp `prs_*`/key.
- **M-07 consistency 0.6 (không thiết kế lại):** giữ chữ ký `op_assert_backup_proof(uuid,text,text,text,text)` và `op_issue_backup_proof_attestation(uuid,text,text,text,text,text,timestamptz,integer,text,text)`; token hash SHA-256 hex thống nhất giữa verifier và gate. Evidence reviewer `03_m07_proof_gate_output.log` xác nhận fake metadata không phát attestation, gate token hợp lệ pass, token reuse `_TOKEN_CONSUMED`, metadata mutation `_CHECKSUM_MISMATCH`; test token-expiry bằng `UPDATE expires_at` vi phạm CHECK `expires_at > issued_at` là lỗi harness, không phải lỗi thiết kế. Phần còn lại của log/harness 1.2 **Not Run/Incomplete**; QA bước 08 phải test expiry bằng attestation có `issued_at` quá khứ hoặc chờ TTL, không sửa constraint.
- **M-07 đóng lỗ:** row giả `status=VERIFIED` + checksum 64 hex + `verified_at`/`verification_method` + `key_id`/`location_uri` không tồn tại **không** được phát attestation (verifier HEAD/key fail) và gate không nhận metadata đơn thuần; `_CHECKSUM_MISMATCH` đạt được khi metadata backup/attestation lệch.
- **Residual:** artifact bị xóa **sau** khi verifier HEAD và **trong TTL** (≤300s) có thể không bị gate phát hiện (gate không gọi storage). Giảm thiểu: TTL ngắn, storage immutable/versioning, delete chỉ Core retention, audit/alert; verifier kiểm lại khi phát token mới. Trust boundary: plugin semi-trusted/Core service tin cậy; superuser/DB admin độc hại ngoài mô hình.
- Không có proof nào được "nợ" hoặc bypass bởi platform admin; ngoại lệ duy nhất là rollback khẩn cấp toàn hệ thống theo quy trình incident (ngoài Sprint 21, cần quyết định mới).

### 11.5. Health

- Plugin push `PUT /api/v1/internal/plugin-db/{pluginKey}/health`; Core upsert `core_meta.plugin_db_health`; staleness mặc định 180s; aggregate trả `UNKNOWN`/`DEGRADED` nếu stale.
- Health gồm DB reachable, pool, last query, migration/checksum, schema fingerprint, backup age/status, restore drill age/status; không secret/PII.
- Core alert: backup stale/failed, restore drill overdue/failed, health stale, proof denied, restore failed; Core readiness không phụ thuộc plugin DB.

### 11.6. Residual risk

- Plugin backup thiếu/sai nghĩa dù checksum pass; schema fingerprint/table count + restore drill + audit/alert; residual đã được CONF 1.1 chấp nhận.
- Mất/hỏng key → không restore; key version/escrow/rotate + drill; residual.
- Storage misconfig/plugin xóa sớm; create-only credential, immutable/versioning, audit; residual.
- Restore role window; TTL/one connection/schema-only owner/audit; residual.
- Storage outage chặn DDL phá hủy (fail-closed); runbook/alert; downtime có kiểm soát.
- **M-06 residual:** drill DB/schema/owner phụ thuộc DBA/ops hoặc Core có `CREATEDB`; thiếu → drill fail-closed (không cấp `prs_*`/key). Không dùng `prs_*` để tạo schema/DB. Production restore yêu cầu object owner đã backfill; legacy owner → chặn restore. Nếu `--role`/membership `SET` hoặc drop/reprovision `api_*_v`/post-restore grant fail, plugin giữ `RESTORING`/`DEGRADED`, consumer fail-closed; không activate. `DROP ROLE prs_*` chỉ thành công sau revoke DB grants và khi object owner không phải prs_*.
- **M-07 residual:** artifact bị xóa trong TTL sau HEAD (≤300s); key revoke giữa phát token và DDL được gate phát hiện (key registry) nhưng artifact deletion thì không. Giảm thiểu: TTL ngắn, immutable/versioning, delete chỉ Core retention, audit/alert. Verifier/Core service bị compromise ngoài mô hình đe dọa plugin semi-trusted.
- **S-19 residual:** `log_statement='all'` ghi literal SQL/PII; `log_parameter_max_length=0` chỉ bảo vệ bind. QA scan log/TR, retention/redaction; không tuyên bố "không PII".
- **S-22:** tài liệu 0.6 **không** chứa secret thật; chuỗi credential dev trong body lịch sử `REV-S21-001` 1.0 là **historical, không dùng**; PM/owner cần rotate/redact trong thay đổi docs riêng, giữ history; QA scan lại.
- Runbook (AC-S21-14) phải có lệnh thật `pg_dump`/`pg_restore`/encrypt, drill script, rollback = restore backup `VERIFIED` + verify + reissue credential (không drop schema), checklist audit/alert/đầu mối hỗ trợ; nằm trong deployment guide Sprint 21. Runbook phải dùng đúng lệnh `--role=<schema>_owner --schema` ở §5.6/§11.3, không `--clean` thiếu `--schema`, không `--no-owner` thiếu `--role`, và có bước drop/reprovision `api_*_v` + post-restore grant.

## 12. Credential rotation/revocation

| Bước | SQL/hành vi | Ghi chú |
| :--- | :--- | :--- |
| Tạo generation | Qua `SET LOCAL ROLE openerp_control`: `CREATE ROLE` **`NOLOGIN`** với `VALID UNTIL`, `CONNECTION LIMIT`; chỉ grant membership `<schema>_app`, `tenant_<id8>_reader`; **không** grant contract view theo generation; `ALTER ROLE <pdb> SET search_path = tenant_..., pg_catalog` (M-03, không quote cả danh sách), `statement_timeout`/`lock_timeout`/`idle_in_transaction_session_timeout`/`application_name` (user-settable) | Không log password; audit `CONTROL_ROLE_USED`; **không** set SUSET (M-02) |
| DBA settings | DBA job set `log_statement='all'`, `log_parameter_max_length=0`, `log_min_duration_statement=-1`; cập nhật `plugin_db_role_binding.settings_status='APPLIED'` (pdb) hoặc `plugin_db_backup/restore_run.role_settings_status='APPLIED'` (pbk/prs); audit `LOG_SETTINGS_APPLIED` | Role vẫn `NOLOGIN`; quá deadline → drop role + `LOG_SETTINGS_PENDING` (fail-closed) |
| Kích hoạt | Control đọc `settings_status='APPLIED'` rồi `ALTER ROLE <pdb> LOGIN`; ghi secret; binding `ACTIVE`; credential `ACTIVE` | Chỉ sau DBA settings; audit |
| Ghi secret | `SecretStore.put(secret_ref, password)`; `plugin_db_secret` nếu encrypted | `secret_fingerprint` HMAC; không log |
| Mapping | Insert `plugin_db_role_binding` `PENDING` → `ACTIVE`; insert `plugin_db_credential` `ACTIVE` sau khi secret ghi | Transaction; `op_plugin_tenant()` chỉ trả tenant khi `ACTIVE` |
| Rotation | Tạo generation mới; role cũ `VALID UNTIL now+grace`; credential cũ `ROTATING` | Job |
| Dọn role cũ | Qua `openerp_control`: `pg_terminate_backend`; `DROP ROLE`; mapping `REVOKED` | Sau grace |
| Revoke | Qua `openerp_control`: `ALTER ROLE <role> VALID UNTIL 'now'`; terminate; mapping/credential `REVOKED`; secret delete | Audit |
| Revoke contract | `SET LOCAL ROLE openerp_meta` (owner view) + `REVOKE SELECT ON <contract_view> FROM <consumer_schema>_app`; `RESET ROLE`; qua `openerp_control` terminate connection consumer đang mở; row `plugin_cross_plugin_grant` `REVOKED`; audit `VIEW_REVOKE` | Không phụ thuộc generation |
| Expire | Job đánh `EXPIRED`; role `VALID UNTIL` | Không xóa audit |
| Backup role `pbk_*` | Cấp khi backup run; tạo `NOLOGIN`, member `<schema>_backup`; DBA settings → `LOGIN`; TTL/deadline; hết run → terminate + `DROP ROLE`; audit `BACKUP_ROLE_ISSUED`/`REVOKED` | Không login thường trực; không DML |
| Restore role `prs_*` | Cấp khi restore run và `RESTORING`; tạo `NOLOGIN`, member `<schema>_owner`; DBA settings → `LOGIN`; TTL ngắn; hết run → terminate + `DROP ROLE`; audit `RESTORE_ROLE_ISSUED`/`REVOKED` | Không member `openerp_migrator`; không dùng cho runtime |

**Lưu ý:** `VALID UNTIL` chỉ kiểm lúc login; connection đang mở vẫn dùng được. Core phải `pg_terminate_backend` khi revoke/rotate quá grace. View Core fail-closed ngay khi mapping revoked.
**S-13:** `VALID UNTIL` chỉ chặn qua scram/mật khẩu; local socket `trust` bỏ qua expiry. Production bắt buộc `scram-sha-256`/mTLS cho `pdb_*`/`pbk_*`/`prs_*`/`openerp_provisioner`, không `trust`; revoke/expire luôn `ALTER ROLE ... VALID UNTIL 'now'` + `pg_terminate_backend` + `DROP ROLE` sau grace; test network auth trong TP/TR.

## 13. Fail-closed test SQL

```sql
-- 1. Role attributes
SELECT rolsuper, rolbypassrls, rolcreatedb, rolcreaterole
FROM pg_roles WHERE rolname = current_user;
-- Kỳ vọng: f,f,f,f

-- 2. Không có CREATE trên schema/database/public
SELECT has_schema_privilege(current_user, 'tenant_<id8>_<plugin>', 'CREATE'); -- f
SELECT has_database_privilege(current_user, current_database(), 'CREATE'); -- f
SELECT has_schema_privilege(current_user, 'public', 'CREATE'); -- f

-- 3. GUC spoof không ảnh hưởng Core-read
SET LOCAL app.current_tenant_id = '<tenant_B_uuid>';
SELECT count(*) FROM core_read.user_scope_v; -- chỉ tenant A

-- 4. Không đọc bảng gốc Core
SELECT * FROM public.core_user_scope; -- permission denied

-- 5. Không đọc control plane
SELECT * FROM core_meta.plugin_db_role_binding; -- permission denied

-- 6. Không đọc schema tenant/plugin khác
SELECT * FROM tenant_<id8_B>_<plugin>.plg_attendance_records; -- permission denied
SELECT * FROM tenant_<id8_A>_<other_plugin>.api_employee_identity_v; -- permission denied nếu không grant

-- 7. Không DDL
CREATE TABLE tenant_<id8>_<plugin>.hack (id int); -- permission denied
ALTER TABLE tenant_<id8>_<plugin>.plg_attendance_records ADD COLUMN hack int; -- permission denied

-- 8. Không SET ROLE role khác
SET ROLE tenant_<id8_B>_reader; -- permission denied
SET SESSION AUTHORIZATION tenant_<id8_B>_reader; -- permission denied

-- 9. Sau revoke mapping
SELECT count(*) FROM core_read.user_scope_v; -- 0
```

**M-01/M-02 — log settings và DBA gate:**

```sql
-- Bằng pdb_* (sau khi login):
SHOW log_statement;               -- all  (KHÔNG phải 'ddl,mod')
SHOW log_parameter_max_length;    -- 0
SHOW log_min_duration_statement;  -- -1
SHOW search_path;                 -- tenant_<id8>_<plugin>, pg_catalog (không quote cả danh sách)
SELECT current_schemas(true);     -- gồm tenant_<id8>_<plugin>, pg_catalog

-- Bằng openerp_control (SUSET phải bị từ chối); pdb_* do control tạo để có admin option:
BEGIN;
SET LOCAL ROLE openerp_control;
ALTER ROLE pdb_<tenant8>_<pluginhash8>_<gen8> SET log_statement = 'all';
-- Kỳ vọng: ERROR permission denied to set parameter "log_statement"
ALTER ROLE pdb_<tenant8>_<pluginhash8>_<gen8> SET search_path = tenant_<id8>_<plugin>, pg_catalog;
-- Kỳ vọng: thành công (user-settable)
RESET ROLE;
COMMIT;

-- Role PENDING trước DBA settings:
-- psql -U pdb_... → FATAL: role ... is not permitted to log in
-- quá settings_deadline → role bị drop, audit LOG_SETTINGS_PENDING, không cấp descriptor
```

**M-03 — unqualified SQL cho pdb/pbk/prs:**

```sql
SHOW search_path;  -- <schema>, pg_catalog
SELECT count(*) FROM plg_employee_profiles;                    -- SELECT unqualified OK
INSERT INTO plg_employee_profiles (...) VALUES (...);          -- INSERT unqualified OK
-- pbk_*: SELECT unqualified OK; INSERT/UPDATE/DELETE/DDL denied
-- prs_*: DDL unqualified trong schema target OK; schema khác denied
```

**M-04 — audit sequence và append-only:**

```sql
INSERT INTO core_meta.plugin_db_audit (tenant_id, plugin_key, action, actor)
VALUES ('<tenant>', 'attendance', 'ISSUE', current_user)
RETURNING id;  -- phải trả id, không lỗi sequence
UPDATE core_meta.plugin_db_audit SET actor = 'x' WHERE id = 1;  -- permission denied
DELETE FROM core_meta.plugin_db_audit WHERE id = 1;              -- permission denied
```

**M-05 — provisioning identity:**

```sql
-- psql -U openerp_migrator -d <db> → FATAL: role ... is not permitted to log in
-- psql -U openerp_provisioner -d <db>:
BEGIN;
SET LOCAL ROLE openerp_migrator;
SET LOCAL ROLE tenant_<id8>_<plugin>_owner;
-- DDL migration chạy được; audit MIGRATION_ROLE_USED
RESET ROLE;
COMMIT;
-- Không có role/membership/settings → PLUGIN_DB_PROVISIONER_NOT_READY
```

- Test chạy bằng role direct thật, không superuser; assert `current_user = session_user = pdb_*`; các lệnh `SET LOCAL` phải nằm trong transaction.
- Test PgBouncer/connection reuse: 2 request liên tiếp tenant A/B; pool key tách; không lẫn; **nếu dùng PgBouncer** chỉ session pooling + `auth_query`, test `session_user`/GUC/`CONNECTION LIMIT`; chưa test = Blocked (S-03).
- Test `search_path`: `SHOW search_path` resolve 2 schema; không `public`; unqualified `SELECT/INSERT` cho `pdb_*`/`pbk_*`/`prs_*` (M-03).
- **S-02 residual `USAGE public`/`TEMP`:** `has_schema_privilege(current_user,'public','USAGE')` có thể `t` (từ PUBLIC) và `TEMP` `t`; persistent `CREATE`/bảng vẫn denied. Quyết định **chấp nhận residual** (không revoke `PUBLIC`/`TEMP` toàn cluster trong Sprint 21); TR ghi rõ; AC-S21-03/07 hiểu là không quyền public persistent.
- **S-05/S-06:** `SET LOCAL ROLE openerp_control`/`openerp_meta` chỉ trong service; audit `CONTROL_ROLE_USED`/`META_ROLE_USED`; alert; plugin role không `SET ROLE`; review membership; nếu revoke membership meta sau provisioning phải chạy lại bootstrap trước contract run.
- **S-09:** với `DEDICATED` DB, role `pdb_*` là cluster-wide; revoke `CONNECT` trên database không cần, test tenant A không kết nối/đọc DB tenant B.
- **S-10:** `openerp_platform` chỉ đọc qua policy tên; audit `PLATFORM_ACCESS`/metric; không cấp cho tenant runtime.
- Test contract view: consumer A không đọc contract view tenant B; producer base table denied.
- Test `openerp_meta` không login; `psql -U openerp_meta` fail. `openerp_control` cũng `NOLOGIN`; `openerp_app` không có `rolcreaterole`; chỉ `SET LOCAL ROLE openerp_control` trong transaction audit mới tạo role được; `RESET ROLE` trước commit.
- Test `openerp_control` không inherit DML plugin: `SELECT` từ `tenant_<id8>_<plugin>.<table>` khi `SET ROLE openerp_control` phải `permission denied`; `pg_auth_members.inherit_option = false` cho membership tới `<schema>_app`/reader; `pg_signal_backend` vẫn dùng được.
- Test contract grant ổn định: rotate consumer 3 generation, mỗi generation đọc được contract ngay không cần grant lại; revoke contract → generation cũ/mới đều mất quyền; cross-tenant trả 0/denied.
- Test platform: `openerp_platform` không `BYPASSRLS`; đọc được row qua policy tên; không đọc `plugin_db_secret`; không `SET ROLE` sang role tenant.
- Test preflight contract: thiếu consumer role/cột nguồn/membership `SET TRUE` → transaction fail `PLUGIN_DB_CONTRACT_PREFLIGHT_FAILED`, không tạo view/grant dở dang.
- Test policy global/tenant: insert hai default toàn cục (`tenant_id NULL, plugin_key NULL`) → unique fail; hai default cùng plugin → unique fail; hai default cùng tenant (`tenant_id NOT NULL, plugin_key NULL`) → unique fail; một default mỗi loại OK.
- **Q13 backup role:** `pbk_*` `SELECT` được bảng; `INSERT/UPDATE/DELETE`/`CREATE/ALTER/DROP` `permission denied`; role hết `VALID UNTIL` không login; `DROP ROLE` sau run.
- **Q13 restore role:** `prs_*` DDL được trong schema target; schema khác `permission denied`; không `SET ROLE openerp_migrator`; `rolsuper/rolbypassrls/rolcreatedb/rolcreaterole=false`; hết run role bị drop.
- **Q13/M-07 backup proof gate:**
  ```sql
  -- Không có attestation/token
  SELECT core_meta.op_assert_backup_proof('<tenant>', 'attendance', 'tenant_<id8>_attendance', 'MIGRATION_DESTRUCTIVE', NULL);
  -- Kỳ vọng: PLUGIN_DB_BACKUP_PROOF_TOKEN_REQUIRED
  -- Token sai/không tồn tại
  SELECT core_meta.op_assert_backup_proof(..., 'not-a-real-token');
  -- Kỳ vọng: PLUGIN_DB_BACKUP_PROOF_TOKEN_REQUIRED
  -- Token hết hạn: set expires_at = now() - interval '1 minute' → _TOKEN_EXPIRED
  -- Token đã dùng: gọi lại sau DDL commit → _TOKEN_CONSUMED
  -- Token sai tenant/plugin/schema/operation → _TOKEN_MISMATCH
  -- Backup stale: issue token với taken_at cũ → verifier _STALE (không phát token)
  -- Schema đổi sau token: ALTER TABLE ... ADD COLUMN → gate _MISMATCH
  -- Metadata backup đổi sau token: update artifact_sha256='deadbeef' → _CHECKSUM_MISMATCH
  -- Key revoke sau token: update plugin_db_backup_key.status='REVOKED' → _UNVERIFIABLE
  -- Fake checksum/key/location + row VERIFIED giả: verifier HEAD/key fail → không token; gate _TOKEN_REQUIRED
  ```
  - Sau mỗi denial, kiểm `core_meta.plugin_db_audit` có row `BACKUP_PROOF_DENIED` (ghi bằng transaction riêng) hoặc `BACKUP_PROOF_TOKEN_REJECTED`.
- **M-07 valid path:** tạo artifact thật đúng checksum/size; verifier HEAD + `key_id ACTIVE` → `op_issue_backup_proof_attestation` trả attestation; gate với token → trả `backup_id`; DDL commit; token consumed; audit `BACKUP_PROOF_ATTESTED`/`BACKUP_PROOF_CHECK`.
- **M-06 restore drill:**
  ```bash
  # Pre-provision: database drill + schema owner + CONNECT cho prs; prs KHÔNG có CREATE database.
  # Drill: schema rỗng, không --clean.
  pg_restore -U prs_... -d drill_db --role=tenant_<id8>_<plugin>_owner \
    --no-owner --no-privileges --schema=tenant_<id8>_<plugin> -j 1 artifact.dump
  # Kỳ vọng: exit 0; 4 row; object owner <schema>_owner; production fingerprint before = after; drop drill DB.
  # Production: Core drop api_*_v trước; schema đã tồn tại, object owner <schema>_owner.
  pg_restore -U prs_... -d tenant_db --role=tenant_<id8>_<plugin>_owner \
    --no-owner --no-privileges --schema=tenant_<id8>_<plugin> --clean --if-exists -j 1 artifact.dump
  # Kỳ vọng: exit 0; không drop/create schema; object trong schema thay thế; 4 row; view reprovision + regrant.
  # Negative: --clean KHÔNG --schema hoặc --no-owner KHÔNG --role → runbook/preflight từ chối; không chạy production.
  ```
- **S-13 network auth:** `VALID UNTIL` quá khứ qua scram → login fail; local socket `trust` không được dùng cho role plugin/provisioner trong production; revoke/expire phải terminate + drop.
- **S-15 provisioner search_path:** `SHOW search_path` = `pg_catalog`; không `"$user", public`.
- **S-17 audit placement:** DDL fail cố ý → `MIGRATION_ROLE_USED` `FAILED` vẫn còn; ghi audit khi đang `<schema>_owner` → `permission denied` (thiết kế không làm vậy).
- **S-18 retention:** Core từ chối `retention_until < taken_at + retention_days` (`PLUGIN_DB_BACKUP_RETENTION_INVALID`); DB CHECK `retention_until > taken_at` là backstop; test cả hai.
- **S-19 log:** grep log sink `password=`, `:password@`, private key, PII mẫu; retention/redaction cấu hình; ghi residual trong TR.
- **S-20 platform access:** platform API đọc db-health/backups → audit `PLATFORM_ACCESS` + metric; platform không có quyền attestation/key/secret.
- **S-21 pg_dump pattern:** `pg_dump --version` = 16.x; `pg_restore --list` không có `api_*_v`; tool version ghi TR.
- **Q13 backup metadata:** plugin role `INSERT/UPDATE/DELETE` trên `plugin_db_backup`/`plugin_db_restore_run`/`plugin_db_health`/`plugin_db_backup_key`/`plugin_db_backup_attestation` → `permission denied`; chỉ Core control plane/verifier ghi; plugin không `EXECUTE` hàm phát attestation/gate.
- **Q13 restore drill:** drill vào database drill pre-provisioned/riêng; schema do `<schema>_owner` sở hữu; `prs_*` không tạo schema/DB; lệnh `--role=<schema>_owner --schema` không `--clean`; object restore owner `<schema>_owner`; production fingerprint không đổi; drill DB bị drop; `DROP ROLE prs_*` rc=0; `restore_test_status='PASS'`; audit.
- **Q13 health:** report tenant A không ghi đè tenant B; report stale → aggregate `UNKNOWN`; plugin DB down không làm `openerp_app`/Core readiness fail.

### 13.1. Ma trận Q13/Q14 (backup proof gate, role backup/restore, health, restore drill)

| ID | Test | Điều kiện PASS | AC |
| :--- | :--- | :--- | :--- |
| Q13-01 | Backup run `pbk_*` member `<schema>_backup`; `pg_dump` schema | Artifact + manifest; checksum; `VERIFIED`; audit | AC-S21-14 |
| Q13-02 | `pbk_*` least privilege | SELECT/`pg_dump` OK; DML/DDL denied; TTL hết không login; drop sau run | AC-S21-14 |
| Q13-03 | `prs_*` least privilege/scope | DDL chỉ schema target; schema khác denied; không `SET ROLE` migrator/control/reader; `CONNECTION LIMIT 1`; drop sau run | AC-S21-14 |
| Q13-04 | `<schema>_owner` | Owner đúng schema/bảng/sequence/function; `NOLOGIN`; chỉ migrator/prs membership; schema khác denied | AC-S21-05/06/14 |
| Q13-05 | Proof gate thiếu backup | `PLUGIN_DB_BACKUP_PROOF_REQUIRED`; không DDL; audit denial | AC-S21-06/07/14 |
| Q13-06 | Proof stale | `_STALE`; không DDL; audit | AC-S21-14 |
| Q13-07 | Fingerprint mismatch | `_MISMATCH`; không DDL | AC-S21-14 |
| Q13-08 | Checksum/key/artifact unverifiable | Verifier HEAD/key fail → không token; gate `_TOKEN_REQUIRED`/`_CHECKSUM_MISMATCH`/`_UNVERIFIABLE`; không DDL | AC-S21-14 |
| Q13-09 | Retention expired | `_EXPIRED`; không DDL | AC-S21-14 |
| Q13-10 | Proof hợp lệ | Attestation/token hợp lệ; gate pass; audit `BACKUP_PROOF_ATTESTED`/`BACKUP_PROOF_CHECK`; schema history đúng | AC-S21-06/14 |
| Q13-11 | Restore drill (M-06) | Drill DB/schema pre-provisioned; `prs_*` không tạo schema/DB; `pg_restore --role=<owner> --schema` không `--clean`; 4 row; object owner `<schema>_owner`; production fingerprint không đổi; drill DB drop; `DROP ROLE prs_*` rc=0; `restore_test_status=PASS` | AC-S21-14/17 |
| Q13-12 | Production restore fail | `RESTORING`/`DEGRADED`; không `ACTIVE`; backup giữ; Core UP | AC-S21-11/14 |
| Q13-13 | Health aggregate | Tươi → `UP`; stale/thiếu → `UNKNOWN`/`DEGRADED`; alert | AC-S21-11/14 |
| Q13-14 | Health tenant spoof | Tenant A không ghi đè B; 403/không upsert | AC-S21-02/11/14 |
| Q13-15 | Restore source invalid/expired | `PLUGIN_DB_RESTORE_SOURCE_INVALID`/`_EXPIRED`; không role/key | AC-S21-14 |
| Q13-16 | Audit metadata | Có tenant/plugin/backup/run/trace; không dump/secret/PII; append-only | AC-S21-12/14 |
| M06-01 | Drill pre-provisioned, `prs_*` không CREATE DB/schema | `has_database_privilege(prs, db,'CREATE')=f`; DB/schema owner đúng; `pg_has_role(prs, owner,'SET')=t`; `pg_restore --role=<owner> --schema` không `--clean` exit 0; 4 row; object table/sequence/index owner `<schema>_owner` | AC-S21-14 |
| M06-02 | Thiếu drill DB/schema/owner/membership/connect | Catalog DB tồn tại trước rồi mới `has_database_privilege`; `PLUGIN_DB_RESTORE_DRILL_UNAVAILABLE`/`_SCHEMA_NOT_READY`/`_OWNER_NOT_MIGRATED`/`_ROLE_UNAVAILABLE`; không cấp `prs_*`/key; không restore | AC-S21-14 |
| M06-03 | Production restore có contract view | Core drop `api_*_v` trước; `pg_restore --role=<owner> --schema --clean --if-exists` exit 0; schema OID không đổi; 4 row; object owner `<schema>_owner`; view reprovision owner `openerp_meta`, 4 row | AC-S21-14 |
| M06-04 | Cấm `--clean` thiếu `--schema` / `--no-owner` thiếu `--role` | Runbook/preflight từ chối; không chạy trên production; `--clean` thiếu `--schema` tái hiện `permission denied for database`; thiếu `--role` tái hiện object owner `prs_*`/`DROP ROLE` fail | AC-S21-14 |
| M06-05 | Drill cleanup | Drill DB drop; `prs_*` `REVOKE ALL ON DATABASE` rồi `DROP ROLE` rc=0; production fingerprint before=after; audit `RESTORE_DRILL_*` | AC-S21-14/17 |
| M06-06 | Preflight quyền/owner/PUBLIC | `REVOKE CREATE, CONNECT ON DATABASE ... FROM PUBLIC`; `prs` login không CONNECT fail; `prs` `CREATE SCHEMA`/`CREATE DATABASE` fail; schema + mọi object nghiệp vụ owner `<schema>_owner`; legacy owner `r:plg_legacy_table=s21a06_legacy` → `_OWNER_NOT_MIGRATED`; contract view khác `openerp_meta` → `_SCHEMA_NOT_READY` | AC-S21-14 |
| M06-07 | Post-restore ACL/contract view | `--no-privileges` làm mất grant; actual `meta_select_before_regrant=f`, `meta_query_before_regrant_rc=1` (permission denied table), `app_select_before_regrant=f`; Core re-grant `openerp_meta` source SELECT, `<schema>_app` DML + sequence; reprovision view + consumer grant `rc=0`; verify `meta_view_rows=4`, `app_table_rows=4`, `app_view_rows=4`, `app_can_select/insert/update/delete=t`; thiếu → `_VERIFY_FAILED`/`DEGRADED` | AC-S21-14 |
| M07-01 | Fake row checksum/key/location | Verifier HEAD/key fail; không attestation; gate `_TOKEN_REQUIRED`; DDL blocked | AC-S21-14 |
| M07-02 | Token expired | `_TOKEN_EXPIRED`; DDL blocked | AC-S21-14 |
| M07-03 | Token reused | `_TOKEN_CONSUMED`; DDL blocked | AC-S21-14 |
| M07-04 | Token sai tenant/plugin/schema/operation | `_TOKEN_MISMATCH`; DDL blocked | AC-S21-14 |
| M07-05 | Metadata backup đổi sau token | `_CHECKSUM_MISMATCH`; DDL blocked | AC-S21-14 |
| M07-06 | Key revoke sau token | `_UNVERIFIABLE`; DDL blocked | AC-S21-14 |
| M07-07 | Fingerprint đổi sau token | `_MISMATCH`; DDL blocked | AC-S21-14 |
| M07-08 | Plugin role không đọc/ghi attestation/key/gate | `permission denied`; không tự phát token | AC-S21-03/14 |
| M07-09 | Artifact xóa trong TTL sau HEAD | Residual ≤300s; verifier lần sau fail; storage immutable/delete-deny; ghi TR | AC-S21-14 |
| M07-10 | Valid artifact → attestation → gate | `BACKUP_PROOF_ATTESTED`, gate pass, token consumed, DDL commit | AC-S21-06/14 |
| S-11 | PgBouncer `session` + `auth_query` (`6432`) | Thiết kế đã chốt `pool_mode=session` + `auth_user=pgbouncer_auth` + `auth_query` (§5.3); QA chạy test qua cổng `6432`: `session_user=pdb_*`, `op_plugin_tenant()`, role GUC, `CONNECTION LIMIT`, cô lập cross-tenant connection reuse. | AC-S21-02 |
| S-12/S-20 | API/platform runtime & `PLATFORM_ACCESS` | QA bước 08 test issue/revoke/rotate/no-store/error envelope + 3 list success codes + `404 PLUGIN_NOT_FOUND` + `SUPER_ADMIN`/`SUPPORT_ENGINEER` guard + `PLATFORM_ACCESS`/`MODE_CHANGE` audit & metric. | AC-S21-01/12/17 |
| S-13 | Network auth | Scram/mTLS cho role động/provisioner; `VALID UNTIL` + terminate/drop; local trust không dùng production | AC-S21-05 |
| S-14 | Hạ tầng 100% (`DEDICATED`/replica/MinIO/Vault/Kafka/9 plugin/E2E) | Thiết kế đã chốt tại `DES-ARCH` 0.12; QA chạy đủ `T21-08` (S-30), `T21-11` (3 container), `T21-15` (M-12 B), MinIO/Vault/`postgres-replica` (`5433`)/`DEDICATED` trong `TR-S21-001`. | AC-S21-10/13/14/17 |
| S-15 | Provisioner `search_path` | `SHOW search_path`=`pg_catalog`; không `public`/`"$user"` | AC-S21-06 |
| S-16 | Version/hash history | 0.8 có history M-06/M-07/S-23/S-24/S-25/S-26 + evidence runtime; reviewer đọc 0.8, không PASS theo hash 0.5/0.6/0.7 | — |
| S-17 | Audit placement | `MIGRATION_ROLE_USED` ghi bằng migrator/app transaction riêng; owner không ghi audit; DDL fail vẫn có audit FAILED | AC-S21-12 |
| S-18 | Retention enforce | Core từ chối retention sai; DB CHECK backstop; test | AC-S21-14 |
| S-19 | Log scan/retention | Grep log/TR; retention/redaction; residual literal/PII ghi rõ | AC-S21-12/17 |
| S-20 | Platform access audit | `PLATFORM_ACCESS` + metric; không platform grant tenant/attestation/key/secret | AC-S21-03/12 |
| S-21 | pg_dump tool/pattern | Tool 16.x; TOC không `api_*_v`; version ghi TR | AC-S21-14 |
| S-22 | Docs secret | 0.7 không secret thật; REV 1.0 dev credential historical/không dùng; rotate/redact riêng | AC-S21-15 |
| S-23 | Verifier audit sequence/RLS | `openerp_verifier` có `USAGE, SELECT` sequence `plugin_db_audit_id_seq` + policy audit INSERT/SELECT; thiếu sequence → `permission denied for sequence`; thiếu policy → RLS violation; đủ cả hai → `INSERT ... RETURNING id` action `VERIFIER_ROLE_USED` rc=0; `UPDATE/DELETE` denied; app/migrator insert rc=0 | AC-S21-12/14 |
| S-24 | Preflight DB thiếu | Catalog `pg_database` trước `has_database_privilege`; DB thiếu → `PLUGIN_DB_RESTORE_DRILL_UNAVAILABLE` không cấp role/key; nếu gọi `has_database_privilege`, SQLSTATE `3D000` (không trả `f`) phải được catch; actual PG16.16 `S24_MISSING_DB_SQLSTATE=3D000` | AC-S21-14 |
| S-26 | Audit action contract-view / `varchar(64)` | CHECK + enum có 3 action `RESTORE_CONTRACT_VIEW_*`; `action` type `varchar(64)`; migration idempotent chạy 2 lần rc=0; insert 3 action rc=0, `_REPROVISION_SKIPPED` 41 ký tự thành công; action lạ vẫn vi phạm CHECK; `UPDATE/DELETE` denied; app/migrator/verifier insert rc=0; actual PG16.16 tại `evidence_0_8/01_s26_audit_action.log` | AC-S21-12/14 |

**Q14 evidence map:** M-01…M-05 Fixed + **M-06/M-07 + S-11…S-26** + Q13-01…16 + cross-tenant/plugin + DDL denial + credential leak chạy trên PostgreSQL/Redis thật; mỗi mục ghi test id/role/câu lệnh/kết quả vào **một** `TR-S21-001` canonical, ảnh nhúng trong TR. Không tách ảnh/không TR thứ hai. Đây là thiết kế kiểm chứng, chưa phải bằng chứng hiện tại; reviewer 0.8 chỉ re-check thiết kế/runtime proof, không thay QA sign-off.

**TASK-621 — form response async entity-write + settlement uniqueness:**

| Mã | Kịch bản | Kỳ vọng |
| :--- | :--- | :--- |
| V-DB-621-01 | Apply migration `V1.1.0` hai lần | Lần hai rc=0; constraint/column/index tồn tại một lần; `plugin_schema_history` ghi đúng version/checksum |
| V-DB-621-02 | Insert `entity_write_status='PENDING'`/`'UNKNOWN'` | PENDING OK; UNKNOWN vi phạm CHECK `23514` |
| V-DB-621-03 | Update status điều kiện `PENDING` lần 1/lần 2 | Lần 1 affected=1; lần 2 affected=0; tenant khác affected=0 |
| V-DB-621-04 | Hai settlement cùng `aggregate_id` (`applied` + `failed`) | Row thứ hai vi phạm unique partial index `23505`; service reload settlement: cùng loại → 200 `_DUPLICATE`, khác loại → 409 `_ALREADY_SETTLED`; không ghi đè/không 500 |
| V-DB-621-05 | Down migration khi còn PENDING | PENDING chuyển FAILED `MIGRATION_ROLLBACK`; CHECK cũ khôi phục; column/index drop; rc=0 |
| V-DB-621-06 | Tenant A/B | Không đọc/ghi row tenant khác; status API chỉ thấy tenant JWT |
| V-DB-621-07 | Target inbox duplicate | Cùng `event_id` insert lần 2 → 0 row/không ghi nghiệp vụ; trả aggregate cũ; tenant A/B tách biệt; unique `(tenant_id, idempotency_key)` |

SQL chi tiết tại §10.5/§10.6; chạy trên PostgreSQL 16.16 thật, không H2. Migration plugin chạy qua `PluginMigrationExecutor` với chuỗi role thật; evidence nhúng `TR-S21-001`. Kiểm chứng `TASK-627` (`V-DB-627-01..06`) xem tại §7.7.

## 14. Audit/log cấu hình

| Cấu hình | Giá trị | Người set | Mục đích |
| :--- | :--- | :--- | :--- |
| `log_statement` — `pdb_*` | `all` (hợp lệ; **không** `ddl,mod`) | DBA/superuser (bootstrap + settings job) | Audit DDL/DML/SELECT (gồm Core-read); residual literal/PII. |
| `log_statement` — `pbk_*`/`prs_*` | `all` | DBA/superuser (job theo run) | Audit backup/restore trong cửa sổ ngắn. |
| `log_statement` — `openerp_provisioner` | `ddl` | DBA/superuser (bootstrap) | Audit DDL migration/provisioning. |
| `log_statement` — `openerp_control`/`openerp_migrator`/`openerp_meta`/`openerp_verifier` | N/A — `NOLOGIN`; role setting không áp dụng khi `SET ROLE` từ `session_user` khác | — | Audit thao tác ở application layer (`CONTROL_ROLE_USED`/`MIGRATION_ROLE_USED`/`META_ROLE_USED`/`VERIFIER_ROLE_USED`). |
| `log_parameter_max_length` | `0` | DBA/superuser | Không log bind values (secret/PII); **không** che literal SQL. |
| `log_min_duration_statement` | `-1` | DBA/superuser | Không log trùng theo duration; `log_statement` đã bao phủ. |
| `log_line_prefix` | `%m [%p] %q%u@%d/%a ` | DBA/ops | Có user/db/application_name. |
| `log_connections`/`log_disconnections` | `on` | DBA/ops | Audit kết nối. |
| `application_name` | `openerp:<tenant8>:<plugin>:<trace>` | control-plane (`ALTER ROLE`, user-settable) | Truy vết. |
| `pgaudit` | Tùy chọn: `pgaudit.log='read,write,ddl,role'` | DBA/superuser | Audit có cấu trúc; `write` (không phải `mod`) cho DML. |
| Retention/redaction | Theo ops: rotate/archive, che log sink, giới hạn quyền đọc | DBA/ops | Giảm residual PII (S-07). |

- **M-01:** `log_statement` chỉ nhận `none|ddl|mod|all`; **không** dùng `'ddl,mod'` ở bất kỳ role nào. `pgaudit.log` là tham số khác; lớp DML của pgaudit là `write`, không phải `mod`.
- **M-02:** các GUC trên là **SUSET**; `openerp_control` không set được (test `permission denied`). DBA settings job áp cho role động sau khi tạo `NOLOGIN`; control-plane chỉ `LOGIN` sau `settings_status='APPLIED'`; quá deadline fail-closed.
- `core_meta.plugin_db_audit` cho control plane; `plugin_migration_run` cho migration; audit backup/restore/health/proof dùng action tương ứng (`BACKUP_PROOF_ATTESTED`, `BACKUP_PROOF_CHECK`, `BACKUP_PROOF_DENIED`, `BACKUP_PROOF_TOKEN_REJECTED`, `VERIFIER_ROLE_USED`, `RESTORE_CONTRACT_VIEW_DROP`, `RESTORE_CONTRACT_VIEW_REPROVISION`, `RESTORE_CONTRACT_VIEW_REPROVISION_SKIPPED`, `PLATFORM_ACCESS`), `detail` chỉ backup_id/attestation_id/run_id/status/fingerprint/error_code, **không** token/secret/dump/PII.
- **S-17:** `MIGRATION_ROLE_USED`/`META_ROLE_USED`/`VERIFIER_ROLE_USED` ghi bằng role có `INSERT` audit (`openerp_migrator`/`openerp_app`/`openerp_verifier`) trong transaction riêng **trước/sau** `SET LOCAL ROLE <schema>_owner`; không ghi khi đang owner (mục 7.6).
- **S-23 (0.7):** vì `openerp_verifier` ghi `VERIFIER_ROLE_USED` trực tiếp, role này phải có `USAGE, SELECT` sequence `plugin_db_audit_id_seq` (mục 5.5) **và** policy audit INSERT/SELECT (mục 8); grant sequence chỉ cho app/migrator là thiếu. Actual PG16.16 tại `evidence_0_7/01_s23_s24_runtime.log`: trước grant `permission denied for sequence`, sau grant thiếu policy `new row violates row-level security policy`, đủ cả hai `INSERT ... RETURNING id` rc=0; `UPDATE/DELETE` denied; app/migrator không ảnh hưởng.
- **S-26 (0.8):** audit action contract view là first-class; không map sang action khác và không lạm dụng `detail.error_code`. `detail.error_code` chỉ là mã lỗi gốc khi `_REPROVISION_SKIPPED`/fail; giá trị này **không** thay `action` khi truy vấn audit. Actual PG16.16 tại `evidence_0_8/01_s26_audit_action.log`: 3 action insert rc=0, `_REPROVISION_SKIPPED` 41 ký tự thành công, action lạ vẫn bị CHECK, `UPDATE/DELETE` denied.
- Không log password/secret; test grep log/image/docs.
- Denial audit (`BACKUP_PROOF_DENIED`/`BACKUP_PROOF_TOKEN_REJECTED`) phải ghi bằng transaction riêng vì exception rollback transaction DDL; test kiểm tồn tại sau denial.
- **Residual PII/literal (D07/S-07/S-19):** `log_statement='all'` ghi cả câu SQL chứa literal (không chỉ bind parameter), nên có thể lộ PII dù `log_parameter_max_length=0`. Bắt buộc parameterized SQL/allowlist identifier; che/mã hóa log sink; giới hạn retention và quyền đọc log; QA grep log/`TR-S21-001`; ghi residual. `pgaudit` vẫn optional; nếu có dùng `read,write,ddl,role`. Không tuyên bố "không log PII".
- **S-22:** không đưa secret thật vào docs/log/ảnh; chuỗi credential dev trong REV 1.0 body là historical/không dùng; PM/owner rotate/redact riêng.
- Leak job quét mẫu; revoke + alert.

## 15. Hiệu năng và index

| Đối tượng | Index | Ghi chú |
| :--- | :--- | :--- |
| `core_user_scope` | PK `(tenant_id, user_id)` | View filter tenant; index sẵn. |
| `core_user_manager_edge` | PK `(tenant_id, manager, subordinate)`; index subordinate | View filter tenant. |
| `core_department_closure` | PK `(tenant_id, ancestor, descendant)`; index descendant | View filter tenant. |
| `plugin_db_credential` | `(tenant, plugin, status)`, `expires_at` | Job rotation/revoke. |
| `plugin_db_role_binding` | PK role_name; `(tenant, plugin, status)` | `op_plugin_tenant()` lookup. |
| `plugin_db_audit` | `(tenant, plugin, created_at)`, BRIN | Audit query/retention. |
| `plugin_migration_run` | `(tenant, plugin, started_at)`, unique success | Ops. |
| `plugin_db_backup` | `(tenant, plugin, taken_at DESC)`, partial proof, `retention_until` | Backup proof/retention. |
| `plugin_db_restore_run` | `(backup_id, requested_at)`, `(tenant, plugin, requested_at)` | Restore/drill history. |
| `plugin_db_health` | PK `(tenant, plugin)`, `stale_after` | Aggregate/staleness. |
| `plugin_db_backup_key` | `(tenant, plugin, status)` | Verifier key lookup. |
| `plugin_db_backup_attestation` | `token_hash` unique, `(expires_at) WHERE consumed_at IS NULL`, `(backup_id, issued_at)` | Gate token lookup/cleanup. |
| Contract view | Index bảng nguồn `(tenant_id, <business_key>)` | View filter; `security_barrier` có thể giảm pushdown; đo. |

- `op_plugin_tenant()` là `STABLE`, được gọi một lần/transaction? PostgreSQL có thể cache; đo.
- `security_barrier` có thể ảnh hưởng plan; test `EXPLAIN` trước/sau.
- Pool per tenant làm tăng connection; `CONNECTION LIMIT` + quota.

## 16. Câu hỏi mở

1. Có bật trigger `enforce_tenant_column` toàn bộ không? Đề xuất bật direct-mode; đo overhead.
2. Có cần `pgaudit` bắt buộc? Đề xuất không; dùng `log_statement='all'` (giá trị hợp lệ) + DBA settings job. Nếu có pgaudit, dùng `pgaudit.log='read,write,ddl,role'`; không dùng `mod` cho `pgaudit.log`.
3. Số migration Core cuối cùng sau Sprint 20 merge; baseline `V10.3.3`.
4. Dedicated DB: backup/restore/drill/view provisioning runbook; Q13 áp dụng cùng contract, nhưng drill DB và storage phải cấu hình riêng.
5. Key custody: Core secret store nội bộ hay KMS ngoài? Đề xuất `SecretStore` SPI + KMS; deployment guide chốt.
6. Drill DB: **M-06 chốt** — DBA/ops pre-provision (hoặc Core owner có `CREATEDB` tạo trước khi cấp `prs_*`); `prs_*` không tạo schema/DB; thiếu → fail-closed. Không còn tuỳ chọn "Core tự tạo bằng `prs_*`".
7. Proof max age/retention/drill interval cuối cùng do PM/QA chốt trong `TP-S21-001`; giá trị trong DES là mặc định đề xuất, không phải SLA. **M-07** proof token TTL mặc định 300s (min 60/max 900); PM/QA có thể giảm nhưng không tăng quá 900s nếu chưa có quyết định mới.
8. Test SQL cần chạy bằng role thật, không superuser; kết quả/ảnh nhúng `TR-S21-001` (Q14).
9. DBA settings job do DBA/ops sở hữu hay platform deployment chạy? Đề xuất DBA/ops sở hữu superuser credential; Core chỉ đọc `settings_status`; deployment guide chốt. Không dùng `GRANT SET ON PARAMETER` cho `openerp_control` trong Sprint 21.

## 17. Reopen amendment 2026-12-14 — Entity/Repository, multitenancy, fail-closed

Nguồn: [ADR-S21-004](../../05_solutions/10_ADR-S21-004_rework_entity_repository_and_protocol.md) 1.0; [CONF-S21-001](../../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) 1.4 AC-S21-08/10/13/18/19/20. Các mục 3–16 giữ nguyên bảng/cột/role/view/RLS/backup; mục này bổ sung lớp ánh xạ và quy tắc định tuyến mới.

### 17.1. Typed entity + repository schema mapping cho 9 plugin

| Hạng mục | Thiết kế | Kiểm chứng |
| :--- | :--- | :--- |
| Entity class | Mỗi plugin: package `...<plugin>.entity`, `@Entity`/`PanacheEntityBase`; field ánh xạ cột **trong schema `tenant_<id8>_<plugin>` của chính plugin**; khóa chính/quan hệ FK nằm trong schema; không cross-schema FK | Compile PASS; `grep @Entity` plugin > 0 (hiện 0) |
| Repository | `PanacheRepositoryBase<Entity, ID>` (hoặc Repository JPA); mỗi thao tác DML là method có chữ ký typed; phân trang bằng `PanacheQuery<T>.page()/range()`; không SQL/table/column string | `grep PluginSqlQuery/SqlBuilder/queryPage(string) = 0` |
| Tenant+plugin resolution | **Cơ chế mới (F-03):** `TenantSchemaResolver` do **Core** cung cấp nhận `(tenant, plugin_key)` từ **request đã xác thực** (JWT/mTLS claim, không từ body/header), trả schema `tenant_<id8>_<plugin>`; connection provider do Core set `SET LOCAL search_path = "<schema>", pg_catalog` trong transaction trước khi Hibernate lấy connection. Repository **không** tự set `search_path`/GUC | Interleave 2 tenant; `TenantJpaContext` request-scoped; PoC schema-resolution PASS |
| Entity Registry | Mỗi entity đăng ký `plugin_key`, `entity_name`, field/column allowlist, `schema_pattern`, migration version/checksum; Core verify khi provisioning/migration | Registry dump vs entity class |
| Migration | DDL **chỉ** qua migration do Core quản (`V11.0.x` reserve `.5+` cho entity change), checksum/advisory lock/một writer; thay schema bằng `DROP VIEW + CREATE VIEW` cho `api_*_v` giữ nguyên; backup proof gate Q13 trước `DROP`/`ALTER`/gỡ plugin | Restore drill + proof gate audit |

**Không** tạo bảng/cột mới ngoài mapping entity; **không** dùng entity để đọc bảng plugin khác (đọc cross-plugin đi contract view DB-level hoặc gRPC typed server của plugin chủ sở hữu).

#### 17.1.1. Cơ chế phân giải schema theo `(tenant, plugin)` — thiết kế implementable (F-03)

**Thực tế nguồn đã spot-check read-only:** `HibernateTenantResolver.resolveTenantId()` (`src/backend/.../core/tenancy/HibernateTenantResolver.java:26-29`) trả `UUID.toString()` của tenant (hoặc sentinel `__shared__`); `HibernateTenantConnectionResolver.resolve()` (`.../HibernateTenantConnectionResolver.java:30-46`) → `TenantDatabaseRoutingService.openConnection(tenantIdentifier)` (`.../TenantDatabaseRoutingService.java:56-85`) chọn **database** shared/dedicated theo UUID và chỉ set GUC `app.current_tenant_id` (`core/security/TenantGucSupport.java:49-56`), **không** set `search_path` schema plugin; `TenantJpaContext` là `ThreadLocal<UUID>` + CDI request context; config `quarkus.hibernate-orm.multitenant=DATABASE` chỉ có ở backend (`application.properties:49-50`, profile `dedicated-jpa`); **9 plugin có 0 cấu hình Hibernate/multitenant và 0 `@Entity`** (`plugins/<9>/src/main/resources/application.properties` chỉ có `plugin.data.mode`, `plugin.core.internal-url`, gateway URL...). Vì vậy không thể dùng lại nguyên resolver HIỆN CÓ cho `tenant_<id8>_<plugin>`.

**Cơ chế chọn (một trong hai, Developer chốt qua PoC; cả hai đều do Core set schema, plugin không tự set):**

| Phương án | Cơ chế | Bước cấu hình cho 9 plugin | Ưu/nhược |
| :--- | :--- | :--- | :--- |
| **A (khuyến nghị): persistence unit riêng + `TenantSchemaConnectionProvider`** | Mỗi plugin có **named persistence unit** `pu-<plugin>` (`quarkus.hibernate-orm."pu-<plugin>".datasource=<plugin-ds>`), dùng chung datasource do Core cấp. `TenantSchemaConnectionProvider` (Core SDK, implement `ConnectionProvider`) nhận `tenant` từ `TenantRequestContext` + `plugin_key` từ cấu hình PU, tính `schema = tenant_<id8>_<plugin>` qua `TenantSchemaResolver` (Core verify tồn tại/ACTIVE trong registry), rồi `SET LOCAL search_path = "<schema>", pg_catalog` **trong JTA transaction** trước khi trả connection; đóng/đảo chiều trong `finally`. | (1) thêm `@Entity`/`@PanacheEntityBase` + `PanacheRepositoryBase` vào `...<plugin>.entity`/`.repository`; (2) add dependency `plugin-sdk` (chứa `TenantSchemaConnectionProvider`); (3) khai báo `quarkus.hibernate-orm."pu-<plugin>"...` + `@PersistenceUnit("pu-<plugin>")` trên repository; (4) đăng ký entity vào Entity Registry (`plugin_key`, `schema_pattern`); (5) migration `V11.0.5+` tạo mapping; (6) bật `plugin.data.mode=DIRECT` sau PoC | Tách biệt schema rõ, không đụng resolver backend DATABASE; cần cấu hình 9 PU |
| B (dự phòng): mở rộng multitenancy Hibernate thành `(tenant,plugin)` identifier | `HibernateTenantResolver` trả composite `<tenant>|<plugin>`; connection resolver parse composite và set `search_path` tương tự A | Như A nhưng dùng resolver mở rộng thay PU riêng | Ít PU hơn nhưng đụng vào resolver dùng chung của backend (rủi ro regression ADR-S19-005) |

**Bất biến chống reintroduce chuỗi bảng/cột:** `search_path` là **identifier do Core tính từ registry đã xác thực**, không phải chuỗi do plugin/manifest/input điều khiển; Core validate `schema` khớp regex `^tenant_[0-9a-f]{8}_[a-z0-9-]+$` và tồn tại/ACTIVE trong registry, sai → fail-closed (không nối chuỗi từ request). Entity field/cột ánh xạ compile-time (`@Column(name=...)` cố định trong class, không phải manifest string); query động dùng named/Criteria, cấm nối input (ADR-S21-004 §3.1). Role `<schema>_app` vẫn `NOSUPERUSER NOCREATEROLE`, `SET LOCAL ROLE` do Core, RLS/`session_user` cho view giữ nguyên. **Không** dùng `op_plugin_tenant()` GUC làm ranh giới schema (chỉ lọc view).

**Điều kiện tuyên bố khả thi:** D-01/AC-S21-19 chỉ `PASS` khi PoC chạy trên **PostgreSQL thật**: 2 plugin + 2 tenant xen kẽ, mỗi repository trỏ đúng `tenant_<id8>_<plugin>`, cross-tenant/DDL denial (V-S21-78/80). Trước đó ghi **Blocked**; không tuyên bố "entity/repository đã khả thi".

#### 17.1.2. Quyết định khả thi Hướng A — artifact SPI, POM và 6 bước kích hoạt (bản 0.15)

Nguồn: [HANDOFF-S21-054](../../05_solutions/14_HANDOFF-S21-054_architect_entity_feasibility.md) 1.0; [HANDOFF-S21-050](../../07_items/00_HANDOFF-S21-050_dev_tranche_c.md) 1.0 (TASK-636 BLOCKED); quyết định đầy đủ tại [ADR-S21-004](../../05_solutions/10_ADR-S21-004_rework_entity_repository_and_protocol.md) **1.3 §14.1**. §17.1/§17.1.1 giữ nguyên; mục này bổ sung phần **thiếu để implement** đã bị PM xác minh (POM thiếu Panache, resolver/`@RegisterEntity` chỉ ở `src/backend`, facade REFACTOR-10 là typed-JDBC, compile FAIL 200 lỗi). **Không đổi** bảng/cột/role/RLS/view/migration Q13; **không hạ** AC-S21-08/19.

**Chọn Hướng A** (theo nguyên văn *"dùng entity, repository của framework cho đảm bảo"* — [RAW-S21-002](../../01_raw_notes/03_RAW-S21-002_reopen_directive_2026_12_14.md) mục 1): publish `com.vn9melody.openerp.plugins:plugin-persistence-spi` chứa `TenantSchemaResolver`/`TenantSchemaConnectionResolver`/`AbstractPuSchemaConnectionResolver`/`AbstractPuSchemaTenantResolver`/`@RegisterEntity` (trích từ `src/backend/.../core/**`); backend và 9 plugin **cùng consume artifact** (tránh drift). Mỗi plugin thêm `plugin-persistence-spi` + `quarkus-hibernate-orm-panache` + `quarkus-jdbc-postgresql` (version do `quarkus-bom` 3.15.1 quản — POM mẫu đầy đủ tại ADR §14.1.3). Datasource/credential lấy từ descriptor do Core cấp, không secret tĩnh.

| # | Bước kích hoạt (9 plugin) | Kiểm chứng DB/compile |
| :--- | :--- | :--- |
| 1 | Publish artifact SPI; `src/backend` bỏ bản copy local, depend artifact; `mvn -pl plugin-persistence-spi -am install` PASS | Artifact trong m2; import resolver/`@RegisterEntity` được |
| 2 | Sửa 9 POM + ánh xạ 200 lỗi `cannot find symbol` (API REFACTOR-10 đã xóa → typed repository, mỗi plugin một dòng) | `mvn -pl <9> -am clean compile` PASS; 0 `cannot find symbol` |
| 3 | `@Entity`/`PanacheEntityBase` + `PanacheRepositoryBase<Entity,ID>` trong `...<plugin>.repository`; `@Column` cố định; `@RegisterEntity` khai báo `schemaPattern`/`fields`/`repositorySignature` | `grep @Entity` > 0/plugin; grep string-based data access = 0 |
| 4 | PU `pu-<plugin>` (`quarkus.hibernate-orm."pu-<plugin>".datasource=<plugin-ds>`) + `@PersistenceUnitExtension("pu-<plugin>")` extends `AbstractPuSchemaConnectionResolver` (`super("<plugin>")`); Core set `SET LOCAL search_path = tenant_<id8>_<plugin>` trong JTA, đảo chiều `finally`; tenant từ request đã xác thực | PoC 2 plugin × 2 tenant interleave trên PostgreSQL thật; fail-closed cross-tenant/DDL (V-S21-78/80) |
| 5 | Đăng ký Entity Registry + migration `V11.0.5+` do Core quản + backup proof gate Q13; **checksum V1.0.1 `28ef…` bất biến (BUG-329)**, RLS `op_plugin_tenant()` (BUG-328) giữ nguyên | Registry dump khớp class; Flyway checksum unchanged; restore drill |
| 6 | Bật `plugin.data.mode=DIRECT` canary sau compile + PoC; kill switch `openerp.plugin.db.direct-enabled=false` → `GATEWAY` gRPC | `MODE_CHANGE` audit; rollback không migrate ngược; V-S21-94…97 |

**Entity Registry sau amendment:** metadata do Core sở hữu, nguồn `@RegisterEntity` (trong artifact SPI): khóa `(plugin_key, entity_name)`, `table` suy từ mapping class (không chuỗi tự do), `schemaPattern`, `fields`/`publicFields`/`relations`, `repositorySignature`, `storage=postgres`, migration version/checksum. Core verify lúc provisioning/migration và resolve `(tenant, plugin)`; sai → fail-closed. `@PluginEntity`/`PluginRepositoryRegistry` SDK là registry plugin-local, **không phải** Entity Registry lõi (thống nhất key về `@RegisterEntity` — item PM). Registry không thay RLS/role/schema (giữ §17.3). D-01/AC-S21-19 **vẫn Blocked** tới khi PoC compile + schema resolve PASS; không tuyên bố khả thi. Verification V-S21-94…97 bổ sung cho V-S21-77…93 (ADR §14.1.6). Rollback: `direct-enabled=false`, `GATEWAY` gRPC, không migrate dữ liệu ngược, không dựng S-30.

#### 17.1.3. Sealed query contract — reversal (b), zero SQL-string bảng/cột (bản 0.16)

Nguồn: chỉ thị người dùng 2026-12-14 ([RAW-S21-002](../../01_raw_notes/03_RAW-S21-002_reopen_directive_2026_12_14.md) mục 1) + coordinator 2026-12-14 ([HANDOFF-S21-070](../../05_solutions/16_HANDOFF-S21-070_pm_pass_drive.md) 1.0 W1); [ADR-S21-004](../../05_solutions/10_ADR-S21-004_rework_entity_repository_and_protocol.md) **1.5 §14.1.8** (đảo ngược §14.1.7 (a)). §17.1/§17.1.1/§17.1.2 giữ nguyên; mục này **bổ sung sealed query contract**, **không** đổi object/schema/contract.

**Quy tắc DB cho (b):** mọi data access của 9 plugin dùng JPQL field-path / Criteria static-metamodel / Panache query method trên `@Entity` (§17.1.2 bước 3). `EntityManager.createNativeQuery`, SQL builder chứa `FROM <table>`/`INSERT INTO <table>`/`<alias>.<column>`, và SDK string API bị **cấm** cho business data. Schema `tenant_<id8>_<plugin>` vẫn do Core tính từ registry (regex `^tenant_[0-9a-f]{8}_[a-z0-9-]+$`) và set `SET LOCAL search_path` trong JTA/đảo `finally` (§17.1.1) — **không** nối vào câu query do plugin. 10 call-site catalog (`CatalogSqlBuilder` + `CatalogPanacheExecutor`/`CatalogGateway`/`CrossPluginEntityWriteService`) + 1 plugin.json saved-view + `*Statements`/`BoundStatement` của employee/form/workflow + `*TypedStatements`/`PluginDbClient` của attendance/document-template/office-webapp đều convert sang repository typed; chi tiết từng hit tại ADR §14.1.8.3.

**Không đổi (bất biến DB):** danh sách bảng/cột/index/khóa/ràng buộc, role `pdb_*`/`<schema>_app`/`<schema>_owner`, RLS `op_plugin_tenant()` (BUG-328), contract view `core_read.*`/`api_*_v` (`security_barrier=true`), migration thứ tự `V11.0.0…V11.0.4` + `V11.0.5+` reserve, checksum V1.0.1 `28ef…` (BUG-329), backup proof gate Q13 (§17.3/§17.4) — **giữ nguyên 100%**. Không thêm object/schema/contract mới; nếu convert phát hiện cần index/cột bổ sung → flag PM, không tự thêm. Kiểm chứng: ADR V-S21-98 (grep SQL-string = 0), V-S21-99 (live PU PoC 2×2 typed query), V-S21-100 (contract unchanged) trong **một** TR canonical. AC-S21-19 giữ **Blocked** tới PoC PASS. Rollback giữ §17.4 (`GATEWAY` gRPC, không migrate ngược).

### 17.2. Primary/replica routing + read-after-write + fail-closed

| Điều kiện đọc replica | Hành vi khi sai |
| :--- | :--- |
| `openerp.datasource.read.enabled=true` | `false` → đọc primary |
| Request hiện tại chưa ghi (L1 `WriteTracker`) | đã ghi → primary |
| Không có marker `ryw:<tenant>:<user>` (L2 Redis, TTL 2s đề xuất) | có marker → primary |
| Không có header `strong` | có → primary |
| Replica lag đo được `<= 5s` (đề xuất, chờ O-R21-05) | vượt/không đo được → fail-closed |
| Replica healthy | lỗi/timeout → fail-closed |
| Probe lag có sample tươi (TTL 2s) | `NULL`/stale/`unknown` → fail-closed (xem bảng probe dưới) |

**Catalog `code` fail-closed canonical (F-04)** — dùng thống nhất ở ADR-S21-004 §7.1.1, ADR-002 §2.8.1, DES-API §20.4: `PLUGIN_DB_READ_REPLICA_LAG` (lag > 5s đo được), `PLUGIN_DB_READ_REPLICA_UNAVAILABLE` (replica down/timeout), `PLUGIN_DB_READ_REPLICA_LAG_UNKNOWN` (không đo được), `PLUGIN_DB_READ_FALLBACK_PRIMARY` (decision `PRIMARY_FALLBACK`, explicit + audited), `PLUGIN_DB_READ_HARD_ERROR` (decision `HARD_ERROR`), `PLUGIN_DB_ROUTE_FAILED` (primary cũng lỗi). Enum Java `PluginDbReadFailureCode` ↔ TypeScript cùng tên; i18n `plugin.db.read.failure.<CODE>`. Tên cũ `PLUGIN_DB_READ_UNAVAILABLE`/`PLUGIN_READ_REPLICA_LAG_FORBIDDEN`/`PLUGIN_READ_REPLICA_UNAVAILABLE` chỉ là alias lịch sử.

**Probe lag (F-05, để QA inject trên PostgreSQL thật):** nguồn `pg_stat_replication.replay_lag`/`write_lag` theo `application_name` + đối chiếu `pg_wal_lsn_diff(pg_current_wal_lsn(), replay_lsn)`; dự phòng `pg_last_wal_replay_lsn()`. Tần suất probe **1s** (đề xuất O-R21-05), ghi Redis `db:replica-lag:<dbKey>` với `sampled_at`, **TTL 2s**; routing service đọc sample gần nhất, cũ hơn TTL/thiếu → **`unknown` → fail-closed** (không coi là lag=0, khác với `UNAVAILABLE`). Ngưỡng `replay_lag <= 5s` (đề xuất). Mọi nhánh ghi `DB_READ_ROUTE_DECISION` với `lag_ms`/`lag_source`/`lag_state`/`decision`/`code` + alert.

Fail-closed mặc đề xuất: policy `PRIMARY_FALLBACK` route read sang **primary** + audit `DB_READ_ROUTE_DECISION` + alert — **explicit, audited, không trả stale**; policy `HARD_ERROR` trả lỗi canonical tương ứng. **Không fallback âm thầm sang dữ liệu cũ.** Ghi luôn primary và không phụ thuộc replica; nếu primary lỗi → `PLUGIN_DB_ROUTE_FAILED`, lỗi chuẩn 4 khuôn mẫu, không đọc replica thay. Repository phải gọi routing service trước khi lấy connection; cấm tự mở connection replica trực tiếp. Entity change tăng schema version/checksum phải đi chung migration + backup proof.

**Injection test V-S21-88:** (a) `SELECT pg_wal_replay_pause()` trên replica → `PLUGIN_DB_READ_REPLICA_LAG`; (b) stop replica → `_REPLICA_UNAVAILABLE`; (c) xóa/không refresh key `db:replica-lag:*` > 2s → `_REPLICA_LAG_UNKNOWN`; (d) stop primary → `PLUGIN_DB_ROUTE_FAILED`. Mọi case: **0 stale read**, write vẫn OK, audit + alert hiện diện. Ngưỡng 5s/TTL 2s/1s là **đề xuất, chờ O-R21-05**.

### 17.3. Credential/RLS fail-closed và Entity Registry

- Role runtime `pdb_*` / `<schema>_app`: `NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE`, không owner, không DDL; chỉ DML trong schema mình (giữ §5).
- Core-read/contract view: `security_barrier=true`, lọc `session_user`/`op_plugin_tenant()`, `NOBYPASSRLS`, audit truy cập; **không** dùng GUC do plugin tự set làm ranh giới (giữ §6–§7).
- Credential rotation/revoke đóng pool per `(tenant, plugin)` theo generation; connection cũ hết hạn (`VALID UNTIL`) → fail-closed, không retry sang tenant khác.
- Entity Registry là metadata tham chiếu, **không thay** RLS/schema/role; mọi entity mới phải đăng ký trước khi migration chạy (Q5).

### 17.4. Migration thứ tự, rollback, backup proof gate (giữ Q13)

1. `V11.0.0` control plane (backup/restore/health/attestation) → `V11.0.1` data access mode → `V11.0.2` core-read contract views → `V11.0.3` consumer retry → `V11.0.4` settlement → `V11.0.5+` entity mapping change (reserve, theo S-27). Schema-owner backfill là dynamic provisioning, không phải Flyway.
2. Rollback code về `GATEWAY` (gRPC) không cần migrate dữ liệu ngược; rollback schema chỉ từ migration `down` có backup proof hợp lệ (tenant scope/checksum/thời điểm) → fail-closed nếu thiếu.
3. Backup proof gate, `pg_restore --role=<schema>_owner`, drop/reprovision `api_*_v` + re-grant sau restore, preflight owner/membership/PUBLIC, `DROP ROLE prs_*` rc=0 — **giữ nguyên** M-06/M-07/S-26 tại mục 11/§17 trước đó; không nới residual Q13.

## 18. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-08 | Draft DDL `core_meta`/`core_read`, role/grant, view, RLS, migration history/lock, credential rotation, fail-closed test, audit/index; Q13/Q14 pending | `sdlc-architect` theo HANDOFF-S21-002 1.2; Self-reviewed; chưa Design ready |
| 0.2 | 2026-12-08 | PM review D01–D05/D07/D08: platform/openerp_meta bỏ `BYPASSRLS` + policy tên; thêm `openerp_control`/`pg_signal_backend`/`SET LOCAL ROLE`; SQL provisioning contract view/preflight/revoke CREATE; grant contract sang `<consumer_schema>_app` ổn định; unique index policy global; residual log PII; test bổ sung | PM review tại READ-S21-001 0.4 §10.3; Self-reviewed |
| 0.3 | 2026-12-08 | Q13/Q14 theo CONF 1.1: `plugin_db_backup`/`plugin_db_restore_run`/`plugin_db_health`; cột policy backup; `op_schema_fingerprint`/`op_assert_backup_proof`; role `<schema>_owner`/`<schema>_backup`/`pbk_*`/`prs_*`; ownership backfill; mục 11 backup/restore/health + proof gate fail-closed; test/audit/index cập nhật | `sdlc-architect` theo HANDOFF-S21-002 1.5; Self-reviewed; chưa Design ready/Approved |
| 0.4 | 2026-12-08 | Remediation REV-S21-001: M-01 `log_statement='all'`/`ddl` hợp lệ, bỏ `ddl,mod`; M-02 `settings_status`/DBA settings job, control chỉ user-settable; M-03 bỏ quote `search_path` ở `pdb_*`/`pbk_*`/`prs_*` + test unqualified; M-04 grant sequence `plugin_db_audit_id_seq`; M-05 `openerp_provisioner` + §7.5 preflight/bootstrap split (S-01); S-02 residual, S-03 PgBouncer gate, S-05/S-06/S-09/S-10 audit/guidance; §13.1 Q13/Q14 matrix | `sdlc-architect` theo HANDOFF-S21-002 1.6; REV-S21-001 1.0; Self-reviewed; **chưa Design ready/Approved** |
| 0.5 | 2026-12-08 | Remediation REV-S21-001 1.1: **M-06** restore/drill pre-provisioned + `pg_restore --schema` (drill no `--clean`; production `--clean` kèm `--schema`; cấm `--clean` thiếu `--schema`) + preflight owner/quyền + test; **M-07** bảng `plugin_db_backup_key`/`plugin_db_backup_attestation`, hàm `op_issue_backup_proof_attestation` + gate 5 tham số bắt token, verifier storage HEAD/checksum/key, TTL/one-time/test âm; S-11 PgBouncer gate, S-12 API runtime, S-13 scram/mTLS, S-14 Not Run, S-15 provisioner `search_path=pg_catalog`, S-16 history/hash note, S-17 audit placement, S-18 retention, S-19 log scan, S-20 platform audit, S-21 tool/pattern, S-22 docs secret; §13.1 M06/M07/S matrix; rà consistency pass 0.5 sửa thứ tự `GRANT CONNECT` sau `CREATE ROLE prs_*` trong §5.6 | `sdlc-architect` theo HANDOFF-S21-002 1.8; REV-S21-001 1.1; Self-reviewed; **chưa Design ready/Approved** |
| 0.6 | 2026-12-08 | **M-06 remediation theo evidence runtime `evidence_rev_1_2`:** §5.6 thêm `--role=<schema>_owner` cho drill + production (giữ `--no-owner --no-privileges --schema`; drill no `--clean`; production `--clean --if-exists`); `prs_*` membership `SET TRUE, INHERIT FALSE`; preflight catalog DB, DB/schema owner, `pg_has_role SET`, toàn bộ object owner (trừ contract view `openerp_meta`), legacy owner → `_OWNER_NOT_MIGRATED`, `REVOKE CREATE, CONNECT ON DATABASE ... FROM PUBLIC`, prs `CREATE SCHEMA/DATABASE` fail; production drop/reprovision `api_*_v` + **re-grant ACL** sau `--no-privileges`; `DROP ROLE prs_*` rc=0; §11.3/§11.4/§13.1 M06-01…07; §17 history. M-07 giữ 0.5, không thiết kế lại. | `sdlc-architect` theo HANDOFF-S21-004 1.0; REV-S21-001 1.1 + `09_review/evidence_rev_1_2/02_m06_restore_drill_output.log`; evidence runtime `06_designs/db/evidence_0_6/` (PostgreSQL 16.16, DB `s21_arch06_*`, role `s21a06_*`); Self-reviewed; **chưa Design ready/Approved** |
| 0.7 | 2026-12-08 | **S-23 closure:** chọn hướng (a) — grant `USAGE, SELECT` sequence `core_meta.plugin_db_audit_id_seq` cho `openerp_verifier` và thêm policy audit INSERT/SELECT cho verifier (bảng `FORCE RLS`); cập nhật §1/§3.5/§5.1/§5.5/§8/§10.3/§13.1/§14; giữ `VERIFIER_ROLE_USED` ghi trực tiếp bằng verifier (không thêm function mới). **S-24 confirmation:** catalog `pg_database` trước `has_database_privilege`; DB thiếu raise SQLSTATE `3D000` (không trả `f`) → map `PLUGIN_DB_RESTORE_DRILL_UNAVAILABLE`; §5.6/§13.1/§14. Actual PostgreSQL 16.16 (DB `s21_arch07_seq`, role `s21a07_*`) tại `06_designs/db/evidence_0_7/`. Không đổi mô hình Q1–Q14; M-08/M-09 giữ 0.6. | `sdlc-architect` theo HANDOFF-S21-005 1.0; REV-S21-001 1.2 §0.8.6; Self-reviewed; **chưa Design ready/Approved/Closed** |
| 0.8 | 2026-12-08 | **S-26 closure (Medium, chọn hướng (a)):** 3 action `RESTORE_CONTRACT_VIEW_DROP`/`_REPROVISION`/`_REPROVISION_SKIPPED` vào CHECK §3.5; `action varchar(64)` đủ cho 41 ký tự; migration idempotent (drop constraint if exists → alter type → add constraint) + rollback forward-only; `detail.error_code` chỉ giữ mã lỗi gốc, không thay `action`; §1/§3.5/§10.3/§11.3/§13.1 S-26/§14/§17. **S-25:** đồng bộ refs ADR-001/ADR-002/DES-API/DES-ARCH/REV 1.3/HANDOFF-004 1.2; HANDOFF-002 1.9 chỉ lịch sử. Actual PostgreSQL 16.16 (DB `s21_arch08_audit`, role `s21a08_*`) tại `06_designs/db/evidence_0_8/01_s26_audit_action.{sh,log}`. Không đổi Q1–Q14; M-08/M-09/S-23/S-24 giữ nguyên. | `sdlc-architect` theo HANDOFF-S21-009 1.0; REV-S21-001 1.3 §0.9.8; evidence `09_review/evidence_rev_1_3/05_audit_action_gap_output.log`; Self-reviewed; **chưa Design ready/Approved/Closed** |
| 0.9 | 2026-12-09 | **TASK-621 (HANDOFF-S21-019):** thêm §10.5 plugin-owned migration form response async entity-write (`PENDING`, `entity_write_event_id`, partial index, manifest/query descriptor, rollback/normalize), §10.6 unique partial index settlement `event_outbox` (một ack/request, fail-fast duplicate cũ, 409/duplicate), §10.7 target applier inbox plugin-owned; thêm V-DB-621-01…07; không đổi role/grant/RLS, không tạo form outbox. | `sdlc-architect` theo HANDOFF-S21-019 1.0; ADR-S21-003 1.1; DES-ARCH 0.9; DES-API 1.2; TASK-621 0.1; Self-reviewed; **chưa Design ready/Approved** |
| 0.10 | 2026-12-09 | **Remediation REV-S21-001 1.4/HANDOFF-S21-023:** S-27 chốt bảng migration thực tế `V11.0.0` control plane (gồm backup/restore/health/attestation), `.1` data access mode, `.2` core-read contract views, `.3` event consumer retry, `.4` settlement; owner backfill là dynamic provisioning, reserve `.5+`; M-13 duplicate settlement cùng loại 200 `_DUPLICATE`/khác loại 409 `_ALREADY_SETTLED` + unique race mapping; S-29 query/index status; S-31 checkpoint sau apply; §10.7 target inbox producer/field validation; §10.8 PII at-rest controls/retention/role/QA + residual encryption owner; không đổi bảng/cột/RLS hiện hành. | HANDOFF-S21-023 1.0; REV-S21-001 1.4; CONF-S21-001 1.2; DES-ARCH 0.10; DES-API 1.3; TASK-621 0.3/TASK-622 0.2/TASK-623 0.2; Self-reviewed; **chưa Design ready/Approved** |
| 0.11 | 2026-12-09 | **TASK-625 (HANDOFF-S21-027):** thêm §7.7 contract view gap cho 12 cross read — catalog `TENANT_OR_SYSTEM` thiếu system row/tenant_id/cột descriptor; organization branch/department chưa có view; employee profile PII document-template chưa có contract; form response/file thiếu cột/manifest sync; workflow instance chưa có view; nguyên tắc view system row, grant ổn định, không bảng gốc, PII chờ duyệt, rollback revoke/drop; §7.4 note baseline chưa đủ. Không đổi bảng/cột/index/role/RLS; không tạo migration mới cho TASK-625. Design ready NOT READY. | HANDOFF-S21-027 1.0; TASK-625 0.1; SOL-S21-001 0.9; DES-ARCH 0.11; `S21-021_07_shadow_runtime.log`; manifest 9 plugin; Self-reviewed; **chưa Design ready/Approved** |
| 0.12 | 2026-12-12 | **Hoàn thiện 100% thiết kế (`HANDOFF-S21-028` & `CONF-S21-001` 1.3):** chốt 10 contract view + 2 PII allowlists `TASK-627` (§7.3/§7.4/§7.7, canonical `api_employee_profile_v` 32 cột thay `api_employee_document_v`, `api_form_response_v` 11 cột, `api_catalog_*_v` `TENANT_OR_SYSTEM` 18 cột, `api_org_branch_v`, `api_org_department_v`, `api_workflow_instance_v`, quy tắc `DROP VIEW + CREATE VIEW` & `V-DB-627-01..06`); chốt PgBouncer `session`+`auth_query` cổng `6432` (§5.3); chốt MinIO/S3 artifact verifier + `pg_dump` TOC filter (§11.1); cập nhật `M-12` Phương án B (§10.6 giữ unique settlement index), `S-30` inbox reuse (§10.7), `S-20` `PLATFORM_ACCESS` & `MODE_CHANGE` parity (§8), `S-11`/`S-12`/`S-14` (§13.1). Chờ `REV-S21-001` 1.6. | `CONF-S21-001` 1.3 (A1, A2, A3); `HANDOFF-S21-028` 1.0; `REV-S21-001` 1.5; `TR-S21-001` 1.4; `SOL` 1.0; `ADR-001` 0.9; `ADR-003` 1.2; `DES-ARCH` 0.12; `DES-API` 1.4; plugin migrations & manifests; `docker/pgbouncer/pgbouncer.ini`; Self-reviewed (`Ready for Independent Review`) |
| 0.13 | 2026-12-14 | **Reopen amendment:** thêm mục 17 — typed entity/repository schema mapping per plugin + Hibernate multitenancy + Entity Registry, primary/replica routing với read-after-write + fail-closed (audit `DB_READ_ROUTE_DECISION`, không stale), credential/RLS fail-closed, migration order `V11.0.5+` reserve, rollback gRPC không migrate ngược; backup proof gate M-06/M-07/S-26 giữ nguyên. Header note đánh dấu 0.12 data-plane lỗi thời. | Chỉ thị người dùng 2026-12-14 ([RAW-S21-002](../../01_raw_notes/03_RAW-S21-002_reopen_directive_2026_12_14.md) mục 1); [CONF-S21-001](../../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) 1.4; [ADR-S21-004](../../05_solutions/10_ADR-S21-004_rework_entity_repository_and_protocol.md) 1.0; `sdlc-architect` Self-reviewed; **Draft/Proposed, Pending** |
| 0.14 | 2026-12-14 | **Sửa F-03/F-04/F-05:** §17.1.1 thiết kế cơ chế phân giải schema theo `(tenant, plugin)` (`TenantSchemaResolver` + `SET LOCAL search_path` do Core set, 2 phương án PU riêng/resolver mở rộng, 6 bước cấu hình 9 plugin, regex/registry validate chống chuỗi bảng/cột, điều kiện PoC — AC-S21-19 Blocked tới đó); §17.2 catalog `code` fail-closed canonical + tách `PRIMARY_FALLBACK`/`HARD_ERROR` + probe `pg_stat_replication` 1s/TTL 2s/`unknown`→fail-closed + injection V-S21-88. Giữ bảng/cột/role/RLS/view/migration Q13. | `REV-S21-003` 1.0 F-03/F-04/F-05; [HANDOFF-S21-042](../../05_solutions/12_HANDOFF-S21-042_architect_review_remediation.md) 1.0; spot-check source read-only; `sdlc-architect` Self-reviewed; **Draft/Proposed, Pending re-check** |
| 0.15 | 2026-12-14 | **Entity feasibility resolution (Hướng A, không đổi scope/AC/bảng/cột/RLS):** §17.1.2 publish artifact `plugin-persistence-spi` (resolver + `@RegisterEntity` từ Core), POM mẫu (`quarkus-hibernate-orm-panache`/`quarkus-jdbc-postgresql`, version do bom 3.15.1), 6 bước kích hoạt 9 plugin (publish → sửa POM/200 lỗi → `@Entity`+`PanacheRepositoryBase` → PU + `SET LOCAL search_path` → Entity Registry + migration `V11.0.5+`/checksum V1.0.1 bất biến → `DIRECT` canary), Entity Registry canonical `@RegisterEntity` (không phải `PluginRepositoryRegistry` plugin-local), compile-time field/repo invariants, rollback `GATEWAY`, V-S21-94…97. Loại Hướng B vì không khớp chỉ thị "entity/repository của framework". | [HANDOFF-S21-054](../../05_solutions/14_HANDOFF-S21-054_architect_entity_feasibility.md) 1.0; [HANDOFF-S21-050](../../07_items/00_HANDOFF-S21-050_dev_tranche_c.md) 1.0; [ADR-S21-004](../../05_solutions/10_ADR-S21-004_rework_entity_repository_and_protocol.md) 1.3 §14.1; PM verify read-only; `sdlc-architect` Self-reviewed; **Draft/Proposed, Pending re-check kỹ thuật bổ sung** |
| 0.16 | 2026-12-14 | **Sealed query contract — reversal (b), không đổi object/schema/contract DB:** thêm §17.1.3 — mọi data access qua JPQL/Criteria/Panache trên `@Entity`, 0 SQL-string bảng/cột, cấm `createNativeQuery` (đảo ngược (a) tại ADR 1.4 §14.1.7); 10 catalog call-site + saved-view + `*Statements`/`BoundStatement`/`PluginDbClient` convert typed; giữ 100% bảng/cột/index/role/RLS/view/migration/`V11.0.5+`/checksum V1.0.1/backup proof gate; V-S21-98/99/100; AC-S21-19 Blocked tới live PU PoC. | Chỉ thị người dùng 2026-12-14 ([RAW-S21-002](../../01_raw_notes/03_RAW-S21-002_reopen_directive_2026_12_14.md) mục 1); coordinator + [HANDOFF-S21-070](../../05_solutions/16_HANDOFF-S21-070_pm_pass_drive.md) 1.0 W1; [ADR-S21-004](../../05_solutions/10_ADR-S21-004_rework_entity_repository_and_protocol.md) 1.5 §14.1.8; source read-only; `sdlc-architect` Self-reviewed; **Draft/Proposed, Pending re-check kỹ thuật + scope re-approval** |
