# [DES-API-S13-004] Thiết Kế API Rework 5 — Vị Trí Kho, Map Config, Bulk Lưới Vị Trí, DTO Tên Enrichment & Refresh Token Additive

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint hoặc phạm vi | DES-API-S13-004 / Thiết kế API (Bước 06) / Sprint 13 — `sprint_13_plugin_inventory`, Rework 5 (2026-12-19); module `inventory` (`/api/v1/inventory/**`) + Core auth (`/api/v1/auth/refresh`) |
| Trạng thái / phiên bản / cập nhật | **Draft — In Review** (`Self-reviewed`; chờ PM gate DES `TASK-774` phần 2; khách hàng/reviewer độc lập Pending) / **0.1** / 2026-12-19 |
| Owner / reviewer | Solution Architect (`sdlc-architect`) / Self-reviewed; PM gate [TASK-774](../../07_items/TASK-774_pm_gate_conf_des_rework5.md) 0.1 Pending; khách hàng/reviewer độc lập Pending |
| Đầu vào | [CONF-S13-005](../../04_confirmation/05_CONF-S13-005_inventory_feedback_scope_and_ac.md) 0.1 · [HANDOFF-S13-REWORK5-ARCH](../../07_items/00_HANDOFF-S13-REWORK5-ARCH.md) 0.1 · [SOL-S13-003](../../05_solutions/10_SOL-S13-003_inventory_feedback_solution.md) 0.1 · [ADR-S13-008](../../05_solutions/11_ADR-S13-008_map_grid_migration_and_third_party.md) 0.1 · [ADR-S13-009](../../05_solutions/12_ADR-S13-009_session_refresh_sliding_rotation.md) 0.1 · [ADR-S13-010](../../05_solutions/13_ADR-S13-010_shared_ui_table_error_detail_page_size.md) 0.1 · [DES-DB-S13-004](../db/04_DES-DB-S13-004_inventory_feedback_db.md) 0.1 · [DES-ARCH-S13-003](../architecture/03_DES-ARCH-S13-003_inventory_feedback_architecture.md) 0.1 · [DES-UI-S13-003](../ui/03_DES-UI-S13-003_inventory_feedback_ui.md) 0.1 · [DES-API-S13-003](./03_DES-API-S13-003_inventory_rework4_api_delta.md) 0.3 (nền Rework 4) · [DES-API-S13-001](./01_DES-API-S13-001_inventory_api.md) 0.4 (nền) · [api_standards.md](../../../../../.agents/rules/api_standards.md) · [agent_architect.md](../../../../../.agents/rules/agent_architect.md) · code baseline `486e18f5` (chỉ đọc) |
| Đọc trước / đọc tiếp | Đọc trước: [api_standards.md](../../../../../.agents/rules/api_standards.md), [ADR-S13-008](../../05_solutions/11_ADR-S13-008_map_grid_migration_and_third_party.md), [ADR-S13-009](../../05_solutions/12_ADR-S13-009_session_refresh_sliding_rotation.md), [DES-DB-S13-004](../db/04_DES-DB-S13-004_inventory_feedback_db.md), `InventoryMasterDataResource.java`, `InventoryWorkspaceResource.java`, `MasterDataService.java`, `InventoryDtoEnricher.java`, `ReportService.java`, `AuthResource.java`, `AuthService.java`, `RefreshTokenResponse.java`, `InventoryResponseDtos.java`, `InventoryRequestDtos.java`, `InventoryResponseKey.java`, `InventoryErrorCode.java`. Đọc tiếp: [DES-UI-S13-003](../ui/03_DES-UI-S13-003_inventory_feedback_ui.md), [TRACE-S13-001](../01_TRACE-S13-001_ac_traceability.md) 0.3 |

> Mọi thay đổi API trong tài liệu này là **additive** (trường mới optional, endpoint mới không phá contract cũ), tuân thủ 4 khuôn mẫu [api_standards.md](../../../../../.agents/rules/api_standards.md). Chưa triển khai/kiểm chứng runtime trong bước Architect.

---

## 1. Quy ước & bất biến hợp đồng

1. **4 khuôn mẫu bắt buộc:** Single `{success:true, code, message, params, data}`; Paginated `data:{items, page, size, total_items, total_pages}`; List `data:{items}`; Error `{success:false, code, message, params, errors:[{field, code, params}], timestamp}`. Không `content`/`total_elements`; không tiếng Việt trong `message`/`errors` (`message` tiếng Anh kỹ thuật, `params` dữ liệu thuần).
2. **Mã & enum:** `code` `UPPER_SNAKE_CASE`; mọi key payload dùng `InventoryResponseKey` + `InventoryResponseKey.Json` (compile-time constant cho `@JsonProperty`); DTO `record` định kiểu trong `InventoryResponseDtos`/`InventoryRequestDtos`/`RefreshTokenResponse` (không `Map<String,Object>` cho payload trả về); enum Java ↔ TypeScript 1-1 khi có enum mới (Rework 5 không thêm enum trạng thái mới).
3. **Tenant & quyền:** tenant lấy từ token đã xác thực (`guard.tenantId()`, `InventoryTx.run`); không nhận `tenant_id` từ client; mọi query/mutation dưới RLS `public` + `openerp_app`; `@RequirePermission` là lớp chặn cuối; module tắt → 403 `MODULE_DISABLED_FOR_TENANT` (`params.module="inventory"`) từ Core/module guard hiện có; thiếu quyền → 403 `IAM_PERMISSION_DENIED_FUNCTIONAL` (`params.permission`) theo `PermissionEnforcementFilter`/guard hiện hành (inventory error mapping giữ `INV_FORBIDDEN`/`IAM_*` như code hiện có — không đổi hành vi).
4. **Không nội bộ REST/gRPC/Kafka:** không thêm endpoint `/internal/**` hay gọi chéo module; mọi xử lý in-process trong module/Core.
5. **Không `size=100` cứng backend:** mọi list endpoint giữ `@DefaultValue("20")`, `DEFAULT_PAGE_SIZE=20`, `MAX_PAGE_SIZE=200` (`InventorySupport.java`:18-32). UI gửi `size` tường minh (mặc định 100). Service không fix cứng `size=100`; nạp đầy đủ dùng phân trang/`pageThrough`.
6. **Không hardcode URL frontend/tile/geocoder:** cấu hình qua `@ConfigProperty` (`application.properties`/env), trả qua API `map-config`; `openerp.frontend.url` giữ nguyên cách dùng hiện có.

---

## 2. Nhóm A — Vị trí kho trên bản đồ (warehouse location)

### 2.1. Quyết định endpoint (không thêm `/location`)

**Chọn:** mở rộng additive `POST /api/v1/inventory/warehouses`, `PUT /api/v1/inventory/warehouses/{id}`, `WarehouseDto`; **không** tạo `PATCH /warehouses/{id}/location`.

Lý do: (1) form create/edit lưu 1 nút → 1 request atomic trong 1 transaction/audit (tránh PUT + PATCH rời lỗi nửa vời); (2) `UpdateWarehouseRequest` hiện partial-update theo field non-null nên không thể biểu diễn “xóa tọa độ” nếu không thêm cờ `clear_location`; (3) giảm endpoint/permission/audit/test; (4) additive hoàn toàn với client cũ (không gửi field mới vẫn hợp lệ).

### 2.2. Request DTO (`InventoryRequestDtos.java`)

```java
// Additive fields (null/vắng với client cũ)
public record CreateWarehouseRequest(
    String code, String name, String nameEn, UUID branchId,
    String warehouseType, String binMode, Boolean allowNegativeStock, Boolean requireQc,
    JsonNode customFieldsData, String formVersion,
    BigDecimal latitude, BigDecimal longitude, String address) {}

public record UpdateWarehouseRequest(
    String name, String nameEn, UUID branchId, Boolean requireQc, Boolean allowNegativeStock,
    JsonNode customFieldsData, String formVersion,
    BigDecimal latitude, BigDecimal longitude, String address, Boolean clearLocation) {}
```

Semantics:

| Trường hợp body | Kết quả vị trí | Validation |
| :--- | :--- | :--- |
| POST không gửi `latitude/longitude/address` | Kho tạo không vị trí (`NULL`) | Hợp lệ |
| POST có đủ `latitude` + `longitude`, `address` tùy chọn | Lưu cặp + address | `lat ∈ [-90,90]`, `lng ∈ [-180,180]`, `address <=512` (trim? giữ nguyên chuỗi người dùng nhập, cắt khoảng trắng đầu/cuối; rỗng → null) |
| POST chỉ một trong hai tọa độ | 400 | field `latitude`/`longitude` `INV_COORDINATES_PAIR_REQUIRED` params `{missing:"latitude"|"longitude"}` |
| POST có `address` nhưng không có cặp tọa độ | 400 | field `address` `INV_COORDINATES_PAIR_REQUIRED` params `{missing:"latitude,longitude"}` |
| PUT không gửi `latitude/longitude/clear_location` (và không đổi address) | Giữ nguyên vị trí hiện có | — |
| PUT `clear_location=true` (không gửi tọa độ) | `latitude=null, longitude=null, address=null` | Không đồng thời gửi `latitude`/`longitude` hoặc `address` non-null → nếu gửi → 400 field `clear_location` `INV_VALIDATION_REQUIRED` params `{conflict:"coordinates"}` |
| PUT gửi đủ cặp `latitude` + `longitude` (`address` tùy chọn/null) | Ghi đè cặp; `address` nếu non-null ghi mới, nếu null/vắng giữ address hiện tại? **Chốt:** khi gửi cặp tọa độ mới, `address` null/vắng → giữ address hiện tại nếu vị trí cũ có; muốn xóa address dùng `clear_location=true` rồi lưu lại cặp mới (hoặc gửi `address` chuỗi rỗng `""` → lưu `null`? Chốt đơn giản: `address` rỗng/blank normalize thành `null` và ghi `null`, tức gửi `""` để xóa; gửi vắng `address` giữ nguyên) | Ngoài miền → 400 field `INV_COORDINATES_OUT_OF_RANGE` params `{min,max,value}`; address >512 → `INV_ADDRESS_TOO_LONG` params `{max:512}` |
| PUT chỉ một trong hai tọa độ | 400 | `INV_COORDINATES_PAIR_REQUIRED` field thiếu |
| PUT gửi `address` non-null không kèm cặp tọa độ, kho hiện có tọa độ | Chỉ cập nhật `address` (giữ cặp hiện có) | address <=512 |
| PUT gửi `address` non-null không kèm cặp tọa độ, kho chưa có tọa độ | 400 | field `address` `INV_COORDINATES_PAIR_REQUIRED` params `{missing:"latitude,longitude"}` |

- Format tọa độ: `BigDecimal` nhận tối đa 6 chữ số thập phân; service `setScale(6, RoundingMode.HALF_UP)` (hoặc reject >6 chữ số? Chốt: **trim/scale 6** chấp nhận số hợp lệ, giữ NUMERIC(9,6); nếu client gửi >6 chữ số → làm tròn 6 theo HALF_UP, ghi rõ trong UI placeholder/extra; giá trị null rõ ràng).
- `latitude`/`longitude` không gửi khác với gửi `null` trong Java record: cả hai đều `null` → “không cung cấp” (không thể phân biệt trên JSON nếu không có cờ; nhờ `clear_location` để xóa). Ghi rõ trong contract.
- Audit: `MasterDataService.createWarehouse`/`updateWarehouse` thêm `latitude`, `longitude`, `address` vào `after`/`warehouseAuditMap` (before/after; null khi clear); audit action/entity giữ `WAREHOUSE/CREATE|UPDATE`.
- `WarehouseDto` (additive, `@JsonInclude(NON_NULL)`):
  ```java
  @JsonProperty(Json.LATITUDE) BigDecimal latitude,
  @JsonProperty(Json.LONGITUDE) BigDecimal longitude,
  @JsonProperty(Json.ADDRESS) String address
  ```
  `warehouseDtos` map từ entity; không đổi field cũ.

### 2.3. Ví dụ hợp đồng

Request tạo kho có vị trí:
```json
POST /api/v1/inventory/warehouses
{
  "code": "KHO-HN",
  "name": "Kho Hà Nội",
  "warehouse_type": "PHYSICAL",
  "bin_mode": "FULL_TREE",
  "latitude": 21.027764,
  "longitude": 105.834160,
  "address": "Số 1 Đại Cồ Việt, Hà Nội"
}
```
Response 201 (Single):
```json
{
  "success": true,
  "code": "INV_WAREHOUSE_CREATED",
  "message": "Warehouse created successfully.",
  "params": {},
  "data": {
    "id": "…uuid…",
    "code": "KHO-HN",
    "name": "Kho Hà Nội",
    "warehouse_type": "PHYSICAL",
    "bin_mode": "FULL_TREE",
    "is_active": true,
    "latitude": 21.027764,
    "longitude": 105.834160,
    "address": "Số 1 Đại Cồ Việt, Hà Nội"
  }
}
```
Request xóa vị trí (PUT):
```json
PUT /api/v1/inventory/warehouses/{id}
{ "clear_location": true }
```
Response lỗi validate cặp (400, khuôn mẫu 4):
```json
{
  "success": false,
  "code": "INV_COORDINATES_PAIR_REQUIRED",
  "message": "Latitude and longitude must be provided together.",
  "params": { "missing": "longitude" },
  "errors": [
    {
      "field": "longitude",
      "code": "INV_COORDINATES_PAIR_REQUIRED",
      "params": { "missing": "longitude" }
    }
  ],
  "timestamp": "2026-12-19T10:30:00Z"
}
```

---

## 3. Nhóm B — Map Config endpoint

### 3.1. `GET /api/v1/inventory/workspace/map-config`

| Thuộc tính | Giá trị |
| :--- | :--- |
| Method/path | `GET /api/v1/inventory/workspace/map-config` |
| Auth/permission | Bearer tenant token + `X-Session-Id`; `@RequirePermission("inventory:warehouse:read")`; module active; tenant context |
| Response | Single `INV_MAP_CONFIG_SUCCESS` (HTTP 200) |
| Side effects | Không; không audit (cấu hình đọc) |
| Tenant data | Không chứa dữ liệu tenant; chỉ config có thể cấu hình global từ env/application.properties |

Response DTO `MapConfigDto` (record, snake_case):
```json
{
  "success": true,
  "code": "INV_MAP_CONFIG_SUCCESS",
  "message": "Map configuration retrieved successfully.",
  "params": {},
  "data": {
    "tile_url_template": "https://tile.openstreetmap.org/{z}/{x}/{y}.png",
    "tile_attribution": "© OpenStreetMap contributors",
    "tile_attribution_url": "https://www.openstreetmap.org/copyright",
    "max_zoom": 19,
    "geocoder_url": "https://nominatim.openstreetmap.org/search",
    "geocoder_enabled": true
  }
}
```
- Backend đọc `@ConfigProperty` (xem DES-ARCH §7.1); `tile_url_template`/`geocoder_url` có thể null/rỗng nếu cấu hình tắt (`geocoder_enabled=false`); frontend không hardcode thay thế; nếu endpoint lỗi → UI tự fallback nhập tay.
- Additive `ResponseKey`: `TILE_URL_TEMPLATE("tile_url_template")`, `TILE_ATTRIBUTION("tile_attribution")`, `TILE_ATTRIBUTION_URL("tile_attribution_url")`, `MAX_ZOOM("max_zoom")`, `GEOCODER_URL("geocoder_url")`, `GEOCODER_ENABLED("geocoder_enabled")` (thêm `Json` constants tương ứng).

---

## 4. Nhóm C — Chuẩn hóa API vị trí lẻ & bulk grid

### 4.1. Các endpoint hiện có (mở rộng additive)

| Endpoint | Permission | Thay đổi Rework 5 |
| :--- | :--- | :--- |
| `GET /api/v1/inventory/warehouses` | `inventory:warehouse:read` | `WarehouseDto` thêm `latitude/longitude/address`; giữ `page/size` default 20, `@DefaultValue("20")`; không đổi query/filter |
| `GET /api/v1/inventory/warehouses/{id}` | `inventory:warehouse:read` | `WarehouseDto` thêm 3 field trên |
| `POST /api/v1/inventory/warehouses` | `inventory:warehouse:manage` | Request/DTO thêm `latitude/longitude/address`; audit after thêm 3 key; response code `INV_WAREHOUSE_CREATED` giữ |
| `PUT /api/v1/inventory/warehouses/{id}` | `inventory:warehouse:manage` | Request thêm `latitude/longitude/address/clear_location`; audit before/after thêm 3 key; response `INV_WAREHOUSE_UPDATED` giữ |
| `PATCH /api/v1/inventory/warehouses/{id}/status` | `inventory:warehouse:manage` | Không đổi |
| `GET /api/v1/inventory/warehouses/{id}/zones` | `inventory:warehouse:read` | `ZoneDto` giữ nguyên (List); không đổi |
| `POST /api/v1/inventory/warehouses/{id}/zones` | `inventory:warehouse:manage` | **Chuẩn hóa:** đọc JSON body `CreateZoneRequest{code,name,sort_order}` (ưu tiên); nếu body null/thiếu thì fallback query params `code/name/sort_order` như cũ; response `INV_ZONE_CREATED` giữ |
| `GET /api/v1/inventory/warehouses/{id}/racks` | `inventory:warehouse:read` | `RackDto` thêm `sort_order`, `grid_row`, `name` (name đã có); List; không đổi query `zone_id` |
| `POST /api/v1/inventory/zones/{id}/racks` | `inventory:warehouse:manage` | `CreateRackRequest` thêm optional `grid_row` (1..1000); validate `grid_row` dương; response `INV_RACK_CREATED` giữ |
| `GET /api/v1/inventory/warehouses/{id}/bins` | `inventory:warehouse:read` | `BinDto` thêm `zone_name`, `rack_name`, `is_active`, `grid_row`, `grid_col`, `grid_level`; giữ `page/size` default 20/MAX 200, filter `zone_id/rack_id/is_frozen`; UI lưới dùng `pageThrough` `size=200` |
| `POST /api/v1/inventory/warehouses/{id}/bins` | `inventory:warehouse:manage` | `CreateBinRequest` thêm optional `grid_row/grid_col/grid_level` (validate như D6; nếu gửi cặp phải đủ; cần `zone_id`/`rack_id` khớp); DTO response thêm field như `BinDto`; `INV_BIN_CREATED` giữ |
| `PATCH /api/v1/inventory/bins/{id}/freeze` | `inventory:warehouse:manage` | Không đổi (`INV_BIN_FREEZE_UPDATED`); audit reason bắt buộc giữ |
| `PATCH /api/v1/inventory/bins/{id}/default` | `inventory:warehouse:manage` | Không đổi (`INV_BIN_DEFAULT_UPDATED`); vẫn chỉ 1 default/kho |

- Không thêm API xóa bin/rack/zone trong R5 (không xóa cứng bin có tồn).
- `listBins`/`listRacks`/`listZones` service giữ logic hiện có; `binDtos` enrich thêm `zone_name/rack_name` theo batch map (không N+1).

### 4.2. Bulk Location API — `POST /api/v1/inventory/warehouses/{warehouseId}/locations/bulk`

| Thuộc tính | Giá trị |
| :--- | :--- |
| Method/path | `POST /api/v1/inventory/warehouses/{warehouseId}/locations/bulk` |
| Auth/permission | Tenant token + `X-Session-Id`; `@RequirePermission("inventory:warehouse:manage")`; `guard.requireWarehouse(tenantId, warehouseId)` (404/403 như hiện hành) |
| Transaction | `tx.run(tenantId, ...)` một transaction JTA; all-or-nothing |
| Response | HTTP 201 Single `INV_LOCATION_BULK_CREATED` (replay idempotent trả HTTP 200 cùng code/data — chốt trong test) |
| Audit | Per entity: `WAREHOUSE_ZONE/CREATE` (nếu tạo khu), `WAREHOUSE_RACK/CREATE`, `WAREHOUSE_BIN/CREATE` (cùng `InventoryAuditTrail`) |
| Idempotency | `idempotency_key` bắt buộc; Redis `inv:bulk-loc:<tenantId>:<warehouseId>:<key>` TTL 24h lưu `{requestHash, response}`; cùng key + cùng hash → trả response đã lưu; khác hash → 409 `INV_IDEMPOTENCY_CONFLICT`; key chỉ lưu khi thành công; Redis lỗi/mất key → unique DB chặn trùng (409), không tạo trùng |

**Request DTO `BulkLocationRequest`** (`@JsonNaming(SnakeCaseStrategy)`):
```java
public record BulkLocationRequest(
    String idempotencyKey,
    UUID zoneId,
    BulkZoneRequest zone,
    List<BulkRackRequest> racks,
    List<BulkBinRequest> bins) {}

public record BulkZoneRequest(String code, String name, Integer sortOrder) {}

public record BulkRackRequest(String code, String name, Integer sortOrder, Integer gridRow) {}

public record BulkBinRequest(
    UUID rackId,          // kệ hiện có (một trong rack_id/rack_code)
    String rackCode,      // kệ vừa tạo trong racks[] cùng request
    String code,
    String name,
    Integer gridRow,      // bắt buộc khi tạo lưới (cặp với grid_col)
    Integer gridCol,
    Integer gridLevel) {} // optional, R5 null
```

Request JSON ví dụ:
```json
{
  "idempotency_key": "6f1c4f0e-5b1a-4f1b-9c1d-2a7b9f0e8c11",
  "zone": { "code": "A", "name": "Khu A", "sort_order": 0 },
  "racks": [
    { "code": "R01", "name": "Kệ 01", "sort_order": 1, "grid_row": 1 },
    { "code": "R02", "name": "Kệ 02", "sort_order": 2, "grid_row": 2 }
  ],
  "bins": [
    { "rack_code": "R01", "code": "A-R01-01", "name": "Khu A - Kệ 01 - Ô 01", "grid_row": 1, "grid_col": 1 },
    { "rack_code": "R01", "code": "A-R01-02", "name": "Khu A - Kệ 01 - Ô 02", "grid_row": 1, "grid_col": 2 }
  ]
}
```
(Thực tế UI sinh đủ `bins` cho tất cả kệ × cột; ví dụ rút gọn.)

**Validation & errors (all-or-nothing, không persist nếu có bất kỳ lỗi):**

| Điều kiện | HTTP | `code` (top-level) | `errors[]` |
| :--- | :---: | :--- | :--- |
| `idempotency_key` thiếu/rỗng/>120 | 400 | `INV_VALIDATION_REQUIRED` / `INV_VALIDATION_MAX_LENGTH` | field `idempotency_key` |
| Cả `zone_id` và `zone` cùng null hoặc cùng có | 400 | `INV_VALIDATION_REQUIRED` | field `zone` params `{conflict:"zone"}` (nếu cùng có) |
| `racks` rỗng và `bins` rỗng | 400 | `INV_VALIDATION_REQUIRED` | field `racks` |
| `racks.size > 100` hoặc `bins.size > 2000` | 400 | `INV_LOCATION_BULK_LIMIT_EXCEEDED` | field `racks`/`bins`, params `{max_racks:100, max_bins:2000}` |
| Code rỗng/>64 (zone/rack/bin) | 400 | `INV_VALIDATION_REQUIRED` / `INV_VALIDATION_MAX_LENGTH` | field `zone.code`, `racks[i].code`, `bins[i].code`; params `{max:64}` |
| `name` >255 (cột DB) | 400 | `INV_VALIDATION_MAX_LENGTH` | field tương ứng |
| `grid_row/grid_col/grid_level` <1 hoặc thiếu cặp row/col (bin) | 400 | `INV_VALIDATION_REQUIRED` / `INV_COORDINATES_OUT_OF_RANGE`? → dùng `INV_VALIDATION_REQUIRED` params `{min:1}` cho giá trị <1; field `bins[i].grid_row`/`grid_col`/`grid_level` | |
| Bin thiếu cả `rack_id` và `rack_code` | 400 | `INV_VALIDATION_REQUIRED` | field `bins[i].rack_code` |
| `rack_id`/`rack_code` không tồn tại/không thuộc khu-kho; zone không thuộc warehouse | 400/404 | `INV_RACK_WAREHOUSE_MISMATCH` / `INV_ZONE_WAREHOUSE_MISMATCH` / `INV_ZONE_NOT_FOUND` / `INV_RACK_NOT_FOUND`? → dùng code sẵn có `INV_ZONE_NOT_FOUND`/`INV_ZONE_WAREHOUSE_MISMATCH`/`INV_RACK_WAREHOUSE_MISMATCH`/`INV_RACK_ZONE_MISMATCH`; field item | |
| `grid_row` của bin lệch `rack.grid_row` (khi rack có `grid_row`) | 400 | `INV_VALIDATION_REQUIRED` | field `bins[i].grid_row` params `{expected_rack_row:...}` |
| Trùng zone code/mã rack/mã bin trong request hoặc DB hiện có | 409 | `INV_ZONE_CODE_EXISTS` / `INV_RACK_CODE_EXISTS` / `INV_BIN_CODE_EXISTS` | field `zone.code`/`racks[i].code`/`bins[i].code`, params `{code}` |
| Trùng vị trí lưới (rack hoặc bin) trong request/DB | 409 | `INV_LOCATION_GRID_POSITION_DUPLICATE` | field `racks[i].grid_row`/`bins[i].grid_col`, params `{grid_row, grid_col, grid_level, zone_code}` |
| `idempotency_key` đã dùng với payload khác | 409 | `INV_IDEMPOTENCY_CONFLICT` | `errors: []`, params `{idempotency_key}` |
| Thiếu quyền | 403 | `IAM_PERMISSION_DENIED_FUNCTIONAL` (`params.permission`) | (theo filter hiện hành) |
| Module tắt | 403 | `MODULE_DISABLED_FOR_TENANT` | params `{module:"inventory"}` |
| Warehouse không thuộc tenant | 404 | `INV_WAREHOUSE_NOT_FOUND` / 403 như guard hiện hành | |

- `errors[]` tối đa **50** phần tử (nếu nhiều hơn, `errors` chứa 50 lỗi đầu, `params` top-level có `total_errors`); field dùng đường dẫn JSON: `zone.code`, `racks[2].code`, `bins[10].grid_col`...; mỗi lỗi 1 phần tử; `params` không chứa tiếng Việt.
- **Không tạo dở dang:** validate toàn bộ trước khi `persist`; nếu exception giữa chừng transaction rollback toàn bộ (JTA); không cắt im lặng.
- **Response DTO `BulkLocationResultDto`:**
```java
@JsonInclude(NON_NULL)
public record BulkLocationResultDto(
    @JsonProperty(Json.ZONE) ZoneDto zone,
    @JsonProperty(Json.RACKS) List<RackDto> racks,
    @JsonProperty(Json.RACKS_CREATED) int racksCreated,
    @JsonProperty(Json.BINS_CREATED) int binsCreated) {}
```
Response 201:
```json
{
  "success": true,
  "code": "INV_LOCATION_BULK_CREATED",
  "message": "Location grid created successfully.",
  "params": {},
  "data": {
    "zone": { "id": "…", "code": "A", "name": "Khu A", "sort_order": 0 },
    "racks": [
      { "id": "…", "zone_id": "…", "code": "R01", "name": "Kệ 01", "sort_order": 1, "grid_row": 1 }
    ],
    "racks_created": 2,
    "bins_created": 40
  }
}
```
- UI tải lưới sau lưu bằng `GET /warehouses/{id}/bins?zone_id=<zoneId>&page=0&size=200` lặp `page` tới `total_pages` (`pageThrough`, không cắt im lặng; nếu `total_items > 10000` hiển thị lỗi i18n `inventory.location.grid.too_large` thay vì tải tiếp vô hạn).
- Idempotency replay: trả 200 với cùng `code`/`data` đã cache; test kiểm không tăng bản ghi/audit.
- Không dùng UUID client cho entity: server sinh UUID `zone/rack/bin`; `idempotency_key` chỉ là khóa idempotency, không ghi vào cột entity.

---

## 5. Nhóm D — DTO enrichment tên (mã + tên) & endpoint đọc

### 5.1. Trường bổ sung (additive, `@JsonInclude(NON_NULL)`)

| DTO | Trường hiện có liên quan | Trường thêm mới | Nguồn enrich (bản ghi tenant) |
| :--- | :--- | :--- | :--- |
| `WarehouseDto` | `code, name, branch_code, branch_name` | `latitude, longitude, address` | Entity `Warehouse` trực tiếp |
| `BinDto` | `code, name (fallback code), zone_code, rack_code` | `zone_name, rack_name, is_active, grid_row, grid_col, grid_level` | Zone/Rack entity batch map (`zoneMap`, `rackMap`), `b.zoneId/b.rackId` null-safe |
| `RackDto` | `id, zone_id, code, name` | `sort_order, grid_row` | Entity `WarehouseRack` trực tiếp |
| `ZoneDto` | `id, code, name, sort_order` | (không thêm bắt buộc) | — |
| `StockBalanceDto` | `warehouse_code, bin_code, sku_code, sku_name, lot_no` | `warehouse_name, bin_name` | `warehouseIds`/`binIds` batch map hiện có trong `balanceDtos` (thêm lấy `wh.name`, `bin.name/name fallback code`) |
| `SerialDto` | `sku_code, sku_name, current_warehouse_code` | `current_warehouse_name` | `wh.name` (map hiện có trong `serialDtos`) |
| `StockCardEntryDto` | `voucher_no, movement_type, qty_delta...` | `sku_code, sku_name, warehouse_code, warehouse_name, bin_code, bin_name, lot_no` | `InventoryDtoEnricher.stockCardDtos(tenantId, ledgerRows, cost)` batch map theo `skuIds/warehouseIds/binIds/lotIds` của page; `ReportService.stockCard` gọi enricher (không N+1) |
| `AgingRowDto` | `sku_id, lot_id, sku_code, lot_no, on_hand_qty, bucket` | `sku_name` (và `warehouse_code`? chốt: chỉ `sku_name` + giữ nguyên) | `skuMap` đã có trong `ReportService.aging` |
| `TransferDiscrepancyDto` | `sku_id, sku_code, lot_no...` | `sku_name` | `skuMap` đã có trong `discrepancyDtos` |
| `PickingSuggestionDto` | `sku_code, sku_name, lot_no, bin_code` | `bin_name` | `binMap` đã có trong `enrichSuggestions` |
| `ScanMatchDto` | `sku_code, sku_name, lot_no, serial_no, bin_code, warehouse_code` | `warehouse_name, bin_name` | `InventoryWorkspaceService.scan` batch map; nếu chưa map → bổ sung map theo kết quả scan |
| `VoucherDto` | `warehouse_code, from/to_warehouse_code/name` | `warehouse_name` | `warehouseDtos`/`warehouseMap` hiện có trong `voucherDtos` (kho đơn của receipt/issue) |
| `VoucherLineDto` | `sku_name, bin_code, lot_no, uom_code` | `bin_name` | `binMap` batch trong `voucherDtos`/lines enrich |
| `StocktakeLineDto` | `sku_name, bin_code, lot_no` | `bin_name` | `binMap` batch trong `StocktakeService`/enricher (nếu đã có map) |
| `AuditLogDto` | `actor` (name), `entity_type` | — (không thêm cột DTO; UI map `entity_type` sang i18n `inventory.entity.*`) | Không đổi |

- **Enrichment không N+1:** dùng `warehousesById`, `binsById`, `skusById`, `lotsById` hiện có trong `InventoryDtoEnricher`; thêm `stockCardDtos` batch theo page (1 query bảng cho mỗi loại id tối đa 5 truy vấn/page, không truy vấn trong vòng lặp); `ReportService.aging` dùng `skuMap` sẵn có; `discrepancyDtos` dùng `skuMap` sẵn có; `enrichSuggestions` dùng `binMap` sẵn có. Test đếm query/kiểm code review; `tenantId` luôn điều kiện trong mọi find.
- **Fallback tên rỗng:** backend có thể trả null/rỗng; UI fallback mã theo [ADR-S13-010](../../05_solutions/13_ADR-S13-010_shared_ui_table_error_detail_page_size.md) D5; không trả UUID làm tên.
- **ResponseKey/Json mới:** `LATITUDE("latitude")`, `LONGITUDE("longitude")`, `ADDRESS("address")`, `CLEAR_LOCATION("clear_location")`, `GRID_ROW("grid_row")`, `GRID_COL("grid_col")`, `GRID_LEVEL("grid_level")`, `ZONE_NAME("zone_name")`, `RACK_NAME("rack_name")`, `BIN_NAME("bin_name")`, `CURRENT_WAREHOUSE_NAME("current_warehouse_name")`, `ZONE("zone")`, `RACKS("racks")`, `RACKS_CREATED("racks_created")`, `BINS_CREATED("bins_created")`, `TILE_URL_TEMPLATE("tile_url_template")`, `TILE_ATTRIBUTION("tile_attribution")`, `TILE_ATTRIBUTION_URL("tile_attribution_url")`, `MAX_ZOOM("max_zoom")`, `GEOCODER_URL("geocoder_url")`, `GEOCODER_ENABLED("geocoder_enabled")`, `IDEMPOTENCY_KEY` (đã có), `MAX_RACKS("max_racks")`, `MAX_BINS("max_bins")`, `TOTAL_ERRORS("total_errors")`, `EXPECTED_RACK_ROW("expected_rack_row")` (nếu dùng params). Kiểm tra không trùng với enum hiện có (`InventoryResponseKey.java` đã có `WAREHOUSE_NAME`, `SKU_NAME`, `BIN_CODE`, `ZONE_CODE`, `RACK_CODE`, `SORT_ORDER_NAME`, `ZONE_ID_NAME`...) và bổ sung **đồng thời** constant trong `InventoryResponseKey.Json` (annotation `@JsonProperty` yêu cầu compile-time constant).

---

## 6. Nhóm E — Auth/session API additive (chi tiết ADR-S13-009)

### 6.1. `POST /api/v1/auth/refresh` (giữ path/request)

| Thuộc tính | Giá trị |
| :--- | :--- |
| Method/path | `POST /api/v1/auth/refresh` (public auth endpoint, không cần access token; hiện không nhận Authorization cũ) |
| Request | `{ "refresh_token": "<jwt>" }` (không đổi) |
| Response 200 | Single `AUTH_TOKEN_REFRESH_SUCCESS`: `data` gồm `access_token`, `expires_in`, **additive** `refresh_token`, `refresh_expires_in`, `session_id` |
| Response 401 | `AUTH_REFRESH_TOKEN_INVALID_OR_REVOKED` (khuôn mẫu 4; không phân biệt lý do cụ thể token/session/reuse) |
| Side effects | Xoay vòng refresh token (nếu hợp lệ), cập nhật Redis `SessionInfo`/TTL sliding; thu hồi session khi reuse; log cảnh báo không chứa token |
| Tenant | Theo session/token đã xác thực; không nhận tenant từ body |

Response 200 ví dụ:
```json
{
  "success": true,
  "code": "AUTH_TOKEN_REFRESH_SUCCESS",
  "message": "Access token refreshed successfully.",
  "params": {},
  "data": {
    "access_token": "<jwt access 15m>",
    "expires_in": 900,
    "refresh_token": "<jwt refresh mới>",
    "refresh_expires_in": 604800,
    "session_id": "<sessionId>"
  }
}
```
- `RefreshTokenResponse` record thêm `@JsonProperty("refresh_token") String refreshToken`, `@JsonProperty("refresh_expires_in") Integer refreshExpiresIn`, `@JsonProperty("session_id") String sessionId` (dùng `@JsonInclude(NON_NULL)`? `AuthResource` envelope đã bọc; field null có thể bỏ qua nếu muốn; chốt trả đủ khi rotation bật, `refresh_expires_in` = giây còn lại tới `absoluteExpiresAt`, `session_id` = session hiện tại).
- `login`/`select-tenant`/`2fa/verify-login` giữ nguyên request/response (refresh token bên trong JWT dùng absolute exp + jti/gen; `expires_in` access lấy từ config); `logout` giữ nguyên (revoke session + blacklist access jti).
- TTL config: xem DES-ARCH §7.1 (`openerp.auth.*`); `AuthResource` không còn hằng `ACCESS_TOKEN_TTL_SECONDS=900` tĩnh cho `expires_in` — dùng service/config.
- Error contract giữ 4 khuôn mẫu; không thêm error code auth.

---

## 7. ErrorCode & i18n code additions

| Mã mới (`InventoryErrorCode`) | HTTP | Ngữ cảnh | Field mẫu | `params` | Key i18n thêm |
| :--- | :---: | :--- | :--- | :--- | :--- |
| `INV_COORDINATES_PAIR_REQUIRED` | 400 | Thiếu một/đủ cặp tọa độ hoặc address không có tọa độ | `latitude`/`longitude`/`address` | `{missing}` |
| `INV_COORDINATES_OUT_OF_RANGE` | 400 | Tọa độ ngoài miền/không hợp lệ | `latitude`/`longitude` | `{min,max,value}` |
| `INV_ADDRESS_TOO_LONG` | 400 | address >512 ký tự | `address` | `{max:512}` |
| `INV_VALIDATION_MAX_LENGTH` | 400 | Chuỗi vượt độ dài cột (code 64, name 255, idempotency_key 120) | field tương ứng | `{max}` |
| `INV_LOCATION_BULK_LIMIT_EXCEEDED` | 400 | Vượt racks>100/bins>2000 | `racks`/`bins` | `{max_racks,max_bins}` |
| `INV_LOCATION_GRID_POSITION_DUPLICATE` | 409 | Trùng vị trí lưới rack/bin | `racks[i].grid_row`/`bins[i].grid_col` | `{grid_row,grid_col,grid_level,zone_code}` |
| `INV_IDEMPOTENCY_CONFLICT` | 409 | Cùng `idempotency_key` khác payload | `null` (top-level) | `{idempotency_key}` |
| `INV_MAP_CONFIG_SUCCESS` (success) | 200 | Map config | — | — |
| `INV_LOCATION_BULK_CREATED` (success) | 201 | Bulk grid tạo thành công/replay | — | — |

- Mã hiện có tái dùng: `INV_ZONE_CODE_EXISTS`, `INV_RACK_CODE_EXISTS`, `INV_BIN_CODE_EXISTS`, `INV_ZONE_NOT_FOUND`, `INV_ZONE_WAREHOUSE_MISMATCH`, `INV_RACK_WAREHOUSE_MISMATCH`, `INV_RACK_ZONE_MISMATCH`, `INV_WAREHOUSE_NOT_FOUND`, `INV_WAREHOUSE_CREATED/UPDATED/GET_SUCCESS/LIST_SUCCESS`, `INV_BIN_*`, `INV_ZONE_CREATED`, `INV_RACK_CREATED`.
- Thêm key i18n cho mọi mã mới vào **đầy đủ** file parity (`plugins/inventory/web/src/i18n/{vi,en}.json` → sync `src/frontend/web/public/i18n-inventory/{vi,en}.json`; backend resource `plugins/inventory/src/main/resources/META-INF/resources/i18n/{vi,en}.json`); namespace hiện hành `inventory.error.<CODE>`; message EN kỹ thuật ở backend, không tiếng Việt trong `errors`.

---

## 8. Bảng tổng hợp endpoint Rework 5

| Method | Path | Permission | Template | Success code | Ghi chú |
| :--- | :--- | :--- | :--- | :--- | :--- |
| POST | `/api/v1/inventory/warehouses` | `inventory:warehouse:manage` | Single 201 | `INV_WAREHOUSE_CREATED` | + `latitude/longitude/address` optional |
| PUT | `/api/v1/inventory/warehouses/{id}` | `inventory:warehouse:manage` | Single 200 | `INV_WAREHOUSE_UPDATED` | + `latitude/longitude/address/clear_location` |
| GET | `/api/v1/inventory/warehouses` | `inventory:warehouse:read` | Paginated | `INV_WAREHOUSE_LIST_SUCCESS` | DTO +3 field; default size 20 giữ |
| GET | `/api/v1/inventory/warehouses/{id}` | `inventory:warehouse:read` | Single | `INV_WAREHOUSE_GET_SUCCESS` | DTO +3 field |
| GET | `/api/v1/inventory/workspace/map-config` | `inventory:warehouse:read` | Single | `INV_MAP_CONFIG_SUCCESS` | Mới; config env |
| POST | `/api/v1/inventory/warehouses/{id}/locations/bulk` | `inventory:warehouse:manage` | Single 201 (replay 200) | `INV_LOCATION_BULK_CREATED` | Mới; all-or-nothing + idempotency |
| POST | `/api/v1/inventory/warehouses/{id}/zones` | `inventory:warehouse:manage` | Single 201 | `INV_ZONE_CREATED` | JSON body ưu tiên, fallback query |
| GET | `/api/v1/inventory/warehouses/{id}/zones` | `inventory:warehouse:read` | List | `INV_WAREHOUSE_GET_SUCCESS` | Giữ |
| GET | `/api/v1/inventory/warehouses/{id}/racks` | `inventory:warehouse:read` | List | `INV_RACK_LIST_SUCCESS` | DTO +`sort_order`,`grid_row` |
| POST | `/api/v1/inventory/zones/{id}/racks` | `inventory:warehouse:manage` | Single 201 | `INV_RACK_CREATED` | + `grid_row` optional |
| GET | `/api/v1/inventory/warehouses/{id}/bins` | `inventory:warehouse:read` | Paginated | `INV_BIN_LIST_SUCCESS` | DTO +names/grid/is_active; default 20 giữ |
| POST | `/api/v1/inventory/warehouses/{id}/bins` | `inventory:warehouse:manage` | Single 201 | `INV_BIN_CREATED` | + grid fields optional |
| PATCH | `/api/v1/inventory/bins/{id}/freeze` | `inventory:warehouse:manage` | Single | `INV_BIN_FREEZE_UPDATED` | Giữ |
| PATCH | `/api/v1/inventory/bins/{id}/default` | `inventory:warehouse:manage` | Single | `INV_BIN_DEFAULT_UPDATED` | Giữ |
| GET | `/api/v1/inventory/stock-balances` | `inventory:stock:read` | Paginated | `INV_BALANCE_LIST_SUCCESS` | DTO + `warehouse_name`, `bin_name` |
| GET | `/api/v1/inventory/serials` | `inventory:sku:read` | Paginated | `INV_SERIAL_LIST_SUCCESS` | DTO + `current_warehouse_name` |
| GET | `/api/v1/inventory/stock-card` | `inventory:stock:read` | Paginated | `INV_STOCK_CARD_SUCCESS` | DTO + tên/mã |
| GET | `/api/v1/inventory/reports/xnt` | `inventory:stock:read` | Paginated | `INV_XNT_REPORT_SUCCESS` | đã có `sku_name`; giữ |
| GET | `/api/v1/inventory/reports/aging` | `inventory:stock:read` | Paginated | `INV_AGING_REPORT_SUCCESS` | DTO + `sku_name` |
| GET | `/api/v1/inventory/transfers/{id}/discrepancies` (và list liên quan) | `inventory:voucher:read` | Single/List/Paginated theo endpoint hiện có | `INV_TRANSFER_DISCREPANCIES_SUCCESS` | DTO + `sku_name` |
| GET | `/api/v1/inventory/issues/{id}/picking-suggestions` | `inventory:voucher:read` | List | `INV_PICKING_SUGGESTIONS_SUCCESS` | DTO + `bin_name` |
| GET | `/api/v1/inventory/scan` | `inventory:stock:read` | Single | `INV_SCAN_SUCCESS` | `ScanMatchDto` + `warehouse_name`, `bin_name` |
| POST | `/api/v1/auth/refresh` | Public (refresh token JWT) | Single | `AUTH_TOKEN_REFRESH_SUCCESS` | + `refresh_token`, `refresh_expires_in`, `session_id` |

Không đổi path/method/request/response cũ khác; không thêm endpoint nội bộ; không đổi `PATCH /warehouses/{id}/status`, auth khác.

---

## 9. Danh sách file backend dự kiến sửa/tạo

| File | Thay đổi |
| :--- | :--- |
| `src/backend/src/main/resources/db/migration/V12.13.0__inventory_feedback_columns.sql` | Mới — xem DES-DB-S13-004 |
| `src/backend/src/main/resources/application.properties` | Thêm `openerp.inventory.map.*`, `openerp.auth.*`, `inventory.bulk-location.idempotency-ttl-seconds` |
| `plugins/inventory/src/main/java/.../entity/Warehouse.java` | + `latitude`, `longitude`, `address`; cập nhật `@RegisterEntity.fields` |
| `plugins/inventory/src/main/java/.../entity/WarehouseRack.java` | + `gridRow`; cập nhật fields |
| `plugins/inventory/src/main/java/.../entity/WarehouseBin.java` | + `gridRow`, `gridCol`, `gridLevel`; cập nhật fields |
| `plugins/inventory/src/main/java/.../dto/InventoryRequestDtos.java` | + field location warehouse; `CreateZoneRequest` dùng; `BulkLocationRequest`, `BulkZoneRequest`, `BulkRackRequest`, `BulkBinRequest`; `CreateRackRequest`/`CreateBinRequest` + grid fields |
| `plugins/inventory/src/main/java/.../dto/InventoryResponseDtos.java` | + `WarehouseDto` location; `RackDto` sort/grid; `BinDto` names/grid/is_active; `StockBalanceDto`, `SerialDto`, `StockCardEntryDto`, `AgingRowDto`, `TransferDiscrepancyDto`, `PickingSuggestionDto`, `ScanMatchDto`, `VoucherDto`, `VoucherLineDto`, `StocktakeLineDto`; + `MapConfigDto`, `BulkLocationResultDto` |
| `plugins/inventory/src/main/java/.../api/InventoryResponseKey.java` | + enum + `Json` constants mục §5 |
| `plugins/inventory/src/main/java/.../api/InventoryErrorCode.java` | + 7 error code + 2 success code mục §7 |
| `plugins/inventory/src/main/java/.../service/MasterDataService.java` | Location validation/clear/audit; createZone JSON/query; createRack/createBin grid validation; `listBins`/`binDtos` enrich names |
| `plugins/inventory/src/main/java/.../service/LocationGridService.java` (mới) | Bulk validate/all-or-nothing/persist/audit/idempotency Redis |
| `plugins/inventory/src/main/java/.../service/InventoryLocationGridIdempotency.java` (mới, tên Dev chốt) | Redis get/put hash/response TTL; không log token |
| `plugins/inventory/src/main/java/.../service/InventoryDtoEnricher.java` | + `stockCardDtos`; names cho balance/serial/bin/rack/suggestion/discrepancy/scan/voucher/line |
| `plugins/inventory/src/main/java/.../service/ReportService.java` | `stockCard` dùng enricher; `aging` + `skuName`; không N+1 |
| `plugins/inventory/src/main/java/.../resource/InventoryMasterDataResource.java` | POST/PUT warehouse DTO; `createZone` body/query; `locations/bulk` endpoint; giữ `@DefaultValue("20")` |
| `plugins/inventory/src/main/java/.../resource/InventoryWorkspaceResource.java` | + `GET /workspace/map-config` (`@RequirePermission("inventory:warehouse:read")`); scan enrich names |
| `plugins/inventory/src/main/java/.../service/InventoryWorkspaceService.java` (nếu có) | Enrich `ScanMatchDto` names; map config không cần tenant data |
| `plugins/inventory/src/main/java/.../service/StocktakeService.java` / `TransferService.java` / `IssueService.java` | Chỉ nếu nơi tạo DTO cần truyền tên bổ sung (binName/skuName); ưu tiên enricher |
| `src/backend/src/main/java/.../core/security/JwtTokenService.java`, `SessionManager.java` | Theo ADR-S13-009 |
| `src/backend/src/main/java/.../modules/iam/service/AuthService.java`, `resource/AuthResource.java`, `dto/response/RefreshTokenResponse.java` | Theo ADR-S13-009 (refresh additive, TTL config) |
| `plugins/inventory/src/main/resources/META-INF/resources/i18n/{vi,en}.json` | Key lỗi/thành công mới parity |
| Test | `plugins/inventory/src/test/.../InventoryWarehouseLocationTest.java`, `InventoryLocationBulkTest.java`, `InventoryDtoNameEnrichmentTest.java`, `InventoryPageSizeContractTest.java` (nếu tách), `src/backend/src/test/.../modules/iam/.../AuthSessionRotationTest.java` |

---

## 10. Kiểm chứng & test plan (PostgreSQL + Redis thật, không H2)

- **RestAssured + JUnit 5** trên PostgreSQL thật đã Flyway migrate `V12.13.0` + Redis thật (dùng `InventoryApiTestBase`/`TestDb` hiện có, không mock DB cho luồng chính):
  - Warehouse location: POST/PUT có/không tọa độ, clear_location, conflict clear+tọa độ, thiếu cặp, ngoài miền, address dài, rounding 6 số, address-only khi có/chưa có tọa độ; response 4 khuôn mẫu; audit before/after; 403 thiếu `warehouse:manage`; module tắt; RLS 2 tenant; `GET /workspace/map-config` (env override test profile).
  - Bulk: khu mới + khu hiện có; trùng mã trong request/DB; trùng vị trí lưới; bin lệch rack.grid_row; rack/zone thuộc kho; limit `racks=101`/`bins=2001` → `INV_LOCATION_BULK_LIMIT_EXCEEDED`, không tạo gì; empty; >50 lỗi → cắt 50 + `total_errors`; idempotency replay cùng key cùng hash (không nhân đôi, cùng response); cùng key khác hash → 409 `INV_IDEMPOTENCY_CONFLICT`; xóa key Redis rồi retry → 409 trùng, không nhân đôi; 403; tenant cô lập; audit per entity; `GET /bins` pageThrough.
  - `createZone` body JSON và fallback query params; rack/bin grid fields; DTO names.
  - DTO enrichment: `stock-balances`, `serials`, `stock-card`, `reports/aging`, discrepancy, suggestions, scan, voucher/line, stocktake line trả tên đúng; fallback tên rỗng; không N+1 (đếm query hoặc kiểm code không loop find).
  - Page size: API không truyền size vẫn 20; `size=100` với >100 rows trả `items.size=100`, `total_items`, `total_pages` đúng; `size>200` bị clamp theo `MAX_PAGE_SIZE` (hành vi hiện có, không đổi).
  - Auth session: theo ADR-S13-009 §5.1 (TTL config, sliding, absolute, rotation, grace replay, reuse revoke, logout, session cũ, tenant/user).
- **Browser QA** (không `.spec.ts`): map/fallback offline, lưới, mã+tên, lỗi/không shift, footer/100, nav/home, mobile; ảnh E2E trong một `TR-S13-001` canonical (`TASK-781`).

---

## 11. Điểm mở & lịch sử

- Chờ PM/khách hàng: xác nhận `address` nullable được lưu; limit 100/2000; TTL phiên; provider map (xem SOL §6); xác nhận 2 endpoint mới (`/workspace/map-config`, `/locations/bulk`) trong gate DES.
- Chưa kiểm chứng: tất cả endpoint/DTO/migration/Redis chỉ là thiết kế; Dev triển khai sau gate DES `TASK-774` phần 2.

### 11.1. Lịch sử phiên bản

| Phiên bản | Ngày | Owner | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-19 | `sdlc-architect` | Thiết kế contract API Rework 5: warehouse location qua POST/PUT, map-config, bulk grid all-or-nothing + idempotency Redis, chuẩn hóa createZone, DTO tên enrich, refresh token additive, ResponseKey/ErrorCode mới, endpoint table, file backend & test plan PG/Redis thật | Draft — In Review (`Self-reviewed`; PM gate DES `TASK-774` phần 2 Pending; khách hàng/reviewer độc lập Pending) |
