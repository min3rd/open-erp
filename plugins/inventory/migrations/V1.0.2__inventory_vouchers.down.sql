-- rollback: vouchers/QC/discrepancy/stocktake
DROP TABLE IF EXISTS stocktake_lines CASCADE;
DROP TABLE IF EXISTS stocktake_sessions CASCADE;
DROP TABLE IF EXISTS transfer_discrepancies CASCADE;
DROP TABLE IF EXISTS qc_inspections CASCADE;
DROP TABLE IF EXISTS inventory_voucher_lines CASCADE;
DROP TABLE IF EXISTS inventory_vouchers CASCADE;
