# [BUG-792] Vùng tìm kiếm/filter và button toolbar lệch chiều cao/căn chỉnh trên mọi màn hình

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-792 / Bug UI/UX toàn màn hình — Filter/Search Toolbar alignment / Sprint 13 — follow-up 4 (2026-12-21) |
| Severity / trạng thái | **High** / **Verified — Done** (2026-12-21; QA retest 8.8 trên bundle follow-up 4C — xem §7; đã QA Verified) |
| Reporter / owner-agent | Phản hồi trực tiếp Chủ dự án 2026-12-21 (*"các vùng tìm kiếm và filter cũng chưa tốt, căn chỉnh các button và các ô tìm kiếm đang lệch nhau, màn nào cũng bị"*); PM phân loại; `sdlc-architect` spec + `sdlc-developer` sửa; `sdlc-qa` đo toàn màn |
| AC / flow / mức | Bất biến UI/UX: Filter/Search Toolbar dùng chung, control cùng chiều cao/căn cột/label baseline, button cùng hạng thẳng hàng, responsive không tràn ngang/touch ≥40px; giữ ID/route state/i18n · **High** (ảnh hưởng mọi màn 10 module + core settings) |
| Cập nhật / input version | 2026-12-21 / [TR-S13-001 8.5](../08_testing/01_TR-S13-001_inventory_acceptance.md) · [HANDOFF-S13-FOLLOWUP4-ARCH](./00_HANDOFF-S13-FOLLOWUP4-ARCH.md) · BUG-792 0.1 |
| depends_on / blocks / parent | độc lập `BUG-790`/`BUG-791`, cùng đợt follow-up 4; parent: [FEAT-86](./FEAT-86_inventory_feedback_2026_12_19_rework5.md) |

## 1. Hiện tượng (khảo sát Chủ dự án + coordinator)

- Ảnh QA hiện tại (f05/f08) thể hiện rõ: inventory filter row (`inventory-data-view.component.html` dòng 108–215, `inventory-filters ... lg:flex lg:items-end`): input search (`app-sharp-input` h-8) cao to hơn hẳn select/date/picker bên cạnh; toggle "Thiếu ô kệ"/"Có ô khóa" không cùng label baseline với field có label phía trên; button toolbar phía trên (`items-start` dòng 4) lệch title/khối filter; picker (warehouse/sku) và date-field padding/height/label khác nhau.
- Employee filter bar: input search icon bên trong vs select/date khác chiều cao, indicator "1/1" lệch đáy; Catalog tab "Bản ghi": search/select/date lệch; Workflow/Form/Attendance/Document-template/Org/In-app-notification/Office-webapp mỗi nơi tự dựng filter markup khác nhau (nhiều input/select native thay `@shared` sharp-input/select/date-field); Core settings (sample-records, roles, modules, platform admin lists) tự dựng filter riêng.

## 2. Kết quả mong đợi

- Chuẩn hóa **một chuẩn Filter/Search Toolbar dùng chung** trong `@shared/components/` (mở rộng/bổ sung `filter-strip` hoặc component filter-bar/filter-field/wrapper dùng chung; chuẩn hóa `sharp-input`/`sharp-select`/`date-field`/`month-field`/`catalog-picker`; cấm copy-paste markup lặp):
  - Cùng chiều cao control desktop thống nhất `h-8` (32px); mobile touch ≥40px; cùng label trên/dưới thống nhất; cùng gap `gap-1.5`; label + control thẳng cột; hàng checkbox/toggle cùng baseline hoặc xuống hàng rõ ràng.
  - **Button hành động** (Tạo mới/Xuất/Cột hiển thị/Làm mới...) cùng chiều cao & thẳng hàng với inputs (toolbar `items-center`/`items-end` thống nhất, button `h-8` cùng cấp); nút search/clear cùng style, khoảng cách đều.
  - Responsive grid 1/2/3/4 cột theo breakpoint, mobile xếp dọc gọn không lệch/không tràn ngang; giữ ID ổn định, 100% i18n, tooltip/aria đúng.
- Áp dụng cho **tất cả** màn có filter/search (10 module + core settings); cập nhật `ui_ux_standards.md` mục **Filter & Toolbar Alignment** (quy chuẩn kích thước/align) để QA/Dev tuân thủ; cập nhật DES-UI addendum + developer guide.
- QA đo alignment thật toàn bộ màn (input/select/date/button trong cùng hàng cao bằng nhau ±1px, label/control thẳng cột, button thẳng hàng, overflow ngang = 0, touch target mobile ≥40px), chụp ảnh mới 100%, cập nhật TR canonical.


## 3. Dev xử lý & kiểm chứng (2026-12-21)

- **Trạng thái:** Fixed — chờ QA retest (chưa QA Verified).
- **Giải pháp:** tạo shared `app-filter-toolbar` + `app-filter-field` (label row h-4, control row, message row 18px, slot `[filter-actions]` căn `pt-5` theo control row); chuẩn hóa `sharp-input/select/textarea/toggle/date-field/month-field/catalog-picker/table-columns/filter-strip` về cùng khuôn field (desktop h-8/mobile ≥40px), error/hint không xô lệch.
- **Đã áp dụng:** inventory data-view/home/list/location-grid, module-admin, platform-module-admin, tenant/user/admin/audit/sample-record/role-matrix/settings, organization members/branch-access, doctpl template-registry, các form/drawer đã liệt kê trong handoff.
- **Kiểm chứng:** `npm run web:build` EXIT 0, không lỗi template; i18n parity EXIT 0; grep native select/input trong các toolbar đã chuyển = 0; còn các màn phụ chưa chuyển hết được ghi rõ ở handoff (limitation cho QA).

## 4. Bổ sung follow-up 4B — hoàn tất phạm vi DES-UI-S13-004 §7 (2026-12-21)

- **Trạng thái:** giữ **Fixed — chờ QA retest** (chưa QA Verified).
- **Đã hoàn tất:** Attendance 14 `app-filter-toolbar` (mọi filter desktop + kiosk search `app-filter-field`); Employee; Form list; Workflow 3 toolbar; Document-template 7 toolbar + size selects; Organization graph controls; Catalog; Office-webapp settings/share/ERP/recent/find-replace chuyển shared control/filter toolbar, ribbon/canvas dùng CSS scoped `.op-office-root` đồng nhất `32px` desktop / `>=40px` mobile.
- **Raw control baseline HEAD → hiện tại:** Attendance 63→0; Employee 14→3 (chỉ file input); Form 61→16 (8 preview disabled + 8 public-fill specialized); Document-template 72→2 (file input); Office-webapp 310→165 (còn lại là editor ribbon/canvas/property panel; business panels đã chuyển); Catalog 1→1 (hidden file); Inventory 10→6 (picker native + checkbox chip); Core features 7→1 (avatar file input); Workflow/Organization/Notification 0.
- **Kiểm chứng:** build 10 module PASS; QA đo alignment thực tế (control/button ±1px, overflow 0, touch ≥40px) trên từng toolbar/form.

## 5. QA retest 8.7 (2026-12-21) — **Fail (Reopened)**

- **Baseline:** HEAD `bbd53771` + working tree follow-up 4 chưa commit; served build token `6382464525190145`; 1440×1000, 840×700, 390×844; 0 write.
- **Matrix C (53 scene × 3 viewport = 162 dòng; 16 NA: form desktop-only @390 + attendance desktop tabs không render ở mobile UI; 146 test được):** **100 Pass / 46 Fail**; **135 toolbar / 329 field** đo bằng `getBoundingClientRect()`; overflow 0 toàn bộ; mobile `390×844`: **38/38 test được Pass** (control/button ≥40px, toolbar xếp dọc 1 cột); raw native control trong inventory picker được loại trừ đúng exception Dev handoff §4.6 (12 waiver).
- **Fail (46 row, chỉ desktop 1440/840):**
  - **44 row — action button toolbar `h=40` thay vì `32±1`** (27 button duy nhất trên 22 màn): `workflow-inbox` (`workflow-screen-btn-3/4`), `workflow-flows` (`btn-6`), `workflow-runs` (`btn-22`), `form-forms`/`form-builder` (`form-screen-btn-3`), `attendance-admin-timesheets` (`attendance-screen-btn-create-timesheet`), `attendance-admin-workflows` (`cols-btn-2`), `attendance-admin-kiosk` (`cols-btn-1`), `attendance-admin-activity` (`cols-btn-3`), `attendance-admin-reports` (`btn-report-refresh`), `doctpl-templates` (`btn-columns`), `doctpl-outputs` (`btn-columns`, `btn-refresh`), `doctpl-emails` (2), `doctpl-batch-jobs` (3), `doctpl-settings-mail` (2), `doctpl-settings-brands` (1), `doctpl-settings-params` (1), `org-members` (`organization-org-members-btn-1`), `org-branch-access` (`organization-org-branch-access-btn-1`), `core-modules` (`module-admin-refresh`), `office-erp` (`office-erp-btn-columns`), `office-recent` (`office-recent-btn-columns`).
  - **2 row — `attendance-admin-records`** (1440+840): filter toggle `attendance-screen-records-filter-needs-review` label gap 10 (thay vì 4±1) / label-control top 26 (thay vì ~20) / row control top spread 6 (1440).
- **Nguyên nhân:** shared CSS `[&_button]:min-h-10 … sm:[&_button]:h-8` trong `app-filter-toolbar` (và `app-form-actions`/drawer/form-actions/input-group/page-header) + `sharp-toggle` hàng `min-h-10 sm:h-8` — `min-height:40px` không được reset ở `sm` → button/toggle row cao 40px. Đã tách **`BUG-794` (High, Open)** là root cause; khi `BUG-794` được sửa, QA chạy lại C.
- **Đạt:** control input/select/date/picker desktop 32±1 (0 lỗi trừ toggle trên), label/control thẳng cột, gap 6±1, không overflow ngang, không duplicate ID, không raw control sai chuẩn (ngoài picker exception), 0 console/page/bad response; mobile 38/38 Pass.
- **URL-driven (route state):** inventory filters (`q`,`status`), drawer deep link, core roles (`q`), core modules (`q`), attendance tabs, document-template tabs **Pass** F5/Back/Forward; Employee/Workflow/Form search + Organization/Workflow/Form tabs không lưu URL → ghi **`BUG-799` (Medium, Open)**.
- **Evidence:** `08_testing/evidence/followup4-2026-12-21/data/filters-c.json` (summary/failRows/toolbars), `data/route-state.json`, `data/route-state-verify.json`; ảnh `f02-filters-c/1440x1000/**.png` (15), `840x700` (4), `390x844` (7), `f02-filters-c/state/01-inventory-filters-active.png`.

## 6. Dev xử lý 4C (2026-12-21) — Fixed — chờ QA retest

- **Root cause:** `BUG-794` — wrapper `[&_button]:min-h-10 … sm:[&_button]:h-8` không reset `min-height` ở `sm` → action button toolbar 40px desktop; `sharp-toggle` hàng control `min-h-10 sm:h-8` thiếu `sm:min-h-0` → toggle `attendance-admin-records` lệch baseline (label-control 26/10).
- **Sửa:** reset `sm:min-h-0 sm:h-8` tại `page-header`, `filter-toolbar`, `form-actions`, `input-group`, `drawer`, `sharp-toggle`; nút raw `catalog-admin-api`/view mode thêm `sm:min-h-0 sm:min-w-0 sm:h-8`; giữ ID/aria/label row 16/gap 4.
- **Tự kiểm bundle served:** desktop 1440×1000 action buttons toolbar (`inventory-warehouse-btn-create`, `-columns-btn`, `-btn-reset-columns`, `-btn-refresh`…) = **32px**; stock filter controls (input/select/toggle) = 32px, toggle 32px; drawer/footer buttons 32px; label–control delta 20/gap 4 (warehouse toggle label top 436.3 → control top 456.3); mobile 390×844 filter controls 40×40; overflow 0; 0 console/bad response. Attendance records toggle dùng cùng `app-filter-field` + `app-sharp-toggle` nên chuyển cùng chuẩn; đề nghị QA chạy lại toàn bộ matrix C (162 dòng) xác nhận 44+2 row cũ.

## 7. QA retest 8.8 (2026-12-21) — **Pass → Verified — Done**

- **Baseline:** branch `feat/sprint-13-rework4-inventory`, HEAD `bbd537719d81b50a68de4eb83bb8dd563f85c012` + working tree follow-up 3+4B+4C chưa commit (QA không sửa code/config/nginx/loader/DB; không commit/push); 4 container healthy; served `index.html` md5 `d901572470c90ed68f10cf0c4e6d9f5e`; token served == recompute 10 styles (mask trong evidence); 10/10 module `main.js` served==local; tenant `qa-s22-demo`; QA read-only 0 write. Chi tiết + ảnh: [TR-S13-001 8.8 §27](../08_testing/01_TR-S13-001_inventory_acceptance.md).
- **Đo thật (`docs/sprints/sprint_13_plugin_inventory/08_testing/evidence/followup4d-2026-12-21/data/filters-c.json`; ảnh `docs/sprints/sprint_13_plugin_inventory/08_testing/evidence/followup4d-2026-12-21/f02-filters-c/**` 26 ảnh + state 1):** 162 dòng (54 scene × 3 VP) / **146 test được / 16 NA** (`form` 390 ×2; attendance desktop tabs @390 ×14) — **146 Pass / 0 Fail**; **130 toolbar / 319 field**; desktop control/action button 32±1px; mobile 390×844 38/38 Pass (mở filter bằng `#inventory-<screen>-filters-toggle` → `?filters=1` trước khi đo; controls ≥40px, xếp dọc 1 cột); raw picker waiver 11 (inventory picker native — Dev handoff 0.2 §4.6); 0 console/overflow/dup.
- **Kết luận:** `BUG-792` **Pass → Verified — Done** (đóng); root cause `BUG-794` đã Verified; giữ lịch sử Reopened 8.7.
