# [ANL-S13-010] Phân Tích Hiện Trạng Thao Tác Lặp & Đề Xuất "Context Continuity & Minimal Actions" (FEAT-87)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / phạm vi | ANL-S13-010 / Phân tích yêu cầu (Bước 02) / Sprint 13 — `sprint_13_plugin_inventory`, follow-up 5 (2026-12-21), tối giản thao tác và liên tục ngữ cảnh cho 10 module + core settings; ưu tiên `inventory` P0 |
| Trạng thái / phiên bản / cập nhật | **Draft 0.1 — Owner-directed 2026-12-21, chờ `sdlc-pm` gate follow-up 5; khách hàng/reviewer độc lập Pending** / 0.1 / 2026-12-21 |
| Owner / reviewer | `sdlc-ba` / `sdlc-pm` (gate follow-up 5); khách hàng/reviewer độc lập **Pending** — BA không tự ký thay |
| Nguồn yêu cầu / người quyết định | Nguyên văn Chủ dự án trong phiên chính ngày 2026-12-21 tại [HANDOFF-S13-FOLLOWUP5-BA](../07_items/00_HANDOFF-S13-FOLLOWUP5-BA.md) §1–§2; **Owner-directed**, chưa phải chữ ký nghiệm thu khách hàng |
| Đầu vào | [READ-S13-001](../00_READING_GUIDE.md) 3.5 (reservation, chỉ đọc) · [HANDOFF-S13-FOLLOWUP5-BA](../07_items/00_HANDOFF-S13-FOLLOWUP5-BA.md) 0.1 · [FEAT-86](../07_items/FEAT-86_inventory_feedback_2026_12_19_rework5.md) (bối cảnh Rework 5) · [CONF-S13-004](../04_confirmation/04_CONF-S13-004_inventory_rework4_scope_and_ac.md) 0.1 §1.4 (4 vai V1–V4) · [CONF-S13-005](../04_confirmation/05_CONF-S13-005_inventory_feedback_scope_and_ac.md) 0.2 · [ANL-S13-007](./07_ANL-S13-007_navigation_and_role_home.md) · [ANL-S13-008](./08_ANL-S13-008_warehouse_map_and_location_grid.md) · [ANL-S13-009](./09_ANL-S13-009_shared_ux_table_form_session_mobile.md) · [BENCH-S13-003](../03_benchmarks/03_BENCH-S13-003_inventory_feedback_benchmarks.md) 0.1 · [ui_ux_standards.md](../../../../.agents/rules/ui_ux_standards.md) · [core_sdlc.md](../../../../.agents/rules/core_sdlc.md) · [documentation_standards.md](../../../../.agents/rules/documentation_standards.md) · [agent_collaboration.md](../../../../.agents/rules/agent_collaboration.md) · code đọc trực tiếp (chỉ đọc) baseline HEAD `bbd537719d81b50a68de4eb83bb8dd563f85c012` + working tree follow-up 3/4 (không sửa code) |
| Đọc trước / đọc tiếp | Đọc trước: [AGENTS.md](../../../../AGENTS.md), [agent_ba.md](../../../../.agents/rules/agent_ba.md), [core_sdlc.md](../../../../.agents/rules/core_sdlc.md), [documentation_standards.md](../../../../.agents/rules/documentation_standards.md), [ui_ux_standards.md](../../../../.agents/rules/ui_ux_standards.md) §3/§7/§8, [HANDOFF-S13-FOLLOWUP5-BA](../07_items/00_HANDOFF-S13-FOLLOWUP5-BA.md), [CONF-S13-004](../04_confirmation/04_CONF-S13-004_inventory_rework4_scope_and_ac.md) §1.4. Đọc tiếp: [CONF-S13-006](../04_confirmation/06_CONF-S13-006_context_continuity_minimal_actions_scope_and_ac.md) (scope/AC), [FEAT-87](../07_items/FEAT-87_context_continuity_minimal_actions.md) (feature tổng); sau gate PM: `sdlc-architect` (SOL/DES follow-up 5) → `sdlc-developer` → `sdlc-qa` |

> **Quy ước:** **Đã kiểm chứng** = đọc code/tài liệu cục bộ có `file:line` tại baseline nêu trên; **Chưa kiểm chứng** = chưa chạy runtime/browser/network hoặc chưa đo bằng công cụ; **Đề xuất** = phân tích/đề xuất của BA, chưa phải thiết kế chốt hay approval. Tài liệu không thay `CONF-S13-005` lịch sử, không đổi trạng thái item, không tự ký phê duyệt/QA. Đường dẫn tắt: FE inventory tại `plugins/inventory/web/src/...`, BE inventory tại `plugins/inventory/src/main/java/com/vn9melody/openerp/plugins/inventory/...`, core/shared tại `src/frontend/...`.

---

## 1. Nguồn yêu cầu & cách hiểu

### 1.1. Nguyên văn Chủ dự án (2026-12-21)

> *"tối ưu và các thao tác người dùng vận hành để không bị thao tsc lặp lại nhiều, ví dụ đang làm cho kho A, nhập kho, xong quay lại lại phải chọn lại kho A à? tương tự thì xử lý hết các thao tác để giúp người dùng tối giản thao tác nhất có thể"*

Nguồn: [HANDOFF-S13-FOLLOWUP5-BA](../07_items/00_HANDOFF-S13-FOLLOWUP5-BA.md) §1 (ghi nhận **Owner-directed 2026-12-21**; không phải chữ ký nghiệm thu khách hàng).

### 1.2. Diễn giải của BA (tách khỏi nguyên văn)

| Mã | Diễn giải | Nguồn/ghi chú |
| :--- | :--- | :--- |
| `INT-F87-01` | Người dùng đang làm việc với một kho (ví dụ kho A) thì ngữ cảnh kho đó phải được giữ khi chuyển màn trong module, rời module rồi quay lại, F5, Back/Forward, mở lại phiên/đăng nhập lại trên cùng trình duyệt | Nguyên văn "đang làm cho kho A... quay lại lại phải chọn lại kho A à?" |
| `INT-F87-02` | Các lựa chọn an toàn thường dùng trong form tạo mới (kho, loại phiếu, kho đích chuyển kho, loại/chế độ kho, đơn vị cơ bản, chi nhánh theo kho) nên được gợi ý lại theo người dùng/tenant, không bắt chọn lại | "tương tự thì xử lý hết các thao tác" |
| `INT-F87-03` | Sau khi lưu/ghi sổ cần đường đi ngắn để làm tiếp việc cùng kho (tạo phiếu mới cùng kho, mở nhanh Nhập/Xuất/Kiểm kê/Tồn kho từ chi tiết kho, mở thẻ kho/phiếu từ dòng SKU/tồn giữ SKU+kho) | "xong quay lại" + tối giản thao tác |
| `INT-F87-04` | Rà toàn hệ thống (10 module + core settings) để giảm thao tác lặp: nhớ tab/bộ lọc/kỳ an toàn, không bắt chọn lại; ưu tiên inventory P0, module khác P1/P2 | "tương tự thì xử lý hết các thao tác... tối giản thao tác nhất có thể" |
| `INT-F87-05` | Ràng buộc: URL-first/route-driven state, deep link `?warehouse=B` thắng ngữ cảnh nhớ, F5/Back/Forward đúng, stable ID/i18n/Zero-Emoji, tenant/user isolation, quyền kho, không lưu dữ liệu nhạy cảm, **không đổi API/DB** (localStorage scoped tenant+user đủ; server preference ngoài scope) | [HANDOFF-S13-FOLLOWUP5-BA](../07_items/00_HANDOFF-S13-FOLLOWUP5-BA.md) §1–§2 |

### 1.3. Phạm vi rà soát & giới hạn

- **Rà sâu:** module `inventory` (14 màn FE + shell/nav + create/detail drawers + quick actions + scan box + storage).
- **Rà nhanh:** `employee`, `attendance`, `catalog`, `document-template`, `organization`, `form`, `workflow`, `in-app-notification`, core settings/platform (`settings/modules`, `sample-records`, `roles`, platform tenant/audit/user lists, `settings-layout`). `office-webapp` chưa rà trong lượt này (đề xuất P2 theo dõi).
- **Vai:** V1–V4 theo [CONF-S13-004](../04_confirmation/04_CONF-S13-004_inventory_rework4_scope_and_ac.md) §1.4 + platform/admin (core settings).
- **Phương pháp:** đọc code tĩnh (read-only), đối chiếu trực tiếp file/line; **chưa chạy browser/runtime** nên số click/selection là đếm theo luồng code và cần QA đo lại thực tế; không sửa code/rules/guides/TR/evidence/reading guide.

---

## 2. Hiện trạng inventory (đã kiểm chứng ở mức code)

### 2.1. Luồng ngữ cảnh kho hiện tại

| Hạng mục | Hiện trạng | Bằng chứng | Khoảng trống so với FEAT-87 |
| :--- | :--- | :--- | :--- |
| Màn giữ `?warehouse=<code>` khi đổi màn nội bộ | Chỉ giữ cho 7 màn: `receipts`, `issues`, `transfers`, `stocktakes`, `stock`, `stock-card`, `reports` | `inventory-plugin-shell.component.ts:55-63` | `home`, `warehouses`, `skus`, `lots`, `policy`, `period-locks`, `audit` không giữ; đổi màn qua nav rơi mất ngữ cảnh |
| `onScreenChange` | Chỉ đọc `warehouse` từ URL hiện tại và chỉ ghi lại nếu màn đích thuộc `KEEP_WAREHOUSE_SCREENS` | `inventory-plugin-shell.component.ts:235-253` | Không đọc/ghi nhớ persistent; URL không có `warehouse` thì không có nguồn thay thế |
| Nguồn ngữ cảnh | Hoàn toàn từ query param `warehouse` trên URL; **không có** lưu trữ localStorage cho ngữ cảnh kho trong inventory | `inventory-list-screen.component.ts:243-255`; `inventory-home-screen.component.ts:101-109`; grep `localStorage` trong `plugins/inventory/web/src` chỉ thấy cột bảng + token/theme | Rời module sang Settings/module khác rồi quay lại, mở `/apps/inventory` không query, hoặc đăng nhập lại cùng trình duyệt → mất kho A |
| Thanh chọn kho (context picker) trên màn danh sách | Chỉ hiển thị trên 5 màn `WAREHOUSE_CONTEXT_SCREENS` (`receipts`, `issues`, `transfers`, `stocktakes`, `stock`) | `inventory-list-screen.component.ts:83,380`; `inventory-list-screen.component.html:12-39` | `warehouses`, `skus`, `lots`, `policy`, `audit`, `period-locks` không có chip/ngữ cảnh; `reports`/`stock-card` dùng picker trong filter bar riêng |
| Picker trên filter bar | `stock-card` và `reports` có filter `warehouse` kiểu `warehouse`; `stock` không có filter warehouse (chỉ context bar) | `inventory-screen-configs.ts:293-298,428-433,469-480` | Hai kiểu điều khiển khác nhau giữa các màn; chưa thống nhất chip "Kho đang thao tác" ở màn không lọc kho |
| Xác thực kho từ URL | `selectedWarehouse` so khớp `code` trong danh sách `listWarehouses`; nếu có mã nhưng không tìm thấy → `warehouseForbidden` → hiện `INV_WAREHOUSE_FORBIDDEN` + nút reset; `warehouseGate` chờ danh sách kho trước khi load list | `inventory-list-screen.component.ts:248-255,507-533,633-651`; `inventory-list-screen.component.html:103-109` | Hành vi deep link sai hiện tại là đúng và cần giữ; chưa có nhánh phân biệt "URL do người dùng mở" vs "ngữ cảnh khôi phục từ máy" để tránh hiện lỗi/không lọc sai |
| Xác thực kho phía server | `GET /warehouses` kiểm `@RequirePermission("inventory:warehouse:read")`, lọc theo `tenantId` + query; `requireWarehouse` kiểm tenant + branch scope và trả `INV_WAREHOUSE_FORBIDDEN`; `scopeWarehouses` lọc theo `tenantContext.branchIds()` | `InventoryMasterDataResource.java:49-66`; `MasterDataService.java:104-156`; `InventoryPermissionGuard.java:68-105` | Lưu ý: danh sách `GET /warehouses` hiện lọc tenant/q/status/branchId chứ **chưa lọc branch scope** như `scopeWarehouses`; UI không có nguồn branch scope trực tiếp → cần thiết kế cách xác thực kho khôi phục (xem `Q-F87-05`, rủi ro `R-F87-03`) |
| Deep link sang màn khác từ home/scan | Home `go()` chỉ giữ `warehouse` nếu URL hiện có; scan box ưu tiên `warehouseCode()` hiện tại trước `item.warehouse_code` | `inventory-home-screen.component.ts:400-414`; `inventory-scan-box.component.ts:172-196` | Nếu home khôi phục được A từ bộ nhớ, quick actions/scan tự có A; cần chốt precedence khi quét hàng ở kho khác (xem `Q-F87-10`) |

### 2.2. Màn hình & điểm lặp (inventory)

| Màn | Hiện trạng ngữ cảnh | Điểm cần chọn/click lặp | Bằng chứng |
| :--- | :--- | :--- | :--- |
| `home` (Tổng quan) | Picker `inventory-home-warehouse-picker` đọc `state.params()['warehouse']`; đổi kho ghi URL; `clearWarehouse` xóa param; quick actions dùng `warehouseParam()` | Vào lại home từ menu/settings/mở lại app → picker về "Tất cả kho"; phải chọn lại A; quick actions sau đó không mang A | `inventory-home-screen.component.ts:101-109,272-282,385-392,400-466`; `inventory-home-screen.component.html:20-35,69-73,235-310,323-329` |
| `warehouses` (Danh mục kho) | Không có context bar/picker; mở drawer chi tiết chỉ có tab Thông tin/Vị trí, **không có** quick action tạo phiếu/xem tồn | Muốn nhập/xuất/kiểm kê/xem tồn cho kho đang xem: đóng drawer, chuyển màn Chứng từ/Tồn, bấm Tạo mới, chọn lại kho | `inventory-screen-configs.ts:177-204`; `inventory-warehouse-drawer.component.ts` (không có `Router`/`navigate`); `.html:1-13,395` |
| `skus` | Không có context; context menu SKU "Xem thẻ kho" gọi `goStockCard(sku, '')` — bỏ kho | Xem thẻ kho từ SKU đang làm kho A phải chọn lại kho A trên `stock-card` | `inventory-list-screen.component.ts:1386-1389` |
| `lots` | Không có context; lô/serial không có lối tắt thẻ kho/tạo phiếu giữ kho trong context menu | Phải chuyển màn/nhập lại bộ lọc | `inventory-list-screen.component.ts:1394-1418` |
| `stock` (Tồn kho) | Có context bar; context menu dòng tồn có "Xem thẻ kho" giữ `sku`+`warehouse` và "Tạo phiếu xuất" giữ `sku`+`warehouse`; drawer chi tiết dòng có nút sang thẻ kho giữ `sku`+`warehouse` | Tốt trong màn; nhưng rời màn sang home/danh mục/policy/audit rồi quay lại mất A; chưa có "Tạo phiếu nhập" từ dòng tồn | `inventory-list-screen.component.ts:1419-1439,1728-1741`; `inventory-list-screen.component.html:256-273` |
| `receipts`/`issues`/`transfers`/`stocktakes` | Có context bar + picker; drawer tạo mới chỉ prefill kho nếu **URL** có `warehouse` | Đổi màn sang home/policy/audit hoặc mở lại app → chọn lại A; sau lưu/ghi sổ phải đóng chi tiết rồi bấm Tạo mới; không có nút "Tạo phiếu mới cùng kho" | `inventory-create-drawer.component.ts:152-166,431-556`; `inventory-list-screen.component.html:160-183` |
| `reports` | Picker trong filter bar; XNT mặc định `from`=đầu tháng, `to`=hôm nay khi URL chưa có | Rời module/mở lại phải chọn lại khoảng thời gian/kho; chưa nhớ kỳ báo cáo gần nhất | `inventory-screen-configs.ts:469-480`; `inventory-list-screen.component.ts:553-566` |
| `stock-card` | Picker trong filter bar; URL `warehouse` giữ khi đang ở màn | Từ SKU row bị mất kho; rời module mất context | `inventory-screen-configs.ts:428-433`; `inventory-list-screen.component.ts:1388` |
| `policy` | Là màn `InventoryPolicyScreenComponent`, có danh sách kho + link mở drawer kho; không có chip/ngữ cảnh kho; không có context bar | Khi đang làm kho A vào policy không thấy A đang là kho làm việc; từ policy mở kho không giữ ngữ cảnh cho thao tác tiếp | `inventory-policy-screen.component.ts:67-77,190-226,396-399`; `.html:162-192` |
| `audit` | Filter theo `entity_type/entity_id/actor/from/to`; không có filter/chip kho; home `openAuditRow` có gắn `warehouse` vào query nhưng audit screen không đọc | Vào audit từ home/danh mục mất ngữ cảnh A; phải quay lại và chọn A | `inventory-audit-screen.component.ts:99-106,136-140`; `inventory-home-screen.component.ts:469-481` |
| `period-locks` | Không có context; chỉ filter/ops theo quyền | Mất ngữ cảnh khi quay lại các màn tạo/xem kho | `inventory-screen-configs.ts:489-510` |

### 2.3. Form tạo mới & smart defaults hiện tại

| Form/trường | Hiện trạng | Bằng chứng | Đề xuất FEAT-87 |
| :--- | :--- | :--- | :--- |
| Kho trên form tạo phiếu | Chỉ prefill khi query URL có `warehouse`: gọi `listWarehouses({q})` tìm đúng `code`, set `warehouseId`/`warehouseCode`, gọi `onWarehouseChanged`; không có URL → trống, phải chọn | `inventory-create-drawer.component.ts:74-77,152-166` | Áp ngữ cảnh kho làm việc kể cả khi URL không có; nếu có 1 kho khả dụng duy nhất có thể prefill (chờ chốt `Q-F87-04`) |
| Loại phiếu nhập/xuất | Mỗi lần mở form đặt mặc định `PURCHASE_IN` (receipt) / `DELIVERY_OUT` (issue) theo `effect`; không nhớ lựa chọn trước | `inventory-create-drawer.component.ts:106-137` | Nhớ loại phiếu an toàn theo user+tenant+kind (whitelist enum), lưu sau khi tạo thành công |
| Chuyển kho | `toWarehouseId`/`toWarehouseCode` trống mỗi lần mở; không nhớ kho đích thường dùng | `inventory-create-drawer.component.ts:76-77,258-260,506-529` | Prefill kho nguồn từ ngữ cảnh A; nhớ kho đích gần nhất hợp lệ/khác kho nguồn, cho phép đổi |
| Kiểm kê | `scopeType='FULL'`, `blindCount=true` cố định mỗi lần mở | `inventory-create-drawer.component.ts:81-82,119-122,531-556` | Cân nhắc nhớ `scope_type`/`blind_count` an toàn (không phải dữ liệu nhạy cảm) — chờ chốt `Q-F87-03` |
| Tạo kho | `warehouseType='PHYSICAL'`, `binMode='NONE'`, `branchId=''` mỗi lần mở; form không đọc kho ngữ cảnh | `inventory-warehouse-drawer.component.ts:119-124,193-199,460-489` | Nhớ loại kho/chế độ ô; prefill chi nhánh theo kho đang làm nếu có và hợp lệ |
| Tạo SKU | `baseUomCode=''` mỗi lần mở; bắt buộc chọn đơn vị cơ bản khi lưu | `inventory-sku-drawer.component.ts:74-91,310-314,336-365` | Nhớ `base_uom` an toàn gần nhất theo user+tenant, kiểm hợp lệ danh mục UoM |
| Ngày chứng từ | Form tạo nhập/xuất/chuyển/kiểm kê hiện **không có trường ngày** (server tự ghi nhận); drawer hủy sổ có `postingAt = todayIso()`; báo cáo XNT mặc định đầu tháng → hôm nay | `inventory-create-drawer.component.ts:431-556`; `inventory-reverse-drawer.component.ts:65`; `inventory-list-screen.component.ts:553-566` | Giữ/kiểm tra nhất quán mặc định hôm nay cho trường ngày hiện có; nếu bổ sung trường ngày sau này phải mặc định hôm nay tươi (không lưu trong storage); không đổi payload/API hiện tại |
| Dữ liệu không được nhớ | Không có cơ chế nhớ hiện tại; tuyệt đối không lưu số lượng, giá/cost, lý do, serial, lô, số tham chiếu, dòng SKU, danh sách chọn | Đề xuất `BR-F87-06` | Whitelist cứng; validate schema/kích thước/giá trị |

### 2.4. Hành động liên tiếp sau lưu/ghi sổ & quick actions

- **Sau lưu/gửi/ghi sổ:** `submitReceipt`/`submitIssue`/`submitTransfer`/`submitStocktake` gọi `state.patch({ drawer: '<kind>', id, kind: null, ... })` để mở chi tiết phiếu vừa tạo rồi `saved.emit()`; list chỉ `refreshList()` (`inventory-create-drawer.component.ts:443-555`; `inventory-list-screen.component.html:160-183`). Không có nút "Tạo phiếu mới cùng kho/Tiếp tục nhập cho kho A"; muốn tạo tiếp phải đóng chi tiết + bấm Tạo mới (và nếu ngữ cảnh đã mất thì chọn lại kho).
- **Chi tiết kho:** `inventory-warehouse-drawer.component.ts` không inject `Router`, không phát sự kiện điều hướng; không có quick action Nhập/Xuất/Kiểm kê/Xem tồn.
- **Dòng tồn/SKU/lô:** dòng `stock` đã có `view-card` giữ `sku`+`warehouse` và `create-issue` giữ `sku`+`warehouse`; dòng `skus` `view-card` truyền kho rỗng; dòng `lots` chưa có lối tắt giữ kho; drawer chi tiết tồn có nút thẻ kho giữ `sku`+`warehouse` (`inventory-list-screen.component.ts:1386-1439,1728-1741`; `.html:256-273`).
- **Home/scan:** `quickReceipt/Issue/Transfer/Stocktake` gọi `go(...)` giữ kho nếu `warehouseParam()` có; scan box nhận `selectedWarehouseId/Code`, kết quả quét điều hướng kèm `warehouse` ưu tiên ngữ cảnh hiện tại (`inventory-home-screen.component.ts:400-466`; `inventory-scan-box.component.ts:42-43,172-226`). Khi home khôi phục được A từ bộ nhớ, các luồng này tự dùng A mà không cần sửa thêm nhiều.

### 2.5. Lưu trữ cục bộ & định danh người dùng/tenant hiện có

| Hạng mục | Hiện trạng | Bằng chứng | Hệ quả cho FEAT-87 |
| :--- | :--- | :--- | :--- |
| Lưu trữ preference hiện có trong inventory | Cột ẩn/hiện/thứ tự lưu localStorage `${storageKey}-order` / `${storageKey}-hidden` (ví dụ `inventory-audit`, `inventory-order`) — **không** scope theo tenant/user | `inventory-list-state.service.ts:23-25,33,116-165` | Không tái sử dụng nguyên key này cho ngữ cảnh; cần key mới scope tenant+user, có version/schema; ghi nhận rủi ro preference cột hiện tại dùng chung trình duyệt (`R-F87-05`) |
| Preference không liên quan (khác module) | `openerp_org_view` (org), `PREFS_KEY` document-template, `openerp_menu_collapsed` (settings) đều lưu localStorage toàn cục không scope | `org-structure.component.ts:61,468,659`; `template-registry.component.ts:62,367-374`; `settings-layout.component.ts:22,116,273` | Ghi nhận cho P2 chuẩn hóa; FEAT-87 P0/P1 dùng utility/key mới, không phá dữ liệu cũ |
| Danh tính phiên | Core web lưu user trong `openerp_user` (`user_id`, `tenant_id`,...); permission đọc từ JWT `openerp_token`; `ModuleContext` cung cấp `tenant`/`user`/`permissions` cho module host | `auth.service.ts:10,152-162`; `plugin-permission-checker.ts:1-15`; `module-context.service.ts:19-47`; `module-web-component-loader.component.ts:153-171` | Shell inventory hiện chỉ khai báo input `route`, `readonly`, `apiBaseUrl` (`inventory-plugin-shell.component.ts:110-182`), chưa khai báo nhận `context/user/tenant`; Architect cần chốt cách lấy `tenant_id + user_id` hiệu lực (context input từ Core hoặc đọc phiên đã xác thực — không tin giá trị client tự gửi cho phân quyền) |
| Đăng xuất/đăng nhập lại | `clearSession` chỉ xóa `openerp_token`, refresh token, session id, `openerp_user`; không xóa toàn bộ localStorage | `auth.service.ts:316-325`; `session-refresh.service.ts:16-19` | Key ngữ cảnh FEAT-87 tách khỏi key phiên sẽ còn sau logout → đáp ứng "đăng nhập lại cùng trình duyệt vẫn giữ A"; cần test không bị xóa bởi luồng logout/tenant switch (`module-context.service.ts:35-39` reload khi switch tenant) |
| Trạng thái URL hiện có | `InventoryListStateService` đọc/ghi query param 2 chiều; column order URL thắng localStorage; `size` mặc định 100; URL alias được chuẩn hóa | `inventory-list-state.service.ts:7-16,42-114,116-140`; `inventory-list-screen.component.ts:950-1005` | Giữ nguyên contract URL; ngữ cảnh nhớ chỉ là fallback khi URL không khai báo, và phải ghi URL theo cơ chế hiện có (replace khi hydrate) |

---

## 3. Hiện trạng module khác & core settings (rà nhanh, chỉ đọc)

| Module / màn | Hiện trạng state & lặp thao tác | Bằng chứng | Quick win đề xuất | Ưu tiên |
| :--- | :--- | :--- | :--- | :--- |
| `employee` — danh sách/nhân sự | `tab`, `search`, `statusFilter`, `typeFilter`, nhiều `page` là `signal()` cục bộ; `defaultTab()` chọn theo quyền; đổi tab/filter chỉ set signal; không có query/route sync; rời màn/F5 mất hết | `employee-screen.component.ts:81,88,128-142,289,331-333,367-369,651-675`; `.html:77-83,500-524` | Nhớ tab + trạng thái/loại nhân sự (không nhớ search tự do) theo tenant+user; URL-first khi thêm query; trả về đúng tab/filter | P1 (đợt 1) |
| `attendance` — chấm công/bảng công | Tab và nhiều filter **đã** đồng bộ query/path qua `handleRoute`/`buildRoute` (ví dụ `tab`, `ty`, `ts`, `tq`, `page`, `size`); mặc định `activeTab='self'`; `my-timesheet` tự chọn kỳ mới nhất; form tạo bảng công mặc định tháng/năm hiện tại | `attendance-screen.component.ts:476,523,753,846,888,914-915,1871-1966,2031-2112,2417-2430` | Khi URL không có `tab`/kỳ: khôi phục tab + kỳ/năm gần nhất hợp lệ theo quyền; giữ nguyên URL-first; không nhớ dữ liệu chấm công | P1 (đợt 1) |
| `catalog` | `catalog-admin` là route-driven (`PathListStateService`, `filter` = type code, `status`, `as_of`, `relation_type`, `view`); nếu không có filter chọn type đầu tiên; `typeSearch` cục bộ | `catalog-admin.component.ts:145-146,285-335,418-429,479-481`; `catalog-plugin-shell.component.ts:10,43-70` | Khi host route là mặc định (không chỉ định type): khôi phục type gần nhất còn hiệu lực/quyền; giữ filter URL; không nhớ `typeSearch` | P1 (đợt 1) |
| `document-template` — danh sách mẫu | Query-driven `q/status/scope/module/page/size/sort`; mặc định `status/scope/module='ALL'`; prefs cột lưu localStorage key toàn cục `openerp.doctpl.table.templates.prefs.v2` | `template-registry.component.ts:62,119-125,234-265,267-269,367-374`; `settings.component.ts:62,728,738`; `batch-jobs.component.ts:164,293`; `mail-log.component.ts:101,230`; `output-history.component.ts:239,250` | Khi URL không có param: khôi phục scope/module/status gần nhất hợp lệ; ghi URL khi đổi; P2 chuẩn hóa prefs key scope tenant+user | P1 (đợt 1) |
| `organization` — cơ cấu tổ chức | Tab `structure/members/branch-access` là signal cục bộ; `OrgListStateService` trong `org-structure` là no-op (bind/current/set rỗng) nên route state chưa thực sự hoạt động; view list/graph lưu localStorage toàn cục `openerp_org_view` | `org-screen.component.ts:20,31-33`; `.html:10-24`; `org-structure.component.ts:30-41,61,306-320,468,659` | Nhớ tab + view + chi nhánh/phòng ban đang chọn (scope tenant+user); cần thiết kế route/deep link cho org trước khi nhớ để không phá URL | P1 (đợt 2, có điều kiện) |
| `form` | `tab`, `listSearch`, `statusFilter`, form/selected là signal; có `@Input() route` nhưng không đọc query/tab từ route; chuyển tab chỉ `setTab` | `form-screen.component.ts:288-294,388-390,958-965` | Nhớ tab + status filter (và mẫu gần nhất nếu Owner chốt); cần bổ sung URL query trước | P1 (đợt 2, có điều kiện) |
| `workflow` | `tab`, `taskSearch`, `flowSearch`, `runSearch`, `statusFilter` là signal; `@Input() route` không đồng bộ query; `setTab` chỉ set signal | `workflow-screen.component.ts:173-183,400-402,888-904` | Nhớ tab + status filter + định nghĩa gần nhất (nếu chốt); cần URL query | P1 (đợt 2, có điều kiện) |
| `in-app-notification` | Chỉ có signal danh sách/selected; không filter/tab; mở/đóng drawer cục bộ | `notification-screen.component.ts:22-26,52-58` | Chưa có thao tác lặp đáng kể ngoài mở thông báo; để P2 rà khi bổ sung bộ lọc | P2 |
| Core settings — `/settings/modules` (`module-admin`) | Route-driven qua `module-admin-query.ts` (`q/status/platform/sort/page/size/cols/colOrder/drawer/module`); mỗi lần vào lại không có query → mất bộ lọc trạng thái/nền tảng | `module-admin-query.ts:101-165`; `module-admin.component.ts:183-190`; `path-list-state.ts:18-25,59-67,79-80,224-256,331-350` | Nhớ bộ lọc an toàn `status`/`platform` (và cỡ trang/cột) khi URL không có; URL-first; không phá deep link/QA script | P1 (đợt 2) |
| Core settings — `sample-records` | Route-driven `PathListStateService`; đổi filter/page ghi URL; không có nhớ mặc định khi vào lại | `sample-record-list.component.ts:110-130,137-160`; `path-list-state.ts:331-350` | Như modules: nhớ filter/status + pageSize/cột an toàn khi URL không khai báo | P1 (đợt 2) |
| Core settings — roles/platform tenant/audit/user lists | Đã dùng `PathListStateService` (filter/q/id/mode); role search gắn `q`; một số bộ lọc trạng thái vẫn signal cục bộ trong trang | `role-matrix.component.ts:136-169`; `tenant-list.component.ts:116-119,187-205`; `audit-log-list.component.ts:105-154`; `platform-user-list.component.ts` (PathListStateService) | Nhớ bộ lọc mặc định an toàn theo tenant/user nếu PM muốn mở rộng; P2 sau 2 màn trên | P2 |
| Core settings — layout rail | `railCollapsed` lưu localStorage `openerp_menu_collapsed` toàn cục; không phải ngữ cảnh nghiệp vụ | `settings-layout.component.ts:22,116,273` | Không thuộc FEAT-87 P0; ghi nhận để P2 chuẩn hóa scope | P2 |
| `office-webapp` | Chưa rà trong lượt này | — | P2 rà sau khi P0/P1 ổn định | P2 |

---

## 4. Ma trận vai & thao tác lặp điển hình (đề xuất ưu tiên)

| Vai (định nghĩa [CONF-S13-004](../04_confirmation/04_CONF-S13-004_inventory_rework4_scope_and_ac.md) §1.4) | Thao tác lặp chính hiện tại | Tác động P0/P1 |
| :--- | :--- | :--- |
| **V1 — Quản trị hệ thống** | Vào policy → mở drawer kho → quay lại công cụ/audit; audit không có chip kho; quay lại module mất ngữ cảnh; xem thẻ kho/tồn từ danh mục phải chọn lại kho | Chip "Kho đang thao tác" ở policy/audit/danh mục; giữ A khi đổi màn/quay lại; quick actions chỉ hiện mục được phép (`stock:read`/`warehouse:read`); không tạo phiếu nếu thiếu `voucher:manage` |
| **V2 — Quản trị kho** | Tạo nhiều kho/SKU liên tiếp phải chọn lại loại kho, chế độ ô, chi nhánh, đơn vị cơ bản; mở chi tiết kho không có lối tắt sang tồn/kiểm kê/phiếu; policy/audit không có ngữ cảnh | Smart defaults tạo kho/SKU; prefill chi nhánh theo kho A; quick actions từ chi tiết kho; giữ A xuyên danh mục/audit/policy |
| **V3 — Quản lý vận hành kho** | Duyệt/đối soát phiếu & kiểm kê theo kho; chuyển giữa home/nhập/xuất/chuyển/kiểm kê/báo cáo/audit; rời sang Settings rồi quay lại mất kho, phải chọn lại; báo cáo cùng kỳ phải nhập lại ngày | Giữ A xuyên các màn chứng từ/tồn/báo cáo/audit; nhớ kỳ báo cáo gần nhất (P1); quick action từ chi tiết kho/xem tồn; filter/sort/page giữ sau khi đóng/lưu drawer |
| **V4 — Nhân sự vận hành kho** | Từ Tổng quan chọn A → Nhập/Xuất/Chuyển/Kiểm kê → lưu → quay lại Tổng quan/danh mục → chọn lại A; tạo tiếp phiếu mới phải đóng chi tiết + Tạo mới; nhập nhiều dòng/phiếu; quét mã dùng kho hiện tại; thao tác trên mobile bị lặp chạm | P0 trọng tâm: context liên tục + prefill kho/loại phiếu + nút "Tạo phiếu mới cùng kho" + quick actions kho + giữ SKU+kho từ dòng tồn/SKU/lô; mobile `390×844` chip/picker dễ chạm `>= 40px` |
| **Platform/admin (core settings)** | Vào lại `/settings/modules`, `sample-records`, danh sách tenant/audit mất bộ lọc trạng thái/nền tảng; tốn thao tác chọn lại | P1 nhớ bộ lọc an toàn theo tenant+user khi URL không khai báo; giữ URL-first/ID/QA script |

---

## 5. Đề xuất "trước → sau" & tiêu chí đo giảm thao tác

> Cách đếm: "thao tác" = click/chọn có chủ đích trên UI (không tính gõ phím chữ, thời gian chờ); "selection" = một lần chọn kho/loại trong dropdown/picker. Số **before** suy ra từ luồng code hiện tại (chưa đo runtime), **after** là mục tiêu đề xuất cho QA đo lại. Kịch bản dùng kho A còn hiệu lực, người dùng có quyền tương ứng, dữ liệu đã tải xong.

| Mã | Kịch bản | Before (hiện trạng) | After (đề xuất) | Mục tiêu đo |
| :--- | :--- | :--- | :--- | :--- |
| `S-F87-01` | V4: chọn kho A ở Tổng quan → Nhập kho → Lưu nháp → mở lại Tổng quan qua nav → Nhập kho | 6 thao tác, **2 lần chọn kho** (home + create drawer) | 5 thao tác, **1 lần chọn kho**; chu kỳ lặp lại tiếp theo 0 lần chọn kho | Giảm ≥ 50% selection khi lặp; A hiện chip ở home và prefill ở drawer |
| `S-F87-02` | V4: đang làm A, sang Settings/module khác rồi quay lại `/apps/inventory` → Nhập kho | +3 thao tác, **+2 lần chọn kho** | +1 thao tác, **0 lần chọn kho** | Selection giảm 100%; chip A hiển thị sau khi quay lại |
| `S-F87-03` | V4: đăng xuất → đăng nhập lại cùng tài khoản/tenant trên cùng trình duyệt → Nhập kho | 2 lần chọn kho | **0 lần chọn kho** | Selection giảm 100%; key không bị logout xóa |
| `S-F87-04` | V4: sau lưu/ghi sổ phiếu nhập ở chi tiết phiếu → tạo phiếu nhập tiếp theo cùng kho | 2 thao tác (đóng chi tiết + Tạo mới); nếu đi qua Tổng quan thêm 1 lần chọn kho | **1 thao tác** ("Tạo phiếu mới cùng kho"), 0 selection | Giảm ≥ 50% thao tác; form sạch, prefill A/loại phiếu; list filter/sort/page giữ nguyên |
| `S-F87-05` | V2: từ danh mục Kho mở chi tiết kho A → tạo phiếu nhập/xuất/kiểm kê/xem tồn cho kho A | 5 thao tác, 1 lần chọn kho (đóng drawer, chuyển màn, Tạo mới, chọn A) | **2 thao tác**, 0 lần chọn kho | Giảm ≥ 60% thao tác; đúng đích đến + A; ẩn mục không có quyền |
| `S-F87-06` | V1/V2/V4: đang ngữ cảnh A, từ dòng SKU X mở thẻ kho | 2 thao tác, 1 lần chọn kho (menu + chọn A trên stock-card) | **1 thao tác**, 0 lần chọn kho | SKU+kho giữ nguyên; URL `?sku=X&warehouse=A` |
| `S-F87-07` | V4: chọn "Tất cả kho" (ALL) một lần rồi đi Tổng quan → Danh mục → Tồn kho → quay lại | Hiện không có bộ nhớ nên không có khái niệm ALL được ghi nhớ | 0 lần chọn lại; **A cũ không tự áp lại** khi đang chọn ALL | Không hồi quy khái niệm "Tất cả kho"; URL không tự thêm `warehouse=A` |
| `S-F87-08` | Deep link `?warehouse=B` khi bộ nhớ đang là A | URL B thắng (0 selection thêm) | URL B thắng tuyệt đối, không nháy A; nếu B hợp lệ thì cập nhật bộ nhớ thành B (chờ chốt `Q-F87-01`) | Đúng 1 lần tải dữ liệu B; F5 giữ B |
| `S-F87-09` | Kho A bị thu hồi quyền/branch scope hoặc bị xóa/ngưng khi đang là ngữ cảnh nhớ | Chưa có bộ nhớ | Không tự áp A, không hiện lỗi forbidden do bộ nhớ, không gọi API với A; fallback "Tất cả kho"/yêu cầu chọn | 0 request dữ liệu nghiệp vụ với kho không hợp lệ; 0 `console.error` |
| `S-F87-10` | User B (cùng tenant) hoặc tenant khác đăng nhập cùng trình duyệt sau user A | Chưa có bộ nhớ | Không thấy chip/lọc A của user A; không có yêu cầu nào mang A | 0 leak DOM/URL/request; key scope đúng tenant+user |
| `S-F87-11` | V2: tạo 3 SKU liên tiếp cùng đơn vị cơ bản | 3 lần chọn đơn vị cơ bản | 1 lần đầu + 0 cho 2 lần sau (giảm 2/3) | Giảm ≥ 60% selection; dữ liệu lưu đúng, không lưu dữ liệu nhạy cảm |
| `S-F87-12` | V2: tạo 3 kho cùng loại kho/chế độ ô/chi nhánh | 9 lần chọn (loại + chế độ + chi nhánh × 3) | 3 lần đầu + 0 cho 2 lần sau (giảm 6/9); nếu có ngữ cảnh A thì chi nhánh tự theo kho A | Giảm ≥ 60% selection; giá trị sai/không hợp lệ fallback an toàn |
| `S-F87-13` | P1 — employee (tab + trạng thái + loại), attendance (tab + kỳ), catalog (loại + filter), document-template (scope/module/status), core modules/sample-records (bộ lọc) — rời màn/quay lại/F5 | Mỗi màn 1–2 lần chọn lại (hoặc mất trạng thái) | **0 lần chọn lại**; URL phản ánh trạng thái, F5/Back/Forward đúng | Giảm ≥ 50% selection ở từng màn trong danh sách P1 đã chốt; không phá route/ID |
| `S-F87-14` | V3: báo cáo XNT/aging cùng khoảng thời gian; rời màn/quay lại hoặc mở lại app (URL không có `from/to`) | Phải chọn lại `from`/`to` (trừ khi còn URL) | Nhớ kỳ gần nhất hợp lệ theo tenant+user; hiển thị rõ trên filter; validate ngày | Giảm 2 selection → 0; khoảng thời gian đúng, không lưu dữ liệu nhạy cảm |

**Chỉ tiêu tổng (đề xuất, QA đo và ghi số thực tế):**
- P0 (S-F87-01..10): tổng lần chọn kho lặp giảm **≥ 80%** so với baseline; mọi kịch bản S-F87-01..10 đạt đúng cột "After" hoặc có ngoại lệ được PM/Owner chấp thuận.
- P1 (S-F87-13/14): mỗi màn/mục quick win được chốt giảm **≥ 50%** thao tác chọn lại trong kịch bản tương ứng.
- Không đổi API/DB: diff không có thay đổi backend API/DB/migration; nếu Architect buộc phải chạm backend thì phải tách scope + thiết kế/duyệt lại.

---

## 6. Quy tắc nghiệp vụ đề xuất (`BR-F87-01..12`)

| Mã | Quy tắc đề xuất |
| :--- | :--- |
| `BR-F87-01` | **URL-first & precedence:** `?warehouse=CODE` trên URL (deep link/QA/route state) là nguồn cao nhất; khi URL không có `warehouse` mới áp ngữ cảnh đã nhớ. Giá trị URL hiển thị ngay (sau khi có danh sách kho) và không bị bộ nhớ ghi đè. URL `warehouse` sai/không thuộc quyền giữ hành vi hiện tại (`INV_WAREHOUSE_FORBIDDEN` + reset), không tự đổi sang bộ nhớ. |
| `BR-F87-02` | **Phạm vi lưu trữ:** chỉ lưu dưới localStorage với key scope `tenant_id + user_id` hiệu lực của phiên đã xác thực (không lấy từ query/body client); có version/schema rõ; không lưu token, mật khẩu, PII, số lượng, giá/cost, lý do, serial, lô, số tham chiếu, dòng SKU hay dữ liệu nghiệp vụ nhạy cảm khác. localStorage không phải nguồn phân quyền; server luôn là lớp chặn cuối. |
| `BR-F87-03` | **Xác thực trước khi áp ngữ cảnh nhớ:** chỉ áp khi người dùng có `inventory:warehouse:read` và kho còn tồn tại/khả dụng trong phạm vi được phép. Kho không hợp lệ (bị xóa/ngưng/thu hồi quyền/branch scope/không có trong danh sách) → bỏ qua và xóa/đặt lại key, fallback "Tất cả kho" hoặc yêu cầu chọn; không hiển thị lỗi forbidden do bộ nhớ; không gửi request nghiệp vụ với kho không hợp lệ. Deep link URL vẫn giữ thông báo forbidden hiện có. |
| `BR-F87-04` | **Hiển thị ngữ cảnh rõ ràng:** mọi màn inventory khi có `warehouse:read` hiển thị rõ kho đang thao tác (nhãn "Kho đang thao tác" + `CODE - Name`, hoặc picker tương đương); màn không có ngữ nghĩa lọc theo kho (warehouses/skus/lots/policy/audit/period-locks) chỉ hiển thị chip + đổi/xóa ngữ cảnh, **không** âm thầm lọc dữ liệu. "Tất cả kho" là lựa chọn tường minh được ghi nhớ là ALL; không tái áp kho A sau khi người dùng chọn ALL. Có hành động quên/xóa ngữ cảnh đã nhớ. |
| `BR-F87-05` | **Route-driven & URL contract:** giữ nguyên 14 route canonical `/apps/inventory/<screen>` và query `?warehouse=<code>` (code, không phải UUID); hydrate URL từ bộ nhớ dùng `replaceUrl` để không tạo thêm history; F5/Back/Forward/deep link khôi phục đúng; đổi kho từ picker/chip ghi URL như hiện tại; không giữ trạng thái điều hướng thuần `signal()` không URL. Giữ stable ID hiện có; ID mới theo khuôn `inventory-<screen>-<element>[-<key>]` (hoặc prefix `inventory-home-*`/`inventory-warehouse-*`), không trùng/không dùng text làm selector. |
| `BR-F87-06` | **Smart defaults an toàn:** chỉ nhớ các lựa chọn nghiệp vụ an toàn theo whitelist (loại phiếu, kho đích chuyển kho, scope/blind kiểm kê nếu duyệt, loại kho, chế độ ô, chi nhánh theo kho, đơn vị cơ bản, kỳ báo cáo). Lưu sau khi thao tác thành công (trừ ngữ cảnh kho lưu khi người dùng chọn hợp lệ); giá trị khôi phục phải validate lại với danh mục/quyền hiện tại, sai thì bỏ qua và dùng mặc định cũ; người dùng luôn đổi được; không ảnh hưởng payload/validation/API. Trường ngày chứng từ nếu có phải mặc định ngày hôm nay tươi, không lưu trong storage. |
| `BR-F87-07` | **Tối giản thao tác liên tiếp:** sau lưu/ghi sổ có hành động mở form tạo mới cùng kho/loại (form sạch, prefill an toàn, không mang dữ liệu dòng cũ, chống double-submit); từ chi tiết kho có quick action Nhập/Xuất/Kiểm kê/Xem tồn theo quyền; từ dòng tồn/SKU/lô mở thẻ kho/tạo phiếu giữ `sku`+`warehouse`; home/quick/scan dùng kho đang làm; đóng/lưu drawer quay lại danh sách giữ nguyên filter/sort/page. Không thay đổi nghiệp vụ/chứng từ/SoD. |
| `BR-F87-08` | **Quick wins P1 chuẩn chung:** các module dùng chung nguyên tắc URL-first + nhớ mặc định an toàn theo tenant+user; không lưu dữ liệu nhạy cảm; giữ route/ID cũ; chỉ thêm query param khi đã thống nhất với Architect; không phá deep link/QA script; ưu tiên màn có tác động lớn, làm theo đợt để QA kiểm chứng được. |
| `BR-F87-09` | **i18n, Zero-Emoji, copy & a11y:** 100% nhãn/chip/tooltip/aria/nút mới qua `vi`/`en` parity (4 file liên quan nếu key nằm ở cả web/core; inventory plugin 2 file vi/en), không emoji Unicode, icon SVG độc lập; copy chỉ nghiệp vụ, không lộ rule kỹ thuật (tuân thủ `BUG-791` follow-up 4); `aria-label`/`title`/focus/touch `>= 40px` mobile. |
| `BR-F87-10` | **Không hồi quy & không đổi API/DB:** không thêm/sửa endpoint, DTO, bảng, cột, migration, permission/role; giữ 4 khuôn mẫu API; không `.spec.ts`; không thư viện UI ngoài; test backend hiện có vẫn chạy trên PostgreSQL/Redis thật; browser QA Dual-Mode Desktop `1440×1000` + Mobile `390×844`. |
| `BR-F87-11` | **Suy giảm an toàn khi lỗi:** localStorage bị chặn/đầy/dữ liệu hỏng/sai schema/khóa cũ → bỏ qua im lặng, dùng URL/mặc định, không `console.error`, không chặn màn, không xóa dữ liệu khác của người dùng. Không gọi API kép/không nháy dữ liệu sai khi hydrate ngữ cảnh (chờ gate kho trước khi tải list). |
| `BR-F87-12` | **Ngoài scope mặc định (cần quyết định riêng):** đồng bộ preference lên server/API/DB, thay đổi permission/role, ngữ cảnh dùng chung xuyên module ngoài phạm vi từng module, mobile Ionic native cho inventory, chuẩn hóa các key localStorage cũ không scoped (column prefs/org/doctpl/rail). Nếu Owner muốn, lập scope/thiết kế riêng. |

---

## 7. Giả định

| Mã | Giả định (đề xuất, chờ xác nhận) |
| :--- | :--- |
| `A-F87-01` | Không có thay đổi API/DB/permission; localStorage scoped tenant+user là đủ cho P0/P1; server preference ngoài scope. |
| `A-F87-02` | Có thể lấy `tenant_id` và `user_id` hiệu lực từ Core `ModuleContext`/phiên đã xác thực cho mục đích tạo key localStorage; không dùng giá trị này để nới quyền. |
| `A-F87-03` | `?warehouse=CODE` là contract hiện hành duy nhất cho ngữ cảnh kho trên URL (không thêm `warehouse_id` mới); code là chuỗi bất biến theo kho. |
| `A-F87-04` | Quyền hiệu lực giữ 15 mã hiện hành + `inventory:warehouse:read` là điều kiện hiển thị picker/chip; không tạo role V1–V4 mới. |
| `A-F87-05` | Màn không lọc theo kho chỉ hiển thị chip ngữ cảnh (không lọc dữ liệu) cho đến khi Architect quyết định mở rộng filter nếu cần. |
| `A-F87-06` | Kho "khả dụng" cho khôi phục là kho còn tồn tại, không bị xóa mềm/ngưng, và người dùng có quyền theo tenant/branch scope; chưa rõ nguồn branch scope phía client → cần thiết kế graceful fallback khi server trả forbidden. |
| `A-F87-07` | Giữ nguyên các ID hiện có của picker/chip kho và context menu; ID mới do Architect/Dev chốt theo khuôn `ui_ux_standards.md` §8. |
| `A-F87-08` | Các màn `policy`, `audit`, `warehouses`, `skus`, `lots`, `period-locks` không bị thay đổi API/query semantics ngoài thêm chip/hành động điều hướng. |

---

## 8. Rủi ro & giảm thiểu

| Mã | Rủi ro | Mức | Giảm thiểu đề xuất |
| :--- | :--- | :--- | :--- |
| `R-F87-01` | Ngữ cảnh cũ trỏ kho đã xóa/ngưng/thu hồi quyền → lọc sai, lỗi forbidden hoặc gửi request với kho không hợp lệ | Cao | Validate lại trước khi áp (`BR-F87-03`); phân biệt lỗi do bộ nhớ (bỏ qua, xóa key, fallback) với URL (giữ forbidden); test S-F87-09; server vẫn chặn cuối |
| `R-F87-02` | Rò ngữ cảnh giữa user/tenant dùng chung trình duyệt | Cao | Key scope tenant+user hiệu lực; không lấy ID từ URL; test S-F87-10; reload khi switch tenant; optional dọn key cũ không hợp lệ |
| `R-F87-03` | UI/API `GET /warehouses` chưa phản ánh branch scope; client không biết kho bị cấm cho tới khi API nghiệp vụ trả `INV_WAREHOUSE_FORBIDDEN` | Cao | Architect/Dev thiết kế kiểm tra trước hoặc graceful fallback khi gặp 403 từ ngữ cảnh nhớ (xóa key, fallback ALL, retry 1 lần, không nháy lỗi); không nới backend; test bằng tài khoản bị giới hạn branch |
| `R-F87-04` | URL vs bộ nhớ xung đột (deep link B trong khi nhớ A) gây nháy A hoặc ghi đè URL | Trung bình | Quy tắc `BR-F87-01`: URL thắng tuyệt đối; hydrate từ bộ nhớ chỉ khi URL không có param; dùng `replaceUrl`; gate trước khi tải list để tránh tải 2 lần |
| `R-F87-05` | Các key localStorage cũ (cột bảng inventory, org view, doctpl prefs, rail) không scoped tenant+user | Trung bình | Không tái sử dụng cho ngữ cảnh mới; ghi nhận P2 chuẩn hóa; không phá dữ liệu người dùng hiện có |
| `R-F87-06` | Phá QA script/URL contract/stable ID do đổi logic query hoặc thêm control trùng ID | Trung bình | Giữ ID picker/chip hiện có (`inventory-<prefix>-warehouse-picker`, `-warehouse-picker-option-all`, `-warehouse-context-value`, `-btn-clear-warehouse`; home picker ID); ID mới theo khuôn và ghi trong DES; QA script cập nhật theo DES |
| `R-F87-07` | Xung đột với follow-up 4 (`BUG-790..793`) đang sửa header/filter/form/layout trên cùng màn và working tree chưa commit | Trung bình | Dev follow-up 5 rebase/sau follow-up 4 theo thứ tự PM; không chồng file ngoài scope; QA test baseline tích hợp; ghi rõ trong handoff |
| `R-F87-08` | Nhớ dữ liệu nhạy cảm hoặc lưu quá nhiều vào localStorage (XSS/dung lượng) | Cao | Whitelist cứng `BR-F87-02/06`; giới hạn kích thước/độ dài, schema version, try/catch; rà key/value bằng test; không lưu token/PII/dữ liệu lượng-giá-lý do-serial-lô |
| `R-F87-09` | i18n thiếu cặp vi/en, lộ copy kỹ thuật, emoji, layout tràn mobile khi thêm chip/quick action | Trung bình | Kiểm parity 4 file/`npm run i18n:check` (nếu có), Zero-Emoji, copy nghiệp vụ, QA Desktop+Mobile `overflow=0`, touch `>=40px` |
| `R-F87-10` | `localStorage` bị tắt/hỏng trong private mode; mất key khi logout; thay đổi cơ chế lưu phiên | Thấp | Try/catch degrade (`BR-F87-11`); tách key khỏi key phiên; test logout/login và private mode |
| `R-F87-11` | Scan box ưu tiên ngữ cảnh A hơn kho của mã vừa quét (mã thuộc kho B) gây hiểu nhầm không thấy hàng | Trung bình | Chốt `Q-F87-10`; hiển thị rõ chip A; hướng dẫn đổi "Tất cả kho"/kho B; test kịch bản quét chéo kho |
| `R-F87-12` | P1 đụng module đang có signal/route khác nhau (employee/form/workflow/org) dễ phình scope, phá route/ID | Trung bình | Ưu tiên màn đã route-driven trước (attendance/catalog/document-template/core); module cần bổ sung URL sync đưa vào đợt có thiết kế riêng; không gộp vào P0 |

---

## 9. Câu hỏi mở (`Q-F87-01..12`) — chờ Chủ dự án/PM/Architect chốt

| Mã | Câu hỏi | Đề xuất BA (chưa chốt) | Chủ quyết |
| :--- | :--- | :--- | :--- |
| `Q-F87-01` | Khi URL có `?warehouse=B` hợp lệ trong khi bộ nhớ là A, có cập nhật luôn bộ nhớ thành B không? | Có — B trở thành kho đang thao tác sau khi xác thực; nếu B không hợp lệ/quyền thì giữ nguyên A | Chủ dự án + Architect |
| `Q-F87-02` | "Tất cả kho" lưu thành trạng thái ALL tường minh hay chỉ xóa key? Cần nút "Quên ngữ cảnh" riêng? | Lưu ALL tường minh khi người dùng chọn ALL; thêm hành động xóa/khôi phục mặc định ở chip/context | PM + Architect |
| `Q-F87-03` | Whitelist smart defaults chính xác gồm những gì (voucher type, to-warehouse, kiểm kê scope/blind, warehouse type/bin mode, base UoM, branch theo kho)? | Chốt như §2.3; lưu sau khi tạo thành công; không lưu trường ngày | Chủ dự án + Architect |
| `Q-F87-04` | Khi chưa có ngữ cảnh và người dùng chỉ được phép 1 kho, có tự prefill kho đó không? | Có cho form tạo mới/danh sách (an toàn, giảm thao tác); hiển thị rõ chip để không âm thầm lọc | Architect |
| `Q-F87-05` | Cách xác thực kho khôi phục trong branch scope không có nguồn client (GET /warehouses chưa lọc branch scope): kiểm tra trước bằng cách nào hay fallback khi API trả forbidden? | Cho phép thử validate với existing API và fallback sạch khi gặp `INV_WAREHOUSE_FORBIDDEN` (xóa key, ALL, retry 1 lần); không thêm API nếu không cần | Architect |
| `Q-F87-06` | Chip ngữ cảnh ở màn không lọc theo kho (warehouses/skus/lots/policy/audit/period-locks) chỉ hiển thị hay có lọc/highlight? | Chỉ hiển thị chip + đổi/xóa; policy có thể highlight dòng kho nếu dễ; không lọc dữ liệu | Chủ dự án + Architect |
| `Q-F87-07` | Có TTL/dọn key ngữ cảnh không? Key scope dạng UUID rõ hay hash? | Không bắt buộc TTL; validate lại mỗi lần; có thể dọn key không hợp lệ; dùng UUID opaque hoặc hash ổn định, không chứa email/tên | Architect |
| `Q-F87-08` | Mobile Ionic native cho inventory có thuộc scope không? | Không có màn inventory native trong repo hiện tại; P0/P1 kiểm web responsive `390×844`; native để P2 nếu PM mở | PM |
| `Q-F87-09` | Thứ tự ưu tiên quick wins P1 module nào? Có chấp nhận làm 2 đợt (đợt 1: attendance/catalog/document-template/employee; đợt 2: core modules/sample-records, org/form/workflow, báo cáo inventory)? | Đợt 1 trước vì route đã có sẵn; đợt 2 sau khi Architect chốt URL cho org/form/workflow; notification/office-webapp P2 | PM + Chủ dự án |
| `Q-F87-10` | Scan box khi đang ngữ cảnh A quét mã thuộc kho B: giữ ưu tiên A hay ưu tiên kho của mã quét? | Giữ hiện trạng ưu tiên ngữ cảnh A (đúng "dùng kho đang làm"), hiển thị rõ chip A và gợi ý đổi ALL/B nếu không có kết quả | Chủ dự án + Architect |
| `Q-F87-11` | Người dùng bị platform admin impersonate hoặc switch tenant thì key theo user/tenant nào? | Dùng đúng user/tenant hiệu lực của phiên sau khi switch/reload; không kế thừa ngữ cảnh của admin/tenant cũ | Architect |
| `Q-F87-12` | Báo cáo inventory có nhớ kỳ báo cáo gần nhất (from/to) không? | Có ở P1 (dữ liệu không nhạy cảm, giảm 2 selection); validate định dạng và from<=to; chỉ áp khi URL không có from/to | Chủ dự án + Architect |

---

## 10. Kiểm chứng, giới hạn & bước tiếp

- **Đã kiểm chứng:** cấu trúc code hiện tại của inventory (shell/nav, list/home/policy/audit, create/warehouse/sku/reverse drawers, scan box, state service, permission/tenant backend) và các module/core được liệt kê, kèm `file:line` tại baseline HEAD `bbd5377` + working tree follow-up 3/4 (không sửa code). Không có thay đổi API/DB/permission được đề xuất.
- **Chưa kiểm chứng:** runtime/browser thực tế, số click/selection thực đo, hành vi localStorage/private mode/logout thật, branch scope theo tài khoản thật, hiệu ứng thị giác chip/quick action trên Desktop/Mobile, parity i18n runtime. Các mục này do Architect thiết kế và QA đo trong `TR-S13-001` canonical cập nhật version.
- **Giới hạn công cụ trong phiên BA:** môi trường không có shell/Bash nên **chưa chạy được** `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory docs/06_user_guides/sprint_13_inventory_user_guide.md`; BA đã kiểm tra thủ công tên file/metadata ID/đường dẫn link nội bộ của 3 file mới; PM cần chạy lại `check-docs` sau khi cập nhật reading guide/ID reservation.
- **Bước tiếp (qua PM):** chốt `Q-F87-01..12` → [CONF-S13-006](../04_confirmation/06_CONF-S13-006_context_continuity_minimal_actions_scope_and_ac.md) → `sdlc-architect` thiết kế follow-up 5 → Dev → QA (một `TR-S13-001` canonical) → PM gate/guides.
- **Truy vết:** nguồn Owner 2026-12-21 / `HANDOFF-S13-FOLLOWUP5-BA` → `ANL-S13-010` (`INT-F87`, `BR-F87`, `S-F87`, `Q-F87`, `R-F87`) → `CONF-S13-006` (`AC-S13-006-01..08`) → [FEAT-87](../07_items/FEAT-87_context_continuity_minimal_actions.md) → task con dự kiến `TASK-795..800` (PM xác nhận).

**Bàn giao PM:** tạo `CONF-S13-006` và `FEAT-87`; các câu hỏi cần chốt trước khi mở work order Architect follow-up 5 là `Q-F87-01..06`, `Q-F87-09..12`; ghi nhận `CONF-S13-005` giữ nguyên lịch sử, khách hàng/reviewer độc lập **Pending**.
