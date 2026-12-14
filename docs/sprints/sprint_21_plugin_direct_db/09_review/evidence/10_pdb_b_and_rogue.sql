-- REV-S21-001: tenant B and unmapped-role fail-closed checks.
\set ON_ERROR_STOP off

-- Tenant B pdb role: only B rows.
SELECT session_user, current_user, public.op_plugin_tenant() AS tenant;
SELECT count(*) AS core_read_rows FROM core_read.user_scope_v;
SELECT count(*) AS tenant_a_rows FROM core_read.user_scope_v
WHERE user_id = 'a0000000-0000-4000-8000-000000000001';
SELECT count(*) AS own_schema_rows FROM tenant_b2b2b2b_employee.plg_employee_profiles;

BEGIN;
SELECT set_config('app.current_tenant_id', 'a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1', true) AS spoof_guc;
SELECT count(*) AS spoofed_core_read_rows FROM core_read.user_scope_v;
SELECT count(*) AS spoofed_tenant_a_rows FROM core_read.user_scope_v
WHERE user_id = 'a0000000-0000-4000-8000-000000000001';
COMMIT;

-- Cross-tenant and cross-plugin denials.
SELECT count(*) FROM tenant_a1a1a1a_employee.plg_employee_profiles;
SELECT count(*) FROM tenant_a1a1a1a_employee.api_employee_identity_v;
SELECT count(*) FROM tenant_a1a1a1a_attendance.plg_attendance_records;
