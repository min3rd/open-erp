# ADR-S14-001 — Mở Rộng 10 → 11 Module In-Process: CRM Là Module Thứ 11 Trong Modular Monolith

| Thuộc tính | Giá trị |
| :--- | :--- |
| ID / loại / sprint | ADR-S14-001 / Architecture Decision Record / Sprint 14 (`sprint_14_plugin_crm`) |
| Trạng thái / phiên bản / ngày | Design Ready — PM Gate DES PASS có điều kiện (REV-S14-002, 2026-12-22) / `1.1` / `2026-12-22` |
| Owner / reviewer | `sdlc-architect` / PM Gate DES — **PASS có điều kiện** (`REV-S14-002`, 2026-12-22); independent design reviewer **Pending** (chưa review độc lập) |
| Đầu vào | Owner decision A 2026-12-22; [CONF-S14-001](../04_confirmation/01_CONF-S14-001_sprint_14_scope_and_ac.md) 3.0; [ANL-S14-001](../02_analysis/01_ANL-S14-001_crm_customer_workflows.md) 1.1; [ADR-S22-001](../../sprint_22_modular_monolith/05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md) 1.0; [ADR-S22-005](../../sprint_22_modular_monolith/05_solutions/06_ADR-S22-005_module_registry_toggle_and_permissions.md) 1.0; source `ModuleKey.java`, `ModuleRegistry.java`, `plugins/pom.xml`, `src/backend/pom.xml`, `src/backend/src/main/resources/application.properties`, `src/frontend/shared/module-host/module-key.ts`, `scripts/build-web-sme.mjs`, `src/frontend/web/angular.json`, tests `ModuleRegistryTest`, `ModuleBoundaryArchitectureTest`, `ModuleFoundationIntegrationTest`, `UnifiedSchemaRlsTest`, `PlatformTenantModuleApiTest` |
| Đọc trước / đọc tiếp | Đọc trước: [SOL-S14-001](./01_SOL-S14-001_crm_module_solution.md). Đọc tiếp: [ADR-S14-002](./03_ADR-S14-002_crm_inprocess_integration_contracts.md) → [DES-ARCH-S14-001](../06_designs/architecture/01_DES-ARCH-S14-001_crm_module_architecture.md) → [DES-DB-S14-001](../06_designs/db/01_DES-DB-S14-001_crm_database_design.md) → [DES-API-S14-001](../06_designs/api/01_DES-API-S14-001_crm_api_design.md) |

**Lịch sử phiên bản**

| Phiên bản | Ngày | Người thực hiện | Nội dung |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-22 | `sdlc-architect` | Ghi nhận Owner decision A; đặc tả `ModuleKey.CRM`/`ModuleRegistry`/permission/descriptor/artifact/UI/migration/tests; đợt này docs-only, chưa sửa code |
| 1.1 | 2026-12-22 | `sdlc-architect` / PM Gate DES | Bổ sung `D-140-15` + ma trận vai trò/quyền/data scope 9 vai trò (3 vai trò mới CFO/Kế toán trưởng, Quản lý Chi nhánh, Kiểm toán); cập nhật seed role trong implementation; PM Gate DES PASS có điều kiện (`REV-S14-002`), independent reviewer Pending; giữ 1.0 lịch sử. |

---

## 1. Bối Cảnh

### 1.1. Quyết định nguồn

Ngày **2026-12-22**, Chủ dự án chọn **phương án A — CRM trở thành module thứ 11 in-process trong Modular Monolith**, tiếp tục Sprint 14 (nguồn: `OWNER-S14-A` trong [READ-S14-001](../00_READING_GUIDE.md) và [REV-S14-001](../09_review/01_REV-S14-001_sprint_14_analysis_design_review.md)). Cùng ngày, Chủ dự án xác nhận interactive toàn bộ delta AC/NFR (`CONF-S14-001` 3.0), gồm 3 vai trò CFO/Kế toán trưởng, Quản lý Chi nhánh, Kiểm toán + Tenant config US-24; quyết định A là nguồn kiến trúc, còn delta được chốt bởi `CONF` 3.0. **PM Gate DES PASS có điều kiện (`REV-S14-002`)**; independent reviewer **Pending**.

### 1.2. Hiện trạng baseline đã kiểm chứng trong code

| Hạng mục | Hiện trạng (`Đã tồn tại trong code`) | Bằng chứng |
| :--- | :--- | :--- |
| Module keys | 10 enum: `CATALOG`, `ORG_STRUCTURE`, `EMPLOYEE`, `FORM`, `WORKFLOW`, `ATTENDANCE`, `DOCUMENT_TEMPLATE`, `IN_APP_NOTIFICATION`, `OFFICE_WEBAPP`, `INVENTORY`; chưa có `CRM` | `src/backend/src/main/java/com/vn9melody/openerp/core/module/ModuleKey.java:15-26` |
| Module registry | 10 `ModuleDescriptor`; 94 permission module + 2 Core (`core:module:read`, `core:module:manage`) = **96**; package map `BY_PACKAGE_PREFIX` 10 mục | `ModuleRegistry.java:39-397`, `:399-408` |
| Module web key | 10 key trong `ModuleKey`/`MODULE_KEYS` frontend | `src/frontend/shared/module-host/module-key.ts:11-37` |
| Backend build | `plugins/pom.xml` liệt kê 10 module; `src/backend/pom.xml` phụ thuộc `plugin-inventory` (classifier `lib`) | `plugins/pom.xml`, `src/backend/pom.xml:118` |
| Persistence unit | 10 PU `pu-<key>` cấu hình trong `application.properties`; chưa có `pu-crm` | `src/backend/src/main/resources/application.properties:24-62` |
| Migration | `V12.0.0`…`V12.13.0`; 108 bảng module + `tenant_modules` + `module_outbox_events` | `src/backend/src/main/resources/db/migration/` |
| Web build | `scripts/build-web-sme.mjs` `MODULES` gồm 10 module; `angular.json` có 10 project `*-plugin` | `scripts/build-web-sme.mjs:43-54`, `src/frontend/web/angular.json` |
| Test kiến trúc | Khẳng định 10 module, 108 entity, 96 permission, 110 bảng RLS | `ModuleBoundaryArchitectureTest`, `ModuleRegistryTest`, `ModuleFoundationIntegrationTest`, `UnifiedSchemaRlsTest:262`, `PlatformTenantModuleApiTest:112` |
| Thư mục `plugins/crm` | **Chưa tồn tại** | Kiểm tra cây `plugins/` |

### 1.3. Yêu cầu

1. Thêm module `crm` là module nghiệp vụ thứ **11** in-process, cùng artifact backend fast-jar, cùng schema `public` + RLS, cùng web dist same-origin.
2. Giữ nguyên toàn bộ 10 module hiện hữu (không phá contract, permission, route, manifest).
3. Không tạo process/container/giao thức mạng/schema riêng, không DDL runtime, không dùng H2/in-memory cho test.
4. Đợt 2026-12-22 **docs-only**: các thay đổi code/migration/tests chỉ ở dạng đặc tả, thực hiện sau Gate DES.

---

## 2. Quyết Định

| Mã | Quyết định |
| :--- | :--- |
| `D-140-01` | Thêm `ModuleKey.CRM("crm", "com.vn9melody.openerp.plugins.crm.")` vào enum Java và `CRM: 'crm'` vào `ModuleKey`/`MODULE_KEYS` frontend (đồng bộ 1-1). |
| `D-140-02` | Thêm `ModuleDescriptor` cho CRM vào `ModuleRegistry.MODULES` và map package `com.vn9melody.openerp.plugins.crm.` → `ModuleKey.CRM` trong `BY_PACKAGE_PREFIX`; registry còn **11** module. |
| `D-140-03` | Bộ permission `crm:*` gồm **63** code (liệt kê đầy đủ §4); tổng permission module **94 + 63 = 157**; tổng permission registry **96 + 63 = 159** (gồm 2 Core). Permission seed qua `ModulePermissionSeeder` (StartupEvent, idempotent), không sửa danh sách permission 10 module hiện hữu. |
| `D-140-04` | Tạo module Maven `plugins/crm` artifactId **`plugin-crm`**, packaging `jar` theo cấu hình `plugins-parent` (classifier `lib`), phụ thuộc `plugin-persistence-spi` + `plugin-sdk`; thêm `<module>crm</module>` vào `plugins/pom.xml`; thêm dependency `plugin-crm` classifier `lib` vào `src/backend/pom.xml`. |
| `D-140-05` | Web: thêm project Angular **`crm-plugin`** (`sourceRoot: ../../../plugins/crm/web/src`, `outputPath: dist/modules/crm`) trong `src/frontend/web/angular.json`; thêm dòng `{ key: 'crm', project: 'crm-plugin', source: 'plugins/crm/web' }` vào `MODULES` của `scripts/build-web-sme.mjs`; bundle tĩnh `/modules/crm/main.js` + `/modules/crm/styles.css` + `/modules/crm/i18n/{vi,en}.json`. |
| `D-140-06` | Route UI canonical `/apps/crm`; menu settings `/settings/apps/crm` do `settings-layout` dựng từ screen `/apps/crm` (không thêm screen trùng); module host `/apps/:moduleKey` resolve `crm`. |
| `D-140-07` | Migration **additive** sau `V12.13.0`: `V12.14.0__crm_module_schema.sql` (41 bảng `crm_*` + RLS ENABLE/FORCE + policy + grant `openerp_app` + index/constraint) và `V12.15.0__crm_module_seed.sql` (backfill `tenant_modules` cho tenant hiện hữu, idempotent). Không sửa migration cũ; không DDL runtime. |
| `D-140-08` | Entity Registry: 41 entity mới `@RegisterEntity(moduleKey="crm", table="crm_*", schema="public")`; tổng module entity **108 + 41 = 149**; tổng bảng module **149**, tổng bảng RLS **151** (149 + `tenant_modules` + `module_outbox_events`). |
| `D-140-09` | Persistence unit **`pu-crm`** (`quarkus.hibernate-orm."pu-crm"` 5 property như 10 PU hiện hữu), resolver tenant/connection mới `CrmPuSchemaTenantResolver`/`CrmPuSchemaConnectionResolver`. |
| `D-140-10` | Module `defaultEnabled = true`, order screen **165** (sau `inventory` 160); platforms `DESKTOP + MOBILE`; dependency khả thi theo DAG (8 module, không cycle) — xem §3.2. |
| `D-140-11` | Module tắt (`tenant_modules.status = 'INACTIVE'`): ẩn khỏi manifest/menu; mọi API `/api/v1/crm/**` trả HTTP 403 `MODULE_DISABLED_FOR_TENANT` (`params.module = "crm"`); dữ liệu 41 bảng giữ nguyên; bật lại phục hồi. |
| `D-140-12` | Backend không cung cấp static asset module; web container serve `/modules/crm/**`; `ModuleRegistry` vẫn là nguồn manifest tĩnh duy nhất (`entry: "/modules/crm/main.js"`). |
| `D-140-13` | Sửa đồng bộ test/khai báo đếm 10 → 11 ở G2 (`ADR-S14-001` §5); không sửa code/tests trong đợt docs-only này. |
| `D-140-14` | Không thay đổi contract/permission/route của 10 module hiện hữu; phần bổ sung contract cho `inventory`/`document-template`/`in-app-notification` thuộc `ADR-S14-002` và là additive. |
| `D-140-15` | Seed vai trò nghiệp vụ CRM (idempotent): bắt buộc thêm 3 vai trò hệ thống `CFO` (CFO/Kế toán trưởng), `BRANCH_MANAGER` (Quản lý Chi nhánh), `AUDITOR` (Kiểm toán) vào `roles` toàn cục (`tenant_id IS NULL`, `is_system=true`) và gán permission mặc định theo ma trận `DES-API` §1.5; các role code nghiệp vụ khác trong ma trận (`TELESALES`, `SALES_REP`, `SALES_MANAGER`, `AR_ACCOUNTANT`, `CS_STAFF`, `CRM_ADMIN`) được ensure/seed idempotent cùng bảng quyền mặc định; `TENANT_OWNER`/`TENANT_ADMIN` tiếp tục nhận toàn bộ 63 permission CRM; không nới quyền hệ thống role khác ngoài các mapping được nêu. Seed qua `ModulePermissionSeeder` (hoặc seeder CRM gọi sau permission seed) trong implementation. |

---

## 3. `ModuleDescriptor` & Metadata CRM

### 3.1. Descriptor

| Trường `ModuleDescriptor` | Giá trị CRM |
| :--- | :--- |
| `key` | `ModuleKey.CRM` (`"crm"`) |
| `nameKey` | `MODULE_CRM_NAME` |
| `descriptionKey` | `MODULE_CRM_DESCRIPTION` |
| `version` | `"1.0.0"` |
| `dependencies` | `CATALOG`, `ORG_STRUCTURE`, `EMPLOYEE`, `FORM`, `WORKFLOW`, `DOCUMENT_TEMPLATE`, `IN_APP_NOTIFICATION`, `INVENTORY` (8) |
| `permissions` | 63 mã `crm:*` tại §4 |
| `platforms` | `DESKTOP`, `MOBILE` (`BOTH`) |
| `defaultEnabled` | `true` |
| `order` | `165` |
| `screens` | `/apps/crm` (chính, order 165, tag `op-crm-app`, platforms `DESKTOP+MOBILE`, permission `crm:workspace:read`, icon `users`, itemId `crm-menu-root`, 11 children §3.3) |
| `contributions` | `crm-my-tasks-item` (slot `core.layout.user-menu.items`, titleKey `CRM_MENU_MY_TASKS`, permission `crm:task:read`, order 30, platforms `BOTH`, tag `op-crm-menu-item`, icon `check-square`, isolation `null`) |
| `eventSubscriptions` | `inventory.voucher.posted`, `inventory.voucher.reversed`, `inventory.reservation.created`, `inventory.reservation.released`, `workflow.instance.completed`, `doctpl.email.sent`, `doctpl.output.issued` |

### 3.2. Kiểm tra DAG dependency

| Module CRM phụ thuộc | Dependency của module đó | Có phụ thuộc ngược CRM? | Kết luận |
| :--- | :--- | :---: | :--- |
| `catalog` | — | Không | Hợp lệ |
| `org-structure` | — | Không | Hợp lệ |
| `employee` | `catalog`, `org-structure`, `workflow` | Không | Hợp lệ |
| `form` | `catalog` | Không | Hợp lệ |
| `workflow` | `org-structure` | Không | Hợp lệ |
| `document-template` | `org-structure`, `catalog`, `form`, `workflow` | Không | Hợp lệ |
| `in-app-notification` | — | Không | Hợp lệ |
| `inventory` | — (theo manifest hiện hành) | Không | Hợp lệ |

- Không tạo cycle; tắt CRM không ảnh hưởng 10 module; tắt một dependency (ví dụ `inventory`) khiến thao tác gọi contract tương ứng fail-closed `403 MODULE_DISABLED_FOR_TENANT` (mục tiêu module tắt hoặc module phụ thuộc kiểm qua `ModuleStatusPort`/module đích).
- **Lưu ý dependency `inventory`:** hiện `inventory` khai báo dependency `[]`; CRM khai báo phụ thuộc `inventory` vì SO/RMA cần kho. Nếu tenant tắt `inventory`, `ModuleRegistry`/`TenantModuleService` sẽ chặn tắt `inventory` khi CRM đang ACTIVE (`MODULE_DEPENDENCY_CONFLICT`) hoặc CRM tự fail-closed; chốt hành vi ở implementation + test.

### 3.3. Screen `/apps/crm` & children (menu tĩnh)

| # | Route child | titleKey | Icon | Permission | itemId | Order |
| :---: | :--- | :--- | :--- | :--- | :--- | :---: |
| 1 | `/apps/crm/leads` | `CRM_MENU_LEADS` | `target` | `crm:lead:read` | `crm-menu-leads` | 1 |
| 2 | `/apps/crm/customers` | `CRM_MENU_CUSTOMERS` | `users` | `crm:account:read` | `crm-menu-customers` | 2 |
| 3 | `/apps/crm/opportunities` | `CRM_MENU_OPPORTUNITIES` | `trending-up` | `crm:opportunity:read` | `crm-menu-opportunities` | 3 |
| 4 | `/apps/crm/quotations` | `CRM_MENU_QUOTATIONS` | `file-text` | `crm:quotation:read` | `crm-menu-quotations` | 4 |
| 5 | `/apps/crm/orders` | `CRM_MENU_ORDERS` | `clipboard-list` | `crm:sales-order:read` | `crm-menu-orders` | 5 |
| 6 | `/apps/crm/contracts` | `CRM_MENU_CONTRACTS` | `file-signature` | `crm:contract:read` | `crm-menu-contracts` | 6 |
| 7 | `/apps/crm/receivables` | `CRM_MENU_RECEIVABLES` | `wallet` | `crm:receivable:read` | `crm-menu-receivables` | 7 |
| 8 | `/apps/crm/returns` | `CRM_MENU_RETURNS` | `rotate-ccw` | `crm:rma:read` | `crm-menu-returns` | 8 |
| 9 | `/apps/crm/tickets` | `CRM_MENU_TICKETS` | `life-buoy` | `crm:ticket:read` | `crm-menu-tickets` | 9 |
| 10 | `/apps/crm/activities` | `CRM_MENU_ACTIVITIES` | `calendar` | `crm:activity:read` | `crm-menu-activities` | 10 |
| 11 | `/apps/crm/reports` | `CRM_MENU_REPORTS` | `bar-chart` | `crm:report:read` | `crm-menu-reports` | 11 |

- Screen settings `/settings/apps/crm`: theo cơ chế `settings-layout` hiện hữu (ADR-S22-004 D-033/D-034) dựng từ screen `/apps/crm`; **không** thêm bản ghi screen riêng trong `ModuleRegistry` để tránh menu trùng. Nếu implementation xác nhận `settings-layout` không tự dựng, bổ sung screen `/settings/apps/crm` (desktop-only, permission `crm:settings:read`, order 200, itemId `crm-menu-settings`) và ghi rõ trong task.
- Title key dùng `CRM_*` mới, thêm vào i18n web/mobile + module dictionary; `MODULE_CRM_NAME`/`MODULE_CRM_DESCRIPTION` dùng cho module list/platform.

---

## 4. Bộ Permission `crm:*` (63 Mã)

> Quy ước: `domain:resource:action` khớp regex `^[a-z0-9-]+:[a-z0-9-]+:[a-z0-9-]+$`. Tổng: **63** mã. Cộng 94 permission module hiện hữu = **157** module permission; cộng 2 Core (`core:module:read`, `core:module:manage`) = **159** tổng permission.

| Nhóm | Resource | Mã permission | Số mã |
| :--- | :--- | :--- | :---: |
| Workspace | `workspace` | `crm:workspace:read` | 1 |
| Lead | `lead` | `crm:lead:read`, `crm:lead:manage`, `crm:lead:assign`, `crm:lead:convert`, `crm:lead:import` | 5 |
| Account | `account` | `crm:account:read`, `crm:account:manage`, `crm:account:merge`, `crm:account:reassign` | 4 |
| Contact | `contact` | `crm:contact:read`, `crm:contact:manage` | 2 |
| Opportunity | `opportunity` | `crm:opportunity:read`, `crm:opportunity:manage`, `crm:opportunity:stage-move` | 3 |
| Pipeline | `pipeline` | `crm:pipeline:read`, `crm:pipeline:manage` | 2 |
| Price list | `price-list` | `crm:price-list:read`, `crm:price-list:manage` | 2 |
| Quotation | `quotation` | `crm:quotation:read`, `crm:quotation:manage`, `crm:quotation:revise`, `crm:quotation:approve` | 4 |
| Sales order | `sales-order` | `crm:sales-order:read`, `crm:sales-order:manage`, `crm:sales-order:confirm`, `crm:sales-order:cancel`, `crm:sales-order:close-remaining` | 5 |
| Contract | `contract` | `crm:contract:read`, `crm:contract:manage`, `crm:contract:approve` | 3 |
| Payment | `payment` | `crm:payment:read`, `crm:payment:record`, `crm:payment:allocate`, `crm:payment:reverse` | 4 |
| Receivable | `receivable` | `crm:receivable:read`, `crm:receivable:export` | 2 |
| Credit limit | `credit-limit` | `crm:credit-limit:read`, `crm:credit-limit:manage`, `crm:credit-override:approve` | 3 |
| RMA | `rma` | `crm:rma:read`, `crm:rma:manage`, `crm:rma:approve`, `crm:rma:settle` | 4 |
| Ticket | `ticket` | `crm:ticket:read`, `crm:ticket:manage`, `crm:ticket:assign`, `crm:ticket:close` | 4 |
| SLA | `sla` | `crm:sla:read`, `crm:sla:manage` | 2 |
| CSAT | `csat` | `crm:csat:read`, `crm:csat:manage` | 2 |
| Activity | `activity` | `crm:activity:read`, `crm:activity:manage` | 2 |
| Task | `task` | `crm:task:read`, `crm:task:manage` | 2 |
| Report | `report` | `crm:report:read`, `crm:report:export` | 2 |
| Settings | `settings` | `crm:settings:read`, `crm:settings:manage` | 2 |
| Audit | `audit` | `crm:audit:read` | 1 |
| Document | `document` | `crm:document:read`, `crm:document:output` | 2 |
| **Tổng** | — | — | **63** |

- **Quyền mặc định:** `TENANT_OWNER`, `TENANT_ADMIN` nhận toàn bộ 63 mã qua `ModulePermissionSeeder` (giống 10 module hiện hữu). **Owner-confirmed 2026-12-22:** bổ sung 3 vai trò hệ thống `CFO` (CFO/Kế toán trưởng), `BRANCH_MANAGER` (Quản lý Chi nhánh), `AUDITOR` (Kiểm toán) và seed/default mapping cho các vai trò nghiệp vụ theo ma trận đầy đủ tại [DES-API-S14-001](../06_designs/api/01_DES-API-S14-001_crm_api_design.md) §1.5; seed idempotent, không nới quyền hệ thống role khác ngoài mapping đã duyệt. `CRM_ADMIN`/`TENANT_ADMIN` cấu hình tenant; mọi role nghiệp vụ vẫn bị `CrmSodGuard` chặn tự duyệt.
- **Ma trận Data Scope:** permission chỉ kiểm chức năng; phạm vi dữ liệu (`OWN/TEAM/BRANCH/ALL`) kiểm bởi `CrmDataScopeService` dựa trên `SecurityContextService` + `branch_id`/`org-structure` + `owner_employee_id`/`team_id`. Ma trận 9 vai trò × permission × data scope mặc định tại [DES-API-S14-001](../06_designs/api/01_DES-API-S14-001_crm_api_design.md) §1.5; chi tiết cơ chế tại `DES-ARCH-S14-001` §5.1.

---

## 5. Danh Sách Thay Đổi Implementation (Chưa Thực Hiện — Đặc Tả Cho Task Sau Gate DES)

> Tất cả đường dẫn dưới đây là **đề xuất thay đổi ở bước implementation**; đợt 2026-12-22 không sửa các file này.

### 5.1. Backend / module registry / build

| # | File / đường dẫn | Thay đổi cụ thể | Ghi chú |
| :---: | :--- | :--- | :--- |
| 1 | `src/backend/src/main/java/com/vn9melody/openerp/core/module/ModuleKey.java` | Thêm `CRM("crm", "com.vn9melody.openerp.plugins.crm.")` | Enum 11 giá trị |
| 2 | `src/backend/src/main/java/com/vn9melody/openerp/core/module/ModuleRegistry.java` | Thêm `ModuleDescriptor` CRM (63 permission, 8 dependency, 1 screen + 11 child, 1 contribution, eventSubscriptions); thêm package map `com.vn9melody.openerp.plugins.crm.` → `CRM`; cập nhật Javadoc "10" → "11" | Registry 11 module, 157 module permission |
| 3 | `plugins/pom.xml` | Thêm `<module>crm</module>` | Cùng parent `plugins-parent` |
| 4 | `plugins/crm/pom.xml` | Tạo mới `artifactId=plugin-crm`; dependency `plugin-persistence-spi`, `plugin-sdk`, `quarkus-hibernate-orm-panache`, `quarkus-hibernate-orm`, `quarkus-agroal`, `quarkus-jdbc-postgresql`, `quarkus-rest-jackson`, `quarkus-redis-client`, `quarkus-smallrye-health`, test `quarkus-junit5`, `rest-assured`, `flyway-core`, `flyway-database-postgresql` | Theo mẫu `plugins/inventory/pom.xml` |
| 5 | `src/backend/pom.xml` | Thêm dependency `com.vn9melody.openerp.plugins:plugin-crm` classifier `lib` | Giống khai báo `plugin-inventory` |
| 6 | `src/backend/src/main/resources/application.properties` | Thêm 5 property `quarkus.hibernate-orm."pu-crm".{datasource=<default>,multitenant=DATABASE,packages=com.vn9melody.openerp.plugins.crm.entity,database.generation=none,dialect=org.hibernate.dialect.PostgreSQLDialect}` | PU thứ 11 |
| 7 | `plugins/crm/src/main/java/com/vn9melody/openerp/plugins/crm/entity/**` | 41 entity `@Entity` + `@RegisterEntity(moduleKey="crm", table="crm_*", schema="public", ...)`; `@Table(name="crm_*")`; `@PersistenceUnit("pu-crm")` ở repository | 41 entity mới |
| 8 | `plugins/crm/src/main/java/com/vn9melody/openerp/plugins/crm/tenancy/CrmPuSchemaTenantResolver.java`, `CrmPuSchemaConnectionResolver.java` | Resolver PU `pu-crm` theo mẫu `*PuSchema*Resolver` hiện hữu | `public` schema + GUC + `SET LOCAL ROLE openerp_app` |
| 9 | `plugins/crm/src/main/java/com/vn9melody/openerp/plugins/crm/resource/**` | REST `/api/v1/crm/**`; `@RequirePermission("crm:*")`; 4 khuôn mẫu response | Theo `DES-API-S14-001` |
| 10 | `plugins/crm/src/main/java/com/vn9melody/openerp/plugins/crm/service/**`, `api/**` | Domain service, outbox publisher, `ModuleEventHandler`; DTO record | Theo `DES-ARCH`/`DES-API` |
| 11 | `plugins/crm/web/src/**` | Angular project UI (`op-crm-app`), i18n `vi/en`, shared components | Theo `DES-UI-S14-001` |
| 12 | `src/frontend/shared/module-host/module-key.ts` | Thêm `CRM: 'crm'` và vào `MODULE_KEYS` | Đồng bộ 1-1 Java |
| 13 | `scripts/build-web-sme.mjs` | Thêm `{ key: 'crm', project: 'crm-plugin', source: 'plugins/crm/web' }`; build đủ 11 module `main.js` | `validateOutput` yêu cầu đủ 11 |
| 14 | `src/frontend/web/angular.json` | Thêm project `crm-plugin` (`sourceRoot: ../../../plugins/crm/web/src`, `outputPath.base: dist/modules/crm`, assets i18n, styles) | Không ghi vào `plugins/crm/src/main/resources/META-INF/resources` |
| 15 | `src/backend/src/main/resources/db/migration/V12.14.0__crm_module_schema.sql` | Tạo 41 bảng `crm_*`, PK/FK/index/constraint; `ENABLE`+`FORCE` RLS + policy tenant + grant `openerp_app`; invariant checks | Additive sau `V12.13.0` |
| 16 | `src/backend/src/main/resources/db/migration/V12.15.0__crm_module_seed.sql` | Backfill `tenant_modules` cho CRM (mỗi tenant trừ system tenant, `ACTIVE`, `source='DEFAULT'`, `ON CONFLICT DO NOTHING`) | Idempotent; không sửa V12.12 |
| 17 | `src/backend/src/main/resources/db/migration/V12.14.0` (contract view nếu cần) | Không tạo view bắt buộc; nếu tạo `api_crm_*_v` cho báo cáo thì ghi rõ trong migration + grant SELECT | Tùy chọn; module không bắt buộc dùng view |
| 18 | `src/frontend/web/public/i18n/{vi,en}.json`, `src/frontend/mobile/public/i18n/{vi,en}.json`, `plugins/crm/web/src/i18n/{vi,en}.json` | Thêm key `MODULE_CRM_NAME/DESCRIPTION`, `CRM_*` đầy đủ, parity `vi`/`en` | 100% i18n, Zero-Emoji |
| 19 | `AGENTS.md` + docs kiến trúc/blueprint/module count (`docs/README.md`, `docs/08_developer_guides/*`, tài liệu liệt kê 10 module) | Cập nhật 10 → 11 module sau khi implementation hoàn tất + kiểm chứng | Không sửa trong đợt docs-only này |
| 20 | Màn quản trị module (`/settings/modules`, `/platform/modules`) | Không cần code riêng (dựng từ registry); xác nhận hiển thị 11 module, toggle CRM kiểm dependency/permission/audit | Regression matrix module admin |
| 21 | `src/backend/src/main/java/com/vn9melody/openerp/core/module/ModulePermissionSeeder.java` (hoặc seeder CRM được gọi sau) | Seed idempotent 3 vai trò hệ thống mới `CFO`, `BRANCH_MANAGER`, `AUDITOR` + role defaults 9 vai trò theo ma trận `DES-API` §1.5; gán `crm:*` theo ma trận; test role/permission/data scope (không nới quyền ngoài mapping) | Owner-confirmed 2026-12-22 — vai trò & Tenant config |

### 5.2. Test cần cập nhật (khi implementation)

| File test | Thay đổi |
| :--- | :--- |
| `src/backend/src/test/java/com/vn9melody/openerp/arch/ModuleBoundaryArchitectureTest.java` | `MODULE_PACKAGES.put("crm", ModuleKey.CRM)`; `EXPECTED_ENTITY_COUNT` thêm `"crm" -> 41` (tổng 149); `MODULE_PERMISSION_PREFIX` thêm `ModuleKey.CRM -> "crm"`; assertions 10→11 module, 96→159 permission, 108→149 entity, resourceCount 11; `CROSS_MODULE_ALLOWLIST` giữ rỗng (CRM không được tham chiếu internal module khác); forbidden token list giữ nguyên |
| `src/backend/src/test/java/com/vn9melody/openerp/core/module/ModuleRegistryTest.java` | 10→11 module; tập key thêm `"crm"`; permission module 94→157, tổng 96→159; dependency CRM theo §3.1; `dependentsOf(WORKFLOW)` thêm `CRM`; `dependentsOf(CATALOG)`/`ORG_STRUCTURE` thêm CRM; `moduleForPackage("...plugins.crm.resource")` → `CRM`; screen `/apps/crm` + entry `/modules/crm/main.js` |
| `src/backend/src/test/java/com/vn9melody/openerp/core/module/ModuleFoundationIntegrationTest.java` | Boot **11** PU; `tenant_modules` ACTIVE = 11; seeded permissions = 159; `GET /api/v1/modules` items=11 có `crm`; `ui-manifest` có screen `/apps/crm`; Entity Registry có `moduleKey="crm"` |
| `src/backend/src/test/java/com/vn9melody/openerp/db/UnifiedSchemaRlsTest.java` | Danh sách bảng module thêm 41 `crm_*` (110 → **151** bảng gồm `tenant_modules` + `module_outbox_events`); test RLS fail-closed + cross-tenant cho bảng CRM; test V12.15 backfill CRM `ACTIVE` cho tenant hiện hữu (V12.12 historical assertion 10 giữ nguyên hoặc chạy thêm V12.15) |
| `src/backend/src/test/java/com/vn9melody/openerp/modules/platform/PlatformTenantModuleApiTest.java` | `GET /api/v1/platform/tenants/{id}/modules` trả 11 module; toggle CRM có audit |
| Test module `plugins/crm/src/test/java/**` (mới) | Integration test PostgreSQL/Redis thật cho API/domain/RLS/concurrency/outbox; **không** viết `.spec.ts` |
| Các test khác nếu grep phát hiện đếm 10/94/96/108/110 | Cập nhật đồng bộ; không nới assertion thành "≥" |

---

## 6. Module Tắt/Bật, Backup/Rollback & Chống Hồi Quy

### 6.1. Bật/tắt module

- Mặc định: `defaultEnabled = true`; tenant mới nhận 11 row `tenant_modules` (`enableDefaults`); tenant hiện hữu nhận thêm row CRM qua V12.15.
- **Tắt CRM:** ẩn khỏi `ui-manifest`/menu; request `/api/v1/crm/**` bị `ModuleAccessFilter` chặn `403 MODULE_DISABLED_FOR_TENANT` (`params.module="crm"`); dữ liệu 41 bảng **giữ nguyên**; bật lại phục hồi dữ liệu cũ.
- **Dependency:** tắt `inventory`/`workflow`/`form`/`document-template` khi CRM ACTIVE → `TenantModuleService` trả `409 MODULE_DEPENDENCY_CONFLICT` (nếu CRM khai báo dependency tương ứng); tắt CRM trước là hợp lệ. Nếu một module phụ thuộc bị tắt ngoài luồng (dữ liệu cũ), contract/call fail-closed và UI thông báo cấu hình.
- **Event:** outbox dispatcher có sẵn đánh dấu `SKIPPED` khi source/target module disabled; không xử lý CRM khi CRM tắt; khi bật lại event mới sẽ xử lý, event cũ đã `SKIPPED` không tự chạy lại (ghi nhận ở job/ops).

### 6.2. Backup / rollback

- Trước khi chạy `V12.14.0`/`V12.15.0`: backup PostgreSQL (`pg_dump` hoặc cơ chế `sme:backup` hiện hữu) + xác nhận Flyway history; migration chỉ additive, không sửa bảng/dữ liệu 10 module.
- Rollback ứng dụng: tắt module CRM (nếu cần) hoặc deploy lại bản trước; **không** xóa 41 bảng để tránh mất dữ liệu tenant. Khôi phục schema: restore backup nếu migration lỗi giữa chừng (Flyway transaction) — quy trình tại deployment guide.
- Tắt module không xóa dữ liệu; bảng `crm_*` giữ dữ liệu để bật lại.

### 6.3. Rủi ro hồi quy 10 module hiện hữu

| Vùng chạm | Rủi ro | Kiểm chứng bắt buộc |
| :--- | :--- | :--- |
| `ModuleRegistry` 10 → 11 | UI manifest 10 module đổi số lượng; menu thêm CRM; test đếm | `ModuleRegistryTest`, `ModuleFoundationIntegrationTest`, browser manifest 10 module cũ vẫn đúng |
| `ModuleAccessFilter` package map | Package lạ bị chặn; CRM map đúng | Test permission/module map CRM + 10 module |
| `plugins/pom.xml`/`src/backend/pom.xml` | Build/library `lib` lỗi; boot 11 PU | Maven build + Quarkus boot test trên PostgreSQL/Redis thật |
| `application.properties` | Cấu hình PU sai làm boot fail | Boot + Entity Registry 149 entity |
| `build-web-sme.mjs`/`angular.json` | Build web 11 module lỗi/thời gian; module cũ không bị ghi đè | Build exit 0, đủ 11 `main.js`, md5/style token, served==local |
| `module-key.ts` | FE không nhận `crm` | Manifest/host resolve `/apps/crm` + 10 key cũ giữ nguyên |
| Migration V12.14/V12.15 | RLS thiếu bảng → migration fail có chủ đích; backfill trùng | UnifiedSchemaRlsTest + idempotency test |

---

## 7. Phương Án Bị Loại

| Phương án | Lý do không chọn |
| :--- | :--- |
| Tách CRM thành runtime/process riêng với giao thức mạng nội bộ | Trái ADR-S22-001/ADR-S22-002 (modular monolith in-process); tăng vận hành; không rollback chung transaction |
| Hàng đợi/broker ngoài cho tích hợp liên module | Trái ADR-S22-001/AGENTS điều cấm #24; ngoài mặc định SME 4 container |
| CRM là "plugin" có lifecycle cài/gỡ riêng | Trái ADR-S22-005 D-040/D-041 (module registry tĩnh, `tenant_modules` bật/tắt, không install/uninstall) |
| Đưa logic CRM vào Core | Trái nguyên tắc Core không chứa nghiệp vụ chuyên biệt (AGENTS điều cấm #3) |
| Schema `tenant_<id8>_crm` riêng | Trái ADR-S22-003 (một schema `public` + `tenant_id` + RLS) |

---

## 8. Hệ Quả

- **Tích cực:** CRM có vị trí chính thức trong registry, manifest, permission, entity registry, migration; tích hợp in-process đúng chuẩn; vận hành giữ 4 container SME; test/QA có contract rõ.
- **Tiêu cực / nợ kỹ thuật dự kiến:** phải cập nhật nhiều test đếm 10→11 và danh sách bảng; phải bổ sung contract `PROPOSED` ở `inventory`/`document-template`/`in-app-notification` (không thuộc code CRM); module mới có 41 bảng/63 permission → thời gian migration/build/test tăng; `ModuleRegistryTest` phải cập nhật dependency set.
- **Không thay đổi:** 10 module hiện hữu giữ nguyên key/version/permission/route; `tenant_modules` cũ không bị ghi đè (V12.15 chỉ insert CRM nếu chưa có).

---

## 9. Liên Kết

- [SOL-S14-001](./01_SOL-S14-001_crm_module_solution.md) · [ADR-S14-002](./03_ADR-S14-002_crm_inprocess_integration_contracts.md)
- [DES-ARCH-S14-001](../06_designs/architecture/01_DES-ARCH-S14-001_crm_module_architecture.md) · [DES-DB-S14-001](../06_designs/db/01_DES-DB-S14-001_crm_database_design.md) · [DES-API-S14-001](../06_designs/api/01_DES-API-S14-001_crm_api_design.md) · [DES-UI-S14-001](../06_designs/ui/01_DES-UI-S14-001_crm_ui_design.md) · [TRACE-S14-001](../06_designs/01_TRACE-S14-001_crm_traceability.md)
- [ADR-S22-001](../../sprint_22_modular_monolith/05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md) · [ADR-S22-002](../../sprint_22_modular_monolith/05_solutions/03_ADR-S22-002_module_structure_and_inprocess_boundaries.md) · [ADR-S22-003](../../sprint_22_modular_monolith/05_solutions/04_ADR-S22-003_unified_schema_rls_and_legacy_migration.md) · [ADR-S22-004](../../sprint_22_modular_monolith/05_solutions/05_ADR-S22-004_single_web_app_and_module_ui.md) · [ADR-S22-005](../../sprint_22_modular_monolith/05_solutions/06_ADR-S22-005_module_registry_toggle_and_permissions.md)
