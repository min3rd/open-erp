# Work Order Chặng 07 — Wave 2 (Core `CONF 1.3` + Observability & T1 Plugin Migration)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | HANDOFF-S21-031 / Handoff (Work Order) / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Trạng thái / phiên bản / cập nhật | **Delivered — Wave 2 hoàn tất 2/2 gói (`W2-A`: 128/128 PASS; `W2-B`: 36/36 PASS + 3/3 package PASS)** / 1.1 / 2026-12-12 |
| Người giao / người nhận | `sdlc-pm` / `sdlc-developer` (2 gói song song không trùng write scope: `W2-A`, `W2-B`) |
| Baseline | Nhánh `feat/sprint-21-plugin-direct-db` + Wave 1 (`HANDOFF-S21-030` 1.1 hoàn tất 4/4: SDK 46/46 + `mvn install`, `TASK-627` 36/36, `TASK-624` UI build PASS, `REFACTOR-9` 21/21) |
| Input chuẩn | [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) **1.3**; [SOL-S21-001](../05_solutions/01_SOL-S21-001_plugin_direct_db_solution.md) **1.0**; [ADR-S21-001](../05_solutions/02_ADR-S21-001_plugin_db_access_model.md) **0.9**; [ADR-S21-003](../05_solutions/04_ADR-S21-003_protocol_disposition_rule_amendment.md) **1.2**; [DES-ARCH-S21-001](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) **0.12** (§11, §13.3, §16.4, §16.11, §17); [DES-DB-S21-001](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) **0.12** (§8, §10.6–§10.7, §14); [DES-API-S21-001](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) **1.4** (§2, §3.1–§3.3, §8, §14); [REV-S21-001](../09_review/01_REV-S21-001_independent_design_review.md) **1.6** |

## 1. Gói W2-A — Core `CONF 1.3` (`TASK-622` finish) + Observability/Audit/Schedulers (`TASK-630`) + 2 Follow-up từ W1-B

### 1.1. Mục tiêu & AC
1. **Hoàn tất `TASK-622` (`CONF 1.3`):**
   - **`M-12` Phương án B (`DES-ARCH` §16.11):** đổi default `openerp.cross-plugin-write.ack-timeout-seconds` từ `300` → **`1800`**; bổ sung **startup fail-closed check** đảm bảo `ack-timeout-seconds >= retry/DLQ budget (~1055s)` (throw `IllegalStateException` khi cấu hình vi phạm, có test chứng minh); giữ nguyên 4 trạng thái settlement (`PENDING`/`APPLIED`/`FAILED`/`NOT_FOUND`), không `LATE_APPLIED`, không auto `FAILED -> OK`, late ack trả `409 CROSS_PLUGIN_WRITE_ALREADY_SETTLED`; bổ sung dịch vụ/ops replay có kiểm soát (`CrossPluginWriteOpsReplayService` kiểm inbox/audit/alert, chống ghi trùng, test `T21-15`/`V-ARCH-45`).
   - **`S-33` (`DES-ARCH` §13.3/§16.4.1):** khóa `openerp.cross-plugin-write.dispatch-token-ttl-seconds` `min 30 / max 60` **fail-closed** lúc startup/mint (không warn-clamp trong `PluginRuntimeGatewayService`).
   - **`S-34` & `S-35`:** rà soát & giữ test khóa `PluginManifest`/`PluginDescriptorRegistry` `cross_plugin_writes` và `PluginInProcessGateFilter` (`isForbidden()` trước `asset=true` + chặn `aud=plugin-dispatch` ngoài dispatch path).
   - **`OBS-05` (`DES-API` §3.1):** bổ sung `DECISION("decision")`, `REASON("reason")`, `CODE("code")`, `TRACE("trace")` vào `CrossPluginWritePayloadKey.java` và thay toàn bộ string literals `AUDIT_*` trong `CrossPluginWriteService.java`.
   - **`OBS-07`:** cô lập topic/groupId hoặc cleanup sạch trong `CrossPluginWriteKafkaTest` để luôn PASS ngay lần chạy đầu không bị ảnh hưởng backlog Kafka.
2. **Hoàn tất `TASK-630` (`AC-S21-09`, `AC-S21-12`, `OBS-01/02/03`):**
   - **Prometheus Metrics (`DES-ARCH` §11.1):** đăng ký và ghi nhận đầy đủ Micrometer metrics trên `/q/metrics`: `plugin_db_connection_issue_total`, `plugin_db_connection_issue_duration_seconds`, `plugin_db_auth_failures_total`, `plugin_db_credential_rotations_total`, `plugin_db_credential_revocations_total`, `plugin_db_backup_runs_total`, `plugin_db_backup_proof_denied_total`, `plugin_db_backup_proof_attested_total`, `plugin_db_backup_proof_token_rejected_total`, `plugin_db_restore_drill_total`, `plugin_db_restore_runs_total`, `plugin_db_restore_duration_seconds`, `plugin_db_health_reports_total`, `plugin_db_health_stale_total`, `plugin_db_platform_access_total`, `plugin_db_backup_verify_total`, `openerp.cross_plugin_write.requested`, `openerp.cross_plugin_write.settled`, `openerp.cross_plugin_write.dispatch`, `openerp.cross_plugin_write.dispatch_duration_seconds`, `openerp.cross_plugin_write.status_refresh`, `openerp.cross_plugin_write.ack_timeout` (kèm đảm bảo endpoint `/q/metrics` xuất Prometheus format).
   - **7 Prometheus Alert Rules (`deployments/observability/prometheus-plugin-db-alerts.yml`):** `PluginDbPoolNearExhaustion`, `PluginDbAuthFailureSpike`, `PluginDbHealthStale`, `PluginDbBackupProofStale`, `PluginDbBackupProofDenied`, `PluginDbCredentialLeakDetected`, `CrossPluginWriteAckTimeout`.
   - **`PLATFORM_ACCESS` App-Layer Audit & Core-Read Log Sink (`AC-S21-12`, `OBS-03`):** mọi endpoint platform (`GET db-credentials`, `POST rotate`, `POST revoke`, `GET db-health`, `GET db-backups`, `GET db-restore-runs`) ghi `core_meta.plugin_db_audit` action `PluginDbCredentialAction.PLATFORM_ACCESS` kèm `actor_id`, `role`, `tenant_id`, `plugin_key`, `trace_id`, `endpoint` + tăng `plugin_db_platform_access_total`; kiểm chứng Core-read log sink (`log_statement='all'`, `application_name`, không lộ secret/PII).
   - **`OBS-01` Production Scheduler:** thêm Quarkus `@Scheduled` job gọi `PluginDbCredentialService.expireDue` (cờ `openerp.plugin.db.credential.expire-job.enabled`, `%test` tắt để test gọi chủ động) + test xác nhận thu hồi/expire credential quá hạn.
   - **`OBS-02` `PluginDbSettingsJob` Fail-Closed:** khi thiếu DBA identity/config, **không** fallback `openerp_app` trả 0 row im lặng; phải log `ERROR`, tăng metric cảnh báo và fail-closed rõ ràng (`IllegalStateException` / báo trạng thái lỗi), có JUnit test chứng minh.
3. **2 Follow-up từ Wave 1 (`W1-B`):**
   - Cập nhật `PluginDbSecurityFailClosedTest.contractAllowlistDoesNotExposeHardDeniedPiiOrSystemColumns()` phù hợp `CONF 1.3` A2: cấm cột PII trên `NON_PII` contracts, chỉ cho `system_type_id`/`system_item_id` trên `TENANT_OR_SYSTEM`, giữ hard-deny cho `ip_hash`, `scan_error`, `created_by`, `updated_by`, `notes`, `photo_url`, `scope_sync_status`, `archived_at`, `version`, `context`, `idempotency_key`.
   - Cập nhật `PluginDbDataAccessModeService.assertContracts(...)`: bỏ qua bản ghi tự export của chính producer (`if (pluginKey.equalsIgnoreCase(producer)) continue;`) + thêm test xác nhận producer bật `DIRECT` không bị tự chặn.

### 1.2. Write Scope `W2-A`
- `src/backend/src/main/java/com/vn9melody/openerp/modules/eventhub/crossplugin/**`
- `src/backend/src/main/java/com/vn9melody/openerp/modules/eventhub/resource/InternalCrossPluginWriteResource.java`
- `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/runtime/PluginRuntimeGatewayService.java`
- `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/runtime/PluginInProcessGateFilter.java`
- `src/backend/src/main/java/com/vn9melody/openerp/core/security/JwtTokenService.java`
- `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/db/{credential,settings,resource,health,mode,backup,restore,proof,metrics}/**` *(KHÔNG sửa `view/**` hoặc `secret/**`!)*
- `src/backend/src/main/resources/application.properties`
- `deployments/observability/**`
- `src/backend/src/test/java/com/vn9melody/openerp/modules/eventhub/crossplugin/**`
- `src/backend/src/test/java/com/vn9melody/openerp/modules/plugin/db/**` & `.../plugin/runtime/**`
- Items: `TASK-622_core_cross_plugin_write_companion.md` (`In Review`), `TASK-630_observability_prometheus_platform_audit_schedulers.md` (`In Review`).

---

## 2. Gói W2-B — Migrate T1 Read + Write (`catalog`, `organization`, `in-app-notification`) + `catalog` `S-30`

### 2.1. Mục tiêu & AC
1. **Migrate 100% Read + Write call-sites cho 3 plugin Tranche T1 (`DES-ARCH` 0.12 §17 + `TASK-625`/`TASK-626`):**
   - `catalog` (inventory ~42 read / ~35 write)
   - `organization` (inventory ~10 read / ~11 write)
   - `in-app-notification` (inventory ~3 read / ~7 write)
   - Chuyển toàn bộ call-site từ `PluginDataClient.query(queryId, params)` / `write(queryId, params)` sang dual-mode facade overload mới từ W1-A:
     - `PluginDataClient.query(queryId, PluginSqlQuery.read(...), gatewayParams[, primary])` (cho `GET`/`EXISTS`/`TREE`)
     - `PluginDataClient.query(queryId, PluginSqlQuery.readPage(sql, countSql, args, countArgs), gatewayParams[, primary])` (cho `LIST`/`MERGED_LIST` — **bắt buộc** cùng predicate/tenant cho `countSql` để `totalRows` khớp 100% gateway!)
     - `PluginDataClient.write(queryId, PluginSqlQuery.writeReturning(...), gatewayParams)` hoặc `PluginSqlQuery.write(...)` (cho `INSERT`/`UPDATE`/`DELETE` — dùng `RETURNING *` / cột đúng descriptor khi call-site đọc `first()` hoặc `rows()`!)
   - **Cấm** gọi thẳng `PluginDbClient` bỏ qua facade (phải giữ `GATEWAY` / `SHADOW_READ` / `DIRECT` và rollback `GATEWAY` qua `PluginDataClient`).
   - **Cấm** nối chuỗi input vào SQL (100% bind `?` qua `PluginSqlQuery`, identifier cố định/allowlist, `tenant_id` từ `TenantContext`, không dựa GUC `app.tenant_id`).
   - Giữ nguyên `queries` trong `plugin.json` để rollback `GATEWAY` đến P4 (KHÔNG sửa `plugin.json` trừ khi thật sự bắt buộc cho S-30 — ưu tiên không sửa `plugin.json`).
   - Nếu `CrossPluginEntityWriteService` của `catalog` dùng `executeBatch` (transaction inbox + entity): đảm bảo hoạt động được cả ở `GATEWAY` lẫn `DIRECT` (dùng `PluginDbClient.transaction` khi `DIRECT` hoặc facade batch tương ứng).
2. **Triển khai `S-30` Legacy Endpoint cho `catalog` (`TASK-623` / `CONF 1.3` A3 / `DES-API` 1.4 §3.3):**
   - Bổ sung `POST /api/v1/internal/entity-write` trong `plugins/catalog` **chỉ hoạt động** khi `openerp.plugin.data.entity-write-proxy-retired=false` (cấu hình mặc định `false`, có config property tương ứng để kiểm `410 ENTITY_WRITE_PROXY_RETIRED` khi bật `true`).
   - Xác thực chặt bằng `PLUGIN_SERVICE` JWT (không chấp nhận fanout token/user header giả), áp dụng cùng M-11 producer/entity/field allowlist và **tái sử dụng `plg_catalog_cross_plugin_inbox` `(tenant_id, idempotency_key)`** để idempotent qua lại `PROXY <-> OUTBOX` (phục vụ `T21-08`!).
3. **Kiểm chứng trên PostgreSQL 16 thật (không H2/mock DB cho luồng direct/parity):**
   - Viết integration tests trên PostgreSQL 16 thật (`openerp-postgres-primary`, schema tạm riêng của từng plugin áp migration thật) chứng minh:
     - `catalog`, `organization`, `in-app-notification` chạy `SHADOW_READ` (`fallback=0`, `mismatch=0`) và `DIRECT` (read + `queryPage` `totalRows` + write `RETURNING` + tenant A/B isolation + rollback `GATEWAY`).
     - `catalog` `S-30` legacy `/api/v1/internal/entity-write`: `entity-write-proxy-retired=false` ghi được + idempotent với `/api/v1/catalog/internal-entity-write` qua inbox; `entity-write-proxy-retired=true` trả `410 ENTITY_WRITE_PROXY_RETIRED`.

### 2.2. Write Scope `W2-B`
- `plugins/catalog/src/**`
- `plugins/organization/src/**`
- `plugins/in-app-notification/src/**`
- Cập nhật tiến độ T1 vào `TASK-625_direct_read_named_query_gap.md`, `TASK-626_direct_write_call_site_migration.md`, `TASK-623_target_plugin_entity_write_applier.md` (giữ `In Progress` / `In Review` vì còn T2/T3 và employee S-30).
- KHÔNG sửa `plugins/sdk/**`, `src/backend/**`, `plugins/*/plugin.json`, `DES`/`CONF`/`READ`/`TR`, KHÔNG `git commit`.

## 3. Kết quả bàn giao thực tế Wave 2 (2026-12-12)

| Gói | Items | Trạng thái item | Kiểm chứng thực tế | Ghi chú / chuyển tiếp Wave 3 |
| :--- | :--- | :--- | :--- | :--- |
| **W2-A** | `TASK-622` (finish), `TASK-630`, 2 follow-up W1-B | `TASK-622` `In Review` (v0.8); `TASK-630` `In Review` (v0.2) | `mvn -f src/backend/pom.xml -Dquarkus.http.test-port=18092 ... test`: **128/128 PASS** (27 lớp) trên PG16 + Redis + Kafka thật (`CrossPluginWriteKafkaTest` 2/2 PASS ngay lần 1) | Đã sửa JAX-RS path shadowing trên `db-health`/`db-backups`/`db-restore-runs`; `deployments/observability/prometheus-plugin-db-alerts.yml` đủ 7 alert rules |
| **W2-B** | `TASK-625`/`626` (Tranche T1), `TASK-623` (`catalog` S-30) | `TASK-625` `In Progress` (v0.5); `TASK-626` `In Progress` (v0.3); `TASK-623` `In Review` (v0.8) | `mvn -f plugins/pom.xml -pl catalog,organization,in-app-notification test`: **36/36 PASS** trên PG16 thật; `package`: **3/3 PASS**; `LEGACY_NAMED_QUERY_CALL_SITES=0` | 3/9 plugin T1 xong (59R/53W); `catalog` S-30 `PROXY <-> OUTBOX` idempotent + `410` PASS; áp dụng pattern `pageSlice`/`MERGED_LIST`/`DIRECT` transaction cho T2/T3 |

