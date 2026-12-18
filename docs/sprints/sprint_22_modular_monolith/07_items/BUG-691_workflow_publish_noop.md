# [BUG-691] Publish workflow definition trả 200 `WORKFLOW_PUBLISHED` nhưng là no-op, `status` vẫn `DRAFT`

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-691 / Bug / Sprint 22 — `sprint_22_modular_monolith` |
| Severity / trạng thái | **High** / **Verified/Done (QA retest Pass tại TR-S22-001 1.1, 2026-12-17)** — QA retest Pass phần lỗi gốc; caveat theo dõi ở bug mới liên quan |
| Reporter / owner đề xuất | `sdlc-qa` (TR-S22-001 1.0) / `sdlc-developer` — Workflow module (`plugins/workflow/.../WorkflowQueries.java`, `WorkflowRepository.java`, `WorkflowDefinitionService.java`) |
| AC / dependency | AC-S22-06 — [CONF-S22-001](../04_confirmation/01_CONF-S22-001_sprint_22_scope_and_ac.md); [TR-S22-001](../08_testing/02_TR-S22-001_modular_monolith_acceptance.md); [TASK-697](TASK-697_W10_monolith_tests_arch_static_qa_handoff.md) |
| Component / write scope đề xuất | Workflow module — publish definition — QA chỉ đọc, không sửa code |
| Baseline | Branch `feat/sprint-13-plugin-inventory`, HEAD `453e9017` + working tree Sprint 13 + Sprint 22 W1–W10 (uncommitted; QA không commit/push) |
| Môi trường | Windows 10, JDK 21 / Quarkus `quarkus-run.jar` `:8090`, PostgreSQL 16 `openerp-postgres-primary` DB `openerp_qa_s22`, Redis `openerp-redis`, web dist `src/frontend/web/dist/web/browser` qua nginx `:4200`, Playwright Chromium Desktop `1440x1000` / Mobile `390x844` |

## 1. Hiện tượng và bằng chứng

`POST /api/v1/workflow/definitions/{id}/publish` trả HTTP 200 `WORKFLOW_PUBLISHED` nhưng response `data.status=DRAFT`; DB `plg_workflow_definitions.status` vẫn `DRAFT`; `GET /api/v1/workflow/definitions/{id}` trả `DRAFT`.

Bằng chứng: [bug-691-workflow-publish-not-persisted.log](../08_testing/evidence/s22-qa-2026-12-17/bug-691-workflow-publish-not-persisted.log) · [qa-api-surface-and-flows.log](../08_testing/evidence/s22-qa-2026-12-17/qa-api-surface-and-flows.log) · [f06-workflow-desktop.png](../08_testing/evidence/s22-qa-2026-12-17/f06-workflow-desktop.png).

## 2. Các bước tái hiện

1. Tạo workflow definition `qa-s22-form-flow` qua `POST /api/v1/workflow/definitions` (hoặc dùng seed QA `adbb1b0e-b3ec-4394-8a93-0f0a2209a0b2`), trạng thái ban đầu `DRAFT`.
2. Gọi `POST /api/v1/workflow/definitions/{id}/publish` bằng token TENANT_ADMIN.
3. Quan sát response: HTTP 200, `code=WORKFLOW_PUBLISHED`, `data.status=DRAFT`.
4. Đọc DB `SELECT status FROM plg_workflow_definitions WHERE id=...` và `GET /api/v1/workflow/definitions/{id}` → đều `DRAFT`; do đó trigger `form.response.submitted` không có definition PUBLISHED để chạy.

## 3. Expected / Actual

- **Expected:** Publish lưu `status=PUBLISHED` (và `published_at`) vào DB; response/GET/DB nhất quán; definition PUBLISHED sẵn sàng cho trigger/instance.
- **Actual:** Publish im lặng không khớp dòng nào; definition vẫn `DRAFT`; workflow không thể chạy.

## 4. Hệ quả và hướng xử lý đề xuất

- **Hệ quả:** Chặn F-08 (workflow + outbox in-process) và regression AC-S22-06 (workflow definition/approval). Nguyên nhân theo mã nguồn: `WorkflowQueries.DEFINITION_PUBLISH` dùng whereKeys gồm cả `status` mới (`PUBLISHED`) trong khi `TypedStore.where` không khớp dòng nào, nên bulk update 0 dòng và trả entity/get cũ.
- **Đề xuất:** Sửa điều kiện bulk update publish (where theo id + status cũ `DRAFT`/trạng thái nguồn, set status mới), kiểm tra số dòng affected và trả lỗi nếu 0 dòng; bổ sung test integration publish→GET/DB→trigger chạy instance.
- **QA/PM gate:** QA không tự sửa code/không tự đóng bug; chuyển PM giao owner, sau khi fix phải retest trên đúng baseline và cập nhật cùng TR-S22-001 (giữ lịch sử Fail cũ).

## 5. Fix

> Trạng thái fix: **In Review** — Developer đã triển khai và kiểm chứng cục bộ; chờ QA retest và cập nhật TR-S22-001. Bug chưa được đóng/Verified.

### 5.1 Nguyên nhân gốc

Toán tử `DEFINITION_PUBLISH` khai báo `whereKeys` gồm cả `status`, nên `TypedStore.where` thêm điều kiện `status = :status` với giá trị mới `PUBLISHED`; tìm bản ghi hiện có (đang `DRAFT`) không khớp → 0 dòng cập nhật. Repository không kiểm tra số dòng nên vẫn trả thành công; service cũng không chặn publish lại definition không còn `DRAFT`.

### 5.2 Thay đổi đã thực hiện

- `plugins/workflow/src/main/java/com/vn9melody/openerp/plugins/workflow/repository/WorkflowQueries.java`: `DEFINITION_PUBLISH` chỉ dùng `whereKeys = [id]`, chuyển `status` cũ sang guard `expected_status` (giữ điều kiện trạng thái khi cập nhật).
- `plugins/workflow/src/main/java/com/vn9melody/openerp/plugins/workflow/repository/WorkflowRepository.java`: `applyBulkUpdate` kiểm tra `updated = query.executeUpdate()`, trả danh sách rỗng khi `updated == 0` thay vì đọc lại và báo thành công giả.
- `plugins/workflow/src/main/java/com/vn9melody/openerp/plugins/workflow/service/WorkflowDefinitionService.java`: `publish` chỉ chấp nhận trạng thái `DRAFT`, ném 409 `WORKFLOW_DEFINITION_INVALID` khi không phải DRAFT hoặc khi write trả rỗng; `create` khi archive draft cũ cũng dùng guard `expected_status = DRAFT`.

### 5.3 Kiểm chứng

- Build: `mvn -o -f plugins/pom.xml install -DskipTests -q` → exit 0; `mvn -o -f plugins/employee/pom.xml install -DskipTests -q` (sau fix bổ sung `EmployeeRepository.insert`) → exit 0; `mvn -o -f src/backend/pom.xml -DskipTests package -q` → exit 0.
- Test trên PostgreSQL 16 thật (`openerp-postgres-primary`, DB `openerp_test_s22_fix` drop/create sạch) + Redis thật (`openerp-redis`), không dùng H2/mock DB: Tests run: 25, Failures: 0, Errors: 0, Skipped: 0 — BUILD SUCCESS (02:10 min, 2026-12-17 23:06:06 +07:00): S22BugFixIntegrationTest 4/4 PASS, ModuleRegistryTest 5/5 PASS, ModuleFoundationIntegrationTest 4/4 PASS, PublicSurfaceFlowIntegrationTest 4/4 PASS, CrossPluginEntityWritePortIntegrationTest 2/2 PASS, InventoryOutboxPublisherIntegrationTest 1/1 PASS, ModuleBoundaryArchitectureTest 5/5 PASS.
- `S22BugFixIntegrationTest.workflowPublishPersists` PASS: tạo definition `DRAFT` → publish 200 `WORKFLOW_PUBLISHED`/`data.status=PUBLISHED`/`published_at` có giá trị → GET trả `PUBLISHED` → SQL thật `plg_workflow_definitions.status = 'PUBLISHED'` và `published_at` khác null → publish lần 2 trả 409 `WORKFLOW_DEFINITION_INVALID`, DB vẫn `PUBLISHED`.

Test tự động liên quan:

```
docker exec openerp-postgres-primary psql -U openerp -d postgres -c "DROP DATABASE IF EXISTS openerp_test_s22_fix;" -c "CREATE DATABASE openerp_test_s22_fix OWNER openerp;"
QUARKUS_DATASOURCE_JDBC_URL=jdbc:postgresql://localhost:5432/openerp_test_s22_fix \
QUARKUS_DATASOURCE_READ_JDBC_URL=jdbc:postgresql://localhost:5432/openerp_test_s22_fix \
OPENERP_DATASOURCE_READ_ENABLED=false OPENERP_DATASOURCE_DEDICATED_ENABLED=false \
mvn -o -f src/backend/pom.xml test -Dtest="S22BugFixIntegrationTest,ModuleRegistryTest,ModuleFoundationIntegrationTest,PublicSurfaceFlowIntegrationTest,CrossPluginEntityWritePortIntegrationTest,InventoryOutboxPublisherIntegrationTest,ModuleBoundaryArchitectureTest" -DfailIfNoTests=false
```

### 5.4 Ghi chú bàn giao

- Provider/UI workflow không bị thay đổi contract; chỉ sửa đường persist và kiểm tra trạng thái publish.
- QA retest F-08 (workflow publish + trigger outbox) và xác nhận publish lại bị từ chối 409.

## 6. QA retest TR-S22-001 1.1 (2026-12-17) — Pass / Verified/Done

**Baseline retest:** branch `feat/sprint-13-plugin-inventory`, HEAD `453e9017` + working tree fix round (uncommitted), QA backend jar `:8090` + PostgreSQL `openerp_qa_s22` + Redis + web dist same-origin `:4200`; tenant `qa-s22-demo` seed qua API chính thức (`scripts/qa/s22-api-seed.mjs` 53 Pass/0 Fail/7 Info). Kết quả tổng: API 54 Pass/2 Fail (2 Fail do BUG-704), Browser 30 Pass/1 Fail (1 Fail do BUG-705). Chi tiết TR-S22-001 1.1.

- **API/DB:** B691-1, B691-2 Pass — definition `qa-s22-form-flow` GET `PUBLISHED` + `published_at=2026-12-17T16:18:20Z`, DB `plg_workflow_definitions` `PUBLISHED|published_at not null`; B691-3 Pass — publish lại → 409 `WORKFLOW_DEFINITION_INVALID`, DB giữ PUBLISHED; B691-5…B691-7 Pass — tạo definition thứ hai → DRAFT → publish → `PUBLISHED` (response/GET/DB) → publish lại 409; B691-4 Pass — trigger `form/FormResponse/form.response.submitted` `enabled=true` tồn tại trong `plg_workflow_triggers` (DB) — [qa-retest-api.log](../08_testing/evidence/s22-qa-2026-12-17/retest/qa-retest-api.log), [qa-retest-db-readonly-snapshot.log](../08_testing/evidence/s22-qa-2026-12-17/retest/qa-retest-db-readonly-snapshot.log).
- **UI:** `F06-691-1` Pass — `/settings/apps/workflow` render, tab `Luồng` hiển thị `qa-s22-form-flow` PUBLISHED; ảnh [retest-f06-workflow-desktop.png](../08_testing/evidence/s22-qa-2026-12-17/retest/retest-f06-workflow-desktop.png). Lưu ý QA chọn tab bằng text vì tab workflow chưa có `id` (theo dõi tại BUG-706).
- **E2E liên quan:** `F08-E2E-1` Pass — submit form từ browser tạo outbox `form.response.submitted` DELIVERED và workflow instance mới `0953a5a2-1cd0-448e-8e0f-f842a6b598f2` (`trigger=EVENT`, `COMPLETED`); tab `Lượt chạy` hiển thị 6 lượt chạy.
- **Caveat:** khi retest phát hiện `GET /api/v1/workflow/triggers` và `GET /api/v1/workflow/instances/{id}` trả HTTP 200 nhưng body JSON hỏng (lộ field Hibernate) → bước `NEW-704`/`B691-4`/`E2E-5` ghi nhận Fail theo hành vi endpoint, UI bấm `Mở` lượt chạy báo `Không tải được tiến trình lượt chạy.`. Đây là defect độc lập của tầng serialize workflow, không phải lỗi publish-noop; đã tách bug mới [BUG-704](BUG-704_workflow_serialization_corrupt_json.md). Trigger vẫn được tạo đúng (xác nhận DB).
- **Kết luận:** lỗi gốc BUG-691 (publish không lưu) đã hết, publish workflow persisted + trigger tạo đúng + UI hiển thị PUBLISHED — **Verified/Done**; defect JSON `/triggers` & `/instances/{id}` theo dõi tại BUG-704.

## 7. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-17 | QA tạo bug từ kết quả chạy thật TR-S22-001 1.0; trạng thái Open | QA run 2026-12-17; evidence `../08_testing/evidence/s22-qa-2026-12-17/` |
| 0.2 | 2026-12-17 | Developer fix theo work order PM; thêm mục 5 Fix, chuyển trạng thái **In Review** (chờ QA retest) | Developer fix Sprint 22 — xem mục 5 |
| 0.3 | 2026-12-17 | QA retest trên baseline fix (TR-S22-001 1.1): Pass phần lỗi gốc — chuyển trạng thái **Verified/Done** (PM tự quyết đóng item) | QA retest 2026-12-17; TR-S22-001 1.1; evidence `../08_testing/evidence/s22-qa-2026-12-17/retest/` |
