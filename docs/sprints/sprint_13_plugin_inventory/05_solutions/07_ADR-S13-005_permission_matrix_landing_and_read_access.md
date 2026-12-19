# [ADR-S13-005] Ma Trận Quyền 4 Vai, Xử Lý F-01/F-02 & Endpoint Landing Theo Permission

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | ADR-S13-005 / Architecture Decision Record (Bước 05) / Sprint 13 — Rework 4 (2026-12-18) |
| Trạng thái / phiên bản / cập nhật | **Draft — Proposed** (`Self-reviewed`; chờ PM gate DES `TASK-767`; khách hàng/reviewer độc lập Pending) / **0.2** / 2026-12-18 |
| Owner / reviewer | Solution Architect (`sdlc-architect`) / Self-reviewed; PM gate `TASK-767` Pending |
| Quyết định liên quan | [SOL-S13-002](./06_SOL-S13-002_inventory_rework4_solution.md) 0.2 · [ADR-S13-006](./08_ADR-S13-006_transfer_read_contract_idempotency_and_audit.md) 0.2 · [CONF-S13-004](../04_confirmation/04_CONF-S13-004_inventory_rework4_scope_and_ac.md) 0.1 §1.4, AC-01/02/03/04/14/16 |
| Đầu vào | [agent_architect.md](../../../../.agents/rules/agent_architect.md) · [api_standards.md](../../../../.agents/rules/api_standards.md) Mục 5 · [ADR-S22-001](../../sprint_22_modular_monolith/05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md) 1.0 · [ADR-S22-005](../../sprint_22_modular_monolith/05_solutions/06_ADR-S22-005_module_registry_toggle_and_permissions.md) · [HANDOFF-S13-REWORK4-ARCH](../07_items/00_HANDOFF-S13-REWORK4-ARCH.md) 0.1 §5.6 |
| Đọc trước / đọc tiếp | SOL-S13-002 0.2, DES-ARCH-S13-002 0.2, DES-API-S13-003 0.3, DES-UI-S13-002 0.2 (lượt 3: đồng bộ AC/ID sau đối soát) |

---

## 1. Bối cảnh (đã kiểm chứng)

1. Module `inventory` khai báo 16 permission trong `placeholders` của `ModuleRegistry` (`src/backend/src/main/java/com/vn9melody/openerp/core/module/ModuleRegistry.java:310-329`) và `plugins/inventory/plugin.json:75-91`. Mọi permission thực tế dùng bởi `@RequirePermission` nằm dưới `/api/v1/inventory/**` (đã quét toàn bộ `resource/*.java`).
2. **F-01:** `inventory:stock:write` được khai báo (`plugin.json:85`, `ModuleRegistry.java:319`) nhưng **không** có bất kỳ `@RequirePermission("inventory:stock:write")`, guard hay kiểm tra UI nào. Các thao tác ghi sổ đang dùng permission hẹp hơn: `voucher:post` (receive/qc/pick/post/dispatch/receive transfer), `voucher:approve` (reverse/resolve/approve stocktake), `stocktake:manage` (tạo/start/count/review kiểm kê), `warehouse:manage`, `sku:manage`, `config:manage`, `period:manage`, `reservation:manage`.
3. **F-02:** ba endpoint đọc hiện đòi quyền `manage`:
   - `GET /api/v1/inventory/config` → `inventory:config:manage` (`InventoryGovernanceResource.java:110`);
   - `GET /api/v1/inventory/period-locks` → `inventory:period:manage` (`InventoryGovernanceResource.java:52`);
   - `GET /api/v1/inventory/reservations` (+ `/{id}`) → `inventory:reservation:manage` (`InventoryReservationResource.java:37,51`).
4. `TenantContext` (SDK) cung cấp `permissions()` và `branchIds()` (`plugins/sdk/src/main/java/com/vn9melody/openerp/plugin/sdk/runtime/TenantContext.java:42-48`); `InventoryPermissionGuard.requireWarehouse` (`service/InventoryPermissionGuard.java:61-73`) chỉ chặn kho ngoài `branchIds` khi `branchIds` không rỗng và `warehouse.branchId != null` (fail-open hiện hành khi thiếu scope — ghi nhận tại `Q-R4-10`).
5. UI hiện chưa có landing/overview; `DEFAULT_ROUTE='/stock'` (`inventory-plugin-shell.component.ts:14`). Ma trận 4 vai đề xuất tại `CONF-S13-004` §1.4; `Q-R4-01/25` (ánh xạ role) đang Pending nhưng không chặn thiết kế (PM chốt: landing theo **tập permission**, không hardcode tên role).

## 2. Quyết định

### D1 — `inventory:stock:write` (F-01): giữ khai báo legacy, **không enforce**, loại khỏi ma trận hiệu lực

- Không thêm `@RequirePermission("inventory:stock:write")` vào bất kỳ endpoint nào; không kiểm permission này ở UI/guard; không gán trong seed role QA; không dùng làm căn cứ trong AC/TR.
- Giữ nguyên khai báo trong `ModuleRegistry.java` và `plugin.json` (không sửa Core; không phá `ModuleRegistryTest`/manifest legacy). Ghi chú lịch sử: permission **dự phòng/kế thừa**, được loại khỏi ma trận 15 quyền hiệu lực.
- **AC-03 (vai trò Core):** trang Core `/settings/roles` vẫn hiển thị nhóm quyền `inventory:*` từ **16 mã khai báo** trong `ModuleRegistry` (gồm `inventory:stock:write` legacy), không wildcard — Core không đổi trong Rework 4; QA xác nhận vai trò hiển thị đủ nhóm 16 mã khai báo này. Plugin/seed/UI chỉ dùng **15 mã hiệu lực**; gán `inventory:stock:write` cho role không tạo thêm quyền thao tác nào (không endpoint/guard/UI nào đọc).

### D2 — Quyền đọc `config`/`period-locks`/`reservations` (F-02): giữ nguyên permission hiện có

- Không thêm permission mới (`config:read`, `period:read`, `reservation:read` sẽ phải khai báo lại trong `ModuleRegistry` của Core và cập nhật seed/ma trận → ngoài phạm vi không sửa Core).
- Giữ `inventory:config:manage`, `inventory:period:manage`, `inventory:reservation:manage` cho cả đọc và ghi của 3 nhóm endpoint.
- Ma trận 4 vai (theo §1.4 `CONF-S13-004`) gán quyền manage tương ứng:
  - `config:manage`: V1, V2.
  - `period:manage`: V1, V2, V3.
  - `reservation:manage`: V3 (và V4 khi được giao — P1).
- Hệ quả ghi rõ: role chỉ có `stock:read`/`voucher:read`/`audit:read` (không manage) không đọc được config/period-locks/reservations (403 `IAM_PERMISSION_DENIED_FUNCTIONAL`/`INV_FORBIDDEN` do Core/guard); V4 P0 **không** cần xem 3 danh sách này (V4 gặp `ERR_PERIOD_CLOSED` khi ghi sổ kỳ đã khóa là đủ). Nếu Chủ dự án muốn V4 xem kỳ, đó là thay đổi ma trận/seed (không đổi code).

### D3 — Ma trận permission hiệu lực (15) ↔ 4 vai

| # | Permission | V1 Quản trị hệ thống | V2 Quản trị kho | V3 QL vận hành kho | V4 Nhân sự vận hành |
| :---: | :--- | :---: | :---: | :---: | :---: |
| 1 | `inventory:warehouse:read` | x | x | x | x |
| 2 | `inventory:warehouse:manage` | | x | | |
| 3 | `inventory:sku:read` | x | x | x | x |
| 4 | `inventory:sku:manage` | | x | | |
| 5 | `inventory:stock:read` | x | x | x | x |
| 6 | `inventory:reservation:manage` | | | x | (khi được giao — P1) |
| 7 | `inventory:voucher:read` | x | x | x | x |
| 8 | `inventory:voucher:manage` | | x (khi lập) | x (khi lập) | (khi được giao — ẩn/disable nếu thiếu) |
| 9 | `inventory:voucher:post` | | | x (có điều kiện thay mặt ghi sổ) | x |
| 10 | `inventory:voucher:approve` | | | x | |
| 11 | `inventory:stocktake:manage` | | x (khi lập kế hoạch) | x | x |
| 12 | `inventory:period:manage` | x | x | x | |
| 13 | `inventory:cost:view` | | | x (theo chính sách) | |
| 14 | `inventory:audit:read` | x | x | x | |
| 15 | `inventory:config:manage` | x | x | | |

> Dấu `x` là mức **yêu cầu tối thiểu theo vai** để QA seed role; agent không tạo role production, không sửa Core. Thực tế role có thể giao chéo (ví dụ V4 được `voucher:manage`); UI/API không bao giờ dựa vào tên role, chỉ dựa permission hiệu lực. `inventory:stock:write` không nằm trong ma trận.

### D4 — Endpoint landing/task inbox: `GET /api/v1/inventory/workspace/overview`

- **Quyền tối thiểu:** `@RequirePermission("inventory:stock:read")` (cả 4 vai đều có trong ma trận; user thiếu hoàn toàn → Core 403, không lộ dữ liệu).
- **Scope:** tenant từ `TenantContext` (+RLS); nếu `warehouse_id` truyền → `guard.requireWarehouse` (404/403 như hiện có); không truyền → tính trên tập kho `warehouseScopeIds(tenantId)` = các kho tenant có `branchId == null` hoặc `branchIds` rỗng hoặc `branchIds.contains(branchId)` (cùng ngữ nghĩa guard hiện hành; fail-open khi `branchIds` rỗng được ghi rõ, không hứa fail-closed).
- **Từng khối dữ liệu chỉ trả khi caller có permission tương ứng; thiếu quyền → khối `null` (bị omit bởi `@JsonInclude(NON_NULL)`), UI ẩn khối; không gọi truy vấn thừa:**
  - `receipts` (`voucher:read`): `ready_to_receive`, `in_qc`, `draft`, `backorder_draft` (voucher `PURCHASE_IN` DRAFT có `parentVoucherId != null`) — từ `inventory_vouchers` loại nhập (PURCHASE_IN, RETURN_IN, OPENING_BALANCE, OTHER_IN, STOCKTAKE_GAIN), lọc `toWarehouseId ∈ scope`.
  - `issues` (`voucher:read`): `draft`, `ready_to_dispatch` — loại xuất (DELIVERY_OUT, INTERNAL_ISSUE, SUPPLIER_RETURN, DISPOSAL_OUT, OTHER_OUT, STOCKTAKE_LOSS), lọc `fromWarehouseId ∈ scope`.
  - `transfers` (`voucher:read`): `ready_to_dispatch` (TRANSFER_OUT READY_TO_DISPATCH, `fromWarehouseId ∈ scope`), `in_transit_incoming` (TRANSFER_OUT IN_TRANSIT, `toWarehouseId ∈ scope`), `open_discrepancies` (`transfer_discrepancies.resolutionStatus = OPEN` thuộc voucher có `toWarehouseId ∈ scope`).
  - `stocktakes` (`voucher:read`): `draft`, `counting`, `reviewing` — theo `warehouseId ∈ scope`.
  - `master_data` (`warehouse:read` **và** `sku:read`): `warehouses` (scope), `warehouses_without_bins` (scope, `binMode != NONE` và đếm bin = 0), `bins` (scope), `frozen_bins` (scope), `skus` (tenant), `inactive_skus` (tenant), `lots` (tenant), `blocked_lots` (tenant, `qcStatus = BLOCKED`).
  - `policy` (`config:manage`): `costing_method`, `allow_negative_default`, `require_qc_default`, `near_expiry_days`, `stale_transit_days`, `configured` (có key Redis) — đọc qua `ReportService.config`.
  - `controls` (`period:manage`): `active_periods` (tenant), `nearest_closed_until` (min `closedUntil` của kỳ ACTIVE, hoặc `null`).
  - `recent_audit` (`audit:read`): tối đa 5 dòng `AuditLogDto` mới nhất (tenant; lọc scope nếu có thể theo `entity_type` WAREHOUSE/WAREHOUSE_BIN trong scope — bản tối thiểu: toàn tenant vì `audit:read` là quyền đọc audit tenant), `actor` là tên hiển thị hoặc `null` (không UUID thô).
  - `permissions`: danh sách 15 mã `inventory:*` hiệu lực của caller (giao `TenantContext.permissions() ∩ 15 mã`), giúp UI dựng quick actions/nhóm menu không cần đoán.
- **Không bịa KPI:** mọi số đếm là `count` thực trên bảng hiện có; không có phần score/SLA/notification trong P0; `generated_at = Instant.now()`.
- **Phản hồi:** khuôn mẫu 1 (Single) `{success:true, code:"INV_WORKSPACE_OVERVIEW_SUCCESS", message, params:{}, data:{...}}`; DTO record `WorkspaceOverviewDto` (không `Map<String,Object>`).

### D5 — Endpoint phụ trợ cho landing/picker (additive)

- `GET /api/v1/inventory/workspace/branches` (`@RequirePermission("inventory:warehouse:read")`): đọc `OrganizationDirectoryPort.listBranches("ACTIVE", page, size)` in-process qua `Instance<OrganizationDirectoryPort>` (SDK port đã dùng bởi attendance/document-template; `plugins/sdk/.../port/OrganizationDirectoryPort.java`), `pageThrough` đủ trang; trả `{available: true|false, items:[{id, code, name}]}`; port không có/lỗi → `{available:false, items:[]}` (không 5xx). Cho phép V2 chọn `branch_id` khi tạo/sửa kho mà không cần quyền Core `organization:branch:read`.
- `GET /api/v1/inventory/scan?q=&warehouse_id=` (`@RequirePermission("inventory:stock:read")`): tra cứu chính xác keyboard-wedge (SKU code, barcode SKU/UoM, lot_no, serial_no, bin code) trả `ScanResultDto` định kiểu (tối đa 20 match), không wildcard; `q` rỗng → 400 validation; không khớp → `items: []` (UI báo i18n, không phải lỗi 4xx).

### D6 — UI gating

- UI kiểm đúng permission API (bảng endpoint → permission trong DES-API §3): ẩn/disable nút + tooltip i18n; không dùng nhãn role; nút thiếu quyền không gọi API; backend vẫn là lớp chặn cuối (test 403 bắt buộc).
- Ghi quyền `stocktake:manage` cho hành động kiểm kê (lines/count/review/start/create) — sửa gating sai hiện tại dùng `voucher:approve` cho `review`; `voucher:approve` chỉ cho `approve` kiểm kê, resolve lệch, đảo phiếu.
- Thao tác thiếu quyền ở landing: thẻ/menu ẩn hoặc disable kèm tooltip `inventory.permission.required` (params `permission`) — không gọi API thừa.

## 3. Hệ quả

**Tích cực:** không sửa Core/`ModuleRegistry`/`ModuleRegistryTest`; không thêm permission phải seed lại toàn bộ; landing gọn, một request, số liệu khớp bảng thật; F-01 không còn gây hiểu nhầm phân quyền; test quyền âm đơn giản (15 mã).

**Tiêu cực / chấp nhận:**
- Không có đọc hẹp cho `config`/`period-locks`/`reservations`: role không manage không đọc được (đã ghi ở D2; V1–V3 đáp ứng P0; V4 không cần).
- Khai báo `stock:write` còn trong Core/`plugin.json` có thể gây thắc mắc; ghi chú rõ trong guide/audit tài liệu; dọn Core về sau là `[Đề xuất tách item]` (không nhận vào Rework 4).
- Overview gọi nhiều `count` (≤ 12) trong một request đọc: chấp nhận cho SME; có thể cache ngắn sau này (không làm P0).

## 4. Phương án bị loại

| Phương án | Lý do loại |
| :--- | :--- |
| Enforce `inventory:stock:write` trên mọi ghi tồn | Phá V4/V3 đang dùng `voucher:post`/`stocktake:manage`; chồng quyền; cần seed lại; AC-02 chỉ yêu cầu gating khớp permission endpoint |
| Sửa `ModuleRegistry` bỏ `stock:write` / thêm 3 permission `*:read` | Sửa Core ngoài write scope; yêu cầu PM tách item và cập nhật tests Core |
| Nới 3 `GET` sang permission `*:read` có sẵn (ví dụ `voucher:read`) | Sai bản chất dữ liệu nhạy cảm (chính sách/kỳ/giữ hàng); làm rộng quyền V4 ngoài yêu cầu |
| Landing bằng N request list `size=1` phía client | N+1 request, dễ lệch scope/quyền, khó kiểm chứng số đếm khớp, không đảm bảo AC-01 |
| Trả `Map<String,Object>` cho overview | Vi phạm `api_standards.md` Mục 4; dùng record định kiểu |
| Hardcode tên role V1..V4 trong UI | Vi phạm PM chốt (permission-driven); `Q-R4-01/25` Pending |

## 5. Kiểm chứng dự kiến

| Kiểm tra | Cách đo | Kỳ vọng |
| :--- | :--- | :--- |
| Ma trận endpoint → permission | Đọc lại `@RequirePermission` toàn bộ `resource/*.java` + bảng DES-API §3 | Khớp 100%; không endpoint nào dùng `stock:write` |
| Negative permission | RestAssured trên PG/Redis thật: user thiếu từng permission gọi endpoint tương ứng | 403 (`IAM_PERMISSION_DENIED_FUNCTIONAL`/`INV_FORBIDDEN`), dữ liệu không đổi |
| Overview theo quyền | User chỉ `voucher:read`+`stock:read` gọi overview; user V1 đủ | Khối thiếu quyền `null` (không có key), số đếm khớp `GET /receipts?status=...&size=1` `total_items` cùng kho |
| Overview scope kho | `branchIds` giới hạn 1 chi nhánh; `warehouse_id` ngoài scope | Số đếm chỉ từ kho trong scope; `warehouse_id` ngoài scope → 403 `INV_WAREHOUSE_FORBIDDEN` |
| F-01 | grep `RequirePermission("inventory:stock:write")` + test 15 quyền | 0 kết quả; role không có `stock:write` vẫn thao tác đủ theo quyền hẹp |
| F-02 | User chỉ `voucher:read` gọi 3 endpoint đọc | 403; V1/V2 `config:manage`, V1–V3 `period:manage`, V3 `reservation:manage` → 200 |
| Branches fallback | Tắt/không có `OrganizationDirectoryPort` (đơn vị test) | `available:false`, `items:[]`, HTTP 200; tạo kho vẫn chạy với `branch_id` null |
| Scan | Quét `sku_code`, `barcode`, `lot_no`, `serial_no`, bin code; chuỗi lạ | Đúng `match_type`/id; chuỗi lạ `items:[]`; `q` rỗng 400 |

## 6. Điều kiện đổi quyết định

- Chủ dự án chốt `Q-R4-01/25` khác ma trận §1.4 → cập nhật seed/ma trận (version mới `CONF-S13-004`/DES), không đổi endpoint/permission.
- Core bổ sung permission đọc hẹp hoặc `warehouse_ids` fail-closed → mở item riêng, cập nhật D2/D4; Rework 4 không tự sửa Core.
- `stock:write` được dọn khỏi `ModuleRegistry` bởi item Core riêng → xóa khỏi tài liệu legacy, không ảnh hưởng hành vi (vốn không dùng).

## 7. Lịch sử phiên bản

| Phiên bản | Ngày | Owner | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-18 | `sdlc-architect` | Lập ADR: F-01 loại khỏi hiệu lực, F-02 giữ manage, ma trận 15 quyền, endpoint overview/branches/scan theo permission, UI gating | Draft — Proposed |
| 0.2 | 2026-12-18 | `sdlc-architect` | Đối soát AC-03 (lượt 3): ghi rõ Core `/settings/roles` hiển thị 16 mã khai báo (gồm legacy `stock:write`, không wildcard) còn plugin/seed/UI chỉ dùng 15 mã hiệu lực; không đổi quyết định F-01/F-02/ma trận | Draft — Proposed |
