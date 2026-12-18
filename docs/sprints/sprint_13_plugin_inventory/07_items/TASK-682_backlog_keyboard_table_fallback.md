# [TASK-682] Backlog fallback bàn phím/shared table cho thao tác dòng (ý 4)

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint | TASK-682 / Backlog hạ tầng (phát hiện cùng BUG-385) |
| Severity / trạng thái | **Low** / Backlog — owner Core/shared table |
| Reporter / owner-agent | PM / Core/shared owner |
| AC / dependency | BUG-385 (click row = chi tiết, action phụ vào context menu) |

## 1. Nội dung
`app-table` row hiện chỉ hover; cần bàn phím (Enter/Space/Focus) mở chi tiết và 3-dot reachable bằng bàn phím. Đây là cải tiến shared table, ngoài scope plugin; inventory dùng context menu/3 chấm đã đúng quyết định.
