# [TASK-832] Nền Tảng `plugins/purchasing`: Entities, Repositories, Tenancy, RBAC & 6 Seeders Lớp A/B

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `TASK-832` / Task / Sprint 15 (`sprint_15_plugin_purchasing`) |
| GitHub Issue | #225 (https://github.com/min3rd/open-erp/issues/225) |
| Severity / trạng thái | **High** / **Done (`CLOSED` — PR #230 Open, Pending Owner merge)** |
| Parent / depends_on | `FEAT-89` / `TASK-830`, `TASK-831` |
| Owner / reviewer | `sdlc-developer` / `sdlc-qa` |
| Write scope | `plugins/purchasing/pom.xml`, `plugins/purchasing/src/main/java/com/vn9melody/openerp/plugins/purchasing/{api,enums,entity,repository,tenancy,bootstrap,dto}/**` |

## 1. Mục tiêu
- Tạo module Maven `plugin-purchasing` (`classifier=lib`) với `api/` (`PurchasingErrorCode`, `PurchasingResponseKey`, `PurchasingSupport`), `enums/` (đồng bộ 1-1 TS), 41 JPA `@Entity` có `@RegisterEntity(moduleKey="purchasing", schema="public", table="pur_*")`, 41 typed Panache repositories, `PurchasingPuSchemaConnectionResolver`, `PurchasingPuSchemaTenantResolver`.
- Tạo `PurchasingRolePermissionMatrix` + `PurchasingRolePermissionSeeder` (idempotent) và khung 6 seeders Lớp A/B (`CatalogPurchasingSeeder`, `PurchasingPolicySeeder`, `FormPurchasingDefinitionSeeder`, `DocumentTemplatePurchasingSeeder`, `WorkflowPurchasingDefinitionSeeder`, `PurchasingDemoDataSeeder`).

## 2. Tiêu chí kiểm chứng
- `mvn -f plugins/pom.xml -pl purchasing -am package -DskipTests` thành công.
- Mọi `@Entity` đăng ký `@RegisterEntity` chuẩn `moduleKey="purchasing"`, `schema="public"`.

## 3. Bằng chứng hoàn thành (2027-01-01)
- 41 JPA `@Entity` (`@RegisterEntity(moduleKey="purchasing", schema="public")`) & 41 typed `PanacheRepositoryBase` (`@PersistenceUnit("pu-purchasing")`).
- `PurchasingRolePermissionMatrix` + `PurchasingRolePermissionSeeder` (36 permissions, 7 SME roles idempotent).
- `mvn -f plugins/pom.xml -pl purchasing install -DskipTests -q` EXIT 0; `mvn -f src/backend/pom.xml package -DskipTests -q` EXIT 0.
- Cập nhật `docs/system/entity_registry/README.md` (đủ 41 thực thể `pur_*`).
