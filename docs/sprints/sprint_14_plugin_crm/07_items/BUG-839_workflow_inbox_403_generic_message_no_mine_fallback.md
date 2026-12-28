# [BUG-839] Workflow inbox 403 `WORKFLOW_SCOPE_FORBIDDEN` hiển thị lỗi generic (`PLUGIN_WORKFLOW_ERROR_INBOX`), không reset `MINE`/reload (DES-API-S08-001 0.3 §4.1.3)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `BUG-839` / Bug UI xử lý lỗi workflow inbox (retest r6 phần còn lại của `IR-08`/`TASK-820`) / Sprint 14 — `sprint_14_plugin_crm` |
| GitHub Issue | #204 (https://github.com/min3rd/open-erp/issues/204) |
| Severity / trạng thái | **Medium** / **Fixed — chờ QA retest** (Dev fix 2026-12-28, baseline `aaeca824` + working tree chưa commit; trước đó QA retest vòng 6 phát hiện, chưa chặn DoD theo mức độ nhưng cần xử lý trước QA sign-off r6) (owner `sdlc-developer`; liên quan `BUG-834` Verified server gate; QA không sửa code) |
| Reporter / owner-agent / reviewer | `sdlc-qa` (retest vòng 6) / `sdlc-developer` / `sdlc-qa` retest, `sdlc-pm` Gate DoD |
| Ngày / baseline / môi trường | 2026-12-28 / baseline HEAD `aaeca82475bee8c435f787d2b87918aeaee9ceef`; web image `e478fb3fdb43`, backend image `32e393e3c814`, token served `c7c511cb9cb9192e`; Playwright chromium headless desktop `1440×1000` (mock 403 đúng contract qua network route) |
| Input / dependency / write scope | `TR-S14-001` 1.7 (retest vòng 6), `DES-API-S08-001` 0.3 §4.1.3 (UI 403 `WORKFLOW_SCOPE_FORBIDDEN` → reset `MINE`, reload, hiển thị i18n), `TASK-820`/`BUG-834`; write scope khi fix: `plugins/workflow/web/src/app/workflow-screen.component.ts` (catch `loadInbox`, thống nhất đọc `err?.code ?? err?.error?.code` như `act()`); test QA browser/network mock (không viết `.spec.ts`) |

## 1. Hiện tượng và hệ quả

Khi `GET /api/v1/workflow/tasks/inbox?scope=ALL` trả **HTTP 403** đúng contract `WORKFLOW_SCOPE_FORBIDDEN` (ví dụ quyền `workflow:instance:read` bị thu hồi khi trang đang mở/state cũ `ALL`, hoặc gọi `scope=ALL` bị server chặn), UI `/apps/workflow`:
- Hiển thị banner lỗi generic **"Không tải được hộp thư việc."** (`PLUGIN_WORKFLOW_ERROR_INBOX`) thay vì thông điệp i18n `WORKFLOW_SCOPE_FORBIDDEN` ("Bạn không có quyền xem toàn bộ công việc." / "You do not have permission to view all tasks.").
- **Không reset scope về `MINE`** và **không tải lại inbox** (`scope=MINE`): `mineBefore=1`, `mineAfter=1` (không có request reload), state `scope=ALL` vẫn giữ sau lỗi.

Thông điệp i18n `WORKFLOW_SCOPE_FORBIDDEN` đã tồn tại đủ vi/en (và đã nằm trong bundle/dict — xem `results-static-check.json`), nên lỗi là ở xử lý lỗi của component, không phải thiếu i18n. Hành vi này lệch `DES-API-S08-001` 0.3 §4.1.3 (hợp đồng UI do Architect cập nhật cho `TASK-820`). Không rò dữ liệu và không làm sai server gate (server vẫn trả 403 đúng); ảnh hưởng UX/thông báo lỗi và trạng thái scope không tự phục hồi.

## 2. Tái hiện

1. Mở `/apps/workflow` bằng `qa-s14-admin@example.com` (`TENANT_ADMIN`) desktop `1440×1000` (hoặc `CFO` khi chưa có quyền ALL); chờ inbox mặc định `scope=MINE` tải xong (`mineBefore=1`).
2. Intercept (Playwright `page.route`) `GET /api/v1/workflow/tasks/inbox?scope=ALL` trả HTTP 403 body `{ "success": false, "code": "WORKFLOW_SCOPE_FORBIDDEN", "message": "Scope ALL requires workflow:instance:read.", "params": { "scope": "ALL", "required_permission": "workflow:instance:read" }, "errors": [{ "field": "scope", "code": "WORKFLOW_SCOPE_FORBIDDEN", "params": { ... } }], "timestamp": "..." }`.
3. Click `#workflow-screen-btn-4` ("Tất cả").
4. Quan sát banner lỗi, network và console: nhận 403; alert hiển thị "Không tải được hộp thư việc."; không có request `inbox?scope=MINE` thứ hai (`mineAfter=1`); 0 raw key; 0 `console.error`/pageerror.

Ghi chú: kịch bản thứ hai dùng mock 403 `WORKFLOW_SCOPE_FORBIDDEN` trên context role holder (CFO) cũng cho alert generic "Không tải được hộp thư việc." (pass `translated-no-raw`, fail `specific-message`).

## 3. Actual và expected

- **Actual:** `loadInbox()` bắt lỗi bằng `const code = err?.error?.code ?? 'PLUGIN_WORKFLOW_ERROR_INBOX';` — trong khi `ApiService.handleError` (`src/frontend/shared/services/api.service.ts`) throw thẳng `error.error` (object `ApiErrorResponse` đã unwrap; `code` ở top-level, không có `.error.code`) → luôn fallback `PLUGIN_WORKFLOW_ERROR_INBOX`; nhánh `if (scope === 'ALL' && code === 'WORKFLOW_SCOPE_FORBIDDEN') { ... reset MINE, loadInbox() }` là dead code. Alert hiển thị "Không tải được hộp thư việc."; không reload.
- **Expected (DES-API-S08-001 0.3 §4.1.3):** đọc đúng `err?.code` (hoặc `err?.code ?? err?.error?.code`) → `code === 'WORKFLOW_SCOPE_FORBIDDEN'` khi `scope === 'ALL'` → đặt scope `MINE`, gọi lại `loadInbox()` với `scope=MINE`, hiển thị i18n `WORKFLOW_SCOPE_FORBIDDEN` ("Bạn không có quyền xem toàn bộ công việc." / "You do not have permission to view all tasks."), 0 raw key, 0 `console.error`. Tương tự áp dụng cho `WORKFLOW_SCOPE_INVALID`/`WORKFLOW_ACTOR_MISMATCH` đã hoạt động ở `act()`.

## 4. Sửa và re-test

| Lần / baseline / môi trường / lệnh-bước | Actual / expected | Kết quả | Evidence / QA / ngày |
| :--- | :--- | :--- | :--- |
| Phát hiện — QA retest vòng 6 trên baseline `aaeca824`, web image `e478fb3fdb43`, token `c7c511cb9cb9192e`; browser `browser-r6.mjs` mock 403 `WORKFLOW_SCOPE_FORBIDDEN` (vi context role holder + admin fallback context) | `R12.i18n.vi.scope-forbidden.specific-message` Fail: alert "Không tải được hộp thư việc."; `R12.i18n.scope-forbidden.fallback-mine-and-specific-message` Fail: `allResp=403`, `mineBefore=1`, `mineAfter=1`, alert generic; pass `translated-no-raw` (không raw key), 0 console.error | **Open — Medium** (QA không sign-off r6) | `results-browser.json` (2 Fail), ảnh `r6-17-i18n-vi-scope-forbidden-mock.png`, `r6-19-i18n-scope-forbidden-fallback-mock.png`; `TR-S14-001` 1.7 §4.18 R-12 / §5 / §8 / `sdlc-qa` / 2026-12-28 |
| Fix Dev — 2026-12-28, baseline `aaeca824` + working tree (chưa commit/push), `plugins/workflow/web/src/app/workflow-screen.component.ts`, bundle build local `dist/modules/workflow` | `loadInbox()` catch đọc `err?.code ?? err?.error?.code ?? 'PLUGIN_WORKFLOW_ERROR_INBOX'`; 403 `WORKFLOW_SCOPE_FORBIDDEN` với `scope=ALL` → `inboxScope.set('MINE')` + gọi lại `loadInbox()` (`scope=MINE` 200) + alert i18n `WORKFLOW_SCOPE_FORBIDDEN` ("Bạn không có quyền xem toàn bộ công việc." / "You do not have permission to view all tasks."), 0 raw key, task list khôi phục; đồng bộ nhánh `api.inbox('ALL')` trong `loadReports()` sang `err?.code ?? err?.error?.code` | **Fixed — chờ QA retest** (Dev) | `ng build workflow-plugin` exit 0; `npm run i18n:check` exit 0 (vi 100%); local Playwright harness `.tmp/dev-821-verify/verify.mjs` 28/28 PASS cho vi desktop, en desktop, vi mobile `390×844`: request sequence `MINE` → `ALL`(403 mock) → `MINE`(200), alert i18n đúng, 0 raw key, 0 app console.error/pageerror, overflow 0 (log `.tmp/dev-821-verify/verify.log`); chỉ mock/local bundle, chưa rebuild container web / chưa browser trên stack thật / chưa chạy `.spec.ts` / `sdlc-developer` / 2026-12-28 |

## 5. Bàn giao / liên kết

- **Đề xuất fix (owner `sdlc-developer`):** sửa `WorkflowScreenComponent.loadInbox()` catch dùng `err?.code ?? err?.error?.code` (đồng bộ `act()`), giữ nhánh 403 `WORKSCOPE_FORBIDDEN` → `inboxScope.set('MINE')` + reload + hiển thị i18n `WORKFLOW_SCOPE_FORBIDDEN`; không log app error cho expected 403. Không viết `.spec.ts`; QA kiểm lại bằng Playwright mock 403 + real API 403 + role holder desktop/mobile và xác nhận 0 console.error, 0 raw key.
- **PM dispatch:** [`TASK-821`](./TASK-821_fix_qa_retest_round5_iam_role_and_inbox_403.md) (GitHub #205, 2026-12-28, cùng `BUG-838`); QA chờ baseline mới để retest `TR-S14-001` > 1.7.
- **Liên kết:** [`TR-S14-001`](../08_testing/01_TR-S14-001_crm_module_acceptance.md) 1.7, [`BUG-834`](./BUG-834_workflow_inbox_scope_all_role_holder.md), [`TASK-820`](./TASK-820_workflow_actor_binding_inbox_scope_fix.md), [`DES-API-S08-001`](../../sprint_08_plugin_form_workflow/06_designs/api/01_DES-API-S08-001_form_workflow_api.md) 0.3 §4.1.3, [`REV-S14-005`](../09_review/05_REV-S14-005_independent_review_rereview.md) 1.0.
