# [BUG-708] `npm run sme:up` không build được web image: 482 lỗi `Could not resolve "@angular/core"`/`TS2307` do `src/frontend/shared` không resolve được `node_modules` trong Docker build

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-708 / Bug / Sprint 22 — `sprint_22_modular_monolith` |
| Severity / trạng thái | **High** / **Verified/Done** — QA retest TR-S22-001 1.3 (2026-12-18): `npm run sme:up` thật exit 0; bước build web image exit 0, image `openerp/openerp-web:sme-local` được container `openerp-web` dùng và phục vụ `/`, `/healthz`, 10 module bundle, i18n 5006 key |
| Reporter / owner đề xuất | `sdlc-qa` (TR-S22-001 1.2, Phase A chạy thật `npm run sme:up` trên môi trường sạch) / `sdlc-developer` — Build/deploy (`deployments/docker/Dockerfile.web`, `.dockerignore`, `scripts/build-web-sme.mjs`) |
| AC / dependency | AC-S22-07 (hạ tầng SME 1 lệnh, 4 container healthy), AC-S22-05 (một web app tích hợp 10 module UI same-origin); [CONF-S22-001](../04_confirmation/01_CONF-S22-001_sprint_22_scope_and_ac.md); [TR-S22-001](../08_testing/02_TR-S22-001_modular_monolith_acceptance.md) 1.2 §12; [BUG-707](BUG-707_sme_first_run_bootstrap_env_missing.md) |
| Component / write scope đề xuất | `deployments/docker/Dockerfile.web`, `.dockerignore`, `scripts/build-web-sme.mjs` (và/hoặc cấu trúc dependency của `src/frontend/shared`); QA chỉ đọc, không sửa code/config |
| Baseline | Branch `feat/sprint-13-plugin-inventory`, HEAD `453e9017` + working tree Sprint 13 + Sprint 22 W1–W10 + fix round 1/2 (uncommitted; QA không commit/push) |
| Môi trường | Windows 10 Pro, Git Bash, Node v24.15.0, Docker Desktop (Engine 29.6.2); `.env` + JWT key pair sinh tự động bởi `scripts/sme/up.mjs`; chạy `npm run sme:up` từ repo sạch (không sửa file nào) |

## 1. Hiện tượng và bằng chứng

Chạy thật `npm run sme:up` (tương đương `node scripts/sme/up.mjs`, không truyền `--no-build`) trên repo sạch:

1. `scripts/sme/up.mjs` sinh cặp JWT key local dưới `deployments/docker/secrets/jwt/`, sinh `.env` mới với secret random (giá trị không in ra log — đạt phần BUG-707), rồi chạy `docker compose up -d --build`.
2. Image backend build thành công; image web (`deployments/docker/Dockerfile.web`) **fail tại bước `RUN node scripts/build-web-sme.mjs` (Dockerfile.web:28)** với **482 lỗi** Angular/bundler, bắt đầu bằng:
   - `✘ [ERROR] Could not resolve "@angular/core"` và `TS2307: Cannot find module '@angular/core' or its corresponding type declarations` tại các component trong `src/frontend/shared/**` (ví dụ `shared/components/...`),
   - `Could not resolve "@angular/common"`, `TS2354: This syntax requires an imported helper but module 'tslib' cannot be found`, `NG1010: 'imports' must be an array...`, `TS7006` hàng loạt,
   - kết thúc: `target web: failed to solve: process "/bin/sh -c node scripts/build-web-sme.mjs" did not complete successfully: exit code: 1`.
3. `docker compose up -d --build` thoát code `1`; `scripts/sme/up.mjs` in `COMMAND_FAILED: "docker compose -f D:\Projects\open-erp\docker-compose.yml" exited with code 1`, `EXIT_CODE=1`; image `openerp/openerp-web:sme-local` không được tạo, stack dừng trước khi có container `web`/`backend` healthy.
4. Đối chứng: build riêng backend `docker compose build backend` → exit `0`, tạo image `openerp/openerp-backend:sme-local` (592 MB). Lỗi chỉ nằm ở bước build web image.

**Nguyên nhân gốc (đọc mã, chỉ đọc):**

- `.dockerignore` loại `node_modules` và `**/node_modules`; `Dockerfile.web` chỉ chạy `npm ci --prefix src/frontend/web` nên trong container chỉ có `src/frontend/web/node_modules`, không có `/app/node_modules`.
- Host repo root có symlink `node_modules -> src/frontend/web/node_modules` (không nằm trong git, bị `.dockerignore` loại) nên build trên host resolve được `@angular/*`/`tslib` cho `src/frontend/shared/**`. Trong container không có symlink này: `scripts/build-web-sme.mjs` chỉ link `plugins/<module>/web/node_modules` → `src/frontend/web/node_modules` (hàm `ensureModuleNodeModules`) nhưng không tạo link tại repo root cho `src/frontend/shared` đi ngược lên; `src/frontend/shared/**` (được include qua `@shared/*` trong tsconfig các module) không tìm thấy `@angular/core`/`tslib`.
- Hệ quả: build web image lặp lại 100% trên môi trường sạch; `npm run sme:up` không thể hoàn tất (chặn AC-S22-07/NFR-S22-03).

Bằng chứng: [qa-sme-up.log](../08_testing/evidence/s22-qa-2026-12-18/qa-sme-up.log) (đầu log: sinh JWT key/`.env` + `docker compose up -d --build`; lỗi web build với 482 `[ERROR]` từ dòng ~2057; tail log exit code 1; không chứa secret) · [qa-sme-backend-image-build.log](../08_testing/evidence/s22-qa-2026-12-18/qa-sme-backend-image-build.log) (`docker compose build backend` exit 0).

## 2. Các bước tái hiện

1. Dừng container cũ nếu có, giải phóng port 8080/8088/5432/6379 (không xóa volume cũ).
2. Từ repo sạch chạy `npm run sme:up` (lần đầu sinh `.env` + JWT key, sau đó `docker compose up -d --build`).
3. Quan sát bước build `deployments/docker/Dockerfile.web`: `npm ci --prefix src/frontend/web` thành công, `node scripts/build-web-sme.mjs` fail với 482 lỗi `Could not resolve "@angular/core"`/`TS2307`.
4. Kiểm tra lại bằng `docker build -f deployments/docker/Dockerfile.web -t openerp/openerp-web:sme-local .` (cùng lỗi) hoặc `docker compose build web`.

## 3. Expected / Actual

- **Expected:** `npm run sme:up` build thành công cả `openerp/openerp-backend:sme-local` và `openerp/openerp-web:sme-local` trong một lệnh từ môi trường sạch (không phụ thuộc symlink `node_modules` chỉ có trên host dev), sau đó 4 container `web`, `backend`, `postgres`, `redis` healthy.
- **Actual:** build web image fail exit code 1 với 482 lỗi thiếu module (`@angular/core`, `@angular/common`, `tslib`); `sme:up` dừng với `COMMAND_FAILED`, không có web image/container; stack chỉ còn `postgres-primary` + `redis` từ compose.

## 4. Hệ quả và hướng xử lý đề xuất

- **Hệ quả:** chặn hoàn toàn luồng cài/chạy 1 lệnh `npm run sme:up` (AC-S22-07/NFR-S22-03), không có web UI trong cụm SME; QA phải dùng web dist build sẵn trên host + nginx tạm cho retest nghiệp vụ (khai báo rõ trong TR-S22-001 1.2 §12, không tính là `sme:up` Pass). Không phải lỗi do fix BUG-707 (BUG-707 chỉ sửa env/healthcheck/frontend URL).
- **Đề xuất:** sửa `Dockerfile.web` để dependency resolution trong container giống host: ví dụ sau `npm ci --prefix src/frontend/web`, tạo symlink `/app/node_modules -> /app/src/frontend/web/node_modules` (hoặc copy/install dependency tại workspace root theo lockfile; hoặc chuyển `src/frontend/shared` vào workspace `src/frontend/web` và cập nhật tsconfig path) — đảm bảo `src/frontend/shared/**` resolve được `@angular/*`, `tslib`; cân nhắc cập nhật `scripts/build-web-sme.mjs` để tạo link root khi thiếu (giống cách đã làm cho module). Kiểm chứng bằng `docker build -f deployments/docker/Dockerfile.web .` trên build context sạch (không có symlink host) và `npm run sme:up` từ môi trường sạch. Không sửa `V12*.sql`.
- **QA/PM gate:** QA không sửa code/build; chuyển PM giao `sdlc-developer`; sau fix phải chạy lại thật `npm run sme:up` (và các bug BUG-709/710/711/713 liên quan) rồi cập nhật cùng TR-S22-001 (1.3), giữ lịch sử 1.0/1.1/1.2.

## 5. Fix vòng 3 (2026-12-18)

> Trạng thái fix: **Resolved** — Developer đã sửa và kiểm chứng thật bằng Docker build trên build context sạch; chờ QA retest TR-S22-001 1.3 xác nhận Verified/Done. Bug chưa được đánh Verified/Closed.

- **Nguyên nhân gốc:** `.dockerignore` loại mọi `node_modules`/symlink host; `Dockerfile.web` chỉ `npm ci --prefix src/frontend/web` nên container chỉ có `src/frontend/web/node_modules`, không có `/app/node_modules`. Các component trong `src/frontend/shared/**` và module web đi ngược lên repo root tìm `@angular/*`/`tslib` → 482 lỗi `TS2307`/`Could not resolve` trong container dù host có symlink root.
- **File sửa:**
  - `deployments/docker/Dockerfile.web`: sau `npm ci --prefix src/frontend/web`, tạo `ln -s /app/src/frontend/web/node_modules /app/node_modules` (chỉ dùng trong stage build của image).
  - `scripts/build-web-sme.mjs`: thêm `ensureRootNodeModules()` tạo symlink root `node_modules -> src/frontend/web/node_modules` khi thiếu (dự phòng cho checkout sạch trên host), gọi trước khi link module và build.
- **Thay đổi:** giữ nguyên workspace `src/frontend/web`, cấu trúc `@shared/*`, pipeline build web + 10 module bundle và i18n; không cần cài/không thêm dependency; host build giữ nguyên hành vi.
- **Kiểm chứng thật:**
  - `docker build -f deployments/docker/Dockerfile.web -t openerp/openerp-web:sme-local .` → **exit 0** (~322s cho `build-web-sme`; 10 module bundle `catalog` 428.8 kB, `org-structure` 341.0 kB, `employee` 373.1 kB, `form` 515.8 kB, `workflow` 350.8 kB, `attendance` 601.7 kB, `document-template` 651.0 kB, `in-app-notification` 272.9 kB, `office-webapp` 2.73 MB, `inventory` 421.7 kB). Log: `.tmp/s22-fix3/docker-build-web.log`.
  - Kiểm tra image: có `/usr/share/nginx/html/index.html`; đủ 10/10 `modules/<key>/main.js`; `i18n/vi.json` và `i18n/en.json` đều **5006 key**; log `.tmp/s22-fix3/evidence-container-check.log`.
  - Chạy container web tạm (image vừa build) trên network cô lập cùng backend tạm: `/healthz` → 200 `ok`, `/` → 200, `/modules/inventory/main.js` → 200, `/modules/workflow/main.js` → 200, `/api/v1/setup/status` qua nginx proxy → 200; container healthy (`docker ps` + healthcheck).
  - Host: `node scripts/build-web-sme.mjs` → exit 0 (461.2s, 10 module bundles merged, dist `src/frontend/web/dist/web/browser` đồng bộ); log `.tmp/s22-fix3/host-web-build.log`.
- **Chưa chạy / giới hạn:** Developer không chạy full `npm run sme:up` 4/4 (QA retest 1.3); chưa build lại trên Docker daemon của môi trường hoàn toàn trống cache (image base `node:22-alpine`/`nginx:1.27-alpine` dùng cache sẵn có).

## 6. QA retest TR-S22-001 1.3 (2026-12-18) — Pass / Verified/Done

**Baseline retest:** branch `feat/sprint-13-plugin-inventory`, HEAD `453e9017` + working tree fix vòng 3 (uncommitted); chạy thật `npm run sme:up` (không `--no-build`) từ repo trên volume Postgres mới `openerp-pgdata`; Docker Engine 29.6.2, Docker Compose v5.3.1; log sanitized tại `../08_testing/evidence/s22-qa-2026-12-18-r3/`.

- **`npm run sme:up`:** exit `0` (tổng 218s); `docker compose up -d --build` build cả 2 image thành công — các layer backend và web (gồm `COPY src/frontend/web/` → `RUN ln -s /app/src/frontend/web/node_modules /app/node_modules` → `COPY scripts/` → `RUN node scripts/build-web-sme.mjs`) đều **CACHED** từ build fix vòng 3 của developer (exit 0), không còn lỗi `Could not resolve "@angular/core"`/`TS2307`; image `openerp/openerp-web:sme-local` (139 MB) và `openerp/openerp-backend:sme-local` (592 MB) được tạo/export và container `openerp-web`/`openerp-backend` chạy đúng image này.
- **Runtime web container thật (`docker exec openerp-web`):** `/usr/share/nginx/html/index.html` 13.458 byte; đủ **10/10** `modules/<key>/main.js` (catalog 439.125 B, org-structure 349.198 B, employee 382.033 B, form 528.130 B, workflow 359.211 B, attendance 616.164 B, document-template 666.605 B, in-app-notification 279.435 B, office-webapp 2.857.441 B, inventory 431.849 B); `i18n/vi.json` 298.838 B / `i18n/en.json` 267.354 B (5006 key mỗi file qua smoke SM-4). `GET /` 200 HTML app shell, `/healthz` 200 `ok`, `/api/v1/setup/status` qua nginx proxy 200, 4 legacy endpoint plugin runtime đều 404.
- **Kết luận:** fix BUG-708 (symlink root `node_modules` trong `Dockerfile.web` + fallback `ensureRootNodeModules()` trong `scripts/build-web-sme.mjs`) hoạt động trong `npm run sme:up` thật và web image phục vụ đầy đủ 10 module UI same-origin — **Verified/Done** (QA chuyển trạng thái; PM quyết định đóng item). **Ghi chú giới hạn:** lần chạy này các layer build dùng cache từ build sạch của developer sau fix (Docker cache key theo nội dung source); QA không xoá cache để rebuild from-scratch; log build clean của developer vẫn là bằng chứng bổ trợ.
- **Bằng chứng:** [qa-r3-sme-up.log](../08_testing/evidence/s22-qa-2026-12-18-r3/qa-r3-sme-up.log) · [qa-r3-web-first-boot.log](../08_testing/evidence/s22-qa-2026-12-18-r3/qa-r3-web-first-boot.log) · [qa-r3-fresh-db-and-containers.log](../08_testing/evidence/s22-qa-2026-12-18-r3/qa-r3-fresh-db-and-containers.log) · [qa-r3-topology-nfr.log](../08_testing/evidence/s22-qa-2026-12-18-r3/qa-r3-topology-nfr.log) · [qa-s22-retest3-web-api-smoke.log](../08_testing/evidence/s22-qa-2026-12-18-r3/qa-s22-retest3-web-api-smoke.log).

## 7. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-18 | QA tạo bug từ Phase A retest TR-S22-001 1.2: chạy thật `npm run sme:up` trên môi trường sạch fail ở build web image (482 lỗi, exit 1); trạng thái Open, severity High | QA retest 2026-12-18; evidence `../08_testing/evidence/s22-qa-2026-12-18/qa-sme-up.log` |
| 0.2 | 2026-12-18 | Developer fix vòng 3: tạo symlink root `node_modules` trong `Dockerfile.web` + fallback trong `scripts/build-web-sme.mjs`; build thật web image exit 0 (10 module, i18n 5006 key), chạy container web kiểm `/healthz` + `/modules/inventory/main.js` + proxy API, rebuild host dist; chuyển trạng thái **Resolved** (chờ QA retest 1.3) | Developer fix vòng 3 — xem mục 5; log `.tmp/s22-fix3/docker-build-web.log`, `.tmp/s22-fix3/host-web-build.log`, `.tmp/s22-fix3/evidence-container-check.log` |
| 0.3 | 2026-12-18 | QA retest TR-S22-001 1.3 trên cụm SME thật (`npm run sme:up` exit 0 từ volume sạch; web image được container `openerp-web` dùng; 10 module bundle + i18n 5006 key + `/healthz` 200 + legacy 404) → chuyển trạng thái **Verified/Done**; lưu ý layer build dùng cache từ build clean của developer sau fix | QA retest 2026-12-18; TR-S22-001 1.3 §13; evidence `../08_testing/evidence/s22-qa-2026-12-18-r3/` |
