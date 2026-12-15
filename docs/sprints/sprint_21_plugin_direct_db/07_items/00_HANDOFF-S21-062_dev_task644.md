# HANDOFF-S21-062 — TASK-644 Developer bàn giao (wire DispatchTransport qua gRPC)

| Trường | Giá trị |
| :--- | :--- |
| ID / item | HANDOFF-S21-062 / `TASK-644` 0.1 (High) |
| Trạng thái | **In Review / Testing** — code xong, targeted test 5/5 + transport 4/4 PASS; có 1 blocker contract test ngoài write scope (mục 4). Không `Done`/`Fixed`/`Resolved`, không QA Pass. |
| Baseline | HEAD `931df4fd` + working tree mở lại 2026-12-14 (TASK-640/641 và các tranche khác chưa commit). Không đụng file ngoài scope; không commit/push. |
| Owner / reviewer | `sdlc-developer` / `sdlc-qa` + `sdlc-pm` |
| Input | `TASK-644` 0.1; `HANDOFF-S21-061` blocker #2; `HANDOFF-S21-060` gRPC stubs; `ADR-S21-004` 1.4 §4.2 #17/#24; `CONF-S21-001` 1.4 AC-S21-13/18; AGENTS #24; `agent_developer.md` §35 |

## 1. Thay đổi đã làm

**Proto (SDK canonical)** — `plugins/sdk/src/main/proto/cross_plugin_v1.proto`
- Thêm `rpc Dispatch(DispatchRequest) returns (DispatchAck)` vào `CrossPluginCommandService` (service có sẵn, không thêm service/file proto).
- Thêm message typed `DispatchRequest` (tenant_id, producer_plugin, target_plugin, target_entity, event_id, idempotency_key, `RecordRef command`, trace_id) và `DispatchAck` (status enum + code + aggregate_id). Enum `DispatchAckStatus` dùng prefix `DISPATCH_ACK_` để tránh trùng value `APPLIED`/`FAILED` của `WriteStatus` (proto enum value scope theo package).
- Comment ghi rõ: tenant/idempotency/trace là claim typed từ request đã xác thực; phía nhận vẫn ủy quyền từ metadata mTLS/service-token, không tin body. Không có field SQL/table/column/descriptor.

**Backend main**
- `modules/eventhub/grpc/GrpcDispatchTransport.java` (mới): bean `@ApplicationScoped implements CrossPluginWriteTargetDispatcher.DispatchTransport`. Dùng **generated blocking stub** `CrossPluginCommandServiceGrpc` (không `HttpClient`/REST), có `@ConfigProperty` host/port/timeout (default `localhost:9091`, 30s), gắn metadata `x-tenant-id`/`x-plugin-key`/trace/idempotency, map proto ack → typed ack. transport error → `DispatchAck.unavailable` (fail-closed, giữ nguyên unavailable→DLQ); `DISPATCH_ACK_FAILED` → `DispatchAck.failed` (terminal business rejection). Test seam `setStubOverride` nhận stub thật trên port random. `@PreDestroy` đóng channel.
- `modules/eventhub/crossplugin/CrossPluginWriteTargetDispatcher.java`: thêm flag `failed` vào `DispatchAck` và sửa `classify()` — trước đây nhánh `!duplicate && !retryable && !unavailable` nuốt cả `DispatchAck.failed()` thành `applied(aggregateId=null)`, gây `businessRejectionIsTerminal` FAIL (`settlement(failed)` = null). Giờ phân loại rõ applied/duplicate/retryable/unavailable/failed; fallback kiểm `code == TARGET_APPLIED` nên ack không typed không bao giờ lọt vào nhánh applied. Giữ nguyên metric `mode=grpc`, ack-timeout 1800s (không sửa service ack-timeout), không tự `FAILED -> OK`, idempotency theo `event_id`/`idempotency_key`.

**Test**
- `CrossPluginWriteSaasDispatchTest.businessRejectionIsTerminal`: thêm assert `outcome.detail() == "target-rejected"` để khóa đường settlement FAILED (không phải APPLIED/DLQ).
- `modules/eventhub/grpc/GrpcDispatchTransportTest.java` (mới, 4 case): stub blocking thật tới server gRPC port `0`, kiểm tra request typed (tenant/target/event/idempotency/trace/typed DTO), map applied/duplicate/retryable/failed, và fail-closed khi `Status.UNAVAILABLE`. Không H2, không `.spec.ts`.

## 2. Lệnh đã chạy & kết quả thật

JDK 21.0.12.1 / Maven 3.9.12; PostgreSQL 16 + Redis 7 + Kafka thật (`docker ps` healthy). Test dùng `-Dquarkus.grpc.server.test-port=0 -Dquarkus.http.test-port=0`.

| # | Lệnh | Kết quả |
| :-- | :--- | :--- |
| 1 | `mvn -f plugins/sdk/pom.xml -q -DskipTests install` | **PASS** exit 0 — proto compile, cài artifact có `DispatchRequest`/`DispatchAck`/`DispatchAckStatus` + `getDispatchMethod` |
| 2 | `mvn -f src/backend/pom.xml -DskipTests test-compile` | **PASS** exit 0 (CDI OK, stub sinh từ SDK artifact) |
| 3 | `mvn -f src/backend/pom.xml test -Dtest=CrossPluginWriteSaasDispatchTest -Dquarkus.grpc.server.test-port=0 -Dquarkus.http.test-port=0` | **PASS** exit 0 — **5/5, 0 failure/0 error** (baseline trước fix: 4 PASS/1 FAIL tại dòng 128) |
| 4 | `mvn -f src/backend/pom.xml test -Dtest=GrpcDispatchTransportTest -Dquarkus.grpc.server.test-port=0 -Dquarkus.http.test-port=0` | **PASS** exit 0 — **4/4, 0 failure/0 error** |
| 5 | `mvn -f src/backend/pom.xml test -Dtest='com.vn9melody.openerp.modules.eventhub.crossplugin.*Test,com.vn9melody.openerp.modules.eventhub.grpc.*Test' -Dquarkus.grpc.server.test-port=0 -Dquarkus.http.test-port=0` | **BUILD FAILURE** — 65 test / 14 failure, **tất cả 14 thuộc `RemovedRestDataEndpointsTest`** (lỗi 405 thay vì 404/410 đã có từ trước, HANDOFF-S21-060 blocker #3). 51 test còn lại (gồm 10 class crossplugin + `GrpcDispatchTransportTest` + `PluginEventKafkaAdapterTest`) **0 failure/0 error**, không có regression duplicate/idempotency/ack-timeout do TASK-644. |
| 6 | `mvn -f plugins/sdk/pom.xml test -Dtest=CrossPluginProtoContractTest` | **FAIL** exit 1 — `allDesignServicesAndRpcsAreGenerated:60` expected `[Enqueue, GetStatus]` but was `[Enqueue, GetStatus, Dispatch]` (xem blocker 1) |

Không H2, không mock DB cho luồng nghiệp vụ, không `.spec.ts`, không git commit/push.

## 3. Grep evidence (write scope)

| Pattern | Kết quả | Diễn giải |
| :--- | :---: | :--- |
| `HttpClient`, `java.net.http`, `fetch(`, `@Path`, `/api/v1` trong main write scope (bỏ comment) | **0** | 0 REST data call-site; 2 comment Javadoc còn lại chỉ ghi "đã xóa REST" |
| `service ` trong proto canonical | **12** | không thêm proto/service mới, chỉ thêm 1 rpc |
| `writeValueAsBytes` / `RecordRef` trong transport | typed | payload là `bytes` có kiểu, không `Map<String,Object>` |

## 4. Blocker / rủi ro / phần chưa làm

1. **B1 — SDK contract test cần update (High, ngoài write scope):** `plugins/sdk/src/test/java/.../CrossPluginProtoContractTest.java` giữ expected rpc list cứng `[Enqueue, GetStatus]` cho `CrossPluginCommandService` và `rpcTotal = 20`. Thêm `Dispatch` làm test fail (`expected [Enqueue, GetStatus] but was [Enqueue, GetStatus, Dispatch]`; total thành 21). File này **không nằm trong write scope TASK-644**, nên dev **không sửa**. Cần PM giao 1 dòng sửa: `List.of("Enqueue", "GetStatus", "Dispatch")` và `assertEquals(21, rpcTotal)` (hoặc item riêng). Proto đã compile và stub đã sinh đúng; đây là guard test lỗi thời, không phải lỗi runtime.
2. **B2 — TLS/mTLS channel (residual, cần Architect/PM):** `GrpcDispatchTransport` dùng `ManagedChannelBuilder.usePlaintext()` với host/port qua `@ConfigProperty`; không sửa `application.properties` (ngoài scope). Production cần terminate mTLS (service mesh/ingress) hoặc cấp cấu hình trust-store; dev không tự đổi hạ tầng. Identity vẫn lấy từ metadata/token, không từ body.
3. **B3 — Phía server `Dispatch` trên target plugin:** Core client + proto đã sẵn; implementation rpc `Dispatch` trong target plugin thuộc tranche plugin khác (ngoài scope). Trước khi có server đó, SaaS dispatch fail-closed `unavailable → DLQ` đúng thiết kế.
4. **B4 — `RemovedRestDataEndpointsTest` (pre-existing, không phải TASK-644):** 14/21 case kỳ vọng 404/410 nhưng nhận 405 cho mọi POST/PUT không khớp route (probe độc lập ở HANDOFF-S21-060 blocker #3 xác nhận hành vi áp dụng chung). Ngoài write scope, dev không sửa filter/route.
5. **B5 — Chưa chạy:** full `mvn verify`, E2E nhiều container, QA `TR-S21-001` canonical. Không tự nhận Pass các gate này.

## 5. Việc tiếp theo cho QA / PM

- PM: xử lý B1 (update SDK contract test) rồi chạy lại lệnh 6; quyết B2 (mTLS) và B3 (tranche plugin server). Giữ item ở In Review/Testing; PM cập nhật trạng thái/index.
- QA: chạy lại lệnh 3/4/5, đối chiếu surefire XML; grep REST data call-site toàn tree theo AC-S21-18; kiểm duplicate/idempotent, ack-timeout 1800s/không auto FAILED→OK, DLQ chỉ cho unavailable; cập nhật **một** `TR-S21-001`.
- Giữ diff working tree để review; không commit/push.

## 6. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-14 | Dev TASK-644: thêm rpc/message Dispatch vào proto canonical, bean `GrpcDispatchTransport` (gRPC stub, metadata, fail-closed), sửa classify FAILED, test SaaS 5/5 + transport 4/4 PASS; ghi blocker SDK contract test. | `sdlc-developer` theo work order TASK-644; baseline `931df4fd`; Self-reviewed |
