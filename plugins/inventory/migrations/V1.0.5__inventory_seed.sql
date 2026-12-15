-- Sprint 13 / DES-DB-S13-001 §6 — seed.
-- No tenant data, secret or PII is seeded statically. Reason codes and UoM are
-- resolved from catalog/organization read views (never copied into inventory).
-- Voucher prefixes default on warehouses (PN/PX/PC/KK). DEFAULT_BIN is created
-- by the warehouse service when bin_mode='NONE' (depends on tenant). Tenant-level
-- costing / QC / negative-stock defaults live in code configuration, not SQL rows.
SELECT 'inventory seed baseline 1.0' AS inventory_seed_baseline;
