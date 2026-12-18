# ADR-S22-003 — Schema Thống Nhất, RLS Fail-Closed, Persistence Unit/GUC & Migration Dữ Liệu Legacy

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | ADR-S22-003 / Architecture Decision Record / Sprint 22 (`sprint_22_modular_monolith`) |
| Trạng thái / phiên bản / cập nhật | Proposed — Self-reviewed / 1.0 / 2026-12-17 |
| Owner / reviewer | `sdlc-architect` / Chưa review độc lập; PM kiểm gate; người dùng xác nhận A-S22-02/A-S22-06 (Pending) |
| Đầu vào | [CONF-S22-001](../04_confirmation/01_CONF-S22-001_sprint_22_scope_and_ac.md) 1.0; [SOL-S22-001](./01_SOL-S22-001_modular_monolith_solution.md) 1.0; [ADR-S22-001](./02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md); [ADR-S22-002](./03_ADR-S22-002_module_structure_and_inprocess_boundaries.md); source: `src/backend/src/main/resources/db/migration/V1..V11`, `plugins/*/migrations/*.sql` (108 bảng), `TenantDatasourceService`, `TenantSchemaResolver`, `TenantSchemaConnectionProvider`, `PluginSchemaBootstrap`, `PluginMigrationExecutor`, `TenantSchemaRegistryValidator`, `EntityRegistryService`, `V10.0.0__core_rls_tenant_isolation.sql`, `V11.0.0__plugin_direct_db_control_plane.sql` |
| Đọc trước / đọc tiếp | [ADR-S22-002](./03_ADR-S22-002_module_structure_and_inprocess_boundaries.md) / [ADR-S22-004](./05_ADR-S22-004_single_web_app_and_module_ui.md) → [DES-DB-S22-001](../06_designs/db/01_DES-DB-S22-001_unified_schema_rls_legacy_migration.md) |

**Lịch sử phiên bản**

| Phiên bản | Ngày | Người thực hiện | Nội dung |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-17 | `sdlc-architect` | Ban hành theo HANDOFF-S22-002 1.0; kiểm kê 108 bảng module + V10/V11 hiện trạng |

## 1. Bối cảnh

1. **Hiện trạng Core:** Flyway `src/backend/src/main/resources/db/migration` có V1.0.0…V11.0.5 chạy trên schema `public`; `TenantGucFilter` (priority `AUTHENTICATION+5`, `@Blocking`) xác thực Bearer, mở JTA transaction, set GUC transaction-local `app.current_tenant_id` + `app.tenant_id` và `SET LOCAL ROLE openerp_app`; `V10.0.0__core_rls_tenant_isolation.sql` định nghĩa `public.op_current_tenant()` (đọc GUC, NULL nếu rỗng/không hợp lệ), role `openerp_app` (`NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE`), và tự động ENABLE+FORCE RLS cho mọi bảng `public` có cột `tenant_id` **trừ allowlist** (`tenants`, `users`, `user_tenants`, `plugin_catalog`, `plugin_versions`, `plugin_ui_slots`, `plugin_credentials`, `plugin_operation_logs`, `plugin_events`, `plugin_event_deliveries`, `plugin_public_sessions`, `tenant_database_registry`, `event_outbox`, `flyway_schema_history`, `platform_audit_logs%`, `plg_%`).
2. **Hiện trạng module:** mỗi module có migration riêng chạy vào schema `tenant_<id8>_<plugin>` do `TenantDatasourceService` tạo kèm 3 role `<schema>_owner/_app/_backup`; `PluginSchemaBootstrap`/`PluginMigrationExecutor` chạy migration theo schema và ghi `plugin_schema_history`/checksum từ `plugin.json`; nguồn role/credential/DB control plane ở `V11.0.0/V11.0.2` (`core_meta`, `core_read`, `op_plugin_tenant()` theo `session_user` role binding).
3. **Kiểm kê 10 module (đã kiểm tra source):** tổng **108 bảng** tạo bởi migration 10 module; **100% có cột `tenant_id`**:
   - `attendance` 21 bảng (`plg_attendance_*`), `document-template` 16 (`plg_doctpl_*`), `employee` 17 (`plg_employee_*`), `form` 5 (`plg_form_*`), `in-app-notification` 2 (`plg_in_app_notification_*`), `organization` 5 (`plg_organization_*`), `workflow` 6 (`plg_workflow_*`), `office-webapp` 3 (`plg_office_*`), `catalog` 8 (`catalog_types`, `catalog_items`, `catalog_item_edges`, `catalog_type_grants`, `catalog_audit`, `catalog_type_relations`, `plg_catalog_cross_plugin_inbox`, `plg_catalog_catalog_sync_inbox`), `inventory` 25 (`warehouses`, `warehouse_zones`, `warehouse_racks`, `warehouse_bins`, `skus`, `sku_uoms`, `lots`, `serials`, `stock_ledger_entries`, `stock_balances`, `stock_reservations`, `period_locks`, `avco_cost_history`, `inventory_vouchers`, `inventory_voucher_lines`, `qc_inspections`, `transfer_discrepancies`, `stocktake_sessions`, `stocktake_lines`, `approval_history`, `inventory_audit_logs`, `inventory_lineage`, `inventory_outbox`, `inventory_inbox`, `inventory_form_snapshots`).
   - Chỉ 4 bảng catalog cho phép `tenant_id NULL` cho dòng hệ thống: `catalog_types`, `catalog_items`, `catalog_item_edges`, `catalog_audit`; `catalog_type_grants` và các bảng khác `tenant_id UUID NOT NULL`.
   - Không có trùng tên bảng giữa 10 module và Core (V5.0.0 đã `DROP TABLE` 4 bảng catalog cũ trong `public`).
   - RLS hiện chỉ có ở `inventory` (V1.0.4 policy theo `app.tenant_id`, trigger bất biến/negative stock) và `document-template` (V1.0.2 policy theo `op_plugin_tenant()`); 8 module còn lại dựa schema isolation.
   - 10 PU `pu-*` cấu hình `multitenant=DATABASE` + `AbstractPuSchema*` + `TenantSchemaConnectionProvider` đặt `SET LOCAL search_path = "<schema>", pg_catalog`; tenant lấy từ `TenantJpaContext.currentTenantId()` (request-scoped `TenantRequestContext`).
4. **Yêu cầu:** một schema thống nhất + `tenant_id` + RLS fail-closed mọi bảng module; gộp migration; công cụ migrate dữ liệu từ `tenant_<id8>_<plugin>` không mất dữ liệu (dry-run, backup, idempotent, verify, rollback); Entity Registry cập nhật; `tenant_modules`; test PostgreSQL thật.

## 2. Quyết định

### 2.1. Schema thống nhất & quyền

| Mã | Quyết định |
| :--- | :--- |
| D-020 | **Một schema duy nhất `public`** chứa dữ liệu tenant của Core + 10 module. Không còn schema `tenant_<id8>_<plugin>` cho runtime; không tạo schema per-module. |
| D-021 | **Mọi bảng tenant** (nhóm 10 module + bảng tenant của Core) có `tenant_id UUID NOT NULL` (trừ 4 bảng catalog cho phép NULL cho dòng hệ thống), bật **`ENABLE ROW LEVEL SECURITY` + `FORCE ROW LEVEL SECURITY`**, policy fail-closed `tenant_id = public.op_current_tenant()` (chính xác theo loại bảng ở §2.3). |
| D-022 | **Một role runtime `openerp_app`** (`NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE`, không owner bảng) dùng chung; `GRANT USAGE ON SCHEMA public`, `SELECT, INSERT, UPDATE, DELETE ON ALL TABLES`, `USAGE, SELECT ON ALL SEQUENCES` + default privileges cho object tạo mới. Không còn role `<schema>_owner/_app/_backup` hay credential ngắn hạn per (tenant, plugin). Migration/owner chạy bằng role riêng (`openerp`/`openerp_provisioner`, không phải `openerp_app`). |
| D-023 | **GUC tenant:** giữ `app.current_tenant_id` (ưu tiên) và `app.tenant_id` (tương thích), luôn `set_config(..., true)` / `SET LOCAL` transaction-local; `public.op_current_tenant()` đọc GUC trả NULL khi rỗng/sai → policy fail-closed (0 dòng/không ghi được). Bổ sung `public.op_is_system_tenant()` trả true khi GUC = system tenant (`00000000-0000-0000-0000-000000000001`) dùng cho ghi dòng hệ thống catalog. |
| D-024 | Không drop `core_meta`/`core_read`/các bảng `plugin_*`/`tenant_plugins`/`plugin_catalog`/`plugin_versions`/`plugin_ui_slots`/`plugin_credentials`/`plugin_operation_logs` trong Sprint 22 (giữ lịch sử + nguồn migrate + cửa sổ rollback); không runtime nào dùng `op_plugin_tenant()`/role binding plugin/credential table nữa. Việc archive/drop làm sau khi QA nghiệm thu và hết cửa sổ rollback. |

### 2.2. Gộp migration Flyway

1. **Không sửa V1…V11** (bảo toàn checksum lịch sử). Chạy bình thường trên DB mới và DB hiện hữu.
2. **Thêm chuỗi `V12.x`** trong `src/backend/src/main/resources/db/migration/` (một nguồn duy nhất, `quarkus.flyway.locations` mặc định `classpath:db/migration`):
   | File | Nội dung |
   | :--- | :--- |
   | `V12.0.0__unified_schema_foundation.sql` | `tenant_modules` (DDL §2.8), `module_outbox_events`, `legacy_migration_runs`, `public.op_is_system_tenant()`, helper index/RLS cho 2 bảng mới, `sys_entity_registry` thêm `module_key` (backfill từ `plugin_id`, index unique `(module_key, entity_name)`) |
   | `V12.1.0__catalog_module_schema.sql` | 8 bảng catalog (từ `plugins/catalog/migrations/V1.0.0…V1.2.0` gộp, bỏ `.down.sql`), seed system catalog types (`INSERT … tenant_id NULL ON CONFLICT DO NOTHING`) |
   | `V12.2.0__organization_module_schema.sql` | 5 bảng `plg_organization_*` |
   | `V12.3.0__employee_module_schema.sql` | 17 bảng `plg_employee_*` |
   | `V12.4.0__form_module_schema.sql` | 5 bảng `plg_form_*` |
   | `V12.5.0__workflow_module_schema.sql` | 6 bảng `plg_workflow_*` |
   | `V12.6.0__attendance_module_schema.sql` | 21 bảng `plg_attendance_*` |
   | `V12.7.0__document_template_module_schema.sql` | 16 bảng `plg_doctpl_*` + seed 2 system templates (`V1.0.1`), RLS policy đặc biệt của templates/versions/data_sources giữ điều kiện `scope_level <> 'SYSTEM'`/`NOT is_system_readonly` |
   | `V12.8.0__in_app_notification_module_schema.sql` | 2 bảng `plg_in_app_notification_*` |
   | `V12.9.0__office_webapp_module_schema.sql` | 3 bảng `plg_office_*` |
   | `V12.10.0__inventory_module_schema.sql` | 25 bảng inventory + trigger bất biến/guard negative stock/seed rỗng (giữ `V1.0.4` triggers & `V1.0.5` seed; bỏ view `api_inventory_*` khỏi file này, chuyển sang V12.11 nếu tạo) |
   | `V12.11.0__module_rls_and_grants.sql` | Loop ENABLE+FORCE RLS + policy fail-closed cho **mọi bảng public có `tenant_id`** (trừ allowlist Core/platform đã duyệt), policy nullable-tenant cho 4 bảng catalog (SELECT `tenant_id = op_current_tenant() OR tenant_id IS NULL`; ALL `USING/WITH CHECK (tenant_id = op_current_tenant() OR (tenant_id IS NULL AND public.op_is_system_tenant()))`), policy bảng mới `tenant_modules`/`module_outbox_events`; fail migration nếu còn bảng tenant thiếu RLS; GRANT cho `openerp_app`; tạo view đọc `api_*_v` trong `public` (`security_barrier=true, security_invoker=true`, `WHERE tenant_id = public.op_current_tenant()`) cho các contract đã khai báo; `api_inventory_balance_v`/`api_inventory_stock_v` theo cùng chuẩn |
   | `V12.12.0__tenant_modules_backfill.sql` | Backfill `tenant_modules` từ `tenant_plugins` (tenant non-SYSTEM × 10 module key; row legacy tồn tại & status = `ACTIVE` → `ACTIVE`, legacy tồn tại & khác `ACTIVE` → `INACTIVE`, không có legacy row → `ACTIVE` theo default SME; ghi log/comment; không đụng `tenant_plugins`) |
   - Lưu ý thứ tự: bảng không có FK chéo module (kiểm tra source cho thấy FK chỉ trong cùng module); mỗi file phải chạy được độc lập theo thứ tự trên. Mỗi file module là bản gộp (loại bỏ `IF NOT EXISTS` trùng lặp được giữ, giữ constraint/index/unique/trigger như source; bỏ mọi tham chiếu schema động/owner per schema). Không tạo `plugin_schema_history`.
   - Seed system catalog: lấy đúng các dòng `INSERT INTO catalog_types ...` trong `plugins/catalog/migrations/V1.0.0__initial_schema.sql` (dòng 117–125) và các seed system rows ở `V1.0.0/V1.0.1/V1.1.0` nếu có; chạy idempotent `ON CONFLICT DO NOTHING`; tenant mới không cần fan-out system rows nữa (dòng `tenant_id NULL` dùng chung).
   - **Không chạy `.down.sql`** (Flyway không dùng down migration); giữ file `.down.sql` ở `plugins/*/migrations` làm tài liệu lịch sử (không đưa vào classpath).
3. **V13+ (sau Sprint 22):** mọi thay đổi schema module mới thêm migration Flyway mới trong backend; cấm sửa migration đã áp dụng; không migration động theo tenant.

### 2.3. Chính sách RLS chi tiết

| Loại bảng | Policy | Ghi chú |
| :--- | :--- | :--- |
| Bảng module `tenant_id NOT NULL` (104 bảng) | `ENABLE` + `FORCE` RLS; `CREATE POLICY pol_<table>_tenant ON public.<table> FOR ALL USING (tenant_id = public.op_current_tenant()) WITH CHECK (tenant_id = public.op_current_tenant())` | Thiếu GUC/rỗng/sai → `op_current_tenant()` NULL → `tenant_id = NULL` không thỏa → SELECT 0 dòng, INSERT/UPDATE bị chặn (fail-closed). Role owner/migration chạy bình thường khi tắt RLS? `FORCE` áp cả owner (trừ superuser/BYPASSRLS — migration chạy superuser nên V12 seed được; runtime `openerp_app` không superuser/không BYPASSRLS/không owner) |
| Bảng catalog nullable (`catalog_types`, `catalog_items`, `catalog_item_edges`, `catalog_audit`) | SELECT: `USING (tenant_id = public.op_current_tenant() OR tenant_id IS NULL)`; ALL (write): `USING (tenant_id = public.op_current_tenant() OR (tenant_id IS NULL AND public.op_is_system_tenant())) WITH CHECK (tenant_id = public.op_current_tenant() OR (tenant_id IS NULL AND public.op_is_system_tenant()))` | Tenant thường thấy dòng hệ thống + dòng của mình; không sửa/xóa/ghi dòng `NULL`; platform admin (token platform, GUC = system tenant) quản trị dòng hệ thống (`/api/v1/catalog/system`). Unique `uq_catalog_type_code UNIQUE NULLS NOT DISTINCT (tenant_id, code)` giữ nguyên. Lưu ý FK/unique kiểm tra giữa các tenant về bản chất không rò vì không có FK chéo module |
| `tenant_modules` | `tenant_id NOT NULL`, ENABLE+FORCE, policy `tenant_id = public.op_current_tenant()` | Platform thao tác qua `TenantJpaContext.withTenant(tenantId, ...)` + transaction GUC (không dùng BYPASSRLS) và audit |
| `module_outbox_events` | `tenant_id NOT NULL`, RLS policy cùng form | Dispatcher job chạy theo từng tenant (`TenantGucTransaction`/`TenantJpaContext`) |
| `sys_entity_registry`, `permissions`, `roles`, `role_permissions`, `tenants`, `users`, `user_tenants`, `flyway_schema_history` | Giữ theo thiết kế Core hiện có (allowlist V10.0.0) | Không mở thêm quyền cho `openerp_app` vượt hiện có; `sys_entity_registry` là metadata, chỉ đọc/ghi startup bởi app; không chứa dữ liệu tenant nhạy cảm |
| `legacy_migration_runs` | Không RLS (bảng vận hành/migration), chỉ owner/migrator truy cập; `REVOKE ALL FROM PUBLIC`; không GRANT `openerp_app` | Ghi kết quả dry-run/apply/verify |

- **Kiểm tra invariant bằng SQL trong V12.11 (fail migration nếu vi phạm):**
  1. Mọi bảng trong danh sách 108 bảng module + `tenant_modules` + `module_outbox_events` có `relrowsecurity = true AND relforcerowsecurity = true` và có ít nhất 1 policy.
  2. Không bảng tenant nào thiếu cột `tenant_id` (trừ allowlist bảng platform/Core).
  3. Mọi policy tenant dùng `public.op_current_tenant()` và không có nhánh permissive `USING (true)` hay fallback `coalesce(..., '*')`.
  4. Role `openerp_app` có `rolbypassrls=false`, `rolsuper=false`; không là owner của bảng/public schema object nào; kiểm tra `pg_class.relowner` khác `openerp_app`.
  5. Các bảng catalog nullable có đúng cấu trúc policy ở bảng trên.
- **Catalog tables `tenant_id NULL`:** dữ liệu hệ thống seed bởi migration (owner). Khi platform admin gọi `/api/v1/catalog/system/**`, `TenantGucFilter` nhận platform token + path thuộc `PLATFORM_MODULE_ALLOWLIST` (`api/v1/catalog/system`), đặt GUC = system tenant id (`openerp.platform.system-tenant-id`), `SET LOCAL ROLE openerp_app`, `tenantRequestContext.platformToken=true`, `TenantModuleFilter` bỏ qua module gate cho system tenant; `PlatformRoleRequiredFilter` tiếp tục bảo vệ path này (đã có hiện trạng `SYSTEM_CATALOG_PREFIX` trong `PlatformRoleRequiredFilter.java`). Tenant thường gọi `/api/v1/catalog/system` bị `PlatformRoleRequiredFilter` chặn 403 như hiện tại.

### 2.4. Persistence unit `pu-*`, GUC & role trong transaction

1. **Giữ 10 PU `pu-<key>`** với tên/entity package hiện có (bảng key → PU → package ở DES-DB §4.1) để bảo toàn `@PersistenceUnit("pu-...")` trong repository/service và giữ ranh giới persistence theo module.
2. **Đổi resolver SPI (`plugins/persistence-spi`)** — một nguồn cho 10 module:
   - `TenantSchemaResolver`: `resolve(UUID tenantId, String moduleKey)` trả `"public"` sau khi kiểm `tenantId != null` và `moduleKey` hợp lệ (`^[a-z0-9][a-z0-9-]{0,62}$`); **bỏ** kiểm DB `tenant_plugins`/`sys_entity_registry`/`information_schema` (không cần schema `tenant_*` nữa); `resolveAuthenticated` lấy tenant từ `TenantJpaContext`/`TenantContextBridge`; không có fallback khi tenant null → ném `SchemaResolutionException`/`ApiException 400 TENANT_CONTEXT_REQUIRED`.
   - `TenantSchemaTenantResolver` (`TenantResolver`): trả tenant identifier hiện tại từ request-scoped context (`TenantJpaContext.currentTenantId()`/`TenantContextBridge.currentTenantId()`); nếu null → fail-closed (ném exception; không trả `__shared__`).
   - `TenantSchemaConnectionProvider` (giữ tên class) — viết lại thành **UnifiedTenantConnectionProvider**:
     - `getConnection()`: yêu cầu **JTA transaction đang ACTIVE** (`transactionManager.getStatus() == STATUS_ACTIVE`), nếu không → `SQLException` fail-closed; lấy `tenantId` đã xác thực từ `currentAuthenticatedTenantId()` (Core override đọc `TenantJpaContext`; SPI mặc định `TenantContextBridge`); nếu null → `SQLException`; xin connection từ `AgroalDataSource` dùng chung (`<default>`); trong transaction thực thi:
       ```sql
       SELECT set_config('app.current_tenant_id', ?, true), set_config('app.tenant_id', ?, true)
       ```
       rồi `SET LOCAL ROLE openerp_app` nếu role tồn tại và session user là superuser/member (`TenantGucSupport.canSetRuntimeRole` tương đương); **không** đặt `search_path` (schema đã là `public`; `search_path` mặc định `"$user", public`; có thể đặt `SET LOCAL search_path = public, pg_catalog` để tắc trùng tên nếu cần — không bắt buộc).
     - Trả connection; nếu lỗi đóng connection rồi ném lỗi.
     - `closeConnection`: đóng connection (settings transaction-local tự hết khi tx kết thúc; không `SET` session-level). Giữ `supportsAggressiveRelease() = false`.
     - `searchPathStatement`/`resetSearchPathStatement` cũ xóa hoặc thay bằng hằng SQL `setTenantContextStatement`.
   - `AbstractPuSchemaConnectionResolver`/`AbstractPuSchemaTenantResolver`: giữ base class, constructor nhận module key; 10 subclass hiện có (`InventoryPuSchemaConnectionResolver`…) không phải sửa ngoài Javadoc.
3. **Core default EntityManager:** `TenantGucFilter` giữ set GUC + role cho request transaction (như hiện tại). Mỗi PU connection tự set GUC+role qua resolver ở trên → mọi query JPQL/Panache trên `pu-*` đều chạy dưới `openerp_app` + GUC tenant trong cùng transaction request. Với các luồng không đi qua HTTP filter (job in-process, public port, migration test): dùng `TenantGucTransaction.execute(tenantId, ...)` (Core helper) kết hợp `TenantJpaContext.withTenant(tenantId, ...)`; `TenantGucTransaction` cần mở rộng nhỏ để cũng bind `TenantRequestContext`/`TenantJpaContext` (để PU resolver có tenant id) và set GUC/role; không lưu tenant trong static/thread-local toàn cục.
4. **Xóa code provisioning/schema cũ:** `modules/plugin/datasource/TenantDatasourceService`, `modules/plugin/data/PluginSchemaBootstrap`, `PluginMigrationExecutor`, `PluginDescriptorRegistry` (manifest schema), `core/registry/TenantSchemaRegistryValidator`, `SchemaValidatorBridge`; 10 PU config chuyển `<default>` datasource + bỏ `quarkus.datasource."<x>-ds"` trong plugin properties. `TenantSchemaResolver.resolveComposite`/`parseTenant` dùng cho test cũ được thay bằng `parseTenant` đơn giản không cần `|plugin`.
5. **Tenant context trên direct SQL/JDBC** (nếu còn): dùng `TenantGucSupport.applyTenant(connection, tenantId)` + `applyRuntimeRoleIfAvailable(connection)` trong transaction; không dùng `PluginDbClient`/credential (đã xóa).

### 2.5. Bảng `tenant_modules`

```sql
CREATE TABLE IF NOT EXISTS public.tenant_modules (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES public.tenants(id) ON DELETE CASCADE,
    module_key VARCHAR(100) NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',
    source VARCHAR(24) NOT NULL DEFAULT 'DEFAULT',
    enabled_at TIMESTAMPTZ,
    disabled_at TIMESTAMPTZ,
    enabled_by UUID,
    disabled_by UUID,
    row_version INT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_tenant_modules UNIQUE (tenant_id, module_key),
    CONSTRAINT chk_tenant_modules_status CHECK (status IN ('ACTIVE', 'INACTIVE')),
    CONSTRAINT chk_tenant_modules_source CHECK (source IN ('DEFAULT', 'TENANT_ADMIN', 'PLATFORM'))
);
CREATE INDEX IF NOT EXISTS idx_tenant_modules_tenant_status ON public.tenant_modules (tenant_id, status);
```
- RLS `ENABLE`+`FORCE`; policy `pol_tenant_modules_tenant FOR ALL USING (tenant_id = public.op_current_tenant()) WITH CHECK (tenant_id = public.op_current_tenant())`.
- `module_key` hợp lệ kiểm ở service theo `ModuleRegistry` (10 key: `catalog`, `org-structure`, `employee`, `form`, `workflow`, `attendance`, `document-template`, `in-app-notification`, `office-webapp`, `inventory`); không dùng FK tới bảng catalog module (registry nằm trong code).
- Backfill V12.12: mọi tenant không phải SYSTEM có 10 row; ưu tiên `tenant_plugins` status ACTIVE/khác; không có row legacy → ACTIVE (mặc định SME; ghi rõ trong DELIVERY để người dùng xác nhận Q-S22-05). System tenant không cần row (platform endpoints bỏ qua module gate).
- Bảng legacy `tenant_plugins`/`plugin_catalog`/`plugin_versions` giữ làm lịch sử/read-only; code mới không đọc/ghi.

### 2.6. View đọc cross-module & `core_read`

- **Nguyên tắc:** module đọc module khác qua interface `api` in-process (ADR-S22-002 §2.5); **không bắt buộc** dùng view. Để tương thích báo cáo/truy vấn SQL/QA và các contract đã khai báo (`api_catalog_type_v`, `api_catalog_item_v`, `api_employee_identity_v`, `api_employee_assignment_v`, `api_employee_profile_v`, `api_form_response_v`, `api_form_file_v`, `api_org_branch_v`, `api_org_department_v`, `api_workflow_instance_v`, `api_inventory_balance_v`, `api_inventory_stock_v`), V12.11 tạo view trong `public`:
  - `CREATE OR REPLACE VIEW public.api_<name>_v WITH (security_barrier = true, security_invoker = true) AS SELECT <cột công bố> FROM public.<bảng> WHERE tenant_id = public.op_current_tenant();`
  - `security_invoker = true` (PostgreSQL 15+, baseline PG 16) để RLS của bảng gốc áp theo role người gọi (`openerp_app`); kết hợp predicate tường minh `tenant_id = public.op_current_tenant()` để fail-closed 2 lớp.
  - `GRANT SELECT ON public.api_*_v TO openerp_app`.
- `core_read.*` views và `op_plugin_tenant()`/`plugin_db_role_binding` không còn được runtime dùng; giữ object cũ làm lịch sử; không grant thêm. Nguồn đọc Core cho module là `IamDirectoryApi`/`ScopeProjectionService` in-process.

### 2.7. Công cụ migrate dữ liệu legacy

**Hình thức triển khai:** Java/JDBC CLI không phụ thuộc thư viện mới: `src/backend/src/main/java/com/vn9melody/openerp/tools/legacy/LegacySchemaMigrator.java` (cùng package `LegacySchemaMigrationReport`, `LegacySchemaMigrationException`) + wrapper `scripts/sme/migrate-legacy-schema.mjs`.

- **Chạy:**
  - Từ fast-jar: `docker compose run --rm --entrypoint java backend -cp '/app/lib/main/*:/app/app/*:/app/quarkus-run.jar' com.vn9melody.openerp.tools.legacy.LegacySchemaMigrator <args>` (hoặc `java -cp "src/backend/target/quarkus-app/lib/main/*;src/backend/target/quarkus-app/app/*;src/backend/target/quarkus-app/quarkus-run.jar" com.vn9melody.openerp.tools.legacy.LegacySchemaMigrator <args>` trên host có JDK; PostgreSQL driver có trong lib).
  - Wrapper `scripts/sme/migrate-legacy-schema.mjs` build tham số từ env/flag (`--jdbc-url`, `--user`, `--password`/env `OPENERP_MIGRATION_DB_PASSWORD`; không in password ra log), tự chạy backup (`scripts/sme/backup.mjs`) khi mode `apply` nếu chưa có `--backup-file`, rồi gọi CLI. Không dùng `psql` host; không phụ thuộc `pg` npm.
- **Tham số CLI:** `--mode dry-run|apply|verify` (mặc định `dry-run`), `--tenant <uuid>` (tùy chọn giới hạn 1 tenant), `--module <key>` (tùy chọn), `--jdbc-url`, `--user`, `--password` (hoặc đọc env), `--backup-confirmed <path/checksum>` (bắt buộc cho `apply`; wrapper tự truyền sau khi backup thành công), `--report-out <file.json>` (mặc định in stdout; chỉ số liệu tổng hợp/định danh bảng, **không chứa giá trị dòng/PII/secret**).
- **Thuật toán `dry-run`/`apply`:**
  1. **Preflight:** kết nối bằng role migration (owner/superuser, không phải `openerp_app`); kiểm tra target V12 đã áp (`flyway_schema_history` có V12.x hoặc bảng đích tồn tại); lấy `pg_advisory_lock(hashtext('openerp_legacy_schema_migration'))`; tạo `legacy_migration_runs` record (run_id UUID, mode, started_at, status RUNNING).
  2. **Đọc ledger (BR-S22-10):** `SELECT tenant_id, plugin_key, status, storage_schema FROM tenant_plugins WHERE storage_schema IS NOT NULL` (không đoán theo `id8`). Bỏ qua `tenant_id` system? Không — system tenant schema `tenant_00000000_catalog` (nếu có) cũng được đọc như tenant hợp lệ nhưng chỉ copy dòng `tenant_id IS NULL` (system rows) hoặc dòng tenant_id = system id? Xử lý: tenant system hợp lệ; với catalog dòng hệ thống tenant_id NULL ON CONFLICT DO NOTHING; nếu có dòng tenant_id = system id thì giữ nguyên.
  3. **Kiểm tra fail-closed:**
     - Trùng `storage_schema` cho khác `tenant_id` → dừng `LEGACY_MIGRATION_SCHEMA_CONFLICT` (ghi rõ danh sách, không copy gì).
     - `plugin_key` không thuộc 10 module key → dừng `LEGACY_MIGRATION_UNKNOWN_PLUGIN` (trừ khi schema không tồn tại → cảnh báo bỏ qua).
     - Schema dạng `tenant_[0-9a-f]{8}_...` tồn tại trong `information_schema.schemata` nhưng không có trong ledger (mồ côi) → dừng `LEGACY_MIGRATION_ORPHAN_SCHEMA` (liệt kê tên schema; không copy).
     - Schema trong ledger nhưng không tồn tại DB → **cảnh báo** bỏ qua (tenant chưa từng provision schema) hoặc lỗi nếu có dữ liệu kỳ vọng? Chọn: cảnh báo + ghi report (`SKIPPED_MISSING_SCHEMA`), không phải lỗi; vì ledger có thể có dòng chưa install.
     - Với mỗi cặp (tenant, module), tập bảng nguồn = bảng trong schema nguồn giao với danh sách 108 bảng của module đích; nếu schema nguồn có bảng lạ không thuộc module → dừng `LEGACY_MIGRATION_UNKNOWN_TABLE` (fail-closed).
     - Kiểm tra cột: mọi cột của bảng nguồn phải tồn tại ở bảng đích (module đích V12 dựng đúng theo source migration nên khớp; nếu lệch → `LEGACY_MIGRATION_COLUMN_MISMATCH`).
     - Kiểm tra `tenant_id` từng dòng: `SELECT count(*) FROM <schema>.<table> WHERE tenant_id IS NOT NULL AND tenant_id <> $tenantId` → nếu > 0 dừng `LEGACY_MIGRATION_TENANT_MISMATCH`; ngoại lệ: bảng nullable catalog cho phép `tenant_id IS NULL` (dòng hệ thống dùng chung) — các bảng khác `tenant_id IS NULL` → lỗi `LEGACY_MIGRATION_NULL_TENANT`.
     - Với tenant có `id8` trùng giữa 2 UUID khác nhau: mapping vẫn theo ledger (`storage_schema` là duy nhất mỗi cặp; nếu 2 tenant khác nhau dùng cùng tên schema → trùng ở bước trên → dừng). Test fixture tạo 2 tenant `aaaaaaaa-1111-…` và `aaaaaaaa-2222-…` cùng `id8=aaaaaaaa` cố ý tạo xung đột để chứng minh fail-closed.
  4. **Thứ tự bảng:** sắp xếp các bảng module theo phụ thuộc FK trong target (`pg_constraint` topological sort, parent trước con; bảng không FK theo thứ tự tên); trong 1 module mọi bảng copy trước khi chuyển module.
  5. **Dry-run:** chỉ tính cho mỗi (tenant, module, table): `row_count` nguồn, `row_count` hiện có đích theo tenant/IDs (nếu có), `checksum` nguồn = `md5(string_agg(id::text || ':' || md5(row_to_json(t)::text), '|' ORDER BY id))` (bảng không có cột `id` dùng PK thay thế; tất cả bảng module đều có PK, xác định động theo `pg_index`), thống kê conflict dự kiến (số id đã tồn tại với nội dung khác) — không ghi DB. Xuất report JSON; exit 0 nếu không có lỗi preflight, exit khác 0 nếu có lỗi.
  6. **Apply (yêu cầu backup đã xác nhận):** ghi run row; với mỗi (tenant, module, table) trong 1 transaction riêng (hoặc theo tenant) thực hiện:
     - `INSERT INTO public.<table> (<cột chung theo thứ tự>) SELECT <cột chung> FROM <schema>.<table> ON CONFLICT (id) DO NOTHING` (bảng có PK id; nếu PK composite dùng `ON CONFLICT DO NOTHING`); trước đó kiểm tra conflict nội dung: với các id đã tồn tại ở đích, so `md5(row_to_json)` nguồn vs đích; khác → rollback transaction và dừng `LEGACY_MIGRATION_CONFLICT_DIFF`.
     - **Không đổi khóa:** giữ UUID/PK/created_at/timestamps/JSONB/enum/tenant_id; xử lý sequence nếu bảng có cột serial (dùng `pg_get_serial_sequence` → `setval(max(id))` sau copy; hiện 108 bảng dùng UUID nhưng code generic).
     - Trigger target: `inventory` immutability triggers chặn UPDATE/DELETE không chặn INSERT; negative stock trigger chạy với warehouses đã copy trước (topological order); nếu trigger target chặn nhầm dữ liệu lịch sử hợp lệ → ghi rõ trong report và dừng (không dùng `session_replication_role=replica` mặc định; nếu cần cho trigger audit/legacy cụ thể, bật `SET LOCAL session_replication_role = replica` chỉ trong transaction copy và bắt buộc chạy lại verify FK/constraint sau khi tắt — thiết kế mặc định **không** dùng).
     - **Verify ngay trong transaction:** đếm `target count` theo `tenant_id` (hoặc id tập nguồn) = `source count`; digest target trên đúng tập id nguồn = digest nguồn; FK orphan check (`LEFT JOIN`/constraint validate) trong module; nếu lệch → rollback transaction và dừng `LEGACY_MIGRATION_VERIFY_FAILED`. Ghi `legacy_migration_runs` chi tiết (row_count, checksum, status OK/FAILED, error_code) — bảng này ngoài transaction fail? Ghi run/table log bằng connection riêng để giữ lịch sử fail.
  7. **Idempotent:** chạy lại `apply` → bảng/row đã tồn tại khớp nội dung được bỏ qua (`DO NOTHING`), verify vẫn Pass; không tạo trùng; không sửa dữ liệu legacy (SELECT-only trên schema cũ).
  8. **Verify:** chỉ đọc, kiểm tra target khớp nguồn cho toàn bộ ledger (counts/checksums/FK), có thể chạy sau cutover.
  9. **Rollback:** (a) **Không thao tác schema cũ** nên rollback chính = restore backup pre-migration (`scripts/sme/restore.mjs`); (b) hỗ trợ `--mode rollback --run <run_id>` (hoặc script riêng) xóa các row đã copy theo `legacy_migration_runs` (id list hoặc tenant_module run) chạy trước khi tắt app, có xác nhận; ghi audit vào run table. Không `DROP SCHEMA` legacy trong Sprint 22 (Q-S22-13); kế hoạch dọn sau cửa sổ rollback (ghi trong deployment guide).
- **Test fixture PostgreSQL thật** (JUnit `@QuarkusTest`/plain JDBC trên `openerp_test`, không H2):
  - `LegacySchemaMigratorTest`: tạo schema legacy `tenant_<id8>_catalog`, `tenant_<id8>_inventory` với DDL tối thiểu (hoặc dùng migration file copy) + `tenant_plugins` ledger cho 2 tenant; chạy dry-run không ghi; apply copy đúng rows (gồm dòng catalog `tenant_id NULL`); verify counts/checksum; chạy lại idempotent; test trùng `id8`/trùng schema/khác tenant → lỗi; test schema mồ côi → lỗi; test `tenant_id` mismatch → lỗi; test `catalog` nullable system row ON CONFLICT; test rollback run xóa đúng rows. Sau migrate chạy test RLS cross-tenant trên dữ liệu đã migrate.

### 2.8. Entity Registry

- `sys_entity_registry`: `ALTER TABLE ... ADD COLUMN IF NOT EXISTS module_key VARCHAR(100); UPDATE ... SET module_key = plugin_id WHERE module_key IS NULL; ALTER COLUMN module_key SET NOT NULL; CREATE UNIQUE INDEX IF NOT EXISTS uq_module_entity ON sys_entity_registry(module_key, entity_name);` Giữ `plugin_id` đồng bộ = `module_key` (deprecated) cho consumer cũ trong Sprint 22.
- `@RegisterEntity`: `moduleKey()` thay `pluginId()`; `schema() default "public"`; bỏ `schemaPattern()` (hoặc giữ default rỗng deprecated, không dùng); giữ `table()`, `fields()`, `publicFields()`, `relations()`, `repositorySignature()`.
- `EntityRegistryService`: upsert `module_key = moduleKey`, `plugin_id = moduleKey`, `schema_definition = {fields, schema:"public", repository_signature, module_key}`; bỏ `schema_pattern`; không gọi `TenantSchemaRegistryValidator`; `lookup` hỗ trợ key `module:<key>.<Entity>` và `core.<Entity>`; giữ `plugin:<key>.<Entity>` alias (tương thích) trỏ cùng module_key.
- Cập nhật 108 entity `@RegisterEntity` — cơ học: đổi `pluginId` → `moduleKey`; xóa `schemaPattern`; giữ `table`/`fields`/`repositorySignature`. Test kiểm tra mọi `@Entity` có `@RegisterEntity` (thay cho schema_pattern) và registry chứa đủ 10 module.
- `EntityRegistryService` chạy trong `StartupEvent` với `QuarkusTransaction` — bảng metadata không tenant-scoped; note: startup upsert chạy khi chưa có GUC; `sys_entity_registry` không có RLS (Core allowlist) nên OK; chạy bằng role app cần quyền INSERT/UPDATE trên `sys_entity_registry` (đã grant; nếu role chưa có quyền ghi vì owner → check grant trong V12.11).

### 2.9. Backup / rollback / dữ liệu seed

- **Backup trước mọi thao tác phá hủy** (migration legacy, nâng cấp): `scripts/sme/backup.mjs` chạy `pg_dump -Fc` trong container postgres (hoặc `docker compose exec -T postgres-primary pg_dump ...`), lưu `backups/openerp-<timestamp>.dump` + sha256, không chứa secret trong log; verify `pg_restore --list` đọc được; restore `scripts/sme/restore.mjs` vào DB sạch + đối chiếu số dòng/checksum.
- Migrator `apply` từ chối chạy nếu không có `--backup-confirmed`/backup file gần nhất thành công.
- **Seed:** system catalog types (owner, `tenant_id NULL`); 2 document-template system templates (owner, `tenant_id NULL`/scope SYSTEM như logic hiện có — kiểm tra V12.7); `tenant_modules` backfill; permissions module seed bởi app startup (`ModulePermissionSeeder`) không phải SQL migration (idempotent, chạy mọi môi trường); không seed dữ liệu tenant giả.
- **Rollback triển khai:** (1) trước migration: backup pre-migration; (2) nếu lỗi sau migrate: khôi phục từ backup hoặc chạy `--mode rollback --run` + giữ schema cũ; (3) không drop schema cũ; (4) app rollback = triển khai lại artifact cũ (V12 tables tồn tại thêm không phá app cũ vì app cũ đọc schema `tenant_*` riêng; nhưng app cũ cần `plugin_*` tables còn nguyên — ta giữ nguyên các bảng plugin_* nên rollback app khả thi trong cửa sổ QA).

## 3. Hệ quả

- **Tích cực:** 1 schema, 1 role runtime, 1 chuỗi migration; RLS fail-closed 100% bảng tenant (thay vì 2/10 module); bỏ provisioning schema/role/credential per (tenant, plugin); PU `pu-*` giữ nguyên giúp thay đổi code module tối thiểu; migration legacy có thể kiểm chứng và rollback.
- **Tiêu cực / lưu ý:** mất cô lập vật lý theo schema/role; module chung role `openerp_app` — bù bằng RLS + test kiến trúc; V12 migration lớn (108 bảng) cần chép chính xác từ 10 module (gồm trigger/index/constraint); test cũ về schema/tenant provisioning phải xóa/viết lại; việc tạo view `api_*_v` cần `security_invoker` PG16 (đã xác nhận baseline PG 16).

## 4. Liên kết

- [DES-DB-S22-001](../06_designs/db/01_DES-DB-S22-001_unified_schema_rls_legacy_migration.md) — chi tiết bảng/cột/index/RLS/view/migration/migrator/Entity Registry.
- [ADR-S22-002](./03_ADR-S22-002_module_structure_and_inprocess_boundaries.md) — bỏ `PluginDb*`, cross-module API; [DES-ARCH-S22-001](../06_designs/architecture/01_DES-ARCH-S22-001_modular_monolith_runtime.md) §3 — luồng tenant GUC.
- [DELIVERY-S22-001](./07_DELIVERY-S22-001_architect_delivery.md) — work package W2/W3.
