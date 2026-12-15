# TASK-601 — DB control plane, role least privilege, grant

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-601 / Task / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Severity / trạng thái | **High** / **Done (QA TR-S21-001 3.0 PASS sign-off 2026-12-15; PM DoD REV-S21-002 5.0 CLOSED 2026-12-15)** — control-plane roles/grants NOBYPASSRLS; AC-S21-03 Pass |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-pm` + QA/reviewer độc lập |
| Cập nhật / input version | 2026-12-08 / [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) 1.1; [SOL-S21-001](../05_solutions/01_SOL-S21-001_plugin_direct_db_solution.md) 0.6; [ADR-S21-001](../05_solutions/02_ADR-S21-001_plugin_db_access_model.md) 0.6; [ADR-S21-002](../05_solutions/03_ADR-S21-002_credential_migration_ownership.md) 0.8; [ADR-S21-003](../05_solutions/04_ADR-S21-003_protocol_disposition_rule_amendment.md) 0.6; [DES-ARCH](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) 0.6; [DES-DB](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) 0.8; [DES-API](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) 0.8; [DES-UI](../06_designs/ui/01_DES-UI-S21-001_plugin_db_admin_ui.md) 0.6 (N/A) |
| depends_on / blocks / parent | Design ready PASS / TASK-598, TASK-599, TASK-602, TASK-605, TASK-620 / FEAT-72 |
| Write scope / baseline | `src/backend/src/main/resources/db/migration/V11.0.0__plugin_direct_db_control_plane.sql`, test SQL / `develop` `86198b68` + working tree Sprint 21 docs 0.6/0.7; Design ready `REV-S21-001` 1.3 PASS + PM gate 2026-12-08 |

## 1. Mục tiêu và scope

Tạo `core_meta`/`core_read`, bảng control plane, role `openerp_meta/control/migrator/provisioner/verifier`, function `op_plugin_tenant`/`op_schema_fingerprint`, RLS/policy, grant least privilege và sequence audit.

## 2. AC và truy vết

| AC | Kịch bản/điều kiện | Design/version | Test/evidence |
| :--- | :--- | :--- | :--- |
| AC-S21-02, AC-S21-03, AC-S21-12 | Theo CONF 1.1; chi tiết tại mục 1 và design link | CONF 1.1; DES-DB 0.8 / ADR-002 0.8 / DES-ARCH-API 0.6 | Not Run |

## 3. Các thao tác

- [x] Viết migration idempotent theo DES-DB §3.1–3.12/§4/§5.1–5.5/§8/§10.3; role DBA prerequisite trong `docker/postgres/init/04-create-plugin-db-roles.sql`.
- [x] Bật RLS/FORCE policy; plugin role không `USAGE core_meta`; grant sequence app/migrator/verifier (S-23: verifier có `USAGE, SELECT` sequence + policy audit INSERT/SELECT).
- [x] Test role attributes NOBYPASSRLS/NOCREATEDB/NOCREATEROLE, RLS tenant A/B, audit append-only, function owner/fail-closed.
- [x] Chạy migration trên DB sạch disposable `openerp_test_s21` (PostgreSQL 16.16 thật); log `logs/sprint21-dev/wave1-a.log` (gitignored).
- [x] **S-26 (HANDOFF-S21-010):** `core_meta.plugin_db_audit.action` nới `varchar(40)` → `varchar(64)`; CHECK + enum Java có đủ 3 action `RESTORE_CONTRACT_VIEW_DROP`/`_REPROVISION`/`_REPROVISION_SKIPPED`; block `DROP CONSTRAINT IF EXISTS` + `ALTER COLUMN TYPE` + `ADD CONSTRAINT` idempotent áp cả bảng mới lẫn bảng draft cũ. Chạy harness riêng `run_s26_db_checks.sh` trên DB disposable `s21_dev_s26`/role `s21s26_*` (PostgreSQL 16.16 thật).

## 4. Tiêu chí và kiểm chứng

- [ ] Đáp ứng AC/thiết kế hiện hành, có diff và docs liên quan.
- [ ] Backend test trên PostgreSQL/Redis thật, không H2/mock; frontend không viết `.spec.ts`.
- [ ] Tenant isolation, 4 khuôn mẫu API, i18n/Zero-Emoji/stable ID nếu có UI.
- [ ] Reviewer/QA xác nhận; phần N/A ghi lý do.

| Kiểm tra / baseline / môi trường | Kết quả | Evidence |
| :--- | :--- | :--- |
| `bash src/backend/src/test/resources/s21/run_wave1_db_checks.sh` trên PostgreSQL 16.16 thật (`openerp-postgres-primary`), DB disposable `openerp_test_s21`, role `s21a_*` | **PASS** — exit 0, `WAVE1_RESULT=PASS`; migration V11.0.0/V11.0.1 + toàn bộ assertion S21A01–S21A16 pass; **idempotency + Flyway-style transaction**: apply lại cả 2 migration lần 2 trong 1 transaction (`psql -1`) trên schema đã migrate cũng pass; cleanup drop DB/role `s21a_*`, reset password provisioner | `logs/sprint21-dev/wave1-a.log` (gitignored); script/test SQL trong `src/backend/src/test/resources/s21/` |
| Role attributes: `openerp_meta/migrator/control/verifier` NOLOGIN; `openerp_provisioner` LOGIN `CONNECTION LIMIT 4`; không superuser/BYPASSRLS/CREATEDB; chỉ control CREATEROLE | **PASS** — `S21A01`, `S21A14` | log wave1-a |
| Provisioner login thật (host scram, password sinh tạm trong phiên, không lưu repo) + chain `openerp_migrator → s21a_emp_owner` DDL; `SHOW search_path=pg_catalog`; audit `MIGRATION_ROLE_USED` | **PASS** — `S21A02`, `S21A13`; table owner `s21a_emp_owner`, audit row 1 | log wave1-a |
| RLS tenant A/B, GUC spoof, revoked mapping, base table/core_meta/cross-schema denial | **PASS** — reader A 2 row, B 3 row; spoof không đổi; revoke binding → 0 row; `SELECT` public/core_meta/schema B bị từ chối | `S21A06`, `S21A07` |
| Audit sequence + policy: `INSERT ... RETURNING id` app/migrator/verifier; UPDATE/DELETE denied (append-only) | **PASS** — `S21A04`, `S21A09` | log wave1-a |
| Function owner `openerp_meta`, EXECUTE PUBLIC bị revoke; gate thiếu token `_TOKEN_REQUIRED`; app không gọi được issue; verifier invalid token `_TOKEN_INVALID`; fingerprint đổi khi schema đổi | **PASS** — `S21A03`, `S21A10` | log wave1-a |
| `CREATE SCHEMA`/`CREATE DATABASE` denied với plugin role; `SET ROLE openerp_control` denied với provisioner; app `CREATE ROLE` denied | **PASS** — `S21A15` (actual: `permission denied for database`, `permission denied to create database`, `permission denied to set role`, `permission denied to create role`) | log wave1-a |
| `tenant_plugins.data_access_mode` default `GATEWAY`, CHECK enum, index | **PASS** — `S21A11` | log wave1-a |
| Database ACL PUBLIC không còn CREATE/CONNECT | **PASS** — ACL actual `=T/openerp,openerp=CTc/openerp,openerp_app=c/openerp,openerp_provisioner=c/openerp` | `S21A16` |
| **S-26** nâng bảng draft cũ `varchar(40)` → `varchar(64)` + CHECK 3 action; migration V11.0.0 chạy 2 lần rc=0 (lần 2 Flyway-style `psql -1`) trên DB disposable `s21_dev_s26`, PostgreSQL 16.16 thật; insert 3 action rc=0 (length 26/33/41, `_REPROVISION_SKIPPED` 41 ký tự); action lạ vẫn vi phạm `plugin_db_audit_action_check`; app/migrator/verifier insert rc=0, `UPDATE/DELETE` denied (cả role disposable `s21s26_*` lẫn grant thật `openerp_app/migrator/verifier`); cleanup drop DB/role `leftover_db=0`, `leftover_role=0` | **PASS** — `pre_s26_action_type_len=40`, `S26_RESULT=PASS`, `S26_DB_CHECKS=PASS` | `logs/sprint21-dev/s26-a.log` (gitignored); `src/backend/src/test/resources/s21/00b_pre_s26_audit_table.sql`, `02_s26_audit_action.sql`, `run_s26_db_checks.sh` |

### 4.1. File đã đổi

- `src/backend/src/main/resources/db/migration/V11.0.0__plugin_direct_db_control_plane.sql` (mới; cập nhật S-26 `varchar(64)` + 3 action + block idempotent)
- `src/backend/src/main/resources/db/migration/V11.0.1__plugin_data_access_mode.sql` (mới)
- `docker/postgres/init/04-create-plugin-db-roles.sql` (mới)
- `src/backend/src/test/resources/s21/00_fixture_baseline.sql`, `01_migration_verification.sql`, `run_wave1_db_checks.sh` (mới)
- `src/backend/src/test/resources/s21/00b_pre_s26_audit_table.sql`, `02_s26_audit_action.sql`, `run_s26_db_checks.sh` (mới — S-26, gồm nhánh nâng bảng draft cũ `varchar(40)`)
- `src/backend/src/test/java/com/vn9melody/openerp/modules/plugin/data/PluginMigrationLifecycleTest.java` (fallback `core_meta.plugin_db_audit.action` `varchar(40)` → `varchar(64)` theo S-26)
- `docs/sprints/sprint_21_plugin_direct_db/07_items/TASK-601_db_control_plane_roles_grants.md`, `TASK-620_provisioner_bootstrap_audit_sequence.md`

### 4.2. Chưa kiểm / Not Run

- Chưa chạy toàn bộ chuỗi Flyway V1→V11 trên database hoàn toàn trinh (test dùng fixture baseline V3/V7 subset + V10.0.0 thật trên DB disposable); chưa boot Quarkus/Flyway trên `openerp_dev`.
- Java service/DTO/SDK, API runtime, PgBouncer, network auth scram/mTLS ngoài local, backup/restore drill thật, QA E2E/TR: Not Run (ngoài Package A hoặc bước 08).
- `openerp_platform` runtime policy/audit chưa test (role tồn tại nhưng API platform chưa có); policy được tạo có điều kiện.

### 4.3. Rủi ro / cần Architect xác nhận

- **DES-DB 0.7 §3.4** đặt `uq_plugin_db_policy_tenant_default` trên biểu thức `((1))`; như vậy toàn cluster chỉ có một default `(tenant_id NOT NULL, plugin_key NULL)`, trái comment "một default theo tenant" và test matrix. Developer triển khai `(tenant_id)` để đúng ngữ nghĩa multi-tenant; cần Architect xác nhận/bump docs.
- **DES-DB 0.7 §5.5** không grant `USAGE core_meta` cho `openerp_control` nhưng §4.3/§4.4 grant EXECUTE fingerprint/gate cho control. Không có USAGE thì EXECUTE không dùng được; migration bổ sung `USAGE` schema (không thêm quyền bảng) và test `S21A08`. Cần Architect xác nhận khi bump docs.
- ~~**DES-DB 0.7 §5.6** có audit `RESTORE_CONTRACT_VIEW_DROP`/`_REPROVISION` nhưng CHECK `plugin_db_audit.action` (§3.5) không có hai giá trị này.~~ **Đã đóng bởi DES-DB/DES-API 0.8 (S-26):** CHECK + enum có đủ 3 action `RESTORE_CONTRACT_VIEW_DROP`/`_REPROVISION`/`_REPROVISION_SKIPPED`, `action varchar(64)`, migration idempotent; package C được phép ghi 3 action này.
- Package A gộp bảng backup/restore/health/key/attestation vào `V11.0.0` theo write scope HANDOFF-S21-007, trong khi DES §10.3 liệt kê `V11.0.3` riêng; PM/Architect xác nhận cách gộp.
- Trên volume dev cũ, Flyway sẽ fail-closed nếu chưa chạy `docker/postgres/init/04-create-plugin-db-roles.sql`/DBA runbook (đúng thiết kế D02). Cluster dev hiện đã có role `openerp_meta/migrator/control/provisioner/verifier`; password provisioner chưa đặt.
- `REVOKE CREATE, CONNECT ... FROM PUBLIC` đã áp cho `openerp_dev`, `openerp_test`, `openerp_read`, `openerp_tenant_dedicated`; các role login khác cần `GRANT CONNECT` tường minh nếu dùng các DB này.

## 5. Bàn giao và lịch sử

Files đổi, kiểm tra đã/chưa chạy, rủi ro/blocker, người nhận, bước tiếp. Chỉ Done khi reviewer/QA xác nhận; không tự chuyển Done từ build PASS.

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-08 | PM tạo item sau Design ready; giao Developer/QA theo dependency | READ-S21-001 1.3; CONF 1.1; DES-DB 0.7 |
| 0.2 | 2026-12-08 | Developer bàn giao Package A: V11.0.0/V11.0.1 + init 04 + test SQL/harness; chạy thật PostgreSQL 16.16 DB `openerp_test_s21` PASS (`WAVE1_RESULT=PASS`, S21A01–S21A16); chuyển `In Review`; ghi Not Run và 3 điểm cần Architect xác nhận (unique tenant default index, audit action restore contract view, gộp migration backup) | HANDOFF-S21-007 1.0; DES-DB 0.7; ADR-002 0.7; REV 1.3 |
| 0.3 | 2026-12-08 | Bổ sung kiểm chứng idempotency (apply lại V11.0.0/V11.0.1 lần 2) và grant `USAGE core_meta` cho `openerp_control` để EXECUTE fingerprint/gate dùng được; thêm assertion S21A08; ghi quan sát DES §5.5 | Test harness actual; DES-DB 0.7 §4.3/§4.4/§5.5 |
| 0.4 | 2026-12-08 | S-26 (HANDOFF-S21-010): V11.0.0 `action varchar(64)` + 3 action contract-view + block nâng bảng draft cũ idempotent; harness thật PG16.16 `s21_dev_s26`/role `s21s26_*` PASS (migration 2 lần rc=0, insert 26/33/41 ký tự, action lạ vi phạm CHECK, append-only + grant thật); đóng rủi ro DES-DB 0.7 §5.6; vẫn `In Review`, không Done | DES-DB 0.8 §3.5/§10.3; DES-API 0.8 §14.3/V-API-33; ADR-002 0.8; HANDOFF-S21-010 1.0; evidence 0.8 |
