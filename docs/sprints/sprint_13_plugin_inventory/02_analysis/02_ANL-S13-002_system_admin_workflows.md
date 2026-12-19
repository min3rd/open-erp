# [ANL-S13-002] Phân Tích Luồng Công Việc Vai Quản Trị Hệ Thống (V1) — Rework 4 Sprint 13

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / phạm vi | ANL-S13-002 / Phân tích nghiệp vụ (Bước 02) / Sprint 13 — `sprint_13_plugin_inventory`, Rework 4 (2026-12-18); vai **V1 — Quản trị hệ thống** cấp tenant/công ty SME (không phải platform superadmin) |
| Trạng thái / phiên bản / cập nhật | **Draft 0.1 — chờ `sdlc-pm` gate**; nghiệm thu khách hàng/reviewer độc lập **Pending** / 0.1 / 2026-12-18 |
| Owner / reviewer | `sdlc-ba` / `sdlc-pm` (gate `TASK-765`); Chủ dự án là nguồn yêu cầu, không tự ký thay khách hàng |
| Nguồn yêu cầu | Owner-directed 2026-12-18 (nguyên văn tại [READ-S13-001 §10.1](../00_READING_GUIDE.md); [HANDOFF-S13-REWORK4](../07_items/00_HANDOFF-S13-REWORK4.md) §1); chưa phải chữ ký nghiệm thu |
| Đầu vào | [READ-S13-001](../00_READING_GUIDE.md) 1.6 · [RAW-S13-002](../01_raw_notes/02_RAW-S13-002_inventory_rework4_requirements_and_gap.md) 0.1 · [BENCH-S13-002](../03_benchmarks/02_BENCH-S13-002_inventory_rework4_software_benchmarks.md) 0.1 · [ANL-S13-001](./01_ANL-S13-001_inventory_workflows.md) 0.6 (lịch sử) · [CONF-S13-001](../04_confirmation/01_CONF-S13-001_sprint_13_scope_and_ac.md) 1.0 · [CONF-S13-002](../04_confirmation/02_CONF-S13-002_inventory_scope_delta_2026-12-16.md) 2.0 · [CONF-S13-003](../04_confirmation/03_CONF-S13-003_inventory_cold_chain_shelf_life_2026-12-16.md) 1.0 (Draft/Blocked) · [DES-UI-S13-001](../06_designs/ui/01_DES-UI-S13-001_inventory_ui.md) 0.7 · [DES-API-S13-001](../06_designs/api/01_DES-API-S13-001_inventory_api.md) 0.4 · [TR-S13-001](../08_testing/01_TR-S13-001_inventory_acceptance.md) 4.7 (lịch sử) · [UG-S13-INV-001](../../../06_user_guides/sprint_13_inventory_user_guide.md) 1.2 · [DEV-GUIDE-INV-001](../../../08_developer_guides/inventory_developer_guide.md) 0.2 · [ADR-S22-001](../../sprint_22_modular_monolith/05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md) 1.0 · [SYSTEM_BLUEPRINT](../../../system/architecture/SYSTEM_BLUEPRINT.md) 2.0 · code đọc trực tiếp: `plugins/inventory/**`, `ModuleRegistry.java`, `TenantModuleService.java`, `settings-layout.component.ts`, `scripts/sme/*` (danh mục tại §11) |
| Đọc trước / đọc tiếp | Đọc trước: [AGENTS.md](../../../../AGENTS.md), [core_sdlc.md](../../../../.agents/rules/core_sdlc.md), [agent_ba.md](../../../../.agents/rules/agent_ba.md), [documentation_standards.md](../../../../.agents/rules/documentation_standards.md), [ui_ux_standards.md](../../../../.agents/rules/ui_ux_standards.md) Mục 1–8, [api_standards.md](../../../../.agents/rules/api_standards.md), READ-S13-001 §10, RAW-S13-002, BENCH-S13-002, ADR-S22-001, SYSTEM_BLUEPRINT. Đọc tiếp (qua PM): `ANL-S13-003..005` (dự kiến) → `ANL-S13-006` (hành trình liên vai/UX/gap) → `CONF-S13-004` (scope/AC) → PM gate `TASK-765` → Architect `TASK-766`. |

> **Phân biệt loại nội dung:** **Đã kiểm chứng** = đọc trực tiếp tài liệu/code có dẫn chứng `file:line`; **Chưa kiểm chứng** = BA chưa chạy runtime/DB/browser trong phiên này (baseline theo work order); **Đề xuất** = nhận định BA, chờ Chủ dự án/PM/Architect xử lý. Tài liệu **không** thay `CONF-S13-004`, không đổi trạng thái item, không mở `FEAT-76`/Blocked, không commit/push/restart/xoá DB. Mã cục bộ của vai V1: `A-R4-V1-xx`, `Q-R4-V1-xx`, `BR-R4-V1-xx`, `ACX-V1-xx` (đề xuất, chưa phải `AC-S13-004-xx`); dùng lại mã chung `RAW`/`BENCH`/`GAP-R4-xx`.

---

## 1. Mục tiêu, phạm vi, Persona & JTBD

### 1.1. Mục tiêu và giới hạn tài liệu

Mô tả luồng làm việc thực tế của **Quản trị hệ thống cấp tenant** (V1) cho Sprint 13 trên **Modular Monolith SME** (ADR-S22-001 1.0): thiết lập tenant và module `inventory`; quản trị người dùng/vai trò/permission (16 permission inventory + permission Core liên quan); cấu hình chính sách kho; danh mục dùng chung; audit/giám sát; sao lưu/khôi phục ở mức quy trình; xử lý sự cố phân quyền và ủy quyền tạm thời. Tài liệu nêu rõ phần **thuộc Core/IAM/Platform** và phần **module inventory cung cấp/hiển thị**; không thiết kế lại Core, không đưa nghiệp vụ kho vào Core.

**Trong phạm vi phân tích:** persona/JTBD; trách nhiệm/quyền hạn/ma trận 16 permission; điều hướng–landing mong đợi; nhịp công việc; 8 luồng chính + 2 luồng ngoại lệ (`FL-R4-V1-xx`); trạng thái–chuyển trạng thái; KPI/cảnh báo; Desktop/Mobile; điểm đau UX/UI hiện tại và yêu cầu cải thiện; AC đề xuất cùng giả định/câu hỏi mở.

**Ngoài phạm vi:** thiết kế kỹ thuật DB/API/UI (thuộc Architect `TASK-766`), code, test/TR (QA `TASK-770`), sửa Core/shared, mở `FEAT-76`/kho lạnh, thêm dịch vụ nặng, đổi kiến trúc, tạo approval khách hàng.

### 1.2. Persona và JTBD

**Persona V1 [Đề xuất — dựa trên RAW-S13-002 §1.2 D-R4-04]:** "Quản trị hệ thống" của công ty SME Việt Nam (quy mô 20–100 nhân sự, 1–3 kho/chi nhánh), thường là quản trị viên CNTT hoặc trưởng vận hành kiêm nhiệm. Chịu trách nhiệm cấu hình tenant, tài khoản–vai trò, chính sách, giám sát thay đổi và phối hợp khôi phục khi sự cố. **Không** phải platform superadmin, **không** trực tiếp vận hành nhập/xuất/kiểm kê.

| Mã | User story (As a... I want... so that...) | Nguồn / khoảng trống |
| :--- | :--- | :--- |
| `US-R4-V1-01` | As a quản trị hệ thống tenant, I want kiểm tra và bật/tắt module inventory đúng phụ thuộc, so that module sẵn sàng cho vận hành mà dữ liệu cũ không bị mất. | GAP-R4-14; Core `tenant_modules` |
| `US-R4-V1-02` | As a quản trị hệ thống, I want tạo vai trò, gán permission inventory và gán người dùng, so that mỗi nhân sự chỉ có đúng quyền theo vị trí. | GAP-R4-13; 16 permission |
| `US-R4-V1-03` | As a quản trị hệ thống, I want thu hồi/chuyển giao quyền khi nhân sự nghỉ hoặc đổi vai, so that không còn quyền tồn đọng. | GAP-R4-13/15; offboarding |
| `US-R4-V1-04` | As a quản trị hệ thống, I want xem và cấu hình chính sách kho (âm tồn, QC, ngưỡng cảnh báo, kỳ), so that vận hành theo đúng chính sách của công ty. | GAP-R4-09; `GET/PUT /config` |
| `US-R4-V1-05` | As a quản trị hệ thống, I want quản lý danh mục dùng chung (UoM, nhóm hàng, lý do), so that dữ liệu kho thống nhất và báo cáo đúng. | GAP-R4-16; `TASK-683` Blocked |
| `US-R4-V1-06` | As a quản trị hệ thống, I want xem lịch sử thay đổi cấu hình/phân quyền/kỳ có người–thời gian–trước/sau, so that truy vết được khi có sự cố hoặc hậu kiểm. | GAP-R4-15; audit writers thiếu |
| `US-R4-V1-07` | As a quản trị hệ thống, I want phối hợp sao lưu/khôi phục/kiểm tra sức khỏe hệ thống SME, so that dữ liệu và cấu hình khôi phục đúng sau sự cố. | GAP-R4-14; `scripts/sme/*` |
| `US-R4-V1-08` | As a quản trị hệ thống, I want xử lý nhanh sự cố quyền/ủy quyền tạm thời có kiểm soát, so that công việc không bị đình trệ mà vẫn giữ SoD. | GAP-R4-10/15; chưa có time-bound |

### 1.3. Ngữ cảnh sử dụng

| Yếu tố | Thực tế vai V1 [Đề xuất] |
| :--- | :--- |
| Nơi làm việc | Văn phòng/ban quản trị, máy tính bàn; không đứng tại kệ. Sử dụng chủ yếu màn hình **Core settings** (`/settings/roles`, `/settings/modules`, `/settings/system`) và màn quản trị liên quan của module inventory (cấu hình chính sách, audit). |
| Tần suất | **Thiết lập ban đầu** (onboarding tenant, khoá học ngắn): tập trung. **Hằng ngày**: kiểm tra sức khỏe module, xử lý yêu cầu quyền/khóa tài khoản, duyệt mở khóa kỳ nếu được phân vai checker. **Hằng tuần**: rà soát người dùng–vai trò, thay đổi chính sách, kiểm tra kết nối danh mục. **Hằng tháng**: rà soát quyền định kỳ, thu hồi quyền tạm/ủy quyền, đối chiếu checklist thiết lập, phối hợp kiểm kê quyền. |
| Thiết bị | **Desktop `1440×1000`** là chính (≥1280px). **Mobile `390×844`** chỉ cho việc ngắn: xem trạng thái module, xem/chấp thuận mở khóa kỳ (nếu được phép), xác nhận ủy quyền khẩn, xem audit rút gọn; không phải nơi làm cấu hình phức tạp. |
| Áp lực thời gian | Bình thường ở mức thấp–trung bình; **cao** khi: tài khoản bị khóa/lộ mật khẩu, nhân sự nghỉ đột xuất, sự cố sau restore, mở khóa kỳ gấp để ghi sổ cuối tháng. Khi đó cần tìm đúng màn/đúng vai trong ≤ 3 thao tác và thấy ngay trạng thái hiện tại. |
| Kiến thức | Hiểu quy trình kho SME, vai trò 4 nhóm, khái niệm permission/SoD; **không** phải chuyên gia kỹ thuật sâu: không nên phải gõ UUID (checker/user/warehouse) hay đọc mã lỗi thô. |

---

## 2. Trách nhiệm, quyền hạn & ma trận quyền

### 2.1. Ranh giới Core/IAM/Platform vs module inventory

> **Đã kiểm chứng (đọc code).** Các đường dẫn API dưới đây thuộc Core/IAM/Platform, **không phải write scope** của module inventory; V1 dùng chúng như UI/API sẵn có.

| Hạng mục V1 dùng | Thuộc sở hữu | Bằng chứng đã đọc | Module inventory cung cấp/hiển thị gì |
| :--- | :--- | :--- | :--- |
| Đăng nhập, hồ sơ, mật khẩu, 2FA, session, chọn tenant | Core/IAM | `AuthResource.java` `/api/v1/auth/*`; `AccountResource.java` `/api/v1/account/*`; route `/select-tenant` | Không thuộc inventory; inventory chỉ nhận `tenant_id` từ JWT/tenant context |
| Người dùng tenant (danh sách/tra cứu) | Core/IAM | `UserRoleResource.java:58-70` `GET /api/v1/iam/users` (`core:user:read`) | Không có màn người dùng riêng trong inventory; inventory không tự lưu user |
| Vai trò & ma trận permission | Core/IAM | `RoleResource.java:60-160` (`core:permission:read`, `core:role:read/manage`); UI `/settings/roles` (`app.routes.ts:237-240`, `settings/roles/*`) | Permission inventory được khai báo tại `plugins/inventory/plugin.json:79-96` và `ModuleRegistry.java:313-329` để Core hiển thị/gán |
| Gán/gỡ vai trò cho người dùng | Core/IAM | `UserRoleResource.java:86-107` (`core:role:manage`); `assign-users-drawer.component.ts`; `iam.service.ts:120-128` | Không thuộc inventory; ảnh hưởng hiệu lực permission qua JWT/request |
| Chính sách dữ liệu (data scope/chi nhánh) | Core/IAM | `DataPolicyResource.java` `/api/v1/iam/data-*`; `TenantContext.branchIds()`; guard `InventoryPermissionGuard.java:60-80` | Guard inventory kiểm `warehouse.branchId` thuộc `branchIds()`; scope `warehouse_ids` đầy đủ **To Do** (DEV-GUIDE §5 dòng 78) |
| Bật/tắt module theo tenant | Core (ModuleRegistry) | `TenantModuleResource.java:31-70` `GET/PUT /api/v1/tenant/modules[/{moduleKey}]` (`core:module:read`/`core:module:manage`); `TenantModuleService.java:168-358`; UI `/settings/modules` (`module-admin.component.ts`) | Module khai báo 10 màn con + 16 permission (`ModuleRegistry.java:313-378`, `plugin.json:124-163`); module bị tắt → API inventory trả `403 MODULE_DISABLED_FOR_TENANT` (`ModuleAccessFilter.java:216-221`), dữ liệu **không bị xoá** (chỉ đổi trạng thái) |
| Cấu hình hệ thống tenant, notification defaults, UI prefs | Core | `/settings/system` (`core:tenant:settings-manage`, `app.routes.ts:256-259`); `TenantNotificationDefaultsResource.java`; `TenantUiPreferencesResource.java` | Không thuộc inventory; inventory policy riêng ở `/api/v1/inventory/config` |
| Audit toàn tenant / audit platform | Platform (không phải V1) | `PlatformAuditResource.java:29-70` `/api/v1/platform/audit-logs`; tenant chưa thấy API audit tổng hợp riêng | Module có `inventory:audit:read` → `/api/v1/inventory/audit` (theo entity); không có màn audit tổng hợp tenant cho V1 |
| Bật/tắt module & audit thao tác quản trị | Core | `TenantModuleService.java:343-358` ghi `AuditRecorder` (`platform_audit_logs`); giao diện tenant không có màn xem audit này | V1 chỉ thấy qua platform admin hoặc bổ sung sau (Q-R4-V1-02) |
| Danh mục dùng chung UoM/nhóm hàng/lý do | Module `catalog` (chưa có contract in-process) | `TASK-683` Blocked; RAW-S13-002 §2.4; inventory hiện có `sku_uoms` plugin-owned và reason trong DTO (`InventoryRequestDtos.java:37-43`) | Inventory dùng tạm dữ liệu nội bộ; khi có contract chuyển sang API in-process/outbox, **cấm REST liên module** |
| Sao lưu/khôi phục/doctor/migrate | Vận hành SME (script, không UI) | `scripts/sme/backup.mjs:3-9`, `restore.mjs`, `doctor.mjs`; [onpremise_operator_runbook](../../../07_deployment_guides/onpremise_operator_runbook.md) §0.4 | Không có nút backup trong app; V1 phối hợp quy trình, không phải UI nghiệp vụ |

### 2.2. Ma trận 16 permission inventory (hiện hành, đã kiểm chứng)

Nguồn permission: `plugins/inventory/plugin.json:79-96` = `ModuleRegistry.java:313-329`. Cột "Backend chặn" là `@RequirePermission`/guard đã đọc; cột "V1 đề xuất" là **Đề xuất** theo nguyên tắc least privilege/SoD, chờ xác nhận `Q-R4-01`/`Q-R4-03`.

| # | Permission | Chức năng (theo resource) | Backend chặn (đã đọc) | Vai kinh doanh chính | V1 đề xuất |
| :-- | :--- | :--- | :--- | :--- | :--- |
| 1 | `inventory:warehouse:read` | Xem kho, vùng, bin, tồn theo kho | `InventoryMasterDataResource.java:47,62,97,111` | V2, V3, V4 | **Có** (giám sát/cấu hình) |
| 2 | `inventory:warehouse:manage` | Tạo/sửa kho, zone/rack/bin, đóng băng bin | `InventoryMasterDataResource.java:70,79,87,119,130,139,148` | V2 | Không mặc định |
| 3 | `inventory:sku:read` | Xem SKU, UoM, lô, serial | `InventoryMasterDataResource.java:157,171,205,222,242` | V2, V4 | **Có** |
| 4 | `inventory:sku:manage` | Tạo/sửa/đổi trạng thái SKU, UoM, QC-hold lô | `InventoryMasterDataResource.java:179,188,196,213,234` | V2 | Không mặc định |
| 5 | `inventory:stock:read` | Tồn 5 chỉ số, khả dụng, thẻ kho, XNT, Aging, export | `InventoryStockResource.java:32,48,58,74,91,106` | V1–V4 | **Có** |
| 6 | `inventory:stock:write` | "Ghi sổ tồn kho" (theo tên quyền) | **Không thấy `@RequirePermission`/guard nào trong `plugins/inventory/src`** (grep 0; chỉ khai báo `plugin.json:85`, `ModuleRegistry.java:319`, seed QA) | (chưa có luồng thực) | **Không giao mặc định**; xem phát hiện F-01 |
| 7 | `inventory:reservation:manage` | Giữ hàng: list/get/create/release/cancel | `InventoryReservationResource.java:37,51,58,67,76` (cả list cũng cần manage) | V4, V3 | Không mặc định |
| 8 | `inventory:voucher:read` | Xem phiếu nhập/xuất/chuyển/kiểm kê, dòng, gợi ý picking | `InventoryReceiptResource.java:37,54,62`; `InventoryIssueResource.java:36,50,58,74`; `InventoryTransferResource.java:38`; `InventoryStocktakeResource.java:36,104` | V1–V4 | **Có** (giám sát) |
| 9 | `inventory:voucher:manage` | Tạo phiếu nhập/xuất/chuyển, submit phiếu nhập | `InventoryReceiptResource.java:69,78`; `InventoryIssueResource.java:65`; `InventoryTransferResource.java:50` | V4 | Không mặc định |
| 10 | `inventory:voucher:post` | Nhận/QC, pick/ghi sổ xuất, xuất/nhận chuyển | `InventoryReceiptResource.java:86,94`; `InventoryIssueResource.java:84,92`; `InventoryTransferResource.java:59,68` | V4 | Không mặc định |
| 11 | `inventory:voucher:approve` | Đảo phiếu, duyệt kiểm kê, xử lý lệch chuyển kho | `InventoryGovernanceResource.java:43`; `InventoryStocktakeResource.java:94`; `InventoryTransferResource.java:77` | V3 | Không mặc định |
| 12 | `inventory:stocktake:manage` | Tạo/start/count/review phiên kiểm kê | `InventoryStocktakeResource.java:48,57,65,78,86` | V4, V3 | Không mặc định |
| 13 | `inventory:period:manage` | Xem/tạo khóa kỳ, mở khóa kỳ | `InventoryGovernanceResource.java:52,64,73` | V2 (khóa), V3/V1 (checker mở) | **Có** — [Đề xuất] V1 làm checker độc lập mở khóa kỳ (Q-R4-V1-01) |
| 14 | `inventory:cost:view` | Xem `unit_cost`/`stock_value` | Không phải annotation: `InventoryPermissionGuard.java:56-57` (`canViewCost`), dùng tại `ReportService.java:91,221` khi trả tồn/báo cáo | V2/Kế toán | Không mặc định; cấp riêng khi cần (Q-R4-05) |
| 15 | `inventory:audit:read` | Xem audit, audit theo entity | `InventoryGovernanceResource.java:82,96` | V1, V3 | **Có** |
| 16 | `inventory:config:manage` | Xem/sửa cấu hình chính sách kho, plugin-manifest | `InventoryGovernanceResource.java:110,118,139` (GET config cũng cần manage) | V1, V2 | **Có** — nhưng cần tách quyền chỉ đọc nếu V2/V3 cần xem |

**Phát hiện permission (đã kiểm chứng code):**
- **F-01:** `inventory:stock:write` (ô 6) được khai báo nhưng **không được enforce** ở bất kỳ resource/guard nào đã grep trong `plugins/inventory/src`; cấp hay không cấp hiện **không tạo khác biệt hiệu lực**. Cần Architect/Developer xác nhận mục đích (dự kiến cho điều chỉnh tồn) hoặc ghi nợ kỹ thuật; không dùng nó làm căn cứ phân quyền V1 trong Rework 4.
- **F-02:** `GET /api/v1/inventory/config` yêu cầu `inventory:config:manage` (không có `config:read`); `GET /reservations` yêu cầu `reservation:manage`; danh sách kỳ yêu cầu `period:manage` → vai chỉ cần xem (V1 giám sát, V3 xem policy) không xem được nếu thiếu quyền ghi. [Đề xuất] thêm quyền đọc/hoặc chấp nhận cấp `config:manage` cho V1.
- **F-03:** `inventory:cost:view` không nằm trên annotation mà nằm trong guard/enricher; khi rà soát quyền cần kiểm cả DTO fields (`unit_cost`, `stock_value`) chứ không chỉ route.

### 2.3. Đề xuất bộ quyền vai V1 và SoD

**Bộ quyền V1 [Đề xuất — chờ `Q-R4-01`, `Q-R4-V1-01`]**: `inventory:warehouse:read`, `inventory:sku:read`, `inventory:stock:read`, `inventory:voucher:read`, `inventory:audit:read`, `inventory:config:manage`, `inventory:period:manage` (chỉ nếu V1 là checker mở khóa kỳ). **Không mặc định:** `warehouse:manage`, `sku:manage`, `stock:write`, `reservation:manage`, `voucher:manage/post/approve`, `stocktake:manage`, `cost:view`.

**Permission Core V1 cần (đã kiểm chứng tên trong code):** `core:role:read`, `core:role:manage`, `core:user:read`, `core:permission:read`, `core:module:read`, `core:module:manage`, `core:tenant:settings-manage`. Không cấp quyền platform (`/api/v1/platform/**` là platform superadmin, ngoài vai V1).

**Nguyên tắc SoD V1 [Đề xuất]:**
1. V1 **không** kiêm nhiếp vận hành mặc định (không tạo/ghi sổ phiếu, không duyệt kiểm kê); nếu doanh nghiệp nhỏ muốn gộp vai, phải ghi nhận ngoại lệ và chấp nhận SoD backend vẫn chặn tự duyệt (`SodGuard.java:11-15`; `ReversalService.java:200-204`).
2. Khóa kỳ: maker (V2) ≠ checker mở khóa (V3 hoặc V1) và checker ≠ actor gọi (backend chặn `checker == closed_by || checker == actor`).
3. Kiểm kê: người đếm (V4) ≠ người duyệt (V3); V1 không tự duyệt thay V3 nếu đã có V3; `SodGuard.requireDistinct`.
4. Đổi phương pháp giá vốn (`costingMethod`): backend hiện **luôn** chặn thay đổi bằng SoD (`ReportService.java:523-525` `sod(actor,actor,actor)`) → V1 không thể đổi qua API; UI phải hiển thị read-only/giải thích, không hứa đổi được.
5. Gán quyền: không tự nâng quyền vượt tenant; thay đổi role/user cần audit; [Đề xuất P2] cân nhắc 2 người duyệt cho thay đổi quyền quản trị (hiện chưa thấy cơ chế maker-checker trong IAM đã đọc).

**Phạm vi dữ liệu:** mọi đọc/ghi lọc `tenant_id` từ JWT + RLS fail-closed (CONF-S13-001 AC-01; ADR-S22-001); guard inventory kiểm kho thuộc `branchIds()` (`InventoryPermissionGuard.java:60-80`); scope `warehouse_ids` đầy đủ là To Do của Core (DEV-GUIDE §5 dòng 78; GAP-R4-13). V1 quản trị **toàn tenant**, không có quyền xem dữ liệu tenant khác; chuyển tenant qua `/select-tenant`/`/api/v1/auth/switch-tenant`.

**RACI sơ bộ cho việc của V1 (chỉ phần liên quan vai; ANL-S13-006 lập RACI 4 vai đầy đủ) [Đề xuất]:**

| Việc | V1 | V2 | V3 | V4 |
| :--- | :--- | :--- | :--- | :--- |
| Bật/tắt module, cấu hình tenant | R/A | I | I | I |
| Tạo role & gán permission/user | R/A | C | C | I |
| Cấu hình chính sách kho (tenant) | R | C | C | I |
| Chính sách/kho/ngưỡng theo kho, kỳ khóa | C/I | R | C | I |
| Duyệt kiểm kê, đảo phiếu, xử lý lệch | I | C | R/A | C |
| Mở khóa kỳ (checker) | R (nếu được phân vai) | C (maker) | R | I |
| Audit/truy vết sự cố | R | C | C | I |
| Sao lưu/khôi phục | R (phối hợp vận hành) | I | I | I |

---

## 3. Điều hướng, màn hình & landing mong đợi của V1

### 3.1. Hiện trạng điều hướng (đã kiểm chứng code)

- Core settings hiện có menu: `Quản lý vai trò` (`/settings/roles`), nhóm Dữ liệu (`/settings/sample-records`), nhóm Hệ thống (`/settings/system`, `/settings/modules`) — `src/frontend/web/src/app/features/settings/settings-layout.component.ts:102-125`; mặc định `/settings` chuyển về `roles` (`app.routes.ts:227-240`). **Không có mục người dùng tenant, audit tenant, sao lưu** trong menu này.
- Module inventory khai báo 10 màn con (`ModuleRegistry.java:334-378`; `plugin.json:137-148`) nhưng Core manifest DTO hiện **chưa forward `children`** (`settings-layout.component.ts:50-51,172-174` ghi chú rõ); do đó menu Core chỉ hiện 1 link "Quản lý kho" thay vì submenu 10 màn ( `TASK-686`, `TASK-687`, `TASK-672`, `TASK-673` đang mở/blocked; GAP-R4-14).
- Vào module, shell inventory dùng thanh tab riêng 10 màn (`inventory-plugin-shell.component.ts:29-40,73-84`), **mặc định điều hướng `/stock` cho mọi vai** (`:14` `DEFAULT_ROUTE = '/stock'`); chưa có landing theo vai, chưa có dashboard/inbox (GAP-R4-17).
- Chưa có màn cấu hình chính sách kho, chưa có màn audit tổng hợp, chưa có màn giữ hàng; 10 màn hiện tại đều là data-view dùng chung (`inventory-screen-configs.ts:126-397`).

### 3.2. Mười màn hiện tại đối chiếu với V1

| # | Màn (`key`) | Hiện có (đọc config) | V1 dùng cho | Khoảng trống cho V1 |
| :-- | :--- | :--- | :--- | :--- |
| 1 | `warehouses` | Danh mục kho; lọc `q`/`status`; tạo kho tối thiểu | Giám sát danh mục, mở từ landing/checklist | Tạo kho chỉ code/name/type, thiếu branch/bin_mode/policy (`inventory-list-screen.component.ts:913-923`; GAP-R4-08); nút tạo cần quyền V2 |
| 2 | `skus` | Danh mục SKU; lọc `q`/`tracking_mode`; tạo SKU tối thiểu | Giám sát danh mục, kiểm tra tracking | Chưa có barcode/category/min/max/safety/đa UoM trên form, còn sinh UUID client cho base UoM (`:925-948`; GAP-R4-08) |
| 3 | `stock` | Tồn 5 chỉ số, 5 stat card, tab `view`, lọc `q`, `warehouse_id` text, toggle `below_min`/`near_expiry` | Giám sát tồn, xác nhận phạm vi kho | `warehouse_id` còn text (`inventory-screen-configs.ts:193`); tab grouping chưa lọc thật (`ReportService` bỏ `view` — RAW §2.3) |
| 4 | `receipts` | Danh sách phiếu nhập, drawer stepper 1–2–3, nhận một phần/backorder | Giám sát tiến độ nhập; V1 không tạo/ghi sổ | Không có nút tạo phiếu (`actions: []` — `inventory-screen-configs.ts:232`); lọc `warehouse_id` text (GAP-R4-01/19) |
| 5 | `issues` | Danh sách phiếu xuất, drawer chọn chiến lược FEFO/FIFO/SERIAL, pick, post | Giám sát xuất; xem lý do chiến lược | Không có nút tạo phiếu (`actions: []` — `:260`); chưa có đóng gói/giao (GAP-R4-01/04) |
| 6 | `transfers` | Danh sách chuyển kho 2 band from/to, drawer stepper dispatch/receive | Giám sát In-Transit, phát hiện chuyến treo | Không có tạo phiếu (`actions: []` — `:287`), không xử lý chênh lệch trên UI (GAP-R4-05) |
| 7 | `stocktakes` | Danh sách đợt, blind count notice, stepper đếm/review/approve | Giám sát đợt; V1 không đếm/duyệt | Không có tạo đợt (`actions: []` — `:310`), chưa có view chênh lệch/voucher bù trừ (GAP-R4-06) |
| 8 | `stock-card` | Thẻ kho (posting_at, movement_type, qty_delta, before/after) | Tra cứu biến động khi điều tra | `from/to`, `sku_id`, `warehouse_id` text (`:330-333`); cần picker (GAP-R4-19) |
| 9 | `reports` | XNT/Aging; export chỉ đổi `format` + toast | Giám sát báo cáo; xuất file | `from/to` text bắt buộc XNT; export chưa tải file thật (RAW §3.1); chưa có báo cáo tồn theo Bin/dưới Min/cận hạn (GAP-R4-12) |
| 10 | `period-locks` | Danh sách kỳ, tạo kỳ, mở khóa; drawer text lý do + checker UUID | **Chính** cho V1: xem kỳ, làm checker mở khóa | Chưa có user-picker, hiển thị `closed_by`/maker, xác nhận nguy hiểm, audit; phụ thuộc `TASK-675`/`TASK-685`/`AC-33` (GAP-R4-11/15/19) |

### 3.3. Landing, menu và task inbox mong đợi (mức yêu cầu, không phải thiết kế HTML) [Đề xuất]

**Nguyên tắc:** V1 mở app phải thấy ngay **sức khỏe module + việc cần xử lý + lối tắt quản trị**, không bị đổ vào bảng Tồn kho `/stock` như V4. Landing là màn **đọc tổng hợp** dựng từ API thật hiện có (không cần bảng mới cho P0), có empty state trung thực khi thiếu nguồn dữ liệu.

| Khối trên landing V1 | Nội dung tối thiểu | Nguồn dữ liệu thật | Trạng thái / ưu tiên |
| :--- | :--- | :--- | :--- |
| Sức khỏe module | Trạng thái `inventory` ACTIVE/INACTIVE, phụ thuộc/dependents, platform Desktop/Mobile, `updated_at`; cảnh báo nếu đang INACTIVE | `GET /api/v1/tenant/modules` (`core:module:read`; `TenantModuleService.buildAdminRows`) | [Hiện có API] — UI landing [Cần bổ sung P0] |
| Tổng quan người dùng & vai trò | Số user/role; số role có permission inventory; user chưa có role; danh sách vai nghiệp vụ liên quan (`INV_WAREHOUSE_STAFF`, `INV_CHECKER`, `INV_ACCOUNTANT`, `TENANT_ADMIN`) | `GET /api/v1/iam/users` (`core:user:read`, paged), `/iam/roles`, `/iam/roles/{id}/permissions`; đếm client-side có `pageThrough` (cấm fix `size=100`) | [API hiện có; cần tổng hợp UI] [Cần bổ sung P0/P1] |
| Checklist thiết lập | (a) module ACTIVE; (b) có ≥1 role được gán inventory permission; (c) có user được gán vai; (d) đã xem/đặt chính sách; (e) có ≥1 kho & SKU; (f) có kỳ hiện tại hoặc đã khóa kỳ; (g) danh mục dùng chung từ `catalog` (nếu có hợp đồng) | Suy ra từ `tenant_modules`, `iam`, `GET /warehouses`, `GET /skus`, `GET /period-locks`, `GET /config` | [Cần bổ sung P0 cho (a)–(f); (g) P1] |
| Thay đổi cấu hình gần đây | 5–10 sự kiện gần nhất: ai, khi nào, đối tượng, trước→sau; gồm module, role/permission, policy, mở khóa kỳ | Inventory audit `/audit` (`audit:read`) + Core audit nếu có API tenant (hiện chỉ platform) | [Một phần] — nguồn thiếu (F-04, GAP-R4-15); [Cần bổ sung P0 tối thiểu các nguồn có thật + ghi rõ phần chưa có; P1 đầy đủ] |
| Việc cần nhắc / inbox | Chờ V1 xác nhận mở khóa kỳ; yêu cầu cấp/thu hồi quyền; role chưa có user; user chưa có role; module phụ thuộc chưa bật | Suy ra từ `/period-locks` (status ACTIVE? đang chờ), IAM roles/users, `tenant_modules` | [Cần bổ sung P1]; P0 chỉ checklist + shortcut |
| Quick actions | Tới `/settings/roles`, `/settings/modules`, màn Chính sách kho, `/period-locks`, audit; ẩn/disable theo permission kèm tooltip giải thích | Route có sẵn + route mới cho policy/audit | [Cần bổ sung P0/P1] |

**Menu/nhóm chức năng mong đợi của V1:**
1. **Quản trị hệ thống (Core, không sửa):** Vai trò (`/settings/roles`), Module (`/settings/modules`), Cài đặt hệ thống (`/settings/system`). Cần Core sửa để menu hiện đủ 10 màn con inventory (dependency `TASK-686/687/673`; ngoài write scope inventory).
2. **Quản trị kho (inventory):** giữ 10 màn con, gom nhóm trực quan theo tác vụ để V1 dễ tìm: *Danh mục* (Kho, Hàng hóa), *Tồn & báo cáo* (Tồn, Thẻ kho, Báo cáo), *Chứng từ* (Nhập, Xuất, Chuyển, Kiểm kê), *Kỳ & chính sách* (Khóa kỳ + **Chính sách kho** [Cần bổ sung P0]).
3. **Mục mới cho V1 [Đề xuất]:** "Chính sách kho" (thuộc inventory, `config:manage`), "Nhật ký thay đổi" (audit) — đặt trong quyền sở hữu của module inventory nếu UI/API bổ sung; không nhét vào Core. **Không** đưa màn giữ hàng/kiểm kê vào menu mặc định của V1 nếu thiếu quyền.

**Landing theo vai khác** (`ANL-S13-003..005` mô tả chi tiết): V2 thiên cấu hình/kho; V3 hàng chờ duyệt/lệch; V4 hàng chờ nhận–QC–xuất–chuyển–kiểm kê. V1 là **màn quản trị/giám sát**, không phải bảng tác nghiệp.

---

## 4. Nhịp công việc thực tế & phối hợp liên vai

### 4.1. Nhịp ngày / tuần / tháng (V1) [Đề xuất]

| Nhịp | Công việc chính | Liên hệ màn/API hiện có |
| :--- | :--- | :--- |
| **Đầu ngày** | Kiểm tra module `inventory` ACTIVE, không có lỗi phụ thuộc; xem có yêu cầu mở khóa kỳ/đổi quyền khẩn; nếu hôm trước có bảo trì/restore thì đối chiếu policy và kỳ khóa | Landing (mới), `/settings/modules`, `/period-locks`, `sme:doctor` |
| **Trong ngày** | Xử lý yêu cầu 403 của V4/V3 (thiếu permission? sai chi nhánh? module tắt? SoD?); gán role cho nhân sự mới; ghi nhận ủy quyền tạm cho ca vắng; làm checker mở khóa kỳ khi V2 yêu cầu | `/settings/roles`, `/iam/users`, `/period-locks` |
| **Hằng tuần** | Rà soát user–role mới/nghỉ; kiểm tra role không còn user hoặc user không có role; xem thay đổi cấu hình; xác nhận danh mục UoM/nhóm hàng với V2; kiểm tra dung lượng lưu backup | IAM APIs, landing checklist, audit |
| **Hằng tháng** | Rà soát quyền định kỳ (least privilege), thu hồi ủy quyền tạm; đối chiếu checklist thiết lập; phối hợp V3/V2 trong kỳ kiểm kê/khoá kỳ; xác nhận backup/restore drill theo runbook nếu cần | IAM, `/period-locks`, `sme:backup/restore/doctor` |
| **Cuối kỳ/đột xuất** | V2 khóa kỳ; V1 checker mở khóa kỳ có lý do khi phát sinh chứng từ; xử lý sau restore; khoá tài khoản khẩn khi lộ thông tin | `/period-locks` (drawer), runbook |

### 4.2. Đầu ca / giữa ca / cuối ca

V1 **không trực ca kho** theo nghĩa đứng kệ; nhưng có nhịp "ca gián tiếp" tại văn phòng: **đầu ca ngày** (kiểm tra sức khỏe/việc chờ), **giữa ca** (xử lý yêu cầu quyền/kỳ đột xuất), **cuối ca/ngày** (chốt ủy quyền tạm cần gỡ, ghi chú bàn giao cho ngày sau). Khi vắng mặt, V1 cần bàn giao người checker kỳ thay thế (hiện không có tính năng ủy quyền có thời hạn — `Q-R4-V1-03`).

### 4.3. Phối hợp liên vai (đầu vào cho `CJ-R4-xx` tại ANL-S13-006)

| Điểm bàn giao | Từ → Đến | Nội dung | Cơ chế hiện có / thiếu |
| :--- | :--- | :--- | :--- |
| Bật module & cấp role ban đầu | V1 → V2, V3, V4 | Module ACTIVE; role đúng permission; user nhận tài khoản | Core module/roles; thiếu landing/checklist |
| Yêu cầu chính sách mới | V2 → V1 | Đề xuất đổi âm tồn/QC/ngưỡng cảnh báo | Chưa có màn policy/audit; V1 phải gọi API hoặc chờ |
| Báo 403/lỗi quyền | V4/V3/V2 → V1 | User, thao tác, mã lỗi, thời điểm | Toast lỗi hiện chỉ hiện message `code` (`inventory-list-screen.component.ts:1131-1138`); không ghi log yêu cầu |
| Mở khóa kỳ | V2 (maker) → V1 hoặc V3 (checker) | Lý do, kỳ, người duyệt | `/period-locks` + SoD; thiếu user-picker/audit |
| Duyệt kiểm kê lệch lớn | V4 → V3 → (V1 giám sát) | Phiên, chênh lệch, quyết định | `stocktake:manage`/`voucher:approve`; chưa có view chênh lệch |
| Sau restore/sự cố | Ops/V1 → V2, V3, V4 | Thời điểm khôi phục, dữ liệu nào về mốc nào, policy nhập lại | Runbook + `sme:restore`; thiếu thông báo trong app |

### 4.4. Luồng bất thường đặc trưng V1 (tiền đề cho ngoại lệ §5)

Nhân sự nghỉ đột xuất; tài khoản bị khóa/lộ mật khẩu; yêu cầu 403 dồn dập sau đổi vai; module bị tắt hoặc phụ thuộc chưa bật; mở khóa kỳ gấp cuối tháng; policy bị mất/không khớp sau restore; trùng vai maker-checker; cấp quyền khẩn khi người phụ trách vắng; thay đổi role ngoài ý muốn.

---

## 5. Quy tắc nghiệp vụ & luồng end-to-end vai V1

### 5.1. Quy tắc nghiệp vụ (`BR-R4-V1-xx`)

| Mã | Quy tắc | Căn cứ / loại |
| :--- | :--- | :--- |
| `BR-R4-V1-01` | Mọi đọc/ghi inventory và quản trị dùng `tenant_id` từ danh tính đã xác thực (JWT) + RLS fail-closed; cấm tin `tenant_id` client gửi; V1 tenant A không thấy user/role/module/dữ liệu tenant B. | ADR-S22-001 1.0; CONF-S13-001 AC-01; `InventoryPermissionGuard.java:60-80` — **Đã kiểm chứng code/quy định** |
| `BR-R4-V1-02` | RBAC least privilege: permission chỉ hiệu lực khi được gán qua role cho user; `@RequirePermission`/guard backend là lớp chặn cuối; ẩn/disable trên UI **không** thay thế backend. `inventory:stock:write` hiện không được enforce → không dùng làm căn cứ phân quyền hiệu lực. | F-01/F-02; `ModuleRegistry.java:313-329`; `InventoryPermissionGuard.java:52-57` — Đã kiểm chứng code |
| `BR-R4-V1-03` | SoD: maker ≠ checker cho mở khóa kỳ (`checker ≠ closed_by` và `checker ≠ actor`), duyệt kiểm kê (`SodGuard`), đảo phiếu; đổi `costingMethod` bị chặn SoD; V1 không mặc định giữ quyền tác nghiệp ghi sổ. | `SodGuard.java:11-15`; `ReversalService.java:200-204`; `ReportService.java:523-525` — Đã kiểm chứng code; phần mở rộng là **Đề xuất** |
| `BR-R4-V1-04` | Bật module cần mọi dependency ACTIVE; tắt module bị chặn nếu còn dependent ACTIVE; tắt **không xoá dữ liệu** (chỉ đổi trạng thái); module tắt → API trả `403 MODULE_DISABLED_FOR_TENANT` và ẩn khỏi manifest; bật/tắt có kiểm `expected_version` và ghi audit. | `TenantModuleService.java:168-303,305-358`; `ModuleAccessFilter.java:216-221` — Đã kiểm chứng code |
| `BR-R4-V1-05` | Chính sách kho: mặc định tenant (`allow_negative_default`, `require_qc_default`, `near_expiry_days`, `stale_transit_days`, `costing_method`) chỉ `config:manage` được xem/sửa; từng kho có override `allow_negative_stock`/`require_qc`; chính sách ảnh hưởng hành vi ghi sổ/kho và cảnh báo; thay đổi phải có audit. | `ReportService.java:520-565`; `InventoryRequestDtos.java:132-133`; `InventoryGovernanceResource.java:108-123` — Đã kiểm chứng code; audit/isolation là **Đề xuất** |
| `BR-R4-V1-06` | Truy vết: thay đổi cấu hình, phân quyền, module, khóa/mở kỳ phải có ai–khi nào–trước/sau; `inventory_audit_logs` append-only; hành vi chứng từ đã ghi sổ không sửa/xoá, chỉ đảo bằng bút toán đối ứng. | ANL-S13-001 (lịch sử); `InventoryAuditTrail`; GAP-R4-15; TR-S13-001 §8 ghi thiếu writer — Đã kiểm chứng khoảng trống |
| `BR-R4-V1-07` | Kỳ khoá: sau khi đóng đến `T`, mọi ghi sổ/đảo có `posting_at <= T` bị chặn `ERR_PERIOD_CLOSED`; mở khóa bắt buộc lý do + checker UUID hợp lệ, SoD; trùng `period_month` → `INV_PERIOD_OVERLAP`; trạng thái dẫn xuất `ACTIVE` (chưa mở) / `UNLOCKED`. | `ReversalService.java:145-210`; `InventoryDtoEnricher.java:277-287`; CONF-S13-001 AC-13/21; CONF-S13-002 AC-24/33 — Đã kiểm chứng code |
| `BR-R4-V1-08` | Danh mục dùng chung (UoM, nhóm hàng, lý do) phải lấy qua hợp đồng in-process `api/` hoặc outbox của module sản xuất, **cấm REST liên module**; khi chưa có hợp đồng (`TASK-683` Blocked) chỉ dùng dữ liệu plugin-owned và nêu rõ khoảng trống, không bịa danh mục. | AGENTS.md NGHIÊM CẤM 24; ADR-S22-001; GAP-R4-16 — Quy định; trạng thái gap Đã kiểm chứng |
| `BR-R4-V1-09` | Không sinh UUID ngẫu nhiên phía client cho identity (idempotency/base UoM); ID do server/quy ước cấp; mọi mutation dùng idempotency key hợp lệ; cấm `size=100` cố định, dùng phân trang/`pageThrough`. | CONF-S13-002 AC-33; `inventory-list-screen.component.ts:926-933,997,1219` — Đã kiểm chứng code; sửa là **Đề xuất P0/P1** |
| `BR-R4-V1-10` | Bất biến UI: 100% i18n `vi/en` parity, Zero-Emoji, stable ID `inventory-<screen>-<element>[-<key>]`, route/drawer-driven state (F5/Back/Forward), anti-modal, bảng sticky có lọc/sort/cột/context menu, touch ≥ 40px, safe-area, Desktop ≥1280px + Mobile 390×844, 0 `console.error`, 0 `.spec.ts`, không H2/mock DB. | AGENTS.md; `ui_ux_standards.md` Mục 1–8; CONF-S13-001 AC-18/19/20; CONF-S13-002 AC-26..33 — Quy định |
| `BR-R4-V1-11` | Sao lưu trước nâng cấp/migration; restore vào DB sạch/đích, chạy `sme:doctor` sau; không thao tác phá dữ liệu khi chưa có backup; cấu hình policy hiện ở Redis **không nằm trong `sme:backup` (pg_dump)** nên phải ghi nhận/nhập lại hoặc chuyển lưu DB. | `scripts/sme/backup.mjs:3-9`; `ReportService.java:532-540`; runbook §0.4 — Đã kiểm chứng code/script; quyết định lưu trữ là **Đề xuất** (Q-R4-V1-02) |
| `BR-R4-V1-12` | Không mở `FEAT-76`/`CONF-S13-003`/item Blocked; không thêm dịch vụ nặng; không sửa Core/shared ngoài write scope; không tự đổi trạng thái item; không tự ký approval. | `HANDOFF-S13-REWORK4` §1; READ-S13-001 §10.3 — Quy định |

### 5.2. Từng luồng end-to-end

> Quy ước: **Nền** ghi `[Hiện có]`/`[Cần bổ sung: P0/P1/P2]`; P0 = khả thi trong một đợt Rework 4 trên monolith; P1 = sau P0/phụ thuộc nhỏ; P2 = backlog/không mở. Cột "Lỗi" ghi mã chuẩn `UPPER_SNAKE_CASE` hiện hành hoặc yêu cầu i18n.

#### FL-R4-V1-01 — Thiết lập tenant, bật/tắt module inventory (P0)

- **Mục tiêu:** xác nhận tenant có `inventory` ACTIVE đúng phụ thuộc để các vai vào làm việc; tắt/bật lại an toàn mà giữ nguyên dữ liệu.
- **Kích hoạt:** tenant mới/onboarding; V1 kiểm tra định kỳ; cần tắt module tạm thời.
- **Tiền điều kiện:** đăng nhập tenant; `core:module:read`/`core:module:manage`; các module phụ thuộc (nếu `inventory` khai báo dependencies — hiện `[]` theo `plugin.json:64`) ACTIVE; kết nối Core.
- **Nền:** [Hiện có] Core UI `/settings/modules` + API tenant modules + audit module + `ModuleAccessFilter`; [Cần bổ sung P0] landing V1 hiển thị sức khỏe module & checklist.

| # | Tác nhân | Hành động / UI mong đợi | Dữ liệu vào | Phản hồi / trạng thái | Thông báo / lỗi |
| :-- | :--- | :--- | :--- | :--- | :--- |
| 1 | V1 | Mở `/settings/modules`; bảng module hiện tên, mô tả, trạng thái, phụ thuộc, nền tảng, cập nhật, hành động | page/filter/sort URL (`module-admin-query.ts`) | `GET /api/v1/tenant/modules` trả danh sách (kèm `inventory`) | Empty/error có retry (Core) |
| 2 | V1 | Chọn `inventory` → drawer bật/tắt (`?drawer=toggle&module=inventory`) xem tác động (module + trạng thái đích) rồi xác nhận | `{status: ACTIVE hoặc INACTIVE, expected_version}` | `PUT /api/v1/tenant/modules/inventory`; trả `status`, `updatedAt`, version; menu/manifest refresh | 409 `MODULE_STATUS_CONFLICT` (tải lại); 409 `MODULE_DEPENDENCY_NOT_ENABLED`/`MODULE_DEPENDENCY_CONFLICT` (nêu module thiếu/vướng); 403 |
| 3 | Hệ thống | Ghi audit thao tác module; cập nhật `tenant_modules`; phát hiện bật/tắt | actor từ JWT | Row đổi trạng thái; `enabled_at/by` hoặc `disabled_at/by`; audit `AuditRecorder` | Không có thông báo trong app cho V2–V4 (đề xuất thông báo sau, P2) |
| 4 | V1 (kiểm chứng) | Khi ACTIVE: mở `/apps/inventory` thấy 10 màn theo quyền; khi INACTIVE: gọi API inventory nhận lỗi rõ, menu ẩn module; bật lại thấy dữ liệu cũ còn nguyên | — | Tắt module **không** xoá dữ liệu (chỉ đổi status); API trả `403 MODULE_DISABLED_FOR_TENANT` params `module=inventory`; manifest loại module | i18n lỗi `MODULE_DISABLED_FOR_TENANT` phía gọi; không lộ UUID |
| 5 | V1 | Ghi chú bàn giao cho V2/V4 (bật module → có thể vào; tắt → dừng tác nghiệp) | — | — | [Cần bổ sung P1: thông báo nội bộ/checklist] |

- **Hậu điều kiện:** `tenant_modules.module_key='inventory'` đúng trạng thái; audit có bản ghi; menu/quyền phù hợp.
- **Bàn giao & BR:** V2/V4 nhận quyền sau bật; dừng tác nghiệp khi tắt; `BR-R4-V1-01, 04, 06, 12`.
- **Ngoại lệ:** dependency/dependent chưa ACTIVE; version conflict do người khác vừa đổi; module đang bị platform quản lý (source PLATFORM — audit action khác); `TASK-666` môi trường.

#### FL-R4-V1-02 — Tạo vai trò, gán permission và gán người dùng (P0)

- **Mục tiêu:** cấu hình đúng tập quyền của một vai nghiệp vụ (V2/V3/V4 hoặc vai hỗ trợ) trong 16 permission inventory, gán cho user và kiểm chứng hiệu lực/403.
- **Kích hoạt:** thiết lập ban đầu; nhân sự mới; thay đổi vị trí; yêu cầu từ V2/V3.
- **Tiền điều kiện:** `core:role:read`, `core:role:manage`, `core:user:read`, `core:permission:read`; user thuộc tenant; module inventory ACTIVE.
- **Nền:** [Hiện có] Core `/settings/roles` (role matrix, role-form-drawer, assign-users-drawer), IAM API roles/permissions/user-roles; UI gating inventory còn mỏng (`inventory-list-screen.component.ts:236,274-279`). [Cần bổ sung P0] UI inventory gate theo từng permission + thông báo 403 đúng ngữ cảnh; [P1] trái tim quyền theo vai hiển thị trong landing V1.

| # | Tác nhân | Hành động / UI mong đợi | Dữ liệu vào | Phản hồi / trạng thái | Thông báo / lỗi |
| :-- | :--- | :--- | :--- | :--- | :--- |
| 1 | V1 | Mở `/settings/roles`; xem danh sách role + ma trận permission (nhóm `inventory:*` dễ nhận biết) | — | `GET /api/v1/iam/roles`, `/iam/permissions` | Loading/empty/error Core |
| 2 | V1 | Tạo role mới (mã/tên/mô tả) hoặc chọn role có sẵn; note phạm vi tenant | form role | `POST /api/v1/iam/roles`; role xuất hiện | Trùng mã/validation; 403 `COMMON_PERMISSION_REQUIRED` |
| 3 | V1 | Tích chọn permission inventory theo vai (ví dụ Thủ kho 9 mã theo TR-S13-001 §11.4; Checker/Kế toán 6/5 mã tại TR §11.4 — reading guide §9.1 ghi 7/6 sau bổ sung `warehouse:read`, cần PM đối soát; không gồm `stock:write` vì F-01); không wildcard; lưu | mảng permission ID/code | `PUT /api/v1/iam/roles/{id}/permissions`; trả tổng permission được cấp | Thiếu quyền/403; không cho gán permission ngoài catalog |
| 4 | V1 | Mở drawer gán người dùng cho role; tìm user (không nhập UUID); chọn và lưu | userId + roleId | `POST /api/v1/iam/users/{userId}/roles`; role gắn user | User không thuộc tenant → lỗi; trùng role → idempotent/ghi chú |
| 5 | Hệ thống | Người dùng nhận permission qua phiên/JWT mới; backend chặn `@RequirePermission`; UI ẩn/disable nút không đủ quyền | — | 200 khi đủ quyền; 403 khi thiếu; `GET /iam/users/{id}/roles` phản ánh | 403 map `COMMON_PERMISSION_REQUIRED` i18n; không lộ mã nội bộ |
| 6 | V1 | Kiểm chứng bằng user thật: thử action ngoài quyền (tạo phiếu/duyệt) phải 403; thao tác trong quyền thành công; ghi nhận biên bản | — | Kết quả thực tế + audit IAM (nếu đọc được) | [Cần bổ sung P1] audit role/permission hiển thị cho V1 (hiện không có UI audit tenant — F-04) |

- **Hậu điều kiện:** role có đúng permission; user được gán; hiệu lực kiểm chứng; SoD không bị vô hiệu.
- **Bàn giao & BR:** V2/V3/V4 bắt đầu tác nghiệp; lỗi thiếu quyền quay lại V1; `BR-R4-V1-01, 02, 03, 06`.
- **Ngoại lệ:** permission `inventory:stock:write` không có tác dụng (F-01); cần quyền đọc config/reservation/period mà API đòi quyền manage (F-02); user đang đăng nhập cần refresh; role Checker trùng maker; `Q-R4-01` chưa chốt cách ánh xạ 4 vai.

#### FL-R4-V1-03 — Thu hồi quyền, chuyển giao khi nhân sự nghỉ/chuyển vai (P0)

- **Mục tiêu:** loại bỏ quyền không còn phù hợp, bảo đảm có người kế nhiệm cho vai trò quan trọng và không bỏ trống người duyệt SoD.
- **Kích hoạt:** thông báo nghỉ việc/đổi vai từ HR/employee (hoặc V2/V3 đề nghị); rà soát định kỳ.
- **Tiền điều kiện:** `core:role:manage`, `core:user:read`; biết danh sách role hiện có của user (`GET /iam/users/{id}/roles`); có người kế nhiệm nếu là role duy nhất.
- **Nền:** [Hiện có] gỡ role qua API/Drawer `/settings/roles`; [Cần bổ sung P1] checklist nghỉ việc & rà soát quyền định kỳ trên landing; [Chưa kiểm chứng] cơ chế vô hiệu hóa/khóa tài khoản tenant dành cho V1 (hiện thấy khoá user chủ yếu ở platform resource `/api/v1/platform/users/{id}/lock`).

| # | Tác nhân | Hành động / UI mong đợi | Dữ liệu vào | Phản hồi / trạng thái | Thông báo / lỗi |
| :-- | :--- | :--- | :--- | :--- | :--- |
| 1 | V1 | Tra user trong `/settings/roles` (assign-users) hoặc `GET /api/v1/iam/users`; xem role hiện có | từ khóa user | Danh sách role/user liên quan | Không tìm thấy → empty state rõ |
| 2 | V1 | Kiểm tra role nhạy cảm (checker mở kỳ, người duyệt kiểm kê, người giữ `config:manage`) và tìm người kế nhiệm trước khi gỡ | — | Cảnh báo nếu role chỉ còn 1 user | [Cần bổ sung P1] cảnh báo "role không còn user/không có checker" |
| 3 | V1 | Gỡ role không phù hợp khỏi user | userId, roleId | `DELETE /api/v1/iam/users/{userId}/roles/{roleId}`; role bị gỡ | 403/404; audit IAM |
| 4 | V1 | Với nhân sự nghỉ hẳn: phối hợp vô hiệu hóa/khóa tài khoản (Core) và thu hồi phiên; kiểm tra user không còn role | — | Tài khoản không đăng nhập/không còn quyền hiệu lực | [Cần bổ sung/xác nhận] UI tenant cho khóa user; test phiên cũ (Q-R4-V1-04) |
| 5 | V1 | Kiểm chứng user mất quyền nhận 403, người kế nhiệm thao tác được; ghi biên bản | — | Kết quả + audit | [Cần bổ sung P1] audit hiển thị trên landing |

- **Hậu điều kiện:** user không còn quyền thừa; vai trò quan trọng có người thay; truy vết thay đổi.
- **Bàn giao & BR:** V2/V3/V4 cập nhật người phụ trách; `BR-R4-V1-01, 02, 03, 06`.
- **Ngoại lệ:** gỡ nhầm người duy nhất giữ role → khôi phục role + kiểm chứng; token cũ còn hiệu lực đến hết hạn (cần xác nhận cơ chế thu hồi phiên — Q-R4-V1-04); nhân sự dùng chung tài khoản (khuyến nghị cấm).

#### FL-R4-V1-04 — Cấu hình chính sách kho theo tenant (P0 — có điều kiện delta backend/UI)

- **Mục tiêu:** xem/đặt chính sách mặc định toàn tenant: cho phép âm tồn, bắt buộc QC, ngưỡng cận hạn, ngưỡng cảnh báo chuyển kho treo, phương pháp giá vốn (hiển thị bất biến); ghi nhận thay đổi.
- **Kích hoạt:** thiết lập ban đầu; thay đổi chính sách theo quyết định kinh doanh; yêu cầu từ V2.
- **Tiền điều kiện:** `inventory:config:manage`; các module liên quan (không bắt buộc); hiểu tác động chính sách lên ghi sổ/kiểm kê.
- **Nền:** [Hiện có backend] `GET/PUT /api/v1/inventory/config` (`InventoryGovernanceResource.java:108-123`; `ReportService.java:516-565`), DTO `ConfigUpdateRequest` (`InventoryRequestDtos.java:132-133`); [Cần bổ sung P0] **màn Chính sách kho** (chưa có trong 10 screen configs), audit thay đổi, chỉ báo landing; [Cần bổ sung P1] lưu DB/backup policy (Q-R4-V1-02), tách quyền đọc.

| # | Tác nhân | Hành động / UI mong đợi | Dữ liệu vào | Phản hồi / trạng thái | Thông báo / lỗi |
| :-- | :--- | :--- | :--- | :--- | :--- |
| 1 | V1 | Mở màn "Chính sách kho" (đề xuất route trong nhóm Quản trị kho; ID do DES-UI chốt); xem giá trị hiện hành và tooltip giải thích từng chính sách | — | `GET /config` trả `costing_method=AVCO`, `allow_negative_default`, `require_qc_default`, `near_expiry_days[]`, `stale_transit_days` (mặc định AVCO/false/false/[]/3 — `ReportService.java:564`) | 403 nếu thiếu quyền; 503 config store unavailable (`RETRY-AFTER`) |
| 2 | V1 | Sửa toggle/ngày; lưu; validate client + server (số ngày ≥0, phần tử ngày hợp lệ, không rỗng tùy chọn) | payload snake_case | `PUT /config` trả ConfigDto mới; toast thành công góc trên phải (hoặc inline theo `Drawer`/route) | 400 `INV_VALIDATION_REQUIRED` theo field; `SOD_VIOLATION` nếu đổi `costing_method`; lỗi Redis 503 |
| 3 | Hệ thống | Ghi audit ai–khi nào–trước/sau; đưa sự kiện vào "thay đổi cấu hình gần đây" | actorId | [Cần bổ sung P0] hiện `putConfig` **không ghi audit** (ReportService.java:520-541); không có `audit_event` | [Cần bổ sung] hiển thị lỗi rõ nếu audit thất bại hay ghi best-effort (Architect chốt) |
| 4 | Hệ thống | Áp dụng chính sách: mặc định tenant; kho có `allow_negative_stock`/`require_qc` riêng khi tạo/cập nhật kho; ngưỡng cận hạn/treo dùng cho cảnh báo/báo cáo | — | Ghi sổ tôn trọng cờ âm tồn/QC; báo cáo dùng ngưỡng | Lưu ý: `near_expiry` lọc báo cáo còn hardcode 7 ngày (`ReportService.java:141-147` theo RAW) → cần nối chính sách (delta) |
| 5 | V1 | Kiểm chứng: đọc lại cấu hình sau F5; thử đổi `costing_method` thấy bị chặn và giải thích đúng; kiểm tra policy từng kho nếu UI kho hỗ trợ | — | Trạng thái khớp; thông báo read-only cho costing | [Cần bổ sung P0] không hứa đổi được costing; hiển thị lý do SoD bằng i18n |

- **Hậu điều kiện:** chính sách tenant cập nhật; thay đổi truy vết (sau delta audit); V2/V4 thao tác theo chính sách mới.
- **Bàn giao & BR:** V2 cấu hình kho/ngưỡng theo policy; V4 chịu ảnh hưởng âm tồn/QC; V3 giám sát; `BR-R4-V1-03, 05, 06, 11`.
- **Ngoại lệ:** policy đang ở Redis không nằm trong backup PG; đổi costing bị chặn; Redis lỗi; kho có override mâu thuẫn mặc định (UI cần nêu rõ phạm vi áp dụng).

#### FL-R4-V1-05 — Quản trị danh mục dùng chung: UoM, nhóm hàng, lý do (P1 — phụ thuộc `catalog`)

- **Mục tiêu:** chuẩn hóa danh mục dùng chung để SKU/UoM/điều chỉnh nhất quán giữa các kho và báo cáo.
- **Kích hoạt:** trước khi V2 tạo SKU; khi mở rộng đơn vị tính/nhóm hàng/lý do xuất–nhập–điều chỉnh.
- **Tiền điều kiện:** module `catalog` ACTIVE; hợp đồng in-process/outbox khả dụng (hiện `TASK-683` Blocked); quyền quản trị catalog tương ứng (Core/module sản xuất, không thuộc inventory).
- **Nền:** [Hiện có] UoM plugin-owned theo SKU (`sku_uoms`; `POST /skus/{id}/uoms`); lý do là chuỗi/option trong DTO; [Cần bổ sung P1] contract `catalog` + picker; **không** dùng REST `/catalog/lookup` (NGHIÊM CẤM 24).

| # | Tác nhân | Hành động / UI mong đợi | Dữ liệu vào | Phản hồi / trạng thái | Thông báo / lỗi |
| :-- | :--- | :--- | :--- | :--- | :--- |
| 1 | V1 | Mở danh mục catalog (module `catalog`) tạo/sửa UoM, nhóm hàng, lý do; hoặc V2 quản lý UoM plugin-owned khi contract chưa có | mã/tên/quy đổi | Danh mục được lưu ở module sản xuất | 403/trùng mã; lỗi rõ |
| 2 | Hệ thống | Inventory đọc danh mục qua API in-process/outbox; cache/refresh an toàn; không gọi REST chéo | — | Picker SKU/UoM/nhóm/lý do hiển thị `mã - tên` | Khi unavailable → `inventory.catalog.unavailable` (i18n, DES-UI 0.7 §15.6) |
| 3 | V1 | Kiểm tra SKU chọn đúng UoM/nhóm; lý do xuất/nhập xuất hiện trong phiếu/điều chỉnh | — | Dữ liệu thống nhất | [Cần bổ sung P1] thông báo khi catalog tắt/không đủ quyền |

- **Hậu điều kiện:** danh mục dùng chung sẵn sàng; V2 tạo SKU tham chiếu đúng; báo cáo đồng nhất.
- **Bàn giao & BR:** V1/V2 → V4 dùng lý do/UoM; `BR-R4-V1-08, 02`.
- **Ngoại lệ:** catalog unavailable/Blocked; UoM trùng; SKU đã dùng UoM không cho xoá; di trú dữ liệu `sku_uoms` khi có contract (Architect quyết).

#### FL-R4-V1-06 — Kiểm soát khóa kỳ & mở khóa kỳ với SoD (P0 nền hiện có, P1 hoàn thiện)

- **Mục tiêu:** bảo đảm kỳ khoá đúng người, mở khóa có lý do và checker độc lập; V1 làm checker khi được phân vai.
- **Kích hoạt:** V2 khóa kỳ tháng; phát sinh chứng từ cần ghi sổ sau ngày khóa → V2 đề nghị mở khóa → V1/V3 checker xử lý.
- **Tiền điều kiện:** `inventory:period:manage`; kỳ đã được tạo (có `closed_until`, `closed_by`); checker khác maker và khác actor gọi; có user hợp lệ trong tenant.
- **Nền:** [Hiện có] màn `period-locks`, tạo kỳ, nút mở khóa, API unlock + SoD backend; [Cần bổ sung P1] user-picker loại trừ maker, hiển thị maker/closed_by, xác nhận thao tác nguy hiểm, audit, thông báo; phụ thuộc `TASK-675`/`TASK-685`/`AC-33`.

| # | Tác nhân | Hành động / UI mong đợi | Dữ liệu vào | Phản hồi / trạng thái | Thông báo / lỗi |
| :-- | :--- | :--- | :--- | :--- | :--- |
| 1 | V1 | Mở màn Khóa kỳ; xem danh sách kỳ (tháng, `closed_until`, trạng thái badge `ACTIVE`/`UNLOCKED`, người duyệt nếu có) | lọc/trang URL | `GET /api/v1/inventory/period-locks` (yêu cầu `period:manage`) | 403; empty state khi chưa có kỳ |
| 2 | V1 | Mở drawer kỳ cần mở; xem **maker (`closed_by`)** và người mở (nếu có); đọc lưu ý SoD | — | [Hiện có] period fields; [Cần bổ sung P0/P1] hiển thị `closed_by` dạng tên/mã (hiện DTO có `closed_by` nhưng drawer chưa render — `inventory-list-screen.component.html:653-679`) | Không hiển thị UUID |
| 3 | V1 | Nhập lý do mở khóa; chọn checker/người duyệt qua **user-picker** lọc người đủ quyền, **loại trừ maker và chính actor**; xác nhận trên bước xác nhận (inline/drawer, không modal) | `{reason, checker_user_id}` | [Hiện có] request + backend validate/SoD (`ReversalService.java:171-210`); [Cần bổ sung P1] picker thay ô text UUID (`inventory-list-screen.component.html:690-697`) | 400 `INV_PERIOD_UNLOCK_REASON_REQUIRED`; 400 `INV_VALIDATION_REQUIRED` field `checker_user_id`; 403 `SOD_VIOLATION`; 404 `INV_PERIOD_NOT_FOUND` |
| 4 | Hệ thống | Mở khóa: set `unlocked_at`, `unlock_reason`, `unlock_approver_id`; kỳ chuyển `UNLOCKED`; audit + thông báo cho V2/V3 | — | [Hiện có] trạng thái/ghi nhận; [Cần bổ sung P0/P1] audit (`unlockPeriod` hiện **không ghi audit/outbox** — `ReversalService.java:171-210`); [Cần bổ sung P1] notification | Toast thành công; thông báo cho V2 "kỳ đã mở, lý do"; không tự động mở lại
| 5 | V2/V4 | Sau khi mở, V4 ghi sổ chứng từ `posting_at <= closed_until`; hệ thống kiểm tra kỳ (`unlockedAt is null and closedUntil >= postingAt`) | posting_at | [Hiện có] `InventoryPostingService.java:342` | `ERR_PERIOD_CLOSED` khi kỳ còn khóa |

- **Hậu điều kiện:** kỳ `UNLOCKED` có lý do + approver; SoD được thực thi; audit (sau bổ sung) ghi nhận.
- **Bàn giao & BR:** V2 xác nhận đã mở; V4 ghi sổ; `BR-R4-V1-03, 06, 07`.
- **Ngoại lệ:** chọn trùng maker/actor → 403 `SOD_VIOLATION`; thiếu lý do/checker; kỳ trùng tháng (`INV_PERIOD_OVERLAP` khi tạo kỳ); không có user đủ điều kiện (Q-R4-V1-01); kỳ tháng cũ đã UNLOCKED — không mở lại lần 2 (UI cần disable kèm tooltip).

#### FL-R4-V1-07 — Giám sát thay đổi cấu hình, phân quyền & truy vết audit (P0 nền, P1 đầy đủ)

- **Mục tiêu:** từ landing hoặc màn liên quan, V1 trả lời được "ai đã đổi cái gì, khi nào, từ giá trị nào sang giá trị nào".
- **Kích hoạt:** rà soát tuần/tháng; điều tra sự cố (lệch tồn, đổi quyền, mở khóa kỳ, tắt module).
- **Tiền điều kiện:** `inventory:audit:read`; biết phạm vi entity cần xem.
- **Nền:** [Hiện có một phần] audit drawer 3 tab trên màn inventory, API `/audit`, `/audit/{entityType}/{entityId}`; dữ liệu thực chỉ có một số sự kiện (F-04); [Cần bổ sung P0/P1] màn/lối vào audit cho V1, lọc theo thời gian/actor, bổ sung writer cho config/period/voucher/stocktake (GAP-R4-15).

| # | Tác nhân | Hành động / UI mong đợi | Dữ liệu vào | Phản hồi / trạng thái | Thông báo / lỗi |
| :-- | :--- | :--- | :--- | :--- | :--- |
| 1 | V1 | Từ landing "Thay đổi cấu hình gần đây" hoặc drawer audit của màn liên quan mở audit (`?drawer=audit`, `auditTab` = `approval`/`diff`/`lineage`) | entityType/entityId, tab | `GET /audit` hoặc `/audit/{entityType}/{entityId}`; trả danh sách phân trang | 403; 400 nếu `entity_id` không phải UUID; empty state |
| 2 | V1 | Xem timeline: actor (tên/mã, không UUID), thời gian `dd/MM/yyyy HH:mm` (không ISO), hành động đã dịch, trước→sau, lý do, tham chiếu lineage | q/filter/sort/page URL | [Hiện có] `AuditLogDto`, drawer 3 tab; [Cần bổ sung P0/P1] lọc actor/thời gian, hiển thị tên actor khi có nguồn | i18n error; không raw key |
| 3 | Hệ thống | Ghi đầy đủ audit cho: cấu hình policy, khóa/mở kỳ, đảo phiếu, nhận/QC, kiểm kê, phân quyền, bật/tắt module | actor, action, before/after | [Hiện có] warehouse update/status, SKU update/status, lot QC, reservation release (`MasterDataService.java:165,184,376,395,453`; `InventoryPostingService.java:285`); [Cần bổ sung P0/P1] các writer còn thiếu (GAP-R4-15) | Nếu audit thiếu → UI không được bịa; hiển thị "chưa có bản ghi" + ghi chú |
| 4 | V1 | Đối chiếu: xem module/role audit (Core) nếu có nguồn; hiện platform audit `/api/v1/platform/audit-logs` thuộc platform, không tenant UI | bộ lọc | [Cần bổ sung P1/Q-R4-V1-05] API/UI audit tenant hoặc chấp nhận giới hạn | Ghi rõ giới hạn trong guide/TR |

- **Hậu điều kiện:** có bằng chứng truy vết cho điều tra; khoảng trống audit được tài liệu hoá đến khi bổ sung.
- **Bàn giao & BR:** V1 cung cấp biên bản cho V3/V2/kiểm toán; `BR-R4-V1-06, 10`.
- **Ngoại lệ:** dữ liệu audit cũ/rỗng; actor không resolve được tên (hiện có thể null); tab `lineage` không có dòng (reservation release — ADR-S13-004); pagination phải đúng `total_items`.

#### FL-R4-V1-08 — Sao lưu, khôi phục & kiểm tra sức khỏe SME (P1 — quy trình vận hành, không phải UI nghiệp vụ)

- **Mục tiêu:** bảo đảm dữ liệu tenant (gồm dữ liệu inventory) sao lưu được, khôi phục được và hệ thống khỏe trước/sau thao tác, có kiểm chứng.
- **Kích hoạt:** định kỳ hằng ngày; trước nâng cấp/migration; sự cố hỏng dữ liệu; diễn tập restore.
- **Tiền điều kiện:** quyền vận hành máy/script (không phải permission app); đĩa lưu ngoài; cửa sổ bảo trì nếu restore live; thông báo V2/V3/V4 dừng ghi.
- **Nền:** [Hiện có] `npm run sme:backup`, `sme:restore -- <dump> --yes`, `sme:doctor`, `sme:migrate-legacy`; [Cần bổ sung/ghi nhận] policy config ở Redis **không có trong dump**; không có UI backup.

| # | Tác nhân | Hành động / UI mong đợi | Dữ liệu vào | Phản hồi / trạng thái | Thông báo / lỗi |
| :-- | :--- | :--- | :--- | :--- | :--- |
| 1 | V1/Ops | Chạy `npm run sme:doctor` trước thao tác; đọc kết quả PASS/FAIL từng check | — | Script trả trạng thái container/health/DB/Redis, không in secret/PII | FAIL → dừng, xử lý theo runbook |
| 2 | V1/Ops | Chạy `npm run sme:backup`; kiểm file `.dump` + `.sha256`; xác nhận archive verify bằng `pg_restore --list` | out-dir | `backups/openerp-<timestamp>.dump` + checksum; log `backup: OK` | Lỗi dump/verify → không tiếp tục; lưu ngoài máy |
| 3 | V1 | Ghi nhận policy inventory hiện tại (các trường ở FL-04) trước backup vì Redis không nằm trong archive; [Đề xuất] bổ sung backup/chuyển policy vào DB (Q-R4-V1-02) | policy values | Tài liệu/ghi chú vận hành | Cảnh báo rủi ro mất policy khi restore |
| 4 | V1/Ops | Khôi phục vào DB sạch/đích: `npm run sme:restore -- backups/<file>.dump --yes`; chạy lại `sme:doctor`; sau restore nhập lại policy nếu thiếu; đăng nhập kiểm tra tenant/user/role/module/dữ liệu | dump file | Restore thành công; health 200; verify tenant/role/module/policy; RLS test | Chặn nếu đích không rỗng (trừ `--force`); lỗi giữa chừng → làm theo runbook |
| 5 | V1 | Thông báo V2/V3/V4 thời điểm khôi phục và mốc dữ liệu; ghi biên bản sự cố | — | [Cần bổ sung P2] thông báo trong app | Không thông báo tự động hiện có |

- **Hậu điều kiện:** dữ liệu khôi phục đúng; policy nhất quán; hệ thống `sme:doctor` PASS; biên bản lưu.
- **Bàn giao & BR:** V2/V3/V4 tiếp tục làm việc theo mốc dữ liệu; `BR-R4-V1-11, 06`.
- **Ngoại lệ:** restore live cần downtime; policy mất/khác trước; archive hỏng/thiếu checksum; không được dùng restore để xoá dữ liệu tenant khác; migration legacy cần dry-run + backup (runbook).

#### FL-R4-V1-09 — (Ngoại lệ) Xử lý sự cố phân quyền & ủy quyền tạm thời (P1)

- **Mục tiêu:** khôi phục công việc nhanh khi user bị 403/khóa tài khoản hoặc cần người thay ca, có kiểm soát và thu hồi.
- **Kích hoạt:** user báo lỗi 403/không đăng nhập; nhân sự phụ trách vắng đột xuất; sau đổi vai/module.
- **Tiền điều kiện:** V1 có `core:role:manage`/`core:module:manage`; biết vai trò cần thay; không vi phạm SoD cốt lõi.
- **Nền:** [Hiện có] tra user/role, gán/gỡ role, bật module, kiểm tra permission; [Cần bổ sung P1/P2] ủy quyền có thời hạn, nhắc gỡ, audit hiển thị.

| # | Tác nhân | Hành động / UI mong đợi | Dữ liệu vào | Phản hồi / trạng thái | Thông báo / lỗi |
| :-- | :--- | :--- | :--- | :--- | :--- |
| 1 | V1 | Tiếp nhận lỗi (user, màn, thao tác, thời điểm, mã lỗi nếu có); tra role/permission user và trạng thái module | user id, thời điểm | `GET /iam/users/{id}/roles`; `GET /tenant/modules` | Nếu không tái hiện → ghi log |
| 2 | V1 | Phân loại: (a) thiếu permission → gán role đúng phạm vi; (b) module INACTIVE → bật sau kiểm tra dependency; (c) sai phạm vi chi nhánh/kho → điều chỉnh data scope (Core); (d) SoD chủ ý → giải thích, **không** bypass | role/module/scope | Hành động tương ứng ở FL-01/02 | 403 nếu V1 thiếu quyền; dependency/version conflict |
| 3 | V1 | Ủy quyền tạm: gán role cho người thay thế (tối thiểu quyền cần); ghi chú lý do + thời hạn gỡ dự kiến + người nhận | userId, roleId, ghi chú | [Hiện có] gán role; [Cần bổ sung P2] hết hạn tự động/thông báo gỡ | Không có expiry tự động → phải nhắc thủ công (Q-R4-V1-03) |
| 4 | V1 | Sau xử lý: kiểm chứng 200/403 đúng; gỡ quyền tạm khi hết ca; ghi audit/biên bản; thông báo V2/V3 | — | Kết quả + audit (nếu có nguồn) | [Cần bổ sung P1] audit hiển thị cho V1 |
| 5 | V1 | Rà soát cuối tuần: tìm ủy quyền còn sót, user không role, role không user | — | [Cần bổ sung P1] checklist/landing | Cảnh báo tồn đọng |

- **Hậu điều kiện:** user làm việc trở lại đúng quyền; quyền tạm được gỡ; có biên bản.
- **Bàn giao & BR:** V2/V3/V4 xác nhận; `BR-R4-V1-02, 03, 06`.
- **Ngoại lệ:** cấp quá quyền do gộp role; quên gỡ; dùng tài khoản chung; yêu cầu bỏ SoD (từ chối hoặc chuyển cấp có thẩm quyền — Q-R4-01/Q-R4-03).

#### FL-R4-V1-10 — (Ngoại lệ) Đối soát sau khôi phục hoặc tắt–bật lại module (P1)

- **Mục tiêu:** bảo đảm sau restore/bật lại module, chính sách, quyền và dữ liệu kho nhất quán, không có "trạng thái ma".
- **Kích hoạt:** sau FL-08 restore; sau khi bật lại module đã tắt lâu; phát hiện policy khác trước.
- **Tiền điều kiện:** có bản ghi policy/quyền trước sự cố (theo FL-08 bước 3); quyền xem config/audit; `sme:doctor` PASS.
- **Nền:** [Hiện có] đọc config, module, role, kỳ, tồn; [Cần bổ sung P1] bảng đối chiếu/ghi chú; [Cần bổ sung P2] snapshot policy.

| # | Tác nhân | Hành động / UI mong đợi | Dữ liệu vào | Phản hồi / trạng thái | Thông báo / lỗi |
| :-- | :--- | :--- | :--- | :--- | :--- |
| 1 | V1 | Kiểm tra module `inventory` ACTIVE; manifest hiển thị đủ màn theo quyền; `sme:doctor` PASS | — | `GET /tenant/modules`; UI menu | INACTIVE → bật theo FL-01 |
| 2 | V1 | Đối chiếu chính sách (FL-04) với giá trị ghi nhận trước restore; nhập lại nếu Redis trống/khác | policy kỳ vọng | `GET/PUT /config` | Lệch → sửa và ghi biên bản; nếu không chắc → hỏi V2/Chủ dự án |
| 3 | V1 | Đối chiếu user–role quan trọng (maker/checker), kỳ khóa hiện hành, tồn 5 chỉ số mẫu so với mốc trước sự cố | — | `/iam/users/{id}/roles`, `/period-locks`, `/stock-balances` | Phát hiện lệch → mở điều tra qua FL-07 |
| 4 | V1 | Thông báo V2/V3/V4 kết quả đối soát, mốc dữ liệu, các điểm cần theo dõi; lưu biên bản | — | [Cần bổ sung P2] thông báo trong app | Không tự ý sửa dữ liệu kho để "cho khớp" — dùng nghiệp vụ điều chỉnh có duyệt |

- **Hậu điều kiện:** trạng thái hệ thống–chính sách–quyền nhất quán; có biên bản; V2–V4 biết mốc dữ liệu.
- **Bàn giao & BR:** V2/V3/V4 tiếp tục; nếu thiếu chứng từ → V1 không tự ghi sổ; `BR-R4-V1-06, 11, 12`.
- **Ngoại lệ:** policy không thể phục hồi đúng; kỳ bị mở sau restore; role checker thiếu; phải chuyển cấp xử lý.

### 5.3. Tổng hợp ưu tiên luồng V1

| Luồng | Ưu tiên | P0 khả thi trong Rework 4? | Phụ thuộc chính |
| :--- | :--- | :--- | :--- |
| FL-R4-V1-01 Module setup | P0 | Có (Core đã có; cần landing/checklist) | Core module admin; `TASK-666` môi trường |
| FL-R4-V1-02 Role/permission | P0 | Có (Core UI/API đã có; cần UI gating inventory) | IAM; `Q-R4-01` |
| FL-R4-V1-03 Thu hồi/chuyển giao | P0 | Có (thao tác role); P1 cho checklist/cảnh báo | IAM; khóa user tenant |
| FL-R4-V1-04 Chính sách kho | P0 có điều kiện | Cần màn config + audit delta | `config:manage`; Redis/audit |
| FL-R4-V1-05 Danh mục dùng chung | P1 | Không (Blocked contract) | `TASK-683`; `catalog` |
| FL-R4-V1-06 Khóa/mở kỳ SoD | P0 nền | Có (nền hiện có); picker/audit P1 | `TASK-675/685`; `AC-33` |
| FL-R4-V1-07 Audit/truy vết | P0 nền | Có (drawer hiện có); đầy đủ P1 | Audit writers; audit tenant |
| FL-R4-V1-08 Backup/restore/doctor | P1 | N/A UI; quy trình hiện có | Policy Redis backup gap |
| FL-R4-V1-09 Sự cố quyền/ủy quyền | P1 | Một phần (thao tác role/module) | Expiry/audit P2 |
| FL-R4-V1-10 Đối soát sau restore/bật lại | P1 | Một phần | Policy backup gap |

---

## 6. Trạng thái & chuyển trạng thái liên quan V1

> Cột "Ai được làm" theo quyền backend đã đọc; V1 chỉ làm khi được cấp permission tương ứng và qua SoD. Trạng thái ở đây là của các đối tượng V1 giám sát/chạm tới, **không** đổi enum hiện hành.

| Đối tượng | Trạng thái | Hành động / chuyển | Ai được làm | UI cần hiển thị / thông báo |
| :--- | :--- | :--- | :--- | :--- |
| `tenant_modules` (module `inventory`) | `INACTIVE` ↔ `ACTIVE` | Bật (cần dependency ACTIVE) / Tắt (chặn nếu dependent ACTIVE); kiểm `expected_version`; audit; không xoá dữ liệu | `core:module:manage` (V1) | Badge trạng thái, tooltip lý do chặn, drawer xác nhận tác động, lỗi 409 i18n; menu/manifest ẩn/hiện |
| Vai trò & gán user (IAM) | Role có permission ↔ thay đổi; user có ↔ không có role | Tạo/sửa role, gán/gỡ permission, gán/gỡ user; có hiệu lực ở phiên kế tiếp | `core:role:manage` (V1) | Ma trận permission nhóm `inventory:*`; hiển thị user/role dạng tên; cảnh báo role rỗng; 403 backend |
| Chính sách kho (config tenant) | Giá trị hiện hành (không có enum trạng thái) | Ghi đè từng phần qua PUT; costing method bất biến qua API (SoD) | `inventory:config:manage` (V1, V2 nếu giao) | Hiển thị nguồn/giá trị, tooltip tác động, lưu read-only costing; toast thành công/lỗi; audit (sau bổ sung) |
| Kỳ khoá (`period_locks`) | `ACTIVE` (chưa mở) → `UNLOCKED` (đã mở) | Tạo kỳ (close); mở khóa có lý do + checker khác maker/actor; trùng tháng bị chặn | Tạo kỳ: `period:manage` (V2); mở: `period:manage` + SoD (V1/V3 checker) | Badge `ACTIVE`/`UNLOCKED`; hiển thị `closed_until`, maker, người mở + lý do; nút mở khóa ẩn/disable khi đã UNLOCKED hoặc trùng actor; lỗi SoD i18n |
| Chứng từ kho (`InventoryVoucher`) | `DRAFT` → `PENDING_APPROVAL` → `REJECTED`/`READY_TO_RECEIVE`/`IN_QC`/`RECEIVING`/`PARTIAL_POSTED`/`READY_TO_DISPATCH`/`IN_TRANSIT`/`RECEIVED_WITH_DISCREPANCY` → `POSTED` → `REVERSED`/`CANCELLED` | V1 **không** chuyển trạng thái mặc định; chỉ giám sát, cung cấp audit; đảo phiếu do `voucher:approve` | V4 tạo/nhận/pick/post; V3 duyệt/đảo/xử lý lệch; V1 đọc | Danh sách + badge đã dịch; audit/timeline; không cho sửa/xoá chứng từ `POSTED` (bất biến) |
| Phiên kiểm kê (`StocktakeSession`) | `DRAFT` → `COUNTING` → `REVIEWING` → `PENDING_APPROVAL` → `POSTED`/`RECONCILED` (hoặc `CANCELLED`) | V1 giám sát/kiểm quyền duyệt; tạo/đếm/review do V4; approve do V3 + SoD | `stocktake:manage` (V4/V3), `voucher:approve` (V3) | Badge, blind notice; V1 xem chênh lệch sau duyệt (khi có view); không lộ `system_qty` trong chế độ mù |
| Giữ hàng (`StockReservation`) | `ACTIVE`/`PARTIAL` → `RELEASED`/`EXPIRED`/`CONSUMED` | V1 không thao tác mặc định; giám sát nếu được cấp quyền (hiện list cũng cần `reservation:manage`) | V4/V3 (F-02) | Không có màn hiện tại; nếu bổ sung: trạng thái, thời hạn, lý do |

---

## 7. KPI, cảnh báo & chỉ số V1 cần theo dõi

> Chỉ nêu chỉ số **suy ra được từ dữ liệu thật hiện có** hoặc ghi rõ [Cần bổ sung] khi nguồn chưa có; **không** đặt số liệu mục tiêu giả định khi chưa có baseline đo.

| Chỉ số / cảnh báo | Cách tính / nguồn thật | Hiện trạng | Ưu tiên |
| :--- | :--- | :--- | :--- |
| Tỷ lệ hoàn tất checklist thiết lập | Số mục đạt / tổng mục (a)–(f) ở §3.3; suy ra từ module, role, user, policy, kho/SKU, kỳ | Chưa có UI tổng hợp; API thành phần có | P0 (hiển thị), P1 (đầy đủ mục) |
| Module inventory ACTIVE/INACTIVE | `GET /api/v1/tenant/modules` | Có API, chưa có landing | P0 |
| Số user chưa gán role / role không có user | `GET /iam/users` (pageThrough) + `/iam/roles` + `/iam/roles/{id}/permissions` | Có API; cần tính client-side; chưa có cảnh báo | P1 |
| Số role có permission inventory & phân bổ theo vai | Đếm permission `inventory:*` trong role | Có API | P1 |
| Số lần/trường hợp 403 do thiếu quyền hoặc `SOD_VIOLATION` | Hiện chỉ trả về client; **không** thấy lưu trong `inventory_audit_logs` (F-04) | Không có nguồn lưu | P1 (cần log/audit) |
| Thay đổi cấu hình gần đây (ai, khi nào) | Audit inventory (thiếu writer config/period) + Core audit (tenant chưa có UI) | Thiếu nguồn — F-04 | P0 tối thiểu nguồn có thật; P1 đầy đủ |
| Kỳ khóa hiện hành / kỳ chờ mở khóa | `/period-locks` (status `ACTIVE`/`UNLOCKED`, `closed_until`, `closed_by`) | Có API + màn; thiếu maker UI | P0 (hiển thị) |
| Tác vụ chờ V1: yêu cầu mở khóa kỳ, yêu cầu quyền, role rỗng | Suy ra từ period/iam; chưa có bảng yêu cầu | Không có nguồn "yêu cầu" riêng | P1 (inbox tối thiểu) |
| Tuổi backup gần nhất / `sme:doctor` PASS | Log script/`backups/` trên máy vận hành; **không** có API app | Không có nguồn trong app | P1 ngoài UI (runbook), P2 nếu muốn hiển thị |
| Cảnh báo tồn thấp/cận hạn/treo chuyển | Outbox `inventory.low_stock`, `lot_near_expiry`, `transit_stale` (`RAW-S13-002` §2.3); ngưỡng từ policy `near_expiry_days`/`stale_transit_days` | Chưa có UI cảnh báo (`AC-16` Not Run/Backlog); lọc `near_expiry` báo cáo còn 7 ngày cố định | Thuộc V2/V3/V4 vận hành; V1 chỉ cấu hình ngưỡng (FL-04) |

**Nguyên tắc ưu tiên hiển thị cho V1 [Đề xuất]:** (1) lỗi chặn vận hành (module tắt, dependency, thiếu quyền diện rộng); (2) việc chờ V1 (mở khóa kỳ, ủy quyền sắp hết); (3) thiết lập chưa xong (checklist); (4) thay đổi cấu hình/quyền gần đây; (5) chỉ số tham khảo. Không đổ toàn bộ cảnh báo tồn kho vận hành lên V1; chỉ cảnh báo khi liên quan chính sách/quyền/module.

---

## 8. Desktop & Mobile — yêu cầu hành vi

### 8.1. Hành vi theo luồng

| Luồng | Desktop `1440×1000` (≥1280px) | Mobile `390×844` (emulation / thiết bị) |
| :--- | :--- | :--- |
| FL-01 Module | `/settings/modules` Core: bảng sticky, lọc/sort/cột, drawer bật/tắt route-driven; xác nhận tác động trước khi đổi; refresh manifest ngay | Bảng rút gọn cột ưu tiên + drawer; nút ≥40px; không tràn ngang; trạng thái module thấy trong 1 màn |
| FL-02 Role/permission | `/settings/roles`: ma trận permission cuộn trong vùng nội dung, sticky header; ô chọn đủ lớn; tìm user không nhập UUID; lưu có phản hồi rõ | Xem/tìm role–user; chỉnh permission nhóm `inventory:*` dạng danh sách toggle ≥40px; cảnh báo nếu thao tác phức tạp nên làm trên Desktop (không chặn) |
| FL-03 Thu hồi | Gỡ role có xác nhận, hiển thị role còn lại; cảnh báo role cuối cùng; liên kết kiểm chứng | Gỡ role nhanh có xác nhận; hiển thị tên role thay mã; an toàn chạm |
| FL-04 Chính sách kho | Màn mới: form 1 cột/2 cột; toggle, ô ngày, tooltip; nút Lưu sticky trong footer drawer/trang; chặn đổi costing bằng read-only + giải thích; lỗi theo trường | Một cột; control ≥40px; lưu ở cuối vùng cuộn cố định, không bị safe-area che; không ô text UUID |
| FL-05 Danh mục | Bảng danh mục + drawer tạo/sửa; picker UoM/nhóm/lý do; thông báo khi catalog chưa sẵn sàng | Danh sách rút gọn + drawer toàn màn; nút ≥40px; thông báo thay thế khi unavailable |
| FL-06 Kỳ/SoD | Drawer kỳ hiển thị maker, lý do, người mở; user-picker autocomplete loại trừ maker/actor; xác nhận bước 2; lỗi SoD thành tin nhắn rõ | Drawer toàn màn; picker ≥40px; xác nhận có tóm tắt ngắn; nút an toàn; không đè safe-area/footer |
| FL-07 Audit | Drawer/màn audit timeline: lọc thời gian/actor/entity; bảng sticky; phân trang đúng; `#id` ổn định; không UUID/ISO thô | Danh sách thẻ/timeline dọc thay bảng rộng; vẫn lọc cơ bản; chạm mở chi tiết; đọc được không cần zoom |
| FL-08 Backup/restore | Ngoài UI (terminal/runbook): bảng lệnh, kết quả PASS/FAIL, checksum; không hiển thị secret | Không áp dụng (N/A — ghi rõ lý do) |
| FL-09 Sự cố/ủy quyền | Tra cứu user/role/module, gán/gỡ nhanh, ghi chú ủy quyền; cảnh báo tồn đọng | Gán/gỡ role khẩn cấp ≥40px, xác nhận 2 bước; không hiện UUID |
| FL-10 Đối soát | Trang/checklist đối chiếu policy–module–role–kỳ; trạng thái từng mục; in/lưu biên bản (nếu có) | Xem checklist dạng thẻ; chạm mở từng mục; không thao tác sửa dữ liệu kho |

### 8.2. Quy tắc chung bắt buộc (Desktop + Mobile)

- **Form & validation:** label qua i18n; lỗi hiển thị cạnh trường (từ `errors[].field/code`), tóm tắt đầu form khi nhiều lỗi; nút lưu disable khi đang gửi + loading; chống double-submit; với thao tác nguy hiểm (bật/tắt module, mở khóa kỳ, gỡ role cuối, đổi policy) có bước xác nhận dạng drawer/step inline — **không dùng Modal** (`ui_ux_standards.md` Mục 3).
- **Feedback:** đủ 4 trạng thái `loading` (skeleton/spinner có nhãn), `empty` (giải thích + hành động tiếp theo), `error` (message i18n + retry), `success` (toast góc trên phải hoặc inline trong drawer; tự ẩn; không đè footer/phân trang; `drawer-footer` không mang `bg-surface`/`border-t` — AC-27/30). Không hiển thị mã lỗi thô/UUID/ISO.
- **Tìm kiếm / lọc / sắp xếp / cột / bảng:** mọi màn dữ liệu dùng bảng shared sticky (header/footer cố định, chỉ vùng nội dung cuộn), lọc/sort/phân trang/ẩn-hiện-đổi thứ tự cột đồng bộ URL (`ui_ux_standards.md` Mục 7); context menu chuột phải + fallback 3 chấm mobile ≥40px; **chưa** có quét mã trong phạm vi V1 (V1 không quét tại kệ; nếu có ô tìm nhanh SKU/kho dùng picker/autocomplete, không bắt gõ UUID).
- **Drawer & route-driven state:** bật/tắt module, role assign, policy, audit, period detail, xác nhận đều là route/drawer (`?drawer=...`, `?id=...`, `?tab=...`, `?step=...`); F5/Back/Forward khôi phục đúng (`BUG-688` đang mở — cần kiểm lại); không giữ state thuần `signal()`; không modal.
- **i18n & Zero-Emoji:** 100% nhãn/tooltip/placeholder/`aria-label`/trạng thái/title key qua `TranslatePipe`/`TranslateDirective` từ `vi.json`/`en.json` (hiện parity 358/358 key web + 358/358 backend resource — đếm thực tế); key mới thêm đồng bộ **4 file** (web vi/en + backend resource vi/en), giữ parity; **0 emoji Unicode**, icon là SVG/icon component; 0 raw key.
- **Stable ID:** mọi màn/phần tử tương tác/dữ liệu có `id` ổn định ASCII `kebab-case` theo `<module>-<screen>-<element>[-<key>]` (`ui_ux_standards.md` Mục 8); màn Core giữ ID Core (`module-admin-*`, `platform-modules-*`); màn inventory hiện hành giữ ID canonical đã chốt (không đổi selector cũ — AC-24..33). Với màn mới của V1, **đề xuất** tiền tố `inventory-policy-<element>` (chính sách kho), `inventory-admin-<element>` (landing/checklist/audit nếu thuộc inventory); ID cụ thể do `DES-UI-S13-002` chốt — tài liệu này chỉ nêu yêu cầu.
- **Accessibility:** điều hướng bàn phím (Tab/Shift+Tab/Enter/Esc/Arrow trong picker/context menu), focus ring rõ, `aria-label` đã dịch cho nút icon-only, `role="alert"`/`role="status"` cho thông báo, liên kết `label for`, không chỉ dựa vào màu để phân biệt trạng thái, tương phản đạt, touch target plugin-owned ≥40px (mobile), safe-area cho drawer/footer/toast, `overflow = 0` (không cuộn ngang toàn trang).
- **Kiểm chứng Dual-Mode:** Desktop `1440×1000` + Mobile `390×844`, 0 `console.error`, 0 emoji/raw key, 0 `.spec.ts`, backend test PostgreSQL/Redis thật (không H2/mock), ảnh luồng end-to-end nhúng trong **một** `TR-S13-001` canonical bản mới (khi QA chạy `TASK-770`); V1 ghi rõ phần nào thuộc Core/shared (C1, `BUG-377`, `TASK-686/687`) là dependency ngoài write scope plugin.

---

## 9. Điểm đau UX/UI hiện tại & yêu cầu cải thiện cụ thể

> Cột "Nơi sửa" xác định phạm vi: **Inventory** = trong module/chủ đề Rework 4 (nếu scope được chốt); **Core/shared** = dependency ngoài write scope plugin, chỉ kiến nghị cho PM/Core owner; **Architect** = cần quyết định/thiết kế delta trước code. Mọi dòng dựa trên code/tài liệu đã đọc; mức ưu tiên là đề xuất BA.

| # | Hiện tại (dẫn chứng đã đọc) | Mong muốn (yêu cầu, không phải HTML) | Nơi sửa | Ưu tiên |
| :-- | :--- | :--- | :--- | :--- |
| P-01 | Không có landing/checklist cho V1; shell inventory mặc định `DEFAULT_ROUTE='/stock'` (`inventory-plugin-shell.component.ts:14`); không có dashboard/inbox (GAP-R4-17) | Landing V1: sức khỏe module, tổng quan role/user, checklist thiết lập, thay đổi gần đây; dữ liệu thật, empty state trung thực; ẩn/disable theo quyền | Inventory (màn mới) + đọc API Core/IAM | P0/P1 |
| P-02 | Backend có `GET/PUT /api/v1/inventory/config` nhưng **không có màn** trong 10 screen configs (`inventory-screen-configs.ts:126-397`); policy nằm ở Redis (`ReportService.java:532-540`), không audit, không trong `sme:backup`; `GET /config` cần `config:manage` (`InventoryGovernanceResource.java:110`) | Màn Chính sách kho: đọc/ghi policy default tenant, tooltip giải thích, validate theo trường, costing read-only + lý do SoD, audit thay đổi + link từ landing; ghi rõ policy kho override và ngưỡng cảnh báo | Inventory + Architect (audit/persist); backend đã có PUT | P0 |
| P-03 | Audit inventory chỉ ghi một số sự kiện (warehouse update/status, SKU update/status, lot QC, reservation release — `MasterDataService.java:165,184,376,395,453`; `InventoryPostingService.java:285`); thiếu writer cho đăng/đảo phiếu, kiểm kê, khóa/mở kỳ, config (`ReportService.java:520-541`); TR-S13-001 §8 ghi nhận | Mọi thay đổi cấu hình/phân quyền/module/kỳ/chứng từ có cách trả lời "ai–khi nào–trước/sau"; không bịa; nếu chưa bổ sung kịp thì UI nêu rõ giới hạn | Inventory backend + Core audit | P0 (config/period) / P1 đầy đủ |
| P-04 | Mở khóa kỳ: nhập tay UUID `checker_user_id` + lý do tự do (`inventory-list-screen.component.html:682-697`); drawer không hiển thị maker `closed_by` dù DTO có (`inventory-list-screen.component.html:653-679`; `InventoryResponseDtos.java:261-270`); không có xác nhận bước 2 | User-picker lọc người đủ quyền, loại trừ maker/actor; hiển thị maker/mã người mở; lý do có gợi ý + "Khác"; xác nhận thao tác nguy hiểm dạng bước/drawer; lỗi SoD dễ hiểu; audit | Inventory; phụ thuộc IAM user-directory (`TASK-685`, `AC-33`) | P0 (hiển thị maker + xác nhận) / P1 (picker) |
| P-05 | Bộ lọc còn ô text: `warehouse_id` ở 5 màn (`inventory-screen-configs.ts:193,229,306,333,371`), `sku_id` thẻ kho (`:332`), `from`/`to` text (`:330-331,369-370`) | Picker kho/SKU plugin-owned (tenant-scoped, `pageThrough`, không REST chéo) thay text; date input cho khoảng ngày; nhãn `mã - tên` thay nhập UUID; giữ ID filter canonical cũ | Inventory (`TASK-675`, `AC-33`) | P0/P1 |
| P-06 | UI chỉ gate chủ yếu bằng `canManage`/`voucher:manage` cho nhiều nút (`inventory-list-screen.component.ts:236,274-279`); V1 mở màn thấy nút create/ghi sổ dù không có quyền nghiệp vụ; `inventory:stock:write` khai báo nhưng backend không chặn (F-01) | Gate theo từng permission (`warehouse:manage`, `sku:manage`, `config:manage`, `period:manage`, `audit:read`, `cost:view`...); nút thiếu quyền ẩn hoặc disable kèm tooltip `COMMON_PERMISSION_REQUIRED` đã dịch; backend vẫn là chốt cuối; rà soát lại `stock:write` | Inventory (+ Architect xác nhận permission); 16 mã hiện có | P0 |
| P-07 | Lỗi API chỉ map `err.code` → toast (`inventory-list-screen.component.ts:1131-1138`), bỏ qua `errors[]`; lỗi validation không gắn trường; thông báo lỗi đôi khi là mã code nếu thiếu key | Hiển thị lỗi theo trường từ `errors[].field/code`, tóm tắt đầu form khi nhiều lỗi; message i18n đầy đủ vi/en; giữ `admin`/`policy` form thân thiện; 0 raw code/raw key | Inventory (UI/form) | P0 |
| P-08 | Thao tác nguy hiểm gọi thẳng API không có xác nhận: mở khóa (`inventory-list-screen.component.ts:960-976`), post xuất (`:1029-1038`), approve kiểm kê (`:1097-1104`), đảo phiếu không có UI | Bước xác nhận inline/drawer tóm tắt đối tượng–hành động–hậu quả; yêu cầu lý do khi cần; disable khi đang gửi; chống double-submit; phản hồi thành công/lỗi rõ | Inventory UI | P0 |
| P-09 | Audit drawer có 3 tab (`approval`/`diff`/`lineage`) nhưng chỉ mở theo ngữ cảnh màn/entity (`inventory-list-screen.component.ts:171,283-292`); không có màn audit cho V1, không lọc actor/thời gian; `audit` config `auditEntityType` của stock/report không có | Lối vào audit cho V1 từ landing + màn; lọc entity/thời gian/actor; phân trang đúng `total_items`; timeline không UUID/ISO; empty state giải thích; nếu phần tenant-wide audit thuộc Core → tách đề xuất, không nhét vào Core | Inventory (một phần) + Core (audit tenant) | P0 (drawer/lối vào) / P1 (màn + lọc) |
| P-10 | Core settings gộp module theo `module_key`; `children` chưa được manifest DTO forward (`settings-layout.component.ts:50-51,140-175`); 10 màn con khai báo ở `ModuleRegistry.java:334-378`/`plugin.json:137-148` nhưng người dùng chỉ thấy 1 link module (GAP-R4-14; `TASK-686/687/672/673` mở/blocked) | Core settings hiện submenu "Quản lý kho" 10 màn con, route `/settings/apps/inventory/<screen>`, ID `inventory-menu-*`, F5/Back giữ màn; giữ tab strip plugin làm điều hướng nội bộ (tradeoff 2 cấp đã chốt AC-31) | **Core/shared** (kiến nghị PM, ngoài write scope) | P0 dependency |
| P-11 | Không có màn người dùng/audit/module-log cho tenant trong menu Core (`settings-layout.component.ts:102-125`): chỉ Roles, Sample Records, System, Modules; audit platform `/api/v1/platform/audit-logs` thuộc platform; khóa user tenant chưa kiểm chứng UI | V1 không tự xây màn user/audit Core; đề xuất PM/Core bổ sung tenant audit/user admin (hoặc chấp nhận quy trình hiện có + guide); inventory chỉ cung cấp audit của module | **Core/Platform** (đề xuất) | P1/P2 |
| P-12 | Nợ legacy trong UI: key `PLUGIN_INVENTORY_TITLE`/`PLUGIN_*` trong shell/config (`inventory-plugin-shell.component.ts:67`; `settings-layout`/i18n), `inventory-plugin-shell` tên file, `plugin-manifest` trả regex `^tenant_..._inventory$` (`ReportService.java:543-545`); form tạo kho hardcode `bin_mode: 'SIMPLE'` (`inventory-list-screen.component.ts:913-923`), SKU sinh UUID client + thiếu trường (`:925-948`) | Giữ parity i18n 358+key mới ở 4 file; không đổi ID/route cũ trừ DES quyết; ghi chú legacy rõ trong tài liệu mới; tách bổ sung trường master data (GAP-R4-08) theo ưu tiên; bỏ sinh UUID client theo `AC-33` | Inventory (+ Architect cho `baseline`) | P1 |
| P-13 | Mobile: V1 dùng màn Core/shared có touch target C1/BUG-377; bảng inventory rộng, cuộn ngang; chưa có Mobile Ionic riêng (`DEV-GUIDE §5` To Do; `Q-R4-09`) | Mobile V1: chỉ việc ngắn (xem module, audit rút gọn, xác nhận mở khóa/ủy quyền) với touch ≥40px, safe-area, không tràn ngang; không ép cấu hình phức tạp lên mobile; giữ dual-mode `390×844`, `overflow=0`, 0 `console.error`; phạm vi Ionic chờ Q-R4-09 | Core/shared (C1) + Inventory (màn mới) | P1 |

> **Không nhận vào scope inventory:** sửa `src/frontend/shared/`, sửa Core settings/module manifest (P-10/P-11), mở Mobile Ionic `inventory-m-*` khi chưa có quyết định `Q-R4-09`, tạo API audit tenant ngoài phạm vi được giao, đổi contract API/DDL khi chưa có `DES` mới.

---

## 10. AC đề xuất, giả định & câu hỏi mở

### 10.1. AC đề xuất (`ACX-V1-xx`) — chưa phải `AC-S13-004-xx`

> Đây là **đề xuất đo được** để `ANL-S13-006` tổng hợp và `CONF-S13-004` chốt (gán `AC-S13-004-xx`). Không tuyên bố Approved/Pass; mọi `Given/When/Then` phải được QA kiểm trong **một** `TR-S13-001` canonical bản mới trên PostgreSQL/Redis thật + Dual-Mode Desktop `1440×1000` / Mobile `390×844` khi được giao `TASK-770`.

| Mã đề xuất | Tiêu chí đo được (Given/When/Then rút gọn) | Luồng | Mode | Ưu tiên |
| :--- | :--- | :--- | :--- | :--- |
| `ACX-V1-01` | **Given** V1 đăng nhập tenant có `inventory` ACTIVE và quyền đọc liên quan, **When** mở landing V1, **Then** thấy tối thiểu: (a) trạng thái module ACTIVE/INACTIVE từ `tenant_modules`; (b) checklist thiết lập suy ra từ dữ liệu thật (module/role inventory/user/policy/kho-SKU/kỳ) với trạng thái đạt/chưa; (c) tổng quan user–role; (d) mục thay đổi gần đây hoặc empty state nêu rõ nguồn chưa có — không bịa số; mọi số khớp API; 0 UUID/ISO/raw key/emoji; `overflow=0`; touch ≥40px; 0 `console.error`. | FL-01, 02, 04, 07 | Desktop + Mobile | P0 |
| `ACX-V1-02` | **Given** tenant có module inventory, **When** V1 (có `core:module:manage`) tắt rồi bật lại qua `/settings/modules` (hoặc UI V1 nếu được giao), **Then** tắt/bật được kiểm dependency + `expected_version` (409 khi conflict); **tắt không xóa dữ liệu** (số dòng/khóa lõi inventory trước–sau bằng nhau); API inventory trả `403 MODULE_DISABLED_FOR_TENANT`; manifest ẩn module; bật lại thấy dữ liệu cũ; thao tác được audit; tenant khác không thấy thay đổi; nút/tooltip đủ i18n; Mobile thao tác được. | FL-01 | Desktop + Mobile | P0 |
| `ACX-V1-03` | **Given** V1 có `core:role:manage`/`core:user:read`, **When** tạo role với tập permission inventory chọn từ 16 mã và gán user, **Then** ma trận hiển thị đúng nhóm `inventory:*`; không wildcard; user nhận đúng quyền (action đủ quyền 200, thiếu quyền 403 `COMMON_PERMISSION_REQUIRED` đã dịch); 0 permission lạ tự thêm; `inventory:stock:write` không được ghi nhận là kiểm soát hiệu lực (F-01); thao tác gán role có kiểm chứng đọc lại; audit ghi nhận (nếu UI audit có) — nếu không có UI audit thì ghi rõ giới hạn, không Pass khống. | FL-02 | Desktop + Mobile | P0 |
| `ACX-V1-04` | **Given** user có role X, **When** V1 gỡ role (và phối hợp khóa/vô hiệu hóa tài khoản nếu nghỉ hẳn), **Then** `GET /iam/users/{id}/roles` không còn role; thao tác ngoài quyền trả 403; người kế nhiệm được gán trước khi gỡ (nếu role cuối) và thao tác được; hành vi phiên cũ ghi rõ (hiệu lực ngay sau refresh/đăng nhập lại; nếu Core chưa thu hồi phiên ngay thì ghi rõ hạn chế); không gây mất người duyệt SoD không có người thay; Desktop + Mobile. | FL-03, 09 | Desktop + Mobile | P0 |
| `ACX-V1-05` | **Given** V1 có `inventory:config:manage`, **When** mở màn Chính sách kho, sửa các trường `allow_negative_default`, `require_qc_default`, `near_expiry_days`, `stale_transit_days` và lưu, **Then** GET/PUT `/api/v1/inventory/config` đúng contract; giá trị hiển thị từ API (không hardcode); validation lỗi chỉ đúng trường bằng i18n; `costing_method` read-only kèm giải thích SoD; reload/F5 giữ đúng; 403 khi thiếu quyền; thay đổi có audit và hiện trong "thay đổi gần đây" (nếu delta P0 được duyệt; nếu chưa, nêu rõ giới hạn); Desktop + Mobile, touch ≥40px, safe-area. | FL-04 | Desktop + Mobile | P0 (có điều kiện) |
| `ACX-V1-06` | **Given** kỳ đã khóa do V2 tạo (`closed_by` = maker) và V1 có `period:manage` làm checker, **When** V1 mở drawer kỳ, thấy maker, nhập lý do, chọn checker hợp lệ (≠ maker, ≠ actor) và xác nhận, **Then** `POST /period-locks/{id}/unlock` trả 200; trạng thái `UNLOCKED`; hiển thị người mở/lý do không UUID; chọn trùng maker/actor → `403 SOD_VIOLATION`; thiếu lý do → lỗi field i18n; kỳ `UNLOCKED` không cho mở lại; lỗi validation hiển thị cạnh trường; Desktop + Mobile (picker ≥40px, drawer toàn màn). | FL-06 | Desktop + Mobile | P0 (nền) / P1 (picker) |
| `ACX-V1-07` | **Given** có bản ghi audit (các sự kiện đã có writer; sau bổ sung gồm policy/period), **When** V1 có `inventory:audit:read` mở audit từ landing/màn, **Then** thấy actor (tên/mã, không UUID), thời gian `dd/MM/yyyy HH:mm` (không ISO), hành động đã dịch, before/after/lý do; lọc/sắp xếp/phân trang URL; `total_items` đúng; empty state trung thực khi thiếu bản ghi; 0 raw key/emoji; F5/Back giữ state; Desktop + Mobile; 403 khi thiếu quyền. | FL-07 | Desktop + Mobile | P0 (nền) / P1 (đầy đủ) |
| `ACX-V1-08` | **Given** `catalog` chưa có contract in-process (`TASK-683` Blocked), **When** V1/V2 quản lý/dùng UoM, nhóm hàng, lý do, **Then** không có REST `/catalog/lookup` hay call-site REST liên module; inventory dùng dữ liệu plugin-owned hiện có hoặc hiển thị `inventory.catalog.unavailable` đã dịch; khi contract có, dữ liệu lấy qua `api/`/outbox in-process, DTO typed; test tenant isolation; không bịa danh mục/code. | FL-05 | Desktop + Mobile | P1 |
| `ACX-V1-09` | **Given** hướng dẫn vận hành SME, **When** chạy `npm run sme:doctor`, `npm run sme:backup`, restore drill vào DB sạch (`sme:restore -- <dump> --yes`), **Then** doctor PASS; archive `.dump` + `.sha256` được verify; restore thành công; kiểm tra sau restore: tenant, user, role, module, kỳ, tồn mẫu; ghi rõ policy trong Redis không nằm trong archive và đã nhập lại/được chuyển DB (Q-R4-V1-02); không in secret/PII; bằng chứng nộp trong TR/runbook (không tuyên bố là UI). | FL-08, 10 | N/A UI (Desktop runbook) | P1 |
| `ACX-V1-10` | **Given** mọi màn/luồng V1 (cũ và mới), **Then** 100% i18n `vi/en` parity (358 + key mới, cả web + backend resource), 0 raw key, 0 emoji Unicode, 0 `.spec.ts`; 0 `console.error`; `overflow=0`; touch plugin-owned ≥40px; safe-area; route/drawer state sống sau F5/Back/Forward; bảng sticky + lọc/sort/ẩn-hiện-đổi thứ tự cột + context menu; nút thiếu quyền ẩn/disable kèm tooltip; không Modal; không sinh UUID client cho identity; ảnh before/after Desktop `1440×1000` + Mobile `390×844` nhúng TR canonical bản mới; backend test PostgreSQL/Redis thật (không H2/mock). | Tất cả | Desktop + Mobile | P0 |

### 10.2. Giả định (`A-R4-V1-xx`) — cục bộ V1, dùng chung `A-R4-01..10` của RAW

| Mã | Giả định | Ảnh hưởng nếu sai |
| :--- | :--- | :--- |
| `A-R4-V1-01` | V1 là quản trị cấp **tenant** (có quyền Core trong tenant), không phải platform superadmin; platform `/platform/**` ngoài phạm vi vai. | Nếu Chủ dự án muốn platform admin làm luôn V1 thì tách rõ quyền/nơi thao tác; không trộn scope. |
| `A-R4-V1-02` | V1 **không** giữ quyền tác nghiệp kho mặc định (tránh SoD); doanh nghiệp nhỏ muốn gộp vai phải quyết riêng. | Ma trận quyền và SoD/AC thay đổi; cần xác nhận `Q-R4-01`/`Q-R4-03`. |
| `A-R4-V1-03` | V1 được phép làm **checker** mở khóa kỳ (độc lập với maker V2) nếu được cấp `period:manage`; hoặc V3 làm checker. | Nếu không, bỏ `period:manage` khỏi bộ V1; luồng FL-06 chuyển sang V3. |
| `A-R4-V1-04` | Cấu hình policy hiện lưu Redis được giữ nguyên trong Rework 4 nếu Architect/Chủ dự án không duyệt delta; tài liệu phải nêu rủi ro backup/audit, không hứa bền vững. | Nếu chuyển DB/audit, cần `DES-DB/API` mới và migration; tăng scope. |
| `A-R4-V1-05` | Mobile V1 chỉ việc ngắn/xem/khẩn; không thay thế Desktop cho cấu hình phức tạp; Mobile Ionic riêng chờ `Q-R4-09`. | Nếu yêu cầu đầy đủ mobile, scope/ước lượng tăng và cần `DES-UI` riêng. |

### 10.3. Câu hỏi mở (`Q-R4-V1-xx`) — cần Chủ dự án/PM xác nhận

Dùng lại các câu hỏi chung từ [RAW-S13-002 §1.4](../01_raw_notes/02_RAW-S13-002_inventory_rework4_requirements_and_gap.md): `Q-R4-01` (4 vai có phải role IAM thật), `Q-R4-02` (V1 làm gì trong module vs Core), `Q-R4-03` (ma trận DOA/SoD V2–V3), `Q-R4-04` (âm tồn), `Q-R4-05` (costing/cost:view), `Q-R4-07` (UoM/catalog), `Q-R4-09` (Mobile Ionic), `Q-R4-10` (landing/inbox), `Q-R4-12` (workflow), `Q-R4-13` (item cũ), `Q-R4-15` (shared), `Q-R4-16` (i18n/in ấn). Bổ sung câu hỏi cục bộ V1:

| Mã | Câu hỏi | Lý do / ảnh hưởng |
| :--- | :--- | :--- |
| `Q-R4-V1-01` | V1 có giữ `inventory:period:manage` làm checker mở khóa kỳ mặc định không? Có tách vai "Kiểm soát kỳ" riêng khỏi "Quản trị hệ thống"? V1 có nên có `inventory:cost:view`? | Xác định bộ quyền V1 và nguy cơ vừa quản trị vừa tác nghiệp; liên quan `Q-R4-01/03`. |
| `Q-R4-V1-02` | Chính sách kho đang ở Redis (không audit, không trong backup PG): Rework 4 có bổ sung audit và/hoặc chuyển lưu PostgreSQL/backup không, hay chỉ tài liệu hóa và nhập lại sau restore? | Ảnh hưởng scope backend/DB, ACX-V1-05/09, rủi ro mất policy sau restore. |
| `Q-R4-V1-03` | Ủy quyền tạm thời có cần tự hết hạn/thu hồi theo thời gian và nhắc gỡ không, hay chỉ gán–gỡ thủ công kèm ghi chú/audit? | Chọn P2 backlog hay P1 tính năng; tránh tồn quyền thừa. |
| `Q-R4-V1-04` | Khi gỡ role/khóa user, hiệu lực có cần tức thời (thu hồi phiên/JWT) không? Tenant V1 có được tự khóa tài khoản không hay chỉ platform? | Xác nhận hành vi Core/IAM (hiện thấy lock ở `/api/v1/platform/users`), kiểm chứng ACX-V1-04. |
| `Q-R4-V1-05` | V1 xem thay đổi module/role/quyền của tenant bằng nguồn nào: bổ sung API/UI audit tenant (Core) hay chỉ dùng inventory `/audit` + platform audit cho platform? | Ảnh hưởng "thay đổi cấu hình gần đây" và điều tra sự cố; tránh tự nhét vào Core. |
| `Q-R4-V1-06` | Landing, màn Chính sách kho, audit V1 thuộc module inventory hay đặt trong Core settings (slot `core.settings.sections`, `/settings/system`)? Ai sở hữu UI và stable ID prefix? | Quyết định write scope, owner ID (`inventory-*` hay Core `module-admin-*`), tránh chồng chéo. |
| `Q-R4-V1-07` | Có cần kiểm soát "không tự gán quyền cho chính mình"/cần 2 người duyệt thay đổi role quản trị không (P2)? | Phòng leo thang quyền; hiện IAM chỉ thấy permission `core:role:manage` + audit. |

### 10.4. Kết luận đề xuất gửi PM (không chốt thay)

- Ưu tiên Rework 4 cho V1: **P0** gồm landing/checklist (ACX-V1-01), module toggle (02), role/permission & thu hồi (03/04), chính sách kho có điều kiện (05), kiểm soát kỳ SoD nền + hiển thị maker (06), audit nền (07), bất biến UI (10); **P1** gồm picker/audit đầy đủ, catalog (08), backup/restore (09), ủy quyền nâng cao; **P2** gồm time-bound delegation, audit tenant UI/API nếu Core chưa có, hiển thị backup status trong app.
- Cần PM/Chủ dự án quyết trước khi Architect: `Q-R4-V1-01/02/06` (bộ quyền V1, lưu trữ policy, chủ sở hữu màn V1); PM điều phối Core cho `TASK-686/687/672/673` (submenu 10 màn) và làm rõ `TASK-685` user picker.
- Không mở `FEAT-76`/`CONF-S13-003`/item Blocked; không đổi trạng thái item; không tự ký.

---

## 11. Giới hạn kiểm chứng, nguồn & lịch sử phiên bản

### 11.1. Đã kiểm chứng trong phiên BA (đọc trực tiếp)

- Tài liệu: `READ-S13-001` 1.6 (toàn văn); `00_HANDOFF-S13-REWORK4` 0.1 (toàn văn); `RAW-S13-002` 0.1 (toàn văn); `BENCH-S13-002` 0.1 (toàn văn); `CONF-S13-002` 2.0 (toàn văn); `UG-S13-INV-001` §1–§3.5; `DEV-GUIDE-INV-001` §1–§6 mục lục/nội dung chính; `DES-UI-S13-001` 0.7 mục lục + §14.6, §14.7, §15.6–§15.9; `DES-API-S13-001` 0.4 mục lục/endpoint/error/§2; `TR-S13-001` 4.7 §1–§4, §11.4; `CONF-S13-001` 1.0 §1–§4; `onpremise_operator_runbook.md` §0.4; `ui_ux_standards.md` Mục 1–8 tiêu đề; `core_sdlc.md` tiêu đề; `agent_ba.md`, `documentation_standards.md` (toàn văn); `AGENTS.md` (qua system context). `ADR-S22-001` 1.0/`SYSTEM_BLUEPRINT` 2.0: baseline kiến trúc lấy theo `AGENTS.md`/`READ-S13-001` §10/`RAW-S13-002` (không mở lại toàn văn trong phiên con này).
- Code: `plugins/inventory/plugin.json` (toàn bộ); `inventory-screen-configs.ts` (toàn bộ); `inventory-list-screen.component.ts` (các đoạn 560–683, 900–1138); `inventory-list-screen.component.html` (toàn bộ); `inventory-data-view.component.html` (toàn bộ); `inventory-api.service.ts` (toàn bộ); `inventory.enum.ts` (toàn bộ); `inventory-plugin-shell.component.{ts,html}` (toàn bộ); 8 `Inventory*Resource.java` (annotation/endpoint); `InventoryPermissionGuard.java`; `SodGuard.java`; `InventoryRequestDtos.java` (toàn bộ); `InventoryResponseDtos.java` (một phần PeriodLockDto/ConfigDto); `ReportService.java` (505–590, và các đoạn liên quan); `ReversalService.java` (136–221); `MasterDataService.java` (điểm ghi audit); `TenantModuleService.java` (160–390); `ModuleRegistry.java` (inventory 300–420); `ModuleAccessFilter.java` (một phần); `settings-layout.component.ts` (toàn bộ); `system-settings.component.html`; `app.routes.ts` (mục settings); `scripts/sme/backup.mjs` (header); `PlatformAuditResource.java` (đầu file); `RoleResource.java`/`UserRoleResource.java`/`DataPolicyResource.java` (annotation/endpoint); `TenantModuleResource.java` (annotation); `iam.service.ts` (một phần); `vi.json` (đếm 358 key; grep key liên quan).

### 11.2. Chưa kiểm chứng / giới hạn

- **Chưa chạy runtime** trong phiên BA: không chạy container/DB/Redis/browser/test; baseline tenant `qa-s22-demo`/4 container lấy theo work order (`HANDOFF-S13-REWORK4`) và `TR-S22-001` — chưa tự xác nhận.
- Chưa chạy `check-docs.mjs`/`inventory-rework2-static-check.mjs`/browser QA trong phiên này; link tương đối đã đối chiếu tới file hiện có, các file anh em `ANL-S13-003..006`/`CONF-S13-004` chưa tồn tại tại thời điểm viết (không tạo link chết; chỉ nêu mã).
- Chưa đọc toàn văn file rất lớn (`DES-UI` 0.7, `DES-API` 0.4, `TR-S13-001` 4.7, `ANL-S13-001` 0.6, `SOL`/`ADR` lịch sử) — chỉ đọc phần liên quan/mục lục; không suy diễn ngoài phần đã đọc. `inventory` service nội bộ khác (`ReceiptService`, `IssueService`, `TransferService`, `StocktakeService`, `ReservationService`, `InventoryPostingService` toàn bộ, `InventoryAuditTrail`, `InventoryDtoEnricher`, `InventoryOutboxPublisher`) chỉ đọc một phần/qua RAW; kết luận "chưa có writer audit" dựa trên grep `InventoryAuditTrail`/`audit.record` + TR §8, cần Architect/Dev xác nhận lại khi thiết kế.
- Chưa kiểm chứng hành vi khoá/vô hiệu hóa user tenant trên UI (chỉ thấy platform user lock); cơ chế thu hồi phiên khi gỡ role chưa kiểm; `warehouse_ids` scope đầy đủ chưa có (DEV-GUIDE §5).
- Chưa chạy lại ảnh/đo đạc Dual-Mode hiện hành; các nhận định UX bám code/tài liệu + TR lịch sử, không phải kết quả QA mới.

### 11.3. Điểm mâu thuẫn/lệch nguồn ghi nhận (không tự sửa)

1. `TASK-665` file ghi To Do trong khi reading guide/`REV-S13-004` ghi Done (theo RAW §2.4) — không đổi trạng thái.
2. `plugin.json` còn manifest schema 2.2/legacy `entry: /plugins-runtime/...`, `database.schema: TENANT_PLUGIN`, trong khi runtime monolith dùng schema `public` + RLS + `/modules/<key>/main.js` (ADR-S22-001) — ghi là nợ tài liệu legacy (GAP-R4-26).
3. `inventory:stock:write` khai báo trong `plugin.json`/`ModuleRegistry` nhưng không được enforce trong `plugins/inventory/src` (F-01) — cần Architect/Dev xác nhận.
4. `ModuleRegistry` khai báo 10 `children` cho menu inventory, nhưng `settings-layout.component.ts` ghi rõ manifest DTO chưa forward `children` nên hiển thị 1 link (P-10; `TASK-686/687/672/673`).
5. `AGENTS.md` ghi ADR-S22-001 1.0 đã áp dụng, header ADR ghi `Proposed` (theo RAW §2.1/§3.3) — dùng nội dung 1.0 làm baseline kiến trúc theo work order; không sửa ADR.
6. `TASK-671/684/687` file mở trong khi code shared đã có input tương ứng (theo RAW §3.3) — chỉ ghi nhận, không đóng.

### 11.4. Lịch sử phiên bản

| Phiên bản | Ngày | Owner | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-18 | `sdlc-ba` | Tạo `ANL-S13-002` cho Rework 4 (TASK-763): persona/JTBD V1; ranh giới Core/IAM/Platform vs inventory; ma trận 16 permission + phát hiện F-01..F-03/SoD; landing–menu đối chiếu 10 màn; nhịp công việc; 10 luồng `FL-R4-V1-01..10`; bảng trạng thái; KPI/cảnh báo; Desktop/Mobile; 13 điểm đau UX (P-01..P-13); 10 AC đề xuất `ACX-V1-01..10`; giả định `A-R4-V1-01..05`; câu hỏi `Q-R4-V1-01..07`; giới hạn kiểm chứng & mâu thuẫn nguồn. | Draft 0.1 — chờ `sdlc-pm` gate (`TASK-765`); Owner-directed 2026-12-18, khách hàng/reviewer độc lập Pending |

