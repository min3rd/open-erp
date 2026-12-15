# HANDOFF-S21-061 — TASK-641 Developer bàn giao (xóa legacy dispatch + PluginEventPublisher → Kafka)

| Trường | Giá trị |
| :--- | :--- |
| ID / item | HANDOFF-S21-061 / `TASK-641` 0.1 (High) |
| Trạng thái | **In Review / Testing** — code xong, compile PASS; một số test Quarkus **Blocked** bởi lỗi CDI ngoài scope (xem mục 4). Không `Done`/`Fixed`/`Resolved`, không QA Pass. |
| Baseline | Working tree hiện tại (HEAD `931df4fd` + các thay đổi đồng thời của TASK-632/633/634…636/640). Không đụng file của agent khác. Không commit/push. |
| Owner / reviewer | `sdlc-developer` / `sdlc-qa` + `sdlc-pm` |
| Input | `TASK-641` 0.1; `ADR-S21-004` 1.4 §4.2/§4.3/§5.2; `DES-API` 1.7 §20.2/§20.3; `TASK-631` handoff gaps #3/#4 (B4/B6); `CONF-S21-001` 1.4 AC-S21-13/18; AGENTS #24; `agent_developer.md` §35 |

## 1. Thay đổi đã làm

**Backend**
- `modules/plugin/service/PluginRuntimeGatewayService.java`: xóa hoàn toàn phương thức dispatch HTTP dữ liệu (`forwardInternalCommand` → URL internal entity-write + token `aud=plugin-dispatch`) và helper `execute`/`PLUGIN_KEY_PATTERN` chỉ phục vụ nó. Giữ nguyên A5 `forward()` reverse-proxy browser→UI và startup validation TTL dispatch token (S-33). Comment cập nhật: path internal đã retired, deny vẫn chặn trước auth.
- `modules/eventhub/crossplugin/CrossPluginWriteTargetDispatcher.java`: thay HTTP dispatch bằng hợp đồng typed gRPC `DispatchTransport` / `DispatchCommand` / `DispatchAck` (tenant, producer/target, event_id, typed record, idempotency_key, trace — lấy từ request đã xác thực, không header tự khai). Phân loại applied/duplicate/retryable/unavailable/failed giữ nguyên; metric đổi `mode=grpc`; fail-closed khi không có transport (không fallback REST). A1 M-12 B giữ nguyên: ack-timeout 1800s, không tự `FAILED -> OK`, idempotency theo event_id/idempotency_key.
- `modules/plugin/runtime/PluginInternalCommandPaths.java`: chỉ cập nhật Javadoc — aqui là **deny pattern** của A5 (không phải call-site), chặn path dữ liệu đã retired trước auth; không đổi logic.

**Catalog plugin**
- Xóa `resource/CatalogInternalEntityWriteResource.java`, `resource/CatalogLegacyEntityWriteResource.java` (2 REST data resource) và 2 test tương ứng.
- `service/CrossPluginEntityWriteService.java`: giữ typed applier `apply()`, xóa S-30 legacy proxy path (`applyLegacyProxy`, `authenticateAndValidateLegacy`, cờ `entity-write-proxy-retired`, `isEntityWriteProxyRetired()`); không còn REST call-site trong service.

**SDK**
- `plugin/sdk/event/PluginEventPublisher.java`: xóa toàn bộ `HttpClient`, URL plugin-events, service/fanout token và header tự khai. Thay bằng typed protobuf `EventDeliveryEnvelope` (`plugin_business_event` oneof, payload `bytes` typed) giao cho `PluginEventTransport` (outbox/Kafka `openerp.events`). `event_delivery_id` deterministic (idempotency); log chỉ event type/delivery id, không payload/PII; best-effort khi thiếu transport.

**Test**
- Sửa `CrossPluginWriteSaasDispatchTest` (5 case): dùng typed transport stub, kiểm chứng command typed + settlement/checkpoint/retry/DLQ trên PostgreSQL thật (không còn mock HTTP).
- Thêm `plugins/sdk/.../event/PluginEventPublisherTest` (5 case), `src/backend/.../modules/eventhub/grpc/PluginEventKafkaAdapterTest` (real Kafka, 1 case).

## 2. Lệnh đã chạy & kết quả thật

| Lệnh (cwd) | Môi trường | Kết quả |
| :--- | :--- | :--- |
| `mvn -q -DskipTests test-compile` (`plugins/sdk`) | JDK 21 / Maven 3.9 | **PASS** exit 0 |
| `mvn -q test -Dtest=PluginEventPublisherTest,CrossPluginProtoContractTest` (`plugins/sdk`) | plain JUnit | **PASS** exit 0 — 5 + 4 test, 0 error/0 failure (surefire XML) |
| `mvn -q -DskipTests test-compile` (`src/backend`) | JDK 21 / Maven 3.9 | **PASS** exit 0 |
| `mvn -q -DskipTests test-compile` (`plugins/catalog`) | JDK 21 / Maven 3.9 | **PASS** exit 0 |
| `mvn -q test -Dtest=PluginInternalCommandPathsTest` (`src/backend`) | plain JUnit | **PASS** exit 0 — 6 test, 0 error/0 failure |
| `mvn -q test -Dtest=CrossPluginWriteSaasDispatchTest,PluginInternalCommandPathsTest,PluginEventKafkaAdapterTest` (`src/backend`) | PG16/Redis7/Kafka thật (`docker ps` healthy) | **FAIL** exit 1 — **không phải lỗi code TASK-641**: CDI augmentation báo 3 `UnsatisfiedResolutionException` (xem mục 4); test Quarkus bị skip. Không tuyên bố Pass. |

Không H2, không mock DB, không `.spec.ts`, không commit/push.

## 3. Grep evidence (write-scope main files)

| Pattern | Kết quả sau | Diễn giải |
| :--- | :---: | :--- |
| `forwardInternalCommand` | **0** | method + mọi call-site đã xóa |
| `X-Plugin-Fanout-Token` | **0** | không còn header/call-site |
| `/api/v1/internal/plugin-events` | **0** | HTTP publish đã xóa |
| `internal-entity-write` | **3** | **duy nhất** trong `PluginInternalCommandPaths` (2 comment + 1 hằng số deny pattern của A5) — PM cho phép "A5 denylist comments may remain but not call-sites" |

`HttpClient`/`java.net.http` chỉ còn trong `PluginRuntimeGatewayService.forward()` = A5 browser→UI reverse proxy (control-plane/edge, không phải cross-plugin data). File catalog resource đã xóa (test `-e` = DELETED). Kafka test dùng broker `localhost:9092`, topic riêng `openerp.events.s21event.*`.

## 4. Blocker / rủi ro / phần chưa làm (không tự nhận Pass)

1. **B1 — CDI wiring ngoài scope (High, chặn test Quarkus backend):** TASK-640 đang chuyển `modules/eventhub/grpc/CrossPluginCommandGrpcAdapter` thành `@GrpcService` (mtime 19:56) nhưng `CrossPluginOpsGrpcService#adapter`, `CrossPluginCommandGrpcAdapterTest#adapter`, `CrossPluginGrpcDualModeGuardTest#adapter` vẫn inject `@Default` → augmentation fail. **Không sửa** (ngoài write scope, agent khác đang làm). Cần PM/TASK-640 thêm qualifier phù hợp rồi re-run lệnh mục 2.
2. **B2 — Transport bean cho `DispatchTransport` chưa có (High, wiring):** seam typed đã sẵn nhưng chưa có `@GrpcService` implementation ánh xạ sang `PluginCrossPluginCommandService.Dispatch` (proto chưa có rpc này — TASK-640 giữ). Production fail-closed `TARGET_UNAVAILABLE` cho SaaS dispatch cho tới khi PM giao item wiring. Đây là blocker thiết kế đã có từ TASK-631 B1, không tái lập REST proxy.
3. **B3 — Applier catalog không còn caller trong tranche này:** `CrossPluginEntityWriteService.apply()` là typed applier (đã sạch REST) nhưng target consumer phía catalog gọi nó thuộc tranche plugin khác; QA cần xác nhận luồng consumer tồn tại trước khi đánh Pass luồng ghi.
4. **B4 — Chưa chạy:** Quarkus E2E (do B1), full `mvn verify`, replay/idempotency end-to-end, QA `TR-S21-001` canonical.

## 5. Việc tiếp theo cho QA / PM

- PM: xử lý B1 (TASK-640 qualifier) rồi cho dev re-run targeted test; phân công B2 (gRPC Dispatch rpc + wiring) nếu chưa có item.
- QA: sau B1, chạy lại 3 test Quarkus ở mục 2; grep `@Path` + path-string toàn tree; xác nhận negative 404/410, idempotency, ack-timeout 1800s/không auto FAILED→OK, Kafka `EventDeliveryEnvelope`; cập nhật **một** `TR-S21-001`.
- Giữ diff working tree để review; không commit/push.

## Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-14 | Dev TASK-641: xóa HTTP dispatch + 2 REST data resource catalog; gRPC typed dispatch seam; PluginEventPublisher → typed Kafka envelope; test SDK/Kafka; grep evidence; blocker CDI TASK-640. | `sdlc-developer` theo work order TASK-641; baseline working tree |
