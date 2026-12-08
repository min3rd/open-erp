# BUG-313 — Bundle on-prem không đọc secret dạng `*_FILE`; `docker compose` + installer không khởi động được backend

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint theo dõi / sprint nguồn | BUG-313 / Sprint 20 / Sprint 20 |
| Severity / trạng thái | **High** — cài theo compose/installer render ra `OPENERP_*_FILE` nhưng backend chỉ đọc biến giá trị; `QUARKUS_PROFILE=prod` fail-start trước khi health-gate / first-run / **Done (QA) — 2026-12-08 (retest TR-S20-001 1.1)** |
| Reporter / owner-agent / reviewer | QA (`TR-S20-001` 1.0) / `sdlc-developer` / QA |
| Cập nhật / baseline / môi trường | 2026-12-08 / `develop` `8281238e` + working tree Sprint 20 / Windows 10, Docker 29.6.2, PostgreSQL 16.16, Redis 7.2 |
| Input / dependency / write scope | `AC-S20-01`, `AC-S20-02`, `AC-S20-07`, `AC-S20-12`; `DES-ARCH-S20-001` §5.3–5.4 / `TASK-584`, `TASK-585`, `TASK-590` / `deployments/onprem/**`, `scripts/onprem/install.mjs`, `deployments/onprem/backend-bundle/src/main/resources/application.properties` |

## 1. Hiện tượng và hệ quả

Compose on-premise truyền secret vào container theo đường file:

- `OPENERP_SECURITY_AES_KEY_FILE=/deploy/secrets/security/aes.key`
- `OPENERP_PLUGIN_FANOUT_TOKEN_FILE=/deploy/secrets/plugin/fanout.token`
- `OPENERP_BOOTSTRAP_ADMIN_PASSWORD_FILE=/deploy/secrets/bootstrap/admin-password`

nhưng `application.properties` của bundle chỉ đọc biến **giá trị**, không đọc `*_FILE`:

- `%prod.openerp.security.aes-key=${OPENERP_SECURITY_AES_KEY}` (không có `_FILE`)
- `plugin.fanout.token=${OPENERP_PLUGIN_FANOUT_TOKEN:}` (không có `_FILE`)
- `openerp.bootstrap.admin-password-file=${OPENERP_BOOTSTRAP_ADMIN_PASSWORD_FILE:}` có khai báo nhưng không có code đọc (xem BUG-316).

Installer `scripts/onprem/install.mjs` sinh secret file và render `.env` **không** chứa `OPENERP_SECURITY_AES_KEY` hay `OPENERP_PLUGIN_FANOUT_TOKEN`. Vì vậy đúng luồng `docker compose --env-file ... up -d` sẽ làm backend exit 1, health-gate không bao giờ chạy, first-run không được gọi. Đây là lỗi tích hợp chặn toàn bộ AC-S20-01/02/07 và một phần AC-S20-12.

## 2. Tái hiện

1. Render cấu hình: `node scripts/onprem/install.mjs --skip-preflight --domain=erp.qa.example --email=admin@qa.example --company="QA" --out=logs/sprint20-qa/installer-dryrun`.
2. Kiểm tra compose: `docker compose --env-file logs/sprint20-qa/installer-dryrun/.env -f deployments/onprem/docker-compose.onprem.yml config` (exit 0, 4 service).
3. Chạy bundle prod với đúng biến compose (chỉ `*_FILE`, mount `secrets` read-only):
   `docker run --rm --network openerp-onprem -e QUARKUS_PROFILE=prod -e OPENERP_SECURITY_AES_KEY_FILE=/deploy/secrets/security/aes.key -e OPENERP_PLUGIN_FANOUT_TOKEN_FILE=/deploy/secrets/plugin/fanout.token ... openerp-backend-onprem:1.0.0`.
4. Quan sát container exit 1, log:
   - `Failed to load config value of type class java.lang.String for: openerp.security.aes-key`
   - `Failed to load config value of type class java.lang.String for: plugin.fanout-token`

## 3. Actual và expected

- **Actual:** `*_FILE` bị bỏ qua; backend dừng ở bước đọc config; fanout token không bao giờ vào `openerp.plugin.fanout.token`; không có health/first-run.
- **Expected:** installer/compose truyền secret theo một cơ chế được backend hỗ trợ (giá trị env, `file:`/`secret://` handler, hoặc `*_FILE` resolver); backend start được với secret mount read-only; fanout token có mặt ở cả `openerp.plugin.fanout.token` và `plugin.fanout.token`; không fallback thầm sang secret dev.

## 4. Sửa và re-test

| Lần / baseline / môi trường / lệnh-bước | Actual / expected | Kết quả | Evidence / QA / ngày |
| :--- | :--- | :--- | :--- |
| Lần 1 / QA TR-S20-001 1.0 / `8281238e` + working tree / Docker 29.6.2 / prod image `openerp-backend-onprem:1.0.0` | Start với `OPENERP_SECURITY_AES_KEY_FILE`/`OPENERP_PLUGIN_FANOUT_TOKEN_FILE` → exit 1, thiếu config AES/fanout | **Fail — Open** | `logs/sprint20-qa/` (log container `openerp-qa-fileenv`); `docker compose config` output; QA 2026-12-08 |
| Lần 2 / QA TR-S20-001 **1.1** / D2 rebuild / image `openerp-backend-onprem:qa2` | `docker-entrypoint.sh` stage `*_FILE` (`AES`, `FANOUT`, `MASTER`, `DB_PASSWORD`, `REDIS_PASSWORD`, JWT/bootstrap files) rồi drop UID 10001; start prod với chỉ `*_FILE` + PostgreSQL/Redis thật → `/q/health/ready` 200, DB `read=<default>=UP`, Redis `PONG`; thiếu AES ở prod → exit 78 (`MANDATORY_SECRET_MISSING`, đã quan sát khi path sai) | **Pass — Done (QA)** | `logs/s20qa2/health-ready.json`; `deployments/onprem/backend-bundle/docker-entrypoint.sh`; QA 2026-12-08 |

Yêu cầu sửa:
- Chọn một cơ chế secret file duy nhất và triển khai ở backend (ví dụ đọc `*_FILE` qua `SmallRye Config` secret handler hoặc `openerp.secret.file.*`), cập nhật compose/installer/DES cho khớp.
- Thêm guard/health check fail-closed nếu secret bắt buộc thiếu; không in giá trị.
- QA retest: start đúng compose với secret mount, `/q/health/ready` 200, fanout/internal call nhận token.

## 5. Bàn giao

Files: `deployments/onprem/docker-compose.onprem.yml`, `deployments/onprem/backend-bundle/src/main/resources/application.properties`, `scripts/onprem/install.mjs`, `deployments/onprem/backend-bundle/Dockerfile`. Không commit; QA retest trước Done.

## 6. D2 fix — 2026-12-08

| Hạng mục | Kết quả / evidence |
| :--- | :--- |
| Entrypoint đọc `*_FILE` | `deployments/onprem/backend-bundle/docker-entrypoint.sh` export `OPENERP_SECURITY_AES_KEY`, `OPENERP_PLUGIN_FANOUT_TOKEN`, `OPENERP_PLUGIN_MASTER_KEY`, `QUARKUS_DATASOURCE_PASSWORD`, `QUARKUS_REDIS_PASSWORD` từ file |
| Compose chỉ truyền file | backend env có `QUARKUS_DATASOURCE_PASSWORD_FILE`, `QUARKUS_REDIS_PASSWORD_FILE`, `OPENERP_*_FILE`; không plaintext |
| Start prod | image D2 với secret mount read-only + PostgreSQL/Redis thật → `/q/health/ready` 200 |
| Redis URL | entrypoint dựng `redis://:<password>@redis:6379` từ file khi compose không set host URL |
| Ghi chú | `OPENERP_BOOTSTRAP_ADMIN_PASSWORD_FILE` được service first-run đọc trực tiếp. |

Evidence: `logs/sprint20-d2/compose-config.yml`, `logs/sprint20-d2/health-ready.json`.
