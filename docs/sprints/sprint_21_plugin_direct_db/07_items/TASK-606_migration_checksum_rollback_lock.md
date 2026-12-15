# TASK-606 — Migration checksum/rollback/advisory lock

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-606 / Task / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Severity / trạng thái | **High** / **Done (QA TR-S21-001 3.0 PASS sign-off 2026-12-15; PM DoD REV-S21-002 5.0 CLOSED 2026-12-15)** — migration checksum/rollback/lock; AC-S21-06 Pass (BUG-328/329 Resolved) |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-pm` + QA/reviewer độc lập |
| Cập nhật / input version | 2026-12-08 / [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) 1.1; [SOL-S21-001](../05_solutions/01_SOL-S21-001_plugin_direct_db_solution.md) 0.6; [ADR-S21-001](../05_solutions/02_ADR-S21-001_plugin_db_access_model.md) 0.6; [ADR-S21-002](../05_solutions/03_ADR-S21-002_credential_migration_ownership.md) 0.7; [ADR-S21-003](../05_solutions/04_ADR-S21-003_protocol_disposition_rule_amendment.md) 0.6; [DES-ARCH](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) 0.6; [DES-DB](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) 0.7; [DES-API](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) 0.6; [DES-UI](../06_designs/ui/01_DES-UI-S21-001_plugin_db_admin_ui.md) 0.6 (N/A) |
| depends_on / blocks / parent | TASK-605 / TASK-607, TASK-608 / FEAT-73 |
| Write scope / baseline | `PluginMigrationExecutor.java`, `tools/open-erp-cli/**`, `plugins/*/migrations/**` (tooling only) / `develop` `86198b68` + working tree Sprint 21 docs 0.6/0.7; Design ready `REV-001` 1.3 PASS + PM gate 2026-12-08 |

## 1. Mục tiêu và scope

Checksum normalized, rollback file/checksum, một writer/advisory lock, không chạy trùng; destructive flag/requires_backup.

## 2. AC và truy vết

| AC | Kịch bản/điều kiện | Design/version | Test/evidence |
| :--- | :--- | :--- | :--- |
| AC-S21-06, AC-S21-07 | Checksum/history/lock/rollback fail-closed; destructive cần backup proof | CONF 1.1; DES-DB 0.7 §10.1–§10.4; ADR-002 0.7 §2.9/§2.10 | `PluginMigrationExecutorTest`, `PluginMigrationLifecycleTest` PASS; xem §4 |

## 3. Các thao tác

- [x] Checksum SHA-256 normalized (CRLF→LF, bỏ BOM UTF-8, prefix `sha256:`); history lưu version/checksum/rollback_file/rollback_checksum/destructive/applied_by/execution_ms/status; phát hiện version trùng trong manifest.
- [x] Rollback theo rollback_file/rollback_checksum khai báo; kiểm checksum trước khi chạy; chỉ rollback khi history `APPLIED` và checksum khớp; cập nhật `ROLLED_BACK`, ghi `plugin_migration_run` direction DOWN.
- [x] Advisory lock `pg_advisory_xact_lock(hashtext('plugin_migration:' || schema))` + `lock_timeout`; fail `PLUGIN_MIGRATION_LOCK_TIMEOUT` khi writer khác giữ lock.
- [x] `destructive`/`requires_backup`: hook `BackupProofGate` (TASK-616); thiếu proof → fail-closed `PLUGIN_DB_BACKUP_PROOF_REQUIRED`, audit `BACKUP_PROOF_DENIED`, không chạy DDL.
- [x] Migration đã `APPLIED` cùng checksum → bỏ qua idempotent; khác checksum → `PLUGIN_MIGRATION_CHECKSUM_MISMATCH`; retry sau `FAILED`/`ROLLED_BACK` được phép và cập nhật history.
- [x] `plugin_migration_run` ghi SUCCEEDED/FAILED/ROLLED_BACK (best-effort khi Package A chưa có bảng); audit `MIGRATION_ROLE_USED` các phase STARTED/SUCCEEDED/FAILED/ROLLED_BACK ở transaction riêng.

## 4. Tiêu chí và kiểm chứng

- [x] Đáp ứng AC/thiết kế hiện hành, có diff và docs liên quan.
- [x] Backend test trên PostgreSQL thật, không H2/mock; frontend không viết `.spec.ts`.
- [ ] Reviewer/QA xác nhận.

| Kiểm tra / baseline / môi trường | Kết quả | Evidence |
| :--- | :--- | :--- |
| `mvn -f src/backend/pom.xml -DskipTests compile` | **PASS** (exit 0, BUILD SUCCESS) | `logs/sprint21-dev/wave1-c-compile-2026-12-08.log` |
| Targeted tests PostgreSQL 16.16 (`openerp_test_s21f`, V11.0.0–V11.0.2) | **PASS 16/16** (Executor 3, Lifecycle 5, Registrar 5, SchemaGuard 2, ProvisionerChain 1), 2026-12-08 20:07 | `logs/sprint21-dev/wave1-c-targeted-tests-2026-12-08.log` |
| Migration trùng/checksum sai | **PASS** — `PLUGIN_MIGRATION_CHECKSUM_MISMATCH`, không apply DDL | `PluginMigrationExecutorTest` |
| Rollback file/checksum + trạng thái | **PASS** — bảng bị drop, history `ROLLED_BACK`; rollback lần 2 `PLUGIN_MIGRATION_ROLLBACK_UNAPPLIED` | `PluginMigrationLifecycleTest.rollbackUsesDeclaredFileChecksumAndKeepsHistory` |
| Advisory lock timeout một writer | **PASS** — `PLUGIN_MIGRATION_LOCK_TIMEOUT` sau ~5s | `PluginMigrationLifecycleTest.advisoryLockTimeoutFailsOneWriter` |
| Destructive/requires_backup thiếu proof | **PASS** — `PLUGIN_DB_BACKUP_PROOF_REQUIRED`, không tạo bảng | `PluginMigrationLifecycleTest.destructiveMigrationFailsClosedWithoutBackupProofGate` |
| Audit transaction riêng khi DDL fail | **PASS** — audit FAILED tồn tại sau rollback DDL; `plugin_migration_run` có SUCCEEDED/FAILED | `PluginMigrationLifecycleTest.auditIsWrittenInSeparateTransactionsEvenWhenDdlFails` |
| CLI/template migrations cập nhật | **Not Run/N/A Package C** — tooling CLI nằm ngoài write scope; manifest đã đọc metadata rollback/destructive/requires_backup | — |

### Files đổi

- `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/data/PluginMigrationExecutor.java`
- test: `PluginMigrationExecutorTest.java`, `PluginMigrationLifecycleTest.java`, `PluginMigrationSchemaGuardTest.java`

### Rủi ro / blocker / Not Run

- Proof gate thật (attestation/token, HEAD/checksum/key) thuộc TASK-616; Package C chỉ dựng hook fail-closed. QA cần test token lifecycle ở TASK-616/618.
- `plugin_migration_run`/audit ghi best-effort nếu bảng control-plane chưa tồn tại (Package A); trên V11 test đã ghi thật.
- CLI/template rollback metadata (REFACTOR-9) chưa nằm trong Package C; manifest parser đã hỗ trợ `rollback_file`, `rollback_checksum`, `destructive`, `requires_backup`.
- Toàn bộ backend suite/E2E chưa chạy (Not Run).

## 5. Bàn giao và lịch sử

Files đổi, kiểm tra đã/chưa chạy, rủi ro/blocker, người nhận, bước tiếp. Chỉ Done khi reviewer/QA xác nhận; không tự chuyển Done từ build PASS.

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-08 | PM tạo item sau Design ready; giao Developer/QA theo dependency | READ-S21-001 1.3; CONF 1.1; DES-DB 0.7 |
| 0.2 | 2026-12-08 | Developer Package C: checksum/rollback/lock/destructive/audit; test PostgreSQL thật PASS 16/16; In Review | HANDOFF-S21-007 1.0; DES-DB 0.7 §10.1–§10.4 |
