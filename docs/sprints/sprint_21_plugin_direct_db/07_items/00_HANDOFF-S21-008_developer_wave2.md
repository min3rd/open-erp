# HANDOFF-S21-008 — Developer Wave 2 (credential, views/security, SDK)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | HANDOFF-S21-008 / Developer work order / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Trạng thái / phiên bản / cập nhật | **Ready — PM giao Wave 2 sau Wave 1 (DB/DTO/migration)** / 1.0 / 2026-12-08 |
| Baseline | `develop` `86198b68` + working tree Sprint 21 docs 0.6/0.7 + 32 item + Wave 1 code; PostgreSQL 16.16 thật, Redis 7.2 |
| Input | [READ-S21-001](../00_READING_GUIDE.md) 1.4; [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) 1.1; [DES-DB](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) 0.7; [DES-ARCH](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) 0.6; [DES-API](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) 0.6; [ADR-002](../05_solutions/03_ADR-S21-002_credential_migration_ownership.md) 0.7; [REV-S21-001 1.3](../09_review/01_REV-S21-001_independent_design_review.md) PASS; HANDOFF-S21-007 |
| Điều kiện vào | Wave 1 Package A (migration V11.0.0/1, role/provisioner) và Package B (DTO/error code) đã bàn giao; nếu chưa, đọc contract và code trước, ghi Blocked phần runtime. Không sửa `05_solutions/**`, `06_designs/**`, `09_review/**`, `04_confirmation/**`, rules; không commit/push. |

## Package D — Credential lifecycle + DBA settings gate (TASK-597, TASK-598, TASK-619)

- **Write scope:** `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/db/secret/**`, `.../db/credential/**`, `.../db/settings/**`, `.../db/resource/PluginDbConnectionResource.java` (mới), test `.../db/secret/**`, `.../db/credential/**`, `.../db/settings/**`; cập nhật `TASK-597/598/619_*.md`.
- **Không ghi:** `db/dto/**`/`db/api/**` (Package B), migration V11 (Package A), `db/view/**`, `db/backup/**`, SDK, design/review.
- **Output:** SecretStore encrypted/Vault-ready; credential issue/rotate/revoke theo (tenant, plugin); role generation `pdb_*`, binding `PENDING_DBA`, chỉ ACTIVE khi settings APPLIED; TTL/rotation/revocation; `Cache-Control: no-store`; audit credential/settings trong `db/credential/**`; fail-closed `PLUGIN_DB_PROVISIONER_NOT_READY`/`PLUGIN_DB_LOG_SETTINGS_PENDING`.
- **Kiểm chứng:** PostgreSQL 16.16 thật; issue/rotate/revoke, secret không log/response/DB plaintext, kết nối mới fail sau revoke, TTL/expiry, cross-tenant; settings PENDING/APPLIED/EXPIRED; role `NOLOGIN` trước APPLIED. Ghi log.

## Package E — Core-read/contract views + security/audit tests (TASK-602, TASK-603, TASK-604)

- **Write scope:** `src/backend/src/main/java/.../modules/plugin/db/view/**`, migration `src/backend/src/main/resources/db/migration/V11.0.2__plugin_core_read_contract_views.sql` (mới), test `.../db/view/**`, `.../db/security/**`, `scripts/qa/s21/**`; cập nhật `TASK-602/603/604_*.md`.
- **Không ghi:** migration V11.0.0/1/3/4, `db/credential/**`, `db/dto/**`, SDK, design/review.
- **Output:** `core_read.user_scope_v`/`user_manager_edge_v`/`department_closure_v` lọc `op_plugin_tenant()`; `PluginDbContractViewService` allowlist producer/consumer, owner `openerp_meta`, grant consumer `_app`, preflight fail-closed; test cross-tenant/plugin/GUC spoof/DDL denial/rotation/audit append-only/leak scan.
- **Kiểm chứng:** chạy migration trên DB thật; SQL test cross-tenant 0 row, base table denied, contract view chỉ tenant hiện tại, revoke mất quyền; test JUnit/script thật (không H2/mock); lưu log.

## Package F — SDK direct pool/quota/replica + dual-mode (TASK-599, TASK-600, REFACTOR-7)

- **Write scope:** `plugins/sdk/pom.xml`, `plugins/sdk/src/main/java/com/vn9melody/openerp/plugin/sdk/data/**`, test `plugins/sdk/src/test/java/.../data/**`; cập nhật `TASK-599/600_*.md`, `REFACTOR-7_*.md`.
- **Không ghi:** backend Java, migration, plugin manifests, design/review.
- **Output:** `PluginDataAccess` facade + `DirectPluginDataAccess`/`GatewayPluginDataAccess`/`ShadowPluginDataAccess`; `PluginDbConnectionManager` pool per tenant/plugin; `PluginDbClient` parameterized query/update/transaction, quota/timeout/row limit, primary write/replica read/read-after-write, validate `session_user`/`op_plugin_tenant`, không log secret; config `plugin.data.mode` + kill switch; giữ `PluginDataClient` tương thích.
- **Kiểm chứng:** `mvn -f plugins/sdk/pom.xml -DskipTests -q package` exit 0; test direct query/write schema, cross-tenant denied, DDL denied, injection, pool exhaustion/revoke; compile 9 plugin nếu khả thi; ghi log.

## Bàn giao chung

- Cập nhật task file `In Progress` → `In Review` khi xong; ghi file đổi/lệnh/actual/blocker; không tự `Done`.
- Trả PM: task ID, file đổi, build/test, actual, Blocked/Not Run, rủi ro. Không tuyên bố Sprint Done/QA Pass/DoD.
- Nếu contract/DB chưa sẵn: dừng phần runtime, ghi blocker; không tự sửa design/migration của package khác.

## Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-08 | PM tạo Wave 2 (D credential/settings; E views/security; F SDK) sau Design ready READY | READ 1.4; REV 1.3; DES-DB 0.7; DES-API 0.6 |
