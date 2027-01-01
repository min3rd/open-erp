-- =====================================================================
-- Sprint 15 / TASK-830 — Purchasing module tenant_modules backfill (V12.17.0)
-- DES-DB-S15-001 v0.2; ADR-S22-001 v1.0.
--
-- * Every existing tenant except the hidden system tenant receives the
--   purchasing module row: status = 'ACTIVE', source = 'DEFAULT'.
-- * Idempotent (ON CONFLICT DO NOTHING) and zero demo transactions.
-- =====================================================================
SET search_path = public;

DO $$
DECLARE
    v_tenant uuid;
    v_system uuid := '00000000-0000-0000-0000-000000000001';
BEGIN
    FOR v_tenant IN
        SELECT id FROM public.tenants WHERE id <> v_system ORDER BY id
    LOOP
        PERFORM set_config('app.current_tenant_id', v_tenant::text, true);
        PERFORM set_config('app.tenant_id', v_tenant::text, true);

        INSERT INTO public.tenant_modules
            (tenant_id, module_key, status, source, enabled_at, disabled_at)
        VALUES (v_tenant, 'purchasing', 'ACTIVE', 'DEFAULT', now(), NULL)
        ON CONFLICT (tenant_id, module_key) DO NOTHING;
    END LOOP;

    PERFORM set_config('app.current_tenant_id', '', true);
    PERFORM set_config('app.tenant_id', '', true);
END
$$;
