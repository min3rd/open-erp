# BUG-272: Lỗi phân tầng `z-index` và định vị Panel/Ribbon Overlay làm che khuất tiêu đề Drawer, Formula Bar, Ribbon, Sheet Bar & Status Bar

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-272` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug (UI / Z-Index Layering / Responsive Layout Occlusion) |
| **Mức độ** | `High` |
| **Trạng thái** | `Resolved` (QA xác minh `2026-12-03` — [TR-S12-011](../08_testing/11_TR-S12-011_excel_defect_fix_signoff.md)) |
| **Phụ thuộc** | [`TASK-547`](./TASK-547_excel_ui_panel_design_system_unification_and_responsive_layout.md), [`BUG-262`](./BUG-262_excel_ribbon_horizontal_scrollbar_overlap_and_1280_single_clipping.md) |
| **Owner** | Frontend Developer Agent |
| **Người báo cáo** | QA Agent (`2026-12-02`, [TR-S12-010](../08_testing/10_TR-S12-010_excel_ui_layout_and_panel_consistency_audit.md)) |
| **Bằng chứng** | [`panel-info-drawer-1440.png`](../08_testing/evidence/excel-qa-ui/panel-info-drawer-1440.png), [`panel-settings-drawer-1440.png`](../08_testing/evidence/excel-qa-ui/panel-settings-drawer-1440.png), [`panel-format-tablet-1024.png`](../08_testing/evidence/excel-qa-ui/panel-format-tablet-1024.png), [`panel-dv-mobile-390.png`](../08_testing/evidence/excel-qa-ui/panel-dv-mobile-390.png), [`ribbon-overlay-1440.png`](../08_testing/evidence/excel-qa-ui/ribbon-overlay-1440.png), [`excel-ui-audit.json`](../08_testing/evidence/excel-ui-audit.json) |

## 1. Mô tả lỗi & Tác động

Nhiều thành phần giao diện Excel đang đè chéo lên nhau do xung đột `z-index`, chiều cao cố định và `top` cứng:

1. **Formula Bar đè lên Drawer `Thông tin` & `Cài đặt` ở Desktop (`1440×900`)**:
   - Mở `Trợ giúp ▸ Thông tin tệp` (`.op-info-drawer`): Formula Bar che đè lên đỉnh drawer nên **mất hoàn toàn tiêu đề `"Thông tin"` và nút đóng `✕`** ([`panel-info-drawer-1440.png`](../08_testing/evidence/excel-qa-ui/panel-info-drawer-1440.png)). Người dùng không có nút đóng trên panel.
   - Mở nút bánh răng `Cài đặt` góc phải trên (`.op-comments-panel.op-settings-panel`): **Formula Bar cắt ngang qua nửa trên tiêu đề `"Cài đặt"`**, chỉ còn lộ phần chân chữ và nút `✕` lệch góc ([`panel-settings-drawer-1440.png`](../08_testing/evidence/excel-qa-ui/panel-settings-drawer-1440.png)).
   - Đồng thời cả hai drawer đều che phủ lên `308×32px` của Formula Bar và `308×32px` của Sheet Bar.
2. **Tablet (`1024×768`) mở Panel bị chồng chéo nghiêm trọng toàn bộ chrome (`panelTablet1024`)**:
   - Mở `Định dạng ô` tại `1024×768`: Panel (`left: 704, top: 79, right: 1024, bottom: 847, height: 768`) **đè che Ribbon (`308×98px`), Sheet Bar (`308×32px`) và Status Bar (`320×26px`)**, đồng thời **tràn quá đáy màn hình (`bottom: 847 > vh 768`)** ([`panel-format-tablet-1024.png`](../08_testing/evidence/excel-qa-ui/panel-format-tablet-1024.png)).
   - Nghiêm trọng hơn, Formula Bar (`z-index: 25`) lại **nằm đè xuyên ngang qua giữa lòng panel**, che mất toàn bộ hàng Font / Size / `B` / `I` / `U` / `U2` của panel.
   - Trên cùng màn hình `1024×768`, tab `Trang chủ` bị cắt mất **9 nút** bên phải (`excelTableFmt` → `excelFind`, `ribScrollW: 1439 > ribClientW: 998`, `hasOverflowBtn: false`), không thể click nếu không tự cuộn ngang ribbon.
3. **Mobile (`390×844`) Panel tràn đáy viewport (`panelMobile390`)**:
   - Panel `Kiểm tra dữ liệu` có `top: 48, bottom: 892, height: 844` trên viewport cao `844px`, tràn xuống quá mép dưới `48px` ([`panel-dv-mobile-390.png`](../08_testing/evidence/excel-qa-ui/panel-dv-mobile-390.png)).
4. **Ribbon chế độ `Chỉ hiển thị tab` (`ribbonOverlay1440`) che Formula Bar & lưới đầu trang**:
   - Khi chuyển hiển thị ribbon sang `Chỉ hiển thị tab` rồi bấm `Trang chủ`, `.op-ribbon-overlay` (`top: 79, bottom: 179, height: 98`) **đè kín Formula Bar (`100px` chồng lấp)** và **che mất thanh tiêu đề cột + Rows 1–2** của bảng tính ([`ribbon-overlay-1440.png`](../08_testing/evidence/excel-qa-ui/ribbon-overlay-1440.png)).

## 2. Các bước tái hiện

1. Mở `sample.xlsx` ở `1440×900`, bấm `Trợ giúp ▸ Thông tin tệp` hoặc icon `Cài đặt` ở góc phải trên -> quan sát đỉnh drawer bị thanh Formula Bar đè mất tiêu đề.
2. Đổi chế độ ribbon -> `Chỉ hiển thị tab` -> bấm tab `Trang chủ` -> quan sát thanh Formula Bar và Rows 1–2 bị ribbon phủ kín.
3. Thu nhỏ viewport xuống `1024×768`, cuộn ribbon bấm `Định dạng` -> quan sát panel đè Ribbon/Sheet Bar/Status Bar và bị Formula Bar chém ngang giữa.
4. Thu nhỏ viewport xuống `390×844`, mở `Dữ liệu ▸ Kiểm tra dữ liệu` -> kiểm tra `getBoundingClientRect().bottom === 892 > 844`.

## 3. Kết quả mong đợi

- Formula Bar không bao giờ đè lên header của Drawer (`z-index` Drawer/Overlay > Formula Bar).
- Ở Tablet `< 1180px`, panel phải nằm gọn trong vùng nội dung workspace (từ dưới Formula Bar tới trên Status Bar/Sheet Bar, `height: auto`, có scrim nền khi trôi hoặc dock hợp lý, **không** đè Ribbon hay Status Bar).
- Ở Mobile `<= 640px`, panel chiếm đúng `top: 48px; bottom: 0` (hoặc trên status bar) với `height: auto`, `bottom <= window.innerHeight`.
- Ribbon Tabs-Only Overlay có cơ chế ẩn/bấm ngoài để đóng rõ ràng và không che mất dữ liệu ô đang thao tác hoặc dùng layout đẩy xuống sạch sẽ.

## 4. Nguyên nhân gốc

- **Xung đột `z-index`**: `plugins/office-webapp/web/src/styles.css:3886` đặt `.op-shell-excel .op-formula-bar-wrap { z-index: 25; }`, cao hơn `.op-info-drawer, .op-erp-drawer, .op-comments-panel` (`z-index: var(--op-z-panel, 20)` tại `styles.css:4034`) và cao hơn panel Tablet ở `max-width: 1179px` (`z-index: 20` tại `styles.css:4072`). Ngoài ra `.op-shell-word .op-comments-panel.op-settings-panel .op-info-head` (`styles.css:575`) chỉ scope cho Word nên không áp cho Excel.
- **Xung đột `height: 100%` với `top` + `bottom`**: `styles.css:3966` gán `.op-excel-panes > .op-chart-panel, .op-pivot-panel, .op-excel-pane { height: 100%; }`. Khi xuống `@media (max-width: 1179px)` (`styles.css:4072`, `position: fixed; top: 79px; bottom: 26px`) và `@media (max-width: 640px)` (`styles.css:4188`, `inset: 48px 0 44px 0`), `height: 100%` vẫn tính theo `100vh` (`768px` / `844px`) và thắng `bottom`, đẩy đáy panel vượt quá mép dưới màn hình (`847px > 768px`, `892px > 844px`), đồng thời `top: 79px` trên Tablet cứng theo chiều cao Word thay vì tính dưới Classic Ribbon (`~181px`) + Formula Bar.
- **Ribbon Overlay**: `styles.css:3812-3814` đặt `.op-shell-excel .op-ribbon-excel.op-ribbon-overlay { position: absolute; top: 79px; z-index: 65; }` nhưng không hạ `top` hoặc bù vùng đệm cho `.op-formula-bar-wrap`.

## 5. Acceptance Criteria

- [x] Shared drawers (`Thông tin`, `Cài đặt`, `ERP`, `Chia sẻ`) trên Excel hiển thị đủ tiêu đề `.op-info-head` + nút đóng `✕` (`z-index` cao hơn Formula Bar, `top` nằm dưới Ribbon/dọc `.op-workspace` sạch sẽ không bị cắt chữ).
- [x] Tablet `1024×768`: mở bất kỳ panel Excel nào có `overlapsChrome.ribbon === null`, `overlapsChrome.statusbar === null`, `overlapsChrome.formulaBar === null`, `rect.bottom <= 768`, và Formula Bar không đè lên panel.
- [x] Mobile `390×844`: panel có `height: auto`, `rect.bottom <= 844` (`0px` tràn đáy).
- [x] Ribbon Tabs-Only Overlay và Tablet `1024×768` Ribbon có nút overflow `...`, không cắt 9 nút ở `1024px`.

## Xác minh hoàn tất (2026-12-03)

- **QA sign-off**: [TR-S12-011](../08_testing/11_TR-S12-011_excel_defect_fix_signoff.md).
- **Build**: `npm run office:ui:build` PASS (chỉ còn cảnh báo bundle budget).
- **Smoke**: `npm run office:test` — 639 passed, 0 failed.
- **UI/Layout**: `qa-excel-ui-layout-audit.mjs` — 0 console/page error, 0 occlusion; `qa-excel-visual-regression.mjs` — 12/12 ảnh drift 0.00%.
- **E2E**: `qa-excel-full-ui-audit.mjs` (các phase `authoring`, `ribbon_sweep`, `shell_and_modes`, `persist`, `visual_mobile_dark`) — authoring 19/19 PASS, classic sweep 83 control, single sweep 68 control, 0 finding.
- **i18n**: `qa-i18n-keys.mjs` exit 0; `i18n:check:strict` PASS.
- **Regression**: `excel-ui-audit.json` ghi 0 `groupLabelsOccluded`, 0 `caretOcclusions`, 0 `clippedControls`; ảnh baseline `visual-excel/baseline` khớp 0.00%.
