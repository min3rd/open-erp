-- =====================================================================
-- Sprint 14 / TASK-805 — CRM module tenant_modules backfill (V12.15.0)
-- DES-DB-S14-001 1.1 §8.1; ADR-S14-001 1.1.
--
-- * Every existing tenant except the hidden system tenant
--   (00000000-0000-0000-0000-000000000001) receives the CRM module row:
--   status = 'ACTIVE', source = 'DEFAULT', enabled_at = now().
-- * Existing tenant_modules rows (for example CRM disabled by tenant/platform)
--   are preserved: ON CONFLICT (tenant_id, module_key) DO NOTHING.
-- * The loop sets the transaction-local tenant GUC per tenant so the FORCE RLS
--   policy on tenant_modules also allows the insert for a non-superuser owner
--   (same pattern as V12.12.0).
-- * Idempotent: re-running this script changes no rows.
-- * Does not modify V12.12.0 or the 10 existing module rows.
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
        VALUES (v_tenant, 'crm', 'ACTIVE', 'DEFAULT', now(), NULL)
        ON CONFLICT (tenant_id, module_key) DO NOTHING;
    END LOOP;

    PERFORM set_config('app.current_tenant_id', '', true);
    PERFORM set_config('app.tenant_id', '', true);
END
$$;
