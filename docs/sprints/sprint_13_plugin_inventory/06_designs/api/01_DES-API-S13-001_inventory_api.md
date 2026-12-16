# [DES-API-S13-001] API Contract `plugins/inventory`

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | DES-API-S13-001 / Thiết kế API (Bước 06) / Sprint 13 |
| Trạng thái / phiên bản / cập nhật | Design Ready — In Review (`Self-reviewed`; chờ PM/khách hàng) / 0.4 / 2026-12-16 |
| Owner / reviewer | Solution Architect (`sdlc-architect`) / Self-reviewed (gate độc lập `Pending`) |
| Đầu vào | [SOL-S13-001](../../05_solutions/01_SOL-S13-001_inventory_solution.md) 0.1 · [ADR-S13-002](../../05_solutions/03_ADR-S13-002_ledger_and_concurrency.md) 0.1 · [ADR-S13-003](../../05_solutions/04_ADR-S13-003_cross_plugin_and_printing.md) 0.1 · [DES-DB-S13-001](../db/01_DES-DB-S13-001_inventory_schema.md) 0.1 · [api_standards.md](../../../../../.agents/rules/api_standards.md) · [CONF-S13-001](../../04_confirmation/01_CONF-S13-001_sprint_13_scope_and_ac.md) 1.0 (`AC-17`) · [BUG-352](../../07_items/BUG-352_inventory_issue_lines_pick_flow.md) · [BUG-353](../../07_items/BUG-353_inventory_pagination_total_items_zero.md) · [BUG-354](../../07_items/BUG-354_inventory_api_dto_ui_field_mismatch.md) · [BUG-355](../../07_items/BUG-355_inventory_unlock_period_sod_checker.md) |
| Đọc trước / đọc tiếp | DES-DB-S13-001 / [DES-UI-S13-001](../ui/01_DES-UI-S13-001_inventory_ui.md) |

> **Phạm vi 0.3 (rework bổ sung, không đổi scope/AC `CONF-S13-001` 1.0, không đổi DDL/migration):** bổ sung endpoint `GET /issues/{id}/lines` (BUG-352), siết invariant phân trang `total_items`/`total_pages` (BUG-353), enrichment field **additive** cho DTO để UI hiển thị dữ liệu thật (BUG-354), contract `AuditLogDto`/filter audit cho drawer 3 tab, và siết `POST /period-locks/{id}/unlock` bắt buộc `checker_user_id` + SoD (BUG-355). Mọi thay đổi external shape là **additive/backward-compatible** (giữ field cũ; field optional có thể bị lược bỏ khi `null` do `@JsonInclude(NON_NULL)`), trừ BUG-355 cố ý siết validation theo AC-21. Baseline đối chiếu: code working tree branch `feat/sprint-13-plugin-inventory` ngày 2026-12-15; đây là thiết kế mục tiêu, chưa phải code đã kiểm chứng.

> **Phạm vi 0.4 (sửa defect QA TR 3.0, additive, không đổi scope/AC/DDL/migration):** `GET /api/v1/inventory/stock-balances` nhận thêm `q` (tìm theo `sku_code`/`sku.name`/`lot_no`/mã+tên kho, lọc trước khi phân trang để `total_items` đúng); `AgingRowDto` bổ sung `sku_code`/`lot_no`; `StocktakeLineDto` bổ sung `sku_code` (không lộ `system_qty` khi blind, giữ nguyên invariant AC-11); `PATCH /skus/{id}/status` ghi audit `SKU/STATUS_CHANGE` với before/after (cùng tenant/actor, trong transaction hiện có); `POST /issues/{id}/post` giữ nguyên là bước ghi sổ riêng sau `/pick` (UI chỉ gọi, không đổi contract). Enum status dùng đúng `InventoryVoucherStatus`/`InventoryStocktakeStatus` ở filter. Mọi field mới là optional/`NON_NULL`, backward-compatible.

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

### 1.1. Invariant Phân Trang (BUG-353 — bắt buộc cho mọi endpoint Paginated)

Mọi endpoint dùng khuôn mẫu **P** (`ApiResponse.successPaged(code, message, items, page, size, totalItems)`) phải tuân thủ:

1. **`total_items`** = tổng số bản ghi **sau khi áp dụng tenant context đã xác thực + toàn bộ filter của request** (kể cả filter đang xử lý sau truy vấn như `below_min`, `near_expiry`), **không phụ thuộc trang hiện tại** và không phụ thuộc `page`/`size`. Nghiêm cấm truyền literal `0` cho tham số `totalItems` trong `successPaged` (grep phải còn 0 kết quả `successPaged(..., page, size, 0)` trong plugin inventory).
2. **`total_pages`** = `ceil(total_items / size)` do SDK `PagedData.of` tự tính; bằng `0` khi `total_items = 0` hoặc `size <= 0` theo SDK. Không tự tính lại/lệch với `total_items`.
3. **`page`** = trang hiệu lực đã chuẩn hóa `max(request.page, 0)`; **`size`** = kích thước hiệu lực đã chuẩn hóa theo `InventorySupport.size(size)` (mặc định `20` nếu request `size <= 0`, tối đa `200`). Query lấy `items`, giá trị `page`/`size` trả về và phép tính `total_pages` phải dùng **cùng** giá trị hiệu lực này (không echo raw `size = -1` rồi chia cho `-1`).
4. **Count phải cùng điều kiện với list**: nếu count dùng query khác filter (ví dụ count bỏ `warehouse_id`/`from`/`to`/`below_min`/`near_expiry` hoặc bỏ `tenant_id`) là sai contract. Với filter `below_min`/`near_expiry` của `GET /stock-balances`, hoặc đẩy điều kiện vào truy vấn đếm được, hoặc lọc cùng predicate trước khi đếm.
5. **Không N+1/không count sai khi trang rỗng**: trang vượt quá dữ liệu trả `items: []` nhưng `total_items`/`total_pages` vẫn là số thật; `pageThrough` phía client (ví dụ audit drawer) dựa vào `total_pages`.
6. **Kiểm chứng bắt buộc (JUnit 5 + RestAssured trên PostgreSQL/Redis thật, seeded/migrated, không H2/mock repo)**: assert `total_items` bằng số bản ghi sau lọc; seed > `size` bản ghi (ví dụ 3 bản ghi, `size=2`) assert `total_items=3`, `total_pages=2`, trang `page=1` còn đúng 1 phần tử; áp filter làm giảm `total_items`; assert `page`/`size` hiệu lực; ví dụ `audit?size=1` với ≥2 bản ghi phải `total_pages >= 2` để `pageThrough` đọc hết.

**Nhóm endpoint phải sửa/kiểm chứng `total_items` thật (đối chiếu code 2026-12-15):**

| Nhóm endpoint | Vị trí hiện trạng | Filter/count phải khớp |
| :--- | :--- | :--- |
| `GET /receipts` | `InventoryReceiptResource` đang truyền `0` | tenant + `status`, `voucher_type`, `warehouse_id`, `from`, `to` |
| `GET /issues` | `InventoryIssueResource` đang truyền `0` | tenant + `status`, `voucher_type`, `warehouse_id` (`from_warehouse_id`) |
| `GET /transfers` | `InventoryTransferResource` đang truyền `0` | tenant + `direction` (tập `voucher_type`), `status` |
| `GET /stocktakes` | `InventoryStocktakeResource` đang truyền `0` | tenant + `status`, `warehouse_id` |
| `GET /stocktakes/{id}/lines` | `InventoryStocktakeResource` đang truyền `0` | tenant + `session_id` (blind count không đổi số lượng dòng) |
| `GET /stock-balances` | `countBalances` hiện bỏ `below_min`/`near_expiry`/`view` | tenant + `warehouse_id`, `sku_id`, `lot_id` + `below_min`, `near_expiry` sau lọc |
| `GET /stock-card` | `InventoryStockResource` đang truyền `0` | tenant + `sku_id`, `warehouse_id`, `lot_id`, `from`, `to` |
| `GET /reports/xnt` | `InventoryStockResource` đang truyền `0`; service lọc/paginate trong bộ nhớ | tenant + `from`, `to` + `warehouse_id`, `branch_id`, `category_id`, `sku_id`, `lot_id` (count = tổng dòng kết quả trước khi cắt trang) |
| `GET /reports/aging` | `InventoryStockResource` đang truyền `0` | tenant + `warehouse_id`, `on_hand_qty > 0`, `bucket` |
| `GET /period-locks` | `InventoryGovernanceResource` đang truyền `0` | tenant (toàn bộ period lock của tenant) |
| `GET /audit` | `InventoryGovernanceResource` đang truyền `0` | tenant + `entity_type`, `entity_id` |
| `GET /warehouses/{id}/bins` | `InventoryMasterDataResource` đang truyền `0` | tenant + `warehouse_id`, `zone_id`, `rack_id`, `is_frozen` |
| `GET /lots` | `InventoryMasterDataResource` đang truyền `0` | tenant + `sku_id`, `qc_status` |
| `GET /serials` | `InventoryMasterDataResource` đang truyền `0` | tenant + `sku_id`, `status`, `serial_no` |
| `GET /reservations` | `InventoryReservationResource` đang truyền `0` | tenant + `status`, `reference_type`, `reference_id`, `warehouse_id` |
| `GET /warehouses`, `GET /skus` | đã truyền `count...`; giữ và bổ sung test hồi quy | tenant + filter hiện có (`q`, `status`/`active`, `branch_id`; `category_id`, `tracking_mode`, `q`) |

Các endpoint **List không phân trang** (`GET /receipts/{id}/lines`, `GET /issues/{id}/lines`, `GET /warehouses/{id}/zones`, `GET /skus/{id}/uoms`, `GET /issues/{id}/picking-suggestions`, `GET /stocktakes/{id}/vouchers`) dùng khuôn mẫu L `{ items }`, không có `total_items`/`total_pages`.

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
| `GET /api/v1/inventory/issues/{id}/lines` | `inventory:voucher:read` | — (List không phân trang, trả đủ dòng theo `line_no ASC`; không có query `page`/`size`) | L `INV_ISSUE_GET_SUCCESS` | `ERR_VOUCHER_NOT_FOUND` (404) |
| `POST /api/v1/inventory/issues` | `inventory:voucher:manage` | `CreateIssueRequest { voucher_type, from_warehouse_id, employee_id?, department_id?, lines:[{sku_id,uom_id,qty,lot_id?,serial_ids?,bin_id?}], reservation_id?, reference_* }` | S `INV_ISSUE_CREATED` | `INV_RESERVATION_NOT_FOUND`, `INV_EMPLOYEE_INVALID` |
| `GET /api/v1/inventory/issues/{id}/picking-suggestions` | `inventory:voucher:read` | `strategy=FEFO\|FIFO\|SERIAL` | L `INV_PICKING_SUGGESTIONS_SUCCESS` | `INV_LOT_EXPIRED` |
| `POST /api/v1/inventory/issues/{id}/pick` | `inventory:voucher:post` | `{ lines:[{line_id, picked_qty, lot_id?, serial_ids?, bin_id?}], idempotency_key }` | S `INV_ISSUE_PICKED` | `ERR_INSUFFICIENT_AVAILABLE_STOCK`, `ERR_NEGATIVE_STOCK_BLOCKED`, `ERR_SERIAL_NOT_IN_STOCK`, `ERR_SERIAL_WRONG_WAREHOUSE` |
| `POST /api/v1/inventory/issues/{id}/post` | `inventory:voucher:post` | `{}` | S `INV_ISSUE_POSTED` | `ERR_PERIOD_CLOSED`, `SOD_VIOLATION` |

> **BUG-352 — Luồng lấy `line_id` cho picking:** `GET /issues/{id}` **vẫn trả `VoucherDto` không nhúng `lines`** (giữ backward-compatible, giống `GET /receipts/{id}`). UI phải gọi `GET /issues/{id}/lines` (List `{ items }`) như đang làm với `receiptLines()` để có `line_id`, rồi mới gửi `POST /issues/{id}/pick` với `lines[].line_id = items[].id`. Không được gửi `lines: []` hoặc tự suy đoán `line_id`. Nếu phiếu không tồn tại hoặc thuộc tenant khác, trả 404 `ERR_VOUCHER_NOT_FOUND` với `params:{voucher_id}`; tenant luôn lấy từ JWT (`guard.tenantId()`), không nhận `tenant_id` từ client. Dòng trả về dùng chung `VoucherLineDto` mở rộng (xem §3.1): `id`, `voucher_id`, `line_no`, `sku_id`, `sku_code`, `uom_id`, `qty`, `base_qty`, `expected_qty`, `actual_qty` (sau pick = số lượng đã nhặt; đây là tên trường chuẩn, **không** thêm key `picked_qty`), `received_qty`, `lot_id`, `lot_no`, `expiry_date`, `bin_id`, `serial_ids`. Khi chưa pick, `actual_qty`/`lot_id`/`bin_id` có thể `null` (bị lược bỏ khi serialize `NON_NULL`); UI bind input `picked_qty` và đọc lại `actual_qty` sau khi pick.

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
| `POST /api/v1/inventory/period-locks/{id}/unlock` | `inventory:period:manage` | `{ reason (bắt buộc, không rỗng), checker_user_id (bắt buộc, UUID) }` | S `INV_PERIOD_UNLOCKED` — data `PeriodLockDto` có `status: UNLOCKED` | `SOD_VIOLATION`, `INV_PERIOD_UNLOCK_REASON_REQUIRED`, `INV_VALIDATION_REQUIRED` field `checker_user_id`, `INV_PERIOD_NOT_FOUND` |

> **BUG-355 — Unlock period SoD contract (bắt buộc):**
> - `reason`: thiếu/rỗng → `400 INV_PERIOD_UNLOCK_REASON_REQUIRED`, `errors[0].{field:"reason", code:"INV_PERIOD_UNLOCK_REASON_REQUIRED"}`.
> - `checker_user_id`: thiếu `null`/rỗng → `400 INV_VALIDATION_REQUIRED`, envelope `errors[0].{field:"checker_user_id", code:"INV_VALIDATION_REQUIRED", params:{}}`; UUID sai định dạng cũng phải trả cùng mã/field này (Developer đảm bảo validate trước khi bind hoặc map lỗi deserialization về envelope chuẩn, không trả 500).
> - **Rule SoD cuối cùng:** `checker_user_id` phải **khác** `closed_by` (maker đã khóa kỳ) **và** khác `actor_id` (người dùng đang gọi API lấy từ JWT). Nếu trùng một trong hai → `403 SOD_VIOLATION` với `params:{actor_id, maker_id, checker_user_id, action:"UNLOCK_PERIOD"}`. Actor được phép trùng `closed_by` (maker gửi yêu cầu mở kỳ cho checker khác duyệt); checker bắt buộc là người khác cả hai.
> - Thành công: ghi `unlocked_at = now()`, `unlock_reason = reason`, `unlock_approver_id = checker_user_id`; trả `200` với `data.status = UNLOCKED` (từ `unlocked_at != null`), đồng thời `unlocked_at`/`unlock_approver_id` trong `PeriodLockDto` (additive). Không đổi DDL (`period_locks.unlock_approver_id` đã có trong DES-DB 0.1). Không đổi ledger/balance; AC-13: sau unlock, kỳ không còn chặn ghi sổ (`unlocked_at is null` filter trong `InventoryPostingService`).

### 2.9. Audit & Lineage / Config

| Method & Path | Quyền | Request / Query | Archetype & `code` | Lỗi chính |
| :--- | :--- | :--- | :--- | :--- |
| `GET /api/v1/inventory/audit` | `inventory:audit:read` | `entity_type?, entity_id?, auditTab=approval\|diff\|lineage, page, size` | P `INV_AUDIT_LIST_SUCCESS` | `INV_VALIDATION_REQUIRED` nếu `entity_id` không phải UUID hợp lệ |
| `GET /api/v1/inventory/audit/{entityType}/{entityId}` | `inventory:audit:read` | — | S `INV_AUDIT_GET_SUCCESS` | `INV_AUDIT_NOT_FOUND` |

> **Audit filter/contract (BUG-354):** xem chi tiết §3.2. `auditTab` vẫn nhận `approval|diff|lineage`; mọi tab đều đọc nguồn thật `inventory_audit_logs` theo tenant (không dựng dữ liệu giả). `entity_type` được trim + uppercase trước khi so khớp (canonical giá trị backend ghi: `WAREHOUSE`, `SKU`, `LOT`, `RESERVATION`; các loại `VOUCHER`/`PERIOD`/`STOCKTAKE` chấp nhận nếu có bản ghi). UI phải map đúng entity type hoặc bỏ filter khi mở drawer toàn cục (bảng map tại DES-UI 0.3 §8.6c).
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

### 3.1. Enrichment DTO Additive (BUG-354 — không đổi schema vật lý, không đổi DDL/migration)

**Quy tắc chung:**

- Mọi field dưới đây là **additive**: giữ nguyên field cũ và kiểu cũ; không đổi tên key cũ (trừ UI transfer column key theo DES-UI 0.3, API vẫn giữ `from_warehouse_id`/`to_warehouse_id`).
- DTO hiện dùng `@JsonInclude(NON_NULL)`: field optional có giá trị `null` sẽ **không xuất hiện** trong JSON; UI phải coi thiếu field = rỗng/null (không crash, không hiển thị raw key).
- Enrichment đọc trong **chính tenant đã xác thực** bằng repository của plugin (`@PersistenceUnit("pu-inventory")`), filter `tenant_id` tường minh (defense in depth cùng RLS). **Cấm** gọi REST Core/plugin khác; Core data (branch/category) chỉ lấy được qua read contract view/gRPC đã duyệt (nếu không có nguồn trong Sprint 13 thì trả `null`/bỏ field, không bịa).
- **Batch theo trang, cấm N+1**: với mỗi trang kết quả, gom tập `warehouse_id`/`sku_id`/`lot_id` distinct trong page rồi query `IN :ids` một lần cho mỗi loại; trang rỗng bỏ qua query. Count không phụ thuộc enrichment.
- Mọi field enrichment chỉ đọc, không thay đổi logic ghi sổ/SoD/posting.

| DTO | Field additive | Kiểu / giá trị JSON | Nguồn & quy tắc tính | Backward-compat / UI |
| :--- | :--- | :--- | :--- | :--- |
| `WarehouseDto` | `branch_name` | `string?` | Tên chi nhánh nếu lấy được từ nguồn Core đã duyệt (read contract/gRPC) trong cùng tenant; nếu chưa có nguồn trong Sprint 13 → `null` (bị lược bỏ), không gọi REST | Additive; giữ `branch_id`; UI cột Chi nhánh hiển thị rỗng/fallback thay vì dựng chuỗi |
| `WarehouseDto` | `status` | `"ACTIVE"` hoặc `"INACTIVE"` (`InventoryActiveStatus`) | `isActive == true` → `ACTIVE`; ngược lại `INACTIVE` | Additive; **giữ** `is_active`; UI badge/filter dùng `enum.inventory.active_status.*` |
| `SkuDto` | `base_uom` | `string?` | `SkuUom.uomCode` của dòng `sku_id = sku.id AND is_base = true` (fallback dòng có `uom_id = sku.base_uom_id`), batch theo page | Additive; giữ `base_uom_id`; UI đọc `base_uom` |
| `SkuDto` | `category_name` | `string?` | **Chưa có nguồn category trong phạm vi Sprint 13** (catalog category không có read contract/gRPC đã duyệt mà inventory đang dùng) → luôn `null`/lược bỏ; không gọi REST | Additive; UI hiển thị rỗng (không bịa tên); giữ `category_id` (nếu bổ sung sau này sẽ map tại đây) |
| `SkuDto` | `status` | `"ACTIVE"` hoặc `"INACTIVE"` (`InventoryActiveStatus`) | `isActive == true` → `ACTIVE`; ngược lại `INACTIVE` | Additive; **giữ** `is_active`; UI badge/filter dùng `enum.inventory.active_status.*`. UI dùng `min_qty` hiện có, không thêm alias `min_stock` |
| `StockBalanceDto` | `warehouse_code` | `string?` | `Warehouse.code` theo `warehouse_id` trong tenant, batch theo page | Additive; giữ `warehouse_id` |
| `StockBalanceDto` | `sku_code` | `string?` | `Sku.skuCode` theo `sku_id` trong tenant, batch theo page | Additive; giữ `sku_id` |
| `StockBalanceDto` | `sku_name` | `string?` | `Sku.name` theo `sku_id` trong tenant, batch theo page | Additive; giữ `sku_id` |
| `StockBalanceDto` | `lot_no` | `string?` | `Lot.lotNo` theo `lot_id` trong tenant; `null` khi `lot_id` null | Additive; giữ `lot_id`; cost fields vẫn bị bỏ khi thiếu `inventory:cost:view`, các field enrichment không phụ thuộc cost permission |
| `VoucherDto` | `warehouse_id` | `uuid?` | Receipt: `toWarehouseId`; Issue: `fromWarehouseId`; Transfer: `null` (dùng from/to); loại khác: `toWarehouseId != null ? toWarehouseId : fromWarehouseId` | Additive; giữ các field cũ (`id`, `voucher_no`, `voucher_type`, `status`, `posting_at`, `form_version`, `custom_fields_data`) |
| `VoucherDto` | `warehouse_code` | `string?` | `Warehouse.code` của `warehouse_id` (batch theo page); `null` nếu `warehouse_id` null | Additive; UI cột Kho hiển thị mã thật |
| `VoucherDto` | `reference_code` | `string?` | Entity `inventory_vouchers.reference_code` | Additive |
| `VoucherDto` | `from_warehouse_id`, `to_warehouse_id` | `uuid?` | Entity `from_warehouse_id` / `to_warehouse_id` (populate cho voucher chuyển kho; với loại khác chỉ có khi entity có giá trị) | Additive; API **vẫn giữ** hai key này cho transfer |
| `VoucherDto` | `from_warehouse_code`, `to_warehouse_code` | `string?` | `Warehouse.code` theo id tương ứng (batch theo page) | Additive; UI transfer chuyển cột sang hai key này (DES-UI 0.3) |
| `VoucherDto` | `in_transit_qty` | `number` (`BigDecimal`, mặc định `0`) | Với voucher loại `TRANSFER_IN`/`TRANSFER_OUT` và `status = IN_TRANSIT`: tổng `SUM(inventory_voucher_lines.base_qty - COALESCE(received_qty, 0))` theo `voucher_id` (batch group by theo page); trạng thái khác → `0`. Nguồn là dòng phiếu vận chuyển trong tenant (khớp `TransferService.dispatch` đặt `receivedQty = 0`, `receive` cập nhật `receivedQty`), không cộng nhầm `stock_balances.in_transit_qty` của nhiều phiếu | Additive; luôn có mặt (0 là giá trị thật) |
| `VoucherDto` | `direction` | `"incoming"`/`"outgoing"`? | `TRANSFER_IN` → `incoming`; `TRANSFER_OUT` → `outgoing`; loại khác `null` (bỏ). Suy ra từ `voucher_type`, không phụ thuộc query `direction` để tránh sai dữ liệu khi filter bỏ trống | Additive |
| `StocktakeSessionDto` | `warehouse_name` | `string?` | `Warehouse.name` theo `warehouse_id` trong tenant, batch theo page | Additive; giữ `warehouse_id`. **Xác nhận** key `snapshot_at` đã đúng `Json.SNAPSHOT_AT_NAME("snapshot_at")` khớp UI config |
| `StockCardEntryDto` | `balance_before` | `number` (`BigDecimal`) | `balance_before = qtyAfter - qtyDelta` (scale 6, null-safe coi null = 0 nhưng ledger luôn có) | Additive; UI cột Tồn trước |
| `StockCardEntryDto` | `balance_after` | `number` (`BigDecimal`) | `balance_after = qtyAfter` (cùng giá trị với `on_hand_qty`) | Additive; **giữ** key `on_hand_qty` để không phá test/client cũ; UI đọc `balance_after` |
| `XntRowDto` | `sku_code` | `string?` | `Sku.skuCode` theo `sku_id` trong tenant, batch (với filter `sku_id` chỉ cần lookup 1 id) | Additive; **giữ** `sku_id`; UI cột Mã SKU |
| `PeriodLockDto` | `status` | `"ACTIVE"`/`"UNLOCKED"` (`InventoryPeriodStatus`) | `unlocked_at == null` → `ACTIVE`; `unlocked_at != null` → `UNLOCKED` | Additive; giữ `id`, `period_month`, `closed_until`, `closed_by`; UI badge/filter dùng `enum.inventory.period_status.*` |
| `PeriodLockDto` | `unlocked_at`, `unlock_approver_id` | `instant?`, `uuid?` | Entity `period_locks.unlocked_at` / `unlock_approver_id` (giá trị sau unlock) | Additive; `null` trước khi mở kỳ; giúp QA kiểm chứng approver |
| `BinDto` | `name`, `zone_id`, `rack_id` | `string?`, `uuid?`, `uuid?` | `name = entity.name != null ? entity.name : entity.code`; `zone_id`/`rack_id` từ entity | Additive; **giữ** `is_frozen`/`is_default`, **không** thêm alias `frozen` (xem §3.4) |
| `VoucherLineDto` (receipt + issue lines) | `voucher_id`, `line_no`, `uom_id`, `sku_code`, `lot_id`, `lot_no`, `expiry_date`, `bin_id`, `serial_ids` | lần lượt `uuid`, `int`, `uuid`, `string?`, `uuid?`, `string?`, `date?`, `uuid?`, `uuid[]?` | Đọc từ `inventory_voucher_lines`; `sku_code` batch theo page từ `skus`; `lot_no`/`expiry_date` fallback từ `lots` nếu dòng trống | Additive; giữ `id`, `sku_id`, `qty`, `base_qty`, `expected_qty`, `actual_qty`, `received_qty` (test `receipts/{id}/lines` cũ vẫn Pass). Với issue: `actual_qty` là số đã pick (không thêm `picked_qty`) |

**Record Java minh họa (bắt buộc dùng `InventoryResponseKey.Json`, không `Map<String,Object>`):**

```java
public record VoucherLineDto(
    @JsonProperty(Json.ID) UUID id,
    @JsonProperty(Json.VOUCHER_ID) UUID voucherId,
    @JsonProperty(Json.LINE_NO) Integer lineNo,
    @JsonProperty(Json.SKU_ID) UUID skuId,
    @JsonProperty(Json.SKU_CODE) String skuCode,
    @JsonProperty(Json.UOM_ID) UUID uomId,
    @JsonProperty(Json.QTY) BigDecimal qty,
    @JsonProperty(Json.BASE_QTY_NAME) BigDecimal baseQty,
    @JsonProperty(Json.EXPECTED_QTY) BigDecimal expectedQty,
    @JsonProperty(Json.ACTUAL_QTY) BigDecimal actualQty,
    @JsonProperty(Json.RECEIVED_QTY) BigDecimal receivedQty,
    @JsonProperty(Json.LOT_ID) UUID lotId,
    @JsonProperty(Json.LOT_NO) String lotNo,
    @JsonProperty(Json.EXPIRY_DATE) LocalDate expiryDate,
    @JsonProperty(Json.BIN_ID) UUID binId,
    @JsonProperty(Json.SERIAL_IDS) JsonNode serialIds
) {}

public record PeriodLockDto(
    @JsonProperty(Json.ID) UUID id,
    @JsonProperty(Json.PERIOD_MONTH) LocalDate periodMonth,
    @JsonProperty(Json.CLOSED_UNTIL) Instant closedUntil,
    @JsonProperty(Json.CLOSED_BY) UUID closedBy,
    @JsonProperty(Json.STATUS) InventoryPeriodStatus status,
    @JsonProperty(Json.UNLOCKED_AT) Instant unlockedAt,
    @JsonProperty(Json.UNLOCK_APPROVER_ID) UUID unlockApproverId
) {}
```

### 3.2. `AuditLogDto` & Audit Drawer Contract (BUG-354)

`AuditLogDto` giữ các field cũ và bổ sung field UI audit drawer cần:

```java
public record AuditLogDto(
    @JsonProperty(Json.ID) Long id,
    @JsonProperty(Json.EVENT_ID) String eventId,
    @JsonProperty(Json.ENTITY_TYPE) String entityType,
    @JsonProperty(Json.ENTITY_ID) UUID entityId,
    @JsonProperty(Json.ACTION) String action,
    @JsonProperty(Json.ACTOR_ID) UUID actorId,
    @JsonProperty(Json.ACTOR) String actor,
    @JsonProperty(Json.CREATED_AT) Instant createdAt,
    @JsonProperty(Json.BEFORE_DATA) JsonNode beforeData,
    @JsonProperty(Json.AFTER_DATA) JsonNode afterData,
    @JsonProperty(Json.REASON) String reason,
    @JsonProperty(Json.FIELD) String field,
    @JsonProperty(Json.BEFORE_VALUE) String beforeValue,
    @JsonProperty(Json.AFTER_VALUE) String afterValue,
    @JsonProperty(Json.LINEAGE) String lineage
) {}
```

| Field | Nguồn / quy tắc |
| :--- | :--- |
| `event_id` | `String.valueOf(inventory_audit_logs.id)` — khóa ổn định cho `track event.event_id`/DOM id `inventory-audit-timeline-<eventId>` |
| `actor` | `actor_id == null ? null : actor_id.toString()` (giữ `actor_id` cũ) |
| `created_at` | `inventory_audit_logs.created_at` ISO-8601 UTC Instant |
| `entity_type`/`entity_id`/`action` | Giữ giá trị thật trong bảng; `action` là `InventoryAuditEvent` code (`CREATE`, `UPDATE`, `STATUS_CHANGE`, `QC`, `RELEASE`, ...) |
| `field`/`before_value`/`after_value` | Suy luận diff đơn giản từ `before_data`/`after_data` (JSON thật đã ghi): (a) nếu cả hai là JSON object: lấy hợp các khóa top-level có giá trị khác nhau; nếu đúng 1 khóa khác → `field = khóa đó`, `before_value`/`after_value` = giá trị dạng chuỗi (scalar) hoặc JSON compact (object/array); nếu nhiều hơn 1 khóa → `field = các khóa thay đổi nối bằng dấu phẩy (sắp xếp ASCII)`, `before_value`/`after_value` = JSON compact của toàn bộ `before_data`/`after_data`; nếu không khóa nào khác → cả ba `null` (bị lược bỏ); (b) nếu dữ liệu là scalar/chuỗi và khác nhau → `field = "value"`, `before_value`/`after_value` = chuỗi tương ứng; (c) một bên null, một bên có dữ liệu → `field = "value"`, giá trị bên có dữ liệu dạng chuỗi/JSON compact, bên null là `null`. Không bịa diff nếu bảng không có `before_data`/`after_data` |
| `lineage` | Luôn có mô tả nguồn từ dữ liệu thật: `entity_type + ":" + entity_id + ":" + action`, nếu `reason` không rỗng thêm `"|reason=" + reason`. Không chứa text bản địa |
| `reason` | `inventory_audit_logs.reason` (additive) |

- **Thứ tự**: `GET /audit` trả `ORDER BY created_at DESC, id DESC` để timeline mới nhất trước, ổn định qua phân trang.
- **`auditTab=approval|diff|lineage`**: vẫn là query param bắt buộc hợp lệ (giá trị lạ/null chuẩn hóa về `approval`); **cả 3 tab đọc cùng nguồn thật `inventory_audit_logs`** (tenant-scoped, cùng filter `entity_type`/`entity_id`), backend luôn trả đầy đủ field trên một lần gọi; khác biệt tab là cách UI hiển thị (approval: `action`/`actor`/`created_at`/`reason`; diff: `field`/`before_value`/`after_value`; lineage: `lineage`). Nếu nguồn không có bản ghi phù hợp thì trả `items: []` + `total_items: 0` — **cấm** sinh bản ghi giả để làm đầy tab.
- **Giới hạn hiện trạng Sprint 13 (ghi rõ, không giả lập):** backend hiện chỉ ghi `inventory_audit_logs` cho thay đổi chủ trương/master data (`WAREHOUSE`, `SKU`, `LOT`) và release reservation (`RESERVATION`); `approval_history`/workflow callbacks thuộc P1 và chưa có ghi tự động cho mọi `POST`; vì vậy drawer trên phiếu chưa chắc có dòng nếu chưa phát sinh audit tương ứng. QA kiểm bằng dữ liệu thật (ví dụ cập nhật kho/SKU hoặc release reservation) và ghi `Not Run`/Empty hợp lệ cho nguồn chưa ghi, không tạo dữ liệu giả.
- **Filter `entity_type`:** backend chuẩn hóa `trim().toUpperCase(Locale.ROOT)` trước khi so khớp; UI truyền đúng entity type canonical theo bảng map tại DES-UI 0.3 (warehouses → `WAREHOUSE`, skus → `SKU`, receipts/issues/transfers → `VOUCHER`, stocktakes → `STOCKTAKE`, period-locks → `PERIOD`; `stock`/`stock-card`/`reports` mở drawer toàn cục bỏ `entity_type`/`entity_id`). Chỉ gửi `entity_id` khi giá trị là UUID hợp lệ; không gửi ledger id dạng số. Nếu `entity_id` không parse được UUID → `400 INV_VALIDATION_REQUIRED` field `entity_id` (không 500).

### 3.3. BinDto — phương án chọn (ít rủi ro)

- **Chọn:** backend thêm additive `name` (`entity.name` nếu có, ngược lại `entity.code`), `zone_id`, `rack_id`; giữ nguyên `is_frozen`/`is_default`; **không** thêm key alias `frozen` hay đổi tên `is_frozen`/`is_default`.
- **UI:** cập nhật interface `BinDto` dùng `name` (fallback `code`), `is_frozen`, `is_default`; bỏ field `frozen` hiện có trong interface TS. Không phát sinh stable ID mới (bin không phải cột bảng mới ngoài các ID đã có). Lý do: tránh hai nguồn sự thật `frozen` vs `is_frozen`, không phá client/test cũ đang đọc `is_frozen`/`is_default`.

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

### 4.3.1. List — `GET /issues/{id}/lines` (BUG-352, ví dụ)

```json
{
  "success": true,
  "code": "INV_ISSUE_GET_SUCCESS",
  "message": "Issue lines retrieved successfully.",
  "params": {},
  "data": {
    "items": [
      {
        "id": "b2c9a101-0000-4000-a000-000000000101",
        "voucher_id": "b2c9a101-0000-4000-a000-000000000100",
        "line_no": 1,
        "sku_id": "b2c9a101-0000-4000-a000-000000000010",
        "sku_code": "SKU-001",
        "uom_id": "b2c9a101-0000-4000-a000-000000000020",
        "qty": 5.000000,
        "base_qty": 5.000000,
        "expected_qty": null,
        "actual_qty": null,
        "received_qty": null,
        "lot_id": null,
        "bin_id": null
      }
    ]
  }
}
```

> UI gọi endpoint này sau `GET /issues/{id}` và trước khi gửi `POST /issues/{id}/pick`; `line_id` lấy từ `items[].id`. Sau pick, `actual_qty` phản ánh số lượng đã nhặt (UI đọc `actual_qty`, không tìm key `picked_qty`). Field `null` bị lược bỏ do `@JsonInclude(NON_NULL)`; ví dụ trên minh họa key logic, JSON thực tế chỉ có key khác null.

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
| `InventoryActiveStatus` (mới, 0.3) | ACTIVE, INACTIVE | `InventoryActiveStatus` | `enum.inventory.active_status.ACTIVE` |
| `InventoryPeriodStatus` (mới, 0.3) | ACTIVE, UNLOCKED | `InventoryPeriodStatus` | `enum.inventory.period_status.ACTIVE` |

> Không tạo enum variant riêng từng component; style dùng `ColorVariant/SizeVariant/ShapeVariant` (@shared). Enum inventory chỉ là domain value.

---

## 6. Bảng Mã Lỗi `UPPER_SNAKE_CASE` (`InventoryErrorCode`)

| `code` | HTTP | Ý nghĩa / `params` / `errors[].field` | AC |
| :--- | :---: | :--- | :--- |
| `ERR_INSUFFICIENT_AVAILABLE_STOCK` | 422 | `params:{sku_id,warehouse_id,available,requested}`; field `lines[i].qty` | AC-06, AC-09 |
| `ERR_NEGATIVE_STOCK_BLOCKED` | 422 | `params:{sku_id,warehouse_id,on_hand,requested}` | AC-09 |
| `ERR_PERIOD_CLOSED` | 422 | `params:{closed_until,posting_at,period_month}` | AC-13 |
| `SOD_VIOLATION` | 403 | `params:{actor_id,maker_id,checker_user_id,action}`; unlock dùng `action="UNLOCK_PERIOD"`, `checker_user_id` trùng `closed_by` hoặc `actor_id` | AC-21 |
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
| `INV_VALIDATION_REQUIRED` | 400 | `field:<name>` — unlock period: `field:"checker_user_id"` khi thiếu/sai UUID; audit: `field:"entity_id"` khi sai UUID | AC-17, AC-21 |
| `INV_TENANT_SCHEMA_UNAVAILABLE` | 503 | `params:{tenant_id}` | AC-01 |

> Mã lỗi là constant Java (`InventoryErrorCode.XXX`) và key i18n Frontend (`inventory.error.<CODE>`) 1-1. Không hardcode tiếng Việt vào `errors`.

---

## 7. ResponseKey Usage

- `InventoryResponseKey` enum (giống SDK `ResponseKey`) định nghĩa mọi key: `ID, TENANT_ID, WAREHOUSE_ID, BIN_ID, SKU_ID, LOT_ID, SERIAL_NO, STATUS, VOUCHER_NO, VOUCHER_TYPE, POSTING_AT, ON_HAND_QTY, RESERVED_QTY, AVAILABLE_QTY, IN_TRANSIT_QTY, INCOMING_QTY, UNIT_COST, STOCK_VALUE, QTY_REQUESTED, QTY_RELEASED, QTY_CONSUMED, HOLD_EXPIRES_AT, REFERENCE_TYPE, REFERENCE_CODE, REFERENCE_ID, FORM_VERSION, CUSTOM_FIELDS_DATA, EVENT_ID, IDEMPOTENCY_KEY, CODE, NAME, QTY, SKU_CODE, TRACKING_MODE, BASE_UOM_ID, CONVERSION_FACTOR, UOM_ID, UOM_CODE, IS_BASE, EXPIRY_DATE, LOT_NO, QC_STATUS, SERIAL_IDS, VARIANCE_QTY, SYSTEM_QTY, COUNTED_QTY, SUGGESTED_QTY, RESERVATION_NO, RESERVATION_ID, VOUCHER_ID, LINE_ID, ACTUAL_QTY, EXPECTED_QTY, RECEIVED_QTY, DAMAGED_QTY, DISCREPANCY_QTY, SESSION_ID, SESSION_NO, BLIND_COUNT, PERIOD_MONTH, CLOSED_UNTIL, CLOSED_BY, REASON, CHECKER_USER_ID, ACTOR_ID, MAKER_ID, ACTION, AVAILABLE, REQUESTED, LAG_MS, THRESHOLD_MS, RETRY_AFTER, PERMISSION, PLUGIN, ENTITY_TYPE, ENTITY_ID, BEFORE_DATA, AFTER_DATA, FROM_TYPE, TO_TYPE, FROM_ID, TO_ID, LEDGER_ID, ITEMS, PAGE, SIZE, TOTAL_ITEMS, TOTAL_PAGES, LINEAGE_HASH, REVERSAL_OF_ID, BARCODE, MIN_QTY, MAX_QTY, SAFETY_STOCK, BRANCH_ID, WAREHOUSE_TYPE, BIN_MODE, IS_FROZEN, IS_DEFAULT, IS_ACTIVE, COST_STATUS, MOVEMENT_TYPE, QTY_BEFORE, COST_BEFORE, QTY_DELTA, COST_IN, AVCO_AFTER, VALUE_AFTER, THRESHOLD, FIELD, OPERATION, RESULT, INSPECTOR_ID, PASS_QTY, FAIL_QTY, DETECTED_AT, EMPLOYEE_ID, DEPARTMENT_ID, MODE, DIRECTION, STRATEGY, DOCUMENT_TYPE, FORMAT, ALLOW_NEGATIVE_STOCK_NAME, REQUIRE_QC_NAME, SORT_ORDER_NAME, ZONE_ID_NAME, OPENING_QTY_NAME, RECEIVED_QTY_NAME, ISSUED_QTY_NAME, CLOSING_QTY_NAME, BUCKET_NAME, BASE_QTY_NAME, SNAPSHOT_AT_NAME, COSTING_METHOD_NAME, ALLOW_NEGATIVE_DEFAULT_NAME, REQUIRE_QC_DEFAULT_NAME, NEAR_EXPIRY_DAYS_NAME, STALE_TRANSIT_DAYS_NAME, SCOPE_NAME, FROM_NAME, MAX_ROWS_NAME`.
- **Bổ sung 0.3 (bắt buộc thêm hằng enum + `Json` constant):** `BRANCH_NAME("branch_name")`, `BASE_UOM("base_uom")`, `CATEGORY_NAME("category_name")`, `WAREHOUSE_CODE("warehouse_code")`, `WAREHOUSE_NAME("warehouse_name")`, `SKU_NAME("sku_name")`, `LINE_NO("line_no")`, `FROM_WAREHOUSE_ID("from_warehouse_id")`, `TO_WAREHOUSE_ID("to_warehouse_id")`, `FROM_WAREHOUSE_CODE("from_warehouse_code")`, `TO_WAREHOUSE_CODE("to_warehouse_code")`, `BALANCE_BEFORE("balance_before")`, `BALANCE_AFTER("balance_after")`, `UNLOCKED_AT("unlocked_at")`, `UNLOCK_APPROVER_ID("unlock_approver_id")`, `CREATED_AT("created_at")`, `ACTOR("actor")`, `BEFORE_VALUE("before_value")`, `AFTER_VALUE("after_value")`, `LINEAGE("lineage")`. Các key đã có sẵn dùng lại: `STATUS`, `EVENT_ID`, `FIELD`, `REASON`, `DIRECTION`, `IN_TRANSIT_QTY`, `VOUCHER_ID`, `LOT_NO`, `EXPIRY_DATE`, `SERIAL_IDS`.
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
| `POST /period-locks/{id}/unlock` | — | — | — (không đổi ledger/balance; không phát outbox mới trong 0.3) | — (không bắt buộc thêm trong 0.3; nếu ghi là `PERIOD_UNLOCK` từ dữ liệu thật) | — |

Mọi gọi mutate có `idempotency_key` (khi có); retry duplicate trả kết quả cũ (`inventory_inbox`), không cộng đúp.

---

## 9. Kiểm Chứng & Trạng Thái

- Schema validation 4 template JSON, `code` UPPER_SNAKE_CASE, DTO `record`, `ResponseKey`, 0 `Map<String,Object>`, message không tiếng Việt → `AC-17`.
- Mã lỗi bắt buộc có mặt: `ERR_INSUFFICIENT_AVAILABLE_STOCK`, `ERR_PERIOD_CLOSED`, `SOD_VIOLATION`, `ERR_NEGATIVE_STOCK_BLOCKED` (đều ở §6).
- `tenant source` = JWT ở mọi endpoint (không có `tenantId` param) → `AC-01`.

### 9.1. Truy vết BUG-352..355 → thiết kế 0.3 → kiểm chứng (QA)

| Item | Mục thiết kế 0.3 | AC liên quan | Kiểm chứng (PG/Redis thật, RestAssured + UI browser) |
| :--- | :--- | :--- | :--- |
| [BUG-352](../../07_items/BUG-352_inventory_issue_lines_pick_flow.md) | §2.5 endpoint `GET /issues/{id}/lines`, §3.1 `VoucherLineDto`, §4.3.1, DES-UI 0.3 | AC-06, AC-09, AC-18, AC-19 | Tạo issue → gọi `/issues/{id}/lines` thấy `id`/`sku_id`/`qty`/`base_qty`; tenant khác 404 `ERR_VOUCHER_NOT_FOUND`; UI gọi lines trước khi pick, gửi đúng `line_id`, `POST /pick` 200 và trạng thái `READY_TO_DISPATCH` |
| [BUG-353](../../07_items/BUG-353_inventory_pagination_total_items_zero.md) | §1.1 invariant phân trang + bảng nhóm endpoint | AC-18, AC-19, AC-20, AC-21 | Mọi endpoint P assert `total_items`/`total_pages` thật (seed > 1 trang, filter giảm count, `size` hiệu lực); grep 0 literal `successPaged(..., page, size, 0)`; footer UI `Tổng: N bản ghi`, `Trang 1/N`; audit drawer `pageThrough` đọc hết |
| [BUG-354](../../07_items/BUG-354_inventory_api_dto_ui_field_mismatch.md) | §3.1 bảng enrichment, §3.2 `AuditLogDto`, §3.3 `BinDto`, §5 enum mới, §7 key mới | AC-03, AC-04, AC-05, AC-08, AC-09, AC-10, AC-11, AC-14, AC-15, AC-18, AC-19, AC-21 | 10 màn hình không cột trắng ngoài field optional có lý do (ví dụ `category_name`/`branch_name` chưa có nguồn); transfer hiển thị `from_warehouse_code`/`to_warehouse_code`; stocktake `snapshot_at`; stock-card `balance_before`/`balance_after`; XNT `sku_code`; period `status`; audit trả `event_id`/`actor`/`created_at`/diff/lineage thật theo tab, lọc entity type đúng, 0 bản ghi giả |
| [BUG-355](../../07_items/BUG-355_inventory_unlock_period_sod_checker.md) | §2.8 unlock contract, §3.1 `PeriodLockDto.status`, §5 `InventoryPeriodStatus`, §6 `SOD_VIOLATION`/`INV_VALIDATION_REQUIRED`, DES-UI 0.3 | AC-21, AC-18, AC-19 | Unlock thiếu `checker_user_id` → 400 `INV_VALIDATION_REQUIRED` field `checker_user_id`; trùng `closed_by`/`actor_id` → 403 `SOD_VIOLATION`; checker khác → 200, lưu `unlock_approver_id`, response `status=UNLOCKED`; UI input `inventory-period-input-checker-user-id` gửi đúng field, hiển thị lỗi SoD i18n |

- `Self-reviewed`. Gate reviewer/khách hàng `Pending`. Contract thiết kế 0.3, chưa có implementation/QA chạy thật sau rework.

---

## 10. Lịch Sử Phiên Bản

| Phiên bản | Ngày | Thay đổi |
| :--- | :--- | :--- |
| 0.1 | 2026-12-15 | Khởi tạo contract DES-API-S13-001; Self-reviewed, gate Pending. |
| 0.2 | 2026-12-15 | Sửa đúng 1 dòng Side Effect Matrix §8 (`POST /reservations/{id}/release`): bỏ dòng ledger `RESERVATION_RELEASE (0 qty)`, ghi `—` (reserved-only), theo [ADR-S13-004](../../05_solutions/05_ADR-S13-004_reservation_release_ledger.md) v0.1. Cập nhật metadata version; không đổi scope/AC `CONF-S13-001` 1.0, không đổi DDL/migration; gate vẫn Pending. |
| 0.3 | 2026-12-15 | Rework bổ sung theo BUG-352..355 (không đổi scope/AC `CONF-S13-001` 1.0, không đổi DDL/migration): (1) thêm `GET /issues/{id}/lines` List, mở rộng additive `VoucherLineDto` phục vụ picking; (2) thêm §1.1 Pagination Invariant + danh sách nhóm endpoint phải sửa `total_items`/`total_pages` thật (cấm hardcode 0); (3) bổ sung bảng enrichment additive cho Warehouse/Sku/StockBalance/Voucher/Stocktake/StockCard/Xnt/PeriodLock/Bin + contract `AuditLogDto`/filter audit drawer; (4) siết `POST /period-locks/{id}/unlock` bắt buộc `checker_user_id` + rule SoD vs `closed_by`/`actor_id`, thêm `PeriodLockDto.status` (`InventoryPeriodStatus`); (5) thêm enum `InventoryActiveStatus`, `InventoryPeriodStatus`, key `ResponseKey` mới, chuẩn hóa params `SOD_VIOLATION` (`checker_user_id`), traceability §9.1. |
