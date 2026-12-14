# TASK-612 — Regression SaaS multi-tenant/in-process

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-612 / Task / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Severity / trạng thái | **High** / **Done (QA TR-S21-001 1.6 PASS 2026-12-14; PM DoD REV-S21-002 2.0)** (W5-A runtime 2026-12-14: regression **65/65 PASS** trên PostgreSQL/Redis thật — mode API 6, gateway 18, retirement 3+3, in-process 3, outbox 7, consumer 9, internal 16; mode rollout **9/9** + ledger GATEWAY; DIRECT read **9/9 pool thật**, còn document-template RLS parity và bundle in-process Blocked; không Done/QA Pass) |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-pm` + QA/reviewer độc lập |
| Cập nhật / input version | 2026-12-14 / [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) **1.3**; [SOL-S21-001](../05_solutions/01_SOL-S21-001_plugin_direct_db_solution.md) 1.0; [ADR-S21-001](../05_solutions/02_ADR-S21-001_plugin_db_access_model.md) 0.9; [ADR-S21-002](../05_solutions/03_ADR-S21-002_credential_migration_ownership.md) 0.8; [ADR-S21-003](../05_solutions/04_ADR-S21-003_protocol_disposition_rule_amendment.md) 1.2; [DES-ARCH](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) 0.12; [DES-DB](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) 0.12; [DES-API](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) 1.4; [DES-UI](../06_designs/ui/01_DES-UI-S21-001_plugin_db_admin_ui.md) 0.8 (N/A); [HANDOFF-S21-012](00_HANDOFF-S21-012_developer_rollout_protocol.md) 1.0 Package R3; [HANDOFF-S21-016](00_HANDOFF-S21-016_task611_mode_rollout.md) 1.2; [HANDOFF-S21-028](../05_solutions/09_HANDOFF-S21-028_architect_100pct_design.md) 1.0 |
| depends_on / blocks / parent | TASK-609, TASK-610, TASK-611, TASK-621, TASK-622, TASK-623, TASK-625..629 / TASK-618 / FEAT-74 |
| Write scope / baseline | `src/backend/.../runtime/**`, test regression `.../plugin/data/**`, `.../plugin/runtime/**`, `.../eventhub/**`, config / `develop` `86198b68` + working tree Sprint 21 docs 0.8; Design ready `REV-S21-001` 1.3 PASS + PM gate 2026-12-08 |

## 1. Mục tiêu và scope

Regression 9 plugin + SaaS multi-tenant + SINGLE_COMPANY in-process; không hồi quy Sprint 19/20.

## 2. AC và truy vết

| AC | Kịch bản/điều kiện | Design/version | Test/evidence |
| :--- | :--- | :--- | :--- |
| AC-S21-13 | SaaS tenant A/B isolated; in-process gate dùng tenant đã xác thực; event/outbox transaction + retry/DLQ; 9 plugin package; runtime 9 plugin | CONF 1.3; ADR-003 1.2 / DES-ARCH 0.12 / DES-DB 0.12 / DES-API 1.4 | W5-A regression **65/65 PASS** (PostgreSQL/Redis thật, DB disposable) + mode rollout 9/9 + DIRECT read 9/9 pool thật; bundle in-process **Blocked** do trùng route legacy; document-template RLS parity finding — **AC chưa đóng hoàn toàn** |

## 3. Các thao tác

- [x] SaaS multi-tenant: `PluginDataGatewayTest` 18/18 trên PG thật (tenant A/B, query/mutation, gRPC identity); `PluginDataProtocolRetirementTest` 3/3; `PluginDataProtocolRetiredSwitchTest` 3/3.
- [x] SINGLE_COMPANY in-process: `OnpremInProcessRegressionTest` 3/3 với `openerp.plugin.runtime.mode=inprocess` — token tenant A dispatch, header `X-Tenant-Id` giả không ghi đè, tenant B thiếu ledger bị 403 `PLUGIN_DISABLED_FOR_TENANT`, thiếu token 401. Test dựng bundle fixture tạm để `OnpremPluginCatalogSeeder` chạy thật, không mock.
- [x] Event/outbox: `CrossPluginWriteConsumerTest` 9/9, `CrossPluginWriteInternalResourceTest` 9/9, `CrossPluginWriteOutboxTest` 7/7, `OutboxRlsIsolationTest` 5/5 trên database test riêng vừa migrate đủ 59 migration; retry/DLQ/idempotency/RLS tenant đều chạy thật.
- [x] 9 plugin compile/package: `mvn -f plugins/pom.xml -DskipTests -q package` PASS, 9/9 `target/quarkus-app`.
- [ ] Runtime 9 plugin DIRECT/SHADOW_READ end-to-end: **Blocked — environment prerequisite** — mode API đã có (HANDOFF-S21-016) nhưng môi trường chưa có backend V11/control plane và credential/binding `APPLIED`; xem mục 5.
- [x] Mode API regression: `PluginDbDataAccessModeApiTest` 5/5 PASS trên PG16.16/Redis thật, gồm tenant A/B isolation, idempotent, audit `MODE_CHANGE`, contract grant fail-closed/rồi thành công, DIRECT fail-closed rồi thành công sau credential `APPLIED`, rollback GATEWAY; không hồi quy các test credential/settings/retirement (29/29 PASS).
- [x] Không sửa file Sprint 19/20 ngoài scope; chỉ thêm test regression và dùng config/hạ tầng sẵn có.

## 4. Tiêu chí và kiểm chứng

- [x] Đáp ứng AC/thiết kế hiện hành, có diff và docs liên quan.
- [x] Backend test trên PostgreSQL/Redis thật, không H2/mock; frontend không viết `.spec.ts`.
- [x] Tenant isolation, 4 khuôn mẫu API, i18n/Zero-Emoji/stable ID nếu có UI (Sprint 21 UI N/A).
- [ ] Reviewer/QA xác nhận; runtime 9 plugin chưa chạy.

| Kiểm tra / baseline / môi trường | Kết quả | Evidence |
| :--- | :--- | :--- |
| `mvn -f src/backend/pom.xml -DskipTests -q compile` | **PASS** (exit 0) | Working tree thật 2026-12-08 23:16; 803 class trong `target/classes` |
| `mvn -f src/backend/pom.xml -DskipTests test-compile` | **PASS** (exit 0) | Clean compile 2026-12-08 22:38–22:41; source R3 |
| `mvn -f .tmp-r3/backend/pom.xml -Dtest=PluginDataProtocolRetirementTest,PluginDataProtocolRetiredSwitchTest,OnpremInProcessRegressionTest,PluginDataGatewayTest test` | **PASS** 27 test, 0 fail, 5:57 | Copy source y hệt working tree (agent khác build đồng thời trên `src/backend/target`); PG16.16 + Redis thật, không H2/mock |
| `mvn -f .tmp-r3/backend/pom.xml -Dtest=CrossPluginWriteOutboxTest,CrossPluginWriteConsumerTest,CrossPluginWriteInternalResourceTest,OutboxRlsIsolationTest -Dquarkus.datasource.jdbc.url=jdbc:postgresql://localhost:5432/openerp_test_r3 test` | **PASS** 30 test, 0 fail, 6:33 | Database `openerp_test_r3` tạo mới, Flyway chạy 59 migration; cùng source working tree |
| `mvn -f plugins/pom.xml -DskipTests -q package` | **PASS** exit 0, 9/9 plugin `target/quarkus-app` | Jar cập nhật 22:59–23:08 ngày 2026-12-08 |
| `mvn -f src/backend/pom.xml -Dtest=PluginDbDataAccessModeApiTest test` | **PASS** 5 test, 0 fail; tenant A/B isolation, idempotent, audit `MODE_CHANGE`, contract grant fail-closed/rồi thành công, DIRECT fail-closed/credential `APPLIED`, rollback GATEWAY | `logs/sprint21-dev/06_mode_api_test_with_contract_grant.log`; PG16.16 + Redis thật |
| `mvn -f src/backend/pom.xml -Dtest=PluginDbCredentialLifecycleTest,PluginDbSettingsGateTest,PluginDbSecretStoreTest,PluginDataProtocolRetirementTest,PluginDataProtocolRetiredSwitchTest,PluginDbDtoSerializationTest test` | **PASS** 29 test, 0 fail | `logs/sprint21-dev/05_regression_related_tests.log`, `logs/sprint21-dev/07_regression_related_tests_after_fixture.log` |
| Runtime 9 plugin DIRECT/SHADOW_READ + Kafka profile | **Blocked — environment prerequisite** | On-prem backend/DB V10.3.4 (endpoint mode HTTP 404, không có V11 control plane), dev DB V11.0.2 không có backend phục vụ/0 binding-credential; evidence `08_testing/evidence/logs/S21-016_rollout_env_prereq.log`; form producer chưa chuyển Kafka; không tuyên bố PASS |

## 4.1 W5-A runtime regression (2026-12-14)

| Test class | Tests | Result |
| :--- | ---: | :--- |
| `PluginDbDataAccessModeApiTest` | 6 | PASS |
| `PluginDataGatewayTest` | 18 | PASS |
| `PluginDataProtocolRetirementTest` | 3 | PASS |
| `PluginDataProtocolRetiredSwitchTest` | 3 | PASS |
| `OnpremInProcessRegressionTest` | 3 | PASS |
| `CrossPluginWriteOutboxTest` | 7 | PASS |
| `CrossPluginWriteConsumerTest` | 9 | PASS |
| `CrossPluginWriteInternalResourceTest` | 16 | PASS |
| **Total** | **65** | **65/65 PASS, exit 0** |

Môi trường: isolated copy của `src/backend` (target loại trừ), DB disposable `openerp_s21w5a_test`, Redis index 6,
HTTP test port 18099, Kafka `localhost:9092`; không H2/mock. Đồng thời runtime: mode API 9/9, ledger cuối 9/9
GATEWAY, DIRECT read 9/9 plugin tạo pool thật (`Plugin DB pool created generation=1`, 0 fallback).
Wall: bundle in-process không build do trùng route legacy; document-template direct trả 0/6 row do RLS
`app.tenant_id` (finding, cần item sửa policy/direct session).
Evidence: `08_testing/evidence/logs/S21-034_04_w5a_regression.log`, `S21-034_02`, `S21-034_03`, `S21-034_06`.

## 5. Bàn giao và lịch sử

**Files đã thêm/sửa (R3, regression):**
- `src/backend/src/test/java/com/vn9melody/openerp/modules/plugin/data/PluginDataProtocolRetirementTest.java`: DIRECT bị chặn trên gRPC/Proxy, GATEWAY không bị chặn nhầm.
- `src/backend/src/test/java/com/vn9melody/openerp/modules/plugin/data/PluginDataProtocolRetiredSwitchTest.java`: cờ retirement toàn cục cho gRPC execute/batch và Proxy 410.
- `src/backend/src/test/java/com/vn9melody/openerp/modules/plugin/runtime/OnpremInProcessRegressionTest.java`: in-process gate + tenant ledger + bundle fixture.
- `src/backend/src/test/java/com/vn9melody/openerp/modules/plugin/runtime/InProcessProbeResource.java`: probe test-only để chứng minh tenant dispatch (không phải API sản phẩm).

**Rủi ro/blocker:**
1. **Runtime 9 plugin Blocked — environment prerequisite:** mode API đã có (HANDOFF-S21-016; 5/5 test PASS) nhưng môi trường chưa có backend V11/control plane và credential/binding `APPLIED`; on-prem backend/DB đang V10.3.4 trả HTTP 404 cho endpoint mode; chưa chạy được canary DIRECT/SHADOW_READ thật. Evidence: `08_testing/evidence/logs/S21-016_rollout_env_prereq.log`.
2. **SINGLE_COMPANY E2E chưa chạy đầy đủ:** test chứng minh in-process gate/ledger, không đổi `deployment_settings` dùng chung sang SINGLE_COMPANY để tránh phá test khác; first-run/install on-prem cần QA/ops.
3. **Form producer chưa chuyển Kafka:** backend event/outbox đã có consumer nhưng form plugin vẫn gọi `EntityWriteProxyClient`; xem TASK-609 blocker.
4. **Kafka runtime chưa test:** event/outbox tests dùng noop transport; Kafka profile/consumer thật thuộc TR-S21-001 khi môi trường đủ.
5. **Môi trường build chung:** agent khác build/test đồng thời trên `src/backend/target` và `openerp_test`; đã chạy trong copy `.tmp-r3` + database `openerp_test_r3` để tránh nhiễu. Source copy y hệt working tree; không sửa logic để né lỗi.

**Bước tiếp cho QA:** chạy TR-S21-001 end-to-end khi control plane/credential/runtime sẵn sàng: 9 plugin theo SOL §8, tenant A/B, in-process/SINGLE_COMPANY, event/outbox có Kafka; đối chiếu TASK-609 trước khi bật retirement flags.

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-08 | PM tạo item sau Design ready; giao Developer/QA theo dependency | READ-S21-001 1.3; CONF 1.1; DES-DB 0.7 |
| 0.2 | 2026-12-08 | Developer R3: regression SaaS/in-process/event/outbox PASS 57 test; 9 plugin package PASS; runtime 9 plugin Blocked; chuyển In Review | HANDOFF-S21-012 1.0; ADR-003 0.9; DES 0.8; TASK-610 |
| 0.3 | 2026-12-09 | Developer R4 (HANDOFF-S21-016): mode API 5/5 PASS + regression liên quan 29/29 PASS trên PG16.16/Redis thật; tenant A/B mode isolation; contract grant fail-closed/rồi thành công; retirement đọc mode mới (DIRECT chặn legacy, rollback GATEWAY mở lại); runtime 9 plugin vẫn **Blocked — environment prerequisite**; giữ In Review | HANDOFF-S21-016 1.2; DES-API 1.2 §8; logs `logs/sprint21-dev/06`, `07`, `08` |
| 0.4 | 2026-12-09 | PM cập nhật local V11 drill (HANDOFF-S21-021): mode rollout 8/9 + ledger cuối 9/9 GATEWAY + audit `MODE_CHANGE` 26; catalog 404 BUG-327; DIRECT read fallback TASK-625; chưa đủ runtime 9/9 — giữ In Review/Blocked | HANDOFF-S21-021; `S21-021_05/06/07`; BUG-327; TASK-625 |
| 0.5 | 2026-12-14 | Developer W5-A (HANDOFF-S21-034): regression **65/65 PASS** trên PostgreSQL/Redis thật (mode API 6, gateway 18, retirement 3+3, in-process 3, outbox 7, consumer 9, internal 16), exit 0; runtime mode 9/9 + ledger GATEWAY; DIRECT read 9/9 pool thật, document-template RLS 0/6 finding; bundle in-process Blocked do trùng route; giữ **In Review**, không Done/QA Pass | HANDOFF-S21-034; `S21-034_04_w5a_regression.log`; `S21-034_02/03/06` |
