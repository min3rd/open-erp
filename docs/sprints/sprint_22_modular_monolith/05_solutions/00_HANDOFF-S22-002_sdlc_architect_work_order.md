# [HANDOFF-S22-002] Bàn giao sdlc-architect thực hiện bước 05–06 Sprint 22

| Trường | Giá trị |
| :--- | :--- |
| ID / scope / phiên bản | HANDOFF-S22-002 / Sprint 22 — bước 05–06 (SOL/ADR/DES-ARCH/DB/API/UI) / 1.0 |
| Trạng thái tài liệu | Ready — dispatched |
| Trạng thái handoff | Ready (PM giao), người nhận `sdlc-architect` chuyển Accepted/Returned |
| Cập nhật / người giao / người nhận | 2026-12-17 / `sdlc-pm` / `sdlc-architect` |
| Item / input / đọc tiếp | Sẽ mở dải `FEAT-77+`/`TASK-688+`/`REFACTOR-14+` sau DES / [CONF-S22-001](../04_confirmation/01_CONF-S22-001_sprint_22_scope_and_ac.md) 1.0, [ANL-S22-001](../02_analysis/01_ANL-S22-001_modular_monolith_analysis.md) 1.0, [RAW-S22-001](../01_raw_notes/01_RAW-S22-001_modular_monolith_requirements.md) 0.2, [BENCH-S22-001](../03_benchmarks/01_BENCH-S22-001_modular_monolith_benchmarks.md) 1.0, [READ-S22-001](../00_READING_GUIDE.md) 1.1 / [07_DELIVERY-S22-001](./07_DELIVERY-S22-001_architect_delivery.md) |
| Baseline | Branch `feat/sprint-13-plugin-inventory`, HEAD `453e9017`; working tree 111 file Sprint 13 chưa commit — **không revert/ghi đè**; Docker Desktop + `openerp-postgres-primary` + `openerp-redis` chạy sẵn, có DB `openerp_test`, `openerp_read` |

## 1. Mục tiêu và phạm vi

**Mục tiêu:** Thiết kế đầy đủ (đủ để Developer code không phải tự quyết kiến trúc) việc chuyển open-erp từ microservice + plugin runtime sang **modular monolith cho SME** theo 10 AC đã ghi tại CONF-S22-001 §3, giữ các bất biến tenant/RBAC/i18n/shared UI/audit/backup.

**Gate:** PM đã chốt Scope gate tại READ-S22-001 1.1: nguồn = chỉ thị người dùng 2026-12-17 + phạm vi triển khai D1–D7 (RAW §2); các giả định A-S22-01…10 và câu hỏi Q-S22-01…13 giữ Pending chờ người dùng xác nhận sau, dùng mặc định CONF §6–7 làm baseline thiết kế. Nếu phát hiện giả định nào không khả thi/buộc đổi scope, ghi rõ trong SOL/ADR và báo PM, không tự đổi scope.

**Phạm vi ghi (write scope) của `sdlc-architect`:**
- `docs/sprints/sprint_22_modular_monolith/05_solutions/01_SOL-S22-001_modular_monolith_solution.md` (SOL-S22-001)
- `05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md` (ADR-S22-001)
- `05_solutions/03_ADR-S22-002_module_structure_and_inprocess_boundaries.md` (ADR-S22-002)
- `05_solutions/04_ADR-S22-003_unified_schema_rls_and_legacy_migration.md` (ADR-S22-003)
- `05_solutions/05_ADR-S22-004_single_web_app_and_module_ui.md` (ADR-S22-004)
- `05_solutions/06_ADR-S22-005_module_registry_toggle_and_permissions.md` (ADR-S22-005)
- `06_designs/architecture/01_DES-ARCH-S22-001_modular_monolith_runtime.md` (DES-ARCH-S22-001)
- `06_designs/db/01_DES-DB-S22-001_unified_schema_rls_legacy_migration.md` (DES-DB-S22-001)
- `06_designs/api/01_DES-API-S22-001_module_registry_and_module_api_contract.md` (DES-API-S22-001)
- `06_designs/ui/01_DES-UI-S22-001_single_web_app_module_integration.md` (DES-UI-S22-001)
- `05_solutions/07_DELIVERY-S22-001_architect_delivery.md` (DELIVERY-S22-001 — handoff ngược PM kèm rủi ro/câu hỏi)
- Không sửa code, không sửa `AGENTS.md`/rules/blueprint/guides (PM/BA làm sau khi có ADR), không sửa sprint khác, không commit/push.

## 2. Nội dung thiết kế bắt buộc (kết quả kiểm tra sơ bộ của PM — Architect tự xác minh lại bằng source thật)

### 2.1. Backend một artifact (AC-S22-01/02)

Hiện trạng đã kiểm tra:
- `src/backend` là Quarkus app (Core + `modules/{plugin,eventhub,iam,platform,notification,deployment,workflow,attendance,core}`); `modules/plugin` ~174 file; `plugins/` gồm 10 module nghiệp vụ + `sdk` + `persistence-spi`, mỗi module build thêm classifier `lib` (loại `application.properties`/`META-INF/resources`).
- `deployments/onprem/backend-bundle/pom.xml` đã ghép Core `lib` + 9 plugin `lib` (thiếu `plugin-inventory`) + assets thành một Quarkus fast-jar; đây là bằng chứng khả thi cho compose in-process, nhưng còn giữ plugin manifest/lifecycle/runtime.
- Mỗi module dùng persistence unit `pu-<key>` (`pu-attendance`, `pu-catalog`, `pu-document-template`, `pu-employee`, `pu-form`, `pu-in-app-notification`, `pu-inventory`, `pu-office-webapp`, `pu-org-structure`, `pu-workflow`) cấu hình `multitenant=DATABASE` + `packages=com.vn9melody.openerp.plugins.<x>.entity` + `AbstractPuSchemaConnectionResolver`/`TenantSchemaConnectionProvider` (đặt `SET LOCAL search_path = tenant_<id8>_<plugin>`).
- `src/plugin-gateway` là Quarkus service riêng (gRPC `PluginDataServiceGrpc`); `modules/plugin/{artifact,deployer,gateway,data,db,runtime}` chứa plugin lifecycle/deployer/OCI/gRPC gateway/data executor/schema bootstrap/UI manifest/session token/runtime gate.
- Backend có `quarkus-grpc` và `quarkus-kafka-client`; `modules/eventhub` (52 file) gồm outbox/Kafka relay/crossplugin gRPC/cache invalidation; ~24 file ngoài `modules/plugin` tham chiếu `modules.plugin` (deployment/SetupResource/FirstRunBootstrap, iam AuthService/TenantOnboardingService, eventhub, platform, workflow SlaScan, notification, etc.); 66 test backend tham chiếu `modules.plugin`.

**Yêu cầu thiết kế tối thiểu:**
1. Chốt cơ chế để `src/backend` build ra **một artifact duy nhất** chứa Core + cả 10 module (kể cả `inventory`), kèm: cách build các module (lib jar / Maven reactor / script), quarkus index (`quarkus.index-dependency` hoặc Jandex), `application.properties` (cấu hình 10 PU + cấu hình module), và xử lý tài nguyên (migrations, UI assets không nằm trong lib jar).
2. Danh sách **cụ thể** package/file/class/dependency/resource bị xóa hoặc thay thế cho: `src/plugin-gateway`, `modules/plugin/{artifact,deployer,gateway,data,db,runtime}` (hoặc phần nào của `modules/plugin` còn giữ), gRPC data plane/adapters (`modules/eventhub/crossplugin`, `modules/eventhub/grpc`, `iam/grpc`, `notification/resource/InternalNotificationResource` gRPC, `scope projection` gRPC, public document verify gRPC), Kafka relay/consumer (`quarkus-kafka-client`), plugin lifecycle API/UI, image builder/OCI/mTLS, plugin UI manifest/session/runtime gateway. Nêu rõ API/route bị xóa (hoặc trả mã retired) và consumer nào bị ảnh hưởng.
3. Thiết kế **ranh giới module in-process**: module API/service (CDI) hay đọc DB view/typed repository? Quy tắc cấm module này gọi REST/gRPC/Kafka của module khác; quy tắc Entity/Repository type-safe tiếp tục áp dụng (không string table/column cho data access); Entity Registry cập nhật (`plugin_id` → `module_key` hoặc tương đương). Nêu cách thay thế cụ thể từng luồng cross-module đang dùng gRPC/Kafka/view (đọc `plugin.json cross_plugin_reads/cross_plugin_writes`, `TypedQueryExecutor`, `CrossPluginWrite*`, form→employee, attendance→employee/org, document-template→employee/form/workflow, inventory→catalog/org, workflow/notification/scope projection...).
4. Thiết kế **sự kiện/outbox** khi không có Kafka: in-process dispatcher/transactional outbox + consumer in-process, hoặc bỏ nếu không cần; đảm bảo không bắt buộc container Kafka để khởi động/chạy luồng chính. Nêu rõ cache invalidation Redis pub/sub giữ nguyên hay thay đổi.

### 2.2. DB thống nhất + RLS + legacy migration (AC-S22-03)

Hiện trạng: Core migrations V1–V11 trong `src/backend/src/main/resources/db/migration`; plugin migrations trong `plugins/*/migrations/` (riêng từng module, chạy vào schema tenant-plugin bởi `PluginMigrationExecutor`); bảng plugin hầu hết có `tenant_id`, riêng `catalog_*` cho phép `tenant_id NULL` (system rows); `inventory` + `document-template` đã có RLS, các module khác không; Core dùng `public.op_current_tenant()` đọc GUC `app.current_tenant_id` (fallback `app.tenant_id`) + role `openerp_app` + `SET LOCAL ROLE`; `V11.0.2` tạo views `core_read.*` và control-plane `openerp_meta`.

**Yêu cầu thiết kế:**
1. Chốt schema thống nhất (`public` đề xuất), cơ chế gộp migration Flyway (ví dụ `V12.x` cho module schema, thứ tự từng module, xử lý trùng tên bảng/extension với Core V4/V5 catalog, `down` không chạy, seed data), và RLS: `ENABLE` + `FORCE`, policy `tenant_id = public.op_current_tenant()` (hoặc `app.current_tenant_id`) fail-closed cho mọi bảng tenant (nêu cách xử lý bảng có `tenant_id NULL` như catalog system rows và bảng allowlist platform/job); grants cho `openerp_app`; index/constraint giữ nguyên; test cross-tenant trên PostgreSQL thật.
2. Chốt cách module PUs chạy trên schema thống nhất: giữ PU tên `pu-*` + `TenantSchemaResolver`/`TenantSchemaConnectionProvider` sửa thành schema `public` + đặt GUC `app.current_tenant_id` + role `openerp_app` trong transaction (nêu rõ điều kiện JTA transaction, fail-closed khi thiếu tenant), hoặc phương án khác đơn giản hơn nhưng phải chứng minh RLS áp dụng cho mọi query module. Nêu cách xử lý `TenantSchemaRegistryValidator`, `TenantDatasourceService`, `PluginSchemaBootstrap`, `PluginMigrationExecutor`, `AbstractPuSchema*` và test hiện có.
3. Thiết kế views đọc cross-module (`api_catalog_type_v`, `api_catalog_item_v`, `api_employee_identity_v`, `api_employee_assignment_v`, `api_employee_profile_v`, `api_form_response_v`, `api_form_file_v`, `api_org_branch_v`, `api_org_department_v`, `api_workflow_instance_v`...) trong schema thống nhất, đảm bảo RLS/tenant filter không rò chéo tenant; liệt kê câu lệnh/view cần tạo (hoặc chuyển sang module service in-process).
4. Thiết kế **công cụ migrate dữ liệu legacy** từ `tenant_<id8>_<plugin>` sang schema thống nhất: nguồn ánh xạ tenant từ `tenant_plugins.storage_schema`/registry (không đoán theo `id8`), copy theo cột giao nhau, thêm/giữ `tenant_id`, xử lý xung đột/idempotent, dry-run, backup trước migrate, kiểm chứng số dòng/checksum, không DROP schema cũ ngay (rollback). Chọn dạng triển khai thực thi được trong repo (ví dụ Java CLI/JDBC + SQL test, hoặc script Node/psql) và nêu test fixture trên PostgreSQL thật. Không phụ thuộc tool không có trong môi trường (`psql` host không có; `docker exec openerp-postgres-primary psql` có).
5. Thiết kế bảng `tenant_modules` (DDL, RLS, unique, index, audit) + migration backfill từ `tenant_plugins` ACTIVE (nếu có) + xử lý bảng `plugin_catalog`/`tenant_plugins` cũ (giữ làm lịch sử/read-only hay drop sau verify — ghi rõ).

### 2.3. Bảo mật & module toggle (AC-S22-04)

Hiện trạng: `TenantGucFilter` (AUTHENTICATION+5, blocking) xác thực Bearer, mở JTA transaction, set GUC/role cho mọi path không nằm trong `TenantRequestPolicy` allowlist; `PluginInProcessGateFilter` (PreMatching) xử lý `/api/v1/plugins/runtime/{key}/...`, set request properties `openerp.plugin.inprocess.*` rồi rewrite URI; SDK `InProcessTenantContextFilter` đọc properties đó để điền `TenantContext` (@RequestScoped); SDK `PermissionEnforcementFilter` kiểm `@RequirePermission` theo `TenantContext.user()`; `SecurityContextService.getContext(tenantId,userId)` trả `UserSecurityContext` (RBAC permissions, roleCodes, branchIds...) có cache Redis. Module resources hiện mount trực tiếp `/api/v1/<module>` (vd `/api/v1/org`, `/api/v1/inventory`, `/api/v1/catalog`...), KHÔNG có gate cho path trực tiếp; plugin UIs gọi qua prefix `/api/v1/plugins/runtime/<key>/api/v1/...`.

**Yêu cầu thiết kế:**
1. Luồng request module trực tiếp: xác thực JWT (Core `AccessTokenVerifier`), mở transaction + GUC/role (`TenantGucFilter` hiện có hoặc filter mới), nạp `TenantContext` SDK từ `SecurityContextService` (permissions/roles/branchIds) **không tin header client**, kiểm `tenant_modules` module đang bật (mã lỗi chuẩn `UPPER_SNAKE_CASE`, ví dụ `MODULE_DISABLED_FOR_TENANT`), giữ `@RequirePermission` trên module resource, giữ allowlist public (kiosk public session, form public, signed document verify, avatar GET...) và không mở lỗ hổng tenant/platform. Nêu rõ filter/priority/order, class mới/sửa, và cách clear context.
2. `ModuleRegistry` trong code: liệt kê 10 module (key, tên/i18n key, mô tả, dependency, permissions đầy đủ từ `plugin.json` hiện tại, platform desktop/mobile, screens/contributions UI tĩnh, default enabled, thứ tự menu); nêu cơ chế seed permission vào bảng Core (`permissions`/role defaults) và audit khi bật/tắt module.
3. API contract: endpoints mới (đề xuất `GET /api/v1/modules` / `/api/v1/modules/ui-manifest` cho tenant đã đăng nhập; `GET/PUT` platform admin `/api/v1/platform/modules`; tenant admin toggle nếu có; response đúng 4 khuôn mẫu `ApiResponse`/code/params, permission, tenant, audit, error codes, ví dụ payload); danh sách endpoint plugin cũ bị xóa/retired (`/api/v1/plugins/...`: ui-manifest, session-token, runtime, tenant/plugins*, platform/plugins*, credentials, operations, public-session giữ/đổi, entity-registry/ui-slots...), ảnh hưởng frontend/kiosk/scripts. Quy định module tắt: chặn API 403 `MODULE_DISABLED_FOR_TENANT`, ẩn/khóa UI, giữ dữ liệu; bật lại phục hồi.

### 2.4. Frontend một web app (AC-S22-05)

Hiện trạng: `src/frontend/web` (`angular.json` có project `web` + 10 project `*-plugin` build ra `plugins/<key>/src/main/resources/META-INF/resources/`), `@shared/plugin-host` (`PluginHostService`: lấy `/api/v1/plugins/ui-manifest`, xin `/api/v1/plugins/session-token`, map `/plugins-runtime/...` → `/api/v1/plugins/runtime/...` kèm `plugin_token`), `plugin-screen-host.component.ts`, `settings-layout.component.ts` menu từ plugin manifest, `plugin-marketplace`, platform plugin screens, credentials; plugin UIs gọi API prefix `/api/v1/plugins/runtime/<key>/api/v1/...` (14 file service chính), `@shared/services/catalog.service.ts`, `auth-header.interceptor.ts`, public kiosk tải script runtime; mobile `catalog.page.ts` cũng dùng runtime/session-token.

**Yêu cầu thiết kế:**
1. Pipeline build một web app duy nhất: script/build step build 10 module UI + web, copy bundle + i18n vào `dist/web/browser/modules/<key>/...` (hoặc cách tương đương same-origin), entry `/modules/<key>/main.js`; asset/i18n serving (web app/nginx); xử lý output hiện có ở `plugins/*/src/main/resources/META-INF/resources` và working tree Sprint 13 không bị ghi đè sai.
2. Contract manifest tĩnh/thay thế: giữ route `/apps/:key` (và `/settings/apps/:key`, `/platform/apps/:key`, public kiosk/form routes) hoặc route mới — nêu rõ; bỏ `/api/v1/plugins/ui-manifest`, `/api/v1/plugins/session-token`, `/api/v1/plugins/runtime/*`, `plugin_token`; manifest lấy từ `ModuleRegistry` (API `/api/v1/modules/ui-manifest` hoặc registry tĩnh build-time); sửa `PluginHostService`/host component/interceptor/plugin UIs/mobile/shared services sang API trực tiếp `/api/v1/...`; xóa/ẩn/repurpose màn hình plugin marketplace, platform plugins, plugin credentials thành **màn hình quản trị module** (hoặc danh sách module tối giản) — nêu rõ component/route/i18n key/stable ID (`module-admin-*`), Desktop 1280px + Mobile 390×844, shared table/data-view standards; giữ slot contributions (bell, menu items, print actions, settings tabs) qua manifest tĩnh; 100% i18n, Zero-Emoji, stable ID.
3. Danh sách file frontend phải sửa/xóa (module web services, shared, web features, mobile, angular.json, nginx config) và tiêu chí build (`npm run web:build`), browser check 0 `console.error`, 10 module screen Desktop/Mobile.

### 2.5. Hạ tầng SME (AC-S22-07)

- `docker-compose.yml` hiện có nhiều service/profile; onprem compose 4 container + proxy TLS optional đã có; onprem install script phức tạp; `src/backend/Dockerfile` copy chỉ `src/backend` (sau monolith cần build context gồm modules + Core; hoặc dùng backend lib jars); `deployments/docker/Dockerfile.{backend,web}`; `deployments/onprem/backend-bundle`, `scripts/onprem/build-*`, `deployments/k8s/plugin-gateway`.
- **Yêu cầu:** chốt compose mặc định 4 service (`postgres`, `redis`, `backend`, `web`; proxy/TLS optional), 1 lệnh cài/chạy từ repo sạch sau khi có image (ghi lệnh cụ thể, `scripts/run.mjs`, Makefile, package.json), RAM/khởi động mục tiêu + cách đo, healthcheck, backup/restore/doctor trên topology mới (thay `deployments/onprem` nếu cần), xóa `docker-compose.plugin-gateway.yml`, `deployments/k8s/plugin-gateway`, cập nhật `deployments/k8s/base` (backend/web images, không cần plugin), bỏ build plugin images; cập nhật Dockerfiles multi-stage cho monolith. Không yêu cầu Kafka/Mongo/MinIO/read-replica/PgBouncer/ClamAV/registry/Vault cho luồng mặc định.

### 2.6. Tài liệu/rules cần cập nhật (AC-S22-08)

Architect đề xuất danh sách sửa chính xác cho:
- `AGENTS.md` (Ranh giới Core vs Plugins → Core vs Business Modules; Tech Stack bỏ MongoDB/Kafka bắt buộc, bỏ Read-Replicas mặc định; điều cấm #4/#6/#24/#25 liên quan plugin/gRPC/Kafka/schema tenant-plugin → quy tắc monolith mới; stable ID prefix module; shared UI giữ).
- `.agents/rules/agent_architect.md` (Core minimal invariant + module boundary, bỏ plugin manifest/schema/gRPC/Kafka, Entity Registry monolith), `agent_developer.md` (giao tiếp liên module in-process, không REST/gRPC/Kafka liên module; test; package), `agent_qa.md` (nếu cần), `ui_ux_standards.md` (mục 8.6 Plugin WC/MF & Shadow DOM → Module UI host), `api_standards.md` (nếu cần), `agent_pm.md`/`core_sdlc.md`/`sdlc_process.md` (nếu thuật ngữ plugin), skill `sdlc-workflow` (nếu cần).
- `docs/system/architecture/SYSTEM_BLUEPRINT.md` viết lại theo Modular Monolith SME (sơ đồ, ranh giới Core/module, DB/RLS, module registry, UI, hạ tầng); `docs/README.md`; `docs/08_developer_guides/*` (00_READING_GUIDE, 01_project_walkthrough, coding_standards, create_new_plugin_guide → create_new_module_guide, plugin_web_packaging_guide, plugin_db_direct_access_guide, shared_ui_contribution_guide, inventory/document_template/office guides nếu liên quan); `docs/07_deployment_guides/*` (local_setup, docker, onpremise, k8s, plugin guides); `docs/06_user_guides/sprint_22_modular_monolith_user_guide.md` mới + cập nhật guides liên quan.
- Ghi rõ: chỉ cập nhật sau khi có ADR + nguồn người dùng 2026-12-17; link/ID/anchor phải qua `check-docs`; không xóa lịch sử sprint cũ.

## 3. Đầu ra bắt buộc (deliverables)

| Artifact | ID | Nội dung bắt buộc |
| :--- | :--- | :--- |
| SOL | SOL-S22-001 1.0 | Phương án chọn/bị loại (modular monolith in-process vs giữ plugin vs microservices), trade-off, roadmap chuyển đổi theo wave, rủi ro, rollback, truy vết AC-S22-01…10 |
| ADR-001 | ADR-S22-001 1.0 | Quyết định supersede kiến trúc plugin/microservice; danh sách điều khoản AGENTS/rules/blueprint bị thay thế/giữ; nguồn người dùng 2026-12-17; hệ quả |
| ADR-002 | ADR-S22-002 1.0 | Cấu trúc module monolith: build một artifact, package/module boundary, in-process data access, cross-module in-process, bỏ gRPC/Kafka/outbox Kafka, Entity Registry; map file/class xóa/sửa chính xác |
| ADR-003 | ADR-S22-003 1.0 | Schema thống nhất + RLS + PU/GUC + migration Flyway + legacy schema migration + backup/rollback + `tenant_modules` DDL/tương thích |
| ADR-004 | ADR-S22-004 1.0 | Một web app + module UI same-origin/static registry + bỏ plugin token/runtime gateway/UI manifest động + module admin UI + mobile |
| ADR-005 | ADR-S22-005 1.0 | ModuleRegistry + tenant_modules + API/permission/audit/toggle/default dependency |
| DES-ARCH | DES-ARCH-S22-001 1.0 | Luồng runtime monolith: boot, request module (JWT→tenant/GUC→TenantContext→module enabled→permission→service→PU), cross-module flow, public flow, failure isolation, xóa gRPC/Kafka/gateway, config keys, sequence diagram, file map |
| DES-DB | DES-DB-S22-001 1.0 | Schema/table/column/constraint/index/RLS/role/grants; consolidated Flyway migration plan; view definitions; `tenant_modules`; legacy migration algorithm + dry-run/checksum/rollback; Entity Registry field changes; truy vết AC-S22-03 |
| DES-API | DES-API-S22-001 1.0 | REST API module registry/toggle/ui-manifest (method/path/auth/permission/tenant/request/response 4 khuôn mẫu/code/error/side effects/audit/ví dụ); danh sách endpoint plugin cũ bị xóa/retired; API contract module ↔ FE |
| DES-UI | DES-UI-S22-001 1.0 | Sơ đồ web app một artifact, pipeline build, route map (giữ `/apps/:key`...), manifest tĩnh/registry, slot contributions, module admin screen (IDs ổn định, i18n, shared table/data-view, Desktop/Mobile), danh sách file sửa/xóa, tiêu chí browser |
| DELIVERY | DELIVERY-S22-001 1.0 | Tóm tắt quyết định, rủi ro, câu hỏi mở, danh sách work package đề xuất cho Developer (W1..Wn) kèm file scope/dependency, xác nhận đã self-review, kiểm tra `check-docs` |

**Yêu cầu chất lượng:** mọi tài liệu có metadata bảng đầu trang đúng chuẩn, ID khớp tên file, ngôn ngữ tiếng Việt rõ ràng, phân biệt Quy định/Đã triển khai/Đã kiểm chứng/Đề xuất/Chưa kiểm chứng; không bịa bằng chứng test đã chạy. Sau khi viết xong chạy `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_22_modular_monolith` và sửa tới 0 lỗi.

## 4. Kiểm tra và vấn đề còn lại

| Lệnh/bước/môi trường | Kết quả thực tế | Evidence |
| :--- | :--- | :--- |
| Đọc CONF/ANL/BENCH/RAW + source baseline | Bắt đầu | — |
| Viết SOL/ADR/DES/DELIVERY | Not Run | Chưa có |
| `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_22_modular_monolith` | Not Run | Chạy sau khi viết |

**Quy tắc bắt buộc:** không code trong bước này; không tự sửa `AGENTS.md`/rules; nếu phát hiện rủi ro không thể thiết kế trong phạm vi Sprint 22, ghi rõ trong DELIVERY/DES và báo PM (kèm đề xuất xử lý) thay vì bỏ qua. Trả về PM báo cáo ngắn: file đã tạo, quyết định chính, work package đề xuất, rủi ro/câu hỏi, kết quả check-docs.

## 5. Phản hồi người nhận

| Người nhận | Ngày | Accepted/Returned | Lý do/hành động |
| :--- | :--- | :--- | :--- |
| `sdlc-architect` | — | Pending | — |
