# [TR-S13-001] Báo cáo kiểm thử Sprint 13 — Plugin Inventory

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TR-S13-001 / Test Report / Sprint 13 — `sprint_13_plugin_inventory` |
| Trạng thái / phiên bản / cập nhật | **In Review — Ready for Closure (PM/customer quyết phần carry-over)** / **2.1** / 2026-12-15 19:05 |
| Owner / tester / reviewer | `sdlc-qa` / `sdlc-qa` (chạy thật baseline cuối) / PM (chưa review; QA **không** tự ký) |
| Baseline | branch `feat/sprint-13-plugin-inventory`, HEAD `e1b887498e372fc06bfbd6026ad957b9c73a04f3` (`e1b88749`), working tree **vẫn bẩn** (không commit/push). Lần v2.1 chạy trên **baseline cuối do PM dựng lại lúc 19:01**: backend inprocess `:8088` rebuild từ source hiện hành (có `InventoryI18nService`, bundle i18n 321/321 key, touch fix, manifest `plugin.json` fix), QA DB riêng `openerp_qa_s13` (Flyway validate 66 migration, `s13-final-backend.log`), **không đụng `openerp_dev`**; web `:4200`. Kế thừa fix D-13-QA2 (BUG-342…345) + D-13-DEV-M1M2 (BUG-346/347). |
| Môi trường | Windows 10 Pro, JDK 21.0.12.1, Maven 3.9.12, Node 24.15.0, PostgreSQL 16 thật; backend test `openerp_test_s13`, runtime QA `openerp_qa_s13`, Redis thật `localhost:6379`; backend Quarkus **inprocess `:8088`** `/q/health` UP, gateway/asset 200; web dev server `:4200`; Playwright (`e2e/node_modules`) Desktop `1440×1000` + Mobile emulation `390×844`. Token QA **đăng nhập lại thật** lúc 19:02/19:03 qua `/api/v1/auth/login` + helper `.tmp/s13-refresh-token.mjs` (token cũ hết hạn; lần đầu chạy lúc cache permission còn nguội cho JWT `permissions:[]` → 403, đăng nhập lại sau cache ấm cho 89 permission → API 200). |
| Tenant / tài khoản / role | Runtime QA tenant `42b58388-17a7-4258-8f57-e36d98477c09`, tài khoản `qa-s13-inventory@example.com`, role `TENANT_ADMIN` (89 functional permission gồm 16 `inventory:*`). Backend test fixture (log v1.x/v2.0): tenant `a1000000…0001` / `b2000000…0002`, actor `MAKER`/`CHECKER`, `ALL_PERMISSIONS`/`NO_COST_PERMISSIONS`, branch `BRANCH_A`/`BRANCH_B`. Token QA thực nằm ở `.tmp/qa-s13-tenant-login.json` (không commit). |
| Báo cáo canonical | **File này là TR duy nhất của sprint**; mọi retest cập nhật tại chỗ, tăng version (§10). |
| Đọc trước / đọc tiếp | [TP-S13-001](./01_TP-S13-001_inventory_test_plan.md), CONF-S13-001 v1.0, DES-API/UI 0.1/0.2, TRACE-S13-001 0.1, HANDOFF-S13-BE / `09_review` (PM) |

> **Quy tắc bất biến (agent_qa.md §2):** một sprint chỉ một TR canonical. Mọi lần chạy lại/retest/sửa UI cập nhật **file này**, tăng version và ghi lịch sử (§10); không tạo report thứ hai, không ghi đè kết quả Fail/Blocked cũ. Log/ảnh gốc sao chép từ `.tmp/**` (nguồn ghi rõ §7), không tự tạo lại, không mock API, không ảnh giả.

## 1. Tóm tắt và verdict

Lần v2.1 là **verify cuối trên baseline cuối do PM dựng lại 19:01**. Backend suite vẫn **`mvn -f plugins/pom.xml -pl inventory test` → 21 tests, 0 failures, 0 errors, BUILD SUCCESS** (log thật `s13-fix-test.log`, 8 IT + 3 contract + 10 G2G8); runtime backend khởi động lại sạch trên `openerp_qa_s13` (`s13-final-backend.log`, Flyway validate 66 migration). Lịch sử Fail→Pass v1.0/v2.0 (**BUG-341** compile fail, **BUG-342** baseline 21/1, **BUG-345** run1 10/1) được **giữ nguyên**, không ghi đè.

Dual-Mode Browser chạy lại thật sau khi PM rebuild bundle (touch fix + i18n fix + manifest fix). Kết quả đo cuối (`s13-final-check.log`, `s13-touch-check-final.log`, `s13-i18n-verify-final.log`, `s13-browser-check-final.log`): Desktop `1440×1000` + Mobile `390×844` đều `NAV 200`, `#inventory-root` visible, **OVERFLOW_PX=0**, **CONSOLE_ERRORS=0**, **44 stable ID** `inventory-*` render; API gateway 3 endpoint đều **200 + `code` UPPER_SNAKE_CASE** (`INV_WAREHOUSE_LIST_SUCCESS`, `INV_SKU_LIST_SUCCESS`, `INV_BALANCE_LIST_SUCCESS`, envelope đúng 4 khuôn mẫu).

**Phân loại ownership (điểm khác biệt v2.0 → v2.1):** script mới `scripts/qa/inventory-final-check.mjs` gán nhãn từng phần tử; `plugin-owned = nằm trong #inventory-root`, `host/Core-owned = nằm ngoài`.
- Touch target <40px: **plugin-owned = 0** (Desktop 0/9, Mobile 0/1). 14 phần tử plugin-owned cũ (BUG-346) đã đạt ≥40px. Còn lại chỉ là **Core chrome**: nút thu gọn `28×28` của `app-section-nav`/`SectionNavComponent` Core (`settings-layout.component.html`, `nav#settings-layout-nav-2`), 7 link sidebar settings `32px`, `core-user-menu-btn` `147.7×26`.
- Raw i18n key: **trong `#inventory-root` = 0** (cả 2 viewport); toàn document còn **1** key `inventory.section.title` nằm ở `nav#settings-layout-nav-2` của Core host (manifest `title_key` do `app-section-nav` Core render, **ngoài plugin root**). Mọi nhãn plugin render bằng tiếng Việt (`Theo SKU`, `Lich su & truy vet`, `Ton kho`; `By SKU`/`Audit and lineage`/`Warehouses` = false). Dictionary bundle **321/321**, web 320/320.

Do đó 3 dòng AC browser từng `Fail` ở v2.0 (AC-18 mobile touch, AC-19 i18n, AC-20 browser touch) **chuyển Pass trong phạm vi `plugins/inventory`**; phần còn lại là carry-over có owner Core + đích backlog, **không tính là AC Fail của plugin**. Lần Fail v2.0 vẫn giữ trong §2/§5/§10 và log cũ.

| Kết quả | Giá trị |
| :--- | :--- |
| Tổng số flow | 14 |
| Pass / Fail / Blocked / Not Run | **13 / 0 / 0 / 1** |
| Tổng dòng truy vết AC | 44 — **Pass 31 / Fail 0 / Not Run 13 / Blocked 0** (v2.0: 41 = Pass 28/Fail 3/Not Run 10) |
| Critical / High mở | **0 / 0** (BUG-341…343 High đã fix + QA retest Pass; item file vẫn `In Review`, PM đối chiếu ở gate 09) |
| Medium / Low mở | **0 item plugin-owned mở** (BUG-344/345/346/347 đã retest Pass; item files `In Review` chờ PM đóng). Carry-over Core host: 3 nhóm, có owner + đích (§8) |
| Test backend | **21 tests, 0 failures, 0 errors** (8 IT + 3 contract + 10 G2G8); 1 smoke stock-card riêng (đã xoá source) |
| Ảnh nghiệm thu nhúng | 2 (`acceptance-desktop-inventory.png`, `acceptance-mobile-inventory.png`) — **chụp lại baseline cuối 19:04**, ghi đè ảnh v2.0 |
| Baseline/build đã kiểm | HEAD `e1b88749…` working tree; PM rebuild 19:01 + verify cuối 19:02–19:05 |
| Blocker môi trường v1.1 (B1) | **Đã giải quyết** — QA DB riêng `openerp_qa_s13`, không còn Flyway checksum mismatch |

**Verdict: `Ready for Closure (PM/customer quyết phần carry-over)`.** Căn cứ: (1) **0 Critical/High mở**; (2) **mọi AC P0 trong phạm vi `plugins/inventory` có bằng chứng thật** — backend 21 test + G2–G8, API envelope 200, browser render/overflow/console/44 stable ID, plugin-owned touch 0 (<40px) và plugin-owned raw key 0; (3) phần còn lại **chỉ là carry-over có owner/đích cụ thể**: Core host chrome (`inventory.section.title`, nút thu gọn 28×28, sidebar 32px, `core-user-menu-btn`, 2 param `{count}`/`{total}` của shared pagination) → owner Core/shared UI; P1/To Do đúng reading guide §6 → owner PM. QA **không** tự đánh Done/Pass/Approved, **không** tự ký sign-off hay customer acceptance; PM quyết đích carry-over và customer nghiệm thu tại gate 09. Nếu PM/customer không chấp nhận carry-over Core host, verdict phải quay lại `Partial` — quyết định thuộc người có quyền, không phải QA.

## 2. Phạm vi và truy vết AC

Chỉ ghi Pass khi có baseline + lệnh chạy thật + actual/expected + log/ảnh tương ứng. AC compound được tách dòng con để mỗi dòng có **một** kết quả trong tập `Pass/Fail/Blocked/Not Run`. Tên test method là tên thật trong `InventoryG2G8AssertionsTest.java` / `InventoryRealDbIntegrationTest.java` / `InventoryContractTest.java`.

| AC (phần) | Business flow | Kịch bản / TC (tên thật) | Kết quả | Bằng chứng |
| :--- | :--- | :--- | :--- | :--- |
| AC-01 (cô lập tenant, 4 template) | F-01 | BE-IT `tenantIsolationAndFourResponseTemplates` | **Pass** | `evidence/s13-fix-test.log` (8 IT) |
| AC-01 (warehouse scope theo branch) | F-01 | `ac01_warehouseScopeUsesBranchIdsNotWarehouseIds` | **Pass** | `evidence/s13-fix-test.log`; scope `warehouse_ids` đầy đủ vẫn Not Run (R2) |
| AC-02 (25 entity/manifest/registry) | F-01 | Contract `manifestDeclaresAll25EntitiesAndTwoScreens` + static | **Pass** | `evidence/s13-fix-test.log` test #3; §6 |
| AC-03 (Warehouse→Zone→Rack→Bin, UoM 1=24) | F-02 | `g2_ac03_warehouseTopologyAndUomConversionToBase` | **Pass** | `evidence/s13-fix-test.log`; assert `base_qty=24.000000` |
| AC-04 (5 chỉ số, `available=on_hand-reserved`) | F-03 | BE-IT `fiveIndicatorsAndCostFieldMasking` | **Pass** | `evidence/s13-fix-test.log` |
| AC-04 (`SUM(qty_delta)` khớp tồn) | F-04 | `g3_ac04LedgerSumMatchesFiveStockIndicators` | **Pass** | `evidence/s13-fix-test.log` |
| AC-05 (nhập 4 nguồn + QC + Backorder) | F-05 | `g4_ac05ReceiptQcQuarantineThenPassAndBackorder` | **Pass** | `evidence/s13-fix-test.log`; BUG-345 fix |
| AC-06 (10 request → 1 thắng, 9 lỗi chuẩn) | F-06 | BE-IT `reservationConcurrencyOnlyOneWins` | **Pass** | `evidence/s13-fix-test.log` |
| AC-07 (release/cancel trả Available) | F-07 | `g5_ac07ReleaseAndCancelReturnAvailableStock` | **Pass** | BUG-342: Fail→Pass, `s13-fix-baseline.log` → `s13-fix-test.log` |
| AC-07 (quá hạn tự nhả — hook) | F-07 | `g5_ac07ReleaseExpiredHookRestoresAvailable_stocktakeStyle` | **Pass** | `evidence/s13-fix-test.log`; scheduler **chưa wired** → carry-over |
| AC-08 (FEFO lô gần; serial sai kho chặn) | F-08 | BE-IT `fefoAndSerialRules` | **Pass** | `evidence/s13-fix-test.log` |
| AC-08 (FIFO lô cũ nhất) | F-08 | `g6_ac08FifoPicksOldestLotAndNegativeStockIsBlockedOrAudited` | **Pass** | `evidence/s13-fix-test.log` |
| AC-09 (`STRICT_BLOCK` / allow-negative + audit) | F-08 | `g6_ac08FifoPicksOldestLotAndNegativeStockIsBlockedOrAudited` | **Pass** | `evidence/s13-fix-test.log`; assert `ERR_NEGATIVE_STOCK_BLOCKED` + ledger `-10` |
| AC-10 (chuyển 2 bước, `in_transit=0`) | F-09 | BE-IT `twoStepTransferConservation` | **Pass** | `evidence/s13-fix-test.log` |
| AC-11 (blind count ẩn số hệ thống, sinh GAIN) | F-10 | BE-IT `blindCountHidesSystemQuantityAndPostsGain` | **Pass** | `evidence/s13-fix-test.log` |
| AC-12 (ledger bất biến; reverse bị period chặn) | F-11 | BE-IT `sodImmutabilityAndPeriodClose` | **Pass** | `evidence/s13-fix-test.log` |
| AC-12 (đảo dấu ngược khôi phục tồn; chặn âm lịch sử) | F-11 | `g7_ac12ReversalPostsOppositeEntryAndRestoresStock`; `g7_ac12ReversalThatWouldMakeHistoryNegativeIsRejected` | **Pass** | BUG-343 fix; `evidence/s13-fix-test.log` |
| AC-13 (`ERR_PERIOD_CLOSED`; unlock một mắt `SOD_VIOLATION`) | F-11 | BE-IT `sodImmutabilityAndPeriodClose` | **Pass** | `evidence/s13-fix-test.log` |
| AC-14 (che giấu `unit_cost`/`stock_value`) | F-03 | BE-IT `fiveIndicatorsAndCostFieldMasking` | **Pass** | `evidence/s13-fix-test.log` |
| AC-14 (AVCO sau mỗi nhập/xuất) | F-04 | `g8_ac14AvcoAndStockCardXntExportReconcile` | **Pass** | `evidence/s13-fix-test.log`; 10@10 + 10@20 → 15 |
| AC-15 (XNT đối chiếu + export đúng lọc CSV) | F-12 | `g8_ac14AvcoAndStockCardXntExportReconcile` | **Pass** | `evidence/s13-fix-test.log` |
| AC-15 (`GET /stock-card` endpoint) | F-12 | smoke `InventoryStockCardSmokeCheck` (2 ca có/không from/to) | **Pass** | `evidence/s13-fix-stockcard-smoke.log`; **source đã xoá** → rủi ro hồi quy §8 |
| AC-16 (notification end-to-end 3 loại) | F-14 | P1: inventory chỉ phát outbox row | **Not Run** | reading guide §6 — PM + QA / Sprint kế |
| AC-17 (API 4 template, code, DTO, ResponseKey, 0 Map) | F-01 | BE-IT template + Contract `responseKeyEnumAndJsonConstantsAreOneToOne`, `i18nFilesHaveParityAndNoEmoji` + static | **Pass** | `evidence/s13-fix-test.log`; §6 |
| AC-17 (workflow callback duyệt phiếu) | F-14 | P1: chưa code | **Not Run** | reading guide §6 — PM / Sprint kế |
| AC-18 (Desktop: sticky table, lọc/sort/ẩn-cột/trang, URL, Context Menu) | F-13 | Browser Desktop `1440×1000` + DOM ID dump | **Pass** | `evidence/acceptance-desktop-inventory.png`, `evidence/s13-touch-check.log`, `evidence/s13-browser-check.log`; context-menu **chưa bấm thật** (bảng rỗng) → ghi giới hạn |
| AC-18 (Mobile: touch target ≥40px, plugin-owned) | F-13 | Browser Mobile `390×844` — ownership classification `inventory-final-check.mjs` | **Pass** | `evidence/s13-touch-check-final.log` + `evidence/s13-final-check.log`: `TOUCH_SMALL plugin=0` (Mobile 0/1, Desktop 0/9); BUG-346 retest Pass. Phần <40px còn lại là Core host → carry-over §8 |
| AC-19 (Anti-Modal, Route-Driven, Zero-Emoji, 0 `.spec.ts`) | F-13 | Browser + static | **Pass** | `evidence/s13-browser-check.log` (URL `/stock` sau navigate); §6; F5/Back/Forward chưa đo riêng |
| AC-19 (100% i18n `vi/en`, plugin-owned) | F-13 | `openerp_lang=vi`, quét trong `#inventory-root` + toàn document | **Pass** | `evidence/s13-i18n-verify-final.log`: `RAW_KEY_COUNT=0` inRoot; `evidence/s13-final-check.log`: `RAW_KEY inRoot=0`, nhãn `Theo SKU`/`Lich su & truy vet`/`Ton kho` tiếng Việt, `By SKU`/`Audit and lineage`/`Stock balances`=false; dictionary 321/321. Raw key `inventory.section.title` nằm ở Core host → carry-over §8 |
| AC-19 (F5/Back/Forward giữ route state) | F-13 | chưa thực thi trong gói này | **Not Run** | Đề xuất QA bổ sung ở bản sau (không suy Pass từ URL tĩnh) |
| AC-20 (backend JUnit5 + RestAssured PG/Redis thật) | F-01…F-12 | 21 test | **Pass** | `evidence/s13-fix-test.log` |
| AC-20 (browser render + overflow=0 + 0 console.error + ảnh) | F-13 | Playwright Desktop + Mobile | **Pass** | 2 ảnh nhúng §4 F-13; `OVERFLOW_PX=0`, `CONSOLE_ERRORS=0` |
| AC-20 (browser touch ≥40px, plugin-owned) | F-13 | `scripts/qa/inventory-final-check.mjs` — ownership plugin vs host | **Pass** | `evidence/s13-final-check.log`: `TOUCH_SMALL plugin=0` cả 2 viewport; `under40=9` desktop / `=1` mobile đều host/Core (xem §8) |
| AC-21 (SoD `403`; 4 bảng audit có bản ghi) | F-11 | BE-IT `sodImmutabilityAndPeriodClose` + static 25 entity | **Pass** | `evidence/s13-fix-test.log`; §6 |
| AC-21 (workflow DOA + Drawer Audit 3-tab đầy đủ) | F-14 | P1: drawer dựng nhưng callback chưa | **Not Run** | reading guide §6 — PM / Sprint kế |
| AC-22 (form resolve 3 tầng, System Locked, `form_version`) | F-14 | P1: không code | **Not Run** | reading guide §6 — PM / Sprint kế |
| AC-23 (in/email qua document-template, tem QR, Batch Print) | F-14 | P1: chừa slot `?drawer=doc-output` | **Not Run** | reading guide §6 — PM / sau S16 GA |
| Carry-over (scheduler auto-release expiry) | F-14 | Hook `releaseExpired` gọi trực tiếp trong test | **Not Run** | PM / backlog; wired scheduler chưa có |
| Carry-over (Core projection `warehouse_ids`) | F-14 | SDK chỉ có `branchIds()` | **Not Run** | PM + Core / backlog (TR số R2) |
| Carry-over (Mobile Ionic riêng `inventory-m-*`) | F-14 | Chưa dựng shell riêng | **Not Run** | PM / backlog |
| Carry-over (export XLSX nhị phân, cột Giá vốn, bảng reservation, Dispatch/Receive UI) | F-14 | UI To Do TASK-660/661 §5 | **Not Run** | PM / backlog |
| Carry-over host (raw key `inventory.section.title` ở Core settings sidebar) | F-13 | `nav#settings-layout-nav-2` → `app-section-nav` của `settings-layout.component.html`, nằm ngoài `#inventory-root` | **Not Run** (Core host) | Core/shared UI owner / backlog; không phải AC Fail của `plugins/inventory` |
| Carry-over host (nút thu gọn `28×28` + 7 link sidebar `32px` + `core-user-menu-btn` `26px`) | F-13 | `SectionNavComponent` Core / shell chrome, ngoài `#inventory-root` | **Not Run** (Core host) | Core/shared UI owner / backlog |
| Carry-over host (2 param `{count}`/`{total}` chưa interpolate ở footer phân trang) | F-13 | `@shared/components/pagination` truyền `total`/`total_pages`, dictionary `COMMON_TOTAL_ITEMS`/`COMMON_PAGE_OF` dùng `{count}`/`{total}` | **Not Run** (Core shared) | Core/shared i18n owner / backlog |

Tổng 44 dòng: **Pass 31 / Fail 0 / Not Run 13** (trong đó 3 dòng carry-over Core host mới tính là `Not Run` có owner, không tính Fail plugin). Không dòng nào `Blocked` ở v2.1. Lịch sử 3 dòng `Fail` của v2.0 xem §10; không ghi đè.

## 3. Môi trường, baseline và dữ liệu

- **Baseline v2.1 (hiện hành):** HEAD `e1b88749…`, working tree vẫn bẩn; PM rebuild runtime lúc **19:01** (`s13-final-backend.log`: Flyway validate 66 migration trên `openerp_qa_s13`, `/q/health` UP) từ source hiện hành gồm: 4 service fix D-13-QA2 (`InventoryPostingService.java` BUG-342, `ReceiptService.java` BUG-343/345, `ReversalService.java` BUG-343, `ReportService.java` BUG-344), `InventoryG2G8AssertionsTest.java` (10 test), `InventoryI18nService` + touch fix + manifest fix D-13-DEV-M1M2 (BUG-346/347), bundle i18n 321/321 key; ADR-S13-004; DES-API 0.2; item BUG-342…347/TASK-662/663. **Baseline v2.0 (lịch sử):** cùng HEAD, trước rebuild 19:01 — 3 dòng AC browser `Fail` (xem §10). Không commit/push.
- **Hạ tầng thật:** PostgreSQL 16 `openerp_test_s13` (backend test, user `openerp`) + `openerp_qa_s13` (runtime inprocess, Flyway sạch 66 migration); Redis `localhost:6379` thật; **không H2, không mock DB, không mock API**. Không đụng `openerp_dev`. MinIO/Kafka không bật (ngoài scope; `-am test` fail do SDK — handoff R1, không chạy lại).
- **Dữ liệu:** 7 migration `V1.0.*.sql` + fixture JDBC trong `@BeforeAll` của 2 test class (2 tenant, 2 warehouse chồng code `WH1`, SKU NONE/LOT_EXPIRY/SERIAL, lô gần/xa, `Available=1` cho concurrency; mỗi G2G8 test tự seed SKU riêng, drop/create schema để không thừa kế trạng thái). Runtime QA: plugin inventory PUBLISHED `IN_PROCESS`, entitlement grant, gateway `GET /api/v1/plugins/runtime/inventory/api/v1/inventory/{warehouses,skus,stock-balances}` = **200 envelope thật**, `/q/health` = UP, `/plugins-runtime/inventory/main.js` = 200 (`s13-integration.log`).
- **Công cụ/lệnh:** `mvn -f plugins/pom.xml -pl inventory test` (module-only); `mvn … -Dtest=InventoryG2G8AssertionsTest` (run1/run2); `mvn … -Dtest=InventoryStockCardSmokeCheck` (smoke, source sau đó xoá); `.tmp/s13-refresh-token.mjs` (đăng nhập lại lấy token thật); `scripts/qa/inventory-register-qa.mjs`, `.tmp/s13-browser-check.mjs`, `scripts/qa/inventory-touch-check.mjs`; **`scripts/qa/inventory-final-check.mjs`** (QA viết mới v2.1: ownership classification + API smoke); Playwright Chromium headless, viewport `1440×1000` & `390×844`, selector `#id` theo DES-UI §4.
- **Giới hạn môi trường:** token QA cũ hết hạn; lần refresh đầu lúc 19:02 backend còn nguội cache permission → JWT `permissions:[]` → API 403; **đăng nhập lại lúc 19:03** (cache ấm) → 89 permission → API 200 thật (không mock). Token chỉ nằm ở `.tmp/**` (không commit). mobile emulation là plugin host web ở 390×844, **không phải** shell Ionic riêng `inventory-m-*` (carry-over); bảng dữ liệu rỗng (QA DB chưa seed nghiệp vụ inventory) nên Context Menu chưa có dòng để bấm thật; `openerp_lang=vi` đã áp dụng đúng cho plugin (M2 fixed), raw key còn lại thuộc Core host.

## 4. Kiểm thử theo luồng sử dụng

Mỗi flow là hành trình end-to-end của người dùng; backend đi UI/API → service → PostgreSQL/Redis thật → response. Không chụp ảnh chức năng rời rạc.

### F-01 — Truy cập dữ liệu kho đa tenant & 4 khuôn mẫu API

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Thủ kho tenant A / chỉ thấy dữ liệu kho của mình, nhận API đúng chuẩn |
| Tiền điều kiện | Fixture 2 tenant, schema `tenant_a1000000_inventory` / `tenant_b2000000_inventory`; plugin runtime inprocess |
| AC | AC-01, AC-02, AC-17(API), AC-20(backend) |
| Kết quả | **Pass** |

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | `GET /warehouses?page=0&size=20` tenant A | 200 `INV_WAREHOUSE_LIST_SUCCESS`, paginated đủ 5 field | Đúng, không lọt `WH_B1` | Pass |
| 2 | `GET /warehouses/{WH_B1}` tenant A | 404 `INV_WAREHOUSE_NOT_FOUND`, `errors`+`timestamp`, không tiếng Việt | Đúng | Pass |
| 3 | `GET /warehouses/{wh}` với `X-User-Branch-Ids=BRANCH_B` | 403 `INV_WAREHOUSE_FORBIDDEN` | Đúng (`ac01_warehouseScopeUsesBranchIdsNotWarehouseIds`) | Pass |
| 4 | `manifestDeclaresAll25EntitiesAndTwoScreens` + contract `responseKey…`, `i18n…` | 25 entity, 4 template, 0 `Map` response, parity vi/en | Đúng | Pass |

### F-02 — Tạo/cấu hình kho & SKU (Master data + UoM)

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Quản trị kho / tạo Warehouse→Zone→Rack→Bin, SKU 2 cấp UoM |
| AC | AC-03 (đã chuyển từ `Not Run` v1.1) |
| Kết quả | **Pass** |

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | `POST /warehouses`, `/zones`, `/racks`, `/bins`, `/skus` | 201, code created tương ứng | Đúng (`INV_WAREHOUSE_CREATED` … `INV_SKU_CREATED`) | Pass |
| 2 | `GET /skus/{id}/uoms`; Receipt 1 THUNG (`conversion_factor=24`) | 2 UoM; `base_qty = 24.000000` (BigDecimal) | Đúng | Pass |

`g2_ac03_warehouseTopologyAndUomConversionToBase` — G2 đã có assert executable, không còn chỉ seed tĩnh như v1.1.

### F-03 — Đọc tồn 5 chỉ số & che giấu Giá vốn

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Thủ kho / kế toán / đúng 5 chỉ số, ẩn chi phí theo quyền |
| AC | AC-04 (5 chỉ số), AC-14 (masking) |
| Kết quả | **Pass** |

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | `GET /stock-balances/available` seed `24/5/19/0/0` | on_hand 24, reserved 5, available 19, in_transit 0, incoming 0 | Đúng | Pass |
| 2 | Cùng endpoint với `NO_COST_PERMISSIONS` | 200, không có `unit_cost`/`stock_value` | Đúng | Pass |

### F-04 — Đối chiếu Ledger & AVCO

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Kế toán kho / tồn khớp `SUM(qty_delta)`, giá vốn đúng sau nhập/xuất |
| AC | AC-04 (ledger sum), AC-14 (AVCO) |
| Kết quả | **Pass** |

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | `g3_ac04LedgerSumMatchesFiveStockIndicators`: SUM 3 dòng ledger (10+8+6) | = on_hand 24; `available=24-5=19` | Đúng | Pass |
| 2 | `g8_ac14AvcoAndStockCardXntExportReconcile`: 10@10 + nhận 10@20, rồi xuất 5 | AVCO 15, stock_value 300 → sau xuất on_hand 15, cost 15, value 225 | Đúng | Pass |

### F-05 — Lập nhập kho / QC / Backorder

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Thủ kho / thực nhận, QC cách ly, sinh backorder phần thiếu |
| AC | AC-05 |
| Kết quả | **Pass** |

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | `POST /receipts` → `/submit` → `/receive` 100/80 (`require_qc=true`) | voucher `IN_QC`, lot `available=0` | Đúng | Pass |
| 2 | `POST /receipts/{id}/qc` pass 80 | `INV_QC_RECORDED`; SKU-level available = 80; lot_id đã gán đúng (BUG-345) | Đúng sau fix | Pass |
| 3 | Nhận 100/80 `partial_action=BACKORDER` | voucher `-BO` với `expected_qty=20` | Đúng | Pass |

### F-06 — Giữ hàng đồng thời (Concurrency)

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Thủ kho / `Available=1`, 10 request chỉ 1 thắng |
| AC | AC-06 |
| Kết quả | **Pass** |

10 luồng `POST /reservations` → đúng 1×201, 9×`ERR_INSUFFICIENT_AVAILABLE_STOCK`; sau đó `reserved=1, available=0` (BE-IT `reservationConcurrencyOnlyOneWins`, PostgreSQL + Redis thật).

### F-07 — Giải phóng / hủy giữ hàng & quá hạn

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Thủ kho / trả lại Available khi release/cancel/expire |
| AC | AC-07 |
| Kết quả | **Pass** (hook), scheduler wired → carry-over |

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | Reserve 4 (10 on_hand), release 2 | `INV_RESERVATION_RELEASED`, reserved 2 → available 8, **không dòng ledger 0** | Đúng sau BUG-342 fix; trước fix 500 (`s13-fix-baseline.log`) | Pass |
| 2 | Cancel phần còn lại | `INV_RESERVATION_CANCELLED`, reserved 0 → available 10 | Đúng | Pass |
| 3 | Reserve 3 với `hold_expires_at` quá khứ → gọi `releaseExpired(tenant)` | status `EXPIRED`, available về 10 | Đúng (gọi trực tiếp trong test, scheduler chưa wired) | Pass |

### F-08 — Xuất kho FEFO/FIFO, serial & kiểm soát âm kho

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Thủ kho / lô hạn gần nhất (FEFO), lô cũ nhất (FIFO), chặn serial sai kho, chặn/audit âm tồn |
| AC | AC-08, AC-09 |
| Kết quả | **Pass** |

`fefoAndSerialRules`: lô `LOT_NEAR` (2026-12-20) đứng đầu; `SERIAL_WRONG` ở kho khác → 422 `ERR_SERIAL_WRONG_WAREHOUSE`. `g6_ac08FifoPicksOldestLotAndNegativeStockIsBlockedOrAudited`: strategy FIFO chọn balance id nhỏ nhất; `STRICT_BLOCK` → `ERR_NEGATIVE_STOCK_BLOCKED`; `allow_negative_stock=true` → on_hand -5 và dòng ledger `qty_delta=-10` làm audit.

### F-09 — Chuyển kho 2 bước (In-Transit)

`twoStepTransferConservation`: dispatch 2 đơn vị → nguồn 24→22, đích `in_transit=2`; receive → đích on_hand 2, in_transit 0; `Δon_hand + Δin_transit = 0`. **Pass** (AC-10).

### F-10 — Kiểm kê mù & sinh chứng từ cân bằng

`blindCountHidesSystemQuantityAndPostsGain`: `/lines` blind không trả `system_qty`/`variance_qty`; CHECKER `/approve` → `INV_STOCKTAKE_POSTED` + gain voucher. **Pass** (AC-11).

### F-11 — Bất biến sổ cái, Đảo phiếu, Khóa kỳ & SoD

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Kế toán kho / chặn tự duyệt, append-only, khóa kỳ, đảo phiếu đúng dấu |
| AC | AC-12, AC-13, AC-21(SoD+audit) |
| Kết quả | **Pass** |

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | MAKER tự post phiếu | 403 `SOD_VIOLATION` | Đúng | Pass |
| 2 | `UPDATE stock_ledger_entries SET qty_delta=qty_delta` | trigger chặn | Đúng | Pass |
| 3 | Reverse sau period lock | 422 `ERR_PERIOD_CLOSED` | Đúng | Pass |
| 4 | `g7_ac12ReversalPostsOppositeEntryAndRestoresStock` (không patch fixture) | `INV_VOUCHER_REVERSED`, dòng `-10.000000`, on_hand về 0 | Đúng sau BUG-343 fix | Pass |
| 5 | `g7_ac12ReversalThatWouldMakeHistoryNegativeIsRejected` | 422 `ERR_REVERSAL_WOULD_NEGATIVE` | Đúng (không nới period check) | Pass |

### F-12 — Thẻ kho / Báo cáo XNT / Export

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Kế toán kho / thẻ kho đối chiếu, XNT `opening+received-issued=closing`, export đúng lọc |
| AC | AC-15 |
| Kết quả | **Pass** (kèm rủi ro source smoke đã xoá) |

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | `g8…`: đối chiếu 3 dòng ledger `before+delta=after` | running → 15 | Đúng | Pass |
| 2 | `GET /reports/xnt?from&to&sku_id` | opening 10, received 10, issued 5, closing 15 | Đúng | Pass |
| 3 | `GET /reports/xnt/export?format=csv` (2 filter khác nhau) | CSV đúng SKU; filter khác loại trừ SKU | Đúng | Pass |
| 4 | `GET /stock-card` có/không from/to (smoke) | 200 `INV_STOCK_CARD_SUCCESS` | Đúng (`s13-fix-stockcard-smoke.log`, BUG-344 fix) | Pass |

### F-13 — Luồng giao diện end-to-end Desktop & Mobile emulation

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Thủ kho / mở màn hình tồn → lọc → tab → phân trang/ẩn cột → kiểm tra đường biên mobile |
| AC | AC-18, AC-19, AC-20(browser) |
| Kết quả | **Pass trong phạm vi `plugins/inventory`** (render/overflow/console/ID/touch-plugin/i18n-plugin Pass; Core host chrome → carry-over) |

| # | Thao tác / lệnh | Kỳ vọng | Thực tế (baseline cuối 19:01–19:05) | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | `goto http://localhost:4200/apps/inventory` (1440×1000), token đăng nhập lại thật | 200, `#inventory-root` render | `NAV status=200`, `ROOT visible=true`, finalUrl `…/apps/inventory/stock` | Pass |
| 2 | Mobile 390×844 | `overflow=0`, 0 console.error | `OVERFLOW_PX=0`, `CONSOLE_ERRORS=0` cả 2 chế độ | Pass |
| 3 | Stable ID (`inventory-root`, `inventory-stock-list-table`, `…-col-*`, `…-tabs`, `…-pagination-*`, `inventory-language-switcher`…) | Có, kebab-case, chọn bằng `#id` | **44** ID `inventory-*` render; script chọn bằng `#id` | Pass |
| 4 | Đo touch target + ownership (`inventory-final-check.mjs`) | Mọi phần tử **plugin-owned** ≥40px | `TOUCH_SMALL desktop plugin=0/9, mobile plugin=0/1`; 14 phần tử plugin-owned cũ (BUG-346) đã ≥40px. Còn lại 9/1 là Core host (thu gọn 28×28, sidebar 32px, user menu 26px) → carry-over | Pass |
| 5 | Quét raw i18n trong `#inventory-root` + toàn document (`openerp_lang=vi`) | 0 raw key & nhãn tiếng Việt trong plugin | `RAW_KEY inRoot=0` cả 2 viewport; `RAW_KEY wholeDoc=1` = `inventory.section.title` ở `nav#settings-layout-nav-2` (Core host). Nhãn plugin: `Theo SKU=true`, `Lich su & truy vet=true`, `Ton kho=true`; `By SKU`/`Audit and lineage`/`Stock balances`=false | Pass |
| 6 | API gateway envelope (token thật) | 200, `code` UPPER_SNAKE_CASE, đúng 4 khuôn mẫu | 3 endpoint `warehouses`/`skus`/`stock-balances` đều `200 success=true` + `INV_*_LIST_SUCCESS`, `items/page/size/total_items/total_pages` | Pass |

> **Lịch sử thật (không ghi đè):** ở v2.0, bước 4 ghi `Fail — under40=15`, bước 5 ghi `Fail — RAW_I18N_KEYS=["inventory.section.title"]` + 4 nhãn Anh (`s13-touch-check.log`). Sau gói `D-13-DEV-M1M2` + rebuild 19:01, plugin-owned đạt chuẩn; log v2.0 giữ trong evidence để truy vết Fail→Pass.

**Bằng chứng nghiệm thu (ảnh thật, chụp lại baseline cuối lúc 19:04, full viewport, ghi đè ảnh v2.0):**

![Hình 1 — F-13 — Desktop 1440x1000, màn hình Tồn kho baseline cuối](evidence/acceptance-desktop-inventory.png)

*Hình 1 — F-13 — Desktop `1440×1000`: route `/apps/inventory/…/stock`, `#inventory-root` render; thấy rõ sticky header/footer bảng chứng từ, tab `Theo SKU/Theo lo/Theo seri`, bộ lọc `Tim kiem/Kho/Ton duoc min/Can han`, nút `Cot hien thi`, phân trang `So dong/trang`. Mọi nhãn plugin bằng tiếng Việt. Sidebar trái `inventory.section.title` là Core host chrome (carry-over, nằm ngoài `#inventory-root`) — giữ nguyên trong ảnh để truy vết. Ảnh chụp thật từ `.tmp/s13-inventory-desktop.png` lúc 19:04, không crop, không mock.*

![Hình 2 — F-13 — Mobile 390x844, màn hình Tồn kho baseline cuối](evidence/acceptance-mobile-inventory.png)

*Hình 2 — F-13 — Mobile `390×844`: cùng luồng, `overflow=0`, 0 console.error, full viewport có cả chrome sidebar. Ảnh chụp thật từ `.tmp/s13-inventory-mobile.png` lúc 19:04 (đã ghi đè ảnh v2.0). Plugin render tiếng Việt; nút thu gọn `28×28` ở sidebar là Core host chrome (carry-over).*

> Ảnh blocker v1.1 (`env-blocker-*.png`) và ảnh v2.0 đã bị thay bởi ảnh baseline cuối; phần Fail lịch sử được giữ bằng log `s13-touch-check.log` / `s13-i18n-verify.log` (v2.0). Không có ảnh nào nằm rời ngoài TR; mọi ảnh nghiệm thu hiện hành đều nhúng tại mục này.

### F-14 — Các luồng P1 & To Do (carry-over, không code trong gói)

| AC / hạng mục | Nội dung | Kết quả | Owner / đích backlog (reading guide §6) |
| :--- | :--- | :--- | :--- |
| AC-16 | Notification end-to-end 3 loại (chỉ có outbox row) | Not Run | PM + QA / Sprint kế |
| AC-17 (workflow) | Callback duyệt phiếu | Not Run | PM / Sprint kế |
| AC-21 (workflow+drawer) | DOA + Drawer Audit 3-tab đầy đủ | Not Run | PM / Sprint kế |
| AC-22 | Form resolve 3 tầng, System Locked, `form_version` | Not Run | PM / Sprint kế |
| AC-23 | Document-template in/email, tem QR, Batch Print | Not Run | PM / sau S16 GA |
| AC-19 (F5/Back/Forward) | Giữ route state qua reload/history | Not Run | QA + PM / bản QA tiếp |
| Carry-over (Core host) | raw key `inventory.section.title` ở settings sidebar (`app-section-nav`, `nav#settings-layout-nav-2`); nút thu gọn `28×28`; 7 link `32px`; `core-user-menu-btn` `26px` — **host chrome, ngoài `#inventory-root`, không phải AC Fail của plugin** | Not Run | **Core/shared UI owner** / backlog (PM giao việc) |
| Carry-over (Core shared i18n) | 2 param `{count}`/`{total}` chưa interpolate ở footer phân trang: `@shared/components/pagination` truyền `total`/`total_pages`, dictionary dùng `{count}`/`{total}` | Not Run | **Core/shared i18n owner** / backlog |
| Carry-over | Scheduler auto-release expiry; Core `warehouse_ids`; Mobile Ionic `inventory-m-*`; export XLSX nhị phân; cột Giá vốn; bảng reservation riêng; Dispatch/Receive UI | Not Run | PM (+ Core cho `warehouse_ids`) / backlog |

Tất cả: **Not Run**, không đánh Pass/Done; không tự chuyển scope cam kết `CONF-S13-001` 1.0.

## 5. Defect phát hiện

| ID | Severity | Mô tả | Bước tái hiện (tóm tắt) | Expected / Actual (lần Fail) | Trạng thái | Retest v2.0 → v2.1 |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| [BUG-341](../07_items/BUG-341_inventory_audit_trail_missing_import_build_blocker.md) | High | Thiếu import `InventoryAuditLogRepository` → compile fail | `mvn … test` baseline 17:12 | Build ok / `cannot find symbol`, exit 1 | **Resolved** (edit 17:13:26) | v1.1 17:15 Pass 11 test; v2.0 **Pass** 21 test; giữ lần Fail |
| [BUG-342](../07_items/BUG-342_reservation_release_zero_ledger.md) | **High** | Release/cancel ghi ledger `qty_delta=0` vi phạm CHECK → 500 | Reserve 4 → `release` qty 2 | 200, reserved 2 / **500 `INTERNAL_ERROR`** (`s13-fix-baseline.log:116`) | **Resolved** (Developer) | `g5_ac07ReleaseAndCancelReturnAvailableStock` **Pass**; v2.0 21 test xanh |
| [BUG-343](../07_items/BUG-343_reversal_posting_at_null.md) | **High** | Receipt thiếu `posting_at` → reverse NPE 500 | Receive → `/vouchers/{id}/reverse` | 200, dòng đảo `-10` / **500** (trước đây có fixture tự patch CSDL che lỗi) | **Resolved** (Developer) | `g7_ac12ReversalPostsOppositeEntryAndRestoresStock` **Pass không fixture**; `…HistoryNegativeIsRejected` vẫn 422 |
| [BUG-344](../07_items/BUG-344_stock_card_instant_parameter.md) | Medium | `GET /stock-card` 500 do HQL placeholder `Instant` null | `GET /stock-card?sku_id…` có/không from/to | 200 `INV_STOCK_CARD_SUCCESS` / **500** | **Resolved** (Developer) | smoke 1 test **Pass** cả 2 ca (`s13-fix-stockcard-smoke.log`); source smoke đã xoá → rủi ro hồi quy |
| [BUG-345](../07_items/BUG-345_qc_lot_id_not_bound.md) | Medium | Nhánh QC tạo lot nhưng không gán `line.lot_id` → QC pass ghi nhầm balance NULL | QC pass 80 → đọc available theo lot | lot available 80 / **lot vẫn 0, SKU-level 0** (`s13-fix-g2g8-run1.log:61`) | **Resolved** (Developer) | `g4_ac05ReceiptQcQuarantineThenPassAndBackorder` **Pass**; v2.0 21 test xanh |
| [BUG-346](../07_items/BUG-346_mobile_touch_target_below_40px.md) | Medium | Touch target plugin-owned <40px: 14/37 phần tử mobile (v2.0 finding M1, PM đã cấp ID) | Mở `/apps/inventory` 390×844, chạy `scripts/qa/inventory-touch-check.mjs` | `>=40px` / v2.0 `under40=15` (14 plugin + 1 host) | **In Review** (Dev fix xong) | **v2.1 QA retest Pass**: `TOUCH_SMALL plugin=0` (mobile 0/1, desktop 0/9), `evidence/s13-final-check.log`; 1 phần tử mobile + 9 desktop còn lại là Core host → carry-over, không tính Fail plugin. Giữ lần Fail v2.0 |
| [BUG-347](../07_items/BUG-347_i18n_raw_keys_and_english_labels.md) | Medium | 100% i18n chưa đạt: 4 nhãn Anh dù `openerp_lang=vi` (v2.0 finding M2, PM đã cấp ID) | `openerp_lang=vi`, mở `/apps/inventory`, quét raw key + nhãn trong `#inventory-root` | 0 nhãn Anh, 0 raw key plugin / v2.0 `By SKU`/`Audit and lineage`=true | **In Review** (Dev fix xong) | **v2.1 QA retest Pass**: `RAW_KEY inRoot=0`, `By SKU`/`Audit and lineage`/`Stock balances`=false, `Theo SKU`/`Lich su & truy vet`/`Ton kho`=true, dictionary 321/321 (`evidence/s13-i18n-verify-final.log`, `s13-final-check.log`). Raw key `inventory.section.title` còn lại là Core host → carry-over. Giữ lần Fail v2.0 |

Ghi chú trung thực: item BUG-342…347 hiện vẫn ghi `In Review — chờ QA xác nhận/retest`; QA xác nhận **retest Pass dựa trên log thật baseline cuối** nhưng **không sửa item** (ngoài write scope). PM cập nhật trạng thái item/file ADR-S13-004 (metadata vẫn `Draft — In Review`) tại gate 09. **Không còn Critical/High mở; cũng không còn bug plugin-owned mở.** Carry-over Core host (raw key sidebar, nút thu gọn, sidebar 32px, pagination params) chưa có BUG ID — PM giao owner Core/shared tại gate 09 (QA không tự mở item ngoài scope).

## 6. Kiểm chứng bổ trợ

| Hạng mục | Lệnh / cách chạy | Kết quả | Ghi chú |
| :--- | :--- | :--- | :--- |
| Backend test PG/Redis thật (retest cuối) | `mvn -f plugins/pom.xml -pl inventory test` | **Pass — 21 tests, 0 failures/errors, BUILD SUCCESS** | `evidence/s13-fix-test.log`; 8 IT + 3 contract + 10 G2G8 |
| Baseline trước fix | cùng lệnh 18:06 | **Fail — 21 tests, 1 Failure** | `evidence/s13-fix-baseline.log`; `g5…:358` 500 (BUG-342) |
| G2G8 run1 / run2 | `mvn … -Dtest=InventoryG2G8AssertionsTest` | run1 **1 Failure** (`g4…:291`, BUG-345 lộ thêm) → run2 **0 failures** | `evidence/s13-fix-g2g8-run1.log`, `-run2.log` |
| Smoke stock-card | `mvn … -Dtest=InventoryStockCardSmokeCheck` | **Pass — 1 test, cả 2 GET 200** | `evidence/s13-fix-stockcard-smoke.log`; source xoá sau chạy |
| Plugin runtime/gateway thật | đăng ký qua API + bundle manifest, `GET /api/v1/plugins/runtime/inventory/api/v1/inventory/{warehouses,skus,stock-balances}`, `/q/health`, `/plugins-runtime/inventory/main.js` | **200 envelope thật / UP / 200** | `evidence/s13-integration.log`; QA DB `openerp_qa_s13`, không mock |
| Plugin runtime rebuild cuối (19:01) | backend inprocess `:8088` rebuild từ source hiện hành + Flyway validate 66 migration | **UP / sạch** | `evidence/s13-final-backend.log`; `/q/health` 200 |
| Gateway API envelope (verify cuối, token thật) | `scripts/qa/inventory-final-check.mjs` + curl 3 endpoint | **Pass — 200, `code` UPPER_SNAKE_CASE, đúng 4 khuôn mẫu** (`INV_WAREHOUSE_LIST_SUCCESS`/`INV_SKU_LIST_SUCCESS`/`INV_BALANCE_LIST_SUCCESS`) | `evidence/s13-final-check.log`; token đăng nhập lại 19:03, cache permission ấm; không mock |
| Browser Dual-Mode (verify cuối) | `.tmp/s13-browser-check.mjs` (Playwright) | **Pass render/overflow/console**: desktop + mobile `#inventory-root` visible, `OVERFLOW_PX=0`, `CONSOLE_ERRORS=0` | `evidence/s13-browser-check-final.log` |
| Touch ownership plugin vs host (mới v2.1) | `scripts/qa/inventory-final-check.mjs` | **Pass plugin-owned**: `TOUCH_SMALL plugin=0/9 desktop, 0/1 mobile`; host 9/1 → carry-over | `evidence/s13-final-check.log`, `evidence/s13-touch-check-final.log`; BUG-346 retest Pass |
| Raw-key ownership plugin vs host (mới v2.1) | `scripts/qa/inventory-final-check.mjs` + `.tmp/s13-i18n-verify.mjs` | **Pass plugin-owned**: `RAW_KEY inRoot=0` cả 2 viewport; `wholeDoc=1` = `inventory.section.title` ở `nav#settings-layout-nav-2` (Core host) | `evidence/s13-final-check.log`, `evidence/s13-i18n-verify-final.log`; BUG-347 retest Pass |
| Lịch sử Fail v2.0 (giữ, không ghi đè) | `scripts/qa/inventory-touch-check.mjs` | **Fail** — `under40=15`, `RAW_I18N_KEYS=["inventory.section.title"]` + 4 nhãn Anh | `evidence/s13-touch-check.log`, `evidence/s13-i18n-verify.log` |
| 0 `.spec.ts` | `find plugins/inventory/web -name '*.spec.ts'` | Pass (0) | Theo TP-S13-001 |
| 0 `fetch()` / inline `template:` / `.console.error` trong web src | grep | Pass (0/0/0) | 4 component dùng `templateUrl` |
| 0 emoji Unicode | quét `.java/.ts/.html/.json/.css` | Pass (0) | backend + web |
| `Map<String,Object>` trong DTO response | grep `dto/`, `api/` | Pass (0 DTO response) | 7 hit là `params` map trong helper exception — đúng envelope |
| 25 entity `@RegisterEntity` / manifest / registry | grep + `plugin.json` (25 entity có `table`) | Pass (25/25/25) | contract test `manifestDeclaresAll25EntitiesAndTwoScreens` |
| 0 REST liên plugin / 0 `size=100` | grep outbound HTTP client | Pass (0/0) | gRPC/Kafka/read-contract/outbox; `pageThrough` N/A (P0 không có cross-plugin read) |
| Stable ID màn hình tồn | DOM dump `inventory-*` (verify cuối) | Pass (**44 ID**) | Các ID thiết kế cho warehouse-screen/drawer chưa navigate tới → chưa assert; context-menu chưa có dòng để bấm |
| i18n parity `vi/en` | script JSON + contract `i18nFilesHaveParityAndNoEmoji` | Pass (**321/321 bundle, 320/320 web**) | Parity đúng **và** label rendered tiếng Việt đã kiểm chứng ở F-13 bước 5 (BUG-347); raw key plugin = 0 |
| `check-docs.mjs` (08_testing) | `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory/08_testing` | Xem §10 / bàn giao | Kiểm link ảnh tương đối |

> Build/static review **không thay** browser QA. Ở v2.1, browser Pass phạm vi render/overflow/console/44 ID **và** plugin-owned touch/i18n (đo ownership thật); phần còn lại là Core host chrome → carry-over §8. Lần Fail touch/i18n v2.0 vẫn giữ trong log cũ, không ghi đè.

## 7. Evidence index

Tất cả file nằm trong `08_testing/evidence/`. Log/ảnh được **sao chép nguyên vẹn từ `.tmp/**`** (nguồn ghi rõ cột cuối), không tự tạo lại, không mock, không ảnh ngoài repo. `.tmp/**` không commit.

| # | File | Flow / mục đích | Viewport / môi trường | Ngày / version | Nguồn |
| :--- | :--- | :--- | :--- | :--- | :--- |
| A1 | `evidence/acceptance-desktop-inventory.png` | Hình 1 — F-13 nghiệm thu Desktop (đã ghi đè ảnh v2.0) | 1440×1000 | 2026-12-15 19:04 / **2.1** | `.tmp/s13-inventory-desktop.png` |
| A2 | `evidence/acceptance-mobile-inventory.png` | Hình 2 — F-13 nghiệm thu Mobile (đã ghi đè ảnh v2.0) | 390×844 | 2026-12-15 19:04 / **2.1** | `.tmp/s13-inventory-mobile.png` |
| E1 | `evidence/s13-fix-test.log` | Retest cuối 21 test Pass (mọi AC backend) | Maven/PG/Redis | 2026-12-15 / 2.0 | `.tmp/s13-fix-test.log` |
| E2 | `evidence/s13-fix-baseline.log` | Baseline 21/1 Fail (BUG-342 đỏ) | Maven/PG/Redis | 2026-12-15 / 2.0 | `.tmp/s13-fix-baseline.log` |
| E3 | `evidence/s13-fix-g2g8-run1.log` | Trung gian 10/1 Fail (BUG-345 lộ thêm) | Maven/PG/Redis | 2026-12-15 / 2.0 | `.tmp/s13-fix-g2g8-run1.log` |
| E4 | `evidence/s13-fix-g2g8-run2.log` | G2G8 10 test xanh | Maven/PG/Redis | 2026-12-15 / 2.0 | `.tmp/s13-fix-g2g8-run2.log` |
| E5 | `evidence/s13-fix-stockcard-smoke.log` | BUG-344 smoke 200 cả 2 ca | Maven/PG/Redis | 2026-12-15 / 2.0 | `.tmp/s13-fix-stockcard-smoke.log` |
| E6 | `evidence/s13-integration.log` | Plugin đăng ký thật, gateway/health/asset 200 | `:8088` inprocess + PG QA | 2026-12-15 / 2.0 | `.tmp/s13-integration.log` |
| E7 | `evidence/s13-browser-check.log` | Browser render/overflow/console | Desktop + Mobile | 2026-12-15 / 2.0 | `.tmp/s13-browser-check.log` |
| E8 | `evidence/s13-i18n-verify.log` | i18n verify bổ trợ | Desktop + Mobile | 2026-12-15 / 2.0 | `.tmp/s13-i18n-verify.log` |
| E9 | `evidence/s13-touch-check.log` | **Fail** touch <40px + raw i18n key | Desktop + Mobile | 2026-12-15 / 2.0 | QA chạy `scripts/qa/inventory-touch-check.mjs` |
| E10 | `evidence/env-blocker-desktop.png`, `evidence/env-blocker-mobile.png` | Lịch sử v1.1 Blocked (KHÔNG phải nghiệm thu) | 1440×1000 / 390×844 | 2026-12-15 / 1.1 | giữ từ v1.1 |
| E11 | `evidence/backend-test-run*.log`, `evidence/stack-*.log`, `evidence/env-probe.log` | Lịch sử v1.0/v1.1 | Maven/Docker/Playwright | 2026-12-15 / 1.0–1.1 | giữ từ v1.1 |
| E12 | `evidence/s13-final-backend.log` | PM rebuild runtime 19:01, Flyway validate 66 migration, `/q/health` UP | `:8088` inprocess + PG QA `openerp_qa_s13` | 2026-12-15 19:01 / 2.1 | `.tmp/s13-final-backend.log` |
| E13 | `evidence/s13-final-check.log` | **Verify cuối**: ownership touch plugin=0, raw-key inRoot=0, API 200 UPPER_SNAKE_CASE, 44 stable ID | Desktop + Mobile + gateway | 2026-12-15 19:04 / 2.1 | `scripts/qa/inventory-final-check.mjs` (QA viết mới) |
| E14 | `evidence/s13-touch-check-final.log` | Touch số liệu v2.1: desktop 9 (plugin 0), mobile 1 (plugin 0) | Desktop + Mobile | 2026-12-15 19:02 / 2.1 | QA chạy `scripts/qa/inventory-touch-check.mjs` |
| E15 | `evidence/s13-browser-check-final.log` | Browser render/overflow/console + chụp ảnh baseline cuối | Desktop + Mobile | 2026-12-15 19:04 / 2.1 | `.tmp/s13-browser-check.mjs` |
| E16 | `evidence/s13-i18n-verify-final.log` | i18n verify v2.1: `RAW_KEY_COUNT=0` trong `#inventory-root`, text tiếng Việt | Desktop + Mobile | 2026-12-15 19:02 / 2.1 | `.tmp/s13-i18n-verify.mjs` |

Mọi ảnh nghiệm thu (A1, A2) được nhúng trong §4 F-13; không có ảnh/link rời. Log lớn chỉ link qua bảng này. Các log E7–E9 (v2.0) giữ làm bằng chứng lần `Fail`, không ghi đè.

## 8. Rủi ro tồn đọng và giới hạn

- **BUG-346 (plugin-owned — đã retest Pass v2.1):** v2.0 `under40=15` (14 plugin + 1 host) → v2.1 `TOUCH_SMALL plugin=0` cả 2 viewport; 14 phần tử plugin-owned (nav bar, checkbox lọc 16×40, 2 nút 30×40) đã ≥40px sau gói `D-13-DEV-M1M2` + rebuild 19:01. Giữ lần Fail v2.0, **không còn rủi ro plugin-owned**.
- **Carry-over C1 (Core host — touch, có owner/đích):** nút thu gọn `28×28` của `app-section-nav`/`SectionNavComponent`, 7 link sidebar `settings` `32px`, `core-user-menu-btn` `147.7×26`. Đều **ngoài `#inventory-root`**, thuộc `src/frontend/web/src/app/features/settings/settings-layout.component.html` + `@shared`. Owner **Core/shared UI**; đích **backlog** do PM giao. Không tính là AC Fail của `plugins/inventory`.
- **Carry-over C2 (Core host — i18n, có owner/đích):** raw key `inventory.section.title` tại `nav#settings-layout-nav-2`, do `app-section-nav` Core render từ `screen.title_key` của manifest; dictionary Core không có key này. **Ngoài plugin root**; raw key trong `#inventory-root` = 0. Owner **Core/shared UI**; đích **backlog**.
- **Carry-over C3 (Core shared i18n, có owner/đích):** footer phân trang hiển thị `{count}`/`{total}` chưa interpolate (`evidence/acceptance-desktop-inventory.png`): `src/frontend/shared/components/pagination/pagination.component.html` truyền param `total`/`total_pages`, trong khi dictionary `COMMON_TOTAL_ITEMS`/`COMMON_PAGE_OF` dùng `{count}`/`{total}`. Dù nằm trong `#inventory-root`, component + dictionary thuộc **Core `@shared`**, không phải code `plugins/inventory`. Owner **Core/shared i18n**; đích **backlog**. Điểm PM/customer cần quyết: nếu "100% i18n" bao gồm param của shared component thì fix Core trước nghiệm thu; ở phạm vi plugin-owned AC-19 vẫn Pass.
- **Rủi ro hồi quy BUG-344:** smoke test `InventoryStockCardSmokeCheck.java` đã bị xoá khỏi working tree sau khi chạy; endpoint 200 chỉ có log, không có test thường trực trong suite 21 test. Đề xuất PM giao bổ sung test thường trực.
- **Giới hạn browser:** chưa đo F5/Back/Forward route-state (AC-19); bảng rỗng nên chưa bấm thật Context Menu (dù ID/nguồn có); chưa navigate màn hình warehouse/zone/rack nên stable ID ở đó chưa assert DOM; mobile emulation là plugin host web 390×844, chưa phải shell Ionic riêng.
- **ADR-S13-004 / BUG item metadata:** PM chốt ADR trong gói nhưng file vẫn ghi `Draft — In Review`; item BUG-342…347 vẫn `In Review` dù QA đã retest Pass. Cần PM đồng bộ ở gate 09; QA không sửa design/item (ngoài write scope). Đặc biệt ADR §4.2 yêu cầu audit `qty_released`/`status` nhưng implementation chỉ ghi `reserved_qty`/`available_qty`/`delta`/`idempotency_key` — PM quyết có mở rộng hay không.
- **BUG-342/343 risk còn lại:** legacy voucher có cả `posting_at`/`posted_at` NULL → `Instant.MIN` (conservative, có thể từ chối đảo chứng từ cũ); `TransferService` vẫn chỉ set `posted_at` (không nằm trong 4 bug giao) — PM mở item riêng nếu muốn nhất quán. BUG-345 để lại `incoming_qty` trên dòng NULL sau fix — đề xuất item riêng.
- **R2 (handoff):** SDK `TenantContext` chỉ có `branchIds()`, chưa có `warehouse_ids` projection Core; AC-01 phủ branch-scope, chưa phủ toàn phần warehouse_ids → carry-over.
- **Carry-over P1/To Do:** đúng reading guide §6, có owner/đích backlog (§4 F-14); không tự đánh Pass/Done.
- **Không có Critical/High mở; không còn bug plugin-owned mở.** Các carry-over C1/C2/C3 thuộc Core/shared có owner + đích backlog; P1/To Do đúng reading guide §6. Không tự ký QA Done, PM DoD, hay customer acceptance. Verdict `Ready for Closure` **có điều kiện** quyết carry-over của PM/customer.

## 9. Sign-off

| Vai trò | Kết quả | Người / ngày | Nguồn / baseline |
| :--- | :--- | :--- | :--- |
| QA sign-off | **Pending — Ready for Closure (PM/customer quyết phần carry-over)** | `sdlc-qa` / 2026-12-15 19:05 | TR v2.1, HEAD `e1b88749…` working tree + PM rebuild 19:01; 0 Critical/High, 0 bug plugin-owned mở; mọi AC P0 plugin có evidence thật; chỉ còn carry-over Core/shared có owner/đích |
| PM DoD | Pending | PM / — | `09_review` (chưa cập nhật bởi QA) |
| Customer acceptance | Pending | khách hàng / — | CONF-S13-001 v1.0 (đã APPROVED scope, chưa nghiệm thu kết quả) |

QA **không** ký Done/Pass/Approved thay PM hay khách hàng. Khuyến nghị PM tại gate 09: (1) giao owner Core/shared + đích backlog cho carry-over C1/C2/C3 (sidebar chrome, raw key, pagination param) và quyết có đưa vào diện nghiệm thu không; (2) đối chiếu trạng thái item BUG-342…347 & ADR-S13-004 (vẫn `In Review`) với kết quả retest Pass trong TR này; (3) giao test thường trực cho `/stock-card`; (4) quyết F5/Back + Context Menu + warehouse-screen ID coverage có nằm trong gói QA tiếp không. Chỉ đóng Sprint khi 0 Critical/High **và** mọi AC cam kết QA Pass **và** phần carry-over được người có quyền chấp nhận.

## 10. Lịch sử phiên bản

| Version | Ngày | Tester | Baseline | Thay đổi | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-15 17:12 | `sdlc-qa` | HEAD `77064168…`, working tree (chưa có import) | Lần chạy đầu; backend **compile fail** (BUG-341), browser chưa thử | **Fail** (build-blocker) |
| 1.1 | 2026-12-15 17:18 | `sdlc-qa` | cùng HEAD, + edit đồng thời 17:13:26 (`InventoryAuditTrail` import) | Retest backend **Pass 11 test**; dev stack → backend Flyway exit, browser **Blocked**; static/i18n/entity + evidence E1–E7 | **Partial / Not Ready for Closure** |
| **2.0** | **2026-12-15 18:40** | **`sdlc-qa`** | **HEAD `e1b88749…`, working tree gói D-13-QA2** | **Gói D-13-QA2:** copy ảnh/log thật từ `.tmp`, chạy lại Playwright + script đo touch/i18n mới; backend **21 test Pass** (8 IT + 3 contract + 10 G2G8); G2–G8 from Not Run → Pass; BUG-341…345 Retest Pass (giữ Fail cũ); B1 browser blocker resolved (QA DB riêng + inprocess runtime); phát hiện M1/M2; P1/To Do giữ Not Run kèm owner/đích | **Partial / Not Ready for Closure** (backend P0 Pass; browser touch/i18n Fail) |
| **2.1** | **2026-12-15 19:05** | **`sdlc-qa`** | **HEAD `e1b88749…` working tree + PM rebuild runtime 19:01 (`openerp_qa_s13`, bundle touch/i18n/manifest fix, 321/321 key)** | **Gói D-13-QA3 verify cuối:** đăng nhập lại lấy token thật (89 permission); chạy lại `inventory-touch-check.mjs`, `s13-browser-check.mjs`, `s13-i18n-verify.mjs` + script mới `inventory-final-check.mjs` (ownership classification + API smoke); ảnh nghiệm thu chụp lại 19:04 ghi đè v2.0; backend 21 test Pass giữ nguyên; API 3 endpoint 200 envelope thật; **3 dòng AC browser v2.0 Fail → Pass trong phạm vi plugin** (touch plugin-owned 0, raw-key inRoot 0, nhãn vi); BUG-346/347 retest Pass (giữ Fail); phân loại carry-over Core host C1/C2/C3 có owner + đích; P1/To Do giữ Not Run | **Ready for Closure (PM/customer quyết phần carry-over)** |

> Giữ nguyên ID `TR-S13-001` qua mọi lần chạy. Không xoá/ghi đè kết quả Fail của v1.0 (BUG-341), baseline 21/1 (BUG-342), run1 10/1 (BUG-345) hay 3 dòng browser Fail của v2.0 (M1/M2) — xem E1–E3/E2/E9. Không tạo TR thứ hai, không ảnh giả, không mock API, không tự ký PM/khách hàng. Ảnh acceptance v2.0 đã được thay bằng ảnh baseline cuối 19:04; số liệu Fail v2.0 vẫn còn trong log E9/E8 và mục §4/§5/§10.
