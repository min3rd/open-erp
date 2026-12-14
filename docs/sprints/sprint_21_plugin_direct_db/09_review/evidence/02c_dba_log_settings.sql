-- REV-S21-001: the SUSET role settings from DES-DB 5.3 require a superuser/DBA
-- step; openerp_control cannot execute them (see 02_failure).
\set ON_ERROR_STOP on
ALTER ROLE pdb_a1a1a1a_e1e2e3e4_g00000001 SET log_statement = 'ddl,mod';
ALTER ROLE pdb_a1a1a1a_e1e2e3e4_g00000001 SET log_parameter_max_length = 0;
ALTER ROLE pdb_a1a1a1a_e1e2e3e4_g00000001 SET log_min_duration_statement = -1;
ALTER ROLE pdb_a1a1a1a_a1a1a1a_g00000001 SET log_statement = 'ddl,mod';
ALTER ROLE pdb_a1a1a1a_a1a1a1a_g00000001 SET log_parameter_max_length = 0;
ALTER ROLE pdb_a1a1a1a_a1a1a1a_g00000001 SET log_min_duration_statement = -1;
ALTER ROLE pdb_b2b2b2b_e1e2e3e4_g00000001 SET log_statement = 'ddl,mod';
ALTER ROLE pdb_b2b2b2b_e1e2e3e4_g00000001 SET log_parameter_max_length = 0;
ALTER ROLE pdb_b2b2b2b_e1e2e3e4_g00000001 SET log_min_duration_statement = -1;
