# BUG-233: Trình lắng nghe `document:keydown` toàn cục cướp phím tắt trong ô nhập liệu (drawer/Find), chặn `Ctrl+Shift+*` trình duyệt và xung đột AltGr

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-233` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug |
| **Mức độ** | `High` |
| **Trạng thái** | `Done` (QA — 2026-11-29) |
| **Phụ thuộc** | [TASK-524](./TASK-524_word_reading_rendering_editing_365_completion.md) |
| **Owner** | Frontend Developer Agent |
| **Người báo cáo** | QA Forensic Audit (`2026-11-26`) |
| **Bằng chứng** | [04_TR-S12-004_word_365_web_audit_and_tickets.md](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md) |

## 1. Mô tả lỗi & Tác động

Hàm xử lý `document:keydown` toàn cục tại `OfficeWebappComponent` có nhiều lỗi kiểm tra vùng focus (`inFormField` / `wordLocked`), gây kẹt thao tác trong các drawer, ô tìm kiếm, ô nhập comment và khóa nhầm phím tắt trình duyệt:

1. **Thiếu `inFormField` guard cho `Ctrl+Alt+M/1/2/3/F/D`, `F7`, `Alt+Q`**: Khi con trỏ đang gõ bên trong drawer Bình luận, Tìm & Thay thế, Nhập URL liên kết, Nhập URL Video hoặc Đổi tên file, bấm `F7` hay `Ctrl+Alt+*` vẫn can thiệp trực tiếp vào tài liệu Word hoặc cướp focus. Ngoài ra `Ctrl+Alt+<phím>` trên Windows trùng tổ hợp `AltGr` của bàn phím quốc tế.
2. **Đảo ngược guard `!inFormField` với `Ctrl+F` / `Ctrl+H` / `Ctrl+G`**: Vì bắt buộc `!inFormField`, nếu người dùng đã mở drawer Tìm kiếm và focus đang ở ô input tìm kiếm mà bấm `Ctrl+F` hoặc `Ctrl+H` (thói quen chuyển chế độ Tìm <-> Thay thế), trình soạn thảo thả qua cho trình duyệt bật Find bar gốc hoặc mở tab History.
3. **Khóa toàn bộ `Ctrl+Shift+*` khi ở chế độ `Viewing` / `Locked`**: Trong nhánh `if (event.shiftKey)`, lệnh `if (this.wordLocked()) { event.preventDefault(); return; }` chặn **tất cả** tổ hợp `Ctrl+Shift+<bất kỳ>`, khóa chết cả `Ctrl+Shift+I` (DevTools), `Ctrl+Shift+R` (Hard Reload), `Ctrl+Shift+C`, `Ctrl+Shift+T`.
4. **`Ctrl+S` chạy cả khi `!this.doc()` và bỏ qua vùng `contenteditable` phụ**: `Ctrl+S` chặn mặc định ngay cả ở màn hình Start Screen; các phím `Delete`/`Backspace`/`Ctrl+A`/`Ctrl+Z`/`Ctrl+Y` chỉ kiểm tra `INPUT`/`TEXTAREA`/`SELECT` mà không kiểm tra khi người dùng đang focus vào một phần tử `contenteditable` khác ngoài `.op-word-page` / Header-Footer.

## 2. Nguyên nhân gốc (File & Dòng mã)

- `plugins/office-webapp/web/src/app/office-webapp.component.ts:3471-3635` (đặc biệt dòng `3485-3489`, `3504-3518`, `3520`, `3539-3553`, `3565`, `3583`, `3610-3635`).

## 3. Các bước tái hiện

1. Chuyển sang chế độ `Đang xem` (`Viewing`) -> nhấn `Ctrl+Shift+R` hoặc `Ctrl+Shift+I` -> bị nuốt mất phím.
2. Bấm `Ctrl+F` mở ô tìm kiếm -> focus vẫn trong ô tìm kiếm, bấm `Ctrl+H` để sang tab Thay thế -> trình duyệt mở Lịch sử (History) thay vì chuyển tab Thay thế.
3. Focus trong ô nhập nội dung bình luận / đổi tên tài liệu, bấm `Ctrl+Alt+M` -> chèn bình luận vào trang thay vì bỏ qua.

## 4. Kết quả thực tế vs. Kỳ vọng

| Hạng mục | Thực tế | Kỳ vọng |
| :--- | :--- | :--- |
| Chế độ `Viewing` + `Ctrl+Shift+I`/`R` | Bị `preventDefault()` chặn hết | Chỉ chặn các phím tắt mutating tài liệu của Word; luôn nhả phím tắt hệ thống trình duyệt |
| `Ctrl+F` / `Ctrl+H` khi đang focus trong Find pane | Rơi ra phím tắt trình duyệt | Cho phép `Ctrl+F`/`Ctrl+H`/`Esc` điều phối qua lại pane Tìm & Thay thế khi đang ở trong Find drawer |
| Tổ hợp lệnh Word khi đang nhập trong form/input | `Ctrl+Alt+*`, `F7`, `Alt+Q` can thiệp xuyên form; `Ctrl+S` chạy khi không có doc | Guard đầy đủ `inFormField` (và phân biệt canvas soạn thảo vs input/textarea/drawer) |

## 5. Tiêu chí nghiệm thu (AC)

- **AC-1**: Khoanh vùng rõ danh sách shortcut mutating của Word và danh sách global shell (`Ctrl+F`, `Ctrl+H`, `Alt+Q`); không bao giờ chặn `Ctrl+Shift+I`/`R`/`C`/`T`/`N`.
- **AC-2**: Đảm bảo mọi lệnh sửa tài liệu (`Ctrl+Alt+*`, `F7`, `Delete`, `Ctrl+Z/Y/A/S`) không cướp thao tác khi focus ở `<input>`, `<textarea>`, `<select>` hoặc `contenteditable` phụ bên ngoài vùng soạn thảo; kiểm thử thực tế trên trình duyệt.


## 6. Ghi nhận xử lý & Kiểm chứng (Developer — 2026-11-27)

- **Cách xử lý**: `office-webapp.component.ts` (`document:keydown`) khoanh vùng rõ danh sách shortcut mutating của Word vs global shell (`Ctrl+F`, `Ctrl+H`, `Alt+Q`), bỏ chặn phím trình duyệt `Ctrl+Shift+I/R/C/T/N`, kiểm tra `AltGraph` chống xung đột AltGr, và khóa mọi lệnh sửa tài liệu khi focus nằm trong `<input>`, `<textarea>`, `<select>` hoặc phần tử `contenteditable` phụ bên ngoài vùng trang Word.
- **Kiểm chứng**: `qa-word-authoring-e2e.mjs` & `qa-word-web-365-parity.mjs` (bao gồm `findReplaceCheck`, `viewingModeCheck`, `wordBehaviorCheck`, `undoRedoCheck`) PASS exit `0` với `0` lỗi console; `npm run office:test` **568/568**, `office:ui:build` PASS. Trạng thái: `Resolved`, chờ QA xác nhận `Done`.
