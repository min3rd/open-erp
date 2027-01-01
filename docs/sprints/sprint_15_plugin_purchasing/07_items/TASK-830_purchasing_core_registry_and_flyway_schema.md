# [TASK-830] Core Registry (`ModuleKey.PURCHASING`), `pu-purchasing` & Flyway `V12.16.0` / `V12.17.0`

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `TASK-830` / Task / Sprint 15 (`sprint_15_plugin_purchasing`) |
| GitHub Issue | #223 (https://github.com/min3rd/open-erp/issues/223) |
| Severity / trạng thái | **High** / **Done (`CLOSED` — PR #230 Open, Pending Owner merge)** |
| Parent / depends_on | `FEAT-89` / — |
| Owner / reviewer | `sdlc-developer` / `sdlc-qa` |
| Write scope | `src/backend/src/main/java/com/vn9melody/openerp/core/module/{ModuleKey,ModuleRegistry}.java`, `src/backend/src/main/resources/application.properties`, `src/backend/src/main/resources/db/migration/V12.16.0__purchasing_module_schema.sql`, `V12.17.0__purchasing_module_seed.sql`, `src/frontend/shared/module-host/module-key.ts`, `src/backend/pom.xml`, `plugins/pom.xml`, `ModuleRegistryTest.java`, `ModuleBoundaryArchitectureTest.java` |

## 1. Mục tiêu
- Đăng ký `ModuleKey.PURCHASING` (`"purchasing"`), package `com.vn9melody.openerp.plugins.purchasing.*`, persistence unit `pu-purchasing`, screens & 12 child menus + permissions trong `ModuleRegistry` và đồng bộ 1-1 `@shared/module-host`.
- Tạo Flyway `V12.16.0__purchasing_module_schema.sql` (41 bảng `pur_*` schema `public`, `tenant_id UUID NOT NULL`, `ENABLE`/`FORCE ROW LEVEL SECURITY`, policy `public.op_current_tenant()`, `GRANT` cho `openerp_app`, trigger `fn_pur_prevent_mutation()` trên 6 bảng append-only).
- Tạo Flyway `V12.17.0__purchasing_module_seed.sql` (backfill `tenant_modules` idempotent `ON CONFLICT DO NOTHING`, trừ system tenant).

## 2. Tiêu chí kiểm chứng
- Flyway migrate sạch trên PostgreSQL 16 thật; `TenantRlsCoverageTest` PASS.
- `ModuleRegistryTest` PASS (12 module, unique permissions).

## 3. Bằng chứng hoàn thành (2027-01-01)
- `ModuleKey.PURCHASING` + `ModuleRegistry` (12 module, 36 `purchasing:*` permissions, 14 menu con under `/apps/purchasing`), `module-key.ts`, `pu-purchasing`.
- Flyway `V12.16.0` (41 bảng `pur_*` + RLS `ENABLE/FORCE` + trigger bất biến 6 bảng append-only + `fn_pur_delete_demo_append_only`) & `V12.17.0` (backfill `tenant_modules` idempotent).
- Live PostgreSQL: `41` bảng `pur_*`, `3` tenant `ACTIVE`, `36` permissions; `GET /api/v1/setup/status` -> `12/12 active`; `ModuleRegistryTest` 6/6 PASS.
