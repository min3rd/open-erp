# [ADR-S13-006] API Delta Rework 4: Read Contract Chuyển Kho, Idempotency Server-Side, Audit Tối Thiểu & Export/Near-Expiry

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | ADR-S13-006 / Architecture Decision Record (Bước 05) / Sprint 13 — Rework 4 (2026-12-18) |
| Trạng thái / phiên bản / cập nhật | **Draft — Proposed** (`Self-reviewed`; chờ PM gate DES `TASK-767`; khách hàng/reviewer độc lập Pending) / **0.2** / 2026-12-18 |
| Owner / reviewer | Solution Architect (`sdlc-architect`) / Self-reviewed; PM gate `TASK-767` Pending |
| Quyết định liên quan | [SOL-S13-002](./06_SOL-S13-002_inventory_rework4_solution.md) 0.2 · [ADR-S13-005](./07_ADR-S13-005_permission_matrix_landing_and_read_access.md) 0.2 · [ADR-S13-007](./09_ADR-S13-007_policy_store_and_no_schema_migration.md) 0.2 · [CONF-S13-004](../04_confirmation/04_CONF-S13-004_inventory_rework4_scope_and_ac.md) 0.1 AC-04/07/08/09/10/11/12/13/16/17/18/19/24 |
| Đầu vào | [api_standards.md](../../../../.agents/rules/api_standards.md) Mục 1–5 · [DES-API-S13-001](../06_designs/api/01_DES-API-S13-001_inventory_api.md) 0.4 · [HANDOFF-S13-REWORK4-ARCH](../07_items/00_HANDOFF-S13-REWORK4-ARCH.md) 0.1 §4.3, §5.6 · code hiện tại `plugins/inventory/src/main/java/**` |
| Đọc trước / đọc tiếp | SOL-S13-002 0.2, DES-API-S13-003 0.3, DES-ARCH-S13-002 0.2, DES-UI-S13-002 0.2 (lượt 3: đồng bộ AC/ID sau đối soát) |

---

## 1. Bối cảnh (đã kiểm chứng)

1. **Chuyển kho thiếu read contract:** `InventoryTransferResource` chỉ có `GET /transfers` (list paged), `POST /transfers`, `POST /{id}/dispatch`, `POST /{id}/receive`, `POST /{id}/resolve-discrepancy`. Không có `GET /transfers/{id}`, `/lines`, `/discrepancies`. `TransferService.dispatch` (`service/TransferService.java:107-136`) đọc `line.binId` nhưng `TransferLine`/`CreateTransferRequest` không có `binId` ⇒ line luôn `bin_id NULL`; `receive` khi `lines` rỗng coi như nhận đủ (`:148-153`); `resolveDiscrepancy` (`:201-239`) nhận mọi enum kể cả `OPEN`, không bắt `reason`, không kiểm trạng thái phiếu, chỉ kiểm `inTransitQty == 0` và SoD `createdBy ≠ actor`. `CreateTransferRequest.mode` bị bỏ qua; cùng kho → 409 `INV_SAME_WAREHOUSE_ONE_STEP` (`:95-98`).
2. **Idempotency/identity:** các request DTO `ReceiveRequest`, `PickRequest`, `DispatchRequest`, `ReceiveTransferRequest`, `CountRequest` có `idempotencyKey` nhưng service không đọc; duy nhất `InventoryPostingService.post` ( `:121-127`) tra ledger theo `idempotency_key` (các key hiện do server sinh theo line, ví dụ `"receipt:"+voucherId+":"+lineId`). Web vẫn sinh UUID client cho `idempotency_key` và `base_uom_id` (`inventory-list-screen.component.ts:211,604,997,1021,1054,1068,1117,1219`).
3. **Audit:** `InventoryAuditTrail.record` (`service/InventoryAuditTrail.java`) ghi `inventory_audit_logs` (cột `entity_type, entity_id, action, before_data, after_data, reason, actor_id, created_at`, trigger cấm UPDATE/DELETE tại `V12.10.0` dòng 517-522). Writer hiện chỉ có 6 chỗ (WAREHOUSE update/status, SKU update/status, LOT QC, RESERVATION release); không có cho tạo warehouse/zone/rack/bin, freeze bin, config, kỳ, voucher, stocktake. `GET /audit` (`ReportService.audit` `:367-390`) chỉ lọc `entity_type`/`entity_id`; `auditTab` bị bỏ qua; `AuditLogDto.actor` trả UUID thô (`:416`); `auditForEntity` (`:392-406`) trả dòng mới nhất.
4. **Export XNT:** `ReportService.exportXnt` (`:297-313`) gọi `xnt(..., 0, maxExportRows)` trong khi `xnt` clamp `size` qua `InventorySupport.size` (tối đa `MAX_PAGE_SIZE = 200`, `api/InventorySupport.java:20-34`) ⇒ **cắt im lặng ở 200 dòng**; kiểm 413 `rows.size() >= maxExportRows` không bao giờ đúng vì rows ≤ 200; `format` bị bỏ qua; CSV chứa UUID `sku_id`; `InventoryStockResource.export` không có `branch_id` (trong khi `/reports/xnt` có).
5. **Near-expiry:** `ReportService.balances` (`:141-147`) cứng `!lot.expiryDate.isBefore(LocalDate.now().plusDays(7))` (không loại lô đã hết hạn, không đọc config); `ConfigDto.near_expiry_days` là `JsonNode`, mặc định mảng rỗng (`:556`); `ConfigUpdateRequest.nearExpiryDays` là `JsonNode`.
6. **Trạng thái không có writer:** `PARTIAL_POSTED` chỉ được đọc ở `ReceiptService.java:210,260`; không có nơi set. `TRANSIT_STALE` chỉ là hằng (`InventoryOutboxPublisher.java:35`), không có producer/scheduler.
7. **Reverse/period:** `ReversalService.reverse` (`:52-134`) không kiểm `reason` (không bắt buộc), không audit; `PeriodLockDto` không có `unlock_reason`/`closed_at` (`InventoryResponseDtos.java`); `PeriodLock` entity có `unlockReason`; `ReportService.auditDto` trả UUID thô cho `actor`.

## 2. Quyết định

### D1 — Read contract chuyển kho (additive, 3 endpoint)

Thêm dưới `/api/v1/inventory/transfers` (cùng permission đọc `inventory:voucher:read`, tenant + RLS + warehouse scope qua guard khi có `from/to`):
- `GET /transfers/{id}` → Single `VoucherDto` (`INV_TRANSFER_GET_SUCCESS`), 404 `ERR_VOUCHER_NOT_FOUND`.
- `GET /transfers/{id}/lines` → List `{items:[VoucherLineDto]}` theo `lineNo` (`INV_TRANSFER_LINES_SUCCESS`); `VoucherLineDto` bổ sung `uom_code`, `bin_code`, `sku_name` (enrich sẵn có mở rộng).
- `GET /transfers/{id}/discrepancies` → List `{items:[TransferDiscrepancyDto]}` (`INV_TRANSFER_DISCREPANCIES_SUCCESS`) với `id, voucher_id, line_id, line_no, sku_id, sku_code, lot_id, lot_no, dispatched_qty, received_qty, damaged_qty, discrepancy_qty, reason_code, resolution_status, resolved_at, resolved_by_name` (tên qua `EmployeeDirectoryPort` optional, fallback null).

### D2 — Ghi nhận chuyển kho: bắt buộc thực nhận, lý do lệch, bin/serial, validate resolve

- `TransferLine`, `DispatchLine`, `ReceiveTransferLine` bổ sung `bin_id` (optional, validate thuộc kho tương ứng, không frozen).
- `CreateTransferRequest.mode`: rỗng/`TWO_STEP` hợp lệ; giá trị khác → 400 `INV_VALIDATION_REQUIRED` field `mode`. Cùng kho giữ 409 `INV_SAME_WAREHOUSE_ONE_STEP`. `ONE_STEP` không hỗ trợ.
- `POST /transfers/{id}/receive`: **bắt buộc** `lines` không rỗng và phủ đúng mọi dòng của phiếu (thiếu/thừa/trùng `line_id` → 400 `INV_VALIDATION_REQUIRED` field `lines`). Mỗi dòng: `received_qty >= 0`, `damaged_qty >= 0`, `received_qty + damaged_qty <= dispatched_qty` (sai → 400 field `lines[<line_id>].received_qty|damaged_qty`); nếu `dispatched_qty - received_qty > 0` → `reason_code` bắt buộc (400 `INV_DISCREPANCY_REASON_REQUIRED` field `lines[<line_id>].reason_code`). Không còn hành vi "lines rỗng = nhận đủ".
- `POST /transfers/{id}/resolve-discrepancy`: chỉ khi phiếu `RECEIVED_WITH_DISCREPANCY` (khác → 409 `ERR_VOUCHER_INVALID_STATE`); `resolution ∈ {DISPOSED, COMPENSATED, CLEARED}` (`OPEN` hoặc khác → 400 `INV_VALIDATION_REQUIRED` field `resolution`); `reason` bắt buộc (400 `INV_DISCREPANCY_REASON_REQUIRED` field `reason`); giữ SoD `createdBy ≠ actor` → 403 `SOD_VIOLATION`; `in_transit_qty` phải 0 (409 `INV_TRANSIT_NOT_ZERO`); ghi audit.
- `dispatch`: validate serial (tồn tại cùng tenant, `IN_STOCK`, `currentWarehouseId == fromWarehouseId`) → đặt `IN_TRANSIT`; lưu `line.binId`; validate bin thuộc kho đi, không frozen; ghi audit `VOUCHER/STATUS_CHANGE` (không bắt buộc nhưng rẻ).
- `receive`: serial của dòng được đặt `IN_STOCK`, `currentWarehouseId = toWarehouseId`, `currentBinId = bin_id` khi `received_qty > 0`; `bin_id` đích mặc định `null` hoặc bin gửi lên (validate thuộc kho đích, không frozen). Khi mọi dòng nhận đủ (`dispatched == received`, `damaged == 0`) → `POSTED` + audit `VOUCHER/POST`; ngược lại → `RECEIVED_WITH_DISCREPANCY` + tạo `TransferDiscrepancy` (như code hiện tại, bổ sung `line_id`, `reason_code`).

### D3 — Idempotency & định danh: server-side identity, bỏ UUID client

- **Danh tính:** mọi `id` (voucher, line, lot, serial cập nhật, bin, session, stocktake line) do server sinh (`UUID.randomUUID()`) hoặc đã có trong DB; server không chấp nhận `id` client làm khóa tạo bản ghi (DTO create hiện không có `id`; giữ nguyên).
- **`idempotency_key`:** các field legacy (`ReceiveRequest`, `PickRequest`, `DispatchRequest`, `ReceiveTransferRequest`, `CountRequest`, `CreateReservationRequest`) giữ trong DTO để không vỡ contract, nhưng **không được dùng làm identity/dedup**; server bỏ qua giá trị client; UI **không** gửi/sinh `idempotency_key`.
- **Chống double-submit:** (a) UI disable nút gửi khi request in-flight và chỉ mở lại khi lỗi/thành công; (b) server dựa trên state machine nghiêm ngặt (`DRAFT→READY_TO_RECEIVE→IN_QC→POSTED`, `DRAFT→READY_TO_DISPATCH→IN_TRANSIT→POSTED|RECEIVED_WITH_DISCREPANCY`, `DRAFT→COUNTING→REVIEWING→POSTED`, `POSTED→REVERSED`) trả 409 `ERR_VOUCHER_INVALID_STATE`/`INV_STOCKTAKE_INVALID_STATE` cho request lặp; `InventoryPostingService.post` vẫn giữ khóa `idempotency_key` nội bộ theo line (`receipt:<voucher>:<line>`, `issue-post:<line>`, `transfer-dispatch:<line>`, `transfer-receive:<line>`, `reversal:<line>`, `stocktake:<line>`) làm lớp chặn ghi sổ trùng.
- **Không thêm bảng dedupe/migration** (xem ADR-S13-007).
- **Bỏ `newUuid()` client:** xóa helper/ID ngẫu nhiên cho `idempotency_key`, `skuBaseUomId`; `CreateSkuRequest.base_uom_id` thành **optional**: server lấy dòng `uoms[]` có `is_base=true` làm base, gán `uom_id` server-side nếu client bỏ trống (`uom_code` bắt buộc, `conversion_factor > 0`; đúng 1 dòng base; base factor phải = 1; nhiều base → 409 `INV_BASE_UOM_CONFLICT`; thiếu → 422 `INV_UOM_CONVERSION_MISSING` field `uoms`). `base_uom_id` client truyền (nếu có) chỉ được chấp nhận nếu khớp dòng base; ngược lại 409 `INV_BASE_UOM_CONFLICT`.

### D4 — Audit tối thiểu (không migration) & đọc audit

- **Ghi:** mở rộng dùng `InventoryAuditTrail.record` với bảng `inventory_audit_logs` hiện có; `action` chỉ dùng giá trị `InventoryAuditEvent` sẵn có (không thêm enum): `CREATE`, `UPDATE`, `STATUS_CHANGE`, `POST`, `REVERSE`, `PERIOD_CLOSE`, `PERIOD_UNLOCK`, `QC`. Danh sách writer:
  - WAREHOUSE: `CREATE` (mới), `UPDATE`, `STATUS_CHANGE` (đã có).
  - WAREHOUSE_ZONE / WAREHOUSE_RACK / WAREHOUSE_BIN: `CREATE` (trong createZone/createRack/createBin); WAREHOUSE_BIN `STATUS_CHANGE` cho freeze/unfreeze với `reason` và before/after `{is_frozen, reason}`; `STATUS_CHANGE` cho set default (`{is_default}`).
  - CONFIG: `UPDATE`, `entity_id = tenantId`, before/after `ConfigDto`.
  - PERIOD_LOCK: `PERIOD_CLOSE`, `PERIOD_UNLOCK` (`entity_id = lock.id`, reason = lý do mở khóa).
  - VOUCHER: `CREATE` (tạo phiếu receipt/issue/transfer), `POST` (receipt receive/qc khi POSTED; issue post; transfer receive đủ; stocktake approve tạo phiếu), `REVERSE` (original voucher id, after gồm `reversal_id`), `STATUS_CHANGE` (dispatch transfer).
  - STOCKTAKE_SESSION: `CREATE`, `UPDATE` (start DRAFT→COUNTING; review COUNTING→REVIEWING), `POST` (approve).
  - TRANSFER_DISCREPANCY: `CREATE` (khi receive tạo lệch), `UPDATE` (resolve, reason = lý do, after = resolution).
  - SKU/LOT: giữ writer hiện có (+ `CREATE` SKU, WAREHOUSE_BIN như trên).
- **Actor:** `qc` và `review`/`start` nhận thêm `actorId` từ resource (`guard.actorId()`) để audit/`postedBy` đúng người gọi; `QcInspection.inspector_id` vẫn lấy từ request (SoD QC độc lập là P1, ghi rõ).
- **Đọc:** `GET /audit` bổ sung query optional `actor_id` (UUID), `from`, `to` (ISO-8601, `createdAt >= from <= to`), giữ `entity_type`, `entity_id`, `auditTab`, `page`, `size`; trả khuôn mẫu 2; `GET /audit/{entityType}/{entityId}` giữ nguyên.
- **Không trả UUID thô:** `AuditLogDto.actor` = tên hiển thị lấy từ `Instance<EmployeeDirectoryPort>` (`findIdentityByUserId(actorId).fullName`) nếu có, ngược lại `null`; `actor_id` vẫn giữ cho máy/QA; UI hiển thị i18n `inventory.actor.unknown` khi `actor = null`. Áp dụng tương tự `PeriodLockDto.closed_by_name`/`unlock_approver_name` (fallback null).
- **Writer idempotent tối thiểu:** audit chỉ ghi khi mutation thực sự thành công trong cùng transaction JTA (rollback thì không còn dòng).

### D5 — Error code, DTO, field lỗi

- **Error code mới (UPPER_SNAKE_CASE):** `INV_BIN_FROZEN` (409, params `bin_id`,`bin_code`,`warehouse_id`), `INV_BIN_REQUIRED` (400 field `bin_id`, params `warehouse_id`,`bin_mode`), `INV_BIN_WAREHOUSE_MISMATCH` (400 field `bin_id`, params `bin_id`,`warehouse_id`), `INV_ZONE_WAREHOUSE_MISMATCH` (400 field `zone_id`), `INV_RACK_WAREHOUSE_MISMATCH` (400 field `rack_id`), `INV_RACK_ZONE_MISMATCH` (400 field `rack_id`, params `zone_id`,`actual_zone_id`), `INV_BRANCH_NOT_FOUND` (400 field `branch_id`), `INV_DISCREPANCY_REASON_REQUIRED` (400 field `reason_code` hoặc `reason`), `INV_PARTIAL_ACTION_REQUIRED` (400 field `partial_action`), `INV_EXPORT_FORMAT_UNSUPPORTED` (400 field `format`). Tất cả khai báo `InventoryErrorCode` + key `inventory.error.<CODE>` trong 4 file i18n (`plugins/inventory/src/main/resources/META-INF/resources/i18n/{vi,en}.json` + `plugins/inventory/web/src/i18n/{vi,en}.json`) + TS error map nếu có.
- **Success code mới:** `INV_WORKSPACE_OVERVIEW_SUCCESS`, `INV_BRANCH_OPTIONS_SUCCESS`, `INV_SCAN_SUCCESS`, `INV_TRANSFER_GET_SUCCESS`, `INV_TRANSFER_LINES_SUCCESS`, `INV_TRANSFER_DISCREPANCIES_SUCCESS`, `INV_RACK_LIST_SUCCESS`, `INV_BIN_DEFAULT_UPDATED`.
- **ResponseKey/Json:** mọi key DTO mới thêm vào `InventoryResponseKey` + `InventoryResponseKey.Json` (1-1 theo `InventoryContractTest`) và interface TS tương ứng; không dùng string literal. Danh sách key mới tại DES-API §7.
- **Field lỗi dòng:** quy ước `lines[<index>].<field>` cho create (index 0-based) và `lines[<line_id>].<field>` cho action trên dòng đã tồn tại; `params` kèm `line_id`/`line_no`/`sku_id`/giá trị liên quan. Header field dùng snake_case (`warehouse_id`, `reason`, `partial_action`, `checker_user_id`, `scope_type`, `near_expiry_days`).

### D6 — Receipt/Issue/Stocktake/Reversal validation bổ sung

- **Receipt receive:** `partial_action` ∈ {`COMPLETE_SHORT`, `BACKORDER`} (hoặc rỗng nếu không thiếu) khi có dòng `actual_qty < expected_qty`; thiếu chọn → 400 `INV_PARTIAL_ACTION_REQUIRED` field `partial_action` (params `line_no`,`expected_qty`,`actual_qty`). `bin_id` validate theo D2/D7. Serial áp dụng cho SKU `SERIAL` (non-QC: cập nhật ngay trong receive; nhánh QC: lưu `line.serial_ids`, khi `qc` Pass áp dụng; nếu `fail_qty > 0` mà có serial → 400 field `pass_qty` `INV_VALIDATION_REQUIRED`, không hỗ trợ trộn Pass/Fail cho serial). `INV_QC_SUM_MISMATCH` giữ nguyên.
- **Issue pick:** validate bin (thuộc `fromWarehouseId`, không frozen), validate lot khi `lot_id` tường minh hoặc tự chọn: `qcStatus == PASS` (khác → 422 `INV_LOT_BLOCKED` params `lot_id`,`qc_status`), `expiryDate >= today` (quá hạn → 422 `INV_LOT_EXPIRED` params `lot_id`,`expiry_date`,`sku_id`); giữ `ERR_SERIAL_NOT_IN_STOCK`/`ERR_SERIAL_WRONG_WAREHOUSE`; vượt khả dụng giữ 422 `ERR_INSUFFICIENT_AVAILABLE_STOCK` (params `available`,`requested`,`sku_id`,`warehouse_id`,`lot_id` nếu có).
- **Stocktake:** `scope_type` ∈ {`FULL`, `CYCLE`} (khác → 400 field `scope_type`); `start()` lọc balance theo `bin_ids` (nếu có) và `category_ids` (theo `Sku.categoryId` tenant); `blind_count=true` + `COUNTING` → `StocktakeLineDto.system_qty`/`variance_qty` = `null` (bỏ key); `CountLine.counted_qty >= 0`; `review`/`lines`/`counts`/`start`/`create` vẫn `stocktake:manage`; `approve` giữ `voucher:approve` + `threshold_check` (`abs(variance) > 1` → 422 `INV_VARIANCE_THRESHOLD` params `variance_qty`,`line_id`) + SoD + kỳ. Bổ sung `scope_type` vào `StocktakeSessionDto`.
- **Reversal:** `reason` bắt buộc non-blank → 400 field `reason` `INV_VALIDATION_REQUIRED`; giữ `SOD_VIOLATION`, `ERR_PERIOD_CLOSED`, `ERR_VOUCHER_IMMUTABLE`, `ERR_REVERSAL_WOULD_NEGATIVE`; ghi audit D4.
- **Period:** `closePeriod` validate `period_month`/`closed_until` non-null (như hiện tại); `PeriodLockDto` thêm `closed_at`, `unlock_reason`, `closed_by_name`, `unlock_approver_name`; giữ `INV_PERIOD_OVERLAP`, `INV_PERIOD_UNLOCK_REASON_REQUIRED`, SoD checker ≠ maker/actor.
- **QC actor:** `ReceiptService.qc` nhận `actorId`; `postedBy`/audit dùng actor; `inspector_id` vẫn từ request và lưu `QcInspection.inspector_id` (ghi rõ SoD QC/independent inspector là P1).

### D7 — Master data & bin/bin-mode (chi tiết xem ADR-S13-007)

- Validate chuỗi Zone/Rack/Bin thuộc kho; bin frozen không dùng khi nhập/xuất/chuyển; `bin_id` bắt buộc khi `bin_mode != NONE` (nếu kho có bin `is_default=true` được phép lấy mặc định; không có → 400 `INV_BIN_REQUIRED`); `bin_mode = NONE` giữ `bin_id = null` trừ khi client gửi bin hợp lệ. `freeze` bắt `reason` non-blank (400 field `reason` `INV_VALIDATION_REQUIRED`) + audit; thêm `PATCH /bins/{id}/default`; `GET /warehouses/{id}/racks`.
- `branch_id` validate qua `OrganizationDirectoryPort` khi port khả dụng (không tồn tại → 400 `INV_BRANCH_NOT_FOUND` field `branch_id`); port không khả dụng → chấp nhận `branch_id` client gửi (không kiểm) + `branch_name` null.
- `warehouse_type`/`bin_mode` bất biến sau tạo; `UpdateWarehouseRequest` không đổi 2 trường này (UI read-only); `CreateBinRequest` validate zone/rack; `createSku` validate min/max/safety ≥ 0, min ≤ max; barcode cập nhật được (`UpdateSkuRequest.barcode`).

### D8 — Export XNT & near-expiry

- `GET /reports/xnt` bổ sung `sku_name` trong `XntRowDto` (enrich `Sku.name`); `export` bổ sung query `branch_id` truyền vào lọc như `xnt`; `format` chỉ nhận `csv` (rỗng/csv; khác → 400 `INV_EXPORT_FORMAT_UNSUPPORTED` field `format`).
- **Sửa cắt im lặng:** `exportXnt` lấy `totalItems` (`xnt(...,0,1)` hoặc count), nếu `totalItems > maxExportRows (20000)` → 413 `INV_EXPORT_TOO_LARGE` params `max_rows=20000`; ngược lại `pageThrough` từng trang 200 (không dùng `size=100`/cắt) gom đủ `totalItems` dòng rồi mới ghi CSV.
- CSV: UTF-8 có BOM (3 byte `EF BB BF`), `Content-Type: text/csv; charset=UTF-8`, `Content-Disposition: attachment; filename="inventory-xnt.csv"`, cột `sku_code,sku_name,opening_qty,received_qty,issued_qty,closing_qty` (không UUID thô). XLSX P1.
- `near_expiry_days`: `ConfigDto`/`ConfigUpdateRequest` đổi field sang số nguyên (nullable khi PUT), mặc định 7, validate 0..365; `ReportService.balances(near_expiry=true)` dùng giá trị config (fallback 7) với điều kiện `expiry_date >= today && expiry_date <= today + N ngày`; UI hiển thị đúng N đã cấu hình (label i18n params `days`). `GET /config` vẫn đọc Redis, mặc định `AVCO/false/false/7/3`; `stale_transit_days` validate 1..365, chỉ lưu (không scheduler — `TRANSIT_STALE` P1).
- `costing_method`: chỉ `AVCO`; PUT khác current → 403 `SOD_VIOLATION` (giữ code `ReportService.java:523-525`); ghi audit `CONFIG/UPDATE` trước/sau.
- **Picking suggestion (AC-10):** giữ `PickingSuggestionDto` hiện có — `suggested_qty` là số khả dụng gợi ý (available) của lô/bin; lý do gợi ý thể hiện qua `strategy` (FEFO/FIFO/SERIAL) và `expiry_date`; không thêm field/DTO.

## 3. Hệ quả

**Tích cực:** UI chuyển kho nhận/resolve đủ dữ liệu và lỗi theo dòng; không còn cắt im lặng export; policy thay đổi có audit trong PostgreSQL (được `pg_dump`); near-expiry trung thực; không UUID client; audit đọc/lọc có actor tên hoặc fallback; không migration DB.

**Tiêu cực / chấp nhận:**
- `idempotency_key` gửi lên bị bỏ qua: client cũ gửi vẫn không lỗi nhưng không có tác dụng (ghi rõ tài liệu); chống lặp dựa state machine + UI disable (đủ cho P0, test double-submit).
- Không hỗ trợ QC trộn Pass/Fail cho SKU serial (400 rõ ràng) — P1 nếu cần.
- `ONE_STEP`/cùng kho vẫn 409 `INV_SAME_WAREHOUSE_ONE_STEP`; không hứa 1 bước.
- Đổi `near_expiry` từ `isBefore` sang khoảng đóng `[today, today+N]` → lô đã hết hạn không còn trong bộ lọc `near_expiry` (nằm ở Aging bucket `EXPIRED`); QA kiểm lại theo mô tả mới.
- `exportXnt` đọc toàn bộ SKU/ledger tenant như `xnt` hiện tại (SME); nếu lớn cần tối ưu sau (P1).

## 4. Phương án bị loại

| Phương án | Lý do loại |
| :--- | :--- |
| Trả `lines`/`discrepancies` nhúng trong `GET /transfers` list | Payload nặng cho list, phá khuôn mẫu paged; các loại phiếu khác tách `/{id}/lines` |
| Thêm bảng `idempotency_keys` | Cần migration/RLS/TTL, ngoài nhu cầu state machine; rủi ro dữ liệu |
| Giữ nhận đủ khi `lines` rỗng | Trái AC-11 ("buộc nhập thực nhận") |
| Cho phép resolve `OPEN` hoặc không reason | Trái AC-11/13; dễ bypass SoD quy trình |
| Thêm cột `freeze_reason` vào `warehouse_bins` | Không cần: audit log có `reason`, index `(tenant_id, entity_type, entity_id, created_at)` đủ enrich cho trang bin |
| Trả `actor` = UUID rồi UI tự cắt | Vi phạm AC-30 (0 UUID thô); dùng tên hoặc null + i18n fallback |
| Export giữ CSV `sku_id` | Không thân thiện/không mở bằng Excel; đổi sang `sku_code,sku_name` |
| `format=xlsx` trả 406/ghi đè | P1; P0 trả 400 `INV_EXPORT_FORMAT_UNSUPPORTED` rõ ràng |

## 5. Kiểm chứng dự kiến (JUnit 5 + RestAssured trên PostgreSQL + Redis thật)

| Nhóm test | Kịch bản | Kỳ vọng |
| :--- | :--- | :--- |
| Transfer read | `POST /transfers` 2 dòng → `GET /{id}`, `/lines`, `/discrepancies` | 200; lines đủ `sku_code`,`uom_code`,`bin_code`,`lot_no`; discrepancies rỗng khi chưa nhận |
| Transfer receive bắt buộc | receive `lines: []` hoặc thiếu 1 dòng / thiếu `reason_code` khi thiếu / `damaged + received > dispatched` | 400 với field đúng; dữ liệu không đổi |
| Transfer lệch & resolve | receive thiếu 2 → `RECEIVED_WITH_DISCREPANCY` + discrepancy `OPEN`; actor = creator resolve → 403 `SOD_VIOLATION`; actor khác `resolution=DISPOSED`+reason → `POSTED`; resolve lần 2 → 409; `resolution=OPEN` → 400 | Đúng trạng thái/audit/`in_transit=0` |
| Transfer bin/serial | dispatch line có `bin_id` thuộc bin balance; bin frozen → 409 `INV_BIN_FROZEN`; serial `IN_STOCK` → `IN_TRANSIT` → nhận → `IN_STOCK` kho đích | Balance theo bin khớp; serial đúng trạng thái/kho |
| Idempotency | Gửi lặp `pick`/`post`/`approve`/`reverse`/`receive` | 409 state (`ERR_VOUCHER_INVALID_STATE`/`INV_STOCKTAKE_INVALID_STATE`), không tạo ledger/audit lần 2; request có `idempotency_key` client vẫn không đổi hành vi |
| Không UUID client | `createSku` không `base_uom_id` (chỉ `uoms[{uom_code,conversion_factor,is_base}]`), tạo kho không branch khi port tắt | 201; `base_uom_id` server sinh; `GET /workspace/branches` `available:false` |
| Audit writers | Tạo/ sửa/ status/ freeze/ default bin, PUT config, close/unlock kỳ, post/reverse voucher, stocktake create/review/approve → `GET /audit?entity_type=...` | Có dòng đúng `entity_type/action/actor_id/reason`; freeze có `reason`; config before/after; audit không UPDATE/DELETE được (trigger) |
| Audit đọc | Lọc `actor_id`, `from`, `to`, `entity_type`; `actor` khi có employee vs không có | Kết quả đúng; `actor` null khi thiếu, không phải UUID; `GET /audit/{type}/{id}` 404 khi rỗng |
| Export | 200 dòng; 20001 dòng (seed); `format=xlsx`; `from > to`; `branch_id` | 200 CSV đủ 200 dòng + BOM + cột `sku_code,sku_name,...`; 413 `INV_EXPORT_TOO_LARGE` params `max_rows`; 400 `INV_EXPORT_FORMAT_UNSUPPORTED`; 400 `INV_DATE_RANGE_INVALID`; lọc branch đúng |
| Near-expiry | config `near_expiry_days=3`; lô hết hạn, lô hôm nay, lô +3, lô +4 | Chỉ lô trong `[today, today+3]`; hết hạn không vào; `GET /config` trả 3 |
| Stocktake | `scope_type=CYCLE` + `bin_ids`; blind COUNTING; approve `threshold_check=true` lệch 1.5; actor=creator | Lines chỉ bin chọn; `system_qty`/`variance_qty` vắng khi blind; 422 `INV_VARIANCE_THRESHOLD` line_id/variance_qty; 403 `SOD_VIOLATION` |
| Receipt | thiếu không chọn `partial_action`; `BACKORDER`; `require_qc` + lô; `qc` pass+fail ≠ actual; serial qua receive/QC | 400 `INV_PARTIAL_ACTION_REQUIRED`; backorder `-BO` DRAFT; `IN_QC`→`POSTED`; 422 `INV_QC_SUM_MISMATCH`; serial `IN_STOCK` |
| Issue | pick lô `BLOCKED`/hết hạn; vượt available; bin frozen | 422 `INV_LOT_BLOCKED`/`INV_LOT_EXPIRED`/`ERR_INSUFFICIENT_AVAILABLE_STOCK` (params available/requested); 409 `INV_BIN_FROZEN` |
| Reversal | thiếu reason; kỳ khóa; actor=creator; hợp lệ | 400 field `reason`; 409 `ERR_PERIOD_CLOSED`; 403 `SOD_VIOLATION`; tạo `REVERSAL POSTED`, gốc `REVERSED`, audit `REVERSE` |

## 6. Điều kiện đổi quyết định

- Cần hỗ trợ `ONE_STEP`/cùng kho hoặc idempotency phân tán client (retry mạng ngoài UI) → mở item P1 thiết kế lại trạng thái/lưu key server.
- Cần XLSX thật hoặc export > 20k dòng → P1 (streaming/async, ngoài 4 container mặc định không cần dịch vụ thêm).
- Cần SoD QC độc lập (`inspector_id` ≠ người nhận, checker bắt buộc) → P1 sau `Q-R4-26`; không đổi contract hiện tại.

## 7. Lịch sử phiên bản

| Phiên bản | Ngày | Owner | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-18 | `sdlc-architect` | Lập ADR: read contract chuyển kho, receive/resolve bắt buộc, idempotency server-side bỏ UUID client, audit writers/filters/actor, error code/field lỗi, export CSV sửa cắt im lặng, near-expiry nối config | Draft — Proposed |
| 0.2 | 2026-12-18 | `sdlc-architect` | Đối soát 24 AC (lượt 3): bổ sung audit `VOUCHER/CREATE`, `STOCKTAKE_SESSION/UPDATE` cho start, `TRANSFER_DISCREPANCY/CREATE`; ghi rõ `PickingSuggestionDto.suggested_qty` là available và lý do theo `strategy` (AC-10); không đổi quyết định cốt lõi | Draft — Proposed |
