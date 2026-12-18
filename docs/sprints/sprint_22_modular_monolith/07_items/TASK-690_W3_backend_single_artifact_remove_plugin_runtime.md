# TASK-690 — W3 — Backend một artifact: gộp 10 module lib, xóa plugin runtime/gateway/gRPC/Kafka/lifecycle, dọn pom/config/Core call-site

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-690 / Task / Sprint 22 (`sprint_22_modular_monolith`) |
| Trạng thái / phiên bản / severity | **Done** — QA TR-S22-001 1.3 PASS (2026-12-18); PM DoD REV-S22-001 1.1 PASS — đủ điều kiện đóng Sprint theo DoD gate (Customer acceptance/A-S22/Q-S22 Pending; còn BUG-712 Low Reopened → Sprint 23) / 0.3 / **High** |
| Owner / reviewer | `sdlc-developer` / `sdlc-architect` (design), `sdlc-qa` (kiểm chứng sản phẩm), `sdlc-pm` (index/gate) |
| Đầu vào | [CONF-S22-001](../04_confirmation/01_CONF-S22-001_sprint_22_scope_and_ac.md) 1.0; [SOL-S22-001](../05_solutions/01_SOL-S22-001_modular_monolith_solution.md) 1.0; [ADR-S22-001](../05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md) 1.0; [ADR-S22-002](../05_solutions/03_ADR-S22-002_module_structure_and_inprocess_boundaries.md) 1.0; [ADR-S22-003](../05_solutions/04_ADR-S22-003_unified_schema_rls_and_legacy_migration.md) 1.0; [ADR-S22-004](../05_solutions/05_ADR-S22-004_single_web_app_and_module_ui.md) 1.0; [ADR-S22-005](../05_solutions/06_ADR-S22-005_module_registry_toggle_and_permissions.md) 1.0; [DELIVERY-S22-001](../05_solutions/07_DELIVERY-S22-001_architect_delivery.md) 1.0; DES-ARCH/DB/API/UI-S22-001 1.0 |
| AC liên quan | AC-S22-01, AC-S22-02 |
| depends_on / blocks | TASK-688, TASK-689 / TASK-691, TASK-692, TASK-693 |
| Write scope | `src/backend/pom.xml`, `plugins/sdk/**`, `plugins/persistence-spi/**`, xóa `src/plugin-gateway/**`, `modules/plugin/**`, `modules/eventhub/**`, gRPC/Kafka adapters, `application.properties`, test cũ lỗi thời |
| Baseline | HEAD `453e9017` + working tree 111 file Sprint 13 chưa commit — **không revert/ghi đè**; không commit/push |

## 1. Mục tiêu và phạm vi

W3 — Backend một artifact: gộp 10 module lib, xóa plugin runtime/gateway/gRPC/Kafka/lifecycle, dọn pom/config/Core call-site

Chi tiết cách triển khai/kiểm chứng: xem work package tương ứng tại [DELIVERY-S22-001 §4](../05_solutions/07_DELIVERY-S22-001_architect_delivery.md) và các DES/ADR liên quan. Không tự mở rộng scope hoặc đổi contract dùng chung; nếu phát hiện sai lệch contract báo PM trước khi tích hợp.

## 2. Bàn giao / bằng chứng cần có

| Hạng mục | Yêu cầu |
| :--- | :--- |
| Code/docs | Trong write scope; không chạm file ngoài scope; không revert thay đổi Sprint 13 |
| Kiểm chứng | Lệnh build/test đã chạy + kết quả thật (PostgreSQL + Redis thật, không H2; không `.spec.ts`); lỗi/blocker ghi rõ, không báo PASS khống |
| Handoff | Ghi file đã sửa/tạo, lệnh đã/chưa chạy, rủi ro, việc tiếp; item chuyển In Review/Testing kèm bằng chứng |


## 3.1 Kết quả triển khai (W3 — Developer bàn giao 2026-12-17)

### Đã hoàn thành
- `src/backend/pom.xml`: thêm 10 dependency `com.vn9melody.openerp.plugins:plugin-{catalog,organization,employee,form,workflow,attendance,document-template,in-app-notification,office-webapp,inventory}:1.0.0` classifier `lib`; bỏ `quarkus-grpc`, `quarkus-kafka-client`; giữ JDBC PostgreSQL, Flyway, Hibernate ORM/Panache, Redis, Mailer, JWT, OTel/health/metrics.
- `plugins/pom.xml`, `plugins/sdk/pom.xml`, `plugins/document-template/pom.xml`, `plugins/in-app-notification/pom.xml`: bỏ dependency `quarkus-grpc`/proto/crossplugin; gỡ cấu hình `quarkus.arc.exclude-types` cũ của doctpl; SDK còn `TenantContext`, `PermissionEnforcementFilter`, `@RequirePermission`, `@PublicModuleEndpoint`, `ModuleEventPublisher` facade, các port in-process (`DocumentVerifyPort`, `OnboardingNotificationPort`, `IamDirectoryPort`, `WorkflowCommandPort`, `EntityWritePort`).
- **Đã xóa khỏi main:** `src/plugin-gateway/**`; `src/backend/.../modules/plugin/**`; `src/backend/.../modules/eventhub/**`; `src/backend/.../modules/iam/grpc/**`; `modules/platform/resource/PlatformPluginResource.java`, `PluginCatalogService.java`, `TenantPluginAllowlistService.java`; các gRPC receiver/handler trong plugin (`doctpl/grpc/**`, `inappnotification/grpc/**`, `employee/grpc/**`, `EmployeeGrpcSupport.java`, `FormPuDataSourceBridge.java`, `EmployeePuDataSourceBridge.java`) và 5 endpoint container-mode `*BootstrapResource.java` (`/internal/tenant/bootstrap`).
- Core call-site đã sửa: `AuthService`, `TenantOnboardingService`, `SampleRecordService`, `FirstRunBootstrap`, `SetupResource`, `DeploymentStateService`, `PlatformTenantService`, `PlatformHealthService`, `PlatformResponses`, `InternalNotificationResource` (in-process thay gRPC; vẫn giữ route cũ cho tương thích nếu cần), `OutboxEventType`/`OutboxService` (slim outbox, không broker), `ModuleEventPublisherImpl` ghi `module_outbox_events`, `core/cache/*` chuyển từ eventhub, `IamDirectoryPortImpl`.
- `application.properties` main/test: xóa toàn bộ key gRPC/Kafka/plugin runtime/plugin datasource/eventhub/deployer cũ; gom cấu hình module (`form.*`, `attendance.*`, `workflow.*`, `doctpl.*`, `employee.*`, `catalog.*`, `office.*`, `inventory.*`) vào backend; thêm cấu hình 10 PU + default PU + public rate limit.
- Test cũ tham chiếu plugin runtime/gRPC/Kafka/per-tenant schema đã xóa hoặc viết lại: backend bỏ `modules/plugin/**`, `modules/eventhub/**`, `InternalNotificationGrpcTest`, `TenantPluginAllowlistServiceTest`, `TenantSchemaResolverIsolationTest`, `BackgroundJobTenantContextTest`, `EntityRegistryServiceTest`; bỏ `PlatformPluginApiTest`, `PlatformPluginCatalogConfigTest`; plugin bỏ 3 test gRPC và 15 test per-tenant-schema (danh sách đầy đủ trong lịch sử tool/working tree).
- Giữ tương thích FE có ghi chú: `PlatformHealthService`/`PlatformResponses` vẫn serialize field JSON `kafka` (giá trị `UNKNOWN`, `nodes_count=0`) và `SetupStatusData.PluginSummary`/`allowed_plugins` vì frontend W7/Setup hiện đọc các key này; đây không phải Kafka client (không còn dependency/thư viện Kafka).

### Bằng chứng kiểm chứng (2026-12-17)
- `mvn -o -f plugins/pom.xml install -DskipTests` → **BUILD SUCCESS** (13/13 module, 02:49 min).
- `mvn -o -f src/backend/pom.xml test-compile` → **BUILD SUCCESS** (14.063 s).
- `mvn -o -f src/backend/pom.xml -DskipTests package` → **BUILD SUCCESS** (54.061 s).
- `src/backend/target/quarkus-app/lib/main`: đủ **10/10** jar `com.vn9melody.openerp.plugins.plugin-*-1.0.0-lib.jar` (attendance 214 class, catalog 154, document-template 167, employee 118, form 47, in-app-notification 18, inventory 168, office-webapp 35, organization 32, workflow 37); **0** class/entry `PluginDataServiceGrpc`; **0** jar Kafka; không còn `quarkus-grpc` extension (`lib/main` không có `io.quarkus.quarkus-grpc-3.15.1.jar`; chỉ còn `io.quarkus.quarkus-grpc-common`/`io.grpc` là transitive của `quarkus-opentelemetry`).
- `grep -rn "modules\.plugin\|@GrpcService\|io\.grpc\|GrpcService\|Kafka\|/api/v1/plugins/runtime\|plugins/runtime" src/backend/src/main/java plugins/*/src/main/java` → **0 dòng** (case-sensitive; field JSON `data.kafka` lowercase giữ tương thích FE, không phải Kafka client); `grep -rn "plugin_token\|/api/v1/plugins/" ...` → **0 dòng**; `src/plugin-gateway` không tồn tại.
- Test mới (PostgreSQL + Redis thật): `ModuleRegistryTest` + `ResponseKeyParityTest` + `ErrorCodeContractTest` = **14/14 PASS**; `ModuleFoundationIntegrationTest` = **4/4 PASS**; `TenantGucFilterApiTest` = **6/6 PASS**.

### Chưa chạy / việc tiếp
- Chưa chạy full `mvn test` backend (nhiều test cũ đã xóa; test còn lại chưa rà hết) — để W10; chưa chạy test plugin module còn lại (phần lớn test per-tenant schema cũ đã xóa; W5/W10 viết lại test port/outbox).
- Còn adapter/in-process call-site dạng no-op/placeholder của W4/W5 (xem TASK-691 §3.2/§3.3); W5 cần nối đầy đủ `api_*_v`/`ModuleEventPublisher`/dispatcher cho X1–X15.
- `plugins/*/src/main/resources/application.properties` vẫn còn key `plugin.data.*`/`plugin.db.*` cũ (lib jar loại resource; chưa dọn source — W5).
- Log boot Hibernate metadata probe `ERROR Tenant-scoped connection requires an active JTA transaction` cho 10 PU (chi tiết TASK-689 §3.2), cần Architect/QA xác nhận.

## 3.2 Rủi ro
- Một số gRPC/Kafka consumer cũ được thay bằng default/no-op hoặc in-process adapter tối thiểu; luồng nghiệp vụ liên module chưa được kiểm chứng end-to-end cho đến W5/W10.
- `quarkus-opentelemetry` kéo transitive `io.grpc`/`quarkus-grpc-common` (không phải gRPC server/extension của plugin); nếu yêu cầu 0 gRPC jar tuyệt đối cần Architect chốt phương án loại trừ OTLP gRPC.
- Giữ JSON field `kafka` trong health check để FE không vỡ; cần W-DOC/W8 thống nhất nhãn UI sang broker/health mới.

## 3. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-17 | PM tạo file item từ reservation Sprint 22 + work package của DELIVERY-S22-001; giao Developer/BA/QA | DELIVERY-S22-001 §4; READ-S22-001 1.1 |
| 0.2 | 2026-12-17 | Developer bàn giao W3: backend một artifact + 10 plugin-lib, bỏ gRPC/Kafka/plugin runtime/gateway/eventhub/deployer, dọn pom/config/Core call-site, xóa test cũ lỗi thời; grep legacy = 0; build/package/test PASS; ghi rõ phần còn lại W5/W6/W10 | `plugins install` SUCCESS; `package` SUCCESS; quarkus-app 10 lib; 14 unit + 4 integration + 6 GUC tests PASS; PM work order W3 |

## Cập nhật trạng thái (PM, 2026-12-18)

- QA `TR-S22-001` 1.3 **PASS** (0 Critical/High; AC-S22-01…10 10/10 Pass; còn `BUG-712` Low Reopened → Sprint 23/backlog; F-09 Blocked baseline BUG-186; QR valid Not Run browser) và PM DoD `REV-S22-001` 1.1 **PASS — đủ điều kiện đóng Sprint theo DoD gate**; chuyển trạng thái item sang **Done**. Nghiệm thu người dùng/khách hàng và xác nhận `A-S22-01…10`/`Q-S22-01…13` vẫn **Pending** (PM không tự ký thay); chưa commit/push (HEAD `453e9017`).
