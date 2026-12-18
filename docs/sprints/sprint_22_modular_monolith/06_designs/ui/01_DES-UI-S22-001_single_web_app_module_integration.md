# DES-UI-S22-001 — Single Web App, Module UI Same-Origin & Màn Hình Quản Trị Module

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | DES-UI-S22-001 / Thiết kế UI & Build Pipeline / Sprint 22 (`sprint_22_modular_monolith`) |
| Trạng thái / phiên bản / cập nhật | Draft — Self-reviewed / 1.0 / 2026-12-17 |
| Owner / reviewer | `sdlc-architect` / Chưa review độc lập; PM kiểm gate |
| Đầu vào | [ADR-S22-004](../../05_solutions/05_ADR-S22-004_single_web_app_and_module_ui.md) 1.0; [DES-API-S22-001](../api/01_DES-API-S22-001_module_registry_and_module_api_contract.md) 1.0; [CONF-S22-001](../../04_confirmation/01_CONF-S22-001_sprint_22_scope_and_ac.md) 1.0; `.agents/rules/ui_ux_standards.md` (Mục 8 stable ID); source `src/frontend/web/angular.json`, `src/frontend/web/src/app/app.routes.ts`, `src/frontend/shared/plugin-host/**`, `src/frontend/shared/services/{auth-header.interceptor,trace-context.service,catalog.service}.ts`, `src/frontend/web/src/app/features/{apps,settings,platform}/**`, `src/frontend/web/src/app/public-kiosk/**`, `plugins/*/web/src/app/**` (service files), `src/frontend/mobile/src/app/**` |
| Đọc trước / đọc tiếp | [DES-ARCH-S22-001](../architecture/01_DES-ARCH-S22-001_modular_monolith_runtime.md) → [DES-DB-S22-001](../db/01_DES-DB-S22-001_unified_schema_rls_legacy_migration.md) → [DES-API-S22-001](../api/01_DES-API-S22-001_module_registry_and_module_api_contract.md) → DES-UI-S22-001 → [DELIVERY-S22-001](../../05_solutions/07_DELIVERY-S22-001_architect_delivery.md) |

**Lịch sử phiên bản**

| Phiên bản | Ngày | Người thực hiện | Nội dung |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-17 | `sdlc-architect` | Soạn pipeline build 1 dist, route/host, module admin UI (ID/i18n/URL/Desktop/Mobile), public flow & tiêu chí browser |

## 1. Tổng quan & bất biến

- **Một web build, một dist same-origin:** app web (`/`) + 10 module UI tĩnh tại `/modules/<key>/main.js` (kèm chunk/css/i18n của module); container `web` (nginx) serve tĩnh và proxy `/api/` tới `backend`; **không** còn `/plugins-runtime/`, `/api/v1/plugins/runtime/*`, `/api/v1/plugins/session-token`, `plugin_token`.
- **Bất biến UI bắt buộc:** 100% component có file `.html` riêng (không inline template); 100% i18n qua `TranslatePipe`/`TranslateDirective` (kể cả placeholder, tooltip, `aria-label`, trạng thái enum, params); Zero-Emoji (icon SVG/IconComponent); `ColorVariant`/`SizeVariant`/`ShapeVariant` từ `@shared/enums` (không enum riêng base/tone/size shape); high-density (`text-xs`/`text-sm`, `p-1/p-2`, `gap-1`, `rounded-none/rounded-sm`, `border-neutral-200 dark:border-neutral-800`); anti-modal (drawer route `?drawer=...`, không modal); table dùng `@shared` **sticky header/footer**, filter/sort/column visibility/order/page size, **context menu chuột phải** + fallback mobile ≥ 40px; mọi trạng thái tab/filter/sort/page/column/drawer đồng bộ URL 2 chiều; **stable element ID** theo Mục 8 `ui_ux_standards.md` (component dùng chung nhận `inputId`/`buttonId`/`panelId`, không nhận prop tên `id`).
- **Không sửa file working tree Sprint 13 trong `plugins/inventory/src/main/resources/META-INF/resources/**`** (17 file) và không để pipeline ghi vào đó; không viết `.spec.ts`.

## 2. Build pipeline & bản đồ 10 module

### 2.1. Mapping project Angular → module key → thư mục dist

| # | Module key (`ModuleKey`) | Project Angular (`angular.json`) | Thư mục output tĩnh | Tag custom element chính | i18n module |
| :--- | :--- | :--- | :--- | :--- | :--- |
| 1 | `catalog` | `catalog-plugin` (xác nhận tên project trong `angular.json` khi code) | `dist/modules/catalog/` | `op-catalog-app` | `plugins/catalog/web` i18n (nếu có) |
| 2 | `org-structure` | `organization-plugin` | `dist/modules/org-structure/` | `op-org-structure-app` | tương ứng |
| 3 | `employee` | `employee-plugin` | `dist/modules/employee/` | `op-employee-app`, `op-employee-menu-item` | tương ứng |
| 4 | `form` | `form-plugin` | `dist/modules/form/` | `op-form-app`, `op-form-fill` | tương ứng |
| 5 | `workflow` | `workflow-plugin` | `dist/modules/workflow/` | `op-workflow-app`, `op-workflow-menu-item` | tương ứng |
| 6 | `attendance` | `attendance-plugin` | `dist/modules/attendance/` | `op-attendance-app`, `op-attendance-menu-item` | tương ứng |
| 7 | `document-template` | `document-template-plugin` | `dist/modules/document-template/` | `op-document-template-app`, `op-doctpl-output-drawer` | tương ứng |
| 8 | `in-app-notification` | `notification-plugin` | `dist/modules/in-app-notification/` | `op-in-app-notification-app`, `op-in-app-notification-bell`, `op-in-app-notification-settings` | tương ứng |
| 9 | `office-webapp` | `office-webapp-plugin` | `dist/modules/office-webapp/` | `op-office-webapp-app` | tương ứng |
| 10 | `inventory` | `inventory-plugin` | `dist/modules/inventory/` | `op-inventory-app` | `plugins/inventory/web` i18n |

> Developer đối chiếu đúng tên project và tag thực tế trong `src/frontend/web/angular.json` và `plugins/*/web/src/plugin-main.ts` (hoặc file entry hiện có); bảng trên là contract tên thư mục `/modules/<key>/` bắt buộc khớp `ModuleRegistry` backend (`entry: "/modules/<key>/main.js"`).

### 2.2. Thay đổi `angular.json` (10 project `*-plugin`)

- `outputPath`: `{ "base": "dist/modules/<key>", "browser": "" }` — **không** còn trỏ `../../../plugins/<module>/src/main/resources/META-INF/resources`.
- Giữ `sourceRoot` (`../../../plugins/<module>/web/src`), `tsconfig`, `assets` (COPY i18n của module vào `i18n/` trong output moduleếu cấu hình assets hiện có), `styles`.
- `deployUrl: "/modules/<key>/"` (hoặc `baseHref`/`--base-href` khi build) để lazy chunk của module load dưới `/modules/<key>/`; Developer kiểm tra bundle output: nếu `main.js` dùng relative import thì không phải đổi; nếu dùng `publicPath` ⇒ đặt `deployUrl`; kiểm chứng bằng browser network không 404 chunk, 0 `console.error`.
- Web app chính (`web` project): giữ output `dist/web/browser` (hoặc cấu hình hiện tại); build xong copy/merge `dist/modules/**` vào `dist/web/browser/modules/**`.

### 2.3. `scripts/build-web-sme.mjs`

```
1. node scripts/link-plugin-node-modules.mjs            (giữ; đảm bảo plugin web resolve node_modules)
2. npm --prefix src/frontend/web run build -- --configuration production   (hoặc `ng build web`)
   -> src/frontend/web/dist/web/browser
3. for each [project,key] in MAPPING (tuần tự):
   npm --prefix src/frontend/web exec ng build <project> --configuration production
   -> src/frontend/web/dist/modules/<key>
4. merge src/frontend/web/dist/modules/<key>/* -> src/frontend/web/dist/web/browser/modules/<key>/
   (không gộp i18n module vào i18n web; giữ /modules/<key>/i18n/)
5. kiểm tra: dist/web/browser/index.html; đủ 10 file dist/web/browser/modules/<key>/main.js;
   mỗi module nếu có i18n -> /modules/<key>/i18n/vi.json + en.json; web i18n/vi.json + en.json;
   nếu thiếu -> console.error + process.exit(1)
6. in summary: danh sách file main.js size + tổng thời gian; exit 0
```

- `package.json` (root): thay/đặt `"web:build": "node scripts/build-web-sme.mjs"` (hoặc thêm `"web:build:sme"` và alias `web:build` trỏ script mới); giữ các script khác không liên quan; không gọi script ghi vào `plugins/*/src/main/resources/META-INF/resources` trong `web:build`.
- **`sync-inventory-i18n.mjs` / script cũ ghi META-INF:** không gọi trong pipeline mới; giữ file (không xóa) tránh phá working tree Sprint 13; nếu script kiểm tra QA cũ liên quan xử lý ở W7/W9.
- **Không copy** `server`/`node_modules` thừa; xóa `dist` trước build (`rm -rf src/frontend/web/dist`) để tránh stale module (window/Cross-platform: dùng `fs.rmSync` recursive force trong script).

### 2.4. nginx (`deployments/docker/web/nginx.conf` hoặc vị trí mới) & Dockerfile.web

```nginx
server {
  listen 8080;
  server_name _;
  root /usr/share/nginx/html;
  index index.html;

  location = /healthz { access_log off; return 200 "ok\n"; add_header Content-Type text/plain; }

  location /api/ {
    proxy_pass http://backend:8080;
    proxy_http_version 1.1;
    proxy_set_header Host $host;
    proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
    proxy_set_header X-Forwarded-Proto $scheme;
    client_max_body_size 25m;
  }

  location /modules/ {
    try_files $uri =404;
    location ~ /main\.js$ { add_header Cache-Control "no-cache"; }
    location ~* \.(js|css|woff2?|png|svg|jpg|jpeg|webp)$ { add_header Cache-Control "public, max-age=31536000, immutable"; }
  }

  location / { try_files $uri $uri/ /index.html; }
}
```

- Không có location `/plugins-runtime/`; không log query string (`log_format` không ghi `$args`/`$request` đầy đủ nếu có token query cũ — dùng format không query: `'$remote_addr [$time_local] "$request_method $uri $server_protocol" $status $body_bytes_sent'`); `$uri` không gồm query string.
- `Dockerfile.web` multi-stage (`node:22-alpine` → `nginx:1.27-alpine`), context = repo root (`.dockerignore` loại `**/node_modules` trừ cần? giữ đúng như backend build hiện có; nếu root `.dockerignore` chắn `plugins/*/web` phải cho phép); copy `package.json`, `package-lock.json` (nếu có), `scripts/`, `src/frontend/web`, `src/frontend/shared`, `plugins/*/web`, `packages/` (nếu có); chạy `npm ci` (hoặc `npm install` theo lockfile) trong `src/frontend/web` + deps root cần cho script; `node scripts/build-web-sme.mjs`; copy `src/frontend/web/dist/web/browser` → `/usr/share/nginx/html`; copy nginx.conf.

## 3. Route, menu, module host, public & mobile

### 3.1. Route web (`src/frontend/web/src/app/app.routes.ts`)

| Route | Component | Guard/điều kiện | Ghi chú |
| :--- | :--- | :--- | :--- |
| `/apps/:moduleKey` (+ con `**` giữ deep link hiện có) | `ModuleScreenHostComponent` (đổi tên từ `PluginScreenHostComponent`) | `authGuard` + tenant context; manifest resolution | Giữ route `/apps/catalog`, `/apps/inventory/...`, `/apps/employee/...`; nếu module tắt/không có → empty `MODULE_SCREEN_DISABLED` / `MODULE_SCREEN_NOT_FOUND`; không quyền → `MODULE_SCREEN_FORBIDDEN` |
| `/settings/apps/:moduleKey` | giữ component/redirect hiện có (host settings module) | auth + permission | Giữ deep link |
| `/platform/apps/:moduleKey` | `ModuleScreenHostComponent` | `platformGuard` | catalog platform screen giữ |
| `/settings/modules` | `ModuleAdminComponent` (tenant admin) | `authGuard`, `permissionGuard('core:module:read')` | Mới — §5.1 |
| `/platform/modules` | `PlatformModuleAdminComponent` (hoặc `ModuleAdminComponent` với `mode="platform"` read-only) | platform guard | Mới — §5.2 |
| `/settings/plugins`, `/settings/plugin-credentials`, `/settings/plugin-marketplace` | redirect → `/settings/modules` | — | Giữ tương thích bookmark |
| `/platform/plugins`, `/platform/plugin-credentials`, `/platform/tenant-private-plugins` | redirect → `/platform/modules` | platform guard | |
| `/public/forms/:tenantSlug/:formSlug` | `PublicFormPageComponent` (hoặc trang HTML server `PublicFormPageResource`) | public | Load `/modules/form/main.js` tĩnh, token qua `POST /api/v1/public/session/form` |
| `/public/kiosk/:tenantSlug/:deviceCode` | `PublicKioskComponent` | public | Load `/modules/attendance/main.js` tĩnh, token qua `POST /api/v1/public/session/kiosk` |
| `/public/verify/:token` (nếu có route trang xác thực) | component hiện có | public | Gọi `GET /api/v1/public/document-verify/{token}` |

- Xóa route/component plugin cũ: `features/platform/plugins/*`, `features/settings/plugins/plugin-marketplace.component.*`, `plugin-credentials.component.*`, `tenant-plugin-register-drawer.component.*`, `platform-tenant-private-plugins.component.*`, `plugin-switch-list.component.*` → thay component module tương ứng; xóa `platform-plugin.service.ts`, `plugin.service.ts` (thay `module.service.ts`), `plugin-context.service.ts` → `module-context.service.ts`.
- Deep link: mọi child route `/apps/<key>/...` vẫn hoạt động sau F5 vì `module-screen-host` mount lại custom element và truyền route hiện tại qua `ModuleContext`; `op:route-change` giữ đồng bộ URL bằng `Location`/router của host (giữ logic hiện có, bỏ token).
- Redirect guard `legacyPluginRedirectGuard` → `legacyModuleRedirectGuard` giữ hành vi hiện tại; kiểm tra `/apps/:key` không bị redirect sai sang `/settings/apps/:key` nếu URL `/apps/...` là route chính đang dùng (đối chiếu `app.routes.ts` baseline).

### 3.2. Menu & layout

- `settings-layout.component.ts`: nhóm menu module dựng từ `moduleHost.screens()`; thêm item cố định `{ path: '/settings/modules', labelKey: 'MODULE_ADMIN_MENU', icon: IconName.GRID, permission: 'core:module:read', itemId: 'module-admin-menu-item' }`; bỏ nhãn `PLUGIN_MARKETPLACE_TITLE`/`PLUGIN_TENANT_CREDENTIALS_*`; permission menu dùng `PermissionChecker` hiện có; các route module tắt biến mất khỏi menu khi `refreshManifest()` sau toggle.
- TopBar/sidebar: giữ `LanguageSwitcher`, `TopBar` shared; không copy-paste; slot contributions (`notification-bell`…) render qua `ModuleSlotComponent` (đổi tên từ `plugin-slot`).
- Module tắt đang mở: sau toggle thành công gọi `moduleHost.refreshManifest(true)`; nếu route hiện tại thuộc module vừa tắt → host hiển thị empty `MODULE_SCREEN_DISABLED` (không điều hướng modal, không `console.error`); menu item biến mất.

### 3.3. Public form & kiosk

- **`PublicFormPageResource` (Core HTML):** trả HTML tối giản (không inline Angular; HTML tĩnh server): `<link rel="stylesheet" href="/modules/form/styles.css">`, `<script type="module" src="/modules/form/main.js"></script>`, container `<op-form-fill id="public-form-fill" ...>`; script bootstrap nhỏ trong trang (hoặc trong `app.routes` public component) gọi `POST /api/v1/public/session/form` với `{tenant_slug, form_slug}` lấy `token`, set attribute `public-token` (không đưa token vào URL/history/log) trên element; ẩn form khi lỗi session và hiển thị thông báo i18n qua key lỗi (`PUBLIC_TENANT_NOT_FOUND`/`PUBLIC_MODULE_TARGET_NOT_AVAILABLE`/`PUBLIC_RATE_LIMITED`) trong `#public-form-error` (text Việt/Anh lấy từ dictionary tĩnh của module form hoặc Core i18n — dùng key có sẵn).
- **`plugins/form/web/src/app/form.service.ts`:** public API base `/api/v1/form/public`; bỏ query `plugin_token`; lấy token từ `FormFill` input `publicToken` (attribute `public-token`) hoặc service setter; header `Authorization: Bearer <token>` cho mọi request public (kể cả upload file); admin API `/api/v1/form`.
- **`public-kiosk.component.ts`:** gọi `POST /api/v1/public/session/kiosk` body `{tenant_slug, device_code, device_token}` (device_token lấy từ query/path hiện có hoặc env/màn hình kiosk giữ baseline; không log); lấy `token`; load `/modules/attendance/styles.css` + `/modules/attendance/main.js` tĩnh (không query token); truyền `token` vào element `op-attendance-app` qua property/attribute `public-token`; attendance service dùng Bearer cho `/api/v1/attendance/kiosks/...`; giữ device token riêng của kiosk theo baseline nếu API yêu cầu trong body.
- **Verify:** `PublicDocumentVerifyResource` HTML/JSON giữ path; nếu có trang web `/public/verify/:token` gọi `GET /api/v1/public/document-verify/{token}` (anonymous) hiển thị kết quả; bỏ `plugin_token` ở mọi link tải file; `SignedDocumentResource` đổi sang tenant Bearer hoặc giữ contract baseline theo DES-API §7.1 (Developer chốt cùng DES-API).
- Mọi request public không gửi access token người dùng; interceptor `auth-header.interceptor.ts` bỏ nhánh `publicPluginToken`/`/api/v1/plugins/runtime/`; chỉ gắn Bearer access token cho API cần đăng nhập (dùng danh sách/pattern hiện có trừ public path; module public tự gắn header từ token public trong service).

### 3.4. Mobile (`src/frontend/mobile`)

- `environment.ts`/`environment.prod.ts`: thêm `moduleAssetsBaseUrl` (dev `http://localhost:4200` hoặc URL web container; prod `''` same-origin web; đọc từ `OPENERP_MODULE_ASSETS_URL` khi build/config hiện có).
- `catalog.page.ts`: bỏ `/api/v1/plugins/runtime/catalog/main.js?plugin_token=` + `session-token`; lấy manifest `GET /api/v1/modules/ui-manifest` (hoặc registry tĩnh) → load script `${moduleAssetsBaseUrl}/modules/catalog/main.js`; truyền context Bearer qua interceptor Ionic.
- `plugin.service.ts` → gọi `GET /api/v1/modules` (thay `/api/v1/tenant/plugins`); `plugin-context.service.ts`/`plugin-screen.page.ts`/`plugins.page.ts` dùng `/api/v1/modules/ui-manifest` + `/modules/<key>/main.js`; bỏ `plugin_token`; `auth.interceptor.ts` bỏ nhánh plugin token.
- Route hiện có giữ nguyên; module tắt không hiện trong `plugins.page`/menu; không có `.spec.ts` mới.

## 4. `@shared/module-host` & shared services (contract file)

| File | Thay đổi |
| :--- | :--- |
| `src/frontend/shared/module-host/module-host.service.ts` (mới; thay `plugin-host.service.ts`) | `loadManifest(force=false)` → `GET /api/v1/modules/ui-manifest?platform=<desktop\|mobile>` (platform suy từ breakpoint `window.innerWidth < 768` hoặc `Platform` service; hoặc gọi không query để backend trả tất cả rồi FE lọc — chốt: truyền `platform` khi biết, backend lọc; FE vẫn lọc an toàn); signals `manifest/screens/slots/loading/error` (giữ kiểu signal hiện có); `entryUrl(entry)` trả nguyên đường dẫn same-origin (validate bắt đầu `/modules/`; không ghép gateway/token); `refreshManifest()`; bỏ `session()`, `runtimeUrlWithToken()`, `sessions` map, `runtimeEntryUrl()`; giữ các method `slot(slotCode)`, `screensForRoute(...)` |
| `module-host.model.ts` (đổi tên từ `plugin-host.model.ts`) | `ModuleUiManifest` (`contract_version`, `modules`, `screens`, `slots`), `ModuleHostScreen` (field snake/camel theo mapping API: `moduleKey`, `route`, `titleKey`, `permission`, `order`, `renderMode`, `entry`, `tagName`, `platforms`, `readOnly`, `isolation`), `ModuleHostContribution` (`contributionId`, `moduleKey`, `entry`, `tagName`, `titleKey`, `permission`, `order`, `platforms`), `ModuleHostSlot`, `ModuleContext` (`module_key` thay `plugin_key`, giữ `apiBaseUrl`, `language`, `theme`, `permissions`, `navigate`, `notify`, `token?` cho public) |
| `module-route.ts`, `module-feature-flags.ts`, `module-shared-runtime.service.ts`, `module-theme-tokens.ts`, `module-host.tokens.ts` | Đổi tên từ file plugin tương ứng; giữ logic validate `op:route-change`, `op:navigate`, theme/i18n/shared runtime; bỏ xử lý token/gateway; token `PLUGIN_PERMISSION_CHECKER` → `MODULE_PERMISSION_CHECKER` |
| `module-web-component-loader/` | Từ `web-component-loader/`: load script tĩnh `/modules/<key>/main.js` một lần theo URL (Map cache), không token/không query; mount custom element; truyền `ModuleContext`; giữ shadow/light DOM, `op:route-change`; bỏ `PluginModuleFederationLoaderComponent` (MF/runtime) |
| `module-contribution-outlet/`, `module-slot/` | Từ `contribution-outlet/`, `plugin-slot/`: render slot contributions theo manifest; `module_key`; ẩn nếu module tắt (manifest không có) |
| `src/frontend/shared/index.ts` | export `./module-host`; xóa thư mục `plugin-host` sau khi cập nhật hết import; giữ export cũ nếu còn consumer ngoài 2 app thì alias tạm và ghi TODO — **không** để import `plugin-host` trong code web/mobile |
| `src/frontend/shared/services/auth-header.interceptor.ts` | Bỏ nhánh `publicPluginToken`/`/api/v1/plugins/runtime/`; chỉ gắn `Authorization: Bearer <access token>` cho API được bảo vệ (không gắn cho `/api/v1/public/**`, `/api/v1/auth/**` nếu chưa có token, và không gắn đè header module public tự set — kiểm tra `HttpRequest` đã có `Authorization` thì giữ nguyên, không ghi đè) |
| `src/frontend/shared/services/catalog.service.ts` | `LOOKUP_PATH = '/api/v1/catalog/lookup'`, `ITEMS_PATH = '/api/v1/catalog/items'` (bỏ runtime prefix) |
| `src/frontend/shared/services/trace-context.service.ts` | Bỏ `PLUGIN_RUNTIME_PATTERN`; `TRACED_PATH_PREFIXES = ['/api/']` |

- Module UI services (10 module) sửa base URL theo [ADR-S22-004 §4.2](../../05_solutions/05_ADR-S22-004_single_web_app_and_module_ui.md#42-sharedmodule-host-thay-sharedplugin-host) (attendance `/api/v1/attendance`, employee `/api/v1/employee`, org `/api/v1/org`, form `/api/v1/form` + `/api/v1/form/public`, workflow `/api/v1/workflow`, notification `/api/v1/in-app-notification`, catalog `/api/v1/catalog`, doctpl `/api/v1/doctpl`, office `/api/v1/office/documents`, inventory `/api/v1/inventory`). **Inventory:** chỉ sửa hằng `API`/import cần thiết trong `plugins/inventory/web/src/app/core/inventory-api.service.ts` và các file liên quan nếu bắt buộc; không revert/không format lại các thay đổi working tree khác.
- `module-screen-host.component.ts/.html` (đổi tên từ `plugin-screen-host`): resolve screen theo `:moduleKey` từ `moduleHost.screens()`; kiểm permission (`MODULE_PERMISSION_CHECKER`); nếu manifest chưa load → loading; không có screen mà module bị tắt → empty `MODULE_SCREEN_DISABLED` (`id="module-screen-disabled"`); không có module → `MODULE_SCREEN_NOT_FOUND` (`id="module-screen-not-found"`); thiếu quyền → `MODULE_SCREEN_FORBIDDEN` (`id="module-screen-forbidden"`); mount loader với `inputId`/container id `module-screen-host`; bỏ code `PLUGIN_RUNTIME_TOKEN_INVALID`/clearSession.

## 5. Màn hình quản trị module (module admin UI)

### 5.1. `/settings/modules` — Tenant module admin (mới)

- **Quyền:** route guard `core:module:read`; nút bật/tắt kiểm `core:module:manage` (nếu thiếu disable kèm tooltip `MODULE_ADMIN_NO_PERMISSION` — hoặc ẩn action, chọn disable + tooltip i18n).
- **Bố cục Desktop (≥1280px):** high-density single pane: heading ngắn `MODULE_ADMIN_TITLE` + icon help tooltip (`MODULE_ADMIN_HELP_TOOLTIP`, không banner/subtitle dài); thanh công cụ Data View (`@shared` table/data-view) gồm ô tìm kiếm `module-admin-search` (theo tên/key, i18n placeholder), filter trạng thái `module-admin-filter-status` (`ALL|ACTIVE|INACTIVE`), filter nền tảng `module-admin-filter-platform` (`ALL|desktop|mobile`), nút cột `module-admin-columns-toggle` (panel ẩn/hiện + kéo/nút lên-xuống đổi thứ tự cột), chọn số hàng/trang `module-admin-page-size` (`10|20|50`, mặc định `20`; 10 module nên 1 trang; vẫn hỗ trợ phân trang URL `page`/`size`), nút refresh `module-admin-refresh`.
- **Bảng (shared Data View, sticky header/footer, chỉ scroll body):** cột chuẩn (id cột cố định):
  | Cột | Key dữ liệu | Hiển thị | Sort | Mặc định hiện |
  | :--- | :--- | :--- | :--- | :--- |
  | Module | `module` | `ModuleAdminColModule`: tên i18n `MODULE_<KEY>_NAME` + key `module_key` (text-xs neutral-500) + icon trạng thái | Có (`order` mặc định asc / `name`) | Có |
  | Trạng thái | `status` | Badge `ColorVariant` (`SUCCESS` cho ACTIVE, `NEUTRAL`/`WARNING` cho INACTIVE) + `SizeVariant.SM`; text key `MODULE_ADMIN_STATUS_ACTIVE/INACTIVE` | Có | Có |
  | Phụ thuộc | `dependencies` | Danh sách tên i18n ngắn (tối đa 2 + `+n` tooltip i18n danh sách đầy đủ) | Có (số lượng) | Có |
  | Phụ thuộc ngược | `dependents` | Danh sách module đang ACTIVE phụ thuộc (nếu có) | Có | Không (tùy chọn hiện) |
  | Nền tảng | `platforms` | Icon/text ngắn `desktop`, `mobile` (i18n `MODULE_ADMIN_PLATFORM_DESKTOP/MOBILE`) | Có | Có |
  | Thứ tự | `order` | số | Có | Không |
  | Cập nhật | `updated_at` | format ngày giờ theo locale (`DatePipe`), ISO tooltip | Có | Có |
  | Hành động | `actions` | nút bật/tắt `SizeVariant.SM`, `ShapeVariant` mặc định; enable khi `can_enable`, disable khi `can_disable`; tooltip lý do khóa (`MODULE_ADMIN_DEPENDENCY_BLOCKED` / `MODULE_ADMIN_DEPENDENTS_BLOCKED`) | Không | Có (ghim cuối, không ẩn) |
- **Hành vi toggle:** nhấn nút mở **drawer xác nhận route-driven** (`?drawer=toggle&module=<key>`; stacked drawer không dùng modal): tiêu đề `MODULE_ADMIN_DRAWER_TITLE`, mô tả `MODULE_ADMIN_DRAWER_DESC` (params module, trạng thái đích), danh sách dependency/dependents nếu có, nút xác nhận `id="module-admin-drawer-confirm"` (`buttonId`), hủy `id="module-admin-drawer-cancel"`, đóng `id="module-admin-drawer-close"`; drawer dùng shared drawer component (focus trap, ESC/backdrop đóng và xóa query param, stacked drawer nếu mở chi tiết dependency — cho phép `?drawer=detail&module=<key>` là stacked drawer thứ 2 từ context menu "Xem chi tiết").
- **Gọi API:** xác nhận → `PUT /api/v1/tenant/modules/{moduleKey}` body `{status, expected_version}`; thành công → đóng drawer (xóa `drawer`,`module`), cập nhật list tại chỗ + toast/inline success `MODULE_ADMIN_SUCCESS_ENABLED/DISABLED` (i18n params module), gọi `ModuleHostService.refreshManifest(true)` và cập nhật menu; lỗi 409 dependency/conflict → giữ drawer, hiển thị lỗi inline i18n theo `code` + `params` (`MODULE_DEPENDENCY_NOT_ENABLED` params `missing`, `MODULE_DEPENDENCY_CONFLICT` params `dependents`, `MODULE_STATUS_CONFLICT` → reload list), không `console.error`; lỗi 403 permission → thông báo i18n `IAM_PERMISSION_DENIED_FUNCTIONAL`.
- **Trạng thái màn hình:** loading skeleton `module-admin-loading`; empty (lọc không kết quả) `module-admin-empty` + nút xóa lọc; lỗi tải `module-admin-error` + nút thử lại `module-admin-retry`; forbidden (thiếu quyền route) `module-admin-forbidden` (nếu guard cho vào nhưng API 403).
- **Context menu chuột phải trên mỗi hàng (và long-press/nút `module-admin-row-menu-<key>` trên mobile ≥40px):** các mục i18n: `MODULE_ADMIN_CTX_ENABLE` (disable nếu `!can_enable` hoặc không có quyền), `MODULE_ADMIN_CTX_DISABLE` (disable nếu `!can_disable`), `MODULE_ADMIN_CTX_VIEW_DETAIL` (mở stacked drawer `?drawer=detail&module=<key>`), `MODULE_ADMIN_CTX_COPY_KEY` (copy `module_key`, thông báo `MODULE_ADMIN_COPIED`), `MODULE_ADMIN_CTX_REFRESH` (reload). Context menu dùng shared `ContextMenuComponent` của `@shared` (không tự viết), đóng bằng ESC/click ngoài, hỗ trợ bàn phím.
- **URL state (2 chiều, giữ khi F5/Back/Forward):** query params `q`, `status`, `platform`, `sort` (`<field>:asc|desc`, mặc định `order:asc`), `page` (0-based), `size`, `cols` (danh sách cột hiện, phân tách `,`), `colOrder` (thứ tự cột), `drawer` (`toggle|detail`), `module` (`<key>` hợp lệ khi có drawer). Mọi thay đổi ghi URL bằng `router.navigate([], {queryParams, queryParamsHandling:'merge'})` / `replaceUrl` khi gõ search (`debounce` giữ mặc định hiện có của shared Data View, nếu có); đọc lại từ `ActivatedRoute.queryParamMap` để khôi phục bảng/drawer sau reload/deep link. Giá trị không hợp lệ → chuẩn hóa về mặc định, không lỗi.
- **Mobile (390×844):** dùng cùng Data View ở chế độ card/compact của shared table (hoặc cột tối thiểu: Module, Trạng thái, Hành động + menu ⋮), không tràn ngang (`overflow=0`), mọi nút/long-press ≥ 40px, drawer chiếm full-height có safe-area padding, context menu hiển thị dạng bottom-sheet shared component (cũng ≥40px, i18n, zero-emoji); filter/columns nằm trong nút `module-admin-toolbar-mobile` mở stacked drawer `?drawer=filters` (không modal) — nếu shared Data View mobile có toolbar sẵn, dùng đúng component và chỉ thêm ID.

### 5.2. `/platform/modules` — Platform module catalogue (mới, read-only)

- **Quyền:** platform guard/token (PlatformRoleRequiredFilter API).
- **Nội dung:** Data View shared hiển thị 10 module từ `GET /api/v1/platform/modules`: cột Module (tên i18n + key), Version, Phụ thuộc, Nền tảng, Thứ tự, Default enabled; toolbar tìm kiếm/filter/columns (dùng cùng cơ chế URL), không có nút toggle (read-only); empty/error/loading states ID `platform-modules-*`; context menu mục Copy key/Refresh/View detail (stacked drawer `?drawer=detail&module=<key>` xem permission/dependency list); i18n key `MODULE_ADMIN_PLATFORM_TITLE`, dùng chung key cột.
- **`module-switch-list` trong trang chi tiết tenant (platform):** thay `plugin-switch-list.component` bằng `PlatformTenantModuleSwitchListComponent` (`features/platform/tenants/module-switch-list.component.*`) gọi `GET/PUT /api/v1/platform/tenants/{tenantId}/modules[/{moduleKey}]`; bảng nhỏ cùng shared Data View + URL state (query params của tenant detail hiện có thêm `moduleStatus`, `moduleDrawer`, `moduleKey`); ID `platform-tenant-modules-*`; audit/confirm drawer dùng lại component drawer chung với props khác nhau.

### 5.3. Màn hình phụ & thông báo

- Menu settings thêm mục `MODULE_ADMIN_MENU` (`core:module:read`), thay hoàn toàn menu plugin marketplace/credentials; trang `help`/tooltip nêu ngắn trên UI bằng tooltip icon, không banner.
- `ModuleHostService.refreshManifest(true)` gọi sau toggle; nếu manifest lỗi 401 → xử lý như session hết hạn hiện có (không hardcode text).
- Không hiển thị `plugin_token`, URL runtime, hay chuỗi `PLUGIN_*` trong UI; mọi text qua i18n.

## 6. Stable element ID catalog (bắt buộc cho QA/script)

Pattern: `<module|plugin>-<screen>-<element>[-<key>]` ASCII `kebab-case`, duy nhất toàn DOM tại một thời điểm, không dùng text/class làm selector. Component dùng chung (`@shared` Data View/table/drawer/context menu/drawer footer) nhận `inputId`/`buttonId`/`panelId`/`tableId` (không nhận prop tên `id`) và forward xuống đúng 1 element native.

| Nhóm | ID | Phần tử |
| :--- | :--- | :--- |
| Tenant module admin | `module-admin-screen` | container màn hình `/settings/modules` |
| | `module-admin-toolbar` | vùng toolbar Data View |
| | `module-admin-search` | ô search (`inputId`) |
| | `module-admin-filter-status` | select/segmented lọc trạng thái |
| | `module-admin-filter-platform` | lọc nền tảng |
| | `module-admin-columns-toggle` | nút mở panel cột (`buttonId`) |
| | `module-admin-columns-panel` | panel ẩn/hiện + đổi thứ tự cột (`panelId`) |
| | `module-admin-column-toggle-<column>` (`module,status,dependencies,dependents,platforms,order,updated,actions`) | checkbox từng cột |
| | `module-admin-column-move-up-<column>` / `module-admin-column-move-down-<column>` | nút đổi thứ tự cột |
| | `module-admin-page-size` | chọn số hàng/trang |
| | `module-admin-refresh` | nút reload |
| | `module-admin-table` | table/Data View (`tableId`) |
| | `module-admin-row-<moduleKey>` | hàng (`<tr>`) cho 10 key |
| | `module-admin-cell-module-<key>` / `module-admin-cell-status-<key>` / `module-admin-cell-dependencies-<key>` / `module-admin-cell-dependents-<key>` / `module-admin-cell-platforms-<key>` / `module-admin-cell-order-<key>` / `module-admin-cell-updated-<key>` | ô dữ liệu |
| | `module-admin-toggle-<key>` | nút/nút gạt mở drawer xác nhận trên hàng |
| | `module-admin-action-enable-<key>` / `module-admin-action-disable-<key>` | nút hành động cụ thể nếu tách 2 nút (hoặc `module-admin-toggle-<key>` là nút duy nhất; chọn **1 nút `module-admin-toggle-<key>`** + trạng thái khóa rõ; giữ 2 ID alias không dùng) |
| | `module-admin-row-menu-<key>` | nút ⋮/long-press mở context menu (mobile fallback) |
| | `module-admin-drawer` | drawer gốc (`panelId`, route `?drawer=toggle\|detail\|filters`) |
| | `module-admin-drawer-title` / `module-admin-drawer-desc` | tiêu đề/mô tả |
| | `module-admin-drawer-detail-dependencies-<key>` | vùng chi tiết dependency (drawer detail) |
| | `module-admin-drawer-confirm` / `module-admin-drawer-cancel` / `module-admin-drawer-close` | nút xác nhận/hủy/đóng (`buttonId`) |
| | `module-admin-toast` | thông báo thành công/lỗi inline/toast |
| | `module-admin-loading` / `module-admin-empty` / `module-admin-error` / `module-admin-retry` / `module-admin-forbidden` | trạng thái |
| | `module-admin-context-menu` | menu chuột phải (shared) + item `module-admin-context-menu-<action>` (enable/disable/detail/copy/refresh) |
| Platform modules | `platform-modules-screen`, `platform-modules-search`, `platform-modules-table`, `platform-modules-row-<key>`, `platform-modules-row-menu-<key>`, `platform-modules-drawer`, `platform-modules-drawer-close`, `platform-modules-loading`, `platform-modules-empty`, `platform-modules-error`, `platform-modules-retry` | tương tự, read-only |
| Platform tenant modules | `platform-tenant-modules-screen`, `platform-tenant-modules-table`, `platform-tenant-modules-row-<key>`, `platform-tenant-modules-toggle-<key>`, `platform-tenant-modules-drawer`, `platform-tenant-modules-drawer-confirm`, `platform-tenant-modules-drawer-cancel`, `platform-tenant-modules-context-menu`, `platform-tenant-modules-loading`, `platform-tenant-modules-empty`, `platform-tenant-modules-error` | trong trang chi tiết tenant |
| Module host | `module-screen-host`, `module-screen-loading`, `module-screen-empty`, `module-screen-forbidden`, `module-screen-disabled`, `module-screen-not-found` | màn hình `/apps/:moduleKey` |
| Menu | `module-admin-menu-item`, `module-admin-menu-item-label` (text từ i18n) | menu settings |
| Public | `public-form-fill`, `public-form-error`, `public-kiosk-app`, `public-kiosk-error` (giữ ID public hiện có nếu đã có, thêm nếu thiếu) | trang public |

- Nếu component hiện có đang dùng ID cũ (`plugin-*`), đặt ID mới theo bảng trên; không giữ 2 ID trùng chức năng trên cùng phần tử; ghi chú map ID cũ→mới trong PR để QA cập nhật script.
- Quy tắc kiểm tra tự động (static grep/QA): không có `id` trùng trong template render; không ID ngẫu nhiên (`id="mat-..."`, `id="{{ ... }}"` động với random); không dùng `PLUGIN_`/`plugin-` làm prefix ID mới.

## 7. Tiêu chí kiểm chứng browser (AC-S22-05)

| Mã | Tiêu chí | Cách QA kiểm |
| :--- | :--- | :--- |
| UI-S22-01 | Build 1 dist chứa web app + 10 bundle `/modules/<key>/main.js`; build không ghi vào `plugins/*/src/main/resources/META-INF/resources` | `npm run web:build` (chạy `scripts/build-web-sme.mjs`) exit 0; kiểm file dist đủ 10 + i18n; `git status --porcelain plugins/*/src/main/resources/META-INF/resources` không phát sinh thay đổi mới ngoài baseline Sprint 13 |
| UI-S22-02 | Network không còn request `/api/v1/plugins/ui-manifest`, `/api/v1/plugins/session-token`, `/api/v1/plugins/runtime/*`; không `plugin_token` trong URL/query/asset | QA mở 10 module route + public form/kiosk + toggle modules, log network/HAR; grep dist & scripts (`rg "plugin_token|plugins/runtime" src/frontend plugins/*/web dist`) 0 trong code runtime |
| UI-S22-03 | `/apps/:key` + deep link 10 module hoạt động Desktop 1280px & Mobile 390×844; 0 `console.error`; overflow=0; touch target ≥40px | QA luồng đăng nhập → mở từng module → route con (inventory routes, doctpl drawer, workflow task, attendance timesheet), reload F5, Back/Forward; mobile emulation kiểm overflow/touch |
| UI-S22-04 | Manifest `/api/v1/modules/ui-manifest` lọc module ACTIVE + permission; tắt module → ẩn menu/route, API 403 `MODULE_DISABLED_FOR_TENANT`, bật lại phục hồi | Browser toggle `/settings/modules` cho từng module (đủ dependency), quan sát menu, F5 giữ trạng thái, gọi API trực tiếp nhận 403 code/params; bật lại thấy lại menu/route/dữ liệu cũ |
| UI-S22-05 | Module admin `/settings/modules`: Data View đủ filter/sort/column ẩn-hiện-thứ tự/page size; sticky header/footer; context menu chuột phải đủ chức năng; drawer route `?drawer=toggle&module=...`; URL giữ F5/Back/Forward; 0 modal cho toggle | QA thao tác thủ công + screenshot Desktop/Mobile; kiểm query params sau mỗi thao tác; kiểm DOM ID theo §6; bắt mọi request/console |
| UI-S22-06 | i18n 100% vi/en (kể cả lỗi/params/aria-label/tooltip), Zero-Emoji, không text tĩnh; `i18n:check` pass | Đổi ngôn ngữ trên màn hình module admin + toast lỗi dependency; grep template/TS không chuỗi tiếng Việt/Anh hardcode; kiểm emoji (regex unicode) 0 |
| UI-S22-07 | Public form/kiosk/verify: lấy token qua session endpoint, gọi API Bearer, load `/modules/<key>/main.js` tĩnh không token; kiosk hết hạn → 401 xử lý không `console.error`; Mobile gọi API `/api/v1/...` + bundle tĩnh `moduleAssetsBaseUrl`, không session-token/runtime | QA luồng public form submit → verify; kiosk emulation 390×844; kiểm network, không query token; kiểm mobile catalog/module page; chức năng cũ không hồi quy |

## 8. i18n keys & design tokens

### 8.1. Key bắt buộc thêm vào `src/frontend/web/public/i18n/{vi,en}.json`, `src/frontend/mobile/public/i18n/{vi,en}.json` (và dictionary module nếu hiển thị trong module)

- **Mã kết quả/lỗi API:** `MODULE_LIST_SUCCESS`, `MODULE_UI_MANIFEST_SUCCESS`, `TENANT_MODULE_LIST_SUCCESS`, `MODULE_ENABLED_SUCCESS`, `MODULE_DISABLED_SUCCESS`, `PLATFORM_MODULE_LIST_SUCCESS`, `PLATFORM_TENANT_MODULE_LIST_SUCCESS`, `PLATFORM_MODULE_UPDATED_SUCCESS`, `MODULE_DISABLED_FOR_TENANT`, `MODULE_NOT_FOUND`, `MODULE_DEPENDENCY_NOT_ENABLED`, `MODULE_DEPENDENCY_CONFLICT`, `MODULE_STATUS_INVALID`, `MODULE_STATUS_CONFLICT`, `TENANT_CONTEXT_REQUIRED`, `PUBLIC_SESSION_ISSUED`, `PUBLIC_TENANT_NOT_FOUND`, `PUBLIC_MODULE_TARGET_NOT_AVAILABLE`, `PUBLIC_SURFACE_SCOPE_FORBIDDEN`, `PUBLIC_RATE_LIMITED`, `DOCTPL_VERIFY_UNAVAILABLE`; message dùng `{module}`, `{missing}`, `{dependents}`, `{retry_after}` khớp `params` API.
- **Tên/mô tả module (i18n key dùng trong `ModuleRegistry`):** `MODULE_CATALOG_NAME/DESCRIPTION`, `MODULE_ORG_STRUCTURE_NAME/DESCRIPTION`, `MODULE_EMPLOYEE_NAME/DESCRIPTION`, `MODULE_FORM_NAME/DESCRIPTION`, `MODULE_WORKFLOW_NAME/DESCRIPTION`, `MODULE_ATTENDANCE_NAME/DESCRIPTION`, `MODULE_DOCUMENT_TEMPLATE_NAME/DESCRIPTION`, `MODULE_IN_APP_NOTIFICATION_NAME/DESCRIPTION`, `MODULE_OFFICE_WEBAPP_NAME/DESCRIPTION`, `MODULE_INVENTORY_NAME/DESCRIPTION` (hoặc tái dùng key `PLUGIN_*` nếu đã tồn tại đầy đủ trong web i18n — nếu chọn tái dùng, giữ key ổn định và ghi rõ trong `ModuleRegistry`; không tồn tại key thiếu ở vi hoặc en).
- **Nhãn màn hình admin:** `MODULE_ADMIN_MENU`, `MODULE_ADMIN_TITLE`, `MODULE_ADMIN_HELP_TOOLTIP`, `MODULE_ADMIN_COL_MODULE`, `MODULE_ADMIN_COL_STATUS`, `MODULE_ADMIN_COL_DEPENDENCIES`, `MODULE_ADMIN_COL_DEPENDENTS`, `MODULE_ADMIN_COL_PLATFORMS`, `MODULE_ADMIN_COL_ORDER`, `MODULE_ADMIN_COL_UPDATED`, `MODULE_ADMIN_COL_ACTIONS`, `MODULE_ADMIN_COLUMN_VISIBILITY`, `MODULE_ADMIN_COLUMN_ORDER`, `MODULE_ADMIN_COLUMN_MOVE_UP`, `MODULE_ADMIN_COLUMN_MOVE_DOWN`, `MODULE_ADMIN_FILTER_STATUS_ALL`, `MODULE_ADMIN_FILTER_PLATFORM_ALL`, `MODULE_ADMIN_PLATFORM_DESKTOP`, `MODULE_ADMIN_PLATFORM_MOBILE`, `MODULE_ADMIN_STATUS_ACTIVE`, `MODULE_ADMIN_STATUS_INACTIVE`, `MODULE_ADMIN_DEFAULT_ENABLED`, `MODULE_ADMIN_TOGGLE_LABEL`, `MODULE_ADMIN_ACTION_ENABLE`, `MODULE_ADMIN_ACTION_DISABLE`, `MODULE_ADMIN_NO_PERMISSION`, `MODULE_ADMIN_DRAWER_TITLE`, `MODULE_ADMIN_DRAWER_TITLE_DISABLE`, `MODULE_ADMIN_DRAWER_DESC`, `MODULE_ADMIN_DRAWER_DESC_DISABLE`, `MODULE_ADMIN_DRAWER_DETAIL_TITLE`, `MODULE_ADMIN_DRAWER_CONFIRM`, `MODULE_ADMIN_DRAWER_CANCEL`, `MODULE_ADMIN_DRAWER_CLOSE`, `MODULE_ADMIN_DEPENDENCY_BLOCKED`, `MODULE_ADMIN_DEPENDENTS_BLOCKED`, `MODULE_ADMIN_SUCCESS_ENABLED`, `MODULE_ADMIN_SUCCESS_DISABLED`, `MODULE_ADMIN_EMPTY`, `MODULE_ADMIN_ERROR_LOAD`, `MODULE_ADMIN_RETRY`, `MODULE_ADMIN_LOADING`, `MODULE_ADMIN_FORBIDDEN`, `MODULE_ADMIN_SEARCH_PLACEHOLDER`, `MODULE_ADMIN_PAGE_SIZE`, `MODULE_ADMIN_REFRESH`, `MODULE_ADMIN_PLATFORM_TITLE`, `MODULE_ADMIN_PLATFORM_HELP_TOOLTIP`, `MODULE_ADMIN_CTX_ENABLE`, `MODULE_ADMIN_CTX_DISABLE`, `MODULE_ADMIN_CTX_VIEW_DETAIL`, `MODULE_ADMIN_CTX_COPY_KEY`, `MODULE_ADMIN_CTX_REFRESH`, `MODULE_ADMIN_COPIED`, `MODULE_SCREEN_DISABLED`, `MODULE_SCREEN_FORBIDDEN`, `MODULE_SCREEN_NOT_FOUND`, `MODULE_SCREEN_LOADING`, `MODULE_SCREEN_EMPTY`.
- **Key dùng cho shared drawer/context menu nếu thiếu:** `COMMON_CONFIRM`, `COMMON_CANCEL`, `COMMON_CLOSE`, `COMMON_COPY`, `COMMON_REFRESH` (tái dùng key `@shared` hiện có nếu đã có; không tạo trùng nghĩa).
- **i18n module:** giữ dictionary hiện có của 10 module; nếu module dùng key lỗi API mới (ví dụ `MODULE_DASHBOARD`? không) chỉ thêm khi thực sự hiển thị; chạy `npm run i18n:check`/`i18n:check:strict` pass parity vi/en.
- **Không** để chuỗi tiếng Việt/Anh hardcode trong template/TS (kể cả `aria-label`, `title` tooltip, placeholder); dùng `| translate` hoặc directive; params i18n dùng `{name}` khớp `params`.

### 8.2. Design tokens & component dùng chung

- Badge trạng thái: `ColorVariant.SUCCESS` (ACTIVE), `ColorVariant.WARNING` hoặc `ColorVariant.NEUTRAL` (INACTIVE), `SizeVariant.SM`; nút: `SizeVariant.SM`, `ShapeVariant` mặc định theme (`rounded-sm`/theme shape, cấm `rounded-full`/`rounded-xl`); không tạo enum màu/size/variant riêng cho màn hình admin.
- Dùng component `@shared`: Data View/Table (`@shared/components/table` hoặc tên hiện có trong repo — Developer xác nhận path shared table và tái dùng đúng API `inputId/tableId/columns/filters/contextMenu`), Drawer (hỗ trợ stacked), Context Menu, Button/Icon/Spinner, IconComponent (SVG), Tooltip. Không cài thư viện UI mới. Icon ngữ nghĩa: `info`/`help-circle`/`settings`/`filter`/`refresh`/`more-vertical`/`columns`/`copy`; không emoji.
- Font/spacing: `text-xs`/`text-sm`, `p-1`/`p-2`, `gap-1`, `space-y-1.5`, viền `border-neutral-200 dark:border-neutral-800`; mật độ cao, không subtitle/banner dài; tooltip cho giải thích.

## 9. Truy vết AC → DES-UI

| AC | Phần |
| :--- | :--- |
| AC-S22-05 | §2 build 1 dist; §3 route/menu/public; §4 module-host; §5 module admin; §7 UI-S22-01..07 |
| AC-S22-04 | §5 toggle UI + lỗi 409/403; §3.2 menu ẩn module tắt; §7 UI-S22-04 |
| AC-S22-08 | DELIVERY §5 danh sách sửa docs (user guide/deployment guide/developer guide) |
| AC-S22-09 | §1, §6, §8 bất biến i18n/ID/token; §7 kiểm 0 console.error/overflow/touch target |
| AC-S22-10 | Không ghi đè working tree Sprint 13; không `.spec.ts`; §2.2 output dist/modules |

## 10. Liên kết

- [ADR-S22-004](../../05_solutions/05_ADR-S22-004_single_web_app_and_module_ui.md) · [DES-API-S22-001](../api/01_DES-API-S22-001_module_registry_and_module_api_contract.md) · [DES-ARCH-S22-001](../architecture/01_DES-ARCH-S22-001_modular_monolith_runtime.md) · [DELIVERY-S22-001](../../05_solutions/07_DELIVERY-S22-001_architect_delivery.md)
