# TASK-625 — Migrate 9 plugin named-query call sites để DIRECT read thật

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-625 / Task / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Severity / trạng thái | **High** / **Done (QA TR-S21-001 1.6 PASS 2026-12-14; PM DoD REV-S21-002 2.0)** — **Part 1 (SDK Facade — W1-A) PASS 46/46**, **Part 2 (Tranche T1: `catalog`, `organization`, `in-app-notification` — W2-B) PASS 36/36**, **Part 3 (Tranche T2: `employee`, `workflow`, `form` — W3-B) PASS 81/81** & **Part 4 (Tranche T3: `attendance`, `document-template`, `office-webapp` — W4-A) PASS 159/159 trên PostgreSQL 16 thật**; **9/9 plugin DIRECT read migration hoàn tất, `LEGACY_NAMED_QUERY_CALL_SITES=0`**, chờ QA trên `TR-S21-001` |
| Owner/agent / reviewer | `sdlc-architect` (quyết định hướng) → `sdlc-developer` / `sdlc-qa` |
| Cập nhật / input version | 2026-12-14 (T3/W4-A) / CONF **1.3**; SOL 1.0; DES-ARCH **0.12** §17; DES-DB **0.12** §7.4/§7.7; DES-API 1.4; TASK-599/600; HANDOFF-S21-021; HANDOFF-S21-027; HANDOFF-S21-028; HANDOFF-S21-030; HANDOFF-S21-031; HANDOFF-S21-032; HANDOFF-S21-033 |
| depends_on / blocks / parent | TASK-599, TASK-600, TASK-603 / TASK-611, TASK-612, AC-S21-13 / FEAT-71 |
| Write scope | `plugins/sdk/src/main/java/com/vn9melody/openerp/plugin/sdk/data/**` (`PluginSqlQuery`, `PluginDataAccess`, `PluginDataClient`, `GatewayPluginDataAccess`, `DirectPluginDataAccess`, `ShadowPluginDataAccess`, `PluginDbClient`/`PluginDbSession` `queryPage` + normalization parity), `plugins/*/src/main/java/**` read call-sites (`164 read + 12 cross read`), test SDK & plugin; không sửa TR/design/CONF |

## 1. Vấn đề

Local V11 runtime drill (HANDOFF-S21-021) chứng minh mode API 8/9 plugin chuyển được `GATEWAY → SHADOW_READ → DIRECT → GATEWAY`, nhưng **DIRECT read thật 0/9**: `DirectPluginDataAccess` chỉ hỗ trợ named query khi có `PluginQueryRegistry`, hiện **không có implementation**. 9 plugin vẫn gọi `PluginDataClient.query(<named query>)`, nên shadow/DIRECT fallback gateway với `PLUGIN_DATA_PROTOCOL_RETIRED` (employee.list, catalog.types.visible; evidence `S21-021_07_shadow_runtime.log`).

## 2. Quyết định hướng (HANDOFF-S21-027)

**Chọn B — migrate read call-site sang SQL/ORM qua facade dual-mode**, không implement `PluginQueryRegistry` production:
- SDK thêm `PluginSqlQuery(sql, countSql, args, countArgs, write, returnsRows)` + overload `PluginDataAccess`/`PluginDataClient` (`GATEWAY` chỉ gateway; `SHADOW_READ` gateway + direct SQL trả gateway; `DIRECT` chỉ direct SQL), giữ `queryId`/descriptor đến P4.
- Read-first **164 read ID own-schema + 12 cross-plugin read ID**, 3 tranche: T1 catalog/organization/in-app-notification; T2 employee/workflow/form; T3 attendance/document-template/office-webapp.
- **169 write ID thuộc item riêng TASK-626**; contract view/PII gap thuộc **TASK-627**; production DIRECT bị chặn đến khi cả hai xong.
- Test T625-01…07: shadow fallback/mismatch=0, DIRECT rows/`totalRows`, tenant A/B, count/pagination parity, normalization, rollback GATEWAY, facade routing; PostgreSQL/Redis thật.

## 3. Điều kiện triển khai (đã gỡ blocker quyết định)

1. **SDK facade dual-mode đã được PM duyệt write scope (2026-12-12):** triển khai `PluginSqlQuery`, `PluginDataAccess`/`PluginDataClient` overload, `PluginDbClient.queryPage`, normalization parity trước khi migrate T1→T2→T3.
2. **Contract view/PII (`TASK-627`):** `CONF-S21-001` 1.3 (A2) đã duyệt mở allowlist; T2/T3 cross-plugin read phụ thuộc `TASK-627` (view/grant/manifest), T1 có thể chạy ngay sau Design ready.
3. **169 write ID (`TASK-626`):** tách riêng write migration sang `TASK-626`; production `DIRECT` chỉ bật sau khi cả `TASK-625`, `TASK-626`, `TASK-627` xong.
4. Bulk/export row limit, pagination 0/1-based cần test/residual; không hardcode `size=100`.

## 4. Điều kiện hoàn thành

- SDK facade được duyệt + 9 plugin read migration đủ inventory; shadow `fallback=0`, `mismatch=0`; rollback GATEWAY PASS.
- TASK-626/627 xong hoặc residual có người dùng/Architect duyệt; không tự hạ AC-S21-13.
- QA chạy T625-01…07 trên PostgreSQL/Redis thật, ghi cùng `TR-S21-001`; không H2/mock.

## 5. Tiến độ triển khai

### Part 1 — SDK Facade Dual-Mode (Gói W1-A, hoàn thành 2026-12-12)
- **Đã triển khai** trong `plugins/sdk/src/main/java/com/vn9melody/openerp/plugin/sdk/data/`:
  - `PluginSqlQuery` record (`sql`, `countSql`, `args`, `countArgs`, `write`, `returnsRows`) + factory helpers `read`, `readPage`, `write`, `writeReturning` (defensive unmodifiable copy cho phép phần tử `null`).
  - `PageResult<T>(List<T> rows, long totalRows)` + `PluginDbClient.queryPage` / `queryMapsPage` và `PluginDbSession.queryPage` / `queryMapsPage` chạy page + count trên **cùng một connection** (tôn trọng read-after-write window, `primary`, `maxRows`, `statement_timeout`).
  - `PluginDbClient.queryMapsPrimary` / `writeReturning` / `writeReturningMaps` và `PluginDbSession.queryMaps` / `writeReturning` / `writeReturningMaps` hỗ trợ DML `RETURNING` đầy đủ và mở cửa sổ read-after-write (`primary_until` / `session.dirty()`).
  - Normalization parity (`PluginDbClient.normalize` + `PluginDbClient.bind` hỗ trợ `Instant`/`List<?>`) khớp 100% `PluginDataExecutor.plain(Object)` (`Timestamp`/`OffsetDateTime`/`LocalDateTime`/`Instant` → ISO UTC, `Date`/`LocalDate`/`Time`/`LocalTime`/`OffsetTime` → string, `byte[]` → Base64, `Array` → `List<String>`, `PGobject` → `getValue()`, `UUID` → string, `Number`/`Boolean`/`String` giữ nguyên).
  - Dual-mode overloads `query(queryId, PluginSqlQuery, gatewayParams[, primary])` và `write(queryId, PluginSqlQuery, gatewayParams)` trên `PluginDataAccess`, `PluginDataClient`, `PluginDataAccessRouter`, `GatewayPluginDataAccess`, `DirectPluginDataAccess` (named-query cũ giữ nguyên 410 `PLUGIN_DATA_PROTOCOL_RETIRED`), `ShadowPluginDataAccess` (so sánh `rows.size()`, `totalRows`, canonical SHA-256 hash; không dual-write).
- **Kiểm chứng thực tế (PostgreSQL 16 `openerp-postgres-primary`, không H2/mock):**
  - `mvn -f plugins/sdk/pom.xml test` → **PASS 46/46** (gồm `PluginDataFacadeTest` 10 tests, `PluginDbDirectIntegrationTest` 16 tests, `PluginDualModePostgresIntegrationTest` 8 tests phủ `V-ARCH-47..53` mức SDK, các test SDK khác 12 tests).
  - `mvn -f plugins/pom.xml -pl sdk -DskipTests install` → cài artifact `plugin-sdk:1.0.0` vào local Maven repo cho Wave 2–4.
- **Phần còn lại (Wave 3–4):** Migrate read call-site cho Tranche T2 (`employee`, `workflow`, `form`) và T3 (`attendance`, `document-template`, `office-webapp`).

### Part 2 — Tranche T1 Read Migration (Gói W2-B, hoàn thành 2026-12-12)
- **Đã migrate 100% read call-site** của 3 plugin T1 sang dual-mode facade `PluginDataClient.query(queryId, PluginSqlQuery, gatewayParams)` (0 call-site named-query cũ):
  - **`catalog` (`46` manifest read ID — `42` used + `4` phụ trợ trong `CatalogSqlBuilder`):** `CatalogSqlBuilder.java` + `CatalogGateway.java` + `CrossPluginEntityWriteService.java` (đủ `LIST`/`GET`/`MERGED_LIST`/`TREE`/`DISTINCT` + `countSql` parity + `TENANT_OR_SYSTEM` `tenant_id IS NULL OR tenant_id = ?` + `pageThrough` size 500 cho bulk/export không vượt `max_rows=1000`).
  - **`organization` (`10` read ID trong `OrganizationService.java`):** `branch.list/get`, `department.list/get`, `membership.list/list_all/list_by_department/get`, `branch_access.list/list_all` đều dùng `PluginSqlQuery.readPage` kèm `tenant_id = ?` từ `TenantContext`.
  - **`in-app-notification` (`3` read ID trong `NotificationService.java`):** `notification.list`, `preference.get`, `settings.get` dùng `PluginSqlQuery.readPage` kèm `tenant_id = ?` từ `TenantContext`.
- **Kiểm chứng thực tế (PostgreSQL 16 `openerp-postgres-primary`, disposable DB + roles + migrations thật của từng plugin, không H2/mock):**
  - `mvn -f plugins/pom.xml -B -ntp -pl catalog,organization,in-app-notification test` → **PASS 36/36** (`catalog` 28/28, `in-app-notification` 3/3, `organization` 5/5): `DIRECT` read/totalRows/MERGED_LIST/TREE PASS, `SHADOW_READ` đạt `fallback=0` & `mismatch=0`, rollback `GATEWAY` PASS, Tenant A/B isolation & cross-schema 403 `PLUGIN_DB_PERMISSION_DENIED` PASS.
  - `mvn -f plugins/pom.xml -B -ntp -pl catalog,organization,in-app-notification -DskipTests package` → **BUILD SUCCESS 3/3**.
  - Grep kiểm chứng `LEGACY_NAMED_QUERY_CALL_SITES=0` trên `plugins/{catalog,organization,in-app-notification}/src/main/java/**`.

### Part 3 — Tranche T2 Read Migration (Gói W3-B, hoàn thành 2026-12-12)
- **Đã migrate 100% read call-site** (gồm cả cross-plugin contract view read `form -> catalog`) của 3 plugin T2 sang dual-mode facade `PluginDataClient.query(queryId, PluginSqlQuery, gatewayParams)` (0 call-site named-query cũ):
  - **`employee` (`29` manifest read ID trong `EmployeeSqlBuilder` + `EmployeeService` + `CrossPluginEntityWriteService`):** `employee.list/get/get_by_code/get_by_user`, `directory.list`, `assignment.list/list_by_manager`, `employee.assignment.list`, `change_request.list/get`, `change_request_step.list`, `field_config.list`, `document.list/get`, `contract.list`, `reporting.list/list_all`, `approval_config.list`, `onboarding.list/get/get_by_token`, `campaign.list/get`, `campaign_recipient.list`, `privacy.list/get`, `consent.list/get_by_key`, `employee.cross_plugin_inbox.get/by_key` (đủ `GET` `LIMIT 1`, `LIST` + `countSql` `totalRows` parity, `EXISTS` `branch_id`/`branch_ids`/`department_id`, `LOWER_EQ`, `ILIKE` search).
  - **`workflow` (`13` manifest read ID trong `WorkflowSqlBuilder` + `WorkflowDefinitionService`/`WorkflowEngineService`/`WorkflowTriggerService`/`WorkflowResource`/`WorkflowInternalResource`):** `definition.list/get/latest`, `instance.get/by_idem/list`, `task.get/inbox/list_by_instance`, `event.list_by_instance`, `trigger.list`, `webhook.get_by_path/list`.
  - **`form` (`9` own-schema read ID + `3` cross-plugin contract view reads trong `FormSqlBuilder` + `FormDefinitionService`/`FormResponseService`/`FormFileService`/`FormPublicResource`/`FormCatalogService`):**
    - Own-schema: `form.list/get/get_by_slug`, `form.version.list`, `form.response.list/get/by_key/count`, `form.file.get`.
    - Cross-plugin `form -> catalog`: `catalog.types.visible`, `catalog.types.by.code`, `catalog.items.by.type` đọc trực tiếp qua contract view `tenant_<id8>_catalog.api_catalog_type_v` / `api_catalog_item_v` (chỉ cột allowlist theo `PluginDbContractCatalog` / `DES-DB` 0.12 §7.4, không đọc `created_by`/`updated_by` hay bảng gốc `catalog_types`/`catalog_items`; `pageThrough` 0-based duyệt hết nhiều trang >200 items).
- **Kiểm chứng thực tế (PostgreSQL 16 `openerp-postgres-primary`, disposable DB + roles + migrations thật & contract views thật, không H2/mock):**
  - `mvn -f plugins/pom.xml -B -ntp -pl employee,workflow,form test` → **PASS 81/81** (`employee` 48/48, `form` 25/25, `workflow` 8/8): `DIRECT` read/`totalRows`/`EXISTS`/cross-plugin contract view (`api_catalog_type_v` & `api_catalog_item_v` + `pageThrough` 205 items) PASS, `SHADOW_READ` đạt `fallback=0` & `mismatch=0` trên cả 3 plugin, rollback `GATEWAY` PASS, Tenant A/B isolation + 403 `PLUGIN_DB_PERMISSION_DENIED` (cả cross-tenant lẫn truy cập bảng gốc `catalog_items`) PASS.
  - `mvn -f plugins/pom.xml -B -ntp -pl employee,workflow,form -DskipTests package` → **BUILD SUCCESS 3/3**.
  - Grep kiểm chứng `LEGACY_NAMED_QUERY_CALL_SITES=0` trên `plugins/{employee,workflow,form}/src/main/java/**`.
- **Phần còn lại (Wave 4):** Migrate read call-site Tranche T3 (`attendance`, `document-template`, `office-webapp`).

### Part 4 — Tranche T3 Read Migration (Gói W4-A, hoàn thành 2026-12-14)
- **Đã kiểm chứng 100% read call-site** của 3 plugin T3 đã chuyển sang dual-mode facade `PluginDataClient.query(queryId, PluginSqlQuery, gatewayParams)` (không còn gọi named-query cũ trên SDK); previous session đã triển khai trong working tree, W4-A rà soát + chạy thật + ghi bằng chứng:
  - **`attendance` (`29` call-site facade; `70` manifest query ID + `4` contract view + `7` cross-plugin query ID):** `AttendanceSqlBuilder.java` (1.284 dòng) phủ đủ `shift`, `assignment`, `log`, `record`, `device`, `settings`, `employee_ref`, `outbox`, `timesheet`, `confirmation`, `export_template`, `request_type`, `request`, `leave_type`, `leave_ledger`, `leave_balance`, `ot_window`, `audit` (mọi `LIST` dùng `PluginSqlQuery.readPage` kèm `countSql`); cross-plugin read `attendance -> employee` (`api_employee_identity_v` 8 cột, `api_employee_assignment_v` 11 cột) và `attendance -> org-structure` (`api_org_branch_v` 9 cột, `api_org_department_v` 9 cột) qua `producerSchema(tenantId, producerPlugin)`; `PluginDataPager.listAll` duyệt hết trang (không cắt `size=100`).
  - **`document-template` (`13` call-site facade; `51` manifest query ID + `6` contract view + `8` cross-plugin query ID):** `DocumentTemplateSqlBuilder.java` (1.086 dòng) phủ `template`, `version`, `datasource`, `output`, `email`, `batch`, `settings`, `audit`; cross-plugin read `document-template -> employee` (`api_employee_profile_v` 32 cột PII A2, `api_employee_assignment_v` 11 cột), `-> form` (`api_form_response_v` 11 cột, `api_form_file_v` 9 cột), `-> workflow` (`api_workflow_instance_v` 10 cột), `-> org-structure` (`api_org_branch_v` 9 cột); `pageThrough` 205 branch chứng minh không truncate.
  - **`office-webapp` (`2` call-site facade; `11` manifest query ID, không cross-plugin read):** `OfficeSqlBuilder.java` (389 dòng) phủ 5 read + 6 write descriptor của `office.document/version/permission`; mọi projection là cột tường minh, bind `?`, không `SELECT *`.
- **Kiểm chứng thực tế (PostgreSQL 16 `openerp-postgres-primary` + Redis thật, disposable DB/schema + roles + migrations thật + contract views thật, không H2/mock):**
  - `mvn -f plugins/pom.xml -B -ntp -pl attendance,document-template,office-webapp test` → **PASS 159/159** (`attendance` 120/120, `office-webapp` 29/29, `document-template` 10/10): `DIRECT` read + `queryPage` `totalRows`, `SHADOW_READ` `fallback=0`/`mismatch=0`, rollback `GATEWAY`, Tenant A/B isolation, contract view `api_*_v` + `pageThrough`, và base-table 403 `PLUGIN_DB_PERMISSION_DENIED` PASS. Log: `08_testing/evidence/logs/S21-033_00_w4a_dual_mode_tests.log` (`EXIT_CODE=0`).
  - `mvn -f plugins/pom.xml -B -ntp -pl attendance,document-template,office-webapp -DskipTests package` → **BUILD SUCCESS 3/3**. Log: `S21-033_01_w4a_package.log` (`EXIT_CODE=0`).
  - Audit `LEGACY_NAMED_QUERY_CALL_SITES=0` trên toàn bộ 9/9 plugin: `102` dual-mode facade call-site có `PluginSqlQuery`, `0` legacy; `5` call-site `CatalogGateway` nội bộ được chứng minh build SQL và delegate `client.write(queryId, sql, params)`. Log: `S21-033_02_w4a_legacy_grep.log` (`COMMAND_EXIT_CODE=0`).
- **File thay đổi chính (working tree, chưa commit):** 3 `*SqlBuilder.java` mới + 3 `*DualModePostgresIntegrationTest.java` mới; 18 file Java `attendance/src/main/java`, 9 file Java `document-template/src/main/java`, 2 file Java `office-webapp/src/main/java`; 11 test cũ được cập nhật tham số `TenantContext` cho `PluginDataPager`; `plugin.json` (`attendance`, `document-template`) giữ nguyên `queries` + `cross_plugin_reads` cho rollback `GATEWAY` (pre-existing, không sửa trong W4-A).
- **Rủi ro/ghi chú:** `plugins/*/src/main/resources/application.properties` giữ mặc định an toàn `PLUGIN_DATA_MODE=GATEWAY` (pre-existing staged); DIRECT production chỉ bật sau QA + `TASK-627`/`BUG-327`. Test log có cảnh báo không fatal `Log4j2 could not find a logging implementation` và `java.util.logging.manager` (không ảnh hưởng kết quả).

## 6. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-09 | PM tạo task từ local V11 drill: DIRECT read fallback do thiếu `PluginQueryRegistry`; giao Architect quyết định trước | HANDOFF-S21-021; `S21-021_07_shadow_runtime.log`; TASK-611 0.5 |
| 0.2 | 2026-12-09 | Architect HANDOFF-S21-027 chốt **hướng B** (SQL/ORM facade dual-mode); DES-ARCH 0.11/SOL 0.9/DES-DB 0.11; phạm vi read-first + TASK-626 write/TASK-627 contract view; chuyển **Blocked** chờ PM duyệt SDK facade/PII | HANDOFF-S21-027; SOL 0.9; DES-ARCH 0.11 §17; DES-DB 0.11 §7.7 |
| 0.3 | 2026-12-12 | PM duyệt mở rộng write scope SDK facade dual-mode (`PluginSqlQuery`, `PluginDataAccess`/`PluginDataClient`, `queryPage`, normalization parity) và đồng bộ `CONF-S21-001` 1.3 (`A2` PII đã duyệt ở `TASK-627`); chuyển **To Do (chờ Design ready `REV-S21-001` 1.6)** | CONF-S21-001 1.3; HANDOFF-S21-028 |
| 0.4 | 2026-12-12 | Developer hoàn thành **Part 1 — SDK Facade Dual-Mode (Gói W1-A)**: `PluginSqlQuery`, `PageResult`, `queryPage`, write `RETURNING` + RAW window, normalization parity `V-ARCH-50`, dual-mode overloads trên facade; PASS 46/46 test trên PostgreSQL 16 thật; giữ **In Progress** chờ Wave 2–4 migrate T1–T3 | HANDOFF-S21-030 (W1-A); DES-ARCH 0.12 §17.5–§17.9 |
| 0.5 | 2026-12-12 | Developer hoàn thành **Part 2 — Tranche T1 (`catalog`, `organization`, `in-app-notification`, Gói W2-B)**: migrate 100% read call-sites (`46` catalog manifest read ID + `10` organization + `3` in-app-notification, `0` legacy call-sites); PASS 36/36 test trên PostgreSQL 16 thật (`SHADOW_READ` `fallback=0`/`mismatch=0`, `DIRECT`, `GATEWAY` rollback, Tenant A/B isolation) + package PASS 3/3; giữ **In Progress** chờ T2–T3 | HANDOFF-S21-031 (W2-B); DES-ARCH 0.12 §17.5–§17.9 |
| 0.6 | 2026-12-12 | Developer hoàn thành **Part 3 — Tranche T2 (`employee`, `workflow`, `form`, Gói W3-B)**: migrate 100% read call-sites (`29` employee + `13` workflow + `9` form own-schema + `3` form→catalog contract views `api_catalog_type_v`/`api_catalog_item_v`, `0` legacy call-sites); PASS **81/81** tests trên PostgreSQL 16 thật (`employee` 48/48, `form` 25/25, `workflow` 8/8; `SHADOW_READ` `fallback=0`/`mismatch=0`, `DIRECT` + `pageThrough` 205 items, `GATEWAY` rollback, Tenant A/B & base-table 403) + package PASS 3/3; giữ **In Progress** chờ T3 (Wave 4) | HANDOFF-S21-032 (W3-B); DES-ARCH 0.12 §17.5–§17.9; DES-DB 0.12 §7.4 |
| 0.7 | 2026-12-14 | Developer hoàn thành **Part 4 — Tranche T3 (`attendance`, `document-template`, `office-webapp`, Gói W4-A)**: kiểm chứng 100% read call-site (`attendance` 70 manifest query + 4 contract view, `document-template` 51 manifest query + 6 contract view, `office-webapp` 11 manifest query; `api_*_v` + `producerSchema` + `pageThrough`), `LEGACY_NAMED_QUERY_CALL_SITES=0` trên 9/9 plugin; PASS **159/159** tests trên PostgreSQL 16 thật (`attendance` 120/120, `office-webapp` 29/29, `document-template` 10/10) + package PASS 3/3; chuyển **In Review**, chờ QA trên `TR-S21-001` | HANDOFF-S21-033 (W4-A); DES-ARCH 0.12 §17; DES-DB 0.12 §7.4/§7.7; logs `S21-033_00/01/02` |
