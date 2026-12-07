-- Sprint 19 / G2: separate read database used by the automated routing test.
-- Kept separate from openerp_test so a read can be asserted to come from a
-- different database, not from a mock or a second connection to the primary.
SELECT 'CREATE DATABASE openerp_read OWNER openerp'
WHERE NOT EXISTS (SELECT 1 FROM pg_database WHERE datname = 'openerp_read')\gexec

-- Sprint 19 / G2.4: sample dedicated database for the DEDICATED tier resolver
-- and connectivity smoke test. Real tenant provisioning is a runbook.
SELECT 'CREATE DATABASE openerp_tenant_dedicated OWNER openerp'
WHERE NOT EXISTS (SELECT 1 FROM pg_database WHERE datname = 'openerp_tenant_dedicated')\gexec
