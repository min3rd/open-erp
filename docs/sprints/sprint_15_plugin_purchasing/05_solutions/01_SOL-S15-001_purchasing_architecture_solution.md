# [SOL-S15-001] Giải Pháp Kiến Trúc Tổng Thể — Module Mua Hàng & Cung Ứng (`purchasing`, Module #12 In-Process)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `SOL-S15-001` / Giải pháp tổng thể / Sprint 15 (`sprint_15_plugin_purchasing`) |
| Trạng thái / phiên bản / cập nhật | Draft / Self-reviewed — Pending Owner Review / `0.2` / `2026-12-28` |
| Owner / reviewer | `sdlc-architect` (PM thực hiện tuần tự theo vai trò) / Self-reviewed; Pending Owner & Independent Review |
| Đầu vào | [CONF-S15-001](../04_confirmation/01_CONF-S15-001_sprint_15_scope_and_ac.md) (v1.0 — APPROVED 2026-11-15), [ANL-S15-001](../02_analysis/01_ANL-S15-001_purchasing_supply_workflows.md) (v1.0 — Điểm Review 1), [ADR-S22-001](../../sprint_22_modular_monolith/05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md) (v1.0), [ADR-S14-001](../../sprint_14_plugin_crm/05_solutions/02_ADR-S14-001_crm_module_11_modular_monolith.md) (v1.1) |
| Đọc trước / đọc tiếp | Đọc trước: [ANL-S15-001](../02_analysis/01_ANL-S15-001_purchasing_supply_workflows.md) / Đọc tiếp: [DES-ARCH-S15-001](../06_designs/architecture/01_DES-ARCH-S15-001_purchasing_module_architecture.md), [DES-DB-S15-001](../06_designs/db/01_DES-DB-S15-001_purchasing_database_design.md), [DES-API-S15-001](../06_designs/api/01_DES-API-S15-001_purchasing_api_design.md), [DES-UI-S15-001](../06_designs/ui/01_DES-UI-S15-001_purchasing_ui_ux.md) (Điểm Review 2) |

---

## 1. Mục Đích, Phạm Vi & Delta Kiến Trúc So Với `CONF-S15-001` 1.0

Tài liệu xác lập phương án kiến trúc cho **module `purchasing`** trong mô hình **Modular Monolith SME (`ADR-S22-001` 1.0)** — nối tiếp `crm` (Module #11, Sprint 14) trở thành **module nghiệp vụ thứ 12 chạy in-process** trong cùng backend Quarkus fast-jar và cùng web dist same-origin.

| Khía cạnh | Quy định lịch sử (`CONF-S15-001` 1.0, 2026-11-15) | Kiến trúc hiện hành áp dụng (`ADR-S22-001` 1.0, 2026-12-17) | Trạng thái |
| :--- | :--- | :--- | :--- |
| Đóng gói backend | Plugin container độc lập | Module in-process `plugins/purchasing` (`ModuleKey.PURCHASING`), package `com.vn9melody.openerp.plugins.purchasing.*` | Delta kiến trúc — chờ Owner xác nhận cùng Review 2 điểm |
| Cơ sở dữ liệu | Schema riêng `tenant_<id8>_purchasing` | Một schema `public`, tiền tố bảng `pur_*`, `tenant_id UUID NOT NULL` + RLS `ENABLE/FORCE` fail-closed dưới role `openerp_app`, `@PersistenceUnit("pu-purchasing")` | Delta kiến trúc |
| Giao tiếp liên module | `PluginDataServiceGrpc` + Kafka | Interface CDI công bố trong package `api/` (DTO `record`, cấm lộ `@Entity`) + outbox in-process `module_outbox_events` (idempotent theo `event_id`). ZERO REST/gRPC/Kafka nội bộ | Delta kiến trúc |
| Frontend & API | `/plugins-runtime/purchasing/main.js`, `/api/v1/plugins/runtime/purchasing` | Same-origin `/modules/purchasing/main.js`, manifest `GET /api/v1/modules/ui-manifest`, API trực tiếp `/api/v1/purchasing/**` | Delta kiến trúc |
| Phạm vi nghiệp vụ & `AC-01..AC-23` | 3 hình thái DN, `PR/RFQ/PO/Blanket/SES/Landed Cost/3-Way Match/AP/Return/Audit/Form/DocTpl` | **Giữ nguyên 100%** phạm vi nghiệp vụ và 23 AC | Không đổi |

---

## 2. Đánh Giá Hiện Trạng Hợp Đồng Liên Module (Đã Có vs `PROPOSED`)

Kiểm chứng trực tiếp tại codebase `develop` (`71fb4c78`):

| Module đích | Interface CDI / Outbox **đã có thật trong repo** | Phần **`PROPOSED` additive** cần bổ sung khi triển khai Sprint 15 | Hành vi khi module tắt |
| :--- | :--- | :--- | :--- |
| Core (`IAM / Org / Registry`) | `TenantContext`, `IamDirectoryApi`, `ScopeProjectionService`, `ModuleRegistry`, `ModuleEventPublisher` | Thêm `ModuleKey.PURCHASING` (Module #12), permission `purchasing:*`, seed vai trò mua hàng | Nền tảng luôn bật |
| `inventory` | `InventoryAvailabilityApi` (`checkAvailability`), `InventoryReservationApi`, `InventoryVoucherApi` (`createReturnIn`), outbox `inventory.voucher.posted` | **PROPOSED** (`Purchasing -> Inventory`): `listBelowMinSkus(query)` (phân trang `PageResult`), `syncPurchaseIncoming(cmd)`, `cancelPurchaseIncoming(cmd)`, `createSupplierReturn(cmd)`, `applyLandedCost(cmd)`; mở rộng payload `inventory.voucher.posted` cho `PURCHASE_IN` (kèm `acceptedQty`, `qcFailedQty`) & `SUPPLIER_RETURN` | `403 MODULE_DISABLED_FOR_TENANT` — dòng `STOCKABLE` bị chặn xác nhận/trả/phân bổ; dòng `SERVICE_OR_EXPENSE` vẫn hoạt động |
| `crm` | `CrmErrorCode`, `CrmResponseKey` (chưa công bố `api/` demand query) | **PROPOSED**: `CrmBackToBackDemandApi.listPendingPurchaseDemands(query)` (trả `PageResult` các dòng `Sales Order` cần mua thẳng) | Nút lấy từ đơn bán bị khóa, hiển thị thông báo rõ |
| `document-template` | `DocumentOutputApi` (`render`, `downloadUrl`), `DocumentEmailApi` (`send`), outbox `doctpl.email.sent` | Thêm seed mẫu `PUR_PR`, `PUR_RFQ`, `PUR_PO`, `PUR_BLANKET`, `PUR_SES`, `PUR_DEBIT_NOTE` + hỗ trợ gọi `Bulk Mail-Merge` tách biệt từng NCC từ `DocumentEmailApi` | Khóa nút in/gửi email mẫu, giữ tạo `RFQ/PO` thủ công |
| `form` | `FormDefinitionQueryApi` (theo Sprint 14 `TASK-807`) | Đăng ký entity types `PUR_SUPPLIER`, `PUR_PR`, `PUR_RFQ`, `PUR_PO`, `PUR_SES`, `PUR_BILL`, `PUR_RETURN` + `system_locked_fields` | Fallback khung trường lõi mặc định |
| `workflow` | 8 definition key pattern của Sprint 14 (`TASK-807`) | Bổ sung 7 definition key `PUR_*` (`PR`, `BUDGET_OVERRIDE`, `RFQ_AWARD`, `PO`, `PO_CHANGE_ORDER`, `SES`, `VENDOR_BANK_CHANGE`, `VARIANCE_OVERRIDE`, `PURCHASE_RETURN`) | Khóa gửi duyệt, báo quy trình duyệt tạm ngưng |
| `in-app-notification` | Outbox consumer hiện hữu (`TASK-807`) | Đăng ký event types `purchasing.approval.pending`, `purchasing.po.overdue`, `purchasing.blanket.threshold`, `purchasing.bill.due_soon` | Bỏ qua thông báo, không rollback nghiệp vụ |
| `org-structure`, `catalog`, `employee` | API đọc chi nhánh/phòng ban, danh mục UoM/tiền tệ/thuế, nhân viên | Tái sử dụng qua `api/` công bố, luôn phân trang `PageResult` / `pageThrough` (cấm cắt cứng `size = 100`) | Khóa tạo chứng từ thiếu master data |

---

## 3. Các Quyết Định Kỹ Thuật Trọng Tâm (Tương Đương ADR Nội Bộ)

| Mã quyết định | Chủ đề | Phương án chọn | Lý do & Trade-off |
| :--- | :--- | :--- | :--- |
| `DEC-S15-01` | Cô lập dữ liệu & Migration | Schema `public` thống nhất + tiền tố `pur_*` + RLS `ENABLE/FORCE` + Flyway `V12.16.0` (schema) & `V12.17.0` (seed) | Tuân thủ `ADR-S22-001`, dùng chung backup/restore SME, 0 schema động |
| `DEC-S15-02` | Chống vượt Ngân sách & Trần Hợp đồng khung | Khóa bi quan dòng DB (`SELECT ... FOR UPDATE`) trong JTA transaction trên `pur_department_budgets` (`BR-P04`) và `pur_blanket_orders` (`BR-P06`) | Đơn giản, chắc chắn tuyệt đối dưới `>= 5` request đồng thời trên PostgreSQL thật; tránh race condition của optimistic lock khi retry phức tạp |
| `DEC-S15-03` | `3-Way Matching` & Tiền tệ | Tính toán 100% bằng `BigDecimal` (tiền `scale=2`, đơn giá `scale=4`, số lượng `scale=6`), quy đổi mọi dòng về `Base UoM` trước khi so sánh sai số `Tolerance % / Amount` | Triệt tiêu sai số dấu phẩy động và sai lệch đơn vị `Thùng/Hộp/Lon` (`EC-08`) |
| `DEC-S15-04` | Bất kiêm nhiệm `PurSodGuard` | Chuẩn hóa so sánh theo **`userId`** (ánh xạ `employeeId -> userId` khi kiểm `Buyer != SES Acceptor`, `Creator != Approver`, `Maker != Checker`) | Rút kinh nghiệm trực tiếp từ **`BUG-821` (Sprint 14)** nơi so lẫn `userId` và `employeeId` gây lọt SoD |
| `DEC-S15-05` | Lưu vết Kiểm toán 4 tầng bất biến | Tách 4 cấu trúc: `pur_approval_logs` (T1), `pur_field_audit_diffs` (T2), `pur_document_lineage` (T3), `pur_ap_ledger` + `pur_budget_ledger` (T4) kèm trigger DB `fn_pur_prevent_mutation()` chặn `UPDATE/DELETE` | Đáp ứng `AC-21` ở cấp DB, không phụ thuộc mỗi ứng dụng |
| `DEC-S15-06` | `Hybrid Form Schema` (`plugins/form`) | Giữ cột cứng cho mọi trường lõi (`system_locked = true`), lưu trường động tại `custom_fields_data JSONB` + `form_id` + `form_version` | Mở lại chứng từ cũ luôn render đúng cấu trúc cũ (`AC-22`), vẫn lọc/index chuẩn trên cột lõi |
| `DEC-S15-07` | Phân bổ `Landed Cost` | Chia tỷ trọng bằng `BigDecimal`, dồn phần dư làm tròn vào dòng có giá trị lớn nhất/cuối cùng để tổng phân bổ = 100% chi phí; ủy quyền `inventory` tách phần còn tồn vs giá vốn hàng đã xuất (`EC-05`) | Đảm bảo không lệch xu và giữ đúng ranh giới giá vốn với Kho |
| `DEC-S15-08` | Đóng gói UI & Static Cache | Same-origin `/modules/purchasing/main.js`, `/modules/purchasing/styles.css?v=<build-token>`, `no-cache` cho `/modules/**` và `index.html`, `immutable` cho asset root có hash | Ngăn lỗi stale cache của Sprint 13 (`BUG-789`), đảm bảo `served == local` |
| `DEC-S15-09` | **Kiến trúc Seed 2 Lớp (SME Starter Pack)** | Tách rạch ròi **Lớp A (`Production Default Seed`)** — idempotent, tự chạy khi bật module (7 biểu mẫu `form`, 6 mẫu in `document-template`, 7 nhóm `catalog`, 9 quy trình `workflow`, `pur_tenant_policies` SME, **0 giao dịch giả**) theo đúng pattern `WorkflowCrmDefinitionSeeder` của Sprint 14; và **Lớp B (`SME Demo/QA Test Dataset`)** — `PurchasingDemoDataSeeder` (Công ty Minh An), **không chạy trong Flyway production**, chỉ nạp opt-in, gắn `is_demo_data = true` / mã `DEMO-`, reset chỉ xóa bản ghi `DEMO` (`BR-P20`) | Doanh nghiệp nhỏ dùng ngay không phải cấu hình tay; môi trường thật không bao giờ bị lẫn dữ liệu giả |
| `DEC-S15-10` | Phân bổ ngân sách đa phòng ban khi gộp `PR` | Lưu bảng ánh xạ `pur_po_pr_allocations` nối từng dòng `PO` về các dòng `PR` phòng ban nguồn kèm tỷ trọng tiền/SL | Đảm bảo `Committed` và `Actual` trừ đúng từng phòng ban (`BR-P22`, `EC-11`) |

### 3.2. Danh Mục 6 Seeder / Bootstrap Chuẩn Hóa (`Lớp A` vs `Lớp B`)

| Seeder Component | Lớp | Trigger | Dữ liệu khởi tạo (đối chiếu `ANL-S15-001` v1.1 Phụ lục A–D) | Idempotent |
| :--- | :---: | :--- | :--- | :---: |
| `CatalogPurchasingSeeder` | Lớp A | Bật module / `bootstrap-defaults` | 7 nhóm danh mục (`PUR_SUPPLIER_GROUP`, `PUR_EXPENSE_CATEGORY`, `PUR_PAYMENT_TERM`, `PUR_RETURN_REASON`, `PUR_AWARD_JUSTIFICATION`, `PUR_KYC_DOC_TYPE`, `PUR_TAX_UOM_DEFAULTS`) | `ON CONFLICT DO NOTHING` |
| `PurchasingPolicySeeder` | Lớp A | Bật module / `bootstrap-defaults` | `pur_tenant_policies` mặc định SME (`rfq=20tr`, `tolerance=2%/500k`, `WARN_ESCALATE`, `40/40/20`) | `ON CONFLICT DO NOTHING` |
| `FormPurchasingDefinitionSeeder` | Lớp A | Bật module / `bootstrap-defaults` | 7 biểu mẫu `form` (`PUR_SUPPLIER_KYC`, `PUR_PR_FORM`, `PUR_RFQ_FORM`, `PUR_PO_FORM`, `PUR_SES_FORM`, `PUR_VENDOR_BILL_FORM`, `PUR_RETURN_FORM`) | Không ghi đè bản đã sửa |
| `DocumentTemplatePurchasingSeeder` | Lớp A | Bật module / `bootstrap-defaults` | 6 mẫu in/email `document-template` (`PUR_TPL_PR`, `PUR_TPL_RFQ`, `PUR_TPL_PO`, `PUR_TPL_BLANKET`, `PUR_TPL_SES`, `PUR_TPL_DEBIT_NOTE`) | Không ghi đè bản đã sửa |
| `WorkflowPurchasingDefinitionSeeder` | Lớp A | Bật module / `bootstrap-defaults` | 9 quy trình `purchasing.*` (`PUBLISHED v1`, theo đúng pattern `WorkflowCrmDefinitionSeeder`) | Không ghi đè bản đã sửa |
| `PurchasingDemoDataSeeder` | **Lớp B** | **Chỉ khi Admin/QA bấm nút `Nạp dữ liệu mẫu`** | Công ty Minh An (5 NCC, 3 ngân sách, chuỗi `DEMO-*` phủ `FL01`–`FL14`); mọi bản ghi gắn `is_demo_data = true` | Bỏ qua nếu đã nạp; Reset chỉ xóa `is_demo_data = true` |

---

## 4. Rủi Ro Chính & Biện Pháp Giảm Thiểu

| Rủi ro | Mức độ | Biện pháp giảm thiểu |
| :--- | :--- | :--- |
| Hợp đồng `inventory`/`crm` bổ sung (`PROPOSED`) chưa tồn tại trên `develop` | High | Tách task nền tảng hợp đồng (theo đúng mô hình `TASK-806`/`TASK-807` của Sprint 14) chạy trước backend `purchasing`, kèm integration test trên PostgreSQL/Redis thật |
| Xung đột route prefix do Core `legacyModuleRedirectGuard` (`DEV-S14-ROUTE-01`) | Medium | Thiết kế route tương đối `/apps/purchasing/*` canonical và ghi rõ alias matrix tại `DES-UI-S15-001` §3.2 để không kẹt Back/Forward |
| Nhầm lẫn giữa `userId` và `employeeId` khi kiểm `SoD` | High | Bắt buộc dùng `PurSodGuard` chuẩn hóa `userId` và viết test tích hợp có `userId != employeeId` |
| Sai lệch đơn vị `Multi-UoM` giữa `PO`, `GR` và `Vendor Bill` | Medium | Bắt buộc lưu cả `uom_code`, `conversion_factor`, `base_qty` tại thời điểm lập chứng từ |
| Dữ liệu `JSONB` form động làm chậm truy vấn bảng | Low | Chỉ hiển thị/lọc cột động được bật index GIN hoặc ưu tiên lọc theo cột lõi |

---

## 5. Lộ Trình Phân Rã Triển Khai Dự Kiến (Chỉ Khởi Tạo `07_items/` Sau Khi Owner Duyệt Điểm 1 & 2)

1. **Gói 1 — Nền tảng Module #12 & DB**: `ModuleKey.PURCHASING`, `ModuleRegistry`, permission `purchasing:*`, seed vai trò, Flyway `V12.16.0` + `V12.17.0`.
2. **Gói 2 — Hợp đồng In-Process bổ sung**: mở rộng `inventory` (`listBelowMinSkus`, `Incoming`, `SUPPLIER_RETURN`, `Landed Cost`), `crm` (`Back-to-Back`), `workflow` (`PUR_*`), `form`, `document-template` seed mẫu & `in-app-notification`.
3. **Gói 3 — Backend Purchasing Core**: `Supplier 360`, `Maker-Checker`, `AVL`/Pricelist/`Scorecard`, `Department Budgets`, `PR`/Consolidation, `RFQ`/Bid Matrix/Award, `Blanket`/`Release PO`, `PO`/`Change Order`/`Close Short`.
4. **Gói 4 — Backend Thực Thi & Kế Toán**: `GR Sync`, `SES`, `Landed Cost`, `Vendor Bill`/`3-Way Match`/`Variance Override`, `Payment`/`AP Ledger`/`AP Aging`/`Spend Analytics`, `Purchase Return`/`Debit Note`, `Audit & Lineage`, `Tenant Policies`.
5. **Gói 5 — Frontend Web + Mobile Ionic**: 17 màn hình `SCR-S15-00..16` theo `DES-UI-S15-001`, `@shared/*`, i18n `vi`/`en`, static cache build.
6. **Gói 6 — QA Dual-Mode & Guides**: Backend JUnit 5 + RestAssured trên PostgreSQL/Redis thật, Dual-Mode browser `TR-S15-001` canonical, User/Deployment/Developer Guide.

---

## 6. Lịch Sử Phiên Bản

| Phiên bản | Ngày | Thay đổi | Người thực hiện / Trạng thái |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-28 | Khởi tạo giải pháp kiến trúc tổng thể Module #12 in-process theo `ADR-S22-001` 1.0 | `sdlc-architect` (PM tuần tự) / Draft — Self-reviewed |
| 0.2 | 2026-12-28 | Bổ sung `DEC-S15-09/10` và §3.2 kiến trúc Seed 2 Lớp (6 seeders Lớp A/B cho SME Starter & Test Pack) đồng bộ `ANL-S15-001` v1.1 | `sdlc-architect` (PM tuần tự) / Draft — Self-reviewed |
