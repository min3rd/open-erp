-- rollback: disable RLS and drop triggers (snapshot restore preferred).
DROP TRIGGER IF EXISTS trg_balance_negative ON stock_balances;
DROP TRIGGER IF EXISTS trg_lineage_no_update ON inventory_lineage;
DROP TRIGGER IF EXISTS trg_approval_no_update ON approval_history;
DROP TRIGGER IF EXISTS trg_audit_no_delete ON inventory_audit_logs;
DROP TRIGGER IF EXISTS trg_audit_no_update ON inventory_audit_logs;
DROP TRIGGER IF EXISTS trg_ledger_no_delete ON stock_ledger_entries;
DROP TRIGGER IF EXISTS trg_ledger_no_update ON stock_ledger_entries;
DROP FUNCTION IF EXISTS inv_guard_negative();
DROP FUNCTION IF EXISTS inv_block_mutation();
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
    EXECUTE format('ALTER TABLE %I DISABLE ROW LEVEL SECURITY', t);
  END LOOP;
END $$;
