-- TASK-621 / DES-DB-S21-001 0.9 section 10.5
-- Form response async entity write state. Additive, transactional, non-destructive.
-- The event/outbox itself lives in Core (DES-ARCH-S21-001 0.9 section 16); the
-- form schema only tracks the local projection of the settlement status.

ALTER TABLE plg_form_responses
    DROP CONSTRAINT IF EXISTS ck_form_entity_write_status;

ALTER TABLE plg_form_responses
    ADD CONSTRAINT ck_form_entity_write_status
    CHECK (entity_write_status IN ('SKIPPED', 'PENDING', 'OK', 'FAILED'));

ALTER TABLE plg_form_responses
    ADD COLUMN IF NOT EXISTS entity_write_event_id uuid;

CREATE INDEX IF NOT EXISTS idx_form_responses_entity_pending
    ON plg_form_responses (tenant_id, submitted_at)
    WHERE entity_write_status = 'PENDING';
