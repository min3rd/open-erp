# [DES-API-S08-001] API Contract: Form, Workflow, Event Hub, Public access

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | DES-API-S08-001 / Thiết kế API / Sprint 08 |
| Trạng thái / phiên bản / cập nhật | Draft / 0.3 / 2026-12-28 — chốt actor từ danh tính đã xác thực `TenantContext.userId()` cho `POST /tasks/{id}/actions` và enum/permission cho `GET /tasks/inbox` (`IR-07`/`IR-08`, [ADR-S14-003](../../../sprint_14_plugin_crm/05_solutions/04_ADR-S14-003_workflow_actor_scope_contract.md) 1.0); giữ lịch sử 0.2 (2026-11-02: response detail kèm snapshot; CSV/summary đa version; thêm `FORM_REF_TYPE_IMMUTABLE`) |
| Owner / reviewer | Solution Architect / Chủ dự án (design review) |
| Đầu vào | [DES-ARCH-S08-001](../arch/01_DES-ARCH-S08-001_components_and_flows.md), [DES-DB-S08-001](../db/01_DES-DB-S08-001_form_workflow_schema.md), chuẩn [api_standards](../../../../../.agents/rules/api_standards.md), [REV-S14-005](../../../sprint_14_plugin_crm/09_review/05_REV-S14-005_independent_review_rereview.md) 1.0, [ADR-S14-003](../../../sprint_14_plugin_crm/05_solutions/04_ADR-S14-003_workflow_actor_scope_contract.md) 1.0 |
| Đọc trước / đọc tiếp | [DES-DB-S08-001](../db/01_DES-DB-S08-001_form_workflow_schema.md) / [DES-UI-S08-001](../ui/01_DES-UI-S08-001_form_workflow_ui.md) |

## 1. Quy ước bắt buộc

- **4 khuôn mẫu response chuẩn**: single `{success, code, message, params, data}`; paged `data: {items, page, size, total_items, total_pages}` (bắt buộc tên `items`/`total_items`); list `data: {items:[...]}`; error `{success:false, code, message, params, errors:[{field, code, params}], timestamp}`.
- `code` UPPER_SNAKE_CASE; mỗi plugin có `FormErrorCode` / `WorkflowErrorCode` (mirror SDK `ApiResponse/ResponseKey/ErrorCode`); mọi key payload dùng `ResponseKey` enum — cấm string literal.
- Route plugin đi qua gateway `/{base}/api/v1/plugins/runtime/{plugin}{path}`; permission theo `@RequirePermission`; tenant từ header gateway (plugin không nhận tenant do client gửi).
- Cấm message địa phương cứng — Frontend hiển thị từ `code` + `params` qua i18n.
- **Danh tính & tenant:** actor/người thực hiện luôn lấy từ danh tính đã xác thực (`TenantContext.userId()` qua JWT/`ModuleAccessFilter`), tenant lấy từ `TenantContext.tenantId()` (RLS fail-closed); không tin actor/tenant do client gửi. Chi tiết chốt ở §4.1 (v0.3).

## 2. Plugin `form` — API quản trị (`/api/v1/form`, auth)

| Method | Path | Permission | Request | Response (mẫu) |
| :--- | :--- | :--- | :--- | :--- |
| GET | `/forms?status&search&page&size` | `form:definition:manage` | — | Paged `FORM_LIST_SUCCESS` |
| POST | `/forms` | `form:definition:manage` | `{slug?, title, description, document}` | Single `FORM_CREATE_SUCCESS` |
| GET | `/forms/{id}` | `form:definition:manage` | — | Single |
| PUT | `/forms/{id}` | `form:definition:manage` | `{title?, document?, entity_mapping?}` — validate ref/logic; version++ nếu có response | Single `FORM_UPDATE_SUCCESS` |
| DELETE | `/forms/{id}` | `form:definition:manage` | — | Single `FORM_DELETE_SUCCESS` (chỉ khi chưa có response) |
| POST | `/forms/{id}/publish` / `/close` | `form:definition:manage` | `{captcha?, close_at?, response_limit?}` | Single `FORM_PUBLISH_SUCCESS` / `FORM_CLOSE_SUCCESS` |
| GET | `/forms/{id}/versions` | `form:definition:manage` | — | List `FORM_VERSIONS_SUCCESS` |
| GET | `/responses?form_id&from&to&status&page&size` | `form:response:read` | — | Paged `FORM_RESPONSE_LIST_SUCCESS` |
| GET | `/responses/{id}` | `form:response:read` | — | Single `FORM_RESPONSE_DETAIL_SUCCESS` — **kèm `form_version` + `document` snapshot của version đó** để render self-contained |
| GET | `/forms/{id}/summary` | `form:response:read` | — | Single `FORM_RESPONSE_SUMMARY_SUCCESS` — group theo `ref` xuyên version (label lấy từ version mới nhất chứa ref; type bất biến sau publish) |
| GET | `/forms/{id}/responses/export` | `form:response:export` | — | CSV stream — cột = **union các `ref`** trong phạm vi xuất; mỗi dòng giá trị theo answers JSON; dòng header ghi label theo version mới nhất chứa ref |
| GET | `/forms/{id}/entity-mapping-check` | `form:definition:manage` | — | Single — kiểm tra registry + validate field |

## 3. Plugin `form` — API public (ẩn danh, không permission user)

| Method | Path | Ghi chú |
| :--- | :--- | :--- |
| GET | `/public/forms/{slug}` (Core route) | Trang fill WC; kèm cấp anonymous session (ADR-S08-003) |
| GET | `/api/v1/form/public/forms/{slug}` | Definition view: chỉ câu hỏi + option; 404 nếu không PUBLISHED |
| POST | `/api/v1/form/public/forms/{slug}/responses` | `{answers, responder_email?, idempotency_key, captcha_token?}` → `FORM_PUBLIC_SUBMIT_SUCCESS`; trùng key → trả response cũ (200); sai captcha → 400 `FORM_PUBLIC_CAPTCHA_INVALID`; rate limit → 429 |
| POST | `/api/v1/form/public/forms/{slug}/files` | Multipart; giới hạn theo câu hỏi; `FORM_PUBLIC_FILE_UPLOADED_SUCCESS`; INFECTED → 400 |
| GET | `/api/v1/form/public/files/{fileId}/signed-url` | Chỉ file thuộc response của chính phiên submit; HMAC TTL 300s |

## 4. Plugin `workflow` — API (`/api/v1/workflow`, auth)

| Method | Path | Permission | Ghi chú |
| :--- | :--- | :--- | :--- |
| GET/POST | `/definitions`, GET/PUT `/definitions/{id}` | `workflow:definition:manage` | PUT validate document (node graph, expression, chống vòng) |
| POST | `/definitions/{id}/publish` | `workflow:definition:manage` | `WORKFLOW_PUBLISH_SUCCESS` |
| POST | `/instances` | `workflow:definition:manage` | `{definition_key, context}` — trigger thủ công |
| GET | `/instances?status&definition&from&page&size`, GET `/instances/{id}` | `workflow:instance:read` | kèm timeline từ event log |
| GET | `/tasks/inbox?scope=MINE\|CANDIDATE\|ALL` | `workflow:task:action` (+ `workflow:instance:read` hoặc platform/wildcard `*`/`workflow:*` khi `scope=ALL`) | Task inbox — contract 0.3 chi tiết tại §4.1.2 (AC-W08); response `ListData` giữ nguyên; các tham số `overdue`/`page`/`size` của bản 0.2 chưa được triển khai, không thuộc phạm vi 0.3 |
| POST | `/tasks/{id}/claim` | `workflow:task:action` | claim từ candidate pool — chưa có endpoint riêng trong code hiện hữu; 0.3 dùng `POST /tasks/{id}/actions` với `action=CLAIM` (§4.1.1) |
| POST | `/tasks/{id}/actions` | `workflow:task:action` | §4.1.1: actor lấy từ `TenantContext.userId()`; `{action: APPROVE\|REJECT\|RETURN\|REASSIGN\|CLAIM, comment?, target_step_node_id?, target_user_id?, actor_user_id? (deprecated)}` — REJECT bắt buộc comment; engine chặn self-approval trên actor đã xác thực |
| GET | `/reports/overview?from&to`, `/reports/overdue`, `/reports/performance` | `workflow:report:read` | trạng thái instance, quá hạn, thời gian TB từng bước/theo người duyệt |
| GET/POST/PUT | `/webhook-endpoints`, `/webhook-endpoints/{id}/rotate` | `workflow:definition:manage` | secret không trả lại sau tạo (chỉ 1 lần) |

## 4.1. Chốt contract v0.3 (2026-12-28) — Actor từ danh tính đã xác thực & phạm vi inbox

Bổ sung theo `REV-S14-005` 1.0 §4.2 (`IR-07`, High), §4.3 (`IR-08`, Medium), §7.2; quyết định kiến trúc tại [ADR-S14-003](../../../sprint_14_plugin_crm/05_solutions/04_ADR-S14-003_workflow_actor_scope_contract.md) 1.0. Phần này chốt hai endpoint workflow bị finding; các contract khác của bản 0.2 giữ nguyên. Thay đổi thuần backend/UI/contract, **không** đổi schema, migration, Entity Registry hay permission catalog.

### 4.1.1. `POST /api/v1/workflow/tasks/{id}/actions`

| Hạng mục | Contract 0.3 |
| :--- | :--- |
| Method / path | `POST /api/v1/workflow/tasks/{id}/actions` (`id` là UUID task thuộc tenant hiện tại) |
| Auth / tenant | Bearer tenant token qua Core Auth + `ModuleAccessFilter` nạp `TenantContext`; tenant suy từ token, không nhận `tenant_id` client. `context.userId() == null` → **401 `UNAUTHORIZED`**; thiếu tenant context → **401 `TENANT_CONTEXT_REQUIRED`** (filter hiện hữu); public-surface token bị filter chặn (`403 PUBLIC_SURFACE_SCOPE_FORBIDDEN`). `platform=true` không miễn kiểm tra assignee/candidate/self-approval; platform request không có `userId` → **401 `UNAUTHORIZED`** |
| Permission | `@RequirePermission("workflow:task:action")` (giữ nguyên; thiếu → `403 IAM_PERMISSION_DENIED_FUNCTIONAL` với `params.permission`/`params.required_permission`; module `workflow` tắt → `403 MODULE_DISABLED_FOR_TENANT`, `params.module = "workflow"`) |
| Actor | **Nguồn tin cậy duy nhất:** `TenantContext.userId()` đã xác thực. Mọi kiểm tra assignee/candidate/self-approval/ghi event dùng actor này. `actor_user_id` trong body là **field deprecated/optional tương thích ngược**: không gửi/`null` → hợp lệ (dùng caller); có mặt và **bằng** caller → hợp lệ (không dùng làm nguồn actor); có mặt và **khác** caller → **403 `WORKFLOW_ACTOR_MISMATCH`**, không đổi task |
| Request DTO | `TaskActionRequest` (`application/json`, `@JsonProperty` snake_case): `actor_user_id` (UUID, optional/deprecated — xem cột Actor); `action` (string, bắt buộc — đúng một trong `APPROVE`, `REJECT`, `RETURN`, `REASSIGN`, `CLAIM`); `comment` (string, optional; bắt buộc không rỗng khi `REJECT`); `target_step_node_id` (string, optional; bắt buộc khi `RETURN`); `target_user_id` (UUID, optional; bắt buộc khi `REASSIGN`). Chuỗi rỗng cho field optional coi như không gửi |
| Success response | Khuôn mẫu 1 (Single): `{ "success": true, "code": "WORKFLOW_TASK_ACTION_SUCCESS", "message": "Action applied.", "params": {}, "data": <WorkflowTask> }`; `data` giữ nguyên DTO `WorkflowTask` snake_case hiện hữu (`id`, `instance_id`, `node_id`, `node_type`, `status`, `approval_mode`, `vote_ratio`, `assignees`, `candidates`, `claimed_by`, `action_votes`, `due_at`, `remind_before_hours`, `reminder_slots`, `overdue_at`, `created_at`, `completed_at`) |

**Thứ tự kiểm tra bắt buộc (dừng tại lỗi đầu tiên; mọi lỗi 4xx không mutate DB):**

1. Xác thực request như cột Auth: thiếu `context.userId()` → `401 UNAUTHORIZED` (không đọc body).
2. Đối chiếu `actor_user_id` (nếu client gửi khác null) với `context.userId()`: khác → `403 WORKFLOW_ACTOR_MISMATCH`.
3. `actor = context.userId()`; nạp task theo `(tenantId, taskId)`; không thấy → `404 TASK_NOT_FOUND` (task tenant khác cũng trả 404).
4. Task phải ở `PENDING` hoặc `IN_PROGRESS`; khác → `409 WORKFLOW_TASK_NOT_CURRENT`.
5. Actor phải thuộc `assignees ∪ candidates` của task; nếu không → `403 WORKFLOW_TASK_NOT_ASSIGNEE`.
6. Self-approval: nếu `instance.initiated_by == actor` → `403 WORKFLOW_SELF_APPROVAL_FORBIDDEN` (áp dụng cho mọi action, kể cả `REASSIGN`/`CLAIM`/`RETURN`).
7. Kiểm tra theo action (bảng dưới).
8. Thực thi trong cùng transaction với audit event; trả `200 WORKFLOW_TASK_ACTION_SUCCESS`. Nếu bất kỳ bước 1–7 lỗi: task giữ nguyên `status`, `assignees`, `candidates`, `claimed_by`, `action_votes`, `completed_at`, `overdue_at`; không ghi event, không phát outbox.

| Action | Điều kiện thêm trên actor đã xác thực | Field / validate | Hiệu ứng khi hợp lệ |
| :--- | :--- | :--- | :--- |
| `APPROVE` | Đã qua bước 5–6 | — | Ghi/ghi đè vote `APPROVE` của actor; khi `approvalComplete` theo `approval_mode` (`ANY_ONE`/`ALL_APPROVE`/`VOTE_RATIO`) đạt → task `COMPLETED` và đi tiếp graph; chưa đạt → task `IN_PROGRESS` |
| `REJECT` | Đã qua bước 5–6 | `comment` phải có ký tự không khoảng trắng; thiếu → `400 WORKFLOW_REJECT_REASON_REQUIRED` | Ghi `REJECT`, đóng task hiện tại (`COMPLETED`), các task mở khác của instance `CANCELLED`, instance `COMPLETED` outcome `REJECTED`, phát `workflow.instance.completed` |
| `RETURN` | Đã qua bước 5–6 | `target_step_node_id` bắt buộc; phải tồn tại trong document của definition đang chạy, là node người xử lý (`type` = `APPROVAL` hoặc `TASK`) và khác node hiện tại; nếu không → `400 WORKFLOW_RETURN_STEP_INVALID` | Đóng task hiện tại (`COMPLETED`), ghi event `RETURNED`, kích hoạt lại node đích theo definition |
| `REASSIGN` | Actor phải là **assignee hiện tại** (`assignees` chứa actor; chỉ là candidate không đủ) → nếu không `403 WORKFLOW_TASK_NOT_ASSIGNEE` | `target_user_id` bắt buộc non-null; thiếu → `400 REASSIGN_TARGET_REQUIRED` | Task `IN_PROGRESS`, `assignees = [target_user_id]`, ghi event `REASSIGNED` (`from` = actor xác thực, `to` = target); `candidates` giữ nguyên theo hiện trạng |
| `CLAIM` | Actor phải là **candidate** (`candidates` chứa actor) → nếu không `403 WORKFLOW_TASK_NOT_ASSIGNEE` | — | Task `IN_PROGRESS`, `claimed_by = actor`, ghi event `TASK_CLAIMED`; `assignees` giữ nguyên |
| Giá trị `action` khác/thiếu | Đã qua bước 5–6 | `action` không thuộc 5 giá trị enum → `400 TASK_ACTION_INVALID` | Không thay đổi gì |

| HTTP | `code` | `errors[0].field` / `params` | Khi nào |
| :---: | :--- | :--- | :--- |
| 401 | `UNAUTHORIZED` | — | Thiếu danh tính đã xác thực (`context.userId()` null) |
| 401 | `TENANT_CONTEXT_REQUIRED` | — | Thiếu tenant context (filter) |
| 403 | `IAM_PERMISSION_DENIED_FUNCTIONAL` | `params.permission`, `params.required_permission` | Thiếu `workflow:task:action` (filter) |
| 403 | `MODULE_DISABLED_FOR_TENANT` | `params.module = "workflow"` | Module `workflow` tắt cho tenant |
| 403 | `WORKFLOW_ACTOR_MISMATCH` | `field = "actor_user_id"` | `actor_user_id` client gửi khác `context.userId()` |
| 403 | `WORKFLOW_TASK_NOT_ASSIGNEE` | — | Actor không đủ điều kiện assignee/candidate cho action (gồm `REASSIGN` không phải assignee, `CLAIM` không phải candidate) |
| 403 | `WORKFLOW_SELF_APPROVAL_FORBIDDEN` | — | Actor là người khởi tạo instance |
| 404 | `TASK_NOT_FOUND` | — | Task không tồn tại trong tenant hiện tại |
| 409 | `WORKFLOW_TASK_NOT_CURRENT` | — | Task không ở `PENDING`/`IN_PROGRESS` |
| 400 | `TASK_ACTION_INVALID` | `field = "action"` | `action` thiếu/không thuộc enum |
| 400 | `WORKFLOW_REJECT_REASON_REQUIRED` | `field = "comment"` | `REJECT` thiếu `comment` |
| 400 | `WORKFLOW_RETURN_STEP_INVALID` | `field = "target_step_node_id"` | `RETURN` thiếu/không hợp lệ target node |
| 400 | `REASSIGN_TARGET_REQUIRED` | `field = "target_user_id"` | `REASSIGN` thiếu `target_user_id` |

- Mọi lỗi theo khuôn mẫu 4 (`success:false`, `code`, `message` tiếng Anh kỹ thuật, `params`, `errors:[{field, code, params}]`, `timestamp`); key `params` dùng enum `ResponseKey` (`SCOPE`, `REQUIRED_PERMISSION`, `PERMISSION`...), cấm string literal key payload; không chứa tiếng Việt/PII trong `errors` hay log.
- Mã cũ `TASK_ACTOR_REQUIRED` (400 khi thiếu `actor_user_id`) **không còn áp dụng**: thiếu `actor_user_id` là hợp lệ và dùng caller; không trả mã này trong contract 0.3.
- Mã mới thêm vào `WorkflowErrorCode`: `WORKFLOW_ACTOR_MISMATCH`, `WORKFLOW_SCOPE_FORBIDDEN`, `WORKFLOW_SCOPE_INVALID`. Giá trị các mã hiện hữu `TASK_ACTION_INVALID`, `REASSIGN_TARGET_REQUIRED`, `TASK_NOT_FOUND` giữ nguyên chuỗi (bổ sung hằng vào `WorkflowErrorCode`), không đổi để tương thích client/test.
- Ví dụ lỗi mismatch (khuôn mẫu 4): `{ "success": false, "code": "WORKFLOW_ACTOR_MISMATCH", "message": "Actor does not match the authenticated user.", "params": {}, "errors": [ { "field": "actor_user_id", "code": "WORKFLOW_ACTOR_MISMATCH", "params": {} } ], "timestamp": "2026-12-28T10:00:00Z" }`.

### 4.1.2. `GET /api/v1/workflow/tasks/inbox`

| Hạng mục | Contract 0.3 |
| :--- | :--- |
| Auth / tenant | Bearer tenant token → `TenantContext`; `context.userId() == null` → **401 `UNAUTHORIZED`**; thiếu tenant context → **401 `TENANT_CONTEXT_REQUIRED`**; tenant lấy từ `context.tenantId()`, không nhận từ query/header; dữ liệu tenant khác không bao giờ trả về (RLS fail-closed) |
| Permission | `@RequirePermission("workflow:task:action")` cho toàn endpoint (thiếu → `403 IAM_PERMISSION_DENIED_FUNCTIONAL`; module tắt → `403 MODULE_DISABLED_FOR_TENANT`). Riêng `scope=ALL` yêu cầu thêm một trong: `workflow:instance:read` trong `context.permissions()`, hoặc `context.permissions()` chứa `*`, hoặc chứa `workflow:*`, hoặc `context.platform() == true`; nếu không → **403 `WORKFLOW_SCOPE_FORBIDDEN`** |
| Query `scope` | Optional string. Không gửi/rỗng/khoảng trắng → mặc định **`MINE`**. Enum hợp lệ: `MINE`, `CANDIDATE`, `ALL` (chuẩn hóa `trim()` + so khớp không phân biệt hoa/thường theo `EnumParser`). Giá trị khác 3 enum → **400 `WORKFLOW_SCOPE_INVALID`** (kiểm tra trước nhánh lọc; kể cả khi caller thiếu quyền `ALL`) |
| Enum đồng bộ | Java: `WorkflowInboxScope { MINE, CANDIDATE, ALL }` trong package `api/` của module workflow ↔ TypeScript: `type WorkflowInboxScope = 'MINE' \| 'CANDIDATE' \| 'ALL'` trong `workflow.service.ts`; không dùng chuỗi tự do ngoài enum này |
| Response | Khuôn mẫu 3 (List, giữ nguyên envelope hiện hữu): `{ "success": true, "code": "WORKFLOW_INBOX_SUCCESS", "message": "Task inbox retrieved.", "params": {}, "data": { "items": [ <WorkflowTask> ] } }`; `WorkflowTask` snake_case hiện hữu; không đổi sang PagedData trong phạm vi 0.3 |

| `scope` | Quyền bổ sung | Điều kiện lọc task (status luôn ∈ `PENDING`, `IN_PROGRESS`) |
| :--- | :--- | :--- |
| `MINE` (default) | Không | `assignees` chứa caller (so UUID `context.userId()`) **hoặc** `candidates` chứa caller |
| `CANDIDATE` | Không | Chỉ task có `candidates` chứa caller; không trả task của người khác/không phải candidate của caller |
| `ALL` | `workflow:instance:read` (hoặc `platform=true` hoặc wildcard `*`/`workflow:*`); thiếu → `403 WORKFLOW_SCOPE_FORBIDDEN` | Toàn bộ task `PENDING`/`IN_PROGRESS` của tenant hiện tại (không cross-tenant) |

| HTTP | `code` | `errors[0].field` / `params` | Khi nào |
| :---: | :--- | :--- | :--- |
| 400 | `WORKFLOW_SCOPE_INVALID` | `field = "scope"`, `params.scope = <raw>` | `scope` khác 3 giá trị enum |
| 401 | `UNAUTHORIZED` | — | Thiếu danh tính đã xác thực |
| 401 | `TENANT_CONTEXT_REQUIRED` | — | Thiếu tenant context (filter) |
| 403 | `WORKFLOW_SCOPE_FORBIDDEN` | `field = "scope"`, `params.scope = "ALL"`, `params.required_permission = "workflow:instance:read"` | Gọi `scope=ALL` khi không có `workflow:instance:read`/platform/wildcard |
| 403 | `IAM_PERMISSION_DENIED_FUNCTIONAL` | `params.permission`, `params.required_permission` | Thiếu `workflow:task:action` (filter) |
| 403 | `MODULE_DISABLED_FOR_TENANT` | `params.module = "workflow"` | Module `workflow` tắt cho tenant |

- Ví dụ lỗi forbidden (khuôn mẫu 4): `{ "success": false, "code": "WORKFLOW_SCOPE_FORBIDDEN", "message": "Scope ALL requires workflow:instance:read.", "params": { "scope": "ALL", "required_permission": "workflow:instance:read" }, "errors": [ { "field": "scope", "code": "WORKFLOW_SCOPE_FORBIDDEN", "params": { "scope": "ALL", "required_permission": "workflow:instance:read" } } ], "timestamp": "2026-12-28T10:00:00Z" }`.

### 4.1.3. Contract UI & consumer (workflow web + crm web)

| Hạng mục | Contract 0.3 |
| :--- | :--- |
| Gửi action | `workflow.service.ts`: `act(taskId, action, comment, targetStepNodeId?, targetUserId?)` bỏ tham số `actorUserId` và **không gửi `actor_user_id`** trong body; `workflow-screen.component.ts` bỏ gate `actorId()`/`PLUGIN_WORKFLOW_ERROR_NO_USER`, payload chỉ còn `{ action, comment, target_step_node_id?, target_user_id? }`. CRM `crm-order-drawer.component.ts` gọi `workflowTaskAction(taskId, { action, comment })` không gửi `actor_user_id`, bỏ phụ thuộc `runtime.userId()` cho phê duyệt; `crm-api.service.ts` giữ `workflowTaskAction` với body không chứa `actor_user_id`. Server vẫn chấp nhận client cũ gửi `actor_user_id` đúng bằng caller |
| Nút phạm vi inbox | `workflow-screen-btn-3` (`Của tôi` / `PLUGIN_WORKFLOW_SCOPE_MINE`) luôn có khi tab inbox; `workflow-screen-btn-4` (`Tất cả` / `PLUGIN_WORKFLOW_SCOPE_ALL`) **chỉ render** khi caller có quyền `ALL`: permissions chứa `workflow:instance:read` hoặc `*` hoặc `workflow:*` (fail-closed: permissions rỗng/thiếu key → ẩn). Giữ nguyên stable ID và i18n key hiện hữu; không đổi cấu trúc tab/route/modal |
| State/URL | Mặc định `scope=MINE`; **giữ URL/state hiện hành của module** (không thêm query/route mới trong 0.3, không phát sinh history). Nếu state local đang `ALL` mà quyền không còn → ép `MINE` trước khi gọi API; không bao giờ gọi `GET /tasks/inbox?scope=ALL` (kể cả trong `loadReports`) khi thiếu quyền. Server trả `403 WORKFLOW_SCOPE_FORBIDDEN` → đặt lại `MINE`, tải lại inbox, hiển thị lỗi i18n |
| API service | `workflow.service.ts`: `inbox(scope: WorkflowInboxScope = 'MINE')` với `WorkflowInboxScope = 'MINE' \| 'CANDIDATE' \| 'ALL'`; UI hiện tại dùng `MINE`/`ALL` (nếu bổ sung nút `CANDIDATE` sau này phải có stable ID + i18n, không bắt buộc trong 0.3) |
| Thông báo lỗi i18n | Bắt buộc thêm key vào `plugins/workflow/web/src/i18n/{vi,en}.json` và host dictionary `src/frontend/web/public/i18n/{vi,en}.json` (đồng bộ các bản build/serve `/modules/workflow/i18n/*`, `/i18n/*`; `npm run i18n:check` EXIT 0). Giá trị: `WORKFLOW_ACTOR_MISMATCH` = "Không thể thực hiện thao tác thay cho người dùng khác." / "You cannot act on behalf of another user."; `WORKFLOW_SCOPE_FORBIDDEN` = "Bạn không có quyền xem toàn bộ công việc." / "You do not have permission to view all tasks."; `WORKFLOW_SCOPE_INVALID` = "Phạm vi hiển thị không hợp lệ." / "Invalid inbox scope." Các error code workflow hiện hữu khác nếu UI hiển thị raw key phải bổ sung/map i18n tương ứng, không hiển thị mã thô |

### 4.1.4. Kiểm chứng bắt buộc (Dev + QA)

- **Phạm vi thay đổi:** chỉ logic resource/service/UI/i18n/test của module `workflow` (và điểm gọi UI trong `crm` web); **không** thêm/sửa bảng, cột, index, migration, Entity Registry, permission mới hay module boundary; dùng permission hiện hữu `workflow:task:action`, `workflow:instance:read`. Actor không truyền qua REST nội bộ; `WorkflowCommandPort.act` in-process hiện hữu giữ nguyên chữ ký (CRM/consumer nội bộ tiếp tục truyền actor lấy từ `TenantContext` của request).
- **Backend test bắt buộc trên PostgreSQL 16 + Redis 7 thật (DB/Redis riêng, cấm H2/mock):**

| Nhóm | Ca kiểm chứng (actual) |
| :--- | :--- |
| Actor binding | Caller gửi `actor_user_id` khác caller (ví dụ `CFO` gửi user id `CRM_ADMIN`/assignee khác) → `403 WORKFLOW_ACTOR_MISMATCH`, task không đổi `status`/`assignees`/`action_votes`/event; caller gửi `actor_user_id` = chính mình hoặc không gửi → 200 khi là assignee hợp lệ; thiếu auth → 401; task tenant khác → 404 |
| Quyền action | Caller không phải assignee/candidate → `403 WORKFLOW_TASK_NOT_ASSIGNEE`; initiator tự duyệt → `403 WORKFLOW_SELF_APPROVAL_FORBIDDEN` (kể cả gửi actor che giấu); `REASSIGN` bởi candidate-only/không phải assignee → 403, thiếu `target_user_id` → `400 REASSIGN_TARGET_REQUIRED`, assignee hợp lệ + target → 200 và `assignees=[target]`; `CLAIM` bởi non-candidate → 403, candidate → 200 (`claimed_by=actor`, `IN_PROGRESS`); `RETURN` target thiếu/lạ/không phải node `APPROVAL`/`TASK`/trùng node hiện tại → `400 WORKFLOW_RETURN_STEP_INVALID`, target hợp lệ → 200; `REJECT` thiếu comment → `400 WORKFLOW_REJECT_REASON_REQUIRED`; action lạ → `400 TASK_ACTION_INVALID`; task đã đóng → `409 WORKFLOW_TASK_NOT_CURRENT` |
| Scope inbox | `scope` mặc định/`MINE`/`CANDIDATE`/`ALL` (không phân biệt hoa thường) + giá trị lạ → `400 WORKFLOW_SCOPE_INVALID`; `CFO`/`CRM_ADMIN` (chỉ `workflow:task:action`) gọi `scope=ALL` → `403 WORKFLOW_SCOPE_FORBIDDEN`; admin/role có `workflow:instance:read` gọi `scope=ALL` → 200 toàn task tenant (không task tenant khác); `scope=CANDIDATE` chỉ trả task có candidate là caller (task assignee-only không xuất hiện); `scope=MINE` là assignee hoặc candidate chứa caller |
| Phủ vai trò | 5 vai trò CRM (`SALES_MANAGER`, `BRANCH_MANAGER`, `AR_ACCOUNTANT`, `CFO`, `CRM_ADMIN`) + `admin`/`admin2`; giữ regression `CrmQaRetestRound3IntegrationTest`, `CrmWorkflowRoleUsersIntegrationTest`, `WorkflowCrmContractsIntegrationTest` |

- **UI/build:** `ng build workflow-plugin`, `ng build crm-plugin`, `ng build web` (nếu chạm shared) PASS; `npm run i18n:check` EXIT 0; `npm run audit:shared-ids` PASS. Role holder (`CFO`/`CRM_ADMIN`) không thấy `#workflow-screen-btn-4` và không phát request `scope=ALL`; admin thấy nút và `scope=ALL` trả 200; mobile `390×844` không lệch layout, không `console.error`; CRM order drawer gửi payload action không có `actor_user_id`, duyệt/từ chối thành công.
- **QA/closure:** cập nhật cùng `TR-S14-001` (tăng version > 1.6, giữ lịch sử 1.0–1.6, evidence mới unique); cập nhật item liên quan theo nguồn; independent reviewer xác nhận lại. Tài liệu này chỉ chốt contract, không tạo approval mới và không thay Owner acceptance/PM Gate DoD.
- **Truy vết:** `IR-07` → `BUG-833` → §4.1.1 → test actor/quyền action; `IR-08` → `BUG-834` → §4.1.2 → test scope/permission + UI; AC liên quan `AC-01` (0 rò rỉ chéo tenant/scope), `AC-21` (DOA/SoD), các AC duyệt `AC-08`, `AC-10`, `AC-12`, `AC-14`, `AC-26`.

## 5. Plugin `workflow` — Webhook inbound (public, không bearer)

`POST /api/v1/plugins/runtime/workflow/webhook/{path_token}` — Core exempt bearer theo pattern signed passthrough; xác thực bằng `X-Webhook-Secret`; payload → mở instance theo cấu hình endpoint (bind definition); log mọi call vào `plg_workflow_events`; 429 khi rate limit.

## 6. Core — internal & public mới

| Method | Path | Auth | Ghi chú |
| :--- | :--- | :--- | :--- |
| POST | `/api/v1/internal/plugin-events` | Service token | Publish event (ADR-S08-002 §2.1): `{event_type, entity, aggregate_id, payload, idempotency_key}` |
| POST | `/api/v1/internal/entity-write/{pluginId}` | Service token | Proxy ghi entity đích sau khi tra `sys_entity_registry` |
| GET | `/api/v1/internal/tenants?plugin={key}` | Service token | Danh sách tenant ACTIVE có plugin — phục vụ scheduler |
| POST | `/api/v1/internal/workflow/instances` / `/tasks/{id}/actions` / GET `/instances/{id}` | Service token | Cho plugin gọi (employee — ADR-S08-004 §2.2) |
| POST | `/api/v1/plugins/public-session/{pluginKey}` | Không auth (rate-limited) | Token ẩn danh TTL 15 phút; chỉ plugin `public_access: true` |
| GET | `/public/forms/{slug}` | Không auth | Trang fill |

Plugin nhận event: `POST /api/v1/internal/events` (SDK convention) — payload `{event, source_plugin, tenant_id, aggregate_id, payload, event_delivery_id}`; plugin phải idempotent theo `event_delivery_id`.

## 7. Error codes chính (ví dụ — đầy đủ khi implement)

`FORM_DEFINITION_INVALID`, `FORM_SLUG_EXISTS`, `FORM_NOT_PUBLISHED`, `FORM_REF_IMMUTABLE`, `FORM_REF_TYPE_IMMUTABLE` (đổi type của ref đã publish — phải dùng ref mới), `FORM_RESPONSE_CLOSED`, `FORM_PUBLIC_CAPTCHA_INVALID`, `FORM_FILE_TOO_LARGE`, `FORM_MAPPING_TARGET_INVALID`, `FORM_DRAFT_VERSION_PINNED`; `WORKFLOW_DEFINITION_INVALID_CYCLE`, `WORKFLOW_NOT_PUBLISHED`, `WORKFLOW_TASK_NOT_CURRENT`, `WORKFLOW_TASK_NOT_ASSIGNEE`, `WORKFLOW_SELF_APPROVAL_FORBIDDEN`, `WORKFLOW_REJECT_REASON_REQUIRED`, `WORKFLOW_RETURN_STEP_INVALID`, `WORKFLOW_WEBHOOK_SECRET_INVALID`, `WORKFLOW_ACTOR_MISMATCH`, `WORKFLOW_SCOPE_FORBIDDEN`, `WORKFLOW_SCOPE_INVALID` (chi tiết 0.3 tại §4.1); các mã hành động hiện hữu giữ nguyên chuỗi `TASK_ACTION_INVALID`, `REASSIGN_TARGET_REQUIRED`, `TASK_NOT_FOUND`.

## 8. Kiểm chứng

Contract test per endpoint (4 mẫu response + code + permission + tenant); idempotency (submit trùng, webhook trùng); 429 rate limit; anonymous token hết hạn → 401.

## 9. Lịch sử phiên bản

| Phiên bản | Ngày | Người thực hiện | Nội dung |
| :--- | :--- | :--- | :--- |
| 0.2 | 2026-11-02 | Solution Architect | Response detail kèm snapshot; CSV/summary đa version; thêm `FORM_REF_TYPE_IMMUTABLE` |
| 0.3 | 2026-12-28 | `sdlc-architect` | Chốt contract sau `REV-S14-005` 1.0 `IR-07`/`IR-08` + [ADR-S14-003](../../../sprint_14_plugin_crm/05_solutions/04_ADR-S14-003_workflow_actor_scope_contract.md): actor `POST /tasks/{id}/actions` luôn từ `TenantContext.userId()`, `actor_user_id` deprecated/optional (khác caller → 403 `WORKFLOW_ACTOR_MISMATCH`); bảng điều kiện `APPROVE`/`REJECT`/`RETURN`/`REASSIGN`/`CLAIM`; `GET /tasks/inbox?scope=MINE\|CANDIDATE\|ALL` enum + `ALL` cần `workflow:instance:read`/platform/wildcard (thiếu → 403 `WORKFLOW_SCOPE_FORBIDDEN`, scope lạ → 400 `WORKFLOW_SCOPE_INVALID`); contract UI ẩn nút "Tất cả", bỏ `actor_user_id` khỏi payload, i18n key mới; không đổi schema/DB/permission; giữ lịch sử 0.2 |
