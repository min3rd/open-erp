-- Rollback for V1.2.1__employee_cross_plugin_write_inbox.sql (TASK-623).
-- The inbox is an idempotency ledger; dropping it is safe because Core keeps
-- the authoritative event/settlement rows and will retry with the same event id.

DROP INDEX IF EXISTS idx_employee_inbox_tenant_applied;
DROP TABLE IF EXISTS plg_employee_cross_plugin_inbox;
