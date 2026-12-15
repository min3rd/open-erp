# HANDOFF-S21-064 — Developer: TASK-645 gói B (đóng 3 REST data call-site cuối)

| Trường | Giá trị |
| :--- | :--- |
| ID / item / sprint | HANDOFF-S21-064 / `TASK-645` 0.1 (High, gói B backend) / Sprint 21 rework |
| Trạng thái | **In Review 1.0** — KHÔNG `Done`/`Fixed`/`Resolved`, không thay QA `TR-S21-001`, không tự đóng item |
| Owner / reviewer | `sdlc-developer` / `sdlc-pm` + `sdlc-qa` (+ Architect cho 2 blocker receiver ở mục 3) |
| Baseline | `feat/sprint-21-plugin-direct-db` @ `931df4fdbd8f46582dd3b85e5920e3b513b9a410` (HEAD); working tree nhiều file uncommitted của tác giả khác — đọc `git status` trước, **không commit/push** |
| Nguồn | Work order PM 2026-12-14; `TASK-645` 0.1; `ADR-S21-004` 1.4 §4.2.2 (X8/X4/5/6/11/X10) + §4.3/§4.4; `REV-S21-003` 1.4; `AGENTS.md` #24/#35; `agent_developer.md` §35; `cross_plugin_v1.proto` canonical |
| Phạm vi viết | 3 file backend/main + `InternalVerifyResource.java` + test tương ứng + handoff này. **Không đụng** SDK proto/proto test, grpc/crossplugin (TASK-644), POM plugin, docs khác, rules, TR |

## 1. Đã làm (trong write scope)

1. **D1 / X8 — Core→document-template verify:** `PublicDocumentVerifyResource` bỏ `HttpClient`/`HttpRequest`/`baseUrl + "/api/v1/doctpl/internal/verify/"`; hop Core→plugin nay là gRPC typed `DocumentVerifyService.Verify` (`DocumentVerifyRequest`/`DocumentVerifyResult` từ proto canonical), tenant/plugin đi trong gRPC metadata đã xác thực. Edge **browser→Core** `/api/v1/public/document-verify/{token}` vẫn giữ (A9 first-party, actor là trình duyệt ẩn danh, không phải plugin). Config host/port/timeout qua `@ConfigProperty`; có `stubOverride` test seam.
2. **D1 receiver:** `InternalVerifyResource` bỏ JAX-RS `@Path("/verify/{token}")`, chuyển thành `DocumentVerifyServiceImplBase` typed, ủy quyền `OutputService.verify(token)` và map sang `DocumentVerifyResult` (`valid/document_id/status/code/verified_at_epoch_ms`).
3. **D2 / X4-X6/X11 — event fanout:** `PluginEventHubService.deliverOrSchedule` bỏ `gatewayService.forward(... "/api/v1/" + target + "/internal-events")`; thay bằng `OutboxService.enqueue(...)` ghi payload typed `EventDeliveryEnvelope` vào `event_outbox` (`OutboxEventType.PLUGIN_BUSINESS_EVENT`, idempotency key = `event_delivery_id`), do outbox relay phát lên `openerp.events`. Chọn đúng nhánh `oneof`: `workflow.instance.completed` → `WorkflowInstanceCompleted` (khớp consumer employee/workflow hiện có), sự kiện khác → `PluginBusinessEvent` (bytes payload). `PluginEventRelayJob` **không đổi** — đã bọc `TenantJpaContext.withPlatformContext` + `QuarkusTransaction.requiringNew()`, thỏa mãn giao dịch của outbox.
4. **D3 / X10 — onboarding notification:** `InternalNotificationResource` bỏ endpoint/service-token HTTP `@POST /onboarding-invite` và `gatewayService.forward("/api/v1/in-app-notification/notifications")`; nay là producer CDI gọi gRPC typed `NotificationCommandService.NotifyOnboarding` (`OnboardingNotifyRequest`/`OnboardingNotifyResult`), giữ tra cứu user theo tenant bằng SQL constant + bound params, fail-closed sang `NOTIFICATION_UNAVAILABLE` khi kênh lỗi. Không PII trong log.

Proto **không đổi** — cả 3 RPC/message cần thiết đã có trong `cross_plugin_v1.proto` (`DocumentVerifyService.Verify`, `NotificationCommandService.NotifyOnboarding`, `EventDeliveryEnvelope`). Không thêm REST dự phòng.

## 2. Kiểm chứng (lệnh thật / kết quả thật)

JDK 21.0.12, Maven 3.9.12 (offline). Hạ tầng thật đang chạy: `openerp-postgres-primary:5432`, `openerp-redis:6379`, `openerp-kafka:9092`.

| Lệnh | Kết quả |
| :--- | :--- |
| `mvn -o -q -f src/backend/pom.xml -DskipTests compile` | **PASS** |
| `mvn -o -q -f plugins/document-template/pom.xml -DskipTests compile` | **PASS** |
| `mvn -o -q -f src/backend/pom.xml -DskipTests test-compile` | **PASS** |
| `mvn -o -f src/backend/pom.xml -Dtest=PublicDocumentVerifyGrpcTest,PluginEventHubOutboxTest,InternalNotificationGrpcTest test` | **PASS 8/8**, 0 fail/error (server gRPC in-process port 0; outbox row đọc lại từ PostgreSQL thật và parse ngược proto bằng `JsonFormat`) |
| `bash scripts/qa/s21/s21_grep_evidence.sh /tmp/s21-645-grep` | **DATA_CALLSITE_COUNT=0**, `LOGICAL_DATA_GROUP_COUNT=0`, `REVIEW_UNCLASSIFIED_COUNT=0`, `STRING_BASED_HIT_COUNT=0`; bucket A1–A9/§5.3/deny-pattern giữ nguyên; **không còn** `OUTBOUND_DATA_HOP_X8_VERIFY` / `_INTERNAL_EVENTS` / `_ONBOARDING_INVITE` |
| grep path literal trong 5 file write-scope (`internal/verify/`, `/internal-events`, `onboarding-invite`, `HttpRequest.newBuilder`, `gatewayService.forward`) | **0 dòng** |

File test mới: `PublicDocumentVerifyGrpcTest` (3), `PluginEventHubOutboxTest` (2), `InternalNotificationGrpcTest` (3) — `@QuarkusTest`, PostgreSQL/Redis thật, ephemeral port, **không H2/.spec.ts**.

Quan sát môi trường (không phải lỗi gói này): log test có `Port(s) already bound: 9001` từ cấu hình gRPC server mặc định của suite (test của gói dùng port 0 nên vẫn PASS); script grep in cảnh báo `sort: cannot read: 197609` trên Git Bash nhưng log/classification/count vẫn đầy đủ, chạy lại bằng QA trên môi trường chuẩn được khuyến khích.

## 3. Blocker / rủi ro — cần PM/Architect phán quyết (không tự sửa ngoài scope)

1. **Receiver document-template chưa được host:** `InternalVerifyResource` đã là typed gRPC service nhưng module `plugin-document-template` **chưa có dependency `quarkus-grpc`** và chưa gắn `@GrpcService`; Core client (default `localhost:9093`) chưa có server production. Test dùng server in-process nên mapping typed được chứng minh, nhưng luồng end-to-end Core→plugin chưa chạy được. Cần PM giao owner đổi POM + annotate (ngoài write scope này).
2. **Receiver in-app-notification chưa có:** plugin này hiện **không có** implementation `NotificationCommandService` (`@GrpcService`); employee plugin đã có client `OnboardingNotificationClient` nhưng head nhận Core-side vẫn chưa có server production (default `localhost:9094`). Cần Architect xác nhận item hosting receiver hoặc dùng chung server của employee.
3. **Contract public edge thay shape (cần xác nhận):** response browser→Core giờ dẫn từ `DocumentVerifyResult` (`valid`, `document_id`, `document_code`, `status`, `code`, `verified_at_epoch_ms`, `verified_at`); các field cũ `source_status`, `issued_at`, `masked_fields`, `warnings` không còn trong proto canonical. Design ADR §4.4/DES-API §20.1 chỉ định nghĩa field mới — đề nghị PM/Architect/frontend xác nhận trước khi QA chốt regression.
4. **mTLS hardening:** client mới dùng `ManagedChannelBuilder.usePlaintext()` theo mẫu `GrpcDispatchTransport` hiện hữu; metadata tenant/plugin từ request Core đã xác thực. Cấu hình mTLS cho 9093/9094 nằm ngoài scope.
5. Chạy chưa: full backend suite, SDK proto contract test (agent khác), E2E/QA `TR-S21-001`, build plugin in-app-notification. Không có thay đổi UI/i18n/Stable-ID.

## 4. Việc tiếp theo (qua PM)

1. PM cập nhật `TASK-645` lên In Review/Testing; giao architect/owner xử lý 2 blocker receiver (mục 3.1/3.2) trước khi tuyên bố luồng runtime end-to-end.
2. QA chạy lại `s21_grep_evidence.sh` trong TR canonical, đối chiếu `DATA_CALLSITE_COUNT=0` và xác nhận A9 edge/public verify regression (mục 3.3); kiểm tra Kafka `openerp.events` tiêu thụ đúng 2 nhánh oneof.
3. Không commit/push; giữworking tree để review diff.

## 5. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-14 | Gói B TASK-645: đóng D1/D2/D3 sang gRPC/Kafka typed; grep REST data = 0; 8 test backend PASS trên PG/Redis thật; ghi 5 rủi ro/blocker receiver. | `sdlc-developer` theo work order; baseline `931df4fd` |
