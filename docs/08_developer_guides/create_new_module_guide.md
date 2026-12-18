| Thuộc tính | Giá trị |
| :--- | :--- |
| ID / loại / phạm vi | DEV-MODULE-001 / Developer guide / Modular Monolith SME — tạo hoặc mở rộng module nghiệp vụ in-process |
| Trạng thái / phiên bản / cập nhật | Draft (kiến trúc đích theo ADR-S22-001 1.0; code Sprint 22 đang triển khai — chưa QA Pass) / 1.0 / 2026-12-17 |
| Owner / reviewer | `sdlc-ba` soạn theo ADR/DES-S22-001 / `sdlc-architect` (thiết kế), `sdlc-pm` đối soát; Self-reviewed, chưa có reviewer độc lập |
| Đầu vào | [ADR-S22-001](../sprints/sprint_22_modular_monolith/05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md)…[ADR-S22-005](../sprints/sprint_22_modular_monolith/05_solutions/06_ADR-S22-005_module_registry_toggle_and_permissions.md) 1.0; [DES-ARCH-S22-001](../sprints/sprint_22_modular_monolith/06_designs/architecture/01_DES-ARCH-S22-001_modular_monolith_runtime.md) · [DES-DB-S22-001](../sprints/sprint_22_modular_monolith/06_designs/db/01_DES-DB-S22-001_unified_schema_rls_legacy_migration.md) · [DES-API-S22-001](../sprints/sprint_22_modular_monolith/06_designs/api/01_DES-API-S22-001_module_registry_and_module_api_contract.md) · [DES-UI-S22-001](../sprints/sprint_22_modular_monolith/06_designs/ui/01_DES-UI-S22-001_single_web_app_module_integration.md) 1.0; [DELIVERY-S22-001](../sprints/sprint_22_modular_monolith/05_solutions/07_DELIVERY-S22-001_architect_delivery.md) 1.0 |
| Đọc trước / đọc tiếp | [Coding standards](coding_standards.md) · [Reading guide](00_READING_GUIDE.md) / [Shared UI guide](shared_ui_contribution_guide.md) · [Local setup](../07_deployment_guides/local_setup_guide.md) |

# Hướng Dẫn Tạo Module Nghiệp Vụ Trong Modular Monolith

> **Thay thế [create_new_plugin_guide.md](create_new_plugin_guide.md) (Superseded).** Từ Sprint 22 (2026-12-17), open-erp là **Modular Monolith SME**: một backend Quarkus chứa Core + 10 module nghiệp vụ in-process, một web dist same-origin, một PostgreSQL schema `public` + `tenant_id` + RLS fail-closed, một Redis. Không còn `plugin.json` runtime, plugin lifecycle (install/enable/disable/upgrade/uninstall/rollback), plugin container/deployer, `src/plugin-gateway`, gRPC data plane, Kafka bắt buộc, mTLS plugin cert, schema `tenant_<id8>_<plugin>` hay `plugin_token`. Thư mục `plugins/` và package `com.vn9melody.openerp.plugins.*` là **tên legacy được giữ trong Sprint 22** (ADR-S22-002 D-010); tên artifact `plugin-sdk`/`plugin-persistence-spi` cũng giữ tạm (D-011).
>
> Tài liệu này là **Chỉ định cho Developer** dựa trên DES-S22-001; code Sprint 22 đang được triển khai (W1–W10), chưa có kết quả test/QA. Khi nhận item, đối chiếu lại source/contract thực tế theo [agent_collaboration.md](../../.agents/rules/agent_collaboration.md).

## 1. Kết quả sau khi đọc

Bạn tạo được một module nghiệp vụ mới chạy **in-process** trong backend Quarkus duy nhất, có ranh giới `api/` rõ ràng, bảng trong schema `public` với RLS fail-closed, migration Flyway một nguồn, đăng ký `ModuleRegistry` + `@RegisterEntity`, có permission/bật-tắt theo tenant, bundle UI tĩnh same-origin và test PostgreSQL + Redis thật — **không** tạo manifest/deployer/container/gRPC.

## 2. Thành phần bắt buộc của một module

Ví dụ với module `plugins/<key>` (key ví dụ `inventory` — mô hình thực tế của 10 module hiện có: `catalog`, `org-structure`, `employee`, `form`, `workflow`, `attendance`, `document-template`, `in-app-notification`, `office-webapp`, `inventory`):

```
plugins/<artifact>/                      # Maven library (classifier=lib) — "module source root" (tên legacy)
├── pom.xml                              # phụ thuộc plugin-sdk + plugin-persistence-spi; KHÔNG JDBC riêng/application.properties runtime
├── src/main/java/com/vn9melody/openerp/plugins/<pkg>/
│   ├── api/                             # Hợp đồng công bố: interface CDI, DTO record, enum domain/error — module khác CHỈ được import package này
│   ├── entity/                          # @Entity + @Table/@Column + @RegisterEntity(moduleKey="<key>", schema="public", ...)
│   ├── repository/                      # PanacheRepositoryBase<Entity, UUID> + @PersistenceUnit("pu-<key>")
│   ├── service/                         # Nghiệp vụ + impl các interface api; @ApplicationScoped; stateless theo request
│   ├── resource/                        # JAX-RS @Path("/api/v1/<module-path>"); @RequirePermission; trả 4 khuôn mẫu
│   ├── tenancy/                         # *PuSchemaConnectionResolver / *PuSchemaTenantResolver extends AbstractPuSchema* (moduleKey)
│   └── data/ (nếu cần)                  # typed local (không gọi gateway/PluginDbClient/credential)
├── src/test/java/...                    # JUnit 5 + RestAssured trên PostgreSQL + Redis thật (không H2, không mock repo luồng chính)
└── web/                                 # Angular 22 custom element (screen/contribution); build về dist/modules/<key>
```

- **Không tạo** `plugin.json`, `migrations/` riêng đọc runtime, `deploy/Dockerfile` plugin, `ui_manifest` runtime, `plugin.data.*`/`plugin.db.*`/`plugin_token`/`plugin.status`… Các file lịch sử trong `plugins/*` cũ giữ nguyên tới khi refactor sau cửa sổ rollback (không xóa trong Sprint 22 nếu chỉ phục vụ lịch sử; không đọc lúc runtime).
- `plugins/pom.xml` là reactor Maven; `src/backend/pom.xml` phụ thuộc từng module `com.vn9melody.openerp.plugins:plugin-<artifact>:1.0.0:lib` (classifier `lib` loại `application.properties`/`META-INF/resources`). Build: `mvn -f plugins/pom.xml -DskipTests install` rồi `mvn -f src/backend/pom.xml -DskipTests package` (hoặc `node scripts/build-backend-monolith.mjs`).

## 3. Các bước thêm module mới (theo DES-S22-001)

### Bước 1 — Đăng ký module tĩnh trong Core (`ModuleRegistry`)

Trong `src/backend/src/main/java/com/vn9melody/openerp/core/module/`:

1. Thêm giá trị vào enum `ModuleKey` (`catalog`, `org-structure`, `employee`, `form`, `workflow`, `attendance`, `document-template`, `in-app-notification`, `office-webapp`, `inventory` hiện có; key mới dạng `^[a-z0-9][a-z0-9-]{0,62}$`) và đồng bộ enum/union TypeScript `src/frontend/shared/module-host/module-key.ts`.
2. Thêm `ModuleDescriptor` trong `ModuleRegistry`: `key`, `nameKey`, `descriptionKey` (i18n `MODULE_<KEY>_NAME/DESCRIPTION`), `version`, `dependencies` (`List<ModuleKey>`), `permissions`, `platforms` (`desktop`/`mobile`), `defaultEnabled`, `order`, `screens`, `contributions`, `eventSubscriptions`.
3. Khai báo permission dạng `domain:resource:action` (ví dụ `inventory:warehouse:read`) — `ModulePermissionSeeder` startup sẽ upsert vào `permissions` + gán `TENANT_OWNER`/`TENANT_ADMIN` (và role defaults nếu có) idempotent; mã Core `core:module:read`/`core:module:manage` đã có. Không hardcode text tiếng Việt; mọi `descriptionKey` phải có trong `vi.json`/`en.json`.
4. Khai báo screens/contributions tĩnh: route `/apps/<key>`, `titleKey`, `permission`, `order`, `renderMode: WEB_COMPONENT`, tag custom element `op-*`, `entry: /modules/<key>/main.js`, `platforms`; slot Core hợp lệ: `core.layout.header.actions`, `core.layout.user-menu.items`, `core.document.print-actions`, `core.settings.system.tabs`, `core.settings.sections`, `core.dashboard.widgets`.
5. `ModuleAccessFilter` map resource theo **package** `com.vn9melody.openerp.plugins.<pkg>.resource` → `ModuleKey` (qua `ModuleRegistry.moduleForPackage`); nếu package resource khác quy ước, khai báo mapping tường minh. Không cần thêm route/orchestration khác cho toggle.
6. API/UI quản trị và `tenant_modules` dùng chung: không tạo bảng module catalog riêng; `tenant_modules` được backfill/onboarding `enableDefaults` cho tenant mới.

### Bước 2 — Bảng dữ liệu, migration V12 và RLS

1. Viết DDL bảng module trong `src/backend/src/main/resources/db/migration/V12.x` (một nguồn duy nhất; không tạo migration đọc runtime theo tenant). Với 10 module hiện có, V12.1–V12.10 đã gộp 108 bảng; module mới thêm file mới **V12.13+** (hoặc V13+ sau Sprint 22) — **không sửa** migration đã áp dụng.
2. Quy tắc bảng: mọi bảng dữ liệu tenant có `tenant_id UUID NOT NULL` (trường hợp dòng hệ thống nullable phải được phê duyệt tường minh trong DES-DB và có policy riêng); bật `ENABLE` + `FORCE ROW LEVEL SECURITY`; policy fail-closed `tenant_id = public.op_current_tenant()` (ví dụ):
   ```sql
   ALTER TABLE public.<table> ENABLE ROW LEVEL SECURITY;
   ALTER TABLE public.<table> FORCE ROW LEVEL SECURITY;
   CREATE POLICY pol_<table>_tenant ON public.<table>
       FOR ALL USING (tenant_id = public.op_current_tenant())
       WITH CHECK (tenant_id = public.op_current_tenant());
   ```
   Bổ sung kiểm tra invariant vào migration (fail nếu bảng tenant thiếu RLS/policy) và `GRANT SELECT, INSERT, UPDATE, DELETE ON public.<table> TO openerp_app`. Không dùng role/schema riêng cho module; role runtime chung `openerp_app` (`NOSUPERUSER`/`NOBYPASSRLS`/không owner).
3. Nếu cần view báo cáo/tương thích `api_<name>_v`: tạo với `security_barrier = true, security_invoker = true` + predicate `tenant_id = public.op_current_tenant()` và `GRANT SELECT ... TO openerp_app`; không grant bảng gốc; module không bắt buộc dùng view vì giao tiếp chuẩn là `api` in-process.
4. Dữ liệu legacy `tenant_<id8>_<plugin>` (nếu có) không copy tay: bổ sung/ dùng `LegacySchemaMigrator` (`tools/legacy`) theo mapping ledger `tenant_plugins` và chạy `npm run sme:migrate-legacy` (dry-run/apply/verify/rollback, backup bắt buộc); không drop schema cũ.

### Bước 3 — Entity/Repository type-safe, PU `pu-<key>` và Entity Registry

1. Entity JPA dùng `@Entity` + `@Table(name = "...")` + `@Column(name = "...")` cố định trong `plugins/<pkg>/entity/`; không khai báo bảng/cột bằng chuỗi cho data access, không SQL builder/query descriptor/`queryPage` string-based, không map key `ResponseKey` cho data access; predicate động là bound parameter; query động dùng JPQL named/typed hoặc CriteriaQuery.
2. Annotation `@RegisterEntity(moduleKey = "<key>", schema = "public", table = "...", fields = {...}, publicFields = {...}, relations = {...}, repositorySignature = "...")` cho **mọi** entity module (thay `pluginId`/`schemaPattern` cũ). `EntityRegistryService` quét Jandex startup và upsert `sys_entity_registry(module_key, plugin_id, table_or_collection, schema_definition)`; thiếu annotation → test/registry fail.
3. Repository `interface XRepository extends PanacheRepositoryBase<X, UUID>` gắn `@PersistenceUnit("pu-<key>")`. Thêm cấu hình PU trong `src/backend/src/main/resources/application.properties` (một nguồn; không dùng datasource riêng):
   ```properties
   quarkus.hibernate-orm."pu-<key>".datasource=<default>
   quarkus.hibernate-orm."pu-<key>".multitenant=DATABASE
   quarkus.hibernate-orm."pu-<key>".packages=com.vn9melody.openerp.plugins.<pkg>.entity
   ```
4. Tạo subclass tenancy `@ApplicationScoped @PersistenceUnitExtension("pu-<key>")` extends `AbstractPuSchemaConnectionResolver`/`AbstractPuSchemaTenantResolver` với `super("<key>")`. Base SPI trả schema `public` và connection provider đặt GUC `app.current_tenant_id`/`app.tenant_id` + `SET LOCAL ROLE openerp_app` **bắt buộc trong JTA transaction**; gọi repository ngoài transaction/thiếu tenant → fail-closed. Không fallback schema `tenant_*`.
5. Dữ liệu tenant luôn lấy từ `TenantContext`/`TenantJpaContext` (request-scoped, lấy từ token đã xác thực); không nhận `tenant_id` từ body/query/header; không static/singleton giữ tenant context.

### Bước 4 — Package `api`, giao tiếp in-process và outbox

1. Phạm vi công bố nằm trong `plugins/<pkg>/api/`: interface CDI (`@ApplicationScoped` impl ở `service/`), DTO `record` định kiểu mạnh (`@JsonProperty` snake_case), enum domain/error, kiểu phân trang `PageRequest`/`PageResult`. **Không** trả `@Entity` qua API; module khác/Core chỉ được import package `api/` (và `plugin.sdk.*`, `plugin.spi.*`, `core.api.*`/Core public API được duyệt).
2. Đồng bộ đọc/ghi: gọi trực tiếp bean `api` trong cùng transaction JTA (cùng GUC tenant). Ghi chéo idempotent (inbox typed của module đích theo `idempotencyKey`); nếu module đích tắt (`TenantModuleService.isEnabled(tenantId, targetKey) == false`) → fail-closed `ApiException` `403 MODULE_DISABLED_FOR_TENANT`/mã nghiệp vụ theo DES-API. Không tạo REST client/`HttpClient` nào giữa module hoặc module→Core; không gọi `/api/v1/internal/**` mang dữ liệu.
3. Bất đồng bộ: `ModuleEventPublisher.publish(ModuleDomainEvent)` ghi `module_outbox_events` trong cùng transaction (`event_id` deterministic, unique `(tenant_id, event_id)`, `event_type`, `source_module`, `entity`, `aggregate_id`, `payload` JSONB); sau commit `ModuleEventDispatcher`/`ModuleEventRelayJob` giao tới các `ModuleEventHandler` CDI đăng ký (idempotent theo `event_id`, backoff/`max-attempts` cấu hình `openerp.module-events.*`). Subscriber khai báo trong `ModuleRegistry.eventSubscriptions`. Không Kafka/proto `EventDeliveryEnvelope`; module bỏ qua an toàn khi module đích tắt/không có handler.
4. Core → module: Core định nghĩa port `com.vn9melody.openerp.core.api.port.*` (ví dụ `OnboardingNotificationPort`, `DocumentVerifyPort`), module implement bean CDI; Core inject `Instance<Port>`, module tắt xử lý fail-closed/no-op theo nghiệp vụ. Module → Core: dùng `IamDirectoryApi`, `ScopeProjectionService`, `TenantContext`, `AuditRecorder`, `TenantModuleService.isEnabled(...)`.
5. Không import `com.vn9melody.openerp.plugins.<other>.(entity|repository|service|resource|data|tenancy).*`, không import `modules.plugin.*`, `modules.eventhub.*`, `io.quarkus.grpc.*`, `org.apache.kafka.*`; test kiến trúc Jandex `ModuleBoundaryArchitectureTest` chặn hồi quy (không thêm ArchUnit).

### Bước 5 — Resource, API contract và permission

1. Resource đặt `@Path("/api/v1/<module-path>")` (giữ đúng prefix module hiện có: catalog `/api/v1/catalog`, org `/api/v1/org`, employee `/api/v1/employee`, form `/api/v1/form`, workflow `/api/v1/workflow`, attendance `/api/v1/attendance`, doctpl `/api/v1/doctpl`, notification `/api/v1/in-app-notification`, office `/api/v1/office`, inventory `/api/v1/inventory`); không chứa logic nghiệp vụ; gọi `service`.
2. Mọi response đúng 4 khuôn mẫu tại [api_standards.md](../../.agents/rules/api_standards.md): Single `{ success, code, message, params, data }`; Paginated `{ items, page, size, total_items, total_pages }`; List `{ items }`; Error `{ success:false, code, message, params, errors:[{field,code,params}], timestamp }`; `code` `UPPER_SNAKE_CASE`, message tiếng Anh kỹ thuật, i18n key `vi.json`/`en.json` cho FE; DTO `record`, `ResponseKey` cho payload key (không cho data access), enum Java ↔ TS 1-1.
3. Gắn `@RequirePermission("<domain>:<resource>:<action>")` cho mọi endpoint bảo vệ; permission khai báo ở `ModuleRegistry` + seed `ModulePermissionSeeder`. Thiếu quyền → `403 IAM_PERMISSION_DENIED_FUNCTIONAL` (`params.permission`); module tắt do `ModuleAccessFilter` chặn trước khi vào resource (`403 MODULE_DISABLED_FOR_TENANT`).
4. Endpoint công khai (form public, kiosk, signed document) phải có annotation `@PublicModuleEndpoint`, nhận `Authorization: Bearer` token `type=PUBLIC_SURFACE` (do `POST /api/v1/public/session/form`/`kiosk` cấp 15 phút; `scope_ref` kiểm theo path/service), không `@RequirePermission`; không đọc `plugin_token`; token hết hạn 401, sai scope/module 403 `PUBLIC_SURFACE_SCOPE_FORBIDDEN`. Không thêm endpoint dưới `/api/v1/plugins/**` hay `/api/v1/internal/**`.
5. Audit thao tác quan trọng bằng `AuditRecorder` (action/resourceType/result/details dùng `ResponseKey`, không PII/secret); log không chứa token/secret/form payload.

### Bước 6 — UI module trong một web dist

1. Tạo project Angular trong `angular.json` (kiểu hiện có `*-plugin`) với `sourceRoot: ../../../plugins/<module>/web/src`, entry custom element `op-*`, output `dist/modules/<key>` (**không** ghi vào `plugins/*/src/main/resources/META-INF/resources`). `scripts/build-web-sme.mjs` build app web + 10 module rồi gom vào một `dist/web/browser/modules/<key>/main.js` (cập nhật mapping `MAPPING` + kiểm tra đủ 10/10 `main.js`).
2. Module UI gọi API trực tiếp `/api/v1/<module-path>` qua `ApiService`/`HttpClient` của `@shared`; **không** dùng native `fetch()`, không `plugin_token`, không import `@shared/plugin-host` (dùng `@shared/module-host`); segment/service trùng lặp nhóm đưa vào `@shared` trước.
3. Contribution/slot/route khai báo tĩnh trong `ModuleRegistry` (không `plugin.json.ui_manifest`); route `/apps/:moduleKey` giữ deep link; module tắt → ẩn menu/route, empty `MODULE_SCREEN_DISABLED` (ID `module-screen-disabled`), không `console.error`.
4. Tuân thủ UI standards: 100% component tách `.html` riêng; 100% i18n (`vi.json`/`en.json`, kể cả placeholder/tooltip/aria-label/enum status/params), Zero-Emoji; `ColorVariant`/`SizeVariant`/`ShapeVariant` từ `@shared/enums`; high-density/sharp; anti-modal + route-driven state (tab/filter/sort/page/drawer lên URL 2 chiều); Data View/Table `@shared` sticky header/footer, filter/sort/ẩn-hiện & đổi thứ tự cột/số hàng/trang, context menu chuột phải + fallback mobile ≥40px; stable ID `<module>-<screen>-<element>[-<key>]` (màn hình admin `module-admin-*`/`platform-modules-*`/`platform-tenant-modules-*`, host `module-screen-*`); component dùng chung nhận `inputId`/`buttonId`/`panelId`/`tableId` (cấm input tên `id`). **Không viết `.spec.ts`**.
5. Mobile Ionic: dùng cùng API + bundle tĩnh theo `moduleAssetsBaseUrl`, không `plugin_token`/session-token/runtime.

### Bước 7 — Test và kiểm chứng

| Hạng mục | Yêu cầu |
| :--- | :--- |
| Unit/Integration backend | JUnit 5 + RestAssured trên **PostgreSQL thật** (`openerp_test`) + **Redis thật** (index `/1`); cấm H2/in-memory mock DB cho luồng chính; không mock repo cho luồng chính. |
| RLS / tenant | Test role `openerp_app` không GUC → 0 dòng/insert bị từ chối; tenant A không thấy/sửa được dữ liệu tenant B; PU `pu-<key>` ngoài transaction fail-closed; `tenant_modules` tenant isolation. |
| Module registry/toggle | Danh sách module/permission khớp `ModuleRegistry`; bật/tắt permission + dependency 409 + idempotent + audit; module tắt API 403 `MODULE_DISABLED_FOR_TENANT`, bật lại dữ liệu còn nguyên. |
| Cross-module | Gọi `api` in-process trong transaction; outbox publish + `dispatcher.drainOnce()` idempotent (drain 2 lần chỉ 1 instance); module đích tắt → fail-closed. |
| Ranh giới | `ModuleBoundaryArchitectureTest` PASS: 0 import chéo entity/repository/service, 0 `@GrpcService`/`ManagedChannel`/`KafkaProducer`/`KafkaConsumer`, mọi `@Entity` có `@RegisterEntity(moduleKey)`. |
| Build | `mvn -f plugins/pom.xml -DskipTests install`; `mvn -f src/backend/pom.xml test`; `npm run web:build` (script `scripts/build-web-sme.mjs`) tạo đủ 10 `modules/<key>/main.js`; `npm run i18n:check:strict`; không ghi vào `plugins/*/src/main/resources/META-INF/resources`. |
| Hạ tầng SME | `npm run sme:up` (4 container healthy), `npm run sme:doctor`, backup/restore; `npm run sme:migrate-legacy -- --mode dry-run` nếu có dữ liệu legacy. Trạng thái thực tế ghi theo `TR-S22-001`. |

## 4. Những thứ KHÔNG được tạo (Superseded)

| Không tạo/không dùng | Thay thế |
| :--- | :--- |
| `plugin.json` schema 2.2, `ui_manifest` runtime, `plugin.json.migrations[].checksum` | `ModuleRegistry` tĩnh trong Core; metadata UI tĩnh; Flyway `db/migration` |
| Plugin lifecycle API/service (`install/enable/disable/upgrade/uninstall/rollback`), artifact upload, `plugin_catalog`/`plugin_versions`/`tenant_plugins` ghi/đọc runtime | `tenant_modules` + `ModuleRegistry` + API `/api/v1/tenant/modules`, `/api/v1/platform/modules`; bảng `plugin_*`/`tenant_plugins` giữ lịch sử read-only |
| `deploy/Dockerfile`, image/OCI registry, mTLS cert, `src/plugin-gateway`, `PluginDataGatewayClient`, `PluginDataClient`/`PluginDbClient` credential | Một backend artifact (`deployments/docker/Dockerfile.backend`); cross-module CDI `api` + outbox |
| `cross_plugin_v1.proto`, `@GrpcService`, `ManagedChannel`, Kafka producer/consumer/relay | In-process `api` + `module_outbox_events` + dispatcher; Kafka chỉ extras tùy chọn |
| Schema `tenant_<id8>_<plugin>`, role `<schema>_owner/_app/_backup`, `SET LOCAL search_path`, PU datasource riêng | Schema `public` + RLS fail-closed + role `openerp_app` + PU `pu-<key>` trỏ `<default>` + GUC/role transaction-local |
| `plugin_token`, `/api/v1/plugins/ui-manifest`, `/api/v1/plugins/session-token`, `/api/v1/plugins/runtime/*`, `@shared/plugin-host`, Module Federation loader | `GET /api/v1/modules/ui-manifest`, `/modules/<key>/main.js`, `@shared/module-host`, Public surface Bearer `/api/v1/public/session/{form,kiosk}` |
| `plugin.json`/migration plugin riêng, CLI `@open-erp/cli` tạo plugin container (lịch sử Sprint 06/21) | Module Maven lib trong reactor `plugins/` + `src/backend`; hướng dẫn này |

## 5. Tham chiếu

- [ADR-S22-001](../sprints/sprint_22_modular_monolith/05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md) · [ADR-S22-002](../sprints/sprint_22_modular_monolith/05_solutions/03_ADR-S22-002_module_structure_and_inprocess_boundaries.md) (cấu trúc module, ranh giới, X1–X15, danh sách xóa) · [ADR-S22-003](../sprints/sprint_22_modular_monolith/05_solutions/04_ADR-S22-003_unified_schema_rls_and_legacy_migration.md) · [ADR-S22-004](../sprints/sprint_22_modular_monolith/05_solutions/05_ADR-S22-004_single_web_app_and_module_ui.md) · [ADR-S22-005](../sprints/sprint_22_modular_monolith/05_solutions/06_ADR-S22-005_module_registry_toggle_and_permissions.md)
- [DES-ARCH-S22-001](../sprints/sprint_22_modular_monolith/06_designs/architecture/01_DES-ARCH-S22-001_modular_monolith_runtime.md) · [DES-DB-S22-001](../sprints/sprint_22_modular_monolith/06_designs/db/01_DES-DB-S22-001_unified_schema_rls_legacy_migration.md) · [DES-API-S22-001](../sprints/sprint_22_modular_monolith/06_designs/api/01_DES-API-S22-001_module_registry_and_module_api_contract.md) · [DES-UI-S22-001](../sprints/sprint_22_modular_monolith/06_designs/ui/01_DES-UI-S22-001_single_web_app_module_integration.md) · [DELIVERY-S22-001](../sprints/sprint_22_modular_monolith/05_solutions/07_DELIVERY-S22-001_architect_delivery.md)
- Guide liên quan: [coding_standards.md](coding_standards.md) · [shared_ui_contribution_guide.md](shared_ui_contribution_guide.md) · [01_project_walkthrough.md](01_project_walkthrough.md) · [local_setup_guide.md](../07_deployment_guides/local_setup_guide.md) · [onpremise_deployment_guide.md](../07_deployment_guides/onpremise_deployment_guide.md) · [SYSTEM_BLUEPRINT.md](../system/architecture/SYSTEM_BLUEPRINT.md)
- Guide cũ (Superseded, giữ lịch sử): [create_new_plugin_guide.md](create_new_plugin_guide.md) · [plugin_web_packaging_guide.md](plugin_web_packaging_guide.md) · [plugin_db_direct_access_guide.md](plugin_db_direct_access_guide.md) · [onprem_bundle_build.md](onprem_bundle_build.md)
