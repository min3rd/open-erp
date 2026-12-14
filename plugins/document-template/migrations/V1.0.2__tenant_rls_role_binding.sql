-- =====================================================================
-- Sprint 21 / BUG-328 - Bind document-template tenant RLS to the direct
-- plugin role binding instead of the legacy tenant GUC.
--
-- Direct plugin sessions (PLUGIN_DATA_MODE=DIRECT) do not set the legacy
-- tenant GUC (DES-ARCH-S21-001 §17.6). The previous policies in
-- V1.0.0 §5 therefore evaluated to `tenant_id = NULL` and filtered every
-- row, so DIRECT reads returned 0 rows even though the schema held data.
--
-- `public.op_plugin_tenant()` (Core V11, DES-DB-S21-001 / ADR-S21-001)
-- maps `session_user` to `core_meta.plugin_db_role_binding` and returns
-- NULL when the role has no ACTIVE binding. `tenant_id = NULL` evaluates
-- to NULL, so an unbound/PENDING role is fail-closed (0 rows).
--
-- This migration is additive and idempotent: it only replaces the 16
-- tenant policies created by V1.0.0 §5. Table data is untouched. The
-- legacy policy predicates are restored by the matching `.down.sql`.
-- Precondition: Core migration V11.0.0 (public.op_plugin_tenant()) has
-- already been applied.
-- =====================================================================
DO $$
DECLARE
    t text;
    tables text[] := ARRAY[
        'plg_doctpl_templates', 'plg_doctpl_template_versions', 'plg_doctpl_runtime_param_bindings',
        'plg_doctpl_data_sources', 'plg_doctpl_approval_logs', 'plg_doctpl_template_diffs',
        'plg_doctpl_output_snapshots', 'plg_doctpl_output_revocations', 'plg_doctpl_print_counters',
        'plg_doctpl_reprint_overrides', 'plg_doctpl_distribution_ledger', 'plg_doctpl_email_logs',
        'plg_doctpl_batch_jobs', 'plg_doctpl_mail_channels', 'plg_doctpl_brand_assets',
        'plg_doctpl_tenant_policies'
    ];
BEGIN
    IF to_regprocedure('public.op_plugin_tenant()') IS NULL THEN
        RAISE EXCEPTION 'DOCTPL_RLS_BINDING_FUNCTION_MISSING: public.op_plugin_tenant() is required before V1.0.2'
            USING ERRCODE = '42883';
    END IF;

    FOREACH t IN ARRAY tables LOOP
        EXECUTE format('ALTER TABLE %I ENABLE ROW LEVEL SECURITY', t);
        EXECUTE format('DROP POLICY IF EXISTS pol_%1$s_tenant ON %1$I', t);
        IF t = 'plg_doctpl_templates' THEN
            EXECUTE format($f$
                CREATE POLICY pol_%1$s_tenant ON %1$I
                USING (tenant_id = public.op_plugin_tenant())
                WITH CHECK (tenant_id = public.op_plugin_tenant()
                            AND scope_level <> 'SYSTEM')$f$, t);
        ELSIF t IN ('plg_doctpl_template_versions', 'plg_doctpl_data_sources') THEN
            EXECUTE format($f$
                CREATE POLICY pol_%1$s_tenant ON %1$I
                USING (tenant_id = public.op_plugin_tenant())
                WITH CHECK (tenant_id = public.op_plugin_tenant()
                            AND NOT is_system_readonly)$f$, t);
        ELSE
            EXECUTE format($f$
                CREATE POLICY pol_%1$s_tenant ON %1$I
                USING (tenant_id = public.op_plugin_tenant())
                WITH CHECK (tenant_id = public.op_plugin_tenant())$f$, t);
        END IF;
    END LOOP;
END $$;
