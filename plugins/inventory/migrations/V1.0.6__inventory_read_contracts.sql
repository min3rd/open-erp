-- Sprint 13 / DES-DB-S13-001 §1/§8 — read-contract views (Core-owned contract,
-- provisioned inside the tenant inventory schema; security_barrier + tenant filter).
CREATE OR REPLACE VIEW api_inventory_balance_v WITH (security_barrier = true) AS
  SELECT id, tenant_id, warehouse_id, bin_id, sku_id, lot_id,
         on_hand_qty, reserved_qty, available_qty, in_transit_qty, incoming_qty, updated_at
  FROM stock_balances
  WHERE tenant_id = nullif(current_setting('app.tenant_id', true), '')::uuid;

CREATE OR REPLACE VIEW api_inventory_stock_v WITH (security_barrier = true) AS
  SELECT id, tenant_id, posting_at, warehouse_id, bin_id, sku_id, lot_id,
         qty_delta, qty_after, movement_type, voucher_type, voucher_id, created_by
  FROM stock_ledger_entries
  WHERE tenant_id = nullif(current_setting('app.tenant_id', true), '')::uuid;
