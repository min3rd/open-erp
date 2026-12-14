# Triển Khai và Runbook — Plugin DB Direct Access (Sprint 21)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / phạm vi | DEP-PLUGINDB-001 / Deployment guide + runbook / Sprint 21 — plugin direct DB |
| Trạng thái / phiên bản / cập nhật | **Draft (In Review) — runbook kỹ thuật, không thay QA/TR** / 1.1 / 2026-12-12 |
| Owner / reviewer | `sdlc-developer` / `sdlc-pm` + QA/reviewer độc lập; DBA/ops xác nhận trước production |
| Đầu vào | [CONF-S21-001](../sprints/sprint_21_plugin_direct_db/04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) **1.3**; [DES-DB-S21-001](../sprints/sprint_21_plugin_direct_db/06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) **0.12**; [DES-ARCH-S21-001](../sprints/sprint_21_plugin_direct_db/06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) **0.12**; [DES-API-S21-001](../sprints/sprint_21_plugin_direct_db/06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) **1.4**; [ADR-S21-001](../sprints/sprint_21_plugin_direct_db/05_solutions/02_ADR-S21-001_plugin_db_access_model.md) 0.9; [ADR-S21-002](../sprints/sprint_21_plugin_direct_db/05_solutions/03_ADR-S21-002_credential_migration_ownership.md) 0.8; [ADR-S21-003](../sprints/sprint_21_plugin_direct_db/05_solutions/04_ADR-S21-003_protocol_disposition_rule_amendment.md) 1.2; [REV-S21-001](../sprints/sprint_21_plugin_direct_db/09_review/01_REV-S21-001_independent_design_review.md) **1.6**; [plugin_manager_infrastructure_guide.md](plugin_manager_infrastructure_guide.md); [`04-create-plugin-db-roles.sql`](../../docker/postgres/init/04-create-plugin-db-roles.sql), [`06-pgbouncer-auth.sql`](../../docker/postgres/init/06-pgbouncer-auth.sql), [`pgbouncer.ini`](../../docker/pgbouncer/pgbouncer.ini) |
| Đọc trước / đọc tiếp | [local_setup_guide.md](local_setup_guide.md), [plugin_manager_infrastructure_guide.md](plugin_manager_infrastructure_guide.md) / [plugin_db_direct_access_guide.md](../08_developer_guides/plugin_db_direct_access_guide.md) |

> [!IMPORTANT]
> **Phạm vi và trạng thái.** Đây là runbook vận hành cho hạ tầng/role/backup/restore/proof của Sprint 21 theo `CONF-S21-001` 1.3 (A1/A2/A3). Thiết kế 0.12/1.4 đã được `REV-S21-001` 1.6 kết luận **PASS**; các lệnh `pg_restore` dưới đây khớp code thật `PluginDbPgToolRunner`/`PluginDbRestoreClient` và đã kiểm chứng trên PostgreSQL 16.16 trong evidence thiết kế/review, **không phải** kết quả QA Sprint 21. API/runtime E2E (harness 3 container + Q13) chưa được QA bước 08 ký; PgBouncer `session` + `auth_query` là cấu hình bắt buộc, transaction pooling vẫn **không hỗ trợ**. Không tuyên bố production-ready/QA Pass từ tài liệu này.
>
> **Không chứa secret.** Mọi mật khẩu/token/key trong runbook là placeholder lấy từ secret manager tại thời điểm chạy. Không dán secret vào ticket, chat, shell history, ảnh hoặc tài liệu.

## 1. Phạm vi, môi trường và vai trò

| Hạng mục | Nội dung |
| :--- | :--- |
| Môi trường | Local Docker Compose (PostgreSQL 16.x + Redis + PgBouncer/MinIO/Vault/replica profile), staging, production SaaS/on-prem |
| Thành phần | PostgreSQL (shared hoặc DEDICATED DB), PgBouncer `session` + `auth_query`, `postgres-replica` 5433, MinIO/S3 bucket `openerp-plugin-backups`, Vault KV v2, Core backend, plugin runtime, DBA settings job, Prometheus `/q/metrics` |
| Vai trò | DBA/ops sở hữu superuser credential, PgBouncer/Vault/storage và DBA settings job; platform admin dùng API/CLI; plugin team sở hữu dữ liệu/backup/restore; QA kiểm E2E |
| Ngoài phạm vi | UI Sprint 21 (N/A), thay đổi schema nghiệp vụ, Kafka app-level (giữ cho outbox/M-12), migration code nghiệp vụ của plugin |

Nguyên tắc vận hành:

1. Mọi role/DB/schema do DBA hoặc Core control plane tạo; plugin không tạo DB/schema/role.
2. `openerp_provisioner` là identity login duy nhất cho migration/provisioning; `openerp_control`/`openerp_migrator`/`openerp_meta`/`openerp_verifier` là `NOLOGIN`.
3. GUC SUSET (`log_statement`, `log_parameter_max_length`, `log_min_duration_statement`) do DBA/superuser set; Core/`openerp_control` không set.
4. Backup/restore chạy bằng role tạm `pbk_*`/`prs_*`, không superuser; proof token/attestation do Core verifier phát nội bộ.
5. `REVOKE CREATE, CONNECT ON DATABASE ... FROM PUBLIC` là bắt buộc; sau đó mọi login role cần DB phải nhận `GRANT CONNECT` tường minh.

### 1.1. Thứ tự bootstrap hạ tầng (bắt buộc, A3)

Chạy đúng thứ tự sau; bước sau phụ thuộc bước trước và đều idempotent:

| Bước | Hạng mục | Việc phải làm | Kiểm chứng |
| ---: | :--- | :--- | :--- |
| 1 | PostgreSQL 16.x | Primary `5432` (wal_level=replica), Redis 7.x | `pg_isready`, `SELECT version()` |
| 2 | Role nền | `openerp_control`, `openerp_provisioner`, `openerp_migrator`, `openerp_meta`, `openerp_verifier` từ mục 3 | `pg_roles`/`pg_auth_members` (mục 3.5) |
| 3 | PgBouncer | `pool_mode=session` + `auth_query` (`op_pgbouncer_lookup`), cổng **6432** | mục 5.2; `current_user`/`session_user`/`op_plugin_tenant()` |
| 4 | MinIO/S3 | Bucket **`openerp-plugin-backups`** (khuyến nghị versioning + immutable retention) | `mc admin info`, HEAD bucket |
| 5 | Vault | KV v2 mount `secret`, cổng **8200**; Core `openerp.plugin.db.secret.provider=VAULT` | `vault status`, đọc/ghi thử path |
| 6 | Replica | `postgres-replica` cổng **5433**; routing `CONTROLLED`; DEDICATED tenant trỏ DB riêng | `pg_isready -p 5433`, `SELECT pg_is_in_recovery()` |
| 7 | Prometheus/alert | `/q/metrics` (Micrometer Prometheus) + alert rules DBA job/backup/health/proof | scrape target UP, rule loaded |

- Local dùng profile tối giản: `npm run infra` (PostgreSQL primary + Redis). Chỉ bật thêm khi cần kiểm chứng đầy đủ: `docker compose --profile pgbouncer up -d pgbouncer`, `--profile storage` (MinIO), `--profile vault`, `--profile replica` (postgres-replica 5433), `--profile kafka` (outbox/M-12).
- Production: mỗi bước qua change control; không bật `DIRECT` cho tenant khi bước 2–6 chưa đạt. Thiếu hạ tầng → fail-closed, không hạ chuẩn backup/proof.

## 2. Điều kiện tiên quyết

- [ ] PostgreSQL **16.x** (thiết kế/evidence dùng 16.16); client `pg_dump`/`pg_restore` cùng major với server.
- [ ] Redis 7.x cho backend/Core (theo baseline Sprint 19/20).
- [ ] Role nền mục 3 đã tạo; `REVOKE CREATE, CONNECT ... FROM PUBLIC` + `CONNECT` tường minh.
- [ ] PgBouncer `session` + `auth_query` cổng **6432** (nếu dùng) đã cấu hình và test `session_user`/`op_plugin_tenant()`.
- [ ] MinIO/S3 bucket **`openerp-plugin-backups`** sẵn sàng, versioning/immutable; credential scoped create-only.
- [ ] Vault KV v2 cổng **8200** (nếu `secret.provider=VAULT`) hoặc `ENCRYPTED_DATABASE`; master key từ env/KMS, không trong repo/image.
- [ ] `postgres-replica` cổng **5433** sẵn sàng nếu policy read-replica bật; tenant `DEDICATED` có DB/replica riêng.
- [ ] Backend Core đã chạy migration Sprint 21 (`core_meta.plugin_db_*`, function proof gate/attestation) và health.
- [ ] Prometheus scrape `/q/metrics` + alert rules đã nạp; `/q/health/plugin-db-control` chỉ control plane.
- [ ] TLS: PostgreSQL bật `scram-sha-256`/mTLS; production không dùng `trust`.
- [ ] Network policy: plugin runtime chỉ egress tới PostgreSQL/PgBouncer/Redis/Core control plane; PostgreSQL không mở public.
- [ ] DBA settings job đã triển khai và có alert khi dừng.
- [ ] Backup DB drill **pre-provisioned** (nếu bật restore drill) và có chỗ chứa artifact ngoài DB.

## 3. Bootstrap DBA một lần

Script tham chiếu: [`docker/postgres/init/04-create-plugin-db-roles.sql`](../../docker/postgres/init/04-create-plugin-db-roles.sql). Production chạy cùng nội dung qua runbook có change control, **trước** migration `V11.0.0` của Core.

### 3.1. Tạo role cố định

```sql
-- Chạy bằng superuser hoặc role có CREATEROLE/ALTER DATABASE.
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

ALTER ROLE openerp_meta NOBYPASSRLS;
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'openerp_platform') THEN
        ALTER ROLE openerp_platform NOBYPASSRLS;
    END IF;
END $$;
```

Đặt password `openerp_provisioner` từ secret manager bằng phiên psql an toàn (dùng `\password` để tránh shell history):

```text
psql -h <host> -U <superuser> -d postgres
\password openerp_provisioner
```

Không đặt password trong file SQL, image, biến CI công khai hoặc tài liệu. Rotate theo ops; `pg_hba`/network chỉ cho backend/migration job.

### 3.2. Membership và quyền tối thiểu

```sql
GRANT pg_signal_backend TO openerp_control;

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'openerp_app') THEN
        GRANT openerp_control TO openerp_app WITH INHERIT FALSE, SET TRUE;
        GRANT openerp_verifier TO openerp_app WITH INHERIT FALSE, SET TRUE;
    END IF;
END $$;

GRANT openerp_migrator TO openerp_provisioner WITH INHERIT FALSE, SET TRUE;
GRANT openerp_meta TO openerp_migrator WITH INHERIT FALSE, SET TRUE;
```

- `openerp_control` chỉ dùng qua `SET LOCAL ROLE` trong transaction ngắn của `PluginDbRoleControlService`; `RESET ROLE` trước commit.
- `openerp_verifier` chỉ dùng qua `SET LOCAL ROLE` bởi `PluginDbBackupProofService`; không login.
- `openerp_app` không có `CREATEROLE` trực tiếp.

### 3.3. GUC bootstrap cho provisioner (SUSET)

```sql
ALTER ROLE openerp_provisioner SET log_statement = 'ddl';
ALTER ROLE openerp_provisioner SET log_parameter_max_length = 0;
ALTER ROLE openerp_provisioner SET log_min_duration_statement = -1;
ALTER ROLE openerp_provisioner SET statement_timeout = 0;
ALTER ROLE openerp_provisioner SET search_path = pg_catalog;
ALTER ROLE openerp_provisioner SET application_name = 'openerp-provisioner';
```

- `log_statement` chỉ nhận `none|ddl|mod|all`; **không** dùng `'ddl,mod'`.
- `search_path=pg_catalog` để buộc qualify schema/set `search_path` trong transaction; không có `public`/`"$user"`.

### 3.4. `REVOKE CREATE, CONNECT ... FROM PUBLIC`

```sql
DO $$
DECLARE
    v_db text;
    v_role text;
BEGIN
    FOREACH v_db IN ARRAY ARRAY['<database_1>', '<database_2>'] LOOP
        IF EXISTS (SELECT 1 FROM pg_database WHERE datname = v_db) THEN
            EXECUTE format('REVOKE CREATE, CONNECT ON DATABASE %I FROM PUBLIC', v_db);
            FOREACH v_role IN ARRAY ARRAY[
                'openerp', 'openerp_app', 'openerp_job', 'openerp_platform',
                'openerp_provisioner', 'openerp_repl'
            ] LOOP
                IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = v_role) THEN
                    EXECUTE format('GRANT CONNECT ON DATABASE %I TO %I', v_db, v_role);
                END IF;
            END LOOP;
        END IF;
    END LOOP;
END $$;
```

**Cảnh báo:** revoke `CONNECT` khỏi `PUBLIC` làm role hiện hữu mất kết nối nếu chưa được grant tường minh. Trước khi chạy production, liệt kê mọi login role cần DB (`openerp_app`, job, `openerp_platform`, `openerp_provisioner`, `pdb_*`, `pbk_*`, `prs_*`) và grant `CONNECT` trước/đồng thời. Role `pdb_*` có thể nhận `CONNECT` qua membership `<schema>_app` được grant trên database; nếu chưa chắc chắn inheritance, grant trực tiếp `GRANT CONNECT ON DATABASE <db> TO <pdb_role>;` trong flow cấp generation và verify bằng `has_database_privilege('<pdb_role>', '<db>', 'CONNECT')` trước khi trả descriptor.

### 3.5. Kiểm tra bootstrap

```sql
SELECT rolname, rolcanlogin, rolsuper, rolbypassrls, rolcreatedb, rolcreaterole
FROM pg_roles
WHERE rolname IN ('openerp_meta','openerp_migrator','openerp_control',
                  'openerp_provisioner','openerp_verifier','openerp_app')
ORDER BY rolname;

SELECT r.rolname AS member, g.rolname AS granted_role,
       m.inherit_option, m.set_option, m.admin_option
FROM pg_auth_members m
JOIN pg_roles r ON r.oid = m.member
JOIN pg_roles g ON g.oid = m.roleid
WHERE r.rolname IN ('openerp_app','openerp_provisioner','openerp_migrator')
ORDER BY r.rolname, g.rolname;

SELECT datname, datacl FROM pg_database WHERE datname = '<database>';
```

Kỳ vọng: `openerp_provisioner` login; bốn role còn lại `NOLOGIN`; `openerp_app` member `openerp_control`/`openerp_verifier` với `inherit=false, set=true`; `openerp_provisioner` member `openerp_migrator` tương tự; `PUBLIC` không còn `CREATE`/`CONNECT`.

### 3.6. Kiểm tra grant verifier sau migration Core (S-23)

Sau khi Core chạy migration Sprint 21:

```sql
SELECT has_sequence_privilege('openerp_verifier', 'core_meta.plugin_db_audit_id_seq', 'USAGE');
SELECT has_sequence_privilege('openerp_verifier', 'core_meta.plugin_db_audit_id_seq', 'SELECT');
SELECT has_table_privilege('openerp_verifier', 'core_meta.plugin_db_audit', 'INSERT');
SELECT has_table_privilege('openerp_verifier', 'core_meta.plugin_db_backup', 'SELECT');
SELECT has_table_privilege('openerp_verifier', 'core_meta.plugin_db_policy', 'SELECT');
SELECT has_table_privilege('openerp_verifier', 'core_meta.plugin_db_backup_key', 'SELECT');
```

Thiếu sequence/policy audit → `VERIFIER_ROLE_USED` fail; QA phải test `SET LOCAL ROLE openerp_verifier; INSERT ... RETURNING id;` thành công, `UPDATE/DELETE` denied. Đây là grant/policy do migration Core tạo, không phải bootstrap role; nếu thiếu, chặn bật proof gate và báo Core owner.

## 4. DBA settings job (M-02)

Mục đích: áp GUC SUSET cho role động sau khi Core tạo role `NOLOGIN`, trước khi Core cho `LOGIN`.

### 4.1. Hàng đợi cần xử lý

```sql
-- pdb_*: role binding (deadline tính từ created_at + cấu hình, không phải cột)
SELECT role_name, tenant_id, plugin_key, schema_name, created_at
FROM core_meta.plugin_db_role_binding
WHERE status = 'PENDING' AND settings_status = 'PENDING_DBA';

-- pbk_*/prs_*: backup/restore run
SELECT id, tenant_id, plugin_key, backup_role_name, role_settings_status, deadline_at
FROM core_meta.plugin_db_backup
WHERE role_settings_status = 'PENDING_DBA';

SELECT id, tenant_id, plugin_key, restore_role_name, role_settings_status,
       requested_at, target_database, target_schema
FROM core_meta.plugin_db_restore_run
WHERE role_settings_status = 'PENDING_DBA';
```

### 4.2. Áp dụng

Job chỉ chấp nhận role name khớp allowlist:

```text
^(pdb|pbk|prs)_[a-f0-9]{8}_[a-f0-9]{8}_[a-z0-9]{8}$
```

Với mỗi role hợp lệ, áp đúng ba tham số (ví dụ qua `DO`/driver nội bộ của job, không nhận SQL tự do từ bảng khác):

```sql
ALTER ROLE <validated_role> SET log_statement = 'all';
ALTER ROLE <validated_role> SET log_parameter_max_length = 0;
ALTER ROLE <validated_role> SET log_min_duration_statement = -1;
```

Sau khi thành công:

```sql
UPDATE core_meta.plugin_db_role_binding
   SET settings_status = 'APPLIED', settings_applied_at = now(), settings_applied_by = 'openerp_dba_job'
 WHERE role_name = '<validated_role>' AND settings_status = 'PENDING_DBA';

-- Hoặc bảng backup/restore:
UPDATE core_meta.plugin_db_backup
   SET role_settings_status = 'APPLIED'
 WHERE id = '<backup_id>' AND role_settings_status = 'PENDING_DBA';

-- Tương tự cho plugin_db_restore_run:
-- UPDATE core_meta.plugin_db_restore_run SET role_settings_status='APPLIED'
--  WHERE id = '<restore_run_id>' AND role_settings_status='PENDING_DBA';
```

Ghi audit `LOG_SETTINGS_APPLIED`. Nếu quá deadline cấu hình (`openerp.plugin.db.dba-settings.deadline-seconds`, mặc định 120 giây, tính từ `created_at`/`deadline_at` của run): drop role, audit `LOG_SETTINGS_PENDING`, Core trả `PLUGIN_DB_LOG_SETTINGS_PENDING`; **không** cho role `LOGIN`.

Job dừng → role mới không được cấp; credential cũ còn hạn tiếp tục dùng đến khi hết hạn. Alert ngay khi job down.

## 5. Endpoint, TLS và PgBouncer

### 5.1. Endpoint trực tiếp (khuyến nghị)

- Descriptor trỏ PostgreSQL primary trực tiếp (và replica nếu policy bật).
- TLS tối thiểu `require`; production khuyến nghị `verify-full` với CA tin cậy.
- `CONNECTION LIMIT` trên role và pool max của SDK cùng giới hạn tải.
- Firewall/NetworkPolicy chỉ mở từ plugin runtime/backend tới PostgreSQL; không mở Internet.

### 5.2. PgBouncer — `session` + `auth_query` (cổng 6432)

| Hạng mục | Trạng thái |
| :--- | :--- |
| Direct PostgreSQL endpoint | Hợp lệ; dùng khi chưa cần pool trung gian |
| PgBouncer `pool_mode=session` + `auth_query`/role mapping, cổng `6432` | **Cấu hình bắt buộc khi dùng PgBouncer** (A3); phải kiểm `session_user`, role default GUC, `CONNECTION LIMIT`, không tái dùng connection chéo tenant |
| PgBouncer `pool_mode=transaction` dùng chung auth user | **Không hỗ trợ** (fail-closed) |

Cấu hình tham chiếu trong repo: [`docker/pgbouncer/pgbouncer.ini`](../../docker/pgbouncer/pgbouncer.ini) và [`06-pgbouncer-auth.sql`](../../docker/postgres/init/06-pgbouncer-auth.sql):

```ini
[pgbouncer]
listen_port = 6432
auth_type = scram-sha-256
auth_user = pgbouncer_auth
auth_query = SELECT usename, passwd FROM pg_catalog.op_pgbouncer_lookup($1)
pool_mode = session
server_reset_query = DISCARD ALL
```

- `op_pgbouncer_lookup(text)` là `SECURITY DEFINER`, chỉ trả role `LOGIN`, còn hạn, thuộc allowlist `pdb_*`/`pbk_*`/`prs_*`/`openerp*`; `REVOKE ALL ... FROM PUBLIC`, chỉ `pgbouncer_auth` có `EXECUTE`.
- Core bật qua `openerp.plugin.db.pgbouncer.enabled=true`, `host`, `port=6432`; production secret của `pgbouncer_auth` lấy từ secret manager.
- Lý do transaction pooling không dùng được: `session_user` trở thành user xác thực của pool, `op_plugin_tenant()` trả `NULL`, role default GUC và `CONNECTION LIMIT` không còn đúng; hệ quả là plugin fail-closed hoặc mất cô lập.

Kiểm tra bắt buộc qua PgBouncer (ghi evidence TR):

```sql
SELECT current_user, session_user, public.op_plugin_tenant();
SHOW statement_timeout;
SHOW search_path;
SELECT count(*) FROM pg_stat_activity WHERE usename = current_user;
```

Kỳ vọng: `current_user = session_user = pdb_*`, `op_plugin_tenant()` trả đúng tenant, không lẫn connection tenant A/B. Không tuyên bố PASS nếu chưa có evidence trong `TR-S21-001`.

### 5.3. MinIO/S3 — bucket `openerp-plugin-backups`

- Bucket mặc định **`openerp-plugin-backups`** (`openerp.plugin.db.backup.s3.bucket`, `plugin.data.backup.s3.bucket`); prefix `<tenant_id>/<plugin_key>/<backup_id>/` chứa artifact + `manifest.json`.
- Local: profile `storage` (MinIO 9000/9001), dev credential từ compose; production: credential scoped create-only, bật versioning + object-lock/immutable trong retention; plugin không có quyền list/delete ngoài prefix.
- Core verifier `S3BackupArtifactStorage` HEAD artifact/manifest, đối chiếu size, recompute SHA-256 hoặc storage digest + `version_id`; **không** trả `VERIFIED` chỉ từ metadata.
- `FILESYSTEM` là fallback on-prem: `location_uri` dạng `file://` ngoài schema/DB, cùng quy tắc ephemeral/retention.
- Kiểm tra: `mc admin info local`, `mc ls local/openerp-plugin-backups`, `curl -s http://minio:9000/minio/health/live`.

### 5.4. Vault KV v2 (cổng 8200)

- Core chọn secret store: `openerp.plugin.db.secret.provider=VAULT` (mặc định `ENCRYPTED_DATABASE`); mount `openerp.plugin.db.secret.vault.mount=secret`, timeout `...vault.timeout-ms=2000`, namespace tùy chọn.
- Bắt buộc `openerp.plugin.db.secret.vault.address` và `...token` từ env/secret manager; thiếu hoặc Vault không truy cập được → **fail-closed** (`SecretStoreException`), không fallback plaintext.
- Path/secret theo `(tenant, plugin, credential generation)`; rotation/revoke cập nhật KV + metadata; token Vault không lưu repo/image/log.
- Local: profile `vault` (`hashicorp/vault:1.17`, dev mode, 8200). Production: HA/Vault thật, token policy tối thiểu; không dùng dev root token.
- Kiểm tra: `vault status`, ghi/đọc thử một path test rồi xóa; rotate credential và xác nhận generation cũ bị revoke.

### 5.5. Replica 5433 và DEDICATED routing

- `postgres-replica` map host `5433` → container `5432` (profile `replica`/`full`), streaming từ primary; Core `openerp.plugin.db.replica.port=5433`, `sslmode`, `connect-timeout-ms`.
- Ghi luôn primary; đọc replica chỉ khi descriptor có `replica` và policy bật; trong cửa sổ read-after-write đọc primary. Replica lỗi + `strict_replica=false` → fallback primary + metric; `strict_replica=true` → `503 PLUGIN_DB_REPLICA_UNAVAILABLE` (không âm thầm đọc primary).
- Tenant **DEDICATED**: credential service resolve DB riêng từ catalog; DEDICATED **không** dùng replica shared-tier (thiếu replica riêng → `PLUGIN_DB_DEDICATED_UNAVAILABLE`/`replica_unavailable`). Shared-tier replica không phục vụ tenant DEDICATED.
- Kiểm tra: `pg_isready -p 5433`, `SELECT pg_is_in_recovery()` trả `t`; test write→read-after-write; test replica down.

### 5.6. Prometheus metric và alert

- Core bật `quarkus.micrometer.enabled=true`, `quarkus.micrometer.export.prometheus.enabled=true`, path `/q/metrics`.
- Metric chính (AC-S21-09/11/12): issue/rotate/revoke credential, pool active/wait, query duration, auth failure, core-read/contract read, replica fallback, circuit state, backup run/age, proof denied/attested/token rejected, restore/drill run, health stale, `plugin_db_platform_access_total`.
- Alert bắt buộc: DBA settings job down, backup stale/failed, restore drill overdue/failed, health stale, proof denied, restore failed, secret store/storage/key unavailable, auth failure tăng bất thường.
- Không đưa secret/PII vào label/metric; chỉ mã chuẩn hóa và tenant/plugin id.

## 6. Provisioning schema/role và migration

Thứ tự bắt buộc:

1. Tạo role owner/schema (`<schema>_owner`, `<schema>_app`, `<schema>_backup`, `tenant_<id8>_reader`) và schema `tenant_<id8>_<plugin>`.
2. Tạo bảng/sequence/function trong schema; `ALTER OWNER` sang `<schema>_owner`.
3. Grant/RLS: `<schema>_app` DML/sequence (không `CREATE`, không `TRUNCATE/REFERENCES/TRIGGER`), `<schema>_backup` SELECT, tenant reader `core_read` view.
4. Migration chạy bằng `openerp_provisioner` → `SET LOCAL ROLE openerp_migrator` → `SET LOCAL ROLE <schema>_owner`; advisory lock; một writer.
5. Contract view `api_*_v` owner `openerp_meta`; grant consumer `<consumer_schema>_app`; không grant theo generation.

Kiểm tra owner (trước restore/production):

```sql
SELECT n.nspname, c.relname, c.relkind, pg_get_userbyid(c.relowner) AS owner
FROM pg_class c
JOIN pg_namespace n ON n.oid = c.relnamespace
WHERE n.nspname = 'tenant_<id8>_<plugin>'
ORDER BY c.relkind, c.relname;

SELECT nspname, pg_get_userbyid(nspowner) AS owner
FROM pg_namespace WHERE nspname = 'tenant_<id8>_<plugin>';
```

Object nghiệp vụ phải thuộc `<schema>_owner`; contract view `api_*_v` thuộc `openerp_meta`. Legacy owner `openerp_migrator` → backfill trước, nếu không restore bị chặn `PLUGIN_DB_RESTORE_OWNER_NOT_MIGRATED`.

## 7. Runbook backup

### 7.1. Mở run và nhận descriptor

Plugin gọi `POST /api/v1/internal/plugin-db/{pluginKey}/backup-runs` bằng service token. Core trả `backup_run_id`, `location_uri`, `key_id`, `public_key`, `schema_fingerprint`, `deadline_at`, `retention_until`, role `pbk_*` + password một lần. Không log/copy các secret này.

### 7.2. Chạy `pg_dump` bằng `pbk_*`

```bash
export PGPASSWORD="<from-run-descriptor>"   # shell an toàn, không history; xóa sau run

pg_dump \
  --host="$PGHOST" --port=5432 \
  --username="$PBK_ROLE" --dbname="$PGDATABASE" \
  --format=custom --compress=zstd \
  --schema="$PLUGIN_SCHEMA" \
  --exclude-table='api_*_v' \
  --no-owner --no-privileges \
  --file="$TMP_DIR/plugin.dump"

unset PGPASSWORD
```

- `pbk_*` chỉ SELECT; DML/DDL phải bị từ chối.
- `--schema` là bắt buộc. **`--exclude-table='api_*_v'` không đủ để loại VIEW khỏi dump trên PostgreSQL 16** (runtime TASK-608: view vẫn nằm trong TOC). Sau khi dump phải tạo TOC và lọc bỏ entry `api_*_v` trước restore:
  ```bash
  pg_restore --list "$TMP_DIR/plugin.dump" > "$TMP_DIR/toc.list"
  grep -v ' api_.*_v ' "$TMP_DIR/toc.list" > "$TMP_DIR/toc.filtered.list" || true
  grep -q ' api_.*_v ' "$TMP_DIR/toc.filtered.list" && { echo 'contract view still in TOC'; exit 1; }
  ```
  Manifest ghi `toc_filtered=true`; drill/production restore dùng `-L "$TMP_DIR/toc.filtered.list"`. Contract view do Core quản, không backup/restore bởi plugin.
- Artifact không nằm trong DB/schema/volume bền; temp dir ephemeral.

### 7.3. Mã hóa, checksum, manifest, upload

```bash
age -r "$BACKUP_PUBLIC_KEY" -o "$TMP_DIR/plugin.dump.age" "$TMP_DIR/plugin.dump"
( cd "$TMP_DIR" && sha256sum plugin.dump.age > artifact.sha256 )
```

Manifest tối thiểu: `contract_version`, `backup_id`, tenant/plugin/schema, `format=PG_DUMP_CUSTOM`, `compression=ZSTD`, `encryption=AGE_X25519`, `key_id`, `taken_at`, `schema_fingerprint`, `artifact_sha256`, `artifact_size_bytes`, `table_count`, `tool`, `tool_version`, `pg_version`.

Upload bằng credential create-only do Core cấp (S3/MinIO/filesystem), chỉ vào prefix `tenant_id/plugin_key/backup_id`. Ví dụ provider-neutral:

```bash
# S3 (credential scoped từ run descriptor)
aws s3 cp "$TMP_DIR/plugin.dump.age" "$LOCATION_URI/plugin.dump.age"

# MinIO tương đương
mc cp "$TMP_DIR/plugin.dump.age" "$LOCATION_URI/plugin.dump.age"
```

Không dùng credential rộng quyền, không list/delete ngoài prefix.

### 7.4. Báo complete

```json
{
  "artifact_sha256": "<sha256-hex-64>",
  "manifest_sha256": "<sha256-hex-64>",
  "artifact_size_bytes": 104857600,
  "taken_at": "2026-12-08T10:02:00Z",
  "schema_fingerprint": "<sha256-hex-64>",
  "table_count": 42,
  "tool": "pg_dump",
  "tool_version": "16.16",
  "pg_version": "16.16"
}
```

Core verifier HEAD artifact/manifest, đối chiếu size/checksum/key, retention rồi mới `VERIFIED`. Metadata plugin gửi không được tin; fake checksum/key/location phải fail.

### 7.5. Dọn dẹp

- Xóa `plugin.dump`, `plugin.dump.age`, manifest tạm sau upload/verify (`shred -u` nếu có).
- Kết thúc run: Core terminate backend, drop `pbk_*`, audit `BACKUP_ROLE_REVOKED`.
- Không giữ artifact trên đĩa plugin; không log path chứa secret.

## 8. Runbook restore/drill

### 8.1. Pre-provision target (DBA/ops)

Drill DB/schema phải **tạo trước** khi cấp `prs_*`; `prs_*` không có `CREATE DATABASE`/`CREATE SCHEMA`.

```sql
-- DBA/superuser; không dùng prs_*
CREATE DATABASE <drill_db> OWNER <drill_owner>;
REVOKE CREATE, CONNECT ON DATABASE <drill_db> FROM PUBLIC;
GRANT CONNECT ON DATABASE <drill_db> TO <ops_login_role>;

-- Kết nối <drill_db>
CREATE SCHEMA tenant_<id8>_<plugin> AUTHORIZATION <schema>_owner;
REVOKE CREATE, CONNECT ON DATABASE <drill_db> FROM PUBLIC;
GRANT CONNECT ON DATABASE <drill_db> TO <schema>_app;  -- nếu consumer cần; kiểm tra
```

Production: schema đã tồn tại, owner `<schema>_owner`; **không** drop/create schema trong restore. Đảm bảo `REVOKE CREATE, CONNECT ... FROM PUBLIC` đã áp và mọi login role cần DB có `GRANT CONNECT` tường minh.

### 8.2. Preflight fail-closed

Chạy **target-level** (bước 0, owner/schema/object, `REVOKE PUBLIC`) trước khi tạo `prs_*`; chạy **role-level** (quyền `CREATE`/`CONNECT`, membership `SET`) sau khi tạo role nhưng **trước** khi cấp key/location. Fail target-level → không tạo role; fail role-level → không cấp key.

```sql
-- 0) Catalog trước: DB phải tồn tại (không dựa vào has_database_privilege)
SELECT count(*) FROM pg_database WHERE datname = '<target_db>';                 -- phải 1
SELECT pg_get_userbyid(datdba) FROM pg_database WHERE datname = '<target_db>';  -- <> prs_*
```

- DB thiếu: `has_database_privilege` trên DB không tồn tại **raise SQLSTATE 3D000**, không trả `f`; map thành `PLUGIN_DB_RESTORE_DRILL_UNAVAILABLE`.
- Sau khi tạo `prs_*` (NOLOGIN, `CONNECTION LIMIT 1`, membership `SET TRUE`):

```sql
SELECT has_database_privilege('<prs_role>', '<target_db>', 'CREATE');  -- phải f
SELECT has_database_privilege('<prs_role>', '<target_db>', 'CONNECT'); -- phải t
SELECT nspowner::regrole FROM pg_namespace WHERE nspname = '<schema>'; -- = <schema>_owner
SELECT pg_has_role('<prs_role>', '<schema>_owner', 'SET');             -- phải t
```

- Toàn bộ object nghiệp vụ (bảng/partition/sequence/index/matview/foreign table), function, domain/enum phải owner `<schema>_owner`; contract view `api_*_v` owner `openerp_meta`; nếu legacy owner → `PLUGIN_DB_RESTORE_OWNER_NOT_MIGRATED`.
- Drill schema phải **rỗng**; nếu không → `PLUGIN_DB_RESTORE_SCHEMA_NOT_READY`.
- `prs_*` không member `openerp_migrator`/`openerp_control`/`tenant_<id8>_reader`/schema khác.

### 8.3. Lệnh drill (không `--clean`)

```bash
# Giải mã và xác minh checksum trước khi restore; key một lần từ run descriptor.
age -d -i "$RESTORE_KEY_FILE" -o "$TMP_DIR/plugin.dump" "$TMP_DIR/plugin.dump.age"
( cd "$TMP_DIR" && sha256sum -c artifact.sha256 )

pg_restore \
  --host="$PGHOST" --port=5432 \
  --username="$PRS_ROLE" --dbname="$DRILL_DB" \
  --role="${PLUGIN_SCHEMA}_owner" \
  --no-owner --no-privileges \
  --schema="$PLUGIN_SCHEMA" -L "$TMP_DIR/toc.filtered.list" -j 1 --exit-on-error \
  "$TMP_DIR/plugin.dump"
```

Kỳ vọng: exit 0; row count khớp artifact/manifest; table/sequence/index owner `<schema>_owner`; production fingerprint không đổi. Không dùng `--clean` cho drill; `--exit-on-error` bắt buộc.

### 8.4. Lệnh production restore

**Bước bắt buộc trước restore:** Core drop contract view `api_*_v` (owner `openerp_meta`) trong schema target; nếu không, `--clean` fail `cannot drop table ... because other objects depend on it`. Đây là thao tác metadata Core-owned, có audit `RESTORE_CONTRACT_VIEW_DROP`, không phải dữ liệu tenant.

```bash
pg_restore \
  --host="$PGHOST" --port=5432 \
  --username="$PRS_ROLE" --dbname="$TENANT_DB" \
  --role="${PLUGIN_SCHEMA}_owner" \
  --no-owner --no-privileges \
  --schema="$PLUGIN_SCHEMA" -L "$TMP_DIR/toc.filtered.list" \
  --clean --if-exists --single-transaction --exit-on-error \
  "$TMP_DIR/plugin.dump"
```

- `--schema` + `--role=<schema>_owner` bắt buộc; schema đã tồn tại, object owner `<schema>_owner`; schema OID không đổi.
- `--single-transaction --exit-on-error` bắt buộc cho production: lỗi bất kỳ rollback toàn bộ, không để schema partial; **không** dùng `-j` cùng `--single-transaction`.
- **Cấm** `--clean` thiếu `--schema` (đã tái hiện: drop schema + `permission denied for database`).
- **Cấm** `--no-owner` thiếu `--role` (object owner `prs_*`, `DROP ROLE` fail).
- Không bỏ `--no-owner` để "sửa" ownership; không dùng superuser.

### 8.5. Sau restore: re-grant, reprovision, verify

`--no-privileges` bỏ toàn bộ ACL, nên Core phải:

1. Re-grant `USAGE` schema + `SELECT` cột nguồn cho `openerp_meta` (nếu producer có contract).
2. Re-grant `USAGE` schema + DML bảng/sequence cho `<schema>_app`.
3. Grant `SELECT` contract view cho consumer `<consumer_schema>_app`.
4. Reprovision `api_*_v` owner `openerp_meta`, `security_barrier=true`: owner schema cấp tạm `CREATE` cho `openerp_meta` trong transaction ngắn, tạo view, thu hồi `CREATE`, rồi grant lại consumer; audit `RESTORE_CONTRACT_VIEW_REPROVISION`.
5. Verify bằng role thật trước khi `VERIFIED`.

```sql
SELECT has_table_privilege('<schema>_app', '<schema>.<business_table>', 'SELECT');
SELECT has_table_privilege('<schema>_app', '<schema>.<business_table>', 'INSERT');
SELECT has_table_privilege('<schema>_app', '<schema>.<business_table>', 'UPDATE');
SELECT has_table_privilege('<schema>_app', '<schema>.<business_table>', 'DELETE');
SELECT has_table_privilege('openerp_meta', '<schema>.<source_table>', 'SELECT');
SELECT count(*) FROM <schema>.api_<contract>_v;
```

Thiếu grant/reprovision → `PLUGIN_DB_RESTORE_VERIFY_FAILED`; plugin giữ `RESTORING`/`DEGRADED`; không `ACTIVE`. Nếu restore fail sau khi đã drop view: **không** reprovision trên schema partial; audit `RESTORE_CONTRACT_VIEW_REPROVISION_SKIPPED`, retry/rollback theo runbook.

### 8.6. Kết thúc và cleanup

```sql
SELECT pg_terminate_backend(pid)
FROM pg_stat_activity WHERE usename = '<prs_role>';

REVOKE ALL ON DATABASE <target_db> FROM <prs_role>;
DROP ROLE <prs_role>;

-- Drill only, sau khi verify và lưu evidence; kết nối DB khác khi drop
DROP DATABASE <drill_db>;
```

Thứ tự bắt buộc: terminate → revoke database grant → drop role. Không drop role trước khi revoke (dependency). `DROP DATABASE` phải chạy từ session không kết nối vào `<drill_db>`. Audit `RESTORE_ROLE_REVOKED`, `RESTORE_*`; xóa artifact/decrypted temp.

## 9. Backup proof gate và attestation (M-07)

### 9.1. Khi nào cần proof

Các thao tác phá hủy phải gọi `core_meta.op_assert_backup_proof(...)` trong transaction DDL trước khi chạy:

| Operation | Ví dụ |
| :--- | :--- |
| `DROP_SCHEMA` | Gỡ plugin có drop schema |
| `ALTER_SCHEMA` | Migration phá hủy cấu trúc |
| `UNINSTALL` | Gỡ plugin |
| `MIGRATION_DESTRUCTIVE` | Migration khai báo `destructive=true`/`requires_backup=true` |

Drop/reprovision contract view `api_*_v` là metadata Core-owned, **không** cần proof token và không thay thế preflight restore; proof gate áp cho DDL phá hủy dữ liệu tenant.

### 9.2. Luồng verifier

1. `PluginDbBackupProofService` kiểm backup `VERIFIED`/`RESTORED`, scope/freshness/retention, `schema_fingerprint` hiện tại.
2. HEAD artifact + manifest tại `location_uri`; đối chiếu `artifact_size_bytes`; tính lại SHA-256/storage digest; kiểm `key_id` `ACTIVE`.
3. Đạt → gọi `op_issue_backup_proof_attestation` qua `SET LOCAL ROLE openerp_verifier`, phát token 256-bit, lưu `token_hash`, TTL mặc định 300 giây (min 60/max 900), audit `BACKUP_PROOF_ATTESTED`.
4. Gate consume token một lần trong transaction DDL; kiểm scope/operation/fingerprint/checksum/key; audit `BACKUP_PROOF_CHECK`; deny ghi `BACKUP_PROOF_DENIED` bằng transaction riêng.

**Không có endpoint HTTP cấp proof token cho plugin.** Token chỉ trong bộ nhớ Core service; không log/response/DB. Không có bypass cho platform admin trong Sprint 21.

### 9.3. Xử lý khi bị chặn

| Mã | Hành động |
| :--- | :--- |
| `PLUGIN_DB_BACKUP_PROOF_REQUIRED` | Tạo backup mới, verify `VERIFIED`, xin attestation mới |
| `_TOKEN_REQUIRED`/`_TOKEN_EXPIRED`/`_TOKEN_CONSUMED`/`_TOKEN_MISMATCH` | Không tái sử dụng token; yêu cầu proof mới đúng operation/scope |
| `_STALE` | Backup quá `proof_max_age_hours` (mặc định 24); backup mới |
| `_EXPIRED` | Backup hết retention; backup mới |
| `_CHECKSUM_MISMATCH`/`_UNVERIFIABLE` | Artifact/metadata/key không khớp; điều tra storage, làm lại backup |
| `_MISMATCH` | Schema fingerprint đổi; điều tra drift trước khi DDL |

Không hạ chuẩn sang backup không mã hóa/không proof. Ngoại lệ rollback khẩn cấp toàn hệ thống theo incident cần quyết định mới, ngoài Sprint 21.

## 10. Rotation và revoke credential

### 10.1. Rotation định kỳ

1. Job tìm credential `ACTIVE` sắp hết hạn (`expires_at - now < rotation-lead`, mặc định 180 giây).
2. Tạo generation mới `pdb_*` qua `openerp_control`, `NOLOGIN`; grant membership `<schema>_app` + `tenant_<id8>_reader`; set GUC user-settable; binding `PENDING_DBA`.
3. DBA settings job áp SUSET → `APPLIED`; Core `ALTER ROLE ... LOGIN`, ghi secret, credential/binding `ACTIVE`.
4. Generation cũ `ROTATING`, `VALID UNTIL = now + grace`; sau grace terminate + drop role.

Contract view đã grant cho role ổn định `<schema>_app`; **không** grant lại theo generation.

### 10.2. Revoke

Kích hoạt khi plugin `DISABLED`/`UNINSTALLED`, tenant lock hoặc phát hiện leak:

```sql
-- Core chạy qua SET LOCAL ROLE openerp_control; DBA chỉ break-glass có audit
ALTER ROLE <pdb_role> VALID UNTIL 'now';
SELECT pg_terminate_backend(pid) FROM pg_stat_activity WHERE usename = '<pdb_role>';
-- Sau grace: DROP ROLE <pdb_role>;
```

- Xóa secret; mapping/credential `REVOKED`; audit.
- Revoke contract view: `REVOKE SELECT ON <contract_view> FROM <consumer_schema>_app` + terminate connection consumer; row grant `REVOKED`; audit.
- `VALID UNTIL` chỉ kiểm lúc login; connection đang mở/local socket `trust` bỏ qua. Production bắt buộc `scram-sha-256`/mTLS và terminate khi revoke.
- Kiểm tra sau revoke: kết nối mới fail `28P01`/`28000`; `op_plugin_tenant()` không còn trả tenant; view Core trả 0 dòng.

### 10.3. Manual rotate/revoke qua API

- `POST /api/v1/platform/plugins/{pluginKey}/tenants/{tenantId}/db-credentials/rotate` — quyền `core:plugin:credential:manage`.
- `POST /api/v1/platform/plugins/{pluginKey}/tenants/{tenantId}/db-credentials/revoke` — cùng quyền.
- `GET /api/v1/platform/plugins/{pluginKey}/db-credentials` — `core:plugin:read`, trả masked.

Không copy password từ response vào ticket/log. Response rotate/revoke không chứa secret ngoài descriptor issue.

### 10.4. Issue credential lần đầu và rollout mode từng plugin

**Issue (khi plugin `ACTIVE`):** Core verify token/ledger/policy → tạo `pdb_*` `NOLOGIN` qua `SET LOCAL ROLE openerp_control` → binding `PENDING_DBA` → DBA settings job áp SUSET → `APPLIED` → `ALTER ROLE ... LOGIN` + ghi secret + credential `ACTIVE` → trả descriptor `no-store`. Thiếu `APPLIED` → `PLUGIN_DB_LOG_SETTINGS_PENDING` (fail-closed), không cấp descriptor.

**Rollout mode theo từng plugin (không big-bang):**

| Bước | Lệnh/điều kiện | Rollback |
| ---: | :--- | :--- |
| 1 | `GATEWAY` (mặc định), credential `ACTIVE`, backup/proof sẵn sàng | — |
| 2 | `POST .../data-access-mode {"mode":"SHADOW_READ"}`; theo dõi `fallback=0`, `mismatch=0` | Đặt lại `GATEWAY` |
| 3 | Canary read đạt; `POST .../data-access-mode {"mode":"DIRECT"}` | `GATEWAY` + `direct-enabled=false` |
| 4 | Direct write chỉ sau canary read + write test + backup proof/restore drill (Q13) | `GATEWAY`; giữ schema/backup |
| 5 | Sự cố diện rộng → rollback `GATEWAY`/kill switch toàn cục | Không drop schema/role ngay |

- Mỗi lần đổi mode: preflight (manifest `database.access=DIRECT`, contract view/grant đủ, credential cấp được, không migration/rotation đang chạy) + audit **`MODE_CHANGE`** trong `core_meta.plugin_db_audit`; ghi `previous_mode`/`mode`/`updated_by`.
- Fail-closed: mode lạ/không hợp lệ → giữ `GATEWAY`; Core `openerp.plugin.db.direct-enabled=false` ép `GATEWAY`; thiếu preflight → `PLUGIN_DB_PREFLIGHT_FAILED`/`PLUGIN_DB_MODE_INVALID`, không đổi mode.
- Khi rollback: đóng/evict pool direct, giữ credential/backup/audit; dữ liệu không đổi; không migrate ngược.
- Không bật `DIRECT` cho 9/9 plugin trong một lần; theo dõi metric/alert của từng plugin trước khi sang plugin kế tiếp.

## 11. Health, metric và alert

| Hạng mục | Giá trị |
| :--- | :--- |
| Plugin push | `PUT /api/v1/internal/plugin-db/{pluginKey}/health`, chu kỳ mặc định 60 giây |
| Staleness | `stale_after = reported_at + 180` giây (3 chu kỳ); cấu hình được |
| Aggregate | Thiếu report/stale → `UNKNOWN`/`DEGRADED`; không giữ `UP` |
| Core readiness | Không phụ thuộc plugin DB; `/q/health/plugin-db-control` chỉ control plane |
| Tenant status | `GET /api/v1/tenant/plugins/{pluginKey}/database` (không secret) |

Alert bắt buộc:

- Backup stale/failed, restore drill quá hạn/failed.
- Health stale, proof denied, restore failed.
- DBA settings job down, secret store down, storage/key unavailable.
- Credential auth failure tăng bất thường, leak detection.

Metric chính: issue/rotate/revoke, pool active/wait, query duration, auth failures, core-read/contract read, replica fallback, circuit state, backup runs/age, proof denied/attested/token rejected, restore/drill runs, health stale.

## 12. Troubleshooting

| Triệu chứng/mã | Nguyên nhân thường gặp | Hành động |
| :--- | :--- | :--- |
| `PLUGIN_DB_LOG_SETTINGS_PENDING` | DBA settings job chưa áp/`PENDING_DBA` quá deadline | Kiểm tra job, hàng đợi, allowlist role; không tự `ALTER ROLE ... LOGIN` |
| `PLUGIN_DB_PROVISIONER_NOT_READY` | Thiếu `openerp_provisioner`, sai membership/password, search_path | Chạy lại bootstrap mục 3; verify `pg_has_role`; không migration |
| `PLUGIN_DB_CONNECTION_UNAVAILABLE` | DB down, TLS/auth sai, DB không tồn tại (`3D000`) | Kiểm tra endpoint, cert, `pg_hba`, DNS; role/DB tồn tại |
| `PLUGIN_DB_IDENTITY_MISMATCH` | PgBouncer transaction pooling/role mapping sai, descriptor lệch tenant | Dùng direct endpoint/session pooling; kiểm `session_user`/`op_plugin_tenant()` |
| `PLUGIN_DB_PERMISSION_DENIED` (`42501`) | DDL runtime, sai schema, thiếu grant | Dùng migration; kiểm grant `<schema>_app`; không cấp `CREATE` |
| `PLUGIN_DB_ROW_LIMIT_EXCEEDED` | Query không `LIMIT`, thiếu index | Thêm `LIMIT`/index; không tăng limit tùy tiện |
| `PLUGIN_DB_QUOTA_EXCEEDED` (`53300`) | Pool/`CONNECTION LIMIT`/quota | Giảm pool, kiểm connection leak, policy |
| `PLUGIN_DB_TIMEOUT` (`57014`) | `statement_timeout`/lock | Tối ưu query; không tắt timeout |
| `PLUGIN_DB_REPLICA_UNAVAILABLE` | Replica down + `strict_replica=true` | Sửa replica hoặc policy fallback có duyệt |
| `PLUGIN_DB_CREDENTIAL_EXPIRED` | Descriptor hết hạn, pool giữ quá lâu | Xóa pool/evict; issue generation mới |
| `PLUGIN_DB_BACKUP_VERIFY_FAILED` | Checksum/size/location/key/fingerprint lệch | Làm lại backup; kiểm storage/key |
| `PLUGIN_DB_BACKUP_KEY_UNAVAILABLE` | `key_id` không `ACTIVE`/secret store lỗi | Kích hoạt/rotate key; kiểm secret store |
| `PLUGIN_DB_BACKUP_STORAGE_UNAVAILABLE` | S3/MinIO/FS lỗi hoặc credential hết hạn | Kiểm storage/credential scoped; không hạ chuẩn |
| `PLUGIN_DB_RESTORE_DRILL_UNAVAILABLE` | Drill DB không tồn tại (`3D000`) | Pre-provision DB/schema; không dùng `prs_*` tạo DB |
| `PLUGIN_DB_RESTORE_SCHEMA_NOT_READY` | Schema thiếu/không rỗng/owner sai | Pre-provision đúng; drill schema rỗng |
| `PLUGIN_DB_RESTORE_OWNER_NOT_MIGRATED` | Object legacy owner `openerp_migrator`/khác | Backfill owner `<schema>_owner`; chặn restore đến khi xong |
| `PLUGIN_DB_RESTORE_ROLE_UNAVAILABLE` | `prs_*` thiếu membership `SET`, CONNECT, settings chưa `APPLIED` | Tạo lại qua control plane; kiểm preflight |
| `PLUGIN_DB_RESTORE_VERIFY_FAILED` | Thiếu re-grant/reprovision view/Entity Registry | Giữ `RESTORING`/`DEGRADED`; re-grant/reprovision; không activate |
| `cannot drop table ... depends on` | Contract view chưa drop trước `--clean` | Core drop `api_*_v` rồi retry |
| `permission denied for database` khi restore | `--clean` thiếu `--schema` hoặc `prs_*` tạo schema | Dùng đúng lệnh mục 8.3/8.4; không dùng `--clean` không `--schema` |
| `DROP ROLE prs_*` fail | Object còn owner `prs_*`, còn DB grant/connection | Kiểm owner, terminate, revoke DB grant rồi drop |
| PgBouncer `SASL authentication failed` | `auth_file`/`auth_query` không có role `pdb_*`, transaction pooling | Cấu hình session + `auth_query`; hoặc dùng direct endpoint |
| Proof token denied | Thiếu/stale/reuse/mismatch/checksum/key | Xem bảng mục 9.3; tạo backup mới; không override |

Khi điều tra, chỉ dùng metadata/audit đã mask; không dump bảng credential/secret hoặc connection string vào log/ticket.

## 13. Rollback và incident

| Tình huống | Hành động | Không làm |
| :--- | :--- | :--- |
| Direct mode lỗi diện rộng | `plugin.data.mode=GATEWAY` và/hoặc `openerp.plugin.db.direct-enabled=false`; giữ schema/backup | Không drop schema/role ngay |
| Credential leak | Revoke qua control plane, terminate, rotate; audit/leak job | Không chỉ đổi password thủ công |
| Restore fail | Giữ `RESTORING`/`DEGRADED`, consumer fail-closed; retry/restore backup `VERIFIED`; không activate | Không reprovision view trên schema partial |
| Proof gate chặn DDL | Tạo backup mới + attestation; điều tra storage/key/fingerprint | Không bypass gate |
| Storage/key outage | Fail-closed; alert; chờ hạ tầng | Không backup không mã hóa/không proof |
| Rollback phiên bản plugin | Restore backup `VERIFIED` + verify + reissue credential; giữ audit | Không drop schema dữ liệu tenant |

Đầu mối hỗ trợ: DBA/ops (DB/role/storage/key), platform admin (credential/mode), plugin team (dữ liệu/backup/restore semantics), QA (evidence/TR). Ghi timeline + audit ID vào incident; không ghi secret.

### 13.1. M-12 Phương án B — ops replay khi late-success

Bối cảnh (`CONF-S21-001` 1.3 A1, DES-ARCH §16.11): giữ 4 trạng thái settlement (`PENDING`/`APPLIED`/`FAILED`/`NOT_FOUND`), **không** mở `LATE_APPLIED`, **không** tự đổi `FAILED -> OK`. Cấu hình bắt buộc: `openerp.cross-plugin-write.ack-timeout-seconds=1800` > ngân sách retry/DLQ ~1055s (`max-attempts=8`, backoff, `retry-lease-seconds`, dispatch timeout).

- **Startup fail-closed:** ack-timeout phải > tổng retry/DLQ + margin; nếu cấu hình thấp hơn, Core từ chối khởi động (`fail-closed`), không chạy với cửa sổ late-success rộng.
- **Bước 1 — Phát hiện:** alert `CrossPluginWriteAckTimeout` + `plugin_operation_logs` (`operation=CROSS_PLUGIN_WRITE`, `step=ACK_TIMEOUT`, `result=FAILED`, `event_id`, `idempotency_key`, `tenant_id`, `target_plugin`).
- **Bước 2 — Đối chiếu inbox:** kiểm `plg_<target>_cross_plugin_inbox` theo `event_id` hoặc `(tenant_id, idempotency_key)`.
  - Đã có row inbox → **không ghi trùng**; ghi audit vận hành reconcile; hướng dẫn tenant kiểm bản ghi đích hoặc dùng flow sửa/bù có audit.
  - Chưa có row inbox → replay event qua DLQ/`CrossPluginWriteTargetDispatcher` với đúng `event_id`/`idempotency_key` gốc qua `CrossPluginWriteTargetApplier`; target inbox ghi tối đa một lần.
- **Bước 3 — Audit & kiểm chứng:** audit `CROSS_PLUGIN_WRITE` (`actor_id`, `trace_id`, `event_id`, kết quả inbox check); xác nhận không bản ghi trùng; alert đóng.
- Residual đã chấp nhận (`R-S21-19`): nếu response mất ở lần cuối sau retry/DLQ, target có thể đã có data trong khi form giữ `FAILED`; bắt buộc cảnh báo + ops replay có kiểm soát. Không dùng residual để bỏ qua QA; nếu mất event/không read-repair được vẫn Fail.
- Không log payload/PII; chỉ field name/ID.

### 13.2. S-30 — rollback `PROXY` legacy (trước P4)

Theo `CONF-S21-001` 1.3 A3, target plugin (`employee`, `catalog`) triển khai endpoint legacy `POST /api/v1/{pluginId}/internal/entity-write` để drill rollback `T21-08` khi `entity-write-proxy-retired=false`.

- **D-20 (Wave 5 hotfix):** target path là plugin-scoped — `employee` → `POST /api/v1/employee/internal/entity-write`, `catalog` → `POST /api/v1/catalog/internal/entity-write`. Đường cố định cũ `POST /api/v1/internal/entity-write` đã bỏ vì on-prem in-process nạp cả 9 plugin vào một JVM, hai plugin khai báo cùng JAX-RS path làm Quarkus từ chối build bundle. Core public API **không đổi**: `POST /api/v1/internal/entity-write/{pluginId}`.
- Cờ: `openerp.plugin.data.entity-write-proxy-retired=false` (mặc định) → Core `InternalEntityWriteProxyResource` forward tới `/api/v1/{pluginId}/internal/entity-write` của target; `form.entity-write.mode=PROXY` dùng đường này.
- Target xử lý idempotent qua `plg_<plugin>_cross_plugin_inbox` (theo `(tenant_id, idempotency_key)`) + validate M-11; chuyển `PROXY <-> OUTBOX` không ghi trùng.
- Endpoint **luôn** bị gateway/in-process gate chặn từ bên ngoài (`403 PLUGIN_RUNTIME_PATH_FORBIDDEN`) ở cả hai dạng path cũ `/api/v1/internal/entity-write` và pattern mới `/api/v1/*/internal/entity-write`; chỉ Core dispatch gọi được.
- Retire sau P4: bật `openerp.plugin.data.entity-write-proxy-retired=true` → Core proxy và endpoint legacy target trả `410 ENTITY_WRITE_PROXY_RETIRED`; xóa code sau khi xác nhận không còn consumer.
- Drill `T21-08`: `PROXY` ghi đúng một lần; bật retired → 410; `OUTBOX` không gọi proxy.

## 14. Residual risk (đã ghi nhận, không phủ nhận)

- Plugin backup thiếu/sai nghĩa dù checksum pass; giảm thiểu bằng fingerprint/table count, restore drill, audit/alert. Trách nhiệm chính thuộc plugin; Core/ops hỗ trợ điều tra.
- Mất/hỏng key → không restore; cần key version/escrow/rotate + drill.
- Storage misconfig hoặc plugin xóa sớm; giảm thiểu create-only credential, immutable/versioning, retention do Core.
- Restore role window ngắn nhưng vẫn là bề mặt rủi ro; TTL/one connection/schema-only owner/audit.
- Storage outage chặn DDL phá hủy (fail-closed) → downtime có kiểm soát.
- M-06: drill DB/schema/owner phụ thuộc DBA/ops pre-provision; thiếu → drill fail-closed, không cấp `prs_*`/key. Production restore cần owner backfill.
- M-07: artifact bị xóa **sau** HEAD và trong TTL ≤300 giây có thể không bị gate phát hiện; giảm thiểu TTL ngắn, storage immutable, delete chỉ Core retention, audit/alert.
- `log_statement='all'` ghi literal SQL có thể chứa PII; `log_parameter_max_length=0` chỉ bảo vệ bind. Bắt buộc parameterized SQL, che/mã hóa log sink, retention/redaction; không tuyên bố "không log PII".
- PgBouncer transaction pooling **không hỗ trợ**; `session` + `auth_query` là cấu hình bắt buộc nhưng phải có evidence `TR-S21-001` mới tuyên bố PASS.
- A1/M-12 residual hẹp (`R-S21-19`): late-success sau ack-timeout 1800s chỉ xử lý bằng ops replay có kiểm soát; không tự `FAILED -> OK`, không `LATE_APPLIED`.
- S-30 legacy endpoint (`/api/v1/{pluginId}/internal/entity-write`) là bề mặt tấn công tạm thời tới P4; đã bị public gate chặn cả pattern cũ và mới (`403 PLUGIN_RUNTIME_PATH_FORBIDDEN`) và phải retire (`410`) sau P4.
- Trust boundary: plugin semi-trusted; superuser/Core DB admin độc hại ngoài mô hình đe dọa.

## 15. Checklist trước production

- [ ] Bootstrap role/membership/GUC chạy idempotent; verify `pg_roles`/`pg_auth_members`/`pg_database`.
- [ ] `REVOKE CREATE, CONNECT ... FROM PUBLIC` đã áp; mọi login role cần DB có `CONNECT` tường minh.
- [ ] DBA settings job chạy, có alert; deadline/allowlist đúng.
- [ ] Endpoint direct/TLS/network policy đúng; PgBouncer `session` + `auth_query` cổng 6432 đã test và có evidence.
- [ ] MinIO/S3 bucket `openerp-plugin-backups` versioning/immutable; Vault KV v2 8200 fail-closed; replica 5433 + DEDICATED routing đã test.
- [ ] Prometheus `/q/metrics` scrape + alert rule DBA/backup/health/proof/restore đã load.
- [ ] Migration/owner/contract view đúng; legacy owner đã backfill.
- [ ] Backup run thật: `pg_dump` exit 0, D-19 TOC filter 0 `api_*_v`, artifact mã hóa/checksum, verifier `VERIFIED`.
- [ ] Restore drill pre-provisioned: exit 0, không `--clean`, đúng row/owner/fingerprint, cleanup role/DB rc=0.
- [ ] Production restore diễn tập: `--clean --if-exists --single-transaction --exit-on-error --role=<schema>_owner --schema`, drop/reprovision `api_*_v`, re-grant ACL, verify bằng role thật.
- [ ] Proof gate test: thiếu token/stale/mismatch/checksum/key → chặn; token dùng lại bị consume.
- [ ] Rotation/revoke và issue: credential cũ fail, mới hoạt động; contract revoke mất quyền ngay; mode `MODE_CHANGE` audit đủ.
- [ ] Mode rollout từng plugin `GATEWAY → SHADOW_READ → DIRECT → GATEWAY`; shadow fallback/mismatch=0 trước `DIRECT`.
- [ ] M-12: `ack-timeout=1800s` > retry/DLQ, startup fail-closed, ops replay kiểm inbox + audit + alert.
- [ ] S-30: `PROXY` rollback một lần + `410` khi `entity-write-proxy-retired=true`; public gate trả `403 PLUGIN_RUNTIME_PATH_FORBIDDEN`.
- [ ] Health/alert/metric hiển thị; stale không giữ `UP`; log retention/redaction không secret/PII.
- [ ] Không secret trong docs/log/image/screenshot; leak scan 0.
- [ ] UI Sprint 21 N/A có lý do; không tạo ảnh giả.

## 16. UI Sprint 21 — N/A

Sprint 21 không có màn hình/route/component/i18n/`id` mới. Backup/restore/health vận hành qua API/CLI/control plane; tenant xem trạng thái qua API. Vì vậy runbook này **không có ảnh nghiệm thu UI** và không được tạo ảnh giả. Nếu mở UI sau, cần `DES-UI` riêng và tuân thủ UI/UX standards.

## 17. Tham chiếu

- [CONF-S21-001 — scope/AC](../sprints/sprint_21_plugin_direct_db/04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) **1.3**.
- [DES-DB-S21-001 — role/grant/backup/restore/audit/contract view](../sprints/sprint_21_plugin_direct_db/06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) **0.12**.
- [DES-ARCH-S21-001 — runtime/config/backup flow/M-12](../sprints/sprint_21_plugin_direct_db/06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) **0.12**.
- [DES-API-S21-001 — connection/backup/restore/health API](../sprints/sprint_21_plugin_direct_db/06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) **1.4**.
- [ADR-S21-001 — access model](../sprints/sprint_21_plugin_direct_db/05_solutions/02_ADR-S21-001_plugin_db_access_model.md) **0.9**; [ADR-S21-002 — credential/migration ownership](../sprints/sprint_21_plugin_direct_db/05_solutions/03_ADR-S21-002_credential_migration_ownership.md) 0.8; [ADR-S21-003 — protocol disposition](../sprints/sprint_21_plugin_direct_db/05_solutions/04_ADR-S21-003_protocol_disposition_rule_amendment.md) **1.2**.
- [REV-S21-001 — independent design review](../sprints/sprint_21_plugin_direct_db/09_review/01_REV-S21-001_independent_design_review.md) **1.6**.
- [Developer guide direct DB](../08_developer_guides/plugin_db_direct_access_guide.md).
- [Plugin Manager infrastructure](plugin_manager_infrastructure_guide.md).
- [`docker-compose.yml`](../../docker-compose.yml); [`04-create-plugin-db-roles.sql`](../../docker/postgres/init/04-create-plugin-db-roles.sql); [`06-pgbouncer-auth.sql`](../../docker/postgres/init/06-pgbouncer-auth.sql); [`pgbouncer.ini`](../../docker/pgbouncer/pgbouncer.ini).
- Harness QA: [`run_q13_backup_restore_health_e2e.ps1`](../../scripts/qa/s21/run_q13_backup_restore_health_e2e.ps1), [`run_t21_3container_e2e.ps1`](../../scripts/qa/s21/run_t21_3container_e2e.ps1), [`verify_views_security.sql`](../../scripts/qa/s21/verify_views_security.sql).
