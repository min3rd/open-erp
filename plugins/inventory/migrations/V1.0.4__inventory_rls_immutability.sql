-- Sprint 13 / DES-DB-S13-001 §8 + §0 — RLS on every tenant table (fail-closed).
DO $$
DECLARE t TEXT;
BEGIN
  FOREACH t IN ARRAY ARRAY[
    'warehouses','warehouse_zones','warehouse_racks','warehouse_bins','skus','sku_uoms','lots','serials',
    'stock_ledger_entries','stock_balances','stock_reservations','period_locks','avco_cost_history',
    'inventory_vouchers','inventory_voucher_lines','qc_inspections','transfer_discrepancies',
    'stocktake_sessions','stocktake_lines','approval_history','inventory_audit_logs','inventory_lineage',
    'inventory_outbox','inventory_inbox','inventory_form_snapshots'
  ]
  LOOP
    EXECUTE format('ALTER TABLE %I ENABLE ROW LEVEL SECURITY', t);
    IF NOT EXISTS (SELECT 1 FROM pg_policies WHERE schemaname = current_schema() AND tablename = t AND policyname = 'tenant_isolation') THEN
      EXECUTE format(
        'CREATE POLICY tenant_isolation ON %I USING (tenant_id = nullif(current_setting(''app.tenant_id'', true), '''')::uuid) '
        || 'WITH CHECK (tenant_id = nullif(current_setting(''app.tenant_id'', true), '''')::uuid)', t);
    END IF;
  END LOOP;
END $$;

-- Immutability triggers (DES-DB §0/§5): ledger, audit, approval, lineage are append-only.
CREATE OR REPLACE FUNCTION inv_block_mutation() RETURNS trigger AS $$
BEGIN
  RAISE EXCEPTION 'inventory immutable table: %', TG_TABLE_NAME
    USING ERRCODE = 'insufficient_privilege';
END; $$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_ledger_no_update ON stock_ledger_entries;
CREATE TRIGGER trg_ledger_no_update BEFORE UPDATE ON stock_ledger_entries
  FOR EACH ROW EXECUTE FUNCTION inv_block_mutation();
DROP TRIGGER IF EXISTS trg_ledger_no_delete ON stock_ledger_entries;
CREATE TRIGGER trg_ledger_no_delete BEFORE DELETE ON stock_ledger_entries
  FOR EACH ROW EXECUTE FUNCTION inv_block_mutation();
DROP TRIGGER IF EXISTS trg_audit_no_update ON inventory_audit_logs;
CREATE TRIGGER trg_audit_no_update BEFORE UPDATE ON inventory_audit_logs
  FOR EACH ROW EXECUTE FUNCTION inv_block_mutation();
DROP TRIGGER IF EXISTS trg_audit_no_delete ON inventory_audit_logs;
CREATE TRIGGER trg_audit_no_delete BEFORE DELETE ON inventory_audit_logs
  FOR EACH ROW EXECUTE FUNCTION inv_block_mutation();
DROP TRIGGER IF EXISTS trg_approval_no_update ON approval_history;
CREATE TRIGGER trg_approval_no_update BEFORE UPDATE ON approval_history
  FOR EACH ROW EXECUTE FUNCTION inv_block_mutation();
DROP TRIGGER IF EXISTS trg_lineage_no_update ON inventory_lineage;
CREATE TRIGGER trg_lineage_no_update BEFORE UPDATE ON inventory_lineage
  FOR EACH ROW EXECUTE FUNCTION inv_block_mutation();

-- Negative stock guard (STRICT_BLOCK default; SERIAL always blocked at service layer).
CREATE OR REPLACE FUNCTION inv_guard_negative() RETURNS trigger AS $$
BEGIN
  IF NEW.on_hand_qty < 0 AND NOT EXISTS (
     SELECT 1 FROM warehouses w
     WHERE w.id = NEW.warehouse_id AND w.warehouse_type <> 'VIRTUAL_TRANSIT'
       AND w.allow_negative_stock = TRUE
  ) THEN
     RAISE EXCEPTION 'ERR_NEGATIVE_STOCK_BLOCKED' USING ERRCODE = 'check_violation';
  END IF;
  RETURN NEW;
END; $$ LANGUAGE plpgsql;
DROP TRIGGER IF EXISTS trg_balance_negative ON stock_balances;
CREATE TRIGGER trg_balance_negative BEFORE INSERT OR UPDATE ON stock_balances
  FOR EACH ROW EXECUTE FUNCTION inv_guard_negative();
