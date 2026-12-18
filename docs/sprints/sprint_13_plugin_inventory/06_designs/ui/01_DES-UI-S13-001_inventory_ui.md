# [DES-UI-S13-001] Thiết Kế Giao Diện `plugins/inventory` (Web Desktop & Mobile Ionic)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | DES-UI-S13-001 / Thiết kế UI/UX (Bước 06) / Sprint 13 |
| Trạng thái / phiên bản / cập nhật | **Design Ready — Self-reviewed; gate reviewer độc lập / khách hàng Pending** / **0.7** / 2026-12-16 |
| Owner / reviewer | Solution Architect (`sdlc-architect`) / Reviewer PM (không có reviewer độc lập → **Self-reviewed**; gate độc lập/khách hàng `Pending`) |
| Đầu vào | [SOL-S13-001](../../05_solutions/01_SOL-S13-001_inventory_solution.md) 0.1 · [ADR-S13-003](../../05_solutions/04_ADR-S13-003_cross_plugin_and_printing.md) 0.1 · [DES-API-S13-001](../api/01_DES-API-S13-001_inventory_api.md) 0.3 · [CONF-S13-001](../../04_confirmation/01_CONF-S13-001_sprint_13_scope_and_ac.md) 1.0 (`AC-18`, `AC-19`, `AC-20`) · [00_READING_GUIDE.md](../../00_READING_GUIDE.md) §7 (yêu cầu làm lại 2026-12-15) · [BUG-348](../../07_items/BUG-348_inventory_vi_i18n_missing_diacritics.md) · [BUG-349](../../07_items/BUG-349_inventory_ui_inconsistent_shared_components.md) · [BUG-350](../../07_items/BUG-350_tr_s13_incomplete_flow_screenshots.md) · [BUG-351](../../07_items/BUG-351_inventory_raw_pagination_and_title_key.md) · [BUG-352](../../07_items/BUG-352_inventory_issue_lines_pick_flow.md) · [BUG-353](../../07_items/BUG-353_inventory_pagination_total_items_zero.md) · [BUG-354](../../07_items/BUG-354_inventory_api_dto_ui_field_mismatch.md) · [BUG-355](../../07_items/BUG-355_inventory_unlock_period_sod_checker.md) · [REFACTOR-12](../../07_items/REFACTOR-12_inventory_ui_standardization_shared_sprints.md) · [TASK-664](../../07_items/TASK-664_inventory_full_flow_qa_per_step_evidence.md) · [ui_ux_standards.md](../../../../../.agents/rules/ui_ux_standards.md) Mục 1–8 · **[00_READING_GUIDE.md](../../00_READING_GUIDE.md) §8 / §8.1 (rework 2)** · **[BUG-365](../../07_items/BUG-365_inventory_data_view_not_filling_viewport.md)** · **[BUG-366](../../07_items/BUG-366_inventory_mobile_header_scrolls_away_and_table_clipped.md)** · **[BUG-367](../../07_items/BUG-367_inventory_table_cells_wrap_badges_break_lines.md)** · **[BUG-368](../../07_items/BUG-368_inventory_missing_safe_area_and_drawer_density.md)** · **[BUG-369](../../07_items/BUG-369_inventory_raw_fefo_fifo_label_and_local_strategy_state.md)** · **[BUG-370](../../07_items/BUG-370_inventory_singular_route_falls_back_to_stock.md)** · **[BUG-371](../../07_items/BUG-371_inventory_mobile_untagged_small_touch_targets.md)** · **[BUG-372](../../07_items/BUG-372_inventory_visual_density_vs_accepted_sprints.md)** · **[REFACTOR-13](../../07_items/REFACTOR-13_inventory_data_view_height_and_layout_alignment.md)** · **[TASK-665](../../07_items/TASK-665_inventory_rework2_full_flow_qa_comparison.md)** · **số đo browser thật `.tmp/s13-ui-diagnosis-metrics.json` (capture 2026-12-16T03:04Z, HEAD `f5bbe582`)** · **ảnh `08_testing/evidence/diagnosis-2026-12-16/*.png`** · **đối chứng `plugins/catalog/web/src/app/features/catalog/catalog-admin.component.html`, S05/S07/S12, `plugins/office-webapp/web/src/styles.css`** · **workflow kiểm chứng độc lập (result `wf_c205d2f7-330`, nguồn BUG-372)** · **ảnh đối chứng thật: S07 `sprint_07_plugin_employee/08_testing/evidence/s07_qa_full/admin_employee_list.png`, S05 `sprint_05_catalog_plugin/08_testing/evidence/screenshots/desktop-catalog-1400px.png`, inventory `rework-2026-12-15/FL-01-step-01-mo-danh-muc-kho-{desktop,mobile}.png`, `FL-11-step-01-man-warehouses-desktop.png`, `FL-11-step-09-man-reports-desktop.png`, `FL-01-step-08/09...png`** |
| Đọc trước / đọc tiếp | [DES-API-S13-001](../api/01_DES-API-S13-001_inventory_api.md) / [TRACE-S13-001](../01_TRACE-S13-001_ac_traceability.md) |
| Đầu vào bổ sung (0.7) | [CONF-S13-002](../../04_confirmation/02_CONF-S13-002_inventory_scope_delta_2026-12-16.md) 2.0 (**AC-29..33**, BA viết song song — Architect chỉ tham chiếu ID) · [00_READING_GUIDE.md](../../00_READING_GUIDE.md) **§9.2** (PM chốt quyết định 2026-12-16) · [TR-S13-001](../../08_testing/01_TR-S13-001_inventory_acceptance.md) **4.7 §11.9** · source thật: `src/frontend/shared/components/pagination/pagination.component.{ts,html}:1-4`, `src/frontend/shared/components/sharp-button/sharp-button.component.{ts:12-24,html:1-13}`, `src/frontend/shared/components/section-nav/section-nav.component.ts:9-17`, `src/frontend/web/src/app/features/settings/settings-layout.component.ts:120-139,141-154`, `src/frontend/web/src/app/app.routes.ts:249-259`, `plugins/inventory/web/src/app/components/inventory-data-view.component.html:205,229-265,274-292`, `plugins/inventory/web/src/app/core/inventory-screen-configs.ts:118-123,193,229,306,332,333,371`, `plugins/inventory/web/src/app/screens/inventory-list-screen.component.{html:273-301,349-379,427-457,502-524,605-621,682-697,ts:925-941,1219-1226}`, `plugins/inventory/web/src/app/inventory-plugin-shell.component.ts:14-51,178-186,205-221`, `plugins/inventory/plugin.json:124-150`, `plugins/inventory/web/src/i18n/vi.json:332-333,97-117`, QA `scripts/qa/inventory-rework-browser.mjs:553,584,619,1462` · item PM `BUG-384/385`, `TASK-671..675`, `TASK-679`, backlog `TASK-680..682`, blocked `TASK-683` · evidence trước: `08_testing/evidence/rework2-2026-12-16/`, `08_testing/evidence/scope-delta-2026-12-16/` |

> **Phạm vi 0.2 (rework UI, không đổi scope/AC):** cập nhật thiết kế hiện trạng giao diện `plugins/inventory/web/**`, `plugins/inventory/plugin.json` (`title_key`) và dữ liệu i18n Core/plugin cho BUG-348, BUG-349, BUG-351, REFACTOR-12; bổ sung contract nghiệm thu cho BUG-350/TASK-664. **Không** đổi API, DB/schema, entity, route hay scope/AC `CONF-S13-001` 1.0. Baseline đối chiếu: branch `feat/sprint-13-plugin-inventory`, working tree rework (HEAD `d3cf416e` + thay đổi chưa commit); đây là **thiết kế mục tiêu**, chưa phải code đã kiểm chứng.

> **Phạm vi 0.3 (bổ sung contract UI cho BUG-352..355, không đổi scope/AC `CONF-S13-001` 1.0, không đổi DDL/route):** note ngắn các thay đổi UI bắt buộc theo DES-API 0.3 — nạp `GET /issues/{id}/lines` trước khi pick; dùng field DTO enrichment mới (transfer cột `from_warehouse_code`/`to_warehouse_code`, period `status`, audit drawer mapping); input `checker_user_id` cho mở kỳ (`inventory-period-input-checker-user-id`); i18n enum/reason mới. Các stable ID/nội dung 0.2 khác giữ nguyên.

> **Phạm vi 0.4 (sửa 9 defect QA tìm thấy ở TR-S13-001 3.0, không đổi scope/AC/DDL/route):** (1) drawer kho/SKU có `?id=` là chi tiết read-only (`<screen>-detail-form`, ẩn nút Lưu), `drawer=create` mới là form tạo; (2) select trạng thái dùng toàn bộ enum Java (`InventoryVoucherStatus`, `InventoryStocktakeStatus`) qua `enum.inventory.*` i18n; (3) báo cáo `report=aging` đổi bộ cột sang `sku_code/lot_no/on_hand_qty/bucket` (`alternateColumns`) và thêm nhãn i18n nhóm hạn dùng; (4) context menu `view_card` truyền `sku_id` (không phải `skuId`); (5) bảng tồn dùng tham số `q` đã có hiệu lực từ backend; (6) màn Báo cáo không gọi API khi thiếu `from`/`to`, hiển thị i18n `INV_VALIDATION_REQUIRED`; (7) drawer phiếu xuất có nút `inventory-issue-btn-post` (tách bạch pick/ghi sổ theo DES-API); (8) dòng kiểm kê hiển thị `sku_code`; (9) PATCH trạng thái SKU ghi audit `STATUS_CHANGE`. Mọi ID ổn định mới đều theo `inventory-<screen>-<element>`; i18n vi/en đồng bộ trong cả bundle plugin và resource backend.

> **Phạm vi 0.5 (rework 2, 2026-12-16 — ghi đè đánh giá PASS trước đó, không đổi scope/AC/DDL/route/contract API):** Chủ dự án đánh giá "giao diện sprint 13 hoàn toàn chưa đạt"; `TR-S13-001` 3.1 / `REV-S13-002` 1.0 bị coi là bằng chứng vô hiệu về trải nghiệm (giữ trong lịch sử để đối chiếu). Bản 0.5 bổ sung contract **nhìn thấy được** cho BUG-365..369 / REFACTOR-13 / TASK-665: (a) chuỗi flex/chiều cao host→shell→screen→data-view→scroll→footer; (b) sticky table đo bằng **cuộn thật** với vùng scroll duy nhất `.inventory-table-scroll`; (c) mobile 390×844 (sidebar, tab strip, horizontal scroll, nowrap/ellipsis, badge 1 dòng, touch `>=40px`, safe-area); (d) density/typography bám token shared + đối chứng catalog; (e) drawer padding/safe-area/zIndex; (f) route deep-link segment số nhiều + so sánh đúng segment; (g) FEFO/FIFO `labelKey` i18n + strategy vào URL; (h) stable ID giữ nguyên, bỏ fallback `unknown-<index>`. Mọi mo tả là **thiết kế mục tiêu chưa kiểm chứng**; QA đo/thêm ảnh vào `TR-S13-001` bản mới. Chi tiết §11–§12. **DES-API giữ nguyên 0.4, không đổi contract** (§12.4).

> **Bổ sung tại chỗ (cùng bản 0.5, 2026-12-16 — không đổi scope/AC/route/DDL/contract API):** (1) thêm §11.9 "Ngôn ngữ thị giác đối chứng" theo BUG-372, nguồn workflow kiểm chứng độc lập `wf_c205d2f7-330` + ảnh đối chứng thật S05/S07/inventory; (2) **hiệu chỉnh §12.3** — ảnh TR cũ `rework-2026-12-15/FL-01-step-01-mo-danh-muc-kho-desktop.png` là **ảnh thật, đúng viewport 1440×1000, đúng màn "Danh mục kho"**, KHÔNG giả tạo/KHÔNG sai route; ảnh **sai route** là ảnh chẩn đoán **mới** `diagnosis-2026-12-16/inventory-warehouse-desktop.png` (script dùng `/warehouse` số ít → fallback `/stock`); TR 3.1 vô hiệu vì assertion route lỏng (`includes()` khớp cả `/warehouses`) + QA bỏ qua badge gập dòng/khoảng trống dù ảnh đã thể hiện; (3) đưa BUG-370 (route số ít), BUG-371 (touch target thiếu id), BUG-372 (visual language) vào input/truy vết §12.1. Giữ nguyên số phiên bản 0.5 và kết luận `Design Ready — Self-reviewed; reviewer độc lập Pending`.

> **Bổ sung tại chỗ thứ hai (cùng bản 0.5, 2026-12-16 — sau `TR-S13-001` 4.0 Fail):** thêm §11.10 "Đính chính sau TR 4.0" cho **BUG-373..377** (nguồn: `TR-S13-001` 4.0 `Fail`, 5 item trong `07_items/`, `.tmp/s13-rework2-visual-metrics.json`, `.tmp/s13-rework2-browser-results.json`, ảnh `08_testing/evidence/rework2-2026-12-16/`); cập nhật truy vết §12.1, tiêu chí §12.2 và trạng thái §13. **Không đổi** scope/AC `CONF-S13-001` 1.0, route config, DDL/migration hay contract API — **DES-API-S13-001 giữ 0.4**; không đổi số phiên bản 0.5. Các con số trong §11.10 là hiện trạng sai đã đo, thiết kế đích chưa kiểm chứng; QA retest trong cùng TR canonical.

> **Phạm vi 0.7 (yêu cầu thứ ba 2026-12-16 — bổ sung §15, giữ nguyên 0.1–0.6):** nguồn `CONF-S13-002` 2.0 (`AC-29`..`AC-33`, BA viết song song) + quyết định chốt của PM tại `00_READING_GUIDE.md` §9.2. Năm nhóm: (AC-29) footer bảng adopt `app-pagination` canonical + input shared `totalId`/`showTotal` (TASK-671, owner Core/shared), inventory bỏ wrapper `bg-surface+border-t` và span tổng trùng; (AC-30) toast inventory-owned giữ nguyên stack góc trên phải `z-40` + inline drawer, **không** shared toast; (AC-31) 10 màn đăng ký submenu + Core settings children, giữ tab strip/route state, không `view` param trên menu; (AC-32) click dòng = chi tiết, bỏ nhãn "Xem chi tiết", tác vụ phụ vào context menu/3 chấm, 3 mục disable ẩn hẳn, icon-only button có `[attr.aria-label]` i18n; (AC-33) ô lô/HSD/serial vào 4 drawer + form SKU min/max/safety_stock, picker `warehouse_id`/`sku_id`/user mở kỳ + danh mục lý do có "Khác", bỏ UUID random client. **Ranh giới:** không đổi scope/AC `CONF-S13-001` 1.0; DELTA do `CONF-S13-002` quản lý; không đổi route config/DDL/migration; **DES-API-S13-001 giữ 0.4** (DES-API-S13-002 0.1 là thiết kế Proposed riêng cho `CONF-S13-003`, chưa duyệt); mô hình nghiệp vụ kho lạnh/shelf-life **không code** trước approval. Mọi nội dung §15 là **thiết kế mục tiêu chưa kiểm chứng**; QA retest trong **một TR canonical** `TR-S13-001` 4.8 (giữ lịch sử).

---

## 1. Lịch Sử Phiên Bản & Quyết Định Chính

| Phiên bản | Ngày | Tác giả | Nội dung |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-15 | `sdlc-architect` | Thiết kế UI ban đầu: route/query state, 10 màn hình, stable ID cơ sở, i18n key mẫu, hành trình Desktop/Mobile. Đã triển khai một phần; QA v2.1 phát hiện UI lệch chuẩn, tiếng Việt mất dấu, raw key/param. |
| 0.2 | 2026-12-15 | `sdlc-architect` | Rework theo yêu cầu Chủ dự án (`00_READING_GUIDE.md` §7) và BUG-348/349/350/351, REFACTOR-12, TASK-664: bỏ chrome trùng Core, chốt bộ `@shared/*`, bố cục/CSS mobile-only, tiếng Việt có dấu toàn bộ, chốt `COMMON_*` và `PLUGIN_INVENTORY_TITLE`, cập nhật stable ID, bổ sung contract QA ảnh từng bước. Giữ ID `DES-UI-S13-001`, giữ nguyên scope/AC `CONF-S13-001` 1.0. |
| 0.3 | 2026-12-15 | `sdlc-architect` | Bổ sung contract UI cho DES-API 0.3 / BUG-352..355: issue drawer gọi `/issues/{id}/lines` + dùng `actual_qty`; transfer column key `from_warehouse_code`/`to_warehouse_code` (stable ID header đổi theo); unlock period input `inventory-period-input-checker-user-id` (+ reason) và SoD error; i18n `enum.inventory.period_status.*`, `enum.inventory.active_status.*`, key field mới; audit drawer mapping `auditEntityType`/UUID id; `BinDto` dùng `is_frozen`/`is_default`/`name`. Không đổi scope/AC, không đổi DDL/route; các ID 0.2 khác giữ nguyên. |

| 0.4 | 2026-12-16 | `sdlc-architect` | Sửa 9 defect QA (TR 3.0): drawer master-data read-only khi có `?id=`, select trạng thái full enum, cột động `report=aging`, `sku_id` đúng khi vào thẻ kho từ context menu, `q` tồn kho có hiệu lực, chặn gọi XNT thiếu khoảng thời gian, nút ghi sổ phiếu xuất tách khỏi Pick, dòng kiểm kê hiện `sku_code`, audit PATCH SKU status. Không đổi scope/AC/DDL/route. |
| 0.5 | 2026-12-16 | `sdlc-architect` | **Rework 2** theo chỉ đạo Chủ dự án (ghi đè PASS `TR-S13-001` 3.1 / `REV-S13-002` 1.0). Bổ sung contract nhìn thấy được: chuỗi flex/chiều cao host→shell→screen→data-view→scroll→footer, sticky bằng cuộn thật (vùng scroll duy nhất `.inventory-table-scroll`), mobile 390×844 (tab strip/sidebar/horizontal scroll/nowrap/safe-area/touch), density typography đối chứng catalog, drawer padding/safe-area/zIndex, route segment số nhiều + so sánh đúng segment, FEFO/FIFO `labelKey` + strategy vào URL, bỏ fallback ID `unknown-<index>`; bảng truy vết BUG-365..369/REFACTOR-13/TASK-665; tiêu chí ảnh đối chứng trước/sau + sprint chuẩn (ảnh lịch sử ghi rõ không phải runtime). Giữ ID `DES-UI-S13-001`, giữ nguyên scope/AC `CONF-S13-001` 1.0, không đổi DDL/route/contract API (DES-API giữ 0.4). |
| 0.6 | 2026-12-16 | `sdlc-architect` | **Scope delta UI** theo `CONF-S13-002` (AC-24..AC-28, do BA viết song song — Architect chỉ tham chiếu ID AC, không sửa file CONF). Bổ sung §14: (AC-24) thanh ngữ cảnh kho + mỗi dòng chứng từ hiện `code - name` (không UUID), kho chọn được, đồng bộ `?warehouse=<code>` sống qua F5/Back/Forward, lọc toàn bộ dòng theo kho; (AC-26) bỏ mọi fallback UUID dùng code/tên/số, một định dạng ngày `dd/MM/yyyy HH:mm` cho vi/en, stepper 1-2-3 có `?step=` + ID ổn định, danh sách pattern cấm + ảnh trước/sau cùng viewport; (AC-27) dời toast plugin-owned từ khối `shrink-0` cuối section sang stack cố định góc trên phải/gần action hoặc inline drawer, 3 biến thể i18n + auto-hide + đánh giá ảnh hưởng shared; (AC-28) SKU picker autocomplete plugin-owned (code/tên/UoM/chế độ truy xuất), debounce 250ms, bàn phím, hitbox >=40px; (AC-25) ma trận vai trò Thủ kho/Checker/Kế toán/Quản trị kho map permission có thật. Giữ ID `DES-UI-S13-001`; **không đổi scope/AC CONF-S13-001 1.0** (delta do CONF-S13-002 quản lý), không đổi DDL/route; DES-API enrichment **additive** (nếu field UI thiếu) không phá contract — DES-API giữ 0.4. |
| 0.7 | 2026-12-16 | `sdlc-architect` | **Yêu cầu thứ ba** theo `CONF-S13-002` 2.0 (`AC-29`..`AC-33`) + PM chốt [`00_READING_GUIDE.md` §9.2](../../00_READING_GUIDE.md). Bổ sung §15: (AC-29) footer dùng `app-pagination` canonical class + input shared `totalId`/`showTotal` (TASK-671), inventory bỏ wrapper `bg-surface+border-t`/span tổng trùng, giữ selector QA `#inventory-<prefix>-total`/`-pagination-*`; document-template cùng lỗi → backlog TASK-680; (AC-30) toast plugin-owned top-right `z-40` + inline drawer giữ nguyên, ID `inventory-toast-*` một instance, rủi ro ghi rõ, shared toast → backlog TASK-681; (AC-31) 10 screen vào `ui_manifest`/`plugin.json`, Core settings children (`settings-layout` bỏ dedupe, `SectionNavItem.children` {path,labelKey,icon,permission}), giữ tab strip + route state, wildcard route có sẵn, không `view` param, tradeoff 2 lớp + ID menu ổn định; (AC-32) click dòng = drawer chi tiết, bỏ nhãn "Xem chi tiết", edit/phụ vào context menu/3 chấm, 3 mục disable ẩn, icon-only `[attr.aria-label]` i18n, bàn phím → backlog TASK-682; (AC-33) ô lô/HSD/serial 4 drawer + form SKU min/max/safety_stock, picker warehouse/SKU/user mở kỳ (exclude maker) + lý do "Khác", bỏ UUID random client, cấm `app-catalog-picker`/REST cross-plugin, UoM/category/partner blocked TASK-683. Giữ ID `DES-UI-S13-001`; **không đổi** scope/AC `CONF-S13-001` 1.0, route, DDL; **DES-API-S13-001 giữ 0.4**; `DES-DB/API-S13-002` 0.1 Draft/Proposed chờ `CONF-S13-003`. |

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

`Design Ready — Self-reviewed; gate reviewer độc lập Pending` — phiên bản **0.5** cập nhật tại chỗ, giữ ID `DES-UI-S13-001`. Đã đối chiếu code hiện trạng, `.tmp/s13-ui-diagnosis-metrics.json` (HEAD `f5bbe582`), ảnh `diagnosis-2026-12-16/*.png`, `CONF-S13-001` 1.0, `ui_ux_standards.md` Mục 1–8 (đặc biệt Mục 7–8), BUG-348..355 (lịch sử), BUG-365..369, **BUG-370/371/372**, **BUG-373..377**, `TR-S13-001` **4.0 Fail**, `.tmp/s13-rework2-visual-metrics.json` / `.tmp/s13-rework2-browser-results.json` / ảnh `evidence/rework2-2026-12-16/`, REFACTOR-12/13, TASK-664/665, workflow kiểm chứng độc lập `wf_c205d2f7-330` + ảnh đối chứng thật S05 `desktop-catalog-1400px.png` / S07 `admin_employee_list.png` / inventory `rework-2026-12-15/FL-*.png`, DES-API 0.4 (giữ nguyên), đối chứng catalog/employee/office. Phần đã **review kỹ thuật (Self-reviewed)**: chuỗi flex/chiều cao, vùng scroll/sticky đo được, mobile 390×844, density/typography, drawer, route segment, FEFO/FIFO labelKey + strategy URL, stable ID, **ngôn ngữ thị giác đối chứng §11.9 (mục a–g, phân biệt dependency C1)**, **hiệu chỉnh §12.3 (ảnh TR cũ thật/đúng route; ảnh sai route là ảnh chẩn đoán mới; lý do TR 3.1 vô hiệu)**, và **đính chính §11.10 / §12.1–§12.2 theo TR 4.0 (BUG-373..377): pointer/sticky row-menu, vùng cuộn mobile >=120px, pageThrough kiểm kê, overlay drawer, nhãn ID + font 12px; phân biệt defect sản phẩm và assertion script FL-13 desktop** — đã rà soát chéo với code và số đo browser thật (`visual-metrics.json`, `browser-results.json`). **Review này là Self-reviewed; reviewer độc lập chưa có.** Phần **Pending reviewer độc lập / khách hàng**: nghiệm thu trải nghiệm bằng ảnh & số đo mới trong `TR-S13-001` bản mới (QA), gate `REV-S13-003` (PM); sidebar full-width, nút thu gọn 28×28, `viewport-fit=cover` khi nhúng Core, và icon/count/underline `app-tab-strip` / stat-card / hook padding `app-drawer` nếu shared chưa hỗ trợ là dependency C1 ngoài scope plugin (đã ghi cho PM), cộng dependency C1 mới tại §11.10.1 (listener `scroll` của `app-context-menu` nếu nằm ở shared). Đây là contract thiết kế mục tiêu, **chưa phải** code/QA browser đã kiểm chứng; **DES-API giữ nguyên 0.4, không đổi contract**; **không đổi scope/AC** `CONF-S13-001` 1.0; **không đổi route config/DDL**; giữ ID `DES-UI-S13-001`, **giữ phiên bản 0.5** (đây là trạng thái của bản 0.5; bản hiện hành là **0.6** — xem §14).

---

## 14. Scope Delta 2026-12-16 — Ngữ Cảnh Kho, Hiển Thị Không UUID, Stepper, Toast & SKU Picker (0.6)

> **Input & ranh giới.** Nguồn AC mới: `04_confirmation/02_CONF-S13-002_inventory_scope_delta_2026-12-16.md` (BA viết song song; Architect **chỉ tham chiếu AC-24..AC-28**, không sửa file CONF, không tự duyệt thay khách hàng). Baseline code đã đọc trực tiếp: `inventory-list-screen.component.{html,ts}`, `inventory-data-view.component.{html,ts}`, `inventory-screen-configs.ts`, `inventory-audit-drawer.component.html`, `inventory-display.util.ts`, `web/src/i18n/{vi,en}.json`, `InventoryResponseDtos.java`, `InventoryDtoEnricher.java`, `plugin.json` (permission). Môi trường: branch `feat/sprint-13-plugin-inventory`, HEAD `f5bbe582` + working tree rework 4, web `:4200`, backend `:8088`, DB `openerp_qa_s13`, `TR-S13-001` 4.4 Pass (13 luồng/198 bước). **Giữ ID `DES-UI-S13-001`; không đổi scope/AC `CONF-S13-001` 1.0; mọi thay đổi AC nằm ở `CONF-S13-002`; không đổi route config/DDL/migration; DES-API giữ 0.4 — field bổ sung nếu thiếu là **additive**, không phá contract.** Mọi nội dung dưới là **thiết kế mục tiêu chưa kiểm chứng**; QA retest trong **một TR canonical duy nhất** `TR-S13-001` (tăng version, giữ lịch sử).

### 14.0. Thay đổi so với 0.5 (tóm tắt)

| So với 0.5 | Bổ sung ở 0.6 |
| :--- | :--- |
| 0.5 tập trung bố cục/chiều cao/sticky/mobile/density/route/ID (BUG-365..377) | 0.6 bổ sung 5 nhóm AC mới: ngữ cảnh kho (AC-24), vai trò (AC-25), hiển thị không UUID + ngày + stepper + pattern cấm (AC-26), toast (AC-27), SKU picker (AC-28). |
| Chưa có khái niệm "kho đang thao tác" trên thanh header/dòng chứng từ | Thanh `warehouse-context` + kho trên mỗi dòng, đồng bộ `?warehouse=<code>`, lọc toàn bộ dòng. |
| UUID vẫn lọt ra ở 6 vị trí (receipt/issue/stocktake line, suggestion, drawer band, audit actor/entity, period approver) | Quy tắc "mọi ô nhìn thấy là code/tên/số"; liệt kê đích danh vị trí + field DTO + chỗ cần enrichment additive. |
| Ngày dùng `Intl(undefined, short/short)` (thay theo locale, ra ISO/AM-PM) | Một định dạng `dd/MM/yyyy HH:mm` cho cả vi/en. |
| Nút drawer dồn thành một cụm `flex flex-wrap gap-2` | Stepper 1-2-3, `?step=` URL-state, mỗi bước một nhóm action. |
| Toast là khối `shrink-0` cuối section | Stack cố định góc trên phải / inline drawer, 3 biến thể i18n, auto-hide, không đè footer. |
| Chưa có picker SKU | Autocomplete plugin-owned, debounce 250ms, bàn phím, hitbox >=40px. |

### 14.1. Prefix màn hình & quy ước ID dùng trong §14

Prefix lấy **nguyên vẹn** từ `inventory-screen-configs.ts` (`idPrefix`), không tự đặt mới: `warehouses` → `warehouse`, `skus` → `sku`, `stock` → `stock`, `receipts` → **`receipt`**, `issues` → **`issue`**, `transfers` → **`transfer`**, `stocktakes` → **`stocktake`**, `stock-card` → `stock-card`, `reports` → `report`, `period-locks` → `period`. Mọi ID mới theo `inventory-<prefix>-<element>[-<key>]`; `<key>` là khóa nghiệp vụ đã slug (lineId/skuId) — **ID có thể chứa UUID, nhưng văn bản hiển thị thì không** (xem §14.2). Component dùng chung nhận `inputId`/`buttonId`/`panelId`/`hostId`, **không** truyền input tên `id`; component plugin-specific (stepper, SKU picker) đặt trong `plugins/inventory/web/src/app/components/`, **không** đưa vào `src/frontend/shared/` khi chỉ inventory dùng.

### 14.2. AC-24 — Ngữ cảnh kho & lọc theo kho

**Contract hiển thị.** Với 4 màn chứng từ (`receipt`/`issue`/`transfer`/`stocktake`):

| Màn (`idPrefix`) | Kho ngữ cảnh | Nguồn field DTO hiện có | Cần enrichment additive |
| :--- | :--- | :--- | :--- |
| `receipt` (nhập) | **Kho đến** (destination) | `VoucherDto.fromWarehouseCode`, `toWarehouseCode`, `warehouseCode` | `toWarehouseName` (voucher DTO **chưa có tên kho**) |
| `issue` (xuất) | **Kho đi** (source) | `VoucherDto.fromWarehouseCode`, `warehouseCode` | `fromWarehouseName` |
| `transfer` (chuyển) | **Kho đi** (source; bảng đã có cột `from_warehouse_code`/`to_warehouse_code`) | `VoucherDto.fromWarehouseCode`, `toWarehouseCode` | `fromWarehouseName`, `toWarehouseName` |
| `stocktake` (kiểm kê) | Kho kiểm kê | `StocktakeSessionDto.warehouseName` (có tên, **chưa có mã**) | `warehouseCode` |

- Chỉ thị thị giác: `warehouse.code + " - " + warehouse.name` (ví dụ `KHO-HCM - Kho Hồ Chí Minh`). **Cấm** render UUID ở đây và ở mọi dòng chứng từ. Khi field name/code bị thiếu (trước khi enrichment landing): hiện phần có sẵn + i18n `inventory.col.warehouse`, **không** thay bằng id. `InventoryDtoEnricher` đã có batch `warehousesById()` tenant-scoped; mở rộng thêm tên vào `VoucherDto`/`StocktakeSessionDto` là **additive record component** (thêm component cuối record, Jackson `Json.*` key mới trong `InventoryResponseKey`), không xóa/sửa field cũ → DES-API giữ 0.4 contract, không DDL.
- Dòng chứng từ (`inventory-<prefix>-line-warehouse-<lineId>`): mọi dòng trong một phiếu dùng **cùng kho ngữ cảnh của phiếu** (một phiếu một kho), lấy từ voucher/session đã tải — **không cần field kho mới trên `VoucherLineDto`** (tránh DDL). Hiển thị `code - name` kế bên `sku_code` trên mỗi dòng receipt/issue/stocktake/transfer.

**Picker & URL state.**

- Thanh ngữ cảnh `id="inventory-<prefix>-warehouse-context"`: `flex shrink-0 items-center gap-1.5 border-b border-default px-2 py-1 text-xs`, icon `app-icon name="warehouse"` (SVG, decorative) + nhãn i18n `inventory.filter.warehouse` + giá trị `<code> - <name>`; tooltip `inventory.tooltip.warehouse_context`.
- Khi **chưa chọn** kho (`?warehouse` vắng): hiện picker `id="inventory-<prefix>-warehouse-picker"` (`app-sharp-select` `[inputId]="hostId()+'-warehouse-picker'"`, options từ `listWarehouses()` plugin-owned, tenant-scoped, **`pageThrough`** — không fix cứng `size=100`) kèm i18n `inventory.warehouse.picker.prompt`; **có thể đổi** kho bất cứ lúc nào (chọn lại = cập nhật cùng param).
- URL: `?warehouse=<code>` (mã kho, con người đọc được) là **truth duy nhất**, đọc/ghi qua `InventoryListStateService` (`state.get('warehouse')` / `state.patch({ warehouse: code, page: 0 })`) → F5/deep-link/Back/Forward khôi phục đúng; cấm truth thuần `signal()`.
- Lọc dòng: backend list endpoint hiện nhận `warehouse_id` (UUID) (`@QueryParam("warehouse_id")` trong resource), **chưa nhận code**. Giữ DES-API 0.4: frontend map `code → id` từ danh sách kho đã tải (hoặc lookup plugin-owned typed) rồi gửi `warehouse_id`; mọi `buildQuery()` của 4 màn phải dùng id đã map, bảo đảm **toàn bộ dòng** (mọi trang, sort, filter) thuộc kho đó. Nếu map thất bại (kho không còn trong danh sách được cấp) → rõ i18n `inventory.warehouse.forbidden`/`COMMON_PERMISSION_REQUIRED`, không âm thầm hiện hết. Không tin `warehouse` hay tenant id do client gửi cho mutation.

**Stable ID mới:** `inventory-{receipt|issue|transfer|stocktake}-warehouse-context`, `-warehouse-picker`, `-line-warehouse-<lineId>`; picker options `...-warehouse-picker-option-<warehouseId>` (khóa nghiệp vụ, không index).

### 14.3. AC-26 — Định danh hiển thị, ngày, stepper & giữ chuẩn

#### 14.3.1. (a) Bỏ mọi fallback UUID — liệt kê đích danh

| # | Vị trí source hiện tại | Hiển thị sai | Đích (field đã có / cần enrichment) |
| :--- | :--- | :--- | :--- |
| 1 | `inventory-list-screen.component.html:125` receipt line `sku_code \|\| sku_id` | `sku_id` UUID khi thiếu code | `VoucherLineDto.skuCode` (**đã có**); rỗng → i18n `inventory.col.sku`, không UUID |
| 2 | `:174` issue picking row `sku_code \|\| sku_id` | UUID | `VoucherLineDto.skuCode`; rỗng → `inventory.col.sku` |
| 3 | `:195` suggestion `sku_id / lot_id / qty` | 2 UUID + số | **Cần enrichment additive** `PickingSuggestionDto`: `skuCode`, `skuName`, `lotNo`, `binCode` (hiện DTO chỉ có `skuId/lotId/binId/expiryDate/suggestedQty`). Đích: `skuCode - skuName · lotNo · qty`; ID row giữ `inventory-issue-suggestion-row-<lotId\|skuId>` (khóa nghiệp vụ) |
| 4 | `:236` stocktake line `sku_code \|\| sku_id` | UUID | `StocktakeLineDto.skuCode` (**đã có**); rỗng → `inventory.col.sku` |
| 5 | `:109-111` drawer band `{{ drawerId() }}` | UUID phiếu/bản ghi | Thay bằng nhãn nghiệp vụ: `voucherNo`/`sessionNo`/`code`/`skuCode` theo `drawerKind()` (`detailFields()` đã có); UUID chỉ giữ trong query `?id=`, **không render** |
| 6 | `:440` period detail `unlock_approver_id` | UUID người duyệt | **Cần enrichment additive** `PeriodLockDto.unlockApproverName`; trước khi có → i18n `inventory.col.actor` (ô trống có nhãn), không UUID |
| 7 | `inventory-audit-drawer.component.html:16` band `{{ entityId() }}` + `:56-59` `event.actor` | UUID entity/actor | `AuditLogDto.actor` (**đã có**, String) là tên hiển thị → luôn render `actor`, **không render `actorId`**; nếu `actor` rỗng hoặc có dạng UUID → **enrichment additive** để backend populate `actor` display name. Band audit: dùng nhãn entity (`voucherNo`/code) truyền kèm; thiếu → ẩn span, không UUID |

- Nguyên tắc: `cellText()`/`detailFields()`/template **không bao giờ** `|| <id>` với id dạng UUID làm fallback; fallback chỉ là key i18n mô tả (`inventory.col.*`) hoặc ô trống có `[attr.title]`. Dùng `@shared/*` `TranslatePipe`/`I18nService`, không hardcode tiếng Việt/Anh.
- Mọi enrichment ở trên là **thêm component/field mới vào record DTO + key `ResponseKey` mới**, mapper điền trong `InventoryDtoEnricher` theo tenant context; **không** đổi DTO cũ, không DDL, không REST liên plugin, không SQL string.

#### 14.3.2. (b) Một định dạng ngày `dd/MM/yyyy HH:mm` cho vi/en

- Hiện `inventory-display.util.ts formatDate()` dùng `Intl.DateTimeFormat(undefined, { dateStyle:'short', timeStyle:'short' })` → tùy locale (en `12/16/26, 3:04 PM`, vi `16/12/2026, 15:04`), có nơi trả ISO thô khi parse lỗi.
- Đích: `formatDate(value, lang)` trả **đúng** `dd/MM/yyyy HH:mm` (ví dụ `16/12/2026 15:04`) cho **cả `vi` và `en`**. Ưu tiên Angular `DatePipe` với format `'dd/MM/yyyy HH:mm'` + locale tường minh (`registerLocaleData` cho `vi` tại plugin bootstrap); hoặc formatter xác định trong `formatDate` dùng các phần `getFullYear()/getMonth()+1/getDate()/getHours()/getMinutes()` đệm `0`, **không** phụ thuộc `Intl` mặc định. Áp dụng cho cột `cellType === 'date'`: `posting_at`, `snapshot_at`, `created_at`, `closed_until`, `unlocked_at`, `expiry_date`. Null/invalid → ô trống + `[attr.title]` i18n, **không** trả chuỗi ISO. Thêm key tài liệu `inventory.format.datetime` = `dd/MM/yyyy HH:mm` trong cả 4 file dictionary (web+backend, vi/en) để parity/kiểm chứng; không dịch pattern sang kiểu Mỹ.

#### 14.3.3. (c) Stepper 1-2-3 có `?step=` trong URL

- Phạm vi: 4 drawer `receipt`/`issue`/`transfer`/`stocktake`. Component plugin-owned `inventory-stepper` (`plugins/inventory/web/src/app/components/`, template `.html` riêng), input `[hostId]` + `[steps]` + `[step]`, output `(stepChange)`; **không** dùng `app-period-stepper` của shared (nó hardcode 5 bước + key `attendance.*`, không generalize được trong scope này) và **không sửa shared**.
- State: `step` là query param (`state.getNumber('step', 1)`, clamp `1..3`, mặc định `1`), ghi lại `state.patch({ step: n })` → F5/Back/Forward khôi phục; deep-link `?drawer=issue&id=...&step=2` mở đúng bước. Giá trị ngoài `1..3` → fallback `1` + `console.warn` dev, không raw value.
- ID ổn định: `inventory-<prefix>-stepper`, `inventory-<prefix>-step-1|-step-2|-step-3`; điều hướng `inventory-<prefix>-stepper-prev` / `-next`; mỗi bước `[attr.aria-current]="step()===n ? 'step' : null"`, active dùng token `ColorVariant` (primary), các bước khác `default`, shape `sharp`, `text-xs` — active **nhìn rõ** (nền/viền token, không chỉ đổi class mờ). Nhãn bước qua key i18n `inventory.step.<prefix>.<n>` (thêm vào vi/en, web+backend).
- **Mỗi bước chỉ render một nhóm action** (chấm dứt cụm `flex flex-wrap gap-2` dồn nút hiện nay). Phân bổ cụ thể (giữ nguyên mọi button ID cũ):

| Màn | Bước 1 | Bước 2 | Bước 3 |
| :--- | :--- | :--- | :--- |
| `receipt` | Xem dòng + nhập `actual_qty` (`inventory-receipt-input-actual-qty-<lineId>`) | Chọn xử lý: `inventory-receipt-btn-receive`, `inventory-receipt-btn-backorder` | Xác nhận/kết quả (read-only tóm tắt + `inventory-receipt-drawer-close`) |
| `issue` | Chiến lược (`inventory-issue-filter-strategy`) + dòng + `inventory-issue-input-picked-qty-<lineId>` | Gợi ý + `inventory-issue-btn-pick` | `inventory-issue-btn-post` (khi `READY_TO_DISPATCH`) |
| `transfer` | Xem kho đi/kho đến (`warehouse-context`) | `inventory-transfer-btn-dispatch` | `inventory-transfer-btn-receive` |
| `stocktake` | Đếm `inventory-stocktake-count-input-<lineId>` + `inventory-stocktake-btn-save-count` | `inventory-stocktake-btn-start`, `inventory-stocktake-btn-review` (+ blind notice) | `inventory-stocktake-btn-approve` |

- Action gây mutation vẫn bị gating bởi `canManage()` / permission (§14.6) và state chứng từ; chuyển bước (Prev/Next) **không** gọi API mutation. Drawer master-data read-only (`?id=` với `warehouse`/`sku`) **không** render stepper.

#### 14.3.4. (d) Giữ chuẩn & pattern bị cấm + ảnh đối chứng

- Giữ nguyên: high-density `text-xs`/`text-sm`, `p-1`/`p-1.5`/`p-2`, `gap-1`/`gap-1.5`, `rounded-none`/`rounded-sm`, `border border-default`, icon `app-icon` SVG, 100% i18n, sticky table (chỉ cuộn `.inventory-table-scroll`), lọc/sort/ẩn-hiện-đổi thứ tự cột/phân trang/context-menu, mọi thành phần có `#id` ổn định (§7, §14.1). Dùng token `ColorVariant/SizeVariant/ShapeVariant`, không tạo enum variant mới.
- **Cấm** (liệt kê để QA soi): emoji Unicode trong nhãn/nút/tiêu đề/badge; inline HTML trong `.ts` (`template:` — mọi component `templateUrl`); Modal popup thay drawer; ID ngẫu nhiên/theo index/`unknown-<index>`; `native fetch()` (dùng `InventoryApiService`); `.spec.ts`; `Map<String, Object>`/chuỗi key tự do; hardcode text tĩnh; `bg-surface`/`bg-*`/`border-t`/`p-*` trong `[drawer-footer]`.
- **Bằng chứng:** QA chụp ảnh **trước và sau** tại **cùng viewport** (`1440×1000` Desktop và `390×844` Mobile), cùng route/kho/step, nhúng TR canonical kèm caption `<luồng>/bước/<mode>/<viewport>/timestamp`; mỗi vị trí bảng §14.3.1 có ảnh "trước (UUID) / sau (code-tên)" rõ ràng; không chụp chức năng rời rạc thay luồng.

### 14.4. AC-27 — Thông báo (toast) plugin-owned

**Hiện trạng** (`inventory-list-screen.component.html:49-88`): `inventory-toast-error`/`inventory-toast-success` là hai khối `flex shrink-0 ... border ... px-2 py-1` nằm **cuối section**, ngay trước `<app-drawer>` — đẩy bảng/footer, dễ bị coi là nội dung dòng dữ liệu.

**Đích.**

- Đổi thành **stack cố định góc trên phải**, gần vùng action: wrapper `id="inventory-toast-stack"` class `fixed end-2 top-2 z-40 flex w-[min(24rem,calc(100vw-1rem))] flex-col gap-1` (desktop `top-2`, mobile cộng `env(safe-area-inset-top,0px)`); z-index `40` **thấp hơn drawer 50/60** để không chặn drawer. Vị trí này **không đè footer/phân pagination** (footer ở đáy, ngoài vùng cuộn — §11.1 #10). Trên mobile nếu action/toolbar chiếm góc trên, dời stack xuống dưới toolbar (`top-12`) hoặc sang trái; QA đo `elementFromPoint` để bảo đảm không chồng nút action.
- **Inline trong drawer**: toast sinh ra từ thao tác trong drawer (pick, SoD, validation) hiển thị thêm bản rút gọn ở đầu nội dung drawer `id="inventory-<prefix>-drawer-toast-<type>"` (`p-2 space-y-1.5`), vì lớp drawer `z=50` phủ stack `z=40`. Một thông báo chỉ render một nơi (stack **hoặc** inline), không nhân đôi ID.
- **Biến thể & i18n:** `success`/`error`/`warning` — ID `inventory-toast-success`, `inventory-toast-error`, `inventory-toast-warning`; nút đóng `inventory-toast-<type>-close` (giữ 2 ID cũ, thêm warning). Nội dung: success `inventory.action.save_success`; error `inventory.error.<CODE>` + `params`; warning key mới `inventory.notification.warning` (thêm vi/en, web+backend). `role="status"` (success/warning) / `role="alert"` (error); 0 emoji, icon `app-icon`; thiếu key → fallback `inventory.error.INTERNAL_SERVER_ERROR`, không raw key.
- **Auto-hide:** hằng số cấu hình plugin `TOAST_TTL_MS` (`success 3500`, `warning 5000`, `error 6000` ms; `0` = không tự tắt cho error quan trọng); dùng `setTimeout` + dọn trên `ngOnDestroy`/đóng thủ công; tối đa 3 toast, cũ bị đẩy ra. QA chụp trong cửa sổ TTL (`browser` assert presence rồi screenshot), ghi TTL vào TR.
- **Đánh giá ảnh hưởng shared:** đã rà `src/frontend/shared/components/index.ts` — **không có** component toast/notification dùng chung. Toast inventory là **plugin-owned** (`plugins/inventory/web/**`), nên **không sửa `src/frontend/shared/`**, không thêm component vào shared, không cài thư viện ngoài. Nếu sau này muốn dùng chung là dependency C1 tách riêng cho Core/shared owner (PM quyết) — **không** tự đưa vào scope 0.6. Giữ nguyên nghiêm cấm `bg-surface`/`bg-*`/`border-t`/`p-*` trong `<div drawer-footer>` (NGHIÊM CẤM #26) — footer drawer chỉ `flex items-center gap-2`.

### 14.5. AC-28 — SKU picker autocomplete (plugin-owned)

- Component plugin-specific `inventory-sku-picker` (`plugins/inventory/web/src/app/components/`, `.html` riêng), input `[inputId]` forward xuống đúng một `<input>` native, `[lineId]` để ghép ID; dùng ở dòng receipt/issue/stocktake/transfer thay cho ô nhập mã SNU tự do. **Stable ID:** `inventory-<prefix>-sku-picker-<lineId>`; listbox `...-list`, option `...-option-<skuId>` (khóa nghiệp vụ, không index); mobile hitbox `>=40px`, i18n placeholder/aria/tooltip.
- Hành vi: autocomplete theo `skuCode`/`name`, **debounce 250 ms**, gợi ý hiện `code - name` + `base_uom` + `enum.inventory.tracking_mode.<mode>` (đã dịch); điều hướng bàn phím `ArrowDown/ArrowUp/Enter/Escape/Tab` (mẫu xử lý giống `app-catalog-picker` nhưng **không dùng component đó** vì nó gọi `CatalogService` sang plugin khác); chọn → emit `skuId` + `skuCode` (typed DTO `SkuDto`), không emit text tự do làm khóa. Loading `app-skeleton`, empty `COMMON_NO_DATA`, error `inventory-toast-error`.
- **Nguồn dữ liệu:** API **của chính plugin** `listSkus({ q, page, size })` → backend `SkuRepository` (Panache/JPA **typed**, tenant-scoped, entity `Sku` **đăng ký Entity Registry**). **Cấm** SQL string/query descriptor, **cấm** REST sang `catalog`/Core (kể cả `/api/v1/internal/...`), **cấm** fix cứng `size=100` rồi đọc trang 1 — khi cần nạp toàn bộ danh sách phải `pageThrough` tới hết `total_pages`; autocomplete dùng server-side `q` + nút "tải thêm" có ID, hiển thị tổng số đã lọc. Không tin tenant id client; mọi truy vấn lọc tenant từ JWT.

### 14.6. AC-25 — Ma trận vai trò (dùng permission có thật)

Permission **đã tồn tại** trong `plugins/inventory/plugin.json` (đã verify; không bịa tên mới): `inventory:warehouse:read|manage`, `inventory:sku:read|manage`, `inventory:stock:read|write`, `inventory:reservation:manage`, `inventory:voucher:read|manage|post|approve`, `inventory:stocktake:manage`, `inventory:period:manage`, `inventory:cost:view`, `inventory:audit:read`, `inventory:config:manage`. Gating UI qua `PLUGIN_PERMISSION_CHECKER` (`permission('...')`) — hiện mới chỉ dùng `inventory:voucher:manage`; mở rộng **per-action**. Backend `@RequirePermission` vẫn là lớp chặn cuối; UI ẩn/Disable kèm `COMMON_PERMISSION_REQUIRED` **không** thay thế backend.

| Vai trò | Màn hình được phép | Action được phép | Bị chặn |
| :--- | :--- | :--- | :--- |
| **Thủ kho** | `warehouses` (read), `skus` (read), `stock`, `receipts`, `issues`, `transfers`, `stocktakes` | tạo/nhận/pick/dispatch/đếm, `reservation:manage` | `voucher:approve`, `period:manage`, `audit:read`, **cột giá vốn** (`cost:view` — Q9/AC-14) |
| **Checker** | `receipts`/`issues`/`transfers`/`stocktakes` (read), audit drawer | `voucher:approve`, `stocktake` review/approve, mở khóa kỳ (`period:manage`) với SoD maker-checker | **không** `voucher:manage` (không tự tạo rồi tự duyệt — AC-21) |
| **Kế toán kho** | `stock-card`, `reports` (XNT/Aging), `stock`, audit drawer | `cost:view` (cột Giá vốn/Thành tiền), export, `period:manage` | `voucher:manage` tạo phiếu |
| **Quản trị kho** (TENANT_ADMIN) | toàn bộ 10 màn + audit | toàn bộ permission kể `config:manage`, `warehouse:manage`, `sku:manage`, `voucher:approve`, `period:manage` | — (vẫn chịu SoD/tenant scope) |

- **Gán role→permission** là việc seed IAM của **Core** (ngoài write scope plugin). Nếu role `Checker` chưa có bộ permission riêng trong tenant QA → ghi **dependency/backlog cho PM**, không tự tạo permission, không tự cấp role. QA xác nhận với 2 tài khoản thật (maker `qa-s13-inventory@example.com`, checker `qa-s13-checker@example.com` — đã có fixture TR 4.4) rằng nút bị chặn **vô hiệu cả khi bấm thẳng API** (403 `COMMON_PERMISSION_REQUIRED`/`SOD_VIOLATION`).

### 14.7. Bảng stable ID mới trong 0.6 (tổng hợp để QA chọn)

| AC | ID | Gắn vào |
| :--- | :--- | :--- |
| AC-24 | `inventory-{receipt\|issue\|transfer\|stocktake}-warehouse-context` | Thanh ngữ cảnh kho |
| AC-24 | `inventory-{...}-warehouse-picker` (+ `-option-<warehouseId>`) | Picker kho / option |
| AC-24 | `inventory-{...}-line-warehouse-<lineId>` | Nhãn `code - name` trên mỗi dòng chứng từ |
| AC-26(c) | `inventory-{...}-stepper`, `inventory-{...}-step-1\|2\|3`, `-stepper-prev`, `-stepper-next` | Stepper + nút điều hướng |
| AC-27 | `inventory-toast-stack`, `inventory-toast-{success\|error\|warning}`, `inventory-toast-{type}-close`, `inventory-{...}-drawer-toast-{type}` | Stack/cảnh báo |
| AC-28 | `inventory-{...}-sku-picker-<lineId>`, `...-list`, `...-option-<skuId>` | SKU autocomplete |
| AC-26(b) | `inventory.format.datetime` (i18n key, không phải #id) | Pattern ngày dùng chung |

Mọi ID cũ (§7) **giữ nguyên**; riêng ID suggestion row (`inventory-issue-suggestion-row-<lotId|skuId>`), button receipt/issue/stocktake/transfer đã chốt giữ nguyên dù nội dung hiển thị đổi.

> **Đối soát stable ID với `CONF-S13-002` 1.0 (ghi chú cho PM, không tự đổi AC):** bảng trên dùng ID theo đúng gói việc Architect nhận (`-warehouse-context`/`-line-warehouse-<lineId>`, `-step-<n>`, `inventory-toast-<type>`, `-sku-picker-<lineId>`). `CONF-S13-002` §3 nêu biến thể tương đương: AC-24 `inventory-<screen>-header-warehouse` / `-row-warehouse-<key>` và riêng chuyển kho `inventory-transfer-header-warehouse-from`/`-to`; AC-26(c) `inventory-<screen>-stepper-step-<n>`; AC-27 `inventory-toast` / `inventory-<screen>-inline-notice`; AC-28 `inventory-<screen>-sku-option-<skuCode>`. Hai bộ tên cùng mục đích — **cần PM/Ba chốt một bộ canonical trước khi Developer viết QA script** (one writer cho contract ID). Trong lúc chờ, Architect giữ bộ theo gói việc giao và **không** coi mình là người sửa AC; QA script chọn `#id` theo bộ được PM chốt, ghi rõ trong TR. Thuộc tính chuyển kho "nguồn và đích bắt buộc khác kho" (AC-24) được thể hiện bằng 2 band `...-warehouse-context` riêng (from/to) — ánh xạ sang `inventory-transfer-header-warehouse-from/-to` nếu PM chọn bộ CONF.

### 14.8. Truy vết AC → thiết kế → item dự kiến → QA kiểm chứng

> Item do **PM cấp ID** (đã reserve trong `CONF-S13-002` 1.0 §3/§4); Architect **không tự cấp số item** và không sửa file item — chỉ tham chiếu ID theo đúng nguồn PM.

| AC | Mục thiết kế 0.6 | Item PM | Cách QA kiểm (trong `TR-S13-001` bản mới) |
| :--- | :--- | :--- | :--- |
| AC-24 | §14.1, §14.2 | `BUG-379` | Deep-link 4 màn có `?warehouse=` → đúng `code - name`, không UUID; chuyển kho current/đích khác nhau; đổi kho → URL đổi → F5/Back/Forward giữ; mọi dòng (mọi trang) thuộc kho; picker `pageThrough`; ảnh trước/sau; test cô lập tenant |
| AC-25 | §14.6 | `TASK-668` | 4 vai thật (không giả bằng `TENANT_ADMIN`; seed có tài liệu nếu thiếu): luồng gắn đúng user, nút bị chặn + API 403, cột giá vốn ẩn với Thủ kho; output query permission/user QA có nguồn |
| AC-26(a) | §14.3.1 | `BUG-380` | So DOM/text 7 vị trí + audit: 0 chuỗi dạng UUID hiển thị; suggestion có mã/tên/lô; drawer band có voucherNo/sessionNo; audit actor là tên |
| AC-26(b) | §14.3.2 | `BUG-380` | Mọi cột date vi/en = `dd/MM/yyyy HH:mm`; 0 ISO thô; invalid → ô trống + title |
| AC-26(c) | §14.3.3 | `TASK-667` | `?step=` đổi khi Next/Prev; F5/Back/Forward giữ; active nổi bật (token); mỗi bước 1 nhóm action; mutation chỉ ở bước đúng |
| AC-26(d) | §14.3.4 | `TASK-667` (+ `BUG-380`) | 0 emoji / inline HTML / Modal / ID ngẫu nhiên; sticky/filter/sort/columns/context-menu/#id nguyên vẹn; ảnh trước/sau cùng viewport |
| AC-27 | §14.4 | `BUG-381` | Toast ở góc trên phải/inline drawer, không đè footer/pagination/action; ID + i18n đúng; auto-hide theo TTL; 0 `bg-*`/`border-t` trong `[drawer-footer]` |
| AC-28 | §14.5 | `BUG-382` | Gõ code/tên → gợi ý `code - tên · UoM · tracking` đã dịch; mã lạ bị từ chối; debounce 250ms; Arrow/Enter/Esc; hitbox >=40px; 0 REST cross-plugin/SQL string; pageThrough |
| Tất cả | §14.9 | `TASK-669` (+ guide `TASK-670`, tài liệu BA/PM) | Desktop `1440×1000` + Mobile `390×844`, `overflow=0`, `console.error=0`, parity vi/en web+backend, ảnh nhúng **một** TR canonical `TR-S13-001` bản mới |

### 14.9. Kiểm chứng Dual-Mode, i18n & điều kiện triển khai

- **Dual-Mode:** Desktop `1440×1000` (>=1280) và Mobile `390×844` (emulation), `document.scrollWidth - innerWidth = 0`, `console.error = 0`, 0 `pageerror` do plugin, touch plugin-owned `>=40px` trên mobile (picker/stepper/toast đóng/SKU picker option), `safe-area` ở stack toast & footer/drawer. Backend chạy JUnit5+RestAssured trên PostgreSQL/Redis thật (không H2), API check 4 khuôn mẫu; enrichment additive phải có test ánh xạ field mới trên dữ liệu seed thật.
- **i18n:** thêm key mới (`inventory.warehouse.picker.prompt`, `inventory.warehouse.forbidden`, `inventory.tooltip.warehouse_context`, `inventory.notification.warning`, `inventory.step.<prefix>.<1|2|3>`, `inventory.format.datetime`) vào **cả 4 file** `web/src/i18n/{vi,en}.json` + `src/main/resources/.../i18n/{vi,en}.json`, parity 1-1, tiếng Việt có dấu, 0 emoji, 0 raw key; enum Java↔TS 1-1; mọi map key qua `ResponseKey`. Kiểm `node scripts/qa/inventory-rework2-static-check.mjs` (i18n-check) không lỗi.
- **Thứ tự triển khai:** (1) backend enrichment additive (`VoucherDto`/`StocktakeSessionDto`/`PickingSuggestionDto`/`PeriodLockDto`/`AuditLogDto`) + `ResponseKey` + mapper tenant-scoped + test PG/Redis; (2) `inventory-screen-configs`/state service nhận `warehouse`/`step`; (3) template list/data-view: band kho + dòng + stepper + dời toast + SKU picker; (4) i18n 4 file; (5) rebuild `npm run inventory:ui:build`; (6) QA retest toàn luồng, **cập nhật tại chỗ `TR-S13-001`** (version mới, giữ lịch sử 4.4), ảnh trước/sau nhúng TR; (7) PM đối soát gate riêng — Architect/QA **không tự ký**.
- **Rủi ro & dependency:** (a) backend chưa nhận `warehouse_id` theo code → cần map code→id ở frontend (đã thiết kế, không đổi API); (b) enrichment chưa landing → ux fallback i18n, QA ghi rõ "chờ backend" chứ không Pass khống; (c) role `Checker` chưa seed permission riêng → dependency Core/IAM cho PM; (d) `app-period-stepper` không tái dùng được → stepper plugin-owned (không sửa shared); (e) không có toast shared → plugin-owned, không đụng `src/frontend/shared/`. Các mục (c)(d)(e) là dependency/backlog có owner, **không** tính Done cho inventory nếu chưa có evidence thật.

### 14.10. Trạng thái bản 0.6

`Design Ready — Self-reviewed; gate reviewer độc lập / khách hàng Pending`. Đã **review kỹ thuật (Self-reviewed)**: đối soát 7 vị trí UUID với HTML/TS thật, field DTO có/thiếu với `InventoryResponseDtos.java` + `InventoryDtoEnricher.java`, prefix ID với `inventory-screen-configs.ts`, permission với `plugin.json`, toast với `index.ts` của shared, baseline `TR-S13-001` 4.4 & `CONF-S13-001` 1.0. **Pending**: BA hoàn tất `CONF-S13-002` (Master AC-24..28), PM cấp item, Developer triển khai + rebuild, QA chạy Dual-Mode trong `TR-S13-001` bản mới, reviewer độc lập/khách hàng ký gate. **Không** tuyên bố `DES Approved`; **không đổi** scope/AC `CONF-S13-001` 1.0, route, DDL; **DES-API giữ 0.4** (enrichment additive, không phá contract); giữ ID `DES-UI-S13-001`, phiên bản **0.6**.

---

## 15. Yêu Cầu Thứ Ba 2026-12-16 — Footer, Toast, Submenu, Hành Động Dòng & Nhập Liệu (0.7)

### 15.0. Input, ranh giới & nguyên tắc đọc

> **Nguồn:** `CONF-S13-002` **2.0** (`AC-29`..`AC-33`, BA viết song song — Architect **chỉ tham chiếu ID AC**, không sửa file CONF, không tự ký) · PM chốt tại [`00_READING_GUIDE.md` §9.2](../../00_READING_GUIDE.md) · [`TR-S13-001` 4.7 §11.9](../../08_testing/01_TR-S13-001_inventory_acceptance.md) (baseline verdict + md5 artifact). Baseline code đã đọc trực tiếp tại các dòng nêu trong từng mục dưới; HEAD `453e9017` + working tree, web `:4200`, backend `:8088`, DB `openerp_qa_s13`. **Giữ ID `DES-UI-S13-001`; không đổi scope/AC `CONF-S13-001` 1.0; delta do `CONF-S13-002` quản lý; không đổi route config/DDL/migration; `DES-API-S13-001` giữ 0.4.** Mọi nội dung dưới là **thiết kế mục tiêu chưa kiểm chứng**; QA retest trong **một TR canonical duy nhất** `TR-S13-001` → **4.8** (tăng version, giữ 1.0..4.7, không TR thứ hai). Prefix `<prefix>` lấy nguyên từ `idPrefix` của `inventory-screen-configs.ts` theo §14.1. Một writer cho mỗi contract ID/selector; PM là người chốt item và index.

### 15.1. AC-29 — Footer bảng dùng chung `app-pagination` canonical

**Hiện trạng đã đọc (nguồn trực tiếp):**

| Vị trí | Hiện trạng |
| :--- | :--- |
| `src/frontend/shared/components/pagination/pagination.component.html:1-4` | Root `<div class="flex flex-wrap items-center justify-between gap-2 border border-t-0 border-default bg-surface-muted px-2 py-1.5 text-[11px] text-muted" [attr.id]="paginationId() \|\| null">`; dòng 4 `<span>{{ 'COMMON_TOTAL_ITEMS' \| translate:{ total: totalItems() } }}</span>` — **đã có tổng nhưng không có `id`**. Con `-size`/`-prev`/`-label`/`-next` sinh từ `paginationId` (dòng 9/24/30/34). |
| `pagination.component.ts:13-18` | Input `paginationId, page, size, totalItems, totalPages, pageSizeOptions`; **chưa có** `totalId`/`showTotal`. |
| `plugins/inventory/web/src/app/components/inventory-data-view.component.html:274-292` | Footer tự bọc `<div [id]="hostId()+'-footer'" class="flex shrink-0 ... border-t border-default bg-surface px-2 py-1 text-xs text-muted">` + `<span [id]="hostId()+'-total'">COMMON_TOTAL_ITEMS ...</span>` rồi mới `<app-pagination [paginationId]="hostId()+'-pagination'" ...>` → **2 lớp nền/viền + tổng bản ghi lặp 2 lần**. |
| `scripts/qa/inventory-rework-browser.mjs:553,584,619,1462` | Chọn `#inventory-stock-total` / `#inventory-${prefix}-total` bằng `innerText`, assert `/Tổng: \d+ bản ghi/`; các script khác chọn `#inventory-<prefix>-pagination-label`/`-next`/`-size`. |

**Quyết định (đã chốt PM — không tự đổi):**

1. **Shared (TASK-671 — owner Core/shared, item riêng, một writer):** thêm đúng 2 input vào `PaginationComponent`, **không đổi class/API hiện có, không input tên `id`, không tạo variant enum**: `showTotal = input<boolean>(true)` (default giữ hành vi cũ cho mọi caller) và `totalId = input<string>('')` (forward xuống **đúng một** `<span>` tổng bản ghi native: `[attr.id]="totalId() || null"`; bọc bằng `@if (showTotal())`). Key `COMMON_TOTAL_ITEMS` đã có trong Core dictionary — không thêm key mới. Kiểm tra mọi caller hiện tại của `app-pagination` để bảo đảm default không đổi giao diện.
2. **Inventory (BUG-384):** bỏ class `border-t border-default bg-surface px-2 py-1 text-xs text-muted` khỏi wrapper footer; **giữ** `[id]="hostId()+'-footer'"` làm layout host `shrink-0` trong suốt (chỉ để QA/a11y định vị, không nền/viền riêng). **Xóa hẳn** `<span [id]="hostId()+'-total'">` tự render. Truyền `[totalId]="hostId()+'-total'"` và `[showTotal]="true"` cho `<app-pagination [paginationId]="hostId()+'-pagination'" ...>`; shared render **duy nhất một** tổng bản ghi mang `#inventory-<prefix>-total` với nội dung `Tổng: {total} bản ghi` không đổi.
3. **Bảo toàn selector QA:** mọi ID hiện có `#inventory-<prefix>-total`, `#inventory-<prefix>-pagination`, `#inventory-<prefix>-pagination-{size,prev,label,next}`, `#inventory-<prefix>-footer` giữ nguyên. **Không sửa** `scripts/qa/inventory-rework-browser.mjs` hay script QA khác; script cũ phải chạy Pass không đổi dòng nào.
4. **Sticky & token:** footer host `shrink-0` nằm **ngoài** `.inventory-table-scroll` (§11.1); thanh phân trang canonical là một lớp nền/viền duy nhất; **cấm** `bg-surface`/`bg-*`/`border-t`/`p-*` chèn vào `[drawer-footer]` hay wrapper footer (NGHIÊM CẤM #26). Không đổi màu ngoài token.
5. **Ngoài scope:** document-template có cùng defect (wrapper + tổng lặp) → **backlog `TASK-680`**, không đụng trong sprint này.

**Trước/sau & kiểm chứng:** ảnh footer vùng dưới cùng cùng viewport `1440×1000` + `390×844`, cùng route/`size`; DOM assert **đúng 1** phần tử `#<prefix>-total` mỗi màn, text khớp regex, root pagination mang đúng canonical class, footer host không có `border-top`/`background` tự dựng; 0 `console.error`, `overflow=0`; `inventory-rework-browser.mjs` chạy lại không đổi selector.

### 15.2. AC-30 — Toast plugin-owned (giữ nguyên, không shared)

**Hiện trạng đã đọc** (`inventory-list-screen.component.html:89-100`, `:197-255`): stack `id="inventory-toast-stack"` class `inventory-toast-stack fixed end-2 top-2 z-40 flex w-[min(24rem,calc(100vw-1rem))] flex-col gap-1`, các con `inventory-toast-error/success/warning` + `-close`; bản rút gọn trong drawer `inventory-<prefix>-drawer-toast-{type}`. Đây là thiết kế §14.4 đã triển khai — **giữ nguyên, không thiết kế lại**.

| Quyết định | Contract |
| :--- | :--- |
| Vị trí | Stack cố định góc trên phải, `z-40` **thấp hơn** drawer `50/60`; mobile cộng `env(safe-area-inset-top,0px)`; không đè footer/phân trang/action (QA đo `elementFromPoint`). Toast sinh trong drawer → bản rút gọn inline `inventory-<prefix>-drawer-toast-{type}` (lớp drawer phủ stack). **Một thông báo chỉ render một nơi** (stack **hoặc** inline) — không nhân đôi ID. |
| Không shared | `src/frontend/shared/components/index.ts` không có toast/notification dùng chung (đã rà §14.4). Toast là plugin-owned (`plugins/inventory/web/**`); **không sửa** `src/frontend/shared/`, không cài thư viện, không đổi `id`. Shared toast → **backlog `TASK-681`** (PM/Core quyết). |
| ID tĩnh & rủi ro | Giữ `inventory-toast-stack`, `inventory-toast-{success\|error\|warning}`, `inventory-toast-{type}-close`, `inventory-<prefix>-drawer-toast-{type}`; **một instance mount**, mỗi loại tối đa 1 (template `@if` theo type) → ID tĩnh là duy nhất tại một thời điểm. **Rủi ro đã ghi:** nếu sau này cần nhiều toast cùng loại, ID tĩnh sẽ trùng → phải chuyển sang `inventory-toast-<type>-<key>` **có phối hợpconsumer/PM và cập nhật script QA**; **không** đổi ID trong đợt này. Mọi script QA (`inventory-scope-delta-browser.mjs:425-426`, `inventory-rework2-browser.mjs:1669...`) tiếp tục chọn ID cũ. |
| i18n/hành vi | `role="alert"` (error) / `role="status"` (success/warning), 0 emoji, icon `app-icon`, nội dung `inventory.error.<CODE>`/`inventory.action.save_success`/`inventory.notification.warning`; auto-hide TTL success 3500 / warning 5000 / error 6000 ms (`0` = giữ error), dọn `setTimeout` trên destroy; tối đa 3 toast. `[drawer-footer]` chỉ `flex items-center gap-2`. |

**Kiểm chứng:** 3 biến thể hiển thị đúng key i18n (vi/en), auto-hide trong cửa sổ TTL (QA chụp trong TTL rồi assert biến mất), vị trí không chồng action/footer, ID không trùng (kể cả Quando mở drawer chồng), 0 `console.error`/overflow cả 2 mode.

### 15.3. AC-31 — 10 màn inventory thành submenu "Quản lý kho" dưới Core settings

**Hiện trạng đã đọc:**

| Vị trí | Hiện trạng |
| :--- | :--- |
| `plugins/inventory/plugin.json:124-150` | `ui_manifest.screens` mới **2** entry mount (`/apps/inventory` desktop+mobile, `/apps/inventory/m` mobile), cùng `title_key=PLUGIN_INVENTORY_TITLE`, `permission=inventory:stock:read`, `order=160/161`. `contract_version=1.0` — bổ sung field là additive. |
| `inventory-plugin-shell.component.ts:29-40,178-186` | `SCREEN_KEYS` 10 màn (`warehouses,skus,stock,receipts,issues,transfers,stocktakes,stock-card,reports,period-locks`); tab strip `inventory-navbar` sinh `inventory-navbar-tab-<screenKey>`; click tab → `router.navigateByUrl('/<screenKey>')`, `NavigationEnd` emit `op:route-change` (`HOST_PREFIX='/apps/inventory'`, `:205-221`). |
| `settings-layout.component.ts:120-139` | `pluginMenuScreens` lọc screen `/apps/`, sort `order`, **dedupe theo `plugin_key`** qua `seen` (`:126-132`), map **một** node `/settings/apps/${plugin_key}` → đây là chỗ phải bỏ dedupe. `filterNodes`/`canSee` (`:141-154`) đã lọc permission đệ quy cho `children`. |
| `section-nav.component.ts:9-17` + `.html:24-35,104-115,156-167` | `SectionNavItem { path?, labelKey, icon?, children? }`; `children` đã render được ở cả 3 placement (bar/rail/rail-collapsed); **không có `permission` field và không sinh `id` trên `<a>` item**. |
| `app.routes.ts:249-259` | `/settings/apps/:pluginKey` có child `''` **và** `'**'` → deep-link `/settings/apps/inventory/<screenKey>` **đã chạy được**, không cần route mới. |

**Contract thiết kế:**

1. **Manifest (TASK-672 — inventory):** giữ 2 entry mount; bổ sung **additive** một `children[]` (10 mục) vào entry desktop `/apps/inventory`, mỗi mục `{ route:"/apps/inventory/<screenKey>", title_key:<key>, icon:<IconNameValue>, permission:"inventory:<...>:read", order:1..10 }`, dùng **cùng một danh sách 10 key** với `SCREEN_KEYS` (nguồn duy nhất là `plugin.json` → shell đọc lại để tab/menu không lệch). Không thêm route config; entry mobile giữ nguyên để tránh menu trùng. **Không đưa `view` query param lên menu** (view là state của bảng tồn, thuộc URL của màn hình, không phải mục điều hướng).
2. **Core settings (TASK-673 — owner Core, đang Blocked chờ phê duyệt thay đổi Core):** bỏ `.filter(seen.has(plugin_key))`; map **một node nhóm** `{ labelKey:'PLUGIN_INVENTORY_TITLE', icon:IconName.GRID, children:[...10 mục đã lọc `canSee(child.permission)`] }`, child `path='/settings/apps/inventory/<screenKey>'`; đưa node plugin qua `filterNodes` như `menuTree`. `SectionNavItem.permission` **khuyến nghị giữ filtering ở `settings-layout`** (đã có `canSee`) — nếu Core owner chọn mang `permission` trên child thì thêm field optional tương ứng trong cùng item Core; không tự sửa Core trong gói plugin.
3. **i18n menu (dependency Core):** Core `TranslatePipe` dịch labelKey từ **Core dictionary** (13 locale web + mobile), không phải dictionary plugin. Nhóm dùng `PLUGIN_INVENTORY_TITLE` (đã có §8.3). 10 child要么 dùng key **`PLUGIN_INVENTORY_MENU_<SCREEN>` bổ sung vào Core 13 locale** (vi giá trị lấy từ `inventory.<screen>.title` hiện có: Danh mục kho / Hàng hóa lưu kho / Tồn kho / Nhập kho / Xuất kho / Chuyển kho / Kiểm kê / Thẻ kho / Báo cáo / Khóa kỳ; en tương ứng), **要么** Core phải có cơ chế fallback sang plugin dictionary — phải **verify** trước khi code; thiếu key → raw key là defect. Không tự thêm key vào Core ngoài write scope — ghi dependency cho PM/Core owner trong TASK-673.
4. **Stable ID cho menu item:** `app-section-nav` hiện **không sinh `id`** trên `<a>`/`<summary>`; bổ sung **additive** field dữ liệu `itemId` trên `SectionNavItem` (field của model, **không phải `@Input` tên `id`**) và bind `[attr.id]="item.itemId"` / `[attr.id]="child.itemId"` ở 3 nhánh template (bar, rail, rail-collapsed) — thuộc TASK-673 (Core/shared owner, một writer). Inventory cung cấp `itemId`: nhóm `inventory-menu-root`, 10 child `inventory-menu-<screenKey>` (ví dụ `inventory-menu-warehouses`, `inventory-menu-period-locks`). QA chọn `#inventory-menu-<screenKey>`; **không** dùng text/icon/class làm selector. Mobile hitbox `>=40px` (child rail đã `min-h-10`/`lg:min-h-8`, bar `min-h-8` → CSS mobile bảo đảm 40px).
5. **Hai lớp điều hướng — tradeoff đã chốt:** giữ **cả** submenu Core lẫn tab strip nội bộ. Lý do: submenu cho khám phá/khởi động từ shell, tab strip cho deep-link/F5/Back/Forward ổn định trong plugin (mọi state nằm ở URL/child route §5); bỏ tab strip sẽ mất khả năng đổi màn không rời plugin và phá ID `inventory-navbar-tab-*` mà QA đang dùng. Trả giá: hai thanh điều hướng cùng trỏ 10 màn — phải **đồng bộ active state** (cùng `screenKey` từ URL) và QA assert highlight khớp ở cả hai. Không render `view` trên menu.

**Kiểm chứng:** 10 child mở đúng màn, tab strip vẫn khớp URL, F5/Back/Forward không mất `?warehouse/?step/?drawer`, `#inventory-menu-<screenKey>` tồn tại duy nhất trong DOM, Core dictionary 13 locale có đủ 10 key (0 raw key), 0 emoji, mobile `>=40px`/`overflow=0`, không hồi quy menu plugin khác (regression settings).

### 15.4. AC-32 — Nhất quán hành động dòng: click = chi tiết, phụ vào context menu, aria-label

**Hiện trạng đã đọc:**

| Vị trí | Hiện trạng |
| :--- | :--- |
| `inventory-data-view.component.html:205,229-265` | `<tr [id]="rowElementId(row)" class="h-8 hover:bg-surface-muted">` **không có `(click)`**; ô action có nút `rowActionId(row,'view-detail')` mang icon `eye` **+ nhãn chữ** `COMMON_VIEW_DETAIL`, nút `rowActionId(row, firstActionKey())` icon `edit-2` + `sr-only`, nút `<hostId>-row-menu-<key>` icon `more-vertical` + `sr-only`; dùng `[attr.title]` làm tooltip, **chưa có `[attr.aria-label]`**. |
| `sharp-button.component.ts:12-24` + `.html:1-13` | `SharpButtonComponent` có `buttonId/variant/size/shape/...`, **không có input `ariaLabel`**; native `<button>` chỉ forward `[attr.id]`. |
| `inventory-screen-configs.ts:118-123` | `stockContext` có 3 item `unavailable:true`: `create_issue`, `hold_lot`, `print_label` — context menu vẫn render (disabled) thay vì ẩn. |

**Contract thiết kế:**

1. **Click dòng = chi tiết:** thêm `(click)` trên `<tr>` gọi cùng handler mở drawer chi tiết với nút `view-detail` (`rowActionClick.emit({ action:'view_detail', row })`) — mutation **không** xảy ra khi click dòng. Giữ `<tr [id]>` và mọi cell/badge ID nguyên vẹn (§7.3).
2. **Cột action:** bỏ `<span>` nhãn "Xem chi tiết" khỏi nút `view-detail`; giữ icon `app-icon name="eye"`, giữ `buttonId=inventory-<prefix>-row-view-detail-<key>` (QA dùng selector này ở `inventory-fullflow-v2.mjs:379...` và `inventory-rework*.mjs`). Edit + tác vụ phụ chỉ qua `app-context-menu`/nút 3 chấm `inventory-<prefix>-row-menu-<key>`; nút `firstAction` (nghiệp vụ chính của dòng: nhận/pick/duyệt) giữ nguyên ID/chức năng, chỉ chuyển sang icon-only có aria-label. Nút **tạo chính trên toolbar vẫn có nhãn chữ** (`inventory-<prefix>-btn-create`, `variant=primary`).
3. **Ẩn 3 mục disabled:** lọc `unavailable:true` ngay trong `contextMenuResolver` (bỏ `create_issue/hold_lot/print_label` khỏi `stockContext` sau khi bản config được đọc) — **không implement nghiệp vụ mới** trong đợt này; ID `inventory-stock-context-menu-create-issue/-hold-lot/-print-label` không còn render (QA chuyển sang assert **vắng mặt**). Mục `view-detail`, `edit`, `filter-value`, `columns`, `view-card` giữ ID/i18n.
4. **Icon-only `[attr.aria-label]` 100% i18n:** mọi nút chỉ icon (view-detail, firstAction, row-menu, toast `-close`, stepper `-prev/-next`, columns/reset/refresh nếu icon-only) phải có aria-label dịch qua key (`COMMON_VIEW_DETAIL`, `firstActionLabel()`, `COMMON_CONTEXT_MENU`, `COMMON_CLOSE`, `inventory.step.*`), đồng bộ `label[for]`/`aria-*`; **Zero-Emoji**, icon là `app-icon` SVG. `app-sharp-button` (Core/shared — **dependency phải giao item riêng cho PM/Core owner**, tương tự TASK-671): thêm optional `ariaLabel = input<string>('')`, forward `[attr.aria-label]="ariaLabel() || null"` xuống đúng native `<button>`, default rỗng → không đổi caller khác; inventory bind `[ariaLabel]="'KEY' | translate"`. **Fallback tạm** nếu chưa có item shared: giữ `<span class="sr-only">` + đặt `[attr.aria-label]` tường minh trên host `<app-sharp-button>` và ghi rõ hạn chế a11y (host không phải native) — không coi là Done shared.
5. **Bàn phím:** fallback bàn phím đầy đủ cho context menu/3-dot → **backlog `TASK-682`**, không cam kết ở AC-32; hover/focus tooltip `[title]` vẫn i18n.

**Kiểm chứng:** click dòng mở đúng drawer (FL-01/02/08) cả 2 mode; DOM assert không còn text "Xem chi tiết" trong cột action, 3 mục disable vắng mặt, mọi nút icon-only có `aria-label` không phải raw key; mọi ID cũ (`row-view-detail-*`, `row-menu-*`, `context-menu-*`) giữ nguyên; 0 `console.error`/overflow/emoji.

### 15.5. AC-33 — Ô lô/HSD/serial, SKU min/max, picker & danh mục lý do

**(a) Bốn drawer có ô lô/HSD/serial** — nguồn `inventory-list-screen.component.html:273-301` (receipt), `:349-379` (issue), `:427-457` (stocktake), `:502-524` (transfer). `VoucherLineDto` **đã có** `lot_id/lot_no/expiry_date/bin_id/serial_ids` (DES-API 0.3 §3.1) → **không đổi DTO, không DDL, không đổi contract API**.

| `tracking_mode` | Ô nhập bổ sung (mỗi dòng, cạnh SKU picker) | Stable ID |
| :--- | :--- | :--- |
| `NONE` | Không thêm ô | — |
| `LOT_EXPIRY` | Lô (`app-sharp-input`) + HSD (`app-sharp-input type="date"`, hiển thị theo §14.3.2 `dd/MM/yyyy HH:mm` cho cột ngày); gợi ý FEFO **không đổi contract** | `inventory-<prefix>-input-lot-<lineId>`, `inventory-<prefix>-input-expiry-<lineId>` |
| `SERIAL` | Chọn serial từ repository plugin (typed, tenant-scoped), **không nhập tự do** | `inventory-<prefix>-input-serial-<lineId>` |

- Giá trị gửi qua field DTO có sẵn (`lot_id`/`lot_no`/`expiry_date`/`serial_ids`); chọn serial/lô từ danh mục đã tải (`pageThrough`, không fix `size=100`); ngày rỗng/invalid → ô trống + `title` i18n, không ISO thô; mobile hitbox `>=40px`, 100% i18n (dùng key có sẵn `inventory.col.lot`, `inventory.col.expiry_date`, `inventory.col.serial`).

**(b) Form SKU min/max/safety_stock** — `skus` đã có cột `min_qty/max_qty/safety_stock` (DES-DB §2, constraint `chk_sku_minmax`), `CreateSkuRequest`/`UpdateSkuRequest` đã nhận 3 field (DES-API §2.1) → **chỉ thêm UI**: 3 `app-sharp-input type="number"` trong `inventory-sku-drawer` với ID `inventory-sku-drawer-input-min-qty`, `-input-max-qty`, `-input-safety-stock`; validation `min>=0`, `max IS NULL OR max>=min` (khớp DB), safety>=0; lưu qua repository typed/Entity Registry, **không DDL runtime**; i18n key mới (§15.6). Không dùng AC-22 form động làm chỗ chứa tạm.

**(c) Picker thay free-text** — nguồn `inventory-screen-configs.ts:193,229,306,333,371` (`warehouse_id` type text) và `:332` (`sku_id` type text): đổi định nghĩa filter sang control picker plugin-owned (dùng lại warehouse picker §14.2 / SKU picker §14.5 đã nghiêm thu AC-24/AC-28), **giữ nguyên `filter.key`** để ID `inventory-<prefix>-filter-<key>` và query param không đổi. Picker emit **UUID nghiệp vụ** lấy từ repository/API, hiển thị `code - name` (+ UoM/trạng thái); `pageThrough` khi nạp danh mục; cấm gõ mã lạ; **cấm dùng `app-catalog-picker`** (`catalog-picker.component.ts:42-47` gọi CatalogService sang plugin khác), cấm REST cross-plugin/SQL string.

**(d) Mở kỳ — user-picker + danh mục lý do** — nguồn `inventory-list-screen.component.html:682-697`, `vi.json:332-333`:

- Thay `app-sharp-input` dán UUID `inventory-period-input-checker-user-id` bằng **user-picker plugin-owned** (giữ **ID cũ** làm `inputId` trên native control để QA không đổi selector), options = người có role được phép mở kỳ, **loại trừ maker** (`closed_by`/`actor_id` từ `PeriodLockDto`), tenant-scoped, 100% i18n; backend vẫn là lớp chặn cuối (`SOD_VIOLATION` khi trùng maker — DES-API §6). Nguồn danh sách user phải đi qua **read contract do Core sở hữu** (`core_read.*`) hoặc gRPC IAM có tenant context — **không** REST browser→Core/plugin khác; nếu chưa có hợp đồng đã duyệt trong Sprint 13 → **blocker cho PM/Core**, UI hiện ô read-only + i18n `INV_CROSS_PLUGIN_UNAVAILABLE`, **không** dán UUID tay, không bịa user.
- Lý do: đổi `inventory-period-input-unlock-reason` thành `app-sharp-select` chọn từ **danh mục lý do** plugin-owned (các code có sẵn + option **"Khác"** = `inventory.period.reason.OTHER`); chỉ khi chọn "Khác" mới hiện ô text có giới hạn (max length) với ID `inventory-period-input-unlock-reason-other`, validate `INV_PERIOD_UNLOCK_REASON_REQUIRED` nếu rỗng. Cập nhật giá trị key `inventory.period.field.checker_user_id` bỏ chữ "(UUID)" (vi: `Người duyệt mở kỳ`, en: `Unlock checker`) trong **cả 4 file** dictionary.

**(e) Không UUID random ở client** — nguồn `inventory-list-screen.component.ts:211,925-941,1219-1226`: `skuBaseUomId = signal(this.newUuid())` dùng làm `base_uom_id`/`uom_id` khi tạo SKU là **sai** (identity nghiệp vụ do danh mục/Core sở hữu). Bỏ `newUuid()` làm nguồn identity: UoM phải chọn từ danh mục qua gRPC/read view — hiện **blocked `TASK-683`**, nên trong sprint này ô UoM để read-only + i18n `inventory.catalog.unavailable`, **không gửi UUID tự sinh**; giữ nguyên `idempotency_key` random (là correlation token cho retry, **không** phải identity — cho phép). `newUuid()`/`Math.random` không còn dùng cho `base_uom_id`, `uom_id`, entity id.

**(f) Blocked ngoài scope:** picker UoM/category/partner → `TASK-683` (chờ Core/catalog gRPC hoặc DB read contract view); không tự dựng REST, không sửa Core/catalog. Mô hình kho lạnh/shelf-life (`FEAT-76`, `CONF-S13-003`) **không code** trước approval — thuộc `DES-DB/API-S13-002` 0.1 Draft/Proposed, không nằm trong AC-33.

### 15.6. i18n key bổ sung (vi/en × web + backend resource)

Mọi key dưới phải có trong **4 file**: `plugins/inventory/web/src/i18n/{vi,en}.json` + `plugins/inventory/src/main/resources/META-INF/resources/i18n/{vi,en}.json`, parity 1-1, tiếng Việt có dấu, 0 emoji; key dùng bởi Core menu (§15.3.3) thuộc **Core dictionary 13 locale** (item Core, không tự sửa).

| Key | vi | en | Dùng ở |
| :--- | :--- | :--- | :--- |
| `inventory.sku.field.min_qty` | Số lượng tối thiểu | Minimum quantity | §15.5(b) |
| `inventory.sku.field.max_qty` | Số lượng tối đa | Maximum quantity | §15.5(b) |
| `inventory.sku.field.safety_stock` | Tồn an toàn | Safety stock | §15.5(b) |
| `inventory.period.field.checker_user_id` (đổi giá trị) | Người duyệt mở kỳ | Unlock checker | §15.5(d) — bỏ "(UUID)" |
| `inventory.period.reason.OTHER` | Khác | Other | §15.5(d) |
| `inventory.period.reason.<CODE>` | (theo code lý do) | (per reason code) | §15.5(d) — danh mục plugin-owned |
| `inventory.catalog.unavailable` | Danh mục chưa sẵn sàng | Catalog unavailable | §15.5(e)(f) |
| `inventory.step.<prefix>.<1\|2\|3>` (đã có 0.6) | — | — | §15.4 aria-label stepper |

Key đã có và **tái dùng** (không thêm trùng): `COMMON_VIEW_DETAIL`, `COMMON_EDIT`, `COMMON_CONTEXT_MENU`, `COMMON_CLOSE`, `COMMON_TOTAL_ITEMS`, `COMMON_PERMISSION_REQUIRED`, `inventory.col.lot`, `inventory.col.expiry_date`, `inventory.col.serial`, `inventory.action.*`, `inventory.error.INV_CROSS_PLUGIN_UNAVAILABLE`, `inventory.error.INV_PERIOD_UNLOCK_REASON_REQUIRED`. Enum `tracking_mode` dùng `enum.inventory.tracking_mode.*` (Java↔TS 1-1). Kiểm `node scripts/qa/inventory-rework2-static-check.mjs` (i18n-check) 0 lỗi; `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs` 0 lỗi.

### 15.7. Bảng stable ID tổng hợp §15 (QA chọn bằng `#id`)

| AC | ID | Gắn vào / thay đổi |
| :--- | :--- | :--- |
| AC-29 | `inventory-<prefix>-footer`, `-total`, `-pagination`, `-pagination-{size,prev,label,next}` | **Giữ nguyên**; `-total` do shared render qua `totalId`; `-footer` thành layout host trong suốt |
| AC-30 | `inventory-toast-stack`, `inventory-toast-{success\|error\|warning}`, `inventory-toast-{type}-close`, `inventory-<prefix>-drawer-toast-{type}` | **Giữ nguyên**, một instance, không đổi selector |
| AC-31 | `inventory-menu-root`, `inventory-menu-<screenKey>`, `inventory-navbar`, `inventory-navbar-tab-<screenKey>` | Menu item ID **mới** (Core/shared `itemId`); tab ID giữ nguyên |
| AC-32 | `inventory-<prefix>-row-view-detail-<key>`, `-row-<actionKey>-<key>`, `-row-menu-<key>`, `-context-menu-{view-detail,edit,filter-value,columns,view-card}` | **Giữ nguyên**; `...-context-menu-{create-issue,hold-lot,print-label}` **vắng mặt** |
| AC-33(a) | `inventory-<prefix>-input-lot-<lineId>`, `-input-expiry-<lineId>`, `-input-serial-<lineId>` | Mới trong 4 drawer |
| AC-33(b) | `inventory-sku-drawer-input-min-qty`, `-input-max-qty`, `-input-safety-stock` | Mới trong form SKU |
| AC-33(c) | `inventory-<prefix>-filter-warehouse_id`, `-filter-sku_id` | **Giữ ID**, đổi control text→picker |
| AC-33(d) | `inventory-period-input-checker-user-id`, `-input-unlock-reason`, `-input-unlock-reason-other` | Giữ 2 ID cũ (đổi control), thêm 1 ID |

`inventory-<prefix>-btn-create` (nút tạo chính) giữ nhãn + ID; prefix `<prefix>` theo §14.1. Mọi ID ASCII `kebab-case`, khóa nghiệp vụ (`lineId`/`screenKey`) không index, không random.

### 15.8. Bằng chứng Dual-Mode, i18n & check-docs (bắt buộc trong TR 4.8)

- **Dual-Mode:** Desktop `1440×1000` (>=1280) + Mobile Ionic emulation `390×844`; `document.scrollWidth - innerWidth = 0` (`overflow=0`), `console.error=0`, `pageerror=0` do plugin; touch plugin-owned `>=40px` (picker/stepper/toast close/menu item/ô nhập), safe-area ở stack toast/footer/drawer; backend JUnit5+RestAssured trên **PostgreSQL/Redis thật** (không H2/mock) nếu đổi mapper.
- **Ảnh:** before/after **cùng viewport/cùng route/cùng kho/step** cho từng AC, nhúng trong **một TR canonical** `TR-S13-001` 4.8 kèm caption `<luồng>/bước/<mode>/<viewport>/timestamp`; không chụp chức năng rời rạc, không dùng ảnh lịch sử làm ảnh nghiệm thu; md5 artifact ghi rõ (baseline 4.7 `main.js e512169d…`/`styles.css f2cb46c5…`, bản mới phải khác nếu rebuild).
- **Tĩnh/i18n:** `node scripts/qa/inventory-rework2-static-check.mjs` (parity 358+key mới, `spec.ts=0`, emoji=0, inline-template=0, fetch=0, REST cross-plugin=0, SQL string=0, random-UUID=0 cho identity) EXIT 0; `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs` 0 lỗi; `inventory-rework-browser.mjs` chạy lại **không đổi selector**.
- **Không dùng "..." thay contract:** mọi ID/key/condition trong §15 là cụ thể, triển khai được; phần nào blocked ghi rõ owner/điều kiện ở §15.10.

### 15.9. Truy vết AC → thiết kế 0.7 → item PM → QA kiểm chứng

> Item do **PM cấp ID** (đã reserve trong reading guide §9.2); Architect **không tự cấp số** và không sửa file item — chỉ tham chiếu ID nguồn PM.

| AC | Mục thiết kế | Item PM | Cách QA kiểm trong `TR-S13-001` 4.8 |
| :--- | :--- | :--- | :--- |
| AC-29 | §15.1 | `BUG-384` + `TASK-671` (shared) | 1 tổng/footer, canonical class, selector QA cũ chạy Pass, 0 lớp nền lồng, both mode |
| AC-30 | §15.2 | (giữ §14.4; backlog `TASK-681`) | Vị trí top-right/inline, 3 biến thể i18n, TTL, ID không trùng, không đè footer |
| AC-31 | §15.3 | `TASK-672` + `TASK-673` (Core, Blocked) | 10 submenu mở đúng màn, tab strip khớp URL, F5/Back, ID `inventory-menu-*`, 0 raw key Core |
| AC-32 | §15.4 | `BUG-385` (+ item shared `ariaLabel` do PM cấp) | Click dòng = chi tiết, 0 nhãn "Xem chi tiết", 3 mục disable vắng, aria-label dịch, ID cũ giữ |
| AC-33 | §15.5 | `TASK-674` + `TASK-675` | 4 drawer có ô lô/HSD/serial theo tracking, form SKU min/max, picker thay text, user-picker exclude maker + lý do "Khác", 0 UUID random identity |
| Tất cả | §15.6–15.8 | `TASK-679` (QA) + PM guide 1.3/TEMPLATE 1.3 | Dual-Mode 1440×1000 + 390×844, 0 console.error/overflow, parity vi/en, ảnh nhúng một TR, check-docs 0 lỗi |

### 15.10. Phụ thuộc, rủi ro, backlog & trạng thái bản 0.7

- **Dependency chặn:** (1) `TASK-671` (shared pagination `totalId/showTotal`, một writer Core/shared) → block `BUG-384`; (2) `TASK-673` (Core menu children + `itemId` + 10 key Core dictionary) đang **Blocked** chờ owner Core → block `TASK-672`; (3) shared `app-sharp-button.ariaLabel` chưa có item — **PM phải cấp** trước khi coi AC-32 aria-label Done; (4) nguồn user mở kỳ (Core read view/gRPC IAM) chưa có hợp đồng → blocker PM/Core, không dán UUID.
- **Backlog (không tính Done sprint này):** `TASK-680` document-template footer; `TASK-681` shared toast; `TASK-682` fallback bàn phím context menu/3-dot; `TASK-683` picker UoM/category/partner (blocked, chờ Core/catalog gRPC/read view).
- **Rủi ro đã ghi:** ID toast tĩnh (một instance/loại — đổi sau phải phối hợp QA); hai lớp điều hướng phải đồng bộ active state; Core `TranslatePipe` không đọc dictionary plugin → thiếu key menu là raw key; `newUuid()` làm identity UoM là sai — blocked thay vì giả; shared changes (pagination/button/menu) phải review consumer trước khi merge.
- **Trạng thái:** `Design Ready — Self-reviewed; gate reviewer độc lập / khách hàng Pending`. Đã **review kỹ thuật (Self-reviewed)** đối chiếu source thật tại các dòng §15.1–15.5, quyết định PM §9.2, TR 4.7 §11.9, item PM đã reserve. **Pending:** BA hoàn tất `CONF-S13-002` 2.0, PM cấp item shared `ariaLabel` + resolve blocker Core, Developer triển khai/rebuild, QA chạy TR 4.8, reviewer độc lập/khách hàng ký gate. **Không** tuyên bố `DES Approved`; **không đổi** scope/AC `CONF-S13-001` 1.0, route, DDL; **DES-API-S13-001 giữ 0.4**; `DES-DB/API-S13-002` 0.1 chỉ Draft/Proposed chờ `CONF-S13-003`. Giữ ID `DES-UI-S13-001`, phiên bản **0.7**.
