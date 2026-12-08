# ADR-S20-003 — Backup / Restore / Upgrade / Rollback và Migration Guard

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | ADR-S20-003 / Architecture Decision Record / Sprint 20 (`sprint_20_one_click_onpremise`) |
| Trạng thái / phiên bản / cập nhật | Proposed / 1.0 / 2026-12-07 |
| Owner / reviewer | `sdlc-architect` / Self-reviewed; reviewer kỹ thuật độc lập: **Pending** |
| Đầu vào | [CONF-S20-001](../04_confirmation/01_CONF-S20-001_sprint_20_scope_and_ac.md) 1.0 (Q8, Q12, Q13; AC-S20-09/10/12); [ANL-S20-001](../02_analysis/01_ANL-S20-001_onpremise_one_click_analysis.md) mục 7/P7; [SOL-S20-001](./01_SOL-S20-001_onpremise_one_click_solution.md) mục 4.7; baseline `8281238e` |
| Đọc trước / đọc tiếp | [SOL-S20-001](./01_SOL-S20-001_onpremise_one_click_solution.md) · [CONF-S20-001](../04_confirmation/01_CONF-S20-001_sprint_20_scope_and_ac.md) / [ADR-S20-001](./02_ADR-S20-001_deployment_mode_single_company.md) · [ADR-S20-002](./03_ADR-S20-002_plugin_inprocess_vs_container.md) · [DES-DB-S20-001](../06_designs/db/01_DES-DB-S20-001_single_tenant_seed_migration_backup.md) · [DES-ARCH-S20-001](../06_designs/architecture/01_DES-ARCH-S20-001_onpremise_runtime_and_install_flow.md) |

> [!IMPORTANT]
> **Proposed, chưa Approved.** Các ngưỡng RTO/RPO, định dạng archive và migration guard là đề xuất kỹ thuật; QA phải chạy kịch bản lỗi cố ý (archive hỏng, migration fail, thiếu image) trước khi Pass AC-S20-09/10.

## 1. Bối cảnh

- 55 migration Core `V1.0.0`…`V10.2.1`; `quarkus.flyway.migrate-at-start=true`, `baseline-on-migrate=true`; chưa có guard so sánh phiên bản app/DB ([application.properties](../../../../src/backend/src/main/resources/application.properties)).
- `scripts/ops/tenant-schema-backup.mjs` và `tenant-db-ops.mjs` gắn tên container dev `openerp-postgres-primary`, database `openerp_dev`, chỉ backup schema tenant; không gồm object storage, Office, document-template, secret, toàn bộ database, dedicated DB.
- Không có lệnh backup/restore/upgrade/rollback hợp nhất; `TASK-560` (Sprint 19) còn backlog dashboard/staging restore.
- Q8: backup hằng ngày, giữ 7 bản ngày + 4 bản tuần; offsite ngoài phạm vi.
- Q12: nâng cấp thủ công có xác nhận, backup trước, health-gate, rollback; không auto-upgrade.
- Q13: backup mã hóa bằng passphrase; passphrase root-only; restore bắt buộc passphrase.
- AC-S20-09: một archive gồm DB dump nhất quán (gồm DB-per-tenant), volume storage, secret mã hóa, manifest SHA-256, version/Flyway; restore máy sạch ≤ 30 phút; archive hỏng fail trước khi ghi đè.
- AC-S20-10: upgrade N-1→N có backup, maintenance mode, Flyway, health, smoke; lỗi rollback image+data; migration guard; không auto-baseline.

## 2. Quyết định

### 2.1. Một công cụ, một định dạng archive

Công cụ: `openerp-onprem backup|restore|upgrade|rollback|doctor` (bash + Python3, chạy trên host, gọi `docker compose`/`pg_dump` trong container).

**Tên archive:** `openerp-backup-<appVersion>-<YYYYMMDDTHHMMSSZ>.tar.gz.enc`

**Cấu trúc sau khi giải mã:**

```
manifest.json                  # version, kind, created_at, app_version, flyway_max_version, bundle_digest, files[]
SHA256SUMS                     # sha256 của từng file trong archive
metadata.json                  # tenant_count, database_count, volume list, backup mode (online|quiesce), rpo
postgres/openerp.dump          # pg_dump -Fc của DB chính
postgres/dedicated/<db>.dump   # mỗi DB-per-tenant
postgres/globals.sql           # pg_dumpall --roles-only (role, hash password)
volumes/object-storage.tar
volumes/office.tar
volumes/document-template.tar
volumes/plugin-artifacts.tar
volumes/plugin-snapshots.tar   # nếu tồn tại
config/redacted.env            # env đã che secret
secrets/secrets.tar.gz.enc     # secret files, mã hóa lớp trong
```

**Quy định:**

- `manifest.json` là nguồn xác minh: mỗi file có `path`, `sha256`, `size`, `mode`; `SHA256SUMS` là bản phẳng để `sha256sum -c`.
- `secrets/secrets.tar.gz.enc` được mã hóa **lớp trong** bằng cùng key material; sau khi giải mã outer archive, secret vẫn không plaintext. Không đưa secret vào `config/redacted.env`, log, manifest.
- `postgres/globals.sql` chứa role + hash password; được coi là secret, nằm trong outer archive và không in ra.
- Không đưa `postgres_data` volume vào tar (đã có dump); không đưa Redis (cache/session) — restore làm mất session, người dùng đăng nhập lại; ghi rõ RPO.
- Không đưa image vào backup; image thuộc bundle/version.
- Archive không chứa absolute path máy build; path trong manifest là relative.

### 2.2. Mã hóa và khóa

**Chọn chính: OpenSSL AES-256-CBC + HMAC-SHA256 (encrypt-then-MAC), không thêm dependency ngoài `openssl`.**

- File `/etc/openerp/backup.key` (root 0600) chứa:
  ```
  ENC_KEY=<64 hex chars = 32 bytes>
  MAC_KEY=<64 hex chars = 32 bytes>
  ```
  Sinh bằng `openssl rand -hex 32`. Đây là "passphrase material" theo Q13; installer in một lần vị trí file, không in key.
- Mã hóa:
  1. `tar -czf plain.tar.gz -C "$STAGE" .`
  2. `openssl enc -aes-256-cbc -K "$ENC_KEY" -iv "$IV" -in plain.tar.gz -out data.enc` (IV 16 byte ngẫu nhiên, lưu 16 byte đầu file hoặc trong manifest).
  3. `openssl dgst -sha256 -mac HMAC -macopt hexkey:"$MAC_KEY" -binary data.enc > data.hmac`.
  4. Archive cuối: `header` (magic `OERPBAK1`, version, IV) + `data.enc` + `data.hmac`; hoặc tar chứa `data.enc` + `data.hmac` + `manifest.json`.
- Restore: đọc header/manifest, verify HMAC **trước khi giải mã/ghi**, giải mã ra temp, verify `SHA256SUMS`, rồi mới restore.
- Không dùng GPG làm mặc định (không đảm bảo có trên mọi host offline); có thể bổ sung `--gpg` tùy chọn sau, không thuộc AC.
- Mất `/etc/openerp/backup.key` → backup không khôi phục được; runbook yêu cầu lưu key ngoài máy (root-only, ví dụ password manager/HSM của khách); không tự sinh lại.
- `secret rotate` không đổi backup key cũ; backup cũ vẫn cần key cũ. Ghi rõ.

### 2.3. Tính nhất quán

| Chế độ | Khi dùng | Cách làm | RPO |
| :--- | :--- | :--- | :--- |
| `--online` (mặc định daily) | Backup hằng ngày, không downtime | `pg_dump -Fc` (snapshot MVCC nhất quán); tar volume object/office/doctpl/artifacts; chấp nhận file đang ghi có thể lệch vài giây | 24h (Q8) |
| `--quiesce` | Trước upgrade/mode switch/restore | Bật maintenance mode; `docker compose stop backend web`; `pg_dump`; tar volume; start lại | 0 tại thời điểm backup |
| Dedicated DB | Nếu `tenant_database_registry` có DEDICATED | Loop `pg_dump -Fc` từng DB; `pg_dumpall --roles-only` một lần | như trên |

- `pg_dump` chạy trong container `openerp-postgres` với `PGPASSWORD` từ secret; không lộ password ra process list host (dùng env file/`docker compose exec -T`).
- Volume tar dùng `tar --numeric-owner -C <volume> .`; giữ owner/perm; loại trừ file tạm (`*.tmp`, `.DS_Store`).
- Trước backup, kiểm tra dung lượng: cần ≥ 1.2× dung lượng dự kiến; nếu thiếu, fail `BACKUP_DISK_INSUFFICIENT`.
- Sau backup, verify `SHA256SUMS`, HMAC, kích thước; chỉ exit 0 khi verify Pass; ghi `backup_runs` status `SUCCESS`/`VERIFIED` qua `POST /api/v1/internal/ops/runs` (bootstrap secret, DES-API-S20-001 3.8), không SQL trực tiếp.

### 2.4. Restore

**Nguyên tắc fail-closed:** không ghi đè dữ liệu hiện có cho đến khi archive đã verify thành công và version tương thích.

Luồng:

1. Preflight: archive tồn tại; key file; dung lượng; stack hiện tại; `--allow-version-mismatch` nếu có.
2. Verify outer header/HMAC **trước khi giải mã**; nếu sai → exit `81 ARCHIVE_CORRUPT`, không đụng dữ liệu.
3. Giải mã ra temp; verify `SHA256SUMS`/manifest; nếu sai → exit `81`.
4. So `manifest.app_version` + `flyway_max_version` với bundle hiện tại:
   - khác và không có `--allow-version-mismatch` → exit `82 VERSION_MISMATCH`;
   - có cờ → cảnh báo, yêu cầu backup hiện tại trước khi restore.
5. Backup an toàn hiện tại (`--kind PRE_RESTORE`) nếu stack đang có dữ liệu; nếu không đủ chỗ → fail trước khi ghi.
6. Bật maintenance mode; stop backend/web/proxy.
7. Restore `secrets/` trước (JWT/AES/plugin master key/document-template key) — nếu thiếu, dữ liệu TOTP/credential không giải mã được.
8. Restore roles (`globals.sql`) rồi DB chính + dedicated DB; drop/create database hoặc restore vào DB mới rồi swap; ghi rõ chiến lược.
9. Restore volume object/office/doctpl/artifacts/snapshots; set owner UID 10001/999.
10. Start postgres/redis/backend/web/proxy; health-gate; smoke:
    - đếm tenant BUSINESS = 1 (SINGLE_COMPANY) hoặc đúng số backup (SAAS);
    - đăng nhập admin;
    - đếm `tenant_plugins` ledger = backup;
    - checksum một tài liệu mẫu;
    - plugin inventory ACTIVE.
11. Tắt maintenance mode; ghi `restore` audit; exit 0.

**Exit code restore:** `0` success; `81` archive corrupt/HMAC/checksum; `82` version mismatch; `83` restore failed; `84` health/smoke failed; `85` disk/preflight.

**Rollback restore lỗi:** nếu restore fail sau khi đã ghi, giữ archive + pre-restore backup; không tự chạy tiếp; operator chạy lại `restore` với pre-restore backup. Không partial restore: dùng DB mới + swap hoặc stop toàn bộ trước khi drop; nếu fail giữa chừng, khôi phục từ pre-restore backup.

### 2.5. Upgrade và rollback

**Lệnh:** `openerp-onprem upgrade --bundle <path|version> [--confirm] [--skip-smoke]` (không auto-upgrade).

Luồng:

```mermaid
flowchart TD
    A["Preflight: bundle manifest, disk >= 2x backup, version"] --> B["Backup --quiesce (PRE_UPGRADE)"]
    B --> C["Maintenance mode ON"]
    C --> D["Load/pull image mới, verify digest"]
    D --> E["Start backend mới + migration guard + Flyway"]
    E --> F["Health-gate /q/health/ready"]
    F --> G["Smoke: login, plugin inventory, CRUD read"]
    G --> H["Start web/proxy, maintenance OFF"]
    H --> I["upgrade_runs SUCCESS"]
    E -->|Fail| R["Rollback: stop, image cũ, restore backup + volume, start cũ"]
    F -->|Fail| R
    G -->|Fail| R
    R --> J["Health cũ, incident log, exit 80"]
```

**Quy định:**

- Preflight dung lượng ≥ 2× kích thước backup dự kiến; kiểm tra bundle manifest, digest, app version, `flyway_max_version`, compatibility N-1→N.
- Backup bắt buộc; nếu backup fail → không upgrade.
- Maintenance mode: proxy trả 503 + `Retry-After: 60`; backend `/q/health/ready` = 503/`maintenance`; UI hiển thị trang bảo trì (không phải modal).
- Migration guard (mục 2.6) chạy trước Flyway; `OPENERP_MIGRATION_ALLOWED=true` chỉ trong upgrade/install.
- Smoke tối thiểu: login admin, `GET /q/health/ready`, plugin inventory, một CRUD read (catalog item), một document/template metadata. Không thay thế QA E2E.
- Rollback: stop app mới; load/start image cũ; restore DB + volume từ backup `PRE_UPGRADE`; start; health; ghi `upgrade_runs.ROLLED_BACK`, incident log `/var/log/openerp/incidents/<timestamp>.log`; exit `80`.
- Không down-migration: Flyway community không undo; rollback = backup + image cũ. Ghi rõ.
- RTO mục tiêu ≤ 30 phút; RPO theo backup gần nhất (Q8 24h). Nếu backup `--quiesce` trước upgrade, RPO tại thời điểm upgrade = 0 cho dữ liệu trước upgrade.

### 2.6. Migration guard

**Thành phần:** `GuardedFlywayMigrationStrategy` (Quarkus Flyway customizer) + `MigrationGuardService`.

**Dữ liệu so sánh:**

- DB: `SELECT max(version) FROM flyway_schema_history WHERE success = true` (parse semver).
- App: `openerp.core.version` + `OPENERP_BUNDLE_VERSION` (bundle manifest).
- `deployment_settings.schema_version` (informational; nếu lệch history, history thắng).

**Quy tắc:**

| Điều kiện | Hành vi |
| :--- | :--- |
| DB chưa có `flyway_schema_history` | DB trống: cho migrate từ V1 nếu `OPENERP_MIGRATION_ALLOWED=true`; nếu không, fail `MIGRATION_REQUIRED` |
| DB max == app | No-op; startup tiếp tục |
| DB max < app, `OPENERP_MIGRATION_ALLOWED=true` | Chạy Flyway migrate; log từng version; cập nhật `schema_version` |
| DB max < app, `OPENERP_MIGRATION_ALLOWED=false` | Fail `MIGRATION_REQUIRED`; không auto-migrate |
| DB max > app | Fail `MIGRATION_DB_AHEAD_OF_APP`; không downgrade; hướng dẫn dùng đúng bundle hoặc restore |
| DB có baseline nhưng thiếu history | Fail `MIGRATION_BASELINE_UNTRUSTED`; không auto-baseline; runbook `migrate --adopt-baseline` có backup + confirm |
| Flyway migrate lỗi | Fail startup; transaction từng migration theo Flyway; không partial? Flyway có thể partial; backup trước là bắt buộc; upgrade rollback restore |

- `%prod`/on-prem: `quarkus.flyway.baseline-on-migrate=false`; `%dev` giữ `true` để không phá dev.
- `quarkus.flyway.migrate-at-start` giữ `true` nhưng qua `GuardedFlywayMigrationStrategy`; nếu Quarkus chạy Flyway trước bean customizer, chuyển sang `migrate-at-start=false` + `MigrationRunner` gọi sau guard. **Chưa kiểm chứng** cơ chế Quarkus 3.15; spike S7.
- Không auto-baseline production; không tự sửa `flyway_schema_history`.
- Plugin migration có guard riêng (`PluginMigrationExecutor` checksum/version); không dùng Flyway Core cho plugin schema.

### 2.7. Lịch backup và retention

- `openerp-onprem schedule install` tạo systemd timer (hoặc cron) chạy `backup --kind daily` hằng ngày (giờ cấu hình, mặc định 02:00 local), `--kind weekly` Chủ nhật.
- Retention: 7 daily + 4 weekly; xóa bản cũ nhất khi vượt; không xóa bản `PRE_UPGRADE`/`PRE_RESTORE` gần nhất.
- Thư mục `/var/backups/openerp` root 0700; không expose qua web.
- `doctor` cảnh báo nếu backup gần nhất > 36h hoặc dung lượng vượt ngưỡng.
- Offsite ngoài phạm vi (CONF 2.2); runbook mô tả copy archive + key ra ngoài.

### 2.8. Diagnostics

- `openerp-onprem doctor --bundle` thu:
  - `version.json` (app/bundle/OS/Docker/Compose), `health.json` (`/q/health/ready`, `/live`), `containers.json` (`docker ps`, `docker stats --no-stream`), `resources.json` (`df`, `free`, `swapon`), `migrations.json` (Flyway max, `deployment_settings`, plugin migration versions), `plugins.json` (inventory/health/last error), `logs/<container>.log` (last 2000 lines), `config/redacted.env`, `backups.json` (last 10 `backup_runs`), `tls.json` (cert expiry/chain).
  - `manifest.json` + `SHA256SUMS`; tar.gz ≤ 10 MB; chmod 0600.
- Redaction: password, token, secret, key, cookie, Authorization, `postgresql://user:pass@`, email local part, IP nội bộ (mask), đường dẫn secret. Không đưa DB dump/file người dùng.
- Exit code: `0` OK; `1` có issue Medium/High; `2` không thu được do quyền/container; in danh sách issue + hướng dẫn.

### 2.9. Phối hợp `TASK-560`

- `TASK-560` (Sprint 19, `dedicated_db_ops_backup_health`) giữ nguyên ID/file; Sprint 20 **không** tái sử dụng ID, không sửa file Sprint 19.
- Sprint 20 dùng lại logic `scripts/ops/tenant-schema-backup.mjs` nếu phù hợp, nhưng công cụ `openerp-onprem` là mới và bao phủ toàn bộ archive; không tạo dashboard trùng.
- Nếu PM nhận `TASK-560` carry-over, ghi quan hệ trong item gốc; không cấp lại số.

## 3. Phương án đã cân nhắc

| Phương án | Ưu | Nhược | Kết luận |
| :--- | :--- | :--- | :--- |
| Backup chỉ DB | Đơn giản | Mất file Office/doctpl/secret → restore không dùng được | Loại (trái AC-09) |
| Backup DB + volume, không secret | Đủ file | TOTP/plugin credential không giải mã; JWT/AES mới làm hỏng dữ liệu | Loại |
| Backup toàn bộ + GPG | Authenticated, quen thuộc | Phụ thuộc `gpg` trên host offline | Dự phòng |
| Backup toàn bộ + OpenSSL AES-CBC + HMAC | Không thêm dependency; key file 2 khóa | Phải tự đúng encrypt-then-MAC; không có AEAD | **Chọn** |
| Snapshot VM/volume | Nhanh | Không portable; không kiểm soát version; khó restore máy sạch | Không chọn |
| Auto-upgrade | Ít thao tác | Trái Q12; rủi ro rollback | Loại |

## 4. Hệ quả

### 4.1. Tích cực

- Một archive duy nhất, verify trước khi ghi; restore máy sạch có thể lặp lại.
- Secret được bảo vệ; backup không chứa secret plaintext.
- Upgrade có backup + health + smoke + rollback; migration guard fail-fast.
- Diagnostics che secret/PII; hỗ trợ khách gửi log an toàn.

### 4.2. Tiêu cực

- Archive lớn (volume + DB); cần dung lượng và thời gian; preflight disk ≥ 2× backup.
- `--online` volume có thể lệch vài giây; muốn nhất quán tuyệt đối phải `--quiesce` (downtime ngắn).
- Không down-migration; rollback phụ thuộc backup; nếu backup hỏng, không rollback.
- Mất backup key → mất khả năng restore; cần quy trình lưu key ngoài máy.
- Migration guard có thể chặn startup nếu operator deploy sai bundle; đây là hành vi mong muốn nhưng cần thông báo rõ.

### 4.3. Trung tính

- Redis không backup; session mất khi restore; người dùng đăng nhập lại.
- Plugin snapshot mặc định tắt trong `SINGLE_COMPANY`; backup toàn bộ thay thế.
- `backup_runs`/`upgrade_runs` là bảng global, không chứa dữ liệu tenant.

## 5. Kiểm chứng

| Mã | Cách kiểm | Kỳ vọng |
| :--- | :--- | :--- |
| V-01 | Backup đầy đủ trên stack có tenant + file + plugin | Archive có manifest/SHA256; exit 0; `backup_runs` SUCCESS |
| V-02 | Sửa 1 byte archive, restore | Fail trước khi ghi; exit 81; dữ liệu hiện tại nguyên |
| V-03 | Restore archive version khác không cờ | Exit 82; không ghi |
| V-04 | Restore máy sạch cùng version | ≤30 phút; đếm tenant/admin/plugin/checksum Pass; health |
| V-05 | Upgrade N-1→N happy path | Backup trước; migration; health; smoke; exit 0 |
| V-06 | Upgrade migration fail cố ý | Rollback image+backup; health cũ; exit 80; incident log |
| V-07 | DB max > app | Startup fail `MIGRATION_DB_AHEAD_OF_APP`; không downgrade |
| V-08 | App > DB với `MIGRATION_ALLOWED=false` | Fail `MIGRATION_REQUIRED`; không auto-migrate |
| V-09 | DB-per-tenant bật | Archive có `postgres/dedicated/*.dump`; restore đủ; tenant đăng nhập |
| V-10 | `doctor --bundle` | ≤10MB; không có secret/PII; có version/health/log/migration |
| V-11 | Backup key mất | Restore fail rõ; không tự sinh key; runbook |
| V-12 | Backup schedule | 7 daily + 4 weekly; `doctor` cảnh báo nếu quá 36h |

## 6. Đã kiểm chứng / Chưa kiểm chứng

- **Đã kiểm chứng:** 55 migration; `migrate-at-start`/`baseline-on-migrate` hiện tại; script backup dev chỉ schema; `TASK-560` backlog; volume/property storage; Docker Compose hiện trạng.
- **Chưa kiểm chứng:** `GuardedFlywayMigrationStrategy` chạy trước Flyway trong Quarkus 3.15; `pg_dump` dedicated DB list; tar volume consistency; OpenSSL encrypt-then-MAC implementation; restore máy sạch ≤30 phút; rollback image+DB; doctor redaction; backup schedule systemd/cron trên Ubuntu/Debian.
- **Phụ thuộc:** ADR-002 (in-process) cho plugin ledger/migration; ADR-001 (mode switch) gọi backup; QA VM sạch.

## 7. Lịch sử

| Phiên bản | Ngày | Thay đổi | Người review/phê duyệt và nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-07 | Đề xuất archive đầy đủ, mã hóa OpenSSL + HMAC, restore/upgrade/rollback, migration guard, RTO/RPO, diagnostics, phối hợp TASK-560 | `sdlc-architect`, Self-reviewed; reviewer/PM Pending; chưa Approved |
