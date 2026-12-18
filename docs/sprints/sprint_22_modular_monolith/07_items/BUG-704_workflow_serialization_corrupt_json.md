# [BUG-704] API workflow trả HTTP 200 nhưng body JSON hỏng do lộ field Hibernate (`/triggers`, `/instances/{id}`) — UI chi tiết lượt chạy báo lỗi

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-704 / Bug / Sprint 22 — `sprint_22_modular_monolith` |
| Severity / trạng thái | **Medium** / **Verified/Done (QA retest Pass tại TR-S22-001 1.2, 2026-12-18)** — QA retest Pass trên backend image SME thật (QA harness) + web dist fix vòng 2; còn id trùng giữa dòng bảng Lượt chạy theo dõi ở bug mới [BUG-712](BUG-712_workflow_run_rows_duplicate_ids.md) (Low) |
| Reporter / owner đề xuất | `sdlc-qa` (TR-S22-001 1.1) / `sdlc-developer` — Plugin Workflow (`WorkflowResource.triggers`/`progress` + `TypedStore.row`; cùng mẫu `TypedStore` ở các plugin khác cần rà soát) |
| AC / dependency | AC-S22-06 (regression nghiệp vụ workflow: definition/task/approval); [CONF-S22-001](../04_confirmation/01_CONF-S22-001_sprint_22_scope_and_ac.md); [TR-S22-001](../08_testing/02_TR-S22-001_modular_monolith_acceptance.md) |
| Component / write scope đề xuất | Backend plugin `workflow` — `plugins/workflow/src/main/java/com/vn9melody/openerp/plugins/workflow/resource/WorkflowResource.java` và `repository/TypedStore.java` — QA chỉ đọc, không sửa code |
| Baseline | Branch `feat/sprint-13-plugin-inventory`, HEAD `453e9017` + working tree Sprint 13 + Sprint 22 W1–W10 + fix round BUG-689…703 (uncommitted; QA không commit/push) |
| Môi trường | Windows 10, JDK 21 / Quarkus `quarkus-run.jar` `:8090`, PostgreSQL 16 `openerp-postgres-primary` DB `openerp_qa_s22`, Redis `openerp-redis`, web dist `src/frontend/web/dist/web/browser` qua nginx `:4200`, Playwright Chromium Desktop `1440x1000`, tài khoản `TENANT_ADMIN` tenant `qa-s22-demo` |

## 1. Hiện tượng và bằng chứng

Trong lúc retest luồng workflow (BUG-691), QA gọi:

- `GET /api/v1/workflow/triggers` → HTTP `200`, `Content-Type: application/json`, body **139.414 byte nhưng không parse được JSON**: `Expected double-quoted property name in JSON at position 139247`; body chứa tên field nội bộ Hibernate (`$$_hibernate_entity_entry_holder`, `...navigableNa`) và bị nối thêm một envelope lỗi `{"success":false,"code":"INTERNAL_SERVER_ERROR",...}` sau phần JSON đã bị cắt.
- `GET /api/v1/workflow/instances/{id}` → HTTP `200`, body **139.408 byte cũng không parse được** (`Expected ':' after property name in JSON at position 139243`), chứa `$$_hibernate_entity_entry_holder`, `$$_hibernate_previous_managed_entity`, lớp entity `WorkflowEventEntity` và envelope `INTERNAL_SERVER_ERROR` nối cuối.
- Trên UI `/settings/apps/workflow` → tab `Lượt chạy`: danh sách 6 lượt chạy vẫn hiển thị (dùng `GET /api/v1/workflow/instances` trả JSON hợp lệ), nhưng bấm `Mở` một lượt chạy gọi `GET /api/v1/workflow/instances/{id}` nhận body hỏng và hiển thị thông báo lỗi i18n `Không tải được tiến trình lượt chạy.` thay vì chi tiết tiến trình/task/event.

Bằng chứng: [bug-704-workflow-serialization-corrupt.log](../08_testing/evidence/s22-qa-2026-12-17/retest/bug-704-workflow-serialization-corrupt.log) · [retest-bug704-workflow-run-detail-error-desktop.png](../08_testing/evidence/s22-qa-2026-12-17/retest/retest-bug704-workflow-run-detail-error-desktop.png) · [qa-retest-api.log](../08_testing/evidence/s22-qa-2026-12-17/retest/qa-retest-api.log) (bước `NEW-704`, `B691-4`, `E2E-5`) · [qa-retest-browser.log](../08_testing/evidence/s22-qa-2026-12-17/retest/qa-retest-browser.log).

## 2. Các bước tái hiện

1. Chạy backend `:8090` + web dist same-origin `:4200`; đăng nhập `TENANT_ADMIN` tenant `qa-s22-demo` (đã seed form/workflow qua `scripts/qa/s22-api-seed.mjs`).
2. Gửi `GET /api/v1/workflow/triggers` với Bearer token tenant (permission `workflow:definition:manage`): phản hồi `200` nhưng `JSON.parse` ném lỗi tại vị trí ~139247; body chứa field `$$_hibernate_*` và envelope `INTERNAL_SERVER_ERROR`.
3. Lấy id một lượt chạy từ `GET /api/v1/workflow/instances` rồi gọi `GET /api/v1/workflow/instances/{id}`: phản hồi `200` nhưng body ~139 KB không parse được, chứa `$$_hibernate_previous_managed_entity` và `WorkflowEventEntity`.
4. Mở `/settings/apps/workflow` → tab `Lượt chạy` → bấm nút `Mở` (id `#workflow-screen-btn-23`): UI gọi `GET /api/v1/workflow/instances/{id}` 200 rồi hiện `Không tải được tiến trình lượt chạy.` (xem ảnh).
5. Đối chiếu mã nguồn (chỉ đọc): `TypedStore.row()` lấy `type.getDeclaredFields()` của entity Hibernate (chỉ loại `static` và field `fields`), nên các field do Hibernate bytecode-enhancement thêm (`$$_hibernate_entity_entry_holder`, `$$_hibernate_previous_managed_entity`, ...) bị đưa vào `Map<String,Object>` trả ra API; `WorkflowResource.triggers()` trả thẳng `rows()` và `progress()` trả `rows().get(0)`/`events` (raw rows) cho Jackson serialize → lỗi giữa stream sau khi response đã commit `200`, body bị cắt và servlet nối thêm envelope lỗi.

## 3. Expected / Actual

- **Expected:** `GET /api/v1/workflow/triggers` và `GET /api/v1/workflow/instances/{id}` trả `200` JSON hợp lệ theo đúng khuôn mẫu API (Single/Paginated/List với `data` chỉ gồm field nghiệp vụ như `id`, `definition_id`, `source_plugin`, `entity`, `event_type`, `enabled`, `created_at`; không lộ field nội bộ Hibernate); UI tab `Lượt chạy` mở chi tiết lượt chạy hiển thị instance/tasks/events bình thường.
- **Actual:** Cả hai endpoint trả `200` nhưng body JSON hỏng (~139 KB, không parse được, lẫn field Hibernate và envelope `INTERNAL_SERVER_ERROR`); UI không xem được chi tiết tiến trình lượt chạy (`Không tải được tiến trình lượt chạy.`).

## 4. Hệ quả và hướng xử lý đề xuất

- **Hệ quả:** Màn hình chi tiết lượt chạy workflow không dùng được; API `/workflow/triggers` không dùng được cho client; hợp đồng API bị vi phạm (HTTP 200 với body không phải JSON). Không chặn luồng chính đã kiểm ở TR 1.1 (form publish/submit → outbox → workflow instance vẫn tạo và chạy `COMPLETED`; danh sách lượt chạy vẫn hiển thị), nhưng là lỗi chức năng thật của workflow thuộc AC-S22-06. Lỗi quan sát trên baseline retest (không phải do fix round BUG-689…703 gây ra).
- **Đề xuất:** Sửa `TypedStore.row()`/`projected()` để chỉ đưa các field nghiệp vụ đã khai báo (ví dụ theo `@RegisterEntity`/`ALLOWED_FIELDS` hoặc danh sách field của entity, loại mọi field synthetic/Hibernate `$$_hibernate_*` và field không public) hoặc map sang DTO record; đồng thời rà soát `triggers()`/`progress()` trả DTO định kiểu thay vì raw map chứa entity và áp dụng cùng bản sửa cho `TypedStore` ở các plugin khác (`employee`, `form`, các plugin còn lại dùng chung mẫu này). Bổ sung test hồi quy gọi `/workflow/triggers` và `/workflow/instances/{id}` xác nhận `JSON.parse` thành công và không chứa `$$_hibernate_`.
- **QA/PM gate:** QA không sửa code, không tự đóng bug; chuyển PM giao `sdlc-developer`; sau khi fix phải retest đúng baseline và cập nhật cùng TR-S22-001 (giữ lịch sử 1.0/1.1).

## 5. Fix vòng 2

> Trạng thái fix: **Resolved** — Developer đã sửa, build lại artifact và kiểm chứng cục bộ; chờ QA retest xác nhận Verified/Done tại TR-S22-001 1.2. Bug chưa được đánh Verified/Closed.

### 5.1 Nguyên nhân gốc

`TypedStore.fields()` (bản sao ở `workflow`, `form`, `employee`) lấy `type.getDeclaredFields()` của entity Hibernate và chỉ loại field `static` + field tên `fields`; Quarkus Hibernate ORM bytecode-enhancement thêm các field synthetic như `$$_hibernate_entity_entry_holder`, `$$_hibernate_previous_managed_entity`, ... nên `TypedStore.row()`/`projected()` đưa field nội bộ vào `Map<String, Object>` trả ra API. `WorkflowResource.triggers()` trả raw row list và `progress()` trả raw `instance` + `events`; Jackson serialize field nội bộ/cycle gây lỗi giữa stream sau khi HTTP 200 đã commit → body bị cắt (~139 KB) và servlet nối thêm envelope `INTERNAL_SERVER_ERROR`; UI tab Lượt chạy bấm Mở gặp body hỏng và báo “Không tải được tiến trình lượt chạy.”.

Rà soát cùng mẫu reflection trong `plugins/*/src/main/java`: `CatalogPanacheExecutor.toRow()` cũng lặp `getDeclaredFields()` không lọc field synthetic; `attendance`/`document-template`/`office-webapp` `TypedQueryExecutor.toRow()` chỉ lấy field có `@Column(name)` không rỗng nên synthetic Hibernate không lọt (đã kiểm tra). Không còn chỗ nào khác dùng reflection lấy toàn bộ field entity để map row/JSON.

### 5.2 File đã sửa

- `plugins/workflow/src/main/java/com/vn9melody/openerp/plugins/workflow/repository/TypedStore.java`
- `plugins/form/src/main/java/com/vn9melody/openerp/plugins/form/repository/TypedStore.java`
- `plugins/employee/src/main/java/com/vn9melody/openerp/plugins/employee/repository/TypedStore.java`
- `plugins/catalog/src/main/java/com/vn9melody/openerp/plugins/catalog/repository/CatalogPanacheExecutor.java`
- `src/backend/src/test/java/com/vn9melody/openerp/core/module/S22Bug704WorkflowSerializationIntegrationTest.java` (test hồi quy mới)

### 5.3 Thay đổi đã thực hiện

- 3 bản `TypedStore`: thay điều kiện lọc bằng `isBusinessField(Field)` loại field `static`, `transient`, `synthetic`, có `@jakarta.persistence.Transient`, field tên `fields`, class synthetic `$$_*`/`$Hibernate*` hoặc tên chứa `hibernate`; dùng `Collections.unmodifiableMap` giữ thứ tự khai báo field và cache. `row()`/`projected()` giờ chỉ còn field nghiệp vụ snake_case (`id`, `tenant_id`, `definition_id`, `source_plugin`, `entity`, `event_type`, `filter`, `enabled`, `created_at`, ...); contract API/envelope/tên key giữ nguyên.
- `CatalogPanacheExecutor.toRow()`: lọc cùng quy tắc trước khi map field sang cột.
- Test hồi quy mới (PostgreSQL 16 + Redis thật, DB sạch `openerp_test_s22_fix2`):
  - `workflowTriggersAndInstanceProgressSerializeBusinessFields`: tạo/publish definition, POST/GET `/api/v1/workflow/triggers`, seed instance/task/event, gọi `GET /api/v1/workflow/instances/{id}`; parse bằng Jackson, `success=true`, đúng `code`, có field nghiệp vụ, **không** chứa `$$_hibernate_`, `hibernate_entity_entry_holder`, `hibernate_previous_managed_entity`, `INTERNAL_SERVER_ERROR`.
  - `otherReflectionRowEndpointsSerializeBusinessFields`: gọi `GET /api/v1/form/forms`, `/forms/{id}`, `/api/v1/employee/employees/{id}`, `/api/v1/catalog/items/{id}`; parse JSON hợp lệ và không lộ field Hibernate.

### 5.4 Kiểm chứng

- `mvn -o -f plugins/pom.xml install -DskipTests` → exit 0; `mvn -o -f src/backend/pom.xml -DskipTests package` → exit 0; `src/backend/target/quarkus-app/quarkus-run.jar` + 4 `plugin-{catalog,employee,form,workflow}-1.0.0-lib.jar` cập nhật trong jar.
- Test thật trên PostgreSQL/Redis (`openerp-postgres-primary` DB `openerp_test_s22_fix2` drop/create sạch, `OPENERP_DATASOURCE_READ_ENABLED=false OPENERP_DATASOURCE_DEDICATED_ENABLED=false`):
  `mvn -o -f src/backend/pom.xml test -Dtest="S22Bug704WorkflowSerializationIntegrationTest,S22BugFixIntegrationTest,ModuleFoundationIntegrationTest,ModuleRegistryTest,PublicSurfaceFlowIntegrationTest,CrossPluginEntityWritePortIntegrationTest,InventoryOutboxPublisherIntegrationTest,ModuleBoundaryArchitectureTest" -DfailIfNoTests=false`
  → **Tests run: 27, Failures: 0, Errors: 0, Skipped: 0 — BUILD SUCCESS**: `S22Bug704WorkflowSerializationIntegrationTest` 2/2, `S22BugFixIntegrationTest` 4/4, `ModuleFoundationIntegrationTest` 4/4, `ModuleRegistryTest` 5/5, `PublicSurfaceFlowIntegrationTest` 4/4, `CrossPluginEntityWritePortIntegrationTest` 2/2, `InventoryOutboxPublisherIntegrationTest` 1/1, `ModuleBoundaryArchitectureTest` 5/5.
- Smoke thật (DB mới `openerp_verify_s22_fix2`, backend fast-jar `:8090` boot 80.757s `/q/health/ready` 200, web dist same-origin `:4200`, Playwright Chromium 1440×1000 + 390×844; log tạm `.tmp/s22-fix2-smoke.log`): `POST /api/v1/workflow/triggers` 200/354 bytes JSON hợp lệ; `GET /api/v1/workflow/triggers` 200/428 bytes `items=1`; `GET /api/v1/workflow/instances/{id}` 200/1037 bytes, `events=1`; UI tab Lượt chạy bấm Mở hiển thị chi tiết lượt chạy, không còn “Không tải được tiến trình lượt chạy.”, 0 application `console.error`/pageerror.

### 5.5 Ghi chú bàn giao

- Không đổi schema, không sửa `V12*.sql`, không đổi tên key hay envelope API.
- QA retest lại trên DB sạch + jar/web dist mới: `NEW-704`, `B691-4`, `E2E-5` và UI tab Lượt chạy → chi tiết lượt chạy; ghi cùng TR-S22-001 (1.2).

## 6. QA retest TR-S22-001 1.2 (2026-12-18) — Pass / Verified/Done

**Baseline retest:** branch `feat/sprint-13-plugin-inventory`, HEAD `453e9017` + working tree fix vòng 2 (uncommitted); backend container `openerp-qa-backend-s22` từ image `openerp/openerp-backend:sme-local` build lại sau fix (QA harness, cổng `:8088`) + PostgreSQL 16 `openerp-postgres-primary` DB `openerp` sạch/first-run thật + Redis `openerp-redis`; web dist fix vòng 2 phục vụ qua QA nginx tạm `http://localhost:8080`; tenant `qa-s22-demo` seed qua API chính thức (`scripts/qa/s22-retest2-seed.mjs`). Chi tiết TR-S22-001 1.2 §12.

- **API (`scripts/qa/s22-retest2-api.mjs`, 61 Pass / 0 Fail / 3 Info):**
  - `B704-1`: `GET /api/v1/workflow/triggers` → 200, 428 byte, JSON hợp lệ, `code: WORKFLOW_TRIGGER_LIST_SUCCESS`, 1 item với field nghiệp vụ `id, tenant_id, definition_id, source_plugin, entity, event_type, filter, enabled, created_at`; **không** chứa `$$_hibernate_`/`INTERNAL_SERVER_ERROR`.
  - `E2E-5`: `GET /api/v1/workflow/instances/{id}` → 200, 1.690 byte, JSON hợp lệ, `code: WORKFLOW_INSTANCE_PROGRESS`, instance field nghiệp vụ + `tasks: 0`, `events: 2`; **không** chứa field Hibernate/internal.
  - `E2E-1…4`: submit public form (API) → 200 `FORM_PUBLIC_SUBMIT_SUCCESS` → `module_outbox_events` `form.response.submitted` `DELIVERED` → workflow instance được tạo `EVENT`/`COMPLETED` (`source_ref` đúng response) — luồng E2E không hồi quy.
  - Bằng chứng: [qa-s22-retest2-api.log](../08_testing/evidence/s22-qa-2026-12-18/qa-s22-retest2-api.log).
- **Browser Desktop 1440×1000 + Mobile 390×844 (`scripts/qa/s22-retest2-browser.mjs`, 12 Pass / 0 Fail):**
  - `B704-workflow-run-detail-desktop`: mở `/settings/apps/workflow`, 5 tab chuẩn `#workflow-screen-tab-{inbox,flows,builder,runs,reports}`, bấm `#workflow-screen-tab-runs`, bấm nút mở đầu tiên (`#workflow-screen-btn-23` hiện lặp giữa các dòng — ghi nhận bug mới BUG-712 Low); API chi tiết `GET /api/v1/workflow/instances/{id}` 200/1.682 byte, không leak Hibernate; panel chi tiết hiển thị tiêu đề “TIẾN TRÌNH” (CSS uppercase của “Tiến trình”), mã lượt chạy, badge HOÀN THÀNH/APPROVED, khối “Các bước” và “Sự kiện”; **không còn** thông báo “Không tải được tiến trình lượt chạy.”; 0 app `console.error`, 0 pageerror.
  - `B704-workflow-run-detail-mobile`: 390×844, 5 tab ID chuẩn, 5 nút mở, mở chi tiết lượt chạy thành công, `overflow=0`, 0 app `console.error`/pageerror.
  - Ảnh: [retest2-bug704-workflow-run-detail-desktop.png](../08_testing/evidence/s22-qa-2026-12-18/retest2-bug704-workflow-run-detail-desktop.png), [retest2-bug704-workflow-run-detail-mobile.png](../08_testing/evidence/s22-qa-2026-12-18/retest2-bug704-workflow-run-detail-mobile.png); log [qa-s22-retest2-browser.log](../08_testing/evidence/s22-qa-2026-12-18/qa-s22-retest2-browser.log).
- **Kết luận:** lỗi gốc BUG-704 (JSON hỏng do lộ field Hibernate ở `/workflow/triggers` và `/workflow/instances/{id}`, UI run detail lỗi) đã hết trên backend image SME thật + web dist fix — **Verified/Done** (QA chuyển trạng thái; PM quyết định đóng item). Phần id trùng giữa các dòng bảng Lượt chạy (`workflow-screen-btn-23`, `workflow-screen-badge-10/11`) là defect mới, tách riêng [BUG-712](BUG-712_workflow_run_rows_duplicate_ids.md) (Low), không làm hồi quy kết luận BUG-704.

## 7. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-17 | QA tạo bug từ kết quả retest TR-S22-001 1.1 (bước `NEW-704`, `B691-4`, `E2E-5` Fail; UI run detail lỗi); trạng thái Open, severity Medium | QA retest 2026-12-17; evidence `../08_testing/evidence/s22-qa-2026-12-17/retest/` |
| 0.3 | 2026-12-18 | Developer fix vòng 2 theo work order PM: lọc field Hibernate/synthetic ở `TypedStore` 3 module + `CatalogPanacheExecutor`, thêm test hồi quy, rebuild jar; chuyển trạng thái **Resolved** (chờ QA retest TR-S22-001 1.2 xác nhận Verified/Done) | Developer fix vòng 2 — xem mục 5 |
| 0.4 | 2026-12-18 | QA retest trên baseline fix vòng 2 tại TR-S22-001 1.2 (backend image SME thật + web dist fix): `B704-1`, `E2E-5`, UI chi tiết lượt chạy Desktop+Mobile Pass → chuyển trạng thái **Verified/Done** (PM tự quyết đóng item); ghi nhận id trùng giữa dòng bảng Lượt chạy tại bug mới BUG-712 (Low) | QA retest 2026-12-18; TR-S22-001 1.2 §12; evidence `../08_testing/evidence/s22-qa-2026-12-18/` |
