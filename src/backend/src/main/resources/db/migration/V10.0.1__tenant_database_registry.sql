-- Sprint 19 / G2: tenant database tier registry (SHARED vs DEDICATED).
--
-- This is platform-global metadata: it is intentionally excluded from the RLS
-- tenant policy loop in V10.0.0 because platform ops must resolve every tenant
-- before a tenant GUC exists.

CREATE TABLE IF NOT EXISTS tenant_database_registry (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    tier VARCHAR(16) NOT NULL DEFAULT 'SHARED',
    jdbc_url TEXT,
    username_secret_ref VARCHAR(255),
    status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_tenant_database_tier CHECK (tier IN ('SHARED', 'DEDICATED')),
    CONSTRAINT ck_tenant_database_status CHECK (status IN ('ACTIVE', 'PROVISIONING', 'DISABLED')),
    CONSTRAINT ck_tenant_database_dedicated_url CHECK (
        tier <> 'DEDICATED' OR (jdbc_url IS NOT NULL AND username_secret_ref IS NOT NULL)
    ),
    CONSTRAINT uq_tenant_database_registry_tenant UNIQUE (tenant_id)
);

CREATE INDEX IF NOT EXISTS idx_tenant_database_registry_tier
    ON tenant_database_registry (tier, status);

COMMENT ON TABLE tenant_database_registry IS
    'Sprint 19: SHARED/DEDICATED datasource routing registry; platform-global (no tenant RLS).';
COMMENT ON COLUMN tenant_database_registry.username_secret_ref IS
    'Secret-manager reference only; never store a plaintext database password here.';
