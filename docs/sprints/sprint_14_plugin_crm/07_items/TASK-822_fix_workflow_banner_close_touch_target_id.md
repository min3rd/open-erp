# [TASK-822] Fix QA retest vòng 7 — `BUG-840` (Medium, workflow banner close button touch target + stable ID)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `TASK-822` / Task sửa lỗi UI QA retest vòng 7 (1 Medium) / Sprint 14 — `sprint_14_plugin_crm` |
| GitHub Issue | #207 (https://github.com/min3rd/open-erp/issues/207) |
| Trạng thái / độ ưu tiên | **QA verified — QA retest vòng 8** (2026-12-28, baseline HEAD `a4a98b5fc724e5617b8312fbc15ac5ded48fb88e`, image backend `15de0cfab7e3` / web `100523df1343`, token `c7c511cb9cb9192e`; fix trong baseline `a4a98b5f`, `TASK-813`/`TR-S14-001` 1.9 PASS; trước đó **Fixed — chờ QA retest** — Dev fix 2026-12-28); **Done — Sprint 14 Closed** (2026-12-28; `REV-S14-007` 1.0 PASS; PR #194 merged `57e8a46a`) / **Medium** |
| Owner / reviewer | `sdlc-developer` (UI `plugins/workflow/web`) / `sdlc-qa` retest cùng `TR-S14-001` 1.9 — **QA verified r8** / `sdlc-pm` Gate DoD |
| Ngày / baseline / môi trường | Dispatch 2026-12-28 / baseline HEAD `1a831c67e7db6ae6f899603d99ca634c3085ad36` (nhánh `docs/sprint-14-tr-1-6-closure`); working tree có docs/evidence QA r7 chưa commit — **không sửa/xóa**; QA đang chạy full suite backend r7 trên baseline `1a831c67` — **không rebuild/stop/restart container dùng chung**, không sửa file backend/CRM/QA |
| Input / dependency / write scope | `BUG-840` (GitHub #206), `TR-S14-001` 1.9 (retest vòng 8 — QA verified), `TR-S14-001` 1.8 (retest vòng 7, lịch sử), `BUG-839`/`TASK-821`; write scope Dev: `plugins/workflow/web/src/app/workflow-screen.component.html` (và CSS/component workflow tối thiểu nếu cần), local harness/Playwright verify; **không** sửa backend/CRM/`src/frontend/shared` (trừ khi bắt buộc — báo PM trước), không sửa `TR-S14-001`/`TP-S14-001`/docs PM-QA-REV/evidence/AGENTS/rules/migration/`.spec.ts` |

## 1. Mục tiêu / AC

1. Hai nút đóng banner `/apps/workflow` (error `role="alert"` tại `workflow-screen.component.html:85`, success `role="status"` tại `:94`) có **`id` ổn định** duy nhất: `workflow-screen-btn-close-error` và `workflow-screen-btn-close-success` (đúng khuôn mẫu stable ID).
2. Mobile `390×844`: vùng chạm nút đóng ≥ **40×40 px** (ví dụ `inline-flex min-h-10 min-w-10 items-center justify-center px-2` kèm căn lề phù hợp; không phá layout/overflow); desktop giữ kích thước control hợp lệ (32±1px hoặc min-height theo chuẩn desktop) và không hồi quy giao diện.
3. Giữ nguyên hành vi `error.set('')`/`success.set('')`, i18n `COMMON_CLOSE` (vi/en), 0 raw key, 0 `console.error`; 1 `<h1>`/màn; overflow 0.
4. Local Playwright harness kiểm: `#workflow-screen-btn-close-error` chọn được bằng `#id`, đo rect mobile ≥ 40×40, `touchAudit` 0 bad; `#workflow-screen-btn-close-success` tồn tại khi hiển thị success banner; hành vi đóng xóa banner; desktop không hồi quy; 0 console.error.

## 2. Việc phải làm

1. Sửa `plugins/workflow/web/src/app/workflow-screen.component.html` cho 2 nút đóng banner (error/success) — thêm `id`, class touch target ≥40px mobile; không dùng emoji, giữ i18n; đảm bảo `id` ổn định, duy nhất.
2. Build `ng build workflow-plugin` exit 0; `npm run i18n:check` exit 0; `audit:shared-ids`/static check phù hợp.
3. Kiểm Playwright local (bundle mới build + mock 403 `WORKFLOW_SCOPE_FORBIDDEN` như TASK-821): mobile `390×844` + desktop; assert `#workflow-screen-btn-close-error` rect ≥ 40×40, `touchAudit` bad=0, click đóng banner, 0 console.error; tương tự success banner nếu dựng được (hoặc kiểm DOM/rect bằng cách hiển thị success state).
4. Cập nhật `BUG-840`/`TASK-822` (trạng thái `Fixed — chờ QA retest`, baseline/commit, file thay đổi, lệnh + kết quả); comment GitHub #206/#207 (không close); **không commit/push**; không rebuild container dùng chung.

## 3. Kết quả thực hiện (Dev điền)

**Trạng thái:** Fixed — chờ QA retest (2026-12-28; baseline HEAD `1a831c67e7db6ae6f899603d99ca634c3085ad36` trên nhánh `docs/sprint-14-tr-1-6-closure` + thay đổi working tree **chưa commit/push**; không sửa/xóa file docs/evidence QA r7; không rebuild/stop/restart container dùng chung `openerp-backend`/`openerp-web`/`openerp-postgres-primary`/`openerp-redis`).

### 3.1 Thay đổi code
- File duy nhất: `plugins/workflow/web/src/app/workflow-screen.component.html` (banner error `role="alert"` và banner success `role="status"`).
- Thêm `id` ổn định: banner `workflow-screen-banner-error` / `workflow-screen-banner-success`; nút đóng `workflow-screen-btn-close-error` (error, `(click)="error.set('')"`) và `workflow-screen-btn-close-success` (success, `(click)="success.set('')"`).
- Class nút đóng: `inline-flex min-h-10 min-w-10 shrink-0 items-center justify-center px-2 underline sm:min-h-8 sm:min-w-8` → mobile (<640px) vùng chạm tối thiểu 40×40 px (`min-h-10`/`min-w-10`), desktop ≥640px cao 32 px (`min-h-8` = 32px); giữ nhãn `{{ 'COMMON_CLOSE' | translate }}`, giữ `underline`, không emoji.
- Banner đổi `items-start` → `items-center` và thêm `min-w-0` cho cụm nội dung để căn giữa nút/nội dung và không tràn ngang mobile. Không đổi logic component/service, không đổi i18n key, không thêm `.spec.ts`, không sửa backend/CRM/shared/DB/API.

### 3.2 Lệnh và kết quả thật (local)
- Build: `npm --prefix src/frontend/web exec -- ng build workflow-plugin` → **exit 0**; output `src/frontend/web/dist/modules/workflow` (`main.js` 387.45 kB, `styles.css` 128.09 kB; cảnh báo bundle budget 900 kB vượt 62.25 kB là pre-existing); bundle chứa đủ 4 ID mới và CSS có `.min-h-10`/`.min-w-10`; log `.tmp/dev-822-verify/ng-build-workflow.log`.
- i18n: `npm run i18n:check` → **exit 0** (`vi: 100.0% missing=0 extra=0 [OK]`; các locale khác `INCOMPLETE` pre-existing, không thêm key mới); log `.tmp/dev-822-verify/i18n-check.log`.
- Static ID audit: `npm run audit:shared-ids` → **exit 0** (`Shared-ID audit PASS (component API level).`); log `.tmp/dev-822-verify/audit-shared-ids.log`; grep bundle xác nhận mỗi ID mới xuất hiện đúng 1 lần.
- Playwright local harness `.tmp/dev-822-verify/verify.mjs` (serve bundle vừa build + host i18n; mock 403 `WORKFLOW_SCOPE_FORBIDDEN` cho `scope=ALL` như r7 và mock `POST /api/v1/workflow/tasks/{id}/actions` 200 để hiện success banner; 3 kịch bản: vi desktop `1440×1000`, en desktop `1440×1000`, vi mobile `390×844` isMobile/hasTouch/deviceScaleFactor 3): **59/59 checks PASS** (log `.tmp/dev-822-verify/verify.log`, results `.tmp/dev-822-verify/results.json`):
  - `#workflow-screen-btn-close-error` / `#workflow-screen-btn-close-success` tồn tại đúng 1 phần tử, chọn được bằng `#id`; mobile rect `68×40 px` (≥40×40), desktop `68×32 px` (en `67×32 px`, 32±1); text vi `Đóng (Esc)` / en `Close (Esc)`.
  - Error banner 403 fallback: alert i18n `Bạn không có quyền xem toàn bộ công việc.` / `You do not have permission to view all tasks.`; click `#workflow-screen-btn-close-error` → `#workflow-screen-banner-error` + nút = 0.
  - Success banner (action APPROVE mock 200): status i18n `Đã xử lý.` / `Action applied.`; click `#workflow-screen-btn-close-success` → `#workflow-screen-banner-success` + nút = 0.
  - Mobile `touchAudit` (cùng thuật toán QA r7: button/a/input/select/textarea/[role=button|tab|menuitem], loại ẩn/disabled, ngưỡng <40px): error state `checked=13 bad=0`, success state `checked=13 bad=0`.
  - Cả 3 kịch bản: `overflow=0`, `h1=1`, 0 raw key (`COMMON_`/`PLUGIN_`/`WORKFLOW_`/`MODULE_`), 0 duplicate ID, 0 app `console.error`/`pageerror` (bỏ qua dòng network resource 403 của Chromium như QA r7), `harnessError=null`.
- Hạn chế: harness chỉ mount riêng custom element `op-workflow-app` (13 phần tử tương tác) với bundle local, không phải full shell/stack thật; chưa rebuild/deploy container `openerp-web`, chưa chạy browser thật trên PostgreSQL/Redis live; chưa chạy `TR-S14-001`/toàn suite (QA retest r8 thực hiện).
- Docs/format: `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs` trên 2 file `BUG-840`/`TASK-822` → **exit 0** (2 file, 10 link, 973 item, 0 lỗi); `git diff --check` → **exit 0**; log `.tmp/dev-822-verify/check-docs.log`.

### 3.3 Giới hạn / việc QA tiếp theo
- **Chưa commit/push**; thay đổi nằm ở working tree `plugins/workflow/web/src/app/workflow-screen.component.html` trên baseline `1a831c67`; QA/PM rebuild web image từ commit/working tree chứa fix (backend code không đổi so với `1a831c67`, giữ nguyên container backend/DB/Redis) và verify served==local/token.
- QA retest vòng 8 (mobile `390×844` + desktop, mock 403 `WORKFLOW_SCOPE_FORBIDDEN` + success banner + nếu khả thi real 403): xác nhận `#workflow-screen-btn-close-error`/`#workflow-screen-btn-close-success` chọn bằng `#id`, rect mobile ≥40×40, desktop không hồi quy, click đóng banner, `touchAudit` 0 bad, 0 raw key/console.error, overflow 0, 1 `<h1>`; cập nhật `TR-S14-001` > 1.8 và evidence r8 mới 100% unique. → **Đã thực hiện (QA verified vòng 8, 2026-12-28).**

## 4. Kiểm chứng / bàn giao QA

**QA retest vòng 8 — QA verified (2026-12-28):** rebuild/redeploy từ baseline HEAD `a4a98b5fc724e5617b8312fbc15ac5ded48fb88e` giữ PostgreSQL 16/Redis 7/volume (4/4 healthy); image backend `15de0cfab7e3` / web `100523df1343`, token served `c7c511cb9cb9192e`; static `static-check-r8` **71/71** (served==image 100%, workflow `main.js` `389d1de811e0832b034040d13dd0bef3` chứa 4 ID mới mỗi ID đúng 1 lần); browser `browser-r8` **156/156** (0 app console.error; 7 mock-console HTTP 403 dự kiến): `#workflow-screen-banner-error`/`-success`, `#workflow-screen-btn-close-error`/`-success` unique chọn bằng `#id`; mobile `390×844` rect **67.8×40px** (≥40×40), desktop `1440×1000` rect **67.8×32**/`67.3×32px` (32±1); `touchAudit` **0 bad** mọi luồng mobile (admin 88/0, CRM_ADMIN 32/0 + recapture 24/0, CFO 45/0, drawer 34/0, success 24/0, fallback 54/0 & 50/0, real403 28/0); click đóng xóa banner (`bannerCount=0`, `btnCount=0`); i18n vi `Đóng (Esc)` / en `Close (Esc)`; mock 403 vi/en desktop+mobile, fallback admin desktop+mobile (`mineAfter=2`, `restoredTasks=4`), **real API 403** desktop+mobile (role tenant tạm `QA8_REVOKE_*` thu hồi `workflow:instance:read` → 403 thật → reset MINE + reload 200 + alert vi + `restoredTasks=23`, cleanup role 200 CFO về 34), success banner en mock `Action applied.` + CRM_ADMIN/CFO thật vi (merge APPROVED, credit_limit 5000000/3000000); 0 raw key, 0 app `console.error`/pageerror, overflow 0, 1 `<h1>`; check r7 `R12.i18n.scope-forbidden.fallback-mobile-layout` Fail → **Pass**. API `api-r8` **124/124**; static 71/71; cache 6/6; fixtures 8/8; backend smoke **15/15** trên DB/Redis QA8 mới + reference full CRM r7 25 class / 93 test; evidence r8 28 ảnh mới md5 duy nhất/cross-dir overlap 0 nhúng đủ `TR-S14-001` 1.9 §4.20 Hình 215–242. Kết quả: **QA verified vòng 8** — `BUG-840` Verified; `TR-S14-001` 1.9 PASS / QA sign-off phạm vi Sprint 14; xem `TR-S14-001` 1.9 §4.20 R-16/R-17/R-18.
- QA retest vòng 8: rebuild web image từ commit chứa fix BUG-840 (backend code không đổi so với `1a831c67` đã QA verify r7 — ghi rõ), served==local, browser mock/real 403 mobile + success banner, `touchAudit` 0 bad/ID chọn được, static/cache/evidence r8 mới 100% unique, `TR-S14-001` > 1.8; xác nhận `BUG-840` Verified; giữ `BUG-838`/`BUG-839`/`BUG-833`/`BUG-834`/`TASK-820`/`TASK-821` Verified; regression các mục r7.
- Không chặn `BUG-815`/`BUG-832` Medium Open-Deferred + `BUG-835`/`BUG-836`/`BUG-837` Low Open-Deferred (owner/đích đã ghi).

## 5. Liên kết

- [`BUG-840`](./BUG-840_workflow_banner_close_button_mobile_touch_target_missing_id.md) · [`TASK-821`](./TASK-821_fix_qa_retest_round5_iam_role_and_inbox_403.md) · [`BUG-839`](./BUG-839_workflow_inbox_403_generic_message_no_mine_fallback.md) · [`TR-S14-001`](../08_testing/01_TR-S14-001_crm_module_acceptance.md) 1.9.

## Closure (2026-12-28)

- **Trạng thái cuối (TASK-822):** **Done — Sprint 14 Closed** — QA sign-off `TR-S14-001` 1.10 PASS phạm vi Sprint 14 (34/34 AC, 0 Critical/High mở); independent reviewer post-fix cuối `REV-S14-007` 1.0 **PASS** (2026-12-28, baseline `40da5cf1`; 0 Critical/High/Medium/Low mới); Owner acceptance ACCEPTED 2026-12-28 ("ok đóng được sprint 14 rồi"); PM Gate DoD `REV-S14-003` 3.0 **Closed**; PR #194 merged `57e8a46a2f3cc556d9e9488e5cda4c599644eed0` (2026-12-28T10:48:53Z, `min3rd`); `FEAT-88` **Done**.
- **GitHub Issue:** đã đóng kèm comment dẫn `TR-S14-001` 1.10 / `REV-S14-007` PASS / merge `57e8a46a` (không ghi mật khẩu/token/PII).
