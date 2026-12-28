# [DES-UI-S15-001] Thiết Kế Chi Tiết Từng Màn Hình & Từng Nút Bấm — Mua Hàng & Cung Ứng (`purchasing`)

> **Điểm Review 2 của Chủ dự án / Khách hàng:** Tài liệu này được chuẩn hóa theo [SA_UI_DESIGN_TEMPLATE.md](../../../../system/templates/SA_UI_DESIGN_TEMPLATE.md). Toàn bộ **17 màn hình/khung (`SCR-S15-00`..`SCR-S15-16`)** và **71 nút bấm, thẻ, menu chuột phải, nút chân ngăn, nút di động (`ACT-S15-001`..)** đều được ánh xạ **1-1** với **71 bước thao tác (`FL01-S01`..`FL15-S04`)** tại [ANL-S15-001](../../02_analysis/01_ANL-S15-001_purchasing_supply_workflows.md) (`v1.1` — **Điểm Review 1**). Chủ dự án chỉ cần review 2 tài liệu này trước khi tách item lập trình.

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `DES-UI-S15-001` / Thiết kế UI/UX màn hình & nút bấm (SA — Điểm Review 2) / Sprint 15 (`sprint_15_plugin_purchasing`) |
| Trạng thái / phiên bản / cập nhật | Draft / Self-reviewed — Pending Owner Review / `0.2` / `2026-12-28` |
| Owner / reviewer | `sdlc-architect` (PM thực hiện tuần tự) / Self-reviewed; Pending Owner & Independent Review |
| Đầu vào | [ANL-S15-001](../../02_analysis/01_ANL-S15-001_purchasing_supply_workflows.md) (v1.1 — Điểm Review 1), [CONF-S15-001](../../04_confirmation/01_CONF-S15-001_sprint_15_scope_and_ac.md) (v1.0 + Delta v1.1), [DES-API-S15-001](../api/01_DES-API-S15-001_purchasing_api_design.md) (v0.2), [ui_ux_standards.md](../../../../../.agents/rules/ui_ux_standards.md) §1–§13 |
| Đọc trước / đọc tiếp | Đọc trước: [ANL-S15-001](../../02_analysis/01_ANL-S15-001_purchasing_supply_workflows.md) → [DES-API-S15-001](../api/01_DES-API-S15-001_purchasing_api_design.md) / Đọc tiếp: [TRACE-S15-001](../01_TRACE-S15-001_requirements_traceability.md) |

---

## 1. Bất Biến UI/UX & Kiến Trúc Frontend Bắt Buộc

- **Đóng gói same-origin (`@shared/module-host`):** `/modules/purchasing/main.js`, `/modules/purchasing/styles.css?v=<build-token>`, `/modules/purchasing/i18n/{vi,en}.json`; manifest `GET /api/v1/modules/ui-manifest`; gọi trực tiếp `/api/v1/purchasing/**` qua `@shared` (`ApiService`/`HttpClient`, cấm `fetch()`).
- **High-Density & Sharp + Anti-Modal + Route-Driven State:** `text-xs`/`text-sm`, `rounded-none`/`rounded-sm` (cấm `rounded-xl`/`rounded-full`), Nested Routes (`Supplier 360`), Split-View (`Bid Comparison`, `3-Way Match`), Stacked Drawers (`?drawer=...`); đồng bộ 2 chiều tab/filter/sort/page/size/columns/drawer/stepper lên URL.
- **Chuẩn Sprint 13/14 (`ui_ux_standards.md` §7–§13):**
  - 1 `<h1>`/màn qua `app-page-header` (không lặp tiêu đề/phụ đề/breadcrumb/section-bar); tối đa 1 `app-info-tooltip` nghiệp vụ.
  - **Copy thuần nghiệp vụ (§10):** 0 thuật ngữ kỹ thuật trong mọi label/tooltip/placeholder/lỗi/empty/toast; parity `vi`/`en` 100%; Zero-Emoji; icon SVG độc lập qua `app-icon`.
  - **Alignment (§11–§12):** `app-filter-toolbar`/`app-filter-field` (`32±1px` desktop, `>= 40px` mobile, thu gọn `?filters=1` giữ bảng `>= 200px`); `app-form-grid`/`app-form-section`/`app-form-field`/`app-input-group`/`app-form-actions` (footer phụ→chính, cấm gán `bg-*`/`border-t` vào `[drawer-footer]`, không che trường cuối).
  - **Context Continuity (§13):** key `openerp.ctx.v1.purchasing.<tenantId>.<userId>`, whitelist trường an toàn (`branchId`, `departmentId`, `period`, `activeTab`), `<= 2048 byte`, URL-first `replaceUrl`, 1 request scoped.
  - **Data View Table (§7):** `app-table` cố định header/footer chỉ cuộn nội dung, mặc định `100` dòng/trang (`20/50/100/200`), ẩn/hiện & đổi thứ tự cột (`app-table-columns`), `ContextMenuService` chuột phải (fallback mobile Action Sheet `>= 40px`).
  - **Stable Element ID (§8):** prefix `purchasing-<screen>-<element>[-<key>]` ASCII `kebab-case`; shared component dùng `hostId`/`titleId`/`inputId`/`buttonId`/`panelId` (cấm input tên `id`).
  - **0 file `.spec.ts`**; kiểm chứng ở `1440×1000`, `1366×768`, `840×700`, `390×844`, `911×433`.

---

## 2. Bảng Ánh Xạ 1-1 BA → SA (`Master Map: 71/71 Thao Tác`)

| Mã BA (`OP ID`) | Tóm tắt thao tác BA | Màn hình (`SCR ID`) | Route / Query URL | Mã nút (`ACT ID`) | Nhãn & Vị trí | Stable Element `#id` | API / Event gọi | Nền tảng & AC |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL01-S01` | Mở danh sách, lọc, sắp xếp NCC | `SCR-S15-01` | `/apps/purchasing/suppliers` | `ACT-S15-010` | Lọc / Tìm kiếm (Filter) | `purchasing-supplier-filter-q` | `GET /api/v1/purchasing/suppliers` | Desktop · `AC-03`, `AC-18` |
| `FL01-S02` | Tạo hồ sơ NCC mới | `SCR-S15-01` | `?drawer=supplier-create` | `ACT-S15-011` | Thêm nhà cung cấp (Header) | `purchasing-supplier-btn-create` | `POST /api/v1/purchasing/suppliers` | Desktop · `AC-03`, `AC-22` |
| `FL01-S03` | Mở hồ sơ Supplier 360 & chuyển thẻ | `SCR-S15-02` | `/apps/purchasing/suppliers/:id/overview` | `ACT-S15-020` | Mở hồ sơ 360 (Row/Ctx) | `purchasing-supplier-ctx-open360` | `GET /api/v1/purchasing/suppliers/{id}` | Desktop · `AC-03`, `AC-19` |
| `FL01-S04` | Đề xuất đổi STK / sửa MST (Maker) | `SCR-S15-02` | `/suppliers/:id/bank-accounts?drawer=bank-change` | `ACT-S15-021` | Đề xuất đổi tài khoản (Thẻ NH) | `purchasing-sup360-btn-bank-change` | `POST /suppliers/{id}/change-requests` | Desktop · `AC-21` |
| `FL01-S05` | CFO duyệt / từ chối đổi STK / MST (Checker) | `SCR-S15-02` | `/suppliers/:id/bank-accounts?drawer=bank-review` | `ACT-S15-022` | Duyệt thay đổi (Drawer Footer) | `purchasing-sup360-btn-change-approve` | `POST /suppliers/{id}/change-requests/{reqId}/decide` | Desktop · `AC-21` |
| `FL01-S06` | Đưa vào `Blacklist` / đề nghị mở lại | `SCR-S15-02` | `?drawer=supplier-blacklist` | `ACT-S15-023` | Đưa vào danh sách cấm (Header/Ctx) | `purchasing-sup360-btn-blacklist` | `POST /suppliers/{id}/blacklist` | Desktop · `AC-03`, `AC-21` |
| `FL01-S07` | Thêm/sửa/đặt chính liên hệ NCC | `SCR-S15-02` | `/suppliers/:id/contacts?drawer=contact` | `ACT-S15-024` | Thêm liên hệ (Thẻ Liên hệ) | `purchasing-sup360-btn-add-contact` | `POST /suppliers/{id}/contacts` | Desktop · `AC-03` |
| `FL01-S08` | Quản lý hồ sơ pháp lý KYC & cảnh báo hạn 30 ngày | `SCR-S15-02` | `/suppliers/:id/kyc?drawer=kyc-doc` | `ACT-S15-025` | Thêm giấy tờ pháp lý (Thẻ KYC) | `purchasing-sup360-btn-add-kyc` | `POST /suppliers/{id}/kyc-documents` | Desktop · `AC-03` |
| `FL02-S01` | Thêm/sửa cặp `(SKU, NCC)` đạt chuẩn `AVL` | `SCR-S15-03` | `/apps/purchasing/avl?drawer=avl-form` | `ACT-S15-030` | Thêm mặt hàng đạt chuẩn (Header) | `purchasing-avl-btn-create` | `POST /api/v1/purchasing/avl` | Desktop · `AC-03` |
| `FL02-S02` | Quản lý bảng giá bậc số lượng | `SCR-S15-03` | `/apps/purchasing/avl?tab=pricelists&drawer=pricelist` | `ACT-S15-031` | Thêm bảng giá (Header/Ctx) | `purchasing-pricelist-btn-create` | `POST /api/v1/purchasing/pricelists` | Desktop · `AC-03` |
| `FL02-S03` | Hệ thống tự tính điểm `Scorecard` | `SCR-S15-03` | `/apps/purchasing/avl?tab=scorecard` | `ACT-S15-032` | Tự động cập nhật (Banner/Thẻ) | `purchasing-scorecard-auto-badge` | Outbox `inventory.voucher.posted` / `SES` / `Match` | Hệ thống · `AC-16` |
| `FL02-S04` | Xem `Scorecard` & chứng từ nguồn | `SCR-S15-03` | `/apps/purchasing/avl?tab=scorecard&drawer=score-detail` | `ACT-S15-033` | Xem chứng từ nguồn (Thẻ) | `purchasing-scorecard-btn-sources` | `GET /suppliers/{id}/scorecards` | Desktop · `AC-16` |
| `FL03-S01` | Thiết lập ngân sách phòng ban | `SCR-S15-04` | `/apps/purchasing/budgets?drawer=budget-create` | `ACT-S15-040` | Thiết lập ngân sách (Header) | `purchasing-budget-btn-create` | `POST /api/v1/purchasing/budgets` | Desktop · `AC-04` |
| `FL03-S02` | Điều chỉnh hạn mức ngân sách | `SCR-S15-04` | `?drawer=budget-adjust&id=<id>` | `ACT-S15-041` | Điều chỉnh hạn mức (Ctx) | `purchasing-budget-ctx-adjust` | `POST /budgets/{id}/adjust` | Desktop · `AC-04`, `AC-21` |
| `FL03-S03` | Xem sổ biến động ngân sách bất biến | `SCR-S15-04` | `?drawer=budget-ledger&id=<id>` | `ACT-S15-042` | Xem sổ biến động (Row/Ctx) | `purchasing-budget-ctx-ledger` | `GET /budgets/{id}/ledger` | Desktop · `AC-04`, `AC-21` |
| `FL04-S01` | Tạo `PR` phòng ban qua biểu mẫu động | `SCR-S15-05` | `/apps/purchasing/requisitions?drawer=pr-form` | `ACT-S15-050` | Tạo đề nghị mua (Header) | `purchasing-pr-btn-create` | `POST /api/v1/purchasing/requisitions` | Desktop · `AC-05`, `AC-22` |
| `FL04-S02` | Tạo `PR` từ gợi ý tồn kho dưới `Min` | `SCR-S15-05` | `?drawer=pr-reorder` | `ACT-S15-051` | Gợi ý bổ sung tồn kho (Header) | `purchasing-pr-btn-reorder` | `GET /requisitions/reorder-suggestions` | Desktop · `AC-05` |
| `FL04-S03` | Tạo `PR` từ đơn bán `CRM` thiếu hàng | `SCR-S15-05` | `?drawer=pr-crm-demand` | `ACT-S15-052` | Tạo từ đơn bán thiếu hàng (Header) | `purchasing-pr-btn-crm-demand` | `GET /requisitions/crm-demands` | Desktop · `AC-05` |
| `FL04-S04` | Gửi duyệt `PR` & kiểm ngân sách | `SCR-S15-05` | `?drawer=pr-detail&id=<id>` | `ACT-S15-053` | Gửi duyệt (Drawer Footer) | `purchasing-pr-btn-submit` | `POST /requisitions/{id}/submit` | Desktop · `AC-04`, `AC-05` |
| `FL04-S05` | Duyệt / từ chối `PR` (`SoD`) | `SCR-S15-05` | `?tab=pending&drawer=pr-detail&id=<id>` | `ACT-S15-054` | Phê duyệt / Từ chối (Footer) | `purchasing-pr-btn-approve` | `POST /requisitions/{id}/decide` | Desktop · `AC-04`, `AC-21` |
| `FL04-S06` | Gộp nhiều `PR` đã duyệt sang `RFQ/PO` | `SCR-S15-05` | `/apps/purchasing/requisitions?drawer=consolidate` | `ACT-S15-055` | Gộp tạo RFQ / PO (Bulk bar) | `purchasing-pr-btn-consolidate-rfq` | `POST /requisitions/consolidate` | Desktop · `AC-05` |
| `FL04-S07` | Hủy đề nghị mua (`PR`) | `SCR-S15-05` | `?drawer=pr-cancel&id=<id>` | `ACT-S15-056` | Hủy đề nghị mua (Ctx/Footer) | `purchasing-pr-btn-cancel` | `POST /requisitions/{id}/cancel` | Desktop · `AC-05` |
| `FL05-S01` | Tạo nháp `RFQ` & chọn NCC (`>= 2`) | `SCR-S15-06` | `/apps/purchasing/rfqs?drawer=rfq-create` | `ACT-S15-060` | Tạo RFQ (Header) | `purchasing-rfq-btn-create` | `POST /api/v1/purchasing/rfqs` | Desktop · `AC-03`, `AC-06` |
| `FL05-S02` | Phát hành & gửi email mời thầu hàng loạt | `SCR-S15-06` | `?drawer=doc-output&entity=RFQ&id=<id>` | `ACT-S15-061` | Gửi email hàng loạt (Drawer) | `purchasing-rfq-btn-bulk-email` | `POST /rfqs/{id}/send-invitations` | Desktop · `AC-23` |
| `FL05-S03` | Nhập báo giá NCC quy đổi `Base UoM` | `SCR-S15-07` | `/apps/purchasing/rfqs/:id/compare?drawer=quote-entry` | `ACT-S15-070` | Nhập báo giá NCC (Thẻ NCC) | `purchasing-rfq-btn-enter-quote` | `POST /rfqs/{id}/quotations` | Desktop · `AC-06` |
| `FL05-S04` | So sánh báo giá `Split-View` & tách chọn | `SCR-S15-07` | `/apps/purchasing/rfqs/:id/compare` | `ACT-S15-071` | Chọn trọn gói / Tách dòng (Matrix) | `purchasing-bid-btn-split-award` | `GET /rfqs/{id}/comparison` | Desktop · `AC-06` |
| `FL05-S05` | Trình duyệt chọn thầu / chốt thầu | `SCR-S15-07` | `/apps/purchasing/rfqs/:id/compare` | `ACT-S15-072` | Trình duyệt chọn thầu (Footer) | `purchasing-bid-btn-submit-award` | `POST /rfqs/{id}/award` | Desktop · `AC-06`, `AC-21` |
| `FL05-S06` | Quản lý duyệt / từ chối chọn thầu | `SCR-S15-07` | `/apps/purchasing/rfqs/:id/compare` | `ACT-S15-073` | Duyệt chọn thầu (Footer) | `purchasing-bid-btn-approve-award` | `POST /rfqs/{id}/award/decide` | Desktop · `AC-06`, `AC-21` |
| `FL05-S07` | Mời chào giá lại vòng 2 (`BAFO`) | `SCR-S15-07` | `/apps/purchasing/rfqs/:id/compare?drawer=requote` | `ACT-S15-074` | Mời chào giá lại (Toolbar) | `purchasing-bid-btn-requote` | `POST /rfqs/{id}/requote` | Desktop · `AC-06` |
| `FL06-S01` | Tạo & gửi duyệt Hợp đồng khung | `SCR-S15-08` | `/apps/purchasing/blanket-orders?drawer=bpa-create` | `ACT-S15-080` | Tạo hợp đồng khung (Header) | `purchasing-bpa-btn-create` | `POST /blanket-orders` + `/submit` | Desktop · `AC-07` |
| `FL06-S02` | Tạo đơn gọi hàng (`Release PO`) khóa trần | `SCR-S15-08` | `?drawer=release-po&blanketId=<id>` | `ACT-S15-081` | Tạo đơn gọi hàng (Row/Ctx) | `purchasing-bpa-ctx-release` | `POST /blanket-orders/{id}/release-po` | Desktop · `AC-07`, `AC-16` |
| `FL06-S03` | Đóng / gia hạn hợp đồng khung | `SCR-S15-08` | `?drawer=bpa-close&id=<id>` | `ACT-S15-082` | Đóng hợp đồng (Ctx/Footer) | `purchasing-bpa-btn-close` | `POST /blanket-orders/{id}/close` | Desktop · `AC-07` |
| `FL07-S01` | Tạo `Standard PO` (tách Kho vs Dịch vụ) | `SCR-S15-09` | `/apps/purchasing/orders?drawer=po-create` | `ACT-S15-090` | Tạo đơn mua (Header) | `purchasing-po-btn-create` | `POST /api/v1/purchasing/orders` | Desktop · `AC-08` |
| `FL07-S02` | Gửi duyệt / phê duyệt `PO` & đồng bộ Kho | `SCR-S15-09` | `?drawer=po-detail&id=<id>` | `ACT-S15-091` | Phê duyệt đơn (Footer) | `purchasing-po-btn-approve` | `POST /orders/{id}/decide` | Desktop · `AC-04`, `AC-08`, `AC-21` |
| `FL07-S03` | Tạo `PO Change Order` lưu revision | `SCR-S15-09` | `?drawer=po-change&id=<id>` | `ACT-S15-092` | Điều chỉnh đơn hàng (Header/Ctx) | `purchasing-po-btn-change-order` | `POST /orders/{id}/change-order` | Desktop · `AC-09` |
| `FL07-S04` | Đóng phần dư `PO` (`Close Short`) | `SCR-S15-09` | `?drawer=po-close-short&id=<id>` | `ACT-S15-093` | Đóng phần dư (Ctx/Footer) | `purchasing-po-btn-close-short` | `POST /orders/{id}/close-short` | Desktop · `AC-09` |
| `FL07-S05` | In / xuất / gửi email `PO` cho NCC | `SCR-S15-09` | `?drawer=doc-output&entity=PO&id=<id>` | `ACT-S15-094` | In / Gửi NCC (Header/Ctx) | `purchasing-po-btn-doc-output` | `POST /documents/PO/{id}/email` | Desktop · `AC-23` |
| `FL07-S06` | Thiết lập lịch giao nhiều đợt & % tạm ứng `PO` | `SCR-S15-09` | `?drawer=po-detail&id=<id>&tab=schedule` | `ACT-S15-096` | Lưu lịch giao nhiều đợt (Tab) | `purchasing-po-btn-save-schedule` | `PUT /orders/{id}/delivery-schedules` | Desktop · `AC-08` |
| `FL08-S01` | Đồng bộ tiến độ nhận hàng/QC từ `inventory` | `SCR-S15-09` | `?drawer=po-detail&id=<id>&tab=receipts` | `ACT-S15-095` | Thẻ tiến độ nhận hàng (Tab) | `purchasing-po-tab-receipts` | Outbox `inventory.voucher.posted` | Hệ thống · `AC-10` |
| `FL08-S02` | Lập & gửi duyệt biên bản nghiệm thu `SES` | `SCR-S15-10` | `/apps/purchasing/ses?drawer=ses-create` | `ACT-S15-100` | Lập biên bản nghiệm thu (Header) | `purchasing-ses-btn-create` | `POST /ses` + `/submit` | Desktop · `AC-11`, `AC-21`, `AC-22` |
| `FL08-S03` | Duyệt / từ chối biên bản `SES` (`SoD`) | `SCR-S15-10` | `?drawer=ses-detail&id=<id>` | `ACT-S15-101` | Duyệt nghiệm thu (Footer) | `purchasing-ses-btn-approve` | `POST /ses/{id}/decide` | Desktop · `AC-11`, `AC-21` |
| `FL08-S04` | Lập phiếu phân bổ `Landed Cost` & xem trước | `SCR-S15-11` | `/apps/purchasing/landed-costs?drawer=lcv-create` | `ACT-S15-110` | Xem trước phân bổ (Footer) | `purchasing-lcv-btn-preview` | `POST /landed-costs/preview` | Desktop · `AC-12` |
| `FL08-S05` | Xác nhận phân bổ `Landed Cost` sang Kho | `SCR-S15-11` | `?drawer=lcv-detail&id=<id>` | `ACT-S15-111` | Xác nhận phân bổ (Footer) | `purchasing-lcv-btn-post` | `POST /landed-costs/{id}/post` | Desktop · `AC-12` |
| `FL09-S01` | Nhập `Vendor Bill` chống trùng hóa đơn | `SCR-S15-12` | `/apps/purchasing/bills?drawer=bill-create` | `ACT-S15-120` | Nhập hóa đơn NCC (Header) | `purchasing-bill-btn-create` | `POST /api/v1/purchasing/bills` | Desktop · `AC-13` |
| `FL09-S02` | Đối chiếu 3 cột `PO \| GR/SES \| Bill` | `SCR-S15-12` | `/apps/purchasing/bills/:id/match` | `ACT-S15-121` | Mở đối chiếu 3 chiều (Ctx/Row) | `purchasing-bill-ctx-match` | `GET /bills/{id}/three-way-match` | Desktop · `AC-13` |
| `FL09-S03` | Ghi sổ công nợ từ hóa đơn `MATCHED` | `SCR-S15-12` | `/apps/purchasing/bills/:id/match` | `ACT-S15-122` | Ghi sổ công nợ (Footer) | `purchasing-match-btn-post` | `POST /bills/{id}/post` | Desktop · `AC-13`, `AC-14` |
| `FL09-S04` | Đề nghị / CFO duyệt `Variance Override` | `SCR-S15-12` | `/apps/purchasing/bills/:id/match?drawer=override` | `ACT-S15-123` | Duyệt ngoại lệ sai số (Footer) | `purchasing-match-btn-override` | `POST /bills/{id}/variance-override/decide` | Desktop · `AC-13`, `AC-21` |
| `FL09-S05` | Chạy đối chiếu 3 chiều lại (`Re-run Match`) | `SCR-S15-12` | `/apps/purchasing/bills/:id/match` | `ACT-S15-124` | Chạy đối chiếu lại (Header/Footer) | `purchasing-match-btn-rerun` | `POST /bills/{id}/rerun-match` | Desktop · `AC-13` |
| `FL10-S01` | Lập phiếu chi / tạm ứng NCC | `SCR-S15-13` | `/apps/purchasing/ap?tab=payments&drawer=pay-create` | `ACT-S15-130` | Lập phiếu chi / Tạm ứng (Header) | `purchasing-ap-btn-create-payment` | `POST /api/v1/purchasing/payments` | Desktop · `AC-14` |
| `FL10-S02` | Cấn trừ tạm ứng / `Debit Note` vào hóa đơn | `SCR-S15-13` | `/apps/purchasing/ap?tab=payments&drawer=offset` | `ACT-S15-131` | Cấn trừ công nợ (Row/Ctx) | `purchasing-ap-btn-offset` | `POST /payments/{id}/offset` | Desktop · `AC-14` |
| `FL10-S03` | Xem `AP Ledger` & `AP Aging` 5 rổ | `SCR-S15-13` | `/apps/purchasing/ap?tab=aging` | `ACT-S15-132` | Chuyển thẻ Sổ nợ / Tuổi nợ (Tab) | `purchasing-ap-tab-aging` | `GET /ap/aging` · `GET /ap/ledger` | Desktop · `AC-14` |
| `FL10-S04` | Báo cáo chi tiêu, biến động giá & đơn trễ | `SCR-S15-13` | `/apps/purchasing/reports?tab=spend` | `ACT-S15-133` | Lọc & chuyển thẻ báo cáo (Tab) | `purchasing-report-tab-spend` | `GET /reports/spend` | Desktop · `AC-16` |
| `FL10-S05` | Đề nghị & CFO duyệt đảo phiếu chi (`Reversal`) | `SCR-S15-13` | `/apps/purchasing/ap?tab=payments&drawer=pay-reverse` | `ACT-S15-134` | Đề nghị đảo phiếu chi (Ctx) | `purchasing-ap-ctx-reverse-payment` | `POST /payments/{id}/reverse` | Desktop · `AC-14`, `AC-21` |
| `FL11-S01` | Tạo & gửi kho phiếu trả hàng NCC | `SCR-S15-14` | `/apps/purchasing/returns?drawer=return-create` | `ACT-S15-140` | Tạo phiếu trả hàng (Header) | `purchasing-return-btn-create` | `POST /returns` + `/submit` | Desktop · `AC-15` |
| `FL11-S02` | Tự sinh `Debit Note` khi kho xuất trả xong | `SCR-S15-14` | `/apps/purchasing/returns?tab=debit-notes` | `ACT-S15-141` | Mở chứng từ giảm trừ (Row) | `purchasing-return-link-debitnote` | Outbox `inventory.voucher.posted` | Hệ thống · `AC-15` |
| `FL11-S03` | In / gửi email `Debit Note` cho NCC | `SCR-S15-14` | `?drawer=doc-output&entity=DEBIT_NOTE&id=<id>` | `ACT-S15-142` | In / Gửi NCC (Ctx/Footer) | `purchasing-dn-btn-doc-output` | `POST /documents/DEBIT_NOTE/{id}/email` | Desktop · `AC-23` |
| `FL11-S04` | Ghi nhận NCC hoàn tiền mặt/CK từ `Debit Note` | `SCR-S15-14` | `/apps/purchasing/returns?tab=debit-notes&drawer=refund` | `ACT-S15-143` | Ghi nhận hoàn tiền (Ctx/Footer) | `purchasing-dn-btn-refund` | `POST /debit-notes/{id}/refund-receipt` | Desktop · `AC-15` |
| `FL12-S01` | Mở Drawer Kiểm toán 4 tầng (`Audit & Lineage`) | `SCR-S15-15` | `?drawer=audit&entity=<t>&id=<id>&auditTab=approval` | `ACT-S15-150` | Lịch sử & Kiểm toán (Header/Ctx) | `purchasing-audit-btn-open` | `GET /audit/{entityType}/{entityId}` | Desktop · `AC-21` |
| `FL12-S02` | Lưu cấu hình chính sách mua hàng Tenant | `SCR-S15-15` | `/settings/apps/purchasing?section=policy` | `ACT-S15-151` | Lưu cấu hình (Footer) | `purchasing-settings-btn-save-policy` | `PUT /settings/policy` | Desktop · `AC-21` |
| `FL13-S01` | Mở trình thiết kế biểu mẫu động (`form`) | `SCR-S15-15` | `/settings/apps/purchasing?section=forms` | `ACT-S15-152` | Mở thiết kế biểu mẫu (Dòng) | `purchasing-settings-btn-open-form` | Route `/apps/form` (module `form`) | Desktop · `AC-22` |
| `FL13-S02` | Render đúng `form_version` chứng từ lịch sử | `SCR-S15-15` | Mọi Drawer chi tiết có `form_version` | `ACT-S15-153` | Khu vực trường mở rộng (Read-only) | `purchasing-form-dynamic-host` | `FormDefinitionQueryApi` (in-process) | Desktop & Mobile · `AC-22` |
| `FL13-S03` | Mở Drawer kết xuất/in/gửi email mẫu | `SCR-S15-15` | `?drawer=doc-output&entity=<t>&id=<id>` | `ACT-S15-154` | Tải tệp / In / Gửi email (Footer) | `purchasing-docout-btn-export` | `POST /documents/{type}/{id}/render` | Desktop & Mobile · `AC-23` |
| `FL14-S01` | Mobile: Tạo nhanh `PR` (Form động) | `SCR-S15-16` | `/apps/purchasing/mobile/pr/new` | `ACT-S15-160` | Tạo đề nghị mua (+) (Mobile Bar) | `purchasing-m-pr-btn-create` | `POST /requisitions` + `/submit` | Mobile · `AC-18`, `AC-20` |
| `FL14-S02` | Mobile: Duyệt nhanh `PR / PO / Chọn thầu` | `SCR-S15-16` | `/apps/purchasing/mobile/approvals` | `ACT-S15-161` | Phê duyệt / Từ chối (Card Footer) | `purchasing-m-apr-btn-approve` | `POST /{doc}/{id}/decide` | Mobile · `AC-20`, `AC-21` |
| `FL14-S03` | Mobile: Nghiệm thu `SES` kèm camera & chữ ký | `SCR-S15-16` | `/apps/purchasing/mobile/ses/new` | `ACT-S15-162` | Chụp ảnh & Gửi nghiệm thu | `purchasing-m-ses-btn-submit` | `POST /ses` + `/submit` | Mobile · `AC-11`, `AC-20` |
| `FL14-S04` | Mobile: Tra cứu nhanh NCC & Scorecard | `SCR-S15-16` | `/apps/purchasing/mobile/suppliers` | `ACT-S15-163` | Gọi / Email nhanh (Thẻ NCC) | `purchasing-m-sup-btn-call` | `GET /suppliers` | Mobile · `AC-20` |
| `FL14-S05` | Mobile: Action Sheet `...` xem/chia sẻ PDF | `SCR-S15-16` | Action Sheet trên `PO / SES` | `ACT-S15-164` | Xem / Chia sẻ PDF (Action Sheet) | `purchasing-m-sheet-btn-pdf` | `POST /documents/{type}/{id}/render` | Mobile · `AC-18`, `AC-23` |
| `FL15-S01` | Tự động khởi tạo gói mặc định Lớp A khi bật module | `SCR-S15-15` | `/settings/apps/purchasing?section=starter` | `ACT-S15-155` | Huy hiệu trạng thái tự động (Checklist) | `purchasing-starter-auto-status` | `GET /settings/readiness` | Hệ thống · `AC-24`, `AC-25`, `AC-26` |
| `FL15-S02` | Kiểm tra sẵn sàng & đồng bộ cấu hình mặc định thiếu | `SCR-S15-15` | `/settings/apps/purchasing?section=starter` | `ACT-S15-156` | Đồng bộ cấu hình mặc định còn thiếu | `purchasing-settings-btn-sync-defaults` | `POST /settings/bootstrap-defaults` | Desktop · `AC-24`, `AC-25`, `AC-26` |
| `FL15-S03` | Nạp dữ liệu mẫu dùng thử DN nhỏ (`Công ty Minh An`) | `SCR-S15-15` | `/settings/apps/purchasing?section=starter&drawer=demo-seed` | `ACT-S15-157` | Nạp dữ liệu mẫu dùng thử | `purchasing-settings-btn-seed-demo` | `POST /settings/demo-data/seed` | Desktop · `AC-27` |
| `FL15-S04` | Xóa sạch dữ liệu mẫu `DEMO` (giữ dữ liệu thật) | `SCR-S15-15` | `/settings/apps/purchasing?section=starter&drawer=demo-reset` | `ACT-S15-158` | Xóa sạch dữ liệu mẫu | `purchasing-settings-btn-reset-demo` | `POST /settings/demo-data/reset` | Desktop · `AC-27` |

---

## 3. Danh Mục Màn Hình, Route Canonical, Alias Matrix & Context Continuity

### 3.1. Danh mục 17 màn hình (`SCR-S15-00` – `SCR-S15-16`)

| Mã SCR | Tên màn hình | Loại | Route canonical | Root ID (`hostId`) | Title key (`<h1>`) |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `SCR-S15-00` | Tổng quan Mua hàng | Page | `/apps/purchasing/home` | `purchasing-home-root` | `purchasing.home.title` |
| `SCR-S15-01` | Danh sách Nhà cung cấp | Page + Drawer | `/apps/purchasing/suppliers` | `purchasing-supplier-root` | `purchasing.supplier.title` |
| `SCR-S15-02` | Hồ sơ Nhà cung cấp 360 | Nested Routes | `/apps/purchasing/suppliers/:id/overview` | `purchasing-sup360-root` | `purchasing.sup360.title` |
| `SCR-S15-03` | `AVL`, Bảng giá & `Scorecard` | Page + Tabs + Drawer | `/apps/purchasing/avl` | `purchasing-avl-root` | `purchasing.avl.title` |
| `SCR-S15-04` | Ngân sách Phòng ban | Page + Drawers | `/apps/purchasing/budgets` | `purchasing-budget-root` | `purchasing.budget.title` |
| `SCR-S15-05` | Đề nghị Mua hàng (`PR`) | Page + Drawers | `/apps/purchasing/requisitions` | `purchasing-pr-root` | `purchasing.pr.title` |
| `SCR-S15-06` | Yêu cầu Báo giá (`RFQ`) | Page + Drawer | `/apps/purchasing/rfqs` | `purchasing-rfq-root` | `purchasing.rfq.title` |
| `SCR-S15-07` | Ma trận So sánh Báo giá | Split-View | `/apps/purchasing/rfqs/:id/compare` | `purchasing-bid-root` | `purchasing.bid.title` |
| `SCR-S15-08` | Hợp đồng Khung (`Blanket`) | Page + Drawers | `/apps/purchasing/blanket-orders` | `purchasing-bpa-root` | `purchasing.bpa.title` |
| `SCR-S15-09` | Đơn Đặt Hàng (`PO`) | Page + Drawers | `/apps/purchasing/orders` | `purchasing-po-root` | `purchasing.po.title` |
| `SCR-S15-10` | Nghiệm thu Dịch vụ (`SES`) | Page + Drawer | `/apps/purchasing/ses` | `purchasing-ses-root` | `purchasing.ses.title` |
| `SCR-S15-11` | Phân bổ Chi phí Mua hàng | Page + Drawer | `/apps/purchasing/landed-costs` | `purchasing-lcv-root` | `purchasing.lcv.title` |
| `SCR-S15-12` | Hóa đơn & Đối chiếu 3 Chiều | Page + 3-Col Split | `/apps/purchasing/bills` · `/bills/:id/match` | `purchasing-bill-root` | `purchasing.bill.title` |
| `SCR-S15-13` | Công nợ (`AP`), Thanh toán & Báo cáo | Page + Tabs | `/apps/purchasing/ap` · `/reports` | `purchasing-ap-root` | `purchasing.ap.title` |
| `SCR-S15-14` | Trả hàng NCC & `Debit Note` | Page + Tabs | `/apps/purchasing/returns` | `purchasing-return-root` | `purchasing.return.title` |
| `SCR-S15-15` | Kiểm toán 4 tầng, Xuất mẫu & Cài đặt | Stacked Drawer / Settings | `?drawer=audit\|doc-output` · `/settings/apps/purchasing` | `purchasing-settings-root` | `purchasing.settings.title` |
| `SCR-S15-16` | Ứng dụng Di động Ionic | Mobile Tabs | `/apps/purchasing/mobile/*` | `purchasing-m-root` | `purchasing.mobile.title` |

### 3.2. Ma trận Entry Alias & Context Continuity
- `/apps/purchasing`, `/apps/purchasing/` → `replaceUrl` sang `/apps/purchasing/home` (0 push thừa, đúng 1 request `GET /api/v1/purchasing/overview`, Back về trang trước đúng).
- `/apps/purchasing/home/` → `replaceUrl` bỏ trailing slash. `/apps/purchasing/settings` → `replaceUrl` sang `/settings/apps/purchasing` *(nếu Core `legacyModuleRedirectGuard` vẫn còn hoạt động theo ghi nhận `DEV-S14-ROUTE-01`, module giữ segment tương đối và không lặp prefix)*.
- **Context Continuity key:** `openerp.ctx.v1.purchasing.<tenantId>.<userId>` — chỉ lưu `branchId`, `departmentId`, `period`, `activeTab` (`<= 2048 byte`, cấm lưu token/PII/tiền/lượng/search text).

---

## 4. Thiết Kế Chi Tiết Từng Màn Hình & Từng Nút Bấm (`SCR-S15-00` – `SCR-S15-16`)

> **Quy ước chung cho 100% bảng dữ liệu (`SCR-S15-01/03/04/05/06/08/09/10/11/12/13/14`):** dùng `app-table` cố định Header/Footer chỉ cuộn nội dung; mặc định `100` dòng/trang (`20/50/100/200`); `app-table-columns` ẩn/hiện & đổi thứ tự cột; `app-filter-toolbar` + `app-filter-field` (desktop `32±1px`, mobile thu gọn `?filters=1`, touch `>= 40px`, bảng `>= 200px`); `app-skeleton-table` khi loading; empty state nghiệp vụ + CTA theo quyền; error banner `code` + nút thử lại; module tắt ẩn menu và không gọi API dữ liệu.

### 4.1. `SCR-S15-00` — App Shell & Tổng Quan Mua Hàng (`/apps/purchasing/home`)
- **Wireframe & Header:** `app-page-header` (`<h1>` `purchasing-home-title`, 1 `app-info-tooltip` `purchasing-home-info`), thanh `app-tab-strip` nhóm phân tầng (Tổng quan | Nguồn cung | Đề nghị & Hỏi giá | Đặt hàng & Nghiệm thu | Hóa đơn & Công nợ | Trả hàng | Báo cáo), 4 thẻ KPI (`PR` chờ duyệt, `PO` quá hạn giao, Hóa đơn bị khóa lệch, Hợp đồng khung sắp hết hạn/cạn trần), chip ngữ cảnh Chi nhánh/Phòng ban (có nút đổi/bỏ chọn).
- **Nút bấm chính (`ACT-S15-001`..`003`):**
  - `purchasing-home-ctx-clear` (`ghost/sm/sharp`, icon `x`, hiện khi có ngữ cảnh nhớ): xóa bộ nhớ + URL `replaceUrl`.
  - `purchasing-home-btn-quick-pr` (`primary/sm/sharp`, icon `plus`, quyền `purchasing:pr:create`): chuyển `/apps/purchasing/requisitions?drawer=pr-form`.
  - `purchasing-home-btn-overdue` (`secondary/sm/sharp`, icon `clock`): chuyển `/apps/purchasing/reports?tab=overdue`.

### 4.2. `SCR-S15-01` — Danh Sách Nhà Cung Cấp (`Suppliers`)
- **Wireframe:**
```text
+---------------------------------------------------------------------------------+
| [H1] Nhà cung cấp (i)                                   [+ Thêm nhà cung cấp]   |
+---------------------------------------------------------------------------------+
| [Tìm tên/mã/MST] [Trạng thái v] [Nhóm NCC v]       [Xóa lọc] [Cột v]            |
+---------------------------------------------------------------------------------+
| Mã NCC | Tên nhà cung cấp | MST | Nhóm | Điểm | Trạng thái | Tạm khóa chi | ... |
| (cuộn dọc trong bảng; chuột phải mở menu thao tác)                              |
+---------------------------------------------------------------------------------+
| Footer cố định: Tổng X nhà cung cấp | 100/trang v | < 1 2 >                     |
+---------------------------------------------------------------------------------+
```
- **Trường / Cột / Bộ lọc:** Bộ lọc `purchasing-supplier-filter-q` (`app-sharp-input`), `purchasing-supplier-filter-status` (`app-sharp-select`), `purchasing-supplier-filter-group` (`app-catalog-picker`). Cột: `supplier_code`, `name`, `tax_code`, `group_code`, `latest_score`, `lifecycle_status` (`app-badge` qua `enum.pur_supplier_status.*`), `payment_hold_pending_bank` (huy hiệu "Chờ duyệt đổi STK"). Drawer tạo mới: `app-form-grid` (Tên, MST, Nhóm, Điều khoản TT, Tiền tệ, Địa chỉ, Liên hệ chính, STK đầu tiên + vùng `form` động `purchasing-form-dynamic-host`).
- **Bảng Nút Bấm (`SCR-S15-01`):**

| `ACT ID` | BA `OP ID` | Vị trí | Nhãn `vi` & Icon | Style | `#id` (`buttonId`) | Điều kiện Hiện/Bật | Hành vi → API → Phản hồi / Lỗi | Desktop / Mobile |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `ACT-S15-010` | `FL01-S01` | Filter toolbar | Tìm kiếm / Xóa lọc (`search`/`x`) | `SECONDARY/SM/SHARP` | `purchasing-supplier-filter-q` | Quyền `supplier:read` | Debounce 300ms → sync `?q=&page=0` → `GET /suppliers` | Desktop luôn hiện; Mobile `?filters=1` |
| `ACT-S15-011` | `FL01-S02` | Header | Thêm nhà cung cấp (`plus`) | `PRIMARY/SM/SHARP` | `purchasing-supplier-btn-create` | Quyền `supplier:manage` | Mở `?drawer=supplier-create` → nút Lưu `purchasing-supplier-btn-save` gọi `POST /suppliers`; `409` trùng MST hiện inline tại MST | Desktop `h-8`; Mobile `>=40px` |
| `ACT-S15-012` | `FL01-S03` | Context Menu dòng | Mở hồ sơ 360 (`eye`) | Context Menu | `purchasing-supplier-ctx-open360` | Quyền `supplier:read` | Điều hướng `/apps/purchasing/suppliers/:id/overview` | Mobile Action Sheet `>=40px` |
| `ACT-S15-013` | `FL12-S01` | Context Menu dòng | Lịch sử & Kiểm toán (`history`) | Context Menu | `purchasing-supplier-ctx-audit` | Quyền `audit:read` | Mở `?drawer=audit&entity=SUPPLIER&id=<id>` | Mobile ẩn |

### 4.3. `SCR-S15-02` — Hồ Sơ Nhà Cung Cấp 360 (`/apps/purchasing/suppliers/:id/*`)
- **Bố cục:** `app-page-header` (tên kèm mã NCC, huy hiệu trạng thái, cảnh báo "Đang tạm khóa chi do chờ duyệt đổi tài khoản ngân hàng" nếu có). Child routes `app-tab-strip`: `overview`, `bank-accounts`, `contacts`, `avl`, `pricelists`, `scorecard`, `orders`, `debt`.
- **Bảng Nút Bấm (`SCR-S15-02`):**

| `ACT ID` | BA `OP ID` | Vị trí | Nhãn `vi` & Icon | Style | `#id` | Điều kiện Hiện/Bật | Hành vi → API → Phản hồi / Lỗi | Desktop / Mobile |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `ACT-S15-020` | `FL01-S03` | Tab strip | 8 thẻ con (`overview`..`debt`) | Tab | `purchasing-sup360-tab-<name>` | Quyền `supplier:read` | Child route push giữ Back/Forward | Cuộn ngang nội bộ trên mobile |
| `ACT-S15-021` | `FL01-S04` | Thẻ Ngân hàng | Đề xuất đổi tài khoản (`edit`) | `SECONDARY/SM/SHARP` | `purchasing-sup360-btn-bank-change` | Quyền `supplier:manage`, chưa có phiếu chờ | Mở `?drawer=bank-change` (nhập STK mới, lý do, đính kèm) → `POST /suppliers/{id}/change-requests`; bật cờ tạm khóa chi | Desktop |
| `ACT-S15-022` | `FL01-S05` | Drawer Duyệt đổi | Duyệt thay đổi / Từ chối (`check`/`x`) | `PRIMARY` / `DANGER` | `purchasing-sup360-btn-change-approve` | Quyền `supplier:approve` & **`actor != maker`** | `POST /suppliers/{id}/change-requests/{reqId}/decide`; tự duyệt -> `403` | Desktop |
| `ACT-S15-023` | `FL01-S06` | Header actions | Đưa vào danh sách cấm / Đề nghị mở lại (`ban`/`rotate-ccw`) | `DANGER` / `SECONDARY` | `purchasing-sup360-btn-blacklist` | Quyền `supplier:blacklist` | Mở `?drawer=supplier-blacklist` (lý do bắt buộc) → `POST /blacklist` hoặc `change-requests (UNBLACKLIST)` | Desktop |
| `ACT-S15-024` | `FL01-S07` | Thẻ Liên hệ | Thêm liên hệ / Đặt chính (`user-plus`) | `PRIMARY/SM/SHARP` | `purchasing-sup360-btn-add-contact` | Quyền `supplier:manage` | Mở `?drawer=contact` → `POST /suppliers/{id}/contacts` | Desktop |
| `ACT-S15-025` | `FL01-S08` | Thẻ KYC | Thêm giấy tờ pháp lý (`file-check`) | `PRIMARY/SM/SHARP` | `purchasing-sup360-btn-add-kyc` | Quyền `supplier:manage` | Mở `?drawer=kyc-doc` → `POST /suppliers/{id}/kyc-documents` (cảnh báo hạn `< 30` ngày) | Desktop |

### 4.4. `SCR-S15-03` — `AVL`, Bảng Giá Bậc Số Lượng & `Supplier Scorecard` (`/apps/purchasing/avl`)
- **Bố cục:** `app-tab-strip` gồm 3 thẻ: `avl` (Cặp SKU–NCC, `MOQ`, `Lead-time`), `pricelists` (Bậc số lượng `min_qty - max_qty -> unit_price`), `scorecard` (`OTD %`, `Quality %`, `Match Compliance %`, tổng điểm `0–100` chỉ đọc).
- **Bảng Nút Bấm (`SCR-S15-03`):**

| `ACT ID` | BA `OP ID` | Vị trí | Nhãn `vi` & Icon | Style | `#id` | Điều kiện Hiện/Bật | Hành vi → API → Phản hồi / Lỗi | Desktop / Mobile |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `ACT-S15-030` | `FL02-S01` | Header (thẻ `AVL`) | Thêm mặt hàng đạt chuẩn (`plus`) | `PRIMARY/SM/SHARP` | `purchasing-avl-btn-create` | Quyền `avl:manage` | Mở `?drawer=avl-form` → `POST /avl`; chặn NCC cấm & trùng cặp (`409`) | Desktop |
| `ACT-S15-031` | `FL02-S02` | Header/Ctx (thẻ Bảng giá) | Thêm bảng giá (`plus`) | `PRIMARY/SM/SHARP` | `purchasing-pricelist-btn-create` | Quyền `avl:manage` | Mở `?drawer=pricelist` (bảng bậc thêm/xóa dòng) → `POST /pricelists`; lỗi chồng bậc inline | Desktop |
| `ACT-S15-032` | `FL02-S03` | Thẻ `Scorecard` | Huy hiệu tự động cập nhật (`activity`) | `INFO` (chỉ đọc) | `purchasing-scorecard-auto-badge` | Luôn chỉ đọc | Không có nút sửa tay điểm định lượng; hiển thị "Chưa đủ dữ liệu" khi mẫu = 0 | Desktop & Mobile |
| `ACT-S15-033` | `FL02-S04` | Dòng/Thẻ `Scorecard` | Xem chứng từ nguồn (`file-text`) | `SECONDARY/SM/SHARP` | `purchasing-scorecard-btn-sources` | Quyền `supplier:read` | Mở `?drawer=score-detail` hiển thị giao dịch cấu thành điểm | Desktop |

### 4.5. `SCR-S15-04` — Ngân Sách Phòng Ban (`/apps/purchasing/budgets`)
- **Trường / Cột:** Lọc `Năm/Kỳ`, `Chi nhánh`, `Phòng ban`, `Hạng mục`. Cột bảng: Phòng ban (tên kèm mã), Hạng mục, Kỳ, **Hạn mức**, **Đã cam kết**, **Thực chi**, **Còn lại**, Thanh % sử dụng, Chính sách vượt (`Cảnh báo & xin duyệt` / `Chặn cứng`).
- **Bảng Nút Bấm (`SCR-S15-04`):**

| `ACT ID` | BA `OP ID` | Vị trí | Nhãn `vi` & Icon | Style | `#id` | Điều kiện Hiện/Bật | Hành vi → API → Phản hồi / Lỗi | Desktop / Mobile |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `ACT-S15-040` | `FL03-S01` | Header | Thiết lập ngân sách (`plus`) | `PRIMARY/SM/SHARP` | `purchasing-budget-btn-create` | Quyền `budget:manage` | Mở `?drawer=budget-create` → `POST /budgets`; trùng kỳ `409` | Desktop |
| `ACT-S15-041` | `FL03-S02` | Context Menu dòng | Điều chỉnh hạn mức (`sliders`) | Context Menu | `purchasing-budget-ctx-adjust` | Quyền `budget:manage` | Mở `?drawer=budget-adjust&id=<id>` (lý do bắt buộc) → `POST /budgets/{id}/adjust`; dưới mức đã dùng `400` | Desktop |
| `ACT-S15-042` | `FL03-S03` | Context Menu/Row | Xem sổ biến động (`list`) | Context Menu | `purchasing-budget-ctx-ledger` | Quyền `budget:read` | Mở `?drawer=budget-ledger&id=<id>` (bảng append-only chỉ đọc) → `GET /budgets/{id}/ledger` | Desktop |

### 4.6. `SCR-S15-05` — Đề Nghị Mua Hàng (`PR`) & Gộp Yêu Cầu (`/apps/purchasing/requisitions`)
- **Wireframe:** Header (`<h1>` Đề nghị mua + 3 nút: `Gợi ý bổ sung tồn kho`, `Tạo từ đơn bán thiếu hàng`, `+ Tạo đề nghị mua`). Tab lọc nhanh (`Tất cả | Nháp | Chờ tôi duyệt | Đã duyệt | Đã đặt`). Khi tích chọn `>= 2` dòng `APPROVED` → hiện **thanh thao tác gộp nổi** (`Gộp tạo RFQ` / `Gộp tạo PO`). Drawer tạo/chi tiết `PR` có hộp tóm tắt ngân sách (`Hạn mức / Còn lại / Đề nghị / Sau duyệt`) và vùng trường động `form`.
- **Bảng Nút Bấm (`SCR-S15-05`):**

| `ACT ID` | BA `OP ID` | Vị trí | Nhãn `vi` & Icon | Style | `#id` | Điều kiện Hiện/Bật | Hành vi → API → Phản hồi / Lỗi | Desktop / Mobile |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `ACT-S15-050` | `FL04-S01` | Header | Tạo đề nghị mua (`plus`) | `PRIMARY/SM/SHARP` | `purchasing-pr-btn-create` | Quyền `pr:create` | Mở `?drawer=pr-form` → `POST /requisitions` (nạp `form` 3 tầng) | Desktop (Mobile dùng `ACT-S15-160`) |
| `ACT-S15-051` | `FL04-S02` | Header | Gợi ý bổ sung tồn kho (`package-plus`) | `SECONDARY/SM/SHARP` | `purchasing-pr-btn-reorder` | Quyền `pr:create`; module `inventory` ACTIVE | Mở `?drawer=pr-reorder` → chọn SKU → tạo `PR` nháp; khóa nếu `inventory` tắt | Desktop |
| `ACT-S15-052` | `FL04-S03` | Header | Tạo từ đơn bán thiếu hàng (`shopping-cart`) | `SECONDARY/SM/SHARP` | `purchasing-pr-btn-crm-demand` | Quyền `pr:create`; module `crm` ACTIVE | Mở `?drawer=pr-crm-demand` → chọn dòng đơn bán → tạo `PR` nháp | Desktop |
| `ACT-S15-053` | `FL04-S04` | Drawer Footer | Gửi duyệt (`send`) | `PRIMARY/SM/SHARP` | `purchasing-pr-btn-submit` | `DRAFT/REJECTED`, chủ sở hữu/mua hàng | `POST /requisitions/{id}/submit`; vượt ngân sách chặn cứng -> `409` | Desktop |
| `ACT-S15-054` | `FL04-S05` | Drawer Footer | Phê duyệt / Từ chối (`check`/`x`) | `PRIMARY` / `DANGER` | `purchasing-pr-btn-approve` | `PENDING_APPROVAL`, quyền `pr:approve`, `actor != creator` | `POST /requisitions/{id}/decide`; tự duyệt -> `403` | Desktop |
| `ACT-S15-055` | `FL04-S06` | Bulk Bar | Gộp tạo RFQ / Gộp tạo PO (`layers`) | `PRIMARY/SM/SHARP` | `purchasing-pr-btn-consolidate-rfq` | Chọn `>= 2` dòng `APPROVED` cùng loại | `POST /requisitions/consolidate` → mở màn `RFQ`/`PO` mới | Desktop |
| `ACT-S15-056` | `FL04-S07` | Ctx/Footer | Hủy đề nghị mua (`trash`) | `DANGER/SM/SHARP` | `purchasing-pr-btn-cancel` | Chưa tạo `PO` xác nhận giao | `POST /requisitions/{id}/cancel` (lý do bắt buộc) | Desktop |

### 4.7. `SCR-S15-06` — Yêu Cầu Báo Giá (`RFQ`) & Gửi Mời Thầu Hàng Loạt (`/apps/purchasing/rfqs`)
- **Trường / Cột:** Mã `RFQ`, Tiêu đề, Hạn chót nộp giá, Số NCC đã mời / đã phản hồi, Trạng thái. Drawer tạo chặn chọn NCC `BLACKLISTED`.
- **Bảng Nút Bấm (`SCR-S15-06`):**

| `ACT ID` | BA `OP ID` | Vị trí | Nhãn `vi` & Icon | Style | `#id` | Điều kiện Hiện/Bật | Hành vi → API → Phản hồi / Lỗi | Desktop / Mobile |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `ACT-S15-060` | `FL05-S01` | Header | Tạo RFQ (`plus`) | `PRIMARY/SM/SHARP` | `purchasing-rfq-btn-create` | Quyền `rfq:manage` | Mở `?drawer=rfq-create` → `POST /rfqs` | Desktop |
| `ACT-S15-061` | `FL05-S02` | Header/Ctx/Drawer | Gửi email hàng loạt (`mail`) | `SECONDARY/SM/SHARP` | `purchasing-rfq-btn-bulk-email` | `DRAFT/SENT`; `document-template` ACTIVE | Mở `?drawer=doc-output&entity=RFQ&id=<id>` → `POST /rfqs/{id}/send-invitations` tách riêng từng NCC | Desktop |

### 4.8. `SCR-S15-07` — Ma Trận So Sánh Báo Giá (`Split-View` — `/apps/purchasing/rfqs/:id/compare`)
- **Wireframe:**
```text
+---------------------------------------------------------------------------------+
| [H1] So sánh báo giá RFQ-XXXX (i)    [Nhập báo giá NCC] [Trình duyệt chọn thầu] |
+---------------------------------------------------------------------------------+
| Cột 1 (Mặt hàng | SL Base) | NCC A (Score 92) | NCC B (Score 85) | NCC C (78)   |
|  SP A - 100 Lon            | [x] 9.200 (THẤP) | [ ] 9.500        | [ ] 9.800    |
|  SP B - 50 Cái             | [ ] 45.000       | [x] 42.000 (NHANH| [ ] 43.000   |
+---------------------------------------------------------------------------------+
| Tóm tắt phương án: NCC A (920.000) | NCC B (2.100.000) | Lý do ngoại lệ: [___]  |
+---------------------------------------------------------------------------------+
```
- **Bảng Nút Bấm (`SCR-S15-07`):**

| `ACT ID` | BA `OP ID` | Vị trí | Nhãn `vi` & Icon | Style | `#id` | Điều kiện Hiện/Bật | Hành vi → API → Phản hồi / Lỗi | Desktop / Mobile |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `ACT-S15-070` | `FL05-S03` | Header / Thẻ NCC | Nhập báo giá NCC (`file-plus`) | `SECONDARY/SM/SHARP` | `purchasing-rfq-btn-enter-quote` | Chưa `AWARDED`, quyền `rfq:manage` | Mở `?drawer=quote-entry` (quy đổi `UoM`) → `POST /rfqs/{id}/quotations` | Desktop |
| `ACT-S15-071` | `FL05-S04` | Matrix toolbar | Chọn trọn gói / Tách dòng (`check-square`) | Toggle/Radio | `purchasing-bid-btn-split-award` | Đang `EVALUATING`, có `>= 1` báo giá | Cập nhật phương án chọn tại chỗ; hiện ô nhập **lý do giải trình bắt buộc** nếu không chọn giá thấp nhất | Desktop |
| `ACT-S15-072` | `FL05-S05` | Footer | Trình duyệt chọn thầu (`send`) | `PRIMARY/SM/SHARP` | `purchasing-bid-btn-submit-award` | Đã chọn đủ dòng; có giải trình nếu giá cao | `POST /rfqs/{id}/award` (gửi `workflow` hoặc sinh `PO` nháp nếu trong hạn mức) | Desktop |
| `ACT-S15-073` | `FL05-S06` | Footer | Duyệt chọn thầu / Từ chối (`check`/`x`) | `PRIMARY` / `DANGER` | `purchasing-bid-btn-approve-award` | `PENDING_AWARD_APPROVAL`, `actor != maker` | `POST /rfqs/{id}/award/decide` → sinh `PO` nháp | Desktop (Mobile xem tóm tắt ở `SCR-S15-16`) |
| `ACT-S15-074` | `FL05-S07` | Matrix toolbar | Mời chào giá lại (`BAFO`) (`refresh-cw`) | `SECONDARY/SM/SHARP` | `purchasing-bid-btn-requote` | Đang `EVALUATING`, có `>= 1` báo giá vòng 1 | Mở `?drawer=requote` → `POST /rfqs/{id}/requote` (tăng `quote_round`, giữ lịch sử v1) | Desktop |

### 4.9. `SCR-S15-08` — Hợp Đồng Khung (`Blanket Orders` — `/apps/purchasing/blanket-orders`)
- **Cột trọng tâm:** Mã HĐ, NCC, Hiệu lực, Loại trần (`Giá trị`/`Số lượng`), Đã dùng / Trần, Thanh tiến độ (cảnh báo cam khi `>= 85%`), Trạng thái.
- **Bảng Nút Bấm (`SCR-S15-08`):**

| `ACT ID` | BA `OP ID` | Vị trí | Nhãn `vi` & Icon | Style | `#id` | Điều kiện Hiện/Bật | Hành vi → API → Phản hồi / Lỗi | Desktop / Mobile |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `ACT-S15-080` | `FL06-S01` | Header | Tạo hợp đồng khung (`plus`) | `PRIMARY/SM/SHARP` | `purchasing-bpa-btn-create` | Quyền `po:manage` | Mở `?drawer=bpa-create` → `POST /blanket-orders` & `/submit` | Desktop |
| `ACT-S15-081` | `FL06-S02` | Row / Ctx | Tạo đơn gọi hàng (`shopping-bag`) | Context Menu | `purchasing-bpa-ctx-release` | `ACTIVE`, còn hiệu lực & trần | Mở `?drawer=release-po&blanketId=<id>` → `POST /release-po`; vượt trần `409` | Desktop |
| `ACT-S15-082` | `FL06-S03` | Ctx / Footer | Đóng hợp đồng (`lock`) | `DANGER/SM/SHARP` | `purchasing-bpa-btn-close` | `ACTIVE`, quyền `po:approve` | `POST /blanket-orders/{id}/close` | Desktop |

### 4.10. `SCR-S15-09` — Đơn Đặt Hàng (`PO` — `/apps/purchasing/orders`)
- **Cột trọng tâm:** Mã `PO`, Loại (`Chuẩn`/`Gọi hàng`), NCC, Kho/Phòng ban, Tổng tiền, % Nhận đạt/Nghiệm thu, Trạng thái, Revision (`v1/v2...`). Drawer chi tiết có các thẻ: `Dòng hàng`, `Tiến độ nhận hàng/QC` (hoặc `Nghiệm thu SES`), `Lịch sử sửa đổi`, `Kiểm toán`.
- **Bảng Nút Bấm (`SCR-S15-09`):**

| `ACT ID` | BA `OP ID` | Vị trí | Nhãn `vi` & Icon | Style | `#id` | Điều kiện Hiện/Bật | Hành vi → API → Phản hồi / Lỗi | Desktop / Mobile |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `ACT-S15-090` | `FL07-S01` | Header | Tạo đơn mua (`plus`) | `PRIMARY/SM/SHARP` | `purchasing-po-btn-create` | Quyền `po:manage` | Mở `?drawer=po-create` (tách nhóm `STOCKABLE` vs `SERVICE`) → `POST /orders` | Desktop |
| `ACT-S15-091` | `FL07-S02` | Drawer Footer | Gửi duyệt / Phê duyệt đơn (`check`) | `PRIMARY/SM/SHARP` | `purchasing-po-btn-approve` | Quyền `po:approve`, `actor != creator/requester` | `POST /orders/{id}/decide` → khóa ngân sách + đồng bộ `Incoming` sang `inventory` | Desktop (Mobile `ACT-S15-161`) |
| `ACT-S15-092` | `FL07-S03` | Header / Ctx | Điều chỉnh đơn hàng (`edit`) | `SECONDARY/SM/SHARP` | `purchasing-po-btn-change-order` | `CONFIRMED`/`PARTIALLY_RECEIVED` | Mở `?drawer=po-change` → `POST /change-order`; giảm dưới nhận/bill -> `400` | Desktop |
| `ACT-S15-093` | `FL07-S04` | Ctx / Footer | Đóng phần dư (`scissors`) | `SECONDARY/SM/SHARP` | `purchasing-po-btn-close-short` | `PARTIALLY_RECEIVED`, quyền `po:approve` | `POST /orders/{id}/close-short` → hoàn `Committed` ngân sách | Desktop |
| `ACT-S15-094` | `FL07-S05` | Header / Ctx | In / Gửi NCC (`printer`) | `SECONDARY/SM/SHARP` | `purchasing-po-btn-doc-output` | Quyền `doc:output` | Mở `?drawer=doc-output&entity=PO&id=<id>` (Watermark nếu nháp) | Desktop (Mobile `ACT-S15-164`) |
| `ACT-S15-095` | `FL08-S01` | Drawer Tab | Thẻ Tiến độ nhận hàng (`truck`) | Tab | `purchasing-po-tab-receipts` | Dòng `STOCKABLE` | Hiển thị đợt `GR` & SL `QC Pass/Fail` đồng bộ từ `inventory` | Desktop |
| `ACT-S15-096` | `FL07-S06` | Drawer Tab Lịch giao | Lưu lịch giao nhiều đợt (`calendar`) | `PRIMARY/SM/SHARP` | `purchasing-po-btn-save-schedule` | Quyền `po:manage` | `PUT /orders/{id}/delivery-schedules` (tổng SL đợt = `ordered_qty`, lưu `% tạm ứng`) | Desktop |

### 4.11. `SCR-S15-10` — Nghiệm Thu Dịch Vụ (`SES` — `/apps/purchasing/ses`)
- **Bảng Nút Bấm (`SCR-S15-10`):**

| `ACT ID` | BA `OP ID` | Vị trí | Nhãn `vi` & Icon | Style | `#id` | Điều kiện Hiện/Bật | Hành vi → API → Phản hồi / Lỗi | Desktop / Mobile |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `ACT-S15-100` | `FL08-S02` | Header | Lập biên bản nghiệm thu (`plus`) | `PRIMARY/SM/SHARP` | `purchasing-ses-btn-create` | Quyền `ses:create`, **`actor != po.buyer`** | Mở `?drawer=ses-create` (nạp `form` `GRID`, ảnh, chữ ký) → `POST /ses` + `/submit` | Desktop (Mobile `ACT-S15-162`) |
| `ACT-S15-101` | `FL08-S03` | Drawer Footer | Duyệt nghiệm thu / Từ chối (`check`/`x`) | `PRIMARY` / `DANGER` | `purchasing-ses-btn-approve` | `PENDING_APPROVAL`, quyền `ses:approve`, `actor != creator & != buyer` | `POST /ses/{id}/decide` → cộng `accepted_qty` trên `PO` | Desktop |

### 4.12. `SCR-S15-11` — Phân Bổ Chi Phí Mua Hàng (`Landed Cost` — `/apps/purchasing/landed-costs`)
- **Bảng Nút Bấm (`SCR-S15-11`):**

| `ACT ID` | BA `OP ID` | Vị trí | Nhãn `vi` & Icon | Style | `#id` | Điều kiện Hiện/Bật | Hành vi → API → Phản hồi / Lỗi | Desktop / Mobile |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `ACT-S15-110` | `FL08-S04` | Drawer Footer | Xem trước phân bổ (`calculator`) | `SECONDARY/SM/SHARP` | `purchasing-lcv-btn-preview` | Đã chọn `GR` + chi phí + phương thức | `POST /landed-costs/preview` → hiện bảng tách tồn kho vs đã xuất | Desktop |
| `ACT-S15-111` | `FL08-S05` | Drawer Footer | Xác nhận phân bổ (`check`) | `PRIMARY/SM/SHARP` | `purchasing-lcv-btn-post` | `DRAFT`, `inventory` ACTIVE | `POST /landed-costs/{id}/post` → điều chỉnh giá vốn kho | Desktop |

### 4.13. `SCR-S15-12` — Hóa Đơn NCC & Đối Chiếu 3 Chiều (`3-Column Split-View`)
- **Wireframe (`/apps/purchasing/bills/:id/match`):**
```text
+---------------------------------------------------------------------------------+
| [H1] Đối chiếu 3 chiều HĐ-XXXX (i)  [BLOCKED] [Đề nghị ngoại lệ] [Ghi sổ nợ]   |
+---------------------------------------------------------------------------------+
| Cột 1: ĐƠN ĐẶT HÀNG (PO)  | Cột 2: THỰC NHẬN (GR/SES) | Cột 3: HÓA ĐƠN NCC     |
| SP A: 100 x 10.000        | 95 đạt (5 lỗi QC)         | 100 x 10.000  [LỆCH 5] |
| SP B:  50 x 20.000        | 50 đạt                    |  50 x 20.200  [+1% OK] |
+---------------------------------------------------------------------------------+
```
- **Bảng Nút Bấm (`SCR-S15-12`):**

| `ACT ID` | BA `OP ID` | Vị trí | Nhãn `vi` & Icon | Style | `#id` | Điều kiện Hiện/Bật | Hành vi → API → Phản hồi / Lỗi | Desktop / Mobile |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `ACT-S15-120` | `FL09-S01` | Header (Bills) | Nhập hóa đơn NCC (`plus`) | `PRIMARY/SM/SHARP` | `purchasing-bill-btn-create` | Quyền `bill:manage` | Mở `?drawer=bill-create` → `POST /bills`; trùng `(NCC, ký hiệu, số)` -> `409` | Desktop |
| `ACT-S15-121` | `FL09-S02` | Row / Ctx | Mở đối chiếu 3 chiều (`columns`) | Context Menu | `purchasing-bill-ctx-match` | Quyền `bill:read` | Điều hướng `/apps/purchasing/bills/:id/match` | Desktop |
| `ACT-S15-122` | `FL09-S03` | Footer (Match) | Ghi sổ công nợ (`check`) | `PRIMARY/SM/SHARP` | `purchasing-match-btn-post` | Chỉ bật khi `MATCHED` / `OVERRIDE_APPROVED` | `POST /bills/{id}/post` → ghi `AP Ledger`, chuyển `Committed -> Actual` | Desktop |
| `ACT-S15-123` | `FL09-S04` | Footer (Match) | Duyệt ngoại lệ sai số (`shield-check`) | `WARNING/SM/SHARP` | `purchasing-match-btn-override` | `BLOCKED_MISMATCH`, quyền `bill:override`, `SoD` | `POST /bills/{id}/variance-override/decide` | Desktop |
| `ACT-S15-124` | `FL09-S05` | Header / Footer (Match) | Chạy đối chiếu lại (`refresh-cw`) | `SECONDARY/SM/SHARP` | `purchasing-match-btn-rerun` | `BLOCKED_MISMATCH`, chưa ghi sổ `AP` | `POST /bills/{id}/rerun-match` (tính lại theo ma trận 5 kết quả §1.5) | Desktop |

### 4.14. `SCR-S15-13` — Thanh Toán, `AP Ledger`, `AP Aging` & Báo Cáo Chi Tiêu
- **Bảng Nút Bấm (`SCR-S15-13`):**

| `ACT ID` | BA `OP ID` | Vị trí | Nhãn `vi` & Icon | Style | `#id` | Điều kiện Hiện/Bật | Hành vi → API → Phản hồi / Lỗi | Desktop / Mobile |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `ACT-S15-130` | `FL10-S01` | Header (AP) | Lập phiếu chi / Tạm ứng (`plus`) | `PRIMARY/SM/SHARP` | `purchasing-ap-btn-create-payment` | Quyền `payment:manage`, **NCC không khóa chi** | Mở `?drawer=pay-create` → `POST /payments`; đang chờ duyệt đổi STK -> `409` | Desktop |
| `ACT-S15-131` | `FL10-S02` | Row / Ctx | Cấn trừ công nợ (`git-merge`) | Context Menu | `purchasing-ap-btn-offset` | Còn dư tạm ứng hoặc `Debit Note` | Mở `?drawer=offset` → `POST /payments/{id}/offset` | Desktop |
| `ACT-S15-132` | `FL10-S03` | Tab strip (AP) | Thanh toán \| Sổ công nợ \| Tuổi nợ (`calendar`) | Tab | `purchasing-ap-tab-aging` | Quyền `ap:read` | Sync `?tab=payments\|ledger\|aging&asOf=` | Desktop |
| `ACT-S15-133` | `FL10-S04` | Tab strip (Reports) | Chi tiêu \| Biến động giá \| Đơn trễ (`bar-chart`) | Tab | `purchasing-report-tab-spend` | Quyền `report:read` | Sync `?tab=spend\|price\|overdue` | Desktop |
| `ACT-S15-134` | `FL10-S05` | Context Menu phiếu chi | Đề nghị đảo phiếu chi (`rotate-ccw`) | Context Menu | `purchasing-ap-ctx-reverse-payment` | Phiếu `POSTED` chưa đảo; duyệt cần `CFO` khác maker | Mở `?drawer=pay-reverse` → `POST /payments/{id}/reverse` | Desktop |

### 4.15. `SCR-S15-14` — Trả Hàng NCC (`Purchase Returns`) & `Debit Notes`
- **Bảng Nút Bấm (`SCR-S15-14`):**

| `ACT ID` | BA `OP ID` | Vị trí | Nhãn `vi` & Icon | Style | `#id` | Điều kiện Hiện/Bật | Hành vi → API → Phản hồi / Lỗi | Desktop / Mobile |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `ACT-S15-140` | `FL11-S01` | Header | Tạo phiếu trả hàng (`plus`) | `PRIMARY/SM/SHARP` | `purchasing-return-btn-create` | Quyền `return:manage` | Mở `?drawer=return-create` → `POST /returns` + `/submit`; vượt SL `400` | Desktop |
| `ACT-S15-141` | `FL11-S02` | Cột mã giảm trừ | Mở chứng từ giảm trừ (`external-link`) | Link | `purchasing-return-link-debitnote` | Chỉ hiện sau khi `RETURNED` | Chuyển `/apps/purchasing/returns?tab=debit-notes&id=<dnId>` | Desktop |
| `ACT-S15-142` | `FL11-S03` | Ctx / Footer | In / Gửi NCC (`mail`) | `SECONDARY/SM/SHARP` | `purchasing-dn-btn-doc-output` | `POSTED/APPLIED`, quyền `doc:output` | Mở `?drawer=doc-output&entity=DEBIT_NOTE&id=<id>` | Desktop |
| `ACT-S15-143` | `FL11-S04` | Ctx / Footer `Debit Note` | Ghi nhận hoàn tiền (`dollar-sign`) | `PRIMARY/SM/SHARP` | `purchasing-dn-btn-refund` | Còn số dư phải thu NCC (`POSTED/PARTIALLY_APPLIED`) | Mở `?drawer=refund` → `POST /debit-notes/{id}/refund-receipt` | Desktop |

### 4.16. `SCR-S15-15` — Kiểm Toán 4 Tầng, Biểu Mẫu Động, Xuất Tài Liệu & Cài Đặt
- **Bảng Nút Bấm (`SCR-S15-15`):**

| `ACT ID` | BA `OP ID` | Vị trí | Nhãn `vi` & Icon | Style | `#id` | Điều kiện Hiện/Bật | Hành vi → API → Phản hồi / Lỗi | Desktop / Mobile |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `ACT-S15-150` | `FL12-S01` | Header/Ctx mọi chứng từ | Lịch sử & Kiểm toán (`history`) | `GHOST/SM/SHARP` | `purchasing-audit-btn-open` | Quyền `audit:read` | Mở Stacked Drawer `?drawer=audit&auditTab=approval\|diff\|lineage\|ledger` | Desktop |
| `ACT-S15-151` | `FL12-S02` | Settings Footer | Lưu cấu hình (`save`) | `PRIMARY/SM/SHARP` | `purchasing-settings-btn-save-policy` | Quyền `settings:manage` | `PUT /settings/policy`; tổng trọng số `!= 100%` báo lỗi inline | Desktop |
| `ACT-S15-152` | `FL13-S01` | Settings > Biểu mẫu | Mở thiết kế biểu mẫu (`layout`) | `SECONDARY/SM/SHARP` | `purchasing-settings-btn-open-form` | Quyền `settings:manage`, `form` ACTIVE | Điều hướng tới `/apps/form` theo entity mua hàng | Desktop |
| `ACT-S15-153` | `FL13-S02` | Mọi Drawer chứng từ | Vùng trường mở rộng (`form_version`) | Host động | `purchasing-form-dynamic-host` | Tự động theo chứng từ | Nạp đúng phiên bản biểu mẫu lúc lưu (không lệch khi sửa mẫu) | Desktop & Mobile |
| `ACT-S15-154` | `FL13-S03` | Stacked Drawer `doc-output` | Tải tệp / In / Gửi email (`download`/`mail`) | `PRIMARY/SM/SHARP` | `purchasing-docout-btn-export` | Quyền `doc:output`, `document-template` ACTIVE | `POST /documents/{type}/{id}/render` hoặc `/email` (Watermark nếu nháp) | Desktop & Mobile |
| `ACT-S15-155` | `FL15-S01` | Settings > Khởi tạo DN nhỏ | Bảng kiểm tra sẵn sàng (`check-circle`) | Bảng chỉ đọc | `purchasing-starter-auto-status` | Quyền `settings:manage` | `GET /settings/readiness` hiển thị số đã có/tổng chuẩn (7 form, 6 mẫu in, 7 danh mục, 9 quy trình, chính sách SME) | Desktop |
| `ACT-S15-156` | `FL15-S02` | Settings > Khởi tạo DN nhỏ | Đồng bộ cấu hình mặc định còn thiếu (`refresh-cw`) | `PRIMARY/SM/SHARP` | `purchasing-settings-btn-sync-defaults` | Quyền `settings:manage` | `POST /settings/bootstrap-defaults` (chỉ thêm phần thiếu, không ghi đè bản đã sửa) | Desktop |
| `ACT-S15-157` | `FL15-S03` | Settings > Dữ liệu mẫu | Nạp dữ liệu mẫu dùng thử (`database`) | `SECONDARY/SM/SHARP` | `purchasing-settings-btn-seed-demo` | Quyền `settings:manage`, môi trường cho phép | Mở `?drawer=demo-seed` → `POST /settings/demo-data/seed` (gắn `is_demo_data = true`, Công ty Minh An) | Desktop |
| `ACT-S15-158` | `FL15-S04` | Settings > Dữ liệu mẫu | Xóa sạch dữ liệu mẫu (`trash-2`) | `DANGER/SM/SHARP` | `purchasing-settings-btn-reset-demo` | Quyền `settings:manage`, có dữ liệu `DEMO` | Mở `?drawer=demo-reset` yêu cầu gõ `XOA DEMO` → `POST /settings/demo-data/reset` (chỉ xóa `is_demo_data = true`) | Desktop |

### 4.17. `SCR-S15-16` — Ứng Dụng Mobile Ionic (`390×844`, Touch `>= 40×40px`, `overflow = 0`)
- **Bố cục:** 4 bottom tab cố định (`Đề nghị mua`, `Chờ duyệt`, `Nghiệm thu`, `Nhà cung cấp`). Mọi nút/input `height >= 40px`, bộ lọc mặc định thu gọn (`?filters=1`), menu phụ dùng Bottom Action Sheet thay chuột phải.
- **Bảng Nút Bấm (`SCR-S15-16`):**

| `ACT ID` | BA `OP ID` | Vị trí | Nhãn `vi` & Icon | Style | `#id` | Điều kiện Hiện/Bật | Hành vi → API → Phản hồi / Lỗi | Kích thước chạm |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `ACT-S15-160` | `FL14-S01` | Tab Đề nghị mua | `+` Tạo đề nghị mua (`plus`) | `PRIMARY/MD/SHARP` | `purchasing-m-pr-btn-create` | Quyền `pr:create` | Form gọn + trường động → `POST /requisitions` | `>= 44×44px` |
| `ACT-S15-161` | `FL14-S02` | Thẻ Chờ duyệt | Phê duyệt / Từ chối (`check`/`x`) | `PRIMARY` / `DANGER` | `purchasing-m-apr-btn-approve` | Quyền duyệt + `SoD` | Xem ngân sách còn lại & giải trình → `POST /{doc}/{id}/decide` | `>= 44px` cao |
| `ACT-S15-162` | `FL14-S03` | Tab Nghiệm thu | Chụp ảnh & Gửi nghiệm thu (`camera`/`send`) | `PRIMARY/MD/SHARP` | `purchasing-m-ses-btn-submit` | `actor != po.buyer` | Camera + khung chữ ký tay → `POST /ses` + `/submit` | `>= 44px` cao |
| `ACT-S15-163` | `FL14-S04` | Thẻ Nhà cung cấp | Gọi / Email nhanh (`phone`/`mail`) | `SECONDARY/MD/SHARP` | `purchasing-m-sup-btn-call` | Quyền `supplier:read` | `tel:` / `mailto:` từ liên hệ chính | `>= 44×44px` |
| `ACT-S15-164` | `FL14-S05` | Action Sheet `...` | Xem / Chia sẻ PDF (`share`) | Action Sheet item | `purchasing-m-sheet-btn-pdf` | Quyền `doc:output` | Mở xem trước PDF / chia sẻ thiết bị | `>= 44px` cao |

---

## 5. Quy Ước i18n Copy Nghiệp Vụ, Static Cache & Viewport Matrix

- **Từ điển `vi.json` / `en.json`:** mọi enum bắt buộc map qua `enum.pur_*` (cấm hiển thị raw `BLACKLISTED`, `BLOCKED_MISMATCH`, `STOCKABLE`, `true/false`, UUID hay tên bảng/cột). Tooltip ngắn <= 140 ký tự, thuần nghiệp vụ (0 từ kỹ thuật).
- **Static Cache Policy:** `/index.html` & SPA fallback `no-cache`; asset root có hash `immutable`; `/modules/purchasing/**` `no-cache`, `styles.css?v=<build-token>` khớp meta `openerp-build-token`; kiểm chứng `served == local`.
- **Ma trận Viewport kiểm chứng:** `1440×1000`, `1366×768`, `840×700`, `390×844`, `911×433`.

---

## 6. Checklist Cổng Review Điểm 2 (SA Screen & Button Gate)

- [x] Bảng ánh xạ Phần 2 phủ **100% (71/71)** mã thao tác `FL01-S01`..`FL15-S04` từ `ANL-S15-001` (`v1.1`).
- [x] Mọi màn hình `SCR-S15-00`..`SCR-S15-16` có bố cục rõ, trường/cột/filter và **bảng nút bấm/context menu/hành động chi tiết** (`ACT-S15-*`, `#purchasing-*`, quyền/SoD, API, lỗi, Desktop/Mobile).
- [x] Chỉ dùng component thật từ `@shared/components/index.ts`; 0 Modal popup; 0 emoji Unicode; 0 từ kỹ thuật trong copy mẫu.
- [x] Đáp ứng đầy đủ quy chuẩn Sprint 13/14 (1 `<h1>`, alignment, Context Continuity, URL state, static cache, viewport matrix).

---

## 7. Lịch Sử Phiên Bản

| Phiên bản | Ngày | Thay đổi | Người thực hiện / Trạng thái |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-28 | Thiết kế chi tiết 17 màn hình và toàn bộ nút bấm ánh xạ 1-1 đủ 61/61 thao tác BA theo `SA_UI_DESIGN_TEMPLATE.md` (**Điểm Review 2**) | `sdlc-architect` (PM tuần tự) / Draft — Pending Owner Review (Self-reviewed) |
| 0.2 | 2026-12-28 | Mở rộng ánh xạ **71/71 `FLxx-Syy`**: bổ sung nút KYC (`FL01-S08`), `BAFO` vòng 2 (`FL05-S07`), Lịch giao nhiều đợt (`FL07-S06`), `Re-run Match` (`FL09-S05`), Đảo phiếu chi (`FL10-S05`), Hoàn tiền `Debit Note` (`FL11-S04`) và **thẻ Khởi tạo DN nhỏ & Dữ liệu mẫu (`FL15-S01..S04`: Readiness Checklist, Đồng bộ mặc định, Nạp/Xóa sạch `DEMO`)** | `sdlc-architect` (PM tuần tự) / Draft — Pending Owner Review (Self-reviewed) |
