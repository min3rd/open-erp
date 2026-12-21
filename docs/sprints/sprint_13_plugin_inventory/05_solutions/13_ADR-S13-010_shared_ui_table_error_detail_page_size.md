# [ADR-S13-010] Chuẩn Shared UI: Footer Bảng Cố Định, Cỡ Trang Mặc Định 100, Lỗi Một Nơi Không Xô Lệch, Spacing Chi Tiết, Mã+Tên, Phân Tầng Nav/Tab & Mobile Off-Canvas

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint hoặc phạm vi | ADR-S13-010 / Quyết định kiến trúc (Bước 05) / Sprint 13 — `sprint_13_plugin_inventory`, Rework 5 (2026-12-19); shared `@shared` UI/services, Core web shell/screens, module UI (inventory + 9 module dùng shared), mobile consumer bị ảnh hưởng |
| Trạng thái / phiên bản / cập nhật | **Draft — Proposed (In Review)** (`Self-reviewed`; hướng/quyết định Owner-directed `Q-R5-01..04, 11..14, 16` 2026-12-19; PM gate DES `TASK-774` phần 2 Pending; khách hàng/reviewer độc lập Pending) / **0.1** / 2026-12-19 |
| Owner / reviewer | Solution Architect (`sdlc-architect`) / Self-reviewed; PM gate [TASK-774](../07_items/TASK-774_pm_gate_conf_des_rework5.md) 0.1 Pending; khách hàng/reviewer độc lập Pending |
| Đầu vào | [CONF-S13-005](../04_confirmation/05_CONF-S13-005_inventory_feedback_scope_and_ac.md) 0.1 §3/§4.4–§4.5/§8 · [HANDOFF-S13-REWORK5-ARCH](../07_items/00_HANDOFF-S13-REWORK5-ARCH.md) 0.1 §2 · [ANL-S13-007](../02_analysis/07_ANL-S13-007_navigation_and_role_home.md) 0.1 · [ANL-S13-009](../02_analysis/09_ANL-S13-009_shared_ux_table_form_session_mobile.md) 0.1 · [BENCH-S13-003](../03_benchmarks/03_BENCH-S13-003_inventory_feedback_benchmarks.md) 0.1 · [BUG-761](../07_items/BUG-761_detail_label_value_spacing.md) · [BUG-762](../07_items/BUG-762_table_footer_obscured_all_tables.md) · [BUG-763](../07_items/BUG-763_codes_only_display_missing_names.md) · [BUG-764](../07_items/BUG-764_duplicate_validation_error_layout_shift.md) · [BUG-766](../07_items/BUG-766_mobile_layout_menu_always_open.md) · [REFACTOR-31](../07_items/REFACTOR-31_default_page_size_100_and_rule_sync.md) · [SOL-S13-003](./10_SOL-S13-003_inventory_feedback_solution.md) 0.1 · [DES-UI-S13-003](../06_designs/ui/03_DES-UI-S13-003_inventory_feedback_ui.md) 0.1 · [DES-API-S13-004](../06_designs/api/04_DES-API-S13-004_inventory_feedback_api.md) 0.1 · [ui_ux_standards.md](../../../../.agents/rules/ui_ux_standards.md) §7–§8 · [AGENTS.md](../../../../AGENTS.md) · code baseline `486e18f5` (chỉ đọc) |
| Đọc trước / đọc tiếp | Đọc trước: [ANL-S13-007](../02_analysis/07_ANL-S13-007_navigation_and_role_home.md), [ANL-S13-009](../02_analysis/09_ANL-S13-009_shared_ux_table_form_session_mobile.md), [BUG-761](../07_items/BUG-761_detail_label_value_spacing.md)..[BUG-764](../07_items/BUG-764_duplicate_validation_error_layout_shift.md), [BUG-766](../07_items/BUG-766_mobile_layout_menu_always_open.md), [REFACTOR-31](../07_items/REFACTOR-31_default_page_size_100_and_rule_sync.md), [ui_ux_standards.md](../../../../.agents/rules/ui_ux_standards.md). Đọc tiếp: [DES-UI-S13-003](../06_designs/ui/03_DES-UI-S13-003_inventory_feedback_ui.md), [DES-ARCH-S13-003](../06_designs/architecture/03_DES-ARCH-S13-003_inventory_feedback_architecture.md), [SOL-S13-003](./10_SOL-S13-003_inventory_feedback_solution.md) |

> Mọi trích dẫn `file:line` là bằng chứng baseline `486e18f5` (chỉ đọc). Quyết định trong ADR này là thiết kế chờ PM gate DES; không sửa code/rule trong bước Architect; PM cập nhật `ui_ux_standards.md`/AGENTS tại `TASK-782`.

---

## 1. Bối cảnh & nguyên nhân gốc (đã kiểm chứng code)

| Mục | Nguyên nhân gốc | Dẫn chứng |
| :---: | :--- | :--- |
| 6a footer bảng | Shared `app-table` chỉ có `<thead>/<tbody>`, **không có footer slot/`tfoot`**; footer là `app-pagination` đặt rời ngoài vùng cuộn; mỗi màn tự sticky/chiều cao khác nhau (module-admin sticky trong `max-h`, tenant/sample-record không sticky); `settings-layout` `main overflow-y-auto`, `platform-layout` `min-h-screen` không khóa chiều cao; inventory data-view có mobile `min-height:30vh` đẩy footer ra ngoài | `src/frontend/shared/components/table/table.component.html`:1-49; `table.component.ts`:19-32; `src/frontend/shared/components/pagination/pagination.component.{ts,html}`; `plugins/inventory/web/src/app/components/inventory-data-view.component.html`:233-325; `plugins/inventory/web/src/styles.css`:82-84,118-120,196-198; `src/frontend/web/src/app/features/settings/settings-layout.component.html`:1,41-59; `platform-layout.component.html`:1-15; `src/frontend/shared/components/module-admin/module-admin.component.html`:134-244; `tenant-list.component.html`:42-171; `sample-record-list.component.html`:84-129 |
| 6b cỡ trang 100 | Mặc định 20 rải rác: shared `app-pagination` (`size=20`, options `[10,20,50,100]`), inventory data-view/list/audit (`SIZES [20,50,100,200]`, default 20, `size=20` bị xóa khỏi URL), backend `@DefaultValue("20")` + `DEFAULT_PAGE_SIZE=20`/`MAX_PAGE_SIZE=200`; `path-list-state.ts:21` pageSize 20; core/shared/mobile nhiều hằng 20 | `pagination.component.ts`:14-18; `inventory-data-view.component.ts`:131-132; `inventory-list-screen.component.ts`:78,192-195,937-940; `inventory-audit-screen.component.ts`:46,107-109,335-337; `InventorySupport.java`:18-32; `path-list-state.ts`:21; `platform-module-admin.component.ts`:76; `module-admin.component.ts`:86; `module-admin-query.ts`:33; `tenant-list.component.ts`:198; `platform-user-list.component.ts`:169; `audit-log-list.component.ts`:203; document-template pages; `organization.component.ts`:36; mobile `roles.page.ts`:77,113, `sample-records.page.ts`:52, `iam.service.ts`:117 |
| 5 spacing chi tiết | Grid chi tiết dùng `gap-0.5` (2px)/`gap-1` (4px) hoặc dòng `label:` cách 1 dấu cách; không chuẩn chung giữa drawer/màn | `inventory-warehouse-drawer.component.html`:158-168; `inventory-sku-drawer.component.html`:208; `inventory-list-screen.component.html`:258,296; `inventory-audit-screen.component.html`:105; `inventory-audit-json.component.html`:7; `inventory-transfer-drawer.component.html`:108; `inventory-stocktake-drawer.component.html`:60; `inventory-period-drawer.component.html`:70-103; `inventory-lot-drawer.component.html`:15-55; `inventory-confirm-summary.component.html`:7-20 |
| 7 mã chỉ có mã | Cột config chỉ code; DTO thiếu tên (`StockCardEntryDto`, `AgingRowDto`, `TransferDiscrepancyDto`, `StockBalanceDto` thiếu warehouse/bin name, `SerialDto` thiếu warehouse name...); detail/home/pickers không đồng nhất; home recent audit hiện raw `entity_type` + actor fallback | `inventory-screen-configs.ts`:278-289,310,341,369-370,247-251,442-455; `InventoryDtoEnricher.java`:405-462,691-728; `InventoryResponseDtos.java`:143-167; `inventory-list-screen.component.html`:259-305; `inventory-warehouse-drawer.component.html`:256-271; `inventory-home-screen.component.ts`:463-479; pickers `inventory-warehouse-picker.component.html`:19, `inventory-bin-picker.component.html`:19, `inventory-lot-picker.component.ts`:83-85, `inventory-sku-picker.component.html`:47-48 |
| 8 lỗi trùng/xô lệch | Shared `sharp-input/select/textarea` render `<p>` lỗi **có điều kiện** (`@if`) → đổi chiều cao field/form; `inventory-field-error` chèn trong luồng; `applyError` gán đồng thời fieldErrors + errorText + toast; duplicate `app-inventory-field-error`/ID (SKU `base_uom` 2 nhánh, location `zone` 2 nhánh); confirm-summary nhận `[error]` lặp | `sharp-input.component.html`:30-32; `sharp-select.component.html`:33-35; `sharp-textarea.component.html`:24-26; `inventory-field-error.component.html`:1-5; `inventory-warehouse-drawer.component.ts`:473-485; `inventory-warehouse-drawer.component.html`:106-108,185-187; `inventory-sku-drawer.component.ts`:478-522; `inventory-sku-drawer.component.html`:37,118-119,190; `inventory-location-drawer.component.ts`:181-194; `inventory-location-drawer.component.html`:71,88,110-114; `inventory-confirm-summary.component.html`:22-24 |
| 1 nav/tab | Desktop `inventory-nav` 5 nhóm/14 nút trộn 1 hàng `flex-wrap` nhãn `text-[10px]`; `app-tab-strip` 1 tầng không nhóm | `inventory-nav.component.ts`:31-76; `inventory-nav.component.html`:6-26; `tab-strip.component.{ts,html}`; `inventory-data-view.component.html`:220-231 |
| 2 home theo vai | Mọi vai cùng thứ tự task → quick; nút quick `size="sm"` outline; nhận diện vai chỉ bật/tắt khối, không đổi thứ tự; `showAdmin` loại user có `warehouse:manage`/`sku:manage` | `inventory-home-screen.component.ts`:107-141,490-504; `inventory-home-screen.component.html`:115-299,447-535 |
| 10 mobile layout | `settings-layout` và `platform-layout` luôn render `<aside>` trước `<main>`, chỉ `lg:flex-row`; dưới `lg` menu đẩy nội dung xuống; hamburger topbar mở `mobile-nav-drawer` tài khoản/apps khác menu section | `settings-layout.component.html`:1,20-24,26-39,41-62; `settings-layout.component.ts`:78-82; `platform-layout.component.html`:1-15; `platform-topbar.component.html`; `topbar.component.html`:47-75; `mobile-nav-drawer.component.ts`:85-102; `inventory-nav.component.ts`:142-146 (mẫu `?nav=1`) |

---

## 2. Quyết định

### D1 — Kiến trúc bảng shared: chỉ tbody cuộn, header/footer cố định (BUG-762)

- **`app-table` (`src/frontend/shared/components/table/table.component.{ts,html}`)** trở thành khung có chiều cao:
  - Root: `flex min-h-0 flex-1 flex-col overflow-hidden rounded-container border border-default bg-surface` + `id` wrapper giữ nguyên `tableId + '-wrapper'`.
  - Vùng cuộn: `<div class="min-h-0 flex-1 overflow-auto">` bọc `<table>`; `<thead class="sticky top-0 z-10 ...">` giữ nguyên (sticky theo vùng cuộn nội bộ); tbody như hiện tại (loading/empty/rows/context menu).
  - Footer slot: sau vùng cuộn, `<div [attr.id]="footerId() || null" class="shrink-0 border-t border-default bg-surface-muted"><ng-content select="[table-footer]"></ng-content></div>` — chỉ render khi có footer? Luôn render **chỉ khi** consumer chiếu `[table-footer]`; dùng CSS `has-[[table-footer]]`? Đơn giản: luôn render `<div>` rỗng `shrink-0` (không viền) khi không có nội dung → không chiếm chiều cao; hoặc `@if` không kiểm tra được content; dùng wrapper luôn có `min-h-0` + bên trong `[table-footer]` tự có viền `app-pagination`. Chốt: wrapper `shrink-0` luôn render, `app-pagination` bên trong có `border` riêng như hiện tại; `footerId` gắn vào wrapper để giữ ID canonical.
  - Input mới: `footerId = input<string>('')`; thêm `errorId`? không cần. Thêm `ariaLabel`? giữ nguyên.
  - Backward compatible: consumer không chiếu `[table-footer]` vẫn chạy (root có `min-h-0 flex-1` yêu cầu parent flex-height; nếu parent không có chiều cao, root co theo nội dung và `overflow-auto` không giới hạn → cần chuẩn hóa parent ở dưới).
- **`app-pagination` (`pagination.component.ts`)**:
  - `size = input<number>(100)`; `pageSizeOptions = input<number[]>([20, 50, 100, 200])`; giữ ID `paginationId`, `-size`, `-prev`, `-next`, `-label`, `totalId`; giữ touch `min-h-10 min-w-10`; không đổi structure.
- **Chuẩn hóa layout height chain:**
  - `settings-layout.component.html`: root `h-dvh overflow-hidden bg-surface-muted text-ink flex flex-col`; khối body `flex-1 flex flex-col min-h-0` (giữ `lg:flex-row`/`lg:flex-row-reverse`); `<main>` đổi từ `overflow-y-auto` → `flex min-h-0 flex-1 flex-col overflow-hidden p-2 sm:p-3` (hoặc giữ padding; bỏ `space-y-2` khỏi main). Các màn không phải bảng tự bọc `min-h-0 flex-1 overflow-y-auto space-y-2`; màn bảng/danh sách root `flex min-h-0 flex-1 flex-col overflow-hidden`.
  - `platform-layout.component.html` (Core web): root `h-dvh overflow-hidden flex flex-col`; body `flex-1 flex min-h-0 flex-col lg:flex-row`; `<main>` `flex min-h-0 flex-1 flex-col overflow-hidden p-2 sm:p-3`; các màn tương tự (bảng fill, màn khác scroll trong).
  - `inventory-data-view` root giữ `flex min-h-0 flex-1 flex-col`; bỏ `min-height:30vh` ở mobile (styles.css); đưa `<app-pagination>` vào `<app-table ... [footerId]="hostId() + '-footer'"><div table-footer>...</div></app-table>`; bỏ `<div [id]="hostId()+'-footer'">` ngoài để không trùng ID; giữ CSS safe-area `padding-bottom: calc(0.25rem + env(safe-area-inset-bottom))` trên `#...-footer` hoặc class `inventory-table-footer` (class, không target `#id` trong CSS — stable ID rule; dùng class `.inventory-data-view-footer` và `[footerId]` cho ID).
  - Mobile: `table` width `max-content; min-width:100%` trong vùng cuộn ngang nội bộ (giữ hiện trạng); footer luôn trong viewport vì root fill chiều cao `dvh`; không `overflow` ngang toàn trang.
- **Consumer bắt buộc rà/sửa** (chiếu pagination vào `[table-footer]` + bọc root đúng height chain):
  - Inventory: `inventory-data-view`, `inventory-audit-screen`.
  - Core web: `settings/modules/module-admin`, `platform/modules/platform-module-admin`, `platform/tenants/tenant-list`, `platform/tenants/module-switch-list`, `platform/users/platform-user-list`, `platform/audit-logs/audit-log-list`, `settings/sample-records/sample-record-list`, các trang document-template dùng `app-table` (`template-registry`, `batch-jobs`, `mail-log`, `output-history`, `settings`, `studio`), `platform/admins/platform-admin-list`.
  - Module khác dùng `app-table`/`app-pagination`: `attendance`, `catalog` (`catalog-admin`), `form`, `organization` (`org-structure`), `workflow`; mobile `pages/settings/roles/roles.page` (dùng `app-pagination`).
  - Quy ước chung: nếu màn không fill được height do nằm trong layout khác, bọc table + pagination trong container `flex min-h-0 flex-1 flex-col overflow-hidden` và đặt root màn trong chuỗi flex; QA xác nhận footer không bị che ở nhóm đại diện (AC-S13-005-06).

### D2 — Mặc định 100 bản ghi/trang UI, backend giữ default 20 (REFACTOR-31)

- **UI (web + module UI + mobile dùng `app-pagination`/path-list-state):** default `size=100`; options `[20, 50, 100, 200]`; **luôn gửi `size` tường minh** tới API (kể cả mặc định 100); đổi size → reset `page=0`; URL giữ `size` khi khác 100 (default 100 có thể bỏ khỏi URL; F5/Back/Forward vẫn khôi phục 100); `page` 0-indexed trên API như hiện tại.
- **Danh sách hằng cần đổi default → 100:**
  - `src/frontend/shared/components/pagination/pagination.component.ts` (`size=100`, options).
  - `src/frontend/shared/utils/path-list-state.ts` (`PATH_LIST_DEFAULTS.pageSize=100`).
  - `plugins/inventory/web/src/app/components/inventory-data-view.component.ts` (`size=100`; `pageSizeOptions` giữ `[20,50,100,200]`).
  - `plugins/inventory/web/src/app/screens/inventory-list-screen.component.ts` (`SIZES=[20,50,100,200]`; `size` default 100; `onSizeChange`: `next===100 ? null : next`; mọi chỗ gửi API dùng `this.size()`; các lời gọi nội bộ picker/option `size:20`/`size:50`/vòng lặp pageThrough **giữ** vòng lặp/không fix cứng 100 — xem ghi chú điều 25).
  - `plugins/inventory/web/src/app/screens/inventory-audit-screen.component.ts` (default 100, `onSizeChange` tương tự).
  - Core web: `module-admin-query.ts` (`MODULE_ADMIN_DEFAULT_PAGE_SIZE=100`), `module-admin.component.ts` (`size:100`), `platform-module-admin.component.ts`, `tenant-list.component.ts`, `platform-user-list.component.ts`, `audit-log-list.component.ts`, `organization.component.ts`, các trang document-template (`size = signal(100)`), các màn khác dùng `size=20` mặc định (rà grep).
  - Mobile: `roles.page.ts`, `sample-records.page.ts`, `iam.service.ts` default param, các màn dùng `app-pagination` (rà grep) — nếu `app-pagination` đã default 100 và consumer truyền cứng 20 thì đổi consumer; giữ tổng nhất quán.
  - `src/frontend/shared/services/catalog.service.ts` `DEFAULT_PAGE_SIZE=20` dùng cho option/pageThrough: **không** đổi bừa sang 100 vì đây là nạp dữ liệu liên module/danh mục (điều 25); nếu danh sách hiển thị cho người dùng qua service này thì truyền size tường minh từ UI; ghi rõ không sửa thành fix cứng 100.
- **Backend:** giữ **nguyên** `DEFAULT_PAGE_SIZE=20`, `MAX_PAGE_SIZE=200` (`InventorySupport.java`), `@DefaultValue("20")` mọi resource (inventory + core/shared) — **không** đổi default thành 100, **không** fix cứng `size=100` trong service (AGENTS điều 25); API vẫn nhận `size` tường minh trong `[1..200]` (giá trị >200 bị clamp hiện có; ghi rõ không cắt im lặng ở tầng UI vì UI chỉ gửi ≤200); nạp đầy đủ dùng `pageThrough`/phân trang chuẩn (không dùng default 100 thay pageThrough). Test backend với dữ liệu >100 bản ghi chứng minh `page=1&size=100` trả đúng phần còn lại + `total_items/total_pages` đúng.
- **Rule/tài liệu:** PM cập nhật [ui_ux_standards.md](../../../../.agents/rules/ui_ux_standards.md) §7.1 quy định rõ: **mặc định hiển thị UI = 100 bản ghi/trang**, lựa chọn `[20,50,100,200]`, gửi `size` tường minh, URL state; **phân biệt** backend default 20/MAX 200 và điều 25 AGENTS (không fix cứng `size=100` khi nạp dữ liệu liên module/danh sách trong service). PM cập nhật AGENTS.md ghi chú 2 khái niệm (TASK-782). `REFACTOR-31` chỉ Done khi rule + code + tài liệu đồng bộ + QA.

### D3 — Lỗi validation một nơi, không xô lệch layout (BUG-764)

- **Shared form controls (`sharp-input/select/textarea.component.{ts,html}`):**
  - Thêm input `errorId = input<string>('')` (ID phần tử lỗi; consumer truyền tường minh; fallback `inputId ? inputId + '-error' : null` nếu rỗng) và `reserveErrorSpace = input<boolean>(true)`.
  - **Bỏ** `<p>` lỗi có điều kiện `@if (error())`; thay bằng vùng lỗi **luôn render** ngay dưới control, chiều cao cố định `h-[18px]` (`block h-[18px] text-[11px] leading-[18px] text-danger truncate`), khi `reserveErrorSpace()` true (mặc định): nội dung `{{ error() }}` khi có, rỗng khi không (vẫn giữ 18px) → `height` field/form không đổi khi lỗi xuất hiện/biến mất; `title` = `error()` để xem đầy đủ; khi không có lỗi `aria-live` không đọc rỗng; `aria-describedby` chỉ gắn errorId khi có lỗi; `aria-invalid` true khi có lỗi. Controller không tạo ID ngẫu nhiên; nếu `errorId` rỗng thì không render `id` (nhưng consumer inventory luôn truyền).
  - Nếu `reserveErrorSpace=false` (consumer ngoài muốn compact) vùng vẫn render nhưng ẩn (`hidden`) khi không lỗi → layout shift chỉ ở consumer tự chọn; mặc định true theo yêu cầu chống shift toàn hệ.
  - `error` input giữ nguyên kiểu `string` (đã có) để tương thích consumer hiện có: các consumer đang truyền `[error]` sẽ tự có slot cố định; inventory bỏ component lỗi rời và truyền `[error]`.
- **Bỏ lặp trong inventory drawers:** xóa mọi `<app-inventory-field-error>` trong drawer/confirm (giữ component nếu còn dùng ở nơi không phải control, nhưng không dùng trùng control); truyền `[error]="fieldError('...')"` + `[errorId]="'...-error'"` vào `app-sharp-input/select/textarea`. Sửa trùng ID: SKU `base_uom` chỉ 1 chỗ hiển thị lỗi (hợp nhất hoặc chuyển slot control), location `zone` chỉ 1 `errorId` duy nhất; mọi `inputId`/`errorId` duy nhất trong DOM.
- **Vùng lỗi form/global cố định:** mỗi drawer form có 1 vùng lỗi global `id="<prefix>-form-error"` (hoặc giữ ID canonical `inventory-<prefix>-error` nếu test cũ yêu cầu) đặt **sau các field trong vùng cuộn**, luôn giữ chỗ `min-h-9` (36px) — rỗng khi không lỗi, render message khi có lỗi global; không dùng `@if` làm thay đổi vị trí field. `inventory-confirm-summary` thêm slot lỗi `min-h-5` cố định hoặc đặt trong vùng error của drawer; không lặp.
- **Quy tắc `applyError` toàn drawer (1 nguồn):**
  1. Map `ApiErrorResponse` qua `InventoryErrorMapper` (giữ i18n `errors[].code/params`, không dùng message tiếng Việt backend).
  2. Nếu có `mapped.fields` (field error): gán `fieldErrors` theo field (một lỗi/field; nếu backend trả nhiều lỗi cùng field thì ghép/hiển thị lỗi đầu hoặc nối ngắn — chốt hiển thị lỗi đầu, đủ i18n), **không** set `errorText`/global, **không** toast; focus trường lỗi đầu theo `fieldFocusOrder`; giữ dữ liệu người dùng.
  3. Nếu không có field error: set `errorText` (global) đúng 1 nơi; **không** toast trùng (toast chỉ dùng cho thành công, hoặc lỗi ngoài form không có vùng hiển thị như lỗi tải danh sách); không gọi `toast.error` trong `applyError`.
  4. Xóa field error/global khi người dùng sửa field hoặc đổi đối tượng/đóng drawer; lỗi server trùng mã (409) map `errors[].field` → inline field nếu backend gửi field, nếu không có field → global.
  5. Áp dụng cho tất cả drawer: warehouse, sku, location, create, receipt, issue, transfer, stocktake, period, lot, reverse, bin-freeze, audit; `inventory-confirm-summary` nhận `[error]` chỉ là global error (khi đã có field error truyền `''`).
- **Giữ/không đổi:** `InventoryErrorMapper`, `focusFirstInventoryField`, `role="alert"`, `aria-invalid`/`aria-describedby`, i18n key error; không đổi API `errors[]` backend (giữ 4 khuôn mẫu).

### D4 — Chuẩn spacing label–giá trị chi tiết (BUG-761)

- Thêm shared `src/frontend/shared/components/detail-list/detail-list.component.{ts,html}` + `detail-item.component.{ts,html}` (hoặc 2 selector `app-detail-list`/`app-detail-item` trong cùng thư mục, export `components/index.ts`).
  - `app-detail-list`: root `<dl>` class `grid grid-cols-1 gap-x-4 gap-y-1.5 text-xs sm:grid-cols-2` (desktop 2 cột; mobile 1 cột mỗi item full width; nếu cần 1 cột cả desktop thì consumer thêm class `sm:grid-cols-1`).
  - `app-detail-item`: `<div class="grid min-w-0 grid-cols-[minmax(6.5rem,8.5rem)_minmax(0,1fr)] items-start gap-x-3 sm:gap-x-4 py-0.5">` + `<dt class="text-[11px] font-medium leading-[18px] text-muted">` + `<dd class="min-w-0 break-words text-xs leading-[18px] text-ink">`; giá trị dài có `title` (nếu consumer truyền) hoặc `truncate` tùy chọn; rỗng hiển thị `—` qua key `COMMON_EMPTY_VALUE`; mono tùy chọn (`valueMono`).
  - Inputs: `labelKey` (bắt buộc), `value` (string|null), `valueId` (ID cho assert), `mono` (bool), `valueTitle` (string|null), `emptyKey` default `COMMON_EMPTY_VALUE`; không nhận input tên `id` nếu forward (dùng `valueId`/`itemId`).
  - **Số đo chốt:** label 11px/18px muted; value 12px/18px ink; gutter ngang 12px mobile (`gap-x-3`) / 16px desktop (`gap-x-4`); khoảng cách dọc giữa các item 6px (`gap-y-1.5` hoặc `space-y-1.5`); không dùng `gap-0.5`/`gap-1` cho cặp label–value; **không** nối `label:` + 1 dấu cách.
- Thay thế toàn bộ grid chi tiết/`label:` trong:
  - `inventory-warehouse-drawer` (`#inventory-warehouse-detail-info`), `inventory-sku-drawer`, `inventory-list-screen` (chi tiết tồn kho/thẻ kho), `inventory-audit-screen` + `inventory-audit-json`, `inventory-transfer-drawer`, `inventory-stocktake-drawer`, `inventory-period-drawer`, `inventory-lot-drawer`, `inventory-confirm-summary` (`dl` rows gap `justify-between gap-2` giữ label/value tách ≥12px), các picker detail/confirm nếu có; rà toàn bộ `plugins/inventory/web/src` các `gap-0.5`/`label:` còn lại.
  - Mobile: `overflow=0`, value wrap trong cột, không chồng chữ; label cột tối thiểu 6.5rem (104px) chừa ~270px+ giá trị trong 390px (drawer padding 2×16px → ~326px content: 104 + 12 + 210).

### D5 — Chuẩn hiển thị mã + tên (BUG-763)

- **Định dạng chốt:**
  - **Bảng:** thêm `cellType: 'code_name'` vào `InventoryCellType`/`inventory-data-view` (hỗ trợ cột cấu hình `codeField`, `nameField` hoặc quy ước `key` là field code + `nameKey` field tên). Render trong cùng ô:
    ```html
    <span class="flex min-w-0 flex-col leading-tight">
      <span class="font-mono text-[11px] text-ink truncate">{{ code || '—' }}</span>
      @if (name && name !== code) {
        <span class="text-[11px] text-muted truncate">{{ name }}</span>
      }
    </span>
    ```
    `title` = `code - name` (fallback `code`); không UUID; fallback name rỗng → chỉ code; cell vẫn `whitespace-nowrap`/truncate, row cao tự giãn tối thiểu 32px (hoặc giữ 32px với `leading-tight` 2 dòng ~26px + padding 2px = 30–32px).
  - **Detail / picker / confirm / context menu / tooltip / toast:** chuỗi `mã - tên` khi có tên khác mã; fallback `mã`; util shared `src/frontend/shared/utils/entity-display.ts`:
    ```ts
    export function entityLabel(code?: string | null, name?: string | null): string {
      const c = (code ?? '').trim();
      const n = (name ?? '').trim();
      if (!c) return n || '';
      return n && n !== c ? `${c} - ${n}` : c;
    }
    ```
    (không ghép chuỗi hiển thị trong template; dùng method/computed gọi util; i18n giữ cho nhãn, còn tên/mã là dữ liệu).
  - Mở rộng picker dùng chung format: kho `code - name`, SKU `sku_code - name` (hoặc giữ `name` + `sku_code` rõ ràng cùng format thống nhất `mã - tên`), lô `lot_no · expiry` (lot_no là mã; thêm SKU/tên nếu có), bin `code - name`, zone/rack `code - name`.
  - **Home “gần đây”:** `entity_type` thô → i18n `inventory.entity.<ENTITY_TYPE>` (map key cho `WAREHOUSE`, `WAREHOUSE_ZONE`, `WAREHOUSE_RACK`, `WAREHOUSE_BIN`, `SKU`, `LOT`, `VOUCHER`, `STOCKTAKE_SESSION`, `PERIOD_LOCK`, `CONFIG`, `TRANSFER_DISCREPANCY`, `APPROVAL_HISTORY`...; fallback `inventory.entity.UNKNOWN` never raw); actor: dùng `event.actor` name, fallback i18n `inventory.actor.unknown`.
  - **DTO/API:** backend bổ sung trường tên additive (chi tiết tại [DES-API-S13-004](../06_designs/api/04_DES-API-S13-004_inventory_feedback_api.md) §6): `StockBalanceDto` (`warehouse_name`, `bin_name`), `SerialDto` (`current_warehouse_name`), `StockCardEntryDto` (`sku_code`, `sku_name`, `warehouse_code`, `warehouse_name`, `bin_code`, `bin_name`, `lot_no`), `AgingRowDto` (`sku_name`), `TransferDiscrepancyDto` (`sku_name`), `PickingSuggestionDto` (`bin_name`), `ScanMatchDto` (`warehouse_name`, `bin_name`), `BinDto` (`zone_name`, `rack_name`, `is_active`), `RackDto` (`sort_order`, `grid_row`), `VoucherDto` (`warehouse_name`), `VoucherLineDto`/`StocktakeLineDto` (`bin_name`), `StocktakeSessionDto` đã có code/name. Enrich theo lô map (`InventoryDtoEnricher`, `ReportService`) không N+1; cột bảng cập nhật ở `inventory-screen-configs.ts` dùng `cellType:'code_name'` + `nameKey` thay cột code-only; detail/template cập nhật tương ứng.
  - Mobile/overflow: cell truncate + tooltip/title; không tràn `overflow=0`; i18n parity; Zero-Emoji.

### D6 — Phân tầng nav/tab & home theo vai (tóm tắt; chi tiết DES-UI-S13-003)

- **Nav desktop 2 tầng** (plugin `inventory`, không đổi manifest Core):
  - Tầng 1: 5 nhóm hiện có (`overview`, `catalog`, `documents`, `stock-reports`, `control`) render `button` `id="inventory-nav-group-btn-<group>"`, `aria-expanded` (nhóm active), `aria-controls="inventory-navbar-items"`, icon nhóm + nhãn i18n, active highlight token + underline; bấm nhóm → điều hướng màn đầu tiên được phép của nhóm (route-driven, giữ `?warehouse=` theo quy tắc hiện có).
  - Tầng 2: div `id="inventory-navbar-items"` chỉ render items của nhóm active, giữ ID `inventory-navbar-tab-<screen>` (button hoặc `app-sharp-button` giữ ID), `aria-current="page"` cho màn active, thêm icon + active underline; không quá 4 item/nhóm.
  - Không vỡ dòng: nhóm cuộn ngang/dropdown khi hẹp; desktop `1440×1000` gọn 2 hàng; mobile (`<md`, hiện `isMobile` matchMedia `max-width:767px`) giữ panel off-canvas `?nav=1` (ID hiện có + thêm ID nút nhóm `inventory-navbar-mobile-group-toggle-<group>`), focus trap dùng shared `focus-trap` (tách từ `DrawerComponent`), đóng khi chọn/Esc/backdrop, không chiếm chỗ khi đóng.
- **`app-tab-strip` mở rộng `groups`:** input optional `groups: Array<{id: string; labelKey: string; tabs: TabItem[]}>`; nếu có, render tầng 1 group tabs (`id="${hostId}-group-${groupId}"`, `role=tab`, `aria-selected`, `aria-controls`), tầng 2 tab strip của group active (`id="${tabIdPrefix}-tab-${tab.id}"` giữ quy ước hiện có); bàn phím Arrow/Home/End cả 2 tầng; `activeId` là tab id; chọn group → phát `activeChange` tab đầu của group (consumer ghi URL `?tab=`/`?report=`/`?auditTab=`); nếu không truyền `groups` giữ hành vi 1 tầng hiện tại. Áp dụng: drawer audit (`history`: timeline/approval; `detail`: diff/lineage; giữ key URL), drawer kho (`general`: info; `space`: locations), màn Lô/Serial (`lots/serials` 1 nhóm), Báo cáo (`xnt/aging` 1 nhóm) — cấu trúc rõ tầng, không đổi value URL canonical.
- **Home theo vai:** phân loại theo permission: `action-first` (V4: `voucher:post` && `stocktake:manage` && !`voucher:approve`) → `data-ops` (V3: `voucher:approve`) → `data-master` (V2: `warehouse:manage` || `sku:manage`) → `data-admin` (V1: `config:manage` || `period:manage` || `audit:read`) → fallback `data-ops`. Cùng API `overview`; đổi thứ tự/khối theo ma trận tại [DES-UI-S13-003](../06_designs/ui/03_DES-UI-S13-003_inventory_feedback_ui.md) §4; V1/V2 không còn bị `showAdmin` loại khi có quyền quản trị kho như logic cũ — hiển thị khối admin/health theo variant; V4 nút `size="lg"`, `variant="primary"` cho Nhập/Xuất/Chuyển/Kiểm kê, icon+nhãn, `min-h-12` (≥48px; touch ≥40px), grid 2 cột mobile / 3 cột tablet / 6 cột desktop (hoặc 3×2 lớn), giữ ID canonical `inventory-home-quick-*`; giữ skeleton/empty/error/retry/forbidden và URL state `?warehouse=`.
- **Mobile settings/platform (`settings-layout`, `platform-layout`):**
  - `< lg` (`<1024px`): `<aside>` `hidden lg:block` (hoặc `lg:flex`); thêm nút mở riêng `settings-mobile-nav-btn` (trong thanh dưới topbar, `lg:hidden`, `min-h-10 min-w-10`, icon menu + nhãn `COMMON_MENU` i18n, `aria-expanded`, `aria-controls="settings-mobile-nav-panel"`) / `platform-mobile-nav-btn` trong `platform-topbar` (tương tự, `aria-controls="platform-mobile-nav-panel"`); mở `app-drawer side="start"` `panelId="settings-mobile-nav-panel"` / `"platform-mobile-nav-panel"` với `isOpen` suy từ URL `?nav=1` (đọc `ActivatedRoute.queryParamMap`, ghi `router.navigate([], {relativeTo, queryParams:{nav: '1'|null}, queryParamsHandling:'merge'})`, F5/Back/Forward khôi phục); đóng khi chọn mục (drawer content `(click)` đóng + điều hướng), Esc/overlay do `app-drawer`; focus trap sẵn của `app-drawer`; `zIndex` 60 (trên topbar, không trùng `mobile-nav-drawer` z 70? chọn 60 để thấp hơn hoặc bằng; không mở đồng thời: nút section là nút riêng, không gọi `toggleMobileMenu`).
  - Desktop `>= lg`: giữ nguyên `navRail`/`navTop`/`navDrawer` theo preference như hiện tại; drawer layout cũ dùng `panelId="settings-menu-drawer"`? giữ hoạt động (chuyển `id` host thành `panelId` nếu sửa; không đổi ID test hiện có nếu có — ghi chú Dev rà).
  - Layout height chain theo D1 (root `h-dvh overflow-hidden flex flex-col`; body `min-h-0 flex-1`; main `min-h-0 flex-1 flex flex-col overflow-hidden`).

### D7 — Giữ chuẩn i18n/Zero-Emoji/stable ID

- Mọi nhãn/tooltip/`aria-label`/placeholder/chuỗi nội suy mới qua `vi`/`en` (4 file inventory parity + shared web/mobile key khi cần); không emoji Unicode; icon qua `app-icon`/SVG độc lập; `app-detail-list`/`app-table` không nhận input tên `id` (dùng `hostId`/`tableId`/`footerId`/`inputId`/`buttonId`/`panelId`/`valueId`); stable ID mới chi tiết tại DES-UI-S13-003 §12; không `.spec.ts`.

---

## 3. Ma trận ảnh hưởng consumer & kiểm chứng

| Nhóm thay đổi | File/lớp chính | Consumer bị ảnh hưởng | QA kiểm tối thiểu |
| :--- | :--- | :--- | :--- |
| Footer bảng/sticky | `app-table`, `app-pagination`, `settings-layout`, `platform-layout`, `inventory-data-view`, styles | Inventory data-view/audit; module-admin; platform module-admin/tenant-list/module-switch/user-list/audit-log; sample-record-list; document-template; attendance/catalog/form/org/workflow tables; mobile roles | AC-06: Desktop `1440×1000` + Mobile `390×844`, dữ liệu >1 trang, cuộn tbody, header+footer thấy; ảnh trước/sau từng nhóm; context menu/cột/đổi thứ tự còn chạy |
| Default size 100 | `app-pagination`, `path-list-state`, inventory data-view/list/audit, core/mobile defaults | Mọi màn danh sách dùng shared table/pagination | AC-07: seed >100 bản ghi: request `size=100` tường minh, options `[20,50,100,200]`, URL/F5/Back giữ size/page; backend test `total_items/total_pages`; 0 console.error |
| Spacing detail | `app-detail-list/item`, inventory drawers/list detail/confirm | Inventory drawer/màn chi tiết; nếu Core dùng thì rà | AC-05: screenshot Desktop/Mobile 9 nhóm màn; không `gap-0.5`/`label:`; `overflow=0` |
| Mã+tên | shared util, `inventory-data-view` `code_name`, configs, backend DTO/enricher | Inventory list/detail/home/pickers/context menu | AC-08: tên hiển thị + fallback rỗng; backend PG thật enrich không N+1; 0 UUID thô |
| Lỗi 1 nơi/không shift | `sharp-*`, `inventory-field-error` (bỏ lặp), `applyError`, `confirm-summary`, drawers | Toàn bộ form shared + toàn drawer inventory | AC-09: đo chiều cao trước/sau khi lỗi xuất hiện/biến mất; không ID trùng; `aria-invalid/describedby`; focus lỗi đầu; không toast lỗi field |
| Nav/tab/home | `inventory-nav`, `app-tab-strip`, `inventory-home-screen`, `inventory-data-view` | Module inventory; shared tab-strip consumer khác (không truyền `groups` vẫn như cũ) | AC-01/02: 2 tầng nhóm/mục, tab 2 tầng + keyboard + URL; 4 vai DOM khác nhau; mobile `?nav=1`, panel đóng mặc định |
| Mobile layout | `settings-layout`, `platform-layout`, `platform-topbar`, `app-drawer` (panelId/backdrop) | Mọi trang settings/platform/module-admin | AC-11: mobile menu ẩn mặc định, nút mở `>=40px`, `?nav=1` F5/Back/Forward, Esc/overlay/chọn mục, focus trap; desktop regression |

---

## 4. Rủi ro & biện pháp giảm thiểu

| Rủi ro | Mức | Giảm thiểu |
| :--- | :---: | :--- |
| Đổi height chain layouts làm trang không bảng (settings/platform) mất cuộn | Cao | Quy ước rõ: màn bảng root `min-h-0 flex-1 flex flex-col overflow-hidden`; màn khác bọc `min-h-0 flex-1 overflow-y-auto`; QA duyệt toàn bộ route settings/platform/module-admin desktop+mobile |
| `reserveErrorSpace=true` mặc định làm form Core/module khác cao thêm 18px/field | Trung bình | Chủ đích chống shift; QA đo form đại diện; consumer cần compact có thể `reserveErrorSpace=false` (không dùng cho inventory) |
| Sửa `app-table` projection `[table-footer]` ảnh hưởng consumer không chiếu | Trung bình | Giữ `contentChild(TemplateRef)` rowTemplate; slot `ng-content select="[table-footer]"` không bắt `<ng-template>`; build + QA đại diện |
| Backend default 20 vs UI 100 gây hiểu nhầm khi client không gửi size | Trung bình | UI luôn gửi `size` tường minh; PM ghi rõ 2 khái niệm trong rule/AGENTS; test API default 20 + explicit 100 |
| `pageThrough` bin/lưới quá lớn gây chậm | Trung bình | Dùng `size=200` (MAX) theo trang, hiển thị lỗi i18n nếu vượt ngưỡng an toàn 10.000; không cắt im lặng |
| Thay đổi `app-pagination` default 100 làm layout mobile nặng hơn | Trung bình | QA kiểm 100 dòng mobile `390×844` (cuộn bên trong, 0 overflow, thời gian phản hồi chấp nhận); virtualize không làm trong R5 |
| Sót consumer bảng mới không sửa root height | Trung bình | Danh sách consumer ở D1 + static grep `<app-table`/`app-pagination`; QA nhóm đại diện + liệt kê còn lại ở TR |

---

## 5. Điểm cần PM/khách hàng quyết khi gate DES

1. Chấp nhận mặc định `reserveErrorSpace=true` cho shared form controls (đổi chiều cao mọi form shared) hay chỉ bật cho inventory? Đề xuất: giữ default `true` toàn hệ theo thiết kế chống shift; ghi nhận ngoại lệ cho form compact.
2. Phạm vi “tất cả bảng” đúng danh sách consumer D1 (gồm document-template, các module khác dùng shared); QA kiểm đại diện + xác nhận không cần chụp hết mọi màn ngoài inventory.
3. Xác nhận `size` mặc định 100 trên mobile (theo `Q-R5-12`), options `[20,50,100,200]`, URL bỏ default 100 (F5 vẫn 100).
4. Xác nhận format hiển thị mã+tên: bảng 2 dòng `code` + `name`; nơi khác `mã - tên`; fallback mã.
5. PM cập nhật `ui_ux_standards.md` §7.1 + AGENTS (điều 23/25 ghi chú 2 khái niệm UI default 100 vs backend default 20) tại `TASK-782`; rule Leaflet tại ADR-S13-008.
6. Breakpoint mobile layout dùng `lg` (1024px) như hiện hành; xác nhận không cần đổi.

---

## 6. Lịch sử phiên bản

| Phiên bản | Ngày | Owner | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-19 | `sdlc-architect` | Chốt kiến trúc shared table footer/height chain, default UI 100 vs backend 20, error slot cố định + quy tắc 1 lỗi 1 nơi, shared detail spacing px, format mã+tên + DTO enrich, nav 2 tầng/tab groups/home theo vai, mobile off-canvas `?nav=1`, consumer matrix & rủi ro | Draft — Proposed (In Review, `Self-reviewed`; PM gate DES `TASK-774` phần 2 Pending; khách hàng/reviewer độc lập Pending) |
