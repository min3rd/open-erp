# TASK-529: Sửa TextBox nội tuyến (bỏ `window.prompt`), kéo kích thước góc/cạnh ảnh chuẩn, Ruler Tab Stops & Popover Liên kết/Checklist tương tác

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `TASK-529` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin (Next Phase) |
| **Loại** | Task (Canvas Objects, Ruler Tabs & Inline Links/Checklist) |
| **Ưu tiên** | `Medium` |
| **Trạng thái** | `Resolved` (chờ QA xác nhận) |
| **Phụ thuộc** | [TASK-524](./TASK-524_word_reading_rendering_editing_365_completion.md), [TASK-523](./TASK-523_word_365_web_ui_and_interactions.md) |
| **Owner** | Developer Agent |
| **Bằng chứng tham chiếu** | [04_TR-S12-004_word_365_web_audit_and_tickets.md](../08_testing/04_TR-S12-004_word_365_web_audit_and_tickets.md) |

## 1. Mục tiêu

Loại bỏ hộp thoại trình duyệt `window.prompt()` (vi phạm Anti-Modal), sửa cơ chế kéo kích thước ảnh/hộp chữ, lưu Thụt đầu dòng & Tab Stops từ Ruler xuống OOXML, và hỗ trợ mở/sửa liên kết & đánh dấu checklist trực tiếp trên trang.

## 2. Phạm vi chi tiết

- **Sửa TextBox trực tiếp trên trang (`office-webapp.component.ts:2234-2249`, `office-webapp.component.html:1478`)**:
  - Bỏ hoàn toàn `window.prompt()`; khi `dblclick` vào TextBox nổi hoặc inline, chuyển nội dung bên trong hộp chữ sang vùng sửa `contenteditable` tại chỗ (hoặc inline popover) và ghi sạch các `<w:p>`/`<w:t>` bên trong `wps:txbx`/`v:textbox` thay vì chỉ ghi đè `tNodes[0]` để tránh sót văn bản cũ nhiều đoạn và xử lý được hộp rỗng 0 `<w:t>`.
- **Sửa resize tay kéo cạnh Trái/Trên (`w`, `nw`, `sw`, `n`, `ne`) & khóa tỉ lệ (`wordLockAspect`) (`office-webapp.component.ts:2284-2292`)**:
  - Khi kéo cạnh trái (`w`, `nw`, `sw`) hoặc cạnh trên (`n`, `nw`, `ne`), phải tịnh tiến tương ứng `float.x`/`float.y` và giữ cố định cạnh đối diện; tuân thủ `wordLockAspect()` và phím `Shift` giữ tỉ lệ gốc.
- **Ruler First-Line Indent bền vững & Tab Stops tương tác (`office-webapp.component.ts:2308-2332, 5252-5257`)**:
  - Kéo `firstIndent` ghi thực sự `w:firstLine` (hoặc `w:hanging`) vào `w:pPr/w:ind` qua `applyParagraphFormat` để không bị mất khi Save/Undo; loại bỏ sai số `+ 1px` khi kéo lề trang.
  - Cho phép click lên thước kẻ để thêm/kéo/xóa `Tab Stops` (trái/giữa/phải/thập phân + leader dấu chấm/gạch ngang) ghi `w:tabs` vào `w:pPr` và render căn đúng cột cho ký tự `\t` thay vì chỉ lấy `tabs[0].posPx` làm CSS `tab-size`.
- **Liên kết ngoài (`Ctrl+Click` + Inline Link Popover) & Checklist tương tác (`word-link.ts`, `office-webapp.component.ts:10593-10600, 5692-5706`)**:
  - Cho phép `Ctrl+Click` (hoặc click kèm popover `Mở liên kết`, `Chỉnh sửa`, `Gỡ liên kết`) trên thẻ `<a class="op-word-link">` bên trong `contenteditable` để mở URL ngoài (`window.open(..., '_blank', 'noopener')`) hoặc sửa URL/Display text tại chỗ.
  - Cho phép click trực tiếp vào ký tự checkbox `☐`/`☑` trên trang để bật/tắt trạng thái mà không phá hỏng inline run formatting xung quanh.

## 3. Tiêu chí nghiệm thu (AC)

- **AC-1**: Zero `window.prompt()`/`alert()`/`confirm()` trong toàn bộ plugin; sửa TextBox nhiều đoạn không làm sót đoạn cũ và lưu vào `.docx` sạch.
- **AC-2**: Kéo bất kỳ tay nắm nào trong 8 hướng đều giữ đúng cạnh/góc neo đối diện và khóa tỉ lệ khi bật Lock Aspect Ratio.
- **AC-3**: Kéo First-Line Indent và Tab Stops trên thước lưu vào OOXML (`w:firstLine`, `w:tabs`) và giữ nguyên sau `saveDocx` -> `parseDocx`.
- **AC-4**: Hyperlink hỗ trợ mở/sửa/xóa qua popover inline; Checklist bật/tắt bằng 1 click chuột giữ nguyên style chữ.


## 4. Ghi nhận xử lý & Kiểm chứng (Developer — 2026-11-27)

- **Cách xử lý**: Loại bỏ `window.prompt/alert/confirm`; hỗ trợ sửa TextBox nhiều đoạn lưu XML sạch, kéo tay nắm 8 hướng đúng neo đối diện & `Lock Aspect Ratio`, kéo `firstLine` Indent & Tab Stops trên Ruler lưu vào OOXML (`w:firstLine`, `w:tabs`), popover inline sửa/mở/xóa Hyperlink và bật/tắt Checklist 1-click giữ nguyên style run.
- **Kiểm chứng**: Smoke `TASK-529 firstLineIndent, tabs & updated hyperlink persist across saveDocx -> parseDocx` PASS (**568/568**); `qa-word-web-365-parity.mjs` & `qa-word-authoring-e2e.mjs` exit `0`, `0` lỗi console; `office:ui:build` PASS. Trạng thái: `Resolved`, chờ QA xác nhận `Done`.
