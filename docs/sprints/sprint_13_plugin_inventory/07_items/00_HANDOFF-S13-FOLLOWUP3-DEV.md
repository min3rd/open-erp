# [HANDOFF-S13-FOLLOWUP3-DEV] Work order PM → `sdlc-developer` — Sửa static caching + cache-bust module styles (`BUG-789`)

| Trường | Giá trị |
| :--- | :--- |
| ID / phiên bản / trạng thái | HANDOFF-S13-FOLLOWUP3-DEV / **0.2** (0.1 Issued) / **Delivered — chờ PM xác nhận & tạo work order QA** |
| Ngày / owner / người giao | 2026-12-21 / `sdlc-pm` → `sdlc-developer` |
| Input hiện hành | [BUG-789](./BUG-789_static_cache_stale_index_and_immutable_module_styles.md) **0.2** · [TR-S13-001 8.5](../08_testing/01_TR-S13-001_inventory_acceptance.md) · [REV-S13-008 1.1](../09_review/08_REV-S13-008_inventory_layout_footer_gate.md) · baseline `feat/sprint-13-rework4-inventory` HEAD `bbd537719d81b50a68de4eb83bb8dd563f85c012` + working tree follow-up 3 (chưa commit) · 4 container healthy (`openerp-web` :8080, `openerp-backend` :8088, `openerp-postgres-primary` :5432, `openerp-redis` :6379) |
| depends_on / blocks | depends: `BUG-781..787` (không mở lại); blocks: QA retest `BUG-789` / TR 8.6; không đổi scope/AC/kiến trúc/API/DB/migration |
| Phản hồi người nhận | `sdlc-developer` 2026-12-21: Accepted — đã triển khai & tự kiểm chứng, cập nhật `BUG-789` **Fixed — chờ QA retest**; chi tiết §4 |

## 1. Mục tiêu & phạm vi

Sửa **BUG-789 High** để người dùng warm-cache nhận được bản mới sau deploy (không còn thấy "lỗi nguyên" do `index.html` cũ + `/modules/<key>/styles.css` bị cache `immutable` 1 năm), giữ nguyên toàn bộ kết quả follow-up 2 (`BUG-781..787` Verified — Done; TR 8.5) và không hồi quy manifest/loader/ID/i18n/API.

**Không làm:** không sửa backend/DB/Flyway/API contract; không thêm dependency; không tạo `.spec.ts`; không sửa evidence cũ; không `down -v`/reset/delete volume DB/Redis; không in token/password; không force-push.

## 2. Việc phải làm

### 2.1. Chính sách cache nginx (`deployments/docker/web/nginx.conf`)

- `index.html` và **mọi** SPA fallback (`/`, deep link như `/settings/apps/inventory/warehouses`) trả `Cache-Control: no-cache` (browser revalidate qua ETag/Last-Modified mỗi lần tải; xác nhận cả `GET /`, `GET /index.html`, `GET /settings/apps/inventory/warehouses`).
- Root asset có hash (`main-*.js`, `styles-*.css`, `chunk-*.js`, `polyfills-*.js`/hash asset khác nếu có) trả `Cache-Control: public, max-age=31536000, immutable`.
- Toàn bộ `/modules/**` (main.js, `styles.css` không hash, i18n json, chunk/html/ảnh…) trả `Cache-Control: no-cache`; **bỏ** immutable cho styles.css/asset không hash; giữ `try_files $uri =404`; lưu ý dùng prefix phù hợp (`^~ /modules/`) để regex root không đè lên module path.
- Root file tĩnh không hash (`i18n/`, `i18n-inventory/`, `word-calibration/`, `favicon.ico`) có chính sách rõ ràng (đề xuất `no-cache`); không để rơi vào immutable.
- Giữ `/healthz`, `/api/` proxy, access log path-only, không thêm token/query vào log; không phá SPA fallback.
- Kiểm tra `deployments/docker/web/nginx-tls.conf` (proxy sang `web:8080` phải giữ nguyên `Cache-Control` từ web, không ghi đè ngược) và các config tĩnh khác (`deployments/k8s/base/*`, `deployments/k8s/smoke/images/nginx.conf`, docs/ingress): nếu smoke tự serve tĩnh thì đồng bộ chính sách hoặc ghi rõ; ingress không override cache header.

### 2.2. Cache-bust cho URL styles module (bắt buộc, không chỉ đổi nginx)

- Chỉ đổi header không đủ với client đã cache `immutable` `/modules/<key>/styles.css` từ bản cũ — browser sẽ không gửi request lại URL cũ. Phải đổi URL styles khác URL cũ, ví dụ `/modules/<key>/styles.css?v=<buildToken>`.
- Thiết kế đề xuất (dev có thể điều chỉnh miễn đáp ứng hợp đồng + không phá manifest/entryUrl/ID/test):
  - `scripts/build-web-sme.mjs`: sau khi build 10 module + merge i18n, tính token build deterministic từ nội dung các file `modules/*/styles.css` (ví dụ SHA-256 theo thứ tự module; đổi khi CSS module đổi); inject `<meta name="openerp-build-token" content="...">` vào `dist/web/browser/index.html` (trước `</head>`); validate meta tồn tại.
  - Shared helper trong `src/frontend/shared/module-host/` (export qua `index.ts`): đọc meta token và tạo URL versioned cho asset module (thêm `?v=<token>` hoặc `&v=` nếu đã có query; fallback giữ nguyên URL khi không có meta để dev/`ng serve` không vỡ); encode token.
  - `module-web-component-loader.component.ts`: `loadModuleStyles()` dùng URL styles versioned; `loadedStyles` key theo URL versioned (để token mới tải lại styles mới); không đổi `entryUrl()`/manifest entry cho `main.js` (giữ URL `/modules/<key>/main.js` ổn định với `no-cache`), không đổi custom element/tag/stable ID.
  - `public-form-page.component.ts` và `public-kiosk.component.ts`: styles href dùng URL versioned tương tự; `main.js` script URL giữ ổn định; không đưa token vào URL (token public vẫn qua property như cũ).
  - Kiểm tra mọi chỗ khác hardcode `/modules/.../styles.css` hoặc asset module không hash; nếu i18n module không cần query vì `/modules/**` đã `no-cache` thì ghi rõ.
- Không phá `entryUrl`/manifest (`/modules/<key>/main.js`) hoặc ID ổn định; không dùng native `fetch()` mới; 100% i18n/zero-emoji/no inline template/no `#id` CSS; không sửa `.spec.ts`.

### 2.3. Build, deploy, verify thật

- Build: `npm run web:build` (hoặc pipeline `node scripts/build-web-sme.mjs`) EXIT 0; `npm run i18n:check` EXIT 0; static checks hiện có không vi phạm.
- Rebuild/redeploy web: `docker compose build web && docker compose up -d --no-deps web` (giữ nguyên DB/Redis/volume; backend không đổi); kiểm tra 4 container healthy; không reset DB.
- Verify header curl thật trên `http://localhost:8080` (ghi giá trị thật vào handoff + BUG-789):
  - `/`, `/index.html`, `/settings/apps/inventory/warehouses` → `Cache-Control: no-cache`.
  - Root hashed asset thực tế (tên mới sau build, ví dụ `/main-*.js`, `/styles-*.css`, `/chunk-*.js`) → `public, max-age=31536000, immutable`.
  - `/modules/inventory/main.js`, `/modules/inventory/styles.css`, `/modules/inventory/styles.css?v=<token>`, `/modules/workflow/styles.css`, `/modules/inventory/i18n/vi.json`, một `/modules/inventory/chunk-*.js` (nếu có) → `no-cache`.
  - Root non-hashed `/i18n/vi.json`, `/i18n-inventory/vi.json`, `/favicon.ico` (và `/word-calibration/...` nếu có) → theo chính sách đã chọn, ghi rõ.
  - `/healthz` 200, `/api/` proxy vẫn hoạt động (không hồi quy).
- Verify bundle served == local dist mới (md5), `index.html` chứa meta token, `/modules/inventory/styles.css?v=<token>` 200; đăng nhập + mở route `/apps/inventory`/`/settings/apps/inventory/warehouses` + workflow/form/office-webapp tải được module & CSS (không 404/CSP/i18n; login thật bằng credential QA local, không in token/password). Nếu có thể test nhanh bằng curl/Playwright fresh context; QA sẽ test warm-cache độc lập.
- Không cần sửa backend test; ghi rõ backend không thay đổi.

## 3. Output bàn giao & write scope

- **Write scope:** `deployments/docker/web/nginx.conf`, `deployments/docker/web/nginx-tls.conf` (chỉ nếu cần), `deployments/k8s/smoke/images/nginx.conf` (nếu đồng bộ), `scripts/build-web-sme.mjs`, `src/frontend/shared/module-host/**`, `src/frontend/web/src/app/features/public-form/public-form-page.component.ts`, `src/frontend/web/src/app/features/public-kiosk/public-kiosk.component.ts`; cập nhật [BUG-789](./BUG-789_static_cache_stale_index_and_immutable_module_styles.md) (status `Fixed — chờ QA retest` + mục kỹ thuật/kiểm chứng) và file handoff này (kết quả delivery); không sửa file ngoài scope nếu không cần (báo PM nếu phát hiện thêm).
- **Handoff phải ghi:** file đã sửa; cơ chế token/cache-bust + giá trị token thực tế; md5 bundle mới; header curl thực tế từng URL; kết quả build/i18n/static; tình trạng 4 container; xác nhận không đổi backend/DB/volume; hướng dẫn người dùng **hard-refresh 1 lần** (Ctrl+Shift+R) cho browser đã cache `index.html`/styles cũ; giới hạn nếu có (dev không claim QA Pass).
- **Hoàn thành khi:** PM nhận handoff, đối chiếu code/header/build thật, cập nhật BUG-789 `Fixed — chờ QA retest`; sau đó PM tạo work order `HANDOFF-S13-FOLLOWUP3-QA` cho `sdlc-qa` retest warm-cache + cập nhật TR 8.6.

## 4. Kết quả triển khai (developer — 2026-12-21)

- **Trạng thái:** `BUG-789` **Fixed — chờ QA retest** (không claim QA Pass/Verified/Done). Không sửa backend/API/DB/migration; không commit/push.
- **File đã sửa (8 + 1 mới):** `deployments/docker/web/nginx.conf`, `deployments/k8s/smoke/images/nginx.conf`, `scripts/build-web-sme.mjs`, `src/frontend/shared/module-host/module-build-token.ts` (mới), `src/frontend/shared/module-host/index.ts`, `src/frontend/shared/module-host/module-web-component-loader/module-web-component-loader.component.ts`, `src/frontend/web/src/app/features/public-form/public-form-page.component.ts`, `src/frontend/web/src/app/features/public-kiosk/public-kiosk.component.ts`; cập nhật [BUG-789](./BUG-789_static_cache_stale_index_and_immutable_module_styles.md) 0.2 + handoff này. Không đổi `nginx-tls.conf` (proxy không override `Cache-Control`) / `k8s/base/ingress.yaml` (không override).
- **Cơ chế token/cache-bust:** `scripts/build-web-sme.mjs` hash SHA-256 nội dung `modules/<key>/styles.css` theo thứ tự `MODULES` → 16 hex đầu = build token deterministic; inject `<meta name="openerp-build-token" content="<token>">` trước `</head>` trong `dist/web/browser/index.html`; helper `versionModuleAssetUrl()` (shared module-host, export `@shared`) thêm/replace `?v=<token>` (fallback nguyên URL khi không có meta cho dev/`ng serve`/mobile); loader dùng URL styles versioned làm key `loadedStyles`; public-form/public-kiosk dùng helper. `entryUrl`/`main.js`/manifest/stable ID giữ nguyên; module i18n không cần query vì `/modules/**` đã `no-cache`.
- **Token thực tế:** local build `1785d224db13ead8`; served (Docker build context) `3c5e34933c9c6bf3` — meta trong served `index.html` khớp recompute SHA-256 từ 10 `styles.css` served. Local/served token khác do Tailwind quét thêm `docs/`/`scripts/qa` trên máy dev (known difference BUG-787), không phải lỗi cache-bust.
- **Build/i18n/static:** `npm run web:build` EXIT 0 (322.3s, 10 bundles; `.tmp/s13-followup3-web-build.log`); `npm run i18n:check` EXIT 0 (`vi` 100%, locale khác baseline incomplete; `.tmp/s13-followup3-i18n-check.log`); `git diff --check` sạch; 0 `.spec.ts`/inline template/emoji/`#id` CSS; `nginx -t` (`nginx:1.27-alpine`) OK cho cả 2 nginx.conf.
- **Deploy/container:** `docker compose build web` EXIT 0; `docker compose up -d --no-deps web` EXIT 0 (`.tmp/s13-followup3-docker-build.log`); 4/4 container healthy (`openerp-web`, `openerp-backend`, `openerp-postgres-primary`, `openerp-redis`); không reset DB/Redis/volume; backend không đổi; `/healthz` 200; `/api/v1/deployment/context` 200 qua proxy.
- **Header curl thực tế (`http://localhost:8080`, đúng 1 header `Cache-Control`):**

| URL | HTTP | `Cache-Control` |
| :--- | :--- | :--- |
| `/`, `/index.html`, `/settings/apps/inventory/warehouses`, `/apps/inventory`, `/login` | 200 | `no-cache` |
| `/main-MHKFRJJM.js`, `/styles-SY2HTSRP.css`, `/chunk-DeJKb-hH.js` | 200 | `public, max-age=31536000, immutable` |
| `/modules/inventory/main.js`, `/modules/inventory/styles.css`, `/modules/inventory/styles.css?v=3c5e34933c9c6bf3` | 200 | `no-cache` |
| `/modules/workflow/styles.css`, `/modules/form/styles.css`, `/modules/attendance/styles.css` | 200 | `no-cache` |
| `/modules/inventory/i18n/vi.json`, `/modules/inventory/chunk-BPBwX2jw.js` | 200 | `no-cache` |
| `/modules/nonexistent/styles.css` | 404 | `no-cache` (`try_files $uri =404`) |
| `/i18n/vi.json`, `/i18n-inventory/vi.json`, `/favicon.ico`, `/word-calibration/manifest.json` | 200 | `no-cache` |
| `/healthz` | 200 | (không có header, giữ nguyên) |
| `/api/v1/deployment/context` | 200 | `no-transform, no-store` (từ backend qua proxy) |

- **Access log:** path-only `$uri`; request `styles.css?v=<token>` chỉ log `/modules/inventory/styles.css` (không query).
- **md5 served:** 57/57 root JS/CSS == local dist (`main-MHKFRJJM.js` `3653a957222c2cbcd8411092829a0b58`, `styles-SY2HTSRP.css` `6c2c848a577e17b2b7ae8bf1f3ae91b7`, `chunk-DeJKb-hH.js` `1956e8f6abce4a81545d598a1aecef58`); 10/10 `modules/<key>/main.js` == local dist; `index.html` served `ad6a0a417ea1c22babb760686295b10c` (local `f9ecdc65c08b83056783ab1043204e5b`, chỉ khác giá trị meta token). 10 `modules/*/styles.css` served md5 khớp build follow-up 2 (`catalog 77b9b344…`, 3 module `4235401b…`, `form a550f612…`, `workflow 7a7465b6…`, `attendance 268c79c2…`, `document-template 9a2353cb…`, `office-webapp be35d485…`, `inventory 73860ee4…`) và khác local dist do Tailwind scan difference như BUG-787; served token recompute khớp served styles.
- **Browser self-check (fresh context, read-only, không in credential/token):** login tenant admin QA local → `/dashboard`; meta token có; `/apps/inventory` → `/settings/apps/inventory/home`, `/settings/apps/inventory/warehouses`, `/settings/apps/workflow`, `/settings/apps/form`, `/settings/apps/office-webapp` đều 200, mount child=1, 0 module asset >=400, 0 styles request không version, styles links `?v=3c5e34933c9c6bf3`, 0 `console.error`/`pageerror`/failed request (chi tiết `.tmp/s13-followup3-browser-check.json`).
- **Giới hạn / hướng dẫn:** người dùng đã cache `index.html` cũ hoặc `/modules/<key>/styles.css` immutable cũ **hard-refresh 1 lần (Ctrl+Shift+R)** để nhận index mới; sau đó index revalidate mỗi lần tải và styles module versioned tự cập nhật mỗi deploy. **Ngoài scope (báo PM):** `PublicFormPageResource.java` (backend) vẫn hardcode `/modules/form/styles.css` — nay `no-cache` nhưng chưa versioned, cần quyết định nếu muốn sửa backend; cập nhật deployment/developer/user guide về cache policy + hard-refresh (TASK-790/PM).
- **Việc tiếp theo (PM → QA):** tạo `HANDOFF-S13-FOLLOWUP3-QA`; QA retest warm-cache thật (cache cũ → deploy mới → reload; xác nhận hard-refresh 1 lần + các deploy sau tự đúng, header theo bảng trên) và cập nhật `TR-S13-001` 8.6.
