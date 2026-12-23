# [BUG-828] Workflow `CREDIT_OVERRIDE`/`CREDIT_LIMIT_CHANGE`/`CUSTOMER_MERGE` không có đường duyệt cho role holder sau fix IR-02 (`Finding A`, High)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `BUG-828` / Bug quy trình phê duyệt–phân quyền role (`Finding A`) / Sprint 14 — `sprint_14_plugin_crm` (2026-12-23) |
| Severity / trạng thái | **High** / **Open** — QA retest vòng 3 (`TR-S14-001` 1.3) trên baseline `origin/develop` `73cf7c4f` (PR #185); chờ `sdlc-developer` fix |
| Reporter / owner-agent / reviewer | `sdlc-qa` (QA retest vòng 3, `Finding A`) / `sdlc-developer` / `sdlc-qa` retest cùng `TR-S14-001` (1.4+) |
| Cập nhật / baseline / môi trường | 2026-12-23 / `origin/develop` `73cf7c4f` (PR #185) / PostgreSQL 16 + Redis 7 thật trên stack QA local; image backend `2cd240a16994`, web `89e4e732e2b6` |
| Input / dependency / write scope | `TR-S14-001` 1.3 §6.2 R-02 Finding A; `REV-S14-004` 1.0 `IR-02`; `BUG-827`; `CONF-S14-001` 3.0 `AC-10`, `AC-12`, `AC-21`; `DES-API-S14-001` 1.2; `CrmWorkflowSupport.APPROVER_ROLES`; write scope (dự kiến): `plugins/crm/.../bootstrap/CrmRolePermissionMatrix.java` (role defaults), `plugins/crm/.../resource|service` approval endpoints/DTO/UI drawer nếu cần, `plugins/crm/web/...` drawer/approval UI, test CRM/backend; không sửa migration cũ/AGENTS/rules/`.spec.ts` |

## 1. Hiện tượng và hệ quả

Sau fix `IR-02` (`TASK-817`/PR #185), `CrmContextSupport.roleUsers` gán đúng role holder (`CFO` cho `CREDIT_OVERRIDE`/`CREDIT_LIMIT_CHANGE`, `CRM_ADMIN` cho `CUSTOMER_MERGE`) và **không còn** fallback `TENANT_ADMIN`/`TENANT_OWNER` khi có role holder. Tuy nhiên:
- Role holder `CFO`/`CRM_ADMIN` (và các vai trò nghiệp vụ `SALES_MANAGER`/`BRANCH_MANAGER`/`AR_ACCOUNTANT`) **không có** permission `workflow:task:action` → gọi `POST /api/v1/workflow/tasks/{id}/actions` nhận `403 IAM_PERMISSION_DENIED_FUNCTIONAL`.
- CRM **không có** endpoint approval-action cho `CREDIT_OVERRIDE` (sales order), `CREDIT_LIMIT_CHANGE` (account), `CUSTOMER_MERGE` (account) — chỉ có cho quotation/contract/RMA/payment reversal.
- `admin`/`admin2` không còn là assignee → `403 WORKFLOW_TASK_NOT_ASSIGNEE`.
- UI drawer đơn hàng `SO-00019` tab Phê duyệt chỉ có bước `GỬI DUYỆT`, `approveButtons=0`.

Hệ quả: task duyệt của 3 workflow này **kẹt**, không actor nào duyệt được qua HTTP/UI (trên `TR-S14-001` 1.2 `admin`/`admin2` duyệt được qua workflow API → hồi quy quy trình duyệt), ảnh hưởng `AC-21` và 3 workflow DOA.

## 2. Tái hiện (theo `TR-S14-001` 1.3 §6.2 R-02 bước 8–10)

1. Tạo đơn vượt hạn mức (`SO-00019` `PENDING_APPROVAL`) / yêu cầu tăng hạn mức (`CREDIT_LIMIT_CHANGE`) / merge account nguồn có receivable mở (`CUSTOMER_MERGE`).
2. `CFO` (hoặc `CRM_ADMIN`) gọi `POST /api/v1/workflow/tasks/{id}/actions` → `403 IAM_PERMISSION_DENIED_FUNCTIONAL` (thiếu `workflow:task:action`).
3. `admin2`/`admin` gọi cùng endpoint → `403 WORKFLOW_TASK_NOT_ASSIGNEE`.
4. CRM không có endpoint approval-action tương ứng; UI drawer đơn hàng tab Phê duyệt `approveButtons=0`.

## 3. Actual và expected

- **Actual:** 3 workflow (`CREDIT_OVERRIDE`, `CREDIT_LIMIT_CHANGE`, `CUSTOMER_MERGE`) gán đúng role holder nhưng không có đường duyệt HTTP/UI cho role holder; admin/admin2 không còn assignee → task kẹt.
- **Expected:** role holder nghiệp vụ duyệt được end-to-end qua HTTP (và UI drawer/đường duyệt phù hợp) cho cả 3 workflow; event `workflow.instance.completed` áp dụng trạng thái cuối (đơn `CONFIRMED`/hạn mức cập nhật/account `MERGED`) đúng callback hiện có; SoD/self-approval giữ nguyên; `admin`/`admin2` vẫn không phải assignee khi có role holder; fallback `TENANT_ADMIN`/`TENANT_OWNER` chỉ khi không có role holder; test PostgreSQL/Redis thật cho `CFO`/`CRM_ADMIN` + UI desktop/mobile (nếu có nút duyệt); không hạ chuẩn bảo mật (permission vẫn kiểm đúng vai trò).

## 4. Sửa và re-test

| Lần / baseline / môi trường / lệnh-bước | Actual / expected | Kết quả | Evidence / QA / ngày |
| :--- | :--- | :--- | :--- |
| Phát hiện — `TR-S14-001` 1.3 (`Finding A`, High) trên `73cf7c4f`, image `2cd240a16994`/`89e4e732e2b6` | `CFO`/`CRM_ADMIN` 403 `IAM_PERMISSION_DENIED_FUNCTIONAL`; `admin2` 403 `WORKFLOW_TASK_NOT_ASSIGNEE`; không có CRM approval-action; UI `approveButtons=0` | **Open** — QA verdict `Fail`, chờ `sdlc-developer` fix + QA retest | `TR-S14-001` 1.3 §6.2 R-02 bước 8–10; `results-api.json` 3 Fail (`wf.credit-override.cfo-approves-http`, `wf.credit-limit.cfo-approves-http`, `wf.merge.crmadmin-approves-http`); `results-browser-r3.json` `R2.finding.credit-override-no-ui-approval`; ảnh `r3-20`; `CrmRolePermissionMatrix.java:185-270`; `WorkflowResource.java:132,156`; `CrmWorkflowSupport.java:43-51` |

## 5. Liên kết

- QA: [`TR-S14-001`](../08_testing/01_TR-S14-001_crm_module_acceptance.md) 1.3 §6.2 R-02 `Finding A`.
- Liên quan: [`BUG-827`](./BUG-827_crm_workflow_role_users_missing_roles.md) (Medium, Open một phần), [`BUG-829`](./BUG-829_crm_contract_rma_ui_approval_missing_task_id.md) (Medium, Finding B), [`TASK-818`](./TASK-818_crm_qa_retest_round3_fixes.md).
- Independent review: [`REV-S14-004`](../09_review/04_REV-S14-004_independent_review.md) 1.0 `IR-02`.
