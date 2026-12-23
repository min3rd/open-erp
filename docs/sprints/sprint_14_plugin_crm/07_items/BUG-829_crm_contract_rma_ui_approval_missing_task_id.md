# [BUG-829] Drawer Hợp đồng/RMA thiếu `approval_task_id` → không hiển thị nút Duyệt/Từ chối (`Finding B`, Medium)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `BUG-829` / Bug UI–DTO hợp đồng/RMA / Sprint 14 — `sprint_14_plugin_crm` (2026-12-23) |
| Severity / trạng thái | **Medium** / **Fixed — chờ QA retest** — `sdlc-developer` fix `TASK-818` 2026-12-23 trên nhánh `fix/sprint-14-r3-828-829` (base `origin/develop` `e2259dcd`); test PostgreSQL 16/Redis 7 thật PASS; chưa commit/push; chờ `sdlc-qa` retest `TR-S14-001` 1.4+ |
| Reporter / owner-agent / reviewer | `sdlc-qa` (QA retest vòng 3, `Finding B`) / `sdlc-developer` / `sdlc-qa` retest cùng `TR-S14-001` (1.4+) |
| Cập nhật / baseline / môi trường | 2026-12-23 / `origin/develop` `73cf7c4f` (PR #185) / PostgreSQL 16 + Redis 7 thật trên stack QA local; image backend `2cd240a16994`, web `89e4e732e2b6` |
| Input / dependency / write scope | `TR-S14-001` 1.3 §4.15 R-02 Finding B; `REV-S14-004` 1.0 `IR-02`; `CONF-S14-001` 3.0 `AC-12`, `AC-14`, `AC-21`; `DES-API-S14-001` 1.2; write scope (dự kiến): `plugins/crm/src/main/java/.../dto/CrmContractDtos.java`, `CrmRmaDtos.java`, `CrmContractService.java`, `CrmRmaService.java`, test CRM, `plugins/crm/web/...` nếu cần; không sửa migration cũ/AGENTS/rules/`.spec.ts` |

## 1. Hiện tượng và hệ quả

`ContractDetailDto` và `SalesReturnDetailDto` (RMA) **không có** trường `approval_task_id` (Quotation có), trong khi UI drawer Hợp đồng/RMA đọc `approval_task_id`/`pending_task_id`/`task_id` để hiển thị nút Duyệt/Từ chối. Khi role holder nghiệp vụ (`CFO`/`BRANCH_MANAGER`) mở drawer Hợp đồng/RMA đang `PENDING_APPROVAL`, tab Phê duyệt báo "Chưa có công việc phê duyệt đang chờ cho hợp đồng/phiếu trả hàng này." (`unavailable=1`, `submitBtn=0`) dù task đang mở và có thể duyệt qua API CRM (200).

## 2. Tái hiện (theo `TR-S14-001` 1.3 §4.15 R-02 bước 5–6)

1. Tạo Hợp đồng/RMA và submit → `PENDING_APPROVAL`, workflow gán `CFO`/`BRANCH_MANAGER`.
2. Role holder mở drawer Hợp đồng/RMA, tab Phê duyệt → panel báo chưa có công việc phê duyệt, không có nút Duyệt/Từ chối.
3. Gọi API `POST /api/v1/crm/contracts/{id}/approval-action` (hoặc `/sales-returns/{id}/approval-action`) với task id → 200; UI sau đó hiển thị trạng thái đã duyệt.

## 3. Actual và expected

- **Actual:** `ContractDetailDto`/`SalesReturnDetailDto` thiếu `approval_task_id`; drawer hiển thị panel "Chưa có công việc phê duyệt đang chờ…" (`submitBtn=0`); role holder nghiệp vụ không có `workflow:task:action` nên không có đường duyệt thay thế từ UI.
- **Expected:** `ContractDetailDto`/`SalesReturnDetailDto` trả `approval_task_id` của task đang mở (cùng contract hiện có của Quotation, `CrmResponseKey.Json.APPROVAL_TASK_ID`, snake_case); drawer Hợp đồng/RMA hiển thị nút Duyệt/Từ chối và duyệt được end-to-end (desktop + mobile 390×844, 0 `console.error`, stable ID, i18n, không hồi quy drawer/quotation); test PostgreSQL/Redis thật cho detail pending/approved và UI evidence.

## 4. Sửa và re-test

| Lần / baseline / môi trường / lệnh-bước | Actual / expected | Kết quả | Evidence / QA / ngày |
| :--- | :--- | :--- | :--- |
| Phát hiện — `TR-S14-001` 1.3 (`Finding B`, Medium) trên `73cf7c4f`, image `2cd240a16994`/`89e4e732e2b6` | Drawer Hợp đồng/RMA pending báo chưa có công việc phê duyệt (`unavailable=1`, `submitBtn=0`); API duyệt 200 | **Open** — QA verdict `Fail`, chờ `sdlc-developer` fix + QA retest | `TR-S14-001` 1.3 §4.15 R-02 bước 5–6; `results-browser-r3.json` 2 Fail (`R2.cfo.contract.ui-approval-available`, `R2.branchmgr.rma.ui-approval-available`); ảnh `r3-07`, `r3-10`; `crm-contract-drawer.component.ts:153-155`; `crm-rma-drawer.component.ts:197-203`; `CrmQuotationDtos.java:264` |
| Fix Dev — `TASK-818` 1.0, baseline `e2259dcd` + working tree nhánh `fix/sprint-14-r3-828-829`; PG 16 `openerp_test_s14_818_crm` + Redis `/11`; lệnh: `mvn -B -f plugins/pom.xml -pl crm -Dtest='CrmQaRetestRound3IntegrationTest' -Duser.timezone=UTC -Dcrm.test.db=openerp_test_s14_818_crm -Dcrm.test.redis.index=11 test` | Kỳ vọng: `ContractDetailDto`/`SalesReturnDetailDto` trả `approval_task_id` của task đang mở (snake_case `CrmResponseKey.Json.APPROVAL_TASK_ID`, null khi không có task/không pending); drawer Hợp đồng/RMA hiển thị nút Duyệt/Từ chối (`unavailable=0`, `submitBtn=1`) và duyệt end-to-end desktop + mobile `390×844` | **Fixed — chờ QA retest** — `CrmWorkflowSupport.pendingTaskId(tenantId, entityType, entityId)` resolve task `PENDING`/`IN_PROGRESS` từ workflow link đang mở + `WorkflowCommandPort.progress` an toàn (null khi thiếu link/task/lỗi); thêm `approval_task_id` vào `ContractDetailDto`, `SalesReturnDetailDto` (và `SalesOrderDetailDto` cho BUG-828) trong `CrmContractService`/`CrmRmaService`/`CrmSalesOrderService.toDetail`; UI `crm-contract-drawer`/`crm-rma-drawer` đã đọc `approval_task_id` nên hiển thị dialog duyệt + submit; `crm.model.ts` bổ sung field; test PG/Redis thật `CrmQaRetestRound3IntegrationTest` **6/6 Pass** — contract draft `approval_task_id=null`, pending = task id, CFO `POST /crm/contracts/{id}/approval-action` 200 `ACTIVE`, sau duyệt `null`; RMA draft `null`, pending = task id, BRANCH_MANAGER `POST /crm/sales-returns/{id}/approval-action` 200 `APPROVED_WAIT_INVENTORY`, sau duyệt `null`; snake_case keys kiểm bằng `assertSnakeCaseKeys` | Files: `CrmWorkflowSupport.java`, `CrmContractDtos.java`, `CrmRmaDtos.java`, `CrmSalesOrderDtos.java`, `CrmContractService.java`, `CrmRmaService.java`, `CrmSalesOrderService.java`, `crm.model.ts`; test `CrmQaRetestRound3IntegrationTest.java`, `CrmTestEnv818.java`; log `.tmp/dev-818-test.log`; báo cáo Dev `TASK-818` §4/§4B — 2026-12-23 |

## 5. Liên kết

- QA: [`TR-S14-001`](../08_testing/01_TR-S14-001_crm_module_acceptance.md) 1.3 §4.15 R-02 `Finding B`.
- Liên quan: [`BUG-827`](./BUG-827_crm_workflow_role_users_missing_roles.md), [`BUG-828`](./BUG-828_crm_workflow_credit_merge_no_approval_path.md), [`TASK-818`](./TASK-818_crm_qa_retest_round3_fixes.md).
- Independent review: [`REV-S14-004`](../09_review/04_REV-S14-004_independent_review.md) 1.0 `IR-02`.
