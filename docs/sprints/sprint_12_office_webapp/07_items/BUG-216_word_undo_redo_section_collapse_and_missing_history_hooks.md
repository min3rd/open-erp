# BUG-216: Undo/Redo làm sập tài liệu nhiều Section về 1 Section, sót state tài liệu, mất con trỏ và 17 lệnh bỏ qua lịch sử Undo

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-216` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug |
| **Mức độ** | `High` |
| **Trạng thái** | `Done` (QA — 2026-11-29) |
| **Phụ thuộc** | [TASK-524](./TASK-524_word_reading_rendering_editing_365_completion.md) |
| **Owner** | Developer Agent |
| **Người báo cáo** | QA Audit (`2026-11-26`) |
| **Bằng chứng** | [04_TR-S12-004_word_365_web_audit_and_tickets.md](../08_testing/04_TR-S12-004_word_365_web_audit_and_tickets.md) |

## 1. Mô tả lỗi & Tác động

Hệ thống Undo/Redo (`Ctrl+Z`/`Ctrl+Y`) có 4 lỗ hổng lớn khiến thao tác hoàn tác trên tài liệu thực bị lỗi hoặc hỏng bố cục:
1. **Phá hủy phân trang đa Section**: Khi khôi phục snapshot trong tài liệu có 2+ section (ví dụ trang ngang Landscape ở giữa hoặc cuối tài liệu), toàn bộ block bị gán lại về Section 0 (xoay dọc về Portrait và mất header/footer/cột của từng section).
2. **Không khôi phục các thuộc tính cấp tài liệu & xóa nháp bị sót**: `pageColor`, `watermark`, `theme`, `styleSet`, `protected`, `autoHyphenation`, `sources`, `inkStrokes`, `numberingFormats`, `relabelInlineNoteRuns` không được parse lại sau `restoreWord`; nếu snapshot không có comment/note trước đó thì các comment/note mới tạo vẫn bị sót lại.
3. **17 lệnh hoàn toàn không ghi `pushWordHistory()`**: Chèn/xóa Công thức, Thêm/Xóa nguồn trích dẫn/Thư mục tài liệu, Mail Merge (`insertMergeField`, `AddressBlock`, `GreetingLine`, `MergeRule`, `Labels`, `finishMerge`), Đánh dấu/Chèn Mục lục Index, đổi Cột, đổi Ngắt từ, đổi kiểu đánh số Chú thích → bấm `Ctrl+Z` hoàn tác nhầm bước sửa trước đó mà giữ nguyên thay đổi vừa bấm.
4. **Mất con trỏ sau Undo/Redo & lưu snapshot thừa khi gõ IME**: `afterWordHistoryRestore` xóa toàn bộ selection/caret; `syncWordPageFromDom` cập nhật biến cục bộ `pushedHistory` thay vì `this.wordTypingUndoPushed`, khiến mỗi lần ngắt gõ 350ms đều tạo snapshot XML dư thừa.

## 2. Nguyên nhân gốc (File & Dòng mã)

- `plugins/office-webapp/web/src/app/core/office/word-history.ts:15-36` (`snapshotWord` & `restoreWord`):
  - Gọi `parseWordBlocks` + `parseSections` nhưng **quên gọi `assignSectionIndexes(document)`**.
  - Không parse lại `pageColor`/`watermark`/`theme`/`styleSet`/`protected`/`autoHyphenation`/`sources`/`inkStrokes`/`numberingFormats` hoặc `relabelInlineNoteRuns`.
  - Dòng `34-35`: Chỉ gán `comments`/`notes` nếu snapshot có giá trị truthy (nếu snapshot trước khi thêm comment có `comments = undefined`, comment mới thêm không bị xóa khi Undo).
- `plugins/office-webapp/web/src/app/office-webapp.component.ts`:
  - `9240-9270` (`afterWordHistoryRestore`): Xóa `wordSelection`/`selectedParagraph` về null hoặc kẹp index nhưng không đặt lại con trỏ DOM (`syncDomSelectionCaret`).
  - `4497-4503`: Dùng `let pushedHistory = this.wordTypingUndoPushed` cục bộ mà không gán lại `this.wordTypingUndoPushed = true`.
  - Bỏ sót `pushWordHistory()` ở 17 hàm tại lines `5304-5388, 5516-5608, 5658-5690, 6727-6758, 11030-11061`.

## 3. Các bước tái hiện

1. Mở tài liệu có section trang ngang ở cuối (`samples/qa-multisection.docx` hoặc `samples/sample-real-proposal.docx`).
2. Gõ 1 chữ và nhấn `Ctrl+Z` → toàn bộ trang của Section 2 mất kích thước/lề riêng vì `sectionIndex` reset về `0`.
3. Chèn 1 Công thức (`Equation`) hoặc thay đổi Số cột (`Columns`) rồi nhấn `Ctrl+Z` → Công thức / Số cột không được hoàn tác.

## 4. Kết quả thực tế vs. Kỳ vọng chuẩn Word 365 Web

| Thao tác | Thực tế | Kỳ vọng chuẩn Word 365 Web |
| :--- | :--- | :--- |
| `Ctrl+Z` trên tài liệu nhiều Section | Sập toàn bộ `sectionIndex` về `0` | Giữ đúng `sectionIndex` của mọi đoạn/bảng thông qua `assignSectionIndexes` |
| `Ctrl+Z` sau chèn Equation/Citations/MailMerge/Index/Columns | Bị bỏ qua, undo nhầm thao tác cũ | Mọi lệnh thay đổi tài liệu đều tạo lịch sử Undo/Redo nhất quán |
| Vị trí con trỏ sau `Ctrl+Z`/`Ctrl+Y` | Mất con trỏ khỏi vùng soạn thảo | Khôi phục con trỏ về vị trí đoạn/ô trước đó và giữ focus soạn thảo |

## 5. Tiêu chí nghiệm thu (AC)

- **AC-1**: `restoreWord` gọi `assignSectionIndexes(document)`, parse lại đầy đủ thuộc tính cấp tài liệu + `relabelInlineNoteRuns`, và xóa sạch `comments`/`notes` nếu trạng thái trước chưa có.
- **AC-2**: Lưu kèm vị trí con trỏ (`paragraphIndex`, `offset` hoặc tọa độ ô) trong `WordSnapshot` để `afterWordHistoryRestore` khôi phục đúng vị trí con trỏ.
- **AC-3**: Bổ sung `pushWordHistory()` cho đủ 17 lệnh còn thiếu và đồng bộ `this.wordTypingUndoPushed`.
- **AC-4**: Bổ sung smoke tests `word-history` xác nhận `Ctrl+Z` giữ nguyên multi-section & dọn sạch comment mới thêm.


## 6. Ghi nhận xử lý & Kiểm chứng (Developer — 2026-11-27)

- **Cách xử lý**: `word-history.ts` (`restoreWord`) gọi `assignSectionIndexes(document)`, parse lại thuộc tính cấp tài liệu và dọn `comments`/`notes`; `WordSnapshot` kèm `WordCaretSnapshot`; `office-webapp.component.ts` khắc phục xung đột `onWordPageFocusOut` trên `<article>` đang bị thay theo `wordDomVersion` (`wordStructureEdit` + `wordDomDirty` + `isConnected`), không flush DOM trước `Ctrl+Y`/`Ctrl+Shift+Z` và flush trước khi xóa vùng ô bảng.
- **Kiểm chứng**: Smoke `BUG-216 restoreWord preserves multi-section indexes, restores doc props, and clears post-snapshot comments` PASS (**568/568**); `qa-word-authoring-e2e.mjs` xác nhận `tableEditTabDeleteCheck.clearedOk: true`, `undoRedoCheck: { beforeBold: 2, undoRestoredCell: true, redoClearedCell: true }`, `0` lỗi console; `office:ui:build` PASS. Trạng thái: `Resolved`, chờ QA xác nhận `Done`.
