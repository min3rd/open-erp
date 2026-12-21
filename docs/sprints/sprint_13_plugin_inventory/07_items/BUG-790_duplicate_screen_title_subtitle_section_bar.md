# [BUG-790] Title/subtitle lặp tới 4 lần ở đầu màn hình trên toàn bộ module + core settings

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-790 / Bug UI/UX toàn màn hình — header/title hierarchy / Sprint 13 — follow-up 4 (2026-12-21) |
| Severity / trạng thái | **High** / **Verified — Done** (2026-12-21; QA retest 8.8 trên bundle follow-up 4C — xem §7; đã QA Verified) |
| Reporter / owner-agent | Phản hồi trực tiếp Chủ dự án 2026-12-21 (*"tất cả các màn đều có 1 thiết kế rất ngu ngốc, nguyên dãy ở trên tận 4 lần title và subtitle có nội dung giống hệt nhau..."*); PM phân loại / `sdlc-architect` spec + `sdlc-developer` sửa; `sdlc-qa` kiểm chứng toàn bộ màn |
| AC / flow / mức | Bất biến UI/UX: mỗi màn chỉ 1 tiêu đề cấp trang rõ ràng, không lặp title/subtitle/section-bar; giữ nav/tab phân tầng, URL/F5/deep link, stable ID, i18n, high-density · **High** (ảnh hưởng toàn bộ màn hình, gây rối thị giác/nav) |
| Cập nhật / input version | 2026-12-21 / [TR-S13-001 8.5](../08_testing/01_TR-S13-001_inventory_acceptance.md) · [HANDOFF-S13-FOLLOWUP4-ARCH](./00_HANDOFF-S13-FOLLOWUP4-ARCH.md) · BUG-790 0.1 |
| depends_on / blocks / parent | độc lập với `BUG-791`/`BUG-792` nhưng dùng chung đợt follow-up 4; parent: [FEAT-86](./FEAT-86_inventory_feedback_2026_12_19_rework5.md) |

## 1. Hiện tượng (khảo sát Chủ dự án + coordinator)

- `plugins/inventory/web/src/app/components/inventory-data-view.component.html`: breadcrumb `PLUGIN_INVENTORY_TITLE` ("Quản lý kho") + `<h1>` title + subtitle (dòng 8–26) rồi **section-bar lặp lại y hệt subtitle** (dòng 98–104 khi không có stats); phía trên còn 5 tab module + sub-tab + tab view. Ví dụ SKU: "Danh mục" → "SKU & UoM" → "Quản lý kho" → "HÀNG HÓA LƯU KHO" → "Danh sách Hàng hóa lưu kho" → "DANH SÁCH HÀNG HÓA LƯU KHO"; Kho tương tự.
- `plugins/employee/web/src/app/employee-screen.component.html`: "KHÔNG GIAN NHÂN SỰ" + `<h1>Nhân sự</h1>` + subtitle "Danh sách nhân viên" + tab "Danh sách nhân viên" + section `PLUGIN_EMPLOYEE_LIST` + hint → 4 lần nội dung.
- `plugins/workflow/web/src/app/workflow-screen.component.html` (dòng 6–12), `plugins/form/web/src/app/form-screen.component.html` (dòng 6–12): workspace label + `<h1>` + subtitle + KPI + tabs lặp; `plugins/organization/web/src/app/org-screen.component.html` dòng 4 và `org-structure.component.html` dòng 3 cùng `<h1>{{ 'ORGANIZATION_STRUCTURE' | translate }}</h1>`; `org-screen` dòng 1 còn `overflow-hidden h-full` cần xem lại.
- `attendance` nhiều `<h1>`/heading lặp (dòng ~780, 1060, 1653, 2373, 2498, 2612, 2737, 3002, 3360…), `catalog-admin`, `document-template-app`, `notification-screen`, `office-webapp` (titlebar + panel headings) — rà toàn bộ.
- Core settings `src/frontend/web/src/app/features/settings/**` và `features/platform/**`: một số màn `<h1>` trùng heading nav/sidebar — rà toàn bộ.

## 2. Kết quả mong đợi

- Chuẩn hóa **1 mẫu Screen Header duy nhất** bằng component dùng chung `@shared/components/` (tên/API do Architect chốt trong `HANDOFF-S13-FOLLOWUP4-ARCH`/DES-UI addendum): mỗi màn chỉ **1 `<h1>`** title duy nhất; tối đa 1 dòng subtitle/mô tả ngắn hoặc icon info tooltip nghiệp vụ ngắn; **bỏ hoàn toàn** section-bar/subtitle lặp lại, bỏ breadcrumb/workspace-label trùng nav/title nếu không thêm ngữ cảnh.
- Giữ phân tầng điều hướng (module tabs/sub-tabs/tab con) rõ ràng, không lặp nội dung; giữ nguyên stable ID/route-driven state/URL/F5/deep link, 100% i18n, Zero-Emoji, high-density, không banner/subtitle dài; không phá test/QA script `#id`.
- Áp dụng cho **tất cả** màn 10 module + core settings/platform; QA matrix toàn màn đếm `<h1>`/title text trùng và chụp ảnh mới.
- Cập nhật `ui_ux_standards.md` (Screen Header Rule) + DES-UI addendum + developer guide/user guide theo phạm vi thay đổi.


## 3. Dev xử lý & kiểm chứng (2026-12-21)

- **Trạng thái:** Fixed — chờ QA retest (chưa QA Verified).
- **Giải pháp:** tạo shared `app-page-header` + `app-info-tooltip` (file `.html`/`.ts` riêng, export qua `@shared`); mỗi màn dùng 1 `<h1>`, tối đa 1 subtitle hoặc 1 info tooltip nghiệp vụ; bỏ workspace label/subtitle/section-bar/breadcrumb lặp.
- **Đã áp dụng:** toàn bộ màn core settings/platform/auth/dashboard/setup (gồm module-admin, platform-module-admin, tenant/user/admin/audit/health/notification settings/change-password, system settings, role matrix, sample records), inventory (home/list/data-view/policy/audit), employee, workflow, form, in-app-notification (screen + settings), organization, catalog-admin, attendance desktop, document-template registry.
- **Retired/migrated IDs:** giữ nguyên ID chính (`*-screen-root`, `*-screen-title`, `*-header`, filter/table IDs); bỏ icon/section-bar không còn dùng: `employee-screen-icon-1`, `workflow-screen-icon-1`, `workflow-screen-icon-2`, `form-screen-icon-1`, `form-screen-icon-2`, `inventory-policy-sticky-info` → đổi thành `inventory-policy-info` (nội dung nghiệp vụ).
- **Kiểm chứng:** `npm run web:build` EXIT 0; `npm run i18n:check` EXIT 0; static check 0 emoji, 0 `.spec.ts`, 0 inline template, 0 CSS `#id` mới; copy scan 0 hit. Danh sách màn/limitation chi tiết tại [HANDOFF-S13-FOLLOWUP4-DEV](./00_HANDOFF-S13-FOLLOWUP4-DEV.md).

## 4. Bổ sung follow-up 4B — hoàn tất phạm vi DES-UI-S13-004 §7 (2026-12-21)

- **Trạng thái:** giữ **Fixed — chờ QA retest** (chưa QA Verified).
- **Đã hoàn tất:** Attendance đủ 3 nhánh — desktop `app-page-header` (`attendance-screen-title`), mobile thêm `attendance-screen-mobile-title`, kiosk `attendance-screen-kiosk-title` và `attendance-screen-kiosk-denied-title` (mỗi trạng thái đúng 1 `<h1>`); Form `form-screen`/`form-fill` (3 `app-page-header` theo trạng thái loading/submitted/form; bỏ 2 `<h1>` static preview → H2); Document-template đủ 12 HTML (7 `app-page-header`: verify, batch-jobs, mail-log, output-history, settings, studio, template-registry); Workflow; Employee; Catalog; Organization; Core còn lại; Office-webapp thêm `office-webapp-title` cho start state và document state (mutually exclusive) + 55 panel heading chuyển `<h2>`.
- **Kiểm chứng:** static scan raw/h1 per module ghi tại [HANDOFF-S13-FOLLOWUP4-DEV](./00_HANDOFF-S13-FOLLOWUP4-DEV.md) 0.2 §4.6; QA kiểm runtime 1 `<h1>`/state trên từng màn (PageHeader/`<h1>` native), F5/Back/Forward và CSS shadow DOM.

## 5. QA retest 8.7 (2026-12-21) — **Fail (Reopened)**: còn 2 màn lặp title ↔ active tab

- **Baseline:** branch `feat/sprint-13-rework4-inventory`, HEAD `bbd537719d81b50a68de4eb83bb8dd563f85c012` + working tree follow-up 4 chưa commit; served build token `6382464525190145`; 4 container healthy; 0 write.
- **Matrix A (33 màn × 3 viewport = 99 dòng; 98 test được, 1 NA `form@390×844` do module desktop-only):** **93 Pass / 5 Fail**; h1 **98/98** đúng 1 `<h1>` visible có stable id; subtitle **98/98** ≤1 dòng; header info **98/98** ≤1; retired ID **98/98** (0 `*-breadcrumb`/`*-section-bar`/`*-sticky-info`; không còn `employee-screen-icon-1`, `workflow-screen-icon-1/2`, `form-screen-icon-1/2`, `inventory-policy-sticky-info`); overflow **98/98** = 0; lỗi **98/98** = 0 (employee `/api/v1/employee/me` 404 known pre-existing).
- **Fail — cặp text trùng title ↔ active tab còn lại:**
  1. **`inventory-lots`** (cả `1440×1000`, `840×700`, `390×844`): `<h1 id="inventory-lot-title">LÔ & SERIAL</h1>` trùng text chuẩn hóa với active group tab `#inventory-lot-tabs-group-lots` "Lô & serial" (cùng element bị đếm 2 lần active-tab/nav-active, đã gộp; cặp h1↔tab là thật). Ảnh `f01-matrix-ab/1440x1000/04-inventory-lots.png`, `840x700/04-inventory-lots.png`, `390x844/04-inventory-lots.png`.
  2. **`document-template`** (`1440×1000`, `840×700`): `<h1 id="doctpl-templates-title">KHO MẪU</h1>` trùng text với active shell tab `#doctpl-app-tab-templates` "Kho mẫu". Ảnh `f01-matrix-ab/1440x1000/20-document-template.png`, `840x700/20-document-template.png`.
- **Đề nghị Dev:** đổi nhãn 1 trong 2 phía (ví dụ group tab "Lô & serial" → "Lô" hoặc title khác; shell tab "Kho mẫu" giữ thì h1 đổi/ẩn khỏi vùng trùng — giữ điều hướng phân tầng & stable ID), sau đó QA chạy lại matrix A.
- **Ghi nhận khác:** `inventory-lots` tab "Lô"/"Serial" cùng cấp ổn (không trùng h1); `inventory-reports`/`core-system` chỉ đếm trùng cùng element (active-tab = nav-active) → không tính lỗi.
- **Evidence:** `08_testing/evidence/followup4-2026-12-21/data/matrix-ab.json` (rules/summary/duplicates), ảnh `f01-matrix-ab/**` (99 PNG: 33 ảnh × 3 viewport, trong đó 3 ảnh public-form chụp lại), `data/route-state.json` (F5/deep link giữ nguyên).

## 6. Dev xử lý 4C (2026-12-21) — Fixed — chờ QA retest

- **inventory-lots:** cập nhật `inventory.lot.title` vi = "Quản lý lô & serial" / en = "Lot & serial management" trong `plugins/inventory/web/src/i18n/{vi,en}.json`, sync `src/frontend/web/public/i18n-inventory/{vi,en}.json` và `plugins/inventory/src/main/resources/META-INF/resources/i18n/{vi,en}.json`; giữ nhãn group tab "Lô & serial"/"Lots & serials", sub-tab "Lô"/"Lots" và ID `inventory-lot-title`.
- **document-template:** cập nhật `doctpl.templates.page_title` vi = "Quản lý kho mẫu" / en = "Template library" trong `plugins/document-template/web/src/i18n/{vi,en}.json` + host `src/frontend/web/public/i18n/*.json` (13 locale); giữ tab `doctpl.tab.templates` ("Kho mẫu"/"Templates"), ID `doctpl-templates-title`, `doctpl-app-tab-templates`, `doctpl-templates-info`.
- **Kiểm chứng:** `npm run web:build` EXIT 0 (10 module); `npm run i18n:check` EXIT 0; copy scan BUG-791 trên 166 file i18n nguồn = **0 hit**; smoke bundle served: `inventory-lot-title` "Quản lý lô & serial" khác active group tab "Lô & serial"/tab "Lô"; `doctpl-templates-title` "Quản lý kho mẫu" khác active tab "Kho mẫu"; 1 `h1`/màn, 0 raw key.

## 7. QA retest 8.8 (2026-12-21) — **Pass → Verified — Done**

- **Baseline:** branch `feat/sprint-13-rework4-inventory`, HEAD `bbd537719d81b50a68de4eb83bb8dd563f85c012` + working tree follow-up 3+4B+4C chưa commit (QA không sửa code/config/nginx/loader/DB; không commit/push); 4 container healthy; served `index.html` md5 `d901572470c90ed68f10cf0c4e6d9f5e`; token served == recompute 10 styles (mask trong evidence); 10/10 module `main.js` served==local; tenant `qa-s22-demo`; QA read-only 0 write. Chi tiết + ảnh: [TR-S13-001 8.8 §27](../08_testing/01_TR-S13-001_inventory_acceptance.md).
- **Đo thật (`docs/sprints/sprint_13_plugin_inventory/08_testing/evidence/followup4d-2026-12-21/data/bugs-a.json` `bug790`; `docs/sprints/sprint_13_plugin_inventory/08_testing/evidence/followup4d-2026-12-21/data/matrix-ab.json`; ảnh `docs/sprints/sprint_13_plugin_inventory/08_testing/evidence/followup4d-2026-12-21/f06-bug-verify/{1440x1000,840x700,390x844}/790-inventory-lots.png`, `790-document-template.png`):**
  - `inventory-lots` 3 VP: `<h1 id="inventory-lot-title">QUẢN LÝ LÔ & SERIAL</h1>` ≠ tab active "Lô & serial"/"Lô"; `dup=false`; overflow 0.
  - `document-template` 3 VP: `<h1 id="doctpl-templates-title">QUẢN LÝ KHO MẪU</h1>` ≠ tab active "Kho mẫu" (1440/840; 390 tab label text rỗng do mobile); `dup=false`; overflow 0.
- **Matrix A re-run:** 99 dòng / 98 test được (1 NA `390x844|form` desktop-only) — **98 Pass / 0 Fail**; checks h1/dup/retired/subtitle/headerInfo/overflow/lỗi đều 98/98; route state F5/Back/Forward Pass.
- **Kết luận:** `BUG-790` **Pass → Verified — Done** (đóng); giữ lịch sử Reopened 8.7.
