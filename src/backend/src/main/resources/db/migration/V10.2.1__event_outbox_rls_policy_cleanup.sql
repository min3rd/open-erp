-- =====================================================================
-- Sprint 19 / BUG-301 (TR 1.3 upgrade path)
-- Remove non-canonical policies from public.event_outbox.
--
-- Why this migration exists:
--   * V10.2.0 installs the six reviewed event_outbox policies, but it only
--     drops/recreates policies it owns by name. Databases upgraded from an
--     earlier event_outbox RLS draft still carry permissive legacy policies
--     such as pol_event_outbox_tenant_read (TO PUBLIC, USING tenant_id =
--     op_current_tenant() OR tenant_id IS NULL) and
--     pol_event_outbox_tenant_write (TO PUBLIC).
--   * PostgreSQL ORs permissive policies, so a leftover PUBLIC SELECT policy
--     re-opened NULL-tenant platform events to tenant sessions and broke
--     OutboxRlsIsolationTest on upgraded databases while fresh databases
--     stayed green.
--   * This migration drops every policy on public.event_outbox whose name is
--     not one of the six canonical V10.2.0 policies, then fails closed if the
--     table does not match the reviewed policy contract.
--
-- Contract:
--   * V10.2.0 stays untouched and remains the owner of the canonical
--     policies and roles; this migration never recreates them.
--   * Only policies on public.event_outbox are considered; other tables are
--     not touched.
--   * Idempotent: on a converged database there is nothing to drop and the
--     assertions pass on every re-run.
--
-- Rollback: not applicable. Dropped non-canonical policies are the defect
-- this migration exists to remove; re-running is a no-op.
-- =====================================================================

DO $$
DECLARE
    canonical_names text[] := ARRAY[
        'pol_event_outbox_app_select',
        'pol_event_outbox_app_insert',
        'pol_event_outbox_app_update',
        'pol_event_outbox_app_delete',
        'pol_event_outbox_relay_select',
        'pol_event_outbox_relay_update'
    ];
    offending record;
    dropped int := 0;
    total_policies int;
    public_policies int;
    enabled boolean;
    forced boolean;
    roles_present boolean;
BEGIN
    -- -----------------------------------------------------------------
    -- 1. Drop every policy on public.event_outbox that is not canonical.
    --    This is the upgrade-path repair: fresh databases have only the six
    --    canonical policies, so the loop is a no-op there.
    -- -----------------------------------------------------------------
    FOR offending IN
        SELECT p.policyname
        FROM pg_policies p
        WHERE p.schemaname = 'public'
          AND p.tablename = 'event_outbox'
          AND p.policyname::text <> ALL (canonical_names)
        ORDER BY p.policyname
    LOOP
        EXECUTE format('DROP POLICY %I ON public.event_outbox', offending.policyname);
        dropped := dropped + 1;
        RAISE NOTICE 'Sprint 19 BUG-301: dropped non-canonical event_outbox policy %',
            offending.policyname;
    END LOOP;

    -- -----------------------------------------------------------------
    -- 2. Inspect the converged state.
    -- -----------------------------------------------------------------
    SELECT c.relrowsecurity, c.relforcerowsecurity
    INTO enabled, forced
    FROM pg_class c
    JOIN pg_namespace n ON n.oid = c.relnamespace
    WHERE n.nspname = 'public' AND c.relname = 'event_outbox';

    IF NOT FOUND THEN
        RAISE EXCEPTION
            'Sprint 19 BUG-301: public.event_outbox is missing; V10.1.0/V10.2.0 are not in the expected state';
    END IF;

    SELECT count(*),
           count(*) FILTER (WHERE 'public' = ANY (p.roles::text[]))
    INTO total_policies, public_policies
    FROM pg_policies p
    WHERE p.schemaname = 'public' AND p.tablename = 'event_outbox';

    SELECT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'openerp_app')
       AND EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'openerp_outbox_relay')
    INTO roles_present;

    IF NOT COALESCE(enabled, false) OR NOT COALESCE(forced, false) THEN
        RAISE EXCEPTION
            'Sprint 19 BUG-301: event_outbox must keep ENABLE+FORCE RLS (enabled=%, forced=%)',
            enabled, forced;
    END IF;

    -- A PUBLIC policy would OR itself into every role's checks; never allow it.
    IF public_policies > 0 THEN
        RAISE EXCEPTION
            'Sprint 19 BUG-301: event_outbox still has % PUBLIC policy(ies) after cleanup',
            public_policies;
    END IF;

    IF roles_present THEN
        IF total_policies <> 6 THEN
            RAISE EXCEPTION
                'Sprint 19 BUG-301: event_outbox must converge to exactly 6 canonical policies, found % (dropped=%)',
                total_policies, dropped;
        END IF;

        IF EXISTS (
            SELECT 1
            FROM pg_policies p
            WHERE p.schemaname = 'public'
              AND p.tablename = 'event_outbox'
              AND p.policyname::text <> ALL (canonical_names)
        ) THEN
            RAISE EXCEPTION
                'Sprint 19 BUG-301: non-canonical event_outbox policies survived cleanup';
        END IF;
    END IF;

    RAISE NOTICE
        'Sprint 19 BUG-301: event_outbox policy cleanup complete (dropped=%, remaining=%, public=%, roles_present=%)',
        dropped, total_policies, public_policies, roles_present;
END;
$$;
