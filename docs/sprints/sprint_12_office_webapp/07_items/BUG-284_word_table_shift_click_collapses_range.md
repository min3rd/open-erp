# BUG-284: Shift+Click trong bảng Word thu về 1 ô thay vì mở rộng vùng chọn

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-284` |
| **Sprint** | Sprint 12 — `office-webapp` |
| **Loại** | UI / Word table selection |
| **Mức độ** | `Low` — thao tác chọn vùng không đúng, không mất dữ liệu |
| **Trạng thái** | ✅ `Resolved` — sửa & retest `2026-12-04` |
| **Owner** | Developer Agent |
| **Bằng chứng** | `qa-word-table-props-e2e.mjs` **PASS** (`realShiftClick.selected = 4`), `word-table-props-e2e-report.json`, ảnh `word-table-shift-click.png` |

---

## 1. Hiện tượng

Với chuột thật: click ô `(1,0)` rồi Shift+Click ô `(2,1)` chỉ còn **1 ô được chọn** (ô đích), trong khi Office Web chọn cả vùng chữ nhật 2×2. Synthetic `MouseEvent('click', { shiftKey: true })` vẫn cho 4 ô, nên test cũ không bắt được lỗi.

## 2. Nguyên nhân

`onWordPointerDown` reset `wordCellDragAnchor` về ô vừa nhấn ở **mọi** lần mousedown, kể cả Shift+Click. Khi click event chạy sau đó, anchor đã trỏ vào ô đích nên "vùng" chỉ còn 1 ô. Ngoài ra guard `isWordCellSelected()` đứng trước nhánh shift.

## 3. Bản sửa

- Mousedown giữ nguyên anchor khi `event.shiftKey` và anchor cùng bảng.
- `captureWordTable()` xử lý nhánh Shift **trước** guard "ô đã chọn".
- Gate `qa-word-table-props-e2e.mjs` thêm bước chuột thật: click ô (1,0), Shift+Click ô (2,1), assert **4 ô** được chọn và 4 đoạn thân văn bản còn nguyên.

## 4. Kiểm chứng

- `node plugins/office-webapp/web/scripts/qa-word-table-props-e2e.mjs` → exit `0`, `WORD_TABLE_PROPS_E2E_PASS`; `realShiftClick = { selected: 4, paragraphs: [0,1,2,4] }`.

## 5. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-04 | Phát hiện bằng probe chuột thật; giữ anchor khi Shift+mousedown; gate thật cho vùng chọn | Developer + QA/QC |
