# TASK-620 — Provisioner bootstrap + audit sequence grant

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-620 / Task / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Severity / trạng thái | **High** / **Done (QA TR-S21-001 3.0 PASS sign-off 2026-12-15; PM DoD REV-S21-002 5.0 CLOSED 2026-12-15)** — provisioner bootstrap/audit sequence; AC-S21-03/12 Pass |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-pm` + QA/reviewer độc lập |
| Cập nhật / input version | 2026-12-08 / [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) 1.1; [SOL-S21-001](../05_solutions/01_SOL-S21-001_plugin_direct_db_solution.md) 0.6; [ADR-S21-001](../05_solutions/02_ADR-S21-001_plugin_db_access_model.md) 0.6; [ADR-S21-002](../05_solutions/03_ADR-S21-002_credential_migration_ownership.md) 0.7; [ADR-S21-003](../05_solutions/04_ADR-S21-003_protocol_disposition_rule_amendment.md) 0.6; [DES-ARCH](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) 0.6; [DES-DB](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) 0.7; [DES-API](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) 0.6; [DES-UI](../06_designs/ui/01_DES-UI-S21-001_plugin_db_admin_ui.md) 0.6 (N/A) |
| depends_on / blocks / parent | TASK-601 / TASK-598, TASK-605, TASK-619 / FEAT-72 |
| Write scope / baseline | `docker/postgres/init/04-create-plugin-db-roles.sql`, `scripts/ops/s21/**`, test SQL / `develop` `86198b68` + working tree Sprint 21 docs 0.6/0.7; Design ready `REV-S21-001` 1.3 PASS + PM gate 2026-12-08 |

## 1. Mục tiêu và scope

Bootstrap role `openerp_provisioner` login, membership `openerp_migrator SET TRUE`, SUSET settings; grant sequence audit app/migrator/verifier + policy verifier; fail-closed nếu thiếu.

## 2. AC và truy vết

| AC | Kịch bản/điều kiện | Design/version | Test/evidence |
| :--- | :--- | :--- | :--- |
| AC-S21-06, AC-S21-12 | Theo CONF 1.1; chi tiết tại mục 1 và design link | CONF 1.1; DES-DB 0.7 / ADR-002 0.7 / DES-ARCH-API 0.6 | Not Run |

## 3. Các thao tác

- [x] Viết script init idempotent `docker/postgres/init/04-create-plugin-db-roles.sql`; không đưa password repo (provisioner tạo `LOGIN` nhưng password do ops set từ secret manager).
- [x] Cấp `pg_signal_backend`/`CREATEROLE` cho control; membership `INHERIT FALSE, SET TRUE`; SUSET settings cho provisioner; revoke PUBLIC CREATE/CONNECT trên các DB init.
- [x] Test provisioner login/chain, verifier audit insert (sequence+policy), NOLOGIN/SUSET/DDL denial; migration fail-closed khi thiếu role/settings (preflight trong V11.0.0).

## 4. Tiêu chí và kiểm chứng

- [ ] Đáp ứng AC/thiết kế hiện hành, có diff và docs liên quan.
- [ ] Backend test trên PostgreSQL/Redis thật, không H2/mock; frontend không viết `.spec.ts`.
- [ ] Tenant isolation, 4 khuôn mẫu API, i18n/Zero-Emoji/stable ID nếu có UI.
- [ ] Reviewer/QA xác nhận; phần N/A ghi lý do.

| Kiểm tra / baseline / môi trường | Kết quả | Evidence |
| :--- | :--- | :--- |
| `bash src/backend/src/test/resources/s21/run_wave1_db_checks.sh` trên PostgreSQL 16.16 thật (`openerp-postgres-primary`), DB disposable `openerp_test_s21`, role prefix `s21a_*` | **PASS** — exit 0, `WAVE1_RESULT=PASS`; init 04 + V11.0.0 preflight + verifier sequence/policy + login chain đều pass; cleanup drop DB/role `s21a_*` | `logs/sprint21-dev/wave1-a.log` (gitignored) |
| Script init idempotent, chạy lại nhiều lần không lỗi; V11.0.0/V11.0.1 apply lại lần 2 trên schema đã migrate cũng pass; không có password trong repo | **PASS** — `run_file postgres 04-create-plugin-db-roles.sql` chạy lặp; grep repo không có password provisioner thật (password test sinh bằng `openssl rand -hex` trong phiên, reset `PASSWORD NULL` sau test) | log wave1-a; file init |
| `openerp_meta/migrator/control/verifier` NOLOGIN; provisioner LOGIN; control `CREATEROLE` + member `pg_signal_backend`; các role khác không super/bypass/createdb/createrole | **PASS** — `S21A01`, `S21A02`, `S21A14` | log wave1-a |
| Provisioner login thật qua host/scram + `SHOW search_path=pg_catalog`; chain `SET LOCAL ROLE openerp_migrator → s21a_emp_owner` tạo bảng, owner đúng, audit `MIGRATION_ROLE_USED` ghi được | **PASS** — `S21A13`; `provisioner_identity=openerp_provisioner|pg_catalog`, `chain_table_owner=s21a_emp_owner`, `chain_audit_rows=1` | log wave1-a |
| Control không set SUSET (`log_statement`) nhưng set được GUC user (`search_path`); control tạo/drop role được; provisioner không `SET ROLE openerp_control` | **PASS** — `S21A08`; actual `permission denied to set parameter "log_statement"`; `permission denied to set role "openerp_control"` | log wave1-a |
| Verifier audit trực tiếp: `USAGE, SELECT` sequence + policy INSERT/SELECT; `INSERT ... RETURNING id` action `VERIFIER_ROLE_USED`; `UPDATE/DELETE` denied; app/migrator insert cũng pass | **PASS** — `S21A04`, `S21A09` | log wave1-a |
| Thiếu role/settings → migration fail-closed | **PASS (static + preflight code)** — V11.0.0 raise `PLUGIN_DB_CONTROL_ROLE_MISSING`/`PLUGIN_DB_PROVISIONER_NOT_READY` khi thiếu role, membership `SET TRUE` hoặc 4 role settings; chưa chạy kịch bản âm phá role thật trên cluster dùng chung (Not Run, xem 4.2) | migration §0; REV 1.3 M-05 evidence |
| `REVOKE CREATE, CONNECT ON DATABASE ... FROM PUBLIC` + grant CONNECT tường minh | **PASS** — `S21A12`, `S21A16`; ACL `=T/openerp,openerp=CTc/openerp,openerp_app=c/openerp,openerp_provisioner=c/openerp` | log wave1-a |
| `CREATE SCHEMA`/`CREATE DATABASE` denied cho plugin role; app `CREATE ROLE` denied | **PASS** — `S21A15`; actual `permission denied for database`, `permission denied to create database`, `permission denied to create role` | log wave1-a |

### 4.1. File đã đổi

- `docker/postgres/init/04-create-plugin-db-roles.sql` (mới)
- `src/backend/src/main/resources/db/migration/V11.0.0__plugin_direct_db_control_plane.sql` (preflight role/settings + sequence/policy verifier S-23)
- `src/backend/src/test/resources/s21/00_fixture_baseline.sql`, `01_migration_verification.sql`, `run_wave1_db_checks.sh` (mới)
- `docs/sprints/sprint_21_plugin_direct_db/07_items/TASK-601_db_control_plane_roles_grants.md`, `TASK-620_provisioner_bootstrap_audit_sequence.md`

### 4.2. Chưa kiểm / Not Run

- Không chạy kịch bản âm phá quyền role thật (`DROP ROLE`/`REVOKE` role settings) trên cluster dev dùng chung vì sẽ ảnh hưởng role prerequisite của các package khác; fail-closed được kiểm bằng code preflight và evidence runtime reviewer 1.3 (M-05).
- Chưa test login provisioner qua mTLS/network policy production; local test dùng host scram trong container. PgBouncer/API runtime: Not Run.
- Password provisioner production không có trong repo; ops phải set/rotate. Cluster dev hiện `PASSWORD NULL`.

### 4.3. Rủi ro

- `REVOKE CONNECT` trên các DB dev/test/read/dedicated đã áp; role login khác (ngoài `openerp`, `openerp_app`, `openerp_job`, `openerp_platform`, `openerp_provisioner`, `openerp_repl`) cần grant CONNECT tường minh.
- Nếu DBA settings job production dùng `ALTER ROLE ... IN DATABASE` thay vì role-level, preflight `rolconfig` của V11.0.0 sẽ fail-closed; runbook phải set role-level đúng DES §5.1.
- Script init chỉ xử lý 4 DB dev mặc định; DB target production/drill phải được pre-provision + revoke PUBLIC theo runbook M-06.

## 5. Bàn giao và lịch sử

Files đổi, kiểm tra đã/chưa chạy, rủi ro/blocker, người nhận, bước tiếp. Chỉ Done khi reviewer/QA xác nhận; không tự chuyển Done từ build PASS.

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-08 | PM tạo item sau Design ready; giao Developer/QA theo dependency | READ-S21-001 1.3; CONF 1.1; DES-DB 0.7 |
| 0.2 | 2026-12-08 | Developer bàn giao Package A: init 04 idempotent (role/membership/SUSET/revoke PUBLIC; không password), preflight fail-closed trong V11.0.0, sequence+policy verifier S-23; chạy thật PostgreSQL 16.16 DB `openerp_test_s21` PASS (`WAVE1_RESULT=PASS`, S21A01–S21A16, provisioner login/chain actual); chuyển `In Review`; ghi Not Run (âm phá role trên cluster dùng chung, mTLS/PgBouncer) | HANDOFF-S21-007 1.0; DES-DB 0.7; ADR-002 0.7; REV 1.3 |
| 0.3 | 2026-12-08 | Xác nhận thêm idempotency re-apply V11.0.0/V11.0.1 lần 2 trên schema đã migrate; không đổi nội dung bootstrap | Test harness actual |
