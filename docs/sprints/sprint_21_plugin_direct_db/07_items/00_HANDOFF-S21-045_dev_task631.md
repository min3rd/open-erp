# HANDOFF-S21-045 — TASK-631 Developer bàn giao (Core: xóa REST data, thay gRPC/Kafka)

| Trường | Giá trị |
| :--- | :--- |
| ID / item | HANDOFF-S21-045 / `TASK-631` 0.1 (High) |
| Trạng thái | **In Review / Testing** — code xong, chờ QA + PM gate. Không `Done`/`Fixed`/`Resolved`. |
| Baseline | HEAD `931df4fd` + uncommitted docs reopen 2026-12-14. Working tree có thay đổi đồng thời của TASK-632/633 (`core/datasource`, `core/tenancy`, `core/registry`, read-write tests) và REFACTOR-10 (`plugins/sdk/src/main/proto/**`); tôi **không** đụng các file đó. |
| Owner / reviewer | `sdlc-developer` / `sdlc-qa` + `sdlc-pm` |
| Input | `CONF-S21-001` 1.4 (AC-S21-13/18); `ADR-S21-004` 1.2 §4.2/§4.3/§5.2/§5.3 (V-S21-81/83); `DES-API-S21-001` 1.7 §20.1/§20.2/§20.3; `DES-ARCH-S21-001` 0.15 §19.1; `REV-S21-003` 1.2; `EVID-REOPEN-001` 0.1; AGENTS #24; `agent_developer.md` §35 |
| Write scope | đúng scope item: `modules/{eventhub,plugin,iam}/**`, `core/context/**`, test tương ứng, `application.properties` (config flags). Không sửa plugin/sdk/docs thiết kế/rules/`core/tenancy`. |

## 1. Thay đổi đã làm

**Xóa resource REST data-plane trong scope (9 file, không còn `@Path` data):**

| File (xóa) | Path cũ |
| :--- | :--- |
| `modules/eventhub/resource/InternalEntityWriteProxyResource.java` | `/api/v1/internal/entity-write[/\{pluginId\}]` |
| `modules/eventhub/resource/InternalCrossPluginWriteResource.java` | request/status/applied/failed |
| `modules/eventhub/crossplugin/PlatformCrossPluginWriteReplayResource.java` | `/api/v1/platform/cross-plugin-writes/.../replay` |
| `modules/eventhub/resource/InternalWorkflowProxyResource.java` | `/api/v1/internal/workflow/**` (data) |
| `modules/eventhub/resource/InternalPluginTenantsResource.java` | `/api/v1/internal/tenants` |
| `modules/eventhub/resource/InternalPluginEventResource.java` | `/api/v1/internal/plugin-events` |
| `core/context/ScopeProjectionResource.java` | scope-projections / department-closure |
| `modules/iam/resource/InternalEmployeeGovernanceResource.java` | offboarding-check |
| `modules/iam/resource/InternalTenantAdminsResource.java` | `/api/v1/internal/tenant-admins` |

**Thay thế:**

- `modules/plugin/service/PluginFanoutService.java`: bỏ toàn bộ `java.net.http.HttpClient`, fanout token, 3 path system-catalog; publish 5 sự kiện typed qua `OutboxService` trên `openerp.events` — `CatalogSnapshotRequested/Published/Applied`, `CatalogTenantSyncRequested/Applied`. Payload là record typed; idempotency `(tenant_id, code)` / `catalog-snapshot-requested:<systemTenant>`; inbox đích `plg_catalog_catalog_sync_inbox` khóa `(event_id, tenant_id)` thuộc plugin catalog (ngoài scope). Thêm 5 giá trị vào `modules/eventhub/outbox/OutboxEventType.java`.
- `modules/plugin/resource/PlatformPluginAdminResource.java`: xóa 2 trigger `POST /catalog/fanout`, `POST /catalog/tenants/{tenantId}/sync` + inject/import fanout.
- `modules/plugin/service/PluginRuntimeGatewayService.java`: xóa `forwardLegacyEntityWrite` (outbound REST S-30). Giữ nguyên A5 `forward()` reverse-proxy browser→UI và `forwardInternalCommand` (xem blocker B4).
- Adapter gRPC typed, transport-agnostic, ủy quyền service Core hiện có, metadata tenant/plugin/trace/idempotency **chỉ từ caller đã xác thực** (không tin body/header):
  - `modules/eventhub/grpc/CrossPluginCommandGrpcAdapter.java` — Enqueue/GetStatus/Replay (không có settlement write; applied/failed vẫn Kafka, không tự `FAILED -> OK`).
  - `core/context/ScopeProjectionGrpcAdapter.java` — Upsert/Delete/ReplaceClosure/Rebuild.
  - `modules/iam/grpc/IdentityQueryGrpcAdapter.java` — OffboardingCheck/List/ListActiveTenants.
  - `modules/eventhub/grpc/PluginEventKafkaAdapter.java` — X11: publish `PluginBusinessEvent` typed qua outbox `openerp.events` (thay endpoint HTTP nhận event đã xóa), idempotent theo `event_delivery_id`.
- `application.properties`: thêm `openerp.crossplugin.grpc-data-plane-enabled` (mặc định `true`); tắt → fail-closed `CROSS_PLUGIN_GRPC_UNAVAILABLE`, **không** bật lại REST proxy. Giữ nguyên `openerp.plugin.db.direct-enabled=false` (dual-mode), `ack-timeout=1800s`, outbox topic `openerp.events`.

**Test:** xóa 5 file test của endpoint đã xóa (`CrossPluginWriteInternalResourceTest`, `CrossPluginWriteStatusApiTest`, `CrossPluginWriteOpsReplayTest`, `InternalEmployeeGovernanceResourceTest`, `PluginRuntimeGatewayLegacyEntityWriteTest`) — business logic vẫn có service test khác (`CrossPluginWriteSettlementTest`, `CrossPluginWriteOutboxTest`, `CrossPluginWriteAckTimeoutTest`, `CrossPluginWriteKafkaTest`...). Cập nhật 3 test còn sống thành kỳ vọng 404/410. Thêm `RemovedRestDataEndpointsTest` (21 case negative), `CrossPluginCommandGrpcAdapterTest` (idempotency + status trên outbox thật), `CrossPluginGrpcDualModeGuardTest` (rollback fail-closed).

## 2. Lệnh đã chạy & kết quả thật

| Lệnh (cwd `src/backend`) | Môi trường | Kết quả |
| :--- | :--- | :--- |
| `mvn -q -DskipTests compile` | JDK 21.0.12, Maven 3.9.12 | **PASS** (exit 0) |
| `mvn -q -DskipTests test-compile` | cùng | **PASS** (exit 0); lần đầu fail transient `javax.annotation.Generated` do REFACTOR-10 regenerate proto đồng thời, chạy lại PASS |
| `mvn -q test -Dtest=RemovedRestDataEndpointsTest,CrossPluginCommandGrpcAdapterTest,CrossPluginGrpcDualModeGuardTest,PluginDataProtocolRetiredSwitchTest,PluginDataProtocolRetirementTest,PlatformCatalogRouteTest` | PostgreSQL 16 + Redis 7 thật (`docker ps`: primary healthy, redis healthy); Kafka profile đã start | **PASS** exit 0 — 34 test, 0 errors/0 failures: 21 + 2 + 1 + 3 + 3 + 4 (surefire XML). Re-run sau các edit cuối: kết quả ở mục 5. |

Không H2, không mock DB, không `.spec.ts`, không commit/push. Log có `QuarkusBindException: Port(s) already bound: 9001` từ phiên test đồng thời của agent khác — **không** làm fail test (gRPC server không cần cho các test này); ghi nhận để QA chạy đơn lẻ khi chốt.

## 3. Grep evidence — `src/backend/src/main/java`

Baseline → sau (path literals):

| Pattern | Trước | Sau |
| :--- | :---: | :---: |
| `internal/entity-write` | 12 | 5 |
| `internal/cross-plugin-writes` | 1 | **0** |
| `platform/cross-plugin-writes` | 1 | **0** |
| `internal/workflow` | 1 | **0** |
| `internal/tenants` | 1 | **0** |
| `scope-projections` | 3 | **0** |
| `department-closure` | 1 | **0** |
| `system-catalog` | 5 | 2 |
| `internal/plugin-events` | 1 | **0** |
| `internal/employees` | 1 | **0** |
| `internal/tenant-admins` | 1 | **0** |
| `X-Plugin-Fanout-Token` | 8 | **0** |
| `catalog/fanout`, `catalog/tenants/` | — | **0 / 0** |

- `@Path` khớp deletion-list: **0**. Class resource đã xóa: **0**.
- 5 dòng `internal/entity-write` còn lại là **comment/denylist bảo mật** trong `PluginInternalCommandPaths` (A5 chặn path nội bộ) + 1 comment lịch sử trong `PluginRuntimeGatewayService` — **không phải call-site REST**. 2 dòng `system-catalog`: 1 ở `PlatformRoleRequiredFilter` (`system-catalogue`, không phải path) + 1 comment mô tả đã xóa.
- QA phải grep cả `@Path` lẫn path-string call-site (`HttpClient`/`baseUrl(path)`) theo V-S21-81/83 và ghi chênh lệch đúng baseline PM.

## 4. Blocker / rủi ro / phần chưa làm (không tự nhận Pass)

1. **B1 — Proto/wiring gRPC transport (High):** `cross_plugin_v1.proto` do REFACTOR-10 vừa landing tại `plugins/sdk/src/main/proto/`; backend **không có dependency `plugin-sdk`** trong `src/backend/pom.xml` (pom nằm ngoài write scope của tôi) nên class sinh không có trên classpath backend. Adapter hiện là stub typed, transport-agnostic, **chưa là `@GrpcService extends *ImplBase`**. Cần PM giao cập nhật pom + wiring interceptor (`PluginMtlsInterceptor`/`PluginServiceIdentityResolver`) rồi chuyển adapter sang generated messages. Không tự tạo lại proto (đúng chỉ thị).
2. **B2 — Out of scope plugin:** `SystemCatalogSyncResource` (`plugins/catalog`) và inbox `plg_catalog_catalog_sync_inbox` + consumer catalog thuộc tranche plugin (TASK-634…636) — chưa xóa/chưa tạo ở đây. `grep /internal/system-catalog/** = 0` mới đạt khi plugin owner xong.
3. **B3 — Adapter chưa phủ hết:** Workflow/Notification/DocumentVerify chưa có adapter Core (workflow/notification/doctpl là plugin-owned; cần generated client + service ở phía plugin). Chưa đưa A9 vào scope (REV 1.2 xác nhận ngoài cross-plugin; convert nếu PM/QA đưa vào).
4. **B4 — Outbound dispatch còn lại:** `PluginRuntimeGatewayService.forwardInternalCommand` + `CrossPluginWriteTargetDispatcher` vẫn là HTTP Core→plugin cho applier legacy (không nằm trong deletion list được giao). Cần item riêng để chuyển gRPC (`PluginCrossPluginCommandService.Dispatch`) nếu QA đưa vào AC-S21-18.
5. **B5 — Chưa chạy:** full `mvn verify` toàn module; integration test Kafka/ack-timeout/idempotency end-to-end của luồng mới; load/scale 1→N; QA E2E/ảnh nghiệm thu trong `TR-S21-001`. Các gate đó **Not Run**, không suy diễn thành Pass.
6. **B6 — SDK caller cũ (High):** `plugins/sdk/.../event/PluginEventPublisher.java` vẫn có HTTP call-site tới endpoint plugin-events đã xóa; cần REFACTOR-10/tranche plugin chuyển sang gRPC/Kafka gọi `PluginEventKafkaAdapter`. Tương tự `SystemCatalogSyncResource` ở B2. Trước đó plugin event publish bị gián đoạn — QA phải đánh dấu Blocked, không tự coi là Pass.

## 5. Re-run sau edit cuối (bổ sung)

Sau khi xóa `forwardLegacyEntityWrite` + test của nó, dọn comment path literals và thêm `PluginEventKafkaAdapter` + enum `PLUGIN_BUSINESS_EVENT`:

- `mvn -q -DskipTests test-compile` → **PASS (exit 0)** (chạy sau cùng, bao gồm cả file mới).
- Re-run `mvn -q test -Dtest=...` (task `b2iy47dgv`, hoàn tất exit 0) → surefire XML mới cùng nhịp: 21 + 2 + 1 + 3 + 3 + 4 = **34 test, 0 errors / 0 failures**. Lưu ý: lần re-run này biên dịch trước khi `PluginEventKafkaAdapter` được thêm; file đó chỉ được kiểm chứng bằng `test-compile` cuối, chưa có test riêng — QA phải thêm test publish idempotent khi chốt (xem B6). Không đánh Pass cho phần chưa test.

## 6. Việc tiếp theo cho QA / PM

- QA: chạy lại 6 test ở mục 2 sau cùng, chụp surefire XML; grep `@Path` + path-string toàn tree theo V-S21-81/83 (kể cả plugin catalog sau khi TASK-634…636 xong); xác nhận negative 404/410, idempotency, dual-mode rollback fail-closed, Kafka A1 (ack-timeout 1800s, không auto FAILED→OK); cập nhật **một** `TR-S21-001` canonical.
- PM: gate B1 (xin Architect/item pom+proto wiring), B2/B3/B4 (phân công plugin + workflow/notification adapters), O-R21-05; không mở DoD khi còn High/Blocked.
- Không commit/push; giữ diff working tree để review.

## Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-14 | Dev bàn giao TASK-631: xóa 9 REST data resource + 2 trigger + legacy forward; Kafka outbox catalog; 3 gRPC adapter stub; negative/dual-mode/idempotency tests; grep counts; blocker proto/pom wiring & plugin scope. | `sdlc-developer` theo work order TASK-631; baseline `931df4fd` |
