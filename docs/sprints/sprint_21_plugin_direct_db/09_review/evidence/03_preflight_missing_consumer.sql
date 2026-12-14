-- REV-S21-001: preflight must fail closed when the consumer stable role is missing.
\set ON_ERROR_STOP on
SET SESSION AUTHORIZATION s21r_migrator;
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'tenant_a1a1a1a_missing_app') THEN
        RAISE EXCEPTION 'PLUGIN_DB_CONTRACT_PREFLIGHT_FAILED: consumer role missing';
    END IF;
END $$;
RESET SESSION AUTHORIZATION;
