# TASK-610 — Kafka form write event/outbox

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-610 / Task / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Severity / trạng thái | **High** / **Done (QA TR-S21-001 3.0 PASS sign-off 2026-12-15; PM DoD REV-S21-002 5.0 CLOSED 2026-12-15)** — Kafka form write outbox; BUG-326 Resolved; AC-S21-13 Pass |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-pm` + QA/reviewer độc lập |
| Cập nhật / input version | 2026-12-08 / [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) 1.1; [SOL-S21-001](../05_solutions/01_SOL-S21-001_plugin_direct_db_solution.md) 0.8; [ADR-S21-001](../05_solutions/02_ADR-S21-001_plugin_db_access_model.md) 0.8; [ADR-S21-002](../05_solutions/03_ADR-S21-002_credential_migration_ownership.md) 0.8; [ADR-S21-003](../05_solutions/04_ADR-S21-003_protocol_disposition_rule_amendment.md) 0.8; [DES-ARCH](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) 0.8; [DES-DB](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) 0.8; [DES-API](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) 0.8; [DES-UI](../06_designs/ui/01_DES-UI-S21-001_plugin_db_admin_ui.md) 0.6 (N/A); [HANDOFF-S21-012](./00_HANDOFF-S21-012_developer_rollout_protocol.md) 1.0 |
| depends_on / blocks / parent | TASK-609 / TASK-612, TASK-618 / FEAT-74 |
| Write scope / baseline | `src/backend/.../eventhub/**`, `event_outbox` consumer/producer, test `.../eventhub/**`, config; cập nhật `TASK-610_*.md` / `develop` `86198b68` + working tree Sprint 21 docs 0.8; Design ready `REV-S21-001` 1.3 PASS + PM gate 2026-12-08 |

## 1. Mục tiêu và scope

Giữ Kafka cho ghi chéo/event; outbox transaction với direct DB; không gọi REST plugin khác; consumer idempotent/retry/DLQ; tenant isolation; metric/audit (ADR-S21-003 §2.2.3, V-S21-32/33).

## 2. AC và truy vết

| AC | Kịch bản/điều kiện | Design/version | Test/evidence |
| :--- | :--- | :--- | :--- |
| AC-S21-13 | Phần Kafka/outbox của AC: giữ Kafka cho event/outbox, form write chuyển sang event; consumer idempotent/retry/DLQ | CONF 1.1; DES-DB 0.8 / ADR-002 0.8 / DES-ARCH-API-ADR-003 0.8 | V-S21-32 Core pipeline PASS (form plugin client Not Run — xem §5); V-S21-33 PASS real Kafka; see §4 |

## 3. Các thao tác

- [x] Rà form write path; phát event/outbox trong transaction: thêm event `form.entity.write.requested`/`applied`/`failed`, `CrossPluginWriteService`, endpoint nội bộ `POST /api/v1/internal/cross-plugin-writes` (enqueue + applied/failed) và outbox row dùng đúng contract `event_id` (row id = Kafka header = payload).
- [x] Consumer idempotent/retry/DLQ; metric/audit: `CrossPluginWriteConsumerService`, checkpoint `(consumer_group,event_id)`, bảng `event_consumer_retry` (V11.0.3) với backoff/lease/DLQ, `plugin_operation_logs` (`CROSS_PLUGIN_WRITE`), Micrometer counters/gauge; Kafka consumer tùy chọn cho target in-process.
- [x] Test event/outbox, duplicate, tenant isolation trên PostgreSQL 16 thật; Kafka producer/consumer thật `localhost:9092`.
- [ ] Form plugin chuyển `EntityWriteProxyClient` sang endpoint/outbox: **ngoài write scope R2**, chuyển PM giao item plugin/SDK (xem §5).

## 4. Tiêu chí và kiểm chứng

- [x] Đáp ứng AC/thiết kế hiện hành, có diff và docs liên quan.
- [x] Backend test trên PostgreSQL/Redis thật, không H2/mock; frontend không viết `.spec.ts` (UI N/A).
- [x] Tenant isolation, 4 khuôn mẫu API, i18n/Zero-Emoji/stable ID nếu có UI (UI N/A).
- [ ] Reviewer/QA xác nhận; phần N/A ghi lý do.

| Kiểm tra / baseline / môi trường | Kết quả | Evidence |
| :--- | :--- | :--- |
| `mvn -f src/backend/pom.xml -DskipTests -q compile` | **PASS** (exit 0) | 2026-12-08, JDK 21 |
| TASK-610 tests (5 classes, gồm Kafka): `CrossPluginWriteOutboxTest` 7, `CrossPluginWriteOutboxDisabledTest` 1, `CrossPluginWriteConsumerTest` 9, `CrossPluginWriteInternalResourceTest` 9, `CrossPluginWriteKafkaTest` 1 | **PASS 27/27** | PostgreSQL 16.16 thật `openerp_test` + Redis 7.2 + Kafka `localhost:9092`; log `logs/sprint21-dev/task-610-tests-2026-12-08.log` |
| `CrossPluginWriteKafkaTest` trên broker thật | **PASS 1/1** | `localhost:9092` (compose profile `kafka`); outbox relay producer → Core consumer apply → consume `form.entity.write.applied`; duplicate Kafka record (same `event_id`) suppressed; log `logs/sprint21-dev/task-610-kafka-test-2026-12-08.log` |
| Full eventhub regression (TASK-610 27 + existing 21) trong bản copy backend cách ly | **PASS 48/48**, BUILD SUCCESS | PostgreSQL/Redis/Kafka thật; log `logs/sprint21-dev/task-610-eventhub-regression-final.log` |
| **BUG-326 hotfix:** `mvn -f src/backend/pom.xml -DskipTests -q compile` / `test-compile` | **PASS**, exit 0 | 2026-12-08/09, JDK 21.0.12.1 |
| **BUG-326 hotfix:** `mvn -f pom.xml -Dtest='CrossPluginWriteInternalResourceTest,CrossPluginWriteOutboxTest,CrossPluginWriteConsumerTest' test` (bản copy cách ly `src/backend`) | **PASS 30/30**, 0 failure/error, exit 0 (`InternalResource` 14, `Outbox` 7, `Consumer` 9); working tree chính cũng đã PASS 30/30 ngày 2026-12-08 trước khi thêm assertion envelope `params` | PostgreSQL 16.16 `openerp_test` + Redis 7.2 thật; log `logs/sprint21-dev/bug326-tests-2026-12-09.log` (và `logs/sprint21-dev/bug326-tests-2026-12-08.log`) |
| **BUG-326 hotfix:** `mvn -f pom.xml -Dtest='CrossPluginWriteKafkaTest,CrossPluginWriteOutboxDisabledTest' test` (bản copy cách ly) | **PASS 2/2**, 0 failure/error, exit 0 (Kafka thật 1/1) | Kafka 7.6.0 `localhost:9092`; log `logs/sprint21-dev/bug326-kafka-test-2026-12-09.log` |
| Không H2/mock; không frontend `.spec.ts` | **PASS** | Test dùng PG/Redis/Kafka thật; UI N/A |

**Ghi chú môi trường:** lần chạy đầu trong working tree chính bị lỗi classloader do build song song của package R3 (`clean`/compile cùng `src/backend`) ghi đè `src/backend/target` giữa lúc test; lần evidence cuối chạy trên bản copy `src/backend` cách ly (cùng source/config) để tránh race. `mvn -f src/backend/pom.xml -DskipTests -q compile` trong working tree chính (sau khi R3 land) vẫn **PASS**; `test-compile` chạy lại sau đó bị R3 `clean` cắt ngang, không phải lỗi source TASK-610.

**Ghi chú BUG-326 (2026-12-09):** working tree chính tiếp tục bị session khác build song song vào `src/backend/target` (classloader `PathTreeClassPathElement ... expected to provide ... but failed`, `NoClassDefFoundError`, gRPC port 9001 bị JVM cũ giữ); hotfix được verify lần cuối trên bản copy `src/backend` cách ly cùng source/config, cùng PostgreSQL/Redis/Kafka thật. Bản 30/30 trên working tree chính ngày 2026-12-08 (`bug326-tests-2026-12-08.log`) PASS trước khi thêm một assertion envelope `params` vào test; không có thay đổi main code sau đó.

## 5. Bàn giao và lịch sử

**Files đổi (main):**
- `modules/eventhub/crossplugin/`: `CrossPluginWriteEvent`, `CrossPluginWritePayloadKey`, `CrossPluginWriteCode`, `CrossPluginWriteCommand`, `CrossPluginWriteException`, `CrossPluginWriteTargetHandler`, `CrossPluginWriteHandlerRegistry`, `EventConsumerRetry`, `CrossPluginWriteService`, `CrossPluginWriteConsumerService`, `CrossPluginWriteRetryJob`, `CrossPluginWriteKafkaConsumerJob`.
- `modules/eventhub/resource/InternalCrossPluginWriteResource.java`.
- `modules/eventhub/outbox/OutboxEventType.java` (thêm 3 event type), `OutboxPublisher.java` (DLQ envelope/overload), `OutboxService.java` (overload cho phép caller chọn `event_id`).
- `src/backend/src/main/resources/db/migration/V11.0.3__event_consumer_retry.sql` (bảng retry/DLQ + RLS + grant relay/app, idempotent).
- `src/backend/src/main/resources/application.properties` (config `openerp.cross-plugin-write.*`).
- `src/backend/src/test/resources/application.properties`: thêm `openerp.plugin.db.backup.root`/`openerp.plugin.db.restore.drill.database` để `@QuarkusTest` boot (Wave 3A String injection với default rỗng bị Quarkus validation coi là thiếu) — **test-only**, không đổi product behavior.

**Files đổi (test):** `src/backend/src/test/java/.../eventhub/crossplugin/{CrossPluginWriteTestSupport,CrossPluginWriteOutboxTest,CrossPluginWriteOutboxDisabledTest,CrossPluginWriteConsumerTest,CrossPluginWriteInternalResourceTest,CrossPluginWriteKafkaTest}.java`.

**Đã kiểm:** compile PASS; 48/48 test eventhub trên PG16.16/Redis/Kafka thật; Kafka producer/consumer/ack/duplicate thật; tenant isolation outbox + retry (RLS `openerp_app`, relay role); audit `plugin_operation_logs`; metrics `/q/metrics`; không commit/push.

**BUG-326 hotfix (TASK-610 0.4, HANDOFF-S21-015):** `/api/v1/internal/cross-plugin-writes` (request/applied/failed) chỉ nhận `PLUGIN_SERVICE` JWT qua `X-Plugin-Service-Token`; identity tenant/plugin từ claim JWT; `X-Plugin-Fanout-Token` khác rỗng → 403 `CROSS_PLUGIN_WRITE_FANOUT_FORBIDDEN`; `X-Tenant-Id`/`X-Plugin-Key` lệch claim → 403 `_TENANT_MISMATCH`/`_SOURCE_MISMATCH`; audit DENY `plugin_operation_logs` (`REQUEST_DENIED`/`FAILED`, `decision=DENY`, `reason`, `code`, `trace`) ghi `REQUIRES_NEW`, fanout-only dùng `tenant_id=null`/`plugin_key=unauthenticated`, không dùng header làm identity. Test âm + regression 30/30 bắt buộc + 2/2 Kafka/disabled PASS trên PG/Redis/Kafka thật; chi tiết/hạn chế tại `BUG-326` 0.3 §6.

**Chưa kiểm / residual / blocker:**
- **Form plugin client chưa chuyển:** `plugins/form/.../FormResponseService.writeMappedEntity` vẫn gọi `EntityWriteProxyClient` (Internal Write Proxy). R2 chỉ triển khai phía Core eventhub; cần item plugin/SDK để gọi endpoint outbox. **TASK-609/R3 không được xóa Proxy trước khi form chuyển**, nếu không form mapping hỏng. Đây là blocker bàn giao R3.
- **Target plugin consumer SaaS chưa có:** plugin đích phải tự consume `form.entity.write.requested`, ghi schema của mình, phát `applied`/`failed`. Core cung cấp SPI `CrossPluginWriteTargetHandler` + consumer tùy chọn cho in-process (`openerp.cross-plugin-write.kafka-consumer.enabled=true`); E2E form→target thật chờ item plugin.
- **Transaction form response ↔ outbox:** endpoint Core là control-plane enqueue, không cùng transaction với direct DB của form (khác datasource/role). Đúng ADR cần plugin ghi outbox trong schema mình trong cùng transaction; hiện chưa thực hiện được trong write scope R2.
- **Kafka DLQ topic thật:** trạng thái DLQ + failed ack được test trên PG với transport `noop`; publish DLQ ra topic thật chưa chạy trong suite — QA bước 08 kiểm.
- **Đã đóng cho endpoint cross-plugin-writes:** fanout token/header identity bị loại (BUG-326 0.3). Các internal endpoint khác còn nhận fanout token là debt bảo mật đã biết (ADR-S21-003 §2.2.4), cần item riêng.
- `BUG-326` 0.3 ghi lệch thứ tự 401/403 cho fanout-only giữa work order (403) và ADR/DES 1.0 (401 khi không có JWT hợp lệ); code/test hiện theo work order. PM/Architect cần chốt trước QA retest.
- Migration đặt `V11.0.3` (không phải V10.4.0) vì DB đã apply V11.0.x; tránh Flyway out-of-order.
- Idempotency key outbox là unique toàn cục; trùng key khác tenant trả 409, không lộ dữ liệu.
- Không sửa manifest/plugin/SDK/Proxy/V11.0.0–2/design/review.

**Bước tiếp:** PM giao reviewer/QA; QA chạy E2E form→event→target→ack sau khi form client được chuyển, Kafka DLQ topic thật và multi-tenant; cập nhật `TR-S21-001` canonical. Không tự chuyển Done/QA Pass.

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-08 | PM tạo item sau Design ready; giao Developer/QA theo dependency | READ-S21-001 1.3; CONF 1.1; DES-DB 0.7 |
| 0.2 | 2026-12-08 | Developer R2: event/outbox producer + internal endpoint, consumer idempotent/retry/DLQ, metric/audit, tenant isolation; test PG16.16/Redis/Kafka thật 48/48 PASS; chuyển In Review; form client/target SaaS consumer ghi Blocked ngoài scope | HANDOFF-S21-012 1.0; ADR-003 0.8; DES-ARCH/DB/API 0.8 |
| 0.3 | 2026-12-08 | QA TR 1.2 phát hiện **BUG-326 High** (fanout token + header tự khai cho `/internal/cross-plugin-writes`); PM tạo TASK-621 cho form outbox/target consumer; giữ In Review, không Done | TR-S21-001 1.2; BUG-326 0.1; TASK-621 0.1 |
| 0.4 | 2026-12-09 | Developer hotfix **BUG-326** phương án 1: endpoint chỉ nhận `PLUGIN_SERVICE` JWT, fanout/header spoof → 403 + audit DENY REQUIRES_NEW; test âm + regression 30/30 bắt buộc + 2/2 Kafka/disabled PASS trên PG/Redis/Kafka thật; BUG-326 chuyển Fixed — In Review; giữ In Review, chưa Done | HANDOFF-S21-015 1.0; BUG-326 0.3; ADR-S21-003 1.0; DES-API 1.0; log `logs/sprint21-dev/bug326-tests-2026-12-09.log`, `logs/sprint21-dev/bug326-kafka-test-2026-12-09.log` |
