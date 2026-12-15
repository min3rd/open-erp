-- rollback: audit/outbox/inbox/snapshot (append-only: restore from snapshot)
DROP TABLE IF EXISTS inventory_form_snapshots CASCADE;
DROP TABLE IF EXISTS inventory_inbox CASCADE;
DROP TABLE IF EXISTS inventory_outbox CASCADE;
DROP TABLE IF EXISTS inventory_lineage CASCADE;
DROP TABLE IF EXISTS inventory_audit_logs CASCADE;
DROP TABLE IF EXISTS approval_history CASCADE;
