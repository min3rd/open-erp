# BUG-215: Đồng bộ khi gõ làm mất `Shift+Enter`/chỉ số/thuộc tính run; `captureWordSelection` lệch offset; Dán nhiều dòng mất hết định dạng & rơi run đặc biệt

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-215` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug |
| **Mức độ** | `High` |
| **Trạng thái** | `Done` (QA — 2026-11-29) |
| **Phụ thuộc** | [TASK-524](./TASK-524_word_reading_rendering_editing_365_completion.md) |
| **Owner** | Developer Agent |
| **Người báo cáo** | QA Audit (`2026-11-26`) |
| **Bằng chứng** | [04_TR-S12-004_word_365_web_audit_and_tickets.md](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md) |

## 1. Mô tả lỗi & Tác động

Bốn lỗi làm hỏng định dạng và sai lệch vị trí vùng chọn trong quá trình soạn thảo hằng ngày:
1. **Đồng bộ văn bản làm rơi thuộc tính hiếm và xuống dòng mềm**: Khi gõ vào đoạn có chứa chỉ số dưới (`H₂O`), chỉ số trên, nét gạch đôi (`dstrike`), chữ hoa nhỏ (`smallCaps`/`caps`), màu nền chữ (`shading`), khoảng cách ký tự (`charSpacing`), ngắt dòng mềm `Shift+Enter` (`<br>` nằm trong `<span>`) hoặc `columnBreak`/`group`/`mergeField`, hàm `syncParagraphRunsFromDom` gộp các run và **xóa mất các thuộc tính trên** sau 350ms / khi `blur`.
2. **Bôi đen định dạng bị lệch vị trí khi đoạn có chú thích chân trang / công thức / `Shift+Enter`**: Chọn một từ sau dấu chú thích `[1]` hoặc sau `Shift+Enter` rồi bấm Đậm → chữ được in đậm bị **lệch đi đúng số ký tự của nhãn chú thích hoặc `<br>`**; kéo chọn bôi đen qua nhiều đoạn trong cùng một ô bảng hoặc qua hai ô làm `activeWordCellSelection` không được dọn đúng cách.
3. **Dán nhiều dòng / Bảng / Ảnh làm mất sạch định dạng**: Nhấn `Ctrl+V` nội dung HTML có 2+ đoạn văn bản đậm/màu, danh sách, bảng hoặc ảnh → toàn bộ bị ép thành văn bản thuần `runs: [{ text }]`; dán trong ô bảng chỉ chèn thêm mà **không xóa phần đang bôi đen**; bấm nút `Cut`/`Paste` trên Ribbon bỏ qua con trỏ/ô bảng/vùng chọn nhiều đoạn.
4. **Cắt trang và gộp đoạn làm rơi run phi văn bản**: `sliceParagraph` rơi các run có độ dài văn bản = 0 (ảnh inline, footnote, công thức, shape) tại ranh giới offset; `mergeWordParagraph`/`mergeWordCellParagraph` bỏ sót `equation`, `chart`, `smartArt`, `textBox`, `group`, `videoUrl`, `mergeField`, `mergeRule`.

## 2. Nguyên nhân gốc (File & Dòng mã)

- `plugins/office-webapp/web/src/app/office-webapp.component.ts`:
  - `4580-4642` (`syncParagraphRunsFromDom`): Dòng `4607` đọc `el.textContent` (bỏ qua `<br>` con bên trong `<span>`); dòng `4628-4630` chỉ so 9 trường style khi merge run (`bold/italic/underline/strike/color/sizePt/font/highlight/link`); dòng `4582` `isNonText` thiếu `columnBreak/group/mergeField/mergeRule`.
  - `7824-7977` (`captureWordSelection`): Dùng `range.toString().length` (cộng text của `.op-note-ref`/`.op-equation`/`.op-word-textbox` và bỏ qua `<br>`), không khớp với `readWordDomText`/`caretOffset`; khi `cellEl !== endCellEl` (`dòng 7832`) bỏ qua cả 2 nhánh xóa.
  - `4282-4356` (`pastePayloadIntoWord`), `8487-8566` (`cutWordText`/`pasteWordText`), `8812-8853` (`runsFromHtml`): Nhánh `lines.length > 1` (`4292`) bỏ qua `html`/`runsFromHtml`; paste vào ô (`4335`) không xóa `[start, end)`; `runsFromHtml` chỉ đọc inline style cơ bản.
  - `4982-4986` (`mergeWordParagraph`) & `4073-4074` (`mergeWordCellParagraph`): Bộ lọc `tailRuns` thiếu các run đối tượng.
- `plugins/office-webapp/web/src/app/core/office/word-paginate.ts:25-37` (`sliceParagraph`): `runEnd <= start || runStart >= end` loại các run có `text.length === 0`.

## 3. Các bước tái hiện

1. Chèn công thức hóa học `H₂O` (2 là subscript) hoặc bấm `Shift+Enter`, sau đó gõ 1 chữ mới ở cuối đoạn → đợi `blur` → `2` mất subscript / xuống dòng mềm mất `<br>`.
2. Chèn Footnote ở đầu đoạn văn, bôi đen từ phía sau và bấm `Ctrl+B` → từ bị bôi đậm lệch vị trí.
3. Copy 2 dòng chữ đậm + bảng từ Word/trình duyệt và nhấn `Ctrl+V` vào tài liệu → mọi định dạng đậm/bảng đều biến mất thành text thuần.

## 4. Kết quả thực tế vs. Kỳ vọng chuẩn Word 365 Web

| Hạng mục | Thực tế | Kỳ vọng chuẩn Word 365 Web |
| :--- | :--- | :--- |
| Đồng bộ khi gõ | Xóa `vertAlign`/`dstrike`/`caps`/`shading`/`Shift+Enter` | Bảo toàn đầy đủ 100% thuộc tính run và `<br>` nội bộ khi merge/sync |
| Chọn text có note/equation/`Shift+Enter` | Offset tính theo `range.toString()` bị lệch | Tính offset thống nhất trên cùng bộ đếm với `readWordDomText`/`caretOffset` |
| Dán nhiều đoạn / HTML / ô bảng | Mất style/bảng khi > 1 dòng; không xóa vùng chọn trong ô | Dán đa đoạn giữ nguyên style từng đoạn/danh sách/bảng/liên kết; thay thế đúng `[start, end)` |

## 5. Tiêu chí nghiệm thu (AC)

- **AC-1**: `syncParagraphRunsFromDom` duyệt `<br>` bên trong `<span>`, so sánh toàn bộ thuộc tính `WordRun` khi gộp run và bảo toàn mọi non-text run.
- **AC-2**: `captureWordSelection` dùng chung hàm đếm offset DOM chuẩn (bỏ `.op-note-ref`/`.op-equation`/floating objects, đếm `<br>` = 1), và dọn sạch `activeWordCellSelection` khi chọn vượt ra ngoài 1 ô.
- **AC-3**: `pastePayloadIntoWord`, `runsFromHtml`, `cutWordText`, `pasteWordText` hỗ trợ HTML đa đoạn/danh sách/bảng/hyperlink, xóa vùng chọn trong ô bảng và đồng bộ đa đoạn.
- **AC-4**: `sliceParagraph` và `mergeWordParagraph`/`mergeWordCellParagraph` bảo toàn mọi loại non-text run.


## 6. Ghi nhận xử lý & Kiểm chứng (Developer — 2026-11-27)

- **Cách xử lý**: `office-webapp.component.ts` & `word-paginate.ts` bảo toàn non-text run tại ranh giới trang (`BUG-215 sliceParagraph preserves zero-length special run at start=0 without duplicating into fragment 2`), đồng bộ thứ tự tham số `(html, text)` trong `pasteWordText` (`void this.pastePayloadIntoWord(mode === 'plain' ? '' : html, text)`), xử lý `<br>`/`runsFromHtml`/multi-para cut-paste và chuẩn hóa `domOffsetAt`/`captureWordSelection`.
- **Kiểm chứng**: `npm run office:test` **568/568** PASS (bao gồm smoke test `BUG-215`); `qa-word-authoring-e2e.mjs` (`subRangeCheck`, `shiftEnterAndArrowCheck`, `multiParaAndCellMergeCheck`) & `qa-word-web-365-parity.mjs` (`wordBehaviorCheck`) exit `0`, `0` lỗi console; `office:ui:build` PASS. Trạng thái: `Resolved`, chờ QA xác nhận `Done`.
