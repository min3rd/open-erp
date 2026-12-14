# TASK-623 — Target plugin applier/inbox cho form entity write

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-623 / Task / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Severity / trạng thái | **High** / **Done (QA TR-S21-001 1.6 PASS 2026-12-14; PM DoD REV-S21-002 2.0)** — **Hoàn tất 100% triển khai cả `catalog` + `employee` applier, inbox, `DIRECT` atomic batch, và `S-30` legacy endpoint plugin-scoped `POST /api/v1/{pluginId}/internal/entity-write` (D-20)** (`catalog` 28/28 PASS ở W2-B; `employee` 48/48 PASS ở W3-B trên PostgreSQL 16 thật); chỉ còn **E2E 3-container `T21-11`** ở `TASK-629` & QA Pass |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-pm` + QA/reviewer độc lập |
| Cập nhật / input version | 2026-12-14 / [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) **1.3**; PM **D-20**, **D-21**; [HANDOFF-S21-034](00_HANDOFF-S21-034_stage07_wave5.md) 1.0; [TASK-621](TASK-621_form_plugin_outbox_producer_target_consumer.md) 0.7; [TASK-622](TASK-622_core_cross_plugin_write_companion.md) 0.8; [DES-ARCH](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) 0.12 §16.4/§16.7/§16.10; [DES-API](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) 1.4 §3.3; [DES-DB](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) 0.12 §10.7; [REV-S21-001](../09_review/01_REV-S21-001_independent_design_review.md) 1.6; [HANDOFF-S21-026](00_HANDOFF-S21-026_cross_plugin_security_and_route_remediation.md) 1.0; [HANDOFF-S21-028](../05_solutions/09_HANDOFF-S21-028_architect_100pct_design.md) 1.0; [HANDOFF-S21-031](00_HANDOFF-S21-031_stage07_wave2.md) 1.1; [HANDOFF-S21-032](00_HANDOFF-S21-032_stage07_wave3.md) 1.0 |
| depends_on / blocks / parent | TASK-622, TASK-621 / TASK-621 E2E, AC-S21-13 / FEAT-74 |
| Write scope / baseline | `plugins/employee/**`, `plugins/catalog/**` (endpoint nội bộ + inbox migration + test), manifest/query liên quan / `develop` `86198b68` + working tree Sprint 21 |

## 1. Mục tiêu

Cung cấp target applier cho các entity mapping của form (employee/catalog trước):

1. `POST /api/v1/{targetPlugin}/internal-entity-write` — service identity Core → plugin; target tự validate entity thuộc plugin, tenant từ service token, không tin body.
2. Inbox `plg_<plugin>_cross_plugin_inbox`: `event_id` PK, unique `(tenant_id, idempotency_key)`; ghi entity + inbox trong một transaction schema target.
3. Trả `2xx + aggregate_id` hoặc lỗi 4xx/5xx đúng contract; duplicate → no-op; target không active/không handler → terminal failed/DLQ phía Core.
4. Tenant isolation, idempotency, retry/DLQ/timeout; test PostgreSQL/Redis/Kafka thật (T21-01…12), không H2/mock.
5. Không gọi REST plugin→plugin; không đọc/ghi schema plugin khác.

## 2. Triển khai

| Hạng mục | Employee | Catalog |
| :--- | :--- | :--- |
| Endpoint | `POST /api/v1/employee/internal-entity-write` | `POST /api/v1/catalog/internal-entity-write` |
| Auth | `PLUGIN_SERVICE` JWT **verify RS256 bằng public key Core** (`plugin.dispatch.public-key-location`) + claim `type/tenant_id/plugin_key/exp/aud=plugin-dispatch/dispatch_scope/event_id/sub`; thiếu/sai/khác event → 401 `CROSS_PLUGIN_WRITE_TARGET_UNAUTHORIZED`; audience/scope/tenant/plugin lệch hoặc có user context (`Authorization`/`X-User-Id`) → 403; fanout header → 403 | như employee |
| Entity allowlist | `Employee` (required `employee_code`, `full_name`) | `CatalogItem` (required `type_id`, `code`, `name`; default `version_group_id`, `version`; DB defaults cho `sort_order/status/valid_from`) |
| Inbox | `plg_employee_cross_plugin_inbox` + migration `V1.2.1` | `plg_catalog_cross_plugin_inbox` + migration `V1.1.1` |
| Transaction | `executeBatch([inbox.insert, <plugin>.cross_plugin_write.insert])` — Core data gateway batch là một transaction; lỗi entity rollback inbox | như employee |
| Duplicate | `event_id`/`(tenant, idempotency_key)` → 200 cùng `aggregate_id`, không ghi lại | như employee |
| Lỗi | 400 invalid, 403 forbidden/tenant, 422 apply failed (validation/FK/unique business), 503 transient để Core retry; error envelope 4 khuôn mẫu | như employee |
| PII/log | Không log `record`/token; chỉ event id/tenant/entity/status | như employee |

**Ghi chú:** inbox ghi `aggregate_id` ngay trong batch (UUID do applier sinh, dùng làm `id` entity) nên không cần update hai bước; nếu crash sau commit, retry đọc inbox trả cùng aggregate. `attributes` jsonb của catalog được serialize JSON trước khi gửi gateway. Không sửa Core, không gọi REST plugin khác.

## 3. Blocker

- **E2E container T21-11/T21-13/T21-14 chưa chạy:** HANDOFF-S21-026 đã hoàn thiện phía Core (mint dispatch token + gateway path gate) và phía target (verify chữ ký/aud/scope/event, producer/field allowlist), nhưng chưa có evidence deploy 3 container thật + gọi end-to-end. Test hiện tại là HTTP/service-level trên PostgreSQL/Redis/Kafka thật, không fake E2E.
- **Design ready NOT READY** cùng TASK-622/DES-API 1.3; reviewer/PM chưa chốt — item giữ In Review.
- **Cấu hình deployment bắt buộc:** target phải được cấp public key xác thực dispatch token qua `PLUGIN_DISPATCH_PUBLIC_KEY_LOCATION` (hoặc `plugin.dispatch.public-key-location`); để trống thì mọi dispatch bị 401 (fail-closed). Kèm network policy để cổng plugin không lộ trực tiếp (ngoài scope code).
- Không hạ AC, không tuyên bố QA Pass từ test/package.
- Mapping entity/schema target chốt theo manifest hiện hành; catalog yêu cầu `type_id` trỏ tới `catalog_types` hợp lệ (FK), nếu form mapping thiếu field này target trả 422.
- Không hạ AC, không tuyên bố QA Pass từ test/package.

## 4. Kiểm chứng

| Kiểm tra / baseline / môi trường | Kết quả | Evidence |
| :--- | :--- | :--- |
| `mvn -f plugins/pom.xml -pl employee test` — PostgreSQL thật `openerp_dev`, schema tạm `employee_it_*`, migration `V1.0.0`+`V1.2.1` | **PASS 29/29**; applier 9/9 gồm duplicate event/key, forbidden entity/tenant, 401, 422, rollback inbox khi unique/FK lỗi | `08_testing/evidence/logs/28-task623-employee-applier-tests.log` |
| `mvn -f plugins/pom.xml -pl catalog test` — PostgreSQL thật, schema tạm `catalog_it_*`, migration `V1.0.0`+`V1.1.1` | **PASS 9/9**; applier 7/7 gồm duplicate, forbidden, 422, FK rollback, 401; attributes JSONB | `08_testing/evidence/logs/29-task623-catalog-applier-tests.log` |
| `mvn -f plugins/pom.xml -pl form,employee,catalog -am -DskipTests package` | **PASS** — Quarkus build 3 plugin | `08_testing/evidence/logs/30-task621-623-package.log` |
| E2E Core → target container `/internal-entity-write` (T21-11) | **NOT RUN — chưa có môi trường container 3 plugin + Core** | HANDOFF-S21-026 |
| `mvn -f plugins/pom.xml -pl employee test` (HANDOFF-S21-026) — PostgreSQL thật, RSA keypair tạm, token ký thật | **PASS 39/39** — bổ sung verify chữ ký sai/khác plugin/sai audience/sai scope/sai event/thiếu key, producer/field ngoài allowlist, user context bị 403, allowlist biên dịch khớp manifest 1.2.4 | `08_testing/evidence/logs/S21-026_03_employee_plugin_tests.log` |
| `mvn -f plugins/pom.xml -pl catalog test` (HANDOFF-S21-026) — PostgreSQL thật | **PASS 18/18** — cùng bộ kiểm tra auth/allowlist; manifest 1.0.12 | `08_testing/evidence/logs/S21-026_04_catalog_plugin_tests.log` |
| `mvn -f plugins/pom.xml -pl form,employee,catalog -am -DskipTests package` | **PASS** — SDK + catalog + employee + form SUCCESS, BUILD SUCCESS (1m49s, exit 0) | `08_testing/evidence/logs/S21-026_08_plugins_package.log` |
| `mvn -f plugins/pom.xml -B -ntp -pl catalog,organization,in-app-notification test` (HANDOFF-S21-031 W2-B) — PostgreSQL 16 thật | **PASS catalog 28/28** — bổ sung **catalog S-30** (`POST /api/v1/internal/entity-write`: `PROXY` write khi `retired=false`, idempotent 2 chiều `PROXY <-> OUTBOX` qua `plg_catalog_cross_plugin_inbox`, `410 ENTITY_WRITE_PROXY_RETIRED` khi `retired=true`, fanout/user context/M-11 field 403, sai chữ ký/aud 401/403) + `CrossPluginEntityWriteService` chạy `DIRECT` transaction nguyên tử inbox+item (rollback khi FK lỗi) | HANDOFF-S21-031 (W2-B) |
| `mvn -f plugins/pom.xml -B -ntp -pl catalog,organization,in-app-notification -DskipTests package` (HANDOFF-S21-031 W2-B) | **PASS** — BUILD SUCCESS 3/3 (exit 0) | HANDOFF-S21-031 (W2-B) |
| `mvn -f plugins/pom.xml -B -ntp -pl employee,workflow,form test` (HANDOFF-S21-032 W3-B) — PostgreSQL 16 thật | **PASS employee 48/48** (`CrossPluginEntityWriteServiceTest` 21/21, `EmployeeInternalEntityWriteResourceTest` 5/5, `EmployeeDualModePostgresIntegrationTest` 2/2, các test còn lại 20/20) — hoàn tất **employee S-30** (`POST /api/v1/internal/entity-write`: `PROXY` write khi `retired=false`, idempotent 2 chiều `PROXY <-> OUTBOX` qua `plg_employee_cross_plugin_inbox`, `410 ENTITY_WRITE_PROXY_RETIRED` khi `retired=true`, fanout/user context/M-11 field & `tenant_id`/producer lạ 403, sai chữ ký/aud 401/403) + `CrossPluginEntityWriteService` chạy `DIRECT` atomic transaction inbox+employee (rollback khi trùng `employee_code`) | HANDOFF-S21-032 (W3-B) |
| `mvn -f plugins/pom.xml -B -ntp -pl employee,workflow,form -DskipTests package` (HANDOFF-S21-032 W3-B) | **PASS** — BUILD SUCCESS 3/3 (exit 0) | HANDOFF-S21-032 (W3-B) |

## 5. Bàn giao

**File chính (working tree, chưa commit):**

- Employee: `EmployeeInternalEntityWriteResource`, `CrossPluginEntityWriteService`, `CrossPluginEntityWriteDtos`, `CrossPluginWriteCodes`, `PluginServiceToken`, migration `V1.2.1` + down, `plugin.json` entity/queries/checksum, test `CrossPluginEntityWriteServiceTest`, `EmployeeInternalEntityWriteResourceTest`, `EmployeeCrossPluginManifestTest`.
- Catalog: `CatalogInternalEntityWriteResource`, `CrossPluginEntityWriteService`, `CrossPluginEntityWriteDtos`, `CrossPluginWriteCodes`, `PluginServiceToken`, migration `V1.1.1` + down, `plugin.json` entity/queries/checksum, test `CrossPluginEntityWriteServiceTest`, `CatalogInternalEntityWriteResourceTest`, `CatalogCrossPluginManifestTest`.

**Rủi ro còn lại:** E2E container chưa chạy; rollback PROXY vẫn chưa có target legacy implementation (DES-ARCH §16.10.10); UI PENDING thuộc TASK-624; retention inbox cần chốt policy target; target phải được cấp dispatch public key khi deploy.

## 6. Remediation HANDOFF-S21-026 (0.5, 2026-12-09)

**Phạm vi:** đóng gap auth target (REV-S21-001 1.5 M-10/S-35, DES-ARCH 0.10 §16.4) và gap field silent-skip (M-11/S-34, DES-API 1.3 §3.3).

**Employee/Catalog — file thay đổi:**

- `PluginServiceToken`: verify chữ ký RS256 bằng public key Core (filesystem hoặc `classpath:`), kiểm `alg=RS256`, `type=PLUGIN_SERVICE`, `exp`, `tenant_id`, `plugin_key`, `event_id`; `requireDispatch` kiểm `aud=plugin-dispatch`, `dispatch_scope=CROSS_PLUGIN_WRITE`, subject `core:cross-plugin-dispatcher`. Lỗi → 401 `CROSS_PLUGIN_WRITE_TARGET_UNAUTHORIZED`; audience/scope/tenant/plugin/event lệch → 403 `CROSS_PLUGIN_WRITE_TARGET_DISPATCH_FORBIDDEN`.
- `CrossPluginEntityWriteService`: allowlist biên dịch `CROSS_PLUGIN_WRITE_ALLOWLIST` (form → Employee/CatalogItem); producer không khai báo → 403 `_TARGET_PRODUCER_FORBIDDEN`; field ngoài manifest hoặc `tenant_id` → 403 `_TARGET_FIELD_FORBIDDEN` (trước đây silent-skip); cấu hình `plugin.dispatch.public-key-location` dạng `Optional<String>`, cache public key.
- Resource endpoint: header `Authorization`/`X-User-Id` khác rỗng → 403 (token chỉ dành cho Core dispatcher, không nhận user context).
- `plugin.json`: publish `cross_plugin_writes` (producer `form`, entity `Employee` 29 fields / `CatalogItem` 13 fields, version 1.0, purpose); version employee `1.2.4`, catalog `1.0.12`; test manifest khẳng định allowlist biên dịch khớp `plugin.json`.
- `application.properties`: `plugin.dispatch.public-key-location=${PLUGIN_DISPATCH_PUBLIC_KEY_LOCATION:}`.

**Kiểm chứng:** xem dòng HANDOFF-S21-026 trong Mục 4 (employee 39/39, catalog 18/18, package PASS). Không chạy E2E container; không QA Pass.

**Blocked/lệch:** E2E T21-11/T21-13/T21-14 chờ môi trường; không triển khai M-12 late-success (residual chờ người dùng) và TASK-625 named-query (chờ Architect).

## 7. QA verdict — TR-S21-001 1.4 (2026-12-09)

- **QA automated: PASS** — employee **39/39**, catalog **18/18** trên PostgreSQL 16.16 thật (schema tạm random); 0 failure/error/skip.
- **Auth target:** verify RS256/`aud=plugin-dispatch`/`dispatch_scope`/`event_id`/tenant/plugin; token sai chữ ký/aud/scope/event/tenant/plugin → 401/403; user context (`Authorization`/`X-User-Id`) và fanout token → 403 trước write; thiếu public key → fail-closed.
- **M-11:** producer không khai báo `cross_plugin_writes` → 403 `_TARGET_PRODUCER_FORBIDDEN`; field ngoài allowlist/`tenant_id` → 403 `_TARGET_FIELD_FORBIDDEN`, **không silent-skip**, rollback inbox/entity; allowlist biên dịch khớp manifest employee 1.2.4/catalog 1.0.12.
- **Overall: Blocked — không Done/QA Pass.** T21-11 container Core→target chưa chạy; target legacy PROXY chưa có; AC-S21-13 Blocked vì 9/9 DIRECT runtime (TASK-625/626/627).
- Evidence: `TR-S21-001` 1.4 §4.4; logs `32-qa-s21-1.4-employee-applier.log`, `33-qa-s21-1.4-catalog-applier.log`.

## 7.1. Triển khai `catalog` S-30 Legacy Rollback Endpoint (Gói W2-B, 2026-12-12)

- **Endpoint:** `CatalogLegacyEntityWriteResource` (`POST /api/v1/catalog/internal/entity-write` sau D-20; ban đầu `POST /api/v1/internal/entity-write`) nhận `{ entity_name, record, idempotency_key }` (kèm `producer` optional, mặc định `"form"`).
- **Retirement switch:** `openerp.plugin.data.entity-write-proxy-retired` (mặc định `false` trong `plugins/catalog/src/main/resources/application.properties`); khi `true` trả HTTP `410 ENTITY_WRITE_PROXY_RETIRED` đúng khuôn mẫu lỗi 4 thành phần.
- **Auth & M-11:** từ chối `X-Plugin-Fanout-Token` (403 `CROSS_PLUGIN_WRITE_FANOUT_FORBIDDEN`), từ chối user context `Authorization`/`X-User-Id` (403 `CROSS_PLUGIN_WRITE_TARGET_DISPATCH_FORBIDDEN`), verify `PLUGIN_SERVICE` JWT bằng RS256 public key Core (`PluginServiceToken.verifyServiceToken` + `requireLegacyProxy`, chấp nhận `aud=plugin-data` hoặc `plugin-dispatch`, đối chiếu `tenant_id`/`plugin_key`), tái sử dụng cùng M-11 `CROSS_PLUGIN_WRITE_ALLOWLIST` (chặn field lạ/`tenant_id` với 403).
- **Idempotency `PROXY <-> OUTBOX` (`T21-08`):** tái sử dụng `plg_catalog_cross_plugin_inbox` `(tenant_id, idempotency_key)` với deterministic `event_id` cho legacy proxy; gọi `PROXY` trước rồi `OUTBOX` hoặc ngược lại cùng `(tenant_id, idempotency_key)` đều trả cùng `aggregate_id`, 0 bản ghi trùng.
- **Dual-mode `DIRECT` support:** `CrossPluginEntityWriteService` chạy inbox read qua `PluginSqlQuery` và inbox+item atomic batch qua `PluginDbClient.transaction` khi `DIRECT` (giữ `executeBatch` khi `GATEWAY`/`SHADOW_READ`).
- **Còn lại:** `employee` S-30 (Wave 3) + E2E container `T21-11` (`TASK-629`).

## 7.2. Hoàn tất `employee` S-30 Legacy Rollback Endpoint (Gói W3-B, 2026-12-12)

- **Endpoint:** `EmployeeLegacyEntityWriteResource` (`POST /api/v1/employee/internal/entity-write` sau D-20; ban đầu `POST /api/v1/internal/entity-write`) nhận `{ entity_name, record, idempotency_key, producer }` (mặc định `producer="form"`).
- **Retirement switch:** `openerp.plugin.data.entity-write-proxy-retired` (mặc định `false` trong `plugins/employee/src/main/resources/application.properties`); khi `true` trả HTTP `410 ENTITY_WRITE_PROXY_RETIRED` đúng khuôn mẫu lỗi 4 thành phần.
- **Auth & M-11:** từ chối `X-Plugin-Fanout-Token` (403 `CROSS_PLUGIN_WRITE_FANOUT_FORBIDDEN`), từ chối user context `Authorization`/`X-User-Id` (403 `CROSS_PLUGIN_WRITE_TARGET_DISPATCH_FORBIDDEN`), verify `PLUGIN_SERVICE` JWT bằng RS256 public key Core (`PluginServiceToken.verifyServiceToken` + `requireLegacyProxy`, chấp nhận `aud=plugin-data` hoặc `plugin-dispatch`, đối chiếu `tenant_id`/`plugin_key`), tái sử dụng cùng M-11 `CROSS_PLUGIN_WRITE_ALLOWLIST` (chặn producer lạ, field ngoài allowlist và `tenant_id` với 403, không silent-skip).
- **Idempotency `PROXY <-> OUTBOX` (`T21-08`):** tái sử dụng `plg_employee_cross_plugin_inbox` `(tenant_id, idempotency_key)` với deterministic `event_id` cho legacy proxy; gọi `PROXY` trước rồi `OUTBOX` hoặc ngược lại cùng `(tenant_id, idempotency_key)` đều trả cùng `aggregate_id`, 0 bản ghi trùng.
- **Dual-mode `DIRECT` support:** `CrossPluginEntityWriteService` chạy inbox read qua `EmployeeSqlBuilder` + `PluginDataClient.query(queryId, sql, params)` và inbox+employee atomic batch qua `PluginDbClient.transaction` khi `DIRECT` (rollback cả 2 khi lỗi unique/validation/FK; giữ `executeBatch` khi `GATEWAY`/`SHADOW_READ`).
- **Trạng thái hoàn tất triển khai:** Cả **`catalog` S-30** và **`employee` S-30** đã hoàn tất & PASS trên PostgreSQL 16 thật; chỉ còn **E2E 3-container `T21-11`** ở `TASK-629` và QA độc lập.

## 7.3. D-20 — Legacy endpoint chuyển sang plugin-scoped (Wave 5 hotfix, 2026-12-14)

**Root cause:** `EmployeeLegacyEntityWriteResource` và `CatalogLegacyEntityWriteResource` cùng khai báo `@Path("/api/v1/internal/entity-write")`. Mỗi plugin chạy JVM riêng ở chế độ container nên không đụng nhau, nhưng on-prem in-process bundle nạp cả 9 plugin vào **một JVM** → Quarkus từ chối build vì trùng JAX-RS endpoint, chặn `AC-S21-13`/`TASK-612`.

**Thay đổi theo PM `D-20`:**

- `employee`: `POST /api/v1/employee/internal/entity-write`; `catalog`: `POST /api/v1/catalog/internal/entity-write`.
- Core `InternalEntityWriteProxyResource` forward tới `/api/v1/{pluginId}/internal/entity-write`; public Core API `/api/v1/internal/entity-write/{pluginId}` **giữ nguyên**.
- `PluginInternalCommandPaths` chặn cả path cũ `/api/v1/internal/entity-write` và pattern mới `/api/v1/{pluginId}/internal/entity-write` từ public/in-process gate (`403 PLUGIN_RUNTIME_PATH_FORBIDDEN`); chỉ Core dispatch nội bộ gọi được.
- Giữ nguyên `410 ENTITY_WRITE_PROXY_RETIRED`, idempotency inbox, service-token validation và M-11.
- `scripts/qa/s21/run_t21_3container_e2e.ps1`: bước T21-08(c2) gọi target `$EmpBaseUrl/api/v1/employee/internal/entity-write`; Core proxy URL không đổi.
- **Ghi nhận D-21 (luồng song song):** proxy chuyển sang `PluginRuntimeGatewayService.forwardLegacyEntityWrite(tenantId, pluginId, body)` — dispatch nội bộ của Core, bỏ qua public path gate và target đúng `/api/v1/{pluginId}/internal/entity-write`; build/test dưới đây được chạy lại sau khi D-21 vào cây.

**Kiểm chứng:** log `08_testing/evidence/logs/S21-036_00_legacy_path_fix.log` — plugin package + Core install PASS, **on-prem bundle clean package BUILD SUCCESS**, plugin tests 76/76 (catalog 28, employee 48), targeted Core tests 20/20 (retirement switch/retirement/on-prem in-process/gate/paths) trên PostgreSQL + Redis thật. Không chạy lại T21 harness trong gói này; không QA Pass.

## 7.4. D-21 — Inbox manifest system columns + Core-internal legacy proxy dispatch (Wave 7 hotfix, 2026-12-14)

**Root cause (T21-11):** `PluginManifest.parse` injects system columns `id` và `created_at` cho mọi entity; `PluginQueryCompiler.primaryKey` vì thế sinh `ORDER BY t.id` cho LIST query. Bảng `plg_employee_cross_plugin_inbox` (V1.2.1) và `plg_catalog_cross_plugin_inbox` (V1.1.1) không có 2 cột này → `employee.cross_plugin_inbox.get` lỗi `column t.id does not exist` → `PLUGIN_DATA_EXECUTION_FAILED` → dispatch retry `CROSS_PLUGIN_WRITE_TARGET_UNAVAILABLE`, form giữ `PENDING`.

**Root cause (T21-08):** `InternalEntityWriteProxyResource` vẫn gọi `gatewayService.forward(...)`; `PluginInternalCommandPaths.isForbidden` chặn path `/api/v1/{pluginId}/internal/entity-write` (đúng cho public gate) nên Core proxy trả 403 trước khi dispatch.

**Thay đổi:**

- Employee `V1.2.2__employee_inbox_system_columns.sql` + down: thêm `id uuid NOT NULL DEFAULT gen_random_uuid()`, `created_at timestamptz NOT NULL DEFAULT now()`, unique index `uq_employee_inbox_row_id`; catalog `V1.1.2__catalog_inbox_system_columns.sql` + down tương tự (`uq_catalog_inbox_row_id`). Additive, non-destructive; không drop inbox ledger.
- `plugins/{employee,catalog}/plugin.json`: thêm migration entry `1.2.2` / `1.1.2` (normalized `sha256:` checksum + rollback file/checksum, `destructive=false`, `requires_backup=false`) sau V1.2.1/V1.1.1; `checksum` CLI xác nhận toàn bộ OK.
- Core `PluginRuntimeGatewayService.forwardLegacyEntityWrite(tenantId, targetPlugin, body)`: validate tenant/plugin pattern, ledger ACTIVE, body limit, timeout; target `baseUrl + /api/v1/{pluginId}/internal/entity-write`; mint `generatePluginServiceToken(..., "TENANT", 5m)` (`aud=plugin-data`), `X-Tenant-Id`/`X-Plugin-Key`/`Content-Type`; **không** gửi user headers và **không** gọi `isForbidden` (Core-internal dispatch); trace propagation như `forward`.
- `InternalEntityWriteProxyResource` dùng `forwardLegacyEntityWrite`; giữ nguyên public API `/api/v1/internal/entity-write/{pluginId}`, 410 `ENTITY_WRITE_PROXY_RETIRED`, response `ENTITY_WRITE_PROXY_SUCCESS`.
- Legacy target resource (`Employee/CatalogLegacyEntityWriteResource`) không đọc tenant header trực tiếp; vẫn lấy tenant qua `TenantContextFilter` và verify `PLUGIN_SERVICE` token RS256 trong service, không nới bảo mật.
- Harness `scripts/qa/s21/run_t21_3container_e2e.ps1`: áp thêm `V1.2.2` khi seed schema employee (không vá assertion).
- Test Core mới `PluginRuntimeGatewayLegacyEntityWriteTest` (transport stub, không H2): chứng minh path plugin-scoped + token/headers, public gate vẫn chặn path này, ledger inactive/invalid key bị từ chối.

**Kiểm chứng (2026-12-14):**

| Lệnh / môi trường | Kết quả | Evidence |
| :--- | :--- | :--- |
| `mvn -f plugins/pom.xml -B -ntp -pl employee,catalog -DskipTests install` | `BUILD SUCCESS`, exit 0 | `S21-037_01_w7_tests.log` |
| `mvn -f src/backend/pom.xml -B -ntp -DskipTests install` | `BUILD SUCCESS`, exit 0 | `S21-037_01_w7_tests.log` |
| `mvn -f deployments/onprem/backend-bundle/pom.xml -B -ntp -DskipTests -Dquarkus.package.type=fast-jar clean package` | `BUILD SUCCESS`, exit 0 (lần chạy không clean fail do `target/` cũ + lib jar stale; clean rồi PASS) | `S21-037_01_w7_tests.log` |
| `mvn -f plugins/pom.xml -B -ntp -pl employee,catalog test` | catalog **28/28**, employee **48/48**, 0 fail/error, PostgreSQL thật | `S21-037_01_w7_tests.log` |
| `mvn -f src/backend/pom.xml ... -Dquarkus.http.test-port=18081 -Dquarkus.grpc.server.port=19001 -Dtest=PluginRuntimeGatewayLegacyEntityWriteTest,PluginDataProtocolRetiredSwitchTest,PluginDataProtocolRetirementTest,OnpremInProcessRegressionTest,PluginInProcessDispatchOnlyHttpTest test` | **15/15 PASS**, 0 fail/error (lần đầu fail do Docker giữ cổng 9001 — port riêng rồi PASS) | `S21-037_01_w7_tests.log` |
| `powershell -NoProfile -ExecutionPolicy Bypass -File scripts/qa/s21/run_t21_3container_e2e.ps1` | **T21_3CONTAINER_E2E_RESULT=PASS**, exit 0: T21-11 OK (1 employee row, 1 inbox row, 1 settlement, replay 0 duplicate); T21-08(a/b/c) PASS; M-10/M-11 PASS | `S21-037_00_w7_t21.log` |
| Secret/PII scan logs | **0 leak** (broad-pattern hits chỉ là tên class/test, không có credential-shaped match) | `S21-037_02_w7_secret_scan.log` |

**Trạng thái:** vẫn **In Review** — T21 harness PASS nhưng chưa QA độc lập/không Done.

## 8. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-09 | PM tách item target applier theo bàn giao Architect HANDOFF-S21-019; Blocked chờ TASK-622/Design ready | DES-ARCH 0.9; DES-API 1.2; DES-DB 0.9; TASK-621 0.2 |
| 0.2 | 2026-12-09 | PM giao Developer HANDOFF-S21-020 Package B; chuyển In Progress, chưa code/QA | CONF 1.2; HANDOFF-S21-020 1.0; TASK-621 0.3 |
| 0.3 | 2026-12-09 | Developer Package B: triển khai endpoint nội bộ + inbox + validate/dedupe/transaction cho employee/catalog; test PostgreSQL thật **PASS 29/29 employee, 9/9 catalog**; package PASS; chuyển **In Review**, E2E T21-11 Blocked bởi TASK-622, không QA Pass/Done | HANDOFF-S21-020 1.0; DES-API 1.2 §3.3; DES-DB 0.9 §10.7; TASK-621 0.4; evidence logs 28–30 |
| 0.4 | 2026-12-09 | PM đồng bộ DES 0.10/DES-API 1.3/REV 1.5; ghi rõ gap auth verify chữ ký/aud/scope + field silent-skip thuộc **HANDOFF-S21-026**; giữ In Review, chưa QA | REV-S21-001 1.5; DES 0.10/1.3; HANDOFF-S21-026; TASK-621 0.5 |
| 0.5 | 2026-12-09 | Developer HANDOFF-S21-026: verify RS256/aud/scope/event, từ chối user context, producer/field allowlist fail-closed, publish `cross_plugin_writes`; test **39/39 employee, 18/18 catalog**, package PASS; giữ **In Review**, E2E container T21-11/13/14 Pending | HANDOFF-S21-026 1.0; REV-S21-001 1.5; evidence `S21-026_03/04/08` |
| 0.6 | 2026-12-09 | QA verdict TR-S21-001 1.4: employee **39/39**, catalog **18/18** PASS trên PostgreSQL 16.16 thật; token sai chữ ký/aud/scope/event/tenant/plugin 401/403; producer/field ngoài allowlist 403 + rollback inbox, không silent-skip; **T21-11 container E2E vẫn Blocked**, AC-S21-13 Blocked; giữ **In Review**, không Done/QA Pass | TR-S21-001 1.4; logs `32-qa-s21-1.4-employee-applier.log`, `33-qa-s21-1.4-catalog-applier.log` |
| 0.7 | 2026-12-12 | PM mở rộng theo `CONF-S21-001` 1.3 (A3): bổ sung triển khai **S-30** endpoint legacy `/api/v1/internal/entity-write` trên target plugin (`employee`, `catalog`) chỉ cho rollback `PROXY` tạm (`T21-08`, vẫn retire `410` sau P4) và đồng bộ S-34 manifest `cross_plugin_writes` với `TASK-622` | CONF-S21-001 1.3; HANDOFF-S21-028; REV-S21-001 1.5 |
| 0.8 | 2026-12-12 | Developer hoàn thành **`catalog` S-30** (`CatalogLegacyEntityWriteResource` + `CrossPluginEntityWriteService.applyLegacyProxy` + `PluginServiceToken.verifyServiceToken` + `DIRECT` atomic batch, Gói W2-B): PASS **28/28** catalog tests trên PostgreSQL 16 thật + package PASS; giữ **In Review** chờ `employee` S-30 (Wave 3) và E2E container `T21-11` | HANDOFF-S21-031 (W2-B); CONF-S21-001 1.3 A3; DES-API 1.4 §3.3 |
| 0.9 | 2026-12-12 | Developer hoàn thành **`employee` S-30** (`EmployeeLegacyEntityWriteResource` + `CrossPluginEntityWriteService.applyLegacyProxy` + `PluginServiceToken.verifyServiceToken`/`requireLegacyProxy` + `DIRECT` atomic transaction inbox+employee, Gói W3-B): PASS **48/48** employee tests trên PostgreSQL 16 thật + package PASS; hoàn tất 100% triển khai cả `catalog` + `employee` S-30; giữ **In Review** chờ E2E 3-container `T21-11` (`TASK-629`) & QA | HANDOFF-S21-032 (W3-B); CONF-S21-001 1.3 A3; DES-API 1.4 §3.3 |
| 1.0 | 2026-12-14 | **D-20 (Wave 5 hotfix):** legacy target endpoint chuyển sang plugin-scoped `/api/v1/{pluginId}/internal/entity-write` (employee/catalog) để on-prem in-process bundle 9 plugin build được; Core proxy forward path đổi, public API giữ nguyên; gate chặn cả path cũ và pattern mới; cập nhật QA script + docs §13.2. Kiểm chứng: plugins package PASS, Core package PASS, **on-prem bundle BUILD SUCCESS**, targeted tests 0 fail/error. Giữ **In Review**, chưa chạy lại T21 harness/không QA Pass | PM D-20; HANDOFF-S21-034 (W5-A); log `S21-036_00_legacy_path_fix.log` |
| 1.1 | 2026-12-14 | **D-21 (Wave 7 hotfix):** thêm migration `V1.2.2` (employee) / `V1.1.2` (catalog) cho system columns `id`/`created_at` của inbox + manifest entry normalized checksum; Core `forwardLegacyEntityWrite` cho legacy proxy (bỏ public path gate, token `plugin-data` 5m, không user headers); test Core mới; harness áp V1.2.2. Kiểm chứng: plugin tests **76/76** (catalog 28, employee 48), targeted Core **15/15**, on-prem bundle **BUILD SUCCESS**, **T21 3-container E2E=PASS** (T21-11/T21-08/M-10/M-11), secret scan 0. Giữ **In Review**, không QA Pass/Done | PM D-21; logs `S21-037_00_w7_t21.log`, `S21-037_01_w7_tests.log`, `S21-037_02_w7_secret_scan.log` |
