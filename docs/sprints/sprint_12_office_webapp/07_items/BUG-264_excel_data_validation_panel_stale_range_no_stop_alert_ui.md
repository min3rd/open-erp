# BUG-264: Data Validation không tự đồng bộ phạm vi theo vùng chọn, không chọn được kiểu cảnh báo Stop/Warning/Info và cho phép ghi đè giá trị sai trên sheet mới

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-264` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug (Chức năng / Kiểm tra hợp lệ dữ liệu) |
| **Mức độ** | `High` |
| **Trạng thái** | `Resolved` (QA xác minh `2026-12-03` — [TR-S12-011](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md)) |
| **Phụ thuộc** | `BUG-261`, `TASK-541`, `TASK-475` (`475-F34`, `475-F35`) |
| **Owner** | Frontend Developer Agent |
| **Người báo cáo** | QA Agent (`2026-12-01`, [TR-S12-009](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md)) |
| **Bằng chứng** | `08_testing/evidence/excel-full-qa-report.json` (`data_validation_create_and_dropdown_pick`, `data_validation_rejects_invalid_whole_number`) |

## 1. Mô tả lỗi & Tác động

1. **Không tự lấy vùng đang chọn (`toggleDv()`)**: `dvRange` giữ giá trị mặc định cũ (`'A2:A10'` hoặc vùng lần trước) khi mở panel `Kiểm tra dữ liệu`. Nếu người dùng bôi đen vùng `D1:D3` rồi mở `Dữ liệu ▸ Kiểm tra dữ liệu` và bấm Áp dụng mà không gõ lại ô Phạm vi, quy tắc lại bị áp vào `'A2:A10'`, khiến ô `D1` không hiện dropdown `.op-xl-dv-btn`.
2. **Không có phản hồi rõ ràng & không đồng bộ giao diện đủ chuẩn**: Trên panel DV hiện tại (`office-webapp.component.html:3370–3393`), không có ô chọn `Operator` (`between`, `notBetween`, `equal`, `greaterThan`, `lessThan`...), không cho chọn loại rule `date`, `time`, `custom`, không có `Error Alert Style` (`Stop` / `Warning` / `Information`), không có `Input Message`, và thiếu danh sách các quy tắc đang có / nút `Clear All`.
3. **Thông báo lỗi không theo style `Stop/Warning/Information`**: Trong `commitFormula` (`office-webapp.component.ts:13218`), nếu giá trị hợp lệ không đạt thì chỉ set `cellError` (ẩn/yếu), còn nếu `matchedRule` không khớp do bug `dvRange` hoặc sheet mới thiếu `xmlRoot` (`BUG-261`), giá trị sai `'999'` vẫn ghi thẳng vào ô `E1` mà người dùng tưởng đã áp rule!

## 2. Các bước tái hiện (thao tác thật)

1. Chọn vùng `D1:D3` (trên sheet mới hoặc sau khi đã cấu hình một rule trước đó ở vùng khác).
2. Vào `Dữ liệu ▸ Kiểm tra dữ liệu` (`toggleDv()`): quan sát ô `Phạm vi` vẫn giữ giá trị cũ chứ không tự cập nhật thành `D1:D3`.
3. Đổi `Loại` sang `Danh sách`, nhập `Đạt,Không đạt,Chờ`, bấm `Áp dụng`, đóng panel và chọn `D1`: không thấy nút dropdown `.op-xl-dv-btn`.
4. Chọn `E1:E2`, đặt lại `whole` (1..10), bấm Áp dụng rồi nhập `999` vào `E1`: `E1` vẫn nhận `'999'`.

## 3. Kết quả mong đợi

- `toggleDv()` luôn tự đồng bộ `dvRange.set(this.excelRange())` khi mở panel (và nếu vùng chọn đã có validation rule thì tự nạp lại rule đó để người dùng sửa dễ dàng).
- Cho phép chọn đủ kiểu `Error Alert` (`Stop`: chặn cứng + dialog/alert rõ ràng; `Warning`: hỏi xác nhận Yes/No; `Information`: hiện thông báo nhưng cho lưu) + `Clear All`.

## 4. Nguyên nhân gốc

- `plugins/office-webapp/web/src/app/office-webapp.component.ts:13469–13476` (`toggleDv`): không cập nhật `this.dvRange.set(this.excelRange())`, và khi mở lại không đồng bộ `dvType`/`dvOperator`/`dvFormula1`/`dvFormula2`.
- Kết hợp `BUG-261` (sheet mới thêm `+` không có `xmlRoot` làm `addValidationRule` trả `false`).
- `plugins/office-webapp/web/src/app/office-webapp.component.html:3370–3393`: thiếu selector `dvOperator`, `errorStyle`, `date/time/custom`, `inputMessage`, danh sách rule & nút `Clear All`.

## 5. Acceptance Criteria

- [x] Bôi đen bất kỳ vùng nào (ví dụ `D1:D3`) và mở `Kiểm tra dữ liệu`: ô `Phạm vi` tự động hiển thị `D1:D3`; bấm Áp dụng hiển thị ngay nút `.op-xl-dv-btn` tại `D1`.
- [x] Khi nhập giá trị sai vào ô có rule `Stop`: chặn lưu, hoàn lại giá trị cũ và hiển thị thông báo lỗi rõ ràng kèm tiêu đề/nội dung.
- [x] Có đủ test cho `Warning`/`Information`, xóa rule (`Clear All`), và hoạt động ổn định trên cả sheet có sẵn lẫn sheet mới `+`.

## Xác minh hoàn tất (2026-12-03)

- **QA sign-off**: [TR-S12-011](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md).
- **Build**: `npm run office:ui:build` PASS (chỉ còn cảnh báo bundle budget).
- **Smoke**: `npm run office:test` — 639 passed, 0 failed.
- **UI/Layout**: `qa-excel-ui-layout-audit.mjs` — 0 console/page error, 0 occlusion; `qa-excel-visual-regression.mjs` — 12/12 ảnh drift 0.00%.
- **E2E**: `qa-excel-full-ui-audit.mjs` (các phase `authoring`, `ribbon_sweep`, `shell_and_modes`, `persist`, `visual_mobile_dark`) — authoring 19/19 PASS, classic sweep 83 control, single sweep 68 control, 0 finding.
- **i18n**: `qa-i18n-keys.mjs` exit 0; `i18n:check:strict` PASS.
