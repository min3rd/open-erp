# [ANL-S17-001] Phân Tích Nghiệp Vụ Chi Tiết Theo Từng Thao Tác — Thu Chi, Ngân Quỹ & Kế Toán Doanh Nghiệp (`accounting`)

> **Điểm Review 1 của Chủ dự án / Khách hàng:** Tài liệu này được chuẩn hóa theo [BA_ANALYSIS_TEMPLATE.md](../../../system/templates/BA_ANALYSIS_TEMPLATE.md) và là **một trong hai điểm review trọng tâm** (cùng [DES-UI-S17-001](../06_designs/ui/01_DES-UI-S17-001_accounting_ui_ux.md) — **Điểm Review 2**). Toàn bộ **16 luồng (`FL01`–`FL16`) / 80 thao tác (`FL01-S01`..`FL16-S04`)** được đặc tả đủ 8 cột kèm công thức tính toán (§1.5) và **4 Phụ lục Gói Khởi tạo DN nhỏ (SME Starter & Test Pack)**.

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `ANL-S17-001` / Phân tích nghiệp vụ (BA — Điểm Review 1) / Sprint 17 (`sprint_17_plugin_accounting`) |
| Trạng thái / phiên bản / cập nhật | In Review — Pending Owner Review (Self-reviewed) / `1.0` / `2026-12-28` |
| Owner / reviewer | `sdlc-ba` (PM thực hiện tuần tự theo vai trò) / Self-reviewed; Pending Owner Review |
| Đầu vào | [RAW-S17-001](../01_raw_notes/01_RAW-S17-001_accounting_finance_requirements.md) (v0.3), [BENCH-S17-001](../03_benchmarks/01_BENCH-S17-001_accounting_finance_benchmarks.md) (v0.2), [CONF-S17-001](../04_confirmation/01_CONF-S17-001_sprint_17_scope_and_ac.md) (v1.0 APPROVED + Delta v1.1 Pending) |
| Đọc trước / đọc tiếp | Đọc trước: [00_READING_GUIDE.md](../00_READING_GUIDE.md) -> [RAW-S17-001](../01_raw_notes/01_RAW-S17-001_accounting_finance_requirements.md) / Đọc tiếp: [CONF-S17-001](../04_confirmation/01_CONF-S17-001_sprint_17_scope_and_ac.md) -> [DES-UI-S17-001](../06_designs/ui/01_DES-UI-S17-001_accounting_ui_ux.md) (Điểm Review 2) |

---

## 1. Bối Cảnh, Phạm Vi, Vai Trò, Mô Hình Trạng Thái & Công Thức Nghiệp Vụ

### 1.1. Bối Cảnh, 5 Hình Thái Doanh Nghiệp & Mô Hình Dual-Mode
Module **`accounting` (Module #13 in-process trong Modular Monolith SME theo `ADR-S22-001` 1.0)** đóng vai trò **Trung tâm Thu - Chi Ngân quỹ, Kiểm soát Công nợ & Sổ cái Hợp nhất** khép kín dòng tiền `O2C`, `P2P`, `Payroll-to-Bank`, `Acquire-to-Retire` và `Record-to-Report` cho 5 hình thái doanh nghiệp Việt Nam:
1. **Thương mại & Phân phối:** tốc độ thu/chi cao qua tiền mặt, chuyển khoản, `VietQR`, đối soát `AR/AP` theo hóa đơn, chiết khấu thanh toán, bù trừ trả hàng, giá vốn `TK 632`.
2. **Sản xuất:** tập hợp `621 + 622 + 627 -> 154 -> 155 -> 632` (`TT200`) hoặc `154` (`TT133`), `Landed Cost`, khấu hao máy móc nhà xưởng (`211/214`, `242`).
3. **Dịch vụ, Dự án & Xây lắp:** quản trị Thu - Chi & Lãi/Lỗ theo `Dự án / Hợp đồng / Trung tâm chi phí`, tạm ứng & hoàn ứng nhân viên (`141`), trích trước (`335`), trả trước (`242`).
4. **SME Thu - Chi Tinh gọn (`CASHBOOK_ONLY`):** vận hành theo **Khoản mục Thu/Chi**, không buộc nhân viên nhập Nợ/Có; khi lớn lên nâng cấp 1 chạm sang `VAS_TT133` hoặc `VAS_TT200` bằng tác vụ hồi tố `Retroactive GL Posting` không mất dữ liệu lịch sử.
5. **Doanh nghiệp Đại chúng / Đã IPO / Niêm yết (`HOSE / HNX / UPCoM`) & Tập đoàn Mẹ - Con:** kích hoạt bằng cờ `is_public_listed_company = true` để mở Vốn cổ phần/`ESOP`/`419`/`EPS (VAS 30)`, `RPT (VAS 26)`, `Segment (VAS 28)`, Hợp nhất `TT202`, Công bố thông tin & Giải trình chênh lệch `LNST (TT96/2020)`, Theo dõi vốn IPO và lớp chuyển đổi song hành `VAS <-> IFRS`.

- **Trong phạm vi (`In-Scope`):** 12 nhóm tính năng tại `CONF-S17-001` §2.1 + Gói Khởi tạo DN nhỏ 2 lớp (`Q17`–`Q20`, `AC-28`–`AC-31`).
- **Ngoài phạm vi (`Out-of-Scope`):** tích hợp API phát hành hóa đơn điện tử/USB Token; Open Banking Host-to-Host chi tự động; giá thành định mức đa công đoạn (`Standard Costing Variance`); nộp XML trực tiếp lên `HTKK`/XBRL lên cổng `UBCKNN`; lập ngân sách tài chính đa năm `FP&A`.

### 1.2. Ma Trận Vai Trò, Quyền Hạn & Phạm Vi Dữ Liệu (`Actors & Data Scope`)

| Vai trò (Actor) | Mã vai trò | Phạm vi dữ liệu | Thao tác chính được phép | Giới hạn / Bất kiêm nhiệm (`SoD`) |
| :--- | :--- | :--- | :--- | :--- |
| Nhân viên đề nghị | `employee` | `OWN` | Lập Đề nghị Thu/Chi, Đề nghị Tạm ứng `141`, Bảng kê Hoàn ứng `GRID`, xem tiến độ của mình | Không tự duyệt bất kỳ chứng từ nào do mình lập |
| Trưởng bộ phận / Dự án | `dept_manager` | `DEPT` | Duyệt Đề nghị Chi/Tạm ứng/Hoàn ứng cấp 1 thuộc bộ phận/dự án, xem P&L bộ phận | Không duyệt chứng từ do chính mình tạo (`Requester != Approver`) |
| Kế toán Thanh toán / Công nợ | `accountant_ap_ar` | `BRANCH / ALL` | Lập Phiếu Thu/Chi/UNC từ Đề nghị đã duyệt, gạch nợ `AR/AP`, `AR-AP Offset`, `Payment Run`, import & đối soát sao kê, ghi nhận hóa đơn VAT | Không kiêm Thủ quỹ xác nhận Thực chi tiền mặt vượt ngưỡng `4-Eyes` (`Preparer != Cashier`) |
| Thủ quỹ | `cashier` | `FUND` | Xem hàng đợi Phiếu Thu/Chi đã duyệt tại quỹ phụ trách; xác nhận **Thực thu/Thực chi Ghi sổ quỹ**, lấy chữ ký nhận tiền, in phiếu đóng dấu | Không sửa số tiền, đối tác hay tài khoản; không tự lập và tự xuất chi |
| Kế toán Tổng hợp / Tài sản | `gl_accountant` | `ALL` | Lập Bút toán Tổng hợp (`Manual Journal`), chạy Khấu hao/Phân bổ `214/242`, kết chuyển `154`, lập bảng kê VAT, dự thảo Hồ sơ BCTC | Không tự duyệt `Manual Journal` / `Storno` do mình lập (`Maker-Checker`) |
| Kế toán trưởng | `chief_accountant` | `ALL` | Duyệt cấp 2 chứng từ, duyệt `Manual Journal`/`Storno`, đề xuất sửa `COA`/`Auto-Posting Matrix`/Mở khóa kỳ, chạy Đóng sổ 8 bước, ký cấp 2 Hồ sơ BCTC | Cần Giám đốc/CFO phê duyệt bước `Checker` với `COA`, Matrix, Mở khóa kỳ `HARD_LOCK` |
| Giám đốc / CFO | `cfo_director` | `ALL` | Xem CFO Cockpit 5 chỉ số, duyệt chi hạn mức cao & vượt ngân sách, duyệt `Checker` đổi `COA`/Matrix/Mở khóa kỳ, ký phát hành Hồ sơ BCTC | Không duyệt vượt quy tắc `RPT` khi thiếu Nghị quyết HĐQT |
| HĐQT / BKS / IR | `board_ir_audit_committee` | `ALL` | Duyệt Nghị quyết giao dịch `RPT`, theo dõi lịch CBTT `TT96`, duyệt Công văn giải trình `LNST` & Báo cáo vốn IPO | Chỉ xem & duyệt theo vai trò quản trị, không sửa chứng từ Sổ cái |
| Kiểm toán viên độc lập | `external_auditor` | `ALL` (chỉ đọc + lớp `AJE`) | Tra cứu Sổ cái, `Audit & Lineage` 4 tầng, đề xuất/đối chiếu Bút toán `AJE/RJE` (cấm sửa dữ liệu gốc `VAS`) | `Read-Only` tuyệt đối trên Sổ chính thức |
| Quản trị viên Tenant | `tenant_admin` | `ALL` | Cấu hình chế độ kế toán, chính sách `acc_tenant_policies`, đồng bộ gói mặc định Lớp A, nạp/xóa dữ liệu mẫu Lớp B (`DEMO`) | Mọi thay đổi cờ `sod_relaxed_small_team` bắt buộc lý do + ghi vết Tầng 2 |

### 1.3. Ranh Giới Tích Hợp Liên Module (`Modular Monolith SME — In-Process`)
Mọi giao tiếp đồng bộ liên module dùng interface CDI công bố trong package `api/` (DTO `record`, cấm lộ `@Entity`); sự kiện bất đồng bộ dùng `ModuleEventPublisher` / `module_outbox_events` (idempotent theo `event_id`). Cấm REST nội bộ, gRPC hay Kafka data plane.

| Module / Nền tảng | Dữ liệu / Trách nhiệm do module đó sở hữu | Chiều tích hợp với `accounting` | Xử lý khi module đích `INACTIVE` / chưa cài |
| :--- | :--- | :--- | :--- |
| Core (`IAM / Org / Registry`) | Xác thực `tenant_id`, RBAC, Data Scope, `ModuleRegistry` | Đọc `TenantContext`, `IamDirectoryApi`, `ScopeProjectionService` | Nền tảng luôn bật |
| `org-structure`, `catalog`, `employee` | Chi nhánh, phòng ban (`Cost Center`), tiền tệ/thuế/ngân hàng BIN, nhân viên & quản lý | Đọc CDI `api/` (phân trang trọn vẹn, cấm cắt cứng `size = 100`) | Khóa thao tác thiếu master data, hiển thị thông báo rõ |
| `form` (Sprint 08) | Biểu mẫu động 3 tầng + `GRID`, `FILE_UPLOAD`, `SIGNATURE` | Đọc `FormDefinitionQueryApi` (đã có thật) | Fallback khung trường lõi mặc định |
| `workflow` (Sprint 08) | Phê duyệt `DOA/SoD` đa cấp | Khởi tạo & nhận `workflow.instance.decided` cho 10 key `accounting.*` (`PROPOSED`) | Khóa gửi duyệt, hiển thị thông báo quy trình tạm ngưng |
| `document-template` (Sprint 16) | Kết xuất PDF/DOCX/XLSX, `VietQR`, `Watermark`, `QR Verify`, Email hàng loạt | Gọi `DocumentOutputApi`, `DocumentEmailApi` (đã có thật) + nghe `doctpl.email.sent` | Khóa nút in/gửi mẫu, vẫn cho phép lập và duyệt chứng từ |
| `inventory` (Sprint 13) | Giá trị xuất/nhập/tồn kho (`AVCO/FIFO`), kiểm kê kho, tồn chậm luân chuyển | Nghe `inventory.voucher.posted` (`PROPOSED` mở rộng `valueDelta`/`productionOrderRef`) | Vẫn hạch toán Thu/Chi/GL thủ công; báo chưa có đồng bộ giá vốn kho |
| `crm` (Sprint 14) | Hóa đơn bán hàng `AR`, `RMA Credit` | Nghe `crm.invoice.posted` / phát `accounting.ar.payment_allocated` (`PROPOSED`) | Cho phép tạo khoản phải thu `AR` trực tiếp trong `accounting` |
| `purchasing` (Sprint 15) | `Vendor Bill` đạt `3-Way Match`, `Debit Note`, `Landed Cost` | Nghe `purchasing.bill.posted` / phát `accounting.ap.payment_executed` (`PROPOSED`) | Cho phép nhập hóa đơn mua trực tiếp trong `accounting` |
| `payroll` (Sprint 10) | Bảng lương khóa (`Gross/Net`, BHXH, TNCN), kỳ lương | Nghe `payroll.run.locked` / phát `accounting.advance.payroll_deduct` (`PROPOSED`) | Tạm ẩn nút cấn trừ lương; hoàn ứng thừa chỉ cho phép nộp quỹ |
| `in-app-notification` | Cảnh báo duyệt, tạm ứng quá hạn, nợ đến hạn, hạn CBTT `TT96` | Phát `accounting.*` qua `module_outbox_events` | Bỏ qua gửi thông báo, không rollback nghiệp vụ tài chính |

### 1.4. Mô Hình Trạng Thái Chứng Từ (`Entity State Machines`)

| Đối tượng | Chuỗi trạng thái (Enum + Nhãn nghiệp vụ) | Chuyển trạng thái hợp lệ | Điều kiện / Ai thực hiện | Sửa / Xóa |
| :--- | :--- | :--- | :--- | :--- |
| Đề nghị Thu / Chi (`PaymentRequest`) | `DRAFT` (Nháp) -> `PENDING_APPROVAL` (Chờ duyệt) -> `APPROVED` (Đã duyệt) -> `CONVERTED` (Đã lập phiếu) / `REJECTED` (Từ chối) / `CANCELLED` (Đã hủy) | Theo luồng `DOA`; `CONVERTED` tự động khi lập Phiếu Thu/Chi/UNC | `Requester != Approver` | Chỉ sửa/hủy ở `DRAFT`/`REJECTED` |
| Phiếu Thu / Chi / UNC (`CashVoucher`) | `DRAFT` -> `PENDING_APPROVAL` -> `APPROVED` (Chờ thực xuất) -> `EXECUTED` (Đã ghi sổ quỹ) / `REVERSED` (Đã đảo) / `CANCELLED` | `EXECUTED` chỉ bởi Thủ quỹ đúng quỹ; `REVERSED` tạo phiếu đảo âm 1-1 | Kiểm `Available Liquidity` + `SoD` | **Cấm sửa/xóa** khi `EXECUTED` |
| Tạm ứng (`EmployeeAdvance`) | `DRAFT` -> `PENDING_APPROVAL` -> `APPROVED` -> `DISBURSED` (Đã giải ngân) -> `PARTIALLY_SETTLED` -> `SETTLED` (Đã hoàn tất) | Chuyển `SETTLED` khi số dư `141` của khoản ứng = `0` | Kiểm trần dư nợ & quá hạn `141` | Cấm xóa sau `DISBURSED` |
| Hoàn ứng (`ExpenseClaim`) | `DRAFT` -> `PENDING_APPROVAL` -> `APPROVED` -> `SETTLED` / `REJECTED` | Duyệt QL trực tiếp + Kế toán kiểm hóa đơn VAT | Người ứng không tự duyệt | Chỉ sửa ở `DRAFT`/`REJECTED` |
| Chuyển quỹ nội bộ (`FundTransfer`) | `DRAFT` -> `PENDING_APPROVAL` -> `APPROVED` -> `EXECUTED` / `REVERSED` | Tự loại khỏi `B02-DN` (`111 <-> 112/113`) | `Maker-Checker` | Cấm sửa/xóa khi `EXECUTED` |
| Dòng Sao kê NH (`BankStatementLine`) | `UNMATCHED` -> `MATCHED` / `IGNORED` | Khớp 1-1, 1-nhiều hoặc quy tắc phí/lãi NH | Kế toán NH | Chống xóa dòng đã import |
| Bù trừ `AR-AP Offset` | `DRAFT` -> `PENDING_APPROVAL` -> `POSTED` / `REVERSED` | `offset <= min(AR, AP)` cùng đối tác pháp nhân | `Maker-Checker` | Cấm sửa/xóa khi `POSTED` |
| Đợt Thanh toán lô (`PaymentRun`) | `DRAFT` -> `PENDING_APPROVAL` -> `APPROVED` -> `EXPORTED` -> `EXECUTED` / `CANCELLED` | Kiểm `Available Liquidity` toàn đợt | Duyệt 1 gói qua `workflow` | Cấm xóa sau `EXECUTED` |
| Bút toán Sổ cái (`JournalEntry`) | `DRAFT` -> `PENDING_APPROVAL` -> `POSTED` / `REVERSED` / `REJECTED` | `SUM(debit_base) == SUM(credit_base)` + kỳ cho phép | `Maker-Checker` với bút toán tay | **Append-only** cấp DB |
| Thẻ TSCĐ / CCDC / `242` | `ACTIVE` -> `TRANSFERRED` (cập nhật phòng ban) -> `FULLY_DEPRECIATED` / `DISPOSED` | Thanh lý sinh bút toán `214/811/211` | Kế toán tài sản + duyệt | Cấm xóa nếu đã có khấu hao |
| Kỳ Kế toán (`FiscalPeriod`) | `OPEN` -> `SOFT_LOCKED` -> `HARD_LOCKED` | Mở khóa `HARD_LOCKED -> SOFT_LOCKED` qua `Maker-Checker` | Kế toán trưởng + CFO | Không xóa kỳ |
| Hồ sơ BCTC (`FsDossier`) | `SELF_PREPARED` -> `PUBLISHED_PRE_AUDIT` -> `UNDER_AUDIT_REVIEW` -> `AUDITED_PUBLISHED` | Khóa snapshot trước kiểm toán; cân bằng `B01`/`B03` | Duyệt 3 cấp (`Người lập -> KTT -> TGĐ`) | Cấm sửa bản đã phát hành |
| Công văn CBTT (`DisclosureFiling`) | `PENDING_DUE` -> `DRAFTING` -> `APPROVED` -> `FILED` | Tự tạo khi chạm ngưỡng `TT96/2020` | IR/KTT + TGĐ | Lưu vết bất biến sau `FILED` |

### 1.5. Bộ Công Thức, Ngưỡng Nghiệp Vụ & Quy Tắc Chốt Số Liệu

1. **5 Chỉ số Thanh khoản Thời gian thực:**
   - `Physical Balance = Opening + SUM(EXECUTED Receipts) - SUM(EXECUTED Disbursements)`
   - `Pending Inflow = SUM(APPROVED Receipts chưa EXECUTED) + SUM(Bank UNMATCHED Inflow)`
   - `Committed Outflow = SUM(APPROVED Payments/UNC/Advances/PaymentRun chưa EXECUTED)`
   - `Available Liquidity = Physical Balance - Committed Outflow`
   - `Net Working Capital = Available Liquidity + AR Due/Overdue (131) - AP Due/Overdue (331)`
2. **Số học Tài chính & Chênh lệch Tỷ giá (`FX`):**
   - Lưu tiền nguyên tệ `NUMERIC(19,4)`, tỷ giá `NUMERIC(19,8)`, xử lý bằng `BigDecimal`.
   - `base_amount = ROUND(foreign_amount * fx_rate, scale)` (`VND: scale = 0`, `USD/EUR: scale = 2`).
   - `Realized FX Gain/Loss = (fx_rate_payment - fx_rate_invoice) * settled_foreign_amount` -> dương (thu)/âm (chi) vào `TK 515` (Lãi), ngược lại vào `TK 635` (Lỗ).
   - Cuối kỳ: `Unrealized FX = (fx_rate_period_end - book_avg_fx_rate) * open_foreign_balance` -> đối ứng `TK 4131`, cuối năm kết chuyển `515/635`.
3. **Khấu hao Đường thẳng TSCĐ (`TT45/2013/TT-BTC`) & Phân bổ `242`:**
   - `monthly_depr = ROUND(original_cost / useful_life_months, 0)` (kỳ cuối điều chỉnh để `accumulated_depr == original_cost - salvage_value`).
   - Tháng đầu ghi tăng: `first_month_depr = ROUND(monthly_depr * (days_in_month - start_day + 1) / days_in_month, 0)`.
4. **Dự phòng Phải thu Khó đòi (`TK 2293` — `TT48/2019/TT-BTC`):**
   - Quá hạn `6 tháng đến < 1 năm`: trích **`30%`**; `1 đến < 2 năm`: **`50%`**; `2 đến < 3 năm`: **`70%`**; `>= 3 năm`: **`100%`** trên số dư chưa thu được.
   - `adjustment = required_provision - existing_provision_2293` (dương -> trích thêm `Nợ 642 / Có 2293`; âm -> hoàn nhập `Nợ 2293 / Có 642`).
5. **Thuế TNDN Hiện hành & Thuế TNDN Hoãn lại:**
   - `Current CIT (8211/3334) = MAX(0, (accounting_profit_before_tax + permanent_addbacks - permanent_deductions + temp_diff_change - carryforward_loss)) * cit_rate` (mặc định `20%`).
   - `Deferred Tax (243/347/8212) = temporary_difference * cit_rate` (tài sản thuế hoãn lại `243` khi chênh lệch được khấu trừ; thuế hoãn lại phải trả `347` khi chịu thuế).
6. **`Basic EPS` & `Diluted EPS` (`VAS 30`):**
   - `weighted_avg_shares = SUM(outstanding_shares_on_day_d) / total_days_in_period`
   - `Basic EPS = ROUND((net_profit_parent - bonus_welfare_fund_353 - preferred_dividends) / weighted_avg_shares, 0)` (đơn vị: `VND/cổ phiếu`).
   - `Diluted EPS = adjusted_net_profit_parent / (weighted_avg_shares + dilutive_esop_and_convertible_shares)`.
7. **`B03-DN` Phương pháp Gián tiếp & Đối khớp Cân bằng:**
   - `CFO_indirect = LNTT + Khau_hao_214_242 + Du_phong_229_352 + Lo_Lai_ty_gia_chua_thuc_hien + Lo_Lai_thanh_ly_TSCD + Chi_phi_lai_vay - Delta_AR - Delta_Inventory + Delta_AP - Delta_Prepaid - Lai_vay_da_tra - Thue_TNDN_da_nop - Chi_khac_tu_quy`.
   - Điều kiện khóa `AUDITED_PUBLISHED`: `ABS(Total_Assets - Total_Liabilities_Equity) == 0` VÀ `ABS((CFO + CFI + CFF) + Cash_Begin - Cash_End_B01) == 0`.
8. **Ngưỡng Giải trình Công bố Thông tin (`TT96/2020/TT-BTC`):**
   - Điều kiện 1 (`YoY`): `|LNST_cur - LNST_prev_year| / MAX(1, |LNST_prev_year|) >= 0.10` (`10%`).
   - Điều kiện 2 (`Lãi <-> Lỗ`): `LNST_cur < 0` HOẶC `(LNST_cur * LNST_prev_year) < 0`.
   - Điều kiện 3 (`Sau kiểm toán`): `|LNST_audited - LNST_self_prepared| / MAX(1, |LNST_self_prepared|) >= 0.05` (`5%`).
9. **Tách biệt Dữ liệu 2 Lớp & `SoD` đội siêu nhỏ:**
   - Lớp A (`Production Default Seed`): `is_demo_data = false`, 0 giao dịch giả. Lớp B (`Demo/QA`): `is_demo_data = true` / mã `DEMO-*`; lệnh xóa chỉ chạm `is_demo_data = true`.
   - `sod_relaxed_small_team`: mặc định `false`. Khi bật `true`, bắt buộc nhập lý do (`>= 20` ký tự) và ghi vết Tầng 2 (`CRITICAL`).

---

## 2. Danh Mục 16 Luồng Nghiệp Vụ (`Business Flow Index`)

| Mã luồng | Tên luồng nghiệp vụ | Vai trò chính | Điều kiện kích hoạt | Kết quả sau luồng | Nền tảng | Liên kết `US / BR / AC` |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL01` | Chế độ Kế toán, COA, Quỹ/NH, Kỳ & Số dư đầu kỳ | `tenant_admin`, `chief_accountant`, `cfo_director` | Khởi tạo hoặc nâng cấp chế độ | Chế độ `Dual-Mode`, Quỹ/NH `VietQR`, Kỳ & đầu kỳ cân bằng | Desktop | `US-ACC-01..04`, `BR-A02/07/08`, `AC-01/02` |
| `FL02` | Thu - Chi Ngân quỹ 2 Bước, Chuyển quỹ & `Storno` | `employee`, `dept_manager`, `accountant_ap_ar`, `cashier` | Có nhu cầu thu/chi hoặc chuyển quỹ | Số dư `Physical`/`Committed` chuẩn xác, sổ quỹ bất biến | Desktop & Mobile | `US-ACC-05..09`, `BR-A04/05/06/12`, `AC-03/04/05` |
| `FL03` | Tạm ứng nhân viên (`141`) & Hoàn ứng `Expense Claim` | `employee`, `dept_manager`, `accountant_ap_ar`, `cashier` | Đi công tác/chi tiêu dự án | Dư nợ `141` được quyết toán đủ 3 nhánh | Desktop & Mobile | `US-ACC-10/11`, `BR-A09/10`, `AC-06` |
| `FL04` | Đối soát Sao kê Ngân hàng `Split-View`, `VietQR` & `FX` | `accountant_ap_ar`, `gl_accountant` | Import sao kê / Webhook `VietQR` / TT ngoại tệ | Khớp sao kê, phí/lãi NH, chênh lệch tỷ giá `515/635/413` | Desktop | `US-ACC-12/13/16`, `BR-A02/11`, `AC-07/08` |
| `FL05` | Công nợ `AR/AP`, Gạch nợ, `Offset`, `Payment Run` & Mail | `accountant_ap_ar`, `chief_accountant` | Hóa đơn `crm`/`purchasing` hoặc đối soát cuối tháng | Gạch nợ, bù trừ 2 chiều, đợt thanh toán lô, gửi mail `VietQR` | Desktop | `US-ACC-14..16/33`, `BR-A13`, `AC-09/10/22` |
| `FL06` | `Auto-Posting Matrix`, Liên module, `GL` & Giá thành `154` | `gl_accountant`, `chief_accountant`, `cfo_director` | Outbox từ module khác hoặc lập bút toán tổng hợp | Bút toán kép cân bằng, kết chuyển `621/622/627 -> 154 -> 155/632` | Desktop | `US-ACC-03/17/18`, `BR-A03/06/14`, `AC-11/12` |
| `FL07` | Tài sản Cố định (`211/214`), CCDC & Chi phí trả trước (`242`) | `gl_accountant`, `chief_accountant` | Mua TSCĐ/CCDC hoặc kỳ khấu hao tháng | Thẻ tài sản, bút toán khấu hao lô chống đúp, thanh lý | Desktop | `US-ACC-19`, `BR-A16`, `AC-13` |
| `FL08` | Sổ Thuế GTGT (`VAT Register`) & Khấu trừ cuối kỳ | `gl_accountant`, `chief_accountant` | Ghi nhận hóa đơn mua/bán hoặc cuối kỳ thuế | Chống trùng HĐ VAT, bảng kê mua/bán, khấu trừ `3331/1331` | Desktop | `US-ACC-20`, `BR-A15`, `AC-14` |
| `FL09` | Đóng sổ 8 bước, Dự phòng `229/352`, Thuế HL & Khóa kỳ | `chief_accountant`, `cfo_director` | Kết thúc tháng/quý/năm | Checklist 8 bước, dự phòng, `243/347`, kết chuyển `911`, `HARD_LOCK` | Desktop | `US-ACC-21`, `BR-A07`, `AC-15` |
| `FL10` | Hồ sơ BCTC (`B01/B02/B03/B09`), Kiểm toán `AJE/RJE` | `gl_accountant`, `chief_accountant`, `cfo_director`, `external_auditor` | Sau đóng sổ hoặc tiếp đoàn kiểm toán | Hồ sơ BCTC đóng quyển qua 3 trạng thái, đối chiếu Trước/Sau KT | Desktop | `US-ACC-22/28`, `BR-A20/21`, `AC-16/25` |
| `FL11` | Vốn cổ phần, `ESOP`, `EPS (VAS 30)` & Bên liên quan (`RPT`) | `chief_accountant`, `board_ir_audit_committee` | Tenant bật cờ `is_public_listed_company` | Sổ vốn, `Basic/Diluted EPS`, kiểm soát `RPT` + thù lao HĐQT | Desktop | `US-ACC-23/24`, `BR-A23`, `AC-17/25` |
| `FL12` | Hợp nhất `TT202`, `Segment`, `CBTT TT96`, Vốn IPO & `IFRS` | `cfo_director`, `chief_accountant`, `board_ir_audit_committee` | Tập đoàn đa công ty con / DN đã IPO | BCTC Hợp nhất, Công văn `TT96`, tiến độ vốn IPO, bảng `VAS-IFRS` | Desktop | `US-ACC-25..27`, `BR-A22/24`, `AC-18/25` |
| `FL13` | Kiểm toán 4 tầng (`Audit & Lineage`) & Chính sách Tenant | `external_auditor`, `tenant_admin`, `cfo_director` | Cần truy vết hoặc điều chỉnh chính sách | Xem 4 tầng bất biến, lưu cấu hình `acc_tenant_policies` | Desktop | `US-ACC-29/30`, `BR-A01/17`, `AC-19/20/24` |
| `FL14` | Biểu mẫu động (`form`) & In/`VietQR`/`Watermark` (`document-template`) | `tenant_admin`, `accountant_ap_ar`, `cashier` | Tùy biến form hoặc in/gửi email chứng từ | Form 3 tầng khóa lõi, PDF/DOCX/XLSX có `VietQR`/`QR Verify` | Desktop & Mobile | `US-ACC-31/32`, `BR-A18/19`, `AC-21/22` |
| `FL15` | Trải nghiệm Di động Ionic (`390x844`, `>= 40px`) | `employee`, `dept_manager`, `cashier`, `cfo_director` | Thao tác hiện trường / duyệt nhanh | Xem thanh khoản, gửi đề nghị/ảnh hóa đơn, duyệt, xuất quỹ ký nhận | Mobile | `US-ACC-06/08/10/11`, `BR-A04/17`, `AC-24/27` |
| `FL16` | Gói Khởi tạo DN nhỏ & Bộ dữ liệu mẫu test 2 lớp | Hệ thống, `tenant_admin` | Bật module hoặc bấm đồng bộ/nạp mẫu | Gói Lớp A sẵn sàng 0 giao dịch giả; Lớp B `DEMO` nạp/reset sạch | Desktop | `US-ACC-34..37`, `BR-A25..28`, `AC-28..31` |

---

## 3. Đặc Tả Chi Tiết Từng Luồng Theo Từng Thao Tác (`80 Thao Tác: FL01-S01 .. FL16-S04`)

### 3.1. `FL01` — Thiết Lập Chế Độ Kế Toán, `COA`, Quỹ/Ngân Hàng, Kỳ & Số Dư Đầu Kỳ
- **Mục tiêu:** Khởi tạo nền tảng kế toán theo chế độ phù hợp (`CASHBOOK_ONLY`, `VAS_TT133`, `VAS_TT200`), thiết lập quỹ/tài khoản ngân hàng (`VietQR`), kỳ kế toán và chốt số dư đầu kỳ cân bằng.
- **Điều kiện tiên quyết:** Đã bật module `accounting`; người dùng có vai trò `tenant_admin` / `chief_accountant` / `cfo_director`.
- **Kết quả sau luồng:** Tenant có chế độ kế toán, cây tài khoản, danh sách quỹ/TK ngân hàng, kỳ tài chính và số dư đầu kỳ `POSTED`.
- **Liên kết:** `US-ACC-01..04`, `BR-A02`, `BR-A07`, `BR-A08`, `AC-01`, `AC-02`.

```mermaid
flowchart LR
    S01["FL01-S01: Chọn chế độ Dual-Mode"] --> S02["FL01-S02: Quản lý COA"]
    S02 --> S03["FL01-S03: Tạo Quỹ & TK Ngân hàng"]
    S03 --> S04["FL01-S04: Khởi tạo Kỳ kế toán"]
    S04 --> S05["FL01-S05: Nhập & Chốt đầu kỳ"]
    S04 --> S06["FL01-S06: Mở khóa HARD_LOCK"]
```

**Bảng Thao Tác Chi Tiết (`FL01`):**

| Mã thao tác (OP ID) | Vai trò & Nền tảng | Điểm vào / Ngữ cảnh màn hình | Thao tác cụ thể của người dùng | Dữ liệu đầu vào & Ràng buộc nghiệp vụ | Xử lý hệ thống & Tích hợp | Kết quả hiển thị & Trạng thái sau thao tác | Nhánh lỗi & Ngoại lệ |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL01-S01` | `tenant_admin`, `chief_accountant` · Desktop | Cài đặt Kế toán -> Chế độ kế toán | Chọn `CASHBOOK_ONLY`, `VAS_TT133` hoặc `VAS_TT200`; nếu nâng cấp từ `CASHBOOK_ONLY` lên `TT133/TT200`, kiểm tra bảng ánh xạ khoản mục -> tài khoản rồi bấm **Lưu / Chạy nâng cấp hồi tố** | Chế độ hợp lệ, đồng tiền hạch toán (`VND`/`USD`), không hạ cấp ngược khi đã có bút toán GL | Lưu `acc_tenant_policies`; nếu nâng cấp kích hoạt job `Retroactive GL Posting` sinh bút toán từ lịch sử chưa khóa kỳ | Huy hiệu chế độ cập nhật, hiển thị tiến độ job hồi tố & danh sách ngoại lệ (nếu thiếu ánh xạ) | Thiếu ánh xạ khoản mục -> báo lỗi `400`, dừng job; cố hạ cấp từ GL về Cashbook -> chặn `409` |
| `FL01-S02` | `chief_accountant`, `cfo_director` · Desktop | Thiết lập -> Hệ thống Tài khoản (`COA`) | Tìm/lọc cây tài khoản; bấm **Thêm tài khoản con** hoặc **Đề xuất sửa tài khoản**; CFO bấm **Duyệt thay đổi** | Mã TK duy nhất theo tenant, tài khoản cha, tính chất (`DEBIT`/`CREDIT`/`BOTH`), cờ theo dõi đối tác/ngoại tệ/dự án | Kiểm tra `Maker-Checker` (`maker_user_id != checker_user_id`), ghi vết diff Tầng 2 (`CRITICAL`), xóa cache Redis `coa` | Cây TK cập nhật sau khi `Checker` duyệt; tài khoản có phát sinh chỉ cho khóa `INACTIVE`, cấm xóa | Trùng mã TK -> `409`; tự duyệt -> `403 SoD`; xóa TK đã phát sinh -> `409` |
| `FL01-S03` | `chief_accountant` · Desktop | Thiết lập -> Quỹ Tiền mặt & TK Ngân hàng | Bấm **Thêm quỹ tiền mặt** hoặc **Thêm tài khoản ngân hàng**, nhập thông tin và chọn **Mã BIN NAPAS** để bật `VietQR`, bấm **Lưu** | Tên, mã, chi nhánh, tiền tệ, thủ quỹ phụ trách (tiền mặt), số TK & ngân hàng (NH), tài khoản GL ánh xạ (`1111/1121`) | Tạo bản ghi `acc_cash_accounts`, xác thực `branch_id` qua `org-structure`, `employee_id` qua `employee` | Xuất hiện trên bảng Quỹ/NH kèm xem trước mã `VietQR` mẫu (với TK ngân hàng VND) | Trùng số TK cùng ngân hàng -> `409`; thiếu thủ quỹ cho quỹ tiền mặt -> báo lỗi inline |
| `FL01-S04` | `chief_accountant` · Desktop | Thiết lập -> Năm tài chính & Kỳ kế toán | Bấm **Khởi tạo năm tài chính**, chọn ngày bắt đầu và số kỳ (12 tháng), bấm **Tạo kỳ** | Năm tài chính chưa tồn tại, 12 kỳ không chồng lấn | Sinh 12 bản ghi `acc_fiscal_periods` trạng thái `OPEN`, tự gắn kỳ hiện tại | Bảng 12 kỳ hiển thị trạng thái `Mở`, có thể chuyển `Khóa mềm` | Trùng năm -> `409`; sai thứ tự ngày -> báo lỗi inline |
| `FL01-S05` | `chief_accountant` · Desktop | Thiết lập -> Số dư Đầu kỳ | Nhập hoặc import số dư đầu kỳ cho Quỹ, TK ngân hàng, hóa đơn `AR/AP` cũ, dư tạm ứng `141`, TSCĐ và CĐPS tài khoản; bấm **Chốt số dư đầu kỳ** | `BigDecimal`, kiểm tra `SUM(debit_base) == SUM(credit_base)` ở chế độ `TT133/TT200`, đối chiếu tổng sổ phụ = tổng sổ cái | Khóa transaction PostgreSQL, ghi bút toán đầu kỳ (`OPENING_BALANCE`) bất biến, cập nhật tồn quỹ khởi điểm | Trạng thái đầu kỳ chuyển `Đã chốt`, thanh cân bằng báo lệch `0` | Lệch Nợ/Có -> chặn `409` hiển thị rõ số lệch; lệch tổng `131/331` với chi tiết hóa đơn -> chặn `409` |
| `FL01-S06` | `chief_accountant`, `cfo_director` · Desktop | Thiết lập -> Kỳ kế toán -> Ngăn Mở khóa kỳ | Kế toán trưởng bấm **Đề nghị mở khóa kỳ đã khóa cứng**, nhập lý do kiểm toán; CFO mở yêu cầu và bấm **Phê duyệt mở khóa** | Kỳ đang `HARD_LOCKED`, lý do tối thiểu 20 ký tự, thời hạn mở khóa tạm thời | Kiểm tra `Maker-Checker` (`maker != checker`), chuyển kỳ về `SOFT_LOCKED`, ghi log Tầng 1/2 mức `CRITICAL` | Kỳ hiển thị `Khóa mềm (tạm mở)` kèm banner người duyệt và hạn tự khóa lại | Tự duyệt -> `403 SoD`; thiếu lý do -> lỗi inline dưới ô lý do |

### 3.2. `FL02` — Thu - Chi Ngân Quỹ 2 Bước, Chuyển Quỹ Nội Bộ & Đảo Chứng Từ (`Storno`)
- **Mục tiêu:** Tách bạch rõ *Đề nghị chi -> Lập/Duyệt phiếu -> Thủ quỹ/Ngân hàng Thực thu/Thực chi* để tồn quỹ thực tế không lệch khi kiểm quỹ cuối ngày.
- **Điều kiện tiên quyết:** Đã có Quỹ/TK Ngân hàng, kỳ kế toán `OPEN`, phân công Thủ quỹ phụ trách quỹ.
- **Kết quả sau luồng:** Biến động chính xác 5 chỉ số thanh khoản, ghi sổ quỹ bất biến, tự động `POST` bút toán `GL` (nếu bật `TT133/TT200`).
- **Liên kết:** `US-ACC-05..09`, `BR-A04`, `BR-A05`, `BR-A06`, `BR-A12`, `AC-03`, `AC-04`, `AC-05`.

```mermaid
flowchart LR
    S01["FL02-S01: CFO Cockpit"] --> S02["FL02-S02: Đề nghị Thu/Chi"]
    S02 --> S03["FL02-S03: Duyệt DOA"]
    S03 --> S04["FL02-S04: Lập & duyệt Phiếu/UNC"]
    S04 --> S05["FL02-S05: Thủ quỹ Thực thu/Chi"]
    S05 --> S07["FL02-S07: Đảo Storno (nếu sai)"]
    S01 --> S06["FL02-S06: Chuyển quỹ nội bộ"]
```

**Bảng Thao Tác Chi Tiết (`FL02`):**

| Mã thao tác (OP ID) | Vai trò & Nền tảng | Điểm vào / Ngữ cảnh màn hình | Thao tác cụ thể của người dùng | Dữ liệu đầu vào & Ràng buộc nghiệp vụ | Xử lý hệ thống & Tích hợp | Kết quả hiển thị & Trạng thái sau thao tác | Nhánh lỗi & Ngoại lệ |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL02-S01` | `cfo_director`, `chief_accountant` · Desktop | Tổng quan Thu Chi (`CFO Cockpit`) | Lọc theo chi nhánh/kỳ/quỹ; xem 5 thẻ chỉ số thanh khoản và danh sách đề nghị/phiếu chờ xử lý | `branchId`, `period`, `accountId` (tùy chọn); lưu context an toàn | Truy vấn `GET /api/v1/accounting/overview` tổng hợp `Physical`, `Pending Inflow`, `Committed Outflow`, `Available Liquidity`, `Net Working Capital` | 5 thẻ chỉ số + biểu đồ dòng tiền + bảng cảnh báo đến hạn hiển thị đúng `BigDecimal` | Không có quyền -> `403`; module tắt -> trạng thái ngừng kích hoạt |
| `FL02-S02` | `employee`, `accountant_ap_ar` · Desktop | Đề nghị Thu/Chi -> Ngăn Tạo mới | Bấm **Tạo đề nghị**, chọn loại (`THU`/`CHI`), đối tác, khoản mục, chiều phân tích (chi nhánh/phòng ban/dự án, chia `%`), đính kèm hóa đơn, bấm **Lưu & Gửi duyệt** | Tổng `%` phân bổ = `100%`, số tiền `> 0`, đính kèm file hợp lệ; nếu đối tác là `RPT` kiểm cờ Nghị quyết | Lưu `acc_payment_requests`, gắn `form_version` + `custom_fields_data`, khởi tạo `workflow` `accounting.payment_request` | Trạng thái chuyển `Chờ duyệt`, gửi thông báo đến người duyệt cấp 1 | Tổng `% != 100%` -> lỗi inline; `RPT` thiếu Nghị quyết vượt ngưỡng -> chặn gửi |
| `FL02-S03` | `dept_manager`, `chief_accountant`, `cfo_director` · Desktop | Đề nghị Thu/Chi -> Thẻ Chờ tôi duyệt | Mở ngăn chi tiết, đối chiếu chứng từ đính kèm & hạn mức quỹ, bấm **Phê duyệt** hoặc **Từ chối** (nhập lý do) | `approver_user_id != requester_user_id`; từ chối bắt buộc có lý do | Gọi `AccSodGuard` (so `userId`), cập nhật `acc_approval_logs` Tầng 1, phát thông báo cho Kế toán thanh toán | Trạng thái `Đã duyệt` (hoặc `Từ chối`), sẵn sàng lập phiếu chi/UNC | Tự duyệt -> `403 SoD`; lý do từ chối trống -> lỗi inline |
| `FL02-S04` | `accountant_ap_ar`, `chief_accountant` · Desktop | Sổ Quỹ / Phiếu Thu-Chi -> Ngăn Lập phiếu | Từ Đề nghị đã duyệt (hoặc tạo mới), bấm **Lập Phiếu Thu / Phiếu Chi / Ủy nhiệm chi**, chọn quỹ/TK nguồn, kiểm khả dụng rồi gửi duyệt ký | `Available Liquidity` kiểm theo `acc_tenant_policies` (`STRICT_BLOCK` cho tiền mặt); ngày chứng từ thuộc kỳ mở | Khóa `SELECT FOR UPDATE` trên `acc_cash_accounts`; duyệt xong cộng `Committed Outflow` (CHƯA đổi `Physical Balance`) | Phiếu chuyển `Chờ thực xuất`; thẻ `Committed Outflow` tăng ngay tương ứng | Vượt khả dụng tiền mặt -> chặn `409`; kỳ `HARD_LOCKED` -> `409`; tự duyệt -> `403 SoD` |
| `FL02-S05` | `cashier` · Desktop | Hàng đợi Thủ quỹ -> Ngăn Xác nhận | Mở phiếu đã duyệt tại quỹ mình phụ trách, kiểm tiền thực tế/chứng từ NH, chọn **Ngày thực thu/thực chi**, bấm **Xác nhận đã thu / đã chi** | `cashier_user_id != preparer_user_id` (khi vượt ngưỡng `4-Eyes`), `actual_cash_date` thuộc kỳ mở | Khóa dòng quỹ, đổi trạng thái `EXECUTED`, trừ `Committed Outflow`, cập nhật `Physical Balance`, auto-post `GL` (nếu Mode 2), ghi Lineage Tầng 3 | Toast thành công, sổ quỹ cập nhật dòng mới, nút in chuyển sang đóng dấu `ĐÃ CHI TIỀN` | Sai quỹ phụ trách -> `403`; vi phạm `4-Eyes` -> `403 SoD`; quỹ không đủ -> `409` |
| `FL02-S06` | `accountant_ap_ar`, `cashier` · Desktop | Sổ Quỹ -> Chuyển quỹ nội bộ | Bấm **Tạo lệnh chuyển quỹ**, chọn quỹ/TK nguồn -> quỹ/TK đích (nộp quỹ ra NH, rút NH nhập quỹ, chuyển giữa 2 NH), gửi duyệt & xác nhận thực chuyển | Nguồn != đích, số tiền `> 0`, kiểm khả dụng nguồn | Ghi cặp giao dịch qua `111 <-> 112` (hoặc `113` đang chuyển), gắn cờ loại trừ khỏi `B02-DN` | Hai quỹ cập nhật đối xứng; báo cáo kết quả kinh doanh không biến động giả | Nguồn trùng đích -> lỗi inline; vượt số dư quỹ tiền mặt nguồn -> `409` |
| `FL02-S07` | `accountant_ap_ar`, `chief_accountant` · Desktop | Sổ Quỹ -> Menu ngữ cảnh -> Đảo chứng từ | Với phiếu `EXECUTED` phát hiện sai sót, bấm **Tạo chứng từ đảo (Storno)**, nhập lý do; Kế toán trưởng bấm **Duyệt đảo** | Lý do bắt buộc, kỳ đảo phải `OPEN`/`SOFT_LOCKED`, chỉ đảo 1 lần mỗi chứng từ gốc | Kiểm `Maker-Checker`, tạo phiếu đảo âm 1-1 liên kết `reversed_voucher_id`, ghi bút toán đảo GL, giữ nguyên dòng gốc | Phiếu gốc gắn nhãn `Đã đảo`, dòng đối ứng âm xuất hiện trên sổ quỹ & Audit Tầng 4 | Đã đảo trước đó -> `409`; kỳ đảo `HARD_LOCKED` -> `409`; tự duyệt -> `403 SoD` |

### 3.3. `FL03` — Tạm Ứng Nhân Viên (`TK 141`) & Quyết Toán Hoàn Ứng (`Expense Claim`)
- **Mục tiêu:** Quản lý khép kín dư nợ tạm ứng nhân viên, bảng kê hoàn ứng nhiều dòng kèm ảnh hóa đơn và xử lý đủ 3 nhánh chênh lệch.
- **Điều kiện tiên quyết:** Nhân viên tồn tại trong `employee`; cấu hình trần tạm ứng tại `acc_tenant_policies`.
- **Kết quả sau luồng:** Dư nợ `TK 141` chính xác theo từng nhân viên, hoàn tất chi thêm / thu hoàn quỹ / gửi cấn trừ lương.
- **Liên kết:** `US-ACC-10`, `US-ACC-11`, `BR-A09`, `BR-A10`, `AC-06`.

```mermaid
flowchart LR
    S01["FL03-S01: Đề nghị tạm ứng"] --> S02["FL03-S02: Duyệt & Giải ngân 141"]
    S02 --> S03["FL03-S03: Bảng kê hoàn ứng GRID"]
    S03 --> S04["FL03-S04: Duyệt & Xử lý 3 nhánh"]
    S04 --> S05["FL03-S05: Theo dõi dư nợ & Offboarding"]
```

**Bảng Thao Tác Chi Tiết (`FL03`):**

| Mã thao tác (OP ID) | Vai trò & Nền tảng | Điểm vào / Ngữ cảnh màn hình | Thao tác cụ thể của người dùng | Dữ liệu đầu vào & Ràng buộc nghiệp vụ | Xử lý hệ thống & Tích hợp | Kết quả hiển thị & Trạng thái sau thao tác | Nhánh lỗi & Ngoại lệ |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL03-S01` | `employee` · Desktop | Tạm ứng & Hoàn ứng -> Ngăn Đề nghị tạm ứng | Bấm **Tạo đề nghị tạm ứng**, chọn dự án/phòng ban, số tiền, lý do, **Ngày cam kết hoàn ứng**, bấm **Gửi duyệt** | Số tiền `> 0`, ngày hoàn `>=` ngày hiện tại; kiểm tổng dư nợ `141` và số khoản quá hạn của nhân viên | Đối chiếu `acc_tenant_policies.max_advance_per_employee` và cờ chặn quá hạn; tạo `acc_employee_advances` + chạy `workflow` | Trạng thái `Chờ duyệt`; nếu chạm cảnh báo hiện banner vàng nhắc khoản cũ | Quá hạn và cấu hình `STRICT_BLOCK` -> chặn `409`; vượt trần -> `409` |
| `FL03-S02` | `dept_manager`, `chief_accountant`, `cashier` · Desktop | Tạm ứng -> Ngăn chi tiết | Quản lý bấm **Phê duyệt**, Kế toán lập phiếu chi/UNC tạm ứng, Thủ quỹ bấm **Xác nhận giải ngân** | `SoD` đầy đủ; quỹ đủ `Available Liquidity` | Khi `DISBURSED`, cộng dư nợ `TK 141` theo `employee_id`, ghi lịch nhắc hạn hoàn ứng qua `in-app-notification` | Trạng thái `Đã giải ngân`, số dư `141` tăng đúng số tiền thực chi | Tự duyệt -> `403 SoD`; thiếu tiền quỹ -> `409` |
| `FL03-S03` | `employee` · Desktop | Hoàn ứng -> Ngăn Bảng kê Hoàn ứng | Bấm **Lập bảng kê hoàn ứng**, chọn 1 hoặc nhiều phiếu tạm ứng gốc, nhập từng dòng chi phí trên lưới `GRID` (tách tiền hàng + VAT + ảnh hóa đơn), bấm **Gửi duyệt** | Mỗi dòng bắt buộc số tiền `> 0`, loại chi phí, đính kèm ảnh/chứng từ nếu vượt ngưỡng quy định | Tính tự động tổng hợp công thức RPN từ `GRID`, kiểm tra chống trùng hóa đơn VAT, tính chênh lệch `tạm ứng - chi thực tế` | Hiển thị rõ nhãn `Bằng`, `Chi thêm cho NV` hoặc `Hoàn lại quỹ` trước khi gửi | Thiếu hóa đơn bắt buộc -> lỗi inline; trùng hóa đơn VAT -> cảnh báo/chặn `409` |
| `FL03-S04` | `dept_manager`, `accountant_ap_ar` · Desktop | Hoàn ứng -> Ngăn Duyệt & Quyết toán | Quản lý xác nhận nội dung công tác, Kế toán kiểm tra hóa đơn hợp lệ; nếu thừa tiền chọn **Thu hoàn quỹ** hoặc **Cấn trừ lương kỳ sau**, bấm **Hoàn tất quyết toán** | Không tự duyệt; nếu chọn cấn trừ lương cần module `payroll` đang `ACTIVE` | Hạch toán `Nợ 642,1331 / Có 141`; nhánh thiếu tự sinh Đề nghị Chi bổ sung; nhánh thừa sinh Phiếu Thu hoàn ứng HOẶC phát `accounting.advance.payroll_deduct` | Trạng thái `Đã quyết toán`, dư nợ `141` giảm đúng số quyết toán, sinh chứng từ xử lý chênh lệch | `payroll` tắt -> vô hiệu hóa lựa chọn trừ lương, gợi ý nộp quỹ |
| `FL03-S05` | `accountant_ap_ar`, `chief_accountant` · Desktop | Tạm ứng -> Thẻ Sổ theo dõi dư nợ `141` | Lọc các khoản sắp đến hạn / quá hạn / nhân viên nghỉ việc; bấm **Gửi nhắc hoàn ứng** hoặc **Chuyển cấn trừ lương cuối cùng** | Dữ liệu nghỉ việc từ `employee` (`offboarding`) | Tổng hợp tuổi nợ `141` theo nhân viên, gửi nhắc qua `in-app-notification` hoặc lệnh cấn trừ quyết toán lương cuối | Bảng hiển thị tổng nợ `141`, số ngày quá hạn và hành động nhắc/đối trừ | Không có dư nợ -> hiển thị trạng thái rỗng sạch |

### 3.4. `FL04` — Đối Soát Sao Kê Ngân Hàng (`Split-View`), `VietQR` & Đa Tiền Tệ (`FX`)
- **Mục tiêu:** Đối soát nhanh biến động sao kê ngân hàng với chứng từ ERP và tự động hạch toán chênh lệch tỷ giá.
- **Điều kiện tiên quyết:** Đã cấu hình tài khoản ngân hàng & mã BIN `VietQR` (nếu dùng).
- **Kết quả sau luồng:** Sao kê được khớp 1-1 / 1-nhiều không trùng lặp; chênh lệch tỷ giá `515/635/413` chính xác `BigDecimal`.
- **Liên kết:** `US-ACC-12`, `US-ACC-13`, `US-ACC-16`, `BR-A02`, `BR-A11`, `AC-07`, `AC-08`.

```mermaid
flowchart LR
    S01["FL04-S01: Import sao kê / VietQR"] --> S02["FL04-S02: Split-View khớp 1-1/1-N"]
    S02 --> S03["FL04-S03: Tạo nhanh Phí/Lãi/Lệch"]
    S02 --> S04["FL04-S04: Chênh lệch tỷ giá 515/635"]
    S04 --> S05["FL04-S05: Đánh giá lại cuối kỳ 413"]
```

**Bảng Thao Tác Chi Tiết (`FL04`):**

| Mã thao tác (OP ID) | Vai trò & Nền tảng | Điểm vào / Ngữ cảnh màn hình | Thao tác cụ thể của người dùng | Dữ liệu đầu vào & Ràng buộc nghiệp vụ | Xử lý hệ thống & Tích hợp | Kết quả hiển thị & Trạng thái sau thao tác | Nhánh lỗi & Ngoại lệ |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL04-S01` | `accountant_ap_ar` · Desktop | Ngân hàng -> Import Sao kê / Feed | Chọn TK ngân hàng, tải tệp Excel/CSV/MT940, chọn mẫu ánh xạ ngân hàng (VCB/TCB/ACB/BIDV/MB/VPB), bấm **Nạp sao kê** | Tệp đúng định dạng cột ngày/số tiền/nội dung/mã GD | Sinh khóa chống trùng `tx_hash = SHA256(bank_account_id + tx_date + amount + bank_ref_no)`; bỏ qua dòng trùng và tiếp nhận Webhook `VietQR` | Báo cáo nạp: số dòng mới, số dòng trùng bỏ qua; dòng mới ở trạng thái `Chưa đối soát` | Sai định dạng ngày/số -> trả danh sách dòng lỗi; tệp rỗng -> báo lỗi rõ |
| `FL04-S02` | `accountant_ap_ar` · Desktop | Đối soát Ngân hàng (`Split-View`) | Chọn 1 dòng sao kê bên trái; xem danh sách gợi ý khớp bên phải (điểm khớp theo số tiền + mã chứng từ trong nội dung CK), chọn 1 hoặc nhiều chứng từ, bấm **Khớp đối soát** | Tổng số tiền chọn khớp với dòng sao kê (hoặc nằm trong ngưỡng làm tròn) | Chuyển dòng sao kê `MATCHED`, cập nhật `EXECUTED` cho phiếu thu/UNC chờ khớp, gạch nợ hóa đơn liên quan | Dòng biến mất khỏi danh sách chờ, cập nhật số lượng chưa khớp & số dư đối chiếu | Khớp vượt số tiền -> cảnh báo xử lý chênh lệch; dòng đã khớp -> khóa |
| `FL04-S03` | `accountant_ap_ar` · Desktop | Đối soát Ngân hàng (`Split-View`) | Chọn dòng phí ngân hàng/lãi tiền gửi/chênh lệch lẻ vài trăm đồng, chọn **Quy tắc đối soát nhanh** (Phí NH `6425`, Lãi tiền gửi `515`, Thu/Chi khác `711/811`), bấm **Tạo & Khớp ngay** | Quy tắc đối soát có sẵn tài khoản đích, mô tả không trống | Sinh chứng từ ngân hàng, hạch toán GL ngay và chuyển dòng sao kê `MATCHED` trong cùng transaction | Toast thành công, số dư sổ sách khớp tức thì với sao kê ngân hàng | Kỳ kế toán `HARD_LOCKED` -> chặn `409` |
| `FL04-S04` | `accountant_ap_ar` · Desktop | Phiếu Thu/Chi ngoại tệ hoặc Đối soát | Chọn giao dịch ngoại tệ (`USD/EUR`), nhập hoặc lấy tỷ giá thanh toán ngân hàng thực tế, chọn hóa đơn ngoại tệ cần tất toán, bấm **Xác nhận** | `fx_rate > 0` (`NUMERIC(19,8)`), cùng loại tiền nguyên tệ với hóa đơn | Gạch nợ đủ nguyên tệ, tự tính `(fx_pay - fx_inv) * qty_foreign`, sinh dòng `TK 515` (lãi) hoặc `TK 635` (lỗ) | Hiển thị rõ bảng tách: Gốc quy đổi, Thực trả quy đổi và Chênh lệch tỷ giá | Tỷ giá `<= 0` -> lỗi inline; thiếu ánh xạ `515/635` -> `400` |
| `FL04-S05` | `gl_accountant`, `chief_accountant` · Desktop | Ngân hàng / Tổng hợp -> Đánh giá lại tỷ giá | Chọn kỳ cuối tháng/quý, nhập tỷ giá mua/bán cuối kỳ của từng ngoại tệ, bấm **Xem trước đánh giá lại** rồi **Ghi sổ chênh lệch (`413`)** | Áp dụng cho số dư gốc ngoại tệ các TK tiền tệ (`1112`, `1122`, `131`, `331`) | Tính chênh lệch chưa thực hiện theo công thức §1.5, sinh 1 bút toán đối ứng `TK 4131`, chống chạy đúp trong cùng kỳ | Bút toán đánh giá lại `POSTED`, cập nhật số dư quy đổi cuối kỳ | Đã chạy trong kỳ -> chặn `409` (phải đảo trước khi chạy lại) |

### 3.5. `FL05` — Công Nợ Tổng Hợp (`AR/AP`), Gạch Nợ, Bù Trừ 2 Chiều & `Payment Run`
- **Mục tiêu:** Theo dõi tập trung toàn bộ phải thu (`131`) & phải trả (`331`), linh hoạt gạch nợ, bù trừ đối tác 2 chiều và thanh toán lô.
- **Điều kiện tiên quyết:** Có hóa đơn từ `crm`/`purchasing` hoặc nhập trực tiếp trong `accounting`.
- **Kết quả sau luồng:** Công nợ & tuổi nợ 5 rổ chính xác, phát event đồng bộ trạng thái ngược về `crm`/`purchasing`.
- **Liên kết:** `US-ACC-14..16`, `US-ACC-33`, `BR-A13`, `AC-09`, `AC-10`, `AC-22`.

```mermaid
flowchart LR
    S01["FL05-S01: Công nợ & Tuổi nợ 5 rổ"] --> S02["FL05-S02: Gạch nợ 1-N & CKTT"]
    S01 --> S03["FL05-S03: Tiền cọc Prepayment"]
    S01 --> S04["FL05-S04: Bù trừ 2 chiều AR-AP"]
    S01 --> S05["FL05-S05: Payment Run theo lô"]
    S01 --> S06["FL05-S06: Mail-Merge Đối chiếu"]
```

**Bảng Thao Tác Chi Tiết (`FL05`):**

| Mã thao tác (OP ID) | Vai trò & Nền tảng | Điểm vào / Ngữ cảnh màn hình | Thao tác cụ thể của người dùng | Dữ liệu đầu vào & Ràng buộc nghiệp vụ | Xử lý hệ thống & Tích hợp | Kết quả hiển thị & Trạng thái sau thao tác | Nhánh lỗi & Ngoại lệ |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL05-S01` | `accountant_ap_ar`, `chief_accountant` · Desktop | Công nợ `AR / AP` -> Thẻ Tuổi nợ | Chọn tab **Phải thu (131)** / **Phải trả (331)** / **Tuổi nợ**, lọc đối tác, chi nhánh, quá hạn; xem 5 rổ tuổi nợ (`Trong hạn`, `1-30`, `31-60`, `61-90`, `>90 ngày`) | Bộ lọc đồng bộ URL; tính theo `as_of_date` | Truy vấn `acc_open_items` phân nhóm 5 rổ tuổi nợ, cộng tổng chân bảng cố định | Bảng công nợ mật độ cao kèm tổng theo từng rổ tuổi nợ & cột nguồn chứng từ | Rỗng -> hiển thị thông báo chưa có công nợ mở |
| `FL05-S02` | `accountant_ap_ar` · Desktop | Công nợ -> Ngăn Gạch nợ | Chọn 1 Phiếu Thu/Chi, chọn chế độ phân bổ (`FIFO` hoặc tích chọn nhiều hóa đơn), nhập chiết khấu thanh toán sớm (nếu có), bấm **Xác nhận gạch nợ** | `alloc_amount <= remaining_open_amount` của từng hóa đơn; chiết khấu tách dòng `515/635` | Ghi `acc_ar_ap_allocations`, cập nhật `open_amount`, phát outbox `ar.payment_allocated` / `ap.payment_executed` | Trạng thái hóa đơn chuyển `Đã thanh toán 1 phần` / `Đã tất toán` | Vượt số nợ còn lại -> lỗi inline `400`; khác đối tác -> chặn `400` |
| `FL05-S03` | `accountant_ap_ar` · Desktop | Công nợ -> Thẻ Tiền ứng trước | Ghi nhận phiếu thu/chi đặt cọc chưa gắn hóa đơn (`Prepayment`); khi có hóa đơn mới, bấm **Áp dụng tiền cọc**, chọn hóa đơn đối trừ | Số tiền áp dụng `<=` số dư cọc treo và `<=` dư nợ hóa đơn | Liên kết cọc -> hóa đơn trong `acc_ar_ap_allocations`, giảm số dư treo `Unallocated` | Banner nhắc cọc tự biến mất khi đã phân bổ hết, hóa đơn giảm nợ tương ứng | Áp dụng vượt cọc -> chặn `400` |
| `FL05-S04` | `accountant_ap_ar`, `chief_accountant` · Desktop | Công nợ -> Ngăn Bù trừ 2 chiều | Chọn đối tác vừa là KH vừa là NCC, chọn cặp hóa đơn `AR (131)` và `AP (331)`, nhập số tiền bù trừ (`<= min(AR, AP)`), gửi duyệt `Maker-Checker` | Cùng đối tác pháp nhân/MST; nếu ngoại tệ khác tỷ giá tự tách `515/635`; nếu là `RPT` giữ số gộp thuyết minh | Sinh bút toán `Nợ 331 / Có 131`, cập nhật đồng thời số dư 2 chiều và phát event đồng bộ `crm`/`purchasing` | Trạng thái `Đã ghi sổ`, xuất được Biên bản bù trừ công nợ | Vượt `min(AR, AP)` -> `400`; tự duyệt -> `403 SoD`; khác MST -> `400` |
| `FL05-S05` | `accountant_ap_ar`, `cfo_director` · Desktop | Công nợ `AP` -> Đợt Thanh toán lô | Bấm **Tạo đợt thanh toán**, lọc hóa đơn đến hạn 7/14 ngày tới, đối chiếu `Available Liquidity`, bỏ tích/sửa số trả từng dòng, gửi duyệt 1 gói và bấm **Xuất file UNC ngân hàng** | Tổng đợt thanh toán kiểm `Available Liquidity`, chọn đúng mẫu Excel ngân hàng | Tạo `acc_payment_runs`, chạy `workflow` 1 gói; duyệt xong xuất file bảng kê chuyển khoản lô và sinh UNC chờ thực chi | Trạng thái `Đã xuất bảng kê NH`, theo dõi xác nhận cắt tiền theo lô | Quỹ không đủ chi -> cảnh báo đỏ/chặn `409`; hóa đơn đã bị hủy bên `purchasing` -> loại khỏi lô & báo |
| `FL05-S06` | `accountant_ap_ar` · Desktop | Công nợ -> Chọn nhiều dòng -> Gửi đối chiếu | Tích chọn danh sách KH/NCC cuối tháng, bấm **Gửi email đối chiếu công nợ** -> mở Ngăn `doc-output` nhúng `VietQR`, xem trước và bấm **Gửi hàng loạt** | Email đối tác hợp lệ; mỗi đối tác nhận riêng 1 PDF của chính mình (chống lộ chéo) | Gọi `DocumentEmailApi` (`document-template`) render & gửi mail bất đồng bộ; nghe `doctpl.email.sent` ghi lịch sử | Tiến độ gửi từng đối tác hiển thị rõ `Đã gửi / Lỗi` | `document-template` tắt -> khóa nút gửi, báo rõ; thiếu email -> đánh dấu bỏ qua |

### 3.6. `FL06` — `Auto-Posting Matrix`, Hạch Toán Liên Module, `GL` & Giá Thành `154`
- **Mục tiêu:** Tự động dịch mọi sự kiện từ `crm/inventory/purchasing/payroll` thành bút toán kép cân bằng và hỗ trợ bút toán tổng hợp cùng kết chuyển giá thành.
- **Điều kiện tiên quyết:** Tenant ở chế độ `VAS_TT133` hoặc `VAS_TT200`.
- **Kết quả sau luồng:** Sổ cái bất biến cân bằng tuyệt đối, P&L đa chiều và liên kết ngược tới chứng từ gốc.
- **Liên kết:** `US-ACC-03`, `US-ACC-17`, `US-ACC-18`, `BR-A03`, `BR-A06`, `BR-A14`, `AC-11`, `AC-12`.

```mermaid
flowchart LR
    S01["FL06-S01: Auto-Posting Matrix"] --> S02["FL06-S02: Hạch toán Outbox"]
    S02 --> S06["FL06-S06: Sổ cái / CĐPS / Drill-down"]
    S03["FL06-S03: Bút toán tổng hợp"] --> S04["FL06-S04: Đảo Storno"]
    S03 --> S05["FL06-S05: Kết chuyển 154 -> 155/632"]
    S05 --> S06
```

**Bảng Thao Tác Chi Tiết (`FL06`):**

| Mã thao tác (OP ID) | Vai trò & Nền tảng | Điểm vào / Ngữ cảnh màn hình | Thao tác cụ thể của người dùng | Dữ liệu đầu vào & Ràng buộc nghiệp vụ | Xử lý hệ thống & Tích hợp | Kết quả hiển thị & Trạng thái sau thao tác | Nhánh lỗi & Ngoại lệ |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL06-S01` | `chief_accountant`, `cfo_director` · Desktop | Thiết lập -> Ma trận Định khoản | Chỉnh sửa ánh xạ *(Loại sự kiện + Khoản mục/Nhóm hàng + Phương thức -> TK Nợ / TK Có)*, gửi đề xuất; CFO bấm **Duyệt áp dụng** | Tài khoản Nợ/Có hợp lệ và đang `ACTIVE`; không cho tự duyệt thay đổi ma trận | Kiểm `Maker-Checker`, ghi diff Tầng 2 (`CRITICAL`), xóa cache Redis ma trận | Quy tắc mới có hiệu lực ngay cho các chứng từ phát sinh sau thời điểm duyệt | TK không tồn tại/bị khóa -> `400`; tự duyệt -> `403 SoD` |
| `FL06-S02` | Hệ thống (tự động) · Desktop (giám sát) | Sổ cái -> Thẻ Sự kiện liên phân hệ | Không bấm tay; hệ thống tiêu thụ sự kiện outbox từ `crm`, `inventory`, `purchasing`, `payroll`; nếu lỗi thiếu mapping, kế toán sửa mapping và bấm **Chạy lại** | Khóa `idempotency (source_module, source_entity_id, event_version)` trong `acc_inbox_events` | Tra `Auto-Posting Matrix`, sinh `acc_journal_entries` tự động (`Nợ == Có`), gắn chiều phân tích và `source_ref` | Bút toán tự động xuất hiện trên Sổ cái; gửi trùng event 2 lần bị bỏ qua an toàn | Thiếu quy tắc định khoản -> đưa vào hàng đợi `Ngoại lệ chờ xử lý` kèm lý do |
| `FL06-S03` | `gl_accountant`, `chief_accountant` · Desktop | Sổ cái -> Ngăn Lập bút toán tổng hợp | Bấm **Tạo bút toán tổng hợp**, nhập ngày hạch toán, diễn giải, thêm nhiều dòng Nợ/Có kèm chia tỷ lệ `%` (`Chi nhánh / Phòng ban / Dự án / Segment`), gửi duyệt `Maker-Checker` | Tối thiểu 2 dòng; `SUM(debit_base) == SUM(credit_base)` (`tolerance == 0`); kỳ `OPEN`/`SOFT_LOCKED` | Kiểm cân bằng `BigDecimal`, kiểm `Maker-Checker` (`creator != approver`), ghi bất biến `POSTED` | Bút toán hiển thị ở trạng thái `Đã ghi sổ`, tổng lệch báo `0` | Lệch Nợ/Có -> chặn `400`; kỳ `HARD_LOCKED` -> `409`; tự duyệt -> `403 SoD` |
| `FL06-S04` | `gl_accountant`, `chief_accountant` · Desktop | Sổ cái -> Menu ngữ cảnh -> Đảo bút toán | Mở bút toán `POSTED` bị sai, bấm **Tạo bút toán đảo (Storno)**, chọn ngày đảo và nhập lý do; người kiểm tra duyệt | Kỳ đảo phải cho phép ghi; chỉ đảo 1 lần | Sinh bút toán hoán đổi Nợ <-> Có liên kết `reversed_entry_id`, cấm sửa/xóa bản ghi gốc | Bút toán gốc gắn nhãn `Đã đảo`, hiển thị cặp đối chiếu 2 chiều | Đã đảo rồi -> `409`; tự duyệt -> `403 SoD`; kỳ khóa -> `409` |
| `FL06-S05` | `gl_accountant`, `chief_accountant` · Desktop | Sổ cái -> Tính giá thành & Kết chuyển `154` | Chọn kỳ tính giá thành, lệnh sản xuất/dự án và tiêu thức phân bổ `627` (NVL trực tiếp / Nhân công / Sản lượng), bấm **Xem trước** rồi **Chốt kết chuyển** | Tổng hợp phát sinh `621/622/627` (`TT200`) hoặc `154` (`TT133`) chưa kết chuyển trong kỳ | Sinh bút toán kết chuyển `621/622/627 -> 154 -> 155` (sản xuất) hoặc `-> 632` (dự án dịch vụ hoàn thành) | Bảng chi tiết giá thành đơn vị/dự án + bút toán kết chuyển `POSTED` | Đã kết chuyển kỳ -> chặn `409` (yêu cầu đảo trước khi chạy lại) |
| `FL06-S06` | `gl_accountant`, `chief_accountant`, `cfo_director` · Desktop | Sổ cái -> Sổ Cái / Nhật ký chung / CĐPS / P&L | Lọc theo kỳ, tài khoản, chi nhánh, phòng ban, dự án, bộ phận; nhấp vào bất kỳ số dư/dòng phát sinh nào để **truy ngược về chứng từ gốc** | Đồng bộ 100% bộ lọc lên URL; mặc định 100 dòng/trang | Truy vấn `acc_journal_lines` có chỉ mục; nối `acc_document_lineage` mở chứng từ nguồn | Bảng `S03a-DN`, `S03b-DN`, `S06-DN`, `P&L đa chiều` kèm tổng chân bảng cố định | Không có phát sinh -> trạng thái rỗng rõ ràng |

### 3.7. `FL07` — Tài Sản Cố Định (`211/214`), `CCDC` & Chi Phí Trả Trước (`242`)
- **Mục tiêu:** Quản lý trọn vòng đời tài sản từ ghi tăng, điều chuyển, khấu hao tháng theo lô đến thanh lý.
- **Điều kiện tiên quyết:** Đã thiết lập nhóm tài sản & tài khoản chi phí đích (`6274/6414/6424`).
- **Kết quả sau luồng:** Thẻ tài sản cập nhật giá trị còn lại; bút toán khấu hao tháng chống chạy trùng.
- **Liên kết:** `US-ACC-19`, `BR-A16`, `AC-13`.

```mermaid
flowchart LR
    S01["FL07-S01: Ghi tăng từ Bill/Đầu kỳ"] --> S02["FL07-S02: Điều chuyển / Nâng cấp"]
    S01 --> S03["FL07-S03: Chạy khấu hao lô tháng"]
    S03 --> S04["FL07-S04: Đảo đợt khấu hao"]
    S03 --> S05["FL07-S05: Thanh lý / Ghi giảm"]
```

**Bảng Thao Tác Chi Tiết (`FL07`):**

| Mã thao tác (OP ID) | Vai trò & Nền tảng | Điểm vào / Ngữ cảnh màn hình | Thao tác cụ thể của người dùng | Dữ liệu đầu vào & Ràng buộc nghiệp vụ | Xử lý hệ thống & Tích hợp | Kết quả hiển thị & Trạng thái sau thao tác | Nhánh lỗi & Ngoại lệ |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL07-S01` | `gl_accountant` · Desktop | Tài sản & `242` -> Ngăn Ghi tăng | Bấm **Tạo thẻ TSCĐ / CCDC / 242** (hoặc từ nhắc nhở hóa đơn mua TK `211/242`), nhập nguyên giá, ngày ghi tăng, số tháng khấu hao, bộ phận sử dụng, bấm **Lưu** | Nguyên giá `> 0`, số tháng `> 0`, tài khoản chi phí đích hợp lệ | Lưu `acc_fixed_assets`, liên kết `vendor_bill_id` (nếu có), tự tính mức khấu hao tháng theo `TT45` (§1.5) | Thẻ ở trạng thái `Đang sử dụng`, hiển thị lịch khấu hao dự kiến toàn vòng đời | Trùng mã tài sản -> `409`; số tháng `<= 0` -> lỗi inline |
| `FL07-S02` | `gl_accountant`, `chief_accountant` · Desktop | Tài sản -> Menu ngữ cảnh -> Điều chuyển / Nâng cấp | Chọn **Điều chuyển bộ phận** (đổi phòng ban/TK chi phí đích từ kỳ sau) hoặc **Nâng cấp nguyên giá** (cộng thêm chi phí & điều chỉnh thời gian còn lại), bấm **Xác nhận** | Ngày hiệu lực `>=` kỳ mở hiện tại; ghi rõ lý do/biên bản | Lưu lịch sử biến động thẻ `acc_asset_events`; từ tháng hiệu lực khấu hao đổ vào bộ phận mới | Bảng lịch sử biến động cập nhật, không làm đổi các tháng đã khấu hao trước đó | Ngày hiệu lực rơi vào kỳ `HARD_LOCKED` -> chặn `409` |
| `FL07-S03` | `gl_accountant`, `chief_accountant` · Desktop | Tài sản -> Ngăn Chạy Khấu hao tháng | Chọn kỳ tháng/năm, bấm **Tính xem trước** để kiểm bảng từng tài sản theo bộ phận, sau đó bấm **Ghi sổ khấu hao lô** | Mỗi kỳ chỉ có tối đa 1 đợt khấu hao `POSTED` hiệu lực cho mỗi tài sản (`BR-A16`) | Sinh 1 bút toán tổng hợp gom theo `(phòng ban, TK chi phí đích, 214/242)`, cập nhật lũy kế khấu hao | Bảng đợt khấu hao `POSTED`, giá trị còn lại các thẻ giảm đúng công thức | Chạy lại tháng đã khấu hao -> chặn `409`; kỳ `HARD_LOCKED` -> `409` |
| `FL07-S04` | `chief_accountant` · Desktop | Tài sản -> Thẻ Lịch sử Khấu hao | Chọn đợt khấu hao cần tính lại (khi phát hiện ghi tăng trễ), bấm **Đảo đợt khấu hao**, nhập lý do và xác nhận | Kỳ vẫn phải đang `OPEN`/`SOFT_LOCKED` | Sinh bút toán đảo âm `Storno`, hoàn trả lũy kế khấu hao trên từng thẻ tài sản | Trạng thái đợt `Đã đảo`, cho phép chạy lại khấu hao tháng | Kỳ đã `HARD_LOCKED` -> chặn `409` |
| `FL07-S05` | `gl_accountant`, `chief_accountant` · Desktop | Tài sản -> Menu ngữ cảnh -> Thanh lý | Nhập ngày thanh lý, giá trị thu hồi (nếu có), lý do & biên bản đính kèm; Kế toán trưởng duyệt | Tài sản đang `ACTIVE`; không cho xóa cứng | Sinh bút toán ghi giảm `Nợ 214, 811 / Có 211` (và `Nợ 131/112 / Có 711, 3331` nếu bán thanh lý), chuyển `DISPOSED` | Thẻ ngừng tính khấu hao từ kỳ sau, lưu vết thanh lý vĩnh viễn | Thanh lý ngày đã qua kỳ khóa -> `409` |

### 3.8. `FL08` — Sổ Thuế GTGT (`VAT Register`) & Kiểm Soát Hóa Đơn
- **Mục tiêu:** Quản lý đầy đủ hóa đơn thuế GTGT đầu vào/đầu ra, chặn kê khai trùng và khấu trừ cuối kỳ.
- **Điều kiện tiên quyết:** Đã cấu hình thuế suất GTGT và tài khoản `1331/1332/3331`.
- **Kết quả sau luồng:** Bảng kê mua vào/bán ra sạch, không trùng hóa đơn, bút toán khấu trừ `3331 vs 1331` chính xác.
- **Liên kết:** `US-ACC-20`, `BR-A15`, `AC-14`.

```mermaid
flowchart LR
    S01["FL08-S01: Ghi nhận HĐ VAT chống trùng"] --> S02["FL08-S02: Bảng kê Mua vào / Bán ra"]
    S02 --> S03["FL08-S03: Khấu trừ 3331 vs 1331"]
    S01 --> S04["FL08-S04: HĐ Điều chỉnh / Thay thế"]
```

**Bảng Thao Tác Chi Tiết (`FL08`):**

| Mã thao tác (OP ID) | Vai trò & Nền tảng | Điểm vào / Ngữ cảnh màn hình | Thao tác cụ thể của người dùng | Dữ liệu đầu vào & Ràng buộc nghiệp vụ | Xử lý hệ thống & Tích hợp | Kết quả hiển thị & Trạng thái sau thao tác | Nhánh lỗi & Ngoại lệ |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL08-S01` | `accountant_ap_ar`, `gl_accountant` · Desktop | Thuế GTGT -> Ngăn Ghi nhận hóa đơn | Nhập ký hiệu mẫu, số hóa đơn, ngày hóa đơn, MST đối tác, thuế suất (`0/5/8/10%/KCT`), tiền hàng & tiền thuế, bấm **Lưu** | Unique `(tenant_id, supplier_tax_code, invoice_series, invoice_number)` cho hóa đơn đầu vào | Kiểm tra chống trùng toàn tenant, lưu `acc_vat_invoices` gắn chứng từ gốc | Hóa đơn vào sổ thuế GTGT đúng kỳ kê khai | Trùng `(MST+Ký hiệu+Số HĐ)` -> chặn `409` hiển thị chứng từ đã nhập |
| `FL08-S02` | `gl_accountant`, `chief_accountant` · Desktop | Thuế GTGT -> Bảng kê Mua vào / Bán ra | Chọn kỳ tháng hoặc quý, lọc theo hướng (`Đầu vào`/`Đầu ra`), thuế suất; bấm **Xuất Excel/PDF** qua `document-template` | Kỳ kê khai hợp lệ | Tổng hợp theo nhóm thuế suất, đối chiếu số thuế trên sổ thuế với số dư `1331/3331` trên Sổ cái | Bảng kê chi tiết + dòng cảnh báo lệch giữa sổ thuế & sổ cái (nếu có) | Lệch sổ -> gắn cảnh báo đỏ kèm nút mở chênh lệch |
| `FL08-S03` | `chief_accountant` · Desktop | Thuế GTGT -> Khấu trừ cuối kỳ | Bấm **Tính khấu trừ GTGT**, kiểm số `min(dư Có 3331, dư Nợ 1331)` được khấu trừ kỳ này, bấm **Ghi sổ khấu trừ** | Kỳ `OPEN`/`SOFT_LOCKED`; chưa khấu trừ trùng trong kỳ | Sinh bút toán `Nợ 3331 / Có 1331` đúng bằng số thuế được khấu trừ, phần còn lại tự chuyển kỳ sau | Hiển thị rõ: Thuế phải nộp ngân sách hoặc Thuế còn được khấu trừ chuyển kỳ sau | Đã khấu trừ kỳ này -> `409`; kỳ `HARD_LOCKED` -> `409` |
| `FL08-S04` | `gl_accountant` · Desktop | Thuế GTGT -> Menu ngữ cảnh -> Điều chỉnh | Chọn hóa đơn gốc, bấm **Ghi nhận điều chỉnh / thay thế / hủy**, nhập số hóa đơn mới, số chênh lệch & lý do | Liên kết bắt buộc `ref_invoice_id` tới hóa đơn gốc | Ghi bản ghi điều chỉnh giữ nguyên lịch sử gốc, cập nhật bảng kê kỳ hiện tại | Cặp hóa đơn gốc <-> điều chỉnh liên kết rõ trên sổ thuế | Hóa đơn gốc thuộc kỳ đã `HARD_LOCKED` -> ghi vào kỳ hiện tại, không sửa kỳ cũ |

### 3.9. `FL09` — Đóng Sổ 8 Bước, Dự Phòng (`229/352`), Thuế Hoãn Lại (`243/347`) & Khóa Kỳ
- **Mục tiêu:** Đảm bảo 100% kiểm tra bắt buộc hoàn tất trước khi khóa cứng kỳ kế toán.
- **Điều kiện tiên quyết:** Kết thúc kỳ tháng/quý/năm; người thực hiện là `chief_accountant` / `cfo_director`.
- **Kết quả sau luồng:** Đã trích dự phòng, thuế TNDN hiện hành/hoãn lại, kết chuyển `911 -> 4212`, đính kèm biên bản kiểm kê và khóa kỳ.
- **Liên kết:** `US-ACC-21`, `BR-A07`, `AC-15`.

```mermaid
flowchart LR
    S01["FL09-S01: Checklist 8 bước"] --> S02["FL09-S02: Dự phòng 229/352"]
    S02 --> S03["FL09-S03: Thuế TNDN & Hoãn lại"]
    S03 --> S04["FL09-S04: Kết chuyển 911 -> 4212"]
    S04 --> S05["FL09-S05: Biên bản & Khóa kỳ"]
```

**Bảng Thao Tác Chi Tiết (`FL09`):**

| Mã thao tác (OP ID) | Vai trò & Nền tảng | Điểm vào / Ngữ cảnh màn hình | Thao tác cụ thể của người dùng | Dữ liệu đầu vào & Ràng buộc nghiệp vụ | Xử lý hệ thống & Tích hợp | Kết quả hiển thị & Trạng thái sau thao tác | Nhánh lỗi & Ngoại lệ |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL09-S01` | `chief_accountant` · Desktop | Đóng sổ Cuối kỳ (`Closing Cockpit`) | Chọn kỳ cần đóng, bấm **Chạy rà soát 8 bước** (chứng từ nháp, sao kê chưa khớp, khấu hao, đối chiếu sổ phụ-GL, dự phòng, VAT/FX/thuế, kết chuyển `911`, biên bản kiểm kê) | `period_key` hợp lệ | Chạy 8 kiểm tra tự động đọc trạng thái thực tế trong DB & `inventory` (nếu bật) | Bảng 8 bước với trạng thái `Đạt` / `Chưa đạt` + nút mở nhanh xử lý từng bước | Có bước `Chưa đạt` -> khóa nút `Khóa cứng` |
| `FL09-S02` | `chief_accountant` · Desktop | Đóng sổ -> Dự phòng `229 / 352` | Bấm **Đề xuất trích lập dự phòng**, kiểm bảng tuổi nợ `2293` (`TT48`), HTK `2294` (từ `inventory`), đầu tư `2291/2292` và bảo hành `352`, điều chỉnh số liệu có thuyết minh rồi bấm **Ghi sổ dự phòng** | Tỷ lệ `30/50/70/100%` theo §1.5; cho phép ghi nhận hoàn nhập nếu dự phòng cũ lớn hơn mức mới | Sinh bút toán `Nợ 642/632/635 / Có 229x/352` hoặc hoàn nhập đối ứng, lưu bảng tính dự phòng | Bảng tính dự phòng đính kèm vào bước 5 Checklist | `inventory` tắt -> phần `2294` cho nhập tay kèm giải trình |
| `FL09-S03` | `chief_accountant` · Desktop | Đóng sổ -> Thuế TNDN Hiện hành & Hoãn lại | Nhập các khoản điều chỉnh vĩnh viễn/tạm thời và lỗ kết chuyển, bấm **Tính thuế TNDN** rồi **Ghi sổ thuế** | Áp dụng thuế suất TNDN (mặc định `20%`); công thức §1.5 | Sinh bút toán thuế hiện hành (`8211/3334`) và thuế hoãn lại (`243/347/8212`), lưu bảng tính đối chiếu | Bước 6 chuyển `Đạt`, hiển thị rõ LNKT, LN tính thuế và thuế hoãn lại | Thuế suất âm hoặc `> 100%` -> lỗi inline |
| `FL09-S04` | `chief_accountant` · Desktop | Đóng sổ -> Kết chuyển Lãi/Lỗ `911` | Bấm **Chạy kết chuyển xác định KQKD**, xem trước bảng `511/515/711 -> 911`, `632/635/641/642/811/821 -> 911` và `911 -> 4212`, bấm **Xác nhận ghi sổ** | Đảm bảo không còn bút toán nháp/lỗi chưa xử lý trong kỳ | Sinh chứng từ kết chuyển tự động đưa toàn bộ TK loại 5,6,7,8,9 về số dư `0`, cập nhật `4212` | Bảng số dư TK doanh thu/chi phí cuối kỳ = `0`, hiện rõ LNST kỳ | Còn bút toán nháp -> cảnh báo/chặn kết chuyển |
| `FL09-S05` | `chief_accountant`, `cfo_director` · Desktop | Đóng sổ -> Hồ sơ Kiểm kê & Khóa kỳ | Đính kèm Biên bản kiểm kê quỹ `08a-TT`, thư xác nhận NH, biên bản kiểm kê kho/TSCĐ, đối chiếu công nợ; bấm **Khóa mềm** hoặc **Khóa cứng kỳ** | `Khóa cứng` yêu cầu đủ 8/8 bước `Đạt` và CFO xác nhận | Cập nhật `acc_fiscal_periods.status = HARD_LOCKED`, ghi log Tầng 1/2 `CRITICAL` | Toàn bộ thao tác ghi/đảo vào kỳ này bị khóa cứng 100% | Thiếu bước kiểm tra -> chặn `409` chỉ rõ bước còn thiếu |

### 3.10. `FL10` — Hồ Sơ Báo Cáo Tài Chính (`B01/B02/B03/B09`) & Điều Chỉnh Kiểm Toán (`AJE/RJE`)
- **Mục tiêu:** Đóng gói trọn bộ hồ sơ BCTC phục vụ nộp cơ quan quản lý và kiểm toán độc lập qua vòng đời 3 trạng thái.
- **Điều kiện tiên quyết:** Đã chạy bước kết chuyển `911 -> 4212` của kỳ báo cáo.
- **Kết quả sau luồng:** Bộ BCTC cân bằng `B01`/`B03` (trực & gián tiếp), `30+` biểu `B09-DN`, bảng đối chiếu Trước/Sau Kiểm toán và file đóng quyển.
- **Liên kết:** `US-ACC-22`, `US-ACC-28`, `BR-A20`, `BR-A21`, `AC-16`, `AC-25`.

```mermaid
flowchart LR
    S01["FL10-S01: Khởi tạo & Check cân bằng"] --> S02["FL10-S02: Rà soát B01/B02/B03/B09"]
    S02 --> S03["FL10-S03: Duyệt 3 cấp Tự lập"]
    S03 --> S04["FL10-S04: Nhập AJE/RJE Kiểm toán"]
    S04 --> S05["FL10-S05: Đối chiếu Trước-Sau KT"]
    S05 --> S06["FL10-S06: Duyệt & Đóng quyển"]
```

**Bảng Thao Tác Chi Tiết (`FL10`):**

| Mã thao tác (OP ID) | Vai trò & Nền tảng | Điểm vào / Ngữ cảnh màn hình | Thao tác cụ thể của người dùng | Dữ liệu đầu vào & Ràng buộc nghiệp vụ | Xử lý hệ thống & Tích hợp | Kết quả hiển thị & Trạng thái sau thao tác | Nhánh lỗi & Ngoại lệ |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL10-S01` | `gl_accountant`, `chief_accountant` · Desktop | Hồ sơ BCTC -> Ngăn Tạo mới | Chọn loại kỳ (`Tháng/Quý/Bán niên/Năm`), bật chế độ **Tách ngắn/dài hạn theo lịch đáo hạn**, bấm **Khởi tạo Hồ sơ BCTC** | Kỳ báo cáo hợp lệ; tự đọc lịch đáo hạn vay (`341/343`) & công nợ (`<= 12 tháng` vs `> 12 tháng`) | Sinh snapshot `SELF_PREPARED`, chạy kiểm tra cân bằng `B01` và `B03` (trực & gián tiếp) theo §1.5 | Tạo bản ghi Hồ sơ BCTC hiển thị huy hiệu `Cân bằng` hoặc cảnh báo chênh lệch | Bất cân `B01` / `B03` -> gắn banner đỏ khóa phát hành |
| `FL10-S02` | `gl_accountant`, `chief_accountant` · Desktop | Hồ sơ BCTC -> Không gian `B01..B09` | Chuyển qua từng thẻ **`B01-DN`**, **`B02-DN` (kèm EPS)**, **`B03-DN Trực tiếp`**, **`B03-DN Gián tiếp`**, **`B09-DN (30+ biểu)`**; nhấp số liệu để drill-down chứng từ nguồn; bổ sung lời thuyết minh | Tự động đổ số liệu từ Sổ cái, TSCĐ, Dự phòng, Vay, Thuế, Vốn CSH | Lưu ghi chú thuyết minh theo mã biểu `B09` mà không sửa tay số tự động (sai phải điều chỉnh qua bút toán) | Toàn bộ 4 thành phần BCTC + 30+ biểu thuyết minh hiển thị đồng nhất 1 nguồn số | Mất cân bằng giữa bảng `B09` và `B01` -> báo mã chỉ tiêu lệch |
| `FL10-S03` | `gl_accountant`, `chief_accountant`, `cfo_director` · Desktop | Hồ sơ BCTC -> Thanh Phê duyệt | Thực hiện lần lượt 3 bước ký duyệt điện tử: **Người lập biểu -> Kế toán trưởng -> Tổng Giám đốc**, chốt bản `Tự lập` | `Maker != Checker`, đầy đủ 3 vai trò theo `workflow`; `B01` & `B03` phải cân bằng | Khóa snapshot `PUBLISHED_PRE_AUDIT` (bất biến), gắn dấu thời gian & chữ ký; kích hoạt kiểm tra ngưỡng `TT96` (nếu IPO) | Trạng thái `Đã phát hành (Tự lập)`, khóa sửa dữ liệu nền | Bất cân -> chặn duyệt `409`; tự ký 2 cấp -> `403 SoD` |
| `FL10-S04` | `external_auditor`, `chief_accountant` · Desktop | Hồ sơ BCTC -> Thẻ Điều chỉnh `AJE/RJE` | Chuyển Hồ sơ sang `Đang kiểm toán`; nhập bút toán điều chỉnh (`AJE`) hoặc phân loại lại (`RJE`) do kiểm toán đề xuất, đính kèm biên bản; KTT & CFO duyệt | Cấm ghi đè mất snapshot `Tự lập`; `AJE/RJE` phải cân `Nợ == Có` | Lưu vào bảng lớp mở rộng `acc_audit_adjustments` tách khỏi Sổ chính thức trước khi duyệt đồng bộ cuối năm | Bút toán `AJE/RJE` hiển thị ở lớp điều chỉnh kiểm toán, đánh số `#AJE-01`, `#RJE-01` | Lệch Nợ/Có -> chặn `400`; tự duyệt -> `403 SoD` |
| `FL10-S05` | `chief_accountant`, `cfo_director`, `external_auditor` · Desktop | Hồ sơ BCTC -> Thẻ So sánh Trước/Sau KT | Xem bảng đối chiếu 3 cột: **Tự lập | Tổng AJE/RJE | Sau kiểm toán (% chênh lệch)** cho `B01/B02/B03` | Tự động đánh dấu đỏ nếu `|ΔLNST| >= 5%` (`TT96/2020`) | Đối chiếu động từ snapshot `PUBLISHED_PRE_AUDIT` + `acc_audit_adjustments` | Hiện rõ từng chỉ tiêu thay đổi & nút mở nhanh công văn giải trình `TT96` nếu vượt 5% | Chưa có `AJE/RJE` -> chênh lệch = `0` |
| `FL10-S06` | `chief_accountant`, `cfo_director` · Desktop | Hồ sơ BCTC -> Phát hành & Đóng quyển | Duyệt 3 cấp phiên bản `AUDITED_PUBLISHED`, bấm **Đóng quyển Hồ sơ BCTC** (PDF/DOCX/XLSX, tùy chọn song ngữ Việt-Anh) qua Ngăn `doc-output` | Bắt buộc cân bằng `B01` và `B03` ở số sau kiểm toán | Khóa bất biến `AUDITED_PUBLISHED`, gọi `DocumentOutputApi` render bộ BCTC đóng quyển + `QR Verify` | Tải được file đóng quyển hoàn chỉnh; trạng thái `Đã kiểm toán & Phát hành` | Bất cân sau KT -> chặn `409`; `document-template` tắt -> khóa nút xuất |

### 3.11. `FL11` — Vốn Cổ Phần, `ESOP`, `EPS (VAS 30)` & Bên Liên Quan (`RPT — VAS 26`)
- **Mục tiêu:** Đáp ứng quản trị vốn cổ phần và kiểm soát giao dịch bên liên quan cho công ty cổ phần / đã IPO (`is_public_listed_company = true`).
- **Điều kiện tiên quyết:** Đã bật cờ `is_public_listed_company` trong Cài đặt.
- **Kết quả sau luồng:** Tính chính xác `Basic/Diluted EPS`, kiểm soát chặt `RPT` bằng Nghị quyết HĐQT và tự xuất thuyết minh thù lao HĐQT/TGĐ/BKS.
- **Liên kết:** `US-ACC-23`, `US-ACC-24`, `BR-A23`, `AC-17`, `AC-25`.

```mermaid
flowchart LR
    S01["FL11-S01: Vốn/ESOP/Cổ phiếu quỹ/Cổ tức"] --> S02["FL11-S02: Tính Basic & Diluted EPS"]
    S03["FL11-S03: Danh bạ RPT VAS 26"] --> S04["FL11-S04: Chặn RPT thiếu Nghị quyết"]
    S04 --> S05["FL11-S05: Thuyết minh RPT & Thù lao"]
```

**Bảng Thao Tác Chi Tiết (`FL11`):**

| Mã thao tác (OP ID) | Vai trò & Nền tảng | Điểm vào / Ngữ cảnh màn hình | Thao tác cụ thể của người dùng | Dữ liệu đầu vào & Ràng buộc nghiệp vụ | Xử lý hệ thống & Tích hợp | Kết quả hiển thị & Trạng thái sau thao tác | Nhánh lỗi & Ngoại lệ |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL11-S01` | `chief_accountant`, `cfo_director` · Desktop | Vốn & IPO -> Sổ Vốn Cổ phần | Bấm **Ghi nhận biến động vốn**, chọn loại (`Tăng vốn/IPO`, `ESOP`, `Mua/Bán cổ phiếu quỹ 419`, `Chi cổ tức tiền/CP`), nhập số cổ phiếu, mệnh giá, giá phát hành & chi phí phát hành (`4112`), gửi duyệt | Ngày hiệu lực, số Nghị quyết ĐHĐCĐ/HĐQT đính kèm | Lưu `acc_equity_events`, hạch toán tự động `4111/4112/419/421/3388` (trừ trực tiếp chi phí IPO vào `4112`) | Bảng biến động VCSH và số cổ phiếu lưu hành cập nhật chính xác theo từng ngày | Thiếu Nghị quyết -> lỗi inline; số CP âm -> `400` |
| `FL11-S02` | `chief_accountant` · Desktop | Vốn & IPO -> Thẻ Tính `EPS` | Chọn kỳ báo cáo, nhập mức trích Quỹ KTPL (`353`) dự kiến, cổ tức ưu đãi (nếu có) và công cụ pha loãng (`ESOP`/trái phiếu chuyển đổi), bấm **Tính EPS** | Theo công thức `VAS 30` (§1.5) dùng số cổ phiếu bình quân gia quyền theo ngày | Lưu `acc_eps_calculations`, đẩy trực tiếp `Basic EPS` & `Diluted EPS` sang chỉ tiêu `B02-DN` | Hiển thị chi tiết tử số, mẫu số bình quân gia quyền và hai chỉ số `EPS` | Mẫu số = `0` -> chặn `400` |
| `FL11-S03` | `board_ir_audit_committee`, `chief_accountant` · Desktop | Tuân thủ IPO -> Danh bạ Bên liên quan (`RPT`) | Bấm **Thêm bên liên quan**, chọn đối tác/cá nhân (HĐQT, TGĐ, BKS, cổ đông `>=5%`, công ty mẹ/con/liên kết), mối quan hệ & ngưỡng cần Nghị quyết HĐQT | Gắn `partner_id`/`employee_id`, ngày bắt đầu & kết thúc quan hệ | Lưu `acc_related_parties`, tự gắn cờ `is_related_party` khi phát sinh chứng từ | Danh bạ `RPT` hoạt động, mọi giao dịch với đối tác này tự động được gắn nhãn | Trùng đối tác đang hoạt động -> `409` |
| `FL11-S04` | `accountant_ap_ar`, `board_ir_audit_committee` · Desktop | Đề nghị Chi / Hợp đồng -> Kiểm soát `RPT` | Khi lập hoặc duyệt giao dịch với đối tác `RPT` vượt ngưỡng điều lệ, hệ thống khóa nút duyệt và yêu cầu nhập **Số/Ngày Nghị quyết HĐQT/ĐHĐCĐ** + tải file đính kèm | Kiểm tra lũy kế giao dịch `RPT` cùng đối tác trong kỳ so với ngưỡng cấu hình | Nếu thiếu Nghị quyết hợp lệ chặn `409 RPT_RESOLUTION_REQUIRED`, ghi log kiểm soát | Mở khóa duyệt chi sau khi đính kèm Nghị quyết hợp lệ | Bỏ trống số/file Nghị quyết -> chặn cứng |
| `FL11-S05` | `chief_accountant`, `board_ir_audit_committee` · Desktop | Tuân thủ IPO -> Thẻ Thuyết minh `RPT` & Thù lao | Chọn kỳ báo cáo, kiểm tra bảng tổng hợp doanh số mua/bán/vay/bảo lãnh + số dư cuối kỳ từng bên liên quan (không bù trừ ẩn) và bảng thù lao cá nhân HĐQT/TGĐ/BKS, bấm **Đồng bộ sang `B09-DN`** | Dữ liệu thù lao đọc từ `payroll` (nếu bật) hoặc nhập tay bảng kê được duyệt | Đẩy trực tiếp vào phụ lục thuyết minh `B09-DN` của Hồ sơ BCTC kỳ | Hai bảng thuyết minh sẵn sàng in trong bộ BCTC đóng quyển | `payroll` tắt -> hiển thị chế độ nhập bảng thù lao thủ công |

### 3.12. `FL12` — Hợp Nhất `TT202`, `Segment (VAS 28)`, `CBTT TT96`, Vốn IPO & `VAS <-> IFRS`
- **Mục tiêu:** Tự động hóa các báo cáo chuyên sâu của doanh nghiệp niêm yết và tập đoàn đa công ty con trên lớp dữ liệu tách biệt khỏi sổ thuế `VAS`.
- **Điều kiện tiên quyết:** Đã bật cờ `is_public_listed_company = true` (hoặc chế độ tập đoàn đa pháp nhân).
- **Kết quả sau luồng:** BCTC Hợp nhất `TT202`, Báo cáo bộ phận `VAS 28`, Công văn giải trình `TT96`, Báo cáo vốn IPO và bảng `VAS-IFRS`.
- **Liên kết:** `US-ACC-25..27`, `BR-A22`, `BR-A24`, `AC-18`, `AC-25`.

```mermaid
flowchart LR
    S01["FL12-S01: Mẹ-Con & NCI"] --> S02["FL12-S02: Loại trừ nội bộ TT202"]
    S02 --> S03["FL12-S03: Báo cáo bộ phận VAS 28"]
    S02 --> S04["FL12-S04: Lịch CBTT & Công văn TT96"]
    S04 --> S05["FL12-S05: Giải ngân Vốn IPO"]
    S04 --> S06["FL12-S06: Lớp VAS <-> IFRS"]
```

**Bảng Thao Tác Chi Tiết (`FL12`):**

| Mã thao tác (OP ID) | Vai trò & Nền tảng | Điểm vào / Ngữ cảnh màn hình | Thao tác cụ thể của người dùng | Dữ liệu đầu vào & Ràng buộc nghiệp vụ | Xử lý hệ thống & Tích hợp | Kết quả hiển thị & Trạng thái sau thao tác | Nhánh lỗi & Ngoại lệ |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL12-S01` | `cfo_director`, `chief_accountant` · Desktop | Hợp nhất `TT202` -> Cấu trúc Tập đoàn | Thêm công ty con/liên kết, nhập `% sở hữu`, `% quyền biểu quyết` và tỷ lệ `NCI`; bật gắn cờ `is_intercompany` cho đối tác nội bộ | Tổng tỷ lệ sở hữu + `NCI` = `100%` | Lưu `acc_group_entities`, tự động đánh dấu mọi giao dịch phát sinh với đối tác nội bộ | Sơ đồ sở hữu và danh sách cặp đối chiếu nội bộ (`IC`) | Tỷ lệ `> 100%` -> lỗi inline |
| `FL12-S02` | `chief_accountant`, `cfo_director` · Desktop | Hợp nhất `TT202` -> Workspace Hợp nhất | Chọn kỳ hợp nhất, bấm **Ghép cặp nội bộ**, kiểm doanh thu-giá vốn nội bộ, công nợ `131-331` nội bộ và lãi chưa thực hiện trong tồn kho cuối kỳ, duyệt **Bút toán Loại trừ** -> xuất **BCTC Hợp nhất** | Bút toán loại trừ nằm trên Extension Ledger `TT202`, không sửa sổ riêng `VAS` của công ty thành viên | Tự sinh bảng cộng ngang + cột Loại trừ + cột Hợp nhất + tách dòng `NCI` | Xuất song song **BCTC Riêng** và **BCTC Hợp nhất** cân bằng | Chênh lệch đối chiếu nội bộ `!= 0` -> gắn cảnh báo vàng cần rà soát |
| `FL12-S03` | `chief_accountant`, `cfo_director` · Desktop | Báo cáo -> Bộ phận (`VAS 28`) | Chọn trục phân tích (`Lĩnh vực kinh doanh` / `Khu vực địa lý`) và kỳ báo cáo, bấm **Tổng hợp** | Lấy từ chiều `business_segment_id` / `geographic_region_id` trên bút toán | Tổng hợp doanh thu thuần, giá vốn, LN bộ phận, tài sản & nợ phải trả bộ phận; đối khớp tổng với `B01`/`B02` | Bảng `VAS 28` kèm dòng `Chênh lệch chưa phân bổ` nếu có | Chưa gắn segment -> gom vào dòng `Khác / Chưa phân bổ` |
| `FL12-S04` | `board_ir_audit_committee`, `chief_accountant` · Desktop | Tuân thủ IPO -> Lịch `CBTT TT96/2020` | Xem hạn nộp (`Quý 20/30d`, `Bán niên 45/60d`, `Năm 90d`); khi chạm ngưỡng `>=10% YoY`, `Lãi <-> Lỗ` hoặc `>=5% Sau KT`, bấm **Tạo công văn giải trình `TT96`**, bổ sung nguyên nhân, duyệt & xuất PDF | Kiểm tra tự động 3 điều kiện §1.5; số liệu bóc tách tự động từ `B02-DN` | Tạo bản ghi `acc_disclosure_filings`, gọi `DocumentOutputApi` xuất mẫu `ACC_TPL_TT96_EXPLAIN` | Cảnh báo đếm ngược hạn nộp + bản dự thảo Công văn giải trình đầy đủ bảng số liệu | Chạm ngưỡng nhưng chưa lập công văn -> nhắc đỏ qua `in-app-notification` |
| `FL12-S05` | `chief_accountant`, `cfo_director` · Desktop | Vốn & IPO -> Tiến độ Sử dụng Vốn IPO | Khai báo các **Hạng mục Bản cáo bạch** và hạn mức giải ngân từng hạng mục; khi chi từ TK vốn IPO, bắt buộc gắn `ipo_proceed_item_id`; xuất **Báo cáo 6 tháng** | Chặn chi vượt hạn mức hoặc sai mục đích khi chưa có Nghị quyết ĐHĐCĐ điều chỉnh | Theo dõi tách biệt số dư TK vốn IPO so với vốn lưu động SXKD, lũy kế thực chi theo hạng mục | Biểu đồ tiến độ `%` giải ngân từng hạng mục + Báo cáo định kỳ 6 tháng | Chi sai/vượt hạng mục -> chặn `409` |
| `FL12-S06` | `chief_accountant`, `cfo_director` · Desktop | Báo cáo -> Lớp `VAS <-> IFRS` | Bấm **Thêm bút toán điều chỉnh IFRS**, chọn chuẩn mực (`IFRS 16`, `IFRS 15`, `IFRS 9 ECL`), nhập Nợ/Có điều chỉnh & duyệt; bấm **Xuất bảng chuyển đổi song ngữ** | Lưu hoàn toàn trên `acc_ifrs_adjustments`, **cấm** làm biến đổi sổ thuế `VAS` | Tính cột `VAS | IFRS Adjustments | IFRS Balance` song ngữ Việt - Anh | Bảng chuyển đổi song ngữ xuất PDF/XLSX qua `document-template` | Lệch Nợ/Có điều chỉnh IFRS -> chặn `400` |

### 3.13. `FL13` — Kiểm Toán 4 Tầng (`Audit & Lineage`) & Chính Sách Tenant
- **Mục tiêu:** Cung cấp khả năng truy vết bất biến 4 tầng cho kiểm toán và cấu hình chính sách tài chính trung tâm.
- **Điều kiện tiên quyết:** Người dùng có quyền đọc kiểm toán hoặc `tenant_admin`/`cfo_director`.
- **Kết quả sau luồng:** Xem trọn 4 tầng lịch sử trên mọi chứng từ; chính sách Tenant lưu & xóa cache Redis tức thì.
- **Liên kết:** `US-ACC-29`, `US-ACC-30`, `BR-A01`, `BR-A17`, `AC-19`, `AC-20`, `AC-24`.

```mermaid
flowchart LR
    S01["FL13-S01: Drawer Audit 4 tầng"] --> S02["FL13-S02: Lưu chính sách Tenant"]
```

**Bảng Thao Tác Chi Tiết (`FL13`):**

| Mã thao tác (OP ID) | Vai trò & Nền tảng | Điểm vào / Ngữ cảnh màn hình | Thao tác cụ thể của người dùng | Dữ liệu đầu vào & Ràng buộc nghiệp vụ | Xử lý hệ thống & Tích hợp | Kết quả hiển thị & Trạng thái sau thao tác | Nhánh lỗi & Ngoại lệ |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL13-S01` | `external_auditor`, `chief_accountant`, `cfo_director` · Desktop | Mọi chứng từ -> Ngăn `?drawer=audit` | Nhấp **Lịch sử & Kiểm toán**; chuyển 4 thẻ: **Lịch sử duyệt**, **Khác biệt trước/sau**, **Chuỗi liên kết nguồn (`Lineage`)**, **Sổ cái / `Storno`** | `entityType`, `entityId` hợp lệ thuộc `tenant_id` hiện tại | Đọc 4 bảng bất biến (`acc_approval_logs`, `acc_field_audit_diffs`, `acc_document_lineage`, `acc_journal_lines`) | Ngăn xếp trượt bên phải hiển thị đủ 4 tầng, có link nhấp nhảy tới chứng từ gốc liên module | Thiếu quyền -> ẩn nút/403 |
| `FL13-S02` | `tenant_admin`, `cfo_director` · Desktop | Cài đặt Kế toán -> Chính sách | Chỉnh kiểm tra âm quỹ, ngưỡng `DOA`/`4-Eyes`, trần tạm ứng `141`, cờ `is_public_listed_company` và tùy chọn `sod_relaxed_small_team` (nếu đội `<2` người), bấm **Lưu cấu hình** | Bật `sod_relaxed_small_team` bắt buộc nhập lý do `>= 20` ký tự | Lưu `acc_tenant_policies`, ghi diff Tầng 2 (`CRITICAL` nếu đổi `SoD`), xóa cache Redis `policy` | Toast thành công, menu các tính năng IPO ẩn/hiện ngay theo cờ `is_public_listed_company` | Thiếu lý do khi nới `SoD` -> lỗi inline `400` |

### 3.14. `FL14` — Biểu Mẫu Động (`form`) & Kết Xuất / `VietQR` / Email (`document-template`)
- **Mục tiêu:** Cho phép tùy biến trường mở rộng an toàn và ủy thác 100% việc in ấn/đóng quyển/gửi email cho `document-template` (Sprint 16).
- **Điều kiện tiên quyết:** Module `form` và/hoặc `document-template` đang `ACTIVE`.
- **Kết quả sau luồng:** Form 3 tầng giữ nguyên trường lõi; bản in có `VietQR`, `Watermark` trạng thái, `QR Verify` và ghi vết `Reprint Log`.
- **Liên kết:** `US-ACC-31`, `US-ACC-32`, `BR-A18`, `BR-A19`, `AC-21`, `AC-22`.

```mermaid
flowchart LR
    S01["FL14-S01: Mở cấu hình Form 3 tầng"] --> S02["FL14-S02: Render đúng form_version"]
    S02 --> S03["FL14-S03: Drawer doc-output & Reprint Log"]
```

**Bảng Thao Tác Chi Tiết (`FL14`):**

| Mã thao tác (OP ID) | Vai trò & Nền tảng | Điểm vào / Ngữ cảnh màn hình | Thao tác cụ thể của người dùng | Dữ liệu đầu vào & Ràng buộc nghiệp vụ | Xử lý hệ thống & Tích hợp | Kết quả hiển thị & Trạng thái sau thao tác | Nhánh lỗi & Ngoại lệ |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL14-S01` | `tenant_admin` · Desktop | Cài đặt Kế toán -> Biểu mẫu | Bấm **Mở thiết kế biểu mẫu** bên cạnh 1 trong 8 form tài chính mặc định để cấu hình cấp Tenant/Chi nhánh | Khóa cứng `System Locked Core Fields` (số tiền, quỹ, Nợ/Có, đối tác, ngày hạch toán, cờ `RPT`/Nội bộ) | Điều hướng sang `/apps/form` (module `form`) với `moduleKey=accounting` | Chỉnh sửa/thêm trường phụ lưu vào `custom_fields_data JSONB` không chạm core | Module `form` tắt -> khóa nút mở, báo fallback form lõi |
| `FL14-S02` | `accountant_ap_ar`, `cashier` · Desktop & Mobile | Mọi ngăn chi tiết chứng từ | Mở lại chứng từ đã lưu từ phiên bản form cũ để xem/in | Đọc `form_id`, `form_version` gắn trên chứng từ | Gọi `FormDefinitionQueryApi` (in-process) dựng lại đúng cấu trúc trường tại thời điểm lập | Dữ liệu trường mở rộng hiển thị đầy đủ nhãn & giá trị lịch sử | Mất định nghĩa version cũ -> hiển thị JSON key-value đã localize an toàn |
| `FL14-S03` | `accountant_ap_ar`, `cashier`, `chief_accountant` · Desktop & Mobile | Mọi chứng từ / BCTC -> Ngăn `?drawer=doc-output` | Chọn mẫu in (`01-TT`..`05-TT`, `UNC`, `S07-DN`, `BCTC`, `TT96`), định dạng (`PDF/DOCX/XLSX`), bấm **Tải tệp / In** hoặc **Gửi email** | Tự động chèn `VietQR`, `Watermark` (`BẢN NHÁP` / `ĐÃ CHI TIỀN` / `BẢN SAO LẦN N` / `ĐÃ ĐẢO`) và `QR Verify` | Gọi `DocumentOutputApi` / `DocumentEmailApi`; tăng bộ đếm `reprint_count` và ghi `Reprint Audit Log` | Xem trước trực tiếp / tải xuống tệp có watermark chính xác theo trạng thái | `document-template` tắt -> khóa nút xuất, hiển thị thông báo rõ |

### 3.15. `FL15` — Trải Nghiệm Di Động Ionic (`390x844px`, `>= 40px`)
- **Mục tiêu:** Đảm bảo 5 tác vụ hiện trường tối giản chạy mượt trên điện thoại với vùng chạm `>= 40px`, `overflow = 0`.
- **Điều kiện tiên quyết:** Thiết bị mobile emulating `390x844px`; tài khoản có quyền tương ứng.
- **Kết quả sau luồng:** Xem thanh khoản, lập đề nghị/chụp hóa đơn hoàn ứng, duyệt `DOA`, xác nhận xuất quỹ kèm chữ ký và chia sẻ PDF.
- **Liên kết:** `US-ACC-06`, `US-ACC-08`, `US-ACC-10`, `US-ACC-11`, `BR-A04`, `BR-A17`, `AC-24`, `AC-27`.

```mermaid
flowchart LR
    S01["FL15-S01: Thanh khoản nhanh"] --> S02["FL15-S02: Đề nghị & Ảnh hóa đơn"]
    S02 --> S03["FL15-S03: Duyệt nhanh DOA"]
    S03 --> S04["FL15-S04: Xuất quỹ & Chữ ký"]
    S04 --> S05["FL15-S05: Action Sheet PDF"]
```

**Bảng Thao Tác Chi Tiết (`FL15`):**

| Mã thao tác (OP ID) | Vai trò & Nền tảng | Điểm vào / Ngữ cảnh màn hình | Thao tác cụ thể của người dùng | Dữ liệu đầu vào & Ràng buộc nghiệp vụ | Xử lý hệ thống & Tích hợp | Kết quả hiển thị & Trạng thái sau thao tác | Nhánh lỗi & Ngoại lệ |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL15-S01` | `cfo_director`, `chief_accountant` · Mobile | Tab Mobile -> Tổng quan | Mở trang chính di động, vuốt xem 5 chỉ số thanh khoản rút gọn và lịch sử thu/chi gần nhất | Giữ `overflow = 0`, mọi control `>= 40px` | Gọi `GET /api/v1/accounting/overview` | 5 thẻ gọn gàng + danh sách 10 giao dịch gần nhất | Mất mạng -> trạng thái lỗi + nút `Thử lại` |
| `FL15-S02` | `employee` · Mobile | Tab Mobile -> Đề nghị & Hoàn ứng | Bấm **Tạo đề nghị / Hoàn ứng**, chụp ảnh trực tiếp hóa đơn/vé từ camera, nhập số tiền/mục đích, bấm **Gửi duyệt** | Kiểm dung lượng ảnh & số tiền `> 0`; dùng form động đã publish | Upload ảnh an toàn, tạo `acc_payment_requests` hoặc `acc_expense_claims` và gửi `workflow` | Thẻ chứng từ hiện ở trạng thái `Chờ duyệt` kèm ảnh thumbnail | Ảnh lỗi / quá kích thước -> báo lỗi inline dưới ô ảnh |
| `FL15-S03` | `dept_manager`, `chief_accountant`, `cfo_director` · Mobile | Tab Mobile -> Cần tôi duyệt | Mở thẻ cần duyệt (Đề nghị chi, Tạm ứng, `RPT`, Hồ sơ BCTC/CBTT), xem tóm tắt, bấm **Phê duyệt** hoặc **Từ chối** | Kiểm `SoD` + `RPT` Nghị quyết như trên Desktop | Gọi API quyết định `workflow` + ghi log Tầng 1 | Thẻ biến khỏi hàng đợi chờ duyệt, cập nhật số đếm badge | Vi phạm `SoD` -> chặn `403` hiển thị thông báo rõ |
| `FL15-S04` | `cashier` · Mobile | Tab Mobile -> Quầy Thủ quỹ | Mở hoặc quét mã QR trên Phiếu Chi đã duyệt, cho người nhận tiền ký trực tiếp (`SIGNATURE`), bấm **Xác nhận đã xuất quỹ** | Đúng quỹ phụ trách, kiểm khả dụng & `4-Eyes` | Lưu chữ ký, chuyển `EXECUTED`, trừ quỹ thực tế & auto-post GL | Hiện dấu xác nhận `ĐÃ CHI TIỀN`, mở khóa nút in/chia sẻ PDF | Quét sai mã / khác tenant -> báo `404` rõ |
| `FL15-S05` | Tất cả vai trò được quyền · Mobile | Action Sheet `...` trên thẻ phiếu | Chạm nút `...` (`>= 40px`) -> chọn **Xem / Chia sẻ PDF** | Kiểm quyền đọc chứng từ | Mở `?drawer=doc-output` tối giản, gọi `DocumentOutputApi` render PDF kèm `Watermark` | Xem trước hoặc chia sẻ nhanh PDF qua ứng dụng thiết bị | `document-template` tắt -> khóa mục này kèm ghi chú |

### 3.16. `FL16` — Gói Khởi Tạo DN Nhỏ (`SME Starter Pack`) & Bộ Dữ Liệu Mẫu Test 2 Lớp
- **Mục tiêu:** Đảm bảo doanh nghiệp nhỏ bật module `accounting` dùng được ngay không phải cấu hình tay, và QA/chủ DN có dữ liệu mẫu test nạp/xóa an toàn tách biệt dữ liệu thật.
- **Điều kiện tiên quyết:** Module `accounting` được bật cho tenant mới.
- **Kết quả sau luồng:** Lớp A sẵn sàng 0 giao dịch giả; Lớp B (`Công ty Minh An`) nạp/xóa sạch `is_demo_data = true`.
- **Liên kết:** `US-ACC-34..37`, `BR-A25..28`, `AC-28..31`.

```mermaid
flowchart LR
    S01["FL16-S01: Tự động bootstrap Lớp A"] --> S02["FL16-S02: Readiness & Đồng bộ thiếu"]
    S02 --> S03["FL16-S03: Nạp mẫu Lớp B (Minh An)"]
    S03 --> S04["FL16-S04: Xóa sạch DEMO (giữ thật)"]
```

**Bảng Thao Tác Chi Tiết (`FL16`):**

| Mã thao tác (OP ID) | Vai trò & Nền tảng | Điểm vào / Ngữ cảnh màn hình | Thao tác cụ thể của người dùng | Dữ liệu đầu vào & Ràng buộc nghiệp vụ | Xử lý hệ thống & Tích hợp | Kết quả hiển thị & Trạng thái sau thao tác | Nhánh lỗi & Ngoại lệ |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL16-S01` | Hệ thống (tự động) | Cài đặt Kế toán -> Gói Khởi tạo SME | Không bấm tay; chạy tự động khi bật module `accounting` cho tenant | Idempotent (`ON CONFLICT DO NOTHING`); **0 giao dịch giả** | Chạy 6 seeders Lớp A (`Catalog`, `COA & Matrix`, `Policy`, `Form`, `DocumentTemplate`, `Workflow`) | 6 hạng mục hiển thị huy hiệu `Sẵn sàng` trên danh sách kiểm tra | Module phụ thuộc (`form`/`workflow`/`document-template`) tắt -> đánh dấu `Chờ đồng bộ` |
| `FL16-S02` | `tenant_admin` · Desktop | Cài đặt Kế toán -> Gói Khởi tạo SME | Xem **Bảng kiểm Sẵn sàng DN nhỏ (`SME Readiness Checklist`)**, bấm **Đồng bộ cấu hình mặc định còn thiếu** | Không ghi đè bản biểu mẫu/mẫu in/quy trình doanh nghiệp đã tự chỉnh | Gọi `POST /api/v1/accounting/settings/bootstrap-defaults` bổ sung chỉ phần còn thiếu | Hiển thị số lượng đã bổ sung theo từng nhóm (biểu mẫu, mẫu in, danh mục, COA, matrix, quy trình) | Lỗi DB -> rollback toàn bộ nhóm lỗi, giữ nguyên phần đã có |
| `FL16-S03` | `tenant_admin` · Desktop | Cài đặt Kế toán -> Gói Khởi tạo SME -> Ngăn Nạp mẫu | Bấm **Nạp dữ liệu mẫu dùng thử**, đọc xác nhận phạm vi (`Công ty TNHH TM & SX Minh An` — `DEMO-*`), bấm **Xác nhận nạp** | Cấm chạy tự động ở môi trường production; mọi bản ghi gắn `is_demo_data = true` | Gọi `POST /api/v1/accounting/settings/demo-data/seed` tạo bộ dữ liệu mẫu phủ `FL01`–`FL14` | Toast thành công, hiện số lượng bản ghi mẫu và nút `Xóa sạch dữ liệu mẫu` | Đã nạp trước đó -> trả trạng thái idempotent không nhân đôi |
| `FL16-S04` | `tenant_admin` · Desktop | Cài đặt Kế toán -> Gói Khởi tạo SME -> Ngăn Xóa mẫu | Bấm **Xóa sạch dữ liệu mẫu**, nhập cụm xác nhận ngắn, bấm **Xác nhận xóa** | CHỈ xóa các bản ghi `is_demo_data = true` thuộc `tenant_id` hiện tại | Gọi `POST /api/v1/accounting/settings/demo-data/reset` xóa đúng thứ tự FK các dòng `DEMO`, không chạm bản ghi thật | Báo số bản ghi mẫu đã xóa, giữ nguyên 100% dữ liệu thật và cấu hình Lớp A | Có dữ liệu thật tham chiếu trực tiếp vào mã `DEMO` -> báo cảnh báo rõ, chặn xóa phần bị ràng buộc |

---

## 4. Bộ Quy Tắc Nghiệp Vụ (`BR-A01`–`BR-A28`), Tình Huống Biên (`EC-01`–`EC-18`) & User Stories (`US-ACC-01`–`US-ACC-37`)

### 4.1. Quy Tắc Nghiệp Vụ (`BR-A01` – `BR-A28`)
- `BR-A01` đến `BR-A24`: **giữ nguyên 100% định nghĩa đã duyệt kèm `CONF-S17-001` v1.0** (Cô lập `tenant_id` & Scope; `BigDecimal` `NUMERIC(19,4)/(19,8)`; `SUM(debit)==SUM(credit)`; Tách Duyệt vs Thực xuất quỹ; Liquidity Guard; Append-only & Storno; Khóa kỳ 2 tầng; Dual-Mode nâng cấp hồi tố; Trần tạm ứng `141`; Xử lý chênh lệch hoàn ứng & liên thông `payroll`; Chống trùng sao kê `tx_hash`; Chuyển quỹ nội bộ loại trừ `B02`; Giới hạn gạch nợ & `AR-AP Offset`; Idempotency outbox; Chống trùng hóa đơn VAT; Khấu hao chống chạy đúp; `DOA/SoD` & `Maker-Checker`; Khóa Core Schema `form`; Ủy thác `document-template`; Cân bằng `B01/B03` & tách Ngắn/Dài hạn; Lớp `AJE/RJE`; Ngưỡng `TT96 >=10%/Lãi-Lỗ/>=5%`; Kiểm soát `RPT` & Vốn IPO; Tách lớp `VAS / TT202 / IFRS`).
- **`BR-A25` (Auto-Bootstrap Lớp A không giao dịch giả):** Bật module tự tạo đủ 6 nhóm cấu hình mặc định SME (8 form, 10 mẫu in, 8 danh mục, COA `TT133`/`TT200`, 18 quy tắc Matrix, 10 quy trình `accounting.*`), tuyệt đối không chèn giao dịch mẫu (`FL16-S01`, `FL16-S02`).
- **`BR-A26` (An toàn không ghi đè tùy biến):** Chạy lại `bootstrap-defaults` chỉ bổ sung mục thiếu, cấm ghi đè cấu hình Tenant đã chỉnh sửa (`FL16-S02`).
- **`BR-A27` (`SoD` đội siêu nhỏ có kiểm toán):** Mặc định `sod_relaxed_small_team = false`; chỉ khi `< 2` người duyệt mới được bật kèm lý do `>= 20` ký tự và ghi log kiểm toán Tầng 2 mức `CRITICAL` (`FL13-S02`).
- **`BR-A28` (Cách ly dữ liệu mẫu Lớp B):** Mọi dữ liệu mẫu dùng thử gắn `is_demo_data = true` / tiền tố `DEMO-*`; thao tác reset chỉ xóa `is_demo_data = true`, bảo toàn 100% dữ liệu thật (`FL16-S03`, `FL16-S04`).

### 4.2. Tình Huống Biên (`EC-01` – `EC-18`)
- `EC-01` đến `EC-14`: giữ nguyên 14 tình huống biên từ bản `v0.2` (trả gộp 5 hóa đơn/lệch phí lẻ; tiền đặt cọc `Prepayment`; hủy phiếu trước vs sau `EXECUTED`; nhân viên nghỉ việc còn nợ `141`; `Vendor Bill`/`Debit Note` bị đảo sau khi lập UNC nháp; lệch ngày chứng từ vs ngày thực chi qua tháng; bù trừ `AR-AP` ngoại tệ khác tỷ giá; mua `211/242` quên ghi tăng thẻ TSCĐ; nâng cấp hồi tố `Cashbook -> TT200`; in lại phiếu chi gắn `BẢN SAO LẦN N`; `AJE` sau khi đã phát hành tự lập; lãi chưa thực hiện tồn kho nội bộ `TT202`; đối tác `RPT` kiêm `AR-AP Offset`; khoản vay dài hạn đến hạn trả trong 12 tháng tới).
- **`EC-15` (Chạy bootstrap khi module `form`/`workflow`/`document-template` đang tắt):** không fail giao dịch; ghi trạng thái `Chờ đồng bộ` để người dùng bấm đồng bộ lại sau khi bật module phụ thuộc (`FL16-S01`, `FL16-S02`).
- **`EC-16` (Chứng từ thật vô tình tham chiếu tới tài khoản/danh mục `DEMO`):** lệnh reset chặn xóa riêng bản ghi bị tham chiếu và trả danh sách rõ ràng để không gãy khóa ngoại (`FL16-S04`).
- **`EC-17` (Hai thủ quỹ cùng bấm `Xác nhận đã chi` cho 1 phiếu chi):** khóa bi quan `SELECT ... FOR UPDATE` đảm bảo đúng 1 yêu cầu thắng, yêu cầu còn lại nhận `409` (`FL02-S05`).
- **`EC-18` (Nâng cấp `CASHBOOK_ONLY -> TT200` khi còn giao dịch thiếu ánh xạ khoản mục):** job hồi tố giữ an toàn giao dịch, dừng danh sách ngoại lệ cho kế toán bổ sung ánh xạ rồi chạy tiếp phần còn lại (`FL01-S01`).

### 4.3. Danh Sách 37 User Stories (`US-ACC-01` – `US-ACC-37`)
- **`US-ACC-01` – `US-ACC-33`:** giữ nguyên 33 user stories đã ánh xạ tại `ANL-S17-001` v0.2 (`FL01`–`FL15`).
- **`US-ACC-34`** (*Quản trị viên Tenant*): Tôi muốn bật module là có ngay **8 biểu mẫu & 10 mẫu in mặc định** để nhân viên dùng ngay không phải thiết kế từ đầu (`FL16-S01`, `AC-28`).
- **`US-ACC-35`** (*Kế toán trưởng*): Tôi muốn có sẵn **8 nhóm danh mục, COA `TT133`/`TT200`, 18 quy tắc định khoản và chính sách SME** kiểm tra được qua `SME Readiness Checklist` (`FL16-S02`, `AC-29`).
- **`US-ACC-36`** (*Chủ doanh nghiệp nhỏ*): Tôi muốn có sẵn **10 quy trình phê duyệt chuẩn SME** và tùy chọn nới lỏng `SoD` có kiểm toán khi công ty dưới 2 người duyệt (`FL13-S02`, `FL16-S01`, `AC-30`).
- **`US-ACC-37`** (*Admin / QA*): Tôi muốn nạp **Bộ dữ liệu mẫu Công ty Minh An** để trải nghiệm/kiểm thử trọn luồng rồi bấm **Xóa sạch dữ liệu mẫu** mà không ảnh hưởng dữ liệu thật (`FL16-S03`, `FL16-S04`, `AC-31`).

---

## 5. Yêu Cầu Giao Diện, Copy Nghiệp Vụ & Tiêu Chí Phi Chức Năng (`NFR Upfront`)

Tuân thủ [agent_ba.md](../../../../.agents/rules/agent_ba.md) §4–§5 và [ui_ux_standards.md](../../../../.agents/rules/ui_ux_standards.md) §7–§13:
1. **Copy thuần nghiệp vụ:** 100% nhãn, placeholder, tooltip, lỗi, empty/toast dùng ngôn ngữ người dùng cuối (`vi`/`en` parity 100%, 0 emoji Unicode, 0 thuật ngữ kỹ thuật như route, permission key, UUID, DB/SQL/API/outbox/JSON/XML).
2. **Header, Alignment & Data View:** mỗi màn đúng 1 `<h1>`; không lặp tiêu đề/phụ đề/breadcrumb; control desktop `32±1px`, mobile `>= 40px`; footer không che trường cuối; bảng cố định header/footer, mặc định `100` dòng/trang (`20/50/100/200`), ẩn/hiện & đổi thứ tự cột, menu chuột phải (fallback mobile `>= 40px`).
3. **Liên tục ngữ cảnh, URL & Static Cache:** key `openerp.ctx.v1.accounting.<tenantId>.<userId>`, URL-first `replaceUrl`, đồng bộ tab/filter/sort/page/drawer lên URL; ID ổn định duy nhất `accounting-*`; `index.html` & `/modules/**` `no-cache`, root asset hash `immutable`, served == local.
4. **Ma trận thao tác Desktop Web vs. Mobile Ionic (`390x844`):**

| Nhóm luồng / thao tác | Desktop (`1440x1000`, `1366x768`, `840x700`) | Mobile (`390x844`, low `911x433`) | Ghi chú phạm vi |
| :--- | :---: | :---: | :--- |
| `FL01`, `FL04`–`FL14`, `FL16` | Đầy đủ | Xem tóm tắt / khóa tác vụ nặng | Nghiệp vụ kế toán chuyên sâu giữ trên Desktop |
| `FL02` (Thanh khoản, Đề nghị, Duyệt, Xuất quỹ) | Đầy đủ | Rút gọn `>= 40px` (`FL15-S01..S04`) | Quét QR & ký nhận trực tiếp trên Mobile |
| `FL03` (Tạm ứng & Hoàn ứng `GRID`) | Đầy đủ | Đầy đủ chụp ảnh hóa đơn (`FL15-S02`) | Ảnh gửi thẳng từ camera |
| `FL14-S03` (Xem/Chia sẻ PDF) | Đầy đủ | Rút gọn Action Sheet (`FL15-S05`) | Có watermark & QR Verify |

### Ghi chú kỹ thuật (không hiển thị UI)
- Module #13 `accounting`, `@PersistenceUnit("pu-accounting")`, schema `public`, bảng `acc_*` + RLS `ENABLE/FORCE` fail-closed dưới `openerp_app`, Flyway `V12.18.0`/`V12.19.0`.
- Khóa bi quan `SELECT FOR UPDATE` trên `acc_cash_accounts` & `acc_fiscal_periods`; trigger `fn_acc_prevent_mutation()` chặn sửa/xóa trên các bảng ledger/audit/lineage; `AccSodGuard` luôn chuẩn hóa so sánh theo `userId`.

---

## Phụ Lục A — 8 Biểu Mẫu Mặc Định (`form`) & 10 Mẫu In/Email Mặc Định (`document-template`)

### A.1. 8 Biểu Mẫu Nhập Liệu Mặc Định (Lớp A)
| Mã biểu mẫu | Chứng từ áp dụng | Trường lõi bị khóa (`system_locked`) | Trường mở rộng SME sẵn dùng (`custom_fields_data`) |
| :--- | :--- | :--- | :--- |
| `ACC_PAY_REQ_FORM` | Đề nghị Thu / Chi (`05-TT`) | Loại thu/chi, đối tác, số tiền, tiền tệ, ngày, khoản mục, chiều phân tích, cờ `RPT`/Nội bộ | Mức độ khẩn, số hợp đồng tham chiếu, ghi chú giao nhận hóa đơn, tệp đính kèm |
| `ACC_RECEIPT_FORM` | Phiếu Thu (`01-TT`) | Quỹ nhận, đối tác, số tiền, ngày chứng từ, ngày thực thu | Tên người nộp tiền, địa chỉ người nộp, số chứng từ gốc kèm theo |
| `ACC_PAYMENT_FORM` | Phiếu Chi (`02-TT`) | Quỹ chi, đối tác, số tiền, ngày chứng từ, ngày thực chi | Tên người nhận tiền, số CCCD/chữ ký nhận (`SIGNATURE`), số chứng từ gốc |
| `ACC_BANK_ORDER_FORM` | Ủy nhiệm chi / Báo Nợ NH | TK nguồn, TK nhận, ngân hàng BIN, số tiền, nội dung CK | Mã tham chiếu ngân hàng, ưu tiên chuyển nhanh 24/7 |
| `ACC_ADVANCE_FORM` | Đề nghị Tạm ứng (`03-TT`) | Nhân viên, số tiền, dự án/phòng ban, ngày cam kết hoàn | Lịch trình công tác/mục tiêu chi, ghi chú bàn giao |
| `ACC_EXPENSE_CLAIM_FORM` | Bảng kê Hoàn ứng (`04-TT`) | Phiếu tạm ứng gốc, tổng chi hợp lệ, chênh lệch | Lưới `GRID` từng dòng chi phí (tách VAT + công thức tổng), ảnh hóa đơn (`IMAGE_UPLOAD`) |
| `ACC_JOURNAL_FORM` | Bút toán Tổng hợp / `AJE` | Ngày hạch toán, dòng Nợ/Có, số tiền, tiền tệ, chiều phân tích | Tài liệu chứng minh điều chỉnh, phân loại `AJE/RJE` (khi kiểm toán) |
| `ACC_FIXED_ASSET_FORM` | Thẻ TSCĐ / CCDC / `242` | Mã tài sản, nguyên giá, ngày ghi tăng, số tháng khấu hao, TK chi phí đích | Số seri/biển số, vị trí lắp đặt, nhà cung cấp bảo hành, ảnh tài sản |

### A.2. 10 Mẫu In & Email Mặc Định (`document-template`, Lớp A)
| Mã mẫu | Tên mẫu nghiệp vụ | Định dạng | Đặc tính động bắt buộc |
| :--- | :--- | :--- | :--- |
| `ACC_TPL_01TT` | Phiếu Thu (`Mẫu 01-TT`) | PDF / DOCX | Watermark trạng thái, `QR Verify`, số tiền bằng chữ |
| `ACC_TPL_02TT` | Phiếu Chi (`Mẫu 02-TT`) | PDF / DOCX | Watermark `ĐÃ CHI TIỀN`/`BẢN SAO LẦN N`, `QR Verify`, chữ ký nhận |
| `ACC_TPL_03TT` | Giấy đề nghị tạm ứng (`Mẫu 03-TT`) | PDF | Chữ ký phê duyệt điện tử đa cấp |
| `ACC_TPL_04TT` | Bảng thanh toán tạm ứng (`Mẫu 04-TT`) | PDF | Đổ lưới `GRID` chi phí & chênh lệch thừa/thiếu |
| `ACC_TPL_05TT` | Giấy đề nghị thanh toán (`Mẫu 05-TT`) | PDF | Nhúng `VietQR` động để quét chi nhanh |
| `ACC_TPL_UNC` | Ủy nhiệm chi Ngân hàng | PDF / XLSX | Xuất chuẩn nội dung & mã ngân hàng |
| `ACC_TPL_DEBT_CONFIRM` | Biên bản đối chiếu công nợ (`AR/AP`) | PDF + Email | Mail-Merge riêng từng đối tác, nhúng `VietQR` thanh toán |
| `ACC_TPL_CASHBOOK_S07` | Sổ Quỹ Tiền mặt (`S07-DN`) | PDF / XLSX | Đầu kỳ + Thu - Chi = Tồn cuối kỳ |
| `ACC_TPL_FS_PACKAGE` | Bộ Hồ sơ BCTC đóng quyển (`B01/B02/B03/B09`) | PDF / DOCX / XLSX | Hỗ trợ song ngữ Việt - Anh `VAS/IFRS`, mục lục tự động |
| `ACC_TPL_TT96_EXPLAIN` | Công văn giải trình chênh lệch `LNST (TT96)` | PDF / DOCX | Tự điền bảng chênh lệch doanh thu, giá vốn, chi phí, `LNST` |

---

## Phụ Lục B — 8 Nhóm Danh Mục, Cây TK Lõi, 18 Quy Tắc `Auto-Posting` & Chính Sách SME

### B.1. 8 Nhóm Danh Mục Mặc Định (`catalog` + seed nội bộ, Lớp A)
1. `ACC_CASHFLOW_CATEGORY`: Khoản mục Thu/Chi (`THU_BAN_HANG`, `THU_HOAN_UNG`, `THU_VAY`, `CHI_MUA_HANG`, `CHI_LUONG`, `CHI_VAN_PHONG`, `CHI_MARKETING`, `CHI_VAY_LAI`, `CHI_THUE`, `CHI_TSCD`).
2. `ACC_EXPENSE_GROUP`: Nhóm chi phí & P&L (`NVL`, `NHAN_CONG`, `SX_CHUNG`, `BAN_HANG`, `QUAN_LY`, `TAI_CHINH`, `KHAC`).
3. `ACC_VN_BANK_BIN`: Danh mục ngân hàng Việt Nam kèm mã BIN `NAPAS 247` (`VCB`, `TCB`, `ACB`, `BIDV`, `MB`, `VPB`, `CTG`, `STB`, `TPB`, `SHB`).
4. `ACC_VAT_TAX_CODE`: Thuế suất GTGT (`VAT0`, `VAT5`, `VAT8`, `VAT10`, `KCT`, `KKKNT`).
5. `ACC_PAYMENT_METHOD`: Phương thức thanh toán (`CASH`, `BANK_TRANSFER`, `VIETQR`, `CARD`, `COD`).
6. `ACC_ASSET_CATEGORY`: Nhóm TSCĐ/CCDC/242 kèm khung số tháng khấu hao tham khảo `TT45` (Nhà cửa 120–300T, Máy móc 60–120T, Phương tiện 72–120T, Thiết bị IT 36–60T, CCDC 12–24T).
7. `ACC_ADJUSTMENT_REASON`: Lý do đảo chứng từ `Storno` / điều chỉnh / mở khóa kỳ (`NHAP_SAI_SO_TIEN`, `NHAP_SAI_DOI_TAC`, `TRUNG_CHUNG_TU`, `DIEU_CHINH_KIEM_TOAN`, `SUA_CHUA_SAU_DOI_SOAT`).
8. `ACC_B03_CASHFLOW_CODE`: Mã chỉ tiêu Lưu chuyển Tiền tệ `B03-DN` (`01`..`70` Trực tiếp & Gián tiếp).

### B.2. Cây TK Lõi `TT133`/`TT200` & 18 Quy Tắc `Auto-Posting Matrix` Mặc Định
- **Cây TK lõi:** seed đầy đủ bộ tài khoản chuẩn **Thông tư `133/2016/TT-BTC`** (cấp 1–2) và **Thông tư `200/2014/TT-BTC`** (nhóm `111, 112, 113, 131, 133, 138, 141, 151, 152, 154, 155, 156, 211, 213, 214, 229, 241, 242, 243, 331, 333, 334, 335, 338, 341, 343, 347, 352, 353, 411, 413, 414, 419, 421, 511, 515, 521, 621, 622, 627, 632, 635, 641, 642, 711, 811, 821, 911`).
- **18 quy tắc định khoản mặc định (`TT200` / tương đương `TT133`):** (1) Thu bán hàng `111/112 <-> 131`; (2) Doanh thu bán hàng `crm` `131 <-> 511, 3331`; (3) Hàng bán trả lại `crm` `5213, 3331 <-> 131`; (4) Xuất kho giá vốn `inventory` `632 <-> 156/155`; (5) Xuất NVL SX `621(154) <-> 152`; (6) Hóa đơn mua hàng `purchasing` `152/156, 1331 <-> 331`; (7) Hóa đơn dịch vụ `purchasing` `642/641/627, 1331 <-> 331`; (8) `Landed Cost` `152/156 <-> 331`; (9) `Debit Note` trả hàng `331 <-> 152/156, 1331`; (10) Lương `payroll` `622/627/641/642 <-> 334`; (11) BHXH `payroll` `622/641/642/334 <-> 338`; (12) Thuế TNCN & trừ tạm ứng `334 <-> 3335/141`; (13) Chi trả lương `334 <-> 112`; (14) Giải ngân tạm ứng `141 <-> 111/112`; (15) Quyết toán hoàn ứng `642, 1331 <-> 141`; (16) Phí ngân hàng `6425 <-> 112`; (17) Lãi tiền gửi `112 <-> 515`; (18) Khấu hao TSCĐ `6274/6414/6424 <-> 214`.

### B.3. Chính Sách SME Mặc Định (`acc_tenant_policies`)
- `default_mode = VAS_TT133` (chọn đổi được sang `CASHBOOK_ONLY` hoặc `VAS_TT200`).
- `cash_liquidity_policy = STRICT_BLOCK`; `bank_liquidity_policy = WARN_WITH_APPROVAL`.
- `max_advance_per_employee = 50,000,000 VND`; `advance_overdue_days_alert = 15`; `block_new_advance_if_overdue = false` (cảnh báo mặc định).
- `four_eyes_cash_threshold = 5,000,000 VND`; `rounding_diff_tolerance = 5,000 VND`.
- `is_public_listed_company = false`; `sod_relaxed_small_team = false`; `cit_rate_default = 20.00%`.

---

## Phụ Lục C — 10 Quy Trình Phê Duyệt Cơ Bản Mặc Định (`workflow`, Lớp A)

| Definition Key | Nghiệp vụ áp dụng | Luồng duyệt mặc định cho DN nhỏ (`PUBLISHED v1`) | SLA |
| :--- | :--- | :--- | :--- |
| `accounting.payment_request` | Đề nghị Thu / Chi | `< 5tr`: Quản lý BP; `5–50tr`: QL BP -> KTT; `>= 50tr`: QL BP -> KTT -> Giám đốc | 8h / 24h |
| `accounting.cash_voucher` | Phiếu Thu / Chi / UNC | KTT duyệt ký -> Chuyển hàng đợi Thủ quỹ (kiểm `4-Eyes` từ `5tr`) | 8h |
| `accounting.advance_request` | Đề nghị Tạm ứng `141` | QL BP -> KTT (thêm Giám đốc nếu `>= 20tr` hoặc đang có quá hạn) | 12h |
| `accounting.expense_claim` | Quyết toán Hoàn ứng | QL BP xác nhận -> Kế toán kiểm VAT -> KTT (nếu lệch vượt `5tr`) | 24h |
| `accounting.fund_transfer` | Chuyển quỹ Nội bộ | Kế toán lập -> KTT duyệt -> Thủ quỹ xác nhận chuyển | 8h |
| `accounting.ar_ap_offset` | Bù trừ Công nợ 2 chiều | Kế toán lập -> KTT duyệt (`Maker-Checker`) | 24h |
| `accounting.payment_run` | Đợt Thanh toán lô (`AP`) | KTT rà soát -> Giám đốc duyệt 1 gói | 24h |
| `accounting.manual_journal` | Bút toán Tổng hợp & `Storno` | Kế toán lập -> KTT duyệt (`Maker-Checker`) | 24h |
| `accounting.period_unlock_coa` | Mở khóa kỳ `HARD_LOCK` / Đổi `COA` / Matrix | KTT đề xuất -> Giám đốc/CFO duyệt (`Maker-Checker`, log `CRITICAL`) | 24h |
| `accounting.fs_dossier_rpt` | Phát hành BCTC / `AJE` / Nghị quyết `RPT` | Người lập -> KTT -> Tổng Giám đốc (3 cấp chữ ký điện tử) | 48h |

---

## Phụ Lục D — Bộ Dữ Liệu Mẫu Test 2 Lớp (`Công ty TNHH TM & SX Minh An` — Lớp B)

> Đồng nhất với bộ dữ liệu mẫu Sprint 15 (`purchasing`). Toàn bộ bản ghi mang **`is_demo_data = true`** và tiền tố mã **`DEMO-*`**, **KHÔNG chạy trong Flyway production**, chỉ nạp opt-in qua `FL16-S03` và xóa sạch an toàn qua `FL16-S04`.

- **Quỹ & Ngân hàng (`4` tài khoản):** `DEMO-TM-01` (Quỹ tiền mặt VP — tồn đầu `120.000.000 VND`), `DEMO-TM-02` (Quỹ xưởng — `30.000.000 VND`), `DEMO-NH-VCB` (VCB VND có BIN `VietQR` — `850.000.000 VND`), `DEMO-NH-TCB-USD` (TCB USD — `15.000 USD` tỷ giá `25.000`).
- **Số dư đầu kỳ cân bằng:** `DEMO-OPEN-2026` gồm vốn góp `1.500.000.000 VND`, TSCĐ `DEMO-TS-01` (Máy cắt bao bì `360tr`, KH 60T), `DEMO-TS-02` (Xe giao hàng `480tr`, KH 96T), CCDC `DEMO-242-01` (`36tr`, 12T), công nợ `AR/AP` mở.
- **Chuỗi giao dịch mẫu phủ `FL01`–`FL14`:**
  - `3` Đề nghị chi (`DRAFT`, `PENDING_APPROVAL`, `APPROVED`), `4` Phiếu Thu/Chi/UNC (đã `EXECUTED`, chờ xuất quỹ, và `1` phiếu đã đảo `Storno`).
  - `2` Tạm ứng `141` (`1` đã hoàn ứng đủ có chi thêm, `1` quá hạn 18 ngày để test cảnh báo).
  - `1` file sao kê mẫu `12` dòng (gồm phí NH, lãi tiền gửi, `1` chuyển khoản `VietQR`, `2` dòng trùng để test chống nạp trùng).
  - `1` cặp đối tác vừa KH vừa NCC (`DEMO-PARTNER-DUAL`) đủ điều kiện test `AR-AP Offset`.
  - `2` hóa đơn GTGT đầu vào (`1` bộ dữ liệu test chặn trùng `(MST + Ký hiệu + Số HĐ)`).
  - `1` kịch bản test bật thử `is_public_listed_company = true`: `1` đối tác `RPT` (Cổ đông sáng lập), `1` bút toán `AJE` làm `LNST` đổi `+6.2%` để kiểm chứng tự kích hoạt **Công văn Giải trình `TT96/2020`** và tính `Basic/Diluted EPS`.

---

## 6. Checklist Cổng Review Điểm 1 (BA Operational Flow Gate)

- [x] Mọi luồng nghiệp vụ có mã `FL01`–`FL16` trong Danh mục (Phần 2) và bảng thao tác 8 cột đầy đủ (Phần 3).
- [x] Đúng **80** bước thao tác có `OP ID` duy nhất (`FL01-S01`..`FL16-S04`), rõ vai trò, màn hình, trường nhập, nút bấm, xử lý, kết quả và nhánh lỗi.
- [x] Đủ công thức tính toán (§1.5), `BR-A01`–`BR-A28`, `EC-01`–`EC-18`, `US-ACC-01`–`US-ACC-37`, `SoD`, lưu vết 4 tầng và ma trận Desktop vs Mobile.
- [x] Đủ 4 Phụ lục Gói Khởi tạo DN nhỏ (8 form, 10 mẫu in, 8 danh mục/COA/18 matrix/chính sách, 10 quy trình, bộ dữ liệu mẫu 2 lớp Minh An).
- [x] 0 emoji Unicode; 0 từ kỹ thuật trong copy người dùng đề xuất; sẵn sàng ánh xạ 1-1 sang `DES-UI-S17-001` (Điểm Review 2).

---

## 7. Lịch Sử Phiên Bản

| Phiên bản | Ngày | Thay đổi | Người thực hiện / Trạng thái review |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-11-15 | Khởi tạo phân tích 4 loại hình DN | `sdlc-ba` / Superseded by 0.2 |
| 0.2 | 2026-11-15 | Mở rộng 5 loại hình DN (thêm IPO/Niêm yết), 10 luồng, `BR-A01..24`, `EC-01..14`, `US-ACC-01..33` | `sdlc-ba` / Approved via `CONF-S17-001` 1.0 |
| 1.0 | 2026-12-28 | Chuẩn hóa theo `BA_ANALYSIS_TEMPLATE.md` (**Điểm Review 1**): đồng bộ `ADR-S22-001` 1.0 (Module #13), bổ sung công thức §1.5, chi tiết hóa **16 luồng / 80 thao tác `FL01-S01..FL16-S04`**, mở rộng `BR-A25..28`, `EC-15..18`, `US-ACC-34..37`, và thêm **4 Phụ lục A–D Gói Khởi tạo DN nhỏ** | `sdlc-ba` (PM tuần tự) / In Review — Pending Owner Review (Self-reviewed) |
