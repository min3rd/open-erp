# [ANL-S13-005] Phân Tích Luồng Làm Việc — Nhân Sự Vận Hành Kho (V4) — Rework 4 Sprint 13

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / phạm vi | ANL-S13-005 / Phân tích nghiệp vụ — luồng làm việc theo nhóm vai / Sprint 13 — `sprint_13_plugin_inventory`, Rework 4 (2026-12-18), nhóm vai **V4 — Nhân sự vận hành kho** (Warehouse Operations Staff) |
| Trạng thái / phiên bản / cập nhật | **Draft 0.1 — Ba nguồn, chờ PM gate**; nghiệm thu khách hàng/reviewer độc lập **Pending** / 0.1 / 2026-12-18 |
| Owner / reviewer | `sdlc-ba` / `sdlc-pm` (gate `TASK-765`); khách hàng/reviewer độc lập **Pending** (không tự ký thay) |
| Người yêu cầu / nguồn quyết định | Chủ dự án trực tiếp 2026-12-18 (**Owner-directed**; nguyên văn tại [READ-S13-001](../00_READING_GUIDE.md) §10.1 và [HANDOFF-S13-REWORK4](../07_items/00_HANDOFF-S13-REWORK4.md) §1); **không** phải chữ ký nghiệm thu khách hàng |
| Đầu vào | [READ-S13-001](../00_READING_GUIDE.md) 1.6 · [HANDOFF-S13-REWORK4](../07_items/00_HANDOFF-S13-REWORK4.md) 0.1 · [RAW-S13-002](../01_raw_notes/02_RAW-S13-002_inventory_rework4_requirements_and_gap.md) 0.1 · [BENCH-S13-002](../03_benchmarks/02_BENCH-S13-002_inventory_rework4_software_benchmarks.md) 0.1 · [ANL-S13-001](./01_ANL-S13-001_inventory_workflows.md) 0.6 · [CONF-S13-001](../04_confirmation/01_CONF-S13-001_sprint_13_scope_and_ac.md) 1.0 · [CONF-S13-002](../04_confirmation/02_CONF-S13-002_inventory_scope_delta_2026-12-16.md) 2.0 · [DES-UI-S13-001](../06_designs/ui/01_DES-UI-S13-001_inventory_ui.md) 0.7 · [DES-API-S13-001](../06_designs/api/01_DES-API-S13-001_inventory_api.md) 0.4 · [TR-S13-001](../08_testing/01_TR-S13-001_inventory_acceptance.md) 4.7 · [UG-S13-INV-001](../../../06_user_guides/sprint_13_inventory_user_guide.md) 1.2 · [DEV-GUIDE-INV-001](../../../08_developer_guides/inventory_developer_guide.md) 0.2 · [ADR-S22-001](../../sprint_22_modular_monolith/05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md) 1.0 · [SYSTEM_BLUEPRINT](../../../system/architecture/SYSTEM_BLUEPRINT.md) 2.0 · [AGENTS.md](../../../../AGENTS.md) · [agent_ba.md](../../../../.agents/rules/agent_ba.md) · [core_sdlc.md](../../../../.agents/rules/core_sdlc.md) · [documentation_standards.md](../../../../.agents/rules/documentation_standards.md) · [ui_ux_standards.md](../../../../.agents/rules/ui_ux_standards.md) · [api_standards.md](../../../../.agents/rules/api_standards.md) · code (chỉ đọc): `plugins/inventory/plugin.json`, `plugins/inventory/web/src/app/**`, `plugins/inventory/src/main/java/com/vn9melody/openerp/plugins/inventory/{resource,service,dto,api}/**` |
| Đọc trước / đọc tiếp | Đọc trước: [AGENTS.md](../../../../AGENTS.md), 3 rule BA/SDLC/tài liệu, [READ-S13-001](../00_READING_GUIDE.md) §5.1/§9/§10, [ADR-S22-001](../../sprint_22_modular_monolith/05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md) 1.0, [SYSTEM_BLUEPRINT](../../../system/architecture/SYSTEM_BLUEPRINT.md) 2.0, [RAW-S13-002](../01_raw_notes/02_RAW-S13-002_inventory_rework4_requirements_and_gap.md), [BENCH-S13-002](../03_benchmarks/02_BENCH-S13-002_inventory_rework4_software_benchmarks.md), [ANL-S13-001](./01_ANL-S13-001_inventory_workflows.md), [CONF-S13-001](../04_confirmation/01_CONF-S13-001_sprint_13_scope_and_ac.md), [CONF-S13-002](../04_confirmation/02_CONF-S13-002_inventory_scope_delta_2026-12-16.md), [DES-UI-S13-001](../06_designs/ui/01_DES-UI-S13-001_inventory_ui.md) 0.7, [DES-API-S13-001](../06_designs/api/01_DES-API-S13-001_inventory_api.md) 0.4, [TR-S13-001](../08_testing/01_TR-S13-001_inventory_acceptance.md) 4.7, [UG-S13-INV-001](../../../06_user_guides/sprint_13_inventory_user_guide.md), [DEV-GUIDE-INV-001](../../../08_developer_guides/inventory_developer_guide.md). Đọc tiếp (qua PM, không giao thẳng): [ANL-S13-002](./02_ANL-S13-002_system_admin_workflows.md) (V1), [ANL-S13-003](./03_ANL-S13-003_warehouse_admin_workflows.md) (V2), [ANL-S13-004](./04_ANL-S13-004_warehouse_operations_manager_workflows.md) (V3), `ANL-S13-006` (hành trình liên vai/UX/gap — chưa có file tại thời điểm lập), `CONF-S13-004` (chỉ CONF chốt `AC-S13-004-xx` — chưa có file) |

> **Phân biệt loại nội dung:** **Đã kiểm chứng** = đọc trực tiếp file/code nêu trong tài liệu (BA chưa chạy runtime/browser). **Chưa kiểm chứng** = theo baseline/TR lịch sử hoặc cần xác nhận thêm. **Đề xuất** = phân tích của BA, **không** phải quyết định của Chủ dự án/`CONF-S13-004`. Tài liệu **không** đổi trạng thái item, không mở `FEAT-76`/`Blocked`, không sửa code/thiết kế/TR/guide, không tự ký approval/QA.

> **Quy ước mã:** V1 = Quản trị hệ thống; V2 = Quản trị kho; V3 = Quản lý vận hành kho; V4 = Nhân sự vận hành kho. Mã chung: `D-R4-xx`, `A-R4-xx`, `Q-R4-xx`, `BL-R4-xx` (theo [RAW-S13-002](../01_raw_notes/02_RAW-S13-002_inventory_rework4_requirements_and_gap.md) §1 và [BENCH-S13-002](../03_benchmarks/02_BENCH-S13-002_inventory_rework4_software_benchmarks.md) §4), `GAP-R4-xx`: dải mã trùng giữa [RAW-S13-002](../01_raw_notes/02_RAW-S13-002_inventory_rework4_requirements_and_gap.md) §3.4 (26 mục) và [BENCH-S13-002](../03_benchmarks/02_BENCH-S13-002_inventory_rework4_software_benchmarks.md) §5.2 (15 mục, nội dung khác) — luôn ghi nguồn `(RAW)`/`(BENCH)` khi trích, không trộn; đề nghị PM/`ANL-S13-006` thống nhất mã khi tổng hợp; `GAP-R4-V4-xx` là mã nội bộ của tài liệu này, `CJ-R4-xx`/`AC-S13-004-xx` (thuộc `ANL-S13-006`/`CONF-S13-004`). Mã riêng tài liệu V4: `US-R4-V4-xx`, `FL-R4-V4-xx`, `BR-R4-V4-xx`, `UXP-R4-V4-xx`, `GAP-R4-V4-xx`, `ACD-R4-V4-xx` (**AC đề xuất**, chờ `CONF-S13-004` chốt/loại). Nhãn phân loại: `[Hiện có]`, `[Hiện có — giới hạn]`, `[Cần bổ sung: P0/P1/P2]` (**P0** khả thi trong một đợt Rework 4 trên Modular Monolith SME: không thêm dịch vụ hạ tầng, không đổi kiến trúc/API contract bắt buộc, không `.spec.ts`/H2).

---

## 1. Mục tiêu, phạm vi và phương pháp

- **Mục tiêu:** đặc tả luồng làm việc thực tế của **V4** trong Sprint 13 Rework 4: đầu ca/trong ca/cuối ca, thao tác tại hiện trường (mobile-first) và tại bàn kho (desktop), bàn giao với V1–V3; đối chiếu năng lực thật của module `inventory` (16 permission, 25 entity, `/api/v1/inventory/**`, sổ cái bất biến, 5 chỉ số tồn, reservation, FEFO/FIFO/Serial, chuyển kho 2 bước, kiểm kê mù, đảo phiếu, khóa kỳ) và 10 màn UI hiện tại; chỉ ra đau điểm UX/UI kèm `file:line`, yêu cầu cải thiện Dual-Mode, AC đề xuất đo được.
- **Trong phạm vi:** nhận nhiệm vụ đầu ca & tra cứu nhanh/quét mã; nhập kho (chọn phiếu, đối chiếu dòng, thực nhận một phần, lô/HSD/serial/bin, QC Pass/Fail, backorder, ghi sổ); đặt cất/putaway; xuất kho (soạn/lấy hàng FEFO/FIFO/Serial, quét SKU/lô/serial, actual/picked, thiếu hàng, xác nhận, ghi sổ, đóng gói/giao hàng); chuyển kho 2 bước & lệch; giữ hàng/giải phóng khi có quyền; kiểm kê đếm mù nhiều trang; tra cứu tồn/thẻ kho/trạng thái phiếu; xử lý ngoại lệ & báo quản lý; yêu cầu Desktop/Mobile, i18n, Zero-Emoji, stable ID, accessibility.
- **Ngoài phạm vi:** thiết kế kỹ thuật DB/API/UI (Architect); chốt scope/AC (chỉ `CONF-S13-004`); code/test/TR/guide; phân quyền IAM thật (Core/IAM, `Q-R4-01`); mở `FEAT-76`/`TASK-676..678`/`CONF-S13-003` hoặc item `Blocked`/Open (`TASK-679`, `BUG-384/385/688`, `TASK-671..675`, `TASK-684/686/687`, `BUG-377`, `TASK-666`, `TASK-683/685`, `REFACTOR-13`); đổi kiến trúc Modular Monolith SME; thêm dịch vụ nặng/Kafka/MinIO/Vault; `.spec.ts`/H2.
- **Ranh giới vai:** V4 chỉ **thực hiện** nghiệp vụ được giao; **không** tạo/sửa master kho-SKU-UoM-lô/serial, không cấu hình chính sách, không xem giá vốn, không duyệt kiểm kê/đảo phiếu/điều chỉnh/resolve lệch/mở khóa kỳ. Các việc đó thuộc V1/V2/V3/Checker/Kế toán.
- **Phương pháp & mức kiểm chứng:** Đã kiểm chứng code: `plugin.json`; `inventory-screen-configs.ts`; `inventory-plugin-shell.component.ts`; `inventory-list-screen.component.{ts,html}`; `inventory-data-view.component.html`; `inventory.enum.ts`; `inventory-api.service.ts`; 8 resource Java (`@Path`/`@RequirePermission`); `ReceiptService`, `IssueService`, `TransferService`, `StocktakeService`, `ReversalService`, `ReservationService`, `MasterDataService` (đoạn chính), `InventoryPermissionGuard`, `SodGuard`, `InventoryRequestDtos`; i18n mẫu `vi.json`. Chưa tự kiểm chứng: runtime container/tenant (`qa-s22-demo`), `TR-S13-001` 4.7 Pass lịch sử, guide 1.2, test/browser/static check; chưa đọc hết mọi dòng service/enricher — nhận định "chưa thấy" chỉ trong phạm vi đã đọc, cần Architect/PM đối soát. Nguồn benchmark dùng `BENCH-S13-002` (12 sản phẩm, 33 URL đã kiểm chứng 2026-12-18, `BL-R4-01..20`).

---

## 2. Persona, JTBD và ngữ cảnh sử dụng

**Persona (đề xuất, chờ `Q-R4-01`):** **Nhân sự vận hành kho (V4)** — thủ kho/nhân viên nhận hàng, soạn–lấy hàng, chuyển kho, đi đếm kiểm kê; làm dưới điều phối của V3 và theo chính sách/danh mục của V2; tài khoản/quyền do Core/IAM cấp. Ánh xạ đề xuất: tương ứng role hiện có `INV_WAREHOUSE_STAFF` (Thủ kho) trong [UG-S13-INV-001](../../../06_user_guides/sprint_13_inventory_user_guide.md) §2.1 (9 permission) hoặc role mới nếu Chủ dự án tách vai; **không** tự tạo role/permission.

| Mã | As a... | I want... | So that... | Nguồn |
| :--- | :--- | :--- | :--- | :--- |
| `US-R4-V4-01` | V4 | Thấy "Việc của tôi" theo kho (chờ nhận, chờ QC, chờ soạn/xuất, chờ nhận chuyển, đang kiểm kê) + quick actions Nhập/Xuất/Chuyển/Kiểm kê/Tra cứu | Bắt đầu ca ngay, không tự mò 10 màn | `GAP-R4-17` (RAW), `GAP-R4-01` (BENCH), BL-03/16, `Q-R4-10` |
| `US-R4-V4-02` | V4 | Tra cứu nhanh tồn/thẻ kho/trạng thái phiếu theo mã SKU/lô/serial/quét | Trả lời "còn bao nhiêu, ở đâu, phiếu nào" tại chỗ | `GAP-R4-19/11` (RAW), `GAP-R4-05` (BENCH), BL-15 |
| `US-R4-V4-03` | V4 | Mở phiếu nhập đúng kho, đối chiếu dòng, ghi thực nhận (kể cả một phần), chọn lô/HSD/serial/bin | Hàng vào đúng số/lô/vị trí, không phải sửa sau | `GAP-R4-03` (RAW), BL-06/07/14, `CONF-S13-001` Q2/Q6 |
| `US-R4-V4-04` | V4 | Thấy việc chờ QC, nhập Pass/Fail đúng thực tế, xem phần nhập bù | Hàng chưa đạt không vào khả dụng; hàng thiếu có phiếu bù rõ | `GAP-R4-03` (RAW), BL-08, Q6 |
| `US-R4-V4-05` | V4 | Đặt cất hàng vừa nhận vào đúng bin/vị trí (hoặc xác nhận bin mặc định) | Tìm thấy hàng khi xuất/kiểm kê | BL-04/14, `Q-R4-06` |
| `US-R4-V4-06` | V4 | Soạn/lấy hàng theo gợi ý FEFO/FIFO/Serial, chọn đúng lô/serial/bin, nhập số thực lấy, xác nhận ghi sổ | Lấy đúng lô ưu tiên, không xuất nhầm hết hạn/cách ly, không âm tồn | `GAP-R4-04` (RAW), BL-05/06/15, Q2/Q4 |
| `US-R4-V4-07` | V4 | Xuất chuyển/nhận chuyển 2 bước, ghi số nhận/thiếu/hỏng kèm lý do | Hàng đi đường được theo dõi, lệch được báo đúng người xử lý | `GAP-R4-05` (RAW), BL-13, Q7 |
| `US-R4-V4-08` | V4 | Đếm kiểm kê mù nhiều dòng/nhiều trang, lưu đếm, đếm lại, gửi rà soát | Đếm đúng, không lộ tồn hệ thống, không ghi nhầm 0 cho dòng chưa đếm | `GAP-R4-06` (RAW), BL-09/10, Q8 |
| `US-R4-V4-09` | V4 (khi được quyền) | Tạo/xem/giải phóng/hủy lệnh giữ hàng trong phạm vi được giao | Tồn cho chứng từ nguồn được khóa/trả đúng | `GAP-R4-02` (RAW), `GAP-R4-08` (BENCH), BL-16, `Q-R4-03` |
| `US-R4-V4-10` | V4 | Ghi nhận ngoại lệ (hỏng/sai lô/sai bin/thiếu/quét sai) có lý do và báo quản lý | Sự cố có bằng chứng, đúng người xử lý; không tự sửa số đã ghi sổ | `GAP-R4-07/10` (RAW), BL-11/12/19 |
| `US-R4-V4-11` | V4 tại kệ/cửa nhận | Làm việc một tay trên mobile: mở nhanh, quét thay gõ, nút lớn, thanh hành động cố định, phản hồi rõ | Hoàn tất thao tác tại hiện trường không cần chuột/bàn phím | BL-15, `Q-R4-08/09` |
| `US-R4-V4-12` | V4 tại bàn kho | Làm việc trên desktop với bảng đầy đủ, lọc/sort/cột/context menu, drawer nhiều bước | Xử lý phiếu dài/nhiều dòng chính xác | `AGENTS.md`/`ui_ux_standards.md` Mục 7, `GAP-R4-18/19` (RAW) |

**Ngữ cảnh sử dụng:** nơi làm việc là cửa nhận hàng, sân giao nhận, kệ/bin, quầy soạn, địa bàn đếm kiểm kê và đôi khi bàn kho; nhập/xuất/chuyển/quét lặp lại nhiều lần mỗi ngày, kiểm kê cuốn chiếu/định kỳ theo đợt, tra cứu rất thường xuyên; thiết bị Desktop `1440×1000` (`>=1280px`) và Mobile `390×844` một tay (hiện trạng shell web responsive; Mobile Ionic `inventory-m-*` còn To Do — `DEV-GUIDE-INV-001` §5, `Q-R4-09`), máy quét USB/Bluetooth chế độ bàn phím (keyboard-wedge) tại quầy; áp lực thời gian khi xe giao chờ, cắt đơn xuất, nhiều dòng ngắn; ánh sáng yếu/găng tay/mạng chập chờn. Rủi ro nghiệp vụ chính: ghi sai số → lệch tồn; nhầm lô/HSD/serial → xuất sai; bỏ sót dòng kiểm kê → chênh lệch giả; tự sửa/tự duyệt → vi phạm SoD.

---

## 3. Trách nhiệm, quyền hạn, ma trận quyền và phạm vi dữ liệu

### 3.1. 16 permission `inventory:*` hiện có và mức dùng của V4

Nguồn: `plugins/inventory/plugin.json:79-96` (Đã kiểm chứng); căn cứ backend là `@RequirePermission` trong 8 resource (Đã kiểm chứng). Cột V4 là **đề xuất** (chưa phải quyết định role IAM).

| Mã permission | V4 dùng? | Căn cứ / ghi chú cho V4 |
| :--- | :--- | :--- |
| `inventory:warehouse:read` | **Có** | `GET` warehouses/zones/bins (`InventoryMasterDataResource.java:45-113`) — chọn kho ngữ cảnh, xem bin/vị trí trong phạm vi |
| `inventory:warehouse:manage` | **Không** | `POST/PUT/PATCH` kho/zone/rack/bin/freeze (`:68-149`) — thuộc V2 |
| `inventory:sku:read` | **Có** | `GET` skus/skus/{id}/uoms/lots/serials (`:155-242`) — SKU picker, chọn lô/serial, tra cứu mã |
| `inventory:sku:manage` | **Không** | `POST/PUT/PATCH` SKU/UoM, `POST /lots/{id}/qc-hold` (`:177-235`) — thuộc V2 |
| `inventory:stock:read` | **Có** | `GET /stock-balances`, `/available`, `/stock-card`, `/reports/xnt`, `/reports/xnt/export`, `/reports/aging` (`InventoryStockResource.java:30-115`) — chỉ đọc; giá vốn cần `cost:view` |
| `inventory:stock:write` | **Được khai báo; chưa thấy endpoint dùng** | Không tìm thấy `@RequirePermission("inventory:stock:write")` trong resource đã đọc; ghi sổ thực tế qua `voucher:post` — cần Architect/Dev xác nhận nghĩa và có gán V4 hay không |
| `inventory:reservation:manage` | **Có điều kiện** | `GET/POST /reservations`, `/{id}`, `/{id}/release`, `/{id}/cancel` (`InventoryReservationResource.java:36-77`) — chỉ khi được phân quyền; UI chưa có (P1); không tự tạo ngoài chứng từ/lệnh được giao |
| `inventory:voucher:read` | **Có** | `GET` receipts/issues/transfers/stocktakes/vouchers `{id}` & `/lines` (`InventoryReceiptResource.java:36-63`, `InventoryIssueResource.java:35-59`, `InventoryTransferResource.java:37-47`, `InventoryStocktakeResource.java:35-104`) — nền tảng mọi luồng |
| `inventory:voucher:manage` | **Có** (nếu được lập phiếu; chờ `Q-R4-V4-01`) | `POST /receipts`, `/{id}/submit`, `POST /issues`, `POST /transfers` (`InventoryReceiptResource.java:68-79`, `InventoryIssueResource.java:64-66`, `InventoryTransferResource.java:49-51`) — UI hiện chưa có form tạo (`GAP-R4-01`, RAW) |
| `inventory:voucher:post` | **Có** | `POST` receipt receive/qc; issue pick/post; transfer dispatch/receive (`InventoryReceiptResource.java:84-95`, `InventoryIssueResource.java:82-93`, `InventoryTransferResource.java:57-69`) — quyền thực thi chính của V4; UI chưa gating riêng (xem §10) |
| `inventory:voucher:approve` | **Không** | Reverse (`InventoryGovernanceResource.java:41-44`), stocktake approve (`InventoryStocktakeResource.java:92-95`), transfer resolve-discrepancy (`InventoryTransferResource.java:75-78`) — thuộc V3/V1/Checker; SoD maker≠checker |
| `inventory:stocktake:manage` | **Có** (đếm/lưu/rà soát; không duyệt) | `POST /stocktakes`, `/{id}/start`, `GET /{id}/lines`, `/{id}/counts`, `/{id}/review` (`InventoryStocktakeResource.java:47-86`) — tạo đợt/start có thể thuộc V3/V2 (Q) |
| `inventory:period:manage` | **Không** | `GET/POST /period-locks`, `POST /{id}/unlock` (`InventoryGovernanceResource.java:50-74`) — khóa/mở kỳ thuộc V1/V2/V3; mở khóa cần checker khác maker & actor |
| `inventory:cost:view` | **Không** | Ẩn/hiện `unit_cost`/`stock_value` qua `InventoryPermissionGuard.canViewCost()` (`:56-58`; `CONF-S13-001` Q9/AC-14) |
| `inventory:audit:read` | **Không mặc định** | `GET /audit`, `/audit/{entityType}/{entityId}` (`InventoryGovernanceResource.java:80-98`) — V3/V1/Kế toán; nếu cần xem lịch sử phiếu do mình làm thì Chủ dự án quyết (`Q-R4-01`) |
| `inventory:config:manage` | **Không** | `GET/PUT /config`, `GET /plugin-manifest` (`InventoryGovernanceResource.java:108-140`) — thuộc V1/V2 |

**Quyền Core/module khác liên quan (có căn cứ):** (a) module `inventory` phải ACTIVE trong `tenant_modules`; nếu tắt, request trả `403 MODULE_DISABLED_FOR_TENANT` (theo `DEV-GUIDE-INV-001` 0.2 §3 — Chưa tự kiểm chứng runtime); (b) xác thực JWT/`TenantContext`/`branchIds` do Core/IAM cấp; BA **không** thấy mã permission Core cụ thể trong phạm vi đã đọc nên **không nêu tên** để tránh bịa; (c) role tên hiện có theo `UG-S13-INV-001` 1.2 §2.1: `TENANT_ADMIN`, `INV_WAREHOUSE_STAFF`, `INV_CHECKER`, `INV_ACCOUNTANT`. **Đề xuất (không tự tạo):** giữ 16 permission để không phá `ModuleRegistry`/contract AC-02; nếu Chủ dự án muốn tách V4 thành nhiều vai hoặc tách quyền "lập phiếu" khỏi "thực hiện phiếu" thì cần role/permission IAM riêng do Core/IAM seed có tài liệu (`Q-R4-01`/`Q-R4-03`).

### 3.2. Trách nhiệm, việc V4 không được làm & điểm SoD

- **V4 làm (trong quyền được cấp):** xem phiếu/dòng trong kho phạm vi; lập phiếu nháp/submit nếu được giao; nhập thực nhận + lô/HSD/serial/bin; QC Pass/Fail; chọn nhập bù; chọn/đếm/lưu/rà soát kiểm kê mù; pick FEFO/FIFO/Serial + ghi sổ xuất; xuất chuyển/nhận chuyển + ghi lệch; giữ/giải phóng/hủy hàng khi có quyền; tra cứu tồn/thẻ kho/trạng thái phiếu; ghi lý do ngoại lệ. **Không làm:** tạo/sửa danh mục kho/Zone/Rack/Bin/SKU/UoM/lô/serial; bật/tắt QC hold; cấu hình chính sách; duyệt/đảo/điều chỉnh/resolve lệch/mở khóa kỳ; xem giá vốn; xóa/sửa phiếu `POSTED`; bỏ qua chặn tồn khả dụng/hết hạn/sai serial.

| Tình huống | Maker | Checker | Cơ chế code (Đã kiểm chứng) | V4 |
| :--- | :--- | :--- | :--- | :--- |
| Duyệt kiểm kê | Người tạo phiên (`createdBy`) | Người gọi approve | `StocktakeService.java:215` `sod.requireDistinct(session.createdBy, actorId, actorId, "APPROVE_STOCKTAKE")`; `SodGuard.java:11-15` chỉ chặn khi cả hai non-null & bằng nhau | Đếm/lưu/rà soát; **không** duyệt; người khác người tạo mới duyệt được (`voucher:approve`) |
| Đảo chứng từ `POSTED` | Người tạo gốc | Người gọi reverse | `ReversalService.java:55-67` (`ERR_VOUCHER_IMMUTABLE` nếu không POSTED; `requireDistinct`; check kỳ và âm lịch sử) | Không có quyền; sai sót báo V3 đảo có lý do |
| Ghi sổ `DISPOSAL_OUT`/`OPENING_BALANCE` | Người tạo phiếu | Người gọi post | `IssueService.java:294-298` chặn nếu `actorId.equals(v.createdBy)` | Nếu V4 có manage+post, không tự tạo rồi tự ghi sổ hai loại này |
| Resolve chênh lệch chuyển kho | Người tạo phiếu | Người gọi resolve | `TransferService.java:235` `sod.requireDistinct`; cần `voucher:approve` | V4 chỉ ghi nhận lệch khi receive; V3 resolve |
| Mở khóa kỳ | Người khóa kỳ (`closedBy`) | `checker_user_id` | `ReversalService.java:171-210`: bắt buộc lý do + UUID checker; checker khác `closedBy` **và** khác actor (`:202-204`) | Không tham gia; UI hiện nhập text UUID (TASK-675) |
| QC pass/fail | Người ghi nhận QC | (chưa thấy SoD bắt buộc) | `ReceiptService.qc` (`:272-324`) chỉ kiểm trạng thái `IN_QC` + `pass+fail=actual` | **Đề xuất P1 (chờ `Q-R4-03`):** nếu yêu cầu người QC khác người nhận, cần rule/SoD bổ sung |

### 3.3. Phạm vi dữ liệu (tenant / chi nhánh / kho)

- **Tenant:** mọi đọc/ghi lọc theo `tenant_id` từ `TenantContext` sau xác thực (không nhận từ client); RLS fail-closed trên schema `public` (theo ADR-S22-001 1.0 — Chưa tự kiểm chứng runtime); kho phải thuộc tenant (`InventoryPermissionGuard.java:61-67`).
- **Chi nhánh/kho (Đã kiểm chứng code, cần chốt):** `InventoryPermissionGuard.requireWarehouse` (`:68-74`) chỉ chặn khi `branchScope` không rỗng **và** `warehouse.branchId != null`; `branchScope` rỗng/null hoặc kho không gắn chi nhánh thì **không chặn**. `warehouse_ids` đầy đủ còn To Do (`DEV-GUIDE-INV-001` §5). => `GAP-R4-V4-01`: cần chốt fail-closed; V4 chỉ thấy/thao tác kho trong phạm vi, kho ngoài phạm vi bị ẩn hoặc 403 `INV_WAREHOUSE_FORBIDDEN`, không lộ dữ liệu kho khác.
- **Không gian dữ liệu thao tác:** `(kho, bin nếu bật, SKU, lô/serial)`; 5 chỉ số tồn theo `stock_balances`; UI không hiển thị giá vốn với V4; bộ lọc kho/SKU phải là picker theo phạm vi, không gõ UUID.

### 3.4. Bộ quy tắc nghiệp vụ V4 (`BR-R4-V4-01..18`) — dùng trong truy vết ở §6, §11

| Mã | Quy tắc |
| :--- | :--- |
| `BR-R4-V4-01` | Cô lập tenant: mọi đọc/ghi lọc `tenant_id` từ `TenantContext` sau xác thực (không tin client); kho phải thuộc tenant + phạm vi chi nhánh |
| `BR-R4-V4-02` | Phạm vi kho/chi nhánh: V4 chỉ thấy/thao tác kho được cấp; kho ngoài scope ẩn hoặc 403 `INV_WAREHOUSE_FORBIDDEN`; không lộ dữ liệu ngoài phạm vi; chốt fail-closed (`GAP-R4-V4-01`) |
| `BR-R4-V4-03` | Quyền chức năng: UI gating khớp permission từng endpoint; thiếu quyền disable + tooltip lý do; backend vẫn trả 403 là chốt cuối (`voucher:post` cho nhận/pick/dispatch/receive; `stocktake:manage` cho đếm/lưu/rà soát) |
| `BR-R4-V4-04` | SoD: V4 không duyệt/đảo/resolve việc mình tạo; approve kiểm kê, đảo phiếu, resolve chuyển kho, mở khóa kỳ cần `voucher:approve`/`period:manage` và maker ≠ checker |
| `BR-R4-V4-05` | Sổ cái bất biến: không sửa/xóa phiếu `POSTED`/dòng ledger; sai sót phải báo V3 đảo/điều chỉnh có lý do; `ERR_VOUCHER_IMMUTABLE` |
| `BR-R4-V4-06` | Đủ tồn khả dụng: pick/dispatch/giữ kiểm `available`; chặn vượt bằng `ERR_INSUFFICIENT_AVAILABLE_STOCK`; không bypass; không âm ngoài chính sách |
| `BR-R4-V4-07` | Chế độ truy xuất: `NONE` không yêu cầu lô/serial; `LOT_EXPIRY` cần lô/HSD (không xuất lô hết hạn/QC không PASS); `SERIAL` cần serial `IN_STOCK` đúng kho |
| `BR-R4-V4-08` | FEFO/FIFO/SERIAL: chiến lược lưu trên URL, mặc định FEFO; gợi ý kèm lý do nhưng lựa chọn cuối phải hợp lệ theo lô/serial/tồn |
| `BR-R4-V4-09` | Nhận một phần/backorder: ghi đúng `actual_qty`; thiếu → `COMPLETE_SHORT` hoặc `BACKORDER` sinh phiếu `DRAFT` nối gốc; không tự tăng `expected_qty`; over-receipt chưa có rule (`Q-R4-V4-03`) |
| `BR-R4-V4-10` | QC: kho bật `require_qc` thì hàng chờ QC không vào khả dụng; `pass_qty + fail_qty = actual_qty`; Pass mới ghi sổ; Fail giữ riêng/lô `FAIL` |
| `BR-R4-V4-11` | Chuyển kho 2 bước: dispatch giảm `on_hand` kho đi, tăng `in_transit` kho đến; receive giảm `in_transit`, tăng `on_hand` kho đích; thiếu/hỏng tạo `TransferDiscrepancy OPEN`; chỉ V3 resolve; phiếu `POSTED` khi nhận đủ hoặc đã resolve |
| `BR-R4-V4-12` | Kiểm kê mù: khi `blind_count && COUNTING`, server không trả/UI không hiện `system_qty`/`variance`; chỉ lưu dòng thực đếm; `review` → `REVIEWING` mới lộ; duyệt bởi vai khác sinh `STOCKTAKE_GAIN/LOSS` |
| `BR-R4-V4-13` | Giữ hàng: giữ khóa `available` (`reserved+`, `available−`), release trả lại `available`, không đổi `on_hand`; hủy/tiêu thụ/quá hạn theo trạng thái `StockReservation` |
| `BR-R4-V4-14` | Lý do & báo cáo ngoại lệ: mọi lệch/hỏng/sai lô-sai bin/thiếu có lý do (`reason`/`reason_code`/ghi chú), lưu audit; V4 không tự sửa; báo V3/V2 |
| `BR-R4-V4-15` | Kỳ khóa: mọi ghi sổ/đảo có `posting_at` trong kỳ khóa bị chặn `ERR_PERIOD_CLOSED`; V4 không mở khóa |
| `BR-R4-V4-16` | Hiển thị & i18n: 100% i18n `vi`/`en` parity, tiếng Việt có dấu, 0 emoji, 0 raw key, ngày `dd/MM/yyyy HH:mm`, 0 UUID thô, stable ID theo `inventory-<screen>-<element>[-<key>]` |
| `BR-R4-V4-17` | Idempotency & không sinh UUID ngẫu nhiên client cho identity: dùng cơ chế idempotency/server ID do Architect/Dev chốt; hiện `newUuid()` client dùng cho `base_uom_id`/idempotency (`inventory-list-screen.component.ts:1219-1228`) cần xử lý theo AC-33 |
| `BR-R4-V4-18` | Quét mã: chuỗi quét phải khớp SKU/lô/serial/bin trong danh mục hoặc dòng chứng từ; không nhận chuỗi tự do làm khóa ghi dữ liệu; lỗi quét phản hồi rõ tại chỗ |

---

## 4. Điều hướng, màn hình và landing mong đợi của V4

### 4.1. Đối chiếu 10 màn hiện tại

Nguồn: `inventory-screen-configs.ts:126-397`, `inventory-plugin-shell.component.ts:14,29-40,73-84` (Đã kiểm chứng). Mặc định shell vào `/stock` cho mọi vai; 10 tab ngang chung; không có landing theo vai.

| Màn (`key`) | V4 dùng để làm gì | Hiện trạng / khoảng trống cho V4 |
| :--- | :--- | :--- |
| `warehouses` | Xem/chọn kho, bin trong phạm vi | Data-view + drawer chi tiết/tạo; tạo chỉ code/name/type, `bin_mode` hardcode `'SIMPLE'` (`inventory-list-screen.component.ts:913-923`); chưa có UI Zone/Rack/Bin; V4 chỉ đọc |
| `skus` | Tra SKU/lô/serial, SKU picker | Data-view + picker trong drawer; form tạo thiếu barcode/min-max/UoM; V4 chỉ đọc |
| `stock` | Tra tồn 5 chỉ số, lọc dưới Min/cận hạn, tab by-lot/by-serial | Có 5 thẻ + bảng; lọc `warehouse_id` **text** (`:193`); tab `view` có nhưng backend chưa dùng (GAP-R4-11, RAW); thiếu quét |
| `receipts` | Nhận hàng, thực nhận, lô/HSD/serial, QC, backorder | List + drawer phiếu có sẵn, stepper 1-2-3 (`html:271-338`); **`actions: []`** — không tạo phiếu; receive chỉ gửi `line_id` + `actual_qty` (`ts:985-1002`); không có ô lô/HSD/serial/bin; không có UI QC |
| `issues` | Soạn/lấy hàng FEFO/FIFO/SERIAL, ghi sổ xuất | List + drawer có sẵn; chọn strategy; gợi ý chỉ hiện `sku_code/name/lot_no/qty` (`html:381-392`); pick chỉ gửi `line_id` + `picked_qty` (`ts:1004-1026`); không tạo phiếu, không quét/chọn lô-serial-bin |
| `transfers` | Xuất chuyển/nhận chuyển 2 bước, ghi lệch | List + band kho đi/đến; dispatch/receive gửi `lines: []` (`ts:1040-1073`); không tạo phiếu; không nhập nhận/hỏng/lý do; không discrepancy/resolve UI |
| `stocktakes` | Đếm kiểm kê mù nhiều dòng, lưu, đếm lại, gửi rà soát | List + drawer phiên có sẵn (`html:416-501`), blind notice; lưu counts gửi **toàn bộ** dòng kể cả chưa nhập (mặc định 0) (`ts:1106-1122`); `pageThrough` dòng (BUG-375 lịch sử); không tạo phiên/quét/đếm lại/chênh lệch |
| `stock-card` | Tra thẻ kho theo SKU/kho/ngày | Data-view; `sku_id`, `warehouse_id`, `from`, `to` là text (`:329-334`) |
| `reports` | XNT/Aging (V4 ít dùng) | Export chỉ đổi `format` URL + toast (`ts:629-632`); `from/to/warehouse_id` text |
| `period-locks` | Không thuộc V4 | Khóa/mở kỳ; unlock nhập lý do + checker_user_id text (`html:681-697`); ẩn khỏi V4 nếu thiếu `period:manage` |

### 4.2. Landing mục tiêu của V4 (`[Cần bổ sung: P0]`)

V4 vào module thấy **"Việc của tôi"** theo kho ngữ cảnh (mặc định kho duy nhất trong phạm vi; đổi kho bằng picker `mã - tên` + `?warehouse=<code>` sống sau F5/Back):

| Thành phần | Nội dung | Nguồn / ưu tiên |
| :--- | :--- | :--- |
| Band bối cảnh kho | `mã - tên kho` + picker kho trong phạm vi; lỗi nếu kho ngoài phạm vi | Band/picker `[Hiện có]` ở 4 màn phiếu (AC-24) → mở rộng lên landing P0 |
| Ô quét nổi bật | Nhập/quét SKU/lô/serial/mã bin (keyboard-wedge), focus sẵn, gợi ý `mã - tên` khi gõ | P0 (GAP-R4-05 BENCH; GAP-R4-19 RAW; BL-15) |
| Quick actions | Nút **Nhập kho / Xuất kho / Chuyển kho / Kiểm kê / Tra cứu** | P0 (BL-03/16) |
| "Việc của tôi" | Thẻ số đếm: Chờ nhận (`READY_TO_RECEIVE`), Chờ QC (`IN_QC`), Chờ soạn/xuất (`DRAFT`/`READY_TO_DISPATCH`), Chờ nhận chuyển (`IN_TRANSIT` kho đích), Đang kiểm kê (`COUNTING`); bấm thẻ mở danh sách đã lọc đúng kho/trạng thái; 0 việc có thông điệp hướng dẫn | P0 — ghép từ các API list hiện có (filter `status`, `voucher_type`, `warehouse_id`, `direction`); không cần hạ tầng mới |
| Nhắc bổ sung | Phiếu nhập bù (`BACKORDER`), chuyển có chênh lệch chờ V3, lệnh giữ sắp hết hạn | P1 |
| Thông tin ca | Ngày giờ `dd/MM/yyyy HH:mm`, tên/vai người dùng từ Core (không UUID) | `[Hiện có]` format ngày (DES-UI 0.6 §14.3.2); xác nhận trên UI mới |

**Điều hướng nhóm chức năng (đề xuất):** **Nhận hàng** (Phiếu nhập, Chờ QC, Nhập bù) · **Xuất hàng** (Phiếu xuất, Soạn/lấy, Ghi sổ) · **Chuyển kho** (Phiếu chuyển, Chờ nhận) · **Kiểm kê** (Đang đếm, Đã gửi rà soát) · **Tra cứu** (Tồn kho, Thẻ kho) · **Giữ hàng** (chỉ khi có `reservation:manage`) — vẫn giữ tab strip nội bộ để deep-link/F5 ổn định (DES-UI 0.7 §15.3, hai lớp điều hướng); ẩn/disable mục thiếu quyền kèm tooltip lý do.

---

## 5. Nhịp làm việc thực tế và phối hợp liên vai

| Thời điểm | V4 làm gì | Bàn giao / đầu vào |
| :--- | :--- | :--- |
| **Đầu ca** | Xem "Việc của tôi" (chờ nhận, chờ QC, chờ soạn, chờ nhận chuyển, đợt kiểm kê); nhận bàn giao ca trước | Nhận việc/ưu tiên từ V3; nhận chính sách/bin khóa từ V2; báo V3 nếu thiếu dữ liệu/thiết bị |
| **Trong ca — nhận/đặt cất/QC** | Đối chiếu phiếu nhập, ghi thực nhận + lô/HSD/serial/bin, tạo nhập bù nếu thiếu, chuyển QC; cất hàng vào bin | V2/V3 lập phiếu (hoặc V4 nếu được giao); V2 xử lý lỗi danh mục/lô; V3 xử lý Fail/thiếu |
| **Trong ca — xuất/chuyển** | Soạn/lấy hàng FEFO/FIFO/Serial, ghi sổ xuất; xuất chuyển/nhận chuyển, ghi số nhận/thiếu/hỏng/lý do | V3 ưu tiên đơn/luồng; V3 xử lý lệch chuyển kho; V2 chính sách âm tồn/FEFO |
| **Trong ca — kiểm kê/ngoại lệ** | Đếm mù, lưu, đếm lại, gửi rà soát; ghi nhận ngoại lệ có lý do và báo quản lý | V3 rà soát/duyệt; V1 xử lý quyền/tài khoản; V2 khóa bin/QC hold |
| **Cuối ca** | Đối chiếu việc còn treo (phiếu chưa ghi sổ, chờ QC, chuyển chưa nhận, kiểm kê chưa gửi); báo V3 | Bàn giao ca sau; ghi chú/lý do |
| **Tuần / tháng-quý** | Kiểm kê cuốn chiếu theo khu vực/bin; dọn hàng chờ QC; hỗ trợ kiểm kê định kỳ; đối chiếu tồn thấp/cận hạn (nếu được xem) | V3/V2 lên lịch, phạm vi; V3 duyệt; V1/V2 khóa kỳ (V4 không khóa/mở) |

**Tình huống bất thường trong ngày:** hàng về thiếu → ghi `actual_qty` đúng + `COMPLETE_SHORT`/`BACKORDER`; hàng hỏng/vỡ → QC `fail_qty` hoặc `damaged_qty` + lý do (`reason_code`), không nhập khả dụng; sai lô/HSD/hết hạn/QC hold → hệ thống chặn (`INV_LOT_EXPIRED`, `INV_LOT_BLOCKED` theo thiết kế), báo V2/V3; serial sai kho/không `IN_STOCK` → chặn `ERR_SERIAL_NOT_IN_STOCK`/`ERR_SERIAL_WRONG_WAREHOUSE`; không đủ tồn khả dụng → chặn `ERR_INSUFFICIENT_AVAILABLE_STOCK`, giảm số lấy một phần hoặc báo V3; kỳ khóa → chặn `ERR_PERIOD_CLOSED`; quét sai → lỗi tại ô quét, nhập tay/chọn từ danh sách; phiếu do người khác vừa xử lý → lỗi trạng thái, tải lại, không ghi đè; mất mạng → P2 lưu nháp/retry (không hạ tầng nặng). Mọi quyết định điều chỉnh/đảo/duyệt thuộc V3/V1; V4 chỉ ghi nhận và bàn giao (`CJ-R4-xx` tổng hợp tại `ANL-S13-006`).

---

## 6. Chi tiết từng luồng end-to-end của V4

> Mỗi luồng ghi rõ mục tiêu, kích hoạt, tiền điều kiện, các bước, hậu điều kiện, bàn giao, BR và phân loại `[Hiện có]`/`[Cần bổ sung: P0/P1/P2]`. Mô tả ở mức **yêu cầu hành vi**, không phải thiết kế kỹ thuật HTML/API. Trạng thái/trường dùng tên code hiện có (`inventory.enum.ts`, `InventoryRequestDtos.java`).

| Mã | Luồng | Ưu tiên | Hiện trạng tổng |
| :--- | :--- | :--- | :--- |
| `FL-R4-V4-01` | Đầu ca — Việc của tôi & tra cứu quét mã | **P0** | Landing/quick actions/quét `[Cần bổ sung: P0]`; list API `[Hiện có]` |
| `FL-R4-V4-02` | Nhập kho — thực nhận một phần, lô/HSD/serial/bin, nhập bù | **P0** | Nhận một phần/backorder `[Hiện có]`; lô/HSD/serial/bin + tạo phiếu `[Cần bổ sung: P0]` |
| `FL-R4-V4-03` | QC hàng nhập — Pass/Fail/cách ly & theo dõi nhập bù | **P0** | Backend QC `[Hiện có]`; UI `[Cần bổ sung: P0]` |
| `FL-R4-V4-04` | Đặt cất (putaway) | **P1** (chọn `bin_id` khi nhận: P0 trong FL-02) | `[Cần bổ sung: P1]`; quy tắc nâng cao P2 |
| `FL-R4-V4-05` | Xuất kho — soạn/lấy hàng FEFO/FIFO/Serial & ghi sổ | **P0** | Pick/post `[Hiện có — giới hạn]`; chọn lô/serial/bin + quét + xác nhận `[Cần bổ sung: P0]`; đóng gói/giao `[Cần bổ sung: P1]` |
| `FL-R4-V4-06` | Chuyển kho 2 bước & ghi nhận thiếu/hỏng/lệch | **P0** | Dispatch/receive `[Hiện có — giới hạn]`; nhập nhận/hỏng/lý do + hiển thị lệch `[Cần bổ sung: P0]`; resolve thuộc V3 `[Cần bổ sung: P1]` |
| `FL-R4-V4-07` | Kiểm kê mù — đếm, lưu, đếm lại, gửi rà soát | **P0** | Mù + nhiều trang `[Hiện có — giới hạn]`; sửa lưu dòng thực đếm `[Cần bổ sung: P0]`; đếm lại/quét `[Cần bổ sung: P1]` |
| `FL-R4-V4-08` | Giữ hàng & giải phóng (khi có quyền) | **P1** | Backend `[Hiện có]`; UI `[Cần bổ sung: P1]` |
| `FL-R4-V4-09` | Tra cứu tồn / thẻ kho / trạng thái phiếu | **P0** | `[Hiện có — giới hạn]` (lọc text, view tab chưa chạy, thiếu quét) |
| `FL-R4-V4-E1` | Ngoại lệ — hàng hỏng/sai lô/sai bin/thiếu số lượng | **P0** (ghi nhận) / P1 (bằng chứng, báo) | `[Cần bổ sung: P0/P1]` |
| `FL-R4-V4-E2` | Quét lỗi / thao tác bị chặn (quyền, trạng thái, kỳ khóa) | **P0** | Toast theo `code` `[Hiện có — giới hạn]`; lỗi theo trường/giữ dữ liệu `[Cần bổ sung: P0]` |
| `FL-R4-V4-E3` | Mất kết nối / offline mức đề xuất | **P2** | `[Cần bổ sung: P2]` — không cam kết Rework 4 |

### 6.1. `FL-R4-V4-01` — Đầu ca: Việc của tôi & tra cứu quét mã (P0)

- **Mục tiêu:** vào app thấy ngay việc của kho mình trong ca, vào đúng việc ≤2 chạm, tra cứu SKU bằng quét/gõ mã. **Kích hoạt:** V4 đăng nhập/mở module; bấm quick action Tra cứu; quét mã tại landing. **Tiền điều kiện:** user V4 có `warehouse:read`, `sku:read`, `stock:read`, `voucher:read`; module `inventory` ACTIVE; có ≥1 kho trong phạm vi; dữ liệu phiếu/tồn đã có.

| # | Tác nhân → hành động / UI mong đợi | Dữ liệu vào → hệ thống / trạng thái | Phản hồi / lỗi | Phân loại |
| :-- | :--- | :--- | :--- | :--- |
| 1 | V4 mở module → thấy **"Việc của tôi"** thay vì `/stock` chung | Chọn kho mặc định (hoặc `?warehouse=<code>`); gọi các list đã lọc kho + trạng thái: chờ nhận `READY_TO_RECEIVE`, chờ QC `IN_QC`, chờ soạn/xuất `DRAFT`/`READY_TO_DISPATCH`, chờ nhận chuyển `IN_TRANSIT` kho đích, đang kiểm kê `COUNTING` | Thẻ việc kèm số đếm; 0 việc có thông điệp hướng dẫn | `[Cần bổ sung: P0]` landing; nguồn list API `[Hiện có]` |
| 2 | V4 đổi kho bằng picker trên band bối cảnh | `?warehouse=<code>` đồng bộ URL; mọi thẻ lọc lại theo kho | Kho ngoài phạm vi báo không được phép (không âm thầm hiện kho khác); F5/Back giữ trạng thái | Band/picker `[Hiện có]` ở 4 màn phiếu → mở rộng landing `[Cần bổ sung: P0]` |
| 3 | V4 bấm thẻ việc hoặc quick action Nhập/Xuất/Chuyển/Kiểm kê/Tra cứu | Route + `warehouse` + filter trạng thái lên URL | Danh sách đúng loại việc; nút tạo phiếu ẩn/hiện theo quyền kèm lý do | `[Cần bổ sung: P0]` quick actions/deep-link |
| 4 | V4 quét label SKU/lô/serial/bin vào ô quét nổi bật (hoặc gõ mã/tên) | Chuỗi keyboard-wedge → tìm SKU theo `sku_code`/barcode/lô/serial trong phạm vi → mở tồn/thẻ kho hoặc nạp vào dòng chứng từ đang mở | Có kết quả: hiện `mã - tên - đơn vị - chế độ truy xuất` + tồn 5 chỉ số; không khớp/không quyền: lỗi i18n tại ô quét, giữ ngữ cảnh, focus lại ô quét | `[Cần bổ sung: P0]` ô quét (nguồn `barcode` chờ Architect — xem §11 `Q-R4-V4-05`); SKU picker `[Hiện có]` |
| 5 | V4 mở Tồn kho/Thẻ kho của mã vừa quét | Chuyển `FL-R4-V4-09` với filter SKU/kho trên URL | 0 UUID/ISO raw | `[Hiện có — giới hạn]` |

**Hậu điều kiện:** V4 nắm việc trong ca; URL giữ kho/lọc; không ghi dữ liệu. **Bàn giao:** nhận việc từ V3; thấy phiếu chờ nhận/chờ QC/chuyển đến/kiểm kê. **BR:** `BR-R4-V4-01..03`, `BR-R4-V4-18`; `BL-R4-03/15/16`; `GAP-R4-01/05/14` (BENCH); `GAP-R4-17/19/20` (RAW). **Ghi chú:** shell mặc định `/stock` (`inventory-plugin-shell.component.ts:14,29-40,73-84`); grep `scan`/`barcode`/`qr` trong `web/src/app` không kết quả (Đã kiểm chứng phạm vi đọc); `plugin.json:74-77` có khai báo `mobile.features` `stock_scan_lookup`, `receiving_count`, `picking_scan`, `transfer_receive`, `blind_cycle_count` (manifest lịch sử) nhưng chưa thấy UI.

### 6.2. `FL-R4-V4-02` — Nhập kho: đối chiếu & thực nhận một phần, lô/HSD/serial/bin, nhập bù (P0)

- **Mục tiêu:** ghi đúng `actual_qty` từng dòng, kèm lô/HSD/serial và bin theo chế độ truy xuất; giao thiếu → ghi nhận thiếu (`COMPLETE_SHORT`) hoặc tạo nhập bù (`BACKORDER`); hệ thống ghi sổ đúng. **Kích hoạt:** thẻ "Chờ nhận hàng" hoặc danh sách `receipts` lọc kho; tạo phiếu mới nếu được giao. **Tiền điều kiện:** phiếu `DRAFT` → `submit` → `READY_TO_RECEIVE`; kho trong phạm vi; `voucher:read` + `voucher:post`; tạo/submit cần `voucher:manage`.

| # | Tác nhân → hành động / UI mong đợi | Dữ liệu vào → hệ thống / trạng thái | Phản hồi / lỗi | Phân loại |
| :-- | :--- | :--- | :--- | :--- |
| 1 | V4 mở phiếu đúng kho; thấy `voucher_no`, kho đích `mã - tên`, trạng thái | `GET` list/detail; mở drawer bước 1 | Danh sách chỉ phiếu trong phạm vi; nút tạo phiếu theo quyền | List/drawer `[Hiện có]`; lọc kho picker `[Cần bổ sung: P0]` |
| 2 | (Nếu được giao) V4 lập phiếu nháp: kho đích, `voucher_type` (PURCHASE_IN/RETURN_IN/OPENING_BALANCE/OTHER_IN), dòng SKU (picker), `expected_qty`, `unit_cost` nếu có quyền, `reference_*`; lưu/submit | `CreateReceiptRequest` → `DRAFT`; submit → `READY_TO_RECEIVE`; `incoming` tăng | Toast mã phiếu/trạng thái; lỗi theo trường; không cho submit phiếu rỗng | `[Cần bổ sung: P0]` form tạo phiếu (API `POST /receipts`, `/submit` `[Hiện có]`; UI `actions: []`) |
| 3 | V4 đối chiếu từng dòng: `sku_code - name`, đơn vị, `expected_qty`, kho đích | Tải `GET /receipts/{id}/lines` (đủ mọi trang, `pageThrough`), ID dòng duy nhất | Đủ dòng, 0 UUID, ngày giờ chuẩn | `[Hiện có]` drawer bước 1 (`html:271-301`), nhưng chỉ có ô `actual_qty` |
| 4 | V4 nhập `actual_qty`; SKU `LOT_EXPIRY`: nhập/quét `lot_no`, `expiry_date`; `SERIAL`: quét/chọn `serial_ids` đúng số lượng; kho bật Bin: chọn/quét `bin_id` | `ReceiveLine {line_id, actual_qty, lot_no?, expiry_date?, serial_ids?, bin_id?}` → server kiểm chế độ truy xuất, serial trùng/không hợp lệ, kỳ khóa | Lỗi theo dòng/trường (thiếu lô/HSD, serial trùng/không tồn, kỳ khóa); giữ dữ liệu đã nhập | `[Cần bổ sung: P0]` ô lô/HSD/serial/bin + quét (DTO đã có trường: `InventoryRequestDtos.java:73-76`; UI hiện chỉ gửi `actual_qty`: `inventory-list-screen.component.ts:985-1002`) |
| 5 | V4 bước 2 chọn **Ghi nhận thực nhận** (`COMPLETE_SHORT`) hoặc **Tạo nhập bù** (`BACKORDER`) nếu thiếu; xác nhận | `partial_action`; không QC → post `+actual` vào tồn (`on_hand+`, `incoming-`), phiếu `POSTED`; thiếu + BACKORDER → sinh phiếu nhập bù `DRAFT` nối gốc; kho bật `require_qc` + `LOT_EXPIRY` → `IN_QC`, tạo lô `PENDING` | Toast nêu số đã nhận, trạng thái `POSTED`/`IN_QC`, số còn thiếu + mã phiếu bù; lỗi 409/422 rõ; xác nhận trước khi gửi | `[Hiện có]` logic nhận/backorder/QC (`ReceiptService.java:206-269,334-367`); xác nhận + hiển thị kết quả `[Cần bổ sung: P0]` |
| 6 | V4 xem bước 3 tóm tắt/đóng drawer; phiếu đổi trạng thái trên danh sách | `POSTED`/`IN_QC`; tồn 5 chỉ số cập nhật; nút tiếp theo (`IN_QC` → FL-03) | Danh sách cập nhật; không hiện UUID | Stepper/tóm tắt `[Hiện có — giới hạn]` |

**Hậu điều kiện:** phiếu `POSTED` (tăng `on_hand`, giảm `incoming`) hoặc `IN_QC`; lô tạo theo chế độ truy xuất; phiếu nhập bù `DRAFT` nếu thiếu + BACKORDER; audit/ledger ghi phần đã post. **Bàn giao:** V3 theo dõi tiến độ/thiếu; V2 xử lý lỗi danh mục/lô; `IN_QC` → `FL-R4-V4-03`. **BR:** `BR-R4-V4-01..09`, `BR-R4-V4-14..15`, `BR-R4-V4-17..18`; `BL-R4-06/07/14`; `GAP-R4-01/03/08` (RAW); `GAP-R4-06` (BENCH); item `TASK-674`/`TASK-675` (mở, không đổi trạng thái). **Ghi chú:** UI chưa có form tạo phiếu; `PARTIAL_POSTED` chỉ thấy điều kiện kiểm tra, **chưa thấy nơi set** (`ReceiptService.java:209-210,260` — Chưa kiểm chứng toàn bộ); chưa thấy chặn over-receipt `actual > expected` (`Q-R4-V4-03`).

### 6.3. `FL-R4-V4-03` — QC hàng nhập: Pass/Fail/cách ly & theo dõi nhập bù (P0)

- **Mục tiêu:** hàng chờ QC không vào khả dụng; nhập đúng Pass/Fail; Pass mới ghi sổ, Fail giữ riêng & báo V3/V2; backorder liên kết phiếu gốc. **Kích hoạt:** thẻ "Chờ QC" (`IN_QC`) / danh sách phiếu lọc `status=IN_QC`. **Tiền điều kiện:** phiếu `IN_QC`, lô `PENDING`; `voucher:post`; xem `voucher:read`.

| # | Tác nhân → hành động / UI mong đợi | Dữ liệu vào → hệ thống / trạng thái | Phản hồi / lỗi | Phân loại |
| :-- | :--- | :--- | :--- | :--- |
| 1 | V4 mở danh sách "Chờ QC" theo kho | List `status=IN_QC`; `voucher_no`, kho, ngày nhập, số dòng chờ | Chỉ phiếu trong phạm vi | `[Cần bổ sung: P0]` thẻ/hàng đợi (API `[Hiện có]`) |
| 2 | Mở phiếu, xem dòng chờ QC: SKU, `actual_qty`, lô `PENDING`, trạng thái `qcStatus` | Tải dòng phiếu; hiện rõ "chờ kiểm định", không thể hiện là tồn khả dụng | Không cho xuất phần chờ QC; 0 UUID | `[Hiện có — giới hạn]` dữ liệu; UI khối QC chưa có |
| 3 | Người QC nhập `pass_qty`, `fail_qty`, ghi chú/đính kèm (P1), xác nhận `inspector_id` (mặc định người đang đăng nhập) | `QcRequest {line_id, pass_qty, fail_qty, inspector_id, attachments?}` → kiểm `pass+fail=actual`; tạo `QcInspection` PASS/FAIL/PARTIAL; lô `PENDING → PASS/FAIL`; post phần `pass_qty`; phiếu `POSTED` | Lỗi tổng khác actual (`INV_QC_SUM_MISMATCH`) theo dòng; thành công báo Pass đã vào tồn, Fail giữ riêng | `[Cần bổ sung: P0]` khối QC + xác nhận; API `POST /receipts/{id}/qc` `[Hiện có]` (`InventoryReceiptResource.java:92-95`, `ReceiptService.java:272-324`); đính kèm/inspector picker `[Cần bổ sung: P1]` (`TASK-685` Blocked) |
| 4 | V4 mở phiếu nhập bù `DRAFT` liên kết (nếu có) để nhận tiếp khi hàng về | `parent_voucher_id`/`reference_type=BACKORDER`; chuyển `FL-R4-V4-02` | Hiển thị liên kết phiếu gốc/bù; không tạo trùng | Dữ liệu `[Hiện có]` (`:334-367`); UI liên kết `[Cần bổ sung: P0/P1]` |
| 5 | V4 báo phần Fail cho V3/V2 (trả NCC/điều chỉnh/đảo) | Ghi chú/lý do; lô Fail không khả dụng | Rõ phần không vào kinh doanh; không tự sửa | `[Cần bổ sung: P1]` ghi chú có cấu trúc/thông báo; P0 chỉ hiển thị trạng thái Fail |

**Hậu điều kiện:** phần Pass vào tồn; Fail không vào `available`; `qc_inspections` có bản ghi; phiếu `POSTED`. **Bàn giao:** Fail + nhập bù → V3/V2; đính kèm P1. **BR:** `BR-R4-V4-06/08/10/14`; `BL-R4-08`; `GAP-R4-03` (RAW); `GAP-R4-06` (BENCH). **Ghi chú:** backend QC đã có; UI chưa nối; đoạn `qc` chưa thấy ghi tồn riêng khu cách ly/rejected cho phần Fail (Chưa kiểm chứng đầy đủ); chưa thấy SoD người nhận ≠ người QC.

### 6.4. `FL-R4-V4-04` — Đặt cất (putaway) hàng đã nhận (P1; chọn bin khi nhận là P0 trong FL-02)

- **Mục tiêu:** đưa hàng đã nhận/QC Pass vào đúng bin/vị trí (hoặc bin mặc định khi kho không bật Bin). **Kích hoạt:** sau `FL-R4-V4-02/03` với kho bật Bin; hoặc danh sách "Chờ cất" (P1). **Tiền điều kiện:** `bin_mode` = SIMPLE/FULL_TREE (kho `NONE` backend tự tạo bin mặc định — `MasterDataService.java:146-148`); bin chưa khóa; `warehouse:read`, `voucher:post`.

| # | Tác nhân → hành động / UI mong đợi | Dữ liệu vào → hệ thống / trạng thái | Phản hồi / lỗi | Phân loại |
| :-- | :--- | :--- | :--- | :--- |
| 1 | (P0 — trong FL-02 bước 4) V4 chọn/quét `bin_id` ngay trên dòng nhận khi kho bật Bin; kho `NONE` dùng bin mặc định | `ReceiveLine.bin_id` → tồn/ledger ghi kèm `bin_id` | Thiếu bin khi bắt buộc cần cảnh báo/chặn theo thiết kế; bin khóa báo lỗi | `[Cần bổ sung: P0]` ô chọn bin trên form nhận; API `bin_id` `[Hiện có]` |
| 2 | (P1) V4 mở "Chờ cất" sau nhận/QC; xem dòng SKU, số lượng, bin gợi ý (mặc định/trống/cuối dùng) + lý do ngắn | Danh sách dòng chờ cất theo kho/tồn; gợi ý bin P1 | Hiển thị rõ bin gợi ý/lý do; không bắt cấu hình phức tạp | `[Cần bổ sung: P1]` (cần API/hành vi chuyển bin; chưa thấy API move bin→bin trong resource đã đọc) |
| 3 | V4 quét mã bin tại kệ (hoặc chọn từ cây Zone/Rack/Bin) và xác nhận | Mã bin → kiểm bin thuộc kho, chưa khóa | Sai bin/khóa bin → lỗi rõ; không ghi đè | `[Cần bổ sung: P1]`; quét bin dùng ô quét chung P0 |
| 4 | Hệ thống ghi nhận hàng đã cất; tồn theo bin cập nhật; nếu bin sai/không tồn tại V4 báo V2 | `stock_balances` theo `(warehouse, bin, sku, lot)` | Thông báo đã cất; không tự tạo bin | Tồn theo bin `[Hiện có]`; P1 lưu lịch sử/ghi chú |

**Hậu điều kiện:** hàng nằm đúng bin; bin khóa không nhận; truy vết nguồn nhận. **Bàn giao:** V2 quản lý cây bin/khóa bin; V3 theo dõi việc chờ cất (P1). **BR:** `BR-R4-V4-07/14/18`; `BL-R4-04/14`; `GAP-R4-08` (RAW); `GAP-R4-14` (BENCH); `Q-R4-06`. **Ghi chú:** `plugin.json` có 4 entity vị trí; `InventoryMasterDataResource` có API zones/racks/bins/freeze (`:95-149`); UI **không có** màn vị trí/bin; form tạo kho hardcode `bin_mode: 'SIMPLE'` (`ts:918`); chưa kiểm chứng có chặn ghi tồn vào bin khóa ở `InventoryPostingService` (chưa đọc toàn bộ) → `GAP-R4-V4-03`.

### 6.5. `FL-R4-V4-05` — Xuất kho: soạn/lấy hàng FEFO/FIFO/Serial, ghi sổ & đóng gói/giao (P0; đóng gói/giao P1)

- **Mục tiêu:** lấy đúng hàng theo FEFO/FIFO/SERIAL, chặn vượt tồn khả dụng, nhập số thực lấy, xác nhận ghi sổ; đóng gói/giao ở mức tối thiểu nếu cần. **Kích hoạt:** thẻ "Chờ soạn/xuất" hoặc danh sách `issues` lọc kho; tạo phiếu nếu được giao. **Tiền điều kiện:** phiếu `DRAFT` → Pick → `READY_TO_DISPATCH` → Post; đủ `available`; `voucher:read`, `voucher:post`; tạo phiếu cần `voucher:manage`.

| # | Tác nhân → hành động / UI mong đợi | Dữ liệu vào → hệ thống / trạng thái | Phản hồi / lỗi | Phân loại |
| :-- | :--- | :--- | :--- | :--- |
| 1 | V4 mở phiếu xuất cần soạn (hoặc tạo phiếu nháp: kho nguồn, dòng SKU, qty, tham chiếu) | `CreateIssueRequest` → `DRAFT`; list lọc kho/trạng thái | Form rõ trường bắt buộc; lỗi field | Tạo phiếu `[Cần bổ sung: P0]` (API `POST /issues` `[Hiện có]`; UI `actions: []`); mở phiếu `[Hiện có]` |
| 2 | V4 xem dòng `sku_code - name`, `qty`/đơn vị, kho nguồn `mã - tên`; chọn chiến lược **FEFO/FIFO/SERIAL** trên URL `?strategy=` | `GET /issues/{id}/lines`; strategy URL sống sau F5/Back | Nhãn chiến lược i18n, mặc định FEFO; nhắc lô hết hạn/QC không PASS bị loại | `[Hiện có]` (BUG-369 lịch sử — kiểm chứng lại) |
| 3 | V4 xem **gợi ý lấy hàng**: SKU, lô, HSD, bin, `available`, lý do; quét SKU/lô/serial/bin để chọn đúng hàng | `GET /issues/{id}/picking-suggestions?strategy=` → server lọc lô `qcStatus=PASS`, chưa hết hạn, sắp theo HSD (FEFO) hoặc id/FIFO; trả gợi ý enrich | Gợi ý rỗng → thông báo không có tồn khả dụng/hết hạn/cách ly; không UUID; quét sai lỗi tại ô | Gợi ý `[Hiện có]` backend; UI thiếu HSD/bin/available/lý do (`html:381-392`) → `[Cần bổ sung: P0]`; quét `[Cần bổ sung: P0]` |
| 4 | V4 nhập `picked_qty` thực lấy từng dòng; chọn `lot_id` (LOT_EXPIRY), `serial_ids` (SERIAL), `bin_id` nếu cần | `PickRequest {lines:[{line_id, picked_qty, lot_id?, serial_ids?, bin_id?}], idempotency_key}` → kiểm `available >= qty`, serial `IN_STOCK` đúng kho, lô chưa hết hạn; cập nhật `actual_qty`; `READY_TO_DISPATCH` | Lỗi `ERR_INSUFFICIENT_AVAILABLE_STOCK` / `ERR_SERIAL_NOT_IN_STOCK` / `ERR_SERIAL_WRONG_WAREHOUSE` / `INV_LOT_EXPIRED` theo dòng; giữ dữ liệu | Backend `pick` `[Hiện có]` (`IssueService.java:217-285`); UI chỉ gửi `line_id` + `picked_qty` (`ts:1004-1026`) → gửi lô/serial/bin `[Cần bổ sung: P0]` |
| 5 | V4 xác nhận **Pick** rồi ở bước 3 xác nhận **Ghi sổ** | `POST /issues/{id}/post` → kiểm `READY_TO_DISPATCH`, kỳ khóa, SoD một số loại phiếu; post `-actual_qty` khỏi tồn, trừ reservation nếu có, serial `ISSUED`, phiếu `POSTED` | Xác nhận trước (số lượng, kho; sai cần đảo bởi vai khác); toast mã phiếu; lỗi `ERR_PERIOD_CLOSED`/`ERR_VOUCHER_INVALID_STATE` | Post `[Hiện có]` backend (`IssueService.java:287-325`), nút Post `[Hiện có]`; xác nhận `[Cần bổ sung: P0]` |
| 6 | V4 xử lý **thiếu hàng**: không đủ available → giảm `picked_qty` lấy một phần hoặc dừng, báo V3 điều phối | Server chặn vượt available; nếu lấy một phần, phần còn lại chưa ghi sổ | Thông báo rõ thiếu bao nhiêu, kho/lô nào; không tự tạo phiếu khác | `[Hiện có]` chặn vượt available; hướng dẫn thiếu `[Cần bổ sung: P0]`; tách phần thiếu/điều phối `[P1]` |
| 7 | (P1) V4 đánh dấu đã đóng gói/giao (số kiện, người nhận, ghi chú) nếu nghiệp vụ yêu cầu | Ghi chú/trạng thái đóng gói; chưa thấy API đóng gói trong resource đã đọc | Ẩn nếu chưa cấu hình; không chặn ghi sổ | `[Cần bổ sung: P1]` — cần Architect chốt dữ liệu/API; `BL-R4-15` |

**Hậu điều kiện:** phiếu `POSTED`; `on_hand`/`available` giảm đúng `actual_qty`; lô/serial/bin ghi nhận; ledger có dòng `ISSUE`; serial `ISSUED`. **Bàn giao:** V3 xử lý thiếu/điều phối nguồn khác; V2 xử lý lô hết hạn/QC hold. **BR:** `BR-R4-V4-06/07/08/09/15/18`; `BL-R4-05/06/15`; `GAP-R4-01/04` (RAW); `GAP-R4-05` (BENCH). **Ghi chú:** `getIssue` không trả lines (BUG-352 lịch sử) — UI gọi `/issues/{id}/lines` (có `issueLines` trong `inventory-api.service.ts:301`); `pick` yêu cầu phiếu `DRAFT`; đóng gói/giao chưa có năng lực backend ngoài tham chiếu → P1/P2, không bịa.

### 6.6. `FL-R4-V4-06` — Chuyển kho 2 bước & ghi nhận thiếu/hỏng/lệch (P0; resolve thuộc V3)

- **Mục tiêu:** xuất chuyển (giảm tồn kho đi, tăng `in_transit` kho đến); kho đích nhận hàng ghi đúng số nhận/thiếu/hỏng + lý do; lệch tạo `TransferDiscrepancy` chuyển V3; chỉ `POSTED` khi đủ hoặc lệch đã resolve. **Kích hoạt:** thẻ "Chờ nhận chuyển" (`IN_TRANSIT`, kho đích) / danh sách `transfers` lọc `direction`/`status`; tạo phiếu nếu được giao. **Tiền điều kiện:** kho đi ≠ kho đến (`INV_SAME_WAREHOUSE_ONE_STEP`); nguồn đủ available; `voucher:read`/`voucher:post`; tạo phiếu `voucher:manage`; resolve cần `voucher:approve` (V3).

| # | Tác nhân → hành động / UI mong đợi | Dữ liệu vào → hệ thống / trạng thái | Phản hồi / lỗi | Phân loại |
| :-- | :--- | :--- | :--- | :--- |
| 1 | V4 mở danh sách phiếu chuyển theo kho/direction; xem band kho đi → kho đến (`mã - tên`), trạng thái, `in_transit_qty` | `GET /transfers?direction=&status=`; band from/to | Hai kho khác nhau rõ; không UUID | List/band `[Hiện có]`; lọc kho picker `[Cần bổ sung: P0]` |
| 2 | (Nếu được giao) V4 lập phiếu chuyển: kho đi, kho đến, dòng SKU + qty + lô/serial nếu có; xác nhận khác kho | `CreateTransferRequest {from_warehouse_id, to_warehouse_id, mode, lines[]}` → server tạo `READY_TO_DISPATCH` | Lỗi cùng kho/kho ngoài phạm vi; form rõ ràng | `[Cần bổ sung: P0]` form tạo (API `[Hiện có]`); `mode` chưa thấy xử lý trong `create` đã đọc → Chưa kiểm chứng 1 bước |
| 3 | V4 bước 1 **Xuất chuyển**: đối chiếu dòng, chọn lô/serial/bin nguồn nếu cần; xác nhận | `DispatchRequest {lines:[{line_id, lot_id?, serial_ids?}], idempotency_key}` → kiểm available, post `TRANSFER_OUT` khỏi kho đi, tăng `in_transit` kho đến, `IN_TRANSIT`; phát outbox `transfer.in_transit` | Xác nhận trước; toast `IN_TRANSIT` kèm kho đi/đến; lỗi thiếu tồn/kỳ khóa | Backend `[Hiện có]` (`TransferService.java:134-166`); UI gửi `lines: []` và thiếu ô lô/serial (`ts:1040-1059`) → `[Cần bổ sung: P0]` |
| 4 | V4 tại kho đích mở phiếu `IN_TRANSIT`, đối chiếu số xuất từng dòng, nhập `received_qty`, `damaged_qty`, `reason_code`/lý do nếu thiếu/hỏng | `ReceiveTransferRequest {lines:[{line_id, received_qty, damaged_qty, reason_code?}], idempotency_key}` → giảm `in_transit`, post `TRANSFER_IN` phần nhận vào kho đích; thiếu → `TransferDiscrepancy OPEN`, `RECEIVED_WITH_DISCREPANCY`; đủ → `POSTED` | **Bắt buộc nhập số thực** (không mặc định nhận đủ khi chưa đối chiếu); cảnh báo lệch trước khi gửi; toast rõ `POSTED` hay `RECEIVED_WITH_DISCREPANCY` | Backend `receive` `[Hiện có]` (`TransferService.java:168-222`); UI gửi `lines: []` → backend hiểu "nhận đủ tất cả" (`:175-181`) = rủi ro che lệch → `[Cần bổ sung: P0]` form nhận/hỏng/lý do |
| 5 | Nếu lệch: V4 thấy phần lệch (xuất/nhận/hỏng/lý do) và trạng thái chờ V3; không có nút resolve cho V4 | Discrepancy `OPEN`; V3 gọi `resolve-discrepancy` với `resolution`, `reason`, chịu SoD (actor ≠ createdBy) | Thông báo đang chờ V3 xử lý; không bấm được resolve nếu thiếu `voucher:approve` | Hiển thị lệch `[Cần bổ sung: P0]`; resolve UI cho V3 `[Cần bổ sung: P1]` (`TransferService.java:224-252`; `TransferResource.java:75-78`) |
| 6 | V3 resolve xong → phiếu `POSTED`, `in_transit=0`; V4 xem lại kết quả/thẻ kho | Server kiểm `in_transit` về 0; cập nhật trạng thái | Danh sách/chi tiết phản ánh đúng; không còn `in_transit` treo | `[Hiện có]` backend; hiển thị kết quả `[Cần bổ sung: P0/P1]` |

**Hậu điều kiện:** `in_transit` kho đích đúng; nhận đủ → `POSTED`; lệch → `RECEIVED_WITH_DISCREPANCY` + discrepancy `OPEN` đến khi V3 resolve; ledger/audit ghi nhận. **Bàn giao:** V3 xử lý lệch; V2 cập nhật master nếu cần. **BR:** `BR-R4-V4-06/07/11/14/15`; `BL-R4-13/14`; `GAP-R4-01/05` (RAW); `GAP-R4-07` (BENCH). **Ghi chú:** UI chưa tạo phiếu chuyển; dispatch backend bỏ qua `req.lines`, dùng dòng phiếu (`:141-159`); `receive(lines: [])` tự nhận đủ (`:175-181`) che mất nhập thiếu/hỏng; `mode` ONE_STEP chưa thấy xử lý; `damaged_qty` lưu trên discrepancy nhưng chưa thấy post riêng cho hàng hỏng (Chưa kiểm chứng toàn bộ).

### 6.7. `FL-R4-V4-07` — Kiểm kê mù: đếm, lưu, đếm lại, gửi rà soát (P0)

- **Mục tiêu:** đếm không thấy `system_qty`/`variance`, nhập/lưu đúng số cho từng dòng (phiên nhiều trang), đếm lại khi cần, gửi rà soát cho V3; không ghi 0 cho dòng chưa đếm; duyệt thuộc vai khác. **Kích hoạt:** thẻ "Đang kiểm kê" (`COUNTING`)/danh sách `stocktakes`; phiên do V3/V2 tạo (hoặc V4 nếu được giao). **Tiền điều kiện:** phiên `COUNTING`; `blind_count` nếu mù; `stocktake:manage`; duyệt cần `voucher:approve` + SoD (không thuộc V4).

| # | Tác nhân → hành động / UI mong đợi | Dữ liệu vào → hệ thống / trạng thái | Phản hồi / lỗi | Phân loại |
| :-- | :--- | :--- | :--- | :--- |
| 1 | V4 mở phiên đang đếm; thấy biểu ngữ **đếm mù** + danh sách dòng (SKU `mã - tên`, vị trí/lô nếu có); **không** thấy `system_qty`/`variance` | `GET /stocktakes/{id}/lines` (`pageThrough` toàn bộ trang — BUG-375 lịch sử đã sửa); server trả `system_qty=null`/`variance=null` khi `blind && COUNTING` | Nhãn mù rõ; dòng nhiều trang phải tải đủ trước khi đếm; 403/404 báo rõ | Tải đủ dòng `[Hiện có]` (`inventory-list-screen.component.ts:789-828`, `StocktakeService.java:139-162`); mù `[Hiện có — giới hạn]`; **kiểm chứng lại** TR mới |
| 2 | V4 tại kệ quét SKU/lô/bin để tìm dòng hoặc chọn dòng; nhập `counted_qty` thực đếm (P1: cộng dồn nhiều lần quét) | Mã quét → lọc/chọn đúng dòng trong phiên; giá trị `counted_qty` | Không tìm thấy dòng → gợi ý; quét sai không ghi đè dòng khác; giữ giá trị đã nhập | Nhập tay theo dòng `[Hiện có]` (`html:427-466`); quét/cộng dồn `[Cần bổ sung: P1]` |
| 3 | V4 bấm **Lưu đếm**: chỉ gửi các dòng **đã nhập/xác nhận** (không tự gửi 0 cho dòng chưa đếm); xác nhận số dòng sẽ lưu | `CountRequest {lines:[{line_id, counted_qty}], idempotency_key}` → `counted_qty`, `recount_count+1`, dòng `RECOUNT` | Hiện code UI gửi **toàn bộ** `detailLines` với `Number(giá trị || 0)` (`ts:1106-1122`) → phải sửa: tách dòng chưa nhập, cảnh báo; toast đã lưu X dòng; lỗi `INV_STOCKTAKE_NOT_COUNTING` | API lưu `[Hiện có]`; hành vi lưu đúng + xác nhận `[Cần bổ sung: P0]` |
| 4 | (P1) V4 chọn dòng lệch/nghi ngờ để **đếm lại**; `recount_count` tăng | `counts` lần nữa cho dòng đó; dòng `RECOUNT` | Hiển thị đã đếm lại bao nhiêu lần; không cho âm | Backend `count` `[Hiện có]` (`StocktakeService.java:171-190`); UI đếm lại `[Cần bổ sung: P1]` |
| 5 | V4 xác nhận xong và **Gửi rà soát** (review) cho V3/Checker | `POST /stocktakes/{id}/review` → `COUNTING → REVIEWING`; khi đó server mới trả `system_qty`/`variance` | Thông báo đã gửi rà soát, ai xử lý tiếp; khóa sửa đếm | Review `[Hiện có]` backend (`:192-206`); UI hiện gate `canApproveVoucher` (`html:481`) lệch `stocktake:manage` → `[Cần bổ sung: P0]` đồng bộ gating |
| 6 | V4 xem kết quả sau duyệt (nếu được phép): phiên `POSTED`, chứng từ `STOCKTAKE_GAIN`/`LOSS` do V3 duyệt; V4 **không** có nút Duyệt | V3 approve (SoD `createdBy ≠ actor`; truyền `threshold_check` nếu dùng ngưỡng) sinh chứng từ; xem `GET /stocktakes/{id}/vouchers` | Thông báo kết quả; 403/SoD rõ | Duyệt/voucher `[Hiện có]` backend; voucher UI `[Cần bổ sung: P1]`; UI hiện không gửi `threshold_check` (`ts:1097-1104`) |

**Hậu điều kiện:** số đếm lưu cho dòng thực đếm; phiên `COUNTING` hoặc `REVIEWING` (chờ duyệt); sau duyệt `POSTED` + gain/loss (V3). **Bàn giao:** V3 rà soát/duyệt; V2 cập nhật dòng nếu phiên thiếu; V4 nhận thông báo kết quả (P1). **BR:** `BR-R4-V4-04/12/14/16`; `BL-R4-09/10/12`; `GAP-R4-06/11` (RAW). **Ghi chú:** tạo phiên chưa có UI (`POST /stocktakes` `InventoryStocktakeResource.java:47-49`), đề xuất thuộc V3/V2; `StocktakeService.start` chụp toàn bộ balance kho (`:120-121`), đoạn đã đọc **chưa thấy áp** `scope_type/binIds/categoryIds/employeeIds` → `GAP-R4-V4-04` (Chưa kiểm chứng toàn bộ); `blindMode` UI đọc `?blind=` (`ts:173-175`) không theo `blind_count` phiên → cần đồng bộ; `pageThrough` dòng là BUG-375 lịch sử — phải kiểm chứng lại.

### 6.8. `FL-R4-V4-08` — Giữ hàng & giải phóng (chỉ khi có `reservation:manage`; P1)

- **Mục tiêu:** khóa tồn cho chứng từ/lệnh nguồn (không tăng/giảm `on_hand`), giải phóng/hủy khi không dùng; bảng tồn phản ánh `reserved`/`available`. **Kích hoạt:** nhiệm vụ giữ hàng từ V3/chứng từ nguồn. **Tiền điều kiện:** `reservation:manage`; đủ tồn khả dụng; serial không bị chặn âm (`INV_SERIAL_RESERVE_BLOCKED`); `hold_expires_at` nếu có.

| # | Tác nhân → hành động / UI mong đợi | Dữ liệu vào → hệ thống / trạng thái | Phản hồi / lỗi | Phân loại |
| :-- | :--- | :--- | :--- | :--- |
| 1 | V4 mở danh sách giữ hàng (màn mới) lọc trạng thái/kho/chứng từ; xem `reservation_no`, kho, chứng từ, tổng giữ, hạn giữ, trạng thái | `GET /reservations?status&reference_type`; `GET /reservations/{id}` | Có màn/list; 0 UUID; ngày giờ chuẩn | `[Cần bổ sung: P1]` UI (API `[Hiện có]`, `InventoryReservationResource.java:36-51`) |
| 2 | (Nếu được giao) V4 tạo giữ cho chứng từ nguồn: kho, dòng SKU/qty/UoM/lô, tham chiếu, hạn giữ | `CreateReservationRequest` → kiểm `available >= qty`, `reserved+`, `available−`, `ACTIVE`, outbox/audit | Lỗi thiếu available/serial; toast mã giữ; `available` giảm đúng | Backend `[Hiện có]` (`ReservationService.java:53+`); UI `[Cần bổ sung: P1]` — nếu V3 lập lệnh, V4 chỉ xem/release (`Q-R4-03`) |
| 3 | V4 giải phóng một phần/toàn bộ với lý do | `ReleaseRequest {qty, reason}` → `reserved−`, `available+`; `ACTIVE → PARTIAL/RELEASED`; **không** insert ledger (theo ADR-S13-004/DES-API §8) | Thông báo số đã trả available; lỗi `INV_RESERVATION_ALREADY_CONSUMED`/`INV_RESERVATION_EXPIRED` | Backend `[Hiện có]` (`:135-161`); UI release + lý do `[Cần bổ sung: P1]` |
| 4 | V4 hủy lệnh giữ (nếu được phép); thấy trạng thái `EXPIRED` nếu scheduler chạy | `CancelRequest {reason}` → `RELEASED`; hook `releaseExpired` có nhưng scheduler chưa nối (`DEV-GUIDE` §5) | Ghi chú rõ "chưa tự động"; V4 vẫn release tay được | Backend `cancel` `[Hiện có]` (`:163-183`); UI `[Cần bổ sung: P1]`; scheduler chưa có (`[P1/P2]` dependency Core) |

**Hậu điều kiện:** `reserved_qty`/`available_qty` đúng; audit `RESERVE`/`RELEASE`; `on_hand` không đổi trừ khi xuất tiêu thụ reservation. **Bàn giao:** V3 theo dõi quá hạn; tiêu thụ tự động trong `post` xuất (`IssueService.post` `reservations.consume` khi `referenceType` chứa `RESERVATION`). **BR:** `BR-R4-V4-06/13/14`; `BL-R4-16`; `GAP-R4-02` (RAW); `GAP-R4-08` (BENCH); `Q-R4-03`. **Ghi chú:** backend đủ API + test concurrency lịch sử (AC-06/07); UI không có màn reservation; ưu tiên P1 theo BENCH GAP-08 (nếu Chủ dự án chọn P0 MVP thì làm list/release tối thiểu).

### 6.9. `FL-R4-V4-09` — Tra cứu tồn kho, thẻ kho & trạng thái phiếu (P0)

- **Mục tiêu:** trả lời nhanh "còn bao nhiêu, ở kho/lô/bin nào, phiếu nào"; không cần giá vốn; lọc bằng picker/quét. **Kích hoạt:** quick action Tra cứu/quét ở landing; tab Tồn kho/Thẻ kho; từ dòng phiếu mở thẻ kho. **Tiền điều kiện:** `stock:read`, `warehouse:read`, `sku:read`; kho trong phạm vi; có dữ liệu tồn/ledger.

| # | Tác nhân → hành động / UI mong đợi | Dữ liệu vào → hệ thống / trạng thái | Phản hồi / lỗi | Phân loại |
| :-- | :--- | :--- | :--- | :--- |
| 1 | V4 quét/nhập mã SKU hoặc mở tab Tồn kho theo kho; lọc bằng picker kho (không gõ UUID) | `?warehouse=<code>&q=<sku>`; `GET /stock-balances` | Kết quả đúng SKU/kho; rỗng → empty state hướng dẫn; 0 UUID | Bảng tồn `[Hiện có]`; picker kho thay text `[Cần bổ sung: P0]` (`inventory-screen-configs.ts:193`); quét `[Cần bổ sung: P0]` |
| 2 | V4 đọc 5 thẻ chỉ số + bảng tồn: `on_hand`, `reserved`, `available`, `in_transit`, `incoming` theo SKU/lô/bin | DTO tồn hiện có; thiếu `cost:view` thì không có `unit_cost`/`stock_value` | Giá trị khớp ledger; ẩn/hiện/đổi thứ tự cột, sắp xếp, lọc, sticky header/footer hoạt động | 5 thẻ + bảng `[Hiện có]` (`inventory-data-view.component.html:84-97`); tab `by-lot/by-serial` `[Hiện có — giới hạn]` (backend chưa dùng `view`) |
| 3 | V4 mở **Thẻ kho** từ context menu dòng tồn hoặc tab; chọn SKU/kho, từ ngày đến ngày | Chuyển `/stock-card` với filter; `GET /stock-card?sku_id&warehouse_id&from&to` | Dòng biến động có ngày `dd/MM/yyyy HH:mm`, loại giao dịch, số phiếu, delta, số trước/sau; lọc ngày bằng date picker | Thẻ kho `[Hiện có]`; filter text `sku_id/warehouse_id/from/to` (`:330-334`) → `[Cần bổ sung: P0]` picker/date picker |
| 4 | V4 kiểm tra trạng thái phiếu liên quan (nhập/xuất/chuyển/kiểm kê) theo kho và mở chi tiết | List lọc trạng thái/loại; nhấp dòng mở drawer | Nhãn trạng thái tiếng Việt có dấu, không nhãn kỹ thuật thô; không UUID | `[Hiện có]` list/drawer 4 loại phiếu; lọc kho text ở receipts/stocktakes → `[Cần bổ sung: P0]` picker |
| 5 | Nếu V4 không có quyền xem hoặc dữ liệu trống | 403/empty có lý do; không lộ dữ liệu ngoài scope | Thông báo rõ + hướng dẫn, không raw key/crash | `[Hiện có — giới hạn]`; thông điệp hướng dẫn `[Cần bổ sung: P1]` |

**Hậu điều kiện:** không ghi dữ liệu; URL giữ bộ lọc/trang/sắp xếp/cột. **Bàn giao:** thông tin cho V4 tự xử lý; phát hiện lệch tồn bất thường → báo V3/V2, không tự điều chỉnh. **BR:** `BR-R4-V4-01/02/16`; `BL-R4-17/19`; `GAP-R4-11` (RAW); `GAP-R4-04` (BENCH). **Ghi chú:** `ReportService` bỏ qua `view`, `near_expiry` hardcode 7 ngày (theo RAW §2.3/§3.4 — Đã đọc gián tiếp qua RAW, chưa tự đọc ReportService); export UI chưa tải file (ưu tiên thấp cho V4).

### 6.10. `FL-R4-V4-E1` — Ngoại lệ: hàng hỏng/sai lô/sai bin/thiếu số lượng — ghi nhận, không tự sửa, báo quản lý (P0 ghi nhận; P1 bằng chứng/thông báo)

- **Mục tiêu:** mọi bất thường có lý do rõ; V4 bị chặn nếu ghi sổ sai; V3/V2 đủ thông tin quyết định điều chỉnh/đảo/khóa bin/QC hold; không có đường tắt tự sửa. **Kích hoạt:** khi nhận/chuyển/nhặt/quét phát hiện số thực khác dự kiến, hàng vỡ, sai lô/HSD, serial sai kho, sai bin/bin khóa, quét không khớp. **Tiền điều kiện:** V4 đang trong luồng nhận/xuất/chuyển/kiểm kê; không có quyền đảo/điều chỉnh/approve.

| # | Tác nhân → hành động / UI mong đợi | Dữ liệu vào → hệ thống / trạng thái | Phản hồi / lỗi | Phân loại |
| :-- | :--- | :--- | :--- | :--- |
| 1 | V4 phát hiện bất thường tại hiện trường; mở ghi chú/lý do gắn dòng hoặc khu vực thao tác (không chặn ghi số thực) | Dòng/chứng từ đang mở; số thực tế | Nút/ghi chú "Báo sự cố" gần dòng thao tác, không chặn việc ghi nhận đúng | Nút/ghi chú `[Cần bổ sung: P0]`; form sự cố có cấu trúc `[P1]` |
| 2 | V4 ghi số thực đúng: nhận thiếu `actual_qty`; chuyển `received_qty`/`damaged_qty` + `reason_code`; QC `fail_qty`; chọn lý do (danh mục hoặc lý do tự do có kiểm soát) | Trường số lượng + lý do trong request tương ứng; server kiểm quy tắc truy xuất/serial/tồn khả dụng; từ chối ghi sổ sai | Cố vượt available/serial sai/lô hết hạn → lỗi chặn rõ (`ERR_...`); không cho bỏ qua cảnh báo; giữ dữ liệu | Chặn backend `[Hiện có]`; ô lý do/damaged/reason_code + lỗi theo trường `[Cần bổ sung: P0]` |
| 3 | V4 không có nút sửa/xóa/đảo/duyệt; muốn sửa sau ghi sổ → báo V3 đảo/điều chỉnh có lý do | Không có action cho V4; API cần `voucher:approve`; V3 dùng reverse/điều chỉnh | UI giải thích "cần quản lý vận hành xử lý"; không mở modal, không ẩn mờ gây hiểu nhầm | Backend reverse/approve `[Hiện có]`; ẩn nút + thông điệp `[Cần bổ sung: P0]` |
| 4 | V4 báo V3 qua ghi chú trên phiếu/thông báo; chụp ảnh/tài liệu nếu cần (P1) | Ghi chú gắn phiếu/dòng; nếu P1 phát thông báo qua `in-app-notification` (AC-16 Not Run) | Xác nhận đã ghi nhận; người nhận + trạng thái chờ (P1); không bịa kênh đã có | Lưu ghi chú/lý do + hiển thị chi tiết `[Cần bổ sung: P0]`; thông báo/đính kèm `[Cần bổ sung: P1]` |
| 5 | V4 tiếp tục dòng/phiếu hợp lệ khác hoặc dừng chờ V3 quyết định | Trạng thái phiếu phản ánh đúng (`RECEIVED_WITH_DISCREPANCY`, `POSTED` phần Pass, kiểm kê đã lưu) | Biết việc gì còn chờ ai; không kẹt cả ca | Hướng dẫn trạng thái/CTA `[Cần bổ sung: P0/P1]` |

**Hậu điều kiện:** lý do/bất thường gắn chứng từ/kiểm kê (P0) hoặc có bản ghi/thông báo (P1); không thay đổi sổ cái trái quyền; V3/V2 có thông tin xử lý. **Bàn giao:** V3 điều chỉnh/đảo/trả NCC/xử lý lệch; V2 sửa danh mục (bin/lô/QC hold); V1 xử lý quyền. **BR:** `BR-R4-V4-04/05/14/15`; `BL-R4-11/12/19`; `GAP-R4-07/10/15` (RAW). **Ghi chú:** chưa có UI đảo/điều chỉnh/ghi chú sự cố; backend có `reverse`, `qc`, `resolve-discrepancy`, `reason` ở release/cancel/unlock; `reason_code` transfer có trong DTO nhưng UI gửi `lines: []` nên không nhập được; thông báo `in-app-notification`/workflow (AC-16/17/21) đang Not Run/P1.

### 6.11. `FL-R4-V4-E2` — Quét lỗi / thao tác bị chặn (quyền, trạng thái, kỳ khóa) (P0)

- **Mục tiêu:** mọi lỗi quét/nghiệp vụ phản hồi tức thời, đúng tiếng Việt, nêu trường/lý do và bước tiếp theo; không mất dữ liệu đã nhập; không lộ UUID/mã thô; không tạo đường vòng. **Kích hoạt:** quét rỗng/sai/không khớp dòng; chọn kho ngoài phạm vi; thiếu quyền; phiếu đổi trạng thái; kỳ khóa; lỗi mạng. **Tiền điều kiện:** đang ở luồng có quét/nhập hoặc gửi mutation.

| # | Tác nhân → hành động / UI mong đợi | Dữ liệu vào → hệ thống / trạng thái | Phản hồi / lỗi | Phân loại |
| :-- | :--- | :--- | :--- | :--- |
| 1 | V4 quét chuỗi không hợp lệ/không khớp dữ liệu đang chờ (SKU lạ, serial sai kho, lô hết hạn, bin khóa) | Client kiểm cơ bản (rỗng/độ dài) → server trả `INV_SKU_NOT_FOUND`, `ERR_SERIAL_WRONG_WAREHOUSE`, `INV_LOT_EXPIRED`... | Lỗi **tại ô quét/ngay dòng** bằng key i18n theo `code` + tham số an toàn (không UUID); focus lại ô quét; giữ dữ liệu dòng khác; không tự xóa form | Toast `[Hiện có]` (`inventory-list-screen.component.ts:1131-1138`); lỗi theo trường/inline `[Cần bổ sung: P0]` |
| 2 | V4 bấm thao tác khi thiếu quyền (nút ẩn/disable + tooltip lý do; gọi API vẫn bị chặn) | Server 403 `INV_FORBIDDEN`/`SOD_VIOLATION`; UI gating bằng `PLUGIN_PERMISSION_CHECKER` | Nút disable + tooltip `COMMON_PERMISSION_REQUIRED` hoặc lý do cụ thể; 403 hiển thị rõ ai cần xử lý; không treo | Gating một phần `[Hiện có]`; đồng bộ `voucher:post`/`reservation:manage`/`stocktake:manage` `[Cần bổ sung: P0]` |
| 3 | V4 thao tác phiếu đã bị người khác đổi trạng thái/đã khóa kỳ | Server 409 `ERR_VOUCHER_INVALID_STATE`/`INV_STOCKTAKE_NOT_COUNTING` hoặc 422 `ERR_PERIOD_CLOSED`/`ERR_VOUCHER_IMMUTABLE` | Thông báo tiếng Việt nêu trạng thái hiện tại & việc cần làm (tải lại/làm việc khác/báo V3); tự tải lại danh sách; giữ bản nháp | Backend + toast `[Hiện có]`; thông điệp hành động + giữ dữ liệu `[Cần bổ sung: P0]` |
| 4 | V4 gửi trùng/lặp khi mạng chậm | Idempotency key (đề xuất không sinh UUID ngẫu nhiên client — `BR-R4-V4-17`); disable nút trong lúc gọi | Ngăn double-submit, không tạo 2 lần ghi sổ | Backend nhận `idempotency_key` `[Hiện có]`; cách sinh key do Architect/Dev quyết (AC-33) |
| 5 | V4 gặp lỗi mạng/5xx | Không ghi nhận thành công giả; báo lỗi và cho thử lại | Giữ dữ liệu; nút thử lại; hướng dẫn báo V3/V1 nếu kéo dài; không `console.error` do app | Xử lý lỗi form/network `[Cần bổ sung: P0]`; toast `[Hiện có]` |

**Hậu điều kiện:** người dùng hiểu lỗi, không mất dữ liệu; hệ thống không ghi dữ liệu sai/nửa vời. **Bàn giao:** lỗi quyền → V1; lỗi danh mục → V2; lỗi trạng thái/lệch → V3. **BR:** `BR-R4-V4-02/03/15/16/18`; `BL-R4-12/18`; `GAP-R4-18/19` (RAW). **Ghi chú:** `showError` chỉ map `code` → toast (`ts:1131-1138`), chưa dùng `errors[].field`; lỗi backend có `code` UPPER_SNAKE_CASE theo DES-API §6; không suy diễn thêm mã lỗi mới.

### 6.12. `FL-R4-V4-E3` — Mất kết nối/offline tại hiện trường (P2 — không cam kết Rework 4)

- **Mục tiêu (đề xuất P2):** không mất số đã nhập/đã đếm khi mạng chập chờn; thử lại được; **không** thêm hạ tầng nặng (không Kafka/MongoDB/MinIO/sync server phức tạp). **Bước đề xuất:** (1) phát hiện lỗi mạng → thông báo không chặn, đánh dấu "chưa gửi"; (2) lưu tạm cục bộ trình duyệt (localStorage/IndexedDB tối giản) cho bản nháp đang mở kèm ngữ cảnh phiếu/kho; (3) có mạng → V4 bấm gửi lại, không tự ghi sổ khi chưa xác nhận; (4) xung đột trạng thái → theo `FL-R4-V4-E2`. **Phân loại:** `[Cần bổ sung: P2]`; rủi ro dữ liệu local/khóa nhiều thiết bị, cần Architect quyết có làm trong Rework 4 hay backlog; không được dùng làm lý do trì hoãn P0.

### 6.13. Đối chiếu item mở liên quan V4 (không đổi trạng thái)

`BUG-373..376` (Verified/Done lịch sử: context menu mobile, vùng cuộn, kiểm kê >1 trang BUG-375, nút drawer — phải kiểm chứng lại trong TR mới); `BUG-377` (Medium Deferred, Core/shared C1); `TASK-679` (High Open — QA retest TR mới); `BUG-384/385/688` (Medium Open — footer/action row/Back-Forward drawer); `TASK-671..675` (Medium Open — pagination totalId, submenu 10 màn, picker kho/SKU/user, lô/HSD/serial, min-max/safety); `TASK-684/686/687` (Open — SharpButton ariaLabel, manifest children, section-nav itemId); `TASK-666`, `TASK-673`, `TASK-683`, `TASK-685` (Blocked — môi trường, Core menu, catalog contract, IAM user-directory); `FEAT-76` + `TASK-676..678` (Blocked — kho lạnh/shelf-life, **không mở**); `REFACTOR-13` (In Review); `TASK-665` (mâu thuẫn file To Do vs lịch sử Done — PM đối soát).

---

## 7. Trạng thái và chuyển trạng thái liên quan V4

Nguồn: enum trong `inventory.enum.ts` (13 enum mirror Java `api/`); hành vi theo service đã đọc. Trạng thái chưa thấy gán trong code đọc được ghi `Chưa kiểm chứng`.

| Đối tượng | Hiện tại → kế tiếp | Hành động | Ai được làm | UI V4 cần hiển thị / thông báo |
| :--- | :--- | :--- | :--- | :--- |
| Phiếu nhập | `DRAFT → READY_TO_RECEIVE` | `submit` | `voucher:manage` (V4 nếu được giao / V2 / V3) | Nhãn tiếng Việt; nút Submit khi DRAFT; lỗi `ERR_VOUCHER_INVALID_STATE` |
| Phiếu nhập | `READY_TO_RECEIVE → IN_QC` | `receive` khi kho `require_qc` + SKU `LOT_EXPIRY` | `voucher:post` (V4) | Nhãn "Chờ kiểm định"; không vào khả dụng; lô `PENDING`; thông báo phần chờ QC |
| Phiếu nhập | `READY_TO_RECEIVE → POSTED` (+ backorder `DRAFT` nếu thiếu) | `receive` không QC / `COMPLETE_SHORT` / `BACKORDER` | `voucher:post` (V4) | Toast `POSTED` + số thực nhận; phần thiếu + mã nhập bù; lỗi field |
| Phiếu nhập | `IN_QC → POSTED` | QC `pass_qty`/`fail_qty` (tổng = actual) | `voucher:post` (V4/QC) | Pass vào tồn; Fail giữ riêng/lô `FAIL`; lỗi `INV_QC_SUM_MISMATCH` |
| Phiếu nhập | `PARTIAL_POSTED` | Nhận nhiều đợt | **Chưa thấy nơi set** trong `ReceiptService` đã đọc (chỉ chấp nhận) | Không hiển thị như "đã có"; chờ Architect xác nhận (`Q-R4-V4-03`) |
| Phiếu xuất | `DRAFT → READY_TO_DISPATCH` | `pick` (đủ available, lô/serial hợp lệ) | `voucher:post` (V4) | Gợi ý lô/HSD/bin; lỗi thiếu tồn/serial/lô hết hạn; "Sẵn sàng giao" |
| Phiếu xuất | `READY_TO_DISPATCH → POSTED` | `post` (trừ tồn; SoD `DISPOSAL_OUT`/`OPENING_BALANCE`) | `voucher:post` (V4) | Xác nhận trước; toast `POSTED`; tồn giảm; serial `ISSUED`; lỗi `ERR_PERIOD_CLOSED`/SoD |
| Phiếu chuyển | `READY_TO_DISPATCH → IN_TRANSIT` | `dispatch` (giảm tồn kho đi, tăng `in_transit` kho đến) | `voucher:post` (V4) | Xác nhận; toast `IN_TRANSIT`, 2 kho `mã - tên`; lỗi thiếu tồn |
| Phiếu chuyển | `IN_TRANSIT → POSTED` | `receive` đủ | `voucher:post` (V4) | Toast `POSTED`; `in_transit` về 0 |
| Phiếu chuyển | `IN_TRANSIT → RECEIVED_WITH_DISCREPANCY → POSTED` | `receive` thiếu/hỏng tạo `TransferDiscrepancy OPEN`; `resolve-discrepancy` | receive: V4; resolve: `voucher:approve` + SoD (V3) | Rõ phần lệch/lý do; V4 không có nút resolve; thông báo chờ V3; `POSTED` sau resolve |
| Phiếu chuyển | `mode=ONE_STEP` (cùng kho) | Bin-to-bin | `voucher:post` | **Chưa thấy xử lý `mode`** trong `create` đã đọc; không tuyên bố đã có |
| Kiểm kê | `DRAFT → COUNTING` | `start` (chụp tồn) | `stocktake:manage` (V4 nếu được cấp / V3 / V2) | Nút Bắt đầu; hiện danh sách dòng; lỗi trạng thái |
| Kiểm kê | `COUNTING → RECOUNT` (dòng) | `counts` lưu đếm/đếm lại | `stocktake:manage` (V4) | Nhãn mù; chỉ gửi dòng đã đếm; toast đã lưu; lỗi `INV_STOCKTAKE_NOT_COUNTING` |
| Kiểm kê | `COUNTING → REVIEWING` | `review` | `stocktake:manage` theo API (UI hiện gate `voucher:approve` — cần đồng bộ) | Toast đã gửi rà soát; khóa sửa đếm; bắt đầu lộ `system_qty`/`variance` |
| Kiểm kê | `REVIEWING → POSTED` | `approve` (kèm `threshold_check` nếu bật) | `voucher:approve` + SoD (V3/Checker, **không** V4) | V4 thấy "Chờ duyệt"/"Đã cân bằng"; không nút Duyệt; sinh `STOCKTAKE_GAIN/LOSS` |
| Giữ hàng | `ACTIVE → PARTIAL/RELEASED/EXPIRED/CONSUMED` | `release`/`cancel`/expire hook/`consume` khi xuất | `reservation:manage` (V4 nếu được cấp); consume tự động khi post xuất | `reserved`/`available` đổi; trạng thái + lý do; cảnh báo quá hạn (P1) |
| Lô / Serial | Lô `PENDING → PASS/FAIL` (và `BLOCKED/EXPIRED`); Serial `IN_STOCK → ISSUED` | QC; `qc-hold` (V2); post xuất đánh `ISSUED` | QC/post: `voucher:post` (V4); hold: `sku:manage` (V2) | Hiển thị `qcStatus` i18n; lô không PASS/hết hạn không gợi ý xuất; serial sai kho không hợp lệ |
| Kỳ kho | Mở/đóng (`PeriodLock`) | Khóa/mở khóa | `period:manage` (V1/V2/V3) | V4 chỉ nhận `ERR_PERIOD_CLOSED` khi ghi sổ; không nút khóa/mở |
| Tồn 5 chỉ số | `on_hand`, `reserved`, `available`, `in_transit`, `incoming` | Mọi ghi sổ/giữ/release/receive/dispatch/approve | Theo quyền từng thao tác | Bảng/5 thẻ cập nhật sau thao tác; V4 không thay đổi trực tiếp ngoài chứng từ |
| Đảo phiếu/điều chỉnh | `POSTED → REVERSED` + phiếu `REVERSAL` | `reverse` có lý do, check kỳ/lịch sử/SoD | `voucher:approve` + SoD (V3/V1) | V4 không thấy nút; chỉ thấy trạng thái `REVERSED` và lý do nếu được hiển thị |
| Trạng thái không dùng cho V4 | `PENDING_APPROVAL`, `REJECTED`, `PENDING_APPROVAL` (kiểm kê), `CANCELLED` (voucher) | Workflow/đảo | P1/Not Run; `voucher:approve` | Không giả định luồng chưa có code; nếu backend trả về thì hiển thị nhãn i18n |

---

## 8. KPI, cảnh báo và công việc V4 cần theo dõi

| Việc / chỉ số | Ý nghĩa với V4 | Nguồn hiện có / giới hạn | Ưu tiên |
| :--- | :--- | :--- | :--- |
| Hàng đợi việc của tôi | Biết ngay việc còn treo trong ca | Ghép từ API list `receipts?status=READY_TO_RECEIVE/IN_QC`, `issues?status=DRAFT/READY_TO_DISPATCH`, `transfers?direction=incoming&status=IN_TRANSIT`, `stocktakes?status=COUNTING` lọc theo kho (Đã kiểm chứng endpoint có filter; chưa có UI landing) | **P0** |
| Tồn khả dụng theo SKU/lô/bin | Trước khi pick/giữ, tránh vượt tồn | `stock-balances` 5 chỉ số `[Hiện có]`; lọc kho còn text | **P0** |
| Tiến độ đếm trong đợt (đã đếm/chưa đếm) | Biết còn bao nhiêu dòng kiểm kê | `stocktakes/{id}/lines` + `counted_qty`; hiện UI lưu mặc định 0 nên phải sửa trước khi số tin được | **P0** (sau khi sửa lưu dòng) |
| Tồn dưới Min (`below_min`) | Nhắc thiếu hàng | Toggle lọc + 5 thẻ `[Hiện có]`; outbox `low_stock`; notification `AC-16` Not Run | P1 (chính cho V2/V3; V4 thấy nhắc) |
| Hàng cận hạn (`near_expiry`) | Tránh xuất/để quên hàng hết hạn | Filter `near_expiry` `[Hiện có]`; `ReportService` hardcode 7 ngày theo RAW §3.4; cấu hình nâng cao thuộc `FEAT-76` Blocked — **không mở** | P1 (chỉ hiển thị theo dữ liệu hiện có, ghi rõ ngưỡng cố định) |
| Chuyển kho quá thời gian đi đường (`staleTransitDays`) | Hàng đi đường treo cần nhắc | Outbox `inventory.transit_stale` + config `staleTransitDays`; chưa có UI/notification (`AC-16`) | P1 |
| Chênh lệch chuyển kho chờ V3; phiếu nhập bù chờ nhận | Biết việc mình đã báo đang chờ ai | `transfers?status=RECEIVED_WITH_DISCREPANCY` + `TransferDiscrepancy OPEN`; phiếu `BACKORDER` nối `parent_voucher_id` | P1 |
| Lệnh giữ hàng sắp hết hạn/quá hạn | Tránh giữ chỗ ảo | `reservations` (`hold_expires_at`); scheduler chưa wired (`DEV-GUIDE` §5) | P1 |

**Nguyên tắc hiển thị:** thẻ số ngắn + icon ngữ nghĩa + tooltip giải thích (không banner/subtitle dài, `ui_ux_standards.md` Mục 6); ẩn/disable theo quyền; giá trị 0 hiển thị rõ; cảnh báo phải dẫn tới hành động (mở danh sách đã lọc/phiếu đúng bước); tiếng Việt có dấu, ngày `dd/MM/yyyy HH:mm`; không UUID/enum thô; không bịa chỉ số năng suất/dự báo (ngoài scope BENCH BL-17/20).

---

## 9. Yêu cầu Desktop (`1440×1000`), Mobile (`390×844`) và hành vi chung

### 9.1. Hành vi theo luồng trên hai chế độ

| Luồng | Desktop `1440×1000` | Mobile `390×844` (một tay tại hiện trường) | Touch / cuộn / safe-area |
| :--- | :--- | :--- | :--- |
| `FL-R4-V4-01` | Landing 2 cột: hàng đợi + quick actions; ô quét focus; thẻ dữ liệu | 1 cột: ô quét to trên cùng, thẻ việc xếp dọc, quick actions 2 cột nút; không tràn ngang | Nút `>=40px`; ô quét/quick action thuộc vùng plugin, không đè topbar Core; safe-area top/bottom |
| `FL-R4-V4-02/03` | Drawer phải (hiện `max-w-xl`), stepper 1-2-3; dòng nhập lô/HSD/serial/bin cùng hàng; tab/Enter qua dòng; khối QC pass/fail | Drawer gần toàn màn hình; mỗi dòng là khối xếp dọc (SKU, dự kiến, thực nhận, lô/HSD, serial, bin); nút bước ở thanh dưới cố định; nút đóng luôn chạm được | Danh sách cuộn trong drawer; bàn phím số cho số lượng; chống double-tap; footer drawer không bị che |
| `FL-R4-V4-04` (P1) | Chọn bin từ combobox/cây; gợi ý bin rõ | Quét bin hoặc chọn danh sách gần; xác nhận 1 chạm; hiển thị bin hiện tại/dự kiến | Nút xác nhận cố định dưới; feedback rung/âm thanh P2 |
| `FL-R4-V4-05` | Drawer gợi ý đủ cột lô/HSD/bin/available; chọn chiến lược; chọn dòng; xác nhận 2 bước | Chọn chiến lược + dòng; quét SKU/lô/serial/bin; nhập thực lấy; Pick rồi Ghi sổ ở thanh cố định; xác nhận rõ ràng | Bảng cuộn ngang trong vùng bảng; không tràn toàn trang; nút `>=40px` |
| `FL-R4-V4-06` | Band kho đi → kho đến; bảng dòng nhận (xuất/nhận/hỏng/lý do); trạng thái lệch rõ | Hai band gọn `mã - tên`; dòng dạng thẻ; nhập nhận/hỏng/lý do; nút gửi kết quả nhận cố định; không nút resolve | Nút `>=40px`; cuộn trong drawer |
| `FL-R4-V4-07` | Danh sách nhiều trang; ô đếm từng dòng; vị trí/lô; Lưu đếm; Gửi rà soát | Dòng dạng thẻ, ô đếm số lớn, nút Lưu đếm cố định; hiện đã đếm bao nhiêu/tổng; ẩn hoàn toàn số hệ thống | Không hiện `system_qty`/`variance`; `>=40px`; giữ vị trí cuộn sau lưu (P1) |
| `FL-R4-V4-08` (P1) | Bảng reservation lọc trạng thái + drawer chi tiết/giải phóng | Danh sách thẻ; nút giải phóng/hủy `>=40px`; nhập lý do ngắn | Chỉ hiện theo quyền |
| `FL-R4-V4-09` | Bảng tồn 5 thẻ + bảng sticky; lọc picker; thẻ kho lọc ngày | Tìm bằng quét/gõ; 5 thẻ 2 cột; bảng cuộn ngang trong khung, header/footer cố định | Sticky header/footer; `overflow=0`; footer cụm `app-pagination` |
| `FL-R4-V4-E1/E2` | Ghi chú/lý do cạnh dòng; lỗi theo trường + toast góc trên phải (không chặn footer); inline trong drawer | Lỗi dưới ô nhập/quét; toast rút gọn trong drawer; nút thử lại/đóng; nút ghi nhận sự cố dễ chạm | Focus lại ô quét; `role=alert`; không tự xóa form; không modal |

### 9.2. Quy tắc chung bắt buộc (theo `ui_ux_standards.md`, `AGENTS.md`, `DES-UI-S13-001` 0.6/0.7)

1. **`UXP-R4-V4-01` Task-first & route-driven state:** từ landing tới việc ≤2 chạm; mỗi bước một nhóm hành động chính; `?drawer=`, `?id=`, `?step=`, `?warehouse=`, `?strategy=`, `?blind=` (cần đồng bộ theo phiên), filter/sort/page/size/columns đều lên URL, sống sau F5/Back/Forward; không giữ trạng thái điều hướng thuần `signal()` cục bộ.
2. **`UXP-R4-V4-02` Anti-modal & Drawer:** chỉ drawer/route, không modal popup; xác nhận thao tác nguy hiểm (ghi sổ, duyệt) bằng bước xác nhận trong drawer/route; `[drawer-footer]` chỉ chứa lớp bố cục `flex items-center gap-2`, **cấm** gán `bg-surface`/`bg-*`/`border-t`/`p-*` (NGHIÊM CẤM #26); drawer lồng audit/lineage chỉ khi có quyền.
3. **`UXP-R4-V4-03` Touch & mobile:** nút/ô/option plugin-owned `>=40px`; thanh hành động chính cố định trong drawer; `env(safe-area-inset-*)` cho toast/footer/drawer; `overflow=0`; bảng cuộn ngang trong vùng bảng; ưu tiên ô số/ô quét thay gõ tay; tránh bàn phím ảo che nút (scroll/focus).
4. **`UXP-R4-V4-04` Quét mã:** P0 ô nhập keyboard-wedge nổi bật ở landing và trong nhập/pick/chuyển/kiểm kê; nguồn mã: `sku_code`/`barcode`/`lot_no`/`serial_no`/mã bin — `barcode` có trong `SkuUomRequest` (`InventoryRequestDtos.java:37-38`) nhưng **chưa thấy cột/ô nhập barcode trên UI hiện tại** → Architect xác nhận nguồn trước khi chốt selector (`Q-R4-V4-05`). P1 camera/QR (không thêm thư viện thứ 3); P2 offline. Hành vi: focus sẵn, so khớp, báo đúng/sai rõ, không dùng chuỗi tự do làm khóa ghi dữ liệu.
5. **`UXP-R4-V4-05` Data view/table:** header/footer cố định, chỉ cuộn nội dung; lọc/sắp xếp/ẩn-hiện/đổi thứ tự cột/số dòng/trang/cột action/context menu chuột phải đầy đủ; mobile có nút hành động `>=40px` thay chuột phải; click dòng mở chi tiết, tác vụ phụ vào 3 chấm/context menu (AC-32, DES-UI 0.7 §15.4); lọc kho/SKU dùng picker, ngày dùng date picker; không nhận UUID gõ tay.
6. **`UXP-R4-V4-06` i18n / Zero-Emoji / định dạng:** 100% nhãn/nút/placeholder/tooltip/aria-label/trạng thái enum qua i18n `vi`/`en` parity; tiếng Việt có dấu; ngày `dd/MM/yyyy HH:mm` (không ISO raw); 0 emoji; icon SVG độc lập (`app-icon`); không UUID thô; key mới cho inbox/scan/QC/ngoại lệ cần bổ sung đồng bộ 4 file i18n khi triển khai (tên key chi tiết để Architect/Dev chốt).
7. **`UXP-R4-V4-07` Stable ID & accessibility:** root màn `inventory-<screen>-root`/`-screen`; phần tử `inventory-<screen>-<element>[-<key>]` theo khóa nghiệp vụ, không index/random; giữ ID hiện có QA đang dùng (`inventory-toast-*`, `inventory-<prefix>-stepper`, `-warehouse-context`, `-sku-picker-<lineId>`, `-row-*`); ID mới landing/quét/QC/ngoại lệ do `DES-UI-S13-002` chốt (gợi ý tên, không phải contract); QA chọn bằng `#id`. Nút icon-only có `aria-label` (shared `SharpButton` cần `ariaLabel` — `TASK-684` Open, cần đối soát); label gắn `for`/`id`; `role=status/alert`; bàn phím cho picker/stepper/context menu (Esc/Enter/Arrow); tương phản token; trạng thái không chỉ dựa vào màu.
8. **`UXP-R4-V4-08` Feedback/validation:** skeleton loading; empty state có CTA; lỗi theo trường từ `errors[]` + toast `inventory.error.<CODE>` (không chặn footer, inline trong drawer); giữ dữ liệu đã nhập khi lỗi; toast success 3500ms/warning 5000ms/error 6000ms như hiện có; xác nhận trước ghi sổ/duyệt (P0).
9. **`UXP-R4-V4-09` Giới hạn kiểm chứng:** Dual-Mode `1440×1000` + `390×844`; 0 `console.error` do app; 0 overflow; 0 emoji/raw key; không `.spec.ts`; backend test PostgreSQL/Redis thật; không H2; không thêm dịch vụ nặng; không đưa ảnh chức năng rời rạc làm bằng chứng.

---

## 10. Đau điểm UX/UI hiện tại của V4 và yêu cầu cải thiện (file:line)

> "Hiện tại" dẫn code đã đọc (Đã kiểm chứng code; hiển thị thực tế cần QA xác nhận lại, không kế thừa Pass cũ). "Shared/Core" chỉ phụ thuộc ngoài `plugins/inventory` để PM tách đề xuất, không tự nhận vào scope.

| # | Hiện tại (`file:line`) | Mong muốn cho V4 | Ưu tiên | Shared/Core |
| :-- | :--- | :--- | :--- | :--- |
| 1 | Mặc định `/stock`, 10 tab chung, không inbox/quick action/ô quét (`inventory-plugin-shell.component.ts:14,29-40,73-84`) | Landing "Việc của tôi" + quick actions + ô quét; ẩn theo quyền | P0 | Không (shell plugin); notification/menu Core nếu dùng là P1 |
| 2 | Không tạo phiếu: `receipts/issues/transfers/stocktakes` có `actions: []` (`inventory-screen-configs.ts:232,260,287,310`), `onToolbarAction` không có nhánh tạo (`ts:588-636`), dù API `POST` tồn tại | Form tạo nháp trong drawer/route nếu được giao quyền (chờ `Q-R4-V4-01`); xong submit/mở bước 1; nếu không được lập thì ẩn + tooltip lý do | P0 (form) | Không (API/plugin hiện có) |
| 3 | Nhập kho thiếu lô/HSD/serial/bin: `submitReceipt` chỉ gửi `line_id` + `actual_qty` (`ts:985-1002`), HTML chỉ ô `actual_qty` (`html:271-301`), DTO có `lotNo/expiryDate/serialIds/binId` (`InventoryRequestDtos.java:73-76`) | Ô/quét lô, HSD, serial, bin theo `tracking_mode`/`bin_mode`; validate bắt buộc; lỗi theo trường | P0 | Không (payload hiện có) |
| 4 | Không có UI QC: backend `POST /receipts/{id}/qc` (`InventoryReceiptResource.java:92-95`; `ReceiptService.java:272-324`) nhưng UI không có khối QC/thẻ chờ QC | Danh sách "Chờ QC"; form Pass/Fail từng dòng (tổng = actual); Pass vào tồn, Fail giữ riêng; hiển thị lô `PENDING/PASS/FAIL` | P0 | Attachments/inspector picker P1 — `TASK-685` Blocked (Core/IAM) |
| 5 | Xuất kho thiếu chọn lô/serial/bin & quét: `submitPick` chỉ gửi `line_id` + `picked_qty` (`ts:1004-1026`); gợi ý UI chỉ hiện `sku_code/name/lot_no/qty` (`html:381-392`), thiếu HSD/bin/available/lý do | Hiển thị đủ gợi ý; chọn/quét lô/serial/bin; gửi `lot_id/serial_ids/bin_id`; chặn quét sai/hết hạn; 0 UUID | P0 | Không (plugin); nguồn `barcode` chờ Architect |
| 6 | Chuyển kho che lệch: `receiveTransfer` gửi `lines: []` (`ts:1066-1071`), backend hiểu "nhận đủ tất cả" (`TransferService.java:175-181`); dispatch gửi `lines: []` (`ts:1052-1054`); không UI nhập nhận/hỏng/lý do, không hiển thị discrepancy | Nhập số nhận/hỏng/lý do từng dòng; hiển thị rõ trạng thái lệch/chờ V3; không mặc định nhận đủ; V4 không thấy nút resolve | P0 | Không (API hiện có); resolve UI P1 cho V3 |
| 7 | Kiểm kê lưu mặc định 0 cho dòng chưa đếm: `submitCount` map toàn bộ `detailLines` với `Number(countedQtyValue || 0)` (`ts:1106-1122`); `blindMode` đọc `?blind=` (`ts:173-175`) không theo `blind_count` phiên | Chỉ gửi dòng đã nhập/xác nhận; cảnh báo dòng chưa đếm; cờ mù đồng bộ theo phiên; tiến độ đếm; đếm lại (P1) | P0 (lưu đúng) / P1 (đếm lại, quét cộng dồn) | Không; `pageThrough` dòng kiểm chứng lại (BUG-375) |
| 8 | Lọc UUID/text: `warehouse_id` text ở `inventory-screen-configs.ts:193,229,306,333,371`; `sku_id` `:332`; `from/to` `:330-331,369-370`; chỉ `stock` có `q` | Picker kho/SKU/lô/serial theo phạm vi + date picker; search `q` mã/tên; URL; hiển thị `mã - tên`; không UUID | P0 | Không (dữ liệu từ API list module) |
| 9 | Gating quyền lệch backend: `canManage` dùng `voucher:manage` (`ts:236`) cho receive/pick/dispatch/receiveTransfer (backend cần `voucher:post`); `review` gate bằng `canApproveVoucher` (`html:478-487`) trong khi API cần `stocktake:manage` (`InventoryStocktakeResource.java:84-86`); `reservation:manage`/`voucher:post` không gating riêng | Mỗi nút dùng đúng permission endpoint; disable + tooltip lý do; backend vẫn 403 rõ | P0 | Không (mapping nội bộ plugin; role gán ở IAM/Core) |
| 10 | Lỗi chỉ toast theo `code`, không theo trường; chưa xác nhận trước ghi sổ/duyệt: `showError` (`ts:1131-1138`), không dùng `errors[].field`; `postIssue`/`approveStocktake` không có bước xác nhận (`ts:1029-1038,1097-1104`); toast TTL (`ts:331`) | Lỗi theo trường/dòng + toast/inline; giữ dữ liệu; bước xác nhận trong drawer/route; thông điệp có hành động tiếp theo | P0 | Không; envelope `errors[]` đã có |
| 11 | Không có năng lực quét: grep `scan`/`barcode`/`qr` trong `web/src/app` không kết quả; `plugin.json:74-77` khai báo mobile features (lịch sử); `barcode` có ở `SkuUomRequest` (`DTO:37-38`) | Ô quét P0 keyboard-wedge cho tra cứu/nhập/pick/chuyển/kiểm kê; phản hồi đúng/sai; P1 camera/QR nếu duyệt; P2 offline; không thư viện thứ 3 | P0 (input) / P1 (camera) / P2 (offline) | Ionic mobile shell (`Q-R4-09`); camera cần Architect quyết |
| 12 | Hành động dòng chưa nhất quán AC-32: `inventory-data-view.component.html:231-269` còn nút eye + edit + 3 chấm; mobile bảng rộng `1063px`/khung `374px`, footer dưới viewport (`TR-S13-001` 4.7 ghi nhận, RAW §3.2); footer đã dùng `app-pagination` (`html:278-291`) | Click dòng mở chi tiết, phụ vào 3 chấm/context menu; ưu tiên cột mobile (ẩn mặc định cột ít dùng, bật lại được); sticky action bar trong drawer; giữ sticky header/footer | P0 (AC-32/drawer action) / P1 (cột mobile) | `SharpButton` `ariaLabel` (`TASK-684` Open); Core menu/section-nav (`TASK-673/686/687`); C1 font Core `BUG-377` Deferred — ngoài scope plugin |
| 13 | Route-state rủi ro Back/Forward & đồng bộ drawer: `BUG-688` (Medium Open) URL mất drawer nhưng drawer vẫn mở (theo RAW §2.4; QA kiểm chứng lại); `?blind=` không theo phiên | Mọi trạng thái điều hướng đồng bộ 2 chiều URL; F5/Back/Forward khôi phục đúng; không signal cục bộ | P0 (kiểm chứng/sửa trong phạm vi plugin nếu còn) | Có thể chạm router/shell host Core; `BUG-688` giữ nguyên trạng thái |
| 14 | Phạm vi kho/chi nhánh chưa fail-closed: `InventoryPermissionGuard.java:68-74` chỉ chặn khi `branchScope` không rỗng **và** `warehouse.branchId != null`; `warehouse_ids` To Do (`DEV-GUIDE` §5) | V4 chỉ thấy/thao tác kho được cấp; kho ngoài scope ẩn/403, không lộ dữ liệu ngoài phạm vi | P0 (chốt hành vi + vùng dữ liệu) | Core bổ sung projection `warehouse_ids`/branch scope; RLS tenant đã có |
| 15 | Export/báo cáo chưa tải file; `view` tab tồn chưa hoạt động; `near_expiry` hardcode 7 ngày: export chỉ đổi `format` + toast (`ts:629-632`); `ReportService` bỏ qua `view` (RAW §3.4/GAP-R4-11, RAW); `GET /reports/xnt/export` có (`InventoryStockResource.java:88-102`) | Với V4 ưu tiên thấp; nếu làm: tải file thật CSV/XLSX, tab by-lot/by-serial đúng dữ liệu; **không** mở cận hạn nâng cao (`FEAT-76` Blocked) | P1/P2 | Không (plugin); cảnh báo nâng cao thuộc `FEAT-76` Blocked |
| 16 | Không có thông báo/cảnh báo cho V4: `AC-16` Not Run; outbox `low_stock/lot_near_expiry/transit_stale` chưa tới UI (RAW §2.3.d); `in-app-notification` là module in-process theo ADR-S22-001 | P1: dùng `in-app-notification`/outbox in-process cho cảnh báo quan trọng (cần hợp đồng Core/module); P0 chỉ dùng landing ghép từ API list | P1 | Phụ thuộc `in-app-notification`/Core contract; **không** mở Kafka/dịch vụ nặng |
| 17 | Tên key legacy & nợ i18n: `PLUGIN_ACTION_SAVE`, `PLUGIN_INVENTORY_*` (`inventory-list-screen.component.html:465,726,739`); i18n 358 key parity theo RAW; chưa có key inbox/scan/QC/ngoại lệ | Giữ parity vi/en; thêm key mới đầy đủ; 0 emoji/raw key; giữ `inventory.format.datetime`; đổi tên legacy là quyết định PM/Core | P1 | Một số key `PLUGIN_INVENTORY_*` thuộc dictionary Core (13 locale) theo DES-UI 0.6 §14/0.7 §15.3 — cần Core/shared |
| 18 | Item lịch sử/Open còn treo: `BUG-384/385` Medium Open; `TASK-671..675`; `TASK-679` High Open; `TASK-684/686/687`; `BUG-377` Deferred; `TASK-666` Blocked | Rework 4 QA retest thống nhất trong một TR canonical bản mới; không kế thừa Pass; owner PM/Core/shared xử lý phần ngoài plugin | P0 (PM/QA đối soát) | Nhiều item owner Core/shared/QA; **không** đổi trạng thái tại đây |

---

## 11. AC đề xuất, truy vết, giả định và câu hỏi mở

### 11.1. AC đề xuất (`ACD-R4-V4-xx` — chờ `CONF-S13-004` chốt thành `AC-S13-004-xx` hoặc sửa/loại)

> Mỗi AC đo được, áp dụng Desktop `1440×1000` + Mobile `390×844` trừ khi ghi khác; mặc định kèm điều kiện nền: cô lập tenant/RLS, RBAC backend, 100% i18n `vi`/`en` parity, Zero-Emoji, stable `#id`, 0 `console.error` do app, `overflow=0` mobile, không `.spec.ts`/H2, không dịch vụ nặng. Evidence QA nộp trong **một** TR canonical bản mới.

| Mã | Ưu tiên | Tiêu chí đo được (Given / When / Then rút gọn) | Truy vết |
| :--- | :--- | :--- | :--- |
| `ACD-R4-V4-01` | **P0** | **Given** V4 có quyền cơ bản + ≥1 kho trong phạm vi, **When** mở module, **Then** thấy "Việc của tôi" theo kho (chờ nhận `READY_TO_RECEIVE`, chờ QC `IN_QC`, chờ soạn/xuất `DRAFT`/`READY_TO_DISPATCH`, chờ nhận chuyển `IN_TRANSIT` kho đích, đang kiểm kê `COUNTING`) + quick actions Nhập/Xuất/Chuyển/Kiểm kê/Tra cứu + ô quét; bấm thẻ mở list đã lọc đúng kho/trạng thái; đổi kho cập nhật `?warehouse=` và số đếm; F5/Back giữ kho/lọc; 0 UUID | `FL-01`, `US-01`, `BR-01..03`, BL-03/16, `GAP-R4-17` (RAW), `GAP-R4-01` (BENCH) |
| `ACD-R4-V4-02` | **P0** | **Given** ô quét/tìm kiếm, **When** quét/gõ mã SKU (hoặc lô/serial) có thật trong phạm vi, **Then** mở/đưa đúng tồn 5 chỉ số/thẻ kho hoặc nạp đúng dòng chứng từ kèm `sku_code - name - đơn vị - chế độ truy xuất`; mã không tồn tại/sai/không quyền → lỗi i18n tại ô quét, **không** nhận chuỗi tự do làm khóa, không tạo dữ liệu; focus lại ô quét | `FL-01/09`, `US-02`, `BR-18`, BL-15, `GAP-R4-19` (RAW), `GAP-R4-05` (BENCH) |
| `ACD-R4-V4-03` | **P0** | **Given** phiếu nhập `READY_TO_RECEIVE` (hoặc V4 lập nháp + submit nếu có `voucher:manage`), **When** nhập `actual_qty`, lô/HSD (`LOT_EXPIRY`), serial (`SERIAL`), `bin_id` khi bật Bin, chọn `COMPLETE_SHORT`/`BACKORDER` nếu thiếu, **Then** server nhận đủ trường; phiếu `POSTED` (không QC) hoặc `IN_QC`; tồn `on_hand/available/incoming` đúng; thiếu + BACKORDER sinh phiếu `DRAFT` nối gốc; lỗi theo trường hiển thị cạnh ô và giữ dữ liệu; xác nhận trước gửi | `FL-02`, `US-03`, `BR-07/09/10`, BL-06/07/14, `GAP-R4-01/03` (RAW) |
| `ACD-R4-V4-04` | **P0** | **Given** phiếu `IN_QC` có dòng chờ, **When** V4/QC nhập `pass_qty` + `fail_qty` (`pass+fail=actual`) và gửi, **Then** `pass_qty` vào tồn; `fail_qty` không vào khả dụng (giữ riêng/lô `FAIL` theo thiết kế); lỗi tổng trả `INV_QC_SUM_MISMATCH` theo dòng; phiếu `POSTED`; backorder hiển thị liên kết phiếu gốc | `FL-03`, `US-04`, `BR-08/10/14`, BL-08, `GAP-R4-03` (RAW), `GAP-R4-06` (BENCH) |
| `ACD-R4-V4-05` | **P1** | **Given** kho bật Bin và hàng đã nhận/QC Pass chờ cất, **When** V4 chọn/quét bin chưa khóa và xác nhận, **Then** tồn hiển thị đúng bin; bin khóa/không thuộc kho/sai mã bị chặn kèm lý do; kho `NONE` dùng bin mặc định không bắt chọn; quy tắc gợi ý nâng cao để P2 | `FL-04`, `US-05`, `BR-07/14/18`, BL-04/14, `GAP-R4-08` (RAW), `GAP-R4-14` (BENCH), `Q-R4-06` |
| `ACD-R4-V4-06` | **P0** | **Given** phiếu xuất `DRAFT` có tồn khả dụng, **When** chọn FEFO/FIFO/SERIAL (giữ trên URL), xem gợi ý có lô/HSD/bin/available/lý do, chọn/quét lô/serial/bin, nhập `picked_qty`, Pick rồi xác nhận Ghi sổ, **Then** server nhận `line_id/picked_qty/lot_id/serial_ids/bin_id`; vượt `available` chặn `ERR_INSUFFICIENT_AVAILABLE_STOCK`; serial sai chặn; Pick → `READY_TO_DISPATCH`, Post → `POSTED`, tồn/ledger giảm đúng; thiếu hàng hiển thị rõ; không ghi sổ nếu chưa xác nhận | `FL-05`, `US-06`, `BR-06/07/08/15/18`, BL-05/06/15, `GAP-R4-01/04` (RAW), `GAP-R4-05` (BENCH) |
| `ACD-R4-V4-07` | **P0** | **Given** phiếu chuyển 2 bước (kho đi ≠ kho đến), **When** V4 dispatch rồi tại kho đích nhập `received_qty`, `damaged_qty`, lý do từng dòng và xác nhận, **Then** sau dispatch `IN_TRANSIT`, `on_hand` kho đi giảm, `in_transit` kho đích tăng; receive đủ → `POSTED`, `in_transit` 0; receive thiếu/hỏng → `RECEIVED_WITH_DISCREPANCY` + `TransferDiscrepancy OPEN`; V4 không có nút resolve (`voucher:approve`, SoD); không mặc định nhận đủ khi chưa nhập | `FL-06`, `US-07`, `BR-11/14/15`, BL-13/14, `GAP-R4-01/05` (RAW), `GAP-R4-07` (BENCH) |
| `ACD-R4-V4-08` | **P0** | **Given** phiên kiểm kê mù `COUNTING` có >1 trang dòng (ví dụ ≥36 dòng) và ≥1 dòng chưa đếm, **When** V4 đếm, Lưu đếm, (P1: đếm lại) rồi gửi rà soát, **Then** API không trả/UI không hiển thị `system_qty`/`variance` khi `COUNTING`; tải đủ dòng (pageThrough), ID dòng duy nhất; Lưu chỉ gửi dòng đã nhập/xác nhận (không ghi 0 cho dòng chưa đếm); gửi → `REVIEWING`; V4 không có nút Duyệt; vai khác duyệt (SoD) sinh gain/loss đúng | `FL-07`, `US-08`, `BR-04/12/14/16`, BL-09/10/12, `GAP-R4-06/11` (RAW) |
| `ACD-R4-V4-09` | **P1** | **Given** V4 có `reservation:manage`, **When** mở danh sách giữ hàng, xem lệnh, giải phóng một phần/toàn bộ hoặc hủy có lý do (và tạo giữ nếu được phép), **Then** `reserved`/`available` đúng theo `StockReservation` (release không ghi ledger theo ADR-S13-004); `on_hand` không đổi; lỗi thiếu khả dụng/lệnh đã tiêu thụ/hết hạn rõ; ẩn/disable nếu thiếu quyền; không hiện lệnh ngoài phạm vi | `FL-08`, `US-09`, `BR-06/13`, BL-16, `GAP-R4-02` (RAW), `GAP-R4-08` (BENCH), `Q-R4-03` |
| `ACD-R4-V4-10` | **P0** | **Given** hàng hỏng/sai lô/sai bin/thiếu số lượng/quét không khớp hoặc thao tác trái quyền/phiếu đổi trạng thái/kỳ khóa, **When** V4 xử lý trong luồng nhận/xuất/chuyển/kiểm kê, **Then** V4 chỉ ghi được số thực + lý do (`reason`/`reason_code`/ghi chú) ở nơi cho phép; **không** có nút đảo/điều chỉnh/duyệt/resolve; lỗi hiển thị key i18n theo `code` + lỗi theo trường, giữ dữ liệu, nêu bước tiếp theo/báo V3; trạng thái lệch rõ; không UUID/ISO | `FL-E1/E2`, `US-10`, `BR-04/05/14/15`, BL-11/12/19, `GAP-R4-07/10/15` (RAW) |
| `ACD-R4-V4-11` | **P0** | **Given** các cặp quyền V4 vs vai khác, **When** V4 dùng UI hoặc gọi API trực tiếp, **Then** dùng được đúng phạm vi được cấp (đề xuất `warehouse:read`, `sku:read`, `stock:read`, `voucher:read/manage/post`, `stocktake:manage` [đếm/lưu/rà soát], `reservation:manage` khi cấp); không cấu hình/quản lý kho-SKU/giá vốn/duyệt-đảo-resolve-mở khóa (API 403 `INV_FORBIDDEN`/`SOD_VIOLATION`); UI gating khớp permission endpoint (`voucher:post`, `stocktake:manage`); dữ liệu chỉ trong tenant + chi nhánh/kho được cấp | `FL-E2`, `BR-01..04`, BL-01/02, `GAP-R4-13/14/15` (RAW), `Q-R4-01/02` |
| `ACD-R4-V4-12` | **P0** | **Given** các màn V4 dùng (landing, tồn, thẻ kho, 4 loại phiếu, drawer, kiểm kê), **When** lọc/sort/ẩn-hiện-đổi thứ tự cột/số dòng/trang, mở drawer/stepper, chọn chiến lược, đổi kho, quay lại, **Then** mọi trạng thái lên URL và sống sau F5/Back/Forward (kiểm chứng lại drawer không kẹt sau Back/Forward — `BUG-688`); picker kho/SKU/ngày thay text; sticky header/footer chỉ cuộn nội dung; context menu/3 chấm đủ hành động + i18n; click dòng mở chi tiết (AC-32); 0 overflow ngang; 0 emoji/raw key | `FL-01..09`, `BR-16`, BL-03/14/15, `GAP-R4-17/18/19/21` (RAW), `GAP-R4-04/14` (BENCH) |
| `ACD-R4-V4-13` | **P1** | **Given** V4 làm tại hiện trường, **When** dùng mobile `390×844` (desktop đối chiếu), **Then** nút/hitbox plugin-owned `>=40px`; thanh hành động chính luồng nhập/xuất/chuyển/kiểm kê cố định trong drawer và luôn chạm được; safe-area cho toast/footer/drawer; ô quét keyboard-wedge hoạt động; focus/Enter/Esc hoạt động; không cần modal; (nếu duyệt P1) camera/QR hoặc đóng gói/giao tối thiểu kiểm chứng riêng | `FL-01/02/05/06/07`, `US-11/12`, `BR-16/18`, BL-15, `GAP-R4-20` (RAW), `GAP-R4-14` (BENCH), `Q-R4-08/09` |

**Tổng hợp:** 13 AC đề xuất (`ACD-R4-V4-01..13`): **10 P0** (`01,02,03,04,06,07,08,10,11,12`) và **3 P1** (`05,09,13`); P2 ngoài cam kết gồm offline `FL-R4-V4-E3`, đóng gói/giao nâng cao, quy tắc putaway nâng cao, camera QR nếu không chọn P1.

### 11.2. Giả định riêng V4 (`A-R4-V4-xx`; kế thừa `A-R4-01..10` tại RAW-S13-002)

| Mã | Giả định (đề xuất, chờ xác nhận) |
| :--- | :--- |
| `A-R4-V4-01` | V4 dùng bộ quyền tối thiểu như Thủ kho hiện có (`INV_WAREHOUSE_STAFF`, 9 permission) ± điều chỉnh theo `Q-R4-01`; không có quyền duyệt/đảo/cấu hình/giá vốn. |
| `A-R4-V4-02` | QC pass/fail do người có `voucher:post` tại kho đích (V4 khác ca hoặc V3); nếu Chủ dự án yêu cầu người QC khác người nhận thì cần rule/SoD bổ sung (`Q-R4-V4-04`). |
| `A-R4-V4-03` | V4 được giữ/giải phóng hàng khi được cấp `reservation:manage`; nếu không thì màn giữ hàng ẩn hẳn; việc tạo lệnh giữ có thể thuộc V3 (`Q-R4-03`). |
| `A-R4-V4-04` | "Quét mã" P0 là nhập chuỗi từ máy quét bàn phím/BT hoặc gõ mã vào ô quét; chưa gồm camera/QR, chưa can thiệp shell Ionic (`Q-R4-09`); nguồn `barcode` do Architect xác nhận (`Q-R4-V4-05`). |
| `A-R4-V4-05` | Tạo/lên lịch phiên kiểm kê thuộc V3/V2 (hoặc V4 nếu được giao); V4 chỉ đếm/lưu/rà soát; duyệt bởi vai khác theo SoD. |
| `A-R4-V4-06` | Được dùng tenant QA hiện hành để seed dữ liệu luồng thật (không reset DB, theo `A-R4-06`/`Q-R4-14`); không đưa PII/secret vào tài liệu/ảnh. |

### 11.3. Câu hỏi mở (`Q-R4-V4-xx`; tham chiếu `Q-R4-01..16` tại RAW-S13-002)

| Mã | Câu hỏi | Vì sao quan trọng |
| :--- | :--- | :--- |
| `Q-R4-V4-01` | V4 có được **tạo/lập phiếu** nhập/xuất/chuyển mới hay chỉ thực hiện phiếu do V2/V3 lập? | Quyết định form tạo phiếu là P0 hay P1 và mức `voucher:manage` cho V4 |
| `Q-R4-V4-02` | Đơn vị nào đặt cất/putaway sau khi nhận? Có bắt buộc chọn Bin khi kho bật `SIMPLE/FULL_TREE`? Có cần gợi ý bin (last-used/closest) ngay Rework 4? | Phân biệt P0 (chọn bin khi nhận) vs P1 (luồng putaway riêng) |
| `Q-R4-V4-03` | Chính sách nhận vượt `expected_qty` (over-receipt) và trạng thái `PARTIAL_POSTED` (nhận nhiều đợt) thế nào? Code chưa thấy nơi set `PARTIAL_POSTED` | Tránh thiết kế dựa trên trạng thái chưa tồn tại; ảnh hưởng nhận một phần/backorder |
| `Q-R4-V4-04` | QC có yêu cầu người QC khác người nhận? Có cần ảnh/tài liệu đính kèm (`attachments`) hoặc inspector picker (phụ thuộc IAM user-directory `TASK-685`) không? | SoD và scope P0/P1 UI QC |
| `Q-R4-V4-05` | Nguồn mã vạch/QR để quét: `sku_code`, `barcode` (có trong `SkuUomRequest` nhưng chưa thấy cột UI), mã lô, serial, mã bin? Ai tạo/seed mã? | Không xác nhận nguồn thì UI quét không validate được; tránh tự định nghĩa mã mới |
| `Q-R4-V4-06` | Khi thiếu tồn khả dụng/thiếu hàng khi xuất: V4 được lấy một phần rồi ghi sổ hay phải dừng và báo V3 điều phối? Có cần phiếu xuất bù/thiếu không? | Xác định luồng ngoại lệ P0 vs P1 và dữ liệu cần |
| `Q-R4-V4-07` | Kiểm kê: cờ mù lấy theo `blind_count` phiên (server đã ẩn `system_qty/variance` khi `COUNTING`); UI hiện đọc `?blind=` — chốt đồng bộ theo phiên? `scope_type/binIds/categoryIds` có phải giới hạn dòng chụp (code `start` đang chụp toàn bộ tồn kho)? | Ảnh hưởng nghiệp vụ kiểm kê cuốn chiếu và luồng đếm nhiều trang |
| `Q-R4-V4-08` | Mobile: chấp nhận web responsive `390×844` (hiện trạng) hay bắt buộc shell Ionic `inventory-m-*`? Có cần offline/lưu nháp P2, camera QR P1? | Ước lượng, giới hạn nghiệm thu Dual-Mode, tránh hứa năng lực chưa duyệt |
| `Q-R4-V4-09` | Thông báo/ghi chú ngoại lệ: dùng `in-app-notification` (`AC-16` Not Run) cho V3 hay chỉ hiển thị trạng thái/lý do trên phiếu? | Phân biệt P0 (hiển thị) vs P1 (tích hợp module) |
| `Q-R4-V4-10` | Phạm vi kho/chi nhánh: chốt `warehouse_ids` fail-closed và kho bắt buộc có `branch_id` (hiện guard bỏ qua khi thiếu) hay để mở sau? | An toàn dữ liệu đa tenant/chi nhánh; ảnh hưởng AC cô lập |

### 11.4. Điểm mâu thuẫn/xung đột nguồn đã thấy (ghi nhận, không tự sửa)

| # | Mâu thuẫn/khác biệt | Nguồn | Xử lý đề xuất |
| :-- | :--- | :--- | :--- |
| 1 | `TASK-665` file ghi `To Do` trong khi reading guide/`REV-S13-004`/`TR 4.4` ghi Done | `TASK-665`; READ §5; RAW §2.4 | PM đối soát; BA không đổi |
| 2 | `plugin.json` còn `schema_version 2.2`/`ui_manifest` entry `/plugins-runtime/inventory/main.js` trong khi monolith dùng `ModuleRegistry` + `/modules/inventory/main.js` | `plugin.json:1-12,124-163`; ADR-S22-001; DEV-GUIDE §1 | Coi manifest là lịch sử (`GAP-R4-26`, RAW); không dùng làm nguồn Rework 4 |
| 3 | `DEV-GUIDE` §5 ghi Mobile Ionic và `AC-16/17/21/22/23` To Do, trong khi `plugin.json` khai báo mobile features và `TR 4.7` có kiểm mobile emulation; `CONF-S13-003` Blocked | `DEV-GUIDE` §5; `plugin.json:65-78`; `TR 4.7`; READ §6/§10 | Chốt hiện trạng mobile (`Q-R4-09`); không kế thừa Pass mới |
| 4 | Guide 1.2 mô tả 4 role IAM (`TENANT_ADMIN`/`INV_*`) còn Rework 4 dùng 4 nhóm vai V1–V4 | `UG-S13-INV-001` §2.1; READ §10.2 | Ánh xạ vai/role cần Chủ dự án chốt (`Q-R4-01`, `Q-R4-02`) |
| 5 | UI gating lệch permission backend; `approveStocktake` không gửi `threshold_check` | `inventory-list-screen.component.ts:236,1097-1122`; `html:478-487`; resource `@RequirePermission` | Ghi đề xuất P0 cho Design/Dev; không tự sửa file khác |
| 6 | `stock:write` khai báo nhưng chưa thấy endpoint dùng; reservation API đầy đủ nhưng không có UI; `PARTIAL_POSTED`/`mode` có trong enum/DTO nhưng chưa thấy xử lý trong service đã đọc | `plugin.json:85`; `InventoryReservationResource`; `ReceiptService.java:209-210,260`; `TransferService.java:89-132` | Đề nghị Architect xác nhận; ghi `Chưa kiểm chứng`, không khẳng định |
| 7 | `TR-S13-001` 4.7 Pass lịch sử nhưng `TASK-679` High Open, `BUG-384/385/688` Open; `SYSTEM_BLUEPRINT` 2.0 ghi W chưa QA Pass trong khi `TR-S22-001` 1.3 Pass | READ §5, §10; RAW §2.4 | PM đối soát nguồn hiện hành; BA không đổi trạng thái |

---

## 12. Lịch sử phiên bản và bước tiếp

| Phiên bản | Ngày | Owner | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-18 | `sdlc-ba` | Tạo `ANL-S13-005` cho V4 Rework 4: persona/JTBD `US-R4-V4-01..12`; ma trận 16 permission + SoD/phạm vi (`BR-R4-V4-01..18`); landing "Việc của tôi"/quick actions/quét; nhịp ca & bàn giao; 9 luồng chính `FL-R4-V4-01..09` + 3 ngoại lệ `E1..E3`; bảng trạng thái; KPI; Desktop/Mobile; 18 đau điểm UX/UI có `file:line`; 13 AC đề xuất `ACD-R4-V4-01..13` (10 P0, 3 P1), 10 câu hỏi mở, 7 mâu thuẫn nguồn; giả định `A-R4-V4-01..06`. Không sửa file ngoài write scope; không đổi trạng thái item; không mở `FEAT-76`/Blocked. | Draft 0.1 — Ba nguồn, chờ `sdlc-pm` gate `TASK-765`; nghiệm thu khách hàng/reviewer độc lập **Pending** |

- **Bước tiếp:** `sdlc-pm` gate (`TASK-765`) đối soát cùng `ANL-S13-002..004`, `ANL-S13-006` và `CONF-S13-004`; mọi thay đổi scope/AC chỉ có hiệu lực sau `CONF-S13-004` (nguồn hiện tại: Owner-directed 2026-12-18; khách hàng/reviewer độc lập Pending) và sau gate `DES`/QA theo quy trình 9 bước.
- **Trạng thái tài liệu:** Draft 0.1 — **chưa Approved**, chưa phải quyết định của Chủ dự án hay `CONF`; không commit/push; không chạy lại runtime/DB/container; không sửa `TASK-763` hay bất kỳ file nào khác trong gói này.


