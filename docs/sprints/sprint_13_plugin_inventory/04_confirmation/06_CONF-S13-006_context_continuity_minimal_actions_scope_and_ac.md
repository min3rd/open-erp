# [CONF-S13-006] Xác Nhận Phạm Vi & Tiêu Chí Nghiệm Thu "Context Continuity & Minimal Actions" (FEAT-87) — Sprint 13

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / phạm vi | CONF-S13-006 / Xác nhận phạm vi và tiêu chí nghiệm thu (Bước 04) / Sprint 13 — `sprint_13_plugin_inventory`, follow-up 5 (2026-12-21), FEAT-87: tối giản thao tác & liên tục ngữ cảnh cho 10 module + core settings; ưu tiên `inventory` P0 |
| Trạng thái / phiên bản / cập nhật | **Draft 0.1 — Owner-directed 2026-12-21; khách hàng/reviewer độc lập Pending; chờ `sdlc-pm` gate follow-up 5** / 0.1 / 2026-12-21 |
| Owner / reviewer | `sdlc-ba` / `sdlc-pm` (gate follow-up 5); khách hàng/reviewer độc lập **Pending** — BA/PM không tự ký thay |
| Nguồn yêu cầu / người quyết định | Nguyên văn Chủ dự án phiên chính 2026-12-21 tại [HANDOFF-S13-FOLLOWUP5-BA](../07_items/00_HANDOFF-S13-FOLLOWUP5-BA.md) §1–§2; **Owner-directed**, chưa phải chữ ký nghiệm thu khách hàng |
| Đầu vào | [READ-S13-001](../00_READING_GUIDE.md) 3.5 (reservation, chỉ đọc) · [HANDOFF-S13-FOLLOWUP5-BA](../07_items/00_HANDOFF-S13-FOLLOWUP5-BA.md) 0.1 · [ANL-S13-010](../02_analysis/10_ANL-S13-010_context_continuity_minimal_actions.md) 0.1 · [CONF-S13-004](./04_CONF-S13-004_inventory_rework4_scope_and_ac.md) 0.1 §1.4 · [CONF-S13-005](./05_CONF-S13-005_inventory_feedback_scope_and_ac.md) 0.2 (lịch sử, không ghi đè) · [ANL-S13-007](../02_analysis/07_ANL-S13-007_navigation_and_role_home.md) · [ANL-S13-008](../02_analysis/08_ANL-S13-008_warehouse_map_and_location_grid.md) · [ANL-S13-009](../02_analysis/09_ANL-S13-009_shared_ux_table_form_session_mobile.md) · [BENCH-S13-003](../03_benchmarks/03_BENCH-S13-003_inventory_feedback_benchmarks.md) 0.1 · [ui_ux_standards.md](../../../../.agents/rules/ui_ux_standards.md) · [api_standards.md](../../../../.agents/rules/api_standards.md) · [core_sdlc.md](../../../../.agents/rules/core_sdlc.md) · [documentation_standards.md](../../../../.agents/rules/documentation_standards.md) · code đọc trực tiếp (chỉ đọc) baseline HEAD `bbd537719d81b50a68de4eb83bb8dd563f85c012` + working tree follow-up 3/4 |
| Đọc trước / đọc tiếp | Đọc trước: [AGENTS.md](../../../../AGENTS.md), [agent_ba.md](../../../../.agents/rules/agent_ba.md), [core_sdlc.md](../../../../.agents/rules/core_sdlc.md), [documentation_standards.md](../../../../.agents/rules/documentation_standards.md), [ui_ux_standards.md](../../../../.agents/rules/ui_ux_standards.md) §3/§7/§8, [HANDOFF-S13-FOLLOWUP5-BA](../07_items/00_HANDOFF-S13-FOLLOWUP5-BA.md), [ANL-S13-010](../02_analysis/10_ANL-S13-010_context_continuity_minimal_actions.md), [CONF-S13-005](./05_CONF-S13-005_inventory_feedback_scope_and_ac.md). Đọc tiếp (qua PM, không giao thẳng): [FEAT-87](../07_items/FEAT-87_context_continuity_minimal_actions.md); sau gate: `sdlc-architect` (SOL/DES follow-up 5) → `sdlc-developer` → `sdlc-qa` |

> **Tính chất tài liệu — đọc trước khi dùng:** Đây là **đề xuất phạm vi/AC** của BA cho FEAT-87 "Context Continuity & Minimal Actions", lập theo yêu cầu trực tiếp Chủ dự án ngày 2026-12-21 (**Owner-directed**). Tài liệu **không phải** chữ ký phê duyệt của khách hàng hay reviewer độc lập (hai bên **Pending**); **không** thay thế hay ghi đè `CONF-S13-001..005` (đặc biệt `CONF-S13-005` 0.2 giữ nguyên lịch sử); **không** đổi trạng thái item nào; **không** tuyên bố Pass/Closed/Approved; **không** tự ký thay khách hàng. Mọi mục ghi **Đề xuất** chờ PM/Chủ dự án/Architect chốt trước khi mở thiết kế và code.

---

## 1. Nguồn & tính chất xác nhận

### 1.1. Nguyên văn & diễn giải

Nguyên văn Chủ dự án (phiên chính 2026-12-21):

> *"tối ưu và các thao tác người dùng vận hành để không bị thao tsc lặp lại nhiều, ví dụ đang làm cho kho A, nhập kho, xong quay lại lại phải chọn lại kho A à? tương tự thì xử lý hết các thao tác để giúp người dùng tối giản thao tác nhất có thể"*

Diễn giải (`INT-F87-01..05` tại [ANL-S13-010](../02_analysis/10_ANL-S13-010_context_continuity_minimal_actions.md) §1.2): giữ ngữ cảnh kho làm việc xuyên màn/phiên; smart defaults an toàn trong form; lối tắt làm tiếp cùng kho; rà thao tác lặp toàn hệ thống (inventory P0, module khác P1/P2); ràng buộc URL-first/route-driven, bảo mật tenant+user, không đổi API/DB.

### 1.2. Tính chất xác nhận, baseline và lịch sử

| Hạng mục | Giá trị | Ghi chú |
| :--- | :--- | :--- |
| Nguồn quyết định | Chủ dự án trực tiếp 2026-12-21 (phiên chính) | **Owner-directed**; ghi nhận yêu cầu, không tự ký phê duyệt/QA |
| Loại thay đổi | **Đổi scope/AC (tính năng tối giản thao tác) + cải tiến UX trong scope hiện có:** P0 inventory (context continuity, smart defaults, continuous actions), P1 quick wins module khác/core settings, P2 backlog có điều kiện | `CONF-S13-001..005` giữ lịch sử; bộ AC mới `AC-S13-006-01..08`; không đổi nghiệp vụ/API/DB/permission |
| Baseline kỹ thuật | Nhánh `feat/sprint-13-rework4-inventory`, HEAD `bbd537719d81b50a68de4eb83bb8dd563f85c012`; working tree có thay đổi follow-up 3/4 (không thuộc phạm vi sửa BA); Modular Monolith SME theo [ADR-S22-001](../../sprint_22_modular_monolith/05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md) 1.0 | **Chưa chạy runtime/browser** trong phiên BA; bằng chứng code ghi `file:line` tại ANL-S13-010; số thao tác trước là đếm theo luồng code, QA đo lại thực tế |
| Quan hệ `CONF-S13-005` | **Không sửa/không ghi đè**; `CONF-S13-005` 0.2 addendum follow-up 2 giữ nguyên phạm vi Rework 5 | `CONF-S13-006` là bộ scope/AC riêng cho FEAT-87 follow-up 5 |
| Nghiệm thu khách hàng / reviewer độc lập | **Pending** | Mọi gate chỉ ghi Owner-directed; PM/BA không tự ký thay |
| Git / dữ liệu | Không commit/push; không restart/xóa/migrate DB/container trong bước BA | Theo work order `HANDOFF-S13-FOLLOWUP5-BA` |

### 1.3. Nhóm vai & quyền liên quan

Giữ nguyên 4 vai tại [CONF-S13-004](./04_CONF-S13-004_inventory_rework4_scope_and_ac.md) §1.4 (V1 Quản trị hệ thống, V2 Quản trị kho, V3 Quản lý vận hành, V4 Nhân sự vận hành) và 15 permission hiệu lực inventory (`inventory-permission.service.ts:9-25`); bổ sung người dùng platform/admin cho core settings. **Không tạo role/permission mới.**

- **V1 (Quản trị hệ thống):** xem/chính sách/audit/period; chip ngữ cảnh + giữ ngữ cảnh; quick action chỉ hiện theo quyền (`warehouse:read`, `stock:read`); không hiện tạo phiếu nếu thiếu `voucher:manage`.
- **V2 (Quản trị kho):** giữ ngữ cảnh kho; smart defaults tạo kho/SKU; quick action từ chi tiết kho (Nhập/Xuất/Kiểm kê/Xem tồn — ẩn/disable theo quyền); tạo nhiều bản ghi liên tiếp.
- **V3 (Quản lý vận hành):** giữ ngữ cảnh xuyên chứng từ/tồn/báo cáo/audit; duyệt/đối soát; nhớ kỳ báo cáo; quick actions theo quyền duyệt/tạo.
- **V4 (Nhân sự vận hành):** trọng tâm P0 — chọn kho A một lần, liên tục Nhập/Xuất/Chuyển/Kiểm kê/Tra cứu/Quét, "Tạo phiếu mới cùng kho", mobile `390×844` touch `>= 40px`.
- **User phủ định/khác tenant/không có `warehouse:read`:** không tự áp ngữ cảnh, không thấy ngữ cảnh người khác; backend vẫn là lớp chặn cuối.

---

## 2. Phạm vi FEAT-87

### 2.1. Phân loại ưu tiên & item dự kiến

| Ưu tiên | Hạng mục | AC đề xuất | Item / task dự kiến (PM xác nhận) | Ghi chú |
| :--- | :--- | :--- | :--- | :--- |
| **P0** | Liên tục ngữ cảnh kho làm việc (inventory) — nhớ A/ALL theo tenant+user, giữ xuyên màn/module/phiên/F5/Back/Forward, URL-first | `AC-S13-006-01` | [FEAT-87](../07_items/FEAT-87_context_continuity_minimal_actions.md) · task con dự kiến `TASK-796` | `sdlc-architect` thiết kế trước (`SOL/DES` follow-up 5, PM cấp ID) |
| **P0** | Tenant/user isolation, xác thực quyền kho, storage an toàn, không lưu dữ liệu nhạy cảm | `AC-S13-006-02` | FEAT-87 · `TASK-796` | Không đổi API/DB/permission; server chặn cuối |
| **P0** | URL-first, deep link `?warehouse=B` thắng bộ nhớ, F5/Back/Forward, hiển thị chip rõ, giữ stable ID | `AC-S13-006-03` | FEAT-87 · `TASK-796` | Hợp nhất với AC-01; tách để QA/Architect đo URL/ID |
| **P0** | Smart defaults form tạo mới (kho/loại phiếu/kho đích/loại-chế độ kho/UoM/chi nhánh/ngày hôm nay) | `AC-S13-006-04` | FEAT-87 · `TASK-796` | Whitelist an toàn; không sửa payload/API |
| **P0** | Tối giản thao tác liên tiếp & quick actions giữ SKU+kho (tạo tiếp cùng kho, quick action chi tiết kho, dòng tồn/SKU/lô, home/scan) | `AC-S13-006-05` | FEAT-87 · `TASK-797` | Permission-gated; form sạch; giữ list state |
| **P0** | Đo giảm thao tác, hồi quy, chất lượng toàn đợt P0 | `AC-S13-006-06` | FEAT-87 · `TASK-799` (QA) | Một `TR-S13-001` canonical; Desktop+Mobile; backend PG/Redis thật |
| **P1** | Quick wins đợt 1: `attendance`, `catalog`, `document-template`, `employee` (URL-first + nhớ mặc định an toàn) | `AC-S13-006-07` | FEAT-87 · `TASK-798` | Bắt đầu sau P0 ổn định hoặc song song theo PM |
| **P1** | Quick wins đợt 2: core settings `modules`/`sample-records`; kỳ báo cáo inventory; `organization`/`form`/`workflow` nếu Q9 duyệt | `AC-S13-006-08` | FEAT-87 · `TASK-798` | Các màn cần bổ sung URL state phải có thiết kế trước |
| **P2** | Rà các màn còn lại (`in-app-notification`, `office-webapp`), chuẩn hóa key localStorage cũ không scoped (column prefs/org/doctpl/rail), recent items/presets, mobile Ionic native nếu có, server preference | Chưa cam kết đợt này | Backlog (đề xuất PM/Chủ dự án) | Ngoài scope triển khai FEAT-87 khi chưa mở |

**Task quy trình dự kiến (ID PM đã reserve `TASK-795..800`, chưa tạo file, PM xác nhận khi phát work order):** `TASK-795` Architect thiết kế follow-up 5 (`SOL/DES` + hợp đồng lưu trữ/URL/ID/i18n); `TASK-796` Dev P0 inventory context continuity + smart defaults (`AC-01..04`); `TASK-797` Dev P0 continuous/quick actions (`AC-05`); `TASK-798` Dev P1 quick wins module/core (`AC-07..08`); `TASK-799` QA `TP/TR` canonical + kịch bản E2E (`AC-06..08`); `TASK-800` PM gate/docs/rules/guides/reading guide/`REV`/delivery. BA **không** tạo file item con và không giao việc trực tiếp cho Dev/QA.

### 2.2. Trong phạm vi / ngoài phạm vi

**Trong phạm vi (đề xuất):**
- Module `inventory` web responsive: shell/nav, 14 màn (home, warehouses, skus, lots, stock, stock-card, receipts, issues, transfers, stocktakes, reports, policy, period-locks, audit), context picker/chip, create/detail drawers, warehouse detail quick actions, row/context-menu actions, scan box, home quick actions, URL state, stable ID, i18n, mobile web `390×844`.
- Shared/Core tối thiểu cần thiết cho inventory context (nếu Architect cần): cách lấy `tenant/user` hiệu lực cho key localStorage (Core đã truyền `ModuleContext`; plugin có thể khai báo nhận context — chỉ đọc, không lộ secret), helper đọc/ghi/validate localStorage; **không** thêm thư viện UI, không đổi manifest/routing Core ngoài phạm vi được duyệt.
- Module P1: `attendance`, `catalog`, `document-template`, `employee`, core settings `modules`/`sample-records`, kỳ báo cáo inventory, `organization`/`form`/`workflow` (theo Q9). Mỗi module sửa vừa đủ theo pattern chung (URL-first + nhớ mặc định an toàn theo tenant+user).
- Kiểm chứng: QA Dual-Mode Desktop `1440×1000` + Mobile `390×844`; backend JUnit 5 + RestAssured trên PostgreSQL/Redis thật (hồi quy; **không** thêm bảng/API/migration); một `TR-S13-001` canonical tăng version; cập nhật `TP-S13-001`, user/developer/deployment guides, reading guide/REV do PM.

**Ngoài phạm vi (đề xuất):**
- Thay đổi API/DB/migration/Entity Registry/permission/role/SoD; thêm endpoint preference server; lưu ngữ cảnh vào DB; đồng bộ đa thiết bị.
- Đổi nghiệp vụ chứng từ, trạng thái, giá vốn, tồn kho, bảo mật token/session; đổi auth/logout policy.
- Mobile Ionic native cho inventory (nếu PM không cấp scope riêng); `office-webapp`/`in-app-notification` quick wins đợt này (P2); chuẩn hóa các key localStorage cũ không scoped (P2).
- Tạo role V1–V4 mới/mapping role; mở lại `FEAT-76`/item Blocked; thêm thư viện UI ngoài; viết `.spec.ts`; commit/push trong bước BA.
- Migrate/ghi đè dữ liệu người dùng cũ; thay đổi contract URL hiện có (`/apps/inventory/<screen>?warehouse=<code>`).

### 2.3. Điều kiện nền chất lượng chung (áp dụng cho mọi AC)

1. **Multi-tenant & quyền:** mọi dữ liệu/kho lấy theo tenant đã xác thực, RLS fail-closed; ngữ cảnh localStorage **không** phải nguồn phân quyền; backend kiểm tra `warehouse:read` + branch scope (`InventoryPermissionGuard.requireWarehouse`) và trả lỗi i18n; thiếu quyền không đổi dữ liệu.
2. **API & dữ liệu:** **không dự kiến thay đổi** endpoint/DTO/DB/migration; nếu phát sinh bắt buộc phải dừng, báo PM và có thiết kế/duyệt lại; giữ 4 khuôn mẫu [api_standards.md](../../../../.agents/rules/api_standards.md), `ResponseKey`, DTO định kiểu; không `Map<String,Object>`.
3. **Frontend:** Angular tách `.html` riêng; dùng `@shared/*`, không thêm thư viện UI; **không `.spec.ts`**; URL-first/route-driven state (không giữ trạng thái điều hướng thuần `signal()`); anti-modal (drawer/route); 100% i18n `vi`/`en` parity, Zero-Emoji, copy nghiệp vụ (không lộ rule kỹ thuật — liên hệ `BUG-791`), stable ID ASCII kebab-case theo `ui_ux_standards.md` §8; bảng giữ filter/sort/cột/context menu/sticky header-footer.
4. **Hiển thị:** Desktop `1440×1000` và Mobile `390×844`, `overflow=0`, touch target `>= 40px`, safe-area, 0 `console.error`, trạng thái loading/empty/error+retry, không raw key/UUID/enum thô.
5. **Kiểm thử:** backend JUnit 5 + RestAssured trên **PostgreSQL và Redis thật** có dữ liệu seeded/migrated (cấm H2/mock DB); browser testing Dual-Mode thật; một `TR-S13-001` canonical nhúng đầy đủ ảnh luồng end-to-end, cập nhật version giữ lịch sử; không tạo TR thứ hai.
6. **Tài liệu & quy trình:** truy vết `Owner/HANDOFF → ANL-S13-010 → CONF-S13-006 → SOL/DES → FEAT/TASK → TC → TR canonical → REV`; gate ghi nguồn/baseline/người quyết định; khách hàng/reviewer độc lập **Pending**; không commit/push khi chưa có chỉ thị; giữ điều cấm [AGENTS.md](../../../../AGENTS.md).

---

## 3. AC P0 (`AC-S13-006-01..06`) — Đề xuất

> Tất cả AC là **Đề xuất của BA**, kèm điều kiện nền §2.3; chỉ có hiệu lực sau PM gate follow-up 5 và thiết kế được chốt. Chi tiết hiện trạng/`file:line` tại [ANL-S13-010](../02_analysis/10_ANL-S13-010_context_continuity_minimal_actions.md).

### `AC-S13-006-01` — Liên tục ngữ cảnh kho làm việc (inventory P0)

**Given** người dùng V1–V4 có quyền inventory phù hợp (tối thiểu `inventory:warehouse:read`), kho A đang active và nằm trong phạm vi được phép, **When** người dùng chọn kho A một lần (trên Tổng quan, context bar màn danh sách, filter báo cáo/thẻ kho hoặc từ URL hợp lệ) rồi: (i) chuyển qua các màn inventory (`home`, `warehouses`, `skus`, `lots`, `stock`, `receipts`, `issues`, `transfers`, `stocktakes`, `stock-card`, `reports`, `policy`, `period-locks`, `audit`), (ii) rời module sang Core Settings/cơ cấu tổ chức/module khác rồi quay lại `/apps/inventory`, (iii) F5 và Back/Forward, (iv) đăng xuất rồi đăng nhập lại cùng tài khoản/tenant trên cùng trình duyệt, **Then**:
- (a) **Ngữ cảnh được giữ và hiển thị rõ:** A tiếp tục là "kho đang thao tác"; chip/nhãn hiển thị rõ `A - <tên kho>` (i18n, không chỉ dựa vào màu, có `aria-label`/title) trên các màn inventory; không âm thầm lọc dữ liệu theo A ở màn không có ngữ nghĩa lọc kho (`warehouses`, `skus`, `lots`, `policy`, `audit`, `period-locks` chỉ chip + đổi/xóa).
- (b) **URL-first & lọc đúng:** trên màn có lọc theo kho (`stock`, `receipts`, `issues`, `transfers`, `stocktakes`, `stock-card`, `reports`, `home`) URL phản ánh `?warehouse=A` (khi URL ban đầu không có thì hydrate bằng `replaceUrl`, không thêm history) và dữ liệu tải đúng A; không nháy dữ liệu "Tất cả kho" trước khi áp A; không gọi API dữ liệu nghiệp vụ khi chưa xác thực xong ngữ cảnh.
- (c) **Form tạo mới prefill:** mở drawer tạo nhập/xuất/chuyển/kiểm kê khi URL không có `warehouse` vẫn prefill kho A (và loại phiếu/ngày/mặc định an toàn theo `AC-S13-006-04`).
- (d) **"Tất cả kho" & quên ngữ cảnh:** chọn "Tất cả kho" lưu trạng thái ALL tường minh, không tự áp lại A khi quay lại/đổi màn; có hành động xóa/quên ngữ cảnh đã nhớ xóa cả URL param (nếu đang lọc) và key lưu trữ, đưa về mặc định.
- (e) **Không mất list state:** sau khi đóng/lưu/ghi sổ drawer quay lại danh sách giữ nguyên filter/sort/page/cột đã có; Back/Forward/F5 khôi phục đúng màn + query + drawer.
- (f) **Chất lượng:** Desktop `1440×1000` và Mobile `390×844` `overflow=0`, touch `>= 40px`, i18n parity, Zero-Emoji, 0 `console.error`; giữ stable ID picker/chip hiện có (`inventory-<prefix>-warehouse-picker`, `-warehouse-picker-option-all`, `-warehouse-context-value`, `-btn-clear-warehouse`, `inventory-home-warehouse-picker*`), ID mới theo khuôn `ui_ux_standards.md` §8.
- **Truy vết:** `HANDOFF-S13-FOLLOWUP5-BA` §2.2 A/C/E; `INT-F87-01`; `BR-F87-01/04/05/11`; `S-F87-01..05,07,08`.

### `AC-S13-006-02` — Cô lập tenant/user, xác thực quyền & an toàn lưu trữ (P0)

**Given** cùng trình duyệt có thể được dùng bởi user A1 (tenant T1), user A2 khác (tenant T1), user T2 (tenant T2), user không có `inventory:warehouse:read`, user bị giới hạn branch scope kho A, và kho A có thể bị xóa/ngưng/thu hồi quyền; **When** lưu hoặc khôi phục ngữ cảnh/mặc định, **Then**:
- (a) **Scope key:** mọi dữ liệu ngữ cảnh/mặc định lưu dưới key có `tenant_id + user_id` hiệu lực của phiên đã xác thực (không nhận từ query/body client; không dùng email/tên trong key); user khác/tenant khác **không đọc được**, không thấy chip/lọc/URL/request mang A; đổi tenant reload và dùng đúng ngữ cảnh tenant mới; impersonation dùng danh tính hiệu lực sau khi phiên xác lập.
- (b) **Xác thực trước khi áp:** không có `warehouse:read`, kho không còn tồn tại/không khả dụng/không thuộc phạm vi (branch scope bị chặn) → **không tự áp A**; xóa/đặt lại key hoặc bỏ qua, fallback "Tất cả kho"/yêu cầu chọn; không hiển thị lỗi `INV_WAREHOUSE_FORBIDDEN` do ngữ cảnh nhớ; không gửi request nghiệp vụ với A. Deep link URL có A không hợp lệ vẫn giữ hành vi hiện tại (`INV_WAREHOUSE_FORBIDDEN` + nút reset), không tự chuyển sang bộ nhớ.
- (c) **Dữ liệu tối thiểu & an toàn:** localStorage chỉ chứa whitelist (mã/vị trí an toàn như mã kho, mã ALL, enum loại phiếu/kho/chế độ, đơn vị cơ bản, kho đích, kỳ báo cáo); **cấm** lưu token, mật khẩu, PII, số lượng, giá/cost, lý do, serial, lô, số tham chiếu, dòng SKU/đơn hàng hay dữ liệu nghiệp vụ nhạy cảm; schema/version/độ dài validate khi đọc; dữ liệu hỏng/sai schema/localStorage bị chặn hoặc đầy → degrade im lặng, không `console.error`, không chặn màn, không xóa dữ liệu khác của người dùng.
- (d) **Server là lớp chặn cuối:** không nới authorization/RLS/tenant; request trực tiếp tới API với kho không có quyền vẫn bị từ chối (`403`/`404` i18n); backend test trên PostgreSQL/Redis thật không hồi quy; diff xác nhận **không** thêm/sửa API/DB/migration/permission.
- (e) **Phiên:** đăng xuất/đăng nhập lại cùng user/tenant cùng trình duyệt vẫn giữ ngữ cảnh (key tách khỏi key phiên `openerp_token`/`openerp_user`); key không bị tenant switch/impersonation của người khác đọc.
- (f) **Kịch bản kiểm chứng:** QA chạy `S-F87-03`, `S-F87-09`, `S-F87-10` với 2 user cùng tenant, 1 user tenant khác, 1 user thiếu quyền, 1 user branch-limited (nếu seed được) + rà localStorage bằng devtools/script; chụp/ghi kết quả trong `TR-S13-001` canonical.
- **Truy vết:** `HANDOFF-S13-FOLLOWUP5-BA` §2.2 A/E; `INT-F87-05`; `BR-F87-02/03/10/11`; `S-F87-03,09,10`; `Q-F87-05/07/11`.

### `AC-S13-006-03` — URL-first, deep link/Back/Forward/F5, hiển thị ngữ cảnh & stable ID (P0)

**Given** bộ nhớ đang là kho A và người dùng mở URL/deep link/Press Back-Forward, **When** URL có hoặc không có `?warehouse=`, **Then**:
- (a) **Precedence:** URL `?warehouse=B` hợp lệ **thắng** bộ nhớ A: màn hiển thị/dữ liệu theo B ngay, không nháy A, chỉ tải hiệu lực B; nếu B hợp lệ và `Q-F87-01` được chốt "cập nhật bộ nhớ" thì B trở thành ngữ cảnh nhớ; nếu B không hợp lệ/không quyền thì giữ hành vi forbidden hiện tại, **không** áp A từ bộ nhớ.
- (b) **Hydrate:** URL không có `warehouse` thì áp bộ nhớ (nếu hợp lệ) bằng `replaceUrl` (không tạo thêm history), sau đó F5/Back/Forward khôi phục đúng màn + query + drawer; Back không bị kẹt do redirect vòng; Forward áp lại đúng; không gọi API dữ liệu nghiệp vụ trước khi resolve ngữ cảnh (tránh nháy/tải 2 lần).
- (c) **URL contract:** giữ nguyên route canonical `/apps/inventory/<screen>` và param `?warehouse=<code>` (mã kho, không phải UUID; không thêm `warehouse_id` mới cho UI); không đổi tên route/alias hiện có; shared/deep link không mang token/bí mật.
- (d) **Hiển thị & đổi/xóa:** chip "Kho đang thao tác" hoặc picker tương đương hiển thị `CODE - Name`; có hành động đổi kho và quên ngữ cảnh; trạng thái chọn ALL phân biệt rõ; touch `>= 40px`, không tràn mobile.
- (e) **Stable ID/QA:** giữ nguyên toàn bộ ID hiện có của context picker/chip/home picker/context menu liên quan (không đổi sang text/class selector); ID mới (chip màn không lọc, nút quên ngữ cảnh, quick actions, nút tạo tiếp) do `DES` chốt theo khuôn `inventory-<screen|warehouse|home>-<element>[-<key>]`, duy nhất, ổn định qua F5/filter/sort/i18n/theme; không dùng ID theo index/ngẫu nhiên; cập nhật script QA tương ứng nếu thêm.
- (f) **i18n/Zero-Emoji/Console:** mọi nhãn/tooltip/aria mới qua từ điển vi/en parity, không emoji, icon SVG; 0 `console.error`; Desktop + Mobile kiểm chứng.
- **Truy vết:** `HANDOFF-S13-FOLLOWUP5-BA` §2.2 A/E; `BR-F87-01/04/05/09/11`; `S-F87-07/08`; `Q-F87-01/02`; `ui_ux_standards.md` §3/§8.

### `AC-S13-006-04` — Smart defaults form tạo mới an toàn (P0)

**Given** người dùng đã có ngữ cảnh kho A và/hoặc các lựa chọn an toàn lần trước, **When** mở form tạo mới (phiếu nhập, xuất, chuyển kho, kiểm kê; tạo kho; tạo SKU) kể cả khi URL **không** có `warehouse`, **Then**:
- (a) **Kho:** drawer tạo phiếu prefill kho A từ ngữ cảnh làm việc (không phụ thuộc URL); nếu chưa có ngữ cảnh và chỉ có đúng 1 kho được phép, có thể prefill kho đó (theo `Q-F87-04`); người dùng đổi được.
- (b) **Mặc định nghiệp vụ an toàn:** nhớ loại phiếu nhập/xuất gần nhất hợp lệ theo kind; kho đích chuyển kho gần nhất hợp lệ (khác kho nguồn, còn quyền); kiểm kê nhớ `scope_type`/`blind_count` nếu được duyệt; tạo kho nhớ `warehouse_type`/`bin_mode` và prefill chi nhánh theo kho A nếu hợp lệ; tạo SKU nhớ `base_uom` gần nhất hợp lệ. Mặc định lần đầu giữ như hiện tại (`PURCHASE_IN`/`DELIVERY_OUT`/`FULL`/`true`/`PHYSICAL`/`NONE`).
- (c) **Validate & fallback:** giá trị nhớ phải kiểm tra lại theo danh mục/quyền/trạng thái hiện tại; không hợp lệ thì bỏ qua im lặng và dùng mặc định cũ; không chặn submit, không hiện lỗi không liên quan; mọi trường luôn sửa được; lưu sau khi tạo thành công (trừ ngữ cảnh kho theo `AC-01`); người dùng đổi giá trị thì lần sau dùng giá trị mới.
- (d) **Ngày chứng từ nhất quán:** với trường ngày hiện có, mặc định hôm nay (theo ngày trình duyệt) — drawer hủy sổ `posting_at` giữ `todayIso()`; báo cáo XNT giữ mặc định đầu tháng → hôm nay hoặc theo `Q-F87-12`; nếu bổ sung trường ngày chứng từ ở form tạo mới thì mặc định hôm nay, **không** lưu ngày vào storage để tránh dùng ngày cũ.
- (e) **Không lưu dữ liệu nhạy cảm:** tuyệt đối không đưa vào localStorage số lượng, giá/cost, lý do, số tham chiếu, serial, lô, dòng SKU, ghi chú; kiểm tra key/value sau thao tác tạo thử để xác nhận.
- (f) **Không đổi API/validation:** payload gửi API giữ nguyên schema; validation/lỗi field một nơi không xô lệch; i18n parity, Zero-Emoji, stable ID, `0 console.error`; Desktop + Mobile.
- **Truy vết:** `HANDOFF-S13-FOLLOWUP5-BA` §2.2 B; `INT-F87-02`; `BR-F87-06/09/10`; `S-F87-01,02,11,12,14`; `Q-F87-03/04/12`.

### `AC-S13-006-05` — Tối giản thao tác liên tiếp & quick actions giữ SKU+kho (P0)

**Given** người dùng có quyền tương ứng (và ngữ cảnh làm việc A khi có), **When** lưu/gửi/ghi sổ phiếu, mở chi tiết kho, hoặc thao tác trên dòng tồn/SKU/lô/context menu/home/scan, **Then**:
- (a) **Tạo tiếp cùng kho:** sau khi lưu nháp/gửi/ghi sổ thành công, có hành động một chạm "Tạo phiếu mới cùng kho A"/"Tiếp tục nhập cho kho A" (nhãn i18n) mở **form tạo mới sạch** prefill kho A + loại phiếu + mặc định an toàn, không mang dòng/giá trị cũ của phiếu trước, không tạo trùng phiếu cũ; chống double-click/idempotent; chỉ hiện khi có quyền tạo loại tương ứng; dialog xác nhận bỏ dữ liệu khi đóng form bẩn vẫn hoạt động.
- (b) **Quick actions chi tiết kho:** drawer chi tiết kho có lối tắt "Nhập kho", "Xuất kho", "Kiểm kê", "Xem tồn kho" cho đúng kho đó (ẩn/disable + tooltip khi thiếu quyền; không hiện nếu không có quyền tương ứng); bấm mở đúng màn/drawer tạo với `?warehouse=<code>` + `drawer=create&kind=...` (hoặc tồn kho lọc theo kho), không qua bước chọn kho trung gian.
- (c) **Dòng tồn/SKU/lô & "Tạo mới" theo ngữ cảnh:** từ dòng tồn/SKU/lô (nút hành động/context menu) mở thẻ kho hoặc tạo phiếu giữ đúng `SKU + kho`; sửa lỗi dòng SKU "Xem thẻ kho" làm mất kho (`goStockCard(sku,'')`); dòng tồn giữ hành vi hiện có "Xem thẻ kho"/"Tạo phiếu xuất"; nếu có "Tạo phiếu nhập/Tạo mới" trong ngữ cảnh SKU/kho thì prefill đúng SKU+kho (drawer đã hỗ trợ prefill `sku`+`warehouse`).
- (d) **Home/quick/scan dùng kho đang làm:** quick action Nhập/Xuất/Chuyển/Kiểm kê/Tra cứu trên Tổng quan và scan box dùng kho A hiện hành (chip A hiển thị); kết quả quét giữ precedence đã chốt (`Q-F87-10`), không âm thầm lọc kho khác nếu người dùng chọn ALL/kho khác.
- (e) **Giữ state danh sách:** đóng/lưu drawer hoặc dùng "Tạo phiếu mới cùng kho" không làm mất filter/sort/page/cột của danh sách gốc; URL phản ánh đúng trạng thái; F5/Back/Forward đúng.
- (f) **Chất lượng & phạm vi:** không đổi nghiệp vụ/SoD/chứng từ/API; permission-gated; i18n parity, Zero-Emoji, stable ID cho mọi control mới (`inventory-warehouse-btn-quick-*`, `inventory-create-btn-create-next-*` hoặc tên do DES chốt — prefix đúng module/màn, không trùng), Desktop + Mobile `overflow=0`, touch `>= 40px`, 0 `console.error`.
- **Truy vết:** `HANDOFF-S13-FOLLOWUP5-BA` §2.2 C; `INT-F87-03`; `BR-F87-07/09/10`; `S-F87-04,05,06`; code hiện trạng ANL-S13-010 §2.4.

### `AC-S13-006-06` — Đo giảm thao tác, hồi quy & kiểm chứng toàn đợt P0 (P0)

**Given** toàn bộ P0 đã triển khai trên baseline tích hợp, **When** QA chạy kịch bản E2E `S-F87-01..12` trên Desktop `1440×1000` + Mobile `390×844` với V1–V4 + user phủ định + khác tenant + branch-limited (nếu có), **Then**:
- (a) **Đo giảm thao tác:** ghi số thực tế before/after cho từng kịch bản; đạt **tổng lần chọn kho lặp giảm ≥ 80%** so với baseline và từng kịch bản đạt cột "After" (hoặc ngoại lệ có lý do PM/Owner chấp thuận); không tăng thao tác ở luồng hiện có (không hồi quy).
- (b) **Hồi quy nghiệp vụ:** luồng inventory end-to-end Rework 4/5 + follow-up 2/4 vẫn đạt (nhập/xuất/chuyển/kiểm kê/tồn/thẻ kho/báo cáo/audit/policy/permission), không hồi quy AC cũ; không còn Critical/High mở.
- (c) **Kỹ thuật:** backend tests JUnit 5 + RestAssured trên PostgreSQL/Redis thật pass; xác nhận **không** có diff API/DB/migration/permission (nếu có phải dừng/duyệt lại); không `.spec.ts`; 0 `console.error`, không raw key/emoji, i18n parity, stable ID duy nhất; `overflow=0`, touch `>= 40px`.
- (d) **Bằng chứng:** cập nhật **một** `TR-S13-001` canonical (tăng version, giữ lịch sử) nhúng đầy đủ ảnh luồng end-to-end — có mục `0` tài khoản/dữ liệu test, baseline/môi trường, lệnh/seed; ảnh chứng minh trước/sau và các kịch bản bảo mật; evidence lưu trong `08_testing/evidence/` (không tách ảnh rời rạc khỏi TR).
- (e) **Tài liệu:** PM cập nhật user guide (kèm ảnh), developer/deployment guide (nếu có), reading guide/ID reservation, rule liên quan (nếu cần) trong `TASK-800`; BA/Dev không tự sửa guides/reading guide.
- (f) **Kết luận trung thực:** QA không ký thay PM/khách hàng; phần Not Run/Blocked ghi rõ lý do; khách hàng/reviewer độc lập vẫn **Pending**.
- **Truy vết:** `HANDOFF-S13-FOLLOWUP5-BA` §3; `BR-F87-08/10`; `S-F87-01..12`; `TP-S13-001`/`TR-S13-001`; `core_sdlc.md` §4.

---

## 4. AC P1 (`AC-S13-006-07..08`) — Đề xuất

### `AC-S13-006-07` — Quick wins P1 đợt 1: `attendance`, `catalog`, `document-template`, `employee`

**Given** 4 màn/module được chọn (ưu tiên màn đã route-driven trước; `employee` bổ sung URL sync), người dùng có quyền truy cập, **When** chọn tab/bộ lọc/kỳ an toàn rồi F5/Back/Forward, rời module rồi quay lại hoặc mở lại app khi URL không khai báo, **Then**:
- (a) **URL-first:** mọi tab/bộ lọc/sắp xếp/trang đã chọn ghi lên URL (bổ sung query param theo thiết kế cho màn còn thiếu); F5/Back/Forward khôi phục đúng; không giữ trạng thái điều hướng thuần `signal()`.
- (b) **Nhớ mặc định an toàn theo tenant+user:** khi URL không khai báo tab/bộ lọc, khôi phục giá trị an toàn hợp lệ gần nhất: `attendance` (tab hợp lệ theo quyền + kỳ/năm bảng công), `catalog` (type đã chọn + filter status/as_of/relation nếu còn hợp lệ/quyền), `document-template` (scope/module/status; prefs cột scoped nếu thuộc phạm vi), `employee` (tab + trạng thái + loại; **không** nhớ ô tìm kiếm tự do).
- (c) **An toàn & quyền:** validate lại theo quyền/danh mục hiện tại; không hợp lệ thì bỏ qua về mặc định; không lưu dữ liệu nhạy cảm; user/tenant khác không đọc được; có cách đặt lại/xóa bộ lọc như hiện có.
- (d) **Không phá vỡ:** giữ route canonical, stable ID (kể cả ID tab/filter hiện có như `employee-tab-*`, `employee-list-filter-*`, `catalog-admin-filter-*`, `doctpl-*`, `attendance-*`), context menu/sticky table, i18n parity, Zero-Emoji, Desktop+Mobile `overflow=0`, touch `>= 40px`, 0 `console.error`.
- (e) **Đo lường:** kịch bản `S-F87-13` cho từng màn đạt giảm **≥ 50%** thao tác chọn lại (mục tiêu 0 lần chọn lại khi quay lại/F5); ghi before/after trong `TR-S13-001` canonical; không thêm/sửa API/DB/migration/permission; backend suite PG/Redis thật vẫn pass.
- **Truy vết:** `HANDOFF-S13-FOLLOWUP5-BA` §2.2 D; ANL-S13-010 §3; `BR-F87-08/09/10`; `S-F87-13`; `Q-F87-09`.

### `AC-S13-006-08` — Quick wins P1 đợt 2: core settings `modules`/`sample-records`, kỳ báo cáo inventory, `organization`/`form`/`workflow` (theo `Q-F87-09`)

**Given** các màn được PM chốt trong đợt 2 (tối thiểu `/settings/modules`, `sample-records`, báo cáo inventory XNT/aging; `organization`/`form`/`workflow` chỉ làm khi có thiết kế URL state), **When** người dùng đặt bộ lọc/kỳ/tab an toàn rồi rời/quay lại/F5, **Then**:
- (a) **Nhớ mặc định an toàn:** core modules nhớ `status`/`platform` (và cỡ trang/cột nếu chốt); sample-records nhớ bộ lọc/trạng thái an toàn; báo cáo inventory nhớ `from`/`to` gần nhất hợp lệ khi URL không có (validate định dạng, `from <= to`, theo `Q-F87-12`); `organization` nhớ tab/view/chi nhánh khi đã có URL state hoạt động (`OrgListStateService` không còn no-op); `form`/`workflow` nhớ tab + status filter (và mẫu/định nghĩa gần nhất nếu duyệt) khi đã có URL query.
- (b) **URL-first & không phá QA:** URL/deep link rõ ràng thắng bộ nhớ; khi URL không khai báo mới áp bộ nhớ + ghi URL bằng `replace` nếu thiết kế yêu cầu; giữ route/ID ổn định, không đổi path hiện có, không phá script QA; F5/Back/Forward đúng.
- (c) **Bảo mật & chất lượng:** key scope tenant+user; không lưu dữ liệu nhạy cảm; validate quyền/tồn tại; user/tenant khác không đọc được; i18n parity, Zero-Emoji, Desktop+Mobile `overflow=0`, touch `>= 40px`, 0 `console.error`; không thêm/sửa API/DB/migration/permission.
- (d) **Đo lường:** kịch bản `S-F87-14` + kịch bản từng màn đạt giảm **≥ 50%** thao tác chọn lại (mục tiêu 0 khi quay lại/F5); before/after trong `TR-S13-001` canonical; phần màn chưa làm ghi rõ Not Run/lý do, không tự đánh Done.
- **Truy vết:** `HANDOFF-S13-FOLLOWUP5-BA` §2.2 D; ANL-S13-010 §3; `BR-F87-08/09/10`; `S-F87-14`; `Q-F87-09/12`.

### P2 / chưa cam kết đợt này

`in-app-notification`, `office-webapp`, chuẩn hóa các key localStorage cũ không scoped (column prefs inventory, `openerp_org_view`, doctpl prefs, `openerp_menu_collapsed`), recent items/preset nâng cao, mobile Ionic native nếu có, đồng bộ preference lên server/API/DB (cần scope + thiết kế/duyệt riêng), ngữ cảnh dùng chung xuyên module ngoài phạm vi từng module. Không tính P2 là cam kết nghiệm thu FEAT-87.

---

## 5. Tiêu chí đo giảm thao tác & kịch bản QA E2E

### 5.1. Setup QA đề xuất

- **Tài khoản:** V1, V2, V3, V4 (seed permission theo [CONF-S13-004](./04_CONF-S13-004_inventory_rework4_scope_and_ac.md) §1.4 hoặc mapping đã chốt); user B cùng tenant có `warehouse:read`; user C không có `warehouse:read`; user D bị giới hạn branch scope (nếu seed được); user tenant T2; platform/admin cho core settings.
- **Dữ liệu:** tối thiểu 2 kho A/B active (A thuộc phạm vi V4; B dùng deep link/đổi kho), SKU, tồn, lô/serial, phiếu nhập/xuất/chuyển/kiểm kê mẫu, báo cáo, employee/attendance/catalog/document-template/module sample; dùng dữ liệu seeded/migrated, **không** dùng production; ghi rõ seed/DB/Redis/tenant trong `TR-S13-001` mục `0`.
- **Thiết bị:** Desktop `1440×1000` (và `1366×768` nếu có thời gian), Mobile `390×844`; 0 `overflow=0`, touch `>= 40px`, 0 `console.error`; lưu ảnh luồng end-to-end trong TR canonical.
- **Trình tự tối thiểu mỗi kịch bản:** (1) fresh context (xóa localStorage) → đo before/after nếu cần; (2) chọn A một lần; (3) lặp luồng; (4) F5/Back/Forward; (5) rời module/quay lại; (6) đổi user/tenant; (7) deep link/revoked; (8) rà localStorage key/value; ghi số liệu thực tế vào bảng.

### 5.2. Bảng kịch bản & ngưỡng đo

| Mã | Kịch bản (tóm tắt) | Before (baseline code) | After (mục tiêu) | Ngưỡng / ghi chú |
| :--- | :--- | :--- | :--- | :--- |
| `S-F87-01` | V4: chọn A ở Tổng quan → Nhập kho → Lưu nháp → về Tổng quan → Nhập kho | 6 thao tác, 2 lần chọn kho | 5 thao tác, 1 lần chọn kho; chu kỳ sau 0 lần chọn kho | Giảm ≥ 50% selection lặp; chip A ở home + prefill drawer |
| `S-F87-02` | V4: đang A, sang Settings/module khác rồi quay lại `/apps/inventory` → Nhập kho | +3 thao tác, +2 lần chọn kho | +1 thao tác, 0 lần chọn kho | Giảm 100% selection |
| `S-F87-03` | V4: logout → login lại cùng user/tenant/trình duyệt → Nhập kho | 2 lần chọn kho | 0 lần chọn kho | Giảm 100%; key tách khỏi key phiên |
| `S-F87-04` | V4: sau lưu/ghi sổ từ chi tiết phiếu → tạo phiếu nhập tiếp cùng kho | 2 thao tác (đóng chi tiết + Tạo mới); qua Tổng quan thêm 1 selection | 1 thao tác ("Tạo phiếu mới cùng kho"), 0 selection | Giảm ≥ 50% thao tác; form sạch; list state giữ |
| `S-F87-05` | V2: từ chi tiết kho A → Nhập/Xuất/Kiểm kê/Xem tồn | 5 thao tác, 1 selection | 2 thao tác, 0 selection | Giảm ≥ 60% thao tác; đúng đích/quyền |
| `S-F87-06` | V1/V2/V4: đang A, từ dòng SKU X → thẻ kho | 2 thao tác, 1 selection | 1 thao tác, 0 selection | URL `?sku=X&warehouse=A`; SKU+kho giữ |
| `S-F87-07` | Chọn ALL → Tổng quan → Danh mục → Tồn → quay lại | Chưa có bộ nhớ | 0 lần chọn lại; A cũ không tự áp | Không hồi quy "Tất cả kho" |
| `S-F87-08` | Deep link `?warehouse=B` khi nhớ A | URL B thắng | B thắng, không nháy A; cập nhật bộ nhớ nếu `Q-F87-01` chốt | Không nháy/tải 2 lần; F5 giữ B |
| `S-F87-09` | Kho A bị thu hồi quyền/branch/xóa/ngưng khi đang nhớ | Chưa có bộ nhớ | Không tự áp A, không lỗi forbidden do bộ nhớ, không gọi API A; fallback ALL/chọn | 0 request với kho cấm; 0 `console.error` |
| `S-F87-10` | User B cùng tenant / tenant T2 đăng nhập cùng trình duyệt sau A | Chưa có bộ nhớ | Không thấy/filter A; không leak DOM/URL/request | 0 leak; key scope đúng |
| `S-F87-11` | V2 tạo 3 SKU liên tiếp cùng base UoM | 3 lần chọn UoM | 1 lần + 0 cho 2 lần sau | Giảm ≥ 60%; dữ liệu lưu đúng |
| `S-F87-12` | V2 tạo 3 kho cùng loại/chế độ/chi nhánh | 9 lần chọn (3 trường × 3) | 3 lần + 0 cho 2 lần sau; branch theo A nếu có | Giảm ≥ 60%; fallback an toàn |
| `S-F87-13` | P1: employee/attendance/catalog/document-template/core modules/sample-records — đặt tab/filter/kỳ, rời/Back/F5 | Mỗi màn 1–2 lần chọn lại/mất trạng thái | 0 lần chọn lại; URL đúng | Từng màn giảm ≥ 50%; không phá ID/route |
| `S-F87-14` | V3: báo cáo XNT/aging cùng kỳ, rời/quay lại khi URL không có from/to | Chọn lại 2 ngày | Nhớ kỳ gần nhất hợp lệ; 0 chọn | Giảm 2 selection → 0; validate ngày |

### 5.3. Tiêu chí bảo mật/không hồi quy bắt buộc đo

- Rà localStorage sau khi tạo phiếu/SKU/kho/đổi kho: chỉ có key whitelist, đúng scope `tenant+user`, không có giá trị nhạy cảm; dữ liệu hỏng/sai version/localStorage bị chặn hoặc đầy → không crash/console.error.
- Deep link sai/quyền bị từ chối: hành vi `INV_WAREHOUSE_FORBIDDEN` hiện có không đổi; yêu cầu API trực tiếp với kho không quyền vẫn 403/404.
- Không có diff API/DB/migration/permission; backend suite JUnit5+RestAssured trên PostgreSQL/Redis thật pass.
- Không có `.spec.ts`, không thêm thư viện UI, không inline template, i18n parity, Zero-Emoji, stable ID duy nhất, Desktop `1440×1000` + Mobile `390×844` đạt.

---

## 6. Bảo mật, tenant isolation & dữ liệu lưu trữ (đề xuất contract)

> Đây là ràng buộc nghiệp vụ/bảo mật cho Architect; chi tiết key/schema/helper do `DES` follow-up 5 chốt (chưa phải thiết kế).

| Hạng mục | Yêu cầu đề xuất |
| :--- | :--- |
| Danh tính dùng cho key | `tenant_id` + `user_id` hiệu lực của phiên đã xác thực (từ `ModuleContext`/phiên; không nhận từ query/body; không dùng email/tên). Ví dụ namespace `openerp.ctx.v1.<module>.<tenantId>.<userId>` hoặc hash ổn định; không chứa dữ liệu cá nhân. |
| Nội dung value | JSON whitelist có version, kích thước/độ dài giới hạn: `warehouseCode` hoặc `ALL`, enum an toàn (voucher type, warehouse type/bin mode, scope/blind, base UoM), mã kho đích, kỳ báo cáo; **không** token/PII/số lượng/giá/lý do/reference/serial/lot/dòng SKU. |
| Thời điểm ghi/đọc | Ghi ngữ cảnh khi người dùng chọn kho/ALL hợp lệ hoặc URL hợp lệ (theo `Q-F87-01`); ghi smart defaults sau khi tạo thành công; đọc khi URL không có param tương ứng; validate schema/try-catch; bỏ qua im lặng nếu lỗi. |
| Xác thực & quyền | Kiểm tra `warehouse:read` + kho tồn tại/khả dụng/trong phạm vi trước khi áp; nếu không xác định được branch scope ở client thì fallback sạch khi API nghiệp vụ trả `INV_WAREHOUSE_FORBIDDEN` (xóa key, ALL/chọn, retry tối đa 1 lần, không hiện lỗi forbidden do bộ nhớ); server vẫn là lớp chặn cuối, không nới RLS/permission. |
| Cô lập trình duyệt dùng chung | Key user/tenant tách biệt; logout không xóa key ngữ cảnh (giữ yêu cầu đăng nhập lại cùng user); đổi tenant reload và không đọc key tenant cũ; impersonation dùng danh tính hiệu lực; key người khác còn trong localStorage nhưng không đọc/không hiển thị; rà soát xóa key hỏng/rác định kỳ nếu cần. |
| URL & deep link | URL chỉ mang `warehouse=<code>` như hiện hành; không đưa token/PII vào URL/history; không lưu URL chứa dữ liệu nhạy cảm; không dùng storage để ghi đè URL rõ ràng. |
| Rủi ro localStorage | localStorage cùng origin đọc được bởi script (XSS) → chỉ lưu dữ liệu UI không nhạy cảm; không dùng làm cờ phân quyền; không thay thế server validation. |
| Ngoài scope | Đồng bộ preference lên server/API/DB, mã hóa đặc biệt, quản lý thiết bị tin cậy, thay đổi phiên/token — không làm trong FEAT-87 nếu chưa có quyết định/thiết kế riêng. |

---

## 7. Câu hỏi mở & giả định (chờ chốt)

Các câu hỏi `Q-F87-01..12` chi tiết tại [ANL-S13-010](../02_analysis/10_ANL-S13-010_context_continuity_minimal_actions.md) §9. Tóm tắt quyết định cần có trước khi mở work order Architect/Dev:

| Mã | Nội dung cần chốt | Đề xuất BA | Chủ quyết |
| :--- | :--- | :--- | :--- |
| `Q-F87-01` | URL `?warehouse=B` hợp lệ có ghi đè bộ nhớ A? | Có, B thành ngữ cảnh mới; B không hợp lệ thì giữ A | Chủ dự án + Architect |
| `Q-F87-02` | Lưu ALL tường minh + nút quên ngữ cảnh? | Có | PM + Architect |
| `Q-F87-03` | Whitelist smart defaults | Như `AC-S13-006-04` | Chủ dự án + Architect |
| `Q-F87-04` | Tự prefill khi chỉ có 1 kho khả dụng? | Có, hiển thị rõ chip | Architect |
| `Q-F87-05` | Xác thực branch scope không có sẵn phía client | Fallback sạch khi API trả forbidden, không thêm API | Architect |
| `Q-F87-06` | Màn không lọc kho chỉ chip hay có lọc? | Chỉ chip + đổi/xóa | Chủ dự án + Architect |
| `Q-F87-07` | TTL/key format/hash | Không bắt buộc TTL; validate mỗi lần; key opaque/hash | Architect |
| `Q-F87-08` | Mobile Ionic native inventory | Ngoài scope P0/P1; web responsive `390×844` | PM |
| `Q-F87-09` | Thứ tự/2 đợt P1; org/form/workflow có URL state chưa | Đợt 1 attendance/catalog/document-template/employee; đợt 2 core + báo cáo + org/form/workflow sau thiết kế | PM + Chủ dự án |
| `Q-F87-10` | Scan box ưu tiên ngữ cảnh A hay kho của mã quét | Giữ ưu tiên A, hiển thị rõ chip + hướng dẫn đổi | Chủ dự án + Architect |
| `Q-F87-11` | Impersonation/tenant switch dùng user/tenant nào | Đúng danh tính hiệu lực của phiên sau switch | Architect |
| `Q-F87-12` | Nhớ kỳ báo cáo inventory | Có ở P1, validate ngày | Chủ dự án + Architect |

**Giả định:** `A-F87-01..08` tại ANL-S13-010 §7 (không đổi API/DB/permission; localStorage scoped đủ; URL contract `?warehouse=CODE`; giữ 4 vai/permission; kho khả dụng theo quyền/tenant/branch; giữ ID hiện có; policy/audit/danh mục chỉ chip).

---

## 8. Rủi ro & phụ thuộc

- **Cao:** branch scope/revoked warehouse không biết trước ở client → phải có fallback sạch và test user branch-limited/revoked; nếu không sẽ hiện lỗi forbidden hoặc lọc sai (`R-F87-01/03`).
- **Cao:** rò dữ liệu giữa user/tenant hoặc lưu dữ liệu nhạy cảm vào localStorage (`R-F87-02/08`); bắt buộc test `S-F87-09/10` + rà key/value.
- **Trung bình:** xung đột/thứ tự với follow-up 4 (`BUG-790..793`) đang sửa header/filter/form trên nhiều màn, working tree chưa commit (`R-F87-07`); Dev follow-up 5 phải làm trên baseline tích hợp sau follow-up 4 hoặc theo thứ tự PM, QA kiểm bản tích hợp.
- **Trung bình:** phá URL/QA script/stable ID khi thêm control/chip/quick action hoặc đổi logic query (`R-F87-04/06`); giữ ID hiện có, ghi ID mới trong DES.
- **Trung bình:** P1 các màn signal-only (employee/form/workflow/org) phình scope nếu làm cùng P0 (`R-F87-12`); tách đợt + thiết kế URL state.
- **Trung bình/Thấp:** i18n parity/copy kỹ thuật/emoji/mobile overflow (`R-F87-09`); localStorage bị tắt/logout/xóa key (`R-F87-10`); scan box chéo kho (`R-F87-11`).
- **Phụ thuộc:** `sdlc-pm` gate follow-up 5 + cấp ID task/design; `sdlc-architect` thiết kế `SOL/DES` và chốt `Q-F87-01..12`; `sdlc-developer` triển khai; `sdlc-qa` kịch bản/TR canonical; `sdlc-pm` cập nhật reading guide/rules/guides/REV.

---

## 9. Confirmation Checklist & nguồn xác nhận

| Hạng mục | Trạng thái | Người/nguồn | Ghi chú |
| :--- | :--- | :--- | :--- |
| Nguồn yêu cầu | Đã ghi nhận **Owner-directed 2026-12-21** | Chủ dự án (phiên chính) qua [HANDOFF-S13-FOLLOWUP5-BA](../07_items/00_HANDOFF-S13-FOLLOWUP5-BA.md) §1–§2 | Chưa phải chữ ký nghiệm thu khách hàng |
| BA artifacts follow-up 5 | Draft 0.1: `ANL-S13-010`, `CONF-S13-006`, [FEAT-87](../07_items/FEAT-87_context_continuity_minimal_actions.md) | `sdlc-ba` | Chờ PM gate follow-up 5 |
| `CONF-S13-005` lịch sử 0.2 | **Giữ nguyên, không ghi đè** | `sdlc-ba` | `CONF-S13-006` tách riêng cho FEAT-87 |
| PM gate follow-up 5 | **Pending** | `sdlc-pm` | Chưa có work order Architect/Dev/QA |
| Thiết kế Architect (SOL/DES follow-up 5) | **Pending** | `sdlc-architect` | `Q-F87-01..12` cần chốt; ID SOL/DES do PM cấp |
| Khách hàng xác nhận scope/AC | **Pending** | Khách hàng/Chủ dự án | BA/PM không tự ký thay; `Q-F87` chưa chốt |
| Reviewer độc lập | **Pending** | — | Không tự ký |
| Triển khai/QA | Chưa bắt đầu | Dev/QA | Chỉ sau gate CONF + DES |
| `check-docs` | **Chưa chạy được trong phiên BA** (môi trường không có shell/Bash) | `sdlc-ba` | BA kiểm tra thủ công tên file/metadata ID/link của 3 file mới; PM chạy `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory docs/06_user_guides/sprint_13_inventory_user_guide.md` sau khi cập nhật reading guide/ID reservation |

**Truy vết tổng:** Owner 2026-12-21 / [HANDOFF-S13-FOLLOWUP5-BA](../07_items/00_HANDOFF-S13-FOLLOWUP5-BA.md) → [ANL-S13-010](../02_analysis/10_ANL-S13-010_context_continuity_minimal_actions.md) → `CONF-S13-006` (`AC-S13-006-01..08`) → [FEAT-87](../07_items/FEAT-87_context_continuity_minimal_actions.md) → task dự kiến `TASK-795..800` (PM xác nhận) → `SOL/DES` follow-up 5 → Dev → QA (`TP/TR-S13-001` canonical) → PM `REV`/guides.

**Bàn giao PM:** bộ 3 tài liệu BA sẵn sàng cho gate follow-up 5; PM cần chốt/ghi nhận `Q-F87-01..12` hoặc chuyển Architect; không tuyên bố Approved/Pass/QA; giữ history `CONF-S13-005`; chạy lại `check-docs` sau khi cập nhật index.
