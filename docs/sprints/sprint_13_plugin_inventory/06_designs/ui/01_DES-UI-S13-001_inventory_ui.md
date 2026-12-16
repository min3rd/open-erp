# [DES-UI-S13-001] Thiết Kế Giao Diện `plugins/inventory` (Web Desktop & Mobile Ionic)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | DES-UI-S13-001 / Thiết kế UI/UX (Bước 06) / Sprint 13 |
| Trạng thái / phiên bản / cập nhật | **Design Ready — Self-reviewed; gate reviewer độc lập Pending** / **0.5** / 2026-12-16 |
| Owner / reviewer | Solution Architect (`sdlc-architect`) / Reviewer PM (không có reviewer độc lập → **Self-reviewed**; gate độc lập/khách hàng `Pending`) |
| Đầu vào | [SOL-S13-001](../../05_solutions/01_SOL-S13-001_inventory_solution.md) 0.1 · [ADR-S13-003](../../05_solutions/04_ADR-S13-003_cross_plugin_and_printing.md) 0.1 · [DES-API-S13-001](../api/01_DES-API-S13-001_inventory_api.md) 0.3 · [CONF-S13-001](../../04_confirmation/01_CONF-S13-001_sprint_13_scope_and_ac.md) 1.0 (`AC-18`, `AC-19`, `AC-20`) · [00_READING_GUIDE.md](../../00_READING_GUIDE.md) §7 (yêu cầu làm lại 2026-12-15) · [BUG-348](../../07_items/BUG-348_inventory_vi_i18n_missing_diacritics.md) · [BUG-349](../../07_items/BUG-349_inventory_ui_inconsistent_shared_components.md) · [BUG-350](../../07_items/BUG-350_tr_s13_incomplete_flow_screenshots.md) · [BUG-351](../../07_items/BUG-351_inventory_raw_pagination_and_title_key.md) · [BUG-352](../../07_items/BUG-352_inventory_issue_lines_pick_flow.md) · [BUG-353](../../07_items/BUG-353_inventory_pagination_total_items_zero.md) · [BUG-354](../../07_items/BUG-354_inventory_api_dto_ui_field_mismatch.md) · [BUG-355](../../07_items/BUG-355_inventory_unlock_period_sod_checker.md) · [REFACTOR-12](../../07_items/REFACTOR-12_inventory_ui_standardization_shared_sprints.md) · [TASK-664](../../07_items/TASK-664_inventory_full_flow_qa_per_step_evidence.md) · [ui_ux_standards.md](../../../../../.agents/rules/ui_ux_standards.md) Mục 1–8 · **[00_READING_GUIDE.md](../../00_READING_GUIDE.md) §8 / §8.1 (rework 2)** · **[BUG-365](../../07_items/BUG-365_inventory_data_view_not_filling_viewport.md)** · **[BUG-366](../../07_items/BUG-366_inventory_mobile_header_scrolls_away_and_table_clipped.md)** · **[BUG-367](../../07_items/BUG-367_inventory_table_cells_wrap_badges_break_lines.md)** · **[BUG-368](../../07_items/BUG-368_inventory_missing_safe_area_and_drawer_density.md)** · **[BUG-369](../../07_items/BUG-369_inventory_raw_fefo_fifo_label_and_local_strategy_state.md)** · **[BUG-370](../../07_items/BUG-370_inventory_singular_route_falls_back_to_stock.md)** · **[BUG-371](../../07_items/BUG-371_inventory_mobile_untagged_small_touch_targets.md)** · **[BUG-372](../../07_items/BUG-372_inventory_visual_density_vs_accepted_sprints.md)** · **[REFACTOR-13](../../07_items/REFACTOR-13_inventory_data_view_height_and_layout_alignment.md)** · **[TASK-665](../../07_items/TASK-665_inventory_rework2_full_flow_qa_comparison.md)** · **số đo browser thật `.tmp/s13-ui-diagnosis-metrics.json` (capture 2026-12-16T03:04Z, HEAD `f5bbe582`)** · **ảnh `08_testing/evidence/diagnosis-2026-12-16/*.png`** · **đối chứng `plugins/catalog/web/src/app/features/catalog/catalog-admin.component.html`, S05/S07/S12, `plugins/office-webapp/web/src/styles.css`** · **workflow kiểm chứng độc lập (result `wf_c205d2f7-330`, nguồn BUG-372)** · **ảnh đối chứng thật: S07 `sprint_07_plugin_employee/08_testing/evidence/s07_qa_full/admin_employee_list.png`, S05 `sprint_05_catalog_plugin/08_testing/evidence/screenshots/desktop-catalog-1400px.png`, inventory `rework-2026-12-15/FL-01-step-01-mo-danh-muc-kho-{desktop,mobile}.png`, `FL-11-step-01-man-warehouses-desktop.png`, `FL-11-step-09-man-reports-desktop.png`, `FL-01-step-08/09...png`** |
| Đọc trước / đọc tiếp | [DES-API-S13-001](../api/01_DES-API-S13-001_inventory_api.md) / [TRACE-S13-001](../01_TRACE-S13-001_ac_traceability.md) |

> **Phạm vi 0.2 (rework UI, không đổi scope/AC):** cập nhật thiết kế hiện trạng giao diện `plugins/inventory/web/**`, `plugins/inventory/plugin.json` (`title_key`) và dữ liệu i18n Core/plugin cho BUG-348, BUG-349, BUG-351, REFACTOR-12; bổ sung contract nghiệm thu cho BUG-350/TASK-664. **Không** đổi API, DB/schema, entity, route hay scope/AC `CONF-S13-001` 1.0. Baseline đối chiếu: branch `feat/sprint-13-plugin-inventory`, working tree rework (HEAD `d3cf416e` + thay đổi chưa commit); đây là **thiết kế mục tiêu**, chưa phải code đã kiểm chứng.

> **Phạm vi 0.3 (bổ sung contract UI cho BUG-352..355, không đổi scope/AC `CONF-S13-001` 1.0, không đổi DDL/route):** note ngắn các thay đổi UI bắt buộc theo DES-API 0.3 — nạp `GET /issues/{id}/lines` trước khi pick; dùng field DTO enrichment mới (transfer cột `from_warehouse_code`/`to_warehouse_code`, period `status`, audit drawer mapping); input `checker_user_id` cho mở kỳ (`inventory-period-input-checker-user-id`); i18n enum/reason mới. Các stable ID/nội dung 0.2 khác giữ nguyên.

> **Phạm vi 0.4 (sửa 9 defect QA tìm thấy ở TR-S13-001 3.0, không đổi scope/AC/DDL/route):** (1) drawer kho/SKU có `?id=` là chi tiết read-only (`<screen>-detail-form`, ẩn nút Lưu), `drawer=create` mới là form tạo; (2) select trạng thái dùng toàn bộ enum Java (`InventoryVoucherStatus`, `InventoryStocktakeStatus`) qua `enum.inventory.*` i18n; (3) báo cáo `report=aging` đổi bộ cột sang `sku_code/lot_no/on_hand_qty/bucket` (`alternateColumns`) và thêm nhãn i18n nhóm hạn dùng; (4) context menu `view_card` truyền `sku_id` (không phải `skuId`); (5) bảng tồn dùng tham số `q` đã có hiệu lực từ backend; (6) màn Báo cáo không gọi API khi thiếu `from`/`to`, hiển thị i18n `INV_VALIDATION_REQUIRED`; (7) drawer phiếu xuất có nút `inventory-issue-btn-post` (tách bạch pick/ghi sổ theo DES-API); (8) dòng kiểm kê hiển thị `sku_code`; (9) PATCH trạng thái SKU ghi audit `STATUS_CHANGE`. Mọi ID ổn định mới đều theo `inventory-<screen>-<element>`; i18n vi/en đồng bộ trong cả bundle plugin và resource backend.

> **Phạm vi 0.5 (rework 2, 2026-12-16 — ghi đè đánh giá PASS trước đó, không đổi scope/AC/DDL/route/contract API):** Chủ dự án đánh giá "giao diện sprint 13 hoàn toàn chưa đạt"; `TR-S13-001` 3.1 / `REV-S13-002` 1.0 bị coi là bằng chứng vô hiệu về trải nghiệm (giữ trong lịch sử để đối chiếu). Bản 0.5 bổ sung contract **nhìn thấy được** cho BUG-365..369 / REFACTOR-13 / TASK-665: (a) chuỗi flex/chiều cao host→shell→screen→data-view→scroll→footer; (b) sticky table đo bằng **cuộn thật** với vùng scroll duy nhất `.inventory-table-scroll`; (c) mobile 390×844 (sidebar, tab strip, horizontal scroll, nowrap/ellipsis, badge 1 dòng, touch `>=40px`, safe-area); (d) density/typography bám token shared + đối chứng catalog; (e) drawer padding/safe-area/zIndex; (f) route deep-link segment số nhiều + so sánh đúng segment; (g) FEFO/FIFO `labelKey` i18n + strategy vào URL; (h) stable ID giữ nguyên, bỏ fallback `unknown-<index>`. Mọi mo tả là **thiết kế mục tiêu chưa kiểm chứng**; QA đo/thêm ảnh vào `TR-S13-001` bản mới. Chi tiết §11–§12. **DES-API giữ nguyên 0.4, không đổi contract** (§12.4).

> **Bổ sung tại chỗ (cùng bản 0.5, 2026-12-16 — không đổi scope/AC/route/DDL/contract API):** (1) thêm §11.9 "Ngôn ngữ thị giác đối chứng" theo BUG-372, nguồn workflow kiểm chứng độc lập `wf_c205d2f7-330` + ảnh đối chứng thật S05/S07/inventory; (2) **hiệu chỉnh §12.3** — ảnh TR cũ `rework-2026-12-15/FL-01-step-01-mo-danh-muc-kho-desktop.png` là **ảnh thật, đúng viewport 1440×1000, đúng màn "Danh mục kho"**, KHÔNG giả tạo/KHÔNG sai route; ảnh **sai route** là ảnh chẩn đoán **mới** `diagnosis-2026-12-16/inventory-warehouse-desktop.png` (script dùng `/warehouse` số ít → fallback `/stock`); TR 3.1 vô hiệu vì assertion route lỏng (`includes()` khớp cả `/warehouses`) + QA bỏ qua badge gập dòng/khoảng trống dù ảnh đã thể hiện; (3) đưa BUG-370 (route số ít), BUG-371 (touch target thiếu id), BUG-372 (visual language) vào input/truy vết §12.1. Giữ nguyên số phiên bản 0.5 và kết luận `Design Ready — Self-reviewed; reviewer độc lập Pending`.

> **Bổ sung tại chỗ thứ hai (cùng bản 0.5, 2026-12-16 — sau `TR-S13-001` 4.0 Fail):** thêm §11.10 "Đính chính sau TR 4.0" cho **BUG-373..377** (nguồn: `TR-S13-001` 4.0 `Fail`, 5 item trong `07_items/`, `.tmp/s13-rework2-visual-metrics.json`, `.tmp/s13-rework2-browser-results.json`, ảnh `08_testing/evidence/rework2-2026-12-16/`); cập nhật truy vết §12.1, tiêu chí §12.2 và trạng thái §13. **Không đổi** scope/AC `CONF-S13-001` 1.0, route config, DDL/migration hay contract API — **DES-API-S13-001 giữ 0.4**; không đổi số phiên bản 0.5. Các con số trong §11.10 là hiện trạng sai đã đo, thiết kế đích chưa kiểm chứng; QA retest trong cùng TR canonical.

---

## 1. Lịch Sử Phiên Bản & Quyết Định Chính

| Phiên bản | Ngày | Tác giả | Nội dung |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-15 | `sdlc-architect` | Thiết kế UI ban đầu: route/query state, 10 màn hình, stable ID cơ sở, i18n key mẫu, hành trình Desktop/Mobile. Đã triển khai một phần; QA v2.1 phát hiện UI lệch chuẩn, tiếng Việt mất dấu, raw key/param. |
| 0.2 | 2026-12-15 | `sdlc-architect` | Rework theo yêu cầu Chủ dự án (`00_READING_GUIDE.md` §7) và BUG-348/349/350/351, REFACTOR-12, TASK-664: bỏ chrome trùng Core, chốt bộ `@shared/*`, bố cục/CSS mobile-only, tiếng Việt có dấu toàn bộ, chốt `COMMON_*` và `PLUGIN_INVENTORY_TITLE`, cập nhật stable ID, bổ sung contract QA ảnh từng bước. Giữ ID `DES-UI-S13-001`, giữ nguyên scope/AC `CONF-S13-001` 1.0. |
| 0.3 | 2026-12-15 | `sdlc-architect` | Bổ sung contract UI cho DES-API 0.3 / BUG-352..355: issue drawer gọi `/issues/{id}/lines` + dùng `actual_qty`; transfer column key `from_warehouse_code`/`to_warehouse_code` (stable ID header đổi theo); unlock period input `inventory-period-input-checker-user-id` (+ reason) và SoD error; i18n `enum.inventory.period_status.*`, `enum.inventory.active_status.*`, key field mới; audit drawer mapping `auditEntityType`/UUID id; `BinDto` dùng `is_frozen`/`is_default`/`name`. Không đổi scope/AC, không đổi DDL/route; các ID 0.2 khác giữ nguyên. |

| 0.4 | 2026-12-16 | `sdlc-architect` | Sửa 9 defect QA (TR 3.0): drawer master-data read-only khi có `?id=`, select trạng thái full enum, cột động `report=aging`, `sku_id` đúng khi vào thẻ kho từ context menu, `q` tồn kho có hiệu lực, chặn gọi XNT thiếu khoảng thời gian, nút ghi sổ phiếu xuất tách khỏi Pick, dòng kiểm kê hiện `sku_code`, audit PATCH SKU status. Không đổi scope/AC/DDL/route. |
| 0.5 | 2026-12-16 | `sdlc-architect` | **Rework 2** theo chỉ đạo Chủ dự án (ghi đè PASS `TR-S13-001` 3.1 / `REV-S13-002` 1.0). Bổ sung contract nhìn thấy được: chuỗi flex/chiều cao host→shell→screen→data-view→scroll→footer, sticky bằng cuộn thật (vùng scroll duy nhất `.inventory-table-scroll`), mobile 390×844 (tab strip/sidebar/horizontal scroll/nowrap/safe-area/touch), density typography đối chứng catalog, drawer padding/safe-area/zIndex, route segment số nhiều + so sánh đúng segment, FEFO/FIFO `labelKey` + strategy vào URL, bỏ fallback ID `unknown-<index>`; bảng truy vết BUG-365..369/REFACTOR-13/TASK-665; tiêu chí ảnh đối chứng trước/sau + sprint chuẩn (ảnh lịch sử ghi rõ không phải runtime). Giữ ID `DES-UI-S13-001`, giữ nguyên scope/AC `CONF-S13-001` 1.0, không đổi DDL/route/contract API (DES-API giữ 0.4). |

**Quyết định chốt trong 0.2:**

1. **D-UI-02.1 (Shell):** plugin shell **không** render `inventory-topbar`/`app-language-switcher`; chỉ render nội dung route + điều hướng nội bộ 10 màn hình (`inventory-navbar`) + `app-context-menu`. Core host đã sở hữu topbar, ngôn ngữ, theme, user menu.
2. **D-UI-02.2 (Nav nội bộ):** dùng **`app-tab-strip`** cho thanh 10 màn hình (route-backed) thay `app-section-nav variant="bar"` của 0.1, vì `app-tab-strip` có sẵn `hostId`/`tabIdPrefix` sinh ID ổn định cho từng tab và cuộn ngang trong container (`overflow-x-auto`), không cần sửa shared.
3. **D-UI-02.3 (Bộ control):** mọi input/select/textarea/button/toggle/tab/drawer/table dùng component `@shared/*`; cấm control native tự dựng (trừ ngoại lệ ghi rõ ở §4.1).
4. **D-UI-02.4 (CSS):** bỏ override toàn cục `.inventory-embed button/input/select/a { min-height/min-width: 2.5rem }`; chỉ áp dụng touch floor trên viewport mobile (`@media (max-width: 639px)`) cho phần tử plugin-owned; desktop giữ mật độ `text-xs`/`p-1.5`/`p-2`, checkbox/toggle không phình 40px.
5. **D-UI-02.5 (`COMMON_*`):** giữ các key `COMMON_*` **trong** dictionary plugin (vì `plugin-main.ts` thay dictionary Core trong app injector), nhưng **đồng bộ nguyên văn giá trị + placeholder với Core** cho mọi key Core có; key chỉ plugin dùng giữ giá trị tiếng Việt có dấu. `InventoryDataViewComponent` truyền đúng `{ total: totalItems() }`; `app-pagination` dùng `{page}`/`{total_pages}`/`{total}`.
6. **D-UI-02.6 (`title_key`):** `plugin.json` chuyển cả 2 screen sang **`PLUGIN_INVENTORY_TITLE`** (vi: "Quản lý kho"); thêm key này vào **tất cả 13 locale** Core web + mobile và plugin vi/en; giữ `inventory.section.title` làm alias tương thích, không còn là `title_key` của manifest.
7. **D-UI-02.7 (Tiếng Việt):** toàn bộ `vi.json` (web + backend resource) viết lại tiếng Việt có dấu đầy đủ, `en.json` parity 1-1, không emoji, thuật ngữ thống nhất §7.5.
8. **D-UI-02.8 (QA):** `TR-S13-001` canonical duy nhất tăng version, mỗi luồng end-to-end có actual/expected và **ảnh full-viewport từng bước** trên dữ liệu thật PG/Redis, Desktop `1440×1000` + Mobile `390×844`, `overflow=0`, 0 `console.error`, 0 raw key, touch plugin-owned `>=40px` trên mobile.

**Quyết định chốt bổ sung trong 0.3 (theo DES-API 0.3):**

1. **D-UI-03.1 (Issue lines):** drawer xuất kho gọi `GET /issues/{id}/lines` (List `{ items }`) sau `GET /issues/{id}`, hiển thị mỗi dòng theo `id` ổn định; gửi `line_id = items[].id` vào `/pick`; hiển thị `sku_code` nếu có (fallback `sku_id`). Ô nhập số lượng nhặt vẫn là `inventory-issue-input-picked-qty-<lineId>`; sau pick đọc `actual_qty` (không có key `picked_qty`).
2. **D-UI-03.2 (Transfer columns):** cột bảng chuyển kho đổi key từ `from_warehouse_id`/`to_warehouse_id` sang `from_warehouse_code`/`to_warehouse_code` (API vẫn giữ id). Header ID mới: `inventory-transfer-list-table-col-from_warehouse_code` và `inventory-transfer-list-table-col-to_warehouse_code`; ID cũ `...-col-from_warehouse_id`/`...-col-to_warehouse_id` bị bỏ — QA dùng ID mới, chấp nhận thay đổi theo DES-UI 0.2 `app-table` quy tắc `<tableId>-col-<key>`.
3. **D-UI-03.3 (Period unlock):** drawer khóa kỳ bổ sung input bắt buộc cho mở kỳ: `inventory-period-input-unlock-reason` (lý do; label `inventory.period.field.unlock_reason`) và `inventory-period-input-checker-user-id` (UUID người duyệt khác maker/actor; label `inventory.period.field.checker_user_id`). `unlockPeriod()` gửi `{ reason, checker_user_id }`; lỗi `SOD_VIOLATION`/`INV_VALIDATION_REQUIRED` hiển thị qua `inventory.error.<CODE>` tại `inventory-toast-error`; cột/badge trạng thái kỳ dùng `enum.inventory.period_status.ACTIVE|UNLOCKED`.
4. **D-UI-03.4 (Audit drawer mapping):** thêm `auditEntityType` vào `InventoryScreenConfig` theo bảng mapping tại §8.6; chỉ gửi `entity_id` khi là UUID hợp lệ; màn không có entity type đơn (`stock`, `stock-card`, `reports`) mở drawer toàn cục bỏ cả `entity_type`/`entity_id`. `auditTab` vẫn đồng bộ URL; 3 tab hiển thị field thật từ `AuditLogDto` (`event_id`, `action`, `actor`, `created_at`, `field`/`before_value`/`after_value`, `lineage`), empty state khi không có bản ghi, không bịa dòng.
5. **D-UI-03.5 (DTO fields & enum):** Warehouse/SKU dùng `status` + `enum.inventory.active_status.*` (giữ hiển thị `branch_name`/`base_uom`/`category_name` nếu có, rỗng nếu backend omitted); stock dùng `warehouse_code`/`sku_code`/`sku_name`/`lot_no`; stocktake dùng `warehouse_name`, `snapshot_at` khớp; stock-card dùng `balance_before`/`balance_after`; XNT dùng `sku_code`; `BinDto` dùng `name`/`is_frozen`/`is_default` (bỏ field TS `frozen`). Không đổi stable ID ngoài D-UI-03.2.

---

## 2. Nguyên Tắc UI Bắt Buộc

- **Anti-Modal & Route-Driven State**: cấm popup Modal lập/sửa phiếu; dùng Nested Routes + Stacked Drawer + Split-View. Mọi tab/filter/sort/page/size/drawer/auditTab/**cột ẩn-hiện-thứ tự** đồng bộ 2 chiều lên URL (F5, deep-link, Back/Forward khôi phục 100%); cấm truth nằm thuần `signal()` cục bộ. Cơ chế `op:route-change` và `route` input của shell giữ nguyên.
- **Data View & Sticky Table**: mọi màn hình dữ liệu dùng `@shared/*` Table (không thư viện ngoài) — cố định `thead`/footer (chỉ vùng `tbody` cuộn), lọc đa tiêu chí, sort, ẩn/hiện cột, đổi thứ tự cột, chọn `20/50/100/200` dòng/trang, lưu preference, **Context Menu chuột phải đầy đủ** + fallback mobile `>=40px`.
- **High Density & Sharp**: `text-xs`/`text-sm`, `p-1`/`p-1.5`/`p-2`, `gap-1`/`gap-1.5`/`gap-2`, `rounded-none`/`rounded-sm`, `border border-default`, `bg-surface`/`text-ink`; không banner/subtitle mô tả dài — dùng icon ngữ nghĩa + tooltip đã i18n.
- **100% i18n & Zero-Emoji**: mọi nhãn, placeholder, tooltip, `aria-label`, enum status, chuỗi nội suy (`params`) qua `TranslatePipe`/`I18nService` từ `vi.json`/`en.json`; **0 emoji Unicode**; icon là `app-icon`/SVG độc lập.
- **Stable ID Invariant (Mục 8)**: mọi root/control/phần tử dữ liệu có `id` ASCII `kebab-case` `<plugin|module>-<screen>-<element>[-<key>]`, prefix `inventory-`. Component shared nhận input chuyên biệt `inputId`/`buttonId`/`panelId`/`hostId`/`tabIdPrefix`, **cấm** truyền input tên `id` hoặc tự sinh ID ngẫu nhiên/theo index/text hiển thị. Chi tiết §6.
- **Drawer Footer**: `<div drawer-footer>` chỉ là layout `flex items-center gap-2`; **cấm** `bg-*`/`border-t`/`p-*` bên trong (vỏ `app-drawer` đã có nền + viền).
- **Dual-Mode**: Desktop `>=1280px` đầy đủ; Mobile web/Ionic emulation `390×844px`, `overflow=0`, phần tử plugin-owned `>=40px`, safe-area, 0 `console.error`, ảnh nghiệm thu nhúng TR canonical.

---

## 3. Shell & Chrome (`plugin-shell`)

### 3.1. Quyết định bỏ chrome trùng Core (BUG-349)

`inventory-plugin-shell.component.html` hiện render `inventory-topbar` + `app-language-switcher` bên trong plugin, trong khi Core host (`settings-layout`) đã có `app-topbar` (ngôn ngữ/theme/user menu). Các plugin catalog/employee/attendance/workflow chỉ render nội dung + `app-context-menu`.

**Target shell:**

- Host `<op-inventory-app id="inventory-root">` (giữ nguyên).
- Root `<div id="inventory-shell" class="inventory-embed flex h-full min-h-0 flex-col bg-surface text-ink">`.
- **Bỏ hẳn** khỏi template/import: `inventory-topbar`, `app-language-switcher` (`LanguageSwitcherComponent`).
- Thanh điều hướng nội bộ 10 màn hình: wrapper `<nav class="inventory-nav-scroll shrink-0 overflow-x-auto border-b border-default bg-surface" [attr.aria-label]="'PLUGIN_INVENTORY_TITLE' | translate">` chứa `<app-tab-strip hostId="inventory-navbar" tabIdPrefix="inventory-navbar" [tabs]="navTabs" [activeId]="activeScreen()" (activeChange)="onScreenChange($event)" />`.
  - `hostId="inventory-navbar"` giữ ID gốc của thanh nav; `tabIdPrefix="inventory-navbar"` sinh ID tab `inventory-navbar-tab-<screenKey>`.
  - `navTabs: TabItem[]` 10 mục cố định thứ tự: `warehouses`, `skus`, `stock`, `receipts`, `issues`, `transfers`, `stocktakes`, `stock-card`, `reports`, `period-locks`; `labelKey` lần lượt dùng `inventory.warehouse.title`, `inventory.sku.title`, `inventory.stock.title`, `inventory.receipt.title`, `inventory.issue.title`, `inventory.transfer.title`, `inventory.stocktake.title`, `inventory.context.view_card`, `inventory.report.xnt.title`, `inventory.period.title`.
  - `activeScreen()` là **derived state** từ `Router.url` (đoạn path đầu tiên; rỗng/`/` → `stock`), không phải truth cục bộ. Click tab gọi `router.navigate(['/' + screenKey])` qua `onScreenChange`; `NavigationEnd` hiện hữu tiếp tục phát `op:route-change` cho Core, giữ nguyên `route` input, `DEFAULT_ROUTE='/stock'`, `HOST_PREFIX='/apps/inventory'`, `emitPluginRouteChange`, `emitResize`.
  - Responsive: `app-tab-strip` có `overflow-x-auto` và tab `shrink-0`; trên `390×844` nav cuộn ngang trong wrapper, không làm tràn document (`overflow=0`). CSS mobile nâng `min-height:2.5rem` cho tab (§4.3).
- Khu vực route: `<div class="min-h-0 flex-1 overflow-hidden"><router-outlet /></div>` (không cuộn document, cuộn bên trong màn hình/bảng).
- `<app-context-menu [panelId]="'inventory-context-menu'" />` giữ nguyên, mount 1 lần ở shell.
- Inputs host giữ nguyên: `route`, `apiBaseUrl`, `readOnly` (class `inventory-embed` là marker scope CSS; không còn override kích thước toàn cục).

### 3.2. Không render trùng chrome

- Không thêm `app-topbar`, `app-language-switcher`, `app-theme-switcher`, `app-user-menu` trong plugin shell/screen.
- Plugin chỉ render title/heading cấp module và action nghiệp vụ; ngôn ngữ/theme/user/full sidebar do Core host đảm nhiệm.
- Nếu standalone (`plugin-index.html`) không có Core host, vẫn không tự thêm chrome; chỉ phục vụ dev rà soát UI plugin.

---

## 4. Bộ Component Bắt Buộc & Layout Chuẩn (BUG-349 / REFACTOR-12)

### 4.1. Mapping control → `@shared/*`

Cấm native `<input>`, `<select>`, `<textarea>`, `<button>` tự dựng trong template inventory (ngoại lệ duy nhất: checkbox ẩn bên trong shared `app-table-columns` do chính shared sở hữu; input file nếu có cũng phải nằm trong flow được chấp thuận và không thêm trong rework này). Mọi component giữ `templateUrl` trỏ file `.html` riêng (cấm inline `template:`); không dùng native `fetch()` (dùng `InventoryApiService`/`HttpClient` của `@shared`); không viết `.spec.ts`; không thêm thư viện UI ngoài.

| Loại UI | Component bắt buộc | Input/Output & hợp đồng | ID & accessibility |
| :--- | :--- | :--- | :--- |
| Text / number / date input (filter, form drawer) | `app-sharp-input` | `[inputId]`, `[type]="'text'\|'number'\|'date'"`, `[label]`, `[placeholder]`, `[value]`/`(valueChange)` hoặc `[(value)]`, `[required]`, `[disabled]`, `[error]` | `inputId` tường minh **không đổi** theo lần render; `label`/`placeholder` đều là key đã dịch. Không dùng input `id`. |
| Select (filter trạng thái/loại/kho/chế độ) | `app-sharp-select` | `[inputId]`, `[options]="SelectOption[]"` (`{ value, labelKey }`), `[label]`, `[value]`/`(valueChange)` | `inputId` tường minh; option dùng `labelKey` i18n, cấm literal label chưa dịch. |
| Textarea (lý do/nhận xét) | `app-sharp-textarea` | `[inputId]`, `[label]`, `[placeholder]`, `[rows]`, `[value]`/`(valueChange)` | `inputId` tường minh. |
| Toggle/boolean filter (`below_min`, `near_expiry`, `blind`, chính sách) | `app-sharp-toggle` | `[buttonId]`, `[checked]`/`(checkedChange)` hoặc `[(checked)]`, `[ariaLabel]` (key dịch), `[title]` (key dịch), `[size]`: `'sm'` desktop, `'touch'` mobile (hoặc CSS mobile bảo đảm hitbox `>=40px`); **không** dùng `inputId` vì toggle là `<button role="switch">` | ID đặt trên native button `#<buttonId>`; desktop giữ track nhỏ (16×28), không phình ô vuông 40px. |
| Nút/action (toolbar, row action, drawer footer, close) | `app-sharp-button` | `[buttonId]`, `size="sm"`, `shape="sharp"`, `[variant]` token `ColorVariant` (`primary` hành động chính, `outline`/`secondary` phụ, `ghost` icon, `danger` phá hủy), `(clicked)` | `buttonId` tường minh. Nút chỉ icon: bọc `<app-icon [decorative]="true">` + `<span class="sr-only">{{ key \| translate }}</span>` (tên truy cập); tooltip `[title]` key dịch trên nút/nhãn. |
| Tab view (stock `by-sku/by-lot/by-serial`) & tab audit drawer (`approval/diff/lineage`) | `app-tab-strip` | `[hostId]`, `[tabIdPrefix]`, `[tabs]="TabItem[]"` (`{id, labelKey}`), `[activeId]`, `(activeChange)` | Root `hostId`; tab id `<tabIdPrefix>-tab-<id>`. `activeId` lấy từ URL query/state, không local-only. |
| Bảng dữ liệu | `app-table` | `[tableId]`, `[columns]`, `[rows]`, `[loading]`, `[emptyKey]`, `[contextMenuItems]`, `[sortField]`, `[sortDirection]`, `(sortChange)`; template row có `let-row` | `tableId` = `inventory-<prefix>-list-table`; sticky thead do shared; wrapper `.inventory-table-scroll` chỉ cuộn vùng này. |
| Ẩn/hiện & đổi thứ tự cột | `app-table-columns` | `[columns]="TableColumnOption[]"` (`{key,labelKey}`), `[order]`, `[hidden]`, `[buttonId]`, `[panelId]`, `[itemIdPrefix]`, `(orderChange)`, `(hiddenChange)` | Trigger/panel/item sinh ID ổn định; nút reset cột dùng `app-sharp-button` (`buttonId`). |
| Phân trang & số dòng/trang | `app-pagination` | `[paginationId]`, `[page]`, `[size]`, `[totalItems]`, `[totalPages]`, `[pageSizeOptions]`, `(pageChange)`, `(pageSizeChange)` | Root `paginationId`; con `-size`, `-prev`, `-label`, `-next` do shared sinh; nằm ngoài vùng cuộn tbody (footer dính). |
| Badge trạng thái / enum | `app-badge` | `[badgeId]`, `[variant]` từ `ColorVariant` (`statusVariant()`), `[shape]` theo theme (mặc định sharp) | `badgeId` = `<tableId>-badge-<colKey>-<rowKey>`. |
| Loading | `app-skeleton` | `[skeletonId]`, `variant`, `width`, `height` | ID ổn định; `aria-busy`/loading state trên vùng chứa. |
| Icon | `app-icon` | `name` từ `IconName`, `size`, `decorative`, `labelKey`/`hostId` khi cần | Không chèn emoji/unicode vào nhãn; icon tách khỏi chuỗi dịch. |
| Drawer (form/chi tiết/Audit, xếp chồng) | `app-drawer` | `[panelId]`, `[isOpen]`, `[title]` đã dịch, `[width]`, `[zIndex]`, `(close)`; footer dùng `<div drawer-footer class="flex items-center gap-2">` với `app-sharp-button` | `panelId` giữ theo màn hình; con `-title`, `-close` do shared sinh; Audit `zIndex=60` xếp trên drawer chi tiết `zIndex=50`. |
| Context Menu chuột phải/fallback mobile | `app-context-menu` + `ContextMenuService` | `[panelId]="'inventory-context-menu'"` ở shell; item `ContextMenuItem { id, labelKey, icon, disabled, disabledReasonKey, danger, action }` | Item ID `inventory-<prefix>-context-menu-<idSuffix>`; đóng bằng `Esc`/click ngoài; tự tránh mép viewport do shared. Mobile: nút row-menu `>=40px` mở menu tại vị trí nút. |

**Dùng `app-filter-strip`?** Không dùng trong rework này cho filter form; filter nhiều tiêu chí cần nhập số/text/select/toggle nên dùng layout grid/wrap với control shared. Chỉ dùng `app-tab-strip` cho tab view/audit.

### 4.2. Layout chuẩn màn hình (bám pattern catalog/employee/workflow)

1. **Root màn hình** (`app-inventory-list-screen`): `<section [id]="hostId()" class="flex h-full min-h-0 flex-col overflow-hidden bg-surface text-xs text-ink">` — `hostId()` = `inventory-<prefix>-screen`; thân dùng `app-inventory-data-view` với `[hostId]="'inventory-' + idPrefix()"`.
2. **Header gọn** (`inventory-<prefix>-toolbar`): `flex shrink-0 flex-wrap items-start justify-between gap-2 border-b border-default bg-surface px-2 py-1.5`; trái: `h1#inventory-<prefix>-title` (`text-sm font-semibold uppercase tracking-wider text-ink`) + icon `info`/`help-circle` bọc tooltip đã dịch (`inventory-<prefix>-sticky-info`, `title` key `inventory.tooltip.sticky`); phải: action buttons `app-sharp-button` (`size="sm"`, `shape="sharp"`). **Không** có banner/subtitle mô tả dài.
3. **Tab view** (chỉ stocktake/stock nếu có `config.tabs`): đặt ngay dưới header hoặc dưới filter, dùng wrapper không tràn; `app-tab-strip` với `hostId="inventory-<prefix>-tabs"`, `tabIdPrefix="inventory-<prefix>"` (stock: root `inventory-stock-tabs`, tab `inventory-stock-tab-by-lot`...).
4. **Vùng filter**: `grid grid-cols-1 gap-1.5 p-2 sm:grid-cols-2 lg:flex lg:flex-wrap lg:items-end` cho control shared; search/select/toggle/column chooser/reset/refresh nằm trong cùng row responsive, wrap gọn trên mobile; không ép chiều cao 40px trên desktop.
5. **Vùng bảng**: `<div [id]="hostId() + '-scroll'" class="inventory-table-scroll min-h-0 flex-1">` bọc `app-table`. Chỉ vùng này `overflow:auto`; `thead` sticky top, footer là khối `shrink-0` riêng ngay dưới, không nằm trong vùng cuộn.
6. **Footer dính** (`inventory-<prefix>-footer`): `flex shrink-0 flex-wrap items-center justify-between gap-2 border-t border-default bg-surface px-2 py-1 text-xs text-muted`; trái: span `inventory-<prefix>-total` với `{{ 'COMMON_TOTAL_ITEMS' | translate: { total: totalItems() } }}`; phải: `app-pagination` (`[paginationId]="hostId() + '-pagination'"`). Không tự dựng nút phân trang.
7. **Drawer form**: nội dung form `space-y-1.5`, desktop có thể `grid gap-1.5 sm:grid-cols-2`; trường dùng `app-sharp-input/select/textarea/toggle`; footer chỉ layout `flex items-center gap-2`, nút `app-sharp-button` (`primary` lưu, `outline` đóng). Drawer chi tiết + Audit xếp chồng (`zIndex` 50/60), không Modal.
8. **Feedback**: giữ ID `inventory-toast-success` / `inventory-toast-error` (`role="status"`/`role="alert"`), nội dung từ `i18n.t(code)`/`inventory.error.<CODE>`; có nút đóng dùng `app-sharp-button` với `buttonId="inventory-toast-error-close"`/`inventory-toast-success-close`; không hardcode tiếng Việt/Anh trong TS/HTML.
9. **Trạng thái**: loading dùng `app-table [loading]` + `app-skeleton`; empty dùng `emptyKey` (`COMMON_NO_DATA` hoặc `inventory.common.empty`) và ID `inventory-empty-state`/`<tableId>-empty`; lỗi API hiện toast + `inventory.error.<CODE>`; không có quyền cost thì DTO/API đã bỏ `unit_cost`/`stock_value`, UI không render cột đó.
10. **Zero-Emoji**: mọi icon thay emoji; không dùng `+` text như biểu tượng thay icon? Nút tạo mới dùng `<app-icon name="plus">` + nhãn chữ đã dịch.

### 4.3. CSS plugin (`plugins/inventory/web/src/styles.css`)

**Bỏ hoàn toàn** rule toàn cục:

`ảnh hưởng xấu cần xóa: .inventory-embed button, [role='button'], a, summary, select, input { min-height: 2.5rem; min-width: 2.5rem }` (hiện áp mọi viewport làm checkbox `h-4 w-4` phình 40×40 và toolbar/header cao bất thường trên desktop).

Target CSS:

- Giữ `@import '../../../../src/frontend/web/src/styles.css';` và `@source './';`.
- Desktop (`>=640px`): **không** đặt `min-height/min-width` toàn cục cho control; kích thước do component shared quyết định (`app-sharp-button size="sm"` ≈ 28–32px, `app-sharp-input/select` cao 32px `h-8`, `app-sharp-toggle size="sm"` 16×28, checkbox cột 16px).
- Mobile (`@media (max-width: 639px)`), chỉ scope trong `.inventory-embed` (plugin-owned, không đụng Core chrome):
  - `.inventory-embed button, .inventory-embed a[href], .inventory-embed [role='button'], .inventory-embed [role='tab'], .inventory-embed select, .inventory-embed input, .inventory-embed textarea { min-height: 2.5rem; }`
  - Các phần tử chỉ icon/checkbox/toggle cần `min-width: 2.5rem`: `.inventory-embed button:has(> app-icon:only-child), .inventory-embed app-table-columns input[type='checkbox'], .inventory-embed app-sharp-toggle button { min-width: 2.5rem; min-height: 2.5rem; }` (fallback nếu không dùng `size="touch"`); checkbox lọc trong drawer/toggle cũng theo rule này.
  - Ưu tiên `app-sharp-toggle` `size="touch"` trên mobile qua responsive signal (`matchMedia('(max-width: 639px)')`) hoặc để CSS trên bảo đảm hitbox; desktop luôn `size="sm"` để không phình.
  - Không dùng selector `#id` trong CSS (ID chỉ cho QA/a11y); style qua class `.inventory-table-scroll`, `.inventory-nav-scroll`, `.inventory-embed` hoặc token shared.
- Giữ sticky/overflow:
  - `.inventory-table-scroll { min-height: 0; overflow: auto; overscroll-behavior: contain; -webkit-overflow-scrolling: touch; }`
  - `.inventory-table-scroll thead th { position: sticky; top: 0; z-index: 10; background: var(--color-surface-muted, #f5f5f5); }`
  - `.inventory-table-scroll tfoot { position: sticky; bottom: 0; z-index: 10; }` (nếu có `tfoot` tổng hợp).
- `overflow = 0` tại `390×844`: nav cuộn trong wrapper; table cuộn trong `.inventory-table-scroll`; root/shell `min-h-0`, không đặt `min-width` lớn trên control; drawer dùng `w-screen max-w-xl`/`max-w-2xl` (đã có `max-w-full` trong shared).
- Không sửa `src/frontend/shared/**`; không cài thư viện ngoài; không viết `.spec.ts`.

---

## 5. Route & Query State (giữ nguyên cơ chế)

Base mount: Core shell route `/apps/inventory` → Web Component `<op-inventory-app id="inventory-root">`. Route con (Nested):

| Route (Desktop) | Màn hình | Query params đồng bộ URL |
| :--- | :--- | :--- |
| `/apps/inventory/warehouses` | Kho & cây Zone/Rack/Bin | `?tab=list\|tree&warehouseId=...&status=...&q=...&page=0&size=20&sort=code,asc&drawer=warehouse\|bin&id=...` |
| `/apps/inventory/skus` | Danh mục SKU & Multi-UoM | `?trackingMode=...&categoryId=...&q=...&page&size&sort&drawer=sku&id=...` |
| `/apps/inventory/stock` | Tồn 5 chỉ số / Lô / Serial | `?warehouseId=...&view=by-sku\|by-lot\|by-serial&belowMin=true&nearExpiry=true&sort=availableQty,asc&page&size&drawer=stock-card\|audit&skuId=...` |
| `/apps/inventory/receipts` | Nhập kho + QC + Backorder (Split-View) | `?status=...&voucherType=...&warehouseId=...&page&size&drawer=receipt&id=...` |
| `/apps/inventory/issues` | Xuất kho / Giữ hàng / Picking | `?type=...&status=...&drawer=issue\|reservation&id=...` |
| `/apps/inventory/transfers` | Chuyển kho 1 & 2 bước | `?direction=incoming\|outgoing&status=IN_TRANSIT&page&size&drawer=transfer&id=...` |
| `/apps/inventory/stocktakes` | Kiểm kê / Blind Count | `?stocktakeId=...&blind=true&tab=lines\|review&page&size&drawer=stocktake` |
| `/apps/inventory/stock-card` | Thẻ kho | `?from=...&to=...&warehouseId=...&skuId=...&lotId=...&page&size` |
| `/apps/inventory/reports` | XNT / Aging / Export | `?report=xnt\|aging&from&to&warehouseId&skuId&page&size&format=csv\|xlsx` |
| `/apps/inventory/period-locks` | Khóa kỳ | `?tab=locks&page&size&drawer=period` |
| (drawer chồng) | Audit & Lineage | `?drawer=audit&auditTab=approval\|diff\|lineage&entityType=...&entityId=...` |
| (drawer chồng) | Print & Email (S16) | `?drawer=doc-output&templateId=...&format=pdf\|docx\|xlsx&labelMm=50x30` |

Mobile route (Ionic): `/apps/inventory/m/scan`, `/m/receiving?receiptId=...&idempotencyKey=...`, `/m/picking?issueId=...`, `/m/transfer-receive?transferId=...`, `/m/count?stocktakeId=...&blind=true` (thuộc P1/backlog — `Not Run` nếu chưa triển khai). Mọi màn hình đọc query params từ `ActivatedRoute` và ghi ngược qua `router.navigate([], { queryParams: {...}, queryParamsHandling: 'merge' })`; state cột (`order`, `hidden`) vẫn ưu tiên URL rồi `localStorage` theo `InventoryListStateService`.

---

## 6. Danh Mục Màn Hình Desktop vs Mobile

| Màn hình | Desktop (`>=1280px`) | Mobile (`390×844px`) | AC |
| :--- | :--- | :--- | :--- |
| Kho/Zone/Rack/Bin & SKU | Đầy đủ Sticky Table + Drawer + cây | Chỉ tra cứu & quét mã xem nhanh | AC-03 |
| Tồn 5 chỉ số/Lô/Serial | Sticky Table + ẩn/hiện/đổi cột + Context Menu | Thẻ gọn + Action Sheet `>=40px` | AC-04, AC-18 |
| Nhập kho/QC/Backorder | Split-View lập phiếu + Drawer QC | Quét Barcode/Lot/Serial, nhập thực nhận | AC-05 |
| Giữ hàng & Xuất FEFO/FIFO/Serial | Drawer quản lý reservation + Picking list | Xem Picking theo Bin + quét xuất | AC-06, AC-08 |
| Chuyển kho 1/2 bước | Đầy đủ + In-Transit board | Xác nhận xuất chuyển & quét nhận | AC-10 |
| Kiểm kê (Cycle/Blind) | Lập/Phân công/Review/Duyệt | Quét đếm mù + chốt số thực tế | AC-11 |
| Thẻ kho/XNT/Aging/Khóa kỳ | Đầy đủ + Export | Chỉ lịch sử giao dịch gần nhất | AC-13, AC-15 |
| Audit & Lineage | Drawer 3 tab + Export log | Xem lịch sử duyệt gần nhất | AC-21 |
| Form động (plugins/form) | Form Studio + render | Điền form đã publish (`>=40px`) | AC-22 |
| In/Email (document-template S16) | Preview PDF + Batch Print + Email | Xem/Tải PDF, In tem (`>=40px`) | AC-23 |

---

## 7. Stable ID Contract (Mục 8 UI/UX & QA)

Prefix `inventory-`. Mọi ID ASCII `kebab-case` (trừ segment là khóa kỹ thuật DTO/filter key đã được QA dùng — giữ nguyên để tương thích, xem §7.3), không dấu tiếng Việt, không ngẫu nhiên, không theo index mảng khi có khóa nghiệp vụ. QA chọn bằng `#id`.

### 7.1. Control dùng chung & input ID chuyên biệt

| Component `@shared` | Input ID bắt buộc | ID sinh ra | Ghi chú |
| :--- | :--- | :--- | :--- |
| `app-sharp-input` | `inputId` | `<inputId>` trên native `<input>` | Cấm input `id`; thiếu `inputId` coi như lỗi dev. |
| `app-sharp-select` | `inputId` | `<inputId>` trên native `<select>` | Option dùng `labelKey`. |
| `app-sharp-textarea` | `inputId` | `<inputId>` trên native `<textarea>` | Cấm `id`. |
| `app-sharp-toggle` | `buttonId` | `<buttonId>` trên native `<button role="switch">` | Không dùng `inputId`/`id`. |
| `app-sharp-button` | `buttonId` | `<buttonId>` trên native `<button>` | Icon-only kèm text sr-only đã dịch. |
| `app-tab-strip` | `hostId` + `tabIdPrefix` | Root `hostId`; tab `<tabIdPrefix>-tab-<tab.id>` | Dùng cho nav 10 màn hình, view tabs, audit tabs. |
| `app-table-columns` | `buttonId`, `panelId`, `itemIdPrefix` | `<buttonId>`, `<panelId>`, `<itemIdPrefix>-<key>-<toggle\|up\|down>` | Không tự sinh ID từ index. |
| `app-pagination` | `paginationId` | Root `paginationId`; `-size`, `-prev`, `-label`, `-next` | Chỉ render 1 lần/màn hình. |
| `app-table` | `tableId` | Root `tableId`; wrapper `-wrapper`; header `<tableId>-col-<column.key>`; loading `-loading`; empty `-empty` | `column.key` là khóa DTO/ổn định (kể cả `on_hand_qty`); không đổi key để giữ sort/DTO. |
| `app-drawer` | `panelId` | Root `panelId`; `-title`; `-close` | Drawer xếp chồng dùng `panelId` riêng. |
| `app-badge` | `badgeId` | `<badgeId>` trên span | Dùng `ColorVariant`. |
| `app-context-menu` | `panelId` | Root `panelId`; item theo `ContextMenuItem.id` | Item ID do consumer đặt. |
| `app-skeleton` | `skeletonId` | `<skeletonId>` | Decorative `aria-hidden`. |

### 7.2. Shell & shared chrome

| ID | Phần tử | Ghi chú |
| :--- | :--- | :--- |
| `inventory-root` | Host Web Component Core mount | `<op-inventory-app id="inventory-root">` |
| `inventory-shell` | Root bọc plugin | `div` trong shell |
| `inventory-navbar` | Root thanh điều hướng nội bộ | `app-tab-strip hostId`; tab con `inventory-navbar-tab-<screenKey>` |
| `inventory-context-menu` | Panel Context Menu dùng chung | `app-context-menu panelId` |
| `inventory-toast-success` / `inventory-toast-error` | Thông báo sau submit/lỗi | 100% i18n theo `code`; nút đóng `-close` |
| `inventory-empty-state` / `inventory-skeleton` | Empty/loading | Ngoài `<tableId>-empty`/`-loading` của bảng |
| `inventory-topbar` / `inventory-language-switcher` | **Đã bỏ khỏi plugin** (0.1 → 0.2) | Core host sở hữu; không còn render. |

### 7.3. Quy ước ID 10 màn hình + drawer + audit + context menu

Quy tắc chung (với `<prefix>` = `idPrefix` của config):

- Root màn hình: `inventory-<prefix>-screen`.
- DataView host: `inventory-<prefix>`; toolbar `inventory-<prefix>-toolbar`; title `inventory-<prefix>-title`; sticky-info `inventory-<prefix>-sticky-info`; scroll `inventory-<prefix>-scroll`; footer `inventory-<prefix>-footer`; total `inventory-<prefix>-total`; pagination `inventory-<prefix>-pagination`.
- Filter: `inventory-<prefix>-filter-<filter.key>` (giữ nguyên `filter.key` DTO/query để tương thích ID QA cũ, ví dụ `warehouse_id`, `below_min`, `tracking_mode`; nhãn hiển thị vẫn i18n có dấu). Control nhận ID qua `inputId` (input/select), `buttonId` (toggle).
- Action toolbar: `inventory-<prefix>-btn-<action.idSuffix>`; columns `inventory-<prefix>-columns-btn` / `-columns-panel` / item `inventory-<prefix>-columns-<columnKey>-<role>`; reset cột `inventory-<prefix>-btn-reset-columns`; refresh `inventory-<prefix>-btn-refresh`.
- Table: `inventory-<prefix>-list-table`; header `inventory-<prefix>-list-table-col-<column.key>`; row `inventory-<prefix>-list-table-row-<key>` (key = khóa nghiệp vụ đã slug ASCII; composite `warehouse_id-sku_id` cho tồn khi không có id); cell `inventory-<prefix>-list-table-cell-<column.key>-<key>`; badge `inventory-<prefix>-list-table-badge-<column.key>-<key>`; row actions `inventory-<prefix>-row-view-detail-<key>` và `inventory-<prefix>-row-menu-<key>` (nút mở context menu trên mobile/desktop). Không dùng index mảng làm key khi row có khóa nghiệp vụ.
- Tab view: root `inventory-<prefix>-tabs`; tab `<hostId>-tab-<tab.id>` = `inventory-stock-tab-<id>` (stock: `inventory-stock-tabs`, `inventory-stock-tab-by-sku`, `inventory-stock-tab-by-lot`, `inventory-stock-tab-by-serial`).
- Drawer màn hình: root `inventory-<prefix>-drawer-panel`; nút đóng `inventory-<prefix>-drawer-close`; form chi tiết `inventory-<prefix>-detail-form`.
- Context menu item: `inventory-<prefix>-context-menu-<action.idSuffix>`; phần tử con có `action.idSuffix` kebab (`view-card`, `create-issue`, `hold-lot`, `print-label`, `view-detail`, `edit`, `filter-value`, `columns`).

Bảng màn hình (10 màn + drawer/audit):

| Màn hình | Root | Table / filter chính | Drawer / action / context menu |
| :--- | :--- | :--- | :--- |
| Kho (`warehouses`) | `inventory-warehouse-screen` | `inventory-warehouse-list-table`; filter `inventory-warehouse-filter-q`, `-filter-status` | `inventory-warehouse-drawer-panel`; input `inventory-warehouse-drawer-input-code`, `-input-name`, `-input-type`; save `inventory-warehouse-drawer-save`; context menu `inventory-warehouse-context-menu-*`; tree `inventory-warehouse-tree-panel`, node `inventory-warehouse-tree-node-<binId>`; bin row/freeze `inventory-bin-list-row-<binId>` / `inventory-bin-btn-freeze-<binId>` |
| SKU (`skus`) | `inventory-sku-screen` | `inventory-sku-list-table`; filter `inventory-sku-filter-q`, `-filter-tracking_mode` | `inventory-sku-drawer-panel`; input `inventory-sku-drawer-input-code`, `-drawer-input-base-uom`, `-drawer-input-tracking`; save `inventory-sku-drawer-save`; context menu `inventory-sku-context-menu-*` |
| Tồn kho (`stock`) | `inventory-stock-screen` | `inventory-stock-list-table`; filter `inventory-stock-filter-q`, `-filter-warehouse_id`, `-filter-below_min`, `-filter-near_expiry`; tabs `inventory-stock-tabs`, `inventory-stock-tab-by-sku/by-lot/by-serial` | `inventory-stock-drawer-panel`; button `inventory-stock-btn-audit`; context menu `inventory-stock-context-menu-view-card`, `-create-issue`, `-hold-lot`, `-print-label`, `-view-detail`, `-edit`, `-filter-value`, `-columns` |
| Nhập kho (`receipts`) | `inventory-receipt-screen` | `inventory-receipt-list-table`; filter `inventory-receipt-filter-status`, `-filter-voucher_type`, `-filter-warehouse_id` | `inventory-receipt-drawer-panel`; form `inventory-receipt-detail-form`; line `inventory-receipt-line-row-<lineId>`; input `inventory-receipt-input-actual-qty-<lineId>`; buttons `inventory-receipt-btn-receive`, `inventory-receipt-btn-backorder`; context menu `inventory-receipt-context-menu-*` |
| Xuất kho (`issues`) | `inventory-issue-screen` | `inventory-issue-list-table`; filter `inventory-issue-filter-status`, `-filter-voucher_type`; nạp lines qua `GET /issues/{id}/lines` trước khi pick | `inventory-issue-drawer-panel`; strategy select `inventory-issue-filter-strategy`; picking line `inventory-issue-picking-row-<lineId>`; input `inventory-issue-input-picked-qty-<lineId>`; suggestion `inventory-issue-suggestion-row-<lotId-or-skuId>` (không index); button `inventory-issue-btn-pick`; context menu `inventory-issue-context-menu-*` |
| Chuyển kho (`transfers`) | `inventory-transfer-screen` | `inventory-transfer-list-table`; cột dùng `from_warehouse_code`/`to_warehouse_code` (header ID `inventory-transfer-list-table-col-from_warehouse_code`, `inventory-transfer-list-table-col-to_warehouse_code`); filter `inventory-transfer-filter-direction`, `-filter-status` | `inventory-transfer-drawer-panel`; buttons `inventory-transfer-btn-dispatch`, `inventory-transfer-btn-receive`; context menu `inventory-transfer-context-menu-*` |
| Kiểm kê (`stocktakes`) | `inventory-stocktake-screen` | `inventory-stocktake-list-table`; filter `inventory-stocktake-filter-status`, `-filter-warehouse_id`, `-filter-blind` | `inventory-stocktake-drawer-panel`; blind notice `inventory-stocktake-blind-notice`, `inventory-stocktake-drawer-blind-notice`; line `inventory-stocktake-line-row-<lineId>`; input `inventory-stocktake-count-input-<lineId>`; buttons `inventory-stocktake-btn-start`, `-btn-review`, `-btn-approve`, `-btn-save-count`; context menu `inventory-stocktake-context-menu-*` |
| Thẻ kho (`stock-card`) | `inventory-stock-card-screen` | `inventory-stock-card-list-table`; filter `inventory-stock-card-filter-from`, `-filter-to`, `-filter-sku_id`, `-filter-warehouse_id` | `inventory-stock-card-drawer-panel`; context menu `inventory-stock-card-context-menu-*` |
| Báo cáo (`reports`) | `inventory-report-screen` | `inventory-report-list-table`; filter `inventory-report-filter-report`, `-filter-from`, `-filter-to`, `-filter-warehouse_id` | `inventory-report-drawer-panel`; button `inventory-report-btn-export` (giữ ID; P0 UI hiện có, export binary ở backlog nếu chưa nối); context menu `inventory-report-context-menu-*` |
| Khóa kỳ (`period-locks`) | `inventory-period-screen` | `inventory-period-list-table`; cột `status` badge dùng `enum.inventory.period_status.*`; filter theo config (nếu có) | `inventory-period-drawer-panel`; buttons `inventory-period-btn-close`, `inventory-period-btn-unlock`; inputs `inventory-period-input-month`, `inventory-period-input-closed-until`, `inventory-period-input-unlock-reason`, `inventory-period-input-checker-user-id`; context menu `inventory-period-context-menu-*` |
| Audit & Lineage (drawer chồng) | — (`app-inventory-audit-drawer`) | Tabs `inventory-audit-tabs`; `inventory-audit-tab-approval`, `-tab-diff`, `-tab-lineage`; timeline `inventory-audit-timeline-<eventId>`; filter `entity_type`/`entity_id` theo mapping §8.6 (`auditEntityType` trong `InventoryScreenConfig`) | Panel `inventory-audit-drawer-panel`; close `inventory-audit-close`; skeleton `inventory-audit-skeleton`; empty `inventory-audit-empty`; `zIndex=60` |
| Print & Email (S16, P1) | — | `inventory-doc-output-drawer-panel`; `inventory-doc-btn-preview`, `-btn-batch-print`, `-btn-email-ncc` | Phụ thuộc `op-doctpl-output-drawer` S16; keep `?drawer=doc-output`; **Not Run** nếu chưa GA |

Reservation UI (`inventory-reservation-*`) và Mobile Ionic `inventory-m-*` (bảng dưới) giữ theo 0.1 ở trạng thái backlog/Not Run nếu chưa triển khai; không đánh Done/Pass.

| ID Mobile (Ionic) | Phần tử | Selector thao tác | AC |
| :--- | :--- | :--- | :--- |
| `inventory-m-scan-screen` / `inventory-m-scan-btn` | Root/button quét | `<ion-button id="inventory-m-scan-btn">` | AC-23 |
| `inventory-m-scan-input` | `ion-input` quét | `#inventory-m-scan-input input` (xuyên shadow) | AC-18 |
| `inventory-m-receiving-screen` / `inventory-m-receiving-btn-confirm` | Nhập thực nhận | `ion-button id`, chạm `>=40px` | AC-05 |
| `inventory-m-picking-screen` / `inventory-m-picking-row-<lineId>` | Soạn hàng xuất | Action Sheet | AC-08 |
| `inventory-m-transfer-receive-btn-confirm` | Nhận chuyển kho | `>=40px` | AC-10 |
| `inventory-m-count-screen` / `inventory-m-count-input-<lineId>` | Đếm kiểm kê mù | `#... input` | AC-11 |
| `inventory-m-action-sheet` / `inventory-m-action-btn-<key>` | Fallback Context Menu (`>=40x40px`, `overflow=0`) | 100% i18n | AC-18 |

### 7.4. Tương thích ID cũ (0.1 / QA v2.1)

| ID trước rework | Trạng thái 0.2 |
| :--- | :--- |
| `inventory-topbar`, `inventory-language-switcher` | **Bỏ** (không còn render); chrome do Core host cung cấp. |
| `inventory-navbar` | Giữ root ID; chuyển từ `app-section-nav` sang `app-tab-strip`; thêm tab `inventory-navbar-tab-<screenKey>`. |
| `inventory-<prefix>-filter-<key>` | **Giữ nguyên công thức** (kể cả key `warehouse_id`, `tracking_mode`, `below_min`, `near_expiry`) — QA cũ chọn được; chỉ đổi control native sang shared và forward `inputId`/`buttonId`. |
| `inventory-<prefix>-list-table`, `...-col-<key>`, `...-row-...` (thực tế do shared/code sinh) | **Giữ** `tableId` và header/row/cell/badge pattern hiện hành (`-list-table-col-`, `-list-table-row-`); 0.1 ghi rút gọn `inventory-<prefix>-list-col-*`/`-list-row-*` được thay bằng ID thực tế trên — QA dùng `#id` theo bảng 7.3. Không tạo alias trùng ID. |
| `inventory-stock-tabs`, `inventory-stock-tab-by-lot`... | **Giữ** (tab-strip với `hostId`/`tabIdPrefix` tương ứng). |
| `inventory-audit-drawer-panel`, `inventory-audit-tab-*`, `inventory-audit-timeline-*` | **Giữ**; audit tab chuyển sang `app-tab-strip` nhưng giữ đúng ID/pattern. |
| `inventory-<prefix>-drawer-panel` / input / button | **Giữ** ID đã nêu ở 0.1/0.2; chỉ đổi control sang shared (`inputId`/`buttonId`). |
| `inventory-toast-success` / `inventory-toast-error` | **Giữ**; bổ sung nút đóng `-close`. |
| `inventory-<prefix>-row-view_detail-...` (nếu code cũ sinh) | Chuẩn hóa kebab `inventory-<prefix>-row-view-detail-<key>`; không dùng `view_detail` trong ID. |
| `inventory-issue-suggestion-row-<index>` | Thay index bằng khóa nghiệp vụ `lot_id` hoặc `sku_id` đã slug; không dùng index. |
| `inventory-transfer-list-table-col-from_warehouse_id` / `-col-to_warehouse_id` | **Thay bằng** `inventory-transfer-list-table-col-from_warehouse_code` / `-col-to_warehouse_code` theo D-UI-03.2 (DES-API 0.3 vẫn trả `from_warehouse_id`/`to_warehouse_id`). QA dùng ID header mới. |
| `inventory-period-input-checker-user-id` / `inventory-period-input-unlock-reason` | **Mới** trong 0.3 (D-UI-03.3); không đổi các ID period hiện có (`inventory-period-input-month`, `-closed-until`, `-btn-close`, `-btn-unlock`). |

---

## 8. i18n, Tiếng Việt Có Dấu & Raw Key (BUG-348 / BUG-351)

### 8.1. File nguồn & parity

| File | Vai trò | Yêu cầu 0.2 |
| :--- | :--- | :--- |
| `plugins/inventory/web/src/i18n/vi.json` | Dictionary bundle web component (`plugin-main.ts` seed + `setDictionary`) | Viết lại **100% tiếng Việt có dấu**, UTF-8, không emoji; key set chốt 322 key (320 hiện có + `PLUGIN_INVENTORY_TITLE` + `inventory.common.empty`). |
| `plugins/inventory/web/src/i18n/en.json` | Dictionary tiếng Anh web | Parity đúng 1-1 key với `vi.json`; tiếng Anh tự nhiên, không còn chuỗi tiếng Việt. |
| `plugins/inventory/src/main/resources/META-INF/resources/i18n/vi.json` | Resource backend serve cho runtime/bundle artifact | Đồng bộ **từng byte giá trị** với web `vi.json`, cùng 322 key; không để bản backend cũ mất dấu. |
| `plugins/inventory/src/main/resources/META-INF/resources/i18n/en.json` | Resource backend English | Đồng bộ **từng byte** với web `en.json`, cùng 322 key. |
| `plugins/inventory/plugin.json` | Manifest plugin | `ui_manifest.screens[].title_key` đổi sang `PLUGIN_INVENTORY_TITLE` (cả screen `/apps/inventory` và `/apps/inventory/m`). |
| `src/frontend/web/public/i18n/<13 locale>.json` | Core dictionary web | Thêm key `PLUGIN_INVENTORY_TITLE` cho **cả 13** locale (ar, de, en, es, fr, id, ja, ko, pt-BR, ru, th, vi, zh-CN). |
| `src/frontend/mobile/public/i18n/<13 locale>.json` | Core dictionary mobile | Thêm cùng key `PLUGIN_INVENTORY_TITLE` cho **cả 13** locale. |

Quy tắc giá trị tiếng Việt:

- Dùng đầy đủ dấu thanh/dấu mũ (`Không có dữ liệu`, `Đang xử lý...`, `Tìm kiếm`, `Xem chi tiết`, `Lịch sử duyệt & truy vết`, `Tồn kho`, `Nhập kho`, `Xuất kho`, `Kiểm kê`, `Chuyển kho`, `Khóa kỳ`, `Thẻ kho`, `Đặt lại`, `Hủy bỏ`, `Xác nhận`, `Làm mới`, `Số dòng/trang`, `Trang {page}/{total_pages}`, `Tổng: {total} bản ghi`).
- Chỉ giữ ASCII cho mã kỹ thuật/nghiệp vụ được miễn: `SKU`, `UoM`, `FEFO`, `FIFO`, `SERIAL`, `LOT_EXPIRY`, `CSV`, `XLSX`, `QR`, `Barcode`, `UUID`, `AVCO`, `In-Transit`, `QC`, `API`, `ID`, `HTTP`, và key/mã enum UPPER_SNAKE_CASE trong DTO.
- Không chứa emoji Unicode trong bất kỳ value nào (nhãn, nút, tiêu đề, badge, tooltip, thông báo lỗi).
- Thuật ngữ thống nhất: Kho, Vị trí lưu trữ, Vùng/ Kệ/Ô chứa, Hàng hóa lưu kho, Đơn vị tính, Quy đổi, Lô, Hạn sử dụng, Số sê-ri, Sổ cái tồn kho, Bảng tồn kho, Tồn thực tế, Đang giữ, Khả dụng, Đang đi đường, Chờ về, Nhập kho, Xuất kho, Kiểm kê, Kiểm kê mù, Chuyển kho, Khóa kỳ, Thẻ kho, Lịch sử duyệt & truy vết, Trước/Sau thay đổi, Chuỗi truy vết, Giá vốn, Bình quân gia quyền, Đảo chứng từ, Xuất hủy, Tạo nhập bù, Giữ hàng.

### 8.2. Chốt xử lý `COMMON_*` (D-UI-02.5)

**Quyết định:** giữ các key `COMMON_*` trong dictionary plugin (không xóa khỏi plugin web/backend) và **đồng bộ nguyên văn với Core dictionary** cho mọi key Core có; lý do: `plugin-main.ts` gọi `setDictionary(LangCode.VI/EN, pluginDictionary)` sau khi nạp Core dictionary, thay thế map của `InventoryI18nService`; nếu xóa `COMMON_*` khỏi plugin thì các key Core không có bản dự phòng sẽ thành raw key trong plugin app, còn nếu giữ giá trị lệch (như hiện ở 0.1) sẽ đè Core và làm `app-pagination` nhận sai param.

Ràng buộc bắt buộc:

| Key dùng bởi shared/plugin | `vi.json` bắt buộc (khớp Core) | `en.json` bắt buộc (khớp Core) |
| :--- | :--- | :--- |
| `COMMON_TOTAL_ITEMS` | `Tổng: {total} bản ghi` | `Total: {total} records` |
| `COMMON_PAGE_OF` | `Trang {page}/{total_pages}` | `Page {page}/{total_pages}` |
| `COMMON_PAGE_SIZE` | `Số dòng/trang` | `Rows per page` |
| `COMMON_PREV` | `Trước` | `Prev` |
| `COMMON_NEXT_PAGE` | `Sau` | `Next` |
| `COMMON_NO_DATA` | `Không có dữ liệu` | `No data` |
| `COMMON_LOADING` | `Đang xử lý...` | `Processing...` |
| `COMMON_CLOSE` | `Đóng (Esc)` | `Close (Esc)` |
| `COMMON_COLUMNS` | `Cột hiển thị` | `Columns` |
| `COMMON_UP` | `Di chuyển lên` | `Move up` |
| `COMMON_DOWN` | `Di chuyển xuống` | `Move down` |
| `COMMON_RESET` | `Đặt lại` | `Reset` |
| `COMMON_SEARCH` | `Tìm kiếm` | `Search` |
| `COMMON_ALL` | `Tất cả` | `All` |
| `COMMON_ACTIONS` | `Thao tác` | `Actions` |
| `COMMON_EDIT` | `Sửa` | `Edit` |
| `COMMON_VIEW_DETAIL` | `Xem chi tiết` | `View detail` |
| `COMMON_REFRESH` | `Làm mới` | `Refresh` |
| `COMMON_SAVE` | `Lưu` | `Save` |
| `COMMON_CANCEL` | `Hủy bỏ` | `Cancel` |
| `COMMON_CONFIRM` | `Xác nhận` | `Confirm` |
| `COMMON_BACK` | `Quay lại` | `Back` |
| `COMMON_DELETE` | `Xóa` | `Delete` |
| `COMMON_CONTEXT_MENU` | `Thao tác nhanh` | `Quick actions` |
| `COMMON_PERMISSION_REQUIRED` | `Bạn không có quyền thực hiện thao tác này` | `You don't have permission to perform this action` |
| `COMMON_LANGUAGE_SHORT` | `Ngôn ngữ:` | `LANG:` |
| `PLUGIN_ACTION_SAVE` / `PLUGIN_ACTION_CANCEL` | `Lưu` / `Hủy` | `Save` / `Cancel` |

- Với mọi key `COMMON_*` khác có mặt trong Core dictionary: copy **đúng** giá trị Core (không tự diễn đạt lại); kiểm tra tự động bằng script so sánh plugin `COMMON_*` vs Core.
- Với key không có trong Core (ví dụ `COMMON_YES`, `COMMON_NO`, `COMMON_CREATE`, `COMMON_DETAIL`, `COMMON_ERROR`, `COMMON_FILTER`, `COMMON_MOVE_UP`, `COMMON_MOVE_DOWN`, `COMMON_HIDE`, `COMMON_SHOW`): giữ cục bộ trong plugin dictionary (không va chạm Core), giá trị tiếng Việt có dấu (`Có`, `Không`, `Tạo mới`, `Chi tiết`, `Có lỗi xảy ra`, `Lọc`, `Di chuyển lên`, `Di chuyển xuống`, `Ẩn cột`, `Hiện cột`).
- `InventoryDataViewComponent` sửa binding thành `{{ 'COMMON_TOTAL_ITEMS' | translate: { total: totalItems() } }}` (bỏ `{ count: totalItems() }`); `app-pagination` đã gọi đúng `{ total: totalItems() }`, `{ page, total_pages }`; **không** truyền alias `count`/`total` sai key.
- Không sửa `src/frontend/shared/components/pagination` (đã đúng contract Core); chỉ chỉnh dictionary plugin + binding DataView.

### 8.3. `PLUGIN_INVENTORY_TITLE` & Core sidebar (BUG-351, C2)

- `plugins/inventory/plugin.json`: cả hai `ui_manifest.screens[]` đặt `"title_key": "PLUGIN_INVENTORY_TITLE"`. Không còn dùng `inventory.section.title` trong manifest.
- Thêm key `PLUGIN_INVENTORY_TITLE` vào plugin `web/src/i18n/{vi,en}.json` + backend resource `{vi,en}.json` (vi: `Quản lý kho`, en: `Inventory management`) để plugin shell/nav dịch đúng khi dùng `titleKey`.
- Thêm `PLUGIN_INVENTORY_TITLE` vào toàn bộ 13 locale Core web và 13 locale Core mobile (cùng giá trị giữa web/mobile cho từng locale):

| Locale | Giá trị | Locale | Giá trị |
| :--- | :--- | :--- | :--- |
| `vi` | Quản lý kho | `en` | Inventory management |
| `ar` | إدارة المخزون | `de` | Lagerverwaltung |
| `es` | Gestión de inventario | `fr` | Gestion des stocks |
| `id` | Manajemen persediaan | `ja` | 在庫管理 |
| `ko` | 재고 관리 | `pt-BR` | Gestão de estoque |
| `ru` | Управление запасами | `th` | การจัดการคลังสินค้า |
| `zh-CN` | 库存管理 | | |

- **Consumer & luồng:** Core `PluginUiManifestService` đọc `title_key` từ manifest → web/core `settings-layout` render menu sidebar bằng `labelKey: screen.title_key` qua `app-section-nav` và `TranslatePipe` của Core; mobile host dùng cùng key trong dictionary mobile. Vì vậy key phải có trong Core dictionary 13 locale của cả web và mobile.
- Giữ `inventory.section.title` trong plugin dictionary như **alias tương thích** (`Quản lý kho` / `Inventory management`), không còn consumer UI sau khi manifest đổi; nếu bản manifest cũ còn trong DB, QA phải cập nhật/re-register manifest trước khi nghiệm thu (xem §10 rủi ro).
- Ghi chú C2: **được xử lý trong rework** bằng `PLUGIN_INVENTORY_TITLE`; PM cập nhật ghi chú C2 (từ carry-over Core → đã xử lý) tại `00_READING_GUIDE.md` §6/§7 theo quyền ghi index (Architect không sửa ngoài file thiết kế). C3 (pagination param) được xử lý bằng §8.2 (D-UI-02.5), không cần sửa shared pagination.

### 8.4. `InventoryI18nService` & bảo đảm 0 raw key

- Giữ cơ chế plugin dictionary ưu tiên (`InventoryI18nService.t()` đọc `bundled` theo `currentLang()` trước, sau đó `super.t()` đọc Core dictionary đã nạp qua HTTP). Không đổi cơ chế để tránh phá language switch/`openerp:language-change`.
- **Ràng buộc superset:** vì `plugin-main.ts` thay map dictionary Core bằng plugin dictionary (`setDictionary`), plugin `vi.json`/`en.json` phải chứa đủ mọi key shared dùng bởi `app-pagination` (`COMMON_TOTAL_ITEMS`, `COMMON_PAGE_OF`, `COMMON_PAGE_SIZE`, `COMMON_PREV`, `COMMON_NEXT_PAGE`), `app-table` (`COMMON_LOADING`, `COMMON_NO_DATA`, `COMMON_ACTIONS`), `app-table-columns` (`COMMON_COLUMNS`, `COMMON_UP`, `COMMON_DOWN`), `app-drawer` (`COMMON_CLOSE`), `app-context-menu` (`COMMON_CONTEXT_MENU`), `app-icon` label keys, và toàn bộ `inventory.*`/`enum.inventory.*` của plugin.
- Thứ tự ưu tiên: plugin key → Core key → không bao giờ trả raw key hiển thị trong UI. Nếu `super.t()` trả key dạng chuỗi vì thiếu key, coi là defect blocker của AC-19.
- `plugin-main.ts`: giữ `await i18n.loadDictionaries()` trước khi `setDictionary`; bảo đảm dictionary plugin được seed/set cho cả `VI` và `EN`; language switch dùng lại service này (không tạo service riêng).
- Không dùng text tiếng Anh/tiếng Việt cứng trong template/TS cho nhãn/placeholder/tooltip/aria/badge/enum; enum status/tracking/loại chứng từ/loại movement/audit event đều qua `enum.inventory.<dimens>.<VALUE>` hoặc `inventory.enum.*`.
- Tooltip/icon: dùng `app-icon` + `title` key dịch; không ghép emoji/chuỗi cứng.

### 8.5. Key i18n minh họa (vi/en parity, có dấu)

Bảng dưới giữ các key 0.1 còn hiệu lực và bổ sung key chuẩn; giá trị `vi` phải có dấu đầy đủ, `en` tương ứng; mọi key phải tồn tại ở cả 2 file của cả web và backend resource.

| Key | `vi.json` | `en.json` |
| :--- | :--- | :--- |
| `PLUGIN_INVENTORY_TITLE` | Quản lý kho | Inventory management |
| `inventory.section.title` (alias) | Quản lý kho | Inventory management |
| `inventory.common.empty` | Không có dữ liệu | No data |
| `inventory.warehouse.title` | Danh mục kho | Warehouses |
| `inventory.warehouse.field.code` | Mã kho | Warehouse code |
| `inventory.warehouse.btn.create` | Tạo kho | Create warehouse |
| `inventory.sku.title` | Hàng hóa lưu kho | Stock keeping units |
| `inventory.sku.tracking.mode` | Chế độ truy xuất | Tracking mode |
| `inventory.stock.title` | Tồn kho | Stock balances |
| `inventory.stock.col.on_hand` | Tồn thực tế | On-hand |
| `inventory.stock.col.reserved` | Đang giữ | Reserved |
| `inventory.stock.col.available` | Khả dụng | Available |
| `inventory.stock.col.in_transit` | Đang đi đường | In-transit |
| `inventory.stock.col.incoming` | Chờ về | Incoming |
| `inventory.receipt.title` | Phiếu nhập kho | Goods receipt |
| `inventory.receipt.btn.receive` | Ghi nhận thực nhận | Confirm receipt |
| `inventory.receipt.btn.backorder` | Tạo nhập bù | Create backorder |
| `inventory.issue.title` | Phiếu xuất kho | Goods issue |
| `inventory.issue.picking.strategy` | Chiến lược lấy hàng | Picking strategy |
| `inventory.transfer.title` | Chuyển kho | Stock transfer |
| `inventory.stocktake.title` | Kiểm kê | Stocktake |
| `inventory.stocktake.blind.notice` | Đang đếm mù, số hệ thống bị ẩn | Blind count, system quantity hidden |
| `inventory.report.xnt.title` | Báo cáo xuất nhập tồn | Stock in-out report |
| `inventory.period.title` | Khóa kỳ kho | Period closing |
| `inventory.audit.title` | Lịch sử duyệt & truy vết | Audit and lineage |
| `inventory.audit.tab.approval` | Lịch sử duyệt | Approval history |
| `inventory.audit.tab.diff` | Thay đổi trước/sau | Before/after diff |
| `inventory.audit.tab.lineage` | Chuỗi truy vết | Lineage |
| `inventory.context.view_card` | Xem thẻ kho | View stock card |
| `inventory.context.create_issue` | Tạo phiếu xuất | Create issue |
| `inventory.context.hold_lot` | Khóa lô | Hold lot |
| `inventory.context.print_label` | In tem nhãn | Print label |
| `inventory.doc.output.title` | In & gửi phiếu | Print and email |
| `inventory.doc.btn.batch_print` | In gộp | Batch print |
| `inventory.doc.btn.email_ncc` | Gửi email NCC | Email supplier |
| `inventory.doc.unavailable` | Dịch vụ in chưa sẵn sàng | Printing service unavailable |
| `inventory.error.ERR_INSUFFICIENT_AVAILABLE_STOCK` | Tồn khả dụng không đủ (có {available}, cần {requested}) | Available stock insufficient (have {available}, need {requested}) |
| `inventory.error.ERR_PERIOD_CLOSED` | Kỳ đã khóa đến {closed_until} | Period closed until {closed_until} |
| `inventory.error.SOD_VIOLATION` | Người tạo không được tự duyệt | Maker cannot approve own document |
| `inventory.error.ERR_NEGATIVE_STOCK_BLOCKED` | Không được xuất âm tồn kho | Negative stock is blocked |
| `enum.inventory.tracking_mode.LOT_EXPIRY` | Theo lô & hạn sử dụng | Lot and expiry |
| `enum.inventory.tracking_mode.SERIAL` | Theo số sê-ri | Serial number |
| `enum.inventory.voucher_type.DISPOSAL_OUT` | Xuất hủy | Disposal issue |
| `enum.inventory.voucher_status.POSTED` | Đã ghi sổ | Posted |

### 8.6. Mapping Field/Enum/Audit UI theo DES-API 0.3 (BUG-352..355)

**a) Field DTO → cột/form UI (không tạo thêm cột trắng; field omitted/null hiển thị ô trống có nhãn i18n, không raw key):**

| Màn/DTO | Field UI đọc | UI hiển thị / quy tắc |
| :--- | :--- | :--- |
| Kho (`WarehouseDto`) | `branch_name`, `status` | Cột Chi nhánh = `branch_name` (rỗng nếu backend chưa có nguồn); badge Trạng thái = `enum.inventory.active_status.<status>`; filter status option dùng cùng key `enum.inventory.active_status.ACTIVE|INACTIVE` thay cho key voucher_status |
| SKU (`SkuDto`) | `base_uom`, `category_name`, `status` | Cột ĐVT cơ bản = `base_uom`; Nhóm hàng = `category_name` (rỗng nếu null vì chưa có nguồn); badge Trạng thái dùng `enum.inventory.active_status.*`; dùng `min_qty` nếu cần (không đọc `min_stock`) |
| Tồn kho (`StockBalanceDto`) | `warehouse_code`, `sku_code`, `sku_name`, `lot_no` | Cột mã/tên hàng và kho lấy từ enrichment; không đổi key cột (`sku_code`, `sku_name`, `warehouse_code`) |
| Nhập/Xuất (`VoucherDto`) | `warehouse_code`, `reference_code` | Cột Kho/Mã tham chiếu hiển thị mã thật; drawer xuất kho nạp `/issues/{id}/lines`, dòng hiển thị `sku_code` fallback `sku_id`, input nhặt đọc `actual_qty` sau pick |
| Chuyển kho (`VoucherDto`/`TransferDto`) | `from_warehouse_code`, `to_warehouse_code`, `in_transit_qty`, `direction` | Cột bảng đổi key sang `from_warehouse_code`/`to_warehouse_code` (D-UI-03.2); API vẫn giữ id; `in_transit_qty` hiển thị số thật (0 khi không IN_TRANSIT); `direction` hiển thị enum/nhãn i18n theo giá trị `incoming`/`outgoing` nếu cột bật |
| Kiểm kê (`StocktakeSessionDto`) | `warehouse_name`, `snapshot_at` | Cột Kho = `warehouse_name`; cột thời gian đọc đúng key `snapshot_at` (backend đã map `Json.SNAPSHOT_AT_NAME`) |
| Thẻ kho (`StockCardEntryDto`) | `balance_before`, `balance_after` | Cột Tồn trước/Tồn sau đọc hai field mới; giữ `on_hand_qty` không hiển thị trùng lặp |
| Báo cáo XNT (`XntRowDto`) | `sku_code` | Cột Mã SKU đọc `sku_code`; rowId vẫn `sku_id` |
| Khóa kỳ (`PeriodLockDto`) | `status`, `unlocked_at?`, `unlock_approver_id?` | Badge trạng thái dùng `enum.inventory.period_status.ACTIVE|UNLOCKED`; `status` column có `enumPrefix: 'enum.inventory.period_status.'`; drawer dùng `unlock_approver_id` hiển thị tham chiếu nếu cần |
| Bin (`BinDto`) | `name`, `code`, `is_frozen`, `is_default` | Interface TS bỏ `frozen`, dùng `is_frozen`/`is_default`; tên hiển thị `name` fallback `code`; không thêm alias backend `frozen` |
| Audit drawer (`AuditEventDto`) | `event_id`, `action`, `actor`, `created_at`, `entity_type`, `entity_id`, `field`, `before_value`, `after_value`, `lineage` | Xem mục (c) mapping filter; tab approval hiển thị action + actor + created_at; tab diff hiển thị before/after khi có `field`; tab lineage hiển thị `lineage`; timeline ID `inventory-audit-timeline-<eventId>` giữ nguyên |

**b) i18n key mới (bắt buộc có trong `plugins/inventory/web/src/i18n/{vi,en}.json` VÀ `plugins/inventory/src/main/resources/META-INF/resources/i18n/{vi,en}.json`, parity 1-1, tiếng Việt có dấu, không emoji):**

| Key | `vi.json` | `en.json` |
| :--- | :--- | :--- |
| `enum.inventory.period_status.ACTIVE` | Đang khóa | Locked |
| `enum.inventory.period_status.UNLOCKED` | Đã mở khóa | Unlocked |
| `enum.inventory.active_status.ACTIVE` | Đang hoạt động | Active |
| `enum.inventory.active_status.INACTIVE` | Ngừng hoạt động | Inactive |
| `inventory.period.field.checker_user_id` | Người duyệt mở kỳ (UUID) | Unlock checker user ID |
| `inventory.period.field.unlock_reason` | Lý do mở kỳ | Unlock reason |

- Lỗi `SOD_VIOLATION`, `INV_VALIDATION_REQUIRED` đã có key `inventory.error.*`; UI hiển thị qua `inventory-toast-error` như hiện hành, không hardcode chuỗi. Cột/enum mới dùng `ColorVariant` qua `statusVariant()`; không tạo enum token mới cho style.
- TS enum đồng bộ 1-1 Java enum `InventoryPeriodStatus`, `InventoryActiveStatus` tại `plugins/inventory/web/src/app/core/inventory.enum.ts` (và/hoặc `@shared/enums` nếu dùng chung) — không dùng string literal cho giá trị enum.

**c) Mapping `entity_type` audit drawer:**

| Màn hình (`idPrefix`) | `auditEntityType` gửi backend | Ghi chú |
| :--- | :--- | :--- |
| `warehouses` (`warehouse`) | `WAREHOUSE` | Có bản ghi audit khi cập nhật/đổi trạng thái kho |
| `skus` (`sku`) | `SKU` | Có bản ghi audit khi cập nhật SKU |
| `receipts` (`receipt`), `issues` (`issue`), `transfers` (`transfer`) | `VOUCHER` | Backend nhận `entity_type` uppercase/case-insensitive; nếu không có bản ghi audit cho voucher thì drawer trả empty state thật (ghi rõ giới hạn nguồn ở DES-API 0.3 §3.2) |
| `stocktakes` (`stocktake`) | `STOCKTAKE` | Chấp nhận nếu có bản ghi trong `inventory_audit_logs` |
| `period-locks` (`period`) | `PERIOD` | Chấp nhận nếu có bản ghi audit kỳ |
| `stock`, `stock-card`, `reports` | **Bỏ `entity_type` và `entity_id`** | Mở drawer toàn cục (lọc theo tenant từ JWT); không gửi `idPrefix` làm `entity_type` và không gửi ledger id dạng số vào `entity_id` |

- Quy tắc chung: chỉ gửi `entity_id` khi giá trị là UUID hợp lệ (ví dụ id bản ghi/list id kho/SKU/phiếu); nếu id không phải UUID hoặc là id tổng hợp thì omit. Khi mở `?drawer=audit` từ toolbar toàn màn hình: gửi `entity_type = auditEntityType` nếu có, còn `entity_id` chỉ khi `?id=` là UUID; nếu không có config map thì bỏ cả hai filter.
- `auditTab` luôn truyền query (`approval|diff|lineage`) và đồng bộ URL; đổi tab không tạo request giả, mỗi tab render dữ liệu thật theo field đã map. Empty state dùng `inventory-audit-empty`/`COMMON_NO_DATA`, không hiển thị chuỗi giả.

---

## 9. Shared Components, Design Tokens & Kiểm Chứng Dual-Mode

### 9.1. Component shared & token

| Component (`@shared`) | Input ID chuyên biệt | Dùng ở |
| :--- | :--- | :--- |
| `app-sharp-input` | `inputId` | mọi form/filter text, number, date |
| `app-sharp-select` | `inputId` | filter trạng thái/loại/kho/chế độ, drawer select |
| `app-sharp-textarea` | `inputId` | lý do/nhận xét (nếu có) |
| `app-sharp-toggle` | `buttonId` | blind_count, require_qc, allow_negative, filter toggle |
| `app-sharp-button` | `buttonId` | mọi nút/action (toolbar, row, drawer, toast close) |
| `app-tab-strip` | `hostId` + `tabIdPrefix` | nav 10 màn hình, view tabs stock, audit tabs |
| `app-table` | `tableId` | mọi bảng dữ liệu |
| `app-table-columns` | `buttonId`, `panelId`, `itemIdPrefix` | chọn/hiển thị/đổi thứ tự cột |
| `app-pagination` | `paginationId` | footer dính mọi bảng |
| `app-badge` | `badgeId` | trạng thái/enum |
| `app-drawer` | `panelId` | drawer chi tiết/nhập/xuất/chuyển/kiểm kê/kỳ/audit |
| `app-context-menu` | `panelId` | context menu chuột phải + fallback mobile |
| `app-skeleton` | `skeletonId` | loading |
| `app-icon` | `hostId` (khi cần) | icon ngữ nghĩa/tooltip |

Style tokens: `ColorVariant`, `SizeVariant`, `ShapeVariant` (`@shared/enums/theme.enum`); theme mặc định `SHARP` (`rounded-none`/`rounded-sm`); cấm `rounded-xl`/`rounded-full`; density `text-xs`/`text-sm`, `p-1`/`p-1.5`/`p-2`, `gap-1`/`gap-1.5`/`gap-2`. Cấm sửa shared ngoài scope; cấm thư viện UI ngoài; cấm `.spec.ts`.

### 9.2. Hành trình, loading/empty/error & kiểm chứng

| Trạng thái | Hiển thị | ID assert | AC |
| :--- | :--- | :--- | :--- |
| Loading | `app-table [loading]` + skeleton (`app-skeleton`) | `<tableId>-loading`, `inventory-skeleton` | AC-18 |
| Empty | `app-table [emptyKey]` + optional empty state | `<tableId>-empty`, `inventory-empty-state` | AC-18 |
| Error API | Toast `inventory-toast-error`, key `inventory.error.<CODE>` + params | `inventory-toast-error` | AC-17 |
| Sau submit | Toast `inventory-toast-success` + row mới (URL cập nhật) | `inventory-toast-success` | AC-19 |
| Không có quyền cost | Ẩn cột `unit_cost`/`stock_value` (DTO đã bỏ field) | `inventory-stock-list-table` (không có col cost) | AC-14 |
| Blind Count | DTO không có `system_qty`/`variance`; hiển thị `inventory-stocktake-blind-notice` | `inventory-stocktake-blind-notice` | AC-11 |
| Drawer xếp chồng | Detail drawer (`zIndex=50`) + Audit drawer (`zIndex=60`), footer layout-only | `inventory-<prefix>-drawer-panel`, `inventory-audit-drawer-panel` | AC-19, AC-21 |

**Yêu cầu nghiệm thu QA (BUG-350 / TASK-664, bổ sung sau rework):**

1. **Một TR canonical duy nhất**: cập nhật tại chỗ `docs/sprints/sprint_13_plugin_inventory/08_testing/01_TR-S13-001_inventory_acceptance.md` lên **version mới** (giữ ID `TR-S13-001`, giữ lịch sử version 2.1 và ảnh cũ; không tạo TR thứ hai). Cập nhật `01_TP-S13-001_inventory_test_plan.md` tương ứng trước/đồng thời.
2. **Phạm vi luồng**: tối thiểu đủ 10 màn hình (`warehouses`, `skus`, `stock`, `receipts`, `issues`, `transfers`, `stocktakes`, `stock-card`, `reports`, `period-locks`) + drawer chi tiết/form + audit drawer 3 tab + context menu chuột phải + route state (F5/Back/Forward) + lọc/sort/ẩn-hiện/đổi thứ tự cột/phân trang + action chính (tạo kho, tạo SKU, nhận hàng/backorder, picking/xuất, chuyển kho, kiểm kê/duyệt, khóa/mở kỳ, export param).
3. **Dữ liệu thật**: seed/populate dữ liệu nghiệp vụ qua API/UI trên tenant QA, PostgreSQL + Redis thật; không mock API/DB; mọi màn hình phải có dòng dữ liệu để bấm context menu, filter, drawer, submit và thấy row/toast sau submit. Nếu chưa seed được, ghi `Blocked`/`Fail` rõ, không chụp màn hình rỗng thay nghiệm thu.
4. **Mỗi luồng end-to-end**: bảng bước gồm bước, hành động, selector `#id`, expected, actual, kết quả (`Pass/Fail/Blocked/Not Run`), **ảnh full-viewport cho từng bước test**; ảnh lưu trong `08_testing/evidence/` và được **nhúng trực tiếp trong TR** kèm caption flow/step/viewport/timestamp. Không chụp ảnh chức năng rời rạc thay luồng.
5. **Dual-Mode**:
   - Desktop `1440×1000` (>=1280px) và Mobile `390×844` (Ionic device emulation cho phần mobile; web host responsive cho phần 390×844).
   - `document.documentElement.scrollWidth - window.innerWidth = 0` (`overflow=0`) ở cả hai viewport, trên mọi màn hình đã test.
   - `console.error` = 0; `pageerror`/`requestfailed` không có lỗi do plugin.
   - Touch target **plugin-owned** (trong `#inventory-root`) `>= 40px` trên mobile; trên desktop không còn checkbox/toggle bị phình 40×40 do override CSS.
   - 0 raw key và 0 placeholder thô toàn document (kể cả sidebar Core `PLUGIN_INVENTORY_TITLE` và footer/pagination `Tổng: N bản ghi` / `Trang 1/1`); 0 emoji; toàn bộ nhãn tiếng Việt có dấu khi `openerp_lang=vi`; kiểm thêm `en` cho parity nếu có kịch bản.
   - Route state 2 chiều: đổi filter/tab/sort/page/size/ẩn-hiện/đổi thứ tự cột/drawer/audit tab → URL đổi; F5/deep-link/Back/Forward khôi phục đúng; Drawer xếp chồng, không Modal.
   - Context Menu: chuột phải dòng mở menu `#inventory-context-menu`; item `#inventory-<prefix>-context-menu-*` có ID, i18n, disabled reason; đóng bằng `Esc`/click ngoài; mobile có fallback nút row-menu `>=40px`.
   - Form Ionic xuyên shadow (nếu thuộc phạm vi triển khai) chọn bằng `#id` hoặc selector xuyên shadow đã ghi trong TR (`#<host-id> input`).
6. **Không đánh Pass khống**: P1/chưa triển khai (S16 doc-output, Mobile Ionic `inventory-m-*`, scheduler expiry, export binary nếu chưa nối, reservation UI riêng, form động workflow…) giữ `Not Run` kèm owner/đích backlog; không dùng ảnh/log cũ làm nghiệm thu hiện hành; không tạo ảnh giả.
7. **Backend**: chạy lại suite JUnit 5 + RestAssured trên PostgreSQL/Redis thật theo TASK-664; ghi lệnh/kết quả/log; nếu flow backend chưa có test thì ghi rõ phần thiếu và đề xuất BUG/TASK cho PM (QA không tự sửa code).
8. **Kiểm tra tài liệu**: chạy `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory/08_testing` sau khi cập nhật TR; ghi kết quả/link ảnh không lỗi.

---

## 10. Truy Vết Thay Đổi 0.2 & Rủi Ro / Điều Kiện Triển Khai

### 10.1. Truy vết item ↔ thiết kế ↔ AC ↔ kiểm chứng

| Item / nguồn | Mục thiết kế 0.2 | AC liên quan | Kiểm chứng dự kiến |
| :--- | :--- | :--- | :--- |
| [BUG-348](../../07_items/BUG-348_inventory_vi_i18n_missing_diacritics.md) (vi mất dấu) | §8.1, §8.5, §3/§4 nhãn UI | AC-19, AC-20 | Browser Desktop/Mobile quét text + ảnh từng bước; audit `vi.json` web/backend không còn ASCII hóa ngoài allowlist; 0 raw key; so khớp web/backend |
| [BUG-349](../../07_items/BUG-349_inventory_ui_inconsistent_shared_components.md) (UI lệch chuẩn) | §3 shell, §4 mapping/layout/CSS, §7 ID, §9 | AC-18, AC-19, AC-20 | Không còn native control trong inventory; không topbar/language switcher trùng; so ảnh cạnh catalog/employee/workflow; overflow=0; touch plugin-owned >=40px mobile; desktop không phình control |
| [BUG-351](../../07_items/BUG-351_inventory_raw_pagination_and_title_key.md) (raw pagination/title) | §8.2 `COMMON_*`, §8.3 `PLUGIN_INVENTORY_TITLE`, §8.4 i18n service | AC-18, AC-19 | 0 raw key toàn document (gồm sidebar Core); footer/pagination hiển thị `Tổng: N bản ghi` / `Trang 1/1`; ảnh sidebar + footer trong TR |
| [REFACTOR-12](../../07_items/REFACTOR-12_inventory_ui_standardization_shared_sprints.md) (chuẩn hóa UI) | §2–§9 toàn bộ | AC-03, AC-04, AC-05, AC-06, AC-07, AC-08, AC-10, AC-11, AC-15, AC-18, AC-19, AC-20 | Luồng end-to-end 10 màn + drawer/audit/context menu; `npm run inventory:ui:build` BUILD SUCCESS; grep 0 `.spec.ts`/`fetch(`/emoji; QA Dual-Mode |
| [BUG-350](../../07_items/BUG-350_tr_s13_incomplete_flow_screenshots.md) (TR thiếu ảnh từng bước) | §9.2 | AC-18, AC-19, AC-20, toàn bộ AC P0 | `TR-S13-001` version mới, ảnh full-viewport từng bước cho mọi luồng nhúng trong TR; evidence index khớp file; check-docs không lỗi |
| [TASK-664](../../07_items/TASK-664_inventory_full_flow_qa_per_step_evidence.md) (QA lại toàn luồng) | §9.2 | AC-01…AC-23 (tập trung P0 UI/i18n/touch) | Plan/TR cập nhật; backend suite PG/Redis thật; flow table + ảnh từng bước; P1/chưa làm `Not Run` có owner |
| [BUG-352](../../07_items/BUG-352_inventory_issue_lines_pick_flow.md) (issue lines/pick) | D-UI-03.1, §7.3 Xuất kho, §8.6(a) | AC-06, AC-09, AC-18, AC-19 | Drawer xuất kho gọi `/issues/{id}/lines`, gửi đúng `line_id`, pick thành công; ảnh từng bước; stable ID `inventory-issue-picking-row-*`, `inventory-issue-btn-pick` giữ nguyên |
| [BUG-353](../../07_items/BUG-353_inventory_pagination_total_items_zero.md) (pagination) | §2 Data View, §4.2, §8.2 `COMMON_TOTAL_ITEMS`, §9.2 | AC-18, AC-19, AC-20, AC-21 | Footer hiển thị `Tổng: N bản ghi`, `Trang 1/N`; chuyển trang/size hoạt động; audit drawer pageThrough đọc hết; không raw key |
| [BUG-354](../../07_items/BUG-354_inventory_api_dto_ui_field_mismatch.md) (DTO/audit fields) | D-UI-03.2/03.4/03.5, §7.3, §8.6(a)(c) | AC-03, AC-04, AC-05, AC-08, AC-09, AC-10, AC-11, AC-14, AC-15, AC-18, AC-19, AC-21 | 10 màn hình không cột trắng ngoài field optional có lý do; transfer header ID mới; audit drawer 3 tab dữ liệu thật; enum keys mới hiển thị đúng vi/en |
| [BUG-355](../../07_items/BUG-355_inventory_unlock_period_sod_checker.md) (unlock SoD) | D-UI-03.3, §7.3 Khóa kỳ, §8.6(a)(b) | AC-21, AC-18, AC-19 | Drawer khóa kỳ có `inventory-period-input-checker-user-id` + `inventory-period-input-unlock-reason`, gửi đủ field; hiển thị `SOD_VIOLATION`/`INV_VALIDATION_REQUIRED` i18n; status badge `ACTIVE`/`UNLOCKED` |
| `CONF-S13-001` 1.0 | Không đổi scope/AC; chỉ thêm tiêu chí nghiệm thu UI/i18n/evidence cho AC-18/19/20 | AC-18, AC-19, AC-20 | PM đối soát gate 09; `TR-S13-001` canonical |

### 10.2. Việc 0.1 bị thay thế (ghi rõ để tránh code theo bản cũ)

- **§4.1 shell:** `inventory-topbar` + `inventory-language-switcher` **bỏ** (không render).
- **§4.1 nav:** `inventory-navbar` chuyển từ `app-section-nav variant="bar"` sang `app-tab-strip` (root ID giữ, tab thêm ID ổn định).
- **§5 shared table:** `app-sharp-toggle` không dùng `inputId` mà dùng `buttonId`; `app-sharp-input/select/textarea` dùng `inputId`; nút dùng `buttonId`; tab dùng `app-tab-strip` với `tabIdPrefix`.
- **§6 i18n:** `inventory.section.title` không còn là `title_key` manifest (thay bằng `PLUGIN_INVENTORY_TITLE`); `COMMON_*` phải khớp Core (đặc biệt `COMMON_TOTAL_ITEMS` `{total}`, `COMMON_PAGE_OF` `{page}/{total_pages}`); toàn bộ vi có dấu.
- **§4 ID:** các tên rút gọn 0.1 `inventory-<prefix>-list-col-*`/`-list-row-*` được thay bằng ID thực tế theo shared/code: `inventory-<prefix>-list-table-col-<key>`, `inventory-<prefix>-list-table-row-<key>`; filter ID giữ nguyên công thức cũ với key DTO (`warehouse_id`, `tracking_mode`, `below_min`...). Nút row `view_detail` chuẩn hóa `view-detail`; suggestion không dùng index.
- **§4 CSS:** bỏ override kích thước toàn cục; chỉ còn rule sticky/overflow + touch mobile-only.

### 10.3. Phụ thuộc, rolling & rủi ro

- **Phạm vi 0.2:** không đổi API/DB/route/Entity Registry; chỉ sửa `plugins/inventory/web/**`, `plugins/inventory/web/src/styles.css`, `plugins/inventory/web/src/i18n/{vi,en}.json`, `plugins/inventory/plugin.json` (`title_key`), `plugins/inventory/src/main/resources/META-INF/resources/i18n/{vi,en}.json`, và **dữ liệu** Core dictionary `src/frontend/web/public/i18n/*.json` + `src/frontend/mobile/public/i18n/*.json`.
- **Phạm vi 0.3 (bổ sung theo DES-API 0.3):** UI phụ thuộc backend đã triển khai xong BUG-352..355 (endpoint `/issues/{id}/lines`, DTO enrichment/audit/unlock). Thứ tự: backend + test PG/Redis → cập nhật `inventory-api.service.ts`/`inventory-screen-configs.ts`/`inventory.enum.ts`/drawer/period form → i18n web + backend resource (key mới ở §8.6b) → rebuild bundle (`npm run inventory:ui:build`) → QA verify. Không đổi DDL/migration/route/Entity Registry.
- **Rủi ro key/ID thay đổi (chấp nhận theo thiết kế):** transfer table header ID đổi sang `...-col-from_warehouse_code`/`...-col-to_warehouse_code`; QA cũ dùng ID cũ phải cập nhật theo script TR. Các stable ID khác giữ nguyên. Audit drawer cũ truyền `idPrefix` lowercase làm `entity_type` (không khớp dữ liệu thật cho nhiều màn) — bắt buộc thay bằng `auditEntityType`/bỏ filter theo §8.6(c).
- **Thứ tự triển khai 0.2/0.3:** cập nhật plugin dictionary web + backend → cập nhật Core dictionary 13 locale web/mobile + plugin manifest → rebuild plugin web bundle (`npm run inventory:ui:build`) và backend artifact/resource → QA chạy lại trên bundle mới.
- **Manifest đã cài trong DB:** Core lấy `title_key` từ manifest đã đăng ký/`plugin_versions.manifest`/`plugin_ui` (không chỉ đọc file repo). Rework phải đảm bảo QA tenant dùng manifest mới với `PLUGIN_INVENTORY_TITLE` (re-register/upgrade manifest hoặc cập nhật theo quy trình deployment đã duyệt); nếu không, sidebar vẫn hiển thị raw key cũ.
- **Parity Core 13 locale:** script `scripts/check-i18n-parity.mjs` hiện báo sẵn 6 key `plugin.db.read.*` thiếu ở các locale ngoài `en`/`vi` (tồn tại trước rework, thuộc Core). Thêm `PLUGIN_INVENTORY_TITLE` vào đủ 13 locale web/mobile, không tự ý sửa/bổ sung nhóm key ngoài scope; ghi nhận baseline nếu chạy strict.
- **Shared component giới hạn:** `app-sharp-input/select` không có input `ariaLabel` riêng nên nhãn truy cập dùng `[label]` đã dịch (không truyền label rỗng cho control có ý nghĩa); `app-table` header ID lấy `column.key` DTO (có underscore như `on_hand_qty`) — giữ ổn định cho sort/DTO, QA chọn đúng ID thực tế; `app-tab-strip` tab mặc định `min-h-9` (36px) — CSS mobile plugin nâng lên 40px; `app-table-columns` checkbox mặc định 16px — CSS mobile plugin nâng hitbox lên 40px, desktop giữ 16px.
- **Không chạy được các bước xác minh trong phiên thiết kế:** đây là tài liệu thiết kế; chưa code, chưa rebuild bundle, chưa chạy browser/QA. Trạng thái `Self-reviewed`, gate reviewer/khách hàng `Pending`; Developer triển khai theo item được PM giao, QA nghiệm thu theo §9.2.

---

## 11. Rework 2 — Contract Bố Cục & Tương Tác Nhìn Thấy Được (0.5)

> Baseline chẩn đoán: `.tmp/s13-ui-diagnosis-metrics.json` capture `2026-12-16T03:04Z`, HEAD `f5bbe582`, web `:4200`, PG `openerp_qa_s13` thật, 0 `console.error`, tiếng Việt có dấu, `overflow=0` ở cả 2 viewport. Các con số dưới là **hiện trạng sai** đo được; cột đích là thiết kế mục tiêu, **chưa kiểm chứng**. Chỉ sửa `plugins/inventory/web/**`; không đụng `src/frontend/shared/**`, không đổi route config, DDL hay contract API.

### 11.1. Chuỗi chiều cao / flex `host → shell → screen → data-view → scroll → footer` (REFACTOR-13, BUG-365)

Nguyên nhân gãy: `<app-inventory-data-view>` (host custom element) tại `inventory-list-screen.component.html:5-35` **không có** `flex min-h-0 flex-1 flex-col`; `InventoryDataViewComponent` (`inventory-data-view.component.ts:47-66`) cũng **không có** `host` class. Vì là flex item mặc định (`flex: 0 1 auto`), nó co theo nội dung → table `1158×218`, footer dừng `y=522`, để ~478px trống trên viewport 1000 (tỷ lệ chiều cao bảng `0.218`).

Chuỗi đích (class cụ thể):

| # | Phần tử / file | Class hiện trạng | Class đích | Ghi chú |
| :--- | :--- | :--- | :--- | :--- |
| 1 | Host Core mount `<op-inventory-app id="inventory-root">` (Core `settings-layout` → `MAIN.flex-1.overflow-y-auto`) | do Core | `:host { display:block; height:100%; min-height:0 }` (trên shell component) | Plugin **không** dùng `MAIN` làm vùng cuộn; `MAIN` phải hết overflow sau khi sửa. |
| 2 | `#inventory-shell` (`inventory-plugin-shell.component.html:1`) | `inventory-embed flex h-full min-h-0 flex-col bg-surface text-ink` | giữ nguyên | Root flex column, cao đầy vùng nội dung host. |
| 3 | Wrapper nav (`inventory-plugin-shell.component.html:2`) | `inventory-nav-scroll shrink-0 overflow-x-auto border-b border-default bg-surface` | giữ + `overscroll-behavior-x: contain` | Nav **không co**, cuộn ngang nội bộ (§11.3). |
| 4 | Route outlet wrapper (`inventory-plugin-shell.component.html:14`) | `min-h-0 flex-1 overflow-hidden` | giữ nguyên | `overflow-hidden`, **không** `overflow-y-auto`. |
| 5 | Screen root `<section [id]="hostId()">` (`inventory-list-screen.component.html:1-4`) | `inventory-embed flex h-full min-h-0 flex-col overflow-hidden bg-surface text-xs text-ink` | giữ nguyên | Đã đúng. `hostId()` = `inventory-<prefix>-screen`. |
| 6 | **`<app-inventory-data-view>`** (`inventory-list-screen.component.html:5-35`) | không có class | thêm `class="flex min-h-0 flex-1 flex-col"` **và** `host: { class: 'flex min-h-0 flex-1 flex-col' }` trong `InventoryDataViewComponent` (`component.ts:47-66`) | **Điểm gãy cần sửa.** Dùng host metadata làm nguồn đơn nhất để mọi màn hình đều dính; class trên element là belt-and-suspenders. |
| 7 | Data view inner root (`inventory-data-view.component.html:1`) | `inventory-embed flex h-full min-h-0 flex-col bg-surface text-ink` | `inventory-embed flex min-h-0 flex-1 flex-col bg-surface text-ink` (bỏ `h-full`) | Vì host (#6) đã là flex item có chiều cao xác định, dùng `flex-1` thay `h-full` để tránh phụ thuộc resolve `%`. |
| 8 | Toolbar / filter / tabs wrapper (`component.html:3-5, 70-75, 120-121`) | `shrink-0 ...` | giữ nguyên | Các khối trên luôn `shrink-0`. |
| 9 | Vùng cuộn `div#<prefix>-scroll` (`component.html:133`) | `inventory-table-scroll min-h-0 flex-1` | giữ nguyên | **Vùng cuộn duy nhất**; `overflow:auto` do CSS (§11.2). |
| 10 | Footer `div#<prefix>-footer` (`component.html:212-230`) | `flex shrink-0 flex-wrap ... border-t border-default bg-surface px-2 py-1 text-xs text-muted` | giữ + safe-area (§11.3) | Nằm **ngoài** vùng cuộn, dính đáy flex column. |
| 11 | Blind notice / toast (`inventory-list-screen.component.html:37+`) | `shrink-0 ...` | giữ nguyên | Không chiếm vùng cuộn. |

CSS (`plugins/inventory/web/src/styles.css`) — rule đích:

```
.inventory-embed { display:flex; flex-direction:column; min-height:0; }
.inventory-table-scroll { min-height:0; flex:1 1 auto; overflow:auto; overscroll-behavior:contain; -webkit-overflow-scrolling:touch; }
.inventory-table-scroll thead th { position:sticky; top:0; z-index:10; background:var(--color-surface-muted, #f5f5f5); }
/* BỎ rule `.inventory-table-scroll tfoot { position:sticky; bottom:0; z-index:10 }` (styles.css:22-26):
   shared `app-table` chỉ render <thead> (table.component.html:3), KHÔNG render <tfoot> → rule vô dụng.
   Footer thật là div#<prefix>-footer ở ngoài vùng cuộn (§11.1 #10), không phải tfoot. */
```

Hệ quả mong đợi: chiều cao vùng bảng = chiều cao host trừ toolbar/filter/tab/footer; resize viewport `1000 → 720` thì chiều cao vùng bảng đổi tương ứng (`flex-1`); `MAIN` và `document` không còn là scroll container của plugin.

### 11.2. Sticky Table đo được bằng cuộn thật (BUG-365, REFACTOR-13)

Hiện trạng: Desktop `sticky.scrollContainer="window/document"`, `scrolledBy=0`, `headDeltaTop=0`, verdict `inconclusive-no-scroll-region`; Mobile `scrollContainer=MAIN...overflow-y-auto`, `scrolledBy=206`, `headDeltaTop=-206`, `footDeltaTop=-206`, verdict `header-scrolls-away`. Nói cách khác: `delta=0` trên Desktop **không chứng minh sticky** (vì không có vùng cuộn để cuộn), và trên Mobile header/footer bị trôi theo `MAIN`.

Tiêu chí đo (QA ghi số vào `TR-S13-001` bản mới):

| Tiêu chí | Giá trị đích |
| :--- | :--- |
| Scroll container duy nhất | `div#inventory-<prefix>-scroll.inventory-table-scroll` (`overflow:auto`); `MAIN`/`document` có `scrollTop=0` khi cuộn vùng dữ liệu. |
| Có dữ liệu để cuộn | seed đủ bản ghi (≤ `size` dòng/trang, ví dụ `size=20` với ≥ 30 dòng) để `scrollHeight > clientHeight`; không chấp nhận `scrolledBy=0`. |
| Cuộn thật | `scrollTop` của `.inventory-table-scroll` tăng ≥ 60px. |
| `headDeltaTop` | `|after.top − before.top| ≤ 1px` (thead dính đỉnh vùng cuộn). |
| `footDeltaTop` | Footer là khối ngoài vùng cuộn → `|Δ| ≤ 1px`; KHÔNG suy từ `tfoot` (không tồn tại). |
| Resize | Đổi viewport `1000 → 720`: chiều cao `.inventory-table-scroll` thay đổi, thead vẫn dính. |
| Verdict chấp nhận | `sticky-ok` **kèm** `scrolledBy>0`; **từ chối** `inconclusive-no-scroll-region` và `header-scrolls-away`. |

QA chụp ảnh **trước và sau khi cuộn** trong cùng một bước test; ảnh `scrollTop=0` không được dùng làm bằng chứng sticky.

### 11.3. Mobile 390×844 (BUG-366, BUG-367, BUG-368)

Hiện trạng đo được → đích:

| Hạng mục | Hiện trạng sai | Thiết kế đích |
| :--- | :--- | :--- |
| Sidebar Core | `390×218` mở full-width (`widthRatioOfViewport=1`), y=44..262 (~26% viewport) | Core host tự thu gọn trên 390 (bấm nút "Thu gọn menu"). **Thuộc Core/C1, ngoài write scope plugin** → ghi dependency/Blocker cho PM; plugin bảo đảm nội dung vừa vùng còn lại dù sidebar mở hay thu. Nút thu gọn 28×28 của Core là exception C1, không tính lỗi plugin. |
| Tab strip nav | `scrollWidth=972 / clientWidth=374`, `horizontallyClipped=true`, không có indicator | Wrapper `.inventory-nav-scroll` giữ `overflow-x-auto` + `overscroll-behavior-x:contain`, `-webkit-overflow-scrolling:touch`, `scrollbar-width:thin`; thêm gợi ý mép bằng CSS gradient/mask (không dùng text/i18n). Vuốt tới tab cuối `#inventory-navbar-tab-period-locks` phải thấy & bấm được; `document.overflow=0`. Không sửa shared `app-tab-strip`. |
| Bảng | `x=9, w=679` trên 390, `contentWidthClippedPx=289` | `.inventory-table-scroll` giữ `min-width` hợp lý cho tập cột tối thiểu (từ `width` trong `inventory-screen-configs.ts`), cuộn **ngang nội bộ** trong vùng này; không ép bảng vừa khung bằng cách gập chữ; dùng bộ chọn cột ẩn bớt cột thay vì wrap. `document.overflow=0`. |
| Ô/badge gập dòng | `wrappedCellCount=12`, ví dụ `sku_name="Sản phẩm theo lô & hạn dùng"`, `warehouse_code="KHO-HCM"` gập 2–3 dòng; desktop badge "ĐANG HOẠT / ĐỘNG" gập 2 dòng | `<td>` (`inventory-data-view.component.html:148-155`) thêm `whitespace-nowrap truncate overflow-hidden text-ellipsis`, giữ width cố định từ config; header shared đã `whitespace-nowrap` (xác nhận). Badge: `whitespace-nowrap inline-flex`, 1 dòng. Khi cắt thêm `[attr.title]="cellText(row, column)"` (giá trị dữ liệu đầy đủ — không phải nhãn tĩnh). Giữ nguyên ID `...-cell-<col>-<key>` / `...-badge-<col>-<key>`. Đối chứng: `catalog-admin.component.html:262,269-271` dùng `whitespace-nowrap`. |
| Touch target | Mobile `under40Count=3` — đều là phần tử Core (nút 28×28 "Thu gọn menu", 2 `<label>` không có id) | Plugin-owned controls trong `#inventory-root` đã `>=40px` qua rule CSS mobile (§4.3); giữ nguyên. Core 28×28 = C1, N/A cho plugin. Row-menu fallback `>=40×40`, `overflow=0`. |
| Safe-area | `viewportMeta="width=device-width, initial-scale=1"` (thiếu `viewport-fit=cover`); `settings-layout-nav-2` paddingBottom=0, footer plugin `4px`, `cssRuleMentions=2` | Thêm `viewport-fit=cover` vào `plugin-index.html:7` (standalone dev host; **khi nhúng Core**, Core host phải đặt — dependency ghi cho PM). Trong `.inventory-embed` thêm `padding-bottom: env(safe-area-inset-bottom, 0px)` cho `inventory-<prefix>-footer` và bottom bar/plugin drawer footer; scope plugin, không đụng Core chrome. Khi emulation trả inset=0, assert rule CSS hiện diện + fallback `0px` và ghi rõ. |

### 11.4. Density & Typography (BUG-365, đối chứng catalog/S05)

Đo được (cả Desktop & Mobile, trừ khi ghi chú) → đích, bám `ui_ux_standards.md` Mục 1 & token shared:

| Thành phần | Đo được | Đích | Đánh giá |
| :--- | :--- | :--- | :--- |
| Body | `16px` (Core default, ngoài plugin) | giữ | N/A plugin. |
| Title `#<prefix>-title` | `14px/600` | `text-sm font-semibold uppercase tracking-wider` (13–14px) | Đạt chuẩn §1. |
| Input | `12px` | `text-xs` 12px | Đạt. |
| Button | Desktop `12px`, **Mobile `16px`** | `text-xs` 12px ở cả 2 chế độ; chỉ phình **hitbox** `min-height:2.5rem` trên mobile, **không** phình font-size | Mobile `16px` là lệch (font-size tăng); QA xác định phần tử — nếu plugin-owned đưa về 12px, nếu Core thì C1. |
| `th` | `10px/600` | `text-xs` 12px, `font-semibold uppercase tracking-wider` | **10px dưới sàn 12px → lỗi, cần đổi lên 12px.** Catalog dùng `text-[10px]` cho meta phụ (`catalog-admin.component.html:85`) nhưng chuẩn bắt buộc của inventory rework 2 là 12px theo §1. |
| `td` | `12px`, font-family `ui-monospace...` | 12px `text-xs`; **sans-serif cho ô text**, chỉ dùng `font-mono`/`tabular-nums` cho ô `cellType==='code'`/`'number'` | Monospace đúng cho ô mã (`sku_code`, mẫu đo), nhưng phải audit ô text (`sku_name`): nếu monospace áp dụng toàn bảng thì là lệch, cần chỉnh. |
| Border-radius | input/button/table `0px`, badge `null` | `rounded-none`/`rounded-sm` (ShapeVariant `SHARP`); badge `rounded-sm` | Đạt; cấm `rounded-xl`/`rounded-full`. |
| Spacing | toolbar `6px 8px`, gap `8px`; filter `8px`, gap `6px` | `p-1.5`/`p-2`, `gap-1.5`/`gap-2` | Đạt (nằm trong `p-1/p-1.5/p-2`, `gap-1/1.5/2`). |
| Chiều cao dòng | `h-8` = 32px | 28–34px | Đạt. |

Token dùng chung: `ColorVariant`, `SizeVariant`, `ShapeVariant` từ `@shared/enums/theme.enum`; không tạo enum variant mới cho từng component.

### 11.5. Drawer — padding / safe-area / zIndex (BUG-368)

- Shared `app-drawer` (`drawer.component.html:53,58`) có nền `p-4` / `px-4 py-2.5`. Không sửa shared. Nội dung drawer inventory dùng wrapper density `space-y-1.5` + `p-2` (truyền class vào projected content của `app-drawer`), thay vì `p-4`; nếu shared không có hook override padding nội bộ thì ghi **dependency** tới Core/shared owner (ngoài scope) và giữ nội dung `p-2` trong phần do plugin projection.
- Footer drawer: `<div drawer-footer class="flex items-center gap-2">` — **chỉ layout**; NGHIÊM CẤM thêm `bg-surface`/`bg-*`/`border-t`/`p-*` (NGHIÊM CẤM #26). Thêm `padding-bottom: env(safe-area-inset-bottom, 0px)` trên vỏ drawer/bottom bar trong `.inventory-embed`.
- Xếp chồng: drawer chi tiết/form `zIndex=50`, drawer Audit `zIndex=60`; không Modal. ID giữ nguyên (`inventory-<prefix>-drawer-panel`, `inventory-audit-drawer-panel`).
- QA đo computed `paddingBottom` tại footer/drawer trên mobile emulation, ghi vào `TR-S13-001` bản mới; 0 lỗi i18n/ID phát sinh.

### 11.6. Route deep-link — segment số nhiều & so sánh đúng segment (reading guide §8.1)

- `SCREEN_KEYS` trong `inventory-plugin-shell.component.ts:16-27` dùng **số nhiều**: `warehouses`, `skus`, `stock`, `receipts`, `issues`, `transfers`, `stocktakes`, `stock-card`, `reports`, `period-locks`. `screenFromUrl()` trả `'stock'` cho segment không khớp (`DEFAULT_ROUTE='/stock'`). Hệ quả: `/warehouse` (số ít) rơi về màn **Tồn kho** — ảnh chẩn đoán gắn nhãn "warehouse" thực chất là màn `/stock` (metrics: route `/warehouse` → 9 cột = stock; route `/warehouses` → 7 cột = warehouse thật).
- Đích: dùng `/apps/inventory/warehouses`, `/apps/inventory/skus`, ... đúng §5; **không đổi route config** (đã đúng số nhiều) — chỉ (a) bảo đảm không còn link/nav/dev script dùng `/warehouse`, (b) sửa QA assertion.
- QA assertion: tách pathname, lấy segment đầu sau `/apps/inventory/`, so sánh **bằng chính xác** `=== 'warehouses'`; **cấm** `url.includes('warehouse')` lỏng (khớp nhầm `warehouse`/`warehouses` → false Pass). Deep-link/F5/Back/Forward trên từng route số nhiều phải khôi phục đúng màn hình.

### 11.7. FEFO/FIFO `labelKey` i18n & strategy vào URL (BUG-369)

- `inventory-list-screen.component.ts:195-199`: `pickingStrategyOptions` dùng `label: 'FEFO'/'FIFO'` thô; shared `sharp-select.component.html:29` ưu tiên `label` khi thiếu `labelKey` → hiển thị ASCII thô. Đích: dùng `labelKey` cho cả 3: `inventory.enum.strategy.FEFO`, `.FIFO` (vi: "FEFO (hạn dùng gần nhất trước)" / "FIFO (nhập trước xuất trước)"; en tương ứng), `SERIAL` giữ `enum.inventory.tracking_mode.SERIAL`. Thêm key vào **cả 4 file** dictionary (web + backend resource, vi/en), parity 1-1; định nghĩa TS enum `PickingStrategy` (`FEFO`/`FIFO`/`SERIAL`) trong `inventory.enum.ts`, không string literal.
- `inventory-list-screen.component.ts:170,589-595`: `pickingStrategy = signal('FEFO')` và `changeStrategy()` chỉ `signal.set()` → mất sau F5. Đích: `strategy` là query param trên `/apps/inventory/issues` (`?strategy=FEFO|FIFO|SERIAL`); đọc từ `ActivatedRoute` khi init, ghi ngược `router.navigate([], { queryParams: { strategy }, queryParamsHandling: 'merge' })`; `changeStrategy` cập nhật URL rồi reload suggestions từ giá trị URL-derived. F5/Back/Forward giữ nguyên. Stable ID select = `inventory-issue-filter-strategy` (giữ §7.3). **DES-API không đổi**: backend `pickingSuggestions(id, strategy)` đã nhận `strategy` qua query param hiện hữu.
- Error/empty: nếu `strategy` không hợp lệ trên URL → fallback `FEFO` + ghi log dev, không hiển thị raw value.

### 11.8. Stable ID — giữ nguyên, bỏ fallback `unknown-<index>` (BUG-369)

- Giữ **toàn bộ** ID đã chốt ở §7 (`inventory-<prefix>-screen`, `-toolbar`, `-list-table`, `-footer`, `-scroll`, `-cell-<col>-<key>`, `-badge-<col>-<key>`, ...). BUG-365 yêu cầu không vỡ selector QA cũ.
- `inventory-data-view.component.ts:168`: `rowKey()` trả `unknown-${index}` khi key rỗng/`-` → vi phạm Stable ID (theo index, không phải khóa nghiệp vụ). Đích: mọi row phải có khóa từ `rowIdKey` của config (ví dụ `id`, hoặc composite `warehouse_id-sku_id` cho tồn); nếu row không có khóa dùng được → **bỏ không render row đó** + `console.error` dev, hoặc dùng khóa nghiệp vụ khác đã slug ASCII; **cấm** `unknown-<index>` và mọi ID dạng `row-0`. `slug()` (`component.ts:38-40`) giữ `|| 'unknown'` chỉ cho giá trị key rỗng sau khi đã có khóa hợp lệ — không dùng cho fallback index.
- QA quét DOM: không có id chứa `unknown-`, không có id theo index thuần, không trùng id trong cùng thời điểm.

### 11.9. Ngôn ngữ thị giác đối chứng (BUG-372)

Nguồn: **workflow kiểm chứng độc lập (result `wf_c205d2f7-330`)** + QA chẩn đoán browser thật; ảnh đối chứng đã xem trực tiếp. Đây là **thiết kế mục tiêu chưa kiểm chứng** — QA phải chụp lại ảnh inventory sau sửa cạnh 2 sprint chuẩn trong `TR-S13-001` bản mới, ghi rõ ảnh live hay lịch sử. Không tự đánh PASS khi ảnh vẫn cắt chữ/badge gập/footer lệch.

**Đối chứng 1 — Sprint 07 nhân sự** (`sprint_07_plugin_employee/08_testing/evidence/s07_qa_full/admin_employee_list.png`, đã xem): breadcrumb có icon + "KHÔNG GIAN NHÂN SỰ" (ký hiệu `⌂`/icon, không emoji); title "Nhân sự" lớn hơn + subtitle "Danh sách nhân viên"; nhóm action phải gồm Xuất CSV / Nhập JSON / "+ Thêm nhân viên" / Làm mới; **4 thẻ stat cards** với nhãn + số + icon + phụ đề (TỔNG NHÂN VIÊN 8 / ĐANG LÀM VIỆC 3 / THỬ VIỆC 0 / ĐÃ NGHỈ 0); tab strip có icon + count + gạch chân active (Danh sách nhân viên 8, Đề xuất thay đổi 1, Danh bạ 3...); section bar "DANH SÁCH NHÂN VIÊN" + gợi ý "Chọn một dòng để sửa hồ sơ"; mỗi row ~48px có avatar initials + name/code 2 dòng + nút "Sửa" **có nhãn**; bảng lấp đầy viewport.

**Đối chứng 2 — Sprint 05 catalog** (`sprint_05_catalog_plugin/08_testing/evidence/screenshots/desktop-catalog-1400px.png`, đã xem): footer **full-width**, tổng bên trái / pager bên phải; drawer có band "CHI TIẾT BẢN GHI" + badge trạng thái + metadata block thay vì field dồn. (Ghi chú: ảnh S05/S07/S12 là **ảnh lịch sử** — các plugin này không được cài trong tenant QA; QA không giả vờ là runtime hiện tại, đã nêu ở §12.3.)

**Hiện trạng inventory (ảnh đã xem):** `rework-2026-12-15/FL-01-step-01-mo-danh-muc-kho-desktop.png` (5 dòng rồi trống nửa dưới, badge "ĐANG HOẠT / ĐỘNG" gập 2 dòng), `FL-11-step-01-man-warehouses-desktop.png` (title ~13px ALL-CAPS dán trên card, không breadcrumb/nhóm action rõ, 10 tab nén ~12px không icon/count/gạch chân, cột CHI NHÁNH trống, row ~30px icon-only, footer/pager nhỏ lệch góc phải), `FL-01-step-01-mo-danh-muc-kho-mobile.png` (tab cắt giữa chữ "Phiếu nhập kh..."), `FL-11-step-09-man-reports-desktop.png` (dải đỏ full-width "Thông tin bắt buộc chưa đủ"), `FL-01-step-08/09...png` (drawer title nhỏ + nút ×, 3 field dồn đỉnh + ~700px trống).

**Thiết kế đích — CÓ TRONG PHẠM VI** (chỉ `plugins/inventory/web/**`; giữ mọi stable ID §7; không đổi API/DDL/route; không đụng Core chrome; không cài lib, ưu tiên component `@shared/*`):

| # | Thành phần | Thiết kế đích | Contract/i18n/ID | Phụ thuộc |
| :--- | :--- | :--- | :--- | :--- |
| a | Header plugin | Thêm breadcrumb (icon + `PLUGIN_INVENTORY_TITLE`), title + subtitle ngắn (không banner dài), nhóm action phải dùng `app-sharp-button` (`buttonId` ổn định, `size="sm"`, `shape="sharp"`) | Nhãn/subtitle qua key `inventory.*` đã dịch; icon `app-icon`, Zero-Emoji; title `inventory-<prefix>-title` giữ nguyên | Plugin-owned; breadcrumb hiển thị trong nội dung plugin, không render lại Core topbar (§3) |
| b | Tab strip nav 10 màn | Giữ `app-tab-strip` (`hostId="inventory-navbar"`, `tabIdPrefix="inventory-navbar"`), bảo đảm **không cắt chữ** (scroll ngang đủ rộng + nowrap), có **indicator active rõ (underline)**; thêm count/icon **nếu** `TabItem` của shared hỗ trợ | ID tab `inventory-navbar-tab-<screenKey>` giữ nguyên; labelKey i18n | **C1/dependency:** nếu `app-tab-strip` shared chưa hỗ trợ icon/count/underline → ghi dependency cho Core/shared owner, **không tự sửa shared, không cài lib**; tối thiểu phải đạt "không cắt chữ + underline" bằng scope plugin/CSS hiện có |
| c | Stat cards / section bar | Màn **Tồn kho** bật **5 thẻ stat cards** từ 5 chỉ số DTO **có sẵn** `on_hand`/`reserved`/`available`/`in_transit`/`incoming` (đúng label §8.5) — **KHÔNG gọi API mới, không đụng DES-API 0.4**; các màn khác dùng **section bar ngắn** thay subtitle dài | Nhãn/stat qua `inventory.stock.col.*` i18n; nếu dùng component stat-card shared thì nhận ID chuyên biệt, không input tên `id`; nếu chưa có shared → dependency C1, không tự dựng control native | C1 nếu cần component `stat-card` từ shared chưa tồn tại; dữ liệu đã có trong DTO (không dependency API) |
| d | Row density & cột/action | Row bám **high-density 28–34px** (**KHÔNG copy máy móc 48px** của S07); ẩn cột trống (CHI NHÁNH, NGÀY GHI SỔ...) qua bộ chọn cột `app-table-columns` (§7.1); action có **nhãn i18n** cho thao tác chính (không icon-only) | Giữ ID cell/badge/row/columns §7.3; nhãn action qua `COMMON_EDIT`/`inventory.*`, `buttonId` ổn định | Plugin-owned |
| e | Footer | **Full-width dính**, tổng bên trái / pager bên phải, nằm ngoài vùng cuộn (§11.1 #10) | `inventory-<prefix>-footer`/`-total`/`-pagination`; `app-pagination` + `COMMON_TOTAL_ITEMS` `{total}` | Plugin-owned; shared `app-pagination` đã đúng contract (§8.2) |
| f | Badge & error strip | Badge **1 dòng** (`whitespace-nowrap`, §11.3); màn Báo cáo **chỉ hiện error strip khi có lỗi thật** (thiếu `from`/`to` → `INV_VALIDATION_REQUIRED`), **phải i18n**, không dải đỏ thường trực | `inventory.error.INV_VALIDATION_REQUIRED`, `inventory-toast-error`; ID badge giữ nguyên | Plugin-owned |
| g | Drawer | Thêm **section bar** + metadata block ngắn (pattern S05 "CHI TIẾT BẢN GHI"), thay vì 3 field dồn đỉnh + phần dưới trống; footer vẫn layout-only (§11.5) | Section/metadata label i18n; `panelId` giữ nguyên; NM#26 cấm `bg-*`/`border-t` trong `drawer-footer` | Plugin-owned (projected content); nếu shared `app-drawer` không có hook override padding nội bộ → ghi dependency C1 (§11.5) |

**Tổng hợp dependency C1/shared (không tự sửa trong gói này, ghi cho PM):** (b) icon/count/underline của `app-tab-strip`; (c) component stat-card nếu shared chưa có; (g) hook padding/section của `app-drawer`; cộng các C1 đã ghi ở §11.3/§11.5 (sidebar 218px, nút 28×28, `viewport-fit=cover` khi nhúng Core). Mọi mục C1 vẫn ghi **Pending/Blocker cho PM**, không tính Done cho inventory, không tự đánh PASS.

**Điểm kiểm chứng QA (trong TR-S13-001 bản mới):** chụp cùng viewport (Desktop 1440×1000, Mobile 390×844) ảnh inventory sau sửa cạnh S07 `admin_employee_list.png` + S05 `desktop-catalog-1400px.png`; mỗi gap (a)–(g) có ảnh kèm nhận định "đã thu hẹp" hoặc "giữ nguyên kèm lý do trung thực" (ví dụ row 30px là high-density có chủ đích); 0 cắt chữ, 0 badge gập dòng, footer full-width, error strip i18n chỉ khi có lỗi, drawer có section/metadata; stable ID §7 không đổi, 0 raw key, 0 emoji, `console.error=0`.

### 11.10. Đính chính sau `TR-S13-001` 4.0 (cùng bản 0.5, 2026-12-16)

> Nguồn: `TR-S13-001` **4.0 — Fail** (198 bước: Pass 183 / Fail 15; 0 Critical, **4 High BUG-373/374/375/376 + 1 Medium BUG-377**), 5 item trong `07_items/`, `.tmp/s13-rework2-visual-metrics.json`, `.tmp/s13-rework2-browser-results.json`, ảnh `08_testing/evidence/rework2-2026-12-16/*.png` (nhúng TR 4.0). Mục này là **đính chính contract thiết kế mục tiêu**, ghi đè các nhận định "đạt" tại §11.2/§11.4/§11.5 nếu mâu thuẫn; **không đổi** scope/AC `CONF-S13-001` 1.0, route config, DDL/migration hay contract API (**DES-API giữ 0.4**), không đổi số phiên bản 0.5. Mọi số liệu dưới là **hiện trạng sai đã đo**; cột đích **chưa kiểm chứng**, QA retest trong cùng TR canonical, không tự đánh PASS.

#### 11.10.1. BUG-373 — Mobile ⋮ không mở / sticky `<th>` chặn pointer events / menu đóng vì `scroll`

- **Hiện trạng:** ở `390×844`, bấm `#inventory-<screen>-row-menu-<key>` (biểu tượng ⋮) trên `/warehouses`, `/skus` không mở `#inventory-context-menu` (hết hạn 10 s); trên `/stock` click bị chặn 30 s, Playwright báo `<th id="inventory-stock-list-table-col-actions">` trong `<thead class="sticky top-0 z-10 ...">` **intercepts pointer events** (FL-01 mobile 06/07/17, FL-02 mobile 08/09, FL-08 mobile 06). Nguyên nhân khả nghi: (a) khi script đưa nút vào vùng nhìn, nút nằm dưới thead dính của `.inventory-table-scroll`; (b) `app-context-menu` đăng ký `document.addEventListener('scroll', close, true)` (capture) nên thao tác cuộn/focus lúc mở gửi sự kiện `scroll` làm menu đóng tức thì. Đã chạy sạch lại (`fl01`, `one fl02`) sau khi dọn tiến trình nền — lỗi lặp, không phải nhiễu.
- **Quyết định thiết kế:**
  1. Vùng cuộn `.inventory-table-scroll` thêm `scroll-padding-top` đủ cao để bù chiều cao thead dính (đề xuất `2rem` = 32px, lớn hơn chiều cao thead đo được 28px); mỗi row/menu có `scroll-margin-top` tương đương. Áp qua **class** (`.inventory-table-scroll`, class row/menu), **không dùng selector `#id` trong CSS** theo §4.3.
  2. Menu **chỉ đóng** bằng `pointerdown` bên ngoài panel hoặc `Esc`; **không đóng vì sự kiện `scroll` trong lúc menu đang mở** — bỏ/guard listener `scroll` capture (chuyển sang `pointerdown` ngoài). Nếu listener nằm trong `@shared` `app-context-menu` và không có hook để tắt trong scope plugin → ghi **dependency C1** cho Core/shared owner qua PM (không tự sửa shared, không cài lib).
  3. Bảo đảm hitbox ⋮ **≥40×40px** trên mobile và **không bị header chồng**: điểm giữa nút `document.elementFromPoint(x, y)` phải trả chính nút (`#inventory-<screen>-row-menu-<key>`), không phải `<th>`/`thead`.
- **Stable ID giữ nguyên** `inventory-<screen>-row-menu-<key>` và `inventory-context-menu` (§7.1/§7.3); item menu giữ `inventory-<prefix>-context-menu-<action.idSuffix>`.
- **Kiểm chứng:** FL-01/02/08 mobile bấm ⋮ mở menu, item i18n đầy đủ, "Lọc theo giá trị này" cập nhật `?q=`, "Xem thẻ kho" mở đúng route/filter; ghi `elementFromPoint`, kích thước hitbox và ảnh trước/sau vào `TR-S13-001` bản mới.

#### 11.10.2. BUG-374 — Mobile `/stock` vùng cuộn 45px → 0px khi resize 720

- **Hiện trạng:** tại `390×844`, `#inventory-stock-scroll.clientHeight=45px`, `scrollHeight=1740px`, `bottomGap=1668px`, tỉ lệ bảng/viewport `0.017`; resize `390×720` → `clientHeight=0` (FL-13 mobile step 03 Fail). Cùng baseline `/warehouses` đo `366px` → lỗi tập trung vào chuỗi flex màn `/stock` (nhiều toolbar/tab/filter hơn) ép vùng cuộn. Verdict `sticky-ok` ở step 02 **chỉ hình thức** vì vùng cuộn gần như không tồn tại.
- **Quyết định thiết kế:**
  1. Trên mobile: **thu gọn/ẩn stat cards** (hoặc thay bằng strip compact) và **co filter wrap lại** (giảm padding/gap, giữ cuộn ngang cho tab strip) để trả chiều cao cho vùng dữ liệu; không thêm banner/subtitle dài.
  2. `.inventory-table-scroll` có **`min-height` thực tế**, đề xuất `min(40vh, 240px)` hoặc tương đương, để vùng dữ liệu luôn `>0` và cuộn được ở cả 844 lẫn 720; footer vẫn là khối `shrink-0` dính đáy, nằm ngoài vùng cuộn (§11.1 #9/#10).
  3. **Sticky chỉ nghiệm thu khi vùng cuộn có ý nghĩa**: `clientHeight >= 120px` (ngưỡng tối thiểu chấp nhận), `scrollTop >= 60`, `|headDeltaTop| <= 1`, `|footDeltaTop| <= 1`; từ chối `45px→0px` và `sticky-ok` hình thức.
  4. **Không đụng Core sidebar 218px** — thuộc C1/ngoài write scope plugin; plugin bảo đảm nội dung vừa vùng còn lại dù sidebar mở hay thu (đã ghi dependency cho PM ở §11.3/§11.9).
- **Kiểm chứng:** FL-13 mobile step 01/03 Pass với số đo `clientHeight` trước/sau resize (đề xuất ghi cả giá trị thực đo được), `scrollTop`, `headDeltaTop`, ảnh full-viewport trước/sau cuộn và sau resize nhúng TR.

#### 11.10.3. BUG-375 — Kiểm kê mù chỉ render/lưu 20 của 36 dòng

- **Hiện trạng:** seed 36 dòng kiểm kê nhưng `inventory-list-screen.component.ts:555` gọi `stocktakeLines(id)` **không truyền `size`** → API trả trang mặc định 20; `@for` ở `inventory-list-screen.component.html:238` chỉ render 20 ô `#inventory-stocktake-count-input-<lineId>`; `submitCount()` (`:871-877`) map chỉ `detailLines()` nên 16 dòng còn lại ghi `counted_qty=0`, lệch gain/loss (FL-06 desktop `0×20, 500×20`; mobile `0×20`).
- **Quyết định thiết kế:**
  1. Nạp `GET /stocktakes/{id}/lines` với `size` đủ lớn **và có phân trang/`pageThrough`** — **cấm fix cứng `size=100` rồi chỉ đọc trang 1** (NGHIÊM CẤM #25). Duyệt đến hết `total_pages` (hoặc nếu API trả đủ một trang thì vẫn đối chiếu `total_items` với số dòng đã render); mọi dòng phải có input và nằm trong tập submit.
  2. `submitCount()` gửi đúng `counted_qty` của **mọi dòng đã render**, không mặc định 0 cho dòng chưa nạp; state phân trang (`page`/`size`) **đồng bộ URL** theo AC-18/`?drawer=stocktake` (§5), F5/Back/Forward khôi phục.
  3. **Giữ blind invariant**: DTO/UI không lộ `system_qty`/`variance` trước khi review; giữ `inventory-stocktake-blind-notice` / `inventory-stocktake-drawer-blind-notice`; hiển thị `sku_code` mỗi dòng (§7.3). Stable ID `inventory-stocktake-line-row-<lineId>` / `inventory-stocktake-count-input-<lineId>` / `inventory-stocktake-btn-save-count` giữ nguyên.
  4. **DES-API 0.4 giữ nguyên** — endpoint `/stocktakes/{id}/lines` đã phân paginated; đây là lỗi nạp/submit phía web, không đổi DTO/field/mã lỗi.
- **Kiểm chứng:** FL-06 desktop + mobile render 36 ô input, lưu đúng 36 `counted_qty` (đối chiếu `GET /stocktakes/{id}/lines?size=50`), chứng từ `STOCKTAKE_GAIN/LOSS` đúng; ảnh step 05/06 + số đo số dòng nhúng TR; không tạo item trùng BUG-358/364.

#### 11.10.4. BUG-376 — Mobile drawer wrapper chặn click Ghi nhận / Tạo nhập bù

- **Hiện trạng:** tại `390×844`, mở drawer phiếu `READY_TO_RECEIVE`, bấm `#inventory-receipt-btn-receive` / `#inventory-receipt-btn-backorder` / `#inventory-receipt-row-view-detail-<id>` bị chặn 30 s: `<div class="fixed inset-y-0 w-full sm:w-auto max-w-full flex end-0 justify-end"> intercepts pointer events` (FL-03 mobile step 05/06/07/08 Fail; desktop 8/8 Pass). Wrapper fixed full-width nằm trên nội dung/footer chính drawer trên mobile; `sm:` trở lên dùng `w-auto` nên không bị.
- **Quyết định thiết kế:**
  1. Wrapper overlay đặt `pointer-events:none`; **chỉ panel/bottom drawer** (và các control bên trong) đặt `pointer-events:auto`. Không làm mất backdrop/close: nút đóng/backdrop vẫn nhận click như cũ.
  2. **Scope CSS trong `.inventory-embed`** (plugin-owned), **không sửa `@shared`** `app-drawer`; giữ `zIndex=50` (chi tiết/form) / `60` (audit), xếp chồng không Modal.
  3. `<div drawer-footer>` vẫn **layout-only** `flex items-center gap-2`; **NGHIÊM CẤM** `bg-surface`/`bg-*`/`border-t`/`p-*` bên trong (NGHIÊM CẤM #26 — tránh 2 lớp nền/viền lồng nhau).
- **Kiểm chứng:** FL-03 desktop + mobile 8/8: mọi nút trong drawer nhận click (Ghi nhận, Tạo nhập bù, Đóng), toast "Lưu thành công", phiếu POSTED / phiếu `-BO` tạo đúng; ảnh step 03–08 + ghi rõ lớp chặn đã biến mất. **Lần retest `one fl03` vô hiệu** do fixture nằm ngoài trang đầu (`receipts total_items=136 > size=100`) — số liệu lấy từ lần chạy toàn luồng đầu tiên (BUG-376 §3).

#### 11.10.5. BUG-377 — Nhãn filter mobile không `#id`, font nút 16px; đính chính FL-13 desktop

- **Hiện trạng:** `390×844` `/warehouses` / `/stock`: `under40Count=2` (2 `<LABEL>` `46×15` "Tìm kiếm", `20/50×15` "Kho"/"Trạng thái"), `untaggedCount=3` (3 nhãn không `#id`: "Tìm kiếm", "Trạng thái", "Số dòng/trang 20/50/100/200"), `fonts.button.fontSize=16px/24px` trên mobile so với `12px/16px` desktop. Safe-area rule hiện diện 4 lần — **đạt, không khiếu nại**.
- **Quyết định thiết kế:**
  1. **Mọi label plugin-owned** có `#id` ổn định `inventory-<screen>-filter-<key>-label` (kebab, giữ `filter.key` DTO để tương thích QA); hitbox **≥40px** trên mobile; nhãn i18n qua key đã dịch, Zero-Emoji.
  2. Font chữ nút **12px ở cả 2 chế độ**; mobile **chỉ phình hitbox** (`min-height:2.5rem`) qua rule CSS trong `.inventory-embed`, **không phình font-size** (§4.3/§11.4).
  3. **Đính chính FL-13 desktop:** tiêu chí `≥40px` **chỉ áp dụng mobile** (TP-S13-001 3.0 §3 dòng 7; §12.2 #3). `under40Count=51/141` ở desktop là **high-density 36px có chủ đích, KHÔNG phải defect sản phẩm** — QA phải **sửa assertion trong script** (PM đã giao QA riêng); Architect không tạo defect cho trường hợp này, không đụng `scripts/qa/**`.
- **Stable ID** filter giữ công thức §7.3, chỉ bổ sung hậu tố `-label` cho phần tử `<label>`; control vẫn nhận `inputId`/`buttonId` (không truyền input tên `id`).
- **Kiểm chứng:** FL-13 mobile step 04 Pass với `under40Count=0`, `untaggedCount=0` (3 nhãn có `#id`), `fonts.button.fontSize=12px`; ảnh step 04 mobile + bảng số đo nhúng TR; desktop step 04 ghi chú "assertion script đã sửa", không tính defect.

---

## 12. Truy Vết Rework 2 & Tiêu Chí Nghiệm Thu Nhìn Thấy Được

### 12.1. Truy vết item → thiết kế → AC → kiểm chứng

| Item | Mức | Mục thiết kế 0.5 | AC | Tiêu chí kiểm chứng (số đo / ảnh) | N/A & lý do |
| :--- | :--- | :--- | :--- | :--- | :--- |
| [BUG-365](../../07_items/BUG-365_inventory_data_view_not_filling_viewport.md) | High | §11.1, §11.2 | **AC-18, AC-20** | Desktop 1440×1000: table+footer phủ vùng nội dung, không còn ~478px trống; resize 1000→720 đổi chiều cao vùng bảng; ảnh trước/sau nhúng TR. | — |
| [BUG-366](../../07_items/BUG-366_inventory_mobile_header_scrolls_away_and_table_clipped.md) | High | §11.2, §11.3 | **AC-18, AC-20** | 390×844: sidebar thu gọn (Core), tab vuốt tới tab cuối, bảng cuộn ngang nội bộ, header dính khi cuộn thật (`headDeltaTop≈0`), `overflow=0`, touch plugin-owned ≥40px, ảnh trước/sau. | Sidebar full-width & nút 28×28 = Core/C1, N/A cho write scope plugin (ghi dependency). |
| [BUG-367](../../07_items/BUG-367_inventory_table_cells_wrap_badges_break_lines.md) | High | §11.3 (ô/badge), §11.4 (`td`) | **AC-18, AC-19** | Desktop+Mobile: `wrappedCellCount=0`, badge 1 dòng, ô dài có ellipsis + tooltip, ID cell/badge giữ nguyên; ảnh đối chứng catalog. | — |
| [BUG-368](../../07_items/BUG-368_inventory_missing_safe_area_and_drawer_density.md) | Medium | §11.3 (safe-area), §11.5 | **AC-18, AC-20** | `paddingBottom` footer/drawer có `env(safe-area-inset-bottom)` (hoặc CSS rule hiện diện khi inset=0); drawer content `p-2`/`space-y-1.5`, footer layout-only, zIndex 50/60; 0 lỗi i18n/ID. | `viewport-fit=cover` lúc nhúng = Core host, N/A plugin (dependency); standalone plugin-index.html sửa được. |
| [BUG-369](../../07_items/BUG-369_inventory_raw_fefo_fifo_label_and_local_strategy_state.md) | Medium | §11.7, §11.8 | AC-17, **AC-19** | Select FEFO/FIFO hiện tiếng Việt có dấu/không raw enum; đổi strategy → URL đổi → F5/Back/Forward giữ; DOM không có `unknown-`/index ID. | **AC-17** (workflow callback) thuộc backlog theo §6 — trong item chỉ dùng làm tham chiếu enum/state; phần workflow N/A, xác nhận lại với PM. |
| [REFACTOR-13](../../07_items/REFACTOR-13_inventory_data_view_height_and_layout_alignment.md) | High | §11.1, §11.2, §11.3, §11.4 | **AC-18, AC-19, AC-20** | Chuỗi flex đúng (data-view `flex-1 min-h-0`); vùng scroll duy nhất `.inventory-table-scroll`; resize đổi chiều cao; sticky đo thật; bỏ rule `tfoot` vô dụng; build `inventory:ui:build` SUCCESS. | Không đụng shared/không `.spec.ts` (theo rule) — N/A kiểu sửa shared. |
| [TASK-665](../../07_items/TASK-665_inventory_rework2_full_flow_qa_comparison.md) | High | §11.1–§11.9, §12.2, §12.3 | AC-01..AC-23 (P0), trọng tâm **AC-18/19/20** | Một TR canonical `TR-S13-001` bản mới, 12 luồng FL-01..12 route đúng số nhiều, ảnh từng bước + ảnh đối chứng (S05/S07 + §11.9) nhúng TR; `check-docs.mjs` phạm vi `08_testing` không lỗi. | Backend JUnit/RestAssured: không đổi contract ở rework 2 → chạy lại suite hiện hữu trên PG/Redis thật, không thêm test mới (N/A bổ sung API). P1/S16/Ionic giữ `Not Run`. |
| [BUG-370](../../07_items/BUG-370_inventory_singular_route_falls_back_to_stock.md) | Medium | §11.6, §12.3 | AC-19 | Deep-link `/apps/inventory/warehouses` mở đúng màn; QA assert so sánh **đúng segment** (`=== 'warehouses'`), không `includes()` lỏng; F5/Back/Forward giữ đúng; `/warehouse` có hành động rõ (redirect/not-found i18n), không âm thầm `/stock`. | — |
| [BUG-371](../../07_items/BUG-371_inventory_mobile_untagged_small_touch_targets.md) | Medium | §11.3 (touch target), §7.1/§7.3 (ID), §11.9(d) | AC-18, AC-19 | Mobile 390×844: phần tử plugin-owned trong `#inventory-root` có `#id` ổn định (`inventory-<screen>-filter-*-label` cho nhãn filter) và vùng nhấn `>=40px`; QA đo lại `under40Count` phần plugin = 0; 0 ID thiếu/trùng. | Nút "Thu gọn menu" 28×28 của Core host = C1 carry-over, N/A cho write scope plugin (ghi dependency/Blocker cho PM). |
| [BUG-372](../../07_items/BUG-372_inventory_visual_density_vs_accepted_sprints.md) | High | **§11.9**, §4.2, §12.2 | AC-18, AC-19, AC-20 | Ảnh đối chứng cùng viewport: header breadcrumb/title/subtitle + action group, tab không cắt chữ + underline, stat cards 5 chỉ số (không API mới), row 28–34px high-density, cột trống ẩn qua bộ chọn, footer full-width (tổng trái/pager phải), badge 1 dòng, error strip i18n chỉ khi có lỗi, drawer section bar + metadata; mỗi gap có ảnh + nhận định trung thực. | Icon/count/underline `app-tab-strip`, stat-card, hook padding `app-drawer` nếu shared chưa hỗ trợ = **C1/dependency**, không tự sửa shared/không cài lib; row 30px giữ nếu là high-density có chủ đích (giải thích, không tự PASS). |
| [BUG-373](../../07_items/BUG-373_inventory_mobile_context_menu_unclickable.md) | High | **§11.10.1**, §11.2 | **AC-18**, AC-19 | Mobile 390×844: `elementFromPoint` ở giữa ⋮ trả chính nút (không phải `<th>`), hitbox `>=40px`, menu mở không đóng bởi `scroll`, item i18n + `?q=`/`stock-card` đúng; ảnh FL-01/02/08 mobile + số đo hitbox nhúng TR. | Desktop chuột phải đã Pass; lỗi chỉ trên cảm ứng. Nếu listener nằm ở `@shared` → C1/dependency cho PM. |
| [BUG-374](../../07_items/BUG-374_inventory_mobile_stock_scroll_region_collapses.md) | High | **§11.10.2**, §11.1 | **AC-18, AC-20** | Mobile `/stock`: hiện trạng `clientHeight=45px→0px` → đích `>=120px` ở 844 và 720; `scrollHeight>clientHeight`, `scrollTop>=60`, `|headDeltaTop|<=1`, footer dính; ảnh FL-13 step 01/03 + bảng số đo resize nhúng TR. | Sidebar Core 218px và nút thu gọn 28×28 = C1, N/A cho write scope plugin. |
| [BUG-375](../../07_items/BUG-375_inventory_stocktake_counts_only_first_page.md) | High | **§11.10.3**, §7.3 (kiểm kê) | **AC-11, AC-18, AC-20** | FL-06 desktop+mobile: render 36 ô `inventory-stocktake-count-input-<lineId>`, lưu đúng 36 `counted_qty` (đối chiếu `GET /stocktakes/{id}/lines?size=50`), `STOCKTAKE_GAIN/LOSS` đúng, `pageThrough` không fix cứng `size=100`, page/size đồng bộ URL; ảnh step 05/06 nhúng TR. | DES-API 0.4 giữ (endpoint đã phân trang) — không đổi contract/field; blind không lộ `system_qty`/`variance`. |
| [BUG-376](../../07_items/BUG-376_inventory_mobile_drawer_footer_button_blocked.md) | High | **§11.10.4**, §11.5 | **AC-05, AC-18, AC-19** | FL-03 desktop + mobile 8/8: wrapper `pointer-events:none`, panel `auto`, các nút Ghi nhận/Tạo nhập bù/Đóng nhận click, không còn `intercepts pointer events`; zIndex 50/60, footer layout-only (NM#26); ảnh step 03–08 nhúng TR. | Retest `one fl03` vô hiệu (fixture trang 2, `total_items=136>size=100`) — dùng số liệu lần chạy đầu. Không sửa shared; scope `.inventory-embed`. |
| [BUG-377](../../07_items/BUG-377_inventory_mobile_touch_labels_and_button_font.md) | Medium | **§11.10.5**, §11.4, §7.3 | **AC-18, AC-19** | FL-13 mobile: `under40Count=0`, `untaggedCount=0` (3 nhãn có `#id` `inventory-<screen>-filter-<key>-label`), `fonts.button.fontSize=12px`; ảnh step 04 mobile + bảng số đo nhúng TR. | Desktop `under40Count=51/141` = high-density 36px có chủ đích, **không phải defect**; QA sửa assertion script (PM giao riêng), Architect không đụng `scripts/qa/**`. |

**Ba AC trọng tâm (không đổi nội dung `CONF-S13-001` 1.0):** **AC-18** = Data View/Sticky/Context Menu đúng bố cục & đo được; **AC-19** = Anti-Modal, Route-State, i18n, Zero-Emoji (FEFO/FIFO `labelKey`, strategy URL); **AC-20** = QA Dual-Mode thật, ảnh nghiệm thu nhìn thấy được. Yêu cầu của Chủ dự án là **tiêu chí nghiệm thu bổ sung** cho 3 AC này — không phải scope/AC mới.

### 12.2. Tiêu chí nghiệm thu nhìn thấy được (mô tả bằng bố cục, không phải grep "0 native control")

QA chụp full-viewport và mô tả bằng ngôn ngữ nhìn thấy được; mỗi tiêu chí có số đo đối chiếu:

1. **Desktop 1440×1000, `/apps/inventory/stock`:** bảng và footer phủ kín vùng nội dung bên dưới toolbar/filter/tabs; không còn dải nền trống lớn phía dưới (hiện footer dừng `y=522`, trống ~478px). Khi thu viewport xuống 720, vùng bảng co lại tương ứng, thead vẫn dính. Title "TỒN KHO" + 1 icon info, không banner mô tả dài.
2. **Sticky khi cuộn thật:** bấm/kéo thanh cuộn trong vùng bảng ≥60px; header cột ("MÃ SKU / TÊN / KHO / ...") vẫn nằm ngay dưới toolbar, không trôi đi; footer ("Tổng: N bản ghi", "Trang 1/1", "Số dòng/trang") vẫn dính đáy; ảnh trước/sau cuộn trong cùng bước.
3. **Mobile 390×844:** sidebar mặc định thu gọn (plugin bắt đầu gần đỉnh màn, không bị 218px sidebar đẩy bảng xuống `y=639`); dải tab 10 màn vuốt được tới "Khóa kỳ kho"; bảng cuộn ngang trong khung riêng, các ô "Sản phẩm theo lô & hạn dùng", "KHO-HCM", badge trạng thái **mỗi ô một dòng** (không gập 2–3 dòng); chân bảng có padding an toàn đáy; `overflow=0`.
4. **Font & viền:** chữ cột bảng 12px (không 10px), ô mã dùng font đơn cách nhưng ô tên dùng font thường; nút/chữ/input 12px trên cả desktop/mobile; góc vuông (`0px`/`rounded-sm`), viền mỏng `border-default`, dãn cách `p-1.5`/`p-2`, `gap-1.5`/`gap-2` — nhìn đồng nhất với catalog/employee/office cùng viewport.
5. **i18n & thao tác:** mọi nhãn/tab/badge/tooltip có dấu tiếng Việt đúng khi `vi`; select chiến lược hiện "FEFO (hạn dùng gần nhất trước)" / "FIFO (nhập trước xuất trước)" thay vì chữ thô; đổi chiến lược rồi F5/Back vẫn giữ; 0 raw key, 0 emoji; `console.error=0`.
6. **Drawer:** mở chi tiết/audit, nội dung dày đặc `space-y-1.5`/`p-2`, chân drawer chỉ chứa nút (không khối nền/viền lồng), xếp chồng đúng (detail dưới, audit trên), đáy có padding an toàn; không Modal.
7. **Vùng cuộn mobile có ý nghĩa & sticky thật (BUG-374/373/377):** `/stock` ở `390×844` và sau resize `390×720` phải có `.inventory-table-scroll.clientHeight >= 120px` (đích đề xuất `min(40vh, 240px)`), `scrollHeight > clientHeight`, cuộn thật `scrollTop >= 60` với `|headDeltaTop| <= 1` và footer dính; **từ chối** số đo `45px→0px` và verdict `sticky-ok` hình thức. Đồng thời ⋮ có hitbox `>=40px` không bị thead chặn (BUG-373), nhãn filter có `#id`/hitbox `>=40px` và nút 12px (BUG-377); ảnh trước/sau cuộn + sau resize nhúng TR.

Không dùng tiêu chí thay thế kiểu "0 native control", "grep 0 `.spec.ts`" làm bằng chứng bố cục — đó là kiểm tra tĩnh, phải đi kèm mô tả/ảnh ở trên.

### 12.3. Ảnh đối chứng trước/sau & sprint chuẩn (TASK-665)

Mọi ảnh được **nhúng trực tiếp trong `TR-S13-001` bản mới**, kèm caption route/viewport/timestamp/nguồn; phân biệt 4 loại.

**Hiệu chỉnh thông tin (đã đối soát với QA chẩn đoán 2026-12-16):** ảnh TR cũ `rework-2026-12-15/FL-01-step-01-mo-danh-muc-kho-desktop.png` là **ảnh THẬT, đúng viewport 1440×1000, đúng màn "Danh mục kho"** (5 dòng kho + badge "ĐANG HOẠT / ĐỘNG" gập 2 dòng + nửa dưới trống) — **KHÔNG giả tạo, KHÔNG chụp sai route**. Ảnh **bị sai route** là ảnh chẩn đoán **MỚI** `diagnosis-2026-12-16/inventory-warehouse-desktop.png`: script dùng `/warehouse` số ít → `screenFromUrl()` fallback `/stock`, nên nội dung thực chất là màn Tồn kho (9 cột SKU) dù tên gắn "warehouse". **Không được viết "ảnh TR cũ sai route"** — đó là gán nhầm cho ảnh mới.

| Loại | Ảnh trước (baseline, HEAD `f5bbe582`) | Ảnh sau (QA chụp mới) | Ghi chú / lý do vô hiệu |
| :--- | :--- | :--- | :--- |
| Inventory baseline chẩn đoán — route đúng số nhiều | `diagnosis-2026-12-16/inventory-stock-desktop.png`, `inventory-stock-mobile.png`, `inventory-warehouses-real-desktop.png`, `inventory-warehouses-real-mobile.png` | QA đặt tên `rework2-<route>-<viewport>-after.png` | Chụp đúng route **số nhiều** (`/stock`, `/warehouses`); dùng làm baseline trước/sau. |
| Inventory baseline chẩn đoán — **route SAI, loại trừ** | `diagnosis-2026-12-16/inventory-warehouse-desktop.png`, `inventory-warehouse-mobile.png` | — | Script chẩn đoán dùng `/warehouse` **số ít** → fallback `/stock`; ảnh gắn nhãn "warehouse" nhưng thực chất là màn Tồn kho. **Loại khỏi baseline "Danh mục kho"**, không so sánh với ảnh kho thật. Xem BUG-370 / §11.6. |
| Ảnh TR cũ — **thật, đúng route, vô hiệu về mặt bằng chứng** | `rework-2026-12-15/FL-01-step-01-mo-danh-muc-kho-desktop.png` (1440×1000, đúng màn "Danh mục kho") | — | **Ảnh thật, không giả tạo, không sai route.** TR 3.1 **không làm bằng chứng** vì: (1) assertion route lỏng — script đi `/warehouse` rồi `waitUrl(u => u.includes('/apps/inventory/warehouse'))`, mà `includes()` khớp cả `/warehouses`, nên bước "route Pass" chỉ đúng sau khi bấm tab, không chứng minh deep-link; (2) QA bỏ qua badge gập dòng + khoảng trống nửa dưới **dù ảnh đã thể hiện** rồi vẫn đánh Pass. Chỉ đối chiếu lịch sử, không dùng làm nghiệm thu hiện hành. |
| Sprint chuẩn (đối chứng density/layout) | S05 catalog `desktop-catalog-1400px.png`, `mobile-plugin-390x844.png`; S07 employee `admin_employee_list.png`, `admin_approval_flow_mobile.png`; S12 office `excel-365-home-desktop.png`, `excel-365-mobile.png` | QA chụp inventory cạnh nhau cùng viewport | **Các plugin này KHÔNG được cài trong tenant QA** — ảnh `comparison-*-desktop.png` live là màn "Plugin không khả dụng"; ảnh S05/S07/S12 ở trên là **ảnh lịch sử, KHÔNG phải runtime hiện tại**. QA ghi rõ nhãn này trong TR, không giả vờ. |

### 12.4. Quyết định DES-API

**DES-API giữ nguyên 0.4, không đổi contract.** Lý do: toàn bộ item rework 2 (BUG-365..369, REFACTOR-13, TASK-665) là bố cục/chiều cao/i18n/route-state phía web — không endpoint, DTO, field, enum hay mã lỗi nào đổi. Chiến lược `FEFO`/`FIFO` đã được backend `pickingSuggestions(id, strategy)` nhận qua query param hiện hữu (§11.7); đưa `strategy` vào URL là thay đổi route-state frontend, không phải hợp đồng API. Không cập nhật file `06_designs/api/01_DES-API-S13-001_inventory_api.md`.

---

## 13. Trạng Thái

`Design Ready — Self-reviewed; gate reviewer độc lập Pending` — phiên bản **0.5** cập nhật tại chỗ, giữ ID `DES-UI-S13-001`. Đã đối chiếu code hiện trạng, `.tmp/s13-ui-diagnosis-metrics.json` (HEAD `f5bbe582`), ảnh `diagnosis-2026-12-16/*.png`, `CONF-S13-001` 1.0, `ui_ux_standards.md` Mục 1–8 (đặc biệt Mục 7–8), BUG-348..355 (lịch sử), BUG-365..369, **BUG-370/371/372**, **BUG-373..377**, `TR-S13-001` **4.0 Fail**, `.tmp/s13-rework2-visual-metrics.json` / `.tmp/s13-rework2-browser-results.json` / ảnh `evidence/rework2-2026-12-16/`, REFACTOR-12/13, TASK-664/665, workflow kiểm chứng độc lập `wf_c205d2f7-330` + ảnh đối chứng thật S05 `desktop-catalog-1400px.png` / S07 `admin_employee_list.png` / inventory `rework-2026-12-15/FL-*.png`, DES-API 0.4 (giữ nguyên), đối chứng catalog/employee/office. Phần đã **review kỹ thuật (Self-reviewed)**: chuỗi flex/chiều cao, vùng scroll/sticky đo được, mobile 390×844, density/typography, drawer, route segment, FEFO/FIFO labelKey + strategy URL, stable ID, **ngôn ngữ thị giác đối chứng §11.9 (mục a–g, phân biệt dependency C1)**, **hiệu chỉnh §12.3 (ảnh TR cũ thật/đúng route; ảnh sai route là ảnh chẩn đoán mới; lý do TR 3.1 vô hiệu)**, và **đính chính §11.10 / §12.1–§12.2 theo TR 4.0 (BUG-373..377): pointer/sticky row-menu, vùng cuộn mobile >=120px, pageThrough kiểm kê, overlay drawer, nhãn ID + font 12px; phân biệt defect sản phẩm và assertion script FL-13 desktop** — đã rà soát chéo với code và số đo browser thật (`visual-metrics.json`, `browser-results.json`). **Review này là Self-reviewed; reviewer độc lập chưa có.** Phần **Pending reviewer độc lập / khách hàng**: nghiệm thu trải nghiệm bằng ảnh & số đo mới trong `TR-S13-001` bản mới (QA), gate `REV-S13-003` (PM); sidebar full-width, nút thu gọn 28×28, `viewport-fit=cover` khi nhúng Core, và icon/count/underline `app-tab-strip` / stat-card / hook padding `app-drawer` nếu shared chưa hỗ trợ là dependency C1 ngoài scope plugin (đã ghi cho PM), cộng dependency C1 mới tại §11.10.1 (listener `scroll` của `app-context-menu` nếu nằm ở shared). Đây là contract thiết kế mục tiêu, **chưa phải** code/QA browser đã kiểm chứng; **DES-API giữ nguyên 0.4, không đổi contract**; **không đổi scope/AC** `CONF-S13-001` 1.0; **không đổi route config/DDL**; giữ ID `DES-UI-S13-001`, **giữ phiên bản 0.5**.
