# [BUG-810] Data scope `OWN` so sánh user id với `owner_employee_id` → SALES_REP/TELESALES/CS_STAFF thấy danh sách rỗng và 404 chính bản ghi mình tạo

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-810 / Bug phân quyền dữ liệu (data scope) / Sprint 14 (2026-12-22) |
| Severity / trạng thái | **High** / **Verified** (QA retest 2026-12-23 — `TR-S14-001` 1.1) (owner `sdlc-developer`; QA phát hiện khi kiểm API + UI 10 vai trò; chặn AC data scope/role — 3 vai trò nghiệp vụ không dùng được module) |
| Reporter / owner-agent / reviewer | `sdlc-qa` / `sdlc-developer` / QA |
| Cập nhật / baseline / môi trường | 2026-12-22 / branch `docs/sprint-14-crm-monolith-rework`, HEAD `9bf01cbb6ab0f1c474667f99cd3f981122a8c735` + working tree (96 file, chưa commit) / stack SME local: `openerp-backend` :8088, `openerp-web` :8080 (image rebuild từ working tree), PostgreSQL 16 + Redis 7; tenant QA `qa-s14-crm` (`5e14c0de-0000-4000-8000-000000000001`) |
| Input / dependency / write scope | `CONF-S14-001` 3.0 (AC-01/AC-21 data scope 9 vai trò), `DES-API-S14-001` §1.5, `TR-S14-001` 1.0 §API/§Flow 8; liên quan `TASK-808`; write scope gợi ý: `plugins/crm/src/main/java/com/vn9melody/openerp/plugins/crm/service/CrmDataScopeService.java` |

## 1. Hiện tượng và hệ quả

Với vai trò có `DefaultDataScope.OWN` (`SALES_REP`, `TELESALES`, `CS_STAFF`), mọi danh sách CRM trả về **0 bản ghi** và truy cập bản ghi do chính người dùng tạo/gắn owner là nhân viên của họ trả **404**. Nguyên nhân: `CrmDataScopeService.inScope()` gọi `isOwned(ownerEmployeeId, createdBy, actor)` với `actor = ctx.actorId()` (user id), trong khi `owner_employee_id` là **employee id**; `callerEmployeeId()` (ánh xạ user → employee qua `findEmployeeByUserId`) đã có nhưng không được dùng trong `isOwned`.

Hệ quả thực tế (đo trên stack thật):
- `salesrep` (`qa-s14-salesrep@example.com`, role `SALES_REP`, 35 quyền CRM, liên kết nhân viên `EMP-S14-001`): `POST /api/v1/crm/leads` trả 200 với `owner_employee_id` = `ef40b6fa-…` (EMP-S14-001) nhưng `GET /crm/leads?size=100` → `total_items=0`; `GET /crm/leads/{id vừa tạo}` → **404 `CRM_LEAD_NOT_FOUND`**; `GET /crm/overview` → `lead_counts.total=0`; accounts/orders/tickets đều `0`.
- `cs` (`CS_STAFF`, OWN): 2 ticket đã seed với `assignee_employee_id = EMP-S14-008` (user CS) nhưng `GET /crm/tickets?size=100` → `total_items=0`.
- UI: màn `/settings/apps/crm/leads` với `salesrep` hiển thị `Tổng: 0 bản ghi` (ảnh `f24-role-salesrep-leads-empty.png`).
- Test backend hiện có không bắt được vì fixture dùng **cùng UUID** cho user id và employee id (`asRole(actorId, …)` + `CrmTestDirectoryStub.addEmployee(actorId, …)`), nên `actor.equals(ownerEmployeeId)` luôn đúng trong test.

## 2. Tái hiện

1. Đăng nhập tenant `qa-s14-crm` bằng user `qa-s14-salesrep@example.com` (role `SALES_REP`, đã link nhân viên `EMP-S14-001`).
2. `POST /api/v1/crm/leads` body `{ "name": "QA OWN scope probe …", "phone": "0902999001" }` → 200, `owner_display = "Nguyễn Văn An (EMP-S14-001)"`, `owner_employee_id = ef40b6fa-dbeb-479f-a36e-53f5beb1e70d`.
3. `GET /api/v1/crm/leads?size=100` → `data.total_items = 0`, `items = []`.
4. `GET /api/v1/crm/leads/{id vừa tạo}` → 404 `CRM_LEAD_NOT_FOUND`.
5. Lặp lại với `qa-s14-cs@example.com` (role `CS_STAFF`): `GET /api/v1/crm/tickets?size=100` → `total_items = 0` dù ticket TKT-00001/TKT-00002 có assignee `EMP-S14-008` (chính user CS).

## 3. Actual và expected

- **Actual:** OWN scope so khớp `user id == owner_employee_id` (và `owner_employee_id == null && user id == created_by`) → mọi bản ghi có owner là employee id bị loại; user OWN không thấy dữ liệu của mình, tạo mới xong không đọc lại được (404).
- **Expected (DES-API §1.5 / AC-21):** OWN chỉ thấy dữ liệu do chính mình phụ trách: `owner_employee_id = employee gắn với user hiện tại` **hoặc** `created_by = user hiện tại`; bản ghi vừa tạo bởi SALES_REP phải xuất hiện trong danh sách và `GET` chi tiết trả 200; CS_STAFF thấy ticket được phân công cho mình.
- **Evidence:** `.tmp/qa-s14/results-api.json` (checks `scope.own.salesrep-created-lead-visible`, `scope.own.cs-assigned-tickets-visible`, `scope.visibility.matrix`), `.tmp/qa-s14/results-browser-flows.json` (`F8.role.salesrep.leads-visible`), ảnh `docs/sprints/sprint_14_plugin_crm/08_testing/evidence/qa-2026-12-22/f24-role-salesrep-leads-empty.png`, log API `.tmp/qa-s14/logs/browser-flows.log`.
- **Code refs (QA đọc, không sửa):** `CrmDataScopeService.inScope` (`case OWN -> isOwned(ownerEmployeeId, createdBy, actor)`) và `isOwned`; `CrmContextSupport.actorId()` = `tenantContext.userId()`; `callerEmployeeId()` = `findEmployeeByUserId(actor)`.

## 4. Sửa và re-test

| Lần / baseline / môi trường / lệnh-bước | Actual / expected | Kết quả | Evidence / QA / ngày |
| :--- | :--- | :--- | :--- |
| Lần 1 / HEAD `9bf01cbb` + working tree / stack QA local (tenant `qa-s14-crm`) / API probe + UI flow F8 | `list_total=0`, `GET own=404`, CS tickets `0` / phải thấy bản ghi của mình | **Fail** | `results-api.json`, `results-browser-flows.json`, `f24-role-salesrep-leads-empty.png` / `sdlc-qa` / 2026-12-22 |
| Fix vòng 1 / HEAD `9bf01cbb` + working tree (2026-12-22) / PostgreSQL 16 + Redis 7 thật, DB/Redis riêng `openerp_test_s14_814_crm` + Redis `/10` (`_append/_backfill/_rls` riêng) / `mvn -B -f plugins/pom.xml -pl crm -Dtest=CrmOwnDataScopeIntegrationTest -Dsurefire.failIfNoSpecifiedTests=false -Dcrm.test.db=openerp_test_s14_814_crm -Dcrm.test.redis.index=10 -Dcrm.db.append=openerp_test_s14_814_append -Dcrm.db.backfill=openerp_test_s14_814_backfill -Dcrm.db.rls=openerp_test_s14_814_rls test`; full suite `mvn -B -f plugins/pom.xml -pl crm -Dtest='Crm*IntegrationTest' -Dsurefire.failIfNoSpecifiedTests=false -Dcrm.test.db=openerp_test_s14_814_crm -Dcrm.test.redis.index=10 -Dcrm.db.append=openerp_test_s14_814_append -Dcrm.db.backfill=openerp_test_s14_814_backfill -Dcrm.db.rls=openerp_test_s14_814_rls test` | Trước: `OWN` so `ctx.actorId()` (user id) với `ownerEmployeeId` (employee id) → list 0/GET 404, CS ticket 0. Sau: `CrmDataScopeService.inScope/isOwned` dùng `callerEmployeeId()` cho owner, giữ fallback `created_by == actor` khi owner null; test mới `CrmOwnDataScopeIntegrationTest` (user id ≠ employee id): OWN thấy lead/ticket của mình, không thấy người khác (GET 404), ownerless lead theo `created_by`, CS_STAFF thấy ticket assigned; TEAM/BRANCH/ALL đúng | **Fixed — chờ QA retest** (test mới 2/2 Pass; full suite 21 class/71 test, 0 Fail/Error/Skipped, BUILD SUCCESS) | `.tmp/dev-814/bug810-test.log`, `.tmp/dev-814/crm-full-suite.log` / `sdlc-developer` / 2026-12-22 |
| QA retest 2026-12-23 (`TR-S14-001` 1.1) / HEAD `9bf01cbb` + working tree + `TASK-814`/`TASK-815`; image backend `c353167ad755`, web `5a25aaa82588`; token `3a3e73eae15a5e18`; tenant `qa-s14-crm`; backend CRM full suite trên DB mới `openerp_test_s14_qa2_crm` + Redis `/3` (76 test, gồm `CrmOwnDataScopeIntegrationTest` 2/2); `api-retest.mjs`; `browser-flows.mjs` F8 | API 11 user/9 role: `scope.own.salesrep-created-lead-visible` (create 200, list total 30 chỉ owner salesrep, GET own 200 `CRM_LEAD_GET_SUCCESS`), `scope.own.salesrep-foreign-lead-hidden` (GET 404), telesales own lead visible (list 4), `scope.own.cs-assigned-tickets-visible` (total 2, GET own 200, assignee=CS), `scope.own.cs-foreign-ticket-hidden` (404); TEAM salesmgr 32; BRANCH branchmgr 35 chỉ CN-HN, HCM lead 404; ALL admin/admin2/cfo/auditor/crmadmin cùng 42. UI F8: salesrep `/leads` rows=33; CS `/tickets` rows=2 / kỳ vọng OWN thấy bản ghi của mình, không thấy người khác; TEAM/BRANCH/ALL đúng | **Verified** | `results-api.json` `scope.*` 15/15, `results-browser-flows.json` F8, `f24-role-salesrep-leads-own.png`, `f24b-role-cs-tickets-own.png` / `sdlc-qa` / 2026-12-23 |

Gợi ý sửa (đề xuất qua PM): dùng `callerEmployeeId()` trong nhánh `OWN` (và các nhánh `TEAM`/`BRANCH` khi so owner), giữ `created_by = actor` cho bản ghi chưa có owner; bổ sung test backend với user id ≠ employee id (fixture thật như QA tenant).

## 5. Bàn giao

- Chuyển `sdlc-developer` sửa `CrmDataScopeService`; QA re-test bằng API probe (`results-api.mjs`) + UI flow F8 (`browser-flows.mjs`) trên cùng TR `TR-S14-001` (tăng version, giữ lần Fail này) và ảnh mới.
- **Fix vòng 1 (2026-12-22) — `sdlc-developer`:** sửa `plugins/crm/src/main/java/com/vn9melody/openerp/plugins/crm/service/CrmDataScopeService.java` (`isOwned` so owner với `callerEmployeeId()`; fallback `ownerEmployeeId == null && actor == createdBy`; `TEAM`/`BRANCH` dùng cùng `isOwned`); thêm test `plugins/crm/src/test/java/com/vn9melody/openerp/plugins/crm/CrmOwnDataScopeIntegrationTest.java`; không đổi contract, không đụng DB/Redis test khác. QA retest API probe + F8 trên backend rebuild; xác nhận SALES_REP/TELESALES/CS_STAFF OWN, TEAM/BRANCH/ALL; cập nhật cùng `TR-S14-001`.
- Không chặn các luồng vai trò `ALL` (admin/CFO/Auditor/CRM_ADMIN/AR/BRANCH_MANAGER/SALES_MANAGER); chặn DoD vì **High**.
