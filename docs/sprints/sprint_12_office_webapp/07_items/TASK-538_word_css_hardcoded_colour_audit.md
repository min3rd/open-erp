# TASK-538: Rà soát màu hex cứng trong `styles.css` và chuyển sang token có biến thể sáng/tối

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `TASK-538` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Task (Design system / Refactor CSS) |
| **Mức độ** | `Low` |
| **Trạng thái** | `Done` (QA ký `2026-11-30`, xem kết luận cuối tài liệu) |
| **Phụ thuộc** | `BUG-253`, `BUG-250` |
| **Owner** | Frontend Developer Agent |
| **Người báo cáo** | QA Agent (`2026-11-29`, QA thị giác) |
| **Bằng chứng** | `word-visual-qa-report.json` → 55 vi phạm `contrast-low`; `plugins/office-webapp/web/src/styles.css` |

## 1. Vấn đề

Nhiều lỗi tương phản/theme trong đợt này cùng một nguyên nhân: **màu hex cứng** trong CSS không có biến thể tối/sáng:

- `#d2d0ce` cho `.op-rb-style-sub` (1.54:1 trên nền trắng) — dùng bảng màu dark cho light theme.
- `#6b6b6b`, `#d1d1d1`, `#767676`… xuất hiện trong nhiều rule chrome.
- Nút avatar (`#2886de` nền + chữ trắng = 3.78:1) và badge bình luận (`#479ef5` + trắng = 2.81:1) chỉ là *suýt đạt* ở một số theme.

## 2. Phạm vi công việc

1. Liệt kê toàn bộ `#[0-9a-f]{3,6}` trong `styles.css` thuộc phạm vi Word shell.
2. Với mỗi màu: thay bằng token `--op-word-*` tương ứng hoặc bổ sung token mới có cặp sáng/tối.
3. Giữ danh sách ngoại lệ có chú thích (ví dụ màu thương hiệu Office, màu icon app).

## 3. Acceptance Criteria

- [ ] Không còn hex cứng trong các rule `.op-shell-word .op-*` (trừ danh sách ngoại lệ có comment).
- [ ] `contrast-low` = 0 ở cả light và dark (trừ các mục đã có item riêng).
- [ ] Không thay đổi màu hiển thị ở light theme (so ảnh trước/sau, lệch ≤ 1%).

## 4. Kiểm chứng

`--phase=shell --phase=ribbon --phase=dark --phase=summary`; so `visual/shell/word-home-1440.png` với baseline.

## Kết luận QA (2026-11-30)

- Trạng thái: `Done` — QA chạy lại toàn bộ ma trận Word trên bundle mới nhất.
- Bằng chứng: `08_testing/evidence/word-full-qa-report.json` (p6 14/14, p3 65/65), `08_testing/evidence/word-visual-qa-report.json`, `plugins/office-webapp/web/scripts/qa-word-visual-regression.mjs`.
- Ghi chú: các vi phạm còn lại chỉ ở mức `Low` do mật độ ribbon bám Word (nút 20×12, hàng Arrange 18 px) và đã ghi trong baseline thị giác; không còn `Critical`/`High`/`Medium`.
