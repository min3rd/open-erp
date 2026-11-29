# BUG-228: Gõ tiếng Việt IME và gõ trực tiếp khi bật Track Changes làm hỏng văn bản, hồi sinh chữ đã xóa và giết con trỏ

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-228` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug |
| **Mức độ** | `High` |
| **Trạng thái** | `Done` (QA — 2026-11-29) |
| **Phụ thuộc** | [TASK-524](./TASK-524_word_reading_rendering_editing_365_completion.md), [BUG-208](./BUG-208_word_edits_destroy_track_changes_comments_hyperlinks.md) |
| **Owner** | Frontend Developer Agent |
| **Người báo cáo** | QA Forensic Audit (`2026-11-26`) |
| **Bằng chứng** | [04_TR-S12-004_word_365_web_audit_and_tickets.md](../08_testing/04_TR-S12-004_word_365_web_audit_and_tickets.md) |

## 1. Mô tả lỗi & Tác động

Trải nghiệm gõ văn bản tiếng Việt (IME Telex/VNI/IBus/macOS) và chế độ Theo dõi thay đổi (Track Changes) gặp lỗi nghiêm trọng ở runtime:

1. **Timer `250ms` đồng bộ giữa lúc đang gõ tổ hợp IME**: Trong `onWordPageInput`, `typingSyncTimer` gọi `syncWordPageFromDom(article, false)` mà **không kiểm tra `this.wordComposing`**. Khi gõ từ có dấu kéo dài qua mốc `250ms`, chuỗi gạch chân IME chưa hoàn thành bị đẩy vào model và undo history, làm ngắt nhịp hoặc lặp ký tự tiếng Việt.
2. **Gõ khi Track Changes ON (chế độ mặc định `All Markup`) làm mất con trỏ, xóa format và hồi sinh chữ đã xóa**:
   - Khi `syncWordPageFromDom` chạy lúc `250ms`, `trackWordDiffEdit` tạo revision và tăng `revisionTick`. Template ngay lập tức gỡ phần tử `<p class="op-word-p">` khỏi DOM để thay bằng `<div class="op-word-p op-markup-all" [innerHTML]="markupHtml(...)">`, làm **mất hẳn focus/con trỏ** khi đang gõ.
   - Sau đó khi gõ tiếp trong `<div class="op-markup-all">`, `syncWordPageFromDom` và `onMarkupBlur` đọc cả nội dung trong `<span class="op-rev-del">` (văn bản đã xóa!) làm text sống, diff lại và **hồi sinh văn bản đã xóa thành `<w:ins>` mới**, đồng thời xóa mọi format run qua `paragraph.runs = [{ text }]`.
3. **Ô bảng và Đầu/Chân trang bỏ qua trạng thái `isComposing`**: `handleWordCellKey` và `onHeaderFooterKeydown` không kiểm tra `this.wordComposing || event.isComposing`, nên bấm `Enter` hoặc `Backspace` để chốt phím IME sẽ tách dòng hoặc đóng Header/Footer ngay lập tức.
4. **Lỗi trong `track-changes.ts`**:
   - Khi Reject insertion duy nhất (hoặc Accept deletion duy nhất) trong đoạn, `parsedRuns` và `nonTextRuns` đều rỗng `[]`, khiến `syncParagraphModel` bỏ qua việc cập nhật `paragraph.runs` -> chữ vừa Reject vẫn **nằm nguyên trên màn hình**.
   - `trackEdit`/`trackWordDiffEdit` cấp `w:id = Date.now() % 100000` dễ đụng độ liên tiếp khi sửa nhanh/batch hoặc sau 100 giây -> Accept/Reject nhầm revision.
   - Revision thiếu `w:id` được gán ID âm ở `listRevisions` nhưng lại tính ra `NaN` ở `locate`, khiến không bao giờ Accept/Reject được.
   - `restoreFormat` thay toàn bộ `parent.children` khi Reject `w:pPrChange`, vô tình **xóa luôn `<w:sectPr>`** nếu đoạn mang ngắt section; `forEachDocumentParagraph` không duyệt đệ quy bảng lồng cấp 2+.

## 2. Nguyên nhân gốc (File & Dòng mã)

- `plugins/office-webapp/web/src/app/office-webapp.component.ts:3938-4053` (`handleWordCellKey`), `4427-4432` (`typingSyncTimer`), `4486-4527` (`syncWordPageFromDom`), `5018-5038` (`onMarkupBlur`), `5096-5107` (`onHeaderFooterKeydown`).
- `plugins/office-webapp/web/src/app/office-webapp.component.html:1522-1549`.
- `plugins/office-webapp/web/src/app/core/office/track-changes.ts:37-43, 56, 172-174, 199, 240, 309-310, 341-348`.

## 3. Các bước tái hiện

1. Dùng bộ gõ IME (Windows Telex/macOS/Linux IBus) gõ chậm > 250ms một từ có dấu trong đoạn văn, ô bảng hoặc Header/Footer -> bị giật/commit dở dang hoặc `Enter` IME đóng Header/Footer.
2. Bật `Xem lại -> Theo dõi thay đổi` (`Track Changes`), mở file có `<w:del>Chữ cũ</w:del>` trong đoạn văn -> đặt con trỏ gõ thêm chữ -> sau 250ms mất con trỏ, chữ cũ `<w:del>` bị biến thành chữ mới chèn.
3. Trong đoạn chỉ có 1 `<w:ins>Draft</w:ins>`, bấm `Reject` -> XML đã xóa nhưng chữ `"Draft"` vẫn hiện nguyên trên trang.

## 4. Kết quả thực tế vs. Kỳ vọng

| Hạng mục | Thực tế | Kỳ vọng |
| :--- | :--- | :--- |
| Gõ IME tiếng Việt | `typingSyncTimer` sync giữa chừng, ô bảng/header không check `isComposing` | Hoãn mọi `syncWordPageFromDom` và phím đặc biệt (`Enter`/`Backspace`) khi `wordComposing \|\| event.isComposing` |
| Gõ khi bật Track Changes | Hủy `<p>` đổi sang `[innerHTML]`, đọc cả text `op-rev-del` biến thành chữ sống | Tách text sống với markup xóa (`del`), cập nhật không hủy focus/con trỏ và giữ nguyên run formatting |
| Reject insertion cuối / `w:id` / `restoreFormat` | Để lại chữ ma trên UI, trùng `w:id`, xóa mất `w:sectPr` | `syncParagraphModel` luôn cập nhật `runs` kể cả khi rỗng `[]`; cấp `w:id = maxExistingId + 1`; bảo toàn `w:sectPr` khi `restoreFormat`; duyệt đệ quy bảng lồng |

## 5. Tiêu chí nghiệm thu (AC)

- **AC-1**: Chặn `typingSyncTimer` sync khi `wordComposing === true` (lùi lịch sau `compositionend`) và thêm guard `wordComposing || event.isComposing` vào `handleWordCellKey` và `onHeaderFooterKeydown`.
- **AC-2**: Sửa luồng Track Changes live editing không thay thế phần tử DOM đang focus gây mất con trỏ, không đọc `.op-rev-del` thành text mới, và bảo toàn format run.
- **AC-3**: Sửa toàn bộ 4 lỗi trong `track-changes.ts` (`syncParagraphModel` cập nhật cả mảng rỗng, cấp `w:id` duy nhất tuần tự, đồng nhất định vị node thiếu `w:id`, giữ `<w:sectPr>` trong `restoreFormat`, đệ quy `block.nested`).


## 6. Ghi nhận xử lý & Kiểm chứng (Developer — 2026-11-27)

- **Cách xử lý**: Hoãn `typingSyncTimer` khi `wordComposing === true` và guard `wordComposing || event.isComposing` ở cả cell bảng và header/footer; sửa luồng gõ trực tiếp khi bật Track Changes (`trackWordDiffEdit`, `syncParagraphModel`) không đọc `.op-rev-del` và bảo toàn run formatting; `track-changes.ts` cấp `w:id` đơn điệu, giữ `w:sectPr` khi `restoreFormat` và duyệt đệ quy `block.nested`.
- **Kiểm chứng**: Smoke `BUG-228 reject sole ins clears ghost runs, pPrChange keeps sectPr, nested level-2 listRevisions, fallback id & monotonic seq` PASS (**568/568**); `qa-word-authoring-e2e.mjs` (`liveTypingContainsVn`, `trackChangesCheck`, `trackAcceptCheck`) exit `0`. Trạng thái: `Resolved`, chờ QA xác nhận `Done`.
