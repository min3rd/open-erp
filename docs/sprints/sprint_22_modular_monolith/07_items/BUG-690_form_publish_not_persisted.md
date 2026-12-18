# [BUG-690] Publish form trả 200 `FORM_PUBLISHED` nhưng không lưu DB (`publish_status` vẫn `DRAFT`), public view 404 `FORM_NOT_PUBLISHED`

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-690 / Bug / Sprint 22 — `sprint_22_modular_monolith` |
| Severity / trạng thái | **High** / **Verified/Done (QA retest Pass tại TR-S22-001 1.1, 2026-12-17)** — QA retest Pass trên baseline fix; PM đối soát đóng item |
| Reporter / owner đề xuất | `sdlc-qa` (TR-S22-001 1.0) / `sdlc-developer` — Form module (`plugins/form/.../FormRepository.java`, `FormDefinitionService.java`) |
| AC / dependency | AC-S22-06 — [CONF-S22-001](../04_confirmation/01_CONF-S22-001_sprint_22_scope_and_ac.md); [TR-S22-001](../08_testing/02_TR-S22-001_modular_monolith_acceptance.md); [TASK-697](TASK-697_W10_monolith_tests_arch_static_qa_handoff.md) |
| Component / write scope đề xuất | Form module — cập nhật/publish form definition — QA chỉ đọc, không sửa code |
| Baseline | Branch `feat/sprint-13-plugin-inventory`, HEAD `453e9017` + working tree Sprint 13 + Sprint 22 W1–W10 (uncommitted; QA không commit/push) |
| Môi trường | Windows 10, JDK 21 / Quarkus `quarkus-run.jar` `:8090`, PostgreSQL 16 `openerp-postgres-primary` DB `openerp_qa_s22`, Redis `openerp-redis`, web dist `src/frontend/web/dist/web/browser` qua nginx `:4200`, Playwright Chromium Desktop `1440x1000` / Mobile `390x844` |

## 1. Hiện tượng và bằng chứng

`POST /api/v1/form/forms/{id}/publish` trả HTTP 200 `FORM_PUBLISHED` với response `publish_status=PUBLISHED`; nhưng DB `plg_form_definitions.publish_status` vẫn `DRAFT`; `GET /api/v1/form/forms` vẫn trả `DRAFT`; `GET /api/v1/form/public/forms/qa-s22-form` với Bearer public session trả 404 `FORM_NOT_PUBLISHED` (“This form is not available”).

Bằng chứng: [bug-690-form-publish-not-persisted.log](../08_testing/evidence/s22-qa-2026-12-17/bug-690-form-publish-not-persisted.log) · [qa-api-surface-and-flows.log](../08_testing/evidence/s22-qa-2026-12-17/qa-api-surface-and-flows.log) · [f06-form-desktop.png](../08_testing/evidence/s22-qa-2026-12-17/f06-form-desktop.png).

## 2. Các bước tái hiện

1. Tạo form `qa-s22-form` qua `POST /api/v1/form/forms` (hoặc dùng seed QA hiện có), kiểm tra DB `plg_form_definitions.publish_status = DRAFT`.
2. Gọi `POST /api/v1/form/forms/360af3c3-87e9-4eea-accc-d4f57b76a813/publish` bằng token TENANT_ADMIN: HTTP 200, `code=FORM_PUBLISHED`, `data.publish_status=PUBLISHED`.
3. Đọc lại DB `SELECT publish_status FROM plg_form_definitions WHERE id=...` → vẫn `DRAFT`; `GET /api/v1/form/forms` → item vẫn `publish_status=DRAFT`.
4. Gọi `POST /api/v1/public/session/form` (200) rồi `GET /api/v1/form/public/forms/qa-s22-form` với Bearer token public → HTTP 404 `FORM_NOT_PUBLISHED`.

## 3. Expected / Actual

- **Expected:** Publish form lưu `publish_status=PUBLISHED` (và metadata publish) vào DB; response/GET/DB nhất quán; public view trả 200 tài liệu form đã publish cho public session hợp lệ.
- **Actual:** Response báo thành công nhưng DB không đổi; public view 404 `FORM_NOT_PUBLISHED`; người dùng thấy form vẫn Nháp.

## 4. Hệ quả và hướng xử lý đề xuất

- **Hệ quả:** Chặn F-07 public form và F-08 workflow/outbox trigger `form.response.submitted`; vi phạm AC-S22-06 (form public submit). Liên quan trực tiếp rủi ro W10 §4.10 mục 5 (FormRepository.update dùng reflection + flush trên managed entity).
- **Đề xuất:** Sửa đường update/publish của FormRepository/FormDefinitionService dùng JPQL bulk UPDATE hoặc dirty-tracking đúng (như doctpl/office đã xử lý trong W10); bổ sung test integration trên PostgreSQL thật xác nhận publish persisted rồi public view 200; sau đó QA retest cùng TR.
- **QA/PM gate:** QA không tự sửa code/không tự đóng bug; chuyển PM giao owner, sau khi fix phải retest trên đúng baseline và cập nhật cùng TR-S22-001 (giữ lịch sử Fail cũ).

## 5. Fix

> Trạng thái fix: **In Review** — Developer đã triển khai và kiểm chứng cục bộ; chờ QA retest và cập nhật TR-S22-001. Bug chưa được đóng/Verified.

### 5.1 Nguyên nhân gốc

`FormRepository.update/bulk` gán giá trị lên managed entity bằng reflection rồi `flush()`. Quarkus Hibernate ORM tăng cường bytecode dirty-tracking không phát hiện field bị set qua reflection nên không sinh câu UPDATE; service vẫn trả 200 `FORM_PUBLISHED` còn DB giữ `DRAFT`.

### 5.2 Thay đổi đã thực hiện

- `plugins/form/src/main/java/com/vn9melody/openerp/plugins/form/repository/FormRepository.java`: thay đường update/bulk bằng `applyBulkUpdate(Write, boolean)` dựng JPQL bulk `UPDATE` từ typed entity field map, kiểm tra guard `expected`, thực thi `executeUpdate()`, rồi `flush()/clear()` và đọc lại entity theo id để trả projection chính xác; trả rỗng nếu không có dòng nào cập nhật.
- `plugins/form/src/main/java/com/vn9melody/openerp/plugins/form/repository/TypedStore.java`: bổ sung `convertForField(Class<?>, String, Object)` dùng bộ chuyển kiểu typed sẵn có cho tham số JPQL.
- `plugins/form/src/main/java/com/vn9melody/openerp/plugins/form/service/FormDefinitionService.java`: thêm `requirePersisted(...)` ném 404 `FORM_NOT_FOUND` nếu update/publish không trả dòng nào; áp dụng cho update, publish và close.

### 5.3 Kiểm chứng

- Build: `mvn -o -f plugins/pom.xml install -DskipTests -q` → exit 0; `mvn -o -f plugins/employee/pom.xml install -DskipTests -q` (sau fix bổ sung `EmployeeRepository.insert`) → exit 0; `mvn -o -f src/backend/pom.xml -DskipTests package -q` → exit 0.
- Test trên PostgreSQL 16 thật (`openerp-postgres-primary`, DB `openerp_test_s22_fix` drop/create sạch) + Redis thật (`openerp-redis`), không dùng H2/mock DB: Tests run: 25, Failures: 0, Errors: 0, Skipped: 0 — BUILD SUCCESS (02:10 min, 2026-12-17 23:06:06 +07:00): S22BugFixIntegrationTest 4/4 PASS, ModuleRegistryTest 5/5 PASS, ModuleFoundationIntegrationTest 4/4 PASS, PublicSurfaceFlowIntegrationTest 4/4 PASS, CrossPluginEntityWritePortIntegrationTest 2/2 PASS, InventoryOutboxPublisherIntegrationTest 1/1 PASS, ModuleBoundaryArchitectureTest 5/5 PASS.
- `S22BugFixIntegrationTest.formPublishPersists` PASS: tạo form `DRAFT` → `POST /api/v1/form/forms/{id}/publish` 200 `FORM_PUBLISHED`/`data.publish_status=PUBLISHED` → `GET /api/v1/form/forms/{id}` 200 `PUBLISHED` → SQL thật `plg_form_definitions.publish_status = 'PUBLISHED'` → `POST /api/v1/public/session/form` 200 → `GET /api/v1/form/public/forms/{slug}` 200 `FORM_PUBLIC_VIEW_SUCCESS`.

Test tự động liên quan:

```
docker exec openerp-postgres-primary psql -U openerp -d postgres -c "DROP DATABASE IF EXISTS openerp_test_s22_fix;" -c "CREATE DATABASE openerp_test_s22_fix OWNER openerp;"
QUARKUS_DATASOURCE_JDBC_URL=jdbc:postgresql://localhost:5432/openerp_test_s22_fix \
QUARKUS_DATASOURCE_READ_JDBC_URL=jdbc:postgresql://localhost:5432/openerp_test_s22_fix \
OPENERP_DATASOURCE_READ_ENABLED=false OPENERP_DATASOURCE_DEDICATED_ENABLED=false \
mvn -o -f src/backend/pom.xml test -Dtest="S22BugFixIntegrationTest,ModuleRegistryTest,ModuleFoundationIntegrationTest,PublicSurfaceFlowIntegrationTest,CrossPluginEntityWritePortIntegrationTest,InventoryOutboxPublisherIntegrationTest,ModuleBoundaryArchitectureTest" -DfailIfNoTests=false
```

### 5.4 Ghi chú bàn giao

- Cùng nguyên nhân reflection dirty-tracking đã xử lý tương tự cho workflow/employee/catalog trong vòng fix này.
- QA retest theo đúng các bước mục 2 (DB + API + public view) và xác nhận F-07/F-08 dùng được form đã publish.

## 6. QA retest TR-S22-001 1.1 (2026-12-17) — Pass / Verified/Done

**Baseline retest:** branch `feat/sprint-13-plugin-inventory`, HEAD `453e9017` + working tree fix round (uncommitted), QA backend jar `:8090` + PostgreSQL `openerp_qa_s22` + Redis + web dist same-origin `:4200`; tenant `qa-s22-demo` seed qua API chính thức (`scripts/qa/s22-api-seed.mjs` 53 Pass/0 Fail/7 Info). Kết quả tổng: API 54 Pass/2 Fail (2 Fail do BUG-704), Browser 30 Pass/1 Fail (1 Fail do BUG-705). Chi tiết TR-S22-001 1.1.

- **API/DB:** B690-1…B690-14 Pass — form `qa-s22-form` GET/list/DB `PUBLISHED`; tạo form tạm → `FORM_CREATED` DRAFT → publish → 200 `FORM_PUBLISHED`, GET + DB `PUBLISHED` → close → 200 `FORM_CLOSED`, DB `CLOSED`; publish lại form CLOSED → 409 `FORM_DOCUMENT_INVALID`, DB giữ CLOSED; publish form không tồn tại → 404 `FORM_NOT_FOUND`; form chỉ nháp → public view 404 `FORM_NOT_PUBLISHED`. DB snapshot: `plg_form_definitions` có `qa-s22-form|PUBLISHED|1` — [qa-retest-api.log](../08_testing/evidence/s22-qa-2026-12-17/retest/qa-retest-api.log), [qa-retest-db-readonly-snapshot.log](../08_testing/evidence/s22-qa-2026-12-17/retest/qa-retest-db-readonly-snapshot.log).
- **UI:** `F06-690-1` Pass — `/settings/apps/form` hiển thị `qa-s22-form` với badge `PUBLISHED`; ảnh [retest-f06-form-desktop.png](../08_testing/evidence/s22-qa-2026-12-17/retest/retest-f06-form-desktop.png); ma trận desktop 10 module (`F06-010-desktop`) Pass.
- **Kết luận:** publish form được lưu bền vững và phản ánh đúng ở API/DB/UI — **Verified/Done**.

## 7. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-17 | QA tạo bug từ kết quả chạy thật TR-S22-001 1.0; trạng thái Open | QA run 2026-12-17; evidence `../08_testing/evidence/s22-qa-2026-12-17/` |
| 0.2 | 2026-12-17 | Developer fix theo work order PM; thêm mục 5 Fix, chuyển trạng thái **In Review** (chờ QA retest) | Developer fix Sprint 22 — xem mục 5 |
| 0.3 | 2026-12-17 | QA retest trên baseline fix (TR-S22-001 1.1): Pass phần lỗi gốc — chuyển trạng thái **Verified/Done** (PM tự quyết đóng item) | QA retest 2026-12-17; TR-S22-001 1.1; evidence `../08_testing/evidence/s22-qa-2026-12-17/retest/` |
