# TASK-607 — Entity Registry và schema verification

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-607 / Task / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Severity / trạng thái | **High** / **Done (QA TR-S21-001 3.0 PASS sign-off 2026-12-15; PM DoD REV-S21-002 5.0 CLOSED 2026-12-15)** — Entity Registry/schema verification; AC-S21-06/14 Pass |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-pm` + QA/reviewer độc lập |
| Cập nhật / input version | 2026-12-08 / [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) 1.1; [SOL-S21-001](../05_solutions/01_SOL-S21-001_plugin_direct_db_solution.md) 0.6; [ADR-S21-001](../05_solutions/02_ADR-S21-001_plugin_db_access_model.md) 0.6; [ADR-S21-002](../05_solutions/03_ADR-S21-002_credential_migration_ownership.md) 0.7; [ADR-S21-003](../05_solutions/04_ADR-S21-003_protocol_disposition_rule_amendment.md) 0.6; [DES-ARCH](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) 0.6; [DES-DB](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) 0.7; [DES-API](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) 0.6; [DES-UI](../06_designs/ui/01_DES-UI-S21-001_plugin_db_admin_ui.md) 0.6 (N/A) |
| depends_on / blocks / parent | TASK-605 / TASK-608, TASK-611 / FEAT-73 |
| Write scope / baseline | `PluginEntityRegistrar.java`, `PluginSchemaBootstrap.java`, registry/resource test / `develop` `86198b68` + working tree Sprint 21 docs 0.6/0.7; Design ready `REV-001` 1.3 PASS + PM gate 2026-12-08 |

## 1. Mục tiêu và scope

Đăng ký entity plugin vào Entity Registry; schema verifier đối chiếu bảng/cột/version; thiếu/lệch fail-closed trước ACTIVE.

## 2. AC và truy vết

| AC | Kịch bản/điều kiện | Design/version | Test/evidence |
| :--- | :--- | :--- | :--- |
| AC-S21-06, AC-S21-07 | Verifier đối chiếu manifest/migration history; lệch → `PLUGIN_SCHEMA_VERIFY_FAILED`, không ACTIVE | CONF 1.1; DES-DB 0.7 §9.2/§9.3; DES-ARCH 0.6 §6.1 | `PluginEntityRegistrarVerifyTest` PASS; xem §4 |

## 3. Các thao tác

- [x] Hook `entityRegistrar.verify(...)` sau migration ở install/upgrade/rollback trước khi ACTIVE; `register(...)` giữ idempotent (ON CONFLICT).
- [x] Schema verifier đọc `information_schema.columns`/`tables` cho `table` + `fields`/`public_fields`; đối chiếu `plugin_schema_history` (version tồn tại, `status=APPLIED`, checksum khớp); lệch → `PLUGIN_SCHEMA_VERIFY_FAILED`.
- [x] `PluginSchemaBootstrap` verify sau migration; schema không managed (`public` legacy) bị bỏ qua, không đổi owner/không DDL.
- [x] Test entity thiếu bảng/cột, history thiếu, version `ROLLED_BACK` → fail-closed; manifest khớp → pass.

## 4. Tiêu chí và kiểm chứng

- [x] Đáp ứng AC/thiết kế hiện hành, có diff và docs liên quan.
- [x] Backend test trên PostgreSQL thật, không H2/mock; frontend không viết `.spec.ts`.
- [ ] Reviewer/QA xác nhận; E2E rollout 9 plugin thuộc TASK-611/618 (Not Run).

| Kiểm tra / baseline / môi trường | Kết quả | Evidence |
| :--- | :--- | :--- |
| `mvn -f src/backend/pom.xml -DskipTests compile` | **PASS** (exit 0, BUILD SUCCESS) | `logs/sprint21-dev/wave1-c-compile-2026-12-08.log` |
| Targeted tests PostgreSQL 16.16 (`openerp_test_s21f`, V11.0.0–V11.0.2) | **PASS 16/16**; `PluginEntityRegistrarVerifyTest` 5/5, 2026-12-08 20:07 | `logs/sprint21-dev/wave1-c-targeted-tests-2026-12-08.log` |
| Manifest/table/cột khớp | **PASS** — không throw | `verifiesManifestTablesColumnsAndVersions` |
| Thiếu cột/bảng | **PASS** — `PLUGIN_SCHEMA_VERIFY_FAILED` (message nêu `column missing`/`table missing`) | `failsClosedWhenManifestColumnIsMissing`, `failsClosedWhenTableIsMissing` |
| History thiếu / `ROLLED_BACK` | **PASS** — fail-closed | `failsClosedWhenMigrationIsNotApplied`, `failsClosedWhenMigrationWasRolledBack` |
| Startup bootstrap toàn bộ plugin thật (9 plugin) | **Not Run** — TASK-611/QA | — |

### Files đổi

- `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/service/PluginEntityRegistrar.java`
- `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/data/PluginSchemaBootstrap.java`
- `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/service/PluginLifecycleService.java` (hook verify)
- test: `PluginEntityRegistrarVerifyTest.java`, `PluginMigrationExecutorTest.java`, `PluginMigrationLifecycleTest.java`

### Rủi ro / blocker / Not Run

- Verifier dùng `EntityManager` của request transaction; cần `openerp_app` có USAGE schema + SELECT history/DML default privileges như V11/TenantDatasourceService đã cấp. Nếu grant thiếu, verifier fail-closed (đúng).
- Manifest entity dùng `fields`; một số manifest cũ chỉ có `public_fields`, verifier fallback và bỏ qua nếu không có mảng.
- Ledger legacy `storage_schema=public` bị bootstrap bỏ qua (không verify/migrate) — cần backfill/rollout ở TASK-611 nếu muốn direct-mode.
- Toàn bộ backend suite/E2E chưa chạy (Not Run).

## 5. Bàn giao và lịch sử

Files đổi, kiểm tra đã/chưa chạy, rủi ro/blocker, người nhận, bước tiếp. Chỉ Done khi reviewer/QA xác nhận; không tự chuyển Done từ build PASS.

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-08 | PM tạo item sau Design ready; giao Developer/QA theo dependency | READ-S21-001 1.3; CONF 1.1; DES-DB 0.7 |
| 0.2 | 2026-12-08 | Developer Package C: schema verifier + hook install/upgrade/rollback + guard managed schema; test PostgreSQL thật PASS 16/16; In Review | HANDOFF-S21-007 1.0; DES-DB 0.7 §9.2–§9.3 |
