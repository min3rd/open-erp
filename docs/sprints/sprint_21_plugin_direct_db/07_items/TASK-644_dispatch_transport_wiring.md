# TASK-644 — Wire DispatchTransport bean cho SaaS dispatch (gRPC, không REST)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-644 / Task / Sprint 21 (mở lại 2026-12-14) |
| Trạng thái / phiên bản / severity | **Done 1.0 / High (QA TR-S21-001 3.0 PASS sign-off 2026-12-15; PM DoD REV-S21-002 5.0 CLOSED)** — wire DispatchTransport → gRPC Dispatch; HANDOFF-S21-062/066; AC-S21-13 Pass |
| Owner / reviewer | `sdlc-developer` / `sdlc-qa` + `sdlc-pm` |
| Đầu vào | `TASK-641` handoff blocker #2; PM integration test log `/tmp/pm_saas_dispatch_test.log` (FAIL `businessRejectionIsTerminal:128`); `cross_plugin_v1.proto` (canonical), `TASK-640` gRPC stubs, `ADR-S21-004` 1.4 §4.2, AGENTS.md #24 |
| depends_on / blocks | `TASK-640`, `TASK-641` / blocks backend test PASS, QA, DoD |

## Mục tiêu / AC
`CrossPluginWriteTargetDispatcher` (TASK-641) dùng hợp đồng typed `DispatchTransport/DispatchCommand/DispatchAck` nhưng **chưa có bean hiện thực** → mọi dispatch fail-closed `CROSS_PLUGIN_WRITE_TARGET_UNAVAILABLE` → DLQ, test `CrossPluginWriteSaasDispatchTest.businessRejectionIsTerminal` FAIL. Cung cấp implementation:
- Định nghĩa rpc `Dispatch` trong `plugins/sdk/src/main/proto/cross_plugin_v1.proto` (nếu chưa có) trong service cross-plugin command, message typed (tenant/target/event/idempotency từ request đã xác thực).
- Tạo `@ApplicationScoped` bean implement `DispatchTransport` dùng gRPC stub (`PluginCrossPluginCommandService` / adapter của TASK-640), **không** REST HttpClient.
- Giữ phân loại applied/duplicate/retryable/unavailable/failed; metric `mode=grpc`; A1 M-12 B (ack-timeout 1800s, không tự FAILED→OK); fail-closed nếu gRPC不可用.
- Không tái lập REST entity-write/proxy; không đổi contract DB/API/UI khác (nếu đổi proto, ghi rõ — proto là data contract nội bộ, không phải REST API).

## Write scope (chỉ)
`plugins/sdk/src/main/proto/cross_plugin_v1.proto` (thêm rpc Dispatch nếu thiếu), `src/backend/src/main/java/.../modules/eventhub/grpc/**` (bean DispatchTransport), `src/backend/src/main/java/.../modules/eventhub/crossplugin/CrossPluginWriteTargetDispatcher.java` (wire), test `CrossPluginWriteSaasDispatchTest` + transport test. KHÔNG sửa plugin tranche, docs thiết kế, rules, other items.

## Output / kiểm chứng
Bean `DispatchTransport` đăng ký CDI; `mvn -f src/backend/pom.xml test -Dtest=CrossPluginWriteSaasDispatchTest -Dquarkus.grpc.server.test-port=0` **5/5 PASS** (không còn TARGET_UNAVAILABLE ngoài kịch bản cố tình); grep REST data call-site = 0; xử lý duplicate/idempotent giữ nguyên; cấm H2/.spec.ts; handoff `00_HANDOFF-S21-062_dev_task644.md`.

## Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-14 | PM tạo item từ gap tích hợp TASK-641/640 | Chỉ thị 2026-12-14; PM integration log |
