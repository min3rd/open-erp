# [TASK-838] Accounting Cross-Module In-Process Contracts & Outbox Handlers

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `TASK-838` / Task / Sprint 17 (`sprint_17_plugin_accounting`) |
| GitHub Issue | #235 (https://github.com/min3rd/open-erp/issues/235) |
| Severity / trạng thái | **High** / **Done** |
| Parent / depends_on | `FEAT-90` / `TASK-837` |
| Owner / reviewer | `sdlc-developer` / `sdlc-qa` |
| Write scope | `plugins/form/src/main/java/com/vn9melody/openerp/plugins/form/api/FormDefinitionQueryApiImpl.java`, `plugins/workflow/src/main/java/com/vn9melody/openerp/plugins/workflow/api/WorkflowAccountingDefinitions.java`, `plugins/accounting/src/main/java/com/vn9melody/openerp/plugins/accounting/event/AccountingOutboxEventHandler.java` |

## 1. Mục tiêu
- Bổ sung 8 entity type `ACC_*` (`ACC_PAYMENT_REQUEST`, `ACC_CASH_RECEIPT`, `ACC_CASH_PAYMENT`, `ACC_BANK_ORDER`, `ACC_EMPLOYEE_ADVANCE`, `ACC_EXPENSE_CLAIM`, `ACC_MANUAL_JOURNAL`, `ACC_FIXED_ASSET`) cùng `system_locked_fields` vào `FormDefinitionQueryApiImpl`.
- Bổ sung `WorkflowAccountingDefinitions` (10 keys `accounting.*` trạng thái chuẩn theo `ANL-S17-001` Phụ lục C).
- Triển khai `AccountingOutboxEventHandler` xử lý sự kiện liên module idempotent qua `acc_inbox_events`.

## 2. Tiêu chí kiểm chứng
- `ModuleBoundaryArchitectureTest` allowlist reference-specific sạch 100% (chỉ `api/` công bố).
- Idempotency test: gửi lặp cùng `event_id` không sinh bút toán đúp.

## Kết quả nghiệm thu
- Trạng thái cuối: **Done** (2027-01-02).
- Kiểm chứng: [TR-S17-001](../08_testing/01_TR-S17-001_accounting_acceptance.md) (v1.1 PASS — `AccountingIntegrationTest` 4/4 PG16+Redis7, Arch/Registry 12/12, API 52/52, Browser R2 34/34) & [REV-S17-002](../09_review/02_REV-S17-002_independent_review.md) (0 Critical / 0 High mở).
