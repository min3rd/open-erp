# [DES-ARCH-S13-002] Kiến Trúc Rework 4 — Module `inventory` Trong Modular Monolith SME

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | DES-ARCH-S13-002 / Thiết kế kiến trúc (Bước 06) / Sprint 13 — Rework 4 (2026-12-18) |
| Trạng thái / phiên bản / cập nhật | **Draft — In Review** (`Self-reviewed`; chờ PM gate DES `TASK-767`; khách hàng/reviewer độc lập Pending) / **0.2** / 2026-12-18 |
| Owner / reviewer | Solution Architect (`sdlc-architect`) / Self-reviewed; PM gate [TASK-767](../../07_items/TASK-767_pm_des_gate_and_dev_handoff.md) 0.1 Pending |
| Đầu vào | [SOL-S13-002](../../05_solutions/06_SOL-S13-002_inventory_rework4_solution.md) 0.2 · [ADR-S13-005](../../05_solutions/07_ADR-S13-005_permission_matrix_landing_and_read_access.md) 0.2 · [ADR-S13-006](../../05_solutions/08_ADR-S13-006_transfer_read_contract_idempotency_and_audit.md) 0.2 · [ADR-S13-007](../../05_solutions/09_ADR-S13-007_policy_store_and_no_schema_migration.md) 0.2 · [ADR-S22-001](../../../sprint_22_modular_monolith/05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md) 1.0 · [ADR-S22-002](../../../sprint_22_modular_monolith/05_solutions/03_ADR-S22-002_module_structure_and_inprocess_boundaries.md) · [ADR-S22-003](../../../sprint_22_modular_monolith/05_solutions/04_ADR-S22-003_unified_schema_rls_and_legacy_migration.md) · [ADR-S22-004](../../../sprint_22_modular_monolith/05_solutions/05_ADR-S22-004_single_web_app_and_module_ui.md) · [ADR-S22-005](../../../sprint_22_modular_monolith/05_solutions/06_ADR-S22-005_module_registry_toggle_and_permissions.md) · [SYSTEM_BLUEPRINT](../../../../system/architecture/SYSTEM_BLUEPRINT.md) 2.0 · [DEV-GUIDE-INV-001](../../../../08_developer_guides/inventory_developer_guide.md) 0.2 · [CONF-S13-004](../../04_confirmation/04_CONF-S13-004_inventory_rework4_scope_and_ac.md) 0.1 · code hiện tại `plugins/inventory/**`, `scripts/build-web-sme.mjs`, `scripts/sync-inventory-i18n.mjs`, `src/backend/src/main/resources/db/migration/**` |
| Đọc trước / đọc tiếp | SOL-S13-002 0.2, ADR-S13-005..007 0.2, [DES-DB-S13-003](../db/03_DES-DB-S13-003_inventory_rework4_db_delta.md) 0.2, [DES-API-S13-003](../api/03_DES-API-S13-003_inventory_rework4_api_delta.md) 0.3, DES-UI-S13-002 0.2 (lượt 3: đồng bộ AC/ID sau đối soát) |

---

## 1. Phạm vi & bất biến kiến trúc

Thiết kế Rework 4 **không đổi kiến trúc** Modular Monolith SME (ADR-S22-001 1.0): một backend Quarkus fast-jar chứa Core + 10 module in-process (`inventory` là thư mục legacy `plugins/inventory`, package `com.vn9melody.openerp.plugins.inventory`), một web dist same-origin với module UI tĩnh `/modules/inventory/main.js`, một PostgreSQL schema `public` + `tenant_id` + RLS fail-closed, một Redis, 4 container (postgres, redis, backend, web; `docker-compose.extras.yml` không bật).

| Bất biến | Cách giữ trong Rework 4 |
| :--- | :--- |
| Không plugin runtime/gRPC/Kafka/plugin container | Không thêm dependency/pom; giữ outbox in-process `ModuleEventPublisher` → `module_outbox_events` (`InventoryOutboxPublisher.java` đã chuyển từ Sprint 22); không tạo `@GrpcService`, không `KafkaTemplate`, không `/api/v1/internal/*` |
| Một Flyway, không DDL runtime | **Không tạo migration** (DES-DB §1); mọi thao tác dữ liệu qua JPA/Panache typed entity; không `executeUpdate` DDL |
| Entity Registry | Giữ 25 entity `@RegisterEntity(moduleKey="inventory", schema="public", table=..., repositorySignature=...)`; không thêm entity; `ModuleBoundaryArchitectureTest` `EXPECTED_ENTITY_COUNT["inventory"]=25` giữ nguyên |
| RLS fail-closed | Không đổi bảng; mọi truy vấn qua `InventoryTx.run(tenantId, ...)` (JTA + GUC tenant transaction-local, `pu-inventory`), role runtime `openerp_app`; tenant không nhận từ client |
| API 4 khuôn mẫu | Resource dùng `ApiResponse.success/successPaged/successList`; error qua `ApiException`/`InventorySupport`; module tắt → Core trả 403 `MODULE_DISABLED_FOR_TENANT` trước resource |
| Không sửa Core/shared | Không sửa `src/backend/src/main/java/com/vn9melody/openerp/core/**`, `src/frontend/shared/**`, `ModuleRegistry.java`; chỉ dùng SDK port `plugin.sdk.port.*` sẵn có và `@shared/*` components sẵn có |
| UI @shared-only, i18n, Zero-Emoji, stable ID | Web chỉ import `@shared` (component/directive/ApiService); 4 file i18n parity; ID `inventory-<screen>-<element>[-<key>]`, giữ canonical cũ; route/drawer-driven state; không `.spec.ts` |
| Test thật | JUnit 5 + RestAssured trên PostgreSQL + Redis thật (không H2/mock DB); QA Dual-Mode Desktop `1440×1000` + Mobile `390×844`, một `TR-S13-001` canonical |

## 2. Module boundary & tích hợp liên module

| Thành phần | Đường dẫn / contract | Rework 4 |
| :--- | :--- | :--- |
| Java package | `plugins/inventory/src/main/java/com/vn9melody/openerp/plugins/inventory/{api,dto,entity,repository,resource,service,tenancy}` | Thêm service/resource/DTO mới trong cùng package; không đổi tên package/module key `inventory` |
| POM | `plugins/inventory/pom.xml` (`plugin-inventory`, lib in-process) | Không đổi dependency; không thêm thư viện |
| Persistence | `@PersistenceUnit("pu-inventory")`, `InventoryTx`, `InventoryPostingService` là writer duy nhất của `stock_balances`/`stock_ledger_entries` | Mọi mutation tồn kho mới (cập nhật serial, bin default, audit, trạng thái phiếu) đi qua `InventoryTx`/`InventoryPostingService`; không viết SQL/JPQL ngoài repository |
| Liên module in-process | `com.vn9melody.openerp.plugin.sdk.port.OrganizationDirectoryPort` (org-structure) và `EmployeeDirectoryPort` (employee) — SDK port, đã dùng bởi `attendance`/`document-template`; tiêu thụ qua `Instance<Port>` | Chỉ đọc danh mục chi nhánh (picker/branch_name) và tên người dùng (audit/period); optional + fallback; không import entity/repository/service module khác |
| Core | `TenantContext` (userId, permissions, branchIds), `@RequirePermission`, `ModuleEventPublisher` | Không gọi REST/gRPC Core; không sửa Core |
| Events | `InventoryOutboxPublisher` → `ModuleEventPublisher.publish(...)` → `module_outbox_events` (unique `tenant_id,event_id`, dedupe theo idempotencyKey) | Không thêm loại event cho P0 (các event `inventory.voucher.posted`, `inventory.transfer.in_transit`, `inventory.period.closed`, `inventory.low_stock`, `inventory.lot_near_expiry`, `inventory.voucher.reversed` đã phát ở các luồng hiện có); audit là bảng riêng, không phát event mới |
| Legacy | `plugins/inventory/plugin.json`, `plugins/inventory/migrations/**`, `src/backend/src/main/resources/META-INF/resources/i18n/**` | `plugin.json`/legacy migrations không sửa; `META-INF/resources/i18n` là **file nguồn i18n backend** cho `InventoryContractTest` (parity) nhưng không được serve runtime — vẫn phải cập nhật key mới ở cả 4 file theo yêu cầu handoff |

**Kiểm chứng ranh giới:** `src/backend/src/test/java/com/vn9melody/openerp/arch/ModuleBoundaryArchitectureTest.java` sẽ bắt lỗi import chéo package module khác/`@GrpcService`/`Kafka*`; test này phải Pass sau Dev. Lưu ý `InventoryContractTest.manifestDeclaresAll25EntitiesAndTwoScreens` kiểm `plugin.json` 25 entity/7 migrations; không sửa file đó.

## 3. Luồng request (end-to-end)

```
Browser (web same-origin, module bundle /modules/inventory/main.js)
  └─ HttpClient/ApiService @shared → /api/v1/inventory/**
        └─ Core filters (theo DEV-GUIDE-INV-001 §3; không sửa trong Rework 4)
             ├─ TenantGucFilter: mở JTA tx + GUC/role tenant (app.current_tenant_id)
             ├─ ModuleAccessFilter: tenant_modules.module_key='inventory' ACTIVE
             │     nếu tắt/thiếu → 403 { code: MODULE_DISABLED_FOR_TENANT, params: { module: "inventory" } }
             ├─ TenantContext: userId, permissions, branchIds từ token/DB
             └─ PermissionEnforcementFilter: kiểm @RequirePermission (UPPER_SNAKE permission string)
        └─ Resource (@Path /api/v1/inventory/..., @RequirePermission("inventory:<domain>:<action>"))
             ├─ guard.tenantId()/guard.actorId() (401 INV_UNAUTHENTICATED nếu thiếu context)
             ├─ guard.requireWarehouse(tenantId, warehouseId) khi endpoint có kho:
             │     404 INV_WAREHOUSE_NOT_FOUND nếu không tồn tại/khác tenant
             │     403 INV_WAREHOUSE_FORBIDDEN nếu branchIds không rỗng và branch kho ngoài scope
             ├─ service.method(...) bọc trong InventoryTx.run(tenantId, () -> ...)
             │     ├─ tenant-scoped Panache repository queries (RLS fail-closed)
             │     ├─ validation → InventorySupport.validation/conflict/notFound/
             │     │                unprocessable/sod → ApiException (4 khuôn mẫu qua mapper)
             │     ├─ InventoryPostingService.post(...) nếu ghi tồn (khóa balance, ledger, AVCO, lineage, outbox)
             │     ├─ InventoryAuditTrail.record(...) khi có audit (bảng inventory_audit_logs)
             │     └─ outbox.publish(...) nếu sự kiện (giữ như hiện có)
             └─ enricher (InventoryDtoEnricher) enrich code/name/branch/actor trong cùng tx
        └─ ApiResponse.success / successPaged / successList → JSON { success, code, message, params, data }
```

- **Controller mỏng:** Resource chỉ bind tham số, gọi guard/service, bọc `ApiResponse`. Không chứa business logic/SQL.
- **Transaction:** `InventoryTx.run(tenantId, supplier)` mở tx mới cho mỗi request (JTA); `TenantContextBridge.withTenant` đặt GUC; rollback khi `ApiException` → không còn audit/ledger/outbox dở dang.
- **`InventoryPermissionGuard`:** `tenantId()`, `actorId()`, `hasPermission(String)`, `canViewCost()`, `requireWarehouse(...)`, `requireWarehouseScope(...)`. Bổ sung helper `warehouseScopeIds(UUID tenantId)` (đọc `WarehouseRepository.find("tenantId", tenantId)` lọc theo `branchIds` cùng ngữ nghĩa guard) cho overview/count/scan; không đổi hành vi guard cũ.
- **Không có thay đổi filter/Core:** module tắt, thiếu permission, sai tenant do Core/RLS chặn như hiện hành; module không tự kiểm `tenant_modules` (Core đã làm) — chỉ ghi nhận khi test 403 `MODULE_DISABLED_FOR_TENANT`.

## 4. Tenant, scope kho & permission

- **Tenant:** mọi query/mutation dùng `tenantId = guard.tenantId()` (từ `TenantContext`) — không endpoint nào nhận `tenant_id` client; RLS `op_current_tenant()` là lớp chặn cuối; `TenantGucTransaction` bảo đảm fail-closed khi thiếu GUC.
- **Kho scope:** endpoint có `warehouse_id` gọi `guard.requireWarehouse` (404 kho khác tenant/không tồn tại; 403 kho ngoài `branchIds`); endpoint không có `warehouse_id` (overview, scan, list) tính trên `warehouseScopeIds(tenantId)`:
  - `branchIds` rỗng/null → tất cả kho của tenant (fail-open hiện hành — ghi rõ trong tài liệu, không hứa fail-closed; đầy đủ là P1/Core `warehouse_ids`).
  - `branchIds` không rỗng → kho có `branchId == null` hoặc `branchIds.contains(branchId)` (đúng ngữ nghĩa `InventoryPermissionGuard.requireWarehouse`).
- **Phạm vi dữ liệu không theo kho:** SKU, lô, serial, kỳ, audit là tenant-scoped (không lọc branch). Overview `master_data` chỉ đếm `warehouses*`/`bins*` theo scope, `skus/lots*` toàn tenant.
- **Permission:** `@RequirePermission` là lớp chặn cuối; `guard.hasPermission` dùng cho gating từng khối overview và `canViewCost` (ẩn cost). Ma trận 15 quyền hiệu lực + bảng endpoint → permission tại `ADR-S13-005` và `DES-API-S13-003` §3. `inventory:stock:write` không dùng ở bất kỳ Resource/service/UI nào.
- **F-02:** `config`/`period-locks`/`reservations` giữ permission `manage` (không thêm permission/không sửa `ModuleRegistry`).
- **`branchIds`/SDK ports:** `OrganizationDirectoryPort`/`EmployeeDirectoryPort` được inject qua `Instance<...>` trong `InventoryDtoEnricher`/`InventoryWorkspaceService`/`ReportService`; mọi lỗi/không có port bị bắt, trả `null`/`available=false`; không log PII.
- **Audit/PII:** `audit_logs.before_data/after_data` chỉ chứa field nghiệp vụ; không ghi token/mật khẩu; `reason` do người dùng nhập được lưu text nhưng không log ra console; `actor_id` UUID kỹ thuật, `actor` tên hiển thị hoặc null.

## 5. Landing/overview & scan (thiết kế service)

- **Resource mới `InventoryWorkspaceResource`** (`@Path("/api/v1/inventory/workspace")` + scan tách `InventoryScanResource` hoặc gộp method `/api/v1/inventory/scan`):
  - `GET /workspace/overview?warehouse_id=` → `@RequirePermission("inventory:stock:read")` → `InventoryWorkspaceService.overview(tenantId, userId, warehouseId)`.
  - `GET /workspace/branches` → `@RequirePermission("inventory:warehouse:read")` → `InventoryWorkspaceService.branches()`.
  - `GET /scan?q=&warehouse_id=` → `@RequirePermission("inventory:stock:read")` → `InventoryWorkspaceService.scan(...)`.
- **Service tính trong một `InventoryTx.run`:**
  - Xác định `scopeIds` (tất cả hoặc 1 kho sau `guard.requireWarehouse`); nếu `warehouse_id` truyền → kiểm scope rồi `scopeIds = {warehouseId}`.
  - Đọc `permissions` = `TenantContext.permissions() ∩ EFFECTIVE_PERMISSIONS (15)`; sắp xếp ổn định theo thứ tự danh sách.
  - Chỉ tính khối khi permission cần có (ADR-S13-005 D4); khối khác để `null`. Count bằng `PanacheRepository.count("tenantId = ?1 and ...", ...)` (HQL trên entity, không string table/column ngoài entity); với `IN (ids)` rỗng → count 0 không query. Không dùng `Map<String,Object>` làm response: dùng record lồng trong `InventoryResponseDtos`.
  - `recent_audit` (nếu `audit:read`): 5 dòng `InventoryAuditLog` mới nhất tenant (`order by createdAt desc, id desc`), enrich actor qua `EmployeeDirectoryPort` (batch ≤5).
  - `policy` (nếu `config:manage`): gọi `ReportService.getConfig(tenantId)` (đọc Redis, fallback mặc định) + `configured` = có key Redis (đọc `getConfig` có thể bổ sung cờ `configured` từ lần đọc key).
- **Scan:** chuẩn hóa `q = trim`; bắt buộc non-blank ≤ 128 ký tự (400 field `q`); tra theo thứ tự ưu tiên:
  1. `Sku.skuCode` (case-insensitive) → `match_type=SKU_CODE`;
  2. `Sku.barcode` → `BARCODE`; `SkuUom.barcode` → `BARCODE`;
  3. `Lot.lotNo` → `LOT_NO`;
  4. `Serial.serialNo` → `SERIAL_NO`;
  5. `WarehouseBin.code` (trong scope) → `BIN_CODE`.
  Mỗi match trả id/code tương ứng; tối đa 20 item; không khớp → `items: []`; dùng repository typed (`SkuRepository`, `SkuUomRepository`, `LotRepository`, `SerialRepository`, `WarehouseBinRepository`) kết hợp `case-insensitive` bằng `upper(...)` hoặc so trong Java sau khi lọc `tenantId` (dữ liệu SME); không query bảng khác module.
- **Không cache:** tính theo request, tránh lệch dữ liệu; 12 `count` tối đa trong 1 request đọc là chấp nhận được cho SME.

## 6. Outbox/events & tích hợp ngoài

- Giữ nguyên `InventoryOutboxPublisher` / `module_outbox_events` (ADR-S22-002); Rework 4 **không thêm** event mới. `TRANSIT_STALE` (hằng đã có) chưa có producer/scheduler → P1 (AC-21), không bật trong P0.
- Không dùng `in-app-notification`, `workflow`, `document-template`, `form` trong P0; không viết engine thay thế; các AC P1 chỉ ghi dependency/fallback (SOL §4.4).
- Redis: policy config `inventory:config:<tenantId>` (đọc/ghi qua `RedisDataSource` trong `ReportService`); `InventoryLockService` giữ nguyên cho lock nhanh fail-closed (timeout → 503 `INV_LOCK_UNAVAILABLE`). Không thêm key Redis mới ngoài config.
- Không service nặng: không Kafka/Mongo/MinIO/PgBouncer/ClamAV/Vault/registry/read-replica; không sửa `docker-compose.yml`.

## 7. Dependency Core/shared/catalog/IAM & fallback (`[Đề xuất tách item]`)

| Phụ thuộc | Loại | Ảnh hưởng P0 | Xử lý trong Rework 4 | Đề xuất tách item |
| :--- | :--- | :---: | :--- | :--- |
| `OrganizationDirectoryPort` (org-structure) | SDK port in-process sẵn có | Không chặn | Picker chi nhánh + branch_name; fallback `available:false`/null | Không |
| `EmployeeDirectoryPort` (employee) | SDK port in-process sẵn có | Không chặn | Tên actor/checker/approver; fallback null + i18n | Không |
| `CatalogQueryPort`/catalog UoM/category/partner (`TASK-683`) | Module catalog | Không chặn | UoM plugin-owned (`sku_uoms`), category null + fallback i18n; không gọi REST view | Có, owner PM/Core-catalog, P1 |
| IAM user-directory picker (`TASK-685`) | Core/IAM | Không chặn | Fallback ô nhập `checker_user_id` validate UUID + thông báo chưa có danh sách; tên enrich qua employee port | Có, owner Core/IAM, P1 |
| `warehouse_ids` scope projection đầy đủ | Core/IAM | Không chặn (dùng `branchIds`) | Lọc scope theo `branchIds` + guard; fail-open khi rỗng ghi rõ | Có, owner Core, P1 |
| Shared UI: `TASK-671` pagination `totalId/showTotal`, `BUG-384`; `TASK-684` `SharpButton.ariaLabel`, `BUG-385`; `TASK-672/673/686/687` submenu Core; `BUG-688` Back/Forward drawer; `BUG-377` C1 touch/font Core (Deferred); `REFACTOR-13`; `TASK-674/675` | Core/shared UI | Không chặn P0 plugin | Dùng component `@shared` hiện có: `app-pagination`, `app-sharp-button/input/select/textarea/toggle`, `app-drawer`, `app-tab-strip`, `app-context-menu`, `app-table`/data-view, `app-date-field`, `app-badge`, `app-icon`, `app-skeleton`, `app-filter-strip`, `app-table-columns`; menu nhóm/landing trong plugin; `BUG-688` xử lý trong plugin nếu router/URL phía plugin (effect sync `drawer` từ query; mất `drawer=` → đóng); nếu Core router gây → ghi rõ; `BUG-377`/C1 ngoài scope — control plugin-owned giữ touch `>=40px`, QA ghi rõ nếu còn | Có, giữ item cũ owner Core/shared |
| `workflow`, `in-app-notification`, `document-template`, `form` | Module khác | P1 | Không gọi; ghi dependency + fallback | Có cho P1 |
| Policy Redis → DB/backup | Hạ tầng/P1 | Không chặn P0 | Redis + audit PostgreSQL; rủi ro backup ghi rõ | Có, P1 |

## 8. File map Backend (Dev `TASK-768` — chỉ trong `plugins/inventory/src/**`)

| File (đường dẫn tương đối `plugins/inventory/src/main/java/com/vn9melody/openerp/plugins/inventory/`) | Loại | Thay đổi chính |
| :--- | :--- | :--- |
| `api/InventoryErrorCode.java` | Sửa | Thêm 10 mã lỗi mới + 8 mã thành công (DES-API §6); giữ mã cũ |
| `api/InventoryResponseKey.java` | Sửa | Thêm key mới + hằng `Json` tương ứng (1-1 theo `InventoryContractTest`); giữ key cũ |
| `api/InventoryScanMatchType.java` | Mới | Enum `SKU_CODE, BARCODE, LOT_NO, SERIAL_NO, BIN_CODE` (1-1 TS) |
| `dto/InventoryRequestDtos.java` | Sửa | Bổ sung field additive: `TransferLine.binId`, `DispatchLine.binId`, `ReceiveTransferLine.binId`, `UpdateSkuRequest.barcode`, `ConfigUpdateRequest.nearExpiryDays` → `Integer`; thêm record `Replace*` không cần; giữ tên cũ; `CreateStocktakeRequest` giữ nguyên |
| `dto/InventoryResponseDtos.java` | Sửa | Bổ sung field: `WarehouseDto.branchCode`; `BinDto.zoneCode/rackCode/freezeReason/frozenAt`; `SkuDto.barcode/nameEn`; `VoucherLineDto.uomCode/binCode/skuName/qcStatus?`; `StockBalanceDto.binCode`; `XntRowDto.skuName`; `PeriodLockDto.closedAt/unlockReason/closedByName/unlockApproverName`; `StocktakeSessionDto.scopeType`; `AuditLogDto` giữ field (actor đổi ngữ nghĩa tên/null); thêm record `WorkspaceOverviewDto`, `ReceiptQueueDto`, `IssueQueueDto`, `TransferQueueDto`, `StocktakeQueueDto`, `MasterDataChecklistDto`, `PolicySummaryDto`, `ControlSummaryDto`, `WarehouseRefDto`, `BranchOptionDto`, `BranchOptionsDto`, `ScanMatchDto`, `ScanResultDto`, `TransferDiscrepancyDto`; `ConfigDto.nearExpiryDays` → `Integer`. Không dùng `Map<String,Object>` |
| `service/InventoryPermissionGuard.java` | Sửa | Thêm `warehouseScopeIds(UUID)`; giữ `requireWarehouse`/`tenantId`/`actorId`/`hasPermission`/`canViewCost` |
| `service/InventoryDtoEnricher.java` | Sửa | Enrich bin (`zone_code/rack_code`, audit mới nhất cho `freeze_reason/frozen_at`), `branch_code/branch_name` (port optional), actor/checker name (port optional), `uom_code`/`bin_code`/`sku_name` cho line; `periodLockDto` thêm field mới; `stocktakeDto` thêm `scopeType`; `skuDto` barcode/nameEn; `balanceDto` binCode; `xnt` skuName |
| `service/InventoryAuditTrail.java` | Sửa (nhỏ) | Giữ `record(...)`; có thể thêm helper `latestForEntity(tenantId, entityType, entityId)`/`latestForBins(tenantId, binIds)` dùng repository; không đổi chữ ký |
| `service/InventoryWorkspaceService.java` | Mới | `overview`, `branches`, `scan`; chỉ đọc; gọi guard/enricher/report config/audit repo |
| `service/MasterDataService.java` | Sửa | Validate branch/zone/rack/bin; `createZone/createRack/createBin` audit; `freezeBin(frozen, reason)` audit; `setDefaultBin`; `listRacks`; `createSku/updateSku/createUom` validate + base UoM server-resolve; `listSkus` q gồm barcode; `listBins` enrich; `setWarehouseStatus` giữ |
| `service/ReceiptService.java` | Sửa | `receive`: partial_action bắt buộc khi thiếu, bin guard, serial apply, audit POST; `qc(tenantId, actorId, ...)`: actor, serial khi pass, audit POST; `create` audit CREATE; `get`/`lines` giữ |
| `service/IssueService.java` | Sửa | `pick`: bin guard + lot qc/expiry validate; `post`: audit POST; `suggestions` giữ; `create` audit CREATE; `lines` giữ |
| `service/TransferService.java` | Sửa | `create`: validate mode/from-to/bin, lưu binId, audit CREATE; `get/lines/discrepancies` mới; `dispatch`: bin guard, serial IN_TRANSIT, audit STATUS_CHANGE; `receive`: bắt buộc lines đủ, validate received/damaged/reason/bin, serial IN_STOCK, audit POST/UPDATE; `resolveDiscrepancy`: validate status/resolution/reason, audit UPDATE |
| `service/StocktakeService.java` | Sửa | `create`: validate scope_type, audit CREATE; `start(tenantId, actorId, id)`: filter bin/category, audit UPDATE? (tối thiểu CREATE/UPDATE/POST); `count`: validate counted_qty ≥ 0; `review(tenantId, actorId, id)`: audit UPDATE; `approve`: giữ threshold/SoD/kỳ, audit POST; `lines` giữ blind |
| `service/ReversalService.java` | Sửa | `reverse`: reason bắt buộc, audit REVERSE; `closePeriod`/`unlockPeriod`: audit PERIOD_CLOSE/PERIOD_UNLOCK; `listPeriods` enrich field mới |
| `service/ReportService.java` | Sửa | `audit` thêm filter actor/from/to; `auditDto` actor tên/null (port optional); `exportXnt` sửa `pageThrough` + 413 + CSV mới + format; `xnt` thêm skuName; `balances` near_expiry dùng config; `putConfig` validate + audit (rollback nếu Redis lỗi); `getConfig` typed `Integer`; `getConfig` có thể trả `configured` nội bộ cho workspace |
| `service/InventoryScanMatch`/`service/InventoryBinValidator` (tùy chọn gộp vào service) | Mới hoặc gộp | Nếu tách helper bin validate dùng chung receipt/issue/transfer; không thêm entity |
| `resource/InventoryWorkspaceResource.java` | Mới | 3 endpoint overview/branches/scan (`/workspace/...`, `/scan`) với `@RequirePermission` |
| `resource/InventoryMasterDataResource.java` | Sửa | Thêm `GET /warehouses/{id}/racks`, `PATCH /bins/{id}/default`; giữ path/method cũ; truyền actor nếu cần audit |
| `resource/InventoryTransferResource.java` | Sửa | Thêm `GET /{id}`, `GET /{id}/lines`, `GET /{id}/discrepancies`; giữ permission cũ |
| `resource/InventoryReceiptResource.java`, `InventoryIssueResource.java`, `InventoryStocktakeResource.java` | Sửa | Truyền `guard.actorId()` cho `qc`/`review`/`start`; giữ path/permission |
| `resource/InventoryStockResource.java` | Sửa | `export` thêm `branch_id`, truyền `format`; các endpoint khác giữ |
| `resource/InventoryGovernanceResource.java` | Giữ/Sửa nhỏ | `audit` thêm query `actor_id`, `from`, `to`; `config` giữ permission; không đổi path |
| `src/main/resources/META-INF/resources/i18n/{vi,en}.json` | Sửa | Thêm key lỗi `inventory.error.<NEW_CODE>` + success message key nếu có (4-file parity với web) |
| `src/test/java/com/vn9melody/openerp/plugins/inventory/InventoryContractTest.java` | Giữ/Sửa nhỏ | Vẫn Pass (25 entity/2 screens/i18n parity/ResponseKey 1-1); thêm test tĩnh quét `@RequirePermission` cấm `stock:write` |
| `src/test/java/.../InventoryRework4ApiTest.java` (mới) + test hiện có | Mới/Sửa | JUnit 5 + RestAssured trên PG/Redis thật (xem §11) |

> Không sửa `plugins/inventory/plugin.json`, `plugins/inventory/migrations/**`, `src/backend/src/main/resources/db/migration/**`, `src/frontend/shared/**`, Core, `docs/**` ngoài write scope. Không đổi tên lớp/endpoint cũ; mọi thứ mới additive.

## 9. File map Web (Dev `TASK-769`; chi tiết màn/ID/i18n do `DES-UI-S13-002` 0.2 chốt)

| File (`plugins/inventory/web/src/app/...`) | Loại | Thay đổi chính |
| :--- | :--- | :--- |
| `inventory-plugin-shell.component.ts` | Sửa | `DEFAULT_ROUTE = '/home'` (hoặc route DES-UI chốt); mở rộng `SCREEN_KEYS`/alias thêm `home`, `policy`, `audit` (nếu DES-UI chọn route); giữ 10 route canonical + alias số ít → số nhiều; route/drawer state 2 chiều |
| `core/inventory-api.service.ts` | Sửa | Thêm method typed cho endpoint mới (`getOverview`, `getBranches`, `scan`, `getTransfer`, `getTransferLines`, `getTransferDiscrepancies`, `getRacks`, `setDefaultBin`, `updateConfig`, `getConfig`, `audit` filter, `exportXnt` blob); thêm interface DTO mới snake_case; xóa tham số `idempotency_key` khỏi body; không native `fetch` |
| `core/inventory-screen-configs.ts` | Sửa | Thêm cấu hình màn `home`/`policy`/`audit`/`reservations` (P1) hoặc entry landing; bổ sung cột/filter/action cho 10 màn hiện có (`actions: []` → action tạo/xem theo permission); giữ ID canonical; bổ sung cột `branch_name`, `barcode`, `bin_code`, `freeze_reason` |
| `core/inventory.enum.ts` | Sửa | (Nếu cần) enum scan match type/trạng thái mới đã có sẵn; giữ 1-1 Java; không đổi tên |
| `core/inventory-display.util.ts` | Giữ | Dùng `formatQty`, `formatDate`; bổ sung helper format ngày-only/ẩn UUID/fallback label nếu DES-UI yêu cầu (không đổi hành vi cũ) |
| `screens/inventory-list-screen.component.ts/.html` | Sửa | Nâng cấp cho mọi màn data-view (sticky, context menu, cột, sort, filter URL, click dòng mở drawer read-only); form tạo/submit/receive/qc/pick/post/transfer/stocktake/policy/period/audit/reverse; bỏ `newUuid()` (`:211,604,997,1021,1054,1068,1117,1219`), bỏ gửi `idempotency_key`; gating permission đúng `stocktake:manage` cho review; disable nút khi in-flight; giữ dữ liệu khi lỗi field |
| `components/inventory-data-view.component.ts/.html` | Sửa (nếu cần) | Giữ sticky header/footer; context menu chuột phải + nút 3 chấm mobile `>=40px`; column order/visibility/size/page; không sửa shared |
| `components/inventory-sku-picker.component.ts/.html` | Sửa | Dùng `pageThrough`/phân trang chuẩn, tìm cả barcode; picker kho/lô/serial/bin/user (user fallback input validate); stable ID |
| `components/inventory-stepper.component.ts/.html`, `inventory-audit-drawer.component.*` | Sửa | `?step=` URL; audit drawer 3 tab thực từ dữ liệu (`before/after/lineage/action`), filter actor/thời gian/entity |
| Component/khối mới (nếu DES-UI chốt) | Mới | Landing/inbox (`inventory-home-*`), policy form, date field wrapper dùng `@shared` `app-date-field`, confirm block trong drawer/route (không Modal), scan input; **không** tạo component trùng shared; `@shared/*` (`app-drawer`, `app-tab-strip`, `app-pagination`, `app-sharp-*`, `app-context-menu`, `app-badge`, `app-icon`, `app-skeleton`, `app-filter-strip`, `app-table-columns`, `app-table-sort`) |
| `styles.css` | Sửa nhỏ | Chỉ class plugin-owned; `[drawer-footer]` không `bg-surface`/`border-t`; touch `>=40px` plugin-owned; safe-area; không override shared toàn cục |
| `i18n/{vi,en}.json` | Sửa | Thêm toàn bộ key mới (nhóm key tại DES-UI/i18n; parity với backend resource 4 file); giữ key cũ; 0 emoji |
| `src/main/resources/META-INF/resources/i18n/{vi,en}.json` (backend) | Sửa | Như file map backend; đồng bộ `node scripts/sync-inventory-i18n.mjs` |
| `core/plugin-permission-checker.ts` | Giữ | Đọc `permissions` từ token; dùng chung; không hardcode role |
| `plugin-main.ts`, `plugin-index.html` | Giữ | Không đổi cơ chế mount/export; build ra `/modules/inventory/main.js` |

**Không tạo** file `.spec.ts`; không cài thư viện UI/thứ 3; không sửa `angular.json` trừ nếu cần thêm asset (không cần — i18n asset đã cấu hình `public/i18n-inventory`).

## 10. Build & delivery

| Việc | Lệnh (đã kiểm tra trong repo) | Kết quả mong đợi |
| :--- | :--- | :--- |
| Build/test backend module | `mvn -f plugins/pom.xml -pl inventory -am -DskipTests package`; `mvn -f plugins/pom.xml -pl inventory test` | Module lib build OK; test JUnit 5 PG/Redis thật Pass (không H2) |
| Test Core/architecture (không sửa Core) | `npm run backend:test` (`mvn -f src/backend/pom.xml test`) hoặc `mvn -f src/backend/pom.xml test` | `ModuleBoundaryArchitectureTest`, `InventoryOutboxPublisherIntegrationTest`, RLS tests Pass |
| Build backend artifact | `npm run backend:build` (`mvn -f src/backend/pom.xml -DskipTests package`) | Fast-jar chứa `plugin-inventory` classifier lib |
| Đồng bộ i18n plugin | `node scripts/sync-inventory-i18n.mjs` | Copy web `vi/en.json` → `src/frontend/web/public/i18n-inventory` |
| Build UI plugin | `npm run inventory:ui:build` (link node_modules + sync + `ng build inventory-plugin`) | `src/frontend/web/dist/modules/inventory/main.js` + `i18n/{vi,en}.json`, `styles.css` |
| Build web dist same-origin | `npm run web:build` (`node scripts/build-web-sme.mjs`) | `src/frontend/web/dist/web/browser/modules/inventory/main.js` (dist đầy đủ); không đổi container |
| Kiểm i18n parity | `npm run i18n:check` (nếu áp dụng cho plugin) + `InventoryContractTest` | 4 file parity, 0 raw key/emoji |
| Chạy stack | Stack 4 container hiện có (`npm run sme:status`); không restart/xóa DB trong bước thiết kế; Dev/PM theo quy trình triển khai hiện hành | `/q/health/ready` 200, web 200, tenant `qa-s22-demo` module ACTIVE |
| Kiểm tài liệu (PM gate) | `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory` | `errors: []` (đã chạy thật ở lượt 3; kết quả ghi `TRACE-S13-001` 0.2 §10 và `TASK-766`) |

- **Không thêm container/dịch vụ**, không đổi `docker-compose*.yml`, `Dockerfile`, K8s manifests (không nằm trong write scope).
- **Feature flag:** không cần; API additive tương thích ngược; UI bản mới thay thế dần màn cũ trong cùng bundle.

## 11. Test strategy & kế hoạch kiểm chứng

### 11.1. Backend JUnit 5 + RestAssured trên PostgreSQL + Redis thật

- **Vị trí:** test module tại `plugins/inventory/src/test/java/com/vn9melody/openerp/plugins/inventory/` (theo `pom.xml` hiện có, surefire/Quarkus test; cấu hình `src/test/resources/application.properties`); test tích hợp Core/architecture tại `src/backend/src/test/java/...` **chỉ đọc/chạy**, không sửa (Dev không thêm file ở đó). Cấu hình DB/Redis test thật theo `DEV-GUIDE-INV-001` §2 (`openerp_test_s13`/Redis thật, không H2/mock). Nếu harness inventory test khởi Quarkus cần test profile, dùng đúng `application.properties` hiện có và biến môi trường có sẵn — không tạo cấu hình H2.
- **Nguyên tắc:** mỗi test tạo tenant riêng (hoặc dùng tenant test cô lập), seed entity qua repository/API trong cùng transaction/GUC; dọn dữ liệu sau test; không dùng mock repository cho luồng chính; các port `OrganizationDirectoryPort`/`EmployeeDirectoryPort` có thể dùng bean thật hoặc test double nhỏ **chỉ** cho kịch bản fallback (ghi rõ), không thay DB.
- **Dependency/shared UI trong test:** `BUG-377` C1 touch/font Core (Deferred) ngoài scope — plugin-owned giữ touch `>=40px`; QA ghi rõ phần Core nếu còn, không Pass khống.
- **Test bắt buộc (ánh xạ AC):**

| Test class / nhóm | Nội dung | AC |
| :--- | :--- | :--- |
| `InventoryPermissionRework4Test` | 15 permission hiệu lực; gọi từng endpoint thiếu quyền → 403 + dữ liệu không đổi; gọi đúng quyền → 2xx; grep/reflection không endpoint nào dùng `stock:write`; `config/period-locks/reservations` đọc đòi manage | 02, 04, 14, 16 |
| `InventoryWorkspaceOverviewTest` | Overview cho từng tập permission (V1..V4-like) → khối null/không key; số đếm khớp list endpoint; scope `branchIds`; `warehouse_id` ngoài scope 403; tenant khác 0 rò rỉ; module tắt → 403 `MODULE_DISABLED_FOR_TENANT` (nếu test được qua filter Core) | 01, 24 |
| `InventoryScanAndBranchesTest` | Scan sku_code/barcode/sku_uom.barcode/lot_no/serial_no/bin_code/không khớp/q rỗng; branches `available=true` với port thật, `available=false` khi port lỗi/không có | 01, 17 |
| `InventoryMasterDataRework4Test` | Tạo/sửa/status kho (branch validate khi port có, fallback khi không), zone/rack/bin chain mismatch, trùng code, freeze thiếu reason 400 + audit reason, default bin chỉ 1, `GET /bins` enrich codes/freeze; SKU create không base_uom_id, base conflict, factor, min/max, barcode update + audit; UoM add | 05, 06 |
| `InventoryReceiptRework4Test` | Tạo/submit/receive: thiếu partial_action 400; BACKORDER sinh `-BO DRAFT`; COMPLETE_SHORT; require_qc + lô → IN_QC; lot FAIL/không khả dụng; `INV_QC_SUM_MISMATCH`; serial apply; bin validate/frozen/required; audit POST | 07, 08, 09 |
| `InventoryIssueRework4Test` | pick FEFO/FIFO/serial; bin frozen/required; lot BLOCKED/expired; serial trạng thái/kho; insufficient 422 params; post READY→POSTED; SoD DISPOSAL_OUT/OPENING_BALANCE; audit POST | 07, 10 |
| `InventoryTransferRework4Test` | render read contract (id/lines/discrepancies); receive thiếu dòng/thiếu reason/too much damaged; discrepancy OPEN; resolve SoD/status/resolution/reason; in_transit; bin/serial; cùng kho 409; mode lạ 400 | 07, 11 |
| `InventoryStocktakeRework4Test` | scope_type CYCLE + bin_ids/category_ids lọc; `POST /stocktakes` CYCLE với `bin_ids` chứa bin frozen → 409 `INV_BIN_FROZEN` field `bin_ids`; `start()` không tạo dòng cho balance thuộc bin frozen (FULL/CYCLE); start tạo lines đúng; blind COUNTING không trả system/variance; count chỉ dòng gửi + >=0; review; approve threshold_check/soD/kỳ; phiếu gain/loss; audit; `stocktake:manage` vs `voucher:approve` | 05, 12 |
| `InventoryReversalPeriodRework4Test` | reverse thiếu reason 400, kỳ khóa, âm lịch sử, SoD, thành công + audit; period close trùng tháng, unlock reason/checker/soD, DTO field mới, audit | 13, 14 |
| `InventoryConfigExportRework4Test` | config validate/near_expiry_days integer/costing SoD/audit before-after/Redis lỗi rollback audit; balances near_expiry theo config; export 200 dòng/20001 dòng 413/format xlsx 400/branch_id/CSV cột+BOM; xnt sku_name | 16, 19 |
| `InventoryAuditReadRework4Test` | filter actor/from/to/entity; actor tên hoặc null không UUID; 404 `INV_AUDIT_NOT_FOUND`; audit bất biến (trigger); tenant cô lập | 17, 22(P1 nền) |
| `InventoryContractTest` (hiện có) | ResponseKey/Json 1-1; i18n parity/emoji; manifest 25 entity/2 screens; bổ sung: 4 file i18n có key lỗi mới; không endpoint dùng `stock:write` | 24 |

### 11.2. QA Dual-Mode (`TASK-770`)

- Một `TR-S13-001` canonical bản mới (dự kiến 5.0, giữ lịch sử 4.7), ảnh luồng end-to-end nhúng TR; Desktop `1440×1000` + Mobile `390×844`; tenant `qa-s22-demo` (`28482da4-16b0-4c2f-8f3f-f0f2cc9a8c78`), không reset DB; seed role/user theo ma trận ADR-S13-005 D3 (seed kiểm thử, không sửa Core/production).
- Kịch bản chính: 12 hành trình `CJ-R4-01..12` rút gọn theo 20 AC P0; kiểm bằng `#id` canonical + ID mới; 0 `console.error`, 0 UUID/ISO thô, 0 raw key/emoji, touch plugin-owned `>=40px`, `overflow=0`; context menu chuột phải + 3 chấm mobile; F5/Back/Forward giữ filter/drawer/tab/step/strategy. `BUG-377`/C1 Core/shared ghi rõ ngoài scope nếu còn (không Pass khống).
- Không yêu cầu Pass P1 (`AC-15/21/22/23`); P1 ghi `Not Run`/khung nếu chưa làm.

## 12. Rollout, rollback & rủi ro

- **Rollout:** PM gate `TASK-767` → Dev backend `TASK-768` → Dev web `TASK-769` → build theo §10 → QA `TASK-770` → PM `TASK-771`/`REV-S13-005`. Không restart/xóa DB/container trong bước thiết kế; khi triển khai QA, PM/QA điều phối thay artifact (không đổi compose).
- **Rollback:** không DDL ⇒ deploy lại artifact trước; audit/serial/voucher dữ liệu mới tương thích schema hiện tại; policy Redis ghi đè theo thao tác (không trong `pg_dump` — rủi ro ghi rõ runbook). Backup trước deploy: `npm run sme:backup`.
- **Rủi ro chính & giảm thiểu:** dữ liệu QA thiếu bin default/branch → seed + test hồi quy; SDK port lỗi → try/catch fallback; export 20k chậm → giới hạn rõ 413; xung đột `Bug-688` router Core → xử lý phía plugin nếu được, ghi rõ nếu Core; thiếu user-directory → ô nhập validate + fallback tên; policy mất khi restore → audit/runbook + P1; test harness module Quarkus cần cấu hình PG/Redis thật sẵn có (không tạo H2).

## 13. Lịch sử phiên bản

| Phiên bản | Ngày | Owner | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-18 | `sdlc-architect` | Lập DES-ARCH Rework 4: bất biến monolith, ranh giới module, luồng request, tenant/scope/permission, overview/scan, outbox, dependency/fallback, file map backend/web, build & test PG/Redis thật, rollout/rollback | Draft — In Review (chờ `TASK-767`) |
| 0.2 | 2026-12-18 | `sdlc-architect` | Đối soát 24 AC (lượt 3): bổ sung `BUG-377` (C1 Core/shared, fallback touch plugin-owned ≥40px) vào dependency/QA; bổ sung test bin khóa kiểm kê cho `InventoryStocktakeRework4Test`; đồng bộ tham chiếu DES-UI 0.2/check-docs; không đổi quyết định kiến trúc | Draft — In Review (chờ `TASK-767`) |
