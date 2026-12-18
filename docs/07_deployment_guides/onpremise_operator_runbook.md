# Operator Runbook — Open-ERP On-Premise / SME

| Trường | Giá trị |
| :--- | :--- |
| Phạm vi | Sprint 20 (lịch sử on-prem bundle) + **Sprint 22 — Modular Monolith SME (cập nhật 2026-12-18; kiểm chứng TR-S22-001 1.3)** |
| Đối tượng | Người vận hành hệ thống on-premise/SME (không cần đọc mã nguồn) |
| Trạng thái | Sprint 22: kiến trúc 4 container đã kiểm chứng thật — QA `TR-S22-001` 1.3 PASS, PM `REV-S22-001` 1.1 PASS (đủ điều kiện đóng Sprint; nghiệm thu người dùng Pending); Sprint 20 D3 giữ lịch sử (Superseded) |
| Liên quan | [Deployment guide](./onpremise_deployment_guide.md) · [Sprint 22](../sprints/sprint_22_modular_monolith/00_READING_GUIDE.md) · [Local setup](./local_setup_guide.md) · [User guide first-run](../06_user_guides/sprint_20_first_run_user_guide.md) |

> **Cập nhật Sprint 22 (2026-12-17 — Modular Monolith SME, ADR-S22-001 1.0):** vận hành hiện hành là **4 container** (`postgres-primary`, `redis`, `backend`, `web`) với `docker-compose.yml` + `docker-compose.extras.yml`; một backend artifact chứa Core + 10 module in-process; một web dist same-origin; một PostgreSQL schema `public` + `tenant_id` + RLS fail-closed; một Redis. Các lệnh `scripts/onprem/*`/project `openerp-onprem` thuộc Sprint 20 — **Superseded**, được dọn ở W9. Mục 0 dưới đây là runbook SME hiện hành; các mục 1–11 giữ nội dung Sprint 20 làm lịch sử.
>
> Quy ước: không in hoặc gửi giá trị secret qua chat/email không mã hóa; lệnh dưới đây chạy từ thư mục repository.

## 0. Runbook SME hiện hành (Sprint 22 — đã kiểm chứng thật, TR-S22-001 1.3)

### 0.1. Cài đặt / khởi chạy

```bash
npm run sme:up        # alias: make up — build image + dậy 4 container, sinh .env/secret dev nếu thiếu, chờ healthy, in URL
```

Kết quả kỳ vọng: web tại `http://localhost:8080` (hoặc `${OPENERP_HTTP_PORT}`), 4 container `postgres-primary`, `redis`, `backend`, `web` healthy; không cần Kafka/MongoDB/MinIO/read-replica/PgBouncer/ClamAV/registry/plugin container. Đã kiểm chứng thật (TR-S22-001 1.3): `npm run sme:up` trên volume Postgres sạch exit 0 (218s), 4/4 healthy; `sme:doctor` **13/13 PASS**; Flyway 79 migration → `v12.12.0` + đủ 5 role control-plane; `/q/health/ready` 200 UP (DB primary/read + Redis); backend dùng env `DOCTPL_STORAGE_DIR`/`FORM_FILES_STORAGE_DIR` trên volume `openerp-storage` và read datasource fallback về env primary.

**First-run (bắt buộc lần đầu):** `.env` do `sme:up` sinh (gitignored, không in ra log) có `OPENERP_DEPLOYMENT_MODE=SINGLE_COMPANY` và `OPENERP_BOOTSTRAP_SECRET` (48 hex). Mở `http://localhost:8080/setup`, nhập bootstrap secret đọc từ biến `OPENERP_BOOTSTRAP_SECRET` trong `.env` (không gửi/ghi giá trị secret vào ticket/chat), tạo doanh nghiệp + `TENANT_ADMIN` → `/api/v1/setup/status` đạt `READY` 10/10 module → đăng nhập. Có thể gọi trực tiếp `POST /api/v1/setup/first-run` kèm header `X-OPENERP-BOOTSTRAP-SECRET`; secret sai trả 401 `SETUP_BOOTSTRAP_SECRET_INVALID`.

### 0.2. Start / stop / status / log

```bash
npm run sme:status
npm run sme:logs
npm run sme:down      # giữ volume dữ liệu; không dùng -v trừ khi chủ đích xóa toàn bộ dữ liệu
```

### 0.3. Kiểm tra sức khỏe

```bash
npm run sme:doctor
curl -fsS http://127.0.0.1:8080/healthz                    # web nginx -> ok
curl -fsS http://127.0.0.1:8080/api/v1/setup/status        # qua proxy -> READY
docker compose ps                                          # 4 container healthy
```

| Hạng mục | Kỳ vọng |
| :--- | :--- |
| Container | 4 container `postgres-primary`, `redis`, `backend`, `web` healthy |
| Backend ready | `/q/health/ready` 200 (PostgreSQL + Redis UP) — kiểm qua container backend hoặc proxy `/q/` nếu được cấu hình |
| Web | `/healthz` 200; `/` trả HTML một web dist; `/modules/<key>/main.js` tồn tại cho 10 module |
| Module | đăng nhập lấy Bearer rồi `GET /api/v1/tenant/modules` (quyền `core:module:read`) → 10 module, trạng thái `ACTIVE/INACTIVE` |
| Public surface | `POST /api/v1/public/session/form` với tenant/form hợp lệ → `PUBLIC_SESSION_ISSUED` khi module `form` ACTIVE |
| Tắt module | gọi API module đang `INACTIVE` → `403 MODULE_DISABLED_FOR_TENANT` (`params.module`); bật lại dữ liệu còn nguyên |

### 0.4. Backup / restore / migrate legacy / doctor

- `npm run sme:backup` → `backups/openerp-<timestamp>.dump` + `.sha256`; lưu passphrase/secret tách khỏi archive; khuyến nghị hằng ngày + kiểm tra định kỳ.
- `npm run sme:restore -- backups/<file>.dump --yes` → restore DB sạch/đích, chặn nếu đích không rỗng trừ `--force`, chạy `npm run sme:doctor` sau; restore drill vào DB tách khi cần.
- `npm run sme:migrate-legacy -- --mode dry-run` → xem report JSON (counts/checksum/conflict; không PII); `--mode apply` tự backup trước và idempotent; `--mode verify`; `--mode rollback --run <run_id>` trước khi người dùng dùng app. Không drop schema `tenant_*` trong Sprint 22.
- `npm run sme:doctor` → container/health/DB/Redis, không in secret/PII; gửi kèm ticket khi cần hỗ trợ.

### 0.5. Nâng cấp / rollback

1. `npm run sme:backup` (bắt buộc).
2. Build image mới (`deployments/docker/Dockerfile.backend`, `Dockerfile.web`) → `npm run sme:up` → `npm run sme:doctor` → nếu có dữ liệu legacy: `sme:migrate-legacy --mode dry-run/apply/verify`.
3. Rollback: `npm run sme:restore` + deploy lại artifact trước Sprint 22 (V12 chỉ thêm bảng/policy; bảng `plugin_*`/`tenant_plugins`/schema `tenant_*` giữ nguyên trong cửa sổ rollback) hoặc `LegacySchemaMigrator --mode rollback --run <run_id>`.
4. Không down-migration schema thủ công; không drop schema cũ trong Sprint 22 (kế hoạch dọn sau cửa sổ rollback có change control DBA).
5. Trạng thái thực tế và số liệu NFR đã đo tại `TR-S22-001` 1.3 (2026-12-18): RAM static limits 3,375 GiB ≤ 4 GB / RSS steady ~581,4 MiB; cold boot lần đầu app `started in 134,280s`, backend healthy ≤145,3s (vượt mục tiêu đề xuất 60s/120s trên máy dev Windows/Docker Desktop — ghi nhận advisory/nợ hiệu năng), warm restart 9,874s/healthy 11,78s; backup→restore drill 155 bảng/818 dòng khớp nguồn, negative `TARGET_NOT_EMPTY`; log Hibernate metadata probe ERROR (D-S22-PM-02) không chặn readiness.

## 1. Cài đặt (LỊCH SỬ Sprint 20 on-prem bundle — Superseded)

### 1.1. Local Windows 10 + Docker Desktop

> **Lịch sử — không dùng cho Sprint 22.** Dùng `npm run sme:up`/`make up` ở mục 0.

Điều kiện: Docker Desktop đang chạy ở chế độ Linux containers; Node.js ≥ 20.

```bash
# LỊCH SỬ Sprint 20
node scripts/onprem/install.mjs --local --email=admin@example.com --company="Open ERP"
```

Kết quả Sprint 20: web tại `http://localhost:8080`, 4 container healthy, 1 công ty + 1 admin, 9/9 plugin ACTIVE.

### 1.2. Linux production (lịch sử)

```bash
# LỊCH SỬ Sprint 20
node scripts/onprem/install.mjs --domain=erp.example.com \
  --email=admin@example.com --company="Acme" --admin-name="Acme Admin"
```

### 1.3. Cài lại / resume (lịch sử)

| Tình huống | Lệnh (lịch sử Sprint 20) |
| :--- | :--- |
| Tiếp tục sau lỗi mạng/image | `node scripts/onprem/install.mjs ... --resume` |
| Cài lại từ đầu (giữ secret, xoá dữ liệu on-prem) | `node scripts/onprem/install.mjs ... --fresh` |
| Build lại image sau khi cập nhật mã | `node scripts/onprem/install.mjs ... --rebuild` |
| Nạp image từ bundle offline | `node scripts/onprem/install.mjs ... --bundle-dir=dist/onprem-bundle` |

## 2. Start / stop / status (LỊCH SỬ Sprint 20 — Superseded)

```bash
# LỊCH SỬ Sprint 20 — dùng `npm run sme:status|sme:logs|sme:down` cho Sprint 22
docker compose -p openerp-onprem --env-file <out>/.env \
  -f deployments/onprem/docker-compose.onprem.yml up -d
# TLS (Linux có domain)
docker compose -p openerp-onprem --env-file <out>/.env \
  -f deployments/onprem/docker-compose.onprem.yml --profile tls up -d
# status / logs / stop
docker compose -p openerp-onprem --env-file <out>/.env \
  -f deployments/onprem/docker-compose.onprem.yml ps
docker compose -p openerp-onprem --env-file <out>/.env \
  -f deployments/onprem/docker-compose.onprem.yml logs -f backend web
docker compose -p openerp-onprem --env-file <out>/.env \
  -f deployments/onprem/docker-compose.onprem.yml down
```

## 3. Kiểm tra sức khỏe (LỊCH SỬ Sprint 20 — Superseded)

| Hạng mục | Lệnh (lịch sử Sprint 20) | Kỳ vọng |
| :--- | :--- | :--- |
| Container | `docker ps --filter name=openerp-onprem` | 4 container `healthy` |
| Backend ready | `curl -fsS http://127.0.0.1:8080/q/health/ready` | HTTP 200, DB/Redis `UP` |
| Web | `curl -fsS http://127.0.0.1:8080/` | HTTP 200 HTML |
| Setup | `curl -fsS http://127.0.0.1:8080/api/v1/setup/status` | `READY` |
| Redis | `docker exec openerp-onprem-redis sh -c 'redis-cli --no-auth-warning -a "$(cat /run/secrets/redis/password)" ping'` | `PONG` |
| PostgreSQL | `docker exec openerp-onprem-postgres pg_isready -U openerp -d openerp` | accepting connections |
| Plugin (lịch sử) | `GET /api/v1/plugins/inprocess/inventory` | 9 item `ACTIVE` — **Superseded**: Sprint 22 dùng `GET /api/v1/tenant/modules` (10 module) |

## 4. Tài khoản và bảo mật

- Email admin do installer nhận qua `--email`; mật khẩu trong `<out>/secrets/bootstrap/admin-password` (0600).
- Chủ công ty đổi mật khẩu ngay sau đăng nhập: **Tài khoản → Bảo mật → Đổi mật khẩu**, hoặc `POST /api/v1/account/change-password`.
- Không có đăng ký công khai; tenant thứ hai bị 403 và ghi audit.
- Support mode (nhà cung cấp) mặc định tắt; bật bằng API nội bộ có bootstrap secret, TTL và audit, không dùng mật khẩu master chung.

## 5. Backup (LỊCH SỬ Sprint 20 on-prem — Superseded; dùng mục 0.4 cho SME)

```bash
# LỊCH SỬ Sprint 20
node scripts/onprem/backup.mjs backup \
  --out=/var/backups/openerp \
  --passphrase-file=<out>/secrets/backup/passphrase \
  --secrets-dir=<out>/secrets
```

- Archive `.enc` + manifest SHA-256; lưu passphrase **tách** khỏi archive.
- Lịch khuyến nghị: hằng ngày, giữ 7 bản ngày + 4 bản tuần; kiểm tra `verify` hằng tuần.
- Không copy archive lên cùng máy chủ nếu muốn chống mất máy.

```bash
# LỊCH SỬ Sprint 20
node scripts/onprem/backup.mjs verify --archive=<file.enc> --passphrase-file=<file>
```

## 6. Restore (LỊCH SỬ Sprint 20 on-prem — Superseded; dùng mục 0.4 cho SME)

```bash
# LỊCH SỬ Sprint 20
node scripts/onprem/backup.mjs restore --archive=<file.enc> \
  --passphrase-file=<file> --target-db=openerp_restore_check --confirm
```

Restore live (lịch sử Sprint 20): thông báo downtime → stop backend/web → restore → start → chờ `/q/health/ready` 200 → kiểm tra số tenant/user/đăng nhập admin. RTO mục tiêu ≤ 30 phút với dữ liệu ≤ 5 GB (chưa đo trên VM sạch D3).

## 7. Upgrade / rollback (LỊCH SỬ Sprint 20 on-prem — Superseded; dùng mục 0.5 cho SME)

```bash
# LỊCH SỬ Sprint 20
node scripts/onprem/upgrade.mjs --bundle=dist/onprem-bundle-vN \
  --passphrase-file=<out>/secrets/backup/passphrase \
  --env-file=<out>/.env --rollback-bundle=<bundle-vN-1> --confirm
```

- Bắt buộc backup thành công trước khi nâng.
- DB mới hơn bundle bị chặn `MIGRATION_GUARD_DB_AHEAD_OF_APP` (exit 60).
- Lỗi giữa chừng: script tự restore backup + image cũ và ghi incident; nếu không, làm theo mục 6.
- Không down-migration; quay lui bằng restore backup.

## 8. Doctor (LỊCH SỬ Sprint 20 on-prem — Superseded; dùng `npm run sme:doctor` cho SME)

```bash
# LỊCH SỬ Sprint 20
node scripts/onprem/doctor.mjs --bundle=dist/onprem-bundle \
  --db-container=openerp-onprem-postgres --out=logs/doctor.json
```

Báo cáo ≤ 10 MB, che secret/PII: version, health, container, RAM/disk, Flyway max, log lỗi gần nhất. Gửi kèm khi mở ticket hỗ trợ.

## 9. Rotate / mất secret

| Secret | Cách rotate | Lưu ý |
| :--- | :--- | :--- |
| Admin password | UI/API đổi mật khẩu | Cập nhật file tham chiếu; không sửa DB tay |
| JWT keypair | Sinh cặp mới, thay `<out>/secrets/jwt/`, restart backend | Token cũ hết hạn theo TTL |
| AES key | Có kế hoạch re-encrypt TOTP | Hỏi nhà cung cấp trước |
| DB/Redis password | Đổi trong DB/Redis, cập nhật file, restart | Làm theo cửa sổ bảo trì |
| Backup passphrase | Không rotate archive cũ; tạo passphrase mới cho backup mới | Mất passphrase cũ = mất archive cũ |
| Plugin master key | Lịch sử — đã bỏ (Sprint 22 không còn plugin credential/runtime) | Dùng JWT key, AES key, DB/Redis password theo bảng trên |

Mất toàn bộ `<out>/secrets`: khôi phục từ backup secret ngoài máy chủ. Installer **không** tự sinh lại secret đang được dùng; nếu không có backup, phải cài lại và restore dữ liệu.

## 10. Sự cố nhanh

| Triệu chứng | Kiểm tra | Xử lý |
| :--- | :--- | :--- |
| Web không mở | `docker ps`, `docker logs openerp-onprem-web` | Chờ backend healthy; xem log |
| `health/ready` 503 | `docker logs openerp-onprem-backend --tail=200` | Thiếu secret/mount, DB/Redis chưa lên |
| Login admin fail | So file mật khẩu với mật khẩu đã đổi | Đổi lại qua UI/API hoặc khôi phục quy trình |
| Module FAILED/403 (Sprint 22) | `tenant_modules`, log backend | Bật module qua `/settings/modules`/`PUT /api/v1/tenant/modules/{key}`; kiểm dependency |
| Plugin tùy chọn FAILED (lịch sử) | `plugin_operation_logs` | Lịch sử Sprint 20 — Superseded bởi `tenant_modules` + Flyway |
| Ổ đĩa đầy | `df -h`, `docker system df` | Dọn log/backup cũ; không xoá volume |
| Clock skew | `timedatectl` / `w32tm /query /status` | Đồng bộ NTP rồi rerun preflight |
| TLS hết hạn | `openssl s_client -connect <domain>:443` | Gia hạn certbot, reload proxy |

## 11. Liên hệ leo thang

1. Thu `doctor.json`, log backend 200 dòng, `docker ps`, phiên bản bundle.
2. Không gửi secret, file PEM, mật khẩu hay dữ liệu cá nhân.
3. Mở ticket cho nhà cung cấp; nếu cần support mode, bật phiên có TTL qua API nội bộ và ghi lại audit.
