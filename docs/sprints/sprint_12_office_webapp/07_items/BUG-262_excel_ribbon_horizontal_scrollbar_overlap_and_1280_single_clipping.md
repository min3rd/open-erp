# BUG-262: Ribbon Excel xuất hiện thanh cuộn ngang đè nhãn nhóm ở `1440px`, cắt 4 nút ở `1280px` và tràn 11 nút ở Single-Line `1440px`

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-262` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug (Giao diện / Responsive Layout) |
| **Mức độ** | `High` |
| **Trạng thái** | `Resolved` (QA xác minh `2026-12-03` — [TR-S12-011](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md)) |
| **Phụ thuộc** | `TASK-539`, `TASK-473` |
| **Owner** | Frontend Developer Agent |
| **Người báo cáo** | QA Agent (`2026-12-01`, [TR-S12-009](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md)) |
| **Bằng chứng** | [`excel-qa-desktop-1440.png`](../08_testing/evidence/excel-qa/excel-qa-desktop-1440.png), [`excel-qa-1280-home.png`](../08_testing/evidence/excel-qa/excel-qa-1280-home.png), [`excel-qa-single-line-home.png`](../08_testing/evidence/excel-qa/excel-qa-single-line-home.png), `excel-full-qa-report.json` |

## 1. Mô tả lỗi & Tác động

1. **Ở `1440×900` Classic (Light & Dark)**: Tab `Trang chủ` Excel bị tràn chiều ngang nhẹ làm xuất hiện thanh cuộn ngang màu xám đậm chạy dọc đáy ribbon, **cắt mất nửa dưới nhãn các nhóm** (`Phông chữ`, `Căn chỉnh`, `Định dạng số`, `Kiểu`, `Ô`). Nút chevron thu gọn ribbon `^` bên phải nằm đè lên nhãn cụm `Sắp xếp & Lọc`.
2. **Ở `1280×800` Classic**: `ribScrollW = 1439 > ribClientW = 1254`, `hasOverflowBtn = false`. Toàn bộ 4 nút cuối nhóm `Chỉnh sửa` (**AutoSum**, **Xóa**, **Sắp xếp & Lọc**, **Tìm trong sheet**) bị cắt khỏi vùng nhìn (`right: 1310..1411 > 1268`), không có nút `...` để truy cập.
3. **Ở `1440×900` Single-Line (`ribbon=single`)**: Tab `Trang chủ` vẫn render toàn bộ **44 nút** thành một hàng ngang quá rộng không có nhóm gom/overflow → trong kiểm thử sweep thật, **11/44 nút thất bại hit-test**: nút `Tăng số thập phân` (`idx 32`) bị chevron `^` che trực tiếp (`hit=false`), và 10 nút cuối (`idx 34..43`) nằm hoàn toàn ngoài viewport `> 1440px`.

## 2. Các bước tái hiện (thao tác thật)

1. Mở `sample.xlsx` trên viewport `1440×900`, xem tab `Trang chủ`: quan sát thanh cuộn ngang đè lên chữ nhãn nhóm dưới cùng và nút `^` đè chữ nhóm cuối.
2. Thu hẹp viewport về `1280×800`: các nút `AutoSum`, `Xóa`, `Sắp xếp & Lọc`, `Tìm trong sheet` biến mất ngoài mép phải, không có nút overflow `...`.
3. Quay về `1440×900`, bấm nút hiển thị ribbon -> chọn `Ruy-băng một dòng`: quan sát góc phải chỗ `.0+` và toàn bộ phần sau `Định dạng số`.

## 3. Kết quả mong đợi

- Ribbon Excel ở `1440px` và `1280px` **không hiện scrollbar ngang** đè chữ nhãn nhóm, chừa `padding-right` cho nút `^` không đè lên nút hay chữ cuối.
- Khi bề rộng không đủ (1280px hoặc Single-Line 1440px), các nhóm thừa hoặc các cụm mở rộng được thu gọn vào **nút overflow `...`** (popover chứa đầy đủ các lệnh bị ẩn giống cơ chế `WORD_RIBBON` trong `TASK-526`).

## 4. Nguyên nhân gốc

- `.op-ribbon-excel` đặt `overflow-x: auto` với chiều cao cố định `98px` (Classic) / `44px` (Single-Line) nhưng thiếu thuật toán gom nhóm Responsive / Overflow (`op-rb-overflow` + popover) và thiếu `padding-right` tách biệt nút thu gọn `^` ở góc phải.
- Chế độ Single-Line của Excel không gom các nút phụ (ví dụ `Tăng/Giảm cỡ chữ`, `Thụt lề`, `Chèn/Xóa/Định dạng`, `Sắp xếp`) thành dropdown/nhóm gọn như Word Single-Line.

## 5. Acceptance Criteria

- [x] Ở `1440×900` Classic: `scrollWidth <= clientWidth`, không có thanh cuộn ngang, nhãn mọi nhóm hiển thị nguyên vẹn, nút `^` không đè control nào.
- [x] Ở `1280×800` Classic & `1440×900` Single-Line: `0` control có `rect.right > ribRect.right`, tồn tại nút overflow `...` mở popover chứa đủ các nhóm/nút bị thu gọn và **0 `HIT_TEST_FAIL` khi sweep toàn bộ 8 tab**.

## Xác minh hoàn tất (2026-12-03)

- **QA sign-off**: [TR-S12-011](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md).
- **Build**: `npm run office:ui:build` PASS (chỉ còn cảnh báo bundle budget).
- **Smoke**: `npm run office:test` — 639 passed, 0 failed.
- **UI/Layout**: `qa-excel-ui-layout-audit.mjs` — 0 console/page error, 0 occlusion; `qa-excel-visual-regression.mjs` — 12/12 ảnh drift 0.00%.
- **E2E**: `qa-excel-full-ui-audit.mjs` (các phase `authoring`, `ribbon_sweep`, `shell_and_modes`, `persist`, `visual_mobile_dark`) — authoring 19/19 PASS, classic sweep 83 control, single sweep 68 control, 0 finding.
- **i18n**: `qa-i18n-keys.mjs` exit 0; `i18n:check:strict` PASS.
- **Ribbon overflow**: Home classic 1440 có `ribScrollW = ribClientW = 1414`, 0 scrollbar; nhóm `Chỉnh sửa` (AutoSum/Sort/Find) hiển thị đầy đủ.
