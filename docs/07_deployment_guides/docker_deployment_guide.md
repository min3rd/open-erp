# Hướng Dẫn Triển Khai Hệ Thống Bằng Docker (Staging / On-Premise / SME)

Tài liệu này hướng dẫn cách đóng gói và triển khai hệ thống `open-erp` trên máy chủ đơn sử dụng Docker Compose.

> **Cập nhật Sprint 22 (2026-12-17 — Modular Monolith SME):** theo [ADR-S22-001](../sprints/sprint_22_modular_monolith/05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md) 1.0 + chỉ thị người dùng 2026-12-17, hạ tầng mặc định SME gồm **4 container** (`postgres-primary`, `redis`, `backend`, `web`) chạy bằng **một lệnh `npm run sme:up` (alias `make up`)**; backend là một artifact fast-jar chứa Core + 10 module in-process (`deployments/docker/Dockerfile.backend`, context repo root); web là một nginx serve một web dist + 10 module tĩnh `/modules/<key>/main.js` (`deployments/docker/Dockerfile.web`, build bằng `scripts/build-web-sme.mjs`); bỏ `src/plugin-gateway`, plugin container/deployer/OCI registry/mTLS, `/plugins-runtime/*`, `plugin_token`. Dịch vụ nặng chỉ ở `docker-compose.extras.yml` profile tùy chọn. Đã kiểm chứng thật tại `TR-S22-001` 1.3 (QA PASS; PM `REV-S22-001` 1.1 PASS — đủ điều kiện đóng Sprint; `npm run sme:up` trên volume sạch exit 0/218s, 4/4 healthy, `sme:doctor` 13/13; startup cold boot 134,28s advisory, warm 9,874s; chưa tuyên bố production/HA Pass).

---

## 1. Quy Trình Đóng Gói Images (Build Container Images)

Trước khi triển khai, build image từ **repo root** (Dockerfile mới trong `deployments/docker/`):

```bash
# Backend monolith: multi-stage maven:3.9-eclipse-temurin-21 -> eclipse-temurin:21-jre-jammy
# Build plugins (install) + src/backend package -> copy quarkus-app; non-root; QUARKUS_HTTP_PORT=8080; HEALTHCHECK /q/health/ready
docker build -f deployments/docker/Dockerfile.backend -t openerp/openerp-backend:sme-local .

# Web: multi-stage node:22-alpine (node scripts/build-web-sme.mjs) -> nginx:1.27-alpine
# Copy dist/web/browser + nginx.conf: serve /, /healthz 200, /api/ proxy backend:8080, /modules/ static (main.js no-cache), SPA fallback
docker build -f deployments/docker/Dockerfile.web -t openerp/openerp-web:sme-local .
```

- Không build image plugin/container riêng; không cần registry/OCI/mTLS plugin cert.
- Build web không ghi vào `plugins/*/src/main/resources/META-INF/resources` (working tree Sprint 13 giữ nguyên); `npm run web:build` chạy `scripts/build-web-sme.mjs` và kiểm đủ 10 `modules/<key>/main.js` + i18n.
- Backend image không cần Kafka/Mongo/MinIO; storage mặc định `LocalObjectStorage` + volume `/var/lib/openerp/object-storage`; mail mặc định mock (`OPENERP_MAIL_MOCK=true`) trừ khi cấu hình SMTP.
- Nếu dùng staging/registry riêng: tag/push image backend/web tùy quy trình; không có image gateway/plugin.

### 1.1. Chạy cụm SME một lệnh (khuyến nghị)

```bash
npm run sme:up          # node scripts/sme/up.mjs — dậy 4 container, chờ healthy, sinh .env/secret dev nếu thiếu
make up                 # alias
npm run sme:status
npm run sme:logs
npm run sme:down
```

- Container: `postgres-primary`, `redis`, `backend`, `web`; network `openerp-net`; volumes `openerp-pgdata`, `openerp-redisdata`, `openerp-storage`; web map `${OPENERP_HTTP_PORT:-8080}:8080`.
- Kiểm tra: `npm run sme:doctor`; backup/restore: `npm run sme:backup`, `npm run sme:restore`; migrate dữ liệu legacy: `npm run sme:migrate-legacy` (dry-run/apply/verify/rollback; backup bắt buộc trước apply; không drop schema `tenant_*` trong Sprint 22). Chi tiết: [onpremise_deployment_guide.md](onpremise_deployment_guide.md) + [onpremise_operator_runbook.md](onpremise_operator_runbook.md).
- **First-run (SME):** sau khi 4 container healthy, `.env` (gitignored, không in log) chứa `OPENERP_DEPLOYMENT_MODE=SINGLE_COMPANY` và `OPENERP_BOOTSTRAP_SECRET` (48 hex). Mở `http://localhost:8080/setup`, nhập bootstrap secret đọc từ `OPENERP_BOOTSTRAP_SECRET` trong `.env` (hoặc gọi `POST /api/v1/setup/first-run` header `X-OPENERP-BOOTSTRAP-SECRET`) để tạo doanh nghiệp + `TENANT_ADMIN` → `/api/v1/setup/status` READY 10/10 module. Secret sai trả 401 `SETUP_BOOTSTRAP_SECRET_INVALID`.
- **Kiểm chứng thật (TR-S22-001 1.3):** `npm run sme:up` volume Postgres sạch **exit 0 (218s), 4/4 healthy**; `sme:doctor` **13/13 PASS**; Flyway 79 → `v12.12.0` + 5 role control-plane; `/q/health/ready` 200 UP (read + `<default>` + Redis); backup→restore 155 bảng/818 dòng khớp nguồn + negative `TARGET_NOT_EMPTY`; RAM limits 3,375 GiB ≤ 4 GB / RSS steady ~581,4 MiB; cold boot app 134,280s / healthy ≤145,3s (advisory), warm 9,874s. Backend compose đã set `DOCTPL_STORAGE_DIR`/`FORM_FILES_STORAGE_DIR` trên volume `openerp-storage`; read datasource có thể override qua `QUARKUS_DATASOURCE_READ_*` cho read-replica scale-out.

### 1.2. Môi trường dev chạy bằng Docker (Sprint 22 — đang chuyển đổi)

Không chạy `java -jar`/`mvn quarkus:dev` trên terminal cho backend. Dùng:

```bash
npm run dev:docker        # cấu hình dev cũ (backend-dev + plugin catalog) — sẽ được dọn theo W3/W9
npm run dev:docker:logs   # log backend
npm run dev:docker:down   # dừng
```

- `backend-dev`: backend monolith tại `http://localhost:8088`; **không còn** mount `/var/run/docker.sock` để deployer tạo container plugin (deployer bị xóa theo ADR-S22-002).
- `catalog-plugin-dev`/`catalog-dev-bootstrap`: thuộc mô hình plugin cũ — **Superseded**, không nằm trong luồng mặc định Sprint 22; tenant module mặc định được backfill/tạo `tenant_modules` ACTIVE.
- Redis/PostgreSQL dùng chung `npm run infra`.

---

## 2. Triển Khai Môi Trường Staging
```bash
# Sprint 22: dùng compose 4 container từ repo root (mặc định) — npm run sme:up / make up
# hoặc cấu hình staging riêng chạy ngoài repo nếu team dùng hệ thống triển khai của mình.
```
`deployments/docker/docker-compose.prod.yml` (nếu còn trong baseline) là cấu hình lịch sử staging; cần đối chiếu/đồng bộ theo mô hình monolith trước khi dùng (không còn plugin container/gateway). Không tuyên bố staging production-ready từ tài liệu này.

---

## 3. Kiểm Tra & Giám Sát Log
```bash
# Cụm SME mặc định
docker compose ps
docker compose logs -f --tail=100 backend web

# Staging (nếu dùng file compose riêng)
docker compose -f <file-compose> ps
docker compose -f <file-compose> logs -f --tail=100 backend
```

---

## 4. Cấu Hình Platform Super Admin (Sprint 02)

Các biến môi trường bắt buộc/khuyến nghị cho container Backend khi vận hành nền tảng:

| Biến môi trường | Bắt buộc | Mô tả |
| :--- | :---: | :--- |
| `OPENERP_ADMIN_BOOTSTRAP_SECRET` | Có (lần đầu/khẩn cấp) | Secret cho bootstrap first-run và Offline CLI. Cấp qua Docker secret/secret manager; không ghi vào file compose trong repo. |
| `OPENERP_PLATFORM_BOOTSTRAP_EMAILS` | Có (lần đầu) | CSV email Super Admin khởi tạo. Bootstrap chỉ chạy khi **không còn SUPER_ADMIN `ACTIVE`**. |
| `OPENERP_PLATFORM_PLUGIN_CATALOG` | Lịch sử — đã bỏ | Thuộc plugin catalog cũ; Sprint 22 dùng `ModuleRegistry` tĩnh (`GET /api/v1/modules`, `/api/v1/platform/modules`). |
| `OPENERP_FRONTEND_URL` | Có | URL frontend dùng trong email/link công khai (profile `%prod`/`%staging` đọc env này; mặc định khi không set: `https://openerp.9ms.io.vn` / `https://staging.openerp.9ms.io.vn`; compose SME truyền `http://localhost:8080`). Không hardcode URL trong mã nguồn. |
| `OPENERP_CORS_ORIGINS` | Có | Danh sách origin được phép gọi API. |
| `OPENERP_JWT_PUBLIC_KEY` / `OPENERP_JWT_PRIVATE_KEY` | Có | Cặp khóa JWT mount từ secret manager (không dùng khóa dev). |

- TTL Impersonation mặc định `1800` giây (`OPENERP_PLATFORM_IMPERSONATION_TTL_SECONDS` nếu cần chỉnh).
- Jobs nền (`audit partition/retention`, `tenant lifecycle`, `impersonation timeout`) mặc định bật — xem [local_setup_guide.md](local_setup_guide.md) mục 6.2.
- **Lưu ý timezone**: CSDL lưu timestamps theo **UTC**; không đặt biến TZ giờ địa phương cho container DB/Backend.
- Vận hành khẩn cấp (mất toàn bộ admin): chạy Offline CLI trong container backend:
  ```bash
  docker compose -f deployments/docker/docker-compose.prod.yml exec backend \
    java -jar quarkus-run.jar admin-cli list-admins
  ```
  Danh sách lệnh: `bootstrap`, `list-admins`, `grant-admin --email X --role R`, `revoke-admin --email X`; audit ghi `actor_type = CLI`.

## 5. Yêu Cầu CSDL Cho Module Catalog (cập nhật monolith — Sprint 22)

- Trong monolith, schema 8 bảng catalog nằm trong schema thống nhất `public` (gộp `V12.1.0__catalog_module_schema.sql`) cùng RLS fail-closed ở `V12.11.0`; không còn schema `tenant_<id8>_catalog`/`tenant_plugins` runtime. Migration `V4.0.0` (lịch sử) vẫn chạy như một phần chuỗi Flyway V1…V12.
- Yêu cầu PostgreSQL vẫn giữ: extension `btree_gist` (EXCLUDE hiệu lực) + `pg_trgm` (trigram tìm kiếm), dữ liệu địa giới `src/backend/src/main/resources/db/seed/provinces-communes.csv` (**34 tỉnh / 3.321 xã-phường**) nạp idempotent, giới hạn import `openerp.catalog.import.max-rows` (`OPENERP_CATALOG_IMPORT_MAX_ROWS`, mặc định 20.000).
- Kiểm chứng sau triển khai (Sprint 22): bảng catalog trong `public` có RLS `ENABLE`+`FORCE`; role `openerp_app` không có GUC → 0 dòng; tenant A chỉ thấy dòng của mình + dòng hệ thống (`tenant_id IS NULL`); module `catalog` có row `tenant_modules` `ACTIVE` cho tenant (backfill V12.12). Không dùng `tenant_plugins` để kiểm trạng thái runtime.
- Cập nhật dữ liệu địa giới (khi sáp nhập): `npm run data:admin-units` rồi `npm run data:admin-units:check` **trước khi** build image; runtime không gọi mạng.
