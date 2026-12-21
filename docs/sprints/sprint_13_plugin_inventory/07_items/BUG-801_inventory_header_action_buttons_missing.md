# [BUG-801] Nút hành động header (Tạo mới/Xuất/Khóa kỳ) biến mất trên toàn bộ màn danh sách inventory

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-801 / Bug UI regression — inventory data-view header actions / Sprint 13 — follow-up 4 (2026-12-21) |
| Severity / trạng thái | **High** / **Verified — Done** (2026-12-21; QA retest 8.8 trên bundle follow-up 4C — xem §6; đã QA Verified) |
| Reporter / owner-agent | `sdlc-qa` (HANDOFF-S13-FOLLOWUP4-QA 0.1, regression kiểm tra 8.7); đề nghị `sdlc-developer` sửa `plugins/inventory/web/src/app/components/inventory-data-view.component.html` |
| AC / flow / mức | Bất biến UI/UX: giữ nguyên luồng nghiệp vụ + stable ID + header action; DES-UI-S13-004 §5 (Screen Header: action buttons trong `page-header-actions`); luồng tạo kho/SKU/phiếu/kiểm kê, xuất báo cáo, khóa kỳ · **High** (mất CTA tạo mới trên 8 màn danh sách inventory cho mọi role có quyền) |
| Cập nhật / input version | 2026-12-21 / [TR-S13-001 8.7 §26](../08_testing/01_TR-S13-001_inventory_acceptance.md) · [HANDOFF-S13-FOLLOWUP4-DEV](./00_HANDOFF-S13-FOLLOWUP4-DEV.md) · DES-UI-S13-004 0.1 |
| depends_on / blocks / parent | Hồi quy do thay đổi follow-up 4 (đưa header sang shared `app-page-header`); parent: [FEAT-86](./FEAT-86_inventory_feedback_2026_12_19_rework5.md); liên quan [BUG-790](./BUG-790_duplicate_screen_title_subtitle_section_bar.md) (cùng thay đổi header) |

## 1. Hiện tượng (đo thực tế trên bundle served)

- Trên **toàn bộ màn danh sách inventory** dùng `app-inventory-data-view` (warehouses, skus, receipts, issues, transfers, stocktakes, reports, period-locks), nút hành động chính trong header **không được render** (DOM không có phần tử, không chỉ bị ẩn):
  - thiếu `#inventory-warehouse-btn-create` ("Tạo mới"), `#inventory-sku-btn-create`, `#inventory-receipt-btn-create`, `#inventory-issue-btn-create`, `#inventory-transfer-btn-create`, `#inventory-stocktake-btn-create`, `#inventory-report-btn-export`, `#inventory-period-btn-close`.
  - Header chỉ còn 3 nút tĩnh: `*-columns-btn`, `*-btn-reset-columns`, `*-btn-refresh`.
- Ảnh `f01-matrix-ab/1440x1000/02-inventory-warehouses.png` (và các ảnh matrix warehouses/skus/receipts…): header "DANH MỤC KHO" chỉ có "Cột hiển thị / Đặt lại / Làm mới", không có "Tạo mới".
- Kiểm tra đồng thời **admin, V2 (`inventory:warehouse:manage` trong JWT), V1**: cả 3 role đều thiếu đúng **8/11 nút kỳ vọng** trong probe (8 action data-view; `#inventory-policy-btn-audit` và `#inventory-home-btn-refresh/help` vẫn render; 3 nút static `columns/reset/refresh` vẫn có trên từng màn data-view).
- **Không phải lỗi quyền:** JWT fixture V2 decode trong browser có `permissions` gồm `inventory:warehouse:manage` + `inventory:warehouse:read`; màn list vẫn render (chứng tỏ `InventoryPermissionService.has('inventory:warehouse:read')` = true qua cùng checker); `effectiveConfig().actions` giữ action; bundle compiled có đủ `idSuffix: 'create'`/`requiresPermission`.
- **Không phải lỗi projection chung:** các module khác dùng wrapper tĩnh `<div page-header-actions>` (attendance `#attendance-screen-btn-1`, form `#form-screen-btn-1/2`, workflow `#workflow-screen-btn-1/2`, catalog `#catalog-admin-*-create`) vẫn render bình thường; policy `@if` trực tiếp trong `app-page-header` cũng render. Chỉ `inventory-data-view` có **`@if (!hideActions())` lồng `@for (action of config().actions)`** trực tiếp trong `<app-page-header>` — phần nội dung trong embedded view lồng nhau không được `ng-content select="[page-header-actions]"` chiếu ra.
- Hậu quả nghiệp vụ: người dùng không có đường bấm "Tạo mới" để mở drawer tạo kho/SKU/phiếu nhập/xuất/chuyển/kiểm kê, không xuất được báo cáo, không khóa kỳ từ UI (chỉ còn deep link `?drawer=...` — QA xác nhận `?drawer=warehouse` mở được drawer). Vi phạm "giữ nguyên luồng" và bất biến stable ID cho luồng chính.

## 2. Kết quả mong đợi

- Khôi phục đầy đủ nút hành động header theo `config().actions` + `canAction` + `!hideActions()` trên các màn data-view, giữ nguyên stable ID (`<hostId>-btn-<idSuffix>`), i18n, quyền, thứ tự secondary → primary và `app-page-header` (1 `<h1>`, subtitle/tooltip chuẩn).
- Gợi ý sửa: bọc nhóm nút trong một wrapper tĩnh có attribute projection, ví dụ `<div page-header-actions class="flex flex-wrap items-center gap-1"> … @if/@for bên trong … </div>` (pattern đã dùng ở employee/form/workflow/catalog/attendance) hoặc đưa nút columns/reset/refresh + action vào cùng wrapper đó; kiểm tra lại `hideActions()` cho period drawer vẫn ẩn nút trùng ID.
- Retest: mọi màn warehouses/skus/receipts/issues/transfers/stocktakes/reports/period-locks hiển thị đúng nút theo quyền; V1 (không có `manage`) không thấy nút tạo; V2/admin thấy đủ; bấm nút mở đúng drawer; 0 console/overflow; giữ matrix A (1 h1, không lặp title).

## 3. Bước tái hiện & evidence

1. Đăng nhập admin (hoặc V2 có `inventory:warehouse:manage`) trên Web local; mở `/settings/apps/inventory/warehouses`.
2. Quan sát header: chỉ có `#inventory-warehouse-columns-btn`, `#inventory-warehouse-btn-reset-columns`, `#inventory-warehouse-btn-refresh`; không có `#inventory-warehouse-btn-create`; không có nút "Tạo mới".
3. Lặp lại tại `/skus`, `/receipts`, `/issues`, `/transfers`, `/stocktakes`, `/reports`, `/period-locks` → thiếu lần lượt `-btn-create`/`-btn-export`/`-btn-close`.
4. Đối chứng: `?drawer=warehouse` vẫn mở được drawer tạo kho (deep link), xác nhận nguyên nhân ở nút header chứ không phải quyền/drawer.

- Evidence: `08_testing/evidence/followup4-2026-12-21/data/inventory-header-actions-probe.json` (11 màn × 3 role: expected/present/missing + console; summary admin/V2/V1: 8 missing/11), `data/inventory-header-actions-control-probe.json` (form/workflow/catalog/attendance header buttons render), `data/inventory-permission-probe.json` (V2 JWT decode includes `inventory:warehouse:manage`), `data/inventory-ng-probe.json` (DOM header chỉ 3 button; không có `ng` debug), `data/footer-lowviewport-probe.json` (deepLink `?drawer=warehouse` drawerOpen=true); ảnh `f01-matrix-ab/1440x1000/02-inventory-warehouses.png`, `f01-matrix-ab/840x700/02-inventory-warehouses.png`, `f05-regression/1440x1000/01-inventory-warehouses-desktop-1440x1000.png`.
- Không ghi dữ liệu (0 write), không in credential/token; không sửa code.

## 4. Lịch sử

| Phiên bản | Ngày | Người cập nhật | Trạng thái | Nội dung |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-21 | `sdlc-qa` | **Open** | QA 8.7 phát hiện hồi quy follow-up 4: 8/8 action button data-view inventory không render trên admin/V2/V1 (nguyên nhân `@if`+`@for` lồng trong `app-page-header` projection); evidence probe JSON + ảnh; đề nghị `sdlc-developer` sửa và QA retest |
| 0.2 | 2026-12-21 | `sdlc-developer` | **Fixed — chờ QA retest** | Dev 4C bọc action buttons trong wrapper tĩnh `[page-header-actions]`; admin 8/8 visible h32, V2 theo quyền, V1 không nút tạo; build/deploy + smoke; chờ QA retest 8.8 |

## 5. Dev xử lý 4C (2026-12-21) — Fixed — chờ QA retest

- **Root cause:** `@if (!hideActions()) { @for (action of config().actions) { ... } }` lồng trực tiếp trong `<app-page-header>` không được `ng-content select="[page-header-actions]"` chiếu ra; chỉ 3 nút tĩnh columns/reset/refresh còn lại.
- **Sửa:** bọc toàn bộ action buttons trong wrapper tĩnh `<div page-header-actions class="flex shrink-0 flex-wrap items-center gap-1">` trong `plugins/inventory/web/src/app/components/inventory-data-view.component.html`; gắn `page-header-actions` cho `app-table-columns`/reset/refresh; giữ `[buttonId]="hostId() + '-btn-' + action.idSuffix"`, quyền `canAction`, `hideActions()`, thứ tự phụ→chính, 1 `h1`.
- **Kiểm chứng thực tế bundle served:** admin 1440×1000 thấy đủ **8/8** action visible, height 32px: `inventory-warehouse-btn-create`, `inventory-sku-btn-create`, `inventory-receipt-btn-create`, `inventory-issue-btn-create`, `inventory-transfer-btn-create`, `inventory-stocktake-btn-create`, `inventory-report-btn-export`, `inventory-period-btn-close`; + 3 nút columns/reset/refresh height 32px. V2 thấy đúng theo quyền (`warehouse/sku/stocktake/period:manage` → create/export/close; ẩn create phiếu nhập/xuất/chuyển do thiếu `inventory:voucher:manage`); V1 không thấy nút tạo, vẫn 1 `h1`; 0 console.error/API 4xx/overflow.

## 6. QA retest 8.8 (2026-12-21) — **Pass → Verified — Done**

- **Baseline:** branch `feat/sprint-13-rework4-inventory`, HEAD `bbd537719d81b50a68de4eb83bb8dd563f85c012` + working tree follow-up 3+4B+4C chưa commit (QA không sửa code/config/nginx/loader/DB; không commit/push); 4 container healthy; served `index.html` md5 `d901572470c90ed68f10cf0c4e6d9f5e`; token served == recompute 10 styles (mask trong evidence); 10/10 module `main.js` served==local; tenant `qa-s22-demo`; QA read-only 0 write. Chi tiết + ảnh: [TR-S13-001 8.8 §27](../08_testing/01_TR-S13-001_inventory_acceptance.md).
- **Đo thật (`docs/sprints/sprint_13_plugin_inventory/08_testing/evidence/followup4d-2026-12-21/data/bugs-b.json` `bug801`, `docs/sprints/sprint_13_plugin_inventory/08_testing/evidence/followup4d-2026-12-21/data/bug801-roles.json`; ảnh `docs/sprints/sprint_13_plugin_inventory/08_testing/evidence/followup4d-2026-12-21/f06-bug-verify/1440x1000/801-admin-*-actions.png`, `801-admin-*-(drawer|export).png`, `801-V2-*-visible|hidden.png`, `801-V1-*-visible|hidden.png`):**
  - Admin 8/8 màn: `inventory-warehouse-btn-create`, `inventory-sku-btn-create`, `inventory-receipt-btn-create`, `inventory-issue-btn-create`, `inventory-transfer-btn-create`, `inventory-stocktake-btn-create`, `inventory-report-btn-export`, `inventory-period-btn-close` visible; 1 h1/màn; 0 dup; overflow 0; 0 console.
  - V2: warehouses/skus/stocktakes/reports/period-locks visible; receipts/issues/transfers ẩn (đúng role projection); V1: 6 nút tạo ẩn; reports export + period-locks close visible.
  - Click: warehouses/skus/receipts/issues/transfers/stocktakes mở drawer đúng panel (6/6) + `?drawer=` trên URL, 1 h1, 0 dup; reports export: 3 response 200 kể cả `/reports/xnt/export?format=csv`, download `inventory-xnt.csv`, toast "Đã xuất báo cáo CSV"; period-locks mở drawer `period-create`, header action ẩn → `btnCount=1`, `btnInHeaderVisible=0`, `btnInDrawerVisible=1`, `dupIds=[]`.
- **Kết luận:** `BUG-801` **Pass → Verified — Done** (đóng); giữ lịch sử Reopened 8.7.
