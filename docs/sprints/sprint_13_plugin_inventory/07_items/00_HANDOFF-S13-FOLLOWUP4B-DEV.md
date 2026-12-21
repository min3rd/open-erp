# [HANDOFF-S13-FOLLOWUP4B-DEV] PM gate Dev Not Accepted (thiếu DES §7) → `sdlc-developer` hoàn tất chuyển đổi toàn bộ màn/form còn lại (`BUG-790..793`) trước QA

| Trường | Giá trị |
| :--- | :--- |
| ID / phiên bản / trạng thái | HANDOFF-S13-FOLLOWUP4B-DEV / 0.1 / **Issued — Ready for `sdlc-developer`** |
| Ngày / owner / người giao | 2026-12-21 / `sdlc-pm` → `sdlc-developer` |
| Input hiện hành | [DES-UI-S13-004](../06_designs/ui/04_DES-UI-S13-004_shared_screen_header_filter_toolbar_form_layout.md) 0.1 **§7 (bắt buộc đủ file)** · [BUG-790](./BUG-790_duplicate_screen_title_subtitle_section_bar.md) · [BUG-791](./BUG-791_technical_rule_copy_in_user_facing_info.md) · [BUG-792](./BUG-792_filter_search_toolbar_misalignment.md) · [BUG-793](./BUG-793_form_drawer_layout_field_alignment.md) · [HANDOFF-S13-FOLLOWUP4-DEV](./00_HANDOFF-S13-FOLLOWUP4-DEV.md) **0.1 §4.5 limitation** · `ui_ux_standards.md` §9–§12 · baseline HEAD `bbd537719d81b50a68de4eb83bb8dd563f85c012` + working tree follow-up 3 + follow-up 4 hiện tại (KHÔNG revert các phần đã đạt) |
| depends_on / blocks | depends: `TASK-791`; blocks: QA follow-up 4 (`TASK-793`/TR 8.7) + PM gate `REV-S13-010`; backend/API/DB/nginx/cache-bust follow-up 3 giữ nguyên |

## 1. Lý do PM trả lại gói Dev (Dev Not Accepted — Incomplete)

PM đã kiểm handoff `HANDOFF-S13-FOLLOWUP4-DEV` 0.1 + đối chiếu DES-UI-S13-004 §7 và grep working tree:
- **BUG-791 (copy): đạt** (independent PM scan 151 file/575.104 value, 0 hit; build/i18n/deploy thật) — giữ nguyên.
- **Chưa đạt DES §7 cho A/C/D:** Dev tự ghi nhận tại §4.5 nhiều màn/form chưa chuyển; PM kiểm đếm template còn raw control không shared wrapper:
  - `plugins/office-webapp/web/src/app/office-webapp.component.html` — 309 `<input>/<select>/<textarea>` (gồm titlebar/dialog/settings/toolbar; nhiều control editor ribbon).
  - `plugins/attendance/web/src/app/attendance-screen.component.html` — 63 raw, 2 `app-page-header`, 0 shared filter/form wrapper.
  - `plugins/form/web/src/app/form-fill.component.html` — 37 raw, 0 header/shared form; `form-screen.component.html` — 24 raw, 2 `app-page-header`.
  - `plugins/document-template/web/src/app/pages/studio.component.html` — 22 raw; `settings.component.html` — 17; `studio/source-editor.component.html` — 9; `batch-jobs.component.html` — 6; `output-drawer.component.html` — 3; `mail-log`/`output-history`/`verify` — raw/no shared header/filter/form.
  - `plugins/employee/web/src/app/employee-screen.component.html` — 14 raw (drawer/tabs controls, filter bar raw); `workflow-screen.component.html` chưa bọc form/modal/drawer bằng shared grid/field/input-group/actions; `catalog` API/detail drawer; `organization` graph canvas; một số dialog core phụ.
- DES §7 ghi rõ *"Dev phải grep toàn bộ theo pattern ở từng module trước khi hoàn tất (không bỏ sót file phát sinh)"*. Chủ dự án yêu cầu *"kiểm tra lại cả tất cả các form nữa, form nào cũng lệch"*. Vì vậy **không thể chuyển QA matrix với các khoảng trống đã biết** — QA sẽ Fail và tốn thêm vòng.

## 2. Việc bắt buộc hoàn tất (trong working tree hiện tại)

Đọc kỹ DES §5–§7 + `ui_ux_standards.md` §9–§12; giữ toàn bộ thay đổi follow-up 4 đã đạt; hoàn thiện:

1. **Employee (`employee-screen.component.html/.ts`)** — chuyển toàn bộ filter bar sang `app-filter-toolbar`/`app-filter-field` + shared control (`app-sharp-input/select/date-field/...`); toàn bộ form trong drawer/tab (profile, assignments, contracts, documents, reject reason, self fields, import) sang `app-form-grid`/`app-form-field`/`app-input-group`/`app-form-actions` + shared controls; giữ stable ID hiện có; footer không che field cuối; toggle/field chuẩn; 1 `<h1>`.
2. **Attendance (`attendance-screen.component.html/.ts`)** — rà 3 nhánh/trạng thái đảm bảo mỗi trạng thái chỉ 1 `<h1>` (hiện `app-page-header`=2 có thể do nhánh điều kiện — kiểm DOM), chuyển toàn bộ filter/search/select/date/tab toolbar + form yêu cầu/chấm công/timesheet/admin log/drawer/kiosk trong desktop sang `app-filter-toolbar/filter-field` và `app-form-grid/form-field/form-section/input-group/form-actions` + shared control; mobile/kiosk dùng control touch ≥40px/overflow 0 (không đổi logic, ID, URL state); footer/action chuẩn.
3. **Form (`form-screen.component.html`, `form-fill.component.html`)** — builder sections/fields/options/settings/response/detail và public fill (field/section/rows/footer) dùng shared header/filter/form wrappers + shared controls; mỗi trạng thái form-screen/form-fill đúng 1 `<h1>` (form-fill hiện 0 header — thêm `app-page-header` phù hợp trạng thái public, giữ logic render động/ID); form động/rows/option rows căn cột; footer không che nút; mobile 390×844 overflow 0; giữ i18n/ID.
4. **Document-template (đủ 12 HTML theo DES §7.2)** — `document-template-app`, `template-registry` (đã có) + `batch-jobs`, `mail-log`, `output-history`, `settings`, `studio`, `verify`, `drawers/output-drawer`, `studio/source-editor` (và kiểm preview/visual-canvas không heading lặp): header/filter toolbar/form grid/field/input-group/actions + shared controls cho toàn bộ toolbar/filter/form/dialog; studio canvas/toolbar giữ logic nhưng control cùng chiều cao/thẳng hàng/touch ≥40px, không tràn; 1 `<h1>` theo màn/state; giữ ID/route/i18n.
5. **Workflow (`workflow-screen.component.html/.ts`)** — chuyển toàn bộ form/modal/drawer nội bộ (flow builder/advanced, task action/reassign/assign user, run/detail filters…) sang shared grid/field/section/input-group/form-actions + shared control; footer/action chuẩn; 1 `<h1>`; filter rows dùng `app-filter-toolbar`; giữ ID/state.
6. **Office-webapp (`office-webapp.component.html/.ts`, `ui/excel/excel-grid.component.html/.ts`)** — chuyển **toàn bộ business form/dialog/settings/find-replace/share/permission/export/titlebar/panel heading** sang `app-page-header`/shared field/grid/input-group/actions + shared controls; riêng các control ribbon/canvas của editor (font/size/color/border/zoom/filter ô…) không bọc `app-form-field` nhưng phải đồng nhất chiều cao desktop (`h-8`/32px)/mobile ≥40px, thẳng hàng, không tràn, touch đạt; 1 `<h1>`/trạng thái; giữ logic editor/ID/i18n; nếu có raw input nghiệp vụ trong dialog/settings phải dùng shared.
7. **Catalog + Organization + Core phụ** — catalog API/detail drawer + các file 10 HTML còn lại dùng shared wrapper/control; organization graph canvas (control/filter/nút) căn chuẩn; rà toàn bộ `src/frontend/web/src/app/features/**` (auth/account-drawer/settings/platform/public-form/kiosk/dialog phụ) grep raw `<input>/<select>/<textarea>`/heading trùng/filter raw → chuyển đủ; 1 `<h1>`/trạng thái.
8. **Inventory dynamic rows** — rà bảng dòng động receipt/issue/transfer/stocktake: dùng shared grid/field/control nhất quán (có thể giữ grid `items-start` nhưng label/control/button thẳng cột/cùng chiều cao ±1px); `app-form-grid` 4 cột giữ; input-group/picker/lỗi/footer không lệch; kiểm 3 viewport qua static/QA.
9. **Kiểm tra cuối (bắt buộc):**
   - Grep lại toàn bộ template DES §7: raw `<input>/<select>/<textarea>` trong form/filter/dialog nghiệp vụ phải là 0 (ngoại lệ: `type=hidden/file/checkbox` trong bảng/editor ribbon/chấm công? ghi rõ danh sách ngoại lệ + lý do, không giấu); mỗi màn/trạng thái 1 `<h1>`; filter dùng `app-filter-toolbar`/`field`; template mới không inline/CSS `#id`/emoji/`.spec.ts`; xóa file tạm nếu có dưới `plugins/**/.tmp`.
   - `npm run web:build` EXIT 0 (đủ 10 module), `npm run i18n:check` EXIT 0, static check 0 lỗi, raw-key 0 missing; `git diff --check` sạch trên file mình sửa.
   - `docker compose build web && docker compose up -d --no-deps web` EXIT 0 (giữ DB/Redis/volume/backend; QA chưa chạy nên được phép deploy); verify 4 container healthy, `/healthz` 200, served md5/token mới (nhớ container clean build token có thể khác local — ghi served md5/index/token/10 module main), cache headers BUG-789 intact (index no-cache/root hashed immutable/modules no-cache).
   - Không sửa backend/API/DB/Flyway/nginx/build-web-sme/module-host loader; không sửa TR/TP/evidence/rules/guides/reading guide/logs/REV; không sửa BUG-791 copy đã đạt trừ khi key mới (thêm đủ vi/en + sync + scan 0).
   - Cập nhật `BUG-790..793` (giữ `Fixed — chờ QA retest`, ghi bổ sung phần hoàn tất 4B) và `00_HANDOFF-S13-FOLLOWUP4-DEV.md` lên **0.2** (bảng file/màn đã chuyển đủ DES §7, raw count trước/sau theo module, ngoại lệ rõ, build/deploy/md5/token, **không còn limitation lớn nào thuộc DES §7**); cập nhật TASK-792? PM giữ TASK-792; Dev chỉ sửa BUG + handoff.
   - Báo PM ngắn gọn: file đã hoàn thiện, raw count trước/sau, ngoại lệ, build/deploy/served md5/token, việc QA cần test.

## 3. Write scope

`src/frontend/shared/components/**` (chỉ nếu cần sửa nhỏ tương thích ngược), `src/frontend/web/src/app/**` (template/ts/i18n core), `src/frontend/web/src/styles.css`, `src/frontend/web/public/i18n*/**`, `plugins/*/web/src/app/**`, `plugins/*/web/src/i18n/**`, `plugins/inventory/src/main/resources/META-INF/resources/i18n*/**` (nếu key mới), `BUG-790..793`, `00_HANDOFF-S13-FOLLOWUP4-DEV.md`. Không sửa ngoài scope trên.

## 4. Hoàn thành khi

Tất cả màn/form DES §7.2–§7.3 (10 module + core settings/platform/auth/public + dialog phụ) đã dùng shared header/filter/form đúng chuẩn; raw control nghiệp vụ còn lại chỉ là ngoại lệ kỹ thuật hợp lệ được liệt kê; build/deploy thật + served md5/token/cache headers xác nhận; handoff 0.2 + 4 BUG cập nhật; PM xác nhận rồi mới phát QA `TASK-793` (TR 8.7).
