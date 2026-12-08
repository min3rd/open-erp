# Hướng Dẫn Triển Khai On-Premise (Single-Company)

| Trường | Giá trị |
| :--- | :--- |
| Phạm vi | Sprint 20 / FEAT-65, FEAT-66, FEAT-69, FEAT-70 |
| Đối tượng | Kỹ sư triển khai, quản trị hệ thống khách hàng |
| Trạng thái | D2 — cập nhật theo triển khai thực tế; phần chưa chạy được ghi rõ |
| Liên quan | [Đọc sprint 20](../sprints/sprint_20_one_click_onpremise/00_READING_GUIDE.md) · [User guide first-run](../06_user_guides/sprint_20_first_run_user_guide.md) · [Bundle build](../08_developer_guides/onprem_bundle_build.md) |

> Tài liệu này mô tả bundle on-premise: một tiến trình backend Quarkus chứa 9 plugin in-process, PostgreSQL, Redis, web tĩnh và proxy TLS tùy chọn. Không dùng Kafka/MongoDB/MinIO/plugin container trong cấu hình mặc định.

## 1. Kiến trúc và cổng

| Thành phần | Image mặc định | Cổng | Ghi chú |
| :--- | :--- | :--- | :--- |
| backend | `openerp-backend-onprem:1.0.0` | 8080 (HTTP), 9090 (gRPC nội bộ) | Base `eclipse-temurin:21-jre-jammy` (glibc, Argon2) |
| web | `openerp-web-onprem:1.0.0` | 8080 → host `${OPENERP_HTTP_PORT:-8080}` | SPA + proxy `/api`, `/q` |
| postgres | `postgres:16-alpine` | nội bộ 5432 | Mật khẩu đọc từ `/run/secrets/db/password` |
| redis | `redis:7.2-alpine` | nội bộ 6379 | Mật khẩu đọc từ `/run/secrets/redis/password` |
| proxy (profile `tls`) | `nginx:1.27-alpine` | 80/443 | Chỉ bật khi có domain/TLS |

Mạng Compose: `openerp-onprem`. Volume: `openerp-onprem-pgdata`, `openerp-onprem-redisdata`, `openerp-onprem-storage`.

## 2. Yêu cầu máy chủ

- Linux x86_64, 8 vCPU, 16 GiB RAM khuyến nghị (tối thiểu 8 GiB), ≥160 GB đĩa.
- Docker Engine ≥ 24 và Docker Compose plugin ≥ 2.20 (khuyến nghị 29.x/5.x như môi trường QA).
- JDK không cần trên máy đích; chỉ cần với máy build bundle.
- Domain và bản ghi DNS trỏ về máy chủ nếu dùng HTTPS. Air-gapped cần bundle image offline.

## 3. Cài đặt online (một lệnh)

```bash
# Trên máy chủ đích (Linux), từ thư mục giải nén bundle
node scripts/onprem/install.mjs \
  --domain=erp.example.com \
  --email=admin@example.com \
  --company="Acme" \
  --admin-name="Acme Admin"
```

Installer thực hiện:

1. Preflight: OS/arch, Docker/Compose, RAM, domain hoặc `--allow-http`.
2. Sinh secret 0600 trong `<out>/secrets/`:
   - `jwt/privateKey.pem`, `jwt/publicKey.pem`
   - `security/aes.key` (32 byte Base64)
   - `db/password`, `redis/password`
   - `bootstrap/bootstrap.secret`, `bootstrap/admin-password`, `bootstrap/setup.token`
   - `plugin/fanout.token`, `plugin/master.key` (32 byte Base64)
   - `backup/passphrase`
   - `doctpl/signed.secret`, `doctpl/verify.secret`, `doctpl/data.secret`
   - mTLS CA/server/client nếu có `openssl`
3. Render `<out>/.env` (không chứa giá trị secret) và `proxy/nginx.conf`.
4. Ghi `install-summary.json` (đường dẫn + SHA-256 secret, không giá trị).

Sau đó khởi động:

```bash
docker compose \
  --env-file <out>/.env \
  -f deployments/onprem/docker-compose.onprem.yml \
  up -d
```

Backend tự chạy first-run sau Flyway khi có `OPENERP_BOOTSTRAP_BUSINESS_NAME`, `OPENERP_BOOTSTRAP_ADMIN_EMAIL`, `OPENERP_BOOTSTRAP_ADMIN_PASSWORD_FILE` và bootstrap secret. Nếu không, gọi:

```bash
curl -fsS http://127.0.0.1:8080/api/v1/setup/status
./openerp-onprem first-run --company "Acme" --slug acme --admin-email admin@example.com
```

hoặc POST `/api/v1/setup/first-run` với header `X-OPENERP-BOOTSTRAP-SECRET` (đọc từ file bootstrap secret). Không gửi secret qua URL.

Nếu first-run được defer, backend đọc `OPENERP_SETUP_TOKEN_FILE` (installer sinh `bootstrap/setup.token`) và lưu SHA-256 + thời hạn 60 phút vào `deployment_settings.setup_token_hash`; wizard `/setup` bước 3 gửi token một lần trong body `setup_token`. Token bị xóa sau first-run.

Kiểm tra:

```bash
curl -fsS http://127.0.0.1:8080/q/health/ready
curl -fsS http://127.0.0.1:8080/api/v1/deployment/context
docker ps --filter name=openerp-onprem
```

Kỳ vọng: `health/ready` 200 (`db`, `redis`, read datasource, plugin UP), context trả `single_company=true`, `registration_enabled=false`.

## 4. Cài đặt offline / air-gapped

Trên máy có Internet:

```bash
node scripts/onprem/bundle-images.mjs --out=dist/onprem-bundle
node scripts/onprem/bundle-images.mjs --verify=dist/onprem-bundle
```

Sao chép `dist/onprem-bundle/` (5 image, `manifest.json`, `SHA256SUMS`, `VERSION`) sang máy đích. Trên máy đích:

```bash
node scripts/onprem/bundle-images.mjs --verify=dist/onprem-bundle
node scripts/onprem/bundle-images.mjs --load=dist/onprem-bundle
docker compose --env-file <out>/.env -f deployments/onprem/docker-compose.onprem.yml up -d --pull never
```

`--verify` fail-closed (exit 20) khi thiếu file, thiếu image hoặc SHA-256 lệch; không load image lỗi.

## 5. Secret và vòng đời

- Mọi secret bắt buộc được truyền bằng `*_FILE` và được entrypoint export trước khi JVM chạy (`docker-entrypoint.sh`).
- Container backend khởi động bằng root chỉ để đọc file 0600, stage JWT/bootstrap/admin-password sang `/run/openerp` (owner UID 10001) rồi `setpriv` hạ quyền trước khi chạy Java; tiến trình Java chạy UID 10001. Installer (khi chạy root) chown file Redis password cho UID 999.
- `QUARKUS_PROFILE=prod` fail-closed nếu thiếu DB password, AES key, plugin master key hoặc JWT key path.
- Artifact không chứa `*.pem` hay mật khẩu dev; build guard `scripts/onprem/check-distribution.mjs` chặn nếu phát hiện.
- Không sửa file secret bằng tay. Rotate:
  - JWT: sinh cặp khóa mới, thay file, restart backend; token cũ hết hạn theo TTL 15 phút.
  - AES: chỉ rotate khi có kế hoạch re-encrypt TOTP secret; hỏi nhà cung cấp.
  - DB/Redis: đổi trong PostgreSQL/Redis trước, cập nhật file, restart service liên quan.
  - Plugin master key: rotate sẽ làm credential plugin cũ không đọc được; chạy quy trình nhà cung cấp.
- Sao lưu `secrets/` ngoài máy chủ; mất `backup/passphrase` thì archive không khôi phục được.

## 6. HTTPS và reverse proxy

- `--domain` bật profile `tls`; render `proxy/nginx.conf` với `server_name`, redirect 301 HTTP→HTTPS, TLS 1.2/1.3, chặn `/api/v1/internal/*` từ Internet.
- Đặt chứng chỉ tại `<out>/secrets/tls/` (hoặc `OPENERP_CERTS_DIR`). Let's Encrypt chưa có job tự động trong bundle này; dùng certbot bên ngoài hoặc chứng chỉ do khách hàng cấp, sau đó `docker compose --profile tls up -d proxy`.
- Kiểm tra: `curl -I http://erp.example.com` → 301; `curl -I https://erp.example.com` → 200; `openssl s_client -connect erp.example.com:443 -tls1_2`.
- Không mở trực tiếp cổng 8080/9090 ra Internet; chỉ proxy 80/443.

## 7. Backup

```bash
node scripts/onprem/backup.mjs backup \
  --out=/var/backups/openerp \
  --passphrase-file=<out>/secrets/backup/passphrase \
  --secrets-dir=<out>/secrets
```

Archive gồm dump PostgreSQL (`pg_dump`), volume object storage, `secrets.tar.gz` (mã hóa trong archive), `manifest.json` + `SHA256SUMS`. Outer archive AES-256-CBC/PBKDF2.

Kiểm tra định kỳ:

```bash
node scripts/onprem/backup.mjs verify --archive=<file.enc> --passphrase-file=<file>
```

`verify` giải mã, kiểm SHA-256 từng file và in `app`/`flyway` version. Tamper → exit 1 trước khi ghi đè.

## 8. Restore

```bash
node scripts/onprem/backup.mjs restore \
  --archive=<file.enc> \
  --passphrase-file=<file> \
  --confirm
```

- Bắt buộc `--confirm`; archive hỏng/tamper dừng trước khi ghi.
- Dừng backend/web, restore DB + volume, start lại, chờ `/q/health/ready` 200.
- Khôi phục trên máy sạch: cài bundle + secret mới/khôi phục secret cũ, load image, tạo DB trống, chạy restore như trên.
- RTO mục tiêu ≤30 phút; chưa đo trên VM sạch trong D2 (xem mục 11).

## 9. Upgrade và rollback

```bash
node scripts/onprem/upgrade.mjs \
  --bundle=dist/onprem-bundle \
  --passphrase-file=<out>/secrets/backup/passphrase \
  --env-file=<out>/.env \
  --rollback-bundle=<previous-bundle> \
  --confirm
```

Thứ tự: migration guard → backup PRE_UPGRADE bắt buộc (tự tạo nếu không truyền `--backup`) → maintenance (stop web/backend) → verify/load image mới → start → health gate → smoke (`deployment/context`, `health/live`, `setup/status`). Lỗi bất kỳ → restore backup, load lại bundle cũ nếu có, ghi incident JSON.

Migration guard:

- DB mới hơn bundle → exit 60 `MIGRATION_GUARD_DB_AHEAD_OF_APP`.
- Không downgrade schema; rollback = restore backup + image cũ.

## 10. Doctor và chẩn đoán

```bash
node scripts/onprem/doctor.mjs \
  --bundle=dist/onprem-bundle \
  --out=logs/doctor.json
```

Báo cáo: bundle version, health, container, RAM/CPU, disk, Flyway max version (theo `installed_rank`, đã sửa lexicographic), log backend 200 dòng. Secret/PII được che; output giới hạn 10 MB. `POST /api/v1/internal/support/sessions` (header bootstrap secret) mở phiên hỗ trợ có TTL + audit khi cần nhà cung cấp truy cập.

## 11. Trạng thái kiểm chứng D2

| Hạng mục | Trạng thái | Ghi chú |
| :--- | :--- | :--- |
| Build bundle + guard phân phối | Đã chạy trên Windows | Xem item BUG-311/312/318 |
| Start backend với secret mount + PostgreSQL/Redis thật | Đã chạy cục bộ (host) | Không thay thế VM Linux |
| compose config / offline bundle verify | Đã chạy | Tamper/missing fail-closed |
| `install.mjs` trên Linux sạch | **Not Run** | Không có VM Linux |
| HTTPS/domain/cert renew | **Not Run** | Không có domain/VM |
| Restore trên máy sạch ≤30 phút | **Not Run** | Không có VM sạch |
| Upgrade N-1→N + rollback | **Not Run** | Không có bundle N-1 |
| Đo RAM 25 phiên 8 vCPU/16 GiB | **Not Run** | Không có cấu hình chuẩn |

Không có ảnh nghiệm thu UI cho các mục Not Run; không tạo ảnh giả.

## 12. Sự cố thường gặp

| Triệu chứng | Nguyên nhân | Xử lý |
| :--- | :--- | :--- |
| `MANDATORY_SECRET_MISSING` | Thiếu file/env secret khi profile prod | Kiểm tra mount `<out>/secrets` và biến `*_FILE` |
| `SECRET_FILE_MISSING` | Sai `OPENERP_SECRETS_DIR` | Sửa `.env`, `docker compose up -d` lại |
| `health/ready` 503 read DOWN | Read datasource trỏ sai | Kiểm tra `QUARKUS_DATASOURCE_READ_JDBC_URL`; D2 đã mặc định service `postgres` |
| Register làm container exit 139 | Base image musl cũ | Dùng image jammy D2 trở lên; không quay lại alpine |
| `MIGRATION_GUARD_DB_AHEAD_OF_APP` | DB mới hơn bundle | Dùng bundle mới hơn hoặc restore backup |
| `bundle: CHECKSUM_MISMATCH` | Bundle hỏng/tamper | Tải lại bundle, không load |
| Đăng ký công ty thứ hai bị 403 | Đúng thiết kế SINGLE_COMPANY | Dùng first-run/setup, không đăng ký công khai |
