# [BUG-830] `/apps/workflow` inbox của role holder gọi eager endpoint admin-only → 6×403 + 8 `console.error` + banner lỗi (`OBS-01`, Medium)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `BUG-830` / Bug UI–permission workflow inbox (`OBS-01`) / Sprint 14 — `sprint_14_plugin_crm` (2026-12-23) |
| Severity / trạng thái | **Medium** / **Open** — QA retest vòng 4 (`TR-S14-001` 1.4) trên baseline `origin/develop` `a275a6cd` (PR #187); chờ `sdlc-developer` fix |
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

## 5. Liên kết

- QA: [`TR-S14-001`](../08_testing/01_TR-S14-001_crm_module_acceptance.md) 1.4 OBS-01.
- Liên quan: [`BUG-831`](./BUG-831_topbar_role_badge_raw_code.md) (`OBS-02`), [`BUG-828`](./BUG-828_crm_workflow_credit_merge_no_approval_path.md), [`TASK-819`](./TASK-819_crm_qa_retest_round4_fixes.md).
