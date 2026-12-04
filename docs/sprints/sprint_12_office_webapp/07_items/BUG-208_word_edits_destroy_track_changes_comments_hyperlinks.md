# BUG-208: Thao tác sửa, định dạng hoặc sửa chính tả làm mất Track Changes (`w:ins`/`w:del`), phạm vi comment/bookmark và liên kết ngoài

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-208` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug |
| **Mức độ** | `Critical` |
| **Trạng thái** | `Done` (QA — 2026-11-29) |
| **Phụ thuộc** | [TASK-524](./TASK-524_word_reading_rendering_editing_365_completion.md) |
| **Owner** | Developer Agent |
| **Người báo cáo** | QA Audit (`2026-11-26`) |
| **Bằng chứng** | [04_TR-S12-004_word_365_web_audit_and_tickets.md](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md) |

## 1. Mô tả lỗi & Tác động

Nhiều thao tác cốt lõi khi viết lại XML của đoạn văn (`rewriteParagraphRuns`, `trackWordDiffEdit`, `syncParagraphModel`, `setAcceptedText`) phá hủy siêu dữ liệu OOXML tinh vi bên trong đoạn văn:
1. Làm gãy ranh giới comment / bookmark ở giữa đoạn (đẩy toàn bộ `commentRangeStart`/`bookmarkStart` lên đầu đoạn và `commentRangeEnd`/`bookmarkEnd` xuống cuối đoạn).
2. Xóa sạch các thay đổi `w:ins`/`w:del` cũ khi thực hiện lần gõ thứ 2 trong chế độ Track Changes, đồng thời làm phẳng toàn bộ định dạng inline và xóa hyperlinks/footnotes.
3. Khi sửa lỗi chính tả bằng Spellcheck hoặc Replace All trên đoạn văn có chứa liên kết ngoài (`https://...`), liên kết `<w:hyperlink r:id="...">` bị tước bỏ hoàn toàn khi lưu file.

## 2. Nguyên nhân gốc (File & Dòng mã)

- `plugins/office-webapp/web/src/app/core/office/word-runs.ts:347-448` (`rewriteParagraphRuns`):
  - Gom toàn bộ `w:commentRangeStart`/`w:bookmarkStart` đưa lên đầu mảng `children` và đẩy mọi `w:commentRangeEnd`/`w:bookmarkEnd`/`w:commentReference` ra cuối `children`, phá vỡ vùng neo con trỏ của comment/bookmark; bỏ qua hoàn toàn wrapper `w:ins`/`w:del`.
- `plugins/office-webapp/web/src/app/core/office/track-changes.ts:238-298` (`trackWordDiffEdit`) & `113-175` (`syncParagraphModel`):
  - `trackWordDiffEdit` ghi đè `paragraph.children` (`dòng 297`) chỉ dùng `firstRPr` (`dòng 267`), xóa sạch các `w:ins`/`w:del` trước đó trong cùng đoạn, xóa `<w:hyperlink>` và mất định dạng run.
  - `syncParagraphModel` (`dòng 173`) đẩy toàn bộ run phi văn bản (ảnh/chú thích/công thức) về cuối đoạn và đánh rơi `link`, `vertAlign`, `dstrike`, `caps`, `shading`.
- `plugins/office-webapp/web/src/app/core/office/word-markup.ts:44-100` (`setAcceptedText`) & `word-spell.ts:337-344` (`applySpellSuggestion`):
  - `setAcceptedText` (`dòng 99`) gọi `replaceRangeInParagraph(undefined, paragraph, ...)`. Vì `document` là `undefined`, `rewriteParagraphRuns` (`word-runs.ts:424-428`) bỏ qua tạo `<w:hyperlink>`, làm mất link ngoài; khi đoạn có revision (`dòng 51-80`), hàm tự động accept toàn bộ revision cũ và xóa sạch mọi định dạng inline.

## 3. Các bước tái hiện

1. **Repro A (Track Changes)**: Bật Track Changes, gõ vào đoạn văn có 2 định dạng khác nhau + 1 hyperlink → kích hoạt `blur` (sinh `w:ins` thứ 1) → gõ tiếp ký tự thứ 2 ở vị trí khác trong cùng đoạn → `w:ins` thứ 1, định dạng đậm/nghiêng và hyperlink đều bị xóa mất.
2. **Repro B (Hyperlink bị xóa)**: Tạo đoạn văn có chữ `"Click here"` gắn hyperlink `https://openerp.9ms.io.vn` và 1 từ sai chính tả `"teh"`. Bấm sửa chính tả qua Spellcheck (hoặc Replace All `"teh"` → `"the"`). Lưu `.docx` và mở lại — hyperlink `https://openerp.9ms.io.vn` biến mất.

## 4. Kết quả thực tế vs. Kỳ vọng chuẩn Word 365 Web

| Hạng mục | Thực tế | Kỳ vọng chuẩn Word 365 Web |
| :--- | :--- | :--- |
| Sửa nhiều lần với Track Changes | Lần 2 ghi đè XML phá lần 1, mất style & hyperlink | Giữ từng `w:ins`/`w:del` độc lập theo vị trí, bảo toàn rPr & hyperlink |
| Sửa chính tả / Replace All | Truyền `document = undefined` làm rơi `<w:hyperlink>` và phẳng formatting | Truyền `document` thực, giữ nguyên mọi `<w:hyperlink>` và revision/format xung quanh |
| Comment / Bookmark range | Range bị kéo giãn ra cả đoạn văn | Neo chính xác đúng run/offset ban đầu |

## 5. Tiêu chí nghiệm thu (AC)

- **AC-1**: `setAcceptedText` và `applySpellSuggestion` / `replaceWordText` nhận đúng `WordDocument` để bảo toàn `<w:hyperlink>` và định dạng inline của các run không đổi.
- **AC-2**: `trackWordDiffEdit` và `syncParagraphModel` giữ nguyên định dạng run, liên kết, đối tượng inline và không xóa các node `w:ins`/`w:del` sẵn có trên các phần văn bản không bị chạm tới.
- **AC-3**: `rewriteParagraphRuns` hỗ trợ định vị lại `w:commentRangeStart/End` và `w:bookmarkStart/End` đúng vị trí run/offset thay vì ép ra đầu/cuối đoạn.
- **AC-4**: Thêm smoke tests xác nhận round-trip multi-revision, comment anchor nội đoạn và Spellcheck giữ nguyên external hyperlink.

## 6. Kết quả sửa (Developer Agent, 2026-11-27)

| AC | Cách xử lý trong mã | Bằng chứng (smoke) |
| :--- | :--- | :--- |
| AC-1 | `setAcceptedText(paragraph, value, document?)` truyền `document` xuống `replaceRangeInParagraph`; `applySpellSuggestion(document, issue, replacement)` truyền document thật | `BUG-208 spellcheck keeps external hyperlink and exact comment range end before tail text` → run `Portal` còn `link = https://openerp.9ms.io.vn` |
| AC-2 | `trackWordDiffEdit` là diff theo tiền tố/hậu tố: giữ `w:hyperlink`, `w:ins`/`w:del` cũ và rPr của run không bị chạm; chỉ bọc phần văn bản thay đổi | `BUG-208 sequential trackWordDiffEdit preserves prior w:ins and bold w:r` (2 `w:ins`, còn `w:b`) và test mới `BUG-208 trackWordDiffEdit keeps an untouched hyperlink and inserts a revision beside it` |
| AC-3 | `rewriteParagraphRuns` ghi lại vị trí `w:commentRangeStart/End`, `w:bookmarkStart/End` theo **offset ký tự** (`PRESERVED_BOUNDARY_START/END`) thay vì đẩy ra đầu/cuối đoạn; hyperlink được dựng lại từ `existingLinkAttrs` | test mới `BUG-208 mid-paragraph bookmark stays around its own run after an edit` → bookmark vẫn bọc đúng run giữa (`Alpha` … bookmark … `Beta` … bookmarkEnd … `Gamma`) |
| AC-4 | 4 test smoke phủ: multi-revision tuần tự, hyperlink qua track changes, bookmark nội đoạn, spellcheck + comment range | `npm run office:test` → **520 passed, 0 failed** |

Ghi chú: test bookmark khẳng định thêm điều quan trọng — chèn ký tự **ngay tại biên bookmark** thì ký tự mới thuộc bookmark (giống Word), nhưng bookmark **không** bị kéo ra đầu/cuối đoạn. Trạng thái `Resolved`, chờ QA xác nhận `Done`.

