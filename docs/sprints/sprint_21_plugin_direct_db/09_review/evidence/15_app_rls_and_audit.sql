-- REV-S21-001: core_meta RLS and audit-write checks as s21r_app.
\set ON_ERROR_STOP off

-- Tenant A context.
BEGIN;
SELECT set_config('app.current_tenant_id', 'a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1', true);
SELECT tenant_id, count(*) FROM core_meta.plugin_db_role_binding GROUP BY tenant_id ORDER BY 1;
COMMIT;

-- Tenant B context.
BEGIN;
SELECT set_config('app.current_tenant_id', 'b2b2b2b2-2222-4222-8222-b2b2b2b2b2b2', true);
SELECT tenant_id, count(*) FROM core_meta.plugin_db_role_binding GROUP BY tenant_id ORDER BY 1;
COMMIT;

-- No tenant context: fail-closed.
BEGIN;
SELECT count(*) AS no_tenant_bindings FROM core_meta.plugin_db_role_binding;
COMMIT;

-- Audit insert as designed (table grant only; bigserial sequence not granted).
BEGIN;
SELECT set_config('app.current_tenant_id', 'a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1', true);
INSERT INTO core_meta.plugin_db_audit (tenant_id, plugin_key, action, actor)
VALUES ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1', 'attendance', 'ISSUE', 's21r_app');
ROLLBACK;

-- Append-only: update/delete must be denied by table grants.
UPDATE core_meta.plugin_db_audit SET action = 'REVOKE' WHERE false;
DELETE FROM core_meta.plugin_db_audit WHERE false;

-- Credential RLS: insert tenant A allowed, insert tenant B under A context denied.
BEGIN;
SELECT set_config('app.current_tenant_id', 'a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1', true);
INSERT INTO core_meta.plugin_db_credential
 (tenant_id, plugin_key, role_name, schema_name, generation, status, secret_ref, secret_fingerprint, expires_at, created_by)
VALUES ('a1a1a1a1-1111-4111-8111-a1a1a1a1a1a1','attendance','pdb_a1a1a1a_a1a1a1a_g00000099',
        'tenant_a1a1a1a_attendance',99,'ACTIVE','vault:s21-review/placeholder','fp', now()+interval '1 hour','s21r_app');
INSERT INTO core_meta.plugin_db_credential
 (tenant_id, plugin_key, role_name, schema_name, generation, status, secret_ref, secret_fingerprint, expires_at, created_by)
VALUES ('b2b2b2b2-2222-4222-8222-b2b2b2b2b2b2','attendance','pdb_b2b2b2b_a1a1a1a_g00000099',
        'tenant_b2b2b2b_attendance',99,'ACTIVE','vault:s21-review/placeholder','fp', now()+interval '1 hour','s21r_app');
ROLLBACK;

-- Cleanup the probe credential is not needed because the transaction rolled back.
