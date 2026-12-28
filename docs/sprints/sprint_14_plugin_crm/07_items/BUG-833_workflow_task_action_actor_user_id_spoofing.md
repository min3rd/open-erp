# [BUG-833] Workflow task action tin `actor_user_id` client — giả danh assignee, vượt DOA/SoD (`IR-07`, High)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `BUG-833` / Bug bảo mật phân quyền — workflow task action actor binding (`IR-07`) / Sprint 14 — `sprint_14_plugin_crm` (phát hiện `REV-S14-005` 1.0 ngày 2026-12-28) |
| GitHub Issue | #197 (https://github.com/min3rd/open-erp/issues/197) |
| Severity / trạng thái | **High** / **Fixed — chờ QA retest (Dev 2026-12-28; QA retest `TR-S14-001` > 1.6 và independent reviewer xác nhận lại chưa thực hiện)** — owner `sdlc-developer` + `sdlc-architect` (contract actor workflow), QA retest `sdlc-qa`; đích: QA retest + independent reviewer xác nhận lại trước khi đóng/closure |
| Reporter / owner-agent / reviewer | Reviewer độc lập `REV-S14-005` 1.0 (`IR-07`) / `sdlc-developer` (fix), `sdlc-architect` (contract `DES-API-S08-001` 0.3), `sdlc-qa` (retest cùng `TR-S14-001` > 1.6), independent reviewer mới xác nhận lại |
| Ngày / baseline / môi trường | Phát hiện 2026-12-28 / baseline `78c9d450` + nền `origin/develop` `71fb4c78`; fix baseline nhánh `docs/sprint-14-tr-1-6-closure` HEAD `7ad6f469` (sau merge `origin/develop` `e58f556b`), thay đổi working tree chưa commit/push / PostgreSQL 16 + Redis 7 thật, DB/Redis test riêng `openerp_test_s14_820_crm` (`/12`) và `openerp_test_s14_820_workflow` (`/13`); không rebuild/reset container dùng chung |
| Input / dependency / write scope | `REV-S14-005` 1.0 §4.2; `TR-S14-001` 1.6 (QA sign-off phạm vi Sprint 14 chưa phủ đường này); `AC-01`, `AC-21`, các AC duyệt workflow; `DES-API-S08-001` 0.3 (contract actor/scope); `TASK-820`; write scope Dev: `plugins/workflow/src/main/java/**`, `plugins/workflow/web/src/app/**`, `plugins/crm/web/src/app/**` (UI bỏ `actor_user_id`), test workflow/CRM liên quan; không sửa migration cũ/AGENTS/rules/`.spec.ts`/`TR-S14-001`/docs PM-QA-REV |

## 1. Hiện tượng và hệ quả

`POST /api/v1/workflow/tasks/{id}/actions` nhận `actor_user_id` từ body client (`WorkflowResource.java:125`, `TaskActionRequest`) và truyền thẳng `request.actorUserId()` vào `WorkflowEngineService.act` (`WorkflowResource.java:154-164`). Engine kiểm tra quyền duyệt (`assignees`/`candidates`) và self-approval trên chính giá trị client gửi (`WorkflowEngineService.java:144-168`), không đối chiếu `TenantContext.userId()` đã xác thực. Vì vậy bất kỳ user nào giữ `workflow:task:action` — 5 vai trò CRM vừa được cấp qua `TASK-818` (`SALES_MANAGER`, `BRANCH_MANAGER`, `AR_ACCOUNTANT`, `CFO`, `CRM_ADMIN`) cùng `TENANT_ADMIN`/`TENANT_OWNER`/`GENERAL_MANAGER`/`STAFF` — có thể gửi `actor_user_id` của assignee khác để APPROVE/REJECT/RETURN/REASSIGN task, vượt phân công DOA và self-approval SoD. Không vượt ranh giới tenant (RLS/tenant context vẫn giữ) nhưng là leo thang đặc quyền trong tenant ở đường phê duyệt nghiệp vụ.

## 2. Tái hiện (source-level, theo `REV-S14-005` §4.2)

1. User có `workflow:task:action` (ví dụ `AR_ACCOUNTANT` hoặc `CRM_ADMIN`) gọi `GET /api/v1/workflow/tasks/inbox?scope=ALL` để lấy danh sách task `PENDING`/`IN_PROGRESS` kèm `id`, `assignees`.
2. Chọn task không thuộc vai trò mình (ví dụ `CONTRACT_APPROVAL` đang gán `CFO`), gọi `POST /api/v1/workflow/tasks/{id}/actions` với body `{"actor_user_id":"<user_id của CFO>","action":"APPROVE","comment":"..."}`.
3. `WorkflowEngineService.act` coi actor là CFO → qua kiểm tra assignee; có thể dùng `REASSIGN` với `actor_user_id` của assignee khác và `target_user_id` = chính mình để chiếm task.
4. QA r4/r5 chưa phủ: test API/workflow luôn gửi `actor_user_id` đúng caller; không có test gửi actor khác caller.

## 3. Actual và expected

- **Actual:** `actor_user_id` client là nguồn tin cậy cho assert assignee/candidate/self-approval; caller có `workflow:task:action` có thể giả danh assignee khác.
- **Expected (contract `DES-API-S08-001` 0.3):**
  - Actor luôn lấy từ `TenantContext.userId()` đã xác thực; `actor_user_id` chỉ còn optional/deprecated để tương thích ngược. Nếu client gửi `actor_user_id` khác caller → **403 `WORKFLOW_ACTOR_MISMATCH`**; nếu null → dùng caller; chưa xác thực → **401 `UNAUTHORIZED`**.
  - Assignee/candidate/self-approval kiểm trên actor đã xác thực. `REASSIGN` yêu cầu actor là assignee hiện tại + `target_user_id` bắt buộc; `CLAIM` yêu cầu actor là candidate; `RETURN` yêu cầu target node hợp lệ; vi phạm → 403 `WORKFLOW_TASK_NOT_ASSIGNEE`/400 tương ứng, task không đổi trạng thái.
  - UI/service (`plugins/workflow/web`, `plugins/crm/web`) không gửi `actor_user_id` lệch contract (bỏ khỏi payload; server tự lấy actor).
- **Acceptance test (PostgreSQL 16 + Redis 7 thật):** caller gửi actor khác caller → 403 `WORKFLOW_ACTOR_MISMATCH` và task không đổi trạng thái; caller không phải assignee → 403 `WORKFLOW_TASK_NOT_ASSIGNEE`; `REASSIGN` trái phép → 403; caller đúng assignee → 200; phủ 5 role CRM (`SALES_MANAGER`, `BRANCH_MANAGER`, `AR_ACCOUNTANT`, `CFO`, `CRM_ADMIN`) + `admin`/`admin2`; giữ regression hiện có.

## 4. Sửa và re-test

| Lần / baseline / môi trường | Actual / expected | Kết quả | Evidence / QA / ngày |
| :--- | :--- | :--- | :--- |
| Phát hiện — `REV-S14-005` 1.0 trên baseline `78c9d450`/`71fb4c78` | `POST /workflow/tasks/{id}/actions` tin `actor_user_id` client; role giữ `workflow:task:action` giả danh assignee | **Open — High (blocker closure)** | `REV-S14-005` §4.2 (`WorkflowResource.java:125,154-164`; `WorkflowEngineService.java:144-168`) / independent reviewer / 2026-12-28 |
| PM cấp ID + dispatch `sdlc-developer` (Architect `DES-API-S08-001` 0.3, `TASK-820`) trên baseline `7ad6f469` | Sửa backend actor binding + test PostgreSQL/Redis thật + cập nhật UI không gửi `actor_user_id` | **In Progress — dispatched 2026-12-28** | `TASK-820`; contract `DES-API-S08-001` 0.3 / `sdlc-pm` / 2026-12-28 |
| Fix Dev — baseline `7ad6f469` (working tree, chưa commit/push) | Actor luôn từ `TenantContext.userId()`; `actor_user_id` optional/deprecated, khác caller → 403 `WORKFLOW_ACTOR_MISMATCH` (task không đổi); thiếu auth → 401 `UNAUTHORIZED`; assignee/candidate/self-approval kiểm trên actor xác thực; `REASSIGN` yêu cầu assignee hiện tại + `target_user_id`, `CLAIM` yêu cầu candidate, `RETURN` target node `APPROVAL`/`TASK` khác node hiện tại; UI workflow/CRM bỏ `actor_user_id` khỏi payload; thêm i18n key lỗi workflow | **Fixed — chờ QA retest** | `CrmWorkflowActorScopeIntegrationTest` **4/4 Pass** (DB `openerp_test_s14_820_crm`, Redis `/12`, log `.tmp/dev-820-test.log`): mismatch 403 không đổi `status`/`assignees`/`action_votes`/event, non-assignee 403, 5 role CRM + `admin`/`admin2`, `REASSIGN`/`CLAIM`/`RETURN` trái phép/hợp lệ, self-approval 403, legacy actor=self 200; regression `CrmQaRetestRound3IntegrationTest` **6/6** + `CrmWorkflowRoleUsersIntegrationTest` **3/3** Pass, `WorkflowCrmContractsIntegrationTest` **8/8** Pass; `ng build workflow-plugin`/`crm-plugin`/`web` exit 0; harness Playwright local **30/30** Pass; chi tiết `TASK-820` §4/§4B / `sdlc-developer` / 2026-12-28 |

## 5. Bàn giao / liên kết

- **Owner:** `sdlc-developer`; **Architect:** `sdlc-architect` (contract actor/scope); **QA:** `sdlc-qa` retest cùng `TR-S14-001` > 1.6 (giữ lịch sử 1.0–1.6, evidence mới unique); **independent reviewer:** xác nhận lại sau QA.
- **Liên kết:** [`REV-S14-005`](../09_review/05_REV-S14-005_independent_review_rereview.md) §4.2/§7.2; [`TASK-820`](./TASK-820_workflow_actor_binding_inbox_scope_fix.md); [`BUG-834`](./BUG-834_workflow_inbox_scope_all_role_holder.md); [`TR-S14-001`](../08_testing/01_TR-S14-001_crm_module_acceptance.md) 1.6.
- **Không chặn QA Pass cũ:** QA sign-off `TR-S14-001` 1.6 vẫn là lịch sử (phạm vi QA đã kiểm); lỗi mới này chặn closure theo tiêu chí 0 Critical/High mở cho đến khi fix + retest + reviewer PASS.
