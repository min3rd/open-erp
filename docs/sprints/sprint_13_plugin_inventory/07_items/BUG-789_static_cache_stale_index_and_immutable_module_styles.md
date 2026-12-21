# [BUG-789] Static caching làm trình duyệt dùng lại `index.html` cũ và CSS module đã cache `immutable` — người dùng warm-cache vẫn thấy lỗi cũ sau deploy

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-789 / Bug hạ tầng phân phối static — nginx cache policy + cache-bust module styles / Sprint 13 — follow-up 3 (2026-12-21) |
| Severity / trạng thái | **High** / **Verified — Done** (QA 2026-12-21 — TR-S13-001 8.6 §25: cache headers thật + warm-cache/persistent context + old-cache simulation + regression đều Pass; 0 Critical/High mở trong phạm vi; lịch sử Dev fix 0.2 `Fixed — chờ QA retest`) |
| Reporter / owner-agent | Phản hồi trực tiếp Chủ dự án 2026-12-21 (*"đang test vẫn lỗi nguyên mà, đã thấy sửa gì đâu"*); PM/coordinator tái hiện bằng curl + browser context mới lúc 15:41 SEAST; `sdlc-developer` sửa; `sdlc-qa` retest |
| AC / flow / mức | Bất biến phân phối: người dùng sau deploy phải nhận `index.html` mới qua revalidation, asset có hash được cache immutable đúng cách, asset module không hash không bị cache immutable vô hạn, URL styles đổi khi build mới; **High** (toàn bộ người dùng warm-cache có thể không nhận bất kỳ fix UI nào của follow-up 2 dù server đã build mới) |
| Cập nhật / input version | **2026-12-21 — QA retest Pass (`Verified — Done`, TR-S13-001 8.6 §25)**; trước đó 2026-12-21 / [TR-S13-001 8.5](../08_testing/01_TR-S13-001_inventory_acceptance.md) · [REV-S13-008 1.1](../09_review/08_REV-S13-008_inventory_layout_footer_gate.md) · [HANDOFF-S13-FOLLOWUP3-DEV](./00_HANDOFF-S13-FOLLOWUP3-DEV.md) 0.2 · BUG-789 0.2 (Dev fix — chờ QA retest) |
| depends_on / blocks / parent | depends: `BUG-781..787` (fix follow-up 2 cần đến được browser người dùng); parent: [FEAT-86](./FEAT-86_inventory_feedback_2026_12_19_rework5.md) |

## 1. Hiện tượng & tác động

- Trên môi trường đang chạy (2026-12-21 15:41 SEAST), coordinator xác nhận bundle served **đúng bản mới**: `/index.html` md5 `ba0f7cc0…`, `/modules/inventory/main.js` md5 `e402d8f6…` == local dist; browser context mới thấy rail `840×700` hiện, footer `911×433` trọn, map Esri/Photon, không còn link OSM. Vậy code fix có trên server.
- Tuy nhiên Chủ dự án test trên trình duyệt đã mở từ trước vẫn thấy *"đang test vẫn lỗi nguyên mà, đã thấy sửa gì đâu"*. Nguyên nhân là **static caching** ở nginx + loader:
  1. `deployments/docker/web/nginx.conf`: `location /` (SPA fallback) và `location = /index.html` không có `Cache-Control`; nginx chỉ trả `Last-Modified`/`ETag` → browser heuristic cache `index.html` cũ → tiếp tục nạp `main-*.js`/`styles-*.css`/`chunk-*.js` hash cũ; menu layout `768–1023px`, loader `overflow-auto`, CSS footer… nằm ở core chunk/CSS cũ nên vẫn thấy lỗi cũ dù server đã build mới.
  2. `location /modules/` regex `\.(js|css|…)$` gán `Cache-Control: public, max-age=31536000, immutable` cho URL **không hash**; curl xác nhận `/modules/inventory/styles.css` trả `immutable` 1 năm. Loader `module-web-component-loader.component.ts` nạp `/modules/<key>/styles.css` cố định, không query version; CSS sửa footer/low-height (`plugins/inventory/web/src/styles.css`) và CSS workflow/form/office-webapp (`BUG-787`) **không bao giờ đến người dùng đã từng tải trước đó** trừ khi xóa cache. 10 module đều có `styles.css` không hash; `public-form`/`public-kiosk` cũng hardcode `/modules/{form,attendance}/styles.css`.
  3. Root asset có hash (`main-*.js`, `styles-*.css`, `chunk-*.js`) đang **không** có `Cache-Control` (nên set immutable đúng cách); dữ liệu tĩnh không hash ở root (`i18n/`, `i18n-inventory/`, `word-calibration/`, `favicon.ico`) cũng không có chính sách rõ; `/modules/inventory/i18n/vi.json` heuristic cache.
- QA các vòng trước chỉ test browser context mới (cache trống) nên Pass; người dùng warm cache thấy lỗi cũ. Đây là bug thật về **delivery/static caching**, không phải QA Pass khống; kết quả 8.5/7 bug Verified giữ nguyên.

## 2. Bước tái hiện (2026-12-21, trước fix)

1. Trên browser đã từng tải bản trước follow-up 2 (cache `index.html`/`styles.css` cũ), deploy bundle mới rồi reload bình thường → UI vẫn là bundle cũ.
2. Curl kiểm tra:
   - `GET /` → `200`, chỉ `Last-Modified`/`ETag`, **không** `Cache-Control`.
   - `GET /index.html` → tương tự; `GET /settings/apps/inventory/warehouses` → SPA fallback `index.html`, không `Cache-Control`.
   - `GET /modules/inventory/styles.css` → `Cache-Control: public, max-age=31536000, immutable` (URL không hash).
   - `GET /modules/inventory/main.js` → `Cache-Control: no-cache` (đúng); `GET /modules/inventory/i18n/vi.json` → không `Cache-Control`.
   - `GET /main-RMW7C3Q5.js`, `/styles-SY2HTSRP.css`, `/chunk-DMsNgkRA.js` → không `Cache-Control`.

## 3. Kết quả mong đợi

- `index.html` (mọi SPA fallback `/` và deep link) trả `Cache-Control: no-cache` để browser revalidate qua ETag/Last-Modified mỗi lần tải.
- Root asset có hash (`main-*.js`, `styles-*.css`, `chunk-*.js`, `polyfills-*.js` nếu có) trả `Cache-Control: public, max-age=31536000, immutable`.
- Toàn bộ `/modules/**` (main.js, `styles.css` không hash, i18n json, chunk/html/ảnh…) trả `Cache-Control: no-cache`; bỏ immutable cho asset không hash; giữ `try_files $uri =404`.
- Root file tĩnh không hash (`i18n/`, `i18n-inventory/`, `word-calibration/`, `favicon.ico`) có chính sách rõ ràng (đề xuất `no-cache`).
- Cache-bust cho client đã lỡ cache immutable `/modules/<key>/styles.css`: URL styles mới phải khác URL cũ (ví dụ `styles.css?v=<buildToken>`), token sinh từ build và đổi khi CSS module đổi; loader + public-form/public-kiosk dùng URL versioned; không phá `entryUrl`/manifest/ID/test; `main.js` giữ ổn định với `no-cache`.
- `nginx-tls.conf` proxy giữ nguyên header từ web; smoke/k8s config không ghi đè ngược; deployment/developer guides ghi rõ chính sách cache + hướng dẫn hard-refresh 1 lần sau deploy này.
- QA phải test **persistent/warm-cache context** (không chỉ fresh context): bundle cũ/cache header cũ → deploy mới → reload; ghi nhận thực tế giới hạn `index.html` cũ (cần Ctrl+Shift+R 1 lần cho user đã cache index cũ) và xác nhận các deploy sau tự đúng.

## 4. Ghi chú xử lý

- Không đổi kiến trúc/API/DB/Flyway/backend; chỉ sửa nginx config, build static token, loader/public asset URL và tài liệu/rules/evidence.
- Lưu ý cache-bust: chỉ đổi header nginx không đủ với trình duyệt đã cache `immutable` URL cũ; phải đổi URL styles (query version) để trình duyệt fetch URL mới.
- Không reset/xóa DB/Redis/volume/container; không force-push/rewrite lịch sử; không in token/secret.
- Kết quả/kiểm chứng chi tiết sẽ được Dev ghi tại [HANDOFF-S13-FOLLOWUP3-DEV](./00_HANDOFF-S13-FOLLOWUP3-DEV.md), QA cập nhật một TR canonical `TR-S13-001` 8.5 → **8.6** (giữ lịch sử 8.5/7 bug Verified).

## 5. Triển khai Developer & kiểm chứng (2026-12-21 — Fixed, chờ QA retest)

### 5.1 Thay đổi

| File | Thay đổi |
| :--- | :--- |
| `deployments/docker/web/nginx.conf` | `location /` + `location = /index.html` thêm `Cache-Control: no-cache` (mọi SPA fallback/deep link); regex root asset có hash (`main-*`/`styles-*`/`chunk-*`/`polyfills-*` `.js`/`.mjs`/`.css`) trả `public, max-age=31536000, immutable`; `location ^~ /modules/` trả `no-cache` cho toàn bộ `/modules/**` (bỏ immutable cho `styles.css`/asset không hash), giữ `try_files $uri =404`; `^~` cho `i18n/`, `i18n-inventory/`, `word-calibration/`, `= /favicon.ico` và fallback `location /` đều `no-cache`; giữ nguyên `/healthz`, `/api/` proxy, access log `$uri` path-only. |
| `deployments/k8s/smoke/images/nginx.conf` | Đồng bộ cùng chính sách cache với nginx web container. |
| `scripts/build-web-sme.mjs` | Sau khi build 10 module + merge i18n: hash SHA-256 nội dung `modules/<key>/styles.css` theo thứ tự `MODULES`, lấy 16 hex đầu làm build token deterministic; inject `<meta name="openerp-build-token" content="<token>">` trước `</head>` trong `dist/web/browser/index.html`; validate meta tồn tại sau ghi (fail build nếu thiếu). |
| `src/frontend/shared/module-host/module-build-token.ts` (mới) + `index.ts` | Helper `readModuleBuildToken()` / `versionModuleAssetUrl()` đọc meta token, thêm/replace `?v=<token>` (hoặc `&v=` khi đã có query, giữ query khác + `#hash`, encode token); fallback giữ nguyên URL khi không có meta (dev/`ng serve`/mobile shell). Export qua `module-host/index.ts` (và `@shared`). |
| `src/frontend/shared/module-host/module-web-component-loader/module-web-component-loader.component.ts` | `loadModuleStyles()` dùng `versionModuleAssetUrl(entryUrl(stylesEntry))`; `loadedStyles` key theo URL versioned (token mới → tải lại styles mới); `entryUrl`/`main.js`/manifest/stable ID/custom element giữ nguyên. |
| `src/frontend/web/src/app/features/public-form/public-form-page.component.ts` | `<link data-op-public-form-style>` dùng `versionModuleAssetUrl('/modules/form/styles.css')`; `main.js` URL giữ ổn định; public token vẫn qua property/attribute, không lên URL. |
| `src/frontend/web/src/app/features/public-kiosk/public-kiosk.component.ts` | `<link data-op-public-kiosk-style>` dùng `versionModuleAssetUrl('/modules/attendance/styles.css')`; `main.js` URL giữ ổn định. |
| `deployments/docker/web/nginx-tls.conf`, `deployments/k8s/base/ingress.yaml` | Không đổi: proxy/ingress không có `add_header`/`proxy_hide_header` ghi đè `Cache-Control`; nginx proxy mặc định chuyển nguyên header từ web. |

- Module i18n JSON (`/modules/<key>/i18n/*.json`) không cần query version vì toàn bộ `/modules/**` đã `no-cache` (browser revalidate ETag/Last-Modified mỗi lần tải); chỉ `styles.css` không hash được version bằng build token.

### 5.2 Cơ chế token / cache-bust

- Token = `sha256("catalog\n" + styles.css + "\n" + "org-structure\n" + ... )` (đúng thứ tự `MODULES`), lấy 16 ký tự hex đầu. Nội dung `modules/*/styles.css` đổi ⇒ token đổi ⇒ URL styles đổi.
- Token thực tế: local build `1785d224db13ead8`; served (Docker build context) `3c5e34933c9c6bf3`; meta trong served `index.html` khớp recompute từ 10 `styles.css` served.
- Token local khác served do known build-context difference: Tailwind trên máy dev quét thêm `docs/`/`scripts/qa` (bị `.dockerignore` loại), nên 10 `modules/*/styles.css` local dài hơn served; đây là hiện tượng đã ghi ở BUG-787, không phải lỗi cache-bust. Served token và served CSS nhất quán; root assets + 10 `main.js` served md5 == local dist.

### 5.3 Build / deploy / container

- `npm run web:build` **EXIT 0** (322.3s, 10 module bundles; log `.tmp/s13-followup3-web-build.log`).
- `npm run i18n:check` **EXIT 0** (log `.tmp/s13-followup3-i18n-check.log`; `vi` 100%, các locale khác 97.3–98.2% incomplete như baseline).
- Static check: `git diff --check` sạch; 0 `.spec.ts` mới, 0 inline template mới, 0 emoji, 0 selector `#id` CSS; `nginx -t` (`nginx:1.27-alpine`) **OK** cho cả `nginx.conf` và smoke `nginx.conf`.
- `docker compose build web` **EXIT 0**; `docker compose up -d --no-deps web` **EXIT 0** (log `.tmp/s13-followup3-docker-build.log`); không sửa backend/DB/Redis, không reset/delete volume.
- 4/4 container healthy: `openerp-web` (`:8080`, healthy sau recreate), `openerp-backend` (`:8088`), `openerp-postgres-primary` (`:5432`), `openerp-redis` (`:6379`).
- `/healthz` 200; `/api/v1/deployment/context` 200 qua proxy (`Cache-Control: no-transform, no-store` từ backend, không bị ghi đè).

### 5.4 Header curl thực tế (`http://localhost:8080`, 2026-12-21)

| URL | HTTP | `Cache-Control` (đúng 1 header) |
| :--- | :--- | :--- |
| `/` | 200 | `no-cache` |
| `/index.html` | 200 | `no-cache` |
| `/settings/apps/inventory/warehouses` | 200 | `no-cache` |
| `/apps/inventory` | 200 | `no-cache` |
| `/login` | 200 | `no-cache` |
| `/main-MHKFRJJM.js` | 200 | `public, max-age=31536000, immutable` |
| `/styles-SY2HTSRP.css` | 200 | `public, max-age=31536000, immutable` |
| `/chunk-DeJKb-hH.js` | 200 | `public, max-age=31536000, immutable` |
| `/modules/inventory/main.js` | 200 | `no-cache` |
| `/modules/inventory/styles.css` | 200 | `no-cache` |
| `/modules/inventory/styles.css?v=3c5e34933c9c6bf3` | 200 | `no-cache` |
| `/modules/workflow/styles.css` | 200 | `no-cache` |
| `/modules/form/styles.css` | 200 | `no-cache` |
| `/modules/attendance/styles.css` | 200 | `no-cache` |
| `/modules/inventory/i18n/vi.json` | 200 | `no-cache` |
| `/modules/inventory/chunk-BPBwX2jw.js` | 200 | `no-cache` |
| `/modules/nonexistent/styles.css` | 404 | `no-cache` (`try_files $uri =404`) |
| `/i18n/vi.json` | 200 | `no-cache` |
| `/i18n-inventory/vi.json` | 200 | `no-cache` |
| `/favicon.ico` | 200 | `no-cache` |
| `/word-calibration/manifest.json` | 200 | `no-cache` |
| `/healthz` | 200 | (không có header, giữ nguyên) |
| `/api/v1/deployment/context` | 200 | `no-transform, no-store` (backend qua proxy) |

- Access log container chỉ ghi `$uri` (không query): request `?v=<token>` được log là `GET /modules/inventory/styles.css HTTP/1.1`, không lộ query.

### 5.5 md5 bundle served vs local dist

- Root JS/CSS: 57/57 file served md5 == local dist. `main-MHKFRJJM.js` `3653a957222c2cbcd8411092829a0b58`; `styles-SY2HTSRP.css` `6c2c848a577e17b2b7ae8bf1f3ae91b7`; `chunk-DeJKb-hH.js` `1956e8f6abce4a81545d598a1aecef58`; `index.html` served `ad6a0a417ea1c22babb760686295b10c` / local `f9ecdc65c08b83056783ab1043204e5b` (chỉ khác giá trị meta token; nội dung còn lại giống hệt sau normalize token).
- 10/10 `modules/<key>/main.js` served md5 == local dist.
- 10 `modules/<key>/styles.css` served md5 khớp bản follow-up 2 đã build (CSS nguồn không đổi): `catalog` `77b9b344a3c51220efe11f4febec0d27`, `org-structure`/`employee`/`in-app-notification` `4235401b4030862c38987a96197ffb78`, `form` `a550f6125d46abf28c8e2fee85fad6f3`, `workflow` `7a7465b6aa4be6a85e1872cc99e8f44d`, `attendance` `268c79c26b4a351ae10affe4b30cf5a4`, `document-template` `9a2353cb8f3d3836cab5ae8a2f0d0a11`, `office-webapp` `be35d485182fe379294a17adda879bb2`, `inventory` `73860ee4a1f9e218cf71ce3ae4f3d967`; khác local dist do Tailwind quét thêm `docs/`/`scripts/qa` trên máy dev (known issue BUG-787; served là tập con đủ selector app).
- Served token `3c5e34933c9c6bf3` = recompute SHA-256 từ 10 `styles.css` served (khớp meta served).

### 5.6 Browser self-check (fresh context, read-only) & giới hạn

- Playwright fresh context (Chromium 1440×900), login tenant admin bằng fixture QA local trong `.tmp` (không in credential/token): login thành công → `/dashboard`; meta `openerp-build-token` hiện diện.
- Route đã mở: `/apps/inventory` (redirect `/settings/apps/inventory/home`), `/settings/apps/inventory/warehouses`, `/settings/apps/workflow`, `/settings/apps/form`, `/settings/apps/office-webapp` — tất cả HTTP 200 `no-cache`, mount `#module-screen-host-mount` có 1 child, 0 module asset >=400, 0 request `styles.css` không version, styles link có `?v=3c5e34933c9c6bf3`, 0 `console.error`, 0 `pageerror`, 0 request failed. Một số asset trả `304` là bình thường do `no-cache` revalidate qua ETag.
- **Giới hạn / hướng dẫn:** client đã lỡ cache `index.html` cũ (chưa có `no-cache`) hoặc `/modules/<key>/styles.css` cũ (`immutable`) **cần hard-refresh 1 lần (Ctrl+Shift+R)** để nhận `index.html` mới; sau đó index tự revalidate mỗi lần tải, styles module luôn được nạp qua URL `?v=<token>` mới nên deploy tiếp theo tự cập nhật.
- **Ngoài write scope (báo PM):** `src/backend/.../core/publicapi/PublicFormPageResource.java` HTML bootstrap vẫn hardcode `/modules/form/styles.css` (backend không đổi theo scope; `/modules/**` nay `no-cache` nên revalidate được nhưng chưa có query version); cập nhật deployment/developer/user guide về chính sách cache + hard-refresh thuộc TASK-790/PM.
- Không claim QA Pass; chờ `TASK-789` QA retest warm-cache + cập nhật `TR-S13-001` 8.6.


## 6. QA retest độc lập & kết luận (2026-12-21 — `sdlc-qa`, TR-S13-001 8.6 §25)

- **Trạng thái cuối:** **Verified — Done** (High; 0 Critical/High mở trong phạm vi follow-up 2/3: `BUG-781..787`, `BUG-789` = 8/8 Verified — Done). Không sửa code/nginx/loader; không commit/push; không reset DB/Redis/volume/container.
- **Baseline kiểm chứng:** branch `feat/sprint-13-rework4-inventory`, HEAD `bbd537719d81b50a68de4eb83bb8dd563f85c012` + working tree follow-up 3; 4 container healthy; build token served `3c5e34933c9c6bf3` == meta `openerp-build-token` trong served `index.html` == recompute SHA-256 16 hex từ 10 `modules/*/styles.css` served (local token `1785d224db13ead8` khác do Tailwind scan, `onlyServed=0`); md5 served==local: 57/57 root JS/CSS + 10/10 module `main.js`; `index.html` served `ad6a0a417ea1c22babb760686295b10c` normalized equal after token mask (chi tiết TR 8.6 §25.1/§25.4).
- **Header thật (`http://localhost:8080`, curl -D - + Node raw HTTP, TR §25.3):** `/`, `/index.html`, `/settings/apps/inventory/warehouses`, `/apps/inventory`, `/login` → 200 `Cache-Control: no-cache` đúng 1 header + ETag/Last-Modified; **57/57 root hashed JS/CSS** → 200 `public, max-age=31536000, immutable` đúng 1 header + md5 served==local (0 root hashed nào vào no-cache); **306/306 file `/modules/**`** → 200 `no-cache` đúng 1 header, 0 immutable (gồm `/modules/inventory/main.js`, `/modules/inventory/styles.css` không query, `/modules/inventory/styles.css?v=<token>`, workflow/form/attendance styles, `/modules/inventory/i18n/vi.json`, chunk); `/modules/nonexistent/styles.css` → **404 `no-cache`** không SPA fallback; root static không hash **19/19** `no-cache` (`/i18n/vi.json`, `/i18n-inventory/vi.json`, `/favicon.ico`, `/word-calibration/manifest.json`, `index.html`…); `/healthz` 200; `/api/v1/deployment/context` 200 `no-transform, no-store`. Access log container chỉ ghi path (`/modules/inventory/styles.css`), không query/token.
- **Config:** `nginx -t` OK cho `deployments/docker/web/nginx.conf`, `deployments/k8s/smoke/images/nginx.conf`, `deployments/docker/web/nginx-tls.conf` (cert tạm trong `.tmp`, không commit) và deployed `openerp-web`; `nginx-tls.conf` proxy thuần không override cache header; `k8s/base/ingress.yaml` không annotation cache; smoke cache policy == web (smoke thiếu `/healthz` có sẵn, ngoài phạm vi cache).
- **Warm-cache/persistent context thật (TR §25.5):** Playwright persistent context profile thật `.tmp/s13-followup3-qa/profile-warm`, login UI thật admin fixture (không ghi credential/token) → 4 route warehouses/workflow/form/office-webapp: mọi styles link/request versioned `?v=<token>` (2/2 mỗi route), **0 request `/modules/<key>/styles.css` không version**, 0 module 4xx/5xx, 0 `console.error`/`pageerror`; đóng hẳn browser rồi mở lại cùng profile: document 200 `no-cache`, root hashed **15/15 từ disk cache** immutable, module assets `no-cache` revalidate (reload warehouses **14/14 → 304**), styles versioned giữ đúng token; 0 lỗi.
- **Giới hạn & hard-refresh (đo trung thực, TR §25.6):** controlled simulation (fixture local 127.0.0.1:18089, Chromium persistent, không phải app thật) tái hiện header trước fix: điều hướng bình thường sau deploy vẫn thấy `OLD-INDEX` (0 request tới server; index heuristic cache không `no-cache` + CSS cũ immutable); **hard-refresh 1 lần (Ctrl+Shift+R)** nhận `NEW-INDEX-1` + `styles.css?v=tok1`; deploy kế tiếp tự cập nhật `NEW-INDEX-2` + `?v=tok2` (index `no-cache` + URL styles versioned mới). URL cũ `/modules/inventory/styles.css` khác URL mới `?v=<token>`; không claim client cache cũ tự cập nhật không cần hard-refresh.
- **Regression & quan sát:** fresh context 10/10 check chính Pass + SPA public form `/public/forms/qa-s22-demo/qa-s22-form` styles versioned Pass (rail 840×700, footer 911×433, map Esri 6/6 + Photon 5 không link OSM, office/workflow/form scroll 840×560, context menu `...` giữ mở, drawer tab 0 reload, mobile 390×844 overflow 0/touch<40=0; 0 console.error/pageerror/404/CSP/i18n); **OBS-9** (ngoài scope, không sửa): backend `PublicFormPageResource.java` HTML bootstrap vẫn hardcode `/modules/form/styles.css` không query — `/modules/**` nay `no-cache`, client cũ cần hard-refresh 1 lần (ghi TR §25.10); SPA public kiosk runtime Not Run (thiếu device token; code review dùng `versionModuleAssetUrl`); 0 write, dữ liệu 46/114/39/691 (audit 691 có sẵn 09:08:15Z trước QA 09:13Z).
- **Evidence:** TR-S13-001 8.6 §25, `08_testing/evidence/followup3-2026-12-21/f09-cache/` (headers-curl-raw.txt 290 dòng; headers-check.json/txt; nginx-config-test.txt; warm-cache-network.json; old-cache-simulation.json; 2 ảnh viewer) + `f10-regression/` (11 ảnh UI) — **13 PNG mới**, 13 md5 duy nhất, **cross-dir md5 overlap 0** với 1,767 file/1,686 PNG cũ; 0 ảnh cũ bị sửa; không credential/JWT trong ảnh/log/TR.
- **Kết luận:** toàn bộ tiêu chí §3 của BUG-789 đạt thật trên bundle follow-up 3 → **Verified — Done**; QA không tự ký thay PM/khách hàng; PM gate `TASK-790`/`REV-S13-009` dự kiến.
