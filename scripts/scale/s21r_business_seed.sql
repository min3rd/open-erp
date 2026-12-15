-- TASK-648 / AC-S21-20 scale proof round 2: business-path seed.
-- Deterministic ids so the concurrent harness can mint a JWT per tenant and
-- assert that tenant A never reads tenant B rows on any of the N replicas.
-- Runs on the real PostgreSQL primary test database openerp_test_s21rscale.
-- Idempotent: safe to re-run before every harness invocation.

-- Two tenant users (one per S21 write tenant) + two read-only session users.
-- S21-078: the harness POSTs with the writer users and GETs with the reader
-- users, so a write's 2s read-your-writes marker never suppresses the replica
-- route of an unrelated read session (same tenant, different authenticated user).
INSERT INTO users (id, email, status, email_verified_at, created_at, updated_at)
VALUES
  ('00000000-0000-0000-0000-00000000a001', 's21-scale-a@openerp.local', 'ACTIVE', NOW(), NOW(), NOW()),
  ('00000000-0000-0000-0000-00000000b001', 's21-scale-b@openerp.local', 'ACTIVE', NOW(), NOW(), NOW()),
  ('00000000-0000-0000-0000-00000000a002', 's21-scale-a-reader@openerp.local', 'ACTIVE', NOW(), NOW(), NOW()),
  ('00000000-0000-0000-0000-00000000b002', 's21-scale-b-reader@openerp.local', 'ACTIVE', NOW(), NOW(), NOW())
ON CONFLICT (id) DO NOTHING;

-- Tenant membership (role claim = TENANT_OWNER, matches the seeded system role).
INSERT INTO user_tenants (user_id, tenant_id, role, is_default, joined_at)
VALUES
  ('00000000-0000-0000-0000-00000000a001', 'aaaaaaaa-1111-4111-8111-111111111111', 'TENANT_OWNER', TRUE, NOW()),
  ('00000000-0000-0000-0000-00000000b001', 'bbbbbbbb-2222-4222-8222-222222222222', 'TENANT_OWNER', TRUE, NOW()),
  ('00000000-0000-0000-0000-00000000a002', 'aaaaaaaa-1111-4111-8111-111111111111', 'TENANT_OWNER', TRUE, NOW()),
  ('00000000-0000-0000-0000-00000000b002', 'bbbbbbbb-2222-4222-8222-222222222222', 'TENANT_OWNER', TRUE, NOW())
ON CONFLICT DO NOTHING;

-- Link each user to the global TENANT_OWNER system role so buildContext()
-- resolves the core:sample-record:* functional permissions from the DB.
INSERT INTO user_roles (user_id, tenant_id, role_id, assigned_at)
SELECT u.user_id, u.tenant_id, r.id, NOW()
FROM (VALUES
  ('00000000-0000-0000-0000-00000000a001'::uuid, 'aaaaaaaa-1111-4111-8111-111111111111'::uuid),
  ('00000000-0000-0000-0000-00000000b001'::uuid, 'bbbbbbbb-2222-4222-8222-222222222222'::uuid),
  ('00000000-0000-0000-0000-00000000a002'::uuid, 'aaaaaaaa-1111-4111-8111-111111111111'::uuid),
  ('00000000-0000-0000-0000-00000000b002'::uuid, 'bbbbbbbb-2222-4222-8222-222222222222'::uuid)
) AS u(user_id, tenant_id)
JOIN roles r ON r.code = 'TENANT_OWNER' AND r.tenant_id IS NULL
ON CONFLICT DO NOTHING;

-- Tenant-tagged business rows: the harness asserts a tenant A response never
-- contains a B-marker (and vice versa) on any replica (cross-tenant leak = 0).
INSERT INTO core_sample_records (id, tenant_id, created_by, title, amount, status, created_at, updated_at)
SELECT gen_random_uuid(), t.tenant_id, u.user_id,
       'S21-073-' || t.tag || '-seed-' || g, (g * 1.25)::numeric, 'ACTIVE', NOW(), NOW()
FROM (VALUES
  ('aaaaaaaa-1111-4111-8111-111111111111'::uuid, 'A'),
  ('bbbbbbbb-2222-4222-8222-222222222222'::uuid, 'B')
) AS t(tenant_id, tag)
JOIN (VALUES
  ('00000000-0000-0000-0000-00000000a001'::uuid, 'aaaaaaaa-1111-4111-8111-111111111111'::uuid),
  ('00000000-0000-0000-0000-00000000b001'::uuid, 'bbbbbbbb-2222-4222-8222-222222222222'::uuid)
) AS u(user_id, tenant_id) ON u.tenant_id = t.tenant_id
CROSS JOIN generate_series(1, 5) AS g
WHERE NOT EXISTS (
  SELECT 1 FROM core_sample_records r
  WHERE r.tenant_id = t.tenant_id AND r.title LIKE 'S21-073-' || t.tag || '-seed-%'
);
