# [DES-UI-S17-001] Thiết Kế Chi Tiết Từng Màn Hình & Từng Nút Bấm — Thu Chi & Kế Toán Doanh Nghiệp (`accounting`)

> **Điểm Review 2 của Chủ dự án / Khách hàng:** Tài liệu này được chuẩn hóa theo [SA_UI_DESIGN_TEMPLATE.md](../../../../system/templates/SA_UI_DESIGN_TEMPLATE.md). Toàn bộ **20 màn hình/khung (`SCR-S17-00`..`SCR-S17-19`)** và **80 hành động/nút bấm (`ACT-S17-001`..`ACT-S17-080`)** đều được ánh xạ **1-1** với **80 bước thao tác (`FL01-S01`..`FL16-S04`)** tại [ANL-S17-001](../../02_analysis/01_ANL-S17-001_accounting_finance_workflows.md) (`v1.0` — **Điểm Review 1**).

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `DES-UI-S17-001` / Thiết kế UI/UX màn hình & nút bấm (SA — Điểm Review 2) / Sprint 17 (`sprint_17_plugin_accounting`) |
| Trạng thái / phiên bản / cập nhật | Draft / Self-reviewed — Pending Owner Review / `0.1` / `2026-12-28` |
| Owner / reviewer | `sdlc-architect` (PM thực hiện tuần tự) / Self-reviewed; Pending Owner & Independent Review |
| Đầu vào | [ANL-S17-001](../../02_analysis/01_ANL-S17-001_accounting_finance_workflows.md) (v1.0 — Điểm Review 1), [CONF-S17-001](../../04_confirmation/01_CONF-S17-001_sprint_17_scope_and_ac.md) (v1.0 + Delta v1.1), [DES-API-S17-001](../api/01_DES-API-S17-001_accounting_api_design.md) (v0.1), [ui_ux_standards.md](../../../../../.agents/rules/ui_ux_standards.md) §1–§13 |
| Đọc trước / đọc tiếp | Đọc trước: [ANL-S17-001](../../02_analysis/01_ANL-S17-001_accounting_finance_workflows.md) -> [DES-API-S17-001](../api/01_DES-API-S17-001_accounting_api_design.md) / Đọc tiếp: [TRACE-S17-001](../01_TRACE-S17-001_requirements_traceability.md) |

---

## 1. Bất Biến UI/UX & Kiến Trúc Frontend Bắt Buộc

- **Đóng gói same-origin (`@shared/module-host`):** `/modules/accounting/main.js`, `/modules/accounting/styles.css?v=<build-token>`, `/modules/accounting/i18n/{vi,en}.json`; manifest `GET /api/v1/modules/ui-manifest`; gọi trực tiếp `/api/v1/accounting/**` qua `@shared` (`ApiService`/`HttpClient`, cấm `fetch()`).
- **High-Density & Sharp + Anti-Modal + Route-Driven State:** `text-xs`/`text-sm`, `rounded-none`/`rounded-sm` (cấm `rounded-xl`/`rounded-full`), Split-View (`Bank Recon`, `AR/AP Allocation`), Stacked Drawers (`?drawer=audit`, `?drawer=doc-output`); đồng bộ 2 chiều tab/filter/sort/page/size/columns/drawer lên URL.
- **Chuẩn Sprint 13/14 (`ui_ux_standards.md` §7–§13):**
  - Đúng 1 `<h1>`/màn qua `app-page-header` + tối đa 1 `app-info-tooltip` nghiệp vụ (không lặp title/subtitle/breadcrumb).
  - **Copy thuần nghiệp vụ (§10):** 0 thuật ngữ kỹ thuật trong label/placeholder/tooltip/error/empty/toast; parity `vi`/`en` 100%; Zero-Emoji; icon SVG độc lập qua `app-icon`.
  - **Alignment (§11–§12):** `app-filter-toolbar`/`app-filter-field` (desktop `32±1px`, mobile `>= 40px`, thu gọn `?filters=1` giữ bảng `>= 200px`); `app-form-grid`/`app-form-section`/`app-form-field`/`app-input-group`/`app-form-actions` (footer phụ->chính, cấm `bg-*`/`border-t` vào `[drawer-footer]`).
  - **Context Continuity (§13):** key `openerp.ctx.v1.accounting.<tenantId>.<userId>`, chỉ lưu `branchId`, `periodKey`, `cashAccountId`, `activeTab` (`<= 2048 byte`, URL-first `replaceUrl`, 1 request scoped).
  - **Data View Table (§7):** `app-table` cố định header/footer chỉ cuộn nội dung, mặc định `100` dòng/trang (`20/50/100/200`), `app-table-columns`, `ContextMenuService` chuột phải (fallback mobile Action Sheet `>= 40px`).
  - **Stable Element ID (§8):** prefix `accounting-<screen>-<element>[-<key>]` ASCII `kebab-case`; shared component dùng `hostId`/`titleId`/`inputId`/`buttonId`/`panelId` (cấm input tên `id`).
  - **0 file `.spec.ts`**; kiểm chứng trên 5 viewports (`1440x1000`, `1366x768`, `840x700`, `390x844`, `911x433`).

---

## 2. Bảng Ánh Xạ 1-1 BA -> SA (`Master Map: 80/80 Thao Tác`)

| Mã BA (`OP ID`) | Tóm tắt thao tác BA | Màn hình (`SCR ID`) | Route / Query URL | Mã nút (`ACT ID`) | Nhãn & Vị trí | Stable Element `#id` | API / Event gọi | Nền tảng & AC |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL01-S01` | Chọn chế độ `Dual-Mode` & nâng cấp hồi tố | `SCR-S17-01` | `/apps/accounting/setup?tab=mode` | `ACT-S17-001` | Lưu / Nâng cấp hồi tố (Footer) | `accounting-setup-btn-save-mode` | `POST /settings/mode/upgrade` | Desktop · `AC-01` |
| `FL01-S02` | Quản lý cây tài khoản `COA` (`Maker-Checker`) | `SCR-S17-01` | `/apps/accounting/setup?tab=coa` | `ACT-S17-002` | Thêm / Duyệt TK (Header/Ctx) | `accounting-coa-btn-create` | `POST /accounts` · `/decide` | Desktop · `AC-01`, `AC-19` |
| `FL01-S03` | Tạo quỹ tiền mặt & TK ngân hàng `VietQR` | `SCR-S17-02` | `/apps/accounting/treasury-setup?tab=accounts` | `ACT-S17-003` | Thêm quỹ / TK NH (Header) | `accounting-tsetup-btn-add-account` | `POST /cash-accounts` | Desktop · `AC-01` |
| `FL01-S04` | Khởi tạo năm tài chính & 12 kỳ kế toán | `SCR-S17-02` | `/apps/accounting/treasury-setup?tab=periods` | `ACT-S17-004` | Khởi tạo năm tài chính (Header) | `accounting-tsetup-btn-init-year` | `POST /fiscal-periods/init-year` | Desktop · `AC-02` |
| `FL01-S05` | Nhập & chốt số dư đầu kỳ cân bằng | `SCR-S17-01` | `/apps/accounting/setup?tab=opening` | `ACT-S17-005` | Chốt số dư đầu kỳ (Footer) | `accounting-opening-btn-post` | `POST /opening-balances/post` | Desktop · `AC-02` |
| `FL01-S06` | Đề nghị & duyệt mở khóa kỳ `HARD_LOCK` | `SCR-S17-02` | `/apps/accounting/treasury-setup?tab=periods&drawer=unlock` | `ACT-S17-006` | Mở khóa kỳ (Ctx/Footer) | `accounting-period-btn-unlock` | `POST /fiscal-periods/{id}/decide-unlock` | Desktop · `AC-15`, `AC-19` |
| `FL02-S01` | Xem CFO Cockpit 5 chỉ số thanh khoản | `SCR-S17-00` | `/apps/accounting/home` | `ACT-S17-007` | Lọc kỳ / Chi nhánh (Toolbar) | `accounting-home-filter-period` | `GET /overview` | Desktop · `AC-03` |
| `FL02-S02` | Tạo & gửi Đề nghị Thu/Chi (`05-TT`) | `SCR-S17-03` | `/apps/accounting/requests?drawer=create` | `ACT-S17-008` | Tạo đề nghị (Header) | `accounting-req-btn-create` | `POST /payment-requests` + `/submit` | Desktop · `AC-04`, `AC-21` |
| `FL02-S03` | Duyệt / từ chối Đề nghị (`DOA/SoD`) | `SCR-S17-03` | `/apps/accounting/requests?tab=pending` | `ACT-S17-009` | Phê duyệt / Từ chối (Footer) | `accounting-req-btn-approve` | `POST /payment-requests/{id}/decide` | Desktop · `AC-04`, `AC-19` |
| `FL02-S04` | Lập & duyệt Phiếu Thu/Chi/UNC | `SCR-S17-04` | `/apps/accounting/cashbook?drawer=voucher-create` | `ACT-S17-010` | Lập phiếu / UNC (Header) | `accounting-cash-btn-create` | `POST /vouchers` + `/decide` | Desktop · `AC-03`, `AC-04` |
| `FL02-S05` | Thủ quỹ xác nhận Thực thu / Thực chi | `SCR-S17-04` | `/apps/accounting/cashbook?tab=queue` | `ACT-S17-011` | Xác nhận đã thu / chi (Row/Footer) | `accounting-cash-btn-execute` | `POST /vouchers/{id}/execute` | Desktop · `AC-04`, `AC-19` |
| `FL02-S06` | Tạo & thực hiện Chuyển quỹ nội bộ | `SCR-S17-04` | `/apps/accounting/cashbook?tab=transfers` | `ACT-S17-012` | Tạo lệnh chuyển quỹ (Header) | `accounting-cash-btn-transfer` | `POST /fund-transfers` | Desktop · `AC-05` |
| `FL02-S07` | Đề nghị & duyệt đảo chứng từ (`Storno`) | `SCR-S17-04` | `/apps/accounting/cashbook?drawer=reverse` | `ACT-S17-013` | Tạo chứng từ đảo (Ctx) | `accounting-cash-ctx-reverse` | `POST /vouchers/{id}/reverse` | Desktop · `AC-19`, `AC-20` |
| `FL03-S01` | Lập Đề nghị tạm ứng `141` | `SCR-S17-05` | `/apps/accounting/advances?drawer=adv-create` | `ACT-S17-014` | Tạo tạm ứng (Header) | `accounting-adv-btn-create` | `POST /advances` | Desktop · `AC-06` |
| `FL03-S02` | Duyệt & giải ngân tạm ứng `141` | `SCR-S17-05` | `/apps/accounting/advances?drawer=adv-detail` | `ACT-S17-015` | Duyệt / Giải ngân (Footer) | `accounting-adv-btn-disburse` | `POST /advances/{id}/disburse` | Desktop · `AC-06`, `AC-19` |
| `FL03-S03` | Lập Bảng kê hoàn ứng `GRID` | `SCR-S17-05` | `/apps/accounting/advances?tab=claims&drawer=claim` | `ACT-S17-016` | Lập hoàn ứng (Header) | `accounting-claim-btn-create` | `POST /expense-claims` + `/submit` | Desktop · `AC-06`, `AC-21` |
| `FL03-S04` | Duyệt hoàn ứng & xử lý 3 nhánh | `SCR-S17-05` | `/apps/accounting/advances?tab=claims&drawer=settle` | `ACT-S17-017` | Hoàn tất quyết toán (Footer) | `accounting-claim-btn-settle` | `POST /expense-claims/{id}/settle` | Desktop · `AC-06` |
| `FL03-S05` | Theo dõi dư nợ `141` & offboarding | `SCR-S17-05` | `/apps/accounting/advances?tab=balances` | `ACT-S17-018` | Gửi nhắc / Cấn trừ (Ctx) | `accounting-adv-btn-remind` | `GET /advances/balances` | Desktop · `AC-06` |
| `FL04-S01` | Import sao kê Excel/CSV & `VietQR` | `SCR-S17-06` | `/apps/accounting/bank-recon?drawer=import` | `ACT-S17-019` | Nạp sao kê (Header) | `accounting-bank-btn-import` | `POST /bank-statements/import` | Desktop · `AC-07` |
| `FL04-S02` | Đối soát `Split-View` 1-1 / 1-N | `SCR-S17-06` | `/apps/accounting/bank-recon` | `ACT-S17-020` | Khớp đối soát (Split Bar) | `accounting-bank-btn-match` | `POST /bank-statements/lines/{id}/match` | Desktop · `AC-07` |
| `FL04-S03` | Tạo nhanh phí / lãi NH / lệch lẻ | `SCR-S17-06` | `/apps/accounting/bank-recon?drawer=quick` | `ACT-S17-021` | Tạo & khớp ngay (Split Bar) | `accounting-bank-btn-quick-create` | `POST /bank-statements/lines/{id}/quick-create` | Desktop · `AC-07` |
| `FL04-S04` | Thanh toán ngoại tệ & chênh lệch `515/635` | `SCR-S17-06` | `/apps/accounting/bank-recon?drawer=fx-settle` | `ACT-S17-022` | Xác nhận tỷ giá TT (Footer) | `accounting-fx-btn-settle` | `POST /allocations` | Desktop · `AC-08` |
| `FL04-S05` | Đánh giá lại tỷ giá cuối kỳ `413` | `SCR-S17-06` | `/apps/accounting/bank-recon?tab=fx-reval` | `ACT-S17-023` | Ghi sổ đánh giá `413` (Footer) | `accounting-fx-btn-reval-post` | `POST /fx-revaluations/post` | Desktop · `AC-08` |
| `FL05-S01` | Tra cứu công nợ `AR/AP` & tuổi nợ 5 rổ | `SCR-S17-07` | `/apps/accounting/ar-ap?tab=aging` | `ACT-S17-024` | Chuyển thẻ tuổi nợ (Tab) | `accounting-arap-tab-aging` | `GET /open-items/aging` | Desktop · `AC-09`, `AC-23` |
| `FL05-S02` | Gạch nợ 1-N hóa đơn & CK thanh toán sớm | `SCR-S17-07` | `/apps/accounting/ar-ap?drawer=allocate` | `ACT-S17-025` | Xác nhận gạch nợ (Footer) | `accounting-arap-btn-allocate` | `POST /allocations` | Desktop · `AC-09` |
| `FL05-S03` | Áp dụng tiền đặt cọc ứng trước | `SCR-S17-07` | `/apps/accounting/ar-ap?tab=prepay` | `ACT-S17-026` | Áp dụng tiền cọc (Row/Ctx) | `accounting-arap-btn-apply-prepay` | `POST /prepayments/apply` | Desktop · `AC-09` |
| `FL05-S04` | Lập & duyệt Bù trừ 2 chiều (`AR-AP Offset`) | `SCR-S17-07` | `/apps/accounting/ar-ap?tab=offsets&drawer=new` | `ACT-S17-027` | Lập biên bản bù trừ (Header) | `accounting-arap-btn-offset` | `POST /offsets` + `/decide` | Desktop · `AC-09`, `AC-19` |
| `FL05-S05` | Tạo, duyệt & xuất file Đợt Thanh toán lô | `SCR-S17-08` | `/apps/accounting/payment-runs` | `ACT-S17-028` | Tạo đợt / Xuất UNC (Header) | `accounting-prun-btn-create` | `POST /payment-runs` · `/export-bank` | Desktop · `AC-10` |
| `FL05-S06` | Gửi email đối chiếu công nợ hàng loạt | `SCR-S17-07` | `/apps/accounting/ar-ap?drawer=doc-output` | `ACT-S17-029` | Gửi email đối chiếu (Bulk) | `accounting-arap-btn-bulk-mail` | `POST /documents/DEBT_CONFIRM/batch/email` | Desktop · `AC-22` |
| `FL06-S01` | Cấu hình & duyệt `Auto-Posting Matrix` | `SCR-S17-09` | `/apps/accounting/posting-matrix?tab=rules` | `ACT-S17-030` | Duyệt quy tắc (Ctx/Footer) | `accounting-matrix-btn-approve` | `PUT /posting-rules/{id}` · `/decide` | Desktop · `AC-11`, `AC-19` |
| `FL06-S02` | Giám sát outbox liên phân hệ & chạy lại | `SCR-S17-09` | `/apps/accounting/posting-matrix?tab=inbox` | `ACT-S17-031` | Chạy lại sự kiện lỗi (Row/Ctx) | `accounting-inbox-btn-retry` | `POST /inbox-events/{id}/retry` | Hệ thống / Desktop · `AC-11` |
| `FL06-S03` | Lập & duyệt Bút toán tổng hợp đa chiều | `SCR-S17-10` | `/apps/accounting/gl?drawer=journal-create` | `ACT-S17-032` | Tạo bút toán (Header) | `accounting-gl-btn-create` | `POST /journals` + `/decide` | Desktop · `AC-12`, `AC-19` |
| `FL06-S04` | Đảo Bút toán Sổ cái (`Storno`) | `SCR-S17-10` | `/apps/accounting/gl?drawer=journal-reverse` | `ACT-S17-033` | Tạo bút toán đảo (Ctx) | `accounting-gl-ctx-reverse` | `POST /journals/{id}/reverse` | Desktop · `AC-19`, `AC-20` |
| `FL06-S05` | Chạy tập hợp & kết chuyển giá thành `154` | `SCR-S17-10` | `/apps/accounting/gl?tab=cost154` | `ACT-S17-034` | Chốt kết chuyển `154` (Footer) | `accounting-cost-btn-post` | `POST /cost-allocations/post` | Desktop · `AC-12` |
| `FL06-S06` | Xem Sổ cái / CĐPS / P&L & drill-down | `SCR-S17-10` | `/apps/accounting/gl?tab=ledger` | `ACT-S17-035` | Xem sổ / Truy ngược (Tab/Row) | `accounting-gl-tab-ledger` | `GET /ledgers/general` · `/reports/pnl` | Desktop · `AC-12`, `AC-23` |
| `FL07-S01` | Ghi tăng Thẻ TSCĐ / CCDC / `242` | `SCR-S17-11` | `/apps/accounting/assets?drawer=create` | `ACT-S17-036` | Ghi tăng tài sản (Header) | `accounting-asset-btn-create` | `POST /fixed-assets` | Desktop · `AC-13` |
| `FL07-S02` | Điều chuyển bộ phận / nâng cấp nguyên giá | `SCR-S17-11` | `/apps/accounting/assets?drawer=event` | `ACT-S17-037` | Điều chuyển / Nâng cấp (Ctx) | `accounting-asset-ctx-transfer` | `POST /fixed-assets/{id}/events` | Desktop · `AC-13` |
| `FL07-S03` | Chạy khấu hao & phân bổ tháng theo lô | `SCR-S17-11` | `/apps/accounting/assets?tab=depr` | `ACT-S17-038` | Ghi sổ khấu hao lô (Footer) | `accounting-depr-btn-post` | `POST /depreciations/post` | Desktop · `AC-13` |
| `FL07-S04` | Đảo đợt khấu hao tháng | `SCR-S17-11` | `/apps/accounting/assets?tab=depr&drawer=reverse` | `ACT-S17-039` | Đảo đợt khấu hao (Ctx) | `accounting-depr-ctx-reverse` | `POST /depreciations/{id}/reverse` | Desktop · `AC-13` |
| `FL07-S05` | Thanh lý / ghi giảm TSCĐ | `SCR-S17-11` | `/apps/accounting/assets?drawer=dispose` | `ACT-S17-040` | Thanh lý tài sản (Ctx) | `accounting-asset-ctx-dispose` | `POST /fixed-assets/{id}/events` | Desktop · `AC-13` |
| `FL08-S01` | Ghi nhận hóa đơn GTGT chống trùng | `SCR-S17-12` | `/apps/accounting/vat?drawer=create` | `ACT-S17-041` | Ghi nhận hóa đơn (Header) | `accounting-vat-btn-create` | `POST /vat-invoices` | Desktop · `AC-14` |
| `FL08-S02` | Xem & xuất bảng kê mua vào / bán ra | `SCR-S17-12` | `/apps/accounting/vat?tab=register` | `ACT-S17-042` | Xuất bảng kê (Header) | `accounting-vat-btn-export` | `GET /vat-invoices/register` | Desktop · `AC-14` |
| `FL08-S03` | Chạy bút toán khấu trừ `3331 vs 1331` | `SCR-S17-12` | `/apps/accounting/vat?tab=deduction` | `ACT-S17-043` | Ghi sổ khấu trừ (Footer) | `accounting-vat-btn-deduct` | `POST /vat-deductions/post` | Desktop · `AC-14` |
| `FL08-S04` | Ghi nhận hóa đơn điều chỉnh / thay thế | `SCR-S17-12` | `/apps/accounting/vat?drawer=adjust` | `ACT-S17-044` | Điều chỉnh hóa đơn (Ctx) | `accounting-vat-ctx-adjust` | `POST /vat-invoices/{id}/adjust` | Desktop · `AC-14` |
| `FL09-S01` | Chạy Checklist đóng sổ 8 bước | `SCR-S17-13` | `/apps/accounting/closing?tab=checklist` | `ACT-S17-045` | Chạy rà soát 8 bước (Header) | `accounting-close-btn-scan` | `GET /closing/{periodKey}/checklist` | Desktop · `AC-15` |
| `FL09-S02` | Tính & ghi sổ dự phòng `229/352` | `SCR-S17-13` | `/apps/accounting/closing?tab=provision` | `ACT-S17-046` | Ghi sổ dự phòng (Footer) | `accounting-close-btn-provision` | `POST /closing/{periodKey}/provisions` | Desktop · `AC-15` |
| `FL09-S03` | Tính & ghi sổ thuế TNDN & hoãn lại `243/347` | `SCR-S17-13` | `/apps/accounting/closing?tab=cit` | `ACT-S17-047` | Ghi sổ thuế TNDN (Footer) | `accounting-close-btn-cit` | `POST /closing/{periodKey}/cit-tax` | Desktop · `AC-15` |
| `FL09-S04` | Kết chuyển xác định KQKD `911 -> 4212` | `SCR-S17-13` | `/apps/accounting/closing?tab=close911` | `ACT-S17-048` | Chạy kết chuyển `911` (Footer) | `accounting-close-btn-911` | `POST /closing/{periodKey}/close-911` | Desktop · `AC-15` |
| `FL09-S05` | Đính kèm biên bản kiểm kê & khóa kỳ | `SCR-S17-13` | `/apps/accounting/closing?tab=lock` | `ACT-S17-049` | Khóa mềm / Khóa cứng (Footer) | `accounting-close-btn-hard-lock` | `POST /fiscal-periods/{id}/lock` | Desktop · `AC-15` |
| `FL10-S01` | Khởi tạo Hồ sơ BCTC & kiểm cân bằng | `SCR-S17-14` | `/apps/accounting/fs-dossiers?drawer=create` | `ACT-S17-050` | Khởi tạo Hồ sơ BCTC (Header) | `accounting-fs-btn-create` | `POST /fs-dossiers` | Desktop · `AC-16`, `AC-25` |
| `FL10-S02` | Rà soát `B01/B02/B03` & 30+ biểu `B09` | `SCR-S17-14` | `/apps/accounting/fs-dossiers/:id` | `ACT-S17-051` | Lưu thuyết minh `B09` (Tab) | `accounting-fs-btn-save-note` | `PUT /fs-dossiers/{id}/notes/{code}` | Desktop · `AC-16` |
| `FL10-S03` | Duyệt 3 cấp chốt bản Tự lập | `SCR-S17-14` | `/apps/accounting/fs-dossiers/:id?tab=approve` | `ACT-S17-052` | Ký duyệt bản tự lập (Footer) | `accounting-fs-btn-approve-pre` | `POST /fs-dossiers/{id}/approve` | Desktop · `AC-16`, `AC-19` |
| `FL10-S04` | Nhập & duyệt bút toán kiểm toán `AJE/RJE` | `SCR-S17-14` | `/apps/accounting/fs-dossiers/:id?tab=aje` | `ACT-S17-053` | Thêm `AJE/RJE` (Tab) | `accounting-fs-btn-add-aje` | `POST /fs-dossiers/{id}/adjustments` | Desktop · `AC-16`, `AC-19` |
| `FL10-S05` | Xem đối chiếu Trước vs Sau kiểm toán | `SCR-S17-14` | `/apps/accounting/fs-dossiers/:id?tab=compare` | `ACT-S17-054` | Mở so sánh Trước/Sau (Tab) | `accounting-fs-tab-compare` | `GET /fs-dossiers/{id}/compare-audit` | Desktop · `AC-16`, `AC-25` |
| `FL10-S06` | Duyệt 3 cấp & đóng quyển `AUDITED_PUBLISHED` | `SCR-S17-14` | `/apps/accounting/fs-dossiers/:id?drawer=doc-output` | `ACT-S17-055` | Phát hành & Đóng quyển (Footer) | `accounting-fs-btn-publish` | `POST /documents/FS_DOSSIER/{id}/render` | Desktop · `AC-16`, `AC-22` |
| `FL11-S01` | Ghi nhận biến động vốn, `ESOP`, `419`, cổ tức | `SCR-S17-15` | `/apps/accounting/equity-ipo?tab=equity` | `ACT-S17-056` | Ghi nhận biến động vốn (Header) | `accounting-eq-btn-create` | `POST /equity/events` | Desktop · `AC-17` |
| `FL11-S02` | Tính & đồng bộ `Basic/Diluted EPS` (`VAS 30`) | `SCR-S17-15` | `/apps/accounting/equity-ipo?tab=eps` | `ACT-S17-057` | Tính EPS (Header) | `accounting-eq-btn-calc-eps` | `POST /equity/eps/calculate` | Desktop · `AC-17`, `AC-25` |
| `FL11-S03` | Quản lý danh bạ Bên liên quan (`RPT`) | `SCR-S17-16` | `/apps/accounting/rpt-disclosure?tab=parties` | `ACT-S17-058` | Thêm bên liên quan (Header) | `accounting-rpt-btn-create` | `POST /rpt/parties` | Desktop · `AC-17` |
| `FL11-S04` | Đính kèm Nghị quyết HĐQT cho `RPT` | `SCR-S17-16` | `/apps/accounting/rpt-disclosure?drawer=resolution` | `ACT-S17-059` | Đính kèm Nghị quyết (Footer) | `accounting-rpt-btn-resolution` | `PUT /payment-requests/{id}/rpt` | Desktop · `AC-17`, `AC-19` |
| `FL11-S05` | Tổng hợp thuyết minh `RPT` & thù lao HĐQT | `SCR-S17-16` | `/apps/accounting/rpt-disclosure?tab=summary` | `ACT-S17-060` | Đồng bộ sang `B09-DN` (Header) | `accounting-rpt-btn-sync-b09` | `GET /rpt/summary` | Desktop · `AC-17` |
| `FL12-S01` | Cấu trúc Mẹ-Con, `NCI` & gắn cờ nội bộ | `SCR-S17-17` | `/apps/accounting/consolidation?tab=entities` | `ACT-S17-061` | Thêm đơn vị thành viên (Header) | `accounting-cons-btn-add-entity` | `POST /consolidation/entities` | Desktop · `AC-18` |
| `FL12-S02` | Ghép cặp & duyệt loại trừ nội bộ `TT202` | `SCR-S17-17` | `/apps/accounting/consolidation?tab=elim` | `ACT-S17-062` | Chạy hợp nhất `TT202` (Footer) | `accounting-cons-btn-run` | `POST /consolidation/run` | Desktop · `AC-18`, `AC-25` |
| `FL12-S03` | Xem báo cáo bộ phận (`VAS 28`) | `SCR-S17-17` | `/apps/accounting/consolidation?tab=segment` | `ACT-S17-063` | Tổng hợp bộ phận (Toolbar) | `accounting-cons-btn-segment` | `GET /reports/segments` | Desktop · `AC-17` |
| `FL12-S04` | Lịch `CBTT TT96` & tạo công văn giải trình | `SCR-S17-16` | `/apps/accounting/rpt-disclosure?tab=cbtt` | `ACT-S17-064` | Tạo công văn `TT96` (Row/Ctx) | `accounting-cbtt-btn-generate` | `POST /disclosures/{id}/generate-tt96` | Desktop · `AC-18`, `AC-25` |
| `FL12-S05` | Theo dõi giải ngân vốn IPO theo Bản cáo bạch | `SCR-S17-15` | `/apps/accounting/equity-ipo?tab=proceeds` | `ACT-S17-065` | Thêm hạng mục vốn IPO (Header) | `accounting-ipo-btn-add-item` | `POST /ipo-proceeds` | Desktop · `AC-18` |
| `FL12-S06` | Nhập `IFRS Adjustment` & bảng `VAS-IFRS` | `SCR-S17-17` | `/apps/accounting/consolidation?tab=ifrs` | `ACT-S17-066` | Thêm điều chỉnh IFRS (Header) | `accounting-ifrs-btn-create` | `POST /ifrs-adjustments` | Desktop · `AC-18` |
| `FL13-S01` | Mở Ngăn Kiểm toán 4 tầng (`Audit & Lineage`) | `SCR-S17-18` | `?drawer=audit&entity=<t>&id=<id>` | `ACT-S17-067` | Lịch sử & Kiểm toán (Header/Ctx) | `accounting-audit-btn-open` | `GET /audit/{entityType}/{entityId}` | Desktop · `AC-20` |
| `FL13-S02` | Lưu cấu hình chính sách & cờ IPO/SoD | `SCR-S17-18` | `/settings/apps/accounting?section=policy` | `ACT-S17-068` | Lưu cấu hình (Footer) | `accounting-settings-btn-save` | `PUT /settings/policy` | Desktop · `AC-19`, `AC-24` |
| `FL14-S01` | Mở trình thiết kế biểu mẫu động (`form`) | `SCR-S17-18` | `/settings/apps/accounting?section=forms` | `ACT-S17-069` | Mở thiết kế biểu mẫu (Dòng) | `accounting-settings-btn-form` | Route `/apps/form` | Desktop · `AC-21` |
| `FL14-S02` | Render đúng `form_version` lịch sử | `SCR-S17-18` | Mọi ngăn chi tiết có `form_version` | `ACT-S17-070` | Vùng trường mở rộng (Read-only) | `accounting-form-dynamic-host` | `FormDefinitionQueryApi` (in-process) | Desktop & Mobile · `AC-21` |
| `FL14-S03` | Mở Ngăn in/xuất/email (`VietQR`/`Watermark`) | `SCR-S17-18` | `?drawer=doc-output&entity=<t>&id=<id>` | `ACT-S17-071` | Tải tệp / In / Email (Footer) | `accounting-docout-btn-export` | `POST /documents/{type}/{id}/render` | Desktop & Mobile · `AC-22` |
| `FL15-S01` | Mobile: xem 5 chỉ số thanh khoản | `SCR-S17-19` | `/apps/accounting/mobile/home` | `ACT-S17-072` | Làm mới chỉ số (Header) | `accounting-m-home-btn-refresh` | `GET /overview` | Mobile · `AC-03`, `AC-27` |
| `FL15-S02` | Mobile: tạo đề nghị & chụp ảnh hóa đơn | `SCR-S17-19` | `/apps/accounting/mobile/new` | `ACT-S17-073` | Chụp ảnh & Gửi duyệt | `accounting-m-req-btn-submit` | `POST /payment-requests` · `/expense-claims` | Mobile · `AC-06`, `AC-27` |
| `FL15-S03` | Mobile: duyệt nhanh `DOA`/`RPT`/BCTC | `SCR-S17-19` | `/apps/accounting/mobile/approvals` | `ACT-S17-074` | Phê duyệt / Từ chối (Footer) | `accounting-m-apr-btn-approve` | `POST /{doc}/{id}/decide` | Mobile · `AC-19`, `AC-27` |
| `FL15-S04` | Mobile: Thủ quỹ quét QR xuất quỹ & ký nhận | `SCR-S17-19` | `/apps/accounting/mobile/cashier` | `ACT-S17-075` | Xác nhận xuất quỹ | `accounting-m-cash-btn-execute` | `POST /vouchers/{id}/execute` | Mobile · `AC-04`, `AC-27` |
| `FL15-S05` | Mobile: Action Sheet `...` xem/chia sẻ PDF | `SCR-S17-19` | Action Sheet trên thẻ phiếu | `ACT-S17-076` | Xem / Chia sẻ PDF | `accounting-m-sheet-btn-pdf` | `POST /documents/{type}/{id}/render` | Mobile · `AC-22`, `AC-27` |
| `FL16-S01` | Tự động bootstrap Lớp A khi bật module | `SCR-S17-18` | `/settings/apps/accounting?section=starter` | `ACT-S17-077` | Huy hiệu sẵn sàng (Checklist) | `accounting-starter-auto-status` | `GET /settings/readiness` | Hệ thống · `AC-28`, `AC-29`, `AC-30` |
| `FL16-S02` | Đồng bộ cấu hình mặc định còn thiếu | `SCR-S17-18` | `/settings/apps/accounting?section=starter` | `ACT-S17-078` | Đồng bộ còn thiếu (Header) | `accounting-settings-btn-sync` | `POST /settings/bootstrap-defaults` | Desktop · `AC-28`, `AC-29`, `AC-30` |
| `FL16-S03` | Nạp dữ liệu mẫu Công ty Minh An (Lớp B) | `SCR-S17-18` | `/settings/apps/accounting?section=starter&drawer=seed` | `ACT-S17-079` | Nạp dữ liệu mẫu (Footer) | `accounting-settings-btn-seed` | `POST /settings/demo-data/seed` | Desktop · `AC-31` |
| `FL16-S04` | Xóa sạch dữ liệu mẫu `DEMO` (giữ thật) | `SCR-S17-18` | `/settings/apps/accounting?section=starter&drawer=reset` | `ACT-S17-080` | Xóa sạch dữ liệu mẫu (Footer) | `accounting-settings-btn-reset` | `POST /settings/demo-data/reset` | Desktop · `AC-31` |

---

## 3. Danh Mục Màn Hình, Route Canonical, Alias Matrix & Context Continuity

### 3.1. Danh mục 20 màn hình (`SCR-S17-00` – `SCR-S17-19`)
| Mã SCR | Tên màn hình | Loại | Route canonical | Root ID (`hostId`) | Title key (`<h1>`) |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `SCR-S17-00` | Tổng quan Thu Chi (`CFO Cockpit`) | Page | `/apps/accounting/home` | `accounting-home-root` | `accounting.home.title` |
| `SCR-S17-01` | Chế độ Kế toán, `COA` & Số dư đầu kỳ | Page + Tabs | `/apps/accounting/setup` | `accounting-setup-root` | `accounting.setup.title` |
| `SCR-S17-02` | Quỹ, TK Ngân hàng (`VietQR`) & Kỳ | Page + Tabs | `/apps/accounting/treasury-setup` | `accounting-tsetup-root` | `accounting.tsetup.title` |
| `SCR-S17-03` | Đề nghị Thu / Chi (`05-TT`) | Page + Drawers | `/apps/accounting/requests` | `accounting-req-root` | `accounting.req.title` |
| `SCR-S17-04` | Sổ Quỹ, Phiếu Thu/Chi/UNC & Chuyển quỹ | Page + Tabs | `/apps/accounting/cashbook` | `accounting-cash-root` | `accounting.cash.title` |
| `SCR-S17-05` | Tạm ứng (`141`) & Hoàn ứng (`GRID`) | Page + Tabs | `/apps/accounting/advances` | `accounting-adv-root` | `accounting.adv.title` |
| `SCR-S17-06` | Đối soát Sao kê `Split-View` & `FX` | Split-View | `/apps/accounting/bank-recon` | `accounting-bank-root` | `accounting.bank.title` |
| `SCR-S17-07` | Công nợ `AR/AP`, Tuổi nợ & `Offset` | Page + Tabs | `/apps/accounting/ar-ap` | `accounting-arap-root` | `accounting.arap.title` |
| `SCR-S17-08` | Đợt Thanh toán lô (`Payment Run`) | Page + Drawer | `/apps/accounting/payment-runs` | `accounting-prun-root` | `accounting.prun.title` |
| `SCR-S17-09` | Ma trận Định khoản & Inbox Outbox | Page + Tabs | `/apps/accounting/posting-matrix` | `accounting-matrix-root` | `accounting.matrix.title` |
| `SCR-S17-10` | Sổ cái `GL`, Bút toán & Giá thành `154` | Page + Tabs | `/apps/accounting/gl` | `accounting-gl-root` | `accounting.gl.title` |
| `SCR-S17-11` | Sổ TSCĐ (`211/214`), `CCDC` & `242` | Page + Tabs | `/apps/accounting/assets` | `accounting-asset-root` | `accounting.asset.title` |
| `SCR-S17-12` | Sổ Thuế GTGT (`VAT`) & Khấu trừ | Page + Tabs | `/apps/accounting/vat` | `accounting-vat-root` | `accounting.vat.title` |
| `SCR-S17-13` | Đóng sổ 8 bước, Dự phòng & Thuế HL | Page + Tabs | `/apps/accounting/closing` | `accounting-close-root` | `accounting.close.title` |
| `SCR-S17-14` | Hồ sơ BCTC (`B01..B09`) & `AJE/RJE` | Page + Nested | `/apps/accounting/fs-dossiers` | `accounting-fs-root` | `accounting.fs.title` |
| `SCR-S17-15` | Vốn cổ phần, `EPS` & Vốn IPO | Page + Tabs | `/apps/accounting/equity-ipo` | `accounting-eq-root` | `accounting.eq.title` |
| `SCR-S17-16` | Bên liên quan (`RPT`) & `CBTT TT96` | Page + Tabs | `/apps/accounting/rpt-disclosure` | `accounting-rpt-root` | `accounting.rpt.title` |
| `SCR-S17-17` | Hợp nhất `TT202`, `VAS 28` & `VAS-IFRS` | Page + Tabs | `/apps/accounting/consolidation` | `accounting-cons-root` | `accounting.cons.title` |
| `SCR-S17-18` | Kiểm toán 4 tầng, Xuất mẫu & Cài đặt | Drawer / Settings | `/settings/apps/accounting` | `accounting-settings-root` | `accounting.settings.title` |
| `SCR-S17-19` | Ứng dụng Di động Ionic | Mobile Tabs | `/apps/accounting/mobile/*` | `accounting-m-root` | `accounting.mobile.title` |

### 3.2. Ma trận Entry Alias & Context Continuity
- `/apps/accounting`, `/apps/accounting/`, `/apps/accounting/home/` -> `replaceUrl` sang `/apps/accounting/home` (0 push thừa, đúng 1 request `GET /overview`).
- `/apps/accounting/settings` -> `replaceUrl` sang `/settings/apps/accounting`.
- **Context Continuity key:** `openerp.ctx.v1.accounting.<tenantId>.<userId>` — chỉ lưu `branchId`, `periodKey`, `cashAccountId`, `activeTab` (`<= 2048 byte`, cấm token/PII/tiền/lượng/search text).

---

## 4. Thiết Kế Chi Tiết Từng Màn Hình & Từng Nút Bấm (`SCR-S17-00` – `SCR-S17-19`)

*(Tất cả màn hình dùng chung `app-page-header` (1 `<h1>` + 1 `app-info-tooltip`), `app-filter-toolbar` (`32±1px` desktop, `>= 40px` mobile), `app-table` cố định Header/Footer mặc định `100` dòng/trang + `app-table-columns` + `ContextMenuService`, `app-drawer` stacked, `app-form-grid`/`app-form-section`/`app-form-field`/`app-form-actions`, và trạng thái `app-skeleton-table` / Empty CTA / Error retry / Forbidden 403 / Module Disabled.)*

### 4.1. `SCR-S17-00` — Tổng quan Thu Chi (`CFO Cockpit`)
- **Phục vụ BA:** `FL02-S01`. **Wireframe:** Header `[H1] Tổng quan Thu Chi (i)` -> Filter `[Chi nhánh | Kỳ | Quỹ]` -> 5 thẻ `Physical | Pending Inflow | Committed Outflow | Available Liquidity | Net Working Capital` -> Biểu đồ dòng tiền + Bảng cảnh báo đến hạn.
- **Trường/Filter:** `app-filter-field` (`accounting-home-filter-period`, `accounting-home-filter-branch`, `accounting-home-filter-account`).
- **Nút bấm:** `ACT-S17-007` (`FL02-S01`, `accounting-home-filter-period`, `GET /overview`, Desktop `h-8`).
- **Trạng thái & Responsive:** `app-skeleton-card`, Empty khi chưa có quỹ, `390x844` chuyển sang `SCR-S17-19`.

### 4.2. `SCR-S17-01` — Chế độ Kế toán, `COA` & Số dư đầu kỳ
- **Phục vụ BA:** `FL01-S01`, `FL01-S02`, `FL01-S05`. **Tabs (`app-tab-strip`):** `Chế độ & Nâng cấp` | `Cây Tài khoản` | `Số dư Đầu kỳ`.
- **Trường/Cột:** `app-sharp-select` (chế độ), `app-table` cây TK (Mã, Tên, Cấp, Tính chất, Theo dõi đối tác/ngoại tệ, Trạng thái), bảng nhập đầu kỳ (`BigDecimal`, dòng cân bằng lệch `0`).
- **Nút bấm:**
  - `ACT-S17-001` (`FL01-S01`, `accounting-setup-btn-save-mode`, `PRIMARY/SM/SHARP`, `POST /settings/mode/upgrade`, chặn hạ cấp `409`).
  - `ACT-S17-002` (`FL01-S02`, `accounting-coa-btn-create`, `PRIMARY/SM/SHARP`, `POST /accounts` & `/decide`, kiểm `Maker-Checker`).
  - `ACT-S17-005` (`FL01-S05`, `accounting-opening-btn-post`, `PRIMARY/SM/SHARP`, `POST /opening-balances/post`, chặn lệch Nợ/Có `409`).
- **Trạng thái:** `app-skeleton-table`, banner lệch cân bằng màu cảnh báo rõ tại footer.

### 4.3. `SCR-S17-02` — Quỹ Tiền mặt, TK Ngân hàng (`VietQR`) & Kỳ kế toán
- **Phục vụ BA:** `FL01-S03`, `FL01-S04`, `FL01-S06`. **Tabs:** `Quỹ & Ngân hàng` | `Năm & Kỳ kế toán`.
- **Trường/Cột:** `app-sharp-input` (mã, tên, số TK), `app-catalog-picker` (Mã BIN `NAPAS`), xem trước `VietQR`, bảng 12 kỳ (`Mở / Khóa mềm / Khóa cứng`).
- **Nút bấm:**
  - `ACT-S17-003` (`FL01-S03`, `accounting-tsetup-btn-add-account`, `POST /cash-accounts`).
  - `ACT-S17-004` (`FL01-S04`, `accounting-tsetup-btn-init-year`, `POST /fiscal-periods/init-year`).
  - `ACT-S17-006` (`FL01-S06`, `accounting-period-btn-unlock`, `ContextMenuService`, `POST /fiscal-periods/{id}/decide-unlock`, bắt buộc lý do + `Maker-Checker`).
- **Trạng thái:** 403 khi tự duyệt mở khóa; cảnh báo kỳ tạm mở.

### 4.4. `SCR-S17-03` — Đề nghị Thu / Chi (`05-TT`)
- **Phục vụ BA:** `FL02-S02`, `FL02-S03`. **Tabs:** `Tất cả` | `Chờ tôi duyệt`.
- **Trường/Cột:** Loại, Mã phiếu, Đối tác, Số tiền, Khoản mục, Chi nhánh/Phòng ban/Dự án (`%`), Cờ `RPT`, Trạng thái, Ngăn tạo (`app-form-grid` + lưới phân bổ `%`).
- **Nút bấm:**
  - `ACT-S17-008` (`FL02-S02`, `accounting-req-btn-create`, `POST /payment-requests` + `/submit`, kiểm tổng `% == 100%` và Nghị quyết `RPT`).
  - `ACT-S17-009` (`FL02-S03`, `accounting-req-btn-approve`, `POST /payment-requests/{id}/decide`, kiểm `SoD`).
- **Trạng thái:** Inline error dưới trường sai; Empty CTA nếu có quyền tạo.

### 4.5. `SCR-S17-04` — Sổ Quỹ, Phiếu Thu/Chi/UNC & Chuyển quỹ nội bộ
- **Phục vụ BA:** `FL02-S04`, `FL02-S05`, `FL02-S06`, `FL02-S07`. **Tabs:** `Sổ Quỹ` | `Hàng đợi Thủ quỹ` | `Chuyển quỹ nội bộ`.
- **Summary Strip:** `Tồn đầu kỳ + Tổng Thu - Tổng Chi = Tồn cuối kỳ` cố định phía trên bảng.
- **Nút bấm:**
  - `ACT-S17-010` (`FL02-S04`, `accounting-cash-btn-create`, `POST /vouchers` + `/decide`, kiểm `Available Liquidity`).
  - `ACT-S17-011` (`FL02-S05`, `accounting-cash-btn-execute`, `POST /vouchers/{id}/execute`, kiểm `4-Eyes` & quỹ phụ trách).
  - `ACT-S17-012` (`FL02-S06`, `accounting-cash-btn-transfer`, `POST /fund-transfers`, loại khỏi `B02-DN`).
  - `ACT-S17-013` (`FL02-S07`, `accounting-cash-ctx-reverse`, `ContextMenuService`, `POST /vouchers/{id}/reverse`, cấm sửa/xóa dòng `EXECUTED`).
- **Trạng thái:** Watermark `ĐÃ CHI TIỀN`/`ĐÃ ĐẢO` khi in; 409 khi hai thủ quỹ bấm đồng thời.

### 4.6. `SCR-S17-05` — Tạm ứng (`141`) & Quyết toán Hoàn ứng (`GRID`)
- **Phục vụ BA:** `FL03-S01`..`FL03-S05`. **Tabs:** `Tạm ứng` | `Hoàn ứng` | `Dư nợ 141`.
- **Trường/Cột:** Nhân viên, Dự án, Ngày cam kết hoàn, Số tiền ứng, Đã quyết toán, Còn lại, Quá hạn (ngày); lưới `GRID` tách VAT + ảnh hóa đơn.
- **Nút bấm:**
  - `ACT-S17-014` (`FL03-S01`, `accounting-adv-btn-create`, `POST /advances`, kiểm trần & quá hạn).
  - `ACT-S17-015` (`FL03-S02`, `accounting-adv-btn-disburse`, `POST /advances/{id}/disburse`, cộng dư nợ `141`).
  - `ACT-S17-016` (`FL03-S03`, `accounting-claim-btn-create`, `POST /expense-claims` + `/submit`, tự tính chênh lệch 3 nhánh).
  - `ACT-S17-017` (`FL03-S04`, `accounting-claim-btn-settle`, `POST /expense-claims/{id}/settle`, khóa lựa chọn trừ lương nếu `payroll` tắt).
  - `ACT-S17-018` (`FL03-S05`, `accounting-adv-btn-remind`, `GET /advances/balances`, nhắc hạn / cấn trừ nghỉ việc).

### 4.7. `SCR-S17-06` — Đối soát Sao kê Ngân hàng (`Split-View`) & Tỷ giá `FX`
- **Phục vụ BA:** `FL04-S01`..`FL04-S05`. **Wireframe:** Trái `Dòng sao kê chưa khớp` | Phải `Gợi ý khớp tự động + Quy tắc tạo nhanh`; Tab `Đánh giá tỷ giá cuối kỳ 413`.
- **Nút bấm:**
  - `ACT-S17-019` (`FL04-S01`, `accounting-bank-btn-import`, `POST /bank-statements/import`, báo dòng mới/trùng).
  - `ACT-S17-020` (`FL04-S02`, `accounting-bank-btn-match`, `POST /bank-statements/lines/{id}/match`, khớp 1-1/1-N).
  - `ACT-S17-021` (`FL04-S03`, `accounting-bank-btn-quick-create`, `POST /bank-statements/lines/{id}/quick-create`, phí/lãi/lệch lẻ).
  - `ACT-S17-022` (`FL04-S04`, `accounting-fx-btn-settle`, `POST /allocations`, tự tính `515/635`).
  - `ACT-S17-023` (`FL04-S05`, `accounting-fx-btn-reval-post`, `POST /fx-revaluations/post`, chống chạy đúp kỳ).

### 4.8. `SCR-S17-07` — Công nợ Tổng hợp (`AR/AP`), Tuổi nợ & `AR-AP Offset`
- **Phục vụ BA:** `FL05-S01`, `FL05-S02`, `FL05-S03`, `FL05-S04`, `FL05-S06`. **Tabs:** `Phải thu (131)` | `Phải trả (331)` | `Tuổi nợ 5 rổ` | `Tiền ứng trước` | `Bù trừ 2 chiều`.
- **Nút bấm:**
  - `ACT-S17-024` (`FL05-S01`, `accounting-arap-tab-aging`, `GET /open-items/aging`).
  - `ACT-S17-025` (`FL05-S02`, `accounting-arap-btn-allocate`, `POST /allocations`, hỗ trợ `FIFO` + CKTT sớm).
  - `ACT-S17-026` (`FL05-S03`, `accounting-arap-btn-apply-prepay`, `POST /prepayments/apply`).
  - `ACT-S17-027` (`FL05-S04`, `accounting-arap-btn-offset`, `POST /offsets` + `/decide`, `<= min(AR, AP)`).
  - `ACT-S17-029` (`FL05-S06`, `accounting-arap-btn-bulk-mail`, `POST /documents/DEBT_CONFIRM/batch/email`, nhúng `VietQR`).

### 4.9. `SCR-S17-08` — Đợt Thanh toán lô (`AP Payment Run`)
- **Phục vụ BA:** `FL05-S05`. **Wireframe:** Lọc hóa đơn đến hạn `7/14 ngày` + Thẻ `Available Liquidity` + Bảng chọn dòng chi + Footer `[Gửi duyệt 1 gói | Xuất file UNC ngân hàng]`.
- **Nút bấm:** `ACT-S17-028` (`FL05-S05`, `accounting-prun-btn-create`, `POST /payment-runs` & `GET /payment-runs/{id}/export-bank`).

### 4.10. `SCR-S17-09` — Ma trận Định khoản (`Auto-Posting Matrix`) & Inbox Outbox
- **Phục vụ BA:** `FL06-S01`, `FL06-S02`. **Tabs:** `Quy tắc Định khoản` | `Sự kiện liên phân hệ`.
- **Nút bấm:**
  - `ACT-S17-030` (`FL06-S01`, `accounting-matrix-btn-approve`, `PUT /posting-rules/{id}` & `/decide`, `Maker-Checker`).
  - `ACT-S17-031` (`FL06-S02`, `accounting-inbox-btn-retry`, `POST /inbox-events/{id}/retry`, chỉ cho dòng `FAILED_MAPPING`).

### 4.11. `SCR-S17-10` — Sổ cái `GL`, Bút toán Tổng hợp & Giá thành `154`
- **Phục vụ BA:** `FL06-S03`, `FL06-S04`, `FL06-S05`, `FL06-S06`. **Tabs:** `Sổ Cái / Nhật ký chung / CĐPS` | `Bút toán Tổng hợp` | `Giá thành 154` | `P&L đa chiều`.
- **Nút bấm:**
  - `ACT-S17-032` (`FL06-S03`, `accounting-gl-btn-create`, `POST /journals` + `/decide`, chặn lệch Nợ/Có).
  - `ACT-S17-033` (`FL06-S04`, `accounting-gl-ctx-reverse`, `ContextMenuService`, `POST /journals/{id}/reverse`).
  - `ACT-S17-034` (`FL06-S05`, `accounting-cost-btn-post`, `POST /cost-allocations/post`).
  - `ACT-S17-035` (`FL06-S06`, `accounting-gl-tab-ledger`, `GET /ledgers/general` & `/reports/pnl`, click drill-down).

### 4.12. `SCR-S17-11` — Sổ TSCĐ (`211/214`), `CCDC` & Chi phí trả trước (`242`)
- **Phục vụ BA:** `FL07-S01`..`FL07-S05`. **Tabs:** `Danh sách Thẻ tài sản` | `Khấu hao tháng`.
- **Nút bấm:**
  - `ACT-S17-036` (`FL07-S01`, `accounting-asset-btn-create`, `POST /fixed-assets`).
  - `ACT-S17-037` (`FL07-S02`, `accounting-asset-ctx-transfer`, `ContextMenuService`, `POST /fixed-assets/{id}/events`).
  - `ACT-S17-038` (`FL07-S03`, `accounting-depr-btn-post`, `POST /depreciations/post`, chống chạy đúp).
  - `ACT-S17-039` (`FL07-S04`, `accounting-depr-ctx-reverse`, `ContextMenuService`, `POST /depreciations/{id}/reverse`).
  - `ACT-S17-040` (`FL07-S05`, `accounting-asset-ctx-dispose`, `ContextMenuService`, `POST /fixed-assets/{id}/events`).

### 4.13. `SCR-S17-12` — Sổ Thuế GTGT (`VAT Register`) & Khấu trừ
- **Phục vụ BA:** `FL08-S01`..`FL08-S04`. **Tabs:** `Hóa đơn VAT` | `Bảng kê Mua/Bán` | `Khấu trừ 3331/1331`.
- **Nút bấm:**
  - `ACT-S17-041` (`FL08-S01`, `accounting-vat-btn-create`, `POST /vat-invoices`, chặn trùng `(MST+Ký hiệu+Số)`).
  - `ACT-S17-042` (`FL08-S02`, `accounting-vat-btn-export`, `GET /vat-invoices/register`).
  - `ACT-S17-043` (`FL08-S03`, `accounting-vat-btn-deduct`, `POST /vat-deductions/post`).
  - `ACT-S17-044` (`FL08-S04`, `accounting-vat-ctx-adjust`, `ContextMenuService`, `POST /vat-invoices/{id}/adjust`).

### 4.14. `SCR-S17-13` — Đóng sổ 8 bước, Dự phòng `229/352` & Thuế Hoãn lại
- **Phục vụ BA:** `FL09-S01`..`FL09-S05`. **Tabs:** `Checklist 8 bước` | `Dự phòng 229/352` | `Thuế TNDN & 243/347` | `Kết chuyển 911` | `Biên bản & Khóa kỳ`.
- **Nút bấm:**
  - `ACT-S17-045` (`FL09-S01`, `accounting-close-btn-scan`, `GET /closing/{periodKey}/checklist`).
  - `ACT-S17-046` (`FL09-S02`, `accounting-close-btn-provision`, `POST /closing/{periodKey}/provisions`).
  - `ACT-S17-047` (`FL09-S03`, `accounting-close-btn-cit`, `POST /closing/{periodKey}/cit-tax`).
  - `ACT-S17-048` (`FL09-S04`, `accounting-close-btn-911`, `POST /closing/{periodKey}/close-911`).
  - `ACT-S17-049` (`FL09-S05`, `accounting-close-btn-hard-lock`, `POST /fiscal-periods/{id}/lock`, khóa nếu `< 8/8`).

### 4.15. `SCR-S17-14` — Hồ sơ BCTC (`B01/B02/B03/B09`) & Kiểm toán `AJE/RJE`
- **Phục vụ BA:** `FL10-S01`..`FL10-S06`. **Tabs:** `B01-DN` | `B02-DN (EPS)` | `B03 Trực tiếp` | `B03 Gián tiếp` | `B09-DN (30+ biểu)` | `AJE/RJE` | `Trước vs Sau KT`.
- **Nút bấm:**
  - `ACT-S17-050` (`FL10-S01`, `accounting-fs-btn-create`, `POST /fs-dossiers`).
  - `ACT-S17-051` (`FL10-S02`, `accounting-fs-btn-save-note`, `PUT /fs-dossiers/{id}/notes/{code}`).
  - `ACT-S17-052` (`FL10-S03`, `accounting-fs-btn-approve-pre`, `POST /fs-dossiers/{id}/approve`, 3 cấp).
  - `ACT-S17-053` (`FL10-S04`, `accounting-fs-btn-add-aje`, `POST /fs-dossiers/{id}/adjustments`).
  - `ACT-S17-054` (`FL10-S05`, `accounting-fs-tab-compare`, `GET /fs-dossiers/{id}/compare-audit`).
  - `ACT-S17-055` (`FL10-S06`, `accounting-fs-btn-publish`, `POST /documents/FS_DOSSIER/{id}/render`, khóa nếu bất cân).

### 4.16. `SCR-S17-15` — Vốn Cổ phần, `ESOP`, `EPS` & Tiến độ Vốn IPO
- **Phục vụ BA:** `FL11-S01`, `FL11-S02`, `FL12-S05`. *(Ẩn khỏi menu nếu `is_public_listed_company = false`.)*
- **Tabs:** `Vốn & Cổ tức` | `Tính EPS (VAS 30)` | `Giải ngân Vốn IPO`.
- **Nút bấm:**
  - `ACT-S17-056` (`FL11-S01`, `accounting-eq-btn-create`, `POST /equity/events`).
  - `ACT-S17-057` (`FL11-S02`, `accounting-eq-btn-calc-eps`, `POST /equity/eps/calculate`).
  - `ACT-S17-065` (`FL12-S05`, `accounting-ipo-btn-add-item`, `POST /ipo-proceeds`).

### 4.17. `SCR-S17-16` — Bên Liên quan (`RPT`), Lịch `CBTT TT96` & Thù lao
- **Phục vụ BA:** `FL11-S03`, `FL11-S04`, `FL11-S05`, `FL12-S04`. *(Ẩn nếu `is_public_listed_company = false`.)*
- **Tabs:** `Danh bạ RPT` | `Thuyết minh & Thù lao` | `Lịch CBTT TT96`.
- **Nút bấm:**
  - `ACT-S17-058` (`FL11-S03`, `accounting-rpt-btn-create`, `POST /rpt/parties`).
  - `ACT-S17-059` (`FL11-S04`, `accounting-rpt-btn-resolution`, `PUT /payment-requests/{id}/rpt`).
  - `ACT-S17-060` (`FL11-S05`, `accounting-rpt-btn-sync-b09`, `GET /rpt/summary`).
  - `ACT-S17-064` (`FL12-S04`, `accounting-cbtt-btn-generate`, `POST /disclosures/{id}/generate-tt96`).

### 4.18. `SCR-S17-17` — Hợp nhất `TT202`, `Segment (VAS 28)` & Lớp `VAS-IFRS`
- **Phục vụ BA:** `FL12-S01`, `FL12-S02`, `FL12-S03`, `FL12-S06`.
- **Tabs:** `Cấu trúc Tập đoàn` | `Loại trừ TT202` | `Bộ phận VAS 28` | `Chuyển đổi VAS-IFRS`.
- **Nút bấm:**
  - `ACT-S17-061` (`FL12-S01`, `accounting-cons-btn-add-entity`, `POST /consolidation/entities`).
  - `ACT-S17-062` (`FL12-S02`, `accounting-cons-btn-run`, `POST /consolidation/run`).
  - `ACT-S17-063` (`FL12-S03`, `accounting-cons-btn-segment`, `GET /reports/segments`).
  - `ACT-S17-066` (`FL12-S06`, `accounting-ifrs-btn-create`, `POST /ifrs-adjustments`).

### 4.19. `SCR-S17-18` — Kiểm toán 4 tầng, Biểu mẫu, Xuất mẫu & Cài đặt Gói Khởi tạo SME
- **Phục vụ BA:** `FL13-S01`, `FL13-S02`, `FL14-S01`..`FL14-S03`, `FL16-S01`..`FL16-S04`.
- **Sections:** `Chính sách & IPO/SoD` | `Biểu mẫu động` | `Gói Khởi tạo DN nhỏ (Readiness + Dữ liệu mẫu 2 lớp)` | Stacked Drawers `?drawer=audit` & `?drawer=doc-output`.
- **Nút bấm:**
  - `ACT-S17-067` (`FL13-S01`, `accounting-audit-btn-open`, `GET /audit/{entityType}/{entityId}`).
  - `ACT-S17-068` (`FL13-S02`, `accounting-settings-btn-save`, `PUT /settings/policy`, bắt buộc lý do nếu bật `sod_relaxed_small_team`).
  - `ACT-S17-069` (`FL14-S01`, `accounting-settings-btn-form`, mở `/apps/form`).
  - `ACT-S17-070` (`FL14-S02`, `accounting-form-dynamic-host`, `FormDefinitionQueryApi`).
  - `ACT-S17-071` (`FL14-S03`, `accounting-docout-btn-export`, `POST /documents/{type}/{id}/render`).
  - `ACT-S17-077` (`FL16-S01`, `accounting-starter-auto-status`, `GET /settings/readiness`).
  - `ACT-S17-078` (`FL16-S02`, `accounting-settings-btn-sync`, `POST /settings/bootstrap-defaults`).
  - `ACT-S17-079` (`FL16-S03`, `accounting-settings-btn-seed`, `POST /settings/demo-data/seed`).
  - `ACT-S17-080` (`FL16-S04`, `accounting-settings-btn-reset`, `POST /settings/demo-data/reset`, xác nhận cụm từ trước khi xóa).

### 4.20. `SCR-S17-19` — Ứng dụng Di động Ionic (`390x844`, Touch Target `>= 40px`)
- **Phục vụ BA:** `FL15-S01`..`FL15-S05`. **Bottom Tabs:** `Tổng quan` | `Gửi đề nghị` | `Cần duyệt` | `Thủ quỹ`.
- **Nút bấm (`>= 40x40px`, `overflow = 0`):**
  - `ACT-S17-072` (`FL15-S01`, `accounting-m-home-btn-refresh`, `GET /overview`).
  - `ACT-S17-073` (`FL15-S02`, `accounting-m-req-btn-submit`, `POST /payment-requests` / `/expense-claims`).
  - `ACT-S17-074` (`FL15-S03`, `accounting-m-apr-btn-approve`, `POST /{doc}/{id}/decide`).
  - `ACT-S17-075` (`FL15-S04`, `accounting-m-cash-btn-execute`, `POST /vouchers/{id}/execute`).
  - `ACT-S17-076` (`FL15-S05`, `accounting-m-sheet-btn-pdf`, `POST /documents/{type}/{id}/render`).

---

## 5. Stable Element ID Inventory, Từ Điển i18n, Static Cache & Ma Trận Viewport

- **Prefix ID:** `accounting-<screen>-<element>[-<key>]` (ASCII `kebab-case`, duy nhất DOM, 0 ID ngẫu nhiên).
- **Từ điển `vi.json`/`en.json`:** 100% enum, nhãn, tooltip, mã lỗi `ACCOUNTING_*` hiển thị qua `TranslateDirective`/`TranslatePipe`; 0 emoji Unicode; 0 mã enum/UUID thô.
- **Static Cache:** `/index.html` & `/modules/accounting/**` -> `Cache-Control: no-cache` (`styles.css?v=<build-token>`); asset root có hash -> `public, max-age=31536000, immutable`; kiểm chứng `served == local`.
- **Viewport Matrix:** Desktop `1440x1000`, `1366x768`; Rail `840x700`; Mobile `390x844` (`overflow = 0`, touch `>= 40px`); Low viewport `911x433`.

---

## 6. Checklist Cổng Review Điểm 2 (SA Screen & Button Gate)

- [x] Bảng ánh xạ Phần 2 phủ **80/80** thao tác `FL01-S01`..`FL16-S04` từ `ANL-S17-001` v1.0 (0 thiếu, 0 mồ côi).
- [x] Đủ **20 màn hình `SCR-S17-00`..`SCR-S17-19`**, **80 `ACT-S17-*` duy nhất**, `#accounting-*` hợp lệ.
- [x] 100% component dùng thật từ `@shared/components/index.ts`; 0 Modal popup thay thế được bằng Drawer/Split-View; 0 emoji Unicode; 0 `.spec.ts`.
- [x] Đủ chuẩn Sprint 13/14 (1 `<h1>`, alignment `32±1px`/`>=40px`, Context Continuity, URL state, static cache, 5 viewports).

---

## 7. Lịch Sử Phiên Bản

| Phiên bản | Ngày | Thay đổi | Người thực hiện / Trạng thái |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-28 | Khởi tạo thiết kế chi tiết 20 màn hình & 80 nút bấm ánh xạ 1-1 theo `ANL-S17-001` v1.0 (**Điểm Review 2**) | `sdlc-architect` (PM tuần tự) / Draft — Self-reviewed |
