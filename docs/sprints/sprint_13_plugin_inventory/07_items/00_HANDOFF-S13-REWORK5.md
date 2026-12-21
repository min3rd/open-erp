# [HANDOFF-S13-REWORK5] Work order PM → `sdlc-ba`: phân tích & xác nhận 10 yêu cầu người dùng 2026-12-19 (`RAW-S13-003`, `ANL-S13-007..009`, `BENCH-S13-003`, `CONF-S13-005`)

| Trường | Giá trị |
| :--- | :--- |
| ID / scope / phiên bản | HANDOFF-S13-REWORK5 / Sprint 13 — đợt bổ sung 2026-12-19 (Rework 5) / **0.1** |
| Trạng thái tài liệu / handoff | Draft (PM lập) / **Issued — Ready for `sdlc-ba`**; người nhận Accepted/Returned Pending |
| Ngày giao / người giao / người nhận | 2026-12-19 / `sdlc-pm` / `sdlc-ba` (`TASK-772`); kết quả báo PM (`TASK-774`) |
| Item liên quan | [TASK-772](./TASK-772_ba_feedback_rework5_conf_s13_005.md) · [TASK-775](./TASK-775_inventory_tabs_navigation_grouping.md) · [TASK-776](./TASK-776_inventory_role_based_home_layout.md) · [TASK-777](./TASK-777_inventory_warehouse_map_location.md) · [TASK-778](./TASK-778_inventory_location_grid_config.md) · [BUG-761](./BUG-761_detail_label_value_spacing.md) · [BUG-762](./BUG-762_table_footer_obscured_all_tables.md) · [REFACTOR-31](./REFACTOR-31_default_page_size_100_and_rule_sync.md) · [BUG-763](./BUG-763_codes_only_display_missing_names.md) · [BUG-764](./BUG-764_duplicate_validation_error_layout_shift.md) · [BUG-765](./BUG-765_session_expires_15_minutes.md) · [BUG-766](./BUG-766_mobile_layout_menu_always_open.md) · [FEAT-86](./FEAT-86_inventory_feedback_2026_12_19_rework5.md) |
| Nguồn quyết định | Yêu cầu trực tiếp người dùng (Chủ dự án/khách hàng) 2026-12-19 trong phiên chính — **Owner-directed**; PM phân loại & reserve ID tại [READ-S13-001](../00_READING_GUIDE.md) §5.2, §11; không tự ký nghiệm thu thay khách hàng |
| Baseline | Nhánh `feat/sprint-13-rework4-inventory`, HEAD `486e18f5` (`feat(sprint-13)!: rework inventory for 4 operational roles and UX`), working tree sạch; 4 container healthy (`openerp-web`, `openerp-backend`, `openerp-postgres-primary`, `openerp-redis`); `check-docs` nền 0 lỗi |
| Đọc trước | [AGENTS.md](../../../../AGENTS.md) · [agent_ba.md](../../../../.agents/rules/agent_ba.md) · [core_sdlc.md](../../../../.agents/rules/core_sdlc.md) · [documentation_standards.md](../../../../.agents/rules/documentation_standards.md) · [ui_ux_standards.md](../../../../.agents/rules/ui_ux_standards.md) · [READ-S13-001](../00_READING_GUIDE.md) §4, §5.1, §5.2, §10, §11 · [CONF-S13-004](../04_confirmation/04_CONF-S13-004_inventory_rework4_scope_and_ac.md) · [FEAT-85](./FEAT-85_inventory_rework4_business_roles_ux.md) |

## 1. Mục tiêu, nguyên văn & phạm vi

Người dùng (nguyên văn 2026-12-19):

1. “Tab hiển thị chưa hợp lý, cần phân tầng, phân nhóm rõ ràng”
2. “Màn tổng quan cần thay đổi layout bố cục các chức năng riêng cho từng role. Người quản lý thì ưu tiên số liệu còn các nhân viên vận hành phải ưu tiên các nút chức năng và nút chức năng phải to và highlight hơn để dễ sử dụng”
3. “Thông tin kho thêm option vị trí trên bản đồ, dùng leaflet, arcgis, open street map để hiển thị và pick vị trí hoặc tìm vị trí”
4. “Thêm ô grid để cầu hình khu/ô/kệ cho kho cho tường mình”
5. “Các màn xem thông tin chi tiết thì label và giá trị đang quá sát nhau”
6. “Tất cả các bảng đang để footer không hợp lý, tất cả đều đang bị che. và mặc định hiển thị phải là 100 record sửa rule đi, hay rule viết rồi mà không thèm làm theo”
7. “Nhiều dữ liệu chỉ hiển thị mỗi mã, người dùng có hiểu được không”
8. “Hiển thị lỗi trung nhau vừa thông báo inline vừa ở label form. Hiển thị ở form thì làm xô lệch cả form”
9. “Lỗi phiên đăng nhập ngắn thế, cứ 15 phút bị thoát ra rồi????”
10. “Ở mobile đang lỗi là menu của layout đang luôn mở, đẩy hết nội dung xuống dưới”

PM phân loại: mục 1–4 là **đổi scope/AC** (cần `CONF-S13-005` + thiết kế `DES-S13-003` trước code); mục 5–10 là **bug/refactor** trong scope đã duyệt nhưng vẫn có item riêng; mục 6 gồm cả rà/sửa rule mặc định 100 bản ghi/trang (phân biệt với cấm cứng `size=100` service: `AGENTS.md` điều 25).

## 2. Đầu ra bắt buộc (write scope của BA)

Chỉ ghi trong `docs/sprints/sprint_13_plugin_inventory/`:

| Artifact | ID/phiên bản | Nội dung |
| :--- | :--- | :--- |
| `01_raw_notes/03_RAW-S13-003_inventory_feedback_2026_12_19.md` | RAW-S13-003 0.1 | Nguyên văn 10 mục, nguồn/người/thời điểm, diễn giải/giả định/câu hỏi mở, hiện trạng code đã đọc thực tế (file/dòng), khoảng trống |
| `02_analysis/07_ANL-S13-007_navigation_and_role_home.md` | ANL-S13-007 0.1 | Mục 1–2: hierarchy tab/điều hướng; ma trận vai V1–V4 ↔ bố cục home (quản lý ưu tiên số liệu; vận hành nút lớn highlight `>=40px`), hành trình, UX, AC đề xuất |
| `02_analysis/08_ANL-S13-008_warehouse_map_and_location_grid.md` | ANL-S13-008 0.1 | Mục 3–4: bản đồ kho (Leaflet/OSM, pick/tìm kiếm, lưu tọa độ, rỗng/offline, CSP), lưới khu/ô/kệ trên nền Zone/Rack/Bin hiện có; luồng, dữ liệu, giới hạn, AC đề xuất |
| `02_analysis/09_ANL-S13-009_shared_ux_table_form_session_mobile.md` | ANL-S13-009 0.1 | Mục 5–10: xác nhận bug/refactor, nguyên nhân code cụ thể, chuẩn shared (detail spacing, table footer + default 100 + rule, code+tên, validation 1 nơi không shift, phiên/refresh, mobile menu) |
| `03_benchmarks/03_BENCH-S13-003_inventory_feedback_benchmarks.md` | BENCH-S13-003 0.1 | Đối chuẩn có nguồn (WMS/ERP bản đồ kho, lưới vị trí, role home, bảng/form/session) + bài học áp dụng |
| `04_confirmation/05_CONF-S13-005_inventory_feedback_scope_and_ac.md` | CONF-S13-005 0.1 | Scope/AC delta `AC-S13-005-01..` (mục 1–4 feature + mục 5–10 bug/regression/rule), truy vết item, ngoài phạm vi, câu hỏi mở, nguồn Owner-directed 2026-12-19; **chờ PM gate** |
| [TASK-772](./TASK-772_ba_feedback_rework5_conf_s13_005.md) | cập nhật | Trạng thái `In Review`, tóm tắt handoff, file đã tạo |

**Không** sửa: `00_READING_GUIDE.md`, item khác, code, design, rules, CONF cũ, TR/REV. Không commit/push. Không tạo sprint mới.

## 3. Manh mối hiện trạng PM đã kiểm (BA phải tự đọc lại code và xác nhận)

- Mục 1: `plugins/inventory/web/src/app/components/inventory-nav.component.ts` (5 nhóm tên `overview/catalog/documents/stock-reports/control` nhưng desktop render hàng nút phẳng, mobile accordion); `inventory-data-view.component.html` dùng `app-tab-strip` một tầng; `src/frontend/shared/components/tab-strip/`.
- Mục 2: `plugins/inventory/web/src/app/screens/inventory-home-screen.component.{ts,html}` (toolbar/picker/KPI/quick action hiện chưa khác layout theo role); permission 4 vai trong `CONF-S13-004` §1.4 / `InventoryPermissionService`.
- Mục 3: `plugins/inventory/src/main/java/.../entity/Warehouse.java` chưa có lat/lng/address; migration hợp nhất `src/backend/src/main/resources/db/migration/V12.10.0__inventory_module_schema.sql` (migration mới phải additive, không sửa file cũ; legacy `plugins/inventory/migrations/` chỉ tham khảo); drawer `inventory-warehouse-drawer.component.*`; quy ước “hạn chế tối đa thư viện thứ 3”, web bundle same-origin `/modules/inventory/main.js`.
- Mục 4: entities `WarehouseZone`, `WarehouseRack`, `WarehouseBin`; API `InventoryMasterDataResource` (`GET/POST /warehouses/{id}/zones`, `/zones/{id}/racks`, `/warehouses/{id}/bins`); `MasterDataService.createZone/createRack/createBin`; tab “Vị trí” trong `inventory-warehouse-drawer.component.html` (danh sách phẳng).
- Mục 5: nhiều drawer dùng `gap-0.5`/`gap-1` (ví dụ `inventory-warehouse-detail-info` class `gap-0.5 text-xs`; `inventory-period-drawer.component.html` `grid-cols-[9rem_1fr] gap-1`).
- Mục 6: shared `app-table` (`src/frontend/shared/components/table/table.component.html`) chỉ có `thead`/`tbody`; footer là `app-pagination` ngoài vùng cuộn (`inventory-data-view.component.html` `-footer`/`-scroll`; `plugins/inventory/web/src/styles.css` comment lịch sử); `pagination.component.ts` mặc định `size = 20`, options `[10,20,50,100]`; `settings-layout.component.html` `h-screen overflow-hidden` + `main overflow-y-auto`; rule `ui_ux_standards.md` §7.1 chỉ ghi ví dụ `20/50/100`, §7.2 cố định footer; AGENTS.md điều 25 cấm cứng `size=100` khi nạp liên module (phải phân biệt trong rule).
- Mục 7: cần rà `plugins/inventory/web/src/app/core/inventory-screen-configs.ts`, `inventory-display.util.ts`, các screen/list/drawer/picker tìm các cột chỉ có `*_code`/UUID (ví dụ `warehouse_code`, `sku_code`, `zone_code`, `rack_code`, `bin_code`, `created_by`...).
- Mục 8: `src/frontend/shared/components/sharp-input/sharp-input.component.html` có `[error]` render dưới field; inventory vừa dùng `app-inventory-field-error` (54 chỗ) vừa `[error]`; `inventory-sku-drawer.component.html` lặp `errorId` `inventory-sku-drawer-input-name-error` (2 nơi) và `base_uom` (2 nơi); `inventory-confirm-summary.component.*` nhận `[error]`; `inventory-warehouse-drawer.component.html` create/edit lỗi field dưới field, `errorText()` khối form.
- Mục 9: `src/backend/src/main/java/.../core/security/JwtTokenService.java` `expiresIn(Duration.ofMinutes(15))`; `src/backend/src/main/resources/application.properties` `smallrye.jwt.new-token.lifespan=900`; refresh token 7 ngày; `SessionManager` Redis TTL 7 ngày; `AuthService.refresh()` kiểm `sessionManager.isSessionActive` + user ACTIVE; web/mobile `auth.interceptor.ts` chỉ refresh khi 401; `auth.guard.ts`; `AuthService.setSession` (refresh token chỉ lưu khi response có `refresh_token`). BA phải xác định đúng nguyên nhân thực tế và policy đề xuất.
- Mục 10: `src/frontend/web/src/app/features/settings/settings-layout.component.html` luôn render `<aside>` rail (`@if (navRail())`) phía trên `<main>` dưới `lg` (chỉ `lg:flex-row`), `platform-layout.component.html` tương tự; topbar đã có hamburger + `app-mobile-nav-drawer` (`src/frontend/shared/components/topbar/`). Cần BA xác nhận phạm vi ảnh hưởng và AC.

## 4. Cách kiểm chứng & điều kiện hoàn thành

- Đọc code thực tế (file/dòng), không chỉ tin mô tả; ghi baseline `486e18f5`; không commit/push.
- Mỗi mục 1–10 có: nguồn nguyên văn, phân loại, hiện trạng, AC/đề xuất, item ID tương ứng, câu hỏi mở (nếu cần khách hàng/Architect chốt).
- `CONF-S13-005` nêu rõ nguồn **Owner-directed 2026-12-19**, không tự ký Approval; trạng thái Draft chờ PM gate `TASK-774`.
- Chạy `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory` và báo kết quả thực tế.

## 5. Phản hồi người nhận

| Người nhận | Ngày | Accepted/Returned | Lý do/hành động |
| :--- | :--- | :--- | :--- |
| `sdlc-ba` | — | Pending | — |
