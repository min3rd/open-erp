# [TP-S13-001] Kế hoạch kiểm thử `plugins/inventory` — Sprint 13 (REWORK 2, 2026-12-16)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TP-S13-001 / Test Plan (Bước 08) / Sprint 13 — `sprint_13_plugin_inventory` |
| Trạng thái / phiên bản / cập nhật | Reviewed (Self-reviewed) / **3.1** / 2026-12-16 (+07) — chỉ chuẩn bị script/dataset cho TR 4.1, **không chạy QA full-flow, không ký TR** |
| Owner / reviewer | `sdlc-qa` / PM (`REV-S13-003`, nhận kết quả) |
| Đầu vào | [00_READING_GUIDE.md](../00_READING_GUIDE.md) §8/§8.1 (rework 2) · [CONF-S13-001](../04_confirmation/01_CONF-S13-001_sprint_13_scope_and_ac.md) 1.0 (`AC-01`..`AC-23`, **không đổi**) · [DES-API-S13-001](../06_designs/api/01_DES-API-S13-001_inventory_api.md) **0.4** (giữ nguyên contract) · [DES-UI-S13-001](../06_designs/ui/01_DES-UI-S13-001_inventory_ui.md) **0.5** §11–§12 · [TRACE-S13-001](../06_designs/01_TRACE-S13-001_ac_traceability.md) 0.1 · [TASK-665](../07_items/TASK-665_inventory_rework2_full_flow_qa_comparison.md) · BUG-365..372 · REFACTOR-13 · [TR-S13-001](./01_TR-S13-001_inventory_acceptance.md) 3.1 (chỉ đối chiếu lịch sử) |
| Đọc trước / đọc tiếp | Dev handoff (BUG-373..377) / **TR-S13-001 4.0 → 4.1** (một TR canonical duy nhất, cập nhật tại chỗ ở gói QA riêng; bản 3.1 này **không sửa TR**) |

> Kế hoạch này mô tả **cách kiểm chứng rework 2**; kết quả thực sẽ nằm trong [TR-S13-001](./01_TR-S13-001_inventory_acceptance.md) 4.1 (cập nhật tại chỗ từ 4.0). DES-UI 0.5 **ghi đè** đánh giá PASS của TR 3.1 / REV-S13-002 1.0 về trải nghiệm (không đổi scope/AC/contract). Ảnh TR 3.1 là ảnh thật/đúng route nhưng **vô hiệu làm bằng chứng** (assert URL dùng `includes()` lỏng + bỏ qua badge gập dòng/khoảng trống). Không tự đánh Pass khi chưa chạy browser.
>
> **Bản 3.1 (chuẩn bị TR 4.1):** tách dataset sticky khỏi FL-06 (§1.3), chỉ áp tiêu chí `>=40px` cho mobile (§3 dòng 7), yêu cầu vùng cuộn mobile `clientHeight >= 120px` và resize 720 vẫn `>0` (§3 dòng 1–3), pageThrough toàn bộ dòng kiểm kê (§3/§5 FL-06) và chờ mobile tap ổn định mà **không tự ép Pass** (§5 FL-01/02/03/08). Chưa có kết quả chạy mới; mọi luồng vẫn `Not Run` ở bản 4.1 cho tới khi Dev xong BUG-373..377 và QA chạy lại.

## 1. Baseline, môi trường và dữ liệu thật

- **Baseline:** branch `feat/sprint-13-plugin-inventory`, HEAD **`f5bbe582`** + working tree rework 2 (Developer sửa code song song; QA **không commit/push**, không đụng file code). Backend runtime `:8088` (`/q/health` = 200); web dev `:4200`; PostgreSQL 16 thật — QA DB `openerp_qa_s13`, test DB `openerp_test_s13`; Redis thật `localhost:6379`. **Không H2/mock DB/mock API.**
- **Tài khoản/tenant QA:** tenant `42b58388-17a7-4258-8f57-e36d98477c09`; user QA `qa-s13-inventory@example.com` (`TENANT_ADMIN`); fixture user thứ hai cho SoD `qa-s13-checker@example.com` (tạo bằng SQL **chỉ bảng user fixture**, không phải dữ liệu nghiệp vụ; đăng nhập thật 200).
- **Chiến lược seed nghiệp vụ (chỉ qua API/UI, không insert trực tiếp bảng nghiệp vụ):**
  1. `node scripts/qa/inventory-rework2-seed.mjs phase1`: `KHO-BD`, `KHO-CT`; SKU `SP-003` (`LOT_EXPIRY`), `SP-004` (`NONE`, `min_qty=1000`).
  2. FL-01 UI: Desktop tạo `KHO-HCM` + `SP-001`; Mobile tạo `KHO-HN` + `SP-002`.
  3. **Phase nghiệp vụ (FL-01..FL-12) — dataset gọn:** `inventory-rework2-seed.mjs phase1/phase2` giữ receipt POSTED cho tồn (`SP-001` 20; `SP-003` `LOT-NEAR` 10 / `LOT-FAR` 10; `SP-004` 5), receipt `READY_TO_RECEIVE` cho FL-03, issue DRAFT cho FL-04, transfer `TWO_STEP` cho FL-05, stocktake blind DRAFT do checker B tạo + phiên SoD do QA tạo cho FL-06, audit `PUT`/`PATCH` kho + SKU, reservation create/release. **KHO-HCM phải có ≤20 dòng tồn** để phiên kiểm kê FL-06 không bị phình (BUG-375). Script có guard `BUSINESS_DATASET_GUARD`: nếu KHO-HCM đang có nhiều hơn 20 dòng (ví dụ 38 dòng từ bulkseed ad-hoc `PN-QA-VIS-SEED-01..32` của TR 4.0) thì **abort** — cần reset QA DB / gỡ các receipt cũ bằng bước DB được PM duyệt (ngoài write scope QA), không seed chồng lên tenant bẩn. Guard ghi `.tmp/s13-rework2-seed.log`.
  4. **Phase sticky riêng (FL-13) — tách hẳn khỏi FL-06:** `inventory-rework2-seed.mjs sticky` tạo warehouse `KHO-VIS` + SKU `SP-VIS` (`LOT_EXPIRY`) riêng, post **32 receipt thật** `PN-VIS-SEED-01..32` với lot `LOT-VIS-01..32` → **≥30 dòng tồn trên đúng SKU/kho riêng**, chỉ dùng để đo sticky (DES-UI §11.2). Vì các dòng này nằm ở `KHO-VIS` (không phải `KHO-HCM`), chúng **không làm đổi dòng kiểm kê đang test**; script log số dòng KHO-VIS/KHO-HCM trước–sau và abort nếu có rò rỉ (`STICKY_DATASET_LEAK`) hoặc KHO-HCM vượt 20. Chi tiết tại `.tmp/s13-rework2-sticky-seed.log` + `state.stickyDataset` trong `.tmp/s13-rework2-seed-state.json`. Browser FL-13 đọc `stickyDataset.warehouseId` và mở `/stock?size=100&warehouse_id=KHO-VIS`; thiếu state → step Fail, không tự đo trên dataset nghiệp vụ.
  5. FL-12/FL-13: API contract + số đo thị giác; đọc `inventory_lineage`/ledger read-only qua SQL để đối chiếu. Thứ tự chạy: `phase1` → FL-01 UI → `phase2` → `sticky` → FL-02..FL-13.
- **Script QA mới (rework2, không ghi đè rework 1):** `scripts/qa/inventory-rework2-seed.mjs` (`phase1`/`phase2`/`sticky`), `inventory-rework2-browser.mjs`, `inventory-rework2-api-check.mjs`, `inventory-rework2-static-check.mjs`, `inventory-rework2-build-tr.mjs`. State/log/json: `.tmp/s13-rework2-*` (có `s13-rework2-sticky-seed.log` cho dataset tách và `s13-rework2-mobile-click.log` cho call log tap mobile); ảnh: `08_testing/evidence/rework2-2026-12-16/`. Mọi script đã qua `node --check` ở bước chuẩn bị 3.1.
- **Frontend test:** Playwright (`e2e/node_modules/playwright`), selector `#id` theo DES-UI 0.5 §7; Dual-Mode Desktop `1440×1000` và Mobile emulation `390×844` (isMobile/hasTouch); mỗi bước assert DOM/URL/text/API + chụp **full-viewport**; 0 raw key, 0 emoji, 0 `console.error`, `scrollWidth <= innerWidth`, touch **plugin-owned** `>=40px` mobile, F5/Back/Forward.

## 2. Route đúng số nhiều & assertion (bắt buộc)

| Route Deep-link | Màn hình | Prefix stable ID |
| :--- | :--- | :--- |
| `/apps/inventory/warehouses` | Kho & Zone/Rack/Bin | `inventory-warehouse-*` |
| `/apps/inventory/skus` | SKU & Multi-UoM | `inventory-sku-*` |
| `/apps/inventory/stock` | Tồn 5 chỉ số | `inventory-stock-*` |
| `/apps/inventory/receipts` | Nhập kho | `inventory-receipt-*` |
| `/apps/inventory/issues` | Xuất kho / picking (`?strategy=FEFO\|FIFO\|SERIAL`) | `inventory-issue-*` |
| `/apps/inventory/transfers` | Chuyển kho | `inventory-transfer-*` |
| `/apps/inventory/stocktakes` | Kiểm kê | `inventory-stocktake-*` |
| `/apps/inventory/stock-card` | Thẻ kho | `inventory-stock-card-*` |
| `/apps/inventory/reports` | Báo cáo XNT/Aging | `inventory-report-*` |
| `/apps/inventory/period-locks` | Khóa kỳ | `inventory-period-*` |

- **Cấm** dùng `/warehouse` (số ít): `screenFromUrl()` rơi về `/stock` (BUG-370). Ảnh chẩn đoán `inventory-warehouse-{desktop,mobile}.png` bị **loại** khỏi baseline.
- **Assertion URL:** tách pathname, lấy segment đầu sau `/apps/inventory/`, so sánh **đúng segment** (`=== 'warehouses'`). **Cấm** `url.includes('warehouse')` lỏng (khớp nhầm `/warehouses` → false Pass). Deep-link/F5/Back/Forward phải khôi phục đúng màn.

## 3. Tiêu chí nhìn thấy được phải có số đo (DES-UI 0.5 §11/§12.2)

| # | Tiêu chí | Số đo / cách chạy | Kết quả chấp nhận |
| :-- | :--- | :--- | :--- |
| 1 | Bảng/footer phủ vùng nội dung | `.inventory-table-scroll.clientHeight`, `bottomGapPx`, `tableHeightRatioOfViewport`; resize `1440×1000 → 1440×720` (mobile `844 → 720`) | chiều cao vùng bảng đổi theo `flex-1`, không còn ~478px trống; footer dính dưới; **mobile `clientHeight >= 120px`** và sau resize 720 **vẫn `> 0`** (45px/0px của BUG-374 bị từ chối). Expected/actual ghi rõ vào `visual-metrics.json` (`expected`/`actual` theo mode) |
| 2 | Sticky đo bằng **cuộn thật** | `scrollTop` tăng `>=60px` trên `.inventory-table-scroll` (duy nhất), `headDeltaTop`, `footDeltaTop`; ảnh trước/sau cuộn cùng bước | `verdict=sticky-ok` **kèm** `scrolledBy>=60`, `|headDeltaTop|<=1`, `|footDeltaTop|<=1`; từ chối `inconclusive-no-scroll-region` / `header-scrolls-away`. Sticky chỉ Pass khi vùng cuộn có nghĩa (**mobile `clientHeight >= 120px`**) — không chấp nhận verdict `ok` trên vùng 45px |
| 3 | Có dữ liệu để cuộn | `rowCount>=30`, `scrollHeight > clientHeight` (`size=100`) trên **dataset sticky riêng** `/stock?size=100&warehouse_id=KHO-VIS` (`state.stickyDataset`) | không chấp nhận scroll bằng 0; FL-06 dùng dataset nghiệp vụ ≤20 dòng, không trộn dòng sticky |
| 4 | Tab strip mobile | `tabStrip.scrollWidth/clientWidth`, vu tới `#inventory-navbar-tab-period-locks` | không cắt chữ, bấm được tab cuối, `overflowPx=0` |
| 5 | Ô/badge 1 dòng | `wrappedCellCount`, `badgeMultiLineCount`, ellipsis + `title` đầy đủ | `0` ô gập, `0` badge gập dòng, ID cell/badge giữ nguyên |
| 6 | Font & viền | `fontSize` của `th/td/button/input`, `borderRadius` | `th` 12px (không 10px), ô text sans-serif, button 12px cả 2 mode (chỉ hitbox phình trên mobile), góc `0px/rounded-sm` |
| 7 | Safe-area & touch | `safeArea.cssRuleMentions`, `paddingBottom`, `touchTargets.under40Count/untaggedCount` trong `#inventory-root` | rule `env(safe-area-inset-bottom,0px)` hiện diện (khi inset=0 ghi rõ); plugin-owned `>=40px` & có `#id` ổn định **CHỈ mobile**; **desktop bỏ assertion `under40Count`, ghi `N/A — high-density 36px có chủ đích`** (BUG-377 §4, DES-UI §12.2 #3); Core 28×28 = C1, N/A |
| 8 | FEFO/FIFO i18n + strategy URL | `strategySelect.optionLabels/rawAsciiLabels`; đổi strategy → URL `?strategy=` → F5/Back/Forward | nhãn tiếng Việt có dấu, **0 raw ASCII**; URL giữ giá trị sau F5/Back/Forward |
| 9 | Stable ID | `stableIds.unknownIndexIds/duplicateIds` | không `unknown-<index>`, không ID trùng, giữ toàn bộ ID §7 |
| 10 | i18n / console | `text.rawKeys/emoji`, `errors[]` | `0 raw key`, `0 emoji`, `0 console.error`, tiếng Việt có dấu |
| 11 | Kiểm kê đủ dòng (FL-06) | `GET /stocktakes/{id}/lines?size=200` **pageThrough mọi trang**, so `counted_qty` toàn bộ | số dòng API = số ô đã nhập = số `counted_qty` khớp; không đánh Pass khi chỉ 20 dòng đầu; blind vẫn ẩn `system_qty` ở mọi dòng (BUG-375) |
| 12 | Tap mobile ổn định (FL-01/02/03/08) | `waitTapReady` (scrollIntoView + hit-test không bị overlay chặn) trước khi bấm row-menu/nút drawer; `.tmp/s13-rework2-mobile-click.log` | chờ DOM ổn định rồi chạm thường (không `force`); nếu vẫn bị chặn → **Fail kèm call log**, không tự ép Pass (BUG-373/376) |

Số đo ghi `.tmp/s13-rework2-visual-metrics.json` (luồng **FL-13**, chạy `inventory-rework2-browser.mjs one fl13` hoặc `flows`). Các grep tĩnh (`static-check.log`) chỉ là kiểm chứng **bổ trợ**, không thay ảnh/số đo.

## 4. Phạm vi kiểm chứng P0 / P1 / Carry-over

| Mức | Nội dung | Cách kiểm | Kết quả ghi trong TR 4.0 |
| :--- | :--- | :--- | :--- |
| **P0 backend** | AC-01..15, AC-17 (API), AC-20 (backend), AC-21 (SoD+audit) | `mvn -f plugins/pom.xml -pl inventory test` + `inventory-rework2-api-check.mjs` trên PG/Redis thật; **contract không đổi** | Pass/Fail theo log thật; không H2/mock |
| **P0 UI rework 2** | AC-18/19/20 (trọng tâm) + AC-03/04/05/08/10/11/13/15/21: bố cục/sticky/mobile/typography/drawer/route/i18n + 12 luồng FL-01..12 | Playwright Dual-Mode, route số nhiều, ảnh từng bước + FL-13 metrics; dataset tách (§1.3–1.4), tap mobile chờ ổn định (§3 #12) | Not Run → Pass/Fail sau khi Dev xong BUG-373..377; defect ghi TR |
| **P1 — KHÔNG code** | AC-16 notification, AC-17 workflow callback, AC-21 workflow DOA, AC-22 form động, AC-23 document-template | Đối chiếu phạm vi | `Not Run` kèm owner/đích backlog |
| **UI To Do / carry-over** | Mobile Ionic `inventory-m-*`, export binary thật, cột Giá vốn UI, reservation UI, `view` grouping, scheduler wired, audit writer VOUCHER/STOCKTAKE/PERIOD, Core `warehouse_ids` | Đối chiếu handoff/code/API | `Not Run`/limitation, không Pass |
| **Dependency C1 (ngoài write scope plugin)** | sidebar 218px, nút thu gọn 28×28, `viewport-fit=cover` khi nhúng Core, icon/count/underline `app-tab-strip`, stat-card, hook padding `app-drawer` | Ghi nhận quá trình đo | Pending/Blocker cho PM; không tính Done cho inventory |

## 5. Luồng end-to-end, số bước, ảnh và trạng thái rework 2

Mỗi luồng chạy thật cả Desktop và Mobile; mỗi bước có actual/expected/kết quả và ảnh full-viewport trong TR 4.0. **Cột "Trạng thái rework 2" là `Not Run` cho đến khi chạy lại sau khi Dev sửa xong** — không kế thừa Pass của TR 3.1.

| Flow | Luồng | AC chính | Trạng thái rework 2 |
| :--- | :--- | :--- | :--- |
| FL-01 | Master data: Kho + SKU (tạo, lọc, sort, cột, context menu, drawer, F5/Back/Forward) — route `/warehouses`, `/skus` | AC-03, AC-18, AC-19 | Not Run |
| FL-02 | Tồn 5 chỉ số, tabs, lọc below_min/near_expiry/q, phân trang, context menu, audit drawer | AC-04, AC-18, AC-19, AC-21 | Not Run |
| FL-03 | Nhập kho: enrichment, lọc/sort, drawer lines, thực nhận một phần + backorder | AC-05, AC-18, AC-19 | Not Run |
| FL-04 | Xuất kho: `/issues/{id}/lines`, FEFO/FIFO (`labelKey`), nhặt hàng, actual_qty, ghi sổ; strategy → URL | AC-08, AC-18, AC-19 | Not Run |
| FL-05 | Chuyển kho 2 bước: cột mã kho, dispatch `IN_TRANSIT`, receive `POSTED` | AC-10, AC-18, AC-19 | Not Run |
| FL-06 | Kiểm kê: blind count, lưu đếm, review, approve, SoD 403 — **dataset nghiệp vụ ≤20 dòng; pageThrough `size=200` mọi dòng, so `counted_qty` toàn bộ, giữ invariant blind** | AC-11, AC-21, AC-18, AC-19 | Not Run |
| FL-07 | Khóa/mở kỳ: tạo kỳ, badge, thiếu/sai checker, SoD, checker hợp lệ | AC-13, AC-21, AC-18, AC-19 | Not Run |
| FL-08 | Thẻ kho: URL filter, đối chiếu tồn, lọc/sort/F5, context menu | AC-15, AC-18, AC-19 | Not Run |
| FL-09 | Báo cáo XNT + aging + export param; error strip i18n chỉ khi có lỗi | AC-15, AC-18, AC-19 | Not Run |
| FL-10 | Audit & lineage: 3 tab, timeline thật, F5 auditTab, empty state | AC-21, AC-18, AC-19 | Not Run |
| FL-11 | Dual-Mode consistency 10 màn route số nhiều: 0 overflow/raw key/emoji, nav 10 tab, touch >=40px | AC-18, AC-19, AC-20 | Not Run |
| FL-12 | Backend/API thuần + ảnh UI dữ liệu thật (contract không đổi) | AC-01, AC-02, AC-04, AC-14, AC-15, AC-17, AC-21 | **Backend/API đã chạy ở bước chuẩn bị (xem §7); browser sau** |
| **FL-13 (mới)** | **Đo bố cục/sticky thật/resize/tab/wrapped/font/safe-area/touch/strategy-url — chỉ trên dataset sticky KHO-VIS/SP-VIS; touch `>=40px` mobile-only, desktop `N/A`; mobile scroll `>=120px` & resize 720 `>0`** | AC-18, AC-19, AC-20 | Not Run |

## 6. Ảnh đối chứng (bắt buộc, TASK-665)

Thư mục `08_testing/evidence/rework2-2026-12-16/`, kèm `image-manifest.json` (nguồn, viewport **thật** đọc từ PNG IHDR, live/historical):

| Loại | File | Nhãn trong TR |
| :--- | :--- | :--- |
| Baseline route đúng số nhiều | `baseline-inventory-stock-{desktop,mobile}.png`, `baseline-inventory-warehouses-real-{desktop,mobile}.png` | Live capture HEAD `f5bbe582`, **trước sửa**, dùng đối chiếu trước/sau |
| Ảnh TR 3.1 (lịch sử) | `historical-tr31-danh-muc-kho-desktop.png` | Ảnh thật/đúng viewport nhưng **vô hiệu làm bằng chứng** |
| Sprint chuẩn S05/S07/S12 | `reference-s05-catalog-{desktop,mobile}.png`, `reference-s07-employee-{desktop,mobile}.png`, `reference-s12-office-{desktop,mobile}.png` | **Historical, KHÔNG phải runtime hiện tại** (plugin không cài trong tenant QA) |
| Bị loại | `inventory-warehouse-{desktop,mobile}.png` (trong `evidence/diagnosis-2026-12-16/`) | Sai route số ít → fallback `/stock` (BUG-370) |

Khi chạy browser, QA chụp thêm `after-*` cùng route + viewport và nhúng **toàn bộ** ảnh vào TR 4.0 kèm caption route/viewport/timestamp/nguồn. Không chụp ảnh chức năng rời rạc; không ảnh giả.

## 7. Kiểm chứng bổ trợ đã chạy ở bước chuẩn bị (2026-12-16)

| Hạng mục | Lệnh | Kết quả thật | Log |
| :--- | :--- | :--- | :--- |
| Backend JUnit/RestAssured PG/Redis thật | `mvn -f plugins/pom.xml -pl inventory test` | **25 tests, 0 failures, 0 errors, BUILD SUCCESS** | `.tmp/s13-rework2-backend-test.log` |
| API contract (không đổi) | `node scripts/qa/inventory-rework2-api-check.mjs` | **46 PASS / 0 FAIL**; 4 envelope, issue lines + fake 404, pagination/pageThrough `audit 16/16`, enrichment, unlock 5 ca, export CSV, lineage/ledger `501=501`, audit writer PATCH SKU +2, `q` 6→2 | `.tmp/s13-rework2-api-check.log/json` |

> Hai lệnh trên **chứng minh backend/contract ổn**, không thay thế browser QA. Trạng thái UI rework 2 vẫn `Not Run` cho đến khi Dev xong code và QA chạy FL-01..FL-13. Không có blocker từ backend/API ở thời điểm chuẩn bị.

### 7.1 Kế hoạch chạy TR 4.1 (sau khi Developer xong BUG-373..377)

Bản 3.1 **chỉ chuẩn bị script/dataset**; không chạy browser, không sửa TR, không commit/push. Trình tự khi nhận gói QA riêng:

1. **Tiền điều kiện Dev:** BUG-373 (row-menu mobile), BUG-374 (vùng cuộn mobile), BUG-375 (pageThrough dòng kiểm kê), BUG-376 (nút drawer mobile), BUG-377 (ID/font mobile) ở trạng thái Fixed/Verification; baseline mới ghi rõ commit/working tree + md5 bundle. Kiểm `/q/health`=200, web `:4200`=200, PG/Redis thật.
2. **Dọn dataset:** reset QA DB hoặc gỡ (bước DB được PM duyệt) 32 receipt ad-hoc `PN-QA-VIS-SEED-01..32` của TR 4.0 để KHO-HCM có ≤20 dòng tồn; nếu guard `BUSINESS_DATASET_GUARD_FAIL` vẫn bắn thì **dừng**, báo PM — không seed chồng.
3. **Seed tách:** `node scripts/qa/inventory-rework2-seed.mjs phase1` → FL-01 UI → `... phase2` (kiểm log guard) → `... sticky` (kiểm `KHO-VIS >=30` dòng, KHO-HCM không đổi, `state.stickyDataset` có `warehouseId`). `node --check` lại cả 5 script trước khi chạy.
4. **Chạy browser:** `...browser.mjs fl01`, rồi `...browser.mjs one fl06`, `...browser.mjs one fl13`, cuối cùng `...browser.mjs flows` (hoặc từng luồng). Kiểm `.tmp/s13-rework2-mobile-click.log`: mọi tap có `ok=true` mới được tính Pass; tap `timedOut=true` mà step vẫn Fail thì giữ Fail. `visual-metrics.json` phải có `expected`/`actual` và `touchCriterion.desktop.result = N/A — high-density 36px có chủ đích`.
5. **Cập nhật TR:** gói QA riêng cập nhật **cùng file** `01_TR-S13-001_inventory_acceptance.md` tại chỗ `4.0 → 4.1`, giữ mọi lần Fail cũ trong lịch sử, nhúng toàn bộ ảnh full-viewport mới, ghi bug còn mở; **không tạo TR thứ hai**. Verdict do kết quả thật quyết; QA không ký thay PM/khách hàng. Gate: 0 Critical/High mở mới được phép sign-off.

> Lưu ý cho gói TR: `inventory-rework2-build-tr.mjs` hiện vẫn ghi "sticky chỉ Pass khi `sticky-ok` kèm `scrolledBy>=60`" — cần chỉnh thêm điều kiện `clientHeight>=120` (mobile) + touch mobile-only khi sinh bản 4.1. Gói chuẩn bị này **không sửa** build-tr/TR.

## 8. Ma trận AC → flow → bằng chứng

| AC | Flow liên quan | Kỳ vọng chính |
| :--- | :--- | :--- |
| AC-01..02 | FL-12, backend | Tenant isolation, 4 envelope, 25 entity registry, 0 REST liên plugin |
| AC-03 | FL-01, backend G2 | Kho/SKU/UoM, 3 tracking mode; drawer chi tiết read-only |
| AC-04 | FL-02, FL-12, backend G3 | 5 chỉ số, `available=on_hand-reserved`, ledger sum; view grouping Not Run |
| AC-05 | FL-03, backend G4 | Nhập kho, QC, backorder |
| AC-06..07 | Backend suite | Concurrency 10→1, release/cancel trả available; scheduler wired Not Run |
| AC-08..09 | FL-04, backend | FEFO/FIFO/serial, chặn âm kho; `labelKey` + strategy URL (FL-13) |
| AC-10 | FL-05, backend | Chuyển 2 bước, in-transit bảo toàn |
| AC-11 | FL-06, backend | Blind count ẩn system, gain/loss; SoD approve |
| AC-12..13 | Backend, FL-07, API check | Ledger bất biến, đảo phiếu, khóa/mở kỳ + SoD |
| AC-14 | Backend, FL-12 | AVCO, che `unit_cost`/`stock_value` |
| AC-15 | FL-08, FL-09, FL-12, API check | Thẻ kho, XNT đối chiếu, export CSV; export binary UI Not Run |
| AC-16 | — | P1 Not Run |
| AC-17 | API check, backend contract; workflow callback Not Run | 4 khuôn mẫu, DTO, ResponseKey |
| **AC-18** | **FL-01..FL-13 (trọng tâm FL-13)** | **Sticky đo thật, ẩn/hiện/đổi cột, phân trang, URL/F5/Back/Forward, bố cục phủ viewport** |
| **AC-19** | **FL-01/04/08/10/11/13, static check** | **Anti-Modal, route số nhiều + đúng segment, FEFO/FIFO `labelKey`, 100% i18n vi/en, 0 emoji** |
| **AC-20** | **Backend suite, FL-11, FL-12, FL-13** | **25 test PG/Redis thật; Dual-Mode + ảnh + số đo; 0 console.error** |
| AC-21 | FL-06, FL-07, FL-10, API check, backend | SoD 403; audit 3 tab + pageThrough; PATCH SKU status có audit |
| AC-22 | — | P1 Not Run |
| AC-23 | — | P1 Not Run |

## 9. Điều kiện kết quả & sign-off

- **Pass/Fail/Blocked/Not Run:** Pass chỉ khi có baseline + lệnh/step thật + actual khớp expected + log/ảnh/số đo; Fail khi actual khác expected (ghi bug riêng `07_items/BUG-<n>_*.md`); Blocked khi môi trường chặn; Not Run khi chưa/chắc chắn không thực thi (P1/To Do) kèm owner.
- **Canonical TR:** mọi lần chạy/retest cập nhật duy nhất `01_TR-S13-001_inventory_acceptance.md` **tại chỗ**, tăng `4.0 → 4.1` ở gói QA riêng, giữ lịch sử (kể cả các lần Fail 4.0); ảnh/log nhúng trong TR. `inventory-rework2-build-tr.mjs` ghi vào **cùng file**, không tạo report thứ hai. Bản 3.1 này **không chạy QA, không ký TR**.
- **Gate:** QA không tự ký Done/Approved thay PM/khách hàng; không đóng Sprint khi còn `Critical`/`High` mở. Verdict TR 4.0 do kết quả thật quyết, không điền sẵn Pass.

## 10. Lịch sử phiên bản

| Version | Ngày | Owner | Thay đổi |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-15 | `sdlc-qa` | Kế hoạch ban đầu cho HEAD `77064168`, scope/luồng sơ bộ; đối chiếu TR 1.0/2.x. |
| 2.0 | 2026-12-16 | `sdlc-qa` | Rework 2026-12-15/16: baseline `d3cf416e`, 12 flow Dual-Mode 196 ảnh, TR 3.1 Pass; API contract BUG-352..355. |
| **3.0** | **2026-12-16** | **`sdlc-qa`** | **Rework 2 theo DES-UI 0.5 §11–§12 / TASK-665: baseline `f5bbe582`; route số nhiều + assertion đúng segment; luồng FL-13 đo bố cục/sticky thật/resize/tab/wrapped/font/safe-area/touch/strategy-url; ảnh đối chứng `baseline-*` (live) / `reference-*` S05/S07/S12 (historical) + manifest, ảnh `/warehouse` số ít bị loại; script `inventory-rework2-*`; backend 25/0/0 + API 46 PASS/0 FAIL chạy ở bước chuẩn bị; UI rework 2 `Not Run` chờ Dev xong.** |
| **3.1** | **2026-12-16** | **`sdlc-qa`** | **Chuẩn bị TR 4.1 (không chạy QA/không ký TR): tách dataset — `phase2` giữ KHO-HCM ≤20 dòng cho FL-06, `sticky` mới tạo ≥30 dòng trên KHO-VIS/SP-VIS riêng cho FL-13 (guard chặn rò rỉ/bẩn); FL-06 pageThrough `size=200` so `counted_qty` toàn bộ + giữ blind; FL-13 bỏ assertion `touchUnder40` desktop (N/A), mobile yêu cầu vùng cuộn `>=120px`, resize 720 `>0`, sticky `scrollTop>=60` kèm vùng cuộn có nghĩa; FL-01/02/03/08 mobile tap chờ DOM/hit-test nhưng không ép Pass (call log `.tmp/s13-rework2-mobile-click.log`); `navTab` voucher dùng `size=200`; bổ sung §7.1 kế hoạch chạy TR 4.1. `node --check` cả 2 script đạt.** |
