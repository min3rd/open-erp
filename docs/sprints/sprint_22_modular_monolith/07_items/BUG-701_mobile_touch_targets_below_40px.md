# [BUG-701] Màn hình module trên Mobile 390×844 có nhiều touch target < 40px (catalog 9, org-structure 19, in-app-notification 6)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-701 / Bug / Sprint 22 — `sprint_22_modular_monolith` |
| Severity / trạng thái | **Medium** / **Verified/Done (QA retest Pass tại TR-S22-001 1.1, 2026-12-17)** — QA retest Pass trên baseline fix; PM đối soát đóng item |
| Reporter / owner đề xuất | `sdlc-qa` (TR-S22-001 1.0) / `sdlc-developer` — Module UI teams (catalog, organization, in-app-notification) hoặc shared UI nếu dùng class chung |
| AC / dependency | AC-S22-05, AC-S22-09 — [CONF-S22-001](../04_confirmation/01_CONF-S22-001_sprint_22_scope_and_ac.md); [TR-S22-001](../08_testing/02_TR-S22-001_modular_monolith_acceptance.md); [TASK-697](TASK-697_W10_monolith_tests_arch_static_qa_handoff.md) |
| Component / write scope đề xuất | Module UIs — mobile 390×844 — QA chỉ đọc, không sửa code |
| Baseline | Branch `feat/sprint-13-plugin-inventory`, HEAD `453e9017` + working tree Sprint 13 + Sprint 22 W1–W10 (uncommitted; QA không commit/push) |
| Môi trường | Windows 10, JDK 21 / Quarkus `quarkus-run.jar` `:8090`, PostgreSQL 16 `openerp-postgres-primary` DB `openerp_qa_s22`, Redis `openerp-redis`, web dist `src/frontend/web/dist/web/browser` qua nginx `:4200`, Playwright Chromium Desktop `1440x1000` / Mobile `390x844` |

## 1. Hiện tượng và bằng chứng

Đo trên Chromium Mobile `390×844` (isMobile/hasTouch/DSF 3) các phần tử tương tác hiển thị trong `main`: catalog 9 phần tử <40px (các nút primary `catalog-admin-import-export` 128×25, `catalog-admin-type-create` 76×25, `catalog-admin-item-create` 95×25; row action “Thao tác khác” 16×20 ×6); org-structure 19 phần tử <40px (tab “Sơ Đồ Cơ Cấu Tổ Chức” 129×36, “Thành Viên & Quản Lý Trực Tiếp” 175×36, “Phân Công Quản Lý Chi Nhánh” 170×36; nút view “Danh sách thụt lề”/“Sơ đồ cây” 17-19px; “Mở rộng tất cả”/“Thu gọn tất cả” 19px; nút cây “−” 20×20; “Sửa”/“Xóa” 26-31×19); in-app-notification 6 phần tử <40px (tiêu đề “Thông báo QA S22” 102×16 ×3, “Đánh dấu đã đọc” 103×32 ×3).

Bằng chứng: [bug-701-mobile-touch-targets-below-40.log](../08_testing/evidence/s22-qa-2026-12-17/bug-701-mobile-touch-targets-below-40.log) · [f06-catalog-mobile.png](../08_testing/evidence/s22-qa-2026-12-17/f06-catalog-mobile.png) · [f06-org-structure-mobile.png](../08_testing/evidence/s22-qa-2026-12-17/f06-org-structure-mobile.png) · [f06-in-app-notification-mobile.png](../08_testing/evidence/s22-qa-2026-12-17/f06-in-app-notification-mobile.png).

## 2. Các bước tái hiện

1. Chạy Playwright Mobile `390×844` (`isMobile:true, hasTouch:true, deviceScaleFactor:3`), đăng nhập TENANT_ADMIN.
2. Lần lượt mở `/settings/apps/catalog`, `/settings/apps/org-structure`, `/settings/apps/in-app-notification`; chờ bundle render xong.
3. Đo boundingBox các button/select/a/[role=tab] hiển thị trong `main`: ghi nhận số phần tử có width<40 hoặc height<40 lần lượt 9, 19, 6 kèm kích thước như trên.
4. Đối chiếu tiêu chí AC-S22-05/AC-S22-09: Mobile 390×844 touch target ≥40px.

## 3. Expected / Actual

- **Expected:** Mọi phần tử tương tác trên Mobile 390×844 có kích thước chạm ≥ 40×40px (hoặc vùng chạm mở rộng tương đương), overflow ngang = 0, không console.error.
- **Actual:** Các nút primary/row action/tab trên 3 module có chiều cao 16-36px (có nút 16×20, 20×20, 26×19), khó chạm bằng ngón tay; vi phạm trực tiếp tiêu chí touch target ≥40px của AC-S22-05/09.

## 4. Hệ quả và hướng xử lý đề xuất

- **Hệ quả:** Người dùng mobile dễ chạm nhầm/không chạm được nút thao tác (đặc biệt “Thao tác khác” 16×20 và “Sửa/Xóa” 26×19); AC-S22-05 mobile touch target Fail. Các module khác đo được 0 phần tử <40px (trong light DOM) và overflow=0.
- **Đề xuất:** Áp dụng class tối thiểu `min-h-10 min-w-10`/vùng chạm 40px cho nút/tab/row action của catalog, org-structure, in-app-notification trên mobile (như chuẩn shared đã làm ở inventory); bổ sung kiểm tra touch target vào flow QA mobile cho cả 10 module.
- **QA/PM gate:** QA không tự sửa code/không tự đóng bug; chuyển PM giao owner, sau khi fix phải retest trên đúng baseline và cập nhật cùng TR-S22-001 (giữ lịch sử Fail cũ).

## 5. Fix

> Trạng thái fix: **In Review** — Developer đã triển khai và kiểm chứng cục bộ; chờ QA retest và cập nhật TR-S22-001. Bug chưa được đóng/Verified.

### 5.1 Nguyên nhân gốc

Nhiều button/tab/icon button trong template module catalog, organization, in-app-notification chỉ có kích thước theo nội dung (padding nhỏ) nên trên viewport Mobile 390x844 chiều cao/chiều rộng < 40px.

### 5.2 Thay đổi đã thực hiện

- `plugins/catalog/web/src/app/features/catalog/catalog-admin.component.html`: thêm `max-sm:min-h-10 max-sm:min-w-10` (kèm `inline-flex items-center justify-center` khi cần) cho các nút import/export, tạo type/item, đóng lỗi/thành công, xác nhận/hủy, retry, row action, tree node, group item.
- `plugins/organization/web/src/app/org-screen.component.html`, `org-structure.component.html`, `org-members.component.html`, `org-branch-access.component.html`, `department-graph-canvas.component.html`: thêm `max-sm:min-h-10 max-sm:min-w-10` cho tab, nút cây/phòng ban/chi nhánh, sửa/xóa, làm mới, expand/collapse, zoom controls.
- `plugins/in-app-notification/web/src/app/notification-screen.component.html`, `notification-bell.component.html`: thêm `max-sm:min-h-10 max-sm:min-w-10` cho nút tiêu đề item, đánh dấu đã đọc, mở/đóng bell, retry, link item, mark-all-read.

### 5.3 Kiểm chứng

- Build frontend: `npm --prefix src/frontend/web run build -- --configuration production` → exit 0 (chỉ còn cảnh báo budget bundle sẵn có 886.02 kB > 800 kB); `node scripts/build-web-sme.mjs` → exit 0 (10 module bundle + dist web, 270.1s).
- `node scripts/check-i18n-parity.mjs` → exit 0; các key form mới hiện diện đủ 14 locale (kiểm tra riêng file JSON).
- Static scan file frontend đã sửa: không `console.error`, không native `fetch(`, không emoji, không tạo `.spec.ts`.
- Chưa chạy Playwright smoke trong môi trường fix; QA retest giao diện trên baseline mới theo TR-S22-001.
- Kiểm tra tĩnh class responsive: breakpoint `max-sm:` (<640px) bao phủ viewport 390x844, không thay đổi kích thước desktop; các select/input đã có rule `min-height: 40px` toàn cục trong `src/frontend/web/src/styles.css`.

### 5.4 Ghi chú bàn giao

- Chưa đo lại bằng script DOM/Playwright trong môi trường fix; QA retest Mobile `390x844` xác nhận toàn bộ touch target >= 40px, overflow = 0.

## 6. QA retest TR-S22-001 1.1 (2026-12-17) — Pass / Verified/Done

**Baseline retest:** branch `feat/sprint-13-plugin-inventory`, HEAD `453e9017` + working tree fix round (uncommitted), QA backend jar `:8090` + PostgreSQL `openerp_qa_s22` + Redis + web dist same-origin `:4200`; tenant `qa-s22-demo` seed qua API chính thức (`scripts/qa/s22-api-seed.mjs` 53 Pass/0 Fail/7 Info). Kết quả tổng: API 54 Pass/2 Fail (2 Fail do BUG-704), Browser 30 Pass/1 Fail (1 Fail do BUG-705). Chi tiết TR-S22-001 1.1.

- **Mobile 390×844 (`F04-701-mobile`):** Pass cho toàn bộ module UI được phép hiển thị: `document.documentElement.scrollWidth <= window.innerWidth` (overflow=0) và 0 control dưới 40px trên 9 module — catalog (18 control), org-structure (21), employee (shadow DOM, 0 dưới 40), workflow (10), attendance (7), document-template (21), in-app-notification (3), office-webapp (6), inventory (22); `form` bị platform filter (không hiện trong nav mobile) và được kiểm riêng ở luồng public form. 0 `console.error` app, 0 5xx — [qa-retest-browser.log](../08_testing/evidence/s22-qa-2026-12-17/retest/qa-retest-browser.log).
- Ảnh minh họa mobile: [retest-f06-catalog-mobile.png](../08_testing/evidence/s22-qa-2026-12-17/retest/retest-f06-catalog-mobile.png), [retest-f06-org-structure-mobile.png](../08_testing/evidence/s22-qa-2026-12-17/retest/retest-f06-org-structure-mobile.png), [retest-f06-employee-mobile.png](../08_testing/evidence/s22-qa-2026-12-17/retest/retest-f06-employee-mobile.png), [retest-f06-in-app-notification-mobile.png](../08_testing/evidence/s22-qa-2026-12-17/retest/retest-f06-in-app-notification-mobile.png), [retest-f06-inventory-mobile.png](../08_testing/evidence/s22-qa-2026-12-17/retest/retest-f06-inventory-mobile.png).
- **Kết luận:** touch target ≥40px và overflow=0 đạt trên các module UI retest — **Verified/Done**.

## 7. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-17 | QA tạo bug từ kết quả chạy thật TR-S22-001 1.0; trạng thái Open | QA run 2026-12-17; evidence `../08_testing/evidence/s22-qa-2026-12-17/` |
| 0.2 | 2026-12-17 | Developer fix theo work order PM; thêm mục 5 Fix, chuyển trạng thái **In Review** (chờ QA retest) | Developer fix Sprint 22 — xem mục 5 |
| 0.3 | 2026-12-17 | QA retest trên baseline fix (TR-S22-001 1.1): Pass phần lỗi gốc — chuyển trạng thái **Verified/Done** (PM tự quyết đóng item) | QA retest 2026-12-17; TR-S22-001 1.1; evidence `../08_testing/evidence/s22-qa-2026-12-17/retest/` |
