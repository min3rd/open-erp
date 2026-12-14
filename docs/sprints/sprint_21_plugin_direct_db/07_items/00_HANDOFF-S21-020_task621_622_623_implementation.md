# HANDOFF-S21-020 — Triển khai TASK-622/621/623 (Core command plane + form/target)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | HANDOFF-S21-020 / Developer work order / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Trạng thái / phiên bản / cập nhật | **Ready — PM giao Developer** / 1.0 / 2026-12-09 |
| Baseline | `develop` `86198b68` + working tree Sprint 21; CONF-S21-001 **1.2** (residual atomicity đã duyệt); DES-ARCH 0.9 §16; DES-DB 0.9; DES-API 1.2 §3.2–3.4; TASK-621 0.3; TASK-622/623 0.1; BUG-326 Resolved |
| Nguồn quyết định | Người dùng duyệt residual `response-first + enqueue idempotent + status/read-repair` qua phiên chính 2026-12-09; điều phối viên chuyển tiếp; PM ghi nguồn, không tự ký thay |
| Write scope | **Package A (Core):** `src/backend/.../eventhub/crossplugin/**`, `.../eventhub/resource/**`, `src/backend/src/main/resources/db/migration/V11.0.4__cross_plugin_write_settlement.sql`, test `src/backend/src/test/.../eventhub/**`, item `TASK-622`; **Package B (plugin):** `plugins/form/**`, `plugins/employee/**`, `plugins/catalog/**`, manifest/query/migration liên quan, test plugin, item `TASK-621`/`TASK-623` |
| Không thuộc scope | Sửa TR/ADR/DES/CONF/rules; TASK-611 runtime (HANDOFF-S21-021); commit/push |

## 1. Mục tiêu

Triển khai theo DES-ARCH 0.9 §16 và DES-API 1.2 §3.2–3.4, **không tuyên bố atomic tuyệt đối**:

1. **TASK-622 — Core companion:**
   - `POST /api/v1/internal/cross-plugin-writes/status` cho producer đọc settlement theo `idempotency_key`, chỉ event tenant/plugin JWT.
   - Target dispatch: in-process `CrossPluginWriteTargetHandler`; SaaS `POST /api/v1/{targetPlugin}/internal-entity-write` qua `PluginRuntimeGatewayService.forward` + service token Core mint; không plugin→plugin REST.
   - Settlement unique partial index `event_outbox(aggregate_id)` cho applied/failed; duplicate 409/no-op; `event_version=1.0`.
   - `CrossPluginWriteAckTimeoutJob` quét request quá TTL, failed `CROSS_PLUGIN_WRITE_ACK_TIMEOUT`, một settlement; chạy platform context + relay role.
   - Migration `V11.0.4` fail-fast nếu duplicate cũ.
2. **TASK-621 — form producer:**
   - `FORM_ENTITY_WRITE_MODE=OUTBOX|PROXY`; OUTBOX gọi internal command bằng `PLUGIN_SERVICE` JWT từ `TenantContext.serviceToken()`, `idempotency_key=form:<response_id>`, response `entity_write_status=PENDING`, commit-first rồi enqueue; enqueue lỗi → retry/status read-repair, không mất im lặng.
   - Bỏ phụ thuộc `EntityWriteProxyClient` ở mode OUTBOX; migration form `V1.1.0__form_entity_write_async.sql` (PENDING + event_id + index + query update); status refresh.
   - PROXY giữ rollback, `entity-write-proxy-retired=false`.
3. **TASK-623 — target applier employee/catalog:**
   - Endpoint nội bộ `POST /api/v1/{targetPlugin}/internal-entity-write` + inbox `plg_<plugin>_cross_plugin_inbox` (`event_id` PK, unique tenant+idempotency).
   - Validate entity thuộc plugin, tenant từ service token, ghi entity + inbox trong một transaction, trả `2xx+aggregate_id`/4xx/5xx; duplicate no-op; không đọc/ghi schema plugin khác.
4. Test PostgreSQL/Redis/Kafka thật theo T21-01…12 (happy, duplicate, tenant A/B, target validation/5xx/timeout/không handler, proxy rollback, PII/log, status, SaaS applier, DLQ); không H2/mock/`.spec.ts`.

## 2. Kiểm chứng và bàn giao

- Chạy Maven tuần tự, kiểm tra không còn process Maven/Java khác trước mỗi lần; không chạy song song trên cùng `src/backend/target`/DB test.
- Log thật vào `logs/sprint21-dev/` và copy evidence quan trọng vào `docs/sprints/sprint_21_plugin_direct_db/08_testing/evidence/logs/`.
- Cập nhật `TASK-621` 0.4/In Progress hoặc hơn, `TASK-622`, `TASK-623` (file riêng; trạng thái In Review, không Done/QA Pass).
- Nếu gặp wall thật (thiếu quyền/secret/không build), ghi log chẩn đoán chính xác, giữ Blocked, không hạ AC.
- Không commit/push.

## 3. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-09 | PM mở work order sau quyết định residual; giao triển khai TASK-622/621/623 theo DES-ARCH 0.9/API 1.2/DB 0.9; test T21-01…12; không hạ AC | Quyết định điều phối viên chuyển tiếp 2026-12-09; CONF 1.2; TASK-621 0.3; DES-ARCH 0.9; DES-API 1.2; DES-DB 0.9 |
