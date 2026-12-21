# [DES-DB-S13-004] Thiết Kế CSDL Rework 5 — Cột Vị Trí Kho, Cột Lưới Khu/Kệ/Ô & Migration `V12.13.0__inventory_feedback_columns.sql`

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint hoặc phạm vi | DES-DB-S13-004 / Thiết kế CSDL (Bước 06) / Sprint 13 — `sprint_13_plugin_inventory`, Rework 5 (2026-12-19); module `inventory`: `warehouses`, `warehouse_racks`, `warehouse_bins`; Flyway migration mới; Entity Registry; RLS/tenant; Redis idempotency/session (không bảng mới) |
| Trạng thái / phiên bản / cập nhật | **Draft — In Review** (`Self-reviewed`; chờ PM gate DES `TASK-774` phần 2; khách hàng/reviewer độc lập Pending) / **0.1** / 2026-12-19 |
| Owner / reviewer | Solution Architect (`sdlc-architect`) / Self-reviewed; PM gate [TASK-774](../../07_items/TASK-774_pm_gate_conf_des_rework5.md) 0.1 Pending; khách hàng/reviewer độc lập Pending |
| Đầu vào | [CONF-S13-005](../../04_confirmation/05_CONF-S13-005_inventory_feedback_scope_and_ac.md) 0.1 · [HANDOFF-S13-REWORK5-ARCH](../../07_items/00_HANDOFF-S13-REWORK5-ARCH.md) 0.1 · [ANL-S13-008](../../02_analysis/08_ANL-S13-008_warehouse_map_and_location_grid.md) 0.1 · [ADR-S13-008](../../05_solutions/11_ADR-S13-008_map_grid_migration_and_third_party.md) 0.1 · [ADR-S13-009](../../05_solutions/12_ADR-S13-009_session_refresh_sliding_rotation.md) 0.1 · [SOL-S13-003](../../05_solutions/10_SOL-S13-003_inventory_feedback_solution.md) 0.1 · [DES-API-S13-004](../api/04_DES-API-S13-004_inventory_feedback_api.md) 0.1 · [DES-ARCH-S13-003](../architecture/03_DES-ARCH-S13-003_inventory_feedback_architecture.md) 0.1 · [DES-DB-S13-003](./03_DES-DB-S13-003_inventory_rework4_db_delta.md) 0.2 (nền Rework 4) · [V12.10.0__inventory_module_schema.sql](../../../../../src/backend/src/main/resources/db/migration/V12.10.0__inventory_module_schema.sql) (chỉ đọc) · [V12.11.0__module_rls_and_grants.sql](../../../../../src/backend/src/main/resources/db/migration/V12.11.0__module_rls_and_grants.sql) (chỉ đọc) · [V12.0.0__unified_schema_foundation.sql](../../../../../src/backend/src/main/resources/db/migration/V12.0.0__unified_schema_foundation.sql) (chỉ đọc) · [ADR-S22-001](../../../sprint_22_modular_monolith/05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md) 1.0 · [agent_architect.md](../../../../../.agents/rules/agent_architect.md) · [api_standards.md](../../../../../.agents/rules/api_standards.md) · code baseline `486e18f5` (chỉ đọc) |
| Đọc trước / đọc tiếp | Đọc trước: [ADR-S13-008](../../05_solutions/11_ADR-S13-008_map_grid_migration_and_third_party.md), [ANL-S13-008](../../02_analysis/08_ANL-S13-008_warehouse_map_and_location_grid.md), `V12.10.0`, `V12.11.0`, `V12.0.0`, `Warehouse.java`, `WarehouseRack.java`, `WarehouseBin.java`, `EntityRegistryService.java`. Đọc tiếp: [DES-API-S13-004](../api/04_DES-API-S13-004_inventory_feedback_api.md), [DES-ARCH-S13-003](../architecture/03_DES-ARCH-S13-003_inventory_feedback_architecture.md), [DES-UI-S13-003](../ui/03_DES-UI-S13-003_inventory_feedback_ui.md) |

> Tài liệu thiết kế — chưa chạy migration trên DB thật trong bước Architect (`Chưa kiểm chứng`). Không sửa `V12.10.0` hoặc migration cũ; không DDL runtime; backup bắt buộc trước khi apply ở môi trường có dữ liệu.

---

## 1. Nguyên tắc & phạm vi thay đổi

- **Một nguồn migration:** Flyway (`src/backend/src/main/resources/db/migration/`, `quarkus.flyway.migrate-at-start=true`, `schemas=public`). Hiện migration mới nhất theo thứ tự là `V12.12.0__tenant_modules_backfill.sql`; Rework 5 thêm đúng **một file mới**:
  - **`src/backend/src/main/resources/db/migration/V12.13.0__inventory_feedback_columns.sql`**
- **Additive nullable, không phá dữ liệu cũ:** chỉ `ALTER TABLE ... ADD COLUMN IF NOT EXISTS` trên 3 bảng đã có của module `inventory` (`warehouses`, `warehouse_racks`, `warehouse_bins`) + CHECK + unique/index partial. Không tạo bảng mới, không đổi kiểu/đổi tên cột cũ, không backfill, không drop/rename, không sửa `V12.10.0`/`V12.11.0`/`V12.12.0`.
- **Không có cột mới cho các mục khác (ghi rõ):**

| Mục Rework 5 | Có cần cột/bảng mới? | Ghi chú |
| :---: | :---: | :--- |
| 1 — nav/tab phân tầng | **Không** | Thuần UI/route/URL, không lưu DB |
| 2 — home theo vai | **Không** | Dùng `GET /workspace/overview` hiện có + permission token; thuần UI |
| 3 — vị trí kho trên bản đồ | **Có** | `warehouses.latitude`, `warehouses.longitude`, `warehouses.address` nullable |
| 4 — lưới khu/kệ/ô | **Có** | `warehouse_racks.grid_row`; `warehouse_bins.grid_row/grid_col/grid_level` nullable |
| 5 — spacing detail | **Không** | Thuần UI/shared component |
| 6a — footer bảng | **Không** | Thuần UI/layout shared |
| 6b — mặc định 100 + rule | **Không** | UI default; backend giữ `DEFAULT_PAGE_SIZE=20`/`MAX_PAGE_SIZE=200` (`InventorySupport.java`) |
| 7 — mã + tên | **Không** | DTO enrichment từ bảng hiện có (`warehouses`, `warehouse_bins`, `skus`, `lots`, `inventory_vouchers`, `stock_ledger_entries`...); không cột mới |
| 8 — lỗi 1 nơi/không shift | **Không** | Thuần UI/shared |
| 9 — phiên đăng nhập | **Không** | Lưu Redis (`SessionInfo` mở rộng JSON) + config `application.properties`; không bảng session DB |
| 10 — mobile menu off-canvas | **Không** | Thuần UI/route `?nav=1` |
| Audit vị trí/lưới | **Không** | Dùng `inventory_audit_logs` hiện có (entity `WAREHOUSE`/`WAREHOUSE_ZONE`/`WAREHOUSE_RACK`/`WAREHOUSE_BIN`) |
| Idempotency bulk | **Không** | Redis key `inv:bulk-loc:<tenantId>:<warehouseId>:<key>` TTL 24h (không bảng mới) |
| Map config | **Không** | `application.properties`/env + endpoint `GET /workspace/map-config` |

- **Multi-tenant/RLS:** giữ schema `public`, `tenant_id` NOT NULL + RLS `ENABLE+FORCE` fail-closed đã áp dụng ở `V12.11.0`; cột mới kế thừa policy `pol_<table>_tenant` và grant table-level của `openerp_app`; không thêm grant/policy/bảng.

---

## 2. DDL chi tiết — `V12.13.0__inventory_feedback_columns.sql`

```sql
-- =====================================================================
-- Sprint 13 / Rework 5 (2026-12-19) — Inventory feedback columns
-- DES-DB-S13-004 0.1; ADR-S13-008; SOL-S13-003
--
-- Additive, nullable-only columns on existing inventory tables:
--   * warehouses.latitude / longitude / address       (warehouse map location)
--   * warehouse_racks.grid_row                         (rack row order inside zone grid)
--   * warehouse_bins.grid_row / grid_col / grid_level  (2D grid slot inside zone/rack)
--
-- Dữ liệu cũ giữ NULL (fallback danh sách phẳng); không backfill.
-- RLS/policy/grants: bảng đã ENABLE+FORCE RLS + grant table-level ở V12.11.0;
-- cột mới kế thừa, không cần grant/policy mới.
-- Không sửa V12.10.0; không tạo bảng mới; không DDL runtime.
-- =====================================================================
SET search_path = public;

-- ---------------------------------------------------------------------
-- 1. warehouses — vị trí bản đồ (ADR-S13-008 D2/D5)
-- ---------------------------------------------------------------------
ALTER TABLE public.warehouses
    ADD COLUMN IF NOT EXISTS latitude  NUMERIC(9,6),
    ADD COLUMN IF NOT EXISTS longitude NUMERIC(9,6),
    ADD COLUMN IF NOT EXISTS address   VARCHAR(512);

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
        WHERE conname = 'chk_wh_latitude_range' AND conrelid = 'public.warehouses'::regclass
    ) THEN
        ALTER TABLE public.warehouses
            ADD CONSTRAINT chk_wh_latitude_range
            CHECK (latitude IS NULL OR (latitude >= -90 AND latitude <= 90));
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
        WHERE conname = 'chk_wh_longitude_range' AND conrelid = 'public.warehouses'::regclass
    ) THEN
        ALTER TABLE public.warehouses
            ADD CONSTRAINT chk_wh_longitude_range
            CHECK (longitude IS NULL OR (longitude >= -180 AND longitude <= 180));
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
        WHERE conname = 'chk_wh_coord_pair' AND conrelid = 'public.warehouses'::regclass
    ) THEN
        ALTER TABLE public.warehouses
            ADD CONSTRAINT chk_wh_coord_pair
            CHECK ((latitude IS NULL) = (longitude IS NULL));
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
        WHERE conname = 'chk_wh_address_length' AND conrelid = 'public.warehouses'::regclass
    ) THEN
        ALTER TABLE public.warehouses
            ADD CONSTRAINT chk_wh_address_length
            CHECK (address IS NULL OR char_length(address) <= 512);
    END IF;
END $$;

COMMENT ON COLUMN public.warehouses.latitude IS
    'Rework 5 / ADR-S13-008: warehouse map latitude (WGS84, -90..90), NULL = no location';
COMMENT ON COLUMN public.warehouses.longitude IS
    'Rework 5 / ADR-S13-008: warehouse map longitude (WGS84, -180..180), paired with latitude';
COMMENT ON COLUMN public.warehouses.address IS
    'Rework 5 / ADR-S13-008: optional display address (<=512 chars), NULL when no location';

-- ---------------------------------------------------------------------
-- 2. warehouse_racks — thứ tự hàng (kệ/dãy) trong lưới của khu
-- ---------------------------------------------------------------------
ALTER TABLE public.warehouse_racks
    ADD COLUMN IF NOT EXISTS grid_row INT;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
        WHERE conname = 'chk_rack_grid_row' AND conrelid = 'public.warehouse_racks'::regclass
    ) THEN
        ALTER TABLE public.warehouse_racks
            ADD CONSTRAINT chk_rack_grid_row
            CHECK (grid_row IS NULL OR grid_row >= 1);
    END IF;
END $$;

CREATE UNIQUE INDEX IF NOT EXISTS uq_rack_grid_row
    ON public.warehouse_racks (tenant_id, zone_id, grid_row)
    WHERE grid_row IS NOT NULL;

COMMENT ON COLUMN public.warehouse_racks.grid_row IS
    'Rework 5 / DES-DB-S13-004: 1-based rack row inside zone grid, NULL = legacy/non-grid';

-- ---------------------------------------------------------------------
-- 3. warehouse_bins — ô lưới 2 chiều trong khu (grid_row x grid_col)
--    grid_level: dự phòng tầng 3 chiều, R5 luôn NULL
-- ---------------------------------------------------------------------
ALTER TABLE public.warehouse_bins
    ADD COLUMN IF NOT EXISTS grid_row   INT,
    ADD COLUMN IF NOT EXISTS grid_col   INT,
    ADD COLUMN IF NOT EXISTS grid_level INT;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
        WHERE conname = 'chk_bin_grid_row' AND conrelid = 'public.warehouse_bins'::regclass
    ) THEN
        ALTER TABLE public.warehouse_bins
            ADD CONSTRAINT chk_bin_grid_row
            CHECK (grid_row IS NULL OR grid_row >= 1);
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
        WHERE conname = 'chk_bin_grid_col' AND conrelid = 'public.warehouse_bins'::regclass
    ) THEN
        ALTER TABLE public.warehouse_bins
            ADD CONSTRAINT chk_bin_grid_col
            CHECK (grid_col IS NULL OR grid_col >= 1);
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
        WHERE conname = 'chk_bin_grid_level' AND conrelid = 'public.warehouse_bins'::regclass
    ) THEN
        ALTER TABLE public.warehouse_bins
            ADD CONSTRAINT chk_bin_grid_level
            CHECK (grid_level IS NULL OR grid_level >= 1);
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
        WHERE conname = 'chk_bin_grid_pair' AND conrelid = 'public.warehouse_bins'::regclass
    ) THEN
        ALTER TABLE public.warehouse_bins
            ADD CONSTRAINT chk_bin_grid_pair
            CHECK ((grid_row IS NULL) = (grid_col IS NULL));
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
        WHERE conname = 'chk_bin_grid_level_coords' AND conrelid = 'public.warehouse_bins'::regclass
    ) THEN
        ALTER TABLE public.warehouse_bins
            ADD CONSTRAINT chk_bin_grid_level_coords
            CHECK (grid_level IS NULL OR (grid_row IS NOT NULL AND grid_col IS NOT NULL));
    END IF;
END $$;

CREATE UNIQUE INDEX IF NOT EXISTS uq_bin_grid_slot
    ON public.warehouse_bins (tenant_id, zone_id, grid_row, grid_col, COALESCE(grid_level, 0))
    WHERE grid_row IS NOT NULL AND grid_col IS NOT NULL AND zone_id IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_bin_grid_zone
    ON public.warehouse_bins (tenant_id, warehouse_id, zone_id, grid_row, grid_col)
    WHERE grid_row IS NOT NULL;

COMMENT ON COLUMN public.warehouse_bins.grid_row IS
    'Rework 5 / DES-DB-S13-004: 1-based grid row (rack/dãy) inside zone; NULL = legacy flat bin';
COMMENT ON COLUMN public.warehouse_bins.grid_col IS
    'Rework 5 / DES-DB-S13-004: 1-based grid column (ô/tầng) inside rack/row; paired with grid_row';
COMMENT ON COLUMN public.warehouse_bins.grid_level IS
    'Rework 5 / DES-DB-S13-004: reserved optional 3rd level; NULL in v1 2D grid';
```

### 2.1. Ghi chú kỹ thuật DDL

- `ADD COLUMN IF NOT EXISTS` idempotent; CHECK thêm qua `DO $$ ... pg_constraint` để chạy lại không lỗi (PostgreSQL không hỗ trợ `ADD CONSTRAINT IF NOT EXISTS` cho table constraint).
- `NUMERIC(9,6)`: tối đa 3 chữ số phần nguyên + 6 chữ số thập phân → chứa đủ `-90.000000..90.000000` và `-180.000000..180.000000` (3+6=9). Làm tròn 6 chữ số thập phân ở service/UI.
- `chk_wh_address_length` tường minh (dù `VARCHAR(512)` đã giới hạn ký tự) để ràng buộc nghiệp vụ rõ khi đọc schema; không ảnh hưởng dữ liệu cũ `NULL`.
- `chk_wh_coord_pair`: chỉ cho phép cả cặp tọa độ hoặc đều `NULL`; bản ghi cũ đều `NULL` nên pass migration.
- `chk_rack_grid_row`/`chk_bin_grid_*`: chỉ `NULL` hoặc số nguyên dương; bản ghi cũ `NULL` pass.
- `uq_rack_grid_row`: mỗi khu một kệ cho một `grid_row` (khi có lưới); rack cũ `grid_row NULL` không tham gia unique.
- `uq_bin_grid_slot`: mỗi khu không có 2 bin trùng `(grid_row, grid_col, COALESCE(grid_level,0))`; `zone_id` phải có khi dùng lưới (partial predicate loại `zone_id NULL`); `COALESCE(grid_level,0)` để 2D (`grid_level NULL`) vẫn được unique (NULL thường được coi là distinct trong unique index).
- `idx_bin_grid_zone`: tra cứu/dựng lưới theo kho+khu sắp theo row/col; không dùng để thay thế `idx_bin_wh` hiện có.
- Không thêm index trên `warehouses(latitude/longitude)` (không có truy vấn geo trong R5).
- Không thêm `warehouse_bins.sort_order`: fallback danh sách phẳng giữ sắp theo `code` như hiện tại (`MasterDataService.listBins` `order by code`).
- Không trigger mới; các trigger immutability/negative-stock hiện có không bị ảnh hưởng.
- Không `GRANT`/`REVOKE` mới: `openerp_app` đã có `SELECT, INSERT, UPDATE, DELETE` trên 3 bảng (`V12.11.0` §3) và policy `pol_<table>_tenant` áp theo hàng, không theo cột; cột mới tự động được bảo vệ. Không thay đổi `V12.11.0` invariant check.

---

## 3. Từ điển cột & ánh xạ entity/DTO

### 3.1. Bảng `warehouses` (bổ sung 3 cột nullable)

| Cột | Kiểu | Null | Default | Ràng buộc | Entity field | DTO/ResponseKey (`Json`) |
| :--- | :--- | :---: | :---: | :--- | :--- | :--- |
| `latitude` | `NUMERIC(9,6)` | Có | `NULL` | `chk_wh_latitude_range`, `chk_wh_coord_pair` | `Warehouse.latitude` (`BigDecimal`) | `WarehouseDto.latitude` `@JsonProperty(Json.LATITUDE)` = `"latitude"` |
| `longitude` | `NUMERIC(9,6)` | Có | `NULL` | `chk_wh_longitude_range`, `chk_wh_coord_pair` | `Warehouse.longitude` (`BigDecimal`) | `WarehouseDto.longitude` `@JsonProperty(Json.LONGITUDE)` = `"longitude"` |
| `address` | `VARCHAR(512)` | Có | `NULL` | `chk_wh_address_length` | `Warehouse.address` (`String`) | `WarehouseDto.address` `@JsonProperty(Json.ADDRESS)` = `"address"` |

- Request additive: `CreateWarehouseRequest` thêm `BigDecimal latitude, BigDecimal longitude, String address`; `UpdateWarehouseRequest` thêm `BigDecimal latitude, BigDecimal longitude, String address, Boolean clearLocation` (`@JsonNaming(SnakeCaseStrategy)` → `clear_location`).
- Không thêm cột `form_version`/audit; audit before/after dùng `inventory_audit_logs.after_data`/`before_data` JSONB với key `latitude/longitude/address` (`InventoryResponseKey.Json` constants).

### 3.2. Bảng `warehouse_racks` (bổ sung 1 cột nullable)

| Cột | Kiểu | Null | Ràng buộc | Entity field | DTO/ResponseKey |
| :--- | :--- | :---: | :--- | :--- | :--- |
| `grid_row` | `INT` | Có | `chk_rack_grid_row`; `uq_rack_grid_row` partial | `WarehouseRack.gridRow` (`Integer`) | `RackDto.grid_row` `@JsonProperty(Json.GRID_ROW)` = `"grid_row"`; `RackDto` bổ sung `sort_order` (`Json.SORT_ORDER_NAME` = `"sort_order"`) |

### 3.3. Bảng `warehouse_bins` (bổ sung 3 cột nullable)

| Cột | Kiểu | Null | Ràng buộc | Entity field | DTO/ResponseKey |
| :--- | :--- | :---: | :--- | :--- | :--- |
| `grid_row` | `INT` | Có | `chk_bin_grid_row`, `chk_bin_grid_pair`, `uq_bin_grid_slot` | `WarehouseBin.gridRow` (`Integer`) | `BinDto.grid_row` `@JsonProperty(Json.GRID_ROW)` |
| `grid_col` | `INT` | Có | `chk_bin_grid_col`, `chk_bin_grid_pair`, `uq_bin_grid_slot` | `WarehouseBin.gridCol` (`Integer`) | `BinDto.grid_col` `@JsonProperty(Json.GRID_COL)` = `"grid_col"` |
| `grid_level` | `INT` | Có | `chk_bin_grid_level`, `chk_bin_grid_level_coords`, `uq_bin_grid_slot` | `WarehouseBin.gridLevel` (`Integer`) | `BinDto.grid_level` `@JsonProperty(Json.GRID_LEVEL)` = `"grid_level"` |

- `BinDto` hiện có `id, warehouse_id, code, is_frozen, is_default, name, zone_id, rack_id, zone_code, rack_code, freeze_reason, frozen_at`; Rework 5 thêm additive `zone_name`, `rack_name`, `is_active`, `grid_row`, `grid_col`, `grid_level`.
- Không đổi `warehouse_bins.is_active`/`is_default`/`is_frozen` (đã có từ `V12.10.0`).

### 3.4. Bảng khác (không đổi)

- `warehouse_zones`: giữ nguyên (`id, tenant_id, warehouse_id, code, name, sort_order, created_at`, unique `uq_zone_code`). `ZoneDto` giữ `id/code/name/sort_order` (có thể thêm `warehouse_id`? không bắt buộc — không thêm trong R5).
- `inventory_audit_logs`, `stock_balances`, `stock_ledger_entries`, `inventory_vouchers`, `skus`, `lots`, `serials`... không đổi schema; tên hiển thị được enrich từ các bảng này ở tầng DTO.

---

## 4. Entity Registry (`@RegisterEntity`, `module_key="inventory"`)

Cập nhật `fields` cho 3 entity hiện có (không thêm entity/bảng mới); `EntityRegistryService` quét annotation lúc startup và `upsert` `sys_entity_registry` theo `(module_key, entity_name)` (`schema="public"`, `schema_definition.fields` lấy từ `fields`/`publicFields`). Trường mới **bắt buộc** nằm trong danh sách field (camelCase như hiện hành):

```java
// Warehouse.java
@RegisterEntity(
    entityName = "Warehouse",
    moduleKey = "inventory",
    table = "warehouses",
    repositorySignature = "com.vn9melody.openerp.plugins.inventory.repository.WarehouseRepository",
    fields = {"tenantId", "branchId", "code", "name", "nameEn", "warehouseType", "binMode",
        "isActive", "allowNegativeStock", "requireQc", "inboundPrefix", "outboundPrefix",
        "transferPrefix", "stocktakePrefix", "customFieldsData", "formVersion",
        "latitude", "longitude", "address", "createdBy", "createdAt", "updatedBy", "updatedAt"}
)
// + @Column(name="latitude") public BigDecimal latitude;
// + @Column(name="longitude") public BigDecimal longitude;
// + @Column(name="address") public String address;

// WarehouseRack.java
@RegisterEntity(
    entityName = "WarehouseRack",
    moduleKey = "inventory",
    table = "warehouse_racks",
    repositorySignature = "com.vn9melody.openerp.plugins.inventory.repository.WarehouseRackRepository",
    fields = {"tenantId", "warehouseId", "zoneId", "code", "name", "sortOrder", "gridRow", "createdAt"}
)
// + @Column(name="grid_row") public Integer gridRow;

// WarehouseBin.java
@RegisterEntity(
    entityName = "WarehouseBin",
    moduleKey = "inventory",
    table = "warehouse_bins",
    repositorySignature = "com.vn9melody.openerp.plugins.inventory.repository.WarehouseBinRepository",
    fields = {"tenantId", "warehouseId", "zoneId", "rackId", "code", "name", "isDefault", "isFrozen",
        "isActive", "gridRow", "gridCol", "gridLevel", "createdAt"}
)
// + @Column(name="grid_row") public Integer gridRow;
// + @Column(name="grid_col") public Integer gridCol;
// + @Column(name="grid_level") public Integer gridLevel;
```

- Không có entity mới (nên không cần `@RegisterEntity` mới; không bảng mới nên không cần policy/grant mới).
- Kiểm chứng: sau khi app start, `SELECT entity_name, table_or_collection, schema_definition FROM sys_entity_registry WHERE module_key='inventory'` chứa các field mới; test backend assert (hoặc kiểm tra qua entity registry service/DB thật).
- Ghi chú: `EntityRegistryService` upsert mỗi startup; không cần migration dữ liệu cho registry; có thể assert bằng test sau khi app boot trên PostgreSQL thật.

---

## 5. Unique, index & tương thích dữ liệu cũ

| Ràng buộc | Ý nghĩa | Ảnh hưởng dữ liệu cũ |
| :--- | :--- | :--- |
| `uq_rack_grid_row (tenant_id, zone_id, grid_row) WHERE grid_row IS NOT NULL` | 1 kệ/khu cho 1 hàng lưới | Rack cũ `grid_row NULL` không tham gia, pass |
| `uq_bin_grid_slot (tenant_id, zone_id, grid_row, grid_col, COALESCE(grid_level,0)) WHERE grid_row IS NOT NULL AND grid_col IS NOT NULL AND zone_id IS NOT NULL` | 1 ô lưới/khu cho 1 `(row,col,level)` | Bin cũ `NULL` không tham gia, pass; 2D dùng `COALESCE(level,0)=0` nên unique không bị NULL distinct |
| `idx_bin_grid_zone (tenant_id, warehouse_id, zone_id, grid_row, grid_col) WHERE grid_row IS NOT NULL` | Truy vấn/dựng lưới theo khu | Partial, bỏ qua bin cũ |

- **Fallback cũ:** mọi query danh sách bin hiện có (`MasterDataService.listBins` `order by code`) không đổi; bin `grid_* NULL` vẫn trả về/hiển thị trong danh sách phẳng, thao tác freeze/default giữ nguyên. UI lưới chỉ vẽ bin có `grid_row/grid_col`; khi khu chưa có dữ liệu lưới → empty + nút tạo; legacies hiển thị ở mục fallback/danh sách.
- **Tạo lưới mới không ghi đè bản ghi cũ:** trùng mã rack/bin/zone → bulk trả lỗi (422/409/400 theo DES-API) và không tạo; không có upsert.
- **Không xóa cứng bin có tồn:** R5 không thêm API xóa; dữ liệu tồn tham chiếu bin vẫn an toàn.

---

## 6. RLS, tenant isolation & quyền runtime

- Các bảng `warehouses`, `warehouse_racks`, `warehouse_bins` đã được `V12.11.0__module_rls_and_grants.sql` đưa vào danh sách `module_tables`:
  - `ALTER TABLE ... ENABLE ROW LEVEL SECURITY` + `FORCE ROW LEVEL SECURITY`;
  - policy `pol_warehouses_tenant`, `pol_warehouse_racks_tenant`, `pol_warehouse_bins_tenant`: `FOR ALL USING (tenant_id = public.op_current_tenant()) WITH CHECK (tenant_id = public.op_current_tenant())`;
  - `GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE public.<table> TO openerp_app`; `openerp_app` phải `NOSUPERUSER NOBYPASSRLS`, không owner relation (invariant check `V12.11.0`).
- Cột mới **không** tạo đường vòng: policy theo hàng áp dụng mọi cột đọc/ghi; không có cột `tenant_id` mới; không thêm view `api_*_v`; không grant bảng private khác. Bulk/CRUD đều qua `InventoryTx.run(tenantId, ...)` (GUC transaction-local `app.current_tenant_id`/`app.tenant_id` qua PU `pu-inventory`); thiếu tenant/tx fail-closed.
- Migration chạy bởi Flyway dưới role sở hữu schema (không phải `openerp_app`); app runtime vẫn dùng `openerp_app`. Không DDL runtime, không `CREATE TABLE` trong code.
- Test bắt buộc (PostgreSQL thật, 2 tenant):
  - Tenant A đọc/ghi tọa độ/lưới; tenant B `GET /warehouses/{id}` không thấy kho A (404/403 như hiện hành); `PUT` không sửa được kho A; `bulk` vào warehouse A từ tenant B → 404/403; SELECT trực tiếp dưới GUC tenant B trả 0 dòng/cột A.
  - `INSERT` thiếu/cố tình ghi `tenant_id` khác GUC → RLS `WITH CHECK` từ chối (`42501`).
  - `sys_entity_registry` toàn cục (không RLS) chỉ chứa metadata schema, không dữ liệu tenant.

---

## 7. Migration order, baseline & quy trình apply

1. Thứ tự Flyway: `V12.10.0` → `V12.11.0` → `V12.12.0` → **`V12.13.0__inventory_feedback_columns.sql`**. Không có migration khác chèn giữa; nếu nhánh khác có migration mới phải đổi version theo quy ước PM/Dev, không sửa file đã phát hành.
2. Chạy tự động khi backend start (`quarkus.flyway.migrate-at-start=true`) hoặc lệnh Flyway tiêu chuẩn; baseline môi trường hiện tại đã có `V12.12.0`.
3. Trước apply ở môi trường dữ liệu thật: backup theo `npm run sme:backup` (pg_dump) và ghi lại thời điểm; migration chỉ DDL additive, thời gian nhanh; không khóa lâu (bảng nhỏ; `ADD COLUMN` nullable không default là metadata-only trong PostgreSQL 11+).
4. Không seed dữ liệu mới cho migration này; dữ liệu test/seed QA tạo qua API/seed test riêng (không sửa seed production).
5. Không chạy migration/DB/container trong bước Architect; kiểm chứng thật thuộc Dev/QA (`Chưa kiểm chứng`).

---

## 8. Rollback & backup

- **Forward-only:** Flyway Community không có down script; **không tạo** migration `U...` hay file down trong `db/migration/` (một nguồn migration).
- **Rollback ứng dụng trước (khuyến nghị):** deploy lại artifact cũ mà không drop cột; code cũ bỏ qua cột mới → an toàn, không mất dữ liệu tọa độ/lưới; RLS/policy không đổi.
- **Rollback schema thủ công (chỉ khi bắt buộc, chấp nhận mất dữ liệu mới hoặc restore backup):** chạy bởi DBA/Dev có quyền owner, **không** chạy runtime:

```sql
-- DES-DB-S13-004 §8 — manual rollback (forward-only Flyway; run only with backup)
-- WARNING: permanently drops warehouse map coordinates and grid layout columns.
SET search_path = public;

DROP INDEX IF EXISTS public.uq_bin_grid_slot;
DROP INDEX IF EXISTS public.idx_bin_grid_zone;
DROP INDEX IF EXISTS public.uq_rack_grid_row;

ALTER TABLE public.warehouse_bins
    DROP CONSTRAINT IF EXISTS chk_bin_grid_level_coords,
    DROP CONSTRAINT IF EXISTS chk_bin_grid_pair,
    DROP CONSTRAINT IF EXISTS chk_bin_grid_level,
    DROP CONSTRAINT IF EXISTS chk_bin_grid_col,
    DROP CONSTRAINT IF EXISTS chk_bin_grid_row;
ALTER TABLE public.warehouse_bins
    DROP COLUMN IF EXISTS grid_level,
    DROP COLUMN IF EXISTS grid_col,
    DROP COLUMN IF EXISTS grid_row;

ALTER TABLE public.warehouse_racks
    DROP CONSTRAINT IF EXISTS chk_rack_grid_row;
ALTER TABLE public.warehouse_racks
    DROP COLUMN IF EXISTS grid_row;

ALTER TABLE public.warehouses
    DROP CONSTRAINT IF EXISTS chk_wh_address_length,
    DROP CONSTRAINT IF EXISTS chk_wh_coord_pair,
    DROP CONSTRAINT IF EXISTS chk_wh_longitude_range,
    DROP CONSTRAINT IF EXISTS chk_wh_latitude_range;
ALTER TABLE public.warehouses
    DROP COLUMN IF EXISTS address,
    DROP COLUMN IF EXISTS longitude,
    DROP COLUMN IF EXISTS latitude;
```

- Sau rollback thủ công: xóa/sửa dòng Flyway `V12.13.0` trong `flyway_schema_history` là việc vận hành có kiểm soát (chỉ khi thật rollback schema; ghi log); ưu tiên restore từ backup `npm run sme:restore` nếu cần trạng thái nhất quán; ghi rõ rủi ro mất dữ liệu tọa độ/lưới nhập sau migration. Không tự chạy rollback trong QA trừ khi có kịch bản được PM duyệt.

---

## 9. Dữ liệu Redis/không schema (tham chiếu ADR-S13-009)

- Session phiên: `session:<sessionId>` JSON `SessionInfo` mở rộng (`absoluteExpiresAt`, `currentRefreshJti`, `currentRefreshToken`, `previousRefreshJti`, `rotatedAt`, `generation`, `lastActiveAt`, `createdAt`), TTL `min(idle 8h, absoluteRemaining)`; `user:<userId>:sessions` set; không cần migration Redis (session cũ parse fallback).
- Idempotency bulk: `inv:bulk-loc:<tenantId>:<warehouseId>:<idempotencyKey>` JSON `{requestHash, response}`, TTL 24h mặc định; không lưu DB; mất key → unique DB chặn trùng.
- Policy/reservation/lock keys hiện có giữ nguyên; không đổi schema Redis.

---

## 10. Kiểm chứng CSDL (dự kiến, PostgreSQL + Redis thật)

| Nhóm test (JUnit 5 + RestAssured, PostgreSQL thật) | Nội dung |
| :--- | :--- |
| Flyway & schema | Migration `V12.13.0` apply thành công trên DB đã có `V12.12.0`; chạy lại không lỗi (idempotent); cột/kiểu/null/CHECK/index đúng; dữ liệu cũ `NULL`; không sửa `V12.10.0` |
| Ràng buộc | Insert/update vi phạm từng CHECK (lat/lng ngoài miền, cặp lệch, address >512, grid âm/0, cặp grid lệch, level không có row/col) bị DB từ chối; trùng `uq_rack_grid_row`/`uq_bin_grid_slot` bị từ chối; dữ liệu NULL hợp lệ nhiều dòng |
| Entity Registry | Sau app boot: `sys_entity_registry` cho `Warehouse`/`WarehouseRack`/`WarehouseBin` có field mới; `module_key='inventory'`, `table` đúng |
| RLS/tenant | 2 tenant chồng dữ liệu: đọc/ghi/bulk tọa độ/lưới cô lập; ghi tenant khác bị RLS chặn; `openerp_app` không owner/BYPASSRLS |
| API | POST/PUT location + clear + validation field errors + audit before/after (`never` PII); bulk all-or-nothing + lỗi từng item + limit + idempotency + audit; `map-config`; DTO tên enrich không N+1 (đếm query/không loop find) |
| Page size | Backend default vẫn 20 (không truyền size) và nhận `size=100` tường minh với >100 bản ghi: `total_items/total_pages` đúng; không fix cứng `size=100` trong service |
| Cấm | Không H2/in-memory mock DB; không DDL runtime; không migration thứ hai ngoài `V12.13.0` |

---

## 11. Điểm mở & lịch sử

- Điểm cần khách hàng xác nhận: có lưu `address` không (mặc định có, nullable), giới hạn lưới 100 kệ/2000 ô, có mở rộng 3 chiều dùng `grid_level` ngay không (mặc định 2D, `grid_level` để trống) — xem [SOL-S13-003](../../05_solutions/10_SOL-S13-003_inventory_feedback_solution.md) §6 và [ADR-S13-008](../../05_solutions/11_ADR-S13-008_map_grid_migration_and_third_party.md) §8.3.
- Chưa kiểm chứng: migration chưa chạy trên PostgreSQL thật, chưa có test result; Dev/QA thực thi sau gate DES.

### 11.1. Lịch sử phiên bản

| Phiên bản | Ngày | Owner | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-19 | `sdlc-architect` | Thiết kế migration `V12.13.0__inventory_feedback_columns.sql` (cột nullable warehouses/racks/bins + CHECK/unique/index), từ điển cột/entity/DTO, Entity Registry field list, RLS/tenant/grants, dữ liệu cũ fallback, backup/rollback thủ công, Redis, test PG thật | Draft — In Review (`Self-reviewed`; PM gate DES `TASK-774` phần 2 Pending; khách hàng/reviewer độc lập Pending) |
