# [SOL-S17-001] Giải Pháp Kiến Trúc Tổng Thể — Module Thu Chi & Kế Toán Doanh Nghiệp (`accounting`, Module #13 In-Process)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `SOL-S17-001` / Giải pháp tổng thể / Sprint 17 (`sprint_17_plugin_accounting`) |
| Trạng thái / phiên bản / cập nhật | Draft / Self-reviewed — Pending Owner Review / `0.1` / `2026-12-28` |
| Owner / reviewer | `sdlc-architect` (PM thực hiện tuần tự theo vai trò) / Self-reviewed; Pending Owner & Independent Review |
| Đầu vào | [CONF-S17-001](../04_confirmation/01_CONF-S17-001_sprint_17_scope_and_ac.md) (v1.0 APPROVED + Delta v1.1 Pending), [ANL-S17-001](../02_analysis/01_ANL-S17-001_accounting_finance_workflows.md) (v1.0 — Điểm Review 1), [ADR-S22-001](../../sprint_22_modular_monolith/05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md) (v1.0), [SOL-S15-001](../../sprint_15_plugin_purchasing/05_solutions/01_SOL-S15-001_purchasing_architecture_solution.md) (v0.2) |
| Đọc trước / đọc tiếp | Đọc trước: [ANL-S17-001](../02_analysis/01_ANL-S17-001_accounting_finance_workflows.md) / Đọc tiếp: [DES-ARCH-S17-001](../06_designs/architecture/01_DES-ARCH-S17-001_accounting_module_architecture.md), [DES-DB-S17-001](../06_designs/db/01_DES-DB-S17-001_accounting_database_design.md), [DES-API-S17-001](../06_designs/api/01_DES-API-S17-001_accounting_api_design.md), [DES-UI-S17-001](../06_designs/ui/01_DES-UI-S17-001_accounting_ui_ux.md) (Điểm Review 2) |

---

## 1. Mục Đích, Phạm Vi & Delta Kiến Trúc So Với `CONF-S17-001` 1.0

Tài liệu xác lập giải pháp kiến trúc cho **module `accounting`** theo mô hình **Modular Monolith SME (`ADR-S22-001` 1.0)** — trở thành **module nghiệp vụ thứ 13 chạy in-process** trong cùng backend Quarkus fast-jar và cùng web dist same-origin.

| Khía cạnh | Quy định lịch sử (`CONF-S17-001` 1.0, 2026-11-15) | Kiến trúc hiện hành áp dụng (`ADR-S22-001` 1.0, 2026-12-17) | Trạng thái |
| :--- | :--- | :--- | :--- |
| Đóng gói backend | Plugin container độc lập | Module in-process `plugins/accounting` (`ModuleKey.ACCOUNTING`), package `com.vn9melody.openerp.plugins.accounting.*` | Delta kiến trúc — chờ Owner xác nhận Delta 1.1 |
| Cơ sở dữ liệu | Schema riêng theo tenant/plugin | Một schema `public`, **50 bảng `acc_*`**, `tenant_id UUID NOT NULL` + RLS `ENABLE/FORCE` fail-closed dưới `openerp_app`, `@PersistenceUnit("pu-accounting")`, Flyway `V12.18.0`/`V12.19.0` | Delta kiến trúc |
| Giao tiếp liên module | `PluginDataServiceGrpc` + Kafka | Interface CDI công bố trong package `api/` (DTO `record`, cấm lộ `@Entity`) + outbox in-process `module_outbox_events` (idempotent theo `event_id`). ZERO REST/gRPC/Kafka nội bộ | Delta kiến trúc |
| Frontend & API | `/plugins-runtime/accounting/main.js` | Same-origin `/modules/accounting/main.js`, manifest `GET /api/v1/modules/ui-manifest`, API trực tiếp `/api/v1/accounting/**` | Delta kiến trúc |
| Phạm vi nghiệp vụ & `AC-01..27` | 5 hình thái DN, Dual-Mode, Ngân quỹ, Tạm ứng, Sao kê, `AR/AP`, `GL`, TSCĐ, VAT, BCTC, IPO/TT202/TT96/IFRS | **Giữ nguyên 100%** phạm vi nghiệp vụ và 27 AC v1.0 | Không đổi |

---

## 2. Đánh Giá Hiện Trạng Hợp Đồng Liên Module (Đã Có Thật vs `PROPOSED`)

Kiểm chứng trực tiếp tại codebase `origin/develop` (`2b378716`):

| Module đích | Interface CDI / Outbox **đã có thật trong repo** | Phần **`PROPOSED` additive** cần bổ sung khi triển khai Sprint 17 | Hành vi khi module đích `INACTIVE` / chưa cài |
| :--- | :--- | :--- | :--- |
| Core (`IAM / Org / Registry`) | `TenantContext`, `IamDirectoryApi`, `ScopeProjectionService`, `ModuleRegistry`, `ModuleEventPublisher` | Thêm `ModuleKey.ACCOUNTING` (Module #13), permissions `accounting:*`, seed vai trò tài chính | Nền tảng luôn bật |
| `document-template` | `DocumentOutputApi` (`render`, `downloadUrl`), `DocumentEmailApi` (`send`), outbox `doctpl.email.sent` | Thêm seed **10 mẫu `ACC_TPL_*`** + hỗ trợ `VietQR` động, `Watermark` trạng thái và đóng quyển song ngữ `VAS/IFRS` | Khóa nút in/gửi email mẫu, giữ nguyên lập và duyệt chứng từ |
| `form` | `FormDefinitionQueryApi` | Đăng ký **8 entity types `ACC_*`** kèm `system_locked_fields` | Fallback khung trường lõi mặc định |
| `inventory` | `InventoryAvailabilityApi`, `InventoryReservationApi`, `InventoryVoucherApi`, outbox `inventory.voucher.posted` | **PROPOSED**: mở rộng payload `inventory.voucher.posted` kèm `valueDelta`, `cogsAmount`, `productionOrderRef` và query hàng tồn chậm luân chuyển cho dự phòng `2294` | Không chặn Thu/Chi/GL thủ công; dự phòng `2294` cho nhập tay |
| `crm` | Chưa công bố interface `api/` công nợ | **PROPOSED**: outbox `crm.invoice.posted`, `crm.rma_credit.posted` -> `accounting`; ngược lại `accounting.ar.payment_allocated` -> `crm` | Cho phép tạo khoản phải thu `AR` trực tiếp trong `accounting` |
| `purchasing` | Đã thiết kế ở Sprint 15 (chưa triển khai code trên `develop`) | **PROPOSED**: outbox `purchasing.bill.posted`, `purchasing.debit_note.posted`, `purchasing.landed_cost.posted` -> `accounting`; ngược lại `accounting.ap.payment_executed` -> `purchasing` | Cho phép nhập hóa đơn mua trực tiếp trong `accounting` |
| `payroll` (Sprint 10) | Chưa triển khai module `payroll` trên `develop` | **PROPOSED**: outbox `payroll.run.locked` -> `accounting`; ngược lại `accounting.advance.payroll_deduct` -> `payroll` | Tạm ẩn nút cấn trừ lương ở hoàn ứng thừa (chỉ nộp quỹ); bảng thù lao HĐQT nhập tay |
| `workflow` | Pattern seeder `WorkflowCrmDefinitionSeeder` (Sprint 14) | Bổ sung `WorkflowAccountingDefinitionSeeder` cho **10 key `accounting.*`** (`PUBLISHED v1`) | Khóa gửi duyệt, báo quy trình tạm ngưng |
| `in-app-notification` | Outbox consumer hiện hữu | Đăng ký `accounting.approval.requested`, `accounting.advance.overdue`, `accounting.ar_ap.due_soon`, `accounting.disclosure.due_soon` | Bỏ qua thông báo, không rollback giao dịch tài chính |

---

## 3. 12 Quyết Định Kỹ Thuật Trọng Tâm (`DEC-S17-01` – `DEC-S17-12`)

| Mã quyết định | Chủ đề | Phương án chọn | Lý do & Trade-off |
| :--- | :--- | :--- | :--- |
| `DEC-S17-01` | Cô lập dữ liệu & Migration | Schema `public` thống nhất + **50 bảng `acc_*`** + RLS `ENABLE/FORCE` fail-closed + Flyway `V12.18.0` (schema) & `V12.19.0` (seed `tenant_modules`) | Tuân thủ `ADR-S22-001`, dùng chung backup/restore SME, 0 schema động |
| `DEC-S17-02` | Chống âm quỹ & khóa kỳ đồng thời | Khóa bi quan dòng DB (`SELECT ... FOR UPDATE`) trên `acc_cash_accounts` (khi xuất quỹ/duyệt) và `acc_fiscal_periods` (khi ghi sổ/khóa kỳ) | An toàn tuyệt đối dưới nhiều thao tác đồng thời (`EC-17`), đơn giản hơn optimistic retry |
| `DEC-S17-03` | Số học tài chính chính xác | `BigDecimal` 100% — tiền `NUMERIC(19,4)`, tỷ giá `NUMERIC(19,8)`, cân bằng `SUM(debit_base) == SUM(credit_base)` (`tolerance == 0`) | Triệt tiêu sai số dấu phẩy động cho BCTC, `EPS`, `FX` |
| `DEC-S17-04` | Bất kiêm nhiệm `AccSodGuard` | So sánh chuẩn hóa theo **`userId`** (ánh xạ `employeeId -> userId` cho mọi bước `Requester != Approver`, `Preparer != Cashier`, `Maker != Checker`) | Ngăn tái diễn lỗi `BUG-821` của Sprint 14 |
| `DEC-S17-05` | Bất biến 4 tầng cấp DB | Trigger `public.fn_acc_prevent_mutation()` chặn `UPDATE`/`DELETE` trên `acc_journal_entries` (các cột số/trạng thái gốc sau `POSTED` ngoại trừ đánh dấu đảo), `acc_journal_lines`, `acc_cash_vouchers` (khi `EXECUTED`), `acc_approval_logs`, `acc_field_audit_diffs`, `acc_document_lineage` | Bảo vệ dữ liệu kế toán ngay tại tầng CSDL (`AC-19`, `AC-20`) |
| `DEC-S17-06` | `Hybrid Form Schema` | Giữ cột cứng cho mọi trường lõi (`system_locked`), lưu trường mở rộng tại `custom_fields_data JSONB` + `form_id` + `form_version` | Chứng từ cũ mở lại luôn đúng cấu trúc lịch sử (`AC-21`) |
| `DEC-S17-07` | Kiến trúc `Extension Ledger` tách lớp | Sổ cái `VAS` (`acc_journal_entries`/`lines`) tuyệt đối bất biến; tách riêng `acc_audit_adjustments` (`AJE/RJE`), `acc_consolidation_runs` (`TT202`), và `acc_ifrs_adjustments` (`IFRS`) | Đảm bảo không làm sai lệch Sổ thuế `VAS` (`BR-A21`, `BR-A24`) |
| `DEC-S17-08` | Nâng cấp `Retroactive GL Posting` | Job bất đồng bộ theo batch (có bảng theo dõi tiến độ & danh sách ngoại lệ thiếu mapping) cho các kỳ chưa khóa | Chịu tải hàng ngàn chứng từ cũ khi nâng cấp `CASHBOOK_ONLY -> TT133/TT200` (`EC-09`, `EC-18`) |
| `DEC-S17-09` | Chống nạp trùng sao kê & hóa đơn VAT | Unique `(tenant_id, bank_account_id, tx_hash)` cho sao kê và unique `(tenant_id, supplier_tax_code, invoice_series, invoice_number)` cho hóa đơn VAT đầu vào | Ngăn đối soát/kê khai trùng ở cấp DB |
| `DEC-S17-10` | Ủy thác in ấn, `VietQR`, BCTC & `TT96` | 100% kết xuất PDF/DOCX/XLSX, `VietQR`, `Watermark`, `QR Verify` và Mail-Merge đi qua `DocumentOutputApi`/`DocumentEmailApi` (Sprint 16) | Không tự xây engine PDF/mail trùng lặp trong `accounting` |
| `DEC-S17-11` | **Kiến trúc Seed 2 Lớp (7 Seeders)** | **Lớp A (`Production Default Seed`)**: 6 seeders tự chạy idempotent khi bật module (8 form, 10 mẫu in, 8 danh mục, COA `TT133/TT200` + 18 matrix, chính sách SME, 10 quy trình `accounting.*`, **0 giao dịch giả**). **Lớp B (`AccountingDemoDataSeeder`)**: Công ty Minh An, opt-in, gắn `is_demo_data = true` / mã `DEMO-*`, reset chỉ xóa bản ghi mẫu | DN nhỏ dùng ngay; production không bao giờ bị lẫn dữ liệu giả |
| `DEC-S17-12` | Static Cache & Same-Origin UI | `/modules/accounting/main.js`, `styles.css?v=<build-token>`, `no-cache` cho `/modules/**` và `index.html`, `immutable` cho asset root có hash | Ngăn lỗi stale cache (`BUG-789`), đảm bảo `served == local` |

### 3.2. Danh Mục 7 Seeder / Bootstrap Chuẩn Hóa (`Lớp A` vs `Lớp B`)

| Seeder Component | Lớp | Trigger | Dữ liệu khởi tạo (đối chiếu `ANL-S17-001` v1.0 Phụ lục A–D) | Idempotent |
| :--- | :---: | :--- | :--- | :---: |
| `CatalogAccountingSeeder` | Lớp A | Bật module / `bootstrap-defaults` | 8 nhóm danh mục (`ACC_CASHFLOW_CATEGORY`, `ACC_EXPENSE_GROUP`, `ACC_VN_BANK_BIN`, `ACC_VAT_TAX_CODE`, `ACC_PAYMENT_METHOD`, `ACC_ASSET_CATEGORY`, `ACC_ADJUSTMENT_REASON`, `ACC_B03_CASHFLOW_CODE`) | `ON CONFLICT DO NOTHING` |
| `AccountingCoaAndMatrixSeeder` | Lớp A | Bật module / `bootstrap-defaults` | Cây TK lõi `TT133` & `TT200` + 18 quy tắc `Auto-Posting Matrix` | Không ghi đè bản đã sửa |
| `AccountingPolicySeeder` | Lớp A | Bật module / `bootstrap-defaults` | `acc_tenant_policies` mặc định SME | `ON CONFLICT DO NOTHING` |
| `FormAccountingDefinitionSeeder` | Lớp A | Bật module / `bootstrap-defaults` | 8 biểu mẫu `form` (`ACC_PAY_REQ_FORM`..`ACC_FIXED_ASSET_FORM`) | Không ghi đè bản đã sửa |
| `DocumentTemplateAccountingSeeder` | Lớp A | Bật module / `bootstrap-defaults` | 10 mẫu in/email `document-template` (`ACC_TPL_01TT`..`ACC_TPL_TT96_EXPLAIN`) | Không ghi đè bản đã sửa |
| `WorkflowAccountingDefinitionSeeder` | Lớp A | Bật module / `bootstrap-defaults` | 10 quy trình `accounting.*` (`PUBLISHED v1`, theo pattern `WorkflowCrmDefinitionSeeder`) | Không ghi đè bản đã sửa |
| `AccountingDemoDataSeeder` | **Lớp B** | **Chỉ khi Admin/QA bấm nút `Nạp dữ liệu mẫu`** | Công ty Minh An (4 quỹ/NH, đầu kỳ cân bằng, chuỗi `DEMO-*` phủ `FL01`–`FL14` + kịch bản IPO `RPT/AJE/TT96`) | Bỏ qua nếu đã nạp; Reset chỉ xóa `is_demo_data = true` |

---

## 4. Rủi Ro Chính & Biện Pháp Giảm Thiểu

| Rủi ro | Mức độ | Biện pháp giảm thiểu |
| :--- | :--- | :--- |
| Các module nguồn (`purchasing` S15, `payroll` S10) chưa triển khai code trên `develop` | High | Thiết kế consumer outbox độc lập + cho phép nhập chứng từ `AR/AP`/thù lao HĐQT trực tiếp trong `accounting`; khi module nguồn bật sau sẽ tự kết nối mà không đổi schema |
| Sai lệch `B01`/`B03` Gián tiếp do phân loại sai chỉ tiêu dòng tiền | High | Ràng buộc `ACC_B03_CASHFLOW_CODE` mặc định theo danh mục + kiểm tra cân bằng cứng trước khi phát hành `AUDITED_PUBLISHED` |
| Nhầm `userId` vs `employeeId` khi kiểm `SoD` | High | Bắt buộc đi qua `AccSodGuard` và có JUnit test với `userId != employeeId` |
| Lẫn dữ liệu `DEMO` vào sổ kế toán thật | High | Tách Lớp B opt-in, không chạy trong Flyway production, bắt buộc cột `is_demo_data = true` + chặn reset nếu có chứng từ thật tham chiếu |
| Hiệu năng tính `B09-DN` (30+ biểu) trên dữ liệu lớn | Medium | Đánh chỉ mục tổng hợp `(tenant_id, period_key, account_code)` trên `acc_journal_lines` và cache snapshot khi hồ sơ ở trạng thái đã khóa |

---

## 5. Lộ Trình Phân Rã Triển Khai Dự Kiến (Chỉ Mở `07_items/` Sau Khi Owner Duyệt Điểm 1 & 2)

1. **Gói 1 — Nền tảng Module #13 & DB:** `ModuleKey.ACCOUNTING`, permissions `accounting:*`, Flyway `V12.18.0`/`V12.19.0` (**50 bảng `acc_*`**).
2. **Gói 2 — 7 Seeders Lớp A/B & Hợp đồng In-Process:** 6 seeders Lớp A + `AccountingDemoDataSeeder` (Lớp B) + mở rộng `PROPOSED` CDI/outbox.
3. **Gói 3 — Backend Treasury & AR/AP:** `Dual-Mode`, `COA`, Quỹ/NH, Kỳ, Đầu kỳ, Đề nghị/Phiếu Thu-Chi/UNC, Chuyển quỹ, Tạm ứng `141`/Hoàn ứng, Sao kê `Split-View`/FX, `AR/AP`/`Offset`/`Payment Run`.
4. **Gói 4 — Backend GL, TSCĐ, VAT, Đóng Sổ & BCTC/IPO:** `Auto-Posting Matrix`, `Manual Journal`/`Storno`, Giá thành `154`, TSCĐ/`242`, VAT, Đóng sổ 8 bước/Dự phòng/Thuế HL, Hồ sơ BCTC `B01..B09` + `AJE/RJE`, Vốn/`EPS`/`RPT`/`TT202`/`TT96`/`IPO`/`IFRS`, Audit 4 tầng.
5. **Gói 5 — Frontend Web + Mobile Ionic:** 20 màn hình `SCR-S17-00..19` theo `DES-UI-S17-001`, `@shared/*`, i18n `vi`/`en`, static cache.
6. **Gói 6 — QA Dual-Mode & Guides:** JUnit 5 + RestAssured PostgreSQL/Redis thật, Dual-Mode browser `TR-S17-001` canonical, User/Deployment/Developer Guide.

---

## 6. Lịch Sử Phiên Bản

| Phiên bản | Ngày | Thay đổi | Người thực hiện / Trạng thái |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-28 | Khởi tạo giải pháp kiến trúc tổng thể Module #13 in-process theo `ADR-S22-001` 1.0 và kiến trúc Seed 2 Lớp (7 seeders) | `sdlc-architect` (PM tuần tự) / Draft — Self-reviewed |
