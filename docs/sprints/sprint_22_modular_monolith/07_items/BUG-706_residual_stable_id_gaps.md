# [BUG-706] Còn khoảng trống Stable Element ID ngoài phạm vi BUG-702/703: nút menu mobile không có `id`, tab workflow không có `id`, nút hành động bảng form trùng `id` giữa các dòng

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-706 / Bug / Sprint 22 — `sprint_22_modular_monolith` |
| Severity / trạng thái | **Low** / **Verified/Done (QA retest Pass tại TR-S22-001 1.2, 2026-12-18)** — QA retest Pass 4 hạng mục trong phạm vi BUG-706 trên web dist fix vòng 2; id trùng giữa các dòng bảng Lượt chạy workflow (ngoài phạm vi bug này) theo dõi ở bug mới [BUG-712](BUG-712_workflow_run_rows_duplicate_ids.md) (Low) |
| Reporter / owner đề xuất | `sdlc-qa` (TR-S22-001 1.1) / `sdlc-developer` — Core Web layout/topbar (mobile menu), module web `workflow` (tab buttons), `form` (row action buttons) |
| AC / dependency | AC-S22-05 (stable element ID invariant, table/data-view standards); [CONF-S22-001](../04_confirmation/01_CONF-S22-001_sprint_22_scope_and_ac.md); [TR-S22-001](../08_testing/02_TR-S22-001_modular_monolith_acceptance.md); [BUG-702](BUG-702_module_ui_missing_stable_ids.md); [BUG-703](BUG-703_user_menu_switchers_missing_stable_ids.md) |
| Component / write scope đề xuất | `src/frontend/web` topbar/mobile nav drawer + `plugins/workflow/web` tab strip + `plugins/form/web` (hoặc shared table row action id generator) — QA chỉ đọc, không sửa code |
| Baseline | Branch `feat/sprint-13-plugin-inventory`, HEAD `453e9017` + working tree Sprint 13 + Sprint 22 W1–W10 + fix round BUG-689…703 (uncommitted; QA không commit/push) |
| Môi trường | Windows 10, JDK 21 / Quarkus `quarkus-run.jar` `:8090`, PostgreSQL 16 `openerp-postgres-primary` DB `openerp_qa_s22`, Redis `openerp-redis`, web dist `src/frontend/web/dist/web/browser` qua nginx `:4200`, Playwright Chromium Desktop `1440x1000` / Mobile `390x844` (isMobile, hasTouch, DSF 3), tài khoản `TENANT_ADMIN` tenant `qa-s22-demo` |

## 1. Hiện tượng và bằng chứng

Sau khi BUG-702/703 được fix (các control đã kiểm có `id` ổn định), QA rà soát DOM thêm các phần tử tương tác trong luồng đã dùng và ghi nhận các khoảng trống còn lại:

1. **Nút hamburger topbar mobile** (390×844) `button[aria-controls="mobile-nav-drawer"]` (aria-label `Menu`, 40×40) có `id=null`. QA phải chọn fallback bằng `aria-controls`. (Các control theme/language/close trong drawer đã có `id`: `#mobile-nav-drawer-panel-close`, `#core-mobile-nav-language`, `#core-mobile-nav-theme-mode-*`, ...).
2. **5 link điều hướng trong mobile nav drawer** (`Bảng điều khiển`, `Hồ sơ cá nhân`, `Bảo mật & 2FA`, `Phiên đăng nhập`, `Đăng xuất`) có `id=null`; nút `Đăng xuất` trong drawer không có `id`.
3. **Tab navigation của module workflow** (`/settings/apps/workflow`, `op-workflow-app nav button`): cả 5/5 nút (`Việc của tôi`, `Luồng`, `Thiết kế`, `Lượt chạy`, `Báo cáo`) có `id=null`; QA phải chọn tab bằng text (`hasText: 'Lượt chạy'`).
4. **Nút hành động theo dòng trong bảng form** (`/settings/apps/form`): `#form-screen-btn-4` (Mở) ×5, `#form-screen-btn-5` (Câu trả lời) ×5, `#form-screen-btn-6` (Sửa) ×5 — cùng một `id` được lặp lại cho mọi dòng (5 form), vi phạm tính duy nhất của `id`; QA phải scope selector theo dòng (`tr` chứa slug) thay vì chọn trực tiếp bằng `#id`.
5. **Đã kiểm tra và không phải lỗi:** module employee render trong shadow DOM (`#employee-screen-root`), 15/15 control hiển thị có `id` ổn định (`employee-export`, `employee-create`, `employee-tab-*`, `employee-list-row-edit-<uuid>`, ...), 0 trùng.

Bằng chứng: [bug-706-residual-stable-id-gaps.log](../08_testing/evidence/s22-qa-2026-12-17/retest/bug-706-residual-stable-id-gaps.log) · [retest-f06-workflow-desktop.png](../08_testing/evidence/s22-qa-2026-12-17/retest/retest-f06-workflow-desktop.png) · [retest-f06-form-desktop.png](../08_testing/evidence/s22-qa-2026-12-17/retest/retest-f06-form-desktop.png) · [retest-f16-mobile-nav-drawer-mobile.png](../08_testing/evidence/s22-qa-2026-12-17/retest/retest-f16-mobile-nav-drawer-mobile.png) · [qa-retest-browser.log](../08_testing/evidence/s22-qa-2026-12-17/retest/qa-retest-browser.log) (bước `F06-691-1`, `F16-703-mobile-nav`).

## 2. Các bước tái hiện

1. Chạy backend `:8090` + web dist same-origin `:4200`; đăng nhập `TENANT_ADMIN` tenant `qa-s22-demo`.
2. Desktop 1440×1000: mở `/settings/apps/workflow`, chờ `op-workflow-app`; đọc `id` của 5 nút trong `op-workflow-app nav button` → cả 5 đều `null`.
3. Desktop: mở `/settings/apps/form`, chờ `op-form-app`; đếm nút `button[id^="form-screen-"]` → `form-screen-btn-4/5/6` mỗi id xuất hiện 5 lần (tương ứng 5 dòng form).
4. Mobile 390×844: mở `/settings/modules`, tìm `button[aria-controls="mobile-nav-drawer"]` → `id=null`; bấm mở drawer, kiểm tra 5 link điều hướng/Đăng xuất → `id=null`, các control theme/language thì có `id`.
5. Chạy `node scripts/qa/s22-retest-bug706-ids.mjs` để lặp lại audit (log trong mục 1).

## 3. Expected / Actual

- **Expected:** Mọi phần tử tương tác thuộc luồng nghiệp vụ có `id` ổn định, duy nhất, ASCII `kebab-case` theo khuôn mẫu `<plugin|module>-<screen>-<element>[-<key>]`, không dùng text/class làm selector chính; nút hamburger mobile có `id` (ví dụ `core-topbar-mobile-menu-btn`), link trong drawer có `id`, tab workflow có `id` theo tab (ví dụ `workflow-screen-tab-runs`), nút hành động theo dòng form có `id` duy nhất gắn key dòng (ví dụ `form-screen-row-<id>-responses`) không trùng giữa các dòng.
- **Actual:** Hamburger mobile và 5 link/đăng xuất trong drawer không có `id`; 5/5 tab workflow không có `id`; nút hành động bảng form dùng chung id tĩnh `form-screen-btn-4/5/6` lặp 5 lần mỗi id. Luồng vẫn thao tác được khi QA dùng selector text/dòng/aria-controls fallback nên severity Low (phần tử phụ/không chặn AC), nhưng vi phạm Stable Element ID Invariant và làm script QA dễ chọn sai dòng.

## 4. Hệ quả và hướng xử lý đề xuất

- **Hệ quả:** Script automation chọn bằng `#id` không định vị được nút menu mobile, tab workflow; `#form-screen-btn-5` chỉ trúng dòng đầu → thao tác trên dòng khác dễ sai; không chặn luồng nghiệp vụ (đã thao tác được bằng fallback trong retest 1.1).
- **Đề xuất:** Gán `id` ổn định cho nút hamburger topbar, các link/đăng xuất trong mobile nav drawer, các tab workflow (dùng `tab-strip`/shared component có input `id`), và sinh `id` row action theo khoá dòng (id bản ghi) cho bảng form thay cho id tĩnh dùng chung; rà soát tương tự các bảng module khác dùng chung mẫu `*-screen-btn-<n>`. Bổ sung kiểm tra DOM tự động không có `id` trùng và không thiếu `id` trên control tương tác trong các màn hình luồng chính.
- **QA/PM gate:** QA không sửa code, không tự đóng bug; chuyển PM giao `sdlc-developer`; sau khi fix cập nhật cùng TR-S22-001.

## 5. Fix vòng 2

> Trạng thái fix: **Resolved** — Developer đã sửa, rebuild web dist và kiểm chứng cục bộ; chờ QA retest xác nhận Verified/Done tại TR-S22-001 1.2. Bug chưa được đánh Verified/Closed.

### 5.1 Nguyên nhân gốc

- `src/frontend/shared/components/topbar/topbar.component.html`: nút hamburger mobile không khai báo `id` (chỉ có `aria-controls="mobile-nav-drawer"`).
- `src/frontend/shared/components/mobile-nav-drawer/mobile-nav-drawer.component.html`: 4 link điều hướng (`/dashboard`, `/account/detail`, `/account/security`, `/account/sessions`) và các link động/settings/platform không có `id`; nút Đăng xuất dùng `<app-sharp-button>` nhưng không truyền `buttonId` nên native `<button>` không có `id`.
- `plugins/workflow/web/src/app/workflow-screen.component.html`: vòng `@for (item of screenTabs)` render 5 nút tab không có `id`.
- `plugins/form/web/src/app/form-screen.component.html`: bảng danh sách form dùng `[buttonId]` tĩnh `'form-screen-btn-4'`, `'form-screen-btn-5'`, `'form-screen-btn-6'` cho mọi dòng; badge `'form-screen-badge-1'` và icon `'form-screen-icon-13'` cũng lặp theo dòng; ngoài ra thanh tab form và nút đóng lỗi/thành công chưa có `id`.

### 5.2 File đã sửa

- `src/frontend/shared/components/topbar/topbar.component.html`
- `src/frontend/shared/components/mobile-nav-drawer/mobile-nav-drawer.component.html`
- `src/frontend/shared/components/mobile-nav-drawer/mobile-nav-drawer.component.ts`
- `plugins/workflow/web/src/app/workflow-screen.component.html`
- `plugins/form/web/src/app/form-screen.component.html`

### 5.3 Thay đổi đã thực hiện

- Topbar: hamburger `id="core-topbar-mobile-menu-btn"` (giữ `aria-controls="mobile-nav-drawer"`, kích thước 40×40).
- Mobile nav drawer: `core-mobile-nav-dashboard`, `core-mobile-nav-profile`, `core-mobile-nav-security`, `core-mobile-nav-sessions`; link module động `[attr.id]="appNavId(app.route)"` (slug ASCII kebab-case `core-mobile-nav-app-*`); link settings/platform `core-mobile-nav-roles`, `core-mobile-nav-organization`, `core-mobile-nav-sample-records`, `core-mobile-nav-catalog`, `core-mobile-nav-modules`, `core-mobile-nav-platform-emergency`; nút Đăng xuất `buttonId="core-mobile-nav-logout"` forward xuống native button.
- Workflow tabs: `[attr.id]="'workflow-screen-tab-' + item.key"` → `workflow-screen-tab-inbox`, `workflow-screen-tab-flows`, `workflow-screen-tab-builder`, `workflow-screen-tab-runs`, `workflow-screen-tab-reports`.
- Form screen: tab `form-screen-tab-<key>` (`forms/builder/responses/summary`); nút đóng thông báo `form-screen-error-close`, `form-screen-success-close`; nút hành động theo dòng dùng khoá `form.id`: `form-screen-btn-open-<id>`, `form-screen-btn-responses-<id>`, `form-screen-btn-edit-<id>`; badge trạng thái `form-screen-badge-status-<id>`; icon sửa `form-screen-icon-edit-<id>` (loại bỏ id trùng `form-screen-icon-13` giữa các dòng).
- Không đổi hành vi hiển thị/i18n/Zero-Emoji/touch target mobile ≥40px; giữ nguyên các id tĩnh không trùng khác (`form-screen-btn-1/2/3`, `workflow-screen-btn-*` trong các khối chi tiết/bảng hiện có — không thuộc phạm vi bug này, tránh phá selector QA hiện hành).

### 5.4 Kiểm chứng

- `npm --prefix src/frontend/web run build -- --configuration production` → exit 0; `node scripts/build-web-sme.mjs` → exit 0 (10 module bundle).
- Static scan các file đã sửa: không thêm `console.error`, không native `fetch(`, không emoji mới, không `.spec.ts`. (Ghi nhận `workflow-screen.component.html` có ký tự `✓` pre-existing ở dòng 782 ngoài phạm vi sửa; không thay đổi.)
- Smoke thật trên `:4200` (web dist rebuild, backend `:8090`, Playwright Chromium Desktop 1440×1000 + Mobile 390×844; log tạm `.tmp/s22-fix2-smoke.log`):
  - Workflow `/settings/apps/workflow`: 5/5 tab có id `workflow-screen-tab-{inbox,flows,builder,runs,reports}`, duy nhất, bấm `#workflow-screen-tab-runs` điều hướng tab bình thường.
  - Form `/settings/apps/form`: `button[id^="form-screen-"]` **0 id trùng**; tab form `form-screen-tab-{forms,builder,responses,summary}` đủ 4 id; dòng form có đủ `form-screen-btn-open-<id>`, `form-screen-btn-responses-<id>`, `form-screen-btn-edit-<id>`; bấm `#form-screen-btn-responses-<id>` mở tab Câu trả lời thành công; audit toàn bộ `[id]` trong DOM form screen sau fix **0 trùng** (đã kiểm tra lại sau rebuild final, gồm `form-screen-icon-edit-<id>`).
  - Mobile 390×844 `/settings/modules`: hamburger `#core-topbar-mobile-menu-btn` (40×40) tồn tại; mở drawer: **0 control thiếu id, 0 id trùng**; có đủ `core-mobile-nav-dashboard/profile/security/sessions/logout`; bấm `#core-mobile-nav-dashboard` điều hướng `/dashboard`.
  - 0 application `console.error`, 0 pageerror (2 network log 404 dự kiến của kiểm tra public form nháp/slug không tồn tại).

### 5.5 Ghi chú bàn giao

- QA retest lại các selector `#id` mới ở Desktop + Mobile theo mục 5.4; lưu ý script QA cũ `scripts/qa/s22-retest-browser.mjs` dòng `row.locator('#form-screen-btn-5')` đang dùng id tĩnh trùng cũ — QA cập nhật sang `#form-screen-btn-responses-<formId>` khi retest TR-S22-001 1.2.
- Không sửa `V12*.sql`; không đổi contract API.

## 6. QA retest TR-S22-001 1.2 (2026-12-18) — Pass / Verified/Done

**Baseline retest:** branch `feat/sprint-13-plugin-inventory`, HEAD `453e9017` + working tree fix vòng 2 (uncommitted); web dist build lại sau fix phục vụ qua QA nginx tạm `http://localhost:8080`; backend container `openerp-qa-backend-s22` từ image `openerp/openerp-backend:sme-local` (QA harness `:8088`) + PostgreSQL/Redis thật; Playwright Chromium Desktop `1440×1000` + Mobile `390×844`; tenant `qa-s22-demo`. Chi tiết TR-S22-001 1.2 §12.

- **Hamburger mobile + mobile nav drawer (`B706-mobile-nav-drawer`, Mobile 390×844):** `#core-topbar-mobile-menu-btn` tồn tại, hiển thị, kích thước 40×40 (đạt ≥40px); drawer có **14 id** `core-mobile-nav-*` (dashboard/profile/security/sessions/app links/settings/logout), **0 missing id**, **0 id trùng**, chiều cao control nhỏ nhất 40px, `overflow=0`, 0 app `console.error`/pageerror. Ảnh: [retest2-bug706-mobile-nav-drawer-mobile.png](../08_testing/evidence/s22-qa-2026-12-18/retest2-bug706-mobile-nav-drawer-mobile.png).
- **Tab workflow (`B704-workflow-run-detail-desktop` + mobile):** 5/5 tab có đúng id `workflow-screen-tab-{inbox,flows,builder,runs,reports}`, duy nhất; bấm `#workflow-screen-tab-runs` chuyển tab và mở chi tiết lượt chạy hoạt động. **Ghi nhận ngoài phạm vi:** bảng dòng Lượt chạy vẫn lặp id `workflow-screen-btn-23`, `workflow-screen-badge-10`, `workflow-screen-badge-11` giữa 5 dòng → tách thành bug mới [BUG-712](BUG-712_workflow_run_rows_duplicate_ids.md) (Low), đúng như ghi chú developer giữ nguyên `workflow-screen-btn-*` hiện có.
- **Màn hình form (`B706-form-screen-ids-desktop`, Desktop 1440×1000):**
  - 4 tab `form-screen-tab-{forms,builder,responses,summary}` hiện diện;
  - 7 dòng form kiểm tra đủ **35 id hành động dòng** (`form-screen-btn-open-<id>`, `form-screen-btn-responses-<id>`, `form-screen-btn-edit-<id>` + badge/icon keyed), **0 id trùng** toàn màn hình;
  - nút đóng thông báo `form-screen-error-close` và `form-screen-success-close` có trong bundle dist (`modules/form/main.js` / host bundle).
  - Ảnh: [retest2-bug706-form-screen-desktop.png](../08_testing/evidence/s22-qa-2026-12-18/retest2-bug706-form-screen-desktop.png).
- **Bằng chứng log:** [qa-s22-retest2-browser.log](../08_testing/evidence/s22-qa-2026-12-18/qa-s22-retest2-browser.log) (12 Pass / 0 Fail; các bước `B706-*`, `B704-workflow-run-detail-*`).
- **Kết luận:** 4 hạng mục trong phạm vi BUG-706 (hamburger + link/logout drawer mobile, 5 tab workflow, tab/row-action/badge/icon/close form) đã Pass trên desktop + mobile — **Verified/Done** (QA chuyển trạng thái; PM quyết định đóng item). Khoảng trống id trùng giữa các dòng bảng Lượt chạy workflow được theo dõi riêng tại BUG-712 (Low).

## 7. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-17 | QA tạo bug từ audit DOM bổ sung trong retest TR-S22-001 1.1; trạng thái Open, severity Low | QA retest 2026-12-17; evidence `../08_testing/evidence/s22-qa-2026-12-17/retest/bug-706-residual-stable-id-gaps.log` |
| 0.3 | 2026-12-18 | Developer fix vòng 2 theo work order PM: thêm id hamburger/drawer link/logout, workflow tabs, form tabs/badge/row action/icon keyed, rebuild web dist; chuyển trạng thái **Resolved** (chờ QA retest TR-S22-001 1.2 xác nhận Verified/Done) | Developer fix vòng 2 — xem mục 5 |
| 0.4 | 2026-12-18 | QA retest trên baseline web dist fix vòng 2 tại TR-S22-001 1.2: hamburger `core-topbar-mobile-menu-btn` 40×40 + drawer 14 id 0 thiếu/0 trùng; 5 tab workflow + 4 tab form + 35 row action id 7 dòng 0 trùng + close button trong dist; mobile overflow 0 → chuyển trạng thái **Verified/Done** (PM tự quyết định đóng item); ghi nhận id trùng dòng bảng Lượt chạy workflow tại bug mới BUG-712 (Low) | QA retest 2026-12-18; TR-S22-001 1.2 §12; evidence `../08_testing/evidence/s22-qa-2026-12-18/` |
