# [TASK-837] Core Registry (`ModuleKey.ACCOUNTING`), `pu-accounting` & Flyway `V12.18.0` / `V12.19.0`

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `TASK-837` / Task / Sprint 17 (`sprint_17_plugin_accounting`) |
| GitHub Issue | #234 (https://github.com/min3rd/open-erp/issues/234) |
| Severity / trạng thái | **High** / **Done** |
| Parent / depends_on | `FEAT-90` / — |
| Owner / reviewer | `sdlc-developer` / `sdlc-qa` |
| Write scope | `ModuleKey.java`, `ModuleRegistry.java`, `application.properties`, `V12.18.0__accounting_module_schema.sql`, `V12.19.0__accounting_module_seed.sql`, `module-key.ts`, `accounting.enum.ts`, `enums/index.ts`, `angular.json`, `build-web-sme.mjs`, `plugins/pom.xml`, `src/backend/pom.xml`, `ModuleRegistryTest.java`, `ModuleBoundaryArchitectureTest.java` |

## 1. Mục tiêu
- Đăng ký `ModuleKey.ACCOUNTING` (`"accounting"`), package `com.vn9melody.openerp.plugins.accounting.*`, persistence unit `pu-accounting`, screens & menu con với icon hợp lệ từ `ICON_DATA` và mã quyền 3 phân đoạn `accounting:<resource>:<action>`.
- Tạo Flyway `V12.18.0__accounting_module_schema.sql` (50 bảng `acc_*` schema `public`, `tenant_id UUID NOT NULL`, `ENABLE`/`FORCE ROW LEVEL SECURITY`, trigger bất biến `fn_acc_prevent_mutation()`, hàm `fn_acc_delete_demo_append_only(uuid)`).
- Tạo Flyway `V12.19.0__accounting_module_seed.sql` (backfill `tenant_modules` idempotent `ON CONFLICT DO NOTHING`, trừ system tenant, 0 giao dịch giả).
- Đồng bộ `module-key.ts`, `accounting.enum.ts`, `angular.json`, `build-web-sme.mjs`, `ModuleRegistryTest`, `ModuleBoundaryArchitectureTest`.

## 2. Tiêu chí kiểm chứng
- Flyway migrate sạch trên PostgreSQL 16 thật; 50 bảng `acc_*` có `ENABLE + FORCE RLS`.
- `ModuleRegistryTest` và `ModuleBoundaryArchitectureTest` PASS (13 module, 240 entities).

## Kết quả nghiệm thu
- Trạng thái cuối: **Done** (2027-01-02).
- Kiểm chứng: [TR-S17-001](../08_testing/01_TR-S17-001_accounting_acceptance.md) (v1.1 PASS — `AccountingIntegrationTest` 4/4 PG16+Redis7, Arch/Registry 12/12, API 52/52, Browser R2 34/34) & [REV-S17-002](../09_review/02_REV-S17-002_independent_review.md) (0 Critical / 0 High mở).
