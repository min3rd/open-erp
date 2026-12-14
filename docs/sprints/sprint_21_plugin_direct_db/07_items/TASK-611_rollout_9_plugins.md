# TASK-611 — Rollout 9 plugin direct DB

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-611 / Task / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Severity / trạng thái | **High** / **Done (QA TR-S21-001 1.6 PASS 2026-12-14; PM DoD REV-S21-002 2.0)** (W5-A runtime 2026-12-14: mode API **9/9** `GATEWAY→SHADOW_READ→DIRECT→GATEWAY`, ledger cuối **9/9 GATEWAY**, audit `MODE_CHANGE` **27**; DIRECT read **9/9 plugin runtime** tạo pool thật `generation=1`, **0 fallback/retired**; **BUG-327 catalog route Resolved**; còn wall: bundle in-process 9 plugin không build được do trùng route legacy, document-template đọc DIRECT 0/6 row do RLS `app.tenant_id`; AC-S21-13 chưa Done/QA Pass) |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-pm` + QA/reviewer độc lập |
| Cập nhật / input version | 2026-12-14 / [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) **1.3**; [SOL-S21-001](../05_solutions/01_SOL-S21-001_plugin_direct_db_solution.md) 1.0; [ADR-S21-001](../05_solutions/02_ADR-S21-001_plugin_db_access_model.md) 0.9; [ADR-S21-002](../05_solutions/03_ADR-S21-002_credential_migration_ownership.md) 0.8; [ADR-S21-003](../05_solutions/04_ADR-S21-003_protocol_disposition_rule_amendment.md) 1.2; [DES-ARCH](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) 0.12; [DES-DB](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) 0.12; [DES-API](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) 1.4; [DES-UI](../06_designs/ui/01_DES-UI-S21-001_plugin_db_admin_ui.md) 0.8 (N/A); [HANDOFF-S21-012](00_HANDOFF-S21-012_developer_rollout_protocol.md) 1.0 Package R1; [HANDOFF-S21-016](00_HANDOFF-S21-016_task611_mode_rollout.md) 1.2; [HANDOFF-S21-021](00_HANDOFF-S21-021_local_v11_runtime_rollout.md) 1.0; [HANDOFF-S21-028](../05_solutions/09_HANDOFF-S21-028_architect_100pct_design.md) 1.0 |
| depends_on / blocks / parent | TASK-599, TASK-600, TASK-602, TASK-605, TASK-607, TASK-608, TASK-616, TASK-625, TASK-626, TASK-627, TASK-629 / TASK-609, TASK-612, TASK-618 / FEAT-74 |
| Write scope / baseline | `plugins/*/plugin.json`, `plugins/*/src/main/resources/application.properties`, `src/backend/.../plugin/data/PluginManifest.java`, `PluginDescriptorRegistry.java`, `tools/open-erp-cli/**`, test manifest / `develop` `86198b68` + working tree Sprint 21 docs 0.8; Design ready `REV-S21-001` 1.3 PASS + PM gate 2026-12-08 |

## 1. Mục tiêu và scope

Chuyển từng plugin sang direct theo thứ tự SOL §8, dual-mode/shadow, so sánh/rollback; manifest schema 2.1 `database`/`cross_plugin_reads`; 9 plugin DIRECT.

## 2. AC và truy vết

| AC | Kịch bản/điều kiện | Design/version | Test/evidence |
| :--- | :--- | :--- | :--- |
| AC-S21-13 | Manifest 9 plugin schema 2.1 (database/cross_plugin_reads), config dual-mode mặc định GATEWAY, rollout checklist/shadow; runtime DIRECT từng plugin theo evidence | CONF 1.3; DES-DB 0.12 / ADR-002 0.8 / ADR-003 1.2 / DES-ARCH 0.12 / DES-API 1.4 | Manifest/config/CLI PASS; mode API **9/9** runtime + rollback GATEWAY (ledger 9/9 GATEWAY, audit 27) + credential 9/9 ACTIVE/APPLIED; DIRECT read **9/9 plugin runtime** tạo pool thật, **0 fallback/retired**; **catalog BUG-327 Resolved**; wall: bundle in-process trùng route legacy, document-template RLS parity — **chưa đạt AC-S21-13 đầy đủ (không Done/QA Pass)** |

## 3. Các thao tác

- [x] Endpoint `POST /api/v1/platform/plugins/{pluginKey}/tenants/{tenantId}/data-access-mode` (DES-API 1.2 §8, nội dung §8 giữ nguyên từ 1.1): platform SUPER_ADMIN, body `PluginDbDataAccessModeUpdateRequest` (mode GATEWAY/DIRECT/SHADOW_READ + reason), cập nhật `public.tenant_plugins.data_access_mode` theo path, trả `PluginDbDataAccessModeUpdate` khuôn mẫu Single, audit `MODE_CHANGE`, idempotent cùng mode. Fail-closed DIRECT/SHADOW_READ khi manifest không `database.access=DIRECT`, thiếu contract grant, migration/rotation đang chạy, hoặc credential/binding chưa `ACTIVE`/`APPLIED`; `SHADOW_READ` còn cần gateway chưa retired. GATEWAY là rollback luôn mở.
- [~] Bật direct từng plugin/tenant, shadow read/canary, rollback GATEWAY — **local V11 thật: 8/9 PASS** (attendance, employee, form, workflow, document-template, in-app-notification, office-webapp, org-structure; mỗi plugin 409 trước credential → ISSUE 200 → SHADOW_READ 200 → DIRECT 200 → GATEWAY 200). **catalog:** BUG-327 route conflict đã fix (HANDOFF-S21-026) và **QA retest `PlatformCatalogRouteTest` 4/4 PASS — Resolved**; **chưa chạy lại local V11 rollout** nên runtime vẫn tính 8/9. **DIRECT read thật chưa đạt**: 9 plugin còn named query, thiếu `PluginQueryRegistry` implementation (TASK-625/626/627). Evidence `S21-021_05/06/07/09`; fix `S21-026_06/07`; QA `35/37-qa-s21-1.4-*`.
- [x] Khai báo cross-plugin read bằng contract view allowlist trong manifest 2.1 (`attendance`, `document-template`, `form` consumer; `catalog`, `employee`, `form` producer); ghi chéo vẫn chỉ qua Kafka/outbox, không thêm đường ghi trực tiếp.
- [x] Manifest 9 plugin + config `plugin.data.mode`/`direct-enabled`/`plugin.db.control-url`; package 9 plugin.
- [x] CLI `rollout` preflight theo SOL §8, chặn `SHADOW_READ`/`DIRECT` khi thiếu evidence; dry-run mặc định.

## 4. Tiêu chí và kiểm chứng

- [x] Manifest 2.1 backward-compatible 2.0; validator fail-closed `PLUGIN_CROSS_PLUGIN_CONTRACT_MISSING` (parser + descriptor allowlist + CLI).
- [x] Install/upgrade: `PluginAdminService.validateManifest2` chấp nhận 2.0/2.1, gọi parser 2.1 cho `database`/`cross_plugin_reads` và relation allowlist, fail-closed `PLUGIN_CROSS_PLUGIN_CONTRACT_MISSING` (HANDOFF-S21-014).
- [x] `mvn -f plugins/pom.xml -DskipTests -q package` PASS; backend manifest test PASS trên backend thật (working tree R2 đã compile được).
- [x] Backend test trên PostgreSQL thật: SDK direct 35/35 PASS (PG16.16); không H2/mock.
- [x] Frontend không có thay đổi/không viết `.spec.ts`; Sprint 21 UI N/A.
- [x] Mode API: 5/5 test PASS trên PostgreSQL/Redis thật (200/400/403/404/409, idempotent, audit `MODE_CHANGE`, tenant A/B isolation, contract grant fail-closed/rồi thành công, DIRECT prerequisite fail-closed rồi thành công sau credential `APPLIED`, rollback GATEWAY mở lại legacy).
- [ ] Reviewer/QA xác nhận; runtime direct **9/9 chưa chạy**: catalog route đã fix + QA retest PASS (BUG-327 Resolved) nhưng chưa re-drill local V11; DIRECT read còn named-query gap (TASK-625/626/627).

| Kiểm tra / baseline / môi trường | Kết quả | Evidence |
| :--- | :--- | :--- |
| `mvn -f plugins/pom.xml -DskipTests -q package` | **PASS** (exit 0, 9/9 plugin `target/quarkus-app`) | Phiên 2026-12-08, PostgreSQL/Redis local; log tóm tắt `plugins_build_exit=0` |
| `mvn -f plugins/sdk/pom.xml test` | **PASS** 35 test, 0 fail (gồm 16 test direct trên PG16.16 thật) | Log phiên 2026-12-08; DB/role tạm do test tạo/xóa |
| Backend `PluginManifestParsingTest` + `PluginManifestSchema21Test` | **PASS** 10 test, 0 fail (gồm parse 9 manifest thật) | Backend thật (working tree Sprint 21), HANDOFF-S21-014; không còn bản copy |
| `mvn -f src/backend/pom.xml -DskipTests -q compile` | **PASS** exit 0 (Maven 3.9.12, Java 21.0.12) | HANDOFF-S21-014, working tree Sprint 21 |
| `PluginAdminServiceManifestValidationTest` | **PASS** 9 test, 0 fail (2.1 hợp lệ/thiếu contract/sai view/sai version/relation thiếu contract; 2.0; 9 manifest thật) | `mvn -f src/backend/pom.xml -Dtest=PluginAdminServiceManifestValidationTest test`; không cần DB (validator JSON thuần, không H2/mock) |
| `npm test` tại `tools/open-erp-cli` | **PASS** 15 test, 0 fail (validate 2.1 + rollout dry-run + mode API) | Log phiên 2026-12-08 |
| `mvn -f src/backend/pom.xml -DskipTests -q compile` + `-DskipTests test-compile` | **PASS** exit 0 (Maven 3.9.12, Java 21.0.12) | `logs/sprint21-dev/01_backend_compile_mode_api.log`, `logs/sprint21-dev/02_backend_test_compile_mode_api.log`, `logs/sprint21-dev/11_backend_compile_final.log` |
| `PluginDbDataAccessModeApiTest` (mode API, HTTP + service trên PG16.16/Redis thật) | **PASS** 5 test, 0 fail: 200 GATEWAY→SHADOW_READ→DIRECT→GATEWAY; 400 `PLUGIN_DB_MODE_INVALID` (thiếu/sai enum); 403 support engineer + plugin INACTIVE; 404 plugin lạ; 409 `PLUGIN_DB_PREFLIGHT_FAILED` check `CREDENTIAL_BINDING_APPLIED`/`CONTRACT_VIEWS`; idempotent DIRECT không thêm audit; audit `MODE_CHANGE` actor/previous/mode/reason/trace; tenant A/B tách biệt; DIRECT bật retirement, rollback GATEWAY tắt | `mvn -f src/backend/pom.xml -Dtest=PluginDbDataAccessModeApiTest test`; log `logs/sprint21-dev/06_mode_api_test_with_contract_grant.log`, `logs/sprint21-dev/09_mode_api_test_final2.log`, `logs/sprint21-dev/10_mode_api_test_final3.log`; evidence `08_testing/evidence/logs/24-mode-api-final.log` |
| Regression liên quan fixture/mode/retirement | **PASS** 29 test, 0 fail (`PluginDbCredentialLifecycleTest` 7, `PluginDbSettingsGateTest` 3, `PluginDbSecretStoreTest` 5, `PluginDataProtocolRetirementTest` 3, `PluginDataProtocolRetiredSwitchTest` 3, `PluginDbDtoSerializationTest` 8) | `logs/sprint21-dev/05_regression_related_tests.log`, `logs/sprint21-dev/07_regression_related_tests_after_fixture.log`; evidence `08_testing/evidence/logs/26-regression-related-final.log` |
| `PlatformCatalogRouteTest` — BUG-327 regression, HTTP + PostgreSQL/Redis thật (HANDOFF-S21-026) | **PASS** 4/4: catalog `data-access-mode` 200, employee `data-access-mode` 200, catalog detail/installations 200, fanout giữ URL và tới service (404 `PLUGIN_NOT_INSTALLED`, không phải routing 404) | `08_testing/evidence/logs/S21-026_06_failed_tests_retry.log`; full suite `S21-026_07_core_targeted_suite_clean.log` |
| Runtime `SHADOW_READ`/`DIRECT` 9 plugin với control plane (local V11 từ source) | **Partial — 8/9 mode PASS; 0/9 DIRECT read thật** | Bundle V11 build từ source, DB riêng `openerp_s21v11` V11.0.4, 9/9 manifest `access=DIRECT`, 9/9 binding ACTIVE/APPLIED, 9/9 credential ACTIVE; mode API: 8/9 full chain + rollback GATEWAY, catalog 404 (BUG-327); ledger cuối 9/9 GATEWAY; audit `MODE_CHANGE` 26. Shadow read employee/catalog 200 nhưng direct branch fallback `PLUGIN_DATA_PROTOCOL_RETIRED` vì thiếu `PluginQueryRegistry` (TASK-625). Evidence `S21-021_05_control_plane_db_checks.log`, `S21-021_06_mode_rollout.log`, `S21-021_07_shadow_runtime.log`, `S21-021_09_summary.log`. Không tuyên bố AC-S21-13 runtime PASS. |
| Runtime cũ on-prem/dev trước drill | **Blocked — environment prerequisite** | On-prem V10.3.4 thiếu control plane/mode endpoint 404; dev DB V11.0.2 không backend, 0 binding/credential; evidence `S21-016_rollout_env_prereq.log`. |

## 5. QA verdict — TR-S21-001 1.4 (2026-12-09)

- **BUG-327 (catalog route): Resolved.** QA retest độc lập `PlatformCatalogRouteTest` **4/4 PASS** trên DB disposable/Redis thật: catalog `data-access-mode` 200 (`GATEWAY`), employee 200, catalog detail/installations 200, fanout giữ URL tới service; sync route giữ URL tĩnh trong `PlatformPluginAdminResource`. Không còn literal shadow.
- **9/9 DIRECT runtime: Blocked.** Chưa re-drill local V11 sau fix (8/9 mode ở HANDOFF-S21-021); DIRECT read 0/9 do named-query gap (TASK-625), 169 write ID (TASK-626), contract view/PII (TASK-627); `protocol-retired=false`, `entity-write-proxy-retired=false`.
- **Overall: In Review — không Done/QA Pass.** AC-S21-13 vẫn Blocked vì chưa đủ 9/9 runtime + M-12 late-success chưa có quyết định; T21-08/11/15 Blocked.
- Evidence: `TR-S21-001` 1.4 §4.4; logs `35-qa-s21-1.4-core-crossplugin.log`, `37-qa-s21-1.4-bug327.log`; BUG-327 §6.

## 5.1 W5-A runtime verification — 9/9 mode rollout + DIRECT read (2026-12-14)

Môi trường: clone `openerp_s21v11r2` từ `openerp_dev` (Flyway 11.0.2 + 10.3.4 out-of-order + 11.0.3/11.0.4), Core isolated HTTP 18188/gRPC 19190, tenant `815326cf-1a59-4c18-bb70-605399d6c6d8`; Redis index 5; không restart infra nền; không commit.

| Kiểm tra | Kết quả | Evidence |
| :--- | :--- | :--- |
| Credential/binding 9/9 | **9/9 `PLUGIN_DB_CONNECTION_ISSUED`**, binding `ACTIVE/APPLIED`, credential `ACTIVE` generation 1; audit `ISSUE=9`, `LOG_SETTINGS_PENDING=9` | `S21-034_01_w5a_control_plane.log` |
| Mode API 9/9 × 4 bước | **36/36 HTTP 200 `PLUGIN_DB_MODE_UPDATED`**: `GATEWAY→SHADOW_READ→DIRECT→GATEWAY` cho cả 9 plugin | `S21-034_02_w5a_mode_rollout_9.log` |
| Ledger cuối | **9/9 `GATEWAY`** (`ledger_not_gateway=0`); audit `MODE_CHANGE=27` | `S21-034_02` |
| DIRECT read runtime | **9/9 plugin**: mỗi plugin một Quarkus runtime `PLUGIN_DATA_MODE=DIRECT`, gọi 1 read endpoint, HTTP 200, log `Plugin DB pool created ... generation=1`; **0 `PLUGIN_DATA_PROTOCOL_RETIRED`/fallback** | `S21-034_03_w5a_direct_runtime.log` |
| Row proof | employee 1/1, catalog 12/12, office-webapp 4/4; org/form/workflow/attendance/notification 0/0 (bảng rỗng); **document-template 0/6** do RLS policy `app.tenant_id` — direct session không set GUC này | `S21-034_03`; DB clone |
| Regression mode/gateway/retirement/in-process | **PASS** (xem `S21-034_04_w5a_regression.log`) | `S21-034_04` |

**Wall/finding:**
1. **Bundle in-process 9 plugin không build được (High, product):** `employee` và `catalog` cùng khai `POST /api/v1/internal/entity-write`, Quarkus từ chối duplicate endpoint. Drill dùng Core + 9 plugin runtime riêng (SaaS shape) để lấy evidence; cần Architect quyết định route cho bundle.
2. **D-16 static `plugin.key`:** một JVM chỉ một plugin key; DIRECT 9/9 được chứng minh bằng 9 runtime riêng, không phải một bundle.
3. **document-template RLS parity (High):** bảng `plg_doctpl_templates` còn policy `current_setting('app.tenant_id')`; direct trả 0 row dù 6 row tồn tại. Cần item sửa policy/hoặc direct session set GUC tương thích.
4. Fixture: publish manifest 2.1 hiện hành cho version đã cài + 12 grant ACTIVE; `OnpremPluginCatalogSeeder` không refresh cùng version (known gap).

## 6. Bàn giao và lịch sử

**Files đã sửa (R5 — BUG-327, HANDOFF-S21-026):**
- `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/resource/PlatformPluginAdminResource.java`: nhận thêm `POST /catalog/fanout` và `POST /catalog/tenants/{tenantId}/sync` (URL giữ nguyên), dùng `PluginFanoutService`.
- `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/resource/PlatformCatalogFanoutResource.java`: **xóa** để không còn literal `/api/v1/platform/plugins/catalog` chiếm subtree.
- `src/backend/src/test/java/com/vn9melody/openerp/modules/plugin/resource/PlatformCatalogRouteTest.java` (mới): regression catalog/employee mode + detail/installations + fanout trên PG/Redis thật.

**Files đã sửa (R4 — mode API, HANDOFF-S21-016):**
- `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/db/mode/PluginDbDataAccessModeService.java` (mới): preflight manifest/contract grant/migration/rotation/credential-binding, cập nhật ledger có khóa dòng, audit `MODE_CHANGE` với trace, idempotent.
- `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/db/resource/PluginDbConnectionResource.java`: thêm `POST .../data-access-mode` vào platform resource, platform guard + SUPER_ADMIN, 400 `PLUGIN_DB_MODE_INVALID`.
- `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/db/dto/PluginDbDataAccessModeUpdateRequest.java`: deserializer chặt cho enum, trả 400 đúng mã thay vì lỗi JSON chung.
- `src/backend/src/test/java/com/vn9melody/openerp/modules/plugin/db/mode/PluginDbDataAccessModeApiTest.java` (mới): 5 test HTTP/service trên PG16.16 + Redis thật.
- `src/backend/src/test/java/com/vn9melody/openerp/modules/plugin/db/credential/PluginDbTestFixture.java`: fixture thêm `plugin_versions` manifest 2.1 `database.access=DIRECT`, helper auditRows/dataAccessMode/setStatus/setManifest/grantContract; không đổi hành vi test cũ (regression 29/29 PASS).

**Files đã sửa (R1):**
- `plugins/{catalog,organization,in-app-notification,employee,workflow,form,attendance,document-template,office-webapp}/plugin.json`: schema 2.1, `database` (pool/quota/replica), `cross_plugin_reads` producer/consumer.
- `plugins/*/src/main/resources/application.properties`: thêm `plugin.data.mode=${PLUGIN_DATA_MODE:GATEWAY}`, `plugin.data.direct-enabled=${PLUGIN_DATA_DIRECT_ENABLED:false}`, `plugin.db.control-url=${PLUGIN_DB_CONTROL_URL:}`, `plugin.db.contract-version=${PLUGIN_DB_CONTRACT_VERSION:1.0}`.
- `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/data/PluginManifest.java`: parse/validate schema 2.1, `database`, `cross_plugin_reads`, fail-closed `PLUGIN_CROSS_PLUGIN_CONTRACT_MISSING`.
- `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/data/PluginDescriptorRegistry.java`: allowlist relation cross-plugin theo `cross_plugin_reads` cho manifest 2.1.
- `src/backend/src/test/java/com/vn9melody/openerp/modules/plugin/data/PluginManifestSchema21Test.java`: 9 test.
- `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/service/PluginAdminService.java` + `src/backend/src/test/java/com/vn9melody/openerp/modules/plugin/service/PluginAdminServiceManifestValidationTest.java` (HANDOFF-S21-014): validate install/upgrade 2.0/2.1, field type `integer`/`time`/`number`, 9 test.
- `tools/open-erp-cli/src/lib/manifest.js`, `templates.js`, `commands/upgrade.js`, `commands/rollout.js`, `src/cli.js`, `README.md`, `test/cli.test.mjs`.

**Rủi ro/blocker:**
1. ~~**Install/upgrade validation gap (ngoài write scope):** `PluginAdminService.validateManifest2` chỉ validate khi `schema_version=2.0`~~ **Đã xử lý ở HANDOFF-S21-014:** `validateManifest2` chấp nhận 2.0/2.1, gọi `PluginManifest`/allowlist relation ở nhánh 2.1, bổ sung field type `integer`/`time`/`number`; test 9/9 PASS. Chưa chạy upload/install end-to-end qua API trên DB thật (chỉ validator + parse 9 manifest).
2. **Backend working tree đã compile:** `mvn -f src/backend/pom.xml -DskipTests -q compile` PASS sau khi eventhub R2 vào working tree; test manifest chạy trực tiếp trên backend thật, không còn bản copy.
3. **Runtime rollout 9/9 vẫn Blocked sau local V11 drill:** môi trường V11 thật đã dựng được (DB 11.0.4, control-plane APPLIED) và 8/9 plugin chạy đủ mode + rollback; **catalog BUG-327 đã fix + regression 4/4 PASS nhưng chưa re-drill local V11**; **DIRECT read 0/9 do named-query gap TASK-625**. On-prem V10.3.4/dev V11.0.2 trước đó vẫn là environment prerequisite (evidence `S21-016_rollout_env_prereq.log`). QA không được coi 8/9 mode API là AC-S21-13 PASS.
4. **Manifest refresh gap (Medium, drill-only):** `OnpremPluginCatalogSeeder` bỏ qua version đã tồn tại nên không refresh manifest 2.1 cho cùng version; drill phải publish fixture thủ công. Cần quyết định item backlog nếu ảnh hưởng upgrade thật.
5. ~~**Catalog route conflict (BUG-327 High):** ...~~ **Đã xử lý ở HANDOFF-S21-026:** xóa `PlatformCatalogFanoutResource`, chuyển fanout/sync sang `PlatformPluginAdminResource` giữ nguyên URL; `PlatformCatalogRouteTest` 4/4 PASS. **QA retest 1.4 PASS — BUG-327 Resolved**; còn re-drill local V11 9/9 (TASK-625/626/627).
6. **Named-query direct gap (TASK-625 High):** `DirectPluginDataAccess` chỉ đọc named query khi có `PluginQueryRegistry`; hiện không có implementation, 9 plugin vẫn dùng named query nên DIRECT read fallback `PLUGIN_DATA_PROTOCOL_RETIRED`. Cần migrate call-site sang SQL/ORM trước khi QA DIRECT.
7. **Phạm vi audit mode:** audit `MODE_CHANGE` chỉ ghi khi mode thực sự đổi; request idempotent không tạo row. Nếu QA cần audit cả lần thử thất bại, phải bổ sung `DENY` theo thiết kế (hiện không nằm trong AC của handoff này).
8. **Mode API kiểm preflight manifest/contract:** DIRECT/SHADOW_READ fail-closed khi manifest không khai `database.access=DIRECT` hoặc thiếu `plugin_cross_plugin_grant` ACTIVE; các plugin có `cross_plugin_reads` phải được provision grant trước khi bật mode. Preflight khớp grant theo `producer_plugin` + `view_name` (manifest `contract` dùng gạch dưới còn grant catalog dùng dấu chấm).
9. **Tên action audit:** giá trị DB/enum là `MODE_CHANGE` (DES-API §14.3, DES-DB §3.5); handoff mô tả `DATA_ACCESS_MODE_CHANGED` là nhãn nghiệp vụ. QA assert `MODE_CHANGE`; không thêm action mới ngoài CHECK.
10. **Idempotent vẫn fail-closed:** retry `DIRECT`/`SHADOW_READ` khi đang cùng mode vẫn chạy preflight; nếu credential/binding đã mất, trả 409 thay vì 200 để không che trạng thái hỏng. `GATEWAY` idempotent luôn 200.
11. **Mã 404 và platform guard cần QA/Architect xác nhận:** DES-API §8 không liệt kê 404; code dùng `PLUGIN_NOT_FOUND` cho plugin lạ. Endpoint bảo vệ bằng platform guard + `SUPER_ADMIN` (không `@RequirePermission` literal) theo pattern `PluginDbConnectionResource`; QA cần assert 403 support engineer và 404 plugin lạ.

**Bước tiếp cho QA:** khi môi trường đủ (backend V11 + control plane + plugin runtime + credential/binding `APPLIED`), chạy `open-erp rollout --dir plugins/catalog --mode SHADOW_READ --evidence <file>` và lần lượt theo thứ tự SOL §8, xác nhận API 200 + audit `MODE_CHANGE` + so sánh shadow read, rồi rollback GATEWAY; ghi actual vào `TR-S21-001`. Không dùng số liệu PASS của SDK/package/mode API unit thay cho runtime 9 plugin.

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-08 | PM tạo item sau Design ready; giao Developer/QA theo dependency | READ-S21-001 1.3; CONF 1.1; DES-DB 0.7 |
| 0.2 | 2026-12-08 | Developer R1: manifest 2.1 + config dual-mode + CLI rollout; package/SDK/test PASS; runtime 9 plugin Blocked; chuyển In Review | HANDOFF-S21-012 1.0; SOL/ADR/DES 0.8 |
| 0.3 | 2026-12-08 | Developer R1b: fix install/upgrade validation `validateManifest2` (2.0/2.1, parser 2.1, field type `integer`/`time`/`number`); backend compile PASS + 9 test PASS; giữ In Review, runtime vẫn Blocked | HANDOFF-S21-014 1.0 |
| 0.4 | 2026-12-09 | Developer R4 (HANDOFF-S21-016): triển khai mode API DES-API 1.2 §8 (platform SUPER_ADMIN, idempotent, audit `MODE_CHANGE`, fail-closed DIRECT/SHADOW_READ theo manifest/contract/migration/rotation/credential-binding/gateway); test 5/5 PASS + regression 29/29 PASS trên PG16.16/Redis thật; rollout 9 plugin vẫn **Blocked — environment prerequisite** (on-prem V10.3.4/endpoint 404, dev 0 binding/credential); giữ In Review, không đánh QA Done | HANDOFF-S21-016 1.2; DES-API 1.2 §8; ADR-S21-003 1.1; code/test trong working tree |
| 0.5 | 2026-12-09 | PM cập nhật evidence **local V11 runtime** (HANDOFF-S21-021): DB 11.0.4 + 9/9 binding/credential APPLIED; mode API **8/9 PASS** đủ GATEWAY→SHADOW_READ→DIRECT→GATEWAY, audit `MODE_CHANGE` 26, ledger cuối 9/9 GATEWAY; **catalog 404 do BUG-327 route conflict**; DIRECT read 9 plugin fallback `PLUGIN_DATA_PROTOCOL_RETIRED` do thiếu `PluginQueryRegistry` (TASK-625). Giữ **In Review/Blocked runtime**, không đánh AC-S21-13 PASS | HANDOFF-S21-021; `S21-021_05/06/07/09`; BUG-327; TASK-625; DES 0.10/0.10/1.3 |
| 0.6 | 2026-12-09 | Developer HANDOFF-S21-026: fix BUG-327 (xóa resource shadow, chuyển fanout/sync giữ URL), `PlatformCatalogRouteTest` **4/4 PASS**; chưa re-drill local V11 nên runtime vẫn **8/9**, DIRECT read vẫn Blocked TASK-625; giữ **In Review**, QA retest catalog + rollout 9/9 trong `TR-S21-001` | HANDOFF-S21-026 1.0; `S21-026_06/07`; BUG-327 0.2 |
| 0.7 | 2026-12-09 | QA verdict TR-S21-001 1.4: **BUG-327 Resolved** (`PlatformCatalogRouteTest` 4/4; catalog/employee mode 200, detail/installations 200, fanout/sync giữ URL); **9/9 DIRECT runtime vẫn Blocked** (chưa re-drill, TASK-625/626/627); AC-S21-13 Blocked, M-12 Pending; giữ **In Review**, không Done/QA Pass | TR-S21-001 1.4; logs `35-qa-s21-1.4-core-crossplugin.log`, `37-qa-s21-1.4-bug327.log`; BUG-327 0.3 |
| 0.8 | 2026-12-14 | Developer W5-A (HANDOFF-S21-034): local V11 re-drill trên clone `openerp_s21v11r2` — mode API **9/9** đủ `GATEWAY→SHADOW_READ→DIRECT→GATEWAY`, ledger cuối **9/9 GATEWAY**, audit `MODE_CHANGE=27`, credential 9/9 ACTIVE/APPLIED; DIRECT read **9/9 plugin runtime** tạo pool thật generation 1, **0 fallback/retired**; row parity employee 1/1, catalog 12/12, office 4/4; **document-template 0/6 do RLS `app.tenant_id`** (finding); bundle in-process **Blocked** do trùng route legacy employee/catalog; giữ **In Review**, không Done/QA Pass | HANDOFF-S21-034 1.0; `S21-034_01`, `S21-034_02`, `S21-034_03`, `S21-034_04`, `S21-034_06` |
