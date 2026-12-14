-- REV-S21-001: attendance consumer reads the employee contract view, not base tables.
\set ON_ERROR_STOP on
SELECT session_user, current_user, public.op_plugin_tenant() AS tenant;
SHOW search_path;
SELECT count(*) AS contract_rows FROM tenant_a1a1a1a_employee.api_employee_identity_v;
SELECT count(*) AS contract_tenant_b_rows
FROM tenant_a1a1a1a_employee.api_employee_identity_v
WHERE employee_id = 'b0000000-0000-4000-8000-000000000101';
SELECT count(*) AS own_attendance_rows FROM tenant_a1a1a1a_attendance.plg_attendance_records;
