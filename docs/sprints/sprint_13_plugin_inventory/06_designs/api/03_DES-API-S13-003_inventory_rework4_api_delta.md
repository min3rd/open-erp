# [DES-API-S13-003] Delta API Rework 4 — Endpoint, DTO, Error Code, Audit & Idempotency (`/api/v1/inventory/**`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | DES-API-S13-003 / Thiết kế API delta (Bước 06) / Sprint 13 — Rework 4 (2026-12-18) |
| Trạng thái / phiên bản / cập nhật | **Draft — In Review** (`Self-reviewed`; chờ PM gate DES `TASK-767`; khách hàng/reviewer độc lập Pending) / **0.3** / 2026-12-18 (0.2 = bổ sung additive §14 cho UI; 0.3 = đối soát AC: bin khóa kiểm kê, ResponseKey A1/A5, audit start, đồng bộ test class) |
| Owner / reviewer | Solution Architect (`sdlc-architect`) / Self-reviewed; PM gate [TASK-767](../../07_items/TASK-767_pm_des_gate_and_dev_handoff.md) 0.1 Pending |
| Đầu vào | [CONF-S13-004](../../04_confirmation/04_CONF-S13-004_inventory_rework4_scope_and_ac.md) 0.1 · [SOL-S13-002](../../05_solutions/06_SOL-S13-002_inventory_rework4_solution.md) 0.2 · [ADR-S13-005](../../05_solutions/07_ADR-S13-005_permission_matrix_landing_and_read_access.md) 0.2 · [ADR-S13-006](../../05_solutions/08_ADR-S13-006_transfer_read_contract_idempotency_and_audit.md) 0.2 · [ADR-S13-007](../../05_solutions/09_ADR-S13-007_policy_store_and_no_schema_migration.md) 0.2 · [DES-API-S13-001](./01_DES-API-S13-001_inventory_api.md) 0.4 (baseline) · [DES-DB-S13-003](../db/03_DES-DB-S13-003_inventory_rework4_db_delta.md) 0.1 · [api_standards.md](../../../../../.agents/rules/api_standards.md) · [agent_architect.md](../../../../../.agents/rules/agent_architect.md) · [DES-UI-S13-002](../ui/02_DES-UI-S13-002_inventory_rework4_ux_ui.md) 0.2 (yêu cầu additive A1–A8, xem §14) · code hiện tại `plugins/inventory/src/main/java/**` |
| Đọc trước / đọc tiếp | SOL-S13-002 0.2, ADR-S13-005..007 0.2, DES-DB-S13-003 0.2, DES-ARCH-S13-002 0.2, DES-UI-S13-002 0.2 (lượt 3: đồng bộ AC/ID sau đối soát) |

---

## 1. Quy ước & bất biến hợp đồng

1. **Base path:** `/api/v1/inventory/**` (không `/api/v1/plugins/runtime/...`). Resource hiện có giữ nguyên `@Path`; endpoint mới nằm dưới các prefix hiện có hoặc `/workspace`, `/scan`.
2. **4 khuôn mẫu bắt buộc** (`api_standards.md` Mục 2):
   - Single: `{success:true, code, message, params:{}, data:{...}}`
   - Paginated: `data:{items:[...], page, size, total_items, total_pages}` — `page` 0-indexed; cấm `content`/`total_elements`; `total_items`/`total_pages` phải là số đếm thật.
   - List: `data:{items:[...]}`
   - Error: `{success:false, code, message, params, errors:[{field, code, params}], timestamp}` — `message` tiếng Anh kỹ thuật; **cấm** chuỗi tiếng Việt/PII trong envelope/`errors`.
3. **`code` UPPER_SNAKE_CASE** từ `InventoryErrorCode` (không string literal rải rác). **`ResponseKey`**: mọi key payload dùng `InventoryResponseKey` + hằng `InventoryResponseKey.Json` (1-1 theo `InventoryContractTest`); DTO là `record` định kiểu, `@JsonProperty(Json.<CONST>)`, `@JsonInclude(NON_NULL)` cho field optional; **cấm** `Map<String,Object>` cho payload nghiệp vụ và cấm `ResponseKey` làm key data access.
4. **Auth/tenant/scope:** `@RequirePermission("inventory:<domain>:<action>")` trên mọi method; tenant/user/permissions/`branchIds` lấy từ `TenantContext` (`guard.tenantId()/actorId()`); không nhận `tenant_id` client; RLS fail-closed. Endpoint có `warehouse_id` gọi `guard.requireWarehouse` (404 `INV_WAREHOUSE_NOT_FOUND`, 403 `INV_WAREHOUSE_FORBIDDEN`). Module `inventory` tắt → Core trả 403 `MODULE_DISABLED_FOR_TENANT` (`params.module="inventory"`) trước resource.
5. **Thời gian & số:** backend nhận/trả ISO-8601 UTC cho `Instant` (query `from`, `to`, `closed_until`, `posting_at`, `hold_expires_at`), `LocalDate` dạng `yyyy-MM-dd`; số dạng JSON number (BigDecimal). FE định dạng hiển thị (SOL §7.2).
6. **Additive:** endpoint cũ giữ method/path/permission/status/field; field mới optional (`NON_NULL`); client cũ đọc bỏ qua field lạ. Thay đổi có chủ đích duy nhất: `ConfigDto`/`ConfigUpdateRequest.near_expiry_days` từ `JsonNode` sang `Integer` (ADR-S13-006 D8; UI cũ chưa dùng) và `AuditLogDto.actor` đổi từ UUID chuỗi sang tên hiển thị/null (AC-30).
7. **Phân trang:** mọi list dùng `InventorySupport.page/size` (size mặc định 20, tối đa 200) cho request client; xử lý nội bộ/export dùng `pageThrough` vòng lặp trang 200 (không hardcode `size=100`, không cắt im lặng). `GET /workspace/branches` và `GET /transfer/{id}/lines` trả List không phân trang vì tập nhỏ (branches) hoặc theo phiếu (lines); nếu lines có thể lớn, dùng `size=200` mặc định và FE gọi tiếp trang — giữ List theo pattern `/receipts/{id}/lines` hiện có.
8. **Lỗi field:** header field = tên JSON snake_case (`warehouse_id`, `reason`, `partial_action`, `checker_user_id`, `scope_type`, `near_expiry_days`, `stale_transit_days`, `mode`, `resolution`, `from`, `to`, `q`, `format`, `branch_id`, `bin_id`, `zone_id`, `rack_id`, `uoms`, `min_qty`, `max_qty`, `safety_stock`). Lỗi theo dòng: `lines[<index>].<field>` (create, index 0-based) hoặc `lines[<line_id>].<field>` (action trên dòng đã có); `params` kèm `line_id`/`line_no`/`sku_id`/giá trị liên quan. Nhiều lỗi cùng lúc: `errors[]` nhiều phần tử; `code` top-level lấy code nghiệp vụ đầu tiên (hoặc `INV_VALIDATION_REQUIRED` nếu chỉ là validation field).
9. **Không đổi:** 13 enum hiện có giữ nguyên giá trị (`InventoryVoucherType`, `InventoryVoucherStatus`, `InventoryStocktakeStatus`, `InventoryPeriodStatus`, `InventoryDiscrepancyResolution`, `InventoryBinMode`, `InventoryWarehouseType`, `InventoryTrackingMode`, `InventorySerialStatus`, `InventoryLotQcStatus`, `InventoryAuditEvent`, `InventoryActiveStatus`, `InventoryCostStatus`); thêm 1 enum `InventoryScanMatchType`. Không thêm giá trị vào `InventoryAuditEvent` (chỉ dùng bộ có sẵn).

---

## 2. Danh mục endpoint: dùng nguyên / sửa / thêm mới

### 2.1. Dùng nguyên (không đổi contract; chỉ thêm ghi chú nếu cần)

| Method + path | Permission | Ghi chú |
| :--- | :--- | :--- |
| `GET /api/v1/inventory/stock-balances/available` | `inventory:stock:read` | Giữ |
| `GET /api/v1/inventory/stock-card` | `inventory:stock:read` | Giữ; `unit_cost` ẩn nếu !`cost:view` |
| `GET /api/v1/inventory/issues/{id}/picking-suggestions?strategy=` | `inventory:voucher:read` | Giữ; strategy `FEFO`/`FIFO`/rỗng; `SERIAL` lọc theo dòng serial (FE dùng pick) |
| `GET /api/v1/inventory/lots`, `GET /api/v1/inventory/serials`, `POST /api/v1/inventory/lots/{id}/qc-hold` | `sku:read` / `sku:manage` (qc-hold) | Giữ; `qc-hold` có audit `LOT/QC` sẵn |
| `GET/POST /api/v1/inventory/reservations`, `GET /{id}`, `POST /{id}/release`, `POST /{id}/cancel` | `inventory:reservation:manage` | Giữ (F-02; P1 UI) |
| `GET /api/v1/inventory/plugin-manifest` | `inventory:config:manage` | Giữ (legacy) |
| `GET /api/v1/inventory/stocktakes/{id}/vouchers` | `inventory:voucher:read` | Giữ |

### 2.2. Sửa additive / bổ sung validation

| Method + path | Permission | Thay đổi (chi tiết §5) |
| :--- | :--- | :--- |
| `GET /warehouses`, `GET /warehouses/{id}` | `warehouse:read` | Enrich `branch_code`, `branch_name` |
| `POST /warehouses`, `PUT /warehouses/{id}`, `PATCH /warehouses/{id}/status` | `warehouse:manage` | Validate `branch_id`; audit CREATE; giữ status/stock check; `warehouse_type`/`bin_mode` bất biến |
| `GET /warehouses/{id}/zones`, `POST /warehouses/{id}/zones`, `POST /zones/{id}/racks` | `warehouse:read/manage` | Validate + audit CREATE |
| `GET /warehouses/{id}/bins`, `POST /warehouses/{id}/bins`, `PATCH /bins/{id}/freeze` | `warehouse:read/manage` | Validate chain; `BinDto` thêm `zone_code/rack_code/freeze_reason/frozen_at`; freeze bắt `reason` + audit |
| `GET /skus`, `GET /skus/{id}`, `POST /skus`, `PUT /skus/{id}`, `PATCH /skus/{id}/status`, `GET /skus/{id}/uoms`, `POST /skus/{id}/uoms` | `sku:read/manage` | `q` gồm `barcode`; `SkuDto` thêm `barcode`,`name_en`; `base_uom_id` optional server-resolve; validate min/max/safety; `UpdateSkuRequest.barcode`; audit CREATE/UPDATE |
| `GET /stock-balances` | `stock:read` | `near_expiry` dùng config `near_expiry_days` (mặc định 7); `StockBalanceDto` thêm `bin_code` |
| `GET /receipts`, `GET /receipts/{id}`, `GET /receipts/{id}/lines`, `POST /receipts`, `POST /receipts/{id}/submit`, `POST /receipts/{id}/receive`, `POST /receipts/{id}/qc` | `voucher:read` / `voucher:manage` / `voucher:post` | Receive: partial_action, bin, serial, audit; QC: actor, serial, audit; `VoucherLineDto` thêm `uom_code/bin_code/sku_name/qc_status`; create audit CREATE |
| `GET /issues`, `GET /issues/{id}`, `GET /issues/{id}/lines`, `POST /issues`, `POST /issues/{id}/pick`, `POST /issues/{id}/post` | `voucher:read` / `voucher:manage` / `voucher:post` | Pick: bin, lot qc/expiry; post audit; create audit |
| `GET /transfers`, `POST /transfers`, `POST /transfers/{id}/dispatch`, `POST /transfers/{id}/receive`, `POST /transfers/{id}/resolve-discrepancy` | `voucher:read` / `voucher:manage` / `post` / `approve` | `bin_id` DTO dòng; mode validate; receive bắt buộc lines đủ + validate; resolve validate; serial; audit |
| `GET /stocktakes`, `POST /stocktakes`, `POST /stocktakes/{id}/start`, `GET /stocktakes/{id}/lines`, `POST /stocktakes/{id}/counts`, `POST /stocktakes/{id}/review`, `POST /stocktakes/{id}/approve?threshold_check=` | `voucher:read` / `stocktake:manage` / `voucher:approve` | scope_type validate + filter; audit; validate counted_qty; `StocktakeSessionDto.scope_type`; blind giữ |
| `POST /vouchers/{id}/reverse` | `voucher:approve` | `reason` bắt buộc; audit REVERSE |
| `GET /period-locks`, `POST /period-locks`, `POST /period-locks/{id}/unlock` | `period:manage` | DTO thêm `closed_at`,`unlock_reason`,`closed_by_name`; enrich tên; audit `PERIOD_CLOSE`/`PERIOD_UNLOCK` |
| `GET /config`, `PUT /config` | `config:manage` | `near_expiry_days` Integer (0..365, mặc định 7); `stale_transit_days` 1..365; costing SoD; validate; audit `CONFIG/UPDATE`; giữ Redis |
| `GET /audit`, `GET /audit/{entityType}/{entityId}` | `audit:read` | Thêm query `actor_id`, `from`, `to`; `actor` = tên hoặc null; giữ `auditTab` (presentational) |
| `GET /reports/xnt` | `stock:read` | `XntRowDto.sku_name`; validate `from`/`to` giữ |
| `GET /reports/xnt/export` | `stock:read` | `branch_id`; `format=csv`; `pageThrough` + 413; CSV mới; `Content-Type`/`Content-Disposition` |
| `GET /reports/aging` | `stock:read` | Giữ; không hỗ trợ by-serial (FE ẩn/ghi rõ) |

### 2.3. Thêm mới (8 endpoint)

| # | Method + path | Permission | Khuôn mẫu | Success code (HTTP) |
| :---: | :--- | :--- | :--- | :--- |
| N1 | `GET /api/v1/inventory/workspace/overview?warehouse_id=` | `inventory:stock:read` | Single | `INV_WORKSPACE_OVERVIEW_SUCCESS` (200) |
| N2 | `GET /api/v1/inventory/workspace/branches` | `inventory:warehouse:read` | Single `{available, items}` | `INV_BRANCH_OPTIONS_SUCCESS` (200) |
| N3 | `GET /api/v1/inventory/scan?q=&warehouse_id=` | `inventory:stock:read` | Single | `INV_SCAN_SUCCESS` (200) |
| N4 | `GET /api/v1/inventory/transfers/{id}` | `inventory:voucher:read` | Single | `INV_TRANSFER_GET_SUCCESS` (200) |
| N5 | `GET /api/v1/inventory/transfers/{id}/lines` | `inventory:voucher:read` | List | `INV_TRANSFER_LINES_SUCCESS` (200) |
| N6 | `GET /api/v1/inventory/transfers/{id}/discrepancies` | `inventory:voucher:read` | List | `INV_TRANSFER_DISCREPANCIES_SUCCESS` (200) |
| N7 | `GET /api/v1/inventory/warehouses/{id}/racks?zone_id=` | `inventory:warehouse:read` | List | `INV_RACK_LIST_SUCCESS` (200) |
| N8 | `PATCH /api/v1/inventory/bins/{id}/default` | `inventory:warehouse:manage` | Single | `INV_BIN_DEFAULT_UPDATED` (200) |

---

## 3. Ma trận quyền endpoint → permission (15 quyền hiệu lực)

| Nhóm chức năng | Endpoint | Permission | V1 | V2 | V3 | V4 |
| :--- | :--- | :--- | :---: | :---: | :---: | :---: |
| Overview/scan | `GET /workspace/overview`, `GET /scan`, `GET /stock-balances*`, `GET /stock-card`, `GET /reports/xnt`, `GET /reports/xnt/export`, `GET /reports/aging` | `inventory:stock:read` (khối overview còn lọc theo permission con) | x | x | x | x |
| Kho & vị trí | `GET /warehouses*`, `GET /workspace/branches`, `GET /warehouses/{id}/zones`, `GET /warehouses/{id}/racks`, `GET /warehouses/{id}/bins` | `inventory:warehouse:read` | x | x | x | x |
| Kho & vị trí (ghi) | `POST/PUT /warehouses`, `PATCH /warehouses/{id}/status`, `POST zones/racks/bins`, `PATCH /bins/{id}/freeze`, `PATCH /bins/{id}/default` | `inventory:warehouse:manage` | | x | | |
| SKU/UoM (đọc) | `GET /skus*`, `GET /skus/{id}/uoms`, `GET /lots`, `GET /serials` | `inventory:sku:read` | x | x | x | x |
| SKU/UoM (ghi) | `POST/PUT/PATCH /skus*`, `POST /skus/{id}/uoms`, `POST /lots/{id}/qc-hold` | `inventory:sku:manage` | | x | | |
| Chứng từ (đọc) | `GET /receipts*`, `GET /issues*`, `GET /transfers*` (gồm N4–N6), `GET /stocktakes`, `GET /stocktakes/{id}/vouchers` | `inventory:voucher:read` | x | x | x | x |
| Lập/submit phiếu | `POST /receipts`, `/{id}/submit`; `POST /issues`; `POST /transfers` | `inventory:voucher:manage` | | x (khi lập) | x (khi lập) | (khi được giao; ẩn/disable nếu thiếu) |
| Ghi sổ/nhận/QC/pick/post/dispatch/receive | `POST /receipts/{id}/receive`, `/{id}/qc`; `POST /issues/{id}/pick`, `/{id}/post`; `POST /transfers/{id}/dispatch`, `/{id}/receive` | `inventory:voucher:post` | | | x (thay mặt có điều kiện) | x |
| Duyệt/đảo/resolve/duyệt kiểm kê | `POST /vouchers/{id}/reverse`; `POST /transfers/{id}/resolve-discrepancy`; `POST /stocktakes/{id}/approve` | `inventory:voucher:approve` | | | x | |
| Kiểm kê | `POST /stocktakes`, `/{id}/start`, `GET /{id}/lines`, `/{id}/counts`, `/{id}/review` | `inventory:stocktake:manage` | | x (khi lập) | x | x |
| Kỳ kho | `GET/POST /period-locks`, `POST /period-locks/{id}/unlock` | `inventory:period:manage` | x | x | x | |
| Chính sách | `GET/PUT /config` | `inventory:config:manage` | x | x | | |
| Giá vốn | `unit_cost`/`stock_value`/`value_delta` trong balance/stock-card (không phải endpoint riêng) | `inventory:cost:view` | | | x (theo chính sách) | |
| Audit | `GET /audit`, `GET /audit/{type}/{id}`, khối `recent_audit` | `inventory:audit:read` | x | x | x | |
| Giữ hàng (P1) | `/reservations*` | `inventory:reservation:manage` | | | x | (khi được giao — P1) |
| Legacy | `GET /plugin-manifest` | `inventory:config:manage` | x | x | | |

> `inventory:stock:write` **không** xuất hiện ở bất kỳ endpoint/guard/UI nào. Role có quyền này (seed cũ) không được cấp hiệu lực thêm; test xác nhận.

---

## 4. DTO mới / bổ sung (record, tên field JSON thực)

### 4.1. DTO mới (Java record trong `InventoryResponseDtos`; `@JsonInclude(NON_NULL)`)

| Record | Field JSON (snake_case) | Kiểu | Ghi chú |
| :--- | :--- | :--- | :--- |
| `WorkspaceOverviewDto` | `generated_at`, `warehouse`, `permissions`, `receipts`, `issues`, `transfers`, `stocktakes`, `master_data`, `policy`, `controls`, `recent_audit` | `Instant`, `WarehouseRefDto`, `List<String>`, các record con, `List<AuditLogDto>` | Khối không đủ quyền = `null` (bị omit); `warehouse` = null nếu không lọc kho |
| `WarehouseRefDto` | `id`, `code`, `name` | `UUID`, `String`, `String` | Kho đang lọc |
| `ReceiptQueueDto` | `ready_to_receive`, `in_qc`, `draft`, `backorder_draft` | `int` × 4 | Count thật |
| `IssueQueueDto` | `draft`, `ready_to_dispatch` | `int` × 2 | |
| `TransferQueueDto` | `ready_to_dispatch`, `in_transit_incoming`, `open_discrepancies` | `int` × 3 | |
| `StocktakeQueueDto` | `draft`, `counting`, `reviewing` | `int` × 3 | |
| `MasterDataChecklistDto` | `warehouses`, `warehouses_without_bins`, `bins`, `frozen_bins`, `skus`, `inactive_skus`, `lots`, `blocked_lots` | `int` × 8 | `warehouses*`/`bins*` theo scope kho; `skus/lots*` toàn tenant |
| `PolicySummaryDto` | `costing_method`, `allow_negative_default`, `require_qc_default`, `near_expiry_days`, `stale_transit_days`, `configured` | `String`, `Boolean` × 2, `Integer` × 2, `boolean` | `configured` = có key Redis |
| `ControlSummaryDto` | `active_periods`, `nearest_closed_until` | `int`, `Instant` | `nearest_closed_until` = min `closedUntil` của kỳ ACTIVE (null nếu không có) |
| `BranchOptionsDto` | `available`, `items` | `boolean`, `List<BranchOptionDto>` | |
| `BranchOptionDto` | `id`, `code`, `name` | `UUID`, `String`, `String` | |
| `ScanResultDto` | `query`, `items` | `String`, `List<ScanMatchDto>` | |
| `ScanMatchDto` | `match_type`, `sku_id`, `sku_code`, `sku_name`, `lot_id`, `lot_no`, `serial_id`, `serial_no`, `bin_id`, `bin_code`, `warehouse_id`, `warehouse_code` | `InventoryScanMatchType`, `UUID`/`String` (optional theo loại match) | Chỉ field liên quan match có giá trị |
| `TransferDiscrepancyDto` | `id`, `voucher_id`, `line_id`, `line_no`, `sku_id`, `sku_code`, `lot_id`, `lot_no`, `dispatched_qty`, `received_qty`, `damaged_qty`, `discrepancy_qty`, `reason_code`, `resolution_status`, `resolved_at`, `resolved_by_name` | `UUID`/`Integer`/`String`/`BigDecimal`/`Instant`/`InventoryDiscrepancyResolution` | `line_no`/`sku_code`/`lot_no`/`resolved_by_name` enrich |
| `InventoryScanMatchType` (enum `api/`) | `SKU_CODE`, `BARCODE`, `LOT_NO`, `SERIAL_NO`, `BIN_CODE` | – | TS mirror 1-1 |

### 4.2. DTO hiện có bổ sung field (additive, optional)

| DTO | Field thêm / đổi | Kiểu | Lý do |
| :--- | :--- | :--- | :--- |
| `WarehouseDto` | `branch_code` (mới) | `String` | Hiển thị chi nhánh; `branch_name` đã có |
| `BinDto` | `zone_code`, `rack_code`, `freeze_reason`, `frozen_at` | `String`/`Instant` | Hiển thị cây + lý do khóa (audit mới nhất) |
| `SkuDto` | `barcode`, `name_en` | `String` | Form/chi tiết SKU |
| `SkuUomDto` | giữ nguyên | – | `barcode` đã trả trong request; không bắt buộc thêm |
| `VoucherLineDto` | `uom_code`, `bin_code`, `sku_name`, `qc_status` | `String` | Dòng phiếu/QC/bin |
| `StockBalanceDto` | `bin_code` | `String` | Cột bin tồn |
| `XntRowDto` | `sku_name` | `String` | Báo cáo/export |
| `PeriodLockDto` | `closed_at`, `unlock_reason`, `closed_by_name` | `Instant`/`String` | Maker/người mở/lý do (AC-14); `unlock_approver_name` đã có |
| `StocktakeSessionDto` | `scope_type` | `String` (`FULL`/`CYCLE`) | Hiển thị phạm vi |
| `StocktakeLineDto` | `lot_no`, `bin_code` | `String` | Enrich hiển thị lô/bin (additive; `lot_id`/`bin_id` đã có) |
| `ConfigDto` | `near_expiry_days` kiểu `Integer` (thay `JsonNode`), mặc định 7 | `Integer` | Validate + nối báo cáo |
| `AuditLogDto` | `actor` đổi ngữ nghĩa: tên hiển thị hoặc `null` (không UUID thô); các field khác giữ | `String` | AC-30; `actor_id` giữ cho kỹ thuật |
| `MutationDto` | giữ nguyên | – | |
| `PickingSuggestionDto`, `LotDto`, `SerialDto`, `ZoneDto`, `RackDto`, `ReservationDto`, `VoucherDto` | giữ nguyên | – | `VoucherDto` đã đủ cho transfer read (direction, from/to warehouse code/name, in_transit_qty) |

### 4.3. Request DTO bổ sung / đổi

| Request | Thay đổi | Ghi chú |
| :--- | :--- | :--- |
| `CreateSkuRequest` | `base_uom_id` optional; `uoms[].uom_id` optional; `uoms[].uom_code` bắt buộc | Server resolves base UoM (ADR-006 D3 / ADR-007 D3) |
| `UpdateSkuRequest` | thêm `barcode` (optional) | Audit before/after gồm barcode |
| `SkuUomRequest` | `uom_code` bắt buộc non-blank; `uom_id` optional (server sinh nếu thiếu) | |
| `CreateTransferRequest` | `mode` optional (`TWO_STEP` mặc định); `TransferLine.bin_id` optional | `mode` khác → 400 |
| `DispatchRequest` | `DispatchLine.bin_id` optional | Lưu `line.bin_id` cho balance theo bin |
| `ReceiveTransferRequest` | `ReceiveTransferLine.bin_id` optional; **lines bắt buộc đủ mọi dòng phiếu** | Bỏ hành vi mặc định nhận đủ |
| `ConfigUpdateRequest` | `near_expiry_days` đổi từ `JsonNode` sang `Integer` (0..365); `stale_transit_days` `Integer` (1..365) | |
| `QcRequest` | giữ nguyên (`line_id`, `pass_qty`, `fail_qty`, `inspector_id`, `attachments`) | Actor lấy từ context, không từ `inspector_id` |
| `ReceiveRequest`, `PickRequest`, `CountRequest`, `ReceiveTransferRequest`, `DispatchRequest` | giữ field `idempotency_key` optional legacy, **bỏ qua** | Không dùng làm identity |
| `CreateStocktakeRequest` | giữ nguyên (`warehouse_id`, `scope_type`, `bin_ids`, `category_ids`, `blind_count`, `employee_ids`, `freeze_bins`) | Validate scope_type; `freeze_bins` lưu nhưng không enforce P0 |

---

## 5. Đặc tả endpoint mới & sửa

### 5.1. Nhập kho — `/api/v1/inventory/receipts` (AC-07/08/09)

- `POST /api/v1/inventory/receipts` (`voucher:manage`; 201 `INV_RECEIPT_CREATED`): giữ body `CreateReceiptRequest`; validate `warehouse_id` (guard), `voucher_type` ∈ enum (4 loại in: `PURCHASE_IN` mặc định, `RETURN_IN`, `OPENING_BALANCE`, `OTHER_IN`; nếu client gửi loại xuất → 400 field `voucher_type`); `lines` không rỗng; mỗi dòng `qty > 0`, `sku_id` tenant; `serial_ids` cho SKU `SERIAL`: kiểm tồn tại cùng tenant + không `IN_STOCK` (hiện có: 404 `INV_SERIAL_DUPLICATE` khi không tìm thấy, 409 khi đã `IN_STOCK`; giữ nguyên). Trả `VoucherDto` (DRAFT); audit `VOUCHER/CREATE` (actor).
- `POST /receipts/{id}/submit` (`voucher:manage`; 200 `INV_RECEIPT_SUBMITTED`): giữ; DRAFT → READY_TO_RECEIVE; sai trạng thái 409 `ERR_VOUCHER_INVALID_STATE` (params `voucher_id`, `current_status`).
- `GET /receipts`, `GET /receipts/{id}`, `GET /receipts/{id}/lines`: giữ; line DTO enrich thêm `uom_code`, `bin_code`, `sku_name`, `qc_status`.
- `POST /receipts/{id}/receive` (`voucher:post`; 200 `INV_RECEIPT_POSTED`): body `ReceiveRequest{lines, partial_action, idempotency_key?}`.
  - Trạng thái cho phép: `READY_TO_RECEIVE`, `PARTIAL_POSTED` (legacy), `IN_QC`; khác → 409 `ERR_VOUCHER_INVALID_STATE` (params `voucher_id`, `current_status`).
  - `lines` không rỗng; mỗi `line_id` thuộc phiếu (404 `INV_VOUCHER_LINE_NOT_FOUND`); `actual_qty > 0` (400 field `lines[<line_id>].actual_qty` `INV_VALIDATION_REQUIRED`).
  - **Thiếu hàng:** nếu bất kỳ dòng có `actual_qty < expected_qty`: `partial_action` phải là `COMPLETE_SHORT` hoặc `BACKORDER` (khác/rỗng → 400 `INV_PARTIAL_ACTION_REQUIRED` field `partial_action` params `line_no`, `expected_qty`, `actual_qty`). `actual_qty > expected_qty`: cho phép (ghi nhận, không `PARTIAL_POSTED`).
  - **Bin:** `bin_id` gửi lên → tồn tại tenant, `warehouse_id == v.toWarehouseId` (400 `INV_BIN_WAREHOUSE_MISMATCH` field `lines[<line_id>].bin_id`), không frozen (409 `INV_BIN_FROZEN` params `bin_id`,`bin_code`,`warehouse_id`); nếu `bin_id` null và kho `bin_mode != NONE` → lấy bin `is_default=true` của kho, không có → 400 `INV_BIN_REQUIRED` field `lines[<line_id>].bin_id` (params `warehouse_id`,`bin_mode`); kho `bin_mode == NONE` → giữ null.
  - **Lô/HSD:** SKU `LOT_EXPIRY`: `lot_no` mặc định `"DEFAULT"`; `expiry_date` lấy từ dòng nhận hoặc `line.expiryDate`; `requireQc` + `LOT_EXPIRY`: tạo/ lấy lot `PENDING`, dòng `qc_status=PENDING`, phiếu `IN_QC` (không post, không cộng incoming); còn lại tạo/ lấy lot `PASS` và post.
  - **Serial:** SKU `SERIAL`: non-QC áp dụng ngay (mỗi id tenant-scoped; không tìm thấy → 404 `ERR_SERIAL_NOT_IN_STOCK` params `serial_no`; nếu serial đã `IN_STOCK` hoặc `IN_TRANSIT`/`ISSUED` → 409 `INV_SERIAL_DUPLICATE` params `serial_no`; đặt `status=IN_STOCK`, `current_warehouse_id=toWarehouseId`, `current_bin_id=binId`, `voucher_id=v.id`); nhánh QC lưu `line.serial_ids`, áp ở `qc` khi Pass. Số serial không bắt buộc bằng `actual_qty` (đơn vị base có thể khác; P0 không ép).
  - **Backorder:** `actual_qty < expected_qty` + `BACKORDER` → tạo phiếu bù `PURCHASE_IN` DRAFT, `voucher_no = <parent>-BO`, `parent_voucher_id`, dòng `backorder_voucher_id`, `adjustIncoming` phần thiếu (giữ logic `ReceiptService.createBackorder`); chỉ tạo 1 phiếu bù cho mỗi phiếu gốc (giữ kiểm đếm hiện tại).
  - **Kết quả:** không QC → `POSTED`, `posting_at`, `posted_by`, `posted_at`; QC → `IN_QC` (đặt `v.postingAt = Instant.now()` cho lần post sau). `posting.checkPeriod` cuối. Audit `VOUCHER/POST` (entity = voucher id; after `{status, posted_by}`) khi `POSTED`.
- `POST /receipts/{id}/qc` (`voucher:post`; 200 `INV_QC_RECORDED`): body `QcRequest{line_id, pass_qty, fail_qty, inspector_id, attachments}`; resource truyền `guard.actorId()`. Chỉ khi phiếu `IN_QC` (khác 409 `ERR_VOUCHER_INVALID_STATE`); `pass_qty + fail_qty == line.actualQty` (sai 422 `INV_QC_SUM_MISMATCH` params `pass_qty`,`fail_qty`,`inspected_qty`; nếu line chưa có `actualQty` → 422 cùng code). Serial: nếu dòng có `serial_ids` và `fail_qty > 0` → 400 field `pass_qty` `INV_VALIDATION_REQUIRED` params `fail_qty`; nếu `pass_qty > 0` áp serial (như receive). Lưu `QcInspection` (`inspector_id` từ request; ghi rõ SoD QC là P1); lot `qcStatus = PASS` nếu fail=0, `FAIL` nếu fail>0; `line.qcStatus = result`; post phần Pass; `v.status=POSTED`; `postedBy = actorId`; audit `VOUCHER/POST` (actor) + giữ audit `LOT/QC`? (hiện `qc` không ghi audit LOT — audit `VOUCHER/POST` đủ P0; nếu muốn thêm `LOT/QC` dùng cùng actor).

### 5.2. Xuất kho — `/api/v1/inventory/issues` (AC-07/10)

- `POST /api/v1/inventory/issues` (`voucher:manage`; 201 `INV_ISSUE_CREATED`): giữ `CreateIssueRequest`; `from_warehouse_id` guard; `voucher_type` ∈ loại xuất (`DELIVERY_OUT` mặc định, `INTERNAL_ISSUE`, `SUPPLIER_RETURN`, `DISPOSAL_OUT`, `OTHER_OUT`; loại nhập → 400 field `voucher_type`); `lines` không rỗng; `qty > 0`; `bin_id` optional (validate nếu có); dòng DRAFT. Audit `VOUCHER/CREATE`.
- `GET /issues`, `GET /issues/{id}`, `GET /issues/{id}/lines`: giữ; line enrich như §5.1.
- `GET /issues/{id}/picking-suggestions?strategy=FEFO|FIFO` (`voucher:read`): giữ logic (FEFO theo `expiry_date` gần nhất, FIFO theo balance id; lọc lot `PASS` + chưa hết hạn; trả `sku_code`,`sku_name`,`lot_no`,`bin_code`); gợi ý không thay đổi schema; nếu `bin_mode != NONE`, gợi ý trả `bin_id`/`bin_code` của balance theo bin (đã có `binId` trên balance). `suggested_qty` là số khả dụng gợi ý (available) tại lô/bin; UI hiển thị nhãn “khả dụng gợi ý” và lý do theo `strategy` (FEFO/FIFO/SERIAL) — không thêm field/DTO (đủ AC-10).
- `POST /issues/{id}/pick` (`voucher:post`; 200 `INV_ISSUE_PICKED`): chỉ `DRAFT` (khác 409 `ERR_VOUCHER_INVALID_STATE`); `lines` không rỗng; `picked_qty > 0`; `line_id` thuộc phiếu; `picked_qty` quy đổi base theo `line.uomId`.
  - `lot_id` tường minh hoặc tự chọn FEFO nếu SKU `LOT_EXPIRY` và thiếu lot (giữ logic hiện tại); nếu lot được chọn: phải tồn tại tenant (404 `INV_LOT_NOT_FOUND` params `lot_id`), `qcStatus == PASS` (khác → 422 `INV_LOT_BLOCKED` params `lot_id`,`qc_status`,`sku_id`), `expiryDate == null || !expiryDate.isBefore(today)` (quá hạn → 422 `INV_LOT_EXPIRED` params `lot_id`,`expiry_date`,`sku_id`).
  - `bin_id`: validate thuộc `fromWarehouseId`, không frozen; nếu null + `bin_mode != NONE` → default bin hoặc 400 `INV_BIN_REQUIRED` field `lines[<line_id>].bin_id`.
  - `serial_ids`: giữ kiểm hiện có (404 `ERR_SERIAL_NOT_IN_STOCK`; 422 `ERR_SERIAL_NOT_IN_STOCK` nếu status ≠ `IN_STOCK`; 422 `ERR_SERIAL_WRONG_WAREHOUSE` params `serial_no`,`expected_warehouse_id`,`actual_warehouse_id`); lưu `line.serialIds`.
  - Khả dụng: `lockBalance(tenant, fromWarehouseId, binId, skuId, lotId)`; `available < qty` → 422 `ERR_INSUFFICIENT_AVAILABLE_STOCK` params `sku_id`,`warehouse_id`,`available`,`requested` (+ `lot_id` nếu có) — field `lines[<line_id>].picked_qty` để FE gắn dòng (giữ code + params; `errors[].field` bổ sung).
  - Cập nhật `line.actualQty/baseQty/lotId/binId`; `v.status=READY_TO_DISPATCH`.
- `POST /issues/{id}/post` (`voucher:post`; 200 `INV_ISSUE_POSTED`): chỉ `READY_TO_DISPATCH`; SoD cho `DISPOSAL_OUT`/`OPENING_BALANCE` khi actor == creator (403 `SOD_VIOLATION`); kỳ khóa 422 `ERR_PERIOD_CLOSED`; post từng dòng `actualQty` âm; consume reservation nếu `reference_type` chứa `RESERVATION`; serial `ISSUED` + `voucher_id`; `v.status=POSTED`; audit `VOUCHER/POST`.

### 5.3. Chuyển kho — `/api/v1/inventory/transfers` (AC-07/11)

- `GET /transfers?direction=&status=&page=&size=` (`voucher:read`): giữ (paged, enrich).
- `GET /transfers/{id}` (N4; `voucher:read`; 200 `INV_TRANSFER_GET_SUCCESS`): `VoucherDto`; 404 `ERR_VOUCHER_NOT_FOUND` params `voucher_id`; kiểm tenant/scope 2 kho (nếu caller ngoài scope `from`/`to` → vẫn 403 khi thao tác; đọc list hiện không lọc scope — P0 giữ hành vi list; endpoint detail chỉ kiểm tenant).
- `GET /transfers/{id}/lines` (N5; `voucher:read`; 200 `INV_TRANSFER_LINES_SUCCESS`): `{items:[VoucherLineDto]}` sắp theo `line_no`; enrich `sku_code`, `sku_name`, `uom_code`, `lot_no`, `expiry_date`, `bin_code`, `serial_ids`; 404 `ERR_VOUCHER_NOT_FOUND` nếu phiếu không tồn tại/khác tenant.
- `GET /transfers/{id}/discrepancies` (N6; `voucher:read`; 200 `INV_TRANSFER_DISCREPANCIES_SUCCESS`): `{items:[TransferDiscrepancyDto]}` sắp theo `line_no`,`id`; enrich `line_no`, `sku_code`, `lot_no`, `resolved_by_name`; phiếu không tồn tại → 404 `ERR_VOUCHER_NOT_FOUND`; không có lệch → `items: []`.
- `POST /transfers` (`voucher:manage`; 201 `INV_TRANSFER_CREATED`): `fromWarehouseId`, `toWarehouseId` guard; cùng kho → 409 `INV_SAME_WAREHOUSE_ONE_STEP`; `mode` rỗng/`TWO_STEP` hợp lệ, khác → 400 field `mode`; `lines` không rỗng; mỗi dòng `sku_id` tenant, `qty > 0`, `bin_id` nếu có validate thuộc `fromWarehouseId` + không frozen (bin null + `from.binMode != NONE` → default/400 `INV_BIN_REQUIRED`? P0: chỉ bắt buộc bin ở dispatch nếu chưa có; đơn giản hóa: validate/điền bin tại `create` khi `from.binMode != NONE`, lưu `line.binId`); lưu `line.binId`; `voucherType=TRANSFER_OUT`, `status=READY_TO_DISPATCH`; audit `VOUCHER/CREATE`.
- `POST /transfers/{id}/dispatch` (`voucher:post`; 200 `INV_TRANSFER_DISPATCHED`): chỉ `READY_TO_DISPATCH` (khác 409 `ERR_VOUCHER_INVALID_STATE`); mỗi dòng: bin = `req.lines.bin_id` hoặc `line.binId` (validate thuộc kho đi, không frozen; nếu null + `bin_mode != NONE` → default/400 `INV_BIN_REQUIRED`); SKU `SERIAL`: `serial_ids` từ `DispatchLine` hoặc `line.serialIds`, phải tồn tại tenant, `status == IN_STOCK`, `currentWarehouseId == fromWarehouseId` → đặt `IN_TRANSIT`; khả dụng balance nguồn (theo bin) `>= baseQty` (422 `ERR_INSUFFICIENT_AVAILABLE_STOCK` field `lines[<line_id>].qty`); post âm (`TRANSFER_OUT`, line bin); `adjustInTransit(dest, sku, lot, baseQty)`; lưu `line.receivedQty=0`, `line.binId`; `v.status=IN_TRANSIT`; outbox `TRANSFER_IN_TRANSIT` (giữ); audit `VOUCHER/STATUS_CHANGE`.
- `POST /transfers/{id}/receive` (`voucher:post`; 200 `INV_TRANSFER_RECEIVED`): chỉ `IN_TRANSIT` (khác 404 `INV_TRANSIT_NOT_FOUND` giữ code hiện tại hoặc 409 — giữ 404 `INV_TRANSIT_NOT_FOUND` params `voucher_id` theo code hiện tại).
  - **Bắt buộc `lines`:** không rỗng; tập `line_id` phải bằng đúng tập dòng của phiếu (thiếu/thừa/trùng → 400 `INV_VALIDATION_REQUIRED` field `lines` params `missing`/`unexpected`/`duplicate`).
  - Mỗi dòng: `received_qty >= 0`, `damaged_qty >= 0` (400 field `lines[<line_id>].received_qty|damaged_qty`); `received_qty + damaged_qty <= dispatched_qty` (400 field `lines[<line_id>].damaged_qty` params `dispatched_qty`,`received_qty`,`damaged_qty`); `gap = dispatched_qty - received_qty`; nếu `gap > 0` → `reason_code` non-blank (400 `INV_DISCREPANCY_REASON_REQUIRED` field `lines[<line_id>].reason_code`).
  - Bin đích: `bin_id` request hoặc null; nếu có validate thuộc `toWarehouseId`, không frozen; nếu null + `to.binMode != NONE` → bin default hoặc 400 `INV_BIN_REQUIRED` field `lines[<line_id>].bin_id`.
  - Thực thi: `adjustInTransit(dest, sku, lot, -dispatched_qty)`; nếu `received_qty > 0` post dương vào `toWarehouseId` (bin đích); lưu `line.receivedQty = received`; `line.binId = bin`; serial (nếu có): `status=IN_STOCK`, `currentWarehouseId=toWarehouseId`, `currentBinId=bin`; nếu `gap != 0`: tạo `TransferDiscrepancy` (`dispatchedQty`, `receivedQty`, `damagedQty`, `discrepancyQty=gap`, `reasonCode`, `resolutionStatus=OPEN`) và `v.status=RECEIVED_WITH_DISCREPANCY`; nếu mọi dòng `gap == 0` → `v.status=POSTED`, `postedAt`, `postedBy`. Audit `VOUCHER/POST` khi POSTED, `VOUCHER/UPDATE`/`TRANSFER_DISCREPANCY/CREATE`? (tối thiểu: `VOUCHER/POST` khi POSTED; khi lệch ghi `TRANSFER_DISCREPANCY/CREATE` với reasonCode).
- `POST /transfers/{id}/resolve-discrepancy` (`voucher:approve`; 200 `INV_DISCREPANCY_RESOLVED`): chỉ phiếu `RECEIVED_WITH_DISCREPANCY` (khác 409 `ERR_VOUCHER_INVALID_STATE` params `voucher_id`,`current_status`); `line_id` thuộc phiếu (404 `INV_VOUCHER_LINE_NOT_FOUND`); có discrepancy `OPEN` cho dòng (khác 404 `INV_DISCREPANCY_REQUIRED` params `line_id`); SoD `v.createdBy != actorId` (403 `SOD_VIOLATION` params `actor_id`,`maker_id`); `resolution ∈ {DISPOSED, COMPENSATED, CLEARED}` (khác → 400 field `resolution` `INV_VALIDATION_REQUIRED`); `reason` non-blank (400 `INV_DISCREPANCY_REASON_REQUIRED` field `reason`); `in_transit_qty == 0` (409 `INV_TRANSIT_NOT_ZERO` params `in_transit_qty`); đặt `resolutionStatus`, `resolvedBy=actorId`, `resolvedAt=now`; `v.status=POSTED`, `postedAt`, `postedBy`; audit `TRANSFER_DISCREPANCY/UPDATE` (entity = disc.id, reason, after resolution) + `VOUCHER/POST`.
  - Ghi chú nghiệp vụ: phần lệch đã phản ánh vào tồn khi receive (kho đi giảm đủ, kho đích nhận `received_qty`); resolve chỉ là đánh dấu phê duyệt/xử lý lệch, **không** post thêm tồn (giữ hành vi hiện tại); `damaged_qty` lưu để báo cáo, không tự hủy tồn.

### 5.4. Kiểm kê — `/api/v1/inventory/stocktakes` (AC-07/12)

- `GET /stocktakes?status=&warehouse_id=&page=&size=` (`voucher:read`): giữ; `StocktakeSessionDto` thêm `scope_type`.
- `POST /stocktakes` (`stocktake:manage`; 201 `INV_STOCKTAKE_CREATED`): `warehouse_id` guard; `scope_type` rỗng → `FULL`; phải ∈ {`FULL`,`CYCLE`} khác → 400 field `scope_type` `INV_VALIDATION_REQUIRED`; `bin_ids`/`category_ids` optional (mảng UUID, validate UUID nếu client gửi JSON không hợp lệ Jackson đã chặn); **`bin_ids` nếu gửi: từng bin phải tồn tại cùng tenant và thuộc `warehouse_id` (khác → 400 `INV_BIN_WAREHOUSE_MISMATCH` field `bin_ids` params `bin_id`,`warehouse_id`), không `is_frozen` (frozen → 409 `INV_BIN_FROZEN` field `bin_ids` params `bin_id`,`bin_code`,`warehouse_id` — bin khóa không dùng được khi kiểm kê, AC-05)**; `blind_count` boolean; `freeze_bins` lưu nhưng không enforce P0; audit `STOCKTAKE_SESSION/CREATE`.
- `POST /stocktakes/{id}/start` (`stocktake:manage`; 200 `INV_STOCKTAKE_STARTED`): resource truyền `actorId`; chỉ `DRAFT` (khác 409 `INV_STOCKTAKE_INVALID_STATE`); snapshot `snapshotAt=now`; tạo `StocktakeLine` cho các `StockBalance` của kho (`tenantId`, `warehouseId`) **lọc theo** `bin_ids` nếu session có (balance.binId ∈ binIds) và `category_ids` nếu có (Sku.categoryId ∈ categoryIds; lấy sku id liên quan bằng `SkuRepository.find("tenantId = ?1 and categoryId in ?2", ...)`); **bỏ qua balance có `binId` trỏ bin `isFrozen=true` (không tạo dòng kiểm kê cho bin khóa — AC-05; `bin_ids` frozen đã bị chặn ở create)**; `system_qty = onHandQty ?? 0`; `counted_qty=0`; `status="COUNTING"`; `session.status=COUNTING`; audit `STOCKTAKE_SESSION/UPDATE` (after `{status:"COUNTING", snapshot_at, lines: n}`).
- `GET /stocktakes/{id}/lines?page=&size=` (`stocktake:manage`; 200 `INV_STOCKTAKE_LINES_SUCCESS` paged): giữ; khi `blind_count=true && status=COUNTING`: `system_qty=null`, `variance_qty=null` (bỏ key); ngược lại trả đủ; enrich `sku_code`, `lot_no`, `bin_code` (additive).
- `POST /stocktakes/{id}/counts` (`stocktake:manage`; 200 `INV_STOCKTAKE_COUNT_SAVED`): chỉ `COUNTING` (khác 409 `INV_STOCKTAKE_NOT_COUNTING`); `lines` không rỗng; mỗi dòng `line_id` thuộc session (404 `INV_STOCKTAKE_LINE_NOT_FOUND`); `counted_qty >= 0` (400 field `lines[<line_id>].counted_qty`); **chỉ lưu dòng gửi lên** (không ghi 0 cho dòng khác); `recount_count += 1`, `status="RECOUNT"`, `counted_at=now`. FE `pageThrough` tải đủ dòng trước khi đếm.
- `POST /stocktakes/{id}/review` (`stocktake:manage`; 200 `INV_STOCKTAKE_REVIEWED`): resource truyền `actorId`; chỉ `COUNTING` (khác 409 `INV_STOCKTAKE_INVALID_STATE`); `status=REVIEWING`; mọi dòng `status="REVIEWED"`; audit `STOCKTAKE_SESSION/UPDATE`.
- `POST /stocktakes/{id}/approve?threshold_check=true|false` (`voucher:approve`; 200 `INV_STOCKTAKE_POSTED`): chỉ `REVIEWING` (khác 409 `INV_STOCKTAKE_INVALID_STATE`); SoD `session.createdBy != actorId` (403 `SOD_VIOLATION` params `actor_id`,`maker_id`); `posting.checkPeriod(now)` (422 `ERR_PERIOD_CLOSED`); với từng dòng `variance = countedQty - systemQty`: nếu `threshold_check=true && abs(variance) > 1` → 422 `INV_VARIANCE_THRESHOLD` params `variance_qty`, `line_id` (field `lines[<line_id>].variance_qty` để FE gắn dòng); `variance == 0` → `status="RECONCILED"`, bỏ qua; khác → tạo voucher `STOCKTAKE_GAIN`/`STOCKTAKE_LOSS` POSTED (`fromWarehouseId=session.warehouseId`, `referenceType=STOCKTAKE`, `referenceId=session.id`), 1 dòng `qty=abs(variance)`, bin=`line.binId`, `lotId=line.lotId`, post `qtyDelta=variance`, `movementType STOCKTAKE_GAIN/LOSS`; `line.status="RECONCILED"`; cuối cùng `session.status=POSTED`; audit `STOCKTAKE_SESSION/POST` (after `{status:"POSTED"}`) + `VOUCHER/POST` cho mỗi phiếu (tùy chọn; tối thiểu STOCKTAKE_SESSION/POST).
  - Không kiểm bin frozen cho dòng kiểm kê (balance đã nằm trong bin; ghi rõ). Không tạo audit/ledger trùng khi gọi lặp (status POSTED → 409).

### 5.5. Đảo chứng từ — `POST /api/v1/inventory/vouchers/{id}/reverse` (AC-13)

- `voucher:approve`; 200 `INV_VOUCHER_REVERSED`; `ReverseRequest{reason, posting_at?, checker_user_id?}`.
- Validate `reason` non-blank → 400 field `reason` `INV_VALIDATION_REQUIRED` (mới so với code hiện tại); `posting_at` nếu có phải ISO-8601 hợp lệ (`InventorySupport.parseInstant` không dùng ở đây vì DTO Instant; Jackson chặn → 400 `INV_VALIDATION_REQUIRED` field `posting_at` qua mapper toàn cục); `posting_at` mặc định `now`.
- Chỉ gốc `POSTED` (khác 409 `ERR_VOUCHER_IMMUTABLE` params `voucher_id`,`status`); kỳ khóa `posting.checkPeriod(postingAt)` (422 `ERR_PERIOD_CLOSED`); SoD `original.createdBy != actorId` (403 `SOD_VIOLATION`); kiểm âm lịch sử (422 `ERR_REVERSAL_WOULD_NEGATIVE`); tạo phiếu `REVERSAL` `POSTED` (`reversal_of_id=original.id`, `reference_type="REVERSAL"`, `reference_id=original.id`, dòng âm, post), gốc → `REVERSED`; outbox `VOUCHER_REVERSED`; audit `VOUCHER/REVERSE` (entity = original.id; before `{status:"POSTED"}`, after `{status:"REVERSED", reversal_id}`, reason).
- `checker_user_id` legacy optional: không dùng cho SoD (actor là người đảo); giữ nhận field để tương thích.

### 5.6. Kho, Zone/Rack/Bin & SKU/UoM (AC-05/06)

- `GET /warehouses` / `GET /warehouses/{id}`: `WarehouseDto` enrich `branch_code`, `branch_name` (port optional; null nếu thiếu).
- `POST /warehouses`: `warehouse_type`, `bin_mode` validate enum (mặc định `PHYSICAL`, `NONE`); `branch_id` nếu có + port khả dụng → phải tồn tại (400 `INV_BRANCH_NOT_FOUND` field `branch_id` params `branch_id`); `bin_mode=NONE` tạo bin `DEFAULT` (`is_default=true`, `name="Default bin"`) như hiện tại; audit `WAREHOUSE/CREATE`.
- `PUT /warehouses/{id}`: chỉ `name`, `name_en`, `branch_id` (validate như trên), `require_qc`, `allow_negative_stock`, `custom_fields_data`, `form_version`; `warehouse_type`/`bin_mode` **không đổi** (không có trong DTO; bất biến); audit `WAREHOUSE/UPDATE` (before/after chi tiết hơn: gồm name/nameEn/branchId/requireQc/allowNegativeStock/formVersion — giữ format cũ hoặc object JSON, test theo hành vi).
- `PATCH /warehouses/{id}/status`: giữ; vô hiệu hóa khi còn tồn → 409 `INV_WAREHOUSE_HAS_STOCK` (params `warehouse_id`).
- `GET /warehouses/{id}/zones`: giữ (List `ZoneDto`).
- `POST /warehouses/{id}/zones?code=&name=&sort_order=` (giữ query param hiện tại; nếu muốn body `CreateZoneRequest` thì không đổi contract cũ — **giữ query param** như code; DES-UI form gửi query): validate; audit `WAREHOUSE_ZONE/CREATE`.
- `POST /zones/{id}/racks` body `CreateRackRequest{code,name,sort_order}`: zone tồn tại tenant (404 `INV_ZONE_NOT_FOUND`); trùng code trong zone → 409 `INV_RACK_CODE_EXISTS`; audit `WAREHOUSE_RACK/CREATE`.
- `GET /warehouses/{id}/racks?zone_id=` (N7): `warehouse:read`; `guard.requireWarehouse`; trả List `{items:[RackDto]}` lọc `tenantId`,`warehouseId`(+`zoneId`) sắp `code`; 404 `INV_WAREHOUSE_NOT_FOUND`.
- `GET /warehouses/{id}/bins?zone_id=&rack_id=&is_frozen=&page=&size=`: giữ; `BinDto` enrich `zone_code`, `rack_code`, `freeze_reason`, `frozen_at`.
- `POST /warehouses/{id}/bins` body `CreateBinRequest{zone_id,rack_id,code,name}`: `guard.requireWarehouse`; validate zone/rack như ADR-007 D3 (400 `INV_ZONE_WAREHOUSE_MISMATCH` field `zone_id`; `INV_RACK_WAREHOUSE_MISMATCH`/`INV_RACK_ZONE_MISMATCH` field `rack_id`; 404 `INV_ZONE_NOT_FOUND`/`INV_BIN_NOT_FOUND` tương ứng nếu không tồn tại tenant); trùng code → 409 `INV_BIN_CODE_EXISTS`; audit `WAREHOUSE_BIN/CREATE`.
- `PATCH /bins/{id}/freeze` body `FreezeRequest{frozen, reason}`: `warehouse:manage`; bin tồn tại tenant (404 `INV_BIN_NOT_FOUND`); `reason` non-blank (400 field `reason` `INV_VALIDATION_REQUIRED`); set `isFrozen`; audit `WAREHOUSE_BIN/STATUS_CHANGE` (before/after `{is_frozen}`, reason); trả `BinDto` (có `freeze_reason`/`frozen_at` từ audit mới nhất khi frozen).
- `PATCH /bins/{id}/default` (N8): `warehouse:manage`; bin tồn tại tenant; clear `isDefault=false` mọi bin khác cùng kho; set bin `isDefault=true`; audit `WAREHOUSE_BIN/STATUS_CHANGE` before/after `{is_default}`; trả `BinDto`; 404 `INV_BIN_NOT_FOUND`.
- `GET /skus?q=&category_id=&tracking_mode=&page=&size=`: `q` khớp `sku_code` hoặc `barcode` (không phân biệt hoa thường, chứa chuỗi); `SkuDto` thêm `barcode`, `name_en`.
- `POST /skus`: body `CreateSkuRequest`; `sku_code`,`name` bắt buộc (400 field tương ứng); trùng `sku_code` → 409 `INV_SKU_CODE_EXISTS`; `tracking_mode` mặc định `NONE`; UoM: phải có đúng 1 dòng `is_base=true` (0 → 422 `INV_UOM_CONVERSION_MISSING` field `uoms`; >1 → 409 `INV_BASE_UOM_CONFLICT`); mỗi dòng `uom_code` non-blank (400 field `uoms[<index>].uom_code`), `conversion_factor > 0` (400 field `uoms[<index>].conversion_factor` `INV_UOM_CONVERSION_MISSING`), base factor = 1 (khác 409 `INV_BASE_UOM_CONFLICT`); `uom_id` null → server sinh UUID; `base_uom_id` request (nếu có) phải khớp base row (`uom_id`/nếu null server sinh) khác → 409 `INV_BASE_UOM_CONFLICT`; `min_qty` mặc định 0, `safety_stock` mặc định 0, các giá trị < 0 → 400 field tương ứng; `max_qty != null && max_qty < minQty` → 400 field `max_qty`; audit `SKU/CREATE`; trả `SkuDto`.
- `PUT /skus/{id}`: `UpdateSkuRequest` thêm `barcode`; validate min/max/safety như trên (chỉ khi có gửi); audit `SKU/UPDATE` (before/after gồm barcode).
- `PATCH /skus/{id}/status`: giữ; vô hiệu hóa còn tồn → 409 `INV_SKU_HAS_STOCK`.
- `GET /skus/{id}/uoms`, `POST /skus/{id}/uoms`: validate `uom_code` non-blank, `conversion_factor > 0`; `uom_id` null → server sinh; `is_base=true` phải trùng `sku.baseUomId` và chưa có base khác (409 `INV_BASE_UOM_CONFLICT`), trùng `uomId` → 409 `INV_UOM_DUPLICATE`; `uom_code` bắt buộc (không fallback UUID string — nếu thiếu 400 field `uom_code`).

### 5.7. Tồn kho, báo cáo, export (AC-04/17/19)

- `GET /stock-balances`: giữ filter `warehouse_id`,`sku_id`,`lot_id`,`view`,`below_min`,`near_expiry`,`q`,`page`,`size`; `near_expiry=true` → dùng `nearExpiryDays = config.nearExpiryDays` (mặc định 7): giữ balance có lot `expiry_date != null && expiry_date >= today && expiry_date <= today.plusDays(N)`, loại lot `qcStatus=BLOCKED/FAIL/EXPIRED`? (giữ logic hiện tại chỉ lọc expiry; bổ sung loại `EXPIRED`? Không đổi ngoài phạm vi: giữ chỉ lọc expiry theo N, ghi rõ); `StockBalanceDto.bin_code` enrich.
- `GET /reports/xnt?from=&to=&warehouse_id=&branch_id=&category_id=&sku_id=&lot_id=&page=&size=`: giữ; `from`/`to` bắt buộc, `from > to` hoặc thiếu → 400 `INV_DATE_RANGE_INVALID` field `from`/`to`; `XntRowDto` thêm `sku_name`; công thức giữ (`closing = opening + received - issued`).
- `GET /reports/xnt/export?from=&to=&warehouse_id=&branch_id=&category_id=&sku_id=&lot_id=&format=csv`: `@Produces("text/csv")`; `format` rỗng/`csv` → OK, khác → 400 `INV_EXPORT_FORMAT_UNSUPPORTED` field `format` params `format`; gọi `xnt(...,0,1)` lấy `totalItems`; `totalItems > maxExportRows (20000)` → 413 `INV_EXPORT_TOO_LARGE` params `max_rows=20000` (không cắt); ngược lại `pageThrough` các trang 200 (tối đa 100 trang) gom đủ `totalItems` dòng; CSV UTF-8 BOM (`EF BB BF`), header `sku_code,sku_name,opening_qty,received_qty,issued_qty,closing_qty`, dòng dữ liệu tương ứng (số thập phân dùng `stripTrailingZeros().toPlainString()`: `10.500000` → `10.5`, `0.000000` → `0`; test cố định); `Content-Disposition: attachment; filename="inventory-xnt.csv"`; `X-Content-Type-Options: nosniff`; không trả JSON envelope (file nhị phân/text).
- `GET /reports/aging?warehouse_id=&bucket=&page=&size=`: giữ; bucket `NO_EXPIRY|EXPIRED|0_30|31_90|OVER_90`; không hỗ trợ `by-serial` (FE ẩn/ghi rõ; P1).
- `GET /stock-card`: giữ; `unit_cost` null nếu thiếu `cost:view`.

### 5.8. Kỳ kho — `/api/v1/inventory/period-locks` (AC-14)

- `GET /period-locks?page=&size=` (`period:manage`; 200 `INV_PERIOD_LIST_SUCCESS`): giữ paged; `PeriodLockDto` thêm `closed_at`, `unlock_reason`, `closed_by_name`; `unlock_approver_name` enrich (port optional, fallback null); `status` suy từ `unlocked_at` (`ACTIVE`/`UNLOCKED`).
- `POST /period-locks` (`period:manage`; 201 `INV_PERIOD_CLOSED`): body `PeriodLockRequest{period_month, closed_until}`; thiếu field → 400 field `period_month`/`closed_until`; trùng `period_month` tenant → 409 `INV_PERIOD_OVERLAP` params `period_month`; tạo `PeriodLock` (`closedBy=actorId`, `closedAt=now`); audit `PERIOD_LOCK/PERIOD_CLOSE` (entity = lock.id, after `{period_month, closed_until}`); outbox `PERIOD_CLOSED` (giữ); trả DTO.
- `POST /period-locks/{id}/unlock` (`period:manage`; 200 `INV_PERIOD_UNLOCKED`): giữ validate hiện có: `reason` non-blank (400 `INV_PERIOD_UNLOCK_REASON_REQUIRED` field `reason`), `checker_user_id` non-blank + UUID hợp lệ (400 `INV_VALIDATION_REQUIRED` field `checker_user_id`), SoD `checker != closedBy && checker != actorId` (403 `SOD_VIOLATION` params `actor_id`,`maker_id`,`checker_id`); set `unlockedAt=now`, `unlockReason=reason`, `unlockApproverId=checker`; audit `PERIOD_LOCK/PERIOD_UNLOCK` (entity=lock.id, reason=reason, after `{unlocked_at, unlock_approver_id}`); trả DTO.
- Kỳ ACTIVE chặn mọi post/reverse/approve có `posting_at <= closed_until` bằng 422 `ERR_PERIOD_CLOSED` (params `closed_until`, `posting_at`) — giữ `InventoryPostingService.requireOpenPeriod`.

### 5.9. Chính sách kho — `/api/v1/inventory/config` (AC-16)

- `GET /config` (`config:manage`; 200 `INV_CONFIG_GET_SUCCESS`): trả `ConfigDto{costing_method, allow_negative_default, require_qc_default, near_expiry_days, stale_transit_days}` từ Redis; thiếu/không đọc được → mặc định `"AVCO", false, false, 7, 3` (không 5xx khi đọc; lỗi Redis đọc → fallback mặc định, ghi log mức warn không PII); `near_expiry_days` luôn là số nguyên (giá trị cũ `[]` → 7); `costing_method` chỉ `"AVCO"` (nếu Redis có giá trị khác, chuẩn hóa trả `AVCO`? Không: trả đúng giá trị đã lưu nếu là chuỗi, nhưng PUT khác AVCO bị chặn; mặc định `AVCO`).
- `PUT /config` (`config:manage`; 200 `INV_CONFIG_UPDATED`): body `ConfigUpdateRequest{costing_method?, allow_negative_default?, require_qc_default?, near_expiry_days?, stale_transit_days?}`; `costing_method` nếu khác giá trị hiện tại → 403 `SOD_VIOLATION` (params `actor_id`,`maker_id`); `near_expiry_days` nếu có phải 0..365 (400 field `near_expiry_days` params `min=0`,`max=365`); `stale_transit_days` 1..365 (400 field `stale_transit_days`); merge với hiện tại; đọc/ghi Redis; nếu Redis lỗi → 503 `INV_CROSS_PLUGIN_UNAVAILABLE` params `retry_after=1` và **không** ghi audit; nếu thành công → audit `CONFIG/UPDATE` (`entity_id=tenantId`, before/after, actor); trả `ConfigDto` mới.

### 5.10. Audit đọc — `/api/v1/inventory/audit` (AC-17/22)

- `GET /audit?entity_type=&entity_id=&actor_id=&from=&to=&auditTab=&page=&size=` (`audit:read`; 200 `INV_AUDIT_LIST_SUCCESS` paged): `entity_type` chuẩn hóa uppercase; `entity_id`/`actor_id` parse UUID (sai → 400 field `entity_id`/`actor_id` `INV_VALIDATION_REQUIRED`); `from`/`to` ISO-8601 (sai → 400 field `from`/`to`; `from > to` → 400 `INV_DATE_RANGE_INVALID` field `from`); lọc `tenantId`, `entityType`, `entityId`, `actorId`, `createdAt >= from`, `createdAt <= to`, sắp `createdAt desc, id desc`; `auditTab` nhận `approval|diff|lineage` (không lọc dữ liệu — FE phân nhóm; sai giá trị chuẩn hóa `approval` như hiện tại); `actor` enrich tên/null.
- `GET /audit/{entityType}/{entityId}` (`audit:read`; 200 `INV_AUDIT_GET_SUCCESS`): giữ; `entityId` UUID (sai 400 field `entity_id`); không có → 404 `INV_AUDIT_NOT_FOUND` params `entity_type`,`entity_id`; enrich actor.

### 5.11. Overview, branches, scan (N1–N3)

- `GET /workspace/overview?warehouse_id=`: xem ADR-S13-005 D4 + DES-ARCH §5. Query `warehouse_id` optional UUID (sai → 400 `INV_VALIDATION_REQUIRED` field `warehouse_id` do JAX-RS/RESTEasy hoặc parse tay trả 400); 200 Single `INV_WORKSPACE_OVERVIEW_SUCCESS`; data `WorkspaceOverviewDto`; 403 `INV_WAREHOUSE_FORBIDDEN`; 404 `INV_WAREHOUSE_NOT_FOUND`. Count query không dùng `size=100`; không trả `Map`.
  - `backorder_draft`: voucher `PURCHASE_IN`, status `DRAFT`, `parentVoucherId != null`, `toWarehouseId ∈ scope`.
  - `transfers.in_transit_incoming`: `TRANSFER_OUT`, status `IN_TRANSIT`, `toWarehouseId ∈ scope`; `open_discrepancies`: `TransferDiscrepancy` `resolutionStatus=OPEN` thuộc voucher `TRANSFER_OUT` có `toWarehouseId ∈ scope` (2 bước query: voucher ids → count disc).
  - `master_data.warehouses_without_bins`: kho trong scope có `binMode != NONE` và count bin của kho = 0; `blocked_lots`: `Lot.qcStatus=BLOCKED`; `inactive_skus`: `Sku.isActive=false`.
  - `controls` chỉ có khi `period:manage`; `policy` chỉ khi `config:manage`; `recent_audit` chỉ khi `audit:read`; `receipts/issues/transfers/stocktakes` chỉ khi `voucher:read`; `master_data` chỉ khi có **cả** `warehouse:read` và `sku:read`.
- `GET /workspace/branches`: `warehouse:read`; 200 Single `INV_BRANCH_OPTIONS_SUCCESS` data `{available, items}`; port khả dụng → `available=true`, items = branch ACTIVE (id, code, name) sắp theo `code`; không khả dụng/lỗi → `available=false, items:[]`; không 5xx.
- `GET /scan?q=&warehouse_id=`: `stock:read`; `q` trim non-blank, ≤128 ký tự (400 field `q`); `warehouse_id` nếu có → guard; trả Single `INV_SCAN_SUCCESS` data `{query: q_trim, items: [...]}` tối đa 20; thứ tự ưu tiên `SKU_CODE` → `BARCODE` (sku rồi sku_uoms) → `LOT_NO` → `SERIAL_NO` → `BIN_CODE`; mỗi item chỉ điền field loại match + định danh liên quan; bin lọc theo scope (`warehouse_id` nếu có hoặc `warehouseScopeIds`); lot/serial/sku tenant-scoped; không khớp → `items: []`.

---

## 6. Error code & success code mới (thêm `InventoryErrorCode` + i18n 4 file)

### 6.1. Error code mới

| Code | HTTP | Field (errors[]) | params | Điều kiện trigger |
| :--- | :---: | :--- | :--- | :--- |
| `INV_BIN_FROZEN` | 409 | `bin_id` hoặc `lines[<line_id>].bin_id` hoặc `bin_ids` | `bin_id`, `bin_code`, `warehouse_id` | Nhập/pick/dispatch/receive chạm bin `is_frozen=true`; tạo kiểm kê CYCLE với `bin_ids` chứa bin khóa |
| `INV_BIN_REQUIRED` | 400 | `bin_id` hoặc `lines[<line_id>].bin_id` | `warehouse_id`, `bin_mode` | Kho `bin_mode != NONE` không có bin default và request không gửi `bin_id` |
| `INV_BIN_WAREHOUSE_MISMATCH` | 400 | `bin_id` / `lines[<line_id>].bin_id` | `bin_id`, `warehouse_id` | `bin_id` thuộc kho khác kho của phiếu |
| `INV_ZONE_WAREHOUSE_MISMATCH` | 400 | `zone_id` | `zone_id`, `warehouse_id` | Tạo bin với `zone_id` thuộc kho khác |
| `INV_RACK_WAREHOUSE_MISMATCH` | 400 | `rack_id` | `rack_id`, `warehouse_id` | Tạo bin với `rack_id` thuộc kho khác |
| `INV_RACK_ZONE_MISMATCH` | 400 | `rack_id` | `zone_id`, `actual_zone_id` | `rack.zoneId != zone_id` khi gửi cả hai |
| `INV_BRANCH_NOT_FOUND` | 400 | `branch_id` | `branch_id` | `branch_id` không tồn tại trong danh sách branch ACTIVE (khi port khả dụng) |
| `INV_DISCREPANCY_REASON_REQUIRED` | 400 | `lines[<line_id>].reason_code` hoặc `reason` | `line_id` (nếu có) | Receive chuyển thiếu (`gap > 0`) không có `reason_code`; resolve không có `reason` |
| `INV_PARTIAL_ACTION_REQUIRED` | 400 | `partial_action` | `line_no`, `expected_qty`, `actual_qty` | Receive có dòng `actual_qty < expected_qty` nhưng `partial_action` không phải `COMPLETE_SHORT`/`BACKORDER` |
| `INV_EXPORT_FORMAT_UNSUPPORTED` | 400 | `format` | `format` | Export `format` khác rỗng/`csv` |
| `INV_SCAN_QUERY_REQUIRED` (tùy chọn; hoặc dùng `INV_VALIDATION_REQUIRED`) | 400 | `q` | – | `q` rỗng/quá 128 ký tự. **Chốt:** dùng `INV_VALIDATION_REQUIRED` field `q` để giảm mã mới; không tạo mã riêng |

> Các lỗi hiện có vẫn dùng mã cũ: `INV_QC_SUM_MISMATCH` (422), `ERR_INSUFFICIENT_AVAILABLE_STOCK` (422), `ERR_SERIAL_NOT_IN_STOCK`, `ERR_SERIAL_WRONG_WAREHOUSE`, `INV_LOT_EXPIRED`, `INV_LOT_BLOCKED`, `INV_SERIAL_DUPLICATE`, `INV_LOT_NOT_FOUND`, `INV_TRANSIT_NOT_ZERO`, `INV_DISCREPANCY_REQUIRED`, `ERR_VOUCHER_INVALID_STATE`, `ERR_VOUCHER_IMMUTABLE`, `ERR_REVERSAL_WOULD_NEGATIVE`, `ERR_PERIOD_CLOSED`, `ERR_NEGATIVE_STOCK_BLOCKED`, `SOD_VIOLATION`, `INV_PERIOD_OVERLAP`, `INV_PERIOD_UNLOCK_REASON_REQUIRED`, `INV_STOCKTAKE_INVALID_STATE`, `INV_STOCKTAKE_NOT_COUNTING`, `INV_VARIANCE_THRESHOLD`, `INV_WAREHOUSE_HAS_STOCK`, `INV_SKU_HAS_STOCK`, `INV_UOM_CONVERSION_MISSING`, `INV_BASE_UOM_CONFLICT`, `INV_UOM_DUPLICATE`, `INV_DATE_RANGE_INVALID`, `INV_EXPORT_TOO_LARGE`, `INV_AUDIT_NOT_FOUND`, `INV_FORBIDDEN`, `INV_VALIDATION_REQUIRED`, `INV_WAREHOUSE_NOT_FOUND`, `INV_WAREHOUSE_FORBIDDEN`, `INV_BIN_NOT_FOUND`, `INV_ZONE_NOT_FOUND`, `INV_ZONE_CODE_EXISTS`, `INV_RACK_CODE_EXISTS`, `INV_BIN_CODE_EXISTS`, `INV_SKU_CODE_EXISTS`, `INV_SKU_NOT_FOUND`, `ERR_VOUCHER_NOT_FOUND`, `INV_VOUCHER_LINE_NOT_FOUND`, `INV_STOCKTAKE_NOT_FOUND`, `INV_STOCKTAKE_LINE_NOT_FOUND`, `INV_PERIOD_NOT_FOUND`, `INV_SAME_WAREHOUSE_ONE_STEP`, `INV_CROSS_PLUGIN_UNAVAILABLE`, `INV_LOCK_UNAVAILABLE`, `INV_UNAUTHENTICATED`.

### 6.2. Success code mới (8)

`INV_WORKSPACE_OVERVIEW_SUCCESS`, `INV_BRANCH_OPTIONS_SUCCESS`, `INV_SCAN_SUCCESS`, `INV_TRANSFER_GET_SUCCESS`, `INV_TRANSFER_LINES_SUCCESS`, `INV_TRANSFER_DISCREPANCIES_SUCCESS`, `INV_RACK_LIST_SUCCESS`, `INV_BIN_DEFAULT_UPDATED`. (Các success code hiện có giữ nguyên trong `InventoryErrorCode`: `INV_RECEIPT_*`, `INV_ISSUE_*`, `INV_TRANSFER_CREATED/DISPATCHED/RECEIVED`, `INV_DISCREPANCY_RESOLVED`, `INV_STOCKTAKE_*`, `INV_VOUCHER_REVERSED`, `INV_PERIOD_*`, `INV_CONFIG_*`, `INV_AUDIT_*`, `INV_BIN_FREEZE_UPDATED`, `INV_RACK_CREATED`, `INV_ZONE_CREATED`, `INV_BIN_CREATED`, `INV_SKU_CREATED`, `INV_SKU_UPDATED`, `INV_WAREHOUSE_CREATED`, `INV_WAREHOUSE_UPDATED`, `INV_WAREHOUSE_STATUS_UPDATED`).

### 6.3. i18n key bắt buộc cho mã mới (4 file `vi/en`)

- Web `plugins/inventory/web/src/i18n/{vi,en}.json`: `inventory.error.<CODE>` cho 10 mã lỗi mới; `inventory.error.success` không cần mã success (UI dùng `inventory.toast.*` theo hành động hoặc map success code nếu có).
- Backend `plugins/inventory/src/main/resources/META-INF/resources/i18n/{vi,en}.json`: `inventory.error.<CODE>` (đủ 10 mã mới) — `InventoryContractTest` kiểm parity/emoji; dev giữ 4 file đồng bộ qua `scripts/sync-inventory-i18n.mjs` (sync web → public asset; backend resource copy thủ công/sync cùng nội dung).
- Ví dụ text (DES-UI chốt cuối): `inventory.error.INV_BIN_FROZEN`: “Ô kho {bin_code} đang khóa, không thể sử dụng”; `inventory.error.INV_DISCREPANCY_REASON_REQUIRED`: “Cần nhập lý do chênh lệch”; `inventory.error.INV_PARTIAL_ACTION_REQUIRED`: “Phiếu nhập thiếu hàng: chọn nhập thiếu hoặc tạo phiếu bù”; `inventory.error.INV_EXPORT_FORMAT_UNSUPPORTED`: “Định dạng xuất {format} chưa hỗ trợ, chỉ hỗ trợ CSV”.

---

## 7. `InventoryResponseKey` / `Json` key mới (1-1)

| Nhóm | Key enum (`KEY("snake_key")`) |
| :--- | :--- |
| Landing/overview | `PERMISSIONS("permissions")`, `GENERATED_AT("generated_at")`, `WAREHOUSE("warehouse")`, `RECEIPTS("receipts")`, `ISSUES("issues")`, `TRANSFERS("transfers")`, `STOCKTAKES("stocktakes")`, `MASTER_DATA("master_data")`, `POLICY("policy")`, `CONTROLS("controls")`, `RECENT_AUDIT("recent_audit")`, `READY_TO_RECEIVE("ready_to_receive")`, `IN_QC("in_qc")`, `DRAFT("draft")`, `BACKORDER_DRAFT("backorder_draft")`, `READY_TO_DISPATCH("ready_to_dispatch")`, `IN_TRANSIT_INCOMING("in_transit_incoming")`, `OPEN_DISCREPANCIES("open_discrepancies")`, `COUNTING("counting")`, `REVIEWING("reviewing")`, `WAREHOUSES("warehouses")`, `WAREHOUSES_WITHOUT_BINS("warehouses_without_bins")`, `BINS("bins")`, `FROZEN_BINS("frozen_bins")`, `SKUS("skus")`, `INACTIVE_SKUS("inactive_skus")`, `LOTS("lots")`, `BLOCKED_LOTS("blocked_lots")`, `ACTIVE_PERIODS("active_periods")`, `NEAREST_CLOSED_UNTIL("nearest_closed_until")`, `CONFIGURED("configured")` |
| Branches/scan | `BRANCH_CODE("branch_code")`, `QUERY("query")`, `MATCH_TYPE("match_type")`, `SERIAL_ID("serial_id")` |
| Bin/master | `FREEZE_REASON("freeze_reason")`, `FROZEN_AT("frozen_at")`, `ZONE_CODE("zone_code")`, `RACK_CODE("rack_code")`, `NAME_EN("name_en")`, `REASON_CODE("reason_code")`, `DISPATCHED_QTY("dispatched_qty")`, `RESOLUTION_STATUS("resolution_status")`, `RESOLVED_AT("resolved_at")`, `RESOLVED_BY_NAME("resolved_by_name")` |
| Period/stocktake | `CLOSED_AT("closed_at")`, `UNLOCK_REASON("unlock_reason")`, `CLOSED_BY_NAME("closed_by_name")`, `SCOPE_TYPE("scope_type")` |

- Không trùng key đã có (kiểm `InventoryContractTest.responseKeyEnumAndJsonConstantsAreOneToOne` + test set uniqueness); mọi key mới phải thêm cả enum và hằng `Json` cùng chuỗi; TS interface dùng đúng tên field snake_case (không cần enum TS cho ResponseKey nếu chưa có, nhưng field interface phải khớp).
- Key đã có dùng lại: `BRANCH_NAME`, `WAREHOUSE_ID`, `WAREHOUSE_CODE`, `WAREHOUSE_NAME`, `BIN_ID`, `BIN_CODE`, `SKU_ID`, `SKU_CODE`, `SKU_NAME`, `LOT_ID`, `LOT_NO`, `SERIAL_NO`, `UOM_CODE`, `LINE_ID`, `LINE_NO`, `DAMAGED_QTY`, `DISCREPANCY_QTY`, `RECEIVED_QTY`, `UNLOCK_APPROVER_NAME`, `UNLOCKED_AT`, `CLOSED_BY`, `CLOSED_UNTIL`, `PERIOD_MONTH`, `REASON`, `CHECKER_USER_ID`, `ACTOR`, `ACTOR_ID`, `ENTITY_TYPE`, `ENTITY_ID`, `ACTION`, `BEFORE_DATA`, `AFTER_DATA`, `CREATED_AT`, `IDEMPOTENCY_KEY`, `MAX_ROWS_NAME`, `FORMAT`, `FROM_NAME`.

---

## 8. Idempotency & định danh (chi tiết thi hành)

1. **Server sinh ID:** `voucher.id`, `line.id`, `lot.id`, `bin.id`, `zone.id`, `rack.id`, `session.id`, `stocktakeLine.id`, `discrepancy.id`, `serial.uom_id` (khi client không gửi) — `UUID.randomUUID()` phía server; `voucher_no`/`session_no` như hiện tại (`<prefix>-<8 ký tự id>`). Không endpoint nào nhận `id` client cho bản ghi mới.
2. **`idempotency_key`:** các request DTO có field optional giữ nguyên tên, **bỏ qua** giá trị; không ghi/không đọc như identity; client (web) không gửi field này. `InventoryPostingService.post` vẫn dùng khóa ledger nội bộ theo line (server sinh) và `uq_ledger_idem` DB chặn trùng ở tầng cuối.
3. **Chống lặp server:** state machine trả 409 (`ERR_VOUCHER_INVALID_STATE`, `INV_STOCKTAKE_INVALID_STATE`, `INV_STOCKTAKE_NOT_COUNTING`, `INV_TRANSIT_NOT_FOUND`, `ERR_VOUCHER_IMMUTABLE`) cho request lặp sau khi trạng thái đã chuyển; transition `DRAFT→READY_TO_RECEIVE→(IN_QC→)POSTED`, `DRAFT→READY_TO_DISPATCH→IN_TRANSIT→(RECEIVED_WITH_DISCREPANCY→)POSTED`, `DRAFT→COUNTING→REVIEWING→POSTED`, `POSTED→REVERSED`.
4. **Chống double-submit client:** nút submit disable khi in-flight (UI); không gọi lại tự động khi lỗi mạng; khi timeout, người dùng tải lại danh sách/chi tiết để xem trạng thái thật trước khi thao tác tiếp.
5. **`base_uom_id` SKU:** server suy ra từ `uoms[]` `is_base=true`; nếu client bỏ `uom_id` → server sinh; `base_uom_id` trả trong `SkuDto` để dùng lần sau (không sinh UUID trên UI).

---

## 9. Phân trang, `pageThrough` & export

- Mọi list trả `{items,page,size,total_items,total_pages}` với `total_items` = count thật (HQL `count` cùng điều kiện filter); `total_pages = ceil(total_items / size)` (0 nếu total_items=0); `size` giới hạn 20 mặc định / tối đa 200 (`InventorySupport.size`).
- `GET /stocktakes/{id}/lines` (FE phải tải đủ để đếm mù): FE lặp `page=0..total_pages-1` với `size=200` (hoặc theo `total_pages`), không dùng `size=100` cố định; nếu lỗi giữa chừng hiển thị lỗi + thử lại, không lưu dòng thiếu.
- Export XNT: `totalItems > 20000` → 413 rõ ràng (`INV_EXPORT_TOO_LARGE`, `params.max_rows=20000`), không trả file cắt; ≤ 20000 → `pageThrough` nội bộ trang 200 (tối đa 100 trang) gom đủ; thứ tự dòng ổn định theo `sku_id` như `xnt` (sort cố định).
- `GET /workspace/branches`: port trả page (tối đa 200/trang); dùng `pageThrough` đến `totalItems`; nếu tổng quá lớn (không thực tế SME), vẫn loop theo `totalPages` (có giới hạn an toàn 50 trang, vượt → `available=false` + log warn).

---

## 10. Audit writer contract (dùng `inventory_audit_logs`, không migration)

| Nghiệp vụ | Thời điểm ghi | `entity_type` | `entity_id` | `action` (`InventoryAuditEvent`) | `before_data` → `after_data` | `reason` |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| Tạo kho | sau persist | `WAREHOUSE` | `warehouse.id` | `CREATE` | null → `{code,name,branch_id,warehouse_type,bin_mode,require_qc,allow_negative_stock}` | null |
| Sửa kho | sau update | `WAREHOUSE` | `warehouse.id` | `UPDATE` | object trước → object sau | `form_version` (như hiện tại) |
| Đổi trạng thái kho | sau update | `WAREHOUSE` | `warehouse.id` | `STATUS_CHANGE` | `{is_active: before}` → `{is_active: after}` | `"warehouse status change"` |
| Tạo zone/rack/bin | sau persist | `WAREHOUSE_ZONE` / `WAREHOUSE_RACK` / `WAREHOUSE_BIN` | id tương ứng | `CREATE` | null → `{code,name,warehouse_id,zone_id,rack_id}` | null |
| Freeze/unfreeze bin | sau update | `WAREHOUSE_BIN` | `bin.id` | `STATUS_CHANGE` | `{is_frozen: before}` → `{is_frozen: after}` | `reason` bắt buộc |
| Đặt bin mặc định | sau update | `WAREHOUSE_BIN` | `bin.id` | `STATUS_CHANGE` | `{is_default: before}` → `{is_default: after, warehouse_id}` | `"set default bin"` |
| Tạo/cập nhật SKU | sau persist/update | `SKU` | `sku.id` | `CREATE` / `UPDATE` | object (sku_code,name,barcode,min_qty,max_qty,safety_stock,category_id) | `form_version` (UPDATE như hiện tại) |
| Đổi trạng thái SKU | sau update | `SKU` | `sku.id` | `STATUS_CHANGE` | `{status}` → `{status}` | `"SKU status change"` (giữ) |
| QC hold lô | sau update | `LOT` | `lot.id` | `QC` | `{qc_status: before}` → `{qc_status: after}` | `reason` (giữ) |
| Đổi config | sau ghi Redis thành công | `CONFIG` | `tenantId` | `UPDATE` | `ConfigDto` trước → `ConfigDto` sau | null |
| Khóa kỳ | sau persist | `PERIOD_LOCK` | `lock.id` | `PERIOD_CLOSE` | null → `{period_month,closed_until}` | null |
| Mở khóa kỳ | sau update | `PERIOD_LOCK` | `lock.id` | `PERIOD_UNLOCK` | `{unlocked_at:null}` → `{unlocked_at,unlock_approver_id}` | `reason` bắt buộc |
| Tạo phiếu (receipt/issue/transfer/stocktake) | sau persist | `VOUCHER` / `STOCKTAKE_SESSION` | id | `CREATE` | null → `{voucher_no,voucher_type,warehouse_id}` / `{session_no,warehouse_id,scope_type}` | null |
| Ghi sổ phiếu (receive/qc/issue post/transfer receive đủ/stocktake approve tạo phiếu) | sau khi `POSTED` | `VOUCHER` | `voucher.id` | `POST` | `{status: trước}` → `{status:"POSTED", posted_by, posting_at}` | null |
| Dispatch chuyển kho | sau chuyển `IN_TRANSIT` | `VOUCHER` | `voucher.id` | `STATUS_CHANGE` | `{status:"READY_TO_DISPATCH"}` → `{status:"IN_TRANSIT"}` | null |
| Tạo lệch chuyển kho | sau persist discrepancy | `TRANSFER_DISCREPANCY` | `disc.id` | `CREATE` | null → `{voucher_id,line_id,dispatched_qty,received_qty,damaged_qty,discrepancy_qty,reason_code}` | null |
| Resolve lệch | sau update | `TRANSFER_DISCREPANCY` | `disc.id` | `UPDATE` | `{resolution_status:"OPEN"}` → `{resolution_status, resolved_by, resolved_at}` | `reason` bắt buộc |
| Đảo phiếu | sau tạo phiếu đảo & đổi gốc | `VOUCHER` | `original.id` | `REVERSE` | `{status:"POSTED"}` → `{status:"REVERSED", reversal_id}` | `reason` bắt buộc |
| Start kiểm kê | sau update (DRAFT→COUNTING) | `STOCKTAKE_SESSION` | `session.id` | `UPDATE` | `{status:"DRAFT"}` → `{status:"COUNTING", snapshot_at, lines: n}` | null |
| Review kiểm kê | sau update | `STOCKTAKE_SESSION` | `session.id` | `UPDATE` | `{status:"COUNTING"}` → `{status:"REVIEWING"}` | null |
| Approve kiểm kê | sau POSTED | `STOCKTAKE_SESSION` | `session.id` | `POST` | `{status:"REVIEWING"}` → `{status:"POSTED"}` | null |
| Reservation release | giữ hiện có | `RESERVATION` | `voucherId` (reservation/voucher) | `RELEASE` | giữ | `"reservation-release"` |

- `actor_id` = `guard.actorId()` (người gọi API); với `qc`/`start`/`review` phải truyền actor từ resource vào service (sửa chữ ký nội bộ, không đổi route).
- **Không** ghi audit cho đọc/lookup/scan/overview/export; không ghi khi transaction rollback; không ghi UPDATE/DELETE lên audit (trigger).
- `entity_type` phải ≤ 40 ký tự (bảng trên đều đạt); `action` dùng đúng tên enum `InventoryAuditEvent`.

---

## 11. Ví dụ payload (ngắn)

**Overview (V4-like: có `voucher:read`,`stock:read`,`warehouse:read`,`sku:read`,`stocktake:manage`; không config/period/audit):**
```json
{
  "success": true,
  "code": "INV_WORKSPACE_OVERVIEW_SUCCESS",
  "message": "Inventory workspace overview retrieved successfully.",
  "params": {},
  "data": {
    "generated_at": "2026-12-18T03:15:00Z",
    "permissions": ["inventory:stock:read","inventory:sku:read","inventory:stocktake:manage","inventory:warehouse:read","inventory:voucher:read"],
    "receipts": {"ready_to_receive": 2, "in_qc": 1, "draft": 0, "backorder_draft": 1},
    "issues": {"draft": 1, "ready_to_dispatch": 1},
    "transfers": {"ready_to_dispatch": 0, "in_transit_incoming": 1, "open_discrepancies": 1},
    "stocktakes": {"draft": 0, "counting": 1, "reviewing": 0},
    "master_data": {"warehouses": 3, "warehouses_without_bins": 0, "bins": 12, "frozen_bins": 1, "skus": 25, "inactive_skus": 1, "lots": 18, "blocked_lots": 1}
  }
}
```

**Lỗi field dòng (receive thiếu partial_action):**
```json
{
  "success": false,
  "code": "INV_PARTIAL_ACTION_REQUIRED",
  "message": "Partial receipt requires an explicit partial action",
  "params": {"line_no": 1, "expected_qty": "10.000000", "actual_qty": "7.000000"},
  "errors": [{"field": "partial_action", "code": "INV_PARTIAL_ACTION_REQUIRED", "params": {"line_no": 1, "expected_qty": "10.000000", "actual_qty": "7.000000"}}],
  "timestamp": "2026-12-18T03:20:00Z"
}
```

**Resolve lệch 403 SoD:**
```json
{
  "success": false,
  "code": "SOD_VIOLATION",
  "message": "Maker and checker must be different users",
  "params": {"actor_id": "11111111-1111-4111-8111-111111111111", "maker_id": "22222222-2222-4222-8222-222222222222"},
  "errors": [{"field": null, "code": "SOD_VIOLATION", "params": {"actor_id": "11111111-1111-4111-8111-111111111111", "maker_id": "22222222-2222-4222-8222-222222222222"}}],
  "timestamp": "2026-12-18T03:25:00Z"
}
```

**Transfer detail fields mới (trích `lines`):**
```json
{"id":"33333333-3333-4333-8333-333333333333","voucher_id":"44444444-4444-4444-8444-444444444444","line_no":1,"sku_id":"55555555-5555-4555-8555-555555555555","sku_code":"SKU-001","sku_name":"Mì gói","uom_id":"66666666-6666-4666-8666-666666666666","uom_code":"THUNG","qty":2,"base_qty":24,"expected_qty":24,"received_qty":20,"lot_id":"77777777-7777-4777-8777-777777777777","lot_no":"L-01","expiry_date":"2027-01-31","bin_id":"88888888-8888-4888-8888-888888888888","bin_code":"B-01","serial_ids":null}
```

---

## 12. Kiểm chứng API (JUnit 5 + RestAssured trên PostgreSQL + Redis thật)

- Test đặt tại `plugins/inventory/src/test/java/com/vn9melody/openerp/plugins/inventory/` (không H2/mock DB; dữ liệu seed qua repository/API; tenant riêng mỗi test hoặc cô lập + cleanup); test Core/arch hiện có chỉ chạy lại, không sửa.
- Mỗi endpoint mới/sửa: 2xx happy path, 400 field/params, 401/403 quyền âm (kể cả `stock:write` không mở quyền), 404 tenant khác/tài nguyên lạ, 409 xung đột trạng thái, 422 nghiệp vụ, và kiểm **dữ liệu không đổi** khi lỗi (count balance/ledger/audit/voucher trước-sau).
- Kiểm khuôn mẫu: response có đúng `success/code/message/params/data` hoặc `items/page/size/total_items/total_pages` hoặc `items`; error có `errors[].field/code/params` + `timestamp`; không có key tiếng Việt/`...`; `code` UPPER_SNAKE_CASE.
- Kiểm idempotency: gửi lặp `pick`/`post`/`receive`/`approve`/`reverse` → 409 + không tạo ledger/audit/voucher lần 2; request kèm `idempotency_key` client → hành vi như không có.
- Kiểm export: tạo dữ liệu đủ 200 dòng và kịch bản vượt 20000 (có thể cấu hình `inventory.export.max-rows` test thấp? — không sửa production config; test đặt `quarkus.config`/profile test nếu harness cho phép, hoặc test logic `total > limit` bằng seed lớn nếu khả thi; ghi rõ cách làm trong test); 413 có `max_rows`; CSV có BOM/cột/giá trị khớp XNT; `format=xlsx` 400.
- Kiểm migration không có: `git status`/test tĩnh kiểm `src/backend/src/main/resources/db/migration` không có `V12.13`; `UnifiedSchemaRlsTest` Pass.
- Danh sách test class gợi ý: `InventoryPermissionRework4Test`, `InventoryWorkspaceOverviewTest`, `InventoryScanAndBranchesTest`, `InventoryMasterDataRework4Test`, `InventoryReceiptRework4Test`, `InventoryIssueRework4Test`, `InventoryTransferRework4Test`, `InventoryStocktakeRework4Test`, `InventoryReversalPeriodRework4Test`, `InventoryConfigExportRework4Test`, `InventoryAuditReadRework4Test`, bổ sung `InventoryContractTest` (đồng bộ tên với DES-ARCH-S13-002 §11.1).

---

## 13. Lịch sử phiên bản

| Phiên bản | Ngày | Owner | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-18 | `sdlc-architect` | Lập DES-API delta Rework 4: danh mục endpoint dùng/sửa/thêm (8 mới), ma trận permission, DTO mới/field additive, đặc tả validation/error/audit/idempotency/export/near-expiry, bảng error/success code, ResponseKey mới, audit writer contract, ví dụ, kiểm chứng | Draft — In Review (chờ `TASK-767`) |
| 0.2 | 2026-12-18 | `sdlc-architect` | **Additive theo yêu cầu UI (DES-UI-S13-002 0.1 §11):** thêm §14 A1–A8 — `VoucherDto` thêm `parent_voucher_id`/`reversal_of_id`/`reversal_voucher_id`, `VoucherLineDto` thêm `backorder_voucher_id`/`tracking_mode`, `StocktakeLineDto` thêm `sku_name`/`uom_code`, `LotDto`/`SerialDto` enrich `sku_code`/`sku_name`/`current_warehouse_code`, query optional `GET /receipts?parent`, `GET /warehouses?missing_bins&has_frozen_bins` (+q name), `GET /skus?status` (+q name), `GET /lots?q`, `GET /transfers?warehouse_id`, ResponseKey mới. Không đổi endpoint/method/permission/status/field cũ; không migration. Nội dung 0.1 giữ nguyên | Draft — In Review (chờ `TASK-767`) |
| 0.3 | 2026-12-18 | `sdlc-architect` | **Đối soát 24 AC (lượt 3):** bổ sung enforce bin khóa cho kiểm kê (`POST /stocktakes` CYCLE `bin_ids` frozen → 409 `INV_BIN_FROZEN` field `bin_ids`; `start()` bỏ balance bin frozen); ghi rõ `suggested_qty` = available + lý do theo `strategy` cho gợi ý picking; thêm audit `STOCKTAKE_SESSION/UPDATE` cho `start`; chốt ResponseKey A1/A5 (`PARENT_VOUCHER_ID`/`REVERSAL_VOUCHER_ID`/`BACKORDER_VOUCHER_ID`/`CURRENT_WAREHOUSE_CODE` mới; `REVERSAL_OF_ID`/`TRACKING_MODE` đã có — không thêm trùng); đồng bộ tên test class với DES-ARCH §11.1. Không đổi quyết định/endpoint/permission/migration | Draft — In Review (chờ `TASK-767`) |

---

## 14. Bổ sung additive cho UI (0.2 — A1–A8)

> Phát sinh từ [DES-UI-S13-002](../ui/02_DES-UI-S13-002_inventory_rework4_ux_ui.md) 0.1 §11. Tất cả **additive/optional**: field mới `@JsonInclude(NON_NULL)`; query mới optional; client cũ bỏ qua; không đổi path/method/permission/status/field cũ; không thêm bảng/cột (không migration; DES-DB-S13-003 giữ nguyên). Giữ quy ước §1: tenant/actor từ `TenantContext`; mọi endpoint giữ `@RequirePermission` hiện có; DTO record định kiểu; key qua `ResponseKey` (cập nhật `InventoryResponseKey` + hằng `Json` 1-1); test bổ sung `InventoryContractTest`/test theo endpoint chạy PostgreSQL + Redis thật (không H2/mock).

### 14.1. A1–A8

| ID | Endpoint / DTO | Thay đổi additive | Validation / hành vi / ghi chú |
| :--- | :--- | :--- | :--- |
| **A1** | `VoucherDto`, `VoucherLineDto`, `GET /receipts/{id}`, `GET /issues/{id}`, `GET /transfers/{id}`, mọi list trả `VoucherDto` | `VoucherDto` thêm optional: `parent_voucher_id` (UUID; phiếu gốc của phiếu bù), `reversal_of_id` (UUID; voucher gốc mà voucher đảo này đảo), `reversal_voucher_id` (UUID; phiếu đảo của voucher gốc — chỉ có khi voucher này đã bị đảo). `VoucherLineDto` thêm optional: `backorder_voucher_id` (UUID; phiếu bù tạo từ dòng này), `tracking_mode` (xem A8). Nguồn: cột/field đã có (`parentVoucherId`, `reversalOfId`, quan hệ voucher đảo hiện có) — nếu schema hiện tại không lưu `reversalVoucherId`, service tính bằng truy vấn voucher có `reversalOfId = voucher.id` (không thêm cột). ResponseKey mới (kiểm trùng trước khi thêm): `PARENT_VOUCHER_ID("parent_voucher_id")`, `REVERSAL_OF_ID("reversal_of_id")`, `REVERSAL_VOUCHER_ID("reversal_voucher_id")`, `BACKORDER_VOUCHER_ID("backorder_voucher_id")`, `TRACKING_MODE("tracking_mode")` | Null → bỏ key (`NON_NULL`); client cũ không ảnh hưởng. `GET /vouchers/{id}` (nếu có) cũng trả các field; không đổi quyền/guard; không lộ voucher ngoài tenant/scope (giữ logic hiện có 404/403). Không audit mới |
| **A2** | `GET /receipts` | Query optional `parent` (boolean; mặc định không lọc). `parent=true` → lọc `parentVoucherId IS NOT NULL` (phiếu bù); `parent=false` → `parentVoucherId IS NULL`; kết hợp AND với `status`, `voucher_type`, `warehouse_id`, phân trang | Nằm trong truy vấn tenant-scoped/scope kho như hiện có; không lọc `voucherType` mới; paged `items/page/size/total_items/total_pages`; không đổi count landing (`backorder_draft` giữ định nghĩa hiện hành) |
| **A3** | `GET /warehouses` | Query optional `missing_bins` (boolean; `true` → chỉ kho có `binMode != NONE` và số bin của kho = 0 — cùng định nghĩa `master_data.warehouses_without_bins`), `has_frozen_bins` (boolean; `true` → kho có ≥1 bin `isFrozen = true`); `q` khớp `code` **hoặc** `name` (contains, không phân biệt hoa thường) | Kết hợp AND các filter; scope kho/tenant hiện có giữ nguyên; paged giữ nguyên; KHÔNG đổi `WarehouseDto`; kiểm `binMode` enum thực tế Java (không thêm giá trị) |
| **A4** | `GET /skus` | Query optional `status` (`ACTIVE` → `isActive=true`; `INACTIVE` → `isActive=false`; giá trị khác → 400 `INV_VALIDATION_REQUIRED` field `status`); `q` khớp `sku_code` **hoặc** `barcode` **hoặc** `name` (contains, không phân biệt hoa thường; giữ `sku_code`/`barcode` như 0.1, thêm `name`) | Không đổi `SkuDto`; không đổi quyền `sku:read`; kết hợp `category_id`/`tracking_mode`/paging; `INACTIVE` vẫn trả đủ field |
| **A5** | `GET /lots`, `GET /serials`, `LotDto`, `SerialDto` | `GET /lots` thêm query optional `q` (contains `lot_no`, không phân biệt hoa thường; kết hợp `sku_id`/`qc_status`/`expiry` hiện có); `LotDto` thêm optional `sku_code`, `sku_name`; `SerialDto` thêm optional `sku_code`, `sku_name`, `current_warehouse_code` (null nếu không có/kho không xác định) | Enrich bằng join/đọc hiện có (không N+1 ở UI); không đổi `LotDto`/`SerialDto` field cũ; `GET /serials` giữ filter hiện có (`serial_no`, `sku_id`, `status`, paging); 404/guard giữ nguyên |
| **A6** | `GET /transfers` | Query optional `warehouse_id` (UUID): lọc voucher có `fromWarehouseId = X` **hoặc** `toWarehouseId = X`; kết hợp `status`, paging; guard scope kho hiện có giữ nguyên (kho ngoài scope → giữ hành vi hiện hành/403 như các list khác). `direction` giữ như 0.1 cho tương thích (UI không gửi; không tạo voucher `TRANSFER_IN`) | Nếu `warehouse_id` không phải UUID → 400 `INV_VALIDATION_REQUIRED` field `warehouse_id`; không đổi `VoucherDto`; không yêu cầu `direction` |
| **A7** | `StocktakeLineDto` (`GET /stocktakes/{id}/lines`, `GET /stocktakes/{id}` nếu trả lines) | Giữ `lot_no`, `bin_code` đã thêm ở 0.1 §4.2; thêm optional `sku_name`, `uom_code` | Không đổi hành vi ẩn `system_qty`/`variance_qty` khi `blind_count=true && status=COUNTING` (0.1 §5.4 giữ nguyên); quyền `stocktake:manage` giữ nguyên |
| **A8** | `VoucherLineDto` (trả ở lines của receipts/issues/transfers; nếu list trả line thì áp dụng cả đó) | Thêm optional `tracking_mode` (`InventoryTrackingMode`: `NONE`/`LOT_EXPIRY`/`SERIAL`), lấy từ SKU của dòng | Null (SKU đã xóa/không xác định) → bỏ key; UI fallback cache `GET /skus/{id}`; không đổi các field `uom_code/bin_code/sku_name/qc_status` đã có ở 0.1 |

**Khóa `ResponseKey` của A1–A8 (đối soát 0.3 — theo code `InventoryResponseKey.java` hiện hành):** `REVERSAL_OF_ID("reversal_of_id")`, `TRACKING_MODE("tracking_mode")`, `SKU_CODE`, `SKU_NAME`, `UOM_CODE` **đã tồn tại** trong enum/`Json` — **không thêm trùng**; thêm mới `PARENT_VOUCHER_ID("parent_voucher_id")`, `REVERSAL_VOUCHER_ID("reversal_voucher_id")`, `BACKORDER_VOUCHER_ID("backorder_voucher_id")`, `CURRENT_WAREHOUSE_CODE("current_warehouse_code")` (A5 `SerialDto`) vào `InventoryResponseKey` + hằng `InventoryResponseKey.Json` (1-1).

### 14.2. Không đổi & kiểm chứng 0.2

- **Không thay đổi:** danh mục endpoint §2, ma trận permission §3, đặc tả validation/error §5–6, `InventoryResponseKey` hiện có, error code/success code, audit writer §10, idempotency §8, `ConfigDto`/`near_expiry_days` (đã ở 0.1), export CSV §5.7, migration (DES-DB-S13-003 không đổi).
- **Kiểm chứng khi Dev backend triển khai 0.2:** (1) `InventoryContractTest` — enum ResponseKey 1-1 với hằng `Json`, không trùng key mới; (2) deserialize JSON không có field mới (client cũ) và có field mới (NON_NULL, null bị bỏ); (3) filter A2–A6 trả đúng tập/total (kết hợp filter; giá trị sai `status` → 400 field; UUID sai `warehouse_id` → 400); `q` A3–A5 tìm theo name/barcode/name SKU; (4) A1 `reversal_voucher_id`/`reversal_of_id` sau đảo hiển thị hai chiều qua `GET /receipts/{id}`/`GET /issues/{id}`; `parent_voucher_id` sau backorder nhìn thấy ở gốc & phiếu bù; `backorder_voucher_id` trên line; (5) A7 blind vẫn không trả `system_qty`/`variance_qty` ở `COUNTING`, có `sku_name/uom_code` khi không blind; (6) A8 `tracking_mode` khớp SKU; (7) regression toàn bộ test 0.1 sạch, trên PostgreSQL + Redis thật (không H2/mock); QA Dual-Mode xác nhận UI dùng field mới theo `DES-UI-S13-002` §9.
- **Trạng thái:** là yêu cầu additive từ UI; PM gate DES (`TASK-767`) xác nhận chấp nhận 0.2/0.3; nếu chưa chấp nhận, UI fallback đã ghi trong DES-UI §10.6.

### 14.3. Đối soát 0.3 — bổ sung thiếu sót AC (không đổi quyết định)

- **AC-05 (bin khóa không dùng được khi kiểm kê):** `POST /stocktakes` CYCLE với `bin_ids` chứa bin `is_frozen=true` → 409 `INV_BIN_FROZEN` field `bin_ids`; `start()` bỏ `StockBalance` có `binId` trỏ bin frozen (không tạo dòng; FULL/CYCLE đều áp). Bổ sung tại §5.4/§6.1; DES-UI 0.2 §4.9/F8 disable bin frozen ở picker; ADR-S13-007 0.2 D3.
- **AC-10 (gợi ý picking):** `PickingSuggestionDto.suggested_qty` là số khả dụng gợi ý (available); lý do là `strategy` (FEFO/FIFO/SERIAL) — không thêm field/DTO; UI hiển thị nhãn khả dụng + lý do (DES-UI 0.2 F6).
- **Audit start kiểm kê:** thêm dòng `STOCKTAKE_SESSION/UPDATE` khi `start` (đồng bộ §5.4 và §10; ADR-S13-006 0.2 D4).
- **ResponseKey:** `CURRENT_WAREHOUSE_CODE` (A5) + các key A1 thêm mới; `REVERSAL_OF_ID`/`TRACKING_MODE` đã có trong code (ghi chú tránh trùng).
- **Không đổi:** endpoint/path/method, permission, error/success code, migration (không DDL), quota/scope/tenant.

