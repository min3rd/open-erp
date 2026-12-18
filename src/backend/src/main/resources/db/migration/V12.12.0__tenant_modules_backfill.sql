-- =====================================================================
-- Sprint 22 / W1 — tenant_modules backfill from legacy tenant_plugins
-- DES-DB-S22-001 §5 / ADR-S22-003 §2.5, §2.8; TASK-688.
--
-- * Every tenant except the hidden system tenant gets 10 module rows.
-- * Legacy ledger row exists and status = ACTIVE  -> ACTIVE
-- * Legacy ledger row exists and status <> ACTIVE -> INACTIVE
-- * No legacy ledger row                          -> ACTIVE (SME default, Q-S22-05)
-- * source = 'DEFAULT'; enabled_at/disabled_at aligned with status.
-- * tenant_plugins is read-only here (never modified).
-- * Existing rows are preserved: ON CONFLICT (tenant_id, module_key) DO NOTHING.
-- * The loop sets the transaction-local tenant GUC per tenant so the FORCE RLS
--   policy on tenant_modules also allows the insert for a non-superuser owner.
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
        SELECT v_tenant,
               m.module_key,
               CASE
                   WHEN lp.status IS NOT NULL AND upper(lp.status) <> 'ACTIVE' THEN 'INACTIVE'
                   ELSE 'ACTIVE'
               END,
               'DEFAULT',
               CASE
                   WHEN lp.status IS NOT NULL AND upper(lp.status) <> 'ACTIVE' THEN NULL
                   ELSE now()
               END,
               CASE
                   WHEN lp.status IS NOT NULL AND upper(lp.status) <> 'ACTIVE' THEN now()
                   ELSE NULL
               END
          FROM (VALUES
                  ('catalog',              ARRAY['catalog']),
                  ('org-structure',        ARRAY['org-structure', 'organization', 'organization-plugin', 'organization_plugin', 'org_structure']),
                  ('employee',             ARRAY['employee']),
                  ('form',                 ARRAY['form']),
                  ('workflow',             ARRAY['workflow']),
                  ('attendance',           ARRAY['attendance']),
                  ('document-template',    ARRAY['document-template', 'doctpl', 'document_template']),
                  ('in-app-notification',  ARRAY['in-app-notification', 'in_app_notification', 'notification', 'notification-plugin', 'notification_plugin']),
                  ('office-webapp',        ARRAY['office-webapp', 'office_webapp', 'office']),
                  ('inventory',            ARRAY['inventory'])
               ) AS m(module_key, legacy_keys)
          LEFT JOIN LATERAL (
              SELECT tp.status
                FROM public.tenant_plugins tp
               WHERE tp.tenant_id = v_tenant
                 AND lower(tp.plugin_key) = ANY (m.legacy_keys)
               ORDER BY CASE WHEN lower(tp.plugin_key) = m.module_key THEN 0 ELSE 1 END,
                        tp.plugin_key
               LIMIT 1
          ) lp ON true
        ON CONFLICT (tenant_id, module_key) DO NOTHING;
    END LOOP;

    PERFORM set_config('app.current_tenant_id', '', true);
    PERFORM set_config('app.tenant_id', '', true);
END
$$;
