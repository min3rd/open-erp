# TR-S12-010: Kiểm toán Giao diện, Layout, Lỗi Bị Che Phủ & Tính Đồng Nhất Panel/Ribbon trên Excel Web (`BUG-271`..`BUG-275`, `TASK-547`)

> **Cập nhật `2026-12-03`**: Toàn bộ item trong báo cáo này đã được sửa và QA sign-off tại [TR-S12-011](./11_TR-S12-011_excel_defect_fix_signoff.md) — **Excel gate PASS**. Nội dung dưới đây giữ nguyên làm baseline lịch sử.

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `TR-S12-010` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Test Report (UI / Layout / Occlusion / Design System Consistency Audit) |
| **Ngày chạy** | `2026-12-02` |
| **Người chạy** | QA Agent |
| **Yêu cầu gốc** | Chủ dự án: *"cả giao diện nữa, nhiều chỗ đang bị che hoặc không đúng layout. Giao diện các panel chưa đồng nhất với ribbon,..."* |
| **Tài liệu liên quan** | [TR-S12-009](./09_TR-S12-009_excel_full_ui_qa.md), [DES-UI-S12-001](../06_designs/ui/01_DES-UI-S12-001_office_webapp_ui.md), [FEAT-52](../07_items/FEAT-52_excel_365_web_full_parity_and_missing_features.md) |
| **Phạm vi** | 8 tab Ribbon (Classic `1440×900`, `1280×800`, Tablet `1024×768`, Single-Line `1440×900`, Tabs-Only Overlay), 9 Panel phải Excel + 3 Shared Drawers (`File`, `Thông tin`, `Cài đặt`), Dark Mode, Mobile `390×844`, Status Bar, Formula Bar (Expanded + Autocomplete/Hint), 15 Popovers, Chế độ `Page Layout` & `Page Break Preview` |
| **Driver** | [`plugins/office-webapp/web/scripts/qa-excel-ui-layout-audit.mjs`](../../../../plugins/office-webapp/web/scripts/qa-excel-ui-layout-audit.mjs) |
| **Bằng chứng** | [`excel-ui-audit.json`](./evidence/excel-ui-audit.json) và **28 ảnh chụp** tại [`08_testing/evidence/excel-qa-ui/`](./evidence/excel-qa-ui/panel-format-1440.png) (`0` console errors, `0` page errors) |
| **Kết luận** | **KHÔNG ĐẠT gate UI/Layout Excel**: Phát hiện **5 Bug mới** (`3 High`: [`BUG-271`](../07_items/BUG-271_excel_statusbar_double_spacer_misalignment.md)–[`BUG-273`](../07_items/BUG-273_excel_side_panels_inconsistent_with_fluent_ribbon_and_ui_defects.md); `2 Medium`: [`BUG-274`](../07_items/BUG-274_excel_data_and_format_panels_kitchen_sink_layout_and_contextual_mismatch.md)–[`BUG-275`](../07_items/BUG-275_excel_popovers_formula_hint_single_line_labels_and_page_view_defects.md)) và mở [`TASK-547`](../07_items/TASK-547_excel_ui_panel_design_system_unification_and_responsive_layout.md) đồng bộ hệ thống thiết kế Panel/Ribbon & sửa phân tầng z-index/layout đa màn hình. |

---

## 1. Tổng hợp kết quả đo đạc các bề mặt UI Excel

| Khu vực kiểm toán | Điều kiện đo | Kết quả đo / quan sát thực tế | Item liên quan |
| :--- | :--- | :--- | :--- |
| **Status Bar (`1440×900`)** | Chrome đáy trang | Tồn tại **2 `<span class="op-status-spacer">`** (`office-webapp.component.html:7056, 7107`), tạo khoảng trắng `434px` ở bên trái (`12..446px`) và đẩy `"Sẵn sàng"` (`454..502px`) + `"Thống kê Workbook"` (`510..636px`) ra **giữa thanh trạng thái**. *(Trên Mobile `390×844`, nút `100%` đo thật `40×40px` — không bị lỗi `< 40px`.)* | [`BUG-271`](../07_items/BUG-271_excel_statusbar_double_spacer_misalignment.md) |
| **Shared Drawers trong Excel (`1440×900`)** | Mở `Thông tin` & `Cài đặt` | Formula Bar (`z-index: 25`, `top: 185..217px`) đè lên `.op-info-drawer` & `.op-comments-panel.op-settings-panel` (`z-index: 20`, `top: 185px`): **che mất hoàn toàn tiêu đề `"Thông tin"` + nút `✕`** ([`panel-info-drawer-1440.png`](./evidence/excel-qa-ui/panel-info-drawer-1440.png)), **cắt đôi tiêu đề `"Cài đặt"`** ([`panel-settings-drawer-1440.png`](./evidence/excel-qa-ui/panel-settings-drawer-1440.png)), và che mất `308×32px` Formula Bar + Sheet Bar. | [`BUG-272`](../07_items/BUG-272_excel_zindex_and_fixed_panel_occlusion_on_desktop_tablet_mobile_and_overlay.md) |
| **Panel Tablet (`1024×768`)** | Mở `Định dạng ô` | `@media (max-width: 1179px)` (`styles.css:4072`) đặt `position: fixed; top: 79px` cùng `height: 100%` (`styles.css:3966`) -> panel cao `768px` (`bottom: 847 > vh 768`), **đè lên Ribbon (`308×98px`), Sheet Bar (`308×32px`), Status Bar (`320×26px`)**, đồng thời bị **Formula Bar (`z-index: 25`) cắt ngang chính giữa che mất hàng Font/Size/B/I/U** ([`panel-format-tablet-1024.png`](./evidence/excel-qa-ui/panel-format-tablet-1024.png)). Tab Home @1024 cắt 9 nút (`excelTableFmt`..`excelFind`). | [`BUG-272`](../07_items/BUG-272_excel_zindex_and_fixed_panel_occlusion_on_desktop_tablet_mobile_and_overlay.md) |
| **Panel Mobile (`390×844`)** | Mở `Kiểm tra dữ liệu` | `inset: 48px 0 44px 0` (`styles.css:4188`) bị `height: 100%` (`844px`) ghi đè -> `top: 48, bottom: 892 > vh 844`, tràn khỏi đáy viewport `48px` ([`panel-dv-mobile-390.png`](./evidence/excel-qa-ui/panel-dv-mobile-390.png)). | [`BUG-272`](../07_items/BUG-272_excel_zindex_and_fixed_panel_occlusion_on_desktop_tablet_mobile_and_overlay.md) |
| **Ribbon Overlay (`Chỉ hiển thị tab`)** | Click `Trang chủ` @1440 | `.op-ribbon-overlay` (`top: 79..179px`) trùm lên **Formula Bar (`100px` chồng lấp)** và che tiêu đề cột + **hàng 1–2** của lưới ([`ribbon-overlay-1440.png`](./evidence/excel-qa-ui/ribbon-overlay-1440.png)). | [`BUG-272`](../07_items/BUG-272_excel_zindex_and_fixed_panel_occlusion_on_desktop_tablet_mobile_and_overlay.md) |
| **9 Excel Side Panels vs. Fluent Ribbon** | Light + Dark `1440×900` | Cả 9 panel dùng lớp cũ `.op-pivot-panel`/`.op-chart-panel` + `.op-chart-head` tĩnh + nút chữ `"Đóng"` + `0` nút CTA xanh `#107c41` (`primaryCtaCount: 0`) + control thô. Comments dùng sai nhãn **`"Xóa trang tính"`** ([`panel-comments-1440.png`](./evidence/excel-qa-ui/panel-comments-1440.png)); Format hiển thị cỡ chữ **`8`** khi `A1` là **`11`** ([`panel-format-1440.png`](./evidence/excel-qa-ui/panel-format-1440.png)); Chart thiếu active state & hardcode màu sáng trong Dark Mode ([`panel-chart-dark-1440.png`](./evidence/excel-qa-ui/panel-chart-dark-1440.png)). | [`BUG-273`](../07_items/BUG-273_excel_side_panels_inconsistent_with_fluent_ribbon_and_ui_defects.md) |
| **Data & Format Kitchen-Sink Panels** | `panel-data-1440.png`, `panel-format-1440.png` | `excelDataOpen()` nhồi **14 nhóm công cụ** (`34` `.op-text-btn`, kèm ô nhập index cột `0..20`) cho 4 nút Ribbon khác nhau; `excelFormatOpen()` (`31` `.op-text-btn`) lặp lại Ribbon bằng nút chữ thô (`B`, `I`, `U`, `U2`, `S`, `A−`, `A+`). | [`BUG-274`](../07_items/BUG-274_excel_data_and_format_panels_kitchen_sink_layout_and_contextual_mismatch.md) |
| **Popovers, Formula Hint, Single-Line & Page View** | `1440×900` | `excelInsertFn` tràn ngang `340 > 318px` cắt chữ `"Ngày giờ"` ([`popover-insert-fn-1440.png`](./evidence/excel-qa-ui/popover-insert-fn-1440.png)); `excelAllSheets` lơ lửng tại `top: 560` cách sheet bar `187px` ([`popover-all-sheets-1440.png`](./evidence/excel-qa-ui/popover-all-sheets-1440.png)); `.op-formula-ac`/`.op-formula-hint` lệch `-16px` ([`formula-expanded-ac-1440.png`](./evidence/excel-qa-ui/formula-expanded-ac-1440.png)); Single-Line cắt nhãn ở **7/8 tab** ([`tab-help-single-1440.png`](./evidence/excel-qa-ui/tab-help-single-1440.png)); `Page Layout` & `Page Break Preview` hiển thị giống hệt nhau ([`view-page-layout-1440.png`](./evidence/excel-qa-ui/view-page-layout-1440.png)). | [`BUG-275`](../07_items/BUG-275_excel_popovers_formula_hint_single_line_labels_and_page_view_defects.md) |

---

## 2. Ma trận đối chiếu đồng nhất thiết kế: Fluent Ribbon / Word Drawer vs. 9 Excel Side Panels

| Tiêu chí thiết kế | Fluent 2 Ribbon & Word Drawer (chuẩn hiện có) | 9 Panel phải Excel (`chart`, `pivot`, `table`, `excelFormat`, `excelData`, `cf`, `dv`, `excelComments`, `excelStats`) | Mức đạt |
| :--- | :--- | :--- | :---: |
| **Class vỏ container** | `.op-info-drawer` / `.op-erp-drawer` / `.op-comments-panel` | `.op-pivot-panel` / `.op-chart-panel` (đặt chung trong `.op-excel-panes`) | Không đồng nhất |
| **Header &Sticky** | `.op-info-head` (`position: sticky`, đường viền chuẩn, title căn lề) | `.op-chart-head` (`position: static` ở 9/9 panel — trôi mất khi cuộn) | Không đồng nhất |
| **Nút đóng** | Nút icon `op-icon-btn` với `uiIcon('dismiss')` (`✕`) | Nút chữ `"Đóng"` (`.op-text-btn`) trên cả **9/9 panel** | Không đồng nhất |
| **Nút hành động chính (Primary CTA)** | Nền Excel `#107c41` chữ trắng (`op-share-primary` / `.op-primary`) | **`0 / 9` panel** dùng CTA `#107c41` (toàn bộ `Áp dụng biểu đồ`, `Tạo Pivot`, `Tạo bảng`, `Thêm quy tắc`, `Lưu ghi chú` đều là nút xám phẳng `.op-text-btn`) | Không đồng nhất |
| **Form Controls (`select`, `color`, `toggle`)** | Custom combo / icon button / swatch grid 40px+ theo token Fluent | Native `<select>` hệ điều hành, `<input type="color">` hình chữ nhật thô, native `<input type="checkbox">` | Không đồng nhất |
| **Nhãn hành động & Data binding** | Đồng bộ i18n chính xác & binding chuẩn theo model | Comments gắn nhãn **`"Xóa trang tính"`** cho nút xóa bình luận (`office-webapp.component.html:3409`); Format `<select>` cỡ chữ hiện `8` thay vì `11` | **Lỗi UI/Nhãn** |
| **Dark Mode** | CSS token `--op-word-surface`, `--op-word-text`, `--op-word-muted` | Chart SVG hardcode `stroke="#9ca3af"`, `fill="#6b7280"`, `fill="#374151"` | Chưa đạt Dark Mode |
| **Phân tầng Z-Index & Responsive Docking** | Reserve lề phải `--op-word-panel-w`, scrim `< 1180px`, `inset` khớp viewport | Tablet `top: 79px` + `height: 100%` đè Ribbon/Sheet/Status & bị Formula Bar `z-index: 25` cắt ngang; Shared Drawer bị Formula Bar che mất header | **Lỗi che phủ** |

---

## 3. Kiểm toán chi tiết từng Tab Ribbon (Classic `1440`, `1280`, `1024` & Single-Line `1440`)

| Tab Excel | Classic `1440×900` | Classic `1280×800` | Single-Line `1440×900` | Bằng chứng ảnh |
| :--- | :--- | :--- | :--- | :--- |
| `Trang chủ` | `ribScrollW: 1439 > 1414`, scrollbar `10px` đè đáy **8 nhãn nhóm**, caret `^` đè `excelSort` | Cắt **4 nút** (`AutoSum`..`Tìm & Chọn`), caret đè `Định dạng` & `AutoSum`, `hasOverflowBtn: false` | `ribScrollW: 2120 > 1414`, cắt **11 nút**, caret đè `excelDecInc`/`excelDecDec`, cắt 2 nhãn | [`panel-format-1440.png`](./evidence/excel-qa-ui/panel-format-1440.png) |
| `Chèn` | `1414 = 1414`, 0 tràn, **rất thưa** (chỉ 3 nhóm: Pivot/Bảng, Biểu đồ, Bình luận) | `1254 = 1254`, 0 tràn | Cắt nhãn **`"Bình luận mới"`** (`73 > 62px`) | [`tab-insert-1440.png`](./evidence/excel-qa-ui/tab-insert-1440.png) |
| `Bố cục trang` | `1414 = 1414`, 0 tràn | `1254 = 1254`, 0 tràn | Cắt nhãn **`"Bố cục trang"`** (`67 > 62px`) | [`tab-pagelayout-1440.png`](./evidence/excel-qa-ui/tab-pagelayout-1440.png) |
| `Công thức` | `1414 = 1414`, 0 tràn | `1254 = 1254`, 0 tràn | `0` tràn, `0` cắt nhãn | [`tab-formulas-1440.png`](./evidence/excel-qa-ui/tab-formulas-1440.png) |
| `Dữ liệu` | `1414 = 1414`, 0 tràn | `1254 = 1254`, 0 tràn | Cắt nhãn **`"Kiểm tra dữ liệu"`** (`84 > 62`), **`"Tìm trong sheet"`** (`84 > 62`) | [`tab-data-1440.png`](./evidence/excel-qa-ui/tab-data-1440.png) |
| `Xem lại` | `1414 = 1414`, 0 tràn | `1254 = 1254`, 0 tràn | Cắt nhãn **`"Hiện bình luận"`** (`77 > 62`), **`"Thống kê Workbook"`** (`108 > 62`) | [`tab-review-1440.png`](./evidence/excel-qa-ui/tab-review-1440.png) |
| `Xem` | `1414 = 1414`, 0 tràn | `1254 = 1254`, 0 tràn | Cắt **4/7 nhãn** (`Bình thường`, `Bố cục trang`, `Xem trước ngắt trang`, `Cố định ngăn`) | [`tab-view-1440.png`](./evidence/excel-qa-ui/tab-view-1440.png) |
| `Trợ giúp` | `1414 = 1414`, 0 tràn | `1254 = 1254`, 0 tràn | Cắt nhãn **`"Thông tin tệp"`** (`72 > 62`), **`"Thống kê Workbook"`** (`108 > 62`) | [`tab-help-single-1440.png`](./evidence/excel-qa-ui/tab-help-single-1440.png) |

---

## 4. Popovers, Formula Bar & Chế độ xem

1. **13/15 Popovers không tràn viewport** (`excelFontPicker`, `excelFontSizePicker`, `excelBorders`, `excelFillColor`, `excelFontColor`, `excelNumberFormat`, `excelCellStyles`, `excelInsertMenu`, `excelDeleteMenu`, `excelClear`, `excelAutoSum`, `excelSortMenu`, `excelFreeze` đều `outOfViewport: false`, `hasInternalXOverflow: false`).
2. **`excelInsertFn` (`popover-insert-fn-1440.png`)**: `scrollWidth: 340 > clientWidth: 318` — thanh cuộn ngang xuất hiện ở đáy popover và cắt mép phải pill danh mục `"Ngày giờ"`.
3. **`excelAllSheets` (`popover-all-sheets-1440.png`)**: mở ở `top: 560, bottom: 659` trong khi nút `≡` thuộc `.op-sheet-bar` nằm ở `y = 846px` (khoảng hở `187px`).
4. **Formula Bar (`formula-expanded-ac-1440.png`)**: `.op-formula-ac` và `.op-formula-hint` có `left: 184px` cố định, lệch `-16px` sang trái so với mép nhập công thức (`inputLeft: 200`).
5. **View Modes**: [`view-page-layout-1440.png`](./evidence/excel-qa-ui/view-page-layout-1440.png) và [`view-page-break-1440.png`](./evidence/excel-qa-ui/view-page-break-1440.png) đều chỉ vẽ lưới liên tục kèm vạch đứt nét xanh giống hệt nhau.
