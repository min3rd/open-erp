# HANDOFF-S21-026 — Cross-plugin dispatch security + catalog route remediation

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | HANDOFF-S21-026 / Developer work order / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Trạng thái / phiên bản / cập nhật | **Ready — PM giao Developer sau khi TASK-622/621/623 bàn giao** / 1.0 / 2026-12-09 |
| Baseline | `develop` `86198b68` + working tree Sprint 21; REV-S21-001 **1.5 FAIL**; DES-ARCH 0.10 §16; DES-API 1.3 §3.3; DES-DB 0.10 §10.5–10.8; BUG-327; TASK-625; TASK-622/621/623 In Review |
| Write scope | **Package A (Core):** `src/backend/.../eventhub/crossplugin/**`, `eventhub/resource/**`, `plugin/runtime/**` (gateway/in-process gate), `plugin/data/PluginManifest.java`, `PluginDescriptorRegistry.java`, `plugin/service/PluginAdminService.java`, token service liên quan, migration/test liên quan, `PluginCatalogFanoutResource` (BUG-327); **Package B (plugin):** `plugins/employee/**`, `plugins/catalog/**`, manifest `cross_plugin_writes[]`, test applier |
| Không thuộc scope | Sửa DESIGN/ADR/CONF/TR/item; TASK-625 migration named-query (chờ Architect chốt); commit/push |

## 1. Mục tiêu

1. **M-10 — dispatch-only:** chặn path `internal-entity-write` tại `PluginRuntimeGatewayResource`/`PluginInProcessGateFilter` trước auth/forward/asset shortcut, chuẩn hóa percent-decode/`..`/double-slash; chỉ Core `CrossPluginWriteTargetDispatcher` mint dispatch token `aud=plugin-dispatch`, `dispatch_scope=CROSS_PLUGIN_WRITE`, tenant/target/event/TTL ≤60s; target verify chữ ký/claim (S-33/S-35).
2. **M-11/S-34 — producer/field authorization:** parse manifest `cross_plugin_writes[]` (producer/entity/fields/version/purpose) trong `PluginManifest`/`PluginDescriptorRegistry`/`PluginAdminService`; không có block → deny; Core validate trước enqueue (403 `_PRODUCER_FORBIDDEN`/`_FIELD_FORBIDDEN`, audit DENY); target re-validate `producer` + từng field, **không silent-skip** field lạ; publish manifest employee/catalog.
3. **M-13:** duplicate settlement cùng loại 200 `_DUPLICATE`, khác loại 409 `_ALREADY_SETTLED`, race `23505` reload/map; test V-API-38.
4. **BUG-327 (High):** tách literal `PlatformCatalogFanoutResource` khỏi subtree `/{pluginKey}` để mode API/credential catalog match; giữ endpoint cũ; test HTTP catalog + employee.
5. **E2E T21-13/T21-14:** negative path spoof, producer/field deny, token audience/path, catalog mode rollout; trên PostgreSQL/Redis/Kafka thật, không H2/mock.
6. **S-30:** ghi rõ rollback E2E target legacy vẫn Blocked; QA T21-08 giữ Blocked; không tuyên bố Pass.

## 2. Kiểm chứng và bàn giao

- Chạy Maven tuần tự, không dùng chung target/DB/Kafka với process khác; log thật `docs/sprints/sprint_21_plugin_direct_db/08_testing/evidence/logs/`.
- Cập nhật TASK-622/623/611 (file riêng) trạng thái In Review + evidence; không Done/QA Pass.
- BUG-327 chỉ chuyển Resolved sau fix + test; TASK-625 không triển khai trong handoff này.
- Không commit/push.

## 3. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-09 | PM mở work order sau REV 1.5 FAIL + local V11 drill: đóng M-10/M-11/M-13/S-33/S-34/S-35 + BUG-327; giữ M-12 và TASK-625 ngoài scope | REV-S21-001 1.5; HANDOFF-S21-025; DES 0.10/0.10/1.3; BUG-327; TASK-625; HANDOFF-S21-021 |
