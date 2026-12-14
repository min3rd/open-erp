-- TASK-623 / D-21 (Sprint 21 hotfix)
-- Core PluginManifest injects the system columns `id` and `created_at` into
-- every entity, and PluginQueryCompiler orders LIST queries by the entity
-- primary key. The inbox table created in V1.2.1 did not declare those columns,
-- so `employee.cross_plugin_inbox.get` compiled to `ORDER BY t.id` and failed
-- with `column t.id does not exist` (T21-11). Align the table with the manifest
-- contract. Additive, transactional, non-destructive; existing rows receive a
-- generated stable id and the inbox idempotency ledger is unchanged.

ALTER TABLE plg_employee_cross_plugin_inbox
    ADD COLUMN IF NOT EXISTS id uuid NOT NULL DEFAULT gen_random_uuid();

ALTER TABLE plg_employee_cross_plugin_inbox
    ADD COLUMN IF NOT EXISTS created_at timestamptz NOT NULL DEFAULT now();

CREATE UNIQUE INDEX IF NOT EXISTS uq_employee_inbox_row_id
    ON plg_employee_cross_plugin_inbox (id);
