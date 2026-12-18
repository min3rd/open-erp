# TASK-689 — W2 — PU `pu-*` trên schema `public` + GUC/role, Entity Registry `module_key`, bỏ schema provisioning cũ

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-689 / Task / Sprint 22 (`sprint_22_modular_monolith`) |
| Trạng thái / phiên bản / severity | **Done** — QA TR-S22-001 1.3 PASS (2026-12-18); PM DoD REV-S22-001 1.1 PASS — đủ điều kiện đóng Sprint theo DoD gate (Customer acceptance/A-S22/Q-S22 Pending; còn BUG-712 Low Reopened → Sprint 23) / 0.3 / **High** |
| Owner / reviewer | `sdlc-developer` / `sdlc-architect` (design), `sdlc-qa` (kiểm chứng sản phẩm), `sdlc-pm` (index/gate) |
| Đầu vào | [CONF-S22-001](../04_confirmation/01_CONF-S22-001_sprint_22_scope_and_ac.md) 1.0; [SOL-S22-001](../05_solutions/01_SOL-S22-001_modular_monolith_solution.md) 1.0; [ADR-S22-001](../05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md) 1.0; [ADR-S22-002](../05_solutions/03_ADR-S22-002_module_structure_and_inprocess_boundaries.md) 1.0; [ADR-S22-003](../05_solutions/04_ADR-S22-003_unified_schema_rls_and_legacy_migration.md) 1.0; [ADR-S22-004](../05_solutions/05_ADR-S22-004_single_web_app_and_module_ui.md) 1.0; [ADR-S22-005](../05_solutions/06_ADR-S22-005_module_registry_toggle_and_permissions.md) 1.0; [DELIVERY-S22-001](../05_solutions/07_DELIVERY-S22-001_architect_delivery.md) 1.0; DES-ARCH/DB/API/UI-S22-001 1.0 |
| AC liên quan | AC-S22-03, AC-S22-01 |
| depends_on / blocks | TASK-688 / TASK-690, TASK-691, TASK-692 |
| Write scope | `src/backend/.../core/tenancy/**`, `plugins/persistence-spi/**`, `@RegisterEntity` 108 entity, `EntityRegistryService`, `application.properties` PU config, test registry/schema |
| Baseline | HEAD `453e9017` + working tree 111 file Sprint 13 chưa commit — **không revert/ghi đè**; không commit/push |

## 1. Mục tiêu và phạm vi

W2 — PU `pu-*` trên schema `public` + GUC/role, Entity Registry `module_key`, bỏ schema provisioning cũ

Chi tiết cách triển khai/kiểm chứng: xem work package tương ứng tại [DELIVERY-S22-001 §4](../05_solutions/07_DELIVERY-S22-001_architect_delivery.md) và các DES/ADR liên quan. Không tự mở rộng scope hoặc đổi contract dùng chung; nếu phát hiện sai lệch contract báo PM trước khi tích hợp.

## 2. Bàn giao / bằng chứng cần có

| Hạng mục | Yêu cầu |
| :--- | :--- |
| Code/docs | Trong write scope; không chạm file ngoài scope; không revert thay đổi Sprint 13 |
| Kiểm chứng | Lệnh build/test đã chạy + kết quả thật (PostgreSQL + Redis thật, không H2; không `.spec.ts`); lỗi/blocker ghi rõ, không báo PASS khống |
| Handoff | Ghi file đã sửa/tạo, lệnh đã/chưa chạy, rủi ro, việc tiếp; item chuyển In Review/Testing kèm bằng chứng |


## 3.1 Kết quả triển khai (W2 — Developer bàn giao 2026-12-17)

### Đã hoàn thành
- `plugins/persistence-spi`: `RegisterEntity` chuyển sang `moduleKey` + `schema = "public"` (giữ `table`, `fields`, `publicFields`, `relations`, `repositorySignature`); SPI `TenantSchemaResolver` validate tenantId + moduleKey rồi luôn trả `public`; `TenantSchemaConnectionProvider` chỉ lấy connection trong JTA tx đang active (`autoCommit=false`), set `app.current_tenant_id` + `app.tenant_id` bằng `set_config(..., true)` và `SET LOCAL ROLE openerp_app` khi role tồn tại; thiếu tenant/tx hoặc schema khác `public` bị từ chối fail-closed; xóa `SchemaValidatorBridge`.
- Cập nhật annotation `@RegisterEntity` cho 108 file entity module trong `plugins/*/src/main/java/**/entity/*.java` (thay `pluginId`/`schemaPattern` bằng `moduleKey`/`schema`); giữ nguyên 18 entity Core.
- `src/backend/src/main/java/com/vn9melody/openerp/core/registry/EntityRegistryService.java`: quét `@RegisterEntity`, upsert `sys_entity_registry` theo `(module_key, entity_name)` (unique index V12.0.0), ghi cả `plugin_id = module_key`, `storage_type`, `table_or_collection`, `schema_definition` (`fields`, `schema`, `schema_pattern`, `repository_signature`), `exported_relations`; `lookup` hỗ trợ `core.<Entity>`, `module:<key>.<Entity>`, alias `plugin:<key>.<Entity>`, plain name; bỏ `TenantSchemaRegistryValidator`.
- `core/registry/ApplicationIndexProducer.java`: gộp Jandex index của application + các dependency jar (`META-INF/jandex.idx`) để Entity Registry thấy đủ `@RegisterEntity` của 10 module lib.
- `core/tenancy/TenantSchemaResolver.java`: bản Core standalone (không extend SPI resolver để tránh ambiguous CDI) trả `public` sau validate; `TenantGucFilter`/`TenantGucTransaction` set GUC + `SET LOCAL ROLE openerp_app` trong request/JTA tx; xóa `TenantSchemaRegistryValidator`.
- `src/backend/src/main/resources/application.properties` + `src/test/resources/application.properties`: cấu hình 10 PU `quarkus.hibernate-orm."pu-<key>".datasource=<default>`, `multitenant=DATABASE`, `packages=com.vn9melody.openerp.plugins.<pkg>.entity`, `database.generation=none`, `dialect=org.hibernate.dialect.PostgreSQLDialect`; default PU `datasource=<default>` + `packages=com.vn9melody.openerp.core,com.vn9melody.openerp.modules`; đã bỏ datasource/schema plugin cũ. **Không sửa nội dung bất kỳ file `V12*.sql` nào** (13 file V12 vẫn là untracked từ W1, không có diff nội dung).
- Xóa code provisioning schema cũ: `modules/plugin/**` (gồm `TenantDatasourceService`, `PluginSchemaBootstrap`, `PluginMigrationExecutor`, `PluginDescriptorRegistry`...), `core/registry/TenantSchemaRegistryValidator`, `SchemaValidatorBridge`; xóa các test cũ per-tenant-schema.
- Thêm `src/backend/src/test/java/com/vn9melody/openerp/core/module/ModuleRegistryTest.java`, `ModuleFoundationIntegrationTest.java`; cập nhật `ErrorCodeContractTest`.

### Lệnh đã chạy và kết quả thật (PostgreSQL 16 + Redis thật, không H2/mock DB)
| Lệnh | Kết quả |
| :--- | :--- |
| `mvn -o -f plugins/pom.xml install -DskipTests` | **BUILD SUCCESS** — 13/13 module, 02:49 min (`/tmp/plugins-install.log`) |
| `mvn -o -f src/backend/pom.xml test-compile` | **BUILD SUCCESS** — 14.063 s (`/tmp/backend-test-compile.log`) |
| `mvn -o -f src/backend/pom.xml -DskipTests package` | **BUILD SUCCESS** — 54.061 s (`/tmp/backend-package.log`); `target/quarkus-app/lib/main` có đủ 10 `plugin-*-1.0.0-lib.jar` |
| `mvn -o -f src/backend/pom.xml test -Dtest=ModuleRegistryTest,ResponseKeyParityTest,ErrorCodeContractTest` | **PASS 14/14** (ModuleRegistry 5, ResponseKeyParity 2, ErrorCodeContract 7) |
| DB sạch `openerp_test_s22_w4` (tạo mới, Flyway chạy V1..V12): `mvn -o -f src/backend/pom.xml test -Dtest=ModuleFoundationIntegrationTest -Dquarkus.datasource.jdbc.url=jdbc:postgresql://localhost:5432/openerp_test_s22_w4` | **PASS 4/4** (lần chạy cuối trên code hiện tại 33.96 s): boot 10 PU; Entity Registry đủ entity module + schema `public`; 96 permission seed; audit/toggle/gate; public form session |
| `... -Dtest=TenantGucFilterApiTest -Dquarkus.datasource.jdbc.url=...openerp_test_s22_w4` | **PASS 6/6** (GUC + `openerp_app` + fail-closed thiếu tenant) |

- **Chưa chạy:** toàn bộ `mvn test` cũ (nhiều test đã xóa/viết lại ở W3, để W10 chạy đủ); test A/B RLS `tenant_modules` của W1 không chạy lại trong lượt này (W1 đã 30/30 PASS trước đó); test plugin cũ đã xóa.
- **Ghi nhận khi boot:** Hibernate in `ERROR` `Tenant-scoped connection requires an active JTA transaction` cho từng `pu-*` trong bước metadata probe khi tạo SessionFactory (Quarkus 3.15 đặt cứng `hibernate.boot.allow_jdbc_metadata_access=true`); app vẫn boot thành công, 10 PU và các test PASS. Cần Architect/QA quyết định chấp nhận log này hay xử lý ở W10.

## 3.2 Rủi ro / việc tiếp
- Boot log ERROR của Hibernate metadata probe (trên) — cần Architect xác nhận hoặc bổ sung cơ chế boot-probe không mở dữ liệu tenant.
- Mới verify sâu một truy vấn module (`pu-inventory` qua API); W5/W10 cần test repository từng module trên dữ liệu thật.
- Default PU + 10 PU làm thời gian khởi tạo test (~30–90 s tùy DB mới); chưa đo trên DB production-size.

## 3.3 Sai lệch thiết kế / điểm cần PM-Architect xác nhận
- Bổ sung `quarkus.hibernate-orm.datasource=<default>` + `quarkus.hibernate-orm.packages=com.vn9melody.openerp.core,com.vn9melody.openerp.modules` cho default PU: nếu thiếu, Quarkus 3.15 không tạo default `EntityManager` khi có 10 named PU (`Unsatisfied dependency EntityManager`).
- Bổ sung `dialect=org.hibernate.dialect.PostgreSQLDialect` cho 10 PU; đã thử `unsupported-properties."hibernate.boot.allow_jdbc_metadata_access"=false` nhưng Quarkus ghi đè (đã bỏ key này).
- `ApplicationIndexProducer` phải gộp dependency Jandex index vì annotation `@RegisterEntity` nằm trong 10 module lib jar; nếu chỉ đọc app index thì registry chỉ có 17 entity Core.
- Core `TenantSchemaResolver` giữ standalone thay vì extend SPI resolver để tránh 2 bean cùng kiểu cho module adapters.
- Bảng `public_surface_sessions` không có trong V12 (W1); W4-base dùng JWT stateless, không sửa V12 (chi tiết tại TASK-691 §3.3).
- **PM decision (2026-12-17):** D-S22-PM-01 chấp nhận JWT stateless; D-S22-PM-02 chấp nhận log Hibernate metadata probe ERROR (ghi known limitation/REV; QA xác nhận boot + `/q/health/ready`).

## 3. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-17 | PM tạo file item từ reservation Sprint 22 + work package của DELIVERY-S22-001; giao Developer/BA/QA | DELIVERY-S22-001 §4; READ-S22-001 1.1 |
| 0.2 | 2026-12-17 | Developer bàn giao W2: cập nhật 108 annotation `@RegisterEntity` (`moduleKey`/`schema=public`), SPI resolver/connection provider GUC+role fail-closed, Entity Registry upsert `module_key` + gộp Jandex index module jars, cấu hình 10 PU/default PU trên schema `public`, xóa provisioning schema cũ; build/package/test PASS; ghi nhận sai lệch & log boot Hibernate | `plugins install -DskipTests` SUCCESS; `test-compile` SUCCESS; `package` SUCCESS; 14 unit + 4 integration + 6 GUC tests PASS; PM work order W2 |

## Cập nhật trạng thái (PM, 2026-12-18)

- QA `TR-S22-001` 1.3 **PASS** (0 Critical/High; AC-S22-01…10 10/10 Pass; còn `BUG-712` Low Reopened → Sprint 23/backlog; F-09 Blocked baseline BUG-186; QR valid Not Run browser) và PM DoD `REV-S22-001` 1.1 **PASS — đủ điều kiện đóng Sprint theo DoD gate**; chuyển trạng thái item sang **Done**. Nghiệm thu người dùng/khách hàng và xác nhận `A-S22-01…10`/`Q-S22-01…13` vẫn **Pending** (PM không tự ký thay); chưa commit/push (HEAD `453e9017`).
