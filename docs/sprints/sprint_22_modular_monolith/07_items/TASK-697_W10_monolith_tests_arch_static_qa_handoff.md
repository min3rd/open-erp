# TASK-697 — W10 — Chốt test monolith, kiến trúc module boundary, static scan legacy, đối soát baseline, bàn giao QA

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-697 / Task / Sprint 22 (`sprint_22_modular_monolith`) |
| Trạng thái / phiên bản / severity | **Done** — QA TR-S22-001 1.3 PASS (2026-12-18); PM DoD REV-S22-001 1.1 PASS — đủ điều kiện đóng Sprint theo DoD gate (Customer acceptance/A-S22/Q-S22 Pending; còn BUG-712 Low Reopened → Sprint 23) / 0.3 / **High** |
| Owner / reviewer | `sdlc-developer` / `sdlc-architect` (design), `sdlc-qa` (kiểm chứng sản phẩm), `sdlc-pm` (index/gate) |
| Đầu vào | [CONF-S22-001](../04_confirmation/01_CONF-S22-001_sprint_22_scope_and_ac.md) 1.0; [SOL-S22-001](../05_solutions/01_SOL-S22-001_modular_monolith_solution.md) 1.0; [ADR-S22-001](../05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md) 1.0; [ADR-S22-002](../05_solutions/03_ADR-S22-002_module_structure_and_inprocess_boundaries.md) 1.0; [ADR-S22-003](../05_solutions/04_ADR-S22-003_unified_schema_rls_and_legacy_migration.md) 1.0; [ADR-S22-004](../05_solutions/05_ADR-S22-004_single_web_app_and_module_ui.md) 1.0; [ADR-S22-005](../05_solutions/06_ADR-S22-005_module_registry_toggle_and_permissions.md) 1.0; [DELIVERY-S22-001](../05_solutions/07_DELIVERY-S22-001_architect_delivery.md) 1.0; DES-ARCH/DB/API/UI-S22-001 1.0 |
| AC liên quan | AC-S22-02, AC-S22-06, AC-S22-09, AC-S22-10 |
| depends_on / blocks | TASK-688…TASK-696 / TASK-699 (QA) |
| Write scope | test kiến trúc `arch/**`, test backend module/API/RLS/toggle/public/outbox/migrator, dọn test cũ, static scan toàn repo, log build/test web, handoff QA |
| Baseline | HEAD `453e9017` + working tree 111 file Sprint 13 chưa commit — **không revert/ghi đè**; không commit/push |

## 1. Mục tiêu và phạm vi

W10 — Chốt test monolith, kiến trúc module boundary, static scan legacy, đối soát baseline, bàn giao QA

Chi tiết cách triển khai/kiểm chứng: xem work package tương ứng tại [DELIVERY-S22-001 §4](../05_solutions/07_DELIVERY-S22-001_architect_delivery.md) và các DES/ADR liên quan. Không tự mở rộng scope hoặc đổi contract dùng chung; nếu phát hiện sai lệch contract báo PM trước khi tích hợp.

## 2. Bàn giao / bằng chứng cần có

| Hạng mục | Yêu cầu |
| :--- | :--- |
| Code/docs | Trong write scope; không chạm file ngoài scope; không revert thay đổi Sprint 13 |
| Kiểm chứng | Lệnh build/test đã chạy + kết quả thật (PostgreSQL + Redis thật, không H2; không `.spec.ts`); lỗi/blocker ghi rõ, không báo PASS khống |
| Handoff | Ghi file đã sửa/tạo, lệnh đã/chưa chạy, rủi ro, việc tiếp; item chuyển In Review/Testing kèm bằng chứng |

## 3. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-17 | PM tạo file item từ reservation Sprint 22 + work package của DELIVERY-S22-001; giao Developer/BA/QA | DELIVERY-S22-001 §4; READ-S22-001 1.1 |
| 0.2 | 2026-12-17 | Developer bàn giao W10: dọn legacy, `ModuleBoundaryArchitectureTest`, full backend/plugin tests + triage, gap tests W5/W6 + dirty-tracking fix, static scan, package/web build/check-docs, boot smoke + bàn giao QA; chuyển In Review | TASK-697; DELIVERY-S22-001 §4 W10; DES-ARCH/DB/API/UI-S22-001; ADR-S22-001..005 |

## 4. Bàn giao W10 (Developer, 2026-12-17)

### 4.1. Tóm tắt kết quả

- **Dọn legacy**: xóa `plugins/inventory/deploy/build-inprocess-backend.mjs`, `scripts/smoke-gateway-k8s.mjs` (đã rà refs: không còn tham chiếu ở `package.json`, `Makefile`, `scripts/run.mjs`, `scripts/**`, `deployments/**`, runtime code; chỉ còn vài tài liệu lịch sử/hướng dẫn ngoài write scope); cập nhật comment `plugins/pom.xml` sang contract lib-jar Sprint 22; kiểm tra `package.json` không có target chết (Node/Maven/`ng build`/`--prefix` đều tồn tại; 11 Angular projects); kiểm tra `plugins/*/src/main/resources/application.properties` sạch `openerp.plugin.*`/`plugin.data.*`/`plugin.db.*` (còn 2 placeholder `quarkus.datasource.*` bắt buộc cho `quarkus:build` standalone — xem 4.10); không chạm `plugins/*/src/main/resources/META-INF/**`.
- **Architecture test**: `ModuleBoundaryArchitectureTest` 5/5 PASS — 10 package module, 0 tham chiếu chéo module ngoài SDK/SPI/Core, 0 token cấm trong class đã compile, 0 chuỗi schema `tenant_[0-9a-f]{8}` động/`api_*_v` trong code module (1 ngoại lệ tài liệu hóa ở 4.10), 108 `@Entity` đều có `@RegisterEntity` đúng `moduleKey` + schema `public` + table + đúng số lượng theo module, resource `@Path` map đủ 10 `ModuleKey`, 96 permission duy nhất/nhất quán `ModuleRegistry`/`ModulePermissionSeeder` (84 mã `@RequirePermission` phân biệt đều nằm trong registry).
- **Full backend tests** trên DB sạch `openerp_test_s22_w10` (PostgreSQL 16 + Redis thật, không H2): **298 tests, 0 failures, 0 errors, 4 skipped — BUILD SUCCESS** (17:36). Trước triage lần chạy đầu có 14 failures + 1 error do cấu hình test bật/tắt read/dedicated datasource; đã sửa bằng `openerp.datasource.read.enabled=false` (SME default) + `ReadReplicaTestProfile` cho 2 test read-routing. Bổ sung 6 test class mới (17 test).
- **Plugin tests**: **195 tests, 0 failures, 0 errors, 0 skipped — BUILD SUCCESS**; 41 file test (từ 48). Triage: xóa 7 file test legacy (3 test standalone PostgreSQL/schema/role cũ; 3 `HealthTest` microservice; 1 `OfficePdfDecryptResourceTest` dùng header gateway — migrate sang `OfficePdfDecryptIntegrationTest` 5 test ở backend); sửa `KioskResourceTest` inject `TenantContext` (sửa 6 lỗi NPE do `requireScope` S22).
- **Gap tests W5/W6**: thêm/verify `InventoryOutboxPublisherIntegrationTest` (1), `CrossPluginEntityWritePortIntegrationTest` (2), `PublicSurfaceGapIntegrationTest` (2), `ModuleTypedUpdateDirtyTrackingTest` (2), `OfficePdfDecryptIntegrationTest` (5) — tất cả PASS; test dirty-tracking FAIL 2/2 trước fix đã xác nhận bug thật trên `document-template`/`office-webapp`, đã fix `TypedQueryExecutor` cả 2 module (JPQL bulk update + clear/reload như W5) và PASS 2/2 sau fix.
- **Static scan**: quét runtime scope theo pattern yêu cầu — 0 match trong toàn bộ Java backend/plugin/SDK/SPI, plugin web src, scripts, compose; còn đúng 3 match ngoài write scope (2 dòng text legacy `onprem` trong frontend setup component; 1 dòng comment `nginx.conf` nhắc `plugin_token`).
- **Build/package**: `mvn -o -f src/backend/pom.xml -DskipTests package` BUILD SUCCESS; `target/quarkus-app/lib/main` có đủ 10 `plugin-*-lib.jar`, 0 class `PluginDataServiceGrpc`, 0 jar Kafka. `node scripts/build-web-sme.mjs` PASS (710.9s): dist `src/frontend/web/dist/web/browser` + 10 module bundle `modules/<key>/{main.js,styles.css,i18n}`. `check-docs` PASS 0 error.
- **Boot smoke**: DB mới `openerp_qa_s22`, Flyway 79 migrations lên `v12.12.0`, backend jar boot 91.862s trên `:8090`, `/q/health/ready` 200 UP (DB + Redis), `/api/v1/modules` 401 khi thiếu auth; `setup/status` -> `first-run` (SINGLE_COMPANY) -> `READY` 10/10 module active -> `auth/login` -> `/api/v1/modules`, `/api/v1/tenant/modules`, `/api/v1/modules/ui-manifest` đều 200; đã dừng backend process (port 8090 free), không đụng container Docker.

### 4.2. File đã tạo

- `src/backend/src/test/java/com/vn9melody/openerp/arch/ModuleBoundaryArchitectureTest.java` — kiểm tra kiến trúc module boundary, entity registry, resource/permission contract.
- `src/backend/src/test/java/com/vn9melody/openerp/core/event/InventoryOutboxPublisherIntegrationTest.java` — outbox inventory -> `module_outbox_events`.
- `src/backend/src/test/java/com/vn9melody/openerp/core/port/CrossPluginEntityWritePortIntegrationTest.java` — allowlist + inbox idempotency qua `EntityWritePort.apply` cho catalog + employee.
- `src/backend/src/test/java/com/vn9melody/openerp/core/publicapi/PublicSurfaceGapIntegrationTest.java` — signed document (valid/expired/scope), rate limit 429, PUBLIC_SURFACE scope.
- `src/backend/src/test/java/com/vn9melody/openerp/core/port/ModuleTypedUpdateDirtyTrackingTest.java` — regression dirty-tracking cho doctpl/office.
- `src/backend/src/test/java/com/vn9melody/openerp/core/module/OfficePdfDecryptIntegrationTest.java` — migrate coverage endpoint PDF decrypt sang monolith JWT + permission.
- `src/backend/src/test/java/com/vn9melody/openerp/support/ReadReplicaTestProfile.java` — profile bật read datasource cho 2 test read-routing.
- `docs/sprints/sprint_22_modular_monolith/08_testing/evidence/w10-backend-tests.log`
- `docs/sprints/sprint_22_modular_monolith/08_testing/evidence/w10-plugins-tests.log`
- `docs/sprints/sprint_22_modular_monolith/08_testing/evidence/w10-static-scan.log`
- `docs/sprints/sprint_22_modular_monolith/08_testing/evidence/w10-web-build.log`
- `docs/sprints/sprint_22_modular_monolith/08_testing/evidence/w10-boot-smoke.log`

### 4.3. File đã sửa

- `src/backend/src/test/resources/application.properties` — `openerp.datasource.read.enabled=false` (SME default; dedicated giữ `true`), comment profile read.
- `src/backend/src/test/java/com/vn9melody/openerp/core/readwrite/ReadWriteRoutingTest.java`, `ReplicaFailClosedRoutingTest.java` — thêm `@TestProfile(ReadReplicaTestProfile.class)`.
- `plugins/attendance/src/test/java/com/vn9melody/openerp/plugins/attendance/resource/KioskResourceTest.java` — inject `TenantContext` (`publicSurface=false`) cho `requireScope`.
- `plugins/document-template/src/main/java/com/vn9melody/openerp/plugins/doctpl/data/TypedQueryExecutor.java` — `upsert`/`updateById` chuyển sang JPQL `bulkUpdate` + `clear` + reload (fix dirty tracking của Quarkus entity enhancement; pattern W5).
- `plugins/office-webapp/src/main/java/com/vn9melody/openerp/plugins/office/data/TypedQueryExecutor.java` — fix tương tự.
- `plugins/pom.xml` — cập nhật comment contract lib-jar monolith (loại `application.properties`, `META-INF/microprofile-config.properties`, `META-INF/resources/**`; backend là nơi cấu hình runtime duy nhất; UI bundle ở `dist/modules`).
- `docs/sprints/sprint_22_modular_monolith/07_items/TASK-697_W10_monolith_tests_arch_static_qa_handoff.md` — item này (In Review / 0.2).

### 4.4. File đã xóa

| File | Lý do |
| :--- | :--- |
| `plugins/inventory/deploy/build-inprocess-backend.mjs` | Script build in-process cũ thời microservice, không còn tham chiếu active. |
| `scripts/smoke-gateway-k8s.mjs` | Script smoke plugin-gateway K8s đã bị gỡ theo ADR-S22-002, không còn tham chiếu active. |
| `plugins/document-template/src/test/java/com/vn9melody/openerp/plugins/doctpl/service/DocumentTemplateDirectAccessParityPostgresTest.java` | Test parity direct-access/schema riêng thời microservice đã bị thay bằng unified schema RLS. |
| `plugins/document-template/src/test/java/com/vn9melody/openerp/plugins/doctpl/service/DocumentTemplateTenantRlsRoleBindingPostgresTest.java` | Test role-binding/schema riêng cũ (kiến trúc tenant schema đã bỏ). |
| `plugins/office-webapp/src/test/java/com/vn9melody/openerp/plugins/office/service/OfficeDocumentServicePostgresTest.java` | Test standalone PostgreSQL service cũ, không còn chạy trong monolith. |
| `plugins/in-app-notification/src/test/java/com/vn9melody/openerp/plugins/inappnotification/HealthTest.java` | HealthTest khởi động plugin như service độc lập, không có datasource/health runtime trong monolith (health thuộc Core). |
| `plugins/organization/src/test/java/com/vn9melody/openerp/plugins/organization/HealthTest.java` | Như trên. |
| `plugins/employee/src/test/java/com/vn9melody/openerp/plugins/employee/HealthTest.java` | Như trên. |
| `plugins/office-webapp/src/test/java/com/vn9melody/openerp/plugins/office/resource/OfficePdfDecryptResourceTest.java` | Dùng header gateway `X-Tenant-Id`/`X-User-Id`/`X-User-Permissions` đã bỏ; coverage được migrate sang `OfficePdfDecryptIntegrationTest` (JWT + permission). |

Ghi chú: các file test/danh sách khác đang hiển thị `D` trong `git status` là thay đổi có sẵn từ W1–W9/baseline, Developer không xóa/sửa.

### 4.5. Kiểm chứng đã chạy (Windows 11, Git Bash, JDK 21, Maven offline, PostgreSQL 16 + Redis thật)

| Lệnh | Kết quả thật |
| :--- | :--- |
| Tạo lại DB sạch: `docker exec openerp-postgres-primary psql -U openerp -d postgres -c "DROP DATABASE IF EXISTS openerp_test_s22_w10 WITH (FORCE);" -c "CREATE DATABASE openerp_test_s22_w10 OWNER openerp;"` rồi `QUARKUS_DATASOURCE_JDBC_URL=jdbc:postgresql://localhost:5432/openerp_test_s22_w10 mvn -o -f src/backend/pom.xml test` | PASS — `Tests run: 298, Failures: 0, Errors: 0, Skipped: 4`, `BUILD SUCCESS` (17:36); log `.../08_testing/evidence/w10-backend-tests.log`. Lần chạy đầu trước triage: 14 failures + 1 error (chỉ do env read/dedicated), 0 lỗi sản phẩm ngoài dirty-tracking tìm thấy bằng test mới. |
| `mvn -o -f plugins/pom.xml test` | PASS — `Tests run: 195, Failures: 0, Errors: 0, Skipped: 0`, `BUILD SUCCESS`; 41 test class; log `.../evidence/w10-plugins-tests.log`. Trước triage: HealthTest 503 (in-app-notification) và 6 lỗi `KioskResourceTest` (NPE `tenantContext`). |
| `mvn -o -f plugins/pom.xml -DskipTests package` | PASS — `BUILD SUCCESS` (4:35); xác nhận plugin module build được sau khi giữ placeholder datasource build-time. |
| `mvn -o -f src/backend/pom.xml -DskipTests package` | PASS — `BUILD SUCCESS` (1:36); `src/backend/target/quarkus-app/lib/main` có đủ 10 `plugin-*-lib.jar`; 0 class `PluginDataServiceGrpc`; 0 jar Kafka (các jar `io.grpc.*`/`quarkus-grpc-common` còn lại là transitive của `quarkus-opentelemetry`, không phải plugin gRPC runtime). |
| `node scripts/build-web-sme.mjs` | PASS — exit 0, 710.9s; dist `src/frontend/web/dist/web/browser` (13 locale i18n) + 10 module `modules/<key>/main.js`, `styles.css`, `i18n/{vi,en}.json`; log `.../evidence/w10-web-build.log`. Có cảnh báo budget initial web bundle 885.55 kB > 800 kB (không chặn build). |
| `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_22_modular_monolith` | PASS — `markdownFiles=38, checkedLinks=492, checkedItems=792, checkedDocumentIds=38, errors=[]`. |
| Static scan scope/pattern yêu cầu (gồm `src/backend/src/main/java`, `plugins/*/src/main/java`, `plugins/sdk/src/main/java`, `plugins/persistence-spi/src/main/java`, `src/frontend/{web,mobile}/src`, `src/frontend/shared`, `plugins/*/web/src`, `scripts/sme/**`, `scripts/run.mjs`, `docker-compose*.yml`, `deployments/**`; loại docs/node_modules/target/dist/.angular/META-INF legacy) | 3 match ngoài write scope: `src/frontend/web/src/app/features/setup/setup.component.ts:208` và `.html:173` (chuỗi `./openerp-onprem install ...`), `deployments/docker/web/nginx.conf:5` (comment nhắc `plugin_token`). 0 match Java/plugin/scripts/compose/plugin-web. Log `.../evidence/w10-static-scan.log`. |
| Boot smoke (4.8) | PASS — log `.../evidence/w10-boot-smoke.log`; token trong log đã được che (`<redacted>`), không ghi secret. |

### 4.6. Gap tests W5/W6 và dirty-tracking

- `InventoryOutboxPublisherIntegrationTest` (1/1 PASS): ghi `module_outbox_events` từ `InventoryOutboxPublisher` với `source_module=inventory`, `aggregate_type=VOUCHER`, payload có tenant/warehouse/sku; cùng idempotency key không tạo thêm dòng, key khác tạo dòng mới.
- `CrossPluginEntityWritePortIntegrationTest` (2/2 PASS): `EntityWritePort.apply` cho catalog + employee đi qua allowlist producer/entity/field, ghi đúng 1 dòng đích (`catalog_items`/`plg_employee_profiles`) + 1 dòng inbox (`plg_catalog_cross_plugin_inbox`/`plg_employee_cross_plugin_inbox`), lần gọi trùng cùng `aggregateId` + `APPLIED`; từ chối 403 producer/entity/field ngoài allowlist; module `INACTIVE` trả 403 `MODULE_DISABLED_FOR_TENANT`; không dùng service token.
- `PublicSurfaceGapIntegrationTest` (2/2 PASS): signed URL hợp lệ 200 đúng bytes + `Cache-Control: private, no-store` + `X-Content-Type-Options: nosniff`; hết hạn 410 `DOCTPL_SIGNED_URL_EXPIRED`; PUBLIC_SURFACE token sai `scope_ref` 403 `PUBLIC_SURFACE_SCOPE_FORBIDDEN`, đúng scope 200; rate limit Redis trả 429 `PUBLIC_RATE_LIMITED` (`params.retry_after=60`) cho `public/session/kiosk` và `public/document-verify/{token}`.
- `ModuleTypedUpdateDirtyTrackingTest` (2/2 PASS sau fix): trước fix FAIL 2/2 (field reflection set không được flush do Quarkus dirty-tracking) → sửa `TypedQueryExecutor` của `doctpl` và `office` sang JPQL bulk update + clear/reload; sau fix update/upsert persist đúng.
- `OfficePdfDecryptIntegrationTest` (5/5 PASS): thay thế coverage legacy; xác nhận 401 khi thiếu JWT, PDF nguyên bản giữ nguyên bytes + header no-store/nosniff, PDF mã hóa giải đúng mật khẩu, fixture AES-128 đọc đúng nội dung, lỗi mật khẩu thiếu/sai/không phải PDF trả đúng mã `OFFICE_PDF_PASSWORD_REQUIRED`/`OFFICE_PDF_INVALID_PASSWORD`/`OFFICE_INVALID_MAGIC_BYTES`.
- Regression W5/W6 trong full suite: `ModuleRegistryTest` 5, `ModuleOutboxDispatcherTest` 2, `ModuleEventIdempotencyTest` 1, `ModuleEventFlowIntegrationTest` 2, `CrossModulePortIntegrationTest` 3, `PublicSurfaceFlowIntegrationTest` 4, `ModuleFoundationIntegrationTest` 4 — tất cả 0 lỗi.
- Audit dirty-tracking: chỉ `document-template` và `office-webapp` `TypedQueryExecutor` được sửa trong W10. Các đường reflection tương tự còn lại ở `CatalogPanacheExecutor.updateById`, `EmployeeRepository.update/bulk` (`TypedStore.set`), `FormRepository.update/bulk` (`TypedStore.set`) chưa sửa (ngoài phạm vi audit/fix W10; workflow đã có bulk update từ W5) — ghi nhận rủi ro tại 4.10.

### 4.7. Static scan và package/verify

- `package.json`: kiểm tra tự động các target `node`, `--prefix`, `mvn -f`, `ng build` — tất cả tồn tại (`ALL_SCRIPT_TARGETS_EXIST; angular projects=11`), không còn target chết tới 2 script đã xóa.
- `plugins/*/src/main/resources/application.properties`: không còn `openerp.plugin.*`, `plugin.data.*`, `plugin.db.*`; vẫn còn `quarkus.datasource.db-kind` + `quarkus.datasource.jdbc.url` làm placeholder build-time cho `quarkus:build` với module độc lập (xem 4.10). File này bị loại khỏi `plugin-*-lib.jar` trong `plugins/pom.xml`; runtime config nằm duy nhất ở `src/backend/src/main/resources/application.properties`.
- Không sửa `plugins/*/src/main/resources/META-INF/**`; không sửa `V12*.sql`; không sửa `src/frontend/**`, `plugins/*/web/**`; không commit/push.
- Không viết `.spec.ts`; không dùng H2/mock DB cho luồng chính.

### 4.8. Boot smoke (bằng chứng `w10-boot-smoke.log`)

- Reset DB mới `openerp_qa_s22` (DROP/CREATE thành công); boot `java -Dquarkus.profile=dev -jar src/backend/target/quarkus-app/quarkus-run.jar` với các env: `QUARKUS_HTTP_PORT=8090`, `QUARKUS_DATASOURCE_JDBC_URL=jdbc:postgresql://localhost:5432/openerp_qa_s22`, `QUARKUS_DATASOURCE_USERNAME=openerp`, `QUARKUS_DATASOURCE_PASSWORD=<dev default>`, `QUARKUS_REDIS_HOSTS=redis://:<dev-password>@localhost:6379/0`, `QUARKUS_MAILER_MOCK=true`, `OPENERP_STORAGE_PROVIDER=local`, `OPENERP_STORAGE_LOCAL_DIR=src/backend/target/qa-s22-object-storage`, `DOCTPL_STORAGE_DIR=src/backend/target/qa-s22-doctpl-files`, `FORM_FILES_STORAGE_DIR=src/backend/target/qa-s22-form-files`, `OPENERP_FRONTEND_URL=http://localhost:4200`, `OPENERP_DEPLOYMENT_MODE=SINGLE_COMPANY`, `OPENERP_BOOTSTRAP_SECRET=<local secret>`.
- Boot log: `openerp-backend 1.0.0-SNAPSHOT` start 91.862s, `Profile dev activated`, `Listening on: http://0.0.0.0:8090`; Flyway `Successfully applied 79 migrations to schema "public", now at version v12.12.0` (54.125s).
- Known D-S22-PM-02: log có ERROR `Tenant-scoped connection requires an active JTA transaction` khi Hibernate metadata probe 10 PU khởi động; không ảnh hưởng readiness (`GET /q/health/ready` = HTTP 200, status UP; DB read/default UP; Redis PONG).
- API smoke: `GET /api/v1/modules` (không auth) → 401 `UNAUTHORIZED`; `GET /api/v1/setup/status` → 200 `mode=SINGLE_COMPANY`, `state=NOT_INSTALLED`; `POST /api/v1/setup/first-run` (header `X-OPENERP-BOOTSTRAP-SECRET`, body `company_name`, `company_slug`, `admin_email`, `admin_full_name`, `admin_password`) → 200 `SETUP_FIRST_RUN_SUCCESS`, `state=TENANT_READY`; `GET /api/v1/setup/status` sau đó → `state=READY`, `installed=true`, `plugins.total=10/active=10/pending=0/failed=0`; `POST /api/v1/auth/login` → 200 `AUTH_LOGIN_SUCCESS` (access token đã che trong log); `GET /api/v1/modules`, `/api/v1/tenant/modules`, `/api/v1/modules/ui-manifest` với Bearer TENANT_ADMIN → 200, 10 module `ACTIVE`/`enabled=true`, manifest contract `1.0` entry `/modules/<key>/main.js`.
- Dừng backend bằng `kill` process PID (exit 143), đã kiểm tra port 8090 free; không dừng/đổi container Docker nào. DB `openerp_qa_s22` hiện có tenant demo tạo bởi smoke (`qa-s22-demo`, admin `qa-admin@example.com`); QA nên reset DB theo lệnh dưới đây để bắt đầu sạch.

### 4.9. Bàn giao QA

#### 4.9.1. Build artifact (nếu QA build lại từ source)

```bash
cd D:/Projects/open-erp
mvn -o -f plugins/pom.xml install -DskipTests
mvn -o -f src/backend/pom.xml -DskipTests package
node scripts/build-web-sme.mjs
```

- Backend fast-jar: `D:/Projects/open-erp/src/backend/target/quarkus-app/quarkus-run.jar`.
- Web dist: `D:/Projects/open-erp/src/frontend/web/dist/web/browser/` (gồm `index.html`, assets, `i18n/`, `modules/<10 key>/main.js|styles.css|i18n`).

#### 4.9.2. Backend boot trên DB sạch (đã verify trong W10)

```bash
docker exec openerp-postgres-primary psql -U openerp -d postgres \
  -c "DROP DATABASE IF EXISTS openerp_qa_s22 WITH (FORCE);" \
  -c "CREATE DATABASE openerp_qa_s22 OWNER openerp;"

cd D:/Projects/open-erp
QUARKUS_HTTP_PORT=8090 \
QUARKUS_DATASOURCE_JDBC_URL=jdbc:postgresql://localhost:5432/openerp_qa_s22 \
QUARKUS_DATASOURCE_USERNAME=openerp \
QUARKUS_DATASOURCE_PASSWORD=openerp_dev_password \
QUARKUS_REDIS_HOSTS='redis://:openerp_redis_password@localhost:6379/0' \
QUARKUS_MAILER_MOCK=true \
OPENERP_STORAGE_PROVIDER=local \
OPENERP_STORAGE_LOCAL_DIR=src/backend/target/qa-s22-object-storage \
DOCTPL_STORAGE_DIR=src/backend/target/qa-s22-doctpl-files \
FORM_FILES_STORAGE_DIR=src/backend/target/qa-s22-form-files \
OPENERP_FRONTEND_URL=http://localhost:4200 \
OPENERP_DEPLOYMENT_MODE=SINGLE_COMPANY \
OPENERP_BOOTSTRAP_SECRET='<chọn-một-giá-trị-local-cho-QA>' \
java -Dquarkus.profile=dev -jar src/backend/target/quarkus-app/quarkus-run.jar
```

- Chờ `GET http://localhost:8090/q/health/ready` trả 200 (boot smoke ~92s lần đầu do migrate 79 migration; sẽ nhanh hơn khi DB đã migrate). Có thể thấy log ERROR `Tenant-scoped connection requires an active JTA transaction` (D-S22-PM-02) từ Hibernate metadata probe, không chặn readiness.
- Dùng `-Dquarkus.profile=dev` cho local (dùng key JWT dev bundle sẵn trong jar + CORS localhost:4200/8100/8101). Nếu chạy `prod`/SME container, cần mount `OPENERP_JWT_PUBLIC_KEY`/`OPENERP_JWT_PRIVATE_KEY` và `OPENERP_SECURITY_AES_KEY` theo `deployments/k8s/base/backend-deployment.yaml` / `.env` của `scripts/sme/up.mjs`.

#### 4.9.3. Seed tenant + admin + login (đã verify first-run + login trên DB sạch)

Cách 1 — `SINGLE_COMPANY` first-run (đã verify trong boot smoke):

```bash
# 1. Trạng thái setup (không auth)
curl -s http://localhost:8090/api/v1/setup/status

# 2. First-run (bootstrap secret phải khớp OPENERP_BOOTSTRAP_SECRET)
curl -s -X POST http://localhost:8090/api/v1/setup/first-run \
  -H "Content-Type: application/json" \
  -H "X-OPENERP-BOOTSTRAP-SECRET: <chọn-một-giá-trị-local-cho-QA>" \
  -d '{
    "company_name": "QA S22 Demo",
    "company_slug": "qa-s22-demo",
    "admin_email": "qa-admin@example.com",
    "admin_full_name": "QA Admin",
    "admin_password": "<mật-khẩu-QA >=12 ký tự, có chữ hoa/thường/số/ký-tự-đặc-biệt>"
  }'
# Lưu ý: admin_password chỉ truyền trong body; không ghi vào tài liệu/log. first-run chỉ nhận SINGLE_COMPANY.

# 3. Đăng nhập lấy access_token (trường data.access_token)
curl -s -X POST http://localhost:8090/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"qa-admin@example.com","password":"<mật-khẩu-đã-đặt>"}'

# 4. Gọi API có auth (thay $TOKEN)
curl -s -H "Authorization: Bearer $TOKEN" http://localhost:8090/api/v1/modules
curl -s -H "Authorization: Bearer $TOKEN" http://localhost:8090/api/v1/tenant/modules
curl -s -H "Authorization: Bearer $TOKEN" http://localhost:8090/api/v1/modules/ui-manifest
```

- Đã verify trong W10: setup status `NOT_INSTALLED` -> first-run `TENANT_READY` -> status `READY` (10/10 module active) -> login -> modules/tenant-modules/ui-manifest 200.
- Chưa chạy trong W10 (QA tự kiểm chứng): đăng ký SaaS qua `POST /api/v1/auth/register/business` (chế độ `SAAS` mặc định khi bỏ `OPENERP_DEPLOYMENT_MODE`), `switch-tenant`, 2FA, các script `scripts/qa/*` (một số script là legacy S13/S21, chưa được adapt/verify cho monolith S22); không giả định chúng chạy được. Không ghi token/secret thật vào TR/evidence.

#### 4.9.4. Serve web dist

- Dist đã build sẵn tại `D:/Projects/open-erp/src/frontend/web/dist/web/browser/`. Frontend gọi API relative `/api/v1/...` (`apiBaseUrl: ''`), nên phải serve cùng origin có reverse proxy `/api/` -> backend `:8090` (hoặc `:8088`).
- Cách nhanh bằng nginx Docker (dùng `deployments/docker/web/nginx.conf`, chỉ đổi upstream `backend:8080` -> `host.docker.internal:8090` trong một bản copy tạm):

```bash
cd D:/Projects/open-erp
mkdir -p .tmp
sed 's#http://backend:8080#http://host.docker.internal:8090#' \
  deployments/docker/web/nginx.conf > .tmp/nginx-w10-qa.conf
docker run --rm -p 4200:8080 \
  -v "D:/Projects/open-erp/src/frontend/web/dist/web/browser:/usr/share/nginx/html:ro" \
  -v "D:/Projects/open-erp/.tmp/nginx-w10-qa.conf:/etc/nginx/conf.d/default.conf:ro" \
  nginx:1.27-alpine
# Mở http://localhost:4200 ; kiểm tra /modules/<key>/main.js trả 200 và /api/... proxy đúng.
```

- Hoặc dùng full stack SME đã dựng ở W9: `npm run sme:up` (web container port host `${OPENERP_HTTP_PORT:-8080}` proxy `/api` -> `backend:8080`) — **chưa chạy lại trong W10**; nếu dùng, QA xác nhận lại image/build. Không mở dist bằng `file://`.
- Angular dev server (`node scripts/run.mjs web`) chạy `:4200`, proxy `/api` -> `:8088` theo `src/frontend/web/proxy.conf.json` (file này còn entry legacy `/plugins-runtime`; ngoài write scope W10, ghi nhận ở 4.10).
- Lưu ý: W10 chỉ build dist và viết hướng dẫn; chưa chạy nginx/web browser trong W10. QA cần xác nhận serving + E2E desktop `>=1280px` và mobile `390x844`, `overflow=0`, touch target `>=40px`, 0 `console.error`, i18n `vi/en`, stable ID.

#### 4.9.5. URL/port mặc định

| Thành phần | Giá trị |
| :--- | :--- |
| Backend (application.properties) | `http://localhost:8088` (`quarkus.http.port=8088`); boot smoke dùng `QUARKUS_HTTP_PORT=8090` |
| Backend health/metrics/docs | `/q/health/ready`, `/q/health/live`, `/q/metrics`, `/q/openapi`, `/q/swagger-ui` |
| Web container nginx | listen `8080` trong container; SME map host `8080` (mặc định `OPENERP_HTTP_PORT`), ví dụ local map `4200:8080` |
| PostgreSQL / Redis | `localhost:5432` (container `openerp-postgres-primary`, user `openerp`, DB QA `openerp_qa_s22`), `localhost:6379` (container `openerp-redis`, có password dev) |
| API surfaces | `/api/v1/auth/*`, `/api/v1/setup/*`, `/api/v1/modules`, `/api/v1/modules/ui-manifest`, `/api/v1/tenant/modules`, `/api/v1/platform/modules`; public: `/api/v1/public/session/{form,kiosk}`, `/api/v1/public/document-verify/{token}`, `/api/v1/doctpl/signed-documents/{token}` |

#### 4.9.6. E2E feature/module list cho QA

- **Core/Auth/Setup**: first-run (SINGLE_COMPANY) hoặc SaaS register, login/refresh/logout, switch-tenant, khóa/mở tenant, quản lý module bật/tắt + phụ thuộc, permission 96 mã (94 module + 2 core), session/impersonation, audit; `/api/v1/modules` 401 khi thiếu token, 200 khi TENANT_ADMIN.
- **10 module UI entry `/modules/<key>/main.js`**:
  - `catalog` (`/apps/catalog`): lookup types/options, item list/detail, inline create, import/export.
  - `org-structure` (`/apps/organization`): cây đơn vị/phòng ban/chức danh, phân quyền dữ liệu.
  - `employee` (`/apps/employee`): hồ sơ nhân viên, hợp đồng, approval/onboarding, tài liệu, cross-plugin entity write.
  - `form` (`/apps/form`): định nghĩa form, publish, nộp public, response, entity-write allowlist.
  - `workflow` (`/apps/workflow`): định nghĩa/quy trình, instance, task my-tasks, duyệt/từ chối, SLA.
  - `attendance` (`/apps/attendance`): ca/assignment, check-in/out, kiosk public session + scope, yêu cầu/nghỉ phép, timesheet/export.
  - `document-template` (`/apps/document-template`): template/version, render/preview/export, output snapshot, signed download (hợp lệ/hết hạn), QR verify.
  - `in-app-notification` (`/apps/in-app-notification`): danh sách/đọc thông báo, settings, nhận event workflow/attendance qua outbox subscriber.
  - `office-webapp` (`/apps/office`): upload/quản lý tài liệu, xem/sửa, PDF decrypt, access policy.
  - `inventory` (`/apps/inventory` và `/apps/inventory/m`): warehouses, skus, stock, receipts, issues, transfers, stocktakes, stock-card, reports, period-locks; reservation lock Redis; outbox `module_outbox_events`.
- **Public surface**: form public submit, kiosk session/punch, signed document download (200/410/403 scope), document verify, rate limit 429; module disabled trả 403 `MODULE_DISABLED_FOR_TENANT`; cross-tenant RLS isolation.
- **Outbox/relay**: thao tác nghiệp vụ phát event vào `module_outbox_events`, relay job (`openerp.module-events.relay.enabled=true` mặc định) phân phối subscriber; kiểm tra idempotency và không mất event khi retry.

### 4.10. Sai lệch, rủi ro và việc tiếp theo

1. **Ngoại lệ arch test có chủ đích**: `plugins/inventory/src/main/java/.../inventory/service/ReportService` trả chuỗi `schema_pattern` legacy `tenant_<id8>_inventory` qua `/api/v1/inventory/governance/plugin-manifest` (không dùng cho truy cập dữ liệu). Đã đưa vào `LEGACY_SCHEMA_LITERAL_EXCEPTIONS` của `ModuleBoundaryArchitectureTest`; không đổi contract API trong W10. PM/Architect cần quyết định dọn field/response này ở sprint sau.
2. **Placeholder `quarkus.datasource.*` trong `plugins/*/src/main/resources/application.properties`**: đã thử xóa theo yêu cầu kiểm tra nhưng `quarkus:build` của plugin module fail (`Unable to find datasource '<default>' for persistence unit 'pu-employee'`). Đã khôi phục 2 dòng `quarkus.datasource.db-kind`/`jdbc.url` làm placeholder build-time; file bị loại khỏi `plugin-*-lib.jar` và backend runtime không đọc file này. Muốn bỏ hoàn toàn cần Architect đổi cách đóng gói module (bỏ `quarkus:build`/đổi plugin). 0 key `openerp.plugin.*`/`plugin.data.*`/`plugin.db.*`.
3. **Static scan còn 3 match ngoài write scope**: `setup.component.ts`/`.html` còn chuỗi hướng dẫn `./openerp-onprem install ...`; `deployments/docker/web/nginx.conf` comment nhắc `plugin_token`; thêm `src/frontend/web/proxy.conf.json` còn entry `/plugins-runtime` (ngoài pattern/scope scan). Cần frontend/deploy owner dọn ở sprint phù hợp.
4. **Tài liệu còn tham chiếu script đã xóa**: `docs/07_deployment_guides/inventory_deployment_guide.md`, `docs/07_deployment_guides/k8s_production_guide.md`, `docs/sprints/sprint_19_platform_hardening/07_items/TASK-562_gateway_deploy_scale_contract.md` (và một số tài liệu Sprint 22 như READ-S22/ TASK-696 liệt kê lịch sử) — ngoài write scope W10; cần PM/docs owner cập nhật khi đóng sprint.
5. **Rủi ro dirty-tracking còn lại (chưa sửa)**: `CatalogPanacheExecutor.updateById`, `EmployeeRepository.update/bulk` + `TypedStore.set`, `FormRepository.update/bulk` + `TypedStore.set` vẫn dùng reflection trên managed entity + `flush()`; có thể gặp lỗi tương tự Quarkus enhancement như doctpl/office/dirty test đã phát hiện. Đề nghị W11/Architect audit và fix đồng bộ JPQL bulk update.
6. **QR verify chưa kiểm tra expiry `issued`**: `OutputService.parseVerifyToken` (document-template) chỉ parse token, không reject token quá hạn (signed URL download đã có expiry 410 và đã test); ghi nhận để QA/Architect đánh giá.
7. **Legacy META-INF**: `plugins/*/src/main/resources/META-INF/**` không bị sửa, bị loại khỏi static scan theo yêu cầu; SDK `PermissionEnforcementFilter` javadoc/message còn chữ "gateway-forwarded" dù đã chạy bằng `TenantContext` từ `ModuleAccessFilter` (chỉ comment/thông điệp, không đọc header).
8. **Chưa chạy/QA cần làm**: E2E browser desktop/mobile, serve web dist qua nginx/API proxy, `npm run sme:up`/Docker full stack cho S22, SaaS register/switch-tenant, public UI flows, performance/RAM/startup trên container. Các phần này chưa được Developer tuyên bố PASS.

## Cập nhật trạng thái (PM, 2026-12-18)

- QA `TR-S22-001` 1.3 **PASS** (0 Critical/High; AC-S22-01…10 10/10 Pass; còn `BUG-712` Low Reopened → Sprint 23/backlog; F-09 Blocked baseline BUG-186; QR valid Not Run browser) và PM DoD `REV-S22-001` 1.1 **PASS — đủ điều kiện đóng Sprint theo DoD gate**; chuyển trạng thái item sang **Done**. Nghiệm thu người dùng/khách hàng và xác nhận `A-S22-01…10`/`Q-S22-01…13` vẫn **Pending** (PM không tự ký thay); chưa commit/push (HEAD `453e9017`).
