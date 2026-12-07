-- Sprint 19 / G2.5: streaming replication role for the compose `replica`
-- profile. Dev-only password; production uses secret-managed credentials.
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'openerp_repl') THEN
        CREATE ROLE openerp_repl REPLICATION LOGIN PASSWORD 'openerp_repl_password';
    END IF;
END;
$$;
