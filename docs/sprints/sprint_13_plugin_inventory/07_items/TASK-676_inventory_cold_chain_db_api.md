# [TASK-676] DB/API additive cho kho lạnh, shelf-life, near_expiry_days

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint | TASK-676 / Sprint 13 — scope mới, task con FEAT-76 |
| Severity / trạng thái | **Medium** / **Blocked (chưa cam kết) — pending approval** — PM reconciliation 2026-12-22 (xem ghi chú cuối file) |
| Reporter / owner-agent | Architect → `sdlc-developer` |
| AC / dependency | `CONF-S13-003` AC-003-01/02/03 · `DES-DB-S13-002` 0.1 · `DES-API-S13-002` 0.1 · block TASK-677/678 |
| Input / baseline | `InventoryResponseDtos.java`, `InventoryResponseKey.java`, migrations `plugins/inventory/migrations/`; `ReportService.java:141-147,556-557` hard-code 7 ngày dù config có `near_expiry_days` |

## 1. Nhiệm vụ
Migration có tài liệu (không DDL runtime) thêm/storage class + temperature range cho warehouse, shelf-life days + best-before flag + near_expiry_days override cho SKU; DTO/ResponseKey additive; giữ DES-API 0.4 contract, 4 templates, UPPER_SNAKE_CASE, typed DTO, tenant/permission, pageThrough.

## 2. Ràng buộc
Chưa duyệt AC thì không code; Entity Registry đăng ký entity mới; RLS tenant; 0 SQL string/REST liên plugin; JUnit/RestAssured trên PG/Redis thật.

## 3. Điều kiện Done
QA xác nhận contract additive không hồi quy 4 template, audit/migration/rollback được ghi; verdict thật trong TR canonical.

## PM reconciliation 2026-12-22 — Sprint 13 closure readiness

- **Trạng thái hiện hành:** Blocked (chưa cam kết) — pending approval. Không thuộc phạm vi cam kết Sprint 13: chờ approval `CONF-S13-003` (chưa duyệt); rollover pending approval, owner PM/BA, đích follow-up 6/backlog.
