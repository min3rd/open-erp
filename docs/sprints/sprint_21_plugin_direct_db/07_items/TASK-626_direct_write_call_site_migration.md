# TASK-626 — Migrate 169 write call-site sang SQL/ORM direct

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-626 / Task / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Severity / trạng thái | **High** / **Done (QA TR-S21-001 1.6 PASS 2026-12-14; PM DoD REV-S21-002 2.0)** — **Tranche T1 (`catalog`, `organization`, `in-app-notification` — W2-B) PASS 36/36**, **Tranche T2 (`employee`, `workflow`, `form` — W3-B) PASS 81/81** & **Tranche T3 (`attendance`, `document-template`, `office-webapp` — W4-A) PASS 159/159 trên PostgreSQL 16 thật**; **9/9 plugin write migration hoàn tất, `LEGACY_NAMED_QUERY_CALL_SITES=0`**, chờ QA trên `TR-S21-001` |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-qa`; phụ thuộc TASK-625 SDK facade |
| Cập nhật / input version | 2026-12-14 (T3/W4-A) / CONF 1.3; SOL 1.0 §8.4; DES-ARCH 0.12 §17; TASK-625 0.7; HANDOFF-S21-027; HANDOFF-S21-028; HANDOFF-S21-031; HANDOFF-S21-032; HANDOFF-S21-033 |
| depends_on / blocks / parent | TASK-625, TASK-599/600 / TASK-611 DIRECT production, AC-S21-13 / FEAT-71 |
| Write scope | `plugins/*/src/main/java/**` write call-site; SDK facade đã duyệt ở TASK-625; test plugin; không sửa TR/design/CONF |

## 1. Vấn đề

Architect inventory: **169 write ID** vẫn dùng named query/`PluginDataClient` cũ; production `DIRECT` chỉ bật được khi write call-site chuyển sang SQL/ORM qua facade dual-mode và `RETURNING`/transaction semantics được kiểm chứng. Chưa có item này thì TASK-625 read-first không đủ AC-S21-13 runtime 9 plugin.

## 2. Mục tiêu

1. Migrate 169 write ID theo plugin/tranche, dùng `PluginDbClient`/`PluginDbSession` + `RETURNING`; giữ rollback GATEWAY qua facade.
2. Test PostgreSQL thật: write direct vs gateway cùng kết quả; transaction/inbox/idempotency; tenant A/B; không H2/mock.
3. QA chỉ chạy DIRECT production sau TASK-625/626/627 + BUG-327; ghi cùng `TR-S21-001`.

## 3. Điều kiện hoàn thành

- Không còn write call-site named query trong inventory P0 (hoặc residual có owner/duyệt).
- Rollback GATEWAY PASS; không hạ AC-S21-13.
- Không commit/push khi chưa có chỉ thị.

## 4. Tiến độ triển khai

### Tranche T1 — `catalog`, `organization`, `in-app-notification` (Gói W2-B, hoàn thành 2026-12-12)
- **Đã migrate 100% write call-site (và batch transaction) của 3 plugin T1** sang `PluginDataClient.write(queryId, PluginSqlQuery, gatewayParams)` (dùng `writeReturning` khi đọc `first()`/`rows()`, `write` khi chỉ đọc `affectedRows()`) + `PluginDbClient.transaction(...)` cho batch nguyên tử trong `DIRECT` mode (giữ `client.executeBatch(...)` khi `GATEWAY`/`SHADOW_READ`):
  - **`catalog` (`35` write ID trong `CatalogSqlBuilder` + `CatalogGateway` + `CrossPluginEntityWriteService`):** `type/item/edge/grant/type_relation/clone/sync/mirror` + `cross_plugin_inbox.insert` & `cross_plugin_write.insert` nguyên tử trong 1 JDBC transaction (`DIRECT`) hoặc gateway batch (`GATEWAY`/`SHADOW_READ`).
  - **`organization` (`11` write ID trong `OrganizationService.java`):** `branch.insert/update`, `department.insert/update`, `membership.insert/update/delete`, `branch_access.insert/update/delete`, `outbox.insert` (`CAST(? AS jsonb)`).
  - **`in-app-notification` (`7` write ID trong `NotificationService.java`):** `notification.create/read/read.all`, `preference.insert/update`, `settings.insert/update`.
- **Kiểm chứng thực tế (PostgreSQL 16 `openerp-postgres-primary`, không H2/mock):**
  - `mvn -f plugins/pom.xml -B -ntp -pl catalog,organization,in-app-notification test` → **PASS 36/36** (`catalog` 28/28, `in-app-notification` 3/3, `organization` 5/5): chứng minh `INSERT/UPDATE/DELETE` + `RETURNING`, `DIRECT` batch atomic rollback (inbox + catalog item FK rollback), Tenant A/B isolation, và rollback `GATEWAY` PASS.
  - `mvn -f plugins/pom.xml -B -ntp -pl catalog,organization,in-app-notification -DskipTests package` → **BUILD SUCCESS 3/3**.
  - Grep kiểm chứng `LEGACY_NAMED_QUERY_CALL_SITES=0` trên `plugins/{catalog,organization,in-app-notification}/src/main/java/**`.
- **Phần còn lại (Wave 3–4):** Migrate write call-site cho Tranche T2 (`employee`, `workflow`, `form`) và T3 (`attendance`, `document-template`, `office-webapp`).

### Tranche T2 — `employee`, `workflow`, `form` (Gói W3-B, hoàn thành 2026-12-12)
- **Đã migrate 100% write call-site (và atomic batch transaction) của 3 plugin T2** sang `PluginDataClient.write(queryId, PluginSqlQuery, gatewayParams)` (`writeReturning` với đúng danh sách cột `RETURNING` descriptor) + `PluginDbClient.transaction(...)` cho batch nguyên tử trong `DIRECT` mode:
  - **`employee` (`33` write ID trong `EmployeeSqlBuilder` + `EmployeeService` + `CrossPluginEntityWriteService`):** `employee.insert/update/anonymize/mark_scope_sync/link_user`, `assignment.insert`, `change_request.insert/update_status/set_workflow`, `change_request_step.insert/update`, `field_config.insert/update`, `document.insert/update_scan`, `outbox.insert`, `contract.insert/update`, `reporting.insert/delete`, `approval_config.insert/update/delete`, `onboarding.insert/update_status`, `campaign.insert/update_status`, `campaign_recipient.insert/skip_pending`, `privacy.insert/update_status`, `consent.insert/update`, và batch nguyên tử `employee.cross_plugin_inbox.insert` + `employee.cross_plugin_write.insert` (`PluginDbClient.transaction` khi `DIRECT`, `executeBatch` khi `GATEWAY`/`SHADOW_READ`).
  - **`workflow` (`11` write ID trong `WorkflowSqlBuilder` + các service/resource):** `definition.insert/publish`, `instance.insert/complete`, `task.insert/update`, `event.insert`, `trigger.insert/delete`, `webhook.insert/rotate`.
  - **`form` (`7` write ID trong `FormSqlBuilder` + `FormDefinitionService`/`FormResponseService`/`FormFileService`):** `form.insert/update/publish`, `form.version.insert`, `form.response.insert/entity_write_update`, `form.file.insert`.
- **Kiểm chứng thực tế (PostgreSQL 16 `openerp-postgres-primary`, không H2/mock):**
  - `mvn -f plugins/pom.xml -B -ntp -pl employee,workflow,form test` → **PASS 81/81** (`employee` 48/48, `form` 25/25, `workflow` 8/8): chứng minh `INSERT/UPDATE/DELETE` + `RETURNING`, `DIRECT` atomic batch rollback (inbox + employee profile unique-code rollback), Tenant A/B isolation, và rollback `GATEWAY` PASS.
  - `mvn -f plugins/pom.xml -B -ntp -pl employee,workflow,form -DskipTests package` → **BUILD SUCCESS 3/3**.
  - Grep kiểm chứng `LEGACY_NAMED_QUERY_CALL_SITES=0` trên `plugins/{employee,workflow,form}/src/main/java/**`.
- **Phần còn lại (Wave 4):** Migrate write call-site cho Tranche T3 (`attendance`, `document-template`, `office-webapp`).

### Tranche T3 — `attendance`, `document-template`, `office-webapp` (Gói W4-A, hoàn thành 2026-12-14)
- **Đã kiểm chứng 100% write call-site** của 3 plugin T3 đã chuyển sang `PluginDataClient.write(queryId, PluginSqlQuery, gatewayParams)` (`writeReturning` khi đọc `first()`/`rows()`, `write` khi chỉ đọc `affectedRows()`) + `PluginDbClient.transaction(...)` cho batch nguyên tử trong `DIRECT` mode (previous session triển khai trong working tree; W4-A rà soát 0 legacy + chạy thật):
  - **`attendance` (`35` write ID trong `AttendanceSqlBuilder.java` + các service/resource):** `shift.insert`, `assignment.insert`, `log.insert/soft_delete`, `record.upsert/recalc_update/update_by_timesheet/lock_by_id`, `device.insert/update/lock/set_public_token`, `employee_ref.set_kiosk_pin`, `outbox.insert`, `timesheet.insert/update_step/lock/unlock`, `confirmation.insert/update`, `export_template.insert/update/delete`, `request_type.insert/update/delete`, `request.insert/update_status`, `leave_type.insert/update/delete`, `leave_ledger.insert`, `leave_balance.upsert`, `ot_window.insert`, `audit.insert` (mọi `INSERT/UPDATE/DELETE` có `RETURNING` cột tường minh; `tenant_id` luôn từ `TenantContext`).
  - **`document-template` (`27` write ID trong `DocumentTemplateSqlBuilder.java` + các service):** `template.insert/update`, `version.insert/update`, `datasource.insert/update/delete`, `output.insert`, `email.insert/update`, `batch.insert/update`, `approval.insert`, `brand.insert`, `channel.insert/update`, `diff.insert`, `ledger.insert`, `param.insert/update`, `policy.insert/update`, `printcounter.insert/update`, `reprint.insert/update`, `revocation.insert`.
  - **`office-webapp` (`6` write ID trong `OfficeSqlBuilder.java` + `OfficeDocumentService`):** `office.document.insert/update/delete`, `office.permission.insert/delete`, `office.version.insert` (upload + version + optimistic lock trong atomic transaction `DIRECT`).
- **Kiểm chứng thực tế (PostgreSQL 16 `openerp-postgres-primary` + Redis thật, disposable DB/schema + roles + migrations thật, không H2/mock):**
  - `mvn -f plugins/pom.xml -B -ntp -pl attendance,document-template,office-webapp test` → **PASS 159/159** (`attendance` 120/120, `office-webapp` 29/29, `document-template` 10/10): `INSERT/UPDATE/DELETE` + `RETURNING`, `DIRECT` lifecycle đầy đủ (check-in/check-out/leave/timesheet; template create/submit/approve/render/verify; office upload/version/share/revoke/soft-delete), atomic rollback + optimistic lock 409, Tenant A/B isolation, base-table 403 `PLUGIN_DB_PERMISSION_DENIED`, và rollback `GATEWAY` PASS. Log: `08_testing/evidence/logs/S21-033_00_w4a_dual_mode_tests.log` (`EXIT_CODE=0`).
  - `mvn -f plugins/pom.xml -B -ntp -pl attendance,document-template,office-webapp -DskipTests package` → **BUILD SUCCESS 3/3**. Log: `S21-033_01_w4a_package.log` (`EXIT_CODE=0`).
  - Audit `LEGACY_NAMED_QUERY_CALL_SITES=0` trên 9/9 plugin: `102` dual-mode facade call-site (`PluginSqlQuery`), `0` legacy; `5` call-site `CatalogGateway` nội bộ delegate `client.write(queryId, sql, params)`. Log: `S21-033_02_w4a_legacy_grep.log` (`COMMAND_EXIT_CODE=0`).
- **Rủi ro/ghi chú:** production `DIRECT` vẫn chờ QA `TR-S21-001` + `TASK-627`/`BUG-327`; config mặc định an toàn `PLUGIN_DATA_MODE=GATEWAY`; không commit/push. `plugin.json` (`attendance`, `document-template`) giữ nguyên `queries` cho rollback `GATEWAY` (pre-existing, không sửa trong W4-A).

## 5. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-09 | PM tạo item từ quyết định HANDOFF-S21-027: 169 write ID cần item riêng trước DIRECT production | HANDOFF-S21-027; SOL 0.9 §8.4; DES-ARCH 0.11 §17 |
| 0.2 | 2026-12-12 | PM đồng bộ `CONF-S21-001` 1.3 + `TASK-625` 0.3 (đã duyệt SDK facade); chuyển **To Do** (triển khai song song/nối tiếp SDK facade sau Design ready) | CONF-S21-001 1.3; TASK-625 0.3; HANDOFF-S21-028 |
| 0.3 | 2026-12-12 | Developer hoàn thành **Tranche T1 (`catalog` 35 write ID + `organization` 11 write ID + `in-app-notification` 7 write ID, Gói W2-B)**: migrate 100% write + atomic batch `DIRECT` (`0` legacy call-sites); PASS 36/36 test trên PostgreSQL 16 thật + package PASS 3/3; chuyển **In Progress** chờ T2–T3 | HANDOFF-S21-031 (W2-B); DES-ARCH 0.12 §17.5–§17.9 |
| 0.4 | 2026-12-12 | Developer hoàn thành **Tranche T2 (`employee` 33 write ID + `workflow` 11 write ID + `form` 7 write ID, Gói W3-B)**: migrate 100% write + `employee` atomic batch `DIRECT` (`0` legacy call-sites); PASS **81/81** tests trên PostgreSQL 16 thật (`employee` 48/48, `form` 25/25, `workflow` 8/8) + package PASS 3/3; giữ **In Progress** chờ T3 (Wave 4) | HANDOFF-S21-032 (W3-B); DES-ARCH 0.12 §17.5–§17.9 |
| 0.5 | 2026-12-14 | Developer hoàn thành **Tranche T3 (`attendance` 35 write ID + `document-template` 27 write ID + `office-webapp` 6 write ID, Gói W4-A)**: migrate 100% write + `DIRECT` atomic transaction/optimistic lock (`0` legacy call-sites trên 9/9 plugin); PASS **159/159** tests trên PostgreSQL 16 thật (`attendance` 120/120, `office-webapp` 29/29, `document-template` 10/10) + package PASS 3/3; chuyển **In Review**, chờ QA trên `TR-S21-001` | HANDOFF-S21-033 (W4-A); DES-ARCH 0.12 §17; logs `S21-033_00/01/02` |
