# [BUG-696] `GET /api/v1/employee/privacy/requests` trả 500 do HQL `ORDER BY e.createdAt` không tồn tại trên `EmployeePrivacyRequestEntity`

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-696 / Bug / Sprint 22 — `sprint_22_modular_monolith` |
| Severity / trạng thái | **High** / **Verified/Done (QA retest Pass tại TR-S22-001 1.1, 2026-12-17)** — QA retest Pass trên baseline fix; PM đối soát đóng item |
| Reporter / owner đề xuất | `sdlc-qa` (TR-S22-001 1.0) / `sdlc-developer` — Employee module (`plugins/employee/.../EmployeeQueries.java`, entity mapping) |
| AC / dependency | AC-S22-06 — [CONF-S22-001](../04_confirmation/01_CONF-S22-001_sprint_22_scope_and_ac.md); [TR-S22-001](../08_testing/02_TR-S22-001_modular_monolith_acceptance.md); [TASK-697](TASK-697_W10_monolith_tests_arch_static_qa_handoff.md) |
| Component / write scope đề xuất | Employee module — privacy requests list — QA chỉ đọc, không sửa code |
| Baseline | Branch `feat/sprint-13-plugin-inventory`, HEAD `453e9017` + working tree Sprint 13 + Sprint 22 W1–W10 (uncommitted; QA không commit/push) |
| Môi trường | Windows 10, JDK 21 / Quarkus `quarkus-run.jar` `:8090`, PostgreSQL 16 `openerp-postgres-primary` DB `openerp_qa_s22`, Redis `openerp-redis`, web dist `src/frontend/web/dist/web/browser` qua nginx `:4200`, Playwright Chromium Desktop `1440x1000` / Mobile `390x844` |

## 1. Hiện tượng và bằng chứng

Gọi `GET /api/v1/employee/privacy/requests?page=0&size=10`: HTTP 500 `INTERNAL_SERVER_ERROR`; backend log `UnknownPathException: Could not resolve attribute 'createdAt' of 'EmployeePrivacyRequestEntity' ... ORDER BY e.createdAt DESC`.

Bằng chứng: [bug-696-employee-privacy-requests-500.log](../08_testing/evidence/s22-qa-2026-12-17/bug-696-employee-privacy-requests-500.log) · [qa-browser-flows.log](../08_testing/evidence/s22-qa-2026-12-17/qa-browser-flows.log) · [f06-employee-desktop.png](../08_testing/evidence/s22-qa-2026-12-17/f06-employee-desktop.png).

## 2. Các bước tái hiện

1. Gọi `GET /api/v1/employee/privacy/requests?page=0&size=10` bằng token TENANT_ADMIN.
2. Quan sát HTTP 500 `INTERNAL_SERVER_ERROR`; backend log quanh thời điểm gọi có `UnknownPathException createdAt` của `EmployeePrivacyRequestEntity`.
3. Đối chiếu entity không có attribute `createdAt` trong khi query paged dùng `ORDER BY e.createdAt DESC`.

## 3. Expected / Actual

- **Expected:** Endpoint trả 200 danh sách privacy request (phân trang) hoặc 400 hợp lệ; không 500.
- **Actual:** HTTP 500; UI Employee nhận lỗi network 500 khi mở màn hình.

## 4. Hệ quả và hướng xử lý đề xuất

- **Hệ quả:** Chặn phần privacy của Employee (AC-S22-06 employee privacy); UI không hiển thị yêu cầu quyền riêng tư.
- **Đề xuất:** Sửa query/sort theo cột thực có hoặc bổ sung mapping `created_at`; thêm test API tích hợp trên PostgreSQL thật.
- **QA/PM gate:** QA không tự sửa code/không tự đóng bug; chuyển PM giao owner, sau khi fix phải retest trên đúng baseline và cập nhật cùng TR-S22-001 (giữ lịch sử Fail cũ).

## 5. Fix

> Trạng thái fix: **In Review** — Developer đã triển khai và kiểm chứng cục bộ; chờ QA retest và cập nhật TR-S22-001. Bug chưa được đóng/Verified.

### 5.1 Nguyên nhân gốc

JPQL `ORDER BY e.createdAt DESC` của danh sách privacy request tham chiếu field `createdAt` chưa được khai báo trên `EmployeePrivacyRequestEntity` (cột `created_at` có trong DDL) → Hibernate `UnknownPathException: created_at` → 500.

### 5.2 Thay đổi đã thực hiện

- `plugins/employee/src/main/java/com/vn9melody/openerp/plugins/employee/entity/EmployeePrivacyRequestEntity.java`: thêm `@Column(name = "created_at", nullable = true) public Instant createdAt;`.

### 5.3 Kiểm chứng

- Build: `mvn -o -f plugins/pom.xml install -DskipTests -q` → exit 0; `mvn -o -f plugins/employee/pom.xml install -DskipTests -q` (sau fix bổ sung `EmployeeRepository.insert`) → exit 0; `mvn -o -f src/backend/pom.xml -DskipTests package -q` → exit 0.
- Test trên PostgreSQL 16 thật (`openerp-postgres-primary`, DB `openerp_test_s22_fix` drop/create sạch) + Redis thật (`openerp-redis`), không dùng H2/mock DB: Tests run: 25, Failures: 0, Errors: 0, Skipped: 0 — BUILD SUCCESS (02:10 min, 2026-12-17 23:06:06 +07:00): S22BugFixIntegrationTest 4/4 PASS, ModuleRegistryTest 5/5 PASS, ModuleFoundationIntegrationTest 4/4 PASS, PublicSurfaceFlowIntegrationTest 4/4 PASS, CrossPluginEntityWritePortIntegrationTest 2/2 PASS, InventoryOutboxPublisherIntegrationTest 1/1 PASS, ModuleBoundaryArchitectureTest 5/5 PASS.
- `S22BugFixIntegrationTest.employeeUpdateAndListsPersist` PASS phần privacy: `POST /api/v1/employee/privacy/requests` 200 `EMPLOYEE_PRIVACY_REQUEST_CREATED` → `GET /api/v1/employee/privacy/requests?page=0&size=10` 200 `EMPLOYEE_PRIVACY_REQUEST_LIST_SUCCESS`, `data.items` có `created_at` khác null; không còn 500.

Test tự động liên quan:

```
docker exec openerp-postgres-primary psql -U openerp -d postgres -c "DROP DATABASE IF EXISTS openerp_test_s22_fix;" -c "CREATE DATABASE openerp_test_s22_fix OWNER openerp;"
QUARKUS_DATASOURCE_JDBC_URL=jdbc:postgresql://localhost:5432/openerp_test_s22_fix \
QUARKUS_DATASOURCE_READ_JDBC_URL=jdbc:postgresql://localhost:5432/openerp_test_s22_fix \
OPENERP_DATASOURCE_READ_ENABLED=false OPENERP_DATASOURCE_DEDICATED_ENABLED=false \
mvn -o -f src/backend/pom.xml test -Dtest="S22BugFixIntegrationTest,ModuleRegistryTest,ModuleFoundationIntegrationTest,PublicSurfaceFlowIntegrationTest,CrossPluginEntityWritePortIntegrationTest,InventoryOutboxPublisherIntegrationTest,ModuleBoundaryArchitectureTest" -DfailIfNoTests=false
```

### 5.4 Ghi chú bàn giao

- Không thêm migration; chỉ map field với cột `created_at` đã có trong DDL V12.
- QA retest danh sách privacy requests (F-06) và các thao tác hoàn tất/xuất nếu có.

## 6. QA retest TR-S22-001 1.1 (2026-12-17) — Pass / Verified/Done

**Baseline retest:** branch `feat/sprint-13-plugin-inventory`, HEAD `453e9017` + working tree fix round (uncommitted), QA backend jar `:8090` + PostgreSQL `openerp_qa_s22` + Redis + web dist same-origin `:4200`; tenant `qa-s22-demo` seed qua API chính thức (`scripts/qa/s22-api-seed.mjs` 53 Pass/0 Fail/7 Info). Kết quả tổng: API 54 Pass/2 Fail (2 Fail do BUG-704), Browser 30 Pass/1 Fail (1 Fail do BUG-705). Chi tiết TR-S22-001 1.1.

- **API/DB:** B696-1 Pass — `GET /api/v1/employee/privacy/requests` → 200 `EMPLOYEE_PRIVACY_REQUEST_LIST_SUCCESS` (count=1); B696-2 Pass — tạo privacy request → 200 `EMPLOYEE_PRIVACY_REQUEST_CREATED`, list chứa request mới với `created_at` not null (count=2) — [qa-retest-api.log](../08_testing/evidence/s22-qa-2026-12-17/retest/qa-retest-api.log).
- **UI:** `F06-694-1` Pass — màn hình nhân sự không còn 500 ở nhóm privacy; ảnh [retest-f06-employee-desktop.png](../08_testing/evidence/s22-qa-2026-12-17/retest/retest-f06-employee-desktop.png).
- **Kết luận:** lỗi 500 danh sách privacy request đã hết — **Verified/Done**.

## 7. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-17 | QA tạo bug từ kết quả chạy thật TR-S22-001 1.0; trạng thái Open | QA run 2026-12-17; evidence `../08_testing/evidence/s22-qa-2026-12-17/` |
| 0.2 | 2026-12-17 | Developer fix theo work order PM; thêm mục 5 Fix, chuyển trạng thái **In Review** (chờ QA retest) | Developer fix Sprint 22 — xem mục 5 |
| 0.3 | 2026-12-17 | QA retest trên baseline fix (TR-S22-001 1.1): Pass phần lỗi gốc — chuyển trạng thái **Verified/Done** (PM tự quyết đóng item) | QA retest 2026-12-17; TR-S22-001 1.1; evidence `../08_testing/evidence/s22-qa-2026-12-17/retest/` |
