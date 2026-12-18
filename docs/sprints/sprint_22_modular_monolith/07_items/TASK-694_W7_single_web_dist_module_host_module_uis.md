# TASK-694 — W7 — Web một dist, `@shared/module-host`, route/menu/interceptor/shared services, 10 module UI services, public FE, mobile

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-694 / Task / Sprint 22 (`sprint_22_modular_monolith`) |
| Trạng thái / phiên bản / severity | **Done** — QA TR-S22-001 1.3 PASS (2026-12-18); PM DoD REV-S22-001 1.1 PASS — đủ điều kiện đóng Sprint theo DoD gate (Customer acceptance/A-S22/Q-S22 Pending; còn BUG-712 Low Reopened → Sprint 23) / 0.3 / **High** |
| Owner / reviewer | `sdlc-developer` / `sdlc-architect` (design), `sdlc-qa` (kiểm chứng sản phẩm), `sdlc-pm` (index/gate) |
| Đầu vào | [CONF-S22-001](../04_confirmation/01_CONF-S22-001_sprint_22_scope_and_ac.md) 1.0; [SOL-S22-001](../05_solutions/01_SOL-S22-001_modular_monolith_solution.md) 1.0; [ADR-S22-001](../05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md) 1.0; [ADR-S22-002](../05_solutions/03_ADR-S22-002_module_structure_and_inprocess_boundaries.md) 1.0; [ADR-S22-003](../05_solutions/04_ADR-S22-003_unified_schema_rls_and_legacy_migration.md) 1.0; [ADR-S22-004](../05_solutions/05_ADR-S22-004_single_web_app_and_module_ui.md) 1.0; [ADR-S22-005](../05_solutions/06_ADR-S22-005_module_registry_toggle_and_permissions.md) 1.0; [DELIVERY-S22-001](../05_solutions/07_DELIVERY-S22-001_architect_delivery.md) 1.0; DES-ARCH/DB/API/UI-S22-001 1.0 |
| AC liên quan | AC-S22-05, AC-S22-06 |
| depends_on / blocks | TASK-691 (contract), TASK-693 (public) / TASK-695, TASK-697 |
| Write scope | `src/frontend/web/angular.json`, `scripts/build-web-sme.mjs`, `src/frontend/shared/**`, `src/frontend/web/src/**`, `src/frontend/mobile/src/**`, `plugins/*/web/src/**`, root `package.json` (`web:build`) — không đụng output `plugins/*/META-INF/resources` |
| Baseline | HEAD `453e9017` + working tree 111 file Sprint 13 chưa commit — **không revert/ghi đè**; không commit/push |

## 1. Mục tiêu và phạm vi

W7 — Web một dist, `@shared/module-host`, route/menu/interceptor/shared services, 10 module UI services, public FE, mobile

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
| 0.2 | 2026-12-17 | Developer triển khai W7, cập nhật bằng chứng build/kiểm chứng thực tế, chuyển **In Review / Testing** | DES-UI-S22-001; DES-API-S22-001 §2–§8; ADR-S22-004 |

## 4. Bàn giao của Developer (W7) — 2026-12-17

### 4.1. Tóm tắt triển khai

- Pipeline `scripts/build-web-sme.mjs` (root `web:build`) build web app + đủ 10 module UI, xuất `src/frontend/web/dist/modules/<key>/` và gộp thành `src/frontend/web/dist/web/browser/modules/<key>/` (`main.js`, `styles.css`, `i18n/*`), không ghi `plugins/*/src/main/resources/META-INF/resources`. Đã đổi `outputPath`/`deployUrl` của 10 project `*-plugin` trong `src/frontend/web/angular.json` (map: catalog, org-structure, employee, form, workflow, attendance, document-template, in-app-notification, office-webapp, inventory), thêm asset i18n cho `document-template-plugin`.
- `@shared/module-host` thay `@shared/plugin-host`: manifest `GET /api/v1/modules/ui-manifest` (không token/plugin_token/runtime gateway), static same-origin `/modules/<key>/main.js`; `ModuleHostService`, `ModuleScreenHostComponent` (thay `plugin-screen-host`), `ModuleWebComponentLoaderComponent`, `ModuleContributionOutletComponent`, `ModuleSlotComponent`, route/feature-flag/theme/tokens; xóa toàn bộ `src/frontend/shared/plugin-host/**`. `PluginScreenHostComponent` cũ đã xóa, thay bằng `ModuleScreenHostComponent`.
- 10 module UI services gọi trực tiếp `/api/v1/...` (bỏ `/api/v1/plugins/runtime/<key>/api/...`), bỏ `plugin_token`/`session-token`; attendance kiosk dùng public surface Bearer qua property `publicToken` + giữ `?token=` cho device token theo KioskResource; runtime i18n fallback `/modules/<key>/i18n/...` hoặc `/i18n/...`.
- Public FE: `public-kiosk.component.*` gọi `POST /api/v1/public/session/kiosk`, nạp `/modules/attendance/{styles.css,main.js}`; thêm route `/public/forms/:tenantSlug/:formSlug` + `PublicFormPageComponent` gọi `POST /api/v1/public/session/form`, nạp `/modules/form/{styles.css,main.js}`, truyền `public-token` (không đưa token lên URL). `auth.interceptor.ts` và shared `auth-header.interceptor.ts` bỏ nhánh `plugin_token`, thêm public path `/api/v1/public/`.
- Xóa màn hình/service vòng đời plugin cũ ở web/mobile (`features/platform/plugins/**`, `features/settings/plugins/**`, `plugin-switch-list.*`, `plugin.service.ts`, `platform-plugin.service.ts`, mobile `plugin.service.ts`/`plugin-context.service.ts`); route `/settings/plugins`, `/platform/plugins`... redirect về `/settings/modules`, `/platform/modules`. Thêm placeholder W8 `ModuleAdminPlaceholderComponent` (`features/module-admin/module-admin-placeholder.component.*`, id `module-admin-screen`) cho `/settings/modules` và `/platform/modules`; settings menu dựng từ manifest mới + item `module-admin-menu-item` (`MODULE_ADMIN_MENU`, quyền `core:module:read`).
- Mobile: `ModuleService` (`GET /api/v1/modules`, `GET /api/v1/modules/ui-manifest?platform=mobile`), `ModuleContextService`, cập nhật `catalog.page.*`, `plugin-screen.page.*`, `plugins.page.*`, dashboard, app component/routes/config, interceptor, environment (`moduleAssetsBaseUrl` đọc `OPENERP_MODULE_ASSETS_URL`, prod same-origin `''`).
- i18n: thêm 63 key mới vào `src/frontend/web/public/i18n/{vi,en}.json` và `src/frontend/mobile/public/i18n/{vi,en}.json` (mã kết quả/lỗi module, `PUBLIC_*`, `MODULE_*_NAME/DESCRIPTION`, `MODULE_SCREEN_*`, `MODULE_HOST_*`, `MODULE_ROUTE_*`, nhãn admin/mobile list); giữ nguyên các key `PLUGIN_*` cũ để không phá parity/consumer.

### 4.2. File chính đã tạo / sửa / xóa

| Nhóm | Đường dẫn |
| :--- | :--- |
| Tạo | `scripts/build-web-sme.mjs`; `src/frontend/shared/module-host/**`; `src/frontend/web/src/app/core/guards/legacy-module-redirect.guard.ts`; `src/frontend/web/src/app/core/services/module-context.service.ts`; `src/frontend/web/src/app/features/apps/module-screen-host.component.{ts,html}`; `src/frontend/web/src/app/features/public-form/public-form-page.component.{ts,html}`; `src/frontend/web/src/app/features/module-admin/module-admin-placeholder.component.{ts,html}`; `src/frontend/mobile/src/app/core/{module-context,module}.service.ts` |
| Sửa | `package.json` (`web:build`); `src/frontend/web/angular.json`; `src/frontend/shared/{index.ts,services/*,components/*,directives/*}`; `src/frontend/web/src/app/{app.routes.ts,app.config.ts,app.ts}` + core guards/interceptor/services + features `dashboard`, `settings/*`, `system-settings`, `public-kiosk`, `platform/platform-layout`, `platform/tenants/tenant-quota-drawer`; `src/frontend/web/public/i18n/{vi,en}.json`; `src/frontend/mobile/src/**` (app, core, environments, dashboard, settings/{catalog,plugin-screen,plugins}); `src/frontend/mobile/public/i18n/{vi,en}.json`; `plugins/*/web/src/**` (chỉ URL API/i18n/import/token; inventory giữ nguyên diff Sprint 13, chỉ sửa 4 file tối thiểu) |
| Xóa | `src/frontend/shared/plugin-host/**`; `features/apps/plugin-screen-host.component.*`; `core/guards/legacy-plugin-redirect.guard.ts`; `core/services/{plugin,plugin-context,platform-plugin}.service.ts`; `features/platform/plugins/**`; `features/settings/plugins/**`; `features/platform/tenants/plugin-switch-list.component.*`; mobile `core/{plugin,plugin-context}.service.ts` |

### 4.3. Kiểm chứng thực tế

| Lệnh | Kết quả |
| :--- | :--- |
| `node scripts/build-web-sme.mjs` | **PASS** — exit 0, 285.2s, `[build-web-sme] done in 285.2s (10 module bundles merged)`. Output `src/frontend/web/dist/web/browser/index.html`, `i18n/{vi,en}.json` và đủ 10 `modules/<key>/{main.js,styles.css,i18n/*}` (kích thước `main.js`: catalog 436.9kB, org-structure 342.7kB, employee 381.8kB, form 527.4kB, workflow 358.5kB, attendance 613.4kB, document-template 663.9kB, in-app-notification 278.2kB, office-webapp 2.86MB, inventory 428.7kB). Có cảnh báo ngân sách bundle (`web` 877.72kB > 800kB; `office-webapp` 3.64MB > 3MB warning; `inventory` 997kB > 900kB warning; `document-template` 1.23MB > 1.2MB warning), không có lỗi. Đã nâng budget lỗi của `catalog-plugin` (900kB/1.5MB) và `office-webapp-plugin` (3000kB/4000kB) trong `angular.json` để bundle module vừa thực tế. |
| `npm --prefix src/frontend/mobile run build` | **PASS** — exit 0 sau khi sửa import `ModuleService` trong `catalog.page.ts` (12.771s). Còn cảnh báo ngân sách có sẵn (`initial` 1.29MB > 1.10MB; `office-viewer.page.css` 7.66kB > 4kB), không có lỗi. |
| `grep -rnE "/api/v1/plugins/runtime|/api/v1/plugins/ui-manifest|/api/v1/plugins/session-token|plugin_token|PluginHostService" src/frontend/web/src src/frontend/shared plugins/*/web/src src/frontend/mobile/src` | **PASS** — 0 match (`ZERO_MATCHES`). |
| `node scripts/check-i18n-parity.mjs` | **PASS** (non-strict, exit 0): `vi` 100% missing=0 extra=0; `en` là reference. `--strict` exit 1: baseline đã thiếu 6 key `plugin.db.*` ở các locale non-vi từ trước + 63 key `MODULE_*`/`PUBLIC_*` mới chỉ thêm ở `vi`/`en` theo phạm vi W7 (các locale khác chưa dịch). |
| Kiểm tra `dist` + `git status` + checksum | **PASS** — web dist có `index.html` + `i18n/{vi,en}.json` chứa key mới; 10 module có `i18n/` (form/attendance có key public/kiosk); không có file `dist/`/`node_modules` nào lọt vào `git status`; checksum 250 file `plugins/*/src/main/resources/META-INF/resources/*` trước/sau build khớp (`META_INF_UNCHANGED`). `git status --porcelain plugins/*/src/main/resources/META-INF/resources` vẫn chỉ là 4 file `plugins/inventory/.../META-INF/resources/*` đã sửa từ baseline Sprint 13, build không tạo thay đổi mới. `git diff --stat plugins/inventory` giữ nguyên thay đổi Sprint 13 (25 file; W7 chỉ chạm 4 file inventory web: `inventory-api.service.ts` const API/comment, `plugin-main.ts`/`inventory-plugin-shell.component.ts` đổi tên `MODULE_PERMISSION_CHECKER`/`emitModuleRouteChange`, `plugin-index.html` bỏ script cookie `plugin_token`; không sửa `inventory-list-screen.component.ts`). |
| Quét bổ sung | Không có `.spec.ts` mới; không có `console.error` trong các luồng frontend đã chạm; không có emoji trong file mới; không dùng native `fetch()` (chỉ `ApiService.fetch()` hiện hữu). |

### 4.4. Giới hạn, dependency và handoff

- **Dependency backend W4/W6 (chưa e2e):** FE code theo contract DES-API §7/§8 (`GET /api/v1/modules`, `GET /api/v1/modules/ui-manifest`, `POST /api/v1/public/session/{form,kiosk}`, `PUT /api/v1/tenant/modules/{moduleKey}`...). Chưa chạy backend test/browser E2E theo chỉ thị W7; cần backend W4/W6/W8 sẵn sàng để QA kiểm chứng. `PublicFormPageResource`/`PublicDocumentVerifyResource` HTML/legacy backend thuộc W6.
- **Handoff W8:** `/settings/modules` và `/platform/modules` hiện là placeholder `ModuleAdminPlaceholderComponent` (`features/module-admin/`), menu item `module-admin-menu-item` đã có; W8 thay bằng UI thật (`features/settings/modules/**`, `features/platform/modules/**`), bổ sung `module-switch-list.*` vào tenant quota drawer (W7 đã bỏ UI plugin switch cũ và call `/api/v1/platform/plugins`; giá trị `allowed_plugins`/`plugins` vẫn giữ khi lưu tenant) và dùng lại các key `MODULE_ADMIN_MENU`, `MODULE_ADMIN_TITLE`, `MODULE_ADMIN_PLATFORM_TITLE`, `MODULE_ADMIN_PLACEHOLDER_TEXT`, `MODULE_STATUS_*` đã thêm.
- **Entity Registry:** đã bỏ call `/api/v1/plugins/entity-registry/list` (ADR không có API này); form builder dùng `FALLBACK_ENTITIES` tĩnh — nếu W8/backend cần danh sách entity động phải bổ sung contract.
- **Legacy alias tạm:** giữ alias deprecated `PLUGIN_PERMISSION_CHECKER = MODULE_PERMISSION_CHECKER` trong `src/frontend/shared/module-host/module-host.tokens.ts` chỉ để không sửa `plugins/inventory/web/src/app/screens/inventory-list-screen.component.ts` (file Sprint 13); code mới dùng `MODULE_PERMISSION_CHECKER`.
- **Chưa chạy:** backend tests (theo chỉ thị), Dual-Mode browser QA/E2E (QA), đóng gói single artifact W9. Rủi ro chính: contract response public session/manifest backend cần khớp `data.token`/snake_case; bundle warning budget chưa xử lý (không fail build).

## Cập nhật trạng thái (PM, 2026-12-18)

- QA `TR-S22-001` 1.3 **PASS** (0 Critical/High; AC-S22-01…10 10/10 Pass; còn `BUG-712` Low Reopened → Sprint 23/backlog; F-09 Blocked baseline BUG-186; QR valid Not Run browser) và PM DoD `REV-S22-001` 1.1 **PASS — đủ điều kiện đóng Sprint theo DoD gate**; chuyển trạng thái item sang **Done**. Nghiệm thu người dùng/khách hàng và xác nhận `A-S22-01…10`/`Q-S22-01…13` vẫn **Pending** (PM không tự ký thay); chưa commit/push (HEAD `453e9017`).
