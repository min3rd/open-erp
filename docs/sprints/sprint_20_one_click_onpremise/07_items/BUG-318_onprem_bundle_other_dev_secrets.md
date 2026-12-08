# BUG-318 — Bundle còn secret dev khác (AES, plugin master key, MinIO) và installer thiếu secret bắt buộc AC-S20-07

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint theo dõi / sprint nguồn | BUG-318 / Sprint 20 / Sprint 20 |
| Severity / trạng thái | **High** — artifact bàn giao chứa khóa AES/plugin-master/MinIO dev; installer không sinh plugin credentials master key/setup token/backup key theo AC-S20-07 / **Done (QA) — 2026-12-08 (retest TR-S20-001 1.1; rotate rehearsal Not Run)** |
| Reporter / owner-agent / reviewer | QA (`TR-S20-001` 1.0) / `sdlc-developer` / QA |
| Cập nhật / baseline / môi trường | 2026-12-08 / `develop` `8281238e` + working tree Sprint 20 / Windows + Docker; build bundle `fast-jar` |
| Input / dependency / write scope | `AC-S20-07`; `DES-ARCH-S20-001` §5.3 / `TASK-584`, `TASK-590` / `deployments/onprem/backend-bundle/src/main/resources/application.properties`, `scripts/onprem/install.mjs` |

## 1. Hiện tượng và hệ quả

Ngoài private key (BUG-311) và mật khẩu DB/Redis (BUG-312), `application.properties` của bundle còn giữ các secret dev không phải `%prod`:

- `openerp.security.aes-key=<AES-256 dev key>` (dòng 102; `%prod` override nhưng giá trị vẫn nằm trong artifact).
- `openerp.plugin.credentials.master-key=<plugin master key dev>` (dòng 188; không có override `%prod` trong file).
- `openerp.storage.minio.access-key=openerp` / `openerp.storage.minio.secret-key=<dev secret>` (dòng 192–193).

Installer `scripts/onprem/install.mjs` chỉ sinh 11 secret: JWT public/private, AES, DB, Redis, bootstrap secret, admin password, fanout token, document-template signed/verify/data. **Không** sinh `plugin_master_key` (AC-S20-07 yêu cầu 32 byte), `setup_token` (DES-ARCH §5.3), `backup.key` (root-only) và không có lệnh rotate/runbook khi mất secret. Vì vậy plugin credentials master key vẫn là giá trị dev đã biết trong repo; mất passphrase/secret không có quy trình.

## 2. Tái hiện

1. Build bundle: `mvn -f deployments/onprem/backend-bundle/pom.xml clean package -DskipTests -Dquarkus.package.type=fast-jar`.
2. Mở `deployments/onprem/backend-bundle/target/quarkus-app/app/openerp-backend-onprem-1.0.0-SNAPSHOT.jar`; trích `application.properties`.
3. Quan sát dòng 102/188/192–193 còn giá trị dev; `grep -c 'openerp.security.aes-key'` = 4, `openerp.plugin.credentials.master-key` = 1, `openerp.storage.minio.secret-key` = 1.
4. Chạy `node scripts/onprem/install.mjs --skip-preflight ...`; đọc `install-summary.json` → 11 `secret_files`, không có plugin master/setup/backup key.

## 3. Actual và expected

- **Actual:** artifact chứa AES/plugin-master/MinIO dev; installer không sinh plugin master key/setup token/backup key; không có rotate/runbook.
- **Expected:** không còn bất kỳ secret dev/default trong artifact (AC-S20-07 denylist mở rộng); mọi secret bắt buộc do installer sinh tại chỗ, file 0600 root/user dịch vụ; có lệnh kiểm tra/rotate và runbook khi mất secret (không tự sinh lại).

## 4. Sửa và re-test

| Lần / baseline / môi trường / lệnh-bước | Actual / expected | Kết quả | Evidence / QA / ngày |
| :--- | :--- | :--- | :--- |
| Lần 1 / QA TR-S20-001 1.0 / `8281238e` + working tree / build bundle fast-jar | App jar còn AES/plugin-master/MinIO dev; installer 11 secret, thiếu plugin master/setup/backup | **Fail — Open** | `logs/sprint20-qa/` (`unzip -p ... application.properties` counts), `installer-dryrun/install-summary.json`; QA 2026-12-08 |
| Lần 2 / QA `TR-S20-001` **1.1** / D2 rebuild / `install.mjs` + guard | App jar: AES/plugin-master/MinIO đều `${ENV:}` (0 literal); guard `check-distribution` OK, negative exit 1. Installer sinh **14 secret** khai báo (+6 TLS): `plugin/master.key` 32 byte, `bootstrap/setup.token`, `backup/passphrase`, JWT, AES, DB, Redis, bootstrap, admin, fanout, doctpl x3; `.env` 0 giá trị secret; compose mount `*_FILE`. Rotate/runbook có trong deployment guide §5 nhưng chưa diễn tập trên VM — **Not Run** | **Pass — Done (QA)** | `logs/s20qa2/installer/install-summary.json`, `logs/s20qa2/installer/.env`, `logs/s20qa2/build-manifest.log`; QA 2026-12-08 |

Yêu cầu sửa:
- Loại bỏ giá trị dev khỏi mọi profile của bundle; `%prod` fail-closed khi thiếu env/file.
- Bổ sung sinh `plugin_master_key` 32 byte, `setup_token`, `backup.key` root-only; map vào property tương ứng; thêm guard quét denylist AC-S20-07 trên artifact.
- QA retest: grep artifact = 0; start prod với secret mount; rotate/doctor runbook.

## 5. Bàn giao

Files: `deployments/onprem/backend-bundle/src/main/resources/application.properties`, `scripts/onprem/install.mjs`, guard build. Không commit; QA retest trước Done.

## 6. D2 fix — 2026-12-08

| Hạng mục | Kết quả / evidence |
| :--- | :--- |
| Bỏ AES/plugin-master/MinIO dev | bundle config dùng `${OPENERP_SECURITY_AES_KEY:}`, `${OPENERP_PLUGIN_MASTER_KEY:}`, MinIO env rỗng; guard quét literal |
| Installer | sinh 14 secret: thêm `plugin/master.key` (32 byte Base64), `bootstrap/setup.token`, `backup/passphrase`; tất cả mode 0600 |
| Compose | mount `plugin/master.key`, bootstrap secret, admin password, fanout token, AES; backend chỉ nhận `*_FILE` |
| Guard | `check-distribution.mjs` OK; negative literal exit 1 |
| Còn lại | rotate/runbook mô tả trong deployment guide; chưa diễn tập rotate trên VM — **Not Run** |

Evidence: `logs/d2-runtime/install-summary.json`, `logs/d2-runtime/.env`, `logs/d2-guard.log`.
