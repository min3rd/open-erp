# BUG-280: Context Menu Excel ở góc phải-dưới tràn khỏi viewport, item cuối bị cắt

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-280` |
| **Sprint** | Sprint 12 — `office-webapp` |
| **Loại** | UI / Context Menu |
| **Mức độ** | `Medium` |
| **Trạng thái** | `Open` — QA phát hiện `2026-12-04`, chưa sửa |
| **Owner** | Developer Agent |
| **Bằng chứng** | `08_testing/evidence/excel-context-menu-bottom-right-1440.png`, `08_testing/evidence/excel-full-qa-report.json` (`shellAndModes.contextMenuBottomRightClamp`) |

---

## 1. Môi trường

- Office bundle HEAD `cc88a8d8`, Excel, Edge headless CDP `1440×900`.
- Mở `sample.xlsx`, right-click tại vùng lưới sát góc phải-dưới (`scroller.right - 40`, `scroller.bottom - 25`).

## 2. Kết quả thực tế

- Menu `.op-excel-ctx` có rect `left=1200, top=536, right=1436, bottom=911`; viewport `1440×900`.
- Item cuối **“Ghi chú ô”** nằm `top=880, bottom=906` → 6 px cuối bị cắt khỏi viewport.
- Các item phía trên hiển thị đủ; không có console/page error.

## 3. Kỳ vọng

- Context Menu phải được clamp cả `right` và `bottom` trong viewport (hoặc cuộn được bên trong) để mọi item bấm được, đặc biệt theo quy chuẩn Context Menu chuột phải đầy đủ chức năng.

## 4. Đề xuất sửa

- Khi tính vị trí menu, clamp `top = min(top, vh - menuHeight - margin)`; nếu `menuHeight > vh` thì đặt `max-height` và `overflow-y: auto`.
- Bổ sung kiểm tra hit-test item cuối trong `qa-excel-full-ui-audit --phase=shell_and_modes`.

## 5. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-04 | QA retest toàn Sprint 12 phát hiện; ghi nhận `Medium`, chưa sửa | QA/QC Agent |
