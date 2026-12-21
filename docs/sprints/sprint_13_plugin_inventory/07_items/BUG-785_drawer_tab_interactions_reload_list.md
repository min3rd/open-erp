# [BUG-785] Thao tác tab/drawer chi tiết (Thông tin ↔ Không gian & vị trí, view/zone/grid/wizard, đóng drawer) reload lại cả danh sách

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-785 / Bug state/query-param — list reload do param drawer dùng chung list key / Sprint 13 — follow-up 2 (2026-12-21) |
| Severity / trạng thái | **Medium** / **Verified — Done** (QA retest browser thật Pass 2026-12-21 — TR 8.3 §22.4.5) |
| Reporter / owner-agent | Chủ dự án phản hồi trực tiếp 2026-12-21 (*"nhấn thông tin trong tab chi tiết thì đang load lại cả danh sách????. sửa tất cả các chỗ khác nữa"*); PM xác định nguyên nhân 2026-12-21 / `sdlc-developer` sửa; `sdlc-qa` retest request tracker |
| AC / flow / mức | Bất biến Route-Driven State + tối ưu mạng UI (`ui_ux_standards.md` §7); hồi quy `BUG-767`/Route state; flow `R5-F04`/`R5-F05`/`R5-F09` · **Medium** (UI chi tiết vẫn dùng được nhưng reload list vô ích mỗi thao tác; ưu tiên cao theo phản hồi người dùng) |
| Cập nhật / input version | 2026-12-21 / [TR-S13-001 **8.2**](../08_testing/01_TR-S13-001_inventory_acceptance.md) · [HANDOFF-S13-FOLLOWUP2B-DEV](./00_HANDOFF-S13-FOLLOWUP2B-DEV.md) 0.1 · [TR-S13-001 **8.3 §22.4.5**](../08_testing/01_TR-S13-001_inventory_acceptance.md) (QA retest Pass 2026-12-21) · [HANDOFF-S13-FOLLOWUP2-QA](./00_HANDOFF-S13-FOLLOWUP2-QA.md) 0.1 |
| Input / baseline | Nhánh `feat/sprint-13-rework4-inventory`, HEAD `a68f7244` + working tree follow-up 2 + fix map chưa commit; 4 container healthy |
| depends / blocks / parent | parent: [FEAT-86](./FEAT-86_inventory_feedback_2026_12_19_rework5.md); blocks: QA retest `TASK-787` |

## 1. Vấn đề

Trong chi tiết kho, bấm tab `Thông tin` ↔ `Không gian & vị trí` (hoặc đổi `view` grid/list, `zone`, `gridBin`, mở `gridWizard`) làm **reload toàn bộ danh sách** (`GET /api/v1/inventory/warehouses` chạy lại, spinner list). Nguyên nhân đã xác định: `plugins/inventory/web/src/app/screens/inventory-list-screen.component.ts` dùng `LIST_QUERY_KEYS` (dòng ~85–90) gồm `'tab'`, `'view'`, `'zone'`, `'gridBin'`, `'gridWizard'` chung với query param của drawer chi tiết; drawer kho lưu tab chi tiết vào chính param `tab` (`inventory-warehouse-drawer.component.ts:141,351-353` `state.patch({ tab: ... })`), nên `listParamKey()`/`listKeyValue()` đổi → effect `this.load()` chạy lại toàn bộ danh sách. Tương tự `view`/`zone`/`gridBin`/`gridWizard` trong drawer kho cũng nằm trong `LIST_QUERY_KEYS` → mọi thao tác chọn ô lưới/đổi view/mở wizard đều reload list.

## 2. Kỳ vọng (Expected)

- Tách rõ param nào thực sự ảnh hưởng dữ liệu list theo từng màn: `tab` chỉ tính vào list key khi `screenKey() === 'lots'` (lots/serials); loại `view`, `zone`, `gridBin`, `gridWizard` khỏi list key (chỉ drawer/location-grid dùng); giữ URL contract hiện có (`tab=info|locations`, `view`, `zone`…) để không phá deep link/ID/script QA. Cấu trúc danh sách param list-affecting rõ ràng theo màn, không hack cứng kiểu if rải rác.
- **Audit tất cả chỗ khác:** mọi `state.patch`/query param của **tất cả** drawer/tab (warehouse tabs + locations view/zone/gridBin/gridWizard; audit drawer `auditTab`; policy screen; period/loại drawer; SKU drawer; lot drawer; create/receipt/issue/transfer/stocktake/reverse drawers; audit screen `inventory-audit-screen.component.ts` effect/load key) không thao tác UI chi tiết/tab nào làm reload list vô ích.
- Audit `(close)="refreshList()"` trên warehouse/sku drawers (`inventory-list-screen.component.html` ~dòng 169,178,198,207) và các handler tương tự (`onLocationClosed`, `onBinFreezeClosed`, `onLotClosed`, `onPeriodClosed`, `closeStockDrawer`, `closeEntryDrawer`, `onAuditClose`…): đóng chi tiết mà không thay đổi không reload danh sách; chỉ refresh khi `(saved)`/`(created)` hoặc hành động đổi dữ liệu thật.
- Rà các màn danh sách khác (audit, policy, stock, lots, reports…) cùng class lỗi (param drawer nằm trong key reload list; đổi tab nội màn không được reload list trừ khi dữ liệu list phụ thuộc tab như lots/serials, reports xnt/aging).
- Rà toàn bộ chỗ liên quan OSM/external map (grep `openstreetmap`, `nominatim`, `target="_blank"`) — chỉ còn có thể trong config/docs/test; không để UI mở OSM; cập nhật text/hint (cùng `BUG-784`).
- Giữ deep link/F5/Back/Forward, stable ID, i18n, 0 `console.error`.

## 3. Bước tái hiện

1. Đăng nhập V2/V3/V4, mở `/settings/apps/inventory/warehouses` (danh sách kho).
2. Bật network tracker; mở drawer chi tiết kho, bấm tab `Không gian & vị trí` ↔ `Thông tin`, đổi view/grid, chọn ô, mở wizard.
3. Quan sát: `GET /api/v1/inventory/warehouses` (list) bị gọi lại mỗi thao tác; đóng drawer không sửa gì cũng gọi lại list.

## 4. Tiêu chí retest QA (browser thật)

- Mở danh sách kho → mở drawer → đổi tab Thông tin ↔ Không gian & vị trí, đổi list/grid, chọn ô, mở wizard, đóng drawer không sửa → **0 request list mới** (`GET /api/v1/inventory/warehouses` không tăng); request detail (`GET /warehouses/{id}` hoặc tab data) hợp lệ vẫn chạy khi cần.
- Lưu/sửa thành công (`saved`/`created`) vẫn refresh list đúng; hành động đổi dữ liệu thật refresh đúng; mở danh sách lots/serials đổi tab `lots`/`serials` vẫn load đúng dữ liệu; audit drawer `auditTab` không reload list; các drawer khác (sku/lot/period/voucher/stocktake/reverse…) không reload list thừa.
- Deep link `?tab=info|locations`, `?view=`, `?zone=` còn hoạt động, F5/Back/Forward giữ trạng thái; 0 `console.error`; `1440×1000` + `390×844`.

## 5. Triển khai Developer

**Người thực hiện / ngày:** `sdlc-developer` / 2026-12-21. **Baseline:** nhánh `feat/sprint-13-rework4-inventory`, HEAD `a68f7244` + working tree follow-up 2 chưa commit (không commit/push).

### 5.1 Nguyên nhân

- `plugins/inventory/web/src/app/screens/inventory-list-screen.component.ts` có một mảng phẳng `LIST_QUERY_KEYS` dùng chung cho mọi màn gồm cả param do drawer/location-grid sở hữu: `tab`, `view`, `zone`, `gridBin`, `gridWizard`. Effect `listKeyValue()` so sánh key này để gọi `load()` toàn bộ danh sách.
- Drawer kho dùng `tab=info|locations`; location-grid dùng `view`, `zone`, `gridBin`, `gridWizard` và tự `state.patch({ zone })` khi nạp khu → mọi thao tác tab/view/chọn ô/wizard đều làm đổi `listParamKey()` và gọi lại list API.
- Template `inventory-list-screen.component.html` còn gắn `(close)="refreshList()"` trên drawer tạo/chi tiết kho và SKU (dòng ~169, 178, 198, 207), nên bất kỳ emit `close` nào cũng refresh list dù không sửa dữ liệu.

### 5.2 Thay đổi

| File | Thay đổi |
| :--- | :--- |
| `plugins/inventory/web/src/app/screens/inventory-list-screen.component.ts` | Thay `LIST_QUERY_KEYS` phẳng bằng cấu trúc rõ ràng: `LIST_PAGING_QUERY_KEYS = ['page','size','sort','direction']` + `SCREEN_LIST_QUERY_KEYS` theo từng màn (`warehouses`, `skus`, `lots`, `stock`, `receipts`, `issues`, `transfers`, `stocktakes`, `stock-card`, `reports`, `period-locks`); thêm `listQueryKeys()` để dựng key. Loại hẳn `view`, `zone`, `gridBin`, `gridWizard` khỏi list key; `tab` **chỉ** còn list-affecting ở màn `lots` (switch lots ↔ serials), `report` vẫn ở `reports` (xnt ↔ aging). Giữ nguyên URL contract và toàn bộ cách đọc/ghi query hiện có (`tab`, `view`, `zone`, `gridBin`, `gridWizard`, `drawer`, `id`…). |
| `plugins/inventory/web/src/app/screens/inventory-list-screen.component.html` | Bỏ 4 binding `(close)="refreshList()"` trên `app-inventory-warehouse-drawer` (create + detail) và `app-inventory-sku-drawer` (create + detail); giữ nguyên `(saved)="refreshList()"` và `(created)="onWarehouseCreated/onSkuCreated($event)"` (chỉ refresh khi dữ liệu đổi thật). |

Không đổi backend/API/DB/migration/CSS/i18n; không `.spec.ts`, không thêm thư viện, không selector `#id` CSS.

### 5.3 Rà soát toàn bộ các chỗ cùng class lỗi

| # | Khu vực | Hành vi trước | Xử lý / lý do |
| :---: | :--- | :--- | :--- |
| 1 | Warehouse drawer tab `info ↔ locations` (`tab`) | `tab` nằm trong list key → đổi tab gọi lại `GET /warehouses` | **Đã sửa**: `tab` chỉ list-affecting khi `screenKey() === 'lots'`; màn `warehouses` không reload; URL `?tab=info\|locations` giữ nguyên. |
| 2 | Location grid `view`, `zone`, `gridBin`, `gridWizard` + effect tự set `zone` fallback trong `inventory-location-grid.component.ts` | Các param này nằm trong list key → đổi grid/list, chọn khu, chọn ô, mở wizard, thậm chí vừa nạp zones đều reload list | **Đã sửa**: loại cả 4 khỏi list key ở mọi màn (chỉ drawer/location-grid dùng); URL contract giữ nguyên. |
| 3 | `(close)="refreshList()"` trên drawer kho/SKU | Đóng drawer tạo/chi tiết không sửa vẫn refresh list (khi drawer emit `close`) | **Đã sửa**: bỏ 4 binding; drawer vẫn emit `close`/tự patch URL như cũ. |
| 4 | Audit drawer trong list screen (`auditTab`, `auditEntityType`, `auditParent`) | `auditTab` không nằm trong list key; mở/đổi tab/đóng audit chỉ patch URL | **Không cần sửa**; giữ nguyên; `onAuditTabChange`/`onAuditClose` không gọi refresh. |
| 5 | Period drawer create/detail (`onPeriodClosed`, `unlock`, `confirm`, `drawer`, `id`) | Không nằm trong list key; đóng chỉ patch URL; `onPeriodSaved` mới `refreshList()` | **Không cần sửa**. |
| 6 | SKU drawer (`edit`, `confirm`, `drawer`, `id`) | Không nằm trong list key; `requestClose()` chỉ patch URL | **Không cần sửa**; đã bỏ binding `(close)` ở #3. |
| 7 | Lot drawer / lot-hold (`serial`, `hold`, `drawer`, `id`) | Không nằm trong list key; đóng chỉ patch URL; `onLotSaved` (sau khi hold/unhold thành công) mới refresh | **Không cần sửa**. |
| 8 | Create / receipt / issue / transfer / stocktake / reverse drawers (`step`, `strategy`, `confirm`, `resolveLine`, `threshold_check`, `lineSize`, `linePage`, `kind`, `id`…) | Không nằm trong list key; `close.emit()` không được bind sang `refreshList()`; các `(saved)` vẫn refresh đúng khi lưu/post/reverse | **Không cần sửa**; riêng `receipt.openBackorderList()` cố ý patch `status=DRAFT`, `parent=1` (đổi bộ lọc list để xem backorder) → reload list là **đúng chủ đích**. |
| 9 | Màn audit riêng `inventory-audit-screen.component.ts` | `queryKey` chỉ gồm `entityType/entityId/actorId/from/to/page/size/sort/direction/tick`; `drawer=detail&id` không có trong key | **Không cần sửa**; mở/đóng detail drawer không reload list audit. |
| 10 | Màn policy `inventory-policy-screen.component.ts` | Load một lần trong constructor, không có effect theo query; audit drawer/`auditTab`/`confirm` chỉ patch URL | **Không cần sửa**; đổi tab audit/đóng audit không reload cấu hình. |
| 11 | Màn home `inventory-home-screen.component.ts` | Effect chỉ theo `warehouse` param (bộ lọc phạm vi dữ liệu thật), không có param drawer/tab | **Không cần sửa**. |
| 12 | Tab nội màn có dữ liệu list phụ thuộc tab: lots/serials (`tab`) và reports xnt/aging (`report`) | Đổi tab phải load dữ liệu nguồn khác | **Giữ nguyên có chủ đích**: `tab` list-affecting cho `lots`, `report` cho `reports`; self-check xác nhận lots `lots→serials` vẫn gọi list (`2→3` request). |
| 13 | Các handler refresh thật: `onWarehouseCreated`, `onSkuCreated`, `onLocationSaved`, `onBinFreezeSaved`, `onLotSaved`, `onPeriodSaved`, `(saved)` của voucher/stocktake | Refresh sau hành động đổi dữ liệu | **Giữ nguyên** — đúng yêu cầu "chỉ refresh khi `(saved)`/`(created)` hoặc hành động đổi dữ liệu thật". |
| 14 | Các handler đóng chi tiết: `onLocationClosed`, `onBinFreezeClosed`, `onLotClosed`, `onPeriodClosed`, `closeStockDrawer`, `closeEntryDrawer`, `onAuditClose` | Chỉ `state.patch` URL, không gọi `refreshList` | **Đã kiểm tra** — không reload list; giữ nguyên. |
| 15 | Deep link `?tab=info\|locations`, `?view=`, `?zone=`, `?gridBin=`, `?gridWizard=` | Contract query param | **Giữ nguyên**; self-check deep link `?drawer=warehouse&id=...&tab=locations&view=list` mở đúng tab locations + list view. |

### 5.4 Kiểm chứng thật

| Lệnh / kiểm tra | Kết quả | Bằng chứng |
| :--- | :--- | :--- |
| Host build | `npm run inventory:ui:build` **EXIT 0** (lần cuối 229.8s); `npm run web:build` **EXIT 0** (308.2s, 10 bundles); static 0 `.spec.ts`/inline template/emoji/selector `#id` CSS mới; `npm run i18n:check` **EXIT 0** (`vi` 100%). | `.tmp/s13-followup2b-dev-inventory-ui-build2.log`, `.tmp/s13-followup2b-dev-web-build.log`, `.tmp/s13-followup2b-dev-i18n-check.log` |
| Backend tests (không đổi backend nhưng xác nhận không hồi quy) | `mvn -f plugins/pom.xml -pl inventory test` → **EXIT 0**, `Tests run: 49, Failures: 0, Errors: 0, Skipped: 0`. | `.tmp/s13-followup2b-dev-backend-test-full.log` |
| Rebuild/redeploy web (và backend cho BUG-784) | `docker compose build web` **EXIT 0**; `docker compose up -d --no-deps web` **EXIT 0**; 4 container healthy; `/healthz` 200; `/q/health/ready` 200; served `modules/inventory/main.js` md5 `0cea61c562eddf13f273eb983ee01fad` = local. | `.tmp/s13-followup2b-dev-docker-build-web2.log`, `.tmp/s13-followup2b-dev-docker-up-web2.log`, `.tmp/s13-followup2b-dev-served-compare.json` |
| Playwright self-check trên bundle served (`localhost:8080`, V2 `1440×1000`, kho `QA5-GRID-631049` FULL_TREE 4 ô lưới) | Mở drawer chi tiết (`tab=info`), đổi nhóm tab `general → space` (`tab=locations`), đổi view `grid ↔ list` (`?view=list`), chọn ô lưới (`?gridBin=…`, vùng selected hiển thị), đổi khu (`?zone=…`), mở/đóng wizard (`?gridWizard=1`), quay lại tab Thông tin, đóng drawer không lưu: **0 request list mới** (`GET /api/v1/inventory/warehouses` tăng **0**; `listHitsAfterOpenDrawer=0`, `listHitsAfterDrawerInteractions=0`); `drawerClosedNoSave=true`. Deep link `?drawer=warehouse&id=…&tab=locations&view=list` mở đúng tab locations (`aria-selected=true`), view list (`aria-pressed=true`). Lots `lots → serials`: request list tăng `2 → 3` (reload đúng). 0 `console.error`/`pageerror`/`failedRequests`/`badResponses`. | `.tmp/s13-followup2b-dev-verify-browser.log`, `.tmp/s13-followup2b-dev-verify-browser.json` |

### 5.5 Giới hạn

- Self-check Developer chỉ chạy Desktop `1440×1000` trên bundle served, chưa chạy Mobile `390×844`, F5/Back/Forward và luồng `saved`/`created` thật (script không ghi dữ liệu QA để giữ nguyên dữ liệu QA); các binding `(saved)`/`(created)` vẫn giữ nguyên và đã rà theo bảng §5.3 — QA retest `TASK-787` kiểm chính thức.
- Tab-strip kho dùng nhóm `general`/`space`; QA/script đổi tab bằng `#inventory-warehouse-tabs-group-space` / `#inventory-warehouse-tabs-group-general` (tab con `#inventory-warehouse-tab-info`/`-locations` chỉ render trong nhóm đang chọn). Không đổi ID/DOM.

## 6. Lịch sử / retest

| Phiên bản | Ngày | Người cập nhật | Trạng thái | Nội dung |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-21 | `sdlc-pm` | **To Do** | Cấp ID theo phản hồi trực tiếp Chủ dự án 2026-12-21; xác định `LIST_QUERY_KEYS` gộp param drawer; giao `sdlc-developer` (`HANDOFF-S13-FOLLOWUP2B-DEV` 0.1) |
| 0.2 | 2026-12-21 | `sdlc-developer` | **Fixed — chờ QA retest** | Tách `LIST_PAGING_QUERY_KEYS` + `SCREEN_LIST_QUERY_KEYS` theo màn; bỏ `view`/`zone`/`gridBin`/`gridWizard` khỏi list key, `tab` chỉ còn cho `lots`, `report` cho `reports`; bỏ 4 binding `(close)="refreshList()"` trên drawer kho/SKU; rà toàn bộ audit screen/policy/period/SKU/lot/voucher/stocktake/reverse/create drawers (bảng §5.3); giữ URL contract & deep link; `inventory:ui:build`/`web:build`/`i18n:check` EXIT 0, backend full **49 PASS** EXIT 0; rebuild/redeploy web EXIT 0, 4 container healthy, `/healthz` 200, served md5 `0cea61c562eddf13f273eb983ee01fad` = local; Playwright self-check served xác nhận tab/view/zone/grid cell/wizard/đóng drawer **0 request list**, deep link đúng, lots tab vẫn reload, 0 lỗi console; chờ QA retest `TASK-787` |
| 1.0 | 2026-12-21 | `sdlc-qa` | **Verified — Done** | Retest follow-up 2 theo [TR-S13-001 **8.3 §22**](../08_testing/01_TR-S13-001_inventory_acceptance.md) (§22.4.5, ảnh §22.9.4): QA browser thật Dual-Mode trên bundle served md5 `0cea61c5…` == local — Pass; evidence mới 100% `08_testing/evidence/followup2-2026-12-21/`; không sửa code; xem §9. |

## 7. Kết quả QA retest (2026-12-21 — follow-up 2) — **Pass → Verified — Done**

- **Thời điểm/baseline:** 2026-12-21, branch `feat/sprint-13-rework4-inventory`, HEAD `a68f7244` + working tree fix gói 1+2 chưa commit; 4 container healthy; tenant `qa-s22-demo`; md5 served==local inventory `main.js` `0cea61c562eddf13f273eb983ee01fad`; không reset DB/Redis/volume; QA không sửa code.
- **Nguồn:** [TR-S13-001 **8.3 §22**](../08_testing/01_TR-S13-001_inventory_acceptance.md) — §22.4.5 (kết quả retest từng bug) và §22.9.4 (ảnh nhúng đầy đủ); evidence `08_testing/evidence/followup2-2026-12-21/` (149 ảnh mới 100%).
- **Expected:** giữ nguyên kỳ vọng §2 của bug này.
- **Actual:** Request tracker thật (desktop 1440×1000 + mobile 390×844): mở drawer → tab Thông tin ↔ Không gian & vị trí → view list/grid → chọn ô lưới → đổi zone → wizard → quay lại tab → đóng drawer không lưu: delta `GET /api/v1/inventory/warehouses*` = **0** ở mọi bước (desktop và mobile). Audit drawer mở/đổi `auditTab=diff`/đóng: delta 0; đóng audit quay lại drawer kho cha `?drawer=warehouse&id=…&tab=info`. Lưu/sửa kho `QA6-MAP-F2D-202612210500`: delta `warehouses` +1 (refresh đúng), toast "Đã lưu kho". SKU (`skus`), phiếu nhập/xuất/chuyển/kiểm kê/kỳ (`receipts`/`issues`/`transfers`/`stocktakes`/`period-locks`), policy (`config`/`warehouses`), audit screen (`audit`): delta 0. Lots → Serials reload đúng (+1 `/serials`), quay lại lots +1. Deep link `?drawer=warehouse&id=4ef33425-d3ef-4675-866b-338f96690f24&tab=locations&view=list&zone=938b4565-d82e-4972-a7ff-020c67d160e2` mở đúng tab/view/zone; F5 giữ nguyên; Back đóng drawer về `/warehouses`, Forward mở lại đúng drawer. Trackers: 0 console/page/bad response/failed request. Ghi nhận OBS-1 (ngoài phạm vi bug này): nút `...` trên dòng ở desktop mở context menu rồi đóng ngay; chuột phải hoạt động đủ 6 mục. Số đếm đầy đủ tại TR 8.3 §22.5. **Cập nhật 8.4:** OBS-1 đã được cấp `BUG-786` (Medium) và QA retest Pass 6/6 tổ hợp trên bundle cuối → **Verified — Done** (TR 8.4 §22.4.6/§23.3); F04 8.4: lưu/sửa kho `QA6-MAP-F2D-202612210619` refresh +1, các delta còn lại giữ 0, 0 Fail.
- **Kết luận:** **Pass → Verified — Done** (Medium); QA không sửa code; không tự ký thay PM/khách hàng.

![BUG-785 — 1440×1000 — drawer chi tiết kho tab Thông tin — ../08_testing/evidence/followup2-2026-12-21/f04-list-reload/1440x1000/01-drawer-info.png](../08_testing/evidence/followup2-2026-12-21/f04-list-reload/1440x1000/01-drawer-info.png)

*Hình 785.1 — 1440×1000 — drawer chi tiết kho tab Thông tin.*

![BUG-785 — 1440×1000 — tab Không gian & vị trí: lưới 6 ô, 0 request list — ../08_testing/evidence/followup2-2026-12-21/f04-list-reload/1440x1000/02-tab-locations-grid.png](../08_testing/evidence/followup2-2026-12-21/f04-list-reload/1440x1000/02-tab-locations-grid.png)

*Hình 785.2 — 1440×1000 — tab Không gian & vị trí: lưới 6 ô, 0 request list.*

![BUG-785 — 1440×1000 — chọn ô lưới: vùng selected, 0 request list — ../08_testing/evidence/followup2-2026-12-21/f04-list-reload/1440x1000/03-grid-cell-selected.png](../08_testing/evidence/followup2-2026-12-21/f04-list-reload/1440x1000/03-grid-cell-selected.png)

*Hình 785.3 — 1440×1000 — chọn ô lưới: vùng selected, 0 request list.*

![BUG-785 — 1440×1000 — lưu sửa kho thành công: list refresh đúng +1 — ../08_testing/evidence/followup2-2026-12-21/f04-list-reload/1440x1000/08-save-edit-refreshes-list.png](../08_testing/evidence/followup2-2026-12-21/f04-list-reload/1440x1000/08-save-edit-refreshes-list.png)

*Hình 785.4 — 1440×1000 — lưu sửa kho thành công: list refresh đúng +1.*

![BUG-785 — 1440×1000 — deep link tab locations + view list mở đúng — ../08_testing/evidence/followup2-2026-12-21/f04-list-reload/1440x1000/18-deeplink-locations-list.png](../08_testing/evidence/followup2-2026-12-21/f04-list-reload/1440x1000/18-deeplink-locations-list.png)

*Hình 785.5 — 1440×1000 — deep link tab locations + view list mở đúng.*

![BUG-785 — 390×844 — mobile: tab Không gian & vị trí, 0 request list — ../08_testing/evidence/followup2-2026-12-21/f04-list-reload/390x844/02-tab-locations-grid-mobile.png](../08_testing/evidence/followup2-2026-12-21/f04-list-reload/390x844/02-tab-locations-grid-mobile.png)

*Hình 785.6 — 390×844 — mobile: tab Không gian & vị trí, 0 request list.*

- **Tham chiếu đầy đủ:** [TR-S13-001 **8.3 §22**](../08_testing/01_TR-S13-001_inventory_acceptance.md) (toàn bộ viewport, số đếm request, ảnh 149 mới); bug không còn mở.
- **Bổ sung 8.4 (2026-12-21, QA — chạy lại + chụp lại ảnh trên bundle cuối):** baseline bundle cuối `modules/inventory/main.js` md5 `e402d8f6950677a31ccc25fa029ea2f7` (served == local), 4 container healthy, 6/6 login 200; bug **giữ Verified — Done** (0 hồi quy). F04 chạy lại trên bundle cuối: 21 Pass / 0 Fail (gồm bước regression nút `...` của `BUG-786`); delta `GET /api/v1/inventory/warehouses*` = 0 cho tab/view/zone/ô/wizard/đóng drawer không lưu (desktop + mobile); lưu/sửa kho `QA6-MAP-F2D-202612210619` refresh +1; audit/policy/audit-screen/SKU/phiếu/kỳ 0; lots/serials reload đúng; deep link/F5/Back/Forward đúng. Toàn bộ 157 ảnh evidence follow-up 2 ngày 2026-12-21 được chụp lại mới 100% trên bundle cuối (thay 12 ảnh trùng md5 evidence cũ bằng trạng thái UI hợp lệ khác biệt; **cross-dir md5 overlap = 0**; 157 PNG / 142 md5 duy nhất); xem [TR-S13-001 **8.4 §22**](../08_testing/01_TR-S13-001_inventory_acceptance.md) (đã cập nhật/chụp lại) + §23 (addendum retest `BUG-786` + chụp lại ảnh).

- **Bổ sung 8.5 (2026-12-21, QA — regression trên bundle cuối):** baseline bundle cuối `index.html` `ba0f7cc00b2a60848536811d73e9e02b`, `workflow/main.js` `05a8d322…`, `form/main.js` `f6166014…`, `inventory/main.js` `e402d8f6…` (served==local), 4 container healthy, 6/6 login 200; bug **giữ Verified — Done** (0 hồi quy). Trên bundle cuối: mở drawer kho `QA5-GRID-780132` + đổi tab "Không gian & vị trí" (6 ô lưới, URL `?drawer=warehouse&id=…&tab=locations&zone=938b4565-…`): delta request `GET /api/v1/inventory/warehouses` = **0** khi mở và **0** khi đổi tab; đóng drawer không lưu; ảnh f08 21; xem [TR-S13-001 **8.5 §24**](../08_testing/01_TR-S13-001_inventory_acceptance.md) (§24.6 regression, §22.9.8 22 ảnh f08) + [TR-S13-001 **8.5 §22.9**](../08_testing/01_TR-S13-001_inventory_acceptance.md).
