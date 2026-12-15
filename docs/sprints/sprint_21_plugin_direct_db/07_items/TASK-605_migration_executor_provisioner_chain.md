# TASK-605 — Migration executor provisioner→migrator→owner

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-605 / Task / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Severity / trạng thái | **High** / **Done (QA TR-S21-001 3.0 PASS sign-off 2026-12-15; PM DoD REV-S21-002 5.0 CLOSED 2026-12-15)** — migration executor/provisioner chain; AC-S21-06 Pass |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-pm` + QA/reviewer độc lập |
| Cập nhật / input version | 2026-12-08 / [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) 1.1; [SOL-S21-001](../05_solutions/01_SOL-S21-001_plugin_direct_db_solution.md) 0.6; [ADR-S21-001](../05_solutions/02_ADR-S21-001_plugin_db_access_model.md) 0.6; [ADR-S21-002](../05_solutions/03_ADR-S21-002_credential_migration_ownership.md) 0.7; [ADR-S21-003](../05_solutions/04_ADR-S21-003_protocol_disposition_rule_amendment.md) 0.6; [DES-ARCH](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) 0.6; [DES-DB](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) 0.7; [DES-API](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) 0.6; [DES-UI](../06_designs/ui/01_DES-UI-S21-001_plugin_db_admin_ui.md) 0.6 (N/A) |
| depends_on / blocks / parent | TASK-601, TASK-620 / TASK-606, TASK-607, TASK-608, TASK-611 / FEAT-73 |
| Write scope / baseline | `PluginMigrationExecutor.java`, `PluginSchemaBootstrap.java`, `TenantDatasourceService.java`, `PluginLifecycleService.java` (hook), test / `develop` `86198b68` + working tree Sprint 21 docs 0.6/0.7; Design ready `REV-S21-001` 1.3 PASS + PM gate 2026-12-08 |

## 1. Mục tiêu và scope

Migration kết nối `openerp_provisioner`, chain `SET LOCAL ROLE openerp_migrator` → `<schema>_owner`, chuyển owner object legacy, không login migrator; runtime không DDL.

## 2. AC và truy vết

| AC | Kịch bản/điều kiện | Design/version | Test/evidence |
| :--- | :--- | :--- | :--- |
| AC-S21-06, AC-S21-07 | Migration chỉ qua provisioner/migrator/owner; role/schema owner đúng; runtime không DDL | CONF 1.1; DES-DB 0.7 §5.2/§5.6/§9.3/§10; ADR-002 0.7 §2.1/§2.9/§2.10; DES-ARCH 0.6 §3.1/§5.2/§12 | `PluginMigrationLifecycleTest` PASS; compile PASS; xem §4 |

## 3. Các thao tác

- [x] Đổi provisioning/migration connection sang `openerp_provisioner` (cấu hình `openerp.plugin.db.provisioner.username/password`, fallback identity provisioning khi chưa cấu hình); preflight fail-closed `PLUGIN_DB_PROVISIONER_NOT_READY` (role phải LOGIN, migrator NOLOGIN, membership SET TRUE, `log_statement=ddl`, `log_parameter_max_length=0`, `search_path=pg_catalog`). Superuser chỉ được chấp nhận là DBA bootstrap/test path.
- [x] Tạo `<schema>_owner`/`<schema>_backup` NOLOGIN, chuyển owner schema/table/sequence/view/function/type legacy, grant owner cho migrator `WITH INHERIT FALSE, SET TRUE`, grant `<schema>_app` least privilege (USAGE + DML/sequence, không CREATE/TRUNCATE), backup SELECT-only, default privileges, role `tenant_<id8>_reader` khi `core_read` có mặt.
- [x] Chain migration `SET LOCAL ROLE openerp_migrator` → `SET LOCAL ROLE <schema>_owner`, `RESET ROLE` trước commit; advisory lock một writer; audit `MIGRATION_ROLE_USED` bằng migrator ở transaction riêng trước/sau DDL (không ghi khi đang owner).
- [x] Guard schema: chỉ `<schema-prefix><id8>_<plugin>` (mặc định `tenant_...`) mới được provision/migrate; ledger legacy `storage_schema=public` bị bỏ qua ở startup, không đổi owner `public`.

## 4. Tiêu chí và kiểm chứng

- [x] Đáp ứng AC/thiết kế hiện hành, có diff và docs liên quan.
- [x] Backend test trên PostgreSQL thật, không H2/mock; frontend không viết `.spec.ts`.
- [ ] Reviewer/QA xác nhận; E2E/Q14 thuộc TASK-618/QA (Not Run ở Package C).

| Kiểm tra / baseline / môi trường | Kết quả | Evidence |
| :--- | :--- | :--- |
| `mvn -f src/backend/pom.xml -DskipTests compile` (JDK 21, `develop` + working tree) | **PASS** (exit 0, BUILD SUCCESS) | `logs/sprint21-dev/wave1-c-compile-2026-12-08.log` |
| `mvn -f src/backend/pom.xml -Dtest=PluginMigrationExecutorTest,PluginMigrationLifecycleTest,PluginEntityRegistrarVerifyTest,PluginMigrationSchemaGuardTest,PluginProvisionerChainPgTest -Dquarkus.datasource.jdbc.url=jdbc:postgresql://localhost:5432/openerp_test_s21f test` trên PostgreSQL 16.16 thật, DB disposable `openerp_test_s21f` (Flyway V11.0.0–V11.0.2) | **PASS 16/16** (Executor 3, Lifecycle 5, Registrar 5, SchemaGuard 2, ProvisionerChain 1), 2026-12-08 20:07 | `logs/sprint21-dev/wave1-c-targeted-tests-2026-12-08.log` |
| Non-superuser `openerp_provisioner` LOGIN → preflight → `SET LOCAL ROLE openerp_migrator` → `SET LOCAL ROLE <schema>_owner` → DDL rồi rollback | **PASS** (test `PluginProvisionerChainPgTest.nonSuperuserProvisionerSetsMigratorThenOwner`, chạy lại trên code cuối) | `logs/sprint21-dev/wave1-c-provisioner-chain-2026-12-08.log` |
| Preflight từ chối role không phải provisioner | **PASS** (`PLUGIN_DB_PROVISIONER_NOT_READY`) | `PluginMigrationLifecycleTest.provisionerPreflightRejectsNonProvisionerLogin` |
| Chạy toàn bộ backend suite / E2E Q14 / QA Dual-Mode | **Not Run** — ngoài write scope Package C; cần TASK-618/QA | — |

### Files đổi

- `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/data/PluginMigrationExecutor.java`
- `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/data/PluginSchemaBootstrap.java`
- `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/datasource/TenantDatasourceService.java`
- `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/service/PluginLifecycleService.java` (hook install/upgrade/rollback)
- `src/backend/src/test/java/com/vn9melody/openerp/modules/plugin/data/PluginMigrationExecutorTest.java`
- `src/backend/src/test/java/com/vn9melody/openerp/modules/plugin/data/PluginMigrationLifecycleTest.java`
- `src/backend/src/test/java/com/vn9melody/openerp/modules/plugin/data/PluginMigrationSchemaGuardTest.java`
- `src/backend/src/test/java/com/vn9melody/openerp/modules/plugin/data/PluginProvisionerChainPgTest.java`

### Rủi ro / blocker / Not Run

- **Blocked (một phần):** test đã chứng minh LOGIN non-superuser `openerp_provisioner` (password tạm, reset sau test) chạy được preflight + chain; nhưng config ops `openerp.plugin.db.provisioner.username/password` và `openerp.plugin.provisioning.username` (DBA/DB owner) chưa có trong repo/test profile. Ops phải set qua secret store khi triển khai (TASK-614).
- Schema/role provisioning vẫn yêu cầu identity DBA/DB owner (CREATE SCHEMA, ALTER OWNER, CREATEROLE); `openerp_provisioner` chỉ dùng cho migration/provisioning chain. Ghi rõ để deployment guide TASK-614 cấu hình.
- Ledger legacy `storage_schema=public` (seed V9.0.0 attendance) bị bỏ qua bởi bootstrap; không tự đổi owner public. Cần backfill dữ liệu/ledger ở task rollout (TASK-611) nếu muốn direct-mode cho plugin đó.
- Audit/run ghi best-effort khi `core_meta`/bảng chưa tồn tại (Package A); sau V11 ghi thật, test audit đã PASS với bảng V11.
- Proof gate destructive là hook `BackupProofGate`; khi chưa có bean (TASK-616), migration destructive/requires_backup fail-closed `PLUGIN_DB_BACKUP_PROOF_REQUIRED` — đúng thiết kế, chưa phải TASK-616.

## 5. Bàn giao và lịch sử

Files đổi, kiểm tra đã/chưa chạy, rủi ro/blocker, người nhận, bước tiếp. Chỉ Done khi reviewer/QA xác nhận; không tự chuyển Done từ build PASS.

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-08 | PM tạo item sau Design ready; giao Developer/QA theo dependency | READ-S21-001 1.3; CONF 1.1; DES-DB 0.7 |
| 0.2 | 2026-12-08 | Developer Package C: triển khai provisioner chain/owner/backup/preflight/audit; test PostgreSQL 16.16 PASS 16/16; chuyển In Review, ghi blocker cấu hình provisioner/DBA và legacy `public` | HANDOFF-S21-007 1.0; DES-DB 0.7 §5.2/§5.6/§9.3/§10; ADR-002 0.7 |
