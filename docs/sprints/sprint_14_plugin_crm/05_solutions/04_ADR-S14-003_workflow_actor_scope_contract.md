# ADR-S14-003 — Chốt Contract Actor & Phạm Vi Inbox Cho Workflow Task (`IR-07`/`IR-08`)

| Thuộc tính | Giá trị |
| :--- | :--- |
| ID / loại / sprint | ADR-S14-003 / Architecture Decision Record / Sprint 14 (`sprint_14_plugin_crm`) — chốt contract xử lý `IR-07` (High) và `IR-08` (Medium) của `REV-S14-005` 1.0 |
| Trạng thái / phiên bản / ngày | Draft — Design proposal (chốt contract kỹ thuật, không tạo approval mới) / 1.0 / 2026-12-28 |
| Owner / reviewer | `sdlc-architect` / PM Gate DoD + independent reviewer xác nhận sau fix/QA (chưa review lại; không phải Owner acceptance, không thay Gate/TR) |
| Đầu vào | [REV-S14-005](../09_review/05_REV-S14-005_independent_review_rereview.md) 1.0 §4.2 (`IR-07`), §4.3 (`IR-08`), §7.2; [BUG-833](../07_items/BUG-833_workflow_task_action_actor_user_id_spoofing.md); [BUG-834](../07_items/BUG-834_workflow_inbox_scope_all_role_holder.md); [TASK-820](../07_items/TASK-820_workflow_actor_binding_inbox_scope_fix.md); [CONF-S14-001](../04_confirmation/01_CONF-S14-001_sprint_14_scope_and_ac.md) 3.0 (`AC-01`, `AC-21`, các AC duyệt workflow); mã nguồn `plugins/workflow/.../resource/WorkflowResource.java`, `service/WorkflowEngineService.java`, `repository/WorkflowQueries.java`, `model/WorkflowTask.java`, `api/WorkflowErrorCode.java`, `plugins/workflow/web/src/app/workflow-screen.component.{ts,html}`, `plugins/workflow/web/src/app/workflow.service.ts`, `plugins/crm/web/src/app/components/crm-order-drawer.component.ts`, `plugins/crm/web/src/app/core/crm-api.service.ts`; `plugins/sdk/.../runtime/{TenantContext,PermissionEnforcementFilter}.java`, `src/backend/.../core/module/ModuleAccessFilter.java` |
| Đọc trước / đọc tiếp | Đọc trước: [ADR-S14-002](./03_ADR-S14-002_crm_inprocess_integration_contracts.md). Đọc tiếp: [DES-API-S08-001](../../sprint_08_plugin_form_workflow/06_designs/api/01_DES-API-S08-001_form_workflow_api.md) §4.1 (bản 0.3), [TR-S14-001](../08_testing/01_TR-S14-001_crm_module_acceptance.md) 1.6 (lịch sử QA trước fix), [DES-ARCH-S14-001](../06_designs/architecture/01_DES-ARCH-S14-001_crm_module_architecture.md) |

**Lịch sử phiên bản**

| Phiên bản | Ngày | Người thực hiện | Nội dung |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-28 | `sdlc-architect` | Chốt actor từ `TenantContext.userId()` cho `POST /api/v1/workflow/tasks/{id}/actions`; `actor_user_id` deprecated/optional tương thích ngược (khác caller → 403 `WORKFLOW_ACTOR_MISMATCH`); điều kiện `APPROVE`/`REJECT`/`RETURN`/`REASSIGN`/`CLAIM`; enum `scope=MINE\|CANDIDATE\|ALL` cho `GET /api/v1/workflow/tasks/inbox`, `ALL` yêu cầu `workflow:instance:read`/platform/wildcard (thiếu → 403 `WORKFLOW_SCOPE_FORBIDDEN`, scope lạ → 400 `WORKFLOW_SCOPE_INVALID`); contract UI ẩn nút "Tất cả" và bỏ `actor_user_id` khỏi payload; cập nhật `DES-API-S08-001` lên 0.3 |

---

## 1. Bối Cảnh Và Vấn Đề

`REV-S14-005` 1.0 (independent review trên baseline `78c9d450`) phát hiện hai lỗi trên đường phê duyệt workflow vừa được mở quyền `workflow:task:action` cho 5 vai trò CRM sau `TASK-818`:

1. **`IR-07` (High) — giả danh actor:** `WorkflowResource.act` nhận `TaskActionRequest.actor_user_id` (`WorkflowResource.java:124-128, 157-164`) và truyền thẳng `request.actorUserId()` vào `WorkflowEngineService.act` (`WorkflowEngineService.java:144-168`). Engine kiểm tra assignee/candidate và self-approval trên chính giá trị client gửi, không đối chiếu `TenantContext.userId()` đã xác thực bởi JWT/`ModuleAccessFilter`. Bất kỳ user nào giữ `workflow:task:action` có thể gửi `actor_user_id` của assignee khác để `APPROVE`/`REJECT`/`RETURN`/`REASSIGN` task của người khác, vượt phân công DOA và kiểm soát self-approval (`WORKFLOW_SELF_APPROVAL_FORBIDDEN`). Contract Sprint 08 bản 0.2 chỉ mô tả body `{action, comment?, target_step_node_id?, target_user_id?}`, không có `actor_user_id`.
2. **`IR-08` (Medium) — lộ toàn bộ task theo scope:** `GET /tasks/inbox` (`WorkflowResource.java:131-152`) chỉ kiểm `workflow:task:action`; mọi `scope` khác `MINE` (kể cả `ALL`, `CANDIDATE`, giá trị rác) trả toàn bộ task `PENDING`/`IN_PROGRESS` của tenant vì `WorkflowQueries.taskInbox` không lọc assignee/candidate. Role chỉ có `workflow:task:action` (không có `workflow:instance:read`) vẫn gọi `scope=ALL` để xem task kèm `assignees`/`candidates` của mọi người — tiền đề trực tiếp cho `IR-07`. UI workflow vẫn render nút "Tất cả" cho các role này (`workflow-screen-btn-4`, ảnh evidence r5-01/r5-06/r5-09).

Nguyên tắc nền tảng bị vi phạm: danh tính và tenant phải lấy từ ngữ cảnh đã xác thực (`TenantContext`), không tin actor/tenant do client gửi; phân tách quyền `workflow:task:action` (xử lý task của mình) với `workflow:instance:read` (xem toàn bộ instance/task); mọi lỗi theo khuôn mẫu 4 và mã `UPPER_SNAKE_CASE`.

## 2. Quyết Định

### D-01 — Actor duy nhất lấy từ `TenantContext.userId()`

- Trong `WorkflowResource.act`, actor được xác định **trước khi đọc/nghiệm thu payload**:
  - `context.userId() == null` → `401 UNAUTHORIZED` (thiếu tenant context → `401 TENANT_CONTEXT_REQUIRED` theo filter hiện hữu).
  - `actor = context.userId()`; `platform=true` không được miễn kiểm tra assignee/candidate/self-approval; platform request không có `userId` vẫn `401 UNAUTHORIZED`.
- `actor_user_id` trong `TaskActionRequest` chuyển thành **field optional/deprecated** để tương thích ngược:
  - Không gửi/`null` → hợp lệ, dùng caller.
  - Gửi và bằng `context.userId()` → hợp lệ, bỏ qua (không dùng làm nguồn actor).
  - Gửi và khác `context.userId()` → **`403 WORKFLOW_ACTOR_MISMATCH`** (`errors[0].field = "actor_user_id"`, `code = "WORKFLOW_ACTOR_MISMATCH"`), không đổi task và không ghi event.
- Mọi kiểm tra assignee/candidate/self-approval, event `actor_user_id`, `claimed_by`, `assignees` đều dùng actor đã xác thực. Chọn `403` thay vì `400` vì đây là vi phạm ranh giới danh tính/phân quyền (cùng nhóm với `WORKFLOW_TASK_NOT_ASSIGNEE`), không phải lỗi cú pháp DTO; tránh lộ chi tiết kiểm tra sau khi xác thực.

### D-02 — Điều kiện từng action trên actor đã xác thực

- Thứ tự kiểm tra (dừng tại lỗi đầu tiên, mọi lỗi 4xx không mutate DB/event/outbox): auth → actor mismatch → nạp task theo tenant (`404 TASK_NOT_FOUND`) → trạng thái task (`409 WORKFLOW_TASK_NOT_CURRENT` nếu không `PENDING`/`IN_PROGRESS`) → actor thuộc `assignees ∪ candidates` (`403 WORKFLOW_TASK_NOT_ASSIGNEE`) → self-approval `instance.initiated_by == actor` (`403 WORKFLOW_SELF_APPROVAL_FORBIDDEN`, áp dụng mọi action) → kiểm tra theo action → thực thi.
- Quy tắc từng action:
  - `APPROVE`: actor ∈ `assignees ∪ candidates`; ghi vote, hoàn tất task khi đạt `approval_mode`.
  - `REJECT`: actor ∈ `assignees ∪ candidates`; `comment` bắt buộc không rỗng (`400 WORKFLOW_REJECT_REASON_REQUIRED`); đóng task hiện tại, hủy task mở khác, instance `REJECTED`.
  - `RETURN`: actor ∈ `assignees ∪ candidates`; `target_step_node_id` bắt buộc, tồn tại trong definition đang chạy, là node `APPROVAL`/`TASK` và khác node hiện tại (`400 WORKFLOW_RETURN_STEP_INVALID`); đóng task, kích hoạt lại node đích.
  - `REASSIGN`: actor phải là **assignee hiện tại** (`assignees` chứa actor; chỉ candidate không đủ) → nếu không `403 WORKFLOW_TASK_NOT_ASSIGNEE`; `target_user_id` bắt buộc (`400 REASSIGN_TARGET_REQUIRED`); task `IN_PROGRESS`, `assignees = [target_user_id]`, `candidates` giữ nguyên theo hiện trạng.
  - `CLAIM`: actor phải là **candidate** (`candidates` chứa actor) → nếu không `403 WORKFLOW_TASK_NOT_ASSIGNEE`; task `IN_PROGRESS`, `claimed_by = actor`.
  - Action khác/thiếu → `400 TASK_ACTION_INVALID`.
- Giữ nguyên giá trị mã hiện hữu `TASK_ACTION_INVALID`, `REASSIGN_TARGET_REQUIRED`, `TASK_NOT_FOUND` để không phá client/test; bổ sung hằng vào `WorkflowErrorCode` cùng 3 mã mới `WORKFLOW_ACTOR_MISMATCH`, `WORKFLOW_SCOPE_FORBIDDEN`, `WORKFLOW_SCOPE_INVALID` (không dùng string literal trong resource/engine).

### D-03 — Enum `scope` và phân quyền inbox

- `GET /api/v1/workflow/tasks/inbox?scope=...` giữ `@RequirePermission("workflow:task:action")`; enum `WorkflowInboxScope { MINE, CANDIDATE, ALL }` (Java `api/`) đồng bộ 1-1 với TypeScript `WorkflowInboxScope = 'MINE' | 'CANDIDATE' | 'ALL'`.
- `scope` rỗng/không gửi → `MINE`; chuẩn hóa `trim()` + không phân biệt hoa/thường theo `EnumParser`; giá trị khác 3 enum → **`400 WORKFLOW_SCOPE_INVALID`** (kiểm tra trước nhánh lọc, kể cả khi caller thiếu quyền `ALL`).
- Lọc task status ∈ `PENDING`/`IN_PROGRESS`, tenant từ `TenantContext.tenantId()`:
  - `MINE`: `assignees` chứa caller hoặc `candidates` chứa caller.
  - `CANDIDATE`: chỉ `candidates` chứa caller (không trả toàn bộ task của người khác).
  - `ALL`: chỉ khi caller có `workflow:instance:read` trong `context.permissions()`, hoặc permissions chứa `*`/`workflow:*`, hoặc `context.platform() == true`; nếu không → **`403 WORKFLOW_SCOPE_FORBIDDEN`** (`params.scope = "ALL"`, `params.required_permission = "workflow:instance:read"`, `errors[0].field = "scope"`). Khi hợp lệ trả toàn bộ task của tenant hiện tại (không cross-tenant).
- Response giữ khuôn mẫu 3 `ListData` với `code = WORKFLOW_INBOX_SUCCESS`; không đổi envelope/phân trang trong phạm vi này. Admin hệ thống (`TENANT_ADMIN`/`TENANT_OWNER`) có `workflow:instance:read` do seeder cấp toàn bộ permission module; kiểm tra wildcard/platform vẫn giữ để tương thích permission mở rộng.

### D-04 — Hành vi UI & tương thích consumer

- Workflow web:
  - `workflow-screen-btn-4` ("Tất cả") **chỉ render** khi permissions chứa `workflow:instance:read`, `*` hoặc `workflow:*` (fail-closed: permissions rỗng/thiếu key → ẩn); `workflow-screen-btn-3` ("Của tôi") giữ nguyên stable ID; mặc định `scope=MINE`.
  - Không phát request `scope=ALL` (kể cả `loadReports`) khi thiếu quyền; nếu state local đang `ALL` mà mất quyền hoặc server trả `403 WORKFLOW_SCOPE_FORBIDDEN` → ép `MINE`, tải lại inbox, hiển thị lỗi i18n.
  - Giữ URL/state hiện hành của module (không thêm query/route/history mới trong 0.3); không thêm modal.
  - `WorkflowService.act` bỏ tham số `actorUserId`, payload không gửi `actor_user_id`; `WorkflowScreenComponent.act` bỏ gate `actorId()`/`PLUGIN_WORKFLOW_ERROR_NO_USER`.
- CRM web: `CrmOrderDrawerComponent` gọi `workflowTaskAction(taskId, { action, comment })` không gửi `actor_user_id`, bỏ phụ thuộc `runtime.userId()` cho phê duyệt; `crm-api.service.ts` giữ endpoint/body không chứa `actor_user_id`. Server vẫn nhận client cũ gửi `actor_user_id` đúng bằng caller (zero-downtime deploy do served==image/rollout).
- i18n: thêm `WORKFLOW_ACTOR_MISMATCH`, `WORKFLOW_SCOPE_FORBIDDEN`, `WORKFLOW_SCOPE_INVALID` vào `plugins/workflow/web/src/i18n/{vi,en}.json` và host `src/frontend/web/public/i18n/{vi,en}.json` (và bản build/serve `/modules/workflow/i18n/*`, `/i18n/*`); `npm run i18n:check` EXIT 0; không hiển thị mã thô.

### D-05 — Phạm vi thay đổi & không phá contract khác

- Không đổi DB/schema/migration/Entity Registry/permission catalog/module boundary; không thêm REST nội bộ; `WorkflowCommandPort.act` in-process giữ nguyên chữ ký (caller nội bộ như CRM tiếp tục truyền actor lấy từ `TenantContext` của request).
- Contract chi tiết (request DTO, bảng action, bảng lỗi, ví dụ JSON, bảng kiểm chứng) ghi tại [DES-API-S08-001](../../sprint_08_plugin_form_workflow/06_designs/api/01_DES-API-S08-001_form_workflow_api.md) bản 0.3 §4.1; giữ lịch sử 0.2.
- Không tạo approval mới; trạng thái Owner acceptance/PM Gate/TR do PM/QA/Owner quyết định.

## 3. Phương Án Đã Cân Nhắc

| Phương án | Ưu / nhược | Kết luận |
| :--- | :--- | :--- |
| A. Từ chối mọi request có `actor_user_id` (400) | Đơn giản nhưng phá client/UI/CRM hiện hữu đang gửi field; cần deploy đồng thời | Loại — dùng deprecated/optional, mismatch 403, bằng caller chấp nhận |
| B. Bỏ hẳn field khỏi DTO (bỏ qua im lặng) | Không báo lỗi khi client cố giả danh; che dấu ý định tấn công | Loại — mismatch phải trả `403 WORKFLOW_ACTOR_MISMATCH` |
| C. Actor từ header/query `user_id` hoặc body (hiện trạng) | Không an toàn, vi phạm nguyên tắc danh tính | Loại |
| D. Scope `ALL` bị cấm hoàn toàn kể cả admin | Admin cần xem toàn bộ task để vận hành; UI reports dùng inbox ALL | Loại |
| E. Scope `ALL` theo permission `workflow:instance:read`/platform/wildcard + enum rõ ràng + UI ẩn nút (chọn) | Tách đúng quyền task action vs instance read, tương thích admin, không đổi envelope | **Chọn** |
| F. Thêm endpoint riêng `/tasks/inbox/all` | Thêm bề mặt API, trùng lặp phân quyền/UI | Loại — giữ 1 endpoint với enum và kiểm tra quyền |

## 4. Hệ Quả, Rủi Ro Và Giới Hạn

- **Tương thích:** client cũ gửi `actor_user_id` đúng caller hoặc không gửi vẫn chạy; client gửi actor khác nhận 403 rõ ràng. UI workflow/CRM cần bản build mới để ngừng gửi field nhưng không cần đồng bộ deploy tuyệt đối.
- **Không gian tấn công còn lại (chấp nhận trong 0.3):**
  - `REASSIGN` chưa kiểm tra `target_user_id` có thuộc tenant/tồn tại active qua danh mục IAM vì chưa có port SDK phù hợp trong phạm vi này; actor phải là assignee hiện tại nên không làm tăng quyền, nhưng task có thể trỏ tới UUID không hợp lệ. Đề xuất mở port kiểm tra user thuộc tenant (additive) nếu PM muốn siết ở sprint sau; không chặn `IR-07`.
  - `candidates` giữ nguyên sau `REASSIGN` theo hiện trạng; lựa chọn này không thay đổi semantics candidate pool hiện hữu; nếu muốn reset `candidates=[target]` cần đánh giá lại `approvalComplete` và workflow nhiều approver.
  - UI `loadReports` hiện gọi `inbox('ALL')` khi có `workflow:instance:read`; contract yêu cầu guard bằng cùng predicate `canViewAllInbox()` để không gọi khi thiếu quyền.
- **Rủi ro vận hành:** nếu permissions cache của user thiếu `workflow:instance:read` (stale cache), admin có thể bị 403 `WORKFLOW_SCOPE_FORBIDDEN` cho tới khi cache `sec:ctx:*` refresh; đây là fail-closed có chủ đích, UI hiển thị i18n và fallback `MINE`.
- **Không đổi:** DB/RLS/Entity Registry/permission catalog/audit append-only; không tạo `approval` mới; `DES-API-S08-001` giữ trạng thái Draft 0.3 (chờ Dev/QA/independent reviewer).

## 5. Kiểm Chứng & Truy Vết

- **Trace:** `REV-S14-005` §4.2 `IR-07` → `BUG-833` → `DES-API-S08-001` §4.1.1 → integration test actor/quyền action; `REV-S14-005` §4.3 `IR-08` → `BUG-834` → `DES-API-S08-001` §4.1.2 → integration test scope/permission + UI test; `AC-01`, `AC-21`, `AC-08`, `AC-10`, `AC-12`, `AC-14`, `AC-26`; `TASK-820`.
- **Bắt buộc trước QA retest:** integration test trên PostgreSQL 16 + Redis 7 thật (DB/Redis riêng, không H2/mock) phủ: mismatch actor → 403 `WORKFLOW_ACTOR_MISMATCH` + task không đổi; caller không phải assignee → 403; `REASSIGN`/`CLAIM`/`RETURN` theo điều kiện mới; 5 vai trò CRM + `admin`/`admin2`; inbox `scope=ALL` bởi role chỉ có `workflow:task:action` → 403; `CANDIDATE` lọc đúng caller; scope lạ → 400; admin có `workflow:instance:read` `ALL` → 200; giữ regression CRM/workflow hiện hữu. UI build + Dual-Mode (`390×844`) + 0 `console.error`; role holder không thấy nút "Tất cả" và không phát request `scope=ALL`; CRM order drawer phê duyệt không gửi `actor_user_id`.
- **QA/closure:** QA cập nhật cùng `TR-S14-001` (version > 1.6, giữ lịch sử 1.0–1.6, evidence mới unique); Dev cập nhật `BUG-833`/`BUG-834`/`TASK-820` theo nguồn; independent reviewer xác nhận lại sau QA. ADR này không thay thế Owner acceptance/PM Gate DoD.

## 6. Liên Kết

- [REV-S14-005 — Independent Review Re-review](../09_review/05_REV-S14-005_independent_review_rereview.md) 1.0
- [BUG-833 — Workflow task action tin `actor_user_id` client](../07_items/BUG-833_workflow_task_action_actor_user_id_spoofing.md)
- [BUG-834 — Workflow inbox `scope=ALL` trả toàn bộ task](../07_items/BUG-834_workflow_inbox_scope_all_role_holder.md)
- [TASK-820 — Sửa `IR-07` + `IR-08`](../07_items/TASK-820_workflow_actor_binding_inbox_scope_fix.md)
- [DES-API-S08-001 — API Contract Form/Workflow](../../sprint_08_plugin_form_workflow/06_designs/api/01_DES-API-S08-001_form_workflow_api.md) 0.3 §4.1
- [ADR-S14-002 — Hợp đồng tích hợp in-process](./03_ADR-S14-002_crm_inprocess_integration_contracts.md)
- [CONF-S14-001 — Scope & AC Sprint 14](../04_confirmation/01_CONF-S14-001_sprint_14_scope_and_ac.md)
- [TR-S14-001 — QA canonical](../08_testing/01_TR-S14-001_crm_module_acceptance.md)
