-- Rollback for V1.1.1__catalog_cross_plugin_write_inbox.sql (TASK-623).
-- The inbox is an idempotency ledger; dropping it is safe because Core keeps
-- the authoritative event/settlement rows and will retry with the same event id.

DROP INDEX IF EXISTS idx_catalog_inbox_tenant_applied;
DROP TABLE IF EXISTS plg_catalog_cross_plugin_inbox;
