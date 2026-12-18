# [BUG-693] PUT cập nhật catalog item trả 500 `INTERNAL_SERVER_ERROR` do vi phạm exclusion constraint `ex_catalog_item_window`

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-693 / Bug / Sprint 22 — `sprint_22_modular_monolith` |
| Severity / trạng thái | **High** / **Verified/Done (QA retest Pass tại TR-S22-001 1.1, 2026-12-17)** — QA retest Pass trên baseline fix; PM đối soát đóng item |
| Reporter / owner đề xuất | `sdlc-qa` (TR-S22-001 1.0) / `sdlc-developer` — Catalog module (`plugins/catalog/.../CatalogPanacheExecutor.updateById`, `CatalogGateway.updateItemVersioned`) |
| AC / dependency | AC-S22-06 — [CONF-S22-001](../04_confirmation/01_CONF-S22-001_sprint_22_scope_and_ac.md); [TR-S22-001](../08_testing/02_TR-S22-001_modular_monolith_acceptance.md); [TASK-697](TASK-697_W10_monolith_tests_arch_static_qa_handoff.md) |
| Component / write scope đề xuất | Catalog module — versioned item update — QA chỉ đọc, không sửa code |
| Baseline | Branch `feat/sprint-13-plugin-inventory`, HEAD `453e9017` + working tree Sprint 13 + Sprint 22 W1–W10 (uncommitted; QA không commit/push) |
| Môi trường | Windows 10, JDK 21 / Quarkus `quarkus-run.jar` `:8090`, PostgreSQL 16 `openerp-postgres-primary` DB `openerp_qa_s22`, Redis `openerp-redis`, web dist `src/frontend/web/dist/web/browser` qua nginx `:4200`, Playwright Chromium Desktop `1440x1000` / Mobile `390x844` |

## 1. Hiện tượng và bằng chứng

`PUT /api/v1/catalog/items/{id}` trả HTTP 500 `INTERNAL_SERVER_ERROR`; backend log có `ERROR: conflicting key value violates exclusion constraint "ex_catalog_item_window"`; `GET` item và DB `catalog_items` không đổi (vẫn 1 dòng ACTIVE với tên cũ).

Bằng chứng: [bug-693-catalog-item-update-500.log](../08_testing/evidence/s22-qa-2026-12-17/bug-693-catalog-item-update-500.log) · [bug-693-catalog-item-update-500-backend-tail.log](../08_testing/evidence/s22-qa-2026-12-17/bug-693-catalog-item-update-500-backend-tail.log) · [qa-db-readonly-snapshot.log](../08_testing/evidence/s22-qa-2026-12-17/qa-db-readonly-snapshot.log).

## 2. Các bước tái hiện

1. Dùng catalog item seed `QA-S22-ITEM-01` (id `684e6d23-2906-4b9e-91cf-7504235a5750`, type `QA_S22_TYPE`, đang ACTIVE).
2. Gọi `PUT /api/v1/catalog/items/684e6d23-2906-4b9e-91cf-7504235a5750` body `{ "name": "Bản ghi catalog QA S22 (updated)" }` bằng token TENANT_ADMIN.
3. Quan sát HTTP 500 `{"success":false,"code":"INTERNAL_SERVER_ERROR",...}`; backend log `21:58:51` có `ex_catalog_item_window`; `GET` item vẫn tên `Bản ghi catalog QA S22`; DB vẫn 1 dòng ACTIVE.
4. Đối chiếu mã nguồn (chỉ đọc): `CatalogGateway.updateItemVersioned` đóng bản ghi cũ rồi chèn bản ghi version mới; thao tác đóng dùng `CatalogPanacheExecutor.updateById` reflection trên managed entity + flush nên không persisted, dẫn tới insert mới đụng exclusion constraint.

## 3. Expected / Actual

- **Expected:** PUT catalog item thành công, đóng version cũ và tạo version mới (hoặc cập nhật theo thiết kế), response 200 `CATALOG_ITEM_UPDATED_SUCCESS`; GET/DB nhất quán.
- **Actual:** HTTP 500 `INTERNAL_SERVER_ERROR`; không có thay đổi dữ liệu; người dùng không thể sửa catalog item.

## 4. Hệ quả và hướng xử lý đề xuất

- **Hệ quả:** Chặn regression AC-S22-06 (catalog types/items CRUD) — lỗi server trên thao tác sửa chính; cùng nhóm rủi ro dirty-tracking W10 §4.10 mục 5.
- **Đề xuất:** Sửa `CatalogPanacheExecutor.updateById`/đường đóng version cũ dùng JPQL bulk update hoặc dirty-tracking đúng, đảm bảo đóng version cũ được flush trước khi insert version mới; thêm test integration PostgreSQL cho update versioned item; QA retest cùng TR.
- **QA/PM gate:** QA không tự sửa code/không tự đóng bug; chuyển PM giao owner, sau khi fix phải retest trên đúng baseline và cập nhật cùng TR-S22-001 (giữ lịch sử Fail cũ).

## 5. Fix

> Trạng thái fix: **In Review** — Developer đã triển khai và kiểm chứng cục bộ; chờ QA retest và cập nhật TR-S22-001. Bug chưa được đóng/Verified.

### 5.1 Nguyên nhân gốc

`CatalogPanacheExecutor.updateById` đọc managed entity, set field bằng reflection (`applyFields`) rồi `flush()`; dirty-tracking Hibernate không thấy thay đổi nên giá trị đóng phiên bản cũ (`valid_to`) không được ghi. Ngay sau đó gateway chèn phiên bản mới cùng `code` còn hiệu lực → PostgreSQL ném vi phạm exclusion constraint `ex_catalog_item_window` → API trả 500 `INTERNAL_SERVER_ERROR`.

### 5.2 Thay đổi đã thực hiện

- `plugins/catalog/src/main/java/com/vn9melody/openerp/plugins/catalog/repository/CatalogPanacheExecutor.java`: viết lại `updateById(CatalogQuery)` dùng JPQL bulk `UPDATE` typed (`SET t.<field> = :fN` hoặc `NULL`), validate từng field bằng `getDeclaredField` (không ghép identifier từ input), áp `WHERE t.id = :id` + `scopePredicate` theo scope `TENANT`/`SYSTEM_ROW`/`TENANT_OR_SYSTEM`; `executeUpdate()` (0 dòng → rỗng), `flush()/clear()` rồi `find` để trả row mới. Bulk update chạy ngay nên bản ghi cũ được đóng trước khi phiên bản mới được chèn.

### 5.3 Kiểm chứng

- Build: `mvn -o -f plugins/pom.xml install -DskipTests -q` → exit 0; `mvn -o -f plugins/employee/pom.xml install -DskipTests -q` (sau fix bổ sung `EmployeeRepository.insert`) → exit 0; `mvn -o -f src/backend/pom.xml -DskipTests package -q` → exit 0.
- Test trên PostgreSQL 16 thật (`openerp-postgres-primary`, DB `openerp_test_s22_fix` drop/create sạch) + Redis thật (`openerp-redis`), không dùng H2/mock DB: Tests run: 25, Failures: 0, Errors: 0, Skipped: 0 — BUILD SUCCESS (02:10 min, 2026-12-17 23:06:06 +07:00): S22BugFixIntegrationTest 4/4 PASS, ModuleRegistryTest 5/5 PASS, ModuleFoundationIntegrationTest 4/4 PASS, PublicSurfaceFlowIntegrationTest 4/4 PASS, CrossPluginEntityWritePortIntegrationTest 2/2 PASS, InventoryOutboxPublisherIntegrationTest 1/1 PASS, ModuleBoundaryArchitectureTest 5/5 PASS.
- `S22BugFixIntegrationTest.catalogItemUpdateVersioned` PASS: tạo catalog type → tạo item version 1 `ACTIVE` → `PUT /api/v1/catalog/items/{oldId}` với `{name}` trả 200 `CATALOG_ITEM_UPDATED_SUCCESS`, `data.version=2`, `data.id` mới, `data.status=ACTIVE` → `GET /api/v1/catalog/items/{newId}` trả tên/version mới → SQL thật: bản ghi cũ có `valid_to` khác null, bản ghi mới `valid_to IS NULL`, `name` cập nhật, tổng 2 dòng cho cùng type+code; không còn 500 `ex_catalog_item_window`.

Test tự động liên quan:

```
docker exec openerp-postgres-primary psql -U openerp -d postgres -c "DROP DATABASE IF EXISTS openerp_test_s22_fix;" -c "CREATE DATABASE openerp_test_s22_fix OWNER openerp;"
QUARKUS_DATASOURCE_JDBC_URL=jdbc:postgresql://localhost:5432/openerp_test_s22_fix \
QUARKUS_DATASOURCE_READ_JDBC_URL=jdbc:postgresql://localhost:5432/openerp_test_s22_fix \
OPENERP_DATASOURCE_READ_ENABLED=false OPENERP_DATASOURCE_DEDICATED_ENABLED=false \
mvn -o -f src/backend/pom.xml test -Dtest="S22BugFixIntegrationTest,ModuleRegistryTest,ModuleFoundationIntegrationTest,PublicSurfaceFlowIntegrationTest,CrossPluginEntityWritePortIntegrationTest,InventoryOutboxPublisherIntegrationTest,ModuleBoundaryArchitectureTest" -DfailIfNoTests=false
```

### 5.4 Ghi chú bàn giao

- Scope kiểm tra tenant cho update được giữ nguyên fail-closed; không thay đổi schema/migration.
- QA retest PUT catalog item trên UI/API (F-05) và xác nhận version cũ đóng, version mới hoạt động.

## 6. QA retest TR-S22-001 1.1 (2026-12-17) — Pass / Verified/Done

**Baseline retest:** branch `feat/sprint-13-plugin-inventory`, HEAD `453e9017` + working tree fix round (uncommitted), QA backend jar `:8090` + PostgreSQL `openerp_qa_s22` + Redis + web dist same-origin `:4200`; tenant `qa-s22-demo` seed qua API chính thức (`scripts/qa/s22-api-seed.mjs` 53 Pass/0 Fail/7 Info). Kết quả tổng: API 54 Pass/2 Fail (2 Fail do BUG-704), Browser 30 Pass/1 Fail (1 Fail do BUG-705). Chi tiết TR-S22-001 1.1.

- **API/DB:** B693-1…B693-4 Pass — `PUT` item catalog `QA-S22-ITEM-01` trả 200 `CATALOG_ITEM_UPDATED_SUCCESS` (không 500), tạo version mới `v3` (id mới `2e467dff-…`, `ACTIVE`, tên `Bản ghi catalog QA S22 (đã cập nhật mxrrqoiv)`); GET version mới đúng tên/version; endpoint versions liệt kê 3 version; DB: bản cũ `valid_to` đóng, bản mới mở version 3, tổng 3 dòng — [qa-retest-api.log](../08_testing/evidence/s22-qa-2026-12-17/retest/qa-retest-api.log), [qa-retest-db-readonly-snapshot.log](../08_testing/evidence/s22-qa-2026-12-17/retest/qa-retest-db-readonly-snapshot.log).
- **UI:** `F06-693-1` Pass — `/settings/apps/catalog` hiển thị item bản cập nhật (`version=3`, tên mới); ảnh [retest-f06-catalog-desktop.png](../08_testing/evidence/s22-qa-2026-12-17/retest/retest-f06-catalog-desktop.png), [retest-f06-catalog-mobile.png](../08_testing/evidence/s22-qa-2026-12-17/retest/retest-f06-catalog-mobile.png).
- **Kết luận:** lỗi 500 khi cập nhật item catalog đã hết, versioning hoạt động — **Verified/Done**.

## 7. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-17 | QA tạo bug từ kết quả chạy thật TR-S22-001 1.0; trạng thái Open | QA run 2026-12-17; evidence `../08_testing/evidence/s22-qa-2026-12-17/` |
| 0.2 | 2026-12-17 | Developer fix theo work order PM; thêm mục 5 Fix, chuyển trạng thái **In Review** (chờ QA retest) | Developer fix Sprint 22 — xem mục 5 |
| 0.3 | 2026-12-17 | QA retest trên baseline fix (TR-S22-001 1.1): Pass phần lỗi gốc — chuyển trạng thái **Verified/Done** (PM tự quyết đóng item) | QA retest 2026-12-17; TR-S22-001 1.1; evidence `../08_testing/evidence/s22-qa-2026-12-17/retest/` |
