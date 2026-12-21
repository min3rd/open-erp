# [FEAT-86] Sprint 13 — Đợt bổ sung 2026-12-19 (Rework 5): 10 yêu cầu người dùng về điều hướng, layout theo vai, bản đồ kho, lưới khu/ô/kệ & sửa lỗi UX/bảng/form/phiên/mobile

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | FEAT-86 / Feature tổng (chỉ dẫn link task/bug con, không tự Done) / Sprint 13 — `sprint_13_plugin_inventory`, đợt 2026-12-19 |
| Severity / trạng thái | **High** / **Done — Verified** (phạm vi Rework 5 — QA `TR-S13-001` 8.1 Pass: 12/12 AC-S13-005, 13/13 bug Verified — Done, 0 Critical/High/Medium mở; PM gate `REV-S13-006` Owner-directed; khách hàng/reviewer độc lập Pending) |
| Owner/agent / reviewer | `sdlc-pm` (điều phối) / `sdlc-ba`, `sdlc-architect`, `sdlc-developer`, `sdlc-qa`; nghiệm thu khách hàng/reviewer độc lập **Pending** |
| Cập nhật / input version | 2026-12-19 / [READ-S13-001](../00_READING_GUIDE.md) **2.6** §5.2, §11 · [HANDOFF-S13-REWORK5](./00_HANDOFF-S13-REWORK5.md) 0.1 · baseline `feat/sprint-13-rework4-inventory` HEAD `486e18f5` (working tree sạch) |
| depends_on / blocks / parent | depends_on: BA `TASK-772` → Architect `TASK-773` → gate `TASK-774` → Dev `TASK-779/780` → QA `TASK-781` → PM `TASK-782` · parent của `TASK-772..782`, `BUG-761..766`, `REFACTOR-31` |

## 1. Nguyên văn 10 yêu cầu người dùng (2026-12-19)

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

Nguồn: yêu cầu trực tiếp của người dùng (Chủ dự án/khách hàng) trong phiên chính 2026-12-19 — **Owner-directed**; ghi nhận nguyên văn, không tự ký nghiệm thu thay khách hàng.

## 2. Phân loại PM & item con

| Mục | Phân loại | Item | Owner chính | Ghi chú |
| :--- | :--- | :--- | :--- | :--- |
| 1 | Đổi scope/AC — UI navigation/tab hierarchy | [TASK-775](./TASK-775_inventory_tabs_navigation_grouping.md) | `sdlc-ba` → `sdlc-architect` → `sdlc-developer` → `sdlc-qa` | Cần `CONF-S13-005` + `DES-UI-S13-003` trước code |
| 2 | Đổi scope/AC — màn tổng quan theo vai | [TASK-776](./TASK-776_inventory_role_based_home_layout.md) | như trên | Quản lý ưu tiên số liệu; vận hành ưu tiên nút lớn highlight |
| 3 | Tính năng mới — bản đồ vị trí kho (Leaflet/OSM) | [TASK-777](./TASK-777_inventory_warehouse_map_location.md) | như trên + DB/API migration | Lưu lat/lng nullable; tìm kiếm/pick; fallback offline; CSP/network ghi tài liệu |
| 4 | Tính năng mới — lưới cấu hình khu/ô/kệ | [TASK-778](./TASK-778_inventory_location_grid_config.md) | như trên | Nền `warehouse_zones`/`warehouse_racks`/`warehouse_bins`; bulk API nếu cần |
| 5 | Bug UI trong scope — spacing label/value | [BUG-761](./BUG-761_detail_label_value_spacing.md) | `sdlc-developer` → `sdlc-qa` | Medium |
| 6a | Bug UI/shared — footer bảng bị che | [BUG-762](./BUG-762_table_footer_obscured_all_tables.md) | `sdlc-developer` → `sdlc-qa` | High; sửa shared `@shared`/layout, không chỉ inventory |
| 6b | Refactor/rule — mặc định 100 bản ghi/trang + sửa rule | [REFACTOR-31](./REFACTOR-31_default_page_size_100_and_rule_sync.md) | `sdlc-developer` (shared/inventory) + `sdlc-pm` (rule/docs) → `sdlc-qa` | Medium; phân biệt rõ với cấm cứng `size = 100` service (`pageThrough`) |
| 7 | Bug hiển thị — chỉ hiện mã, thiếu tên/mô tả | [BUG-763](./BUG-763_codes_only_display_missing_names.md) | `sdlc-developer` → `sdlc-qa` | High |
| 8 | Bug form/validation shared — lỗi trùng + xô lệch | [BUG-764](./BUG-764_duplicate_validation_error_layout_shift.md) | `sdlc-developer` → `sdlc-qa` | High |
| 9 | Bug phiên đăng nhập 15 phút | [BUG-765](./BUG-765_session_expires_15_minutes.md) | `sdlc-ba`/`sdlc-architect` (policy) → `sdlc-developer` → `sdlc-qa` | High; backend+web+mobile |
| 10 | Bug layout mobile menu luôn mở | [BUG-766](./BUG-766_mobile_layout_menu_always_open.md) | `sdlc-developer` → `sdlc-qa` | High; shell responsive Core/shared |

Task quy trình: [TASK-772](./TASK-772_ba_feedback_rework5_conf_s13_005.md) (BA), [TASK-773](./TASK-773_architect_rework5_design.md) (Architect), [TASK-774](./TASK-774_pm_gate_conf_des_rework5.md) (PM gate), [TASK-779](./TASK-779_dev_backend_rework5.md) (Dev backend), [TASK-780](./TASK-780_dev_web_shared_rework5.md) (Dev web/shared/core/mobile), [TASK-781](./TASK-781_qa_tr_canonical_rework5.md) (QA), [TASK-782](./TASK-782_pm_guides_rules_rev_s13_006.md) (PM docs/review).

## 3. Truy vết & trạng thái

- Scope/AC: `CONF-S13-005` (dự kiến `04_confirmation/05_CONF-S13-005_*.md`) (dự kiến `AC-S13-005-01..`).
- Thiết kế: `SOL-S13-003` (dự kiến `05_solutions/10_SOL-S13-003_*.md`), `ADR-S13-008..010`, `DES-ARCH/DB/API/UI-S13-003/004`, [TRACE-S13-001](../06_designs/01_TRACE-S13-001_ac_traceability.md) 0.3.
- QA: một `TR-S13-001` canonical (dự kiến 8.0) + `TP-S13-001` cập nhật; evidence `08_testing/evidence/rework5-2026-12-19/`.
- Review: `REV-S13-006` (PM gate DoD đợt bổ sung).
- Trạng thái từng item tại file riêng; FEAT chỉ Done khi toàn bộ item con bắt buộc Done và QA xác nhận.


## PM gate cuối — `REV-S13-006` 1.0 (2026-12-19)

- QA 8.0 Fail (13 bug `BUG-767..779`) → FIX1 2 gói Dev (12 frontend + 1 backend) → QA retest 8.1 Pass: 12 flow/183 bước = 179 Pass/0 Fail/2 Blocked/2 Not Run; AC-S13-005 **12/12 Pass**; **13/13 bug Verified — Done**; 0 bug mới (`BUG-780` không dùng).
- PM gate **PASS DoD Rework 5 (Owner-directed)**; đóng `FEAT-86`, `TASK-772..783`, `BUG-761..779`, `REFACTOR-31` đúng thực tế; khách hàng/reviewer độc lập **Pending**; chi tiết [REV-S13-006](../09_review/06_REV-S13-006_inventory_rework5_gate.md) 1.0; chưa commit/push.
