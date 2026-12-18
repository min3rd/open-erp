# [BUG-692] PUT cập nhật hồ sơ nhân viên trả 200 `EMPLOYEE_UPDATED` nhưng không lưu DB (mất cập nhật)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-692 / Bug / Sprint 22 — `sprint_22_modular_monolith` |
| Severity / trạng thái | **High** / **Verified/Done (QA retest Pass tại TR-S22-001 1.1, 2026-12-17)** — QA retest Pass trên baseline fix; PM đối soát đóng item |
| Reporter / owner đề xuất | `sdlc-qa` (TR-S22-001 1.0) / `sdlc-developer` — Employee module (`plugins/employee/.../EmployeeRepository.java`, `EmployeeService.updateEmployee`) |
| AC / dependency | AC-S22-06 — [CONF-S22-001](../04_confirmation/01_CONF-S22-001_sprint_22_scope_and_ac.md); [TR-S22-001](../08_testing/02_TR-S22-001_modular_monolith_acceptance.md); [TASK-697](TASK-697_W10_monolith_tests_arch_static_qa_handoff.md) |
| Component / write scope đề xuất | Employee module — cập nhật profile nhân viên — QA chỉ đọc, không sửa code |
| Baseline | Branch `feat/sprint-13-plugin-inventory`, HEAD `453e9017` + working tree Sprint 13 + Sprint 22 W1–W10 (uncommitted; QA không commit/push) |
| Môi trường | Windows 10, JDK 21 / Quarkus `quarkus-run.jar` `:8090`, PostgreSQL 16 `openerp-postgres-primary` DB `openerp_qa_s22`, Redis `openerp-redis`, web dist `src/frontend/web/dist/web/browser` qua nginx `:4200`, Playwright Chromium Desktop `1440x1000` / Mobile `390x844` |

## 1. Hiện tượng và bằng chứng

`PUT /api/v1/employee/employees/{id}` với `{full_name:"QA S22 Persist Check"}` trả HTTP 200 `EMPLOYEE_UPDATED`, response `full_name=QA S22 Persist Check`; nhưng `GET /api/v1/employee/employees/{id}` mới trả `full_name="Nguyễn Văn QA S22"`; DB `plg_employee_profiles.full_name` giữ nguyên giá trị cũ.

Bằng chứng: [bug-692-employee-update-not-persisted.log](../08_testing/evidence/s22-qa-2026-12-17/bug-692-employee-update-not-persisted.log) · [qa-db-readonly-snapshot.log](../08_testing/evidence/s22-qa-2026-12-17/qa-db-readonly-snapshot.log).

## 2. Các bước tái hiện

1. Dùng seed QA employee `S22EMP001` (id `3d581bf0-6bbb-46af-b486-bbbb40f8f7e9`, `full_name="Nguyễn Văn QA S22"`).
2. Gọi `PUT /api/v1/employee/employees/{id}` body `{ "full_name": "QA S22 Persist Check" }` bằng token TENANT_ADMIN.
3. Quan sát HTTP 200, `code=EMPLOYEE_UPDATED`, body response `full_name=QA S22 Persist Check`.
4. Gọi `GET /api/v1/employee/employees/{id}` và `SELECT full_name FROM plg_employee_profiles WHERE id=...` → đều là `Nguyễn Văn QA S22`.

## 3. Expected / Actual

- **Expected:** Cập nhật profile được lưu DB; response, GET mới và DB đều phản ánh giá trị mới; nếu lỗi phải trả lỗi thay vì báo thành công.
- **Actual:** API báo thành công với dữ liệu mới trong response nhưng mọi thay đổi biến mất; người dùng bị mất cập nhật âm thầm.

## 4. Hệ quả và hướng xử lý đề xuất

- **Hệ quả:** Chặn regression AC-S22-06 (employee profile/assignment/self) và gây mất dữ liệu người dùng khi lưu; thuộc nhóm rủi ro dirty-tracking W10 §4.10 mục 5 (`EmployeeRepository.update` dùng `TypedStore.set` reflection + flush).
- **Đề xuất:** Chuyển EmployeeRepository update/bulk sang JPQL bulk update hoặc dirty-tracking đúng; thêm test integration PostgreSQL xác nhận PUT→GET/DB; QA retest cùng TR.
- **QA/PM gate:** QA không tự sửa code/không tự đóng bug; chuyển PM giao owner, sau khi fix phải retest trên đúng baseline và cập nhật cùng TR-S22-001 (giữ lịch sử Fail cũ).

## 5. Fix

> Trạng thái fix: **In Review** — Developer đã triển khai và kiểm chứng cục bộ; chờ QA retest và cập nhật TR-S22-001. Bug chưa được đóng/Verified.

### 5.1 Nguyên nhân gốc

`EmployeeRepository.update/bulk` gán field trên managed entity bằng reflection rồi `flush()`; Quarkus Hibernate bytecode enhancement không theo dõi thay đổi reflection nên PUT trả 200 `EMPLOYEE_UPDATED` nhưng không ghi DB.

### 5.2 Thay đổi đã thực hiện

- `plugins/employee/src/main/java/com/vn9melody/openerp/plugins/employee/repository/EmployeeRepository.java`: thay update/bulk bằng `applyTypedUpdate(Write, boolean)` dùng JPQL bulk `UPDATE` typed; entity có `id` thì `UPDATE ... WHERE tenantId=:tenantId AND id IN :ids` + `flush()/clear()` + đọc lại theo id; entity khóa phức hợp (field config/campaign recipient) dùng điều kiện `where` và overlay projection; kiểm tra `updated == 0` trả rỗng.
- `plugins/employee/src/main/java/com/vn9melody/openerp/plugins/employee/repository/EmployeeRepository.java`: `insert` chỉ sinh/đặt trường `id` khi entity thực sự có cột `id`; entity khóa phức hợp bỏ qua `id` (sửa lỗi phát hiện khi test tạo campaign recipient/field config).
- `plugins/employee/src/main/java/com/vn9melody/openerp/plugins/employee/repository/TypedStore.java`: bổ sung `convertForField(Class<?>, String, Object)` cho tham số JPQL.

### 5.3 Kiểm chứng

- Build: `mvn -o -f plugins/pom.xml install -DskipTests -q` → exit 0; `mvn -o -f plugins/employee/pom.xml install -DskipTests -q` (sau fix bổ sung `EmployeeRepository.insert`) → exit 0; `mvn -o -f src/backend/pom.xml -DskipTests package -q` → exit 0.
- Test trên PostgreSQL 16 thật (`openerp-postgres-primary`, DB `openerp_test_s22_fix` drop/create sạch) + Redis thật (`openerp-redis`), không dùng H2/mock DB: Tests run: 25, Failures: 0, Errors: 0, Skipped: 0 — BUILD SUCCESS (02:10 min, 2026-12-17 23:06:06 +07:00): S22BugFixIntegrationTest 4/4 PASS, ModuleRegistryTest 5/5 PASS, ModuleFoundationIntegrationTest 4/4 PASS, PublicSurfaceFlowIntegrationTest 4/4 PASS, CrossPluginEntityWritePortIntegrationTest 2/2 PASS, InventoryOutboxPublisherIntegrationTest 1/1 PASS, ModuleBoundaryArchitectureTest 5/5 PASS.
- `S22BugFixIntegrationTest.employeeUpdateAndListsPersist` PASS: tạo nhân viên `ACTIVE` → `PUT /api/v1/employee/employees/{id}` đổi `full_name` 200 `EMPLOYEE_UPDATED`/`data.full_name` mới → `GET` trả giá trị mới → SQL thật `plg_employee_profiles.full_name` khớp giá trị đã cập nhật.

Test tự động liên quan:

```
docker exec openerp-postgres-primary psql -U openerp -d postgres -c "DROP DATABASE IF EXISTS openerp_test_s22_fix;" -c "CREATE DATABASE openerp_test_s22_fix OWNER openerp;"
QUARKUS_DATASOURCE_JDBC_URL=jdbc:postgresql://localhost:5432/openerp_test_s22_fix \
QUARKUS_DATASOURCE_READ_JDBC_URL=jdbc:postgresql://localhost:5432/openerp_test_s22_fix \
OPENERP_DATASOURCE_READ_ENABLED=false OPENERP_DATASOURCE_DEDICATED_ENABLED=false \
mvn -o -f src/backend/pom.xml test -Dtest="S22BugFixIntegrationTest,ModuleRegistryTest,ModuleFoundationIntegrationTest,PublicSurfaceFlowIntegrationTest,CrossPluginEntityWritePortIntegrationTest,InventoryOutboxPublisherIntegrationTest,ModuleBoundaryArchitectureTest" -DfailIfNoTests=false
```

### 5.4 Ghi chú bàn giao

- Bổ sung chống cập nhật/ràng buộc trạng thái cho các lệnh `EmployeeOperation` hiện có; không đổi API contract.
- QA retest PUT hồ sơ nhân viên (F-06) và kiểm tra DB/GET khớp nhau.

## 6. QA retest TR-S22-001 1.1 (2026-12-17) — Pass / Verified/Done

**Baseline retest:** branch `feat/sprint-13-plugin-inventory`, HEAD `453e9017` + working tree fix round (uncommitted), QA backend jar `:8090` + PostgreSQL `openerp_qa_s22` + Redis + web dist same-origin `:4200`; tenant `qa-s22-demo` seed qua API chính thức (`scripts/qa/s22-api-seed.mjs` 53 Pass/0 Fail/7 Info). Kết quả tổng: API 54 Pass/2 Fail (2 Fail do BUG-704), Browser 30 Pass/1 Fail (1 Fail do BUG-705). Chi tiết TR-S22-001 1.1.

- **API/DB:** B692-1…B692-4 Pass — `PUT /api/v1/employee/employees/{id}` trả 200 `EMPLOYEE_UPDATED` với `full_name` mới; `GET` sau PUT trả đúng tên mới; DB `plg_employee_profiles.full_name = "Nguyễn Văn QA S22 Đã Cập Nhật"`; danh sách employee phản ánh tên mới — [qa-retest-api.log](../08_testing/evidence/s22-qa-2026-12-17/retest/qa-retest-api.log), [qa-retest-db-readonly-snapshot.log](../08_testing/evidence/s22-qa-2026-12-17/retest/qa-retest-db-readonly-snapshot.log).
- **UI:** `F06-694-1` Pass — `/settings/apps/employee` (shadow DOM `#employee-screen-root`) hiển thị tên đã cập nhật; ảnh [retest-f06-employee-desktop.png](../08_testing/evidence/s22-qa-2026-12-17/retest/retest-f06-employee-desktop.png), [retest-f06-employee-mobile.png](../08_testing/evidence/s22-qa-2026-12-17/retest/retest-f06-employee-mobile.png). Ghi chú: UI gọi `GET /api/v1/employee/me` nhận 404 (không có link `/me` trong màn hình nhân sự, không chặn luồng).
- **Kết luận:** cập nhật nhân viên được lưu bền vững — **Verified/Done**.

## 7. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-17 | QA tạo bug từ kết quả chạy thật TR-S22-001 1.0; trạng thái Open | QA run 2026-12-17; evidence `../08_testing/evidence/s22-qa-2026-12-17/` |
| 0.2 | 2026-12-17 | Developer fix theo work order PM; thêm mục 5 Fix, chuyển trạng thái **In Review** (chờ QA retest) | Developer fix Sprint 22 — xem mục 5 |
| 0.3 | 2026-12-17 | QA retest trên baseline fix (TR-S22-001 1.1): Pass phần lỗi gốc — chuyển trạng thái **Verified/Done** (PM tự quyết đóng item) | QA retest 2026-12-17; TR-S22-001 1.1; evidence `../08_testing/evidence/s22-qa-2026-12-17/retest/` |
