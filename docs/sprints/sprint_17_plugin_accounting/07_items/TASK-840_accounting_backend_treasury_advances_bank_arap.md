# [TASK-840] Accounting Backend Treasury, Advances, Bank Recon, FX & AR/AP (`FL01`–`FL05`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `TASK-840` / Task / Sprint 17 (`sprint_17_plugin_accounting`) |
| GitHub Issue | #237 (https://github.com/min3rd/open-erp/issues/237) |
| Severity / trạng thái | **High** / **Done** |
| Parent / depends_on | `FEAT-90` / `TASK-839` |
| Owner / reviewer | `sdlc-developer` / `sdlc-qa` |
| Write scope | `plugins/accounting/src/main/java/com/vn9melody/openerp/plugins/accounting/service/{AccountingSetupAndTreasuryService,AccountingBankAndArApService}.java`, `resource/{AccountingWorkspaceResource,AccountingTreasuryResource,AccountingBankArApResource}.java` |

## 1. Mục tiêu
- Triển khai `FL01`–`FL03`: Overview CFO Cockpit 5 chỉ số, Dual-Mode upgrade (chặn downgrade `409`), COA `Maker-Checker`, Quỹ/TK Ngân hàng (`VietQR` BIN) khóa `SELECT FOR UPDATE`, Kỳ kế toán & mở khóa `HARD_LOCK`, Số dư đầu kỳ cân bằng, Đề nghị Thu/Chi & Phiếu Thu/Chi/UNC 2 bước (`APPROVED` -> `Committed`, `EXECUTED` -> `Physical` + `4-Eyes` + `Storno`), Chuyển quỹ nội bộ, Tạm ứng `141` & Hoàn ứng `GRID` 3 nhánh.
- Triển khai `FL04`–`FL05`: Import sao kê chống trùng `tx_hash`, Split-View gợi ý & khớp 1-1/1-N, Quy tắc tạo nhanh phí/lãi NH, Chênh lệch tỷ giá `515/635` & đánh giá lại cuối kỳ `413`, Công nợ `AR/AP` tuổi nợ 5 rổ, gạch nợ, ứng trước, Bù trừ 2 chiều (`AR-AP Offset`), `AP Payment Run` & xuất bảng kê UNC.

## 2. Tiêu chí kiểm chứng
- Concurrency test `SELECT FOR UPDATE` chống âm quỹ; `SoD` test (`userId != employeeId`); `tx_hash` dedup test; `Offset <= min(AR, AP)`.

## Kết quả nghiệm thu
- Trạng thái cuối: **Done** (2027-01-02).
- Kiểm chứng: [TR-S17-001](../08_testing/01_TR-S17-001_accounting_acceptance.md) (v1.1 PASS — `AccountingIntegrationTest` 4/4 PG16+Redis7, Arch/Registry 12/12, API 52/52, Browser R2 34/34) & [REV-S17-002](../09_review/02_REV-S17-002_independent_review.md) (0 Critical / 0 High mở).
