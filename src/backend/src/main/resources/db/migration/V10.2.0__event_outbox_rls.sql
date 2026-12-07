-- =====================================================================
-- Sprint 19 / BUG-301
-- Tenant RLS for the transactional outbox plus a least-privilege relay role.
--
-- Why this migration exists:
--   * V10.0.0 intentionally excluded event_outbox from the generic tenant RLS
--     loop because the table is created later (V10.1.0) and the relay must see
--     every tenant. That left the tenant-scoped payload readable/writable by
--     openerp_app without any policy.
--   * This migration enables + forces RLS on event_outbox, adds explicit
--     openerp_app tenant policies, and gives the relay job its own NOLOGIN role
--     (openerp_outbox_relay) with SELECT/UPDATE only. Cross-tenant reads are
--     only possible after SET LOCAL ROLE openerp_outbox_relay inside the relay
--     transaction (OutboxRelayService), so tenant sessions stay isolated.
--
-- Everything is idempotent: re-running drops/recreates only the policies owned
-- by this migration, and role/grants converge. Existing migrations V10.0.0 and
-- V10.1.0 are not modified (Flyway checksums stay valid).
--
-- Rollback (manual, only with PM/Architect approval):
--   DROP POLICY IF EXISTS pol_event_outbox_relay_update ON public.event_outbox;
--   DROP POLICY IF EXISTS pol_event_outbox_relay_select ON public.event_outbox;
--   DROP POLICY IF EXISTS pol_event_outbox_app_update ON public.event_outbox;
--   DROP POLICY IF EXISTS pol_event_outbox_app_delete ON public.event_outbox;
--   DROP POLICY IF EXISTS pol_event_outbox_app_insert ON public.event_outbox;
--   DROP POLICY IF EXISTS pol_event_outbox_app_select ON public.event_outbox;
--   ALTER TABLE public.event_outbox NO FORCE ROW LEVEL SECURITY;
--   ALTER TABLE public.event_outbox DISABLE ROW LEVEL SECURITY;
--   REVOKE ALL ON public.event_outbox FROM openerp_outbox_relay;
--   DROP ROLE IF EXISTS openerp_outbox_relay;
-- =====================================================================

-- ---------------------------------------------------------------------
-- 1. Relay role: no login, no superuser, no BYPASSRLS, no DDL/role rights.
--    Production DBAs may pre-create it (runbook); this block converges it.
-- ---------------------------------------------------------------------
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'openerp_outbox_relay') THEN
        BEGIN
            CREATE ROLE openerp_outbox_relay
                NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
        EXCEPTION WHEN insufficient_privilege THEN
            RAISE NOTICE 'Sprint 19 BUG-301: cannot create role openerp_outbox_relay (insufficient privilege); create it via the DBA runbook';
        END;
    ELSE
        BEGIN
            ALTER ROLE openerp_outbox_relay
                NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
        EXCEPTION WHEN insufficient_privilege THEN
            RAISE NOTICE 'Sprint 19 BUG-301: cannot converge attributes of openerp_outbox_relay (insufficient privilege)';
        END;
    END IF;
END;
$$;

-- ---------------------------------------------------------------------
-- 2. Grants.
--    * openerp_app keeps the DML privileges it needs, now constrained by RLS.
--    * openerp_outbox_relay: USAGE on schema public + SELECT/UPDATE on
--      event_outbox only. No INSERT, no DELETE: the relay never creates or
--      removes business events.
--    * The relay role is granted to the migration/owner session (and the
--      migrator role when it exists) so the relay job can
--      SET LOCAL ROLE openerp_outbox_relay. It is explicitly NOT granted to
--      openerp_app, preventing privilege escalation from tenant sessions.
-- ---------------------------------------------------------------------
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'openerp_app') THEN
        BEGIN
            GRANT SELECT, INSERT, UPDATE, DELETE ON public.event_outbox TO openerp_app;
        EXCEPTION WHEN insufficient_privilege THEN
            RAISE NOTICE 'Sprint 19 BUG-301: could not grant event_outbox DML to openerp_app (continuing)';
        END;
    END IF;

    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'openerp_outbox_relay') THEN
        BEGIN
            GRANT USAGE ON SCHEMA public TO openerp_outbox_relay;
            -- Converge on least privilege even if a previous run/operator
            -- granted more.
            REVOKE ALL ON public.event_outbox FROM openerp_outbox_relay;
            GRANT SELECT, UPDATE ON public.event_outbox TO openerp_outbox_relay;

            -- The relay runs on a session owned by the migration/current_user
            -- (dev/test) or a named job user; grant membership only to those.
            EXECUTE format('GRANT openerp_outbox_relay TO %I', current_user);
            IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'openerp_migrator') THEN
                EXECUTE 'GRANT openerp_outbox_relay TO openerp_migrator';
            END IF;
        EXCEPTION WHEN insufficient_privilege OR undefined_object THEN
            RAISE NOTICE 'Sprint 19 BUG-301: could not install openerp_outbox_relay grants/membership (continuing)';
        END;
    END IF;

    -- Defence in depth: the tenant runtime role must never be able to assume
    -- the cross-tenant relay role.
    IF EXISTS (
        SELECT 1
        FROM pg_auth_members m
        JOIN pg_roles granted ON granted.oid = m.roleid
        JOIN pg_roles member ON member.oid = m.member
        WHERE granted.rolname = 'openerp_outbox_relay'
          AND member.rolname = 'openerp_app'
    ) THEN
        BEGIN
            REVOKE openerp_outbox_relay FROM openerp_app;
        EXCEPTION WHEN insufficient_privilege OR undefined_object THEN
            RAISE NOTICE 'Sprint 19 BUG-301: could not revoke relay membership from openerp_app (continuing)';
        END;
    END IF;
END;
$$;

-- ---------------------------------------------------------------------
-- 3. RLS on the outbox itself.
-- ---------------------------------------------------------------------
ALTER TABLE public.event_outbox ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.event_outbox FORCE ROW LEVEL SECURITY;

-- ---------------------------------------------------------------------
-- 4. Tenant policies for openerp_app.
--    * SELECT/UPDATE/DELETE only rows of the transaction-local tenant GUC;
--      NULL-tenant (platform/auth) rows are invisible to tenant sessions.
--    * INSERT accepts the current tenant and, for platform/auth events, a
--      NULL tenant. It rejects rows owned by another tenant (no cross-tenant
--      writes).
-- ---------------------------------------------------------------------
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'openerp_app') THEN
        EXECUTE 'DROP POLICY IF EXISTS pol_event_outbox_app_select ON public.event_outbox';
        EXECUTE 'CREATE POLICY pol_event_outbox_app_select ON public.event_outbox
                 FOR SELECT TO openerp_app
                 USING (tenant_id = public.op_current_tenant())';

        EXECUTE 'DROP POLICY IF EXISTS pol_event_outbox_app_update ON public.event_outbox';
        EXECUTE 'CREATE POLICY pol_event_outbox_app_update ON public.event_outbox
                 FOR UPDATE TO openerp_app
                 USING (tenant_id = public.op_current_tenant())
                 WITH CHECK (tenant_id = public.op_current_tenant())';

        EXECUTE 'DROP POLICY IF EXISTS pol_event_outbox_app_delete ON public.event_outbox';
        EXECUTE 'CREATE POLICY pol_event_outbox_app_delete ON public.event_outbox
                 FOR DELETE TO openerp_app
                 USING (tenant_id = public.op_current_tenant())';

        EXECUTE 'DROP POLICY IF EXISTS pol_event_outbox_app_insert ON public.event_outbox';
        EXECUTE 'CREATE POLICY pol_event_outbox_app_insert ON public.event_outbox
                 FOR INSERT TO openerp_app
                 WITH CHECK (tenant_id IS NULL OR tenant_id = public.op_current_tenant())';
    END IF;
END;
$$;

-- ---------------------------------------------------------------------
-- 5. Relay policies for openerp_outbox_relay.
--    The policy is attached to the relay role via TO, which is equivalent to
--    USING (current_user = 'openerp_outbox_relay'); the relay intentionally
--    sees and updates every tenant row. No INSERT/DELETE policies exist and
--    the role has no such grants.
-- ---------------------------------------------------------------------
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'openerp_outbox_relay') THEN
        EXECUTE 'DROP POLICY IF EXISTS pol_event_outbox_relay_select ON public.event_outbox';
        EXECUTE 'CREATE POLICY pol_event_outbox_relay_select ON public.event_outbox
                 FOR SELECT TO openerp_outbox_relay
                 USING (true)';

        EXECUTE 'DROP POLICY IF EXISTS pol_event_outbox_relay_update ON public.event_outbox';
        EXECUTE 'CREATE POLICY pol_event_outbox_relay_update ON public.event_outbox
                 FOR UPDATE TO openerp_outbox_relay
                 USING (true)
                 WITH CHECK (true)';
    END IF;
END;
$$;

COMMENT ON TABLE public.event_outbox IS
    'Transactional outbox: rows are written in the same transaction as business data; the relay publishes them at-least-once. Tenant sessions only see their own tenant rows (BUG-301).';

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'openerp_outbox_relay') THEN
        COMMENT ON ROLE openerp_outbox_relay IS
            'Sprint 19 BUG-301: NOLOGIN relay role with SELECT/UPDATE on event_outbox only; assumed via SET LOCAL ROLE inside the relay transaction.';
    END IF;
END;
$$;

-- ---------------------------------------------------------------------
-- 6. Fail the migration if the security contract is not actually installed.
--    This intentionally fails instead of silently shipping the old gap.
-- ---------------------------------------------------------------------
DO $$
DECLARE
    enabled boolean;
    forced boolean;
    installed_policies int;
BEGIN
    SELECT c.relrowsecurity, c.relforcerowsecurity
    INTO enabled, forced
    FROM pg_class c
    JOIN pg_namespace n ON n.oid = c.relnamespace
    WHERE n.nspname = 'public' AND c.relname = 'event_outbox';

    SELECT count(*)
    INTO installed_policies
    FROM pg_policies
    WHERE schemaname = 'public'
      AND tablename = 'event_outbox'
      AND policyname IN (
          'pol_event_outbox_app_select',
          'pol_event_outbox_app_insert',
          'pol_event_outbox_app_update',
          'pol_event_outbox_app_delete',
          'pol_event_outbox_relay_select',
          'pol_event_outbox_relay_update'
      );

    IF NOT COALESCE(enabled, false) OR NOT COALESCE(forced, false) OR installed_policies <> 6 THEN
        RAISE EXCEPTION
            'Sprint 19 BUG-301: event_outbox RLS incomplete (enabled=%, forced=%, policies=%)',
            enabled, forced, installed_policies;
    END IF;

    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'openerp_outbox_relay')
       AND (has_table_privilege('openerp_outbox_relay', 'public.event_outbox', 'INSERT')
            OR has_table_privilege('openerp_outbox_relay', 'public.event_outbox', 'DELETE')) THEN
        RAISE EXCEPTION
            'Sprint 19 BUG-301: openerp_outbox_relay must not have INSERT/DELETE on event_outbox';
    END IF;
END;
$$;
