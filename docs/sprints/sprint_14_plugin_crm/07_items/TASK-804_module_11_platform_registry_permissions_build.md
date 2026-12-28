# [TASK-804] Module #11 platform — ModuleKey/ModuleRegistry, 63 permission, role seed, POM/build config & baseline tests (Sprint 14 — `FEAT-88`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `TASK-804` / Task triển khai (Bước 07) / Sprint 14 — `sprint_14_plugin_crm` |
| Severity / trạng thái | **High** / **QA verified — `TR-S14-001` 1.2 Pass + retest 1.3–1.6; **Done — Sprint 14 Closed** (2026-12-28; `REV-S14-007` 1.0 PASS; PR #194 merged `57e8a46a`)** (PM reconciled 2026-12-28; Owner acceptance đã ghi nhận 2026-12-28 (phiên chính, "ok đóng được sprint 14 rồi"); independent reviewer `REV-S14-007` 1.0 PASS (2026-12-28, baseline `40da5cf1`; 0 Critical/High/Medium/Low mới; `IR-07`/`IR-08`/`IR-09` đã đóng); TR 1.6 + evidence r5 + guides sync đã commit/push; PR #192 đã merge tại `bf1133d2` (2026-12-28); PR #194 merged `57e8a46a` (2026-12-28)) |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-qa` (kiểm sau handoff) / PM Gate DoD; independent reviewer `REV-S14-007` 1.0 PASS (2026-12-28) |
| Ngày / input version | 2026-12-22 / `READ-S14-001` 2.1; `CONF-S14-001` 3.0; `SOL-S14-001` 1.1; `ADR-S14-001` 1.1; `ADR-S14-002` 1.1; `DES-ARCH/DB/API/UI-S14-001` 1.1; `TRACE-S14-001` 1.1; `REV-S14-002` 1.0 (PM Gate DES PASS có điều kiện); baseline code `origin/develop` `2df114d8` (chưa gồm tài liệu Sprint 14; chốt commit sau khi PR #178/#179 merge) |
| depends_on / blocks | depends_on: `FEAT-88` · blocks: `TASK-805`, `TASK-806`, `TASK-807`, `TASK-808`, `TASK-810` · parent: [`FEAT-88`](./FEAT-88_crm_module_11_inprocess.md) |
| Write scope (dự kiến) | Chỉ các đường dẫn dưới đây + cập nhật chính file item này và handoff/bằng chứng Dev theo quy định; **không** sửa ngoài scope, không sửa migration cũ, không `.spec.ts`, không H2/mock DB |

## 1. Mục tiêu & phạm vi

Đưa `crm` thành module thứ 11 in-process đúng `ADR-S14-001` 1.1: `ModuleKey.CRM("crm", "com.vn9melody.openerp.plugins.crm.")`, descriptor 63 permission/8 dependency/screen `/apps/crm`+11 child/contribution/eventSubscriptions, package map, `plugin-crm` artifact `lib`, backend dependency, `pu-crm` (5 property) + resolver scaffold, `module-key.ts`, `build-web-sme.mjs`/`angular.json` project `crm-plugin` + tối thiểu shell để build 11 module pass; seed idempotent 3 role hệ thống mới `CFO`, `BRANCH_MANAGER`, `AUDITOR` + mapping 9 vai trò theo `DES-API` §1.5; cập nhật test registry/permission/module lifecycle trên PostgreSQL/Redis thật. Chưa viết nghiệp vụ CRM (thuộc TASK-808/809).

**Nguồn & hợp đồng:** [CONF-S14-001 3.0](../04_confirmation/01_CONF-S14-001_sprint_14_scope_and_ac.md) (AC `AC-02, AC-17, AC-24; hỗ trợ AC-01/21/34`), [DES-ARCH/DB/API/UI](../06_designs/01_TRACE-S14-001_crm_traceability.md) 1.1, [REV-S14-002](../09_review/02_REV-S14-002_design_gate.md) 1.0, `AGENTS.md` + rule hiện hành; docs-only hiện tại, **chưa dispatch Dev** (chờ chỉ thị triển khai).

**Write scope đường dẫn cụ thể:**

- `src/backend/src/main/java/com/vn9melody/openerp/core/module/ModuleKey.java`
- `src/backend/src/main/java/com/vn9melody/openerp/core/module/ModuleRegistry.java`
- `src/backend/src/main/java/com/vn9melody/openerp/core/module/ModulePermissionSeeder.java (hoặc seeder CRM được gọi sau permission seed)`
- `plugins/pom.xml`
- `src/backend/pom.xml`
- `src/backend/src/main/resources/application.properties (thêm `pu-crm`; không đổi 10 PU cũ)`
- `plugins/crm/pom.xml`
- `plugins/crm/src/main/java/com/vn9melody/openerp/plugins/crm/** (chỉ skeleton platform: package root, tenancy `CrmPuSchemaTenantResolver`/`CrmPuSchemaConnectionResolver`; không viết nghiệp vụ)`
- `src/frontend/shared/module-host/module-key.ts`
- `scripts/build-web-sme.mjs`
- `src/frontend/web/angular.json (project `crm-plugin`)`
- `plugins/crm/web/src/main.ts + tối thiểu bootstrap shell cho build 11 module (TASK-810 thay bằng app thật)`
- `src/backend/src/test/java/com/vn9melody/openerp/core/module/ModuleRegistryTest.java`
- `src/backend/src/test/java/com/vn9melody/openerp/core/module/ModuleFoundationIntegrationTest.java`
- `src/backend/src/test/java/com/vn9melody/openerp/modules/platform/PlatformTenantModuleApiTest.java`
- `plugins/crm/src/test/java/com/vn9melody/openerp/plugins/crm/CrmRolePermissionIntegrationTest.java (mới)`
- `docs/sprints/sprint_14_plugin_crm/07_items/TASK-804_module_11_platform_registry_permissions_build.md`

## 2. Deliverables / Output cần bàn giao

- Code thay đổi đúng write scope; 11 module/157 module permission/159 tổng permission; `ModuleKey.CRM` đồng bộ Java↔TS; manifest `/apps/crm`; toggle off/on fail-closed 403 `MODULE_DISABLED_FOR_TENANT`.
- Role seed idempotent 3 vai trò mới + mapping 9 vai trò theo `DES-API` §1.5 (không nới quyền role khác ngoài mapping; `TENANT_OWNER`/`TENANT_ADMIN` all 63); test role/permission/data scope trên PostgreSQL/Redis thật.
- Test registry/foundation/platform + role permission pass; evidence log/lệnh vào handoff Dev (hoặc ghi trong item) — không commit `.tmp`/artifact.
- Cập nhật item file này + ghi rõ phần còn phụ thuộc TASK-805/808/812 (entity count 149, RLS 151, architecture counts).

## 3. Cách kiểm chứng & điều kiện hoàn thành (DoD task)

- `mvn -f plugins/pom.xml -pl crm -am test` (hoặc lệnh Maven tương ứng) + test backend module/permission/role trên PostgreSQL & Redis thật (không H2/mock DB); ghi DB test riêng.
- `mvn -f src/backend/pom.xml test` cho `ModuleRegistryTest`, `ModuleFoundationIntegrationTest`, `PlatformTenantModuleApiTest` và các test bị ảnh hưởng; không nới assertion thành `>=`.
- Kiểm `ModuleAccessFilter` package map `com.vn9melody.openerp.plugins.crm.resource` → CRM; module 10 cũ giữ nguyên key/permission/route.
- Kiểm build web tối thiểu 11 module hoặc ghi rõ blocker nếu chờ TASK-810; `i18n:check` không lỗi do module key.
- Boundary Jandex: không import internal module khác, không token cấm; cập nhật kỳ vọng entity/resource đầy đủ ở TASK-812 sau khi có entity/resource.

- Ghi rõ lệnh đã chạy/chưa chạy, môi trường (PostgreSQL/Redis thật, schema/DB test riêng, không reset dữ liệu chung), kết quả thực tế; cập nhật trạng thái item + handoff; không tuyên bố QA Done/Closed thay QA/Owner.
- Không commit/push/PR nếu chưa có chỉ thị rõ ràng của người dùng/PM.

## 4. Lưu ý & giới hạn

- Không sửa `docs/sprints/sprint_14_plugin_crm/**` ngoài cập nhật item này (PM sở hữu reading guide/index); không sửa AGENTS/rules; không đổi 10 module hiện hữu.
- Build web 11/11 thật chỉ được chốt sau TASK-810/811; TASK-804 chỉ đảm bảo cấu hình project/shell không làm vỡ build.
- TASK-806/807 có thể chạy song song sau TASK-804; TASK-805 chạy sau TASK-804; TASK-808 chờ 804+805+806+807.
- Quy tắc chung: tenant `tenant_id` từ phiên đã xác thực + RLS fail-closed dưới `openerp_app`; không import internal module khác; API 4 khuôn mẫu + `code` UPPER_SNAKE_CASE + `ResponseKey` + DTO record + `@JsonProperty` snake_case; 100% i18n/Zero-Emoji; stable ID; không `.spec.ts`; test PostgreSQL/Redis thật; không sửa code/DB ngoài phạm vi.
- `REV-S14-002` là **PM Gate DES PASS có điều kiện**; independent reviewer **Pending**; điều kiện Gate phải được giữ trong handoff/QA/closure.

## 4A. Work Order Phase 1 — dispatched `sdlc-developer` (2026-12-22)

| Mục work order | Nội dung |
| :--- | :--- |
| 1. Mục tiêu / AC / phạm vi | Triển khai nền tảng module #11 `crm` in-process đúng `ADR-S14-001` 1.1: `ModuleKey.CRM`, descriptor 63 permission/8 dependency/screen `/apps/crm`+11 child/contribution/eventSubscriptions, package map, `plugin-crm` artifact `lib`, `pu-crm` + resolver scaffold, `module-key.ts`, `build-web-sme.mjs`/`angular.json` project `crm-plugin` + shell tối thiểu build 11 module, seed idempotent 3 role `CFO`/`BRANCH_MANAGER`/`AUDITOR` + mapping 9 vai trò theo `DES-API` §1.5, cập nhật test registry/permission/module lifecycle/role trên PostgreSQL/Redis thật. AC: `AC-02, AC-17, AC-24` (hỗ trợ `AC-01/21/34`). **Không** viết nghiệp vụ CRM (`TASK-808/809`); không sửa ngoài write scope §1; không sửa AGENTS/rules; không sửa migration cũ; không `.spec.ts`; không H2/mock DB; không commit/push/PR. |
| 2. Input + version + baseline | `READ-S14-001` 2.2; `CONF-S14-001` 3.0; `SOL-S14-001` 1.1; `ADR-S14-001` 1.1; `ADR-S14-002` 1.1; `DES-ARCH/DB/API/UI-S14-001` 1.1; `TRACE-S14-001` 1.1; `REV-S14-002` 1.0 (điều kiện `C-01..C-06`); chỉ thị Owner 2026-12-22 "hoàn thành sprint 14 đi nhé". Baseline: nhánh `docs/sprint-14-crm-monolith-rework`, HEAD `9bf01cbb`, working tree sạch; môi trường local 4 container healthy (PostgreSQL/Redis thật), Java 21, Maven 3.9.12, Node 24. |
| 3. Owner / write scope / depends_on | Owner `sdlc-developer`; PM giám sát; QA kiểm sau handoff. Write scope: đúng danh sách đường dẫn §1 (ModuleKey, ModuleRegistry, ModulePermissionSeeder/seeder CRM, `plugins/pom.xml`, `src/backend/pom.xml`, `application.properties` chỉ thêm `pu-crm`, `plugins/crm/pom.xml`, `plugins/crm/.../crm/**` skeleton platform + tenancy resolver, `module-key.ts`, `build-web-sme.mjs`, `angular.json` project `crm-plugin`, `plugins/crm/web/src/main.ts` + shell tối thiểu, 4 file test ghi trong §1, chính file item này). `depends_on: FEAT-88`; `blocks: TASK-805/806/807/808/810`. |
| 4. Output bàn giao | Code trong working tree đúng write scope; 11 module/157 module permission/159 tổng permission; `ModuleKey.CRM` đồng bộ Java↔TS; manifest `/apps/crm` + 11 child; toggle off/on fail-closed 403 `MODULE_DISABLED_FOR_TENANT`; role seed idempotent 3 vai trò mới + mapping 9 vai trò (không nới quyền role khác; `TENANT_OWNER`/`TENANT_ADMIN` all 63); test registry/foundation/platform/role pass trên PostgreSQL/Redis thật; cập nhật file item này (trạng thái In Review + handoff: file đổi, lệnh đã chạy + kết quả thật, giới hạn, việc còn phụ thuộc TASK-805/808/812). |
| 5. Kiểm chứng / DoD | `mvn -f plugins/pom.xml -pl crm -am test` (hoặc lệnh Maven tương ứng) + test backend module/permission/role trên PostgreSQL & Redis thật, DB test riêng, không reset dữ liệu chung; `mvn -f src/backend/pom.xml test` cho `ModuleRegistryTest`, `ModuleFoundationIntegrationTest`, `PlatformTenantModuleApiTest` và test bị ảnh hưởng (không nới assertion thành `>=`); `ModuleAccessFilter` map package `...plugins.crm.resource` → CRM, 10 module cũ giữ nguyên; build web tối thiểu 11 module (hoặc ghi rõ blocker chờ TASK-810) + `i18n:check` không lỗi do module key; boundary Jandex không import internal module khác. Ghi rõ lệnh đã/chưa chạy, môi trường, kết quả thực tế; không tuyên bố QA Done/Closed. Điều kiện Gate DES `C-01..C-06` giữ nguyên. |

## 4B. Handoff Dev — TASK-804 (2026-12-22, `sdlc-developer`)

> Trạng thái bàn giao: **In Review** — chưa Done/QA Pass/Closed. Không commit/push/PR; toàn bộ thay đổi giữ ở working tree. Independent reviewer **Pending**; QA/TR **Pending**. Điều kiện Gate DES `C-01..C-06` (`REV-S14-002`) giữ nguyên.

### 4B.1. Baseline & phạm vi đã thực hiện

- Baseline: nhánh `docs/sprint-14-crm-monolith-rework`, HEAD `9bf01cbb`; giữ nguyên các thay đổi docs dispatch sẵn có của PM (`00_READING_GUIDE.md`, `task_board.md`, `work_log.md`, `changelog.md`, chính item này).
- Không sửa ngoài write scope; không sửa AGENTS/rules, migration cũ, 10 module hiện hữu (chỉ các file build/registry được liệt kê), không `.spec.ts`, không H2/mock DB, không commit/push/PR.
- Kết quả chính:
  - `ModuleKey.CRM("crm", "com.vn9melody.openerp.plugins.crm.")` (11 enum); `ModuleKey` frontend thêm `CRM: 'crm'` + `MODULE_KEYS` (đồng bộ Java↔TS 1-1).
  - `ModuleRegistry`: 11 module / **157** module permission / **159** tổng permission; descriptor CRM version `1.0.0`, 8 dependency (`CATALOG`, `ORG_STRUCTURE`, `EMPLOYEE`, `FORM`, `WORKFLOW`, `DOCUMENT_TEMPLATE`, `IN_APP_NOTIFICATION`, `INVENTORY`), 63 permission `crm:*`, platforms DESKTOP+MOBILE, `defaultEnabled=true`, order 165; screen `/apps/crm` (`op-crm-app`, `crm:workspace:read`, icon `users`, itemId `crm-menu-root`, 11 children đúng ADR §3.3); contribution `crm-my-tasks-item` (slot `core.layout.user-menu.items`, titleKey `CRM_MENU_MY_TASKS`, permission `crm:task:read`, order 30, BOTH, tag `op-crm-menu-item`, icon `check-square`, isolation null); 7 `eventSubscriptions`; package map `com.vn9melody.openerp.plugins.crm.` → `CRM` (chuyển `Map.of` → `Map.ofEntries` cho 11 entry).
  - Seed idempotent: `CrmRolePermissionMatrix` (63 permission + 9 role defaults + data scope mặc định theo `DES-API` §1.5) và `CrmRolePermissionSeeder` (`StartupEvent`, JDBC transaction): upsert 63 permission `crm:*` (`is_system=false` cùng khuôn `ModulePermissionSeeder`), ensure 9 role toàn cục `tenant_id NULL`/`is_system=true` (3 vai trò mới `CFO`, `BRANCH_MANAGER`, `AUDITOR` + 6 role nghiệp vụ `TELESALES`, `SALES_REP`, `SALES_MANAGER`, `AR_ACCOUNTANT`, `CS_STAFF`, `CRM_ADMIN`), grant đủ 63 cho `TENANT_OWNER`/`TENANT_ADMIN`, grant mapping 9 vai trò; không nới quyền `GENERAL_MANAGER`/`STAFF`/`VIEWER` hay role khác. `ModulePermissionSeeder` cập nhật Javadoc 157+2=159 và ghi nhận seeder CRM.
  - Build/module: `plugins/pom.xml` thêm `<module>crm</module>`; `plugins/crm/pom.xml` (`artifactId=plugin-crm`, classifier `lib` theo `plugins-parent`); `src/backend/pom.xml` thêm `plugin-crm` classifier `lib`; `application.properties` thêm đúng 5 property `quarkus.hibernate-orm."pu-crm".*` (không đổi 10 PU cũ); `CrmPuSchemaTenantResolver`/`CrmPuSchemaConnectionResolver` theo mẫu inventory; **không** thêm entity/nghiệp vụ/resource CRM (TASK-808/809).
  - Frontend shell: `module-key.ts`; `scripts/build-web-sme.mjs` thêm `{ key: 'crm', project: 'crm-plugin', source: 'plugins/crm/web' }` (validateOutput đủ 11); `angular.json` project `crm-plugin` (`sourceRoot ../../../plugins/crm/web/src`, `outputPath dist/modules/crm`, deployUrl `/modules/crm/`, assets `public/i18n` → `i18n`); shell tối thiểu `plugins/crm/web/**` (`op-crm-app`, shared `PageHeaderComponent` + `TranslatePipe`, `CrmI18nService`, i18n vi/en tối thiểu 16 key, `styles.css`); không `.spec.ts`.

### 4B.2. File đã sửa/tạo

- Sửa:
  - `src/backend/src/main/java/com/vn9melody/openerp/core/module/ModuleKey.java`
  - `src/backend/src/main/java/com/vn9melody/openerp/core/module/ModuleRegistry.java`
  - `src/backend/src/main/java/com/vn9melody/openerp/core/module/ModulePermissionSeeder.java` (Javadoc; logic seed permission giữ nguyên)
  - `plugins/pom.xml`
  - `src/backend/pom.xml`
  - `src/backend/src/main/resources/application.properties` (5 property `pu-crm` + comment đếm 11)
  - `src/frontend/shared/module-host/module-key.ts`
  - `scripts/build-web-sme.mjs`
  - `src/frontend/web/angular.json` (chỉ project `crm-plugin`)
  - `src/backend/src/test/java/com/vn9melody/openerp/core/module/ModuleRegistryTest.java`
  - `src/backend/src/test/java/com/vn9melody/openerp/arch/ModuleBoundaryArchitectureTest.java`
  - `src/backend/src/test/java/com/vn9melody/openerp/core/module/ModuleFoundationIntegrationTest.java`
  - `src/backend/src/test/java/com/vn9melody/openerp/modules/platform/PlatformTenantModuleApiTest.java`
  - `docs/sprints/sprint_14_plugin_crm/07_items/TASK-804_module_11_platform_registry_permissions_build.md`
  - `src/backend/src/test/java/com/vn9melody/openerp/core/database/SchemaFoundationTest.java` (follow-up 2026-12-22: cập nhật assertion 14 global roles theo quyết định PM)
- Tạo mới:
  - `plugins/crm/pom.xml`
  - `plugins/crm/src/main/java/com/vn9melody/openerp/plugins/crm/tenancy/CrmPuSchemaTenantResolver.java`
  - `plugins/crm/src/main/java/com/vn9melody/openerp/plugins/crm/tenancy/CrmPuSchemaConnectionResolver.java`
  - `plugins/crm/src/main/java/com/vn9melody/openerp/plugins/crm/bootstrap/CrmRolePermissionMatrix.java`
  - `plugins/crm/src/main/java/com/vn9melody/openerp/plugins/crm/bootstrap/CrmRolePermissionSeeder.java`
  - `plugins/crm/src/test/java/com/vn9melody/openerp/plugins/crm/CrmRolePermissionIntegrationTest.java`
  - `plugins/crm/src/test/java/com/vn9melody/openerp/plugins/crm/support/CrmTestEnv.java`
  - `plugins/crm/src/test/resources/application.properties`
  - `plugins/crm/web/tsconfig.json`
  - `plugins/crm/web/src/plugin-index.html`
  - `plugins/crm/web/src/plugin-main.ts`
  - `plugins/crm/web/src/styles.css`
  - `plugins/crm/web/src/app/crm-plugin-shell.component.ts`
  - `plugins/crm/web/src/app/crm-plugin-shell.component.html`
  - `plugins/crm/web/src/app/core/crm-i18n.service.ts`
  - `plugins/crm/web/src/i18n/vi.json`, `plugins/crm/web/src/i18n/en.json`

### 4B.3. Lệnh kiểm chứng & kết quả thực tế (2026-12-22)

- Môi trường: local 4 container healthy (`openerp-postgres-primary`, `openerp-redis`, `openerp-backend`, `openerp-web`); Java 21 (`openjdk 21.0.12.1`), Maven 3.9.12, Node v24.15.0. PostgreSQL 16 thật + Redis thật (DB index riêng); credentials đọc từ `.env` cục bộ (không in/log). Không reset/xóa `openerp`/`openerp_test`/volume/container.
- DB test riêng: `openerp_test_s14_804` (PostgreSQL thật; `CrmTestEnv` tạo lại + migrate từ Flyway migrations hiện hữu cho test plugin; backend integration test trỏ `quarkus.datasource.jdbc.url` sang cùng DB riêng này). Redis test dùng DB index `/7` (không flushall, key test tự xóa).
- Kết quả:
  1. `mvn -f plugins/pom.xml -pl crm -am test` → **BUILD SUCCESS** (exit 0). `CrmRolePermissionIntegrationTest`: **Tests run: 5, Failures: 0, Errors: 0, Skipped: 0**. Kiểm: seed 3 role mới + mapping 9 role đúng §1.5 trên PostgreSQL thật, `TENANT_OWNER`/`TENANT_ADMIN` đủ 63 permission, `GENERAL_MANAGER`/`STAFF`/`VIEWER` không nhận CRM permission, idempotent chạy lại (`seed()` trả 0, số dòng không đổi), Redis round-trip DB index riêng.
  2. `mvn -f plugins/pom.xml -pl crm -am -DskipTests install` → exit 0 (cài `plugin-crm` classifier `lib` vào local Maven repo để backend resolve).
  3. `mvn -f src/backend/pom.xml test -Dtest=ModuleRegistryTest,ModuleBoundaryArchitectureTest -DfailIfNoTests=false` → **BUILD SUCCESS** (exit 0): `ModuleBoundaryArchitectureTest` **5/5**, `ModuleRegistryTest` **6/6**; tổng **11 tests, 0 failures, 0 errors, 0 skipped**. Kiểm: 11 module/157/159, descriptor CRM + 11 children + contribution + 7 eventSubscriptions, package map CRM, boundary Jandex (CRM 0 `@Entity`/0 resource, giữ exact 10 module/108 entity; 11 module permission namespace; 11 module registry).
  4. `mvn -f src/backend/pom.xml test -Dtest=ModuleFoundationIntegrationTest,PlatformTenantModuleApiTest -DfailIfNoTests=false -Dquarkus.datasource.jdbc.url=jdbc:postgresql://localhost:5432/openerp_test_s14_804 -Dquarkus.datasource.username=<from .env> -Dquarkus.datasource.password=<from .env>` với `OPENERP_TEST_REDIS_HOSTS=redis://:<from .env>@localhost:6379/7` → **BUILD SUCCESS** (exit 0): `ModuleFoundationIntegrationTest` **4/4**, `PlatformTenantModuleApiTest` **4/4**; tổng **8 tests, 0 failures, 0 errors, 0 skipped**. Kiểm: boot `pu-crm` (`@PersistenceUnit("pu-crm") EntityManagerFactory` not null), `tenant_modules` ACTIVE 11, seeded permission 159, `/api/v1/modules` 11 item có `crm`, `ui-manifest` có `/apps/crm` + 11 children + contribution `crm-my-tasks-item`, toggle CRM off/on + dependency conflict (`inventory` ↔ `crm`, `catalog` dependents có `crm`) + ẩn khỏi manifest khi tắt, platform GET 11 module + toggle CRM có audit/persistence.
  5. `node scripts/build-web-sme.mjs` → **exit 0**, `done in 228.8s (11 module bundles merged)`; `validateOutput` pass đủ 11 `modules/<key>/main.js` + `styles.css` + `i18n/{vi,en}.json`; `modules/crm/main.js` 243.2 kB; merge 16 key i18n CRM vào `modules/crm/i18n/{vi,en}.json`; inject `openerp-build-token=7287bc93ec55927c`.
  6. `npm run i18n:check` → **exit 0**; `vi`/`en` 100% (0 missing/extra); các locale khác còn thiếu key pre-existing (không phát sinh do module key CRM).

### 4B.4. Phần chưa kiểm / giới hạn / blocker

- **HTTP 403 `MODULE_DISABLED_FOR_TENANT` cho endpoint CRM chưa kiểm trực tiếp** vì TASK-804 yêu cầu CRM hiện có 0 resource (boundary test assert exact 0 resource). Đã kiểm: package map `com.vn9melody.openerp.plugins.crm.resource` → `CRM`, toggle CRM off/on, ẩn khỏi `ui-manifest`/menu, dependency conflict, trạng thái `tenant_modules` fail-closed. Gate HTTP runtime sẽ được kiểm khi TASK-808/809 thêm CRM resource (dùng lại `ModuleAccessFilter` hiện hữu).
- **Blocker `SchemaFoundationTest` đã xử lý (follow-up work order PM 2026-12-22, ngoài write scope gốc TASK-804):** trước đó test có assertion `assertEquals(5, byCode.size())` cho system roles toàn cục nên fail trên DB test riêng (`expected: <5> but was: <14>`) sau khi seed 9 role CRM (`tenant_id NULL`, `is_system=true`). PM quyết định cập nhật test cho đúng hành vi thiết kế; đã sửa `src/backend/src/test/java/com/vn9melody/openerp/core/database/SchemaFoundationTest.java` để kiểm **chính xác 14 global roles** = 5 baseline `SYSTEM_ROLE_CODES` + 9 CRM role codes (`TELESALES`, `SALES_REP`, `SALES_MANAGER`, `BRANCH_MANAGER`, `AR_ACCOUNTANT`, `CFO`, `CS_STAFF`, `AUDITOR`, `CRM_ADMIN`), mọi global role có `is_system=true`/`tenant_id NULL`, giữ nguyên `containsAll(SYSTEM_ROLE_CODES)` và các assertion khác của test; không sửa `CrmRolePermissionSeeder`/`CrmRolePermissionMatrix`/migration. Kiểm chứng thật trên PostgreSQL `openerp_test_s14_804` (`OPENERP_DEPLOYMENT_MODE=SAAS`): `SchemaFoundationTest` **Tests run: 9, Failures: 0, Errors: 0, Skipped: 0, BUILD SUCCESS**. Không commit/push.
- **Rủi ro RLS production (ghi nhận cho Architect):** `roles` có FORCE RLS (policy T2 chỉ cho ghi `tenant_id = op_current_tenant()`), nên insert global role `tenant_id NULL` lúc startup cần user datasource runtime có `BYPASSRLS`/superuser (local `openerp` là superuser nên pass). Nếu runtime production không có quyền bypass, cần chuyển seed role vào Flyway migration (TASK-805) hoặc cấu hình DBA; chưa thay đổi kiến trúc trong TASK-804.
- **Chưa có `CrmDataScopeService`/entity/resource:** mapping data scope mặc định theo §1.5 được định nghĩa trong `CrmRolePermissionMatrix` và assert trong test; thực thi data scope thuộc TASK-808. Entity Registry CRM, 41 entity, 41 bảng CRM, 151 bảng RLS, resource count 11 thuộc TASK-805/808/809/812; `ModuleBoundaryArchitectureTest` giữ exact 108 entity/10 resource module + assert tường minh CRM 0.
- **UI shell tối thiểu:** `op-crm-app` hiện là placeholder (TASK-810 thay app thật); i18n module mới có 16 key vi/en, chưa thêm key `CRM_*` vào host web/mobile dictionaries (ngoài write scope; TASK-810/812). `quarkus.hibernate-orm."pu-crm".packages=...crm.entity` hiện chưa có package entity; backend boot test pass, plugin-only test log Hibernate ORM disabled do chưa có JPA entity (bình thường ở TASK-804).
- **Chưa chạy full suite backend** (chỉ các test trong write scope + `SchemaFoundationTest` sau follow-up); chưa rebuild/redeploy container backend/web (không thuộc phạm vi Phase 1 working tree; QA/closure cần rebuild + verify served==local trước khi Pass).

### 4B.5. Việc tiếp theo cho QA / các task sau

- `TASK-805`: Flyway `V12.14.0`/`V12.15.0` (41 bảng `crm_*` + RLS/FORCE/grant + backfill `tenant_modules`), `UnifiedSchemaRlsTest` 151 bảng; cân nhắc seed global roles trong migration để tránh phụ thuộc BYPASSRLS runtime; xử lý blocker `SchemaFoundationTest` theo quyết định PM.
- `TASK-806`/`TASK-807`: contract in-process inventory/document-template/notification/workflow/form.
- `TASK-808`/`809`: CRM entity/repository/resource/service; khi có resource cần test HTTP 403 `MODULE_DISABLED_FOR_TENANT` qua `ModuleAccessFilter`.
- `TASK-810`/`811`: thay UI shell thật, i18n đầy đủ, Context Continuity/table/stable ID/mobile.
- `TASK-812`: siết `ModuleBoundaryArchitectureTest` lên 149 entity/41 CRM entity/11 resource module; cập nhật docs 10→11 module; build 11 module + i18n; handoff cuối.
- QA `TASK-813`: Dual-Mode E2E + 1 TR canonical `TR-S14-001`; independent reviewer vẫn **Pending**; giữ điều kiện Gate DES `C-01..C-06`.

## 4C. PM verification — Phase 1 (2026-12-22, `sdlc-pm`)

- **Phạm vi kiểm chứng:** đối chiếu file thay đổi so với write scope §4A/§4B, đọc `ModuleKey`/`ModuleRegistry`/`CrmRolePermissionMatrix`/`CrmRolePermissionSeeder`/`module-key.ts`/`build-web-sme.mjs`/`angular.json`/shell `plugins/crm/web`, chạy lại test trên PostgreSQL/Redis thật (DB riêng `openerp_test_s14_804`, Redis `/7`, `OPENERP_DEPLOYMENT_MODE=SAAS`; credentials từ `.env` không in log), build web 11 module, `i18n:check`.
- **Kết quả thực tế (độc lập):** `mvn -f plugins/pom.xml -pl crm -am test` → **5/5 PASS, BUILD SUCCESS**; `mvn -f src/backend/pom.xml test -Dtest=ModuleRegistryTest,ModuleBoundaryArchitectureTest` → **11/11 PASS**; `ModuleFoundationIntegrationTest` + `PlatformTenantModuleApiTest` → **8/8 PASS**; `node scripts/build-web-sme.mjs` → exit 0 (11 module); `npm run i18n:check` → exit 0; follow-up `SchemaFoundationTest` → **9/9 PASS, BUILD SUCCESS** (14 global roles = 5 baseline + 9 CRM).
- **Đúng scope:** 11 module/157 module permission/159 tổng; `ModuleKey.CRM` Java↔TS; descriptor CRM + 11 child + contribution `crm-my-tasks-item` + 7 eventSubscriptions; 3 role mới `CFO`/`BRANCH_MANAGER`/`AUDITOR` + mapping 9 vai trò §1.5; `TENANT_OWNER`/`TENANT_ADMIN` all 63, role khác không nới; `plugin-crm` classifier `lib`, `pu-crm` + resolver scaffold; không viết entity/nghiệp vụ CRM; không sửa AGENTS/rules/migration cũ/`.spec.ts`.
- **Giới hạn/rủi ro chuyển tiếp:** (1) HTTP 403 `MODULE_DISABLED_FOR_TENANT` cho endpoint CRM chưa test trực tiếp do chưa có resource CRM — kiểm ở `TASK-808/809`/QA; (2) `ModuleBoundaryArchitectureTest` vẫn giữ exact 10 module/108 entity/10 resource (CRM 0 entity/resource) — `TASK-812` siết lên 149 entity/41 CRM/11 resource; (3) rủi ro RLS production: `CrmRolePermissionSeeder` insert global roles `tenant_id NULL` dưới FORCE RLS — local datasource user là superuser, production cần owner/BYPASSRLS hoặc phương án migration/DBA (`TASK-812`/Architect); (4) chưa commit/push.
- **Trạng thái sau kiểm:** `In Review — Dev handoff + PM verified 2026-12-22`; QA/independent reviewer **Pending**; giữ điều kiện Gate DES `C-01..C-06`; không tuyên bố Done/Closed.

## 5. Lịch sử

| Phiên bản | Ngày | Owner | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-22 | `sdlc-pm` | Tạo item sau Owner confirmation 2026-12-22 + PM Gate DES `REV-S14-002`; xác định scope/dependency/output/kiểm chứng; **chưa dispatch Dev** | **To Do — Ready (PM chưa dispatch Dev)** |
| 1.1 | 2026-12-22 | `sdlc-pm` | Owner-directed "hoàn thành sprint 14 đi nhé"; dispatch Phase 1 cho `sdlc-developer`; ghi work order 5 mục §4A; baseline HEAD `9bf01cbb`, working tree, không commit/push; giữ điều kiện `C-01..C-06` | **In Progress — dispatched `sdlc-developer` 2026-12-22 (Phase 1)** |
| 1.2 | 2026-12-22 | `sdlc-developer` | Dev handoff Phase 1 TASK-804: triển khai module #11 `crm` platform (ModuleKey/ModuleRegistry 11 module/157/159, descriptor 63 permission/8 dependency/screen `/apps/crm`+11 child/contribution/7 event, package map, `plugin-crm` lib + `pu-crm` resolver, CRM role/permission seeder idempotent 3 role mới + mapping 9 role, web shell `crm-plugin` build 11 module, cập nhật test registry/boundary/foundation/platform + test mới `CrmRolePermissionIntegrationTest`); kết quả thật: plugin test 5/5, backend registry+boundary 11/11, foundation+platform 8/8, web build 11/11, i18n:check exit 0; ghi blocker `SchemaFoundationTest` (14 global roles vs expected 5, ngoài write scope) và giới hạn HTTP 403 CRM chờ TASK-808/809; giữ `C-01..C-06`, independent reviewer/QA **Pending** | **In Review — Dev handoff 2026-12-22; QA/independent reviewer Pending** |
| 1.3 | 2026-12-22 | `sdlc-developer` | Follow-up work order PM: xử lý blocker `SchemaFoundationTest` — cập nhật test kiểm chính xác 14 global roles (5 baseline + 9 CRM role), mọi global role `is_system=true`/`tenant_id NULL`, giữ nguyên các assertion khác; không đổi seeder/matrix/migration. Chạy thật `SchemaFoundationTest` trên PostgreSQL `openerp_test_s14_804` (`OPENERP_DEPLOYMENT_MODE=SAAS`): Tests run 9, Failures 0, Errors 0, Skipped 0, BUILD SUCCESS. Không commit/push. | **In Review — PM verified, QA Pending** |
| 1.4 | 2026-12-22 | `sdlc-pm` | PM kiểm chứng TASK-804 (Phase 1): đối chiếu scope; chạy lại độc lập plugin CRM 5/5, backend unit 11/11, backend integration 8/8 (PostgreSQL/Redis thật DB riêng `openerp_test_s14_804` + Redis `/7`, `OPENERP_DEPLOYMENT_MODE=SAAS`), build web 11 module exit 0, `i18n:check` exit 0, follow-up `SchemaFoundationTest` 9/9; ghi §4C (kết quả, giới hạn HTTP 403 gate CRM chờ `TASK-808/809`, boundary test siết `TASK-812`, rủi ro RLS global role seed); giữ `C-01..C-06`; QA/independent reviewer Pending; không commit/push | **QA verified — `TR-S14-001` 1.2 Pass (PM Gate DoD PASS 2026-12-23; Owner acceptance/PR merge/independent reviewer Pending)** |
| 1.5 | 2026-12-23 | `sdlc-pm` | PM Gate DoD `REV-S14-003` PASS QA: `TR-S14-001` 1.2 Pass (34/34 AC, 0 Critical/High mở, 143/143 backend, 58/58 static, 83 ảnh mới unique/cross-dir overlap 0), 15 bug Verified + `BUG-815` Open-Deferred (Sprint 15 backlog + Architect), 3 bộ docs đồng bộ, `check-docs.mjs` 0 lỗi; **Sprint 14 chưa Closed** (Owner acceptance, PR merge, independent reviewer Pending) | **QA verified — `TR-S14-001` 1.2 Pass; PM Gate DoD PASS; closure Pending** |
| 1.6 | 2026-12-28 | `sdlc-pm` | Cập nhật closure: Owner acceptance đã ghi nhận 2026-12-28 (phiên chính, "ok đóng được sprint 14 rồi"); 3 bộ guides CRM đồng bộ TR 1.6; independent reviewer REV-S14-005 1.0 FAIL (1 High mới IR-07 — workflow task action tin actor_user_id client; 1 Medium mới IR-08 — inbox?scope=ALL); closure Pending — BLOCKED; chưa Done/Closed | **QA verified — closure Pending (BLOCKED bởi `IR-07`/`IR-08`)** |
| 1.7 | 2026-12-28 | `sdlc-pm` | **CLOSURE Sprint 14:** `REV-S14-007` 1.0 PASS (2026-12-28, baseline `40da5cf1`, 0 Critical/High/Medium/Low mới); PR #194 merged `57e8a46a` (`57e8a46a2f3cc556d9e9488e5cda4c599644eed0`, 2026-12-28T10:48:53Z, `min3rd`); `REV-S14-003` 3.0 **Closed**; `FEAT-88` **Done**; Sprint 14 **CLOSED**; QA sign-off `TR-S14-001` 1.10 (34/34 AC, 0 Critical/High mở); Owner acceptance ACCEPTED 2026-12-28; Medium/Low Deferred rollover Sprint 15 | **Done — Sprint 14 Closed** |
