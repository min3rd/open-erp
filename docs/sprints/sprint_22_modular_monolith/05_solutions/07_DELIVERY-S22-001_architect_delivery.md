# DELIVERY-S22-001 — Architect Delivery: Thiết Kế Modular Monolith SME & Work Packages

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | DELIVERY-S22-001 / Handoff kiến trúc & delivery / Sprint 22 (`sprint_22_modular_monolith`) |
| Trạng thái / phiên bản / cập nhật | Draft — Self-reviewed / 1.0 / 2026-12-17 |
| Owner / reviewer | `sdlc-architect` / Chưa review độc lập bởi người khác; PM kiểm gate 05–06; người dùng xác nhận giả định Pending |
| Work order | [HANDOFF-S22-002](./00_HANDOFF-S22-002_sdlc_architect_work_order.md) 1.0 |
| Đầu vào | [CONF-S22-001](../04_confirmation/01_CONF-S22-001_sprint_22_scope_and_ac.md) 1.0; [SOL-S22-001](./01_SOL-S22-001_modular_monolith_solution.md) 1.0; [ADR-S22-001](./02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md)…[ADR-S22-005](./06_ADR-S22-005_module_registry_toggle_and_permissions.md) 1.0; [DES-ARCH-S22-001](../06_designs/architecture/01_DES-ARCH-S22-001_modular_monolith_runtime.md); [DES-DB-S22-001](../06_designs/db/01_DES-DB-S22-001_unified_schema_rls_legacy_migration.md); [DES-API-S22-001](../06_designs/api/01_DES-API-S22-001_module_registry_and_module_api_contract.md); [DES-UI-S22-001](../06_designs/ui/01_DES-UI-S22-001_single_web_app_module_integration.md) |
| Baseline | Branch `feat/sprint-13-plugin-inventory`, HEAD `453e9017`; 111 file working tree Sprint 13 **không revert**; PostgreSQL `openerp_test`/`openerp_read` + Redis chạy sẵn |

**Lịch sử phiên bản**

| Phiên bản | Ngày | Người thực hiện | Nội dung |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-17 | `sdlc-architect` | Bàn giao PM: 11 artifact, quyết định, rủi ro/câu hỏi, work package W1–W10, danh sách docs/rules đề xuất, kết quả check-docs |

## 1. Tóm tắt & trạng thái

- **Đã làm:** hoàn thành bước 05–06 theo write scope HANDOFF-S22-002: 1 SOL, 5 ADR, 4 DES (ARCH/DB/API/UI), 1 DELIVERY. Toàn bộ thiết kế dựa trên source baseline đã kiểm tra (filter/PU resolver/migration/plugin runtime/cross-module call-site/frontend/plugin host/compose/deploy). Không sửa code, không sửa `AGENTS.md`/rules/blueprint/guides/sprint khác, không commit/push.
- **Chưa làm / thuộc gate sau:** DEV triển khai W1–W10 (chưa có dòng code nào); PM mở item `FEAT-77+`/`TASK-688+`/`REFACTOR-14+` sau DES; cập nhật AGENTS/rules/blueprint/guides do PM/BA thực hiện theo đề xuất §5; QA kiểm chứng theo bước 08.
- **Trạng thái gate 05–06:** `Self-reviewed` — chưa có review độc lập và chưa có nguồn người dùng xác nhận các giả định A-S22-01…10. Không tuyên bố `DES Approved`/`CONF Approved`.
- **Giả định/câu hỏi Pending (giữ nguyên theo CONF):** A-S22-01…10, Q-S22-01…13 vẫn Pending chờ người dùng; thiết kế dùng mặc định CONF §6–7 làm baseline. Không phát hiện giả định nào không khả thi buộc đổi scope; các điểm cần người dùng/PM chốt ghi §3.2.

## 2. Artifact đã tạo & quyết định chính

### 2.1. File đã tạo (tất cả trong `docs/sprints/sprint_22_modular_monolith/`)

| File | ID | Nội dung chính |
| :--- | :--- | :--- |
| `05_solutions/01_SOL-S22-001_modular_monolith_solution.md` | SOL-S22-001 1.0 | So sánh 3 phương án, chọn modular monolith in-process; roadmap wave; rủi ro R-S22-01…12; truy vết AC-S22-01…10 |
| `05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md` | ADR-S22-001 1.0 | Supersede kiến trúc plugin/microservice; bảng điều khoản AGENTS/rules/blueprint bị thay thế/giữ |
| `05_solutions/03_ADR-S22-002_module_structure_and_inprocess_boundaries.md` | ADR-S22-002 1.0 | Build 1 artifact; ranh giới module; in-process thay gRPC/Kafka; danh sách xóa/sửa; outbox/dispatcher; X1–X15 |
| `05_solutions/04_ADR-S22-003_unified_schema_rls_and_legacy_migration.md` | ADR-S22-003 1.0 | Schema `public`, RLS fail-closed, V12 migration, PU/GUC/role, view, Entity Registry, migrator legacy, backup/rollback |
| `05_solutions/05_ADR-S22-004_single_web_app_and_module_ui.md` | ADR-S22-004 1.0 | Một dist web + 10 module UI `/modules/<key>/main.js`; bỏ plugin host/token/gateway; route; public/kiosk; mobile; module admin tối giản |
| `05_solutions/06_ADR-S22-005_module_registry_toggle_and_permissions.md` | ADR-S22-005 1.0 | `ModuleRegistry` 10 module; 94+2 permission; UI manifest tĩnh; `tenant_modules`; API/permission/audit/toggle/dependency; filter chain |
| `05_solutions/07_DELIVERY-S22-001_architect_delivery.md` | DELIVERY-S22-001 1.0 | File này |
| `06_designs/architecture/01_DES-ARCH-S22-001_modular_monolith_runtime.md` | DES-ARCH-S22-001 1.0 | Boot, request flow, ModuleAccessFilter, public surface, platform flow, cross-module/outbox, config keys, hạ tầng container, failure isolation |
| `06_designs/db/01_DES-DB-S22-001_unified_schema_rls_legacy_migration.md` | DES-DB-S22-001 1.0 | DDL V12, function/role/RLS, invariant check, spec PU/GUC, Entity Registry, view `api_*_v`, migrator CLI + thuật toán + test PG thật |
| `06_designs/api/01_DES-API-S22-001_module_registry_and_module_api_contract.md` | DES-API-S22-001 1.0 | 9 endpoint mới + public session; 4 khuôn mẫu; code/params/errors; audit; DTO/ResponseKey/enum; route xóa; port nội bộ; public surface |
| `06_designs/ui/01_DES-UI-S22-001_single_web_app_module_integration.md` | DES-UI-S22-001 1.0 | Build 1 dist, mapping 10 project, route/host/shared, module admin UI (ID/i18n/URL state/context menu/Desktop-Mobile), tiêu chí browser |

### 2.2. Quyết định kiến trúc chính (chốt cho Developer)

| # | Quyết định | Nơi ghi |
| :--- | :--- | :--- |
| D1 | Một Quarkus fast-jar (`src/backend`) phụ thuộc Core + 10 `plugin-*-lib` (gồm `inventory`); giữ thư mục `plugins/` và package `com.vn9melody.openerp.plugins.*` trong Sprint 22 (legacy names); tên artifact `plugin-sdk`/`plugin-persistence-spi` giữ nhưng rút gọn | ADR-002, DES-ARCH §2 |
| D2 | Xóa `src/plugin-gateway`, plugin lifecycle/deployer/OCI/gRPC/kafka, plugin runtime/UI backend, `modules/eventhub`; bỏ `quarkus-grpc` + `quarkus-kafka-client`; giữ Redis (session/cache/lock/pub-sub) | ADR-002 §2.6, DES-ARCH §5 |
| D3 | Giao tiếp cross-module **in-process** qua interface `api` trong cùng JTA transaction; sự kiện bất đồng bộ qua `module_outbox_events` + `ModuleEventDispatcher`/`ModuleEventRelayJob` + `ModuleEventHandler` CDI (không Kafka, không REST/gRPC nội bộ); test kiến trúc Jandex chặn import chéo entity/repo/service | ADR-002 §2.5, DES-ARCH §4, DES-API §6.2 |
| D4 | Một schema `public` + `tenant_id` + ENABLE/FORCE RLS fail-closed mọi bảng module; `op_current_tenant()` + `op_is_system_tenant()`; role runtime `openerp_app` + GUC transaction-local; V12.0–V12.12 gộp migrations; 4 bảng catalog nullable có policy riêng | ADR-003, DES-DB §3–§6 |
| D5 | Giữ 10 PU `pu-*` (`datasource=<default>`, `multitenant=DATABASE`) nhưng resolver trả schema `public`; connection provider đặt GUC + `SET LOCAL ROLE openerp_app` **bắt buộc trong JTA transaction**, fail-closed thiếu tenant/tx; không fallback schema `tenant_*` | ADR-003 §2.4, DES-DB §4 |
| D6 | `ModuleRegistry` tĩnh trong Core (10 module, 94 permission module + 2 `core:module:*`, dependency đúng `plugin.json`, screens/slots tĩnh); `tenant_modules` (ACTIVE/INACTIVE, unique tenant+module, RLS, backfill V12.12 mặc định ACTIVE); bật/tắt có dependency check 409, permission, audit, idempotent; `ModuleAccessFilter` (AUTH+10) kiểm package→module, `tenant_modules`, nạp SDK `TenantContext` từ `SecurityContextService`, 403 `MODULE_DISABLED_FOR_TENANT` | ADR-005, DES-ARCH §3.1, DES-API §3–§5 |
| D7 | Bỏ `/api/v1/plugins/**` runtime/session/ui-manifest, `plugin_token`; public dùng **Public surface Bearer** (JWT `type=PUBLIC_SURFACE`, 15 phút) cấp qua `POST /api/v1/public/session/form` và `/kiosk`; manifest từ `GET /api/v1/modules/ui-manifest` (static từ `ModuleRegistry`) | ADR-004, DES-API §7 |
| D8 | Một web dist: app web + 10 module bundle tại `/modules/<key>/main.js`; `angular.json` 10 project ghi `dist/modules/<key>` (không ghi vào `plugins/*/META-INF/resources`); `scripts/build-web-sme.mjs`; `@shared/module-host` thay `@shared/plugin-host`; module admin `/settings/modules` + `/platform/modules` + `module-switch-list` tenant detail dùng shared Data View, stable ID `module-admin-*`, i18n, Drawer route `?drawer=toggle&module=<key>` | ADR-004, DES-UI §2–§8 |
| D9 | Công cụ migrate legacy: Java/JDBC CLI `LegacySchemaMigrator` (chạy từ fast-jar classpath) + wrapper `scripts/sme/migrate-legacy-schema.mjs`; mapping theo `tenant_plugins.storage_schema`; dry-run/apply/verify/rollback; fail-closed schema conflict/orphan/unknown table/column/tenant mismatch; copy theo thứ tự FK, `ON CONFLICT DO NOTHING`, verify count+md5 checksum, idempotent, không drop schema cũ; test PostgreSQL thật | ADR-003 §2.7, DES-DB §9 |
| D10 | Hạ tầng SME mặc định **4 container** (`postgres-primary`, `redis`, `backend`, `web`), 1 lệnh `npm run sme:up`/`make up`; dịch vụ nặng chuyển `docker-compose.extras.yml`; backup/restore/doctor `scripts/sme/*`; Dockerfile multi-stage context repo root; nginx proxy `/api/` + static `/modules/`; K8s base bỏ plugin-gateway, pgbouncer optional; mặc định storage `LocalObjectStorage` + volume, mail mock cho SME | DES-ARCH §7 |

## 3. Rủi ro & câu hỏi mở

### 3.1. Rủi ro kỹ thuật (chuyển từ SOL §5, cần PM/QA theo dõi)

| Mã | Rủi ro | Mức | Giảm thiểu / kiểm chứng |
| :--- | :--- | :--- | :--- |
| R-S22-01 | Migration V12 chép 108 bảng + trigger/index từ 10 module dễ sai sót | Cao | Sao chép theo từng module, test boot Flyway từ DB rỗng + so schema/constraint; V12.11 invariant fail migration nếu thiếu RLS |
| R-S22-02 | `TenantSchemaConnectionProvider` đặt GUC/role sai thời điểm (ngoài JTA tx, connection pool reuse) gây rò tenant hoặc mất RLS | Cao | Chỉ dùng trong transaction; fail-closed khi autocommit; test JDBC role `openerp_app` không GUC + GUC tenant A/B trên `pu-*`; `supportsAggressiveRelease=false` |
| R-S22-03 | Bỏ gRPC/Kafka nhưng sót call-site (X1–X15, Core job, 66 test cũ) | Cao | W3/W5/W10 rà grep 0 `@GrpcService|ManagedChannel|Kafka|modules.plugin`; compile + full `mvn test` pass |
| R-S22-04 | Module boundary bị phá bằng import chéo trong cùng JVM | Trung bình | `ModuleBoundaryArchitectureTest` Jandex; review PR; module chỉ publish package `api` |
| R-S22-05 | Web build ghi đè/khôi phục 111 file working tree Sprint 13 | Cao | `angular.json` output `dist/modules/<key>`; kiểm `git status --porcelain plugins/*/src/main/resources/META-INF/resources` trước/sau; không chạy script sync cũ |
| R-S22-06 | Public surface token (thay `plugin_token`) hở scope/module | Cao | Token 15 phút, verify type/module/scope trong filter + service; test token form gọi kiosk 403, token hết hạn 401; rate limit Redis |
| R-S22-07 | Legacy migration copy thiếu/sai dữ liệu hoặc chạy khi chưa backup | Cao | Dry-run bắt buộc, backup-confirmed cho apply, verify count+checksum+FK, idempotent, rollback run; test fixture PG thật gồm catalog NULL, trùng id8, schema orphan |
| R-S22-08 | RLS bật cho bảng mới nhưng sót bảng Core-tenancy cũ | Trung bình | V12.11 quét `information_schema.columns` có `tenant_id` + allowlist tường minh; test tenant A/B role `openerp_app` |
| R-S22-09 | Hiệu năng/NFR RAM ≤4GB, ready nhanh chưa đo thực tế | Trung bình | QA đo `docker stats`/startup timer trên 4 vCPU/8GB; ghi số thực vào TR; không hứa trước |
| R-S22-10 | Sửa nhiều file frontend service plugin (14+), inventory đang working tree | Trung bình | Chỉ đổi hằng base URL/import cần thiết; đối chiếu diff inventory trước/sau; test browser 10 module Desktop+Mobile |
| R-S22-11 | Module tắt còn chạy job/outbox/public; dữ liệu bị ẩn nhầm khi bật lại | Trung bình | `ModuleAccessFilter` + service check `isEnabled`; dispatcher kiểm module; test tắt→API 403→bật lại thấy dữ liệu cũ |
| R-S22-12 | Tài liệu/rules cũ mâu thuẫn (còn gRPC/Kafka/plugin schema) gây Dev/QA làm sai | Trung bình | W-DOC cập nhật theo ADR-S22-001 trước/trong W3; không xóa lịch sử sprint cũ |

### 3.2. Câu hỏi/điểm cần PM & người dùng chốt (không bịa câu trả lời)

| Mã | Câu hỏi | Đề xuất mặc định trong thiết kế | Ảnh hưởng nếu khác |
| :--- | :--- | :--- | :--- |
| Q-S22-05 (CONF) | Tenant cũ không có row legacy (hoặc chưa từng dùng plugin) có được bật đủ 10 module mặc định không? | Có — `defaultEnabled=true`; backfill ACTIVE cho tenant không có legacy row; legacy khác ACTIVE → INACTIVE | Nếu chỉ bật module đã dùng → đổi V12.12 + default thành false (ảnh hưởng UI onboarding) |
| Q-S22-06 (CONF) | Dependency của `inventory` khai báo `[]` (đúng `plugin.json`) hay thêm `org-structure/catalog/employee/form/workflow`? | Giữ `[]` đúng manifest Sprint 22; đọc chéo qua port trả rỗng nếu module kia tắt | Nếu khai báo dependency → bật inventory phải bật chuỗi 5 module; sửa `ModuleRegistry` + test |
| Q-S22-07 (CONF) | Giữ tên thư mục `plugins/` + package `plugins.*` trong Sprint 22? | Có (giảm phá vỡ working tree/docs); ghi nợ đổi tên sprint sau | Nếu đổi tên `modules/` ngay → tăng khối lượng W3/W7 và rủi ro conflict Sprint 13 |
| Q-S22-08 (CONF) | Giữ tên artifact `plugin-sdk`/`plugin-persistence-spi`? | Có, rút gọn nội dung | Đổi tên thành `module-sdk` → sửa toàn bộ pom + 10 module |
| Q-S22-09 (CONF) | Có bắt buộc giữ `SignedDocumentResource` anonymous như QR cũ? | Chốt theo DES-API §7.1: `/api/v1/public/document-verify/{token}` là đường công khai giữ anonymous; `SignedDocumentResource` nội bộ dùng tenant Bearer (nếu baseline đang public QR thì QA/PM xác nhận thêm) | Nếu cần QR anonymous trên đường cũ → thêm cơ chế capability token tương tự session |
| Q-S22-10 (CONF) | Có cần màn hình admin module cho platform tenant detail ngay Sprint 22? | Có — `module-switch-list` thay `plugin-switch-list` (DES-UI §5.2) | Nếu không → giảm W8 |
| Q-S22-11 (CONF) | Có bắt buộc migration tool tự rollback từng row hay chỉ restore backup? | Có cả hai: restore backup (chính) + `--mode rollback --run` (xóa row đã copy); không drop schema cũ | Nếu chỉ backup → giảm test rollback |
| Q-S22-12 (CONF) | Môi trường build Docker có mạng tải Maven/npm trong CI không? | Dockerfile multi-stage tải dependency khi build image (giả định có registry/cache); nếu offline cần base image cache riêng | Nếu offline → cần bổ sung bước build host rồi copy jar/dist |
| Q-S22-13 (CONF) | Thời điểm drop schema legacy `tenant_*` và bảng `plugin_*`? | Không drop trong Sprint 22; giữ lịch sử sau cửa sổ rollback; ghi kế hoạch dọn trong deployment guide | Nếu yêu cầu drop ngay → cần backup + verification gate riêng |
| Q-ARCH-01 (mới) | `ModuleAccessFilter` map module theo package — có resource nào thuộc package module nhưng cần public/không tenant context ngoài 3 nhóm public đã liệt kê (`form/public`, `attendance/kiosks`, `doctpl/signed-documents`)? | Chỉ allowlist đúng DES-API §7.1; resource khác yêu cầu tenant token | Developer rà `@Path` trong 10 module trước W4; nếu phát hiện resource lạ báo PM/Architect cập nhật bảng |
| Q-ARCH-02 (mới) | Tên route module thực tế của `in-app-notification`/`employee`/`org-structure` có thể khác bảng ước lượng DES-API §2.1? | `ModuleAccessFilter` map theo **package** nên không phụ thuộc URL; bảng prefix chỉ để tra cứu/FE | Developer xác nhận `@Path` thực tế khi triển khai, sửa bảng trong DES-API nếu cần (qua PM) |

- Các câu hỏi CONF Q-S22-01…04, Q-S22-05…13 khác giữ Pending; thiết kế không tự coi là đã duyệt. PM chuyển nhóm câu hỏi cần người dùng chốt trước W4/W5/W9.

## 4. Work packages cho Developer (W1–W10)

> Quy tắc chung cho mọi WP: **không** revert/ghi đè 111 file working tree Sprint 13; **không** commit/push (chỉ khi người dùng yêu cầu); **không** H2/in-memory thay PostgreSQL/Redis thật; **không** `.spec.ts`; test backend chạy trên DB `openerp_test` + Redis thật; mọi API mới theo 4 khuôn mẫu + `ResponseKey`; mọi UI theo i18n/Zero-Emoji/stable ID/shared component. Sau mỗi WP: `mvn -f src/backend/pom.xml -DskipTests package` (hoặc test scope) + test liên quan PASS; ghi evidence cho QA.
>
> **Thứ tự phụ thuộc tổng quát:** W1 → W2 → W3 → W4 → (W5 ∥ W6) → W7 → W8; W9 chạy song song W3–W4 (không đụng code Java/frontend) và hoàn tất sau W3; W10 sau tất cả. W-DOC (PM/BA) sau khi ADR được chấp nhận, trước/trong W3.

### W1 — Nền tảng DB thống nhất: schema `public`, V12 migration, RLS fail-closed, `tenant_modules`, outbox, view, migrator legacy

- **Mục tiêu:** AC-S22-03 (phần DB), AC-S22-01 (migration 1 nguồn), AC-S22-04 (bảng `tenant_modules`), AC-S22-06 (outbox).
- **Phụ thuộc:** không (bước đầu). **Chặn:** W2, W4, W5.
- **File scope:**
  - Thêm `src/backend/src/main/resources/db/migration/V12.0.0__unified_schema_foundation.sql` … `V12.12.0__tenant_modules_backfill.sql` (13 file, nội dung DES-DB §5–§7; chép từ `plugins/<module>/migrations/*.sql`, bỏ `CREATE SCHEMA`/`search_path` sang `public`, giữ index/constraint/trigger/seed).
  - Thêm `src/backend/src/main/java/com/vn9melody/openerp/tools/legacy/{LegacySchemaMigrator,LegacySchemaMigrationReport,LegacySchemaMigrationException}.java`.
  - Thêm test `src/backend/src/test/java/com/vn9melody/openerp/db/{UnifiedSchemaRlsTest,LegacySchemaMigratorTest}.java` (hoặc package test tương ứng; PostgreSQL `openerp_test` + Redis thật; dùng role `openerp_app` trực tiếp cho RLS test).
  - Có thể thêm helper/test SQL fixture trong `src/backend/src/test/resources/legacy-migration/`.
  - Không sửa `core/tenancy/**` ở WP này (W2); không sửa entity annotation (W2) — riêng V12.0.0 `sys_entity_registry.module_key` làm bây giờ.
- **Việc cụ thể:** triển khai DDL V12.0.0 (`tenant_modules`, `module_outbox_events`, `legacy_migration_runs`, `op_is_system_tenant()`, `sys_entity_registry.module_key` unique); V12.1–V12.10 bảng + trigger/seed; V12.11 bật RLS/FORCE + policy (104 bảng non-null + 4 catalog nullable + 2 bảng mới + document-template policy SYSTEM) + invariant DO block fail nếu thiếu + grant `openerp_app` + view `api_*_v` + revoke `legacy_migration_runs`; V12.12 backfill `tenant_modules`; viết migrator theo DES-DB §9 (9 bước, flags, mapping `LEGACY_PLUGIN_TO_MODULE_KEY`, report JSON không PII) + test.
- **Kiểm chứng:** Flyway migrate từ DB rỗng PASS; `UnifiedSchemaRlsTest` PASS (0 row không GUC, insert chéo tenant rejected, catalog NULL row rules, system tenant GUC, tenant_modules tenant isolation); `LegacySchemaMigratorTest` PASS (dry-run/apply/idempotent/conflict/orphan/id8 trùng/rollback, catalog NULL row); `legacy_migration_runs` chỉ owner truy cập.
- **Rủi ro chính:** R-S22-01, R-S22-07, R-S22-08.

### W2 — PU `pu-*` trên schema `public` + GUC/role, Entity Registry `module_key`, xóa code schema provisioning cũ

- **Mục tiêu:** AC-S22-03 (PU/GUC, Entity Registry), AC-S22-01 (10 PU chạy 1 app).
- **Phụ thuộc:** W1. **Chặn:** W3, W4, W5.
- **File scope:**
  - Sửa `src/backend/src/main/java/com/vn9melody/openerp/core/tenancy/{TenantSchemaResolver,TenantSchemaConnectionProvider,TenantGucTransaction,TenantJpaContext,*PuSchema*Resolver,*PuSchema*ConnectionResolver}.java` và class liên quan trong `core/tenancy/**` (DES-DB §4.1).
  - Sửa `plugins/persistence-spi/src/main/java/**/{TenantSchemaResolver,TenantSchemaTenantResolver,TenantSchemaConnectionProvider,TenantSchemaConnectionResolver,AbstractPuSchema*}.java` (nếu còn dùng) — trả `public`, set GUC + `SET LOCAL ROLE openerp_app`, require active JTA tx, fail-closed.
  - Sửa `src/backend/src/main/resources/application.properties`: 10 PU `quarkus.hibernate-orm."pu-<key>".datasource=<default>`, giữ `multitenant=DATABASE`, `packages=...`; bỏ mọi `quarkus.datasource."<x>-ds"`/`plugin` datasource config; sửa/xóa `modules/plugin/datasource/TenantDatasourceService.java`, `modules/plugin/data/PluginSchemaBootstrap.java`, `PluginMigrationExecutor.java`, `PluginDescriptorRegistry.java`, `core/registry/TenantSchemaRegistryValidator.java`, `SchemaValidatorBridge.java` (nếu tồn tại — xác nhận đường dẫn khi code; ghi trong ADR-002 §2.6).
  - Sửa `plugins/persistence-spi` `@RegisterEntity` (`moduleKey`, `schema default "public"`, bỏ `pluginId`/`schemaPattern`), sửa `src/backend/src/main/java/com/vn9melody/openerp/core/registry/EntityRegistryService.java`, sửa 108 entity annotation trong `plugins/*/src/main/java/**/entity/*.java` (cơ học; giữ `table`, `fields`, `publicFields`, `relations`, `repositorySignature`).
  - Thêm test `core/registry/EntityRegistryModuleTest.java` (mọi `@Entity` có `@RegisterEntity`, registry đủ 10 module, lookup alias).
  - Xóa/sửa test cũ liên quan schema tenant-tenant/plugin (grep `TenantSchemaRegistryValidator`, `PluginSchemaBootstrap`, `parseTenant`, `schemaPattern`, `pluginId`).
- **Việc cụ thể:** resolver trả `"public"` sau validate tenantId + moduleKey regex; connection provider lấy connection từ default datasource, yêu cầu `autoCommit=false` + transaction hoạt động (ném lỗi nếu không) → `TenantGucSupport.applyTenant` + `applyRuntimeRoleIfAvailable`; `TenantGucTransaction.execute` bind `TenantJpaContext` và set GUC/role; bỏ mọi fallback schema không có tenant; `EntityRegistryService` upsert `module_key`, `plugin_id=moduleKey` đồng bộ, `schema_definition` không còn `schema_pattern`.
- **Kiểm chứng:** `mvn -f src/backend/pom.xml test` compile PASS; test gọi repository `pu-inventory` ngoài transaction bị từ chối; trong `TenantGucTransaction` tenant A chỉ thấy dữ liệu A; restart app 10 PU khởi tạo thành công trên schema `public`; `EntityRegistryService` chạy startup không lỗi quyền.
- **Rủi ro chính:** R-S22-02.

### W3 — Backend một artifact: gộp 10 module `lib`, xóa plugin runtime/gateway/gRPC/Kafka/lifecycle, dọn dependency & config

- **Mục tiêu:** AC-S22-01, AC-S22-02.
- **Phụ thuộc:** W1, W2 (có thể làm song song phần build pom sau khi W1 xong; compile cần W2). **Chặn:** W4, W5, W6.
- **File scope:**
  - `src/backend/pom.xml`: thêm dependency `com.vn9melody.openerp:plugin-{catalog,organization,employee,form,workflow,attendance,document-template,in-app-notification,office-webapp,inventory}` classifier `lib` (cùng cách `deployments/onprem/backend-bundle/pom.xml` + thêm `inventory`); bỏ `quarkus-grpc`, `quarkus-kafka-client`, proto generated/plugin-gateway deps; giữ/cập nhật `quarkus.index-dependency` cho 10 jar nếu cần Jandex; giữ JDBC PG, Flyway, Redis, Mailer (mock), Jackson.
  - `plugins/sdk/pom.xml` + source SDK: bỏ `quarkus-grpc`/proto/crossplugin generated; xóa `PluginDb*`, `PluginData*`, `PluginEventPublisher` cũ (thay bằng outbox `ModuleEventPublisher` ở W5 hoặc để W5 thêm mới); giữ runtime `TenantContext`, `PermissionEnforcementFilter`, `@RequirePermission`, thêm `@PublicModuleEndpoint`, `ModuleEventPublisher` facade; bỏ `InProcessTenantContextFilter`, `TenantContextFilter` cũ.
  - `plugins/persistence-spi/**` rút gọn còn resolver SPI + typed repository base dùng chung (bỏ `RegisterEntity` cũ nếu không còn consumer, `schemaPattern`).
  - **Xóa** (theo ADR-002 §2.6, xác nhận đường dẫn thực tế): `src/plugin-gateway/**`; `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/**` (toàn bộ trừ các phần chuyển sang `core/module` — chuyển sang W4/W5 trước khi xóa); `modules/eventhub/**` (chuyển cache/rate-limit sang `core.cache`/`core.security` nếu còn cần); các package/class gRPC/Kafka: `modules/eventhub/crossplugin/**`, `modules/eventhub/grpc/**`, `modules/iam/grpc/**`, `notification/resource/InternalNotificationResource` (gRPC), scope projection gRPC, public document verify gRPC, `modules/eventhub/outbox/**` Kafka relay; `PluginInProcessGateFilter`, `PluginInProcessAssetResource`, `PluginInternalCommandPaths`, `PluginRuntimeGatewayResource`, `PluginRuntimeSessionResource`, `PluginUiManifestResource`, `PluginUiSlotResource`, `PluginPublicSessionResource` (thay bằng public session resource W4/W6), `PluginProvisioningService`, `PluginMigrationExecutor`, deployer/image/OCI/credential classes, `PluginOperationRecoveryJob`, `PluginRoleBackfillJob`, `PluginDbCredentialExpirationJob`, `PluginDbSettingsJob`, `CrossPluginWriteAckTimeoutJob`, `CrossPluginWriteRetryJob`.
  - Sửa các file Core ngoài `modules/plugin` còn tham chiếu `modules.plugin` (~24 file ADR-002 §2.7): `deployment/*`, `SetupResource`, `FirstRunBootstrap`, `iam/AuthService`, `iam/TenantOnboardingService`, `platform/*` controller/service plugin, `notification/*`, `workflow/SlaScan*`, `attendance` ingest call-site, `core/registry/*`, `core/security/*`.
  - `src/backend/src/main/resources/application.properties`: xóa key `quarkus.grpc.*`, `quarkus.kafka.*`, `openerp.plugin.*`, `openerp.crossplugin.*`, `openerp.cross-plugin-write.*`, `openerp.eventhub.*` Kafka; gom cấu hình module từ `plugins/*/src/main/resources/application.properties` vào (key có tiền tố module; xem ADR-002 §2.2); bỏ key `openerp.outbox.*` Kafka; giữ `quarkus.mailer.mock`/storage local.
  - Xóa `src/backend/Dockerfile` cũ (hoặc để lại nhưng không dùng — chọn thay bằng `deployments/docker/Dockerfile.backend` ở W9; không phá build khác), xóa `deployments/onprem/backend-bundle/**`, `deployments/onprem/*` legacy (rà để W9 dọn cùng), `docker-compose.plugin-gateway.yml`, `deployments/k8s/plugin-gateway/**`.
  - Xóa/viết lại test cũ tham chiếu `modules.plugin`/gRPC/Kafka/plugin lifecycle (66 file backend + test plugin) — có thể giao phần test sang W10 nhưng compile test phải xanh sau W3 (xóa test lỗi thời không còn chức năng, giữ/viết lại test cho luồng còn).
  - Rà `plugins/*/pom.xml` bỏ dependency grpc/kafka/SDK cũ nếu có; giữ classifier `lib` loại `application.properties`/`META-INF/resources`.
- **Việc cụ thể:** bảo đảm build reactor đúng thứ tự (`plugins/pom.xml` rồi `src/backend/pom.xml` hoặc `mvn -f plugins/pom.xml install -DskipTests && mvn -f src/backend/pom.xml package`); `src/backend/target/quarkus-app` chứa class 10 module + migration V12 + không còn `plugin-*-lib` thiếu inventory; grep 0 tham chiếu `@GrpcService|ManagedChannel|PluginDataServiceGrpc|Kafka|modules.plugin` trong main (trừ ngoại lệ được ghi chú rõ lý do — không nên còn).
- **Kiểm chứng:** `mvn -f plugins/pom.xml -DskipTests install` PASS; `mvn -f src/backend/pom.xml -DskipTests package` PASS; đếm `jar tf`/`quarkus-app` có class 10 module; boot không cần env Kafka/grpc; grep 0 route `/api/v1/plugins/runtime`, `src/plugin-gateway` không còn.
- **Rủi ro chính:** R-S22-03, R-S22-12.

### W4 — `ModuleRegistry`, `tenant_modules`, `ModuleAccessFilter`, security filter chain, toggle API tenant/platform, permission seed & audit, public surface session API

- **Mục tiêu:** AC-S22-04, một phần AC-S22-05/09.
- **Phụ thuộc:** W1 (bảng), W2 (TenantContext/GUC), W3 (code cũ đã dọn). **Chặn:** W5, W6, W7, W8.
- **File scope:**
  - Thêm `src/backend/src/main/java/com/vn9melody/openerp/core/module/{ModuleKey,ModuleDescriptor,ModuleRegistry,TenantModuleStatus,ModuleSource,TenantModule,TenantModuleRepository,TenantModuleService,ModulePermissionSeeder,ModuleAccessFilter,ModuleDtos}.java` (hoặc tách dto package), `ModuleQueryResource` (`/api/v1/modules`, `/api/v1/modules/ui-manifest`), `TenantModuleResource` (`/api/v1/tenant/modules`), `PlatformModuleResource` (`/api/v1/platform/modules`, `/api/v1/platform/tenants/{tenantId}/modules`).
  - Thêm `core/security/{PublicSurfaceAuthFilter,PublicSurfaceSessionResource,PublicSurfaceRateLimiter,PublicSurfaceSession,PublicSurfaceSessionRepository}.java` (hoặc gộp resource `/api/v1/public/session/{form,kiosk}`); `core/security/AccessTokenVerifier.java` + `JwtTokenService.java` thêm `verifyPublicSurface`/`generatePublicSurfaceToken`.
  - Sửa `core/security/{TenantGucFilter,TenantRequestPolicy}.java`; `core/context/{TenantRequestContext,SecurityContextService}.java`; `core/api/{ApiResponse,ErrorCode,ResponseKey}`; SDK `TenantContext` + `PermissionEnforcementFilter` + (nếu cần) SDK `ErrorCode`/`ResponseKey`; `plugins/sdk/.../runtime/PublicModuleEndpoint.java`.
  - Sửa `plugins/catalog/.../resource/*System*` (platform catalog system path mapping — xác nhận `SYSTEM_CATALOG_PREFIX` hiện tại; không đổi URL ngoài phạm vi) để tương thích GUC system tenant + `ModuleAccessFilter` platform bypass.
  - Sửa Core call-site phụ thuộc `PluginPermissionSeeder`/plugin onboarding (`iam/TenantOnboardingService`, `deployment/*`, `platform/*`) → gọi `ModulePermissionSeeder`, `TenantModuleService.enableDefaults(tenantId)`; xóa/giữ legacy API `/api/v1/tenant/plugins/**`, `/api/v1/platform/plugins/**` (xóa resource/controller plugin cũ; trả 404).
  - Thêm test `core/module/{ModuleRegistryTest,ModuleAccessFilterTest,TenantModuleServiceTest,ModuleAdminApiTest,PublicSurfaceSessionTest}.java` (PostgreSQL `openerp_test` + Redis thật, RestAssured; không H2).
  - Frontend i18n keys/API prefix không thuộc W4 (W7/W8), nhưng `ResponseKey`/DTO contract phải cố định theo DES-API §8.
- **Việc cụ thể:** nhập đủ 10 module metadata + 96 permission từ ADR-005 §3.1–3.3; `ModuleAccessFilter` priority `AUTHENTICATION+10` map package→module, kiểm `tenant_modules` ACTIVE, nạp `TenantContext` từ `SecurityContextService`, public surface token path check + `@PublicModuleEndpoint`, platform catalog system bypass; `TenantGucFilter` nhánh public surface token + platform system tenant GUC; API toggle tenant/platform đúng DES-API §5 (dependency 409, idempotent, `expected_version`, audit); public session endpoints `/api/v1/public/session/form` + `/kiosk` theo DES-API §7.2–7.3 (tạo `public_surface_sessions` trong `TenantGucTransaction`); `ModulePermissionSeeder` startup idempotent + gán `TENANT_OWNER`/`TENANT_ADMIN` cho `core:module:read/manage`; xóa route session-token/runtime/ui-manifest cũ (nếu còn sót sau W3).
- **Kiểm chứng:** `ModuleRegistryTest` (10 module, 96 permission, dependency); `ModuleAdminApiTest` (GET/PUT, 403 permission, 404 module, 409 dependency enable/disable, idempotent, 403 `MODULE_DISABLED_FOR_TENANT`, audit row); `PublicSurfaceSessionTest` (form/kiosk token, scope mismatch 403, rate limit 429, module tắt 404, token hết hạn 401); RLS tenant A/B trên `tenant_modules`; `mvn test` PASS.
- **Rủi ro chính:** R-S22-06, R-S22-11.

### W5 — Cross-module in-process (X1–X15), port `api`, outbox `module_outbox_events` + dispatcher/relay, xóa nốt call-site gRPC/Kafka/view trong module

- **Mục tiêu:** AC-S22-06, AC-S22-01 (module chạy in-process).
- **Phụ thuộc:** W4 (ModuleRegistry, outbox table, TenantContext). Có thể bắt đầu thiết kế interface song song W4 nhưng merge sau W4. **Chặn:** W10 (test E2E).
- **File scope:**
  - Thêm package `api` cho module có consumer: `plugins/{catalog,employee,workflow,form,organization,attendance,document-template,in-app-notification,office-webapp,inventory}/src/main/java/com/vn9melody/openerp/plugins/<x>/api/{*Api,*Command,*View/*`.java` theo DES-API §6.2 (CatalogEntityWriteApi, CatalogReadApi, IamDirectoryApi ở Core, WorkflowTriggerPort, EmployeeDirectoryApi, ScopeProjectionService giữ, OnboardingNotificationPort, DocumentVerifyPort, cùng các port khác phát sinh từ X1–X15 ADR-002 §2.5.2).
  - Thêm `core/api/port/{IamDirectoryApi,OnboardingNotificationPort,DocumentVerifyPort}.java` + impl Core/module; `core/event/{ModuleDomainEvent,ModuleEventPublisher,ModuleEventDispatcher,ModuleEventRelayJob,ModuleEventHandler}.java`; module impl `ModuleEventHandler` (`WorkflowEventSubscriber`, listener notification/attendance… theo X).
  - Sửa các call-site X1–X15 (ADR-002 §2.5.2): xóa `PluginDataClient`, `PluginDataServiceGrpc` client/server, `CrossPluginWrite*` (gọi gRPC) trong `form/FormCrossPluginWriteClient`, `attendance/OrgDirectoryService`, `document-template/MergeContextService`, `office/PluginDataClient`, `workflow/WorkflowEventConsumer/WorkflowTriggerService`, `inventory/InventoryDtoEnricher`/`InventoryOutboxPublisher`, `notification` consumer/relay, `core/scope projection`, `iam` gRPC; thay bằng inject interface `api` hoặc `ModuleEventPublisher`/`ModuleEventHandler`; `attendance/TypedQueryExecutor`/`document-template/TypedQueryExecutor` dùng typed repository/view `api_*_v` (hoặc typed entity trong module mình) — bỏ query descriptor string nếu có; giữ typed Panache.
  - Xóa `plugins/*/src/main/java/**` còn dùng `crossplugin` proto/generated; xóa `plugins/*/src/main/resources/application.properties` không cần (lib jar loại, nhưng dọn source).
  - Sửa `workflow/SlaScan`/job sang in-process service gọi trong `TenantGucTransaction`; `EventHub` cache invalidation Redis pub/sub giữ (chuyển sang `core.cache` nếu chưa).
  - Thêm test `core/event/{ModuleOutboxDispatcherTest,ModuleEventIdempotencyTest}.java`, `plugins/*/src/test/**` cập nhật theo port (form→catalog write, attendance→org/employee, workflow trigger từ form response, inventory read catalog/org, doctpl merge employee/form/workflow, notification consume event) trên PostgreSQL/Redis thật.
- **Việc cụ thể:** triển khai dispatcher drain batch PENDING theo `available_at`, mỗi tenant trong `TenantGucTransaction.execute` + `TenantJpaContext.withTenant`, gọi handler theo `event_type`/`source_module`, idempotency `(tenant_id, event_id)` + handler idempotent `deliveryId`; lỗi tăng attempts exponential backoff, quá max → FAILED + log code; module đích tắt → SKIPPED (hoặc PENDING? chọn SKIPPED + log; ghi trong PR); module nguồn publish trong cùng transaction nghiệp vụ; test gọi `dispatcher.drainOnce()` (tắt scheduled job trong `%test`).
- **Kiểm chứng:** grep 0 `PluginDataServiceGrpc|ManagedChannel|@GrpcService|KafkaTemplate|KafkaConsumer` trong module/Core; test luồng form submit → catalog entity + workflow instance; attendance punch/kiosk → dữ liệu org/employee; inventory đọc catalog/org hiển thị đúng; doctpl merge context; notification in-app khi có event; outbox retry/idempotent (chạy drain 2 lần chỉ 1 instance); `mvn test` PASS; không còn REST internal (`/api/v1/internal/*` plugin write) — trừ support session hợp lệ của Core.
- **Rủi ro chính:** R-S22-03, R-S22-04.

### W6 — Public flow & Core ports: public surface auth thực thi, HTML form public, document verify, kiosk; xóa plugin public-session cũ

- **Mục tiêu:** AC-S22-05 (public), AC-S22-09.
- **Phụ thuộc:** W4 (public surface filter/session, `DocumentVerifyPort` contract), W5 (`DocumentVerifyPort` impl, `IamDirectoryApi`). **Chặn:** W7 (public FE kiểm chứng), W10.
- **File scope:**
  - Sửa `plugins/form/src/main/java/**/resource/FormPublicResource.java` (+ service liên quan) nhận `TenantContext` public thay `plugin_token`; kiểm `@PublicModuleEndpoint` trên class/method; `scope_ref` (form slug) kiểm theo path; bỏ đọc query `plugin_token`.
  - Sửa `plugins/attendance/src/main/java/**/resource/KioskResource.java` (+ service) nhận public surface Bearer; kiểm `deviceCode` khớp `scope_ref`; bỏ plugin token cũ.
  - Sửa `plugins/document-template/src/main/java/**/resource/SignedDocumentResource.java` (tenant Bearer hoặc chuyển sang public nếu PM chốt Q-S22-09); `PublicDocumentVerifyResource` (chuyển từ `modules/eventhub/resource` sang `core/security` hoặc `core/publicapi`, giữ path/response) gọi `DocumentVerifyPort` trong `TenantGucTransaction`, kiểm `tenant_modules` document-template ACTIVE, rate limit; xóa `PluginPublicSessionResource` (đã xóa W3/W4), xóa `PublicFormPageResource` cũ nếu còn ở eventhub → chuyển sang `core/publicapi/PublicFormPageResource.java` cập nhật HTML nạp `/modules/form/main.js` + `/modules/form/styles.css` + gọi `/api/v1/public/session/form`.
  - Thêm/sửa `core/security/PublicSurfaceAuthFilter` (nếu W4 mới làm nhánh trong TenantGucFilter thì hoàn thiện tại đây) — kiểm token `type`, `module_key` path allowlist, `tenant_modules` ACTIVE trong filter/module filter, set `TenantRequestContext.publicSurface` + scope_ref property; xóa `plugin_public_sessions` usage (bảng legacy giữ lịch sử); không còn `plugin_token` query ở mọi resource.
  - Sửa `core/storage/BlobStore.java` signed URL bỏ `/api/v1/plugins/runtime/document-template` → `/api/v1/doctpl/signed-documents/...` (hoặc đường public verify tương ứng).
  - Thêm test `core/public/{PublicFormFlowTest,PublicKioskFlowTest,PublicDocumentVerifyTest}.java` (RestAssured + PG/Redis thật) phủ: session → gọi public → 200; token module sai → 403; module tắt → 404 session/403 dùng; rate limit 429; token hết hạn 401; signed verify; không còn query `plugin_token`.
- **Kiểm chứng:** test PASS; grep `plugin_token` 0 trong `src/backend/src/main/java` + `plugins/*/src/main/java`; `/api/v1/plugins/public-session` 404; `GET /public/forms/...` HTML không chứa plugin token/runtime URL.
- **Rủi ro chính:** R-S22-06.

### W7 — Web một dist, `@shared/module-host`, route/menu/interceptor/shared services, module UI services (10 module), public form/kiosk, mobile

- **Mục tiêu:** AC-S22-05 (phần lớn).
- **Phụ thuộc:** W4 (API manifest/route mới sẵn sàng; có thể code song song khi contract khoá), W6 (public session thật để test). **Chặn:** W8 (module admin dùng manifest/host mới).
- **File scope:**
  - `src/frontend/web/angular.json`: 10 project `*-plugin` `outputPath` → `dist/modules/<key>` (`base`), `deployUrl`/`baseHref` nếu cần; giữ `sourceRoot`, assets i18n.
  - `scripts/build-web-sme.mjs` (mới) theo DES-UI §2.3; `package.json` root cập nhật `web:build` → script mới; giữ/không gọi script ghi `META-INF/resources`; không xóa file cũ.
  - `src/frontend/shared/module-host/**` (tạo từ `plugin-host/**` theo DES-UI §4): `module-host.service.ts`, `module-host.model.ts`, `module-route.ts`, `module-feature-flags.ts`, `module-shared-runtime.service.ts`, `module-theme-tokens.ts`, `module-host.tokens.ts`, `module-web-component-loader/`, `module-contribution-outlet/`, `module-slot/`; cập nhật `src/frontend/shared/index.ts`; xóa `src/frontend/shared/plugin-host/**` sau khi hết import.
  - `src/frontend/shared/services/{auth-header.interceptor,trace-context.service,catalog.service}.ts` sửa theo DES-UI §4.
  - `src/frontend/web/src/app/features/apps/module-screen-host.component.{ts,html,scss}` (đổi tên từ `plugin-screen-host`); `app.routes.ts` (route `/settings/modules`, `/platform/modules`, redirects, xóa route plugin cũ); `settings-layout.component.{ts,html}`; `public-kiosk/public-kiosk.component.{ts,html}`; `plugin-context.service.ts` → `module-context.service.ts`; xóa `platform-plugin.service.ts`, `plugin.service.ts` (hoặc thay `module.service.ts`), thư mục `features/platform/plugins/**`, `features/settings/plugins/{plugin-marketplace,plugin-credentials,tenant-plugin-register-drawer}*`, `features/platform/tenant-private-plugins*`, `plugin-switch-list.component.*` (phần thay thế ở W8); component public form (`PublicFormPageComponent` nếu có) cập nhật.
  - 10 module web service sửa base URL theo DES-UI §4 / ADR-004 §4.2: `plugins/attendance/web/src/app/attendance.service.ts`, `plugins/employee/web/src/app/employee.service.ts`, `plugins/form/web/src/app/form.service.ts` (+ component `op-form-fill` nhận `publicToken`), `plugins/workflow/web/src/app/workflow.service.ts`, `plugins/in-app-notification/web/src/app/notification.service.ts`, `plugins/organization/web/src/app/org.service.ts`, `plugins/catalog/web/src/app/core/services/catalog-admin.service.ts` + `catalog-api-drawer.component.ts` + `catalog-runtime.service.ts`, `plugins/document-template/web/src/app/services/doctpl.service.ts`, `plugins/office-webapp/web/src/app/core/persistence/office-storage.service.ts`, `plugins/inventory/web/src/app/core/inventory-api.service.ts` (**chỉ sửa hằng API/import cần thiết, không revert diff Sprint 13**); rà các file khác còn `/api/v1/plugins/runtime` trong `plugins/*/web/src`.
  - `src/frontend/mobile/src/app/pages/settings/catalog/catalog.page.ts`, `plugin.service.ts`, `plugin-context.service.ts`, `plugin-screen.page.ts`, `plugins.page.ts`, `auth.interceptor.ts`, `environments/environment*.ts` (moduleAssetsBaseUrl) theo DES-UI §3.4.
  - i18n keys phần API/lỗi + `MODULE_*_NAME/DESCRIPTION` + `MODULE_SCREEN_*` + key màn hình dùng chung vào `src/frontend/web/public/i18n/{vi,en}.json`, `src/frontend/mobile/public/i18n/{vi,en}.json` (W8 thêm key admin chi tiết; tránh trùng).
  - Không tạo/sửa `.spec.ts`.
- **Kiểm chứng:** `npm run web:build` (script mới) exit 0; dist có `index.html` + 10 `modules/<key>/main.js` + i18n; `git status --porcelain plugins/*/src/main/resources/META-INF/resources` không đổi mới so baseline Sprint 13; grep 0 `/api/v1/plugins/runtime`, `/api/v1/plugins/ui-manifest`, `/api/v1/plugins/session-token`, `plugin_token`, `PluginHostService` trong code web/shared/module web/mobile (trừ dist cũ không dùng); browser mở 10 route `/apps/<key>` Desktop/Mobile: 0 `console.error`, network không còn URL runtime; public form/kiosk dùng session token Bearer; i18n parity pass (key mới đầy đủ).
- **Rủi ro chính:** R-S22-05, R-S22-10.

### W8 — Module admin UI: `/settings/modules`, `/platform/modules`, `/platform/tenants/:id` module switch, i18n/ID/URL state/context menu/Desktop+Mobile

- **Mục tiêu:** AC-S22-04 (UI toggle), AC-S22-05.
- **Phụ thuộc:** W4 (API), W7 (module-host/routes/shared). **Chặn:** W10 QA browser module admin.
- **File scope:**
  - Thêm `src/frontend/web/src/app/features/settings/modules/{module-admin.component.ts,module-admin.component.html,module-admin.service.ts}` (hoặc gộp service gọi `/api/v1/tenant/modules`), component drawer/detail nếu tách.
  - Thêm `src/frontend/web/src/app/features/platform/modules/{platform-module-admin.component.ts,platform-module-admin.component.html,platform-module-admin.service.ts}`.
  - Thêm/sửa `src/frontend/web/src/app/features/platform/tenants/module-switch-list.component.{ts,html}` (thay `plugin-switch-list.component.*`).
  - Dùng shared Data View/Table/Drawer/ContextMenu/Button/Icon/Tooltip của `@shared` (nếu shared component chưa có input `inputId/buttonId/panelId/tableId`/context menu mobile bottom-sheet, bổ sung vào `@shared` theo chuẩn — không viết bảng ad-hoc trong module admin).
  - i18n key admin đầy đủ theo DES-UI §8.1 vào `src/frontend/web/public/i18n/{vi,en}.json` (và module dictionary nếu cần); giữ parity vi/en; `i18n:check` pass.
  - Route guard/permission: `core:module:read` xem, `core:module:manage` toggle; menu item `module-admin-menu-item` ở `settings-layout`.
  - Tích hợp `ModuleHostService.refreshManifest(true)` sau toggle; xử lý empty forbidden disabled states.
- **Kiểm chứng:** QA/browser theo DES-UI §7 UI-S22-04/05/06: URL state (`q,status,platform,sort,page,size,cols,colOrder,drawer,module`) giữ F5/Back/Forward; context menu đầy đủ; drawer route `?drawer=toggle&module=<key>` + stacked `?drawer=detail`; ID ổn định theo DES-UI §6; Desktop 1280px + Mobile 390×844 overflow=0, touch ≥40px, 0 `console.error`; toggle attendance thiếu dependency → lỗi i18n 409 hiển thị `missing`; toggle thành công cập nhật menu ngay không reload; tắt module đang mở → empty `MODULE_SCREEN_DISABLED`.
- **Rủi ro chính:** vi phạm Data View standards/ID nếu làm tắt — bắt buộc dùng shared; R-S22-11.

### W9 — Hạ tầng SME: compose 4 service + extras, Dockerfiles context root, `scripts/sme/*`, nginx, Makefile/package.json/run.mjs, K8s base, dọn onprem/gateway deploy

- **Mục tiêu:** AC-S22-07.
- **Phụ thuộc:** W3 (artifact build được từ repo root), có thể chuẩn bị file song song từ đầu. **Chặn:** W10 (QA đo NFR trên topology mới).
- **File scope:**
  - `docker-compose.yml` viết lại còn 4 service `postgres-primary`, `redis`, `backend`, `web` (healthcheck, volumes, network, env interpolation); `docker-compose.extras.yml` mới cho `kafka`, `kafka-ui`, `mongodb`, `minio`, `mailpit`, `registry`, `vault`, `clamav`, `postgres-replica`, `pgbouncer`, `proxy`/TLS (profiles); xóa `docker-compose.plugin-gateway.yml` và các file compose service phụ đã gộp; **không xóa/không sửa** `docker-compose.s13-qa.override.yml` nếu thuộc baseline QA (ghi chú QA cập nhật ở bước 08).
  - `deployments/docker/Dockerfile.backend` (multi-stage repo-root context: `maven:3.9-eclipse-temurin-21` build `plugins` + `src/backend` → `eclipse-temurin:21-jre-jammy` copy `quarkus-app`, non-root, `QUARKUS_HTTP_PORT=8080`, HEALTHCHECK `/q/health/ready`, `JAVA_OPTS` giới hạn heap); `deployments/docker/Dockerfile.web` (node:22-alpine chạy `scripts/build-web-sme.mjs` → nginx:1.27-alpine + `nginx.conf` theo DES-UI §2.4); `.dockerignore` root phù hợp (không loại mất `plugins/*/web`, `src/frontend/shared`; loại `node_modules`, `target`, `dist`, `.git`).
  - `scripts/sme/{up,down,status,logs,backup,restore,doctor,migrate-legacy-schema}.mjs` (hoặc `.mjs` gọi docker compose; `up` sinh `.env`/secret nếu thiếu, chờ healthy, in URL; `backup`/`restore`/`doctor` theo DES-DB §8 / DES-ARCH §7; `migrate-legacy-schema.mjs` wrapper gọi Java CLI như DES-DB §9.1); `scripts/run.mjs` cập nhật `infra` (postgres-primary + redis + tạo DB `openerp_test`/`openerp_read`), `backend`, `web`, `dev`, `sme` commands; root `package.json` (`sme:up`, `sme:down`, `sme:status`, `sme:logs`, `sme:backup`, `sme:restore`, `sme:doctor`, `sme:migrate-legacy`, `web:build`, `infra`, `dev`, `test` không đổi nghĩa); `Makefile` (`up`, `down`, `infra`, `backend`, `web`, `mobile`, `dev`, `sme-*` alias) — giữ các target hiện có không phá workflow khác.
  - `deployments/docker/web/nginx.conf` (hoặc đường dẫn trong Dockerfile.web) theo DES-UI §2.4 (không `/plugins-runtime`, không log query string, `Cache-Control` đúng, `/api/` proxy `backend:8080`).
  - `deployments/k8s/base/**`: cập nhật image/env backend (bỏ port 9090/gRPC/mTLS/plugin-gateway), web, pgbouncer chuyển optional overlay hoặc giữ nếu không chặn default; xóa `deployments/k8s/plugin-gateway/**`; xóa `deployments/onprem/**` legacy (backend-bundle, compose onprem, web-bundle, install/upgrade scripts) — **trước khi xóa** kiểm nội dung còn cần chuyển sang `scripts/sme`/Dockerfiles; xóa `scripts/onprem/**` không còn dùng (rà tham chiếu trước).
  - `docker/postgres/init/*`: giữ init tạo role `openerp_app`/DB test/read; bỏ/gom script plugin role/pgbouncer khỏi mount mặc định (để trong extras/optional nếu cần); không phá `openerp-postgres-primary` hiện chạy.
- **Kiểm chứng:** từ repo sạch có Docker: `npm run sme:up` (hoặc `make up`) lên 4 container healthy, web phục vụ `/`, `/modules/.../main.js`, `/api/` proxy; `npm run sme:doctor` PASS; `npm run sme:backup` tạo dump + sha256; `npm run sme:restore` vào DB sạch thành công (kiểm tra thủ công/QA); `docker compose config` đúng; grep 0 `plugin-gateway` trong compose/k8s; RAM/khởi động đo thật trong TR (không ghi số giả). Backend image build không cần Kafka/Mongo/MinIO; storage local volume hoạt động; `/q/health/ready` UP.
- **Rủi ro chính:** R-S22-09, R-S22-12.

### W10 — Chốt test monolith, kiến trúc, rà soát toàn bộ & bàn giao QA

- **Mục tiêu:** AC-S22-02, AC-S22-06, AC-S22-09, AC-S22-10; xác nhận không regression/không sót legacy.
- **Phụ thuộc:** W1–W9. **Chặn:** bước 08 QA.
- **File scope:**
  - Thêm test kiến trúc `src/backend/src/test/java/com/vn9melody/openerp/arch/ModuleBoundaryArchitectureTest.java` (Jandex: không import chéo entity/repository/service/internal; mọi `@Entity` có `@RegisterEntity`; mọi package resource module map được `ModuleKey`; mọi permission trong `ModuleRegistry` khớp seed; enum parity nếu test được).
  - Hoàn thiện/xóa test backend cũ còn tham chiếu plugin lifecycle/gRPC/Kafka/schema tenant-chéo; bổ sung test luồng chính cho 10 module (gọi API bảo vệ permission bằng RestAssured) + toggle + public + outbox + legacy migrator + RLS trên PostgreSQL `openerp_test` + Redis thật; **không H2**, **không mock repo cho luồng chính**.
  - Rà static toàn repo (trừ `docs/`, sprint cũ, lịch sử, `node_modules`, `target`, `dist` cũ): `@GrpcService|ManagedChannel|PluginDataServiceGrpc|KafkaTemplate|KafkaConsumer|modules\.plugin|/api/v1/plugins/runtime|plugin_token|PluginHostService` → 0 trong code runtime (ghi rõ ngoại lệ hợp lệ nếu còn trong test legacy đã đánh dấu skip/xóa).
  - Chạy `mvn -f plugins/pom.xml test` (nếu có test module) + `mvn -f src/backend/pom.xml test`; `npm run web:build`; `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_22_modular_monolith` (docs sau cập nhật); `npm run i18n:check` (nếu có); ghi evidence vào `08_testing/evidence/...` (QA dùng; Developer có thể chuẩn bị log build/test theo hướng dẫn PM — không tạo TR thay QA).
  - Kiểm tra không revert 111 file working tree Sprint 13: `git diff --stat` các file Sprint 13/`plugins/inventory/.../META-INF/resources` so baseline trước W1.
- **Kiểm chứng:** toàn bộ test PASS trên PG/Redis thật; compile 0 lỗi; build web/dist PASS; static grep sạch; tất cả ID `module-admin-*`/`module-screen-*` hiện diện khi QA chạy; báo cáo item bàn giao QA kèm danh sách lệnh/đã chạy.
- **Rủi ro chính:** R-S22-03, R-S22-05.

### W-DOC — Cập nhật AGENTS.md, `.agents/rules`, blueprint, guides (PM/BA thực hiện; Architect chỉ đề xuất — không sửa trong bước 06)

- **Điều kiện:** sau khi ADR-S22-001 được chấp nhận và có nguồn người dùng 2026-12-17 (PM chuyển). **Nội dung chi tiết** ở [ADR-S22-001 §2.3 bảng supersede](./02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md) + tóm tắt §5 dưới đây.
- **Không xóa lịch sử sprint cũ**; mọi link/anchor phải qua `check-docs`; tài liệu mới nêu rõ ngày hiệu lực/nguồn.

## 5. Danh sách sửa tài liệu/rules/blueprint/guides — **đề xuất cho PM/BA** (không tự sửa)

| File | Thay đổi đề xuất |
| :--- | :--- |
| `AGENTS.md` | Đổi “Ranh giới Core vs. Plugins” → “Core vs. Business Modules” (Core: Auth, Tài khoản, Phân quyền, Quản lý Module, Platform; nghiệp vụ 10 module trong monolith, không plugin runtime); “Tech Stack”: PostgreSQL + Redis mặc định; MongoDB/Kafka/MinIO/read-replica/PgBouncer/ClamAV là extras profile; bỏ cụm “Backend thêm plugin/deployer/gRPC”; điều cấm #4 (cài plugin phá CSDL) → thay bằng “không bật/tắt module phá dữ liệu/không bỏ qua migration & backup”; #6 (Entity Registry) giữ nhưng ghi `module_key`; #8 (không bật dịch vụ nặng) giữ; #24 (gRPC/Kafka cho dữ liệu liên plugin) → thay bằng **quy tắc liên module in-process**: cấm REST/gRPC/Kafka nội bộ; module chỉ giao tiếp qua interface `api` published hoặc outbox in-process; cấm đọc bảng module khác/plugin_*; giữ typed Entity/Repository + Entity Registry; #25 (pageThrough) giữ; thêm điều cấm plugin-token/runtime gateway; stable ID prefix `module-*`; examples đổi `plugins/inventory` → module |
| `.agents/rules/agent_architect.md` | Mục 2.1 Core minimal: bỏ plugin lifecycle/deployer/OCI/gRPC/Kafka, giữ Core + module boundary; 2.3 mỗi nghiệp vụ là module trong `plugins/` (tên legacy) publish package `api`; 2.4 bỏ plugin manifest/schema tenant/credential/gRPC, thay module descriptor/ModuleRegistry; 2.5 Entity Registry monolith (`module_key`, schema `public`); 2.7 UI module host tĩnh `/modules/<key>/main.js`; bỏ yêu cầu thiết kế gRPC/Kafka/plugin deployer |
| `.agents/rules/agent_developer.md` | Quy tắc: module chỉ gọi package `api` của module khác (không REST/gRPC/Kafka, không import entity/repo/service nội bộ); event qua `module_outbox_events`; test trên PostgreSQL+Redis thật; PU `pu-*` + schema `public`; xóa hướng dẫn plugin manifest/schema/credential/gRPC/Kafka; package `com.vn9melody.openerp.plugins.*` giữ trong Sprint 22; build `scripts/build-web-sme.mjs`; stable ID `module-*` |
| `.agents/rules/agent_qa.md` | Bỏ bước kiểm plugin gateway/runtime/session-token; thêm kiểm: module toggle 403, manifest mới, `/modules/<key>/main.js` same-origin, public session token, migrate legacy dry-run/verify, RLS tenant bằng role `openerp_app`, compose 4 service/1 lệnh; giữ Dual-Mode Browser, ảnh E2E, 1 TR/Sprint, không `.spec.ts` |
| `.agents/rules/ui_ux_standards.md` | Mục 8.6 “Plugin WC/MF & Shadow DOM” → “Module UI host”: bundle tĩnh `/modules/<key>/main.js`, slot contributions qua manifest tĩnh, bỏ plugin_token/runtime gateway/MF; bổ sung ID prefix `module-admin-*`, `module-screen-*`, `platform-modules-*`, `platform-tenant-modules-*`; giữ nguyên Mục 8 còn lại |
| `.agents/rules/api_standards.md` | Bổ sung nguyên tắc: API module dưới `/api/v1/<module-path>`, 403 `MODULE_DISABLED_FOR_TENANT`, public surface Bearer (`PUBLIC_SURFACE`) thay `plugin_token`, mã lỗi module chuẩn hóa; 4 khuôn mẫu giữ nguyên |
| `.agents/rules/agent_pm.md`, `core_sdlc.md`, `sdlc_process.md`, skill `.agents/skills/sdlc-workflow/SKILL.md` | Rà thuật ngữ “plugin runtime/plugin gateway/plugin marketplace”; thay bằng module/module registry/module admin khi nói kiến trúc hiện hành; giữ lịch sử sprint cũ; bổ sung template đọc `05_solutions`/`06_designs` (không bắt buộc nếu không có thuật ngữ cũ) |
| `docs/system/architecture/SYSTEM_BLUEPRINT.md` | Viết lại theo Modular Monolith SME: sơ đồ 4 container + 1 JVM, Core vs 10 module, package `api` + outbox in-process, schema `public` + RLS fail-closed + PU/GUC, `ModuleRegistry`/`tenant_modules`, UI 1 dist + `/modules/<key>/main.js`, public surface token, deploy SME/backup/migration legacy, bỏ mô tả plugin gateway/gRPC/Kafka/schema-per-tenant |
| `docs/README.md` | Cập nhật mục kiến trúc/guide mới, liên kết sprint 22 và feature/module guides; giữ lịch sử sprint 1–21 |
| `docs/08_developer_guides/00_READING_GUIDE.md` | Thêm lối đọc module monolith + Sprint 22; đường dẫn module mới |
| `docs/08_developer_guides/01_project_walkthrough.md` | Cập nhật cấu trúc: `plugins/` = module in-process, `core/module`, migrations V12, không plugin gateway/gRPC/Kafka |
| `docs/08_developer_guides/coding_standards.md` | Bổ sung quy tắc module boundary, port `api`, outbox, RLS/PU, stable ID module admin, public surface token |
| `docs/08_developer_guides/create_new_plugin_guide.md` → `create_new_module_guide.md` (đổi tên + redirect link cũ nếu cần) | Quy trình thêm module: thêm `ModuleKey` + descriptor + permissions + migrations V12.x + PU + entity `@RegisterEntity(moduleKey)` + `api` package + UI bundle mapping + test kiến trúc; không còn manifest/deployer/credentials |
| `docs/08_developer_guides/plugin_web_packaging_guide.md`, `plugin_db_direct_access_guide.md`, `shared_ui_contribution_guide.md` | Viết lại/đổi tên thành module web packaging (`/modules/<key>/main.js`, `scripts/build-web-sme.mjs`), module DB access (schema public/RLS/PU `pu-*` + `api_*_v`), module UI contributions (manifest tĩnh, slot contributions); giữ redirect/tên cũ nếu link từ sprint cũ (check-docs yêu cầu link không gãy) |
| Các guide module hiện có (`inventory`, `document_template`, `office`, … nếu tham chiếu plugin runtime/schema/credential) | Rà cập nhật API base `/api/v1/<module>`, public surface token, không còn plugin token/runtime; tham chiếu DES-API/DES-UI |
| `docs/07_deployment_guides/{local_setup,docker,onpremise,k8s_production,plugin_*}` | Viết lại theo 4 container + `npm run sme:up`/`make up`, extras profile, backup/restore/doctor, migrate legacy (dry-run/apply/verify/rollback, không drop schema cũ), Dockerfiles context root, k8s base không plugin-gateway; ghi rõ local dev `npm run infra` PostgreSQL+Redis; đổi/xóa các plugin deployment guide cũ thành redirect/archived; **không tuyên bố production/HA đã kiểm chứng** khi chưa có evidence |
| `docs/06_user_guides/sprint_22_modular_monolith_user_guide.md` (mới) | Hướng dẫn người dùng: đăng nhập, menu module, `/settings/modules` bật/tắt module (dependency, audit), public form/kiosk, thông báo khi module tắt; kèm screenshot luồng E2E (QA cung cấp ảnh từ TR — không bịa ảnh) |
| User guides cũ nói plugin marketplace/plugin credentials (nếu có) | Cập nhật sang module admin hoặc ghi rõ thay thế; giữ lịch sử |

## 6. Kiểm chứng & ràng buộc cho Developer/QA

- **Bất biến phải giữ:** `tenant_id` + RLS fail-closed; RBAC (`@RequirePermission`, không tin header client); 100% i18n; Zero-Emoji; stable ID; shared UI/table standards (sticky header/footer, filter/sort/column/order/page size, context menu); Entity/Repository type-safe; test PostgreSQL + Redis thật (không H2); không `.spec.ts`; không revert 111 file working tree Sprint 13; không commit/push.
- **Điều kiện “Done” của Developer (đề xuất QA kiểm):** W1–W10 test PASS trên DB/Redis thật; `npm run web:build` 1 dist đủ 10 module; `npm run sme:up` 4 container healthy (QA đo thực tế); grep sạch legacy; bật/tắt module end-to-end Desktop/Mobile; migrate legacy dry-run/apply/verify/rollback có fixture PG; RLS cross-tenant bằng role `openerp_app`; 0 `console.error`; check-docs 0 lỗi.
- **QA cần lưu ý:** `scripts/qa/*` cũ dùng `/api/v1/plugins/public-session` hoặc `plugin_token` cần cập nhật ở bước 08; file `docker-compose.s13-qa.override.yml` (nếu còn) cần QA rà soát của họ, Developer không xóa; ảnh nghiệm thu phải luồng E2E trong 1 TR canonical Sprint 22.
- **Không ghi số liệu chưa đo:** RAM/khởi động/throughput chỉ ghi số thực trong TR/REV.

## 7. Self-review & kiểm tra `check-docs`

### 7.1. Self-review của `sdlc-architect`

| Hạng mục | Kết quả |
| :--- | :--- |
| Đủ 11 file đúng tên/ID write scope HANDOFF-S22-002 | Có — xem §2.1 |
| Metadata bảng đầu trang, ID khớp tên file, ngôn ngữ tiếng Việt, phân biệt Đã kiểm tra/Đề xuất/Chỉ định cho Developer | Có |
| Bám 10 AC-S22-01…10 (CONF §3): mỗi AC có phần thiết kế + truy vết trong SOL/DES | Có — AC traceability các file |
| Không dùng “...” thay contract; DDL/API/ID/i18n cụ thể | Có; các bảng cột view/route module cần Developer xác nhận tên thực tế được ghi chú rõ (không bịa) |
| Bất biến tenant/RLS/RBAC/i18n/Zero-Emoji/stable ID/shared UI/test PG+Redis/không H2/không `.spec.ts` | Có trong thiết kế + điều kiện W1–W10 |
| Không sửa code/AGENTS/rules/blueprint/guides/sprint khác; không commit/push | Có — chỉ tạo file trong write scope sprint 22 |
| Phần chưa kiểm chứng được đánh dấu rõ | Có — thiết kế là mục tiêu; chưa có code/test chạy; giả định A-S22-01…10, câu hỏi Q-S22-01…13 và Q-ARCH-01/02 Pending |
| Review độc lập | **Chưa có** — PM kiểm gate 05–06; người dùng xác nhận giả định sau |

### 7.2. Kết quả `check-docs`

- Lệnh: `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_22_modular_monolith`
- Kết quả lần chạy cuối (2026-12-17, `sdlc-architect`): **exit 0 — 0 lỗi**; `markdownFiles: 18`, `checkedLinks: 300`, `checkedItems: 772`, `checkedDocumentIds: 18`, `errors: []`. Hai lỗi phát hiện ở lần chạy đầu (1 link tương đối sai trong DELIVERY trỏ `../../05_solutions/...`; 1 anchor sai chính tả `runtinedeployer` → `runtimedeployer` trong DES-ARCH) đã sửa xong trước khi chạy lại.
- `mvn`/`npm`/`docker`: **Not Run** — bước kiến trúc không code/không chạy test sản phẩm; kết quả test/build/NFR sẽ do Developer/QA ghi evidence ở bước 07–08 (không có số liệu giả trong tài liệu này).

## 8. Bàn giao PM (handoff ngược)

- **Việc PM cần làm:** kiểm gate bước 05–06 theo 11 artifact; mở item trong `07_items/` theo W1–W10 khi sẵn sàng; chuyển danh sách §5 cho BA/PM cập nhật docs/rules sau khi ADR được chấp nhận; chuyển các câu hỏi §3.2 cho người dùng chốt (đặc biệt Q-S22-05/06/07/08/09 và Q-ARCH-01); cập nhật trạng thái HANDOFF-S22-002 (Accepted/Returned).
- **Không tuyên bố:** `DES Approved`, `CONF Approved`, test đã chạy, hay số liệu NFR — tất cả chờ gate/người dùng/QA.

## 9. Liên kết

- [SOL-S22-001](./01_SOL-S22-001_modular_monolith_solution.md) · [ADR-S22-001](./02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md) · [ADR-S22-002](./03_ADR-S22-002_module_structure_and_inprocess_boundaries.md) · [ADR-S22-003](./04_ADR-S22-003_unified_schema_rls_and_legacy_migration.md) · [ADR-S22-004](./05_ADR-S22-004_single_web_app_and_module_ui.md) · [ADR-S22-005](./06_ADR-S22-005_module_registry_toggle_and_permissions.md)
- [DES-ARCH-S22-001](../06_designs/architecture/01_DES-ARCH-S22-001_modular_monolith_runtime.md) · [DES-DB-S22-001](../06_designs/db/01_DES-DB-S22-001_unified_schema_rls_legacy_migration.md) · [DES-API-S22-001](../06_designs/api/01_DES-API-S22-001_module_registry_and_module_api_contract.md) · [DES-UI-S22-001](../06_designs/ui/01_DES-UI-S22-001_single_web_app_module_integration.md)
- [HANDOFF-S22-002](./00_HANDOFF-S22-002_sdlc_architect_work_order.md) · [CONF-S22-001](../04_confirmation/01_CONF-S22-001_sprint_22_scope_and_ac.md)

