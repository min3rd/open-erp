# [BUG-697] `GET /api/v1/employee/config/fields` trả 500 `SQLGrammarException: column efce1_0.id does not exist` (entity có 2 `@Id` nhưng bảng không có cột `id`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-697 / Bug / Sprint 22 — `sprint_22_modular_monolith` |
| Severity / trạng thái | **High** / **Verified/Done (QA retest Pass tại TR-S22-001 1.1, 2026-12-17)** — QA retest Pass trên baseline fix; PM đối soát đóng item |
| Reporter / owner đề xuất | `sdlc-qa` (TR-S22-001 1.0) / `sdlc-developer` — Employee module (`EmployeeFieldConfigEntity`, mapping bảng `plg_employee_field_config`) |
| AC / dependency | AC-S22-06 — [CONF-S22-001](../04_confirmation/01_CONF-S22-001_sprint_22_scope_and_ac.md); [TR-S22-001](../08_testing/02_TR-S22-001_modular_monolith_acceptance.md); [TASK-697](TASK-697_W10_monolith_tests_arch_static_qa_handoff.md) |
| Component / write scope đề xuất | Employee module — field config — QA chỉ đọc, không sửa code |
| Baseline | Branch `feat/sprint-13-plugin-inventory`, HEAD `453e9017` + working tree Sprint 13 + Sprint 22 W1–W10 (uncommitted; QA không commit/push) |
| Môi trường | Windows 10, JDK 21 / Quarkus `quarkus-run.jar` `:8090`, PostgreSQL 16 `openerp-postgres-primary` DB `openerp_qa_s22`, Redis `openerp-redis`, web dist `src/frontend/web/dist/web/browser` qua nginx `:4200`, Playwright Chromium Desktop `1440x1000` / Mobile `390x844` |

## 1. Hiện tượng và bằng chứng

Gọi `GET /api/v1/employee/config/fields`: HTTP 500 `INTERNAL_SERVER_ERROR`; backend log `SQLGrammarException` với SQL `select efce1_0.field_key, efce1_0.id, ... from plg_employee_field_config` → `ERROR: column efce1_0.id does not exist`. Bảng `plg_employee_field_config` chỉ có các cột `tenant_id, field_key, editable_by_employee, requires_approval, sort_order, updated_by, updated_at` (không có `id`); entity `EmployeeFieldConfigEntity` khai báo `@Id UUID id` và `@Id String fieldKey`.

Bằng chứng: [bug-697-employee-config-fields-500.log](../08_testing/evidence/s22-qa-2026-12-17/bug-697-employee-config-fields-500.log) · [qa-browser-flows.log](../08_testing/evidence/s22-qa-2026-12-17/qa-browser-flows.log) · [f06-employee-desktop.png](../08_testing/evidence/s22-qa-2026-12-17/f06-employee-desktop.png).

## 2. Các bước tái hiện

1. Gọi `GET /api/v1/employee/config/fields` bằng token TENANT_ADMIN.
2. Quan sát HTTP 500 `INTERNAL_SERVER_ERROR`; backend log `21:58:52` có `ERROR: column efce1_0.id does not exist` khi select từ `plg_employee_field_config`.
3. Đọc read-only `information_schema.columns` cho `plg_employee_field_config`: không có cột `id`; đối chiếu entity `EmployeeFieldConfigEntity` có `@Id id` + `@Id fieldKey`.

## 3. Expected / Actual

- **Expected:** Endpoint trả 200 danh sách cấu hình trường (hoặc seed mặc định) đúng schema; không 500; UI Employee không lỗi network khi mở tab cấu hình.
- **Actual:** HTTP 500 SQLGrammarException; UI Employee nhận 500 (cùng 4 lỗi 500 khác khi mở màn hình).

## 4. Hệ quả và hướng xử lý đề xuất

- **Hệ quả:** Chặn cấu hình trường nhân viên/self-service field config (AC-S22-06); là lỗi mapping schema nghiêm trọng giữa entity và bảng.
- **Đề xuất:** Sửa mapping `EmployeeFieldConfigEntity` khớp schema thật (dùng khóa chính phù hợp `field_key`/`tenant_id` hoặc thêm cột `id` qua migration được duyệt); kiểm tra lại các thao tác đọc/ghi field config; thêm test integration PostgreSQL cho endpoint.
- **QA/PM gate:** QA không tự sửa code/không tự đóng bug; chuyển PM giao owner, sau khi fix phải retest trên đúng baseline và cập nhật cùng TR-S22-001 (giữ lịch sử Fail cũ).

## 5. Fix

> Trạng thái fix: **In Review** — Developer đã triển khai và kiểm chứng cục bộ; chờ QA retest và cập nhật TR-S22-001. Bug chưa được đóng/Verified.

### 5.1 Nguyên nhân gốc

`EmployeeFieldConfigEntity` khai báo khóa chính không khớp DDL bảng `plg_employee_field_config` (khóa phức hợp `(tenant_id, field_key)`, không có cột `id`) nên Hibernate sinh SQL chứa `efce1_0.id` → `SQLGrammarException: column efce1_0.id does not exist`. Ngoài ra đường insert entity khóa phức hợp cố sinh thêm `id` nên PUT field config cũng lỗi.

### 5.2 Thay đổi đã thực hiện

- `plugins/employee/src/main/java/com/vn9melody/openerp/plugins/employee/entity/EmployeeFieldConfigEntity.java`: map đúng khóa phức hợp bằng `@IdClass(EmployeeFieldConfigEntity.Key.class)` với `@Id tenant_id` + `@Id field_key`; bỏ field `id` không tồn tại; thêm lớp `Key` có constructor rỗng, `equals`/`hashCode`; cập nhật `from`.
- `plugins/employee/src/main/java/com/vn9melody/openerp/plugins/employee/repository/EmployeeRepository.java`: `insert` chỉ sinh `id` khi entity có field `id`; `applyTypedUpdate` hỗ trợ entity không có `id` bằng `WHERE` theo khóa trong `where` (tenant_id + field_key), thực thi JPQL bulk update và trả projection đã overlay.

### 5.3 Kiểm chứng

- Build: `mvn -o -f plugins/pom.xml install -DskipTests -q` → exit 0; `mvn -o -f plugins/employee/pom.xml install -DskipTests -q` (sau fix bổ sung `EmployeeRepository.insert`) → exit 0; `mvn -o -f src/backend/pom.xml -DskipTests package -q` → exit 0.
- Test trên PostgreSQL 16 thật (`openerp-postgres-primary`, DB `openerp_test_s22_fix` drop/create sạch) + Redis thật (`openerp-redis`), không dùng H2/mock DB: Tests run: 25, Failures: 0, Errors: 0, Skipped: 0 — BUILD SUCCESS (02:10 min, 2026-12-17 23:06:06 +07:00): S22BugFixIntegrationTest 4/4 PASS, ModuleRegistryTest 5/5 PASS, ModuleFoundationIntegrationTest 4/4 PASS, PublicSurfaceFlowIntegrationTest 4/4 PASS, CrossPluginEntityWritePortIntegrationTest 2/2 PASS, InventoryOutboxPublisherIntegrationTest 1/1 PASS, ModuleBoundaryArchitectureTest 5/5 PASS.
- `S22BugFixIntegrationTest.employeeUpdateAndListsPersist` PASS phần field config: `GET /api/v1/employee/config/fields` 200 `EMPLOYEE_FIELD_CONFIG_LIST_SUCCESS` (không còn lỗi cột `efce1_0.id`) → `PUT /api/v1/employee/config/fields` lần 1 chèn `phone` (sort_order=7, editable=true) 200 `EMPLOYEE_FIELD_CONFIG_UPDATED`, lần 2 cập nhật `phone` (sort_order=9, requires_approval=true) 200 → SQL thật `plg_employee_field_config` có đúng 1 dòng `phone` với `sort_order=9`, `requires_approval=true`.

Test tự động liên quan:

```
docker exec openerp-postgres-primary psql -U openerp -d postgres -c "DROP DATABASE IF EXISTS openerp_test_s22_fix;" -c "CREATE DATABASE openerp_test_s22_fix OWNER openerp;"
QUARKUS_DATASOURCE_JDBC_URL=jdbc:postgresql://localhost:5432/openerp_test_s22_fix \
QUARKUS_DATASOURCE_READ_JDBC_URL=jdbc:postgresql://localhost:5432/openerp_test_s22_fix \
OPENERP_DATASOURCE_READ_ENABLED=false OPENERP_DATASOURCE_DEDICATED_ENABLED=false \
mvn -o -f src/backend/pom.xml test -Dtest="S22BugFixIntegrationTest,ModuleRegistryTest,ModuleFoundationIntegrationTest,PublicSurfaceFlowIntegrationTest,CrossPluginEntityWritePortIntegrationTest,InventoryOutboxPublisherIntegrationTest,ModuleBoundaryArchitectureTest" -DfailIfNoTests=false
```

### 5.4 Ghi chú bàn giao

- Không đổi DDL/migration; entity được map lại đúng bảng hiện hữu.
- QA retest màn hình cấu hình field nhân viên: GET danh sách, chỉnh sửa nhiều field, lưu và tải lại sau F5.

## 6. QA retest TR-S22-001 1.1 (2026-12-17) — Pass / Verified/Done

**Baseline retest:** branch `feat/sprint-13-plugin-inventory`, HEAD `453e9017` + working tree fix round (uncommitted), QA backend jar `:8090` + PostgreSQL `openerp_qa_s22` + Redis + web dist same-origin `:4200`; tenant `qa-s22-demo` seed qua API chính thức (`scripts/qa/s22-api-seed.mjs` 53 Pass/0 Fail/7 Info). Kết quả tổng: API 54 Pass/2 Fail (2 Fail do BUG-704), Browser 30 Pass/1 Fail (1 Fail do BUG-705). Chi tiết TR-S22-001 1.1.

- **API/DB:** B697-1 Pass — `GET /api/v1/employee/config/fields` → 200 `EMPLOYEE_FIELD_CONFIG_LIST_SUCCESS` (không 500); B697-2 Pass — `PUT` cấu hình `phone` (insert) → 200 `EMPLOYEE_FIELD_CONFIG_UPDATED`, GET thấy `phone` sort 7 editable true approval false; B697-3 Pass — `PUT` lần 2 (update) sort 9 `requires_approval=true`, DB đúng 1 dòng — [qa-retest-api.log](../08_testing/evidence/s22-qa-2026-12-17/retest/qa-retest-api.log), [qa-retest-db-readonly-snapshot.log](../08_testing/evidence/s22-qa-2026-12-17/retest/qa-retest-db-readonly-snapshot.log).
- **UI:** `F06-697-1` Pass — `/settings/apps/employee` tab cấu hình trường bật/tắt + lưu (`PUT` 200) + F5 giữ giá trị; ảnh [retest-f06-employee-field-config-desktop.png](../08_testing/evidence/s22-qa-2026-12-17/retest/retest-f06-employee-field-config-desktop.png).
- **Kết luận:** lỗi 500 và lưu cấu hình trường nhân viên hoạt động — **Verified/Done**.

## 7. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-17 | QA tạo bug từ kết quả chạy thật TR-S22-001 1.0; trạng thái Open | QA run 2026-12-17; evidence `../08_testing/evidence/s22-qa-2026-12-17/` |
| 0.2 | 2026-12-17 | Developer fix theo work order PM; thêm mục 5 Fix, chuyển trạng thái **In Review** (chờ QA retest) | Developer fix Sprint 22 — xem mục 5 |
| 0.3 | 2026-12-17 | QA retest trên baseline fix (TR-S22-001 1.1): Pass phần lỗi gốc — chuyển trạng thái **Verified/Done** (PM tự quyết đóng item) | QA retest 2026-12-17; TR-S22-001 1.1; evidence `../08_testing/evidence/s22-qa-2026-12-17/retest/` |
