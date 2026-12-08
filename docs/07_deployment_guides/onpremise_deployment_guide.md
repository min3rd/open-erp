# Hướng Dẫn Triển Khai On-Premise (Single-Company)

| Trường | Giá trị |
| :--- | :--- |
| Phạm vi | Sprint 20 / FEAT-65, FEAT-66, FEAT-69, FEAT-70 |
| Đối tượng | Kỹ sư triển khai, quản trị hệ thống khách hàng |
| Trạng thái | D3 — một lệnh cài local Windows 10 + Docker Desktop; nhánh Linux production giữ nguyên; HTTPS thật chưa test (chỉ hướng dẫn) |
| Liên quan | [Đọc sprint 20](../sprints/sprint_20_one_click_onpremise/00_READING_GUIDE.md) · [Operator runbook](./onpremise_operator_runbook.md) · [User guide first-run](../06_user_guides/sprint_20_first_run_user_guide.md) · [Bundle build](../08_developer_guides/onprem_bundle_build.md) |

> Bundle on-premise chạy **một tiến trình backend Quarkus chứa 9 plugin in-process**, PostgreSQL, Redis, web tĩnh và proxy TLS tùy chọn. Không dùng Kafka/MongoDB/MinIO/plugin container trong cấu hình mặc định.

## 1. Kiến trúc và cổng

| Thành phần | Image mặc định | Cổng | Ghi chú |
| :--- | :--- | :--- | :--- |
| backend | `openerp-backend-onprem:1.0.0` | 8080 (HTTP), 9090 (gRPC nội bộ) | Base `eclipse-temurin:21-jre-jammy` (glibc, Argon2) |
| web | `openerp-web-onprem:1.0.0` | 8080 → host `${OPENERP_HTTP_PORT:-8080}` | SPA + proxy `/api`, `/q` |
| postgres | `postgres:16-alpine` | nội bộ 5432 | Mật khẩu đọc từ `/run/secrets/db/password` |
| redis | `redis:7.2-alpine` | nội bộ 6379 | Mật khẩu đọc từ `/run/secrets/redis/password` |
| proxy (profile `tls`) | `nginx:1.27-alpine` | 80/443 | Chỉ bật khi có domain/TLS |

- Compose project: `openerp-onprem`; mạng `openerp-onprem`; volume `openerp-onprem-pgdata`, `openerp-onprem-redisdata`, `openerp-onprem-storage`.
- Không có container Kafka, MongoDB, read-replica, PgBouncer, MinIO, ClamAV, image registry hay plugin.
- Tên container cố định: `openerp-onprem-postgres`, `-redis`, `-backend`, `-web`, `-proxy`.

## 2. Yêu cầu máy chủ

| Môi trường | Yêu cầu |
| :--- | :--- |
| Local D3 (Windows 10 + Docker Desktop) | Docker Desktop ở chế độ **Linux containers**, Node.js ≥ 20, ≥ 10 GiB đĩa trống (khuyến nghị 40 GiB), ≥ 8 GiB RAM |
| Linux production | x86_64, 8 vCPU / 16 GiB RAM khuyến nghị (tối thiểu 8 GiB), ≥ 160 GiB đĩa, Docker Engine ≥ 24 + Compose plugin ≥ 2.20 |
| Build bundle | JDK 21, Maven 3.9, Node.js, Docker (chỉ trên máy build) |
| HTTPS | Domain trỏ đúng A/AAAA record và mở 80/443 |

Không cần JDK trên máy đích khi đã có image bundle. Không hỗ trợ macOS host, Alpine host, rootless Docker trong v1.

## 3. Cài một lệnh trên Windows 10 + Docker Desktop (D3)

Từ thư mục repository (hoặc thư mục giải nén bundle), chạy **một lệnh**:

```bash
node scripts/onprem/install.mjs --local --email=admin@example.com --company="Open ERP"
```

Tùy chọn:

| Flag | Ý nghĩa |
| :--- | :--- |
| `--port=8080` | Cổng web local (mặc định 8080) |
| `--fresh` | Xoá **chỉ** stack/volume `openerp-onprem-*` trước khi cài (không đụng infra dev) |
| `--rebuild` | Build lại backend/web image dù đã tồn tại |
| `--bundle-dir=<dir>` | Nạp 5 image từ bundle offline (verify SHA-256 trước) thay vì build |
| `--resume` | Tiếp tục sau lỗi, bỏ qua bước đã `DONE` |
| `--admin-name="..."` | Họ tên admin (mặc định `Administrator`) |
| `--out=<dir>` | Thư mục runtime (mặc định `deployments/onprem/runtime`) |
| `--skip-preflight` | **QA-only**; không dùng trên máy được hỗ trợ |

Installer là state machine idempotent (`<out>/installer-state.json`):

1. **preflight** — OS/arch, Docker/Compose, Docker daemon là Linux containers, RAM, disk, port, clock, DNS (mục 5).
2. **secrets** — sinh secret 0600; mật khẩu admin luôn đủ 4 nhóm ký tự (hoa/thường/số/đặc biệt), dài 24; nếu file cũ không đạt policy → fail `ADMIN_PASSWORD_POLICY_INVALID`, **không** tự đổi mật khẩu đang dùng.
3. **render** — `.env` (không chứa giá trị secret), đường dẫn forward-slash chạy được trên Windows có dấu cách; `proxy/nginx.conf`.
4. **images** — kiểm tra `openerp-backend-onprem:1.0.0` và `openerp-web-onprem:1.0.0`; thiếu thì nạp từ `--bundle-dir` hoặc build (`build-backend-bundle.mjs`, `npm run web:build`, `docker build`).
5. **start** — `docker compose -p openerp-onprem --env-file <out>/.env -f deployments/onprem/docker-compose.onprem.yml up -d`.
6. **health** — poll tối đa 5 phút: 4 container healthy, `http://localhost:8080/` 200, `/api/v1/setup/status` 200; fail in log chẩn đoán.
7. **first-run** — chờ `TENANT_READY`/`READY`, đăng nhập admin bằng mật khẩu trong file xác nhận 200. Không in giá trị mật khẩu.
8. **plugins** — bảo đảm 9/9 plugin trong bundle `ACTIVE` (5 mặc định đã cài; 4 plugin tùy chọn `attendance`, `document-template`, `in-app-notification`, `office-webapp` được cài qua API).
9. **summary** — in URL, email admin, đường dẫn file mật khẩu, lệnh đổi mật khẩu, log và lệnh vận hành.

Kết quả kỳ vọng: mở `http://localhost:8080`, đăng nhập bằng email admin + mật khẩu trong `<out>/secrets/bootstrap/admin-password`, 9/9 plugin ACTIVE, `GET /api/v1/setup/status` trả `READY`.

Exit code: `0` OK, `10` preflight, `15` secret/password policy, `20` image, `30` start, `40` health, `50` first-run, `55` plugin.

### 3.1. Đổi mật khẩu admin sau khi cài

Installer không in mật khẩu. Người vận hành đọc file `<out>/secrets/bootstrap/admin-password`, giao cho chủ công ty qua kênh an toàn, và chủ công ty đổi ngay sau đăng nhập:

- UI: menu tài khoản → **Bảo mật** → **Đổi mật khẩu**.
- API: `POST /api/v1/account/change-password` với `Authorization: Bearer <access_token>`.

Sau khi đổi, cập nhật lại file mật khẩu nếu vẫn dùng làm tham chiếu vận hành; installer không tự ghi đè mật khẩu đã tồn tại.

## 4. Cài trên Linux production

```bash
node scripts/onprem/install.mjs \
  --domain=erp.example.com \
  --email=admin@example.com \
  --company="Acme" \
  --admin-name="Acme Admin"
```

- Không có `--domain` thì bắt buộc `--allow-http` (chỉ dùng cho lab) và installer cảnh báo.
- HTTPS mặc định: render proxy, chạy thêm profile `tls` (`docker compose --profile tls ...`).
- Preflight Linux giữ ngưỡng chặt: disk fail < 40 GiB, RAM fail < 8 GiB, port 80/443/8080/5432/6379/9090, clock fail > 5 phút, DNS bắt buộc resolve khi có domain.

## 5. Preflight: mã lỗi và ngưỡng

| Mã | Local Windows | Linux production | Hướng khắc phục |
| :--- | :--- | :--- | :--- |
| `UNSUPPORTED_OS` / `UNSUPPORTED_ARCH` | Chấp nhận `win32` khi có `--local` | Chỉ Linux x86_64 | Dùng đúng host/`--local` |
| `DOCKER_MISSING` / `DOCKER_UNAVAILABLE` | Fail | Fail | Cài/khởi động Docker Desktop/Engine |
| `DOCKER_NOT_LINUX_CONTAINERS` | Fail | Fail | Chuyển Docker Desktop sang Linux containers |
| `COMPOSE_MISSING` | Fail | Fail | Cài Docker Compose v2 |
| `RAM_TOO_LOW` | Warn < 8 GiB | Fail < 8 GiB, warn < 16 GiB | Thêm RAM |
| `DISK_LOW` | Fail < 10 GiB | Fail < 40 GiB | Giải phóng đĩa hoặc đổi `--out` |
| `PORT_IN_USE` | Port web (+80/443 nếu TLS) | 80/443/8080/5432/6379/9090 | Dừng dịch vụ chiếm cổng hoặc `--port` |
| `CLOCK_SKEW` | Fail > 5 phút; warn nếu không xác định nguồn | Fail > 5 phút hoặc không xác định | Đồng bộ NTP/chrony/`w32tm` |
| `DNS_UNRESOLVED` | Bỏ qua (localhost) | Fail khi có `--domain` | Tạo A/AAAA record, chờ DNS |
| `DOMAIN_REQUIRED` | Không bắt buộc | Fail nếu không domain và không `--allow-http` | Truyền `--domain` |
| `EMAIL_INVALID` / `EMAIL_REQUIRED` | Fail | Fail | Truyền `--email` hợp lệ |

Cổng đang do chính stack `openerp-onprem-web` phục vụ được coi là hợp lệ để rerun/resume.

## 6. Secret và vòng đời

- Mọi secret bắt buộc được truyền bằng `*_FILE` và được entrypoint export trước khi JVM chạy (`docker-entrypoint.sh`).
- File secret mode 0600; backend khởi động bằng root chỉ để đọc file, stage JWT/bootstrap/admin-password sang `/run/openerp` (owner UID 10001) rồi `setpriv` hạ quyền trước khi chạy Java.
- `QUARKUS_PROFILE=prod` fail-closed nếu thiếu DB password, AES key, plugin master key hoặc JWT key path.
- Artifact không chứa `*.pem` hay mật khẩu dev; guard `scripts/onprem/check-distribution.mjs` chặn nếu phát hiện.
- Không sửa file secret bằng tay. Rotate:
  - JWT: sinh cặp khóa mới, thay file, restart backend; token cũ hết hạn theo TTL 15 phút.
  - AES: chỉ rotate khi có kế hoạch re-encrypt TOTP secret.
  - DB/Redis: đổi trong PostgreSQL/Redis trước, cập nhật file, restart service liên quan.
  - Plugin master key: rotate sẽ làm credential plugin cũ không đọc được.
- Sao lưu `secrets/` ngoài máy chủ; mất `backup/passphrase` thì archive không khôi phục được.
- Mật khẩu admin: installer sinh đúng policy (≥ 12, hoa, thường, số, đặc biệt; khuyến nghị 24). Nếu file cũ không đạt, installer fail `ADMIN_PASSWORD_POLICY_INVALID` và hướng dẫn xoá/rotate có chủ đích; không âm thầm đổi mật khẩu đang dùng.

## 7. Cài offline / air-gapped

Trên máy có Internet:

```bash
node scripts/onprem/bundle-images.mjs --out=dist/onprem-bundle
node scripts/onprem/bundle-images.mjs --verify=dist/onprem-bundle
```

Sao chép `dist/onprem-bundle/` (5 image, `manifest.json`, `SHA256SUMS`, `VERSION`) sang máy đích. Trên máy đích:

```bash
node scripts/onprem/install.mjs --domain=erp.example.com --email=admin@example.com \
  --company="Acme" --bundle-dir=dist/onprem-bundle
```

Installer verify SHA-256 trước khi `docker load`; thiếu/sai checksum fail trước khi tạo container. Không có image plugin, builder hay registry.

## 8. HTTPS, reverse proxy và TLS

> **Trạng thái kiểm chứng:** theo quyết định người dùng ngày 2026-12-08 (CONF 1.2 §4.3), HTTPS/domain thật **chưa được test** trong D3. Bằng chứng hiện có là `docker compose --profile tls config` hợp lệ và template nginx render đúng; các bước dưới đây là hướng dẫn vận hành, QA không được đánh Pass cho AC-S20-08.

### 8.1. Kiến trúc

- Web container chỉ lắng nghe 8080 trong mạng compose. Proxy là container thứ 5 (profile `tls`), nhận 80/443.
- Template `deployments/onprem/proxy/nginx.conf.template` được render thành `<out>/proxy/nginx.conf` với `server_name`.
- HTTP 80 chuyển hướng 301 sang HTTPS; TLS 1.2/1.3; HSTS, `X-Content-Type-Options`, `X-Frame-Options`.
- Proxy chặn từ Internet: `/api/v1/internal/*` và `/api/v1/plugins/runtime/<key>/internal/*`.
- Proxy gửi `X-Forwarded-For`, `X-Forwarded-Proto`, `X-Forwarded-Host`, `X-Forwarded-Port`; backend bật `quarkus.http.proxy.proxy-address-forwarding` và tin proxy trong compose.
- Cookie phiên phải `Secure`, `HttpOnly`, `SameSite` phù hợp khi chạy HTTPS (backend đặt theo cấu hình bảo mật hiện hành; kiểm tra lại trên domain thật trước khi mở Internet).

### 8.2. Let's Encrypt (khách có domain công khai)

1. Trỏ A/AAAA của `erp.example.com` về máy chủ; mở firewall 80/443 (và 22 nếu cần quản trị).
2. Cài `certbot` trên host hoặc dùng container certbot; cấp chứng chỉ:
   ```bash
   sudo certbot certonly --standalone -d erp.example.com
   ```
   (dừng proxy tạm thời nếu dùng `--standalone`).
3. Copy `fullchain.pem` → `<out>/secrets/tls/server.crt`, `privkey.pem` → `<out>/secrets/tls/server.key` (mode 0600, owner root).
4. Chạy stack có TLS:
   ```bash
   docker compose -p openerp-onprem --env-file <out>/.env \
     -f deployments/onprem/docker-compose.onprem.yml --profile tls up -d
   ```
5. Kiểm tra: `curl -I http://erp.example.com` → 301; `curl -I https://erp.example.com` → 200; `openssl s_client -connect erp.example.com:443 -tls1_2`.
6. Gia hạn: thêm cron/systemd timer `certbot renew --deploy-hook '<lệnh copy + docker compose exec proxy nginx -s reload>'`. `openerp doctor` không tự gia hạn, chỉ báo trạng thái.

### 8.3. Self-signed cho LAN

```bash
openssl req -x509 -newkey rsa:2048 -sha256 -days 825 -nodes \
  -keyout <out>/secrets/tls/server.key -out <out>/secrets/tls/server.crt \
  -subj "/CN=erp.lan" -addext "subjectAltName=DNS:erp.lan"
```

Trình duyệt sẽ cảnh báo cho đến khi tin cậy chứng chỉ; đây là hành vi đã biết, không fallback im lặng sang HTTP. Với CA nội bộ, phát hành `server.crt` từ CA và cài CA vào máy khách.

### 8.4. Kiểm tra cấu hình không cần chạy HTTPS

```bash
docker compose -p openerp-onprem --env-file <out>/.env \
  -f deployments/onprem/docker-compose.onprem.yml config > /dev/null
docker compose -p openerp-onprem --env-file <out>/.env \
  -f deployments/onprem/docker-compose.onprem.yml --profile tls config > /dev/null
```

Cả hai phải exit 0. Không mở trực tiếp 8080/9090 ra Internet; chỉ proxy 80/443.

## 9. Backup

```bash
node scripts/onprem/backup.mjs backup \
  --out=/var/backups/openerp \
  --passphrase-file=<out>/secrets/backup/passphrase \
  --secrets-dir=<out>/secrets
```

Archive gồm dump PostgreSQL, volume object storage, `secrets.tar.gz` (mã hóa trong archive), `manifest.json` + `SHA256SUMS`. Outer archive AES-256-CBC/PBKDF2.

```bash
node scripts/onprem/backup.mjs verify --archive=<file.enc> --passphrase-file=<file>
```

`verify` giải mã, kiểm SHA-256 từng file và in `app`/`flyway` version. Tamper → exit 1 trước khi ghi đè.

## 10. Restore

```bash
node scripts/onprem/backup.mjs restore \
  --archive=<file.enc> \
  --passphrase-file=<file> \
  --confirm
```

- Bắt buộc `--confirm`; archive hỏng/tamper dừng trước khi ghi.
- Restore vào DB tách để kiểm chứng: thêm `--target-db=openerp_restore_check` (không dừng stack, không ghi đè dữ liệu sống).
- Restore live: dừng backend/web, restore DB + volume, start lại, chờ `/q/health/ready` 200.
- RTO mục tiêu ≤ 30 phút; chưa đo trên VM sạch trong D3.

## 11. Upgrade và rollback

```bash
node scripts/onprem/upgrade.mjs \
  --bundle=dist/onprem-bundle \
  --passphrase-file=<out>/secrets/backup/passphrase \
  --env-file=<out>/.env \
  --rollback-bundle=<previous-bundle> \
  --confirm
```

Thứ tự: migration guard → backup PRE_UPGRADE bắt buộc → maintenance (stop web/backend) → verify/load image mới → start → health gate → smoke. Lỗi bất kỳ → restore backup, load lại bundle cũ nếu có, ghi incident JSON.

- DB mới hơn bundle → exit 60 `MIGRATION_GUARD_DB_AHEAD_OF_APP`.
- Không downgrade schema; rollback = restore backup + image cũ.

## 12. Doctor và chẩn đoán

```bash
node scripts/onprem/doctor.mjs \
  --bundle=dist/onprem-bundle \
  --db-container=openerp-onprem-postgres \
  --out=logs/doctor.json
```

Báo cáo: bundle version, health, container, RAM/CPU, disk, Flyway max version (theo `installed_rank`), log backend 200 dòng. Secret/PII được che; output giới hạn 10 MB. `POST /api/v1/internal/support/sessions` (header bootstrap secret) mở phiên hỗ trợ có TTL + audit khi cần nhà cung cấp truy cập.

## 13. Trạng thái kiểm chứng D3 (2026-12-08)

| Hạng mục | Trạng thái | Ghi chú |
| :--- | :--- | :--- |
| Một lệnh cài local Windows 10 + Docker Desktop, web `http://localhost:8080` | Đã chạy (Developer D3) | Evidence trong `logs/s20d3/`; QA cập nhật TR-S20-001 khi retest |
| First-run 1 BUSINESS + 1 TENANT_ADMIN, login, rerun idempotent | Đã chạy | SQL + login JSON |
| Chặn tenant thứ hai 403 + audit trước first-run | Đã chạy | `platform_audit_logs` |
| 9/9 plugin ACTIVE, 4 plugin tùy chọn cài được | Đã chạy | Inventory + SQL bảng |
| Preflight local dương/âm | Đã chạy | Log `DISK_LOW`/`PORT_IN_USE`/... |
| Backup/verify/restore DB tách/doctor | Đã chạy | Archive `.enc` |
| `compose config` mặc định + `--profile tls config` | Đã chạy | exit 0 |
| HTTPS/domain/cert/renew thật | **Not Run** | Theo quyết định D3; chỉ docs |
| VM Linux sạch ≤ 15 phút, đo RAM 8 vCPU/16 GiB | **Not Run** | Backlog production hardening |
| Cài air-gapped trên máy không Internet | **Not Run** | Cơ chế bundle đã verify |

> **QA retest D3 (2026-12-08):** `TR-S20-001` 1.2 ghi nhận **PASS — local acceptance scope (D3)**: một lệnh cài local exit 0 (454 s), 4 container healthy, web `http://localhost:8080` 200, first-run 1 BUSINESS + 1 TENANT_ADMIN, login admin, tenant thứ hai 403 + audit trước/sau first-run, 9/9 plugin ACTIVE, backup/restore/doctor/compose smoke và 7/7 test backend trên PostgreSQL/Redis thật. Các mục VM Linux/HTTPS thật/air-gap/upgrade/SaaS/browser vẫn `Not Run` — không phải tuyên bố production Pass.

## 14. Sự cố thường gặp

| Triệu chứng | Nguyên nhân | Xử lý |
| :--- | :--- | :--- |
| `UNSUPPORTED_OS` trên Windows | Thiếu `--local` | Chạy lại với `--local` |
| `DOCKER_UNAVAILABLE` | Docker Desktop chưa chạy | Khởi động Docker Desktop, chờ engine sẵn sàng |
| `DOCKER_NOT_LINUX_CONTAINERS` | Docker Desktop đang Windows containers | Chuyển sang Linux containers |
| `PORT_IN_USE` | Cổng web/80/443 bị chiếm | Dừng dịch vụ hoặc `--port=<cổng khác>` |
| `ADMIN_PASSWORD_POLICY_INVALID` | File mật khẩu admin cũ/không đạt policy | Nếu first-run chưa xong: xoá file và chạy lại; nếu đã cài: đổi mật khẩu qua UI/API rồi cập nhật file |
| `FIRST_RUN_BOOTSTRAP_PASSWORD_POLICY_INVALID` | Backend từ chối mật khẩu trước khi tạo tenant | Rotate file mật khẩu có chủ đích, xoá volume nếu DB còn sạch, chạy lại |
| `MANDATORY_SECRET_MISSING` | Thiếu file/env secret khi profile prod | Kiểm tra mount `<out>/secrets` và biến `*_FILE` |
| `SECRET_FILE_MISSING` | Sai `OPENERP_SECRETS_DIR` | Sửa `.env`, `docker compose up -d` lại |
| `health/ready` 503 read DOWN | Read datasource trỏ sai | Kiểm tra `QUARKUS_DATASOURCE_READ_JDBC_URL` |
| Register làm container exit 139 | Base image musl cũ | Dùng image jammy D3 trở lên |
| `PLUGIN_DATA_MIGRATION_PERMISSION_DENIED` | Migration chạy bằng role runtime thay vì owner | Cập nhật backend D3; kiểm tra `openerp.plugin.provisioning.username` |
| Plugin tùy chọn `INSTALL_FAILED` | Migration/schema lỗi | Xem `plugin_operation_logs`, log backend; chạy `setup/plugins/retry` |
| `MIGRATION_GUARD_DB_AHEAD_OF_APP` | DB mới hơn bundle | Dùng bundle mới hơn hoặc restore backup |
| `bundle: CHECKSUM_MISMATCH` | Bundle hỏng/tamper | Tải lại bundle, không load |
| Đăng ký công ty thứ hai bị 403 | Đúng thiết kế SINGLE_COMPANY | Dùng first-run/setup, không đăng ký công khai |
