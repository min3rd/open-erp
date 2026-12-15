# [DES-UI-S13-001] Thiết Kế Giao Diện `plugins/inventory` (Web Desktop & Mobile Ionic)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | DES-UI-S13-001 / Thiết kế UI/UX (Bước 06) / Sprint 13 |
| Trạng thái / phiên bản / cập nhật | Design Ready — In Review (`Self-reviewed`; chờ PM/khách hàng) / 0.1 / 2026-12-15 |
| Owner / reviewer | Solution Architect (`sdlc-architect`) / Self-reviewed (gate độc lập `Pending`) |
| Đầu vào | [SOL-S13-001](../../05_solutions/01_SOL-S13-001_inventory_solution.md) 0.1 · [ADR-S13-003](../../05_solutions/04_ADR-S13-003_cross_plugin_and_printing.md) 0.1 · [DES-API-S13-001](../api/01_DES-API-S13-001_inventory_api.md) 0.1 · [CONF-S13-001](../../04_confirmation/01_CONF-S13-001_sprint_13_scope_and_ac.md) 1.0 (`AC-18`,`AC-19`,`AC-20`) · [ui_ux_standards.md](../../../../../.agents/rules/ui_ux_standards.md) Mục 7–8 |
| Đọc trước / đọc tiếp | DES-API-S13-001 / [TRACE-S13-001](../01_TRACE-S13-001_ac_traceability.md) |

---

## 1. Nguyên Tắc UI Bắt Buộc

- **Anti-Modal & Route-Driven State**: cấm popup Modal lập/sửa phiếu; dùng Split-View (danh sách trái — chi tiết/phải) + Nested Routes + **Stacked Drawer**. Mọi tab/filter/sort/page/drawer/stepper/master-detail **đồng bộ 2 chiều lên URL** (F5/deep-link/Back-Forward khôi phục 100%); cấm lưu thuần `signal()` cục bộ.
- **Data View & Sticky Table**: mọi bảng dùng `@shared/*` (tự xây, không thư viện ngoài) — cố định `thead`/`tfoot` (chỉ `tbody` cuộn), lọc đa tiêu chí, sort, ẩn/hiện cột, kéo đổi thứ tự cột, chọn 20/50/100/200 dòng/trang, lưu preference, **Context Menu chuột phải đầy đủ**, filter/sort/page → URL.
- **High Density & Sharp**: `text-xs`/`text-sm`, `p-1`/`p-2`/`gap-1`, `rounded-none`/`rounded-sm`, `border-neutral-200 dark:border-neutral-800`; không banner/subtitle dài — icon ngữ nghĩa + Tooltip (`title`/directive) với nội dung đã i18n.
- **100% i18n & Zero-Emoji**: mọi nhãn, placeholder, tooltip, aria-label, enum status, chuỗi nội suy (`params`) đi qua `TranslateDirective/Pipe` từ `vi.json`/`en.json`; **0 emoji Unicode**; icon là SVG/component riêng.
- **Stable ID Invariant (Mục 8)**: mọi root/component/phần tử tương tác & dữ liệu có `id` ASCII `kebab-case` `<plugin>-<screen>-<element>[-<key>]`, prefix `inventory-`. Component shared nhận input riêng `inputId`/`buttonId`/`panelId`/`hostId` (cấm input tên `id`), forward đúng 1 phần tử native. Không ID random/index/text-i18n làm selector.
- **Drawer Footer**: `<div drawer-footer>` chỉ chứa `flex items-center gap-2`, **cấm** `bg-surface`/`bg-*`/`border-t`/`p-*` (vỏ `app-drawer` đã có nền+viền).
- **Dual-Mode**: Desktop `>=1280px` đầy đủ; Mobile Ionic `390x844px`, `overflow=0`, chạm `>=40px`, safe-area, 0 `console.error`, screenshot nghiệm thu nhúng TR.

---

## 2. Route & Query State

Base mount: Core shell route `/apps/inventory` → Web Component `<op-inventory-app id="inventory-root">`. Các route con (Nested):

| Route (Desktop) | Màn hình | Query params đồng bộ URL |
| :--- | :--- | :--- |
| `/apps/inventory/warehouses` | Kho & cây Zone/Rack/Bin | `?tab=list\|tree&warehouseId=...&status=...&q=...&page=0&size=20&sort=code,asc&drawer=warehouse\|bin&id=...` |
| `/apps/inventory/skus` | Danh mục SKU & Multi-UoM | `?trackingMode=...&categoryId=...&q=...&page&size&sort&drawer=sku&id=...` |
| `/apps/inventory/stock` | Tồn 5 chỉ số / Lô / Serial | `?warehouseId=...&view=by-sku\|by-lot\|by-serial&belowMin=true&nearExpiry=true&sort=availableQty,asc&page&size&drawer=stock-card\|audit&skuId=...` |
| `/apps/inventory/receipts` | Nhập kho + QC + Backorder (Split-View) | `?status=...&voucherType=...&warehouseId=...&page&size&drawer=receipt&id=...` |
| `/apps/inventory/issues` | Xuất kho / Giữ hàng / Picking | `?type=...&status=...&drawer=issue\|reservation&id=...` |
| `/apps/inventory/transfers` | Chuyển kho 1 & 2 bước | `?direction=incoming\|outgoing&status=IN_TRANSIT&page&size&drawer=transfer&id=...` |
| `/apps/inventory/stocktakes` | Kiểm kê / Blind Count | `?stocktakeId=...&blind=true&tab=lines\|review&page&size&drawer=stocktake` |
| `/apps/inventory/stock-card` | Thẻ kho | `?from=...&to=...&warehouseId=...&skuId=...&lotId=...&page&size` |
| `/apps/inventory/reports` | XNT / Aging / Export | `?report=xnt\|aging&from&to&warehouseId&skuId&page&size&format=csv\|xlsx` |
| `/apps/inventory/period-locks` | Khóa kỳ | `?tab=locks&page&size&drawer=period` |
| (drawer chồng) | Audit & Lineage | `?drawer=audit&auditTab=approval\|diff\|lineage&entityType=...&entityId=...` |
| (drawer chồng) | Print & Email (S16) | `?drawer=doc-output&templateId=...&format=pdf\|docx\|xlsx&labelMm=50x30` |

Mobile route (Ionic): `/apps/inventory/m/scan`, `/m/receiving?receiptId=...&idempotencyKey=...`, `/m/picking?issueId=...`, `/m/transfer-receive?transferId=...`, `/m/count?stocktakeId=...&blind=true`. Mọi màn hình đọc query params từ `ActivatedRoute` và ghi ngược qua `router.navigate([], { queryParams: {...}, queryParamsHandling: 'merge' })`.

---

## 3. Danh Mục Màn Hình Desktop vs Mobile

| Màn hình | Desktop (`>=1280px`) | Mobile (`390x844px`) | AC |
| :--- | :--- | :--- | :--- |
| Kho/Zone/Rack/Bin & SKU | Đầy đủ Sticky Table + Drawer + cây | Chỉ tra cứu & quét mã xem nhanh | AC-03 |
| Tồn 5 chỉ số/Lô/Serial | Sticky Table + ẩn/hiện/đổi cột + Context Menu | Thẻ gọn + Action Sheet `>=40px` | AC-04, AC-18 |
| Nhập kho/QC/Backorder | Split-View lập phiếu + Drawer QC | Quét Barcode/Lot/Serial, nhập thực nhận | AC-05 |
| Giữ hàng & Xuất FEFO/FIFO/Serial | Drawer quản lý reservation + Picking list | Xem Picking theo Bin + quét xuất | AC-06, AC-08 |
| Chuyển kho 1/2 bước | Đầy đủ + In-Transit board | Xác nhận xuất chuyển & quét nhận | AC-10 |
| Kiểm kê (Cycle/Blind) | Lập/Phân công/Review/Duyệt | Quét đếm mù + chốt số thực tế | AC-11 |
| Thẻ kho/XNT/Aging/Khóa kỳ | Đầy đủ + Export | Chỉ lịch sử giao dịch gần nhất | AC-13, AC-15 |
| Audit & Lineage | Drawer 3 tab + Export log | Xem lịch sử duyệt gần nhất | AC-21 |
| Form động (plugins/form) | Form Studio + render | Điền form đã publish (`>=40px`) | AC-22 |
| In/Email (document-template S16) | Preview PDF + Batch Print + Email | Xem/Tải PDF, In tem (`>=40px`) | AC-23 |

---

## 4. Bảng Stable ID (`<plugin>-<screen>-<element>[-<key>]`)

Prefix `inventory-`. `<key>` = khóa nghiệp vụ (`warehouseId`, `skuId`, `voucherId`, `lineId`, UUID) — **không** index mảng. Mọi ID là ASCII `kebab-case`, duy nhất tại một thời điểm (kể cả stacked drawer). QA chọn bằng `#id`.

### 4.1. Root, Shell & Shared

| ID | Phần tử | Ghi chú |
| :--- | :--- | :--- |
| `inventory-root` | Host Web Component (Core mount) | `<op-inventory-app id="inventory-root">` |
| `inventory-topbar` | Thanh công cụ dùng chung | component share, `hostId` |
| `inventory-navbar` | Điều hướng module | `@shared`, `hostId` |
| `inventory-language-switcher` | Chuyển ngôn ngữ | `@shared`, `buttonId` |
| `inventory-context-menu` | Context Menu dùng chung | mỗi item ID riêng, đóng bằng Esc |
| `inventory-toast-success` / `inventory-toast-error` | Thông báo sau submit | 100% i18n theo `code` |
| `inventory-skeleton` / `inventory-empty-state` | Loading/Empty | assert được |

### 4.2. Warehouse / Bin / SKU

| ID | Phần tử | AC |
| :--- | :--- | :--- |
| `inventory-warehouse-screen` | Root màn hình | AC-03 |
| `inventory-warehouse-filter-status` | Bộ lọc trạng thái (`inputId`) | AC-18 |
| `inventory-warehouse-list-table` | Sticky Table | AC-18 |
| `inventory-warehouse-list-col-code` / `-col-type` / `-col-status` | Header cột | AC-18 |
| `inventory-warehouse-list-row-<warehouseId>` | Dòng dữ liệu | AC-03 |
| `inventory-warehouse-list-btn-create` | Nút tạo kho (`buttonId`) | AC-03 |
| `inventory-warehouse-tree-panel` | Cây Zone/Rack/Bin (`panelId`) | AC-03 |
| `inventory-warehouse-tree-node-<binId>` | Node Bin | AC-03 |
| `inventory-warehouse-drawer-panel` | Drawer (`panelId`) | AC-19 |
| `inventory-warehouse-drawer-input-code` | Input mã kho (`inputId`) | AC-03 |
| `inventory-warehouse-drawer-save` | Nút Lưu (`buttonId`) | AC-03 |
| `inventory-bin-list-row-<binId>` / `inventory-bin-btn-freeze-<binId>` | Dòng/đóng băng Bin | AC-03 |
| `inventory-sku-screen` | Root màn hình SKU | AC-03 |
| `inventory-sku-list-table` / `inventory-sku-list-row-<skuId>` | Table/dòng | AC-18 |
| `inventory-sku-filter-tracking` | Lọc tracking mode | AC-18 |
| `inventory-sku-drawer-input-base-uom` | Input Base UoM (`inputId`) | AC-03 |
| `inventory-sku-drawer-add-uom` | Thêm UoM quy đổi | AC-03 |
| `inventory-sku-context-menu-stock-card` | Context menu Xem thẻ kho | AC-18 |

### 4.3. Tồn Kho / Chứng Từ / Kiểm Kê

| ID | Phần tử | AC |
| :--- | :--- | :--- |
| `inventory-stock-screen` | Root màn hình tồn | AC-04 |
| `inventory-stock-filter-warehouse` | Lọc kho | AC-18 |
| `inventory-stock-tabs` / `inventory-stock-tab-by-lot` | Tab chuyển view | AC-19 |
| `inventory-stock-list-table` | Sticky Table 5 chỉ số | AC-18 |
| `inventory-stock-list-col-on-hand` / `-col-reserved` / `-col-available` / `-col-in-transit` / `-col-incoming` | Header 5 cột | AC-04 |
| `inventory-stock-list-row-<warehouseId>-<skuId>` | Dòng tồn | AC-04 |
| `inventory-stock-context-menu-create-issue` / `-view-card` / `-hold-lot` / `-print-label` | Context menu đầy đủ | AC-18 |
| `inventory-receipt-screen` / `inventory-receipt-list-table` / `inventory-receipt-list-row-<voucherId>` | Nhập kho Split-View | AC-05 |
| `inventory-receipt-detail-form` / `inventory-receipt-line-row-<lineId>` | Form & dòng chi tiết | AC-05 |
| `inventory-receipt-input-actual-qty-<lineId>` | Input thực nhận (`inputId`) | AC-05 |
| `inventory-receipt-btn-receive` / `inventory-receipt-btn-backorder` | Ghi sổ / Backorder | AC-05 |
| `inventory-issue-screen` / `inventory-issue-list-table` / `inventory-issue-drawer-panel` | Xuất kho | AC-08 |
| `inventory-issue-picking-row-<lineId>` | Dòng gợi ý FEFO/FIFO | AC-08 |
| `inventory-reservation-list-table` / `inventory-reservation-row-<reservationId>` / `inventory-reservation-btn-release-<reservationId>` | Giữ hàng | AC-06, AC-07 |
| `inventory-transfer-list-table` / `inventory-transfer-row-<voucherId>` / `inventory-transfer-btn-dispatch` / `-btn-receive` | Chuyển kho | AC-10 |
| `inventory-stocktake-screen` / `inventory-stocktake-list-row-<sessionId>` / `inventory-stocktake-btn-start` / `-btn-review` / `-btn-approve` | Kiểm kê | AC-11 |
| `inventory-stocktake-count-input-<lineId>` | Input đếm (`inputId`, Mobile) | AC-11 |
| `inventory-stocktake-blind-notice` | Tooltip/icon trạng thái mù (không lộ số) | AC-11 |
| `inventory-report-screen` / `inventory-report-btn-export` / `inventory-report-table` | XNT/Aging/Export | AC-15 |
| `inventory-period-list-table` / `inventory-period-btn-close` / `inventory-period-btn-unlock` | Khóa kỳ | AC-13 |
| `inventory-audit-drawer-panel` / `inventory-audit-tab-approval` / `-tab-diff` / `-tab-lineage` / `inventory-audit-timeline-<eventId>` | Drawer Audit & Lineage | AC-21 |
| `inventory-doc-output-drawer-panel` / `inventory-doc-btn-preview` / `inventory-doc-btn-batch-print` / `inventory-doc-btn-email-ncc` | Drawer S16 (component `op-doctpl-output-drawer`, `panelId`) | AC-23 |

### 4.4. Mobile Ionic (`id` trên host light-DOM)

| ID | Phần tử | Selector thao tác | AC |
| :--- | :--- | :--- | :--- |
| `inventory-m-scan-screen` | Root quét mã | `<ion-button id="inventory-m-scan-btn">` | AC-23 |
| `inventory-m-scan-input` | `ion-input` quét | `#inventory-m-scan-input input` (xuyên shadow) | AC-18 |
| `inventory-m-receiving-screen` / `inventory-m-receiving-btn-confirm` | Nhập thực nhận | `ion-button id`, chạm `>=40px` | AC-05 |
| `inventory-m-picking-screen` / `inventory-m-picking-row-<lineId>` | Soạn hàng xuất | Action Sheet | AC-08 |
| `inventory-m-transfer-receive-btn-confirm` | Nhận chuyển kho | `>=40px` | AC-10 |
| `inventory-m-count-screen` / `inventory-m-count-input-<lineId>` | Đếm kiểm kê mù | `#... input` | AC-11 |
| `inventory-m-action-sheet` / `inventory-m-action-btn-<key>` | Fallback Context Menu (`>=40x40px`, `overflow=0`) | 100% i18n | AC-18 |

---

## 5. Shared Components & Design Tokens

| Component (@shared) | Input ID chuyên biệt | Dùng ở |
| :--- | :--- | :--- |
| `app-sharp-input` | `inputId` | mọi form (mã kho, SKU, qty, actual qty...) |
| `app-sharp-select` | `inputId` | filter warehouse/tracking/status |
| `app-sharp-textarea` | `inputId` | reason, note |
| `app-sharp-toggle` | `inputId` | blind_count, require_qc, allow_negative |
| `app-sharp-button` | `buttonId` | mọi nút |
| `app-drawer` | `panelId` | warehouse/sku/receipt/issue/transfer/stocktake/audit/doc-output |
| `app-data-table` | `hostId` + `columnKeys` | mọi bảng (sticky header/footer, context menu) |
| `app-context-menu` | `hostId` | mọi bảng + fallback mobile |
| `app-language-switcher`, `app-topbar`, `app-navbar` | `hostId`/`buttonId` | shell |

Style tokens: `ColorVariant`, `SizeVariant`, `ShapeVariant` (`@shared/enums/theme.enum`); theme mặc định `SHARP` (`rounded-none`/`rounded-sm`); cấm `rounded-xl/full`; density `text-xs`/`text-sm`, `p-1`/`p-2`.

---

## 6. i18n Keys (`vi.json` / `en.json`)

Mọi key dưới đây phải có trong cả 2 file; giá trị minh họa (không emoji).

| Key | `vi.json` | `en.json` |
| :--- | :--- | :--- |
| `inventory.section.title` | Quản lý kho | Inventory management |
| `inventory.warehouse.title` | Danh mục kho | Warehouses |
| `inventory.warehouse.field.code` | Mã kho | Warehouse code |
| `inventory.warehouse.btn.create` | Tạo kho | Create warehouse |
| `inventory.sku.title` | Hàng hóa lưu kho | Stock keeping units |
| `inventory.sku.tracking.mode` | Chế độ truy xuất | Tracking mode |
| `inventory.stock.title` | Tồn kho | Stock balances |
| `inventory.stock.col.on_hand` | Tồn thực tế | On-hand |
| `inventory.stock.col.reserved` | Đang giữ | Reserved |
| `inventory.stock.col.available` | Khả dụng | Available |
| `inventory.stock.col.in_transit` | Đang đi đường | In-transit |
| `inventory.stock.col.incoming` | Chờ về | Incoming |
| `inventory.receipt.title` | Phiếu nhập kho | Goods receipt |
| `inventory.receipt.btn.receive` | Ghi nhận thực nhận | Confirm receipt |
| `inventory.receipt.btn.backorder` | Tạo nhập bù | Create backorder |
| `inventory.issue.title` | Phiếu xuất kho | Goods issue |
| `inventory.issue.picking.strategy` | Chiến lược lấy hàng | Picking strategy |
| `inventory.transfer.title` | Chuyển kho | Stock transfer |
| `inventory.stocktake.title` | Kiểm kê | Stocktake |
| `inventory.stocktake.blind.notice` | Đang đếm mù, số hệ thống bị ẩn | Blind count, system quantity hidden |
| `inventory.report.xnt.title` | Báo cáo xuất nhập tồn | Stock in-out report |
| `inventory.period.title` | Khóa kỳ kho | Period closing |
| `inventory.audit.title` | Lịch sử duyệt & truy vết | Audit and lineage |
| `inventory.audit.tab.approval` | Lịch sử duyệt | Approval history |
| `inventory.audit.tab.diff` | Thay đổi trước/sau | Before/after diff |
| `inventory.audit.tab.lineage` | Chuỗi truy vết | Lineage |
| `inventory.context.view_card` | Xem thẻ kho | View stock card |
| `inventory.context.create_issue` | Tạo phiếu xuất | Create issue |
| `inventory.context.hold_lot` | Khóa lô | Hold lot |
| `inventory.context.print_label` | In tem nhãn | Print label |
| `inventory.doc.output.title` | In & gửi phiếu | Print and email |
| `inventory.doc.btn.batch_print` | In gộp | Batch print |
| `inventory.doc.btn.email_ncc` | Gửi email NCC | Email supplier |
| `inventory.doc.unavailable` | Dịch vụ in chưa sẵn sàng | Printing service unavailable |
| `inventory.error.ERR_INSUFFICIENT_AVAILABLE_STOCK` | Tồn khả dụng không đủ (có {available}, cần {requested}) | Available stock insufficient (have {available}, need {requested}) |
| `inventory.error.ERR_PERIOD_CLOSED` | Kỳ đã khóa đến {closed_until} | Period closed until {closed_until} |
| `inventory.error.SOD_VIOLATION` | Người tạo không được tự duyệt | Maker cannot approve own document |
| `inventory.error.ERR_NEGATIVE_STOCK_BLOCKED` | Không được xuất âm tồn kho | Negative stock is blocked |
| `enum.inventory.tracking_mode.LOT_EXPIRY` | Theo lô & hạn sử dụng | Lot and expiry |
| `enum.inventory.tracking_mode.SERIAL` | Theo số sê-ri | Serial number |
| `enum.inventory.voucher_type.DISPOSAL_OUT` | Xuất hủy | Disposal issue |
| `enum.inventory.voucher_status.POSTED` | Đã ghi sổ | Posted |

> Enum status/tracking mọi giá trị đều có key tương ứng (§5 DES-API); `params` nội suy bằng `translate: { available, requested, closed_until }`. Tooltip (`info`, `help-circle`, `shield`, `clock`, `filter`) dùng SVG icon + key i18n riêng (`inventory.tooltip.*`), không ghép emoji/chuỗi cứng.

---

## 7. Hành Trình, Loading/Empty/Error & Kiểm Chứng

| Trạng thái | Hiển thị | ID assert | AC |
| :--- | :--- | :--- | :--- |
| Loading | Skeleton hàng (`inventory-skeleton`) | `inventory-skeleton` | AC-18 |
| Empty | `inventory-empty-state`, key `inventory.common.empty` | `inventory-empty-state` | AC-18 |
| Error API | Toast `inventory-toast-error`, tra `inventory.error.<CODE>` + params | `inventory-toast-error` | AC-17 |
| Sau submit | Toast `inventory-toast-success` + row mới (URL cập nhật) | `inventory-toast-success` | AC-19 |
| Không có quyền cost | Ẩn cột `unit_cost`/`stock_value` (DTO đã bỏ field) | `inventory-stock-list-table` (không có col cost) | AC-14 |
| Blind Count | DTO không có `system_qty`/`variance`; hiển thị `inventory-stocktake-blind-notice` | `inventory-stocktake-blind-notice` | AC-11 |

**Kiểm chứng QA (Dual-Mode)**: Desktop `>=1280px` — Sticky header/footer cố định (chỉ tbody cuộn), ẩn/hiện & đổi thứ tự cột, Context Menu đầy đủ, F5 giữ URL state, 0 Modal lạm dụng. Mobile `390x844px` — `overflow=0`, chạm `>=40px`, safe-area, 0 `console.error`, ít nhất 1 luồng form Ionic xuyên shadow (mở → nhập `#id input` → submit → toast/row). 0 file `.spec.ts`. Ảnh luồng end-to-end nhúng TR-S13-001.

## 8. Trạng Thái

`Self-reviewed`. Gate reviewer/khách hàng `Pending`. Bảng ID/i18n là contract thiết kế; chưa có component/code/QA browser thật. Component `op-doctpl-output-drawer` là của S16, chỉ dẫn slot — không tự dựng engine in.
