-- =====================================================================
-- V11.0.1 — Sprint 21: tenant_plugins.data_access_mode
-- Source design: DES-DB-S21-001 0.7 §9.1, §10.3 migration order item 2;
-- ADR-S21-003 0.6 (protocol disposition rule).
--
-- Adds the per-ledger access mode used by the Core router:
--   GATEWAY     — Core data gateway (default, keeps Sprint 20 behaviour)
--   DIRECT      — plugin owns a direct credential/schema connection
--   SHADOW_READ — direct read shadow with gateway write (rollout canary)
--
-- Existing rows are backfilled by the NOT NULL DEFAULT 'GATEWAY'. No other
-- tenant_plugins column is changed. The migration is idempotent.
-- =====================================================================

DO $$
BEGIN
    IF to_regclass('public.tenant_plugins') IS NULL THEN
        RAISE EXCEPTION 'PLUGIN_DB_CORE_SCHEMA_MISSING: public.tenant_plugins is required'
            USING ERRCODE = 'P0001';
    END IF;

    IF NOT EXISTS (
        SELECT 1
          FROM information_schema.columns
         WHERE table_schema = 'public'
           AND table_name = 'tenant_plugins'
           AND column_name = 'data_access_mode'
    ) THEN
        ALTER TABLE public.tenant_plugins
            ADD COLUMN data_access_mode varchar(16) NOT NULL DEFAULT 'GATEWAY';
    END IF;
END
$$;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
          FROM pg_constraint
         WHERE conname = 'chk_tenant_plugin_data_access_mode'
           AND conrelid = 'public.tenant_plugins'::regclass
    ) THEN
        ALTER TABLE public.tenant_plugins
            ADD CONSTRAINT chk_tenant_plugin_data_access_mode
            CHECK (data_access_mode IN ('GATEWAY', 'DIRECT', 'SHADOW_READ'));
    END IF;
END
$$;

CREATE INDEX IF NOT EXISTS idx_tenant_plugins_data_access_mode
    ON public.tenant_plugins (plugin_key, data_access_mode);

COMMENT ON COLUMN public.tenant_plugins.data_access_mode IS
    'Sprint 21 plugin DB access mode: GATEWAY (default), DIRECT, SHADOW_READ';
