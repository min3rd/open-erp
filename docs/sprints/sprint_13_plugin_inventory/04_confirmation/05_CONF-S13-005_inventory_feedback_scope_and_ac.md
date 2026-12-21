# [CONF-S13-005] Xác Nhận Phạm Vi & Tiêu Chí Nghiệm Thu Delta Rework 5 — Sprint 13 (`inventory`) Phản Hồi Người Dùng 2026-12-19

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / phạm vi | CONF-S13-005 / Xác nhận phạm vi và tiêu chí nghiệm thu (Bước 04) / Sprint 13 — `sprint_13_plugin_inventory`, Rework 5 (2026-12-19), 10 yêu cầu người dùng; tác động module `inventory`, shared UI/Core shell, backend auth/session, mobile |
| Trạng thái / phiên bản / cập nhật | **Draft 0.2 — Owner-directed (Chủ dự án trực tiếp 2026-12-19 + addendum follow-up 2 2026-12-21); chờ `sdlc-pm` gate `TASK-774`; nghiệm thu khách hàng/reviewer độc lập Pending** / 0.2 / 2026-12-21 |
| Owner / reviewer | `sdlc-ba` / `sdlc-pm` (gate `TASK-774`); khách hàng/reviewer độc lập **Pending** — BA/PM không tự ký thay |
| Nguồn yêu cầu / người quyết định | Nguyên văn Chủ dự án trong phiên chính ngày 2026-12-19 tại [READ-S13-001](../00_READING_GUIDE.md) §11.1, [FEAT-86](../07_items/FEAT-86_inventory_feedback_2026_12_19_rework5.md) §1, [HANDOFF-S13-REWORK5](../07_items/00_HANDOFF-S13-REWORK5.md) §1; **Owner-directed**, chưa phải chữ ký nghiệm thu khách hàng |
| Đầu vào | [READ-S13-001](../00_READING_GUIDE.md) 2.6 §5.2/§11 · [HANDOFF-S13-REWORK5](../07_items/00_HANDOFF-S13-REWORK5.md) 0.1 · [RAW-S13-003](../01_raw_notes/03_RAW-S13-003_inventory_feedback_2026_12_19.md) 0.1 · [ANL-S13-007](../02_analysis/07_ANL-S13-007_navigation_and_role_home.md) 0.1 · [ANL-S13-008](../02_analysis/08_ANL-S13-008_warehouse_map_and_location_grid.md) 0.1 · [ANL-S13-009](../02_analysis/09_ANL-S13-009_shared_ux_table_form_session_mobile.md) 0.1 · [BENCH-S13-003](../03_benchmarks/03_BENCH-S13-003_inventory_feedback_benchmarks.md) 0.1 · [BENCH-S13-002](../03_benchmarks/02_BENCH-S13-002_inventory_rework4_software_benchmarks.md) 0.1 · [CONF-S13-004](./04_CONF-S13-004_inventory_rework4_scope_and_ac.md) 0.1 (§1.4 ma trận vai) · [CONF-S13-002](./02_CONF-S13-002_inventory_scope_delta_2026-12-16.md) 2.0 (lịch sử) · [CONF-S13-003](./03_CONF-S13-003_inventory_cold_chain_shelf_life_2026-12-16.md) 1.0 (lịch sử, không mở) · [TRACE-S13-001](../06_designs/01_TRACE-S13-001_ac_traceability.md) · [TP-S13-001](../08_testing/01_TP-S13-001_inventory_test_plan.md) · [TR-S13-001](../08_testing/01_TR-S13-001_inventory_acceptance.md) (lịch sử) · [ADR-S22-001](../../sprint_22_modular_monolith/05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md) 1.0 · [AGENTS.md](../../../../AGENTS.md) · [agent_ba.md](../../../../.agents/rules/agent_ba.md) · [core_sdlc.md](../../../../.agents/rules/core_sdlc.md) · [documentation_standards.md](../../../../.agents/rules/documentation_standards.md) · [ui_ux_standards.md](../../../../.agents/rules/ui_ux_standards.md) · [api_standards.md](../../../../.agents/rules/api_standards.md) · item `FEAT-86`, `TASK-772..782`, `BUG-761..766`, `REFACTOR-31` · code đọc trực tiếp (chỉ đọc) baseline `486e18f5` |
| Đọc trước / đọc tiếp | Đọc trước: [AGENTS.md](../../../../AGENTS.md), [agent_ba.md](../../../../.agents/rules/agent_ba.md), [core_sdlc.md](../../../../.agents/rules/core_sdlc.md), [documentation_standards.md](../../../../.agents/rules/documentation_standards.md), [ui_ux_standards.md](../../../../.agents/rules/ui_ux_standards.md), [api_standards.md](../../../../.agents/rules/api_standards.md), [RAW-S13-003](../01_raw_notes/03_RAW-S13-003_inventory_feedback_2026_12_19.md), [ANL-S13-007](../02_analysis/07_ANL-S13-007_navigation_and_role_home.md), [ANL-S13-008](../02_analysis/08_ANL-S13-008_warehouse_map_and_location_grid.md), [ANL-S13-009](../02_analysis/09_ANL-S13-009_shared_ux_table_form_session_mobile.md), [BENCH-S13-003](../03_benchmarks/03_BENCH-S13-003_inventory_feedback_benchmarks.md), [CONF-S13-004](./04_CONF-S13-004_inventory_rework4_scope_and_ac.md). Đọc tiếp (qua PM, không giao thẳng): `sdlc-pm` gate [TASK-774](../07_items/TASK-774_pm_gate_conf_des_rework5.md) → `sdlc-architect` [TASK-773](../07_items/TASK-773_architect_rework5_design.md) → gate DES → Dev [TASK-779](../07_items/TASK-779_dev_backend_rework5.md)/[TASK-780](../07_items/TASK-780_dev_web_shared_rework5.md) → QA [TASK-781](../07_items/TASK-781_qa_tr_canonical_rework5.md) → PM [TASK-782](../07_items/TASK-782_pm_guides_rules_rev_s13_006.md) |

> **Tính chất tài liệu — đọc trước khi dùng:** Đây là **đề xuất phạm vi/AC delta** của BA cho vòng Rework 5, lập theo yêu cầu trực tiếp Chủ dự án ngày 2026-12-19 (**Owner-directed**). Tài liệu **không phải** chữ ký phê duyệt của khách hàng hay reviewer độc lập (hai bên **Pending**); **không** thay thế `CONF-S13-001`, `CONF-S13-002`, `CONF-S13-003`, `CONF-S13-004` (giữ nguyên lịch sử); **không** đổi trạng thái item nào; **không** tuyên bố Pass/Closed/phê duyệt; **không** tự ký thay khách hàng. Mọi mục ghi **Đề xuất** chờ Chủ dự án/PM chốt tại `TASK-774`; chỉ bắt đầu thiết kế (`TASK-773`) sau khi gate đạt; chỉ bắt đầu code sau gate DES.

---

## 1. Nguồn & tính chất xác nhận

### 1.1. Nguyên văn 10 yêu cầu người dùng (Chủ dự án, phiên chính 2026-12-19)

1. Tab hiển thị chưa hợp lý, cần phân tầng, phân nhóm rõ ràng
2. Màn tổng quan cần thay đổi layout bố cục các chức năng riêng cho từng role. Người quản lý thì ưu tiên số liệu còn các nhân viên vận hành phải ưu tiên các nút chức năng và nút chức năng phải to và highlight hơn để dễ sử dụng
3. Thông tin kho thêm option vị trí trên bản đồ, dùng leaflet, arcgis, open street map để hiển thị và pick vị trí hoặc tìm vị trí
4. Thêm ô grid để cầu hình khu/ô/kệ cho kho cho tường mình
5. Các màn xem thông tin chi tiết thì label và giá trị đang quá sát nhau
6. Tất cả các bảng đang để footer không hợp lý, tất cả đều đang bị che. và mặc định hiển thị phải là 100 record sửa rule đi, hay rule viết rồi mà không thèm làm theo
7. Nhiều dữ liệu chỉ hiển thị mỗi mã, người dùng có hiểu được không
8. Hiển thị lỗi trung nhau vừa thông báo inline vừa ở label form. Hiển thị ở form thì làm xô lệch cả form
9. Lỗi phiên đăng nhập ngắn thế, cứ 15 phút bị thoát ra rồi????
10. Ở mobile đang lỗi là menu của layout đang luôn mở, đẩy hết nội dung xuống dưới

Nguồn gốc: [READ-S13-001](../00_READING_GUIDE.md) §11.1 = [FEAT-86](../07_items/FEAT-86_inventory_feedback_2026_12_19_rework5.md) §1 = [HANDOFF-S13-REWORK5](../07_items/00_HANDOFF-S13-REWORK5.md) §1. Ghi nhận nguyên văn, **không tự ký nghiệm thu thay khách hàng**.

### 1.2. Tính chất xác nhận, baseline và hiệu lực

| Hạng mục | Giá trị | Ghi chú |
| :--- | :--- | :--- |
| Nguồn quyết định | Chủ dự án trực tiếp 2026-12-19 (phiên chính) | **Owner-directed**; ghi nhận yêu cầu, không tự ký phê duyệt/QA |
| Loại thay đổi | **Hỗn hợp:** mục 1–4 là **đổi scope/AC** (tính năng/UI mới); mục 5–10 là **bug/refactor trong scope đã duyệt** (vẫn cần thiết kế shared/UI trước khi sửa); mục 6 tách 6a bug footer (`BUG-762`) và 6b refactor mặc định 100 + đồng bộ rule (`REFACTOR-31`) | `CONF-S13-001..004` giữ lịch sử; Rework 5 có bộ `AC-S13-005-xx` riêng cho các hạng mục này |
| Baseline kỹ thuật | Nhánh `feat/sprint-13-rework4-inventory`, HEAD `486e18f5`; Modular Monolith SME theo [ADR-S22-001](../../sprint_22_modular_monolith/05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md) 1.0; working tree có thay đổi docs PM mới tạo (không thuộc phạm vi sửa BA) | **Chưa tự chạy runtime/browser** trong phiên BA; bằng chứng code ghi `file:line` tại RAW/ANL baseline `486e18f5` |
| Phạm vi ghi đè | Bộ AC bổ sung cho Rework 5 là `AC-S13-005-01..12` tại §3; không xóa/sửa AC của `CONF-S13-004` hay CONF cũ | Các AC cũ tiếp tục là nền/hồi quy theo `AC-S13-005-12` |
| Nghiệm thu khách hàng / reviewer độc lập | **Pending** | Mọi gate chỉ ghi Owner-directed; PM/BA không tự ký thay |
| Git / dữ liệu | Không commit/push; không restart/xóa/migrate DB/container trong bước BA | Theo work order `TASK-772` |

### 1.3. Lịch sử CONF (giữ nguyên, không sửa)

| ID | Phiên bản / trạng thái | Quan hệ với `CONF-S13-005` |
| :--- | :--- | :--- |
| `CONF-S13-001` | 1.0 — lịch sử | Đối chiếu nền; không mở lại |
| `CONF-S13-002` | 2.0 — Owner-directed 2026-12-16, reviewer Pending | Lịch sử; giữ nguyên giá trị |
| `CONF-S13-003` | 1.0 — Draft/Blocked, phê duyệt Pending | **Không mở**; ngoài phạm vi Rework 5 |
| [CONF-S13-004](./04_CONF-S13-004_inventory_rework4_scope_and_ac.md) | 0.1 — Owner-directed 2026-12-18, chờ gate lịch sử | Nền 4 vai V1–V4 (§1.4) và AC vận hành Rework 4; Rework 5 bổ sung/không phá |

### 1.4. Nhóm vai & quyền liên quan

Giữ nguyên định nghĩa 4 vai tại [CONF-S13-004](./04_CONF-S13-004_inventory_rework4_scope_and_ac.md) §1.4 (V1 Quản trị hệ thống, V2 Quản trị kho, V3 Quản lý vận hành, V4 Nhân sự vận hành) và 15 permission hiệu lực của inventory (`inventory-permission.service.ts:9-25`). Các thay đổi Rework 5 **không tạo role/permission mới**; yêu cầu vai như bản đồ tại [ANL-S13-007](../02_analysis/07_ANL-S13-007_navigation_and_role_home.md) §3.2 dùng permission hiệu lực/role mapping (chờ `Q-R5-03`, `Q-R4-01/25` vẫn Pending).

- **Mục 1–2:** mọi vai V1–V4; nội dung/khối hiển thị theo permission; V4 ưu tiên nút hành động lớn/highlight.
- **Mục 3:** đọc bản đồ theo `warehouse:read`; chọn/sửa vị trí theo `warehouse:manage` (V2 và vai có quyền).
- **Mục 4:** xem lưới theo `warehouse:read`; tạo/sinh lưới, khóa/mở khóa/đặt mặc định ô theo `warehouse:manage`.
- **Mục 5–8, 10:** mọi vai dùng màn liên quan; không thay đổi permission.
- **Mục 9:** mọi người dùng đã đăng nhập (core web/module UI/mobile); không đổi permission.

---

## 2. Phạm vi Rework 5

### 2.1. Delta scope/AC & phân loại từng mục

| Mục | Yêu cầu (tóm tắt) | Loại thay đổi | Item | Owner chính | AC đề xuất | Design/kiểm chứng cần trước code |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| 1 | Tab/điều hướng phân tầng, phân nhóm rõ ràng | **Đổi scope/AC** — UI navigation/tab hierarchy | [TASK-775](../07_items/TASK-775_inventory_tabs_navigation_grouping.md) | `sdlc-ba` → `sdlc-architect` → `sdlc-developer` → `sdlc-qa` | `AC-S13-005-01` | `DES-UI-S13-003`; giữ route canonical/ID; URL state |
| 2 | Màn tổng quan bố cục theo role (quản lý ưu tiên số liệu; vận hành ưu tiên nút lớn highlight) | **Đổi scope/AC** — màn tổng quan theo vai | [TASK-776](../07_items/TASK-776_inventory_role_based_home_layout.md) | như trên | `AC-S13-005-02` | `DES-UI-S13-003`; ma trận vai V1–V4 |
| 3 | Vị trí kho trên bản đồ (Leaflet/OSM/ArcGIS), pick/tìm vị trí | **Đổi scope/AC** — tính năng mới + migration/API/UI/ADR | [TASK-777](../07_items/TASK-777_inventory_warehouse_map_location.md) | như trên + DB/API | `AC-S13-005-03` | `DES-DB/API/UI-S13-004/003`; ADR bản đồ/CSP; duyệt dependency Leaflet |
| 4 | Ô grid cấu hình khu/kệ/ô cho kho | **Đổi scope/AC** — tính năng mới trên nền zone/rack/bin | [TASK-778](../07_items/TASK-778_inventory_location_grid_config.md) | như trên + DB/API | `AC-S13-005-04` | `DES-DB/API/UI-S13-004/003`; migration additive; bulk API nếu duyệt |
| 5 | Label/giá trị chi tiết quá sát | **Bug UI trong scope** (Medium) | [BUG-761](../07_items/BUG-761_detail_label_value_spacing.md) | `sdlc-developer` → `sdlc-qa` | `AC-S13-005-05` | `DES-UI-S13-003` (chuẩn spacing) |
| 6a | Footer tất cả bảng bị che | **Bug UI/shared** (High) | [BUG-762](../07_items/BUG-762_table_footer_obscured_all_tables.md) | `sdlc-developer` → `sdlc-qa` | `AC-S13-005-06` | `DES-UI-S13-003`/ADR shared table/layout |
| 6b | Mặc định 100 bản ghi/trang + sửa rule | **Refactor/rule** (Medium) | [REFACTOR-31](../07_items/REFACTOR-31_default_page_size_100_and_rule_sync.md) | Dev shared/inventory + PM rule/docs → QA | `AC-S13-005-07` | `DES-UI/API-S13-004`; PM cập nhật `ui_ux_standards.md` |
| 7 | Chỉ hiển thị mã, thiếu tên | **Bug hiển thị** (High) | [BUG-763](../07_items/BUG-763_codes_only_display_missing_names.md) | `sdlc-developer` → `sdlc-qa` | `AC-S13-005-08` | `DES-API-S13-004` (DTO tên additive) + `DES-UI-S13-003` |
| 8 | Lỗi trùng inline + label form, xô lệch form | **Bug form/validation shared** (High) | [BUG-764](../07_items/BUG-764_duplicate_validation_error_layout_shift.md) | `sdlc-developer` → `sdlc-qa` | `AC-S13-005-09` | `DES-UI-S13-003` (shared error strategy) |
| 9 | Phiên đăng nhập ngắn, 15 phút bị thoát | **Bug phiên đăng nhập** (High) — cần policy | [BUG-765](../07_items/BUG-765_session_expires_15_minutes.md) | `sdlc-ba`/`sdlc-architect` (policy) → Dev → QA | `AC-S13-005-10` | ADR/DES session (refresh shared, sliding, rotation); xác nhận khách hàng cho tham số |
| 10 | Mobile menu layout luôn mở, đẩy nội dung xuống | **Bug layout mobile** (High) | [BUG-766](../07_items/BUG-766_mobile_layout_menu_always_open.md) | `sdlc-developer` → `sdlc-qa` | `AC-S13-005-11` | `DES-UI-S13-003` (off-canvas settings/platform) |
| Chung | Hồi quy & chất lượng toàn đợt | Kiểm chứng | `TASK-781`, `TASK-782` | `sdlc-qa`/`sdlc-pm` | `AC-S13-005-12` | Một `TR-S13-001` canonical; `REV-S13-006` |

**Ghi chú scope quan trọng:**
- Mục 1–4 **bắt buộc** qua gate `CONF-S13-005` + thiết kế `DES-*-S13-003/004`/ADR (`TASK-773`) trước code; không nhảy cóc.
- Mục 5–10 là bug/refactor nhưng vẫn cần `DES-UI-S13-003` (và ADR cho mục 9) vì chạm shared/Core/auth; không sửa lẻ từng màn.
- Mục 6 **tách rõ** bug footer bảng (`BUG-762`, sửa shared `app-table`/layout, mọi bảng) và refactor mặc định 100 + đồng bộ rule (`REFACTOR-31`); không gộp làm mất một trong hai.
- Mục 7 gồm cả sửa DTO backend (thêm tên) và UI hiển thị; mục 9 gồm backend session/refresh + shared interceptor + mobile; mục 10 gồm `settings-layout` và `platform-layout`.

### 2.2. Trong phạm vi / ngoài phạm vi

**Trong phạm vi (đề xuất):**
- Module `inventory` web responsive: điều hướng/tab, home theo vai, bản đồ kho, lưới khu/kệ/ô, spacing detail, footer bảng, mặc định 100, hiển thị mã+tên, validation, trạng thái rỗng/lỗi/loading, i18n, stable ID, mobile.
- Shared/Core: `app-table`/`app-pagination`/`app-data-view`, `sharp-input/select/textarea`, `inventory-field-error`, `confirm-summary`, layout `settings-layout`/`platform-layout`/topbar, shared `authHeaderInterceptor` + `AuthService`, backend `JwtTokenService`/`AuthService`/`SessionManager`/`RefreshTokenResponse`, mobile interceptor/auth service (theo thiết kế được duyệt).
- DB: migration Flyway mới additive cho `warehouses` (tọa độ/địa chỉ nullable) và `warehouse_bins`/`warehouse_racks` (cột lưới nullable nếu Architect chốt); **không sửa** `V12.10.0__inventory_module_schema.sql`.
- Tài liệu: `DES-*-S13-004`, `ADR-S13-008..010`, `SOL-S13-003`, `TRACE-S13-001` 0.3, `TP-S13-001`, `TR-S13-001` canonical, user guide/developer/deployment guide, cập nhật `ui_ux_standards.md` (mục 6b) do PM `TASK-782`.

**Ngoài phạm vi (đề xuất):**
- Tạo role IAM mới/mapping role V1–V4 (chờ `Q-R4-01/25`, `Q-R5-03`); đổi permission matrix/SoD.
- Mở lại item `Blocked`/cũ (`FEAT-76`, `TASK-666/679/683/685`…).
- Bản đồ 3D/indoor/GPS realtime/multi-marker; tự host tile server/geocoder (chỉ cấu hình URL); đồng bộ vị trí sang module khác.
- Xuất/nhập file lưới; kéo-thả bố cục nâng cao (P1 nếu khách hàng muốn, cần xác nhận).
- Thay đổi kiến trúc Modular Monolith, thêm dịch vụ nặng (Kafka/MongoDB/MinIO/PgBouncer/ClamAV/Vault/registry); thêm thư viện UI ngoài (chỉ Leaflet được đề xuất, chờ duyệt).
- Chuyển refresh token sang cookie HttpOnly (chỉ làm nếu Architect/khách hàng chốt), thay access token dài hạn để che lỗi refresh.
- Seed/ghi đè DB, restart/xóa container, commit/push trong bước BA.

### 2.3. Điều kiện nền chất lượng chung (áp dụng cho mọi AC-S13-005-xx)

1. **Multi-tenant & quyền:** mọi API đọc/ghi theo tenant đã xác thực (không tin tenant client), RLS fail-closed, kiểm tra kho/chi nhánh; thiếu quyền trả 403 i18n, không đổi dữ liệu; UI ẩn/disable theo permission, backend là lớp chặn cuối.
2. **API & dữ liệu:** đúng 4 khuôn mẫu [api_standards.md](../../../../.agents/rules/api_standards.md), `code` `UPPER_SNAKE_CASE`, `errors[].field/code/params` không hardcode tiếng Việt, `ResponseKey`, DTO record định kiểu (không `Map<String,Object>`); migration Flyway additive, không DDL runtime; Entity Registry `@RegisterEntity` cập nhật nếu thêm cột; không phá dữ liệu/contract cũ.
3. **Frontend:** Angular tách `.html` riêng, dùng `@shared/*`, không thêm thư viện UI ngoài; **không viết `.spec.ts`**; route-driven state (tab/filter/page/drawer/nav trên URL, F5/Back/Forward), anti-modal (drawer/split/nested route), 100% i18n `vi`/`en` parity 4 file, Zero-Emoji, stable ID ASCII kebab-case theo `ui_ux_standards.md` §8, bảng đủ filter/sort/ẩn-hiện-đổi thứ tự cột/context menu/sticky header-footer chỉ content cuộn.
4. **Hiển thị:** Desktop `1440×1000` và Mobile `390×844`, `overflow=0`, touch target `>= 40px`, safe-area, 0 `console.error`, mọi trạng thái loading/empty/error+retry, không raw key/UUID/enum thô.
5. **Kiểm thử:** backend JUnit 5 + RestAssured trên **PostgreSQL và Redis thật** có dữ liệu seeded/migrated (cấm H2/mock DB cho luồng chính); browser testing Dual-Mode thật (không unit test frontend); một `TR-S13-001` canonical duy nhất nhúng đầy đủ ảnh nghiệm thu luồng end-to-end, cập nhật version giữ lịch sử.
6. **Tài liệu & quy trình:** truy vết `RAW → ANL → BENCH → CONF → DES → Item → TR → REV`; gate ghi nguồn/baseline/người quyết định; **không tuyên bố phê duyệt thay khách hàng**; không commit/push khi chưa có chỉ thị; giữ điều cấm [AGENTS.md](../../../../AGENTS.md) (đặc biệt điều 25: không fix cứng `size=100` khi nạp dữ liệu liên module).

---

## 3. AC Delta Rework 5 (`AC-S13-005-01..12`) — Đề xuất

> Tất cả AC dưới đây là **Đề xuất của BA**, kèm điều kiện nền §2.3; chỉ có hiệu lực sau khi PM gate `TASK-774` và thiết kế `TASK-773` được chốt. Chi tiết đầy đủ (Given/When/Then, `file:line`, quy tắc `BR-R5-xx`) tại [ANL-S13-007](../02_analysis/07_ANL-S13-007_navigation_and_role_home.md), [ANL-S13-008](../02_analysis/08_ANL-S13-008_warehouse_map_and_location_grid.md), [ANL-S13-009](../02_analysis/09_ANL-S13-009_shared_ux_table_form_session_mobile.md).

### `AC-S13-005-01` — Mục 1: Điều hướng/tab phân tầng, phân nhóm (`TASK-775`)
**Given** người dùng V1–V4 có permission inventory phù hợp, **When** mở module `/apps/inventory` (và `/settings/apps/inventory/*`), **Then**: (a) điều hướng phân tầng/phân nhóm rõ ràng (5 nhóm cấp 1 + mục cấp 2 chỉ hiện khi mở nhóm; mục ngoài quyền ẩn; mục active có `aria-current`/highlight không chỉ dựa vào màu); (b) tab nội màn có cấu trúc/tầng rõ, `role=tab`/`aria-selected`, bàn phím Arrow/Home/End, ánh xạ URL (`?tab=`, `?report=`…) F5/Back/Forward khôi phục; (c) Mobile `390×844`: panel menu off-canvas mặc định **đóng**, không chiếm chỗ/không đẩy nội dung, mở bằng nút `>=40px`, chọn mục/backdrop/Esc đóng panel và điều hướng đúng, `overflow=0`; (d) Desktop `1440×1000`: không vỡ dòng thành dải nút rối, giữ route canonical 14 màn + ID canonical, 0 raw key/emoji/`console.error`, i18n parity.
**Truy vết:** `RAW-S13-003` mục 1 (`D-R5-01`, `GAP-R5-01`); `TASK-775`; `BL-R5-04`; `Q-R5-01/02`.

### `AC-S13-005-02` — Mục 2: Màn tổng quan bố cục theo vai (`TASK-776`)
**Given** mỗi vai V1–V4 có user/permission theo `CONF-S13-004` §1.4 (hoặc mapping role được duyệt) và dữ liệu overview thật, **When** đăng nhập mở `/apps/inventory` (home), **Then**: (a) V1/V2/V3 (quản lý): khối số liệu/KPI/checklist/việc cần xử lý xuất hiện **trước** nút hành động (V1 sức khỏe module/role/checklist; V2 số liệu master data + checklist + nút quản trị; V3 task/KPI ưu tiên duyệt/lệch/kiểm kê; số liệu khớp API, bấm thẻ mở danh sách đã lọc giữ `?warehouse=`); (b) V4 (vận hành): nhóm nút Nhập/Xuất/Chuyển/Kiểm kê/Tra cứu/Quét nằm trên cùng, **to và highlight** (màu primary/accent theo token, icon + nhãn, vùng chạm `>=40px` mobile, cao hơn nút `sm` hiện tại), tiếp theo “Việc của tôi”; nút không có quyền ẩn/disable + tooltip; bấm đúng drawer/danh sách; (c) DOM/thứ tự khối V4 khác V1–V3; user nhiều quyền dùng thứ tự ưu tiên đã chốt, không mất chức năng; fallback không khớp vai vẫn có task + quick + setup; (d) mọi biến thể có skeleton/empty/error+retry; không số liệu giả; 0 UUID/ISO raw/key/emoji; i18n parity; stable ID; Desktop + Mobile (`overflow=0`, touch `>=40px`); 0 `console.error`; F5/Back/Forward giữ route/query.
**Truy vết:** `RAW-S13-003` mục 2 (`D-R5-02`, `GAP-R5-02`); `TASK-776`; `BL-R5-05`; `Q-R5-03/04`; `AC-S13-004-01`.

### `AC-S13-005-03` — Mục 3: Vị trí kho trên bản đồ (`TASK-777`)
**Given** kho có/không có tọa độ và người dùng có quyền theo vai, **When** mở drawer kho (xem/tạo/sửa) và thao tác vị trí bản đồ, **Then**: (a) **dữ liệu/API:** cột nullable `latitude`/`longitude` (và `address` nếu chốt) qua migration Flyway mới additive, Entity Registry cập nhật; API đúng 4 khuôn mẫu/DTO/`ResponseKey`; lưu-đọc lại/F5 đúng; kho chưa có tọa độ vẫn hoạt động; tenant/RLS cô lập; audit before/after; backend test PostgreSQL/Redis thật (happy path + validation + 403 + cô lập tenant); (b) **chọn/tìm:** click bản đồ, kéo marker, nhập tay lat/lng, tìm theo địa điểm (không autocomplete, tôn trọng giới hạn nhà cung cấp) hoặc tọa độ cập nhật ô tọa độ; xóa vị trí hoạt động; attribution OSM hiển thị; (c) **validate/quyền:** lat/lng ngoài miền, thiếu cặp → lỗi field i18n 1 nơi, giữ dữ liệu, focus trường lỗi đầu; thiếu `warehouse:manage` không sửa được (gọi API trực tiếp 403 i18n), `warehouse:read` xem được bản đồ/trạng thái rỗng; (d) **fallback offline/CSP:** chặn tile/network vẫn nhập/lưu tọa độ được, thông báo i18n rõ, không `console.error` do app; URL tile/geocoder cấu hình được (không hardcode); CSP/deployment guide ghi rõ host cần cho phép + rủi ro tile ngoài; không offline/prefetch tile trái chính sách OSM; (e) **UI/UX:** bản đồ trong drawer, Desktop + Mobile không tràn (`overflow=0`), touch `>=40px`, trạng thái loading/rỗng/lỗi đủ, i18n parity, Zero-Emoji, stable ID `inventory-warehouse-map-*`, 0 `console.error`.
**Truy vết:** `RAW-S13-003` mục 3 (`D-R5-03`, `A-R5-04/05`, `GAP-R5-03`); `TASK-777`; `BL-R5-01/02`; `Q-R5-05/06/07`.

### `AC-S13-005-04` — Mục 4: Lưới cấu hình khu/kệ/ô (`TASK-778`)
**Given** kho có `bin_mode` phù hợp và người dùng `warehouse:manage` (ghi) hoặc `warehouse:read` (xem), **When** mở tab “Vị trí”/lưới và tạo/thao tác lưới khu/kệ/ô, **Then**: (a) **cấu hình:** nhập khu/kệ/số tầng-ô/mẫu mã → xem trước đúng số lượng + mã + cảnh báo trùng; lưu thành công tạo đúng `warehouse_zones`/`warehouse_racks`/`warehouse_bins` (bulk API hoặc API hiện có theo duyệt); không tạo trùng; đúng ràng buộc unique/zone-rack-thuộc-kho; vượt giới hạn → lỗi rõ, không tạo dở dang/cắt im lặng; (b) **hiển thị/tái dựng:** sau lưu/F5/Back/Forward lưới đúng kệ × ô, mã + trạng thái (mặc định/khóa/hoạt động), bấm ô xem/khóa/mở khóa/đặt mặc định theo quyền (dùng API hiện có); bản ghi cũ không có tọa độ lưới vẫn hiển thị (fallback danh sách phẳng), không mất/sửa; URL giữ chế độ lưới/khu; (c) **dữ liệu/quyền:** cột lưới (nếu có) nullable additive, migration mới, Entity Registry, RLS/tenant; thiếu quyền ẩn/disable + 403 i18n; audit; backend test PostgreSQL/Redis thật (bulk thành công, trùng mã, vượt giới hạn, 403, cô lập tenant); (d) **UI/UX:** lưới cuộn trong khung (không tràn trang, `overflow=0`), touch ô/nút `>=40px`, bàn phím chọn ô, loading/empty/error/retry, lỗi field 1 nơi không xô lệch; i18n parity, Zero-Emoji, stable ID `inventory-location-grid-*`, 0 `console.error`.
**Truy vết:** `RAW-S13-003` mục 4 (`D-R5-04`, `A-R5-06`, `GAP-R5-04`); `TASK-778`; `BL-R5-03`; `Q-R5-08/09/10`; `AC-S13-004-05`.

### `AC-S13-005-05` — Mục 5: Spacing label–giá trị chi tiết (`BUG-761`)
**Given** người dùng có quyền xem mở bất kỳ màn/drawer chi tiết nào trong inventory (tối thiểu: drawer kho, SKU, chi tiết tồn kho, thẻ kho, chuyển kho, kiểm kê, audit, kỳ, lô), **When** xem ở Desktop `1440×1000` và Mobile `390×844`, **Then**: (a) label và value tách biệt rõ theo chuẩn spacing chung (không còn `gap-0.5`/`label:` 1 dấu cách), nhất quán giữa các màn; (b) không tràn ngang/chồng chữ trên mobile (`overflow=0`), giá trị dài wrap/tooltip, rỗng hiển thị `—`; (c) không ảnh hưởng dữ liệu/quyền/API; (d) 0 key i18n thô, 0 emoji, 0 `console.error`; ảnh chứng minh Desktop + Mobile trong TR canonical.
**Truy vết:** `RAW-S13-003` mục 5 (`D-R5-05`, `GAP-R5-05`); `BUG-761`; `BL-R5-09`; `Q-R5-11`.

### `AC-S13-005-06` — Mục 6a: Footer bảng luôn hiển thị, không bị che (`BUG-762`)
**Given** bộ dữ liệu đủ dài để cuộn (nhiều hơn 1 trang) trên các màn đại diện nhóm bảng (inventory list, inventory audit, module-admin, tenant-list, sample-record-list, document-template/list platform liên quan), **When** xem ở Desktop `1440×1000` và Mobile `390×844`, cuộn nội dung, đổi cỡ trang/trang, **Then**: (a) footer phân trang + tổng số hiển thị đầy đủ, không bị che khuất/cắt/nằm ngoài viewport ở mọi vị trí cuộn; (b) chỉ vùng dữ liệu cuộn, header cố định (sticky), footer cố định; (c) mobile `overflow=0`, touch `>=40px`, safe-area; (d) không mất chức năng context menu/ẩn cột/đổi thứ tự cột; (e) ảnh chụp trước–sau trong TR canonical cho từng nhóm màn, 0 `console.error`.
**Truy vết:** `RAW-S13-003` mục 6 (`D-R5-06`, `GAP-R5-06`); `BUG-762`; `BL-R5-06`; `Q-R5-13`.

### `AC-S13-005-07` — Mục 6b: Mặc định 100 bản ghi/trang & đồng bộ rule (`REFACTOR-31`)
**Given** màn danh sách có nhiều hơn 100 bản ghi (seed test), **When** người dùng mở màn lần đầu ở Desktop và Mobile, **Then**: (a) mặc định yêu cầu/hiển thị `size=100` (trang 1) trên toàn bộ màn dùng bảng shared (inventory list/audit + các màn shared/core/mobile được liệt kê), đổi được sang 20/50/200 (hoặc bộ đã chốt); (b) backend phân trang đúng `items/page/size/total_items/total_pages`, chuyển trang đủ dữ liệu, API vẫn nhận `size` tường minh và không phá điều 25 (không fix cứng service); (c) URL/F5/Back giữ cỡ trang và trang; (d) rule [ui_ux_standards.md](../../../../.agents/rules/ui_ux_standards.md) + tài liệu Sprint được PM cập nhật đồng bộ (ghi trong REV); (e) backend test PostgreSQL/Redis thật + browser test Desktop/Mobile đạt, 0 `console.error`.
**Truy vết:** `RAW-S13-003` mục 6 (`D-R5-07`, `A-R5-07`, `GAP-R5-06`); `REFACTOR-31`; `TASK-782`; `BL-R5-07`; `Q-R5-12/13`.

### `AC-S13-005-08` — Mục 7: Hiển thị mã + tên, không chỉ mã (`BUG-763`)
**Given** dữ liệu seed có tên + mã cho kho, khu/kệ/ô, SKU, lô, nhân viên và dữ liệu có bản ghi tên rỗng, **When** xem các màn inventory (tồn kho, serial, aging, XNT, thẻ kho, chứng từ nhập/xuất/chuyển/kiểm kê, discrepancy, gợi ý, drawer kho dòng bin, home gần đây, context menu, detail, picker), **Then**: (a) mọi tham chiếu hiển thị tên kèm mã theo format thống nhất, không chỉ mã; (b) bản ghi tên rỗng fallback mã rõ ràng, không UUID/enum thô; (c) DTO/API additive có kiểm chứng backend PostgreSQL/Redis thật (happy path, fallback rỗng, cô lập tenant, không N+1); (d) Desktop + Mobile hiển thị đủ, không tràn cột (`overflow=0`, tooltip khi cần), i18n parity, 0 emoji, 0 `console.error`.
**Truy vết:** `RAW-S13-003` mục 7 (`D-R5-08`, `A-R5-08`, `GAP-R5-07`); `BUG-763`; `BL-R5-03/08`; `Q-R5-14`.

### `AC-S13-005-09` — Mục 8: Một lỗi một nơi, không xô lệch form (`BUG-764`)
**Given** người dùng mở form/drawer có validation (tối thiểu drawer tạo/sửa kho, SKU, vị trí; các drawer khác rà cùng pattern), **When** kích hoạt lỗi field (thiếu mã, trùng mã server, `base_uom` không hợp lệ, tọa độ sai) và lỗi không gắn trường (nếu có), **Then**: (a) mỗi lỗi chỉ xuất hiện **một lần** đúng nơi (field → inline dưới field; global → vùng lỗi form) — không đồng thời inline + form error + toast; (b) khi lỗi xuất hiện/biến mất, chiều cao/vị trí các field trong form **không thay đổi** (đo trước/sau, ảnh chứng minh), không xô lệch; (c) không có `id` trùng trong DOM; `aria-invalid`/`aria-describedby` đúng; focus trường lỗi đầu; dữ liệu nhập còn nguyên; (d) mọi message qua i18n parity, Zero-Emoji, 0 `console.error`; (e) áp dụng shared cho toàn bộ drawer inventory + các form shared; kiểm Desktop + Mobile.
**Truy vết:** `RAW-S13-003` mục 8 (`D-R5-09`, `A-R5-09`, `GAP-R5-08`); `BUG-764`; `BL-R5-09`.

### `AC-S13-005-10` — Mục 9: Phiên đăng nhập không bị thoát sau 15 phút (`BUG-765`)
**Given** người dùng đã đăng nhập ở core web/module inventory (và mobile nếu trong phạm vi), access token hết hạn sau thời hạn ngắn (15 phút hoặc cấu hình test), **When** người dùng tiếp tục thao tác (mọi request API), **Then**: (a) request 401 được refresh tự động **một lần** qua shared interceptor và request gốc retry thành công — không chuyển về `/login?expired=true`, không mất dữ liệu đang nhập; nhiều request đồng thời chỉ refresh 1 lần; (b) refresh token còn hiệu lực + phiên hoạt động → Redis sliding gia hạn đúng chính sách được chốt; refresh hết hạn/thu hồi/reuse → xóa phiên sạch, chuyển login 1 lần với thông báo i18n, không vòng lặp; (c) nếu áp dụng xoay vòng, client lưu refresh token mới và refresh lần sau thành công; (d) mobile cập nhật token signal đúng sau refresh; (e) test backend PostgreSQL/Redis thật (TTL/sliding/rotation/reuse/logout) + browser test end-to-end core web + inventory (và mobile nếu thuộc phạm vi), 0 `console.error`; (f) chính sách phiên (giá trị TTL/sliding/absolute) được ghi trong DES + hướng dẫn, có xác nhận người quyết định.
**Truy vết:** `RAW-S13-003` mục 9 (`D-R5-10`, `A-R5-10`, `GAP-R5-09`); `BUG-765`; `BL-R5-10`; `Q-R5-15`; **các phần cần xác nhận tại §4.1**.

### `AC-S13-005-11` — Mục 10: Mobile menu layout ẩn mặc định, off-canvas (`BUG-766`)
**Given** người dùng mở ứng dụng web ở Mobile `390×844` (và Desktop `1440×1000` để đối chiếu) trên layout settings (có `navRail`) và platform layout, **When** vào trang bất kỳ, **Then**: (a) ở mobile, menu điều hướng **ẩn hoàn toàn mặc định**, nội dung chính bắt đầu ngay trong viewport, không bị đẩy xuống bởi `<aside>`; `overflow=0`, 0 `console.error`; (b) bấm nút menu mở off-canvas drawer đúng menu section (không mở nhầm drawer tài khoản/apps), đóng bằng chọn mục/Esc/overlay, focus trap, touch `>=40px`, trạng thái đồng bộ URL (`?nav=1` hoặc tương đương) qua F5/Back/Forward; (c) desktop `>= lg` sidebar hiển thị bình thường; (d) áp dụng nhất quán settings + platform layout, không xung đột mobile-nav-drawer/topbar/inventory nav; (e) ảnh chứng minh mobile trước–sau + desktop regression trong TR canonical; i18n parity, Zero-Emoji, stable ID.
**Truy vết:** `RAW-S13-003` mục 10 (`D-R5-11`, `A-R5-11`, `GAP-R5-10`); `BUG-766`; `BL-R5-11`; `Q-R5-16`; liên hệ `AC-S13-005-01`.

### `AC-S13-005-12` — Hồi quy & kiểm chứng toàn đợt
**Given** toàn bộ thay đổi mục 1–10 đã triển khai, **When** QA chạy luồng end-to-end theo vai V1–V4 trên Desktop `1440×1000` và Mobile `390×844`, **Then**: (a) luồng nghiệp vụ inventory end-to-end vẫn đạt, không hồi quy AC cũ; (b) 0 `console.error`, 0 key i18n thô, 4 file `vi`/`en` parity, Zero-Emoji, không inline template, stable ID duy nhất, không `.spec.ts`; (c) backend test JUnit 5 + RestAssured trên PostgreSQL/Redis thật (không H2/mock DB); (d) ảnh nghiệm thu đầy đủ trong **một** `TR-S13-001` canonical (tăng version, không tách ảnh), có bằng chứng từng mục 1–10; (e) tài liệu user/developer/deployment cập nhật ở `TASK-782`; (f) không còn bug `Critical`/`High` mở.
**Truy vết:** `RAW-S13-003` §2–§3 (`D-R5-12`); `AGENTS.md`; `TP-S13-001`; `TR-S13-001`; `TASK-781/782`.

---

## 4. Đề xuất cần khách hàng / Architect xác nhận (chưa chốt)

### 4.1. Chính sách phiên đăng nhập (`Q-R5-15`) — **cần xác nhận khách hàng + Architect**

- **Hiện trạng nguyên nhân:** access token 15 phút (giữ theo `A-R5-10`), module UI dùng shared `authHeaderInterceptor` xóa phiên khi 401 thay vì refresh; Redis session TTL cố định 7 ngày không sliding; refresh chỉ trả access token, không xoay vòng.
- **Đề xuất BA (giá trị tham khảo, không phải quyết định):**

| Tham số | Đề xuất BA | Phương án thay thế / lưu ý | Trạng thái |
| :--- | :--- | :--- | :--- |
| Access token TTL | Giữ **15 phút** | 30 phút nếu silent refresh ổn định | Chờ chốt |
| Refresh token / session sliding (idle) | **8 giờ** hoặc **12 giờ** tùy ca làm việc | Theo ca 8h hoặc 12h; người dùng chọn | Chờ xác nhận khách hàng |
| Absolute max | **7 ngày** (hoặc **30 ngày** nếu có “ghi nhớ đăng nhập”) | 7 ngày bảo mật cao hơn; 30 ngày tiện hơn | Chờ xác nhận khách hàng |
| Xoay vòng refresh token + reuse detection | **Có** | Cần mở rộng `RefreshTokenResponse` (additive) + `SessionManager` Redis | Chờ Architect thiết kế |
| Cấu hình theo tenant | Có thể (policy/config) | Nếu không, cố định theo hệ thống | Chờ chốt |
| Lưu refresh token | Giữ localStorage hiện hành (đợt này) | Cookie HttpOnly an toàn hơn nhưng đổi scope/luồng CSRF | Chờ Architect chốt |
| Phạm vi mobile Ionic | Cập nhật `tokenSignal` sau refresh + kiểm chứng | Theo `A-R5-01`, xác nhận có làm trong đợt này | Chờ chốt |

- **Bắt buộc trong mọi phương án:** giữ access token ngắn hạn; không đưa token vào URL/log; không kéo dài access token để che lỗi refresh; silent refresh single-flight ở shared cho core web + module UI; retry đúng 1 lần; không redirect loop; logout thu hồi session; test PostgreSQL/Redis thật.

### 4.2. Bản đồ kho (`Q-R5-05`, `Q-R5-06`, `Q-R5-07`) — **cần Architect quyết**

- **Lựa chọn đề xuất:** **Leaflet** (bundle trong `/modules/inventory/main.js`, không CDN) + **OSM raster tile** mặc định + tìm kiếm bằng **Nominatim** chỉ khi người dùng bấm (không autocomplete, ≤1 req/s, cache, attribution) hoặc nhập tay tọa độ; URL tile/geocoder **cấu hình được** để đổi ArcGIS/tự host.
- **Rủi ro cần Architect chốt & ghi tài liệu:**
  1. Phụ thuộc ngoài: tile/geocoder OSM/Nominatim có giới hạn sử dụng, không bảo đảm SLA; **không** được offline/prefetch/scrape tile (chính sách OSM) → phải fallback nhập tay tọa độ khi mất mạng; nếu khách hàng cần ngoài chính sách phải đổi nhà cung cấp/tự host (ngoài scope mặc định).
  2. **CSP:** hiện nginx chưa đặt CSP; nếu bổ sung phải cho phép `img-src` host tile + `connect-src` host geocoder; cần quyết định có thêm CSP đợt này hay chỉ ghi hướng dẫn triển khai; cân nhắc proxy same-origin.
  3. **Dependency/bundle:** duyệt thêm `leaflet` vào `package.json`/build module; kiểm tra CSS/marker icon asset trong bundle và shadow DOM/custom element; kích thước bundle; cập nhật rule “hạn chế thư viện thứ 3” nếu cần.
  4. **Cấu hình:** cơ chế cấu hình URL tile/geocoder (env/`@ConfigProperty`/cấu hình runtime) — không hardcode.
  5. **Dữ liệu/API:** cột nullable `latitude`/`longitude` (+ `address` tùy chọn) — migration Flyway mới additive, CHECK miền, `ResponseKey`, audit, RLS/tenant; endpoint mở rộng warehouse hoặc `PATCH /warehouses/{id}/location` theo 4 khuôn mẫu.
  6. **Fallback/offline UI:** vẫn hiển thị mục bản đồ, báo lỗi tile i18n rõ, không chặn lưu (chờ `Q-R5-07`).

### 4.3. Lưới khu/kệ/ô (`Q-R5-08`, `Q-R5-09`, `Q-R5-10`) — **cần Architect quyết**

- **Nền tảng:** dùng đúng `warehouse_zones` → `warehouse_racks` → `warehouse_bins` hiện có; không tạo entity/khái niệm vị trí song song; giữ API/unique/audit hiện có; thống nhất `createZone` (hiện query params, `CreateZoneRequest` chưa dùng) khi triển khai.
- **Cơ chế lưu dự kiến (đề xuất):**
  1. Lưu lâu dài bố cục lưới bằng cột **nullable additive** (đề xuất `grid_row`, `grid_col`, `grid_level` hoặc tương đương) trên `warehouse_bins`/`warehouse_racks` qua migration Flyway mới, Entity Registry cập nhật; bản ghi cũ `NULL` fallback danh sách phẳng. Phương án thay thế: lưu JSON trong zone (không khuyến nghị bằng cột tường minh).
  2. Sinh hàng loạt: **ưu tiên API bulk** (idempotency, transaction, validate toàn bộ, giới hạn số lượng rõ, kết quả từng phần/lỗi field) hoặc dùng API hiện có theo lô nhỏ kèm cảnh báo không rollback — Architect chọn trong `DES-API-S13-004`.
  3. Không xóa cứng bản ghi đang có tồn; thao tác khóa/mở khóa/mặc định dùng API hiện có; audit đầy đủ; không sinh UUID client cho entity; giữ `is_default/is_frozen/is_active`.

### 4.4. Mặc định 100 bản ghi/trang & phạm vi “tất cả bảng” (`Q-R5-12`, `Q-R5-13`)

- **Đề xuất:** UI mặc định `size=100`, lựa chọn `[20,50,100,200]`, mọi bảng shared/core/mobile; UI luôn gửi `size=100` tường minh; backend giữ `DEFAULT_PAGE_SIZE=20` và `MAX_PAGE_SIZE=200` để không phá client cũ (Architect/PM chốt có đổi backend default hay không); **không** fix cứng `size=100` trong service (AGENTS.md điều 25); đổi rộng nhiều module ngoài inventory theo phạm vi PM xác nhận; PM cập nhật `ui_ux_standards.md` §7.1 và tài liệu liên quan.

### 4.5. Các điểm khác cần chốt (tóm tắt)

| Mã | Nội dung cần chốt | Đề xuất BA | Chủ quyết |
| :--- | :--- | :--- | :--- |
| `Q-R5-01/02` | Cấu trúc nav/tab 5 nhóm; phạm vi Core settings menu/manifest 10 vs 14 màn | Giữ 5 nhóm, bổ sung cấp 2 + tab nội màn 2 tầng; không mở item Core nếu PM không cấp scope | PM/Chủ dự án + Architect |
| `Q-R5-03/04` | Mapping vai V1–V4 ↔ permission; ưu tiên khi nhiều vai; V1 vs V2 | Ưu tiên V4 → V3 → V2 → V1 theo permission; fallback data+tasks; V1/V2 khác thứ tự khối | Chủ dự án + Architect (chờ `Q-R4-01/25`) |
| `Q-R5-11` | Chuẩn spacing detail & shared helper | Class/utility thống nhất trong plugin/shared; giữ mật độ 12px; giá trị cụ thể do `DES-UI-S13-003` chốt | Architect |
| `Q-R5-14` | Danh sách field hiển thị tên kèm mã; gộp 1 ô hay 2 dòng | Gộp `mã - tên` trong cùng ô (dòng phụ/tooltip) để giữ số cột/mobile | Architect + khách hàng |
| `Q-R5-16` | Menu mobile route-driven `?nav=1` hay state local; gộp hamburger topbar | Dùng off-canvas route-driven `?nav=1` như `inventory-nav`; `platform-layout` có nút riêng | Architect |

---

## 5. Giả định, rủi ro & phụ thuộc

**Giả định (đề xuất, cần xác nhận):**
- `A-R5-01..12` tại [RAW-S13-003](../01_raw_notes/03_RAW-S13-003_inventory_feedback_2026_12_19.md) §1.3 được chấp nhận: phạm vi inventory + shared/Core liên quan; mục 1–4 đổi scope/AC, mục 5–10 bug/refactor; giữ định nghĩa V1–V4; Leaflet + OSM mặc định; tọa độ nullable; nền zone/rack/bin; 100 là mặc định UI; giữ access token ngắn hạn; mục 10 là settings/platform layout; không mở lại item Blocked; ID canonical được giữ.
- Không có thay đổi permission/role mới trong đợt này; seed QA dùng permission hiện hành hoặc mapping được chốt.
- Không có yêu cầu dữ liệu production/backfill (chỉ migration nullable).

**Rủi ro & phụ thuộc:**
- **Cao:** phụ thuộc dịch vụ ngoài OSM/Nominatim (SLA/chính sách/CSP/offline) → cần fallback + cấu hình provider; phê duyệt dependency Leaflet và bundle.
- **Cao:** thay đổi interceptor/session ảnh hưởng toàn bộ đăng nhập web/module/mobile → phải thiết kế kỹ, test rotation/reuse/sliding, tránh logout oan/redirect loop.
- **Cao:** sửa shared layout/table/validation ảnh hưởng nhiều màn Core ngoài inventory → phải rà đủ màn và chụp ảnh hồi quy; chuỗi chiều cao layout dễ hồi quy mobile.
- **Trung bình:** `createZone` không đồng nhất query/body; bulk API giới hạn/transaction; khối lượng bin lớn; migration additive cần kiểm tra Flyway baseline.
- **Trung bình:** rule `ui_ux_standards.md` và code từng bảng mặc định 20 → phải đồng bộ tất cả và cập nhật tài liệu, tránh bỏ sót module/mobile.
- **Trung bình:** `service worker`/cache hoặc CSP chưa có → cần xác minh tải tile thật khi QA; chưa có bằng chứng runtime trong bước BA.

---

## 6. Câu hỏi mở (`Q-R5-01..16`)

| Mã | Câu hỏi | Mục | Đề xuất BA (chưa chốt) | Chủ quyết | AC/Design liên quan |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `Q-R5-01` | Cấu trúc phân tầng điều hướng (nhóm ngang/dropdown/sidebar 2 cấp); có giữ 5 nhóm hiện hành? | 1 | Giữ 5 nhóm + cấp 2 + tab nội màn 2 tầng; tránh 14 nút phẳng | PM/Chủ dự án + Architect | `AC-S13-005-01`; `DES-UI-S13-003` |
| `Q-R5-02` | Có đưa 4 màn nội bộ `home/lots/policy/audit` vào manifest Core children hay chỉ phân nhóm trong nav plugin? | 1 | Giữ trong plugin; không mở item Core nếu PM không cấp scope | PM | `AC-S13-005-01` |
| `Q-R5-03` | Mapping vai V1–V4 ↔ permission IAM; ưu tiên khi nhiều vai? | 2 | Ưu tiên V4 → V3 → V2 → V1 theo permission; fallback data+tasks | Chủ dự án + Architect | `AC-S13-005-02` |
| `Q-R5-04` | V1 và V2 có cần bố cục khác hẳn hay cùng khung data-first khác thứ tự khối? | 2 | Cùng khung data-first, khác thứ tự khối | Architect/khách hàng | `AC-S13-005-02` |
| `Q-R5-05` | Chọn thư viện bản đồ nào (Leaflet + OSM); có duyệt dependency `leaflet` bundle same-origin? | 3 | Leaflet (BSD-2-Clause) + OSM tile, cấu hình URL | Architect | `AC-S13-005-03` |
| `Q-R5-06` | Tìm vị trí bằng Nominatim công khai (1 req/s, không autocomplete), nhập tọa độ, tự host; có lưu `address`? | 3 | Nhập tọa độ + nút tìm kiếm 1 request; `address` tùy chọn | Architect + khách hàng | `AC-S13-005-03` |
| `Q-R5-07` | Bản đồ offline: chỉ báo lỗi tile + ô nhập tọa độ hay ẩn cả mục bản đồ? | 3 | Vẫn hiển thị mục bản đồ, báo lỗi rõ, không chặn lưu | Architect/khách hàng | `AC-S13-005-03` |
| `Q-R5-08` | Lưới 2 chiều (kệ × ô/tầng) trong khu hay 3 chiều; mẫu mã ô? | 4 | Lưới 2 chiều theo khu; mẫu mã cấu hình, xem trước | Architect + khách hàng | `AC-S13-005-04` |
| `Q-R5-09` | Lưới chỉ sinh mới hay sửa/xóa/đổi vị trí; có lưu vị trí lưới (row/col/level) sau F5? | 4 | Sinh mới + xem lưới + cột lưới nullable additive; không xóa dữ liệu cũ | Architect | `AC-S13-005-04` |
| `Q-R5-10` | Giới hạn thao tác lưới; cần API bulk riêng hay dùng API hiện có? | 4 | API bulk idempotent có giới hạn rõ; nếu không duyệt dùng API hiện có theo lô nhỏ + báo lỗi từng phần | Architect | `AC-S13-005-04` |
| `Q-R5-11` | Chuẩn spacing detail (px) và có được thêm utility/component shared? | 5 | Utility/class thống nhất; giữ 12px | Architect | `AC-S13-005-05` |
| `Q-R5-12` | Có đổi backend default `size=20` thành `100`; có áp dụng mobile Ionic? | 6 | Giữ backend default 20, UI gửi `size=100`; áp dụng mọi bảng web; mobile xác nhận | Architect + khách hàng | `AC-S13-005-07` |
| `Q-R5-13` | Phạm vi “tất cả các bảng” gồm module nào ngoài inventory; áp dụng default 100 tất cả? | 6 | Sửa shared table/pagination tự áp dụng; QA kiểm tối thiểu inventory + settings/modules + platform/tenants + sample-records + 1–2 module khác | PM + Architect | `AC-S13-005-06/07` |
| `Q-R5-14` | Danh sách field bắt buộc hiển thị tên kèm mã; gộp 1 ô hay 2 dòng? | 7 | Gộp `mã - tên` trong cùng ô (dòng phụ/tooltip) giữ số cột/mobile | Architect + khách hàng | `AC-S13-005-08` |
| `Q-R5-15` | Policy phiên: refresh/sliding idle, absolute max, xoay vòng/reuse detection, cấu hình theo tenant? | 9 | Access 15m; sliding idle 8–12h; absolute 7–30 ngày; có xoay vòng/reuse; chờ chốt | Khách hàng + Architect | `AC-S13-005-10`; ADR session |
| `Q-R5-16` | Menu mobile dùng route-driven `?nav=1` hay `app-mobile-nav-drawer` state local; gộp hamburger topbar? | 10 | `app-drawer` off-canvas + `?nav=1`; hamburger topbar; platform có nút riêng | Architect | `AC-S13-005-11` |

---

## 7. Confirmation Checklist & nguồn xác nhận

| Hạng mục | Trạng thái | Người/nguồn | Ghi chú |
| :--- | :--- | :--- | :--- |
| Nguồn yêu cầu 10 mục | Đã ghi nhận **Owner-directed 2026-12-19** | Chủ dự án (phiên chính) qua READ-S13-001 §11.1 / FEAT-86 / HANDOFF | Chưa phải chữ ký nghiệm thu khách hàng |
| BA artifacts 00–04 (Rework 5) | Draft 0.1 hoàn tất: RAW-S13-003, ANL-S13-007/008/009, BENCH-S13-003, CONF-S13-005 | `sdlc-ba` (`TASK-772`) | Chờ PM gate `TASK-774` |
| PM gate CONF/DES (`TASK-774`) | **Pending** | `sdlc-pm` | Chưa đạt |
| Thiết kế Architect (`TASK-773`) | **Pending** | `sdlc-architect` | `SOL-S13-003`, `ADR-S13-008..010`, `DES-*-S13-003/004`, `TRACE-S13-001` 0.3 |
| Khách hàng xác nhận scope/AC | **Pending** | Khách hàng/Chủ dự án | BA/PM không tự ký thay; các mục §4 chưa chốt |
| Reviewer độc lập | **Pending** | — | Không tự ký |
| Triển khai/QA (`TASK-779..782`) | Chưa bắt đầu | Dev/QA/PM | Chỉ sau gate CONF + DES |

**Truy vết tổng:** `RAW-S13-003` → `ANL-S13-007` (mục 1–2), `ANL-S13-008` (mục 3–4), `ANL-S13-009` (mục 5–10) → `BENCH-S13-003` (`BL-R5-01..12`) → `CONF-S13-005` (`AC-S13-005-01..12`) → `TASK-773` (DES/ADR) → `TASK-779/780` (Dev) → `TASK-781` (TP/TR canonical) → `TASK-782` (guides/rules/REV-S13-006).

**Bàn giao PM:** bộ tài liệu này là đầu vào cho gate `TASK-774`; các câu hỏi cần khách hàng/Architect chốt tại §4/§6; phần chưa kiểm chứng: runtime/browser, tải tile/geocoder thực tế, CSP, hiệu năng 100 bản ghi, hành vi session trên trình duyệt/thiết bị thật (sẽ do Architect thiết kế và QA kiểm chứng sau).

---

## 8. PM Gate `TASK-774` (phần CONF) — 2026-12-19

| Trường | Giá trị |
| :--- | :--- |
| Quyết định gate | **Accepted — Owner-directed (2026-12-19)** cho bộ `RAW-S13-003`, `BENCH-S13-003`, `ANL-S13-007..009`, `CONF-S13-005` (`AC-S13-005-01..12`) |
| Người quyết định / nguồn | `sdlc-pm` theo yêu cầu trực tiếp người dùng 2026-12-19 (**Owner-directed**); **khách hàng/reviewer độc lập Pending** — không tự ký thay |
| Kiểm tra | `check-docs.mjs docs/sprints/sprint_13_plugin_inventory` → 0 lỗi (195 markdown files); 10 mục đều có nguồn nguyên văn + phân loại + AC + item; baseline `486e18f5` |

**Quyết định PM cho các câu hỏi mở §4/§6** (chi tiết tại [HANDOFF-S13-REWORK5-ARCH](../07_items/00_HANDOFF-S13-REWORK5-ARCH.md) §2):
- `Q-R5-01/02`: giữ 5 nhóm + cấp 2 + tab nội màn 2 tầng trong plugin/shared; không mở contract manifest Core mới.
- `Q-R5-03/04`: dùng permission 4 vai `CONF-S13-004` §1.4; ưu tiên V4 operator-like → quản lý; V1/V2/V3 cùng khung data-first khác thứ tự khối.
- `Q-R5-05/06/07`: duyệt Leaflet 1.9.x bundle same-origin + OSM tile + Nominatim tìm kiếm thủ công (không autocomplete) + nhập tọa độ; cấu hình URL; fallback offline bắt buộc; CSP/network ghi deployment guide.
- `Q-R5-08/09/10`: dùng `warehouse_zones`/`warehouse_racks`/`warehouse_bins`; cột lưới nullable additive qua migration mới; API bulk idempotent có giới hạn; dữ liệu cũ fallback danh sách phẳng.
- `Q-R5-11`: chuẩn spacing dùng chung, density 12px.
- `Q-R5-12/13`: UI mặc định `size=100` (`[20,50,100,200]`), gửi tường minh; backend giữ default 20 (không fix cứng service); PM cập nhật `ui_ux_standards.md` + AGENTS.
- `Q-R5-14`: hiển thị mã + tên cùng ô/cột, fallback mã; DTO additive khi thiếu tên.
- `Q-R5-15`: policy mặc định Owner-directed — access 15 phút; sliding idle 8 giờ; absolute 7 ngày; xoay vòng refresh + reuse detection; refresh single-flight cho core web + module UI/shared + mobile; sửa gốc shared `authHeaderInterceptor`/`ApiService`.
- `Q-R5-16`: mobile menu off-canvas route-driven (`?nav=1`); settings + platform layout; desktop giữ nguyên.

**Điều kiện chuyển Architect (`TASK-773`)**: đạt — work order [HANDOFF-S13-REWORK5-ARCH](../07_items/00_HANDOFF-S13-REWORK5-ARCH.md) 0.1 Issued. Gate DES vẫn Pending tại `TASK-774` phần 2; chỉ code sau gate DES.


---

## 9. PM Gate `TASK-774` (phần DES) — 2026-12-19

| Trường | Giá trị |
| :--- | :--- |
| Quyết định gate | **Accepted — Owner-directed (2026-12-19)** cho bộ `SOL-S13-003`, `ADR-S13-008..010`, `DES-ARCH/DB/API/UI-S13-003/004`, `TRACE-S13-001` 0.3 → **Design Ready for Dev** |
| Kiểm tra PM | `check-docs` 0 lỗi (204 files); 12/12 AC-S13-005 có thiết kế + truy vết + cách QA; migration duy nhất `V12.13.0` nullable additive; API đúng 4 khuôn mẫu/DTO/`ResponseKey`/tenant-RLS; UI có stable ID/i18n/desktop+mobile; session gốc shared interceptor được xử lý; rule đã PM cập nhật |
| Chốt các điểm mở `TASK-773` §3.4 | (1) Chấp nhận ngoại lệ `leaflet` 1.9.x bundle same-origin + OSM tile + Nominatim thủ công, config runtime, fallback offline, CSP chưa bật R5 ghi deployment guide. (2) Chốt policy phiên **Owner-directed default**: access 15m / sliding idle 8h / absolute 7d / grace 15s / rotation + reuse detection (khách hàng có thể chỉnh qua cấu hình). (3) Chốt mẫu mã/limit bulk 100 kệ/2000 ô, `reserveErrorSpace=true`, giới hạn tải lưới 10.000 ô, phạm vi QA “tất cả bảng” theo ADR-010/DES-UI §11. (4) Giữ backend default `size=20`/MAX 200, UI default 100 gửi tường minh; rule `ui_ux_standards.md` + `AGENTS.md` đã cập nhật. (5) `CONF-S13-005` Owner-directed, khách hàng/reviewer độc lập Pending; không ghi `DES Approved` thay khách hàng. |
| Nghiệm thu khách hàng/reviewer độc lập | **Pending** — PM không tự ký thay |
| Bước tiếp | Work order [HANDOFF-S13-REWORK5-DEV](../07_items/00_HANDOFF-S13-REWORK5-DEV.md) 0.1 Issued → `sdlc-developer` `TASK-779` (backend) trước → `TASK-780` (web/shared/core/mobile) sau → QA `TASK-781` |

---

## 10. Addendum `CONF-S13-005` 0.2 — Phản hồi follow-up 2 ngày 2026-12-21 (Owner-directed, không đổi AC)

| Trường | Giá trị |
| :--- | :--- |
| Nguồn / người quyết định | Yêu cầu trực tiếp Chủ dự án trong phiên chính ngày 2026-12-21 (ghi nhận **Owner-directed**): mất menu layout tổng khi vào plugin kho ở cửa sổ ~840px; footer bảng bị che ở viewport thấp; bản đồ phải dùng Leaflet chọn trực tiếp trên ứng dụng, không mở OpenStreetMap; bấm thông tin trong tab chi tiết làm reload danh sách; sửa tất cả chỗ tương tự; chụp ảnh TR mới 100% |
| Phạm vi bổ sung | Bug trong scope đã duyệt: `BUG-782` (High — `settings-layout` ẩn rail/menu ở 768–1023px), `BUG-783` (High — footer bảng bị cắt ở viewport thấp), `BUG-784` (High — provider OSM/Nominatim không truy cập được + link mở OSM ngoài ứng dụng), `BUG-785` (Medium — tab/drawer chi tiết gây reload danh sách); retest hồi quy `BUG-781`. Không mở tính năng/AC mới |
| Ảnh hưởng AC | **Không đổi** `AC-S13-005-01..12`. Đặc biệt `AC-S13-005-03` (bản đồ Leaflet chọn/tìm vị trí trực tiếp trên ứng dụng) giữ nguyên; thay đổi provider mặc định OSM/Nominatim → Esri ArcGIS World Street Map + Photon chỉ là cấu hình triển khai qua `openerp.inventory.map.*`/`INVENTORY_MAP_*`, không đổi hành vi/AC; ma trận quyền V1 read-only / V2 có `warehouse:manage` giữ nguyên |
| Tài liệu liên quan | [BUG-782](../07_items/BUG-782_settings_layout_menu_missing_768_1023.md) · [BUG-783](../07_items/BUG-783_inventory_table_footer_clipped_low_viewport.md) · [BUG-784](../07_items/BUG-784_map_provider_osm_unreachable_and_external_link.md) · [BUG-785](../07_items/BUG-785_drawer_tab_interactions_reload_list.md) · [TASK-787](../07_items/TASK-787_qa_retest_layout_footer_followup2.md) · [TASK-788](../07_items/TASK-788_pm_followup2_gate_docs_commit_pr.md) · [TR-S13-001](../08_testing/01_TR-S13-001_inventory_acceptance.md) bản 8.3 (khi QA hoàn tất) |
| Nghiệm thu khách hàng / reviewer độc lập | **Pending** — PM/BA không tự ký thay; addendum chỉ ghi nhận nguồn Owner-directed |

**Bàn giao PM:** addendum này không thay thế phê duyệt khách hàng; PM kiểm gate tại `TASK-788`/`REV-S13-008` sau khi QA hoàn tất `TASK-787` và cập nhật TR canonical bản 8.3.
