-- =====================================================================
-- Sprint 21 / W9 - BUG-329: least-privilege tenant lookup for plugin
-- migration execution.
--
-- The published migration
--   plugins/document-template/migrations/V1.0.1__system_seeded_templates.sql
-- resolves the owning tenant by matching the first eight hex characters of
-- the tenant UUID embedded in the schema name against public.tenants.id. It
-- runs inside the plugin DDL transaction as
--   openerp_provisioner -> SET LOCAL ROLE openerp_migrator
--                       -> SET LOCAL ROLE <schema>_owner
-- so the executing role is the per-tenant schema owner, never a Core role.
--
-- BUG-329 root cause: the V1.0.1 file was edited in place (adding a
-- current_setting('app.current_tenant_id') branch) instead of adding a new
-- migration. Reverting it restores the original checksum but needs a tenant
-- lookup privilege that no plugin owner had.
--
-- This migration grants the smallest possible privilege:
--   * column-level SELECT (id) only - never SELECT *, never other columns;
--   * only on public.tenants - no other table is touched;
--   * to the migration identities and to every existing plugin schema owner;
--   * WITH GRANT OPTION solely on that same column for
--     openerp_provisioner, so TenantDatasourceService can grant newly created
--     schema owners during provisioning without a DBA round-trip;
--   * no BYPASSRLS and no RLS change (public.tenants has no RLS policy).
--
-- Idempotent: repeating GRANT/COMMENT is a no-op. Rollback (manual, only if
-- the migration path is retired):
--   REVOKE SELECT (id) ON TABLE public.tenants FROM <role>;
--   REVOKE GRANT OPTION FOR SELECT (id) ON TABLE public.tenants
--       FROM openerp_provisioner;
-- =====================================================================

DO $$
DECLARE
    target record;
BEGIN
    IF to_regclass('public.tenants') IS NULL THEN
        RAISE EXCEPTION 'PLUGIN_MIGRATOR_TENANT_LOOKUP_NO_TENANTS_TABLE';
    END IF;

    -- Migration identity used by the SET LOCAL ROLE chain.
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'openerp_migrator') THEN
        EXECUTE 'GRANT SELECT (id) ON TABLE public.tenants TO openerp_migrator';
    END IF;

    -- Dedicated migration login; may delegate the column grant to new owners.
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'openerp_provisioner') THEN
        EXECUTE 'GRANT SELECT (id) ON TABLE public.tenants TO openerp_provisioner'
                ' WITH GRANT OPTION';
    END IF;

    -- Existing per-tenant plugin schema owners run the plugin DDL.
    FOR target IN
        SELECT r.rolname
          FROM pg_roles r
         WHERE r.rolname ~ '^tenant_[0-9a-f]{8}_[a-z0-9_]+_owner$'
    LOOP
        EXECUTE format('GRANT SELECT (id) ON TABLE public.tenants TO %I', target.rolname);
    END LOOP;
END
$$;

COMMENT ON COLUMN public.tenants.id IS
    'Primary tenant key. Plugin schema owners receive column-level SELECT (id) only - never table-level SELECT - so published plugin migrations can resolve the tenant from the schema name (BUG-329).';
