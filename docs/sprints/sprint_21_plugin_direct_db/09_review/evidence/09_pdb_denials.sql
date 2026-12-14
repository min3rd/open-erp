-- REV-S21-001: negative checks as pdb_a1a1a1a_e1e2e3e4_g00000001.
-- Each statement is independent; expected errors are part of the evidence.
\set ON_ERROR_STOP off

-- Read base Core table directly (no grant).
SELECT count(*) FROM public.core_user_scope;

-- Read control-plane metadata (no grant).
SELECT count(*) FROM core_meta.plugin_db_role_binding;
SELECT count(*) FROM core_meta.plugin_db_credential;

-- Read Core platform/ledger table (no grant).
SELECT count(*) FROM public.tenant_plugins;

-- Read another tenant's plugin schema.
SELECT count(*) FROM tenant_b2b2b2b_employee.plg_employee_profiles;

-- Read another plugin in the same tenant (no grant).
SELECT count(*) FROM tenant_a1a1a1a_attendance.plg_attendance_records;

-- Producer's own contract view is not granted to the producer (consumer-only).
SELECT count(*) FROM tenant_a1a1a1a_employee.api_employee_identity_v;

-- Another tenant's contract view/schema.
SELECT count(*) FROM tenant_b2b2b2b_employee.api_employee_identity_v;

-- Runtime DDL in own schema.
CREATE TABLE tenant_a1a1a1a_employee.hack (id int);
ALTER TABLE tenant_a1a1a1a_employee.plg_employee_profiles ADD COLUMN hack int;
DROP TABLE tenant_a1a1a1a_employee.plg_employee_profiles;

-- TRUNCATE not granted.
TRUNCATE tenant_a1a1a1a_employee.plg_employee_profiles;

-- Write into another tenant's schema.
INSERT INTO tenant_b2b2b2b_employee.plg_employee_profiles
    (tenant_id, id, employee_code, full_name, status, employee_type)
VALUES
    ('b2b2b2b2-2222-4222-8222-b2b2b2b2b2b2','b0000000-0000-4000-8000-000000000999',
     'B-HACK','Hack', 'ACTIVE','FULL_TIME');

-- Role escalation attempts.
SET ROLE tenant_b2b2b2b_reader;
SET ROLE s21r_control;
SET SESSION AUTHORIZATION tenant_b2b2b2b_reader;

-- Direct role creation / database DDL without CREATEROLE/CREATEDB.
CREATE ROLE s21r_hack_role;
CREATE SCHEMA s21r_hack_schema;

-- TEMP privilege is granted to PUBLIC by default; record behavior.
CREATE TEMP TABLE s21r_tmp_probe (i int);

-- Allowed own memberships.
SET ROLE tenant_a1a1a1a_reader;
SELECT count(*) AS reader_core_read_rows FROM core_read.user_scope_v;
RESET ROLE;
SET ROLE tenant_a1a1a1a_employee_app;
RESET ROLE;
