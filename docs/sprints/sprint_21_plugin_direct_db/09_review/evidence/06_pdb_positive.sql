-- REV-S21-001: positive runtime checks as the real pdb_* login (session_user).
\set ON_ERROR_STOP on
SELECT session_user, current_user, public.op_plugin_tenant() AS tenant;
SHOW search_path;
SHOW statement_timeout;
SHOW log_statement;

SELECT count(*) AS core_read_rows FROM core_read.user_scope_v;
SELECT count(*) AS manager_edges FROM core_read.user_manager_edge_v;
SELECT count(*) AS dept_closure_rows FROM core_read.department_closure_v;

-- Tenant A rows only; the mislabeled tenant B row in schema A is filtered by the view.
SELECT count(*) AS own_schema_rows FROM tenant_a1a1a1a_employee.plg_employee_profiles;

-- GUC spoof attempt to tenant B must not change core_read.
BEGIN;
SELECT set_config('app.current_tenant_id', 'b2b2b2b2-2222-4222-8222-b2b2b2b2b2b2', true) AS spoof_guc;
SELECT count(*) AS spoofed_core_read_rows FROM core_read.user_scope_v;
SELECT count(*) AS spoofed_tenant_b_rows
FROM core_read.user_scope_v
WHERE user_id = 'b0000000-0000-4000-8000-000000000001';
COMMIT;

-- Own-schema DML (allowed).
INSERT INTO tenant_a1a1a1a_employee.plg_employee_profiles
    (tenant_id, id, employee_code, full_name, status, employee_type)
VALUES
    ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','a0000000-0000-4000-8000-000000000103',
     'A-003','Runtime Insert','ACTIVE','FULL_TIME');
UPDATE tenant_a1a1a1a_employee.plg_employee_profiles
SET full_name = 'Runtime Updated'
WHERE id = 'a0000000-0000-4000-8000-000000000103';
DELETE FROM tenant_a1a1a1a_employee.plg_employee_profiles
WHERE id = 'a0000000-0000-4000-8000-000000000103';

SELECT has_schema_privilege(current_user, 'tenant_a1a1a1a_employee', 'CREATE') AS own_schema_create,
       has_database_privilege(current_database(), 'CREATE') AS db_create,
       has_schema_privilege(current_user, 'public', 'CREATE') AS public_create,
       has_database_privilege(current_database(), 'TEMP') AS db_temp;
SELECT rolsuper, rolbypassrls, rolcreatedb, rolcreaterole
FROM pg_roles WHERE rolname = current_user;
