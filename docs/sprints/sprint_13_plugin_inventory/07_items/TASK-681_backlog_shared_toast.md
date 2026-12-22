# [TASK-681] Backlog component toast dùng chung (ý 2)

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint | TASK-681 / Backlog hạ tầng (phát hiện cùng ý 2) |
| Severity / trạng thái | **Low** / **Backlog (Low) — rollover** — PM reconciliation 2026-12-22 (xem ghi chú cuối file) |
| Reporter / owner-agent | PM / Core/shared owner |
| AC / dependency | Không thuộc AC-27 (đã Pass với toast plugin-owned); tham chiếu `src/frontend/shared/components/index.ts:1-45` (không có toast canonical) |

## 1. Nội dung
Các plugin hiện tự làm banner/toast (attendance/document-template còn thiếu ID/role/i18n); in-app-notification là notification center persistent, không phải toast. Cần đánh giá component `app-toast` dùng chung (type/i18n/auto-hide/ID/stack/safe-area), impact Web+Mobile. **Không** gộp inventory vào đó trong đợt này (quyết định PM: giữ plugin-owned).

## PM reconciliation 2026-12-22 — Sprint 13 closure readiness

- **Trạng thái hiện hành:** Backlog (Low) — rollover. Rollover Sprint 13 review: owner Core/shared toast; đích backlog follow-up 6/backlog; không thuộc phạm vi cam kết Sprint 13.
