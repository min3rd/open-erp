# BUG-324 — Màn hình plugin báo `PLUGIN_HOST_UNAVAILABLE`: asset runtime trả 414 vì `plugin_token` JWT dài vượt giới hạn initial line của Vert.x

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint theo dõi / sprint nguồn | BUG-324 / Sprint 20 / Sprint 20 |
| Severity / trạng thái | **High** — mọi màn hình plugin trên bản on-prem local không dùng được; QA 1.2 Pass oan vì chỉ test API/inventory, chưa test browser navigation / **Done (QA)** — D4 xác minh trên cài sạch + browser 9/9 plugin; observation `EMPLOYEE_PROFILE_NOT_FOUND` by design ghi tại §4/§7.9 |
| Reporter / owner-agent / reviewer | Người dùng phiên chính báo UI + PM/QA xác minh (`TR-S20-001` 1.2 hậu kiểm) / `sdlc-developer` / QA |
| Cập nhật / baseline / môi trường | 2026-12-08 / nhánh `feature/sprint-20-one-click-onprem` commit `558ac9f1`; stack `openerp-onprem-*` 4/4 healthy; image `openerp-backend-onprem:1.0.0` + `openerp-web-onprem:1.0.0`; Windows 10 + Docker Desktop |
| Input / dependency / write scope | `AC-S20-05`, `AC-S20-06`, `AC-S20-12`; `DES-ARCH-S20-002` plugin runtime/gate; `src/backend/src/main/resources/application.properties`, `deployments/onprem/backend-bundle/src/main/resources/application.properties`, `deployments/onprem/web-bundle/nginx.conf`, `deployments/onprem/proxy/nginx.conf.template`; `PluginRuntimeGatewayResource`, `PluginInProcessGateFilter`, `PluginRuntimeSessionResource`; build bundle/web image |

## 1. Hiện tượng và hệ quả

Sau khi cài local và đăng nhập admin, người dùng mở bất kỳ plugin nào trong menu đều thấy lỗi **`PLUGIN_HOST_UNAVAILABLE`**. Backend vẫn trả inventory 9/9 `ACTIVE`, `GET /api/v1/plugins/ui-manifest` 200 và `POST /api/v1/plugins/session-token` 200, nên không phải thiếu plugin.

Nginx access log của `openerp-onprem-web` ghi nhận **tất cả** request tải plugin runtime đều **414 Request-URI Too Large**:

```text
GET /api/v1/plugins/runtime/<plugin>/main.js?plugin_token=<JWT> 414
```

Áp dụng cho cả 9 plugin: attendance, workflow, employee, office-webapp, org-structure, form, document-template, catalog, in-app-notification.

`plugin_token` là JWT chứa toàn bộ danh sách permission, dài **4.307 ký tự** (quan sát 4.308–4.311 ở các plugin khác); URI đầy đủ dài **4.381 ký tự**, vượt mặc định **4.096** của Vert.x `max-initial-line-length`. Gọi thẳng backend trong container với token thật cũng trả **414**; với token ngắn `abc` trả **200** — xác nhận giới hạn nằm ở Quarkus/Vert.x, không phải nginx phía trước.

`application.properties` hiện chỉ có `quarkus.http.limits.max-body-size=600M` và `quarkus.http.limits.max-header-size=16384`, **chưa set `quarkus.http.limits.max-initial-line-length`**. Vì vậy plugin asset không bao giờ tải được; mọi màn hình plugin đều fail dù API inventory/health vẫn 200.

Ngoài lỗi chức năng, token JWT 4,3 KB nằm trong query string còn bị ghi vào access log nginx, làm lộ token runtime (hiệu lực ngắn 5 phút nhưng vẫn là rủi ro log).

## 2. Tái hiện

1. Stack local đang chạy: `openerp-onprem-{postgres,redis,backend,web}` 4/4 healthy, web `http://localhost:8080`.
2. Đăng nhập `admin@example.com` bằng password file `deployments/onprem/runtime/secrets/bootstrap/admin-password` → 200.
3. `POST /api/v1/plugins/session-token` body `{"plugin_key":"catalog"}` với Bearer admin → 200; `plugin_token` dài **4.307** ký tự.
4. `GET http://localhost:8080/api/v1/plugins/runtime/catalog/main.js?plugin_token=<token>` → **414**; URI dài **4.381**.
5. `docker logs openerp-onprem-web` hoặc access log có các dòng 414 cho `main.js?plugin_token=...` của 9 plugin.
6. Trong container backend, cùng URL token thật → 414; thay token bằng `abc` → 200.
7. UI mở plugin bất kỳ → loader fail, `PLUGIN_HOST_UNAVAILABLE`.

**Bằng chứng tái hiện độc lập (PM, 2026-12-08):**

| Lệnh/bước | Kết quả |
| :--- | :--- |
| Login admin qua web | 200 |
| `POST /api/v1/plugins/session-token` | 200, token length **4307** |
| `GET /plugins/runtime/catalog/main.js?plugin_token=<token>` | **414**, URI length **4381** |
| Body response | rỗng (Vert.x từ chối trước khi vào app) |

## 3. Actual và expected

- **Actual:** mọi asset plugin trả 414; UI hiển thị `PLUGIN_HOST_UNAVAILABLE`; 9/9 plugin không dùng được trên giao diện dù ledger ACTIVE.
- **Expected:** asset plugin trả 200 với token hợp lệ; màn hình plugin render; 9/9 plugin mở được qua UI; token không bị ghi nguyên văn vào access log.

## 4. Retest / evidence

| Lần / baseline / môi trường / lệnh-bước | Actual / expected | Kết quả | Evidence / QA / ngày |
| :--- | :--- | :--- | :--- |
| Lần 1 / `feature/sprint-20-one-click-onprem` `558ac9f1` / stack `openerp-onprem-*` / token 4307 / URI 4381 | Asset 414; UI `PLUGIN_HOST_UNAVAILABLE` / asset 200, UI render | **Open — Confirmed (Fail)** | PM tái hiện 2026-12-08: login 200, session 200, token length 4307, URI length 4381, asset 414; nginx access log 414 cho 9 plugin; direct backend 414 với token thật, 200 với `abc` |
| Lần 2 (QA D4) / `558ac9f1` + working tree D4 / stack cài sạch `openerp-onprem-*` 4/4 healthy / image backend `0f90a2ac…` + web `e6a21274…` / Playwright Chromium 1280×800 + 390×844 | Asset **200** cả 9 plugin (URI 4.374–4.409; token 4.303–4.323), `application/javascript`/`text/css`; UI render 9/9, **0 `PLUGIN_HOST_UNAVAILABLE`**, 0 414, 0 pageerror, 0 console.error ở lần chạy chính thức; mobile overflow 0; log web/backend 0 `plugin_token=`/`eyJ` / asset 200, UI render, log sạch | **Pass — Done (QA)** | QA 2026-12-08: cài sạch `install.mjs --local` exit 0/73 s; API matrix 9/9 asset 200; browser 9/9 render + ảnh `08_testing/evidence/sprint_20_d4/`; mobile 390×844 Pass; xem `TR-S20-001` 1.3 §4C/§6.3/§7.3. Lưu ý: lần chạy clean-install trước khi liên kết hồ sơ nhân viên có 1 console entry `404 EMPLOYEE_PROFILE_NOT_FOUND` (by design, DES-S07, plugin xử lý empty state); lần chạy chính thức sau khi tạo `EMP-QA-D4` liên kết admin có 0 console.error. Không liên quan 414. |

> Không ghi giá trị token vào bug file/log commit. Chỉ ghi độ dài và mã lỗi.

## 5. Yêu cầu sửa

1. **Fix tối thiểu (bắt buộc):**
   - Thêm `quarkus.http.limits.max-initial-line-length=16384` (hoặc `32768`) vào **cả** `src/backend/src/main/resources/application.properties` và `deployments/onprem/backend-bundle/src/main/resources/application.properties`.
   - Thêm `large_client_header_buffers 4 16k;` và `client_header_buffer_size 16k;` vào `deployments/onprem/web-bundle/nginx.conf` và `deployments/onprem/proxy/nginx.conf.template` để chắc chắn proxy không 414.
2. **Redact token khỏi log (bắt buộc):** cấu hình `log_format` của nginx dùng `$uri` thay `$request` (hoặc tắt access log cho `/plugins-runtime/`) để `plugin_token` không bị ghi nguyên văn.
3. **Đánh giá thêm (không chặn fix):** cân nhắc phát token runtime ngắn/opaque thay vì JWT 4,3 KB trong query string; ghi rõ phương án đã chọn. Không hạ bảo mật/không bỏ kiểm tra permission.
4. Rebuild backend bundle + image `openerp-backend-onprem:1.0.0` (guard `check-distribution`), rebuild web image nếu đổi nginx; redeploy stack local; xác minh asset 200.
5. QA retest: browser thật/headless đăng nhập admin, mở **từng plugin** trong menu; asset 200 (không 414), màn hình render, `0 console.error`; tối thiểu 9 plugin; lưu ảnh/evidence. Retest lại LAS-01…LAS-08 liên quan; cập nhật `TR-S20-001` 1.3.

## 6. Bàn giao

Files: `src/backend/src/main/resources/application.properties`, `deployments/onprem/backend-bundle/src/main/resources/application.properties`, `deployments/onprem/web-bundle/nginx.conf`, `deployments/onprem/proxy/nginx.conf.template`, image backend/web, test/evidence. Không commit/push bởi Developer; PM commit sau QA Pass. Không đóng PR #170.

## 7. D4 fix (Developer, 2026-12-08)

### 7.1 Nguyên nhân gốc và hướng sửa

- Vert.x mặc định `maxInitialLineLength = 4096`; URI asset `.../main.js?plugin_token=<JWT>` dài **4.374–4.409** ký tự nên bị từ chối **414** trước khi vào ứng dụng. `quarkus.http.limits.max-header-size=16384` chỉ áp cho header, không áp cho request line.
- Nginx chưa có buffer request line lớn; access log mặc định dùng `$request` nên ghi nguyên query string chứa token. Khi response plugin lớn hơn proxy buffer, nginx còn ghi warning `buffered to a temporary file` kèm nguyên URI vào error log.
- Sửa tối thiểu đúng gốc: nâng initial-line cap cho Core và bundle on-prem; buffer 16 KiB ở web-bundle và proxy template; log access dùng `$uri` (bỏ query và Referer); tắt spill temp file để error log không chèn URI khi tải bundle lớn.

### 7.2 File và giá trị cấu hình

| File | Thay đổi |
| :--- | :--- |
| `src/backend/src/main/resources/application.properties` | Thêm `quarkus.http.limits.max-initial-line-length=16384` cạnh `quarkus.http.limits.max-header-size=16384` (giữ nguyên 16384). |
| `deployments/onprem/backend-bundle/src/main/resources/application.properties` | Như trên; property có trong artifact `quarkus-app/app/openerp-backend-onprem-1.0.0-SNAPSHOT.jar`. |
| `deployments/onprem/web-bundle/nginx.conf` | `client_header_buffer_size 16k;` `large_client_header_buffers 4 16k;`; `log_format openerp_main` dùng `$request_method $uri $server_protocol` (không `$request`, không Referer); `access_log /dev/stdout openerp_main;`; `proxy_max_temp_file_size 0;` trong `/api/` và `/plugins-runtime/`. |
| `deployments/onprem/proxy/nginx.conf.template` | Buffer + `log_format openerp_main` + `access_log /dev/stdout openerp_main;` cho cả server 80/443; `proxy_max_temp_file_size 0;` trong `location /`. |

Không tăng `max-header-size` và không nâng initial line quá 16 KiB để vẫn chặn request line bất thường.

### 7.3 Build và redeploy local

| Bước | Kết quả |
| :--- | :--- |
| `node scripts/onprem/build-backend-bundle.mjs` | **PASS**; `check-plugin-jar: OK (9 JARs)`; `check-distribution: OK sha256=b0bd90627a478757`. |
| `docker build -f deployments/onprem/backend-bundle/Dockerfile -t openerp-backend-onprem:1.0.0 .` | **PASS**; image chạy `sha256:0f90a2ac936f7b5eb2bec917fbff5979c9f5d59b430ce663a97e945c1b491d44`. |
| `npm --prefix src/frontend/web ci` + `npm run web:build` | **PASS**; cảnh báo budget `899.49 kB > 800 kB` có sẵn từ trước, không do D4. Máy build cần junction `src/frontend/node_modules` trỏ `src/frontend/web/node_modules` để shared code resolve `@angular/*` (junction không vào git). |
| `docker build -f deployments/onprem/web-bundle/Dockerfile -t openerp-web-onprem:1.0.0 .` | **PASS**; image cuối `sha256:e6a21274621a2264a89b642a223342f7fc964ebd8a48abcce4497722c2741ac4`. |
| `nginx -t` web-bundle và proxy template (cert self-signed tạm, không deploy) | **PASS** cả hai. |
| `docker compose -p openerp-onprem ... up -d --force-recreate --no-deps backend web` | **PASS**; chỉ backend/web recreate; PostgreSQL/Redis/volume giữ nguyên; 4/4 container healthy. |

### 7.4 Kiểm chứng end-to-end (web `http://localhost:8080`)

| Hạng mục | Trước D4 | Sau D4 |
| :--- | :--- | :--- |
| 9/9 plugin asset `GET /api/v1/plugins/runtime/<key>/main.js?plugin_token=<token>` | **414**, 0 byte | **200**, `application/javascript; charset=utf-8`, 636.095–3.216.788 byte |
| Token length / URI length | 4.303–4.323 / 4.374–4.409 | không đổi (4.303–4.323 / 4.374–4.409) |
| Direct backend, token thật (trong container) | **414** | **200** |
| Direct backend, token `abc` | 200 | 200 (đối chứng) |
| Inventory `/api/v1/plugins/inprocess/inventory` | 200 (đã có) | 200, **9/9 ACTIVE** |
| `/q/health/ready` backend / `/healthz` web | — | **200** / **200** |

9 plugin đều 200: catalog, org-structure, employee, form, workflow, attendance, document-template, in-app-notification, office-webapp.

### 7.5 Log redaction

- `docker logs openerp-onprem-web` sau 9 request asset: `plugin_token=` **0**, `eyJ` **0**, `buffered to a temporary file` **0**; 9 dòng access log chỉ còn path, ví dụ:
  `"GET /api/v1/plugins/runtime/catalog/main.js HTTP/1.1" 200 797423 "node"`.
- `docker logs openerp-onprem-backend`: `plugin_token=` **0**, `eyJ` **0**.
- Nginx vẫn có thể in request line kèm query ở mức `[error]` khi upstream lỗi (giới hạn của nginx); access log và luồng asset bình thường đã sạch. Backlog bên dưới xử lý triệt để bằng cách bỏ token khỏi URL.

### 7.6 Phương án token ngắn/opaque

**Không triển khai trong D4.** Lý do:

1. Fix cấu hình đã xử lý đúng gốc 414, giữ token runtime JWT stateless, ký RS256, scope `(tenant, plugin, type)`, TTL 5 phút; không hạ bảo mật.
2. Token opaque/reference cần Redis session store và sửa đồng thời gateway container, in-process gate, public/kiosk session và loader asset; thêm phụ thuộc stateful trên hot path asset/API, rộng hơn phạm vi hotfix.
3. Asset in-process vốn là mã tĩnh public theo `DES-ARCH-S20-002`; token trong URL asset không thêm lớp auth cho asset, nên giảm kích thước token không xử lý rủi ro chính (log) — rủi ro log đã xử lý bằng redaction.

Đề xuất backlog: item riêng giảm token runtime còn khoảng 1 KB (bỏ permission khỏi JWT và resolve server-side, hoặc opaque session Redis), kèm test 9 plugin + kiosk + container mode. Biên hiện tại 16 KiB ≈ 3,7 lần URI 4,4 KB; cần theo dõi nếu permission set tăng mạnh.

### 7.7 Evidence (local, `logs/` đã gitignore)

- `logs/s20d4/pre-fix-assets.json`, `logs/s20d4/pre-fix-direct-backend.json`
- `logs/s20d4/post-fix-assets.json`, `logs/s20d4/post-fix-assets-final.json`, `logs/s20d4/post-fix-direct-backend.json`
- `logs/s20d4/web-access-final.log`, `logs/s20d4/web-access-redaction-final-sample.txt`, `logs/s20d4/backend-after.log`
- `logs/s20d4/running-nginx-config.txt`, `logs/s20d4/nginx-t-web-bundle.txt`, `logs/s20d4/nginx-t-proxy-template.txt`
- `logs/s20d4/build-backend-bundle.log`, `logs/s20d4/docker-build-backend.log`, `logs/s20d4/web-build-retry.log`, `logs/s20d4/docker-build-web-retry.log`
- `logs/s20d4/health-final.txt`, `logs/s20d4/containers-final.txt`, `logs/s20d4/images-before.txt`, `logs/s20d4/images-built.txt`, `logs/s20d4/running-images.txt`
- `logs/s20d4/backend-test-plugin-lifecycle-freshdb.log`

Test backend liên quan: `PluginLifecycleApiTest` **13/13 PASS** trên PostgreSQL thật với database mới `openerp_dev_d4` (migrate từ đầu, sau đó đã drop). Lần chạy đầu trên `openerp_dev` fail Flyway validation vì DB dev đang có migration `11.0.0–11.0.3` từ nhánh khác, không liên quan thay đổi D4.

### 7.8 Bàn giao QA

- Trạng thái D4 (Developer): **In Review — D4 fixed, QA retest pending** (không đánh Done/Pass).
- QA retest trong browser: đăng nhập admin, mở **từng plugin** trong menu (đủ 9), asset 200, màn hình render, **0 `console.error`**; lưu ảnh nghiệm thu; retest LAS-01…LAS-08; cập nhật `TR-S20-001` 1.3.
- Kiểm lại `docker logs openerp-onprem-web` sau khi browse: không còn `plugin_token=`/JWT.
- TLS proxy: template đã sửa nhưng `deployments/onprem/runtime/proxy/nginx.conf` là file generate từ installer; cần chạy lại installer/upgrade (hoặc render lại) trước khi bật profile `tls`. Hiện proxy không chạy (`OPENERP_TLS_MODE=false`) nên không ảnh hưởng bản local.
- Không commit/push; không đóng PR #170.

### 7.9 QA retest D4 (2026-12-08) — Done (QA)

QA tự dựng lại từ trạng thái sạch, không dùng log Developer làm bằng chứng:

| Hạng mục | Kết quả |
| :--- | :--- |
| Cài sạch | `docker compose … down -v` + xoá runtime; `node scripts/onprem/install.mjs --local --email=admin@example.com --company="Open ERP"` → **exit 0, 73 s**; 4/4 container healthy, `RestartCount=0`; web/backend health 200; first-run 1 BUSINESS + 1 TENANT_ADMIN; login 200; 9/9 plugin ACTIVE |
| Rerun idempotent | Cùng lệnh không `--fresh` → exit 0, 5 s, `SECRETS_UNCHANGED=YES`; login/inventory vẫn Pass |
| Asset matrix (API) | 9/9 `main.js` **200**, content-type `application/javascript`, byte 636.095–3.216.788; URI 4.374–4.409; **0 414** |
| Browser Desktop 1280×800 | Chromium headless qua web thật; login `#auth-login-*`; mở `/apps/<key>` đủ 9 plugin; **9/9 render**, asset + styles 200, không `PLUGIN_HOST_UNAVAILABLE`, 0 pageerror, **0 console.error** ở lần chạy chính thức; 9 ảnh full viewport nhúng `TR-S20-001` 1.3 §7.3 |
| Mobile 390×844 | Login + plugin catalog render; `documentElement.scrollWidth = innerWidth = 390` → overflow 0; 0 console.error/pageerror; 1 ảnh nhúng TR |
| Log redaction | `docker logs openerp-onprem-web`: `plugin_token=` **0**, `eyJ` **0**, `buffered to a temporary file` **0**; access log chỉ path (`"GET /api/v1/plugins/runtime/<key>/main.js HTTP/1.1" 200`); backend log 0 token/JWT; `nginx -T` có buffer 16k + `log_format openerp_main` |
| Bảo mật | 20 secret runtime: 0 occurrence trong `docker inspect`/`.env`/install log/web/backend log; 0 PEM/default trong image; `check-distribution: OK sha256=b0bd90627a478757` |
| Test backend | 7/7 Pass (`AccountTenantIsolationApiTest` 4, `PluginMigrationExecutorTest` 2, `OnpremOptionalPluginInstallTest` 1) trên PostgreSQL 16.16 + Redis 7.2 thật, DB sạch, không H2 |
| Observation | Lần chạy clean-install trước khi liên kết hồ sơ: plugin employee gọi `/api/v1/employee/me` nhận **404 `EMPLOYEE_PROFILE_NOT_FOUND`** (by design DES-S07) → Chromium ghi 1 console network error; plugin vẫn render empty state. QA tạo hồ sơ `EMP-QA-D4` liên kết admin (setup hợp lệ) rồi chạy lại chính thức: 0 console.error, `/me` 200. Đây là quan sát Low ngoài phạm vi BUG-324; đề nghị PM cân nhắc bug riêng nếu muốn loại console noise. |

**Kết luận:** BUG-324 **Done (QA)** — nguyên nhân 414/`PLUGIN_HOST_UNAVAILABLE` đã hết trên cài sạch và browser thật 9/9 plugin; không còn Critical/High. Không commit/push; không đóng PR #170.
