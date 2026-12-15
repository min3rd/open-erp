# [ADR-S13-001] Ranh Giới Tenant & Plugin (`plugins/inventory`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | ADR-S13-001 / Architecture Decision Record (Bước 05) / Sprint 13 |
| Trạng thái / phiên bản / cập nhật | Draft — In Review (`Self-reviewed`; chờ PM/khách hàng) / 0.1 / 2026-12-15 |
| Owner / reviewer | Solution Architect (`sdlc-architect`) / Self-reviewed (gate độc lập `Pending`) |
| Đầu vào | [SOL-S13-001](./01_SOL-S13-001_inventory_solution.md) 0.1 · [CONF-S13-001](../04_confirmation/01_CONF-S13-001_sprint_13_scope_and_ac.md) 1.0 (`AC-01`, `AC-02`) · `agent_architect.md` §2.1–2.4 · `AGENTS.md` #3/#6/#23/#24 · repo: `plugins/catalog/plugin.json`, `plugins/catalog/migrations/V1.0.0__initial_schema.sql`, `plugins/sdk/.../runtime/TenantContext.java` |
| Đọc trước / đọc tiếp | SOL-S13-001 / [DES-ARCH-S13-001](../06_designs/architecture/01_DES-ARCH-S13-001_inventory_architecture.md), [DES-DB-S13-001](../06_designs/db/01_DES-DB-S13-001_inventory_schema.md) |

---

## 1. Bối cảnh

`plugins/inventory` phải vừa cô lập tuyệt đối dữ liệu tenant (AC-01), vừa đứng độc lập không gọi REST chéo (AC-02), vừa đăng ký mọi entity (AC-02). Core chỉ giữ Auth/Tài khoản/RBAC/Data-scope/Plugin Manager (Core Minimal Invariant). Mọi nghiệp vụ kho nằm trong plugin.

## 2. Quyết Định

### D1.1 — Schema-per-tenant có RLS, không tin client

- Mỗi tenant có schema vật lý `tenant_<id8>_inventory` (`id8` = 8 ký tự hex đầu của `tenant_id`), do Core cấp credential ngắn hạn `TENANT_PLUGIN`.
- Role runtime **`TENANT_PLUGIN`**: `SELECT/INSERT/UPDATE/DELETE` trên bảng inventory thuộc schema; **KHÔNG** `CREATE/ALTER/DROP` (no DDL runtime), **KHÔNG** `BYPASSRLS`, **KHÔNG** SUPERUSER. Pool giới hạn theo `(tenant, plugin)`, `max_pool_size=5`, `statement_timeout_ms=3000`, `max_rows=1000` (theo `catalog/plugin.json`).
- Mọi bảng có `tenant_id UUID NOT NULL` kèm RLS policy:
  - `USING (tenant_id = nullif(current_setting('app.tenant_id', true), '')::uuid)`
  - `WITH CHECK (tenant_id = nullif(current_setting('app.tenant_id', true), '')::uuid)`
  - Khi `app.tenant_id` thiếu/rỗng → `NULL` → policy không khớp → **fail-closed, 0 dòng**, không âm thầm trả dữ liệu.
- `tenant_id` luôn lấy từ `guard.context().tenantId()` (JWT đã xác thực). **Cấm** đọc `tenant_id` từ path/query/body; resource không có tham số `tenantId`. Scope bổ sung: `warehouse_ids` thuộc `TenantContext`/Core scope projection, lọc trước mọi query + mutation + cache key + message key.

### D1.2 — Ranh giới Core vs Plugin

| Trách nhiệm | Chủ sở hữu | Không làm ở phía kia |
| :--- | :--- | :--- |
| JWT, user, role, permission, `warehouse_ids` scope, Entity Registry, plugin lifecycle | Core | Core không đụng bảng stock |
| Master Kho/Bin/SKU/UoM-map/Lot/Serial, voucher, ledger, balance, reservation, audit | inventory plugin | Plugin không định nghĩa user/tenant/role |

Core mount Web component qua `ui_manifest.screens` (`route /apps/inventory`, `tag_name op-inventory-app`, `entry /plugins-runtime/inventory/main.js`, `platforms [desktop, mobile]`). Plugin khai báo `permissions[]`: `inventory:warehouse:read|manage`, `inventory:sku:read|manage`, `inventory:stock:read|write`, `inventory:reservation:manage`, `inventory:voucher:read|manage|approve|post`, `inventory:stocktake:manage`, `inventory:period:manage`, `inventory:cost:view` (= `INVENTORY_VIEW_COST`), `inventory:audit:read`, `inventory:config:manage`.

### D1.3 — Entity Registry (bắt buộc)

Dùng `@RegisterEntity` như `CatalogItem`; `pluginId="inventory"`, `schemaPattern="^tenant_[0-9a-f]{8}_inventory$"`, `repositorySignature` trỏ đúng repository. Mọi entity sau đây phải đăng ký (tên → bảng → repository signature cụ thể tại DES-DB §7):

`Warehouse`, `WarehouseZone`, `WarehouseRack`, `WarehouseBin`, `Sku`, `SkuUom`, `Lot`, `Serial`, `StockLedgerEntry`, `StockBalance`, `StockReservation`, `InventoryVoucher`, `InventoryVoucherLine`, `QcInspection`, `TransferDiscrepancy`, `StocktakeSession`, `StocktakeLine`, `PeriodLock`, `AvcoCostHistory`, `InventoryAuditLog`, `ApprovalHistory`, `InventoryLineage`, `InventoryOutbox`, `InventoryInbox`, `InventoryFormSnapshot`.

Entity Registry do Core `EntityRegistryService` quét Jandex lúc `StartupEvent`, UPSERT theo `(plugin_id, entity_name)` — inventory **không** tự ghi bảng `sys_entity_registry`.

### D1.4 — Truy cập dữ liệu liên plugin (ZERO REST)

| Mục đích | Cơ chế được phép | Cơ chế bị cấm |
| :--- | :--- | :--- |
| Đọc `organization`/`catalog`/`employee`/`form`/`workflow` đã đăng ký | DB read-contract view `api_org_branch_v`, `api_catalog_item_v`, `api_catalog_type_v`, `api_employee_profile_v`, `api_form_response_v`, `api_workflow_instance_v` do **Core sở hữu**, `security_barrier=true`, lọc theo `session_user`/tenant, read-only, có audit; khai báo trong `cross_plugin_reads` của `plugin.json` | Cấp grant bảng gốc, gọi REST plugin khác, gọi qua gRPC để đọc view |
| Lệnh đồng bộ (giữ hàng từ plugin ngoài, tạo voucher, workflow act) | `cross_plugin_v1.proto`: `CrossPluginCommandService.Dispatch`, `WorkflowCommandService.Act` — mTLS, tenant context lấy từ metadata `x-openerp-tenant-id` do Core mint, **không** tin body/header tự khai | `/api/v1/internal/entity-write`, `/api/v1/{pluginId}/internal/entity-write`, `/api/v1/internal/cross-plugin-writes`, REST client plugin→plugin |
| Bất đồng bộ | Kafka `EventDeliveryEnvelope` + `inventory_outbox`/`inventory_inbox`, `event_id`, `idempotency_key`, partition >= consumer mục tiêu | HTTP callback mang payload dữ liệu |
| Ghi dữ liệu mình | Entity + `PanacheRepositoryBase<Entity, UUID>` `@PersistenceUnit("pu-inventory")` qua primary; đọc replica có read-after-write, fail-closed khi lag/lỗi | `PluginSqlQuery`, SQL builder/string query, `Map<String,Object>` cho data access, DDL runtime |

### D1.5 — PageThrough & cache/message

- Mọi nạp danh mục/option từ plugin khác dùng helper `GrpcPageThroughHelper.pageThrough(...)` lặp tới exhaustion; **cấm** `size=100` cứng hoặc chỉ đọc trang 1.
- Cache key = `(tenant_id, warehouse_id, sku_id, view)`, invalidate qua SDK `CacheInvalidationEvent` (tenant-scoped). Không dùng singleton/static lưu tenant context hay credential.
- Message Kafka mang `tenant_id` từ outbox đã xác thực; consumer kiểm tra lại chữ ký metadata + idempotency trước khi áp.

## 3. Lý Do (nguồn)

- `agent_architect.md` §2 Core Minimal, Tenant Isolation, Entity Registry, Ranh giới liên plugin; `AGENTS.md` #3/#6/#23/#24/#25.
- Pattern đã chạy thật: `plugins/catalog` (schema pattern, `@RegisterEntity`, `pu-catalog`, `guard.context().tenantId()`), `plugins/document-template` (`GrpcCallerMetadata` fail-closed khi thiếu service token).
- `BENCH-S13-001` `L03`, `L11`, `L14`; `ANL-S13-001` `BR-W01`, `BR-W14`.

## 4. Hệ Quả & Kiểm Chứng

- Tốn công hơn: resolver `InventoryPuSchemaConnectionResolver` + `InventoryPuSchemaTenantResolver` (tương đương `CatalogPuSchema...`), migration fan-out theo tenant.
- Kiểm chứng: `AC-01` (2 tenant chồng data + scope `warehouse_ids`, 0 cross-read), `AC-02` (manifest + registry scan + 0 REST data call + pageThrough `>250` bản ghi). Chi tiết tại [TRACE-S13-001](../06_designs/01_TRACE-S13-001_ac_traceability.md).

## 5. Điều Kiện Lỗi / Rỗng / Quyền

- Role runtime mất/không khớp schema → resolver ném lỗi, request fail-closed, ghi audit `INV_TENANT_SCHEMA_UNAVAILABLE` (503).
- View `api_*_v` lag/lỗi → không dùng dữ liệu cũ; trả `ERR_CROSS_PLUGIN_UNAVAILABLE` 503 kèm `params.retry_after`.
- Không có quyền `inventory:...` → `403` theo `@RequirePermission`, error code `INV_FORBIDDEN`.

## 6. Trạng Thái Review

`Self-reviewed` bởi Solution Architect. Chưa có reviewer độc lập/khách hàng — gate `Pending`. Không tự đánh `Approved`.
