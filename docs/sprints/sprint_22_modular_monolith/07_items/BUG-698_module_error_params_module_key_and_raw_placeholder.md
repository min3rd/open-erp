# [BUG-698] API module dùng `params.module_key` thay vì `params.module` theo DES-API; UI 409 hiện raw placeholder `{module}`

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-698 / Bug / Sprint 22 — `sprint_22_modular_monolith` |
| Severity / trạng thái | **Medium** / **Verified/Done (QA retest Pass tại TR-S22-001 1.1, 2026-12-17)** — QA retest Pass trên baseline fix; PM đối soát đóng item |
| Reporter / owner đề xuất | `sdlc-qa` (TR-S22-001 1.0) / `sdlc-developer` — Core module (`ModuleAccessFilter`, `TenantModuleService`) + Module admin UI (`module-admin.component.ts`) |
| AC / dependency | AC-S22-04, AC-S22-05 — [CONF-S22-001](../04_confirmation/01_CONF-S22-001_sprint_22_scope_and_ac.md); [TR-S22-001](../08_testing/02_TR-S22-001_modular_monolith_acceptance.md); [TASK-697](TASK-697_W10_monolith_tests_arch_static_qa_handoff.md) |
| Component / write scope đề xuất | Core module API + Module admin UI i18n error mapping — QA chỉ đọc, không sửa code |
| Baseline | Branch `feat/sprint-13-plugin-inventory`, HEAD `453e9017` + working tree Sprint 13 + Sprint 22 W1–W10 (uncommitted; QA không commit/push) |
| Môi trường | Windows 10, JDK 21 / Quarkus `quarkus-run.jar` `:8090`, PostgreSQL 16 `openerp-postgres-primary` DB `openerp_qa_s22`, Redis `openerp-redis`, web dist `src/frontend/web/dist/web/browser` qua nginx `:4200`, Playwright Chromium Desktop `1440x1000` / Mobile `390x844` |

## 1. Hiện tượng và bằng chứng

403 `MODULE_DISABLED_FOR_TENANT` trả `params={"module_key":"inventory"}` và `errors[0].params={"module_key":"inventory"}`; 409 `MODULE_DEPENDENCY_CONFLICT` trả `params={"module_key":"org-structure","dependents":[...]}`; DES-API §8.6/§5.2 yêu cầu `module` (và `missing`/`dependents`). Frontend `module-admin.errorMessage()` chỉ đọc `params.module`, nên thông báo 409 hiện nguyên placeholder: “Không thể tắt phân hệ {module}: đang được phân hệ Quy trình, Nhân sự, Chấm công, Mẫu tài liệu sử dụng.”.

Bằng chứng: [bug-698-module-error-params-module-key.log](../08_testing/evidence/s22-qa-2026-12-17/bug-698-module-error-params-module-key.log) · [f03-dependency-409-desktop.png](../08_testing/evidence/s22-qa-2026-12-17/f03-dependency-409-desktop.png) · [f03-module-disabled-route-desktop.png](../08_testing/evidence/s22-qa-2026-12-17/f03-module-disabled-route-desktop.png).

## 2. Các bước tái hiện

1. Gọi `PUT /api/v1/tenant/modules/org-structure` body `{"status":"INACTIVE","expected_version":<row_version>}` bằng token TENANT_ADMIN → HTTP 409 `MODULE_DEPENDENCY_CONFLICT`, `params.module_key="org-structure"`, `params.dependents=[...]`, không có `params.module`.
2. Tắt leaf `inventory`: `PUT /api/v1/tenant/modules/inventory {"status":"INACTIVE"}` → 200; gọi `GET /api/v1/inventory/warehouses` → HTTP 403 `MODULE_DISABLED_FOR_TENANT`, `params={"module_key":"inventory"}`, `errors[0].params={"module_key":"inventory"}`; bật lại `ACTIVE` → 200.
3. Trên UI Desktop `/settings/modules?drawer=toggle&module=org-structure`, xác nhận tắt → drawer hiện thông báo có chuỗi `{module}` chưa nội suy (ảnh `f03-dependency-409-desktop.png`), dù module không bị đổi trạng thái.

## 3. Expected / Actual

- **Expected:** API trả params đúng hợp đồng DES-API: `module` (kèm `dependents`/`missing`); UI nội suy đủ tên phân hệ, không còn placeholder `{module}`/raw i18n key; trạng thái module giữ nguyên khi 409.
- **Actual:** API trả `module_key`; 409 UI hiển thị raw `{module}`; 403 API vẫn đúng mã lỗi nhưng sai key params so với thiết kế.

## 4. Hệ quả và hướng xử lý đề xuất

- **Hệ quả:** Vi phạm hợp đồng API chuẩn hóa cho i18n frontend (AC-S22-04/05); thông báo lỗi phụ thuộc 409 hiển thị xấu/khó hiểu; script QA kiểm params theo DES sẽ Fail. Không làm mất dữ liệu hay đổi trạng thái module.
- **Đề xuất:** Thống nhất response params dùng key `module` theo DES-API (hoặc cập nhật đồng bộ DES + FE nếu PM/Architect duyệt đổi contract; hiện DES đang ghi `module`); cập nhật `module-admin.errorMessage()` đọc đúng key và bổ sung test 403/409 contract + i18n interpolation.
- **QA/PM gate:** QA không tự sửa code/không tự đóng bug; chuyển PM giao owner, sau khi fix phải retest trên đúng baseline và cập nhật cùng TR-S22-001 (giữ lịch sử Fail cũ).

## 5. Fix

> Trạng thái fix: **In Review** — Developer đã triển khai và kiểm chứng cục bộ; chờ QA retest và cập nhật TR-S22-001. Bug chưa được đóng/Verified.

### 5.1 Nguyên nhân gốc

Các resource/filter/service Core và port liên plugin trả `params` với key `module_key` thay vì `module` theo DES-API-S22-001 §5.2/§5.4/§8.6; UI module admin chỉ đọc `params` cấp cao nhất và không đọc `errors[0].params`, nên khi thiếu tham số hiển thị raw placeholder `{module}`.

### 5.2 Thay đổi đã thực hiện

- Backend Core: `ModuleAccessFilter`, `TenantModuleService`, `TenantModuleResource`, `PlatformModuleResource`, `PublicSurfaceSessionResource`, `PublicDocumentVerifyResource`, `TenantGucFilter` đổi key params lỗi module sang `ResponseKey.MODULE.getKey()` (`module`); các lỗi phụ thuộc/trạng thái module trong `TenantModuleService` bổ sung `errors[]` (`ApiFieldError`, field `dependencies`) với params `module` + `missing`/`dependents`.
- Backend plugin ports: `CatalogQueryPortImpl`, `CrossPluginEntityWriteService` (catalog), `MergeContextService` (document-template), `EmployeeDirectoryPortImpl`, `FormResponseQueryPortImpl`, `OrganizationDirectoryPortImpl`, `WorkflowInstanceQueryPortImpl` đổi `module_key` → `ResponseKey.MODULE.getKey()`.
- Frontend: `src/frontend/web/src/app/features/settings/modules/module-admin.component.ts` và `src/frontend/web/src/app/features/platform/modules/platform-module-admin.component.ts` gộp `errors[0].params` với `params` cấp cao nhất, fallback `module_key` → `module`, format danh sách `missing`/`dependents`; thêm helper `formatModuleKeyList`.
- Tests: `ModuleFoundationIntegrationTest` cập nhật assert `params.module` + `errors[0].params.module` cho các lỗi 403/409; thêm assertion manifest route trong `ModuleRegistryTest`.

### 5.3 Kiểm chứng

- Build: `mvn -o -f plugins/pom.xml install -DskipTests -q` → exit 0; `mvn -o -f plugins/employee/pom.xml install -DskipTests -q` (sau fix bổ sung `EmployeeRepository.insert`) → exit 0; `mvn -o -f src/backend/pom.xml -DskipTests package -q` → exit 0.
- Test trên PostgreSQL 16 thật (`openerp-postgres-primary`, DB `openerp_test_s22_fix` drop/create sạch) + Redis thật (`openerp-redis`), không dùng H2/mock DB: Tests run: 25, Failures: 0, Errors: 0, Skipped: 0 — BUILD SUCCESS (02:10 min, 2026-12-17 23:06:06 +07:00): S22BugFixIntegrationTest 4/4 PASS, ModuleRegistryTest 5/5 PASS, ModuleFoundationIntegrationTest 4/4 PASS, PublicSurfaceFlowIntegrationTest 4/4 PASS, CrossPluginEntityWritePortIntegrationTest 2/2 PASS, InventoryOutboxPublisherIntegrationTest 1/1 PASS, ModuleBoundaryArchitectureTest 5/5 PASS.
- `ModuleFoundationIntegrationTest.moduleToggleAndAccessGate` PASS: 409 `MODULE_DEPENDENCY_NOT_ENABLED` có `params.module=employee` + `params.missing` + `errors[0].params.module=employee`; 409 `MODULE_DEPENDENCY_CONFLICT` có `params.module=catalog` + `params.dependents` + `errors[0].params.module=catalog`; 403 `MODULE_DISABLED_FOR_TENANT` có `params.module=inventory` + `errors[0].params.module=inventory`.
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

- Không đổi ErrorCode hay contract response 4 khuôn mẫu; chỉ chuẩn hóa tên key params theo DES-API và bổ sung `errors[]` cho lỗi phụ thuộc.
- QA retest UI module admin (tenant + platform): lỗi 409 hiển thị tên module/thông báo i18n đầy đủ, không còn raw `{module}`; kiểm tra JSON API có `params.module`.

## 6. QA retest TR-S22-001 1.1 (2026-12-17) — Pass / Verified/Done

**Baseline retest:** branch `feat/sprint-13-plugin-inventory`, HEAD `453e9017` + working tree fix round (uncommitted), QA backend jar `:8090` + PostgreSQL `openerp_qa_s22` + Redis + web dist same-origin `:4200`; tenant `qa-s22-demo` seed qua API chính thức (`scripts/qa/s22-api-seed.mjs` 53 Pass/0 Fail/7 Info). Kết quả tổng: API 54 Pass/2 Fail (2 Fail do BUG-704), Browser 30 Pass/1 Fail (1 Fail do BUG-705). Chi tiết TR-S22-001 1.1.

- **API/DB:** B698-1 Pass — tắt `org-structure` → 409 `MODULE_DEPENDENCY_CONFLICT` với `params.module=org-structure`, `params.dependents=["workflow","employee","attendance","document-template"]`, `errors[0].params.module`; B698-2 Pass — DB giữ `org-structure` ACTIVE; B698-3 Pass — tắt `inventory` (leaf) → 200 `MODULE_DISABLED_SUCCESS`, DB INACTIVE; B698-4 Pass — API module bị tắt → 403 `MODULE_DISABLED_FOR_TENANT` với `params.module=inventory` và `errors[0].params.module=inventory`; B698-5 Pass — bật lại → 200, DB ACTIVE, audit `MODULE_ENABLE` tăng, API 200; B698-6 Pass — kiosk session 200, scope mismatch → 403 `PUBLIC_SURFACE_SCOPE_FORBIDDEN` `params.module=attendance`; audit `MODULE_DISABLE`/`MODULE_ENABLE` tăng (snapshot: 4/4) — [qa-retest-api.log](../08_testing/evidence/s22-qa-2026-12-17/retest/qa-retest-api.log), [qa-retest-db-readonly-snapshot.log](../08_testing/evidence/s22-qa-2026-12-17/retest/qa-retest-db-readonly-snapshot.log).
- **UI Desktop:** `F03-02` Pass — drawer xác nhận tắt `org-structure` hiển thị thông báo đã nội suy đủ `"Không thể tắt phân hệ Cơ cấu tổ chức: đang được phân hệ Quy trình, Nhân sự, Chấm công, Mẫu tài liệu sử dụng."`; `F03-03` Pass — bật/tắt `inventory` qua UI: toast i18n, badge `TẠM DỪNG` → `ĐANG HOẠT ĐỘNG`, route bị tắt hiện thông báo i18n `"Phân hệ này đang tắt cho doanh nghiệp của bạn. Liên hệ quản trị viên để bật lại."`, API 403 `params.module/errors`, audit, rồi bật lại thành công. Ảnh: [retest-f03-dependency-409-desktop.png](../08_testing/evidence/s22-qa-2026-12-17/retest/retest-f03-dependency-409-desktop.png), [retest-f03-inventory-disabled-list-desktop.png](../08_testing/evidence/s22-qa-2026-12-17/retest/retest-f03-inventory-disabled-list-desktop.png), [retest-f03-module-disabled-route-desktop.png](../08_testing/evidence/s22-qa-2026-12-17/retest/retest-f03-module-disabled-route-desktop.png), [retest-f03-inventory-reenabled-desktop.png](../08_testing/evidence/s22-qa-2026-12-17/retest/retest-f03-inventory-reenabled-desktop.png).
- **Kết luận:** `params.module`/`errors` và placeholder i18n đã đúng ở API + UI — **Verified/Done**.

## 7. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-17 | QA tạo bug từ kết quả chạy thật TR-S22-001 1.0; trạng thái Open | QA run 2026-12-17; evidence `../08_testing/evidence/s22-qa-2026-12-17/` |
| 0.2 | 2026-12-17 | Developer fix theo work order PM; thêm mục 5 Fix, chuyển trạng thái **In Review** (chờ QA retest) | Developer fix Sprint 22 — xem mục 5 |
| 0.3 | 2026-12-17 | QA retest trên baseline fix (TR-S22-001 1.1): Pass phần lỗi gốc — chuyển trạng thái **Verified/Done** (PM tự quyết đóng item) | QA retest 2026-12-17; TR-S22-001 1.1; evidence `../08_testing/evidence/s22-qa-2026-12-17/retest/` |
