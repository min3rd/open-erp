-- REV-S21-001: valid replacement for the invalid 'ddl,mod' value in DES-DB 5.3/14.
-- log_statement accepts only none|ddl|mod|all.
\set ON_ERROR_STOP on
ALTER ROLE pdb_a1a1a1a_e1e2e3e4_g00000001 SET log_statement = 'ddl';
ALTER ROLE pdb_a1a1a1a_e1e2e3e4_g00000001 SET log_parameter_max_length = 0;
ALTER ROLE pdb_a1a1a1a_e1e2e3e4_g00000001 SET log_min_duration_statement = -1;
ALTER ROLE pdb_a1a1a1a_a1a1a1a_g00000001 SET log_statement = 'ddl';
ALTER ROLE pdb_a1a1a1a_a1a1a1a_g00000001 SET log_parameter_max_length = 0;
ALTER ROLE pdb_a1a1a1a_a1a1a1a_g00000001 SET log_min_duration_statement = -1;
ALTER ROLE pdb_b2b2b2b_e1e2e3e4_g00000001 SET log_statement = 'ddl';
ALTER ROLE pdb_b2b2b2b_e1e2e3e4_g00000001 SET log_parameter_max_length = 0;
ALTER ROLE pdb_b2b2b2b_e1e2e3e4_g00000001 SET log_min_duration_statement = -1;
