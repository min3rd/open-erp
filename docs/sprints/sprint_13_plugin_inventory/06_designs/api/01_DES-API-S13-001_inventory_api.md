# [DES-API-S13-001] API Contract `plugins/inventory`

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | DES-API-S13-001 / Thiết kế API (Bước 06) / Sprint 13 |
| Trạng thái / phiên bản / cập nhật | Design Ready — In Review (`Self-reviewed`; chờ PM/khách hàng) / 0.2 / 2026-12-15 |
| Owner / reviewer | Solution Architect (`sdlc-architect`) / Self-reviewed (gate độc lập `Pending`) |
| Đầu vào | [SOL-S13-001](../../05_solutions/01_SOL-S13-001_inventory_solution.md) 0.1 · [ADR-S13-002](../../05_solutions/03_ADR-S13-002_ledger_and_concurrency.md) 0.1 · [ADR-S13-003](../../05_solutions/04_ADR-S13-003_cross_plugin_and_printing.md) 0.1 · [DES-DB-S13-001](../db/01_DES-DB-S13-001_inventory_schema.md) 0.1 · [api_standards.md](../../../../../.agents/rules/api_standards.md) · [CONF-S13-001](../../04_confirmation/01_CONF-S13-001_sprint_13_scope_and_ac.md) 1.0 (`AC-17`) |
| Đọc trước / đọc tiếp | DES-DB-S13-001 / [DES-UI-S13-001](../ui/01_DES-UI-S13-001_inventory_ui.md) |

---

## 1. Quy Ước Bất Biến (`api_standards.md`)

- **Runtime Base Path**: `/api/v1/plugins/runtime/inventory/api/v1/inventory/...` qua Core `PluginRuntimeGatewayResource`. Đường dẫn nội bộ plugin: `/api/v1/inventory/...`.
- **Auth/tenant**: JWT Bearer; `@RequirePermission` trên Resource; tenant từ `guard.context().tenantId()` (SDK `TenantContext`), **không** có tham số `tenantId` trên endpoint nào. `warehouse_ids` scope kiểm tra trong guard.
- **4 khuôn mẫu** (dùng nguyên SDK `ApiResponse`/`PagedData`/`ListData`/`ApiErrorResponse`):
  1. Single `{ success:true, code, message, params, data }` (data `null` khi không có payload).
  2. Paginated `{ success:true, code, message, params, data:{ items, page, size, total_items, total_pages } }` — page 0-indexed.
  3. List `{ success:true, code, message, params, data:{ items } }`.
  4. Error `{ success:false, code, message, params, errors:[{ field, code, params }], timestamp }`.
- **Cấm**: `Map<String,Object>` trả về; string literal cho key (dùng `InventoryResponseKey` + `InventoryResponseKey.Json` cho `@JsonProperty`); text tiếng Việt trong `errors`/`message` (message là tiếng Anh kỹ thuật/log). Mọi DTO là `record` Java.
- **Side effect**: endpoint ghi sổ đều đi qua `InventoryPostingService` (xem §8); mutation trả `code` success cụ thể và phát outbox event.

---

## 2. Danh Mục Endpoint

Ký hiệu: **S** = Single, **P** = Paginated, **L** = List. `tenant source` luôn = `TenantContext` JWT (viết tắt `JWT`). Mọi endpoint có tiền tố `/api/v1/plugins/runtime/inventory`.

### 2.1. Master Data — Warehouse / Bin / SKU / UoM / Lot / Serial

| Method & Path | Quyền | Request / Query | Archetype & `code` | Lỗi chính |
| :--- | :--- | :--- | :--- | :--- |
| `GET /api/v1/inventory/warehouses` | `inventory:warehouse:read` | `branch_id?, q?, status?, page, size, sort` | P `INV_WAREHOUSE_LIST_SUCCESS` | — |
| `GET /api/v1/inventory/warehouses/{id}` | `inventory:warehouse:read` | — | S `INV_WAREHOUSE_GET_SUCCESS` | `INV_WAREHOUSE_NOT_FOUND`, `INV_WAREHOUSE_FORBIDDEN` |
| `POST /api/v1/inventory/warehouses` | `inventory:warehouse:manage` | `CreateWarehouseRequest` | S `INV_WAREHOUSE_CREATED` | `INV_WAREHOUSE_CODE_EXISTS`, `INV_BRANCH_INVALID` |
| `PUT /api/v1/inventory/warehouses/{id}` | `inventory:warehouse:manage` | `UpdateWarehouseRequest` | S `INV_WAREHOUSE_UPDATED` | `INV_WAREHOUSE_IMMUTABLE_POLICY` (SoD) |
| `PATCH /api/v1/inventory/warehouses/{id}/status` | `inventory:warehouse:manage` | `{ status: ACTIVE\|INACTIVE }` | S `INV_WAREHOUSE_STATUS_UPDATED` | `INV_WAREHOUSE_HAS_STOCK` (EC-09) |
| `GET /api/v1/inventory/warehouses/{id}/bins` | `inventory:warehouse:read` | `zone_id?, rack_id?, is_frozen?, page, size` | P `INV_BIN_LIST_SUCCESS` | — |
| `POST /api/v1/inventory/warehouses/{id}/zones` | `inventory:warehouse:manage` | `{ code, name, sort_order }` | S `INV_ZONE_CREATED` | `INV_ZONE_CODE_EXISTS` |
| `POST /api/v1/inventory/zones/{id}/racks` | `inventory:warehouse:manage` | `{ code, name }` | S `INV_RACK_CREATED` | `INV_RACK_CODE_EXISTS` |
| `POST /api/v1/inventory/warehouses/{id}/bins` | `inventory:warehouse:manage` | `{ zone_id?, rack_id?, code, name }` | S `INV_BIN_CREATED` | `INV_BIN_CODE_EXISTS` |
| `PATCH /api/v1/inventory/bins/{id}/freeze` | `inventory:warehouse:manage` | `{ frozen: boolean, reason }` | S `INV_BIN_FREEZE_UPDATED` | `INV_BIN_NOT_FOUND` |
| `GET /api/v1/inventory/skus` | `inventory:sku:read` | `category_id?, tracking_mode?, q?, page, size, sort` | P `INV_SKU_LIST_SUCCESS` | — |
| `GET /api/v1/inventory/skus/{id}` | `inventory:sku:read` | — | S `INV_SKU_GET_SUCCESS` | `INV_SKU_NOT_FOUND` |
| `POST /api/v1/inventory/skus` | `inventory:sku:manage` | `CreateSkuRequest` (sku_code, base_uom_id, uoms[], tracking_mode, min/max/safety, custom_fields_data, form_version) | S `INV_SKU_CREATED` | `INV_SKU_CODE_EXISTS`, `INV_UOM_CONVERSION_MISSING` |
| `PUT /api/v1/inventory/skus/{id}` | `inventory:sku:manage` | `UpdateSkuRequest` | S `INV_SKU_UPDATED` | `INV_SKU_TRACKING_IMMUTABLE` (BR-W03) |
| `PATCH /api/v1/inventory/skus/{id}/status` | `inventory:sku:manage` | `{ status }` | S `INV_SKU_STATUS_UPDATED` | `INV_SKU_HAS_STOCK` |
| `GET /api/v1/inventory/skus/{id}/uoms` | `inventory:sku:read` | — | L `INV_SKU_UOM_LIST_SUCCESS` | — |
| `POST /api/v1/inventory/skus/{id}/uoms` | `inventory:sku:manage` | `{ uom_id, conversion_factor, barcode, is_base }` | S `INV_SKU_UOM_CREATED` | `INV_UOM_DUPLICATE`, `INV_BASE_UOM_CONFLICT` |
| `GET /api/v1/inventory/lots` | `inventory:sku:read` | `sku_id?, expiry_before?, qc_status?, page, size` | P `INV_LOT_LIST_SUCCESS` | — |
| `POST /api/v1/inventory/lots/{id}/qc-hold` | `inventory:sku:manage` | `{ hold: boolean, reason }` | S `INV_LOT_QC_HOLD_UPDATED` | `INV_LOT_NOT_FOUND` |
| `GET /api/v1/inventory/serials` | `inventory:sku:read` | `sku_id?, status?, serial_no?, page, size` | P `INV_SERIAL_LIST_SUCCESS` | — |

### 2.2. Tồn Kho 5 Chỉ Số & Thẻ Kho / XNT / Aging

| Method & Path | Quyền | Request / Query | Archetype & `code` | Lỗi chính |
| :--- | :--- | :--- | :--- | :--- |
| `GET /api/v1/inventory/stock-balances` | `inventory:stock:read` | `warehouse_id?, sku_id?, lot_id?, view=by-sku\|by-lot\|by-serial, below_min?, near_expiry?, page, size, sort` | P `INV_BALANCE_LIST_SUCCESS` | — |
| `GET /api/v1/inventory/stock-balances/available` | `inventory:stock:read` | `warehouse_id, sku_id, lot_id?` | S `INV_AVAILABLE_GET_SUCCESS` | `INV_WAREHOUSE_FORBIDDEN` |
| `GET /api/v1/inventory/stock-card` | `inventory:stock:read` | `sku_id, warehouse_id?, lot_id?, from?, to?, page, size` | P `INV_STOCK_CARD_SUCCESS` | — |
| `GET /api/v1/inventory/reports/xnt` | `inventory:stock:read` | `from, to, warehouse_id?, branch_id?, category_id?, sku_id?, lot_id?, page, size` | P `INV_XNT_REPORT_SUCCESS` | `INV_DATE_RANGE_INVALID` |
| `GET /api/v1/inventory/reports/xnt/export` | `inventory:stock:read` | cùng bộ lọc + `format=csv\|xlsx` | Binary stream (headers `Content-Disposition`, `X-Content-Type-Options: nosniff`) | `INV_EXPORT_TOO_LARGE` |
| `GET /api/v1/inventory/reports/aging` | `inventory:stock:read` | `warehouse_id?, bucket?, page, size` | P `INV_AGING_REPORT_SUCCESS` | — |

> Khi caller thiếu `inventory:cost:view`, DTO mapper **loại bỏ** `unit_cost`/`stock_value` khỏi mọi response (kể cả `stock-card`, `xnt`, `export`) — trả 200, không lỗi.

### 2.3. Giữ Hàng & Concurrency

| Method & Path | Quyền | Request / Query | Archetype & `code` | Lỗi chính |
| :--- | :--- | :--- | :--- | :--- |
| `GET /api/v1/inventory/reservations` | `inventory:reservation:manage` | `status?, reference_type?, reference_id?, warehouse_id?, page, size` | P `INV_RESERVATION_LIST_SUCCESS` | — |
| `GET /api/v1/inventory/reservations/{id}` | `inventory:reservation:manage` | — | S `INV_RESERVATION_GET_SUCCESS` | `INV_RESERVATION_NOT_FOUND` |
| `POST /api/v1/inventory/reservations` | `inventory:reservation:manage` | `CreateReservationRequest { warehouse_id, lines:[{sku_id,qty,uom_id,lot_id?}], reference_type/code/id, hold_expires_at?, idempotency_key }` | S `INV_RESERVATION_CREATED` | `ERR_INSUFFICIENT_AVAILABLE_STOCK`, `INV_WAREHOUSE_FORBIDDEN`, `INV_SERIAL_RESERVE_BLOCKED` |
| `POST /api/v1/inventory/reservations/{id}/release` | `inventory:reservation:manage` | `{ qty?, reason }` | S `INV_RESERVATION_RELEASED` | `INV_RESERVATION_NOT_FOUND`, `INV_RESERVATION_ALREADY_CONSUMED` |
| `POST /api/v1/inventory/reservations/{id}/cancel` | `inventory:reservation:manage` | `{ reason }` | S `INV_RESERVATION_CANCELLED` | `INV_RESERVATION_ALREADY_CONSUMED` |

### 2.4. Nhập Kho (Receipt), QC, Backorder

| Method & Path | Quyền | Request / Query | Archetype & `code` | Lỗi chính |
| :--- | :--- | :--- | :--- | :--- |
| `GET /api/v1/inventory/receipts` | `inventory:voucher:read` | `status?, voucher_type?, warehouse_id?, from?, to?, page, size, sort` | P `INV_RECEIPT_LIST_SUCCESS` | — |
| `GET /api/v1/inventory/receipts/{id}` | `inventory:voucher:read` | — | S `INV_RECEIPT_GET_SUCCESS` | `INV_VOUCHER_NOT_FOUND` |
| `POST /api/v1/inventory/receipts` | `inventory:voucher:manage` | `CreateReceiptRequest { voucher_type, warehouse_id, lines:[{sku_id,uom_id,expected_qty,unit_cost?,lot_no?,expiry_date?,serial_ids?}], reference_*, custom_fields_data, form_version }` | S `INV_RECEIPT_CREATED` | `ERR_WAREHOUSE_INVALID`, `INV_SERIAL_DUPLICATE`, `INV_FORM_VERSION_MISSING` |
| `POST /api/v1/inventory/receipts/{id}/submit` | `inventory:voucher:manage` | `{}` | S `INV_RECEIPT_SUBMITTED` | `INV_VOUCHER_INVALID_STATE` |
| `POST /api/v1/inventory/receipts/{id}/receive` | `inventory:voucher:post` | `ReceiveRequest { lines:[{line_id, actual_qty, lot_no?, expiry_date?, serial_ids?, bin_id?}], partial_action=BACKORDER\|COMPLETE_SHORT, idempotency_key }` | S `INV_RECEIPT_POSTED` | `INV_QC_REQUIRED`, `INV_LOT_EXPIRED`, `ERR_PERIOD_CLOSED` |
| `POST /api/v1/inventory/receipts/{id}/qc` | `inventory:voucher:post` | `{ line_id, pass_qty, fail_qty, inspector_id, attachments[] }` | S `INV_QC_RECORDED` | `INV_QC_SUM_MISMATCH` |

### 2.5. Xuất Kho (Issue), Picking

| Method & Path | Quyền | Request / Query | Archetype & `code` | Lỗi chính |
| :--- | :--- | :--- | :--- | :--- |
| `GET /api/v1/inventory/issues` | `inventory:voucher:read` | `status?, voucher_type?, warehouse_id?, page, size` | P `INV_ISSUE_LIST_SUCCESS` | — |
| `GET /api/v1/inventory/issues/{id}` | `inventory:voucher:read` | — | S `INV_ISSUE_GET_SUCCESS` | `INV_VOUCHER_NOT_FOUND` |
| `POST /api/v1/inventory/issues` | `inventory:voucher:manage` | `CreateIssueRequest { voucher_type, from_warehouse_id, employee_id?, department_id?, lines:[{sku_id,uom_id,qty,lot_id?,serial_ids?,bin_id?}], reservation_id?, reference_* }` | S `INV_ISSUE_CREATED` | `INV_RESERVATION_NOT_FOUND`, `INV_EMPLOYEE_INVALID` |
| `GET /api/v1/inventory/issues/{id}/picking-suggestions` | `inventory:voucher:read` | `strategy=FEFO\|FIFO\|SERIAL` | L `INV_PICKING_SUGGESTIONS_SUCCESS` | `INV_LOT_EXPIRED` |
| `POST /api/v1/inventory/issues/{id}/pick` | `inventory:voucher:post` | `{ lines:[{line_id, picked_qty, lot_id?, serial_ids?, bin_id?}], idempotency_key }` | S `INV_ISSUE_PICKED` | `ERR_INSUFFICIENT_AVAILABLE_STOCK`, `ERR_NEGATIVE_STOCK_BLOCKED`, `ERR_SERIAL_NOT_IN_STOCK`, `ERR_SERIAL_WRONG_WAREHOUSE` |
| `POST /api/v1/inventory/issues/{id}/post` | `inventory:voucher:post` | `{}` | S `INV_ISSUE_POSTED` | `ERR_PERIOD_CLOSED`, `SOD_VIOLATION` |

### 2.6. Chuyển Kho 1 & 2 Bước

| Method & Path | Quyền | Request / Query | Archetype & `code` | Lỗi chính |
| :--- | :--- | :--- | :--- | :--- |
| `GET /api/v1/inventory/transfers` | `inventory:voucher:read` | `direction=incoming\|outgoing, status=IN_TRANSIT..., page, size` | P `INV_TRANSFER_LIST_SUCCESS` | — |
| `POST /api/v1/inventory/transfers` | `inventory:voucher:manage` | `CreateTransferRequest { from_warehouse_id, to_warehouse_id, mode=ONE_STEP\|TWO_STEP, lines:[...] }` | S `INV_TRANSFER_CREATED` | `INV_SAME_WAREHOUSE_ONE_STEP`, `INV_WAREHOUSE_FORBIDDEN` |
| `POST /api/v1/inventory/transfers/{id}/dispatch` | `inventory:voucher:post` | `{ lines:[{line_id, lot_id?, serial_ids?}], idempotency_key }` | S `INV_TRANSFER_DISPATCHED` | `ERR_INSUFFICIENT_AVAILABLE_STOCK`, `ERR_PERIOD_CLOSED` |
| `POST /api/v1/inventory/transfers/{id}/receive` | `inventory:voucher:post` | `{ lines:[{line_id, received_qty, damaged_qty?, reason_code?}], idempotency_key }` | S `INV_TRANSFER_RECEIVED` | `INV_TRANSIT_NOT_FOUND`, `INV_DISCREPANCY_REQUIRED` |
| `POST /api/v1/inventory/transfers/{id}/resolve-discrepancy` | `inventory:voucher:approve` | `{ line_id, resolution=DISPOSED\|COMPENSATED, reason }` | S `INV_DISCREPANCY_RESOLVED` | `SOD_VIOLATION`, `INV_TRANSIT_NOT_ZERO` |

### 2.7. Kiểm Kê (Stocktake / Blind Count)

| Method & Path | Quyền | Request / Query | Archetype & `code` | Lỗi chính |
| :--- | :--- | :--- | :--- | :--- |
| `GET /api/v1/inventory/stocktakes` | `inventory:voucher:read` | `status?, warehouse_id?, page, size` | P `INV_STOCKTAKE_LIST_SUCCESS` | — |
| `POST /api/v1/inventory/stocktakes` | `inventory:stocktake:manage` | `CreateStocktakeRequest { warehouse_id, scope_type, bin_ids?, category_ids?, blind_count, employee_ids[], freeze_bins }` | S `INV_STOCKTAKE_CREATED` | `INV_WAREHOUSE_FORBIDDEN` |
| `POST /api/v1/inventory/stocktakes/{id}/start` | `inventory:stocktake:manage` | `{}` — chụp `snapshot_at`, `system_qty` | S `INV_STOCKTAKE_STARTED` | `INV_STOCKTAKE_INVALID_STATE` |
| `GET /api/v1/inventory/stocktakes/{id}/lines` | `inventory:stocktake:manage` | `page, size` — **bỏ field `system_qty`/`variance` khi blind & COUNTING** | P `INV_STOCKTAKE_LINES_SUCCESS` | `INV_STOCKTAKE_NOT_FOUND` |
| `POST /api/v1/inventory/stocktakes/{id}/counts` | `inventory:stocktake:manage` | `{ lines:[{line_id, counted_qty}], idempotency_key }` | S `INV_STOCKTAKE_COUNT_SAVED` | `INV_STOCKTAKE_NOT_COUNTING` |
| `POST /api/v1/inventory/stocktakes/{id}/review` | `inventory:stocktake:manage` | `{}` → `REVIEWING`, lộ `system_qty`/`variance` | S `INV_STOCKTAKE_REVIEWED` | `INV_STOCKTAKE_INVALID_STATE` |
| `POST /api/v1/inventory/stocktakes/{id}/approve` | `inventory:voucher:approve` | `{ threshold_check?: boolean }` | S `INV_STOCKTAKE_POSTED` | `SOD_VIOLATION`, `INV_VARIANCE_THRESHOLD`, `ERR_PERIOD_CLOSED` |

### 2.8. Đảo Chứng Từ & Khóa Kỳ

| Method & Path | Quyền | Request / Query | Archetype & `code` | Lỗi chính |
| :--- | :--- | :--- | :--- | :--- |
| `GET /api/v1/inventory/vouchers` | `inventory:voucher:read` | `type?, status?, posting_from?, posting_to?, page, size` | P `INV_VOUCHER_LIST_SUCCESS` | — |
| `GET /api/v1/inventory/vouchers/{id}` | `inventory:voucher:read` | — | S `INV_VOUCHER_GET_SUCCESS` | `INV_VOUCHER_NOT_FOUND` |
| `POST /api/v1/inventory/vouchers/{id}/reverse` | `inventory:voucher:approve` | `{ reason, posting_at }` | S `INV_VOUCHER_REVERSED` | `INV_VOUCHER_IMMUTABLE`, `ERR_REVERSAL_WOULD_NEGATIVE`, `ERR_PERIOD_CLOSED`, `SOD_VIOLATION` |
| `GET /api/v1/inventory/period-locks` | `inventory:period:manage` | `page, size` | P `INV_PERIOD_LIST_SUCCESS` | — |
| `POST /api/v1/inventory/period-locks` | `inventory:period:manage` | `{ period_month, closed_until }` | S `INV_PERIOD_CLOSED` | `INV_PERIOD_OVERLAP` |
| `POST /api/v1/inventory/period-locks/{id}/unlock` | `inventory:period:manage` | `{ reason, checker_user_id }` | S `INV_PERIOD_UNLOCKED` | `SOD_VIOLATION`, `INV_PERIOD_UNLOCK_REASON_REQUIRED` |

### 2.9. Audit & Lineage / Config

| Method & Path | Quyền | Request / Query | Archetype & `code` | Lỗi chính |
| :--- | :--- | :--- | :--- | :--- |
| `GET /api/v1/inventory/audit` | `inventory:audit:read` | `entity_type?, entity_id?, auditTab=approval\|diff\|lineage, page, size` | P `INV_AUDIT_LIST_SUCCESS` | — |
| `GET /api/v1/inventory/audit/{entityType}/{entityId}` | `inventory:audit:read` | — | S `INV_AUDIT_GET_SUCCESS` | `INV_AUDIT_NOT_FOUND` |
| `GET /api/v1/inventory/config` | `inventory:config:manage` | — | S `INV_CONFIG_GET_SUCCESS` | — |
| `PUT /api/v1/inventory/config` | `inventory:config:manage` | `{ costing_method, allow_negative_default, require_qc_default, near_expiry_days[], stale_transit_days }` | S `INV_CONFIG_UPDATED` | `SOD_VIOLATION` (đổi costing/tracking) |
| `GET /api/v1/inventory/plugin-manifest` | `inventory:config:manage` | — | S `INV_PLUGIN_MANIFEST_SUCCESS` | — |

> Biến thể P1 (đã thiết kế, không cam kết Sprint 13): `POST /vouchers/{id}/approve` (workflow callback), `POST /doc-output/render` (ủy thác S16), `GET /forms/resolve` (`plugins/form`). Xem SOL §6.2.

---

## 3. DTO record (Java, `@JsonProperty` từ `InventoryResponseKey.Json`)

Ví dụ đại diện; mọi DTO khác áp dụng cùng quy ước `record` + `@JsonProperty` constant (không `Map<String,Object>`).

```java
public record StockBalanceDto(
    @JsonProperty(InventoryResponseKey.Json.ID) UUID id,
    @JsonProperty(InventoryResponseKey.Json.WAREHOUSE_ID) UUID warehouseId,
    @JsonProperty(InventoryResponseKey.Json.BIN_ID) UUID binId,
    @JsonProperty(InventoryResponseKey.Json.SKU_ID) UUID skuId,
    @JsonProperty(InventoryResponseKey.Json.LOT_ID) UUID lotId,
    @JsonProperty(InventoryResponseKey.Json.ON_HAND_QTY) BigDecimal onHandQty,
    @JsonProperty(InventoryResponseKey.Json.RESERVED_QTY) BigDecimal reservedQty,
    @JsonProperty(InventoryResponseKey.Json.AVAILABLE_QTY) BigDecimal availableQty,
    @JsonProperty(InventoryResponseKey.Json.IN_TRANSIT_QTY) BigDecimal inTransitQty,
    @JsonProperty(InventoryResponseKey.Json.INCOMING_QTY) BigDecimal incomingQty,
    @JsonProperty(InventoryResponseKey.Json.UNIT_COST) BigDecimal unitCost,       // bỏ nếu thiếu cost view
    @JsonProperty(InventoryResponseKey.Json.STOCK_VALUE) BigDecimal stockValue    // bỏ nếu thiếu cost view
) {}

public record ReservationDto(
    @JsonProperty(InventoryResponseKey.Json.ID) UUID id,
    @JsonProperty(InventoryResponseKey.Json.RESERVATION_NO) String reservationNo,
    @JsonProperty(InventoryResponseKey.Json.STATUS) InventoryReservationStatus status,
    @JsonProperty(InventoryResponseKey.Json.QTY_REQUESTED) BigDecimal qtyRequested,
    @JsonProperty(InventoryResponseKey.Json.QTY_RELEASED) BigDecimal qtyReleased,
    @JsonProperty(InventoryResponseKey.Json.QTY_CONSUMED) BigDecimal qtyConsumed,
    @JsonProperty(InventoryResponseKey.Json.HOLD_EXPIRES_AT) Instant holdExpiresAt,
    @JsonProperty(InventoryResponseKey.Json.REFERENCE_TYPE) String referenceType,
    @JsonProperty(InventoryResponseKey.Json.REFERENCE_ID) UUID referenceId
) {}

public record VoucherDto(
    @JsonProperty(InventoryResponseKey.Json.ID) UUID id,
    @JsonProperty(InventoryResponseKey.Json.VOUCHER_NO) String voucherNo,
    @JsonProperty(InventoryResponseKey.Json.VOUCHER_TYPE) InventoryVoucherType voucherType,
    @JsonProperty(InventoryResponseKey.Json.STATUS) InventoryVoucherStatus status,
    @JsonProperty(InventoryResponseKey.Json.POSTING_AT) Instant postingAt,
    @JsonProperty(InventoryResponseKey.Json.FORM_VERSION) String formVersion,
    @JsonProperty(InventoryResponseKey.Json.CUSTOM_FIELDS_DATA) JsonNode customFieldsData
) {}

// Request DTO ví dụ
public record CreateReservationLine(UUID skuId, BigDecimal qty, UUID uomId, UUID lotId) {}
public record CreateReservationRequest(UUID warehouseId, List<CreateReservationLine> lines,
        String referenceType, String referenceCode, UUID referenceId,
        Instant holdExpiresAt, String idempotencyKey) {}
```

`InventoryResponseKey` là enum (triển khai giống SDK `ResponseKey`) với `Json` interface constants. Mọi key payload (kể cả `errors[].field`) lấy từ enum này — cấm gõ chuỗi.

---

## 4. Bốn Khuôn Mẫu — Ví Dụ Cụ Thể

### 4.1. Single — `GET /stock-balances/available`

```json
{
  "success": true,
  "code": "INV_AVAILABLE_GET_SUCCESS",
  "message": "Available stock retrieved successfully.",
  "params": {},
  "data": {
    "warehouse_id": "b2c9a101-0000-4000-a000-000000000001",
    "sku_id": "b2c9a101-0000-4000-a000-000000000010",
    "on_hand_qty": 24.000000,
    "reserved_qty": 5.000000,
    "available_qty": 19.000000,
    "in_transit_qty": 0.000000,
    "incoming_qty": 10.000000
  }
}
```

### 4.2. Paginated — `GET /stock-balances?page=0&size=20`

```json
{
  "success": true,
  "code": "INV_BALANCE_LIST_SUCCESS",
  "message": "Stock balances retrieved successfully.",
  "params": {},
  "data": {
    "items": [ { "warehouse_id": "...", "sku_id": "...", "available_qty": 19.000000 } ],
    "page": 0,
    "size": 20,
    "total_items": 142,
    "total_pages": 8
  }
}
```

### 4.3. List — `GET /issues/{id}/picking-suggestions`

```json
{
  "success": true,
  "code": "INV_PICKING_SUGGESTIONS_SUCCESS",
  "message": "Picking suggestions retrieved successfully.",
  "params": {},
  "data": {
    "items": [ { "sku_id": "...", "lot_id": "...", "expiry_date": "2026-12-31", "bin_id": "...", "suggested_qty": 10.000000 } ]
  }
}
```

### 4.4. Error — reserve thiếu tồn (`AC-06`)

```json
{
  "success": false,
  "code": "ERR_INSUFFICIENT_AVAILABLE_STOCK",
  "message": "Available stock is less than the requested quantity.",
  "params": { "sku_id": "...", "warehouse_id": "...", "available": 0, "requested": 1 },
  "errors": [
    { "field": "lines[0].qty", "code": "ERR_INSUFFICIENT_AVAILABLE_STOCK", "params": { "available": 0, "requested": 1 } }
  ],
  "timestamp": "2026-12-15T10:30:00Z"
}
```

> `message` tiếng Anh kỹ thuật; mọi hiển thị tiếng Việt do Frontend tra i18n theo `code` + `params`. Không có chuỗi tiếng Việt trong envelope.

---

## 5. Enum Java ↔ TypeScript 1-1 (bắt buộc đồng bộ)

| Java enum (`com.vn9melody.openerp.plugins.inventory.api`) | Giá trị | TypeScript enum (`@shared/enums/inventory.enum.ts`) | i18n key mẫu |
| :--- | :--- | :--- | :--- |
| `InventoryWarehouseType` | PHYSICAL, QUARANTINE, VIRTUAL_TRANSIT, CONSIGNMENT | `InventoryWarehouseType` | `enum.inventory.warehouse_type.PHYSICAL` |
| `InventoryBinMode` | NONE, SIMPLE, FULL_TREE | `InventoryBinMode` | `enum.inventory.bin_mode.NONE` |
| `InventoryTrackingMode` | NONE, LOT_EXPIRY, SERIAL | `InventoryTrackingMode` | `enum.inventory.tracking_mode.LOT_EXPIRY` |
| `InventoryLotQcStatus` | PENDING, PASS, FAIL, BLOCKED, EXPIRED | `InventoryLotQcStatus` | `enum.inventory.lot_qc.PASS` |
| `InventorySerialStatus` | IN_STOCK, RESERVED, IN_TRANSIT, ISSUED, DISPOSED, RETURNED | `InventorySerialStatus` | `enum.inventory.serial_status.ISSUED` |
| `InventoryVoucherType` | PURCHASE_IN, RETURN_IN, TRANSFER_IN, OPENING_BALANCE, OTHER_IN, STOCKTAKE_GAIN, DELIVERY_OUT, INTERNAL_ISSUE, SUPPLIER_RETURN, DISPOSAL_OUT, TRANSFER_OUT, STOCKTAKE_LOSS, OTHER_OUT, REVERSAL | `InventoryVoucherType` | `enum.inventory.voucher_type.PURCHASE_IN` |
| `InventoryVoucherStatus` | DRAFT, PENDING_APPROVAL, REJECTED, READY_TO_RECEIVE, IN_QC, RECEIVING, PARTIAL_POSTED, READY_TO_DISPATCH, IN_TRANSIT, RECEIVED_WITH_DISCREPANCY, POSTED, REVERSED, CANCELLED | `InventoryVoucherStatus` | `enum.inventory.voucher_status.POSTED` |
| `InventoryMovementType` | RECEIPT, ISSUE, TRANSFER_OUT, TRANSFER_IN, RESERVATION, RESERVATION_RELEASE, STOCKTAKE_GAIN, STOCKTAKE_LOSS, REVERSAL, ADJUSTMENT | `InventoryMovementType` | `enum.inventory.movement_type.ISSUE` |
| `InventoryReservationStatus` | ACTIVE, PARTIAL, RELEASED, EXPIRED, CONSUMED | `InventoryReservationStatus` | `enum.inventory.reservation_status.ACTIVE` |
| `InventoryStocktakeStatus` | DRAFT, COUNTING, REVIEWING, PENDING_APPROVAL, POSTED, RECONCILED, CANCELLED | `InventoryStocktakeStatus` | `enum.inventory.stocktake_status.COUNTING` |
| `InventoryCostStatus` | PROVISIONAL, FINAL | `InventoryCostStatus` | `enum.inventory.cost_status.PROVISIONAL` |
| `InventoryDiscrepancyResolution` | OPEN, DISPOSED, COMPENSATED, CLEARED | `InventoryDiscrepancyResolution` | `enum.inventory.discrepancy.OPEN` |
| `InventoryAuditEvent` | CREATE, UPDATE, STATUS_CHANGE, POST, REVERSE, PERIOD_CLOSE, PERIOD_UNLOCK, QC, RESERVE, RELEASE | `InventoryAuditEvent` | `enum.inventory.audit_event.POST` |

> Không tạo enum variant riêng từng component; style dùng `ColorVariant/SizeVariant/ShapeVariant` (@shared). Enum inventory chỉ là domain value.

---

## 6. Bảng Mã Lỗi `UPPER_SNAKE_CASE` (`InventoryErrorCode`)

| `code` | HTTP | Ý nghĩa / `params` / `errors[].field` | AC |
| :--- | :---: | :--- | :--- |
| `ERR_INSUFFICIENT_AVAILABLE_STOCK` | 422 | `params:{sku_id,warehouse_id,available,requested}`; field `lines[i].qty` | AC-06, AC-09 |
| `ERR_NEGATIVE_STOCK_BLOCKED` | 422 | `params:{sku_id,warehouse_id,on_hand,requested}` | AC-09 |
| `ERR_PERIOD_CLOSED` | 422 | `params:{closed_until,posting_at,period_month}` | AC-13 |
| `SOD_VIOLATION` | 403 | `params:{actor_id,maker_id,checker_id,action}` | AC-21 |
| `ERR_VOUCHER_IMMUTABLE` | 409 | `params:{voucher_id,status}` | AC-12 |
| `ERR_REVERSAL_WOULD_NEGATIVE` | 422 | `params:{voucher_id,posting_at,first_negative_at}` | AC-12 |
| `ERR_VOUCHER_INVALID_STATE` | 409 | `params:{voucher_id,current_status,expected_status}` | AC-05 |
| `ERR_VOUCHER_NOT_FOUND` | 404 | `params:{voucher_id}` | AC-12 |
| `INV_WAREHOUSE_NOT_FOUND` | 404 | `params:{warehouse_id}` | AC-01 |
| `INV_WAREHOUSE_FORBIDDEN` | 403 | `params:{warehouse_id,scope}` | AC-01 |
| `INV_WAREHOUSE_CODE_EXISTS` | 409 | `field:code` | AC-03 |
| `INV_WAREHOUSE_HAS_STOCK` | 409 | `params:{on_hand,reserved,in_transit}` | EC-09 |
| `INV_BIN_NOT_FOUND` | 404 | `params:{bin_id}` | AC-03 |
| `INV_SKU_NOT_FOUND` | 404 | `params:{sku_id}` | AC-03 |
| `INV_SKU_CODE_EXISTS` | 409 | `field:sku_code` | AC-03 |
| `INV_SKU_TRACKING_IMMUTABLE` | 409 | `params:{sku_id,tracking_mode,on_hand}` | BR-W03 |
| `INV_SKU_HAS_STOCK` | 409 | `params:{sku_id,on_hand}` | EC-09 |
| `INV_UOM_CONVERSION_MISSING` | 422 | `field:uoms[].conversion_factor` | AC-03 |
| `INV_UOM_DUPLICATE` | 409 | `field:uom_id` | AC-03 |
| `INV_BASE_UOM_CONFLICT` | 409 | `field:is_base` | AC-03 |
| `INV_LOT_NOT_FOUND` | 404 | `params:{lot_id}` | AC-08 |
| `INV_LOT_EXPIRED` | 422 | `params:{lot_id,expiry_date}` | AC-08 |
| `INV_LOT_BLOCKED` | 422 | `params:{lot_id,qc_status}` | BR-W07 |
| `INV_SERIAL_DUPLICATE` | 409 | `field:serial_ids[]` | AC-08 |
| `ERR_SERIAL_NOT_IN_STOCK` | 422 | `params:{serial_no,warehouse_id,current_status}` | AC-08 |
| `ERR_SERIAL_WRONG_WAREHOUSE` | 422 | `params:{serial_no,expected_warehouse_id,actual_warehouse_id}` | AC-08 |
| `INV_SERIAL_RESERVE_BLOCKED` | 422 | `params:{sku_id}` (Serial luôn chặn âm) | AC-09 |
| `INV_RESERVATION_NOT_FOUND` | 404 | `params:{reservation_id}` | AC-07 |
| `INV_RESERVATION_EXPIRED` | 410 | `params:{reservation_id,hold_expires_at}` | AC-07 |
| `INV_RESERVATION_ALREADY_CONSUMED` | 409 | `params:{reservation_id}` | AC-07 |
| `INV_QC_REQUIRED` | 422 | `params:{sku_id,warehouse_id}` | AC-05 |
| `INV_QC_SUM_MISMATCH` | 422 | `params:{pass_qty,fail_qty,inspected_qty}` | AC-05 |
| `INV_DATE_RANGE_INVALID` | 400 | `field:from`/`to` | AC-15 |
| `INV_EXPORT_TOO_LARGE` | 413 | `params:{max_rows}` | AC-15 |
| `INV_TRANSIT_NOT_FOUND` | 404 | `params:{voucher_id}` | AC-10 |
| `INV_TRANSIT_NOT_ZERO` | 409 | `params:{voucher_id,in_transit_qty}` | AC-10 |
| `INV_DISCREPANCY_REQUIRED` | 422 | `params:{voucher_id,line_id}` | AC-10 |
| `INV_STOCKTAKE_NOT_FOUND` | 404 | `params:{session_id}` | AC-11 |
| `INV_STOCKTAKE_INVALID_STATE` | 409 | `params:{session_id,current_status}` | AC-11 |
| `INV_STOCKTAKE_NOT_COUNTING` | 409 | `params:{session_id}` | AC-11 |
| `INV_VARIANCE_THRESHOLD` | 422 | `params:{variance_qty,threshold,line_id}` | AC-21 |
| `INV_PERIOD_OVERLAP` | 409 | `field:period_month` | AC-13 |
| `INV_PERIOD_UNLOCK_REASON_REQUIRED` | 400 | `field:reason` | AC-21 |
| `INV_AUDIT_NOT_FOUND` | 404 | `params:{entity_type,entity_id}` | AC-21 |
| `INV_FORM_VERSION_MISSING` | 422 | `params:{entity,form_key}` | AC-22 |
| `INV_CROSS_PLUGIN_UNAVAILABLE` | 503 | `params:{plugin,retry_after}` | AC-02 |
| `INV_WORKFLOW_UNAVAILABLE` | 503 | `params:{retry_after}` | AC-17 |
| `INV_REPLICA_LAG` | 503 | `params:{lag_ms,threshold_ms}` | AC-20 |
| `INV_LOCK_UNAVAILABLE` | 503 | `params:{tenant_id,warehouse_id,sku_id}` | AC-06 |
| `INV_DOC_UNAVAILABLE` | 503 | `params:{retry_after}` | AC-23 |
| `INV_FORBIDDEN` | 403 | `params:{permission}` | AC-01 |
| `INV_VALIDATION_REQUIRED` | 400 | `field:<name>` | AC-17 |
| `INV_TENANT_SCHEMA_UNAVAILABLE` | 503 | `params:{tenant_id}` | AC-01 |

> Mã lỗi là constant Java (`InventoryErrorCode.XXX`) và key i18n Frontend (`inventory.error.<CODE>`) 1-1. Không hardcode tiếng Việt vào `errors`.

---

## 7. ResponseKey Usage

- `InventoryResponseKey` enum (giống SDK `ResponseKey`) định nghĩa mọi key: `ID, TENANT_ID, WAREHOUSE_ID, BIN_ID, SKU_ID, LOT_ID, SERIAL_NO, STATUS, VOUCHER_NO, VOUCHER_TYPE, POSTING_AT, ON_HAND_QTY, RESERVED_QTY, AVAILABLE_QTY, IN_TRANSIT_QTY, INCOMING_QTY, UNIT_COST, STOCK_VALUE, QTY_REQUESTED, QTY_RELEASED, QTY_CONSUMED, HOLD_EXPIRES_AT, REFERENCE_TYPE, REFERENCE_CODE, REFERENCE_ID, FORM_VERSION, CUSTOM_FIELDS_DATA, EVENT_ID, IDEMPOTENCY_KEY, ...`.
- `InventoryResponseKey.Json` chứa constant tương ứng cho `@JsonProperty` (vì annotation cần compile-time constant). Unit test guard 1-1 enum↔Json (pattern `ResponseKey` của SDK).
- DTO service trả `record` định kiểu; Resource chỉ bọc `ApiResponse.success/successPaged/successList`; không tự dựng map.

---

## 8. Side Effect Matrix (ghi sổ & event)

| Endpoint nhóm | Ledger | Balance | Outbox event | Audit | Lineage |
| :--- | :---: | :---: | :--- | :---: | :---: |
| `POST /receipts/.../receive` | `+base_qty` (QC Pass hoặc thẳng) | `on_hand+`, `incoming-` | `inventory.voucher.posted`, `inventory.low_stock` (nếu) | POST | source→voucher→ledger |
| `POST /issues/.../post` | `-base_qty` + AVCO | `on_hand-`, `reserved-` | `inventory.voucher.posted` | POST | reservation→voucher→ledger |
| `POST /reservations` | — | `reserved+`, `available-` | `inventory.reservation.created` | RESERVE | reference→reservation |
| `POST /reservations/{id}/release` | — (reserved-only; **không** INSERT ledger, giữ nguyên `on_hand`; [ADR-S13-004](../../05_solutions/05_ADR-S13-004_reservation_release_ledger.md) v0.1) | `reserved-`, `available+` | `inventory.reservation.released` | RELEASE (+ `inventory_audit_logs` before/after) | — |
| `POST /transfers/{id}/dispatch` | `-source` + ghi `in_transit` target | source `on_hand-`, target `in_transit+` | `inventory.transfer.in_transit` | STATUS_CHANGE | voucher→ledger |
| `POST /transfers/{id}/receive` | `+target` (hoặc discrepancy) | target `in_transit-`, `on_hand+` | `inventory.voucher.posted`, `inventory.transit_stale` clear | POST | voucher→ledger |
| `POST /stocktakes/{id}/approve` | `STOCKTAKE_GAIN/LOSS` | `on_hand ± variance` | `inventory.voucher.posted` | POST | session→voucher→ledger |
| `POST /vouchers/{id}/reverse` | dòng dấu ngược, `reversal_of_id` | khôi phục | `inventory.voucher.reversed` | REVERSE | ledger→reversal |
| `POST /period-locks` | — | — | `inventory.period.closed` | PERIOD_CLOSE | — |

Mọi gọi mutate có `idempotency_key` (khi có); retry duplicate trả kết quả cũ (`inventory_inbox`), không cộng đúp.

---

## 9. Kiểm Chứng & Trạng Thái

- Schema validation 4 template JSON, `code` UPPER_SNAKE_CASE, DTO `record`, `ResponseKey`, 0 `Map<String,Object>`, message không tiếng Việt → `AC-17`.
- Mã lỗi bắt buộc có mặt: `ERR_INSUFFICIENT_AVAILABLE_STOCK`, `ERR_PERIOD_CLOSED`, `SOD_VIOLATION`, `ERR_NEGATIVE_STOCK_BLOCKED` (đều ở §6).
- `tenant source` = JWT ở mọi endpoint (không có `tenantId` param) → `AC-01`.
- `Self-reviewed`. Gate reviewer/khách hàng `Pending`. Contract thiết kế, chưa có implementation/QA chạy thật.

---

## 10. Lịch Sử Phiên Bản

| Phiên bản | Ngày | Thay đổi |
| :--- | :--- | :--- |
| 0.1 | 2026-12-15 | Khởi tạo contract DES-API-S13-001; Self-reviewed, gate Pending. |
| 0.2 | 2026-12-15 | Sửa đúng 1 dòng Side Effect Matrix §8 (`POST /reservations/{id}/release`): bỏ dòng ledger `RESERVATION_RELEASE (0 qty)`, ghi `—` (reserved-only), theo [ADR-S13-004](../../05_solutions/05_ADR-S13-004_reservation_release_ledger.md) v0.1. Cập nhật metadata version; không đổi scope/AC `CONF-S13-001` 1.0, không đổi DDL/migration; gate vẫn Pending. |
