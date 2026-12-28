# [BUG-840] Workflow banner close button (Đóng/Close) — mobile touch target 52×15px (<40px) và thiếu stable ID

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `BUG-840` / Bug UI mobile + stable ID (phát hiện QA retest vòng 7 khi kiểm fallback 403 `WORKFLOW_SCOPE_FORBIDDEN` của `BUG-839`/`TASK-821`) / Sprint 14 — `sprint_14_plugin_crm` |
| GitHub Issue | #206 (https://github.com/min3rd/open-erp/issues/206) |
| Severity / trạng thái | **Medium** / **Fixed — chờ QA retest** (Dev fix 2026-12-28, baseline HEAD `1a831c67e7db6ae6f899603d99ca634c3085ad36` + thay đổi working tree **chưa commit/push**; trước đó QA retest vòng 7 phát hiện **Open — Medium** — mới r7; owner `sdlc-developer`; **PM đã dispatch [`TASK-822`](./TASK-822_fix_workflow_banner_close_touch_target_id.md) — GitHub #207**; QA retest `sdlc-qa` vòng 8 cùng `TR-S14-001` > 1.8; ảnh hưởng UI mobile + stable ID, không chặn luồng nghiệp vụ; GitHub #206 giữ mở) |
| Reporter / owner-agent / reviewer | `sdlc-qa` (retest vòng 7) / `sdlc-developer` (đề xuất owner) / `sdlc-qa` retest, `sdlc-pm` Gate DoD |
| Ngày / baseline / môi trường | 2026-12-28 / baseline HEAD `1a831c67e7db6ae6f899603d99ca634c3085ad36` (branch `docs/sprint-14-tr-1-6-closure`); image backend `openerp/openerp-backend:sme-local` `801d7391a029` / web `openerp/openerp-web:sme-local` `2c16545223f1`, token served `c7c511cb9cb9192e`; Playwright Chromium headless desktop `1440×1000` + mobile `390×844`, stack QA 4 container, tenant `qa-s14-crm` |
| Input / dependency / write scope | `TR-S14-001` 1.8 (retest vòng 7), `BUG-839`/`TASK-821` (fix `loadInbox()`), `BUG-834` (server gate `WORKFLOW_SCOPE_FORBIDDEN`), `BUG-838` (Verified r7); UI/UX standards Mục 8 (Stable Element ID Invariant) + Mobile touch target `>= 40px`; write scope khi fix: `plugins/workflow/web/src/app/workflow-screen.component.html` (và CSS/component nếu cần), build lại web image + QA retest cùng `TR-S14-001` > 1.8; không viết `.spec.ts`, không đổi backend/DB/API |

## 1. Hiện tượng và hệ quả

Trên `/apps/workflow`, banner lỗi (error banner `role="alert"`) và banner thành công (`role="status"`) có nút đóng được render bằng `<button type="button" class="underline" ...>{{ 'COMMON_CLOSE' | translate }}</button>`:

- `plugins/workflow/web/src/app/workflow-screen.component.html:85` — `<button type="button" class="underline" (click)="error.set('')">{{ 'COMMON_CLOSE' | translate }}</button>`
- `plugins/workflow/web/src/app/workflow-screen.component.html:94` — `<button type="button" class="underline" (click)="success.set('')">{{ 'COMMON_CLOSE' | translate }}</button>`

Hệ quả đo thật ở mobile `390×844` sau khi test fallback 403 `WORKFLOW_SCOPE_FORBIDDEN` (error banner hiển thị i18n `Bạn không có quyền xem toàn bộ công việc.`):
- Nút đóng có nhãn `Đóng (Esc)`, `class="underline"`, **`id=null`**, kích thước thực tế **52×15 px** → vùng chạm nhỏ hơn nhiều so với mức tối thiểu **40×40 px** của mobile.
- `touchAudit` trên màn: `touch=54` phần tử kiểm / `bad=1` (chính nút đóng banner).
- Check browser `R12.i18n.scope-forbidden.fallback-mobile-layout` **Fail**: `overflow=0 h1=1 touch=54/bad=1` (các check cùng luồng Pass: `allResp=403`, `mineBefore=1`, `mineAfter=2`, `lastMine=200`, banner i18n đúng, task list khôi phục, 0 raw key, 0 app `console.error`, overflow 0, 1 `<h1>`).

Banner thành công dùng cùng markup `<button type="button" class="underline" ...>` tại dòng 94 (không `id`, không padding/min-height) nên cùng nguyên nhân và cùng khuyết tật; QA chưa đo riêng success banner trong browser ở lượt r7 (quan sát source-level).

Đây là phần còn thiếu của yêu cầu UI/UX: phần tử tương tác thuộc luồng nghiệp vụ phải có `id` ổn định (`<module>-<screen>-<element>[-<key>]`) để QA/automation chọn bằng `#id` thay vì text/class; và control mobile phải ≥ 40 px (control desktop 32±1 px). Không rò dữ liệu, không sai server gate, không chặn nghiệp vụ — nhưng là defect UI thật, buộc retest vòng 7 ghi nhận thêm bug mới ngoài `BUG-838`/`BUG-839` đã Verified.

## 2. Tái hiện

1. Đăng nhập `qa-s14-admin@example.com` (`TENANT_ADMIN`) trên Playwright mobile `390×844` (isMobile/hasTouch/deviceScaleFactor 3), mở `/apps/workflow`, chờ inbox `scope=MINE` tải xong (`mineBefore=1`).
2. Intercept `GET /api/v1/workflow/tasks/inbox?scope=ALL` trả HTTP 403 đúng contract `WORKFLOW_SCOPE_FORBIDDEN` (đã kiểm thêm luồng API thật 403 khi quyền `workflow:instance:read` bị thu hồi trên role tạm — `R12.real403.*` desktop Pass layout; khuyết tật đo được ở luồng mock mobile).
3. Click `#workflow-screen-btn-4` ("Tất cả").
4. Quan sát banner lỗi: `role="alert"`, text `Bạn không có quyền xem toàn bộ công việc.` + nút `Đóng (Esc)` `class="underline"` không `id`; `getBoundingClientRect()` = 52×15 px; `touchAudit` báo 1 phần tử `< 40px` (chính nút này).
5. Kiểm source: dòng 85 (error banner) và dòng 94 (success banner) đều không có `id`, không có padding/min-height; nút đóng success banner cùng pattern.

## 3. Actual và expected

- **Actual:** nút đóng trong banner lỗi/thành công của `/apps/workflow` là text-link `class="underline"` 52×15 px tại mobile `390×844` (touch target < 40 px), `id=null`; `touchAudit=54/1 bad`; check `R12.i18n.scope-forbidden.fallback-mobile-layout` Fail.
- **Expected:** nút đóng banner có vùng chạm ≥ 40×40 px trên mobile (padding/min-height/tối thiểu `min-h-10 min-w-10` hoặc tương đương; giữ control desktop 32±1 px nếu có style riêng cho desktop) và có `id` ổn định duy nhất theo khuôn mẫu `<module>-<screen>-<element>` (ví dụ `workflow-screen-btn-close-error`, `workflow-screen-btn-close-success`) để QA/automation chọn bằng `#id`; 0 raw key, 0 app `console.error`, overflow 0, 1 `<h1>`, hành vi `error.set('')`/`success.set('')` giữ nguyên.

## 4. Sửa và re-test

| Lần / baseline / môi trường / lệnh-bước | Actual / expected | Kết quả | Evidence / QA / ngày |
| :--- | :--- | :--- | :--- |
| Phát hiện — QA retest vòng 7 trên baseline `1a831c67e7db6ae6f899603d99ca634c3085ad36`, image backend `801d7391a029` / web `2c16545223f1`, token `c7c511cb9cb9192e`, Playwright mobile `390×844` tenant `qa-s14-crm`; script `.tmp/qa-s14-r7/browser-r7.mjs` (mock/real 403 `WORKFLOW_SCOPE_FORBIDDEN`) + `.tmp/qa-s14-r7/probe-touch-mobile.mjs` | Error banner 403 fallback mobile: nút `Đóng (Esc)` `class="underline"`, `id=null`, rect `52×15` px; `R12.i18n.scope-forbidden.fallback-mobile-layout` Fail `overflow=0 h1=1 touch=54/bad=1`; các check cùng luồng Pass (reset `MINE` + reload 200, i18n vi đúng, task list khôi phục, 0 raw key, 0 app console.error) | **Open — Medium** (mới r7; QA không sign-off r7) | `results-browser.json` (1 Fail), ảnh `r7-24-scope-forbidden-fallback-mobile.png`, §4.19 R-14; QA 2026-12-28 |
| PM dispatch — 2026-12-28 (sau khi QA tạo #206): `TASK-822` / GitHub #207 giao `sdlc-developer` | Thêm `id` ổn định + touch target ≥40×40px mobile cho 2 nút đóng banner (error dòng 85, success dòng 94); build `workflow-plugin` + Playwright local harness; không đổi backend/API/DB | **In Progress** — Dev bắt đầu sửa `workflow-screen.component.html` trong working tree (mtime 2026-12-28 13:22 +07), **chưa build/deploy/commit**; ngoài baseline `1a831c67` đã test r7 | `TASK-822`, GitHub #207; §4.19 R-14 ghi baseline `1a831c67` |
| Fix Dev — 2026-12-28, baseline `1a831c67e7db6ae6f899603d99ca634c3085ad36` + working tree (chưa commit/push), `plugins/workflow/web/src/app/workflow-screen.component.html`; local bundle build `src/frontend/web/dist/modules/workflow` + Playwright harness `.tmp/dev-822-verify/verify.mjs` (mock 403 `WORKFLOW_SCOPE_FORBIDDEN` như r7 + mock action APPROVE để bật success banner), vi/en desktop `1440×1000` + vi mobile `390×844` isMobile/hasTouch/dpr3 | 2 nút đóng banner có `id` ổn định `workflow-screen-btn-close-error` / `workflow-screen-btn-close-success` (banner `workflow-screen-banner-error` / `workflow-screen-banner-success`); class `inline-flex min-h-10 min-w-10 shrink-0 items-center justify-center px-2 underline sm:min-h-8 sm:min-w-8`: mobile đo `68×40 px` (≥40×40), desktop `68×32 px` (en `67×32 px`, 32±1); click gọi `error.set('')`/`success.set('')` xóa banner; giữ i18n `COMMON_CLOSE` vi/en, 0 raw key, 0 app `console.error`/pageerror, overflow 0, 1 `<h1>`, `touchAudit` mobile `bad=0` | **Fixed — chờ QA retest** (Dev) | `ng build workflow-plugin` exit 0; `npm run i18n:check` exit 0; `npm run audit:shared-ids` exit 0; harness **59/59 PASS** (log `.tmp/dev-822-verify/verify.log`, results `.tmp/dev-822-verify/results.json`); chưa rebuild container web, chưa browser trên stack thật; `sdlc-developer` / 2026-12-28 |
| Đề xuất retest — QA `sdlc-qa` vòng 8 sau khi Dev hoàn tất + rebuild/deploy | Desktop+mobile (mock 403, real 403, success banner): `#workflow-screen-btn-close-error`/`#workflow-screen-btn-close-success` chọn được bằng `#id`, rect mobile ≥40×40, `touchAudit` 0 bad, đóng banner xóa alert, overflow 0, 1 `<h1>`, 0 raw key/console.error | **Open** — chờ baseline mới | GitHub #206/#207 |

## 5. Bàn giao / liên kết

- **Owner đề xuất:** `sdlc-developer` (UI `plugins/workflow/web/src/app/workflow-screen.component.html`); **QA:** `sdlc-qa` retest khi có baseline mới; **PM:** quyết định dispatch fix hay defer (Medium).
- **Ghi chú:** QA không sửa code sản phẩm; kiểm chứng r7 đã xác nhận `BUG-838`/`BUG-839` Verified, các chức năng fallback 403 Pass — chỉ còn khuyết tật touch target + stable ID của nút đóng banner này.
- **Dev fix 2026-12-28:** đã sửa `plugins/workflow/web/src/app/workflow-screen.component.html` (chi tiết §4, `TASK-822`); local build + harness pass; chờ QA retest vòng 8 trên web image rebuild từ working tree/commit chứa fix; GitHub #206 giữ mở.
- **Liên kết:** [`TR-S14-001`](../08_testing/01_TR-S14-001_crm_module_acceptance.md) 1.8 (§4.19 R-14); [`BUG-839`](./BUG-839_workflow_inbox_403_generic_message_no_mine_fallback.md); [`BUG-834`](./BUG-834_workflow_inbox_scope_all_role_holder.md); [`TASK-821`](./TASK-821_fix_qa_retest_round5_iam_role_and_inbox_403.md); [`TR-S14-001`](../08_testing/01_TR-S14-001_crm_module_acceptance.md) 1.7.
