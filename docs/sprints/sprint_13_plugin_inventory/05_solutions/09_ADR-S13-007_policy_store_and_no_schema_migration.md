# [ADR-S13-007] Chính Sách Kho Lưu Redis, Không Migration Schema & Quy Tắc Validate Master Data

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | ADR-S13-007 / Architecture Decision Record (Bước 05) / Sprint 13 — Rework 4 (2026-12-18) |
| Trạng thái / phiên bản / cập nhật | **Draft — Proposed** (`Self-reviewed`; chờ PM gate DES `TASK-767`; khách hàng/reviewer độc lập Pending) / **0.2** / 2026-12-18 |
| Owner / reviewer | Solution Architect (`sdlc-architect`) / Self-reviewed; PM gate `TASK-767` Pending |
| Quyết định liên quan | [SOL-S13-002](./06_SOL-S13-002_inventory_rework4_solution.md) 0.2 · [ADR-S13-006](./08_ADR-S13-006_transfer_read_contract_idempotency_and_audit.md) 0.2 · [CONF-S13-004](../04_confirmation/04_CONF-S13-004_inventory_rework4_scope_and_ac.md) 0.1 AC-05/06/08/10/11/12/16/24 |
| Đầu vào | [DES-DB-S13-001](../06_designs/db/01_DES-DB-S13-001_inventory_schema.md) 0.1 · migration hiện hành `src/backend/src/main/resources/db/migration/V12.10.0__inventory_module_schema.sql`, `V12.11.0__module_rls_and_grants.sql`, `V12.12.0__tenant_modules_backfill.sql` · [HANDOFF-S13-REWORK4-ARCH](../07_items/00_HANDOFF-S13-REWORK4-ARCH.md) 0.1 §4.4, §5.6 · [agent_architect.md](../../../../.agents/rules/agent_architect.md) Mục 2–3 |
| Đọc trước / đọc tiếp | SOL-S13-002 0.2, DES-DB-S13-003 0.2, DES-API-S13-003 0.3, DES-ARCH-S13-002 0.2 (lượt 3: đồng bộ AC/ID sau đối soát) |

---

## 1. Bối cảnh (đã kiểm chứng)

1. **Policy kho nằm ở Redis:** `ReportService.putConfig` ghi `redis.value(String.class).set("inventory:config:" + tenantId, json)` (`service/ReportService.java:533`), `getConfig` đọc key đó (`:549`), mặc định `AVCO/false/false/[]/3` (`:547-565`). `scripts/sme/backup.mjs` chỉ `pg_dump -Fc` PostgreSQL, không dump Redis. `costing_method` khác giá trị hiện tại → 403 `SOD_VIOLATION` (`:523-525`).
2. **Schema inventory hiện hành:** Flyway một nguồn tại `src/backend/src/main/resources/db/migration/`, mới nhất `V12.12.0__tenant_modules_backfill.sql`; schema inventory gộp ở `V12.10.0` (25 bảng), RLS/policy/grant/view ở `V12.11.0`. Các bảng đã có đủ cột cho Rework 4: `period_locks.unlock_reason/unlock_approver_id/closed_at`, `transfer_discrepancies.line_id/resolution_status/resolved_by/resolved_at`, `stocktake_sessions.scope_type/bin_ids/category_ids/blind_count/freeze_bins`, `inventory_vouchers.parent_voucher_id/reversal_of_id/posting_at/created_by/posted_by`, `inventory_voucher_lines.bin_id/serial_ids/expected_qty/actual_qty/received_qty/backorder_voucher_id`, `warehouse_bins.is_frozen/is_default`, `skus.barcode/category_id/min_qty/max_qty/safety_stock`, `sku_uoms.barcode`, `inventory_audit_logs(entity_type, entity_id, action, before_data, after_data, reason, actor_id, created_at)` với trigger chống UPDATE/DELETE.
3. **Grants/RLS:** `V12.11.0` ENABLE+FORCE RLS mọi bảng module, policy tenant fail-closed, `openerp_app` có SELECT/INSERT/UPDATE/DELETE trên 25 bảng inventory; audit log chặn UPDATE/DELETE bằng trigger. Không có bảng/cột nào cần thêm cho các quyết định tại ADR-S13-005/006.
4. **Master data hiện trạng:** `freezeBin` (`MasterDataService.java:282-292`) bỏ qua `reason`, không audit; `createBin` (`:258-279`) không kiểm `zoneId`/`rackId` thuộc kho; `createRack` chỉ kiểm zone tồn tại cùng tenant; không có endpoint đặt bin mặc định; `createWarehouse` không kiểm `branch_id`; `UpdateWarehouseRequest` không có `bin_mode`/`warehouse_type`; `SkuDto` thiếu `barcode`; `createSku` buộc `base_uom_id` client (`:328-334`); `UpdateSkuRequest` không có `barcode`; `UpdateSkuRequest` không có `tracking_mode` (bất biến).
5. **Port in-process có sẵn:** `OrganizationDirectoryPort.listBranches(status,page,size)` (`plugins/sdk/src/main/java/com/vn9melody/openerp/plugin/sdk/port/OrganizationDirectoryPort.java`) và `EmployeeDirectoryPort.findIdentityByUserId(UUID)` (`.../EmployeeDirectoryPort.java`) do `organization`/`employee` implement; `attendance`/`document-template` đã tiêu thụ qua `Instance<...>`.

## 2. Quyết định

### D1 — Policy kho tiếp tục lưu Redis trong Rework 4; audit before/after ghi PostgreSQL

- `GET/PUT /api/v1/inventory/config` giữ storage Redis `inventory:config:<tenantId>` (một Redis dùng chung, không thêm dịch vụ/bảng ở P0).
- `PUT /config`:
  - Validate: `allow_negative_default`/`require_qc_default` boolean nếu có; `near_expiry_days` integer (0..365) hoặc null; `stale_transit_days` integer (1..365) hoặc null; `costing_method` nếu khác giá trị hiện tại (`AVCO`) → 403 `SOD_VIOLATION` (giữ code hiện có); nếu bằng thì hợp lệ (no-op ghi audit? chỉ audit khi có thay đổi giá trị thực tế).
  - Ghi audit `CONFIG/UPDATE` vào `inventory_audit_logs` trong cùng JTA transaction **trước khi** ghi Redis hoặc sau khi ghi Redis thành công; nếu Redis lỗi → 503 `INV_CROSS_PLUGIN_UNAVAILABLE` và rollback audit (không có audit khi không đổi được).
  - `entity_id` = `tenantId` (bảng yêu cầu UUID NOT NULL); `before_data`/`after_data` = JSON `ConfigDto`; `actor_id` = người gọi.
- `ConfigDto`/`ConfigUpdateRequest`: đổi `near_expiry_days` sang `Integer` (mặc định đọc ra `7` khi Redis thiếu/không phải số; khi ghi giá trị cũ `[]`/không phải số được chuẩn hóa về `7`), `stale_transit_days` mặc định `3`. Đây là thay đổi contract có chủ đích, ghi rõ tại DES-API; UI chưa từng dùng 2 field này nên không vỡ UI hiện có.
- **Rủi ro backup được chấp nhận có kiểm soát:** `pg_dump` không có policy; restore DB + Redis cũ có thể làm policy lệch/khôi phục mặc định. Ghi rõ trong guide/runbook và audit PostgreSQL cho thay đổi; backup Redis/migrate policy sang DB là P1 (`[Đề xuất tách item]` với PM/Architect sau Rework 4).
- `stale_transit_days` chỉ lưu; không có job phát `TRANSIT_STALE` trong P0 (P1 AC-21).

### D2 — Không tạo migration `V12.13.0` (không DDL)

- **Không** thêm/sửa bảng, cột, index, constraint, trigger, view hay grant; `src/backend/src/main/resources/db/migration/` giữ nguyên tới `V12.12.0`. Không sửa `plugins/inventory/migrations/` (legacy đọc-only).
- Mọi dữ liệu mới Rework 4 dùng bảng/cột sẵn có:
  - audit → `inventory_audit_logs` (không cần cột; `freeze_reason`/`frozen_at` của bin enrich từ audit mới nhất `entity_type='WAREHOUSE_BIN'`, `action='STATUS_CHANGE'`, `reason`, `created_at`; `zone_code`/`rack_code` qua repository).
  - policy → Redis key (không bảng) + audit PostgreSQL.
  - transfer read/validate → `inventory_vouchers`, `inventory_voucher_lines`, `transfer_discrepancies` (đã có `bin_id`, `line_id`, `resolution_status`).
  - stocktake scope → `stocktake_sessions.scope_type/bin_ids/category_ids`.
  - serial → `serials.status/current_warehouse_id/current_bin_id/voucher_id`.
  - period → `period_locks.unlock_reason/unlock_approver_id/closed_at`.
  - SKU barcode/định mức → `skus.barcode/min_qty/max_qty/safety_stock`.
- Enrich tên chi nhánh/người dùng: đọc in-process qua SDK port, không thêm cột/không ghi chéo bảng module khác.
- **Đánh giá index:** `inventory_audit_logs` hiện có `idx_audit_entity (tenant_id, entity_type, entity_id, created_at DESC)`; `GET /audit` theo tenant + thời gian (không entity) có thể quét toàn bộ dòng tenant. Với SME, chấp nhận P0; nếu dữ liệu audit lớn, đề xuất P1 `CREATE INDEX CONCURRENTLY idx_audit_tenant_created ON inventory_audit_logs (tenant_id, created_at DESC)` qua migration riêng (không tự thêm bây giờ).
- Lý do không migration: giảm rủi ro dữ liệu QA đang có (không reset DB), không cần backfill/validate dữ liệu cũ, rollback đơn giản, đúng yêu cầu "chỉ thêm nếu thật cần".

### D3 — Validate master data & enforce bin khóa (trong module, không DDL)

- **Chi nhánh:** `branch_id` optional khi tạo/sửa kho; nếu có và `OrganizationDirectoryPort` khả dụng → phải tồn tại trong danh sách branch active của tenant, ngược lại 400 `INV_BRANCH_NOT_FOUND` field `branch_id`; port không khả dụng → bỏ qua kiểm (ghi rõ), lưu giá trị; `branch_name`/`branch_code` enrich khi port khả dụng, ngược lại null (UI fallback i18n).
- **Kho:** `warehouse_type`, `bin_mode` chỉ nhận khi tạo (validate enum sẵn có); `PUT /warehouses/{id}` không đổi 2 trường (bỏ qua nếu client gửi? DTO không khai báo nên Jackson bỏ; ghi rõ bất biến); `bin_mode=NONE` tạo bin `DEFAULT` `is_default=true` như hiện tại; `SIMPLE/FULL_TREE` không tạo bin ảo; `PATCH status` giữ kiểm `INV_WAREHOUSE_HAS_STOCK`; `PUT`/`POST` ghi audit.
- **Zone → Rack → Bin:**
  - `POST /warehouses/{id}/zones`: kho tồn tại + scope; trùng mã trong kho → 409 `INV_ZONE_CODE_EXISTS`; audit `WAREHOUSE_ZONE/CREATE`.
  - `POST /zones/{id}/racks`: zone tồn tại cùng tenant; trùng mã trong zone → 409 `INV_RACK_CODE_EXISTS`; audit `WAREHOUSE_RACK/CREATE`.
  - `POST /warehouses/{id}/bins`: `zone_id` nếu có phải tồn tại tenant và `zone.warehouseId == warehouseId` (khác → 400 `INV_ZONE_WAREHOUSE_MISMATCH` field `zone_id`); `rack_id` nếu có phải tồn tại tenant và `rack.warehouseId == warehouseId` (khác → 400 `INV_RACK_WAREHOUSE_MISMATCH` field `rack_id`), và nếu có cả `zone_id` thì `rack.zoneId == zone_id` (khác → 400 `INV_RACK_ZONE_MISMATCH` field `rack_id`); trùng mã trong kho → 409 `INV_BIN_CODE_EXISTS`; audit `WAREHOUSE_BIN/CREATE`.
  - `GET /warehouses/{id}/racks?zone_id=` (mới, `warehouse:read`): trả list rack của kho (lọc zone nếu có), khuôn mẫu 3 `{items}`.
  - `PATCH /bins/{id}/default` (mới, `warehouse:manage`): đặt bin `is_default=true`, clear `is_default=false` cho các bin khác cùng kho, validate bin cùng tenant; audit `WAREHOUSE_BIN/STATUS_CHANGE` before/after `{is_default}`; trả `BinDto`.
  - `PATCH /bins/{id}/freeze`: body `{frozen, reason}`; `reason` bắt buộc non-blank cho cả khóa và mở (400 field `reason` `INV_VALIDATION_REQUIRED`); set `isFrozen`; audit `WAREHOUSE_BIN/STATUS_CHANGE` reason + before/after; trả `BinDto`.
- **Enforce bin khóa/sai kho:** helper dùng chung `InventoryBinGuard` (hoặc method trong `MasterDataService`) áp cho:
  - `receive` receipt: với `bin_id` client gửi → tồn tại tenant, `warehouseId == voucher.toWarehouseId` (khác → 400 `INV_BIN_WAREHOUSE_MISMATCH`), `!isFrozen` (frozen → 409 `INV_BIN_FROZEN`); nếu `bin_id` null và `warehouse.binMode != NONE` → lấy bin `is_default=true` của kho nếu có, không có → 400 `INV_BIN_REQUIRED` field `bin_id`; nếu `bin_mode == NONE` → giữ null.
  - `issue pick`: `bin_id` client gửi validate như trên theo `fromWarehouseId` và frozen; nếu null + `bin_mode != NONE` → bin default hoặc 400 `INV_BIN_REQUIRED`.
  - `transfer create/dispatch/receive`: `bin_id` (nếu có) validate thuộc kho nguồn/đích tương ứng, không frozen; nếu null + `bin_mode != NONE` → default bin hoặc 400 `INV_BIN_REQUIRED` (dispatch nguồn, receive đích); `bin_mode == NONE` cho phép null.
  - `stocktake create/start` (AC-05: bin khóa không dùng được khi kiểm kê): `POST /stocktakes` với `bin_ids` gửi lên phải thuộc `warehouse_id` và không frozen (frozen → 409 `INV_BIN_FROZEN` field `bin_ids`); `start()` bỏ qua `StockBalance` có `binId` trỏ bin `isFrozen=true` khi tạo `StocktakeLine` (cả `FULL`/`CYCLE`).
  - Không enforce cho reversal/stocktake approve (khôi phục/ghi sổ theo dòng lịch sử đã có bin; ghi rõ).
  - **Dữ liệu cũ:** không đổi `stock_balances` hiện có (nhiều dòng `bin_id NULL`); chỉ request mới chịu luật; test hồi quy trên dữ liệu `qa-s22-demo`.
- **SKU/UoM:**
  - `POST /skus`: `base_uom_id` optional; xác định dòng base trong `uoms[]` (đúng 1 `is_base=true`); nếu client không gửi `uom_id` cho dòng nào → server sinh `UUID.randomUUID()`; `uom_code` bắt buộc non-blank; `conversion_factor > 0`; dòng base factor phải = 1 (khác → 409 `INV_BASE_UOM_CONFLICT`); thiếu dòng base → 422 `INV_UOM_CONVERSION_MISSING` field `uoms`; `min_qty`/`max_qty`/`safety_stock` ≥ 0; `max_qty` nếu có phải `>= min_qty` (400 field `max_qty`/`min_qty` `INV_VALIDATION_REQUIRED`); `tracking_mode` enum sẵn có; audit `SKU/CREATE`.
  - `PUT /skus/{id}`: thêm `barcode` optional; validate min/max/safety như trên; `tracking_mode` bất biến (không nhận trong DTO update; nếu client đổi qua endpoint khác không có); audit `SKU/UPDATE` hiện có (mở rộng before/after gồm `barcode`).
  - `POST /skus/{id}/uoms`: validate `uom_id`/`uom_code`/factor; base conflict/duplicate giữ nguyên code; nếu `is_base=true` và base chưa có → gán `baseUomId` cho SKU; `uom_code` bắt buộc.
  - `SkuDto` thêm `barcode`, `name_en` (additive); `category_name` vẫn null (fallback `TASK-683`); `GET /skus` `q` khớp `sku_code` hoặc `barcode` (case-insensitive) — không đổi phân trang.

### D4 — Tên hiển thị người dùng/chi nhánh qua SDK port (optional, fallback)

- Inject `Instance<OrganizationDirectoryPort>` / `Instance<EmployeeDirectoryPort>` vào `InventoryDtoEnricher` (hoặc service enrich mới) — không import module khác, chỉ package `plugin.sdk.port.*` (được `ModuleBoundaryArchitectureTest` cho phép).
- Chi nhánh: `pageThrough` `listBranches("ACTIVE", page, size)` (size 200) → map `id → code,name`; enrich `WarehouseDto.branch_code/branch_name`; endpoint `workspace/branches` dùng cùng nguồn, trả `available=false` nếu port thiếu/lỗi.
- Người dùng: với tập actor/checker/approver trong trang (≤ 20–50 id), gọi `findIdentityByUserId` trong try/catch; có → `fullName`; ngược lại `null`. Không dùng `IamDirectoryPort` (chỉ có offboarding/list tenant admins) và không gọi REST.
- Không chặn nghiệp vụ khi enrich lỗi; không cache bền (tính theo request); không log PII.

## 3. Hệ quả

**Tích cực:** không DDL/không reset dữ liệu; policy có audit bền trong PostgreSQL; master data được kiểm chứng chuỗi/khóa/bin; tên chi nhánh/người dùng hiển thị thân thiện khi dữ liệu nền có, fallback an toàn khi không; không cần permission Core mới.

**Tiêu cực / chấp nhận:**
- Policy vẫn mất khi chỉ restore PostgreSQL sang môi trường Redis trống → về mặc định; ghi rõ rủi ro + P1.
- `near_expiry_days` đổi kiểu dữ liệu `JsonNode` → `Integer`: client cũ gửi mảng sẽ bị 400 (chấp nhận, không có UI cũ dùng).
- `bin_id` bắt buộc cho kho `bin_mode != NONE` có thể chặn luồng cũ nếu dữ liệu kho QA chưa có default bin → QA/Dev seed default bin hoặc chọn bin; test hồi quy.
- Enrich chi nhánh/người dùng gọi SDK port trong transaction đọc; nếu port ném lỗi bất ngờ → bắt và trả null; không retry.
- Không index audit theo thời gian: chậm dần nếu audit rất lớn; P1.

## 4. Phương án bị loại

| Phương án | Lý do loại |
| :--- | :--- |
| Tạo `V12.13.0` thêm `warehouse_bins.freeze_reason/frozen_at`, bảng `inventory_configs` | Không thật cần (audit + Redis đủ P0); thêm rủi ro migration/RLS/backfill; P1 mới cần bảng config |
| Lưu policy vào `inventory_form_snapshots` hoặc bảng khác hiện có | Bảng không đúng ngữ nghĩa, khóa/mapping phức tạp, dễ ghi đè |
| Gọi `/api/v1/org/branches` từ UI hoặc đọc view `api_org_branch_v` bằng SQL | Yêu cầu permission Core mới / query view không cần thiết; SDK port in-process là contract đúng |
| Thêm cột `bin_id NOT NULL` mặc định cho balance | Phá dữ liệu cũ `bin_id NULL`, cần backfill/migration |
| Tự sinh UUID `uom_id` client rồi gửi | Đã cấm; server sinh, client gửi `uom_code`/factor/is_base |
| Đặt `is_default` bằng cách xóa/tạo bin | Mất tham chiếu bin cũ; dùng PATCH default + audit |
| Gọi REST employee để lấy tên | Vi phạm ranh giới in-process; dùng `EmployeeDirectoryPort` optional |

## 5. Kiểm chứng dự kiến

| Kiểm tra | Kịch bản | Kỳ vọng |
| :--- | :--- | :--- |
| Không migration | `ls src/backend/src/main/resources/db/migration` trước/sau Dev | Vẫn kết thúc `V12.12.0`; `git status` không có file migration mới; test RLS/UnifiedSchema hiện có vẫn Pass |
| Policy validate + audit | PUT config đổi `near_expiry_days=3`, `stale_transit_days=5`, boolean; PUT `costing_method=FIFO`; PUT `stale_transit_days=0` | 200 trả giá trị mới; `GET /audit?entity_type=CONFIG` có before/after; `FIFO` → 403 `SOD_VIOLATION`; `0` → 400 field `stale_transit_days`; Redis lỗi (test inject) → 503 và không có audit mới |
| RLS/tenant | Tenant A không thấy config/audit/kho của tenant B; gọi không tenant | 0 dòng/401; RLS fail-closed giữ nguyên |
| Branch validate | Port có branch X; POST warehouse `branch_id=X` → 201 `branch_code/name`; `branch_id=Y` lạ → 400 `INV_BRANCH_NOT_FOUND`; port off → POST với branch bất kỳ → 201, branch_name null, `workspace/branches available=false` | Đúng như mô tả; không 5xx |
| Zone/Rack/Bin chain | POST bin với zone kho khác / rack kho khác / rack khác zone / trùng code; PATCH default đổi qua lại; freeze thiếu reason; freeze có reason | 400 các mã mismatch; 409 trùng; default chỉ 1 bin; freeze thiếu reason 400; audit `WAREHOUSE_BIN` có reason; `GET /bins` trả `freeze_reason/frozen_at/zone_code/rack_code` |
| Enforce frozen/bin | Receive/pick/dispatch/receive-transfer với bin frozen → 409 `INV_BIN_FROZEN`; bin kho khác → 400 `INV_BIN_WAREHOUSE_MISMATCH`; `bin_mode=SIMPLE` không bin → 400 `INV_BIN_REQUIRED`; kho `NONE` bin null → OK; `POST /stocktakes` CYCLE với `bin_ids` chứa bin frozen → 409 `INV_BIN_FROZEN` field `bin_ids`; `start()` FULL không tạo dòng cho balance thuộc bin frozen | Đúng; dữ liệu balance không đổi khi lỗi |
| SKU/UoM | POST sku không `base_uom_id`, uoms `[{uom_code:"CAI",conversion_factor:1,is_base:true}]` → 201 `base_uom_id` server UUID; 2 base → 409; factor base 2 → 409; min>max → 400; factor 0 → 400/422 | Đúng; `SkuDto.barcode` trả; `UpdateSkuRequest.barcode` cập nhật + audit before/after |
| Backup/rollback | Trước deploy chạy `npm run sme:backup`; ghi nhận Redis không dump; mô phỏng restore DB không Redis → policy mặc định | Tài liệu/runbook ghi đúng hành vi; không tự xóa Redis/DB trong QA |

## 6. Điều kiện đổi quyết định

- Chủ dự án/PM duyệt P1 chuyển policy sang PostgreSQL + backup Redis → mở item migration riêng (`V12.13.0`/version kế tiếp): bảng `inventory_configs` + RLS/grant + entity `@RegisterEntity` + backfill từ Redis; cập nhật ADR/DES-DB.
- Audit tăng lớn (> vài trăm nghìn dòng/tenant) → P1 thêm index audit theo thời gian qua migration riêng.
- `OrganizationDirectoryPort`/`EmployeeDirectoryPort` đổi contract hoặc bị gỡ → enrich trả null, không vỡ nghiệp vụ; endpoint branches `available=false`.

## 7. Lịch sử phiên bản

| Phiên bản | Ngày | Owner | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-18 | `sdlc-architect` | Lập ADR: policy Redis + audit PostgreSQL + validate/typed near_expiry; không migration V12.13.0; validate master data/bin frozen/default/branch/UoM server-side; enrich tên qua SDK port optional | Draft — Proposed |
| 0.2 | 2026-12-18 | `sdlc-architect` | Đối soát 24 AC (lượt 3): bổ sung enforce bin khóa cho kiểm kê (`POST /stocktakes` `bin_ids` frozen → 409 `INV_BIN_FROZEN`; `start()` bỏ balance bin frozen) theo AC-05; thêm test tương ứng; không đổi quyết định không migration/Redis | Draft — Proposed |
