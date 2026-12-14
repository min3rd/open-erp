-- Rollback for V1.1.0__form_entity_write_async.sql (TASK-621).
-- Pending rows are normalized to FAILED before the column/constraint are
-- removed so a rollback never leaves an unsupported status behind.

UPDATE plg_form_responses
   SET entity_write_status = 'FAILED',
       entity_write_error = 'MIGRATION_ROLLBACK'
 WHERE entity_write_status = 'PENDING';

DROP INDEX IF EXISTS idx_form_responses_entity_pending;

ALTER TABLE plg_form_responses
    DROP COLUMN IF EXISTS entity_write_event_id;

ALTER TABLE plg_form_responses
    DROP CONSTRAINT IF EXISTS ck_form_entity_write_status;

ALTER TABLE plg_form_responses
    ADD CONSTRAINT ck_form_entity_write_status
    CHECK (entity_write_status IN ('SKIPPED', 'OK', 'FAILED'));
