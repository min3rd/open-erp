# [TASK-678] Quét định kỳ cận hạn theo ngưỡng SKU/nhóm + outbox→notification, retest AC-16

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint | TASK-678 / Sprint 13 — scope mới, task con FEAT-76 |
| Severity / trạng thái | **Medium** / **Blocked (chưa cam kết) — pending approval** — PM reconciliation 2026-12-22 (xem ghi chú cuối file) |
| Reporter / owner-agent | `sdlc-developer` + `sdlc-qa` |
| AC / dependency | `CONF-S13-003` AC-003-03 · `AC-16` (hiện Not Run) · `in-app-notification` plugin |
| Input / baseline | `InventoryPostingService.java:360-367` (chỉ phát sự kiện lúc phát phiếu, mọi lô có HSD); `ReportService.java:141-147,556-557` (hard-code 7 ngày) |

## 1. Nhiệm vụ
Thay hard-code bằng `near_expiry_days` theo SKU/nhóm hàng; job quét định kỳ (có lịch/độ trễ/audit); ghi outbox → notification có tenant context/idempotency; QA retest AC-16 end-to-end với fixture notification thật.

## 2. Ràng buộc
Không tự bật dịch vụ nặng khi không cần; không REST liên plugin; không xóa/reset DB; migration/rollback có tài liệu.

## 3. Điều kiện Done
TR canonical bản mới có bằng chứng quét định kỳ + notification thật; AC-16 từ Not Run → verdict thật; 0 Critical/High mở.

## PM reconciliation 2026-12-22 — Sprint 13 closure readiness

- **Trạng thái hiện hành:** Blocked (chưa cam kết) — pending approval. Không thuộc phạm vi cam kết Sprint 13: chờ approval `CONF-S13-003` + TASK-676; rollover pending approval, owner PM/BA, đích follow-up 6/backlog.
