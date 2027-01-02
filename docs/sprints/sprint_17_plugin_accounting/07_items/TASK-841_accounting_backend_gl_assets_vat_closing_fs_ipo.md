# [TASK-841] Accounting Backend GL, Assets, VAT, Closing, FS Dossier & IPO/TT202/TT96/IFRS (`FL06`–`FL14`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `TASK-841` / Task / Sprint 17 (`sprint_17_plugin_accounting`) |
| GitHub Issue | #238 (https://github.com/min3rd/open-erp/issues/238) |
| Severity / trạng thái | **High** / **Done** |
| Parent / depends_on | `FEAT-90` / `TASK-839`, `TASK-840` |
| Owner / reviewer | `sdlc-developer` / `sdlc-qa` |
| Write scope | `plugins/accounting/src/main/java/com/vn9melody/openerp/plugins/accounting/service/{AccountingGlAssetVatClosingService,AccountingFsAndIpoService}.java`, `resource/{AccountingGlTaxResource,AccountingFsIpoResource}.java` |

## 1. Mục tiêu
- Triển khai `FL06`–`FL09`: `Auto-Posting Matrix` (`Maker-Checker`) & `acc_inbox_events` retry, Bút toán tổng hợp (`SUM debit == SUM credit`, `Storno`), Sổ cái/CĐPS/P&L đa chiều, Kết chuyển giá thành `154`, TSCĐ/`242` + Sự kiện + Khấu hao lô chống đúp, Thuế GTGT chống trùng + Bảng kê + Khấu trừ `3331/1331`, Đóng sổ 8 bước + Dự phòng `229/352` (`TT48`) + Thuế TNDN/Hoãn lại `243/347` + Kết chuyển `911`.
- Triển khai `FL10`–`FL14`: Hồ sơ BCTC (`B01` ngắn/dài hạn, `B02` + EPS, `B03` Trực tiếp & Gián tiếp khớp tiền `B01`, 30+ biểu `B09`, duyệt 3 cấp, `AJE/RJE` + Trước vs Sau kiểm toán), Vốn cổ phần/`ESOP`/`419`/`Basic & Diluted EPS (VAS 30)`, `RPT (VAS 26)` + Nghị quyết HĐQT + thù lao, Hợp nhất `TT202` + `NCI` & `VAS 28`, `CBTT TT96` (`>=10% YoY`, `Lãi<->Lỗ`, `>=5% Sau KT`), Vốn IPO, `VAS <-> IFRS`, Audit 4 tầng, Form Schema & Doc Output fail-closed `400`/`404`.

## 2. Tiêu chí kiểm chứng
- Kiểm định toán học `BigDecimal` cho `B01 == 0`, `B03 Direct == Indirect`, `EPS`, `TT96`, `RPT` block `409`, `VAT` dup `409`, `HARD_LOCK` block `409`, Doc Output `400`/`404`.

## Kết quả nghiệm thu
- Trạng thái cuối: **Done** (2027-01-02).
- Kiểm chứng: [TR-S17-001](../08_testing/01_TR-S17-001_accounting_acceptance.md) (v1.1 PASS — `AccountingIntegrationTest` 4/4 PG16+Redis7, Arch/Registry 12/12, API 52/52, Browser R2 34/34) & [REV-S17-002](../09_review/02_REV-S17-002_independent_review.md) (0 Critical / 0 High mở).
