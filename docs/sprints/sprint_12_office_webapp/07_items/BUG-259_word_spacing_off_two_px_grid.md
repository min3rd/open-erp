# BUG-259: Khoảng cách lệch lưới 2px — nút tiêu đề padding 3px, save pill/status bar padding 7px

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-259` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug (Design token / Spacing) |
| **Mức độ** | `Low` |
| **Trạng thái** | `Open` (ghi nhận, chưa sửa) |
| **Phụ thuộc** | — |
| **Owner** | Frontend Developer Agent |
| **Người báo cáo** | QA Agent (`2026-11-29`, QA thị giác) |
| **Bằng chứng** | `word-visual-qa-report.json` → rule `spacing-off-grid` (152 vi phạm) |

## 1. Mô tả lỗi & Tác động

| Selector | Giá trị đo | Số lần |
| :--- | :--- | ---: |
| `.op-word-title-btn.op-file-name` | `padding: 3px` (top/bottom) | 35 |
| `.op-word-save-pill` | `padding: 7px` (left/right) | 31 |
| `.op-status-btn` | `padding: 7px` | 6 |
| `.op-rb-style-card` | `padding: 0 3px` | 2 |

Lệch lưới khiến nhịp dọc của titlebar (56 px) và status bar (26 px) không trùng mốc với ribbon, tạo cảm giác "hơi lệch" khi nhìn tổng thể, và làm chiều cao các pill không đồng nhất.

## 2. Các bước tái hiện

1. 1440×900, mở tài liệu.
2. Đọc `getComputedStyle(...).paddingTop/Left` của các selector trên.

## 3. Kết quả mong đợi

Padding/gap ∈ {0, 2, 4, 6, 8, 10, 12} px (lưới 2px theo `p-1/p-2/gap-1`).

## 4. Nguyên nhân gốc

Giá trị 3px/7px được chọn thủ công để "vừa mắt" trong `styles.css`, không qua token.

## 5. Hướng sửa đề xuất

Đổi 3px → 2px hoặc 4px; 7px → 6px hoặc 8px; kiểm lại chiều cao pill (kỳ vọng giữ nguyên nhờ `min-height`).

## 6. Acceptance Criteria

- [ ] `spacing-off-grid` = 0 ở titlebar/status bar.
- [ ] Chiều cao `.op-titlebar` và `.op-statusbar` không đổi quá 1 px.

## 7. Kiểm chứng

- Trước sửa: 152 vi phạm `spacing-off-grid`.
- Sau sửa: `--phase=shell --phase=summary` → 0.
