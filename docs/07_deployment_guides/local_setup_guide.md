# Hướng Dẫn Cài Đặt & Chạy Môi Trường Local Development

Tài liệu này hướng dẫn chi tiết cách thiết lập môi trường phát triển cục bộ cho toàn bộ dự án `open-erp` với cơ chế **tối ưu tài nguyên máy trạm (Minimal Footprint)**.

> **Cập nhật Sprint 22 (2026-12-17 — Modular Monolith SME):** theo [ADR-S22-001](../sprints/sprint_22_modular_monolith/05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md) 1.0 + chỉ thị người dùng 2026-12-17, mặc định SME gồm **4 container** (`postgres-primary`, `redis`, `backend`, `web`) chạy bằng **một lệnh `npm run sme:up` (alias `make up`)**; dịch vụ nặng (`kafka`, `mongodb`, `minio`, `mailpit`, `registry`, `vault`, `clamav`, `postgres-replica`, `pgbouncer`, `proxy`/TLS) chỉ nằm ở `docker-compose.extras.yml` theo profile tùy chọn. `npm run infra` vẫn chỉ dậy PostgreSQL + Redis cho dev. Không còn plugin container/gateway/gRPC/runtime; UI 10 module build cùng một web dist. Các lệnh `sme:*` đã kiểm chứng thật tại `TR-S22-001` 1.3 (QA PASS; PM `REV-S22-001` 1.1 PASS — đủ điều kiện đóng Sprint; `npm run sme:up` trên volume sạch exit 0/218s, 4/4 healthy, `sme:doctor` 13/13).

---

## 1. Yêu Cầu Cài Đặt Ban Đầu (Prerequisites)
- **Hệ điều hành**: Windows 11 / macOS / Linux.
- **Docker & Docker Compose**: Docker Desktop phiên bản mới nhất.
- **Java**: Eclipse Temurin hoặc OpenJDK version **21+ LTS**.
- **Node.js**: Node.js v22.x LTS và npm v10+.
- **Công cụ dòng lệnh**:
  - `git`
  - `make` (trên Windows có thể dùng Git Bash hoặc cài qua Chocolatey `choco install make`).

---

## 2. Chiến Lược Tiết Kiệm Tài Nguyên (Minimal Service Footprint)

Do tài nguyên máy trạm của lập trình viên có hạn, dự án cấu hình phân tầng dịch vụ qua **Docker Compose Profiles**; mặc định SME chỉ cần PostgreSQL + Redis (+ backend + web khi chạy cụm SME):

| Chế Độ | Lệnh Khởi Chạy | Dịch Vụ Khởi Chạy | Mức Chiếm Dụng RAM (ước tính) | Trường Hợp Sử Dụng |
| :--- | :--- | :--- | :--- | :--- |
| **SME mặc định (4 container)** | `npm run sme:up` / `make up` | **postgres-primary + redis + backend + web** | Theo mục tiêu NFR ≤ 4 GB (đo thực tế tại TR) | Cụm SME đầy đủ, 1 lệnh, web `http://localhost:8080` |
| **Dev tối thiểu** | `npm run infra` | **PostgreSQL Primary + Redis** | **~300 MB** | Dev chức năng Core/module, test backend, Web và Mobile |
| **Kafka Profile (extras)** | `npm run infra:kafka` | Tối thiểu + Kafka (KRaft) + Kafka UI | ~1.5 GB | Chỉ khi thử nghiệm tích hợp sự kiện ngoài (không bắt buộc) |
| **MongoDB Profile (extras)** | `npm run infra:mongo` | Tối thiểu + MongoDB Replica-Set | ~800 MB | Chỉ khi cần thử nghiệm (không bắt buộc) |
| **Storage Profile (extras)** | `npm run infra:storage` | Tối thiểu + MinIO S3 Object Storage | ~600 MB | Chỉ khi cần thay LocalObjectStorage |
| **Mail Profile (extras)** | `npm run infra:mail` | Tối thiểu + Mailpit SMTP Testing | ~350 MB | Dev/test gửi email thông báo, xác nhận tài khoản |
| **Full Profile (extras)** | `npm run infra:full` | Các dịch vụ extras | **~6 - 8 GB** | Máy cấu hình mạnh, chỉ khi thử nghiệm; không nằm trong luồng mặc định |

---

## 3. Khởi Động Hạ Tầng

### 3.1. Chạy Dịch Vụ Tối Thiểu (Khuyến Nghị Mặc Định cho dev)
```bash
# Từ thư mục gốc dự án (đa nền tảng Windows/macOS/Linux)
npm run infra

# Hoặc dùng Makefile (Unix/Git Bash)
make infra

# Hoặc dùng runner Node trực tiếp
node scripts/run.mjs infra
```

### 3.2. Chạy Cụm SME 4 Container (Một Lệnh — kiến trúc Modular Monolith)

```bash
# Build image (context repo root) + dậy 4 container, chờ healthy, in URL
npm run sme:up          # node scripts/sme/up.mjs
make up                 # alias

# Trạng thái / log / dừng
npm run sme:status
npm run sme:logs
npm run sme:down
```

- Container: `postgres-primary` (`postgres:16-alpine`, volume `openerp-pgdata`), `redis` (`redis:7.2-alpine`, volume `openerp-redisdata`), `backend` (fast-jar monolith `deployments/docker/Dockerfile.backend`, HTTP 8080 nội bộ, healthcheck `/q/health/ready`, volume `openerp-storage`), `web` (`deployments/docker/Dockerfile.web`, nginx serve một web dist + 10 module tĩnh `/modules/<key>/main.js` + proxy `/api/` tới `backend:8080`, `/healthz`, map `${OPENERP_HTTP_PORT:-8080}:8080`).
- Truy cập web: `http://localhost:8080` (đổi cổng bằng `OPENERP_HTTP_PORT`; backend host map `http://localhost:8088`, health `GET /q/health/ready`). Không có `plugin-gateway`, không plugin container, không cần Kafka/MongoDB/MinIO/read-replica/PgBouncer/ClamAV/registry/Vault.
- **First-run (lần đầu):** `.env` do `up.mjs` sinh (gitignored, không in log) có `OPENERP_DEPLOYMENT_MODE=SINGLE_COMPANY` và `OPENERP_BOOTSTRAP_SECRET` (48 hex). Mở `http://localhost:8080/setup`, nhập bootstrap secret đọc từ biến này trong `.env` (không chia sẻ giá trị), tạo doanh nghiệp + `TENANT_ADMIN` → `/api/v1/setup/status` READY 10/10 module; hoặc gọi `POST /api/v1/setup/first-run` kèm header `X-OPENERP-BOOTSTRAP-SECRET`. Secret sai trả 401 `SETUP_BOOTSTRAP_SECRET_INVALID`.
- Vận hành SME: `npm run sme:doctor` (kiểm 4 container, health, DB/Redis; không in secret), `npm run sme:backup` (`pg_dump -Fc` + sha256), `npm run sme:restore`, `npm run sme:migrate-legacy` (dry-run/apply/verify/rollback dữ liệu `tenant_<id8>_<plugin>` sang schema `public`; backup bắt buộc trước apply; không drop schema cũ).
- Direct chunk build: `npm run web:build` → `scripts/build-web-sme.mjs` tạo `dist/web/browser/index.html`, `i18n/{vi,en}.json`, 10 `modules/<key>/main.js` (không ghi vào `plugins/*/src/main/resources/META-INF/resources`).
- **Trạng thái kiểm chứng (TR-S22-001 1.3):** `npm run sme:up` volume Postgres sạch **exit 0 (218s), 4/4 healthy**, `sme:status` yes, `sme:doctor` **13/13 PASS**; Flyway 79 → `v12.12.0` + 5 role control-plane; `/q/health/ready` 200 UP (DB primary/read + Redis); backup→restore 155 bảng/818 dòng khớp nguồn + negative `TARGET_NOT_EMPTY`; RAM limits 3,375 GiB ≤ 4 GB / RSS steady ~581,4 MiB; cold boot app 134,280s / healthy ≤145,3s (advisory > 60s/120s trên máy dev Windows/Docker Desktop), warm restart 9,874s. Backend compose set `DOCTPL_STORAGE_DIR`/`FORM_FILES_STORAGE_DIR` trên volume `openerp-storage` và tạo thư mục trong Dockerfile.backend.

### 3.3. Chạy Thêm Dịch Vụ Nặng Theo Nhu Cầu (extras tùy chọn)

```bash
# Các dịch vụ dưới đây nằm trong docker-compose.extras.yml (profile tùy chọn)
npm run infra:kafka       # Kafka (KRaft) + Kafka UI — chỉ khi thử nghiệm ngoài monolith
npm run infra:mongo       # MongoDB Replica-Set — không bắt buộc
npm run infra:storage     # MinIO S3 — chỉ khi override storage provider=minio
npm run infra:mail        # Mailpit SMTP Testing — khi cần email thật local
npm run infra:full        # Toàn bộ extras (RAM >= 16GB, không khuyến nghị cho luồng chính)
npm run infra:ps
npm run infra:down
```

### 3.4. Danh Mục Cổng & Tài Khoản Cục Bộ:
- **PostgreSQL Primary (Mặc định)**: `localhost:5432` (User: `openerp`, Pass: `openerp_dev_password`, DB: `openerp_dev`; DB test `openerp_test`, read `openerp_read` khi dùng `npm run infra`)
- **Redis Cache (Mặc định)**: `localhost:6379` (Pass: `openerp_redis_password`)
- **Web SME**: `http://localhost:8080` (container `web`; backend nội bộ 8080; host map `http://localhost:8088`); DB `openerp` user/password đọc từ `.env` gitignored (sinh tự động bởi `sme:up`, không phải mật khẩu dev cũ `openerp_dev_password`)
- **PostgreSQL Replica (Extras, on-demand)**: `localhost:5433`
- **MongoDB Replica-Set (Extras, on-demand)**: `localhost:27017` (rs0)
- **Apache Kafka (Extras, on-demand)**: `localhost:9092`
- **Kafka Web Console (Extras, on-demand)**: `http://localhost:8085`
- **MinIO S3 Console (Extras, on-demand)**: `http://localhost:9001` (User: `openerp_minio_admin`, Pass: `openerp_minio_password`)
- **Mailpit SMTP Web (Extras, on-demand)**: `http://localhost:8025`

### 3.5. Khởi Động Nhanh Dev Từ Thư Mục Gốc (Đa Nền Tảng)
Từ thư mục gốc dự án chạy 1 lệnh:
```bash
npm run dev
```
Lệnh này **build và chạy môi trường dev trong Docker** (không chạy Java/Angular dev server trên host):
1. `predev` sinh khóa JWT dev nếu chưa có.
2. Docker Compose profile `dev` build + chạy: PostgreSQL Primary, Redis, backend monolith (`backend-dev`, :8088 — Sprint 22 gộp Core + 10 module in-process), web Angular (`web-dev`, :4200), mobile Ionic (`mobile-dev`, :8100). Không còn `catalog-system-dev`/plugin container nằm trong luồng mặc định (Sprint 22 đang chuyển đổi W3/W7/W9).
3. Module UI build cùng pipeline web (`scripts/build-web-sme.mjs`) thành bundle tĩnh `/modules/<key>/main.js` — không còn plugin image/`plugin_versions.distribution.image_ref`/`/plugins-runtime/*`.
4. Web container dùng `proxy.docker.conf.json` để gọi backend qua `http://backend-dev:8080`.
5. Manifest UI lấy từ `GET /api/v1/modules/ui-manifest` (nguồn `ModuleRegistry`); route `/apps/:moduleKey`; nếu giao diện dev chưa đồng bộ sau chuyển đổi, ghi nhận trong item Sprint 22 (không tự sửa code ngoài scope).

Dừng toàn bộ môi trường dev:
```bash
npm run dev:stop
```

Xem log:
```bash
npm run dev:docker:logs          # backend + web + mobile dev containers (không còn plugin container)
docker compose --profile dev ps  # trạng thái
```

Chạy TOÀN BỘ hạ tầng extras (Kafka, MongoDB, MinIO, PostgreSQL replica, Mailpit — cần RAM ≥ 8GB, không khuyến nghị cho luồng chính) kèm ứng dụng:
```bash
npm run dev:full
```

Hoặc chạy từng phần (đều qua Docker):
```bash
npm run infra          # Docker infra tối thiểu (PostgreSQL + Redis)
npm run infra:mail     # Docker infra + Mailpit (extras)
npm run backend        # backend monolith container (port 8088)
npm run web            # web Angular container (port 4200)
npm run mobile         # Ionic dev server container (port 8100)
```

> **Lưu ý Java 25**: Quarkus 3.15 + ByteBuddy cần flag `-Dnet.bytebuddy.experimental=true`. Với Docker-only, flag nằm trong image/backend container; không cần set thủ công trên host.

### 3.6. Bootstrap Khóa JWT (Bắt Buộc Cho Fresh Clone)
Cặp khóa `privateKey.pem` / `publicKey.pem` **bị gitignore** (không bao giờ commit khóa bí mật), nên sau khi clone cần sinh khóa cho local:
```bash
npm run keys:jwt
```
- Script sinh RSA 2048 (private PKCS#8 + public SPKI) vào `src/backend/src/main/resources/` và `src/backend/src/test/resources/`.
- Tự động chạy khi thiếu khóa qua `npm run backend` / `npm run dev`.
- Tùy chọn: `--force` để ghi đè, `--out <dir>` để sinh vào thư mục khác.
- Với Staging/Production, khóa phải được cấp qua Secret Manager và mount vào container (không dùng khóa dev).

---

## 4. Chạy Ứng Dụng Trong Chế Độ Phát Triển (Live-Coding)

### 4.1. Chạy Backend Quarkus (Docker, Java 21+)
```bash
npm run backend
# Hoặc: docker compose --profile dev up -d backend-dev
```
- Endpoint Backend: `http://localhost:8088`
- Quarkus Dev UI: `http://localhost:8088/q/dev/`
- Log: `docker compose --profile dev logs -f backend-dev`

### 4.2. Chạy Web Desktop (Angular 22, Docker)
```bash
npm run web
# Hoặc: docker compose --profile dev up -d web-dev
```
- Truy cập trình duyệt: `http://localhost:4200`
- Log: `docker compose --profile dev logs -f web-dev`
- Source web + shared được mount vào container; sửa file sẽ tự rebuild (polling 2s).

### 4.3. Chạy Mobile App (Ionic 8 + Angular, Docker)
```bash
npm run mobile
# Hoặc: docker compose --profile dev up -d mobile-dev
```
- Truy cập trình duyệt: `http://localhost:8100`
- Log: `docker compose --profile dev logs -f mobile-dev`

### 4.4. Chạy Automated Test Backend (DB riêng `openerp_test`)
```bash
npm run backend:test
# Hoặc: mvn -f src/backend/pom.xml test (Sprint 22: test monolith Core + 10 module)
# Nếu thay đổi module lib: mvn -f plugins/pom.xml -DskipTests install trước
```
- Test chạy trên PostgreSQL thật + Redis thật (DB index 1), **không dùng H2**; test RLS dùng role `openerp_app` với GUC tenant; không mock repo cho luồng chính.
- Database `openerp_test` được tạo tự động bởi `npm run infra` / `npm run dev` (hoặc script `docker/postgres/init/01-create-test-database.sql` khi khởi tạo volume mới) — dữ liệu trên `openerp_dev` không bị ảnh hưởng.

### 4.5. E2E plugin CLI (LỊCH SỬ — Superseded)

> **Superseded từ 2026-12-17 (ADR-S22-001 1.0):** `npm run e2e:plugin`/`scripts/e2e/plugin-cli-e2e.mjs` thuộc mô hình plugin container/CLI cũ; script và plugin lifecycle bị xóa/dọn ở W3/W9. Mô hình hiện hành không có plugin install/container/schema `tenant_*`; module là in-process. KHÔNG chạy E2E này để kiểm chứng Sprint 22. Luồng kiểm chứng monolith: build một artifact + `npm run web:build` + `npm run sme:up` + `npm run sme:doctor` + `npm run sme:migrate-legacy` (xem mục 3.2; trạng thái tại `TR-S22-001`). Đoạn mô tả dưới đây giữ nguyên làm lịch sử Sprint 03/06/20/21.

Script `scripts/e2e/plugin-cli-e2e.mjs` (lịch sử) sẽ:
1. Đảm bảo PostgreSQL/Redis chạy trên network `openerp-net` và backend tại `:8088` (tự khởi chạy `mvn quarkus:dev` nếu chưa có).
2. Đăng ký tenant + platform admin (seed dev-only) qua API thật.
3. Dùng `@open-erp/cli` tạo plugin `e2e-sample` (packaging=bundle) và build `dist/plugin-backend.jar` + `dist/bundle.zip`.
4. Kênh JAR bundle: tạo catalog → upload artifact → đăng ký version → publish → cấp entitlement.
5. Tenant cài plugin → backend build image **ngoài transaction** → deploy/tái sử dụng **container dùng chung theo (plugin, version, scope)**; gọi bootstrap tenant qua endpoint nội bộ.
6. Verify: container `Running` + log `Listening on`, schema `tenant_<short>_e2e_sample` + bảng `plg_sample_items`, ledger `ACTIVE|1.0.0`.
7. Uninstall (giữ schema/dữ liệu) trừ khi dùng `--keep`.

Bằng chứng lịch sử mỗi lần chạy: `docs/sprints/sprint_03_plugin_manager/08_testing/evidence/TASK-344_cli_bundle_install_e2e_<date>.txt`; log chi tiết: `logs/e2e-run.log`, backend: `logs/e2e/backend.log`.

---

## 5. Dừng & Giải Phóng Tài Nguyên
Sau khi hoàn thành phiên làm việc, luôn chạy lệnh sau để giải phóng RAM cho máy trạm:
```bash
npm run dev:stop
# Hoặc chỉ dừng hạ tầng tối thiểu:
npm run infra:down
```

---

## 6. Cấu Hình Platform Super Admin, Jobs Nền & CLI Quản Trị (Sprint 02)

### 6.1. Biến môi trường & cấu hình Quarkus

| Cấu hình | Biến môi trường | Mặc định | Mô tả |
| :--- | :--- | :--- | :--- |
| `openerp.platform.bootstrap-secret` | `OPENERP_ADMIN_BOOTSTRAP_SECRET` | (trống) | Secret bắt buộc để bootstrap first-run và chạy Offline CLI. Thiếu/sai → bootstrap **bỏ qua an toàn** + log `WARN` (không sập ứng dụng). **Không hardcode giá trị thật vào repo.** |
| `openerp.platform.bootstrap-emails` | `OPENERP_PLATFORM_BOOTSTRAP_EMAILS` | (trống) | CSV email được cấp `SUPER_ADMIN` khi hệ thống **không còn SUPER_ADMIN `ACTIVE`**. Bootstrap idempotent: email đã tồn tại → nâng cấp tài khoản hiện hữu, không tạo trùng; tài khoản tạo mới có `must_change_password = true` + `two_factor_required = true`. |
| `openerp.platform.plugin-catalog` | `OPENERP_PLATFORM_PLUGIN_CATALOG` | (đã bỏ — lịch sử) | Thuộc plugin catalog cũ; từ Sprint 22 danh mục module do `ModuleRegistry` tĩnh cung cấp qua `/api/v1/modules`, `/api/v1/platform/modules` (không dùng `plugin_*`). |
| `openerp.frontend.url` | `OPENERP_FRONTEND_URL` | local `http://localhost:4200`; `%prod` `https://openerp.9ms.io.vn` | URL frontend dùng trong email (xác thực, đặt lại mật khẩu, lời mời). Không hardcode URL trong mã nguồn. |
| `openerp.platform.impersonation-ttl-seconds` | `OPENERP_PLATFORM_IMPERSONATION_TTL_SECONDS` | `1800` | TTL tối đa phiên Impersonation (giây), không có refresh token. |
| `openerp.platform.deletion-grace-days` | `OPENERP_PLATFORM_DELETION_GRACE_DAYS` | `30` | Số ngày ân hạn trước khi tenant `PENDING_DELETION` → `DELETED`. |

> **Timezone**: toàn bộ timestamp lưu trong PostgreSQL (MongoDB chỉ khi extras) theo **UTC** (kiểu `timestamptz`, backend trả `Z`); giao diện tự hiển thị theo timezone/locale người dùng. Không cấu hình TZ cho container theo giờ địa phương.

### 6.2. Jobs nền (background jobs)

| Cấu hình | Mặc định | Chức năng |
| :--- | :--- | :--- |
| `openerp.platform.audit.partition-interval-seconds` | `86400` | Tạo partition tháng cho `platform_audit_logs`. |
| `openerp.platform.audit.retention-interval-seconds` | `2592000` | Job retention dọn partition audit quá `retention-months` (24 tháng). |
| `openerp.platform.audit.retention-months` | `24` | Thời gian lưu hot storage. |
| `openerp.platform.lifecycle.interval-seconds` | `86400` | Job vòng đời tenant (`TRIAL` → `EXPIRED`, `PENDING_DELETION` → `DELETED`). |
| `openerp.platform.impersonation.interval-seconds` | `300` | Job sweeper đóng phiên Impersonation quá hạn (`STARTED` → `TIMEOUT`) — chạy trên **worker thread** để tránh lỗi JTA IO thread (BUG-82). |
| `openerp.platform.audit.jobs-enabled` / `lifecycle.jobs-enabled` / `impersonation.jobs-enabled` | `true` (dev/prod) | Bật/tắt từng nhóm job; profile `%test` tắt toàn bộ timer (test gọi job trực tiếp). |

Kiểm tra job chạy đúng: log tick đầu tiên phải xuất hiện trên `vert.x-worker-thread-*` (ví dụ `Impersonation timeout: N overdue session(s) moved to TIMEOUT`), không có dòng `Cannot start a JTA transaction from the IO thread`.

### 6.3. Bootstrap Super Admin lần đầu (local)

```bash
# 1) Đặt secret + email bootstrap (chỉ trong phiên shell, không commit)
export OPENERP_ADMIN_BOOTSTRAP_SECRET=doi-secret-manh-tai-day   # Windows PowerShell: $env:OPENERP_ADMIN_BOOTSTRAP_SECRET="..."
export OPENERP_PLATFORM_BOOTSTRAP_EMAILS=admin@congty.vn

# 2) Chạy backend (bootstrap tự chạy khi chưa có SUPER_ADMIN ACTIVE)
npm run backend
```

- Truy cập `http://localhost:8088/q/health` để xác nhận backend `UP`.
- Tài khoản bootstrap đăng nhập lần đầu sẽ bị buộc **đổi mật khẩu + bật 2FA**.

### 6.4. Offline CLI quản trị (`admin-cli`)

Dùng khi **mất toàn bộ SUPER_ADMIN** hoặc API không truy cập được. Yêu cầu `OPENERP_ADMIN_BOOTSTRAP_SECRET` + quyền truy cập DB/Redis.

```bash
# Chạy từ mã nguồn (dev)
cd src/backend
mvn quarkus:dev -Dquarkus.args="admin-cli list-admins"

# Chạy từ gói build (server)
java -jar target/quarkus-app/quarkus-run.jar admin-cli bootstrap
java -jar target/quarkus-app/quarkus-run.jar admin-cli list-admins
java -jar target/quarkus-app/quarkus-run.jar admin-cli grant-admin --email admin@congty.vn --role SUPER_ADMIN
java -jar target/quarkus-app/quarkus-run.jar admin-cli revoke-admin --email admin@congty.vn
```

- `--role` nhận `SUPER_ADMIN` hoặc `SUPPORT_ENGINEER`.
- CLI **không nhận mật khẩu qua tham số**; mọi thao tác ghi audit `actor_type = CLI`, `ip_address = local-console`; guards self-disable/last-admin vẫn áp dụng.
- Cảnh báo bảo mật: secret chỉ đặt qua biến môi trường của phiên vận hành, thu hồi/đổi ngay sau khi dùng xong; không lưu vào script hay shell history.
