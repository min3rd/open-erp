-- Sprint 20 / DES-DB-S20-001 §3.3-3.4: backup/upgrade audit metadata used by
-- the operator CLI, doctor and diagnostics. Global tables; no tenant data.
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
