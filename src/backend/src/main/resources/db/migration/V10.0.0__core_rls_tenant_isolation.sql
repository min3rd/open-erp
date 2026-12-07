-- Sprint 19 / G1: Core row-level security for tenant-scoped tables.
--
-- This migration is intentionally idempotent:
--   * the runtime role is created only when missing; if the migration role
--     cannot create roles the migration logs a NOTICE instead of failing
--     (production rollouts use the DBA runbook to create credentials);
--   * every public table that has a tenant_id column receives ENABLE + FORCE
--     RLS and a tenant policy, except the named platform/plugin/job allowlist;
--   * policies owned by this migration are dropped and recreated so re-running
--     the script converges.
--
-- Tenant context is read from the transaction-local GUC set by
-- TenantGucFilter: app.current_tenant_id (preferred) with app.tenant_id as the
-- compatibility fallback used by the plugin data gateway.

CREATE OR REPLACE FUNCTION public.op_current_tenant()
RETURNS uuid
LANGUAGE plpgsql
STABLE
PARALLEL SAFE
AS $$
DECLARE
    raw text;
BEGIN
    raw := current_setting('app.current_tenant_id', true);
    IF raw IS NULL OR btrim(raw) = '' THEN
        raw := current_setting('app.tenant_id', true);
    END IF;
    IF raw IS NULL OR btrim(raw) = '' THEN
        RETURN NULL;
    END IF;
    RETURN raw::uuid;
EXCEPTION WHEN invalid_text_representation THEN
    RETURN NULL;
END;
$$;

COMMENT ON FUNCTION public.op_current_tenant() IS
    'Sprint 19 tenant GUC accessor; NULL means fail-closed for RLS policies.';

-- Runtime role. Dev/test migrations run as a superuser and create it; in
-- production the DBA runbook creates the role with a secret-managed password.
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'openerp_app') THEN
        BEGIN
            CREATE ROLE openerp_app LOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
        EXCEPTION WHEN insufficient_privilege THEN
            RAISE NOTICE 'Sprint 19: cannot create role openerp_app (insufficient privilege); create it via the DBA runbook';
        END;
    END IF;
END;
$$;

-- Allow the owner/migrator session to SET LOCAL ROLE openerp_app for HTTP
-- requests. Production may connect directly as openerp_app instead.
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'openerp_app') THEN
        BEGIN
            EXECUTE format('GRANT openerp_app TO %I', current_user);
        EXCEPTION WHEN insufficient_privilege OR undefined_object THEN
            RAISE NOTICE 'Sprint 19: could not grant openerp_app membership to % (continuing)', current_user;
        END;
    END IF;
END;
$$;

-- Minimal runtime grants (schema, tables, sequences).
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'openerp_app') THEN
        BEGIN
            GRANT USAGE ON SCHEMA public TO openerp_app;
            GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA public TO openerp_app;
            GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA public TO openerp_app;
        EXCEPTION WHEN insufficient_privilege THEN
            RAISE NOTICE 'Sprint 19: could not grant runtime privileges to openerp_app (continuing)';
        END;
    END IF;
END;
$$;

-- Keep future objects usable without another manual grant.
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'openerp_app') THEN
        BEGIN
            EXECUTE format(
                'ALTER DEFAULT PRIVILEGES FOR ROLE %I IN SCHEMA public
                 GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO openerp_app', current_user);
            EXECUTE format(
                'ALTER DEFAULT PRIVILEGES FOR ROLE %I IN SCHEMA public
                 GRANT USAGE, SELECT ON SEQUENCES TO openerp_app', current_user);
        EXCEPTION WHEN insufficient_privilege OR undefined_object THEN
            RAISE NOTICE 'Sprint 19: could not install default privileges for openerp_app (continuing)';
        END;
    END IF;
END;
$$;

-- Enable RLS for every public table that carries tenant_id, except the
-- reviewed platform/plugin/job allowlist.
DO $$
DECLARE
    r record;
    policy_base text;
BEGIN
    FOR r IN
        SELECT c.relname,
               EXISTS (
                   SELECT 1
                   FROM information_schema.columns col
                   WHERE col.table_schema = 'public'
                     AND col.table_name = c.relname
                     AND col.column_name = 'tenant_id'
                     AND col.is_nullable = 'YES'
               ) AS tenant_nullable
        FROM pg_class c
        JOIN pg_namespace n ON n.oid = c.relnamespace
        WHERE n.nspname = 'public'
          AND c.relkind = 'r'
          AND EXISTS (
              SELECT 1
              FROM information_schema.columns col
              WHERE col.table_schema = 'public'
                AND col.table_name = c.relname
                AND col.column_name = 'tenant_id'
          )
          AND c.relname NOT IN (
              'tenants',
              'users',
              'user_tenants',
              'plugin_catalog',
              'plugin_versions',
              'plugin_ui_slots',
              'plugin_credentials',
              'plugin_operation_logs',
              'plugin_events',
              'plugin_event_deliveries',
              'plugin_public_sessions',
              'tenant_database_registry',
              'event_outbox',
              'flyway_schema_history'
          )
          AND c.relname NOT LIKE 'platform_audit_logs%'
          AND c.relname NOT LIKE 'plg\_%' ESCAPE '\'
        ORDER BY c.relname
    LOOP
        EXECUTE format('ALTER TABLE public.%I ENABLE ROW LEVEL SECURITY', r.relname);
        EXECUTE format('ALTER TABLE public.%I FORCE ROW LEVEL SECURITY', r.relname);

        policy_base := 'pol_' || r.relname || '_tenant';
        IF length(policy_base) > 60 THEN
            policy_base := 'pol_' || substr(md5(r.relname), 1, 12) || '_tenant';
        END IF;

        EXECUTE format('DROP POLICY IF EXISTS %I ON public.%I', policy_base, r.relname);
        EXECUTE format('DROP POLICY IF EXISTS %I ON public.%I', policy_base || '_read', r.relname);
        EXECUTE format('DROP POLICY IF EXISTS %I ON public.%I', policy_base || '_write', r.relname);

        IF r.tenant_nullable THEN
            -- T2: shared/system rows are visible to every tenant but immutable
            -- for tenant sessions; writes require an exact tenant match.
            EXECUTE format(
                'CREATE POLICY %I ON public.%I FOR SELECT
                 USING (tenant_id = public.op_current_tenant() OR tenant_id IS NULL)',
                policy_base || '_read', r.relname);
            EXECUTE format(
                'CREATE POLICY %I ON public.%I FOR ALL
                 USING (tenant_id = public.op_current_tenant())
                 WITH CHECK (tenant_id = public.op_current_tenant())',
                policy_base || '_write', r.relname);
        ELSE
            EXECUTE format(
                'CREATE POLICY %I ON public.%I
                 USING (tenant_id = public.op_current_tenant())
                 WITH CHECK (tenant_id = public.op_current_tenant())',
                policy_base, r.relname);
        END IF;
    END LOOP;
END;
$$;

-- Fail the migration if a tenant_id table escaped the loop (add it to the
-- allowlist only with a reviewed reason).
DO $$
DECLARE
    missing text;
BEGIN
    SELECT string_agg(c.relname, ', ' ORDER BY c.relname)
    INTO missing
    FROM pg_class c
    JOIN pg_namespace n ON n.oid = c.relnamespace
    WHERE n.nspname = 'public'
      AND c.relkind = 'r'
      AND EXISTS (
          SELECT 1 FROM information_schema.columns col
          WHERE col.table_schema = 'public'
            AND col.table_name = c.relname
            AND col.column_name = 'tenant_id'
      )
      AND NOT c.relrowsecurity
      AND c.relname NOT IN (
          'tenants',
          'users',
          'user_tenants',
          'plugin_catalog',
          'plugin_versions',
          'plugin_ui_slots',
          'plugin_credentials',
          'plugin_operation_logs',
          'plugin_events',
          'plugin_event_deliveries',
          'plugin_public_sessions',
          'tenant_database_registry',
          'event_outbox',
          'flyway_schema_history'
      )
      AND c.relname NOT LIKE 'platform_audit_logs%'
      AND c.relname NOT LIKE 'plg\_%' ESCAPE '\';

    IF missing IS NOT NULL THEN
        RAISE EXCEPTION 'Sprint 19 RLS coverage gap for tenant_id tables: %', missing;
    END IF;
END;
$$;
