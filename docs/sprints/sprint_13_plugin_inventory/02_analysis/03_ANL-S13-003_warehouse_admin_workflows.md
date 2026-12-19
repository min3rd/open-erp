# [ANL-S13-003] Phân Tích Luồng Công Việc Vai Quản Trị Kho (Warehouse Admin) — Sprint 13 Rework 4

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / phạm vi | ANL-S13-003 / Phân tích yêu cầu (Bước 02) / Sprint 13 — `sprint_13_plugin_inventory`, Rework 4 (2026-12-18), vai **V2 — Quản trị kho** |
| Trạng thái / phiên bản / cập nhật | Draft 0.1 — Ba nguồn (RAW/BENCH/code), chờ `sdlc-pm` review / 0.1 / 2026-12-18. Nghiệm thu khách hàng/reviewer độc lập **Pending** |
| Owner / reviewer | `sdlc-ba` / `sdlc-pm` (gate `TASK-765`); không tự ký thay khách hàng |
| Nguồn yêu cầu | Chủ dự án trực tiếp 2026-12-18 (**Owner-directed**; nguyên văn tại [READ-S13-001 §10.1](../00_READING_GUIDE.md)); chưa phải chữ ký nghiệm thu |
| Đầu vào | [HANDOFF-S13-REWORK4](../07_items/00_HANDOFF-S13-REWORK4.md) 0.1 · [READ-S13-001](../00_READING_GUIDE.md) 1.6 §5.1/§9/§10 · [RAW-S13-002](../01_raw_notes/02_RAW-S13-002_inventory_rework4_requirements_and_gap.md) 0.1 · [BENCH-S13-002](../03_benchmarks/02_BENCH-S13-002_inventory_rework4_software_benchmarks.md) 0.1 · [RAW-S13-001](../01_raw_notes/01_RAW-S13-001_inventory_requirements.md) 0.6 · [ANL-S13-001](./01_ANL-S13-001_inventory_workflows.md) 0.6 · [CONF-S13-001](../04_confirmation/01_CONF-S13-001_sprint_13_scope_and_ac.md) 1.0 · [CONF-S13-002](../04_confirmation/02_CONF-S13-002_inventory_scope_delta_2026-12-16.md) 2.0 · [CONF-S13-003](../04_confirmation/03_CONF-S13-003_inventory_cold_chain_shelf_life_2026-12-16.md) 1.0 (chỉ tham khảo, không mở) · [DES-UI-S13-001](../06_designs/ui/01_DES-UI-S13-001_inventory_ui.md) 0.7 · [DES-API-S13-001](../06_designs/api/01_DES-API-S13-001_inventory_api.md) 0.4 · [DES-ARCH](../06_designs/architecture/01_DES-ARCH-S13-001_inventory_architecture.md) / [DES-DB](../06_designs/db/01_DES-DB-S13-001_inventory_schema.md) 0.1 · [TR-S13-001](../08_testing/01_TR-S13-001_inventory_acceptance.md) 4.7 · [UG-S13-INV-001](../../../06_user_guides/sprint_13_inventory_user_guide.md) 1.2 · [DEV-GUIDE-INV-001](../../../08_developer_guides/inventory_developer_guide.md) 0.2 · [ADR-S22-001](../../sprint_22_modular_monolith/05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md) 1.0 · [SYSTEM_BLUEPRINT](../../../system/architecture/SYSTEM_BLUEPRINT.md) 2.0 · code `plugins/inventory/**` (chỉ đọc) |
| Đọc trước / đọc tiếp | Đọc trước: [AGENTS.md](../../../../AGENTS.md), [agent_ba.md](../../../../.agents/rules/agent_ba.md), [documentation_standards.md](../../../../.agents/rules/documentation_standards.md), [ui_ux_standards.md](../../../../.agents/rules/ui_ux_standards.md), [api_standards.md](../../../../.agents/rules/api_standards.md), READ-S13-001 §10, RAW-S13-002, BENCH-S13-002, code hiện hành. Đọc tiếp (qua PM, không giao thẳng): `ANL-S13-006` (hành trình liên vai/UX/gap) rồi `CONF-S13-004` (scope/AC delta). |

> **Phân loại nội dung:** **Đã kiểm chứng** = đọc trực tiếp code/tài liệu (kèm `file:line` hoặc link); **Chưa kiểm chứng** = theo baseline/tài liệu lịch sử, BA chưa chạy runtime/browser/DB; **Đề xuất** = phân tích/giả định/AC đề xuất của BA, chưa phải quyết định của Chủ dự án hay `CONF-S13-004`. Tài liệu này **không** đổi trạng thái item, không mở `FEAT-76`/item `Blocked`, không thay thế `CONF-S13-004`, không tự ký approval/QA, không commit/push.
>
> **Quy ước mã trong tài liệu này:** `US-R4-V2-xx`, `FL-R4-V2-xx` (luồng chính) và `FL-R4-V2-1x` (ngoại lệ); `BR-R4-21..34` (dải V2 đề xuất để tránh trùng tài liệu vai khác); `UXP-R4-01..08` (nguyên tắc UX/UI V2 đề xuất, `ANL-S13-006` hợp nhất); `ACD-R4-V2-xx` (AC đề xuất, **chưa phải** `AC-S13-004-xx`); `A-R4-17..22` và `Q-R4-17..22` tiếp nối `RAW-S13-002`. Khi tham chiếu `GAP-R4` phải ghi rõ nguồn vì `RAW-S13-002` (§3.4) và `BENCH-S13-002` (§5.2) đang dùng trùng dải `GAP-R4-01..15` cho nội dung khác nhau — BA không tự sửa, ghi nhận cho PM đối soát.

---

## 1. Mục tiêu, phạm vi, Persona & JTBD

### 1.1. Mục tiêu và phạm vi

Mục tiêu của tài liệu: đặc tả **luồng công việc thực tế của vai Quản trị kho (V2)** trong doanh nghiệp SME Việt Nam trên module `inventory` của Modular Monolith SME, làm cơ sở cho `ANL-S13-006` và `CONF-S13-004`. Tài liệu chỉ mô tả nghiệp vụ, quyền, màn hình/landing ở mức yêu cầu, luồng end-to-end, trải nghiệm người dùng và AC đề xuất; **không** thiết kế DB/API/UI kỹ thuật, không viết code, không viết test report.

- **Trong phạm vi:** Persona/JTBD và ngữ cảnh V2; trách nhiệm, ma trận 16 permission hiện có và đề xuất bổ sung/SoD; điều hướng, màn hình và landing “Điều hành Quản trị kho”; nhịp công việc ngày/tuần/tháng, bàn giao; 9 luồng chính + 3 luồng ngoại lệ end-to-end (`FL-R4-V2-01..12`); trạng thái/chuyển trạng thái; KPI/cảnh báo; yêu cầu Desktop/Mobile; đau điểm UX/UI hiện tại → mong muốn; AC đề xuất, giả định, câu hỏi mở.
- **Ngoài phạm vi:** Thiết kế kỹ thuật (DB/API/UI), mã nguồn, migration, test report; mở `FEAT-76`/kho lạnh/shelf-life và các item `Blocked` (`TASK-666`, `TASK-683`, `TASK-685`...); thay đổi kiến trúc (giữ ADR-S22-001 1.0: một backend Quarkus, một web dist `/modules/inventory/main.js`, một PostgreSQL schema `public` + `tenant_id` + RLS fail-closed, một Redis, 4 container); thêm dịch vụ nặng; thay đổi Core/IAM/Module Registry; `.spec.ts`/H2; đổi trạng thái item đang mở.

### 1.2. Persona — Quản trị kho (V2) trong 4 nhóm vai

| Khía cạnh | Mô tả (Đề xuất BA) |
| :--- | :--- |
| Định vị | V2 nằm giữa **V1 Quản trị hệ thống** (tenant/module/user/role/backup) và **V3 Quản lý vận hành kho** (điều phối, duyệt, ngoại lệ, KPI) / **V4 Nhân sự vận hành kho** (nhập, cất, lấy, chuyển, kiểm kê). V2 sở hữu **bản thiết kế danh mục và chính sách**: cấu trúc kho/vị trí, SKU/UoM/lô/serial, chính sách lưu kho, định mức, cảnh báo, phạm vi quyền theo kho/chi nhánh. |
| Mục tiêu công việc | Giữ master data **đúng, đủ, sạch và có kiểm toán** để V3/V4 vận hành không bị chặn; chính sách kho phản ánh đúng thực tế (âm tồn, QC, FEFO/FIFO, khóa kỳ, ngưỡng cảnh báo); cấu trúc vị trí sẵn sàng trước kỳ nhập/xuất/kiểm kê. |
| Công việc điển hình | Thiết lập kho → Zone → Rack → Bin; tạo/cập nhật/vô hiệu SKU, UoM, lô/serial, QC hold; cấu hình chính sách & ngưỡng cảnh báo; rà soát chất lượng dữ liệu; chuẩn bị kỳ & tồn đầu kỳ; khóa kỳ; xử lý ngoại lệ master data; bàn giao phạm vi kho cho V3/V4. |
| Quyết định (đề xuất) | Duyệt/không duyệt cấu trúc kho, SKU/UoM, chính sách lưu kho, định mức; đề xuất hoặc thực hiện khóa kỳ; **không** mặc định tạo–ghi sổ–duyệt chứng từ vận hành, **không** mặc định xem giá vốn (`Q-R4-03`, `Q-R4-05`). |
| Người phối hợp | V1 (module `inventory` ACTIVE, tenant/user/role/backup); V3 (duyệt ngoại lệ, xử lý lệch/thiếu/thừa, quyết định điều chỉnh); V4 (phát hiện lỗi master data khi nhập/xuất/kiểm kê); Kế toán (đối chiếu thẻ kho/XNT, giá vốn); Core/catalog (UoM/danh mục/chi nhánh) qua API in-process công bố. |
| Đặc thù SME | Doanh nghiệp nhỏ có thể để V2 kiêm nhiệm V3/V4; hệ thống phải cho phép cấu hình quyền nhưng vẫn **chặn SoD** ở các điểm duyệt/đảo/mở kỳ, không ẩn hoàn toàn mà giải thích bằng i18n. |
| Thiết bị | Desktop `1440×1000` (`>= 1280px`) là chính cho thiết lập/bảng/form; Mobile `390×844` cho tra cứu, xem checklist, duyệt nhanh/xem cảnh báo (không phải thiết bị nhập liệu hàng loạt). |

### 1.3. User Stories (`US-R4-V2-01..10`)

| Mã | As a… | I want… | So that… | Ưu tiên đề xuất |
| :--- | :--- | :--- | :--- | :--- |
| `US-R4-V2-01` | Quản trị kho | Thiết lập và bảo trì cấu trúc Kho → Zone → Rack → Bin (chi nhánh, loại kho, `bin_mode`, bin mặc định, thứ tự, khóa/mở khóa bin) | V3/V4 cất/lấy hàng đúng vị trí, không tắc nghẽn do bin sai/khóa | P0 (`FL-01`) |
| `US-R4-V2-02` | Quản trị kho | Tạo/cập nhật SKU với `sku_code`, `tracking_mode` (`NONE`/`LOT_EXPIRY`/`SERIAL`), Base UoM, Multi-UoM quy đổi, barcode, định mức `min/max/safety_stock` | Mọi giao dịch nhập/xuất quy đổi đúng về Base UoM và cảnh báo đúng ngưỡng | P0 (`FL-02`) |
| `US-R4-V2-03` | Quản trị kho | Xem và cấu hình chính sách lưu kho & ngưỡng cảnh báo theo tenant và theo kho (âm tồn, QC, `near_expiry`, `stale_transit`) | Chính sách áp dụng nhất quán cho V3/V4, có kiểm toán khi đổi | P0 (`FL-03`) |
| `US-R4-V2-04` | Quản trị kho | Phân bổ/kiểm tra quyền theo kho/chi nhánh và bàn giao phạm vi cho Quản lý vận hành/Nhân sự vận hành | Đúng người làm đúng kho, tách nhiệm vụ, không lộ dữ liệu ngoài phạm vi | P0 (`FL-04`) |
| `US-R4-V2-05` | Quản trị kho | Tra cứu lô/hạn dùng/serial và khóa/mở khóa QC lô kèm lý do | Hàng kém chất lượng/chưa kiểm định không bị xuất/giữ hàng thường | P0 (`FL-05`) |
| `US-R4-V2-06` | Quản trị kho | Chuẩn bị kỳ kho và tồn đầu kỳ (nhập đầu kỳ từ SKU/UoM/lô/serial/bin) trước khi khóa kỳ | Tồn mở kỳ đúng, có sổ cái bất biến, đối chiếu được với kế toán | P0 (`FL-06`) |
| `US-R4-V2-07` | Quản trị kho | Khóa kỳ và mở khóa kỳ có lý do + người duyệt khác người khóa/người thao tác | Không sửa được số liệu kỳ đã khóa, mở khóa có kiểm soát SoD | P0 (`FL-07`) |
| `US-R4-V2-08` | Quản trị kho | Xử lý ngoại lệ master data (trùng mã, thiếu UoM/định mức, bin lạc cấu trúc, bin khóa, SKU ngừng dùng, sửa sai có audit) | Dữ liệu nền luôn đúng trước khi phát sinh giao dịch; sai sót đã ghi sổ được xử lý bằng điều chỉnh/đảo có kiểm toán | P0 (`FL-08`, `FL-10..12`) |
| `US-R4-V2-09` | Quản trị kho | Xem báo cáo chất lượng dữ liệu master và checklist thiết lập | Biết ngay kho/SKU/lô nào thiếu dữ liệu để xử lý trước khi vận hành | P0/P1 (`FL-09`, landing §3.3) |
| `US-R4-V2-10` | Quản trị kho | Thấy ngay khi đăng nhập: tình trạng cấu trúc kho, độ đầy đủ master data, chính sách áp dụng, bin khóa, việc cần làm | Không phải tự dò 10 màn/tab để tìm việc quản trị | P0 (§3.3) |

### 1.4. Ngữ cảnh sử dụng

- **Nơi làm việc:** văn phòng/điều hành kho (desktop) khi thiết lập danh mục, cấu hình chính sách, rà soát báo cáo, khóa kỳ; đôi khi ra kho (tablet/điện thoại) để đối chiếu bin/lô/trạng thái khi V4 báo lỗi.
- **Tần suất:** thiết lập ban đầu và mỗi khi mở kho/SKU/chi nhánh mới; rà soát hằng ngày (cảnh báo cấu hình, bin khóa, yêu cầu SKU mới); rà soát hằng tuần (chất lượng dữ liệu, chính sách, audit thay đổi); theo kỳ (chuẩn bị tồn đầu kỳ, khóa/mở kỳ).
- **Áp lực thời gian:** thao tác tiền kỳ/thời điểm khóa kỳ; khi V4 cần SKU/UoM/bin để nhập hàng về; khi phát hiện sai dữ liệu giữa ca; khi mở khóa kỳ phải có người duyệt khác (không thể tự làm một mình).
- **Rủi ro nếu chậm/sai:** tạo SKU thiếu UoM → nhập/xuất không ghi sổ được; khóa nhầm bin/không có bin mặc định → tắc cất/lấy hàng; đổi chính sách âm tồn/QC sai → sai tồn hoặc hàng chưa QC bị xuất; sửa master data đã có giao dịch → phá vỡ sổ cái; mở khóa kỳ không SoD → sửa được kỳ đã đóng.

---

## 2. Trách nhiệm, quyền hạn & ma trận quyền

### 2.1. Trách nhiệm chính và bàn giao

| Nhóm việc | V2 làm | Phối hợp | Đầu ra/bàn giao |
| :--- | :--- | :--- | :--- |
| Cấu trúc kho & vị trí | Tạo/cập nhật/vô hiệu kho; Zone/Rack/Bin; bin mặc định; khóa/mở khóa bin | V1 (module ACTIVE), V3/V4 (nhu cầu vị trí) | Kho active + cây vị trí hợp lệ; bin khóa có lý do |
| SKU & UoM | Tạo/cập nhật/vô hiệu SKU; UoM quy đổi; barcode; định mức; tracking mode | V3 (định mức), V4 (SKU thực tế), catalog (UoM/danh mục nếu có contract) | SKU sẵn sàng cho picker/nhập/xuất |
| Lô/serial & QC | Tra cứu lot/serial; QC hold/unhold lot có lý do | V4 (nhập/QC), V3 (xử lý hàng lỗi) | Lô BLOCKED/EXPIRED bị loại khỏi khả dụng |
| Chính sách & cảnh báo | Cấu hình policy tenant/kho; ngưỡng cảnh báo; rà soát hiệu lực | V1 (audit), V3/V4 (thực thi) | Policy có kiểm toán, landing hiển thị |
| Phân quyền & bàn giao | Đề nghị/kiểm tra role-permission-kho/chi nhánh; bàn giao V3/V4 | V1 (IAM/Core), Core (scope `warehouse_ids` nếu có) | Ma trận quyền rõ, SoD được chặn |
| Kỳ & tồn đầu kỳ | Chuẩn bị tồn đầu kỳ; tạo/khóa kỳ; đề nghị mở khóa có người duyệt | V3 (duyệt/điều chỉnh), Kế toán (đối chiếu), Checker | Kỳ khóa/mở khóa có audit; tồn đầu kỳ trên sổ cái |
| Chất lượng dữ liệu & ngoại lệ | Rà soát báo cáo, sửa master data có audit; chuyển xử lý điều chỉnh | V3 (điều chỉnh/đảo), V4 (báo lỗi) | Danh mục sạch; sai sót đã ghi sổ được xử lý đúng BR-W10/BR-W11 |

### 2.2. Ma trận 16 permission `inventory:*` hiện có (`plugins/inventory/plugin.json:79-96`, `ModuleRegistry.java:313-329`)

| Permission | Ý nghĩa (nhãn manifest) | V2 dùng (đề xuất) | Ghi chú/căn cứ backend & UI |
| :--- | :--- | :--- | :--- |
| `inventory:warehouse:read` | Xem kho và vị trí | Có | `GET /warehouses`, `/warehouses/{id}`, `/bins`, `/zones`; cần cho mọi màn V2 |
| `inventory:warehouse:manage` | Quản lý kho, Zone/Rack/Bin | Có (chủ sở hữu) | `POST/PUT/PATCH /warehouses*`, `/zones`, `/racks`, `/bins`, `/freeze`; UI nút lưu đang gộp với `sku:manage` (xem §9) |
| `inventory:sku:read` | Xem hàng hóa, lô, serial | Có | `GET /skus`, `/skus/{id}`, `/uoms`, `/lots`, `/serials` |
| `inventory:sku:manage` | Quản lý hàng hóa và UoM | Có (chủ sở hữu) | `POST/PUT/PATCH /skus*`, `/uoms`, `/lots/{id}/qc-hold` |
| `inventory:stock:read` | Xem tồn kho và báo cáo | Có | Cần để rà soát 5 chỉ số, tồn dưới Min, cận hạn, thẻ kho/XNT/Aging |
| `inventory:stock:write` | Ghi sổ tồn kho | **Không mặc định** | Thuộc V4/V3; nếu SME kiêm nhiệm phải cấp riêng, ghi rõ + chịu SoD; cấm dùng chung tài khoản |
| `inventory:reservation:manage` | Giữ hàng và giải phóng | **Không mặc định** | Thuộc V3/V4 (`InventoryReservationResource`) |
| `inventory:voucher:read` | Xem chứng từ kho | Có (chỉ đọc) | Đối chiếu phiếu liên quan SKU/kho khi xử lý dữ liệu/điều chỉnh |
| `inventory:voucher:manage` | Lập chứng từ kho | **Không mặc định** | V4; tránh V2 vừa tạo vừa duyệt (SoD) |
| `inventory:voucher:post` | Ghi sổ chứng từ kho | **Không mặc định** | V4; ghi sổ là đường `InventoryPostingService` |
| `inventory:voucher:approve` | Duyệt/đảo chứng từ kho | **Không mặc định** | V3/Checker; backend `ReversalService.reverse` có SoD `createdBy != actor` |
| `inventory:stocktake:manage` | Kiểm kê và chốt bù trừ | **Không mặc định** | V3/V4/Checker; nếu V2 cần lập kế hoạch kiểm kê thì cấp riêng theo `Q-R4-03` |
| `inventory:period:manage` | Khóa/mở kỳ kho | Có (khóa kỳ; mở khóa phải có người duyệt khác) | `POST /period-locks`, `POST /period-locks/{id}/unlock`; backend bắt buộc `checker_user_id` khác `closedBy` và khác actor (`ReversalService.java:200-204`) |
| `inventory:cost:view` | Xem giá vốn và thành tiền | **Không mặc định** | Chỉ Kế toán/Chủ DN; quyết định theo `Q-R4-05`; backend ẩn `unit_cost`/`stock_value` khi thiếu `hasPermission` (`InventoryPermissionGuard.java:56-58`, `ReportService`) |
| `inventory:audit:read` | Xem lịch sử duyệt và truy vết | Có (bắt buộc) | Cần để rà soát thay đổi master data; UI audit drawer hiện chỉ mở từ màn `stock` (xem §9) |
| `inventory:config:manage` | Cấu hình chính sách kho | Có (chủ sở hữu) | `GET/PUT /config` (`InventoryGovernanceResource.java:108-123`); chưa có UI |

Bổ sung [Đề xuất] — **không phải mã đã tồn tại**, không dùng trong AC hiện hành:
- Vai `INV_WAREHOUSE_ADMIN` (tenant-scoped) với tập quyền ở trên, thay vì dồn V2 vào `TENANT_ADMIN`. Lý do: `TENANT_ADMIN` hiện có toàn bộ quyền (gồm `voucher:post/approve`, `stock:write`, `cost:view`), dùng chung tài khoản sẽ phá SoD giữa V2 và V3/V4; guide 1.2 đang coi `TENANT_ADMIN` là “Quản trị kho” (§2.1) — cần PM/Chủ dự án chốt lại (`Q-R4-17`).
- Quyền đọc chính sách riêng [Đề xuất: `inventory:policy:read`] để V3/Kế toán xem policy mà không sửa; hiện chưa có mã này.
- Cần Core/IAM bổ sung projection phạm vi `warehouse_ids` cho người dùng (hiện `InventoryPermissionGuard.java:60-75` chỉ scope theo `branchIds`; `DEV-GUIDE-INV-001 §5` ghi “Scope `warehouse_ids` đầy đủ — To Do”; `TASK-685` Blocked cho user-directory) — [Đề xuất: dependency Core, không phải scope inventory].

### 2.3. Điểm SoD & kiểm soát kép

| Tình huống | Hiện trạng đã kiểm chứng | Yêu cầu V2 (đề xuất) |
| :--- | :--- | :--- |
| Tạo–duyệt chứng từ/phiếu | V2 không có `voucher:post`/`approve` mặc định; Stocktake/Reverse/Unlock có SoD backend | Không cấp kiêm tạo–duyệt cho cùng user; 403 `SOD_VIOLATION` phải hiển thị i18n rõ |
| Kiểm kê | Người đếm và người duyệt khác nhau (SOd/SodGuard; TR 4.7 guide §2.1) | V2 chỉ xem/rà soát, không tự duyệt kiểm kê |
| Mở khóa kỳ | `ReversalService.java:171-210`: bắt buộc lý do + `checker_user_id` UUID, checker ≠ `closedBy` và ≠ actor | UI dùng picker người duyệt (chờ `TASK-685`) hoặc nhập UUID có validate; không hiển thị UUID thô |
| Đảo chứng từ | `ReversalService.java:67`: `SodGuard.requireDistinct(createdBy, actorId, actorId)`; chặn nếu tồn sau đảo âm (`:77-88`) | V2 không mặc định có quyền duyệt/đảo; nếu có phải khác người tạo |
| Đổi `costingMethod` | `ReportService.java:523-525`: `sod(actorId, actorId, actorId, "CHANGE_COSTING_METHOD")` → **luôn** `SOD_VIOLATION`, không có đường duyệt thay thế | Cần chốt: khóa cứng AVCO trong Rework 4 hoặc bổ sung Maker-Checker (`Q-R4-05`, `Q-R4-18`) |
| Bật `allowNegativeStock` cấp kho | `MasterDataService.java:153-168`: chỉ audit UPDATE, không SoD/không yêu cầu checker | Đề xuất bắt buộc xác nhận/duyệt khi bật; hiện chưa có → [Cần bổ sung P1] |
| Khóa bin / QC hold / đổi trạng thái SKU | `freezeBin` (`MasterDataService.java:282-292`) không audit, bỏ qua `reason`; `qcHoldLot` có audit; `setSkuStatus` có audit `STATUS_CHANGE` | Mọi thay đổi phải audit before/after + lý do; freeze phải có hiệu lực nghiệp vụ (xem BR-R4-24) |

### 2.4. Phạm vi dữ liệu (tenant/chi nhánh/kho)

- **Tenant:** mọi truy vấn/mutation lấy `tenant_id` từ `TenantContext` (JWT đã xác thực), không nhận `tenantId` từ client; schema `public` + RLS fail-closed; không đọc chéo tenant (`InventoryPermissionGuard.java:36-50`, `DEV-GUIDE §3-§4`). BA **chưa chạy runtime** để kiểm chứng RLS trong phiên này.
- **Chi nhánh:** `branchIds` từ context được `InventoryPermissionGuard.requireWarehouse` dùng để chặn kho ngoài phạm vi (`:60-75`); tạo kho hiện **không** validate `branchId` tồn tại/thuộc phạm vi (DES-API 0.4 có nhắc `INV_BRANCH_INVALID` nhưng `InventoryErrorCode.java` không có mã này — xem §10.4).
- **Kho:** `warehouse_ids` theo từng người chưa có; V2 thấy tất cả kho trong tenant/chi nhánh của mình. Đây là khoảng trống `Q-R4-01/Q-R4-03` và dependency Core.

---

## 3. Điều hướng, màn hình & landing mong đợi theo vai

### 3.1. Nhóm chức năng theo V2 (đề xuất tổ chức menu/điều hướng)

- **Thiết lập:** Kho & vị trí (`warehouses` + Zone/Rack/Bin); Hàng hóa lưu kho/UoM (`skus`); Lô & Serial/QC; Chính sách kho & cảnh báo; Phân quyền kho & bàn giao.
- **Giám sát:** Trang điều hành Quản trị kho (landing); Chất lượng dữ liệu master; Tồn kho & cảnh báo (đọc); Thẻ kho/XNT/Aging (đọc).
- **Truy vết:** Lịch sử & truy vết (audit theo đối tượng: WAREHOUSE/SKU/LOT/VOUCHER...).
- **Giữ nguyên** 10 tab hiện có của `inventory-plugin-shell.component.ts:73-84` và tab strip để không phá deep-link/QA; bổ sung nhóm landing/checklist/chính sách/vị trí như mục `children` hoặc route con (DES-UI quyết định route/ID; BA chỉ nêu nhu cầu). Không thêm Modal; mọi drawer/step/filter nằm trên URL.

### 3.2. Đối chiếu 10 màn hiện tại (`inventory-screen-configs.ts:126-397`)

| # | Màn (key) | V2 dùng hiện tại | Khoảng trống chính cho V2 |
| :-- | :--- | :--- | :--- |
| 1 | `warehouses` | Xem/tạo kho tối thiểu (code, name, type) | Không chọn chi nhánh/`allow_negative_stock`/`require_qc`/`bin_mode` (UI hardcode `SIMPLE`); không sửa/status; không Zone/Rack/Bin/freeze; cột `branch_name` trắng; context “Chỉnh sửa” mở lại drawer đọc-only; không audit entity |
| 2 | `skus` | Xem/tạo SKU tối thiểu | Base UoM nhập tay + sinh UUID client; thiếu Multi-UoM, barcode, `category`, `min/max/safety_stock`, sửa/status; không UI lot/serial/QC hold |
| 3 | `stock` | Rà soát 5 chỉ số, lọc, 5 stat cards | `warehouse_id` text; tab `by-lot/by-serial` chưa đổi dữ liệu (`ReportService` bỏ qua `view`); không có lọc theo bin/zone |
| 4 | `receipts` | Đọc/giám sát (thuộc V4) | Không tạo phiếu nhập đầu kỳ/khác từ UI; không UI lô/HSD/serial/bin/QC |
| 5 | `issues` | Đọc/giám sát (thuộc V3/V4) | Không tạo phiếu xuất/điều chỉnh từ UI |
| 6 | `transfers` | Đọc/giám sát | Không tạo phiếu chuyển; `dispatch/receive` UI gửi `lines: []` |
| 7 | `stocktakes` | Xem phiên/đọc | Không tạo đợt/phân công/xem chênh lệch |
| 8 | `stock-card` | Đọc, lọc `from/to/sku_id/warehouse_id` | Các filter còn text; không chọn SKU/kho bằng picker |
| 9 | `reports` | Xem XNT/Aging; export | Export chỉ đổi `format` + toast, không tải file; chưa có báo cáo chất lượng dữ liệu master/định mức |
| 10 | `period-locks` | Tạo kỳ khóa, mở khóa | `checker_user_id` nhập UUID text; không audit kỳ; không hiển thị policy/ảnh hưởng trước khi khóa |

### 3.3. Landing mong đợi — “Điều hành Quản trị kho”

Khi V2 đăng nhập/mở module, cần thấy ngay (không phải bắt đầu ở `/stock` như hiện tại `DEFAULT_ROUTE='stock'` tại `inventory-plugin-shell.component.ts:14`):

1. **Tình trạng cấu trúc kho:** tổng kho ACTIVE/INACTIVE, kho theo chi nhánh/loại, kho theo `bin_mode`, số Zone/Rack/Bin, số bin `is_default`, kho chưa có bin hợp lệ; [Cần bổ sung: P0] thẻ tóm tắt; [P1] drill-down theo kho.
2. **Độ đầy đủ master data:** số SKU ACTIVE/INACTIVE, phân bố `tracking_mode` (NONE/LOT_EXPIRY/SERIAL), số SKU thiếu Base UoM/UoM quy đổi/`min/max/safety_stock`/barcode/category; [Cần bổ sung: P0] thẻ + link danh sách lỗi; [P1] báo cáo chi tiết/export file.
3. **Chính sách đang áp dụng:** giá trị cấp tenant (`costingMethod`, `allowNegativeDefault`, `requireQcDefault`, `nearExpiryDays`, `staleTransitDays`) + cấp kho (`allow_negative_stock`, `require_qc`, `bin_mode`); [Cần bổ sung: P0] hiển thị read-only + link cấu hình; [P1] lịch sử thay đổi chính sách.
4. **Bin bị khóa:** danh sách bin `is_frozen=true` kèm lý do/người/ngày (hiện `reason` không được lưu — cần bổ sung), link mở đúng kho/bin; [Cần bổ sung: P0].
5. **Checklist thiết lập:** các bước (tạo kho đúng chi nhánh/loại; cấu hình `bin_mode` + bin; tạo SKU + Base UoM + UoM quy đổi; định mức; chính sách; phân quyền V3/V4; tồn đầu kỳ; khóa kỳ) với trạng thái xong/chưa + CTA đi đúng màn hình; [Cần bổ sung: P0].
6. **Cảnh báo/việc cần chú ý:** SKU dưới Min, lô cận hạn/hết hạn còn tồn, chuyển kho in-transit quá ngưỡng (V2 thấy để điều chỉnh chính sách/chuyển V3), thay đổi chính sách gần đây; [P1] tích hợp `in-app-notification` (AC-16 hiện Not Run/Backlog).

### 3.4. Nguyên tắc trải nghiệm mục tiêu (đề xuất cho V2, hợp nhất bởi `ANL-S13-006`)

| Mã | Nguyên tắc (mức yêu cầu) |
| :--- | :--- |
| `UXP-R4-01` | **Task-first theo vai:** V2 có landing/checklist riêng; mọi thẻ/cảnh báo click được tới đúng đối tượng (deep-link + drawer/route state) |
| `UXP-R4-02` | **Form có hướng dẫn & lỗi theo trường:** nhãn i18n, tooltip ý nghĩa (`bin_mode`, `tracking_mode`, ngưỡng cảnh báo), lỗi inline từ `errors[]` và giữ dữ liệu đã nhập |
| `UXP-R4-03` | **Không giấu thao tác quan trọng sau chuỗi thao tác khó:** nút chính rõ, thao tác nguy hiểm (khóa kỳ, vô hiệu SKU/kho, freeze bin, QC hold, đổi policy) có bước xác nhận/“rá soát lại” route-driven, không dùng Modal |
| `UXP-R4-04` | **Bảng dữ liệu chuẩn ERP:** header/footer cố định, chỉ cuộn nội dung; lọc/sắp xếp/ẩn-hiện/đổi thứ tự cột/số hàng/trang đồng bộ URL; context menu chuột phải đầy đủ; click dòng = chi tiết; thao tác phụ trong context menu/3 chấm |
| `UXP-R4-05` | **Tìm/lọc bằng lựa chọn thực:** kho/SKU/lô/người duyệt dùng picker/date picker thay ô text UUID; cơ hội quét mã/barcode ở nơi phù hợp; trạng thái rỗng/đang tải/lỗi có hướng dẫn bước tiếp theo |
| `UXP-R4-06` | **Phản hồi tức thời & an toàn dữ liệu:** toast góc trên phải hoặc inline trong drawer (không đè footer), `role=alert/status`, TTL hợp lý; thao tác ghi phải có xác nhận, không tự gửi khi thiếu quyền |
| `UXP-R4-07` | **Mobile dùng được tại hiện trường:** touch target `>= 40px`, safe-area, `overflow=0` tại `390×844`, bảng cuộn ngang có kiểm soát, drawer/route state giữ khi F5/Back; V2 trên mobile chủ yếu tra cứu/duyệt nhanh/xem checklist |
| `UXP-R4-08` | **Nhất quán ngôn ngữ & truy vết:** 100% i18n `vi/en` parity, tiếng Việt có dấu, Zero-Emoji, không UUID/ISO thô trên UI, ngày `dd/MM/yyyy HH:mm`, stable ID `inventory-<screen>-<element>[-<key>]` (DES-UI chốt ID), không raw key/console.error |

---

## 4. Luồng công việc thực tế, nhịp vận hành & phối hợp

### 4.1. Nhịp ngày/tuần/tháng và kỳ kho

| Nhịp | Công việc V2 | Đầu ra/kiểm chứng |
| :--- | :--- | :--- |
| Đầu ngày | Xem landing: cảnh báo cấu trúc/lô cận hạn/tồn dưới Min; xử lý yêu cầu SKU/UoM mới từ V3/V4; kiểm tra bin khóa; rà soát thay đổi policy trong 24h | Việc cần làm trong ngày, cập nhật master data kịp trước luồng nhận/xuất |
| Trong ngày | Trả lời/khắc phục lỗi master data V4 gặp (trùng mã, thiếu UoM, bin lạc cấu trúc, SKU ngừng dùng); QC hold/unhold lô theo báo cáo; xác nhận quyền cho người mới | Dữ liệu đúng cho giao dịch đang chạy; audit ghi nhận |
| Cuối ngày | Đối chiếu nhanh tồn dưới Min/cận hạn, bin khóa mới, lỗi chưa xử lý; ghi chú bàn giao | Danh sách tồn đọng cho ca/ngày sau |
| Hằng tuần | Rà soát chất lượng dữ liệu master (SKU thiếu UoM/định mức/barcode; kho thiếu bin; lô hết hạn còn tồn; SKU INACTIVE còn tồn); rà soát chính sách & audit; dọn yêu cầu SKU mới | Báo cáo chất lượng dữ liệu, kế hoạch sửa |
| Hằng tháng/kỳ | Trước khóa kỳ: kiểm tra chứng từ/điều chỉnh, chuẩn bị tồn đầu kỳ, xác nhận policy; khóa kỳ; phối hợp Checker mở kỳ khi cần; sau kỳ rà soát sai lệch master data | Kỳ khóa có audit; tồn đầu kỳ khớp sổ cái; biên bản mở khóa |

### 4.2. Đầu ca/giữa ca/cuối ca và bàn giao V2

V2 không trực ca như V4 nhưng cần **bàn giao trạng thái quản trị** khi đổi người trực/đổi quản lý: (a) đầu ca: chốt danh sách thay đổi policy/bin khóa/SKU mới chưa xong; (b) giữa ca: xử lý yêu cầu master data và lô QC; (c) cuối ca: tổng kết việc chưa xử lý, lỗi đang chờ V3/V4 phản hồi, kỳ sắp khóa. Yêu cầu UI: checklist/landing giữ trạng thái theo dữ liệu thật, không phải ghi chú rời; có thể in/xuất danh sách bàn giao (P1).

### 4.3. Phối hợp liên vai và luồng bất thường

- **V2 ↔ V1:** V1 bật module `inventory` (`tenant_modules`/ModuleRegistry), tạo tenant/user/role, xem audit/backup; V2 không tự bật/tắt module, không tự sửa Core IAM. Nếu module `inventory` không ACTIVE → API trả `403 MODULE_DISABLED_FOR_TENANT` (theo `DEV-GUIDE §3`), V2 cần thấy thông báo rõ thay vì màn trắng.
- **V2 ↔ V3:** V2 đặt chính sách/định mức/cấu trúc; V3 duyệt ngoại lệ, xử lý lệch/thiếu/thừa, điều chỉnh/đảo, giám sát KPI. V2 không tự duyệt chứng từ; khi phát hiện sai đã ghi sổ, chuyển V3 xử lý bằng chứng từ điều chỉnh/đảo.
- **V2 ↔ V4:** V4 báo lỗi master data/thiếu bin/thiếu UoM; V2 sửa nhanh, có phản hồi trạng thái. V4 dùng SKU picker/bin/lô/serial trong luồng nhập/xuất/kiểm kê.
- **V2 ↔ Kế toán:** đối chiếu thẻ kho/XNT/Aging, giá vốn (nếu được cấp `cost:view`), kỳ khóa.
- **Luồng bất thường:** trùng mã; thiếu Base UoM/UoM quy đổi; thiếu định mức; `bin_mode` yêu cầu vị trí nhưng chưa có bin; bin chưa thuộc zone/rack; bin bị khóa; SKU ngừng dùng còn tồn/chứng từ dở; sửa master data sau khi đã phát sinh giao dịch; đổi policy giữa kỳ; mở khóa kỳ khi thiếu người duyệt/trùng người khóa; mất phạm vi chi nhánh/kho.

---

## 5. Từng luồng end-to-end (`FL-R4-V2-xx`)

> Quy ước: mỗi luồng ghi rõ mục tiêu, kích hoạt, tiền điều kiện, các bước (tác nhân → hành động/UI mong đợi → dữ liệu vào → hệ thống/phản hồi/trạng thái → thông báo/lỗi), hậu điều kiện, bàn giao, BR và phân loại **[Hiện có]** / **[Cần bổ sung: P0|P1|P2]**. P0 = khả thi trong một đợt Rework 4 trên monolith. Mọi luồng tuân thủ bất biến: sổ cái bất biến, 5 chỉ số (`on_hand/reserved/available/in_transit/incoming`), reservation, FEFO/FIFO/lot/serial, reversal, period lock, audit, SoD, tenant/RLS, RBAC; không dùng Modal, giữ route/drawer state trên URL.

### Bảng tổng hợp

| Mã | Tên luồng | Ưu tiên | Phân loại hiện có | Bàn giao |
| :--- | :--- | :---: | :--- | :--- |
| `FL-R4-V2-01` | Thiết lập cấu trúc kho & vị trí (Kho → Zone → Rack → Bin, bin mặc định, khóa bin) | P0 | [Hiện có: một phần API; UI tối thiểu] + [Cần bổ sung: P0] | V4 nhập/xuất theo bin; V3 giám sát |
| `FL-R4-V2-02` | Tạo & bảo trì SKU, Base UoM, Multi-UoM, định mức | P0 | [Hiện có: API đủ; UI tối thiểu] + [Cần bổ sung: P0] | V4 dùng SKU/UoM; V3 theo dõi định mức |
| `FL-R4-V2-03` | Cấu hình chính sách lưu kho & cảnh báo (tenant + kho) | P0 | [Hiện có: API config; chưa UI/audit] + [Cần bổ sung: P0] | V3/V4 thực thi; V1 audit |
| `FL-R4-V2-04` | Phân quyền theo kho/chi nhánh & bàn giao cho V3/V4 | P0 | [Hiện có: permission + branch scope; thiếu `warehouse_ids`/UI] + [Cần bổ sung: P0] | V3/V4 vận hành; V1 cấp role |
| `FL-R4-V2-05` | Quản lý lô, hạn dùng, serial & trạng thái QC | P0 | [Hiện có: API lots/serials/qc-hold] + [Cần bổ sung: P0 UI] | V4 nhập/xuất đúng lô; V3 xử lý hàng lỗi |
| `FL-R4-V2-06` | Chuẩn bị kỳ kho & tồn đầu kỳ | P0 | [Hiện có: API receipt OPENING_BALANCE; chưa UI, chưa lô/serial đầy đủ] + [Cần bổ sung: P0] | V3 duyệt; Kế toán đối chiếu; V4 dùng tồn |
| `FL-R4-V2-07` | Khóa kỳ & mở khóa kỳ (có người duyệt, SoD) | P0 | [Hiện có: API + SoD backend; UI thiếu picker/audit] + [Cần bổ sung: P0] | V3/V4 không ghi sổ kỳ khóa; Kế toán xem |
| `FL-R4-V2-08` | Xử lý ngoại lệ master data & sửa sai có kiểm toán | P0 | [Hiện có: API update/status/audit; UI thiếu] + [Cần bổ sung: P0] | V3 điều chỉnh/đảo; V4 thao tác tiếp |
| `FL-R4-V2-09` | Báo cáo chất lượng dữ liệu master & checklist thiết lập | P0 (checklist) / P1 (báo cáo/export) | [Cần bổ sung: P0/P1] | V2 xử lý; V3 nhận cảnh báo; V1 audit |
| `FL-R4-V2-10` | Ngoại lệ — Trùng mã khi tạo/sửa (kho, SKU, zone, rack, bin) | P0 | [Hiện có: API 409 + mã lỗi; UI chỉ toast] + [Cần bổ sung: P0 lỗi theo trường] | V2 sửa; V4 chờ dữ liệu đúng |
| `FL-R4-V2-11` | Ngoại lệ — Vô hiệu hóa kho/SKU còn tồn hoặc bin khóa bị dùng | P0 | [Hiện có: API chặn `INV_WAREHOUSE_HAS_STOCK`/`INV_SKU_HAS_STOCK`; bin khóa chưa enforce] + [Cần bổ sung: P0] | V3/V4 xử lý tồn; V2 hoàn tất trạng thái |
| `FL-R4-V2-12` | Ngoại lệ — Thay đổi nhạy cảm bị chặn bởi SoD/kỳ khóa/quyền | P0 | [Hiện có: `SOD_VIOLATION`, `ERR_PERIOD_CLOSED`, 403; UI cần thông báo rõ] + [Cần bổ sung: P0] | V2 đề nghị người duyệt; V3/Checker xử lý |

### `FL-R4-V2-01` — Thiết lập cấu trúc kho & vị trí (P0)

- **Mục tiêu:** tạo kho đúng chi nhánh/loại/`bin_mode`, bảo đảm có vị trí lưu hợp lệ trước khi V4 nhập hàng.
- **Kích hoạt:** V2 mở landing → “Tạo kho” hoặc “Cấu hình vị trí” của một kho.
- **Tiền điều kiện:** module `inventory` ACTIVE; có `warehouse:read/manage`; chi nhánh tồn tại trong tenant (nếu chọn); chưa có kỳ ảnh hưởng bước tạo (tạo kho không ghi sổ).
- **Các bước:**
  1. V2 mở form tạo kho (drawer route `?drawer=create`, không Modal): code, name, name_en (nếu có), chọn chi nhánh, `warehouse_type` (PHYSICAL/QUARANTINE/VIRTUAL_TRANSIT/CONSIGNMENT), `bin_mode` (NONE/SIMPLE/FULL_TREE), `allow_negative_stock`, `require_qc` → lưu.
  2. Hệ thống kiểm tra tenant context, mã kho duy nhất theo tenant (`INV_WAREHOUSE_CODE_EXISTS`), chi nhánh hợp lệ (đề xuất validate); tạo kho ACTIVE; nếu `bin_mode=NONE` tạo bin `DEFAULT` (`is_default=true`) theo `MasterDataService.java:146-148,509-521`.
  3. V2 mở “Vị trí kho”: tạo Zone (code, name, sort_order) → Rack (code, name) → Bin (chọn Zone/Rack, code, name); hệ thống kiểm tra mã duy nhất theo phạm vi và chuỗi hợp lệ (zone/rack thuộc kho; rack thuộc zone; bin thuộc zone/rack — hiện backend **chưa** kiểm tra đủ, xem BR-R4-23).
  4. V2 chọn bin → khóa/mở khóa, nhập lý do → hệ thống lưu `is_frozen`, audit, thông báo; bin khóa hiển thị badge và cảnh báo trên landing.
  5. Hệ thống cập nhật tình trạng cấu trúc trên landing/checklist; thông báo thành công/lỗi kèm trường lỗi.
- **Hậu điều kiện:** kho + vị trí hợp lệ, active; bin mặc định/khóa rõ ràng; audit có bản ghi.
- **Bàn giao:** V4 chọn bin khi nhập/cất/lấy/kiểm kê; V3 giám sát; V1 không cần thao tác.
- **BR:** `BR-R4-21`, `BR-R4-22`, `BR-R4-23`, `BR-R4-24`, `BR-R4-32`.
- **Hiện trạng/độ phủ (đã kiểm chứng code):** UI `createWarehouse()` gửi `bin_mode:'SIMPLE'`, không gửi `branch_id`/`allow_negative_stock`/`require_qc` (`inventory-list-screen.component.ts:913-923`); backend tạo bin mặc định chỉ khi `bin_mode == NONE` (`MasterDataService.java:146-148`) ⇒ kho tạo từ UI hiện **không có bin nào**; không có UI Zone/Rack/Bin/freeze; `freezeBin` chưa audit, chưa enforce khi cất/lấy (`MasterDataService.java:282-292`; grep `isFrozen` chỉ thấy lưu/đọc). **[Cần bổ sung: P0]**

### `FL-R4-V2-02` — Tạo & bảo trì SKU, Base UoM, Multi-UoM, định mức (P0)

- **Mục tiêu:** SKU đầy đủ để nhập/xuất quy đổi đúng Base UoM, theo dõi đúng chế độ truy xuất và cảnh báo định mức.
- **Kích hoạt:** V2 mở `skus` → “Tạo hàng hóa”, hoặc từ checklist/yêu cầu V3/V4.
- **Tiền điều kiện:** `sku:read/manage`; danh mục UoM/danh mục available (hoặc fallback nhập mã UoM khi contract catalog chưa sẵn sàng — `TASK-683` Blocked).
- **Các bước:**
  1. V2 nhập `sku_code`, `name`, `name_en`, `barcode`, chọn category (nếu có), chọn `tracking_mode` (NONE/LOT_EXPIRY/SERIAL), chọn/danh sách Base UoM, thêm UoM quy đổi (uom_code, `conversion_factor > 0`, `is_base` đúng 1 dòng), `min_qty`, `max_qty`, `safety_stock`.
  2. Hệ thống validate: mã duy nhất theo tenant (`INV_SKU_CODE_EXISTS`); có Base UoM và ít nhất một `SkuUom` `is_base=true` khớp `base_uom_id`; hệ số `> 0` (`INV_UOM_CONVERSION_MISSING`, `INV_BASE_UOM_CONFLICT`, `INV_UOM_DUPLICATE`); định mức không âm và `min <= max` (đề xuất kiểm tra, hiện backend chưa validate — BR-R4-26); tạo SKU ACTIVE.
  3. V2 mở chi tiết SKU (`?drawer=sku&id=...`): xem Base UoM, danh sách UoM, định mức, barcode; sửa name/min/max/safety/category → `PUT /skus/{id}` sinh audit trước/sau.
  4. V2 vô hiệu hóa SKU: nếu còn `on_hand_qty <> 0` → chặn `INV_SKU_HAS_STOCK` (409); nếu hợp lệ → INACTIVE, giữ lịch sử, audit `STATUS_CHANGE`; SKU INACTIVE không còn được chọn cho giao dịch mới.
  5. Không cho đổi `tracking_mode` sau khi đã có giao dịch (`UpdateSkuRequest` không có trường này; BR-W03/BR-R4-25); UI hiển thị rõ lý do.
- **Hậu điều kiện:** SKU + UoM + định mức đúng; lịch sử thay đổi có audit.
- **Bàn giao:** V4 dùng SKU picker (code/tên/UoM/tracking); V3 theo dõi định mức/cảnh báo.
- **BR:** `BR-R4-22`, `BR-R4-25`, `BR-R4-26`, `BR-R4-27`, `BR-R4-32`.
- **Hiện trạng (đã kiểm chứng):** UI `createSku()` sinh `base_uom_id = newUuid()` phía client, chỉ gửi 1 UoM base, không gửi `min_qty/max_qty/safety_stock/barcode/category_id` (`inventory-list-screen.component.ts:925-948,1219-1228`); backend `CreateSkuRequest` và `MasterDataService.java:321-361` hỗ trợ đầy đủ; `skus` UI không có sửa/status/UoM/lot/serial. **[Cần bổ sung: P0]**

### `FL-R4-V2-03` — Cấu hình chính sách lưu kho & cảnh báo (P0)

- **Mục tiêu:** policy tenant/kho rõ ràng, có hiệu lực ngay cho V3/V4 và có kiểm toán/SoD khi đổi.
- **Kích hoạt:** V2 mở “Chính sách kho” từ landing/menu; hoặc sau khi V3/V4 báo chính sách chưa phù hợp.
- **Tiền điều kiện:** `config:manage` cho policy tenant; `warehouse:manage` cho policy kho; kỳ hiện hành (policy không phụ thuộc kỳ khóa trừ khi có quy định riêng).
- **Các bước:**
  1. Hệ thống hiển thị `GET /config` (costingMethod, allowNegativeDefault, requireQcDefault, nearExpiryDays, staleTransitDays) + policy từng kho (`allow_negative_stock`, `require_qc`, `bin_mode`, `warehouse_type`) và giải thích tác động bằng i18n/tooltip.
  2. V2 sửa giá trị được phép → lưu (`PUT /config` hoặc `PUT /warehouses/{id}`); validate kiểu/ngưỡng (boolean, số ngày >= 0, costingMethod thuộc enum).
  3. Hệ thống ghi audit before/after (hiện `putConfig` **chưa** audit; `updateWarehouse` có audit), thông báo thành công; F5 giữ drawer/route trạng thái.
  4. Thay đổi `costingMethod`: hiện `ReportService.java:523-525` luôn trả `SOD_VIOLATION` khi đổi — UI hiển thị thông báo tiếng Việt rõ, không đổi dữ liệu; chờ chốt `Q-R4-05/Q-R4-18` cho quy trình duyệt hoặc khóa AVCO.
  5. Bật `allowNegativeStock` cấp kho: yêu cầu xác nhận rõ rủi ro; đề xuất thêm người duyệt khác (Maker-Checker) — hiện **chưa có**, đánh dấu [Cần bổ sung: P1].
  6. Hệ thống áp dụng policy vào luồng V4/V3: nhập/QC (`requireQc` hiện chỉ kích hoạt với `LOT_EXPIRY`, `ReceiptService.java:227-236`), ghi sổ âm tồn (`allowNegativeStock`; `VIRTUAL_TRANSIT` và serial luôn chặn — `InventoryPostingService.java:139-154,167-175`), ngưỡng cận hạn/transit (đề xuất thay hằng 7/3 ngày bằng cấu hình — P1).
- **Hậu điều kiện:** policy lưu (Redis `inventory:config:<tenant>` theo backend), có hiệu lực; audit ghi nhận; landing phản ánh.
- **Bàn giao:** V3/V4 thực thi theo policy; V1/Kế toán kiểm tra.
- **BR:** `BR-R4-28`, `BR-R4-29`, `BR-R4-31`, `BR-R4-32`; cũ: `BR-W05`, `BR-W15`, `BR-W16`.
- **Hiện trạng:** backend `/config` có (`InventoryGovernanceResource.java:108-123`), lưu Redis (`ReportService.java:520-565`), không có UI, không audit, `nearExpiryDays` là `JsonNode` (đang rỗng mặc định) trong khi report dùng `plusDays(7)` cứng (`RAW-S13-002` GAP-R4-11). **[Cần bổ sung: P0 UI đọc/ghi + audit; P1 approval/ngưỡng cấu hình]**

### `FL-R4-V2-04` — Phân quyền theo kho/chi nhánh & bàn giao V3/V4 (P0)

- **Mục tiêu:** đúng người–đúng kho–đúng quyền, tách nhiệm vụ, bàn giao rõ trước khi vận hành.
- **Kích hoạt:** khi mở kho/chi nhánh mới, thêm nhân sự, hoặc rà soát định kỳ.
- **Tiền điều kiện:** V1 đã tạo tenant/user/role; module ACTIVE; `warehouse:read`; Core/IAM user-directory nếu muốn chọn người (`TASK-685` Blocked).
- **Các bước:**
  1. V2 mở “Phân quyền kho” xem ma trận V1–V4 ↔ 16 permission và phạm vi chi nhánh/kho; thấy người dùng/role hiện có (nếu API Core/IAM sẵn sàng; nếu chưa, hiển thị hướng dẫn đề nghị V1 cấp).
  2. V2 đề nghị/gán role cho V3/V4 theo chi nhánh/kho; hệ thống kiểm tra SoD (không gán đồng thời tạo + duyệt cùng người/nhiệm vụ), ghi nhận thay đổi/audit (nếu nằm trong phạm vi Core/IAM thì ghi dependency).
  3. V2 kiểm tra hiệu lực: user V4 thấy màn/nút đúng quyền; màn không quyền bị chặn 403 (`INV_FORBIDDEN`/`COMMON_PERMISSION_REQUIRED`) kèm thông báo i18n; backend `@RequirePermission` là lớp chặn cuối (không thay bằng ẩn nút).
  4. V2 bàn giao: danh sách kho/chi nhánh, policy đang áp dụng, bin khóa, việc còn mở; checklist “đã phân quyền”.
- **Hậu điều kiện:** V3/V4 có quyền đúng phạm vi; không lộ dữ liệu ngoài chi nhánh/kho.
- **Bàn giao:** V3/V4 vận hành; V1 quản lý user/role; V2 không tự sửa Core IAM.
- **BR:** `BR-R4-21`, `BR-R4-31`, `BR-R4-32`.
- **Hiện trạng:** `InventoryPermissionGuard.java:60-75` scope theo `branchIds`; `warehouse_ids` To Do (`DEV-GUIDE §5`); user-directory `TASK-685` Blocked; guide 1.2 §2.1 dùng role `TENANT_ADMIN`/`INV_WAREHOUSE_STAFF`/`INV_CHECKER`/`INV_ACCOUNTANT` chưa có `INV_WAREHOUSE_ADMIN`. **[Cần bổ sung: P0 hiển thị ma trận/kiểm tra; P1 UI gán quyền nếu Core/IAM mở contract]**

### `FL-R4-V2-05` — Quản lý lô, hạn dùng, serial & trạng thái QC (P0)

- **Mục tiêu:** kiểm soát hàng theo lô/HSD/serial và QC; hàng chưa đạt/khóa không bị xuất/giữ thường.
- **Kích hoạt:** V2 mở “Lô & Serial”; nhận báo cáo hàng lỗi từ V4/V3; rà soát cận hạn.
- **Tiền điều kiện:** `sku:read/manage`; SKU `LOT_EXPIRY`/`SERIAL`; có lô/serial từ nhập kho (seeded/real).
- **Các bước:**
  1. V2 mở danh sách lô: lọc theo SKU, `qc_status`, hạn dùng; xem `lot_no`, `expiry_date`, `qc_status` (PENDING/PASS/FAIL/BLOCKED/EXPIRED), `unit_cost` chỉ khi có `cost:view`; phân trang/lọc/sort/cột theo URL.
  2. V2 xem serial theo SKU/trạng thái (`IN_STOCK/RESERVED/IN_TRANSIT/ISSUED/DISPOSED/RETURNED`)/`serial_no`; không sửa trạng thái serial thủ công (thuộc giao dịch).
  3. V2 chọn lô → Khóa QC (hold) hoặc Mở khóa: bắt buộc lý do; hệ thống kiểm tra quyền/tenant, ghi audit `QC` before/after, cập nhật trạng thái (`BLOCKED` hoặc `PASS` theo `MasterDataService.java:443-457`), thông báo.
  4. Hệ thống bảo đảm lô BLOCKED/EXPIRED/FAIL không được dùng cho giữ hàng/xuất thường (BR-W07, BR-R4-33); lô cận hạn cảnh báo theo ngưỡng; V2 không sửa hạn dùng đã ghi nhận, chỉ xử lý qua chứng từ của V3/V4.
  5. V2 chuyển V3/V4 danh sách lô FAIL/EXPIRED còn tồn để xử lý (trả NCC/hủy/điều chỉnh).
- **Hậu điều kiện:** trạng thái QC lô đúng, audit đầy đủ; khả dụng phản ánh đúng.
- **Bàn giao:** V4 nhập lô/HSD/serial đúng; V3 xử lý hàng lỗi; Kế toán xem giá trị nếu có quyền.
- **BR:** `BR-R4-33`, `BR-R4-30`, `BR-R4-32`; cũ: `BR-W07`.
- **Hiện trạng:** API `GET /lots`, `GET /serials`, `POST /lots/{id}/qc-hold` có (`InventoryMasterDataResource.java:220-252`), không UI; `qcHoldLot` có audit; UI nhập hiện không gửi `lotNo/expiryDate/serialIds/binId` (`inventory-list-screen.component.ts:985-1002`). **[Cần bổ sung: P0 UI danh sách + hold; P1 ngưỡng cận hạn cấu hình]**

### `FL-R4-V2-06` — Chuẩn bị kỳ kho & tồn đầu kỳ (P0)

- **Mục tiêu:** tồn đầu kỳ đúng, qua sổ cái bất biến, trước khi khóa kỳ.
- **Kích hoạt:** đầu kỳ/mở kho mới/chuyển đổi; V2 mở “Kỳ kho & tồn đầu kỳ”.
- **Tiền điều kiện:** kỳ chưa khóa tới thời điểm ghi sổ; kho active; SKU active; `voucher:manage`/`post` (hoặc phân công người có quyền lập/ghi sổ); bin hợp lệ nếu `bin_mode` yêu cầu.
- **Các bước:**
  1. V2 kiểm tra trạng thái kỳ (`GET /period-locks`) và chọn nguồn tồn đầu kỳ: tạo phiếu `OPENING_BALANCE` (hoặc nhập từ đợt kiểm kê/phiếu khác).
  2. V2 nhập dòng: SKU, UoM, số lượng, đơn giá (nếu có quyền), lô + HSD (nếu `LOT_EXPIRY`), serial (nếu `SERIAL`), bin (nếu áp dụng); hệ thống validate từng dòng và hiển thị lỗi theo trường/dòng.
  3. V2 gửi phiếu (nếu quyền) hoặc trình người có quyền; backend áp dụng `requireQc` (nếu bật) và ghi sổ qua `InventoryPostingService` (5 chỉ số, ledger, AVCO); chặn nếu kỳ khóa (`ERR_PERIOD_CLOSED`).
  4. Hệ thống phản hồi kết quả, cập nhật checklist “tồn đầu kỳ”; thông báo cho V3/Kế toán.
- **Hậu điều kiện:** tồn đầu kỳ trên sổ cái/5 chỉ số; chứng từ POSTED bất biến.
- **Bàn giao:** V3 duyệt/điều chỉnh nếu cần; Kế toán đối chiếu thẻ kho/XNT; V4 dùng tồn.
- **BR:** `BR-R4-25`, `BR-R4-28`, `BR-R4-30`, `BR-R4-33`; cũ: `BR-W02`, `BR-W10`, `BR-W11`.
- **Hiện trạng:** backend `POST /receipts` nhận `voucher_type=OPENING_BALANCE` và dòng có `lotNo/expiryDate/serialIds` (`InventoryRequestDtos.java:65-76`, `ReceiptService`); UI `receipts` không có action tạo (`inventory-screen-configs.ts:232`), drawer chỉ nhận trên phiếu có sẵn, không gửi lot/serial/bin. **[Cần bổ sung: P0]**

### `FL-R4-V2-07` — Khóa kỳ & mở khóa kỳ (P0)

- **Mục tiêu:** chốt số liệu kỳ, chặn ghi sổ/đảo vào kỳ đã khóa; mở khóa có lý do và người duyệt khác.
- **Kích hoạt:** cuối tháng/kỳ; hoặc yêu cầu mở khóa do sai sót.
- **Tiền điều kiện:** `period:manage`; với mở khóa cần người duyệt (checker) khác người đóng kỳ và khác người thao tác, tồn tại trong tenant.
- **Các bước:**
  1. V2 mở `period-locks` → “Khóa kỳ”: nhập `period_month`, `closed_until` (date picker); hệ thống hiển thị cảnh báo tác động (mọi chứng từ/đảo có `posting_at <= closed_until` bị chặn).
  2. Hệ thống kiểm tra trùng kỳ (`INV_PERIOD_OVERLAP`), tạo `PeriodLock` với `closed_by=actor`, phát outbox `inventory.period.closed`, audit; thông báo thành công.
  3. V2 xem danh sách kỳ (tháng, `closed_until`, trạng thái ACTIVE/UNLOCKED, ngày đóng/mở, người duyệt).
  4. Mở khóa: nhập lý do + chọn người duyệt (picker; fallback ô UUID có validate nếu user-directory chưa có); hệ thống validate lý do (`INV_PERIOD_UNLOCK_REASON_REQUIRED`), checker UUID hợp lệ, SoD checker ≠ `closed_by` và ≠ actor (`SOD_VIOLATION`); lưu `unlocked_at`, lý do, người duyệt.
  5. Mọi ghi sổ/đảo trong kỳ khóa bị backend trả `ERR_PERIOD_CLOSED`; UI hiển thị thông báo i18n, giữ dữ liệu nhập, không mất form.
- **Hậu điều kiện:** kỳ đóng/mở có audit; số liệu kỳ khóa bất biến; mở khóa có SoD.
- **Bàn giao:** V3/V4 không ghi sổ trong kỳ khóa; Kế toán đối chiếu; V1 rà soát audit.
- **BR:** `BR-R4-30`, `BR-R4-31`, `BR-R4-32`; cũ: `BR-W11`, `BR-W15`.
- **Hiện trạng:** backend có `POST /period-locks`/`unlock` + SoD (`ReversalService.java:145-210`; BUG-355 đã xử lý validate checker); UI drawer period có form khóa + unlock với `checker_user_id` text (`inventory-list-screen.component.html:682-697`), `periodUnlockMode` dựa `isUuid(drawerId)` (`inventory-list-screen.component.ts:159-161`); không audit cho khóa/mở kỳ trong code đã đọc (chỉ outbox `PERIOD_CLOSED`); chưa có picker người duyệt. **[Cần bổ sung: P0 picker/lỗi field/audit; P1 workflow]**

### `FL-R4-V2-08` — Xử lý ngoại lệ master data & sửa sai có kiểm toán (P0)

- **Mục tiêu:** phát hiện và xử lý sai master data đúng cách, không phá sổ cái; sai sót đã ghi sổ chuyển điều chỉnh/đảo.
- **Kích hoạt:** lỗi validate khi tạo/sửa; cảnh báo trên landing/báo cáo chất lượng dữ liệu; V3/V4 báo.
- **Tiền điều kiện:** quyền tương ứng (`warehouse:manage`/`sku:manage`/`config:manage`); với điều chỉnh đã ghi sổ cần quyền `voucher:approve` (V3/Checker).
- **Các bước:**
  1. V2 mở đúng bản ghi từ cảnh báo/danh sách (deep-link `?drawer=...&id=...`), xem nguyên nhân và phạm vi ảnh hưởng (có giao dịch chưa, còn tồn không).
  2. Nếu chưa phát sinh giao dịch: sửa trực tiếp (SKU UoM/định mức, kho branch/policy, bin cấu trúc, QC hold); hệ thống validate, ghi audit before/after, thông báo; giữ dữ liệu form khi lỗi.
  3. Nếu đã ghi sổ: không sửa/xóa chứng từ POSTED/ledger (BR-W10); V2 chuyển V3 tạo chứng từ điều chỉnh/đảo có lý do; hệ thống kiểm tra kỳ, tồn sau đảo không âm (`ERR_REVERSAL_WOULD_NEGATIVE`), SoD.
  4. Nếu trùng mã: đổi mã mới hoặc dùng bản ghi hiện có; nếu SKU ngừng dùng: chọn SKU thay thế; nếu bin lạc cấu trúc: sửa cấu trúc/tạo bin đúng (chờ API update/validate — xem §9/§10.4).
  5. Ghi nhận kết quả xử lý vào checklist/lịch sử; thông báo V3/V4 biết dữ liệu đã sẵn sàng.
- **Hậu điều kiện:** dữ liệu nền đúng; mọi thay đổi có audit; sai sót đã ghi sổ được xử lý bằng chứng từ mới.
- **Bàn giao:** V3 điều chỉnh/đảo; V4 tiếp tục thao tác; Kế toán đối chiếu.
- **BR:** `BR-R4-22`, `BR-R4-27`, `BR-R4-30`, `BR-R4-32`; cũ: `BR-W03`, `BR-W10`, `BR-W11`, `BR-W16`.
- **Hiện trạng:** API update/status/zone/rack/bin/freeze/QC hold có; UI chưa có đa số; audit thiếu ở `freezeBin`/`putConfig`; context “Chỉnh sửa” trên warehouse/SKU mở drawer đọc-only (`inventory-list-screen.component.ts:152-155,660-664`). **[Cần bổ sung: P0]**

### `FL-R4-V2-09` — Báo cáo chất lượng dữ liệu master & checklist thiết lập (P0 checklist / P1 báo cáo)

- **Mục tiêu:** nhìn thấy ngay dữ liệu nền thiếu/sai và mức độ sẵn sàng vận hành.
- **Kích hoạt:** mở từ landing; rà soát hằng tuần/trước khóa kỳ.
- **Tiền điều kiện:** `warehouse:read`, `sku:read`, `stock:read`; dữ liệu nền hiện có.
- **Các bước:**
  1. Hệ thống hiển thị checklist thiết lập (kho, vị trí, SKU/UoM/định mức, chính sách, phân quyền, tồn đầu kỳ, kỳ) với trạng thái xong/chưa và CTA.
  2. Hệ thống tổng hợp báo cáo chất lượng dữ liệu: kho thiếu bin hợp lệ; bin lạc zone/rack; SKU thiếu Base UoM/SkuUom/định mức/barcode/category; SKU INACTIVE còn tồn; lô EXPIRED/BLOCKED còn on-hand; lô cận hạn; kỳ chưa đóng; thay đổi chính sách gần đây.
  3. V2 lọc/sắp xếp/ẩn-hiện cột/số hàng/trang (URL state); click dòng → mở đúng bản ghi để sửa; trạng thái rỗng/đang tải/lỗi rõ ràng.
  4. Xuất CSV/XLSX thực tế (P1 — backend có `/reports/xnt/export` cho XNT; báo cáo chất lượng dữ liệu cần endpoint riêng hoặc tổng hợp in-process — Architect quyết định).
- **Hậu điều kiện:** V2 có danh sách việc cần sửa; sau sửa, checklist/báo cáo cập nhật.
- **Bàn giao:** V3 nhận danh sách lô/hàng lỗi; V1 audit; V4 biết dữ liệu đã đủ.
- **BR:** `BR-R4-21`, `BR-R4-26`, `BR-R4-33`; UXP-01..05.
- **Hiện trạng:** chưa có báo cáo/landing; `reports` chỉ XNT/Aging (`inventory-screen-configs.ts:339-376`); export UI chưa tải file (`inventory-list-screen.component.ts:629-632`). **[Cần bổ sung: P0 checklist/landing; P1 báo cáo/export]**

### `FL-R4-V2-10` — Ngoại lệ: Trùng mã khi tạo/sửa (P0)

- **Kích hoạt:** V2 lưu kho/SKU/Zone/Rack/Bin với mã trùng trong phạm vi.
- **Các bước:** hệ thống dịch lỗi 409 `INV_WAREHOUSE_CODE_EXISTS`/`INV_SKU_CODE_EXISTS`/`INV_ZONE_CODE_EXISTS`/`INV_RACK_CODE_EXISTS`/`INV_BIN_CODE_EXISTS` → hiển thị lỗi tại trường mã + thông báo i18n; giữ dữ liệu form; không tạo/không đổi bản ghi; V2 sửa mã hoặc mở bản ghi hiện có.
- **Hậu điều kiện:** không tạo trùng; dữ liệu form không mất.
- **BR:** `BR-R4-22`; **Hiện trạng:** backend trả mã lỗi (`MasterDataService.java:119,202,225,263,325`), UI chỉ toast `inventory.error.<code>` chung (`inventory-list-screen.component.ts:1131-1138`). **[Cần bổ sung: P0 lỗi theo trường]**

### `FL-R4-V2-11` — Ngoại lệ: Vô hiệu hóa kho/SKU còn tồn hoặc bin khóa bị dùng (P0)

- **Kích hoạt:** V2 chuyển INACTIVE kho/SKU khi còn tồn; hoặc V4 dùng bin khóa trong cất/lấy.
- **Các bước:** hệ thống chặn `INV_WAREHOUSE_HAS_STOCK` (`MasterDataService.java:175-182`) / `INV_SKU_HAS_STOCK` (`:386-389`), hiển thị thông báo kèm hướng dẫn (chuyển kho/kiểm kê/điều chỉnh — V3/V4); không tự xóa dữ liệu/lịch sử. Với bin khóa: hiện chỉ lưu `is_frozen`, chưa chặn khi nhập/xuất ⇒ [Cần bổ sung: P0 enforcement + thông báo].
- **BR:** `BR-R4-24`, `BR-R4-27`; **Bàn giao:** V3/V4 xử lý tồn trước khi V2 vô hiệu hóa.

### `FL-R4-V2-12` — Ngoại lệ: Thay đổi nhạy cảm bị chặn bởi SoD/kỳ khóa/quyền (P0)

- **Kích hoạt:** đổi `costingMethod`; mở khóa kỳ với checker trùng người đóng/actor; ghi sổ trong kỳ khóa; thiếu permission; module `inventory` bị tắt.
- **Các bước:** hệ thống trả `SOD_VIOLATION`/`ERR_PERIOD_CLOSED`/`INV_FORBIDDEN`/`MODULE_DISABLED_FOR_TENANT` (403/409/422); UI hiển thị thông báo tiếng Việt the i18n, không đổi dữ liệu, giữ form; V2 đề nghị người duyệt hợp lệ hoặc V1 bật module; audit ghi nhận lần thử nếu có.
- **BR:** `BR-R4-28`, `BR-R4-30`, `BR-R4-31`; **Bàn giao:** V3/Checker duyệt; V1 xử lý module/role.

---

## 6. Trạng thái & chuyển trạng thái liên quan V2

| Đối tượng | Trạng thái | Hành động | Ai được làm | UI cần hiển thị/thông báo |
| :--- | :--- | :--- | :--- | :--- |
| Kho (`Warehouse`) | ACTIVE → INACTIVE → ACTIVE | Tạo, cập nhật, vô hiệu hóa/kích hoạt | V2 có `warehouse:manage` | Badge trạng thái; chặn INACTIVE khi `on_hand/reserved/in_transit != 0` (`INV_WAREHOUSE_HAS_STOCK`); audit |
| SKU (`Sku`) | ACTIVE → INACTIVE → ACTIVE; `tracking_mode` bất biến khi đã giao dịch | Tạo, sửa, vô hiệu hóa | V2 có `sku:manage` | Badge; chặn INACTIVE khi `on_hand <> 0`; không cho đổi tracking nếu có giao dịch (`BR-W03`) |
| Bin (`WarehouseBin`) | `is_frozen` false ↔ true; `is_default` chỉ định | Tạo, khóa/mở khóa (lý do) | V2 có `warehouse:manage` | Badge khóa + lý do/người/ngày; ẩn hoặc chặn chọn khi khóa; audit |
| Lô (`Lot`) | PENDING → PASS/FAIL/BLOCKED → PASS; EXPIRED theo hạn dùng | QC hold/unhold, kết quả QC từ nhập | V2 (`sku:manage`); V4 nhập/QC | Badge `qc_status`; lọc theo trạng thái; lô BLOCKED/EXPIRED không dùng xuất/giữ thường |
| Serial (`Serial`) | IN_STOCK/RESERVED/IN_TRANSIT/ISSUED/DISPOSED/RETURNED | Chỉ sinh/đổi qua giao dịch (không sửa tay) | V4/V3 (không phải V2) | Chỉ đọc trong màn Serial; không nút sửa trạng thái |
| Kỳ (`PeriodLock`) | Chưa có kỳ → ACTIVE (đang khóa) → UNLOCKED (mở) | Khóa kỳ, mở khóa (lý do + checker) | V2 có `period:manage`; mở khóa cần checker khác | Badge ACTIVE/UNLOCKED; ngày `dd/MM/yyyy HH:mm`; lỗi SoD rõ; không hiện UUID thô |
| Cấu hình chính sách (`Config`) | Giá trị hiện hành → lưu mới | Sửa policy tenant/kho | V2 có `config:manage` | Hiển thị before/after xác nhận; thông báo thành công/lỗi; audit |
| Chứng từ (`InventoryVoucher`) | DRAFT/PENDING_APPROVAL/READY_TO_RECEIVE/IN_QC/PARTIAL_POSTED/READY_TO_DISPATCH/IN_TRANSIT/POSTED/REVERSED/CANCELLED | V2 chỉ đọc/đối chiếu | V2 `voucher:read` | Chỉ hiển thị trạng thái; hành động ghi sổ/duyệt thuộc V3/V4 |

---

## 7. KPI, cảnh báo & chỉ số V2 cần theo dõi

| Nhóm | Chỉ số/cảnh báo (đề xuất) | Ưu tiên | Nguồn dữ liệu hiện có |
| :--- | :--- | :---: | :--- |
| Cấu trúc kho | Số kho ACTIVE/INACTIVE; số Zone/Rack/Bin; số bin `is_default`; số bin `is_frozen`; kho `SIMPLE`/`FULL_TREE` chưa có bin hợp lệ | P0 | `GET /warehouses`, `/warehouses/{id}/bins`, `/zones` (chưa tổng hợp sẵn — cần endpoint/aggregate) |
| Đầy đủ master data | Tỷ lệ SKU có Base UoM + ≥1 SkuUom; thiếu `min/max/safety_stock`; thiếu barcode/category; phân bố `tracking_mode` | P0 (tổng hợp) / P1 (báo cáo) | `GET /skus`, `/skus/{id}/uoms` |
| Chính sách | `costingMethod`; `allowNegativeDefault`; `requireQcDefault`; `nearExpiryDays`; `staleTransitDays`; số kho bật `allow_negative_stock`/`require_qc` | P0 | `GET /config`, `GET /warehouses` |
| Chất lượng lô | Số lô BLOCKED/FAIL/EXPIRED còn `on_hand > 0`; lô cận hạn; số serial bất thường | P0 (landing) / P1 (báo cáo) | `GET /lots?qc_status=`, `GET /stock-balances?near_expiry=true`, `GET /serials` |
| Cảnh báo vận hành | Tồn dưới Min (`available <= min_qty`), lô cận hạn, chuyển kho `in_transit` quá ngưỡng | P1 | Outbox `LOW_STOCK`/`LOT_NEAR_EXPIRY`/`TRANSIT_STALE`; `GET /stock-balances?below_min=true` |
| Kỳ kho | Kỳ chưa đóng; kỳ vừa mở khóa; thay đổi chính sách trong 24h | P1 | `GET /period-locks`, audit |
| Việc cần nhắc | Yêu cầu SKU/UoM mới; lỗi master data tồn đọng; thay đổi policy chờ duyệt; checklist chưa xong | P0 (checklist) / P1 (inbox) | Tổng hợp từ dữ liệu trên; `in-app-notification` AC-16 Backlog |

Ưu tiên nhắc việc: (1) lỗi chặn vận hành (thiếu bin/SKU/UoM, bin khóa đang cần dùng); (2) kỳ sắp khóa/chưa chuẩn bị tồn đầu kỳ; (3) lô hết hạn/khóa còn tồn; (4) SKU dưới Min/cận hạn; (5) rà soát policy/audit định kỳ.

---

## 8. Yêu cầu Desktop & Mobile

### 8.1. Hành vi theo luồng (`1440×1000` và `390×844`)

| Luồng | Desktop `1440×1000` | Mobile `390×844` |
| :--- | :--- | :--- |
| `FL-01` Kho/vị trí | Bảng sticky + filter/sort/columns; drawer tạo kho đủ trường; màn vị trí dạng danh sách + drawer tạo Zone/Rack/Bin; context menu khóa/mở khóa; F5/Back giữ `?drawer`, `?id` | Xem danh sách kho/vị trí; tra cứu; tạo/sửa hạn chế (ưu tiên xem + khóa/mở khóa bin nếu cần); touch `>= 40px`; bảng cuộn ngang có sticky cột đầu |
| `FL-02` SKU/UoM | Form tạo SKU chia nhóm (định danh, UoM, định mức); picker UoM; lỗi inline; bảng con UoM trong drawer chi tiết; sửa/vô hiệu hóa có xác nhận | Tra cứu SKU, xem UoM/định mức/tracking; tạo SKU tối thiểu hoặc chuyển desktop; không bắt nhập hàng loạt |
| `FL-03` Policy | Màn/drawer chính sách tenant + kho; tooltip giải thích; nút lưu; xác nhận thay đổi; audit link | Chỉ xem policy; chỉnh sửa nhạy cảm ưu tiên desktop |
| `FL-04` Phân quyền | Ma trận role × permission × kho/chi nhánh dạng bảng; kiểm tra xung đột SoD; ghi chú dependency Core | Xem phạm vi/quyền của mình; không gán quyền trên mobile |
| `FL-05` Lô/Serial/QC | Bảng lô lọc theo SKU/qc_status/HSD; bảng serial lọc status/serial_no; nút hold/unhold + lý do; xem `unit_cost` chỉ khi có quyền | Tra cứu nhanh theo mã lô/serial; xem trạng thái QC; hold/unhold nếu được cấp quyền + xác nhận |
| `FL-06` Tồn đầu kỳ | Bảng dòng nhập (SKU picker, UoM, lô/HSD, serial, bin), validation theo dòng, tổng/kiểm tra; gửi/ghi sổ | Xem checklist/trạng thái tồn đầu kỳ; nhập liệu ưu tiên desktop |
| `FL-07` Khóa/mở kỳ | Drawer kỳ hiển thị tháng/closed_until/người đóng/người duyệt; form mở khóa có lý do + picker người duyệt; xác nhận; lỗi SoD rõ | Xem danh sách kỳ; mở khóa/tạo kỳ ưu tiên desktop; nếu mobile phải có xác nhận và thông báo lỗi rõ |
| `FL-08` Ngoại lệ | Deep-link đúng bản ghi; audit drawer hiển thị lịch sử before/after; chuyển V3 điều chỉnh | Xem lỗi/lịch sử; sửa nhỏ nếu được cấp quyền; thông báo ai cần xử lý |
| `FL-09` Chất lượng dữ liệu | Bảng tổng hợp + drill-down; lọc/sort/columns; export file (P1) | Xem thẻ tóm tắt/checklist; danh sách vấn đề ưu tiên |
| `FL-10..12` Ngoại lệ | Lỗi inline tại trường + toast; giữ form; không mất dữ liệu | Thông báo lỗi rõ, không che nút; nút đóng/xử lý `>= 40px` |

### 8.2. Quy tắc chung (hành vi, không phải thiết kế kỹ thuật)

- **Form/validation/feedback:** nhãn + placeholder + tooltip đều i18n; lỗi theo trường từ `errors[]` (hiện UI chỉ map `code` → toast; cần bổ sung inline); trạng thái loading (skeleton), empty có hướng dẫn hành động, error có nút thử lại; success toast góc trên phải hoặc inline drawer, `role=alert/status`, TTL 3.5–6s; nút bị chặn do thiếu quyền hiển thị tooltip `COMMON_PERMISSION_REQUIRED` và không gửi request.
- **Tìm kiếm/lọc/sắp xếp/cột:** filter kho/SKU/lô/người duyệt dùng picker (không nhập UUID/text tay); `from/to` dùng date picker; bảng có tìm kiếm (`q`), lọc, sắp xếp, ẩn/hiện cột, đổi thứ tự cột, số hàng/trang, nút đặt lại cột; tất cả đồng bộ URL (`?drawer`, `?step`, `?page`, `?sort`, `?order`, `?hidden`, `?q`, `?warehouse`...).
- **Sticky table & context menu:** header/footer cố định, chỉ vùng dữ liệu cuộn (`inventory-data-view.component.html:193-291`); context menu chuột phải và nút 3 chấm mobile có đầy đủ hành động (xem chi tiết, sửa/cấu hình, khóa/mở khóa, lịch sử, lọc theo giá trị, cột); click dòng = mở chi tiết; không dùng Modal; drawer xếp lớp hỗ trợ audit.
- **Mobile ergonomics:** viewport `390×844`, `overflow = 0`; touch target `>= 40px` cho nút/menu/picker option/đóng drawer; `env(safe-area-inset-*)` cho top/bottom; không ép nhập liệu phức tạp trên mobile; 0 `console.error`.
- **i18n/Zero-Emoji/stable ID:** vi/en parity 1-1 (hiện web 358 key/file, backend 358 — BA đã đếm tại RAW); 100% nhãn/tooltip/aria-label/trạng thái enum qua i18n; tiếng Việt có dấu; không emoji Unicode; ID ổn định `inventory-<screen>-<element>[-<key>]` do DES-UI chốt (giữ ID hiện có: `inventory-<prefix>-list-table`, `-filter-<key>`, `-drawer-panel`, `-btn-*`, `inventory-toast-*`...); không dùng text/class làm selector.
- **Accessibility:** `label for`, `aria-label` cho nút icon, `role=alert/status`, focus ring, thứ tự tab hợp lý, bàn phím cho SKU picker (Arrow/Enter/Esc/Tab), thông báo lỗi đọc được bởi screen reader; không chỉ dùng màu để báo trạng thái (badge có text).
- **Dependency shared/Core:** các yêu cầu chạm `@shared`/Core (pagination `totalId/showTotal`, SharpButton `ariaLabel`, SectionNav `itemId`, Core settings submenu, shared toast, touch/font Core, IAM user-directory, catalog/UoM contract) **tách rõ** tại §9; V2 không nhận vào scope inventory; nếu chưa có, nêu fallback và ghi rõ chưa kiểm chứng.

---

## 9. Đau điểm UX/UI hiện tại & yêu cầu cải thiện cụ thể

> Đối chiếu code/UI hiện hành tại `plugins/inventory/web/src/app/**`, `plugins/inventory/plugin.json`, `plugins/inventory/src/main/java/**`. Mỗi mục ghi “Hiện tại → Mong muốn”; đánh dấu **[Plugin]** hoặc **[Shared/Core]** (không nhận vào scope V2, chỉ nêu dependency).

| # | Vị trí (file:line) | Hiện tại | Mong muốn |
| :-- | :--- | :--- | :--- |
| 1 | `inventory-list-screen.component.ts:913-923`; `MasterDataService.java:146-148` | Tạo kho UI gửi `bin_mode:'SIMPLE'`, không gửi chi nhánh/`allow_negative_stock`/`require_qc`; backend chỉ tạo bin `DEFAULT` khi `NONE` ⇒ kho tạo từ UI không có bin, không quản lý được vị trí | Form tạo kho đủ trường (chi nhánh, loại, `bin_mode`, policy), chọn `NONE` hiển thị bin mặc định; `SIMPLE/FULL_TREE` dẫn sang cấu hình Zone/Rack/Bin; landing báo kho thiếu bin **[Plugin]** |
| 2 | `inventory-list-screen.component.ts:925-948,1219-1228` | Tạo SKU sinh `base_uom_id` UUID ngẫu nhiên phía client, chỉ 1 UoM base; không có Multi-UoM, `min/max/safety_stock`, barcode, category | Picker/nhập mã UoM có kiểm tra + Multi-UoM (hệ số > 0, đúng 1 base), định mức, barcode; không dùng UUID client làm danh tính; lỗi validate theo trường **[Plugin]** (UoM từ catalog: phụ thuộc `TASK-683` [Shared/Core]) |
| 3 | `inventory-list-screen.component.ts:279-280,718-741` | `canManageMaster` gộp `warehouse:manage || sku:manage` cho cả nút lưu kho và SKU ⇒ người chỉ có `sku:manage` vẫn thấy nút lưu kho (backend 403) | Gate theo từng màn/quyền (`warehouse:manage` cho kho/vị trí, `sku:manage` cho SKU/UoM); thông báo thiếu quyền rõ, không gửi request **[Plugin]** |
| 4 | `inventory-screen-configs.ts:136`; `inventory-i18n` | Cột `bin_mode` của kho dùng nhãn `inventory.filter.tracking` (“Chế độ truy xuất”) — sai ngữ nghĩa | Nhãn riêng “Chế độ vị trí/Bin” (i18n vi/en); giữ ASCII enum qua i18n **[Plugin]** |
| 5 | `InventoryDtoEnricher.java:74-82,124-128`; `inventory-screen-configs.ts:137,160` | `branch_name` và `category_name` luôn `null` (enricher truyền null) ⇒ cột trắng trên bảng kho/SKU | Enrichment tên chi nhánh/danh mục khi contract org/catalog sẵn sàng hoặc hiển thị fallback/nhãn có ý nghĩa; không để cột trắng không chú thích **[Plugin + dependency Core/catalog `TASK-683`]** |
| 6 | `inventory-screen-configs.ts:193,229,306,333,371`; `inventory-list-screen.component.ts:447-505` | Nhiều filter `warehouse_id`/`sku_id`/`from`/`to` là ô text; `from/to` không phải date picker; `q` thiếu ở một số màn | Thay bằng picker kho/SKU/lô và date picker; thống nhất tìm kiếm `q`; validate khoảng ngày trước khi gửi; route state giữ khi F5 **[Plugin]** |
| 7 | `inventory-list-screen.component.html:682-697`; `ReversalService.java:171-210`; `inventory-list-screen.component.ts:159-161` | Mở khóa kỳ phải gõ `checker_user_id` dạng UUID text; `periodUnlockMode` chỉ bật khi `id` là UUID; không có picker người duyệt | Picker người duyệt (chờ user-directory `TASK-685` [Shared/Core]) hoặc ô nhập có validate UUID + thông báo lỗi field; bắt buộc lý do; hiển thị tên/người duyệt thay UUID; không hiện UUID thô **[Plugin; picker phụ thuộc Core]** |
| 8 | `inventory-list-screen.component.ts:1131-1138`; `inventory-data-view.component.html:192-273` | Lỗi API chỉ map `code` → toast chung; form không hiển thị lỗi theo trường/`errors[]`; nhiều trường chưa validate trước khi gửi | Hiển thị lỗi inline tại trường (từ `errors[]`), focus trường đầu tiên, giữ dữ liệu; toast vẫn giữ cho lỗi hệ thống; i18n rõ lý do/khắc phục **[Plugin]** |
| 9 | `inventory-list-screen.component.ts:913-976,1040-1122`; HTML drawer | Không có bước xác nhận cho thao tác nguy hiểm (khóa kỳ, mở khóa, vô hiệu hóa, freeze bin — chưa có UI, QC hold) | Bước rà soát/xác nhận route-driven (`?step=`/drawer xác nhận inline, không Modal) trước khi gọi API; nút hủy rõ; thông báo hậu quả **[Plugin]** |
| 10 | `inventory-plugin-shell.component.ts:14,29-40,73-84`; `inventory-data-view.component.html:84-105` | Mặc định `/stock`; 10 tab chung cho mọi vai; chỉ màn tồn có 5 stat card, màn kho/SKU chỉ có section bar trống; không có checklist/landing V2 | Landing “Điều hành Quản trị kho” theo vai (cấu trúc kho, độ đầy đủ master data, chính sách áp dụng, bin khóa, checklist, việc cần làm); giữ tab/submenu hiện có; section bar có thông tin tóm tắt hữu ích **[Plugin; submenu Core phụ thuộc `TASK-673/686/687`]** |
| 11 | `inventory-data-view.component.html:231-269`; `inventory-list-screen.component.ts:152-155,660-664` | Hàng còn nút icon eye + edit + 3 chấm; click “Chỉnh sửa” trên kho/SKU mở lại drawer đọc-only (`detailRecordMode`); chưa có nút audit trên màn kho/SKU | Click dòng mở chi tiết; sửa thật qua context menu/3 chấm; bỏ nút trùng; thêm hành động “Lịch sử & truy vết” theo `auditEntityType` đã khai báo (`WAREHOUSE/SKU/LOT`) — giữ ID cũ cho QA **[Plugin]** |
| 12 | `inventory-list-screen.component.ts:629-632`; `InventoryStockResource.java` | Export chỉ đổi `format` trên URL + toast, không tải file; backend có `/reports/xnt/export` | Nút xuất tải file CSV/XLSX thật (có thể dùng endpoint hiện có cho XNT; báo cáo mới cần API); trạng thái đang xuất/lỗi rõ **[Plugin]** |
| 13 | `inventory-screen-configs.ts:232,260,287,310`; `inventory-list-screen.component.ts:588-636` | `actions: []` ở receipts/issues/transfers/stocktakes ⇒ UI chỉ thao tác trên phiếu có sẵn, không lập được phiếu nhập đầu kỳ/xuất/chuyển/kiểm kê | Bổ sung tạo phiếu tối thiểu P0 cho tồn đầu kỳ (V2) và các luồng V3/V4 (thuộc tài liệu vai khác); V2 dùng chung luồng tồn đầu kỳ/khóa kỳ **[Plugin]** |
| 14 | `MasterDataService.java:197-292`; `InventoryMasterDataResource.java:117-153` | Không có UI Zone/Rack/Bin/freeze; `createZone` nhận `@QueryParam` (DES-API ghi body `{code,name,sort_order}`); `createRack` bỏ qua `sortOrder` (luôn 0); `createBin` không kiểm tra zone/rack thuộc warehouse; `freezeBin` không audit, bỏ qua `reason`, chưa enforce khi nhập/xuất | UI quản lý vị trí + freeze; hợp nhất contract zone/rack (Architect/Dev); validate chuỗi; audit freeze kèm lý do; chặn dùng bin khóa; không trả raw UUID **[Plugin; contract drift cần Architect chốt]** |
| 15 | `inventory-data-view.component.html` + `inventory-list-screen.component.ts` | `BUG-688` Back/Forward có thể bỏ `?drawer` nhưng drawer vẫn mở (Open); `BUG-384/385` Open; `TASK-674/675` mở; `TASK-671/684/687` shared đã có input nhưng item còn Open ⇒ baseline QA chưa có kết luận mới | QA Rework 4 phải chạy lại Dual-Mode + F5/Back/Forward và cập nhật **một** `TR-S13-001` bản mới; BA chỉ ghi nhận, không tự đóng item; giữ AC-24..33/P0 cũ làm đầu vào **[Plugin + Shared/Core]** |
| 16 | `InventoryGovernanceResource.java:108-123`; `ReportService.java:516-565`; `MasterDataService.java:282-292` | Chưa có UI cấu hình policy; policy lưu Redis (`inventory:config:<tenant>`), mặc định fail-open; `putConfig` không audit, đổi costingMethod luôn SoD; `nearExpiryDays` chưa nối vào report (đang 7 ngày cứng); `freezeBin` không audit | Màn/drawer “Chính sách kho” có audit before/after, validate, i18n; ngưỡng cảnh báo cấu hình được (P1) hoặc hiển thị rõ giá trị hiện hành; không fail-open khi lỗi config; chốt hướng xử lý costingMethod **[Plugin + Architect quyết định]** |

**Phụ thuộc shared/Core tách riêng (không nhận vào scope V2):** `TASK-671` (pagination `totalId/showTotal`), `TASK-673`/`TASK-686`/`TASK-687` (submenu Core + `itemId`), `TASK-684` (`SharpButton.ariaLabel`), `TASK-685` (IAM user-directory cho picker người duyệt/mở kỳ), `TASK-683` (catalog/UoM/danh mục), `BUG-377`/C1 (touch/font Core), shared toast `TASK-681` (backlog), `BUG-384/385` (Open) — chờ PM/Core owner; nếu chưa có, Rework 4 dùng fallback trong plugin và ghi rõ chưa kiểm chứng.

---

## 10. AC đề xuất, giả định & câu hỏi mở

### 10.1. AC đề xuất (`ACD-R4-V2-01..12`, sẵn sàng chuyển `CONF-S13-004`)

> Đây là **AC đề xuất** của BA; `CONF-S13-004` sẽ cấp `AC-S13-004-xx` sau PM gate và xác nhận của Chủ dự án. Mỗi AC phải đo được trên dữ liệu thật PostgreSQL/Redis, Dual-Mode; “Pass” chỉ khi QA xác nhận trong `TR-S13-001` bản mới.

| Mã | Tiêu chí đo được | Truy vết |
| :--- | :--- | :--- |
| `ACD-R4-V2-01` | Tạo kho trên UI nhập đủ chi nhánh, loại kho, `bin_mode`, `allow_negative_stock`, `require_qc`; lưu thành công hiển thị đúng cột chi nhánh/mã/tên/trạng thái; khi `bin_mode=NONE` có bin `DEFAULT` (`is_default=true`) trong `/warehouses/{id}/bins`; trùng mã trả lỗi tại trường + toast i18n, không tạo bản ghi; F5 giữ filter/drawer | `FL-01`, `BR-R4-21..24`, `UXP-02/04` |
| `ACD-R4-V2-02` | Tạo/sửa Zone/Rack/Bin và khóa/mở khóa bin có lý do; bin lạc zone/rack hoặc rack lạc zone bị chặn với thông báo i18n; bin khóa hiển thị badge + lý do và không dùng được trong cất/lấy; mọi thay đổi có bản ghi audit đọc được qua `inventory:audit:read` | `FL-01`, `FL-08`, `BR-R4-23/24/32` |
| `ACD-R4-V2-03` | Tạo SKU với Base UoM + ≥1 UoM quy đổi (`conversion_factor > 0`, đúng 1 `is_base=true`); `GET /skus/{id}/uoms` trả đủ; thiếu/cấu hình sai Base UoM bị chặn `INV_UOM_CONVERSION_MISSING`/`INV_BASE_UOM_CONFLICT` tại trường; không gửi UUID client làm `base_uom_id`; F5 giữ drawer | `FL-02`, `BR-R4-25`, `UXP-02` |
| `ACD-R4-V2-04` | SKU lưu và hiển thị `min_qty`, `max_qty`, `safety_stock`, barcode, category; giá trị âm hoặc `min > max` bị chặn với lỗi trường; sửa SKU sinh audit before/after; `tracking_mode` không đổi được khi đã có giao dịch (thông báo rõ) | `FL-02`, `FL-08`, `BR-R4-25/26/32` |
| `ACD-R4-V2-05` | Vô hiệu hóa kho/SKU còn tồn bị chặn 409 (`INV_WAREHOUSE_HAS_STOCK`/`INV_SKU_HAS_STOCK`) kèm thông báo i18n và hướng dẫn; thao tác nguy hiểm (khóa kỳ, vô hiệu hóa, khóa bin, QC hold) có bước xác nhận không Modal; hủy thao tác không đổi dữ liệu | `FL-08`, `FL-11`, `BR-R4-27`, `UXP-03` |
| `ACD-R4-V2-06` | Màn/drawer “Chính sách kho” hiển thị đủ 5 trường tenant + policy kho; lưu thành công, F5 giữ, có audit before/after; đổi `costingMethod` trả `SOD_VIOLATION` thông báo i18n và không đổi dữ liệu; thiếu quyền bị chặn 403; 0 raw key/emoji | `FL-03`, `BL-R4-18`, `BR-R4-28/31/32` |
| `ACD-R4-V2-07` | Danh sách lô/serial lọc theo SKU/trạng thái/hạn dùng, phân trang/sort/cột đồng bộ URL; QC hold/unhold bắt buộc lý do, ghi audit, badge trạng thái cập nhật; lô BLOCKED/EXPIRED không xuất/giữ thường (backend trả `INV_LOT_BLOCKED`/`INV_LOT_EXPIRED`, UI i18n); 0 UUID thô/ISO thô | `FL-05`, `BR-R4-33/32`, `UXP-05/08` |
| `ACD-R4-V2-08` | Tạo phiếu tồn đầu kỳ (`OPENING_BALANCE`) từ UI với dòng SKU/UoM/lô-HSD/serial/bin; validate theo dòng; ghi sổ thành công cập nhật 5 chỉ số/ledger; trong kỳ khóa trả `ERR_PERIOD_CLOSED` và giữ dữ liệu nhập; checklist cập nhật trạng thái | `FL-06`, `CONF-S13-001 AC-05`, `BR-R4-30` |
| `ACD-R4-V2-09` | Tạo kỳ khóa với `period_month`/`closed_until` (date picker); trùng kỳ trả `INV_PERIOD_OVERLAP`; mở khóa bắt buộc lý do + người duyệt khác người đóng và khác actor; thiếu/sai người duyệt trả lỗi field/`SOD_VIOLATION` tiếng Việt; không hiển thị UUID thô; F5 giữ drawer | `FL-07`, `BR-R4-30/31`, `BUG-355` |
| `ACD-R4-V2-10` | Landing V2 hiển thị tối thiểu: tình trạng cấu trúc kho, độ đầy đủ master data, chính sách đang áp dụng, bin bị khóa, checklist thiết lập; mỗi thẻ click tới đúng màn/bản ghi; route-driven; Desktop + Mobile `overflow=0`, 0 `console.error`; i18n vi/en parity | `§3.3`, `FL-09`, `UXP-01/07/08` |
| `ACD-R4-V2-11` | Báo cáo chất lượng dữ liệu liệt kê tối thiểu 6 nhóm lỗi (kho thiếu bin; bin lạc; SKU thiếu UoM/định mức; SKU INACTIVE còn tồn; lô BLOCKED/EXPIRED còn tồn; kỳ chưa đóng); lọc/sort/cột/số trang trên URL; click dòng mở đúng bản ghi; export tải file thật (P1, nếu làm); 0 raw key/emoji | `FL-09`, `BR-R4-21/26/33` |
| `ACD-R4-V2-12` | Mọi lỗi 409/403/422/400 hiển thị tại trường liên quan (nếu có) + toast i18n, giữ dữ liệu form, không có `console.error`; tenant isolation: dữ liệu tenant khác/kho ngoài phạm vi trả 404/403 (`INV_WAREHOUSE_FORBIDDEN`); Dual-Mode `1440×1000` + `390×844`, touch `>= 40px`, safe-area, `overflow=0`, 0 emoji, 0 raw key, 0 `.spec.ts` | `FL-10..12`, `GAP-R4-01..15`, `UXP-02..08` |

### 10.2. Giả định (`A-R4-17..22`)

| Mã | Giả định |
| :--- | :--- |
| `A-R4-17` | V2 là vai nghiệp vụ tách khỏi V3; doanh nghiệp nhỏ có thể kiêm nhiệm nhưng hệ thống vẫn chặn SoD ở duyệt/đảo/mở kỳ và yêu cầu tài khoản khác cho bước duyệt. |
| `A-R4-18` | UoM/category/chi nhánh lấy từ module `catalog`/`org-structure` qua API in-process hoặc outbox khi contract sẵn sàng (`TASK-683`); khi chưa có, UI dùng fallback nhập mã/nhãn nhưng **không** dùng UUID client làm danh tính Base UoM. |
| `A-R4-19` | Rework 4 không phá vỡ schema/API hiện hành; các yêu cầu bổ sung (audit freeze/config, enforce bin khóa, validate zone/rack/bin, landing/báo cáo chất lượng dữ liệu, picker người duyệt) sẽ do Architect thiết kế delta/additive + Flyway nếu cần. |
| `A-R4-20` | Mobile của V2 là web responsive trong shell module (emulation `390×844`) theo hiện trạng, không phải shell Ionic 8 riêng `inventory-m-*`, cho tới khi `Q-R4-09` được chốt. |
| `A-R4-21` | Cấu hình ngưỡng cận hạn/transit (`nearExpiryDays`, `staleTransitDays`) thay hằng số 7/3 ngày là P1; P0 chỉ cần hiển thị đúng giá trị hiện hành và không gây hiểu nhầm. |
| `A-R4-22` | Rework 4 ưu tiên P0 là các luồng dùng được trên UI cho 4 vai; workflow phê duyệt đầy đủ, notification (`AC-16`), in/email (`AC-23`), form động (`AC-22`) tiếp tục P1/Backlog theo `ANL-S13-006`/`CONF-S13-004`; `FEAT-76`/kho lạnh không mở. |

### 10.3. Câu hỏi mở (`Q-R4-17..22`)

| Mã | Câu hỏi | Ảnh hưởng |
| :--- | :--- | :--- |
| `Q-R4-17` | Có tạo role riêng `INV_WAREHOUSE_ADMIN` cho V2 hay dùng `TENANT_ADMIN`? Ai giữ `config:manage`, `period:manage`, `audit:read`? | Ma trận quyền, seed IAM, SoD, AC-25/Q-R4-01 |
| `Q-R4-18` | Có bắt buộc Maker-Checker khi bật `allowNegativeStock` cấp kho và khi đổi `costingMethod` không? Nếu không, có chấp nhận khóa cứng AVCO/không cho đổi costing? | `BR-R4-28/31`, `FL-03`, `FL-12` |
| `Q-R4-19` | Khi tạo kho qua UI, mặc định `bin_mode` là `NONE` (có bin DEFAULT) hay `SIMPLE`/`FULL_TREE`? Có bắt buộc tạo Zone/Rack trước khi tạo Bin không? | `FL-01`, `BR-R4-23`, UX form tạo kho |
| `Q-R4-20` | Có cho phép sửa/xóa/ngừng dùng Zone/Rack/Bin hay chỉ tạo mới + freeze? Bin đang có tồn có được freeze/khóa không? `sort_order` của Rack có cần dùng? | `BR-R4-23/24`, API/DB delta |
| `Q-R4-21` | Báo cáo chất lượng dữ liệu master cần chỉ số nào, định dạng xuất (CSV/XLSX), tần suất? Làm P0 hay P1? | `FL-09`, `ACD-11`, scope DDL/API |
| `Q-R4-22` | Quy ước định mức: chỉ `min <= max` hay `min <= safety_stock <= max`? `safety_stock`/`max_qty` có dùng để cảnh báo không? | `BR-R4-26`, `FL-02`, cảnh báo tồn |

### 10.4. Điểm chưa kiểm chứng, rủi ro & bước tiếp

- **Chưa kiểm chứng runtime:** BA chưa chạy container/DB/browser/`check-docs.mjs` trong phiên này; các kết luận về “hiện có/chưa có” dựa trên code/tài liệu đã đọc (ghi `file:line`) và baseline PM/TR 4.7. Cần QA/Architect xác nhận lại trên `develop` HEAD `4b4bdda6` (theo work order §6).
- **Rủi ro/mâu thuẫn nguồn cần PM đối soát (không tự sửa):**
  1. `RAW-S13-002` §3.4 và `BENCH-S13-002` §5.2 dùng trùng dải `GAP-R4-01..15` với nội dung khác nhau — cần một bảng canonical tại `ANL-S13-006`/`CONF-S13-004`.
  2. `DES-API-S13-001` 0.4 ghi `POST /warehouses/{id}/zones` body `{code,name,sort_order}` nhưng `InventoryMasterDataResource.java:120-122` đang nhận `@QueryParam`; `createRack` bỏ qua `sortOrder` (`MasterDataService.java:234`); `createBin` không kiểm tra zone/rack thuộc kho; DES-API nêu `INV_BRANCH_INVALID`/`INV_WAREHOUSE_IMMUTABLE_POLICY` nhưng `InventoryErrorCode.java` không có mã này (grep 0 kết quả).
  3. `UG-S13-INV-001` 1.2 §2.1 dùng 4 vai kỹ thuật (`TENANT_ADMIN`, `INV_WAREHOUSE_STAFF`, `INV_CHECKER`, `INV_ACCOUNTANT`), chưa có V1–V4; `RAW-S13-002`/`READ-S13-001 §10` đã ghi nhận. `DEV-GUIDE` §5 ghi Mobile `inventory-m-*` To Do trong khi `plugin.json` có `platforms.mobile.features`; TR 4.7 ghi mobile emulation. `TASK-674/675`, `BUG-384/385/688`, `TASK-679` còn Open — Rework 4 dùng làm đầu vào gap, không đóng khống.
  4. `ReportService.java:523-525` đổi `costingMethod` luôn `SOD_VIOLATION` (không có luồng duyệt); `putConfig`/`freezeBin` không audit; policy lưu Redis (không bền vững như bảng DB) — cần Architect quyết định trong `SOL-S13-002`/`DES` mới trước khi code.
- **Rủi ro triển khai:** (a) thêm audit cho config/freeze và enforce bin khóa có thể chạm schema/service → cần migration Flyway + test PostgreSQL/Redis thật; (b) picker người duyệt phụ thuộc `TASK-685` Blocked → nếu chưa có, phải chốt fallback nhập UUID có validate như hiện tại; (c) catalog/UoM phụ thuộc `TASK-683` Blocked → không hứa picker UoM thật trong P0 nếu chưa có contract; (d) Mobile V2 chưa chốt Ionic hay responsive (`Q-R4-09`).
- **Bước tiếp:** PM gate `TASK-765` → `ANL-S13-006` tổng hợp hành trình liên vai/UX/gap + `CONF-S13-004` chốt `AC-S13-004-xx` (Owner-directed, khách hàng/reviewer Pending) → Architect `TASK-766` (`SOL-S13-002`/`ADR-S13-005+`/`DES-UI-S13-002`/`DES-API-DB` mới) → PM gate `TASK-767` → Dev `TASK-768/769` → QA `TASK-770` (một `TR-S13-001` canonical bản mới) → PM `TASK-771` (`UG-S13-INV-001` 2.0, `REV-S13-005`).

### 10.5. Lịch sử phiên bản

| Phiên bản | Ngày | Owner | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-18 | `sdlc-ba` | Khởi tạo `ANL-S13-003` cho vai V2 Quản trị kho (Rework 4): persona/JTBD (`US-R4-V2-01..10`); ma trận 16 permission + đề xuất role/permission + SoD + phạm vi dữ liệu; đối chiếu 10 màn/landing/checklist/UXP; nhịp công việc & phối hợp; 9 luồng chính + 3 luồng ngoại lệ `FL-R4-V2-01..12` (phân loại `[Hiện có]/[Cần bổ sung: P0/P1]`); trạng thái; KPI/cảnh báo; Desktop/Mobile; 16 đau điểm UX/UI kèm `file:line`; `ACD-R4-V2-01..12`, `A-R4-17..22`, `Q-R4-17..22`; chưa kiểm chứng runtime | Draft 0.1 — Ba nguồn, chờ `sdlc-pm` gate; Owner-directed; khách hàng/reviewer Pending |
