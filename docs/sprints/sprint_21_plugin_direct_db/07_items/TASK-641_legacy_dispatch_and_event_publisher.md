# TASK-641 — Xóa legacy dispatch + chuyển PluginEventPublisher sang Kafka

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-641 / Task / Sprint 21 (mở lại 2026-12-14) |
| Trạng thái / phiên bản / severity | **Done 1.0 / High (QA TR-S21-001 3.0 PASS sign-off 2026-12-15; PM DoD REV-S21-002 5.0 CLOSED)** — xoá legacy dispatch + PluginEventPublisher sang Kafka; HANDOFF-S21-061; AC-S21-13 Pass |
| Owner / reviewer | `sdlc-developer` / `sdlc-qa` + `sdlc-pm` |
| Đầu vào | `TASK-631` handoff 1.0 gaps #3/#4; `ADR-S21-004` 1.2 §4.2/§4.3; `DES-API` 1.7 §20.2/§20.3; `CONF-S21-001` 1.4 AC-S21-13/18; `REV-S21-003` 1.2 |
| depends_on / blocks | `REFACTOR-10`, `TASK-631` / blocks `TASK-639`, QA AC-S21-18 |

## Mục tiêu / AC
Đóng 2 gap còn lại sau TASK-631 để AC-S21-18 (zero REST data) trọn vẹn:
1. `forwardInternalCommand` + `CrossPluginWriteTargetDispatcher` legacy dispatch trong `PluginRuntimeGatewayService` / eventhub — path REST data còn lại theo handoff TASK-631; chuyển sang gRPC typed/Kafka hoặc chứng minh control-plane (thực tế đây là dispatch data → phải convert).
2. `PluginEventPublisher` trong `plugins/sdk` vẫn gọi `/api/v1/internal/plugin-events` HTTP đã bị xóa — chuyển sang Kafka/outbox (`EventDeliveryEnvelope`, topic `openerp.events`) theo F-01 map; mọi payload mang PII đi qua event có idempotency.

## Write scope (chỉ)
`src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/service/PluginRuntimeGatewayService.java`, `src/backend/src/main/java/com/vn9melody/openerp/modules/eventhub/crossplugin/CrossPluginWriteTargetDispatcher.java` + test; `plugins/sdk/src/main/java/com/vn9melody/openerp/plugin/sdk/event/**` + test. KHÔNG sửa modules/plugin/data (TASK-631 xong), plugin tranche, proto (TASK-640), docs, rules, other items.

## Output
0 REST data call-site trong 2 nhóm trên; event publisher dùng Kafka; test PASS; grep evidence.

## Kiểm chứng
Targeted test trên PostgreSQL/Redis/Kafka thật; grep `forwardInternalCommand|/api/v1/internal/plugin-events|HttpClient` trong write scope = 0 (ghi count); cấm H2, cấm `.spec.ts`; handoff `00_HANDOFF-S21-04x`.

## Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-14 | PM tạo item từ gap handoff TASK-631 | Chỉ thị 2026-12-14; TASK-631 handoff; ADR-S21-004 1.2 |
