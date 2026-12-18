# DES-DB-S22-001 — Unified Schema, RLS Fail-Closed, PU/GUC, Entity Registry & Legacy Schema Migration

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | DES-DB-S22-001 / Thiết kế CSDL & Migration / Sprint 22 (`sprint_22_modular_monolith`) |
| Trạng thái / phiên bản / cập nhật | Draft — Self-reviewed / 1.0 / 2026-12-17 |
| Owner / reviewer | `sdlc-architect` / Chưa review độc lập; PM kiểm gate |
| Đầu vào | [ADR-S22-003](../../05_solutions/04_ADR-S22-003_unified_schema_rls_and_legacy_migration.md) 1.0; [ADR-S22-002](../../05_solutions/03_ADR-S22-002_module_structure_and_inprocess_boundaries.md) 1.0; [CONF-S22-001](../../04_confirmation/01_CONF-S22-001_sprint_22_scope_and_ac.md) 1.0; source `src/backend/src/main/resources/db/migration/V1.0.0…V11.x`, `V10.0.0__core_rls_tenant_isolation.sql`, `core/tenancy/**`, `core/security/TenantGucSupport.java`, `modules/plugin/{datasource,data}/**`, `plugins/*/migrations/**` (108 bảng), `plugins/persistence-spi/**` |
| Đọc trước / đọc tiếp | [DES-ARCH-S22-001](../architecture/01_DES-ARCH-S22-001_modular_monolith_runtime.md) → DES-DB-S22-001 → [DES-API-S22-001](../api/01_DES-API-S22-001_module_registry_and_module_api_contract.md) → [DES-UI-S22-001](../ui/01_DES-UI-S22-001_single_web_app_module_integration.md) → [DELIVERY-S22-001](../../05_solutions/07_DELIVERY-S22-001_architect_delivery.md) |

**Lịch sử phiên bản**

| Phiên bản | Ngày | Người thực hiện | Nội dung |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-17 | `sdlc-architect` | Soạn DDL V12, chính sách RLS, spec PU/GUC, Entity Registry, migrator legacy + bộ test PostgreSQL thật |

## 1. Nguyên tắc & baseline

- **Một schema `public`**, một bộ migration `classpath:db/migration`; 10 module dùng chung bảng Core còn lại (`tenants`, `users`, `permissions`, `roles`, `tenant_modules`, `module_outbox_events`, `sys_entity_registry`…).
- **Mọi bảng dữ liệu tenant** có `tenant_id UUID` + `ENABLE`/`FORCE` RLS + policy fail-closed; role runtime `openerp_app` (`NOSUPERUSER NOBYPASSRLS`, không sở hữu bảng/schema `public`) và mỗi transaction đặt `SET LOCAL ROLE openerp_app` + GUC `app.current_tenant_id`/`app.tenant_id` (`set_config(..., true)`).
- Baseline đã kiểm tra: 108 bảng module trong 10 schema tenant (`tenant_<id8>_<plugin>`): 104 bảng `tenant_id NOT NULL`, 4 bảng catalog (`catalog_types`, `catalog_items`, `catalog_item_edges`, `catalog_audit`) cho phép `tenant_id NULL` cho dòng hệ thống. RLS baseline chỉ có ở `inventory` (25 bảng? kiểm tra V1.0.1 inventory) + một số bảng `document-template`; vòng loop `V10.0.0` của Core loại trừ `plg_%` và `tenant_%`. Inventory hiện là 25 bảng, catalog 8, organization 5, employee 17, form 5, workflow 6, attendance 21, document-template 16, in-app-notification 2, office-webapp 3 → tổng 108.
- **Không tin tenant client gửi:** tenant luôn lấy từ token đã verify (hoặc public session token do server cấp); GUC transaction-local; module không tự truyền tenantId tùy ý từ body (service dùng `TenantContext.tenantId()`).

## 2. Role, function & quyền

### 2.1. Function helper (V12.0.0)

```sql
CREATE OR REPLACE FUNCTION public.op_is_system_tenant()
RETURNS boolean
LANGUAGE sql
STABLE
AS $$
  SELECT COALESCE(
    NULLIF(current_setting('app.current_tenant_id', true), ''),
    NULLIF(current_setting('app.tenant_id', true), '')
  ) = '00000000-0000-0000-0000-000000000001'
$$;
```

- `public.op_current_tenant()` (đã có từ V10.0.0) giữ nguyên: đọc `current_setting('app.current_tenant_id', true)` fallback `app.tenant_id`, trả `NULL` nếu rỗng/không phải UUID; thêm `REVOKE ALL ... FROM PUBLIC; GRANT EXECUTE ... TO openerp_app, openerp_job` (giữ grant hiện có, bổ sung nếu thiếu). Kiểm tra body thực tế khi implement: nếu function cũ trả lỗi cast khi GUC rỗng → bọc `NULLIF`/try cast; test fail-closed bắt buộc cover (`op_current_tenant()` trả NULL khi chưa set GUC).
- Role runtime: `openerp_app` giữ quyền `USAGE ON SCHEMA public`, `SELECT/INSERT/UPDATE/DELETE` trên bảng nghiệp vụ (GRANT thực hiện ở V12.11 cho mọi bảng module + `tenant_modules`, `module_outbox_events`; Core grants hiện có giữ). Không cấp `openerp_app` trên `legacy_migration_runs`; `REVOKE ALL ON public.legacy_migration_runs FROM PUBLIC, openerp_app`.
- Owner/migration role (biến `OPENERP_DB_MIGRATION_USER`/user `openerp` hoặc superuser trong container dev) chạy Flyway và `LegacySchemaMigrator`; KHÔNG dùng role này cho runtime web. `FORCE ROW LEVEL SECURITY` áp cả owner non-superuser; migration seed dòng `tenant_id NULL` chạy bằng superuser/owner có `BYPASSRLS` hoặc gọi `SET LOCAL app.current_tenant_id = system tenant` trước khi seed (khuyến nghị: migration seed chạy trước khi bật RLS ở V12.11, hoặc bật GUC system tenant; thứ tự V12.0→V12.10 tạo bảng trước, V12.11 mới bật RLS + seed system rows dùng `set_config('app.current_tenant_id', '00000000-0000-0000-0000-000000000001', true)` trong cùng transaction migration — superuser bypass RLS nên ghi được; với owner non-superuser cần GUC system tenant).
- `FORCE RLS` chỉ áp với role non-superuser/no-bypass; migration role trong compose là superuser `openerp` (giữ image init). Runtime env kết nối bằng `openerp_app` hoặc `openerp` + `SET LOCAL ROLE openerp_app` trong filter/PU resolver (`TenantGucSupport.applyRuntimeRoleIfAvailable`). **Bắt buộc test RLS dùng connection `openerp_app` trực tiếp (không superuser) để chứng minh fail-closed.**

## 3. Chính sách RLS

### 3.1. Bảng module `tenant_id NOT NULL` (104 bảng + `tenant_modules` + `module_outbox_events`)

```sql
ALTER TABLE public.<table> ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.<table> FORCE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS pol_<table>_tenant ON public.<table>;
CREATE POLICY pol_<table>_tenant ON public.<table>
  FOR ALL
  USING (tenant_id = public.op_current_tenant())
  WITH CHECK (tenant_id = public.op_current_tenant());
```

- Không GUC/GUC sai → `op_current_tenant()` NULL → `tenant_id = NULL` không thỏa → SELECT 0 dòng, INSERT/UPDATE/DELETE bị từ chối (`new row violates row-level security policy`).
- Bảng legacy trong `public` (ví dụ `plugin_*`, `tenant_plugins`, `plugin_catalog`, `plugin_versions`, `sys_*` Core allowlist) **không** thuộc phạm vi V12.11; giữ policy/allowlist hiện có. `V10.0.0` loop không đổi.

### 3.2. 4 bảng catalog nullable

```sql
-- SELECT: tenant thấy dòng của mình + dòng hệ thống
CREATE POLICY pol_catalog_types_tenant_select ON public.catalog_types
  FOR SELECT USING (tenant_id = public.op_current_tenant() OR tenant_id IS NULL);
-- Ghi: chỉ dòng của mình, hoặc dòng hệ thống khi GUC = system tenant
CREATE POLICY pol_catalog_types_tenant_write ON public.catalog_types
  FOR ALL
  USING (tenant_id = public.op_current_tenant() OR (tenant_id IS NULL AND public.op_is_system_tenant()))
  WITH CHECK (tenant_id = public.op_current_tenant() OR (tenant_id IS NULL AND public.op_is_system_tenant()));
```

Áp dụng tương tự `catalog_items`, `catalog_item_edges`, `catalog_audit` (`pol_<table>_tenant_select`, `pol_<table>_tenant_write`). Lưu ý PostgreSQL cho phép nhiều policy permissive cùng lệnh: `FOR ALL` + `FOR SELECT` cùng permissive OR với nhau; cụ thể `SELECT` thỏa một trong hai; `INSERT/UPDATE/DELETE` chỉ policy `FOR ALL`. Nếu `FOR ALL` cũng áp cho SELECT thì tenant vẫn thấy system row do `OR tenant_id IS NULL`? Trong `FOR ALL` điều kiện không có `tenant_id IS NULL` đơn thuần — chỉ có `(tenant_id IS NULL AND op_is_system_tenant())`; nên cần policy `FOR SELECT` riêng như trên; viết `FOR INSERT/UPDATE/DELETE` 3 policy hoặc dùng `FOR ALL` + `FOR SELECT` (permissive OR) — chọn `FOR ALL` write + `FOR SELECT` read (2 policy, tương thích PG).

- Platform admin quản trị dòng hệ thống qua `/api/v1/catalog/system/**` dưới GUC system tenant (`openerp.platform.module-admin`); tenant thường không thể INSERT/UPDATE/DELETE dòng `tenant_id IS NULL` (`WITH CHECK` false). Unique `uq_catalog_type_code UNIQUE NULLS NOT DISTINCT (tenant_id, code)` giữ nguyên.
- `document-template` bảng template/versions/data_sources có điều kiện `scope_level <> 'SYSTEM'`/`is_system_readonly` theo policy gốc của module: chuyển nguyên điều kiện đó vào policy V12.11 kèm `tenant_id = op_current_tenant()`; dòng SYSTEM (nếu lưu `tenant_id NULL`) dùng cùng mẫu nullable; nếu baseline lưu dòng SYSTEM với tenant_id cụ thể? Khi implement, chép đúng policy gốc của `plugins/document-template/migrations` và thêm `tenant_id = public.op_current_tenant()` vào `USING`/`WITH CHECK`; test đọc system template từ tenant thường và ghi bị chặn. Ghi chú: nếu baseline system template có `tenant_id = '00000000-0000-0000-0000-000000000001'` (system) → policy SELECT `tenant_id = op_current_tenant() OR tenant_id = '00000000-0000-0000-0000-000000000001'`; Developer xác nhận bằng test seed 2 system templates.

### 3.3. Bảng không RLS (vận hành)

| Bảng | Lý do | Quyền |
| :--- | :--- | :--- |
| `legacy_migration_runs` (+ `legacy_migration_run_tables` nếu tách, chọn gộp JSONB `details` để đơn giản) | Chỉ migrator/ops | `REVOKE ALL FROM PUBLIC, openerp_app`; owner/superuser |
| Bảng hệ thống Core (`tenants`, `users`, `roles`, `permissions`, `sys_entity_registry`, `platform_*`…) | Theo thiết kế Core hiện có | Giữ nguyên quyền/policy V10/V11 |

### 3.4. Invariant check trong V12.11 (DO block, raise exception nếu vi phạm)

```sql
DO $$
DECLARE bad text;
BEGIN
  SELECT string_agg(c.relname, ',') INTO bad
  FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace
  WHERE n.nspname = 'public' AND c.relkind = 'r'
    AND c.relname IN (<danh sách 108 bảng module + tenant_modules + module_outbox_events>)
    AND (NOT c.relrowsecurity OR NOT c.relforcerowsecurity
         OR NOT EXISTS (SELECT 1 FROM pg_policy p WHERE p.polrelid = c.oid));
  IF bad IS NOT NULL THEN RAISE EXCEPTION 'RLS invariant failed for: %', bad; END IF;
END $$;
```

- Danh sách 108 bảng viết tường minh trong migration (sinh từ `plugins/*/migrations`); thêm check thứ hai quét `information_schema.columns`: mọi bảng `public` có cột `tenant_id` (trừ allowlist Core/policy đã duyệt) phải có RLS; nếu phát sinh bảng mới chưa phân loại → migration fail (buộc phân loại khi thêm module).
- Allowlist Core không RLS: `tenants`, `users`, `user_*`, `roles`, `permissions`, `role_permissions`, `user_roles`, `sessions`, `refresh_tokens`, `platform_*`, `tenant_plugins`, `plugin_catalog`, `plugin_versions`, `plugin_public_sessions`, `plugin_db_*`, `plugin_cross_plugin_*`, `plugin_outbox_*`, `sys_entity_registry`, `flyway_schema_history`, `legacy_migration_runs`… Developer chụp danh sách bảng thực tế có `tenant_id` trong Core migrations V1–V11 và phân loại tường minh trong một comment/array của V12.11; bảng tenant Core đã có RLS từ V10.0.0 giữ nguyên.

## 4. Persistence Unit `pu-*`, GUC & Entity Registry

### 4.1. Cấu hình 10 PU

| Property | Giá trị |
| :--- | :--- |
| `quarkus.hibernate-orm."pu-<key>".datasource` | `<default>` |
| `quarkus.hibernate-orm."pu-<key>".multitenant` | `DATABASE` |
| `quarkus.hibernate-orm."pu-<key>".packages` | package entity (§2.2 DES-ARCH) |
| `quarkus.hibernate-orm."pu-<key>".database.generation` | `none` |
| Resolver tenant | `com.vn9melody.openerp.core.tenancy.<X>PuSchemaTenantResolver` (giữ class, sửa thân) |
| Resolver connection | `com.vn9melody.openerp.core.tenancy.<X>PuSchemaConnectionResolver` (giữ class, sửa thân) |

`TenantSchemaResolver` (Core):
- `resolve(UUID tenantId, String moduleKey)`: validate `tenantId != null`, `moduleKey` khớp `^[a-z0-9][a-z0-9-]{0,62}$`; trả `"public"`. Không truy DB (`tenant_plugins`, `information_schema`, `sys_entity_registry`). Bỏ hẳn `PluginDescriptorRegistry`/schema pattern.
- `resolveAuthenticated(String moduleKey)`: lấy tenant từ `TenantJpaContext.currentTenantId()` trước, sau `TenantContextBridge`/`TenantRequestContext`; nếu null → ném `SchemaResolutionException` (fail-closed). Không fallback system/tenant mặc định.
- `parseTenant(String raw)` giữ cho test/legacy đơn giản: chấp nhận UUID; không yêu cầu `|plugin`.
- Xóa `resolveComposite` hoặc để alias nội bộ nếu test cũ còn; tốt nhất xóa và sửa test.

`TenantSchemaConnectionProvider` (thay `AbstractPuSchemaConnectionProvider`/connection resolver):
- Khi Hibernate mở connection cho PU (lazy, trong JTA transaction):
  1. `tenantId` lấy từ resolver tenant của PU đó (Hibernate truyền `TenantIdentifier` hoặc provider đọc `TenantJpaContext`); nếu null → ném `SQLException`/`SchemaResolutionException` (không mượn connection).
  2. Lấy connection từ datasource mặc định (`AgroalDataSource`/`DataSource`).
  3. Kiểm tra `connection.getAutoCommit() == false` và transaction đang hoạt động (nếu autocommit true → đóng, ném lỗi “Tenant-scoped connection requires active JTA transaction” — fail-closed; test bắt buộc).
  4. `TenantGucSupport.applyTenant(connection, tenantId)` (`SELECT set_config('app.current_tenant_id', ?, true), set_config('app.tenant_id', ?, true)`); `TenantGucSupport.applyRuntimeRoleIfAvailable(connection)` (`SET LOCAL ROLE openerp_app` nếu role tồn tại + current_user là member/superuser; nếu không phải superuser/member và role đã set sẵn từ filter → bỏ qua).
  5. Trả connection; `closeConnection` trả về pool (transaction local GUC tự hết khi commit/rollback).
- Yêu cầu mọi truy cập PU `pu-*` và Core entity tenant-scoped nằm trong JTA transaction (`@Transactional` hoặc `QuarkusTransaction`/`TenantGucTransaction`); endpoint read-only cũng cần `@Transactional` (kiểm tra resource hiện có; nếu thiếu thêm `@Transactional`).
- `TenantGucTransaction.execute(tenantId, work)` mở rộng: bind `TenantJpaContext.currentTenantId` (ThreadLocal có try/finally) + begin transaction + set GUC + role + commit/rollback; dùng cho job, public port, platform-admin tenant operations, test helper. Không lưu tenant toàn cục ngoài thời hạn call.
- `supportsAggressiveRelease()` trả `false`; `isUnwrappableAs` giữ.

### 4.2. Entity Registry

```sql
ALTER TABLE public.sys_entity_registry ADD COLUMN IF NOT EXISTS module_key VARCHAR(100);
UPDATE public.sys_entity_registry SET module_key = plugin_id WHERE module_key IS NULL;
ALTER TABLE public.sys_entity_registry ALTER COLUMN module_key SET NOT NULL;
CREATE UNIQUE INDEX IF NOT EXISTS uq_module_entity ON public.sys_entity_registry (module_key, entity_name);
```

- `@RegisterEntity`: `String moduleKey(); String table(); String schema() default "public"; String[] fields() default {}; String[] publicFields() default {}; String[] relations() default {}; String repositorySignature() default "";` (bỏ `pluginId`, `schemaPattern`; thêm `@Deprecated` alias `pluginId()` không bắt buộc — chọn xóa hẳn vì sửa 108 entity cơ học bằng script/PR).
- `EntityRegistryService`: đọc annotation mới, upsert `module_key = moduleKey`, `plugin_id = moduleKey` (cột cũ giữ đồng bộ cho consumer hiện tại), `schema_definition` JSON `{schema:"public", module_key, fields, public_fields, relations, repository_signature}`; xóa `schema_pattern` khỏi JSON; bỏ phụ thuộc `TenantSchemaRegistryValidator`. `lookup` nhận `module:<key>.<Entity>`, `core.<Entity>`, alias `plugin:<key>.<Entity>`.
- 10 module + Core: mọi `@Entity` có `@RegisterEntity(moduleKey=..., table=..., fields=...)`; script rà soát test kiến trúc đếm `@Entity` == `@RegisterEntity` (bỏ qua entity nhúng `@Embeddable`).

## 5. Migration V12 (một nguồn `db/migration`)

| File | Nội dung | Ghi chú thực thi |
| :--- | :--- | :--- |
| `V12.0.0__unified_schema_foundation.sql` | `tenant_modules`, `legacy_migration_runs`, `module_outbox_events`; `op_is_system_tenant()`; `sys_entity_registry.module_key`; index | Không seed tenant_modules ở đây |
| `V12.1.0__catalog_module_schema.sql` | 8 bảng `catalog_*` (từ `plugins/catalog/migrations`, giữ index/constraint/unique); seed system catalog types `tenant_id NULL ON CONFLICT DO NOTHING` | Dựng bảng ở `public`, không `CREATE SCHEMA` |
| `V12.2.0__organization_module_schema.sql` | 5 bảng `plg_organization_*` | |
| `V12.3.0__employee_module_schema.sql` | 17 bảng `plg_employee_*` | |
| `V12.4.0__form_module_schema.sql` | 5 bảng `plg_form_*` | |
| `V12.5.0__workflow_module_schema.sql` | 6 bảng `plg_workflow_*` | |
| `V12.6.0__attendance_module_schema.sql` | 21 bảng `plg_attendance_*` | |
| `V12.7.0__document_template_module_schema.sql` | 16 bảng `plg_doctpl_*`; seed 2 system template (theo V1.0.1 gốc) | Ghi chú policy SYSTEM |
| `V12.8.0__in_app_notification_module_schema.sql` | 2 bảng `plg_in_app_notification_*` | |
| `V12.9.0__office_webapp_module_schema.sql` | 3 bảng `plg_office_*` | |
| `V12.10.0__inventory_module_schema.sql` | 25 bảng `inventory`/`plg_inventory` theo migration gốc; trigger bất biến + guard negative stock + seed rỗng (giữ V1.0.4/V1.0.5); **không** tạo view `api_inventory_*` ở đây | Gộp V1.0.0–V1.0.5 |
| `V12.11.0__module_rls_and_grants.sql` | Ưu tiên cuối: loop bật RLS+policy cho 108 bảng + 2 bảng mới; policy nullable 4 bảng catalog (+ policy SYSTEM document-template); fail nếu thiếu; GRANT `openerp_app`; tạo view `api_*_v`; `REVOKE` trên `legacy_migration_runs` | Chạy sau khi seed |
| `V12.12.0__tenant_modules_backfill.sql` | Backfill từ `tenant_plugins` cho tenant `id <> system tenant`; 10 row/tenant; legacy ACTIVE→ACTIVE, legacy tồn tại khác→INACTIVE, không legacy→ACTIVE (`source='DEFAULT'`, `enabled_at=now()`); `ON CONFLICT (tenant_id, module_key) DO NOTHING` | Không đụng `tenant_plugins` |

- **Bảng gộp:** tên bảng giữ nguyên tên hiện tại trong `plugins/*/migrations` (ví dụ `catalog_types`, `plg_organization_departments`, `inventory` tables `plg_inventory_*`/`inventory_*` đúng file gốc) — không đổi tên để giảm rủi ro; chỉ bỏ schema prefix. Developer sao chép từng file migration module, nối tuần tự theo version, bỏ `CREATE SCHEMA`/`SET search_path` (thay bằng `SET search_path = public;` trong file hoặc định danh đủ `public.<table>`), giữ trigger function trong `public`.
- **Flyway checksum:** không sửa file V1–V11 đã áp; V12 file mới. Test `@QuarkusTest` chạy Flyway trên DB `openerp_test` từ DB rỗng (drop/create hoặc schema clean do script QA), không H2.
- **Trigger inventory:** function/trigger tạo trong `public`; trigger tham chiếu tên bảng không schema → resolve theo `public` (kiểm tra `search_path`). Test negative stock trigger sau copy.

## 6. DDL bảng mới (V12.0.0)

```sql
CREATE TABLE IF NOT EXISTS public.legacy_migration_runs (
    run_id UUID PRIMARY KEY,
    mode VARCHAR(16) NOT NULL CHECK (mode IN ('dry-run', 'apply', 'verify', 'rollback')),
    status VARCHAR(16) NOT NULL CHECK (status IN ('RUNNING', 'OK', 'FAILED', 'ROLLED_BACK')),
    started_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    finished_at TIMESTAMPTZ,
    tenant_filter UUID,
    module_filter VARCHAR(100),
    backup_ref TEXT,
    summary JSONB NOT NULL DEFAULT '{}'::jsonb,
    details JSONB NOT NULL DEFAULT '{}'::jsonb,
    error_code VARCHAR(100),
    error_message TEXT
);
COMMENT ON TABLE public.legacy_migration_runs IS 'Ops/migration only; no RLS, revoked from openerp_app';

CREATE TABLE IF NOT EXISTS public.module_outbox_events (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES public.tenants(id) ON DELETE CASCADE,
    event_id UUID NOT NULL,
    event_type VARCHAR(150) NOT NULL,
    source_module VARCHAR(100) NOT NULL,
    aggregate_type VARCHAR(100),
    aggregate_id VARCHAR(200),
    payload JSONB NOT NULL DEFAULT '{}'::jsonb,
    status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    attempts INT NOT NULL DEFAULT 0,
    available_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_error_code VARCHAR(100),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    processed_at TIMESTAMPTZ,
    CONSTRAINT uq_module_outbox_event UNIQUE (tenant_id, event_id),
    CONSTRAINT chk_module_outbox_status CHECK (status IN ('PENDING', 'DELIVERED', 'FAILED', 'SKIPPED'))
);
CREATE INDEX IF NOT EXISTS idx_module_outbox_due
  ON public.module_outbox_events (status, available_at) WHERE status = 'PENDING';
CREATE INDEX IF NOT EXISTS idx_module_outbox_tenant_created
  ON public.module_outbox_events (tenant_id, created_at);
```

- `tenant_modules` DDL đầy đủ như [ADR-S22-003 §2.5](../../05_solutions/04_ADR-S22-003_unified_schema_rls_and_legacy_migration.md#25-bảng-tenant_modules) (id, tenant_id FK, module_key, status, source, enabled_at/disabled_at, enabled_by/disabled_by, row_version, created_at, updated_at, uq_tenant_modules, chk status/source, idx tenant/status). RLS + policy §3.1.
- `TenantModule` entity Core map bảng; `row_version` tăng qua service khi đổi trạng thái (hoặc `@Version` — chọn `@Version` int; client gửi `expected_version` cho optimistic concurrency, lệch → 409 `MODULE_STATUS_CONFLICT`).

## 7. View đọc cross-module `api_*_v`

Tạo trong V12.11 với `security_barrier = true, security_invoker = true`; predicate `tenant_id = public.op_current_tenant()`; `GRANT SELECT ... TO openerp_app`.

| View | Nguồn | Cột công bố (chọn từ entity/fields publicFields hiện có; Developer đối chiếu baseline entity) |
| :--- | :--- | :--- |
| `api_catalog_type_v` | `catalog_types` | `id, tenant_id, code, name, description, status, created_at, updated_at` |
| `api_catalog_item_v` | `catalog_items` | `id, tenant_id, type_id, code, name, status, parent_id, created_at, updated_at` (nếu tên cột khác trong migration gốc → giữ đúng tên cột gốc) |
| `api_employee_identity_v` | `plg_employee_employees` | `id, tenant_id, employee_code, full_name, email, phone, status` |
| `api_employee_assignment_v` | `plg_employee_assignments` | `id, tenant_id, employee_id, department_id, branch_id, position_id, start_date, end_date` |
| `api_employee_profile_v` | `plg_employee_profiles` | `id, tenant_id, employee_id, ...` theo cột thực tế của bảng profile |
| `api_form_response_v` | `plg_form_responses` | `id, tenant_id, form_id, form_version_id, status, submitted_at, submitted_by` |
| `api_form_file_v` | `plg_form_files` | `id, tenant_id, response_id, field_key, storage_key, mime_type, size_bytes` |
| `api_org_branch_v` | `plg_organization_branches` | `id, tenant_id, code, name, parent_id, status` |
| `api_org_department_v` | `plg_organization_departments` | `id, tenant_id, code, name, branch_id, parent_id, status` |
| `api_workflow_instance_v` | `plg_workflow_instances` | `id, tenant_id, definition_id, entity_type, entity_id, status, current_step_id, created_at` |
| `api_inventory_balance_v` | bảng tồn kho (theo migration inventory) | cột public của balance (id, tenant_id, warehouse_id, item_id, qty, updated_at) |
| `api_inventory_stock_v` | tương ứng | theo view gốc nếu có |

- Cột phải khớp **tên cột thực tế** trong migration gốc — bảng trên là contract tối thiểu; Developer xác nhận tên cột bằng migration file và ghi chú vào commit/PR. Không dùng `SELECT *` trong view (để ổn định contract).
- `core_read.*`/`op_plugin_tenant()`/`plugin_db_role_binding` cũ: giữ object lịch sử, không grant thêm, không runtime dùng.

## 8. Backup, rollback, seed

- **Backup trước migration:** `node scripts/sme/backup.mjs` → `docker compose exec -T postgres-primary pg_dump -U "$POSTGRES_USER" -d "$POSTGRES_DB" -Fc` > `backups/openerp-<UTC timestamp>.dump`; ghi `backups/openerp-<ts>.dump.sha256`; chạy `pg_restore --list` trong container để xác nhận đọc được; không log password.
- **Restore:** `node scripts/sme/restore.mjs backups/<file>.dump --yes` → chặn nếu DB đích còn kết nối/sự kiện hoặc không rỗng (trừ `--force`); restore `pg_restore --clean --if-exists --no-owner`; chạy `doctor` sau.
- **Seed:** V12.1 system catalog types; V12.7 2 system template; V12.12 tenant_modules backfill; permission seed bởi `ModulePermissionSeeder` startup (không SQL). Không seed tenant/dữ liệu giả.
- **Rollback:** khôi phục backup (chính) hoặc `LegacySchemaMigrator --mode rollback --run <run_id>` xóa các row đã copy có trong `details` (test chứng minh). Không drop schema legacy; không drop bảng V12 (app rollback trong cửa sổ QA = triển khai artifact cũ, bảng thêm không ảnh hưởng app cũ; `tenant_*` giữ nguyên).

## 9. Công cụ migrate dữ liệu legacy

### 9.1. Thành phần & CLI

- `com.vn9melody.openerp.tools.legacy.LegacySchemaMigrator` (`main(String[])`), `LegacySchemaMigrationReport` (record JSON output), `LegacySchemaMigrationException` (mã lỗi). JDBC thuần (`java.sql.*`), chỉ dùng dependency có sẵn `org.postgresql:postgresql` (Quarkus JDBC PG) + Jackson (có sẵn) để ghi JSON report; **không** thêm thư viện CLI.
- Chạy từ fast-jar: `java -cp "quarkus-app/quarkus-run.jar;quarkus-app/lib/main/*;quarkus-app/app/*" com.vn9melody.openerp.tools.legacy.LegacySchemaMigrator --mode dry-run --jdbc-url jdbc:postgresql://localhost:5432/openerp --user openerp --password ...`. Trong container: `docker compose run --rm --entrypoint java backend -cp '/app/lib/main/*:/app/app/*:/app/quarkus-run.jar' com.vn9melody.openerp.tools.legacy.LegacySchemaMigrator`. Wrapper Node `scripts/sme/migrate-legacy-schema.mjs` (dùng `node:child_process` + `docker compose run` nếu chạy container mode hoặc `java` nếu `--local`), flags: `--mode dry-run|apply|verify|rollback`, `--tenant <uuid>`, `--module <key>`, `--backup-confirmed <dump path>`, `--run <run_id>` (rollback), `--report-out <path>`, `--jdbc-url`, `--user`; password đọc env `OPENERP_MIGRATION_DB_PASSWORD`/prompt không echo; tự gọi `scripts/sme/backup.mjs` trước `apply` nếu chưa có backup.
- Report JSON: `{run_id, mode, status, error_code, started_at, finished_at, tenants:[{tenant_id, modules:[{module_key, source_schema, tables:[{table, source_rows, target_rows_existing, inserted, skipped_existing, source_checksum, target_checksum, status}]}]}], warnings:[...]}` — **chỉ metadata/count/checksum**, không row values/PII.

### 9.2. Thuật toán chi tiết (đúng thứ tự)

1. **Preflight:** kết nối bằng migration role (từ chối nếu `current_user` map sang `openerp_app`? kiểm tra `current_user = 'openerp_app'` → `LEGACY_MIGRATION_FORBIDDEN_ROLE`); kiểm tra bảng đích tồn tại (V12 đã chạy): nếu thiếu `tenant_modules`/`module_outbox_events`/108 bảng → `LEGACY_MIGRATION_TARGET_NOT_READY`; `SELECT pg_advisory_lock(hashtext('openerp_legacy_schema_migration'))` (finally unlock); insert `legacy_migration_runs` RUNNING bằng connection riêng (autocommit) để giữ lịch sử dù rollback.
2. **Đọc ledger:** `SELECT tenant_id, plugin_key, status, storage_schema FROM public.tenant_plugins WHERE storage_schema IS NOT NULL AND storage_schema <> '' ORDER BY tenant_id, plugin_key`; áp filter `--tenant/--module`; `tenant_plugins` thiếu (DB chưa từng plugin) → report rỗng OK.
3. **Validate fail-closed (gom mọi lỗi, dừng trước khi copy):**
   - `plugin_key` chuẩn hóa theo mapping legacy: ledger `plugin_key` phải thuộc 10 key module (nếu ledger chứa key khác không có schema → cảnh báo; có schema → `LEGACY_MIGRATION_UNKNOWN_PLUGIN`). Lưu ý mapping tên: `organization-plugin`→`org-structure`, `notification-plugin`→`in-app-notification`, `doctpl`/`document-template`, `office`/`office-webapp`, `inventory` — **quyết định:** `storage_schema` dạng `tenant_<id8>_<plugin>` dùng tên plugin thư mục gốc (`organization`, `employee`, `form`, `workflow`, `attendance`, `document-template`/`doctpl`, `notification`, `office`, `inventory`, `catalog`); parser lấy phần sau `id8_` và map bằng bảng cố định `LEGACY_PLUGIN_TO_MODULE_KEY` khai báo tường minh trong `ModuleKey` (gồm mọi tên legacy đã thấy trong migrations/docs), tên lạ → lỗi. `plugin_key` trong ledger dùng để chọn module (không đoán từ tên schema); đối chiếu `moduleKey(plugin_key)` == module suy từ hậu tố schema; lệch → `LEGACY_MIGRATION_SCHEMA_CONFLICT` (fail-closed).
   - Trùng `storage_schema` giữa 2 `(tenant_id, plugin_key)` khác nhau → `LEGACY_MIGRATION_SCHEMA_CONFLICT`.
   - Quét `information_schema.schemata` tên khớp `^tenant_[0-9a-f]{8}_.+`: schema không có trong ledger → `LEGACY_MIGRATION_ORPHAN_SCHEMA`.
   - Schema trong ledger không tồn tại → warning `SKIPPED_MISSING_SCHEMA`.
   - Bảng nguồn không thuộc danh sách bảng module đích → `LEGACY_MIGRATION_UNKNOWN_TABLE`.
   - Cột nguồn không tồn tại ở bảng đích → `LEGACY_MIGRATION_COLUMN_MISMATCH`; cột đích thiếu ở nguồn dùng default/null cho phép: chỉ copy cột giao (`<cột chung>`), cột đích NOT NULL không default và thiếu ở nguồn → `LEGACY_MIGRATION_COLUMN_MISMATCH`.
   - `tenant_id` dòng: khác `$tenantId` → `LEGACY_MIGRATION_TENANT_MISMATCH`; NULL ở bảng non-nullable → `LEGACY_MIGRATION_NULL_TENANT`; NULL ở 4 bảng catalog → cho phép (system row, copy `ON CONFLICT DO NOTHING`).
   - Đọc danh sách bảng/cột target từ `information_schema`/`pg_attribute`; không hardcode DDL.
4. **Thứ tự bảng:** trong mỗi module, topological sort theo FK `pg_constraint` của target (chỉ cạnh nội module; nếu có FK cross-module trong target → cảnh báo vì module không FK chéo; copy module theo thứ tự `ModuleKey` cố định: catalog, org-structure, employee, form, workflow, attendance, document-template, in-app-notification, office-webapp, inventory). Trong cùng module, bảng cha trước con.
5. **Dry-run:** không ghi DB (trừ run row); với mỗi (tenant, module, table): `source_rows`; `target_rows` hiện có; `checksum` nguồn/target trên tập id (định nghĩa dưới); số id đã tồn tại khác nội dung (`conflict_diff_count`); `inserted_estimate`; lỗi validate → status FAILED, error_code, exit != 0.
   - **Checksum:** xác định PK cột qua `pg_index` (`indisprimary`); nếu không có PK → lỗi `LEGACY_MIGRATION_NO_PRIMARY_KEY`. `md5(string_agg(<pk_expr> || ':' || md5(row_to_json(t)::text), '|' ORDER BY <pk_cols>))`. `row_to_json` có thể chứa timestamp format phụ thuộc timezone: set `TimeZone='UTC'` trong session cho cả 2 kết nối; `row_to_json` trên nguồn schema và đích public cùng cột thứ tự (SELECT cột chung theo thứ tự ordinal của target) — checksum tính trên `row_to_json` của subquery chỉ chọn cột chung để hai phía so sánh được.
6. **Apply:** bắt buộc `--backup-confirmed <file>` tồn tại và đọc được (wrapper tạo); kiểm lại preflight nhanh; với mỗi (tenant, module): mở connection riêng autocommit=false (connection migrator, không RLS), với mỗi bảng trong 1 transaction (có thể gộp cả module; chọn **từng bảng 1 transaction** để cô lập lỗi, cập nhật `details` sau mỗi bảng để rollback được):
   - Conflict content: `SELECT id, md5(row_to_json(x)::text) FROM public.<table> x JOIN <schema>.<table> s USING (<pk>)` → nếu có id tồn tại mà md5 khác → rollback, `LEGACY_MIGRATION_CONFLICT_DIFF`.
   - `INSERT INTO public.<table> (<cột chung>) SELECT <cột chung> FROM <schema>.<table> ON CONFLICT (<pk>) DO NOTHING`; nếu bảng không có unique/PK constraint phù hợp → dùng `WHERE NOT EXISTS (SELECT 1 FROM public.<table> t WHERE t.<pk> = s.<pk>)` (chọn theo constraint thực tế; UUID PK luôn có).
   - Sequence: bảng có cột serial/identity (`pg_get_serial_sequence`) → sau insert `SELECT setval(seq, COALESCE((SELECT max(col) FROM public.<table>), 0) + 1, false)`.
   - Trigger target: không dùng `session_replication_role=replica`; nếu trigger chặn dữ liệu lịch sử → rollback + `LEGACY_MIGRATION_TRIGGER_REJECTED` ghi tên bảng/trigger (xử lý riêng nếu xảy ra trong test).
   - Verify ngay: count target trên tập id nguồn == `source_rows`; checksum target trên tập id nguồn == checksum nguồn; FK orphan: với mọi FK trong target (bảng module) kiểm `SELECT count(*) FROM public.<child> c WHERE c.tenant_id = $1 AND NOT EXISTS (SELECT 1 FROM public.<parent> p WHERE p.<pk> = c.<fk>)` (trong module; FK cross-module nếu có báo warning/fail) == 0; lệch → rollback + `LEGACY_MIGRATION_VERIFY_FAILED`.
   - Commit; ghi `details` bảng (inserted count, skipped_existing, checksum) bằng connection run log (autocommit). Lỗi bất kỳ → rollback transaction bảng đó, dừng run FAILED, các bảng trước đã commit vẫn khớp nguồn và chạy lại apply idempotent hoàn tất.
7. **Idempotent:** chạy lại apply → id tồn tại khớp nội dung bị bỏ qua (`ON CONFLICT DO NOTHING`/`NOT EXISTS`), checksum verify vẫn Pass; không ghi đè/sửa dòng legacy (kết nối nguồn chỉ SELECT; set `connection.setReadOnly(true)` cho câu SELECT nguồn nếu driver cho phép; không cần transaction read-only toàn cục).
8. **Verify:** mode chỉ đọc: chạy lại step 2–5 (counts/checksum/conflict/FK orphan) cho mọi ledger; exit 0 chỉ khi mọi bảng OK; ghi run VERIFY.
9. **Rollback:** `--mode rollback --run <run_id>`: đọc `details` các bảng đã inserted; kiểm rows target id đó còn tồn tại; xóa theo thứ tự con→cha (`DELETE FROM public.<table> WHERE <pk> = ANY(?)` trong transaction/bảng; chỉ xóa id đã copy từ run đó, không xóa dòng có sẵn trước; nếu dòng bị sửa sau migrate → dừng `LEGACY_MIGRATION_ROLLBACK_CONFLICT`); ghi run ROLLED_BACK. Thao tác phải chạy trước khi người dùng dùng app (deployment guide nêu rõ). Không drop schema nguồn.

### 9.3. Test PostgreSQL thật (bắt buộc, không H2)

| Test | Kịch bản | Kỳ vọng |
| :--- | :--- | :--- |
| `LegacySchemaMigratorTest` (JUnit 5, DB `openerp_test`, `@QuarkusTest` hoặc JUnit thuần + datasource config; tạo schema legacy + ledger trong `@BeforeEach`, dọn sau) | dry-run 2 tenant × module catalog+inventory từ fixture DDL tối thiểu | Không ghi target; report counts/checksum khớp; exit OK |
| cùng test | apply với backup-confirmed giả (file tạm) | Copy đủ rows giữ nguyên UUID/timestamp/tenant_id; dòng catalog `tenant_id NULL` copy `ON CONFLICT DO NOTHING`; verify PASS; chạy lại apply lần 2 → inserted=0, skipped=source rows, verify PASS |
| cùng test | trùng schema khác tenant; 2 tenant cùng `id8` (`aaaaaaaa-1111-…`, `aaaaaaaa-2222-…`) nhưng khác storage_schema hợp lệ | Trường hợp trùng schema fail `SCHEMA_CONFLICT`; 2 tenant cùng id8 nhưng ledger schema khác nhau → copy theo ledger đúng tenant, không trộn |
| cùng test | schema mồ côi; bảng lạ; cột lệch; tenant_id mismatch; NULL tenant bảng thường | Mã lỗi tương ứng, không copy gì (hoặc rollback bảng lỗi) |
| cùng test | conflict id tồn tại khác nội dung | `CONFLICT_DIFF`, rollback bảng đó, không ghi đè |
| cùng test | rollback run | Chỉ dòng run bị xóa; dòng pre-existing còn; rollback lần 2 không lỗi |
| `UnifiedSchemaRlsTest` | sau V12: dùng datasource role `openerp_app` (connection riêng user/pass env test): không set GUC → SELECT mọi bảng module = 0 row; INSERT bị từ chối; set GUC tenant A → chỉ thấy row A, INSERT tenant B trong GUC A bị từ chối; bảng catalog nullable: tenant thường SELECT thấy system row, INSERT/UPDATE dòng NULL bị từ chối; GUC system tenant (user platform) UPDATE system row OK; platform admin qua service đổi `tenant_modules` tenant B khi GUC B; `tenant_modules` tenant A không thấy B | Pass 100%; thêm test PU resolution: gọi repository `pu-inventory` không transaction → lỗi; trong `TenantGucTransaction` tenant A → chỉ dữ liệu A |
| `ModuleBoundaryArchitectureTest` (Jandex) | Không import entity/repository/service/internal module khác; mọi package module thuộc map ModuleRegistry; mọi `@Entity` có `@RegisterEntity` moduleKey hợp lệ | Pass |

Test dùng Redis thật (session/cache) như baseline; không mock repo cho luồng chính; không thêm H2.

## 10. Truy vết AC → DES-DB

| AC | Phần thiết kế |
| :--- | :--- |
| AC-S22-03 | §1, §3, §4 (1 schema, 1 migration V12, GUC/RLS fail-closed, 1 role runtime, PU giữ) |
| AC-S22-01 | §4.1, §5 (V12 chạy trong 1 backend artifact) |
| AC-S22-04 | §6 `tenant_modules` + RLS; DES-API |
| AC-S22-06 | §6 `module_outbox_events`; §7 views |
| AC-S22-07 | §8 backup/restore; backend self-contained |
| AC-S22-09 | §3.4 invariant, §9.3 test RLS/migrator trên PostgreSQL thật |

## 11. Liên kết

- [ADR-S22-003](../../05_solutions/04_ADR-S22-003_unified_schema_rls_and_legacy_migration.md) · [DES-ARCH-S22-001](../architecture/01_DES-ARCH-S22-001_modular_monolith_runtime.md) · [DES-API-S22-001](../api/01_DES-API-S22-001_module_registry_and_module_api_contract.md) · [DELIVERY-S22-001](../../05_solutions/07_DELIVERY-S22-001_architect_delivery.md)
