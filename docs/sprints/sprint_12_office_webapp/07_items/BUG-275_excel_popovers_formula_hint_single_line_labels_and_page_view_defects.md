# BUG-275: Tràn ngang Popover `Chèn hàm`, Popover `Tất cả trang tính` mở cách xa Sheet Bar, lệch gợi ý công thức, cắt nhãn Single-Line trên 7/8 tab & chế độ Page Layout giống Page Break Preview

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-275` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug (UI / Popover Positioning / Typography Clipping / View Mode) |
| **Mức độ** | `Medium` |
| **Trạng thái** | `Resolved` (QA xác minh `2026-12-03` — [TR-S12-011](../08_testing/11_TR-S12-011_excel_defect_fix_signoff.md)) |
| **Phụ thuộc** | [`TASK-547`](./TASK-547_excel_ui_panel_design_system_unification_and_responsive_layout.md), [`TASK-543`](./TASK-543_excel_page_layout_print_setup_and_legacy_xls_reader.md) |
| **Owner** | Frontend Developer Agent |
| **Người báo cáo** | QA Agent (`2026-12-02`, [TR-S12-010](../08_testing/10_TR-S12-010_excel_ui_layout_and_panel_consistency_audit.md)) |
| **Bằng chứng** | [`popover-insert-fn-1440.png`](../08_testing/evidence/excel-qa-ui/popover-insert-fn-1440.png), [`popover-all-sheets-1440.png`](../08_testing/evidence/excel-qa-ui/popover-all-sheets-1440.png), [`formula-expanded-ac-1440.png`](../08_testing/evidence/excel-qa-ui/formula-expanded-ac-1440.png), [`tab-help-single-1440.png`](../08_testing/evidence/excel-qa-ui/tab-help-single-1440.png), [`view-page-layout-1440.png`](../08_testing/evidence/excel-qa-ui/view-page-layout-1440.png), [`view-page-break-1440.png`](../08_testing/evidence/excel-qa-ui/view-page-break-1440.png), [`excel-ui-audit.json`](../08_testing/evidence/excel-ui-audit.json) |

## 1. Mô tả lỗi & Tác động

1. **Popover `Chèn hàm` (`excelInsertFn`) bị tràn ngang nội bộ (`340 > 318px`)**:
   - Đáy popover xuất hiện thanh cuộn ngang và mép phải pill danh mục **`"Ngày giờ"` bị cắt cạnh** ([`popover-insert-fn-1440.png`](../08_testing/evidence/excel-qa-ui/popover-insert-fn-1440.png), `scrollWidth: 340 > clientWidth: 318`).
2. **Popover `Tất cả trang tính` (`excelAllSheets`) mở cách xa nút gọi `187px`**:
   - Bấm icon danh sách trang tính (`≡`) ở mép đáy Sheet Bar (`y = 846px`), nhưng popover lại trôi lơ lửng tận vùng Row 16–20 (`top: 560, bottom: 659`) với khoảng trống `187px` giữa popover và nút gọi ([`popover-all-sheets-1440.png`](../08_testing/evidence/excel-qa-ui/popover-all-sheets-1440.png)).
3. **Hộp Autocomplete & Gợi ý tham số Formula Bar bị lệch `-16px` sang trái**:
   - Khi gõ `=SUM(` ở Formula Bar, `.op-formula-ac` và `.op-formula-hint` xuất hiện tại `left: 184px` trong khi ô nhập công thức bắt đầu ở `inputLeft: 200px` (`offset = -16px`), bị lệch qua ranh giới nút `fx` thay vì thẳng mép text công thức ([`formula-expanded-ac-1440.png`](../08_testing/evidence/excel-qa-ui/formula-expanded-ac-1440.png)).
4. **Ribbon Single-Line (`1440×900`) cắt chữ nhãn trên 7/8 tab**:
   - Ngoại trừ tab `Công thức`, toàn bộ 7 tab còn lại đều có nhãn nút bị cắt xén (`scrollW > clientW`, `white-space: nowrap; max-width: 62px`) mà không nới rộng hoặc rút gọn hợp lý: `Trang chủ` (`Định dạng có điều kiện` `123>62`, `Định dạng bảng` `86>62`), `Chèn` (`Bình luận mới` `73>62`), `Bố cục trang` (`Bố cục trang` `67>62`), `Dữ liệu` (`Kiểm tra dữ liệu` `84>62`, `Tìm trong sheet` `84>62`), `Xem lại` (`Hiện bình luận` `77>62`, `Thống kê Workbook` `108>62`), `Xem` (4/7 nút), `Trợ giúp` (`Thông tin tệp` `72>62`, `Thống kê Workbook` `108>62` — [`tab-help-single-1440.png`](../08_testing/evidence/excel-qa-ui/tab-help-single-1440.png)).
5. **Chế độ `Bố cục trang` (`Page Layout`) hiển thị y hệt `Xem trước ngắt trang` (`Page Break Preview`)**:
   - Khi chọn `Xem ▸ Bố cục trang` ([`view-page-layout-1440.png`](../08_testing/evidence/excel-qa-ui/view-page-layout-1440.png)) vs `Xem ▸ Xem trước ngắt trang` ([`view-page-break-1440.png`](../08_testing/evidence/excel-qa-ui/view-page-break-1440.png)), lưới chỉ vẽ vạch đứt nét dọc giống nhau; chưa có thẻ trang in + lề + header/footer của Page Layout hay khung viền/watermark `Trang 1` của Page Break Preview.

## 2. Các bước tái hiện

1. Tab `Công thức ▸ Chèn hàm` -> kiểm tra đáy popover `Chèn hàm` và mép chữ `Ngày giờ`.
2. Thanh Sheet Bar đáy màn hình -> bấm nút `≡` (`Tất cả trang tính`) -> quan sát vị trí `top: 560` trôi lên giữa trang lưới.
3. Gõ `=SUM(` vào Formula Bar -> quan sát cạnh trái tooltip `SUM(number1, ...)` (`left: 184` vs input `200`).
4. Đổi Ribbon sang `Ruy-băng một dòng`, duyệt qua 8 tab kiểm tra độ rộng chữ nhãn.
5. Tab `Xem` -> bấm lần lượt `Bố cục trang` và `Xem trước ngắt trang` để đối chiếu.

## 3. Nguyên nhân gốc

- `excelInsertFn`: `openPopover('excelInsertFn', $event, false, 340)` yêu cầu `340px` nhưng `.op-popover { max-width: 320px }` (`styles.css:3109`, vùng trong còn `318px`) xung đột với `.op-fn-picker { width: 324px }` (`styles.css:3923`).
- `excelAllSheets`: `positionPopover()` (`office-webapp.component.ts:14536-14540`) chỉ mở hướng lên trên (`rect.top - 220`) cho `kind === 'zoom' || kind === 'goToPage'`, còn `excelAllSheets` rơi vào nhánh dùng `maxBottom = 340` (`900 - 340 = 560`) dù popover thực cao `99px`.
- Formula Hint: `styles.css:3900, 3918` fix cứng `left: 184px` cho `.op-formula-ac` và `.op-formula-hint` thay vì neo theo container ô nhập công thức.
- Single-Line labels: `.op-shell-excel .op-ribbon-excel .op-rb-label` kế thừa `max-width: 62px` của Classic khi sang chế độ Single-Line (nhãn nằm ngang cạnh icon cần không bị giới hạn 62px hoặc ẩn ở nút phụ như Word).

## 4. Acceptance Criteria

- [x] `excelInsertFn` có `scrollWidth <= clientWidth` (`0` thanh cuộn ngang, pill `Ngày giờ` hiển thị trọn vẹn).
- [x] `excelAllSheets` neo sát ngay phía trên nút `≡` trên `.op-sheet-bar` (khoảng cách <= `8px`).
- [x] `.op-formula-ac` và `.op-formula-hint` thẳng hàng mép trái vùng nhập công thức (`|acOffsetFromInput| <= 4px`).
- [x] Single-Line Ribbon `1440px` không cắt ngang chữ ở cả 8 tab (`truncatedLabels.length === 0`, hợp lý kết hợp nút overflow `...`).
- [x] `Page Layout` và `Page Break Preview` phân biệt rõ về bố cục trang/lề/header-footer vs vùng ngắt trang.

## Xác minh hoàn tất (2026-12-03)

- **QA sign-off**: [TR-S12-011](../08_testing/11_TR-S12-011_excel_defect_fix_signoff.md).
- **Build**: `npm run office:ui:build` PASS (chỉ còn cảnh báo bundle budget).
- **Smoke**: `npm run office:test` — 639 passed, 0 failed.
- **UI/Layout**: `qa-excel-ui-layout-audit.mjs` — 0 console/page error, 0 occlusion; `qa-excel-visual-regression.mjs` — 12/12 ảnh drift 0.00%.
- **E2E**: `qa-excel-full-ui-audit.mjs` (các phase `authoring`, `ribbon_sweep`, `shell_and_modes`, `persist`, `visual_mobile_dark`) — authoring 19/19 PASS, classic sweep 83 control, single sweep 68 control, 0 finding.
- **i18n**: `qa-i18n-keys.mjs` exit 0; `i18n:check:strict` PASS.
- **Regression**: `excel-ui-audit.json` ghi 0 `groupLabelsOccluded`, 0 `caretOcclusions`, 0 `clippedControls`; ảnh baseline `visual-excel/baseline` khớp 0.00%.
