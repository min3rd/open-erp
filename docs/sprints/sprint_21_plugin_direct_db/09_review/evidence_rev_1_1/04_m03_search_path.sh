#!/usr/bin/env bash
# M-03: role default search_path is a list, not a quoted single schema.
# Applies to pdb_*, pbk_*, prs_*; quoted form is reproduced as a contrast defect.
set -u
run() { echo "--- $1 ---"; shift; docker exec openerp-postgres-primary psql -U "$1" -d s21_review_r2 -v ON_ERROR_STOP=0 -Atc "$2" 2>&1; echo "exit=$?"; }

echo '=== M-03a: pdb_* (employee) ==='
run 'search_path / current_schemas / public absent' s21r2_pdb_a_emp_g1 "SELECT current_setting('search_path'), current_schemas(true), ('public' = ANY(current_schemas(true))) AS public_in_path;"
run 'unqualified SELECT' s21r2_pdb_a_emp_g1 "SELECT count(*) FROM plg_employee_profiles;"
run 'unqualified INSERT' s21r2_pdb_a_emp_g1 "INSERT INTO plg_employee_profiles (tenant_id,id,employee_code,full_name,status,employee_type) VALUES ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','a0000000-0000-4000-8000-000000000103','A-003','Unqualified Insert','ACTIVE','FULL_TIME');"
run 'unqualified SELECT after insert' s21r2_pdb_a_emp_g1 "SELECT count(*) FROM plg_employee_profiles;"

echo '=== M-03b: pdb_* (attendance) ==='
run 'search_path / current_schemas / public absent' s21r2_pdb_a_att_g1 "SELECT current_setting('search_path'), current_schemas(true), ('public' = ANY(current_schemas(true))) AS public_in_path;"
run 'unqualified SELECT' s21r2_pdb_a_att_g1 "SELECT count(*) FROM plg_attendance_records;"
run 'unqualified INSERT' s21r2_pdb_a_att_g1 "INSERT INTO plg_attendance_records (tenant_id,id,employee_id,check_in) VALUES ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','a0000000-0000-4000-8000-000000000202','a0000000-0000-4000-8000-000000000101',now());"

echo '=== M-03c: pbk_* (backup, SELECT only) ==='
run 'search_path / current_schemas / public absent' s21r2_pbk_a_emp_r1 "SELECT current_setting('search_path'), current_schemas(true), ('public' = ANY(current_schemas(true))) AS public_in_path;"
run 'unqualified SELECT (expected OK)' s21r2_pbk_a_emp_r1 "SELECT count(*) FROM plg_employee_profiles;"
run 'unqualified INSERT (expected permission denied)' s21r2_pbk_a_emp_r1 "INSERT INTO plg_employee_profiles (tenant_id,id,employee_code,full_name,status,employee_type) VALUES ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','a0000000-0000-4000-8000-000000000104','A-004','Backup Must Not Insert','ACTIVE','FULL_TIME');"
run 'DDL in target schema (expected permission denied)' s21r2_pbk_a_emp_r1 "CREATE TABLE plg_pbk_m03 (id int);"

echo '=== M-03d: prs_* (restore, DDL only in target schema) ==='
run 'search_path / current_schemas / public absent' s21r2_prs_a_emp_r1 "SELECT current_setting('search_path'), current_schemas(true), ('public' = ANY(current_schemas(true))) AS public_in_path;"
run 'unqualified CREATE TABLE in target schema (expected OK)' s21r2_prs_a_emp_r1 "CREATE TABLE prs_m03_probe (id int);"
run 'unqualified DROP TABLE in target schema (expected OK)' s21r2_prs_a_emp_r1 "DROP TABLE prs_m03_probe;"
run 'CREATE TABLE in other schema (expected permission denied)' s21r2_prs_a_emp_r1 "CREATE TABLE tenant_a1a1a1a_attendance.prs_m03_wrong (id int);"
run 'SET ROLE openerp_migrator from prs_* (expected permission denied)' s21r2_prs_a_emp_r1 "SET ROLE s21r2_migrator;"

echo '=== M-03e: quoted search_path contrast (defect reproduction, not the design value) ==='
run 'quoted value / current_schemas / unqualified SELECT (expected relation does not exist)' s21r2_sp_quoted "SELECT current_setting('search_path'), current_schemas(true); SELECT count(*) FROM plg_employee_profiles;"

echo '=== M-03f: role default values from pg_db_role_setting ==='
docker exec openerp-postgres-primary psql -U openerp -d s21_review_r2 -Atc "SELECT r.rolname, s.setconfig FROM pg_db_role_setting s JOIN pg_roles r ON r.oid=s.setrole WHERE r.rolname IN ('s21r2_pdb_a_emp_g1','s21r2_pdb_a_att_g1','s21r2_pdb_a_emp_g2','s21r2_pdb_b_emp_g1','s21r2_pbk_a_emp_r1','s21r2_prs_a_emp_r1') ORDER BY r.rolname;"
