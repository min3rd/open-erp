# TASK-646 — Production gRPC receivers cho doc-template verify + in-app-notification onboarding

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-646 / Task / Sprint 21 (mở lại 2026-12-14) |
| Trạng thái / phiên bản / severity | **Done 1.0 / High (QA TR-S21-001 3.0 PASS sign-off 2026-12-15; PM DoD REV-S21-002 5.0 CLOSED)** — production gRPC receivers document-template verify + in-app-notification onboarding; HANDOFF-S21-066; B1/B2 Closed (6/6 test); AC-S21-13 Pass |
| Owner / reviewer | `sdlc-developer` / `sdlc-qa` + `sdlc-pm` |
| Đầu vào | `TR-S21-001` 2.0 §6.0 blocker B1/B2; `HANDOFF-S21-064` blocker #1/#2; `cross_plugin_v1.proto` (canonical, service/rpc đã có), `TASK-643` (POM Panache config đã thêm), AGENTS.md #24 |
| depends_on / blocks | `TASK-643/640/645` / blocks DoD (0 Critical/High), runtime end-to-end |

## Mục tiêu / AC
Đóng 2 blocker **High** làm runtime không có receiver production (QA TR 2.0 B1/B2):
- **B1 (doc-template):** `PublicDocumentVerifyResource` giờ gọi gRPC `DocumentVerifyService.Verify`, nhưng plugin `document-template` thiếu `quarkus-grpc` dependency + `@GrpcService extends DocumentVerifyServiceImplBase`. Thêm implementation chạy thật (không in-process test server), nhận metadata từ token/mTLS, trả response theo proto canonical.
- **B2 (in-app-notification):** `InternalNotificationResource` giờ gọi gRPC `NotificationCommandService.NotifyOnboarding`, nhưng plugin `in-app-notification` thiếu receiver. Thêm `@GrpcService extends NotificationCommandServiceImplBase` implementation (hoặc Kafka consumer nếu ADR map X10 dùng Kafka — đối chiếu ADR §4.2.2, chọn đúng).

## Write scope (chỉ)
`plugins/document-template/pom.xml` + `plugins/document-template/src/main/java/.../doctpl/grpc/**` (+ test), `plugins/in-app-notification/pom.xml` + `plugins/in-app-notification/src/main/java/.../notification/grpc/**` (+ test). **KHÔNG** sửa proto (service/rpc đã có trong `cross_plugin_v1.proto`), backend, sdk, SPI, docs thiết kế, rules, TR, other items. Nếu rpc/message thiếu trong proto → báo blocker, KHÔNG tự thêm REST dự phòng.

## Output / kiểm chứng
Receiver `@GrpcService` compile + chạy thật; integration test verify + onboarding qua gRPC端-to-end trên PG/Redis/Kafka thật (random port); grep REST data call-site = 0; handoff `00_HANDOFF-S21-066_dev_grpc_receivers.md`; NO H2/.spec.ts/commit/push.

## Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-14 | PM tạo item từ QA TR 2.0 blocker B1/B2 (High) | Chỉ thị 2026-12-14; TR 2.0 §6.0; HANDOFF-064 |
