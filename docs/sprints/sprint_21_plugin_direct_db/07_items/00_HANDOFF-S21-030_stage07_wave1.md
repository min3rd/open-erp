# Work Order Chặng 07 — Wave 1 (100% Phạm Vi Sprint 21)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | HANDOFF-S21-030 / Handoff (Work Order) / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Trạng thái / phiên bản / cập nhật | **Delivered — Wave 1 hoàn tất 4/4 gói (`W1-A`, `W1-B`, `W1-C`, `W1-D`)** / 1.1 / 2026-12-12 |
| Người giao / người nhận | `sdlc-pm` / `sdlc-developer` (4 gói song song không trùng write scope: `W1-A`, `W1-B`, `W1-C`, `W1-D`) |
| Baseline | Nhánh `feat/sprint-21-plugin-direct-db` + working tree Sprint 21; Design ready = **READY** (`REV-S21-001` **1.6 PASS**, 0 Critical/High/Medium, 4 Low `S-36`..`S-39`) |
| Input chuẩn | [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) **1.3** (Q1–Q14 + A1/A2/A3); [SOL-S21-001](../05_solutions/01_SOL-S21-001_plugin_direct_db_solution.md) **1.0**; [ADR-S21-001](../05_solutions/02_ADR-S21-001_plugin_db_access_model.md) **0.9**; [ADR-S21-003](../05_solutions/04_ADR-S21-003_protocol_disposition_rule_amendment.md) **1.2**; [DES-ARCH-S21-001](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) **0.12**; [DES-DB-S21-001](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) **0.12**; [DES-API-S21-001](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) **1.4**; [REV-S21-001](../09_review/01_REV-S21-001_independent_design_review.md) **1.6** |

## 1. Kế hoạch tổng thể Chặng 07 (Wave 1 → Wave 5) → Chặng 08 → Chặng 09

| Đợt | Gói song song (0 trùng write scope / 0 tranh chấp `target/`) | Item | Phụ thuộc / Mở khóa |
| :--- | :--- | :--- | :--- |
| **Wave 1** | **W1-A** SDK Facade Dual-Mode (`plugins/sdk/**`); **W1-B** 10 Contract Views & PII + `S-37`/`S-38` (`plugin/db/view/**` + 7 `plugin.json`); **W1-C** Form UI `PENDING` + i18n (`plugins/form/web/**`); **W1-D** CLI Migration Tooling (`tools/open-erp-cli/**`) | `TASK-625` (Part 1 SDK), `TASK-627`, `TASK-624`, `REFACTOR-9` | Mở khóa toàn bộ `TASK-625` T1–T3, `TASK-626` write migration, `AC-S21-04` |
| **Wave 2** | **W2-A** Core Cross-Plugin `CONF 1.3` (`M-12 B`, `S-33/34/35`, `OBS-05/07`) + Observability/Audit/Schedulers (`Prometheus`, `PLATFORM_ACCESS`, `OBS-01/02/03`); **W2-B** Migrate T1 Read+Write (`catalog`, `organization`, `in-app-notification`) + `catalog` S-30 legacy endpoint | `TASK-622` (finish), `TASK-630`, `TASK-625`/`626` (T1), `TASK-623` (catalog S-30) | Đóng `TASK-622`, `TASK-630`, `AC-S21-09/12`; 3/9 plugin DIRECT |
| **Wave 3** | **W3-A** Hạ tầng 100% (`PgBouncer` `session`+`auth_query` + `S-39`, `MinIO` S3 adapter + `S-36`, `Vault` KV v2, `postgres-replica` `5433` + `DEDICATED`); **W3-B** Migrate T2 Read+Write (`employee` + S-30 legacy, `workflow`, `form`) | `TASK-628`, `TASK-625`/`626` (T2), `TASK-623` (finish) | Đóng `TASK-628`, `TASK-623`; 6/9 plugin DIRECT; mở khóa `TASK-629` |
| **Wave 4** | **W4-A** Migrate T3 Read+Write (`attendance`, `document-template`, `office-webapp`); **W4-B** Plugin-side Backup/Restore/Health Client (`PluginDbHealthReporter`, `PluginDbBackupClient` TOC filter, `PluginDbRestoreClient`) + E2E 3-Container Harness (`T21-11`, `T21-08`) | `TASK-625`/`626` (T3 finish), `TASK-629` | 9/9 plugin DIRECT; đóng `TASK-625/626/629` |
| **Wave 5** | **W5-A** Full Local V11 Rollout 9/9 (`GATEWAY → SHADOW_READ → DIRECT → GATEWAY`) + `SAAS`/`SINGLE_COMPANY` regression + retirement switch check; **W5-B** Developer Guide & Deployment Guide/Runbook sync (`CONF 1.3`) + `check-docs.mjs` | `TASK-611`, `TASK-609`, `TASK-612`, `TASK-621` (E2E), `TASK-613`, `TASK-614` | Hoàn tất 100% Chặng 07 & `AC-S21-15` |
| **Chặng 08** | QA độc lập (`sdlc-qa`) chạy toàn bộ `TP-S21-001` trên infra thật + Browser Desktop/Mobile, cập nhật **một** `TR-S21-001` canonical (1.5) với ảnh/log nhúng | `TASK-618` | QA Sign-off **PASS** (0 Critical/High, 0 AC Blocked) |
| **Chặng 09** | PM DoD Gate (`REV-S21-002` PASS), cập nhật `READ-S21-001`, `task_board.md`, `work_log.md`, `changelog.md`, `check-docs.mjs` 0 errors → Commit & PR theo chỉ thị người dùng | `FEAT-71..74`, `REV-S21-002` | **Ready for Closure & PR** |

## 2. Chi tiết Work Order Wave 1

### Gói W1-A — `TASK-625` (Part 1: SDK Facade Dual-Mode)

- **Mục tiêu & AC:** Triển khai đầy đủ SDK contract tại `DES-ARCH-S21-001` 0.12 §17.5:
  1. `PluginSqlQuery(String sql, String countSql, List<Object> args, List<Object> countArgs, boolean write, boolean returnsRows)` kèm factory helpers rõ ràng.
  2. Overload trên `PluginDataAccess` và `PluginDataClient`:
     - `PluginQueryResult query(String queryId, PluginSqlQuery sql, Map<String, ?> gatewayParams, boolean primary)` (và overload `primary=false`).
     - `PluginQueryResult write(String queryId, PluginSqlQuery sql, Map<String, ?> gatewayParams)`.
  3. Cập nhật `GatewayPluginDataAccess` (chỉ gọi gateway theo `queryId`), `DirectPluginDataAccess` (chạy `PluginSqlQuery` qua `PluginDbClient`/`queryPage`/`queryMapsPrimary`, giữ nguyên 410 `PLUGIN_DATA_PROTOCOL_RETIRED` cho named-query cũ), `ShadowPluginDataAccess` (chạy cả gateway + direct SQL, trả kết quả gateway, so sánh hash/count và log/đếm `fallback`/`mismatch`), `PluginDataAccessRouter`.
  4. Bổ sung `PluginDbClient.queryPage(...)` & `PluginDbSession.queryPage(...)` trả `PageResult<T>(List<T> rows, long totalRows)` chạy page + count trên **cùng một connection**, giữ `maxRows` + timeout policy; và đảm bảo `queryMapsPrimary` hỗ trợ `RETURNING` cho write migration `TASK-626`.
  5. **Normalization parity** (`PluginDbClient.readRow`/`normalize`) khớp 100% `PluginDataExecutor.plain(Object)`: `Timestamp`/`OffsetDateTime`/`LocalDateTime`/`Instant` → ISO string; `LocalDate`/`Time`/`OffsetTime` → string; `byte[]` → Base64; `Array` → `List<String>`; `PGobject` → `getValue()`; `Number`/`Boolean`/`String` giữ nguyên.
- **Write scope:** `plugins/sdk/src/main/java/com/vn9melody/openerp/plugin/sdk/data/**`, `plugins/sdk/src/test/java/com/vn9melody/openerp/plugin/sdk/data/**`, cập nhật tiến độ mục triển khai SDK trong `docs/sprints/sprint_21_plugin_direct_db/07_items/TASK-625_direct_read_named_query_gap.md` (giữ `In Progress`, chưa đóng `TASK-625`).
- **Kiểm chứng bắt buộc:** `mvn -f plugins/sdk/pom.xml test` PASS trên PostgreSQL 16 thật (`openerp-postgres-primary`, không H2/mock), phủ `V-ARCH-47..53` mức SDK (normalization parity, `queryPage` count+page same connection, `RETURNING`, `GATEWAY`/`SHADOW_READ`/`DIRECT` routing, named-query 410); sau đó chạy `mvn -f plugins/pom.xml -pl sdk -DskipTests install` để cập nhật local repo cho Wave 2.

### Gói W1-B — `TASK-627` (10 Contract Views & PII Allowlists + `S-37`/`S-38`)

- **Mục tiêu & AC:** Triển khai đầy đủ `DES-DB-S21-001` 0.12 §7.4/§7.7 và `ADR-S21-001` 0.9 §2.6.2 cho `AC-S21-04`:
  1. Cập nhật `PluginDbContractCatalog.java` đủ **10 contract views v1.0** với danh sách cột tường minh (cấm `SELECT *`), `data_classification` (`NON_PII` / `PII`), và scope `TENANT_ONLY` vs `TENANT_OR_SYSTEM`:
     - `api_catalog_type_v` (`catalog.type`, `TENANT_OR_SYSTEM`, 18 cột gồm `tenant_id`)
     - `api_catalog_item_v` (`catalog.item`, `TENANT_OR_SYSTEM`, 18 cột gồm `tenant_id`, loại trừ `created_by`/`updated_by`)
     - `api_employee_identity_v` (`employee.identity`, 8 cột)
     - `api_employee_assignment_v` (`employee.assignment`, 11 cột)
     - `api_employee_profile_v` (`employee.profile`, PII, đúng 32 cột allowlist A2, bỏ draft `api_employee_document_v`)
     - `api_org_branch_v` (`organization.branch`, producer `org-structure`, 9 cột)
     - `api_org_department_v` (`organization.department`, producer `org-structure`, 9 cột)
     - `api_form_response_v` (`form.response`, PII, 11 cột gồm `responder_email`, `answers`, `entity_write_*`)
     - `api_form_file_v` (`form.file`, 9 cột)
     - `api_workflow_instance_v` (`workflow.instance`, 10 cột, loại trừ `context`/`idempotency_key`)
  2. Cập nhật `PluginDbContractViewService.java`:
     - **`S-37` bắt buộc:** với `TENANT_OR_SYSTEM`, sinh điều kiện `WHERE public.op_plugin_tenant() IS NOT NULL AND (<alias>.tenant_id IS NULL OR <alias>.tenant_id = public.op_plugin_tenant())` để role bị revoke/rogue luôn nhận 0 dòng.
     - Thực thi `DROP VIEW IF EXISTS ...; CREATE VIEW ... WITH (security_barrier = true) AS SELECT ...; ALTER VIEW ... OWNER TO openerp_meta; REVOKE ALL ... FROM PUBLIC;` + re-grant `SELECT` cho mọi `<consumer_schema>_app` `ACTIVE` (tránh `SQLSTATE 42P16` khi mở rộng cột).
  3. **`S-38` bắt buộc:** cập nhật `cross_plugin_reads` trong `plugins/{form,attendance,document-template,catalog,organization,workflow,employee}/plugin.json` dùng tên contract dạng gạch dưới (`^[a-z][a-z0-9_]{1,119}$` khớp `PluginManifest.CONTRACT_PATTERN`).
- **Write scope:** `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/db/view/**`, `src/backend/src/test/java/com/vn9melody/openerp/modules/plugin/db/view/**`, `src/backend/src/test/java/com/vn9melody/openerp/modules/plugin/data/PluginManifestSchema21Test.java` (nếu cần), `plugins/{form,attendance,document-template,catalog,organization,workflow,employee}/plugin.json`, `docs/sprints/sprint_21_plugin_direct_db/07_items/TASK-627_cross_plugin_contract_view_pii_gap.md`.
- **Kiểm chứng bắt buộc:** Chạy JUnit tests phủ `V-DB-627-01..06` + `PluginManifestSchema21Test` + `PluginAdminServiceManifestValidationTest` trên PostgreSQL 16 thật (dùng `-Dquarkus.http.test-port=18091`), không H2/mock.

### Gói W1-C — `TASK-624` (Form UI `entity_write_status = 'PENDING'` + i18n)

- **Mục tiêu & AC:** Cập nhật `plugins/form/web/src/app/form.model.ts`, `form-screen.component.ts`, `form-screen.component.html`, và đầy đủ 13 file i18n trong `plugins/form/web/src/i18n/*.json` để hỗ trợ đầy đủ `entity_write_status = 'PENDING'` (cùng `'OK'` / `'FAILED'` / `'SKIPPED'`), hiển thị rõ trạng thái xử lý bất đồng bộ, tuân thủ 100% i18n, Zero-Emoji, Stable Element ID (`form-responses-entity-write-status-...`), không thêm modal, không viết `.spec.ts`.
- **Write scope:** `plugins/form/web/**`, `docs/sprints/sprint_21_plugin_direct_db/07_items/TASK-624_form_pending_entity_write_ui.md`.
- **Kiểm chứng bắt buộc:** `npm run form:ui:build` PASS (0 errors); kiểm đủ key i18n trên cả 13 file locale; kiểm Zero-Emoji và Stable Element ID.

### Gói W1-D — `REFACTOR-9` (CLI Migration Tooling Checksum/Rollback)

- **Mục tiêu & AC:** Hoàn thiện `tools/open-erp-cli` cho metadata migration chuẩn Sprint 21 (`rollback_file`, `rollback_checksum` SHA-256 normalized CRLF→LF/strip BOM prefix `sha256:`, `destructive`, `requires_backup`) trong manifest validator, scaffold/template, và command `upgrade`/`rollout` theo `DES-DB-S21-001` §10.1–§10.4.
- **Write scope:** `tools/open-erp-cli/**`, `docs/sprints/sprint_21_plugin_direct_db/07_items/REFACTOR-9_migration_tooling_checksum_rollback.md`. (KHÔNG sửa `plugins/*/plugin.json` để tránh xung đột với `W1-B`).
- **Kiểm chứng bắt buộc:** `npm test` tại `tools/open-erp-cli` PASS 100%, bổ sung test case cho rollback file/checksum normalized/destructive/requires_backup fail-closed.

## 3. Ràng buộc chung cho mọi gói Wave 1

- Môi trường shell là Windows PowerShell 5.1 (không dùng `&&`/`||`, dùng `;` và kiểm `$LASTEXITCODE`).
- Chỉ sửa file trong đúng write scope được giao; không sửa `CONF`, `DES`, `TR-S21-001`, `READ-S21-001`, hoặc file của gói khác.
- Không tuyên bố `Done`/`QA Pass`; chuyển item xong sang `In Review` (riêng `TASK-625` giữ `In Progress` vì còn phần plugin call-site T1–T3).
- KHÔNG chạy `git commit`/`git push`.

## 4. Kết quả bàn giao thực tế Wave 1 (2026-12-12)

| Gói | Item | Trạng thái item | Kiểm chứng thực tế | Ghi chú / chuyển tiếp Wave 2 |
| :--- | :--- | :--- | :--- | :--- |
| **W1-A** | `TASK-625` (Part 1 SDK Facade) | `In Progress` (v0.4) | `mvn -f plugins/sdk/pom.xml test`: **46/46 PASS** trên PG16 thật (`PluginDualModePostgresIntegrationTest` 8/8 `V-ARCH-47..53`); `mvn -f plugins/pom.xml -pl sdk -DskipTests install`: **PASS** | Đã cài `plugin-sdk-1.0.0` local repo; mở khóa T1–T3 (`TASK-625`/`TASK-626`) |
| **W1-B** | `TASK-627` (10 Contract Views + `S-37`/`S-38`) | `In Review` (v0.4) | `mvn -f src/backend/pom.xml -Dquarkus.http.test-port=18091 ... test`: **36/36 PASS** trên PG16 + Redis thật (`V-DB-627-01..06`, 9/9 manifest validation PASS) | Ghi nhận 2 hạng mục ngoài write scope W1-B chuyển `W2-A`: (1) đồng bộ `PluginDbSecurityFailClosedTest` với PII `CONF 1.3` A2 & `TENANT_OR_SYSTEM`; (2) bỏ qua self-export trong `PluginDbDataAccessModeService.assertContracts` |
| **W1-C** | `TASK-624` (Form UI `PENDING` + i18n) | `In Review` (v0.3) | `npm run form:ui:build`: **PASS** (0 errors); 13/13 locale (328 keys/file, 0 emoji, 0 `.spec.ts`); `node scripts/audit-shared-ids.mjs`: **PASS** | Chờ QA Dual-Mode Browser Testing (Desktop `>= 1280px` & Mobile `390x844`) ở Chặng 08 |
| **W1-D** | `REFACTOR-9` (CLI Migration Tooling) | `In Review` (v0.2) | `npm test` (`tools/open-erp-cli`): **21/21 PASS**; `open-erp validate` trên 9/9 plugin monorepo: **9/9 PASS** | Hết `Blocked`; sẵn sàng QA kiểm chứng |

