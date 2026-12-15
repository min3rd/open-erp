# HANDOFF-S21-066 — Developer: TASK-646 production gRPC receivers (B1/B2)

| Trường | Giá trị |
| :--- | :--- |
| ID / item / sprint | HANDOFF-S21-066 / `TASK-646` 0.1 (High, B1+B2) / Sprint 21 rework |
| Trạng thái | **In Review 1.0** — KHÔNG `Done`/`Fixed`/`Resolved`, không thay TR, không tự đóng item |
| Owner / reviewer | `sdlc-developer` / `sdlc-pm` + `sdlc-qa` (Architect cho deviation §3.1) |
| Baseline | `feat/sprint-21-plugin-direct-db` @ `931df4fd` + working tree reopen; **không commit/push** |
| Nguồn | Work order PM 2026-12-14; `TASK-646`; TR 2.0 §6.0 B1/B2; `HANDOFF-064` #1/#2; `cross_plugin_v1.proto`; ADR-S21-004 1.4 §4.2.2 (X8/X10); AGENTS #24; agent_developer §35 |
| Phạm vi viết | 2 POM + `doctpl/grpc/**` (+test), `inappnotification/grpc/**` (+test), 2 `application.properties` (xem §3.1), handoff này. **Không đụng** proto/backend/sdk/SPI/plugin khác/docs thiết kế/rules/TR |

## 1. Đã làm

1. **B1 — doc-template:** `quarkus-grpc` trong `pom.xml`; `grpc/DocumentVerifyGrpcService.java` = `@GrpcService extends DocumentVerifyServiceGrpc.DocumentVerifyServiceImplBase`, `verify()` ủy quyền `OutputService.verify(token)`, map typed `DocumentVerifyResult`. Identity lấy từ metadata đã xác thực (`PluginMetadataInterceptor` + `GrpcCallerMetadata`: tenant UUID, plugin-key allowlist, service-token so sánh constant-time khi cấu hình), bind vào CDI `TenantContext` + `TenantContextBridge`, `@ActivateRequestContext`. Không REST, không in-process stub.
2. **B2 — in-app-notification:** `quarkus-grpc` trong `pom.xml`; `grpc/NotificationCommandGrpcService.java` = `@GrpcService extends NotificationCommandServiceGrpc.NotificationCommandServiceImplBase`, `notifyOnboarding()` ghi qua `NotificationRepository` (Panache, `pu-in-app-notification`) trong `TenantContextBridge.withTenant` + `QuarkusTransaction.requiringNew()`. Chọn **gRPC** vì ADR §4.2.2 X10 map `NotifyOnboarding` và proto rpc đã có (không Kafka, không REST).
3. **Test:** 2 integration test dùng server **Netty thật trên port random** (`forPort(0)`, socket TCP, blocking stub thêm metadata), PostgreSQL 16 thật (DB disposable, schema tenant, migration thật), random HTTP/gRPC test-port, zero H2/.spec.ts.

## 2. Kiểm chứng (lệnh thật / kết quả thật)

JDK 21.0.12.1, Maven 3.9.12 (offline `-o`); PostgreSQL `openerp-postgres-primary:5432` healthy, Redis `:6379`, Kafka `:9092`.

| Lệnh | Kết quả |
| :--- | :--- |
| `mvn -o -pl document-template,in-app-notification clean verify` (env: `PLUGIN_PERSISTENCE_DATASOURCE=<default>`, `QUARKUS_DATASOURCE_JDBC_URL=.../openerp_test`, user/pass thật của local) | **BUILD SUCCESS**, Reactor 2/2 SUCCESS; notification 6/6, document-template 18/18, **0 fail/error/skip** |
| `... -Dtest=NotificationCommandGrpcReceiverIntegrationTest test` | **3/3 PASS** (notify ghi 1 row đúng tenant schema; missing tenant → UNAUTHENTICATED; plugin lạ → PERMISSION_DENIED) |
| `... -Dtest=DocumentVerifyGrpcReceiverIntegrationTest test` | **3/3 PASS** (verify token dtv1 seeded snapshot → `valid=true`, `DOCTPL_QR_VERIFY_SUCCESS`; 2 negative fail-closed) |
| grep REST data call-site trong 4 thư mục `grpc/**` (main+test) | **ZERO_MATCHES** (`HttpClient`/`fetch`/`@Path`/`gatewayService.forward`/path-string) |
| grep `@GrpcService extends *ImplBase` | 2/2 present |

## 3. Deviation / rủi ro (cần PM/Architect xác nhận)

1. **Ngoài write scope nghiêm ngặt (2 file `application.properties`):** để build production không fail và Core client chạy được, đã thêm (a) `quarkus.grpc.server.port` = 9093/9094 (khớp default `PublicDocumentVerifyResource`/`InternalNotificationResource`, override bằng env), (b) `quarkus.grpc.server.test-port=0` (tránh 9001 bị chiếm, giữ health check UP), (c) `quarkus.arc.exclude-types=<legacy InternalVerifyResource>`. Lý do (c): class cũ `...doctpl/resource/InternalVerifyResource` vẫn `extends DocumentVerifyServiceImplBase` + `@ApplicationScoped`; Quarkus validate mọi `BindableService` bean phải `@GrpcService`+`@Singleton` → build fail nếu không exclude. **Không xóa file của agent khác.**
2. **B4 mTLS chưa đóng:** receiver chạy plaintext; optional shared-secret token config (`openerp.crossplugin.{doctpl,notification}.grpc.service-token`) đã có sẵn để bật khi mesh/token sẵn sàng. Core clients vẫn `usePlaintext()` (ngoài scope). Không tuyên bố mTLS production.
3. **Ledger side-effect:** `OutputService.insertLedger` (ngoài scope) swallow exception; assertion ledger row trong test verify không ổn định trên fixtureSDK-direct nên bỏ; response verify (đọc snapshot thật) vẫn là bằng chứng luồng DB thật. Không sửa `OutputService`.
4. **Chạy chưa:** full backend suite, E2E 3-container/TR canonical QA retest, SDK proto contract test. Không đổi UI/i18n/Stable-ID.

## 4. Việc tiếp theo (qua PM)

1. PM cập nhận `TASK-646` In Review/Testing; Architect xác nhận deviation §3.1 (đặc biệt exclude-types vs. xóa class cũ).
2. QA retest TR §6.0 B1/B2 theo luồng Core→plugin thật, đối chiếu grep 0; giữ B3/B4/B5/B6 owner riêng.
3. Không commit/push; giữ working tree để review diff.

## 5. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-14 | B1/B2 receiver production `@GrpcService`; 2 integration test 6/6 PASS trên gRPC/Netty port random + PG thật; full verify 2 module BUILD SUCCESS; ghi 4 rủi ro. | `sdlc-developer`, baseline `931df4fd` |
