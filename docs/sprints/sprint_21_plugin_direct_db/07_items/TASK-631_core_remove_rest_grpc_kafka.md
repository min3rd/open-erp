# TASK-631 — Core: xóa REST data call-site, thay bằng gRPC/Kafka

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-631 / Task / Sprint 21 (mở lại 2026-12-14) |
| Trạng thái / phiên bản / severity | **Done 1.0 / High (QA TR-S21-001 3.0 PASS sign-off 2026-12-15; PM DoD REV-S21-002 5.0 CLOSED)** — xoá REST data endpoint Core thay gRPC/Kafka; HANDOFF-S21-045/064/066/075; grep REST data 0, retired 410/404 30/30; AC-S21-13/18 Pass |
| Owner / reviewer | `sdlc-developer` / `sdlc-qa` + `sdlc-pm` |
| Đầu vào | `CONF-S21-001` 1.4 (AC-S21-13/18); `ADR-S21-004` 1.2 §4.2/§4.3/§5.2/§5.3; `DES-API` 1.7 §20.2/§20.3; `DES-ARCH` 0.15 §19.1; `REV-S21-003` 1.2; `EVID-REOPEN-001` 0.1 |
| depends_on / blocks | `REFACTOR-10` (proto), Design ready PASS / blocks `TASK-639`, QA AC-S21-18 |

## Mục tiêu / AC
Xóa toàn bộ REST data call-site của Core theo deletion list: `InternalEntityWriteProxyResource` (`/api/v1/internal/entity-write` + `/{pluginId}`), `InternalCrossPluginWriteResource` (request/status/applied/failed), `PlatformCrossPluginWriteReplayResource`, `InternalWorkflowProxyResource`, `InternalPluginTenantsResource`, `ScopeProjectionResource` data paths, `SupportSessionResource`, `PluginFanoutService` GET/POST `/internal/system-catalog/*` + `SystemCatalogSyncResource` + 2 trigger platform. Thay bằng gRPC typed rpc (canonical proto) hoặc Kafka/outbox (`catalog` snapshot/sync events, topic `openerp.events`, inbox `(event_id,tenant_id)`). Giữ allowlist control-plane có tên (A1–A9) chỉ khi payload không mang business data; A9 (device ingest/public edge/scan-result) convert theo fallback nếu reviewer/QA gọi vào scope. Không hạ AC-S21-13 (dual-mode flag gRPC, Kafka A1 B, regression SAAS/SINGLE_COMPANY).

## Write scope (chỉ)
`src/backend/src/main/java/com/vn9melody/openerp/modules/{eventhub,plugin,iam,core/context}/**`, `src/backend/src/test/java/...` tương ứng; KHÔNG sửa plugin, sdk, docs thiết kế/rules.

## Output
0 REST data resource/call-site trong write scope; gRPC service + Kafka producer/consumer theo proto/events; negative test 404/410; handoff kèm grep evidence.

## Kiểm chứng
`mvn -pl src/backend clean verify` (hoặc targeted) PASS trên PostgreSQL 16 + Redis 7 + Kafka thật; grep `@Path` + path-string match deletion list = 0; test dual-mode rollback + idempotency; cấm H2, cấm `.spec.ts`.

## Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-14 | PM tạo item theo reservation | Chỉ thị 2026-12-14; ADR-S21-004 1.2 |
