# Thiết Kế CSDL — RLS, `TenantBaseEntity`, Tenant GUC và Datasource

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | DES-DB-S19-001 / Design (Database) / Sprint 19 (`sprint_19_platform_hardening`) |
| Trạng thái / phiên bản / cập nhật | Implementation Baseline (Self-reviewed) / 1.0 / 2026-12-06 |
| Owner / reviewer | `sdlc-architect` / Reviewer kỹ thuật + DBA/DevOps chưa review; phụ thuộc `CONF-S19-001` |
| Đầu vào | [ADR-S19-001](../../05_solutions/03_ADR-S19-001_rls_session_tenant_guc.md); [ADR-S19-002](../../05_solutions/04_ADR-S19-002_read_write_datasource_pgbouncer.md); [CONF-S19-001](../../04_confirmation/01_CONF-S19-001_sprint_19_scope_and_ac.md) AC-S19-01..08; baseline `e6be3e9d` |
| Đọc trước / đọc tiếp | [ADR-S19-001](../../05_solutions/03_ADR-S19-001_rls_session_tenant_guc.md) / [DES-ARCH-S19-001](../architecture/01_DES-ARCH-S19-001_tranche_1_runtime_and_dataflow.md) · [DES-API-S19-001](../api/01_DES-API-S19-001_error_code_enum_contract.md) |

> [!IMPORTANT]
> **Lịch sử 0.1 — Draft (Provisional), không phải Design ready.** Danh mục bảng cuối cùng phụ thuộc Q4; role/credential và migration production phụ thuộc Q5 + DevOps. Tài liệu không dùng để mở code. SQL trong tài liệu là **ví dụ minh họa**, không phải script chạy được nguyên trạng.

> Implementation baseline: [IMP-S19-001](../../05_solutions/07_IMPLEMENTATION_BASELINE-S19-001.md)
> Bản 1.0 chuyển theo owner direction 2026-12-06; các mục "điều kiện chuyển Accepted"/"gate" bên dưới giữ làm lịch sử 0.1; reviewer độc lập vẫn Pending.

> [!NOTE]
> Nhãn: **Đã triển khai** = có trong migration/source baseline; **Đề xuất** = chưa có; **Chưa kiểm chứng** = cần audit/đo. Inventory dưới đây là **sơ bộ từ các migration chính**, chưa quét đủ toàn bộ 35+ file migration; quy trình audit đầy đủ ở Mục 2.3.

## 1. Mục đích và phạm vi

Tài liệu chốt contract CSDL cho Tranche 1:

1. Phân loại bảng tenant-scoped / platform-global / ngoại lệ;
2. `TenantBaseEntity` và quy tắc entity;
3. Role, grant, hàm tenant và policy RLS;
4. Tenant GUC cho HTTP, gRPC, background job, platform exception;
5. Thứ tự migration, backfill, backup/rollback;
6. Datasource read/write, PgBouncer và test matrix.

Ngoài phạm vi: Database-per-Tenant (FEAT-56), thay đổi mô hình schema/role plugin hiện tại (FEAT-56), outbox (FEAT-58).

## 2. Phân loại bảng và entity

### 2.1. Tiêu chí phân loại

| Loại | Tiêu chí | Cách bảo vệ |
| :--- | :--- | :--- |
| **T1 — Tenant-scoped** | Dữ liệu thuộc đúng một tenant; có `tenant_id NOT NULL` | RLS + policy tenant; entity kế thừa `TenantBaseEntity` |
| **T2 — Tenant-scoped, cột nullable** | `tenant_id` nullable cho dòng hệ thống/dùng chung | Policy đọc `tenant_id = GUC OR tenant_id IS NULL`; ghi chỉ `tenant_id = GUC` |
| **T3 — Tenant-scoped gián tiếp** | Không có `tenant_id`, liên kết qua bảng T1 (ví dụ `role_permissions` qua `roles`) | Policy `EXISTS` hoặc whitelist có lý do; cần đo hiệu năng |
| **T4 — Platform-global** | Không thuộc tenant hoặc là metadata platform | Không RLS tenant; RBAC platform + audit; role platform riêng nếu cần |
| **T5 — Ngoại lệ cross-tenant** | Job có tên đọc/ghi nhiều tenant (event hub) | Whitelist; role `openerp_job` có `BYPASSRLS`; audit |

### 2.2. Inventory sơ bộ (Đã kiểm chứng từ migration chính)

| Bảng | Migration | `tenant_id` | Loại | Ghi chú |
| :--- | :--- | :--- | :--- | :--- |
| `tenants` | V1.0.0 | Không (PK `id`) | T4 | Tenant endpoints đọc theo PK từ token; list chỉ platform |
| `users` | V1.0.0 | Không | T4 | Identity toàn cục; một người thuộc nhiều tenant |
| `user_credentials` | V1.0.0 | Không | T4 | Identity |
| `user_two_factor` | V1.0.0 | Không | T4 | Identity |
| `user_profiles` | V1.0.0 | Không | T4 | Identity |
| `password_reset_tokens` | V1.0.0 | Không | T4 | Identity |
| `user_tenants` | V1.0.0 | `NOT NULL` | T1 | Quan hệ user ↔ tenant |
| `platform_super_admins` | V2.0.0 | Không | T4 | Platform |
| `platform_impersonation_logs` | V2.0.0 | `target_tenant_id` | T4 | Platform audit |
| `platform_audit_logs` | V2.0.0 | Nullable | T4 | Partition; platform-only |
| `branches` | V2.0.0 | `NOT NULL` | T1 | |
| `departments` | V2.0.0 | `NOT NULL` | T1 | |
| `user_department_memberships` | V2.0.0 | `NOT NULL` | T1 | |
| `user_branch_assignments` | V2.0.0 | `NOT NULL` | T1 | |
| `permissions` | V2.0.0 | Không | T4 | Danh mục quyền toàn cục |
| `roles` | V2.0.0 | Nullable | T2 | Role hệ thống `tenant_id IS NULL`; role tenant có `tenant_id` |
| `role_permissions` | V2.0.0 | Không | T3 | Liên kết qua `roles`; policy `EXISTS` hoặc whitelist |
| `user_roles` | V2.0.0 | `NOT NULL` | T1 | |
| `role_data_policies` | V2.0.0 | `NOT NULL` | T1 | |
| `core_sample_records` | V2.0.0 | `NOT NULL` | T1 | |
| `plugin_catalog` | V3.0.0 | `owner_tenant_id` | T4 | Metadata plugin toàn cục |
| `plugin_versions` | V3.0.0 | Không | T4 | Metadata phiên bản |
| `tenant_plugins` | V3.0.0 | `NOT NULL` | T1 | Platform quản lý cài đặt; cần platform datasource |
| `plugin_credentials` | V3.0.0 | Nullable | T5 (Tranche 1) | Trộn platform/tenant; whitelist + job role |
| `plugin_ui_slots` | V3.0.0 | Không | T4 | Registry slot toàn cục |
| `plugin_operation_logs` | V3.0.0 | Nullable | T5 (Tranche 1) | Trộn platform/tenant; whitelist |
| `tenant_notifications` | V3.0.0 | `NOT NULL` | T1 | |
| `platform_notification_settings` | V6.1.0 | Không | T4 | Singleton platform |
| `core_user_scope` | V7.0.0 | `NOT NULL` | T1 | Projection phân quyền dữ liệu |
| `core_user_manager_edge` | V7.0.0 | `NOT NULL` | T1 | |
| `plugin_events` | V7.0.8 | `NOT NULL` | T5 | Event hub relay cross-tenant |
| `plugin_event_deliveries` | V7.0.8 | `NOT NULL` | T5 | Relay cross-tenant |
| `plugin_public_sessions` | V7.0.8 | `NOT NULL` | T5 | Session công khai; truy cập theo token |

> Các bảng plugin (schema `tenant_<short>_<plugin>`) **không** thuộc phạm vi RLS Core; xem Mục 8.

### 2.3. Quy trình audit đầy đủ (bắt buộc trước khi chốt)

1. Liệt kê toàn bộ bảng từ `information_schema.tables` (schema `public`) và đối chiếu 35+ file migration.
2. Với mỗi bảng: có `tenant_id`? nullable? có bảng cha để suy ra? có job cross-tenant?
3. Đối chiếu entity JPA: entity nào map bảng nào; entity nào đã có `tenantId`.
4. Ghi kết quả vào bảng phân loại có cột `owner review`, `lý do ngoại lệ`, `test áp dụng`.
5. Chỉ bảng có trong danh mục đã review mới được bật RLS; bảng mới phải khai báo loại khi tạo migration.

Tiêu chí hoàn thành: 100% bảng `public` có phân loại; 0 bảng T1/T2 thiếu policy; danh sách T4/T5 có lý do và người review.

## 3. `TenantBaseEntity` và quy tắc entity

### 3.1. Contract

```java
package com.vn9melody.openerp.core.persistence;

@MappedSuperclass
public abstract class TenantBaseEntity extends PanacheEntityBase {

    @Column(name = "tenant_id", nullable = false, updatable = false)
    public UUID tenantId;

    @PrePersist
    void requireTenant() {
        if (tenantId == null) {
            throw new IllegalStateException("tenant_id is required for tenant-scoped entity");
        }
    }
}
```

| Thuộc tính | Giá trị |
| :--- | :--- |
| Package | `com.vn9melody.openerp.core.persistence` (Đề xuất) |
| Kế thừa | `PanacheEntityBase` (giữ phong cách public field hiện có) |
| Cột | `tenant_id UUID NOT NULL`, `updatable = false` |
| Quan hệ | Không map `@ManyToOne` tới `Tenant` trong base; entity tự khai báo nếu cần |
| Entity platform | **Không** kế thừa `TenantBaseEntity` |
| Entity plugin | Không áp dụng (plugin dùng schema riêng, không có `tenant_id`) |

### 3.2. Quy tắc

- Entity T1/T2 **bắt buộc** kế thừa `TenantBaseEntity`; nếu bảng có `tenant_id` nhưng entity không kế thừa → test kiến trúc fail.
- Entity T4 **không** kế thừa; nếu kế thừa → fail (tránh gán tenant sai).
- `tenantId` do tầng service gán từ tenant context, không lấy từ request body.
- Không dùng Hibernate `@Filter` trong Tranche 1 (xem ADR-001 mục 2.2); RLS là lớp thực thi.
- Quan hệ lazy giữa T1 và T4 (ví dụ `user_roles` → `users`) không bị RLS trên `users`; join vẫn trả đúng vì `user_roles` đã lọc tenant.
- Quan hệ giữa hai bảng T1 phải có cùng `tenant_id`; cân nhắc composite FK `(tenant_id, id)` nếu cần chống gán chéo (đề xuất, chưa bắt buộc Tranche 1).

### 3.3. Test kiến trúc

| Kiểm tra | Cách làm | Kết quả |
| :--- | :--- | :--- |
| Entity T1 thiếu `tenant_id` | Quét annotation `@Entity` + bảng; đối chiếu danh mục | Build fail |
| Entity T4 kế thừa `TenantBaseEntity` | Quét kế thừa | Build fail |
| Migration tạo bảng T1 thiếu `tenant_id` | Quét file migration mới | Build fail |
| Danh mục ngoại lệ | File cấu hình có review | Thiếu review → fail |

## 4. Role, hàm tenant và policy

### 4.1. Role

```sql
-- Chạy bởi DBA/DevOps hoặc migration bootstrap có quyền CREATEROLE.
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'openerp_app') THEN
        CREATE ROLE openerp_app LOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'openerp_job') THEN
        CREATE ROLE openerp_job LOGIN NOSUPERUSER BYPASSRLS NOCREATEDB NOCREATEROLE;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'openerp_platform') THEN
        CREATE ROLE openerp_platform LOGIN NOSUPERUSER BYPASSRLS NOCREATEDB NOCREATEROLE;
    END IF;
END $$;
```

| Role | Dùng cho | Quyền RLS | Ghi chú |
| :--- | :--- | :--- | :--- |
| `openerp_app` | Tenant HTTP/gRPC | Không bypass, không owner | Mặc định của datasource `write`/`read` |
| `openerp_platform` | `/api/v1/platform/**` | `BYPASSRLS` | Chỉ platform module; audit; **cần Q4 chấp thuận**; `openerp_app` là member `NOINHERIT`, platform filter chạy `SET LOCAL ROLE` |
| `openerp_job` | Job cross-tenant có tên | `BYPASSRLS` | Event hub relay, lifecycle; credential riêng |
| `openerp_migrator` | Flyway/DDL | Owner object | Không dùng runtime |

**Chưa kiểm chứng:** tên role, quyền tạo role và cách cấp credential production. Không đưa mật khẩu thật vào migration/repo.

### 4.2. Hàm tenant

```sql
CREATE OR REPLACE FUNCTION public.op_current_tenant()
RETURNS uuid
LANGUAGE plpgsql
STABLE
PARALLEL SAFE
AS $$
DECLARE
    raw text := current_setting('app.tenant_id', true);
BEGIN
    IF raw IS NULL OR raw = '' THEN
        RETURN NULL;
    END IF;
    RETURN raw::uuid;
EXCEPTION WHEN invalid_text_representation THEN
    RETURN NULL;
END;
$$;
```

- Trả `NULL` khi thiếu/sai → policy so sánh với `NULL` → 0 dòng (fail-closed).
- `STABLE` cho phép PostgreSQL tối ưu trong transaction; **chưa đo** hiệu năng.
- Không dùng `SECURITY DEFINER`; không đọc bảng.

### 4.3. Policy mẫu

Bảng T1:

```sql
ALTER TABLE user_roles ENABLE ROW LEVEL SECURITY;
ALTER TABLE user_roles FORCE ROW LEVEL SECURITY;

CREATE POLICY pol_user_roles_tenant ON user_roles
    USING (tenant_id = public.op_current_tenant())
    WITH CHECK (tenant_id = public.op_current_tenant());
```

Bảng T2 (`roles`):

```sql
ALTER TABLE roles ENABLE ROW LEVEL SECURITY;
ALTER TABLE roles FORCE ROW LEVEL SECURITY;

CREATE POLICY pol_roles_tenant_read ON roles
    FOR SELECT
    USING (tenant_id = public.op_current_tenant() OR tenant_id IS NULL);

CREATE POLICY pol_roles_tenant_write ON roles
    FOR ALL
    USING (tenant_id = public.op_current_tenant())
    WITH CHECK (tenant_id = public.op_current_tenant());
```

Bảng T3 (`role_permissions`) — phương án đề xuất:

```sql
ALTER TABLE role_permissions ENABLE ROW LEVEL SECURITY;
ALTER TABLE role_permissions FORCE ROW LEVEL SECURITY;

CREATE POLICY pol_role_permissions_tenant ON role_permissions
    USING (EXISTS (
        SELECT 1 FROM roles r
        WHERE r.id = role_permissions.role_id
          AND (r.tenant_id = public.op_current_tenant() OR r.tenant_id IS NULL)
    ))
    WITH CHECK (EXISTS (
        SELECT 1 FROM roles r
        WHERE r.id = role_permissions.role_id
          AND r.tenant_id = public.op_current_tenant()
    ));
```

- Policy `EXISTS` có chi phí; cần `EXPLAIN` và index `roles(id)` (PK) + `role_permissions(role_id)`.
- Nếu Q4 chọn whitelist `role_permissions`, ghi lý do và test chứng minh không lộ dữ liệu tenant khác qua API.

### 4.4. Platform exception

- Endpoint `/api/v1/platform/**` dùng role `openerp_platform` (`BYPASSRLS`) sau khi xác thực platform token; không dùng role này cho endpoint tenant.
- Cơ chế đề xuất (dùng chung datasource, tương thích PgBouncer): `GRANT openerp_platform TO openerp_app WITH INHERIT FALSE`; platform filter chạy `SET LOCAL ROLE openerp_platform` trong transaction, tự hết hiệu lực khi commit/rollback. `NOINHERIT` bảo đảm quyền không được cấp ngầm cho tenant request. Phương án thay thế: datasource/pool riêng với role platform (nếu Q4/DevOps yêu cầu cô lập cao hơn).
- Job cross-tenant dùng `openerp_job`, danh sách job được đặt tên và review; log `tenant_id` khi job chạm tenant.
- Bảng T5 (`plugin_events`, `plugin_event_deliveries`, `plugin_public_sessions`, `plugin_credentials`, `plugin_operation_logs`) không bật policy tenant trong Tranche 1; nếu bật sau, phải có policy riêng và test job.

### 4.5. Grant

```sql
GRANT USAGE ON SCHEMA public TO openerp_app;
GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA public TO openerp_app;
GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA public TO openerp_app;

-- Platform request chỉ nhận quyền khi chạy SET LOCAL ROLE, không inherit ngầm.
GRANT openerp_platform TO openerp_app WITH INHERIT FALSE;

DO $$
BEGIN
    EXECUTE format(
        'ALTER DEFAULT PRIVILEGES FOR ROLE %I IN SCHEMA public
         GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO openerp_app',
        current_user);
    EXECUTE format(
        'ALTER DEFAULT PRIVILEGES FOR ROLE %I IN SCHEMA public
         GRANT USAGE, SELECT ON SEQUENCES TO openerp_app',
        current_user);
END $$;
```

- `ALTER DEFAULT PRIVILEGES` áp cho object tạo **sau** bởi role hiện tại; nếu migration role khác, phải chạy lại cho role đó.
- Không grant `TRUNCATE`, `REFERENCES`, `TRIGGER` nếu không cần.
- `GRANT ... ON ALL TABLES` chỉ là điểm khởi đầu cho dev; trước production phải thu hẹp theo allowlist: `openerp_app` **không** cần `platform_super_admins`, `platform_audit_logs`, `platform_impersonation_logs`, `plugin_versions` (trừ khi audit yêu cầu). Platform role `openerp_platform` nhận grant riêng cho các bảng platform.
- Không grant `openerp_app` quyền `SET ROLE` cho role khác ngoài `openerp_platform`; membership phải `NOINHERIT`.

### 4.6. Index

```sql
CREATE INDEX IF NOT EXISTS idx_user_roles_tenant ON user_roles (tenant_id);
-- Với bảng có truy vấn kết hợp, index nên bắt đầu bằng tenant_id:
CREATE INDEX IF NOT EXISTS idx_tenant_plugins_tenant_status ON tenant_plugins (tenant_id, status);
```

- Audit `pg_indexes` trước/sau; không tạo index trùng.
- Với bảng đã có index bắt đầu bằng `tenant_id`, không tạo thêm.

## 5. Tenant GUC và interceptor

### 5.1. Contract

| Ngữ cảnh | Ai đặt GUC | Cách | Ghi chú |
| :--- | :--- | :--- | :--- |
| HTTP tenant | `TenantGucFilter`/interceptor | `set_config('app.tenant_id', :id, true)` trong transaction | Cơ chế A/B, spike TASK-555 |
| HTTP platform | Datasource `openerp_platform` | Không cần GUC | BYPASSRLS; audit |
| Auth/public | Whitelist | Không GUC | Không đọc bảng T1 |
| gRPC plugin | `PluginDataExecutor` | `set_config(..., true)` + `search_path` + `statement_timeout` | **Giữ nguyên** |
| Background job tenant | Job runner | Mở transaction, set GUC, chạy, commit | Không set session-level |
| Background job cross-tenant | `openerp_job` | Không GUC; BYPASSRLS | Job đặt tên, audit |
| Migration/backfill | `openerp_migrator`/owner | Superuser/owner hoặc set GUC tường minh | Không chạy runtime |

### 5.2. Fail-closed

- Thiếu GUC trong transaction → policy trả 0 dòng; API phải phát hiện tenant context thiếu **trước** khi truy vấn và trả 4xx `TENANT_CONTEXT_REQUIRED`.
- Nếu GUC thiếu do lỗi wiring (không phải request thiếu tenant), 0 dòng là hành vi đúng về bảo mật nhưng sai về UX; metric `openerp.tenant_guc_missing_total` + alert.
- Không có fallback "query không lọc" trong bất kỳ nhánh nào.

### 5.3. Tương thích `PluginDataExecutor`

- `configureSession` hiện dùng một câu `SELECT set_config('search_path', ?, true), set_config('app.tenant_id', ?, true), set_config('statement_timeout', ?, true)`; giữ nguyên.
- Khi Core dùng chung datasource với gRPC, GUC của request HTTP và gRPC không được rò: mỗi bên set trong transaction riêng; `set_config('app.tenant_id', ?, true)` tự xóa khi kết thúc.
- Nếu gRPC chuyển sang service riêng (Tranche 2), contract GUC giữ nguyên.

### 5.4. Read datasource

- Nếu read dùng datasource khác, GUC phải được đặt trên connection của read trong transaction; nếu không, RLS trả 0 dòng.
- Test riêng cho read + GUC (T11 trong Mục 9).

## 6. Migration, backfill, backup, rollback

### 6.1. Thứ tự migration (Đề xuất)

| Thứ tự | File | Nội dung | Transaction |
| :--- | :--- | :--- | :--- |
| 0 | `deployments/sql/001_tenant_rls_roles.sql` (runbook) | Tạo role, cấp credential placeholder | Ngoài Flyway; DBA chạy |
| 1 | `V10.0.0__tenant_rls_function_and_grants.sql` | Hàm `op_current_tenant`, assert role tồn tại, grant, default privileges | Có |
| 2 | `V10.0.1__tenant_columns_backfill.sql` | Add cột/FK còn thiếu; backfill theo lô; `VALIDATE`; `SET NOT NULL` | Có (có thể tách nếu bảng lớn) |
| 3 | `V10.0.2__tenant_rls_policies.sql` | `ENABLE`/`FORCE`, policy, index | Có |
| 4 | `V10.0.3__tenant_rls_assert.sql` | Assert 100% bảng trong danh mục có policy; fail nếu thiếu | Có |

- Số `V10.x` là đề xuất; phải kiểm tra không trùng migration hiện có (cao nhất hiện tại `V9.1.0`).
- Không gộp bước 1–3 cho bảng lớn; bảng nhỏ có thể gộp.
- `V10.0.1` đặt `SET lock_timeout = '5s'`; với bảng lớn, tách runbook ngoài Flyway.

### 6.2. Backfill theo lô

```sql
-- Ví dụ minh họa; bảng thực tế do audit xác định.
DO $$
DECLARE
    affected integer;
BEGIN
    LOOP
        UPDATE roles
           SET tenant_id = /* giá trị suy ra từ bảng cha */
         WHERE ctid IN (
             SELECT ctid FROM roles WHERE tenant_id IS NULL AND /* điều kiện suy ra */ LIMIT 1000
         );
        GET DIAGNOSTICS affected = ROW_COUNT;
        EXIT WHEN affected = 0;
    END LOOP;
END $$;
```

- Chỉ backfill dòng có thể suy ra tenant chắc chắn; dòng không suy ra được phải xử lý thủ công hoặc thuộc T2.
- Sau backfill: `ALTER TABLE ... ADD CONSTRAINT ... NOT VALID`, `VALIDATE CONSTRAINT`, rồi `SET NOT NULL` (PostgreSQL 16 dùng check đã validate để tránh scan).
- Ghi lại số dòng trước/sau để đối soát.

### 6.3. Backup và rollback

| Bước | Backup | Rollback |
| :--- | :--- | :--- |
| Trước migration | `pg_dump` schema `public` (hoặc snapshot) | Restore |
| Add cột/FK | Không cần riêng | `DROP COLUMN`/`DROP CONSTRAINT` |
| Backfill | Log số dòng | Không rollback dữ liệu (additive) |
| `NOT NULL` | Backup | `ALTER COLUMN ... DROP NOT NULL` |
| RLS/policy | Backup | `ALTER TABLE ... DISABLE ROW LEVEL SECURITY`; `DROP POLICY` |
| Role/grant | Ghi lại grant | `REVOKE`/`DROP ROLE` (nếu không dùng) |

- Không rollback bằng cách tắt RLS trên production khi chưa có quyết định PM/Architect; ưu tiên sửa policy.
- Mọi rollback phải được diễn tập ở staging trước.

## 7. Datasource read/write và PgBouncer

### 7.1. Contract cấu hình

| Thuộc tính (đề xuất) | Ý nghĩa | Mặc định dev |
| :--- | :--- | :--- |
| `quarkus.datasource.jdbc.url` | Write URL (primary) | `jdbc:postgresql://localhost:5432/openerp_dev` |
| `quarkus.datasource.username` | `openerp_app` | `openerp_app` |
| `quarkus.datasource.read.jdbc.url` | Read URL (replica) | Cùng primary |
| `quarkus.datasource.read.username` | `openerp_app` | `openerp_app` |
| `quarkus.datasource.read.jdbc.max-size` | Pool read | 8 (đề xuất) |
| `quarkus.datasource.jdbc.max-size` | Pool write | 16 (giữ hiện tại) |
| `openerp.datasource.read.enabled` | Bật/tắt routing read | `false` ở dev nếu chưa có replica |
| `openerp.datasource.read-your-writes-ttl-seconds` | Cửa sổ RYW | 2 |
| `openerp.datasource.replica-lag-threshold-seconds` | Ngưỡng fallback | 5 |
| `quarkus.datasource.migrator.*` + `quarkus.flyway.migrator.*` | Flyway bằng migrator | **Chưa kiểm chứng** tên property theo Quarkus 3.15.1 |

- Không hardcode credential; dùng env/secret.
- `%test` dùng PostgreSQL thật; cấm H2.

### 7.2. Định tuyến

| Loại truy vấn | Datasource | Ghi chú |
| :--- | :--- | :--- |
| Mutation | `write` | Mặc định |
| Auth/RBAC/security context | `write` | Không bao giờ replica |
| Danh sách được chỉ định | `read` | Có `ReadQueryExecutor` + GUC |
| Read trong cửa sổ RYW | `write` | L1/L2 |
| Replica lỗi/lag | `write` | Fallback + metric |
| Platform endpoints | `write` + `SET LOCAL ROLE openerp_platform` | BYPASSRLS; tự hết hiệu lực khi commit/rollback |

### 7.3. PgBouncer

| Tham số | Giá trị đề xuất |
| :--- | :--- |
| `pool_mode` | `transaction` |
| `max_client_conn` | 500 (đo lại) |
| `default_pool_size` | 20 (đo lại) |
| `min_pool_size` | 5 |
| `reserve_pool_size` | 5 |
| `server_reset_query` | Rỗng |
| `server_reset_query_always` | `0` |
| JDBC `prepareThreshold` | `0` |

- Không dùng `SET` session-level, advisory lock session-scoped, `LISTEN`.
- `search_path` của plugin đặt trong transaction (giữ nguyên).
- Smoke test bắt buộc trước khi chuyển production.

## 8. Plugin schema/role hiện tại

- **Giữ nguyên** trong Tranche 1: `TenantDatasourceService` tạo 1 schema + 1 login role cho mỗi `(tenant, plugin)`; plugin container kết nối bằng role đó; `REVOKE ALL ON SCHEMA public`.
- RLS Core **không** áp dụng cho schema plugin; cô lập plugin dựa trên schema + role + `search_path` + `app.tenant_id` (document-template đã bật RLS nội bộ).
- Hướng giảm phình schema/role thuộc **FEAT-56** (Tranche 3): tiering, gộp role, Database-per-Tenant. Không đổi scope FEAT-56 trong tài liệu này.
- Khi FEAT-56 triển khai, contract tenant GUC và RLS vẫn phải giữ; không được nới lỏng để dễ migrate.

## 9. Test matrix

| ID | Loại | Kịch bản | Kỳ vọng | Môi trường |
| :--- | :--- | :--- | :--- | :--- |
| T01 | Negative | Query bảng T1 không set GUC | 0 dòng, không lỗi | PostgreSQL thật, role `openerp_app` |
| T02 | Positive | Set GUC A; query bảng T1 | Chỉ dòng tenant A | Như trên |
| T03 | Negative | Set GUC A; INSERT `tenant_id` B | Bị từ chối (`WITH CHECK`) | Như trên |
| T04 | Negative | Set GUC A; UPDATE/DELETE dòng B | 0 dòng | Như trên |
| T05 | Connection reuse | Request A rồi B trên cùng connection | Không rò dữ liệu/GUC | Pool thật |
| T06 | Commit/rollback | Sau commit/rollback đọc GUC | Rỗng | PostgreSQL thật |
| T07 | Fail-closed API | Endpoint tenant thiếu tenant | 4xx `TENANT_CONTEXT_REQUIRED` | Integration |
| T08 | Platform | Platform endpoint đọc tenant khác | Được phép, có audit | Role `openerp_platform` |
| T09 | Role | Kiểm `rolsuper`/`rolbypassrls` của `openerp_app` | `false/false` | DB |
| T10 | PgBouncer | 2 transaction liên tiếp, 2 tenant | Không rò; không lỗi prepared statement | PgBouncer thật |
| T11 | Read path | Read datasource + GUC | Chỉ dữ liệu tenant; không 0 dòng oan | Replica profile |
| T12 | Backfill | Đối soát số dòng trước/sau | Khớp; không mất dữ liệu | Staging |
| T13 | Performance | `EXPLAIN` trước/sau RLS trên bảng lớn | Không seq scan mới; ghi baseline | PostgreSQL thật |
| T14 | Architecture | Entity/migration thiếu `tenant_id` | Build fail | CI |
| T15 | T3 policy | `role_permissions` theo tenant | Chỉ thấy quyền role tenant/hệ thống | PostgreSQL thật |
| T16 | Job | Event hub relay cross-tenant | Chạy được, không lộ qua API | Role `openerp_job` |
| T17 | Rollback | Disable RLS + drop policy | App chạy lại; dữ liệu nguyên | Staging |
| T18 | No H2 | Kiểm cấu hình test | Không có H2/in-memory | CI |

Ghi chú: mọi test backend chạy trên PostgreSQL/Redis thật; test RLS **không** được chạy bằng superuser.

## 10. Truy vết AC

| AC | Mục thiết kế | Test |
| :--- | :--- | :--- |
| AC-S19-01 | Mục 2, 4, 5 | T01–T04, T14 |
| AC-S19-02 | Mục 5 | T05–T07, T10 |
| AC-S19-03 | Mục 3 | T14 |
| AC-S19-04 | Mục 2.2, 4.4 | T08, T09, T16 |
| AC-S19-05 | Mục 7 | Replica profile + T11 |
| AC-S19-06 | Mục 7.2 | RYW test (ghi-rồi-đọc) |
| AC-S19-07 | Mục 7.3 | T10 |
| AC-S19-08 | Mục 8 (ngoài Tranche 1) | Thuộc FEAT-56/Tranche 3 |

## 11. Điểm mở và điều kiện chốt

| Mã | Điểm mở | Ảnh hưởng | Điều kiện chốt |
| :--- | :--- | :--- | :--- |
| O1 | Danh mục bảng cuối cùng | Toàn bộ policy | Q4 + audit đầy đủ |
| O2 | `role_permissions` dùng policy `EXISTS` hay whitelist | Hiệu năng/độ phủ | Đo `EXPLAIN` + Q4 |
| O3 | `roles` cho phép đọc `tenant_id IS NULL` | Role template | Xác nhận nghiệp vụ role hệ thống |
| O4 | Role `openerp_platform` cho platform endpoints | Bảo mật/audit | Q4 + reviewer bảo mật |
| O5 | Tên property Flyway migrator | Triển khai | Kiểm tra Quarkus 3.15.1 |
| O6 | Ngưỡng RYW/lag | Nhất quán | Đo với replica thật |
| O7 | Rollback production | Vận hành | Diễn tập staging + PM/Architect |

## 12. Lịch sử

| Phiên bản | Ngày | Thay đổi | Người review/phê duyệt và nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | Khởi tạo thiết kế DB: phân loại bảng, `TenantBaseEntity`, role/policy/GUC, migration/backfill/rollback, datasource/PgBouncer, test matrix | `sdlc-architect` soạn từ ADR/SOL 0.1; chưa review độc lập; gate Pending |
| 1.0 | 2026-12-06 | Chuyển sang Implementation Baseline (Self-reviewed) theo owner direction 2026-12-06; tham chiếu IMP-S19-001; reviewer độc lập/QA vẫn Pending | `sdlc-architect` self-review; không phải chữ ký khách hàng |
