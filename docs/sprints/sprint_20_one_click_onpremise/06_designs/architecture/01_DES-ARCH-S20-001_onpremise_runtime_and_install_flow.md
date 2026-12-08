# Thiết Kế Kiến Trúc — Runtime On-Premise, Topology và Luồng Cài Đặt

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | DES-ARCH-S20-001 / Design (Architecture) / Sprint 20 (`sprint_20_one_click_onpremise`) |
| Trạng thái / phiên bản / cập nhật | Draft (Proposed) / 1.1 / 2026-12-07 |
| Owner / reviewer | `sdlc-architect` / Self-reviewed; reviewer kỹ thuật độc lập và PM: **Pending** |
| Đầu vào | [SOL-S20-001](../../05_solutions/01_SOL-S20-001_onpremise_one_click_solution.md) 1.0; [ADR-S20-001](../../05_solutions/02_ADR-S20-001_deployment_mode_single_company.md); [ADR-S20-002](../../05_solutions/03_ADR-S20-002_plugin_inprocess_vs_container.md) 1.1 (D-01…D-07); [ADR-S20-003](../../05_solutions/04_ADR-S20-003_backup_restore_upgrade_migration_guard.md); [CONF-S20-001](../../04_confirmation/01_CONF-S20-001_sprint_20_scope_and_ac.md) 1.0; baseline `8281238e` |
| Đọc trước / đọc tiếp | [SOL-S20-001](../../05_solutions/01_SOL-S20-001_onpremise_one_click_solution.md) / [DES-ARCH-S20-002](./02_DES-ARCH-S20-002_plugin_inprocess_runtime.md) · [DES-DB-S20-001](../db/01_DES-DB-S20-001_single_tenant_seed_migration_backup.md) · [DES-API-S20-001](../api/01_DES-API-S20-001_first_run_health_diagnostics.md) · [DES-UI-S20-001](../ui/01_DES-UI-S20-001_first_run_single_company.md) |

> [!IMPORTANT]
> **Chưa phải Design ready.** Tài liệu mô tả **kiến trúc mục tiêu**; phần "Đã triển khai" chỉ là những gì có tại baseline `8281238e`. Không dùng để mở code khi PM chưa chốt Design ready.

> Nhãn: **Đã triển khai** = có trong source baseline; **Đề xuất** = Sprint 20; **Chưa kiểm chứng** = cần spike/đo. Sơ đồ là target, không phải hệ thống đang chạy.

## 1. Mục đích và phạm vi

Tài liệu chốt:

1. Topology Docker Compose on-premise 4–5 container, network, volume, healthcheck, resource limit.
2. Luồng cài một lệnh: preflight → secret → render → image → start → health → first-run → finalize.
3. Cấu hình image on-prem (backend/web/proxy) và cách sửa lỗi build context hiện tại.
4. Storage local, TLS/proxy, maintenance mode.
5. Luồng backup/restore/upgrade/rollback và diagnostics ở mức runtime (contract chi tiết tại DES-DB/API).
6. Failure mode, exit code, rollback và điểm kiểm chứng.

Plugin in-process chi tiết tại [DES-ARCH-S20-002](./02_DES-ARCH-S20-002_plugin_inprocess_runtime.md). DB tại [DES-DB-S20-001](../db/01_DES-DB-S20-001_single_tenant_seed_migration_backup.md). API tại [DES-API-S20-001](../api/01_DES-API-S20-001_first_run_health_diagnostics.md). UI tại [DES-UI-S20-001](../ui/01_DES-UI-S20-001_first_run_single_company.md).

## 2. Hiện trạng và mục tiêu

### 2.1. Hiện trạng (Đã triển khai tại baseline)

```mermaid
flowchart LR
    DEV["docker-compose.yml<br/>19 service / 11 profile"] --> PG[("postgres-primary")]
    DEV --> RD[("redis")]
    DEV --> BE["backend-dev<br/>Docker socket"]
    BE -->|"docker run"| PC["plugin container / tenant"]
    BE -->|"docker build/push"| REG["registry / image builder"]
    DEV --> WEB["web-dev / mobile-dev"]
    PROD["docker-compose.prod.yml<br/>backend + web"] -.->|"trỏ service không định nghĩa"| PG
    PROD -.-> RD
    PROD -.-> KAFKA["kafka (không có)"]
```

Đặc điểm: nhiều profile; plugin container; image builder/registry; prod compose không tự đứng; Dockerfile lệch context; chưa có proxy/volume resource limit/first-run.

### 2.2. Mục tiêu `SINGLE_COMPANY`

```mermaid
flowchart TB
    U["Browser Desktop/Mobile"] --> P["openerp-proxy (Caddy)"]
    P --> W["openerp-web (Nginx static)"]
    P --> B["openerp-backend-onprem<br/>Core + plugin in-process"]
    B --> PG[("openerp-postgres")]
    B --> R[("openerp-redis")]
    B --> V["/var/lib/openerp volumes"]
    P -.-> CERT["Let's Encrypt / internal CA"]
```

| Thay đổi | Trạng thái |
| :--- | :--- |
| 4–5 container, không plugin container/Kafka/Mongo/MinIO/PgBouncer/ClamAV/Registry | Đề xuất |
| Backend image `openerp-backend-onprem` (storage `local`, plugin in-process) | Đề xuất |
| Web image từ `src/frontend/web` + `src/frontend/shared` | Đề xuất |
| Proxy Caddy TLS + redirect + header | Đề xuất |
| Installer `openerp-onprem` + offline bundle | Đề xuất |
| Backup/restore/upgrade/doctor | Đề xuất |

## 3. Topology chi tiết

### 3.1. Compose files

Đề xuất cấu trúc file (không sửa file dev hiện tại):

```
deployments/onprem/
  docker-compose.onprem.yml          # base 5 service, không secret
  docker-compose.onprem.override.yml # render từ template (health, resource, volume, env_file)
  .env.template                      # biến không secret
  proxy/Caddyfile.template
  postgres/init/03-create-runtime-roles.sql
  backend/Dockerfile.onprem
  web/Dockerfile.onprem
  bundle/onprem-bundle.json.template
  installer/openerp-onprem
  installer/lib/*.sh
  README.md
```

- `docker-compose.onprem.yml` dùng `env_file: /etc/openerp/openerp.env`; không hardcode secret.
- Installer render `docker-compose.onprem.override.yml` với `OPENERP_DATA_DIR`, `OPENERP_DOMAIN`, image tag/digest, resource limit.
- Compose project name cố định `openerp`; container name `openerp-{service}`; network `openerp-edge`/`openerp-data`; volume name `openerp_{name}`.
- `pull_policy: never` cho offline; online dùng digest.

### 3.2. Service contract

| Service | image | command/entrypoint | env chính | volume | healthcheck | depends_on | restart | user/security | limit |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `proxy` | `caddy:2.8-alpine@sha256:<64-hex-digest>` | `caddy run --config /etc/caddy/Caddyfile --adapter caddyfile` | `OPENERP_DOMAIN`, `TLS_MODE`, `ACME_EMAIL` | `caddy_data:/data`, `caddy_config:/config`, `Caddyfile:ro` | `wget -qO- http://127.0.0.1:2019/config/` | `backend`, `web` healthy | `unless-stopped` | root bind 80/443, `cap_drop: ALL`, `cap_add: NET_BIND_SERVICE`, `no-new-privileges`, `read_only`, tmpfs `/tmp` | 128 MiB / 0.25 |
| `web` | `openerp-web:<bundle>@sha256:<64-hex-digest>` | `nginx -g 'daemon off;'` | `NGINX_ENTRYPOINT_QUIET_LOGS=1` | không | `wget -qO- http://127.0.0.1:8080/healthz` | `backend` healthy | `unless-stopped` | `nginx` unprivileged, `read_only`, tmpfs `/var/cache/nginx`, `/var/run` | 192 MiB / 0.25 |
| `backend` | `openerp-backend-onprem:<bundle>@sha256:<64-hex-digest>` | `java $JAVA_OPTS -jar /app/quarkus-run.jar` | `QUARKUS_PROFILE=prod`, `OPENERP_DEPLOYMENT_MODE=SINGLE_COMPANY`, DB/Redis URL từ secret, storage dir, `OPENERP_PLUGIN_RUNTIME_MODE=inprocess`, `OPENERP_MIGRATION_ALLOWED`, `OPENERP_BUNDLE_VERSION`, `OPENERP_BUNDLE_DIGEST` | `/var/lib/openerp/{object-storage,office,document-template,plugin-artifacts,plugin-snapshots}`, `/opt/openerp/plugin-migrations:ro` | `curl -fsS http://127.0.0.1:8080/q/health/ready` | `postgres` healthy, `redis` healthy | `unless-stopped` | UID 10001, `read_only`, tmpfs `/tmp`, `no-new-privileges`, network edge+data | 5.5 GiB / 3.0 |
| `postgres` | `postgres:16-alpine@sha256:<64-hex-digest>` | `postgres -c shared_buffers=512MB -c max_connections=100 -c work_mem=8MB` | `POSTGRES_DB=openerp`, `POSTGRES_USER=openerp`, `POSTGRES_PASSWORD_FILE=/run/secrets/db_password` | `postgres_data:/var/lib/postgresql/data`, `init:ro` | `pg_isready -U openerp -d openerp` | — | `unless-stopped` | UID 999, `no-new-privileges`, network data | 2 GiB / 1.5 |
| `redis` | `redis:7.2-alpine@sha256:<64-hex-digest>` | `redis-server /usr/local/etc/redis/redis.conf --requirepass "$(cat /run/secrets/redis_password)"` | `REDIS_PASSWORD_FILE` | `redis_data:/data`, `redis.conf:ro` | `redis-cli --no-auth-warning -a "$(cat /run/secrets/redis_password)" ping` | — | `unless-stopped` | UID 999, `no-new-privileges`, network data | 384 MiB / 0.5 |

**Quy định bổ sung:**

- Backend publish `127.0.0.1:8080:8080` cho installer/doctor; không publish 9090; proxy không publish 8080.
- Postgres/Redis không publish host port; chỉ network `openerp-data` (`internal: true`).
- `backend` là service duy nhất có cả `edge` và `data`; `web`/`proxy` chỉ `edge`.
- `read_only` cho backend/web/proxy; thư mục ghi là volume/tmpfs. Postgres/Redis cần ghi data dir.
- Backend image cài `curl` (hoặc dùng `wget`/`bash -c 'exec 3<>/dev/tcp/127.0.0.1/8080'`) cho healthcheck; không giả định host có `curl`. Đặt `HOME=/tmp` khi `read_only`.
- `stop_grace_period: 30s` cho backend; `60s` cho postgres.
- `logging` driver `json-file` với `max-size: 10m`, `max-file: 3` để tránh đầy disk.
- `ulimits.nofile` 65536 cho backend/postgres; `shm_size: 256m` cho postgres nếu cần.
- `security_opt: no-new-privileges:true` toàn bộ; `cap_drop: ALL` cho backend/web/proxy; postgres/redis giữ cap cần thiết của image (hoặc `cap_drop` + `cap_add` theo runbook).

### 3.3. Volume và quyền

| Volume (host bind) | Container path | Owner | Nội dung | Backup |
| :--- | :--- | :--- | :--- | :--- |
| `${OPENERP_DATA_DIR}/postgres` | `/var/lib/postgresql/data` | 999:999 | DB | qua dump |
| `${OPENERP_DATA_DIR}/redis` | `/data` | 999:999 | AOF/cache | không |
| `${OPENERP_DATA_DIR}/object-storage` | `/var/lib/openerp/object-storage` | 10001:10001 | artifact/tenant files | có |
| `${OPENERP_DATA_DIR}/office` | `/var/lib/openerp/office` | 10001:10001 | tệp Office | có |
| `${OPENERP_DATA_DIR}/document-template` | `/var/lib/openerp/document-template` | 10001:10001 | tệp template | có |
| `${OPENERP_DATA_DIR}/plugin-artifacts` | `/var/lib/openerp/plugin-artifacts` | 10001:10001 | artifact plugin | có |
| `${OPENERP_DATA_DIR}/plugin-snapshots` | `/var/lib/openerp/plugin-snapshots` | 10001:10001 | snapshot (nếu bật) | có |
| `${OPENERP_DATA_DIR}/caddy/data` | `/data` | root | cert/ACME | có (hoặc cấp lại) |
| `${OPENERP_DATA_DIR}/caddy/config` | `/config` | root | Caddy autosave | không |
| `/etc/openerp/secrets` | `/run/secrets` (read-only) | root 0700 | secret files | có, mã hóa |
| `/var/backups/openerp` | (host only) | root 0700 | archive | — |

- `OPENERP_DATA_DIR` mặc định `/var/lib/openerp`; installer `mkdir -p`, `chown` đúng UID; preflight kiểm tra quyền ghi.
- Không dùng named volume ẩn nếu backup cần path tuyệt đối; bind mount dễ backup/restore. Nếu dùng named volume, backup qua `docker run --rm -v`.
- `LocalObjectStorage` phải nhận `/var/lib/openerp/object-storage` tuyệt đối; startup fail nếu không.

### 3.4. Network

```mermaid
flowchart LR
    subgraph EDGE["openerp-edge (bridge)"]
        PROXY
        WEB
        BE
    end
    subgraph DATA["openerp-data (internal)"]
        BE2["backend"]
        PG
        RD
    end
    PROXY --> WEB
    PROXY --> BE
    BE --> PG
    BE --> RD
```

- `openerp-edge` có egress (ACME, SMTP nếu backend gọi trực tiếp); `openerp-data` `internal: true`.
- Backend có thể gọi SMTP khách qua edge; nếu SMTP nội bộ, cho phép network tương ứng qua `--smtp-host`.
- Không publish DB/Redis; proxy chặn `/api/v1/internal/*` từ ngoài.

## 4. Image on-prem và sửa lỗi build context

### 4.1. Backend image

**Vấn đề hiện tại:** [Dockerfile.backend](../../../../../deployments/docker/Dockerfile.backend) giả định context root có `.mvn/`, `pom.xml`, `src/`; repo root không có. Backend thật ở `src/backend`, không có `mvnw`/`.mvn`.

**Đề xuất:** `deployments/onprem/backend/Dockerfile.onprem`, build context `src/backend` (hoặc repo root với path rõ):

```dockerfile
# Ví dụ minh họa, không phải file cuối cùng.
# Build context: repo root (cần src/backend, plugins/, deployments/onprem/backend-bundle).
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY src/backend/pom.xml src/backend/pom.xml
COPY plugins/pom.xml plugins/pom.xml
COPY plugins/sdk plugins/sdk
COPY plugins/catalog plugins/catalog
COPY plugins/organization plugins/organization
COPY plugins/employee plugins/employee
COPY plugins/form plugins/form
COPY plugins/workflow plugins/workflow
COPY plugins/in-app-notification plugins/in-app-notification
COPY plugins/document-template plugins/document-template
COPY deployments/onprem/backend-bundle deployments/onprem/backend-bundle
RUN mvn -q -B -f src/backend/pom.xml -DskipTests package
RUN mvn -q -B -f plugins/pom.xml -DskipTests package
RUN mvn -q -B -f deployments/onprem/backend-bundle/pom.xml -DskipTests package \
    -Dquarkus.package.type=fast-jar -Dquarkus.profile=prod -Dopenerp.storage.provider=local

FROM eclipse-temurin:21-jre
RUN groupadd -r openerp && useradd -r -g openerp -u 10001 openerp
WORKDIR /app
COPY --from=build --chown=openerp:openerp /build/deployments/onprem/backend-bundle/target/quarkus-app/lib/ /app/lib/
COPY --from=build --chown=openerp:openerp /build/deployments/onprem/backend-bundle/target/quarkus-app/*.jar /app/
COPY --from=build --chown=openerp:openerp /build/deployments/onprem/backend-bundle/target/quarkus-app/app/ /app/app/
COPY --from=build --chown=openerp:openerp /build/deployments/onprem/backend-bundle/target/quarkus-app/quarkus/ /app/quarkus/
COPY --from=build --chown=openerp:openerp /build/deployments/onprem/backend-bundle/target/plugin-migrations/ /opt/openerp/plugin-migrations/
USER openerp
EXPOSE 8080
ENV JAVA_OPTS="-XX:MaxRAMPercentage=70 -XX:+UseG1GC -Dquarkus.http.host=0.0.0.0"
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar /app/quarkus-run.jar"]
```

- **Build context repo root**, không phải `src/backend`: distribution cần Core + plugin + module `deployments/onprem/backend-bundle`; context `src/backend` không thấy `plugins/`.
- Copy **toàn bộ `plugins/`** hoặc tối thiểu mọi module mà `plugins/pom.xml` liệt kê; nếu pom reactor trỏ module không được copy, Maven fail. Có thể tách `plugins/pom-onprem.xml` chỉ gồm default plugin để build gọn.
- `.dockerignore` root phải loại `target/`, `dist/`, `.angular/`, `node_modules/`, `logs/`, `.git/`, tránh copy nặng.
- Không copy Docker CLI/socket; image on-prem không cần deployer docker.
- `openerp.storage.provider=local` là build property; image SaaS giữ provider hiện hành.
- Plugin in-process: image build từ distribution module (xem DES-ARCH-002); Dockerfile on-prem copy output distribution + plugin migrations/UI assets.
- Build script mới `npm run build:onprem-images` (hoặc `node scripts/run.mjs build-onprem-images`) gọi đúng context/Dockerfile; không sửa `buildImages()` cũ cho SaaS.

### 4.2. Web image

**Vấn đề hiện tại:** [Dockerfile.web](../../../../../deployments/docker/Dockerfile.web) `COPY package*.json`, `npm ci`, `npm run build` tại root; root không có `package-lock.json`, `angular.json`, `src`; output `dist/openerp-web/browser` không khớp project `web` (`dist/web/browser`). Shared nằm ngoài `src/frontend/web`.

**Đề xuất:** `deployments/onprem/web/Dockerfile.onprem`, **build context repo root** (để thấy `src/frontend/shared` + `web` + `nginx.conf`):

```dockerfile
# Ví dụ minh họa; context repo root.
FROM node:22-alpine AS build
WORKDIR /app
COPY src/frontend/web/package.json src/frontend/web/package-lock.json ./src/frontend/web/
RUN cd src/frontend/web && npm ci --prefer-offline
COPY src/frontend/shared ./src/frontend/shared
COPY src/frontend/web ./src/frontend/web
WORKDIR /app/src/frontend/web
RUN npm run build -- --configuration production
# output thực tế: dist/web/browser (kiểm tra angular.json)

FROM nginxinc/nginx-unprivileged:1.27-alpine
COPY --from=build /app/src/frontend/web/dist/web/browser /usr/share/nginx/html
COPY deployments/onprem/web/nginx.conf /etc/nginx/conf.d/default.conf
EXPOSE 8080
```

- Kiểm tra `angular.json` outputPath của project `web`; nếu là `dist/web/browser`, copy đúng; nếu đổi, cập nhật Dockerfile và tài liệu.
- `@shared/*` path `../shared/*`; context repo root gồm `src/frontend/shared`; không dùng context `src/frontend` trừ khi copy `nginx.conf` vào context.
- `nginx.conf`: `location = /healthz { return 200; }`; `try_files $uri $uri/ /index.html`; security header; `client_max_body_size` phù hợp; `gzip`.
- Web không cần Node runtime; chỉ static.
- `.dockerignore` loại `src/frontend/*/node_modules`, `src/frontend/*/dist`, `src/frontend/*/.angular`.

### 4.3. Sửa build image production hiện tại

Đây là lỗi build độc lập với on-prem, phải sửa trước khi installer có thể đóng gói:

| Vấn đề | Sửa |
| :--- | :--- |
| `npm run build:images` dùng context repo root cho `Dockerfile.backend`; root không có `.mvn/`, `pom.xml`, `src/` | Đổi context sang `src/backend`; dùng image `maven:3.9-eclipse-temurin-21` + `mvn` (repo không có `mvnw`), hoặc bổ sung Maven Wrapper nếu muốn. `COPY pom.xml`, `COPY src`. |
| `Dockerfile.web` chạy `npm ci`/`npm run build` tại root; root không có `package-lock.json`/`angular.json`; shared ngoài `src/frontend/web` | Context repo root; `COPY src/frontend/web/package*.json`, `COPY src/frontend/web`, `COPY src/frontend/shared`; `npm ci` trong `src/frontend/web`; build project `web`. |
| `Dockerfile.web` copy `dist/openerp-web/browser`; project `web` không khai báo `outputPath`, mặc định `dist/web/browser` | Dùng `dist/web/browser` hoặc set `outputPath` tường minh trong `angular.json`; cập nhật Dockerfile + tài liệu. Không copy path không tồn tại. |
| `docker-compose.prod.yml` thiếu PostgreSQL/Redis/Kafka, secret, healthcheck, volume, proxy | Không tái sử dụng cho on-prem; tạo `docker-compose.onprem.yml`. Nếu vẫn dùng staging Docker, bổ sung service/secret hoặc ghi rõ không phải gói cài. |

- Cập nhật `scripts/run.mjs buildImages()` (hoặc thêm `buildOnpremImages()`) dùng đúng context/Dockerfile; QA chạy `npm run build:images` và `docker run` thử.
- Không sửa `Dockerfile.backend` theo hướng copy toàn repo root; giữ image SaaS gọn.
- `.dockerignore` root/`src/backend` phải loại `target/`, `node_modules/`, `dist/`, `.angular/`.

### 4.4. Proxy image

- Dùng image Caddy chính thức, pin digest; không build.
- `Caddyfile` render từ template:
  ```
  {
    email {$ACME_EMAIL}
    admin 127.0.0.1:2019
  }
  {$OPENERP_DOMAIN} {
    encode zstd gzip
    @internal path /api/v1/internal/*
    @plugin_internal path /api/v1/plugins/runtime/*/internal/*
    respond @internal 404
    respond @plugin_internal 404
    reverse_proxy /api/* backend:8080
    reverse_proxy /q/* backend:8080
    reverse_proxy * web:8080
    header {
      Strict-Transport-Security "max-age=31536000; includeSubDomains"  # chỉ khi HTTPS ổn định
      X-Content-Type-Options "nosniff"
      X-Frame-Options "DENY"
      Referrer-Policy "strict-origin-when-cross-origin"
    }
  }
  ```
- TLS mode:
  - `letsencrypt`: domain + port 80/443; Caddy tự cấp/gia hạn.
  - `self-signed`: site `https://{$OPENERP_DOMAIN}` + `tls internal`; cảnh báo.
  - `http`: `auto_https off` + site `http://{$OPENERP_DOMAIN}:80`; chỉ khi `--allow-http`.
- Redirect 301 HTTP→HTTPS do Caddy tự động khi `auto_https` bật.

## 5. Luồng cài đặt một lệnh

### 5.1. State machine

```mermaid
stateDiagram-v2
    [*] --> PREFLIGHT
    PREFLIGHT --> PLAN: pass
    PREFLIGHT --> FAILED: fail (exit 10-13)
    PLAN --> SECRETS
    SECRETS --> RENDER
    RENDER --> IMAGES
    IMAGES --> START_DATA
    START_DATA --> START_APP
    START_APP --> HEALTH
    HEALTH --> FIRST_RUN: ready
    HEALTH --> FAILED: fail (exit 50)
    FIRST_RUN --> FINALIZE: tenant/admin ready
    FIRST_RUN --> FAILED: fail (exit 60)
    FINALIZE --> [*]: exit 0
    FAILED --> [*]: state file + log
```

- State file `/var/lib/openerp/install-state.json`:
  ```json
  {
    "schema_version": 1,
    "bundle_version": "1.0.0",
    "bundle_digest": "sha256:<64-hex-digest>",
    "step": "FIRST_RUN",
    "started_at": "2026-12-07T02:00:00Z",
    "updated_at": "2026-12-07T02:08:00Z",
    "inputs": {"domain": "erp.example.com", "admin_email": "admin@example.com", "company_name": "Acme"},
    "exit_code": null
  }
  ```
  Không chứa secret/password.
- `--resume` đọc step, bỏ qua bước đã pass; nếu state thiếu/hỏng, chạy lại từ PREFLIGHT (idempotent).
- `--non-interactive` bắt buộc `--domain`, `--admin-email`, `--company-name`; thiếu → exit 10 với hướng dẫn.
- `--allow-http`, `--tls self-signed|letsencrypt|http`, `--data-dir`, `--bundle`, `--backend-port`.

### 5.2. Preflight

| Kiểm tra | Ngưỡng | Fail code | Hành vi |
| :--- | :--- | :--- | :--- |
| OS/arch | Ubuntu 22.04/24.04, Debian 12, x86_64 | 11 | In `ID/VERSION_ID`, hướng dẫn; không cài |
| Docker | ≥ 24 | 12 | `docker version`; hướng dẫn cài |
| Compose | ≥ 2.20 | 12 | `docker compose version` |
| Docker rootless | Không hỗ trợ v1 | 13 | `docker info`/socket path; hướng dẫn dùng rootful Docker |
| RAM | ≥ 8 GiB (warn < 16 GiB) | 13 | `free -b`; fail/warn |
| Disk | ≥ 40 GiB (warn < 60 GiB) | 13 | `df -B1`; fail |
| Port | 80/443/8080/5432/6379/9090 free | 13 | `ss -ltn`; chỉ rõ port/process; không kill |
| DNS/domain | resolve về IP host (nếu domain) | 13 | `getent hosts`; warn/fail tùy TLS mode |
| Clock skew | ≤ 5 phút | 13 | `date -u` + HTTP Date (online) |
| Tools | `openssl`, `python3`, `tar`, `gzip`, `sha256sum`, `ss` | 12 | fail + hướng dẫn |
| SELinux/AppArmor | không chặn volume | 13 | `getenforce`/`aa-status`; warn + runbook |
| Internet | online mode | 13 | `curl -I` registry; warn nếu offline nhưng có bundle |
| Secret dir | `/etc/openerp` ghi được, 0700 | 13 | fail |

- Preflight chạy **trước** khi tạo file/thay đổi hệ thống; chỉ ghi log/state.
- `--bundle` offline: kiểm tra `manifest.json`, `SHA256SUMS`; không cần internet.
- Kết quả in bảng `PASS/WARN/FAIL`; exit ngay nếu FAIL.

### 5.3. Secret generation

| Secret | Cách sinh | File | Quyền |
| :--- | :--- | :--- | :--- |
| JWT RSA | `openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048` | `secrets/jwt/privateKey.pem`, `publicKey.pem` | 0600/0644 |
| AES 32 byte | `openssl rand -base64 32` | `secrets/aes.key` | 0600 |
| DB password | `openssl rand -base64 32` URL-safe | `secrets/db_password` | 0600 |
| Redis password | `openssl rand -base64 32` | `secrets/redis_password` | 0600 |
| Bootstrap secret | `openssl rand -base64 48` | `secrets/bootstrap_secret` | 0600 |
| Plugin master key | `openssl rand -base64 32` | `secrets/plugin_master_key` | 0600 |
| Plugin fanout token | `openssl rand -base64 48` | `secrets/plugin_fanout_token` | 0600 |
| Plugin mTLS CA/server/client | `openssl req`/`x509` | `secrets/plugin-mtls/*` | 0600 |
| document-template HMAC/verify/secret | `openssl rand -hex 32` | `secrets/doctpl/*` | 0600 |
| Backup key | `openssl rand -hex 32` ×2 | `/etc/openerp/backup.key` | 0600 root |
| Setup token | `openssl rand -base64 32` | `secrets/setup_token` (xóa sau dùng) | 0600 |
| Admin password | `openssl rand -base64 24` + policy | `secrets/initial_admin_password` | 0600 |

- `secrets/` 0700 root; file 0600; không in giá trị; chỉ in đường dẫn.
- `plugin_fanout_token` mount read-only; distribution map cùng secret cho `openerp.plugin.fanout.token` và alias `plugin.fanout.token`. Thiếu key không làm app fail-start: event publishing tắt và internal auth deny fail-closed (ADR-S20-002 D-07); không hardcode default/dev secret.
- **Quyền đọc:** file mà backend phải đọc (JWT private, AES, DB/Redis password, bootstrap secret, plugin master key, plugin mTLS, doctpl, setup token) `chown 10001:10001` + `0600` hoặc group `openerp` 0640; `publicKey.pem` 0644; `backup.key` và `initial_admin_password` **root-only 0600**, không mount vào backend. Thư mục `secrets/` 0700 root; bind mount read-only.
- Setup token dùng cho wizard; installer ghi `secrets/setup_token` (owner 10001), mount read-only vào backend qua `OPENERP_SETUP_TOKEN_FILE`; `DeploymentStateService` hash SHA-256 vào `deployment_settings.setup_token_hash` lúc startup (chỉ khi first-run chưa xong), không lưu plaintext; installer xóa file sau first-run thành công.
- `initial_admin_password` giữ root 0600 đến khi admin đổi mật khẩu; runbook yêu cầu xóa sau lần đăng nhập đầu; không in giá trị ra log.
- Secret denylist check sau render: fail nếu thấy `openerp_dev_password`, `openerp_redis_password`, `changeit`, `openerp-doctpl-dev-`, `dev-fanout-token`, `openerp/openerp`.
- `secret rotate` backup trước, rotate, restart; JWT rotate yêu cầu đăng nhập lại; ghi runbook.

### 5.4. Render config

- Template `.env.template` + `docker-compose.onprem.override.yml.template`.
- Render:
  ```
  OPENERP_DEPLOYMENT_MODE=SINGLE_COMPANY
  OPENERP_DOMAIN=erp.example.com
  OPENERP_FRONTEND_URL=https://erp.example.com
  OPENERP_CORS_ORIGINS=https://erp.example.com
  QUARKUS_HTTP_PROXY_TRUSTED_PROXIES=172.16.0.0/12
  OPENERP_BACKEND_IMAGE=openerp-backend-onprem:<version>@sha256:<64-hex-digest>
  OPENERP_WEB_IMAGE=openerp-web:<version>@sha256:<64-hex-digest>
  OPENERP_DATA_DIR=/var/lib/openerp
  OPENERP_SECRETS_DIR=/etc/openerp/secrets
  OPENERP_BACKUP_DIR=/var/backups/openerp
  OPENERP_PLUGIN_RUNTIME_MODE=inprocess
  OPENERP_MIGRATION_ALLOWED=true
  OPENERP_BUNDLE_VERSION=<version>
  OPENERP_BUNDLE_DIGEST=sha256:<64-hex-digest>
  ```
- Secret lấy từ file (`*_FILE`) hoặc `env_file`; không đưa giá trị vào compose.
- `docker compose config` validate; lưu `rendered-<timestamp>.yml` đã redact vào `/var/lib/openerp/config/`.

### 5.5. Image pull/load

- Online: `docker pull <image>@sha256:<digest>`; retry 3; verify `docker image inspect` digest; fail `IMAGE_DIGEST_MISMATCH`.
- Offline:
  1. Verify `SHA256SUMS` bằng `sha256sum -c --strict`.
  2. Đọc `manifest.json`, kiểm tra đủ 5 image.
  3. `docker load -i images/<file>.tar` từng image; verify image ID/digest.
  4. Thiếu/sai → exit 20, liệt kê image thiếu; không tạo container.
- `pull_policy: never` cho offline; không gọi registry.
- Bundle ≤ 8 GiB nén; kiểm tra `df` trước load (cần ≥ 2× bundle).

### 5.6. Start và health-gate

1. `docker compose up -d postgres redis`; wait `pg_isready` + `PONG` (timeout 120s).
2. `docker compose up -d backend`; wait `/q/health/ready` 200 (timeout 180s). Nếu timeout → logs 200 dòng, exit 50.
3. `docker compose up -d web proxy`; wait web `/healthz` 200, proxy HTTPS 200/redirect.
4. Kiểm tra plugin in-process inventory qua `/api/v1/plugins/inprocess/inventory` (sau first-run) hoặc `/q/health/ready`.
5. Ghi `docker ps`, `docker stats --no-stream`, `df` vào log cài đặt.

### 5.7. First-run

- Installer gọi loopback:
  ```
  curl -fsS -X POST http://127.0.0.1:8080/api/v1/setup/first-run \
    -H "Content-Type: application/json" \
    -H "X-OPENERP-BOOTSTRAP-SECRET: $(cat /etc/openerp/secrets/bootstrap_secret)" \
    -H "Idempotency-Key: $(uuid)" \
    -d '{"company_name":"Acme","company_slug":"acme","admin_email":"admin@example.com","admin_full_name":"Acme Admin","admin_password":"<from-file>"}'
  ```
- Password đọc từ file, không đưa vào process list/command history; dùng `curl --data @file` hoặc env.
- Poll `GET /api/v1/setup/status` mỗi 3s, timeout 300s; `state=READY` khi default plugin ACTIVE.
- Nếu `plugins_pending=true`, retry `POST /api/v1/setup/plugins/retry` (internal) hoặc chờ; không in success.
- In thông tin: URL, admin email, đường dẫn password file, lệnh `doctor/backup`, version/digest; **không in secret**.
- Xóa `secrets/setup_token` sau first-run thành công; giữ `initial_admin_password` 0600 theo runbook.
- Ghi `/var/lib/openerp/install-state.json` `FINALIZE`; exit 0.

### 5.8. Exit code

| Code | Ý nghĩa | Hành động |
| ---: | :--- | :--- |
| 0 | Thành công | In thông tin truy cập |
| 10 | Preflight fail | Sửa môi trường; chạy lại |
| 11 | OS/arch unsupported | Dùng Ubuntu/Debian x86_64 |
| 12 | Docker/Compose/tool thiếu | Cài theo hướng dẫn |
| 13 | RAM/disk/port/DNS/clock | Sửa; `--resume` |
| 20 | Bundle/image verify/load | Kiểm tra bundle/checksum |
| 30 | Render config | Xem log; `--resume` |
| 40 | Start container | `docker compose logs` |
| 50 | Health-gate | Xem log; `--resume` |
| 60 | First-run | Xem API error; `--resume` |
| 70 | Secret | Kiểm tra quyền/dung lượng |
| 80 | Backup/restore/upgrade | Xem incident log |
| 90 | Unexpected | Gửi `doctor --bundle` |

## 6. Offline bundle

### 6.1. Cấu trúc

```
openerp-onprem-bundle-<version>.tar.gz
  manifest.json
  SHA256SUMS
  bundle.json
  images/backend.tar
  images/web.tar
  images/proxy.tar
  images/postgres.tar
  images/redis.tar
  compose/docker-compose.onprem.yml
  compose/docker-compose.onprem.override.yml.template
  compose/Caddyfile.template
  installer/openerp-onprem
  installer/lib/
  plugins/migrations/<plugin>/*.sql
  docs/deployment_guide.md
  docs/operator_runbook.md
```

### 6.2. Manifest

```json
{
  "schema_version": 1,
  "bundle_version": "1.0.0",
  "app_version": "1.0.0",
  "core_version": "1.0.0",
  "flyway_max_version": "10.3.2",
  "created_at": "2026-12-07T00:00:00Z",
  "images": [
    {"name": "openerp-backend-onprem", "tag": "1.0.0", "digest": "sha256:<64-hex-digest>", "file": "images/backend.tar", "sha256": "<64-hex>", "size": 123},
    {"name": "openerp-web", "tag": "1.0.0", "digest": "sha256:<64-hex-digest>", "file": "images/web.tar", "sha256": "<64-hex>", "size": 123}
  ],
  "plugins": [
    {
      "key": "catalog",
      "version": "1.0.10",
      "jar_sha256": "<64-hex>",
      "manifest_sha256": "<64-hex>",
      "migrations_sha256": "<64-hex>",
      "default": true,
      "distribution": {"type": "IN_PROCESS"}
    }
  ]
}
```

- `SHA256SUMS` phủ mọi file (image tar, compose, installer, migrations, docs).
- `plugins[].manifest_sha256`/`migrations_sha256` bắt buộc; `OnpremPluginCatalogSeeder` verify trước upsert, sai fail `PLUGIN_MANIFEST_CHECKSUM_MISMATCH` (ADR-S20-002 D-05).
- Không chứa absolute path máy build; không chứa secret.
- Tổng nén ≤ 8 GiB; QA đo `du -sh` và `tar -tzf | wc -l`.

### 6.3. Kiểm tra trước load

1. `sha256sum -c SHA256SUMS --strict` → fail exit 20 nếu lệch.
2. Parse manifest; kiểm tra đủ `backend, web, proxy, postgres, redis`; thiếu → liệt kê, exit 20.
3. Kiểm tra `bundle_version`/`flyway_max_version` tương thích; nếu upgrade, target ≥ current DB.
4. Kiểm tra dung lượng; `docker load`; verify image ID; `docker compose config`.

## 7. Backup / restore / upgrade / maintenance (runtime)

### 7.1. Maintenance mode

- `openerp-onprem maintenance on --reason upgrade`: proxy trả 503 + `Retry-After: 60`; backend readiness = `DOWN`/`maintenance`; UI hiển thị trang bảo trì.
- `maintenance off` sau health/smoke.
- Không dùng modal; trang bảo trì là route tĩnh hoặc proxy response.

### 7.2. Backup runtime

- `backup --kind daily|weekly|manual|pre_upgrade|pre_restore`:
  1. Preflight disk ≥ 1.2× dự kiến; key file.
  2. `pg_dump -Fc` DB chính + dedicated; `pg_dumpall --roles-only`.
  3. Tar volume (online hoặc quiesce).
  4. Tar secret; mã hóa lớp trong.
  5. Tạo manifest/SHA256; mã hóa outer + HMAC; verify; ghi `backup_runs` qua `POST /api/v1/internal/ops/runs` (bootstrap secret).
- `--quiesce`: maintenance on + stop backend/web; backup; start; maintenance off.
- Retention 7 daily + 4 weekly; không xóa pre_upgrade/pre_restore gần nhất.

### 7.3. Restore runtime

- Verify HMAC → decrypt → verify SHA256 → version → pre-restore backup → stop → restore secret/roles/DB/volume → start → health/smoke → exit.
- Chi tiết contract tại [DES-DB-S20-001](../db/01_DES-DB-S20-001_single_tenant_seed_migration_backup.md) mục 6 và [ADR-S20-003](../../05_solutions/04_ADR-S20-003_backup_restore_upgrade_migration_guard.md).

### 7.4. Upgrade runtime

- `upgrade --bundle`:
  1. Preflight/version/disk.
  2. Backup `pre_upgrade --quiesce`.
  3. Maintenance on.
  4. Load image mới; `OPENERP_MIGRATION_ALLOWED=true`; start backend; Flyway guard; health.
  5. Smoke; start web/proxy; maintenance off; ghi `upgrade_runs.SUCCESS` qua `POST /api/v1/internal/ops/runs`.
- Rollback: stop; image cũ; restore backup + volume; start; health; incident log; exit 80.

### 7.5. Diagnostics runtime

- `doctor --bundle`: collect version/health/containers/resources/migrations/plugins/logs/config/backups/TLS; redact; tar.gz ≤10MB; `manifest.json` + `SHA256SUMS`.
- Không gọi API tenant; dùng loopback/internal + docker CLI.

## 8. Failure modes

| Mã | Tình huống | Phát hiện | Hành vi | Exit |
| :--- | :--- | :--- | :--- | ---: |
| F-01 | Docker/Compose thiếu | preflight | Dừng trước khi thay đổi | 12 |
| F-02 | Port bận | preflight | Báo port/process; không kill | 13 |
| F-03 | Disk thấp | preflight/backup | Dừng; không tạo archive cụt | 13/80 |
| F-04 | Bundle thiếu image | verify manifest | Liệt kê; không `docker load` | 20 |
| F-05 | Image digest sai | verify | Dừng | 20 |
| F-06 | Config render lỗi | `docker compose config` | Dừng; log | 30 |
| F-07 | Backend không ready | health timeout | Logs; dừng | 50 |
| F-08 | First-run trùng | API idempotent | Trả existing; không tạo mới | 0 |
| F-09 | Plugin provisioning fail | setup/status | `plugins_pending`; retry; không in success | 60 |
| F-10 | Migration DB > app | guard | Fail startup; không downgrade | 50 |
| F-11 | Upgrade fail | health/smoke | Rollback image+backup; incident | 80 |
| F-12 | Archive hỏng | HMAC/SHA | Fail trước ghi | 81 |
| F-13 | Restore version mismatch | manifest | Fail trước ghi | 82 |
| F-14 | Secret mất | startup/health | Fail rõ; runbook restore | 50/70 |
| F-15 | TLS fail | proxy/doctor | Self-signed có cảnh báo hoặc dừng; không fallback im lặng | 13/50 |
| F-16 | SELinux chặn volume | preflight/health | Cảnh báo + runbook `chcon`/`:z` | 13 |

## 9. Điểm kiểm chứng cho QA

| Mã | Kiểm | Bằng chứng |
| :--- | :--- | :--- |
| C-01 | Cài online một lệnh | Log, `time`, `docker ps`, URL |
| C-02 | Cài offline | Máy không route internet; log; `curl` outbound fail |
| C-03 | Preflight fail từng mục | Port bận/disk thấp/Docker cũ; exit code |
| C-04 | Resume sau lỗi | Kill giữa bước; chạy `--resume`; không trùng |
| C-05 | Health-gate | `/q/health/ready` 200; container healthy 10 phút |
| C-06 | RAM/disk | `docker stats` ×10; `memory.peak`; `df`; `free` |
| C-07 | Storage bền | Upload file; down/up; tải lại; checksum |
| C-08 | TLS | Browser redirect/cert; self-signed; HTTP opt-in |
| C-09 | Backup/restore | Archive; sửa byte; restore máy sạch; checksum |
| C-10 | Upgrade/rollback | N-1→N; migration fail cố ý; rollback; RTO |
| C-11 | Doctor | ≤10MB; không secret/PII; có log/migration |
| C-12 | Không container cấm | `docker ps` chỉ 4–5; không plugin |

## 10. Đã kiểm chứng / Chưa kiểm chứng

- **Đã kiểm chứng:** compose hiện trạng, prod compose thiếu service, Dockerfile lệch context, image/plugin runtime hiện tại, health endpoint, storage property, migration count, TASK-560.
- **Chưa kiểm chứng:** build image on-prem thật; Caddy TLS/ACME trên VM; resource limit thật; `read_only` + volume quyền; healthcheck timing; offline bundle `docker load`; maintenance mode; backup/restore/upgrade runtime; SELinux/AppArmor.
- **Điều kiện:** spike S1–S7 tại ADR-002/003; QA VM sạch.

## 11. Lịch sử

| Phiên bản | Ngày | Thay đổi | Người review/phê duyệt và nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-07 | Thiết kế topology 4–5 container, compose/volume/network/health/resource, image on-prem và sửa build context, installer state machine/preflight/secret/render/first-run, offline bundle, backup/restore/upgrade runtime, failure mode, QA checkpoints | `sdlc-architect`, Self-reviewed; reviewer/PM Pending; chưa Approved |
| 1.1 | 2026-12-07 | Đồng bộ ADR-S20-002 1.1: thêm secret `plugin_fanout_token` (D-07) và manifest plugin `manifest_sha256`/`migrations_sha256`/`distribution.type` cho seeder checksum (D-05); không đổi topology/installer | `sdlc-architect`, Self-reviewed; reviewer kỹ thuật độc lập/PM Pending; chưa Approved |
