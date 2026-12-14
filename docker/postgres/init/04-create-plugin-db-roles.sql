-- =====================================================================
-- Sprint 21 / Package A — DBA prerequisite for plugin direct DB access.
-- Source design: DES-DB-S21-001 0.7 §5.1 (D02 bootstrap), ADR-S21-002 0.7.
--
-- This script must run as a PostgreSQL superuser (or a role with CREATEROLE
-- and ALTER DATABASE) BEFORE Flyway V11.0.0. It is idempotent and runs on
-- first volume initialization; production deployments use the same content
-- in the DBA runbook.
--
-- Security rules:
--   * no password is stored here; ops sets openerp_provisioner's password
--     from the secret manager and rotates it outside this repository;
--   * openerp_meta / openerp_migrator / openerp_control / openerp_verifier
--     stay NOLOGIN; openerp_provisioner is the only migration login identity;
--   * GUC log_* settings are SUSET and therefore set by this DBA bootstrap,
--     never by openerp_control (M-02);
--   * PUBLIC loses CREATE and CONNECT on the local databases; every login
--     role that needs a database receives an explicit CONNECT grant.
-- =====================================================================

-- ---------------------------------------------------------------------
-- 1. Fixed control-plane roles and attributes
-- ---------------------------------------------------------------------
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'openerp_meta') THEN
        CREATE ROLE openerp_meta NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
    ELSE
        ALTER ROLE openerp_meta NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
    END IF;

    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'openerp_migrator') THEN
        CREATE ROLE openerp_migrator NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
    ELSE
        ALTER ROLE openerp_migrator NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
    END IF;

    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'openerp_control') THEN
        CREATE ROLE openerp_control NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB CREATEROLE;
    ELSE
        ALTER ROLE openerp_control NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB CREATEROLE;
    END IF;

    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'openerp_provisioner') THEN
        CREATE ROLE openerp_provisioner LOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE
            CONNECTION LIMIT 4;
    ELSE
        ALTER ROLE openerp_provisioner LOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE
            CONNECTION LIMIT 4;
    END IF;

    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'openerp_verifier') THEN
        CREATE ROLE openerp_verifier NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
    ELSE
        ALTER ROLE openerp_verifier NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
    END IF;
END
$$;

-- Existing deployments may still have BYPASSRLS on the meta/platform roles
-- (review D01/D05 remediation).
ALTER ROLE openerp_meta NOBYPASSRLS;
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'openerp_platform') THEN
        ALTER ROLE openerp_platform NOBYPASSRLS;
    END IF;
END
$$;

-- ---------------------------------------------------------------------
-- 2. Memberships (PostgreSQL 16: INHERIT FALSE, SET TRUE)
-- ---------------------------------------------------------------------
GRANT pg_signal_backend TO openerp_control;

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'openerp_app') THEN
        GRANT openerp_control TO openerp_app WITH INHERIT FALSE, SET TRUE;
        GRANT openerp_verifier TO openerp_app WITH INHERIT FALSE, SET TRUE;
    END IF;
END
$$;

GRANT openerp_migrator TO openerp_provisioner WITH INHERIT FALSE, SET TRUE;

-- Provisioning contract views run through the migrator -> meta chain.
GRANT openerp_meta TO openerp_migrator WITH INHERIT FALSE, SET TRUE;

-- ---------------------------------------------------------------------
-- 3. Provisioner session defaults (SUSET / S-15)
-- ---------------------------------------------------------------------
ALTER ROLE openerp_provisioner SET log_statement = 'ddl';
ALTER ROLE openerp_provisioner SET log_parameter_max_length = 0;
ALTER ROLE openerp_provisioner SET log_min_duration_statement = -1;
ALTER ROLE openerp_provisioner SET statement_timeout = 0;
ALTER ROLE openerp_provisioner SET search_path = pg_catalog;
ALTER ROLE openerp_provisioner SET application_name = 'openerp-provisioner';

-- ---------------------------------------------------------------------
-- 4. Database-level least privilege (M-06 pre-provision)
--    PUBLIC must not create schemas or connect; every login role used by the
--    deployment receives an explicit CONNECT. openerp_provisioner is the
--    migration identity and therefore needs CONNECT on target databases.
-- ---------------------------------------------------------------------
DO $$
DECLARE
    v_db text;
    v_role text;
BEGIN
    FOREACH v_db IN ARRAY ARRAY[
        'openerp_dev',
        'openerp_test',
        'openerp_read',
        'openerp_tenant_dedicated'
    ]
    LOOP
        IF EXISTS (SELECT 1 FROM pg_database WHERE datname = v_db) THEN
            EXECUTE format('REVOKE CREATE, CONNECT ON DATABASE %I FROM PUBLIC', v_db);
            FOREACH v_role IN ARRAY ARRAY[
                'openerp',
                'openerp_app',
                'openerp_job',
                'openerp_platform',
                'openerp_provisioner',
                'openerp_repl',
                'pgbouncer_auth'
            ]
            LOOP
                IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = v_role) THEN
                    EXECUTE format('GRANT CONNECT ON DATABASE %I TO %I', v_db, v_role);
                END IF;
            END LOOP;
        END IF;
    END LOOP;
END
$$;

COMMENT ON ROLE openerp_provisioner IS
    'Sprint 21 migration/provisioning login; password managed by ops secret manager';
COMMENT ON ROLE openerp_control IS
    'Sprint 21 NOLOGIN role-control role (CREATEROLE, pg_signal_backend) used via SET LOCAL ROLE';
COMMENT ON ROLE openerp_meta IS
    'Sprint 21 owner of core_meta/core_read and SECURITY DEFINER functions; NOLOGIN';
COMMENT ON ROLE openerp_migrator IS
    'Sprint 21 NOLOGIN migration role reached from openerp_provisioner via SET ROLE';
COMMENT ON ROLE openerp_verifier IS
    'Sprint 21 NOLOGIN backup-proof verifier; writes VERIFIER_ROLE_USED audit directly';
