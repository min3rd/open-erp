-- REV-S21-001: control-plane role boundary as s21r_app.
\set ON_ERROR_STOP off

SELECT session_user, current_user;
SELECT rolcreaterole, rolbypassrls FROM pg_roles WHERE rolname = current_user;

-- Direct CREATEROLE must be denied.
CREATE ROLE s21r_hack_from_app;

-- Control does not inherit plugin DML.
SET ROLE s21r_control;
SELECT count(*) FROM tenant_a1a1a1a_attendance.plg_attendance_records;
RESET ROLE;

-- Control cannot SET ROLE into stable plugin roles (SET FALSE).
SET ROLE s21r_control;
SET ROLE tenant_a1a1a1a_attendance_app;
RESET ROLE;

-- openerp_app cannot SET ROLE openerp_meta or plugin stable roles.
SET ROLE s21r_meta;
RESET ROLE;
SET ROLE tenant_a1a1a1a_employee_app;
RESET ROLE;

-- Create generation 2 attendance role through SET LOCAL ROLE openerp_control.
BEGIN;
SET LOCAL ROLE s21r_control;
CREATE ROLE pdb_a1a1a1a_a1a1a1a_g00000002
    LOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE
    INHERIT CONNECTION LIMIT 5 VALID UNTIL '2030-01-01 00:00:00+00';
GRANT tenant_a1a1a1a_attendance_app TO pdb_a1a1a1a_a1a1a1a_g00000002;
GRANT tenant_a1a1a1a_reader TO pdb_a1a1a1a_a1a1a1a_g00000002;
ALTER ROLE pdb_a1a1a1a_a1a1a1a_g00000002
    SET search_path = tenant_a1a1a1a_attendance, pg_catalog;
ALTER ROLE pdb_a1a1a1a_a1a1a1a_g00000002 SET statement_timeout = '3000ms';
RESET ROLE;
COMMIT;
