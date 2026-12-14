# TASK-622 — Core companion cho TASK-621: status API, target dispatch, timeout, settlement

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-622 / Task / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Severity / trạng thái | **High** / **Done (QA TR-S21-001 1.6 PASS 2026-12-14; PM DoD REV-S21-002 2.0)** — Hoàn tất phần bổ sung `CONF-S21-001` 1.3 (M-12 Phương án B + startup budget check + `CrossPluginWriteOpsReplayService` + `PlatformCrossPluginWriteReplayResource`, S-33 fail-closed TTL 30..60s, S-34/S-35 giữ nguyên & kiểm chứng, OBS-05 `CrossPluginWritePayloadKey`, OBS-07 isolated Kafka topics); Core + Runtime + Manifest suite **85/85 PASS** (trong tổng lượt chạy W2-A 128/128 PASS) trên PostgreSQL 16/Redis/Kafka thật; còn E2E 3-container (`TASK-629`) & QA retest `TR-S21-001` |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-pm` + QA/reviewer độc lập |
| Cập nhật / input version | 2026-12-12 / TASK-622 **0.8**; [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) **1.3**; [HANDOFF-S21-031](00_HANDOFF-S21-031_stage07_wave2.md) **1.0** (W2-A); [TASK-621](TASK-621_form_plugin_outbox_producer_target_consumer.md) 0.7; [DES-ARCH](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) 0.12 §11/§13.3/§16; [DES-API](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) 1.4 §3.1–3.4; [DES-DB](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) 0.12 §10.6; [REV-S21-001](../09_review/01_REV-S21-001_independent_design_review.md) **1.6** |
| depends_on / blocks / parent | TASK-610, TASK-621 / TASK-621 producer, TASK-623, AC-S21-13 / FEAT-74 |
| Write scope / baseline | `src/backend/.../eventhub/crossplugin/**`, `.../eventhub/resource/**`, `src/backend/.../modules/plugin/data/PluginManifest.java`, `PluginDescriptorRegistry.java` (**S-34** mở rộng `cross_plugin_writes`), `PluginInProcessGateFilter.java` (**S-35**), `JwtTokenService.java` (**S-33**), migration `src/backend/src/main/resources/db/migration/V11.0.4__cross_plugin_write_settlement.sql`, test `src/backend/src/test/.../eventhub/crossplugin/**` / `feat/sprint-21-plugin-direct-db` (đã đồng bộ `origin/develop` `bd8b9f4b`) |

## 1. Mục tiêu

Bổ sung phần Core còn thiếu để TASK-621 dùng được **Core command plane** mà không sửa eventhub ngoài scope form:

1. `POST /api/v1/internal/cross-plugin-writes/status` cho producer đọc trạng thái settlement theo `idempotency_key` (batch list, chỉ event của tenant/plugin JWT).
2. Target dispatch: in-process `CrossPluginWriteTargetHandler`; SaaS gọi `POST /api/v1/{targetPlugin}/internal-entity-write` qua `PluginRuntimeGatewayService.forward` + service token Core mint; không plugin→plugin REST.
3. Settlement unique: partial index `event_outbox(aggregate_id)` cho `applied/failed`; duplicate → 409/không đổi trạng thái.
4. `CrossPluginWriteAckTimeoutJob` quét request quá TTL, ghi failed `CROSS_PLUGIN_WRITE_ACK_TIMEOUT`, một settlement; job chạy platform context + relay role.
5. `event_version=1.0` trong envelope; migration `V11.0.4` fail-fast nếu dữ liệu cũ trùng settlement.
6. Test PostgreSQL/Redis/Kafka thật theo T21-01…12; không H2/mock.

## 2. AC và truy vết

| AC | Kịch bản | Design | Test |
| :--- | :--- | :--- | :--- |
| AC-S21-13 (Core companion) | Form `OUTBOX` → Core status/dispatch/settlement/timeout; tenant A/B; duplicate; target lỗi/không handler; DLQ | DES-ARCH 0.10 §16.4/16.10; DES-API 1.3 §3.2–3.4; DES-DB 0.10 | T21-01…12 phần Core: 52/52 test + 2/2 Kafka PASS trên PostgreSQL 16.16/Redis/Kafka thật (log `S21-622_01/02`); remediation M-10/M-11/M-13 + BUG-327 đã code và có test riêng PASS (log `S21-026_06/07`); **E2E container T21-11/T21-13/T21-14 vẫn Pending** |

## 3. Blocker / điều kiện

- **Design & CONF 1.3 (2026-12-12):** `CONF-S21-001` 1.3 đã duyệt **A1 (M-12 Phương án B)**: cấu hình `ack-timeout` > ngân sách retry/DLQ (1800s > ~1055s, kèm startup fail-closed check) + ops replay có kiểm soát + residual hẹp (không mở `LATE_APPLIED`, không tự `FAILED -> OK`).
- **Residual atomicity AC-S21-13:** người dùng đã duyệt `response-first + enqueue idempotent + status/read-repair` (CONF-S21-001 1.2); giữ điều kiện QA nếu mất event/không read-repair được thì Fail.
- **S-34 & OBS-05/06 & S-33/S-35:** mở rộng write scope cho `PluginManifest.java`/`PluginDescriptorRegistry.java` (`cross_plugin_writes` parsing/validation), `CrossPluginWritePayloadKey.java` (`DECISION`/`REASON`/`CODE`/`TRACE`), startup check `dispatch-token-ttl-seconds <= 60` (`S-33`), và `PluginInProcessGateFilter` denylist trước asset public + reject `aud=plugin-dispatch` ngoài path dispatch (`S-35`).
- **SaaS target endpoint thật** `/internal-entity-write` & **E2E container thật T21-11** thực hiện cùng `TASK-623` và `TASK-629`.
- Không hạ AC, không tuyên bố QA Pass từ unit/package.

## 4. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-09 | PM tách item Core companion theo bàn giao Architect HANDOFF-S21-019; Blocked chờ Design ready + quyết định residual atomicity + target applier | DES-ARCH 0.9; DES-API 1.2; DES-DB 0.9; TASK-621 0.2 |
| 0.2 | 2026-12-09 | Người dùng duyệt residual atomicity (CONF 1.2); PM giao Developer HANDOFF-S21-020 Package A; chuyển In Progress, chưa code/QA | CONF 1.2; HANDOFF-S21-020 1.0; TASK-621 0.3 |
| 0.3 | 2026-12-09 | Developer triển khai Core companion: status API, SaaS/in-process dispatch, settlement unique index V11.0.4 + 409, `event_version=1.0`, ack-timeout job; 52 core test + 2 Kafka test PASS trên PostgreSQL 16.16/Redis/Kafka thật; chuyển In Review (QA/design gate chưa đóng) | HANDOFF-S21-020 Package A; DES-ARCH 0.9 §16; DES-API 1.2 §3.2–3.4; DES-DB 0.9 §10.6; log `08_testing/evidence/logs/S21-622_01/02` |
| 0.4 | 2026-12-09 | PM đồng bộ DES 0.10/1.3, REV 1.5, M-14 residual đã duyệt; mở **HANDOFF-S21-026** cho M-10/M-11/S-33/S-34/S-35 + BUG-327; E2E canonical chờ remediation | REV-S21-001 1.5; DES 0.10/1.3; HANDOFF-S21-026; CONF 1.2 |
| 0.5 | 2026-12-09 | Developer HANDOFF-S21-026: M-10 helper `PluginInternalCommandPaths` + chặn gateway/gate trước auth/asset + `forwardInternalCommand` mint dispatch token `aud=plugin-dispatch`/scope/event/TTL≤60s + gate từ chối dispatch token ngoài path; M-11 `CrossPluginWriteAuthorizationService` (manifest `cross_plugin_writes`, deny mặc định, 403 `_PRODUCER_FORBIDDEN`/`_FIELD_FORBIDDEN`, audit DENY); M-13 `INSERT ... ON CONFLICT` map cùng loại 200/khác loại 409; BUG-327 tách fanout khỏi subtree `catalog`; Core targeted suite 17 lớp PASS trên PostgreSQL/Redis/Kafka thật sau khi sửa fixture/routing (lần chạy 05 có 1 failure + 6 errors do fixture, đã retry 06/07); giữ In Review, E2E container + QA Pending | HANDOFF-S21-026 1.0; DES-ARCH 0.10 §16.4; DES-API 1.3 §3.1/§3.3; DES-DB 0.10 §10.6; REV-S21-001 1.5; evidence `S21-026_00…04,06,07` |
| 0.6 | 2026-12-09 | QA verdict TR-S21-001 1.4: Core cross-plugin **79/79 non-Kafka + 2/2 Kafka PASS** trên DB disposable/Redis thật; M-10 gateway/in-process 403 trước auth, M-11 producer/field 403 + audit DENY không value, M-13 duplicate 200/409, status/timeout/DLQ Pass; **T21-11 container E2E vẫn Blocked**, M-12 High Pending; giữ **In Review**, không Done/QA Pass | TR-S21-001 1.4; logs `35-qa-s21-1.4-core-crossplugin.log`, `36b-qa-s21-1.4-kafka-dlq-clean.log`, `37-qa-s21-1.4-bug327.log` |
| 0.7 | 2026-12-12 | PM đồng bộ `CONF-S21-001` 1.3 (M-12 Phương án B + ops replay + startup budget check), đóng M-14 hoàn toàn (kể cả ghi chú lịch sử §5.4), mở rộng write scope S-34 (`PluginManifest`/`PluginDescriptorRegistry`), S-33/S-35 và `CrossPluginWritePayloadKey` (OBS-05); chuẩn bị re-check Design ready | CONF-S21-001 1.3; HANDOFF-S21-028; REV-S21-001 1.5 |
| 0.8 | 2026-12-12 | Developer hoàn tất W2-A (`HANDOFF-S21-031`): M-12 Phương án B (`ack-timeout-seconds=1800`, startup fail-closed budget check ~1055s, DLQ→`OUTBOX_DLQ`, `CrossPluginWriteOpsReplayService` + `POST /api/v1/platform/cross-plugin-writes/{eventId}/replay`), S-33 fail-closed TTL `30..60s` trong `JwtTokenService` & `PluginRuntimeGatewayService`, OBS-05 `CrossPluginWritePayloadKey`, OBS-07 isolated Kafka topics, Micrometer metrics (`dispatch`, `dispatch_duration_seconds`, `status_refresh{producer}`, `ack_timeout{target_plugin}`); 85/85 test liên quan PASS (trong 128/128 W2-A) trên PostgreSQL 16/Redis/Kafka thật; giữ **In Review** chờ QA & E2E container (`TASK-629`) | HANDOFF-S21-031 1.0 (W2-A); DES-ARCH 0.12; DES-API 1.4; CONF-S21-001 1.3 |

## 5. Triển khai và kiểm chứng (0.3, 2026-12-09)

> Trạng thái ghi rõ: **Đã triển khai** và **Đã kiểm chứng bằng test Core**. Chưa phải QA Pass; design gate/reviewer re-check vẫn Pending.

### 5.1. Đã triển khai

1. **Status API** `POST /api/v1/internal/cross-plugin-writes/status` (`InternalCrossPluginWriteResource`, `CrossPluginWriteStatusService`):
   - Tenant/plugin chỉ lấy từ `PLUGIN_SERVICE` JWT; `X-Plugin-Fanout-Token` bị 403 + audit DENY như endpoint enqueue.
   - Key 1…`openerp.cross-plugin-write.status.max-keys` (mặc định 200), giữ thứ tự yêu cầu, key trùng trả một item.
   - Trạng thái `PENDING`/`APPLIED`/`FAILED`/`NOT_FOUND`; `FAILED` mang `error_code` settlement, hoặc `CROSS_PLUGIN_WRITE_OUTBOX_DLQ` khi request row `DLQ` chưa settlement; key của tenant/plugin khác = `NOT_FOUND`.
   - Response khuôn mẫu 3 (`data.items[]`); lỗi khuôn mẫu 4; không trả `record`/answers/PII/secret.
2. **Target dispatch** (`CrossPluginWriteTargetDispatcher`, `CrossPluginWriteConsumerService`):
   - In-process: giữ `CrossPluginWriteTargetHandler` trong transaction tenant; không handler ở `SINGLE_COMPANY` → terminal `CROSS_PLUGIN_WRITE_TARGET_UNAVAILABLE` + DLQ, không gọi HTTP.
   - SaaS: `PluginRuntimeGatewayService.forward` gọi `POST /api/v1/{targetPlugin}/internal-entity-write`; token `PLUGIN_SERVICE` do Core mint trong gateway, không plugin→plugin REST, không token tĩnh.
   - Mapping: 2xx / 409 `CROSS_PLUGIN_WRITE_TARGET_DUPLICATE` → `applied`; 4xx có envelope → `failed` không retry; 404/405 không envelope / gateway 4xx cấu hình → `TARGET_UNAVAILABLE` + DLQ; 408/429/5xx/timeout → retry/backoff.
   - Transaction: prepare trong transaction ngắn → HTTP ngoài transaction → settle trong transaction tenant mới; không giữ lock `event_outbox` qua network I/O.
3. **Settlement unique** (`V11.0.4__cross_plugin_write_settlement.sql`, `CrossPluginWriteService`):
   - Fail-fast `CROSS_PLUGIN_WRITE_DUPLICATE_SETTLEMENT_EXISTS` nếu dữ liệu cũ trùng; unique partial index `uq_event_outbox_cross_plugin_settlement` trên `event_outbox(aggregate_id)` cho `form.entity.write.applied/failed`.
   - Cùng loại settlement → 200 `CROSS_PLUGIN_WRITE_DUPLICATE` no-op; khác loại/đua → 409 `CROSS_PLUGIN_WRITE_ALREADY_SETTLED`, không ghi đè; audit `SETTLEMENT_CONFLICT` trong `REQUIRES_NEW`.
   - Envelope `event_version=1.0` cho requested/applied/failed; parser coi message thiếu field là `1.0`.
4. **Ack timeout** (`CrossPluginWriteAckTimeoutService`, `CrossPluginWriteAckTimeoutJob`):
   - Quét `PENDING`/`PUBLISHED`/`DLQ` quá `openerp.cross-plugin-write.ack-timeout-seconds` (mặc định 300) chưa có settlement; platform context + `SET LOCAL ROLE openerp_outbox_relay` chỉ đọc `id`/`tenant_id` (không đọc payload ở platform context).
   - Settle từng request trong transaction tenant bằng `failedFromEvent` `CROSS_PLUGIN_WRITE_ACK_TIMEOUT`; audit `ACK_TIMEOUT`; idempotent theo unique index; late settlement giữ 409.
   - Job mặc định bật, chu kỳ 60s; `%test` tắt job để test gọi service trực tiếp.
5. Config mới dùng `@ConfigProperty` (không hardcode): `openerp.cross-plugin-write.status.max-keys`, `ack-timeout-seconds`, `ack-timeout.enabled`, `ack-timeout-interval-seconds`, `ack-timeout-batch-size`.

### 5.2. File đã sửa/thêm

- `src/backend/src/main/java/com/vn9melody/openerp/modules/eventhub/crossplugin/`: `CrossPluginWriteEvent`, `CrossPluginWritePayloadKey`, `CrossPluginWriteCode`, `CrossPluginWriteService`, `CrossPluginWriteConsumerService`, `CrossPluginWriteStatus` (mới), `CrossPluginWriteStatusItem` (mới), `CrossPluginWriteStatusResult` (mới), `CrossPluginWriteStatusService` (mới), `CrossPluginWriteDispatchResult` (mới), `CrossPluginWriteTargetDispatcher` (mới), `CrossPluginWriteSettlementAudit` (mới), `CrossPluginWriteAckTimeoutService` (mới), `CrossPluginWriteAckTimeoutJob` (mới).
- `src/backend/src/main/java/com/vn9melody/openerp/modules/eventhub/resource/InternalCrossPluginWriteResource.java` (status endpoint).
- `src/backend/src/main/resources/db/migration/V11.0.4__cross_plugin_write_settlement.sql`.
- `src/backend/src/main/resources/application.properties` (1 dòng `%test` tắt ack-timeout job; default runtime nằm trong `@ConfigProperty`).
- Test: `src/backend/src/test/java/com/vn9melody/openerp/modules/eventhub/crossplugin/` — `CrossPluginWriteStatusApiTest` (mới), `CrossPluginWriteSettlementTest` (mới), `CrossPluginWriteAckTimeoutTest` (mới), `CrossPluginWriteSaasDispatchTest` (mới), `CrossPluginWriteInProcessMissingHandlerTest` (mới), `CrossPluginWriteConsumerTest` (cập nhật nhánh SaaS/no-handler), `CrossPluginWriteKafkaTest` (thêm DLQ).

### 5.3. Đã kiểm chứng (lệnh và kết quả thật)

Môi trường: Windows 10, Java 21.0.12, Maven 3.9.12; PostgreSQL 16.16 (`openerp-postgres-primary`, DB `openerp_test`), Redis thật, Kafka broker `localhost:9092` (`openerp-kafka`). Không H2/mock DB. Test HTTP port riêng `18099` để tránh xung đột với Quarkus test app của agent khác đang dùng 8081.

| Lần | Lệnh | Kết quả |
| :--- | :--- | :--- |
| Core suite | `mvn -B -ntp -Dquarkus.http.test-port=18099 -Dtest='CrossPluginWriteInternalResourceTest,CrossPluginWriteOutboxTest,CrossPluginWriteConsumerTest,CrossPluginWriteStatusApiTest,CrossPluginWriteSettlementTest,CrossPluginWriteAckTimeoutTest,CrossPluginWriteSaasDispatchTest,CrossPluginWriteInProcessMissingHandlerTest,CrossPluginWriteOutboxDisabledTest' -Dsurefire.failIfNoSpecifiedTests=false test` | **PASS 52/52**, Failures 0, Errors 0, Skipped 0, BUILD SUCCESS (5m31s) |
| Kafka | `mvn -B -ntp -Dquarkus.http.test-port=18099 -Dtest=CrossPluginWriteKafkaTest -Dsurefire.failIfNoSpecifiedTests=false test` | **PASS 2/2**, Failures 0, Errors 0, Skipped 0, BUILD SUCCESS (~1m) |

Evidence: `docs/sprints/sprint_21_plugin_direct_db/08_testing/evidence/logs/S21-622_01_core_tests.log`, `.../S21-622_02_kafka_dlq.log`; log làm việc tại `logs/sprint21-dev/13_task622_core_tests_final.log`, `14_task622_kafka_test.log`.

Truy vết T21 (phần Core):
- T21-01/02: `CrossPluginWriteConsumerTest` (apply một lần, checkpoint, redelivery), `CrossPluginWriteSettlementTest`.
- T21-03/04/05: `CrossPluginWriteSaasDispatchTest` (422 terminal, 5xx retry, 404 DLQ), `CrossPluginWriteInProcessMissingHandlerTest` (không handler in-process), `CrossPluginWriteConsumerTest` (DLQ sau max attempts).
- T21-06: `CrossPluginWriteAckTimeoutTest` (hai tenant, một settlement, late 409, idempotent).
- T21-07: `CrossPluginWriteStatusApiTest` + `CrossPluginWriteAckTimeoutTest` (tenant A/B).
- T21-09: `CrossPluginWriteStatusApiTest` (response không chứa record/PII).
- T21-10: `CrossPluginWriteStatusApiTest` (4 trạng thái, thứ tự/dedupe, validation, auth).
- T21-11: `CrossPluginWriteSaasDispatchTest` (nhánh dispatch + settlement; HTTP transport thay bằng mock).
- T21-12: `CrossPluginWriteKafkaTest` (DLQ topic `openerp.events.dlq`, `dlq_reason`, event_id).
- T21-08 (proxy rollback) thuộc Package B/TASK-621, không chạy trong item này.

### 5.4. Chưa kiểm chứng / rủi ro

- **SaaS HTTP transport thật:** `CrossPluginWriteSaasDispatchTest` mock `PluginRuntimeGatewayService` vì cổng 8080 trên máy đang bị web container chiếm; phần forward HTTP thật đã có test runtime riêng, nhưng E2E Core→container target thật chờ TASK-623/QA.
- **`target-dispatch-timeout-seconds`:** chưa wire riêng vì `PluginRuntimeGatewayService.forward` sở hữu timeout (`openerp.plugin.gateway.timeout-seconds`, mặc định 30s); cần Architect xác nhận nếu muốn tách 10s.
- **Late success sau timeout (lịch sử 0.3 → cập nhật CONF 1.3):** theo quyết định người dùng 2026-12-12, áp dụng **M-12 Phương án B** (`ack-timeout` 1800s > ngân sách retry/DLQ ~1055s + ops replay có kiểm soát + residual hẹp).
- **Migration fail-fast:** nhánh `CROSS_PLUGIN_WRITE_DUPLICATE_SETTLEMENT_EXISTS` được code trong V11.0.4 nhưng chưa có test chèn dữ liệu trùng cố ý (test hiện kiểm tra index tồn tại); QA/DBA có thể xác nhận trên bản sao có dữ liệu cũ.
- **Design gate (lịch sử 0.3):** đồng bộ thiết kế lên DES-ARCH 0.12 / DES-API 1.4 / DES-DB 0.12 để reviewer re-check `REV-S21-001` 1.6.
- **Môi trường chạy song song:** lần chạy đầu lỗi bind 8081 do test app của agent khác; lần chạy cuối dùng port 18099 và log tại `logs/sprint21-dev/12_task622_core_tests_retry.log` (2 lỗi assertion đã sửa: JSONB whitespace, kỳ vọng settlement).
- Không commit/push; working tree giữ nguyên cho PM/QA review.

## 6. Remediation HANDOFF-S21-026 (0.5, 2026-12-09)

### 6.1. Đã triển khai

1. **M-10 — dispatch-only (Core):**
   - `PluginInternalCommandPaths` (shared helper) chuẩn hóa path (percent-decode lặp, chống double-encode), đổi `\`→`/`, bỏ query/fragment, từ chối `..`/segment rỗng (double-slash), chặn mọi segment `internal-entity-write` (case-insensitive, bỏ matrix param) và cặp legacy `internal/entity-write`.
   - `PluginRuntimeGatewayResource.forward` và `PluginRuntimeGatewayService.forward` chặn trước auth/token/ledger/asset với 403 `PLUGIN_RUNTIME_PATH_FORBIDDEN`; `PluginInProcessGateFilter` chặn trước nhánh asset public và mọi auth.
   - `JwtTokenService.generatePluginDispatchToken`: `type=PLUGIN_SERVICE`, `sub=core:cross-plugin-dispatcher`, `tenant_id`, `plugin_key`, `scope=TENANT`, `aud=plugin-dispatch`, `dispatch_scope=CROSS_PLUGIN_WRITE`, `event_id`, `jti`, TTL ≤60s (throw nếu cấu hình >60).
   - `PluginRuntimeGatewayService.forwardInternalCommand`: chỉ dispatcher gọi, không nhận identity caller, không gửi `X-User-*`/`Authorization`, mint dispatch token theo tenant/target/event; `CrossPluginWriteTargetDispatcher` chuyển sang method này.
   - `PluginInProcessGateFilter` từ chối token `aud=plugin-dispatch`/`dispatch_scope` trên internal path khác (S-35).
2. **M-11 — Core producer/field authorization:** `CrossPluginWriteAuthorizationService` đọc manifest target theo `tenant_plugins.installed_version` qua `PluginDescriptorRegistry`; không có ledger/entry → 403 `CROSS_PLUGIN_WRITE_PRODUCER_FORBIDDEN`; field ngoài `fields[]`/`tenant_id` → 403 `CROSS_PLUGIN_WRITE_FIELD_FORBIDDEN`; audit DENY `REQUEST_DENIED` reason `PRODUCER_NOT_ALLOWED`/`FIELD_NOT_ALLOWED` chỉ ghi tên field, không value/PII; không outbox/settlement.
3. **M-13 — settlement race:** settlement insert chuyển sang native `INSERT ... ON CONFLICT DO NOTHING RETURNING id`; 0 row → reload settlement, cùng loại trả 200 `CROSS_PLUGIN_WRITE_DUPLICATE`, khác loại 409 `CROSS_PLUGIN_WRITE_ALREADY_SETTLED`; nhánh 23505 dự phòng cũng reload/map, không 500.
4. **BUG-327:** `PlatformCatalogFanoutResource` bị xóa; hai endpoint `POST /api/v1/platform/plugins/catalog/fanout` và `/catalog/tenants/{tenantId}/sync` chuyển thành literal subpath trong `PlatformPluginAdminResource` (URL cũ giữ nguyên), hết shadow subtree `/{pluginKey}`.

### 6.2. Kiểm chứng (PostgreSQL/Redis/Kafka thật)

- Core targeted suite (17 lớp) trên DB riêng `openerp_test_s21026`, Redis index 2, Kafka `localhost:9092`, HTTP test port 18099: **PASS 81/81**, Failures 0, Errors 0, Skipped 0, BUILD SUCCESS (8m23s, exit 0) — log `08_testing/evidence/logs/S21-026_07_core_targeted_suite_clean.log`. Lần chạy đầu `S21-026_05` có 1 failure + 6 errors do fixture (`note` chưa có trong allowlist, profile runtime bị lẫn, assertion fanout); đã sửa và retry 4 lớp lỗi **PASS 14/14** tại `S21-026_06_failed_tests_retry.log`.
- Employee plugin `mvn -pl employee test`: **PASS 39/39**; catalog `mvn -pl catalog test`: **PASS 18/18** (`S21-026_03/04`).
- M-10 negative: `PluginInternalCommandPathsTest`, `PluginRuntimeDispatchOnlyHttpTest` (gateway 403 trước auth), `PluginInProcessDispatchOnlyHttpTest` (gate 403 + dispatch token bị 401 trên path khác), `PluginDispatchTokenTest` (claims/aud/scope/event/TTL).
- M-11: `CrossPluginWriteInternalResourceTest` thêm producer-deny/field-deny (403, audit DENY, không outbox, không lộ value); employee/catalog applier test thêm field ngoài allowlist/producer lạ/sai chữ ký/sai aud/scope/event/mất key → fail-closed.
- M-13: `CrossPluginWriteSettlementTest` same-type idempotent/khác loại 409; `CrossPluginWriteAckTimeoutTest` late settlement 409.
- BUG-327: `PlatformCatalogRouteTest` catalog + employee mode API 200, catalog detail/installations 200, fanout giữ URL và tới service (404 `PLUGIN_NOT_INSTALLED`, không phải routing 404).

### 6.3. Chưa kiểm / Blocked

- **E2E container thật T21-11/T21-13/T21-14** (Core → target container `/internal-entity-write`) chưa chạy; test hiện là HTTP/gateway + service-level trên PostgreSQL/Redis thật, mock `PluginRuntimeGatewayService` ở `CrossPluginWriteSaasDispatchTest`.
- **M-12 late-success** vẫn High Pending user decision; T21-15 **Blocked**.
- **S-30 rollback E2E target legacy** vẫn Blocked; QA T21-08 giữ Blocked, không tuyên bố Pass.
- Kiểm thử race song song 23505 thực tế chưa có test đa luồng; cơ chế ON CONFLICT + reload đã code, QA có thể chạy stress.

## 7. QA verdict — TR-S21-001 1.4 (2026-12-09)

- **QA automated: PASS** — 16 lớp Core cross-plugin **79/79** non-Kafka + `CrossPluginWriteKafkaTest` **2/2** trên PostgreSQL 16.16/Redis 7.2/Kafka 7.6.0 thật (DB disposable `openerp_qa_s21_14`, Redis index 3, topic làm sạch); 0 failure/error/skip.
- **M-10:** gateway `POST /api/v1/plugins/runtime/employee/internal-entity-write` **403 `PLUGIN_RUNTIME_PATH_FORBIDDEN`** trước auth (2/2); in-process gate 403 trước asset/auth (2/2); path variants 5/5; dispatch token claims/TTL 2/2; dispatch token trên internal path khác **401**.
- **M-11:** producer ngoài `cross_plugin_writes` **403 `_PRODUCER_FORBIDDEN`** + audit DENY + outbox 0; field ngoài allowlist **403 `_FIELD_FORBIDDEN`**, audit chỉ chứa tên field, không chứa value `012345678901`; target không silent-skip.
- **M-13/T21:** settlement cùng loại 200 `_DUPLICATE`, khác loại 409 `_ALREADY_SETTLED`; status API 4 trạng thái + DLQ; ack timeout một settlement; consumer retry/DLQ; SaaS dispatch 5/5 (mock gateway).
- **Overall: Blocked — không Done/QA Pass.** T21-11 container Core→target chưa chạy; M-12 late-success High Pending user decision; AC-S21-13 vẫn Blocked vì 9/9 DIRECT runtime (TASK-625/626/627).
- Evidence: `TR-S21-001` 1.4 §4.4; logs `35-qa-s21-1.4-core-crossplugin.log`, `36b-qa-s21-1.4-kafka-dlq-clean.log`, `37-qa-s21-1.4-bug327.log`.

## 8. Hoàn thiện `CONF-S21-001` 1.3 — Wave 2A (`HANDOFF-S21-031`, 2026-12-12)

> Trạng thái: **Đã triển khai và tự kiểm chứng Developer trên PostgreSQL 16 + Redis + Kafka thật — In Review (chưa phải QA Pass; E2E 3-container thuộc `TASK-629`).**

### 8.1. Thay đổi đã triển khai

1. **`M-12` Phương án B (`DES-ARCH` 0.12 §13.3 / §16.11):**
   - Đổi mặc định `openerp.cross-plugin-write.ack-timeout-seconds` từ `300` → **`1800`** (`CrossPluginWriteAckTimeoutService`, `application.properties`), thêm `openerp.cross-plugin-write.target-dispatch-timeout-seconds=10`.
   - Thêm startup fail-closed check (`@Observes StartupEvent` → `validateConfiguration()` / `validateBudgetOrThrow(...)`) tính đúng ngân sách `computeRetryDlqBudgetSeconds(maxAttempts, targetDispatchTimeoutSeconds, baseBackoffSeconds, maxBackoffSeconds, retryLeaseSeconds)` (`8×10 + 915 + 60 = 1055s`); cấu hình `< budget` log `ERROR`, tăng `openerp.cross_plugin_write.config_invalid` và throw `IllegalStateException`.
   - `CrossPluginWriteAckTimeoutService.settle(...)` chọn `CROSS_PLUGIN_WRITE_OUTBOX_DLQ` khi request row ở trạng thái `DLQ`, còn lại `CROSS_PLUGIN_WRITE_ACK_TIMEOUT`; gắn tag `target_plugin` vào `openerp.cross_plugin_write.ack_timeout`.
   - Giữ nguyên 4 trạng thái settlement (`PENDING`/`APPLIED`/`FAILED`/`NOT_FOUND`), không thêm `LATE_APPLIED`, không tự `FAILED -> OK`, late ack giữ `409 CROSS_PLUGIN_WRITE_ALREADY_SETTLED`.
   - Bổ sung `CrossPluginWriteOpsReplayService` và `PlatformCrossPluginWriteReplayResource` (`POST /api/v1/platform/cross-plugin-writes/{eventId}/replay`, `SUPER_ADMIN`, Khuôn mẫu 1 Single): kiểm tra eligibility (`FAILED`/`ACK_TIMEOUT`/`DLQ`), nhánh `inboxAlreadyApplied=true` chỉ ghi audit `OPS_REPLAY_RECONCILED` (0 re-dispatch, 0 lật settlement); nhánh `inboxAlreadyApplied=false` dispatch lại dùng đúng `event_id`/`idempotency_key` gốc qua handler/dispatcher, ghi audit `OPS_REPLAY_APPLIED`/`OPS_REPLAY_FAILED` kèm `actor_id`/`trace_id`/`event_id`, tăng `openerp.cross_plugin_write.ops_replay`.
2. **`S-33` Fail-closed Dispatch Token TTL (`DES-ARCH` §13.3 / §16.4.1):**
   - `JwtTokenService`: thêm `DISPATCH_TOKEN_MIN_TTL_SECONDS = 30L`, `validateDispatchTokenTtlSeconds(long)`, từ chối `< 30s` hoặc `> 60s` (`IllegalArgumentException` khi mint, `IllegalStateException` khi validate config).
   - `PluginRuntimeGatewayService`: thêm `@Observes StartupEvent` gọi `validateDispatchTokenTtl()` và bỏ cơ chế warn-clamp cũ trong `forwardInternalCommand(...)` (fail-closed `IllegalStateException`).
3. **`S-34` & `S-35`:** xác minh giữ nguyên và chạy lại đầy đủ `PluginManifestSchema21Test` (10/10), `PluginInProcessDispatchOnlyHttpTest` (2/2), `PluginRuntimeDispatchOnlyHttpTest` (2/2), `PluginInternalCommandPathsTest` (5/5), `OnpremInProcessRegressionTest` (3/3), `PluginDispatchTokenTest` (2/2).
4. **`OBS-05` (`DES-API` 1.4 §3.1):** bổ sung `DECISION("decision")`, `REASON("reason")`, `CODE("code")`, `TRACE("trace")` (cùng `ACTOR_ID`, `INBOX_ALREADY_APPLIED`, `OUTCOME`) vào `CrossPluginWritePayloadKey`; thay toàn bộ string literal trong `CrossPluginWriteService` và `CrossPluginWriteDenyAudit`.
5. **`OBS-07`:** cô lập topic per-run (`openerp.events.s21test.<runId>`, `openerp.events.dlq.s21test.<runId>`) trong `CrossPluginWriteKafkaTest` (inject `@ConfigProperty` để profile & test dùng chung topic, không bị ảnh hưởng backlog cũ).
6. **Metrics (`DES-ARCH` §11.1):** bổ sung `openerp.cross_plugin_write.dispatch` (`target_plugin`, `mode`, `status`), `openerp.cross_plugin_write.dispatch_duration_seconds` (`target_plugin`, `mode`), tag `producer` cho `openerp.cross_plugin_write.status_refresh`, tag `target_plugin` cho `openerp.cross_plugin_write.ack_timeout`.

### 8.2. Kiểm chứng (PostgreSQL 16 + Redis + Kafka thật)

Lệnh chạy cuối cùng (PowerShell 5.1, `-Dquarkus.http.test-port=18092`, 0 H2/mock DB):
```powershell
Set-Location 'D:\Projects\open-erp\src\backend'; mvn -B -ntp '-Dquarkus.http.test-port=18092' '-Dtest=com/vn9melody/openerp/modules/eventhub/crossplugin/*Test,com/vn9melody/openerp/modules/plugin/runtime/*Test,com/vn9melody/openerp/modules/plugin/data/PluginManifestSchema21Test,com/vn9melody/openerp/modules/plugin/db/security/*Test,com/vn9melody/openerp/modules/plugin/db/mode/*Test,com/vn9melody/openerp/modules/plugin/db/credential/*Test,com/vn9melody/openerp/modules/plugin/db/settings/*Test,com/vn9melody/openerp/modules/plugin/db/health/*Test,com/vn9melody/openerp/modules/plugin/db/metrics/*Test,com/vn9melody/openerp/modules/plugin/db/backup/*Test,com/vn9melody/openerp/modules/plugin/db/restore/*Test,com/vn9melody/openerp/modules/plugin/db/proof/*Test' '-Dsurefire.failIfNoSpecifiedTests=false' test
```
- **Kết quả tổng:** **PASS 128/128** (Failures 0, Errors 0, Skipped 0, BUILD SUCCESS, 11m03s, exit 0).
- **Nhóm `TASK-622` (85/85 PASS):**
  - `CrossPluginWriteAckTimeoutTest`: 5/5 (gồm budget check fail-closed 1055s < 1800s & DLQ → `OUTBOX_DLQ`)
  - `CrossPluginWriteOpsReplayTest`: 3/3 (`T21-15`/`V-ARCH-45` reconcile + replay idempotent + guard 403/404/409)
  - `CrossPluginWriteKafkaTest`: 2/2 (**PASS ngay lần chạy đầu** với isolated topic)
  - `CrossPluginWriteConsumerTest` (9/9), `CrossPluginWriteInternalResourceTest` (16/16), `CrossPluginWriteOutboxTest` (7/7), `CrossPluginWriteSettlementTest` (6/6), `CrossPluginWriteStatusApiTest` (6/6), `CrossPluginWriteSaasDispatchTest` (5/5), `CrossPluginWriteInProcessMissingHandlerTest` (1/1), `CrossPluginWriteOutboxDisabledTest` (1/1)
  - `PluginDispatchTokenTest` (2/2 — thêm S-33 `<30s`/`>60s` fail-closed), `PluginInProcessDispatchOnlyHttpTest` (2/2), `PluginRuntimeDispatchOnlyHttpTest` (2/2), `PluginInternalCommandPathsTest` (5/5), `OnpremInProcessRegressionTest` (3/3), `PluginManifestSchema21Test` (10/10).
- **Còn lại ngoài scope W2-A:** E2E 3-container Core → target plugin container thật (`T21-11`/`TASK-629`) & QA retest `TR-S21-001`.
