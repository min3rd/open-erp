# Inventory mã nguồn phục vụ mở lại Sprint 21 (2026-12-14)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | EVID-REOPEN-001 / Evidence (read-only inventory) / Sprint 21 |
| Trạng thái / phiên bản / cập nhật | Recorded 0.1 / 2026-12-14 |
| Owner / reviewer | PM (agent `Explore` chạy read-only) / PM đối soát |
| Nguồn | Quét source tree `src/backend`, `plugins`, `src/plugin-gateway`, `docker`, `deployments`, docs Sprint 21; baseline working tree sạch tại `931df4fd` |
| Mục đích | Cung cấp số liệu đếm được cho AC-S21-18 (zero-REST), AC-S21-19 (entity/repository), AC-S21-20 (scale-out) và cho work order Architect/Developer |

> Đây là **điểm xuất phát (baseline trước sửa)**, không phải kết quả sau rework. Mọi số liệu phải được QA xác minh lại trong `TR-S21-001` sau khi Developer bàn giao. Không dùng file này để tuyên bố AC đạt.

## 1. Cross-plugin REST — 24 data-plane call-site (cần đưa về 0)

**Inbound JAX-RS (13):**
- Core entity-write proxy `POST /api/v1/internal/entity-write/{pluginId}` — `src/backend/.../eventhub/resource/InternalEntityWriteProxyResource.java:36,64,104`
- `InternalCrossPluginWriteResource` — request `:43,90`; status `:120`; applied `:136`; failed `:157`
- `PlatformCrossPluginWriteReplayResource` `/api/v1/platform/cross-plugin-writes/{eventId}/replay` — `:35,62`
- `EmployeeLegacyEntityWriteResource` `/api/v1/employee/internal/entity-write` — `:38,46`
- `CatalogLegacyEntityWriteResource` `/api/v1/catalog/internal/entity-write` — `:38,46`
- employee/catalog `InternalEntityWriteResource` `/api/v1/{plugin}/internal-entity-write` — `:27,35`
- `InternalWorkflowProxyResource` (create/read/act — 3 endpoint) — `:29,67,78,89,121`
- `InternalEmployeeGovernanceResource` offboarding-check — `:27,47`
- `InternalTenantAdminsResource` — `:22,37`

**Outbound HTTP (11):**
- `EntityWriteProxyClient` (form→Core) — `plugins/form/.../service/EntityWriteProxyClient.java:30,52,62`
- `FormEntityWriteClient` — `plugins/form/.../service/FormEntityWriteClient.java:36,103,183`
- `PluginRuntimeGatewayService.forwardLegacyEntityWrite` / dispatch / forward — `:285,302`, `:233,252`, `:322`
- `CrossPluginWriteTargetDispatcher.java:72`
- `EmployeeGovernanceClient.java:58,65`
- `WorkflowApprovalClient.java:60,70,94,105,115` (4 call)
- `PluginRuntimeGatewayResource.java:50,146`

**Liên quan:** `PluginInternalCommandPaths.java:25,93`; `PluginDataProtocolRetirement.java:26,52`; `application.properties:26`.

**Bổ sung theo `REV-S21-003` 1.1 F-01 (PM quét read-only toàn tree 2026-12-14 — danh mục đầy đủ để Architect sửa một lần):** Các resource/outbound còn lại mang hoặc có thể mang business data giữa Core↔plugin/plugin↔plugin chưa chắc nằm trong map/deletion/allowlist:

Core outbound `HttpClient` mang data (ngoài 11 baseline): `PluginFanoutService` (`:65,82,97,116,151-162`) POST/GET `/internal/system-catalog/{snapshot,sync,tenant-sync}` → receiver `SystemCatalogSyncResource` `/internal/system-catalog/{snapshot,sync,tenant-sync}`; trigger `PlatformPluginAdminResource /catalog/fanout` + `/catalog/tenants/{tenantId}/sync`. `PluginRuntimeGatewayService`, `PluginTenantBootstrapService`, `PluginCredentialService` (HTTP internal), `PublicDocumentVerifyResource` (HTTP trong verify).

Core inbound internal data: `ScopeProjectionResource` `/api/v1/internal/department-closure/{tenantId}`, `/scope-projections/{tenantId}/rebuild|/{tenantId}/{userId}`; `SupportSessionResource` `/api/v1/internal/support/sessions`; `InternalPluginTenantsResource` `/api/v1/internal/tenants` (reviewer F-01); `AttendanceIngestResource` `/api/v1/attendance-ingest/{deviceCode}`.

Plugin inbound internal data (ngoài baseline): `attendance/AttendanceInternalResource` `/events`; `employee/EmployeeInternalResource` `/internal-events`; `employee/EmployeeResource /internal/documents/{id}/scan-result`, `/internal/tenant/bootstrap`; `workflow/WorkflowInternalResource` `/events`,`/instances`,`/instances/{id}`,`/sla-scan`,`/tasks/{id}/actions`,`/tenant/bootstrap`; `workflow/WorkflowEventReceiverResource` `/internal-events`; `form/FormInternalResource` `/`,`/tenant/bootstrap`; `document-template/InternalVerifyResource` `/verify/{token}`; `catalog/SystemCatalogSyncResource` ở trên. Bootstrap canonical ใน 9 plugin `/internal/plugins/<plugin>/tenant/bootstrap` (employee/form/workflow/organization/catalog/...) — cần xác nhận control-plane hay data. Outbound plugin: `employee/WorkflowApprovalClient`, `EmployeeGovernanceClient`, `OnboardingNotificationClient` (PII), `form/FormEntityWriteClient`, `EntityWriteProxyClient`, `sdk/PluginEventPublisher` (PII), 4 plugin-DB control client. Tài liệu dịch vụ ngoài (MinIO/Vault/OCI/Captcha) là HTTP tới hạ tầng, **không** phải cross-plugin data — phải ghi rõ để không tính nhầm vào AC-S21-18.

Mỗi path trên phải: map sang gRPC typed/Kafka (kèm message/rpc) HOẶC nằm trong allowlist control-plane **có tên + chứng minh không business payload**; nếu không → AC-S21-18 `grep=0` Fail. Đây là nguồn F-01 ở cả 1.0 và 1.1; Architect sửa theo `HANDOFF-S21-043`.

**Bổ sung theo `REV-S21-003` 1.0 F-01 (PM xác minh read-only 2026-12-14):** ngoài 24 call-site baseline còn các resource REST nội bộ mang data/command chưa nằm trong deletion list/allowlist của ADR-004 1.0 — `src/backend`: `ScopeProjectionResource` `/api/v1/internal` (:28), `SupportSessionResource` `/api/v1/internal/support/sessions` (:31), `InternalPluginTenantsResource` `/api/v1/internal/tenants` (:24), `InternalWorkflowProxyResource` `/api/v1/internal/workflow` (:29), `InternalNotificationResource` :32, 4 plugin-DB resource :44–70; `plugins`: `AttendanceInternalResource` :15, `FormInternalResource` :18, `EmployeeInternalResource` `/api/v1/employee/internal-events` :21, `WorkflowEventReceiverResource` :21, `WorkflowInternalResource` `/api/v1/workflow/internal` :36, `InternalVerifyResource` `/api/v1/doctpl/internal` :21. Mỗi cái phải được map sang gRPC/Kafka hoặc chứng minh control-plane thuần túy trong allowlist có tên; nếu không, AC-S21-18 `grep=0` Fail. Đây là nguồn của finding F-01, Architect đang sửa theo `HANDOFF-S21-042`.

**Control-command HTTP (không tính vào 24, phải liệt kê/duyệt riêng theo O-R21-03):** onboarding-invite (`OnboardingNotificationClient`/`InternalNotificationResource`), `/api/v1/internal/plugin-events` (`PluginEventPublisher`/`InternalPluginEventResource`/`PluginEventHubService`), plugin-DB control plane 4 client (`HttpPluginDbCredentialProvider`, `PluginDbBackupClient`, `PluginDbHealthReporter`, `PluginDbRestoreClient`).

## 2. String-based data access (cần đưa về 0 theo AC-S21-19)

- **9 manifest** `plugins/*/plugin.json`: **351** descriptor `"operation"`, **80** khai báo `"table"`, **25** block `"columns"`; tất cả `"read_replica": "CONTROLLED"` tại `:11`.
- **20 file main** dùng `PluginSqlQuery`; **87** factory SQL string: 7 `*SqlBuilder.java` (Attendance 10, Catalog 15, DocumentTemplate 7, Employee 7, Form 4, Office 5, Workflow 4) + `NotificationService` (10) + `OrganizationService` (25).
- SDK string API: `PluginSqlQuery.java:23-90`, `PluginDataAccess.java:12-31`, `PluginDbClient.java:59-150`, `PluginDbSession.java:62-78`, `DirectPluginDataAccess`, `GatewayPluginDataAccess`, `ShadowPluginDataAccess`, `PluginDataAccessRouter`, `PluginDataClient`, `PageResult.java`; `queryPage` 8 lần.
- Compiler/executor nhân đôi: backend `PluginQueryCompiler.java` (840 dòng)/`PluginQueryDescriptor.java` (228)/`PluginDataExecutor.java` (610) so với gateway `PluginQueryCompiler.java:23,32`, `GatewayDataExecutor.java:50`, `GatewayDescriptorRegistry.java:48,91,124`, `PluginManifest.java:23`.
- Raw SQL Core: **284** lần `prepareStatement/createNativeQuery` trong backend main; `ReadQueryExecutor.java:90` dùng `PreparedStatement(sql)`.
- ResponseKey map cho data: `core/enums/ResponseKey.java`, `*ResponseKey.java` (platform/plugin/sdk/catalog/office).

## 3. Entity/Repository hiện có (để mở rộng, không viết lại từ đầu)

- Backend: **33 `@Entity`** + 1 `@MappedSuperclass` (`TenantBaseEntity.java:23`); **14 repository class** Panache-style.
- **Plugin: 0 `@Entity`/`@PanacheEntity`** — đây là khoảng trống cần lấp cho AC-S21-19.
- Multi-tenancy Hibernate đã có: `HibernateTenantResolver.java:18`, `HibernateTenantConnectionResolver.java:24`, `TenantJpaContext.java:33` (static `ThreadLocal<UUID>`), `TenantDatabaseRoutingService.java:128`; config `%dedicated-jpa.quarkus.hibernate-orm.multitenant=DATABASE` (`application.properties:49-50`). Không có `persistence.xml`.

## 4. Primary/replica & read-after-write (đã có, cần siết fail-closed)

- Core: `ReadWriteRoutingService.java:20-94` (flag :35, L1 WriteTracker :49/96, L2 Redis `ryw:` :62/86, strong header :52); `WriteTracker.java:9`; `ReadQueryExecutor.java:34,52,78,101`. Config `quarkus.datasource.read.*` `:253-258`, `read.enabled=false`, RYW TTL 2s, lag 5s `:263-265`.
- SDK: `PluginDbConnectionManager.java:60-95,324` (primary trong cửa sổ RYW); `PluginDbClient.java:58,222`; `PluginDataSettings.java:22,83`.
- Infra: `04-create-replication-role.sql`, `05-replication-hba.sh`, `docker/postgres/replica-entrypoint.sh`, pgbouncer.ini:8, K8s pgbouncer configmap:14.

## 5. gRPC/Kafka tái dùng được

- 3 proto giống nhau `plugin_data.proto:11` — `PluginDataService` (Ping/Execute/ExecuteBatch) trong sdk/backend/gateway.
- Server `PluginDataGrpcService.java:33`, `PluginDataGatewayGrpcService.java:37`; mTLS `PluginMtlsInterceptor.java:46/48`; port 9090 `application.properties:6-7`.
- Client `PluginDataGatewayClient.java:86,135`; `PluginDataGatewayTransport.java:221,283`; 51 file plugin main dùng `PluginDataClient`.
- Kafka: `OutboxPublisher.java:62,125,178`, `OutboxRelayService.java:22,79`, `CrossPluginWriteKafkaConsumerJob.java:45,59,76,183`, `CrossPluginWriteConsumerService.java:38,191`, `CrossPluginWriteService.java:83,292`, `CrossPluginWriteAckTimeoutService.java:250`. Topic `openerp.events`/`.dlq` `:291,302`; consumer group `openerp-cross-plugin-write-core` `:336`.
- Idempotency inbox SQL: catalog `V1.1.1`/`V1.1.2`; employee `V1.2.1`/`V1.2.2`.

## 6. Scale-out — bằng chứng kiến trúc + điểm cần xử lý (AC-S21-20)

**Ủng hộ scale-out:** service stateless `@ApplicationScoped`/`@RequestScoped`; pool per `(tenant,plugin)` `PluginDbConnectionManager.java:28-32,49-51`; Kafka consumer-group `:336`; gRPC gateway stateless; K8s backend/gateway/pgbouncer replicas = 2 (`backend-deployment.yaml:8`, `pgbouncer-deployment.yaml:8`, `plugin-gateway/deployment.yaml:6`).

**Điểm cần chứng minh request-scoped hoặc loại bỏ (static/in-memory):** `TenantJpaContext.java:35` static `ThreadLocal<UUID>`; `DedicatedTenantDatasourceFactory.java:60` `ConcurrentHashMap<UUID,CachedPool>`; `TenantDatabaseRegistryReader.java:65` route cache; `TenantCacheIndex.java:14-22`; `CrossPluginWriteHandlerRegistry.java:22-45`; `PluginDescriptorRegistry.java:34`; plugin-local `KioskSecurityService.java:33-37` (failed attempts/lockout/session), `OrgDirectoryService.java:24,37,59` (org cache TTL 60s).

**Chưa có:** load/scale test (không có k6/JMeter/Gatling trong phạm vi). QA phải tạo phép thử tải 1→N replica với số liệu throughput/latency/error.

## 7. Hạ tầng kiểm thử

- Backend test **137** file, plugin **72**, gateway **2**; 10 `*DualModePostgresIntegrationTest.java`; helper DB thật `TestDbCleanup.java`, `S21gTestDatabase.java`, `PlatformTestSupport.java`, `SdkTestDatabase.java`; ~40 file test phụ thuộc Redis; Kafka/gRPC tests `CrossPluginWriteKafkaTest`, `OutboxKafkaProductionTest`, `OutboxKafkaRelayTest`, `PluginDataGatewayGrpcTest`.
- Browser `e2e/playwright.config.ts:32-77`, 8 file trong `e2e/tests/`.
- Docs: 357 file Sprint 21; developer guide `plugin_db_direct_access_guide.md:133,250`; deployment `plugin_db_direct_access_deployment_guide.md:734`.

## 8. Câu trả lời tạm của PM cho "auto scale nổi không?" (chờ QA chốt)

> Đây là **đọc kiến trúc tạm**, không phải verdict AC-S21-20. Verdict cuối (`CÓ`/`KHÔNG`) chỉ được ghi trong `TR-S21-001` sau khi QA chạy load test 1→N trên hạ tầng thật.

- **Có nền tảng để scale out:** service stateless; pool theo `(tenant,plugin)` có giới hạn; Kafka consumer-group + partition; K8s đã để replicas = 2 cho backend/gateway/pgbouncer; gRPC gateway stateless.
- **Chưa đủ bằng chứng để nói "CÓ":** (a) không có load/scale test nào trong repo; (b) còn trạng thái in-memory/process-local cần chứng minh là request-scoped hoặc chuyển sang Redis/DB: `TenantJpaContext` static `ThreadLocal<UUID>`, `KioskSecurityService` (attempt/lockout/session), `OrgDirectoryService` org cache, `DedicatedTenantDatasourceFactory` pool map, `TenantCacheIndex`; (c) yêu cầu "0 REST data call-site trong lúc scale" chưa được đo.
- **Kết luận tạm:** "**Có khả năng scale-out về mặt kiến trúc, nhưng CHƯA chứng minh được bằng phép thử tải**". Rework lần này phải (1) xử lý/chứng minh state in-memory, (2) thêm load test tăng replica 1→N có số liệu throughput/latency/error, (3) xác minh 0 cross-tenant leak + 0 REST data trong lúc scale. Nếu QA không chạy được load test, AC-S21-20 ghi `Blocked/Not Run`, KHÔNG tự chuyển thành PASS.

## Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-14 | Ghi nhận khoảng trống source trước rework để làm baseline AC-S21-18/19/20 | Agent `Explore` (read-only) theo work order PM; PM đối soát |
