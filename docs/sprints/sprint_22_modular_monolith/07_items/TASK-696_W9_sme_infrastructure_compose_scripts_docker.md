# TASK-696 — W9 — Hạ tầng SME: compose 4 service + extras, Dockerfiles context root, `scripts/sme/*`, nginx, Makefile/package.json/run.mjs, K8s base, dọn onprem/gateway deploy

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-696 / Task / Sprint 22 (`sprint_22_modular_monolith`) |
| Trạng thái / phiên bản / severity | **Done** — QA TR-S22-001 1.3 PASS (2026-12-18); PM DoD REV-S22-001 1.1 PASS — đủ điều kiện đóng Sprint theo DoD gate (Customer acceptance/A-S22/Q-S22 Pending; còn BUG-712 Low Reopened → Sprint 23) / 0.3 / **High** |
| Owner / reviewer | `sdlc-developer` / `sdlc-architect` (design), `sdlc-qa` (kiểm chứng sản phẩm), `sdlc-pm` (index/gate) |
| Đầu vào | [CONF-S22-001](../04_confirmation/01_CONF-S22-001_sprint_22_scope_and_ac.md) 1.0; [SOL-S22-001](../05_solutions/01_SOL-S22-001_modular_monolith_solution.md) 1.0; [ADR-S22-001](../05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md) 1.0; [ADR-S22-002](../05_solutions/03_ADR-S22-002_module_structure_and_inprocess_boundaries.md) 1.0; [ADR-S22-003](../05_solutions/04_ADR-S22-003_unified_schema_rls_and_legacy_migration.md) 1.0; [ADR-S22-004](../05_solutions/05_ADR-S22-004_single_web_app_and_module_ui.md) 1.0; [ADR-S22-005](../05_solutions/06_ADR-S22-005_module_registry_toggle_and_permissions.md) 1.0; [DELIVERY-S22-001](../05_solutions/07_DELIVERY-S22-001_architect_delivery.md) 1.0; DES-ARCH/DB/API/UI-S22-001 1.0 |
| AC liên quan | AC-S22-07 |
| depends_on / blocks | TASK-690 (artifact build); có thể chuẩn bị file song song / TASK-697 |
| Write scope | `docker-compose.yml`, `docker-compose.extras.yml`, `deployments/docker/**`, `deployments/k8s/**`, `deployments/onprem/**`, `scripts/sme/**`, `scripts/run.mjs`, `Makefile`, root `package.json` (SME scripts), `docker/postgres/init/**` |
| Baseline | HEAD `453e9017` + working tree 111 file Sprint 13 chưa commit — **không revert/ghi đè**; không commit/push |

## 1. Mục tiêu và phạm vi

W9 — Hạ tầng SME: compose 4 service + extras, Dockerfiles context root, `scripts/sme/*`, nginx, Makefile/package.json/run.mjs, K8s base, dọn onprem/gateway deploy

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
| 0.2 | 2026-12-17 | Developer bàn giao W9: compose 4 service + extras, Dockerfiles context root, nginx, `scripts/sme/*`, Makefile/package.json/run.mjs, K8s base/overlay, dọn onprem/plugin-gateway; bằng chứng config/syntax PASS; chưa build image/chạy stack; chuyển In Review / Testing | TASK-696; DELIVERY-S22-001 §4 W9; DES-ARCH-S22-001 §7; DES-DB-S22-001 §8–§9; DES-UI-S22-001 §2.4 |

## 4. Bàn giao W9 (Developer, 2026-12-17)

### 4.1. File đã tạo

- `docker-compose.extras.yml` — dịch vụ nặng tùy chọn theo profile: `postgres-replica` (`replica`,`full`), `pgbouncer` (`pgbouncer`,`full`), `kafka`/`kafka-ui` (`kafka`,`full`), `mongodb` (`mongo`,`full`), `minio` (`storage`,`full`), `mailpit` (`mail`,`full`), `registry` (`registry`,`full`), `vault` (`vault`,`full`), `clamav` (`av`,`full`), `proxy` TLS (`tls`); không service nào bật mặc định.
- `deployments/docker/web/nginx.conf` — static dist `/`, `/modules/` cache (`main.js` no-cache, asset hash immutable), `/healthz`, proxy `/api/` → `backend:8080`, SPA fallback, `log_format` không ghi query string; không `/plugins-runtime/`.
- `deployments/docker/web/nginx-tls.conf` — cấu hình TLS tùy chọn cho profile `tls`.
- `deployments/docker/secrets/.gitignore` — chặn commit secret local sinh bởi `sme:up` (JWT key/TLS cert).
- `scripts/sme/lib/common.mjs`, `scripts/sme/up.mjs`, `down.mjs`, `status.mjs`, `logs.mjs`, `backup.mjs`, `restore.mjs`, `doctor.mjs`, `migrate-legacy-schema.mjs`.
- `deployments/k8s/base/backend-secret.example.yaml` — mẫu Secret `openerp-backend-secrets` (DB user/password, redis-hosts, AES key, JWT key pair), không nằm trong kustomization.
- `deployments/k8s/overlays/pgbouncer/kustomization.yaml` — overlay optional PgBouncer.

### 4.2. File đã sửa

- `docker-compose.yml` — viết lại đúng 4 service `postgres-primary` (DB `openerp`, volume `openerp-pgdata`, bind init 01/02/03, healthcheck, limit 1g), `redis` (requirepass, AOF, healthcheck, 256m), `backend` (build `deployments/docker/Dockerfile.backend` context `.`, image `openerp/openerp-backend:sme-local`, `QUARKUS_PROFILE=prod`, DB/Redis URL, secrets qua `.env`/`deployments/docker/secrets`, storage volume `openerp-storage`, port host `${OPENERP_BACKEND_PORT:-8088}:8080`, healthcheck `/q/health/ready`, limit 2g), `web` (build `deployments/docker/Dockerfile.web` context `.`, image `openerp/openerp-web:sme-local`, port `${OPENERP_HTTP_PORT:-8080}:8080`, healthcheck `/healthz`, limit 128m); network `openerp-net`; tổng memory limit 3.623.878.656 bytes (~3,38 GiB) ≤ 4 GB; bỏ toàn bộ service plugin/gateway/Kafka/Mongo/MinIO/dev profile.
- `deployments/docker/Dockerfile.backend` — multi-stage `maven:3.9-eclipse-temurin-21` (context root: `plugins/pom.xml install -DskipTests` → `src/backend/pom.xml package -DskipTests -Dquarkus.package.type=fast-jar`) → `eclipse-temurin:21-jre-jammy`, non-root UID 10001, `curl`, copy `quarkus-app`, `QUARKUS_HTTP_PORT=8080`, `JAVA_OPTS` giới hạn heap (`-Xms128m -Xmx1536m -XX:MaxRAMPercentage=75`), HEALTHCHECK `/q/health/ready`; ghi chú HOLD W3/TASK-690 (pom thêm 10 `plugin-*-lib`); không còn Docker CLI/plugin manifests/plugin migrations/port 9090.
- `deployments/docker/Dockerfile.web` — multi-stage `node:22-alpine` (`npm ci --prefix src/frontend/web`, copy `scripts/`, `src/frontend/web`, `src/frontend/shared`, `packages/`, `plugins/`, chạy `node scripts/build-web-sme.mjs`) → `nginx:1.27-alpine` copy `dist/web/browser` + `nginx.conf`, EXPOSE 8080, HEALTHCHECK `/healthz`.
- `.dockerignore` — bỏ unignore legacy `deployments/onprem/backend-bundle/target/**`; loại `.git`, `.env*`, `node_modules`, `target`, `dist`, `.angular`, `.tmp`, `logs`, `backups`, `*.pem`, `*.key`, `deployments/docker/secrets`, `docs`, `scripts/qa`, `scripts/scale`; giữ `plugins/*/web` + `src/frontend/shared` trong context.
- `deployments/docker/docker-compose.prod.yml` — rút gọn thành override image registry cho `backend`/`web` dùng kèm `docker-compose.yml` (bỏ Kafka/network riêng/container_name prod lỗi thời).
- `src/backend/Dockerfile` — thay bằng comment redirect sang `deployments/docker/Dockerfile.backend` (không còn Docker CLI/9-plugin bundle).
- `scripts/run.mjs` — `infra`/`infra:*` dùng default compose `postgres-primary + redis` và extras profiles, tạo DB `openerp_test`/`openerp_read` qua `-d postgres` + chờ `pg_isready`; `dev`/`dev:full` khởi động infra + extras profile + 3 tiến trình local; `deploy-docker` dùng `docker-compose.yml + docker-compose.prod.yml --no-build`; help thêm mục SME; giữ `backend`/`web`/`mobile`/`build-images`/`clean` semantics.
- `package.json` — thêm `sme:up`, `sme:down`, `sme:status`, `sme:logs`, `sme:backup`, `sme:restore`, `sme:doctor`, `sme:migrate-legacy`; đổi `backend`/`web`/`mobile` sang `node scripts/run.mjs ...`; `dev`/`dev:full`/`dev:stop`/`dev:docker*` phù hợp monolith; bỏ script chết `build:plugin-images:onprem`; **giữ nguyên `"web:build": "node scripts/build-web-sme.mjs"` của W7** (dòng này xuất hiện trong `git diff` so HEAD vì là thay đổi sẵn có của W7, Developer không sửa); giữ `backend:test`, `backend:build`, `mobile:build`, `test`, `build`.
- `Makefile` — thêm target `up`, `down`, `sme-up`, `sme-down`, `sme-status`, `sme-logs`, `sme-backup`, `sme-restore`, `sme-doctor`, `sme-migrate-legacy`; giữ toàn bộ target cũ + cập nhật help.
- `deployments/k8s/base/backend-deployment.yaml` — bỏ port 9090/gRPC, env/volume/mTLS `plugin-gateway-tls`, `OPENERP_PLUGIN_*`; image `openerp-backend:latest`, HTTP 8080, env prod DB/Redis/secrets/JWT paths/storage local, secret volume `openerp-backend-secrets`, probes `/q/health/ready|live`; Service chỉ cổng 8080.
- `deployments/k8s/base/web-deployment.yaml` — containerPort 8080 + probes `/healthz`; Service port 80 → targetPort 8080.
- `deployments/k8s/base/kustomization.yaml` — bỏ pgbouncer khỏi base mặc định.
- `deployments/k8s/overlays/scale21r/kustomization.yaml` — thêm resource `../pgbouncer` để giữ overlay scale hợp lệ.
- `deployments/k8s/smoke/backend.yaml`, `deployments/k8s/smoke/images/nginx.conf`, `deployments/k8s/smoke/README.md` — bỏ port `grpc` 9090/Service gRPC, env `OPENERP_PLUGIN_FANOUT_TOKEN`, location `/plugins-runtime/`.

### 4.3. File đã xóa / di chuyển

- Xóa `docker-compose.plugin-gateway.yml`.
- Xóa `deployments/k8s/plugin-gateway/**` (toàn bộ manifest gateway).
- Chuyển `deployments/k8s/base/pgbouncer-{configmap,deployment,service,secret.example}.yaml` → `deployments/k8s/overlays/pgbouncer/` (optional, không chặn base; `overlays/production`/`staging` chỉ dùng base).
- Xóa `deployments/k8s/smoke/gateway.yaml`, `deployments/k8s/smoke/kind-gateway-config.yaml`, `deployments/k8s/smoke/probe/**` (GatewayProbe) theo ADR-S22-002 §2.6.
- Xóa `deployments/onprem/**` (backend-bundle, web-bundle, docker-compose.onprem.yml, proxy, spike) và `scripts/onprem/**` (đã rà tham chiếu active: chỉ còn `package.json` script `build:plugin-images:onprem` đã bỏ; không còn tham chiếu trong `Makefile`, `scripts/run.mjs`, `deployments/**`, `package.json`).
- Không đụng `docker-compose.s13-qa.override.yml` (baseline QA, giữ nguyên); không sửa `docker/postgres/init/**` (default compose chỉ mount 01/02/03; 04-plugin roles/06/07 pgbouncer/04-05 replication giữ cho extras/manual); không sửa `src/backend/src/**`, `src/frontend/**`, `plugins/**`, `docs/**` khác ngoài item này.

### 4.4. Bằng chứng đã chạy (2026-12-17, Windows, Node v24.15.0, Docker 29.6.2, Compose v5.3.1)

| Lệnh | Kết quả |
| :--- | :--- |
| `node --check` cho `scripts/run.mjs`, `scripts/sme/lib/common.mjs`, 8 file `scripts/sme/*.mjs` | PASS 10/10 (`OK`), exit 0 |
| `node -e "JSON.parse(readFileSync('package.json'))"` | PASS — JSON hợp lệ |
| `docker compose config -q` | PASS; `docker compose config --services` = `postgres-primary`, `redis`, `backend`, `web` (đúng 4) |
| `docker compose -f docker-compose.extras.yml config -q` | PASS (không service nào active mặc định) |
| `docker compose -f docker-compose.yml -f docker-compose.extras.yml --profile <p> config -q` cho `kafka, mongo, storage, mail, registry, vault, av, replica, pgbouncer, tls, full` | PASS 11/11 |
| `docker compose -f docker-compose.yml -f deployments/docker/docker-compose.prod.yml config -q` + `config --images` | PASS; images `openerp-registry.local/openerp-backend:latest`, `openerp-registry.local/openerp-web:latest`, `postgres:16-alpine`, `redis:7.2-alpine` |
| `docker compose config` kiểm memory limit | backend 2 GiB + postgres 1 GiB + redis 256 MiB + web 128 MiB = 3.623.878.656 bytes (~3,38 GiB ≤ 4 GB mục tiêu; chưa đo RSS) |
| `node scripts/run.mjs help` | PASS exit 0, hiển thị mục SME + infra/extras |
| `node scripts/sme/<up|down|status|logs|backup|restore|doctor|migrate-legacy-schema>.mjs --help` | PASS exit 0 cho cả 8 script |
| Negative path: `node scripts/sme/restore.mjs` (không args) và `migrate-legacy-schema.mjs --mode invalid` | exit 1 với `USAGE`, không lỗi stack |
| `kubectl kustomize` cho `deployments/k8s/base`, `overlays/production`, `overlays/staging`, `overlays/scale21r`, `overlays/pgbouncer` | PASS 5/5 |
| `grep -rni "plugin-gateway" docker-compose.yml docker-compose.extras.yml deployments/k8s` | 0 matches |
| `grep -rn "9090\|grpc\|plugin" deployments/k8s/base` | 0 matches |
| `grep -rn "scripts/onprem\|deployments/onprem\|docker-compose.plugin-gateway" package.json Makefile scripts/run.mjs deployments` | 0 matches |

### 4.5. Chưa chạy / chưa kiểm chứng (không báo PASS khống)

- **Chưa build image** `deployments/docker/Dockerfile.backend` / `Dockerfile.web` và **chưa chạy `npm run sme:up`/`make up`**: phụ thuộc W3/TASK-690 (`src/backend/pom.xml` chưa thêm 10 dependency `plugin-*-lib`; build cần tải Maven/npm) và host đang có container nền `openerp-postgres-primary`/`openerp-redis` từ compose cũ trùng `container_name` (không được dừng theo chỉ thị giao việc). QA cần chạy trên môi trường Docker sạch sau W3/W7.
- Chưa chạy thực tế `sme:backup`/`sme:restore`/`sme:doctor`/`sme:migrate-legacy` (chỉ `--help`/usage); `sme:migrate-legacy` container mode cần backend image đã build từ W3, class `LegacySchemaMigrator` đã tồn tại từ W1 (TASK-688) tại `src/backend/src/main/java/com/vn9melody/openerp/tools/legacy/`.
- Chưa chạy `nginx -t` cho `deployments/docker/web/nginx.conf` (không có nginx host/image chưa build); chưa đo RAM/khởi động thực tế — QA đo `docker stats`/timestamp trong TR-S22-001.
- `docker compose up` mới dùng volume tên mới `openerp-pgdata`/`openerp-redisdata`/`openerp-storage` và DB `openerp`; volume/DB dev cũ (`openerp_dev`) không bị chạm nhưng trùng `container_name` nên QA/PM cần quyết định dọn stack cũ trước khi test (Developer không chạy `down`).
- `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_22_modular_monolith`: **6 lỗi link gãy** (492+ link kiểm, 38 file) — tất cả nằm trong `docs/sprints/sprint_22_modular_monolith/02_analysis/01_ANL-S22-001_modular_monolith_analysis.md` (ngoài write scope W9): 4 link tới `deployments/onprem/backend-bundle/pom.xml` / `deployments/onprem/docker-compose.onprem.yml` vừa bị xóa theo DES-ARCH §7/ADR-S22-002 §2.6 và 2 link tới `src/frontend/shared/plugin-host/plugin-host.service.ts` / `plugin-screen-host.component.ts` đã xóa bởi W7. Cần PM/BA/W-DOC cập nhật link/code-path trong analysis doc (không sửa bởi Developer). Không có lỗi ID/metadata mới do TASK-696.

### 4.6. Rủi ro / việc tiếp theo cho QA & W10

- **Phụ thuộc W3/TASK-690:** Dockerfile.backend install `plugins/pom.xml` rồi package `src/backend/pom.xml`; sau W3 cần xác nhận build thật trong container (có thể cần thêm `quarkus.index-dependency`/copy resources khi W3 đổi pom).
- **Phụ thuộc W7/TASK-694:** `Dockerfile.web` gọi `node scripts/build-web-sme.mjs` (đã có) và kỳ vọng output `src/frontend/web/dist/web/browser` + `modules/<key>/main.js`; cần build web thật trước khi đóng image. W7 đã đổi `"web:build"` trong `package.json` — Developer giữ nguyên.
- **Phụ thuộc W1/TASK-688:** wrapper `migrate-legacy-schema.mjs` gọi đúng flags Java (`--mode/--tenant/--module/--backup-confirmed/--run/user/jdbc-url`), password truyền qua env `OPENERP_MIGRATION_DB_PASSWORD`; container mode mount thư mục backup read-only tại `/migration-backup` để `requireBackup()` đọc được; khi chạy thật cần xác nhận `docker compose run --entrypoint java backend -cp ...` với fast-jar.
- **Ngoài write scope:** `plugins/inventory/deploy/build-inprocess-backend.mjs` còn tham chiếu `deployments/onprem/backend-bundle/pom.xml` (helper Sprint 13, không nằm trong package.json); `scripts/smoke-gateway-k8s.mjs` (Sprint 19) còn tham chiếu các file smoke gateway đã xóa; `plugins/pom.xml` comment còn nhắc `scripts/onprem/check-plugin-jar.mjs`; `docs/sprints/sprint_22_modular_monolith/02_analysis/01_ANL-S22-001_modular_monolith_analysis.md` còn 6 link gãy (xem §4.5) — PM/BA/W-DOC cập nhật; PM/W10 quyết định xóa/cập nhật code ngoài scope.
- **QA kiểm chứng đề xuất:** môi trường Docker sạch → `npm run sme:up` (exit 0, 4/4 healthy, URL web), `npm run sme:doctor` PASS, `npm run sme:backup` tạo dump + `.sha256`, `npm run sme:restore backups/<file>.dump --yes` vào DB sạch (hoặc `--force` có kiểm soát), `npm run sme:status`, `npm run sme:logs -- --no-follow`, kiểm `/healthz` 200, `/api/` proxy, `/modules/<key>/main.js`; đo RAM/khởi động thực tế vào TR; `sme:down` giữ volume; xác nhận không còn `plugin-gateway`/gRPC/Kafka bắt buộc.

## Cập nhật trạng thái (PM, 2026-12-18)

- QA `TR-S22-001` 1.3 **PASS** (0 Critical/High; AC-S22-01…10 10/10 Pass; còn `BUG-712` Low Reopened → Sprint 23/backlog; F-09 Blocked baseline BUG-186; QR valid Not Run browser) và PM DoD `REV-S22-001` 1.1 **PASS — đủ điều kiện đóng Sprint theo DoD gate**; chuyển trạng thái item sang **Done**. Nghiệm thu người dùng/khách hàng và xác nhận `A-S22-01…10`/`Q-S22-01…13` vẫn **Pending** (PM không tự ký thay); chưa commit/push (HEAD `453e9017`).
