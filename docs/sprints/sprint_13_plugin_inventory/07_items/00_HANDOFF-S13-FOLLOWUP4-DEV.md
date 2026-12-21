# [HANDOFF-S13-FOLLOWUP4-DEV] Work order PM → `sdlc-developer` — Triển khai Screen Header, Information Copy, Filter & Toolbar, Form Layout toàn bộ module/core (`BUG-790..793`)

| Trường | Giá trị |
| :--- | :--- |
| ID / phiên bản / trạng thái | HANDOFF-S13-FOLLOWUP4-DEV / 0.2 / **Delivered 4B — đã hoàn tất DES-UI-S13-004 §7, chờ QA retest** |
| Ngày / owner / người giao | 2026-12-21 / `sdlc-pm` → `sdlc-developer` |
| Input hiện hành | [BUG-790](./BUG-790_duplicate_screen_title_subtitle_section_bar.md) 0.1 · [BUG-791](./BUG-791_technical_rule_copy_in_user_facing_info.md) 0.1 · [BUG-792](./BUG-792_filter_search_toolbar_misalignment.md) 0.1 · [BUG-793](./BUG-793_form_drawer_layout_field_alignment.md) 0.1 · [DES-UI-S13-004](../06_designs/ui/04_DES-UI-S13-004_shared_screen_header_filter_toolbar_form_layout.md) **0.1** (contract component + migration + ID mapping + QA criteria) · `ui_ux_standards.md` §9–§12 (mới 2026-12-21) · `agent_developer.md` static cache invariant · baseline HEAD `bbd537719d81b50a68de4eb83bb8dd563f85c012` + working tree follow-up 3 (static cache `BUG-789` đã QA Verified 8.6; không sửa lại phần cache) |
| depends_on / blocks | depends: `TASK-791` Architect design/rules (DES-UI-S13-004) · blocks: QA follow-up 4 (`HANDOFF-S13-FOLLOWUP4-QA`, TR 8.7) + PM gate `REV-S13-010`; không đổi scope/API/DB/migration; giữ `BUG-789` cache policy/build token |

## 1. Mục tiêu

Triển khai **hệ thống** 4 bug High toàn màn (10 module + core settings/platform + i18n dictionaries) theo [DES-UI-S13-004](../06_designs/ui/04_DES-UI-S13-004_shared_screen_header_filter_toolbar_form_layout.md) và `ui_ux_standards.md` §9–§12:
- **BUG-790:** mọi màn chỉ 1 `<h1>`; dùng `app-page-header` (+ `app-info-tooltip`); bỏ subtitle/section-bar/breadcrumb/workspace-label lặp; giữ nav tabs/sub-tabs/tab con, URL/F5/Back/Forward/deep link, i18n, high-density; không phá stable ID/QA script (giữ ID cũ theo DES §8 mapping, role/form/filter IDs).
- **BUG-791:** rà toàn bộ UI copy vi/en (10 module + core + i18n-inventory bản copy; key tooltip/info/hint/note/desc/subtitle/about/help + label/placeholder/aria-label/title): chỉ copy nghiệp vụ người dùng cuối; cấm rule lập trình/kiến trúc nội bộ/route/permission key/UUID/JSON/XML/OOXML/endpoint/entity/named query/plugin key/migration/backup/Redis/PostgreSQL/P1/Core Proxy/E2E/test…; xóa info icon rule UI (`inventory.tooltip.sticky`), xóa placeholder lỗi `inventory.warehouse.field.immutable_hint`, viết lại `inventory.policy.storage_hint`, `inventory.warehouse.field.bin_mode_hint`, doctpl/form/office/workflow/core strings theo rule; giữ thông tin nghiệp vụ hữu ích (FEFO, số lượng thực nhận…); sửa cả dictionary module + host public + i18n-inventory; `npm run i18n:check` EXIT 0; parity vi/en; không thêm chuỗi hardcode/emoji.
- **BUG-792:** dùng `app-filter-toolbar` + `app-filter-field` (và chuẩn hóa shared controls) cho mọi vùng filter/search 10 module + core settings; control desktop `h-8`/mobile ≥40px, label row/gap/alignment, button cùng h-8 & thẳng hàng, responsive 1/2/3/4 cột, mobile dọc không lệch/tràn; giữ ID/route state/i18n/tooltip/aria.
- **BUG-793:** dùng `app-form-grid`, `app-form-field`, `app-form-section`, `app-input-group`, `app-form-actions` + shared controls chuẩn hóa cho **tất cả form/drawer/dialog/builder/stepper/form động** 10 module + core settings/platform; label/control/button cùng hàng/cùng chiều cao (desktop `h-8`, mobile ≥40px), toggle/checkbox có field chuẩn baseline, input-group (Tìm vị trí/Thêm đơn vị…) cùng hàng/cùng chiều cao không rớt/cắt, grid gap/span nhất quán, footer nút thống nhất không che field/nút cuối (padding bottom), validation single-display không xô lệch, label `for`/aria-invalid/describedby, Zero-Emoji, giữ stable ID/i18n/route state.
- Tạo shared components mới đúng DES: `page-header`, `info-tooltip`, `filter-toolbar`, `filter-field`, `form-grid`, `form-field`, `form-section`, `input-group`, `form-actions` (file `.html`/`.ts` riêng, export `components/index.ts`/`@shared`, không input tên `id`, không inline template, không `.spec.ts`, không CSS `#id`, không thư viện ngoài); cập nhật shared hiện có (`sharp-input/select/textarea/toggle`, `date-field`, `month-field`, `catalog-picker`, `table-columns`, `filter-strip`, `drawer`, `web/src/styles.css`) tương thích ngược theo DES §2.10.

**Không làm:** không sửa backend/API/DB/Flyway/migration; không sửa nginx/build token/loader/cache-bust hoặc JS `entryUrl`/manifest (giữ `BUG-789` Verified 8.6); không sửa TR/TP/evidence/rules/DES/reading guide/guides/logs; không xóa/sửa ảnh cũ; không reset/xóa DB/Redis/volume/container; không in token/credential; không force-push; không `git commit/push`.

## 2. Cách làm & phạm vi

- Đọc kỹ DES-UI-S13-004 toàn bộ (contract §2, ID mapping §8, migration matrix §7, static scan/QA criteria) và ui_ux_standards §9–§12; dùng grep/script rà toàn bộ `plugins/*/web/src/app/**/*.html`, `src/frontend/web/src/app/**/*.html`, i18n dictionaries (`plugins/*/web/src/i18n/*.json`, `src/frontend/web/public/i18n/*.json`, `public/i18n-inventory/*.json`, các source module i18n liên quan); không bỏ sót module hệ thống (attendance/catalog/document-template/employee/form/in-app-notification/office-webapp/organization/workflow/inventory) + core settings/platform/auth/dashboard/setup/forbidden/public.
- **Giữ ID ổn định:** theo DES §8; ưu tiên giữ ID hiện có cho title/subtitle/filter/input/button/table/drawer; chỉ bỏ phần tử lặp (section-bar/breadcrumb/workspace duplicate h1) và ghi rõ retired IDs vào handoff. Không đổi ID mà QA script cũ dùng khi phần tử vẫn còn; nếu buộc đổi, ghi mapping rõ để QA cập nhật script (ưu tiên giữ).
- **Không phá route/URL:** filter/tab/search/page vẫn đồng bộ URL như hiện tại; không thêm query param bắt buộc mới; giữ deep link/F5/Back/Forward; form validation vẫn single-display (inline/field hoặc form error) không trùng toast/label; mobile 390×844 overflow 0/touch ≥40px; i18n 100% (vi/en + core locale parity theo `i18n:check`); Zero-Emoji.
- Sửa luôn copy kỹ thuật trong form (ví dụ `bin_mode_hint`, `immutable_hint`) theo BUG-791; mọi key bị xóa/viết lại phải không còn tham chiếu template; key mới thêm vào đủ dictionary (vi/en, các locale core nếu cơ chế check yêu cầu) và đồng bộ bản copy `public/i18n-inventory` theo `scripts/sync-inventory-i18n.mjs` nếu inventory.
- **Build & deploy thật:**
  - `npm run web:build` EXIT 0 (build web + đủ 10 module bundles; nếu cần chạy `npm run inventory:ui:build` trước nhưng cuối cùng phải chạy `web:build` để dist đầy đủ); `npm run i18n:check` EXIT 0; static check i18n/raw key/emoji/`.spec.ts`/inline template/CSS `#id` mới; `git diff --check` sạch.
  - Rebuild/redeploy web: `docker compose build web && docker compose up -d --no-deps web` (giữ DB/Redis/volume; backend không đổi); verify 4 container healthy; served md5 root/module main == local dist; `index.html` có meta build token mới nếu `styles.css` module đổi; cache policy của `BUG-789` giữ nguyên.
  - Verify nhanh fresh context/curl các route chính (login, inventory home/warehouses/skus, employee, workflow, form, attendance, catalog, document-template, organization, notification, office-webapp, core settings/platform nếu truy cập được; `/healthz` 200; 0 console.error/404; CSS module versioned). QA sẽ test warm-cache + matrix đầy đủ.
- **Cập nhật tài liệu thuộc Dev:** `BUG-790..793` → `Fixed — chờ QA retest` (mỗi file ghi giải pháp/file sửa/kiểm chứng, không claim QA Pass); tạo/ghi `00_HANDOFF-S13-FOLLOWUP4-DEV.md` kết quả delivery (files sửa chính, component mới, retired ID mapping, copy scan trước/sau, build/i18n/static, bundle md5/token, curl/browser verify, giới hạn/việc QA cần test). Nếu phát hiện phần không thể sửa/không mở được (platform admin credential…) ghi rõ limitation.
- **Write scope:** `src/frontend/shared/components/**`, `src/frontend/shared/index.ts` (nếu cần), `src/frontend/web/src/app/**`, `src/frontend/web/src/styles.css`, `src/frontend/web/public/i18n*/**`, `plugins/*/web/src/app/**`, `plugins/*/web/src/i18n/**`; các file BUG-790..793 + HANDOFF follow-up 4 DEV. Không sửa `.tmp/**` scripts QA, không sửa follow-up 3 code/config.

## 3. Hoàn thành khi

- Tất cả màn 10 module + core settings/platform dùng shared Screen Header/filter/form chuẩn; copy scan 0 chuỗi kỹ thuật cấm; build deploy thật, 4 container healthy, served md5/token rõ; handoff + 4 BUG `Fixed — chờ QA retest` hoàn tất; PM xác nhận để phát work order QA follow-up 4.

## 4. Dev bàn giao (2026-12-21)

### 4.1. Trạng thái & phạm vi đã triển khai

- Trạng thái handoff: **Delivered 4B — sẵn sàng QA retest** (BUG-790..793 chuyển `Fixed — chờ QA retest`, chưa QA Verified).
- Shared components mới (file `.html`/`.ts` riêng, export qua `src/frontend/shared/components/index.ts` → `@shared`, không input tên `id`, không inline template, không `.spec.ts`, không CSS `#id`, không thư viện ngoài):
  - `src/frontend/shared/components/page-header/`
  - `src/frontend/shared/components/info-tooltip/`
  - `src/frontend/shared/components/filter-toolbar/`
  - `src/frontend/shared/components/filter-field/`
  - `src/frontend/shared/components/form-grid/` (hỗ trợ 1/2/3/4 cột cho bảng dòng động 4 cột)
  - `src/frontend/shared/components/form-field/`
  - `src/frontend/shared/components/form-section/`
  - `src/frontend/shared/components/input-group/`
  - `src/frontend/shared/components/form-actions/`
- Shared controls cập nhật tương thích ngược: `sharp-input`, `sharp-select`, `sharp-textarea`, `sharp-toggle`, `date-field`, `month-field`, `catalog-picker`, `table-columns`, `filter-strip`, `drawer` (padding bottom + footer height/order), `models/ui.model.ts` (`SelectOption.id`), `src/frontend/web/src/styles.css` (mobile ≥40px cho date/month/picker/toolbar).
- Đã chuyển đổi:
  - Core `features/settings/**`, `features/platform/**`, `features/auth/**`, `features/dashboard/**`, `features/setup/**`, `features/public-form`/`public-kiosk` headings: `app-page-header`, `app-filter-toolbar`/`app-filter-field`, `app-form-grid`/`app-form-field`/`app-input-group`/`app-form-actions`, toggle label mode; giữ stable ID hiện có.
  - Inventory: `inventory-data-view`, `inventory-home-screen`, `inventory-list-screen`, `inventory-policy-screen`, `inventory-audit-screen`; drawers `warehouse`, `sku`, `create`, `location`, `lot`, `bin-freeze`, `period`, `reverse`, `issue`, `receipt`, `transfer`, `stocktake`, `location-grid-wizard`, `audit-drawer`; pickers `warehouse`, `sku`, `lot`, `bin`; `warehouse-map`, `location-grid`, `serial-input`, `scan-box`, `confirm-summary`, `audit-json` theo các quy chuẩn field/grid/footer; footer đã chuẩn hóa thứ tự phụ trước – chính sau.
  - Module khác: `employee-screen`, `workflow-screen`, `form-screen`, `in-app-notification` (screen/settings/bell), `organization` (org-screen/org-structure/org-members/org-branch-access/branch-form-drawer/department-form-drawer), `catalog-admin` + catalog drawers (edge/grants/import-export/item/sync/type/api/item-detail), `attendance` desktop header, `document-template` template-registry + các trang studio/verify/settings/batch/mail/output giữ/chuẩn hóa control; các drawer/form đã áp dụng shared field/grid/footer.
- Retired/migrated ID mapping:
  - Giữ nguyên các ID chính (`*-screen`, `*-screen-root`, `*-title`, `*-header`, `*-toolbar`, filter/input/button/table/drawer IDs).
  - Bỏ/id lặp cũ: `employee-screen-icon-1` (workspace label), `workflow-screen-icon-1`, `workflow-screen-icon-2` (workspace/help duplicate), `form-screen-icon-1`, `form-screen-icon-2`; `inventory-policy-sticky-info` → `inventory-policy-info` (tooltip nghiệp vụ); không còn `hostId-sticky-info`/`inventory.tooltip.sticky`.
  - ID mới theo kebab-case: `*-screen-header`, `*-screen-title`, `*-screen-info`, `*-filters`, `*-filter-*-field`, `*-filter-*-label`, `*-form-grid`, `*-input-group`, `*-actions`.

### 4.2. Copy cleanup BUG-791

- Static scan regex DES-UI-S13-004 §4.3 trên toàn bộ dictionary JSON i18n đang phát hành:
  - **Trước:** `files=166 keys=625702 hits=23399` (308 key).
  - **Sau:** `files=166 keys=625722 hits=0` (0 key; quét cả core web 13 locale, mobile 13 locale, module web i18n, `META-INF/resources/i18n`, `public/i18n-inventory`).
- Key xóa: `inventory.tooltip.sticky` (xóa icon sticky tương ứng).
- Nhóm key viết lại theo bảng §4.2: inventory (`warehouse_context`, `storage_hint`, `immutable_hint`, `bin_mode_hint`, `home.admin.tooltip`, `home.v1.roles_hint`, `home.v1.module_note`, checker/SoD, stocktake threshold, transfer resolve, costing readonly, audit entity labels, lỗi `INV_CROSS_PLUGIN_UNAVAILABLE`/`INV_TENANT_SCHEMA_UNAVAILABLE`/immutable/invalid-state, `field.invalid_uuid`, `sku.tracking.immutable_hint`, snapshot/draft hint); doctpl (source/technical/elementId/recordId/schemaHash/officeLimits/recordIdsHint/technicalInfo/sha256); form builder/API URL/catalog hints; office hints (excel/ppt/rb/word/arrange/settings/errors/recovery); workflow hints; notification/plugin marketplace/portal/tenant/setup/settings hints; `AUTH_SLUG_PREVIEW` chuyển placeholder URL thô thành `{address}` và nhãn "Địa chỉ doanh nghiệp".
- Đã chạy `node scripts/sync-inventory-i18n.mjs`; thêm `COMMON_FILTERS` cho đủ 13 locale web + mobile; `npm run i18n:check` **EXIT 0** (giữ parity; các key thiếu ở locale khác là tồn tại baseline).
- Lưu ý: ngoài các key bảng §4.2, chuỗi ở locale khác vi/en được chuẩn hóa bằng thay thế thuật ngữ an toàn (tiếng Anh/việt hóa) để đạt 0 hit tĩnh; QA kiểm browser vi/en và ghi nhận nếu cần bản địa hóa chuyên sâu hơn.

### 4.3. Build, static check & i18n (4B final — thay số liệu 4.1 ban đầu)

- `npm run web:build`: **EXIT 0** — build web + đủ **10 module bundles** (`attendance`, `catalog`, `document-template`, `employee`, `form`, `in-app-notification`, `inventory`, `office-webapp`, `org-structure`, `workflow`); 0 lỗi Angular/TS (chỉ còn cảnh báo unused import/budget baseline).
- `npm run i18n:check`: **EXIT 0** (vi/en parity 100%; các locale core còn thiếu key là baseline ngoài phạm vi). Không thêm key mới; giữ nguyên copy BUG-791 đã đạt 0 hit và `COMMON_FILTERS` 13 locale.
- Static check: **0 `.spec.ts`**; **0 inline template**; **0 emoji astral** trong template/file mới/sửa (emoji palette trong `office-webapp.component.ts` là dữ liệu chọn ký tự cho tài liệu, không phải nhãn UI); **0 CSS `#id` mới**; raw-key scan template/TS sau chuyển đổi = **0 missing** (chỉ còn dynamic prefix `enum.doctpl_status.`); `git diff --check` sạch trên file đã sửa (chỉ còn LF/CRLF warning môi trường Windows).
- Đã xóa thư mục tạm `plugins/employee/web/.tmp` và `plugins/office-webapp/web/.tmp` (gitignored, theo work order).
- `npm run audit:shared-ids`: PASS component API.
- Local dist 4B: `index.html` MD5 `79eeb85a6e5ac1f81f86a19f7a31e036`, build token `af665282046f680e`.

### 4.4. Deploy & verify (4B final)

- `docker compose build web && docker compose up -d --no-deps web`: **EXIT 0** (chỉ build/recreate `openerp-web`; giữ nguyên DB/Redis/volume/backend).
- 4 container: `openerp-backend Up (healthy)`, `openerp-postgres-primary Up (healthy)`, `openerp-redis Up (healthy)`, `openerp-web Up (healthy)`; `GET /healthz` = **200**.
- Served assets (`http://localhost:8080`):
  - `/` HTTP 200, MD5 **`b7bf5cdfb3a6d9b9444fb0c80a03d6bc`**; meta `openerp-build-token` = **`6382464525190145`** (container clean build khác local token như dự kiến; QA dùng served).
  - 10 module `main.js` HTTP 200, md5 served **khớp 100% local dist**: attendance `d9c4a783af5ed449a23fe29dafda00fd`, catalog `e86a67f3b0c95a987111fda5d9b58602`, document-template `4e28edec1f1fb2bcaded0e2beac2b4a1`, employee `ab32ad759494af7bbab619bfc42dcf3e`, form `e901e5afa9b66b8fdea91d87f8b3d718`, in-app-notification `0000acc2ae16b4d5bf359fa77104c31c`, inventory `f0be1c5350e6c92f437d5ed915f66d27`, office-webapp `48a65cfef8503db198d0257ca411d117`, org-structure `ee504e51305a442ff3dc17ec055d4cb3`, workflow `5c147b7341c402a63d9512486e89c6ab`.
  - 10 module `i18n/{vi,en}.json` HTTP 200; 10 module `styles.css` HTTP 200 (office bundle chứa CSS chuẩn hóa `.op-office-root`).
  - Cache headers BUG-789 intact: `/` + `/modules/*/main.js` + `/modules/*/styles.css` → `Cache-Control: no-cache`; root hashed asset `/main-Y5RMQDM7.js`, `/styles-4IQKZWCM.css`, `/chunk-DeJKb-hH.js` → `Cache-Control: public, max-age=31536000, immutable`.
- Smoke route SPA HTTP 200: `/`, `/login`, `/apps/{inventory,employee,workflow,form,attendance,catalog,document-template,org-structure,in-app-notification,office-webapp}`, `/settings/modules`, `/settings/system`, `/platform/tenants`.
- Giới hạn: Dev không có Playwright/Chromium; chưa chạy browser thật để đo bounding-box/overflow/console.error; QA thực hiện matrix đầy đủ.

### 4.5. Phạm vi hoàn tất DES-UI-S13-004 §7.2–§7.3 (4B)

Bảng raw control (baseline `HEAD` → hiện tại, đếm `<input>/<select>/<textarea>` trên toàn bộ HTML thuộc module; raw trước 4B theo work order khớp các số chính: office 309, attendance 63, form 61, doctpl 72, employee 14):

| Module / khu vực | File/màn đã hoàn thiện 4B | Raw baseline → hiện tại | Ngoại lệ còn lại (chi tiết §4.6) |
| :--- | :--- | :---: | :--- |
| **Employee** | `employee-screen.component.{html,ts}`: filter bar `app-filter-toolbar`/`app-filter-field`; toàn bộ drawer/tab form (profile, assignments, contracts, documents, reject reason, self fields, import) dùng `app-form-grid`/`app-form-field`/`app-form-actions` + shared controls; footer không che field; 1 `app-page-header`. | 14 → 3 | 3 file input upload/import |
| **Attendance** | `attendance-screen.component.{html,ts}`: 14 `app-filter-toolbar` desktop; toàn bộ request/lock/shift/leave/grant/bulk-assign/timesheet/import/kiosk PIN/kiosk device drawers dùng `app-form-grid` + shared control; 16 drawer footer `app-form-actions` giữ `data-testid`; mobile + kiosk control shared; 3 nhánh h1 loại trừ nhau: desktop PageHeader `attendance-screen-title`, mobile `attendance-screen-mobile-title`, kiosk `attendance-screen-kiosk-title` / `attendance-screen-kiosk-denied-title`. | 63 → 0 | Không |
| **Form** | `form-screen.component.{html,ts}`: filter toolbar, 20 `app-form-grid` cho builder/inspector/options/settings, option/repeater row căn cột + nút `pt-5`, `app-input-group` ref, 4 `app-form-actions` (3 drawer footer + builder), 2 static H1 preview → H2; `form-fill.component.{html,ts}`: 3 `app-page-header` theo trạng thái loading/submitted/form, dynamic grid/address/repeater/grid cells/shared control, `app-form-actions` footer, mobile full-width. | 61 → 16 | form-screen: 8 disabled preview mock (radio/checkbox/range); form-fill: 8 specialized native |
| **Document-template (12 HTML)** | `document-template-app`, `template-registry`, `batch-jobs`, `mail-log`, `output-history`, `settings`, `studio`, `verify`, `drawers/output-drawer`, `studio/source-editor`, `components/preview-renderer`, `components/visual-canvas`: 7 `app-page-header`, 7 `app-filter-toolbar`, 17 `app-form-grid`, section/actions/toggles/selects/inputs/textareas shared; studio toolbar/canvas control cùng chiều cao; preview/canvas không heading lặp. | 72 → 2 | 2 hidden file upload |
| **Workflow** | `workflow-screen.component.{html,ts}`: 3 `app-filter-toolbar` (inbox/flows/runs), builder config grid + actions, inspector `app-input-group`/`app-form-section`/`app-form-grid`/`app-form-actions`, assign/reassign user picker, task drawer section/grid/actions + footer chuẩn. | 0 → 0 | Không |
| **Office-webapp** | `office-webapp.component.{html,ts}`: thêm h1 document-state `office-webapp-title` (mutually exclusive với start `office-webapp-title`); 55 panel heading → `h2`; chuyển business settings, share/permission, ERP files, recent files, find/replace (nav + panel) sang shared control/`app-filter-toolbar`/`app-form-grid`/`app-form-actions`/toggle; generic 71 input + 23 select + 7 textarea + 22 toggle; CSS `.op-office-root` trong `src/frontend/web/src/styles.css` ép raw editor control đồng nhất 32px desktop / ≥40px mobile, thẳng hàng, không tràn; `ui/excel/excel-grid.component.html` giữ native cell editor. | 310 → 165 (office 309→164 + excel-grid 1) | Editor ribbon/formula/canvas/titlebar/property panel/popover & native đặc thù |
| **Catalog** | 10 HTML: shell, admin, API/edge/grants/import-export/item-detail/item/sync/type drawer dùng shared header/filter/grid/actions/control. | 1 → 1 | hidden file import |
| **Organization** | `org-structure`, `org-members`, `org-branch-access`, `department-graph-canvas` controls nút zoom/fit 32px/40px, drawer form/toggle/footer chuẩn. | 0 → 0 | Không |
| **Inventory** | Dynamic rows receipt/issue/transfer/stocktake/create/sku/stocktake: label/control/button thẳng cột, `app-form-grid` 4 cột giữ; picker/input-group/footer đồng bộ. | 10 → 6 | 5 picker component native + 1 checkbox chip |
| **In-app-notification** | `notification-screen`, `notification-settings`, `notification-bell`: audit shared header/filter/form, không raw control. | 0 → 0 | Không |
| **Core features** | Auth (`register-business` select company size shared), `role-matrix` scope select shared, audit toàn bộ `features/**` (settings/platform/auth/dashboard/account-drawer/public-form/kiosk): 1 `<h1>`/state; chỉ còn 1 file input avatar. | 7 → 1 | avatar file input |

- Shared cập nhật tương thích ngược (phục vụ 4B): `sharp-input` thêm `ariaLabel/dataTestId/title/maxlength/min/max/keydownEnter/blurred`; `sharp-select/sharp-textarea/sharp-button/sharp-toggle/date-field/month-field` thêm `ariaLabel`/`dataTestId`/`title`/`maxlength` theo nhu cầu; `drawer` giữ nguyên hành vi footer/padding; `styles.css` thêm rule scoped `.op-office-root`.
- **Không còn limitation lớn nào thuộc DES §7**; các ngoại lệ còn lại chỉ là control kỹ thuật/editor đã liệt kê minh bạch bên dưới.

### 4.6. Ngoại lệ raw control có chủ đích (không ẩn)

- **File input (hidden/technical picker):** Employee 3 (`employee-import-file`, import + upload hồ sơ); Document-template 2 (`doctpl-studio-office-upload`, `doctpl-settings-brands-upload`); Catalog 1 (import/export); Office 5 (`type=file` + `.op-hidden-input`); Core 1 (account avatar `account-detail-tab`). Lý do: native file picker bắt buộc, đã nằm trong nhãn/field/layout chuẩn, không thay được bằng shared text control.
- **Form preview/read-only mock:** `form-screen.component.html` 8 control disabled (radio, checkbox, range) trong builder live canvas + preview drawer — chỉ hiển thị preview, không phải field nhập liệu.
- **Form-fill specialized native:** `form-fill.component.html` 8 control: radio (`SINGLE_CHOICE`), checkbox (`MULTI_CHOICE`), radio matrix (`MATRIX`), hidden file (`FILE_UPLOAD`, `IMAGE_UPLOAD`), hidden (`HIDDEN`), color (`COLOR`), range (`SLIDER`). Lý do: input type chuyên biệt/ẩn không có trong bộ shared control.
- **Inventory picker native:** `inventory-bin-picker`, `inventory-lot-picker`, `inventory-sku-picker`, `inventory-warehouse-picker`, `inventory-serial-input` mỗi component 1 native control bên trong picker plugin (label/control/error anatomy đã chuẩn hóa class, giữ option ID/behavior theo DES §6.2); `inventory-create-drawer` 1 checkbox chip chọn ô kệ — ngoại lệ checkbox trong bảng/chip chọn.
- **Office-webapp editor (165):**
  - Editor ribbon/canvas/titlebar/chrome: `op-rb-select` 13 (font/size/margin/orientation/columns/zoom/border/line spacing…), `op-rb-metric-input`, `op-excel-filter-input`, `op-name-box`, `op-formula-input` (2), `op-xl-float-text`, `op-textbox-inline-edit` (2), `op-mini-select` (2), `op-status-zoom` (3), `op-title-input` (2 inline rename), `op-command-search` (2 global command), `op-sheet-rename-input`, `op-pdf-page-input`, `op-pdf-search-input`, `op-font-search-input`, `op-fn-search`, `input[type=color]` 18, `input[type=range]` 2, `input[type=checkbox]` 14, file 5, Excel inline cell `<textarea>` 1.
  - Editor property side panels/popovers (chart/pivot/table/conditional/validation/comment/notes/citation/mail-merge/arrangement/equation/picture/shape/table-props/print/pdf-ink/crop…): `op-share-select` 35, `op-share-input` 22+14 number+2 search+1 password+1 color, `op-comment-input` 6, text/number/textarea còn lại. Lý do: thuộc editor ribbon/canvas/property editor, giữ logic/ID/behavior; tất cả được CSS `.op-office-root` trong `src/frontend/web/src/styles.css` ép đồng nhất chiều cao 32px desktop / ≥40px mobile, thẳng hàng, không tràn; selector/checkbox/color/range có hit area chuẩn.
  - Các business panel đã chuyển sang shared: settings, share/permission, ERP files, recent files, find/replace, link/field form nhãn `op-hf-field` (71 input + 23 select + 7 textarea + 22 toggle).
- **Không có raw control trong** Attendance, Workflow, Organization, In-app-notification.
- **H1:** Attendance có 3 `<h1>` tĩnh nhưng thuộc 3 nhánh loại trừ nhau (desktop PageHeader / mobile / kiosk); Office có 2 `<h1>` `office-webapp-title` ở 2 state loại trừ nhau (start / document); các màn còn lại dùng `app-page-header` (render đúng 1 `<h1>`/state).

### 4.7. Việc QA cần kiểm chứng (retest BUG-790..793)

- Mở thật từng màn 10 module + core settings/platform/auth/public ở 1440×1000, 840×700, 390×844: đếm đúng **1 `<h1>`/state**, 0 title/subtitle lặp, 0 subtitle/banner dài; F5/Back/Forward/deep link giữ filter/tab/page.
- Đo alignment filter/toolbar (control + label + button cùng hàng/cao ±1px, actions thẳng control row, overflow ngang 0, touch ≥40px), đặc biệt Attendance 14 toolbar, Form, Document-template 7 toolbar, Office settings/share/ERP/recent, Core role-matrix.
- Đo form/drawer: label/control/button cùng cột, toggle có field chuẩn, input-group cùng hàng, footer không che field/nút cuối, validation single-display không xô lệch; kiểm Attendance 16 footer + kiosk/mobile, Form builder/options/fill, Document-template studio/source-editor/settings, Office settings/share/ERP, Employee drawer/tab, Inventory dynamic rows.
- Office-webapp: kiểm ribbon/canvas/toolbar đồng nhất chiều cao (desktop 32px, mobile ≥40px), không tràn; mở settings/share/ERP/recent/find-replace; mở file Excel/Word/PPT/PDF xác nhận logic editor không đổi; 0 `console.error`.
- Attendance: desktop/mobile/kiosk (public kiosk standalone) đúng 1 h1, control touch ≥40px, overflow 0; `data-testid` QA script cũ còn nguyên (`btn-*`, `tab-*`, `kiosk-*`, `m-*`).
- Form public `/public/forms/...`: 1 h1 mỗi trạng thái, dynamic rows/repeater/grid align, footer không che nút, mobile 390×844 overflow 0.
- Static/browser: raw-key 0 missing, 0 emoji UI, 0 `console.error`/404; warm-cache + token served `6382464525190145`, index MD5 `b7bf5cdfb3a6d9b9444fb0c80a03d6bc`, cache headers BUG-789; cập nhật ảnh mới vào TR canonical 8.7 (1 TR canonical/sprint).
- Lưu ý write scope: Dev không commit/push; toàn bộ thay đổi ở working tree; không sửa backend/API/DB/Flyway/nginx/build-web-sme/module-host loader/TR/TP/rules/guides.
