# Operator Runbook — Open-ERP On-Premise (Single-Company)

| Trường | Giá trị |
| :--- | :--- |
| Phạm vi | Sprint 20 / FEAT-65, FEAT-66, FEAT-69, FEAT-70 |
| Đối tượng | Người vận hành hệ thống on-premise (không cần đọc mã nguồn) |
| Trạng thái | D3 — phản ánh một lệnh cài local Windows 10 + Docker Desktop và nhánh Linux production |
| Liên quan | [Deployment guide](./onpremise_deployment_guide.md) · [User guide first-run](../06_user_guides/sprint_20_first_run_user_guide.md) |

> Quy ước: `<out>` là thư mục runtime, mặc định `deployments/onprem/runtime`. Mọi lệnh dưới đây chạy từ thư mục repository/bundle. Không in hoặc gửi giá trị secret qua chat/email không mã hóa.

## 1. Cài đặt

### 1.1. Local Windows 10 + Docker Desktop

Điều kiện: Docker Desktop đang chạy ở chế độ Linux containers; Node.js ≥ 20.

```bash
node scripts/onprem/install.mjs --local --email=admin@example.com --company="Open ERP"
```

Kết quả: web tại `http://localhost:8080`, 4 container healthy, 1 công ty + 1 admin, 9/9 plugin ACTIVE.

### 1.2. Linux production

```bash
node scripts/onprem/install.mjs --domain=erp.example.com \
  --email=admin@example.com --company="Acme" --admin-name="Acme Admin"
```

Kiểm tra nhanh:

```bash
docker ps --filter name=openerp-onprem
curl -fsS http://127.0.0.1:8080/q/health/ready
curl -fsS http://127.0.0.1:8080/api/v1/setup/status
```

### 1.3. Cài lại / resume

| Tình huống | Lệnh |
| :--- | :--- |
| Tiếp tục sau lỗi mạng/image | `node scripts/onprem/install.mjs ... --resume` |
| Cài lại từ đầu (giữ secret, xoá dữ liệu on-prem) | `node scripts/onprem/install.mjs ... --fresh` |
| Build lại image sau khi cập nhật mã | `node scripts/onprem/install.mjs ... --rebuild` |
| Nạp image từ bundle offline | `node scripts/onprem/install.mjs ... --bundle-dir=dist/onprem-bundle` |

`--fresh` chỉ xoá container/volume `openerp-onprem-*`; không đụng PostgreSQL/Redis dev.

## 2. Start / stop / status

```bash
# start
docker compose -p openerp-onprem --env-file <out>/.env \
  -f deployments/onprem/docker-compose.onprem.yml up -d

# TLS (Linux có domain)
docker compose -p openerp-onprem --env-file <out>/.env \
  -f deployments/onprem/docker-compose.onprem.yml --profile tls up -d

# status
docker compose -p openerp-onprem --env-file <out>/.env \
  -f deployments/onprem/docker-compose.onprem.yml ps

# logs
docker compose -p openerp-onprem --env-file <out>/.env \
  -f deployments/onprem/docker-compose.onprem.yml logs -f backend web

# stop (giữ dữ liệu)
docker compose -p openerp-onprem --env-file <out>/.env \
  -f deployments/onprem/docker-compose.onprem.yml down
```

Không dùng `-v` trừ khi chủ đích xoá dữ liệu on-prem. Không stop/xoá container dev `openerp-postgres-primary`, `openerp-redis`.

## 3. Kiểm tra sức khỏe

| Hạng mục | Lệnh | Kỳ vọng |
| :--- | :--- | :--- |
| Container | `docker ps --filter name=openerp-onprem` | 4 container `healthy` |
| Backend ready | `curl -fsS http://127.0.0.1:8080/q/health/ready` | HTTP 200, DB/Redis `UP` |
| Web | `curl -fsS http://127.0.0.1:8080/` | HTTP 200 HTML |
| Setup | `curl -fsS http://127.0.0.1:8080/api/v1/setup/status` | `READY` |
| Redis | `docker exec openerp-onprem-redis sh -c 'redis-cli --no-auth-warning -a "$(cat /run/secrets/redis/password)" ping'` | `PONG` |
| PostgreSQL | `docker exec openerp-onprem-postgres pg_isready -U openerp -d openerp` | accepting connections |
| Plugin | đăng nhập lấy Bearer rồi `GET /api/v1/plugins/inprocess/inventory` | 9 item `ACTIVE` |

## 4. Tài khoản và bảo mật

- Email admin do installer nhận qua `--email`; mật khẩu trong `<out>/secrets/bootstrap/admin-password` (0600).
- Chủ công ty đổi mật khẩu ngay sau đăng nhập: **Tài khoản → Bảo mật → Đổi mật khẩu**, hoặc `POST /api/v1/account/change-password`.
- Không có đăng ký công khai; tenant thứ hai bị 403 và ghi audit.
- Support mode (nhà cung cấp) mặc định tắt; bật bằng API nội bộ có bootstrap secret, TTL và audit, không dùng mật khẩu master chung.

## 5. Backup

```bash
node scripts/onprem/backup.mjs backup \
  --out=/var/backups/openerp \
  --passphrase-file=<out>/secrets/backup/passphrase \
  --secrets-dir=<out>/secrets
```

- Archive `.enc` + manifest SHA-256; lưu passphrase **tách** khỏi archive.
- Lịch khuyến nghị: hằng ngày, giữ 7 bản ngày + 4 bản tuần; kiểm tra `verify` hằng tuần.
- Không copy archive lên cùng máy chủ nếu muốn chống mất máy.

```bash
node scripts/onprem/backup.mjs verify --archive=<file.enc> --passphrase-file=<file>
```

## 6. Restore

```bash
# kiểm chứng vào DB tách (không dừng hệ thống)
node scripts/onprem/backup.mjs restore --archive=<file.enc> \
  --passphrase-file=<file> --target-db=openerp_restore_check --confirm
```

Restore live (ghi đè dữ liệu hiện tại):

1. Thông báo downtime.
2. `docker compose ... stop backend web`.
3. `node scripts/onprem/backup.mjs restore ... --confirm`.
4. `docker compose ... start backend web`; chờ `/q/health/ready` 200.
5. Kiểm tra số tenant/user, đăng nhập admin, inventory plugin.

RTO mục tiêu ≤ 30 phút với dữ liệu ≤ 5 GB (chưa đo trên VM sạch D3).

## 7. Upgrade / rollback

```bash
node scripts/onprem/upgrade.mjs --bundle=dist/onprem-bundle-vN \
  --passphrase-file=<out>/secrets/backup/passphrase \
  --env-file=<out>/.env --rollback-bundle=<bundle-vN-1> --confirm
```

- Bắt buộc backup thành công trước khi nâng.
- DB mới hơn bundle bị chặn `MIGRATION_GUARD_DB_AHEAD_OF_APP` (exit 60).
- Lỗi giữa chừng: script tự restore backup + image cũ và ghi incident; nếu không, làm theo mục 6.
- Không down-migration; quay lui bằng restore backup.

## 8. Doctor

```bash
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
| Plugin master key | Quy trình nhà cung cấp | Credential cũ không đọc được |

Mất toàn bộ `<out>/secrets`: khôi phục từ backup secret ngoài máy chủ. Installer **không** tự sinh lại secret đang được dùng; nếu không có backup, phải cài lại và restore dữ liệu.

## 10. Sự cố nhanh

| Triệu chứng | Kiểm tra | Xử lý |
| :--- | :--- | :--- |
| Web không mở | `docker ps`, `docker logs openerp-onprem-web` | Chờ backend healthy; xem log |
| `health/ready` 503 | `docker logs openerp-onprem-backend --tail=200` | Thiếu secret/mount, DB/Redis chưa lên |
| Login admin fail | So file mật khẩu với mật khẩu đã đổi | Đổi lại qua UI/API hoặc khôi phục quy trình |
| Plugin tùy chọn FAILED | `plugin_operation_logs`, log backend | Sửa migration/quyền, cài lại plugin |
| Ổ đĩa đầy | `df -h`, `docker system df` | Dọn log/backup cũ; không xoá volume |
| Clock skew | `timedatectl` / `w32tm /query /status` | Đồng bộ NTP rồi rerun preflight |
| TLS hết hạn | `openssl s_client -connect <domain>:443` | Gia hạn certbot, reload proxy |

## 11. Liên hệ leo thang

1. Thu `doctor.json`, log backend 200 dòng, `docker ps`, phiên bản bundle.
2. Không gửi secret, file PEM, mật khẩu hay dữ liệu cá nhân.
3. Mở ticket cho nhà cung cấp; nếu cần support mode, bật phiên có TTL qua API nội bộ và ghi lại audit.
