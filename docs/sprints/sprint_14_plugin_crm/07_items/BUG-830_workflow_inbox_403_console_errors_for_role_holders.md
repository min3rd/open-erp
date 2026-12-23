# [BUG-830] `/apps/workflow` inbox của role holder gọi eager endpoint admin-only → 6×403 + 8 `console.error` + banner lỗi (`OBS-01`, Medium)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `BUG-830` / Bug UI–permission workflow inbox (`OBS-01`) / Sprint 14 — `sprint_14_plugin_crm` (2026-12-23) |
| Severity / trạng thái | **Medium** / **Fixed — chờ QA retest** — `sdlc-developer` hoàn tất fix UI permission gating + kiểm chứng local trên working tree nhánh `fix/sprint-14-r4-830-831` (base `origin/develop` `84e51fb7`, code baseline `a275a6cd`, 2026-12-23); chưa commit/push; chờ `sdlc-qa` retest `TR-S14-001` 1.5+ |
| Reporter / owner-agent / reviewer | `sdlc-qa` (QA retest vòng 4, `OBS-01`) / `sdlc-developer` / `sdlc-qa` retest cùng `TR-S14-001` (1.5+) |
| Cập nhật / baseline / môi trường | 2026-12-23 / `origin/develop` `a275a6cd` / PostgreSQL 16 + Redis 7 thật, stack QA local; image backend `552c856d2e11`, web `6c8bd25d66e4` |
| Input / dependency / write scope | `TR-S14-001` 1.4 §5/§6 OBS-01; `BUG-828`/`TASK-818` (role holder được cấp `workflow:task:action`); `CONF-S14-001` 3.0 `AC-20`, `AC-21`; `ui_ux_standards.md` (0 `console.error`, permission UI); write scope (dự kiến): `plugins/workflow/web/src/app/**` (workflow screen/service gating), `plugins/workflow/src/main/java/**` nếu cần read-only permission/contract, `plugins/crm/...` nếu cần grant read-only, `src/frontend/shared/**` nếu cần, i18n `vi/en`, test/build; không sửa migration cũ/AGENTS/rules/`.spec.ts` |

## 1. Hiện tượng và hệ quả

Sau `TASK-818`, role holder nghiệp vụ (`CFO`, `CRM_ADMIN`, ...) có `workflow:task:action` và dùng `/apps/workflow` để duyệt `CREDIT_LIMIT_CHANGE`/`CUSTOMER_MERGE`. Màn inbox gọi eager các endpoint admin-only khi khởi tạo:
- `GET /api/v1/workflow/definitions` (`workflow:definition:manage`) → 403
- `GET /api/v1/workflow/instances` (`workflow:instance:read`) → 403
- `GET /api/v1/form/forms`, `GET /api/v1/iam/users`, `GET /api/v1/iam/roles` → 403
- `GET /api/v1/workflow/instances/{id}` (`workflow:instance:read`) → 403 khi mở task

Kết quả: banner đỏ "Không tải được lượt chạy." và **8 `console.error`/lượt** (6 HTTP 403 `IAM_PERMISSION_DENIED_FUNCTIONAL` + 2 app error log). Task vẫn hiển thị và duyệt được nhưng vi phạm bất biến 0 `console.error` và gây lỗi UI cho role holder.

## 2. Tái hiện (theo `TR-S14-001` 1.4 §5 OBS-01)

1. Đăng nhập `CFO` hoặc `CRM_ADMIN` (role holder chỉ có `workflow:task:action`, không có quyền admin workflow).
2. Mở `/apps/workflow` → quan sát banner lỗi + `console.error` 403 cho definitions/instances/forms/iam/users/iam/roles.
3. Mở task `CREDIT_LIMIT_CHANGE`/`CUSTOMER_MERGE` → thêm 403 `/workflow/instances/{id}`.

## 3. Actual và expected

- **Actual:** 6 HTTP 403 + 8 `console.error`/lượt, banner "Không tải được lượt chạy."; 2 browser check `R4.inbox.credit-limit.console-zero`, `R4.inbox.merge.console-zero` Fail; ảnh `r4-06`, `r4-09`.
- **Expected:** role holder `workflow:task:action` mở `/apps/workflow` thấy inbox + task + duyệt được với **0 `console.error`**, không banner lỗi, không gọi endpoint admin-only ngoài quyền (gate theo permission hoặc read-only permission phù hợp — không cấp `workflow:definition:manage` bừa bãi); admin giữ đủ tab/flow/builder/runs/reports; i18n/Zero-Emoji/stable ID; test UI/build + browser QA retest desktop/mobile.

## 4. Sửa và re-test

| Lần / baseline / môi trường / lệnh-bước | Actual / expected | Kết quả | Evidence / QA / ngày |
| :--- | :--- | :--- | :--- |
| Phát hiện — `TR-S14-001` 1.4 (`OBS-01`, Medium) trên `a275a6cd`, image `552c856d2e11`/`6c8bd25d66e4` | `CFO`/`CRM_ADMIN` `/apps/workflow`: 6×403, 8 `console.error`, banner lỗi; task vẫn duyệt được | **Open** — QA verdict `CONDITIONAL`, chờ `sdlc-developer` fix + QA retest | `TR-S14-001` 1.4 §5 OBS-01; `results-browser-r4.json` `R4.inbox.*.console-zero`; ảnh `r4-06`, `r4-09`; `workflow-screen.component.ts:793-804,807-835,955-980` |
| Fix Dev — `TASK-819` 1.0, baseline `origin/develop` `84e51fb7` (code `a275a6cd`) + working tree nhánh `fix/sprint-14-r4-830-831`; không đổi permission/seeder; lệnh: `ng build workflow-plugin` (PASS), `ng build crm-plugin` (PASS), `ng build web` (exit 0), `npm --prefix src/frontend/mobile run build` (exit 0), `npm run i18n:check` (exit 0), `npm run audit:shared-ids` (PASS), harness Playwright local `.tmp/dev-819-verify/verify.mjs` (16/16) | Kỳ vọng: role holder chỉ `workflow:task:action` mở `/apps/workflow` chỉ gọi `GET /api/v1/workflow/tasks/inbox`; không gọi definitions/instances/form/forms/iam users/iam roles/instances/{id}; 0 HTTP 403, 0 `console.error`, 0 banner lỗi; thấy task `CREDIT_LIMIT_CHANGE`/`CUSTOMER_MERGE`, mở drawer, duyệt/từ chối được; admin `workflow:definition:manage` + `workflow:instance:read` giữ đủ 5 tab + definitions/directory/instances/progress/definition; không cấp `workflow:definition:manage` cho role nghiệp vụ | **Fixed — chờ QA retest** — (1) `workflow-screen.component.ts`: thêm `canActTasks()`/`canReadInstances()`, lọc `screenTabs` theo quyền (`inbox` ← `workflow:task:action`; `flows`/`builder` ← `workflow:definition:manage`; `runs`/`reports` ← `workflow:instance:read`), guard `setTab`, `ngOnInit` chỉ gọi `loadFlows` + `loadDirectoryLookups` khi có `workflow:definition:manage` (từng lookup gate tiếp `core:user:read`, `core:role:read`, `form:definition:manage`), `loadRuns` khi có `workflow:instance:read`, `loadInbox` khi có `workflow:task:action`; guard `loadFlows`/`loadRuns`/`loadReports`/`loadInbox`/`setScope`/`openRun`/`openTask` (`progress` ← `workflow:instance:read`, `getDefinition` ← `workflow:definition:manage`) + thêm error handler cho progress/definition để không phát unhandled error; nút refresh dùng `refreshData()` gate theo quyền; (2) **không đổi** `CrmRolePermissionMatrix`/`CrmRolePermissionSeeder` — role nghiệp vụ giữ `workflow:task:action` (không cấp `workflow:definition:manage`/`workflow:instance:read`); (3) kiểm chứng local Playwright harness mount bundle workflow vừa build với API mock: role holder chỉ gọi `GET /workflow/tasks/inbox?scope=MINE` + `POST /workflow/tasks/{id}/actions` (APPROVE/REJECT 200), 0 request admin, 0 `console.error`/`pageerror`, 0 banner lỗi, chỉ tab `inbox`, drawer có nút Duyệt/Từ chối; admin gọi đủ definitions/instances/iam users/roles/form forms/progress/definition, hiển thị 5 tab + flows/runs, 0 lỗi; user không có `workflow:task:action` 0 API call/0 tab/0 lỗi; (4) `verify-role-labels.mjs` 14/14 PASS; `i18n:check` exit 0 (`vi` 100% missing 0), `audit:shared-ids` PASS, `git diff --check` sạch | Files: `plugins/workflow/web/src/app/workflow-screen.component.ts`, `.../workflow-screen.component.html`; harness/log local `.tmp/dev-819-verify/verify.mjs`, `.tmp/dev-819-web-build.log`; báo cáo Dev `TASK-819` §4/§4B — 2026-12-23 |

## 5. Liên kết

- QA: [`TR-S14-001`](../08_testing/01_TR-S14-001_crm_module_acceptance.md) 1.4 OBS-01.
- Liên quan: [`BUG-831`](./BUG-831_topbar_role_badge_raw_code.md) (`OBS-02`), [`BUG-828`](./BUG-828_crm_workflow_credit_merge_no_approval_path.md), [`TASK-819`](./TASK-819_crm_qa_retest_round4_fixes.md).
