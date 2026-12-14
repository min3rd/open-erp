-- =====================================================================
-- Sprint 21 / TASK-628 (AC-S21-02, S-11, S-39) — PgBouncer auth_query
-- bootstrap for dynamic per-tenant plugin roles (pdb_*, pbk_*, prs_*).
-- Source design: DES-DB-S21-001 0.12 §5.3 & §13.1 (S-11), REV-S21-001 1.6 S-39.
--
-- Idempotent superuser bootstrap:
--   1. Creates least-privilege LOGIN role `pgbouncer_auth` (dev-only password;
--      production manages password via secret manager / DBA runbook).
--   2. Creates SECURITY DEFINER function `pg_catalog.op_pgbouncer_lookup(text)`
--      returning `(usename, passwd)` from `pg_catalog.pg_authid` ONLY for
--      active, non-expired, allowlisted login roles (`pdb_*`, `pbk_*`, `prs_*`,
--      `openerp*`), excluding `pgbouncer_auth` and `openerp_repl`.
--   3. Revokes EXECUTE from PUBLIC and grants EXECUTE ONLY to `pgbouncer_auth`.
--   4. Grants CONNECT on local databases to `pgbouncer_auth`.
-- =====================================================================

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'pgbouncer_auth') THEN
        CREATE ROLE pgbouncer_auth
            LOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE
            CONNECTION LIMIT 20
            PASSWORD 'openerp_pgbouncer_auth_password';
    ELSE
        ALTER ROLE pgbouncer_auth
            LOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE
            CONNECTION LIMIT 20
            PASSWORD 'openerp_pgbouncer_auth_password';
    END IF;
END
$$;

CREATE OR REPLACE FUNCTION pg_catalog.op_pgbouncer_lookup(p_user text)
RETURNS TABLE(usename name, passwd text)
LANGUAGE sql
SECURITY DEFINER
SET search_path = pg_catalog
AS $$
    SELECT a.rolname AS usename,
           a.rolpassword AS passwd
      FROM pg_catalog.pg_authid a
     WHERE a.rolname = p_user
       AND a.rolcanlogin = true
       AND a.rolpassword IS NOT NULL
       AND (a.rolvaliduntil IS NULL OR a.rolvaliduntil > now())
       AND a.rolname <> 'pgbouncer_auth'
       AND a.rolname <> 'openerp_repl'
       AND (
           a.rolname ~ '^pdb_[a-f0-9]{8}_[a-f0-9]{8}_g[0-9]{8}$'
           OR a.rolname ~ '^(pbk|prs)_[a-f0-9]{8}_[a-f0-9]{8}_[a-z0-9]{8}$'
           OR a.rolname IN (
               'openerp',
               'openerp_app',
               'openerp_job',
               'openerp_platform',
               'openerp_provisioner'
           )
       );
$$;

REVOKE ALL ON FUNCTION pg_catalog.op_pgbouncer_lookup(text) FROM PUBLIC;
GRANT EXECUTE ON FUNCTION pg_catalog.op_pgbouncer_lookup(text) TO pgbouncer_auth;

DO $$
DECLARE
    v_db text;
BEGIN
    FOREACH v_db IN ARRAY ARRAY[
        'openerp_dev',
        'openerp_test',
        'openerp_read',
        'openerp_tenant_dedicated'
    ]
    LOOP
        IF EXISTS (SELECT 1 FROM pg_database WHERE datname = v_db) THEN
            EXECUTE format('GRANT CONNECT ON DATABASE %I TO pgbouncer_auth', v_db);
        END IF;
    END LOOP;
END
$$;

COMMENT ON ROLE pgbouncer_auth IS
    'Sprint 21 PgBouncer auth_query least-privilege lookup role (dev password; secret-managed in prod)';
COMMENT ON FUNCTION pg_catalog.op_pgbouncer_lookup(text) IS
    'Sprint 21 PgBouncer auth_query SECURITY DEFINER lookup for dynamic pdb_*/pbk_*/prs_* and core roles';
