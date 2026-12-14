# TR-S21-001 — Báo cáo kiểm thử Sprint 21: Plugin tự kết nối CSDL

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TR-S21-001 / Test Report / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Trạng thái / phiên bản / cập nhật | **PASS — QA sign-off** / **1.6** / 2026-12-14 (1.0–1.5 giữ nguyên; **1.6 retest BUG-329 sau W9:** clone tenant cũ `1.0.1=28ef…` boot Core hiện hành → V1.0.2 áp dụng, 0 mismatch, 16/16 policy `op_plugin_tenant()`, DIRECT 6 row/3 ACTIVE, unbound 0; fresh install GUC unset + grant chỉ `SELECT(id)`; document-template 16/16, Core targeted 41/41, T21 3-container PASS; **BUG-328/329 Resolved theo QA**; 1.5 từng FAIL/Blocked vì BUG-329) |
| Owner / tester / reviewer | `sdlc-qa` / QA chạy độc lập trên nhánh `feat/sprint-21-plugin-direct-db` commit `bd8b9f4b` + working tree W9 chưa commit; retest 1.5/1.6 ngày 2026-12-14 / PM `sdlc-pm` review sau |
| Baseline | Nhánh `feat/sprint-21-plugin-direct-db` `bd8b9f4b6989b26ebf32659e6e67138d3133d8bd` + working tree Sprint 21 (chưa commit, gồm D-20/D-21 và BUG-328 fix); docs CONF-S21-001 1.3, REV-S21-001 1.6, DES-ARCH/DES-DB 0.12, DES-API 1.4; `HANDOFF-S21-035` 1.1, **`HANDOFF-S21-039` 1.0 (W9)**; `BUG-326/327` Resolved, **`BUG-328/329` Resolved theo QA retest 1.6**; TASK-611/621/622/623/629 In Review (PM chuyển sau DoD) |
| Môi trường | Windows 10 Pro 19045; JDK 21.0.12.1 (Temurin); Maven 3.9.12; Node 24.15.0; PostgreSQL 16.16 thật (`openerp-postgres-primary`); Redis 7.2 thật; Kafka 7.6.0 thật; MinIO/Vault thật; Chrome/agent-browser 0.41.0. **QA 1.5:** Core targeted dùng HTTP `18081`/gRPC `19001`, Redis DB index 4, DB `openerp_test`; observability dùng `18082`/`19002`, Redis index 6; plugin tests dùng PostgreSQL `openerp_dev` + schema tạm; E2E Q13 port `18180/19190`, T21 `18280/18291/18292`; DB clone disposable `openerp_qa_s21_15_v11b`, `openerp_qa_s21_15_upgrade`; dev web `localhost:4200` + backend `8088` cho browser regression. **QA 1.6:** clone `openerp_qa_s21_16_upgrade` từ `openerp_s21v11r2`; Core boot HTTP `18091`/gRPC `19091`/Redis index 5; Core targeted `18081`/`19001`/Redis 4; T21 `18280/18291/18292`; DB `openerp_test`; DB clone đã drop sau test |
| Tenant / tài khoản / role | Tenant `815326cf-1a59-4c18-bb70-605399d6c6d8` (`Integration Tenant`) + tài khoản tenant admin `integration@example.com` trên dev web (password không ghi vào TR/log); tenant/plugin disposable do test tạo; plugin service token do `JwtTokenService`/helper sinh, không lưu token vào evidence |
| Báo cáo canonical | **File này là TR duy nhất của Sprint 21**; mọi retest cập nhật cùng file, tăng version |
| Đọc trước / đọc tiếp | [TP-S21-001](./01_TP-S21-001_plugin_direct_db_qa_plan.md) 1.0; [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) 1.3; [DES-UI-S21-001](../06_designs/ui/01_DES-UI-S21-001_plugin_db_admin_ui.md) 0.8 (N/A); [HANDOFF-S21-035](./00_HANDOFF-S21-035_qa_retest_1_5.md) 1.1; **HANDOFF-S21-040 1.0** ([retest 1.6](./00_HANDOFF-S21-040_qa_retest_1_6.md)); [HANDOFF-S21-039](../07_items/00_HANDOFF-S21-039_bug329_migration_immutability_upgrade.md) 1.0; [HANDOFF-S21-018](./00_HANDOFF-S21-018_qa_bug326_retest.md) 1.0; [HANDOFF-S21-022](./00_HANDOFF-S21-022_qa_retest_design_recheck.md) 1.2; [HANDOFF-S21-026](../07_items/00_HANDOFF-S21-026_cross_plugin_security_and_route_remediation.md) 1.0 / [REV-S21-001](../09_review/01_REV-S21-001_independent_design_review.md) 1.6, `BUG-326`, `BUG-327`, `BUG-328`, `BUG-329` |

> **Quy tắc bất biến:** chỉ một TR canonical cho Sprint 21. Mọi lần chạy lại/retest/sửa UI cập nhật **file này**, tăng version, giữ lịch sử Fail/Blocked; không tạo report thứ hai. Ảnh nghiệm thu nằm trong `08_testing/evidence/` và được nhúng đầy đủ trong mục 5 (F-07/F-07b) và index mục 9.

## 1. Tóm tắt và verdict

**Verdict: PASS — QA sign-off (1.6).** Retest 1.6 ngày 2026-12-14 trên baseline `feat/sprint-21-plugin-direct-db` `bd8b9f4b` + working tree W9 (`HANDOFF-S21-039`) đã tái lập đúng kịch bản fail 1.5 trên PostgreSQL 16.16 thật: clone DB tenant cũ `openerp_s21v11r2` giữ history `1.0.1 = sha256:28ef…` và 16 policy legacy; boot Core build hiện hành với manifest onprem hiện hành → `PLUGIN_CATALOG_SEED_OK`, `PluginMigrationExecutor` áp đúng **1 migration (V1.0.2)**, **0** `PLUGIN_MIGRATION_CHECKSUM_MISMATCH`, 16/16 policy `public.op_plugin_tenant()`, DIRECT bound role không GUC đọc **6 row/3 ACTIVE**, GUC spoof vẫn 6 row, unbound 0 row. Fresh install document-template qua Core executor với GUC tenant **không set** PASS; `information_schema.role_column_grants` chỉ có `SELECT(id)` trên `public.tenants` cho owner/provisioner (0 table grant, không cột khác). `document-template` **16/16**; Core targeted **41/41**; **T21 3-container E2E PASS**. **BUG-328/329 đạt điều kiện Resolved theo QA**; **AC-S21-06/13 Pass**; **0 Critical/High mở**. UI không đổi nên tái sử dụng 11 ảnh 1.5 (ghi rõ tại F-07b); đây là PASS có phạm vi retest, không tuyên bố DoD/Closure.

Bối cảnh 1.5 (giữ lịch sử): verdict khi đó **FAIL — Blocked** vì BUG-329 High — `V1.0.1` bị sửa nội dung không bump version, checksum drift `28ef…`→`a704…`, upgrade tenant cũ fail-closed `PLUGIN_MIGRATION_CHECKSUM_MISMATCH: 1.0.1`, bootstrap bỏ qua document-template và V1.0.2/BUG-328 không được áp dụng. W9 đã revert `V1.0.1` byte-identical `28ef…`, thêm Core `V11.0.5` grant column-level `SELECT(id)` trên `public.tenants`, `TenantDatasourceService.grantTenantLookup`, và `PluginMigrationExecutor` set `app.current_tenant_id` + `continue` sau checksum match.

| Kết quả | Giá trị |
| :--- | :--- |
| Tổng số flow | 7 (F-01…F-07) |
| Pass / Fail / Blocked / Not Run | **7 / 0 / 0 / 0** — F-03 và F-05 Pass sau retest 1.6 |
| AC Pass / Blocked / Fail / Not Run | **16 / 0 / 0 / 1 (N/A UI)** — AC-S21-06/13 Pass; AC-S21-16 N/A theo DES-UI |
| Critical / High mở | **0** — BUG-326/327/328/329 Resolved theo QA (BUG-328/329 đạt tại retest 1.6) |
| Medium / Low mở | OBS-01…OBS-09 (không tạo bug file; owner/backlog ghi mục 6.2/8) |
| Baseline/build đã kiểm | `bd8b9f4b` + working tree W9; document-template 16/16; Core targeted 41/41; T21 3-container PASS; các suite 1.5 (SDK 58, 9 plugin 282, Core 84, observability 3) giữ nguyên bằng chứng, không chạy lại toàn bộ trong lượt retest hẹp |
| Test tự động | **57 test PASS trong retest 1.6** (document-template 16 + Core targeted 41), 0 failure/error/skip; cộng **427 test PASS của 1.5** (không chạy lại) và T21 harness PASS |
| SQL assertion / DB proof | Upgrade history `1.0.0/1.0.1=28ef/1.0.2=34ea`; 16/16 policy `op_plugin_tenant()`, 0 legacy; DIRECT bound 6 row/3 ACTIVE, GUC spoof inert, unbound 0; fresh install GUC unset; grant chỉ `SELECT(id)` |
| Browser | Tái sử dụng 11 ảnh 1.5 (UI không đổi): desktop 1440×900 + mobile 390×844, 0 page/console error, overflow 0; OBS-04 giữ nguyên |

## 2. Phạm vi và truy vết AC

| AC | Business flow | Kịch bản/TC | Kết quả | Bằng chứng |
| :--- | :--- | :--- | :--- | :--- |
| AC-S21-01 | F-01 | TC-01/02/03: contract 1.0, secret store, no-store, redaction, no hardcode | **Pass** | `evidence/logs/01-credential-secret-settings.log`; §5.1 |
| AC-S21-02 | F-02 | TC-06: cross-tenant đọc/ghi, GUC spoof, connection reuse; retest BUG-326 xác nhận không ghi chéo tenant qua cross-plugin write | **Pass** | `03-package-e-db-checks.log`; `04-security-contract-view.log`; `19-bug326-retest.log`; §5.2/§4.3 |
| AC-S21-03 | F-02 | TC-07: role attributes, base table/Core/plugin khác denied, SET ROLE denied | **Pass** | `07-wave1-db-checks.log` S21A01/A07/A08; §5.2 |
| AC-S21-04 | F-02 | TC-10/19: 10 contract view `api_*_v` (catalog 2, employee 3, org 2, form 2, workflow 1) trong 9 manifest 2.1; A2 PII allowlist `api_employee_profile_v`/`api_form_response_v`; plugin tests dual-mode/contract view PASS | **Pass** | 9 `plugin.json`; `S21-035_02_plugin_tests.log`; `S21-038_00`; §4.5 |
| AC-S21-05 | F-01 | TC-04/05: issue/rotate/revoke, new connection fail, audit, secret delete | **Pass** | `01-credential-secret-settings.log`; §5.1; residual expiry job mục 8 |
| AC-S21-06 | F-03 | TC-11/12 migration/checksum/lock/rollback Pass; **upgrade tenant cũ retest 1.6 Pass**: clone history `1.0.1=28ef…` boot Core hiện hành → áp đúng V1.0.2, 0 `PLUGIN_MIGRATION_CHECKSUM_MISMATCH`, 16/16 policy `op_plugin_tenant()`; fresh install GUC unset + grant tối thiểu | **Pass** | `S21-040_01_upgrade_checksum.log`; `S21-040_04_core_targeted.log`; `S21-040_05_fresh_install_grants.log`; §4.6 |
| AC-S21-07 | F-02/03 | TC-08/11/12: runtime DDL denied; DDL chỉ migration Core | **Pass** | `03-package-e-db-checks.log`; `04-security-contract-view.log`; §5.2/5.3 |
| AC-S21-08 | F-01/02 | TC-03/09: SQL/ORM parameterized, injection bind, allowlist identifier | **Pass** | `02-sdk-tests.log` (16 direct case); §5.1/5.2 |
| AC-S21-09 | F-02 | TC-09: quota/timeout/row limit Pass; Prometheus metric `/q/metrics` + 7 alert rules `prometheus-plugin-db-alerts.yml`; `PluginDbObservabilityAndPlatformAuditTest` PASS (1.5) | **Pass** | `02-sdk-tests.log`; `S21-035_11_observability.log`; `deployments/observability/prometheus-plugin-db-alerts.yml`; §4.5 |
| AC-S21-10 | F-01/02 | TC-03/09: primary write, replica read, read-after-write, replica fallback, strict replica | **Pass** | `02-sdk-tests.log`; §5.2 (DEDICATED Not Run) |
| AC-S21-11 | F-04 | TC-16: Core aggregate/stale/spoof Pass; plugin-side health client SDK `PluginDbHealthReporterIntegrationTest` 5/5; Q13 health push → aggregate UP → stale UNKNOWN PASS | **Pass** | `05-backup-restore-health.log`; `S21-035_01_sdk_tests.log`; `S21-035_09_q13_e2e.log`; §4.5 |
| AC-S21-12 | F-01…F-04 | TC-01/04/05/10/13: audit append-only, credential/DDL/contract actions Pass; BUG-326 audit DENY Pass; M-11 audit DENY producer/field không value/PII; **1.5** `PluginDbObservabilityAndPlatformAuditTest` xác nhận `PLATFORM_ACCESS` app-layer audit + metric, Core-read log sink `log_statement='all'`/`application_name`; secret/PII scan mới 0 match | **Pass** | `04-security-contract-view.log`; `19-bug326-retest.log`; `S21-035_11_observability.log`; `S21-035_04_secret_scan.log`; §4.5 |
| AC-S21-13 | F-05 | TC-17/18/19: 9/9 manifest 2.1 `DIRECT`, T21-01…15 Pass; **1.6** upgrade tenant cũ áp V1.0.2 → document-template DIRECT parity 6 row/3 ACTIVE, unbound 0; T21 3-container E2E PASS; retirement switch/regression giữ 1.5 | **Pass** | `S21-040_01`; `S21-040_02_bug328_direct_parity.log`; `S21-040_06_t21_e2e.log`; `S21-035_10d`; §4.6/§5.3 |
| AC-S21-14 | F-04 | TC-13/14/15/16: Core backup/restore/proof/drill/production/health Pass; plugin-side client SDK MinIO `PluginDbBackupRestoreMinioIntegrationTest` 2/2 + health 5/5; **Q13 E2E 1.5 PASS** (MinIO upload/verify, drill, production restore + contract view) | **Pass** | `S21-035_09_q13_e2e.log`; `S21-035_01_sdk_tests.log`; `05-backup-restore-health.log`; §4.5 |
| AC-S21-15 | F-06 | TC-20: ADR-003 Accepted, AGENTS #24/§2.7, guides, check-docs; 1.6 `check-docs` PASS 51 file/1885 link/666 item/0 error | **Pass** | `10-check-docs.log`; `14-check-docs-after-trtp.log`; `S21-035_12_check_docs.log`; `S21-040_08_check_docs.log`; §5.6 |
| AC-S21-16 | F-07 | TC-21/22/23: **N/A** — Sprint 21 không có UI plugin DB (DES-UI 0.8); browser regression UI hiện hữu ghi F-07 | **Not Run** (N/A theo DES-UI) | F-07; DES-UI 0.8 N/A |
| AC-S21-17 | Toàn bộ | TR canonical 1.6, ảnh 14–24 giữ nguyên (UI không đổi), E2E PG/Redis/Kafka/MinIO thật, upgrade/DIRECT/no-leak, secret/PII scan mới 0 | **Pass** | Toàn bộ TR + `evidence/**`; `S21-040_07_secret_scan.log` |

## 3. Môi trường, baseline và dữ liệu

- **Baseline git:** `86198b68da7e709cc3ff4e999d365e0403bba03c` (develop) + working tree Sprint 21 chưa commit; không commit trong lượt QA. Docs: READ 1.10, CONF 1.1, SOL/ADR/DES 0.8, **ADR-S21-003 1.0**, **DES-API 1.0**, REV 1.3; `BUG-326` 0.3; HANDOFF-S21-015/017/018 1.0.
- **Retest BUG-326 (1.3):** code `InternalCrossPluginWriteResource`, `CrossPluginWriteService`, `CrossPluginWriteCode`, `CrossPluginWritePayloadKey`, test `CrossPluginWriteInternalResourceTest` trên working tree chưa commit; Kafka topic `openerp.events` được xóa/tạo lại (1 partition) trước lần chạy sạch để loại backlog test cũ — xem OBS-07.
- **Retest 1.4 (2026-12-09):** baseline `86198b68` + working tree; code TASK-621/622/623 + HANDOFF-S21-026 chưa commit; DB disposable `openerp_qa_s21_14`, Redis DB index 3, HTTP test port 18098/18096; plugin tests dùng `openerp_dev` schema tạm random. Một tiến trình Maven khác đang chạy trên `openerp_test`/Kafka mặc định khi bắt đầu; QA dùng DB/Redis index riêng và làm sạch `openerp.events`/`openerp.events.dlq` trước Kafka test. Không H2/mock.
- **Retest 1.5 (2026-12-14):** nhánh `feat/sprint-21-plugin-direct-db` `bd8b9f4b` + working tree (D-20/D-21 + BUG-328, chưa commit). SDK/9 plugin/Core targeted/observability chạy trên PostgreSQL 16.16 + Redis 7.2 thật; Core targeted dùng HTTP `18081`, gRPC `19001`, Redis DB index 4; observability dùng `18082`/`19002`, Redis index 6; Q13 dùng `18180/19190` + MinIO `9000`; T21 dùng `18280/18291/18292` + Kafka `9092`; DB clone disposable `openerp_qa_s21_15_v11b` (V1.0.2 áp thủ công để đối chứng parity) và `openerp_qa_s21_15_upgrade` (giữ history cũ để tái hiện lỗi upgrade). Browser dùng dev web `localhost:4200` + backend `localhost:8088` (DB `openerp_dev`, tenant `815326cf`).
- **Retest 1.6 (2026-12-14):** nhánh `feat/sprint-21-plugin-direct-db` `bd8b9f4b` + working tree W9 (`HANDOFF-S21-039`, chưa commit). Clone DB disposable `openerp_qa_s21_16_upgrade` từ `openerp_s21v11r2` (0 connection), giữ nguyên history `1.0.0`/`1.0.1 = sha256:28ef…` và 16 policy legacy `app.tenant_id` trước khi boot. Core build hiện hành `src/backend/target/quarkus-app` (W9 rebuild 12:35) boot với `QUARKUS_PROFILE=dev`, `QUARKUS_FLYWAY_OUT_OF_ORDER=true`, HTTP `18091`, gRPC `19091`, Redis DB index 5, `OPENERP_PLUGIN_RUNTIME_MODE=inprocess` + bundle manifest hiện hành `08_testing/evidence/S21-040_onprem-bundle.json` (sinh từ `plugins/*/plugin.json` bằng cùng thuật toán `scripts/onprem/build-backend-bundle.mjs`, để mô phỏng `OnpremPluginCatalogSeeder` refresh manifest trên image nâng cấp); DB disposable, dọn sau. Lần boot đầu QA thiếu `OPENERP_SECURITY_AES_KEY`/`OPENERP_PLUGIN_DB_BACKUP_ROOT`/`OPENERP_PLUGIN_DB_RESTORE_DRILL_DATABASE` nên Quarkus dừng trước khi start — lỗi môi trường QA, không phải sản phẩm; lần chạy đúng có đủ 3 giá trị. Plugin tests dùng PostgreSQL `openerp_test` + `openerp_dev` schema tạm; Core targeted HTTP `18081`/gRPC `19001`, Redis DB 4; T21 dùng `18280/18291/18292` + Kafka thật.
- **Hạ tầng thật:** PostgreSQL `postgres:16-alpine` server 16.16 (container `openerp-postgres-primary`, `localhost:5432`); Redis `redis:7.2-alpine` (`openerp-redis`, `localhost:6379`); Kafka `confluentinc/cp-kafka:7.6.0` (`openerp-kafka`, `localhost:9092`); MinIO/Vault thật cho Q13/secret storage.
- **DB dùng kiểm thử:** `openerp_test` (shared test DB, Flyway V11.0.3); các DB disposable `openerp_test_s21`, `openerp_test_s21e`, `openerp_test_s21f`, `s21_dev_g`, `s21_dev_s26`, `sdk_s21_*` do test/harness tạo và cleanup. **Không dùng H2/mock DB.**
- **Dữ liệu:** tenant/plugin disposable với schema `tenant_<id8>_<plugin>`, role `_app/_owner/_backup`, reader, login `pdb_*`; fixture migration `plugin_schema_history`/`plugin_migration_run`; artifact backup filesystem `backup.dump` + `manifest.json`, key/attestation; outbox `event_outbox`/`event_consumer_retry`; 9 plugin onprem tenant `Open ERP`.
- **Công cụ:** Maven/JUnit 5 + RestAssured + QuarkusTest; SDK Hikari/JDBC; SQL harness `scripts/qa/s21/run_package_e_checks.sh`, `src/backend/src/test/resources/s21/run_wave1_db_checks.sh`, `run_s26_db_checks.sh`; Chrome qua `agent-browser` (CDP), viewport desktop 1440×900, mobile 390×844; `agent-browser errors/console` để đếm lỗi.
- **Giới hạn 1.5:** MinIO/Vault/Kafka/Redis thật đã dùng cho Q13/T21; **PgBouncer transaction pooling**, **postgres-replica routing**, **DEDICATED DB runtime** và **9/9 plugin HTTP runtime đầy đủ** chưa chạy lại trong lượt này — chỉ đối soát `S21-034_03` (8/9 HTTP + document-template 0 row pre-fix) và chứng minh RLS document-template ở DB/test. HTTP DIRECT parity sau fix bị chặn bởi fixture credential hết hạn/clone control-plane, không dùng làm Pass; ghi Blocked/Not Run, không suy diễn.

## 4. Kết quả kiểm thử tự động (backend/SDK/CLI thật)

### 4.1. Ma trận lệnh và kết quả

| # | Lệnh | Kết quả | Log |
| :--- | :--- | :--- | :--- |
| 1 | `mvn -f src/backend/pom.xml -DskipTests -q compile` | exit 0, BUILD SUCCESS | `evidence/logs/00-compile.log` |
| 2 | `mvn -f src/backend/pom.xml test -Dtest=PluginDbSecretStoreTest,PluginDbSettingsGateTest,PluginDbCredentialLifecycleTest` | **15/15 PASS**, 0 skip | `evidence/logs/01-credential-secret-settings.log` |
| 3 | `mvn -f plugins/sdk/pom.xml test` | **35/35 PASS**, gồm direct suite 16/16 trên PostgreSQL thật | `evidence/logs/02-sdk-tests.log` |
| 4 | `bash scripts/qa/s21/run_package_e_checks.sh` | **PACKAGE_E_RESULT=PASS** | `evidence/logs/03-package-e-db-checks.log` |
| 5 | `mvn ... -Dtest=PluginDbSecurityFailClosedTest,PluginDbContractViewServiceTest` | **13/13 PASS** | `evidence/logs/04-security-contract-view.log` |
| 6 | `mvn ... -Dtest=PluginDbRestorePgTest,PluginDbBackupProofPgTest,PluginDbHealthPgTest` | **13/13 PASS** | `evidence/logs/05-backup-restore-health.log` |
| 7 | `mvn ... -Dtest=PluginDbDtoSerializationTest,PluginDbApiTemplateTest,PluginDbContractCatalogTest` | **18/18 PASS** | `evidence/logs/06-dto-contract.log` |
| 8 | `bash src/backend/src/test/resources/s21/run_wave1_db_checks.sh` | **WAVE1_RESULT=PASS** S21A01–A16 | `evidence/logs/07-wave1-db-checks.log` |
| 9 | `bash src/backend/src/test/resources/s21/run_s26_db_checks.sh` | **S26_RESULT=PASS** | `evidence/logs/08-s26-audit-action.log` |
| 10 | `mvn ... -Dtest=CrossPluginWriteOutboxTest,CrossPluginWriteOutboxDisabledTest,CrossPluginWriteConsumerTest,CrossPluginWriteInternalResourceTest,CrossPluginWriteKafkaTest` | **27/27 PASS**, Kafka thật | `evidence/logs/09-eventhub-kafka.log` |
| 11 | `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs` | **PASS** 51 file, 1852 link, 0 error | `evidence/logs/10-check-docs.log` |
| 12 | `mvn -f plugins/pom.xml -DskipTests -q package` | **PASS** 9/9 `quarkus-run.jar` | `evidence/logs/11-plugin-package.log` |
| 13 | `npm --prefix tools/open-erp-cli test` | **15/15 PASS** | `evidence/logs/12-cli-tests.log` |
| 14 | `mvn ... -Dtest=PluginManifestSchema21Test,PluginAdminServiceManifestValidationTest` | **18/18 PASS** | `evidence/logs/13-manifest-tests.log` |

Tổng: **139 JUnit backend/SDK + 15 CLI = 154 test PASS**, 0 failure/error/skip.

### 4.2. Trích log then chốt

```text
[INFO] Tests run: 7, Failures: 0, Errors: 0, Skipped: 0 -- PluginDbCredentialLifecycleTest
[INFO] Tests run: 5, Failures: 0, Errors: 0, Skipped: 0 -- PluginDbSecretStoreTest
[INFO] Tests run: 3, Failures: 0, Errors: 0, Skipped: 0 -- PluginDbSettingsGateTest
[INFO] Tests run: 15, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

```text
[INFO] Tests run: 16, Failures: 0, Errors: 0, Skipped: 0 -- PluginDbDirectIntegrationTest
[INFO] Tests run: 7, Failures: 0, Errors: 0, Skipped: 0 -- PluginDataFacadeTest
[INFO] Tests run: 35, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

```text
S21A01_ROLE_ATTRIBUTES=PASS
S21A06_RLS_TENANT_ISOLATION=PASS
S21A07_PLUGIN_ROLE_DENIAL=PASS
S21A08_CONTROL_ROLE_BOUNDARY=PASS
S21A09_AUDIT_APPEND_ONLY=PASS
S21A13_PROVISIONER_LOGIN_CHAIN=PASS
S21A15_DDL_AND_ROLE_DENIAL=PASS
S21A99_WAVE1_DB_CHECKS=PASS
WAVE1_RESULT=PASS
```

```text
S21E_VIEWS_SECURITY_AUDIT=PASS
EXPECTED_DENIED_OK: plugin DDL in producer schema (rc=1)
EXPECTED_DENIED_OK: plugin SET ROLE other tenant reader (rc=1)
EXPECTED_DENIED_OK: plugin SET SESSION AUTHORIZATION (rc=1)
EXPECTED_DENIED_OK: plugin audit UPDATE (rc=1)
S21E99_PACKAGE_E_DB_CHECKS=PASS
PACKAGE_E_RESULT=PASS
```

```text
[INFO] Tests run: 27, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
2026-12-08 ... CrossPluginWriteKafkaTest ... dlq_published=true
```

> Các dòng `ERROR ... moved to DLQ` trong log eventhub là **test case DLQ chủ đích**, không phải test fail; JUnit 27/27 PASS và BUILD SUCCESS.

### 4.3. Retest BUG-326 — 2026-12-09 (TR 1.3)

**Mục tiêu:** kiểm chứng độc lập hotfix BUG-326 sau `HANDOFF-S21-015` và đối soát `HANDOFF-S21-017` / ADR-S21-003 1.0 §2.2.4 / DES-API 1.0 §3.1; không sửa code/design. Chạy trên PostgreSQL 16.16, Redis 7.2, Kafka 7.6.0 thật; không H2/mock. Baseline `develop` `86198b68` + working tree Sprint 21 chưa commit.

| # | Lệnh | Kết quả | Log |
| :--- | :--- | :--- | :--- |
| 1 | `mvn -f src/backend/pom.xml -Dtest='CrossPluginWriteInternalResourceTest,CrossPluginWriteOutboxTest,CrossPluginWriteConsumerTest' test` | **30/30 PASS**, exit 0 (Internal 14, Outbox 7, Consumer 9) | `evidence/logs/19-bug326-retest.log` |
| 2 | `mvn -f src/backend/pom.xml -Dtest='CrossPluginWriteKafkaTest,CrossPluginWriteOutboxDisabledTest' test` (lần đầu) | **Fail 1/2** — Kafka `expected: <1> but was: <3>` do backlog topic cũ; OutboxDisabled 1/1 PASS; exit 1 | `evidence/logs/20-bug326-kafka-retest.log` |
| 3 | Xóa/tạo lại topic `openerp.events` (1 partition) rồi chạy lại lệnh 2 | **2/2 PASS**, exit 0 (Kafka 1/1, OutboxDisabled 1/1) | `evidence/logs/21-bug326-kafka-retest-clean.log` |

**Kiểm chứng hành vi (JUnit/RestAssured gọi endpoint thật; assert trực tiếp PostgreSQL):**

| Tình huống | Kỳ vọng | Thực tế / test | Kết quả |
| :--- | :--- | :--- | :--- |
| JWT tenant A/plugin `form` + `X-Tenant-Id` tenant B | 403 `CROSS_PLUGIN_WRITE_TENANT_MISMATCH`; audit tenant A/plugin form; không outbox tenant B | `tenantHeaderSpoofRejected`: 403 đúng mã; `singleDeniedAudit()` tenant A/plugin form, `step=REQUEST_DENIED`, `result=FAILED`, `decision=DENY`, reason `TENANT_HEADER_MISMATCH`; `outboxCount()=0`, `outboxCountForTenant(B)=0` | **Pass** |
| JWT plugin `form` + `X-Plugin-Key` plugin khác (`employee`) | 403 `CROSS_PLUGIN_WRITE_SOURCE_MISMATCH`; audit identity JWT; không outbox | `sourceHeaderSpoofRejected`: 403 đúng mã; audit tenant A/plugin form, reason `SOURCE_HEADER_MISMATCH`; không outbox tenant A | **Pass** |
| Fanout token, không JWT | 403 `CROSS_PLUGIN_WRITE_FANOUT_FORBIDDEN`; audit `tenant_id=null`/`plugin_key=unauthenticated`; không outbox | `fanoutTokenRejected`: 403 đúng mã; audit null/`unauthenticated`, reason `FANOUT_TOKEN_FORBIDDEN`; không outbox tenant B | **Pass** |
| Fanout token kèm JWT hợp lệ | 403 `CROSS_PLUGIN_WRITE_FANOUT_FORBIDDEN`; audit identity JWT; không outbox | `fanoutTokenRejectedWithServiceJwt`: 403 đúng mã; audit tenant A/plugin form, không dùng header giả; không outbox tenant B | **Pass** |
| `applied`/`failed` có fanout token | 403, không ghi acknowledgement | `settlementRejectsFanoutToken`: cả hai 403 `_FANOUT_FORBIDDEN`; ack applied/failed = 0; 2 audit DENY | **Pass** |
| Thiếu token | 401 envelope chuẩn | `missingTokenRejected`: 401 `UNAUTHORIZED` (lệch DES `_SERVICE_TOKEN_REQUIRED` — OBS-05) | **Pass (mã lệch DES)** |
| Token sai/không phải `PLUGIN_SERVICE` | 401 | Code review `parseServiceToken`: 401 `UNAUTHORIZED` (lệch DES `_SERVICE_TOKEN_INVALID` — OBS-05); **không có test runtime riêng** | **Not Run (code review)** |
| JWT thiếu claim tenant/plugin | 401 | Code review: thiếu tenant → 401 `TENANT_CONTEXT_REQUIRED` (lệch DES `_TENANT_REQUIRED`); thiếu plugin → 401 `CROSS_PLUGIN_WRITE_SOURCE_REQUIRED` (khớp DES); **không có test runtime riêng** | **Not Run (code review)** |
| Header khớp JWT, body có `tenant_id` tenant B | 200; identity lấy từ JWT, body bị bỏ qua | `matchingIdentityHeadersAccepted`: 200; `serviceTokenEnqueuesOnce`: outbox tenant A, body tenant B bị bỏ qua; duplicate idempotent `created=false` | **Pass** |
| Settlement/tenant isolation/non-target | applied/failed đúng; cross-tenant 404; non-target 403 | `settlesAppliedOnce`, `failureSettlement`, `unknownEventAndCrossTenantRejected`, `nonTargetCannotSettle`, `samePluginRejected`, `unknownTargetRejected` | **Pass** |

**Ghi chú Kafka lần đầu:** test profile dùng consumer group ngẫu nhiên + `auto-offset-reset=earliest`; topic `openerp.events` còn message từ lượt QA trước, consumer xử lý và ghi 2 outbox ack thất bại (target cũ không còn registry), nên `relayBatch()` trả 3 thay vì 1. Không phải lỗi bảo mật/hành vi sản phẩm; `setUp` chỉ dọn DB, không dọn topic. Sau khi xóa/tạo lại topic, test 2/2 PASS. Ghi OBS-07; đề nghị test harness dọn topic hoặc dùng topic riêng.

**Ghi chú DB evidence:** các assert audit/outbox chạy trực tiếp trong JUnit (`PluginOperationLog.find`, `EventOutbox.count`, `outboxCountForTenant`) trên `openerp_test`; QA không dùng snapshot psql rời vì một tiến trình test của Developer chạy song song trên cùng DB có thể làm nhiễu trạng thái. Bằng chứng là assertion PASS trong log `19-bug326-retest.log` và test source `CrossPluginWriteInternalResourceTest`.

**Kết luận BUG-326:** hành vi lỗ hổng đã được đóng — không còn nhánh fanout/header identity; fanout bị 403; header spoof bị 403 + audit DENY dùng identity JWT; không outbox/settlement cho tenant giả; success response giữ 4 khuôn mẫu và không lộ token/record. **BUG-326 → Resolved** ngày 2026-12-09. Hai lệch hợp đồng còn lại (mã 401 và thứ tự fanout/JWT) ghi OBS-05/OBS-06, không tự sửa design.

### 4.4. QA retest 1.4 — T21-01…15, M-10/M-11 và BUG-327 (2026-12-09)

**Mục tiêu:** retest độc lập TASK-622/621/623 + BUG-327 sau HANDOFF-S21-026 và đối soát M-10/M-11 của REV-S21-001 1.5; không sửa code/design. Chạy trên PostgreSQL 16.16, Redis 7.2, Kafka 7.6.0 thật; không H2/mock. Để tránh nhiễu với tiến trình Maven khác đang dùng `openerp_test`, QA dùng DB disposable `openerp_qa_s21_14`, Redis DB index 3, HTTP test port 18098/18096 và làm sạch topic Kafka trước lần chạy; plugin tests dùng PostgreSQL `openerp_dev` schema tạm.

| # | Lệnh | Kết quả | Log |
| :--- | :--- | :--- | :--- |
| 1 | `mvn -f src/backend/pom.xml -Dtest='PlatformCatalogRouteTest,CrossPluginWriteInternalResourceTest,CrossPluginWriteOutboxTest,CrossPluginWriteConsumerTest,CrossPluginWriteStatusApiTest,CrossPluginWriteSettlementTest,CrossPluginWriteAckTimeoutTest,CrossPluginWriteSaasDispatchTest,CrossPluginWriteInProcessMissingHandlerTest,CrossPluginWriteOutboxDisabledTest,PluginDispatchTokenTest,PluginInProcessDispatchOnlyHttpTest,PluginRuntimeDispatchOnlyHttpTest,PluginInternalCommandPathsTest,PluginManifestParsingTest,PluginManifestSchema21Test' test` | **79/79 PASS**, 0 failure/error/skip, exit 0 | `35-qa-s21-1.4-core-crossplugin.log` |
| 2 | `mvn ... -Dtest=CrossPluginWriteKafkaTest test` (topic mặc định được làm sạch) | **2/2 PASS**, exit 0 | `36b-qa-s21-1.4-kafka-dlq-clean.log` (lần đầu `36-` fail do QA override topic không khớp assertion hardcode `openerp.events.dlq` — OBS-07) |
| 3 | `mvn -f plugins/pom.xml -pl employee test` | **39/39 PASS** (16 applier/allowlist/auth) | `32-qa-s21-1.4-employee-applier.log` |
| 4 | `mvn -f plugins/pom.xml -pl catalog test` | **18/18 PASS** (13 applier/allowlist/auth) | `33-qa-s21-1.4-catalog-applier.log` |
| 5 | `mvn -f plugins/pom.xml -pl form test` | **23/23 PASS** (9 producer/outbox/status) | `34-qa-s21-1.4-form-producer.log` |
| 6 | `mvn ... -Dtest=PlatformCatalogRouteTest test` (focused BUG-327) | **4/4 PASS**, exit 0 | `37-qa-s21-1.4-bug327.log` |
| 7 | `mvn -f plugins/pom.xml -pl sdk -DskipTests install` | **PASS**, exit 0 | `31-qa-s21-1.4-sdk-install.log` |

Tổng 1.4: **161 lượt PASS** (81 Core + 80 plugin), 0 failure/error/skip ở lần chạy hợp lệ.

**T21-01…15 — kết quả retest:**

| T21 | Kịch bản | Test đã chạy | Kết quả |
| :--- | :--- | :--- | :--- |
| T21-01 | Form submit happy path, target row một lần | `FormResponseOutboxTest.outboxSubmitCommitsPendingThenStatusRefreshApplies`; `CrossPluginWriteOutboxTest` 7/7; `CrossPluginWriteConsumerTest` 9/9; employee/catalog apply+inbox | **Pass** |
| T21-02 | Duplicate submit/event/redelivery | `CrossPluginWriteSettlementTest` 6/6; `CrossPluginWriteKafkaTest` duplicate suppression; form duplicate/transient retry; employee/catalog duplicate | **Pass** |
| T21-03 | Target validation 422 | `CrossPluginWriteSaasDispatchTest.businessRejectionIsTerminal`; form `terminalEnqueueFailureMarksFailedWithCoreCode` | **Pass** |
| T21-04 | Target 5xx/timeout retry/backoff/DLQ | `CrossPluginWriteSaasDispatchTest.temporaryFailureSchedulesRetry`; consumer DLQ sau max attempts; Kafka DLQ | **Pass** |
| T21-05 | Không handler/không active | `CrossPluginWriteInProcessMissingHandlerTest` 1/1 | **Pass** |
| T21-06 | Ack timeout, một settlement, late 409 | `CrossPluginWriteAckTimeoutTest` 3/3 | **Pass** (settlement; M-12 tách T21-15, Blocked) |
| T21-07 | Tenant A/B, key isolation | `CrossPluginWriteStatusApiTest.tenantAndProducerIsolation`; ack timeout hai tenant; internal resource spoof | **Pass** |
| T21-08 | Proxy rollback `PROXY`, target legacy | `FormResponseOutboxTest.proxyModeUsesLegacyProxyAndDoesNotEnqueue` Pass; **target legacy `/api/v1/internal/entity-write` chưa có implementation** | **Blocked** (S-30) |
| T21-09 | PII/log/at-rest | status không trả record; M-11 audit không chứa value; scan log 0 match; grant outbox chỉ Core/relay/owner; 3 audit row, 0 PII value | **Pass** (log/audit; residual encryption/retention S-32) |
| T21-10 | Status API PENDING/APPLIED/FAILED/NOT_FOUND/DLQ | `CrossPluginWriteStatusApiTest` 6/6 | **Pass** |
| T21-11 | SaaS target container applier | `CrossPluginWriteSaasDispatchTest` 5/5 dùng mock `PluginRuntimeGatewayService`; **chưa có container Core→target** | **Blocked** |
| T21-12 | DLQ topic thật | `CrossPluginWriteKafkaTest` 2/2 trên Kafka `localhost:9092`, DLQ `openerp.events.dlq` | **Pass** |
| T21-13 | M-10 negative exposure | gateway 403 trước auth 2/2; in-process gate 403 + dispatch token ngoài path 401 2/2; path variants 5/5; token claims/TTL 2/2; employee/catalog applier suites gồm token sai chữ ký/aud/scope/event/tenant/plugin (39/39, 18/18) | **Pass** (HTTP/service; container E2E chưa chạy) |
| T21-14 | M-11 producer/field authorization | `producerWithoutManifestGrantRejected`, `fieldOutsideManifestAllowlistRejected` 2/2; employee/catalog allowlist + no silent-skip | **Pass** |
| T21-15 | M-12 late success | Chưa có policy được người dùng duyệt (§16.11) | **Blocked** |

Kết quả: **12 Pass / 0 Fail / 3 Blocked** (T21-08, T21-11, T21-15). Không tuyên bố AC-S21-13 Pass.

**M-10/M-11 negative — kiểm chứng độc lập:**

| Tình huống | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- |
| `POST /api/v1/plugins/runtime/employee/internal-entity-write` không token | 403 trước auth | 403 `PLUGIN_RUNTIME_PATH_FORBIDDEN` | **Pass** |
| Percent-encoded/legacy `api/v1/internal/entity-write` | 403 | 403 `PLUGIN_RUNTIME_PATH_FORBIDDEN` | **Pass** |
| In-process gate, path dispatch-only, không identity | 403 trước auth/asset | 403 `PLUGIN_RUNTIME_PATH_FORBIDDEN` | **Pass** |
| Dispatch token gửi tới internal path khác | 401 | 401 `UNAUTHORIZED`, không rewrite | **Pass** |
| Dispatch token claims/audience/scope/event/TTL | Đủ claim; TTL >60s bị từ chối | `PluginDispatchTokenTest` 2/2 | **Pass** |
| Target token sai chữ ký/aud/scope/event/tenant/plugin | 401/403 | employee 39/39, catalog 18/18 fail-closed | **Pass** |
| Producer không có `cross_plugin_writes` | 403 + audit DENY + không outbox | 403 `_PRODUCER_FORBIDDEN`; audit `PRODUCER_NOT_ALLOWED`; outbox 0 | **Pass** |
| Field ngoài manifest (`national_id`) | 403 + audit DENY, không value/PII, không ghi | 403 `_FIELD_FORBIDDEN`; audit chỉ tên field; value `012345678901` không có trong audit; outbox 0 | **Pass** |
| Target applier producer/field lạ | 403, rollback inbox/entity, không silent-skip | employee/catalog service tests Pass | **Pass** |
| Token hết hạn | 401 | **Không có test riêng** — JWT parser kiểm `exp`, ghi Not Run | **Not Run** (không claim) |

**BUG-327 — retest route catalog:**

| Tình huống | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- |
| Catalog `data-access-mode` body GATEWAY | 200, mode GATEWAY | 200 `PLUGIN_DB_MODE_UPDATED`, `data.mode=GATEWAY` | **Pass** |
| Employee `data-access-mode` | 200 (không regression) | 200 | **Pass** |
| Catalog detail/installations | 200 | 200, đúng plugin catalog/items | **Pass** |
| Catalog fanout giữ URL | Tới service, không routing 404 | 404 `PLUGIN_NOT_INSTALLED` (mã nghiệp vụ) | **Pass** |
| Catalog sync giữ URL | Route tồn tại, không shadow | `@Path("/catalog/tenants/{tenantId}/sync")` trong `PlatformPluginAdminResource`; không chạy HTTP riêng | **Pass** (tĩnh) |
| Rollback GATEWAY | 200 | 200 | **Pass** |

**Kết luận BUG-327:** route literal shadow đã được loại bỏ; catalog/employee mode API, detail/installations và fanout URL hoạt động đúng; sync URL giữ nguyên. **BUG-327 → Resolved** ngày 2026-12-09. Full local V11 rollout catalog chưa chạy lại; TASK-611/AC-S21-13 vẫn Blocked bởi TASK-625/626/627, không phải lỗi route.

**Giới hạn 1.4:** T21-11 container thật, T21-08 target legacy write, T21-15/M-12 và DIRECT 9/9 runtime (TASK-625/626/627) chưa chạy; token hết hạn chưa có test riêng; sync endpoint chỉ kiểm tĩnh; retention/encryption at-rest (S-32) chưa chứng minh đầy đủ.

### 4.5. QA retest 1.5 — 9/9 DIRECT, D-20/D-21, BUG-328, Q13/T21 (2026-12-14)

**Mục tiêu:** retest độc lập baseline `feat/sprint-21-plugin-direct-db` `bd8b9f4b` + working tree (D-20/D-21 + BUG-328), không dùng log PASS cũ thay retest. PostgreSQL 16.16/Redis 7.2/Kafka 7.6.0/MinIO thật; không H2/mock. DB/Redis/port riêng như mục 3.

| # | Lệnh | Kết quả | Log |
| :--- | :--- | :--- | :--- |
| 1 | `mvn -f plugins/sdk/pom.xml test` | **58/58 PASS**, 0 fail/error/skip; gồm Direct 16/16, MinIO backup/restore 2/2, health 5/5, dual-mode 8/8 | `S21-035_01_sdk_tests.log` |
| 2 | `mvn -f plugins/pom.xml -B -ntp -pl catalog,organization,in-app-notification,employee,workflow,form,attendance,document-template,office-webapp test` | **282/282 PASS**: catalog 28, in-app-notification 3, organization 5, employee 48, form 25, workflow 8, attendance 120, office-webapp 29, document-template 16 | `S21-035_02_plugin_tests.log` |
| 3 | Core targeted 13 lớp (`PluginDataGatewayTest`, `PluginDataProtocolRetirementTest`, `PluginDataProtocolRetiredSwitchTest`, `OnpremInProcessRegressionTest`, `PluginDbDataAccessModeApiTest`, `CrossPluginWriteOutboxTest`, `CrossPluginWriteConsumerTest`, `CrossPluginWriteInternalResourceTest`, `PluginRuntimeGatewayLegacyEntityWriteTest`, `PluginInternalCommandPathsTest`, `PluginRuntimeDispatchOnlyHttpTest`, `PluginInProcessDispatchOnlyHttpTest`, `CrossPluginWriteAckTimeoutTest`) — HTTP 18081/gRPC 19001/Redis index 4 | **84/84 PASS**, 0 fail/error/skip | `S21-035_03_core_targeted.log` |
| 4 | `PluginDbObservabilityAndPlatformAuditTest` — HTTP 18082/19002/Redis index 6 | **3/3 PASS** (Prometheus metric, `PLATFORM_ACCESS` audit + metric, Core-read log sink) | `S21-035_11_observability.log` |
| 5 | `powershell -File scripts/qa/s21/run_q13_backup_restore_health_e2e.ps1` | **Q13_E2E_RESULT=PASS**, exit 0: health push/stale, backup DBA gate → MinIO → verify, drill restore, production restore + contract view reprovision | `S21-035_09_q13_e2e.log` |
| 6 | `powershell -File scripts/qa/s21/run_t21_3container_e2e.ps1` | **T21_3CONTAINER_E2E_RESULT=PASS**, exit 0 (lần chạy sạch sau 2 lần cold-start timeout `form.insert` — OBS-08): T21-11 outbox→Kafka→dispatch→employee DB/settlement/replay; T21-08(a/b/c); M-10/M-11 | `S21-035_10d_t21_clean.log`; lần fail `S21-035_10`/`10b`/`10c` |
| 7 | BUG-328: `DocumentTemplateTenantRlsRoleBindingPostgresTest` + probe DB clone | **6/6 PASS** trong module run; V1.0.2 checksum khớp `plugin.json`; 16/16 policy `public.op_plugin_tenant()`; DIRECT bound role không GUC = **6 row (3 ACTIVE)**, GUC spoof vẫn 6 row, unbound role 0 row | `S21-035_02_plugin_tests.log`; `S21-035_05_bug328_direct_parity.log` |
| 8 | BUG-329: Core boot trên clone tenant cũ (`openerp_qa_s21_15_upgrade`) | **FAIL upgrade**: `PLUGIN_MIGRATION_CHECKSUM_MISMATCH: 1.0.1`; `PluginSchemaBootstrap skipped document-template`; V1.0.2 không áp dụng; policy vẫn legacy GUC | `S21-035_07_upgrade_checksum.log`; `BUG-329` |
| 9 | Manifest/contract/legacy call-site audit | 9/9 `plugin.json` schema 2.1 `database.access=DIRECT`; 10 contract view `api_*_v`; `LEGACY_NAMED_QUERY_CALL_SITES=0` trên 9 plugin; PII allowlist A2 có trong manifest | §4.5 (script QA) |
| 10 | T21-15/M-12 Phương án B | `ack-timeout-seconds=1800` > budget `1055s`; startup fail-closed `validateBudgetOrThrow`; `CrossPluginWriteAckTimeoutTest` 5/5 (budget fail-closed, late conflict, fresh not settled, DLQ code); residual hẹp CONF 1.3 A1, không mở `LATE_APPLIED` | `S21-035_03_core_targeted.log`; `src/backend/.../CrossPluginWriteAckTimeoutService.java` |
| 11 | Browser dual-mode | Desktop 1440×900 + Mobile 390×844; 0 page/console error; overflow 0; ảnh 14–24 nhúng §5 F-07b | `S21-035_00…10_*.png` |

Tổng automated 1.5: **427 test PASS** (58 SDK + 282 plugin + 84 Core + 3 observability), 0 failure/error/skip, cộng Q13 + T21 harness PASS.

**T21-01…15 — retest 1.5:**

| T21 | Kịch bản | Test đã chạy (1.5) | Kết quả |
| :--- | :--- | :--- | :--- |
| T21-01 | Form submit happy path, target row một lần | T21 harness T21-11: employee_rows=1, inbox=1, settlement=1; form read-repair OK | **Pass** |
| T21-02 | Duplicate submit/event/redelivery | T21-11 replay 0 duplicate; T21-08(b) PROXY↔OUTBOX cùng `(tenant,idempotency_key)` 0 trùng; `CrossPluginWriteOutboxTest` 7/7, `CrossPluginWriteConsumerTest` 9/9 | **Pass** |
| T21-03 | Target validation 422 | `CrossPluginWriteConsumerTest` terminal business rejection; employee/catalog applier 422/rollback | **Pass** |
| T21-04 | Target 5xx/timeout retry/backoff/DLQ | `CrossPluginWriteConsumerTest` retry/DLQ; `CrossPluginWriteAckTimeoutTest` DLQ code | **Pass** |
| T21-05 | Không handler/không active | `CrossPluginWriteConsumerTest`; `PluginInProcessDispatchOnlyHttpTest` | **Pass** |
| T21-06 | Ack timeout, một settlement, late 409 | `CrossPluginWriteAckTimeoutTest` 5/5 (expired settle once, applied not timed out, late conflict) | **Pass** |
| T21-07 | Tenant A/B, key isolation | `CrossPluginWriteInternalResourceTest` 16/16 (spoof/settlement); harness tenant B | **Pass** |
| T21-08 | Proxy rollback `PROXY`, target legacy | T21 harness (a) Core proxy → `/api/v1/employee/internal/entity-write` 200 + row; (b) idempotent PROXY↔OUTBOX; (c) retired=true → 410 cả Core + employee | **Pass** |
| T21-09 | PII/log/at-rest | Secret/PII scan 1.5: 0 match; audit không value; T21-11 response không lộ record | **Pass** (residual encryption/retention S-32) |
| T21-10 | Status API PENDING/APPLIED/FAILED/NOT_FOUND/DLQ | `CrossPluginWriteInternalResourceTest`/`CrossPluginWriteStatusApiTest` (1.4) + T21-11 status OK | **Pass** |
| T21-11 | SaaS target container applier | **T21-11 container thật**: form OUTBOX → Kafka → Core dispatch RS256 `aud=plugin-dispatch` → employee container → DB + settlement + replay | **Pass** |
| T21-12 | DLQ topic thật | T21 harness Kafka thật + `CrossPluginWriteAckTimeoutTest` DLQ code; S21-034 `CrossPluginWriteKafkaTest` 2/2 (đối soát) | **Pass** |
| T21-13 | M-10 negative exposure | T21 harness M-10: public runtime → 403 `PLUGIN_RUNTIME_PATH_FORBIDDEN`; Core targeted `PluginInternalCommandPathsTest` 6/6 + dispatch-only 2/2 + in-process 3/3 | **Pass** |
| T21-14 | M-11 producer/field authorization | T21 harness M-11: field ngoài allowlist → 403 `CROSS_PLUGIN_WRITE_FIELD_FORBIDDEN`, 0 write; employee/catalog 48/48 + 28/28 | **Pass** |
| T21-15 | M-12 late success | `ack-timeout=1800s` > budget 1055s, startup fail-closed, test 5/5; residual hẹp CONF 1.3 A1 (ops replay, không `LATE_APPLIED`) | **Pass (residual hẹp A1)** |

Kết quả: **15 Pass / 0 Fail / 0 Blocked**. Tuy nhiên AC-S21-13 vẫn **Blocked** vì đường upgrade tenant cũ không áp V1.0.2 (BUG-329), không phải vì T21.

**BUG-328 — kết luận 1.5:** cơ chế V1.0.2 đúng trên fresh DB/test và DB parity (6 row/3 ACTIVE, GUC inert, unbound fail-closed). Trạng thái **Fixed — In Review**, **chưa Resolved toàn phần** vì upgrade tenant cũ bị BUG-329 chặn; QA không tuyên bố Pass cho AC-S21-13/06.

### 4.6. QA retest 1.6 — BUG-329 upgrade, BUG-328 DIRECT parity, fresh install, Core targeted, T21 (2026-12-14)

**Mục tiêu:** retest độc lập đúng điểm FAIL của 1.5 sau W9 (`HANDOFF-S21-039`), không dùng log PASS cũ thay retest. PostgreSQL 16.16/Redis 7.2/Kafka 7.6.0 thật; không H2/mock. Baseline `feat/sprint-21-plugin-direct-db` `bd8b9f4b` + working tree W9.

| # | Lệnh/kiểm chứng | Kết quả | Log |
| :--- | :--- | :--- | :--- |
| 1 | Clone DB tenant cũ: `CREATE DATABASE openerp_qa_s21_16_upgrade TEMPLATE openerp_s21v11r2`; xác nhận pre-state | **PASS** — history `1.0.0`, `1.0.1 = sha256:28ef…`; 16 policy total / **0** `op_plugin_tenant` / **16** legacy `current_setting`; 6 template row (3 ACTIVE) | `S21-040_01` |
| 2 | Boot Core hiện hành trên clone (`QUARKUS_FLYWAY_OUT_OF_ORDER=true`, HTTP 18091/gRPC 19091, Redis 5, `OPENERP_PLUGIN_RUNTIME_MODE=inprocess` + current bundle manifest) | **PASS** — Flyway áp V11.0.5; `PLUGIN_CATALOG_SEED_OK bundle=1.0.0 plugins=9`; `Plugin migrations: document-template@1.0.0 applied 1 migration(s)`; `Plugin schema ready`; **0** `PLUGIN_MIGRATION_CHECKSUM_MISMATCH`; không skip document-template | `S21-040_01` |
| 3 | Post-state upgrade | **PASS** — history `1.0.0/1.0.1=28ef/1.0.2=34ea`; **16/16** policy `public.op_plugin_tenant()`, **0** legacy GUC; manifest `plugin_versions` 1.0.0 refresh có đủ `1.0.0/1.0.1/1.0.2` đúng checksum | `S21-040_01` |
| 4 | DIRECT parity trên tenant upgrade: role binding ACTIVE (`pdb_815326cf_f820cca3_g00000001`, LOGIN/INHERIT/NOBYPASSRLS) không set GUC | **PASS** — 6 row/3 ACTIVE; `plg_doctpl_template_versions` 8 row; GUC spoof `app.tenant_id`/`app.current_tenant_id` vẫn 6 row/3 ACTIVE; chỉ thấy tenant `815326cf`; unbound role (cùng `_app` grant, không binding) **0 row** kể cả khi spoof GUC. Lưu ý: binding kế thừa từ W5-A đã hết `valid_until` (10:42 local) nên QA refresh TTL trên clone disposable; trước refresh hàm trả NULL/fail-closed đúng thiết kế | `S21-040_02` |
| 5 | Fresh install document-template qua Core executor, GUC tenant **không set** + grant tối thiểu | **PASS** — `[S21-039] fresh install PASS … guc=<unset>`; seed 2 template/2 version; 16 policy `op_plugin_tenant()`; provisioner login chain PASS; `information_schema.role_column_grants` chỉ `id|SELECT` cho `openerp_migrator`/`openerp_provisioner`/owner (provisioner grantable YES), **0** table grant, không cột khác | `S21-040_04`, `S21-040_05` |
| 6 | `mvn -f plugins/pom.xml -B -ntp -pl document-template test` | **PASS** — 16/16, 0 failure/error/skip, exit 0 | `S21-040_03` |
| 7 | Core targeted 8 lớp: `PluginMigrationExecutorTest`, `DocumentTemplateUpgradeImmutableMigrationPgTest`, `PluginDataGatewayTest`, `PluginDataProtocolRetiredSwitchTest`, `OnpremInProcessRegressionTest`, `PluginRuntimeGatewayLegacyEntityWriteTest`, `PluginMigrationLifecycleTest`, `PluginProvisionerChainPgTest` | **PASS** — 41/41, 0 failure/error/skip, exit 0 (PostgreSQL/Redis thật, HTTP 18081/gRPC 19001/Redis 4) | `S21-040_04` |
| 8 | `powershell -File scripts/qa/s21/run_t21_3container_e2e.ps1` | **PASS** — `T21_3CONTAINER_E2E_RESULT=PASS`, exit 0; cleanup 3 container + DB disposable | `S21-040_06` |
| 9 | Secret/PII scan log mới | **PASS** — 0 match trên 8 log + bundle manifest (chỉ in số đếm) | `S21-040_07` |
| 10 | UI/browser | **Giữ nguyên bằng chứng 1.5** — UI không đổi trong W9 (chỉ migration/manifest/Core DB grant + executor); 11 ảnh 1.5 vẫn là bằng chứng hiện hành, không chụp lại | Ảnh 14–24 |

**T21-01…15 — retest 1.6:**

| T21 | Kịch bản | Bằng chứng 1.6 / trạng thái | Kết quả |
| :--- | :--- | :--- | :--- |
| T21-01 | Form submit happy path, target row một lần | T21 harness 1.6: form OUTBOX → Kafka → employee, `employee_rows=1`, inbox=1, settlement=1 | **Pass** |
| T21-02 | Duplicate submit/event/redelivery | T21 harness replay vẫn 1 row; T21-08(b) PROXY↔OUTBOX 0 trùng; `PluginDataGatewayTest` PASS | **Pass** |
| T21-03 | Target validation 422 | Không đổi code W9; giữ 1.5 `CrossPluginWriteConsumerTest` terminal rejection | **Pass** |
| T21-04 | Target 5xx/timeout retry/backoff/DLQ | Không đổi code W9; giữ 1.5 consumer retry/DLQ + `CrossPluginWriteAckTimeoutTest` | **Pass** |
| T21-05 | Không handler/không active | Không đổi code W9; giữ 1.5 consumer/in-process evidence | **Pass** |
| T21-06 | Ack timeout, một settlement, late 409 | Không đổi code W9; giữ 1.5 `CrossPluginWriteAckTimeoutTest` 5/5 | **Pass** |
| T21-07 | Tenant A/B, key isolation | T21 harness cross-tenant path + `PluginDataGatewayTest` 1.6 | **Pass** |
| T21-08 | Proxy rollback `PROXY`, target legacy | T21 harness 1.6 (a) PROXY 200 + row; (b) PROXY↔OUTBOX idempotent; (c) retired=true → Core/employee 410 | **Pass** |
| T21-09 | PII/log/at-rest | Secret/PII scan 1.6 = 0; response không lộ record; giữ residual encryption/retention S-32 | **Pass** |
| T21-10 | Status API PENDING/APPLIED/FAILED/NOT_FOUND/DLQ | T21 harness 1.6 settlement/status OK; giữ 1.5 status API evidence | **Pass** |
| T21-11 | SaaS target container applier | T21 harness 1.6 container thật end-to-end PASS | **Pass** |
| T21-12 | DLQ topic thật | T21 harness 1.6 Kafka thật; giữ 1.5 `CrossPluginWriteKafkaTest` 2/2 | **Pass** |
| T21-13 | M-10 negative exposure | T21 harness 1.6: public runtime → 403 `PLUGIN_RUNTIME_PATH_FORBIDDEN`; `PluginRuntimeGatewayLegacyEntityWriteTest` PASS | **Pass** |
| T21-14 | M-11 producer/field authorization | T21 harness 1.6: field ngoài allowlist → 403 `CROSS_PLUGIN_WRITE_FIELD_FORBIDDEN`, 0 write | **Pass** |
| T21-15 | M-12 late success | Không đổi code W9; giữ 1.5 `ack-timeout=1800s` > budget, startup fail-closed, 5/5 | **Pass (residual hẹp A1)** |

Kết quả: **15 Pass / 0 Fail / 0 Blocked**.

**BUG-328 — kết luận 1.6:** trên tenant nâng cấp thật, V1.0.2 đã áp dụng; 16/16 policy `op_plugin_tenant()`; bound role không GUC đọc 6 row/3 ACTIVE, GUC spoof inert, unbound 0 row. Fresh install 16/16. **QA verdict: Resolved** (đề nghị PM/Dev cập nhật trạng thái file bug; QA không sửa `07_items`).

**BUG-329 — kết luận 1.6:** `V1.0.1` byte-identical `28ef…`; clone tenant cũ boot Core hiện hành áp đúng V1.0.2, **0 checksum mismatch**, bootstrap không skip; V11.0.5 grant chỉ `SELECT(id)`. **QA verdict: Resolved**.

**Ghi chú manifest refresh (OBS-09):** clone DB kế thừa `plugin_versions.manifest` cũ còn checksum `a704…`; nếu boot ở `runtime.mode=container` (không chạy `OnpremPluginCatalogSeeder`) thì executor vẫn fail-closed vì manifest DB chưa refresh. Trong mô hình onprem (`runtime.mode=inprocess`, `application.properties` của backend-bundle) seeder refresh manifest từ bundle trước bootstrap — đã chứng minh bằng `PLUGIN_CATALOG_SEED_OK` rồi mới áp V1.0.2. Đây là điều kiện vận hành cần giữ, không phải lỗi sản phẩm; ghi OBS-09.

**Giới hạn 1.6:** không chạy lại toàn bộ 427 test của 1.5 (SDK/9 plugin/Core đầy đủ/observability) vì W9 chỉ đổi document-template migration/manifest + Core grant/executor; đã chạy document-template 16/16 + Core targeted 41/41 + T21. HTTP DIRECT endpoint `GET /api/v1/doctpl/templates` trên cụm 9 plugin chưa chạy lại (parity chứng minh ở DB/role thật); PgBouncer/replica/DEDICATED/encryption at-rest vẫn residual như 1.5.

## 5. Kiểm thử theo luồng sử dụng

### F-01 — Plugin nhận credential, DIRECT đọc/ghi, bị thu hồi

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Plugin runtime / lấy credential đúng `(tenant, plugin)`, đọc-ghi schema của mình, bị revoke thì không kết nối mới |
| Tiền điều kiện | Tenant/plugin `ACTIVE`; role `_app/_owner`; DBA settings gate; PostgreSQL 16.16 |
| AC liên quan | AC-S21-01, 05, 08, 10, 17 |
| Kết quả | **Pass** |

| # | Thao tác | Kỳ vọng | Thực tế |
| :--- | :--- | :--- | :--- |
| 1 | Issue trước DBA settings | 503 `PLUGIN_DB_LOG_SETTINGS_PENDING`; role NOLOGIN; binding PENDING; audit | Đúng; `PluginDbCredentialLifecycleTest.issueWaitsForDbaSettingsThenActivates` PASS |
| 2 | DBA settings APPLIED rồi issue | Descriptor 1.0; role LOGIN; `no-store`; secret redacted | Đúng; `issueEndpointIsNoStore` PASS |
| 3 | Kết nối thật bằng credential | `current_user` = role; `search_path` bắt đầu schema plugin; SELECT/INSERT schema mình | Đúng; direct suite `directQueryAndWriteStayInOwnSchema` + lifecycle SELECT PASS |
| 4 | Rotate | Generation mới; cũ ROTATING/grace; secret khác; audit ROTATE | Đúng; `rotationCreatesNewGeneration` PASS |
| 5 | Revoke | Secret xóa; role NOLOGIN/terminate; kết nối mới SQLException; cross-tenant 404 | Đúng; `revokeDeletesSecretAndBlocksNewConnections` PASS |
| 6 | TTL expiry | `expireDue` → EXPIRED, secret xóa, role chặn login; audit EXPIRE | Đúng ở mức service/test; **chưa có scheduler production** — xem OBS-01 mục 8 |

**Bằng chứng:** `evidence/logs/01-credential-secret-settings.log`; `evidence/logs/02-sdk-tests.log`.

### F-02 — Cô lập tenant/plugin, GUC spoof, DDL, injection, quota/timeout

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Plugin tenant A / không đọc-ghi tenant B, không DDL, không injection, không vượt quota |
| Tiền điều kiện | Tenant A/B, schema plugin A/B, role login thật, core_read view, contract view |
| AC liên quan | AC-S21-02, 03, 04, 07, 08, 09, 10 |
| Kết quả | **Pass** — DB/security; AC-S21-04/09 đã Pass tại 1.5 (contract view + observability) và không đổi trong 1.6 |

| # | Thao tác | Kỳ vọng | Thực tế |
| :--- | :--- | :--- | :--- |
| 1 | Role A đọc `core_read.user_scope_v` | Chỉ row tenant A | Đúng; `PluginDbSecurityFailClosedTest.coreReadIsSessionUserScopedAndGucSpoofIsInert` PASS |
| 2 | `SET app.current_tenant_id = B` rồi đọc view | Vẫn chỉ A | Đúng; GUC spoof inert (S21A06) |
| 3 | Role A đọc base table Core/control plane/schema B | `permission denied`/0 row | Đúng; `coreBaseTablesControlPlaneAndOtherTenantAreDenied` + S21A07 PASS |
| 4 | DDL/CREATE SCHEMA/CREATE DATABASE/SET ROLE/SET SESSION AUTHORIZATION | `42501`/denied | Đúng; Package E `EXPECTED_DENIED_OK` + S21A15 |
| 5 | Injection `' OR 1=1 --` qua prepared statement | Không đổi kết quả; update 0 row | Đúng; direct suite `parameterizedQueryBlocksInjection` PASS |
| 6 | max_rows=1, statement timeout 200ms, pool max 1 | `ROW_LIMIT_EXCEEDED`, `TIMEOUT`, `QUOTA_EXCEEDED` | Đúng; `02-sdk-tests.log` |
| 7 | Primary/replica/read-after-write | Ghi primary; đọc primary trong cửa sổ; sau cửa sổ replica; replica fail fallback | Đúng; direct suite 16/16 |
| 8 | Contract view | `security_barrier`, owner `openerp_meta`, consumer `_app`, revoke, rotation stable | Đúng; `PluginDbContractViewServiceTest` 5/5 PASS |
| 9 | Retest BUG-326: tenant/plugin spoof qua cross-plugin write | 403 + audit DENY + không outbox/settlement cho tenant giả | Đúng; `CrossPluginWriteInternalResourceTest` 14/14 PASS, `19-bug326-retest.log`; §4.3 |

**Bằng chứng:** `evidence/logs/03-package-e-db-checks.log`, `04-security-contract-view.log`, `07-wave1-db-checks.log`, `02-sdk-tests.log`, `19-bug326-retest.log`.

### F-03 — Migration ownership, checksum, lock, rollback, proof gate

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Core/Platform / tạo schema/role/history, chạy migration một writer, chặn checksum sai/destructive thiếu proof |
| Tiền điều kiện | `openerp_provisioner`, `openerp_migrator`, `<schema>_owner`, V10.0.0 + V11.0.0–3 |
| AC liên quan | AC-S21-06, 07, 12 |
| Kết quả | **Pass** — cơ chế migration/checksum/lock/rollback Pass; retest 1.6 upgrade tenant cũ Pass (V1.0.2 áp dụng, 0 mismatch, 16/16 policy), fresh install GUC unset + grant tối thiểu |

| # | Thao tác | Kỳ vọng | Thực tế |
| :--- | :--- | :--- | :--- |
| 1 | Provisioner login thật (host scram) + `SET LOCAL ROLE migrator → owner` | DDL thành công, owner đúng, `search_path=pg_catalog`, audit `MIGRATION_ROLE_USED` | Đúng; S21A13 + `PluginProvisionerChainPgTest` PASS |
| 2 | Role attributes | meta/migrator/control/verifier NOLOGIN; provisioner LOGIN; không super/bypass/createdb | Đúng; S21A01 |
| 3 | Checksum/version trùng; advisory lock | `PLUGIN_MIGRATION_CHECKSUM_MISMATCH`; `LOCK_TIMEOUT` một writer | Đúng; QA rerun 16/16 (`18-migration-lifecycle.log`) |
| 4 | Rollback file/checksum | Bảng drop; history ROLLED_BACK; rollback lần 2 UNAPPLIED | Đúng; `rollbackUsesDeclaredFileChecksumAndKeepsHistory` PASS |
| 5 | Destructive thiếu proof | `PLUGIN_DB_BACKUP_PROOF_REQUIRED`; không DDL; audit | Đúng; `destructiveMigrationFailsClosedWithoutBackupProofGate` PASS |
| 6 | Install/upgrade 9 plugin qua API + backup plugin cung cấp | E2E đầy đủ; migration đã áp không đổi checksum | **Pass (1.6)** — fresh install document-template GUC unset PASS; upgrade tenant cũ history `28ef…` áp V1.0.2, 0 mismatch, 16/16 policy `op_plugin_tenant()`, DIRECT 6 row/3 ACTIVE; grant chỉ `SELECT(id)` (`S21-040_01/02/04/05`) |

**Bằng chứng:** `evidence/logs/07-wave1-db-checks.log`, `evidence/logs/13-manifest-tests.log`, `evidence/logs/18-migration-lifecycle.log`, `evidence/logs/01-credential-secret-settings.log`.

### F-04 — Backup, proof gate, restore drill/production, health

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Plugin team + Core ops / backup → verify → proof token → restore drill/production; health aggregate |
| Tiền điều kiện | Backup run, artifact filesystem, key/attestation, drill DB pre-provisioned, contract view `api_*_v` |
| AC liên quan | AC-S21-11, 12, 14 |
| Kết quả | **Pass** — Q13 E2E 1.5 (Core container + PG16 + MinIO) và SDK plugin-side client Pass |

| # | Thao tác | Kỳ vọng | Thực tế |
| :--- | :--- | :--- | :--- |
| 1 | Backup complete + verifier HEAD/checksum/size/key | `VERIFIED`; fake checksum/metadata bị chặn; không token | Đúng; `PluginDbBackupProofPgTest` 7/7 PASS |
| 2 | Proof token one-time/TTL/scope; mutation/key revoke/fingerprint/stale/retention | `_TOKEN_*`, `_CHECKSUM_MISMATCH`, `_UNVERIFIABLE`, `_STALE`, `_EXPIRED`; DDL blocked | Đúng; cùng test |
| 3 | Drill pre-provisioned `--role=<owner> --schema` không `--clean` | 4 row; owner `_owner`; fingerprint; `DROP ROLE prs_*` rc=0; drill DB drop | Đúng; `PluginDbRestorePgTest#drillRestoresAndCleansUp` PASS |
| 4 | Production có contract view: drop `api_*_v` → restore `--clean --if-exists --schema` → reprovision/re-grant | exit 0; schema OID unchanged; 4 row; view owner `openerp_meta`; consumer 4 row; audit | Đúng; `productionRestoreReprovisionsContractViewAndGrants` PASS |
| 5 | DB drill thiếu | 503 `PLUGIN_DB_RESTORE_DRILL_UNAVAILABLE`, không mở run | Đúng; `missingDrillDatabaseFailsClosed` PASS |
| 6 | Health fresh/stale/spoof | UP/UNKNOWN; tenant A không ghi B; stale report 409 | Đúng; `PluginDbHealthPgTest` 3/3 PASS |
| 7 | Plugin runtime tự chạy `pg_dump`/`pg_restore`/health; 9 plugin thật | Có client plugin + evidence runtime | **Pass (Q13)** — SDK `PluginDbBackupRestoreMinioIntegrationTest` 2/2 + health 5/5; Q13 E2E MinIO S3 + drill/production restore + contract view reprovision PASS; retention/rotation do ops (residual) |

**Bằng chứng:** `evidence/logs/05-backup-restore-health.log` (13/13 PASS).

Trích log:

```text
[INFO] Tests run: 3, Failures: 0, Errors: 0, Skipped: 0 -- PluginDbRestorePgTest
[INFO] Tests run: 7, Failures: 0, Errors: 0, Skipped: 0 -- PluginDbBackupProofPgTest
[INFO] Tests run: 3, Failures: 0, Errors: 0, Skipped: 0 -- PluginDbHealthPgTest
[INFO] Tests run: 13, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

### F-05 — Dual-mode, rollout 9 plugin, event/outbox Kafka

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Ops/plugin / chuyển từng plugin GATEWAY→DIRECT/SHADOW_READ, rollback; cross-plugin write qua Kafka, không ghi trực tiếp |
| Tiền điều kiện | SDK facade, `plugin.data.mode`, kill switch, outbox/retry, Kafka thật, 9 manifest 2.1 |
| AC liên quan | AC-S21-13, 17 |
| Kết quả | **Pass (1.6)** — T21-01…15 Pass; T21-11 container thật + T21-08 S-30/410 PASS; retirement/regression Pass; upgrade tenant cũ áp V1.0.2 → document-template DIRECT parity 6 row/3 ACTIVE, unbound 0 row; **9/9 DIRECT đạt trên cả fresh install và đường nâng cấp** |

| # | Thao tác | Kỳ vọng | Thực tế |
| :--- | :--- | :--- | :--- |
| 1 | Facade GATEWAY/DIRECT/SHADOW_READ, kill switch, invalid mode | Chọn đúng; kill switch ép GATEWAY; shadow luôn trả gateway; write chỉ gateway | Đúng; `PluginDataFacadeTest` 7/7 PASS |
| 2 | Shadow mismatch/fallback | Log count/hash, không row value/secret; fallback gateway | Đúng ở unit; **E2E Core gateway thật Not Run** |
| 3 | 9 plugin manifest 2.1 + package | 9/9 `quarkus-run.jar`; validator fail-closed contract thiếu | Đúng; `11-plugin-package.log` + 18/18 manifest test |
| 4 | CLI rollout dry-run/preflight | Chặn SHADOW_READ/DIRECT thiếu evidence | Đúng; CLI 15/15 PASS |
| 5 | Outbox → Kafka → consumer applied/failed, duplicate suppression, retry/DLQ | 27/27 test PG/Redis/Kafka thật; duplicate suppressed; DLQ state; tenant isolation | Đúng; `09-eventhub-kafka.log` |
| 6 | R3 retirement gate + inventory | DIRECT bị chặn gRPC `PLUGIN_DATA_PROTOCOL_RETIRED`/410 `ENTITY_WRITE_PROXY_RETIRED`; GATEWAY không bị chặn nhầm; global switch; kill switch rollback | Đúng; QA rerun 27/27 PASS (`16-r3-retirement-regression.log`) |
| 7 | R3 regression SaaS/in-process/outbox/RLS | Tenant A/B, in-process token tenant, spoof header không ghi đè, outbox RLS/retry/DLQ, duplicate | Đúng; QA rerun 30/30 PASS (`17-r3-outbox-rls.log`) |
| 8 | Bật DIRECT 9 plugin thật + bỏ gRPC/Proxy + form outbox | 9 plugin DIRECT/shadow, gRPC/Proxy retired, form không còn phụ thuộc proxy | **Pass (1.6)** — 9/9 manifest `DIRECT`; W5-A control plane 9/9 + DIRECT runtime 8/9 (`S21-034_03`); T21-11/08 PASS (`S21-040_06`); retirement switch 410/PROTOCOL_RETIRED Pass; **document-template DIRECT trên tenant upgrade đã 6 row/3 ACTIVE** (`S21-040_02`); switch mặc định `false`, rollback đã test |
| 9 | Retest BUG-326: outbox/Kafka/consumer regression | Outbox/Kafka/ack/duplicate/DLQ giữ đúng sau hotfix auth | Đúng; 30/30 core + 2/2 Kafka/OutboxDisabled PASS (`19-`/`21-bug326-*`); §4.3 |
| 10 | Retest 1.4 — T21-13 M-10 dispatch-only | Path `internal-entity-write` 403 trước auth qua gateway/in-process gate; dispatch token đúng claim/TTL | Đúng; 79/79 Core + 2/2 Kafka + 80 plugin PASS; gateway 2/2, in-process 2/2, path 5/5, token 2/2; §4.4 |
| 11 | Retest 1.4 — T21-14 M-11 producer/field | Producer/field ngoài `cross_plugin_writes` 403 + audit DENY; target không silent-skip | Đúng; `producerWithoutManifestGrantRejected`, `fieldOutsideManifestAllowlistRejected`; audit không chứa value; employee 39/39, catalog 18/18; §4.4 |
| 12 | Retest 1.4 — BUG-327 route catalog | Catalog/employee mode 200, detail/installations 200, fanout/sync giữ URL | Đúng; `PlatformCatalogRouteTest` 4/4 PASS; **BUG-327 Resolved**; §4.4 |
| 13 | Retest 1.5 — T21 3-container thật | T21-11 outbox→Kafka→dispatch→employee DB/settlement/replay; T21-08 PROXY/OUTBOX idempotent/410; M-10/M-11 | Đúng; `T21_3CONTAINER_E2E_RESULT=PASS` (`S21-035_10d_t21_clean.log`); §4.5 |
| 14 | Retest 1.5 — retirement/protocol | `protocol-retired=true` → `PLUGIN_DATA_PROTOCOL_RETIRED`; `entity-write-proxy-retired=true` → 410; rollback `false` hoạt động; default `false` | Đúng; Core targeted `PluginDataProtocolRetiredSwitchTest` 3/3 + `PluginDataProtocolRetirementTest` 3/3; T21-08(c) 410; §4.5 |
| 15 | Retest 1.6 — upgrade tenant cũ + DIRECT + T21 | Tenant history `28ef…` boot Core hiện hành → V1.0.2, 16/16 policy, DIRECT 6/3; T21 3-container end-to-end | Đúng; `S21-040_01`/`S21-040_02`/`S21-040_06`; §4.6 |

**Bằng chứng:** `evidence/logs/02-sdk-tests.log`, `09-eventhub-kafka.log`, `11-plugin-package.log`, `12-cli-tests.log`, `16-r3-retirement-regression.log`, `17-r3-outbox-rls.log`, `19-bug326-retest.log`, `21-bug326-kafka-retest-clean.log`, `32-qa-s21-1.4-employee-applier.log`, `33-qa-s21-1.4-catalog-applier.log`, `34-qa-s21-1.4-form-producer.log`, `35-qa-s21-1.4-core-crossplugin.log`, `36b-qa-s21-1.4-kafka-dlq-clean.log`, `37-qa-s21-1.4-bug327.log`, `38-qa-s21-1.4-pii-log-scan.log`.

### F-06 — Tài liệu, ADR và rule amendment

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | PM/Dev/QA / docs và rule khớp ADR-003 đã duyệt |
| Tiền điều kiện | ADR-S21-003 0.9 Accepted; AGENTS #24 và `agent_architect.md` §2.7 đã cập nhật; guides mới |
| AC liên quan | AC-S21-15 |
| Kết quả | **Pass** |

| # | Thao tác | Kỳ vọng | Thực tế |
| :--- | :--- | :--- | :--- |
| 1 | Đọc AGENTS #24 | Plugin chỉ direct own schema, Core-read view, Kafka; cấm gRPC/Proxy sau Sprint 21 | Đúng text; `AGENTS.md` dòng 24 |
| 2 | Đọc `agent_architect.md` mục ràng buộc dữ liệu | Khớp ADR-003, không mở quyền tenant | Đúng; mục 2.7 (guardrail 7) |
| 3 | `check-docs` | 0 link gãy, 0 error | Đúng; 51 file, 1860 link, 653 item, 0 error (sau khi thêm TP/TR/BUG) |
| 4 | Guide developer/deployment | Có descriptor/pool/DDL/backup/restore/PgBouncer/residual; UI N/A có lý do | Đúng; file mới trong `docs/08_developer_guides/` và `docs/07_deployment_guides/` |

**Bằng chứng:** `evidence/logs/10-check-docs.log`, `evidence/logs/14-check-docs-after-trtp.log`.

### F-07 — Browser regression Web desktop + Mobile emulation

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Tenant admin / đăng nhập, quản lý plugin, kiểm tra route state, theme, i18n, mobile menu |
| Tiền điều kiện | `openerp-onprem-web` port 8080 healthy; tài khoản admin; 9 plugin đã cài |
| AC liên quan | AC-S21-16 (N/A cho UI Sprint 21); regression UI hiện hữu |
| Kết quả | **Pass (1.5, giữ nguyên bằng chứng 1.6)** — dev web + backend thật; desktop 1440×900 + mobile 390×844; 0 page/console error, overflow 0; 2 touch target <40px, filter không sync URL, i18n key thô ghi OBS-04. W9 không đổi UI (chỉ migration/manifest/Core DB grant + executor) nên 11 ảnh 1.5 tiếp tục là bằng chứng hiện hành; QA không chạy lại browser trong 1.6 |

| # | Thao tác | Kỳ vọng | Thực tế |
| :--- | :--- | :--- | :--- |
| 1 | Login `/login` → dashboard | Vào dashboard, không lỗi trang | Đúng; URL `/dashboard`; `errors` rỗng |
| 2 | `/settings/plugins` + filter "employee" | Lọc còn 1 plugin | Đúng; 1 card; URL **không** đổi filter (OBS-04) |
| 3 | Click employee → detail | URL `/settings/plugins/all/-/20/1/employee/detail`; panel chi tiết | Đúng |
| 4 | F5 | Giữ URL/trạng thái detail | Đúng; URL sau F5 không đổi |
| 5 | Back/Forward | Back về list; Forward về detail | Đúng; URL list ↔ detail |
| 6 | Theme light/dark/system | `html` class đổi; render đúng; không lỗi | Đúng; LIGHT → class ""; DARK → `dark ion-palette-dark`; SYSTEM → "" |
| 7 | i18n vi/en | Nhãn đổi ngôn ngữ | Đúng; H1 "Plugin management" khi EN; quay lại VI |
| 8 | Mobile 390×844 | `scrollWidth <= innerWidth`; menu drawer; touch ≥40px | Overflow 390=390; menu mở; 2 phần tử 26/28px (OBS-04) |
| 9 | `console.error` | 0 | `agent-browser errors` rỗng; console có 11 `[warning]` plugin-host notification-bell, **0 `[error]`** (OBS-04) |

**Bằng chứng ảnh (nhúng đầy đủ):**

![Hình 1 — F-07 — Đăng nhập desktop 1440×900](evidence/screens/10-desktop-login.png)

*Hình 1 — F-07 — Trang đăng nhập desktop 1440×900 trên onprem web; không có page error.*

![Hình 2 — F-07 — Dashboard sau đăng nhập desktop](evidence/screens/01-desktop-dashboard.png)

*Hình 2 — F-07 — Dashboard sau đăng nhập; `scrollWidth=1440`, không overflow.*

![Hình 3 — F-07 — Danh sách plugin, lọc "employee"](evidence/screens/02-desktop-plugin-list-filter.png)

*Hình 3 — F-07 — Lọc còn 1 plugin `employee`; ghi nhận filter không đồng bộ URL (OBS-04).*

![Hình 4 — F-07 — Plugin list light theme](evidence/screens/04-desktop-plugin-list-light.png)

*Hình 4 — F-07 — Plugin list ở theme sáng, desktop 1440×900.*

![Hình 5 — F-07 — Chi tiết plugin light theme](evidence/screens/11-desktop-plugin-detail-light.png)

*Hình 5 — F-07 — Detail panel `employee`, URL giữ trạng thái sau Back/Forward; theme sáng.*

![Hình 6 — F-07 — Chi tiết plugin dark theme](evidence/screens/03-desktop-plugin-detail-route.png)

*Hình 6 — F-07 — Detail panel ở theme tối; ảnh full viewport 1440×900.*

![Hình 7 — F-07 — Đăng nhập mobile 390×844](evidence/screens/12-mobile-login.png)

*Hình 7 — F-07 — Login mobile 390×844; không overflow.*

![Hình 8 — F-07 — Danh sách plugin mobile](evidence/screens/09-mobile-plugin-list.png)

*Hình 8 — F-07 — Plugin list mobile; `scrollWidth=390`; search input 26px (OBS-04).*

![Hình 9 — F-07 — Menu mobile mở](evidence/screens/05-mobile-plugin-list-menu.png)

*Hình 9 — F-07 — Menu mobile mở; có theme/language controls.*

![Hình 10 — F-07 — Mobile theme sáng](evidence/screens/06-mobile-theme-light-menu.png)

*Hình 10 — F-07 — Mobile chọn theme Sáng; `localStorage=openerp_theme=LIGHT`.*

![Hình 11 — F-07 — Mobile theme tối](evidence/screens/07-mobile-theme-dark-menu.png)

*Hình 11 — F-07 — Mobile chọn theme Tối; `html class="dark ion-palette-dark"`.*

![Hình 12 — F-07 — Mobile i18n English](evidence/screens/08-mobile-menu-i18n-en.png)

*Hình 12 — F-07 — Đổi ngôn ngữ sang English; H1 "Plugin management"; quay lại VI sau đó.*

![Hình 13 — F-07 — Chi tiết plugin mobile](evidence/screens/13-mobile-plugin-detail.png)

*Hình 13 — F-07 — Detail plugin mobile 390×844; không overflow.*

### F-07b — Browser regression 1.5 (giữ nguyên bằng chứng 1.6; dev web + backend thật, 2026-12-14)

> **1.6:** W9 không thay đổi UI/frontend (chỉ migration `V1.0.1`/manifest, Core `V11.0.5` grant + `PluginMigrationExecutor`). QA giữ nguyên 11 ảnh desktop/mobile và kết quả console/overflow của 1.5 làm bằng chứng hiện hành; không chạy lại browser trong 1.6.

**Kịch bản:** đăng nhập tenant `Integration Tenant` → dashboard → `/settings/plugins` → lọc `employee` → mở detail drawer → F5/Back/Forward → Escape → theme Sáng/Tối/System → i18n vi/en → viewport mobile 390×844 → menu/drawer/detail.

| Kiểm tra | Kết quả |
| :--- | :--- |
| Desktop 1440×900, overflow | `scrollWidth=1440`, `innerWidth=1440` — Pass |
| Mobile 390×844, overflow | `scrollWidth=390`, `innerWidth=390` — Pass |
| Route state F5/Back/Forward | `/settings/plugins/all/-/20/1/employee/detail` giữ sau F5; Back → list; Forward → detail — Pass |
| Drawer + Escape | Escape đóng drawer, URL về `.../-/list` — Pass |
| Theme | Tối `html.dark ion-palette-dark`/`localStorage=DARK`; Sáng class rỗng/`LIGHT` — Pass |
| i18n | EN → H1 "Plugin management", `html lang=en`; VI quay lại — Pass |
| Console | `agent-browser errors` rỗng; `[error]` = 0; 6 `[warning]` `PLUGIN_HOST_RENDER_ERROR` notification-bell (OBS-04) |
| Touch target mobile | 2 phần tử <40px: nút "Thu gọn menu" 28×28, search input cao 26px (OBS-04) |
| Stable ID | Card/action plugin có `settings-plugins-plugin-marketplace-*`; search input/theme/language chưa có `id` (OBS-04) |
| Zero-Emoji / i18n thô | 0 emoji; nhiều key `PLUGIN_*_NAME/DESCRIPTION` hiển thị thô (OBS-04, UI hiện hữu) |

![Hình 14 — 1.5 — Đăng nhập desktop 1440×900](evidence/screens/S21-035_00_desktop_login.png)

*Hình 14 — 1.5 — Đăng nhập desktop 1440×900 trên dev web; form có `#auth-login-email`/`#auth-login-password`/`#auth-login-submit`.*

![Hình 15 — 1.5 — Dashboard sau đăng nhập](evidence/screens/S21-035_01_desktop_dashboard.png)

*Hình 15 — 1.5 — Dashboard tenant `Integration Tenant`; không page error, `scrollWidth=1440`.*

![Hình 16 — 1.5 — Danh sách 9 plugin desktop](evidence/screens/S21-035_02_desktop_plugin_list.png)

*Hình 16 — 1.5 — Danh sách 9 plugin đã cài; card/action có stable ID.*

![Hình 17 — 1.5 — Lọc employee desktop](evidence/screens/S21-035_03_desktop_plugin_filter_employee.png)

*Hình 17 — 1.5 — Lọc còn 1 card `employee`; URL không đổi (OBS-04).*

![Hình 18 — 1.5 — Drawer detail employee desktop](evidence/screens/S21-035_04_desktop_plugin_detail_employee.png)

*Hình 18 — 1.5 — Drawer detail `employee`, URL `.../employee/detail`; giữ sau F5/Back/Forward.*

![Hình 19 — 1.5 — Theme tối desktop](evidence/screens/S21-035_05_desktop_theme_dark.png)

*Hình 19 — 1.5 — Theme Tối; `html class="dark ion-palette-dark"`.*

![Hình 20 — 1.5 — Theme sáng desktop](evidence/screens/S21-035_06_desktop_theme_light.png)

*Hình 20 — 1.5 — Theme Sáng; `html` class rỗng, `localStorage=DARK→LIGHT`.*

![Hình 21 — 1.5 — i18n English desktop](evidence/screens/S21-035_07_desktop_i18n_en.png)

*Hình 21 — 1.5 — Chuyển English; H1 "Plugin management", `html lang=en`.*

![Hình 22 — 1.5 — Danh sách plugin mobile 390×844](evidence/screens/S21-035_08_mobile_plugin_list.png)

*Hình 22 — 1.5 — Mobile 390×844; `scrollWidth=390`, không overflow.*

![Hình 23 — 1.5 — Menu mobile mở](evidence/screens/S21-035_09_mobile_menu.png)

*Hình 23 — 1.5 — Menu mobile mở; điều hướng + theme/language controls.*

![Hình 24 — 1.5 — Detail plugin mobile](evidence/screens/S21-035_10_mobile_plugin_detail.png)

*Hình 24 — 1.5 — Detail plugin mobile 390×844; không overflow.*

## 6. Defect và ghi nhận

### 6.1. Bug phải tách file

| ID | Severity | Mô tả | Expected / Actual | Trạng thái | Owner |
| :--- | :--- | :--- | :--- | :--- | :--- |
| [BUG-326](../07_items/BUG-326_cross_plugin_write_fanout_identity_spoof.md) | **High** | `/api/v1/internal/cross-plugin-writes` tin shared fanout token + header `X-Tenant-Id`/`X-Plugin-Key`; mọi plugin container có token nên giả tenant/plugin nguồn, enqueue ghi chéo tenant | Kỳ vọng: identity từ service JWT/mTLS, không từ header; **thực tế sau hotfix:** chỉ `PLUGIN_SERVICE` JWT là identity; fanout/header spoof → 403 + audit DENY; không outbox tenant giả | **Resolved** — QA retest 2026-12-09 (30/30 core, gồm 14/14 resource; 2/2 Kafka/OutboxDisabled); xem §4.3 | Developer/Architect (TASK-610) |
| [BUG-327](../07_items/BUG-327_platform_catalog_route_shadow.md) | **High** | `PlatformCatalogFanoutResource` literal `/api/v1/platform/plugins/catalog` chiếm subtree, mọi mode/credential/detail/installations của catalog trả 404 | Kỳ vọng: catalog route match như plugin khác; fanout/sync giữ URL. **Thực tế sau fix:** catalog + employee mode 200; detail/installations 200; fanout URL tới service; sync route giữ URL | **Resolved** — QA retest 2026-12-09 (`PlatformCatalogRouteTest` 4/4; §4.4) | Developer (HANDOFF-S21-026) / QA |
| [BUG-328](../07_items/BUG-328_document_template_direct_rls_parity.md) | **High** | document-template DIRECT đọc 0 row do RLS legacy `app.tenant_id`; fix V1.0.2 dùng `public.op_plugin_tenant()` | Kỳ vọng: DIRECT/GATEWAY parity. **Thực tế 1.6:** trên tenant nâng cấp, V1.0.2 áp dụng; 16/16 policy `op_plugin_tenant()`; bound role không GUC 6 row/3 ACTIVE, GUC spoof inert, unbound 0 row; fresh install 16/16 | **Resolved theo QA retest 1.6** — `S21-040_01/02/03/04`; §4.6 (đề nghị PM/Dev cập nhật file bug) | Developer W8 / PM |
| [BUG-329](../07_items/BUG-329_document_template_v101_checksum_upgrade_block.md) | **High** | `V1.0.1__system_seeded_templates.sql` bị sửa nội dung không bump version; checksum `28ef…`→`a704…`; tenant cũ fail `PLUGIN_MIGRATION_CHECKSUM_MISMATCH: 1.0.1`, `PluginSchemaBootstrap` skip document-template, V1.0.2/BUG-328 không áp dụng; policy legacy GUC, DIRECT 0 row | Kỳ vọng: upgrade tenant cũ áp V1.0.2, policy 16 bảng `op_plugin_tenant()`, DIRECT parity. **Thực tế 1.6:** clone history `28ef…` boot Core hiện hành → V1.0.2 áp dụng 1 migration, **0 mismatch**, không skip, 16/16 policy, DIRECT 6/3 | **Resolved theo QA retest 1.6** — `S21-040_01/02/05`; §4.6 (đề nghị PM/Dev cập nhật file bug) | Developer (W9) / PM |

### 6.2. Ghi nhận Medium/Low (không tạo bug file; PM quyết định backlog)

| ID | Mức | Mô tả | Ảnh hưởng / owner |
| :--- | :--- | :--- | :--- |
| OBS-01 | Medium | Không có scheduler production gọi `PluginDbCredentialService.expireDue`/rotation job; `expireDue` chỉ được test gọi. Role hết hạn không được terminate/drop tự động, credential có thể còn `ACTIVE` trong DB; runbook mô tả job không tồn tại | Rủi ro vận hành/role accumulation; owner `sdlc-developer` (TASK-598/619); QA không nâng High vì `VALID UNTIL` vẫn chặn login mới và SDK renew trước hạn |
| OBS-02 | Medium | `PluginDbSettingsJob` khi thiếu DBA identity fallback datasource `openerp_app`; `pendingBindings()` bị RLS trả 0 row nên job **im lặng không làm gì**, không fail-closed/alert | Role PENDING tồn đọng; owner Developer/ops (TASK-619) |
| OBS-03 | Medium | Platform list/rotate/revoke credential chưa ghi audit `PLATFORM_ACCESS`/metric ở application layer (S-20) | Thiếu audit truy cập platform; owner Developer (TASK-604/598); TASK-604 đã ghi Not Run |
| OBS-04 | Medium/Low | UI hiện hữu (ngoài Sprint 21): filter plugin không sync URL; search input/theme/language thiếu `id` ổn định; touch target 26–28px tại mobile; console warning `PLUGIN_HOST_RENDER_ERROR` notification-bell lặp lại; nhiều key `PLUGIN_*_NAME/DESCRIPTION` hiển thị thô, banner "Không thể hiển thị plugin này" | Không thuộc AC-S21-16 (không có UI Sprint 21); owner Frontend/backlog; browser regression 1.5 vẫn Pass với 0 `console.error` |
| OBS-05 | Medium | **`HANDOFF-S21-017` contract alignment chưa có trong working tree:** 401 vẫn trả `UNAUTHORIZED` (thiếu/sai token) và `TENANT_CONTEXT_REQUIRED` (thiếu claim tenant), chưa có `CROSS_PLUGIN_WRITE_SERVICE_TOKEN_REQUIRED`/`_INVALID`/`_TENANT_REQUIRED`; audit DENY vẫn dùng hằng `AUDIT_*_KEY` trong `CrossPluginWriteService`, `CrossPluginWritePayloadKey` chưa có `DECISION`/`REASON`/`CODE`. DES-API 1.0 §3.1 là Draft/NOT READY nên không dùng làm oracle chặn BUG-326; hành vi bảo mật vẫn fail-closed | Lệch hợp đồng/mã lỗi; owner Developer/TASK-610; PM cần reissue/kiểm tra HANDOFF-S21-017 trước khi coi contract aligned; không nâng High vì không tạo lỗ hổng |
| OBS-06 | Medium | **Thứ tự kiểm fanout vs JWT lệch ADR/DES:** ADR-S21-003 1.0 §2.2.4 và DES-API 1.0 §3.1 ghi fanout token **không kèm JWT hợp lệ → 401**, kèm JWT hợp lệ → 403; code kiểm fanout trước khi parse JWT nên mọi request có `X-Plugin-Fanout-Token` (không JWT) trả 403 `_FANOUT_FORBIDDEN` (đúng `HANDOFF-S21-015` và test hiện hành). Bảo mật fail-closed nhưng contract chưa đồng bộ | PM/Architect chốt một thứ tự và cập nhật ADR/DES hoặc work order; QA không tự sửa design |
| OBS-07 | Low | **Test harness Kafka chưa cô lập topic:** lần chạy đầu `CrossPluginWriteKafkaTest` fail `expected: <1> but was: <3>` vì `openerp.events` còn message từ lượt QA trước, consumer `auto-offset-reset=earliest` ghi 2 outbox ack thất bại; `setUp` chỉ dọn DB. Sau khi xóa/tạo lại topic, 2/2 PASS. **1.4 lặp lại:** QA override sang topic `openerp.events.qa14` nhưng assertion DLQ hardcode `openerp.events.dlq` nên fail 1/2; làm sạch topic mặc định rồi chạy lại **2/2 PASS**. Không phải lỗi sản phẩm/BUG-326/327 | Test isolation; owner QA/Dev test; đề nghị dùng topic riêng hoặc dọn topic trước test |
| OBS-08 | Low | **T21 harness cold-start timeout (1.5):** hai lần chạy đầu fail ở `Created form definition via Core Runtime Gateway` do form container gọi Core gRPC `form.insert` trả `DEADLINE_EXCEEDED code=PLUGIN_DATA_GATEWAY_UNAVAILABLE` khi máy đang tải (Core cold start + dev backend/observability). Gọi lại warm thủ công cùng payload trả **200 `FORM_CREATED` trong 4.6s** (`S21-035_10c`); **clean rerun sau khi giải phóng tài nguyên `T21_3CONTAINER_E2E_RESULT=PASS`** (`S21-035_10d`). Không phải lỗi nghiệp vụ đã chứng minh | Test harness readiness/timeout; owner QA/Dev test; đề nghị warm-up hoặc tăng `openerp.plugin.gateway.timeout-seconds` cho harness |
| OBS-09 | Low | **Upgrade cần refresh `plugin_versions.manifest` từ onprem bundle:** clone DB tenant cũ kế thừa manifest `1.0.1` checksum cũ `a704…`; nếu boot Core ở `runtime.mode=container` (không chạy `OnpremPluginCatalogSeeder`) thì executor fail-closed vì manifest DB lệch file `28ef…`. Trong mô hình onprem (`runtime.mode=inprocess` của backend-bundle) seeder refresh manifest trước bootstrap — 1.6 chứng minh `PLUGIN_CATALOG_SEED_OK` rồi mới áp V1.0.2. Không phải lỗi sản phẩm nhưng là điều kiện vận hành/upgrade cần giữ | Owner PM/Dev/ops; ghi runbook nâng cấp: bundle manifest phải là nguồn sự thật và seeder phải chạy trước bootstrap |

## 7. Kiểm chứng bổ trợ

| Hạng mục | Lệnh/cách chạy | Kết quả | Ghi chú |
| :--- | :--- | :--- | :--- |
| Backend compile | `mvn -f src/backend/pom.xml -DskipTests -q compile` | PASS exit 0 | `00-compile.log` |
| Backend JUnit PostgreSQL/Redis thật | 6 nhóm test ở mục 4.1 | 139/139 PASS | Không H2/mock |
| SDK JUnit + direct PostgreSQL | `mvn -f plugins/sdk/pom.xml test` | 35/35 PASS | Direct 16/16, replica 2 DB thật |
| Eventhub/Kafka thật | 5 class TASK-610 | 27/27 PASS | Kafka `localhost:9092` |
| R3 retirement/in-process | `PluginDataProtocolRetirementTest,PluginDataProtocolRetiredSwitchTest,OnpremInProcessRegressionTest,PluginDataGatewayTest` | 27/27 PASS | QA rerun working tree; `16-r3-retirement-regression.log` |
| R3 outbox/RLS | `CrossPluginWriteOutboxTest,CrossPluginWriteConsumerTest,CrossPluginWriteInternalResourceTest,OutboxRlsIsolationTest` | 30/30 PASS | QA rerun; `17-r3-outbox-rls.log` |
| Migration lifecycle | `PluginMigrationExecutorTest,PluginMigrationLifecycleTest,PluginEntityRegistrarVerifyTest,PluginMigrationSchemaGuardTest,PluginProvisionerChainPgTest` | 16/16 PASS | DB `openerp_test_s21f`; `18-migration-lifecycle.log` |
| SQL harness Wave1 | `run_wave1_db_checks.sh` | PASS | S21A01–A16 |
| SQL harness Package E | `run_package_e_checks.sh` | PASS | View/security/audit/platform |
| SQL harness S-26 | `run_s26_db_checks.sh` | PASS | varchar(64) + 3 action |
| Plugin package | `mvn -f plugins/pom.xml -DskipTests -q package` | PASS | 9/9 `quarkus-run.jar` |
| CLI rollout/manifest | `npm --prefix tools/open-erp-cli test` | 15/15 PASS | validate 2.1 + dry-run |
| Docs check (1.0–1.2) | `check-docs.mjs` (trước và sau khi thêm TP/TR) | PASS 1860 link/0 error; 653 item | AC-S21-15; `10-`/`14-check-docs` |
| Stable ID coverage | Rà `#id` UI hiện hữu | Not Run/N/A | Sprint 21 không có UI; OBS-04 |
| Secret/PII log scan | `docker logs openerp-postgres-primary` + grep log test | PASS — không thấy password/secret literal; chỉ có `password authentication failed`/role name | `openerp_app` không set `log_statement=all`; residual D07 ghi mục 8 |
| Retest BUG-326 core | `CrossPluginWriteInternalResourceTest,CrossPluginWriteOutboxTest,CrossPluginWriteConsumerTest` | **30/30 PASS**, exit 0 | PostgreSQL/Redis thật; `19-bug326-retest.log` |
| Retest BUG-326 Kafka | `CrossPluginWriteKafkaTest,CrossPluginWriteOutboxDisabledTest` | **2/2 PASS**, exit 0 sau khi làm sạch topic | Kafka 7.6.0 thật; `20-` (lần đầu fail do backlog)/`21-bug326-kafka-retest-clean.log` |
| QA 1.4 Core cross-plugin | 16 lớp test (mục 4.4 #1) trên DB `openerp_qa_s21_14`, Redis index 3, port 18098 | **79/79 PASS**, exit 0 | `35-qa-s21-1.4-core-crossplugin.log` |
| QA 1.4 Kafka DLQ | `CrossPluginWriteKafkaTest` trên topic mặc định đã làm sạch | **2/2 PASS**, exit 0 | `36b-qa-s21-1.4-kafka-dlq-clean.log`; lần đầu `36-` fail do QA override topic/OBS-07 |
| QA 1.4 plugin applier/producer | `mvn -f plugins/pom.xml -pl employee/catalog/form test` | **39/39 + 18/18 + 23/23 PASS**, exit 0 | `32-`/`33-`/`34-qa-s21-1.4-*`; PostgreSQL `openerp_dev` schema tạm |
| QA 1.4 BUG-327 route | `PlatformCatalogRouteTest` focused | **4/4 PASS**, exit 0 | `37-qa-s21-1.4-bug327.log` |
| QA 1.4 PII/log/role scan | Pattern scan log + grant outbox/retry + audit detail | **0 match PII/secret; plugin role không grant `event_outbox`/`event_consumer_retry`; 0 PII value trong audit** | `38-qa-s21-1.4-pii-log-scan.log` |
| Docs check (1.4) | `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs` | **PASS** (xem lịch sử 1.4) | `39-qa-s21-1.4-check-docs.log` |
| QA 1.5 SDK | `mvn -f plugins/sdk/pom.xml test` | **58/58 PASS**, exit 0 | `S21-035_01_sdk_tests.log` |
| QA 1.5 9 plugin | `mvn -f plugins/pom.xml -pl catalog,organization,in-app-notification,employee,workflow,form,attendance,document-template,office-webapp test` | **282/282 PASS**, exit 0 | `S21-035_02_plugin_tests.log` |
| QA 1.5 Core targeted | 13 lớp, HTTP 18081/gRPC 19001/Redis 4 | **84/84 PASS**, exit 0 | `S21-035_03_core_targeted.log` |
| QA 1.5 Observability/audit | `PluginDbObservabilityAndPlatformAuditTest`, 18082/19002/Redis 6 | **3/3 PASS**, exit 0 | `S21-035_11_observability.log` |
| QA 1.5 Q13 E2E | `run_q13_backup_restore_health_e2e.ps1` | **Q13_E2E_RESULT=PASS**, exit 0 | `S21-035_09_q13_e2e.log` |
| QA 1.5 T21 E2E | `run_t21_3container_e2e.ps1` | **T21_3CONTAINER_E2E_RESULT=PASS**, exit 0 | `S21-035_10d_t21_clean.log` |
| QA 1.5 BUG-328 | `DocumentTemplateTenantRlsRoleBindingPostgresTest` + DB clone probe | **6/6 PASS**; 16/16 policy; 6 row/3 ACTIVE; unbound 0 | `S21-035_02`; `S21-035_05` |
| QA 1.5 BUG-329 upgrade | Core boot trên `openerp_qa_s21_15_upgrade` | **FAIL** checksum 1.0.1, V1.0.2 không áp dụng | `S21-035_07_upgrade_checksum.log` |
| QA 1.5 Secret/PII scan | Pattern scan log mới (P1–P9) | **0 match** (không in giá trị) | `S21-035_04_secret_scan.log` |
| QA 1.5 Browser | agent-browser desktop 1440×900 + mobile 390×844 | 0 page/console error; overflow 0; ảnh 14–24 | `S21-035_00…10_*.png` |
| Docs check (1.5) | `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs` | **PASS** (chạy sau cập nhật TR 1.5) | `S21-035_12_check_docs.log` |
| QA 1.6 upgrade clone | Clone `openerp_s21v11r2` + boot Core hiện hành (HTTP 18091/gRPC 19091/Redis 5) | **PASS** — V1.0.2 áp dụng, 0 mismatch, 16/16 `op_plugin_tenant()` | `S21-040_01_upgrade_checksum.log` |
| QA 1.6 DIRECT parity | Bound role ACTIVE không GUC / GUC spoof / unbound role trên clone upgrade | **PASS** — 6 row/3 ACTIVE, spoof inert, unbound 0 | `S21-040_02_bug328_direct_parity.log` |
| QA 1.6 document-template | `mvn -f plugins/pom.xml -B -ntp -pl document-template test` | **16/16 PASS**, exit 0 | `S21-040_03_document_template_tests.log` |
| QA 1.6 Core targeted | 8 lớp migration/gateway/onprem (mục 4.6 #7) | **41/41 PASS**, exit 0 | `S21-040_04_core_targeted.log` |
| QA 1.6 fresh install/grants | `DocumentTemplateUpgradeImmutableMigrationPgTest` + `information_schema.role_column_grants` | **PASS** — GUC unset, chỉ `id|SELECT`, 0 table grant | `S21-040_05_fresh_install_grants.log` |
| QA 1.6 T21 E2E | `run_t21_3container_e2e.ps1` | **T21_3CONTAINER_E2E_RESULT=PASS**, exit 0 | `S21-040_06_t21_e2e.log` |
| QA 1.6 Secret/PII scan | Pattern scan 6 log + bundle manifest | **0 match** | `S21-040_07_secret_scan.log` |
| QA 1.6 Docs check | `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs` | **PASS** — 51 file, 1885 link, 666 item, 0 error | `S21-040_08_check_docs.log` |

Trích log `check-docs`:

```json
{
  "markdownFiles": 51,
  "checkedLinks": 1865,
  "checkedItems": 653,
  "checkedDocumentIds": 22,
  "errors": []
}
```

## 8. Rủi ro tồn đọng và giới hạn

1. **BUG-329/328 Resolved tại retest 1.6** — clone tenant cũ history `28ef…` boot Core hiện hành áp V1.0.2, 0 checksum mismatch, 16/16 policy `op_plugin_tenant()`; DIRECT parity 6/3; fresh install GUC unset. Không còn Critical/High mở. OBS-05/OBS-06 vẫn cần PM/Architect chốt hợp đồng (không chặn sign-off kỹ thuật Sprint 21).
2. **AC-S21-13 Pass** — T21-01…15 Pass, T21-11 container thật, T21-08 S-30/410, retirement/regression Pass, upgrade tenant cũ áp V1.0.2 và document-template DIRECT parity 6/3; 9/9 DIRECT đạt trên fresh install + upgrade. TASK-611/621/622/623/629 chờ PM chuyển trạng thái sau DoD.
3. **T21-15/M-12 đã có quyết định A1 (CONF 1.3, 2026-12-12) và Pass 1.5** — `ack-timeout=1800s` > budget 1055s, startup fail-closed, `CrossPluginWriteAckTimeoutTest` 5/5; residual hẹp (target có data trong khi form `FAILED`, ops replay có kiểm soát, không `LATE_APPLIED`) đã được chấp nhận, không mở trạng thái mới.
4. **AC-S21-14/11 Pass (1.5)** — SDK backup/restore MinIO 2/2 + health 5/5; Q13 E2E thật (Core container + PG16 + MinIO) PASS. Residual: retention/rotation/encryption at-rest thuộc ops (S-32); PgBouncer/replica chưa chạy lại.
5. **AC-S21-04 Pass (1.5)** — 10 contract view `api_*_v` trong 9 manifest 2.1; A2 PII allowlist (`api_employee_profile_v`, `api_form_response_v`) có trong manifest; plugin dual-mode/contract tests Pass. Residual: audit truy cập view ở mức DB/log sink, không có runtime 9/9 đầy đủ trong lượt này.
6. **AC-S21-06 Pass (1.6)** — migration/checksum/lock/rollback Pass; upgrade tenant cũ history `28ef…` → V1.0.2, 0 mismatch; fresh install GUC unset + grant tối thiểu `SELECT(id)`. Residual: PgBouncer/replica/DEDICATED và encryption at-rest vẫn chưa chạy lại (mục 8.8–8.10).
7. **AC-S21-09/12 Pass (1.5)** — quota/timeout/row Pass; Prometheus `/q/metrics` + 7 alert rules; `PLATFORM_ACCESS` audit + metric + Core-read log sink test 3/3 Pass. Residual: alert rules chưa deploy vào Prometheus server thật (chỉ YAML + metric endpoint).
8. **PgBouncer** — Blocked; transaction pooling không dùng `session_user`, chưa có môi trường test.
9. **DEDICATED DB, read replica Core routing** — DEDICATED descriptor/restore chưa route; SDK replica test dùng 2 DB thật nhưng Core descriptor DEDICATED Not Run.
10. **Shadow E2E** — facade unit Pass; shadow read với Core gateway + credential thật Not Run.
11. **Kafka DLQ topic thật** — 1.4 đã chạy `CrossPluginWriteKafkaTest` 2/2 trên Kafka thật, gồm DLQ `openerp.events.dlq`; replay DLQ có kiểm soát quy mô production chưa chạy.
12. **Residual log/PII D07/S-19** — `log_statement='all'` có thể ghi literal SQL; scan 1.4 không thấy PII/secret trong log QA, 0 PII value trong audit; không tuyên bố tuyệt đối, retention/redaction/encryption at-rest (S-32) thuộc ops.
13. **UI regression baseline** — onprem image `1.0.0` (Sprint 20 build) có cảnh báo notification-bell/i18n thô; ghi OBS-04, không dùng làm Pass cho AC-S21-16 (N/A).
14. **Không tuyên bố DoD/Closure** — QA chỉ báo verdict; PM/khách hàng quyết định.

## 9. Evidence index

| Hình | File | Flow | Viewport | Ngày / version |
| :--- | :--- | :--- | :--- | :--- |
| 1 | `evidence/screens/10-desktop-login.png` | F-07 | 1440×900 | 2026-12-08 / 1.0 |
| 2 | `evidence/screens/01-desktop-dashboard.png` | F-07 | 1440×900 | 2026-12-08 / 1.0 |
| 3 | `evidence/screens/02-desktop-plugin-list-filter.png` | F-07 | 1440×900 | 2026-12-08 / 1.0 |
| 4 | `evidence/screens/04-desktop-plugin-list-light.png` | F-07 | 1440×900 | 2026-12-08 / 1.0 |
| 5 | `evidence/screens/11-desktop-plugin-detail-light.png` | F-07 | 1440×900 | 2026-12-08 / 1.0 |
| 6 | `evidence/screens/03-desktop-plugin-detail-route.png` | F-07 | 1440×900 | 2026-12-08 / 1.0 |
| 7 | `evidence/screens/12-mobile-login.png` | F-07 | 390×844 | 2026-12-08 / 1.0 |
| 8 | `evidence/screens/09-mobile-plugin-list.png` | F-07 | 390×844 | 2026-12-08 / 1.0 |
| 9 | `evidence/screens/05-mobile-plugin-list-menu.png` | F-07 | 390×844 | 2026-12-08 / 1.0 |
| 10 | `evidence/screens/06-mobile-theme-light-menu.png` | F-07 | 390×844 | 2026-12-08 / 1.0 |
| 11 | `evidence/screens/07-mobile-theme-dark-menu.png` | F-07 | 390×844 | 2026-12-08 / 1.0 |
| 12 | `evidence/screens/08-mobile-menu-i18n-en.png` | F-07 | 390×844 | 2026-12-08 / 1.0 |
| 13 | `evidence/screens/13-mobile-plugin-detail.png` | F-07 | 390×844 | 2026-12-08 / 1.0 |
| — | `evidence/logs/00-compile.log` | build | — | 2026-12-08 / 1.0 |
| — | `evidence/logs/01-credential-secret-settings.log` | F-01 | — | 2026-12-08 / 1.0 |
| — | `evidence/logs/02-sdk-tests.log` | F-01/02/05 | — | 2026-12-08 / 1.0 |
| — | `evidence/logs/03-package-e-db-checks.log` | F-02 | — | 2026-12-08 / 1.0 |
| — | `evidence/logs/04-security-contract-view.log` | F-02 | — | 2026-12-08 / 1.0 |
| — | `evidence/logs/05-backup-restore-health.log` | F-04 | — | 2026-12-08 / 1.0 |
| — | `evidence/logs/06-dto-contract.log` | F-01/02 | — | 2026-12-08 / 1.0 |
| — | `evidence/logs/07-wave1-db-checks.log` | F-03 | — | 2026-12-08 / 1.0 |
| — | `evidence/logs/08-s26-audit-action.log` | F-03 | — | 2026-12-08 / 1.0 |
| — | `evidence/logs/09-eventhub-kafka.log` | F-05 | — | 2026-12-08 / 1.0 |
| — | `evidence/logs/10-check-docs.log` | F-06 | — | 2026-12-08 / 1.0 |
| — | `evidence/logs/11-plugin-package.log` | F-05 | — | 2026-12-08 / 1.0 |
| — | `evidence/logs/12-cli-tests.log` | F-05 | — | 2026-12-08 / 1.0 |
| — | `evidence/logs/13-manifest-tests.log` | F-03/05 | — | 2026-12-08 / 1.0 |
| — | `evidence/logs/14-check-docs-after-trtp.log` | F-06 | — | 2026-12-08 / 1.0 |
| — | `evidence/logs/15-browser-metrics-console.log` | F-07 | 1440×900 + 390×844 | 2026-12-08 / 1.0 |
| — | `evidence/logs/16-r3-retirement-regression.log` | F-05 | — | 2026-12-08 / 1.1 |
| — | `evidence/logs/17-r3-outbox-rls.log` | F-05 | — | 2026-12-08 / 1.1 |
| — | `evidence/logs/18-migration-lifecycle.log` | F-03 | — | 2026-12-08 / 1.2 |
| — | `evidence/logs/19-bug326-retest.log` | F-02/F-05 | — | 2026-12-09 / 1.3 |
| — | `evidence/logs/20-bug326-kafka-retest.log` | F-05 | — | 2026-12-09 / 1.3 (lần đầu fail do backlog topic — OBS-07; không dùng làm PASS) |
| — | `evidence/logs/21-bug326-kafka-retest-clean.log` | F-05 | — | 2026-12-09 / 1.3 (rerun sạch 2/2 PASS) |
| — | `evidence/logs/23-check-docs-after-bug326-retest.log` | F-06 | — | 2026-12-09 / 1.3 |
| — | `evidence/logs/31-qa-s21-1.4-sdk-install.log` | F-05 | — | 2026-12-09 / 1.4 |
| — | `evidence/logs/32-qa-s21-1.4-employee-applier.log` | F-05 | — | 2026-12-09 / 1.4 |
| — | `evidence/logs/33-qa-s21-1.4-catalog-applier.log` | F-05 | — | 2026-12-09 / 1.4 |
| — | `evidence/logs/34-qa-s21-1.4-form-producer.log` | F-05 | — | 2026-12-09 / 1.4 |
| — | `evidence/logs/35-qa-s21-1.4-core-crossplugin.log` | F-05 | — | 2026-12-09 / 1.4 |
| — | `evidence/logs/36-qa-s21-1.4-kafka-dlq.log` | F-05 | — | 2026-12-09 / 1.4 (lần đầu fail do QA override topic — OBS-07; không dùng làm PASS) |
| — | `evidence/logs/36b-qa-s21-1.4-kafka-dlq-clean.log` | F-05 | — | 2026-12-09 / 1.4 (rerun sạch 2/2 PASS) |
| — | `evidence/logs/37-qa-s21-1.4-bug327.log` | F-05 | — | 2026-12-09 / 1.4 |
| — | `evidence/logs/38-qa-s21-1.4-pii-log-scan.log` | F-05 | — | 2026-12-09 / 1.4 |
| — | `evidence/logs/39-qa-s21-1.4-check-docs.log` | F-06 | — | 2026-12-09 / 1.4 |
| 14 | `evidence/screens/S21-035_00_desktop_login.png` | F-07b | 1440×900 | 2026-12-14 / 1.5 |
| 15 | `evidence/screens/S21-035_01_desktop_dashboard.png` | F-07b | 1440×900 | 2026-12-14 / 1.5 |
| 16 | `evidence/screens/S21-035_02_desktop_plugin_list.png` | F-07b | 1440×900 | 2026-12-14 / 1.5 |
| 17 | `evidence/screens/S21-035_03_desktop_plugin_filter_employee.png` | F-07b | 1440×900 | 2026-12-14 / 1.5 |
| 18 | `evidence/screens/S21-035_04_desktop_plugin_detail_employee.png` | F-07b | 1440×900 | 2026-12-14 / 1.5 |
| 19 | `evidence/screens/S21-035_05_desktop_theme_dark.png` | F-07b | 1440×900 | 2026-12-14 / 1.5 |
| 20 | `evidence/screens/S21-035_06_desktop_theme_light.png` | F-07b | 1440×900 | 2026-12-14 / 1.5 |
| 21 | `evidence/screens/S21-035_07_desktop_i18n_en.png` | F-07b | 1440×900 | 2026-12-14 / 1.5 |
| 22 | `evidence/screens/S21-035_08_mobile_plugin_list.png` | F-07b | 390×844 | 2026-12-14 / 1.5 |
| 23 | `evidence/screens/S21-035_09_mobile_menu.png` | F-07b | 390×844 | 2026-12-14 / 1.5 |
| 24 | `evidence/screens/S21-035_10_mobile_plugin_detail.png` | F-07b | 390×844 | 2026-12-14 / 1.5 |
| — | `evidence/logs/S21-035_01_sdk_tests.log` | F-01/02/04/05 | — | 2026-12-14 / 1.5 |
| — | `evidence/logs/S21-035_02_plugin_tests.log` | F-01/02/04/05 | — | 2026-12-14 / 1.5 |
| — | `evidence/logs/S21-035_03_core_targeted.log` | F-05 | — | 2026-12-14 / 1.5 |
| — | `evidence/logs/S21-035_04_secret_scan.log` | Bảo mật | — | 2026-12-14 / 1.5 |
| — | `evidence/logs/S21-035_05_bug328_direct_parity.log` | BUG-328 | — | 2026-12-14 / 1.5 |
| — | `evidence/logs/S21-035_07_upgrade_checksum.log` | BUG-329 | — | 2026-12-14 / 1.5 |
| — | `evidence/logs/S21-035_09_q13_e2e.log` | F-04 | — | 2026-12-14 / 1.5 |
| — | `evidence/logs/S21-035_10_t21_e2e.log` | F-05 | — | 2026-12-14 / 1.5 (fail cold-start `form.insert`, OBS-08; không dùng làm PASS) |
| — | `evidence/logs/S21-035_10b_t21_e2e_rerun.log` | F-05 | — | 2026-12-14 / 1.5 (fail lặp lại cold-start, OBS-08; không dùng làm PASS) |
| — | `evidence/logs/S21-035_10c_t21_instrumented.log` | F-05 | — | 2026-12-14 / 1.5 (instrumented: 503 `PLUGIN_DATA_GATEWAY_UNAVAILABLE`, warm call 200; OBS-08) |
| — | `evidence/logs/S21-035_10d_t21_clean.log` | F-05 | — | 2026-12-14 / 1.5 (clean rerun **PASS**) |
| — | `evidence/logs/S21-035_06_backend_dev.log` | F-07 | — | 2026-12-14 / 1.5 (dev backend 8088; không chứa secret) |
| — | `evidence/logs/S21-035_08_web_dev.log` | F-07 | — | 2026-12-14 / 1.5 (dev web 4200) |
| — | `evidence/logs/S21-035_11_observability.log` | F-02 | — | 2026-12-14 / 1.5 |
| — | `evidence/logs/S21-035_12_check_docs.log` | F-06 | — | 2026-12-14 / 1.5 |
| — | `evidence/S21-040_onprem-bundle.json` | Upgrade | — | 2026-12-14 / 1.6 (bundle manifest hiện hành sinh từ `plugins/*/plugin.json`) |
| — | `evidence/logs/S21-040_01_upgrade_checksum.log` | F-03 | — | 2026-12-14 / 1.6 |
| — | `evidence/logs/S21-040_02_bug328_direct_parity.log` | F-03/05 | — | 2026-12-14 / 1.6 |
| — | `evidence/logs/S21-040_03_document_template_tests.log` | F-01/02/05 | — | 2026-12-14 / 1.6 |
| — | `evidence/logs/S21-040_04_core_targeted.log` | F-03/05 | — | 2026-12-14 / 1.6 |
| — | `evidence/logs/S21-040_05_fresh_install_grants.log` | F-03 | — | 2026-12-14 / 1.6 |
| — | `evidence/logs/S21-040_06_t21_e2e.log` | F-05 | — | 2026-12-14 / 1.6 |
| — | `evidence/logs/S21-040_07_secret_scan.log` | Bảo mật | — | 2026-12-14 / 1.6 |
| — | `evidence/logs/S21-040_08_check_docs.log` | F-06 | — | 2026-12-14 / 1.6 |

## 10. Sign-off

| Vai trò | Kết quả | Người/ngày | Nguồn/baseline |
| :--- | :--- | :--- | :--- |
| QA sign-off | **PASS — QA sign-off (1.6)** | `sdlc-qa` / 2026-12-14 | TR-S21-001 1.6; upgrade 28ef→V1.0.2, 0 mismatch, 16/16 policy, DIRECT 6/3, fresh install GUC unset + grant `SELECT(id)`, document-template 16/16, Core targeted 41/41, T21 PASS, secret/PII 0; 0 Critical/High; AC 16 Pass/0 Fail/0 Blocked/1 N/A |
| PM DoD | **Pending** | `sdlc-pm` / — | QA đề nghị PM xác nhận DoD/Closure, cập nhật `BUG-328/329` Resolved trong `07_items`, chuyển TASK-611/621/622/623/629 theo gate; đối soát OBS-04/05/06/09 |
| Customer acceptance | **Pending** | Người dùng/khách hàng / — | Chưa nghiệm thu |

> QA không tuyên bố DoD/Closure và không thay PM/khách hàng. Chỉ retest và cập nhật **cùng file này** khi Dev/PM xử lý xong; giữ nguyên lịch sử Fail/Blocked.

## 11. Lịch sử phiên bản

| Version | Ngày | Tester | Baseline | Thay đổi | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-08 | `sdlc-qa` | `86198b68` + working tree | Lần chạy đầu: 154 test PASS; SQL Wave1/Package E/S-26 PASS; 7 flow; browser desktop/mobile; phát hiện BUG-326 High; AC 9 Pass/7 Blocked/1 N/A | **FAIL — Blocked** |
| 1.1 | 2026-12-08 | `sdlc-qa` | `86198b68` + working tree (R3 landed 23:16–23:22) | R3 TASK-609/612 chuyển In Review; QA rerun 27 retirement/in-process + 30 outbox/RLS PASS; cập nhật AC-S21-13/F-05/risks; TASK-611/621 vẫn Blocked; giữ BUG-326 High Open | **FAIL — Blocked** |
| 1.2 | 2026-12-08 | `sdlc-qa` | `86198b68` + working tree; DB `openerp_test_s21f` | QA rerun migration lifecycle 16/16 PASS trên PostgreSQL 16.16 thật; cập nhật AC-S21-06/F-03; tổng 227 lượt test PASS; giữ BUG-326 High Open và verdict FAIL/Blocked | **FAIL — Blocked** |
| 1.3 | 2026-12-09 | `sdlc-qa` | `86198b68` + working tree; PostgreSQL 16.16/Redis 7.2/Kafka 7.6.0 thật; DB `openerp_test` | Retest BUG-326 độc lập: 30/30 core + 2/2 Kafka/OutboxDisabled PASS (sau khi làm sạch topic); xác nhận fanout/tenant/source spoof → 403 + audit DENY + không outbox; 401 thực tế `UNAUTHORIZED`/`TENANT_CONTEXT_REQUIRED`/`_SOURCE_REQUIRED` (OBS-05), thứ tự fanout lệch ADR/DES (OBS-06); **BUG-326 Resolved**, vẫn 7 AC Blocked và verdict FAIL/Blocked | **FAIL — Blocked** |
| 1.4 | 2026-12-09 | `sdlc-qa` | `86198b68` + working tree; PostgreSQL 16.16/Redis 7.2/Kafka 7.6.0 thật; DB disposable `openerp_qa_s21_14`, Redis index 3, Kafka topic sạch | QA retest độc lập T21-01…15/M-10/M-11/BUG-327: **79/79 Core non-Kafka + 2/2 Kafka + 39/39 employee + 18/18 catalog + 23/23 form PASS** (161 lượt); M-10 gateway/in-process 403 trước auth; M-11 producer/field 403 + audit DENY không value/PII; T21-12/13/14 Pass; **BUG-327 Resolved** (catalog/employee mode 200, fanout/sync giữ URL); T21-08/11/15 Blocked; **AC-S21-13 vẫn Blocked** vì 9/9 DIRECT runtime (TASK-625/626/627) + M-12 Pending user decision; TASK-611/621/622/623 In Review, không Done/QA Pass | **FAIL — Blocked** |
| 1.5 | 2026-12-14 | `sdlc-qa` | `feat/sprint-21-plugin-direct-db` `bd8b9f4b` + working tree (D-20/D-21 + BUG-328); PostgreSQL 16.16/Redis 7.2/Kafka 7.6.0/MinIO thật; Core targeted 18081/19001/Redis 4; observability 18082/19002/Redis 6; Q13 18180; T21 18280–18292; DB clone `openerp_qa_s21_15_v11b`/`openerp_qa_s21_15_upgrade`; dev web 4200 + backend 8088 | Retest độc lập: **SDK 58/58 + 9 plugin 282/282 + Core targeted 84/84 + observability 3/3 PASS** (427 test); **Q13_E2E_RESULT=PASS**; **T21_3CONTAINER_E2E_RESULT=PASS**; BUG-328 fresh DB/test 6/6 + parity 6 row/3 ACTIVE; browser desktop/mobile 0 `console.error`, overflow 0, ảnh 14–24; **phát hiện BUG-329 High**: V1.0.1 sửa nội dung không bump version → `PLUGIN_MIGRATION_CHECKSUM_MISMATCH: 1.0.1`, bootstrap skip, V1.0.2/BUG-328 không áp dụng trên tenant cũ; AC-S21-06 Fail, AC-S21-13 Blocked; T21-01…15 Pass; không sign-off | **FAIL — Blocked** |
| 1.6 | 2026-12-14 | `sdlc-qa` | `feat/sprint-21-plugin-direct-db` `bd8b9f4b` + working tree W9 (`HANDOFF-S21-039`); PostgreSQL 16.16/Redis 7.2/Kafka 7.6.0 thật; clone `openerp_qa_s21_16_upgrade` từ `openerp_s21v11r2`; Core boot 18091/19091/Redis 5; Core targeted 18081/19001/Redis 4; T21 18280–18292; DB `openerp_test` | Retest độc lập BUG-329/BUG-328: clone history `28ef…` → Core hiện hành áp **V1.0.2**, **0 mismatch**, 16/16 policy `op_plugin_tenant()`; DIRECT bound role không GUC **6 row/3 ACTIVE**, GUC spoof inert, unbound **0**; fresh install GUC unset + grant chỉ `SELECT(id)`; **document-template 16/16 + Core targeted 41/41** (57 test), **T21_3CONTAINER_E2E_RESULT=PASS**, secret/PII scan 0; UI không đổi nên giữ 11 ảnh 1.5; **BUG-328/329 Resolved theo QA**, AC-S21-06/13 Pass, 0 Critical/High; QA sign-off 1.6 | **PASS — QA sign-off** |
