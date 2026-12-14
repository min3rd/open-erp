-- =====================================================================
-- Rollback for V1.0.2__tenant_rls_role_binding.sql (BUG-328).
--
-- Restores the exact legacy `app.tenant_id` GUC policies from V1.0.0 §5,
-- including the extra WITH CHECK predicates:
--   * plg_doctpl_templates                -> scope_level <> 'SYSTEM'
--   * plg_doctpl_template_versions        -> NOT is_system_readonly
--   * plg_doctpl_data_sources             -> NOT is_system_readonly
-- No table, row, index or trigger is dropped; only policies are replaced.
-- Idempotent (DROP POLICY IF EXISTS + CREATE POLICY).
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
    FOREACH t IN ARRAY tables LOOP
        EXECUTE format('DROP POLICY IF EXISTS pol_%1$s_tenant ON %1$I', t);
        IF t = 'plg_doctpl_templates' THEN
            EXECUTE format($f$
                CREATE POLICY pol_%1$s_tenant ON %1$I
                USING (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid)
                WITH CHECK (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid
                            AND scope_level <> 'SYSTEM')$f$, t);
        ELSIF t IN ('plg_doctpl_template_versions', 'plg_doctpl_data_sources') THEN
            EXECUTE format($f$
                CREATE POLICY pol_%1$s_tenant ON %1$I
                USING (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid)
                WITH CHECK (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid
                            AND NOT is_system_readonly)$f$, t);
        ELSE
            EXECUTE format($f$
                CREATE POLICY pol_%1$s_tenant ON %1$I
                USING (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid)
                WITH CHECK (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid)$f$, t);
        END IF;
    END LOOP;
END $$;
