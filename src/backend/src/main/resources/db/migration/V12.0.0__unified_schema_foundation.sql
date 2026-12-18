-- =====================================================================
-- Sprint 22 / W1 — Unified schema foundation (TASK-688, DES-DB-S22-001 §2/§6)
--
-- * tenant_modules: per-tenant module enablement (RLS in V12.11.0)
-- * module_outbox_events: in-process cross-module outbox (RLS in V12.11.0)
-- * legacy_migration_runs: ops/migration-only audit (no RLS; revoked from runtime)
-- * public.op_is_system_tenant(): system-tenant GUC guard for catalog system rows
-- * sys_entity_registry.module_key: module-scoped entity registry
--
-- The 10 module schemas and their tables are created by V12.1.0..V12.10.0;
-- RLS, grants and contract views are applied by V12.11.0; tenant_modules is
-- backfilled by V12.12.0 (no tenant_modules seed here).
-- =====================================================================
SET search_path = public;

-- ---------------------------------------------------------------------
-- 1. tenant_modules (ADR-S22-003 §2.5)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.tenant_modules (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES public.tenants(id) ON DELETE CASCADE,
    module_key VARCHAR(100) NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',
    source VARCHAR(24) NOT NULL DEFAULT 'DEFAULT',
    enabled_at TIMESTAMPTZ,
    disabled_at TIMESTAMPTZ,
    enabled_by UUID,
    disabled_by UUID,
    row_version INT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_tenant_modules UNIQUE (tenant_id, module_key),
    CONSTRAINT chk_tenant_modules_status CHECK (status IN ('ACTIVE', 'INACTIVE')),
    CONSTRAINT chk_tenant_modules_source CHECK (source IN ('DEFAULT', 'TENANT_ADMIN', 'PLATFORM'))
);

CREATE INDEX IF NOT EXISTS idx_tenant_modules_tenant_status
    ON public.tenant_modules (tenant_id, status);

COMMENT ON TABLE public.tenant_modules IS
    'Module enablement per tenant (ModuleRegistry keys); ENABLE+FORCE RLS in V12.11.0';

-- ---------------------------------------------------------------------
-- 2. module_outbox_events (DES-DB-S22-001 §6)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.module_outbox_events (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES public.tenants(id) ON DELETE CASCADE,
    event_id UUID NOT NULL,
    event_type VARCHAR(150) NOT NULL,
    source_module VARCHAR(100) NOT NULL,
    aggregate_type VARCHAR(100),
    aggregate_id VARCHAR(200),
    payload JSONB NOT NULL DEFAULT '{}'::jsonb,
    status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    attempts INT NOT NULL DEFAULT 0,
    available_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_error_code VARCHAR(100),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    processed_at TIMESTAMPTZ,
    CONSTRAINT uq_module_outbox_event UNIQUE (tenant_id, event_id),
    CONSTRAINT chk_module_outbox_status CHECK (status IN ('PENDING', 'DELIVERED', 'FAILED', 'SKIPPED'))
);

CREATE INDEX IF NOT EXISTS idx_module_outbox_due
    ON public.module_outbox_events (status, available_at) WHERE status = 'PENDING';
CREATE INDEX IF NOT EXISTS idx_module_outbox_tenant_created
    ON public.module_outbox_events (tenant_id, created_at);

COMMENT ON TABLE public.module_outbox_events IS
    'In-process cross-module domain outbox; tenant-scoped with ENABLE+FORCE RLS in V12.11.0';

-- ---------------------------------------------------------------------
-- 3. legacy_migration_runs (DES-DB-S22-001 §6) — ops only, no RLS
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.legacy_migration_runs (
    run_id UUID PRIMARY KEY,
    mode VARCHAR(16) NOT NULL CHECK (mode IN ('dry-run', 'apply', 'verify', 'rollback')),
    status VARCHAR(16) NOT NULL CHECK (status IN ('RUNNING', 'OK', 'FAILED', 'ROLLED_BACK')),
    started_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    finished_at TIMESTAMPTZ,
    tenant_filter UUID,
    module_filter VARCHAR(100),
    backup_ref TEXT,
    summary JSONB NOT NULL DEFAULT '{}'::jsonb,
    details JSONB NOT NULL DEFAULT '{}'::jsonb,
    error_code VARCHAR(100),
    error_message TEXT
);

COMMENT ON TABLE public.legacy_migration_runs IS
    'Ops/migration only; no RLS, revoked from PUBLIC and openerp_app';

-- ---------------------------------------------------------------------
-- 4. Helper functions (DES-DB-S22-001 §2.1)
--    op_current_tenant() keeps the V10.0.0 fail-closed definition; only
--    EXECUTE privileges are tightened below.
-- ---------------------------------------------------------------------
CREATE OR REPLACE FUNCTION public.op_is_system_tenant()
RETURNS boolean
LANGUAGE sql
STABLE
AS $$
  SELECT COALESCE(
    NULLIF(current_setting('app.current_tenant_id', true), ''),
    NULLIF(current_setting('app.tenant_id', true), '')
  ) = '00000000-0000-0000-0000-000000000001'
$$;

COMMENT ON FUNCTION public.op_is_system_tenant() IS
    'True only when the transaction-local tenant GUC equals the hidden system tenant UUID; used for catalog system rows.';

REVOKE ALL ON FUNCTION public.op_current_tenant() FROM PUBLIC;
REVOKE ALL ON FUNCTION public.op_is_system_tenant() FROM PUBLIC;

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'openerp_app') THEN
        GRANT EXECUTE ON FUNCTION public.op_current_tenant() TO openerp_app;
        GRANT EXECUTE ON FUNCTION public.op_is_system_tenant() TO openerp_app;
    END IF;
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'openerp_job') THEN
        GRANT EXECUTE ON FUNCTION public.op_current_tenant() TO openerp_job;
        GRANT EXECUTE ON FUNCTION public.op_is_system_tenant() TO openerp_job;
    END IF;
END
$$;

-- ---------------------------------------------------------------------
-- 5. Entity Registry module_key (DES-DB-S22-001 §4.2)
-- ---------------------------------------------------------------------
ALTER TABLE public.sys_entity_registry
    ADD COLUMN IF NOT EXISTS module_key VARCHAR(100);

UPDATE public.sys_entity_registry
   SET module_key = plugin_id
 WHERE module_key IS NULL;

ALTER TABLE public.sys_entity_registry
    ALTER COLUMN module_key SET NOT NULL;

CREATE UNIQUE INDEX IF NOT EXISTS uq_module_entity
    ON public.sys_entity_registry (module_key, entity_name);
