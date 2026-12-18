# ADR-S21-002 — Credential, Datasource Và Ranh Giới Sở Hữu Schema/Migration

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | ADR-S21-002 / Architecture Decision Record / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Trạng thái / phiên bản / cập nhật | **Draft — Proposed, Pending PM đối soát + reviewer độc lập re-check; KHÔNG Design ready, KHÔNG Approved** — 1.0 (0.9.1) thống nhất catalog `code` fail-closed và trỏ probe replica lag theo ADR-S21-004 §7.1.1 (F-04/F-05); 0.9 siết fail-closed phục hồi/replica + Entity Registry; credential lifecycle, backup proof gate, migration ownership giữ nguyên 0.8 / 1.0 / 2026-12-14 |
| Owner / reviewer | `sdlc-architect` / `sdlc-pm` đối soát; reviewer kỹ thuật độc lập **Pending re-check `REV-S21-003` 1.1**; Design ready **Pending** |
| Đầu vào | [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) 1.1 Q3/Q4/Q9/Q10/Q12/Q13/Q14; [SOL-S21-001](./01_SOL-S21-001_plugin_direct_db_solution.md) 0.8; [REV-S21-001](../09_review/01_REV-S21-001_independent_design_review.md) 1.3; [HANDOFF-S21-009](./07_HANDOFF-S21-009_architect_0_8_s25_s26.md) 1.0; [HANDOFF-S21-005](./06_HANDOFF-S21-005_architect_0_7_s23_s24.md) 1.0; [HANDOFF-S21-004](./05_HANDOFF-S21-004_architect_0_6_remediation.md) 1.2; [HANDOFF-S21-002](./00_HANDOFF-S21-002_sdlc_architect_work_order.md) 1.9 (lịch sử); [ADR-S20-002](../../sprint_20_one_click_onpremise/05_solutions/03_ADR-S20-002_plugin_inprocess_vs_container.md); [ADR-S19-005](../../sprint_19_platform_hardening/05_solutions/07_ADR-S19-005_database_per_tenant_jpa_routing.md); baseline `develop` `86198b68` |
| Đọc trước / đọc tiếp | [ADR-S21-001](./02_ADR-S21-001_plugin_db_access_model.md) / [ADR-S21-003](./04_ADR-S21-003_protocol_disposition_rule_amendment.md) · [DES-API-S21-001](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) · [DES-DB-S21-001](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) · [DES-ARCH-S21-001](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) |

> [!IMPORTANT]
> **ADR Proposed, chưa duyệt.** Q13–Q14 đã được người dùng chốt tại `CONF-S21-001` 1.1. Q13: **plugin tự backup/restore/health schema/DB của mình; Core cấp hạ tầng, giữ backup proof gate + audit metadata, không sở hữu nội dung backup**; plugin dùng role/schema được cấp, không superuser; residual risk đã được chấp nhận. Q14: E2E + chứng minh bảo mật runtime + một `TR-S21-001` canonical (chuẩn bước 08, chưa phải bằng chứng hiện tại). Bản 0.6 đóng **M-06** theo evidence runtime: `pg_restore` drill + production phải có `--role=<schema>_owner` (giữ `--no-owner --no-privileges --schema`); production drop/reprovision contract view `api_*_v` + re-grant ACL sau restore; preflight owner/membership/PUBLIC; `DROP ROLE prs_*` thành công. **M-07** giữ 0.5 (không thiết kế lại): proof gate bắt buộc attestation/token ngắn hạn do Core verifier phát sau khi HEAD storage/checksum/key; không tin metadata backup đơn thuần. Bản 0.7 đóng **S-23** (grant `USAGE, SELECT` sequence audit + policy audit INSERT/SELECT cho `openerp_verifier`; giữ `VERIFIER_ROLE_USED` ghi trực tiếp bằng verifier) và **xác nhận S-24** (catalog `pg_database` trước `has_database_privilege`; DB thiếu raise `3D000` → `PLUGIN_DB_RESTORE_DRILL_UNAVAILABLE`, V-API-32); actual PostgreSQL 16.16 tại `06_designs/db/evidence_0_7/`. Bản 0.8 đóng **S-26**: 3 action contract view là action first-class trong CHECK/enum, `action varchar(64)` + migration idempotent; `detail.error_code` chỉ là mã lỗi gốc, không thay `action`; actual tại `06_designs/db/evidence_0_8/`. Bản 0.8 cũng sửa **S-25** refs. Không tự sửa rule; nội dung rule nằm tại [ADR-S21-003](./04_ADR-S21-003_protocol_disposition_rule_amendment.md). ADR này không thay đổi hành vi Sprint 20 khi cờ direct tắt; không sửa file Sprint 20.

## 1. Bối cảnh

### 1.1. Hiện trạng credential/datasource

| Thành phần | Hiện trạng | Bằng chứng |
| :--- | :--- | :--- |
| Schema/role | `TenantDatasourceService` tạo schema `tenant_<id8>_<plugin>` và role `<schema>_app`; container `LOGIN`, in-process `NOLOGIN`; `GRANT USAGE, CREATE ON SCHEMA`; `GRANT ALL PRIVILEGES ON ALL TABLES/SEQUENCES`; `REVOKE ALL ON SCHEMA public`. | TenantDatasourceService.java (path lịch sử: `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/datasource/TenantDatasourceService.java`, đã xóa trong Sprint 22) |
| Password | Container mode sinh password mỗi lần deploy bằng `SecureRandom`, trả trong `TenantDatasource` record; không lưu secret store. In-process dùng `NOLOGIN` + `SET LOCAL ROLE`. | `TenantDatasourceService.ensureDatasource`; [ADR-S20-002](../../sprint_20_one_click_onpremise/05_solutions/03_ADR-S20-002_plugin_inprocess_vs_container.md) D-04 |
| Runtime | Một container/plugin/version phục vụ nhiều tenant (`SAAS`); `SINGLE_COMPANY` nạp in-process cùng Core. | ADR-S20-002 |
| Datasource Core | `quarkus.datasource` primary + `quarkus.datasource.read` replica; plugin không có datasource. | [application.properties](../../../../src/backend/src/main/resources/application.properties) dòng 24–29, 238–243 |
| Tenant DB tier | `tenant_database_registry` hỗ trợ `SHARED`/`DEDICATED`; `DedicatedTenantDatasourceFactory` tạo pool riêng; profile `dedicated-jpa` opt-in. | [ADR-S19-005](../../sprint_19_platform_hardening/05_solutions/07_ADR-S19-005_database_per_tenant_jpa_routing.md) |
| Credential registry | `plugin_credentials` hiện dùng cho registry/image credential, không phải DB credential. | [V3.0.0](../../../../src/backend/src/main/resources/db/migration/V3.0.0__plugin_manager_schema.sql) mục 5 |
| Snapshot/backup hiện hành | `PluginSnapshotService` chạy `pg_dump`/`psql` bằng credential datasource của **Core** (không phải role plugin), lưu qua `ArtifactStorage`; dùng cho pre-upgrade/rollback nội bộ, không có proof metadata/tenant-scope/checksum gate theo Q13. Trong luồng upgrade, snapshot được gọi **sau** `migrationExecutor.migrate` nên không phải backup trước thay đổi. | PluginSnapshotService.java (path lịch sử: `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/service/PluginSnapshotService.java`, đã xóa trong Sprint 22); PluginLifecycleService.java (path lịch sử: `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/service/PluginLifecycleService.java`, đã xóa trong Sprint 22) dòng 496–505 |
| Backup hạ tầng hiện có | `backup_runs`/`upgrade_runs` của Sprint 20 lưu metadata backup **toàn deployment**, không phải backup schema plugin theo tenant. | [V10.3.2](../../../../src/backend/src/main/resources/db/migration/V10.3.2__backup_upgrade_runs.sql) |

### 1.2. Vấn đề

1. Một runtime plugin phục vụ nhiều tenant; nếu giữ một credential toàn cục, plugin đọc chéo tenant. Nếu tạo process/container per tenant, trái Q12.
2. Credential hiện sinh mỗi lần deploy, không có TTL/rotation/revocation, không có secret store; không đáp ứng Q4/Q10.
3. Role `<schema>_app` hiện có `CREATE` trên schema và `ALL PRIVILEGES`; không đáp ứng Q6/AC-S21-07 (runtime không DDL).
4. In-process `NOLOGIN` + `SET LOCAL ROLE` không dùng được cho plugin tự mở kết nối JDBC; cần login role ngắn hạn nhưng không phá Sprint 20.
5. Read replica, quota, health chưa có cho plugin direct.
6. Backup/restore hiện do Core chạy bằng credential Core, không dùng role plugin, không có metadata proof theo tenant/schema/checksum/thời điểm; không đáp ứng Q13 và không đủ chặn DROP/ALTER/gỡ plugin.

### 1.3. Ràng buộc

- Q3: credential per `(tenant, plugin)`, chọn theo request đã xác thực, không cache toàn cục.
- Q4: Core cấp động + secret manager/Vault; TTL/rotation/thu hồi; cấm config tĩnh.
- Q9: ghi primary, đọc replica có kiểm soát, read-after-write.
- Q10: audit/quota/timeout/leak detection.
- Q12: SaaS multi-tenant + in-process; không thêm hạ tầng per-tenant.
- Q5/Q6: Core sở hữu schema/role/history; runtime không DDL.
- Q13: plugin tự backup/restore/health; Core cấp hạ tầng + backup proof gate/audit metadata; role được cấp, không superuser; residual risk đã chấp nhận.
- Q14: E2E + chứng minh bảo mật runtime + một `TR-S21-001` canonical; không thay thế reviewer độc lập.

## 2. Quyết định

### 2.1. Đơn vị credential

**Một credential = một role login ngắn hạn cho một `(tenant, plugin)` generation.**

| Thành phần | Giá trị |
| :--- | :--- |
| Đơn vị | `(tenant_id, plugin_key)`; mỗi generation một role login mới. |
| Role ổn định | `<schema>_app` — `NOLOGIN` (in-process/khuyến nghị; container legacy có thể `LOGIN` để giữ hành vi Sprint 20), giữ grant DML; legacy gateway/in-process `SET LOCAL ROLE`. |
| Role login | `pdb_<tenant8>_<pluginhash8>_<generation8>` — tạo `NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE INHERIT CONNECTION LIMIT <n> VALID UNTIL '<ts>'`; chỉ `LOGIN` sau khi `settings_status=APPLIED` (DBA đã áp GUC SUSET). |
| Membership | Member của `<schema>_app` và `tenant_<id8>_reader`; **không** member role khác, **không** member `openerp_control`. |
| Owner | Không sở hữu bảng/schema/sequence. |
| Secret | Sinh bởi Core, lưu secret store (Vault/encrypted DB), chỉ trả một lần trong descriptor; không log. |
| Generation | Tăng đơn điệu; mapping cũ giữ `REVOKED`/`EXPIRED` để audit. |
| Role control-plane | `openerp_control` — `NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB CREATEROLE`; member `pg_signal_backend` (để `pg_terminate_backend`); **không** sở hữu schema/bảng; chỉ Core dùng qua `SET LOCAL ROLE openerp_control` trong transaction có audit, không dùng cho plugin/runtime. Chỉ set GUC **user-settable** (`search_path`, `statement_timeout`, `lock_timeout`, `idle_in_transaction_session_timeout`, `application_name`) và membership/role attributes; **không** set GUC SUSET (`log_statement`, `log_parameter_max_length`, `log_min_duration_statement`, `temp_file_limit`) — việc này do DBA/superuser (M-02). |
| Role login provisioning (M-05) | `openerp_provisioner` — `LOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE`, `CONNECTION LIMIT` nhỏ; member `openerp_migrator` với `INHERIT FALSE, SET TRUE`; connection chỉ từ backend/migration job (loopback/network policy), credential trong secret store và rotate theo ops; `application_name=openerp-provisioner`; `search_path=pg_catalog` (S-15); audit mỗi lần `SET LOCAL ROLE`. Không dùng cho runtime HTTP/plugin. `openerp_migrator` vẫn `NOLOGIN`. |
| Role verifier proof (M-07, S-23) | `openerp_verifier` — `NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE`; `USAGE core_meta`; `SELECT` `plugin_db_backup`/`plugin_db_policy`/`plugin_db_backup_key`; `INSERT/SELECT` `plugin_db_audit` + `USAGE, SELECT` sequence `plugin_db_audit_id_seq` + policy audit INSERT/SELECT (S-23); `EXECUTE` `op_schema_fingerprint` và `op_issue_backup_proof_attestation` (hàm `SECURITY DEFINER` ghi attestation; verifier không `INSERT` trực tiếp); chỉ `PluginDbBackupProofService` dùng qua `SET LOCAL ROLE`; audit `VERIFIER_ROLE_USED`; không login/DML backup/plugin/credential. |
| Role owner schema (Q13 additive) | `<schema>_owner` — `NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE`; owner schema/bảng/sequence/function của đúng schema `tenant_<id8>_<plugin>`; `openerp_migrator` là member `SET TRUE, INHERIT FALSE` để chạy migration; restore role chỉ member role này. |
| Role backup | `<schema>_backup` — `NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE`; `USAGE` schema + `SELECT` bảng/sequence; dùng để cấp login `pbk_*` tạm cho plugin chạy `pg_dump`; không DML/DDL. |
| Role login backup/restore | `pbk_<tenant8>_<pluginhash8>_<run8>` (backup) và `prs_<tenant8>_<pluginhash8>_<run8>` (restore) — tạo `NOLOGIN`; sau DBA settings → `LOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE`, `CONNECTION LIMIT 1`, `VALID UNTIL` ngắn; `pbk_*` member `<schema>_backup`; `prs_*` member `<schema>_owner` đúng schema. Không grant trực tiếp bảng/contract; không dùng cho runtime thường. |

#### 2.1.1. Role backup/restore theo Q13

- **Backup role** (`pbk_*`) chỉ được cấp khi có `backup_run` hợp lệ, TTL mặc định 120 phút, `CONNECTION LIMIT 1`, `application_name=openerp-backup:<tenant8>:<plugin>:<run8>`; tạo `NOLOGIN`, DBA áp GUC SUSET và set `plugin_db_backup.role_settings_status='APPLIED'`, rồi control-plane mới `LOGIN`; password một lần trong run descriptor (`no-store`, không log); hết hạn hoặc run kết thúc → terminate/drop role, audit. `pg_dump` chạy với `<schema>_backup` (SELECT-only), không dùng `openerp_migrator`/`openerp_app`/superuser.
- **Restore role** (`prs_*`) chỉ được cấp khi plugin ở trạng thái `RESTORING`, direct credential bị revoke/terminate, và backup nguồn `VERIFIED`; TTL mặc định 60 phút, `CONNECTION LIMIT 1`; tạo `NOLOGIN`, DBA áp GUC SUSET và set `plugin_db_restore_run.role_settings_status='APPLIED'`, rồi control-plane mới `LOGIN`; password một lần trong run descriptor; member `<schema>_owner` đúng schema, **không** member `openerp_migrator`, `openerp_control`, `tenant_<id8>_reader` hoặc schema khác. Kết thúc run → terminate/drop role, audit.
- **M-06 pre-provision:** trước khi cấp `prs_*`, drill DB + schema (drill) hoặc schema production phải tồn tại do DBA/ops/Core owner tạo; schema owner `<schema>_owner`; `REVOKE CREATE, CONNECT ON DATABASE <target_db> FROM PUBLIC`; `prs_*` chỉ `CONNECT` + DDL trong schema target, **không** `CREATE DATABASE`/`CREATE SCHEMA`. Drill schema rỗng. Preflight kiểm DB tồn tại/schema owner/membership `SET`/toàn bộ object owner (trừ contract view owner `openerp_meta`); legacy owner → `PLUGIN_DB_RESTORE_OWNER_NOT_MIGRATED`; thiếu DB/schema/owner/membership/connect → `PLUGIN_DB_RESTORE_DRILL_UNAVAILABLE`/`_SCHEMA_NOT_READY`/`_OWNER_NOT_MIGRATED`/`_ROLE_UNAVAILABLE`, không cấp role/key.
- **M-06 lệnh restore:** drill `pg_restore --role=<schema>_owner --no-owner --no-privileges --schema=tenant_<id8>_<plugin> -j 1` (không `--clean`); production `pg_restore --role=<schema>_owner --no-owner --no-privileges --schema=tenant_<id8>_<plugin> --clean --if-exists -j 1` (schema đã tồn tại, object owner `<schema>_owner`, không drop/create schema). Production drop `api_*_v` trước; sau restore reprovision view + re-grant ACL. **Cấm** `--clean` thiếu `--schema` (đã tái hiện drop schema + `permission denied for database` trên PG16.16) và `--no-owner` thiếu `--role` (object owner `prs_*`, `DROP ROLE` fail). Chi tiết DES-DB §5.6/§11.3.
- **S-13:** `VALID UNTIL` chỉ chặn scram; local socket `trust` bỏ qua. Production bắt buộc `scram-sha-256`/mTLS cho `pdb_*`/`pbk_*`/`prs_*`/`openerp_provisioner`, không `trust`; revoke/expire phải `pg_terminate_backend` + drop role.
- `<schema>_owner` là thay đổi **additive Q13** so với 0.2 (0.2 để `openerp_migrator` sở hữu trực tiếp). Với schema legacy, migration/backfill chuyển owner object sang `<schema>_owner`; nếu chưa chuyển, restore role **không được** cấp membership `openerp_migrator` (vì sẽ DDL được mọi schema); thay vào đó chặn restore cho đến khi backfill xong. Chi tiết DES-DB mục 5/9/11.
- Không cấp quyền tạo role/database, không `BYPASSRLS`, không `SUPERUSER`, không login thường trực; mọi lần cấp/thu hồi ghi `core_meta.plugin_db_audit`.

**Không dùng chung role giữa tenant/plugin.** Không dùng `plugin_credentials` (registry) cho DB credential; bảng mới `core_meta.plugin_db_credential`.

**`purpose=READ_ONLY` không phải ranh giới bảo mật (D06):** descriptor có thể ghi purpose để SDK hạn chế ghi, nhưng role login vẫn có DML trên schema của chính nó; không dùng purpose để chặn ghi, không cấp role read-only riêng trong Sprint 21. Kiểm soát ghi thật là schema/role + quy ước plugin; ghi chéo vẫn qua Kafka.

**Grant ổn định, không grant theo generation (D04):** contract view được grant **một lần** cho role ổn định `<consumer_schema>_app` khi provision/approve contract; role login generation chỉ được grant membership `<schema>_app` + `tenant_<id8>_reader`, **không** nhận grant trực tiếp trên contract view. Nhờ vậy rotation không phải tính lại grant contract, không có cửa sổ generation mới thiếu quyền; khi revoke contract chỉ cần `REVOKE` khỏi role ổn định và terminate connection đang mở của consumer.

**Vì sao không cấp `CREATEROLE` cho `openerp_app`:** `openerp_app` là role kết nối thường trực của Core; cấp attribute này làm mọi lỗi injection/leo thang trở thành tạo role tùy ý. `openerp_control` tách biệt, `NOLOGIN`, chỉ `SET LOCAL ROLE` trong transaction ngắn có audit `PLUGIN_DB_CONTROL_ROLE_USED`; `openerp_app` không có `INHERIT` sang `openerp_control` (dùng `GRANT openerp_control TO openerp_app WITH INHERIT FALSE, SET TRUE` trên PostgreSQL 16; nếu phiên bản cũ hơn, grant thường và xác nhận `openerp_app` không có object privilege từ role này vì `openerp_control` không sở hữu object).

### 2.2. Connection descriptor

Descriptor là dữ liệu plugin nhận từ Core (chi tiết API tại DES-API-S21-001):

| Nhóm | Trường | Ghi chú |
| :--- | :--- | :--- |
| Contract | `contract_version`, `credential_id`, `generation` | Version hiện hành `1.0`; generation tăng. |
| Danh tính | `tenant_id`, `plugin_key`, `schema`, `role` | Lấy từ token/ledger; không từ body. |
| Endpoint | `primary{host,port,database,sslmode,username,password,options}`, `replica` (nullable) | Password chỉ có trong response; TLS bắt buộc ngoài loopback. |
| Session | `search_path`, `statement_timeout_ms`, `idle_in_transaction_timeout_ms`, `lock_timeout_ms`, `application_name` | Plugin phải set khi mở connection. |
| Limits | `max_pool_size`, `max_rows`, `read_after_write_window_ms` | Policy per `(tenant, plugin)`. |
| Expiry | `expires_at` | TTL ngắn; plugin không dùng sau hạn. |

**Quy tắc:**

- `search_path` = `<schema>, pg_catalog`; **không** có `public`/`core_read`/schema plugin khác.
- `application_name` = `openerp:<tenant8>:<plugin>:<trace_id>`; dùng cho audit/log.
- `sslmode` tối thiểu `require`; production `verify-full` nếu có CA.
- Không đưa `password` vào log, metric, trace, error message; DTO `toString` redacted.

### 2.3. Secret store

`SecretStore` SPI với 2 implementation:

| Provider | Cách hoạt động | Khi dùng |
| :--- | :--- | :--- |
| `VaultSecretStore` | Gọi Vault Database Secrets Engine/KV; Core vẫn sở hữu role/mapping; Vault giữ/lease secret. | SaaS có Vault; on-prem có Vault. |
| `EncryptedDatabaseSecretStore` | Lưu ciphertext AES-GCM trong `core_meta.plugin_db_secret`; master key từ env/KMS (`openerp.secret.master-key`), không nằm trong repo/image. | Mặc định on-prem nhẹ; local dev dùng env dev, không dùng production. |

**Cấm:**

- Config tĩnh `quarkus.datasource.*` cho plugin direct.
- Password trong `plugin.json`, image, env file, docs, log, ảnh.
- Dùng `plugin_credentials` (registry) cho DB.
- Trả secret qua endpoint không TLS/mTLS hoặc cache toàn cục.

**Master key rotation:** `key_version` trong secret record; job re-encrypt; không đổi credential generation. Nếu master key mất, reissue toàn bộ credential (không khôi phục secret cũ).

### 2.4. Cấp credential động

#### 2.4.1. SAAS container

```mermaid
sequenceDiagram
    participant P as Plugin runtime
    participant C as Core Plugin DB Control Plane
    participant S as Secret Store
    participant D as PostgreSQL
    P->>C: POST /api/v1/internal/plugin-db/{plugin}/connections<br/>Bearer plugin service token
    C->>C: verify token type/aud/plugin_key/tenant; ledger ACTIVE
    C->>C: check policy/quota; resolve DB endpoint (shared/dedicated)
    C->>D: SET LOCAL ROLE openerp_control; CREATE ROLE generation; GRANT stable roles; VALID UNTIL; RESET ROLE
    C->>S: store password (no log)
    C-->>P: descriptor + password (Cache-Control: no-store)
    P->>D: open pool per tenant; validate session_user/tenant
    P->>D: query/write in own schema
```

#### 2.4.2. `SINGLE_COMPANY` in-process

- Plugin gọi `PluginDbConnectionService` qua CDI port (cùng JVM), không cần HTTP.
- Danh tính lấy từ `TenantContext`/`InProcessRequestContext` đã xác thực; không đọc header client.
- Cùng descriptor/role/login; plugin mở pool JDBC riêng.
- Khi cờ direct tắt: giữ nguyên `NOLOGIN` + `SET LOCAL ROLE <schema>_app` của Sprint 20; không thay đổi hành vi.

#### 2.4.3. Dedicated DB tier

- Nếu `tenant_database_registry.tier=DEDICATED` và `ACTIVE`, descriptor trỏ tới database riêng; role/mapping/view được tạo trong DB đó.
- Schema vẫn `tenant_<id8>_<plugin>`; không cross-DB join.
- `core_read`/contract view được tạo trong DB riêng bởi migration Core; không giả định shared DB.
- Nếu registry `PROVISIONING`/`DISABLED`/thiếu URL → fail-closed, không fallback shared.

### 2.5. Pool, cache và chọn tenant

| Quy tắc | Thiết kế |
| :--- | :--- |
| Đơn vị pool | `(tenant_id, plugin_key, credential_id)`; không pool toàn cục. |
| Cache credential | Chỉ trong bộ nhớ process, key đầy đủ; TTL = `expires_at - skew`; không static/global map. |
| Chọn theo request | `TenantContext` từ request đã xác thực; SDK lấy pool tương ứng; không nhận tenant từ body/query. |
| Pool size | Mặc định 5/tenant/plugin; policy có thể giảm; `CONNECTION LIMIT` role là chặn cứng. |
| Idle | `idle-timeout` 60s; `max-lifetime` 600s (< credential TTL); evict khi hết hạn/rotation/revoke. |
| Cache khác | Không cache dữ liệu tenant trong static; nếu có cache, prefix tenant và clear theo event. |
| In-process | Cùng quy tắc; `TenantContext` request-scoped; không static. |
| PgBouncer (S-03/S-11) | **Deployment gate:** mặc định direct plugin dùng endpoint PostgreSQL trực tiếp (không PgBouncer), **không** transaction pooling dùng chung auth user. Nếu buộc dùng PgBouncer: chỉ `pool_mode=session` + `auth_query`/role mapping, `server_reset_query` phù hợp, và **phải test** `session_user`, role-level GUC defaults, `CONNECTION LIMIT`, không tái dùng connection chéo tenant. Chưa test → trạng thái `Blocked`, **không** tuyên bố PASS; đưa vào `TP-S21-001`/`TR-S21-001` (S-11). |
| Fail-closed | Thiếu tenant/pool/credential → lỗi `PLUGIN_DB_TENANT_CONTEXT_REQUIRED`/`PLUGIN_DB_CREDENTIAL_EXPIRED`; không fallback tenant khác. |

### 2.6. TTL, rotation, thu hồi

| Tham số | Mặc định | Ghi chú |
| :--- | :--- | :--- |
| `openerp.plugin.db.credential.ttl-seconds` | 900 (15 phút) | Có thể giảm theo policy; max 3600. |
| `openerp.plugin.db.credential.rotation-lead-seconds` | 180 | Tạo generation mới trước hạn. |
| `openerp.plugin.db.credential.grace-seconds` | 300 | Role cũ còn `VALID UNTIL` trong grace; sau đó terminate/drop. |
| `openerp.plugin.db.pool.max-lifetime-seconds` | 600 | Nhỏ hơn TTL để tránh dùng credential hết hạn. |
| `openerp.plugin.db.read-after-write-window-ms` | 2000 | Đọc primary sau write. |

**Rotation job:**

1. Tìm credential `ACTIVE` sắp hết hạn (`expires_at - now < rotation-lead`).
2. Tạo generation mới **qua `SET LOCAL ROLE openerp_control` trong transaction audit**; chỉ grant membership `<schema>_app` + `tenant_<id8>_reader`; ghi secret; mapping mới `ACTIVE`. Contract view đã grant sẵn cho `<schema>_app`, không grant lại.
3. Descriptor mới trả cho plugin ở lần xin tiếp theo.
4. Generation cũ `ROTATING`, `valid_until = now + grace`.
5. Sau grace: `pg_terminate_backend` cho role cũ; `DROP ROLE` nếu không còn phụ thuộc; audit.

**Thu hồi:**

- Sự kiện `DISABLED`/`UNINSTALLED`/tenant lock/credential leak: mapping `REVOKED`; `ALTER ROLE <role> VALID UNTIL 'now'`; `pg_terminate_backend` (qua `openerp_control`); xóa secret; audit.
- Revoke contract view: `REVOKE SELECT ON <contract_view> FROM <consumer_schema>_app` + terminate connection đang mở của consumer; không phụ thuộc generation.
- Sau thu hồi, kết nối mới fail `28P01`/`28000`; view Core trả 0 dòng vì mapping revoked; schema riêng bị terminate.
- **S-13:** `VALID UNTIL` chỉ kiểm lúc login; connection đang mở/local socket `trust` không bị chặn. Production bắt buộc `scram-sha-256`/mTLS cho `pdb_*`/`pbk_*`/`prs_*`/`openerp_provisioner`, không dùng `trust`; revoke/expire phải `pg_terminate_backend` + `ALTER ROLE ... VALID UNTIL 'now'` + `DROP ROLE` sau grace.
- Không xóa schema/dữ liệu khi uninstall (mặc định giữ; xóa chỉ sau backup + duyệt).

### 2.7. Quota, timeout, health

| Hạng mục | Thiết kế | Giới hạn |
| :--- | :--- | :--- |
| Connection | `ALTER ROLE <role> CONNECTION LIMIT <n>`; pool max per tenant; global max per plugin. | Cứng ở role; mềm ở pool. |
| Query timeout | Role default `statement_timeout`; SDK set; Core monitor/terminate. | Plugin có thể `SET` lại; residual. |
| Lock timeout | `lock_timeout`; `idle_in_transaction_session_timeout`. | Residual. |
| Temp/work | `temp_file_limit`, `work_mem` theo policy. | Residual. |
| Row limit | SDK `max_rows`; plugin phải dùng `LIMIT`/cursor. | Không ép được DB cho SQL tự do; residual. |
| Health | Plugin tự `/q/health` + push `PUT /api/v1/internal/plugin-db/{pluginKey}/health`; Core `PluginDbHealthService` aggregate theo `reported_at`/staleness; Core `/q/health/plugin-db-control` chỉ health control plane, không thay plugin health. | Một plugin DB down không làm Core readiness DOWN; thiếu report/qua stale → `UNKNOWN/DEGRADED`. |
| Circuit breaker | SDK per `(tenant, plugin)`; mở khi lỗi liên tiếp; half-open. | Không chặn Core. |
| Metrics | Issue/rotate/revoke, pool active/wait, query duration, auth failures, replica lag, core-read count, circuit state. | Prometheus `/q/metrics`. |
| Network | PostgreSQL chỉ nhận kết nối từ plugin runtime namespace/loopback; không mở public; TLS bắt buộc ngoài loopback. | Network policy/firewall. |

**Nguyên tắc:** quota/timeout là **best-effort** trước plugin semi-trusted; chặn cứng là `CONNECTION LIMIT`, container CPU/RAM, network policy, `pg_terminate_backend` của Core. Ghi rõ residual risk, không tuyên bố chặn tuyệt đối.

### 2.8. Read replica (Q9)

- Descriptor có `primary` và `replica` (nếu policy bật và replica cấu hình).
- Ghi luôn primary.
- Đọc: nếu `now < primary_until` cho `(tenant, plugin)` → primary; ngược lại replica.
- Sau write thành công, SDK đặt `primary_until = now + read_after_write_window_ms`; event/commit hook.
- Replica lỗi: fallback primary (metric `plugin_db_replica_fallback_total`); nếu policy `strict_replica` → trả lỗi đọc `PLUGIN_DB_REPLICA_UNAVAILABLE`, ghi vẫn primary.
- Không đặt ngưỡng lag khi chưa đo; QA đo và ghi TR.

#### 2.8.1. Reopen 2026-12-14 — siết fail-closed và Entity Registry

Quyết định trung tâm tại [ADR-S21-004](./10_ADR-S21-004_rework_entity_repository_and_protocol.md) 1.0; ADR này chỉ điều chỉnh hai điểm nằm trong phạm vi credential/RLS/migration của mình:

1. **Credential/RLS fail-closed theo routing replica (D4/AC-S21-10):** connection descriptor không còn được phép chọn replica chỉ dựa trên cửa sổ `primary_until` của SDK. Trước khi lấy connection đọc, plugin phải hỏi routing service dùng chung: flag `read.enabled` + L1 `WriteTracker` + L2 marker Redis `ryw:` + header `strong` + replica lag đo được `<= ngưỡng` + replica healthy. Thiếu điều kiện → primary; lag vượt ngưỡng / không đo được / replica lỗi → **fail-closed**, audit `DB_READ_ROUTE_DECISION` (tenant/plugin/trace/lag/decision) + alert; mặc đề xuất `PRIMARY_FALLBACK` (**explicit, audited**, không trả stale), chế độ `HARD_ERROR` trả lỗi — **không âm thầm trả dữ liệu cũ**. **Catalog `code` canonical duy nhất** (F-04, thay các tên cũ rời rạc tại đây): `PLUGIN_DB_READ_REPLICA_LAG`, `PLUGIN_DB_READ_REPLICA_UNAVAILABLE`, `PLUGIN_DB_READ_REPLICA_LAG_UNKNOWN`, `PLUGIN_DB_READ_FALLBACK_PRIMARY`, `PLUGIN_DB_READ_HARD_ERROR`, `PLUGIN_DB_ROUTE_FAILED`; enum Java `PluginDbReadFailureCode` ↔ TypeScript cùng tên, i18n `plugin.db.read.failure.<CODE>`. **Probe lag** (F-05): nguồn `pg_stat_replication.replay_lag`/`write_lag` + `pg_wal_lsn_diff`, tần suất 1s/TTL Redis 2s, `unknown` → fail-closed; injection QA tại [ADR-S21-004](./10_ADR-S21-004_rework_entity_repository_and_protocol.md) §7.1.1 và [DES-DB](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) §17.2. Replica lỗi không làm mất ghi (write path độc lập primary). Ngưỡng TTL 2s/lag 5s hiện hành là **đề xuất, chờ xác nhận O-R21-05**; không tự nâng thành số đã duyệt. Mã `PLUGIN_DB_REPLICA_UNAVAILABLE` ở mục 2.8 trên đây chỉ là **alias lịch sử** của `PLUGIN_DB_READ_REPLICA_UNAVAILABLE`.
2. **Entity Registry trong mô hình Entity/Repository (D3):** dòng "Entity Registry | Đăng ký/verify từ manifest | Khai báo entity/table/field" tại bảng 2.9 được cập nhật: plugin khai báo **entity class, field ánh xạ và chữ ký repository** (thay table/column string descriptor); Core đăng ký/verify metadata theo schema `tenant_<id8>_<plugin>` + checksum migration. Quy tắc "không DDL runtime", "không owner" và backup proof gate (Q13) **giữ nguyên**; không dùng credential direct để DDL.

Không đổi credential lifecycle (§2.4–§2.6), quota/timeout (§2.7), backup proof gate/attestation (§2.11), role `openerp_*` (§2.1).

### 2.9. Ranh giới sở hữu schema/migration

| Hạng mục | Core | Plugin |
| :--- | :--- | :--- |
| Schema | Tạo/drop `tenant_<id8>_<plugin>` | Không tạo/drop |
| Role | Tạo/drop `<schema>_app`, `pdb_*`, `tenant_<id8>_reader`; grant/revoke **qua `openerp_control`** (DDL role); `openerp_app` không có `CREATEROLE`; GUC SUSET do DBA/superuser | Không tạo/drop/grant |
| Contract view | Sở hữu bởi `openerp_meta`; grant một lần cho role ổn định `<consumer_schema>_app`; revoke + terminate khi contract hết hiệu lực | Chỉ khai báo nhu cầu; không tự grant |
| Migration history | `plugin_schema_history` + `core_meta.plugin_migration_run` | Cung cấp file/version/checksum/rollback |
| Migration execution | Connection `openerp_provisioner` → `SET LOCAL ROLE openerp_migrator` → `SET LOCAL ROLE <schema>_owner`; advisory lock; một writer; audit `MIGRATION_ROLE_USED` ghi **ngoài** transaction DDL bằng `openerp_migrator`/`openerp_app`, không bằng owner (S-17) | Không chạy DDL runtime |
| DDL | Chỉ migration Core quản | Cấm runtime DDL |
| Entity Registry | Đăng ký/verify từ manifest | Khai báo entity/table/field |
| Backup/restore/health | **Q13: cấp hạ tầng** (storage, upload credential scoped, key/public key, backup/restore control plane, verifier HEAD/checksum/key + attestation proof, audit, health aggregate, alert, retention lifecycle); **M-06:** pre-provision drill DB/schema hoặc yêu cầu DBA pre-provision, verify owner/connect trước khi cấp `prs_*`; giữ **backup proof gate**; **không** sở hữu nội dung backup và không chạy backup/restore thay plugin | **Q13: tự thực thi backup/restore/health** bằng role/schema được cấp; chịu trách nhiệm dữ liệu, runbook, restore drill, xác minh sau restore; **M-06:** chỉ DDL trong schema target, không tạo DB/schema |
| Credential | Cấp/rotate/revoke/audit | Chỉ nhận descriptor; không lưu bền |

Chi tiết migration/DDL/rollback tại [ADR-S21-003](./04_ADR-S21-003_protocol_disposition_rule_amendment.md); DDL tại [DES-DB-S21-001](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md).

### 2.10. Audit và phát hiện leak

- `core_meta.plugin_db_audit`: `ISSUE`, `ROTATE`, `REVOKE`, `DENY`, `EXPIRE`, `LEAK_DETECTED`, `POLICY_VIOLATION`, `CONTROL_ROLE_USED`, `MIGRATION_ROLE_USED`, `META_ROLE_USED`, `LOG_SETTINGS_APPLIED`, `LOG_SETTINGS_PENDING`, `PROVISIONER_NOT_READY`, `RESTORE_CONTRACT_VIEW_DROP`, `RESTORE_CONTRACT_VIEW_REPROVISION`, `RESTORE_CONTRACT_VIEW_REPROVISION_SKIPPED`; tenant/plugin/credential/generation/actor/trace; không secret.

**Thiết lập audit log (M-01/M-02), ai chạy:**

| Role | `log_statement` | `log_parameter_max_length` | `log_min_duration_statement` | Người set | Mục đích |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `pdb_*` | `all` (giá trị hợp lệ) | `0` | `-1` | DBA/superuser (bootstrap stable role; job cho role động) | Audit DDL/DML/SELECT (gồm Core-read); residual literal/PII |
| `pbk_*`/`prs_*` | `all` | `0` | `-1` | DBA/superuser (job theo run) | Audit backup/restore trong cửa sổ ngắn |
| `openerp_provisioner` | `ddl` | `0` | `-1` | DBA/superuser (bootstrap) | Audit DDL migration/provisioning |
| `openerp_control`/`openerp_migrator`/`openerp_meta` | N/A — `NOLOGIN`; role setting không áp dụng khi `SET ROLE` từ `session_user` khác | — | — | — | Audit thao tác control/migration/meta ở application layer (`CONTROL_ROLE_USED`/`MIGRATION_ROLE_USED`/`META_ROLE_USED`) |
| `openerp_app`/Core | giữ cấu hình hiện hành | giữ | giữ | DBA/ops | Không đổi hành vi Core; nếu cần audit control-plane, cấu hình `openerp_app` theo policy hiện hành |

- **M-01:** `log_statement` chỉ nhận `none|ddl|mod|all`; **không** dùng `'ddl,mod'`. Nếu cần cả DDL và DML, dùng `all` (đã chọn cho direct role) hoặc `pgaudit.log='read,write,ddl,role'` (đúng lớp pgaudit: DML là `write`, không phải `mod`); `pgaudit.log` không phải `log_statement` và chỉ dùng khi có extension.
- **M-02:** các tham số trên là GUC **SUSET**; `openerp_control` (`NOSUPERUSER`) **không** set được. DBA/superuser set ở bootstrap cho role ổn định và qua **DBA settings job** cho role động: `pdb_*` dùng `plugin_db_role_binding.settings_status`, `pbk_*`/`prs_*` dùng `plugin_db_backup`/`plugin_db_restore_run.role_settings_status`; role tạo `NOLOGIN` + trạng thái `PENDING_DBA`; job áp `ALTER ROLE ... SET ...` theo allowlist role name; ghi `APPLIED` + audit; control-plane chỉ sau đó mới `LOGIN` và cấp secret. Quá deadline mà chưa `APPLIED` → drop role, lỗi `PLUGIN_DB_LOG_SETTINGS_PENDING`, không trả descriptor (fail-closed).
- **Không dùng `GRANT SET ON PARAMETER log_statement TO openerp_control`** trong Sprint 21: dù PG15+ cho phép, control-plane bị compromise có thể tắt audit; giữ cấu hình audit ngoài tenant/control plane. Ghi nhận là phương án đã cân nhắc, không chọn.
- **S-17 audit placement:** `MIGRATION_ROLE_USED`/`META_ROLE_USED`/`VERIFIER_ROLE_USED` phải ghi bằng `openerp_migrator`/`openerp_app`/`openerp_verifier` trong transaction riêng **trước/sau** `SET LOCAL ROLE <schema>_owner`; không ghi khi đang owner (owner không có `INSERT` audit; audit sẽ rollback cùng DDL). Chi tiết DES-DB §7.6.
- **S-23 verifier audit (0.7) — chọn hướng (a):** `openerp_verifier` ghi `VERIFIER_ROLE_USED` trực tiếp nên phải có `USAGE, SELECT` sequence `plugin_db_audit_id_seq` **và** policy audit INSERT/SELECT (bảng `FORCE RLS`); thiếu sequence hoặc policy → audit fail. Không chọn hướng (b) thêm function `SECURITY DEFINER` chỉ để ghi audit: giữ một đường ghi audit duy nhất, không mở thêm bề mặt `SECURITY DEFINER`; sequence chỉ cho phép `nextval/currval`, không đọc/ghi dữ liệu audit. Actual PG16.16: `permission denied for sequence` → `new row violates row-level security policy` → sau grant + policy rc=0; app/migrator không ảnh hưởng (`06_designs/db/evidence_0_7/`).
- **S-26 audit action contract view (0.8) — chọn hướng (a):** `RESTORE_CONTRACT_VIEW_DROP`, `RESTORE_CONTRACT_VIEW_REPROVISION`, `RESTORE_CONTRACT_VIEW_REPROVISION_SKIPPED` là action first-class trong `core_meta.plugin_db_audit` CHECK và enum `PluginDbCredentialAction` (Java/TS 1-1); cột `action` nới lên `varchar(64)` (chuỗi dài nhất 41 ký tự) bằng migration idempotent (DES-DB §3.5). **Không** chọn hướng (b) map sang action hiện có + `detail.error_code`: audit M-08 phải truy vấn được theo `action`, map làm mất ngữ nghĩa drop/reprovision/skip và dễ che lỗi. Quy ước: `action` là loại sự kiện; `detail.error_code` chỉ giữ mã lỗi gốc (`PLUGIN_DB_*`) khi `_REPROVISION_SKIPPED`/fail, không thay `action`. Actual PG16.16: 3 action insert rc=0, 41 ký tự thành công, action lạ vẫn bị CHECK; `UPDATE/DELETE` denied; app/migrator/verifier insert rc=0 (`06_designs/db/evidence_0_8/`).
- **Residual log/PII (D07/S-07/S-19):** `log_statement='all'` ghi cả câu SQL chứa literal (không chỉ bind parameter) dù `log_parameter_max_length=0`. Bắt buộc parameterized SQL/allowlist identifier; che/mã hóa log sink; retention/rotate; giới hạn quyền đọc log; QA grep log không secret/PII trong `TR-S21-001`; ghi residual. `pgaudit` optional; nếu có dùng `read,write,ddl,role`. Không tuyên bố "không log PII" tuyệt đối.
- **S-20 platform access:** policy `USING (true)` cho `openerp_platform` là platform-admin toàn cục có chủ đích; mỗi lần đọc/ghi platform phải audit `PLATFORM_ACCESS` + metric `plugin_db_platform_access_total`; không cấp platform role cho tenant runtime/plugin; platform không đọc attestation/key/secret. API platform runtime **Not Run** ở 0.6/0.7 (S-12); QA bước 08 test.
- `CredentialLeakGuard`: DTO redacted; response `no-store`; test grep; job quét log sink; phát hiện → revoke + alert.
- **S-22:** không đưa secret thật vào docs/log/ảnh; chuỗi credential dev trong REV 1.0 body là historical/không dùng; PM/owner rotate/redact riêng.
- Không log `password`, `secret`, connection string có password; error message generic.

### 2.11. Backup/restore/health theo Q13

#### 2.11.1. Phân quyền trách nhiệm

| Hạng mục | Plugin | Core |
| :--- | :--- | :--- |
| Backup schema/DB của mình | Thực thi `pg_dump`, mã hóa, upload, tính checksum, khai báo manifest/proof; chịu trách nhiệm dữ liệu đầy đủ/đúng nghĩa. | Cấp storage + upload credential scoped; cấp public key/key_id; mở/đóng backup run; verify proof; audit metadata; retention lifecycle. |
| Restore | Thực thi restore vào schema (production) hoặc database drill; xác minh dữ liệu, báo trạng thái. | Cấp restore role tạm + decryption key một lần; chặn writer/credential; chạy schema verifier/Entity Registry; reissue credential; audit. |
| Health | Tự health-check DB/pool/migration/backup/restore drill; push report. | Aggregate/staleness/alert; không tự query dữ liệu plugin; không để plugin down làm Core readiness DOWN. |
| Nội dung backup | Sở hữu artifact và quy trình. | **Không** lưu dump trong DB/log; chỉ metadata + location; verifier có thể đọc transient để tính lại checksum rồi bỏ. |
| Sự cố | Plugin team điều tra dữ liệu/lỗi backup/restore của mình. | Core ops điều tra storage/key/control plane; tenant support phối hợp theo runbook. Residual risk plugin backup sai do plugin chịu trách nhiệm chính, Core/ops hỗ trợ điều tra. |

#### 2.11.2. Hợp đồng artifact backup

| Hạng mục | Quyết định |
| :--- | :--- |
| Định dạng | `pg_dump --format=custom --schema=<schema> --exclude-table='api_*_v' --no-owner --no-privileges --compress=zstd`; contract view `api_*_v` do Core quản, không backup/restore bởi plugin. **M-06:** drill restore `pg_restore --role=<schema>_owner --no-owner --no-privileges --schema=<schema> -j 1` (không `--clean`); production restore `pg_restore --role=<schema>_owner --no-owner --no-privileges --schema=<schema> --clean --if-exists -j 1` (schema đã tồn tại; không drop/create schema). Cấm `--clean` thiếu `--schema`; cấm `--no-owner` thiếu `--role` (object sẽ thuộc `prs_*`, `DROP ROLE` fail). |
| Restore target | **M-06:** drill DB/schema pre-provisioned (DBA/ops hoặc Core owner có `CREATEDB`); schema drill rỗng, owner `<schema>_owner`; `prs_*` chỉ `CONNECT` + DDL schema target, không `CREATE DATABASE`/`CREATE SCHEMA`; `REVOKE CREATE, CONNECT ON DATABASE <target_db> FROM PUBLIC`. Production schema đã tồn tại; object thuộc `<schema>_owner`; legacy owner → chặn `PLUGIN_DB_RESTORE_OWNER_NOT_MIGRATED`. Preflight kiểm catalog DB tồn tại, DB/schema owner, `pg_has_role(prs, owner, 'SET')`, toàn bộ object owner (bảng/sequence/index/function, trừ contract view owner `openerp_meta`), trước khi cấp `prs_*`/key. **S-24:** DB thiếu phải map `PLUGIN_DB_RESTORE_DRILL_UNAVAILABLE` từ catalog (`pg_database`) trước; `has_database_privilege` trên DB thiếu raise SQLSTATE `3D000`, không trả `f`. Sau `REVOKE CREATE, CONNECT ... FROM PUBLIC`, mọi login role cần DB (`pdb_*`/`pbk_*`/`prs_*`/`openerp_provisioner`/`openerp_app`) phải có `GRANT CONNECT` tường minh. |
| Contract view | Trước production restore, Core ghi nhận định nghĩa/grant từ `plugin_cross_plugin_grant` và **drop** `api_*_v` (owner `openerp_meta`) trong schema target; nếu không, `--clean` fail `cannot drop table ... because other objects depend on it`. Sau restore owner schema cấp tạm `CREATE` cho `openerp_meta`, tạo lại view `security_barrier=true`, thu hồi `CREATE`, grant lại consumer; audit `RESTORE_CONTRACT_VIEW_DROP`/`_REPROVISION`; nếu restore fail sau drop view, audit `RESTORE_CONTRACT_VIEW_REPROVISION_SKIPPED` + `detail.error_code` gốc, không reprovision trên schema partial. **S-26:** 3 action là first-class trong CHECK/enum, `action varchar(64)`; không map sang action khác. Drop/reprovision là metadata Core-owned, không cần proof token. |
| Mã hóa | Client-side trước upload: `AGE_X25519` (khuyến nghị) hoặc `AES_256_GCM`; `key_id` theo `(tenant, plugin)`; private key trong Core secret store/KMS, public key cấp cho plugin khi backup; decryption key chỉ cấp một lần trong restore run. |
| Vị trí | Core cấp `storage_provider` (`S3`/`MINIO`/`FILESYSTEM`) + `location_uri` prefix theo `tenant_id/plugin_key/backup_id`; upload credential chỉ create, TTL ngắn, không delete/list ngoài prefix. On-prem dùng filesystem root do Core quản, plugin không tự chọn path. |
| Checksum | `artifact_sha256` (SHA-256 trên ciphertext) + `manifest_sha256`; Core verifier **HEAD** artifact/manifest, đối chiếu size, tính lại (`CHECKSUM_RECOMPUTE`) hoặc dùng storage digest (`STORAGE_DIGEST`), kiểm `key_id` `ACTIVE` trong `plugin_db_backup_key`/secret store; không lưu nội dung. |
| Schema fingerprint | Core tính `op_schema_fingerprint(schema)` tại thời điểm mở backup run/verify: hash bảng/cột/kiểu/`NOT NULL`/sequence; proof phải khớp fingerprint hiện tại trước DROP/ALTER. |
| Retention | Mặc định 30 ngày (min 7, max 365), `retention_until`; immutable/versioning trong retention; plugin không có quyền delete; Core retention job xóa sau hạn, audit. |
| Backup run | Hai pha: `POST .../backup-runs` (Core cấp location/key/fingerprint/deadline) → plugin dump/encrypt/upload → `POST .../backup-runs/{id}/complete` (proof metadata) hoặc `/fail`; Core verify rồi `VERIFIED`/`FAILED`. |
| Restore run | `POST .../restore-runs` (backup `VERIFIED`, mode `RESTORE`/`DRILL`) → Core preflight target (DB tồn tại/schema/owner/membership `SET`/object owner/PUBLIC revoke) → chặn writer, cấp `prs_*` + key + location → (production) Core drop `api_*_v` → plugin restore `--role=<schema>_owner` + verify → `POST .../restore-runs/{id}/complete`; Core re-grant ACL, reprovision contract view, chạy schema verifier/Entity Registry, reissue credential, audit. Drill dùng database drill pre-provisioned/riêng, schema rỗng; hủy sau drill; production fingerprint before=after. |
| Post-restore grant | Vì cả dump và restore dùng `--no-privileges`, ACL không được restore. Core phải re-grant bằng owner: `openerp_meta` `USAGE` schema + `SELECT` cột nguồn; `<schema>_app` `USAGE` schema + `SELECT/INSERT/UPDATE/DELETE` bảng + `USAGE/SELECT` sequence; consumer app `SELECT` contract view. Verify `has_table_privilege` + `SELECT count(*)` bằng role thật trước `VERIFIED`; thiếu → `PLUGIN_DB_RESTORE_VERIFY_FAILED`/`DEGRADED`. |
| Tooling | Plugin runtime phải có `pg_dump`/`pg_restore`/encrypt binary đúng major PostgreSQL 16.x (bundle hoặc mount); ghi `tool_version`/`pg_version` trong manifest/TR; thiếu/lệch version → backup/restore fail-closed, không fallback sang credential Core. **S-21:** QA xác nhận `--exclude-table='api_*_v'` không còn trong TOC. |

#### 2.11.3. Backup proof gate (fail-closed)

**Điểm gọi bắt buộc:**

1. `DROP SCHEMA` hoặc `ALTER SCHEMA` (đổi tên/owner/thuộc tính schema).
2. Gỡ plugin có `DROP/ALTER` schema; uninstall hiện hành chỉ giữ schema nên không cần gate, nhưng mọi yêu cầu xóa/alter phải qua gate.
3. Migration `destructive=true` hoặc `requires_backup=true` (DROP TABLE/COLUMN, ALTER TYPE thu hẹp, rewrite dữ liệu).

**M-07 — hai bước, trust boundary rõ:**

1. **Verifier kiểm thật:** `PluginDbBackupProofService` (Core, `SET LOCAL ROLE openerp_verifier`) kiểm backup `VERIFIED`/`RESTORED`, scope/freshness/retention, fingerprint hiện tại; **HEAD** artifact + manifest, đối chiếu size, tính lại SHA-256/storage digest, kiểm `key_id` `ACTIVE`; đạt → gọi `op_issue_backup_proof_attestation` phát token 256-bit (lưu hash, TTL mặc định 300s, một lần); audit `BACKUP_PROOF_ATTESTED`. Không đạt → không token.
2. **Gate tại DDL:** `op_assert_backup_proof(p_tenant, p_plugin, p_schema, p_operation, p_proof_token)` kiểm token tồn tại/chưa consume/chưa hết hạn/đúng scope/operation; đọc lại backup row và so khớp `artifact_sha256`/size/`location_uri`/`key_id`/`schema_fingerprint` với attestation; kiểm key `ACTIVE`, freshness/retention/fingerprint hiện tại; consume token; trả `backup_id`.

**Điều kiện proof:**

| # | Điều kiện | Thiếu/sai → |
| ---: | :--- | :--- |
| 1 | Có backup `status IN ('VERIFIED','RESTORED')`, `tenant_id/plugin_key/schema_name` khớp target; verifier đã HEAD/checksum/key. | `PLUGIN_DB_BACKUP_PROOF_REQUIRED`/`_UNVERIFIABLE` |
| 2 | Có attestation/token hợp lệ, chưa consume, chưa hết hạn, đúng scope/operation. | `_TOKEN_REQUIRED`/`_TOKEN_CONSUMED`/`_TOKEN_EXPIRED`/`_TOKEN_MISMATCH` |
| 3 | `taken_at >= now() - proof_max_age_hours` (mặc định 24); không tương lai. | `_STALE`/`_UNVERIFIABLE` |
| 4 | `retention_until > now() + restore_window` (mặc định 7 ngày). | `_EXPIRED` |
| 5 | Checksum/artifact/key: attestation khớp backup row; artifact tồn tại/size/checksum tại thời điểm phát; key `ACTIVE` tại gate. | `_CHECKSUM_MISMATCH`/`_UNVERIFIABLE` |
| 6 | `schema_fingerprint` trong backup + attestation khớp `op_schema_fingerprint(schema)` tại gate. | `_MISMATCH` |

- Gate chạy **trong transaction DDL** (trước `DROP/ALTER`) hoặc trước khi lifecycle drop schema; không có override trong Sprint 21; mọi lần chặn/cho phép ghi `core_meta.plugin_db_audit` (`BACKUP_PROOF_CHECK`/`BACKUP_PROOF_DENIED`/`BACKUP_PROOF_TOKEN_REJECTED`).
- **M-07 đóng lỗ:** row giả `VERIFIED` + checksum 64 hex + `verified_at`/`verification_method` + `key_id`/`location_uri` không tồn tại không được phát attestation; gate không nhận metadata đơn thuần; `_CHECKSUM_MISMATCH` đạt được khi metadata đổi sau token.
- **Residual:** artifact bị xóa sau HEAD trong TTL (≤300s) có thể không bị gate phát hiện; TTL ngắn, storage immutable/versioning, delete chỉ Core retention, audit/alert. Verifier/Core service compromise hoặc superuser DB admin ngoài mô hình đe dọa plugin semi-trusted.
- Core **không** sở hữu nội dung backup; proof là metadata + checksum + fingerprint + attestation. Residual risk: checksum chứng minh byte integrity, không chứng minh dữ liệu đủ nghĩa; đã được CONF 1.1 chấp nhận.

#### 2.11.4. Health

- Plugin tự kiểm tra DB reachable, pool, query timeout, migration/checksum state, schema fingerprint, backup age/status, restore drill age/status; push `PUT /api/v1/internal/plugin-db/{pluginKey}/health` định kỳ (mặc định 60s) và khi đổi trạng thái.
- Core lưu latest report (`core_meta.plugin_db_health`), tính `staleness` (mặc định 180s); report cũ/thiếu → `UNKNOWN`/`DEGRADED`; alert backup stale/failed/restore drill overdue; không tự query dữ liệu plugin.
- `tenant_plugins.last_error_code`/`plugin_db_audit` giữ lỗi gần nhất; Core readiness không phụ thuộc plugin DB.

#### 2.11.5. Residual risk và trách nhiệm hỗ trợ

| Residual risk | Phát hiện/cảnh báo | Trách nhiệm |
| :--- | :--- | :--- |
| Plugin backup thiếu bảng/dữ liệu sai nghĩa dù checksum pass | Schema fingerprint/table count, restore drill, audit backup, spot-check; alert nếu drill fail/stale. | Plugin team sửa backup/runbook; Core ops hỗ trợ storage/control plane; tenant support tiếp nhận sự cố. |
| Plugin xóa/sửa backup trong retention | Upload credential create-only, immutable/versioning, audit storage; alert khi object biến mất. | Core ops cấu hình storage; plugin team không có quyền delete. |
| Mất/hỏng key mã hóa | Key version/escrow, restore drill, alert key unavailable. | Core ops quản lý key; plugin team không giữ private key. |
| Plugin báo health giả/report cũ | Staleness, alert; Core chỉ tin report mới. | Plugin team chịu trách nhiệm health semantics; Core aggregate. |
| Restore role bị lạm dụng trong cửa sổ ngắn | TTL, `CONNECTION LIMIT 1`, chỉ `<schema>_owner`, terminate/drop, audit. | Core control plane; plugin team bảo vệ runtime. |
| Storage outage chặn DROP/ALTER (fail-closed) | Alert, runbook; không bypass. | Core ops khôi phục storage; PM/tenant chấp nhận downtime có kiểm soát. |
| **M-06:** drill DB/schema/owner chưa pre-provision; object legacy owner | Preflight fail-closed, không cấp `prs_*`/key; alert ops. | DBA/ops pre-provision; Core ops kiểm tra; plugin không tự tạo schema/DB. |
| **M-06:** production restore fail vì dependent contract view/thiếu grant | Core drop/reprovision `api_*_v`, re-grant ACL sau `--no-privileges`; verify role thật; fail → `RESTORING`/`DEGRADED`, giữ backup. | Core ops/plugin team; runbook; audit. |
| **M-07:** artifact xóa trong TTL sau HEAD | Không phát hiện tức thời; verifier lần sau fail; storage immutable/delete-deny; audit/alert. | Core ops storage; plugin team không có quyền delete; residual ≤300s ghi TR. |
| **M-07:** verifier/Core service hoặc DB admin bị compromise | Ngoài mô hình đe dọa plugin semi-trusted; audit `VERIFIER_ROLE_USED`/alert. | Core security/ops; PM chấp nhận residual. |

**Runbook tối thiểu (AC-S21-14):** lệnh thật `pg_dump`/`pg_restore`/encrypt, thứ tự backup → verify → gate → DDL; restore drill vào drill DB **pre-provisioned**, dùng `--role=<schema>_owner` + `--schema` (drill không `--clean`; production `--clean` kèm `--schema`); production drop `api_*_v` trước restore + reprovision/re-grant sau; rollback = restore backup `VERIFIED` + verify schema/Entity Registry + reissue credential, **không** drop schema; checklist audit/alert và đầu mối hỗ trợ plugin/Core/tenant. Runbook nằm trong deployment guide Sprint 21 (docs), không phải file này. Actual evidence PG16.16: `06_designs/db/evidence_0_6/01_m06_restore_owner_remediation.{sh,log}`.

## 3. Phương án đã cân nhắc

| Phương án | Mô tả | Kết luận |
| :--- | :--- | :--- |
| A. Một credential/plugin dùng chung tenant | Giảm số role | Loại: không cô lập tenant; trái Q3. |
| B. Một credential/tenant dùng chung plugin | Giảm role | Loại: plugin A đọc schema B trong tenant; trái Q2/Q3. |
| C. Credential per `(tenant, plugin)` + login role ngắn hạn (chọn) | Đúng Q3; rotation bằng generation | **Chọn** |
| D. Process/container per tenant | Cô lập mạnh | Loại: trái Q12; chi phí cao. |
| E. `SET ROLE` trên connection dùng chung Core | Không cần password | Loại cho direct: plugin không tự mở connection; GUC/role dễ lẫn; không đáp ứng "tự kết nối". Giữ cho legacy gateway. |
| F. Vault-only, không có fallback | Bảo mật cao | Không phù hợp on-prem nhẹ; chọn SPI Vault + encrypted DB. |
| G. Core sở hữu backup/restore/health (0.2 assumption) | Tập trung, dễ chuẩn hóa | Loại theo Q13: plugin phải tự lo; Core chỉ hạ tầng/proof gate. |
| H. Plugin tự backup nhưng Core không gate | Ít việc cho Core | Loại: trái Q13/AGENTS #4; không có bằng chứng trước DROP/ALTER/gỡ. |
| I. Chọn plugin tự backup + Core hạ tầng/proof gate (chọn) | Đúng Q13; fail-closed; audit | **Chọn** |

## 4. Hệ quả

### 4.1. Tích cực

- Cô lập tenant theo credential; một runtime phục vụ nhiều tenant mà không lẫn.
- TTL/rotation/revocation rõ; giảm cửa sổ credential bị lộ.
- Không thêm process/container per tenant; giữ SaaS/in-process.
- Secret store tách khỏi manifest/image; audit tập trung.

### 4.2. Tiêu cực

- Nhiều role login generation; cần job dọn role cũ, tránh tích tụ.
- Pool per tenant tăng số connection; cần quota và monitor.
- Rotation/revocation có thể gây lỗi transient; SDK phải retry/reissue một lần.
- Vault/encrypted store là thành phần mới; on-prem phải cấu hình master key.
- `openerp_control` là role đặc quyền cao; phải khóa `SET ROLE` chỉ trong control-plane, audit mọi lần dùng (`CONTROL_ROLE_USED`), alert/metric, giới hạn network/credential `openerp_app`, và review `pg_auth_members` định kỳ (S-05). Nếu lộ `openerp_app`, kẻ tấn công có thể `SET ROLE openerp_control` tạo role — residual đã ghi; không cấp `CREATEROLE` trực tiếp cho `openerp_app`.
- `openerp_provisioner` là login role mới (M-05) có quyền migration qua `SET ROLE openerp_migrator`; phải giới hạn network/credential, `CONNECTION LIMIT` nhỏ, audit `MIGRATION_ROLE_USED`, rotate credential theo ops.
- DBA settings job là phụ thuộc vận hành mới: nếu job dừng, role động không được `LOGIN` (fail-closed, không cấp credential); cần alert và runbook.
- Log volume và chi phí lưu trữ audit tăng; `log_statement='all'` có residual literal/PII (D07/S-07); cần retention/che log sink.
- Q13 thêm role `<schema>_owner`/`<schema>_backup`, storage/key/control plane backup; cần backfill owner schema legacy và cấu hình drill DB; vận hành tăng.
- Plugin chịu trách nhiệm chính về backup đúng nghĩa; Core chỉ verify metadata/checksum/fingerprint, không bảo đảm dữ liệu đủ nghĩa. Đây là residual risk đã được chấp nhận.

### 4.3. Trung tính

- Không đổi schema dữ liệu; chỉ thêm role/credential.
- Không đổi `tenant_plugins` ngoài cột `data_access_mode` (ADR-003).
- Không đổi UI nghiệp vụ.

## 5. Fail-closed và failure modes

| Tình huống | Hành vi |
| :--- | :--- |
| Token thiếu/sai/không đúng aud/plugin_key | 401 `PLUGIN_DB_SERVICE_TOKEN_INVALID`; không cấp credential. |
| Tenant không có trong token | 401 `PLUGIN_DB_TENANT_CONTEXT_REQUIRED`; không dùng header/body. |
| `tenant_plugins` không `ACTIVE` | 403 `PLUGIN_DB_PLUGIN_NOT_ACTIVE`; không cấp. |
| Policy/quota vượt | 429 `PLUGIN_DB_QUOTA_EXCEEDED`; audit `DENY`. |
| Secret store lỗi | 503 `PLUGIN_DB_SECRET_UNAVAILABLE`; không fallback plaintext. |
| DB không kết nối | 503 `PLUGIN_DB_CONNECTION_UNAVAILABLE`; không cấp credential rác. |
| DBA settings chưa áp cho role động | Role `NOLOGIN`; binding `PENDING`; `PLUGIN_DB_LOG_SETTINGS_PENDING`; quá deadline → drop role, audit; không cấp descriptor. |
| `openerp_provisioner` thiếu/sai cấu hình | `PLUGIN_DB_PROVISIONER_NOT_READY`; không chạy migration/provisioning; audit `PROVISIONER_NOT_READY`. |
| Credential hết hạn/revoked | Login fail; SDK reissue một lần; nếu vẫn fail → lỗi plugin. |
| Pool không có tenant | Lỗi `PLUGIN_DB_TENANT_CONTEXT_REQUIRED`; không dùng pool tenant khác. |
| Replica lỗi | Fallback primary hoặc lỗi đọc theo policy; ghi primary. |
| Một plugin DB down | Core UP; plugin health DOWN; `last_error_code`; circuit breaker. |
| Dedicated DB registry lỗi | Fail-closed; không fallback shared. |
| Backup run thiếu proof/checksum sai | Verifier HEAD/checksum/key fail; Backup `FAILED`; không phát attestation; audit; alert. |
| Destructive DDL/gỡ plugin thiếu proof | `PLUGIN_DB_BACKUP_PROOF_*`; chặn DDL; audit `BACKUP_PROOF_DENIED`; không override. |
| Proof token thiếu/hết hạn/đã dùng/sai scope | `_TOKEN_REQUIRED`/`_TOKEN_EXPIRED`/`_TOKEN_CONSUMED`/`_TOKEN_MISMATCH`; chặn DDL; audit `BACKUP_PROOF_TOKEN_REJECTED`. |
| Drill DB/schema/owner chưa pre-provision | `PLUGIN_DB_RESTORE_DRILL_UNAVAILABLE`/`_SCHEMA_NOT_READY`/`_OWNER_NOT_MIGRATED`; không cấp `prs_*`/key; audit/alert. |
| Restore từ backup không `VERIFIED`/hết retention | Từ chối restore; `PLUGIN_DB_RESTORE_SOURCE_INVALID`. |
| Restore fail giữa chừng | Plugin `RESTORING`/`DEGRADED`; không activate; backup vẫn giữ; runbook retry/restore; audit. |
| Health report stale/thiếu | Aggregate `UNKNOWN`/`DEGRADED`; alert; không ảnh hưởng Core readiness. |

## 6. Kiểm chứng

| Mã | Kịch bản | Kỳ vọng |
| :--- | :--- | :--- |
| V-S21-13 | Cấp credential tenant A/plugin X; tenant B/plugin X | Role/schema/secret khác nhau; không dùng chung. |
| V-S21-14 | Plugin A dùng credential A; gọi tenant B | Không có descriptor B; không đọc B. |
| V-S21-15 | Rotate trước hạn | Generation mới; role cũ grace; sau grace fail. |
| V-S21-16 | Disable plugin | Credential revoked; kết nối mới fail; backend terminate. |
| V-S21-17 | Secret store down | 503; không cấp plaintext/fallback. |
| V-S21-18 | Pool per tenant | Không pool toàn cục; 2 tenant 2 pool; evict. |
| V-S21-19 | Read-after-write | Write primary; read trong cửa sổ primary; sau cửa sổ replica. |
| V-S21-20 | Replica fail | Fallback primary hoặc lỗi theo policy; write vẫn primary. |
| V-S21-21 | Quota connection | Vượt `CONNECTION LIMIT` fail; plugin khác không ảnh hưởng. |
| V-S21-22 | Leak scan | Secret pattern trong log → revoke + audit. |
| V-S21-23 | In-process direct | Cùng descriptor; không static; 2 tenant tách. |
| V-S21-24 | Dedicated DB | Descriptor trỏ DB riêng; schema đúng; fail-closed khi registry lỗi. |
| V-S21-37 | Control role | `openerp_app` không có `CREATEROLE`; `SET LOCAL ROLE openerp_control` chỉ trong transaction audit; tạo/drop role thành công; `RESET ROLE`; log `PLUGIN_DB_CONTROL_ROLE_USED`; kết nối plugin không `SET ROLE` được. |
| V-S21-38 | Grant ổn định qua rotation | Contract grant cho `<consumer_schema>_app`; rotate 3 generation consumer vẫn đọc được ngay không cần grant lại; revoke contract → mọi generation mất quyền; test cross-plugin và cross-tenant. |
| V-S21-39 | Backup proof hợp lệ (M-07) | Verifier HEAD/checksum/key → attestation; gate với token pass; audit `BACKUP_PROOF_ATTESTED`/`BACKUP_PROOF_CHECK`; token consumed. |
| V-S21-40 | Thiếu backup proof/token | `DROP SCHEMA`/destructive migration/gỡ plugin bị chặn `PLUGIN_DB_BACKUP_PROOF_REQUIRED`/`_TOKEN_REQUIRED`; schema/dữ liệu nguyên. |
| V-S21-41 | Proof stale/mismatch/checksum/key/token sai | Bị chặn `_STALE`/`_MISMATCH`/`_CHECKSUM_MISMATCH`/`_UNVERIFIABLE`/`_TOKEN_*`; audit `BACKUP_PROOF_DENIED`/`BACKUP_PROOF_TOKEN_REJECTED`. |
| V-S21-42 | Backup role least privilege | `pbk_*` chỉ SELECT; `INSERT/UPDATE/DELETE`/DDL bị `permission denied`; hết TTL không login được. |
| V-S21-43 | Restore role least privilege | `prs_*` không `SUPERUSER/BYPASSRLS/CREATEDB/CREATEROLE`; chỉ DDL trong schema target; schema khác `permission denied`; hết run role bị drop. |
| V-S21-44 | Restore drill (M-06) | Drill DB/schema pre-provisioned; `prs_*` không tạo schema/DB; `pg_restore --role=<schema>_owner --schema` không `--clean`; 4 row; table/sequence/index owner `<schema>_owner`; production fingerprint không đổi; drill DB drop; `DROP ROLE prs_*` rc=0; schema verifier/Entity Registry pass; audit. |
| V-S21-45 | Restore failure isolation | Restore fail → plugin `RESTORING`/`DEGRADED`, không `ACTIVE`; Core UP; backup nguồn vẫn `VERIFIED`; runbook. |
| V-S21-46 | Health aggregate | Report tươi → `UP`; stale/thiếu → `UNKNOWN/DEGRADED`; tenant A không ghi đè tenant B; plugin DB down không làm Core readiness DOWN. |
| V-S21-47 | Audit backup/restore | Có tenant/plugin/backup/run/trace; không chứa dump/secret/PII; append-only. |
| V-S21-48 | Không leak backup/secret | Backup nằm ngoài DB/log; metadata không chứa password/key; grep log/image/docs 0 secret. |
| V-S21-49 | `log_statement` hợp lệ (M-01) | `SHOW log_statement` trên `pdb_*`/`pbk_*`/`prs_*` = `all`; `openerp_provisioner` = `ddl`; không có giá trị `ddl,mod`; `pgaudit.log` (nếu có) dùng `read,write,ddl,role`. |
| V-S21-50 | Control không set SUSET (M-02) | `SET LOCAL ROLE openerp_control; ALTER ROLE ... SET log_statement` → `permission denied`; control set `search_path`/timeout thành công; DBA job set SUSET thành công; role `PENDING` không login được; quá deadline fail-closed. |
| V-S21-51 | `search_path` unqualified (M-03) | Role default `search_path` resolve thành 2 schema (`<schema>, pg_catalog`); `current_schemas(true)` chứa schema; unqualified `SELECT/INSERT` trên bảng plugin thành công; `public` không nằm trong search_path; áp cho `pdb_*`/`pbk_*`/`prs_*`. |
| V-S21-52 | Sequence audit (M-04) | `INSERT INTO core_meta.plugin_db_audit ... RETURNING id` thành công bằng `openerp_app`/`openerp_migrator`; `UPDATE/DELETE` bị `permission denied`; append-only. |
| V-S21-53 | Provisioning identity (M-05) | `openerp_migrator` login fail (`NOLOGIN`); `openerp_provisioner` login được; `SET LOCAL ROLE openerp_migrator`/`<schema>_owner` chạy migration; `SET LOCAL ROLE` ngoài chuỗi bị từ chối; audit `MIGRATION_ROLE_USED`; thiếu/sai role → `PLUGIN_DB_PROVISIONER_NOT_READY`, không DDL. |
| V-S21-54 | Backup role least privilege (S-08) | `pbk_*` chỉ SELECT/`pg_dump`; DML/DDL denied; TTL hết không login; role bị drop sau run; `search_path` đúng. |
| V-S21-55 | Restore role least privilege (S-08) | `prs_*` chỉ DDL schema target; schema khác denied; không `SET ROLE openerp_migrator`/control/reader; `CONNECTION LIMIT 1`; hết run role bị terminate/drop. |
| V-S21-56 | `<schema>_owner` ownership (S-08) | Owner đúng schema/bảng/sequence; `NOLOGIN`; chỉ migrator/prs membership; không owner schema khác; backup proof gate fail-closed. |
| V-S21-57 | Health/restore drill (S-08) | Health report tươi/stale đúng aggregate; tenant spoof bị chặn; drill DB riêng, production fingerprint không đổi; drill DB drop; audit. |
| V-S21-61 | M-06 drill pre-provision/command | DB/schema target pre-provisioned, owner `<schema>_owner`; `prs_*` không `CREATE DATABASE`/`CREATE SCHEMA`; `pg_restore --role=<schema>_owner --schema` không `--clean` exit 0; 4 row; object owner `<schema>_owner`; production fingerprint unchanged; drill DB drop; `DROP ROLE prs_*` rc=0. |
| V-S21-62 | M-06 production restore | Core drop `api_*_v` trước; `pg_restore --role=<schema>_owner --schema --clean --if-exists` exit 0; schema OID không đổi; 4 row; object owner `<schema>_owner`; contract view reprovision + post-restore grant; fingerprint verified. |
| V-S21-63 | M-07 fake metadata/artifact | Row `VERIFIED` giả + checksum 64 hex + key/location không tồn tại → verifier HEAD/key fail; không token; gate `_TOKEN_REQUIRED`; DDL blocked. |
| V-S21-64 | M-07 token lifecycle | Token expired/reused/wrong tenant/plugin/schema/operation → `_TOKEN_EXPIRED`/`_TOKEN_CONSUMED`/`_TOKEN_MISMATCH`; DDL blocked. |
| V-S21-65 | M-07 metadata mutation | Backup checksum/size/location/key đổi sau token → `_CHECKSUM_MISMATCH`; fingerprint đổi → `_MISMATCH`; key revoke → `_UNVERIFIABLE`; DDL blocked. |
| V-S21-66 | S-15 provisioner search_path | `SHOW search_path` = `pg_catalog`; không `"$user", public`. |
| V-S21-67 | S-17 audit placement | DDL fail cố ý → `MIGRATION_ROLE_USED` FAILED vẫn còn; ghi audit khi đang owner → `permission denied` (thiết kế không làm vậy). |
| V-S21-68 | S-18 retention | Core từ chối `retention_until < taken_at + retention_days`; DB CHECK `retention_until > taken_at` backstop. |
| V-S21-69 | S-19/S-20 log/platform | Grep log không secret/PII mẫu; retention/redaction; platform API → audit `PLATFORM_ACCESS` + metric. |
| V-S21-70 | S-21 tool/pattern | `pg_dump --version` 16.x; `pg_restore --list` không `api_*_v`; version ghi TR. |
| V-S21-71 | M-06 `--role` ownership (0.6) | `prs_*` member `<schema>_owner` `SET TRUE, INHERIT FALSE`; `pg_restore --role=<schema>_owner --no-owner --no-privileges --schema` drill exit 0, 4 row, mọi object owner `<schema>_owner`; lệnh cũ thiếu `--role` tạo object owner `prs_*` và `DROP ROLE` fail. Actual PG16.16: drill rc=0; old no-role table owner `s21a06_prs_old`; old drop rc=1. | AC-S21-14 |
| V-S21-72 | M-06 contract view + post-restore grant (0.6) | Production có dependent `api_*_v`: không drop view → exit 1 `cannot drop table`; Core drop view → `--role --schema --clean --if-exists` exit 0, schema OID unchanged, 4 row; reprovision view owner `openerp_meta`, `contract_view_rows=4`; re-grant `<schema>_app` DML/sequence (`has_table_privilege` all t). | AC-S21-14 |
| V-S21-73 | M-06 preflight/cleanup (0.6) | `REVOKE CREATE, CONNECT ... FROM PUBLIC`; prs login no CONNECT fail; prs `CREATE SCHEMA`/`CREATE DATABASE` fail; schema + object owner đúng; legacy owner `_OWNER_NOT_MIGRATED`; `pg_has_role SET=t`; `REVOKE ALL ON DATABASE` + `DROP ROLE prs` rc=0; source fingerprint before=after. | AC-S21-14 |
| V-S21-74 | S-23 verifier audit (0.7) | `openerp_verifier` có `USAGE, SELECT` sequence audit + policy audit INSERT/SELECT; `INSERT ... RETURNING id` action `VERIFIER_ROLE_USED` rc=0; thiếu sequence → `permission denied for sequence`; thiếu policy → RLS violation; `UPDATE/DELETE` denied; app/migrator insert rc=0. Actual PG16.16 `verifier_seq_privileges=true,true`, `verifier_table=true,false,false`, `audit_rows=3`. | AC-S21-12/14 |
| V-S21-75 | S-24 preflight DB thiếu (0.7) | Catalog `pg_database` trước; DB thiếu → không gọi `has_database_privilege`, map `PLUGIN_DB_RESTORE_DRILL_UNAVAILABLE`; nếu gọi, SQLSTATE `3D000` không trả `f`; actual PG16.16 `S24_MISSING_DB_SQLSTATE=3D000`; DB tồn tại `has_database_privilege(prs,...,'CREATE')=f`. | AC-S21-14 |
| V-S21-76 | S-26 audit action contract-view (0.8) | CHECK + enum `PluginDbCredentialAction` có 3 action `RESTORE_CONTRACT_VIEW_DROP`/`_REPROVISION`/`_REPROVISION_SKIPPED`; `action` type `varchar(64)`; migration idempotent chạy 2 lần rc=0; insert 3 action rc=0 (26/33/41 ký tự), action lạ vẫn vi phạm CHECK; `UPDATE/DELETE` denied; app/migrator/verifier insert rc=0; actual PG16.16 `evidence_0_8/01_s26_audit_action.log`. | AC-S21-12/14 |

## 7. Rollout và rollback

| Bước | Hành động | Rollback |
| :--- | :--- | :--- |
| 0 | DBA/bootstrap: tạo `openerp_meta`/`openerp_migrator`/`openerp_control`/`openerp_provisioner`/`openerp_verifier`; set GUC SUSET + `search_path=pg_catalog` cho `openerp_provisioner`; cấu hình DBA settings job; grant sequence audit cho app/migrator/verifier + policy audit verifier (S-23) | Drop role/settings; không ảnh hưởng dữ liệu |
| 1 | Thêm `core_meta` credential/binding/policy/audit; secret store SPI | Drop bảng/role; không ảnh hưởng dữ liệu |
| 2 | Provision direct role cho 1 plugin/tenant; test (NOLOGIN → DBA settings → LOGIN) | Revoke/drop role |
| 3 | Bật `DIRECT` canary | Về `GATEWAY`; revoke credential |
| 4 | Rotation job chạy toàn bộ | Tắt job; giữ credential hiện hành |
| 5 | Bật backup/restore/health control plane + storage/key/**drill DB pre-provisioned** + verifier attestation; backfill `<schema>_owner` | Tắt backup run; giữ schema/role hiện hữu; không ảnh hưởng direct |
| 6 | Bật backup proof gate cho destructive migration/schema DDL | Tắt gate chỉ khi có quyết định mới; không bypass trong Sprint 21 |
| 7 | Mở rộng 9 plugin | Về `GATEWAY` từng plugin |

**Rollback khẩn cấp:** `openerp.plugin.db.direct-enabled=false`; job rotation/backup dừng; credential direct bị revoke; plugin quay lại gateway nếu còn; dữ liệu/backup giữ nguyên; backup proof gate vẫn fail-closed cho DDL phá hủy.

## 8. Câu hỏi mở

1. Vault có sẵn trong on-prem? Nếu không, dùng `EncryptedDatabaseSecretStore`; cần KMS/master key.
2. Có cần role login generation hay dùng Vault dynamic role? ADR hỗ trợ cả hai qua SPI; chọn theo môi trường.
3. Có cần `CONNECTION LIMIT` theo tenant/plugin hay toàn plugin? Mặc định theo role; policy có thể giảm.
4. Storage backup on-prem dùng filesystem hay MinIO? DES-DB/DES-API hỗ trợ cả hai qua `storage_provider`; deployment guide chốt.
5. **M-06 chốt:** drill DB/schema do DBA/ops pre-provision (hoặc Core owner có `CREATEDB` tạo trước khi cấp `prs_*`); `prs_*` không tạo DB/schema; thiếu → fail-closed. Không còn tuỳ chọn "Core tự tạo bằng `prs_*`".
6. Proof max age/retention/drill interval cuối cùng do PM/QA chốt trong `TP-S21-001`; giá trị trong ADR là mặc định đề xuất, không phải SLA. **M-07:** proof token TTL mặc định 300s (min 60/max 900); PM/QA có thể giảm, không tăng quá 900s nếu chưa quyết định mới.
7. DBA settings job do DBA/ops sở hữu hay platform deployment tự chạy? Đề xuất DBA/ops sở hữu credential superuser, Core chỉ đọc `settings_status`; deployment guide chốt. Nếu dùng `GRANT SET ON PARAMETER` thay job, cần quyết định mới vì làm giảm tính toàn vẹn audit.

## 9. Tham chiếu

- [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) Q3/Q4/Q9/Q10/Q12/Q13/Q14; AC-S21-01/05/09/10/11/14/17.
- PluginSnapshotService.java (path lịch sử: `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/service/PluginSnapshotService.java`, đã xóa trong Sprint 22) — snapshot hiện hành dùng credential Core, không phải Q13 proof.
- [V10.3.2](../../../../src/backend/src/main/resources/db/migration/V10.3.2__backup_upgrade_runs.sql) — backup metadata toàn deployment, không phải schema plugin.
- TenantDatasourceService.java (path lịch sử: `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/datasource/TenantDatasourceService.java`, đã xóa trong Sprint 22).
- PluginMigrationExecutor.java (path lịch sử: `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/data/PluginMigrationExecutor.java`, đã xóa trong Sprint 22).
- [ADR-S19-005](../../sprint_19_platform_hardening/05_solutions/07_ADR-S19-005_database_per_tenant_jpa_routing.md).
- [ADR-S20-002](../../sprint_20_one_click_onpremise/05_solutions/03_ADR-S20-002_plugin_inprocess_vs_container.md).
- [DES-API-S21-001](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md).
- [DES-DB-S21-001](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md).

## 10. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-08 | Đề xuất credential per `(tenant, plugin)`; login role generation; secret store SPI; pool/no global cache; rotation/revocation; read replica; quota/health; ranh giới sở hữu Q5/Q13 pending | `sdlc-architect` theo HANDOFF-S21-002 1.2; Self-reviewed; chưa Approved/Design ready |
| 0.2 | 2026-12-08 | PM review D02/D04/D07: thêm `openerp_control` (NOLOGIN, CREATEROLE, `pg_signal_backend`, chỉ dùng qua `SET LOCAL ROLE` có audit); grant contract chuyển sang role ổn định `<consumer_schema>_app`, không grant theo generation; bổ sung revoke contract + terminate; residual log/PII; D06 purpose không phải security boundary; V-S21-37/38 | PM review tại READ-S21-001 0.4 §10.3 (R-S21-D02/D04/D07); Self-reviewed |
| 0.3 | 2026-12-08 | Q13/Q14 theo CONF 1.1: thêm role `<schema>_owner`/`<schema>_backup`/`pbk_*`/`prs_*`; mục 2.11 contract backup/restore/health + proof gate fail-closed + residual risk/trách nhiệm; cập nhật ownership matrix/health/failure modes/verification V-S21-39…48/rollout; Q13/Q14 chuyển Decided | `sdlc-architect` theo HANDOFF-S21-002 1.5; Self-reviewed; chưa Design ready/Approved |
| 0.4 | 2026-12-08 | Remediation REV-S21-001: M-01 `log_statement='all'` hợp lệ + pgaudit `read,write,ddl,role`; M-02 DBA settings job cho GUC SUSET, control chỉ user-settable, fail-closed `PENDING`; M-05 `openerp_provisioner` LOGIN member `openerp_migrator`, giữ migrator NOLOGIN; S-03 PgBouncer deployment gate; S-05/S-06 audit role use; S-07 retention/redaction; S-08 test matrix V-S21-49…57; rollout DBA step | `sdlc-architect` theo HANDOFF-S21-002 1.6; REV-S21-001 1.0; Self-reviewed; **chưa Design ready/Approved** |
| 0.5 | 2026-12-08 | Remediation REV-S21-001 1.1: **M-06** role/restore target pre-provisioned + lệnh `pg_restore --schema` (drill no `--clean`; production `--clean` kèm `--schema`); **M-07** `openerp_verifier`, attestation token TTL/one-time, gate 5 tham số, verifier HEAD/checksum/key, trust boundary/residual; S-11 PgBouncer gate, S-13 scram/mTLS, S-15 provisioner `search_path`, S-17 audit placement, S-19/S-20 log/platform, S-21 tool/pattern, S-22 docs secret; V-S21-61…70 | `sdlc-architect` theo HANDOFF-S21-002 1.8; REV-S21-001 1.1; Self-reviewed; **chưa Design ready/Approved** |
| 0.6 | 2026-12-08 | **M-06 remediation theo evidence runtime `evidence_rev_1_2`:** §2.11.2 thêm `--role=<schema>_owner` cho drill + production, contract view drop/reprovision trước/sau production restore, post-restore grant (vì `--no-privileges`), preflight DB/schema/owner/membership/object owner/legacy owner/PUBLIC revoke; §2.11.5 residual/runbook; §6 V-S21-44/62 cập nhật + V-S21-71…73. M-07 giữ 0.5, không thiết kế lại. Actual PG16.16 tại `06_designs/db/evidence_0_6/`. | `sdlc-architect` theo HANDOFF-S21-004 1.0; REV-S21-001 1.1 + `09_review/evidence_rev_1_2/02_m06_restore_drill_output.log`; Self-reviewed; **chưa Design ready/Approved** |
| 0.7 | 2026-12-08 | **S-23 closure:** chọn hướng (a) — `openerp_verifier` nhận `USAGE, SELECT` sequence `plugin_db_audit_id_seq` + policy audit INSERT/SELECT; giữ `VERIFIER_ROLE_USED` ghi trực tiếp, không thêm function; cập nhật §2.1/§2.10/§6 V-S21-74/§7. **S-24 confirmation:** catalog `pg_database` trước `has_database_privilege`, DB thiếu `3D000` → `PLUGIN_DB_RESTORE_DRILL_UNAVAILABLE` (V-API-32); §6 V-S21-75. Actual PG16.16 tại `06_designs/db/evidence_0_7/` (DB `s21_arch07_seq`, role `s21a07_*`); không đổi mô hình Q1–Q14, M-08/M-09 giữ 0.6. | `sdlc-architect` theo HANDOFF-S21-005 1.0; REV-S21-001 1.2 §0.8.6; Self-reviewed; **chưa Design ready/Approved/Closed** |
| 0.8 | 2026-12-08 | **S-26 closure (Medium, chọn hướng (a)):** 3 action `RESTORE_CONTRACT_VIEW_DROP`/`_REPROVISION`/`_REPROVISION_SKIPPED` là first-class trong CHECK/enum Java/TS; `action varchar(64)` + migration idempotent (DES-DB §3.5); `detail.error_code` chỉ giữ mã lỗi gốc, không thay `action`; §2.10/§2.11.2/§6 V-S21-76/§10. **S-25:** đồng bộ refs SOL/ADR-001/REV 1.3/HANDOFF-004 1.2; HANDOFF-002 1.9 chỉ lịch sử. Actual PG16.16 `06_designs/db/evidence_0_8/01_s26_audit_action.log`. Không đổi Q1–Q14; M-08/M-09/S-23/S-24 giữ nguyên. | `sdlc-architect` theo HANDOFF-S21-009 1.0; REV-S21-001 1.3 §0.9.8; REV `05_audit_action_gap_output.log`; Self-reviewed; **chưa Design ready/Approved/Closed** |
| 0.9 | 2026-12-14 | **Reopen amendment (phạm vi của ADR này):** thêm §2.8.1 — credential/RLS fail-closed theo routing primary/replica (L1/L2/strong/lag/healthy), audit `DB_READ_ROUTE_DECISION`, không trả stale, ngưỡng đề xuất chờ O-R21-05; Entity Registry chuyển sang khai báo entity/field/repository thay table/column string. Giữ nguyên credential lifecycle, RLS/session_user, backup proof gate, migration ownership, role model. | Chỉ thị người dùng 2026-12-14 ([RAW-S21-002](../01_raw_notes/03_RAW-S21-002_reopen_directive_2026_12_14.md) mục 1); [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) 1.4; [ADR-S21-004](./10_ADR-S21-004_rework_entity_repository_and_protocol.md) 1.0; Self-reviewed; **Draft/Proposed, Pending** |
| 1.0 | 2026-12-14 | **F-04/F-05:** §2.8.1 thống nhất catalog `code` fail-closed với ADR-S21-004 §7.1.1 (bỏ 4 tên rời rạc, enum Java↔TS, i18n), tách `PRIMARY_FALLBACK` (explicit/audited) vs `HARD_ERROR`, trỏ probe lag `pg_stat_replication` 1s/TTL 2s/`unknown`→fail-closed; giữ alias lịch sử. Không đổi credential/RLS/backup/migration. | `REV-S21-003` 1.0 F-04/F-05; [HANDOFF-S21-042](./12_HANDOFF-S21-042_architect_review_remediation.md) 1.0; `sdlc-architect` Self-reviewed; **Draft/Proposed, Pending re-check** |
