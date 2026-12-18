# [BUG-702] Màn hình org-structure và in-app-notification thiếu `id` ổn định trên các control tương tác (tab, cây, Sửa/Xóa, mở/đánh dấu thông báo)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-702 / Bug / Sprint 22 — `sprint_22_modular_monolith` |
| Severity / trạng thái | **Medium** / **Verified/Done (QA retest Pass tại TR-S22-001 1.1, 2026-12-17)** — QA retest Pass phần lỗi gốc; caveat theo dõi ở bug mới liên quan |
| Reporter / owner đề xuất | `sdlc-qa` (TR-S22-001 1.0) / `sdlc-developer` — Module UI teams (`plugins/organization/web`, `plugins/in-app-notification/web`) |
| AC / dependency | AC-S22-05 — [CONF-S22-001](../04_confirmation/01_CONF-S22-001_sprint_22_scope_and_ac.md); [TR-S22-001](../08_testing/02_TR-S22-001_modular_monolith_acceptance.md); [TASK-697](TASK-697_W10_monolith_tests_arch_static_qa_handoff.md) |
| Component / write scope đề xuất | Module UIs — Stable Element ID Invariant (UI/UX Standards §8) — QA chỉ đọc, không sửa code |
| Baseline | Branch `feat/sprint-13-plugin-inventory`, HEAD `453e9017` + working tree Sprint 13 + Sprint 22 W1–W10 (uncommitted; QA không commit/push) |
| Môi trường | Windows 10, JDK 21 / Quarkus `quarkus-run.jar` `:8090`, PostgreSQL 16 `openerp-postgres-primary` DB `openerp_qa_s22`, Redis `openerp-redis`, web dist `src/frontend/web/dist/web/browser` qua nginx `:4200`, Playwright Chromium Desktop `1440x1000` / Mobile `390x844` |

## 1. Hiện tượng và bằng chứng

Probe DOM trên `/settings/apps/org-structure`: 19 button tương tác hiển thị đều có `id=null` (tab “Sơ Đồ Cơ Cấu Tổ Chức”/“Thành Viên & Quản Lý Trực Tiếp”/“Phân Công Quản Lý Chi Nhánh”, “Danh sách thụt lề”/“Sơ đồ cây”, “Mở rộng tất cả”/“Thu gọn tất cả”, nút cây +/−, “Sửa”, “Xóa”). Trên `/settings/apps/in-app-notification`: nút tiêu đề thông báo “Thông báo QA S22” (×3) và “Đánh dấu đã đọc” (×3) có `id=null`; chỉ các nút header mới có `#in-app-notification-notification-screen-btn-*`.

Bằng chứng: [bug-702-module-ui-missing-stable-ids.log](../08_testing/evidence/s22-qa-2026-12-17/bug-702-module-ui-missing-stable-ids.log) · [f06-org-structure-desktop.png](../08_testing/evidence/s22-qa-2026-12-17/f06-org-structure-desktop.png) · [f06-org-structure-mobile.png](../08_testing/evidence/s22-qa-2026-12-17/f06-org-structure-mobile.png) · [f06-in-app-notification-desktop.png](../08_testing/evidence/s22-qa-2026-12-17/f06-in-app-notification-desktop.png) · [f06-in-app-notification-mobile.png](../08_testing/evidence/s22-qa-2026-12-17/f06-in-app-notification-mobile.png).

## 2. Các bước tái hiện

1. Đăng nhập, mở `/settings/apps/org-structure` (Desktop hoặc Mobile), chờ màn hình render; query trong `main` các button/select/a/[role=tab] hiển thị và kiểm tra thuộc tính `id` → 19/19 button null.
2. Mở `/settings/apps/in-app-notification`; kiểm tra các nút trong bảng thông báo (tiêu đề + “Đánh dấu đã đọc”) → 6 control id=null.
3. Đối chiếu UI/UX Standards §8: mọi phần tử tương tác/dữ liệu phải có `id` ổn định ASCII kebab-case `<plugin|module>-<screen>-<element>[-<key>]`; QA không thể dùng selector `#id` làm selector chính cho các luồng org/notification.

## 3. Expected / Actual

- **Expected:** Mọi control tương tác (tab, nút cây, Sửa/Xóa, nút mở/đánh dấu thông báo, checkbox…) có `id` ổn định duy nhất theo khuôn mẫu; script QA chọn được bằng `#id` không dựa text/class.
- **Actual:** Nhiều control chính của org-structure và in-app-notification không có `id`; QA phải dùng text/role tạm thời hoặc không thể tự động hóa luồng theo chuẩn.

## 4. Hệ quả và hướng xử lý đề xuất

- **Hệ quả:** Vi phạm Stable Element ID Invariant (AC-S22-05/09); chặn tự động hóa E2E các thao tác org/notification bằng `#id`; các control khác vẫn dùng được bằng tay nên Medium.
- **Đề xuất:** Bổ sung `id` ổn định kebab-case cho toàn bộ control tương tác của 2 module (dùng input `buttonId`/`hostId` của shared component nếu có), đảm bảo forward xuống đúng phần tử native; rà soát thêm các module khác theo §8.
- **QA/PM gate:** QA không tự sửa code/không tự đóng bug; chuyển PM giao owner, sau khi fix phải retest trên đúng baseline và cập nhật cùng TR-S22-001 (giữ lịch sử Fail cũ).

## 5. Fix

> Trạng thái fix: **In Review** — Developer đã triển khai và kiểm chứng cục bộ; chờ QA retest và cập nhật TR-S22-001. Bug chưa được đóng/Verified.

### 5.1 Nguyên nhân gốc

Nhiều control tương tác trong màn hình org-structure và in-app-notification không có thuộc tính `id`, vi phạm Stable Element ID Invariant (UI/UX Standards §8), khiến QA/script không thể chọn ổn định.

### 5.2 Thay đổi đã thực hiện

- `plugins/organization/web/src/app/org-screen.component.html`: tab ids `organization-org-screen-tab-structure`, `organization-org-screen-tab-members`, `organization-org-screen-tab-branch-access`.
- `org-structure.component.html`: ids cho nút đóng lỗi/thành công, chuyển view list/graph, expand-all, collapse-all, retry departments/branches, tree toggle/node, tree branch edit/delete, tree department add-child/edit/delete, clear selection, branch row edit/delete (`organization-org-structure-*`).
- `org-members.component.html`, `org-branch-access.component.html`: thêm id cho nút sửa/xóa từng dòng (`organization-org-members-row-...-edit/delete`, `organization-org-branch-access-row-...-edit/delete`).
- `department-graph-canvas.component.html`: ids zoom-out/zoom-in/reset/fit (`organization-department-graph-*`).
- `plugins/in-app-notification/web/src/app/notification-screen.component.html`: id nút tiêu đề item (`in-app-notification-notification-screen-item-<id>-title`), đánh dấu đã đọc (`...-mark-read`).
- `notification-bell.component.html`: ids toggle, retry, item, link, mark-all-read (`in-app-notification-notification-bell-*`).

### 5.3 Kiểm chứng

- Build frontend: `npm --prefix src/frontend/web run build -- --configuration production` → exit 0 (chỉ còn cảnh báo budget bundle sẵn có 886.02 kB > 800 kB); `node scripts/build-web-sme.mjs` → exit 0 (10 module bundle + dist web, 270.1s).
- `node scripts/check-i18n-parity.mjs` → exit 0; các key form mới hiện diện đủ 14 locale (kiểm tra riêng file JSON).
- Static scan file frontend đã sửa: không `console.error`, không native `fetch(`, không emoji, không tạo `.spec.ts`.
- Chưa chạy Playwright smoke trong môi trường fix; QA retest giao diện trên baseline mới theo TR-S22-001.
- Rà soát template: các id theo khuôn mẫu `<plugin>-<screen>-<element>[-<key>]`, ASCII kebab-case, dùng id theo dữ liệu (không dùng text hiển thị làm selector), không trùng với id tĩnh trong cùng màn hình.

### 5.4 Ghi chú bàn giao

- Chưa chạy lại Playwright kiểm tra selector trong môi trường fix; QA retest xác nhận chọn được các control bằng `#id` ổn định trên Desktop + Mobile.

## 6. QA retest TR-S22-001 1.1 (2026-12-17) — Pass / Verified/Done

**Baseline retest:** branch `feat/sprint-13-plugin-inventory`, HEAD `453e9017` + working tree fix round (uncommitted), QA backend jar `:8090` + PostgreSQL `openerp_qa_s22` + Redis + web dist same-origin `:4200`; tenant `qa-s22-demo` seed qua API chính thức (`scripts/qa/s22-api-seed.mjs` 53 Pass/0 Fail/7 Info). Kết quả tổng: API 54 Pass/2 Fail (2 Fail do BUG-704), Browser 30 Pass/1 Fail (1 Fail do BUG-705). Chi tiết TR-S22-001 1.1.

- **Org-structure (`F06-702-org`):** Pass — 18/18 control tương tác có `id` ổn định, 0 thiếu, 0 trùng; thao tác thật bằng `#id` hoạt động (nút zoom graph, `#organization-org-structure-branch-row-edit-a6c38f17-…` mở drawer sửa). Ảnh [retest-f06-org-structure-desktop.png](../08_testing/evidence/s22-qa-2026-12-17/retest/retest-f06-org-structure-desktop.png), [retest-f06-org-structure-deeplink-desktop.png](../08_testing/evidence/s22-qa-2026-12-17/retest/retest-f06-org-structure-deeplink-desktop.png).
- **In-app-notification (`F06-702-notif`):** Pass — 5/5 control có `id`, 0 thiếu, 0 trùng; bấm mark-read bằng `#in-app-notification-notification-screen-item-cbdcafff-…-mark-read` trả 200, trạng thái đọc cập nhật. Ảnh [retest-f06-in-app-notification-desktop.png](../08_testing/evidence/s22-qa-2026-12-17/retest/retest-f06-in-app-notification-desktop.png), [retest-f06-in-app-notification-mobile.png](../08_testing/evidence/s22-qa-2026-12-17/retest/retest-f06-in-app-notification-mobile.png).
- **Rà soát bổ sung:** employee (shadow DOM) 15/15 control có `id`; **caveat** còn khoảng trống ngoài phạm vi BUG-702 ở workflow tab buttons (5/5 thiếu `id`) và form row buttons trùng id tĩnh `form-screen-btn-4/5/6` — tách bug mới [BUG-706](BUG-706_residual_stable_id_gaps.md) mức Low.
- **Kết luận:** lỗi thiếu stable ID trong module UI thuộc phạm vi BUG-702 đã hết — **Verified/Done**; phần còn lại theo dõi tại BUG-706.

## 7. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-17 | QA tạo bug từ kết quả chạy thật TR-S22-001 1.0; trạng thái Open | QA run 2026-12-17; evidence `../08_testing/evidence/s22-qa-2026-12-17/` |
| 0.2 | 2026-12-17 | Developer fix theo work order PM; thêm mục 5 Fix, chuyển trạng thái **In Review** (chờ QA retest) | Developer fix Sprint 22 — xem mục 5 |
| 0.3 | 2026-12-17 | QA retest trên baseline fix (TR-S22-001 1.1): Pass phần lỗi gốc — chuyển trạng thái **Verified/Done** (PM tự quyết đóng item) | QA retest 2026-12-17; TR-S22-001 1.1; evidence `../08_testing/evidence/s22-qa-2026-12-17/retest/` |
