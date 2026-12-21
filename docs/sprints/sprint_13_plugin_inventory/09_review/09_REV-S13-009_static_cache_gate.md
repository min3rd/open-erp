# [REV-S13-009] Review & Gate follow-up 3 — Sprint 13 `inventory` (static caching/cache-bust: `BUG-789`, TR 8.6, warm-cache)

| Trường | Giá trị |
| :--- | :--- |
| ID / scope / trạng thái / phiên bản | REV-S13-009 / Sprint 13 — follow-up 3 (2026-12-21) / **PASS phạm vi follow-up 3 (Owner-directed; khách hàng/reviewer độc lập Pending; OBS-9/Not Run ghi rõ)** / **1.0** |
| Ngày / owner / người quyết định | 2026-12-21 / `sdlc-pm` / **Owner-directed** theo phản hồi trực tiếp Chủ dự án (*"đang test vẫn lỗi nguyên mà, đã thấy sửa gì đâu"*) + chỉ thị coordinator 15:41 SEAST; PM không ký thay khách hàng/reviewer độc lập |
| Input hiện hành | [TR-S13-001](../08_testing/01_TR-S13-001_inventory_acceptance.md) **8.6** (§25) · [TP-S13-001](../08_testing/01_TP-S13-001_inventory_test_plan.md) **5.5** · [BUG-789](../07_items/BUG-789_static_cache_stale_index_and_immutable_module_styles.md) **Verified — Done** · [TASK-789](../07_items/TASK-789_qa_retest_static_cache_warm_cache_followup3.md) **Done — Verified** · [HANDOFF-S13-FOLLOWUP3-DEV](../07_items/00_HANDOFF-S13-FOLLOWUP3-DEV.md) 0.2 · [HANDOFF-S13-FOLLOWUP3-QA](../07_items/00_HANDOFF-S13-FOLLOWUP3-QA.md) 0.1 · [TASK-790](../07_items/TASK-790_pm_followup3_gate_docs_commit_pr.md) · [READ-S13-001](../00_READING_GUIDE.md) |
| Lịch sử trước đó | `REV-S13-008` 1.1 follow-up 2 giữ nguyên; `BUG-781..787` 7/7 Verified — Done giữ nguyên; `BUG-788` Medium backlog; `BUG-789` mới |
| Baseline | Nhánh `feat/sprint-13-rework4-inventory`, HEAD `bbd537719d81b50a68de4eb83bb8dd563f85c012` + working tree follow-up 3 (nginx web/smoke, build token, loader/public styles versioned, docs/rules; chưa commit khi review); 4 container healthy (`openerp-web` :8080, `openerp-backend` :8088, `openerp-postgres-primary` :5432, `openerp-redis` :6379); bundle follow-up 3 served==local: `index.html` `ad6a0a417ea1c22babb760686295b10c` (normalized token; local `f9ecdc65…`), root `main-MHKFRJJM.js` `3653a957222c2cbcd8411092829a0b58`, `styles-SY2HTSRP.css` `6c2c848a577e17b2b7ae8bf1f3ae91b7`, 57/57 root JS/CSS + 10/10 module `main.js` served==local; build token served `3c5e34933c9c6bf3` == meta == recompute từ 10 `styles.css` served; backend không đổi; không reset/xóa DB/Redis/volume/container |

## 1. Nguồn yêu cầu & phân loại PM

- **Nguồn:** phản hồi trực tiếp Chủ dự án 2026-12-21: *"đang test vẫn lỗi nguyên mà, đã thấy sửa gì đâu"* + coordinator xác nhận bundle served đúng bản mới trong browser context mới nhưng phát hiện static caching làm client warm-cache dùng lại `index.html` cũ/immutable `styles.css` cũ.
- **Phân loại:** bug hạ tầng phân phối static trong scope đã duyệt (không đổi scope/AC/kiến trúc/API/DB; không phải QA Pass khống — QA trước dùng context mới cache trống).
- **ID đã cấp:** `BUG-789` (High — static cache index + immutable module styles + thiếu cache-bust), `TASK-789` QA retest TR 8.6, `TASK-790` PM gate/docs/commit/PR; handoff `FOLLOWUP3-DEV/QA`; `REV-S13-009`; giữ `BUG-788` Medium backlog, `BUG-780` Reserved.

## 2. Rà soát code/config & rules

| Hạng mục | File / nguồn | Kết quả đối soát PM |
| :--- | :--- | :--- |
| Nginx cache policy | `deployments/docker/web/nginx.conf` + `deployments/k8s/smoke/images/nginx.conf` | `index.html` + `location /` SPA fallback `no-cache`; root hashed regex `public, max-age=31536000, immutable`; `^~ /modules/` `no-cache` (bỏ immutable styles.css); `^~ /i18n/`, `/i18n-inventory/`, `/word-calibration/`, `= /favicon.ico` `no-cache`; giữ `try_files $uri =404`, `/healthz`, `/api/` proxy, access log path-only |
| TLS/k8s config khác | `deployments/docker/web/nginx-tls.conf`, `deployments/k8s/base/ingress.yaml`, smoke | TLS proxy/web giữ nguyên header; ingress không override cache; smoke policy đồng bộ web (smoke thiếu `/healthz` có sẵn — ghi rõ) |
| Build token & cache-bust | `scripts/build-web-sme.mjs`, `src/frontend/shared/module-host/module-build-token.ts` (mới), `module-host/index.ts`, `module-web-component-loader.component.ts`, `public-form-page.component.ts`, `public-kiosk.component.ts` | Token SHA-256 16 hex từ 10 `modules/*/styles.css`; inject meta `openerp-build-token` vào `index.html` + validate; helper `versionModuleAssetUrl()` thêm `?v=<token>`; loader `loadedStyles` key versioned; public form/kiosk styles versioned; `main.js`/`entryUrl`/manifest giữ ổn định, không đổi ID/custom element |
| Rules | `.agents/rules/agent_developer.md` (PM bổ sung invariant Phân Phối Static & Cache-Bust `BUG-789`), `.agents/rules/agent_qa.md` §2.6 (QA bổ sung checklist cache headers/versioned URL/warm-cache + hard-refresh) | Đồng bộ; QA/Dev phải verify cache headers + warm-cache/persistent context khi đổi shared layout/module host/CSS/static cache/deploy web |
| Guides | [deployment guide](../../../07_deployment_guides/inventory_deployment_guide.md) **0.7** §9 · [developer guide](../../../08_developer_guides/inventory_developer_guide.md) **0.7** §8.7 · [user guide](../../../06_user_guides/sprint_13_inventory_user_guide.md) **3.3** §5 | Chính sách cache/nginx/build token/hard-refresh 1 lần/OBS-9; user guide nêu rõ cần Ctrl+Shift+R 1 lần cho client cũ |
| TR / TP canonical | [TR-S13-001](../08_testing/01_TR-S13-001_inventory_acceptance.md) **8.6** §25 · [TP-S13-001](../08_testing/01_TP-S13-001_inventory_test_plan.md) **5.5** | Một TR canonical; giữ lịch sử 1.0–8.5/§1–§24; §25 cache/warm-cache/regression/evidence; đầu TR nêu ảnh mới nhất follow-up 3 13 ảnh `followup3-2026-12-21/`; giữ 8.5 history |
| Trạng thái item | `BUG-789`, `BUG-781..787`, `TASK-789`, `TASK-790` | `BUG-789` Verified — Done; `BUG-781..787` 7/7 Verified — Done (8/8 trong phạm vi follow-up 3); `BUG-788` Medium backlog; `TASK-789` Done — Verified; `TASK-790` In Progress → Done sau delivery |

## 3. Kết quả kiểm chứng thực tế (QA 8.6)

- **Header curl thật (23 URL + bulk):** `/`, `/index.html`, `/settings/apps/inventory/warehouses`, `/apps/inventory`, `/login` 200 `no-cache` đúng 1 header; **57/57** root hashed JS/CSS `public, max-age=31536000, immutable` (md5 served==local); **306/306** `/modules/**` `no-cache` (0 immutable; gồm main.js, styles.css không query, styles.css?v=token, workflow/form/attendance styles, i18n JSON, chunk); `/modules/nonexistent/styles.css` 404 `no-cache` không SPA fallback; **19/19** root non-hash `no-cache`; `/healthz` 200; `/api/v1/deployment/context` 200 `no-transform, no-store`; access log path-only (không query/token); `nginx -t` OK ×4; TLS/ingress không override; smoke policy == web.
- **Build token:** served `3c5e34933c9c6bf3` == `<meta name="openerp-build-token">` == recompute SHA-256 16 hex từ 10 `styles.css` served; local token `1785d224db13ead8` khác do Tailwind scan (`onlyServed=0`, `onlyLocal=35–36`) — known difference BUG-787, không lỗi; index served==local sau normalize token; root 57/57 + module main 10/10 served md5==local.
- **Warm-cache/persistent context thật:** profile Chromium thật; login UI thật; 4 route (warehouses/workflow/form/office-webapp) styles links + requests `?v=<token>` 2/2 mỗi route, **0 request styles không version**, 0 module lỗi, 0 console/pageerror; đóng/mở lại cùng profile: document 200 `no-cache`, root hashed 15/15 disk cache (`immutable`), module assets revalidate 14/14→304, styles versioned giữ token.
- **Old-cache simulation có kiểm soát:** fixture local + persistent Chromium tái hiện header cũ; điều hướng bình thường sau deploy vẫn `OLD-INDEX` (0 request) → **hard-refresh 1 lần (Ctrl+Shift+R)** nhận `NEW-INDEX-1` + `?v=tok1`; deploy kế tiếp tự cập nhật `NEW-INDEX-2` + `?v=tok2`. Ghi rõ không phải deployment thật trước fix; chưa chạy Firefox/Safari/Edge.
- **Regression fresh context:** 10/10 check chính Pass + SPA public form Pass: login→dashboard; `/apps/inventory`→home; 4 module mount 1/styles versioned/0 unversioned; rail 840×700; footer 911×433; map Esri 6/6 + Photon 5/0 link OSM; office/workflow/form scroll 840×560; context menu `...`; drawer tab 0 reload; mobile 390×844 overflow 0, touch <40 = 0; 0 app console.error/pageerror/404; 0 write; dữ liệu QA đọc-only (kho 46, SKU 114, lots 39, audit 691 có sẵn trước QA — 0 non-GET).
- **Evidence:** `08_testing/evidence/followup3-2026-12-21/` **21 file** = **13 PNG** (11 ảnh UI full-viewport + 2 viewer JSON curl/CDP thật, token masked) + 8 JSON/TXT headers/warm/old-cache/regression/resupp-scroll/nginx; 13 md5 duy nhất; **cross-dir md5 overlap = 0** với 1,767 file ngoài thư mục (1,686 PNG); 0 ảnh cũ bị sửa; 0 non-PNG/corrupt.
- **Quan sát/giới hạn:** OBS-9 `PublicFormPageResource.java` backend bootstrap HTML hardcode `/modules/form/styles.css` không query + `/modules/form/main.js` (backend không đổi đợt này; `/modules/**` nay `no-cache`; client cũ cần hard-refresh 1 lần; SPA public form đã versioned/Pass); public kiosk runtime Not Run (thiếu device token); platform `/platform/*` Not Run (không có credential platform admin); backend/i18n/static không chạy lại (giữ kết quả 8.3: inventory 49 tests PG/Redis thật); OBS-8 pre-existing không retest; TLS/ingress config review + `nginx -t`, không dựng TLS cluster.

## 4. Đối soát gate follow-up 3

| Yêu cầu / điều kiện | Thực tế (nguồn kiểm chứng) | Kết luận |
| :--- | :--- | :--- |
| `index.html` + mọi SPA fallback/deep link `no-cache` | QA 8.6 §25.3: `/`, `/index.html`, deep link, `/apps/inventory`, `/login` 200 `no-cache` đúng 1 header | **Đạt** |
| Root asset có hash `immutable` | 57/57 root hashed `public, max-age=31536000, immutable`, md5 served==local | **Đạt** |
| `/modules/**` + root non-hash `no-cache`; bỏ immutable styles.css | 306/306 `/modules/**` no-cache (0 immutable) + 19/19 root non-hash no-cache; 404 module không SPA fallback | **Đạt** |
| Cache-bust styles cho client cache cũ | Token build + meta; loader/public form/kiosk dùng `?v=<token>`; warm-cache 0 unversioned request; old-cache sim hard-refresh 1 lần → deploy sau tự cập nhật | **Đạt** (minh bạch giới hạn hard-refresh 1 lần cho client cache cũ) |
| Không phá `entryUrl`/manifest/ID/test, không đổi API/DB/backend | `main.js` giữ URL; 10/10 module main md5; stable ID/test regression Pass; backend không đổi; 0 write | **Đạt** |
| Guides/ADR/CONF/rules/logs đồng bộ | deployment 0.7, developer 0.7, user guide 3.3, `agent_developer.md` + `agent_qa.md` §2.6; reading guide/work log/changelog/task board cập nhật ở delivery | **Đạt** |
| 0 Critical/High mở | `BUG-789` Verified — Done; `BUG-781..787` giữ 7/7 Verified — Done (8/8); `BUG-788` Medium backlog có owner/đích | **Đạt** |
| Không Pass khống cache; check-docs 0 lỗi; secret scan 0 | QA 8.6 check-docs EXIT 0 262/5060/897/211; PM chạy lại cuối; 0 secret mới; build token public không phải credential; ảnh không token/password | **Đạt** |
| Ký nghiệm thu khách hàng/reviewer độc lập | **Pending** — PM không tự ký thay | **Pending** |

**Trạng thái item sau follow-up 3:** `BUG-789` **Verified — Done**; `BUG-781..787` **Verified — Done (7/7)**; `BUG-788` **To Do — backlog Medium**; `TASK-789` **Done — Verified**; `TASK-790` **Done — Verified (Self-reviewed)** sau delivery; `REV-S13-009` 1.0 → 1.1 sau delivery.

## 5. Quyết định gate & Pending

- **Quyết định:** **PASS phạm vi follow-up 3 (Owner-directed)** — static cache policy + cache-bust styles + warm-cache verification đạt thật; `BUG-789` Verified — Done; 0 Critical/High mở; không đổi verdict Rework 5/follow-up 2; không đóng/mở lại Sprint; không thay thế nghiệm thu khách hàng/reviewer độc lập (**Pending**).
- **Pending/việc tiếp:**
  - OBS-9 backend `PublicFormPageResource.java` hardcode `/modules/form/styles.css` không query — theo dõi vòng sau nếu cần (client mới `no-cache`; client cũ hard-refresh 1 lần).
  - Public kiosk runtime Not Run (thiếu device token); Platform screens Not Run (thiếu credential platform-admin); old-cache simulation fixture local (chưa Firefox/Safari/Edge); TLS/ingress config only.
  - `BUG-788` Medium backlog (inventory-policy wheel chaining); OBS-8 giữ nguyên.
  - Delivery commit/push/PR #176 gộp với follow-up 4 (`BUG-790..793`) theo chỉ thị coordinator (ghi §6 + bản 1.1).

## 6. Kiểm chứng cuối & delivery record

- **Check-docs (QA 8.6):** `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory docs/06_user_guides/sprint_13_inventory_user_guide.md` → **EXIT 0**, `markdownFiles=262`, `checkedLinks=5060`, `checkedItems=897`, `checkedDocumentIds=211`, `errors=[]`. PM chạy lại sau toàn bộ cập nhật follow-up 3/4/5 ghi kết quả cuối ở bản 1.1.
- **Secret scan:** 0 JWT/refresh/access token/mật khẩu DB/credential mới trong diff/evidence/log; build token public; ảnh chỉ email fixture topbar; `.tmp` không commit.
- **Commit/push/PR #176:** gộp chung đợt delivery follow-up 3 + follow-up 4 (và các đợt tiếp nếu có) theo chỉ thị coordinator 2026-12-21; kết quả thật ghi bản 1.1 sau commit/push/PR (SHA, push EXIT 0, PR head/title/body, remote/API đối chiếu).
- **Ghi chú:** không reset/xóa DB/Redis/volume/container; không force-push/rewrite lịch sử; không in token/secret; evidence cũ không sửa; dữ liệu QA đọc-only.

## 7. Lịch sử phiên bản

| Phiên bản | Ngày | Owner | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-21 | `sdlc-pm` | Lập gate follow-up 3 theo phản hồi Chủ dự án "đang test vẫn lỗi nguyên": `BUG-789` static cache nginx + build token cache-bust styles versioned; QA TR 8.6 §25 header 57/57 root hashed immutable/306/306 `/modules/**` no-cache/19/19 root non-hash no-cache + warm-cache/persistent context + old-cache sim + regression; 13 ảnh mới cross-dir 0; `BUG-789` Verified — Done, 8/8 bug Verified; guides 0.7/0.7/3.3; rules agent_developer + agent_qa §2.6; OBS-9/Not Run ghi rõ; khách hàng/reviewer Pending | **PASS phạm vi follow-up 3 (Owner-directed; khách hàng/reviewer Pending)** |
| 1.1 | 2026-12-21 | `sdlc-pm` | (cập nhật sau commit/push/PR #176 gộp follow-up 3+4: SHA, push, PR head/title/body, check-docs/secret scan cuối) | **PASS phạm vi follow-up 3** |
