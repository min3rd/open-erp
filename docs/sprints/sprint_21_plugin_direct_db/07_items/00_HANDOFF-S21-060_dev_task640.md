# HANDOFF-S21-060 — TASK-640 Developer bàn giao (một proto cross-plugin canonical)

| Trường | Giá trị |
| :--- | :--- |
| ID / item | HANDOFF-S21-060 / `TASK-640` 0.1 (High) |
| Trạng thái | **In Review / Testing** — code xong, chờ QA + PM gate. Không `Done`/`Fixed`/`Resolved`. |
| Baseline | HEAD `931df4fd` + working tree reopen 2026-12-14 (có thay đổi đồng thời của TASK-631/632/633/643, REFACTOR-10). Đọc `git status` trước; không commit/push. |
| Input | TASK-640 0.1; ADR-S21-004 1.2 §4.4; DES-API 1.7 §20.1; REFACTOR-10 handoff (HANDOFF-S21-044 1.0) blocker #1; TASK-631 handoff (HANDOFF-S21-045 1.0) gap B1; AGENTS #24; `agent_developer.md` §35 |
| Owner / reviewer | `sdlc-developer` / `sdlc-qa` + `sdlc-pm` |

## 1. Baseline & môi trường

- Maven 3.9.12 / JDK 21.0.12.1. Hạ tầng thật: `openerp-postgres-primary` (healthy), `openerp-redis` (healthy), `openerp-kafka`, `openerp-minio`. Không H2, không mock DB, không `.spec.ts`.
- Không có root aggregator `pom.xml`: lệnh chạy bằng `mvn -f src/backend/pom.xml …` và `mvn -f src/plugin-gateway/pom.xml …` thay vì `-pl` từ root.
- Artifact `com.vn9melody.openerp.plugins:plugin-sdk:1.0.0` có sẵn trong m2, chứa 358 class `openerp.crossplugin.v1` / 12 `*ServiceGrpc.java` (sinh từ proto canonical REFACTOR-10). Không sửa SDK/SPI/plugin.

## 2. Thay đổi đã làm

- **Xóa 2 proto trùng:** `src/backend/src/main/proto/plugin_data.proto`, `src/plugin-gateway/src/main/proto/plugin_data.proto`. Chỉ còn **một** proto canonical `plugins/sdk/src/main/proto/cross_plugin_v1.proto` (`openerp.crossplugin.v1`).
- **Dependency:** thêm `plugin-sdk:1.0.0` vào `src/backend/pom.xml` (giữ nguyên dòng `plugin-persistence-spi` do TASK-643 thêm) và `src/plugin-gateway/pom.xml`. Adapter giờ bind vào stub sinh thật từ artifact, không phải stub transport-agnostic.
- **Backend gRPC (đều `@GrpcService extends *ImplBase`):**
  - `PluginDataGrpcService extends PluginHealthServiceGrpc.PluginHealthServiceImplBase` — chỉ giữ `Ping` canonical; bỏ mặt dữ liệu descriptor `Execute`/batch.
  - `CrossPluginCommandGrpcAdapter extends CrossPluginCommandServiceGrpc.CrossPluginCommandServiceImplBase` — override `Enqueue`/`GetStatus`, ánh xạ message typed vào logic typed cũ; thêm `CrossPluginOpsGrpcService extends CrossPluginOpsServiceGrpc.CrossPluginOpsServiceImplBase` cho `Replay`. Identity (tenant/plugin/trace/idempotency/actor) lấy từ metadata đã xác thực (service token/mTLS) qua `PluginServiceIdentityResolver` + `PluginDataMetadataInterceptor`, không từ body.
  - `PluginDataGatewayClient` (consumer cũ ngoài scope danh sách, bắt buộc đổi để compile): giờ probe `PluginHealthService.Ping` qua stub canonical.
- **Gateway:** `PluginDataGatewayGrpcService extends PluginHealthServiceGrpc.PluginHealthServiceImplBase`, resolve identity từ token/mTLS; bỏ executor descriptor.
- **Test counterpart:** `PluginProtoContractSyncTest` thành guard "đúng 1 proto" (đếm 12 service, không string-id/batch); `PluginDataGatewayTest` bỏ 2 test `Execute`; `PluginDataProtocolRetiredSwitchTest`/`PluginDataProtocolRetirementTest` bỏ test gRPC descriptor, giữ negative REST 404; `PluginDataGatewayProxyTest`/`GatewayStubResource` chuyển sang ping canonical; gateway `PluginDataGatewayGrpcTest` chuyển sang ping canonical + token; xóa `PluginDataGatewayCompatibilityTest` (wire-compat của proto đã xóa). Thêm qualifier `@GrpcService` tại 3 điểm `@Inject` adapter (bean giờ mang qualifier đó).

**File đã đổi (có tính cả file ngoài danh sách scope nhưng là consumer/test bắt buộc để compile — đã ghi rõ để PM đối soát):** 2 proto (xóa), `src/backend/pom.xml`, `PluginDataGrpcService.java`, `PluginDataGatewayClient.java`, `CrossPluginCommandGrpcAdapter.java`, `CrossPluginOpsGrpcService.java` (mới), 5 test backend data/gateway, `CrossPluginCommandGrpcAdapterTest.java` + `CrossPluginGrpcDualModeGuardTest.java` (chỉ thêm qualifier), `src/plugin-gateway/pom.xml`, `PluginDataGatewayGrpcService.java`, `PluginDataGatewayGrpcTest.java`, `PluginDataGatewayCompatibilityTest.java` (xóa), `src/plugin-gateway/src/test/resources/application.properties`.

## 3. Kiểm chứng (lệnh thật / kết quả thật)

| # | Lệnh | Môi trường | Kết quả |
| :-- | :--- | :--- | :--- |
| 1 | `mvn -f src/backend/pom.xml -DskipTests clean compile` | JDK 21 / Maven 3.9.12 | **PASS** exit 0 |
| 2 | `mvn -f src/plugin-gateway/pom.xml -DskipTests clean compile` | như trên | **PASS** exit 0 |
| 3 | `mvn -f src/backend/pom.xml -DskipTests test-compile` | như trên | **PASS** exit 0 |
| 4 | `mvn -f src/plugin-gateway/pom.xml -DskipTests test-compile` | như trên | **PASS** exit 0 |
| 5 | `mvn -f src/plugin-gateway/pom.xml clean test -Dtest=PluginDataGatewayGrpcTest` | PG/Redis thật | **PASS** exit 0 — `tests=3 errors=0 failures=0` (surefire XML). Test gRPC listener dùng chung HTTP server (`use-separate-server=false`) vì 9001 bị MinIO chiếm trong local dev; production giữ 9091. |
| 6 | `mvn -f src/backend/pom.xml clean test -Dtest=PluginProtoContractSyncTest,PluginDataGatewayTest,PluginDataGatewayProxyTest,PluginDataProtocolRetiredSwitchTest#canonicalPingWorks,CrossPluginCommandGrpcAdapterTest,CrossPluginGrpcDualModeGuardTest` | PG 16 + Redis 7 + Kafka thật | **PASS** exit 0 — **22 test, 0 failures / 0 errors** (2+1+16+1+1+1). |

**Grep evidence** (loại trừ `target/`): `find src/backend/src/main/proto src/plugin-gateway/src/main/proto -type f` = **0**; canonical = **1**; `grep -rnE --include=*.java --include=*.proto --include=*.xml "plugin_data\.proto|Execute\(query_id\)|ExecuteBatch" src/backend src/plugin-gateway` = **0**; `grep -rn "plugin\.data\.v1" src/backend/src src/plugin-gateway/src` = **0**. 4 class gRPC đều `extends *ImplBase` (xem mục 2).

## 4. Blocker / rủi ro / phần chưa chạy

1. **Một literal `ExecuteBatch` còn lại** ở comment dòng 1 của migration Flyway **immutable** `src/backend/src/main/resources/db/migration/V5.1.0__plugin_data_idempotency.sql` (ngoài write scope). Không sửa: đổi comment làm đổi checksum (đã apply, checksum `-751947588`) → Flyway validate fail. Grep code (`.java/.proto/.xml`) = 0; grep toàn source (kể cả `.sql`) = 1 (đây). PM/QA quyết nếu muốn đưa migration mới để dọn comment.
2. **2 adapter TASK-631 vẫn transport-agnostic** (`core/context/ScopeProjectionGrpcAdapter`, `modules/iam/grpc/IdentityQueryGrpcAdapter`) — ngoài write scope item này (chỉ `modules/eventhub/grpc/**` được giao wire). Chưa có `@GrpcService extends *ImplBase` cho `ScopeProjectionService`/`EmployeeQueryService`/`TenantAdminQueryService`. Cần item riêng; không tự mở rộng scope.
3. **Negative REST 404/410 tests chưa Pass trong tree hiện tại** (pre-existing / môi trường, không phải do item này): `RemovedRestDataEndpointsTest` (14/21), `PluginDataProtocolRetiredSwitchTest.proxyRouteRemoved`, `PluginDataProtocolRetirementTest` (2) trả **405** thay vì 404/410. Probe độc lập: `POST /this/path/does/not/exist` cũng trả 405 (`{"code":"METHOD_NOT_ALLOWED",...}` từ `WebApplicationExceptionMapper`), tức hành vi áp dụng cho mọi POST không khớp route, không riêng path bị xóa — và test `PlatformCatalogRouteTest` vẫn PASS. Không sửa filter/route ngoài scope; chuyển PM/QA đối soát baseline. Không suy diễn thành Pass.
4. **Chưa chạy:** full `mvn verify` toàn module; E2E Kafka/idempotency end-to-end của luồng mới; load 1→N; QA E2E + ảnh trong `TR-S21-001`. Các gate này **Not Run**.
5. **Test config gateway đổi port** (test resource) để tránh xung đột MinIO 9001; production config không đổi. `CrossPluginOpsGrpcService` map `OpsReplayOutcome` → `ReplayAck.code` (enum name, UPPER_SNAKE_CASE); QA đối chiếu i18n nếu cần.

## 5. Việc tiếp theo cho QA / PM

- QA: chạy lại 2 lệnh mục 5/6, chụp surefire XML; lặp grep mục 3; test mTLS/identity trên 4 service canonical; xác nhận `RemovedRestDataEndpointsTest` sau khi PM xử lý blocker #3; cập nhật **một** `TR-S21-001` canonical (tăng version, không tạo TR mới).
- PM: đối soát blocker #1/#2/#3, quyết item wire 2 adapter còn lại; giữ item `TASK-640` ở In Review/Testing (PM cập nhật trạng thái/index, dev không đụng). Không mở DoD khi còn High/Blocked.
- Không commit/push; diff nằm ở working tree để review.

## 6. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-14 | Dev bàn giao TASK-640: xóa 2 proto trùng, thêm plugin-sdk vào 2 pom, 4 gRPC service `@GrpcService extends *ImplBase`, consumer/test chuyển `openerp.crossplugin.v1`, grep code = 0, build + gateway gRPC + 22 backend test PASS; ghi 5 blocker | `sdlc-developer` theo work order TASK-640; baseline `931df4fd`; Self-reviewed |
