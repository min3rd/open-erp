# TASK-536: Thay các chuỗi dài trong status bar/subtitle bằng icon + tooltip i18n

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `TASK-536` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Task (Chuẩn hoá UI — High-density Tooltip) |
| **Mức độ** | `Low` |
| **Trạng thái** | `Done` (QA ký `2026-11-30`, xem kết luận cuối tài liệu) |
| **Phụ thuộc** | — |
| **Owner** | Frontend Developer Agent |
| **Người báo cáo** | QA Agent (`2026-11-29`, QA thị giác) |
| **Bằng chứng** | `08_testing/evidence/visual/shell/statusbar-1440.png`, `.../states/start-screen-1440.png` |

## 1. Mô tả & Tác động

Quy chuẩn §6 yêu cầu ưu tiên icon ngữ nghĩa + tooltip thay vì chuỗi mô tả dài. Hiện có:

- Status bar: **"Khả năng truy cập: 2 vấn đề"** (chuỗi dài chiếm ~180 px, đẩy các mục khác); nên là icon `accessibility` + badge số + tooltip.
- Start screen: subtitle liệt kê 11 phần mở rộng tệp.
- Status bar mobile: mục ngôn ngữ "Tiếng Việt" chiếm chỗ khi đã có switcher ở titlebar.

Trên 1024 px các chuỗi này làm thanh trạng thái chật, buộc phải bỏ bớt thông tin.

## 2. Phạm vi công việc

1. Status bar: `accessibility` → icon + số + `title`/tooltip (đã i18n).
2. Start screen: chuyển danh sách định dạng vào tooltip của nút "Mở tệp từ máy".
3. Mobile: ẩn mục ngôn ngữ khỏi status bar (đã có switcher), giữ zoom.

## 3. Acceptance Criteria

- [ ] Không còn chuỗi > 24 ký tự trong status bar ở 1024/1440/390.
- [ ] Mọi tooltip mới đi qua `TranslatePipe`/`TranslateDirective` (100% i18n, zero-emoji).
- [ ] Không mất thông tin: nội dung vẫn đọc được qua tooltip.

## 4. Kiểm chứng

`--phase=shell --phase=states --phase=mobile`; ảnh `shell/statusbar-1440.png` sau sửa không còn chuỗi dài.

## Kết luận QA (2026-11-30)

- Trạng thái: `Done` — QA chạy lại toàn bộ ma trận Word trên bundle mới nhất.
- Bằng chứng: `08_testing/evidence/word-full-qa-report.json` (p6 14/14, p3 65/65), `08_testing/evidence/word-visual-qa-report.json`, `plugins/office-webapp/web/scripts/qa-word-visual-regression.mjs`.
- Ghi chú: các vi phạm còn lại chỉ ở mức `Low` do mật độ ribbon bám Word (nút 20×12, hàng Arrange 18 px) và đã ghi trong baseline thị giác; không còn `Critical`/`High`/`Medium`.
