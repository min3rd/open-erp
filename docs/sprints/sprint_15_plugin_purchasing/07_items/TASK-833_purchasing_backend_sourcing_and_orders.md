# [TASK-833] Backend Purchasing: Supplier 360, AVL, Budgets, PR, RFQ/BAFO, Blanket & PO

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `TASK-833` / Task / Sprint 15 (`sprint_15_plugin_purchasing`) |
| GitHub Issue | #226 (https://github.com/min3rd/open-erp/issues/226) |
| Severity / trạng thái | **High** / **Done (`CLOSED` — PR #230 Open, Pending Owner merge)** |
| Parent / depends_on | `FEAT-89` / `TASK-832` |
| Owner / reviewer | `sdlc-developer` / `sdlc-qa` |
| Write scope | `plugins/purchasing/src/main/java/com/vn9melody/openerp/plugins/purchasing/{service,resource}/**` |

## 1. Mục tiêu
- Triển khai đầy đủ dịch vụ & JAX-RS resources cho `FL01`–`FL07`:
  - `Supplier 360`, chống trùng MST, `Maker-Checker` đổi STK/MST/gỡ `Blacklist`, liên hệ, hồ sơ pháp lý `KYC` & cảnh báo hạn 30 ngày.
  - `AVL`, bảng giá bậc số lượng chống chồng lấn, `Scorecard` tự động (`A/B/C/D`).
  - `Department Budgets` (`SELECT ... FOR UPDATE`), `pur_budget_ledger` append-only.
  - `PR` từ 3 nguồn (Phòng ban, `inventory` dưới `Min`, `crm` `Back-to-Back`), gộp `PR`, `pur_po_pr_allocations`.
  - `RFQ`, gửi email hàng loạt tách biệt từng NCC, nhập báo giá quy đổi `Base UoM`, Ma trận so sánh `Split Award`, `BAFO` vòng 2.
  - `Blanket Orders` (`SELECT ... FOR UPDATE`) & `Release PO`, `Standard PO`, `Change Order`, `Close Short`, lịch giao nhiều đợt.

## 2. Tiêu chí kiểm chứng
- 4 khuôn mẫu `api_standards.md`, DTO `record`, `BigDecimal`, `PurSodGuard` chuẩn `userId`, `403 MODULE_DISABLED_FOR_TENANT`.

## 3. Bằng chứng hoàn thành (2027-01-01)
- `PurchasingSupplierService`, `PurchasingBudgetAndPrService`, `PurchasingRfqAndOrderService`, `PurchasingSupplierResource`, `PurchasingSourcingResource`, `PurchasingModuleGuardFilter`.
- `PurchasingIntegrationTest` trên PG16 + Redis 7 thật (tax dedup 409, bank hold 409, `SELECT FOR UPDATE` concurrency 5 luồng -> 1 OK / 4 rejected 409).
- Live API QA (`results-api.json`): 31/31 PASS.
