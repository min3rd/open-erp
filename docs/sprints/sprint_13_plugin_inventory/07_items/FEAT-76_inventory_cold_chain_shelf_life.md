# [FEAT-76] Kho lạnh / shelf-life / cảnh báo hết hạn theo nhu cầu doanh nghiệp

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint | FEAT-76 / Sprint 13 — scope MỚI 2026-12-16 (ý 5) |
| Severity / trạng thái | **Medium (chưa cam kết)** / **Blocked (chưa cam kết) — pending approval** — PM reconciliation 2026-12-22 (xem ghi chú cuối file) |
| Reporter / owner-agent | Yêu cầu trực tiếp người dùng 2026-12-16 / BA → Architect → Developer → QA |
| AC / dependency | `CONF-S13-003` 1.0 (Draft, approval Pending) AC-003-01..03 · `DES-DB-S13-002` 0.1 / `DES-API-S13-002` 0.1 (Draft/Proposed) · task con TASK-676/677/678 |
| Đầu vào | `ANL-S13-001` dòng 319 (ý tưởng duy nhất); TR 4.7 (`AC-16` Not Run, dòng 80/2448); `InventoryPostingService.java:360-367`; `ReportService.java:141-147,556-557` |

## 1. Phạm vi đề xuất (chưa được duyệt)
(a) Thuộc tính kho `ambient/chilled/frozen` + khoảng nhiệt độ, cảnh báo khi nhận/nhập vượt ngưỡng. (b) Shelf-life theo SKU/nhóm hàng, tự derive HSD từ `mfg_date`, phân biệt best-before vs expiry cứng, hiển thị số ngày còn lại. (c) Ngưỡng `near_expiry_days` theo SKU/nhóm hàng + quét định kỳ, outbox→notification, nghiệm thu lại AC-16.

## 2. Ràng buộc gate
Thiết kế có thể viết Draft/Proposed; **KHÔNG code** khi chưa có approval khách hàng. Không dùng AC-22 form động làm chỗ chứa tạm. Không DDL runtime; migration có tài liệu; tenant/RLS; Entity Registry; 4 response templates; 0 REST liên plugin.

## 3. Task con
`TASK-676` DB/API additive · `TASK-677` UI thuộc tính/hiển thị · `TASK-678` quét định kỳ + outbox/notification + retest AC-16.

## 4. Điều kiện Done
CONF-S13-003 được khách hàng duyệt → DES sang Reviewed → code → QA trong TR canonical bản mới (không TR thứ hai) → PM gate. Không tự ký.

## PM reconciliation 2026-12-22 — Sprint 13 closure readiness

- **Trạng thái hiện hành:** Blocked (chưa cam kết) — pending approval. Không thuộc phạm vi cam kết Sprint 13: `CONF-S13-003` 1.0 chưa được Chủ dự án/khách hàng phê duyệt; giữ nguyên Blocked (không mở khoá kho lạnh/shelf-life). Rollover: pending approval; owner PM/BA; đích follow-up 6/backlog khi có approval.
