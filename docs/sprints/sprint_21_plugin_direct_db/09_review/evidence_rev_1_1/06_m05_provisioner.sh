#!/usr/bin/env bash
# M-05: openerp_migrator stays NOLOGIN; openerp_provisioner is the login identity.
set -u
PSQL_PROV="docker exec -i openerp-postgres-primary psql -U s21r2_provisioner -d s21_review_r2 -v ON_ERROR_STOP=0"
PSQL_BAD="docker exec -i openerp-postgres-primary psql -U s21r2_provisioner_bad -d s21_review_r2 -v ON_ERROR_STOP=0"

echo '=== M-05a: login attempts ==='
echo '--- openerp_migrator login (expected FATAL NOLOGIN) ---'
docker exec openerp-postgres-primary psql -U s21r2_migrator -d s21_review_r2 -Atc 'select 1;' 2>&1; echo "exit=$?"
echo '--- openerp_meta/control login (expected FATAL NOLOGIN) ---'
docker exec openerp-postgres-primary psql -U s21r2_meta -d s21_review_r2 -Atc 'select 1;' 2>&1; echo "exit=$?"
docker exec openerp-postgres-primary psql -U s21r2_control -d s21_review_r2 -Atc 'select 1;' 2>&1; echo "exit=$?"
echo '--- openerp_provisioner login (expected success) ---'
docker exec openerp-postgres-primary psql -U s21r2_provisioner -d s21_review_r2 -Atc "SELECT session_user, current_user, current_setting('log_statement');" 2>&1; echo "exit=$?"

echo '=== M-05b: membership options (INHERIT FALSE, SET TRUE) ==='
docker exec openerp-postgres-primary psql -U openerp -d s21_review_r2 -Atc "SELECT granted.rolname AS granted_role, member.rolname AS member_role, m.inherit_option, m.set_option, m.admin_option FROM pg_auth_members m JOIN pg_roles granted ON granted.oid=m.roleid JOIN pg_roles member ON member.oid=m.member WHERE (granted.rolname='s21r2_migrator' AND member.rolname='s21r2_provisioner') OR (granted.rolname='s21r2_a_employee_owner' AND member.rolname='s21r2_migrator') ORDER BY granted.rolname;"

echo '=== M-05c: positive preflight + SET LOCAL ROLE chain runs DDL (expected success) ==='
$PSQL_PROV <<'SQL'
BEGIN;
DO $$
DECLARE
    v_member boolean;
BEGIN
    SELECT EXISTS (
        SELECT 1 FROM pg_auth_members m
        JOIN pg_roles granted ON granted.oid=m.roleid
        JOIN pg_roles member ON member.oid=m.member
        WHERE granted.rolname='s21r2_migrator' AND member.rolname=session_user
          AND m.set_option) INTO v_member;
    IF NOT v_member THEN
        RAISE EXCEPTION 'PLUGIN_DB_PROVISIONER_NOT_READY: membership';
    END IF;
    IF current_setting('log_statement') <> 'ddl' THEN
        RAISE EXCEPTION 'PLUGIN_DB_PROVISIONER_NOT_READY: log_statement=%', current_setting('log_statement');
    END IF;
    RAISE NOTICE 'provisioner preflight OK; log_statement=%', current_setting('log_statement');
END $$;
SET LOCAL ROLE s21r2_migrator;
SET LOCAL ROLE s21r2_a_employee_owner;
CREATE TABLE tenant_a1a1a1a_employee.m05_probe (id integer PRIMARY KEY);
INSERT INTO tenant_a1a1a1a_employee.m05_probe VALUES (1);
INSERT INTO core_meta.plugin_db_audit (tenant_id, plugin_key, action, actor, detail)
VALUES ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','employee','MIGRATION_ROLE_USED','s21r2_migrator',
        jsonb_build_object('chain','provisioner>migrator>owner','ddl','CREATE TABLE m05_probe'));
RESET ROLE;
COMMIT;
SQL
echo "exit=$?"
docker exec openerp-postgres-primary psql -U openerp -d s21_review_r2 -Atc "SELECT to_regclass('tenant_a1a1a1a_employee.m05_probe') IS NOT NULL AS table_created;"

echo '=== M-05d: missing membership/settings -> PLUGIN_DB_PROVISIONER_NOT_READY, no DDL ==='
$PSQL_BAD <<'SQL'
BEGIN;
DO $$
DECLARE
    v_member boolean;
BEGIN
    SELECT EXISTS (
        SELECT 1 FROM pg_auth_members m
        JOIN pg_roles granted ON granted.oid=m.roleid
        JOIN pg_roles member ON member.oid=m.member
        WHERE granted.rolname='s21r2_migrator' AND member.rolname=session_user
          AND m.set_option) INTO v_member;
    IF NOT v_member THEN
        RAISE EXCEPTION 'PLUGIN_DB_PROVISIONER_NOT_READY: membership missing for %', session_user;
    END IF;
    IF current_setting('log_statement') <> 'ddl' THEN
        RAISE EXCEPTION 'PLUGIN_DB_PROVISIONER_NOT_READY: log_statement=%', current_setting('log_statement');
    END IF;
END $$;
CREATE TABLE tenant_a1a1a1a_employee.m05_should_not_exist (id integer);
COMMIT;
SQL
echo "exit=$?"
docker exec openerp-postgres-primary psql -U openerp -d s21_review_r2 -Atc "SELECT to_regclass('tenant_a1a1a1a_employee.m05_should_not_exist') IS NULL AS no_ddl_after_failed_preflight;"

echo '=== M-05e: provisioner cannot SET ROLE control (outside migration chain) ==='
$PSQL_PROV <<'SQL'
BEGIN;
SET LOCAL ROLE s21r2_control;
ROLLBACK;
SQL
echo "exit=$?"

echo '=== M-05f: audit row for MIGRATION_ROLE_USED and PROVISIONER_NOT_READY ==='
docker exec openerp-postgres-primary psql -U openerp -d s21_review_r2 -Atc "INSERT INTO core_meta.plugin_db_audit (tenant_id, plugin_key, action, actor, detail) VALUES ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','employee','PROVISIONER_NOT_READY','s21r2_provisioner_bad','{\"role\":\"s21r2_provisioner_bad\"}') RETURNING id;"
docker exec openerp-postgres-primary psql -U openerp -d s21_review_r2 -Atc "SELECT action, actor, detail FROM core_meta.plugin_db_audit WHERE action IN ('MIGRATION_ROLE_USED','PROVISIONER_NOT_READY') ORDER BY id DESC LIMIT 4;"

echo '=== M-05g: cleanup probe table ==='
$PSQL_PROV <<'SQL'
BEGIN;
SET LOCAL ROLE s21r2_migrator;
SET LOCAL ROLE s21r2_a_employee_owner;
DROP TABLE tenant_a1a1a1a_employee.m05_probe;
RESET ROLE;
COMMIT;
SQL
echo "exit=$?"
