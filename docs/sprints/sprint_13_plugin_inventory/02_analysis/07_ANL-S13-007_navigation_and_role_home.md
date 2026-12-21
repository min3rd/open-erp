# [ANL-S13-007] Phân Tích Mục 1–2 (Rework 5) — Phân Tầng/Phân Nhóm Tab & Điều Hướng; Màn Tổng Quan Bố Cục Theo Vai

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / phạm vi | ANL-S13-007 / Phân tích yêu cầu (Bước 02) / Sprint 13 — `sprint_13_plugin_inventory`, Rework 5 (2026-12-19), mục 1–2 của 10 yêu cầu người dùng; module `inventory` trên Modular Monolith SME |
| Trạng thái / phiên bản / cập nhật | **Draft 0.1 — Ba nguồn, chờ `sdlc-pm` gate (`TASK-774`)**; khách hàng/reviewer độc lập **Pending** / 0.1 / 2026-12-19 |
| Owner / reviewer | `sdlc-ba` / `sdlc-pm` (gate `TASK-774`); người dùng là nguồn yêu cầu (**Owner-directed 2026-12-19**), BA không tự ký thay |
| Nguồn yêu cầu | Nguyên văn mục 1–2 tại [READ-S13-001](../00_READING_GUIDE.md) §11.1 = [FEAT-86](../07_items/FEAT-86_inventory_feedback_2026_12_19_rework5.md) §1 = [HANDOFF-S13-REWORK5](../07_items/00_HANDOFF-S13-REWORK5.md) §1 |
| Đầu vào | [RAW-S13-003](../01_raw_notes/03_RAW-S13-003_inventory_feedback_2026_12_19.md) 0.1 · [READ-S13-001](../00_READING_GUIDE.md) 2.6 §5.2/§10/§11 · [HANDOFF-S13-REWORK5](../07_items/00_HANDOFF-S13-REWORK5.md) 0.1 · [TASK-775](../07_items/TASK-775_inventory_tabs_navigation_grouping.md) · [TASK-776](../07_items/TASK-776_inventory_role_based_home_layout.md) · [CONF-S13-004](../04_confirmation/04_CONF-S13-004_inventory_rework4_scope_and_ac.md) 0.1 §1.4 · [ANL-S13-006](./06_ANL-S13-006_cross_role_journeys_ux_and_gap.md) 0.1 · [ANL-S13-002](./02_ANL-S13-002_system_admin_workflows.md) 0.1 · [ANL-S13-003](./03_ANL-S13-003_warehouse_admin_workflows.md) 0.1 · [ANL-S13-004](./04_ANL-S13-004_warehouse_operations_manager_workflows.md) 0.1 · [ANL-S13-005](./05_ANL-S13-005_warehouse_operations_staff_workflows.md) 0.1 · [BENCH-S13-002](../03_benchmarks/02_BENCH-S13-002_inventory_rework4_software_benchmarks.md) 0.1 · [BENCH-S13-003](../03_benchmarks/03_BENCH-S13-003_inventory_feedback_benchmarks.md) 0.1 · [DES-UI-S13-002](../06_designs/ui/02_DES-UI-S13-002_inventory_rework4_ux_ui.md) 0.1 · [CONF-S13-005](../04_confirmation/05_CONF-S13-005_inventory_feedback_scope_and_ac.md) 0.1 · code đọc trực tiếp (chỉ đọc) baseline `486e18f5` |
| Đọc trước / đọc tiếp | Đọc trước: [AGENTS.md](../../../../AGENTS.md), [agent_ba.md](../../../../.agents/rules/agent_ba.md), [ui_ux_standards.md](../../../../.agents/rules/ui_ux_standards.md), [READ-S13-001](../00_READING_GUIDE.md) §11, [RAW-S13-003](../01_raw_notes/03_RAW-S13-003_inventory_feedback_2026_12_19.md), [CONF-S13-004](../04_confirmation/04_CONF-S13-004_inventory_rework4_scope_and_ac.md) §1.4. Đọc tiếp: [ANL-S13-008](./08_ANL-S13-008_warehouse_map_and_location_grid.md) (mục 3–4), [ANL-S13-009](./09_ANL-S13-009_shared_ux_table_form_session_mobile.md) (mục 5–10), [BENCH-S13-003](../03_benchmarks/03_BENCH-S13-003_inventory_feedback_benchmarks.md), [CONF-S13-005](../04_confirmation/05_CONF-S13-005_inventory_feedback_scope_and_ac.md); sau gate PM: `sdlc-architect` (`TASK-773`) → `DES-UI-S13-003` |

> **Quy ước:** **Đã kiểm chứng** = đọc code/tài liệu cục bộ có `file:line`; **Chưa kiểm chứng** = chưa chạy browser/runtime; **Đề xuất** = phân tích/AC đề xuất của BA, chưa phải thiết kế chốt hay approval. Tài liệu **không** thay `CONF-S13-005`, không đổi trạng thái item, không tự ký approval/QA.

---

## 1. Mục tiêu, phạm vi & định nghĩa

### 1.1. Mục tiêu

Người dùng yêu cầu (nguyên văn 2026-12-19):

1. “Tab hiển thị chưa hợp lý, cần phân tầng, phân nhóm rõ ràng”
2. “Màn tổng quan cần thay đổi layout bố cục các chức năng riêng cho từng role. Người quản lý thì ưu tiên số liệu còn các nhân viên vận hành phải ưu tiên các nút chức năng và nút chức năng phải to và highlight hơn để dễ sử dụng”

Phân tích này chuyển 2 yêu cầu thành: user story, quy tắc nghiệp vụ, hành trình/URL state, ma trận vai ↔ bố cục màn `home`, tiêu chí đo được và câu hỏi mở để Architect thiết kế (`DES-UI-S13-003`) trước khi code (`TASK-780`). Đây là **đổi scope/AC** (feature mục 1–2, item `TASK-775`/`TASK-776`).

### 1.2. Trong phạm vi / ngoài phạm vi

- **Trong phạm vi (đề xuất):** điều hướng trong module inventory (14 màn canonical hiện hành + tab nội màn); phân nhóm/cấp bậc nhìn thấy được trên desktop và mobile; trạng thái active/breadcrumb; màn tổng quan `home` với bố cục khác nhau theo nhóm vai V1–V4; nút hành động vận hành to/highlight, vùng chạm `>= 40px` mobile; giữ route/URL state (`?warehouse=`, `?tab=`, `?step=`, `?drawer=`, `?nav=1`), stable ID, i18n, Zero-Emoji; thay đổi shared `app-tab-strip`/nav nếu Architect duyệt.
- **Ngoài phạm vi:** tạo role IAM mới hay mapping role/permission cuối cùng (chờ `Q-R4-01/25`); đổi cấu trúc/nhãn Core settings menu nếu PM không cấp scope (`TASK-672/673/686/687` đang Open; manifest hiện chỉ khai báo 10 children — `Q-R5-02`); thêm thư viện UI; đổi API/DB cho mục 1–2 (không cần dữ liệu mới ngoài API overview hiện có); thay đổi nghiệp vụ/SoD/permission matrix.

### 1.3. Actor & quyền liên quan

| Vai (định nghĩa `CONF-S13-004` §1.4) | Permission hiệu lực chính (15 mã, `inventory-permission.service.ts:9-25`) | Nhu cầu với mục 1–2 |
| :--- | :--- | :--- |
| **V1 — Quản trị hệ thống** | `warehouse:read`, `sku:read`, `stock:read`, `voucher:read`, `audit:read`, `config:manage`, `period:manage` (khi làm checker) | Thấy **số liệu/sức khỏe** module, checklist thiết lập, role/user/module/audit; ít thao tác vận hành trực tiếp |
| **V2 — Quản trị kho** | `warehouse:read/manage`, `sku:read/manage`, `stock:read`, `voucher:read`, `period:manage`, `audit:read`, `config:manage`, `stocktake:manage` (khi cần) | Thấy **số liệu master data** (kho/bin thiếu/bin khóa/SKU/lô) + checklist + nút quản trị danh mục/policy; ưu tiên số liệu |
| **V3 — Quản lý vận hành kho** | `warehouse:read`, `sku:read`, `stock:read`, `voucher:read`, `voucher:approve`, `stocktake:manage`, `period:manage`, `audit:read`, `reservation:manage`; `voucher:post` có điều kiện; `cost:view` theo chính sách | Thấy **KPI/việc cần xử lý** (chờ duyệt, lệch chuyển kho, kiểm kê review, phiếu quá hạn) + nút duyệt/ngoại lệ; ưu tiên số liệu, điểm nhấn ngoại lệ |
| **V4 — Nhân sự vận hành kho** | `warehouse:read`, `sku:read`, `stock:read`, `voucher:read`, `voucher:post`, `stocktake:manage`; `voucher:manage` nếu được lập phiếu; `reservation:manage` khi được cấp | **Ưu tiên nút chức năng lớn, highlight** (Nhập/Xuất/Chuyển/Kiểm kê/Tra cứu/Quét) + “Việc của tôi”; thao tác nhanh tại hiện trường, mobile-first |

**Nguyên tắc (giữ bất biến):** UI ẩn/disable theo permission API (không theo nhãn role); backend là lớp chặn cuối; mọi thao tác trái quyền 403 i18n, không đổi dữ liệu; `inventory:stock:write` không dùng làm căn cứ phân quyền (F-01).

---

## 2. Mục 1 — Phân tầng, phân nhóm tab & điều hướng

### 2.1. User stories

| Mã | User story | Vai | Trace |
| :--- | :--- | :--- | :--- |
| `US-R5-01` | As a người dùng inventory, I want điều hướng được phân tầng theo nhóm tác vụ (nhóm cấp 1 → mục cấp 2, tab nội màn có cấp bậc) so that tôi hiểu ngay mình đang ở đâu và tới màn cần dùng trong ít thao tác, không phải quét một dải 14 nút phẳng. | V1–V4 | Mục 1; `TASK-775`; `AC-S13-005-01`; `GAP-R5-01` |
| `US-R5-01b` | As a nhân sự vận hành trên mobile, I want menu nhóm mở dạng off-canvas/accordion, đóng sau khi chọn, so that nội dung không bị đẩy xuống và không chiếm màn hình. | V4 (V3) | Mục 1 + 10; `TASK-775`/`BUG-766`; `AC-S13-005-01`, `AC-S13-005-11` |

### 2.2. Hiện trạng đã kiểm chứng (tóm tắt từ `RAW-S13-003` §2.2)

- `inventory-nav.component.ts:31-76`: 5 nhóm (`overview` 1 mục, `catalog` 3, `documents` 4, `stock-reports` 3, `control` 3) = 14 mục; lọc theo permission (`:105-110`).
- Desktop `inventory-nav.component.html:6-26`: `flex flex-wrap` một hàng, nhãn nhóm `text-[10px]` chèn cùng dòng nút; không có dropdown/cấp 2/khối riêng; 5 nhóm trông như 14 nút phẳng, dễ xuống dòng và khó quét.
- Mobile `inventory-nav.component.html:45-109`: nút Menu mở panel `?nav=1` (`inventory-nav.component.ts:142-178`), nhóm dạng accordion (`toggleGroup`), đóng Esc/backdrop (`:131-139`, `(click)` backdrop). Đây là phần **đã ổn** về off-canvas/route-state, cần giữ.
- Tab nội màn: `inventory-data-view.component.html:220-231` dùng `app-tab-strip` 1 tầng; `tab-strip.component.html:1-22` chỉ render `role="tablist"` một hàng; không hỗ trợ nhóm/tầng phụ. Các tab hiện có: `lots` (`lots/serials`), `warehouse` drawer (`info/locations`), `audit` drawer (`timeline/diff/lineage/approval`), `issue`/`receipt`/`transfer`/`stocktake` dùng `app-inventory-stepper` (`inventory-stepper.component.html`). `stock` có tab `view` (`by-sku/by-lot/by-serial`)? — trong config hiện tại `stock` không khai báo `tabs` (chỉ `lots` và drawer), cần Architect xác nhận lại khi thiết kế (xem `Q-R5-01`).
- Manifest Core `ModuleRegistry.java:334-378` khai báo 10 màn con (`warehouses, skus, stock, receipts, issues, transfers, stocktakes, stock-card, reports, period-locks`) + màn mobile; shell nội bộ có 14 màn (`inventory-plugin-shell.component.ts:17-32`, thêm `home`, `lots`, `policy`, `audit`). `settings-layout.component.ts:141-176` gom module manifest thành 1 nhóm; comment `:50` ghi `children` của manifest DTO hiện chưa được Core forward (liên quan `TASK-686/687`, không sửa trong Rework 5 nếu PM không cấp scope).

### 2.3. Quy tắc nghiệp vụ (`BR-R5-01..`)

| Mã | Quy tắc đề xuất |
| :--- | :--- |
| `BR-R5-01` | **Phân tầng bắt buộc:** điều hướng module có tối đa **2 tầng nhìn thấy được**: cấp 1 = nhóm tác vụ (giữ 5 nhóm hiện hành hoặc tối đa 5–6 nhóm nếu Architect chốt), cấp 2 = mục màn trong nhóm; nhóm rỗng sau lọc permission bị ẩn; mục ngoài quyền ẩn (không hiển thị nút chết); không nhóm nào chứa quá ~5–6 mục trên một hàng/danh sách mà không có tầng phụ. |
| `BR-R5-02` | **Tab nội màn phân tầng:** khi màn có >1 chế độ xem, dùng tầng chính (primary tab/segment) và nếu cần tầng phụ (nhóm con) — tối đa 2 tầng; tab phải ánh xạ URL (`?tab=`, `?view=`, `?report=`, `?tab=info|locations`…), F5/Back/Forward khôi phục; tab không có tác dụng thật thì phải hoạt động đúng hoặc ẩn/ghi rõ (giữ AC-17 cũ). |
| `BR-R5-03` | **Trạng thái active rõ ràng:** mục đang chọn có `aria-current="page"` (hoặc `aria-selected` cho tab), highlight bằng token màu (`ColorVariant.PRIMARY`/accent), không chỉ dựa vào màu (có chữ/icon/underline); breadcrumb/tiêu đề màn hiển thị vị trí nhóm → màn. |
| `BR-R5-04` | **Giữ route canonical & ID ổn định:** không đổi URL canonical 14 màn (`/warehouses`, `/skus`, `/lots`, `/stock`, `/receipts`, `/issues`, `/transfers`, `/stocktakes`, `/stock-card`, `/reports`, `/policy`, `/period-locks`, `/audit`, `/home`); giữ ID `inventory-navbar-tab-<screen>`, `inventory-nav-group-<group>`, `inventory-navbar-mobile-*`… ID mới do `DES-UI-S13-003` chốt theo khuôn `inventory-<screen>-<element>[-<key>]`. |
| `BR-R5-05` | **Route-driven state & không mất ngữ cảnh:** đổi màn qua nav giữ `?warehouse=<code>` cho các màn `KEEP_WAREHOUSE_SCREENS` (`inventory-plugin-shell.component.ts:55-63`, `:235-252`) và các param liên quan khi phù hợp; mobile panel dùng `?nav=1` (đã có), không lưu thuần `signal()` cục bộ; Esc/backdrop/chọn mục đóng panel. |
| `BR-R5-06` | **Desktop & mobile:** desktop `>= 1280px` (kiểm `1440×1000`), mobile `390×844`; mobile menu phải off-canvas/accordion, **không chiếm chỗ khi đóng**, không đẩy nội dung xuống; touch target `>= 40px`; `overflow = 0`; safe-area; 0 `console.error`. |
| `BR-R5-07` | **i18n & Zero-Emoji:** 100% nhãn nhóm/mục/tab/breadcrumb/tooltip/`aria-label` qua `vi`/`en` parity 4 file (web vi/en + backend resource vi/en); không emoji Unicode; icon SVG độc lập qua `app-icon`. |
| `BR-R5-08` | **Không thêm thư viện UI:** dùng `@shared/*` hiện có; nếu cần mở rộng `app-tab-strip`/nav thì qua component shared hoặc component plugin-owned nhất quán, không cài thư viện ngoài; component dùng chung phải có `inputId`/`buttonId`/`panelId` ổn định (không input tên `id`). |
| `BR-R5-09` | **Không phá vỡ phạm vi Core:** nếu Core settings menu cần submenu cho 14 màn, chỉ thực hiện khi PM mở scope/Core owner duyệt (liên quan `TASK-672/673/686/687`); trong Rework 5 ưu tiên điều hướng bên trong module (plugin-owned). |

### 2.4. Luồng & cấu trúc đề xuất (chưa phải design chốt)

**Phương án đề xuất A (đề xuất BA, chờ Architect):** thanh điều hướng trong module chia 2 tầng:

1. **Tầng 1 — Nhóm tác vụ:** 5 nhóm (`Tổng quan`, `Danh mục`, `Chứng từ`, `Tồn & Báo cáo`, `Kiểm soát`) hiển thị dạng dropdown/segment/rail có nhãn rõ; nhóm active mở **tầng 2** là danh sách mục con (hoặc tab ngang trong nhóm) ngay dưới/trong nhóm.
2. **Tầng 2 — Mục màn:** các màn trong nhóm (ví dụ `Danh mục`: `Kho`, `SKU`, `Lô/Serial`; `Chứng từ`: `Nhập`, `Xuất`, `Chuyển`, `Kiểm kê`; `Tồn & Báo cáo`: `Tồn kho`, `Thẻ kho`, `Báo cáo`; `Kiểm soát`: `Chính sách`, `Khóa kỳ`, `Audit`; `Tổng quan`: `Trang chủ`).
3. **Tab nội màn:** tab chính (`app-tab-strip` mở rộng hỗ trợ icon/badge nếu cần) + segment phụ trong panel (nếu màn cần, ví dụ `Lô/Serial` hoặc bộ lọc chế độ xem); tab nội màn luôn có bộ ID prefix theo màn.

**Phương án B (để Architect cân nhắc):** sidebar dọc 2 cấp ở trái cho desktop (nhóm có thể thu gọn/mở) + drawer mobile; ưu điểm rõ cấp bậc nhưng tốn chiều ngang và chạm layout shell; kém tương thích hơn với chiều cao module host hiện tại (`module-screen-host.component.html:1`, `inventory-plugin-shell.component.html:1-7`). BA nghiêng phương án A để giữ diện tích bảng/dữ liệu.

**Hành trình mẫu:**
- Mở `/apps/inventory` → `home` → nhóm `Tổng quan` active, mục `Trang chủ` active.
- Chọn nhóm `Chứng từ` → thấy 4 mục con → chọn `Nhập` → URL `/apps/inventory/receipts?...` (điều hướng nội bộ/alias như hiện tại); giữ `?warehouse=` nếu có.
- Trong `Kho` mở drawer chi tiết → tab `Thông tin` / `Vị trí` (2 tầng: tab trong drawer); F5 giữ `?drawer=...&id=...&tab=locations`.
- Mobile: nút Menu → panel off-canvas có 5 nhóm accordion → mở nhóm → chọn mục → panel đóng, route đổi, nội dung bắt đầu từ dưới toolbar (không bị đẩy bởi menu).

### 2.5. AC đề xuất cho mục 1 (`AC-S13-005-01`)

> Điều kiện nền chung của [CONF-S13-005](../04_confirmation/05_CONF-S13-005_inventory_feedback_scope_and_ac.md) §2.3 áp dụng cho AC này (tenant/RLS, i18n 4 file, Zero-Emoji, stable ID, Desktop + Mobile, 0 `console.error`, không `.spec.ts`).

**Given** người dùng V1–V4 có permission inventory phù hợp, **When** mở module `/apps/inventory` (và `/settings/apps/inventory/*`), **Then**:
- (a) Điều hướng hiển thị **phân tầng/phân nhóm rõ ràng**: 5 nhóm cấp 1 có nhãn i18n riêng, mục cấp 2 chỉ hiện khi mở nhóm/trong nhóm; nhóm/mục ngoài quyền ẩn; mục đang chọn có `aria-current`/highlight + không chỉ dựa vào màu.
- (b) Tab nội màn (ví dụ `Lô/Serial`, `Thông tin/Vị trí`, audit tabs) có tầng/cấu trúc rõ, `role=tab`/`aria-selected`, bàn phím Arrow/Home/End hoạt động; tab ánh xạ URL (`?tab=`, `?report=`…) và F5/Back/Forward khôi phục.
- (c) Mobile `390×844`: panel menu off-canvas mở bằng nút (`>=40px`), mặc định **đóng**, không chiếm chỗ/không đẩy nội dung khi đóng; chọn mục/backdrop/Esc đóng panel và điều hướng đúng; `overflow=0`; không tràn ngang.
- (d) Desktop `1440×1000`: nhóm/mục không vỡ dòng thành dải nút rối; toolbar/nội dung bắt đầu ngay dưới nav; giữ route canonical 14 màn và ID canonical hiện có; 0 raw key/emoji/`console.error`; cập nhật `vi`/`en` parity.
- **Truy vết:** `RAW-S13-003` mục 1 (`D-R5-01`); `TASK-775`; `GAP-R5-01`; `BL-R5-04/05` (BENCH-S13-003).

### 2.6. Câu hỏi mở cho mục 1

`Q-R5-01` (cấu trúc tầng/nhóm & có giữ 5 nhóm không), `Q-R5-02` (phạm vi Core settings menu/manifest 10 vs 14 màn). Xem chi tiết [RAW-S13-003](../01_raw_notes/03_RAW-S13-003_inventory_feedback_2026_12_19.md) §1.4.

---

## 3. Mục 2 — Màn tổng quan bố cục theo vai

### 3.1. User stories

| Mã | User story | Vai | Trace |
| :--- | :--- | :--- | :--- |
| `US-R5-02` | As a quản lý (V1/V2/V3), I want màn tổng quan ưu tiên **số liệu/KPI/việc cần xử lý** phía trên theo vai của tôi so that tôi nắm tình hình và xử lý ngoại lệ nhanh. | V1, V2, V3 | Mục 2; `TASK-776`; `AC-S13-005-02`; `GAP-R5-02` |
| `US-R5-02b` | As a nhân sự vận hành (V4), I want màn tổng quan ưu tiên **nút hành động lớn, highlight** (Nhập/Xuất/Chuyển/Kiểm kê/Tra cứu/Quét) phía trên, dễ bấm trên mobile, so that tôi thao tác nhanh tại kho. | V4 | Mục 2; `TASK-776`; `AC-S13-005-02` |
| `US-R5-02c` | As a người dùng có nhiều quyền/nhiều vai, I want hệ thống chọn đúng bố cục ưu tiên theo vai và vẫn thấy đủ khối dữ liệu đúng quyền, so that không bị ẩn nhầm chức năng hoặc thấy số liệu ngoài phạm vi. | Tất cả | Mục 2; `AC-S13-005-02`; `Q-R5-03/04` |

### 3.2. Hiện trạng đã kiểm chứng

- `inventory-home-screen.component.html:115-227`: mọi vai cùng thứ tự `task blocks` (receipts/issues/transfers/stocktakes) rồi `quick actions`; sau đó `setup` (`:301-390`), `policy` (`:392-428`), `controls` (`:430-444`), `admin` (`:446-535`), `recent audit` (`:537-565`).
- Quick actions `:219-296`: `app-sharp-button size="sm" variant="outline"` trong grid 2 cột mobile / 6 cột desktop (`lg:grid-cols-6`), icon `size` mặc định; chưa phải nút lớn/highlight; nhãn ngắn nhưng không ưu tiên thị giác.
- Nhận diện vai: `inventory-home-screen.component.ts:107-112` `isOperatorLike()` = có `voucher:post` **và** `stocktake:manage` **và** không có `voucher:approve`; `isApprover()` = có `voucher:approve`; các computed `showQuick`, `showSetupSection`, `showAdmin` (`:120-141`) chỉ bật/tắt khối, **không đổi thứ tự ưu tiên**; `emphasize`/`cardClass` (`:490-504`) chỉ thêm `ring-accent` vào một số task card; không có biến thể bố cục cho V1/V2/V3/V4.
- Dữ liệu: `getWorkspaceOverview(warehouseId)` đã trả các khối `receipts/issues/transfers/stocktakes/policy/controls/master_data/recent_audit/permissions/generated_at` (dùng trong template); `inventory-home-screen.component.ts:233-310` nạp warehouses/overview theo tenant/branch scope; không cần API mới nếu chỉ đổi bố cục (Architect xác nhận).
- Trạng thái khác: skeleton `inventory-home-skeleton`, empty `inventory-home-empty`, error `inventory-home-error` + retry, forbidden warehouse `inventory-home-warehouse-forbidden`, toast stack; cần giữ và áp dụng cho mọi biến thể vai.
- V1 hiện có `showAdmin` với điều kiện `policy != null && recent_audit != null && !warehouse:manage && !sku:manage` (`:131-140`), checklist + permissions chips + card module/roles; V2 có `showSetupSection` (checklist + master data cards) nhưng vẫn nằm sau task/quick; V3 chưa có khối KPI riêng ngoài task cards; V4 vẫn thấy quick actions nhỏ phía sau task cards.

### 3.3. Ma trận vai ↔ bố cục màn `home` (đề xuất)

> Thứ tự khối từ trên xuống; mỗi khối chỉ hiển thị khi có dữ liệu/quyền; giữ `loading/empty/error/retry`; mọi thẻ/nút có ID ổn định do `DES-UI-S13-003` chốt (giữ ID canonical `inventory-home-*` hiện có).

| Khối | V1 — Quản trị hệ thống | V2 — Quản trị kho | V3 — Quản lý vận hành | V4 — Nhân sự vận hành |
| :--- | :--- | :--- | :--- | :--- |
| **Biến thể layout (đề xuất)** | `data-admin` | `data-master` | `data-ops` | `action-first` |
| 1 | Sức khỏe module/role-user: checklist thiết lập (`inventory-home-setup-checklist`/`inventory-home-v1-check-*`), card module/roles, permission chips | Số liệu master data: kho, kho thiếu bin, bin khóa, tổng bin, SKU, SKU inactive, lô, lô blocked (`inventory-home-card-master-*`) | KPI/việc cần xử lý: task cards nổi bật (chờ duyệt, lệch chuyển kho, kiểm kê reviewing, phiếu chờ/treo) + số liệu policy/controls nếu có | **Nút hành động lớn, highlight**: Nhập (`quick-receipt`), Xuất (`quick-issue`), Chuyển (`quick-transfer`), Kiểm kê (`quick-stocktake`), Tra cứu (`quick-search`), Quét (`quick-scan`) — nút to hơn (`size` md/lg hoặc class token), `ColorVariant.PRIMARY`/accent, icon rõ, vùng chạm `>= 40px` (mobile `min-h-10`+) |
| 2 | Module/role/user tiles + policy cho phép | Checklist thiết lập + nút quản trị kho/SKU/lô (`inventory-home-btn-manage-*`) | Task blocks đầy đủ theo trạng thái + nút duyệt/resolve (nếu có quyền) | “Việc của tôi”: task cards theo kho + trạng thái (nhận/QC/soạn/chuyển nhận/kiểm kê) — dạng thẻ lớn, gọn 1 cột mobile |
| 3 | Policy/controls summary (đọc) + recent audit | Policy/controls summary + recent audit | Policy/controls summary + recent audit | Ô quét `inventory-home-scan-box` (có sẵn) ngay dưới nhóm nút / trên task; policy/controls (nếu có) gọn phía dưới |
| 4 | Recent audit (nếu nguồn có) | Recent audit | Recent audit | Recent audit (tuỳ chọn) |
| Ghi chú | Ưu tiên số liệu/trạng thái hệ thống; không ưu tiên nút vận hành; ẩn quick actions (hoặc đặt cuối) | Ưu tiên số liệu master + nút quản trị; quick actions ẩn/đặt cuối vì V2 không vận hành trực tiếp | Ưu tiên số liệu/việc chờ duyệt + điểm nhấn ngoại lệ; nút vận hành (nếu có `post`) đặt thứ cấp sau số liệu | Ưu tiên nút chức năng trên cùng; task cards sau đó; số liệu/tổng hợp đặt cuối hoặc thu gọn |

**Cách xác định vai đề xuất (chờ `Q-R5-03`):** dựa trên permission hiệu lực, theo thứ tự ưu tiên:

1. `V4` nếu có `voucher:post` và `stocktake:manage` và **không** `voucher:approve`, `warehouse:manage`, `sku:manage`, `config:manage`, `period:manage` (hoặc theo mapping role được chốt).
2. `V3` nếu có `voucher:approve` (hoặc `reservation:manage` + `stocktake:manage` theo mapping).
3. `V2` nếu có `warehouse:manage` hoặc `sku:manage` (và không thuộc V3/V4).
4. `V1` nếu có `config:manage`/`period:manage`/`audit:read` mà không có quyền quản trị kho (theo ma trận §1.4).
5. Fallback an toàn: `data-ops` (task + quick + setup theo quyền hiện có) — không ẩn chức năng người dùng có quyền.

Lưu ý: một user có thể khớp nhiều vai; **không** dùng nhãn role hiển thị để quyết bố cục; nếu Chủ dự án chốt role IAM riêng cho V1–V4 thì ưu tiên role mapping (`Q-R5-03`), giữ permission làm fallback.

### 3.4. Quy tắc nghiệp vụ (`BR-R5-10..`)

| Mã | Quy tắc đề xuất |
| :--- | :--- |
| `BR-R5-10` | **Bố cục theo vai:** mỗi vai có thứ tự khối khác nhau theo ma trận §3.3; cùng một nguồn dữ liệu/API, không bịa số; thẻ/tile chỉ hiện khi có quyền và dữ liệu khối (nếu API trả null thì ẩn khối hoặc empty state rõ). |
| `BR-R5-11` | **Nút vận hành to & highlight (V4, và nút hành động chính của vai khác):** dùng token `ColorVariant`/`SizeVariant`/`ShapeVariant` từ `@shared/enums`; nút chính dùng màu primary/accent (không dùng màu tự do), icon độc lập + nhãn i18n; kích thước/ vùng chạm `>= 40×40px` trên mobile, cao hơn nút `sm` hiện tại; ưu tiên một nhóm nút chính (grid 2 cột mobile / 6 cột desktop hoặc 3×2 lớn hơn), không nhồi quá nhiều nút ngang hàng. |
| `BR-R5-12` | **Điều hướng từ thẻ/nút:** mỗi thẻ/nút giữ route/query hiện có (`go('receipts', {status:'READY_TO_RECEIVE'})`, `drawer=create`, giữ `?warehouse=` khi phù hợp); F5/Back/Forward khôi phục đúng màn + filter; nút tạo phiếu chỉ hiện khi có quyền tương ứng (`voucher:manage`, `stocktake:manage`…) và fallback sang danh sách lọc trạng thái khi không có quyền tạo (như `quickReceipt()` hiện tại `:366-396`). |
| `BR-R5-13` | **Vai & tenant/kho scope:** dữ liệu overview/task phải theo tenant + kho/chi nhánh được phép; `?warehouse=` không hợp lệ/ngoài phạm vi → `INV_WAREHOUSE_FORBIDDEN` + xóa ngữ cảnh (giữ hiện trạng `:261-281`, `:78-90`); không lộ số liệu kho/tenant khác. |
| `BR-R5-14` | **Trạng thái rỗng/lỗi/loading:** mỗi biến thể có skeleton, empty hướng dẫn hành động, error + retry; nếu user không có khối nào → empty state + CTA màn đầu tiên được phép; không hiển thị khối trống vô nghĩa. |
| `BR-R5-15` | **Hiển thị theo permission:** không hiển thị thẻ/nút ngoài quyền; user chỉ đọc không thấy nút ghi; tooltip/`title` i18n cho nút icon-only; aria-label đầy đủ; không dùng nhãn tiếng Anh thô/emoji. |
| `BR-R5-16` | **Không phá vỡ chức năng hiện có:** giữ ID `inventory-home-*` canonical, toast, warehouse picker, scan box, refresh/help; thay đổi bố cục không làm mất các khối/route đã có và phải chạy với cả user không khớp vai nào. |

### 3.5. AC đề xuất cho mục 2 (`AC-S13-005-02`)

**Given** mỗi vai V1–V4 có user/permission theo ma trận `CONF-S13-004` §1.4 (hoặc mapping role được duyệt) và dữ liệu overview thật của tenant, **When** đăng nhập mở `/apps/inventory` (home), **Then**:
- (a) **V1/V2/V3 (quản lý):** khối số liệu/KPI/checklist/việc cần xử lý xuất hiện **trước** khối nút hành động (theo ma trận §3.3); V1 thấy sức khỏe module/checklist/role-permission; V2 thấy số liệu master data + checklist + nút quản trị; V3 thấy task/KPI ưu tiên duyệt/lệch/kiểm kê; số liệu khớp API, bấm thẻ mở đúng danh sách đã lọc + giữ `?warehouse=` + F5/Back/Forward khôi phục.
- (b) **V4 (vận hành):** nhóm nút chức năng (Nhập/Xuất/Chuyển/Kiểm kê/Tra cứu/Quét) nằm trên cùng, **to và highlight** (màu primary/accent theo token, icon + nhãn, vùng chạm `>= 40px` mobile, cao hơn nút `sm` hiện tại), tiếp theo là “Việc của tôi” theo kho; nút không có quyền ẩn/disable + tooltip; bấm nút mở đúng drawer/danh sách như hiện tại.
- (c) **Phân biệt vai nhìn thấy được:** với cùng dữ liệu, DOM/thứ tự khối của V4 khác V1–V3 (action-first vs data-first); user có nhiều quyền dùng thứ tự ưu tiên đã chốt, không mất chức năng; fallback không khớp vai vẫn có task + quick + setup.
- (d) **Chất lượng:** mọi biến thể có skeleton/empty/error+retry; 0 số liệu giả; 0 UUID thô/ISO raw/raw key/emoji; i18n `vi`/`en` parity; stable ID mới theo `DES-UI-S13-003`; Desktop `1440×1000` + Mobile `390×844` (`overflow=0`, touch `>=40px`); 0 `console.error`; route/query state sống sau F5/Back/Forward.
- **Truy vết:** `RAW-S13-003` mục 2 (`D-R5-02`); `TASK-776`; `GAP-R5-02`; `BL-R5-03/04` (BENCH-S13-003); `AC-S13-004-01` (nền landing theo vai).

### 3.6. Câu hỏi mở cho mục 2

`Q-R5-03` (mapping vai/permission, ưu tiên khi nhiều vai), `Q-R5-04` (V1 vs V2 có tách hẳn bố cục không). Xem chi tiết [RAW-S13-003](../01_raw_notes/03_RAW-S13-003_inventory_feedback_2026_12_19.md) §1.4.

---

## 4. Truy vết & bàn giao Architect

| AC đề xuất | Nguồn RAW | Item | Nguyên tắc UX/benchmark | Design cần chốt (`TASK-773`) |
| :--- | :--- | :--- | :--- | :--- |
| `AC-S13-005-01` | `RAW-S13-003` mục 1; `D-R5-01` | `TASK-775` | `BR-R5-01..09`; `BL-R5-04/05` | Cấu trúc nav 2 tầng (phương án A/B), component shared hay plugin-owned, route/ID, i18n key list, hành vi mobile `?nav=1`/Esc/backdrop, tab nội màn 2 tầng, test IDs |
| `AC-S13-005-02` | `RAW-S13-003` mục 2; `D-R5-02` | `TASK-776` | `BR-R5-10..16`; `BL-R5-03` | Ma trận biến thể vai ↔ thứ tự khối, cách nhận diện vai/fallback, token màu/kích thước nút, ID mới, khối nào dùng overview API hiện có, xử lý multi-vai |

**Câu hỏi cần Architect/PM trả lời trước khi chốt DES:** `Q-R5-01..04`; xác nhận không cần API mới cho home ngoài dữ liệu overview hiện có; xác nhận phạm vi shared (`app-tab-strip`) vs plugin-owned.
