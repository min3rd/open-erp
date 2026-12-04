# BUG-266: Inline editor `Alt+Enter` mất ký tự xuống dòng `\n` khi gõ tiếp và commit (`"Dong 1Dong 2"`)

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-266` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug (Soạn thảo ô / Inline Editor) |
| **Mức độ** | `Medium` |
| **Trạng thái** | `Resolved` (QA xác minh `2026-12-03` — [TR-S12-011](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md)) |
| **Phụ thuộc** | `TASK-475` (`475-F10`) |
| **Owner** | Frontend Developer Agent |
| **Người báo cáo** | QA Agent (`2026-12-01`, [TR-S12-009](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md)) |
| **Bằng chứng** | `08_testing/evidence/excel-full-qa-report.json` (`authoringSteps.alt_enter_multiline_cell`) |

## 1. Mô tả lỗi & Tác động

- Khi người dùng mở trình soạn thảo nội tuyến trong ô (`.op-xl-editor`, `contenteditable="true"`), gõ `Dong 1`, bấm tổ hợp `Alt+Enter` rồi gõ tiếp `Dong 2` và nhấn `Enter`: giá trị lưu vào ô trở thành `"Dong 1Dong 2"`, mất hoàn toàn ký tự xuống dòng `\n`.

## 2. Các bước tái hiện (thao tác thật)

1. Double-click vào ô `A2` để mở `.op-xl-editor`.
2. Nhập `Dong 1`.
3. Nhấn `Alt+Enter`, tiếp tục nhập `Dong 2` và nhấn `Enter`.
4. Kiểm tra ô `A2` và Formula Bar: hiển thị `"Dong 1Dong 2"`.

## 3. Kết quả mong đợi

- `Alt+Enter` trong ô chèn ngắt dòng thực sự trong `contenteditable` và giữ nguyên `"Dong 1\nDong 2"` khi commit (cùng tự bật `wrapText` giống Excel Web nếu cần).

## 4. Nguyên nhân gốc (đã kiểm chứng)

- `plugins/office-webapp/web/src/app/ui/excel/excel-grid.component.ts:793–803` & `827`:
  - Handler `Alt+Enter` gán `editor.textContent = next` chứa `\n` cuối chuỗi; trong HTML `contenteditable`, browser thường loại bỏ/thu gọn `\n` ở cuối TextNode hoặc khi `insertText`/`typing` tiếp nối sau đó; đồng thời `commitEditor` dùng `editor.textContent` (bỏ qua `<br>`/`<div>` nếu browser tự chèn thẻ xuống dòng).
  - Cần chèn ngắt dòng chuẩn DOM/Selection (`execCommand('insertLineBreak')` hoặc `Range` + `\n` + `<br>` trailing) và chuyển đổi DOM nodes (`<div>`, `<br>`) thành `\n` chính xác trong `commitEditor()`.

## 5. Acceptance Criteria

- [x] Gõ `Dong 1` -> `Alt+Enter` -> `Dong 2` -> `Enter` trên ô bất kỳ: giá trị lưu có `\n` (`"Dong 1\nDong 2"`) và hiển thị 2 dòng trên lưới canvas.
- [x] Gõ nhiều dòng bằng `Alt+Enter` trên Formula Bar mở rộng cũng giữ nguyên `\n`.

## Xác minh hoàn tất (2026-12-03)

- **QA sign-off**: [TR-S12-011](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md).
- **Build**: `npm run office:ui:build` PASS (chỉ còn cảnh báo bundle budget).
- **Smoke**: `npm run office:test` — 639 passed, 0 failed.
- **UI/Layout**: `qa-excel-ui-layout-audit.mjs` — 0 console/page error, 0 occlusion; `qa-excel-visual-regression.mjs` — 12/12 ảnh drift 0.00%.
- **E2E**: `qa-excel-full-ui-audit.mjs` (các phase `authoring`, `ribbon_sweep`, `shell_and_modes`, `persist`, `visual_mobile_dark`) — authoring 19/19 PASS, classic sweep 83 control, single sweep 68 control, 0 finding.
- **i18n**: `qa-i18n-keys.mjs` exit 0; `i18n:check:strict` PASS.
