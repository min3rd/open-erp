# BUG-285: Excel thiếu phím tắt chọn cả cột/hàng và định dạng số theo Office

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-285` |
| **Sprint** | Sprint 12 — `office-webapp` |
| **Loại** | UI / Excel keyboard parity |
| **Mức độ** | `Low` — thiếu phím tắt quen thuộc, không sai dữ liệu |
| **Trạng thái** | ✅ `Resolved` — bổ sung & retest `2026-12-04` |
| **Owner** | Developer Agent |
| **Bằng chứng** | `qa-excel-authoring-e2e.mjs` **PASS** (`RANGE_SHORTCUTS`), `Word/Excel` smoke **671/671** |

---

## 1. Hiện tượng

Excel Web hỗ trợ các phím tắt Office nhưng app chưa xử lý:

| Phím | Hành vi Office | Trước |
| :--- | :--- | :--- |
| `Ctrl+Space` | Chọn toàn bộ cột hiện tại | Không có |
| `Shift+Space` | Chọn toàn bộ hàng hiện tại | Không có |
| `Ctrl+Shift+L` | Bật/tắt AutoFilter | Không có |
| `Ctrl+Shift+%` / `$` / `#` / `!` / `^` | Định dạng % / tiền tệ / ngày / số 2 lẻ / khoa học | Không có |
| `Ctrl+1` / `Ctrl+Shift+1` | Mở Format Cells / định dạng số 2 lẻ | Không có |

## 2. Bản sửa

- `excel-grid.component.ts`: `Ctrl+Space` đặt anchor đầu cột → focus cuối cột; `Shift+Space` đặt anchor đầu hàng → focus cuối hàng.
- `office-webapp.component.ts`: `Ctrl+Shift+L` toggle filter hiện có; `Ctrl+1` mở panel Format Cells; các tổ hợp `Ctrl+Shift+%/$/#/!/^` gọi `setExcelNumberFormat()` với format Office tương ứng.

## 3. Kiểm chứng

- `qa-excel-authoring-e2e.mjs`: `RANGE_SHORTCUTS = { columnRange: "B1:B160", rowRange: "A2:BD2" }` — đúng toàn cột B và toàn hàng 2; E2E exit `0`.
- `npm run office:test`: **671/671** PASS (không hồi quy).

## 4. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-04 | Bổ sung phím tắt chọn cột/hàng, toggle filter và định dạng số; E2E PASS | Developer + QA/QC |
