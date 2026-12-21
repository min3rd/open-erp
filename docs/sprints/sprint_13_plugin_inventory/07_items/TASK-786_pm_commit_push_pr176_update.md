# [TASK-786] PM — Commit, push nhánh và cập nhật PR #176 theo chỉ thị Chủ dự án

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-786 / Task PM (delivery) / Sprint 13 — follow-up 2026-12-21 |
| Severity / trạng thái | **High** (yêu cầu trực tiếp Chủ dự án) / **In Progress — chờ commit/push/PR theo chỉ thị Owner-directed; cập nhật Done + SHA sau push (docs commit)** |
| Owner/agent / reviewer | `sdlc-pm` / nghiệm thu khách hàng/reviewer độc lập Pending |
| Cập nhật / input version | 2026-12-21 / [READ-S13-001](../00_READING_GUIDE.md) 3.3 |
| depends_on / blocks / parent | depends: `BUG-781`, `TASK-784`, `TASK-785` · parent: [FEAT-86](./FEAT-86_inventory_feedback_2026_12_19_rework5.md) |

## 1. Phạm vi

- Rà `git status --porcelain` + secret scan trước commit; commit toàn bộ thay đổi hợp lệ (Rework 5 + FIX1 + footer fix + TR 8.2 + rule/template + items/reading guide/REV + guides/evidence) với message rõ ràng và trailer `Co-Authored-By: Claude Code <noreply@anthropic.com>`.
- Push `feat/sprint-13-rework4-inventory` lên `origin` (không force-push, không rewrite lịch sử, không in secret).
- Cập nhật PR **#176** `https://github.com/min3rd/open-erp/pull/176` (title/body) qua GitHub REST API từ token `git credential fill` (không log token); body kết thúc `🤖 Generated with [Claude Code](https://claude.com/claude-code)`.
- Commit docs bổ sung ghi commit SHA + push + PR update nếu làm theo tiền lệ; kiểm chứng `git ls-remote` khớp HEAD local và API PR head sha/title/body đã đổi.

## 2. Acceptance Criteria

- Working tree sạch sau các commit (trừ ignore `.tmp`/node_modules/target/dist); không có secret ngoài ngoại lệ Owner-directed §17/§0.
- Remote branch head = local HEAD; PR #176 title/body mới phản ánh Rework 5 + FIX1 + follow-up TR 8.2/footer/rule QA; kết quả push/PR ghi trong REV-S13-007 và báo cáo cuối.

## 3. Trạng thái thực hiện

- **Chuẩn bị xong (2026-12-21):** secret scan 0 secret mới ngoài ngoại lệ Owner-directed `TR-S13-001` §0/§17; `git status` rà toàn bộ thay đổi hợp lệ (Rework 5 + FIX1 + follow-up + docs/evidence/guide); sẵn sàng `git add -A`, commit, push nhánh `feat/sprint-13-rework4-inventory`, PATCH GitHub REST API PR #176 (title/body, không in token), kiểm chứng `git ls-remote` + API PR head sha/title/body, rồi commit docs ghi delivery. Kết quả thật ghi tại `REV-S13-007` §6 và cập nhật item này sau push.
