# Thiết Kế CSDL — Single-Company Seed, Migration Guard và Backup/Restore Metadata

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | DES-DB-S20-001 / Design (Database) / Sprint 20 (`sprint_20_one_click_onpremise`) |
| Trạng thái / phiên bản / cập nhật | Draft (Proposed) / 1.1 / 2026-12-07 |
| Owner / reviewer | `sdlc-architect` / Self-reviewed; reviewer kỹ thuật độc lập và PM: **Pending** |
| Đầu vào | [ADR-S20-001](../../05_solutions/02_ADR-S20-001_deployment_mode_single_company.md); [ADR-S20-002](../../05_solutions/03_ADR-S20-002_plugin_inprocess_vs_container.md) 1.1 (D-04/D-05); [ADR-S20-003](../../05_solutions/04_ADR-S20-003_backup_restore_upgrade_migration_guard.md); [DES-ARCH-S20-001](../architecture/01_DES-ARCH-S20-001_onpremise_runtime_and_install_flow.md) 1.1; [CONF-S20-001](../../04_confirmation/01_CONF-S20-001_sprint_20_scope_and_ac.md) AC-S20-04/09/10/12; baseline `8281238e` |
| Đọc trước / đọc tiếp | [DES-ARCH-S20-001](../architecture/01_DES-ARCH-S20-001_onpremise_runtime_and_install_flow.md) · [ADR-S20-003](../../05_solutions/04_ADR-S20-003_backup_restore_upgrade_migration_guard.md) / [DES-API-S20-001](../api/01_DES-API-S20-001_first_run_health_diagnostics.md) · [DES-UI-S20-001](../ui/01_DES-UI-S20-001_first_run_single_company.md) |

> [!IMPORTANT]
> **Chưa phải Design ready.** DDL dưới đây là đề xuất; Developer chỉ tạo migration sau khi PM chốt Design ready. Không sửa migration cũ, không fork schema.

> Nhãn: **Đã triển khai** = có tại baseline; **Đề xuất** = migration mới Sprint 20; **Chưa kiểm chứng** = cần test PostgreSQL thật.

## 1. Nguyên tắc CSDL

1. **Không fork schema:** `SINGLE_COMPANY` và `SAAS` dùng cùng bộ migration, cùng bảng/cột/index; khác dữ liệu seed và deployment mode.
2. **Không bỏ `tenant_id`/RLS:** mọi bảng tenant hiện có giữ nguyên; bảng mới của Sprint 20 là bảng **platform-global**, không chứa dữ liệu tenant.
3. **Migration tăng dần:** chỉ thêm bảng/cột/index; không drop/rename; rollback = backup + image cũ, không down-migration.
4. **Fail-closed:** first-run/migration guard/support session phải từ chối khi trạng thái không hợp lệ, không fallback im lặng.
5. **Không H2/in-memory:** test trên PostgreSQL 16 + Redis thật, có migration/seed.
6. **PII tối thiểu:** `deployment_settings.admin_email` là PII; API public chỉ trả masked; diagnostics che.

## 2. Hiện trạng liên quan (Đã triển khai)

| Hạng mục | Hiện trạng | Ảnh hưởng |
| :--- | :--- | :--- |
| Migration Core | 55 file `V1.0.0`…`V10.2.1`; `quarkus.flyway.migrate-at-start=true`, `baseline-on-migrate=true` | Sprint 20 thêm `V10.3.x`; đổi baseline on-prem/prod |
| RLS | `V10.0.0__core_rls_tenant_isolation.sql` bật FORCE RLS cho bảng có `tenant_id`, allowlist bảng global | Bảng mới không có `tenant_id` → không vào vòng RLS; cần grant riêng |
| `openerp_app` | Role runtime `NOBYPASSRLS`; grant SELECT/INSERT/UPDATE/DELETE trên bảng public hiện có | Bảng mới cần grant tường minh |
| Tenant registry | `tenant_database_registry` (`tenant_id`, `tier`, `jdbc_url`, `status`) | Backup DB-per-tenant đọc bảng này; parse `jdbc_url` để lấy database name |
| Tenant/User | `tenants`, `users`, `user_tenants`, `user_credentials`, `user_profiles` | First-run dùng lại nghiệp vụ, không tạo bảng mới |
| Plugin | `plugin_catalog`, `plugin_versions`, `tenant_plugins`, `sys_entity_registry` | Provision in-process dùng lại; không đổi schema |
| Backup dev | `scripts/ops/tenant-schema-backup.mjs` gắn container dev, chỉ schema | Không đủ AC-S20-09; công cụ mới bao phủ toàn bộ |

## 3. Bảng mới

### 3.1. `deployment_settings` (singleton)

```sql
-- V10.3.0__deployment_settings.sql
CREATE TABLE IF NOT EXISTS deployment_settings (
    id                      smallint      PRIMARY KEY DEFAULT 1,
    mode                    varchar(20)   NOT NULL,
    company_name            varchar(200),
    company_slug            varchar(80),
    admin_email             varchar(320),
    installed_at            timestamptz,
    first_run_completed_at  timestamptz,
    schema_version          varchar(32),
    app_version             varchar(32),
    bundle_version          varchar(64),
    bundle_digest           varchar(80),
    setup_token_hash        varchar(128),
    created_at              timestamptz   NOT NULL DEFAULT now(),
    updated_at              timestamptz   NOT NULL DEFAULT now(),
    CONSTRAINT ck_deployment_settings_singleton CHECK (id = 1),
    CONSTRAINT ck_deployment_settings_mode CHECK (mode IN ('SAAS', 'SINGLE_COMPANY')),
    CONSTRAINT ck_deployment_settings_bundle_digest CHECK (
        bundle_digest IS NULL OR bundle_digest LIKE 'sha256:%'
    )
);

COMMENT ON TABLE deployment_settings IS
    'Singleton deployment mode/state for Sprint 20. Global; no tenant data.';
COMMENT ON COLUMN deployment_settings.setup_token_hash IS
    'SHA-256 of one-time setup token for the optional web wizard; never plaintext.';
COMMENT ON COLUMN deployment_settings.admin_email IS
    'First-run admin email (PII); public APIs must return masked value.';

-- Seed: existing installations are SAAS; first-run not completed if no tenant.
INSERT INTO deployment_settings (id, mode, installed_at, first_run_completed_at)
SELECT 1, 'SAAS', now(),
       CASE WHEN EXISTS (SELECT 1 FROM tenants) THEN now() ELSE NULL END
WHERE NOT EXISTS (SELECT 1 FROM deployment_settings WHERE id = 1);
```

**Quy tắc:**

- Singleton `id=1`; `CHECK` chặn nhiều row.
- `mode` chỉ `SAAS`/`SINGLE_COMPANY`; startup service đối soát config/DB.
- `first_run_completed_at` set sau khi tenant/admin tạo xong; plugin provisioning có thể còn pending.
- `schema_version` cập nhật sau migration guard; là thông tin, `flyway_schema_history` là nguồn chuẩn.
- `setup_token_hash` SHA-256 hex; xóa/null sau first-run; expiry do service kiểm (60 phút).
- Không lưu password/secret.

**Grant:**

```sql
GRANT SELECT, INSERT, UPDATE ON deployment_settings TO openerp_app;
-- No DELETE. Writes only through FirstRunService/DeploymentStateService/mode CLI;
-- the table is global (no tenant data) and every write path is reviewed/audited.
```

### 3.2. `support_sessions`

```sql
-- V10.3.1__support_sessions.sql
CREATE TABLE IF NOT EXISTS support_sessions (
    id              uuid          PRIMARY KEY DEFAULT gen_random_uuid(),
    enabled_by      varchar(320)  NOT NULL,
    reason          varchar(500)  NOT NULL,
    expires_at      timestamptz   NOT NULL,
    revoked_at      timestamptz,
    created_at      timestamptz   NOT NULL DEFAULT now(),
    last_seen_at    timestamptz,
    audit_ref       uuid,
    CONSTRAINT ck_support_sessions_expiry CHECK (expires_at > created_at),
    CONSTRAINT ck_support_sessions_reason CHECK (length(btrim(reason)) >= 3)
);

CREATE INDEX IF NOT EXISTS idx_support_sessions_active
    ON support_sessions (expires_at)
    WHERE revoked_at IS NULL;

CREATE INDEX IF NOT EXISTS idx_support_sessions_created
    ON support_sessions (created_at DESC);

COMMENT ON TABLE support_sessions IS
    'Time-boxed platform support sessions for SINGLE_COMPANY (Q2/Q14). Global; audited.';
```

- Chỉ một session active tại một thời điểm: service dùng `pg_advisory_xact_lock(hashtext('openerp.support.session'))` + kiểm tra `revoked_at IS NULL AND expires_at > now()` trước khi insert.
- `enabled_by` là email operator/platform admin; `reason` bắt buộc; `audit_ref` trỏ audit log nếu có.
- Expiry job mỗi 5 phút set `revoked_at = now()` cho session hết hạn; không xóa row (giữ audit).
- Platform login/filter chỉ cho khi có session active; tenant user không đọc.

**Grant:**

```sql
GRANT SELECT, INSERT, UPDATE ON support_sessions TO openerp_app;
-- No DELETE. Writes only through SupportSessionService (bootstrap secret + audit).
```

### 3.3. `backup_runs`

```sql
-- V10.3.2__backup_upgrade_runs.sql
CREATE TABLE IF NOT EXISTS backup_runs (
    id                  uuid          PRIMARY KEY DEFAULT gen_random_uuid(),
    kind                varchar(20)   NOT NULL,
    status              varchar(20)   NOT NULL,
    started_at          timestamptz   NOT NULL,
    finished_at         timestamptz,
    archive_path        text,
    archive_sha256      varchar(64),
    archive_size_bytes  bigint,
    app_version         varchar(32),
    flyway_max_version  varchar(32),
    encrypted           boolean       NOT NULL DEFAULT true,
    verified_at         timestamptz,
    error_code          varchar(80),
    created_at          timestamptz   NOT NULL DEFAULT now(),
    CONSTRAINT ck_backup_runs_kind CHECK (
        kind IN ('MANUAL', 'DAILY', 'WEEKLY', 'PRE_UPGRADE', 'PRE_RESTORE', 'PRE_MODE_SWITCH')
    ),
    CONSTRAINT ck_backup_runs_status CHECK (
        status IN ('RUNNING', 'SUCCESS', 'FAILED', 'VERIFIED')
    ),
    CONSTRAINT ck_backup_runs_size CHECK (
        archive_size_bytes IS NULL OR archive_size_bytes >= 0
    )
);

CREATE INDEX IF NOT EXISTS idx_backup_runs_started ON backup_runs (started_at DESC);
CREATE INDEX IF NOT EXISTS idx_backup_runs_kind_status ON backup_runs (kind, status);

COMMENT ON TABLE backup_runs IS
    'Backup audit/metadata for on-prem operator and diagnostics. Global; no tenant data.';
```

- `archive_path` là path host (`/var/backups/openerp/<archive>`); không trả qua API public/tenant.
- `status=VERIFIED` chỉ khi HMAC + SHA256 + manifest Pass.
- `error_code` UPPER_SNAKE_CASE (ví dụ `BACKUP_DISK_INSUFFICIENT`).
- Retention job dùng `kind`/`started_at`; không xóa `PRE_UPGRADE`/`PRE_RESTORE` gần nhất.

### 3.4. `upgrade_runs`

```sql
CREATE TABLE IF NOT EXISTS upgrade_runs (
    id              uuid          PRIMARY KEY DEFAULT gen_random_uuid(),
    from_version    varchar(64)   NOT NULL,
    to_version      varchar(64)   NOT NULL,
    status          varchar(20)   NOT NULL,
    backup_run_id   uuid          REFERENCES backup_runs(id),
    started_at      timestamptz   NOT NULL,
    finished_at     timestamptz,
    incident_path   text,
    error_code      varchar(80),
    created_at      timestamptz   NOT NULL DEFAULT now(),
    CONSTRAINT ck_upgrade_runs_status CHECK (
        status IN ('PREFLIGHT', 'BACKUP', 'MAINTENANCE', 'MIGRATE', 'HEALTH', 'SMOKE',
                   'SUCCESS', 'ROLLED_BACK', 'FAILED')
    )
);

CREATE INDEX IF NOT EXISTS idx_upgrade_runs_started ON upgrade_runs (started_at DESC);
CREATE INDEX IF NOT EXISTS idx_upgrade_runs_status ON upgrade_runs (status);

COMMENT ON TABLE upgrade_runs IS
    'Upgrade/rollback audit for on-prem operator and diagnostics. Global; no tenant data.';
```

- `backup_run_id` bắt buộc có trước khi chuyển `MAINTENANCE`; service kiểm.
- `status=ROLLED_BACK` khi rollback thành công; `FAILED` khi rollback cũng fail; incident path bắt buộc.
- Không xóa row; retention audit theo chính sách.

### 3.5. Grant/index tổng hợp

```sql
-- V10.3.3__deployment_grants.sql
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'openerp_app') THEN
        GRANT SELECT, INSERT, UPDATE ON
            deployment_settings, support_sessions, backup_runs, upgrade_runs TO openerp_app;
        GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA public TO openerp_app;
    END IF;
END;
$$;
```

- Cho phép `openerp_app` SELECT/INSERT/UPDATE trên bốn bảng **global** (không có `tenant_id`) để first-run/support/backup CLI ghi được trong transaction; **không grant DELETE**. Đây là least-privilege theo bảng, không mở quyền trên dữ liệu tenant (vẫn RLS).
- Mọi write path đi qua service đã review (`FirstRunService`, `DeploymentStateService`, `SupportSessionService`, CLI internal endpoint) + bootstrap secret/permission/audit; không expose SQL trực tiếp.
- Đọc qua API chỉ khi permission/platform/support; không expose trực tiếp.

## 4. First-run — seed đúng một tenant + một admin

### 4.1. Nghiệp vụ dùng lại

Tách `TenantOnboardingService` từ `AuthService.registerBusiness` (không đổi hành vi SaaS):

```java
public record BusinessOnboardingCommand(
    String companyName, String companySlug, String adminEmail,
    String adminFullName, String adminPassword, String currency) {}

public record BusinessOnboardingResult(
    UUID tenantId, String tenantSlug, UUID adminUserId, String adminEmail) {}

@ApplicationScoped
public class TenantOnboardingService {
    @Transactional
    public BusinessOnboardingResult createBusinessTenant(BusinessOnboardingCommand command, ActorContext actor);
}
```

- `AuthService.registerBusiness` gọi service này; first-run gọi cùng service với actor `SYSTEM/CLI`.
- Giữ nguyên: slug/email unique, tenant `BUSINESS` `ACTIVE`, user `ACTIVE`, credential Argon2id, profile, `UserTenant` `TENANT_ADMIN`, `isDefault=true`, system role, admin defaults.
- Không tạo tenant `PERSONAL`.
- Không gửi welcome email trong transaction first-run nếu SMTP chưa cấu hình; ghi log/warn.

### 4.2. Transaction first-run

```mermaid
sequenceDiagram
    participant API as SetupResource
    participant S as FirstRunService
    participant L as deployment_settings
    participant T as TenantOnboardingService
    participant P as PluginProvisioningService
    API->>S: firstRun(command, idempotencyKey)
    S->>L: SELECT id, first_run_completed_at FROM deployment_settings WHERE id=1 FOR UPDATE
    alt first_run_completed_at != null
        S-->>API: existing tenant/admin (SETUP_ALREADY_COMPLETED)
    else
        S->>S: validate mode=SINGLE_COMPANY
        S->>T: createBusinessTenant(command, SYSTEM)
        T-->>S: tenant/admin ids
        S->>L: update first_run_completed_at, company, admin_email, setup_token_hash=null
        S-->>API: SETUP_FIRST_RUN_SUCCESS
        S->>P: provisionDefaults(tenantId) after commit
    end
```

**Quy định transaction:**

- `FirstRunService.firstRun` mở transaction, `SELECT * FROM deployment_settings WHERE id=1 FOR UPDATE` để serialize; kiểm tra `first_run_completed_at`.
- Nếu đã first-run: so payload với `company_slug`/`admin_email`; nếu khớp → trả existing; nếu khác → 409 `SETUP_ALREADY_COMPLETED` (không đổi dữ liệu).
- Tạo tenant/admin qua `TenantOnboardingService` trong cùng transaction; nếu lỗi → rollback, không set first-run.
- Sau commit, gọi `PluginProvisioningService.provisionDefaults(tenantId)` (transaction riêng, như hiện tại); nếu fail, first-run vẫn thành công nhưng `setup_status.state=TENANT_READY` + `plugins_pending=true`; retry qua `POST /api/v1/setup/plugins/retry`.
- `setup_token_hash` xóa/null sau dùng; token hết hạn 60 phút; rate limit.
- Không lưu plaintext password; không log request body.

### 4.3. Ràng buộc dữ liệu

- Không thêm unique index toàn cục cho "một tenant" vì `SAAS` cần nhiều; first-run dùng row lock + `deployment_settings`.
- Có thể thêm partial unique index trên `tenants` cho `mode=SINGLE_COMPANY`? Không, vì mode ở bảng khác; service kiểm.
- `tenant_slug`/`admin_email` unique hiện có (kiểm tra migration hiện tại); nếu chưa, thêm unique index trước first-run.
- `admin_email` lưu lowercase/trim; `company_slug` lowercase/trim; validate regex hiện có.

## 5. Migration guard

### 5.1. Query

```sql
-- DB max version
SELECT version
FROM flyway_schema_history
WHERE success = true
ORDER BY installed_rank DESC
LIMIT 1;

-- History count / baseline
SELECT count(*) FROM flyway_schema_history;
```

- Parse semver `major.minor.patch` (ví dụ `10.2.1`).
- App version: `openerp.core.version` (hiện `1.0.0`) + `OPENERP_BUNDLE_VERSION` (bundle).
- `deployment_settings.schema_version` cập nhật sau migrate; nếu lệch history, history thắng và ghi warning.

### 5.2. Bảng quyết định

| Điều kiện | Code | Hành vi |
| :--- | :--- | :--- |
| Không có `flyway_schema_history` | `MIGRATION_REQUIRED` | Nếu `OPENERP_MIGRATION_ALLOWED=true` → migrate từ V1; nếu không → fail startup |
| DB max == app | — | no-op |
| DB max < app, allowed=true | — | migrate; log từng version; update `schema_version` |
| DB max < app, allowed=false | `MIGRATION_REQUIRED` | fail startup; hướng dẫn `upgrade`/`migrate` |
| DB max > app | `MIGRATION_DB_AHEAD_OF_APP` | fail startup; không downgrade |
| Có baseline nhưng thiếu history | `MIGRATION_BASELINE_UNTRUSTED` | fail; không auto-baseline |
| Flyway lỗi | `MIGRATION_FAILED` | fail startup; backup/rollback theo ADR-003 |

- `%prod`/on-prem: `quarkus.flyway.baseline-on-migrate=false`.
- `%dev`: giữ `true` để không phá dev; `%test`: test profile có thể dùng migrate sạch.
- `GuardedFlywayMigrationStrategy` phải chạy trước `Flyway.migrate()`; nếu Quarkus 3.15 không hỗ trợ, dùng `migrate-at-start=false` + `MigrationRunner` gọi sau guard (spike S7). S7 mới chứng minh ordering bằng `SpikeMigrationGuard`; `GuardedFlywayMigrationStrategy`/`MigrationRunner` production **chưa implement** — thuộc FEAT-69, QA phải kiểm.
- Không sửa `flyway_schema_history` bằng tay; không auto-baseline production.

## 6. Backup / restore metadata và tính nhất quán

### 6.1. Danh sách database

- DB chính: `openerp` (hoặc `OPENERP_DB_NAME`).
- Dedicated DB: đọc `tenant_database_registry`:
  ```sql
  SELECT tenant_id, tier, jdbc_url, status
  FROM tenant_database_registry
  WHERE tier = 'DEDICATED' AND status = 'ACTIVE';
  ```
  Parse database name từ `jdbc_url` (`jdbc:postgresql://host:port/<db>`); nếu parse fail → fail backup `BACKUP_DB_NAME_UNRESOLVED`.
- `pg_dumpall --roles-only` một lần cho role/password hash.
- DB dump:
  ```bash
  pg_dump -Fc -h 127.0.0.1 -U "$PGUSER" -d "$DB" -f "/backup/postgres/$DB.dump"
  ```
  `pg_dump` dùng snapshot MVCC; không cần `--serializable-deferrable` cho read consistency.
- Restore:
  1. Restore roles (`globals.sql`) trước.
  2. Drop/create DB hoặc restore vào DB mới; với dedicated, restore đúng tên DB.
  3. `pg_restore -Fc -d "$DB" --clean --if-exists` hoặc restore vào DB mới rồi swap.
  4. Verify `flyway_schema_history` max = manifest; đếm tenant/user/plugin.
- Không backup `postgres` data dir; không backup Redis.

### 6.2. Volume

| Volume | Path | Cách tar | Kiểm tra |
| :--- | :--- | :--- | :--- |
| object-storage | `/var/lib/openerp/object-storage` | `tar -C "$SRC" -czf "$OUT" .` | `tar -tzf`; checksum |
| office | `/var/lib/openerp/office` | như trên | checksum file mẫu |
| document-template | `/var/lib/openerp/document-template` | như trên | checksum file mẫu |
| plugin-artifacts | `/var/lib/openerp/plugin-artifacts` | như trên | manifest |
| plugin-snapshots | nếu bật | như trên | manifest |

- `--online`: tar khi app chạy; chấp nhận file đang ghi lệch vài giây; ghi `metadata.backup_mode=online`.
- `--quiesce`: maintenance + stop backend/web trước tar; ghi `backup_mode=quiesce`.
- Không tar `node_modules`, `.tmp`, `*.tmp`, file log.
- Owner/perm giữ `10001:10001`; restore `chown`.

### 6.3. Secret

- `secrets/` gồm JWT, AES, DB/Redis, bootstrap, plugin master key, plugin mTLS, doctpl, backup key? **Không** đưa backup key vào archive (nếu mất key, archive vô dụng; key phải lưu ngoài).
- `secrets.tar.gz.enc` mã hóa lớp trong bằng `ENC_KEY`/`MAC_KEY`; outer archive mã hóa lần nữa.
- `config/redacted.env` chỉ chứa key + giá trị `***`; không chứa secret.
- `postgres/globals.sql` chứa hash password; coi là secret; không in.

### 6.4. Manifest

```json
{
  "schema_version": 1,
  "kind": "PRE_UPGRADE",
  "created_at": "2026-12-07T02:00:00Z",
  "app_version": "1.0.0",
  "flyway_max_version": "10.3.2",
  "bundle_version": "1.0.0",
  "bundle_digest": "sha256:<64-hex-digest>",
  "backup_mode": "quiesce",
  "tenant_count": 1,
  "database_count": 1,
  "files": [
    {"path": "postgres/openerp.dump", "sha256": "<64-hex>", "size": 123, "mode": "0600"}
  ]
}
```

- `SHA256SUMS` là bản phẳng; `manifest.json` là bản chi tiết.
- Verify `SHA256SUMS` trước khi restore; HMAC outer trước khi decrypt.
- Không chứa absolute path; path relative.

## 7. RLS, tenant isolation và quyền

| Bảng | tenant_id | RLS | Quyền |
| :--- | :--- | :--- | :--- |
| `deployment_settings` | Không | Không (global) | `openerp_app` SELECT/INSERT/UPDATE; no DELETE |
| `support_sessions` | Không | Không (global) | `openerp_app` SELECT/INSERT/UPDATE; no DELETE |
| `backup_runs` | Không | Không (global) | `openerp_app` SELECT/INSERT/UPDATE; no DELETE |
| `upgrade_runs` | Không | Không (global) | `openerp_app` SELECT/INSERT/UPDATE; no DELETE |
| Bảng tenant hiện có | Có | FORCE RLS (Sprint 19) | Giữ nguyên |

- Bảng global không chứa dữ liệu tenant; API chỉ trả metadata đã kiểm quyền.
- Không dùng bảng global làm đường bỏ lọc tenant; mọi truy vấn dữ liệu tenant vẫn qua GUC/RLS.
- Platform/support đọc `deployment_settings`/`support_sessions` qua service; không bypass RLS cho bảng tenant.
- Test cross-tenant vẫn Pass; thêm test bảng global không trả dữ liệu tenant.

## 8. Migration/rollback và thứ tự

| Thứ tự | File | Nội dung | Rollback |
| ---: | :--- | :--- | :--- |
| 1 | `V10.3.0__deployment_settings.sql` | Bảng singleton + seed | Backup/restore; không drop |
| 2 | `V10.3.1__support_sessions.sql` | Bảng + index | Backup/restore |
| 3 | `V10.3.2__backup_upgrade_runs.sql` | Bảng + FK/index | Backup/restore |
| 4 | `V10.3.3__deployment_grants.sql` | Grant `openerp_app` | Revoke nếu cần; backup |

- Migration idempotent (`IF NOT EXISTS`), không drop dữ liệu.
- `deployment_settings` seed chỉ insert nếu chưa có; không update mode của installation hiện hữu.
- Rollback không dùng down-migration; restore backup + image cũ (ADR-003).
- Nếu migration fail: Flyway dừng; startup fail; backup trước upgrade bắt buộc.

## 9. Seed dữ liệu

| Dữ liệu | Cách seed | Ghi chú |
| :--- | :--- | :--- |
| `deployment_settings` row | Migration V10.3.0 | `SAAS` + first-run nếu có tenant |
| Tenant BUSINESS + admin | `FirstRunService` (không phải migration) | Đúng 1; idempotent |
| Default plugin catalog/version | `OnpremPluginCatalogSeeder` đọc `onprem-bundle.json` + `plugin.json` lúc startup `SINGLE_COMPANY`; verify `manifest_sha256`/`migrations_sha256`; upsert `plugin_catalog`/`plugin_versions` (gồm employee 1.2.2, attendance 1.0.2) | `default_install=true`, `locked=true`, `distribution.type=IN_PROCESS`; idempotent; chạy trước provisioning; sai checksum fail `PLUGIN_MANIFEST_CHECKSUM_MISMATCH`, thiếu manifest fail `PLUGIN_CATALOG_SEED_FAILED` (ADR-002 D-05) |
| `tenant_plugins` default | `PluginProvisioningService` sau first-run | ACTIVE hoặc pending |
| Roles/admin defaults | `TenantOnboardingService` | Dùng lại nghiệp vụ |
| `sys_entity_registry` | `PluginEntityRegistrar` sau install | Đầy đủ entity |
| Demo data | Không seed mặc định | Empty state AC-S20-04 |

## 10. Kiểm chứng DB

| Mã | Test | Kỳ vọng |
| :--- | :--- | :--- |
| D-01 | Migration V10.3.x trên DB trống | Bảng/index/seed đúng; không lỗi |
| D-02 | Migration trên DB có tenant (SaaS) | `deployment_settings` `SAAS`, first-run set; không đổi tenant |
| D-03 | First-run 2 lần | 1 tenant, 1 admin; lần 2 trả existing; không đổi password |
| D-04 | Concurrent first-run | Row lock; chỉ một thành công; không duplicate |
| D-05 | Migration guard DB > app | Fail `MIGRATION_DB_AHEAD_OF_APP` |
| D-06 | Migration guard app > DB, allowed=false | Fail `MIGRATION_REQUIRED` |
| D-07 | RLS cross-tenant sau migration | 0 dòng/deny; bảng global không lộ tenant |
| D-08 | Backup DB-per-tenant | Có dump dedicated; restore đủ |
| D-09 | Restore archive hỏng | Fail trước ghi; dữ liệu hiện tại nguyên |
| D-10 | `backup_runs`/`upgrade_runs` | Ghi đúng status/error; không lộ path qua API tenant |

## 11. Đã kiểm chứng / Chưa kiểm chứng

- **Đã kiểm chứng:** 55 migration; RLS allowlist/loop; `openerp_app` grant; `tenant_database_registry`; `tenants/users/user_tenants`; plugin catalog/tenant_plugins; `PluginMigrationExecutor` history; `AuthService.registerBusiness` behavior.
- **Chưa kiểm chứng:** DDL mới trên PostgreSQL 16; first-run concurrency/row lock; plugin provisioning sau commit; migration guard với Quarkus Flyway; backup/restore dedicated DB; grant `openerp_app`; restore secret mã hóa; RLS test sau bảng global.
- **Điều kiện:** QA PostgreSQL/Redis thật; không H2; backup/restore VM sạch.

## 12. Lịch sử

| Phiên bản | Ngày | Thay đổi | Người review/phê duyệt và nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-07 | Thiết kế bảng deployment/support/backup/upgrade, first-run transaction, migration guard, backup/restore metadata, RLS/grant, migration order/rollback, seed/test | `sdlc-architect`, Self-reviewed; reviewer/PM Pending; chưa Approved |
| 1.1 | 2026-12-07 | Đồng bộ ADR-S20-002 1.1: seeder verify `manifest_sha256`/`migrations_sha256` và phủ employee 1.2.2/attendance 1.0.2 (D-05); ghi rõ S7 chỉ chứng minh ordering, production migration strategy chưa implement; không đổi DDL | `sdlc-architect`, Self-reviewed; reviewer kỹ thuật độc lập/PM Pending; chưa Approved |
