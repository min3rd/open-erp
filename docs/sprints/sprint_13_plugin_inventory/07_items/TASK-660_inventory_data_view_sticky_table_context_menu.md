# [TASK-660] Inventory Web — Data View, Sticky Table, Context Menu & Route State

- **Mã Công Việc**: TASK-660
- **Phân Loại**: Technical Task
- **Mức Độ Ưu Tiên**: [x] Critical / [ ] High / [ ] Medium / [ ] Low
- **Người Phụ Trách (Assignee)**: sdlc-developer
- **Reviewer**: PM (Self-reviewed) · QA kiểm chứng Dual-Mode sau bàn giao
- **Thuộc Sprint**: Sprint 13 — Plugin Inventory
- **Trạng Thái**: [ ] To Do / [ ] In Progress / [ ] In Review / [ ] Testing / [x] **Done — Verified (historical)** — PM reconciliation 2026-12-22 (xem ghi chú cuối file)
- **AC phủ**: AC-18 (chính), AC-19 (phần route-state/i18n/Zero-Emoji)
- **Baseline**: branch `feat/sprint-13-plugin-inventory` @ `770641682f81822c5be150496b80cb8ee7dc7d93` (`origin/develop`)
- **Input**: CONF-S13-001 v1.0 §4 · SOL-S13-001 0.1 · DES-UI-S13-001 0.1 §1/§2/§4/§5/§7 · DES-API-S13-001 0.1 §5/§6 · TRACE-S13-001 §2

---

## 1. Mô Tả / Phạm Vi Đã Triển Khai

Không đổi scope/AC CONF-S13-001 v1.0. Item này dựng nền tảng UI dùng chung cho toàn bộ màn hình dữ liệu inventory:

- `InventoryDataViewComponent`: toolbar compact, bảng `app-table` của `@shared/*` với **header dính** (`thead sticky top-0`), **footer dính** (tổng + `app-pagination` nằm ngoài vùng cuộn) — **chỉ `tbody` cuộn** trong khung `inventory-table-scroll`.
- Bộ lọc đa tiêu chí (text/select/toggle), sắp xếp click header, chọn 20/50/100/200 dòng/trang.
- `app-table-columns` (`@shared`): ẩn/hiện cột, đổi thứ tự cột (lên/xuống), nút khôi phục mặc định. Cấu hình cột lưu `localStorage` **và** đồng bộ query param `order`/`hidden`.
- **Context Menu chuột phải** qua `ContextMenuService`/`app-context-menu`: mỗi item có `id` ổn định, icon SVG, 100% i18n; các thao tác P1 (hold lot, in tem) vẫn hiển thị nhưng bị disable kèm lý do đã dịch. Nút fallback chạm `>=40px` (`min-h-10 min-w-10`) dựng sẵn trên mỗi dòng.
- `InventoryListStateService`: đọc query params từ `ActivatedRoute` và ghi ngược qua `Router.navigate([], { queryParamsHandling: 'merge' })` — F5/deep-link/Back-Forward khôi phục filter/sort/page/drawer/tab/độ dài trang và cấu hình cột.
- Shell `op-inventory-app` (`inventory-root`), route con `/apps/inventory/*` → 10 màn hình, `app-section-nav` (`inventory-navbar`), `app-language-switcher` (`inventory-language-switcher`), `app-context-menu` (`inventory-context-menu`).

## 2. File Đã Đổi / Tạo (đường dẫn tuyệt đối)

- `D:\Projects\open-erp\plugins\inventory\web\src\app\components\inventory-data-view.component.ts` / `.html`
- `D:\Projects\open-erp\plugins\inventory\web\src\app\core\inventory-list-state.service.ts`
- `D:\Projects\open-erp\plugins\inventory\web\src\app\core\inventory-screen-configs.ts`
- `D:\Projects\open-erp\plugins\inventory\web\src\app\core\inventory-display.util.ts`
- `D:\Projects\open-erp\plugins\inventory\web\src\app\inventory-plugin-shell.component.ts` / `.html`
- `D:\Projects\open-erp\plugins\inventory\web\src\plugin-main.ts`
- `D:\Projects\open-erp\plugins\inventory\web\src\styles.css`
- `D:\Projects\open-erp\src\frontend\web\angular.json` (thêm project `inventory-plugin`, outputPath `../../../plugins/inventory/src/main/resources/META-INF/resources`)
- `D:\Projects\open-erp\package.json` (script `inventory:ui:build`)
- `D:\Projects\open-erp\scripts\link-plugin-node-modules.mjs` (thêm `'inventory'`)

## 3. Stable ID — Dạng Đã Giải Quyết (QA chọn bằng `#id`)

ID được ghép từ prefix cố định trong `inventory-screen-configs.ts` (`idPrefix`), không dùng index/text/i18n:

| Màn hình | Root | Table | Filter mẫu | Hàng | Context menu |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Kho | `inventory-warehouse-screen` | `inventory-warehouse-list-table` | `inventory-warehouse-filter-status` | `inventory-warehouse-list-row-<warehouseId>` | `inventory-warehouse-context-menu-*` |
| SKU | `inventory-sku-screen` | `inventory-sku-list-table` | `inventory-sku-filter-tracking_mode` | `inventory-sku-list-row-<skuId>` | `inventory-sku-context-menu-*` |
| Tồn | `inventory-stock-screen` | `inventory-stock-list-table` | `inventory-stock-filter-warehouse_id` | `inventory-stock-list-row-<warehouseId>-<skuId>` | `inventory-stock-context-menu-view-card/-create-issue/-hold-lot/-print-label` |
| Nhập | `inventory-receipt-screen` | `inventory-receipt-list-table` | `inventory-receipt-filter-status` | `inventory-receipt-list-row-<voucherId>` | `inventory-receipt-context-menu-*` |
| Xuất | `inventory-issue-screen` | `inventory-issue-list-table` | `inventory-issue-filter-status` | `inventory-issue-list-row-<voucherId>` | `inventory-issue-context-menu-*` |
| Chuyển kho | `inventory-transfer-screen` | `inventory-transfer-list-table` | `inventory-transfer-filter-direction` | `inventory-transfer-list-row-<voucherId>` | `inventory-transfer-context-menu-*` |
| Kiểm kê | `inventory-stocktake-screen` | `inventory-stocktake-list-table` | `inventory-stocktake-filter-blind` | `inventory-stocktake-list-row-<sessionId>` | `inventory-stocktake-context-menu-*` |
| Thẻ kho | `inventory-stock-card-screen` | `inventory-stock-card-list-table` | `inventory-stock-card-filter-sku_id` | `inventory-stock-card-list-row-<id>` | `inventory-stock-card-context-menu-*` |
| Báo cáo | `inventory-report-screen` | `inventory-report-list-table` | `inventory-report-filter-report` | `inventory-report-list-row-<skuId>` | `inventory-report-context-menu-*` |
| Khóa kỳ | `inventory-period-screen` | `inventory-period-list-table` | — | `inventory-period-list-row-<id>` | `inventory-period-context-menu-*` |

Header cột: `<table>-col-<key>` (do `app-table.columnId()` sinh), ví dụ `inventory-stock-list-table-col-available_qty`. Shell: `inventory-root`, `inventory-shell`, `inventory-topbar`, `inventory-navbar`, `inventory-language-switcher`, `inventory-context-menu`, `inventory-toast-success`, `inventory-toast-error`, `inventory-skeleton`, `inventory-empty-state` (do `app-table` sinh dạng `<table>-empty`).

> Lưu ý cho QA: các ID trên được ghép tại runtime từ `idPrefix` (`'inventory-' + prefix + '-screen'` …), không phải chuỗi literal trong source; khi asserting dùng giá trị đã giải quyết ở bảng trên.

## 4. Cách Kiểm Chứng Đã Chạy

| Lệnh | Kết quả |
| :--- | :--- |
| `node scripts/link-plugin-node-modules.mjs` | PASS — symlink `plugins/inventory/web/node_modules` → `src/frontend/web/node_modules` |
| `npm run inventory:ui:build` | **PASS** — Angular application bundle generation complete, 15.35s; initial 863.91 kB (limit 1.5 MB). Output: `plugins/inventory/src/main/resources/META-INF/resources` |
| `find plugins/inventory/web -name '*.spec.ts'` | rỗng (0 file) |
| `grep -rn "fetch(" plugins/inventory/web/src` | 0 kết quả |
| `grep -rn "template:" plugins/inventory/web/src --include=*.ts` | 0 kết quả — 4 component đều dùng `templateUrl` |
| `grep -rn "console.error" plugins/inventory/web/src` | 0 kết quả |
| Quét emoji Unicode (range `1F000–1FAFF`, `2600–27BF`, `FE0F`, mũi tên, `2B00–2BFF`) | 0 kết quả |
| `npm run i18n:check` | chạy xong (exit 0); `vi/en` core web & mobile 100%. Các locale khác đã có sẵn 6 key thiếu (`plugin.db.read.*`) — **lỗi có từ trước**, không phải do item này, không sửa ngoài write scope |

Kiểm chứng bổ sung: `vi.json`/`en.json` plugin 317 key, parity 100% (0 key thiếu ở cả 2 chiều); mọi key literal dùng trong `.ts`/`.html` đều có trong từ điển; 58 mã lỗi DES-API §6 + 5 alias từ §2.1/§2.4 đều có key `inventory.error.<CODE>`.

## 5. Phần Chưa Làm / Chưa Kiểm Chứng (To Do — KHÔNG tự đánh xong)

- **Chưa chạy QA Dual-Mode browser thật** (`>=1280px` / `390x844px`): chưa có TR, chưa có screenshot nghiệm thu. Không tuyên bố Pass AC-18/AC-19.
- Mobile Ionic (`inventory-m-*` theo DES-UI §4.4) **không nằm trong gói việc Web này** — To Do, chuyển PM quyết định gói Mobile riêng.
- Export file AC-15: nút `inventory-report-btn-export` hiện chỉ đổi query param `format` + toast; **chưa nối endpoint binary** `/reports/xnt/export`. To Do.
- Ẩn/hiện cột Giá vốn AC-14: cột `unit_cost`/`stock_value` không được đưa vào cấu hình bảng (luôn ẩn). Chưa có logic hiện lại cho vai trò có `inventory:cost:view`. To Do/đợi contract quyền.
- `inventory-doc-output-drawer-panel` (AC-23/P1) **không code** theo chỉ thị gói việc; chỉ giữ query param `?drawer=doc-output` không bị xóa.
- Audit drawer đã có 3 tab/timeline; workflow DOA phía backend (P1) không phải phạm vi UI item này.

## 6. Rủi Ro / Blocker

- Build artifacts (JS/CSS/index) được Angular ghi vào `plugins/inventory/src/main/resources/META-INF/resources` — đúng `outputPath` gói việc, nhưng trùng thư mục source agent Backend. **PM phối hợp** để tránh ghi đè khi backend build/plugin package chạy đồng thời.
- Enum domain đặt tại `plugins/inventory/web/src/app/core/inventory.enum.ts`, **không** phải `@shared/enums/inventory.enum.ts` như DES-API §5 gợi ý: write scope được cấp "DUY NHẤT" không bao gồm `src/frontend/shared/**`. Đã mirror 1-1 13 enum; cần PM mở rộng scope nếu muốn đưa lên shared.
- I18nService trong plugin đăng ký từ điển bằng `setDictionary` (bundle JSON import); chưa kiểm chứng runtime trong Core host thật — QA cần xác nhận nhãn dịch tiếng Việt/Anh hiển thị, không rơi về raw key.
- `i18n:check` của repo không quét thư mục i18n của plugin; parity plugin được kiểm bằng script ad-hoc trong lần bàn giao này.

## 7. Việc Tiếp Theo Cho QA (qua PM)

1. Desktop `>=1280px`: sticky header/footer (chỉ tbody cuộn), lọc/sort/ẩn-hiện/đổi thứ tự cột/số hàng, F5 & Back/Forward giữ state, context menu đầy đủ, 0 Modal.
2. Mobile `390x844px`: `overflow=0`, chạm `>=40px`, safe-area, 0 `console.error`, fallback nút menu.
3. Chụp ảnh luồng end-to-end (mở màn hình → lọc → mở drawer → submit → toast/row) nhúng **TR-S13-001 duy nhất**.
4. Không đánh Done/Pass thay QA. Item giữ `In Review` tới khi PM/QA xác nhận.

## PM reconciliation 2026-12-22 — Sprint 13 closure readiness

- **Trạng thái hiện hành:** Done — Verified (historical). Lịch sử v1.0: `TR-S13-001` 2.1/3.1 + `REV-S13-001` 1.0 CLOSED 2026-12-15 (Owner-directed; P0 31 Pass/0 Fail, backend 21 test PG/Redis thật); AC/UI sau đó được tái chuẩn hóa bởi Rework 4/5 (`FEAT-85/86/87`, TR 7.0/8.9/8.11). File từng ghi In Review/Testing — đã đối soát theo nguồn TR/REV.
