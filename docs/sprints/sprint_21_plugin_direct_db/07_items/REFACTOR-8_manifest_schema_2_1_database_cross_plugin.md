# REFACTOR-8 — Manifest schema 2.1 database/cross_plugin_reads

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | REFACTOR-8 / Refactor / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Severity / trạng thái | **Medium** / **Done (QA TR-S21-001 3.0 PASS sign-off 2026-12-15; PM DoD REV-S21-002 5.0 CLOSED 2026-12-15)** — manifest schema 2.1 validation install/upgrade PASS (HANDOFF-S21-014, 9/9 manifest DIRECT); AC-S21-15 Pass |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-pm` + QA/reviewer độc lập |
| Cập nhật / input version | 2026-12-08 / [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) 1.1; [SOL-S21-001](../05_solutions/01_SOL-S21-001_plugin_direct_db_solution.md) 0.8; [ADR-S21-001](../05_solutions/02_ADR-S21-001_plugin_db_access_model.md) 0.8; [ADR-S21-002](../05_solutions/03_ADR-S21-002_credential_migration_ownership.md) 0.8; [ADR-S21-003](../05_solutions/04_ADR-S21-003_protocol_disposition_rule_amendment.md) 0.8; [DES-ARCH](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) 0.8; [DES-DB](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) 0.8; [DES-API](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) 0.8; [DES-UI](../06_designs/ui/01_DES-UI-S21-001_plugin_db_admin_ui.md) 0.8 (N/A); [HANDOFF-S21-012](00_HANDOFF-S21-012_developer_rollout_protocol.md) 1.0 Package R1 |
| depends_on / blocks / parent | TASK-602, TASK-611 / TASK-618 / FEAT-72 |
| Write scope / baseline | `PluginManifest.java`, `PluginDescriptorRegistry.java`, `plugins/*/plugin.json`, `tools/open-erp-cli/**`, test manifest / `develop` `86198b68` + working tree Sprint 21 docs 0.8; Design ready `REV-S21-001` 1.3 PASS + PM gate 2026-12-08 |

## 1. Mục tiêu và scope

Chuẩn hóa `database` (pool/quota/replica) và `cross_plugin_reads` (producer/contract/view/columns/version); validate/allowlist, fail-closed.

## 2. AC và truy vết

| AC | Kịch bản/điều kiện | Design/version | Test/evidence |
| :--- | :--- | :--- | :--- |
| AC-S21-04, AC-S21-13 | Schema 2.1 `database` (pool/quota/replica) + `cross_plugin_reads` (producer/contract/view/columns/version); 2.0 vẫn đọc được; thiếu/sai contract fail-closed | CONF 1.1; DES-DB 0.8 / DES-ARCH-API 0.8; ADR-003 0.8 §2.5 | 10 test backend PASS; 15 test CLI PASS; 9 manifest parse PASS |

## 3. Các thao tác

- [x] Mở rộng parser/validator backward-compatible 2.0; `schema_version` 2.0/2.1, mặc định GATEWAY khi thiếu `database`.
- [x] Cập nhật manifest 9 plugin; chỉ allowlist contract view/cột, không cấp bảng gốc.
- [x] Test thiếu/sai version → `PLUGIN_CROSS_PLUGIN_CONTRACT_MISSING` (JUnit + CLI).
- [x] CLI `validate`/`upgrade`/template hỗ trợ 2.1.

## 4. Tiêu chí và kiểm chứng

- [x] Giữ hành vi plugin hiện hữu; `mvn -f plugins/pom.xml -DskipTests -q package` PASS 9/9.
- [x] Backend test manifest PASS; SDK direct test trên PostgreSQL 16.16 thật PASS; không frontend `.spec.ts`.
- [x] Install/upgrade gọi validator 2.1 (`validateManifest2`) + field type `integer`/`time`/`number`; fail-closed `PLUGIN_CROSS_PLUGIN_CONTRACT_MISSING`.
- [ ] Reviewer/QA xác nhận.

| Kiểm tra / baseline / môi trường | Kết quả | Evidence |
| :--- | :--- | :--- |
| `PluginManifestSchema21Test` + `PluginManifestParsingTest` | **PASS** 10 test, 0 fail | Backend thật (working tree Sprint 21); không còn bản copy |
| `mvn -f src/backend/pom.xml -DskipTests -q compile` | **PASS** exit 0 | Maven 3.9.12, Java 21.0.12, HANDOFF-S21-014 |
| `PluginAdminServiceManifestValidationTest` | **PASS** 9 test, 0 fail | 2.1 hợp lệ/thiếu contract/sai view/sai version/relation thiếu contract + 2.0 + 9 manifest thật; không cần DB |
| `npm test` (`tools/open-erp-cli`) | **PASS** 15 test, 0 fail | Validate thiếu version → `PLUGIN_CROSS_PLUGIN_CONTRACT_MISSING`; rollout dry-run/apply |
| `mvn -f plugins/pom.xml -DskipTests -q package` | **PASS** exit 0 | 9 plugin `quarkus-app` |
| Parse 9 `plugins/*/plugin.json` schema 2.1 | **PASS** | Trong `PluginManifestSchema21Test.allNinePluginManifestsParseAsSchema21` |

## 5. Bàn giao và lịch sử

**Files đã sửa:** `PluginManifest.java` (record `Database`/`CrossPluginRead`, parse/validate, hằng `CROSS_PLUGIN_CONTRACT_MISSING`), `PluginDescriptorRegistry.java` (allowlist relation cross-plugin cho 2.1), 9 `plugin.json`, `PluginManifestSchema21Test.java`, `PluginAdminService.java` + `PluginAdminServiceManifestValidationTest.java` (HANDOFF-S21-014: install/upgrade 2.0/2.1), `tools/open-erp-cli/src/lib/manifest.js`, `templates.js`, `commands/upgrade.js`, `commands/rollout.js`, test CLI.

**Hành vi validator:**
- `database` thiếu → mặc định `GATEWAY`/`TENANT_PLUGIN`/`1.0`/5/3000/1000/`CONTROLLED` (2.0 tương thích).
- `database.access` lạ, `schema`/`runtime_role` khác `TENANT_PLUGIN`, `read_replica` lạ, pool/quota ngoài biên → `PLUGIN_DATA_MANIFEST_INVALID` fail-closed.
- `cross_plugin_reads`: thiếu producer/contract/view/columns/version, view sai `api_*_v`, cột `*`/trùng, version khác `1.0`, trùng contract → `PLUGIN_CROSS_PLUGIN_CONTRACT_MISSING`.
- Quan hệ `target=plugin:<producer>...` trong manifest 2.1 không có contract tương ứng → `PLUGIN_CROSS_PLUGIN_CONTRACT_MISSING` tại `PluginDescriptorRegistry` (runtime) và `PluginAdminService` (install/upgrade).
- Producer export và consumer read dùng cùng schema entry; `producer == pluginKey` là export, khác là consumer allowlist.

**Rủi ro/blocker:** ~~`PluginAdminService.validateManifest2` (ngoài write scope) chỉ chạy nhánh validate khi schema 2.0, nên install/upgrade chưa gọi validator 2.1; nếu mở nhánh 2.1 thì `fieldTypes` hiện thiếu `integer`/`time`/`number` đang dùng trong manifest attendance.~~ **Đã xử lý ở HANDOFF-S21-014:** `validateManifest2` chấp nhận 2.0/2.1, gọi parser 2.1 + allowlist relation, bổ sung `integer`/`time`/`number`; test 9/9 PASS + backend compile PASS. Chưa chạy upload/install end-to-end qua API trên DB thật; giữ In Review.

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-08 | PM tạo REFACTOR sau Design ready | READ-S21-001 1.3; DES-DB 0.7 |
| 0.2 | 2026-12-08 | Developer R1 hoàn tất schema 2.1 + validator + 9 manifest + CLI; test PASS; chuyển In Review | HANDOFF-S21-012 1.0; DES/ADR 0.8 |
| 0.3 | 2026-12-08 | Developer R1b: `validateManifest2` install/upgrade 2.0/2.1 + field type `integer`/`time`/`number`; compile PASS, 9 test PASS; giữ In Review | HANDOFF-S21-014 1.0 |
