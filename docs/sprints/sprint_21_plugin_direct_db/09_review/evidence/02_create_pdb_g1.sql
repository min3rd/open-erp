-- REV-S21-001: create generation-1 direct roles as s21r_app using
-- SET LOCAL ROLE s21r_control (DES-DB 5.3 / ADR-S21-002 2.4.1).
-- Connect as s21r_app (LOGIN, local trust) so session_user = s21r_app.
\set ON_ERROR_STOP on
BEGIN;
SET LOCAL ROLE s21r_control;

CREATE ROLE pdb_a1a1a1a_e1e2e3e4_g00000001
    LOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE
    INHERIT CONNECTION LIMIT 5 VALID UNTIL '2030-01-01 00:00:00+00';
GRANT tenant_a1a1a1a_employee_app TO pdb_a1a1a1a_e1e2e3e4_g00000001;
GRANT tenant_a1a1a1a_reader TO pdb_a1a1a1a_e1e2e3e4_g00000001;
ALTER ROLE pdb_a1a1a1a_e1e2e3e4_g00000001
    SET search_path = 'tenant_a1a1a1a_employee, pg_catalog';
ALTER ROLE pdb_a1a1a1a_e1e2e3e4_g00000001 SET statement_timeout = '3000ms';
ALTER ROLE pdb_a1a1a1a_e1e2e3e4_g00000001 SET lock_timeout = '2000ms';
ALTER ROLE pdb_a1a1a1a_e1e2e3e4_g00000001 SET idle_in_transaction_session_timeout = '10000ms';
ALTER ROLE pdb_a1a1a1a_e1e2e3e4_g00000001 SET log_statement = 'ddl,mod';
ALTER ROLE pdb_a1a1a1a_e1e2e3e4_g00000001 SET log_parameter_max_length = 0;
ALTER ROLE pdb_a1a1a1a_e1e2e3e4_g00000001 SET log_min_duration_statement = -1;

CREATE ROLE pdb_a1a1a1a_a1a1a1a_g00000001
    LOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE
    INHERIT CONNECTION LIMIT 5 VALID UNTIL '2030-01-01 00:00:00+00';
GRANT tenant_a1a1a1a_attendance_app TO pdb_a1a1a1a_a1a1a1a_g00000001;
GRANT tenant_a1a1a1a_reader TO pdb_a1a1a1a_a1a1a1a_g00000001;
ALTER ROLE pdb_a1a1a1a_a1a1a1a_g00000001
    SET search_path = 'tenant_a1a1a1a_attendance, pg_catalog';
ALTER ROLE pdb_a1a1a1a_a1a1a1a_g00000001 SET statement_timeout = '3000ms';

CREATE ROLE pdb_b2b2b2b_e1e2e3e4_g00000001
    LOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE
    INHERIT CONNECTION LIMIT 5 VALID UNTIL '2030-01-01 00:00:00+00';
GRANT tenant_b2b2b2b_employee_app TO pdb_b2b2b2b_e1e2e3e4_g00000001;
GRANT tenant_b2b2b2b_reader TO pdb_b2b2b2b_e1e2e3e4_g00000001;
ALTER ROLE pdb_b2b2b2b_e1e2e3e4_g00000001
    SET search_path = 'tenant_b2b2b2b_employee, pg_catalog';
ALTER ROLE pdb_b2b2b2b_e1e2e3e4_g00000001 SET statement_timeout = '3000ms';

RESET ROLE;
COMMIT;
