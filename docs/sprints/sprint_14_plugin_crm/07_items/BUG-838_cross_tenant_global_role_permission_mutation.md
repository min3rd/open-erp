# [BUG-838] Tenant admin sửa được permission global system role (`AR_ACCOUNTANT`) ảnh hưởng tenant khác — cross-tenant permission mutation (`IR-08` retest r6)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `BUG-838` / Bug bảo mật đa tenant — IAM global role mutation (phát hiện QA retest vòng 6 `IR-08`/`REV-S14-005` follow-up) / Sprint 14 — `sprint_14_plugin_crm` |
| GitHub Issue | #203 (https://github.com/min3rd/open-erp/issues/203) |
| Severity / trạng thái | **High** / **Fixed — chờ QA retest** (Dev fix + test + khôi phục dữ liệu live 2026-12-28, baseline `aaeca824` + working tree chưa commit; trước đó QA retest vòng 6 phát hiện và chặn QA sign-off/closure Sprint 14) (owner fix `sdlc-developer`; QA retest `sdlc-qa` + `sdlc-pm` Gate DoD; QA không tự sửa code hoặc dữ liệu global role) |
| Reporter / owner-agent / reviewer | `sdlc-qa` (retest vòng 6) / `sdlc-developer` (fix code) + `sdlc-architect` (thiết kế tenant override/platform-only) / `sdlc-qa` retest + `sdlc-pm` Gate DoD |
| Ngày / baseline / môi trường | 2026-12-28 / baseline HEAD `aaeca82475bee8c435f787d2b87918aeaee9ceef` (branch `docs/sprint-14-tr-1-6-closure`); stack QA local 4 container rebuild từ HEAD (`openerp-backend` image `32e393e3c814`, `openerp-web` image `e478fb3fdb43`), PostgreSQL 16 `openerp-postgres-primary` + Redis 7.2 `openerp-redis` thật (volume giữ nguyên); tenant QA `qa-s14-crm` |
| Input / dependency / write scope | `TR-S14-001` 1.7 (retest vòng 6), `BUG-834`/`TASK-820` `IR-08`, `REV-S14-005` 1.0 (`IR-07`/`IR-08`), `DES-API-S08-001` 0.3 §4.1, `ADR-S14-003` 1.0; write scope khi fix: `src/backend/src/main/java/com/vn9melody/openerp/modules/iam/resource/RoleResource.java`, `service/IamRoleService.java`, repository/cache invalidation liên quan, integration test IAM multi-tenant; dữ liệu live `role_permissions` role global `AR_ACCOUNTANT` cần khôi phục seed + invalidate cache (do Dev/PM thực hiện theo quy trình, không phải QA) |

## 1. Hiện tượng và hệ quả

Trong lượt QA retest vòng 6 trên baseline `aaeca824`, kiểm tra permission matrix của 11 user tenant `qa-s14-crm` phát hiện role global `AR_ACCOUNTANT` (`roles.tenant_id IS NULL`, `is_system=true`, id `08f893a2-40cd-44e7-af13-8f4f1349c0e0`) trên DB live `openerp` có **30 permission** (26 `crm:*` + 4 `workflow:*`: `workflow:task:action`, `workflow:definition:manage`, `workflow:instance:read`, `workflow:report:read`), lệch seed (27 permission, chỉ `workflow:task:action`; đối chiếu DB test sạch `openerp_test_s14_qa6_crm` seed từ HEAD = 27).

Truy vết audit log `platform_audit_logs` cho thấy lúc **2026-12-28 03:50:59.472135+00** tài khoản `qa-admin@example.com` (user id `46bc051d-e84f-48eb-892f-0db325f4de4c`, `TENANT_ADMIN`) thuộc tenant `qa-s22-demo` (`28482da4-16b0-4c2f-8f3f-f0f2cc9a8c78`) gọi cập nhật permission role `IAM_ROLE` `08f893a2…` (global `AR_ACCOUNTANT`) — action `IAM_ROLE_PERMISSION_UPDATE`, result `SUCCESS`, audit id `0784c36c-7af6-45c6-bb72-82542ba15f3f`; `details.permission_ids` gồm 26 `crm:*` + 4 `workflow:*` nêu trên; `role_permissions.granted_at` của 4 quyền workflow = `2026-12-28 03:50:59`.

Hệ quả quan sát trực tiếp trên tenant `qa-s14-crm` (user `qa-s14-ar@example.com` giữ role global `AR_ACCOUNTANT`):
- `GET /api/v1/auth/me`: 30 permission (26 `crm:*` + 4 `workflow:*`) thay vì 27.
- `GET /api/v1/workflow/tasks/inbox?scope=ALL` → **HTTP 200** `WORKFLOW_INBOX_SUCCESS`, 31 item = 31 task `PENDING`/`IN_PROGRESS` của toàn tenant (đáng lẽ 403 `WORKFLOW_SCOPE_FORBIDDEN` với role chỉ có `workflow:task:action`).
- `GET /api/v1/workflow/instances` → **HTTP 200** `WORKFLOW_INSTANCE_LIST_SUCCESS` 100 item; `GET /api/v1/workflow/definitions` → **HTTP 200** `WORKFLOW_DEFINITION_LIST_SUCCESS` 9 item (đáng lẽ 403 `IAM_PERMISSION_DENIED_FUNCTIONAL`).
- Hai check API r6 Fail (`perm.roles.workflow-instance-read-matrix`, `ir08.inbox.all-forbidden.ar`); probe riêng xác nhận live 30/27 và 3 endpoint admin trên 200.

Nguyên nhân gốc (đọc code baseline `aaeca824`):
- `RoleResource.updateRolePermissions` (`PUT /api/v1/iam/roles/{id}/permissions`, gate `core:role:manage`) lấy `principal.tenantId()` và gọi `roleService.updateRolePermissions(tenantId, id, ...)`.
- `IamRoleService.updateRolePermissions` dùng `requireRole(tenantId, roleId)` với truy vấn `(tenantId = ?1 or tenantId is null) and id = ?2` → chấp nhận **global system role** (`tenantId NULL`) cho tenant admin, sau đó `rolePermissionRepository.deleteByRole(roleId)` + insert lại toàn bộ permission của role global → ảnh hưởng **mọi tenant** dùng role đó.
- `permissionInvalidationService.publish(new RolePermissionChangedEvent(tenantId, roleId, affected, ...))` chỉ publish invalidation cho tenant của caller (`listUserIdsByRole(tenantId, roleId)`), không cho các tenant khác đang dùng global role → cache quyền các tenant khác có thể còn cũ.
- Đối chiếu: `updateRole`/`deleteRole` dùng `requireTenantRole` (chặn global role), nhưng `updateRolePermissions` (và cần rà soát `assignUsersToRole`/`roleUsers`...) không có guard tương đương.

Đây là lỗi cách ly đa tenant/leo thang đặc quyền: tenant admin A có thể sửa quyền của role hệ thống dùng chung, làm thay đổi quyền của người dùng ở tenant B (đã xảy ra thật giữa `qa-s22-demo` và `qa-s14-crm`), kể cả thêm quyền admin workflow (`instance:read`/`definition:manage`/`report:read`). Không ảnh hưởng dữ liệu CRM bị ghi/xóa trong lượt QA này, nhưng vi phạm tenant isolation và làm fail điều kiện IR-08 trên stack thật.

## 2. Tái hiện

1. Trên tenant `qa-s14-crm`, login `qa-s14-ar@example.com` (role `AR_ACCOUNTANT`) và gọi `GET /api/v1/auth/me` → 30 permission, có 4 `workflow:*`.
2. Gọi `GET /api/v1/workflow/tasks/inbox?scope=ALL` → 200 `WORKFLOW_INBOX_SUCCESS` 31 item (SQL `plg_workflow_tasks` PENDING/IN_PROGRESS tenant = 31).
3. Gọi `GET /api/v1/workflow/instances` → 200 100 item; `GET /api/v1/workflow/definitions` → 200 9 item.
4. Đối chiếu DB live: `roles` global `AR_ACCOUNTANT` `tenant_id IS NULL`, `is_system=true`; `role_permissions` 30 dòng (4 workflow `granted_at=2026-12-28 03:50:59`); `platform_audit_logs` action `IAM_ROLE_PERMISSION_UPDATE` actor `qa-admin@example.com` tenant `qa-s22-demo`, resource global role id trên, result `SUCCESS`.
5. Đối chiếu DB test sạch `openerp_test_s14_qa6_crm` seed từ HEAD `aaeca824`: `AR_ACCOUNTANT` 27 permission, workflow chỉ `workflow:task:action`.
6. (Static code) `IamRoleService.requireRole` chấp nhận `tenantId is null`; `updateRolePermissions` gọi `requireRole` rồi `deleteByRole`/insert trên role id đó.

## 3. Actual và expected

- **Actual:** Tenant admin (`core:role:manage`) cập nhật được permission của global system role `AR_ACCOUNTANT`; quyền thay đổi áp dụng cho tenant khác (AR_ACCOUNTANT tại `qa-s14-crm` có thêm `workflow:definition:manage`, `workflow:instance:read`, `workflow:report:read`, `workflow:task:action`; `scope=ALL` 200 31 task, instances/definitions 200). Live DB lệch seed 27→30; cache invalidation chỉ tenant caller.
- **Expected:** Tenant-scoped caller không được sửa permission global system role (`403`/`404` hoặc chặn ở service bằng `requireTenantRole`/platform check); nếu cần tùy biến theo tenant phải tạo bản ghi role tenant riêng (không sửa role global). Sửa xong phải khôi phục permission set `AR_ACCOUNTANT` global về seed 27 (26 `crm:*` + `workflow:task:action`), invalidate cache/`sec:ctx:*` liên quan; sau khôi phục AR_ACCOUNTANT phải nhận 403 `WORKFLOW_SCOPE_FORBIDDEN` với `inbox?scope=ALL` và 403 `IAM_PERMISSION_DENIED_FUNCTIONAL` với `/workflow/instances`, `/workflow/definitions`; thêm test PostgreSQL/Redis thật 2 tenant chứng minh tenant A không đổi được quyền ảnh hưởng tenant B. Không có thay đổi hành vi mong đợi nào khác.

## 4. Sửa và re-test

| Lần / baseline / môi trường / lệnh-bước | Actual / expected | Kết quả | Evidence / QA / ngày |
| :--- | :--- | :--- | :--- |
| Phát hiện — QA retest vòng 6 trên baseline `aaeca824`, backend image `32e393e3c814`, live DB `openerp`, tenant `qa-s14-crm`; lệnh `api-r6.mjs` + `probe-ar-drift.mjs` + SQL audit | Live `AR_ACCOUNTANT` 30 permission (thêm 3 workflow admin perms); `inbox?scope=ALL` 200/31 item, `/workflow/instances` 200/100, `/workflow/definitions` 200/9; audit `IAM_ROLE_PERMISSION_UPDATE` bởi `qa-admin@example.com` tenant `qa-s22-demo` lúc `2026-12-28 03:50:59.472135+00`; fresh test DB seed = 27 (`workflow:task:action` only) | **Open — High** (chặn QA sign-off Sprint 14) | `results-probe-ar-drift.json`, `results-api.json` (2 Fail), `TR-S14-001` 1.7 §4.18 R-10/§6.2/§8, audit id `0784c36c-7af6-45c6-bb72-82542ba15f3f` / `sdlc-qa` / 2026-12-28 |
| Fix Dev — 2026-12-28, baseline `aaeca824` + working tree (chưa commit/push), test DB riêng `openerp_test_s14_821_iam` + Redis `/14`; live DB `openerp`/Redis DB0 | Tenant admin (role `TENANT_ADMIN`, có `core:role:manage`) PUT `/api/v1/iam/roles/{global AR_ACCOUNTANT id}/permissions` → **409 `IAM_SYSTEM_ROLE_IMMUTABLE`**; global `role_permissions` giữ **27** (26 `crm:*` + `workflow:task:action`); tenant B user giữ global role resolve đúng 27 quyền (không có 3 workflow admin); tenant-owned role vẫn PUT permission 200; gán/gỡ global role cho user trong tenant vẫn 200; live `AR_ACCOUNTANT` 30 → **27** (xóa đúng 3 permission workflow thừa, idempotent), Redis `sec:ctx:*` 0 key | **Fixed — chờ QA retest** (Dev) | `GlobalRolePermissionIsolationApiTest` 3/3 Pass + IAM role regression 16/16 + `AuditWiringTest` 3/3 (PostgreSQL 16 + Redis 7 thật); SQL live trước/sau 30/27, hiệu lực `qa-s14-ar@example.com` 27 (26 `crm:*` + `workflow:task:action`, 0 extra workflow); logs `.tmp/dev-821-iam-test.log`, `.tmp/dev-821-iam-reg.log`, `.tmp/dev-821-audit-reg.log` / `sdlc-developer` / 2026-12-28 |

## 5. Bàn giao / liên kết

- **Đề xuất fix (owner `sdlc-developer` + `sdlc-architect`):** chặn tenant-scoped caller sửa global system role ở `IamRoleService.updateRolePermissions` (dùng `requireTenantRole` hoặc platform-only; rà soát `assignUsersToRole`/`roleUsers`/`rolePermissions`); nếu tenant cần override, tạo role tenant riêng; publish invalidation đúng phạm vi; khôi phục dữ liệu `AR_ACCOUNTANT` global về seed 27 trên DB `openerp` (hoặc Flyway/seed script có kiểm soát, không tự xóa dữ liệu tenant) + clear cache `sec:ctx:*`; thêm integration test 2 tenant; QA retest cùng `TR-S14-001` (phiên bản > 1.7).
- **PM dispatch:** [`TASK-821`](./TASK-821_fix_qa_retest_round5_iam_role_and_inbox_403.md) (GitHub #205, 2026-12-28) giao `sdlc-developer` sửa `BUG-838` + `BUG-839` + khôi phục dữ liệu live `AR_ACCOUNTANT`; QA chờ baseline mới để retest `TR-S14-001` > 1.7.
- **Ghi chú:** QA không tự sửa code hoặc `role_permissions` global; dữ liệu global role là dùng chung nhiều tenant nên cần Dev/PM thực hiện theo quy trình. `BUG-834` server gate Verified trên DB/tenant chuẩn nhưng điều kiện IR-08 live của `AR_ACCOUNTANT` sẽ được xác nhận lại sau khi khôi phục role. Liên kết: [`TR-S14-001`](../08_testing/01_TR-S14-001_crm_module_acceptance.md) 1.7, [`BUG-834`](./BUG-834_workflow_inbox_scope_all_role_holder.md), [`TASK-820`](./TASK-820_workflow_actor_binding_inbox_scope_fix.md), [`DES-API-S08-001`](../../sprint_08_plugin_form_workflow/06_designs/api/01_DES-API-S08-001_form_workflow_api.md) 0.3 §4.1, [`ADR-S14-003`](../05_solutions/04_ADR-S14-003_workflow_actor_scope_contract.md) 1.0, [`REV-S14-005`](../09_review/05_REV-S14-005_independent_review_rereview.md) 1.0.
