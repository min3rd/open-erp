-- =====================================================================
-- Sprint 22 / W1 — RLS fail-closed, grants, contract views (TASK-688)
-- DES-DB-S22-001 §3, §3.4, §7; ADR-S22-003 §2.3, §2.6.
--
-- Applied after V12.1.0..V12.10.0 (all 108 module tables + system seed rows)
-- and before V12.12.0 (tenant_modules backfill).
--
-- Notes verified against the module migration sources:
--   * 104 module tables have tenant_id NOT NULL.
--   * 5 catalog tables allow tenant_id NULL for system rows:
--     catalog_types, catalog_items, catalog_item_edges, catalog_audit AND
--     catalog_type_relations (V1.0.1 seeds system relation rows with
--     tenant_id NULL). They get the nullable-tenant SELECT/write policy pair.
--   * The 2 document-template SYSTEM seeds live under the hidden system tenant
--     (tenant_id = 00000000-0000-0000-0000-000000000001, because
--     plg_doctpl_*.tenant_id is NOT NULL). Templates/versions/data_sources get
--     read access for SYSTEM rows and block tenant writes to SYSTEM/readonly rows.
-- =====================================================================
SET search_path = public;

-- ---------------------------------------------------------------------
-- 1. Enable + force RLS and create policies on all module tables + 2 tables
-- ---------------------------------------------------------------------
DO $$
DECLARE
    t text;
    v_system uuid := '00000000-0000-0000-0000-000000000001';
    module_tables text[] := ARRAY[
        -- catalog (8)
        'catalog_types', 'catalog_items', 'catalog_item_edges', 'catalog_type_grants',
        'catalog_audit', 'catalog_type_relations',
        'plg_catalog_cross_plugin_inbox', 'plg_catalog_catalog_sync_inbox',
        -- organization (5)
        'plg_organization_branches', 'plg_organization_departments', 'plg_organization_memberships',
        'plg_organization_branch_access', 'plg_organization_outbox',
        -- employee (17)
        'plg_employee_profiles', 'plg_employee_assignments', 'plg_employee_reporting_relationships',
        'plg_employee_documents', 'plg_employee_contracts', 'plg_employee_job_history',
        'plg_employee_field_config', 'plg_employee_approval_config', 'plg_employee_change_requests',
        'plg_employee_change_request_steps', 'plg_employee_onboarding_invites',
        'plg_employee_update_campaigns', 'plg_employee_update_campaign_recipients',
        'plg_employee_consents', 'plg_employee_privacy_requests', 'plg_employee_outbox',
        'plg_employee_cross_plugin_inbox',
        -- form (5)
        'plg_form_definitions', 'plg_form_definitions_versions', 'plg_form_responses',
        'plg_form_files', 'plg_form_public_events',
        -- workflow (6)
        'plg_workflow_definitions', 'plg_workflow_instances', 'plg_workflow_tasks',
        'plg_workflow_events', 'plg_workflow_triggers', 'plg_workflow_webhook_endpoints',
        -- attendance (21)
        'plg_attendance_shift_definitions', 'plg_attendance_shift_templates',
        'plg_attendance_shift_assignments', 'plg_attendance_holidays', 'plg_attendance_logs',
        'plg_attendance_records', 'plg_attendance_ot_windows', 'plg_attendance_hanging_checks',
        'plg_attendance_devices', 'plg_attendance_settings', 'plg_attendance_employee_refs',
        'plg_attendance_outbox', 'plg_attendance_request_types', 'plg_attendance_requests',
        'plg_attendance_leave_types', 'plg_attendance_leave_ledger', 'plg_attendance_leave_balances',
        'plg_attendance_timesheets', 'plg_attendance_timesheet_confirmations',
        'plg_attendance_export_templates', 'plg_attendance_audit_logs',
        -- document-template (16)
        'plg_doctpl_templates', 'plg_doctpl_template_versions', 'plg_doctpl_runtime_param_bindings',
        'plg_doctpl_data_sources', 'plg_doctpl_approval_logs', 'plg_doctpl_template_diffs',
        'plg_doctpl_output_snapshots', 'plg_doctpl_output_revocations', 'plg_doctpl_print_counters',
        'plg_doctpl_reprint_overrides', 'plg_doctpl_distribution_ledger', 'plg_doctpl_email_logs',
        'plg_doctpl_batch_jobs', 'plg_doctpl_mail_channels', 'plg_doctpl_brand_assets',
        'plg_doctpl_tenant_policies',
        -- in-app-notification (2)
        'plg_in_app_notification_notifications', 'plg_in_app_notification_preferences',
        -- office-webapp (3)
        'plg_office_documents', 'plg_office_document_versions', 'plg_office_document_permissions',
        -- inventory (25)
        'warehouses', 'warehouse_zones', 'warehouse_racks', 'warehouse_bins', 'skus', 'sku_uoms',
        'lots', 'serials', 'stock_ledger_entries', 'stock_balances', 'stock_reservations',
        'period_locks', 'avco_cost_history', 'inventory_vouchers', 'inventory_voucher_lines',
        'qc_inspections', 'transfer_discrepancies', 'stocktake_sessions', 'stocktake_lines',
        'approval_history', 'inventory_audit_logs', 'inventory_lineage', 'inventory_outbox',
        'inventory_inbox', 'inventory_form_snapshots'
    ];
    catalog_nullable text[] := ARRAY[
        'catalog_types', 'catalog_items', 'catalog_item_edges', 'catalog_audit',
        'catalog_type_relations'
    ];
    all_tables text[] := module_tables || ARRAY['tenant_modules', 'module_outbox_events'];
BEGIN
    FOREACH t IN ARRAY all_tables LOOP
        EXECUTE format('ALTER TABLE public.%I ENABLE ROW LEVEL SECURITY', t);
        EXECUTE format('ALTER TABLE public.%I FORCE ROW LEVEL SECURITY', t);
        EXECUTE format('DROP POLICY IF EXISTS %I ON public.%I', 'pol_' || t || '_tenant', t);
        EXECUTE format('DROP POLICY IF EXISTS %I ON public.%I', 'pol_' || t || '_tenant_select', t);
        EXECUTE format('DROP POLICY IF EXISTS %I ON public.%I', 'pol_' || t || '_tenant_write', t);

        IF t = ANY (catalog_nullable) THEN
            -- Nullable catalog tables: tenant sees own rows + system rows
            -- (tenant_id NULL); writes only own rows, or system rows when GUC
            -- is the system tenant. Unauthenticated sessions (no GUC) see 0 rows.
            EXECUTE format(
                'CREATE POLICY %I ON public.%I FOR SELECT USING ('
                || 'public.op_current_tenant() IS NOT NULL AND ('
                || 'tenant_id = public.op_current_tenant() OR tenant_id IS NULL))',
                'pol_' || t || '_tenant_select', t);
            EXECUTE format(
                'CREATE POLICY %I ON public.%I FOR ALL USING ('
                || 'tenant_id = public.op_current_tenant() OR (tenant_id IS NULL AND public.op_is_system_tenant())) '
                || 'WITH CHECK ('
                || 'tenant_id = public.op_current_tenant() OR (tenant_id IS NULL AND public.op_is_system_tenant()))',
                'pol_' || t || '_tenant_write', t);
        ELSIF t = 'plg_doctpl_templates' THEN
            -- SYSTEM templates are shared read-only rows owned by the system tenant.
            EXECUTE format(
                'CREATE POLICY %I ON public.%I FOR SELECT USING ('
                || 'public.op_current_tenant() IS NOT NULL AND ('
                || 'tenant_id = public.op_current_tenant() OR (tenant_id = %L::uuid AND scope_level = ''SYSTEM'')))',
                'pol_' || t || '_tenant_select', t, v_system);
            EXECUTE format(
                'CREATE POLICY %I ON public.%I FOR ALL USING ('
                || 'tenant_id = public.op_current_tenant() AND (scope_level <> ''SYSTEM'' OR public.op_is_system_tenant())) '
                || 'WITH CHECK ('
                || 'tenant_id = public.op_current_tenant() AND (scope_level <> ''SYSTEM'' OR public.op_is_system_tenant()))',
                'pol_' || t || '_tenant_write', t);
        ELSIF t IN ('plg_doctpl_template_versions', 'plg_doctpl_data_sources') THEN
            EXECUTE format(
                'CREATE POLICY %I ON public.%I FOR SELECT USING ('
                || 'public.op_current_tenant() IS NOT NULL AND ('
                || 'tenant_id = public.op_current_tenant() OR (tenant_id = %L::uuid AND is_system_readonly)))',
                'pol_' || t || '_tenant_select', t, v_system);
            EXECUTE format(
                'CREATE POLICY %I ON public.%I FOR ALL USING ('
                || 'tenant_id = public.op_current_tenant() AND (NOT is_system_readonly OR public.op_is_system_tenant())) '
                || 'WITH CHECK ('
                || 'tenant_id = public.op_current_tenant() AND (NOT is_system_readonly OR public.op_is_system_tenant()))',
                'pol_' || t || '_tenant_write', t);
        ELSE
            EXECUTE format(
                'CREATE POLICY %I ON public.%I FOR ALL USING (tenant_id = public.op_current_tenant()) '
                || 'WITH CHECK (tenant_id = public.op_current_tenant())',
                'pol_' || t || '_tenant', t);
        END IF;
    END LOOP;
END
$$;

-- ---------------------------------------------------------------------
-- 2. Invariant checks (fail migration if any invariant is violated)
-- ---------------------------------------------------------------------
DO $$
DECLARE
    bad text;
    expected text[] := ARRAY[
        'catalog_types', 'catalog_items', 'catalog_item_edges', 'catalog_type_grants',
        'catalog_audit', 'catalog_type_relations',
        'plg_catalog_cross_plugin_inbox', 'plg_catalog_catalog_sync_inbox',
        'plg_organization_branches', 'plg_organization_departments', 'plg_organization_memberships',
        'plg_organization_branch_access', 'plg_organization_outbox',
        'plg_employee_profiles', 'plg_employee_assignments', 'plg_employee_reporting_relationships',
        'plg_employee_documents', 'plg_employee_contracts', 'plg_employee_job_history',
        'plg_employee_field_config', 'plg_employee_approval_config', 'plg_employee_change_requests',
        'plg_employee_change_request_steps', 'plg_employee_onboarding_invites',
        'plg_employee_update_campaigns', 'plg_employee_update_campaign_recipients',
        'plg_employee_consents', 'plg_employee_privacy_requests', 'plg_employee_outbox',
        'plg_employee_cross_plugin_inbox',
        'plg_form_definitions', 'plg_form_definitions_versions', 'plg_form_responses',
        'plg_form_files', 'plg_form_public_events',
        'plg_workflow_definitions', 'plg_workflow_instances', 'plg_workflow_tasks',
        'plg_workflow_events', 'plg_workflow_triggers', 'plg_workflow_webhook_endpoints',
        'plg_attendance_shift_definitions', 'plg_attendance_shift_templates',
        'plg_attendance_shift_assignments', 'plg_attendance_holidays', 'plg_attendance_logs',
        'plg_attendance_records', 'plg_attendance_ot_windows', 'plg_attendance_hanging_checks',
        'plg_attendance_devices', 'plg_attendance_settings', 'plg_attendance_employee_refs',
        'plg_attendance_outbox', 'plg_attendance_request_types', 'plg_attendance_requests',
        'plg_attendance_leave_types', 'plg_attendance_leave_ledger', 'plg_attendance_leave_balances',
        'plg_attendance_timesheets', 'plg_attendance_timesheet_confirmations',
        'plg_attendance_export_templates', 'plg_attendance_audit_logs',
        'plg_doctpl_templates', 'plg_doctpl_template_versions', 'plg_doctpl_runtime_param_bindings',
        'plg_doctpl_data_sources', 'plg_doctpl_approval_logs', 'plg_doctpl_template_diffs',
        'plg_doctpl_output_snapshots', 'plg_doctpl_output_revocations', 'plg_doctpl_print_counters',
        'plg_doctpl_reprint_overrides', 'plg_doctpl_distribution_ledger', 'plg_doctpl_email_logs',
        'plg_doctpl_batch_jobs', 'plg_doctpl_mail_channels', 'plg_doctpl_brand_assets',
        'plg_doctpl_tenant_policies',
        'plg_in_app_notification_notifications', 'plg_in_app_notification_preferences',
        'plg_office_documents', 'plg_office_document_versions', 'plg_office_document_permissions',
        'warehouses', 'warehouse_zones', 'warehouse_racks', 'warehouse_bins', 'skus', 'sku_uoms',
        'lots', 'serials', 'stock_ledger_entries', 'stock_balances', 'stock_reservations',
        'period_locks', 'avco_cost_history', 'inventory_vouchers', 'inventory_voucher_lines',
        'qc_inspections', 'transfer_discrepancies', 'stocktake_sessions', 'stocktake_lines',
        'approval_history', 'inventory_audit_logs', 'inventory_lineage', 'inventory_outbox',
        'inventory_inbox', 'inventory_form_snapshots',
        'tenant_modules', 'module_outbox_events'
    ];
BEGIN
    -- 2.1 Every expected module table must exist.
    SELECT string_agg(e.t, ',' ORDER BY e.t) INTO bad
      FROM unnest(expected) AS e(t)
     WHERE to_regclass('public.' || quote_ident(e.t)) IS NULL;
    IF bad IS NOT NULL THEN
        RAISE EXCEPTION 'RLS invariant failed: missing module tables: %', bad;
    END IF;

    -- 2.2 Every expected table must have ENABLE+FORCE RLS and at least one policy.
    SELECT string_agg(c.relname, ',' ORDER BY c.relname) INTO bad
      FROM pg_class c
      JOIN pg_namespace n ON n.oid = c.relnamespace
     WHERE n.nspname = 'public'
       AND c.relkind = 'r'
       AND c.relname = ANY (expected)
       AND (NOT c.relrowsecurity OR NOT c.relforcerowsecurity
            OR NOT EXISTS (SELECT 1 FROM pg_policy p WHERE p.polrelid = c.oid));
    IF bad IS NOT NULL THEN
        RAISE EXCEPTION 'RLS invariant failed for: %', bad;
    END IF;

    -- 2.3 Nullable catalog tables must expose the SELECT + write policy pair.
    SELECT string_agg(t, ',' ORDER BY t) INTO bad
      FROM unnest(ARRAY['catalog_types', 'catalog_items', 'catalog_item_edges',
                        'catalog_audit', 'catalog_type_relations']) AS t
     WHERE (SELECT count(*) FROM pg_policies p
             WHERE p.schemaname = 'public' AND p.tablename = t) < 2;
    IF bad IS NOT NULL THEN
        RAISE EXCEPTION 'Catalog nullable RLS policy incomplete for: %', bad;
    END IF;

    -- 2.4 Any other public table carrying tenant_id must be RLS-protected unless
    --     it is in the reviewed Core/platform allowlist.
    SELECT string_agg(c.relname, ',' ORDER BY c.relname) INTO bad
      FROM pg_class c
      JOIN pg_namespace n ON n.oid = c.relnamespace
     WHERE n.nspname = 'public'
       AND c.relkind = 'r'
       AND EXISTS (
           SELECT 1 FROM information_schema.columns col
            WHERE col.table_schema = 'public'
              AND col.table_name = c.relname
              AND col.column_name = 'tenant_id')
       AND NOT (c.relname = ANY (expected))
       AND NOT c.relrowsecurity
       AND c.relname NOT IN (
           'tenants', 'users', 'user_tenants',
           'plugin_catalog', 'plugin_versions', 'plugin_ui_slots', 'plugin_credentials',
           'plugin_operation_logs', 'plugin_events', 'plugin_event_deliveries',
           'plugin_public_sessions', 'tenant_database_registry', 'event_outbox',
           'flyway_schema_history', 'legacy_migration_runs')
       AND c.relname NOT LIKE 'platform_audit_logs%';
    IF bad IS NOT NULL THEN
        RAISE EXCEPTION 'Tenant-id tables without RLS (classify them): %', bad;
    END IF;

    -- 2.5 Runtime role invariants.
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'openerp_app' AND (rolsuper OR rolbypassrls)) THEN
        RAISE EXCEPTION 'RLS invariant failed: openerp_app must be NOSUPERUSER NOBYPASSRLS';
    END IF;
    IF EXISTS (
        SELECT 1
          FROM pg_class c
          JOIN pg_namespace n ON n.oid = c.relnamespace
          JOIN pg_roles r ON r.oid = c.relowner
         WHERE n.nspname = 'public' AND r.rolname = 'openerp_app') THEN
        RAISE EXCEPTION 'RLS invariant failed: openerp_app must not own public relations';
    END IF;
END
$$;

-- ---------------------------------------------------------------------
-- 3. Grants for openerp_app + revoke ops table
-- ---------------------------------------------------------------------
DO $$
DECLARE
    t text;
    module_tables text[] := ARRAY[
        'catalog_types', 'catalog_items', 'catalog_item_edges', 'catalog_type_grants',
        'catalog_audit', 'catalog_type_relations',
        'plg_catalog_cross_plugin_inbox', 'plg_catalog_catalog_sync_inbox',
        'plg_organization_branches', 'plg_organization_departments', 'plg_organization_memberships',
        'plg_organization_branch_access', 'plg_organization_outbox',
        'plg_employee_profiles', 'plg_employee_assignments', 'plg_employee_reporting_relationships',
        'plg_employee_documents', 'plg_employee_contracts', 'plg_employee_job_history',
        'plg_employee_field_config', 'plg_employee_approval_config', 'plg_employee_change_requests',
        'plg_employee_change_request_steps', 'plg_employee_onboarding_invites',
        'plg_employee_update_campaigns', 'plg_employee_update_campaign_recipients',
        'plg_employee_consents', 'plg_employee_privacy_requests', 'plg_employee_outbox',
        'plg_employee_cross_plugin_inbox',
        'plg_form_definitions', 'plg_form_definitions_versions', 'plg_form_responses',
        'plg_form_files', 'plg_form_public_events',
        'plg_workflow_definitions', 'plg_workflow_instances', 'plg_workflow_tasks',
        'plg_workflow_events', 'plg_workflow_triggers', 'plg_workflow_webhook_endpoints',
        'plg_attendance_shift_definitions', 'plg_attendance_shift_templates',
        'plg_attendance_shift_assignments', 'plg_attendance_holidays', 'plg_attendance_logs',
        'plg_attendance_records', 'plg_attendance_ot_windows', 'plg_attendance_hanging_checks',
        'plg_attendance_devices', 'plg_attendance_settings', 'plg_attendance_employee_refs',
        'plg_attendance_outbox', 'plg_attendance_request_types', 'plg_attendance_requests',
        'plg_attendance_leave_types', 'plg_attendance_leave_ledger', 'plg_attendance_leave_balances',
        'plg_attendance_timesheets', 'plg_attendance_timesheet_confirmations',
        'plg_attendance_export_templates', 'plg_attendance_audit_logs',
        'plg_doctpl_templates', 'plg_doctpl_template_versions', 'plg_doctpl_runtime_param_bindings',
        'plg_doctpl_data_sources', 'plg_doctpl_approval_logs', 'plg_doctpl_template_diffs',
        'plg_doctpl_output_snapshots', 'plg_doctpl_output_revocations', 'plg_doctpl_print_counters',
        'plg_doctpl_reprint_overrides', 'plg_doctpl_distribution_ledger', 'plg_doctpl_email_logs',
        'plg_doctpl_batch_jobs', 'plg_doctpl_mail_channels', 'plg_doctpl_brand_assets',
        'plg_doctpl_tenant_policies',
        'plg_in_app_notification_notifications', 'plg_in_app_notification_preferences',
        'plg_office_documents', 'plg_office_document_versions', 'plg_office_document_permissions',
        'warehouses', 'warehouse_zones', 'warehouse_racks', 'warehouse_bins', 'skus', 'sku_uoms',
        'lots', 'serials', 'stock_ledger_entries', 'stock_balances', 'stock_reservations',
        'period_locks', 'avco_cost_history', 'inventory_vouchers', 'inventory_voucher_lines',
        'qc_inspections', 'transfer_discrepancies', 'stocktake_sessions', 'stocktake_lines',
        'approval_history', 'inventory_audit_logs', 'inventory_lineage', 'inventory_outbox',
        'inventory_inbox', 'inventory_form_snapshots',
        'tenant_modules', 'module_outbox_events'
    ];
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'openerp_app') THEN
        EXECUTE 'GRANT USAGE ON SCHEMA public TO openerp_app';
        FOREACH t IN ARRAY module_tables LOOP
            EXECUTE format('GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE public.%I TO openerp_app', t);
        END LOOP;
        EXECUTE 'GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA public TO openerp_app';
        EXECUTE 'REVOKE ALL ON TABLE public.legacy_migration_runs FROM openerp_app';
    END IF;
END
$$;

REVOKE ALL ON TABLE public.legacy_migration_runs FROM PUBLIC;

-- ---------------------------------------------------------------------
-- 4. Cross-module contract views (DES-DB-S22-001 §7)
--    Columns mirror the approved Sprint 21 contract allowlist
--    (PluginDbContractCatalog) and the real migration columns; no SELECT *.
-- ---------------------------------------------------------------------

-- catalog (TENANT_OR_SYSTEM: shared system rows have tenant_id NULL)
DROP VIEW IF EXISTS public.api_catalog_type_v;
CREATE VIEW public.api_catalog_type_v WITH (security_barrier = true, security_invoker = true) AS
SELECT id, tenant_id, code, name_key, description_key, hierarchy_mode, allowed_relations,
       allowed_parent_types, max_depth, min_parents, allow_free_text, versioned, effective_dated,
       attributes_schema, status, created_at, updated_at, system_type_id
  FROM public.catalog_types
 WHERE public.op_current_tenant() IS NOT NULL
   AND (tenant_id IS NULL OR tenant_id = public.op_current_tenant());

DROP VIEW IF EXISTS public.api_catalog_item_v;
CREATE VIEW public.api_catalog_item_v WITH (security_barrier = true, security_invoker = true) AS
SELECT id, tenant_id, type_id, version_group_id, version, code, name, name_en, description,
       attributes, sort_order, status, valid_from, valid_to, supersedes_item_id, system_item_id,
       created_at, updated_at
  FROM public.catalog_items
 WHERE public.op_current_tenant() IS NOT NULL
   AND (tenant_id IS NULL OR tenant_id = public.op_current_tenant());

-- employee
DROP VIEW IF EXISTS public.api_employee_identity_v;
CREATE VIEW public.api_employee_identity_v WITH (security_barrier = true, security_invoker = true) AS
SELECT id AS employee_id, employee_code, full_name, user_id, status, employee_type, exit_date, updated_at
  FROM public.plg_employee_profiles
 WHERE tenant_id = public.op_current_tenant();

DROP VIEW IF EXISTS public.api_employee_assignment_v;
CREATE VIEW public.api_employee_assignment_v WITH (security_barrier = true, security_invoker = true) AS
SELECT id, employee_id, branch_id, department_id, job_title, manager_employee_id, is_primary,
       valid_from, valid_to, status, updated_at
  FROM public.plg_employee_assignments
 WHERE tenant_id = public.op_current_tenant();

DROP VIEW IF EXISTS public.api_employee_profile_v;
CREATE VIEW public.api_employee_profile_v WITH (security_barrier = true, security_invoker = true) AS
SELECT id, employee_code, user_id, status, employee_type, full_name, date_of_birth, gender,
       nationality, marital_status, national_id, national_id_issue_date, national_id_issue_place,
       tax_code, social_insurance_no, health_insurance_no, personal_email, work_email, phone,
       current_address, permanent_address, emergency_contact_name, emergency_contact_relationship,
       emergency_contact_phone, education_level, school, major, graduation_year, exit_date,
       exit_reason, created_at, updated_at
  FROM public.plg_employee_profiles
 WHERE tenant_id = public.op_current_tenant();

-- form
DROP VIEW IF EXISTS public.api_form_response_v;
CREATE VIEW public.api_form_response_v WITH (security_barrier = true, security_invoker = true) AS
SELECT id, form_id, form_version, status, responder_email, submitted_by_user_id, submitted_at,
       answers, entity_write_status, entity_write_error, entity_write_event_id
  FROM public.plg_form_responses
 WHERE tenant_id = public.op_current_tenant();

DROP VIEW IF EXISTS public.api_form_file_v;
CREATE VIEW public.api_form_file_v WITH (security_barrier = true, security_invoker = true) AS
SELECT id, form_id, response_id, storage_key, original_name, content_type, size_bytes,
       scan_status, created_at
  FROM public.plg_form_files
 WHERE tenant_id = public.op_current_tenant();

-- organization
DROP VIEW IF EXISTS public.api_org_branch_v;
CREATE VIEW public.api_org_branch_v WITH (security_barrier = true, security_invoker = true) AS
SELECT id, code, name, phone, address, is_default, status, created_at, updated_at
  FROM public.plg_organization_branches
 WHERE tenant_id = public.op_current_tenant();

DROP VIEW IF EXISTS public.api_org_department_v;
CREATE VIEW public.api_org_department_v WITH (security_barrier = true, security_invoker = true) AS
SELECT id, branch_id, parent_id, code, name, manager_user_id, status, created_at, updated_at
  FROM public.plg_organization_departments
 WHERE tenant_id = public.op_current_tenant();

-- workflow
DROP VIEW IF EXISTS public.api_workflow_instance_v;
CREATE VIEW public.api_workflow_instance_v WITH (security_barrier = true, security_invoker = true) AS
SELECT id, definition_id, definition_version, status, outcome, trigger_type, source_ref,
       initiated_by, created_at, completed_at
  FROM public.plg_workflow_instances
 WHERE tenant_id = public.op_current_tenant();

-- inventory (mirrors plugins/inventory/migrations/V1.0.6 read contracts, adapted to public schema)
DROP VIEW IF EXISTS public.api_inventory_balance_v;
CREATE VIEW public.api_inventory_balance_v WITH (security_barrier = true, security_invoker = true) AS
SELECT id, tenant_id, warehouse_id, bin_id, sku_id, lot_id,
       on_hand_qty, reserved_qty, available_qty, in_transit_qty, incoming_qty, updated_at
  FROM public.stock_balances
 WHERE tenant_id = public.op_current_tenant();

DROP VIEW IF EXISTS public.api_inventory_stock_v;
CREATE VIEW public.api_inventory_stock_v WITH (security_barrier = true, security_invoker = true) AS
SELECT id, tenant_id, posting_at, warehouse_id, bin_id, sku_id, lot_id,
       qty_delta, qty_after, movement_type, voucher_type, voucher_id, created_by
  FROM public.stock_ledger_entries
 WHERE tenant_id = public.op_current_tenant();

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'openerp_app') THEN
        EXECUTE 'GRANT SELECT ON public.api_catalog_type_v TO openerp_app';
        EXECUTE 'GRANT SELECT ON public.api_catalog_item_v TO openerp_app';
        EXECUTE 'GRANT SELECT ON public.api_employee_identity_v TO openerp_app';
        EXECUTE 'GRANT SELECT ON public.api_employee_assignment_v TO openerp_app';
        EXECUTE 'GRANT SELECT ON public.api_employee_profile_v TO openerp_app';
        EXECUTE 'GRANT SELECT ON public.api_form_response_v TO openerp_app';
        EXECUTE 'GRANT SELECT ON public.api_form_file_v TO openerp_app';
        EXECUTE 'GRANT SELECT ON public.api_org_branch_v TO openerp_app';
        EXECUTE 'GRANT SELECT ON public.api_org_department_v TO openerp_app';
        EXECUTE 'GRANT SELECT ON public.api_workflow_instance_v TO openerp_app';
        EXECUTE 'GRANT SELECT ON public.api_inventory_balance_v TO openerp_app';
        EXECUTE 'GRANT SELECT ON public.api_inventory_stock_v TO openerp_app';
    END IF;
END
$$;
