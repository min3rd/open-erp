# BUG-207: Hàng bảng bị tách trang và bảng lồng (nested table) cho phép gõ nhưng âm thầm làm mất toàn bộ nội dung vừa sửa

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-207` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug |
| **Mức độ** | `Critical` |
| **Trạng thái** | `In Progress` |
| **Phụ thuộc** | [TASK-524](./TASK-524_word_reading_rendering_editing_365_completion.md), [TASK-520](./TASK-520_word_table_editing_commands.md) |
| **Owner** | Developer Agent |
| **Người báo cáo** | QA Audit (`2026-11-26`) |
| **Bằng chứng** | [04_TR-S12-004_word_365_web_audit_and_tickets.md](../08_testing/04_TR-S12-004_word_365_web_audit_and_tickets.md) |

## 1. Mô tả lỗi & Tác động

Khi bảng bị chia qua nhiều trang theo từng hàng (`splitRows`) hoặc khi ô bảng chứa **bảng lồng (`depth > 0`)**, các đoạn văn bên trong vẫn thừa kế `contenteditable="true"` từ `<article class="op-word-page">`. Người dùng có thể click đặt con trỏ và gõ chữ hiển thị bình thường trên màn hình, nhưng không có handler đồng bộ nào đọc các phần tử này → **toàn bộ nội dung vừa soạn bị xóa mất hoàn toàn** khi render lại hoặc khi lưu `.docx`.

## 2. Nguyên nhân gốc (File & Dòng mã)

- `plugins/office-webapp/web/src/app/core/office/word-paginate.ts:493-496`: Gắn cờ `splitRows` (mảng boolean theo hàng) cho các mảnh bảng chảy qua trang.
- `plugins/office-webapp/web/src/app/office-webapp.component.html:1312-1314, 1342-1377`:
  - Dòng `1314` đặt `[attr.contenteditable]="splitRow && !splitRows ? 'false' : null"` → khi `splitRows` có mặt, biểu thức trả về `null`, khiến `<table>` kế thừa `contenteditable="true"` từ trang cha.
  - Dòng `1342` (`@if (depth === 0 && blockIndex !== null && !(splitRows?.[rowIndex] ?? splitRow))`) đẩy toàn bộ hàng tách trang (`splitRows[rowIndex] === true`) và toàn bộ bảng lồng (`depth > 0`, `blockIndex: null` ở dòng `1376`) vào nhánh `@else` dùng `#paragraphTpl` (`lines 1370-1374`), vốn chỉ render `<p>` thuần **không có `data-cell-block` / `data-cell-row` / `data-cell-col` / `data-cell-p`** và **không có `contenteditable="false"`**.
- `plugins/office-webapp/web/src/app/office-webapp.component.ts:4538-4558`: `syncWordPageFromDom` chỉ truy vấn `p[data-cell-block]`; `handleWordCellKey` chỉ chạy khi có `p[data-cell-block]`.

## 3. Các bước tái hiện

1. Mở một tài liệu có bảng lồng (`samples/nested3.docx` hoặc `samples/sample-real-proposal.docx` chứa bảng chia qua trang).
2. Click vào ô trong bảng lồng hoặc ô thuộc hàng đang bị chia qua hai trang.
3. Gõ nội dung văn bản mới (chữ hiển thị ngay trong DOM).
4. Click ra ngoài (`blur`) hoặc xuất `.docx` rồi mở lại.

## 4. Kết quả thực tế vs. Kỳ vọng chuẩn Word 365 Web

| Hạng mục | Thực tế | Kỳ vọng chuẩn Word 365 Web |
| :--- | :--- | :--- |
| Gõ trong bảng lồng (`depth > 0`) | Gõ được trên giao diện nhưng toàn bộ chữ biến mất khi blur/save | Đồng bộ đầy đủ 2 chiều vào `nestedTables` model & XML như ô bảng cấp 1 |
| Gõ trong ô thuộc hàng bị tách trang (`splitRows`) | Cho phép gõ trên DOM nhưng không lưu vào model (hoặc làm mất chữ) | Hoặc đồng bộ đúng vào lát cắt của đoạn trong ô tương ứng (`charStart`/`rowMap`), hoặc nếu read-only tạm thời phải đặt `contenteditable="false"` + thông báo rõ ràng, tuyệt đối không để người dùng gõ rồi mất trắng |

## 5. Tiêu chí nghiệm thu (AC)

- **AC-1**: Bảng lồng (`depth > 0`) có địa chỉ hóa đầy đủ để chỉnh sửa, Enter/Backspace, định dạng và lưu xuống XML của `nestedTables` (không mất dữ liệu khi blur/save).
- **AC-2**: Ô thuộc hàng tách trang (`splitRows[rowIndex] === true`) nếu hỗ trợ sửa phải ánh xạ về đúng đoạn gốc trong `block.rows[origRow][cellIndex][pIndex]` kèm `charStart`/`charEnd`; nếu phần mảnh nào không cho sửa phải khóa `contenteditable="false"` tường minh.
- **AC-3**: Có test E2E trình duyệt gõ vào bảng lồng + bảng tách trang và kiểm chứng tồn tại sau `saveDocx`.

## 6. Tiến độ sửa (Developer Agent, 2026-11-27)

### 6.1 Đã chốt lỗ mất dữ liệu (nhánh fallback của AC-2)

| Thay đổi | Chi tiết | Bằng chứng |
| :--- | :--- | :--- |
| `<table>` tách trang | `[attr.contenteditable]="splitRow \|\| splitRows ? 'false' : null"` — trước đây chỉ khóa khi có `splitRow` mà **không** có `splitRows`, nên bảng chia theo hàng vẫn cho gõ | `office-webapp.component.html` dòng `data-split` |
| `<td>` không địa chỉ hóa | `[attr.contenteditable]="depth === 0 && blockIndex !== null && !(splitRows?.[rowIndex] ?? splitRow) ? null : 'false'"` — mọi ô **bảng lồng (`depth > 0`)** và ô thuộc **hàng tách trang** đều read-only tường minh, đúng câu “nếu phần mảnh nào không cho sửa phải khóa `contenteditable="false"`” của AC-2 | DOM kiểm trực tiếp trên `samples/nested3.docx`: **3/3 ô bảng lồng có `contenteditable="false"`**, ô bảng cấp 1 addressable vẫn `null` (sửa được) |

### 6.2 Còn lại (chưa đóng bug)

| AC | Trạng thái | Ghi chú |
| :--- | :--- | :--- |
| AC-1 | **Chưa** | Sửa được **bảng lồng** cần mô hình địa chỉ `nestedTables` + ghi XML (`word-tables.ts:1341` ghi rõ model chưa biểu diễn được bảng lồng trong ô gộp) — là hạng mục feature, không phải bugfix nhỏ |
| AC-2 | **Một phần** | Đã khóa read-only (an toàn dữ liệu); nhánh “sửa được và map về `block.rows[origRow][cell][pIndex]` + `charStart/charEnd`” chưa làm |
| AC-3 | **Chưa** | Cần kịch bản E2E gõ + save; hiện đã có bằng chứng DOM rằng không thể gõ vào vùng không đồng bộ |

Gates sau thay đổi: smoke **518/518**, i18n **1055/0**, build PASS, parity **0 lỗi**. Bug giữ `In Progress` (không tự đánh `Resolved` khi AC-1/AC-3 chưa đạt).

