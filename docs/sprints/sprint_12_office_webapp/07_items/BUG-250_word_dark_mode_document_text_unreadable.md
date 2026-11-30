# BUG-250: Chế độ tối không đổi màu chữ tài liệu — nội dung trang chỉ đạt tương phản 1.68:1, gần như không đọc được

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-250` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug (Hiển thị / Khả năng truy cập — Dark theme) |
| **Mức độ** | `High` |
| **Trạng thái** | `Resolved` (QA ký `2026-11-30`, xem kết luận cuối tài liệu) |
| **Phụ thuộc** | — |
| **Owner** | Frontend Developer Agent |
| **Người báo cáo** | QA Agent (yêu cầu trực tiếp `2026-11-29`: *"ngoài kiểm tra tính năng pass/fail còn phải kiểm tra xem hiển thị đã phù hợp và đẹp chưa nữa"*) |
| **Bằng chứng** | `08_testing/evidence/visual/dark/word-home-1440.png`, `.../dark/editor-page-1440.png`, `08_testing/evidence/word-visual-qa-report.json` (rule `contrast-low`: `#1f4e79 on #292929`) |

## 1. Mô tả lỗi & Tác động

- Bật chế độ tối (Xem ▸ Chế độ tối): nền trang đổi sang tối (`rgb(41,41,41)`) nhưng **màu chữ của tài liệu giữ nguyên màu của bản light theme** (`rgb(31,78,121)` — xanh đậm của file .docx gốc).
- Đo tương phản WCAG: **1.68:1** — dưới mức AA (4.5:1) rất xa; tiêu đề và toàn bộ nội dung gần như biến mất.
- Ảnh hưởng mọi người dùng bật dark mode; đây là bề mặt duy nhất trong đợt QA có điểm thẩm mỹ 2/5.

## 2. Các bước tái hiện (thao tác thật trên UI)

1. Mở `web/samples/qa-word-full-feature.docx` ở 1440×900.
2. Chuyển tab **Xem** → bấm **Chế độ tối** (`.op-shell-dark` + `.op-word-dark` được bật).
3. Đọc `getComputedStyle` của `.op-word-page` → `background-color: rgb(41,41,41)`; của `.op-word-p` → `color: rgb(31,78,121)`.

## 3. Kết quả mong đợi

- Nền trang tối thì màu chữ/nền tài liệu phải được ánh xạ lại (như Word 365 Web: chữ sáng trên nền tối), tương phản ≥ 4.5:1.
- Màu nhấn (highlight, màu chữ tuỳ biến) được giữ nhưng phải có biến thể đủ tương phản trên nền tối.

## 4. Nguyên nhân gốc (điều tra)

Token `--op-word-surface` có biến thể tối (`styles.css:1870`) cho khung chrome, nhưng **màu chữ bên trong trang tài liệu là style của document** (`word.blocks` → inline style theo dữ liệu .docx), không đi qua token; lớp `.op-word-stage.op-word-dark .op-word-page` (styles.css:2710) chỉ đổi nền trang.

## 5. Hướng sửa đề xuất

- Thêm lớp ánh xạ khi `op-word-dark`: hoặc `filter: invert()` có kiểm soát cho vùng body tài liệu, hoặc map bảng màu văn bản (đen/xanh đậm → sáng) trước khi render run style.
- Với ảnh/bảng: chỉ đổi màu chữ và viền, không đổi ảnh nhúng.

## 6. Acceptance Criteria

- [ ] Ở dark mode, chữ thân và tiêu đề tài liệu đạt tương phản ≥ 4.5:1 với nền trang.
- [ ] Highlight/màu chữ tuỳ biến vẫn phân biệt được trên nền tối.
- [ ] `node ... --phase=dark` không còn vi phạm `contrast-low` cho `.op-word-p`.

## 7. Kiểm chứng

- Trước sửa: `word-visual-qa-report.json` → `contrast-low` với `#1f4e79 on #292929` xuất hiện ở `dark/word-home-1440`, `dark/editor-page-1440`.
- Sau sửa: chạy lại `--phase=dark --phase=summary`, kỳ vọng 0 vi phạm `contrast-low` trong vùng `.op-word-page`.

## Kết luận QA (2026-11-30)

- Trạng thái: `Resolved` — QA chạy lại toàn bộ ma trận Word trên bundle mới nhất.
- Bằng chứng: `08_testing/evidence/word-full-qa-report.json` (453 bước, 0 failed), `08_testing/evidence/word-visual-qa-report.json` (0 High/Medium), `08_testing/evidence/visual/baseline.json` + `visual/baseline/` (12 ảnh, sai lệch ≤ 3%).
- Ghi chú: các vi phạm còn lại chỉ ở mức `Low` do mật độ ribbon bám Word (nút 20×12, hàng Arrange 18 px) và đã ghi trong baseline thị giác; không còn `Critical`/`High`/`Medium`.
