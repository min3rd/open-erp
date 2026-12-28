# [BUG-834] Workflow inbox `scope=ALL` trả toàn bộ task cho role chỉ có `workflow:task:action` (`IR-08`, Medium)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `BUG-834` / Bug bảo mật dữ liệu workflow — inbox scope/all (`IR-08`) / Sprint 14 — `sprint_14_plugin_crm` (phát hiện `REV-S14-005` 1.0 ngày 2026-12-28) |
| GitHub Issue | #198 (https://github.com/min3rd/open-erp/issues/198) |
| Severity / trạng thái | **Medium** / **Fixed — chờ QA retest (Dev 2026-12-28; QA retest `TR-S14-001` > 1.6 và independent reviewer xác nhận lại chưa thực hiện)** — owner `sdlc-developer` + `sdlc-architect` (contract scope), QA retest `sdlc-qa`; đích: QA retest + independent reviewer xác nhận lại trước khi đóng/closure. |
| Reporter / owner-agent / reviewer | Reviewer độc lập `REV-S14-005` 1.0 (`IR-08`) / `sdlc-developer` (fix), `sdlc-architect` (contract `DES-API-S08-001` 0.3), `sdlc-qa` (retest cùng `TR-S14-001` > 1.6), independent reviewer mới xác nhận lại |
| Ngày / baseline / môi trường | Phát hiện 2026-12-28 / baseline `78c9d450` + nền `origin/develop` `71fb4c78`; fix baseline nhánh `docs/sprint-14-tr-1-6-closure` HEAD `7ad6f469` (sau merge `origin/develop` `e58f556b`), thay đổi working tree chưa commit/push / PostgreSQL 16 + Redis 7 thật, DB/Redis test riêng `openerp_test_s14_820_crm` (`/12`) và `openerp_test_s14_820_workflow` (`/13`); không rebuild/reset container dùng chung |
| Input / dependency / write scope | `REV-S14-005` 1.0 §4.3; `TR-S14-001` 1.6 §4.17/§6.2 (chỉ kiểm mặc định `scope=MINE`); `BUG-830`/`TASK-819`; `DES-API-S08-001` 0.3; `TASK-820`; write scope Dev: `plugins/workflow/src/main/java/**`, `plugins/workflow/web/src/app/**`, test workflow/CRM liên quan; không sửa migration cũ/AGENTS/rules/`.spec.ts`/`TR-S14-001`/docs PM-QA-REV |

## 1. Hiện tượng và hệ quả

`GET /api/v1/workflow/tasks/inbox` (`WorkflowResource.java:131-152`) chỉ cần `workflow:task:action`; `mineOnly` chỉ đúng cho `scope == null` hoặc `MINE`, mọi scope khác (`ALL`, `CANDIDATE`, rác) rơi vào nhánh trả **toàn bộ task** của tenant (`WorkflowQueries.taskInbox` chỉ lọc tenant + statuses, không lọc assignee/candidate). Response task gồm `assignees`, `candidates`, `instance_id`, `node_id`, `status` (`WorkflowTask.java:7-31`). Vì vậy role holder chỉ có `workflow:task:action` (không có `workflow:instance:read`) có thể gọi `scope=ALL` để xem toàn bộ task đang chờ/xử lý của mọi người trong tenant — vượt ranh giới quyền mà `BUG-830`/`TASK-819` tuyên bố (role holder chỉ thấy việc của mình) và là tiền đề trực tiếp cho `IR-07`. UI vẫn hiện nút "Tất cả" cho role holder (`workflow-screen.component.html:134-150`, `workflow-screen.component.ts:1009-1015`; ảnh r5-01/r5-06/r5-09).

## 2. Tái hiện (theo `REV-S14-005` §4.3)

1. Đăng nhập `CFO` hoặc `CRM_ADMIN` (chỉ có `workflow:task:action`, không có `workflow:instance:read`).
2. Gọi `GET /api/v1/workflow/tasks/inbox?scope=ALL` → nhận toàn bộ task `PENDING`/`IN_PROGRESS` của tenant kèm `assignees`/`candidates` (thay vì 403 hoặc chỉ task của mình).
3. Trên UI `/apps/workflow` tab inbox: nút "Tất cả" vẫn hiển thị cạnh "Của tôi"; bấm "Tất cả" gọi API `scope=ALL`.
4. `scope=CANDIDATE` hoặc scope rác cũng trả toàn bộ task thay vì đúng semantics/validate enum.

## 3. Actual và expected

- **Actual:** mọi scope khác `MINE` trả toàn bộ task tenant cho role chỉ có `workflow:task:action`; UI luôn hiện nút "Tất cả".
- **Expected (contract `DES-API-S08-001` 0.3):**
  - Enum `scope`: `MINE` (default), `CANDIDATE`, `ALL`; giá trị khác → **400 `WORKFLOW_SCOPE_INVALID`**.
  - `MINE`: task có assignees/candidates chứa caller; `CANDIDATE`: task có candidates chứa caller (lọc đúng người dùng, không trả toàn bộ).
  - `ALL`: chỉ cho caller có `workflow:instance:read` hoặc platform/wildcard `*`/`workflow:*`/admin; role chỉ có `workflow:task:action` gọi `ALL` → **403 `WORKFLOW_SCOPE_FORBIDDEN`**.
  - UI: ẩn nút "Tất cả" (và không gọi `scope=ALL`) khi không có `workflow:instance:read`; giữ `scope=MINE` mặc định; URL/state hiện hành giữ nguyên.
  - Test: API âm tính `CFO`/`CRM_ADMIN` gọi `scope=ALL` → 403, `CANDIDATE` không lộ task ngoài candidate, invalid → 400; admin có `workflow:instance:read` gọi `scope=ALL` → 200; UI role holder không thấy nút "Tất cả", admin thấy; trên PostgreSQL 16 + Redis 7 thật.

## 4. Sửa và re-test

| Lần / baseline / môi trường | Actual / expected | Kết quả | Evidence / QA / ngày |
| :--- | :--- | :--- | :--- |
| Phát hiện — `REV-S14-005` 1.0 trên baseline `78c9d450`/`71fb4c78` | `scope=ALL`/mọi scope khác `MINE` trả toàn bộ task cho role holder; UI hiện nút "Tất cả" | **Open — Medium (xử lý cùng `IR-07`)** | `REV-S14-005` §4.3 (`WorkflowResource.java:131-152`, `WorkflowQueries.java:124-143`, UI) / independent reviewer / 2026-12-28 |
| PM cấp ID + dispatch `sdlc-developer` (`TASK-820`) trên baseline `7ad6f469` | Siết scope permission + enum/CANDIDATE + UI ẩn nút; test API/UI âm tính trên PostgreSQL/Redis thật | **In Progress — dispatched 2026-12-28** | `TASK-820`; contract `DES-API-S08-001` 0.3 / `sdlc-pm` / 2026-12-28 |
| Fix Dev — baseline `7ad6f469` (working tree, chưa commit/push) | Enum `scope` `MINE` (mặc định, null/rỗng/khoảng trắng) / `CANDIDATE` (chỉ `candidates` chứa caller) / `ALL` (yêu cầu `workflow:instance:read`, `workflow:*`, `*` hoặc platform; thiếu → 403 `WORKFLOW_SCOPE_FORBIDDEN`); giá trị khác → 400 `WORKFLOW_SCOPE_INVALID`; inbox đọc đủ trang (`pageThrough`); UI ẩn nút "Tất cả" `workflow-screen-btn-4` fail-closed và không gọi `scope=ALL` (kể cả `loadReports`), fallback `MINE` khi 403; thêm i18n key lỗi | **Fixed — chờ QA retest** | Test API PostgreSQL/Redis thật trong `CrmWorkflowActorScopeIntegrationTest` **4/4 Pass** (DB `openerp_test_s14_820_crm`, Redis `/12`, log `.tmp/dev-820-test.log`): `CFO`/`CRM_ADMIN`/`SALES_MANAGER`/`AR_ACCOUNTANT`/`admin2` gọi `scope=ALL` → 403 `WORKFLOW_SCOPE_FORBIDDEN` (`params.scope=ALL`, `params.required_permission=workflow:instance:read`, `errors[0].field=scope`); scope rác → 400 `WORKFLOW_SCOPE_INVALID`; `CANDIDATE` lọc đúng candidate (AR assignee-only không thấy task); `MINE` mặc định/`mine`/rỗng giữ hành vi; admin có `workflow:instance:read` hoặc wildcard `workflow:*`/`*` gọi `scope=ALL` 200 đủ task tenant; harness Playwright local **30/30** Pass (role holder `CFO` không thấy `#workflow-screen-btn-4`, không phát `scope=ALL`, admin thấy nút và gọi `scope=ALL` 200; desktop + mobile `390×844` overflow 0, 0 `console.error`); chi tiết `TASK-820` §4/§4B / `sdlc-developer` / 2026-12-28 |

## 5. Bàn giao / liên kết

- **Owner:** `sdlc-developer`; **Architect:** `sdlc-architect`; **QA:** `sdlc-qa` retest cùng `TR-S14-001` > 1.6 (giữ lịch sử, evidence mới); **independent reviewer:** xác nhận lại.
- **Liên kết:** [`REV-S14-005`](../09_review/05_REV-S14-005_independent_review_rereview.md) §4.3/§7.2; [`BUG-833`](./BUG-833_workflow_task_action_actor_user_id_spoofing.md); [`TASK-820`](./TASK-820_workflow_actor_binding_inbox_scope_fix.md); [`BUG-830`](./BUG-830_workflow_inbox_403_console_errors_for_role_holders.md); [`TR-S14-001`](../08_testing/01_TR-S14-001_crm_module_acceptance.md) 1.6.
