-- Sprint 19 / G1: dev-only runtime roles. Production roles and credentials are
-- created through the DBA runbook and a secret manager; no production password
-- is stored in the repository.
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'openerp_app') THEN
        CREATE ROLE openerp_app LOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
    END IF;
    -- No runtime role gets BYPASSRLS (CONF-S19-001 1.0 Q4 / IMP-S19-001 C9).
    -- Platform/job cross-tenant access uses an explicit tenant GUC or a
    -- reviewed allowlist table, never a blanket bypass.
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'openerp_job') THEN
        CREATE ROLE openerp_job LOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'openerp_platform') THEN
        CREATE ROLE openerp_platform LOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
    END IF;
END;
$$;

-- Developer convenience: the local superuser may SET LOCAL ROLE openerp_app so
-- HTTP requests are subject to RLS even though migrations run as owner.
GRANT openerp_app TO openerp;
GRANT openerp_job TO openerp;
GRANT openerp_platform TO openerp;
