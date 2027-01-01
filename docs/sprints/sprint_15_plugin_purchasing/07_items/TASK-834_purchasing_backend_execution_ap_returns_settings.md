# [TASK-834] Backend Purchasing: GR Sync, SES, Landed Cost, 3-Way Match, AP, Returns & Starter Pack

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `TASK-834` / Task / Sprint 15 (`sprint_15_plugin_purchasing`) |
| GitHub Issue | #227 (https://github.com/min3rd/open-erp/issues/227) |
| Severity / trạng thái | **High** / **Done (`CLOSED` — PR #230 Open, Pending Owner merge)** |
| Parent / depends_on | `FEAT-89` / `TASK-832`, `TASK-833` |
| Owner / reviewer | `sdlc-developer` / `sdlc-qa` |
| Write scope | `plugins/purchasing/src/main/java/com/vn9melody/openerp/plugins/purchasing/{service,resource,event}/**` |

## 1. Mục tiêu
- Triển khai đầy đủ dịch vụ, event handlers & JAX-RS resources cho `FL08`–`FL13`, `FL15`:
  - Outbox handler `inventory.voucher.posted` (`PURCHASE_IN` + `SUPPLIER_RETURN`), `workflow.instance.completed`, `doctpl.email.sent` (idempotent).
  - `SES` (`Buyer != Acceptor`), `Landed Cost` (`BY_VALUE/BY_QUANTITY/BY_WEIGHT_VOLUME`, dồn dư `BigDecimal`).
  - `Vendor Bill` (chống trùng MST/ký hiệu/số), `3-Way Match` (5 mã kết quả), `Re-run Match`, `Variance Override`.
  - `Vendor Payments` (`BILL_PAYMENT/PREPAYMENT/REVERSAL`), offset, `AP Ledger` append-only, `AP Aging` 5 rổ, báo cáo `spend`/`price-variance`/`overdue-orders`.
  - `Purchase Return` -> `Debit Note` -> `refund-receipt`.
  - `Audit 4 tầng`, `Tenant Policies`, `SME Readiness`, `bootstrap-defaults`, `demo-data/seed` (`Công ty Minh An`, `is_demo_data=true`), `demo-data/reset` (xác nhận `XOA DEMO`, giữ 100% dữ liệu thật).
  - Document render/email endpoints qua `DocumentOutputApi`/`DocumentEmailApi`.

## 2. Tiêu chí kiểm chứng
- Mọi endpoint đúng 4 khuôn mẫu `api_standards.md`, 0 lỗi 500 trên filter/enum sai.

## 3. Bằng chứng hoàn thành (2027-01-01)
- `PurchasingExecutionAndApService`, `PurchasingStarterPackService`, `PurchasingAuditService`, `PurchasingEventHandler`, `PurchasingExecutionResource`, `PurchasingWorkspaceResource`.
- Live API QA (`results-api.json`): invalid enum -> `400 PURCHASING_INVALID_FILTER_ENUM`, readiness `wf=9`, `demo_seed` `SEEDED`, `three_way_match` `BLOCKED_BOTH`, `audit_4layer` 200, `resetDemoData` giữ nguyên NCC thật.
