# [DES-UI-S13-003] Thiết Kế UI/UX Rework 5 — Điều Hướng/Home Theo Vai, Bản Đồ Kho, Lưới Vị Trí, Shared Table/Error/Detail, Mã+Tên & Mobile Off-Canvas

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint hoặc phạm vi | DES-UI-S13-003 / Thiết kế UI/UX (Bước 06) / Sprint 13 — `sprint_13_plugin_inventory`, Rework 5 (2026-12-19); module `inventory` web, shared `@shared`, Core web settings/platform, mobile consumer liên quan |
| Trạng thái / phiên bản / cập nhật | **Draft — In Review** (`Self-reviewed`; chờ PM gate DES `TASK-774` phần 2; khách hàng/reviewer độc lập Pending) / **0.1** / 2026-12-19 |
| Owner / reviewer | Solution Architect (`sdlc-architect`) / Self-reviewed; PM gate [TASK-774](../../07_items/TASK-774_pm_gate_conf_des_rework5.md) 0.1 Pending; khách hàng/reviewer độc lập Pending |
| Đầu vào | [CONF-S13-005](../../04_confirmation/05_CONF-S13-005_inventory_feedback_scope_and_ac.md) 0.1 · [HANDOFF-S13-REWORK5-ARCH](../../07_items/00_HANDOFF-S13-REWORK5-ARCH.md) 0.1 · [SOL-S13-003](../../05_solutions/10_SOL-S13-003_inventory_feedback_solution.md) 0.1 · [ADR-S13-008](../../05_solutions/11_ADR-S13-008_map_grid_migration_and_third_party.md) 0.1 · [ADR-S13-009](../../05_solutions/12_ADR-S13-009_session_refresh_sliding_rotation.md) 0.1 · [ADR-S13-010](../../05_solutions/13_ADR-S13-010_shared_ui_table_error_detail_page_size.md) 0.1 · [DES-ARCH-S13-003](../architecture/03_DES-ARCH-S13-003_inventory_feedback_architecture.md) 0.1 · [DES-DB-S13-004](../db/04_DES-DB-S13-004_inventory_feedback_db.md) 0.1 · [DES-API-S13-004](../api/04_DES-API-S13-004_inventory_feedback_api.md) 0.1 · [DES-UI-S13-002](./02_DES-UI-S13-002_inventory_rework4_ux_ui.md) 0.2 (nền Rework 4, giữ ID canonical) · [ANL-S13-007](../../02_analysis/07_ANL-S13-007_navigation_and_role_home.md) 0.1 · [ANL-S13-008](../../02_analysis/08_ANL-S13-008_warehouse_map_and_location_grid.md) 0.1 · [ANL-S13-009](../../02_analysis/09_ANL-S13-009_shared_ux_table_form_session_mobile.md) 0.1 · [BENCH-S13-003](../../03_benchmarks/03_BENCH-S13-003_inventory_feedback_benchmarks.md) 0.1 · [BUG-761](../../07_items/BUG-761_detail_label_value_spacing.md)..[BUG-766](../../07_items/BUG-766_mobile_layout_menu_always_open.md) · [REFACTOR-31](../../07_items/REFACTOR-31_default_page_size_100_and_rule_sync.md) · [TASK-775](../../07_items/TASK-775_inventory_tabs_navigation_grouping.md)..[TASK-778](../../07_items/TASK-778_inventory_location_grid_config.md) · [ui_ux_standards.md](../../../../../.agents/rules/ui_ux_standards.md) §3, §7, §8 · [AGENTS.md](../../../../../AGENTS.md) · code baseline `486e18f5` (chỉ đọc) |
| Đọc trước / đọc tiếp | Đọc trước: [CONF-S13-005](../../04_confirmation/05_CONF-S13-005_inventory_feedback_scope_and_ac.md), [SOL-S13-003](../../05_solutions/10_SOL-S13-003_inventory_feedback_solution.md), [ADR-S13-008](../../05_solutions/11_ADR-S13-008_map_grid_migration_and_third_party.md), [ADR-S13-009](../../05_solutions/12_ADR-S13-009_session_refresh_sliding_rotation.md), [ADR-S13-010](../../05_solutions/13_ADR-S13-010_shared_ui_table_error_detail_page_size.md), [DES-API-S13-004](../api/04_DES-API-S13-004_inventory_feedback_api.md), [DES-ARCH-S13-003](../architecture/03_DES-ARCH-S13-003_inventory_feedback_architecture.md), [DES-UI-S13-002](./02_DES-UI-S13-002_inventory_rework4_ux_ui.md). Đọc tiếp: [TRACE-S13-001](../01_TRACE-S13-001_ac_traceability.md) 0.3 |

> Tài liệu là **thiết kế** (chưa triển khai/kiểm chứng). Mọi hành vi Desktop `1440×1000` / Mobile `390×844`, `overflow=0`, touch `>=40px`, 0 `console.error`, ảnh TR sẽ do Dev/QA kiểm chứng sau PM gate DES. Không sửa code/rule/item/TR trong bước Architect.
>
> **Addendum 2026-12-21:** quy chuẩn dùng chung Screen Header / Information Copy / Filter & Toolbar / Form Layout cho `BUG-790..793` (Follow-up 4) được thiết kế tại [DES-UI-S13-004](./04_DES-UI-S13-004_shared_screen_header_filter_toolbar_form_layout.md); tài liệu này giữ nguyên lịch sử và phạm vi Rework 5, không thay đổi các quyết định đã nêu.

---

## 1. Nguyên tắc chung & ma trận route/URL state

### 1.1. Nguyên tắc bắt buộc

- **High-density/sharp:** giữ `text-xs` (12px)/`text-[11px]`, padding `p-1`/`p-2`, `gap-1`/`gap-1.5`; `rounded-none`/`rounded-sm` mặc định; **cấm** `rounded-xl`/`rounded-full` (kể cả marker bản đồ dùng hình vuông/gắn `rounded-none`), zero emoji (chỉ `app-icon`/SVG độc lập), 100% i18n `vi`/`en` parity, không inline template (`.html` riêng), không `.spec.ts`.
- **Anti-modal & route-driven:** mọi tab/filter/page/size/drawer/stepper/chế độ xem/nhánh menu lưu URL hai chiều (F5/Back/Forward khôi phục), cấm giữ thuần `signal()` cục bộ. Không dùng modal popup; dùng drawer/stacked drawer/nested route.
- **Stable ID:** `<module>-<screen>-<element>[-<key>]`, ASCII kebab-case; component shared khai báo đúng 1 input id chuyên biệt (`inputId`/`buttonId`/`panelId`/`hostId`/`tableId`/`footerId`/`valueId`) và forward xuống đúng 1 phần tử native; cấm input tên `id`, cấm ID ngẫu nhiên/trùng/text hiển thị làm selector, cấm CSS target `#id` (style bằng class). Giữ ID canonical hiện có (danh sách ở §12); ID mới không trùng.
- **Bảng dữ liệu (Mục 7 ui_ux_standards):** filter/sort/ẩn-hiện cột/đổi thứ tự cột/số hàng/trang ghi URL; context menu chuột phải đầy đủ (fallback `⋮` mobile `>=40px`); sticky header/footer, chỉ tbody cuộn; giữ `app-table` shared, không thư viện bảng ngoài.
- **Breakpoint:** Desktop kiểm `1440×1000` (`>= lg` 1024px sidebar settings/platform; inventory desktop `>= 768px` theo `isMobile` matchMedia hiện tại); Mobile kiểm `390×844` (`< lg`), `overflow=0` toàn trang, touch target plugin/shared mới `>=40px`, safe-area.
- **Loading/empty/error:** mọi mục/màn mới có skeleton/loading, empty i18n, error + retry, forbidden/disabled theo quyền; 0 số liệu/UUID/ISO raw/key/emoji; 0 `console.error` do app.
- **Không phá contract/ID canonical:** route 14 màn giữ nguyên: `/apps/inventory/{home,warehouses,skus,lots,stock,receipts,issues,transfers,stocktakes,stock-card,reports,policy,period-locks,audit}`; drawer/list state hiện có giữ param chuẩn (bổ sung param mới ở §1.2).

### 1.2. Ma trận route & query state (mới/giữ)

| Màn/khu vực | Route/param | Giá trị | Nguồn sử dụng | Ghi chú |
| :--- | :--- | :--- | :--- | :--- |
| Inventory shell | `/apps/inventory/<screen>` + `?warehouse=<code>` | 14 screen canonical; giữ `?warehouse=` theo `KEEP_WAREHOUSE_SCREENS` | `inventory-plugin-shell.component.ts`:55-63,235-252 | Không đổi canonical; nhóm active suy từ screen |
| Mobile nav inventory | `?nav=1` | Có/không | `inventory-nav.component.ts`:142-178 | Giữ pattern; panel đóng mặc định |
| List/view | `?tab=`, `?report=`, `?auditTab=`, `?view=`, `?zone=`, `?gridBin=`, `?gridWizard=1` | `tab=info|locations`; `report=xnt|aging`; `auditTab=timeline|diff|lineage|approval`; `view=grid|list`; `zone=<zoneId>`; `gridBin=<binId>`; `gridWizard=1` | `inventory-list-state.service.ts` (mở rộng `LIST_QUERY_KEYS` thêm `view`,`zone`,`gridBin`,`gridWizard`) | Default `view=grid` khi khu có dữ liệu lưới; fallback list; `gridWizard=1` mở stacked drawer; F5/Back/Forward khôi phục |
| Paging | `?page=`, `?size=` | `page` 0-indexed; `size ∈ {20,50,100,200}`; **default 100** bỏ khỏi URL khi =100 | `inventory-list-screen.component.ts` | Truyền `size` tường minh tới API; đổi size reset page |
| Drawer | `?drawer=warehouse|sku|...&id=<entityId>&edit=1&confirm=...` | Giữ canonical hiện có | `inventory-list-screen.component.ts` | Mở tab locations: `?tab=locations`; mở wizard: thêm `gridWizard=1` |
| Settings/Platform mobile nav | `?nav=1` | Có/không | `settings-layout.component.ts`, `platform-layout.component.ts` (mới xử lý router query) | Đóng bằng chọn mục/Esc/overlay; F5/Back/Forward |
| Login redirect | `/login?expired=true&returnUrl=<encoded>` | Giữ | shared `SessionRefreshService`/core web | Redirect 1 lần khi refresh thất bại |

---

## 2. Điều hướng phân tầng & tab nội màn (`AC-S13-005-01`, `TASK-775`, `BUG-766` liên quan)

### 2.1. Cấu trúc 5 nhóm cấp 1 + cấp 2 (desktop `inventory-nav`)

| Nhóm cấp 1 (`key`) | Nhãn i18n (đã có) | Mục cấp 2 (screenKey — nhãn i18n đã có) | Permission hiệu lực | ID nhóm/mục |
| :--- | :--- | :--- | :--- | :--- |
| `overview` | `inventory.nav.group.overview` | `home` (`inventory.nav.item.home`) | `inventory:stock:read` | `inventory-nav-group-btn-overview`, `inventory-navbar-tab-home` |
| `catalog` | `inventory.nav.group.catalog` | `warehouses`, `skus`, `lots` | `warehouse:read`; `sku:read`; `sku:read` | `inventory-nav-group-btn-catalog`, `inventory-navbar-tab-warehouses/skus/lots` |
| `documents` | `inventory.nav.group.documents` | `receipts`, `issues`, `transfers`, `stocktakes` | `voucher:read` | `inventory-nav-group-btn-documents`, `inventory-navbar-tab-receipts/issues/transfers/stocktakes` |
| `stock-reports` | `inventory.nav.group.stock_reports` | `stock`, `stock-card`, `reports` | `stock:read` | `inventory-nav-group-btn-stock-reports`, `inventory-navbar-tab-stock/stock-card/reports` |
| `control` | `inventory.nav.group.control` | `policy`, `period-locks`, `audit` | `config:manage`; `period:manage`; `audit:read` | `inventory-nav-group-btn-control`, `inventory-navbar-tab-policy/period-locks/audit` |

**Desktop (desktop `>=768px`, kiểm `1440×1000`):**
- Tầng 1 `nav#inventory-navbar` → `div#inventory-navbar-groups` (class `flex flex-wrap items-center gap-1 px-2 pt-1`): 5 nút nhóm dạng `app-sharp-button` (hoặc `<button>` plugin-owned có `id`) `buttonId="inventory-nav-group-btn-<group>"`, `size="sm"`, `shape="sharp"`, variant `primary` khi active / `ghost` khi không; icon nhóm qua `app-icon` (giữ icon `inventory-group-<key>` hoặc icon đại diện: overview `home`, catalog `grid`, documents `file-text`, stock-reports `database`, control `shield`) + nhãn; `title`/`aria-label` i18n; `aria-expanded="true|false"` (nhóm active true), `aria-controls="inventory-navbar-items"`.
- Tầng 2 `div#inventory-navbar-items` (class `flex flex-wrap items-center gap-1 px-2 pb-1 border-t border-default/60` hoặc border-top nhẹ): chỉ render các item thuộc nhóm active (nhóm của `activeScreen()`); mỗi item `app-sharp-button` giữ `buttonId="inventory-navbar-tab-<screen>"`, `size="sm"`, `shape="sharp"`, variant `primary` khi active / `outline` (hoặc `ghost`) khi không, icon + nhãn; `aria-current="page"` khi active (bổ sung binding `[attr.aria-current]` — hiện chưa có); active có underline/border-accent + icon/label đậm, không chỉ dựa vào màu.
- Hành vi nhóm: bấm nhóm → tính `firstAllowedItem(group)` (mục đầu tiên còn lại sau lọc permission) và phát `navigate(screenKey)` (điều hướng route chuẩn, giữ `?warehouse=` theo `onScreenChange` hiện có); không lưu `openGroup` signal tách rời route. Nếu bấm nhóm đang active → không đổi gì (hoặc cuộn tới đầu nếu cần), không toggle ẩn items (tránh mất ngữ cảnh).
- Nhóm rỗng sau lọc permission bị ẩn hoàn toàn (như hiện tại). Màn deep-link ngoài quyền → giữ `canReadScreen`/forbidden hiện có.
- Giữ `inventory-nav-scroll` horizontal scroll khi hẹp; desktop không vỡ dòng thành dải 14 nút: tối đa 5 nút tầng 1 + ≤4 nút tầng 2 = 2 hàng gọn; tầng 2 có `border-t` nhẹ.

**Mobile (`<768px`, kiểm `390×844`):**
- Giữ nút `inventory-navbar-btn-mobile-menu` (`>=40px`), panel off-canvas `inventory-navbar-mobile-panel` chỉ render khi `isMobile() && navOpen()` (URL `?nav=1`), backdrop `inventory-navbar-mobile-backdrop`, nút đóng `inventory-navbar-mobile-close`, hint `inventory-navbar-mobile-hint` (đã có).
- Nhóm accordion mobile: thêm `id="inventory-navbar-mobile-group-toggle-<group>"` cho `<button>` toggle nhóm (hiện chưa có id), `aria-expanded`, `aria-controls="inventory-navbar-mobile-group-body-<group>"`; body `id="inventory-navbar-mobile-group-body-<group>"`; item giữ `inventory-navbar-tab-<screen>` (desktop không render đồng thời nên không trùng ID); panel đóng mặc định, không chiếm chỗ; chọn item → đóng panel (xóa `nav`) + điều hướng; Esc/backdrop đóng; focus trap dùng shared `focus-trap` util (bẫy Tab trong panel khi mở, trả focus về nút menu khi đóng).
- Panel `max-h-dvh`, vùng groups `min-h-0 flex-1 overflow-y-auto`, items `min-h-10` (`>=40px`).

### 2.2. Tab nội màn 2 tầng — shared `app-tab-strip` (`groups`)

**Contract mở rộng `app-tab-strip` (backward compatible):**

```ts
export interface TabItem { id: string; labelKey: string; icon?: string; badge?: string; disabled?: boolean; }
export interface TabGroup { id: string; labelKey: string; tabs: TabItem[]; }
// inputs hiện có: hostId, tabIdPrefix, tabs, activeId; outputs: activeChange
// input mới: groups = input<TabGroup[] | null>(null)
```

- Khi `groups` có phần tử:
  - Tầng 1 `<div role="tablist" [attr.aria-label]="..." [id]="hostId() + '-groups'" class="flex items-stretch gap-0.5 overflow-x-auto border-b border-default bg-surface-muted">`: nút nhóm `[id]="hostId() + '-group-' + group.id"`, `role="tab"`, `aria-selected` nhóm chứa `activeId`, `tabindex` 0 cho nhóm active/−1 khác, click → chọn tab đầu của nhóm (phát `activeChange`), bàn phím ArrowLeft/Right/Home/End chuyển nhóm; class active `border-b-2 border-accent text-ink font-semibold`, không active `text-muted`.
  - Tầng 2: `app-tab-strip` con (hoặc render tương đương) chỉ gồm tabs của group active, `<div role="tablist" [id]="hostId() + '-tabs'">`, nút tab `[id]="tabIdPrefix() + '-tab-' + tab.id"` (giữ quy ước hiện có), `role="tab"`, `aria-selected`, `aria-controls`, `tabindex`, ArrowLeft/Right/Home/End (giữ `onKeydown` hiện có, mở rộng 2 tầng), click phát `activeChange(tab.id)`; tầng 1 thay đổi group chỉ phát `activeChange(tab đầu của group)`, consumer ghi URL; không giữ group state riêng (group active suy từ `activeId`).
  - Nhãn nhóm/tab i18n `labelKey`; icon `app-icon`; zero emoji; touch mobile `min-h-10 min-w-10`.
- Khi `groups` null/rỗng: render như hiện tại 1 tầng (không phá consumer khác).

**Áp dụng inventory:**

| Màn/drawer | `groups` | Tab keys/value URL (giữ canonical) | Param |
| :--- | :--- | :--- | :--- |
| Drawer kho (`inventory-warehouse-tabs`) | `general`: `{labelKey:'inventory.warehouse.tab.group_general', tabs:[info]}`; `space`: `{labelKey:'inventory.warehouse.tab.group_space', tabs:[locations]}` | `info` (`Thông tin`), `locations` (`Vị trí`) | `?tab=info|locations` |
| Drawer audit (`inventory-audit-tabs`) | `history`: `{tabs:[timeline, approval]}`; `detail`: `{tabs:[diff, lineage]}` | `timeline`, `approval`, `diff`, `lineage` | `?auditTab=` (giữ key hiện có; `approval` giữ logic omit default hiện có) |
| Màn Lô/Serial (`inventory-lot-tabs`) | 1 nhóm `lots`: tabs `lots`, `serials` | `lots`, `serials` | `?tab=lots|serials` (giữ) |
| Màn Báo cáo (`inventory-report-tabs` hoặc filter select hiện có) | 1 nhóm `reports`: tabs `xnt`, `aging` (thay/bổ sung select filter `report` bằng tab strip nếu giữ filter option đồng bộ URL) | `xnt`, `aging` | `?report=` (giữ; chấp nhận cả select filter hiện có đồng bộ 2 chiều) |

- Các drawer khác (`sku`, `lot`, `period`, `issue`, `receipt`, `transfer`, `stocktake`) nếu chưa có tab: giữ form/stepper hiện có (không thêm tab rỗng); stepper dùng `app-inventory-stepper` giữ nguyên.
- Mọi tab phải có tác dụng thật; nếu chưa có nội dung thì ẩn/ghi rõ (không để tab chết).

---

## 3. Home theo vai (`AC-S13-005-02`, `TASK-776`)

### 3.1. Nhận diện vai & biến thể

Thay `isOperatorLike`/`isApprover` rời rạc bằng computed `homeVariant()` (dựa `InventoryPermissionService.has`):

| Ưu tiên | Biến thể (`homeVariant`) | Điều kiện permission (AND/OR) | Vai đại diện |
| :---: | :--- | :--- | :--- |
| 1 | `action-first` | `inventory:voucher:post` **và** `inventory:stocktake:manage` **và** **không** `inventory:voucher:approve` | V4 — Nhân sự vận hành |
| 2 | `data-ops` | `inventory:voucher:approve` | V3 — Quản lý vận hành |
| 3 | `data-master` | `inventory:warehouse:manage` **hoặc** `inventory:sku:manage` | V2 — Quản trị kho |
| 4 | `data-admin` | `inventory:config:manage` **hoặc** `inventory:period:manage` **hoặc** `inventory:audit:read` | V1 — Quản trị hệ thống |
| 5 | Fallback `data-ops` | Không khớp trên | User nhiều quyền/khác |

- User nhiều quyền dùng thứ tự ưu tiên trên; không ẩn chức năng nào được phép (mọi khối đúng quyền vẫn render, chỉ khác thứ tự/độ nổi bật; nút quick V1/V2/V3 đặt cuối, không mất).
- Ghi `[attr.data-home-variant]="homeVariant()"` trên `#inventory-home-content` để QA/static kiểm; không đổi `id="inventory-home-screen"`/`inventory-home-content`.
- Không API mới: dùng `getWorkspaceOverview(warehouseId)` hiện có (các khối `receipts/issues/transfers/stocktakes/master_data/policy/controls/recent_audit/permissions/generated_at`); `showAdmin` cũ loại user có `warehouse:manage`/`sku:manage` — bỏ điều kiện loại trừ đó cho V1 (`data-admin` hiển thị khối admin theo quyền; V2 hiển thị master data + nút quản trị + checklist).
- Trạng thái chung giữ nguyên: `inventory-home-skeleton`, `inventory-home-empty`, `inventory-home-error` + `inventory-home-btn-retry`, `inventory-home-warehouse-forbidden` + `inventory-home-btn-clear-warehouse`, `inventory-home-warehouse-picker`, `inventory-home-btn-refresh`, `inventory-home-btn-help`, scan box `inventory-home-scan-box`/`-input`/`-btn`/`-error`/`-match`, toast stack; mọi biến thể dùng chung các khối này.

### 3.2. Ma trận thứ tự khối & hiển thị (từ trên xuống)

| Thứ tự | `data-admin` (V1) | `data-master` (V2) | `data-ops` (V3) | `action-first` (V4) | Fallback |
| :---: | :--- | :--- | :--- | :--- | :--- |
| 1 | **Sức khỏe module & phân quyền**: khối admin mở rộng (`#inventory-home-section-admin` nội dung V1: module `inventory-home-v1-card-module`/`-btn-modules`, roles `inventory-home-v1-card-roles`/`-btn-roles`, permission chips `inventory-home-v1-permission-<key>`, checklist `inventory-home-setup-checklist`/`inventory-home-v1-check-<key>`, nút policy/audit; thêm tiêu đề `inventory-home-v1-health-title` i18n) | **Số liệu master data**: `#inventory-home-section-setup` (checklist + nút `inventory-home-btn-manage-warehouses/skus/lots`) + `#inventory-home-section-master-data` (cards `inventory-home-card-master-*`, tổng bin `inventory-home-master-bins-total`) | **Task/KPI ưu tiên**: `#inventory-home-section-task` (task cards hiện có; card ưu tiên `emphasize` cho `reviewing`, `open_discrepancies`, phiếu chờ/treo; V3 nhãn/điểm nhấn duyệt/lệch/kiểm kê) | **Nút hành động lớn, highlight**: `#inventory-home-section-quick` (variant V4, xem §3.3) | **Task** `#inventory-home-section-task` |
| 2 | Policy/Controls summary: `#inventory-home-section-policy` (nếu `o.policy`) + `#inventory-home-section-controls` (nếu `o.controls`) | Policy/Controls summary (`policy` + `controls`) | Policy/Controls summary gọn (`policy` + `controls`) | Ô quét `#inventory-home-section-scan` (giữ vị trí dưới nút hành động; scan box hiện ở toolbar vẫn giữ) | **Quick** `#inventory-home-section-quick` (variant mặc định) |
| 3 | Recent audit `#inventory-home-section-recent-audit` (nếu `o.recent_audit`) | Recent audit | Master data/setup gọn (`setup` + `master-data` nếu có) | **“Việc của tôi”**: `#inventory-home-section-task` (tiêu đề `inventory.home.section.tasks.mine` + hint `inventory.home.section.tasks.mine_hint`; task cards theo kho) | Setup `#inventory-home-section-setup` |
| 4 | Setup/master data (`setup` + `master-data`) nếu có | Task cards (`task`) | Recent audit | Policy/Controls gọn (nếu có) | Policy/Controls |
| 5 | Task cards (`task`) | Quick actions thứ cấp (`quick` variant mặc định) | Quick actions thứ cấp | Recent audit | Recent audit |
| 6 | Quick actions thứ cấp (nếu có quyền) | — | — | — | — |

- Khối nào thiếu dữ liệu/quyền thì không render (không khung rỗng); nếu không còn khối nào → `inventory-home-empty`; mọi khối giữ ID canonical hiện có; không trộn ID mới thay ID cũ.
- Khối admin V1 hiển thị cả khi user có `warehouse:manage`/`sku:manage` nếu rơi vào V1 (hiếm vì V2 ưu tiên trước; user chỉ có `config:manage`/`audit:read` không có quản trị kho → V1); nếu V1 không có `policy`/`recent_audit` vẫn hiển thị phần admin với dữ liệu `permissions` từ overview (không yêu cầu `o.policy != null` như `showAdmin` cũ; nếu overview lỗi/không có → error/empty hiện có).
- Recent audit: `entity_type` hiển thị nhãn i18n `inventory.entity.<TYPE>` (fallback `inventory.entity.UNKNOWN`), actor theo tên (`event.actor` nếu không phải UUID), thời gian `formatDate`; không raw enum/UUID.

### 3.3. Nút hành động V4 (to & highlight)

| Nút (`buttonId` canonical) | Nhãn i18n (đã có) | Icon | Variant/Size/Class | Hành động |
| :--- | :--- | :--- | :--- | :--- |
| `inventory-home-quick-receipt` | `inventory.home.quick.receipt` | `download` | `size="lg"`, `variant="primary"`, `shape="sharp"`, `[fullWidth]="true"`, class `inventory-home-action-btn min-h-12 lg:min-h-14 text-sm` | `quickReceipt()` như hiện tại (phân quyền & fallback danh sách giữ nguyên) |
| `inventory-home-quick-issue` | `inventory.home.quick.issue` | `upload` | như trên | `quickIssue()` |
| `inventory-home-quick-transfer` | `inventory.home.quick.transfer` | `send` | như trên | `quickTransfer()` |
| `inventory-home-quick-stocktake` | `inventory.home.quick.stocktake` | `check-square` | như trên | `quickStocktake()` |
| `inventory-home-quick-search` | `inventory.home.quick.search` | `search` | `size="lg"`, `variant="outline"`, class `inventory-home-action-btn min-h-12 lg:min-h-14 text-sm border-accent` | `go('stock')` |
| `inventory-home-quick-scan` | `inventory.home.quick.scan` | `maximize-2` | như search | `quickScan()` (focus `inventory-home-scan-input`) |

- Layout nút: `#inventory-home-section-quick` (V4) có `id="inventory-home-v4-actions"` trên grid: `grid grid-cols-2 gap-1.5 md:grid-cols-3 lg:grid-cols-6` (mobile 2 cột nút lớn; desktop 6 cột hoặc 3×2 tùy độ rộng; nút `min-h-12` = 48px mobile/`min-h-14` desktop; đảm bảo `>=40px` touch); icon `size="md"`/`sm`; nhãn `text-sm` (13px) `font-semibold`; hint tooltip `title` i18n hiện có; nhóm tiêu đề `inventory.home.section.quick` + icon `info` tooltip `inventory.home.v4.hint`.
- Nút không có quyền ẩn hoặc disable theo logic hiện có (`canVoucherRead/Manage`, `canStocktakeManage`, `canReadStock`); nếu disable phải có tooltip i18n lý do (không nút chết không giải thích). V4 không có quyền tạo phiếu (chỉ read) → nút vẫn dẫn danh sách lọc trạng thái như `quickReceipt()` fallback hiện tại, không ẩn nếu có quyền đọc; nếu không có cả quyền đọc → ẩn.
- V1–V3: nút quick dùng variant/size gọn hiện tại (`size="sm"`, `variant="outline"` hoặc `ghost`) đặt ở vị trí thứ cấp cuối; không cạnh tranh số liệu.
- Mobile V4: nút chiếm 2 cột, full width, dễ chạm một tay; thanh cuộn dọc trong `inventory-home-content`; `overflow=0`.

---

## 4. Bản đồ vị trí kho (`AC-S13-005-03`, `TASK-777`)

### 4.1. Thành phần & vị trí

- Component mới plugin-owned: `inventory-warehouse-map.component.{ts,html}` (selector `app-inventory-warehouse-map`, tách `.html`, không inline), nhúng trong `inventory-warehouse-drawer.component.html`:
  - Chế độ `create`: mục `#inventory-warehouse-map-section` nằm dưới form thông tin (sau toggle QC) trong `#inventory-warehouse-detail-form`, hiển thị bản đồ interactive (được chọn vị trí ngay khi tạo) + ô lat/lng/address.
  - Chế độ detail/edit tab `info`: thêm mục `#inventory-warehouse-map-section` trong `#inventory-warehouse-detail-info` (view read-only khi không `editMode`) hoặc trong `#inventory-warehouse-edit-form` (interactive khi `editMode` + `canManage()`); read-only chỉ hiện bản đồ marker + tọa độ/địa chỉ hoặc empty; không hiện nút chọn/kéo/tìm/xóa khi chỉ có `warehouse:read`.
  - Không load tile ở bảng danh sách kho; component chỉ khởi tạo Leaflet khi được render trong drawer/tab info và (có tọa độ hoặc đang ở chế độ chọn/editable).
- Inputs/Outputs component: `latitude: string|null`, `longitude: string|null`, `address: string|null`, `editable: boolean`, `readonly`; outputs `latitudeChange`, `longitudeChange`, `addressChange`, `cleared` (hoặc dùng `[(ngModel)]`-style signal input/output như các drawer hiện có). Component tự gọi `GET /api/v1/inventory/workspace/map-config` qua `InventoryApiService.getMapConfig()` (cache trong service/signal trong phiên); không hardcode URL tile/geocoder.

### 4.2. Giao diện & trạng thái

| Khối/ID | Nội dung | Ghi chú |
| :--- | :--- | :--- |
| `#inventory-warehouse-map-section` | Container mục bản đồ (border/padding chuẩn detail) | Luôn hiển thị ở info/create |
| `#inventory-warehouse-map-loading` | Skeleton/spinner + text `inventory.warehouse.map.loading` | Khi đang lấy config/khởi tạo map |
| `#inventory-warehouse-map-error` | Banner lỗi + nút `#inventory-warehouse-map-btn-retry` | Khi `map-config`/Leaflet khởi tạo lỗi; ô nhập tay vẫn hiển thị |
| `#inventory-warehouse-map-canvas` | Khung Leaflet (cao `h-56 sm:h-72`, `w-full`, `border border-default`) + attribution control | Chỉ render khi config OK; container có `aria-label` i18n `inventory.warehouse.map.title` |
| `#inventory-warehouse-map-empty` | Empty text `inventory.warehouse.map.empty` + hint `inventory.warehouse.map.hint` | Khi kho chưa có tọa độ và read-only (hoặc chưa chọn) |
| `#inventory-warehouse-map-offline` | Banner i18n `inventory.warehouse.map.offline_hint` + nút `#inventory-warehouse-map-btn-retry` | Khi `tileerror` vượt ngưỡng; dừng retry tự động; ô nhập tay vẫn dùng |
| `#inventory-warehouse-map-input-search` | Input địa điểm (chỉ editable + geocoder_enabled) placeholder `inventory.warehouse.map.search_placeholder` | Enter = bấm tìm; không autocomplete |
| `#inventory-warehouse-map-btn-search` | Nút tìm (`size="sm"` desktop, `min-h-10 min-w-10` mobile) disabled khi in-flight/cooldown 1s/không có config | Gọi geocoder thủ công 1 request |
| `#inventory-warehouse-map-geocoder-status` | Vùng trạng thái lỗi/rỗng/rate-limit i18n (`geocoder.empty/error/rate_limited`), `role="status"`/`aria-live="polite"` | Không tự gọi lại |
| `#inventory-warehouse-map-results` | Danh sách kết quả tối đa 5 nút `#inventory-warehouse-map-result-<index>` (hiển thị `display_name`; fallback toạ độ) | Chọn → set marker + lat/lng/address |
| `#inventory-warehouse-map-btn-clear` | Nút xóa vị trí (`variant="outline"`, chỉ editable khi có tọa độ) | Xóa marker + ô lat/lng/address; lưu gửi `clear_location=true` |
| `#inventory-warehouse-map-btn-retry` | Thử lại tải config/tile thủ công | Một lần mỗi bấm |
| `#inventory-warehouse-map-status` | Dòng tóm tắt tọa độ đã chọn (format 6 số) / `inventory.warehouse.map.current` | Read-only cũng hiển thị |
| Ô nhập `#inventory-warehouse-drawer-input-latitude` / `-longitude` / `-address` | `app-sharp-input` type number (step `0.000001`, inputmode decimal) / text address; label `inventory.warehouse.field.latitude/longitude/address` | Luôn hiển thị (kể cả offline/lỗi map); `error` slot cố định; editable chỉ khi `editable` |
| `#inventory-warehouse-map-attribution` | Attribution text + link `tile_attribution_url` (target `_blank`, `rel="noopener noreferrer"`) | Luôn thấy khi map tải; nếu Leaflet tự render `.leaflet-control-attribution`, đảm bảo nội dung lấy từ config, link mở tab mới; có thể thêm `aria-label` i18n `inventory.warehouse.map.attribution_label` |

- **Tương tác editable:** click bản đồ → đặt marker + cập nhật lat/lng (6 số) + xóa? giữ address hiện tại (người dùng sửa tay); kéo marker (`marker.draggable = true`, event `dragend`) → cập nhật ô; nhập tay lat/lng hợp lệ → cập nhật marker/pan (debounce nhẹ, không gọi mạng); nhập tay lỗi → không di chuyển marker, lỗi field inline; chọn kết quả tìm kiếm → set lat/lng/address + marker; nút xóa → clear cả 3 + marker; nếu có tọa độ đã lưu khi mở edit → marker + pan tới vị trí (zoom 15), không có → bản đồ mặc định trung tâm Việt Nam (ví dụ `[16.0, 107.0]`, zoom 5) **chỉ ở chế độ chọn** (không hiển thị như vị trí đã chọn; tránh hiểu nhầm kho có tọa độ — empty state hiển thị khi chưa chọn).
- **Read-only:** bản đồ chỉ hiển thị marker (nếu có tọa độ), không có handler click/drag, không ô tìm kiếm/nút xóa; nếu chưa có tọa độ → `#inventory-warehouse-map-empty` + text; vẫn tải config/bản đồ nếu có tọa độ để người xem thấy vị trí (nếu tile lỗi → offline banner + vẫn hiển thị tọa độ text).
- **Fallback offline:** `tileerror` → sau ≥2 lỗi trong 5s (hoặc 100% tile ban đầu lỗi) ẩn/ dừng layer tự retry, đặt trạng thái offline (banner i18n), giữ marker/ô nhập/validate/lưu; nút retry bấm → gọi `layer.redraw()`/tạo lại layer một lần, nếu vẫn lỗi giữ banner (không loop). Không tạo `console.error`; Leaflet/browser có thể log cảnh báo tài nguyên tile lỗi — QA ghi rõ nếu có log mạng từ trình duyệt (không phải lỗi JS app); app không chủ động log.
- **Geocoder:** bấm tìm/Enter → validate chuỗi không rỗng; nếu <1s kể từ request trước → hiển thị `geocoder.rate_limited`, không gửi; `fetch(geocoder_url + '?format=jsonv2&limit=5&q=' + encodeURIComponent(q), {signal})` timeout 8s; kết quả `[]` → `geocoder.empty`; lỗi/429/timeout → `geocoder.error`; không gọi thêm khi đang in-flight; không lưu lịch sử query vào URL/localStorage.
- **Lưu:** `create` gửi `latitude/longitude/address` (số hoặc null) trong `createWarehouse`; `edit` gửi `latitude/longitude/address` trong `updateWarehouse` kèm `clear_location: true` khi người dùng đã xóa vị trí (nếu không thay đổi vị trí so với bản gốc có thể không gửi field location/clear để giữ nguyên); nếu người dùng nhập tay lat/lng chưa đủ cặp → client validate field lỗi inline (`inventory.error.INV_COORDINATES_PAIR_REQUIRED`), focus field đầu, không gửi request; server vẫn validate cuối. Sau lưu, drawer cập nhật `warehouse` DTO trả về (hoặc emit saved reload) → F5 mở lại drawer thấy đúng map/tọa độ.
- **Mobile `390×844`:** map `h-56` (224px) trong drawer cuộn dọc, rộng 100% không tràn; nút Leaflet zoom/marker controls override CSS plugin `.inventory-embed .leaflet-control-zoom a { min-width: 2.5rem; min-height: 2.5rem; line-height: 2.5rem; }` + `.inventory-embed .leaflet-container { font: 12px/1.2 inherit; }`; marker `divIcon` kích thước ≥24px nhưng vùng chạm hỗ trợ kéo bằng touch Leaflet; nút tìm/xóa/retry `min-h-10 min-w-10`; `overflow=0`; `safe-area` footer drawer giữ.
- **Cấu hình/CSP:** không hardcode URL; nếu config `geocoder_enabled=false` → ẩn ô/nút tìm (hoặc disable kèm tooltip i18n `inventory.warehouse.map.geocoder.disabled`), chỉ nhập tay/click/kéo; không offline tile cache; không tải CDN.

---

## 5. Lưới khu/kệ/ô (`AC-S13-005-04`, `TASK-778`)

### 5.1. Bố cục tab “Vị trí” trong drawer kho (`tab=locations`)

- Giữ `#inventory-warehouse-locations`, `#inventory-warehouse-none-note` (khi `bin_mode=NONE`), `#inventory-warehouse-bins-warning`, nút thêm lẻ hiện có (`inventory-warehouse-btn-add-zone`, `inventory-warehouse-btn-add-bin`, `inventory-zone-btn-add-rack-<zoneId>`, `inventory-zone-btn-add-bin-<zoneId>`, `inventory-rack-btn-add-bin-<rackId>`) và danh sách phẳng hiện có (`inventory-zone-row-<zoneId>`, `inventory-rack-row-<rackId>`, `inventory-bin-list-table`, `inventory-bin-list-row-<binId>`, `inventory-bin-btn-freeze-<binId>`, `inventory-bin-btn-unfreeze-<binId>`, `inventory-bin-btn-default-<binId>`).
- Bổ sung thanh chế độ xem (khi `bin_mode !== 'NONE'`):
  - Nút `#inventory-location-grid-btn-view-grid` (label `inventory.location.view.grid`, `aria-pressed`) và `#inventory-location-grid-btn-view-list` (label `inventory.location.view.list`, `aria-pressed`); hoặc `app-tab-strip` nhỏ; ghi URL `view=grid|list` (mặc định `grid` nếu khu có bin lưới, ngược lại `list`/fallback).
  - Select/chọn khu `#inventory-location-grid-filter-zone` (option `id="inventory-location-grid-filter-zone-option-<zoneId>"`, listener đổi `zone` param); nếu chưa chọn khu → chọn khu đầu tiên có dữ liệu lưới hoặc khu đầu tiên; ghi `?zone=<zoneId>`.
  - Nút `#inventory-location-grid-btn-create` (`inventory.location.grid.btn.create`, variant primary/outline, chỉ `canManage()` và `bin_mode !== 'NONE'`) → mở wizard `?gridWizard=1`.
  - Nút `#inventory-location-grid-btn-retry` trong vùng lỗi; loading `#inventory-location-grid-skeleton`; empty `#inventory-location-grid-empty`; error `#inventory-location-grid-error`; legacy note `#inventory-location-grid-legacy-note`.
- Chế độ lưới (`view=grid`): component mới `inventory-location-grid.component.{ts,html}` nhận `bins` (toàn bộ bin của khu, gồm cả legacy để tách), `racks`, `zone`, `canManage`, `selectedBinId`; render:
  - Khung `#inventory-location-grid` → vùng cuộn `#inventory-location-grid-scroll` (`overflow-auto`, `max-h-[60vh]` hoặc `min-h-0 flex-1`, chỉ vùng này cuộn ngang/dọc, không tràn trang).
  - Bảng lưới CSS grid (không thư viện): hàng = các `grid_row` hiện có (sắp tăng dần) kèm nhãn kệ (từ rack có `grid_row` tương ứng, hiển thị `code - name`; fallback `inventory.location.grid.row_aria` params row); cột = các `grid_col` (từ 1..max hiện có), header `#inventory-location-grid-col-<col>` (aria label `inventory.location.grid.col_aria`); ô là `<button type="button">` (hoặc `role="gridcell"` + button bên trong) `[id]="'inventory-location-grid-cell-' + bin.id"`, `min-h-10 min-w-10` (mobile `>=40px`), hiển thị `code` + badge trạng thái (default/frozen/inactive) + tooltip `code - name`; không có bin → ô trống `—` với class disabled/aria-hidden; `aria-label` i18n `inventory.location.grid.cell_aria` params `{code,status}`.
  - Điều hướng bàn phím: `role="grid"` container hoặc table-like, ArrowUp/Down/Left/Right di chuyển focus giữa ô theo (row,col), Enter/Space chọn ô; Esc bỏ chọn? (giữ drawer Esc đóng — dùng nút bỏ chọn); focus ring rõ; tiêu đề cột/hàng có `role="columnheader"/"rowheader"` tối thiểu.
  - Chọn ô: click/focus+Enter → cập nhật `gridBin=<binId>` URL (merge), hiển thị thanh `#inventory-location-grid-selected` (`inventory.location.grid.selected` params `{code}` + `#inventory-location-grid-selected-code`), các nút `#inventory-location-grid-btn-freeze-<binId>` / `-btn-unfreeze-<binId>` (chỉ khi `canManage`; mở `inventory-bin-freeze-drawer-panel` hiện có với reason bắt buộc — giữ component/drawer đó), `#inventory-location-grid-btn-default-<binId>` (chỉ khi `canManage` và `!is_default && !is_frozen`; dùng confirm summary hiện có `inventory-bin-confirm-default`), `#inventory-location-grid-btn-detail-<binId>` (mở chi tiết bin/scroll tới dòng bin tương ứng ở list view). Ô đang chọn highlight bằng token/viền + `aria-selected` (không chỉ màu).
  - Bin lưới có `gridRow/gridCol` null → không đưa vào lưới; hiển thị mục `#inventory-location-grid-legacy-list` (danh sách phẳng rút gọn) + note `#inventory-location-grid-legacy-note` `inventory.location.grid.legacy_note`; hoặc nút chuyển sang `view=list` xem đầy đủ. Không mất/thay đổi dữ liệu cũ; vẫn thao tác khóa/mặc định qua list view.
  - Chế độ danh sách (`view=list`): giữ nguyên giao diện flat hiện có (zones/racks/bins rows) — đây là fallback cho dữ liệu cũ; nếu khu chưa có lưới, `view=grid` hiển thị empty `#inventory-location-grid-empty` + nút tạo (nếu quyền) + link/nút chuyển list.
  - Tải bins cho lưới: `InventoryApiService.listBins(warehouseId, { zone_id: zoneId, page, size: 200 })` lặp `page=0..total_pages-1` đến hết (`pageThrough`), ghép đủ bin; nếu `total_items > 10000` dừng và hiển thị lỗi i18n `inventory.location.grid.too_large` params `{max:10000}` (không cắt im lặng, không dùng `size=100` cố định); loading skeleton trong lúc tải; lỗi tải → `inventory-location-grid-error` + retry.
  - `bin_mode=NONE`: chỉ hiển thị note `#inventory-warehouse-none-note` như hiện tại, không hiện grid/wizard (hoặc giữ list bin DEFAULT hiện có); ghi rõ trong test.
- **Mobile:** lưới cuộn trong khung (ngang/dọc), ô tối thiểu 40×40px; drawer kho full-screen (đã `w-screen max-w-2xl`), thanh chọn khu/nút xem cuộn ngang hoặc wrap gọn; thanh hành động ô sticky dưới lưới trong vùng cuộn; `overflow=0`; touch `>=40px`.

### 5.2. Wizard tạo lưới (stacked drawer `?gridWizard=1`)

- Component mới `inventory-location-grid-wizard.component.{ts,html}` render trong `<app-drawer panelId="inventory-location-grid-wizard-panel" side="end" [zIndex]="60" [shiftLeft]="true" width="w-screen max-w-xl">` (stacked trên drawer kho; đóng/xóa `gridWizard` param, giữ `tab=locations&id=...&zone=...`); F5 với `gridWizard=1` mở lại.
- Form fields (tất cả `app-sharp-input`/`app-sharp-select`, `inputId` tường minh, error slot cố định):
  - `#inventory-location-grid-wizard-input-zone-mode` (select: `zone.existing` / `zone.new`; hoặc radio/segments có id).
  - Khi existing: `#inventory-location-grid-wizard-input-zone` (select option `...-option-<zoneId>`, bắt buộc).
  - Khi new: `#inventory-location-grid-wizard-input-zone-code` (required, max 64), `#inventory-location-grid-wizard-input-zone-name` (required, max 255).
  - `#inventory-location-grid-wizard-input-rack-count` (number 1..100, required; default 1) — hoặc `rack_start`/`rack_count`; mặc định 1.
  - `#inventory-location-grid-wizard-input-rack-template` (text, default `R{index:2}`, max 64; hint `inventory.location.grid.wizard.template_hint`).
  - `#inventory-location-grid-wizard-input-rack-start` (number, default 1, >=1).
  - `#inventory-location-grid-wizard-input-bin-count` (number 1..2000? thực tế giới hạn tổng 2000; validate `racks*binCount <= 2000`; default 1).
  - `#inventory-location-grid-wizard-input-bin-template` (text, default `{zone}-{rack}-{index:2}`, max 64; hint template).
  - `#inventory-location-grid-wizard-input-bin-start` (number, default 1, >=1).
- **Thuật toán preview client (không phải nguồn sự thật):**
  - Token thay thế: `{zone}` = mã khu (nhập hoặc code của khu đã chọn); `{rack}` = mã kệ; `{index}` = số thứ tự (kệ: `rackStart + i`; ô: `binStart + j`); `{index:N}` = `String(value).padStart(N,'0')` (N 1..6; nếu thiếu N dùng không đệm). Hỗ trợ `{rack_index}`, `{col_index}`? Chốt bộ token tối thiểu `{zone}`, `{rack}`, `{index}`, `{index:N}`; ghi hint i18n; Dev có thể hỗ trợ thêm `{rack_index}`/`{bin_index}` alias tương đương nếu test cần — ghi rõ trong code.
  - Racks: `i=0..rackCount-1`, `seq = rackStart + i`, `code = applyTemplate(rackTemplate, {zone, index:seq})`, `name = null` (hoặc Dev cho phép tùy chọn tên kệ nếu bổ sung field — mặc định null), `sort_order = seq`, `grid_row = seq`.
  - Bins: với mỗi rack `i`, `j=0..binCount-1`, `binSeq = binStart + j`, `code = applyTemplate(binTemplate, {zone, rack: rack.code, index: binSeq})`, `name = null`, `grid_row = rack.grid_row`, `grid_col = j + 1` (1-based), `grid_level = null`; tham chiếu `rack_code = rack.code`.
  - Chuẩn hóa code: trim, kiểm không rỗng/<=64; nếu template tạo mã trùng trong preview, trùng với rack/bin hiện có (so với dữ liệu đã tải trong drawer/list bins pageThrough), hoặc trùng vị trí lưới trong request/DB (so theo `grid_row/grid_col/grid_level` trong khu) → thu thập danh sách lỗi/trùng; hiển thị `#inventory-location-grid-wizard-preview-errors` `inventory.location.grid.wizard.duplicates` params `{count}` (hoặc lỗi template/limit tương ứng); disable nút Lưu khi còn lỗi/trùng/vượt limit; cảnh báo nhưng vẫn cho sửa input.
  - Vượt limit (`racks>100` hoặc tổng `bins>2000`) → `#inventory-location-grid-wizard-preview-errors` hiển thị `inventory.location.grid.wizard.limit_exceeded` params `{max_racks:100,max_bins:2000}`, disable Lưu; không gửi request.
- **Nút & hành vi:** `#inventory-location-grid-wizard-btn-preview` (label `...preview`, chạy/thay đổi preview; có thể preview reactive khi nhập + nút để chạy rõ ràng — chốt preview tự cập nhật computed khi input hợp lệ, nút Preview để chạy lại/cuộn tới), `#inventory-location-grid-wizard-btn-save` (`...save`, chỉ bật khi preview hợp lệ + không busy + canManage), `#inventory-location-grid-wizard-btn-cancel`/`-btn-close` (đóng wizard, giữ drawer), footer `[drawer-footer]` TUYỆT ĐỐI không thêm `bg-*`/`border-t`/`p-*`.
- **Lưu:** `POST /api/v1/inventory/warehouses/{id}/locations/bulk` với `idempotency_key` = UUID mới sinh cho mỗi lần submit (giữ nguyên khi retry cùng payload lỗi mạng? Chốt: sinh key mới cho mỗi lần bấm Lưu sau khi sửa dữ liệu; khi retry do lỗi mạng cùng payload, dùng lại key hiện tại của lần submit đó để idempotent; ghi trong component field `pendingIdempotencyKey` reset khi payload đổi hoặc thành công/lỗi validation). Request `zone_id` hoặc `zone`, `racks`, `bins` đúng contract DES-API. Thành công 201/200 → toast `inventory.location.grid.wizard.saved`, đóng wizard (`gridWizard=null`), set `zone=<zone.id>`, `view=grid`, reload bins pageThrough; reset form khi mở lại. Lỗi:
  - 400/409 có `errors[]` → map field lỗi: field dạng `racks[i].code`/`bins[i].code` hiển thị trong vùng lỗi preview/global `#inventory-location-grid-wizard-error` (vùng cố định, một nơi) + tóm tắt lỗi đầu; field `zone.code`/`zone.name` map về input tương ứng (inline slot); không toast trùng; giữ dữ liệu nhập.
  - 403/module tắt/limit → `#inventory-location-grid-wizard-error` global i18n; 0 dữ liệu tạo.
- **URL state:** `gridWizard=1` mở/đóng; input wizard không cần lưu URL từng field (form state giữ khi mở trong drawer; F5 với `gridWizard=1` mở lại form mặc định — chấp nhận, ghi rõ); `zone`/`view`/`gridBin` lưu URL.
- **Mobile:** wizard drawer full-screen (`w-screen max-w-xl`), inputs 1 cột, preview bảng/lưới cuộn trong khung, nút sticky footer `>=40px`, không tràn ngang.

---

## 6. Spacing chi tiết (`AC-S13-005-05`, `BUG-761`)

- Dùng shared `app-detail-list` + `app-detail-item` ([ADR-S13-010](../../05_solutions/13_ADR-S13-010_shared_ui_table_error_detail_page_size.md) D4): label cột `minmax(6.5rem,8.5rem)` 11px muted; value 12px ink `break-words min-w-0`; `gap-x-3` (12px) mobile / `sm:gap-x-4` (16px) desktop; `gap-y-1.5` (6px) giữa item; rỗng `—` (`COMMON_EMPTY_VALUE`); `title` khi dài; `valueId` cho QA.
- Thay thế tối thiểu các vị trí (đã kiểm chứng trong ANL):
  - `inventory-warehouse-drawer.component.html`: `#inventory-warehouse-detail-info` (dòng 158-168) → `app-detail-list` 2 cột; thêm item bản đồ/tọa độ/địa chỉ (§4).
  - `inventory-sku-drawer.component.html`:208; `inventory-list-screen.component.html`:258,296 (chi tiết tồn kho/thẻ kho); `inventory-audit-screen.component.html`:105; `inventory-audit-json.component.html`:7; `inventory-transfer-drawer.component.html`:108; `inventory-stocktake-drawer.component.html`:60; `inventory-period-drawer.component.html`:70-103; `inventory-lot-drawer.component.html`:15-55; `inventory-confirm-summary.component.html`:7-20 (dl gap label-value ≥12px, row gap 6px); các drawer/confirm/picker khác rà toàn bộ `gap-0.5`/`label:` trong `plugins/inventory/web/src` → chuyển sang `app-detail-item` hoặc class `inventory-detail-row` (`grid grid-cols-[minmax(6.5rem,8.5rem)_minmax(0,1fr)] gap-x-3 sm:gap-x-4`).
- Không đổi API/dữ liệu/quyền; giá trị dài wrap trong cột; mobile `390×844` `overflow=0`; ảnh trước/sau 9 nhóm màn tại TR.

---

## 7. Shared table footer, cỡ trang 100 & consumer (`AC-S13-005-06/07`, `BUG-762`, `REFACTOR-31`)

### 7.1. `app-table` + `app-pagination` + layout height chain

- Phát triển theo [ADR-S13-010](../../05_solutions/13_ADR-S13-010_shared_ui_table_error_detail_page_size.md) D1/D2:
  - `app-table`: root `flex min-h-0 flex-1 flex-col overflow-hidden rounded-container border border-default bg-surface` (giữ id `tableId + '-wrapper'`); vùng cuộn `div class="min-h-0 flex-1 overflow-auto"` bọc `<table>` (thead `sticky top-0 z-10` giữ); sau vùng cuộn `div class="shrink-0" [attr.id]="footerId() || null"` chiếu `<ng-content select="[table-footer]">`. Thêm `footerId = input<string>('')`; giữ `rowTemplate = contentChild.required(TemplateRef)` và toàn bộ context menu/sort/cột.
  - `app-pagination`: `size = input<number>(100)`, `pageSizeOptions = input<number[]>([20, 50, 100, 200])`; giữ ID/aria/touch `min-h-10 min-w-10`; thêm `aria-label` i18n cho nút/select nếu thiếu.
  - Layout:
    - `settings-layout.component.html`: root `h-dvh overflow-hidden bg-surface-muted text-ink flex flex-col`; body `flex-1 flex min-h-0 ...`; `<main>` `flex min-h-0 flex-1 flex-col overflow-hidden p-2 sm:p-3` (bỏ `overflow-y-auto`/`space-y-2` khỏi main); màn không bảng bọc `div class="min-h-0 flex-1 overflow-y-auto space-y-2"`; màn bảng root `flex min-h-0 flex-1 flex-col overflow-hidden`.
    - `platform-layout.component.html`: root `h-dvh overflow-hidden flex flex-col`; body `flex-1 flex min-h-0 flex-col lg:flex-row`; `<main>` tương tự; màn bảng/không bảng cùng quy ước.
  - `inventory-data-view.component.html`: bỏ wrapper footer ngoài `[id]="hostId()+'-footer'"`; đặt `<div table-footer class="inventory-data-view-footer">` + `app-pagination` **bên trong** `<app-table [footerId]="hostId() + '-footer'">`; bỏ `min-height:30vh` trong `plugins/inventory/web/src/styles.css` (dòng 196-198) và rule sticky-tfoot chết (82-84); safe-area padding trên class footer (không `#id`); giữ `inventory-table-scroll` class cho min-width/scroll-margin; vùng cuộn điều khiển bởi `app-table` hoặc giữ class `inventory-table-scroll` trên div cuộn của app-table qua class input? Chốt: `app-table` vùng cuộn có class `app-table-scroll`, consumer có thể thêm class qua input `scrollClass` (mặc định `''`); inventory truyền `scrollClass="inventory-table-scroll"` để giữ CSS hiện có (cell font/width). Không dùng selector `#id` trong CSS.
- **Consumer cần sửa cùng đợt** (đưa `app-pagination` vào `[table-footer]` + root/height chain): inventory data-view/audit; core web module-admin, platform-module-admin, tenant-list, module-switch-list, platform-user-list, audit-log-list, platform-admin-list, sample-record-list, document-template pages dùng `app-table` (`template-registry`, `batch-jobs`, `mail-log`, `output-history`, `settings`, `studio`), organization, catalog-admin; module khác dùng shared table (attendance, form, workflow); mobile roles/sample-records dùng `app-pagination`. QA xác nhận nhóm đại diện theo AC-06 (inventory list/audit, module-admin, tenant-list, sample-record-list, document-template/list platform) + 1–2 module khác.
- **Default 100:** inventory `SIZES=[20,50,100,200]`, `size` default 100 (`getNumber('size', 100)`, invalid → 100), `onSizeChange`: `next===100 ? null : next`, `page:null`; gửi `size` tường minh (`this.size()`) mọi request list/audit/report; URL bỏ `size=100` mặc định nhưng `?size=20` lưu; F5/Back vẫn đúng. Core web constants default 20 → 100 (module-admin-query, module-admin, platform-module-admin, tenant-list, platform-user-list, audit-log-list, organization, document-template, các màn khác grep `size: 20`/`size = signal(20)`); mobile consumer default 20 → 100 (roles, sample-records, iam.service default) — lưu ý không đổi `catalog.service.ts DEFAULT_PAGE_SIZE`/các `pageThrough` nội bộ (điều 25). Không gửi `size=100` cứng trong service backend; backend test xác nhận default 20 và explicit 100.
- **Mobile table:** footer pagination hiển thị trong viewport; nút/select `min-h-10 min-w-10`; wrapper `app-table` không gây tràn ngang (vùng cuộn ngang bên trong table); `overflow=0` trang.

---

## 8. Hiển thị mã + tên (`AC-S13-005-08`, `BUG-763`)

- **Quy tắc hiển thị chốt:**
  - Bảng: `cellType: 'code_name'` (mở rộng `InventoryCellType` trong `inventory-screen-configs.ts`; `inventory-data-view` render 2 dòng trong cùng ô: dòng 1 code mono 11px, dòng 2 name muted 11px truncate khi `name && name !== code`; fallback chỉ code; `title` = `entityLabel(code, name)`). Cột config khai báo `{ key: 'warehouse_code', nameKey: 'warehouse_name', cellType: 'code_name', ... }` (hoặc tương ứng); giữ `width`/sort theo code.
  - Detail/picker/confirm/context menu/tooltip: `entityLabel(code, name)` từ `@shared` util (`src/frontend/shared/utils/entity-display.ts`) trả `mã - tên` (fallback `mã`), không hiển thị UUID; picker kho/bin/zone/rack/SKU dùng cùng format; lot hiển thị `lot_no` + expiry (và SKU name nếu có) theo format `mã - tên`.
  - Home recent audit: `entity_type` → i18n `inventory.entity.<TYPE>` (fallback `inventory.entity.UNKNOWN`), actor theo tên (fallback `inventory.actor.unknown`), không raw enum/UUID.
  - Không phá số cột/mobile: 2 dòng trong 1 ô; tooltip đầy đủ; truncate; `overflow=0`.
- **Danh sách cột cập nhật (tối thiểu theo ANL):**
  - `stock`: `warehouse_code` + `nameKey: 'warehouse_name'`, `bin_code` + `nameKey: 'bin_name'`, `sku_code` + `nameKey: 'sku_name'` (hoặc giữ cột `sku_name` riêng? ANL yêu cầu mã+tên cùng ô/cột; chốt gộp SKU thành `code_name` ở stock/reports? Hiện config stock có cả `sku_code` và `sku_name` 2 cột; có thể giữ 2 cột để không mất thông tin nhưng yêu cầu “gộp mã + tên cùng ô/cột” cho tham chiếu — chốt: với tham chiếu (kho/bin/lô/loại) dùng `code_name`; cột SKU hiện có 2 cột tên riêng có thể giữ nguyên (đã có tên) hoặc gộp tùy Dev, không bắt buộc gộp để tránh phá bộ cột hiện có; ghi rõ trong test là SKU đã có tên). Cụ thể:
    - `stock`: `warehouse_code` → `code_name` (`warehouse_name`), `bin_code` → `code_name` (`bin_name`); `lot_no` vẫn hiển thị mã lô (lot không có name; giữ).
    - `lots/serials`: `current_warehouse_code` → `code_name` (`current_warehouse_name`); cột `sku_code`/`sku_name` giữ hoặc gộp tùy Dev (đã có tên).
    - `receipts`: `warehouse_code` → `code_name` (`warehouse_name`); `issues`: `from_warehouse_code` → `code_name` (`from_warehouse_name`); `transfers`: `from_warehouse_code`/`to_warehouse_code` → `code_name` (`from_warehouse_name`/`to_warehouse_name`); `stocktakes`: `warehouse_code`/`warehouse_name` (đã có 2 cột; giữ hoặc gộp).
    - `stock-card`: thêm cột `code_name` cho `sku_code`/`sku_name`, `warehouse_code`/`warehouse_name`, `bin_code`/`bin_name`, `lot_no` (theo DTO mở rộng; cột mặc định có thể đặt ẩn/hiển thị theo config; tối thiểu detail/row có tên).
    - `reports/aging`: thêm `sku_name` vào cột aging (hiện chỉ `sku_code`), dùng `code_name` hoặc 2 cột; XNT đã có `sku_name`.
    - discrepancy rows/table (transfer drawer): hiển thị `sku_code - sku_name`; suggestions `bin_code - bin_name`; drawer kho dòng bin: `zone_code - zone_name`, `rack_code - rack_name` thay cho zone_code/rack_code đơn (khi có tên; fallback code).
    - Chi tiết tồn kho/thẻ kho/chứng từ/detail drawer: dùng `app-detail-item` values `entityLabel(...)`; picker warehouse/sku/bin/lot dùng format thống nhất.
- **Fallback:** `name` null/rỗng/trùng code → chỉ code; không UUID; nếu cả code rỗng → `—`.

---

## 9. Lỗi một nơi, không xô lệch (`AC-S13-005-09`, `BUG-764`)

- **Shared controls (`sharp-input/select/textarea`)**:
  - Input mới `errorId = input<string>('')`, `reserveErrorSpace = input<boolean>(true)`.
  - Template: bỏ `<p @if(error())>`; thay bằng:
    ```html
    <p [attr.id]="errorId() || (inputId() ? inputId() + '-error' : null)"
       [attr.title]="error() || null"
       class="h-[18px] overflow-hidden truncate text-[11px] leading-[18px] text-danger"
       role="alert">{{ error() }}</p>
    ```
    (khi `reserveErrorSpace=false`: thêm `[class.hidden]="!error()"`; khi true luôn chiếm 18px; có thể dùng `[attr.aria-hidden]="!error() || null"` để screen reader không đọc rỗng; khi có lỗi `aria-live` role alert).
  - Input native: `[attr.aria-invalid]="error() ? 'true' : null"`, `[attr.aria-describedby]="error() && (errorId() || (inputId() ? inputId() + '-error' : null)) || null"`; giữ class border đỏ.
  - Controller không sinh ID ngẫu nhiên; errorId ổn định theo consumer.
- **Inventory drawer pattern:**
  - Xóa `<app-inventory-field-error>` khỏi dự ngay dưới control; truyền `[error]="fieldError('code')"` + `[errorId]="'inventory-warehouse-drawer-input-code-error'"` vào `app-sharp-input/select/textarea`; mỗi field 1 control/1 errorId; sửa duplicate:
    - `inventory-sku-drawer`: bỏ 1 trong 2 nhánh hiển thị lỗi `base_uom`; giữ 1 `errorId` duy nhất (ví dụ `inventory-sku-drawer-input-base-uom-error`), các nhánh template không render trùng ID khi cùng hiển thị (dùng `@if` loại trừ control khác hoặc id riêng cho từng control).
    - `inventory-location-drawer`: bỏ 2 `<app-inventory-field-error errorId="inventory-location-input-zone-error">` trùng; control `zone` duy nhất id/errorId; rack/zone nhánh không trùng.
  - Vùng lỗi global: giữ `id="inventory-<prefix>-error"` (canonical nếu test dùng) hoặc `inventory-<prefix>-form-error`; đặt sau form fields trong vùng cuộn, luôn giữ chỗ `min-h-9` (36px) (class `inventory-form-error-slot min-h-9`), chỉ hiển thị message khi `errorText()` non-empty; không `@if` làm xô lệch field phía trên; `role="alert"`.
  - `applyError` chuẩn toàn drawer: map fields → nếu có field lỗi: set `fieldErrors`, `errorText=''`, **không toast**, focus field đầu; nếu không có field lỗi: `errorText=mapped.message`, `fieldErrors={}`, **không toast** trong drawer (toast chỉ cho success hoặc ngoài form). Sửa các drawer hiện gọi `this.toast.error(err)` trong `applyError` (warehouse/sku/location/issue/receipt/transfer/stocktake/period/lot/reverse/create/bin-freeze/audit…) và confirm submit errors (`submitStatus`/`submitDefaultBin`…): field errors không toast; global error 1 nơi (form error hoặc confirm summary), không cả hai.
  - `inventory-confirm-summary`: giữ `[error]` chỉ nhận global error; thêm class vùng lỗi cố định `min-h-5` (20px) (hoặc slot hiển thị trong khu vực `summaryId + '-error'` luôn giữ chỗ) để không shift nút; caller truyền `errorText()` chỉ khi không có field lỗi.
  - `inventory-field-error` component: giữ file nhưng ngừng dùng cạnh control; nếu còn dùng cho field không phải sharp-* (ví dụ array row) phải đảm bảo 1 ID duy nhất + slot cố định; tốt nhất thay hết bằng slot control.
- **Kiểm chứng đo:** trước/sau khi lỗi xuất hiện/biến mất, chiều cao/`getBoundingClientRect().top` các field không đổi; không có 2 phần tử cùng ID trong DOM; `aria-invalid`/`aria-describedby` đúng; focus trường lỗi đầu; dữ liệu nhập giữ nguyên; lỗi server trùng mã (409) hiển thị inline field nếu có `field` hoặc global 1 nơi; i18n parity; Zero-Emoji; 0 `console.error`; Desktop + Mobile.
- **Danh sách field/ID cần rà:** warehouse (code/name/name_en/branch/type/bin_mode/location lat/lng/address), SKU (code/name/base_uom/uoms), location (code/name/sort_order/zone/rack), issue/receipt/transfer/stocktake/period/lot/reverse/create/confirm-summary; giữ `focusFirstInventoryField` field order cập nhật thêm `latitude/longitude/address`.

---

## 10. Mobile off-canvas settings/platform (`AC-S13-005-11`, `BUG-766`)

### 10.1. Settings layout (`src/frontend/web/src/app/features/settings/settings-layout.component.*`)

- Root: `h-dvh overflow-hidden bg-surface-muted text-ink flex flex-col` (đồng bộ ADR-010 D1).
- `< lg` (`<1024px`, kiểm `390×844`):
  - Ẩn mọi menu desktop: khối `navTop()` bar `hidden lg:block`; aside `navRail()` thêm `hidden lg:block` (class hiện tại `... + (navRight? 'lg:border-s':'lg:border-e')` → thêm `hidden lg:block`/chỉ chiếm chỗ từ `lg`; body vẫn `lg:flex-row` / `lg:flex-row-reverse`); khối nút `navDrawer()` cũ `hidden lg:flex`/`lg:block`.
  - Thêm thanh nút mobile ngay dưới topbar (chỉ `lg:hidden`): `<div class="border-b border-default bg-sidebar px-2 py-1 lg:hidden">` chứa `<button id="settings-mobile-nav-btn" type="button" (click)="openMobileNav()" [attr.aria-expanded]="mobileNavOpen()" aria-controls="settings-mobile-nav-panel" [attr.aria-label]="'SETTINGS_MOBILE_NAV_TOGGLE_ARIA' | translate" class="inline-flex min-h-10 min-w-10 items-center gap-1.5 rounded-control px-2.5 py-1 text-xs font-semibold ...">` icon `menu` + nhãn `COMMON_MENU` (i18n hiện có); `settings-mobile-nav-btn` là nút **riêng**, không gọi `toggleMobileMenu` của topbar (tránh mở nhầm `mobile-nav-drawer` tài khoản/apps).
  - Trạng thái mở suy từ URL `?nav=1`: `mobileNavOpen = computed(() => queryParams().get('nav') === '1')` (subscribe `ActivatedRoute.queryParamMap` hoặc lưu signal `navParam` cập nhật từ query params; không giữ boolean tách rời). `openMobileNav()`: `router.navigate([], { relativeTo: this.route, queryParams: { nav: '1' }, queryParamsHandling: 'merge' })`; `closeMobileNav()`: `queryParams: { nav: null }, queryParamsHandling: 'merge', replaceUrl: true`.
  - Render `<app-drawer [isOpen]="mobileNavOpen()" panelId="settings-mobile-nav-panel" side="start" zIndex="60" [title]="'SETTINGS_SECTION_TITLE' | translate" (close)="closeMobileNav()">` chứa `<div (click)="closeMobileNav()"><app-section-nav hostId="settings-layout-nav-mobile" [items]="menuItems()" /></div>`; chọn mục → click có thể xẩy ra sau routerLink — dùng `(click)="closeMobileNav()"` giữ như hiện có; Esc/overlay/focus trap do `app-drawer` (sẵn). Không render đồng thời với `mobile-nav-drawer` (nút topbar vẫn chỉ mở drawer tài khoản/apps; nếu người dùng mở cái kia thì đóng? không can thiệp — hai nút tách biệt; kiểm không xung đột ID/z-index).
  - Existing `navDrawer()` desktop preference mode: giữ `app-drawer` hiện có nhưng đổi `id="settings-menu-drawer"` trên host sang `panelId="settings-menu-drawer"` (tránh `id` trên component host; giữ panelId ổn định) và button id `settings-menu-drawer-btn` nếu chưa có; chỉ hiển thị `lg:` trên desktop (mobile dùng nút riêng ở trên).
- Desktop `>= lg`: giữ nguyên hiển thị rail/bar theo preference (`navRail`/`navTop`/`navDrawer`), rail collapse, section-nav; không hồi quy.

### 10.2. Platform layout (`src/frontend/web/src/app/features/platform/platform-layout.component.*`, `platform-topbar/*`)

- Root: `h-dvh overflow-hidden flex flex-col`; body `flex-1 flex min-h-0 flex-col lg:flex-row`; `<aside>` thêm `hidden lg:block lg:w-56 lg:shrink-0 ...`; `<main>` `flex min-h-0 flex-1 flex-col overflow-hidden p-2 sm:p-3 space-y-2` (hoặc bỏ space-y-2; màn không bảng bọc scroll).
- Thêm nút `#platform-mobile-nav-btn` (`lg:hidden`, `min-h-10 min-w-10`, icon menu, `aria-label` `PLATFORM_MOBILE_NAV_TOGGLE_ARIA`, `aria-expanded`, `aria-controls="platform-mobile-nav-panel"`) trong `platform-topbar` (cạnh user menu/trước user menu; có thể emit output `menuClick` lên layout hoặc inject Router/ActivatedRoute trong topbar? Chốt: button nằm trong `platform-topbar` với `@Output() menuClick` hoặc dùng service/layout-level button; đơn giản: đặt nút trong `platform-topbar.component.html` với output `mobileMenu`; `PlatformLayoutComponent` bắt và gọi `openMobileNav()`; trạng thái `?nav=1` xử lý ở layout).
- Layout render `<app-drawer [isOpen]="mobileNavOpen()" panelId="platform-mobile-nav-panel" side="start" zIndex="60" [title]="'PLATFORM_MOBILE_NAV_PANEL' | translate" (close)="closeMobileNav()">` chứa `<app-section-nav hostId="platform-layout-nav-mobile" [items]="menuItems()" titleKey="PLATFORM_SECTION_TITLE" />` (bọc div click đóng khi chọn); route-driven `?nav=1` như settings; F5/Back/Forward khôi phục; đóng Esc/overlay/chọn mục; focus trap từ `app-drawer`.
- Platform layout hiện không dùng query params nào khác nên `?nav=1` merge an toàn; kiểm route platform (`/platform/tenants`, `/platform/modules`, ...) giữ nguyên path.

### 10.3. Kiểm chứng mobile/desktop

- Mobile `390×844`: vào `/settings/roles`, `/settings/modules`, `/platform/tenants`, `/settings/apps/inventory`: menu điều hướng **không chiếm chỗ**, nội dung bắt đầu ngay trong viewport (đo `main.getBoundingClientRect().top` gần dưới topbar/nút, không bị đẩy bởi aside); bấm nút mở drawer section đúng (không mở drawer tài khoản/apps); chọn mục/Esc/overlay đóng; `?nav=1` đồng bộ URL, F5/Back/Forward; focus trap; touch `>=40px`; `overflow=0`; 0 `console.error`; chụp ảnh trước–sau.
- Desktop `1440×1000`: `<aside>` hiển thị bình thường, không nút mobile (hoặc ẩn `lg:hidden`), không hồi quy rail collapse/bar; 0 console.error.

---

## 11. Danh sách file UI dự kiến sửa/tạo

| Lớp | File | Nội dung |
| :--- | :--- | :--- |
| Shared UI | `src/frontend/shared/components/table/table.component.{ts,html}` | Root flex/scroll nội bộ + `[table-footer]` slot + `footerId` + `scrollClass` |
| Shared UI | `src/frontend/shared/components/pagination/pagination.component.ts` (+html nếu cần aria) | Default `size=100`, options `[20,50,100,200]` |
| Shared UI | `sharp-input/sharp-input.component.{ts,html}`, `sharp-select/*`, `sharp-textarea/*` | `errorId`, `reserveErrorSpace`, slot lỗi cố định 18px, aria-invalid/describedby, bỏ lỗi `@if` |
| Shared UI | `tab-strip/tab-strip.component.{ts,html}` | `groups` 2 tầng + keyboard/aria |
| Shared UI | `detail-list/detail-list.component.{ts,html}` + `detail-item.component.{ts,html}` (mới) | `app-detail-list`/`app-detail-item` spacing chuẩn |
| Shared UI | `drawer/drawer.component.ts` (+ util `utils/focus-trap.ts` mới) | Tách focus-trap dùng chung; giữ API hiện có |
| Shared util | `utils/entity-display.ts` (mới), `utils/path-list-state.ts`, `utils/index.ts` | `entityLabel`; `PATH_LIST_DEFAULTS.pageSize=100` |
| Shared services | `services/session-refresh.service.ts` (mới), `auth-header.interceptor.ts`, `api.service.ts`, `services/index.ts`, `shared/index.ts` | Refresh single-flight/Web Locks/lưu token xoay vòng/redirect 1 lần; bỏ clear 401 khỏi ApiService/interceptor cũ |
| Shared exports | `components/index.ts`, `index.ts` | Export component/util mới |
| Core web layout | `features/settings/settings-layout.component.{ts,html}` | Off-canvas `?nav=1` `settings-mobile-nav-panel`/`settings-mobile-nav-btn`; height chain; ẩn aside `<lg` |
| Core web layout | `features/platform/platform-layout.component.{ts,html}`, `platform-topbar/platform-topbar.component.{ts,html}` | Off-canvas `?nav=1` `platform-mobile-nav-panel`/`platform-mobile-nav-btn`; height chain; ẩn aside `<lg` |
| Core web auth | `core/interceptors/auth.interceptor.ts`, `core/services/auth.service.ts` | Dùng shared refresh coordinator; cập nhật tokenSignal/sessionIdSignal; giữ impersonation |
| Core web screens | `features/settings/modules/module-admin.component.*`, `module-admin-query.ts`; `features/platform/modules/platform-module-admin.component.*`; `features/platform/tenants/{tenant-list,module-switch-list}.component.*`; `features/platform/users/platform-user-list.component.*`; `features/platform/audit-logs/audit-log-list.component.*`; `features/platform/admins/platform-admin-list.component.*`; `features/settings/sample-records/sample-record-list.component.*`; document-template pages (`template-registry`, `batch-jobs`, `mail-log`, `output-history`, `settings`, `studio`); `settings/system/organization` (nếu có table); các màn khác grep `<app-table`/`<app-pagination` | Footer slot + height chain + default 100 + paging tường minh |
| Core web i18n | `src/frontend/web/public/i18n/{vi,en}.json` | Key shared mới (`COMMON_EMPTY_VALUE`, mobile nav aria/title, auth session expired...) |
| Plugin nav/tab | `plugins/inventory/web/src/app/components/inventory-nav.component.{ts,html}` | 2 tầng desktop, group button IDs/aria, mobile group toggle IDs/focus trap |
| Plugin home | `screens/inventory-home-screen.component.{ts,html}` | `homeVariant()`, thứ tự khối, V4 nút lớn, admin/health V1, recent audit i18n |
| Plugin warehouse | `components/inventory-warehouse-drawer.component.{ts,html}` | Mục bản đồ, tab groups, gửi location/clear_location, detail list, error pattern |
| Plugin map | `components/inventory-warehouse-map.component.{ts,html}` (mới) | Leaflet same-origin, config, click/drag/manual/search/clear/offline/attribution; CSS marker trong styles.css |
| Plugin grid | `components/inventory-location-grid.component.{ts,html}` (mới), `inventory-location-grid-wizard.component.{ts,html}` (mới) | Lưới kệ×ô, chọn ô/action, fallback list, wizard preview/bulk/idempotency/URL |
| Plugin data view | `components/inventory-data-view.component.{ts,html}` | Footer slot app-table, default 100, `code_name` cell, error controls, detail list |
| Plugin list/audit | `screens/inventory-list-screen.component.{ts,html}`, `inventory-audit-screen.component.{ts,html}` | Default 100, URL params `view/zone/gridBin/gridWizard`, tabs groups, detail spacing, code_name columns, error pattern |
| Plugin drawers/confirm | `components/inventory-sku-drawer.*`, `inventory-location-drawer.*`, `inventory-issue-drawer.*`, `inventory-receipt-drawer.*`, `inventory-transfer-drawer.*`, `inventory-stocktake-drawer.*`, `inventory-period-drawer.*`, `inventory-lot-drawer.*`, `inventory-reverse-drawer.*`, `inventory-create-drawer.*`, `inventory-bin-freeze-drawer.*`, `inventory-audit-drawer.*`, `inventory-audit-json.*`, `inventory-confirm-summary.*`, `inventory-field-error.*` | Error slot controls, bỏ duplicate error/toast, detail list, code+name, spacing |
| Plugin pickers | `components/inventory-warehouse-picker.*`, `inventory-sku-picker.*`, `inventory-lot-picker.*`, `inventory-bin-picker.*` | Format `mã - tên` thống nhất |
| Plugin core | `core/inventory-api.service.ts` (models/endpoints map-config/location/bulk/grid fields/DTO names), `core/inventory-screen-configs.ts` (code_name columns + aging/report/stockcard), `core/inventory-error.mapper.ts` (giữ, có thể thêm helper), `core/inventory-list-state.service.ts` (query keys mới), `core/inventory-display.util.ts` | API/model/UI config |
| Plugin styles | `plugins/inventory/web/src/styles.css` | Leaflet CSS import/global, marker/grid/footer/safe-area/mobile overrides (class-only, no #id selector), bỏ `min-height:30vh`/sticky-tfoot chết |
| Plugin build | `src/frontend/web/package.json` (+`leaflet@^1.9.4`, dev `@types/leaflet`), `src/frontend/web/angular.json` (project `inventory-plugin`: Leaflet CSS, asset `map-tile-offline.svg`, budget), `package-lock.json` | Build same-origin |
| Plugin i18n | `plugins/inventory/web/src/i18n/{vi,en}.json` → sync `src/frontend/web/public/i18n-inventory/{vi,en}.json`; `plugins/inventory/src/main/resources/META-INF/resources/i18n/{vi,en}.json` | Key mới §13 parity 4 file |
| Modules khác | `plugins/{attendance,catalog,form,organization,workflow,document-template}/web` màn dùng `app-table`/`app-pagination` | Footer slot/height chain/default 100 (tự động hoặc sửa consumer) |
| Mobile | `mobile/src/app/core/interceptors/auth.interceptor.ts`, `core/auth.service.ts`, `pages/settings/roles/roles.page.*`, `pages/settings/sample-records/sample-records.page.ts`, `core/iam.service.ts`, các consumer `app-pagination` khác, `mobile/public/i18n/{vi,en}.json` | Refresh lưu token mới + cập nhật tokenSignal/sessionIdSignal; default 100; key mới nếu có |
| Deployment/docs | `docs/07_deployment_guides/inventory_deployment_guide.md`, `docs/06_user_guides/sprint_13_inventory_user_guide.md` (PM `TASK-782`), `nginx.conf` chỉ nếu cần comment (không bật CSP) | Hướng dẫn CSP/tile/TTL/mặc định 100 |
| Cấm | Không tạo `.spec.ts`, không inline template, không thêm thư viện UI ngoài Leaflet, không target `#id` trong CSS, không dùng `id` input trên shared component | — |

---

## 12. Stable ID registry (mới + giữ canonical)

**Quy tắc:** prefix `inventory-`; dynamic key dùng ID nghiệp vụ (`<binId>`, `<screenKey>`, `<groupId>`, `<index>` cho preview/geocoder); element tương tác/dữ liệu mới bắt buộc có ID; input/select/textarea dùng `inputId`, button `buttonId`, drawer `panelId`, table `tableId`, footer `footerId`; error ID luôn `<inputId>-error` (không trùng); shared component không nhận input tên `id`.

**ID mới:**

| Nhóm | ID |
| :--- | :--- |
| Nav desktop/mobile | `inventory-navbar-groups`, `inventory-nav-group-btn-<group>`, `inventory-navbar-items`, `inventory-navbar-mobile-group-toggle-<group>`, `inventory-navbar-mobile-group-body-<group>`, `inventory-navbar-mobile-backdrop` (giữ), `inventory-navbar-mobile-panel` (giữ) |
| Tab groups | `inventory-warehouse-tabs-groups`, `inventory-warehouse-tabs-group-<groupId>`, `inventory-audit-tabs-groups`, `inventory-audit-tabs-group-<groupId>`, `inventory-lot-tabs-groups`, `inventory-lot-tabs-group-lots`, `inventory-report-tabs-groups` (hoặc giữ `inventory-report-filter-report` nếu select) |
| Home | `inventory-home-content` (giữ, thêm `data-home-variant`), `inventory-home-v4-actions`, `inventory-home-v1-health-title`, `inventory-home-v4-hint` (icon info), `inventory-home-quick-receipt/issue/transfer/stocktake/search/scan` (giữ ID, đổi size/variant) |
| Map | `inventory-warehouse-map-section`, `inventory-warehouse-map-loading`, `inventory-warehouse-map-empty`, `inventory-warehouse-map-error`, `inventory-warehouse-map-offline`, `inventory-warehouse-map-canvas`, `inventory-warehouse-map-input-search`, `inventory-warehouse-map-btn-search`, `inventory-warehouse-map-geocoder-status`, `inventory-warehouse-map-results`, `inventory-warehouse-map-result-<index>`, `inventory-warehouse-map-btn-clear`, `inventory-warehouse-map-btn-retry`, `inventory-warehouse-map-status`, `inventory-warehouse-map-attribution`; inputs `inventory-warehouse-drawer-input-latitude`, `inventory-warehouse-drawer-input-longitude`, `inventory-warehouse-drawer-input-address` + error IDs tương ứng `-error` |
| Grid view | `inventory-location-grid-btn-view-grid`, `inventory-location-grid-btn-view-list`, `inventory-location-grid-filter-zone` (+ `-option-<zoneId>`), `inventory-location-grid-btn-create`, `inventory-location-grid`, `inventory-location-grid-scroll`, `inventory-location-grid-skeleton`, `inventory-location-grid-empty`, `inventory-location-grid-error`, `inventory-location-grid-btn-retry`, `inventory-location-grid-legacy-note`, `inventory-location-grid-legacy-list`, `inventory-location-grid-table`, `inventory-location-grid-row-<gridRow>`, `inventory-location-grid-col-<gridCol>`, `inventory-location-grid-cell-<binId>`, `inventory-location-grid-selected`, `inventory-location-grid-selected-code`, `inventory-location-grid-btn-freeze-<binId>`, `inventory-location-grid-btn-unfreeze-<binId>`, `inventory-location-grid-btn-default-<binId>`, `inventory-location-grid-btn-detail-<binId>` |
| Grid wizard | `inventory-location-grid-wizard-panel`, `inventory-location-grid-wizard-input-zone-mode`, `-input-zone` (+ `-option-<zoneId>`), `-input-zone-code`, `-input-zone-name`, `-input-rack-count`, `-input-rack-template`, `-input-rack-start`, `-input-bin-count`, `-input-bin-template`, `-input-bin-start`, `-btn-preview`, `-preview`, `-preview-count`, `-preview-errors`, `-error` (global slot), `-btn-save`, `-btn-cancel`, `-btn-close`; error IDs input `-input-...-error` |
| Detail | `app-detail-list` `itemId`/`valueId`: `inventory-warehouse-detail-info` (giữ root), value IDs dạng `inventory-warehouse-detail-value-<key>` (ví dụ `...-value-code`, `...-value-latitude`, `...-value-longitude`, `...-value-address`); các drawer khác `inventory-<prefix>-detail-value-<key>` |
| Mobile layout | `settings-mobile-nav-btn`, `settings-mobile-nav-panel`, `settings-layout-nav-mobile`, `settings-menu-drawer-btn` (nếu đổi), `platform-mobile-nav-btn`, `platform-mobile-nav-panel`, `platform-layout-nav-mobile` |
| Shared detail item | `app-detail-item` nhận `valueId`/`itemId` tường minh (không input `id`) |

**ID canonical giữ nguyên (không đổi):** `inventory-root`, `inventory-navbar`, `inventory-navbar-tab-<screen>`, `inventory-navbar-btn-mobile-menu`, `inventory-navbar-mobile-panel`, `inventory-navbar-mobile-close`, `inventory-navbar-mobile-backdrop`, `inventory-navbar-mobile-hint`, `inventory-zone-row-<zoneId>`, `inventory-rack-row-<rackId>`, `inventory-bin-list-table`, `inventory-bin-list-row-<binId>`, `inventory-bin-btn-freeze-<binId>`/`-unfreeze-<binId>`/`-default-<binId>`, `inventory-warehouse-tabs`, `inventory-warehouse-detail-info`, `inventory-warehouse-drawer-panel`, `inventory-warehouse-drawer-save`, `inventory-warehouse-drawer-close`, `inventory-warehouse-btn-edit`, `inventory-warehouse-btn-status-toggle`, `inventory-warehouse-error`, `inventory-location-drawer-panel`, `inventory-location-save`, `inventory-location-input-code/name/sort-order/zone/rack` (+ `-error`), `inventory-sku-drawer-panel`, `inventory-home-*` blocks/cards/buttons, `inventory-<screen>-*` data view/table/filter/pagination IDs, `inventory-<prefix>-context-menu-*`, `core-topbar-mobile-menu-btn`, `mobile-nav-drawer-panel`, `platform-topbar-*`, `app-table` `tableId` derived column IDs, `app-pagination` derived IDs. (Dev rà code hiện có để không đổi ID canonical đã có ở `DES-UI-S13-002` 0.2 §8.)

---

## 13. i18n keys cần thêm (vi/en) & parity

> Nguyên tắc: mọi key thêm đồng bộ ở cả `vi` và `en`; inventory keys thêm vào `plugins/inventory/web/src/i18n/{vi,en}.json` (chạy `scripts/sync-inventory-i18n.mjs` → `src/frontend/web/public/i18n-inventory/{vi,en}.json`) và `plugins/inventory/src/main/resources/META-INF/resources/i18n/{vi,en}.json` (module resource, nếu dùng backend/registry); key shared/core thêm `src/frontend/web/public/i18n/{vi,en}.json`; key mobile thêm `src/frontend/mobile/public/i18n/{vi,en}.json`. Không hardcode chuỗi; Zero-Emoji; `params` dùng `{name}`.

### 13.1. Inventory — bản đồ & vị trí kho

| Key | vi | en |
| :--- | :--- | :--- |
| `inventory.warehouse.map.title` | Vị trí trên bản đồ | Location on map |
| `inventory.warehouse.map.empty` | Kho chưa có vị trí trên bản đồ | Warehouse has no map location yet |
| `inventory.warehouse.map.hint` | Chọn trên bản đồ hoặc nhập tọa độ thủ công. | Pick on the map or enter coordinates manually. |
| `inventory.warehouse.map.loading` | Đang tải bản đồ... | Loading map... |
| `inventory.warehouse.map.error` | Không tải được cấu hình bản đồ | Unable to load map configuration |
| `inventory.warehouse.map.offline_hint` | Không tải được bản đồ (tile/mạng). Bạn vẫn có thể nhập tọa độ thủ công và lưu. | Map tiles could not be loaded (offline/network). You can still enter coordinates manually and save. |
| `inventory.warehouse.map.retry` | Thử lại | Retry |
| `inventory.warehouse.map.search_placeholder` | Nhập địa điểm hoặc tọa độ | Search place or coordinates |
| `inventory.warehouse.map.btn.search` | Tìm vị trí | Search location |
| `inventory.warehouse.map.btn.clear` | Xóa vị trí | Clear location |
| `inventory.warehouse.map.geocoder.hint` | Tìm kiếm thủ công (không tự động gợi ý), tối đa 1 lần/giây. | Manual search (no autocomplete), max 1 request/second. |
| `inventory.warehouse.map.geocoder.empty` | Không tìm thấy địa điểm phù hợp | No matching place found |
| `inventory.warehouse.map.geocoder.error` | Không tìm được vị trí. Vui lòng thử lại hoặc nhập tọa độ thủ công. | Location search failed. Try again or enter coordinates manually. |
| `inventory.warehouse.map.geocoder.rate_limited` | Vui lòng chờ một chút trước khi tìm lại | Please wait before searching again |
| `inventory.warehouse.map.geocoder.disabled` | Tìm kiếm địa điểm đang tắt; nhập tọa độ thủ công. | Place search is disabled; enter coordinates manually. |
| `inventory.warehouse.map.current` | Vị trí đã chọn | Selected location |
| `inventory.warehouse.map.pick_hint` | Bấm trên bản đồ hoặc kéo ghim để chọn vị trí. | Click the map or drag the pin to choose a location. |
| `inventory.warehouse.map.attribution_label` | Nguồn bản đồ | Map attribution |
| `inventory.warehouse.field.latitude` | Vĩ độ | Latitude |
| `inventory.warehouse.field.longitude` | Kinh độ | Longitude |
| `inventory.warehouse.field.address` | Địa chỉ | Address |
| `inventory.warehouse.field.address_placeholder` | Số nhà, đường, phường/xã... | Street, ward, city... |

### 13.2. Inventory — lưới khu/kệ/ô & wizard

| Key | vi | en |
| :--- | :--- | :--- |
| `inventory.location.view.grid` | Lưới | Grid |
| `inventory.location.view.list` | Danh sách | List |
| `inventory.location.grid.title` | Lưới khu/kệ/ô | Zone/rack/bin grid |
| `inventory.location.grid.btn.create` | Tạo lưới | Create grid |
| `inventory.location.grid.filter.zone` | Khu | Zone |
| `inventory.location.grid.empty` | Chưa có lưới vị trí cho khu này | No location grid for this zone yet |
| `inventory.location.grid.legacy_note` | Một số vị trí cũ chưa có tọa độ lưới, hiển thị trong danh sách phẳng. | Some legacy locations have no grid coordinates and are shown in the flat list. |
| `inventory.location.grid.too_large` | Lưới quá lớn để tải (vượt {max} ô). Dùng bộ lọc khu hoặc chế độ danh sách. | Grid too large to load (over {max} bins). Narrow by zone or use list view. |
| `inventory.location.grid.loading` | Đang tải lưới... | Loading grid... |
| `inventory.location.grid.error` | Không tải được lưới vị trí | Unable to load location grid |
| `inventory.location.grid.cell_aria` | Ô {code}, {status} | Bin {code}, {status} |
| `inventory.location.grid.selected` | Ô đang chọn: {code} | Selected bin: {code} |
| `inventory.location.grid.btn.freeze` | Khóa ô | Freeze bin |
| `inventory.location.grid.btn.unfreeze` | Mở khóa ô | Unfreeze bin |
| `inventory.location.grid.btn.default` | Đặt mặc định | Set default |
| `inventory.location.grid.btn.detail` | Xem chi tiết | View details |
| `inventory.location.grid.btn.retry` | Thử lại | Retry |
| `inventory.location.grid.col_aria` | Cột {col} | Column {col} |
| `inventory.location.grid.row_aria` | Hàng {row} | Row {row} |
| `inventory.location.grid.status.default` | Mặc định | Default |
| `inventory.location.grid.status.frozen` | Khóa | Frozen |
| `inventory.location.grid.status.inactive` | Ngừng | Inactive |
| `inventory.location.grid.wizard.title` | Cấu hình lưới khu/kệ/ô | Configure zone/rack/bin grid |
| `inventory.location.grid.wizard.section.zone` | Khu | Zone |
| `inventory.location.grid.wizard.zone.existing` | Dùng khu hiện có | Use existing zone |
| `inventory.location.grid.wizard.zone.new` | Tạo khu mới | Create new zone |
| `inventory.location.grid.wizard.field.zone_code` | Mã khu | Zone code |
| `inventory.location.grid.wizard.field.zone_name` | Tên khu | Zone name |
| `inventory.location.grid.wizard.field.rack_count` | Số kệ/dãy | Number of racks |
| `inventory.location.grid.wizard.field.rack_template` | Mẫu mã kệ | Rack code template |
| `inventory.location.grid.wizard.field.rack_start` | Bắt đầu từ | Start at |
| `inventory.location.grid.wizard.field.bin_count` | Số ô/tầng mỗi kệ | Bins per rack |
| `inventory.location.grid.wizard.field.bin_template` | Mẫu mã ô | Bin code template |
| `inventory.location.grid.wizard.field.bin_start` | Bắt đầu từ | Start at |
| `inventory.location.grid.wizard.template_hint` | Dùng {zone}, {rack}, {index} hoặc {index:2} để đệm số. | Use {zone}, {rack}, {index} or {index:2} to pad numbers. |
| `inventory.location.grid.wizard.btn.preview` | Xem trước | Preview |
| `inventory.location.grid.wizard.btn.save` | Lưu lưới | Save grid |
| `inventory.location.grid.wizard.btn.cancel` | Hủy | Cancel |
| `inventory.location.grid.wizard.preview_title` | Xem trước | Preview |
| `inventory.location.grid.wizard.preview_count` | Sẽ tạo {racks} kệ và {bins} ô | Will create {racks} racks and {bins} bins |
| `inventory.location.grid.wizard.duplicates` | Có {count} mã hoặc vị trí bị trùng, vui lòng điều chỉnh trước khi lưu. | {count} duplicate codes or positions found, adjust before saving. |
| `inventory.location.grid.wizard.limit_exceeded` | Vượt giới hạn: tối đa {max_racks} kệ và {max_bins} ô mỗi lần. | Limit exceeded: max {max_racks} racks and {max_bins} bins per request. |
| `inventory.location.grid.wizard.invalid_template` | Mẫu mã không hợp lệ hoặc tạo mã rỗng/quá 64 ký tự. | Invalid template or generated code is empty/over 64 characters. |
| `inventory.location.grid.wizard.saved` | Đã tạo lưới vị trí | Location grid created |
| `inventory.location.grid.wizard.error` | Không tạo được lưới vị trí | Unable to create location grid |

### 13.3. Inventory — nav/home/entity/errors

| Key | vi | en |
| :--- | :--- | :--- |
| `inventory.nav.group.aria` | Nhóm điều hướng kho | Inventory navigation groups |
| `inventory.nav.items.aria` | Màn nghiệp vụ trong nhóm | Screens in active group |
| `inventory.nav.mobile_group_toggle_aria` | Mở nhóm {group} | Toggle group {group} |
| `inventory.home.v1.health_title` | Sức khỏe module | Module health |
| `inventory.home.v1.health_tooltip` | Trạng thái module, vai trò và quyền của người dùng hiện tại | Module status, roles and permissions of current user |
| `inventory.home.v4.hint` | Chọn thao tác để mở nhanh biểu mẫu/danh sách | Pick an action to open the form/list quickly |
| `inventory.warehouse.tab.group_general` | Thông tin | General |
| `inventory.warehouse.tab.group_space` | Không gian & vị trí | Space & locations |
| `inventory.audit.tab.group_history` | Lịch sử | History |
| `inventory.audit.tab.group_detail` | Chi tiết | Details |
| `inventory.report.tab.group_reports` | Báo cáo tồn | Stock reports |
| `inventory.entity.WAREHOUSE` | Kho | Warehouse |
| `inventory.entity.WAREHOUSE_ZONE` | Khu vị trí | Zone |
| `inventory.entity.WAREHOUSE_RACK` | Kệ | Rack |
| `inventory.entity.WAREHOUSE_BIN` | Ô vị trí | Bin |
| `inventory.entity.SKU` | SKU | SKU |
| `inventory.entity.LOT` | Lô | Lot |
| `inventory.entity.VOUCHER` | Chứng từ | Voucher |
| `inventory.entity.STOCKTAKE_SESSION` | Phiên kiểm kê | Stocktake session |
| `inventory.entity.PERIOD_LOCK` | Khóa kỳ | Period lock |
| `inventory.entity.CONFIG` | Chính sách | Policy config |
| `inventory.entity.TRANSFER_DISCREPANCY` | Lệch chuyển kho | Transfer discrepancy |
| `inventory.entity.APPROVAL_HISTORY` | Lịch sử duyệt | Approval history |
| `inventory.entity.UNKNOWN` | Đối tượng khác | Other entity |
| `inventory.error.INV_COORDINATES_PAIR_REQUIRED` | Vui lòng nhập đủ cả vĩ độ và kinh độ. | Latitude and longitude must be provided together. |
| `inventory.error.INV_COORDINATES_OUT_OF_RANGE` | Tọa độ nằm ngoài miền hợp lệ ({min}..{max}). | Coordinate is out of the valid range ({min}..{max}). |
| `inventory.error.INV_ADDRESS_TOO_LONG` | Địa chỉ tối đa {max} ký tự. | Address must be at most {max} characters. |
| `inventory.error.INV_VALIDATION_MAX_LENGTH` | Giá trị tối đa {max} ký tự. | Value must be at most {max} characters. |
| `inventory.error.INV_LOCATION_BULK_LIMIT_EXCEEDED` | Vượt giới hạn tạo lưới: tối đa {max_racks} kệ và {max_bins} ô mỗi lần. | Location grid limit exceeded: max {max_racks} racks and {max_bins} bins per request. |
| `inventory.error.INV_LOCATION_GRID_POSITION_DUPLICATE` | Vị trí lưới ({grid_row}, {grid_col}) đã tồn tại trong khu {zone_code}. | Grid position ({grid_row}, {grid_col}) already exists in zone {zone_code}. |
| `inventory.error.INV_IDEMPOTENCY_CONFLICT` | Yêu cầu trùng mã idempotency nhưng nội dung khác. Vui lòng tải lại và thử lại. | Idempotency key reused with different payload. Reload and try again. |

(Kiểm tra/key hiện có: `inventory.actor.unknown`, `inventory.value.none`, `inventory.warehouse.tab.info/locations`, `inventory.audit.tab.*`, `inventory.nav.group.*`, `inventory.nav.item.*`, `inventory.home.*`, `inventory.bin.*` đã có trong `plugins/inventory/web/src/i18n/vi.json` — không khai báo trùng; nếu thiếu key `inventory.actor.unknown` bổ sung cùng bảng này.)

### 13.4. Shared/Core web & Mobile

| Key (file) | vi | en |
| :--- | :--- | :--- |
| `COMMON_EMPTY_VALUE` (web public i18n) | — | — |
| `SETTINGS_MOBILE_NAV_TOGGLE_ARIA` (web) | Mở menu thiết lập | Open settings menu |
| `SETTINGS_MOBILE_NAV_PANEL` (web) | Menu thiết lập | Settings menu |
| `PLATFORM_MOBILE_NAV_TOGGLE_ARIA` (web) | Mở menu điều hướng platform | Open platform navigation menu |
| `PLATFORM_MOBILE_NAV_PANEL` (web) | Điều hướng platform | Platform navigation |
| `AUTH_SESSION_EXPIRED` (web + mobile, nếu chưa có) | Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại. | Your session has expired. Please sign in again. |
| `COMMON_LOADING`/`COMMON_RETRY`/`COMMON_CLOSE`/`COMMON_MENU`/`SETTINGS_SECTION_TITLE`/`PLATFORM_SECTION_TITLE` | dùng key hiện có — không nhân bản | — |

---

## 14. Kiểm chứng UI/QA (Dual-Mode, không `.spec.ts`)

| AC | Kịch bản browser tối thiểu | Desktop `1440×1000` | Mobile `390×844` |
| :--- | :--- | :--- | :--- |
| `AC-S13-005-01` | `/apps/inventory` → 5 nhóm tầng 1, tầng 2 chỉ items nhóm active; chọn nhóm → màn đầu; tab drawer kho/audit + màn lots/reports 2 tầng, keyboard Arrow/Home/End, `aria-selected`/`aria-current`; F5/Back/Forward giữ `?tab`/`?auditTab`/`?report`; mobile `?nav=1` panel đóng mặc định, mở bằng nút, chọn/Esc/backdrop đóng, focus trap | Nhóm/mục gọn 2 hàng, không dải 14 nút, active rõ (không chỉ màu), 0 raw key/emoji/console.error | Panel off-canvas không chiếm chỗ/không đẩy nội dung; `overflow=0`; touch `>=40px`; URL `?nav=1` F5/Back/Forward |
| `AC-S13-005-02` | Tạo/đăng nhập 4 user V1–V4 (hoặc permission tương ứng); mở home; quan sát thứ tự khối + DOM (`data-home-variant`); bấm thẻ/nút mở danh sách đúng filter + giữ `?warehouse=`; bấm nút V4 mở drawer/danh sách; user chỉ đọc | V1/V2/V3 số liệu trước nút; V4 nút lớn primary highlight trên cùng, cao hơn nút sm cũ, kế đến “Việc của tôi”; card mở list đúng; skeleton/empty/error/retry; 0 số liệu giả/UUID/ISO/key | V4 nút grid 2 cột to dễ chạm `>=48px`, task 1 cột; `overflow=0`; touch `>=40px`; route/query giữ F5/Back/Forward; 0 console.error |
| `AC-S13-005-03` | Mở drawer kho (view/create/edit): chọn click/kéo marker/nhập tay lat-lng/tìm thủ công/chọn kết quả/xóa/lưu/F5; chặn network tile & geocoder; đọc-only user; nhập lat ngoài miền/thiếu cặp | Bản đồ hiển thị/attribution đúng config; click/kéo/nhập tay đồng bộ; lưu đọc lại đúng; lỗi validate inline 1 nơi focus field đầu giữ dữ liệu; offline → banner i18n, vẫn nhập/lưu được; geocoder 1 req/lần bấm, không autocomplete; 0 console.error app | Map trong drawer không tràn (`h-56`, `overflow=0`), nút/controls `>=40px`; nhập tay dễ dùng; attribution thấy; loading/empty/error/offline đủ; 0 console.error |
| `AC-S13-005-04` | Tab Vị trí: tạo lưới wizard (khu mới/hiện có, số kệ/ô, template, preview, trùng/limit), lưu bulk, F5; lưới kệ×ô, chọn ô, khóa/mở/đặt mặc định; bin cũ null fallback list; read-only; URL `view/zone/gridBin/gridWizard` | Wizard preview đúng số/mã, cảnh báo trùng/limit chặn lưu; lưu thành công lưới đúng; F5/Back giữ khu/view; ô chọn bằng chuột/bàn phím; legacy fallback hiển thị; thiếu quyền ẩn nút + API 403; 0 console.error | Lưới cuộn trong khung `overflow=0`; ô/nút `>=40px`; wizard full-screen 1 cột; lỗi không shift; bàn phím/focus; 0 console.error |
| `AC-S13-005-05` | Mở 9 nhóm màn chi tiết (drawer kho, SKU, tồn kho, thẻ kho, chuyển kho, kiểm kê, audit, kỳ, lô): đo spacing label-value, giá trị dài, rỗng | Label/value tách rõ (gutter ≥12–16px), không `gap-0.5`/`label:`; value dài wrap/tooltip; rỗng `—`; 0 raw key/emoji | Label/value không chồng/tràn (`overflow=0`), giá trị wrap; ảnh proof |
| `AC-S13-005-06` | Dữ liệu >1 trang trên inventory list/audit, module-admin, tenant-list, sample-record-list, document-template (và 1–2 module khác): cuộn tbody, đổi trang/size | Header sticky + footer phân trang/tổng luôn thấy, không bị che/cắt; chỉ tbody cuộn; context menu/ẩn-hiện/đổi thứ tự cột còn chạy; ảnh trước–sau | Footer trong viewport, `overflow=0`, nút/select `>=40px`, safe-area không che footer; 0 console.error |
| `AC-S13-005-07` | Seed >100 bản ghi; mở màn lần đầu; đổi size 20/50/200; chuyển trang; F5/Back/Forward | Request API có `size=100` tường minh; hiển thị 100 dòng/trang, total/total_pages đúng; đổi size/page giữ URL; backend default 20 giữ (API test riêng) | Mặc định 100, options `[20,50,100,200]`, URL/F5 giữ; hiệu năng/cuộn chấp nhận; 0 console.error |
| `AC-S13-005-08` | Xem tồn kho, serial, aging, XNT, thẻ kho, chứng từ, discrepancy, suggestions, drawer kho dòng bin, home recent audit, context menu, detail, picker với dữ liệu có tên + bản ghi tên rỗng | Mọi tham chiếu hiện tên + mã (bảng 2 dòng; nơi khác `mã - tên`), fallback mã khi tên rỗng, không UUID/enum thô; tooltip; 0 emoji/key | Không tràn cột (`overflow=0`), tooltip/truncate; nội dung đủ tên; 0 console.error |
| `AC-S13-005-09` | Mở drawer warehouse/SKU/location (và các drawer rà): kích hoạt lỗi field trùng mã/thiếu mã/base_uom/tọa độ; đo chiều cao/top field trước–sau; kiểm DOM ID/aria; focus; dữ liệu nhập | Mỗi lỗi 1 nơi (field inline hoặc vùng global), không đồng thời inline + form + toast; chiều cao/vị trí field không đổi; 0 ID trùng; `aria-invalid`/`describedby`; focus trường lỗi đầu; giữ dữ liệu | Tương tự trên 1 cột; không tràn; touch `>=40px`; 0 console.error |
| `AC-S13-005-10` | Với access TTL ngắn test: đăng nhập core web, mở module inventory, chờ hết access, thao tác; nhiều request đồng thời; refresh lần 2; xóa refresh token; mobile | Không bị chuyển `/login?expired=true` khi refresh thành công; 1 lần gọi refresh cho nhiều request; request retry thành công giữ filter/drawer; refresh lần 2 OK (token mới lưu); refresh lỗi → về login 1 lần thông báo i18n, không loop; 0 console.error | Mobile access hết hạn tự refresh, `tokenSignal` cập nhật (thao tác tiếp không logout); refresh lỗi về login 1 lần |
| `AC-S13-005-11` | Mobile `/settings/roles`, `/settings/modules`, `/platform/tenants`: menu ẩn mặc định, nội dung bắt đầu trong viewport; bấm nút mở drawer section (không mở drawer tài khoản/apps); chọn mục/Esc/overlay; `?nav=1` F5/Back/Forward; focus trap; desktop đối chiếu | Desktop `>= lg`: aside hiển thị bình thường, rail collapse; 0 hồi quy | Menu ẩn hoàn toàn mặc định, không đẩy nội dung; nút `>=40px`; panel đóng đúng; `overflow=0`; 0 console.error; ảnh trước–sau |
| `AC-S13-005-12` | Luồng E2E theo vai V1–V4 desktop+mobile; static grep 0 `.spec.ts`/inline template/emoji/raw key; i18n parity; stable ID duy nhất; 0 console.error; một `TR-S13-001` canonical nhúng ảnh | Đủ bằng chứng từng mục 1–10; không bug Critical/High | Như trên; ảnh mobile đủ |

---

## 15. Điểm mở, phụ thuộc & lịch sử

- Phụ thuộc cần PM/khách hàng xác nhận: mẫu mã kệ/ô mặc định, limit lưới 100/2000, provider tile/geocoder, CSP, TTL phiên, `reserveErrorSpace=true` mặc định, phạm vi QA “tất cả bảng” (danh sách consumer §11) — xem [SOL-S13-003](../../05_solutions/10_SOL-S13-003_inventory_feedback_solution.md) §6.
- Phụ thuộc kỹ thuật ngoài inventory: Leaflet bundle/CSS/budget (ADR-S13-008), shared `app-table`/`sharp-*`/`session-refresh` phải hoàn tất trước hoặc cùng đợt; core web layout; mobile auth; QA ảnh/TR canonical (`TASK-781`), PM guides/rules (`TASK-782`).
- Chưa kiểm chứng: toàn bộ runtime/browser/network tile/DB/Redis trong bước Architect; không Pass/Done khống.

### 15.1. Lịch sử phiên bản

| Phiên bản | Ngày | Owner | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-19 | `sdlc-architect` | Thiết kế UI chi tiết Rework 5: nav 2 tầng + tab groups, home 4 biến thể + fallback, map Leaflet/config/offline, lưới khu/kệ/ô + wizard/bulk, spacing detail, footer bảng + default 100, mã+tên, lỗi 1 nơi không shift, mobile off-canvas; stable ID, i18n vi/en, file sửa/consumer, kịch bản QA Dual-Mode | Draft — In Review (`Self-reviewed`; PM gate DES `TASK-774` phần 2 Pending; khách hàng/reviewer độc lập Pending) |
