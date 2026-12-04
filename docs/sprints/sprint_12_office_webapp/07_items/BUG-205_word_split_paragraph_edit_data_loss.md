# BUG-205: Sửa đoạn văn chảy qua nhiều trang làm xóa vĩnh viễn nửa đoạn ở trang kia và mất định dạng inline

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-205` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug |
| **Mức độ** | `Critical` |
| **Trạng thái** | `Done` (QA — 2026-11-29) |
| **Phụ thuộc** | [TASK-524](./TASK-524_word_reading_rendering_editing_365_completion.md) |
| **Owner** | Developer Agent |
| **Người báo cáo** | QA Audit (`2026-11-26`) |
| **Bằng chứng** | [04_TR-S12-004_word_365_web_audit_and_tickets.md](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md) |

## 1. Mô tả lỗi & Tác động

Khi một đoạn văn bản dài chảy qua ranh giới hai trang (có `totalFragments > 1`, được chia thành nhiều phần tử `.op-word-p[data-paragraph]` theo `charStart`/`charEnd`), nếu người dùng đặt con trỏ vào nửa đoạn ở trang 1 (hoặc trang 2) rồi gõ thêm/xóa ký tự hoặc rời focus (`blur`), hàm đồng bộ DOM chỉ đọc nội dung các fragment thuộc `<article>` hiện tại và **ghi đè toàn bộ `paragraph.runs` của cả đoạn văn**, làm **xóa sạch toàn bộ nội dung phần đoạn nằm ở trang còn lại**, làm phẳng toàn bộ định dạng multi-run (đậm/nghiêng/màu/cỡ chữ) về định dạng run đầu tiên, đồng thời mất chú thích/công thức/shape inline. Ngoài ra, định dạng trước khi gõ (`pendingRunFormat` như `Ctrl+B` khi con trỏ thu gọn) cũng bị bỏ qua âm thầm trên đoạn văn chia trang.

## 2. Nguyên nhân gốc (File & Dòng mã)

- `plugins/office-webapp/web/src/app/office-webapp.component.ts:4485-4536` (`syncWordPageFromDom`):
  - Dòng `4489` chỉ quét `.op-word-p[data-paragraph]` bên trong tham số `article` (tức **chỉ một trang đơn lẻ**).
  - Với đoạn có `totalFragments > 1`, nhánh `4527-4535` ghép `fragments.map(f => f.text).join('')` (chỉ là lát cắt của một trang), so với `paragraph.runs` đầy đủ rồi gán `paragraph.runs = [{ ...firstRun, text }, ...images]` và gọi `patchParagraphText(paragraph.xmlNode, text)`.
- `plugins/office-webapp/web/src/app/office-webapp.component.ts:4399-4425` (`onWordPageInput`):
  - Dòng `4405-4407` so sánh `newText.length > oldText.length` giữa text của fragment đơn lẻ với `paragraphPlainText(block.paragraph)` (đầy đủ cả đoạn), khiến điều kiện không bao giờ đúng nếu nửa còn lại dài hơn đoạn vừa gõ → `pendingRunFormat` không áp dụng được.

## 3. Các bước tái hiện

1. Mở hoặc tạo tài liệu `.docx` có một đoạn văn dài (gồm nhiều đoạn định dạng đậm, nghiêng, tô màu) tự động ngắt chảy từ cuối Trang 1 sang đầu Trang 2 (`totalFragments >= 2`).
2. Click vào fragment ở Trang 1 và gõ thêm 1 ký tự bất kỳ.
3. Chờ bộ hẹn giờ đồng bộ `350ms` hoặc click ra ngoài để kích hoạt `blur` / `syncWordPageFromDom`.
4. (Biến thể 2) Đặt con trỏ thu gọn vào fragment trên Trang 1, bấm `Ctrl+B` và gõ chữ mới.

## 4. Kết quả thực tế vs. Kỳ vọng chuẩn Word 365 Web

| Hạng mục | Thực tế | Kỳ vọng chuẩn Word 365 Web |
| :--- | :--- | :--- |
| Gõ vào đoạn chảy trang | Toàn bộ nửa đoạn nằm ở Trang 2 biến mất vĩnh viễn; định dạng mixed-run trên Trang 1 bị làm phẳng về 1 style | Chỉ cập nhật đúng lát cắt văn bản đã sửa, giữ nguyên văn bản toàn đoạn ở các trang và bảo toàn mọi run style |
| Gõ với `Ctrl+B` tại con trỏ trên đoạn chảy trang | Chữ gõ ra không in đậm | Áp dụng định dạng `pendingRunFormat` chính xác tại vị trí offset toàn cục (`data-char-start + localOffset`) |

## 5. Tiêu chí nghiệm thu (AC)

- **AC-1**: `syncWordPageFromDom` phải thu thập đầy đủ mọi fragment `.op-word-p[data-paragraph="${index}"]` trên toàn bộ tài liệu (theo thứ tự `data-char-start`) hoặc áp delta trực tiếp vào đúng khoảng `[charStart, charEnd]` trước khi đồng bộ sang `paragraph.runs`.
- **AC-2**: Bảo toàn định dạng từng run (dùng logic đồng bộ run từng fragment thay vì `patchParagraphText` bằng `firstRun`) và bảo toàn `noteRef`, `equation`, `link`, `textBox` khi gõ trên đoạn chia trang.
- **AC-3**: `onWordPageInput` xử lý `pendingRunFormat` đúng theo `base + localOffset` trên đoạn có nhiều fragment.
- **AC-4**: Có test regression (smoke + E2E trình duyệt) cho thao tác gõ, Enter, Backspace và `Ctrl+B` trên đoạn chảy 2 trang.

## 6. Kết quả sửa (Developer Agent, 2026-11-27)

| AC | Cách xử lý | Bằng chứng |
| :--- | :--- | :--- |
| AC-1 | `syncWordPageFromDom` không còn ghi đè cả đoạn: nhánh đoạn chia trang đọc `data-char-start`/`data-char-end` của **từng fragment** và thay đúng khoảng `[start, end)`; fragment xử lý **từ cuối lên đầu** để offset phía trước còn đúng | `office-webapp.component.ts` nhánh `totalFragments > 1` gọi `applyParagraphFragmentTexts` |
| AC-2 | Hàm mới `applyParagraphFragmentTexts` (trong `word-runs.ts`) dùng `replaceRangeInParagraph` nên **giữ mọi run ngoài khoảng sửa** và bảo toàn `noteRef/equation/link/textBox` (các run non-text không bị chạm) | test `word page-split fragment edit keeps the other page and run styles` |
| AC-3 | `onWordPageInput` so sánh độ dài **lát cắt của fragment** (`oldText.slice(base, end)`) thay vì cả đoạn, và áp `pendingRunFormat` theo **offset toàn cục = base + local** | cùng nhánh `splitFragment` trong `onWordPageInput` |
| AC-4 | Thêm test hồi quy smoke: sửa fragment trang 1 (thêm 1 ký tự) trên đoạn 2 trang, đoạn bị tô đậm nửa sau — khẳng định nội dung trang 2 còn nguyên và run đậm giữ nguyên | `npm run office:test` → **516 passed, 0 failed** |

Ghi chú: E2E trình duyệt cho 4 thao tác (gõ/Enter/Backspace/Ctrl+B) vẫn cần QA chạy theo kịch bản dual-mode; developer đã phủ phần logic bằng smoke. Trạng thái `Resolved`, chờ QA xác nhận `Done`.

