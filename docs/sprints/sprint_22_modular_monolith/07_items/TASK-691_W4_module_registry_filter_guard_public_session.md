# TASK-691 — W4 — ModuleRegistry, tenant_modules, ModuleAccessFilter, security chain, toggle API tenant/platform, permission seed/audit, public session API

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-691 / Task / Sprint 22 (`sprint_22_modular_monolith`) |
| Trạng thái / phiên bản / severity | **Done** — QA TR-S22-001 1.3 PASS (2026-12-18); PM DoD REV-S22-001 1.1 PASS — đủ điều kiện đóng Sprint theo DoD gate (Customer acceptance/A-S22/Q-S22 Pending; còn BUG-712 Low Reopened → Sprint 23) / 0.3 / **High** |
| Owner / reviewer | `sdlc-developer` / `sdlc-architect` (design), `sdlc-qa` (kiểm chứng sản phẩm), `sdlc-pm` (index/gate) |
| Đầu vào | [CONF-S22-001](../04_confirmation/01_CONF-S22-001_sprint_22_scope_and_ac.md) 1.0; [SOL-S22-001](../05_solutions/01_SOL-S22-001_modular_monolith_solution.md) 1.0; [ADR-S22-001](../05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md) 1.0; [ADR-S22-002](../05_solutions/03_ADR-S22-002_module_structure_and_inprocess_boundaries.md) 1.0; [ADR-S22-003](../05_solutions/04_ADR-S22-003_unified_schema_rls_and_legacy_migration.md) 1.0; [ADR-S22-004](../05_solutions/05_ADR-S22-004_single_web_app_and_module_ui.md) 1.0; [ADR-S22-005](../05_solutions/06_ADR-S22-005_module_registry_toggle_and_permissions.md) 1.0; [DELIVERY-S22-001](../05_solutions/07_DELIVERY-S22-001_architect_delivery.md) 1.0; DES-ARCH/DB/API/UI-S22-001 1.0 |
| AC liên quan | AC-S22-04, AC-S22-05, AC-S22-09 |
| depends_on / blocks | TASK-688, TASK-689, TASK-690 / TASK-692, TASK-693, TASK-694, TASK-695 |
| Write scope | `src/backend/.../core/module/**`, `core/security/{PublicSurface*,TenantGucFilter,TenantRequestPolicy,AccessTokenVerifier,JwtTokenService}.java`, resources `/api/v1/modules`, `/api/v1/tenant/modules`, `/api/v1/platform/modules`, SDK runtime, test module/API/public session |
| Baseline | HEAD `453e9017` + working tree 111 file Sprint 13 chưa commit — **không revert/ghi đè**; không commit/push |

## 1. Mục tiêu và phạm vi

W4 — ModuleRegistry, tenant_modules, ModuleAccessFilter, security chain, toggle API tenant/platform, permission seed/audit, public session API

Chi tiết cách triển khai/kiểm chứng: xem work package tương ứng tại [DELIVERY-S22-001 §4](../05_solutions/07_DELIVERY-S22-001_architect_delivery.md) và các DES/ADR liên quan. Không tự mở rộng scope hoặc đổi contract dùng chung; nếu phát hiện sai lệch contract báo PM trước khi tích hợp.

## 2. Bàn giao / bằng chứng cần có

| Hạng mục | Yêu cầu |
| :--- | :--- |
| Code/docs | Trong write scope; không chạm file ngoài scope; không revert thay đổi Sprint 13 |
| Kiểm chứng | Lệnh build/test đã chạy + kết quả thật (PostgreSQL + Redis thật, không H2; không `.spec.ts`); lỗi/blocker ghi rõ, không báo PASS khống |
| Handoff | Ghi file đã sửa/tạo, lệnh đã/chưa chạy, rủi ro, việc tiếp; item chuyển In Review/Testing kèm bằng chứng |


## 3.1 Kết quả triển khai (W4-base — Developer bàn giao 2026-12-17)

### Đã hoàn thành (nền tảng W4)
- `core/module`: `ModuleKey` (10 module key), `ModulePlatform`, `TenantModuleStatus`, `ModuleSource`, `ModuleRegistry` (đủ 10 descriptor: version/order/platforms/dependencies/94 permission module + 2 core permission, screens/menu children inventory, contributions, static entry `/modules/<key>/main.js`, employee entry `?isolation=shadow`), `ModuleDescriptor`, `ModuleScreenDefinition`, `ModuleContributionDefinition`, `TenantModule` entity (`tenant_modules`), `TenantModuleRepository`, `TenantModuleService` (list, status map, enableDefaults missing-only, setStatus dependency/version/idempotent/audit, counts cho setup), `ModuleRequestValidator`, `ModulePermissionSeeder` (startup idempotent seed 96 permission + grant roles), `ModuleAccessFilter` (priority `AUTHENTICATION+10`, package→module, kiểm `tenant_modules` ACTIVE fail-closed 403 `MODULE_DISABLED_FOR_TENANT`, nạp SDK `TenantContext` từ `SecurityContextService`, nhánh public surface + `@PublicModuleEndpoint` + platform system route).
- API:
  - `GET /api/v1/modules` (List 10 module theo tenant), `GET /api/v1/modules/ui-manifest?platform=desktop|mobile` (manifest tĩnh đúng contract W7: `contract_version`, `modules`, `screens`, `slots`; entry `/modules/<key>/main.js`; additive `children/icon/itemId/isolation`; Cache-Control no-store).
  - `GET /api/v1/tenant/modules` (`core:module:read`), `PUT /api/v1/tenant/modules/{moduleKey}` (`core:module:manage`; 404 module, 400 validation, 409 dependency/version, idempotent, audit `TENANT_MODULE`).
  - `GET /api/v1/platform/modules`, `GET /api/v1/platform/tenants/{tenantId}/modules`, `PUT /api/v1/platform/tenants/{tenantId}/modules/{moduleKey}` (PlatformRoleRequiredFilter, source `PLATFORM`, audit prefix `PLATFORM_`).
  - `POST /api/v1/public/session/form` + `/kiosk` (validate slug/device, rate limit Redis theo IP, tenant ACTIVE + module ACTIVE, JWT `type=PUBLIC_SURFACE` TTL 900s, `scope_ref` = form slug/device code); `GET /api/v1/public/document-verify/{token}` (anonymous, rate limit, `TenantGucTransaction`, kiểm `tenant_modules` document-template ACTIVE, gọi `DocumentVerifyPort`); `GET /public/forms/{tenantSlug}/{formSlug}` (HTML nạp `/modules/form/main.js` + CSS, gọi `/api/v1/public/session/form`).
- `core/security`: `RequestProperties`, `JwtTokenService.generatePublicSurfaceToken`, `AccessTokenVerifier.tryVerifyPublicSurface`, `TenantRequestPolicy` (allowlist mới; bỏ route plugin runtime; thêm `public/forms`, `PLATFORM_MODULE_PATHS` catalog system), `TenantGucFilter` nhánh public surface/platform system/tenant token (bỏ in-process dispatch), `PublicSurfaceRateLimiter` (Redis), `IamDirectoryPortImpl` (offboarding check/list admin thay gRPC IAM).
- `core/event/ModuleEventPublisherImpl` ghi `module_outbox_events` idempotent theo `(tenant_id, event_id)`; `core/outbox/OutboxEventType/OutboxService` cho email event; `core/cache/*` chuyển từ eventhub.
- Core call-site cập nhật: `TenantOnboardingService`/`SetupResource` gọi `TenantModuleService.enableDefaults`; `DeploymentStateService.status()` lấy counts từ `TenantModuleService`; `PlatformTenantService` bỏ plugin entitlement sync nhưng giữ `allowed_plugins` cho FE; `SampleRecordService`/`FirstRunBootstrap` bỏ plugin allowlist/catalog cũ. Route `/api/v1/plugins/**` cũ đã bị xóa (404) do xóa resource/controller W3.
- Test mới: `core/module/ModuleRegistryTest.java` (10 module, 96 permission, dependency, static entry/screens/contributions, ErrorCode/ResponseKey contract); `core/module/ModuleFoundationIntegrationTest.java` (boot 10 PU + Entity Registry + seed permission; API modules/ui-manifest; toggle dependency/access gate + inventory API 403/200; public form session).

### Bằng chứng kiểm chứng thật (PostgreSQL 16 + Redis thật, không H2/mock DB)
- `mvn -o -f plugins/pom.xml install -DskipTests` → **BUILD SUCCESS** (13/13, 02:49 min).
- `mvn -o -f src/backend/pom.xml test-compile` → **BUILD SUCCESS** (14.063 s).
- `mvn -o -f src/backend/pom.xml -DskipTests package` → **BUILD SUCCESS** (54.061 s); `quarkus-app` chứa đủ 10 module lib jar.
- `mvn -o -f src/backend/pom.xml test -Dtest=ModuleRegistryTest,ResponseKeyParityTest,ErrorCodeContractTest` → **14/14 PASS** (ModuleRegistryTest 5/5).
- DB sạch `openerp_test_s22_w4` (Flyway V1..V12 từ đầu) rồi chạy lại trên code cuối: `mvn -o -f src/backend/pom.xml test -Dtest=ModuleFoundationIntegrationTest -Dquarkus.datasource.jdbc.url=jdbc:postgresql://localhost:5432/openerp_test_s22_w4` → **4/4 PASS** (33.96 s lần cuối): boot 10 PU, Entity Registry đủ entity module schema `public`, 96 permission seed, GET /api/v1/modules 10 module + ui-manifest, PUT tenant modules dependency 409 / disable inventory → GET inventory 403 `MODULE_DISABLED_FOR_TENANT` → enable → 200 `INV_WAREHOUSE_LIST_SUCCESS`, public form session 200.
- `... -Dtest=TenantGucFilterApiTest -Dquarkus.datasource.jdbc.url=...openerp_test_s22_w4` → **6/6 PASS** (GUC, `openerp_app`, fail-closed thiếu tenant).
- Chưa chạy: full `mvn test`; test riêng cho platform module API (`GET/PUT /api/v1/platform/modules`, tenant modules dưới platform token), kiosk session, public document verify, 429 rate limit, token hết hạn/sai module 403, RLS A/B `tenant_modules` trên PG thật trong lượt này (W1 đã phủ RLS schema).

### Việc còn lại (chuyển W4 hoàn chỉnh / W5 / W6 / W8 / W10)
- **W4 còn lại:** `public_surface_sessions` persistence (xem §3.3) hoặc Architect chốt stateless JWT; test platform module API + audit row + `expected_version` conflict; test `PublicSurfaceSession` kiosk, rate-limit 429, scope mismatch 403, module tắt 404; rà `@Path` các module còn lại (Q-ARCH-01) — hiện map package→module cho 10 module, 3 nhóm public path đã allowlist.
- **W5:** port `api`/typed repositories cho X1–X15, outbox dispatcher/relay drain `module_outbox_events`, thay các adapter/default tạm (catalog/employee/workflow/form/doctpl/...); workflow SLA job in-process.
- **W6:** kiosk flow, public form HTML/flow, public document verify end-to-end, `SignedDocumentResource` chốt tenant Bearer vs public theo Q-S22-09, bỏ mọi `plugin_token`/legacy còn lại (main hiện 0 `plugin_token`).
- **W8/W10:** module admin UI; chạy full test suite + browser E2E; xử lý log boot metadata Hibernate (TASK-689 §3.2).

## 3.2 Ghi chú vận hành / rủi ro
- Public session hiện là JWT stateless: không ghi bảng session, thu hồi session chỉ phụ thuộc TTL/khóa bí mật; nếu cần revoke tức thời phải bổ sung bảng/lưu trạng thái ở W6.
- `TenantGucFilter` mở JTA tx theo request và commit/rollback trong `ContainerResponseFilter`; các endpoint Core allowlist (`/api/v1/auth`, `/api/v1/platform`, `/api/v1/setup`...) tự quản lý tx như cũ; cần QA regression các luồng auth/platform/setup.
- `ModuleAccessFilter` map module theo package `com.vn9melody.openerp.plugins.<pkg>`; nếu thêm resource mới ngoài 10 package phải cập nhật `ModuleRegistry`/allowlist (Q-ARCH-01).
- Một số API platform setup vẫn giữ field/status cũ (`plugins.pending`, `/api/v1/setup/plugins/retry`, `allowed_plugins`) để không phá FE W7; W8/W-DOC cần thống nhất contract mới.
- Boot log Hibernate metadata probe 10 PU ghi `ERROR` (TASK-689 §3.2) — chưa chặn boot/test, cần Architect/QA xác nhận.

## 3.3 Sai lệch thiết kế đã phát hiện (báo PM/Architect)
1. **`public_surface_sessions` không tồn tại trong V12:** DES/ADR và DELIVERY W4 yêu cầu tạo `public_surface_sessions` trong `TenantGucTransaction`, nhưng 13 migration V12 (W1/TASK-688) không định nghĩa bảng này; chỉ có bảng legacy `plugin_public_sessions` (V7.0.8, không có `module_key`/`scope_ref`). Do ràng buộc không sửa V12 (checksum Flyway), W4-base dự phòng phát hành JWT `PUBLIC_SURFACE` stateless 15 phút (không ghi DB), vẫn kiểm chữ ký/hạn/module_key/`scope_ref`/`tenant_modules` ACTIVE trên mọi request. Cần Architect/PM quyết định: chấp nhận stateless cho Sprint 22 (ghi rủi ro) hay bổ sung migration mới ngoài V12 ở W6.
2. **`SignedDocumentResource`:** giữ `@PublicModuleEndpoint` và path `/api/v1/doctpl/signed-documents/**` trong `PUBLIC_MODULE_PATHS` để không phá hành vi cũ; W6 chốt lại theo Q-S22-09 (tenant Bearer nội bộ vs public token).
3. **Chuyển nhóm code:** `PublicSurfaceSessionResource`, `PublicDocumentVerifyResource`, `PublicFormPageResource`, `PublicSurfaceRateLimiter`, `IamDirectoryPortImpl` đặt trong `core/publicapi`/`core/security`; `ModuleRegistry`/Dtos tách package theo DES-API (tên lớp khớp design, một số helper bổ sung `ModuleRequestValidator`).
4. **Tương thích FE:** giữ `/api/v1/setup/plugins/retry`, JSON `status.plugins` và `allowed_plugins`; `PUT /api/v1/platform/tenants/{id}/modules/{key}` bổ sung route platform chi tiết cạnh route cũ (frontend platform drawer hiện vẫn đọc `allowed_plugins`).
5. **Lỗi boot Hibernate:** 10 PU `multitenant=DATABASE` dùng SPI provider fail-closed nên metadata probe lúc boot bị từ chối và Hibernate log ERROR; chưa tìm được config Quarkus 3.15 tắt probe (`allow_jdbc_metadata_access` bị Quarkus override), cần Architect chốt cách xử lý.
6. **PM decision bổ sung (2026-12-17, READ-S22-001 1.3 §9.2):** D-S22-PM-01 **chấp nhận public session stateless JWT `PUBLIC_SURFACE` 15 phút** cho Sprint 22 (không thêm bảng `public_surface_sessions`, V12 giữ freeze). D-S22-PM-02 **chấp nhận log Hibernate metadata probe ERROR** là known limitation (app boot + test PASS; QA xác nhận health). Phần W4 còn lại (test platform toggle/audit/`expected_version`, public session kiosk/rate-limit/scope mismatch/module tắt, `SignedDocumentResource` theo Q-S22-09) được giao cùng gói W5+W6 (TASK-692/693); item này giữ **In Review (một phần)** cho tới khi W5+W6 đóng.

## 3. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-17 | PM tạo file item từ reservation Sprint 22 + work package của DELIVERY-S22-001; giao Developer/BA/QA | DELIVERY-S22-001 §4; READ-S22-001 1.1 |
| 0.2 | 2026-12-17 | Developer bàn giao phần nền tảng W4-base: ModuleRegistry/tenant_modules/service/filter/permission seeder/audit, API modules+ui-manifest+tenant/platform toggle, public session/document-verify/form page, bỏ route plugin cũ; build/package/test PASS; ghi sai lệch `public_surface_sessions` + việc còn lại W4/W5/W6/W8/W10 | `plugins install` SUCCESS; `package` SUCCESS; 14 unit + 4 integration + 6 GUC tests PASS; PM work order W4-base |

## Cập nhật trạng thái (PM, 2026-12-18)

- QA `TR-S22-001` 1.3 **PASS** (0 Critical/High; AC-S22-01…10 10/10 Pass; còn `BUG-712` Low Reopened → Sprint 23/backlog; F-09 Blocked baseline BUG-186; QR valid Not Run browser) và PM DoD `REV-S22-001` 1.1 **PASS — đủ điều kiện đóng Sprint theo DoD gate**; chuyển trạng thái item sang **Done**. Nghiệm thu người dùng/khách hàng và xác nhận `A-S22-01…10`/`Q-S22-01…13` vẫn **Pending** (PM không tự ký thay); chưa commit/push (HEAD `453e9017`).
