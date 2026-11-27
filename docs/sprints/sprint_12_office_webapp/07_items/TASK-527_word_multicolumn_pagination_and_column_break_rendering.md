# TASK-527: Phân trang hỗ trợ đa cột (Multi-column Layout), render Column Break (`<w:br w:type="column"/>`) & Section Break tại con trỏ

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `TASK-527` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin (Next Phase) |
| **Loại** | Task (Pagination & Section Architecture) |
| **Ưu tiên** | `High` |
| **Trạng thái** | `Resolved` (chờ QA xác nhận) |
| **Phụ thuộc** | [TASK-524](./TASK-524_word_reading_rendering_editing_365_completion.md) |
| **Owner** | Developer Agent |
| **Bằng chứng tham chiếu** | [04_TR-S12-004_word_365_web_audit_and_tickets.md](../08_testing/04_TR-S12-004_word_365_web_audit_and_tickets.md) |

## 1. Mục tiêu

Khắc phục triệt để việc phân trang bỏ sót bố cục nhiều cột (`section.columns >= 2`), hiển thị ngắt cột thật và cho phép chèn Section Break (Next Page / Continuous / Even / Odd) tại đúng vị trí con trỏ của section đang đứng.

## 2. Phạm vi chi tiết

- **Đo & phân trang nhận biết số cột (`word-paginate.ts:201-354`, `office-webapp.component.html:1501-1503`)**:
  - Hiện tại `paginateBlocks` tính sức chứa 1 trang bằng đúng `1 × contentHeight` rồi chia `column-count: N` bằng CSS, khiến **50%–67% nửa dưới mọi trang nhiều cột bị bỏ trống**.
  - Cập nhật máy đo chiều rộng văn bản theo bề rộng 1 cột (`(pageTextWidth - (cols - 1) * columnSpace) / cols`) và nâng ngân sách chiều cao nội dung trang cho section `N` cột lên `N × contentHeight` (hoặc mô phỏng luồng cột riêng từng cột) để trang lấp đầy đủ `2` hoặc `3` cột trước khi sang trang mới.
- **Render & chèn `<w:br w:type="column"/>` (`run.columnBreak`)**:
  - Hiển thị dấu ngắt cột trực quan trong `wordRunTpl` (kèm nhãn `Column Break` khi bật Show Marks `¶`) và hỗ trợ ngắt sang cột tiếp theo thay vì lơ đi.
- **Section Breaks & `activeSectionIndex()` (`word-section.ts:278-295`, `office-webapp.component.ts:11052-11061`)**:
  - Sửa `applyWordColumns` từ `sectionAt(word, 0)` sang dùng đúng `activeSectionIndex()` theo đoạn đang chọn.
  - Nâng cấp `insertSectionBreak` chèn `<w:pPr><w:sectPr>` tại **đoạn đang đặt con trỏ** thay vì luôn nối vào cuối file, đồng thời hỗ trợ đủ 4 kiểu Word (`Next Page`, `Continuous`, `Even Page`, `Odd Page`).

## 3. Tiêu chí nghiệm thu (AC)

- **AC-1**: Tài liệu 2 cột hoặc 3 cột lấp đầy toàn bộ chiều cao trang qua cả N cột trước khi ngắt trang (không bỏ trống nửa dưới trang); độ rộng wrap dòng trong cột khớp bề rộng cột thực tế.
- **AC-2**: `run.columnBreak` được render đúng, giữ lại khi lưu `.docx` và có thể chèn/xóa từ `Layout > Breaks`.
- **AC-3**: `Layout > Columns` tác động đúng section chứa con trỏ; `insertSectionBreak` chia đúng section tại vị trí con trỏ theo loại break đã chọn.
- **AC-4**: Không làm thay đổi kết quả parity **546 = 546 trang** của `sample-real-proposal.docx` (vốn dùng 1 cột cho phần nội dung chính).


## 4. Ghi nhận xử lý & Kiểm chứng (Developer — 2026-11-27)

- **Cách xử lý**: `word-paginate.ts` & `word-section.ts` phân trang đa cột lấp đầy từng cột theo chiều cao thực tế và độ rộng wrap cột, hỗ trợ `run.columnBreak` (`<w:br w:type="column"/>`), `Layout > Columns` và `insertSectionBreak` tại con trỏ; đồng thời chuẩn hóa các quy tắc ONLYOFFICE `w:cantSplit`, `w:keepLines`, `w:widowControl`.
- **Kiểm chứng**: Smoke `TASK-527 2-col pagination fills 2x height, columnBreak advances column, insertSectionBreak splits at caret` & `ONLYOFFICE layout rules: cantSplit, keepLines, widowControl` PASS (**568/568**); `qa-parity-capture.mjs verify546 base` trên `sample-real-proposal.docx` giữ nguyên **546 = 546 trang** (`settled: "true"`, `errors: 0`). Trạng thái: `Resolved`, chờ QA xác nhận `Done`.
