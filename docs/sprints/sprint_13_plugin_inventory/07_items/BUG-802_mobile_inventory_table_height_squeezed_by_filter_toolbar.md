# [BUG-802] Mobile 390×844: filter toolbar xếp dọc chiếm 287–463px, vùng bảng inventory chỉ còn 55–62px (hồi quy follow-up 4)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-802 / Bug UI regression — mobile inventory vertical budget / Sprint 13 — follow-up 4 (2026-12-21) |
| Severity / trạng thái | **Medium** / **Verified — Done** (2026-12-21; QA retest 8.8 trên bundle follow-up 4C — xem §6; đã QA Verified) |
| Reporter / owner-agent | `sdlc-qa` (HANDOFF-S13-FOLLOWUP4-QA 0.1, regression 8.7); đề nghị `sdlc-developer`/`sdlc-architect` xem lại chiều cao filter mobile |
| AC / flow / mức | Bất biến UI/UX: bảng dữ liệu mobile có vùng cuộn dữ liệu dùng được, footer luôn hiển thị; `ui_ux_standards.md` Filter/Toolbar mobile; high-density · **Medium** (bảng chỉ còn 1 dòng dữ liệu tại 390×844; footer/overflow/touch vẫn đạt) |
| Cập nhật / input version | 2026-12-21 / [TR-S13-001 8.7 §26](../08_testing/01_TR-S13-001_inventory_acceptance.md) · [HANDOFF-S13-FOLLOWUP4-QA](./00_HANDOFF-S13-FOLLOWUP4-QA.md) 0.1 · DES-UI-S13-004 0.1 |
| depends_on / blocks / parent | Liên quan [BUG-792](./BUG-792_filter_search_toolbar_misalignment.md) (cùng `app-filter-field`/`app-filter-toolbar`), [BUG-783](./BUG-783_inventory_table_footer_clipped_low_viewport.md) (vertical budget); parent: [FEAT-86](./FEAT-86_inventory_feedback_2026_12_19_rework5.md) |

## 1. Hiện tượng (đo thực tế trên bundle served, V2, 390×844 mobile emulation)

- `stock`: filter toolbar `#inventory-stock-filters` cao **367px** (4 field × 82–86px: label 16px + control 40–44px + slot message 18px + gap/padding), toolbar header 53px, warehouse context + nav + stats chiếm phần còn lại → `.inventory-table-scroll` chỉ còn **clientHeight = 55px** / scrollHeight 2323px (so với **308px** ở follow-up 3, [TR 8.6 §25](../08_testing/01_TR-S13-001_inventory_acceptance.md)); ảnh chụp chỉ thấy 1 dòng dữ liệu bị cắt.
- `warehouses`: filters **463px** (5 field) → vùng bảng **62px** / 2098px.
- `skus`: filters **287px** (3 field) → vùng bảng **238px** / 4528px.
- Các chỉ tiêu khác vẫn đạt: `overflowPx = 0`, footer `inViewport/inMain = true`, touch target ≥40px (0 dưới 40px), 0 `console.error`/`pageerror`, 0 write.
- Nguyên nhân: follow-up 4 chuyển filter sang shared `app-filter-toolbar`/`app-filter-field` — mỗi field mobile có label row 16px + control 40px + message/error slot 18px + gap/padding ≈ 82–86px, xếp 1 cột dọc không có cơ chế thu gọn/cuộn ngang ở mobile cho inventory (trước đây filter là grid/compact thấp hơn nhiều). Tại desktop ≥840×700 ảnh hưởng nhẹ hơn (filters 95–175px) nhưng tại 390×844 làm vùng bảng gần như mất.

## 2. Kết quả mong đợi

- Mobile 390×844: vùng dữ liệu bảng inventory còn tối thiểu ~≥200px (như follow-up 3: 308px ở stock) hoặc có cơ chế thu gọn filter (nút ẩn/hiện filter, cuộn ngang 1 hàng, giảm slot trống khi không có lỗi) để bảng hiển thị được nhiều dòng; giữ footer luôn hiển thị, touch ≥40px, overflow 0, stable ID, i18n.
- Retest: đo `inventory-stock/warehouse/sku-scroll` `clientHeight` tại 390×844; kiểm tra filter vẫn dùng được, không phá matrix C/D mobile (label/control ≥40px, không lệch).

## 3. Bước tái hiện & evidence

1. Đăng nhập V2 trên Web local; mở DevTools mobile emulation 390×844.
2. Vào `/settings/apps/inventory/stock` (hoặc `/warehouses`, `/skus`).
3. Đo `.inventory-table-scroll` clientHeight: 55px (stock), 62px (warehouses), 238px (skus); đo `#inventory-*-filters` height: 367/463/287px.
- Evidence: `08_testing/evidence/followup4-2026-12-21/data/mobile-height-probe.json`; `data/regression-results.json` (`mobile_390x844`: `scroll {ch:55, sh:2323}`, overflow 0, touch 65/0 dưới 40); ảnh `f05-regression/390x844/10-inventory-stock-mobile-390x844.png`, `f05-regression/390x844/12-inventory-stock-mobile-390x844-filters.png`; đối chiếu follow-up 3 `evidence/followup3-2026-12-21/regression-results.json` (`mobile_390x844.info.scroll.ch = 308`).

## 4. Lịch sử

| Phiên bản | Ngày | Người cập nhật | Trạng thái | Nội dung |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-21 | `sdlc-qa` | **Open** | QA 8.7 phát hiện hồi quy follow-up 4: filter toolbar mobile xếp dọc 287–463px làm vùng bảng 55–62px ở stock/warehouses (trước 308px); evidence JSON + ảnh; đề nghị Dev xử lý và QA retest |
| 0.2 | 2026-12-21 | `sdlc-developer` | **Fixed — chờ QA retest** | Dev 4C toggle mobile `inventory-<screen>-filters-toggle` + route `?filters=1`, collapse mặc định; stock scroll 55→399px, controls 40px khi mở; build/deploy + smoke; chờ QA retest 8.8 |

## 5. Dev xử lý 4C (2026-12-21) — Fixed — chờ QA retest

- **Giải pháp:** thêm nút toggle mobile `aria-expanded` + `aria-controls` với stable ID `inventory-<screen>-filters-toggle` (`inventory-data-view.component.html`); host `app-filter-toolbar.inventory-dv-filters` nhận class `inventory-filters-collapsed` khi thu gọn; CSS mobile `max-width:639px` ẩn host collapsed, desktop luôn hiện; route state `?filters=1` trong `inventory-list-screen.component.ts` / `inventory-audit-screen.component.{html,ts}` (`filtersOpen` computed, `toggleFilters()` patch state); i18n `inventory.filter.toggle` ("Bộ lọc"/"Filters") + đếm filter đang bật; thêm CSS ẩn dòng message 18px trống bằng selector đúng `app-filter-toolbar app-filter-field > div > p`.
- **Kiểm chứng thực tế 390×844 (V2, Playwright):** mặc định host `app-filter-toolbar.inventory-dv-filters` mang class `inventory-filters-collapsed` → `display:none`, rect h=0 (`#inventory-stock-filters` bên trong cũng h=0); `.inventory-table-scroll` clientHeight **399px** (trước 55px); click `#inventory-stock-filters-toggle` → URL `?filters=1`, host h=279, controls (input/select/toggle) min height **40px**, overflow 0; F5 giữ `?filters=1` và mở; click lại → URL bỏ `filters`, host h=0, scroll trở lại 399px. `warehouses`/`skus` collapse mặc định scroll **480px**; desktop 1440 filter luôn hiện, không có toggle, controls 32px; 0 console.error/bad response.
- **Cách mở cho QA retest:** trên mobile bấm `#inventory-<screen>-filters-toggle` (ví dụ `#inventory-stock-filters-toggle`, `#inventory-warehouse-filters-toggle`, `#inventory-sku-filters-toggle`, `#inventory-audit-filters-toggle`) hoặc mở URL có `?filters=1`; trạng thái giữ qua F5/Back/Forward. Matrix C/D mobile phải mở toggle trước khi đo control/label.

## 6. QA retest 8.8 (2026-12-21) — **Pass → Verified — Done**

- **Baseline:** branch `feat/sprint-13-rework4-inventory`, HEAD `bbd537719d81b50a68de4eb83bb8dd563f85c012` + working tree follow-up 3+4B+4C chưa commit (QA không sửa code/config/nginx/loader/DB; không commit/push); 4 container healthy; served `index.html` md5 `d901572470c90ed68f10cf0c4e6d9f5e`; token served == recompute 10 styles (mask trong evidence); 10/10 module `main.js` served==local; tenant `qa-s22-demo`; QA read-only 0 write. Chi tiết + ảnh: [TR-S13-001 8.8 §27](../08_testing/01_TR-S13-001_inventory_acceptance.md).
- **Đo thật (`docs/sprints/sprint_13_plugin_inventory/08_testing/evidence/followup4d-2026-12-21/data/bugs-b.json` `bug802`; `docs/sprints/sprint_13_plugin_inventory/08_testing/evidence/followup4d-2026-12-21/regression-results.json` `mobile_390x844`; ảnh `docs/sprints/sprint_13_plugin_inventory/08_testing/evidence/followup4d-2026-12-21/f06-bug-verify/390x844/802-{stock,warehouses,skus,audit}-{collapsed,open}.png`, `f06-bug-verify/1440x1000/802-desktop-filter-always-visible.png`, `docs/sprints/sprint_13_plugin_inventory/08_testing/evidence/followup4d-2026-12-21/f05-regression/390x844/10-inventory-stock-mobile-390x844.png`, `13-inventory-stock-filters-open-mobile-390x844.png`):**
  - Mobile 390×844 mặc định: cả 4 màn stock/warehouses/skus/audit có `inventory-filters-collapsed` (`display:none`, toolbarH=0); vùng bảng **399 / 480 / 480 / 480px** (sh 2323/2098/4528/4528); toggle visible h=40 (`inventory-stock-filters-toggle`, `inventory-warehouse-filters-toggle`, `inventory-sku-filters-toggle`, `inventory-audit-filters-toggle`, `aria-expanded=false`, `aria-controls` khớp); footer trong viewport/main; overflow 0; touch<40 = 0.
  - Mở toggle: URL `?filters=1`; `aria-expanded=true`; controls `stock 4 / warehouses 5 / skus 3 / audit 3` field tất cả h=40px, `labelNotColumn=0`; overflow 0; footer hiển thị; F5 giữ `?filters=1` + mở; stock Back giữ `?filters=1` mở; collapse: URL sạch, vùng bảng trở lại 399/480px.
  - Desktop 1440×1000: filter luôn hiện (toolbarVisible=true, toggle ẩn), controls 32px, overflow 0.
- **Kết luận:** `BUG-802` **Pass → Verified — Done** (đóng); giữ lịch sử Open 8.7.
