-- rollback: master schema (snapshot restore preferred; DROP only empty schema)
DROP TABLE IF EXISTS serials CASCADE;
DROP TABLE IF EXISTS lots CASCADE;
DROP TABLE IF EXISTS sku_uoms CASCADE;
DROP TABLE IF EXISTS skus CASCADE;
DROP TABLE IF EXISTS warehouse_bins CASCADE;
DROP TABLE IF EXISTS warehouse_racks CASCADE;
DROP TABLE IF EXISTS warehouse_zones CASCADE;
DROP TABLE IF EXISTS warehouses CASCADE;
