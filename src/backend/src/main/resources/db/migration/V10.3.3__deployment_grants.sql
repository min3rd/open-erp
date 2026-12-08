-- Sprint 20 / DES-DB-S20-001 §3.5: least-privilege grants for the global
-- deployment/backup tables. No DELETE: rows are audit history.
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'openerp_app') THEN
        GRANT SELECT, INSERT, UPDATE ON
            deployment_settings, support_sessions, backup_runs, upgrade_runs TO openerp_app;
        GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA public TO openerp_app;
    END IF;
END;
$$;
