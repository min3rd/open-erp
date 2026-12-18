# [BUG-703] Control chuyển theme/ngôn ngữ trong user menu (và mobile nav drawer) thiếu `id` ổn định

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-703 / Bug / Sprint 22 — `sprint_22_modular_monolith` |
| Severity / trạng thái | **Low** / **Verified/Done (QA retest Pass tại TR-S22-001 1.1, 2026-12-17)** — QA retest Pass phần lỗi gốc; caveat theo dõi ở bug mới liên quan |
| Reporter / owner đề xuất | `sdlc-qa` (TR-S22-001 1.0) / `sdlc-developer` — Shared UI (`ThemeSwitcherComponent`, `LanguageSwitcherComponent`) + Core Web (`user-menu`, `mobile-nav-drawer`) |
| AC / dependency | AC-S22-05, AC-S22-09 — [CONF-S22-001](../04_confirmation/01_CONF-S22-001_sprint_22_scope_and_ac.md); [TR-S22-001](../08_testing/02_TR-S22-001_modular_monolith_acceptance.md); [TASK-697](TASK-697_W10_monolith_tests_arch_static_qa_handoff.md) |
| Component / write scope đề xuất | Shared UI — theme/language switcher trong user menu — QA chỉ đọc, không sửa code |
| Baseline | Branch `feat/sprint-13-plugin-inventory`, HEAD `453e9017` + working tree Sprint 13 + Sprint 22 W1–W10 (uncommitted; QA không commit/push) |
| Môi trường | Windows 10, JDK 21 / Quarkus `quarkus-run.jar` `:8090`, PostgreSQL 16 `openerp-postgres-primary` DB `openerp_qa_s22`, Redis `openerp-redis`, web dist `src/frontend/web/dist/web/browser` qua nginx `:4200`, Playwright Chromium Desktop `1440x1000` / Mobile `390x844` |

## 1. Hiện tượng và bằng chứng

Mở `#core-user-menu-panel`: 3 nút mode theme (System/Light/Dark) có `id=null` (chỉ có `title`/text); 4 `<select>` (theme, shape, layout, language) có `id=null`. `user-menu.component.html` và `mobile-nav-drawer.component.html` nhúng `<app-theme-switcher />`/`<app-language-switcher />` không truyền `hostId`/`selectId`, nên template chỉ render `id` khi có input (`hostId() ? hostId()+'-theme' : null`).

Bằng chứng: [bug-703-user-menu-switchers-missing-stable-ids.log](../08_testing/evidence/s22-qa-2026-12-17/bug-703-user-menu-switchers-missing-stable-ids.log) · [f16-module-admin-en-desktop.png](../08_testing/evidence/s22-qa-2026-12-17/f16-module-admin-en-desktop.png) · [f16-module-admin-dark-desktop.png](../08_testing/evidence/s22-qa-2026-12-17/f16-module-admin-dark-desktop.png).

## 2. Các bước tái hiện

1. Mở Desktop `/settings/modules` (hoặc bất kỳ trang đã đăng nhập), bấm `#core-user-menu-btn` để mở `#core-user-menu-panel`.
2. Kiểm tra DOM trong panel: các nút chuyển mode System/Light/Dark có `id` rỗng; 4 select (theme/shape/layout/language) không có `id`.
3. Chức năng vẫn hoạt động: bấm nút title="Dark" → `document.documentElement.className` chứa `dark` (ảnh `f16-module-admin-dark-desktop.png`), nhưng QA không chọn được bằng `#id` theo chuẩn.

## 3. Expected / Actual

- **Expected:** Các control theme/ngôn ngữ trong user menu (và mobile nav drawer) có `id` ổn định, duy nhất, kebab-case (ví dụ `core-user-menu-theme-mode-dark`, `core-user-menu-language`), forward xuống đúng native element.
- **Actual:** Các control có `id=null`; script QA phải chọn bằng title/text tạm thời; vi phạm Stable Element ID Invariant ở control phụ.

## 4. Hệ quả và hướng xử lý đề xuất

- **Hệ quả:** Không chặn luồng nghiệp vụ chính (theme/i18n vẫn đổi được); ảnh hưởng tự động hóa kiểm thử AC-S22-05/09 (chuyển theme/ngôn ngữ bằng `#id`).
- **Đề xuất:** Truyền `hostId`/`selectId` ổn định khi nhúng switcher trong `user-menu` và `mobile-nav-drawer` (hoặc bắt buộc input và đặt mặc định id theo component); thêm kiểm tra selector `#id` trong flow QA i18n/theme.
- **QA/PM gate:** QA không tự sửa code/không tự đóng bug; chuyển PM giao owner, sau khi fix phải retest trên đúng baseline và cập nhật cùng TR-S22-001 (giữ lịch sử Fail cũ).

## 5. Fix

> Trạng thái fix: **In Review** — Developer đã triển khai và kiểm chứng cục bộ; chờ QA retest và cập nhật TR-S22-001. Bug chưa được đóng/Verified.

### 5.1 Nguyên nhân gốc

Shared `ThemeSwitcherComponent` chỉ sinh id khi có input `hostId`, còn `LanguageSwitcherComponent` chỉ dùng `selectId`; các call site trong `user-menu` và `mobile-nav-drawer` không truyền input nên native `<select>` theme/shape/layout/ngôn ngữ không có `id` ổn định.

### 5.2 Thay đổi đã thực hiện

- `src/frontend/shared/components/theme-switcher/theme-switcher.component.html`: thống nhất hậu tố id theo `hostId`: `<hostId>-select` (theme), `<hostId>-shape-select`, `<hostId>-layout-select`; các select đã có `max-sm:min-h-10`.
- `src/frontend/shared/components/user-menu/user-menu.component.html`: truyền `<app-theme-switcher [hostId]="'core-user-menu-theme'" />` và `<app-language-switcher [selectId]="'core-user-menu-language'" />`.
- `src/frontend/shared/components/mobile-nav-drawer/mobile-nav-drawer.component.html`: truyền `selectId 'core-mobile-nav-language'` và `hostId 'core-mobile-nav-theme'`.

### 5.3 Kiểm chứng

- Build frontend: `npm --prefix src/frontend/web run build -- --configuration production` → exit 0 (chỉ còn cảnh báo budget bundle sẵn có 886.02 kB > 800 kB); `node scripts/build-web-sme.mjs` → exit 0 (10 module bundle + dist web, 270.1s).
- `node scripts/check-i18n-parity.mjs` → exit 0; các key form mới hiện diện đủ 14 locale (kiểm tra riêng file JSON).
- Static scan file frontend đã sửa: không `console.error`, không native `fetch(`, không emoji, không tạo `.spec.ts`.
- Chưa chạy Playwright smoke trong môi trường fix; QA retest giao diện trên baseline mới theo TR-S22-001.
- Kiểm tra call site: mọi `<app-theme-switcher>`/`<app-language-switcher>` trong shared components đều truyền input id chuyên biệt; id sinh ra: `core-user-menu-theme-select`, `core-user-menu-theme-shape-select`, `core-user-menu-theme-layout-select`, `core-user-menu-language`, `core-mobile-nav-theme-select`, `core-mobile-nav-theme-shape-select`, `core-mobile-nav-theme-layout-select`, `core-mobile-nav-language`.

### 5.4 Ghi chú bàn giao

- Giữ input `selectId`/`hostId` của shared components, không thêm input tên `id`; không phá các call site hiện có.
- QA retest mở user menu Desktop và mobile nav drawer Mobile, xác nhận các control theme/shape/layout/ngôn ngữ có id như trên và đổi giá trị lưu đúng.

## 6. QA retest TR-S22-001 1.1 (2026-12-17) — Pass / Verified/Done

**Baseline retest:** branch `feat/sprint-13-plugin-inventory`, HEAD `453e9017` + working tree fix round (uncommitted), QA backend jar `:8090` + PostgreSQL `openerp_qa_s22` + Redis + web dist same-origin `:4200`; tenant `qa-s22-demo` seed qua API chính thức (`scripts/qa/s22-api-seed.mjs` 53 Pass/0 Fail/7 Info). Kết quả tổng: API 54 Pass/2 Fail (2 Fail do BUG-704), Browser 30 Pass/1 Fail (1 Fail do BUG-705). Chi tiết TR-S22-001 1.1.

- **User menu Desktop (`F16-703-desktop`):** Pass — 3 nút mode `#core-user-menu-theme-mode-system/light/dark`, các select `#core-user-menu-theme-select`, `#core-user-menu-theme-shape-select`, `#core-user-menu-theme-layout-select`, `#core-user-menu-language` có `id`; đổi dark/light bằng `#id` áp dụng đúng, đổi ngôn ngữ EN/vi bằng `#core-user-menu-language` hoạt động, 0 id trùng; đóng drawer bằng Escape. Ảnh: [retest-f16-user-menu-ids-desktop.png](../08_testing/evidence/s22-qa-2026-12-17/retest/retest-f16-user-menu-ids-desktop.png), [retest-f16-theme-dark-desktop.png](../08_testing/evidence/s22-qa-2026-12-17/retest/retest-f16-theme-dark-desktop.png), [retest-f16-module-admin-en-desktop.png](../08_testing/evidence/s22-qa-2026-12-17/retest/retest-f16-module-admin-en-desktop.png).
- **Mobile nav drawer (`F16-703-mobile-nav`):** Pass — panel/close/theme/language/shape/layout/mode-light/dark có `id` (`mobile-nav-drawer-panel-close`, `core-mobile-nav-language`, `core-mobile-nav-theme-mode-*`, …), đổi dark + ngôn ngữ bằng `#id` hoạt động, 0 id trùng. Ảnh: [retest-f16-mobile-nav-drawer-mobile.png](../08_testing/evidence/s22-qa-2026-12-17/retest/retest-f16-mobile-nav-drawer-mobile.png).
- **Caveat:** nút hamburger topbar mobile (`button[aria-controls="mobile-nav-drawer"]`) và 5 link/đăng xuất trong drawer vẫn chưa có `id`; tách bug mới [BUG-706](BUG-706_residual_stable_id_gaps.md) mức Low.
- **Kết luận:** các switcher theme/ngôn ngữ trong user menu và mobile nav drawer đã có stable ID và hoạt động — **Verified/Done**; phần hamburger/link drawer theo dõi tại BUG-706.

## 7. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-17 | QA tạo bug từ kết quả chạy thật TR-S22-001 1.0; trạng thái Open | QA run 2026-12-17; evidence `../08_testing/evidence/s22-qa-2026-12-17/` |
| 0.2 | 2026-12-17 | Developer fix theo work order PM; thêm mục 5 Fix, chuyển trạng thái **In Review** (chờ QA retest) | Developer fix Sprint 22 — xem mục 5 |
| 0.3 | 2026-12-17 | QA retest trên baseline fix (TR-S22-001 1.1): Pass phần lỗi gốc — chuyển trạng thái **Verified/Done** (PM tự quyết đóng item) | QA retest 2026-12-17; TR-S22-001 1.1; evidence `../08_testing/evidence/s22-qa-2026-12-17/retest/` |
