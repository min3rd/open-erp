# [HANDOFF-S13-FOLLOWUP3-QA] Work order PM → `sdlc-qa` — Retest static cache headers + warm-cache (`BUG-789`), cập nhật TR canonical 8.5 → 8.6

| Trường | Giá trị |
| :--- | :--- |
| ID / phiên bản / trạng thái | HANDOFF-S13-FOLLOWUP3-QA / 0.1 / **Issued — Ready for `sdlc-qa`** |
| Ngày / owner / người giao | 2026-12-21 / `sdlc-pm` → `sdlc-qa` |
| Input hiện hành | [BUG-789](./BUG-789_static_cache_stale_index_and_immutable_module_styles.md) 0.2 (`Fixed — chờ QA retest`) · [HANDOFF-S13-FOLLOWUP3-DEV](./00_HANDOFF-S13-FOLLOWUP3-DEV.md) 0.2 (`Delivered`) · [TR-S13-001 8.5](../08_testing/01_TR-S13-001_inventory_acceptance.md) · [REV-S13-008 1.1](../09_review/08_REV-S13-008_inventory_layout_footer_gate.md) · [TASK-789](./TASK-789_qa_retest_static_cache_warm_cache_followup3.md) 0.1 |
| Baseline / môi trường | Nhánh `feat/sprint-13-rework4-inventory`, HEAD `bbd537719d81b50a68de4eb83bb8dd563f85c012` + working tree follow-up 3 (Dev đã sửa nginx/build/loader/public + đã rebuild `openerp-web` lúc 16:06–16:07 SEAST; backend không đổi); 4 container healthy (`openerp-web` :8080, `openerp-backend` :8088, `openerp-postgres-primary` :5432, `openerp-redis` :6379); served `index.html` có `<meta name="openerp-build-token" content="3c5e34933c9c6bf3">`, root `main-MHKFRJJM.js`, `styles-SY2HTSRP.css`, module bundles mới; working tree có code/docs uncommitted (không commit/push) |
| depends_on / blocks | depends: Dev handoff follow-up 3 · blocks: PM gate `REV-S13-009` + commit/push/PR #176; giữ nguyên kết quả 8.5/7 bug `BUG-781..787` Verified — Done |

## 1. Mục tiêu & phạm vi

QA retest **độc lập** cho `BUG-789` High (static caching: index no-cache, root hashed immutable, `/modules/**` no-cache, cache-bust styles versioned) và cập nhật **một TR canonical duy nhất** `TR-S13-001` 8.5 → **8.6**. Không chỉ test fresh context: bắt buộc kiểm **warm-cache/persistent context** và ghi trung thực giới hạn `index.html` cũ cần hard-refresh 1 lần.

**Không sửa code/config/nginx/loader; không commit/push; không reset/xóa DB/Redis/volume/container; không in token/password/credential vào ảnh/TR/log; không tái sử dụng/sửa ảnh cũ; không tạo TR thứ hai.**

## 2. Việc QA phải làm

### 2.1. Header thật (curl + browser Network) — ghi giá trị thật

- Kiểm ít nhất các URL sau trên `http://localhost:8080` (ghi status + đúng 1 header `Cache-Control` + ETag/Last-Modified):
  - `/`, `/index.html`, `/settings/apps/inventory/warehouses`, `/apps/inventory`, `/login` → `Cache-Control: no-cache`.
  - Root asset có hash thực tế sau build (`/main-MHKFRJJM.js`, `/styles-SY2HTSRP.css`, `/chunk-DeJKb-hH.js` và kiểm tất cả root `*.js`/`*.css` hiện có) → `public, max-age=31536000, immutable`; xác nhận không có file root hashed nào rơi vào no-cache và không có file root không hash nào bị immutable.
  - `/modules/inventory/main.js`, `/modules/inventory/styles.css` (không query), `/modules/inventory/styles.css?v=<token>`, `/modules/workflow/styles.css`, `/modules/form/styles.css`, `/modules/attendance/styles.css`, `/modules/inventory/i18n/vi.json`, một `/modules/inventory/chunk-*.js` → `no-cache`; `/modules/nonexistent/styles.css` → 404 (không SPA fallback).
  - `/i18n/vi.json`, `/i18n-inventory/vi.json`, `/favicon.ico`, `/word-calibration/manifest.json` → `no-cache` (theo chính sách đã chốt); `/healthz` 200; `/api/v1/deployment/context` 200 qua proxy.
  - Kiểm `curl` với query `?v=<token>` và xác nhận access log container chỉ ghi path không query (không in token).
- Xác nhận `index.html` served chứa meta `openerp-build-token`; token served khớp recompute SHA-256 16 hex từ 10 `modules/*/styles.css` served (ghi rõ nếu khác local dist do Tailwind scan). Kiểm md5 served == local dist cho root JS/CSS + 10 `main.js`; ghi nhận styles served khớp bản follow-up 2/known Tailwind diff.
- Kiểm `deployments/docker/web/nginx-tls.conf` (proxy giữ header, không override), `deployments/k8s/smoke/images/nginx.conf` đồng bộ, `k8s/base/ingress.yaml` không override; ghi rõ kiểm bằng config/nginx -t hay runtime (không cần dựng TLS cluster nếu không có).

### 2.2. Warm-cache / persistent context (bắt buộc)

- Dùng **Playwright persistent context** (profile thật trong `.tmp`, không chỉ browser.newContext() cache trống) trên `http://localhost:8080`:
  - Đăng nhập bằng fixture QA local hiện hành (nguồn trong `TR-S13-001` §0/§17 / `.tmp`, **không in credential/token vào TR/ảnh/log**); tải `/settings/apps/inventory/warehouses` và các module chính; ghi nhận resource URL styles có `?v=<token>`, **0 request `/modules/<key>/styles.css` không có query**, 0 asset module 4xx/5xx, 0 `console.error`/`pageerror`.
  - Đóng browser, mở lại **cùng profile** (warm cache), reload/navigate bình thường; ghi nhận request/response cho document `/`/deep link có revalidation (`200`/`304`, header `no-cache`), asset root hashed lấy từ cache/immutable, module assets no-cache revalidate; styles versioned vẫn đúng `?v=<token>`.
  - Mô phỏng có kiểm soát trường hợp client đã cache cũ: kiểm tra URL styles cũ `/modules/inventory/styles.css` (không query) khác URL mới `?v=...`; nếu có thể dùng fixture/local simulation hoặc saved `.tmp` old files thì ghi rõ phương pháp; **không claim Pass khống**. Ghi rõ đo thực tế:
    - Với client đã cache `index.html` cũ (chưa có `no-cache`) hoặc đã cache immutable `/modules/<key>/styles.css` cũ: cần **hard-refresh 1 lần (Ctrl+Shift+R)** để nhận index + styles mới; sau đó index tự revalidate và styles versioned tự cập nhật mỗi deploy.
    - Nếu đo được hành vi khác (ví dụ index cũ tự lấy mới hay không) thì ghi đúng thực tế.
- Ghi bằng chứng vào `evidence/followup3-2026-12-21/` (headers/curl JSON/txt + ảnh mới; không chứa token/password), có thể tạo thư mục con `f09-cache/` nếu phù hợp; **không tái sử dụng ảnh cũ**, đối chiếu md5 với toàn bộ evidence ngoài thư mục mới (kỳ vọng 0 trùng) và ghi số liệu.
- Chụp **ảnh mới** trạng thái sau deploy (full viewport, không lỗi/token): tối thiểu các trạng thái đại diện hồi quy follow-up 2 — rail `840×700`, footer `911×433`, map Esri/Photon (nếu tải được), module scroll (office/workflow/form) và một màn inventory desktop/mobile; ảnh phải thể hiện bản mới trên bundle mới; chụp thêm DevTools/Network/headers nếu khả thi. Số lượng QA quyết định nhưng ≥ 6 ảnh mới và nhúng đủ vào TR 8.6.

### 2.3. Hồi quy chức năng & giới hạn

- Fresh context: login thật; `/apps/inventory` → `/settings/apps/inventory/home`, `/settings/apps/inventory/warehouses`, workflow/form/office-webapp; kiểm rail 840×700, footer 911×433/390×844, map Esri/Photon không link OSM, drawer/tab không reload list, context menu `...`, scroll module (BUG-787) không hồi quy; 0 `console.error`/`pageerror`, 0 module asset 404/CSP/i18n.
- Kiểm public form/kiosk nếu truy cập được trong phạm vi local: route SPA `/public/forms/...`, `/public/kiosk/...` dùng styles versioned; lưu ý Dev báo `PublicFormPageResource.java` (backend, ngoài scope đợt này) vẫn hardcode `/modules/form/styles.css` trong HTML bootstrap — QA ghi quan sát/limitation vào TR 8.6 (không sửa backend; xác nhận `/modules/**` nay `no-cache`, cần hard-refresh 1 lần cho client cũ). Nếu phát hiện lỗi High mới thì ghi rõ, không che.
- Giữ nguyên kết luận 8.5/7 bug `BUG-781..787` Verified — Done; `BUG-789` chỉ `Verified — Done` nếu toàn bộ tiêu chí cache/warm-cache Pass thật.

### 2.4. Cập nhật tài liệu thuộc QA

- [TR-S13-001](../08_testing/01_TR-S13-001_inventory_acceptance.md) 8.5 → **8.6** tại chỗ: giữ lịch sử 1.0–8.5 + §1–§24; thêm mục mới (ví dụ §25) ghi rõ baseline mới, token, header table, warm-cache, hồi quy, evidence, limitations; cập nhật title/metadata/đầu TR nêu **"Ảnh nghiệm thu mới nhất đợt follow-up 3 ngày 2026-12-21: §25 — `evidence/followup3-2026-12-21/` (N ảnh mới)"**, đồng thời giữ lịch sử 8.5; thêm dòng lịch sử version 8.6; cập nhật index ảnh/evidence; giữ đúng bảng markdown.
- [TP-S13-001](../08_testing/01_TP-S13-001_inventory_test_plan.md) tăng version nếu thêm test case cache (ví dụ 5.5).
- [BUG-789](./BUG-789_static_cache_stale_index_and_immutable_module_styles.md) cập nhật trạng thái/kết quả QA (`Verified — Done` nếu Pass thật; nếu còn lỗi thì giữ thực tế); [TASK-789](./TASK-789_qa_retest_static_cache_warm_cache_followup3.md) cập nhật `Done — Verified` nếu hoàn tất.
- Bổ sung rule `.agents/rules/agent_qa.md` §2.6 một checklist item: khi thay đổi shared layout/module host/CSS toàn cục/theme/static cache/deploy web phải kiểm cache headers thật (`index.html`/SPA no-cache; root hashed immutable; `/modules/**` + root non-hash no-cache), URL styles versioned và test warm-cache/persistent context (không chỉ fresh context), ghi rõ giới hạn hard-refresh 1 lần cho client đã cache cũ.
- Chạy `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory docs/06_user_guides/sprint_13_inventory_user_guide.md`; ghi kết quả 0 lỗi (hoặc báo PM nếu lỗi do PM docs).
- Không sửa reading guide/project logs/guides/REV (PM làm sau QA); không sửa code/config.

## 3. Output bàn giao

- TR 8.6 + evidence mới `followup3-2026-12-21/` (ảnh/headers, không token), BUG-789, TASK-789, TP (nếu tăng), rule `agent_qa.md` cache checklist; ghi rõ: số ảnh mới + md5 cross-dir, header thực tế từng URL, kết quả warm-cache/persistent context + giới hạn hard-refresh, bundle md5/token, regression, 0 console error, check-docs result.
- Báo PM ngắn gọn: verdict QA 8.6 (Pass/Fail/Blocked đúng thực tế), bug mới nếu có, limitation, file đã sửa, evidence path, check-docs; không commit/push.
