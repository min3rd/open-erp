# [BUG-699] Deep link theo `screen.route` trong ui-manifest của `org-structure` (`/apps/organization`) và `office-webapp` (`/apps/office`) hiện `#module-screen-not-found`

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-699 / Bug / Sprint 22 — `sprint_22_modular_monolith` |
| Severity / trạng thái | **Medium** / **Verified/Done (QA retest Pass tại TR-S22-001 1.1, 2026-12-17)** — QA retest Pass trên baseline fix; PM đối soát đóng item |
| Reporter / owner đề xuất | `sdlc-qa` (TR-S22-001 1.0) / `sdlc-developer` / `sdlc-architect` — Module manifest route vs Core module screen host (`module-screen-host`, `ModuleHostService`) |
| AC / dependency | AC-S22-05 — [CONF-S22-001](../04_confirmation/01_CONF-S22-001_sprint_22_scope_and_ac.md); [TR-S22-001](../08_testing/02_TR-S22-001_modular_monolith_acceptance.md); [TASK-697](TASK-697_W10_monolith_tests_arch_static_qa_handoff.md) |
| Component / write scope đề xuất | UI manifest route + Core module host deep-link resolution — QA chỉ đọc, không sửa code |
| Baseline | Branch `feat/sprint-13-plugin-inventory`, HEAD `453e9017` + working tree Sprint 13 + Sprint 22 W1–W10 (uncommitted; QA không commit/push) |
| Môi trường | Windows 10, JDK 21 / Quarkus `quarkus-run.jar` `:8090`, PostgreSQL 16 `openerp-postgres-primary` DB `openerp_qa_s22`, Redis `openerp-redis`, web dist `src/frontend/web/dist/web/browser` qua nginx `:4200`, Playwright Chromium Desktop `1440x1000` / Mobile `390x844` |

## 1. Hiện tượng và bằng chứng

Manifest trả `org-structure -> /apps/organization` và `office-webapp -> /apps/office`; mở trực tiếp 2 URL này bị chuyển thành `/settings/apps/organization` và `/settings/apps/office` và hiển thị `#module-screen-not-found` (“Không tìm thấy phân hệ.”). Trong khi đó route theo module key `/apps/org-structure` → `/settings/apps/org-structure` và `/apps/office-webapp` → `/settings/apps/office-webapp` hoạt động; menu sidebar dùng `/settings/apps/<module_key>` cũng hoạt động.

Bằng chứng: [bug-699-manifest-route-deeplink-mismatch.log](../08_testing/evidence/s22-qa-2026-12-17/bug-699-manifest-route-deeplink-mismatch.log) · [f06-org-manifest-route-not-found-desktop.png](../08_testing/evidence/s22-qa-2026-12-17/f06-org-manifest-route-not-found-desktop.png) · [f06-office-manifest-route-not-found-desktop.png](../08_testing/evidence/s22-qa-2026-12-17/f06-office-manifest-route-not-found-desktop.png).

## 2. Các bước tái hiện

1. Lấy manifest `GET /api/v1/modules/ui-manifest`: quan sát `org-structure` route `/apps/organization`, `office-webapp` route `/apps/office` (khác `module_key`).
2. Mở `/apps/organization` (Desktop) → URL `/settings/apps/organization`, DOM có `#module-screen-not-found`, text “Không tìm thấy phân hệ.” (ảnh `f06-org-manifest-route-not-found-desktop.png`).
3. Mở `/apps/office` → URL `/settings/apps/office`, cùng `#module-screen-not-found` (ảnh `f06-office-manifest-route-not-found-desktop.png`).
4. Mở `/apps/org-structure` và `/apps/office-webapp` → tải đúng màn hình module (không not-found), chứng minh lỗi ở route manifest/deep-link không khớp module key.

## 3. Expected / Actual

- **Expected:** Mọi route module do ui-manifest công bố phải mở được màn hình tương ứng (hoặc redirect canonical đúng) khi deep-link/F5/Bookmark; route path khớp module key hoặc Core host resolve theo manifest route đúng.
- **Actual:** 2/10 module route công bố bị not-found khi deep-link; người dùng/bookmark theo manifest route thấy “Không tìm thấy phân hệ.”.

## 4. Hệ quả và hướng xử lý đề xuất

- **Hệ quả:** Vi phạm AC-S22-05 “route module … hoạt động/deep link hợp lý”; routes sidebar vẫn dùng được nên mức độ Medium (không chặn mở module từ menu).
- **Đề xuất:** Đồng bộ route manifest với module_key (ví dụ `/apps/org-structure`, `/apps/office-webapp`) hoặc bổ sung alias/redirect `/apps/organization`→`/settings/apps/org-structure`, `/apps/office`→`/settings/apps/office-webapp` trong Core host; thêm test deep link cho đủ 10 module route từ manifest.
- **QA/PM gate:** QA không tự sửa code/không tự đóng bug; chuyển PM giao owner, sau khi fix phải retest trên đúng baseline và cập nhật cùng TR-S22-001 (giữ lịch sử Fail cũ).

## 5. Fix

> Trạng thái fix: **In Review** — Developer đã triển khai và kiểm chứng cục bộ; chờ QA retest và cập nhật TR-S22-001. Bug chưa được đóng/Verified.

### 5.1 Nguyên nhân gốc

`ModuleRegistry` khai báo route màn hình `org-structure` là `/apps/organization` và `office-webapp` là `/apps/office`, không khớp module key/canonical host path (`/apps/org-structure`, `/apps/office-webapp`); deep link theo `screen.route` trong ui-manifest rơi vào `#module-screen-not-found`.

### 5.2 Thay đổi đã thực hiện

- `src/backend/src/main/java/com/vn9melody/openerp/core/module/ModuleRegistry.java`: đặt route màn hình canonical `org-structure` = `/apps/org-structure`, `office-webapp` = `/apps/office-webapp` (khớp module key).
- `src/frontend/web/src/app/core/guards/legacy-module-redirect.guard.ts`: thêm alias legacy `organization` → `org-structure`, `office` → `office-webapp`; `/apps/<key>/...` được redirect sang `/settings/apps/<canonical><phần còn lại>` để bookmark cũ vẫn mở đúng màn hình.
- Tests: `ModuleRegistryTest` và `ModuleFoundationIntegrationTest.tenantModuleDiscoveryAndUiManifest` assert route canonical mới cho `org-structure` và `office-webapp`.

### 5.3 Kiểm chứng

- Build: `mvn -o -f plugins/pom.xml install -DskipTests -q` → exit 0; `mvn -o -f plugins/employee/pom.xml install -DskipTests -q` (sau fix bổ sung `EmployeeRepository.insert`) → exit 0; `mvn -o -f src/backend/pom.xml -DskipTests package -q` → exit 0.
- Test trên PostgreSQL 16 thật (`openerp-postgres-primary`, DB `openerp_test_s22_fix` drop/create sạch) + Redis thật (`openerp-redis`), không dùng H2/mock DB: Tests run: 25, Failures: 0, Errors: 0, Skipped: 0 — BUILD SUCCESS (02:10 min, 2026-12-17 23:06:06 +07:00): S22BugFixIntegrationTest 4/4 PASS, ModuleRegistryTest 5/5 PASS, ModuleFoundationIntegrationTest 4/4 PASS, PublicSurfaceFlowIntegrationTest 4/4 PASS, CrossPluginEntityWritePortIntegrationTest 2/2 PASS, InventoryOutboxPublisherIntegrationTest 1/1 PASS, ModuleBoundaryArchitectureTest 5/5 PASS.
- `ModuleRegistryTest` PASS (assert `/apps/org-structure`, `/apps/office-webapp`); `ModuleFoundationIntegrationTest.tenantModuleDiscoveryAndUiManifest` PASS (ui-manifest trả route canonical cho 2 module).
- Build frontend: `npm --prefix src/frontend/web run build -- --configuration production` → exit 0 (chỉ còn cảnh báo budget bundle sẵn có 886.02 kB > 800 kB); `node scripts/build-web-sme.mjs` → exit 0 (10 module bundle + dist web, 270.1s).
- `node scripts/check-i18n-parity.mjs` → exit 0; các key form mới hiện diện đủ 14 locale (kiểm tra riêng file JSON).
- Static scan file frontend đã sửa: không `console.error`, không native `fetch(`, không emoji, không tạo `.spec.ts`.
- Chưa chạy Playwright smoke trong môi trường fix; QA retest giao diện trên baseline mới theo TR-S22-001.

Test tự động liên quan:

```
docker exec openerp-postgres-primary psql -U openerp -d postgres -c "DROP DATABASE IF EXISTS openerp_test_s22_fix;" -c "CREATE DATABASE openerp_test_s22_fix OWNER openerp;"
QUARKUS_DATASOURCE_JDBC_URL=jdbc:postgresql://localhost:5432/openerp_test_s22_fix \
QUARKUS_DATASOURCE_READ_JDBC_URL=jdbc:postgresql://localhost:5432/openerp_test_s22_fix \
OPENERP_DATASOURCE_READ_ENABLED=false OPENERP_DATASOURCE_DEDICATED_ENABLED=false \
mvn -o -f src/backend/pom.xml test -Dtest="S22BugFixIntegrationTest,ModuleRegistryTest,ModuleFoundationIntegrationTest,PublicSurfaceFlowIntegrationTest,CrossPluginEntityWritePortIntegrationTest,InventoryOutboxPublisherIntegrationTest,ModuleBoundaryArchitectureTest" -DfailIfNoTests=false
```

### 5.4 Ghi chú bàn giao

- Thay đổi route trong static manifest là contract hiển thị của Core; giữ redirect tương thích cho URL cũ `/apps/organization`, `/apps/office`.
- QA retest deep link từ ui-manifest cho `org-structure`, `office-webapp` (Desktop + Mobile) và kiểm tra redirect URL cũ.

## 6. QA retest TR-S22-001 1.1 (2026-12-17) — Pass / Verified/Done

**Baseline retest:** branch `feat/sprint-13-plugin-inventory`, HEAD `453e9017` + working tree fix round (uncommitted), QA backend jar `:8090` + PostgreSQL `openerp_qa_s22` + Redis + web dist same-origin `:4200`; tenant `qa-s22-demo` seed qua API chính thức (`scripts/qa/s22-api-seed.mjs` 53 Pass/0 Fail/7 Info). Kết quả tổng: API 54 Pass/2 Fail (2 Fail do BUG-704), Browser 30 Pass/1 Fail (1 Fail do BUG-705). Chi tiết TR-S22-001 1.1.

- **API/DB:** S-04 Pass — `GET /api/v1/ui-manifest` contract `1.0`, entry tĩnh không token, route chuẩn `org-structure:/apps/org-structure`, `office-webapp:/apps/office-webapp` (12 screens) — [qa-retest-api.log](../08_testing/evidence/s22-qa-2026-12-17/retest/qa-retest-api.log), [qa-retest-boot.log](../08_testing/evidence/s22-qa-2026-12-17/retest/qa-retest-boot.log).
- **UI Desktop:** `F06-699-1` Pass — deep link `/apps/org-structure` mở màn hình org-structure (không not-found, thấy dữ liệu QA-S22-BR/DEPT); `F06-699-2` Pass — legacy `/apps/organization` redirect `/settings/apps/org-structure`, F5 giữ màn hình; `F06-699-3` Pass — deep link `/apps/office-webapp` mở module office-webapp; `F06-699-4` Pass — legacy `/apps/office` redirect `/settings/apps/office-webapp`. Ảnh: [retest-f06-org-structure-deeplink-desktop.png](../08_testing/evidence/s22-qa-2026-12-17/retest/retest-f06-org-structure-deeplink-desktop.png), [retest-f06-org-legacy-redirect-desktop.png](../08_testing/evidence/s22-qa-2026-12-17/retest/retest-f06-org-legacy-redirect-desktop.png), [retest-f06-office-webapp-deeplink-desktop.png](../08_testing/evidence/s22-qa-2026-12-17/retest/retest-f06-office-webapp-deeplink-desktop.png), [retest-f06-office-legacy-redirect-desktop.png](../08_testing/evidence/s22-qa-2026-12-17/retest/retest-f06-office-legacy-redirect-desktop.png).
- **Kết luận:** route manifest khớp deep link + redirect legacy hoạt động — **Verified/Done**.

## 7. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-17 | QA tạo bug từ kết quả chạy thật TR-S22-001 1.0; trạng thái Open | QA run 2026-12-17; evidence `../08_testing/evidence/s22-qa-2026-12-17/` |
| 0.2 | 2026-12-17 | Developer fix theo work order PM; thêm mục 5 Fix, chuyển trạng thái **In Review** (chờ QA retest) | Developer fix Sprint 22 — xem mục 5 |
| 0.3 | 2026-12-17 | QA retest trên baseline fix (TR-S22-001 1.1): Pass phần lỗi gốc — chuyển trạng thái **Verified/Done** (PM tự quyết đóng item) | QA retest 2026-12-17; TR-S22-001 1.1; evidence `../08_testing/evidence/s22-qa-2026-12-17/retest/` |
