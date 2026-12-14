-- REV-S21-001: preflight must fail closed when a source column grant is missing.
\set ON_ERROR_STOP on
-- Setup step (superuser): remove one allowlist column grant.
REVOKE SELECT (full_name) ON tenant_a1a1a1a_employee.plg_employee_profiles FROM s21r_meta;

SET SESSION AUTHORIZATION s21r_migrator;
DO $$
BEGIN
    IF NOT has_schema_privilege('s21r_meta', 'tenant_a1a1a1a_employee', 'USAGE') THEN
        RAISE EXCEPTION 'PLUGIN_DB_CONTRACT_PREFLIGHT_FAILED: meta schema usage missing';
    END IF;
    IF NOT has_column_privilege('s21r_meta', 'tenant_a1a1a1a_employee.plg_employee_profiles', 'tenant_id', 'SELECT')
       OR NOT has_column_privilege('s21r_meta', 'tenant_a1a1a1a_employee.plg_employee_profiles', 'full_name', 'SELECT') THEN
        RAISE EXCEPTION 'PLUGIN_DB_CONTRACT_PREFLIGHT_FAILED: source column grant missing';
    END IF;
END $$;
RESET SESSION AUTHORIZATION;

-- Restore grant (the failing transaction above made no object changes).
GRANT SELECT (full_name) ON tenant_a1a1a1a_employee.plg_employee_profiles TO s21r_meta;
