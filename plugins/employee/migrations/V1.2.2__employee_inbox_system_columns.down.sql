-- Rollback for V1.2.2__employee_inbox_system_columns.sql (TASK-623 / D-21).
-- Removes only the manifest system columns; the inbox idempotency ledger
-- (event_id, tenant_id, idempotency_key, ...) is never dropped.

DROP INDEX IF EXISTS uq_employee_inbox_row_id;

ALTER TABLE IF EXISTS plg_employee_cross_plugin_inbox
    DROP COLUMN IF EXISTS created_at;

ALTER TABLE IF EXISTS plg_employee_cross_plugin_inbox
    DROP COLUMN IF EXISTS id;
