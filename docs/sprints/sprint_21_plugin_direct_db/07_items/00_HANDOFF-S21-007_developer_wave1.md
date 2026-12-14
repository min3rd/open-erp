# HANDOFF-S21-007 — Developer Wave 1 (DB control plane, contract/DTO, migration executor)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | HANDOFF-S21-007 / Developer work order / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Trạng thái / phiên bản / cập nhật | **Ready — PM giao Developer Wave 1 sau Design ready READY** / 1.0 / 2026-12-08 |
| Baseline | `develop` `86198b68` + working tree Sprint 21 docs 0.6/0.7 + 32 item; PostgreSQL 16.16 thật, Redis 7.2 |
| Input | [READ-S21-001](../00_READING_GUIDE.md) 1.4; [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) 1.1; [DES-DB](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) 0.7; [DES-ARCH](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) 0.6; [DES-API](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) 0.6; [ADR-002](../05_solutions/03_ADR-S21-002_credential_migration_ownership.md) 0.7; [REV-S21-001 1.3](../09_review/01_REV-S21-001_independent_design_review.md) PASS |
| Điều kiện vào | Design ready READY; 0 Critical/High; không sửa `05_solutions/**`, `06_designs/**`, `09_review/**`, `04_confirmation/**`, `AGENTS.md`, `.agents/rules/**`; không commit/push |
| Nguyên tắc chung | Tenant `tenant_id` lấy từ context đã xác thực, không tin client; 4 khuôn mẫu API; `ResponseKey`/error code UPPER_SNAKE_CASE; DTO record/class, cấm `Map<String,Object>`; backend test PostgreSQL/Redis thật, cấm H2/mock; frontend không `.spec.ts`; 100% i18n/Zero-Emoji/stable ID nếu có UI; không hardcode secret. |

## Package A — DB control plane + provisioner bootstrap (TASK-601, TASK-620)

- **Write scope:** `src/backend/src/main/resources/db/migration/V11.0.0__plugin_direct_db_control_plane.sql`, `V11.0.1__plugin_data_access_mode.sql`; `docker/postgres/init/04-create-plugin-db-roles.sql` (mới hoặc mở rộng file init hiện hành); test SQL trong `src/backend/src/test/resources/s21/**`; được cập nhật `TASK-601_*.md`, `TASK-620_*.md`.
- **Không ghi:** Java service/DTO/SDK, `06_designs/**`, `05_solutions/**`, plugin manifests.
- **Output:** migration idempotent tạo `core_meta`/`core_read`, bảng control plane tối thiểu (`plugin_db_policy`, `plugin_db_role_binding`, `plugin_db_credential`, `plugin_db_secret`, `plugin_db_audit`, `plugin_migration_run`, `plugin_cross_plugin_grant`, backup/restore/health/key/attestation theo DES §3), role `openerp_meta/control/migrator/provisioner/verifier`, function `op_plugin_tenant`/`op_schema_fingerprint`, RLS/FORCE policy, grant least privilege, sequence audit + policy verifier (S-23), `tenant_plugins.data_access_mode`; bootstrap `openerp_provisioner` login/membership `SET TRUE`, SUSET settings, revoke PUBLIC CREATE/CONNECT.
- **Kiểm chứng:** chạy migration trên DB disposable `openerp_test_s21` (PostgreSQL 16.16 thật); verify role attributes `rolsuper/rolbypassrls/rolcreatedb/rolcreaterole=false`, meta/migrator/control/verifier NOLOGIN, provisioner LOGIN + `pg_has_role SET`, RLS tenant A/B, audit `INSERT RETURNING id`, verifier sequence+policy, `CREATE SCHEMA/DATABASE` denied; lưu log `logs/sprint21-dev/wave1-a.log` (gitignored) hoặc `08_testing/evidence` (không tạo TR).

## Package B — Contract/DTO/error code (TASK-596)

- **Write scope:** `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/db/dto/**`, `.../db/api/**` (mới); `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/api/PluginErrorCode.java` (chỉ thêm hằng số), `PluginResponseKey.java` (chỉ thêm key); test `.../db/dto/**`; được cập nhật `TASK-596_*.md`.
- **Không ghi:** migration SQL, `PluginMigrationExecutor`/`PluginSchemaBootstrap`, SDK, `06_designs/**`, `05_solutions/**`.
- **Output:** DTO record cho connection descriptor/credential issue-rotate-revoke/backup/restore/health/proof/token; enum action/status; `PLUGIN_DB_*` error code + ResponseKey; đúng 4 khuôn mẫu API, `errors[]` không tiếng Việt; secret redacted.
- **Kiểm chứng:** `mvn -f src/backend/pom.xml -DskipTests -q compile` exit 0; unit test serialize/deserialize/redaction/4 template; ghi log.

## Package C — Migration executor provisioner chain (TASK-605, TASK-606, TASK-607)

- **Write scope:** `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/data/PluginMigrationExecutor.java`, `PluginSchemaBootstrap.java`, `src/backend/.../modules/plugin/datasource/TenantDatasourceService.java`, `src/backend/.../modules/plugin/service/PluginLifecycleService.java` (chỉ hook), `PluginEntityRegistrar.java`; test `.../plugin/data/**`; được cập nhật `TASK-605_*.md`, `TASK-606_*.md`, `TASK-607_*.md`.
- **Không ghi:** migration V11 files (Package A), DTO/error code (Package B), SDK, `06_designs/**`.
- **Output:** kết nối provisioning `openerp_provisioner`; chain `SET LOCAL ROLE openerp_migrator` → `<schema>_owner`; tạo/chuyển owner `<schema>_owner`/`_backup`; checksum normalized/advisory lock/rollback; entity registry/schema verifier; audit `MIGRATION_ROLE_USED` đúng điểm; runtime không DDL.
- **Kiểm chứng:** test trên PostgreSQL thật sau khi Package A migration có mặt (nếu chưa, code + unit test trước, ghi Blocked chờ A); migration trùng/checksum sai/lock timeout/rollback; entity/schema lệch fail-closed; log actual.

## Bàn giao chung

- Cập nhật task file tương ứng: trạng thái `In Progress` → `In Review` khi xong, ghi file đổi/lệnh/actual/blocker; không tự chuyển `Done` (PM/QA xác nhận).
- Trả PM: task ID, file đổi, build/test đã chạy, kết quả, phần Blocked/Not Run, rủi ro. Không tuyên bố Sprint Done/QA Pass/DoD.
- Nếu phát hiện thiếu design/contract: dừng phần bị chặn, ghi blocker; không tự mở rộng scope hoặc sửa design.

## Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-08 | PM tạo work order Wave 1 (A DB control plane 601/620; B contract/DTO 596; C migration executor 605–607) sau Design ready READY | READ 1.4; REV 1.3; DES-DB 0.7; DES-API 0.6 |
