# ADR-S22-004 — Một Web App, Module UI Tĩnh Same-Origin & Bỏ Plugin Token/Runtime Gateway

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | ADR-S22-004 / Architecture Decision Record / Sprint 22 (`sprint_22_modular_monolith`) |
| Trạng thái / phiên bản / cập nhật | Proposed — Self-reviewed / 1.0 / 2026-12-17 |
| Owner / reviewer | `sdlc-architect` / Chưa review độc lập; PM kiểm gate; người dùng xác nhận A-S22-05 (Pending) |
| Đầu vào | [CONF-S22-001](../04_confirmation/01_CONF-S22-001_sprint_22_scope_and_ac.md) 1.0; [SOL-S22-001](./01_SOL-S22-001_modular_monolith_solution.md) 1.0; [ADR-S22-001](./02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md); source: `src/frontend/web/angular.json`, `src/frontend/shared/plugin-host/*`, `src/frontend/web/src/app/features/apps/plugin-screen-host.component.ts`, `settings-layout.component.ts`, `app.routes.ts`, `plugins/*/web`, `src/frontend/mobile`, `deployments/onprem/web-bundle/nginx.conf` |
| Đọc trước / đọc tiếp | [ADR-S22-003](./04_ADR-S22-003_unified_schema_rls_and_legacy_migration.md) / [ADR-S22-005](./06_ADR-S22-005_module_registry_toggle_and_permissions.md) → [DES-UI-S22-001](../06_designs/ui/01_DES-UI-S22-001_single_web_app_module_integration.md) → [DES-API-S22-001](../06_designs/api/01_DES-API-S22-001_module_registry_and_module_api_contract.md) |

**Lịch sử phiên bản**

| Phiên bản | Ngày | Người thực hiện | Nội dung |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-17 | `sdlc-architect` | Ban hành theo HANDOFF-S22-002 1.0; đối chiếu source frontend/web/shared/mobile/angular.json |

## 1. Bối cảnh

1. `src/frontend/web/angular.json` có 11 project: `web` và 10 project `*-plugin` (`catalog-plugin`, `inventory-plugin`, `notification-plugin`, `organization-plugin`, `employee-plugin`, `form-plugin`, `workflow-plugin`, `attendance-plugin`, `office-webapp-plugin`, `document-template-plugin`); mỗi project plugin có `sourceRoot` trong `plugins/<module>/web/src` và `outputPath.base` trỏ `plugins/<module>/src/main/resources/META-INF/resources` (riêng `inventory` có build output đang nằm trong working tree Sprint 13 — **không được ghi đè**).
2. `src/frontend/shared/plugin-host/plugin-host.service.ts`:
   - gọi `GET /api/v1/plugins/ui-manifest` để lấy screens/slots;
   - gọi `POST /api/v1/plugins/session-token` để lấy `plugin_token`;
   - map `/plugins-runtime/<key>/...` → `/api/v1/plugins/runtime/<key>/...` + `?plugin_token=...`.
3. `plugin-screen-host.component.ts` nạp custom element qua script URL `/plugins-runtime/<key>/main.js` hoặc runtime gateway; `settings-layout.component.ts` dựng menu từ screens manifest (`/apps/...` → `/settings/apps/<pluginKey>`); `public-kiosk.component.ts` và `PublicFormPageResource` tải script `/api/v1/plugins/runtime/<key>/...?plugin_token=...`; mobile `catalog.page.ts` cũng dùng `/api/v1/plugins/runtime/catalog/main.js` + `session-token`.
4. 10 module web gọi API qua prefix `/api/v1/plugins/runtime/<key>/api/v1/...` (`inventory-api.service.ts`, `catalog-admin.service.ts`, `attendance.service.ts`, `employee.service.ts`, `form.service.ts`, `workflow.service.ts`, `notification.service.ts`, `org.service.ts`, `doctpl.service.ts`, `office-storage.service.ts`); `@shared/services/catalog.service.ts` cũng gọi prefix runtime; `auth-header.interceptor.ts` gắn `plugin_token` cho request runtime; `trace-context.service.ts` nhận diện pattern plugins/runtime.
5. Màn hình plugin-admin: `platform-plugin-list.component`, `plugin-marketplace.component`, `plugin-credentials.component`, `plugin-switch-list.component`, `platform-tenant-private-plugins.component` gắn API lifecycle plugin.
6. 10 module đều có `ui_manifest` trong `plugin.json` (screens + contributions: employee menu item, workflow menu item, attendance status item, notification bell + settings, doctpl output drawer; entries `/plugins-runtime/<key>/main.js`; tags `op-*`; routes `/apps/<key>` (+ `/platform/apps/catalog`, `/apps/inventory/m`), order, permissions, platforms).

Yêu cầu: một web app duy nhất tích hợp UI 10 module same-origin theo registry tĩnh; bỏ UI manifest động/session-token/runtime gateway/plugin_token; giữ `/apps/:key` và deep link; giữ 100% i18n, shared UI, Zero-Emoji, stable element ID, table/data-view standards; mobile gọi cùng API; thêm quản trị bật/tắt module tối giản.

## 2. Quyết định

| Mã | Quyết định |
| :--- | :--- |
| D-030 | **Một pipeline build web duy nhất** tạo một `dist` chứa app web + 10 module UI tĩnh same-origin tại `/modules/<key>/main.js` (kèm chunk/css/i18n của module trong `/modules/<key>/`). |
| D-031 | **Không ghi đè output cũ:** đổi `outputPath` của 10 project `*-plugin` trong `angular.json` sang `src/frontend/web/dist/modules/<key>` (không còn ghi `plugins/*/src/main/resources/META-INF/resources`). Các file hiện có trong `plugins/*/src/main/resources/META-INF/resources` (gồm 17 file inventory đang sửa trong working tree Sprint 13) **không bị xóa/ghi đè** trong Sprint 22; backend không serve chúng. |
| D-032 | **Bỏ `/api/v1/plugins/ui-manifest`, `/api/v1/plugins/session-token`, `/api/v1/plugins/runtime/*`, `plugin_token`.** Manifest UI lấy từ `GET /api/v1/modules/ui-manifest` (backend `ModuleRegistry` lọc `tenant_modules` + permission + platform); entry bundle là đường dẫn tĩnh `/modules/<key>/main.js` (không query token). |
| D-033 | **Giữ route hiện có:** `/apps/:moduleKey` (URL `/apps/catalog`, `/apps/inventory/...` giữ nguyên), `/settings/apps/:moduleKey`, `/platform/apps/:moduleKey`; `/public/forms/:tenantSlug/:formSlug`; `/public/kiosk/:tenantSlug/:deviceCode`. Bỏ route `/settings/plugins`, `/settings/plugin-credentials`, `/platform/plugins`, `/platform/plugin-credentials`, `/platform/tenant-private-plugins`; thêm redirect tương thích sang `/settings/modules` / `/platform/modules`. |
| D-034 | **@shared/module-host thay @shared/plugin-host:** `ModuleHostService` gọi `/api/v1/modules/ui-manifest`, `ModuleUiManifest`/`ModuleHostScreen`/`ModuleHostContribution`, `module-screen-host.component` mount custom element tĩnh; bỏ logic token/session/gateway. Giữ cơ chế context đã có (`PluginContext` → `ModuleContext`, các event `op:navigate`/`op:route-change`, loaders) để 10 module UI không phải viết lại giao diện. |
| D-035 | **Mọi module UI gọi API trực tiếp `/api/v1/<module-path>`** (bỏ prefix runtime + `staticBase`/`runtimeOrigin` login); dùng `ApiService`/`HttpClient` của `@shared`; `auth-header.interceptor` chỉ gắn Bearer token chuẩn (không còn nhánh `plugin_token`). |
| D-036 | **Public surface token thay `plugin_token` cho form/kiosk/verify:** Core phát hành token Bearer ngắn hạn (type `PUBLIC_SURFACE`, 15 phút) qua `POST /api/v1/public/session/form` và `POST /api/v1/public/session/kiosk`; module public endpoints nhận `Authorization: Bearer`; bỏ token khỏi query string/asset URL; `PublicFormPageResource` load `/modules/form/main.js` tĩnh và truyền token vào element attribute/service. |
| D-037 | **Màn hình quản trị module tối giản** thay plugin marketplace/platform plugins/credentials: tenant admin `/settings/modules` (xem 10 module, bật/tắt có kiểm dependency/permission/audit, drawer xác nhận route-driven, bảng/Data View dùng chung @shared, stable ID `module-admin-*`, i18n 100%, Desktop + Mobile); platform admin `/platform/modules` (đọc metadata module), thay `plugin-switch-list` bằng `module-switch-list` trong tenant detail (gọi API platform tenant modules). |
| D-038 | **Mobile Ionic:** giữ chức năng hiện có; gọi cùng API `/api/v1/...`; tải module bundle tĩnh từ `environment.moduleAssetsBaseUrl` (mặc định dev `http://localhost:4200`, prod cùng origin web; cấu hình `OPENERP_MODULE_ASSETS_URL`); bỏ session-token/runtime/plugin_token ở `catalog.page.ts`, `plugin.service.ts`, `plugin-context.service.ts`, `plugin-screen.page.ts`. |

## 3. Pipeline build web một dist

### 3.1. Cấu trúc `dist`

```
src/frontend/web/dist/web/browser/
  index.html, main-*.js, chunk-*.js, styles-*.css, i18n/{vi,en}.json, favicon...
  modules/
    catalog/main.js, chunk-*.js, styles-*.css, i18n/{vi,en}.json
    inventory/main.js, ...
    employee/main.js?isolation=shadow -> main.js (file tĩnh; query do host thêm) ...
    ... (đủ 10: catalog, org-structure? <key> dùng đúng module key: catalog, organization? )
```
- **Thư mục module key:** dùng đúng `ModuleKey`/plugin key hiện có để khớp manifest: `catalog`, `org-structure`, `employee`, `form`, `workflow`, `attendance`, `document-template`, `in-app-notification`, `office-webapp`, `inventory`. Lưu ý project Angular `organization-plugin` → output `modules/org-structure/`; `notification-plugin` → `modules/in-app-notification/`; `office-webapp-plugin` → `modules/office-webapp/`; `document-template-plugin` → `modules/document-template/`. Bảng mapping ở DES-UI §2.
- Mỗi `main.js` là custom element bundle hiện có (`op-catalog-app`, `op-inventory-app`, `op-employee-app`, `op-employee-menu-item`, `op-workflow-app`, `op-workflow-menu-item`, `op-attendance-app`, `op-attendance-menu-item`, `op-document-template-app`, `op-doctpl-output-drawer`, `op-in-app-notification-app`, `op-in-app-notification-bell`, `op-in-app-notification-settings`, `op-org-structure-app`, `op-office-webapp-app`, `op-form-app`, `op-form-fill`).
- **Thay đổi `angular.json`:** 10 project `*-plugin`:
  - `outputPath`: `{ "base": "dist/modules/<key>", "browser": "" }` (không trỏ `plugins/.../META-INF/resources`);
  - giữ `sourceRoot` (`../../../plugins/<module>/web/src`), `tsconfig`, `assets` i18n (output `i18n`), `styles`;
  - đặt `"deployUrl": "/modules/<key>/"` (hoặc `baseHref: "/modules/<key>/"` / script `--base-href`) để chunk lazy-load đúng dưới `/modules/<key>/` (kiểm tra Angular build output chunk paths; nếu Angular dùng relative imports từ `main.js` thì để mặc định, nếu dùng base href phải set đúng; ghi vào DES-UI §2.2 để Developer xác nhận khi build).
- **Script `scripts/build-web-sme.mjs`** (mới; thay `npm run web:build` cũ):
  1. `node scripts/link-plugin-node-modules.mjs` (giữ để plugin web resolve node_modules).
  2. `npm --prefix src/frontend/web exec ng build web --configuration production` → `dist/web/browser`.
  3. Với mỗi 10 project: `npm --prefix src/frontend/web exec ng build <project> --configuration production --output-path=src/frontend/web/dist/modules/<key>` (hoặc dùng `outputPath` trong angular.json). Chạy tuần tự để tránh tranh chấp Angular cache.
  4. Copy/merge `dist/modules/<key>/*` → `dist/web/browser/modules/<key>/`; (không merge i18n vào web i18n; module i18n giữ riêng trong `/modules/<key>/i18n/` và loader của module dùng đường dẫn tuyệt đối `/modules/<key>/i18n/...` hoặc `assets` của module).
  5. Kiểm tra tiêu chí build: tồn tại `index.html`, 10 file `modules/<key>/main.js`, `modules/<key>/i18n/{vi,en}.json` (nếu module có i18n), `i18n/{vi,en}.json` của web; exit code khác 0 nếu thiếu.
- Không còn cần `sync-inventory-i18n.mjs`? giữ nếu plugin build vẫn dùng; lưu ý working tree inventory: build ghi ra `dist/modules/inventory` thay vì `plugins/inventory/src/main/resources/META-INF/resources` → không phá working tree.
- **Nginx web container (`deployments/docker/Dockerfile.web` / `deployments/onprem/web-bundle/nginx.conf`):**
  - serve static root `/usr/share/nginx/html` (dist web browser), `/healthz` 200;
  - `location /api/ { proxy_pass http://backend:8080; ... }` (giữ header X-Forwarded; **bỏ** `plugin_token` buffer/large header rationale không còn cần nhưng vẫn an toàn; không log query string);
  - `location /modules/ { try_files $uri =404; add_header Cache-Control "public, max-age=31536000, immutable"; }` (hoặc no-cache cho `main.js` không hash — tệp `main.js` tên cố định nên `Cache-Control: no-cache` cho `main.js`, immutable cho chunk có hash);
  - SPA fallback `try_files $uri $uri/ /index.html`; không proxy `/plugins-runtime/` (xóa).
- **Dockerfile.web:** multi-stage `node:22-alpine` chạy `scripts/build-web-sme.mjs` (copy repo `src/frontend/web`, `src/frontend/shared`, `plugins/*/web`, `scripts`, `packages`) → stage `nginx:1.27-alpine` copy `dist/web/browser` + nginx.conf. Lưu ý context build = repo root (giống backend Dockerfile).

## 4. Manifest, host, route & slot contributions

### 4.1. Manifest tĩnh từ backend

- `GET /api/v1/modules/ui-manifest` (DES-API §4.3) trả Single resource:
  `data: { contract_version: "1.0", modules: [module summaries enabled], screens: [...], slots: [...] }`.
  - `screens[]`: `{ module_key, route, title_key, permission, order, render_mode: "WEB_COMPONENT", entry: "/modules/<key>/main.js", tag_name, platforms, read_only, isolation }` — lọc `tenant_modules.status='ACTIVE'` + permission caller (`UserSecurityContext.hasPermission`) + `platform` query (`desktop|mobile` nếu có).
  - `slots[]`: giữ shape hiện tại (`slot_code`, `host`, `contributions[]`) với `module_key` thay `plugin_key`; `entry` đổi `/modules/<key>/main.js`; giữ contribution ids (`employee-menu-item`, `workflow-my-tasks-item`, `attendance-my-status-item`, `doctpl-output-drawer`, `notification-bell`, `notification-settings`).
  - Entry cho `inventory` có 2 screens: `/apps/inventory` (desktop+mobile) và `/apps/inventory/m` (mobile) trỏ cùng `/modules/inventory/main.js`; `catalog` có thêm `/platform/apps/catalog`; `employee` entry giữ query `?isolation=shadow` hoặc `isolation: "shadow"` field (giữ tương thích loader).
- Nguồn dữ liệu backend là `ModuleRegistry` (ADR-S22-005), không đọc `plugin_versions.ui_manifest`/`plugin_ui_slots`.
- **Không còn** `PluginUiManifestResource`/`PluginUiSlotResource`/`PluginRuntimeSessionResource`/`PluginInProcessAssetResource`; file tĩnh do web container serve. Backend không cần phục vụ asset module.

### 4.2. `@shared/module-host` (thay `@shared/plugin-host`)

| File mới | Nội dung |
| :--- | :--- |
| `src/frontend/shared/module-host/module-host.service.ts` | `loadManifest(force=false)` gọi `GET /api/v1/modules/ui-manifest?platform=<desktop\|mobile>` (platform suy từ `window.innerWidth`/route context hoặc để backend trả tất cả rồi FE lọc); signal `manifest/screens/slots/loading/error`; `entryUrl(entry)` trả nguyên đường dẫn same-origin `/modules/<key>/main.js` (không map gateway, không token); `refreshManifest()` sau khi toggle module; bỏ `session()`, `runtimeUrlWithToken()`, `runtimeEntryUrl()` gateway, `sessions` map. `ModuleHostService` giữ các method `slot(slotCode)`... |
| `module-host.model.ts` | `ModuleUiManifest`, `ModuleHostScreen`, `ModuleHostContribution`, `ModuleHostSlot`, `ModuleContext` (đổi `plugin_key` → `module_key`, giữ field khác); re-export `module-route` types |
| `module-route.ts`, `module-feature-flags.ts`, `module-shared-runtime.service.ts`, `module-theme-tokens.ts`, `module-host.tokens.ts` | Đổi tên từ file plugin-host tương ứng; giữ logic validate `op:route-change`, `op:navigate`, theme/i18n/shared runtime; bỏ xử lý token |
| `web-component-loader/`, `contribution-outlet/`, `plugin-slot/` → `module-web-component-loader/`, `module-contribution-outlet/`, `module-slot/` | Load script tĩnh `/modules/<key>/main.js` (cache theo URL, không token, không query `plugin_token`); mount custom element; truyền `ModuleContext` (apiBaseUrl, language, theme, permissions, navigate/notify); giữ open shadow/light DOM; giữ `op:route-change`; bỏ `PluginModuleFederationLoaderComponent` (không còn MF/runtime) |
| `src/frontend/shared/index.ts` | Xuất `./module-host` thay `./plugin-host`; xóa thư mục `plugin-host` sau khi cập nhật toàn bộ import |

- **Web app:**
  - `features/apps/plugin-screen-host.component.*` → `features/apps/module-screen-host.component.*`: resolve screen theo `:moduleKey` từ manifest; kiểm permission qua `PermissionChecker` (giữ `PLUGIN_PERMISSION_CHECKER` token → đổi tên `MODULE_PERMISSION_CHECKER`); mount `ModuleWebComponentLoader`; nếu module không có/không bật/không quyền → empty/forbidden state có i18n + ID `module-screen-empty`/`module-screen-forbidden`; khi route `op:route-change` giữ đồng bộ URL `/apps/<key>/...`; bỏ code `PLUGIN_RUNTIME_TOKEN_INVALID` clearSession.
  - `app.routes.ts`: route `apps/:moduleKey` (guard `legacyPluginRedirectGuard` đổi tên `legacyModuleRedirectGuard` — chuyển `/apps/:key` hiện tại đang redirect sang `/settings/apps/:key`? Kiểm tra guard hiện tại; giữ hành vi; đảm bảo URL `/apps/:key` hoạt động theo deep link); thêm route `/settings/modules` (`permissionGuard('core:module:read')`, children listState hoặc query state theo DES-UI); `/platform/modules` (platform guard, read-only); bỏ route `/settings/plugins`, `/settings/plugin-credentials`, `/platform/plugins`, `/platform/plugin-credentials`, `/platform/tenant-private-plugins` và `settings-layout` menu entry tương ứng; thêm redirect route tương thích: `{path:'settings/plugins', redirectTo:'settings/modules'}`, `{path:'platform/plugins', redirectTo:'platform/modules'}`, tương tự credentials.
  - `settings-layout.component.ts`: menu dựng từ `moduleHost.screens()` (giữ group theo module key, route `/apps/...` → `/settings/apps/<key>`, children, permission filter); bỏ nhãn `PLUGIN_MARKETPLACE_TITLE`/`PLUGIN_TENANT_CREDENTIALS_*`; thay mục `SETTINGS_GROUP_SYSTEM` → thêm `{ path: '/settings/modules', labelKey: 'MODULE_ADMIN_MENU', icon: IconName.GRID, permission: 'core:module:read', itemId: 'module-admin-menu-item' }`; giữ `plugins` route redirect; menu permission guard dùng key mới.
  - `public-kiosk/public-kiosk.component.ts`: gọi `POST /api/v1/public/session/kiosk` lấy `token` (Bearer); tải style/script tĩnh `/modules/attendance/styles.css` + `/modules/attendance/main.js` (không token); truyền `token` cho element qua thuộc tính/context (giữ device token query cho kiosk API); bỏ `/api/v1/plugins/runtime/...` và `plugin_token`.
  - `plugin-context.service.ts` → `module-context.service.ts`: chỉ giữ tenant/user/theme/language/permissions/apiBaseUrl; bỏ logic token/plugin.
  - Xóa/cập nhật: `platform-plugin.service.ts`, `plugin.service.ts` (bỏ hoặc thay bằng `module.service.ts` gọi `/api/v1/modules` + tenant/platform module endpoints); `features/platform/plugins/*`, `features/settings/plugins/plugin-marketplace.component.*`, `plugin-credentials.component.*`, `tenant-plugin-register-drawer.component.*`, `platform-tenant-private-plugins.component.*`, `plugin-switch-list.component.*` → thay bằng component module admin (DES-UI §5).
- **Interceptor/API shared:**
  - `src/frontend/shared/services/auth-header.interceptor.ts`: bỏ nhánh `publicPluginToken`/`/api/v1/plugins/runtime/`; chỉ gắn `Authorization: Bearer <access token>` cho request tới API trừ request public; request tới `/modules/**` là asset tĩnh không đi qua HttpClient.
  - `src/frontend/shared/services/catalog.service.ts`: `LOOKUP_PATH = '/api/v1/catalog/lookup'`, `ITEMS_PATH = '/api/v1/catalog/items'`.
  - `src/frontend/shared/services/trace-context.service.ts`: bỏ `PLUGIN_RUNTIME_PATTERN`; `TRACED_PATH_PREFIXES = ['/api/']` (hoặc thêm `/modules/` không cần trace).
- **Module UI (10 module `plugins/*/web`):** bỏ prefix runtime & token ở các file service đã kiểm tra:
  - `plugins/attendance/web/src/app/attendance.service.ts`: base `/api/v1/attendance`; bỏ `runtimeOrigin()/staticBase` fallback runtime; giữ nhánh gọi `/api/v1/attendance/kiosks/...` với Bearer token public surface.
  - `plugins/employee/web/src/app/employee.service.ts`: `/api/v1/employee`; org `/api/v1/org`.
  - `plugins/form/web/src/app/form.service.ts`: admin `/api/v1/form`; public `/api/v1/form/public/...` (bỏ `?plugin_token=`, thêm header `Authorization: Bearer <publicToken>` lấy từ attribute/service của `op-form-fill`; xóa tham chiếu `runtimeOrigin()`).
  - `plugins/workflow/web/src/app/workflow.service.ts`: `/api/v1/workflow`.
  - `plugins/in-app-notification/web/src/app/notification.service.ts`: `/api/v1/in-app-notification`.
  - `plugins/organization/web/src/app/org.service.ts`: `/api/v1/org` (IAM giữ `/api/v1/iam/users`).
  - `plugins/catalog/web/src/app/core/services/catalog-admin.service.ts` (`CATALOG_API = '/api/v1/catalog'`), `plugins/catalog/web/src/app/features/catalog/catalog-api-drawer.component.ts` (`LOOKUP_API = '/api/v1/catalog/lookup'`), `catalog-runtime.service.ts` giữ `apiBaseUrl` (mặc định '' same-origin).
  - `plugins/document-template/web/src/app/services/doctpl.service.ts`: bỏ `RUNTIME_PREFIX`, `API_PREFIX = '/api/v1/doctpl'`; `BlobStore.java` signed URL path đổi bỏ `/api/v1/plugins/runtime/document-template` → `/api/v1/doctpl/signed-documents/...`.
  - `plugins/office-webapp/web/src/app/core/persistence/office-storage.service.ts`: prefix `/api/v1/office/documents`.
  - `plugins/inventory/web/src/app/core/inventory-api.service.ts`: `API = '/api/v1/inventory'` — **lưu ý file này đang có thay đổi Sprint 13 trong working tree**: chỉ sửa đúng hằng `API` và các import liên quan, không revert các thay đổi khác; đối chiếu diff trước/sau.
  - Tất cả module UI: xóa import/usage `plugin_token`, `PluginHostService` cũ; nếu dùng shared token `API_BASE_URL` giữ same-origin; i18n loader của module đọc `/modules/<key>/i18n/{lang}.json` (đổi `plugins/inventory/web/src/app/core/inventory-i18n.service.ts` không cần đổi nếu dictionary được bundle sẵn trong main.js — kiểm tra `plugin-main.ts` import JSON; các module khác tương tự; nếu fetch động thì dùng URL `/modules/<key>/i18n/...`).
- **Mobile (`src/frontend/mobile`):**
  - `src/frontend/mobile/src/app/pages/settings/catalog/catalog.page.ts`: bỏ `/api/v1/plugins/runtime/catalog/main.js?plugin_token=` và `session-token`; lấy manifest qua `GET /api/v1/modules/ui-manifest` hoặc registry tĩnh; load script từ `${moduleAssetsBaseUrl}/modules/catalog/main.js`; truyền context Bearer token chuẩn (interceptor/Ionic auth).
  - `plugin.service.ts` → gọi `/api/v1/modules` (thay `/api/v1/tenant/plugins`), `plugin-context.service.ts`/`plugin-screen.page.ts`/`plugins.page.ts` đổi sang `/api/v1/modules/ui-manifest` + `/modules/<key>/main.js`; bỏ `plugin_token`.
  - `environment.ts`/`environment.prod.ts`: thêm `moduleAssetsBaseUrl` (`OPENERP_MODULE_ASSETS_URL`); `auth.interceptor.ts` bỏ nhánh plugin token nếu có.
  - Router mobile giữ route hiện có; `catalog.page`/`organization.page`/`plugin-screen.page` hiển thị module theo manifest đã lọc enabled; module tắt không hiện trong `plugins.page`/menu.
- **I18n keys mới (bắt buộc thêm vào `src/frontend/web/public/i18n/{vi,en}.json`, `src/frontend/mobile/public/i18n/{vi,en}.json`, và module dictionary nếu hiển thị trong module UI):**
  - Mã lỗi/thành công API: `MODULE_LIST_SUCCESS`, `MODULE_UI_MANIFEST_SUCCESS`, `TENANT_MODULE_LIST_SUCCESS`, `MODULE_ENABLED_SUCCESS`, `MODULE_DISABLED_SUCCESS`, `PLATFORM_MODULE_LIST_SUCCESS`, `PLATFORM_TENANT_MODULE_LIST_SUCCESS`, `PLATFORM_MODULE_UPDATED_SUCCESS`, `MODULE_DISABLED_FOR_TENANT`, `MODULE_NOT_FOUND`, `MODULE_DEPENDENCY_NOT_ENABLED`, `MODULE_DEPENDENCY_CONFLICT`, `MODULE_STATUS_INVALID`, `PUBLIC_SESSION_ISSUED`, `PUBLIC_SURFACE_SCOPE_FORBIDDEN`, `PUBLIC_MODULE_TARGET_NOT_AVAILABLE`.
  - Nhãn màn hình: `MODULE_ADMIN_MENU`, `MODULE_ADMIN_TITLE`, `MODULE_ADMIN_COL_MODULE`, `MODULE_ADMIN_COL_STATUS`, `MODULE_ADMIN_COL_DEPENDENCIES`, `MODULE_ADMIN_COL_PLATFORMS`, `MODULE_ADMIN_COL_ORDER`, `MODULE_ADMIN_COL_UPDATED`, `MODULE_ADMIN_COL_ACTIONS`, `MODULE_ADMIN_STATUS_ACTIVE`, `MODULE_ADMIN_STATUS_INACTIVE`, `MODULE_ADMIN_ACTION_ENABLE`, `MODULE_ADMIN_ACTION_DISABLE`, `MODULE_ADMIN_DRAWER_TITLE`, `MODULE_ADMIN_DRAWER_DESC`, `MODULE_ADMIN_DRAWER_CONFIRM`, `MODULE_ADMIN_DRAWER_CANCEL`, `MODULE_ADMIN_DEPENDENCY_BLOCKED`, `MODULE_ADMIN_SUCCESS_ENABLED`, `MODULE_ADMIN_SUCCESS_DISABLED`, `MODULE_ADMIN_EMPTY`, `MODULE_ADMIN_ERROR_LOAD`, `MODULE_ADMIN_PLATFORM_TITLE`, `MODULE_ADMIN_DEFAULT_ENABLED`, `MODULE_ADMIN_TOGGLE_LABEL`, `MODULE_SCREEN_DISABLED`, `MODULE_SCREEN_FORBIDDEN`, `MODULE_SCREEN_NOT_FOUND`.
  - Giữ key `PLUGIN_*_TITLE`/`PLUGIN_*_DESCRIPTION` đang được manifest dùng hoặc đổi sang `MODULE_*` đồng bộ backend `ModuleRegistry` — **quyết định:** dùng key mới `MODULE_<KEY>_NAME`/`MODULE_<KEY>_DESCRIPTION` trong `ModuleRegistry` và thêm vào web i18n; có thể giữ alias `PLUGIN_*` cho tương thích 1 sprint nếu ID cũ đang dùng ở test; không hardcode tiếng Việt.
  - Chạy `npm run i18n:check` / `i18n:check:strict` phải pass parity vi/en.

### 4.3. Liên kết với module admin & permissions

- Tenant admin cần quyền `core:module:read` (xem danh sách module) và `core:module:manage` (bật/tắt); seed vào bảng `permissions` + gán cho `TENANT_OWNER`/`TENANT_ADMIN` (không đưa vào role mặc định khác). Platform admin xem/toggle tenant module qua platform API (không cần `core:module:*`).
- Màn hình quản trị module: chi tiết route, bố cục Desktop/Mobile, cột, drawer, context menu, URL state, stable ID, i18n keys tại [DES-UI-S22-001](../06_designs/ui/01_DES-UI-S22-001_single_web_app_module_integration.md) §5–§6. Bắt buộc dùng shared table/data-view `@shared/components/table` (sticky header/footer, filter/sort/column visibility/order/page size, context menu chuẩn, URL state), anti-modal (drawer route `?drawer=toggle&module=<key>`), Zero-Emoji, touch target ≥40px trên mobile.
- Khi bật/tắt thành công: gọi `ModuleHostService.refreshManifest(true)` + refresh list; cập nhật menu; nếu module bị tắt đang mở → điều hướng về màn hình hiện tại với empty state `MODULE_SCREEN_DISABLED` (không console.error).

## 5. Tiêu chí kiểm chứng (AC-S22-05)

| Mã | Tiêu chí | Cách QA kiểm |
| :--- | :--- | :--- |
| UI-S22-01 | Build 1 dist chứa app web + 10 module bundle tại `/modules/<key>/main.js`; không còn output ghi vào `plugins/*/src/main/resources/META-INF/resources` khi chạy build | `npm run web:build` exit 0; kiểm tra file `dist/web/browser/modules/<key>/main.js` đủ 10; `git status` không thêm biến động mới vào `plugins/*/src/main/resources/META-INF/resources` (working tree Sprint 13 giữ nguyên) |
| UI-S22-02 | Browser network không còn request `/api/v1/plugins/ui-manifest`, `/api/v1/plugins/session-token`, `/api/v1/plugins/runtime/*`; không có `plugin_token` trong URL/query | QA mở 10 module route + public form/kiosk, log network; grep dist/scripts static check |
| UI-S22-03 | `/apps/:key` và deep link hoạt động cho 10 module (Desktop 1280px + Mobile 390×844), 0 `console.error`, overflow=0, touch target ≥40px | Playwright/QA flow: login → menu module → route con (inventory 10 route, doctpl drawer, workflow task, attendance timesheet...) |
| UI-S22-04 | Manifest từ `/api/v1/modules/ui-manifest` lọc module bật + permission; tắt module → ẩn menu/route, API 403 `MODULE_DISABLED_FOR_TENANT`, bật lại phục hồi | Test API + browser toggle `/settings/modules`; reload F5 giữ trạng thái |
| UI-S22-05 | 100% i18n vi/en parity; Zero-Emoji; stable ID `module-admin-*` và `<module>-<screen>-...` trên các phần tử AC | `npm run i18n:check:strict`; `audit:shared-ids`; QA select bằng `#id` |
| UI-S22-06 | Màn hình quản trị module Desktop/Mobile dùng shared data-view: filter/sort/column visibility+order/page size/context menu/URL state; drawer xác nhận route-driven (F5/back giữ) | Browser QA + kiểm DOM/URL; permission user thường bị ẩn/khóa |
| UI-S22-07 | Mobile gọi API trực tiếp `/api/v1/...`, load bundle tĩnh từ `moduleAssetsBaseUrl`, không session-token/runtime; chức năng hiện có không hồi quy | Mobile device emulation 390×844; 0 `console.error`; kiểm network |

## 6. Hệ quả

- **Tích cực:** một web app, một pipeline build, bundle same-origin không phụ thuộc token/asset gateway; đơn giản hóa route/deep link/SEO nội bộ; xóa ~10 project build riêng phức tạp; vẫn giữ custom element/contribution pattern để 10 module UI không phải viết lại giao diện; giảm rủi ro cache/token rò trong URL.
- **Tiêu cực / lưu ý:** public form/kiosk phải đổi cách lấy token (breaking change với script QA cũ; cập nhật `scripts/qa/*` nếu chúng gọi endpoint cũ); phải sửa nhiều file service trong `plugins/*/web` (một số file inventory đang có thay đổi working tree — sửa cẩn thận, không revert); cache bundle cần chính sách no-cache cho `main.js`; mobile cần cấu hình `moduleAssetsBaseUrl`; font/custom element styling vẫn giữ hiện trạng.

## 7. Liên kết

- [DES-UI-S22-001](../06_designs/ui/01_DES-UI-S22-001_single_web_app_module_integration.md) — route map, component, stable ID, i18n, build chi tiết.
- [DES-API-S22-001](../06_designs/api/01_DES-API-S22-001_module_registry_and_module_api_contract.md) §4.3 — contract `/api/v1/modules/ui-manifest`; §7 — public session endpoints.
- [ADR-S22-005](./06_ADR-S22-005_module_registry_toggle_and_permissions.md); [DELIVERY-S22-001](./07_DELIVERY-S22-001_architect_delivery.md) W6.
