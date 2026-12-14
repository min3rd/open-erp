-- REV-S21-001: full DES-DB 7.5 provisioning for employee.api_employee_identity_v
-- -> attendance, executed as s21r_migrator (the design's openerp_migrator owner).
\set ON_ERROR_STOP on
SET SESSION AUTHORIZATION s21r_migrator;
BEGIN;
SELECT pg_advisory_xact_lock(hashtext('plugin_contract_view:tenant_a1a1a1a_employee'));

-- 0) Preflight fail-closed (all allowlist columns, not only the 3 examples).
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'tenant_a1a1a1a_attendance_app') THEN
        RAISE EXCEPTION 'PLUGIN_DB_CONTRACT_PREFLIGHT_FAILED: consumer role missing';
    END IF;
    IF NOT has_schema_privilege('s21r_meta', 'tenant_a1a1a1a_employee', 'USAGE') THEN
        RAISE EXCEPTION 'PLUGIN_DB_CONTRACT_PREFLIGHT_FAILED: meta schema usage missing';
    END IF;
    IF NOT has_column_privilege('s21r_meta', 'tenant_a1a1a1a_employee.plg_employee_profiles', 'tenant_id', 'SELECT')
       OR NOT has_column_privilege('s21r_meta', 'tenant_a1a1a1a_employee.plg_employee_profiles', 'id', 'SELECT')
       OR NOT has_column_privilege('s21r_meta', 'tenant_a1a1a1a_employee.plg_employee_profiles', 'employee_code', 'SELECT')
       OR NOT has_column_privilege('s21r_meta', 'tenant_a1a1a1a_employee.plg_employee_profiles', 'full_name', 'SELECT')
       OR NOT has_column_privilege('s21r_meta', 'tenant_a1a1a1a_employee.plg_employee_profiles', 'user_id', 'SELECT')
       OR NOT has_column_privilege('s21r_meta', 'tenant_a1a1a1a_employee.plg_employee_profiles', 'status', 'SELECT')
       OR NOT has_column_privilege('s21r_meta', 'tenant_a1a1a1a_employee.plg_employee_profiles', 'employee_type', 'SELECT')
       OR NOT has_column_privilege('s21r_meta', 'tenant_a1a1a1a_employee.plg_employee_profiles', 'exit_date', 'SELECT')
       OR NOT has_column_privilege('s21r_meta', 'tenant_a1a1a1a_employee.plg_employee_profiles', 'updated_at', 'SELECT') THEN
        RAISE EXCEPTION 'PLUGIN_DB_CONTRACT_PREFLIGHT_FAILED: source column grant missing';
    END IF;
    IF NOT EXISTS (
        SELECT 1
        FROM pg_auth_members m
        JOIN pg_roles granted ON granted.oid = m.roleid
        JOIN pg_roles member ON member.oid = m.member
        WHERE granted.rolname = 's21r_meta'
          AND member.rolname = 's21r_migrator'
          AND m.set_option
    ) THEN
        RAISE EXCEPTION 'PLUGIN_DB_CONTRACT_PREFLIGHT_FAILED: migrator cannot SET ROLE meta';
    END IF;
END $$;

-- 1) Owner-view privileges: permanent USAGE, temporary CREATE, column SELECT.
GRANT USAGE ON SCHEMA tenant_a1a1a1a_employee TO s21r_meta;
GRANT CREATE ON SCHEMA tenant_a1a1a1a_employee TO s21r_meta;
GRANT SELECT (tenant_id, id, employee_code, full_name, user_id, status,
              employee_type, exit_date, updated_at)
    ON tenant_a1a1a1a_employee.plg_employee_profiles TO s21r_meta;

-- 2) Create the view as its owner.
SET LOCAL ROLE s21r_meta;
CREATE OR REPLACE VIEW tenant_a1a1a1a_employee.api_employee_identity_v
WITH (security_barrier = true)
AS
SELECT p.id AS employee_id,
       p.employee_code,
       p.full_name,
       p.user_id,
       p.status,
       p.employee_type,
       p.exit_date,
       p.updated_at
FROM tenant_a1a1a1a_employee.plg_employee_profiles p
WHERE p.tenant_id = public.op_plugin_tenant();
RESET ROLE;

-- 3) Revoke the temporary CREATE immediately.
REVOKE CREATE ON SCHEMA tenant_a1a1a1a_employee FROM s21r_meta;

-- 4) Grant the contract view to the stable consumer role (not a generation).
GRANT USAGE ON SCHEMA tenant_a1a1a1a_employee TO tenant_a1a1a1a_attendance_app;
SET LOCAL ROLE s21r_meta;
GRANT SELECT ON tenant_a1a1a1a_employee.api_employee_identity_v
    TO tenant_a1a1a1a_attendance_app;
RESET ROLE;

-- 5) Audit contract grant.
INSERT INTO core_meta.plugin_cross_plugin_grant
    (tenant_id, consumer_plugin, producer_plugin, contract_name, contract_version,
     view_name, columns, status, granted_by)
VALUES
    ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1', 'attendance', 'employee', 'employee.identity', '1.0',
     'api_employee_identity_v',
     '["employee_id","employee_code","full_name","user_id","status","employee_type","exit_date","updated_at"]'::jsonb,
     'ACTIVE', current_user)
ON CONFLICT (tenant_id, consumer_plugin, producer_plugin, contract_name, contract_version)
DO UPDATE SET status = 'ACTIVE', revoked_at = NULL, granted_at = now(), granted_by = current_user;

COMMIT;
RESET SESSION AUTHORIZATION;
