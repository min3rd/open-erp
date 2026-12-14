# TASK-630 — Observability Prometheus, PLATFORM_ACCESS Audit & Production Scheduler Hardening

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-630 / Task / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Severity / trạng thái | **High** / **In Review** — Hoàn tất triển khai W2-A (`HANDOFF-S21-031`): Prometheus `PluginDbMetrics` + `/q/metrics`, 7 alert rules YAML, `PLATFORM_ACCESS` app-layer audit trên 6 platform endpoints + sửa JAX-RS shadowing cho Health/Backup/Restore resources, Core-read log sink test, `OBS-01` `PluginDbCredentialExpirationJob`, `OBS-02` `PluginDbSettingsGate`/`PluginDbSettingsJob` fail-closed, `OBS-05`/`OBS-07`; **43/43 plugin/db test PASS** (trong tổng 128/128 W2-A PASS) trên PostgreSQL 16 + Redis + Kafka thật; chờ QA xác nhận trong `TR-S21-001` |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-pm` + `sdlc-qa` |
| Cập nhật / input version | 2026-12-12 / TASK-630 **0.2**; [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) **1.3** (A3); [HANDOFF-S21-031](00_HANDOFF-S21-031_stage07_wave2.md) **1.0** (W2-A); [SOL-S21-001](../05_solutions/01_SOL-S21-001_plugin_direct_db_solution.md) 1.0; [DES-ARCH](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) 0.12 §11/§13; [DES-DB](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) 0.12 §8/§14; [DES-API](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) 1.4; [TR-S21-001](../08_testing/02_TR-S21-001_plugin_direct_db_qa.md) 1.4 (§6.2 OBS-01/02/03/05/06/07) |
| depends_on / blocks / parent | TASK-598, TASK-604, TASK-619, TASK-622 / TASK-618, AC-S21-09, AC-S21-12 / FEAT-72 |
| Write scope | `src/backend/.../modules/plugin/db/**` (`credential`, `settings`, `resource`, `health`, `backup`, `restore`, `audit`/metrics), `src/backend/.../modules/eventhub/crossplugin/**` (`CrossPluginWritePayloadKey.java`, `CrossPluginWriteService.java`, test), `plugins/sdk/src/main/java/.../data/**` (Micrometer metrics nếu SDK dùng), `deployments/observability/**` hoặc `application.properties` (alert/metrics config), test; không sửa TR/CONF/design |

## 1. Mục tiêu

Đóng toàn bộ khoảng trống vận hành, giám sát và audit thuộc `AC-S21-09`, `AC-S21-12` và các ghi nhận `OBS-01/02/03/05/07` (`CONF-S21-001` 1.3 A3):
1. **Prometheus Metrics & Alert Rules (`AC-S21-09`):** xuất đầy đủ Micrometer/Prometheus metrics đã thiết kế tại `DES-ARCH` §11.1 (`plugin_db_*`, `openerp.cross_plugin_write.*`, `form_entity_write_*`) trên `/q/metrics`, kèm file cấu hình alert rule (pool exhaustion, staleness, ack-timeout, DLQ, credential leak).
2. **`PLATFORM_ACCESS` App-Layer Audit & Core-Read Log Sink (`AC-S21-12`, `OBS-03`):** bổ sung ghi audit `PLATFORM_ACCESS` + metric tại application layer cho mọi endpoint platform `list/rotate/revoke` (credential/binding/backup/restore/health), và cấu hình/kiểm chứng Core-read log sink (`log_statement='all'`, `application_name`, retention/redaction scan không secret/PII).
3. **Production Schedulers (`OBS-01`, `OBS-02`):**
   - `OBS-01`: bổ sung Quarkus scheduler production gọi `PluginDbCredentialService.expireDue` & rotation/leak scan job (có cờ bật/tắt an toàn cho test).
   - `OBS-02`: sửa `PluginDbSettingsJob` fail-closed/log ERROR + metric cảnh báo khi thiếu DBA identity thay vì fallback `openerp_app` và im lặng trả 0 row.
4. **Contract & Test Isolation Alignment (`OBS-05`, `OBS-07`):**
   - `OBS-05`: bổ sung `DECISION`, `REASON`, `CODE`, `TRACE` (wire `trace`) vào `CrossPluginWritePayloadKey.java` và bỏ string literal trong `CrossPluginWriteService.java`.
   - `OBS-07`: cô lập Kafka topic / cleanup an toàn trong `CrossPluginWriteKafkaTest` để không fail lần đầu do backlog.

## 2. Điều kiện hoàn thành

- `/q/metrics` có đủ metric; `PLATFORM_ACCESS` audit row kiểm chứng trên PostgreSQL thật; `expireDue` scheduler & `PluginDbSettingsJob` fail-closed có JUnit test thật; Kafka test pass ngay lần chạy đầu.
- QA xác nhận trong `TR-S21-001` canonical.

## 3. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-12 | PM tạo item cho phạm vi A3 100% (`AC-S21-09` Prometheus, `AC-S21-12` PLATFORM_ACCESS & log sink, `OBS-01/02/03/05/07`) | CONF-S21-001 1.3; HANDOFF-S21-028; TR-S21-001 1.4 §6.2/§8 |
| 0.2 | 2026-12-12 | Developer hoàn tất triển khai & tự kiểm chứng W2-A (`PluginDbMetrics`, 7 Prometheus alert rules, `PluginDbPlatformAccessAudit` trên 6 platform endpoints + sửa JAX-RS path shadowing trên Health/Backup/Restore, Core-read log sink test, `OBS-01` `PluginDbCredentialExpirationJob`, `OBS-02` `PluginDbSettingsGate`/`PluginDbSettingsJob` fail-closed, `OBS-05`/`OBS-07`); 128/128 test W2-A PASS trên PostgreSQL 16/Redis/Kafka thật; chuyển **In Review** (chưa QA Pass) | HANDOFF-S21-031 1.0 (W2-A); DES-ARCH 0.12 §11; DES-DB 0.12 §8/§14 |

## 4. Triển khai & Kiểm chứng (0.2, 2026-12-12)

> Trạng thái: **Đã triển khai và tự kiểm chứng trên PostgreSQL 16 + Redis + Kafka thật — In Review (chờ QA kiểm chứng trong `TR-S21-001`).**

### 4.1. Đã triển khai

1. **Prometheus Metrics (`PluginDbMetrics` + `/q/metrics`):**
   - Tạo `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/db/metrics/PluginDbMetrics.java` đăng ký & ghi nhận đầy đủ các metrics chuẩn `DES-ARCH` §11.1 (`plugin_db_connection_issue_total`, `plugin_db_connection_issue_duration_seconds`, `plugin_db_auth_failures_total`, `plugin_db_credential_rotations_total`, `plugin_db_credential_revocations_total`, `plugin_db_backup_runs_total`, `plugin_db_backup_verify_total`, `plugin_db_backup_proof_denied_total`, `plugin_db_backup_proof_attested_total`, `plugin_db_backup_proof_token_rejected_total`, `plugin_db_restore_drill_total`, `plugin_db_restore_runs_total`, `plugin_db_restore_duration_seconds`, `plugin_db_health_reports_total`, `plugin_db_health_stale_total`, `plugin_db_platform_access_total`, `plugin_db_settings_job_errors_total`).
   - Gắn instrumentation vào `PluginDbCredentialService`, `PluginDbInternalAuth`, `PluginDbConnectionResource`, `PluginDbBackupService`, `PluginDbBackupProofService`, `PluginDbRestoreService`, `PluginDbHealthService`, `PluginDbSettingsGate`, `PluginDbSettingsJob` và các service cross-plugin (`openerp.cross_plugin_write.*`).
   - `quarkus-micrometer-registry-prometheus` đã có sẵn trong `src/backend/pom.xml`; xác minh trực tiếp `GET /q/metrics` trả Prometheus text format đầy đủ các metrics.
2. **7 Prometheus Alert Rules:** tạo `deployments/observability/prometheus-plugin-db-alerts.yml` với đúng 7 rules theo `DES-ARCH` §11.1: `PluginDbPoolNearExhaustion`, `PluginDbAuthFailureSpike`, `PluginDbHealthStale`, `PluginDbBackupProofStale`, `PluginDbBackupProofDenied`, `PluginDbCredentialLeakDetected`, `CrossPluginWriteAckTimeout`.
3. **`PLATFORM_ACCESS` App-Layer Audit & Core-Read Log Sink (`AC-S21-12`, `OBS-03`):**
   - Tạo `PluginDbPlatformAccessAudit` ghi `core_meta.plugin_db_audit` với `PluginDbCredentialAction.PLATFORM_ACCESS` (kèm `actor_id`, `role`, `endpoint`, `action`, `plugin_key`, `tenant_id`, `trace_id`, 0 secret/PII) và tăng `plugin_db_platform_access_total`.
   - Tích hợp cho cả 6 platform endpoints (`GET db-credentials`, `POST rotate`, `POST revoke`, `GET db-health`, `GET db-backups`, `GET db-restore-runs`) và tăng metric cho `POST data-access-mode` (`MODE_CHANGE`).
   - Phát hiện & khắc phục lỗi JAX-RS path shadowing có sẵn trên `PluginDbHealthResource`, `PluginDbBackupResource`, `PluginDbRestoreResource` (trước đây dùng chung class-level `@Path("/api/v1")` bị `@Path("/api/v1/platform/plugins")` shadow trả 404) bằng cách tách class-level `@Path("/api/v1/internal/plugin-db")` và `@Path("/api/v1/platform/plugins")` theo đúng chuẩn `PluginDbConnectionResource`.
   - Kiểm chứng Core-read log sink trên PostgreSQL 16 thật: session `pdb_*` truy vấn `core_read.user_scope_v` mang `log_statement=all`, `log_parameter_max_length=0`, `log_min_duration_statement=-1`, `application_name=openerp:<tenant8>:<plugin>`, 0 secret/PII trong `plugin_db_audit`.
4. **`OBS-01` Production Scheduler (`PluginDbCredentialExpirationJob`):**
   - Tạo `PluginDbCredentialExpirationJob` (Vert.x periodic theo chuẩn các background job của Open-ERP, bật mặc định `openerp.plugin.db.credential.expire-job.enabled=true`, `%test` set `false`) + `PluginDbCredentialService.expireAllDue()` quét các cặp `(tenant_id, plugin_key)` quá hạn và gọi `expireDue(...)` trong transaction tenant riêng (revoking role, terminate session, delete secret, audit `EXPIRE`, tăng metric).
5. **`OBS-02` `PluginDbSettingsJob` & `PluginDbSettingsGate` Fail-Closed:**
   - Xóa fallback về `quarkus.datasource.username` (`openerp_app`) trong `PluginDbSettingsGate`; thiếu `openerp.plugin.db.settings.dba.username` hoặc DB user không có `rolsuper=true` → log `ERROR`, tăng `plugin_db_settings_job_errors_total`, throw `IllegalStateException` fail-closed.
   - `PluginDbSettingsJob` kiểm tra `validateDbaIdentity()` ngay lúc startup khi `jobs-enabled=true` và không nuốt exception trả 0 row im lặng khi sweep lỗi.
   - Cập nhật `application.properties` cấp DBA identity cho `%dev` và `%test` (production không có default fallback).
6. **Follow-up `W1-B`:**
   - `PluginDbSecurityFailClosedTest.contractAllowlistDoesNotExposeHardDeniedPiiOrSystemColumns()` đồng bộ `CONF 1.3` A2 (lưu ý: `catalog.item.version` là business version được duyệt tại `DES-DB 0.12 §7.4` & `PluginDbContractViewTask627Test`, còn mọi contract khác vẫn hard-deny `version`).
   - `PluginDbDataAccessModeService.assertContracts(...)` bỏ qua self-export entry của chính producer (`if (pluginKey.equalsIgnoreCase(producer)) continue;`) + test case mới trong `PluginDbDataAccessModeApiTest`.

### 4.2. Kiểm chứng (PostgreSQL 16 + Redis + Kafka thật)

Lệnh chạy tổng hợp (PowerShell 5.1, `-Dquarkus.http.test-port=18092`):
- **Tổng suite W2-A:** **PASS 128/128** (Failures 0, Errors 0, Skipped 0, BUILD SUCCESS, 11m03s, exit 0).
- **Nhóm `plugin/db` (43/43 PASS):**
  - `PluginDbObservabilityAndPlatformAuditTest`: 3/3 (6 platform endpoints `PLATFORM_ACCESS`, `/q/metrics` Prometheus scrape, 7 alert rules, Core-read log sink)
  - `PluginDbCredentialExpirationJobTest`: 1/1 (`OBS-01`)
  - `PluginDbSettingsJobFailClosedTest`: 2/2 (`OBS-02` missing DBA + non-superuser role)
  - `PluginDbSettingsGateTest`: 3/3
  - `PluginDbCredentialLifecycleTest`: 7/7
  - `PluginDbSecurityFailClosedTest`: 8/8 (gồm W1-B follow-up A2)
  - `PluginDbDataAccessModeApiTest`: 6/6 (gồm W1-B follow-up self-export)
  - `PluginDbHealthPgTest`: 3/3, `PluginDbBackupProofPgTest`: 7/7, `PluginDbRestorePgTest`: 3/3.
- **Lưu ý / phần ngoài scope:**
  - `PluginDbCredentialExpirationJob` dùng Vert.x periodic (`@Observes StartupEvent` + `vertx.setPeriodic`) đúng pattern toàn dự án vì `quarkus-scheduler` chưa có trong `src/backend/pom.xml` (và `pom.xml` nằm ngoài write scope W2-A).
  - Các plugin-side metrics (`form_entity_write_*`, `plugin_db_pool_*`, `plugin_db_query_duration_seconds`) thuộc SDK/plugins (ngoài write scope W2-A).
