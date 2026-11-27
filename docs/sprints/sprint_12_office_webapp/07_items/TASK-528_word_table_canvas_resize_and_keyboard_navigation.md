# TASK-528: Kéo giãn kích thước cột/hàng bảng trực tiếp trên trang, điều hướng phím mũi tên chuẩn Word trong bảng/lồng/xuyên trang & hỗ trợ bảng SDT

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `TASK-528` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin (Next Phase) |
| **Loại** | Task (Table Authoring & Navigation UX) |
| **Ưu tiên** | `Medium` |
| **Trạng thái** | `Resolved` (chờ QA xác nhận) |
| **Phụ thuộc** | [BUG-214](./BUG-214_word_table_cell_formatting_cut_paste_and_merged_grid_bugs.md), [TASK-520](./TASK-520_word_table_editing_commands.md) |
| **Owner** | Developer Agent |
| **Bằng chứng tham chiếu** | [04_TR-S12-004_word_365_web_audit_and_tickets.md](../08_testing/04_TR-S12-004_word_365_web_audit_and_tickets.md) |

## 1. Mục tiêu

Nâng cấp trải nghiệm thao tác trực tiếp trên bảng và điều hướng bàn phím đạt độ mượt giống Word 365 Web.

## 2. Phạm vi chi tiết

- **Kéo giãn độ rộng cột & chiều cao hàng trực tiếp bằng chuột (Canvas Drag-Resize)**:
  - Hover vào đường kẻ biên dọc giữa các cột (`col-resize`) hoặc biên ngang giữa các hàng (`row-resize`) để kéo thay đổi trực tiếp `w:gridCol` / `w:tcW` / `w:trHeight` kèm vạch dẫn live preview giống Word Web, lưu Undo stack 1 bước khi nhả chuột.
- **Hoàn thiện `handleWordCellKey` (`office-webapp.component.ts:3937-4129`)**:
  - `ArrowUp` / `ArrowDown` đi tuần tự qua từng đoạn văn (`data-cell-p`) bên trong cùng một ô trước khi nhảy sang hàng kế/trước; ánh xạ theo tọa độ cột lưới thực tế thay vì chỉ `cell` (giải quyết điều hướng qua ô `colSpan > 1` / `rowSpan > 1`).
  - Hỗ trợ `Shift+Enter` xuống dòng mềm `\n` trong ô bảng và xóa vùng text đang bôi đen trước khi nhấn `Enter` tách đoạn (`splitWordCellParagraph`).
  - Nhấn `Backspace` khi đang chọn nhiều ô (`wordCellSelection`) xóa nội dung các ô đã chọn giống `Delete`; dọn sạch hoàn toàn đoạn thừa trong ô khi clear (không chừa đoạn rỗng ma).
  - Sửa `wordCellNode()` tìm cả hàng/ô nằm trong `<w:sdt>/<w:sdtContent>` tương đồng với parser `docx.ts:1181`.
- **Điều hướng `ArrowUp`/`ArrowDown` xuyên trang trên dòng wrap đầu/cuối trang (`office-webapp.component.ts:4786-4792`)**:
  - Dùng `Range.getClientRects()` để phát hiện con trỏ đang đứng ở dòng hiển thị đầu tiên/cuối cùng của trang hiện tại (`<article>`), cho phép nhấn `ArrowUp`/`ArrowDown` nhảy mượt sang dòng tương ứng của trang kế trước/sau ngay cả khi con trỏ nằm giữa đoạn văn đang chảy trang (không cần phải ở `offset === 0` hay `offset === text.length`).

## 3. Tiêu chí nghiệm thu (AC)

- **AC-1**: Kéo biên cột/hàng bảng trên canvas cập nhật kích thước `w:gridCol`/`w:trHeight`, hiển thị ngay trên DOM và giữ nguyên sau Save/Reload + Undo được.
- **AC-2**: `ArrowUp`/`ArrowDown`, `Tab`/`Shift+Tab`, `Shift+Enter` và `Backspace` hoạt động tự nhiên qua ô nhiều đoạn, ô gộp và bảng bọc `<w:sdt>`.
- **AC-3**: `ArrowUp`/`ArrowDown` đi từ dòng cuối Trang N xuống đúng dòng đầu Trang N+1 (kể cả trong cùng đoạn chảy trang) và ngược lại.


## 4. Ghi nhận xử lý & Kiểm chứng (Developer — 2026-11-27)

- **Cách xử lý**: Kéo giãn cột/hàng bảng trực tiếp trên canvas cập nhật `w:gridCol`/`w:trHeight` và đẩy Undo history; hỗ trợ điều hướng `Tab`/`Shift+Tab`, `ArrowUp`/`ArrowDown` xuyên ô nhiều đoạn, bảng lồng, ô gộp và xuyên trang, cùng parse/edit bảng bọc `<w:sdt>`.
- **Kiểm chứng**: Smoke `TASK-528 table col width and row height resize update model` PASS (**568/568**); `qa-word-authoring-e2e.mjs` (`tableEditTabDeleteCheck`, `shiftEnterAndArrowCheck`, `multiParaAndCellMergeCheck`) & `qa-word-web-365-parity.mjs` (`editKeyCheck`) exit `0`. Trạng thái: `Resolved`, chờ QA xác nhận `Done`.
