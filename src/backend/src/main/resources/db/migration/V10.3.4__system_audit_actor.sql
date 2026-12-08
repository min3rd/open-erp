-- =====================================================================
-- Sprint 20 / BUG-323: pre-first-run audit actor
--
-- platform_audit_logs.actor_user_id is NOT NULL REFERENCES users(id). On a
-- fresh SINGLE_COMPANY database an attacker can hit the public registration
-- endpoint before first-run has created a tenant admin; those DENIED events
-- must still be recorded. Seed one platform system identity with a fixed UUID
-- (AuditRecorder.SYSTEM_ACTOR_ID). It intentionally has no user_credentials,
-- no user_tenants row and no profile, so it cannot log in and never appears in
-- tenant user lists.
-- =====================================================================
INSERT INTO users (id, email, status, email_verified_at, created_at, updated_at)
VALUES ('00000000-0000-0000-0000-0000000000a1', 'system@openerp.local', 'ACTIVE', now(), now(), now())
ON CONFLICT (id) DO UPDATE
SET status = 'ACTIVE',
    updated_at = now();
