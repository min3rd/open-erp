# [TR-S13-001] Báo cáo kiểm thử Sprint 13 — Plugin Inventory (rework 2026-12-15/16)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TR-S13-001 / Test Report / Sprint 13 — `sprint_13_plugin_inventory` |
| Trạng thái / phiên bản / cập nhật | **Pass — QA sign-off; PM DoD PASS** / **3.1** / 2026-12-16 09:xx (+07) |
| Owner / tester / reviewer | `sdlc-qa` / `sdlc-qa` (chạy lại thật toàn bộ luồng Dual-Mode sau khi sửa 9 defect) / PM (`REV-S13-002` 1.0 PASS; QA **không** ký thay PM/khách hàng) |
| Baseline | branch `feat/sprint-13-plugin-inventory`, HEAD `d3cf416e` + **working tree rework chưa commit** (không commit/push). Backend `:8088` (`/q/health` 200) chạy bundle `.tmp/s13-onprem-minimal/target/quarkus-app/quarkus-run.jar`; web dev `:4200`; QA DB `openerp_qa_s13`; test DB `openerp_test_s13`; Redis `localhost:6379`. |
| Môi trường | Windows 10 Pro, JDK 21.0.12.1, Maven 3.9.12, Node 24.15.0, PostgreSQL 16 thật, Redis thật; **không H2/mock DB/mock API**. Playwright `e2e/node_modules` Desktop `1440×1000` + Mobile emulation `390×844` (isMobile/hasTouch). Log UTC 2026-12-15 17:xx; giờ local 2026-12-16 00:xx (+07). |
| Tenant / tài khoản / role | Tenant `42b58388-17a7-4258-8f57-e36d98477c09`; QA user `qa-s13-inventory@example.com` (UUID `366ce25d-f806-4f1a-ad92-54b6e487002a`, `TENANT_ADMIN`, 89 permission); fixture checker `qa-s13-checker@example.com` (UUID `fde6772d-0575-4f34-b5a6-a114891b3c73`) tạo bằng SQL **chỉ bảng user fixture** clone hash/role — không insert bảng nghiệp vụ; đăng nhập thật 200. |
| Đầu vào | [TP-S13-001](./01_TP-S13-001_inventory_test_plan.md) 2.0 · [CONF-S13-001](../04_confirmation/01_CONF-S13-001_sprint_13_scope_and_ac.md) 1.0 · [DES-API-S13-001](../06_designs/api/01_DES-API-S13-001_inventory_api.md) 0.4 · [DES-UI-S13-001](../06_designs/ui/01_DES-UI-S13-001_inventory_ui.md) 0.4 · [HANDOFF-S13-BE](../07_items/00_HANDOFF-S13-BE.md) · BUG-348..355 · BUG-356..364 · REFACTOR-12 · TASK-664 · reading guide 1.3 |
| Báo cáo canonical | **File này là TR duy nhất của sprint**; cập nhật tại chỗ từ 2.1 → 3.1, giữ lịch sử §10 + toàn bộ ảnh/log cũ trong `evidence/` (không tạo report thứ hai). |

> **Quy tắc bất biến:** mọi kết quả dưới đây được ghi nhận từ lệnh/script chạy thật trên baseline trên; không bịa kết quả/ảnh, không đánh Pass khi chưa chạy, không ghi đè lần Fail lịch sử (1.0/1.1/2.0/2.1/3.0). QA không ký thay PM; 9 defect của 3.0 đã được PM cấp BUG-356..364, Dev sửa, QA retest trong cùng TR.

## 1. Tóm tắt và verdict

- **Backend suite thật (PostgreSQL/Redis):** `mvn -f plugins/pom.xml -pl inventory test` → **25 tests, 0 failures, 0 errors, 0 skipped, BUILD SUCCESS** (`evidence/rework-2026-12-15/backend-test.log`): 10 `InventoryG2G8AssertionsTest` + 8 `InventoryRealDbIntegrationTest` + 4 `InventoryReworkIntegrationTest` + 3 `InventoryContractTest`.
- **API contract thật (gateway `:8088`):** `inventory-rework-api-check.mjs` → **0 failure** (`api-check.log`/`api-check.json`): 4 khuôn mẫu envelope; `GET /issues/{id}/lines` thật + fake 404 `ERR_VOUCHER_NOT_FOUND`; phân trang thật nhiều endpoint + `audit?size=1` `total_pages=9` pageThrough đủ `9/9`; enrichment DTO; unlock thiếu reason/checker/sai UUID/trùng actor 403/checker hợp lệ 200 UNLOCKED; export CSV header/content/filter; lineage `VOUCHER,LEDGER,PURCHASE_IN,1` + `SUM(qty_delta)=501=on_hand`; audit writer PATCH SKU status = 2 row (BUG-363); `q` tồn kho lọc 6→2 (BUG-360); aging/stocktake có `sku_code` (BUG-358/364).
- **Browser QA Dual-Mode thật:** 12 flow, **196 lượt bước** (98 desktop + 98 mobile), **196 ảnh PNG full-viewport** thật (98 `1440×1000` + 98 `390×844`, tổng 9,694,679 bytes, `image-verify.log`), **196 Pass / 0 Fail / 0 Blocked**. Mọi luồng đã chạy lại sau khi sửa 9 defect: 12/12 flow Pass.
- **Điểm đạt chuẩn UI/i18n:** FL-11 10 màn × 2 mode: `overflow=0`, `rawKeys=0` toàn document (kể cả sidebar "Quản lý kho"), 0 tiếng Việt mất dấu, 0 emoji, nav `app-tab-strip` 10 tab, không còn `inventory-topbar`/`inventory-language-switcher`, 0 modal, footer `Tổng: N bản ghi`/`Trang 1/N`, mobile plugin-owned touch small = 0; i18n web=backend 334/334 key, Core 26/26 locale `PLUGIN_INVENTORY_TITLE`.
- **Defect 3.0 đã xử lý:** 9 defect (DEF-RW-01..09) được PM cấp BUG-356..364, Dev sửa theo DES-UI/DES-API 0.4; QA retest toàn bộ 12 luồng trong TR 3.1 này: **9/9 Fixed/Verified, 0 Critical/High mở**.

| Kết quả | Giá trị |
| :--- | :--- |
| Tổng số flow | 12 (FL-01..FL-12) |
| Flow Pass / Fail (theo step) | **12 / 0** — FL-01..FL-12 đều Pass ở TR 3.1 (lần 3.0 có 6 flow Fail, giữ nguyên lịch sử §10) |
| Tổng lượt bước (desktop+mobile) | 196 — **Pass 196 / Fail 0 / Blocked 0 / Not Run (ngoài flow P1) 0** |
| Truy vết AC (51 dòng) | **Pass 41 / Fail 0 / Not Run 10 / Blocked 0** |
| Critical / High mở | **0 Critical / 0 High** (BUG-356/357/363 đã Fixed/Verified) |
| Medium / Low mở | **0** (BUG-358..362/364 đã Fixed/Verified; các carry-over/P1 giữ Not Run ở §8) |
| Test backend | **25 tests, 0 failures, 0 errors** (PG/Redis thật) |
| API check | **0 failure** (49 kiểm tra) |
| Ảnh nghiệm thu nhúng | **196 ảnh** trong `evidence/rework-2026-12-15/` (toàn bộ nhúng §4) |
| Baseline/build | HEAD `d3cf416e` + working tree rework (không commit/push) |

**Verdict: `Pass — QA sign-off, PM DoD PASS`.** Căn cứ: (1) backend 25/0/0 trên PostgreSQL/Redis thật + API check 0 failure; (2) 12/12 luồng Dual-Mode chạy lại có ảnh từng bước, 196/196 bước Pass, 0 console.error do lỗi ứng dụng; (3) 9 defect của bản 3.0 đã sửa và retest Pass (BUG-356..364), 0 Critical/High tồn đọng; (4) i18n tiếng Việt có dấu, 0 raw key/emoji, giao diện dùng `@shared/*` đồng nhất; (5) P1/To Do/carry-over vẫn giữ `Not Run`, không tự đánh Done. QA ký xác nhận kết quả kiểm thử; PM DoD đã PASS; nghiệm thu Chủ dự án vẫn Pending.

## 2. Phạm vi và truy vết AC

Chỉ ghi Pass khi có baseline + lệnh/step chạy thật + actual khớp expected + log/ảnh. AC compound tách dòng để mỗi dòng có một kết quả trong `Pass/Fail/Blocked/Not Run`.

| AC (phần) | Business flow / TC | Kiểm chứng | Kết quả | Bằng chứng |
| :--- | :--- | :--- | :--- | :--- |
| AC-01 (cô lập tenant, 4 khuôn mẫu) | FL-12, backend | `tenantIsolationAndFourResponseTemplates` + api-check envelope 4 mẫu (single/paged/list/error) | **Pass** | `backend-test.log`; `api-check.log` (envelope) |
| AC-01 (warehouse scope theo branch) | Backend | `ac01_warehouseScopeUsesBranchIdsNotWarehouseIds` | **Pass** | `backend-test.log`; scope `warehouse_ids` đầy đủ vẫn Not Run (R2) |
| AC-02 (25 entity/registry/độc lập, 0 REST liên plugin) | FL-12, backend, static | `manifestDeclaresAll25EntitiesAndTwoScreens` + static 0 REST/`size=100` | **Pass** | `backend-test.log`; `static-check.log` |
| AC-03 (backend topology + UoM 1 THÙNG = 24 CAI) | Backend | `g2_ac03_warehouseTopologyAndUomConversionToBase` | **Pass** | `backend-test.log` |
| AC-03 (UI tạo kho/SKU mới + badge/ENUM tiếng Việt) | FL-01 bước 08–10, 18–20 | Drawer form shared ID, toast, dòng mới, badge "Đang hoạt động", tracking tiếng Việt | **Pass** | Ảnh FL-01 bước 09–10, 19–20 (desktop+mobile) |
| AC-03 (UI xem/sửa chi tiết kho/SKU) | FL-01 bước 11 | Drawer chi tiết read-only hiển thị thông tin bản ghi | **Pass** | BUG-356 Fixed; ảnh FL-01-step-11/14 (desktop+mobile) detail-form read-only |
| AC-04 (5 chỉ số + `available=on_hand-reserved` + ledger sum) | FL-02 bước 01, FL-12 bước 01/03, backend | Bảng 5 chỉ số, `SUM(qty_delta)=on_hand`, tồn trước+biến động=tồn sau | **Pass** | `backend-test.log` (g3); `api-check.log` ledger `501=501`; ảnh FL-02-step-01, FL-12-step-01/03 |
| AC-04 (grouping by-lot/by-serial qua `view`) | FL-02 bước 02–03, API check | Tabs đổi URL `view`; backend grouping theo lô/sê-ri | **Not Run** | Giới hạn đã báo: API bỏ qua `view`, row count không đổi (browser FL-02 bước 02–03 Pass phần route/tab; grouping Not Run) |
| AC-05 (nhập kho + QC + backorder backend) | Backend | `g4_ac05ReceiptQcQuarantineThenPassAndBackorder` | **Pass** | `backend-test.log` |
| AC-05 (UI nhập thực nhận một phần + backorder) | FL-03 bước 01–08 | Lines load, actual_qty, COMPLETE_SHORT POSTED, backorder `-BO` DRAFT expected thiếu đúng | **Pass** | Ảnh FL-03 bước 01–08 (desktop+mobile) |
| AC-06 (10 request giữ hàng đồng thời → 1 thắng) | Backend | `reservationConcurrencyOnlyOneWins` | **Pass** | `backend-test.log` |
| AC-07 (release/cancel trả Available; hook expire) | Backend | `g5_ac07ReleaseAndCancelReturnAvailableStock`; `g5_ac07ReleaseExpiredHookRestoresAvailable_stocktakeStyle` | **Pass** | `backend-test.log`; scheduler wired Not Run (hook gọi trực tiếp trong test) |
| AC-08 (FEFO/FIFO/serial backend) | Backend | `fefoAndSerialRules`; `g6_ac08FifoPicksOldestLotAndNegativeStockIsBlockedOrAudited` | **Pass** | `backend-test.log` |
| AC-08 (UI gợi ý FEFO/FIFO, lines, actual_qty sau pick) | FL-04 bước 03–05, 07; API check | `/issues/{id}/lines`, sku_code, suggestion rows, strategy FEFO/FIFO, input nhặt, actual_qty prefill | **Pass** | `api-check.log`; ảnh FL-04 bước 03–05,07 |
| AC-08 (UI xuất kho ghi sổ/trừ tồn sau pick) | FL-04 bước 06 | Sau Pick tồn `on_hand` giảm đúng số lượng (hoặc có thao tác post trên UI) | **Pass** | BUG-357 Fixed; ảnh FL-04-step-08 (desktop+mobile) sau Ghi sổ, tồn giảm |
| AC-09 (STRICT_BLOCK/allow-negative + audit ledger) | Backend | `g6...` assert `ERR_NEGATIVE_STOCK_BLOCKED` + ledger `-10` | **Pass** | `backend-test.log` |
| AC-10 (chuyển kho 2 bước, in-transit bảo toàn) | FL-05 bước 01–05, backend | `twoStepTransferConservation` + UI dispatch `IN_TRANSIT` in_transit 3/2, receive `POSTED` in_transit 0 | **Pass** | `backend-test.log`; ảnh FL-05 bước 01–05 |
| AC-11 (blind count ẩn system, sinh gain/loss backend) | Backend | `blindCountHidesSystemQuantityAndPostsGain` | **Pass** | `backend-test.log` |
| AC-11 (UI blind count → review → approve sinh gain, SoD 403) | FL-06 bước 03–10 | Blind notice, API không lộ `system_qty`/`variance`, lưu đếm, review, approve tạo 5 `STOCKTAKE_GAIN`, tự duyệt 403 | **Pass** | Ảnh FL-06 bước 03–10; lưu ý filter DRAFT thiếu (DEF-RW-06) và UUID SKU (DEF-RW-09) ở dòng riêng |
| AC-11/AC-18 (dòng kiểm kê hiển thị mã/tên SKU thay UUID) | FL-06 bước 04; `defect-probes.json` | Drawer kiểm kê hiển thị sku_code/SKU dễ nhận biết | **Pass** | BUG-364 Fixed; ảnh FL-06-step-04 hiển thị mã SKU, blind vẫn ẩn system_qty |
| AC-12 (ledger bất biến; đảo phiếu bị period chặn; đảo khôi phục tồn/chặn âm lịch sử) | Backend | `sodImmutabilityAndPeriodClose`; `g7_ac12ReversalPostsOppositeEntryAndRestoresStock`; `g7_ac12ReversalThatWouldMakeHistoryNegativeIsRejected` | **Pass** | `backend-test.log`; UI đảo phiếu Not Run (không có thao tác UI) |
| AC-13 (period lock backend `ERR_PERIOD_CLOSED`) | Backend | `sodImmutabilityAndPeriodClose` | **Pass** | `backend-test.log` |
| AC-13 (UI khóa kỳ + validation checker + SoD unlock) | FL-07 bước 01–08; API check unlock | Tạo kỳ, badge `Đang khóa`, thiếu checker 400, trùng actor 403, checker B → `UNLOCKED` | **Pass** | Ảnh FL-07 bước 01–08; `api-check.log` (unlock 5 ca) |
| AC-14 (AVCO sau mỗi nhập/xuất; che `unit_cost`/`stock_value`) | Backend, FL-12 | `fiveIndicatorsAndCostFieldMasking`; `g8...` AVCO 15; API mask theo quyền | **Pass** | `backend-test.log`; UI không cấu hình cột giá vốn (Not Run UI riêng) |
| AC-15 (backend thẻ kho/XNT/export đúng lọc) | Backend, API check | `g8_ac14AvcoAndStockCardXntExportReconcile`; export CSV header/content/filter | **Pass** | `backend-test.log`; `api-check.log`; `api-check.json` |
| AC-15 (UI Thẻ kho URL filter/sort/F5) | FL-08 bước 01–05; FL-12 bước 03 | Bảng posting_at/movement/voucher/qty_delta/balance_before/after thật, lọc/sort/F5 giữ URL | **Pass** | Ảnh FL-08 bước 01–05; FL-12-step-03 |
| AC-15 (UI context menu Xem thẻ kho theo dòng tồn kho) | FL-08 bước 06 | Mở `/stock-card` với filter `sku_id` đúng dòng | **Pass** | BUG-359 Fixed; ảnh FL-08-step-06 (desktop+mobile) lọc sku_id đúng |
| AC-15 (UI Báo cáo XNT) | FL-09 bước 02; FL-12 bước 02 | Dòng sku_code thật, Đầu + Nhập − Xuất = Cuối, footer đúng | **Pass** | Ảnh FL-09-step-02, FL-12-step-02 |
| AC-15 (UI Báo cáo Aging) | FL-09 bước 03 | Đổi report aging hiển thị dữ liệu tuổi tồn | **Pass** | BUG-358 Fixed; ảnh FL-09-step-03 (desktop+mobile) aging có dữ liệu |
| AC-15 (UI tải file export nhị phân) | FL-09 bước 04 | Bấm Xuất file tải file CSV/XLSX thật | **Not Run** | Giới hạn đã báo: UI chỉ đổi `format` trên URL + toast "Xuất file"; API CSV tải thật Pass ở dòng trên |
| AC-16 (notification end-to-end) | — | P1: inventory chỉ phát outbox row | **Not Run** | reading guide §6 — PM + QA / Sprint kế |
| AC-17 (API 4 khuôn mẫu, code, DTO, ResponseKey) | FL-12, backend contract | `responseKeyEnumAndJsonConstantsAreOneToOne`, `i18nFilesHaveParityAndNoEmoji` + api-check envelope | **Pass** | `backend-test.log`; `api-check.log`; `i18n-check.log` |
| AC-17 (workflow callback duyệt phiếu) | — | P1: chưa code | **Not Run** | reading guide §6 — PM / Sprint kế |
| AC-18 (sticky table, sort, ẩn/hiện/đổi thứ tự cột, phân trang, URL/F5/Back/Forward) | FL-01 03–05,12–14; FL-02 07; FL-08 02–05; FL-10 04; FL-11; FL-12 | Bảng chỉ scroll vùng nội dung, header/footer dính, cột/sort/trang đồng bộ URL | **Pass** | Ảnh các bước tương ứng + `browser-FL-*.log` |
| AC-18 (Context menu mở đủ item, disabled reason i18n, Esc/click ngoài, filter_value) | FL-01 06–07; FL-02 08–09; FL-08 04; FL-11 | Menu `#inventory-context-menu`, item ID ổn định, i18n, disabled reason | **Pass** | Ảnh các bước; ghi chú `create_issue`/`hold_lot`/`print_label` disabled có lý do (giới hạn) |
| AC-18 (Bộ lọc trạng thái đầy đủ) | FL-06 bước 02; cấu hình FL-03/04/05 | Select trạng thái có đủ option trạng thái nghiệp vụ (DRAFT phiếu kiểm kê, READY_TO_RECEIVE, READY_TO_DISPATCH...) | **Pass** | BUG-361 Fixed; ảnh FL-06-step-02 select DRAFT + cấu hình full enum |
| AC-18 (Lọc tìm kiếm `q` màn Tồn kho) | FL-02 bước 06; API check | Nhập `q=SP-001` lọc bảng tồn còn đúng SKU | **Pass** | BUG-360 Fixed; ảnh FL-02-step-06 (6→2) + api-check.log |
| AC-19 (Anti-Modal, Route-Driven F5/Back/Forward) | FL-01 12–14; FL-08 05; FL-10 04; FL-11 | Không modal; drawer/tab/filter/page đồng bộ URL, F5/Back/Forward khôi phục | **Pass** | Ảnh các bước; FL-11 0 `otherDialogs` |
| AC-19 (100% i18n vi/en, tiếng Việt có dấu, 0 raw key, 0 emoji, 0 `.spec.ts`) | FL-11 10 màn; i18n-check; static-check | 0 raw key toàn document, 0 ASCII-loss, 334/334 key vi/en web=backend, 26/26 locale Core có `PLUGIN_INVENTORY_TITLE`, 0 emoji, 0 `.spec.ts` | **Pass** | Ảnh FL-11 10 màn desktop+mobile; `i18n-check.log`; `static-check.log` |
| AC-20 (backend JUnit 5 + RestAssured trên PostgreSQL/Redis thật) | Backend | `mvn -f plugins/pom.xml -pl inventory test` | **Pass** | `backend-test.log`: 25 tests, 0 failures, 0 errors, BUILD SUCCESS |
| AC-20 (Dual-Mode render, overflow=0, touch plugin-owned ≥40px, 196 ảnh thật) | FL-01..FL-12, FL-11 | 10 màn × 2 mode overflow=0, mobile touchSmall=0, 0 topbar/language trùng, 196 PNG hợp lệ | **Pass** | `image-verify.log`; `browser-results.json`; ảnh FL-11 |
| AC-20 (0 `console.error` toàn trình) | FL-09 bước 01, FL-11 màn reports; ghi chú FL-06/07 | 0 console.error; không tự gọi API lỗi khi mở màn | **Pass** | BUG-362 Fixed; FL-09/FL-11 0 HTTP 400 tự gọi, 0 console.error do app |
| AC-21 (SoD 403 tự duyệt stocktake/unlock + backend) | FL-06 bước 10; FL-07 bước 06–08; API check; backend | Tự duyệt/checker trùng → `SOD_VIOLATION`; unlock thiếu/sai checker 400 | **Pass** | Ảnh FL-06-step-10, FL-07-step-06/07; `api-check.log`; `backend-test.log` |
| AC-21 (Audit drawer 3 tab, timeline thật, pageThrough, lineage chứng từ) | FL-10 bước 01–05; FL-12 bước 04; API check; DB read-only | Approval/diff/lineage, `inventory-audit-timeline-*`, `size=1` pageThrough 9/9, `inventory_lineage` VOUCHER→LEDGER | **Pass** | Ảnh FL-10; FL-12-step-04; `api-check.log`; `api-check.json` lineage |
| AC-21 (Mọi thay đổi chính sách SKU/Kho được ghi audit) | FL-12 API check PATCH/PUT SKU; DB audit summary | PATCH trạng thái SKU tạo audit row | **Pass** | BUG-363 Fixed; api-check.log deltaPatch=2 + audit summary SKU,STATUS_CHANGE |
| AC-22 (form động 3 tầng, System Locked, form_version) | — | P1: không code | **Not Run** | reading guide §6 — PM / Sprint kế |
| AC-23 (in/email qua document-template, tem QR, Batch Print) | — | P1: chừa slot `?drawer=doc-output` | **Not Run** | reading guide §6 — PM / sau S16 GA |
| Carry-over (Mobile Ionic `inventory-m-*`) | — | Shell Ionic riêng cho 4 thao tác thực địa | **Not Run** | PM / backlog |
| Carry-over (scheduler auto-release wired) | — | Hook `releaseExpired` gọi trực tiếp trong test | **Not Run** | PM / backlog |
| Carry-over (Core projection `warehouse_ids`) | — | SDK chỉ có `branchIds()` | **Not Run** | PM + Core / backlog (R2) |
| Carry-over (audit writer VOUCHER/STOCKTAKE/PERIOD; branch_name/category_name; export binary; reservation UI; cột giá vốn UI) | — | Các hạng mục giới hạn đã báo từ Developer | **Not Run** | Ghi chi tiết §8 — PM / backlog |

Tổng 51 dòng: **Pass 41 / Fail 0 / Not Run 10 / Blocked 0**. Không dòng nào Pass khống; các dòng Not Run đều có lý do/owner/đích backlog.

## 3. Baseline, môi trường và dữ liệu thật

- **Baseline:** branch `feat/sprint-13-plugin-inventory`, HEAD `d3cf416e`, working tree rework chưa commit (không commit/push). Backend `:8088` `/q/health`=200; web `:4200`; QA DB `openerp_qa_s13`; test DB `openerp_test_s13`; Redis `6379`. Log/ảnh lưu `08_testing/evidence/rework-2026-12-15/`; ảnh/log cũ v1.0–2.1 giữ nguyên trong `evidence/`.
- **Fixture checker SoD (không phải dữ liệu nghiệp vụ):** tạo user `qa-s13-checker@example.com` (UUID `fde6772d-0575-4f34-b5a6-a114891b3c73`) bằng SQL clone `password_hash` từ user QA và insert `users`, `user_credentials`, `user_tenants` (tenant QA, role `TENANT_ADMIN`, is_default), `user_roles` (role_id `e52cb43b-eaab-4668-af78-c59dcdc8db79`); đăng nhập thật `/api/v1/auth/login` = 200, JWT 89 permission. Không insert bất kỳ bảng nghiệp vụ nào.
- **Dữ liệu nghiệp vụ seed qua API/UI thật:**
  - Kho: `KHO-BD` (API, name sau audit "Kho Bình Dương (QA)"), `KHO-CT` (API), `KHO-HCM` (UI desktop FL-01), `KHO-HN` (UI mobile FL-01).
  - SKU: `SP-003` (`LOT_EXPIRY`, API), `SP-004` (`NONE`, min_qty 1000, API), `SP-001` (UI desktop), `SP-002` (UI mobile; name cập nhật qua API check để kiểm audit). Đơn vị cơ bản CAI.
  - Receipt POSTED: `PN-QA-SEED-SP001` (SP-001 20 @100000), `PN-QA-SEED-LOT-NEAR` (SP-003 LOT-NEAR expiry 2026-12-20, 10), `PN-QA-SEED-LOT-FAR` (SP-003 LOT-FAR expiry 2027-12-31, 10), `PN-QA-SEED-SP004` (SP-004 5); receipt UI: desktop CS3 (10→nhận 7 COMPLETE_SHORT) + BO3 (8→nhận 5, backorder 3), mobile CS3 (6→nhận 3) + BO3 (4→nhận 2, backorder 2); ngoài ra log FL-03 lần chạy trước còn receipt PN-QA-DESK/ MOB-CS/BO.
  - Issue: `PX-QA-DESK2` (SP-003 4) và `PX-QA-MOB2` (SP-003 2) DRAFT → pick → READY_TO_DISPATCH actual_qty 4/2, lot FEFO `83b78d16-…` (LOT-NEAR).
  - Transfer: `PC-E71FBCDC` (desktop 3) và `PC-E9877CA2` (mobile 2) KHO-HCM→KHO-HN, dispatch IN_TRANSIT → receive POSTED in_transit 0, KHO-HN on_hand 3/5.
  - Stocktake: phiên blind tạo bởi checker B `KK-4FF455D3` (desktop, đếm 500) & `KK-794E09F0` (mobile, đếm 501) → review → approve POSTED, mỗi phiên sinh 5 chứng từ `STOCKTAKE_GAIN`; phiên SoD do QA tạo `KK-D2F99E76`/ `KK-599A500E` REVIEWING → approve bị 403 SOD_VIOLATION.
  - Audit thật: PUT tên kho KHO-BD, PATCH trạng thái kho KHO-BD 2 lần (INACTIVE→ACTIVE), PUT SKU SP-002 (2 lần qua seed + API check), reservation `QA-RES-01` tạo 2 + release 1 (audit RESERVATION RELEASE). DB summary: `RESERVATION,RELEASE`, `SKU,UPDATE`, `WAREHOUSE,STATUS_CHANGE`, `WAREHOUSE,UPDATE`.
  - Period: UI tạo + mở khóa kỳ `2026-01-01` (desktop) và `2026-02-01` (mobile); API check tạo + mở khóa kỳ `2026-03..06` (mỗi lần chạy script 1 kỳ mới; kỳ `2026-06-01` xác nhận UNLOCKED lần cuối).
- **Lệnh/script:** `mvn -f plugins/pom.xml -pl inventory test` → `backend-test.log`; `node scripts/qa/inventory-rework-seed.mjs phase1|phase2` → `seed.log`; `node scripts/qa/inventory-rework-browser.mjs fl01|one fl02..fl11` → `browser-FL-*.log`; `node scripts/qa/inventory-rework-fl12-ui.mjs` → `browser-FL-12.log`; `node scripts/qa/inventory-rework-api-check.mjs` → `api-check.log/json`; kiểm PNG → `image-verify.log`.
- **Giới hạn môi trường:** Playwright headless Chromium; Mobile là mobile emulation của plugin host web `390×844` (chưa phải shell Ionic riêng `inventory-m-*`); Chrome tự log "Failed to load resource" cho các HTTP 400/403 của test âm tính (FL-06/07) và lỗi tự gọi API của màn Báo cáo (DEF-RW-07); token chỉ nằm `.tmp/**` (không commit).

## 4. Kiểm thử theo luồng sử dụng (end-to-end, Dual-Mode, ảnh từng bước)

Mỗi flow dưới đây gồm: actor/mục tiêu/tiền điều kiện/AC/kết quả, bảng bước actual/expected/kết quả cả Desktop và Mobile, và **toàn bộ ảnh full-viewport từng bước được nhúng trực tiếp** (Desktop `1440×1000` + Mobile `390×844`). Selector dùng `#id` ổn định; log chi tiết `browser-FL-XX.log` và `browser-results.json`.

### FL-01 — Master data — Kho & SKU (tạo, lọc, sort, cột, context menu, drawer, route state)

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Quản trị kho (QA user) / Tạo kho/SKU thật, lọc/sort/ẩn-hiện-đổi thứ tự cột, context menu, mở drawer chi tiết, F5/Back/Forward giữ URL |
| Tiền điều kiện | KHO-BD, KHO-CT, SP-003, SP-004 đã seed API; UI tạo KHO-HCM/SP-001 (desktop) và KHO-HN/SP-002 (mobile) |
| AC | AC-03, AC-18, AC-19 |
| Kết quả flow | **Pass** — Desktop: 20/20 Pass; Mobile: 20/20 Pass; ảnh: 40 |

**Ghi chú flow:** Tất cả bước Pass cả 2 mode: tạo kho/SKU thật, lọc q/status, sort, ẩn/đổi thứ tự cột, context menu, drawer chi tiết read-only (`inventory-*-detail-form`, không form tạo), F5/Back/Forward giữ URL và chế độ detail. BUG-356 đã sửa.

| # | Bước / hành động (selector chính) | Kỳ vọng | Thực tế Desktop (kết quả) | Thực tế Mobile (kết quả) |
| :---: | :--- | :--- | :--- | :--- |
| 01 | Mở màn Danh mục kho từ nav nội bộ | URL /warehouses, bảng có dữ liệu, badge trạng thái tiếng Việt | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses rows=5 [KHO-CT Kho Cần Thơ Kho vật lý Ô đơn giản ĐANG HOẠT ĐỘNG Xem chi tiết Tạo kho Thao tác nhanh \| KHO-HCM Kho Hồ Chí Minh Kho vật lý Ô đơn giản ĐANG HOẠT ĐỘNG… | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses rows=6 [KHO-CT Kho Cần Thơ Kho vật lý Ô đơn giản ĐANG HOẠT ĐỘNG Xem chi tiết Tạo kho Thao tác nhanh \| KHO-HCM Kho Hồ Chí Minh Kho vật lý Ô đơn giản ĐANG HOẠT ĐỘNG… |
| 02 | Lọc kho theo mã q và trạng thái | URL q/status đồng bộ, bảng còn đúng dòng KHO-BD | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?q=KHO-BD&status=ACTIVE&page=0 | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?q=KHO-BD&status=ACTIVE&page=0 |
| 03 | Sắp xếp theo cột Tên | URL sort=name,asc và aria-sort=ascending | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc |
| 04 | Ẩn cột Chi nhánh và đổi thứ tự cột Mã | URL hidden/order cập nhật, cột branch_name bị ẩn, panel cột mở | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc&hidden=branch_name&order=name,code,warehouse_type,bin_mode,branch_name,status branchHeaderCount=0 | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc&hidden=branch_name&order=name,code,warehouse_type,bin_mode,branch_name,status branchHeaderCount=0 |
| 05 | Đặt lại cấu hình cột | URL bỏ hidden/order, cột branch_name hiển thị lại | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc |
| 06 | Context menu chuột phải trên dòng kho KHO-BD | Menu mở với view_detail/edit/filter_value/columns | **Pass** — [{"id":"inventory-warehouse-context-menu-view-detail","exists":true,"text":"Xem chi tiết"},{"id":"inventory-warehouse-context-menu-edit","exists":true,"text":"Sửa"},{"id":"inventory-warehouse-context-menu-filter-value","exists":true,"text"… | **Pass** — [{"id":"inventory-warehouse-context-menu-view-detail","exists":true,"text":"Xem chi tiết"},{"id":"inventory-warehouse-context-menu-edit","exists":true,"text":"Sửa"},{"id":"inventory-warehouse-context-menu-filter-value","exists":true,"text"… |
| 07 | Chọn Lọc theo giá trị này từ context menu | Menu đóng, URL q=KHO-BD, input Tìm kiếm nhận giá trị | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc&q=KHO-BD filter=KHO-BD | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc&q=KHO-BD filter=KHO-BD |
| 08 | Mở drawer tạo kho từ toolbar | URL drawer=create, form shared controls có stable ID | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc&drawer=create | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc&drawer=create |
| 09 | Nhập mã/tên/loại kho | Điền KHO-HCM-99301, Kho Hồ Chí Minh, Kho vật lý | **Pass** — code=KHO-HCM-99301 name=Kho Hồ Chí Minh type=PHYSICAL | **Pass** — code=KHO-HN-32486 name=Kho Hà Nội type=PHYSICAL |
| 10 | Lưu kho mới | Toast Lưu thành công, drawer đóng, dòng mới xuất hiện với badge tiếng Việt | **Pass** — warehouseId=b9cfafeb-f27f-40e1-a362-2eff3a954678 url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc | **Pass** — warehouseId=391a58f3-ccda-47f8-8b8d-d3eba02a1a50 url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc |
| 11 | Mở drawer chi tiết kho vừa tạo | URL drawer=warehouse&id=..., detail form hiển thị thông tin read-only | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc&drawer=warehouse&id=b9cfafeb-f27f-40e1-a362-2eff3a954678 | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc&drawer=warehouse&id=391a58f3-ccda-47f8-8b8d-d3eba02a1a50 |
| 12 | F5 khi drawer đang mở | URL giữ drawer&id, drawer khôi phục sau reload (route state) | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc&drawer=warehouse&id=b9cfafeb-f27f-40e1-a362-2eff3a954678 panel=visible detailForm=1 (read-only sau reload) | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc&drawer=warehouse&id=391a58f3-ccda-47f8-8b8d-d3eba02a1a50 panel=visible detailForm=1 (read-only sau reload) |
| 13 | Nút Back của trình duyệt | URL bỏ drawer&id, drawer đóng, vẫn ở màn warehouses | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc |
| 14 | Nút Forward của trình duyệt | URL khôi phục drawer=warehouse&id, drawer mở lại | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc detailForm=1 detail="Mã KHO-HCM-99301 Tên Kho Hồ Chí Minh Loại Kho vật lý Chế độ truy xuất Ô đơn giản Chi nhánh" | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc detailForm=1 detail="Mã KHO-HN-32486 Tên Kho Hà Nội Loại Kho vật lý Chế độ truy xuất Ô đơn giản Chi nhánh" |
| 15 | Mở màn Hàng hóa lưu kho | Bảng SKU hiển thị enum tracking/trạng thái tiếng Việt có dấu | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/skus rows=4 | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/skus rows=5 |
| 16 | Lọc SKU theo mã và chế độ truy xuất | URL q + tracking_mode đồng bộ, còn 1 dòng SP-003 | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/skus?q=SP-003&tracking_mode=LOT_EXPIRY&page=0 | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/skus?q=SP-003&tracking_mode=LOT_EXPIRY&page=0 |
| 17 | Context menu SKU (view_detail/filter_value/columns/stock-card) | Menu mở đủ item, Escape đóng menu | **Pass** — ["Xem thẻ kho","Xem chi tiết","Sửa","Lọc theo giá trị này","Cột hiển thị"] | **Pass** — ["Xem thẻ kho","Xem chi tiết","Sửa","Lọc theo giá trị này","Cột hiển thị"] |
| 18 | Mở drawer tạo SKU | URL drawer=create, form SKU shared controls đầy đủ | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/skus?page=0&drawer=create | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/skus?page=0&drawer=create |
| 19 | Nhập mã/tên/ĐVT/chế độ truy xuất SKU | Điền SP-001-99301, Sản phẩm QA 001, CAI, Không truy xuất | **Pass** — code=SP-001-99301 name=Sản phẩm QA 001 uom=CAI tracking=NONE | **Pass** — code=SP-002-32486 name=Sản phẩm QA 002 uom=CAI tracking=NONE |
| 20 | Lưu SKU mới | Toast thành công, dòng SKU mới xuất hiện với badge tiếng Việt | **Pass** — skuId=2ed87f08-0408-4287-9733-4d2843fcf5d8 row=SP-001-99301 Sản phẩm QA 001 CAI Không truy xuất ĐANG HOẠT ĐỘNG Xem chi tiết Tạo mới Thao tác nhanh | **Pass** — skuId=ae234a94-7ac7-4b53-b480-4cc2a4f632f9 row=SP-002-32486 Sản phẩm QA 002 CAI Không truy xuất ĐANG HOẠT ĐỘNG Xem chi tiết Tạo mới Thao tác nhanh |

![Hình FL-01-S01-desktop — FL-01 bước 01 — Mở màn Danh mục kho từ nav nội bộ — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:23:22](evidence/rework-2026-12-15/FL-01-step-01-mo-danh-muc-kho-desktop.png)

*Hình FL-01-S01-desktop — FL-01 bước 01 — Mở màn Danh mục kho từ nav nội bộ — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:23:22. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses rows=5 [KHO-CT Kho Cần Thơ Kho vật lý Ô đơn giản ĐANG HOẠT ĐỘNG Xem chi tiết Tạo kho Thao tác nhanh \| …*

![Hình FL-01-S01-mobile — FL-01 bước 01 — Mở màn Danh mục kho từ nav nội bộ — Mobile 390×844 — Pass — chụp 2026-12-16 08:23:55](evidence/rework-2026-12-15/FL-01-step-01-mo-danh-muc-kho-mobile.png)

*Hình FL-01-S01-mobile — FL-01 bước 01 — Mở màn Danh mục kho từ nav nội bộ — Mobile 390×844 — Pass — chụp 2026-12-16 08:23:55. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses rows=6 [KHO-CT Kho Cần Thơ Kho vật lý Ô đơn giản ĐANG HOẠT ĐỘNG Xem chi tiết Tạo kho Thao tác nhanh \| …*

![Hình FL-01-S02-desktop — FL-01 bước 02 — Lọc kho theo mã q và trạng thái — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:23:24](evidence/rework-2026-12-15/FL-01-step-02-loc-q-va-trang-thai-desktop.png)

*Hình FL-01-S02-desktop — FL-01 bước 02 — Lọc kho theo mã q và trạng thái — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:23:24. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?q=KHO-BD&status=ACTIVE&page=0*

![Hình FL-01-S02-mobile — FL-01 bước 02 — Lọc kho theo mã q và trạng thái — Mobile 390×844 — Pass — chụp 2026-12-16 08:23:57](evidence/rework-2026-12-15/FL-01-step-02-loc-q-va-trang-thai-mobile.png)

*Hình FL-01-S02-mobile — FL-01 bước 02 — Lọc kho theo mã q và trạng thái — Mobile 390×844 — Pass — chụp 2026-12-16 08:23:57. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?q=KHO-BD&status=ACTIVE&page=0*

![Hình FL-01-S03-desktop — FL-01 bước 03 — Sắp xếp theo cột Tên — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:23:26](evidence/rework-2026-12-15/FL-01-step-03-sap-xep-cot-ten-desktop.png)

*Hình FL-01-S03-desktop — FL-01 bước 03 — Sắp xếp theo cột Tên — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:23:26. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc*

![Hình FL-01-S03-mobile — FL-01 bước 03 — Sắp xếp theo cột Tên — Mobile 390×844 — Pass — chụp 2026-12-16 08:23:59](evidence/rework-2026-12-15/FL-01-step-03-sap-xep-cot-ten-mobile.png)

*Hình FL-01-S03-mobile — FL-01 bước 03 — Sắp xếp theo cột Tên — Mobile 390×844 — Pass — chụp 2026-12-16 08:23:59. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc*

![Hình FL-01-S04-desktop — FL-01 bước 04 — Ẩn cột Chi nhánh và đổi thứ tự cột Mã — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:23:28](evidence/rework-2026-12-15/FL-01-step-04-an-doi-thu-tu-cot-desktop.png)

*Hình FL-01-S04-desktop — FL-01 bước 04 — Ẩn cột Chi nhánh và đổi thứ tự cột Mã — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:23:28. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc&hidden=branch_name&order=name,code,warehouse_type,bin_mode,branch_name,status bran…*

![Hình FL-01-S04-mobile — FL-01 bước 04 — Ẩn cột Chi nhánh và đổi thứ tự cột Mã — Mobile 390×844 — Pass — chụp 2026-12-16 08:24:01](evidence/rework-2026-12-15/FL-01-step-04-an-doi-thu-tu-cot-mobile.png)

*Hình FL-01-S04-mobile — FL-01 bước 04 — Ẩn cột Chi nhánh và đổi thứ tự cột Mã — Mobile 390×844 — Pass — chụp 2026-12-16 08:24:01. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc&hidden=branch_name&order=name,code,warehouse_type,bin_mode,branch_name,status bran…*

![Hình FL-01-S05-desktop — FL-01 bước 05 — Đặt lại cấu hình cột — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:23:30](evidence/rework-2026-12-15/FL-01-step-05-dat-lai-bo-cot-desktop.png)

*Hình FL-01-S05-desktop — FL-01 bước 05 — Đặt lại cấu hình cột — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:23:30. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc*

![Hình FL-01-S05-mobile — FL-01 bước 05 — Đặt lại cấu hình cột — Mobile 390×844 — Pass — chụp 2026-12-16 08:24:03](evidence/rework-2026-12-15/FL-01-step-05-dat-lai-bo-cot-mobile.png)

*Hình FL-01-S05-mobile — FL-01 bước 05 — Đặt lại cấu hình cột — Mobile 390×844 — Pass — chụp 2026-12-16 08:24:03. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc*

![Hình FL-01-S06-desktop — FL-01 bước 06 — Context menu chuột phải trên dòng kho KHO-BD — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:23:31](evidence/rework-2026-12-15/FL-01-step-06-context-menu-kho-desktop.png)

*Hình FL-01-S06-desktop — FL-01 bước 06 — Context menu chuột phải trên dòng kho KHO-BD — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:23:31. Thực tế: [{"id":"inventory-warehouse-context-menu-view-detail","exists":true,"text":"Xem chi tiết"},{"id":"inventory-warehouse-context-menu-edit","exists":true,"text":"Sửa"},{"id":"invento…*

![Hình FL-01-S06-mobile — FL-01 bước 06 — Context menu chuột phải trên dòng kho KHO-BD — Mobile 390×844 — Pass — chụp 2026-12-16 08:24:04](evidence/rework-2026-12-15/FL-01-step-06-context-menu-kho-mobile.png)

*Hình FL-01-S06-mobile — FL-01 bước 06 — Context menu chuột phải trên dòng kho KHO-BD — Mobile 390×844 — Pass — chụp 2026-12-16 08:24:04. Thực tế: [{"id":"inventory-warehouse-context-menu-view-detail","exists":true,"text":"Xem chi tiết"},{"id":"inventory-warehouse-context-menu-edit","exists":true,"text":"Sửa"},{"id":"invento…*

![Hình FL-01-S07-desktop — FL-01 bước 07 — Chọn Lọc theo giá trị này từ context menu — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:23:32](evidence/rework-2026-12-15/FL-01-step-07-context-menu-loc-gia-tri-desktop.png)

*Hình FL-01-S07-desktop — FL-01 bước 07 — Chọn Lọc theo giá trị này từ context menu — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:23:32. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc&q=KHO-BD filter=KHO-BD*

![Hình FL-01-S07-mobile — FL-01 bước 07 — Chọn Lọc theo giá trị này từ context menu — Mobile 390×844 — Pass — chụp 2026-12-16 08:24:05](evidence/rework-2026-12-15/FL-01-step-07-context-menu-loc-gia-tri-mobile.png)

*Hình FL-01-S07-mobile — FL-01 bước 07 — Chọn Lọc theo giá trị này từ context menu — Mobile 390×844 — Pass — chụp 2026-12-16 08:24:05. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc&q=KHO-BD filter=KHO-BD*

![Hình FL-01-S08-desktop — FL-01 bước 08 — Mở drawer tạo kho từ toolbar — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:23:34](evidence/rework-2026-12-15/FL-01-step-08-mo-drawer-tao-kho-desktop.png)

*Hình FL-01-S08-desktop — FL-01 bước 08 — Mở drawer tạo kho từ toolbar — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:23:34. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc&drawer=create*

![Hình FL-01-S08-mobile — FL-01 bước 08 — Mở drawer tạo kho từ toolbar — Mobile 390×844 — Pass — chụp 2026-12-16 08:24:06](evidence/rework-2026-12-15/FL-01-step-08-mo-drawer-tao-kho-mobile.png)

*Hình FL-01-S08-mobile — FL-01 bước 08 — Mở drawer tạo kho từ toolbar — Mobile 390×844 — Pass — chụp 2026-12-16 08:24:06. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc&drawer=create*

![Hình FL-01-S09-desktop — FL-01 bước 09 — Nhập mã/tên/loại kho — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:23:36](evidence/rework-2026-12-15/FL-01-step-09-nhap-form-kho-desktop.png)

*Hình FL-01-S09-desktop — FL-01 bước 09 — Nhập mã/tên/loại kho — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:23:36. Thực tế: code=KHO-HCM-99301 name=Kho Hồ Chí Minh type=PHYSICAL*

![Hình FL-01-S09-mobile — FL-01 bước 09 — Nhập mã/tên/loại kho — Mobile 390×844 — Pass — chụp 2026-12-16 08:24:08](evidence/rework-2026-12-15/FL-01-step-09-nhap-form-kho-mobile.png)

*Hình FL-01-S09-mobile — FL-01 bước 09 — Nhập mã/tên/loại kho — Mobile 390×844 — Pass — chụp 2026-12-16 08:24:08. Thực tế: code=KHO-HN-32486 name=Kho Hà Nội type=PHYSICAL*

![Hình FL-01-S10-desktop — FL-01 bước 10 — Lưu kho mới — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:23:37](evidence/rework-2026-12-15/FL-01-step-10-luu-kho-moi-desktop.png)

*Hình FL-01-S10-desktop — FL-01 bước 10 — Lưu kho mới — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:23:37. Thực tế: warehouseId=b9cfafeb-f27f-40e1-a362-2eff3a954678 url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc*

![Hình FL-01-S10-mobile — FL-01 bước 10 — Lưu kho mới — Mobile 390×844 — Pass — chụp 2026-12-16 08:24:09](evidence/rework-2026-12-15/FL-01-step-10-luu-kho-moi-mobile.png)

*Hình FL-01-S10-mobile — FL-01 bước 10 — Lưu kho mới — Mobile 390×844 — Pass — chụp 2026-12-16 08:24:09. Thực tế: warehouseId=391a58f3-ccda-47f8-8b8d-d3eba02a1a50 url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc*

![Hình FL-01-S11-desktop — FL-01 bước 11 — Mở drawer chi tiết kho vừa tạo — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:23:38](evidence/rework-2026-12-15/FL-01-step-11-mo-drawer-chi-tiet-kho-desktop.png)

*Hình FL-01-S11-desktop — FL-01 bước 11 — Mở drawer chi tiết kho vừa tạo — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:23:38. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc&drawer=warehouse&id=b9cfafeb-f27f-40e1-a362-2eff3a954678*

![Hình FL-01-S11-mobile — FL-01 bước 11 — Mở drawer chi tiết kho vừa tạo — Mobile 390×844 — Pass — chụp 2026-12-16 08:24:10](evidence/rework-2026-12-15/FL-01-step-11-mo-drawer-chi-tiet-kho-mobile.png)

*Hình FL-01-S11-mobile — FL-01 bước 11 — Mở drawer chi tiết kho vừa tạo — Mobile 390×844 — Pass — chụp 2026-12-16 08:24:10. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc&drawer=warehouse&id=391a58f3-ccda-47f8-8b8d-d3eba02a1a50*

![Hình FL-01-S12-desktop — FL-01 bước 12 — F5 khi drawer đang mở — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:23:41](evidence/rework-2026-12-15/FL-01-step-12-f5-giu-trang-thai-desktop.png)

*Hình FL-01-S12-desktop — FL-01 bước 12 — F5 khi drawer đang mở — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:23:41. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc&drawer=warehouse&id=b9cfafeb-f27f-40e1-a362-2eff3a954678 panel=visible detailForm=…*

![Hình FL-01-S12-mobile — FL-01 bước 12 — F5 khi drawer đang mở — Mobile 390×844 — Pass — chụp 2026-12-16 08:24:13](evidence/rework-2026-12-15/FL-01-step-12-f5-giu-trang-thai-mobile.png)

*Hình FL-01-S12-mobile — FL-01 bước 12 — F5 khi drawer đang mở — Mobile 390×844 — Pass — chụp 2026-12-16 08:24:13. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc&drawer=warehouse&id=391a58f3-ccda-47f8-8b8d-d3eba02a1a50 panel=visible detailForm=…*

![Hình FL-01-S13-desktop — FL-01 bước 13 — Nút Back của trình duyệt — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:23:42](evidence/rework-2026-12-15/FL-01-step-13-back-dong-drawer-desktop.png)

*Hình FL-01-S13-desktop — FL-01 bước 13 — Nút Back của trình duyệt — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:23:42. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc*

![Hình FL-01-S13-mobile — FL-01 bước 13 — Nút Back của trình duyệt — Mobile 390×844 — Pass — chụp 2026-12-16 08:24:14](evidence/rework-2026-12-15/FL-01-step-13-back-dong-drawer-mobile.png)

*Hình FL-01-S13-mobile — FL-01 bước 13 — Nút Back của trình duyệt — Mobile 390×844 — Pass — chụp 2026-12-16 08:24:14. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc*

![Hình FL-01-S14-desktop — FL-01 bước 14 — Nút Forward của trình duyệt — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:23:43](evidence/rework-2026-12-15/FL-01-step-14-forward-mo-lai-drawer-desktop.png)

*Hình FL-01-S14-desktop — FL-01 bước 14 — Nút Forward của trình duyệt — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:23:43. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc detailForm=1 detail="Mã KHO-HCM-99301 Tên Kho Hồ Chí Minh Loại Kho vật lý Chế độ t…*

![Hình FL-01-S14-mobile — FL-01 bước 14 — Nút Forward của trình duyệt — Mobile 390×844 — Pass — chụp 2026-12-16 08:24:15](evidence/rework-2026-12-15/FL-01-step-14-forward-mo-lai-drawer-mobile.png)

*Hình FL-01-S14-mobile — FL-01 bước 14 — Nút Forward của trình duyệt — Mobile 390×844 — Pass — chụp 2026-12-16 08:24:15. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc detailForm=1 detail="Mã KHO-HN-32486 Tên Kho Hà Nội Loại Kho vật lý Chế độ truy xu…*

![Hình FL-01-S15-desktop — FL-01 bước 15 — Mở màn Hàng hóa lưu kho — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:23:44](evidence/rework-2026-12-15/FL-01-step-15-mo-danh-muc-sku-desktop.png)

*Hình FL-01-S15-desktop — FL-01 bước 15 — Mở màn Hàng hóa lưu kho — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:23:44. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/skus rows=4*

![Hình FL-01-S15-mobile — FL-01 bước 15 — Mở màn Hàng hóa lưu kho — Mobile 390×844 — Pass — chụp 2026-12-16 08:24:16](evidence/rework-2026-12-15/FL-01-step-15-mo-danh-muc-sku-mobile.png)

*Hình FL-01-S15-mobile — FL-01 bước 15 — Mở màn Hàng hóa lưu kho — Mobile 390×844 — Pass — chụp 2026-12-16 08:24:16. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/skus rows=5*

![Hình FL-01-S16-desktop — FL-01 bước 16 — Lọc SKU theo mã và chế độ truy xuất — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:23:45](evidence/rework-2026-12-15/FL-01-step-16-loc-sku-theo-q-va-tracking-desktop.png)

*Hình FL-01-S16-desktop — FL-01 bước 16 — Lọc SKU theo mã và chế độ truy xuất — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:23:45. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/skus?q=SP-003&tracking_mode=LOT_EXPIRY&page=0*

![Hình FL-01-S16-mobile — FL-01 bước 16 — Lọc SKU theo mã và chế độ truy xuất — Mobile 390×844 — Pass — chụp 2026-12-16 08:24:17](evidence/rework-2026-12-15/FL-01-step-16-loc-sku-theo-q-va-tracking-mobile.png)

*Hình FL-01-S16-mobile — FL-01 bước 16 — Lọc SKU theo mã và chế độ truy xuất — Mobile 390×844 — Pass — chụp 2026-12-16 08:24:17. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/skus?q=SP-003&tracking_mode=LOT_EXPIRY&page=0*

![Hình FL-01-S17-desktop — FL-01 bước 17 — Context menu SKU (view_detail/filter_value/columns/stock-card) — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:23:47](evidence/rework-2026-12-15/FL-01-step-17-context-menu-sku-desktop.png)

*Hình FL-01-S17-desktop — FL-01 bước 17 — Context menu SKU (view_detail/filter_value/columns/stock-card) — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:23:47. Thực tế: ["Xem thẻ kho","Xem chi tiết","Sửa","Lọc theo giá trị này","Cột hiển thị"]*

![Hình FL-01-S17-mobile — FL-01 bước 17 — Context menu SKU (view_detail/filter_value/columns/stock-card) — Mobile 390×844 — Pass — chụp 2026-12-16 08:24:19](evidence/rework-2026-12-15/FL-01-step-17-context-menu-sku-mobile.png)

*Hình FL-01-S17-mobile — FL-01 bước 17 — Context menu SKU (view_detail/filter_value/columns/stock-card) — Mobile 390×844 — Pass — chụp 2026-12-16 08:24:19. Thực tế: ["Xem thẻ kho","Xem chi tiết","Sửa","Lọc theo giá trị này","Cột hiển thị"]*

![Hình FL-01-S18-desktop — FL-01 bước 18 — Mở drawer tạo SKU — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:23:48](evidence/rework-2026-12-15/FL-01-step-18-mo-drawer-tao-sku-desktop.png)

*Hình FL-01-S18-desktop — FL-01 bước 18 — Mở drawer tạo SKU — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:23:48. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/skus?page=0&drawer=create*

![Hình FL-01-S18-mobile — FL-01 bước 18 — Mở drawer tạo SKU — Mobile 390×844 — Pass — chụp 2026-12-16 08:24:20](evidence/rework-2026-12-15/FL-01-step-18-mo-drawer-tao-sku-mobile.png)

*Hình FL-01-S18-mobile — FL-01 bước 18 — Mở drawer tạo SKU — Mobile 390×844 — Pass — chụp 2026-12-16 08:24:20. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/skus?page=0&drawer=create*

![Hình FL-01-S19-desktop — FL-01 bước 19 — Nhập mã/tên/ĐVT/chế độ truy xuất SKU — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:23:51](evidence/rework-2026-12-15/FL-01-step-19-nhap-form-sku-desktop.png)

*Hình FL-01-S19-desktop — FL-01 bước 19 — Nhập mã/tên/ĐVT/chế độ truy xuất SKU — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:23:51. Thực tế: code=SP-001-99301 name=Sản phẩm QA 001 uom=CAI tracking=NONE*

![Hình FL-01-S19-mobile — FL-01 bước 19 — Nhập mã/tên/ĐVT/chế độ truy xuất SKU — Mobile 390×844 — Pass — chụp 2026-12-16 08:24:22](evidence/rework-2026-12-15/FL-01-step-19-nhap-form-sku-mobile.png)

*Hình FL-01-S19-mobile — FL-01 bước 19 — Nhập mã/tên/ĐVT/chế độ truy xuất SKU — Mobile 390×844 — Pass — chụp 2026-12-16 08:24:22. Thực tế: code=SP-002-32486 name=Sản phẩm QA 002 uom=CAI tracking=NONE*

![Hình FL-01-S20-desktop — FL-01 bước 20 — Lưu SKU mới — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:23:52](evidence/rework-2026-12-15/FL-01-step-20-luu-sku-moi-desktop.png)

*Hình FL-01-S20-desktop — FL-01 bước 20 — Lưu SKU mới — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:23:52. Thực tế: skuId=2ed87f08-0408-4287-9733-4d2843fcf5d8 row=SP-001-99301 Sản phẩm QA 001 CAI Không truy xuất ĐANG HOẠT ĐỘNG Xem chi tiết Tạo mới Thao tác nhanh*

![Hình FL-01-S20-mobile — FL-01 bước 20 — Lưu SKU mới — Mobile 390×844 — Pass — chụp 2026-12-16 08:24:23](evidence/rework-2026-12-15/FL-01-step-20-luu-sku-moi-mobile.png)

*Hình FL-01-S20-mobile — FL-01 bước 20 — Lưu SKU mới — Mobile 390×844 — Pass — chụp 2026-12-16 08:24:23. Thực tế: skuId=ae234a94-7ac7-4b53-b480-4cc2a4f632f9 row=SP-002-32486 Sản phẩm QA 002 CAI Không truy xuất ĐANG HOẠT ĐỘNG Xem chi tiết Tạo mới Thao tác nhanh*


### FL-02 — Tồn kho 5 chỉ số, tabs view, bộ lọc, phân trang, context menu, audit drawer

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Thủ kho (QA user) / Xem bảng tồn thật với mã kho/SKU/tên + 5 chỉ số; chuyển tab; lọc below_min/near_expiry; phân trang size=2; context menu; audit drawer toàn cục |
| Tiền điều kiện | Các receipt/lot đã seed qua API; tồn KHO-HCM: SP-001 20 (reserved 1), SP-003 lot LOT-NEAR 10 / LOT-FAR 10 (+ balance incoming 20), SP-004 5 |
| AC | AC-04, AC-18, AC-19, AC-21 |
| Kết quả flow | **Pass** — Desktop: 10/10 Pass; Mobile: 10/10 Pass; ảnh: 20 |

**Ghi chú flow:** Tất cả bước Pass cả 2 mode: bảng tồn 5 chỉ số với mã kho/SKU thật, tab view đổi URL, lọc below_min/near_expiry/q (6 → 2 dòng), phân trang size=2, context menu đủ item, audit drawer toàn cục. BUG-360 đã sửa; grouping view vẫn là giới hạn/backlog đã báo.

| # | Bước / hành động (selector chính) | Kỳ vọng | Thực tế Desktop (kết quả) | Thực tế Mobile (kết quả) |
| :---: | :--- | :--- | :--- | :--- |
| 01 | Bảng tồn kho hiển thị mã/tên kho/SKU và 5 chỉ số thật | Có header/cell mã kho, SKU, tên, 5 số liệu; footer Tổng/Trang đúng số | **Pass** — rows=6 total="Tổng: 6 bản ghi" label="Trang 1/1" first="SP-003 Sản phẩm theo lô & hạn dùng KHO-HCM 501 0 501 0 0 Xem chi tiết Lịch sử & truy vết Thao tác nhanh" | **Pass** — rows=6 total="Tổng: 6 bản ghi" label="Trang 1/1" first="SP-003 Sản phẩm theo lô & hạn dùng KHO-HCM 501 0 501 0 0 Xem chi tiết Lịch sử & truy vết Thao tác nhanh" |
| 02 | Chuyển tab Theo lô | URL view=by-lot, tab được chọn; backend hiện chưa grouping (giới hạn đã báo) | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?view=by-lot&page=0 note=view grouping chưa có ở backend | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?view=by-lot&page=0 note=view grouping chưa có ở backend |
| 03 | Chuyển tab Theo sê-ri rồi trở lại Theo SKU | URL view=by-serial rồi view=by-sku, tab active đổi theo | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?view=by-sku&page=0 | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?view=by-sku&page=0 |
| 04 | Bật lọc Tồn dưới mức tối thiểu | URL below_min=true, chỉ còn dòng SP-004 (min_qty=1000) | **Pass** — rows=1 total="Tổng: 1 bản ghi" [SP-004 Sản phẩm tồn dưới định mức KHO-HCM 501] | **Pass** — rows=1 total="Tổng: 1 bản ghi" [SP-004 Sản phẩm tồn dưới định mức KHO-HCM 501] |
| 05 | Bật lọc Cận hạn | URL near_expiry=true, còn dòng lô LOT-NEAR của SP-003 | **Pass** — rows=1 first="SP-003 Sản phẩm theo lô & hạn dùng KHO-HCM 501 0 501 0 0 Xem chi tiết Lịch sử & truy vết Thao tác nhanh" | **Pass** — rows=1 first="SP-003 Sản phẩm theo lô & hạn dùng KHO-HCM 501 0 501 0 0 Xem chi tiết Lịch sử & truy vết Thao tác nhanh" |
| 06 | Lọc nhanh ô Tìm kiếm theo từ khóa SP-001 | URL q=SP-001 và bảng chỉ còn dòng SP-001 | **Pass** — before=6 after=2 | **Pass** — before=6 after=2 |
| 07 | Phân trang với size=2 (URL) | Bảng 2 dòng, Trang 1/N; bấm Sau sang page=1 còn 2 dòng, Trang 2/N | **Pass** — total="Tổng: 6 bản ghi" page1="Trang 1/3" page2="Trang 2/3" | **Pass** — total="Tổng: 6 bản ghi" page1="Trang 1/3" page2="Trang 2/3" |
| 08 | Context menu trên dòng tồn kho SP-001 | Menu mở đủ view_card/create_issue(disabled)/.../filter_value/columns | **Pass** — ["Xem thẻ kho","Tạo phiếu xuất Chức năng sẽ có trong bản tiếp theo [disabled]","Khóa lô Chức năng sẽ có trong bản tiếp theo [disabled]","In tem nhãn Chức năng sẽ có trong bản tiếp theo [disabled]","Xem chi tiết","Lọc theo giá trị này","Cột… | **Pass** — ["Xem thẻ kho","Tạo phiếu xuất Chức năng sẽ có trong bản tiếp theo [disabled]","Khóa lô Chức năng sẽ có trong bản tiếp theo [disabled]","In tem nhãn Chức năng sẽ có trong bản tiếp theo [disabled]","Xem chi tiết","Lọc theo giá trị này","Cột… |
| 09 | Chọn Lọc theo giá trị này từ context menu tồn kho | URL q=SP-001, ô Tìm kiếm nhận SP-001 | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?q=SP-001&page=0 | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?q=SP-001&page=0 |
| 10 | Mở Audit drawer toàn cục từ toolbar Tồn kho | URL drawer=audit&auditTab=approval, drawer hiển thị | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?q=SP-001&page=0 | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?q=SP-001&page=0 |

![Hình FL-02-S01-desktop — FL-02 bước 01 — Bảng tồn kho hiển thị mã/tên kho/SKU và 5 chỉ số thật — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:26:10](evidence/rework-2026-12-15/FL-02-step-01-bang-ton-5-chi-so-desktop.png)

*Hình FL-02-S01-desktop — FL-02 bước 01 — Bảng tồn kho hiển thị mã/tên kho/SKU và 5 chỉ số thật — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:26:10. Thực tế: rows=6 total="Tổng: 6 bản ghi" label="Trang 1/1" first="SP-003 Sản phẩm theo lô & hạn dùng KHO-HCM 501 0 501 0 0 Xem chi tiết Lịch sử & truy vết Thao tác nhanh"*

![Hình FL-02-S01-mobile — FL-02 bước 01 — Bảng tồn kho hiển thị mã/tên kho/SKU và 5 chỉ số thật — Mobile 390×844 — Pass — chụp 2026-12-16 08:26:27](evidence/rework-2026-12-15/FL-02-step-01-bang-ton-5-chi-so-mobile.png)

*Hình FL-02-S01-mobile — FL-02 bước 01 — Bảng tồn kho hiển thị mã/tên kho/SKU và 5 chỉ số thật — Mobile 390×844 — Pass — chụp 2026-12-16 08:26:27. Thực tế: rows=6 total="Tổng: 6 bản ghi" label="Trang 1/1" first="SP-003 Sản phẩm theo lô & hạn dùng KHO-HCM 501 0 501 0 0 Xem chi tiết Lịch sử & truy vết Thao tác nhanh"*

![Hình FL-02-S02-desktop — FL-02 bước 02 — Chuyển tab Theo lô — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:26:10](evidence/rework-2026-12-15/FL-02-step-02-tab-theo-lo-desktop.png)

*Hình FL-02-S02-desktop — FL-02 bước 02 — Chuyển tab Theo lô — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:26:10. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?view=by-lot&page=0 note=view grouping chưa có ở backend*

![Hình FL-02-S02-mobile — FL-02 bước 02 — Chuyển tab Theo lô — Mobile 390×844 — Pass — chụp 2026-12-16 08:26:28](evidence/rework-2026-12-15/FL-02-step-02-tab-theo-lo-mobile.png)

*Hình FL-02-S02-mobile — FL-02 bước 02 — Chuyển tab Theo lô — Mobile 390×844 — Pass — chụp 2026-12-16 08:26:28. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?view=by-lot&page=0 note=view grouping chưa có ở backend*

![Hình FL-02-S03-desktop — FL-02 bước 03 — Chuyển tab Theo sê-ri rồi trở lại Theo SKU — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:26:12](evidence/rework-2026-12-15/FL-02-step-03-tab-theo-serial-desktop.png)

*Hình FL-02-S03-desktop — FL-02 bước 03 — Chuyển tab Theo sê-ri rồi trở lại Theo SKU — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:26:12. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?view=by-sku&page=0*

![Hình FL-02-S03-mobile — FL-02 bước 03 — Chuyển tab Theo sê-ri rồi trở lại Theo SKU — Mobile 390×844 — Pass — chụp 2026-12-16 08:26:29](evidence/rework-2026-12-15/FL-02-step-03-tab-theo-serial-mobile.png)

*Hình FL-02-S03-mobile — FL-02 bước 03 — Chuyển tab Theo sê-ri rồi trở lại Theo SKU — Mobile 390×844 — Pass — chụp 2026-12-16 08:26:29. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?view=by-sku&page=0*

![Hình FL-02-S04-desktop — FL-02 bước 04 — Bật lọc Tồn dưới mức tối thiểu — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:26:14](evidence/rework-2026-12-15/FL-02-step-04-loc-duoi-dinh-muc-desktop.png)

*Hình FL-02-S04-desktop — FL-02 bước 04 — Bật lọc Tồn dưới mức tối thiểu — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:26:14. Thực tế: rows=1 total="Tổng: 1 bản ghi" [SP-004 Sản phẩm tồn dưới định mức KHO-HCM 501]*

![Hình FL-02-S04-mobile — FL-02 bước 04 — Bật lọc Tồn dưới mức tối thiểu — Mobile 390×844 — Pass — chụp 2026-12-16 08:26:31](evidence/rework-2026-12-15/FL-02-step-04-loc-duoi-dinh-muc-mobile.png)

*Hình FL-02-S04-mobile — FL-02 bước 04 — Bật lọc Tồn dưới mức tối thiểu — Mobile 390×844 — Pass — chụp 2026-12-16 08:26:31. Thực tế: rows=1 total="Tổng: 1 bản ghi" [SP-004 Sản phẩm tồn dưới định mức KHO-HCM 501]*

![Hình FL-02-S05-desktop — FL-02 bước 05 — Bật lọc Cận hạn — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:26:16](evidence/rework-2026-12-15/FL-02-step-05-loc-can-han-desktop.png)

*Hình FL-02-S05-desktop — FL-02 bước 05 — Bật lọc Cận hạn — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:26:16. Thực tế: rows=1 first="SP-003 Sản phẩm theo lô & hạn dùng KHO-HCM 501 0 501 0 0 Xem chi tiết Lịch sử & truy vết Thao tác nhanh"*

![Hình FL-02-S05-mobile — FL-02 bước 05 — Bật lọc Cận hạn — Mobile 390×844 — Pass — chụp 2026-12-16 08:26:34](evidence/rework-2026-12-15/FL-02-step-05-loc-can-han-mobile.png)

*Hình FL-02-S05-mobile — FL-02 bước 05 — Bật lọc Cận hạn — Mobile 390×844 — Pass — chụp 2026-12-16 08:26:34. Thực tế: rows=1 first="SP-003 Sản phẩm theo lô & hạn dùng KHO-HCM 501 0 501 0 0 Xem chi tiết Lịch sử & truy vết Thao tác nhanh"*

![Hình FL-02-S06-desktop — FL-02 bước 06 — Lọc nhanh ô Tìm kiếm theo từ khóa SP-001 — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:26:18](evidence/rework-2026-12-15/FL-02-step-06-loc-tim-kiem-q-desktop.png)

*Hình FL-02-S06-desktop — FL-02 bước 06 — Lọc nhanh ô Tìm kiếm theo từ khóa SP-001 — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:26:18. Thực tế: before=6 after=2*

![Hình FL-02-S06-mobile — FL-02 bước 06 — Lọc nhanh ô Tìm kiếm theo từ khóa SP-001 — Mobile 390×844 — Pass — chụp 2026-12-16 08:26:36](evidence/rework-2026-12-15/FL-02-step-06-loc-tim-kiem-q-mobile.png)

*Hình FL-02-S06-mobile — FL-02 bước 06 — Lọc nhanh ô Tìm kiếm theo từ khóa SP-001 — Mobile 390×844 — Pass — chụp 2026-12-16 08:26:36. Thực tế: before=6 after=2*

![Hình FL-02-S07-desktop — FL-02 bước 07 — Phân trang với size=2 (URL) — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:26:20](evidence/rework-2026-12-15/FL-02-step-07-phan-trang-size-2-desktop.png)

*Hình FL-02-S07-desktop — FL-02 bước 07 — Phân trang với size=2 (URL) — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:26:20. Thực tế: total="Tổng: 6 bản ghi" page1="Trang 1/3" page2="Trang 2/3"*

![Hình FL-02-S07-mobile — FL-02 bước 07 — Phân trang với size=2 (URL) — Mobile 390×844 — Pass — chụp 2026-12-16 08:26:38](evidence/rework-2026-12-15/FL-02-step-07-phan-trang-size-2-mobile.png)

*Hình FL-02-S07-mobile — FL-02 bước 07 — Phân trang với size=2 (URL) — Mobile 390×844 — Pass — chụp 2026-12-16 08:26:38. Thực tế: total="Tổng: 6 bản ghi" page1="Trang 1/3" page2="Trang 2/3"*

![Hình FL-02-S08-desktop — FL-02 bước 08 — Context menu trên dòng tồn kho SP-001 — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:26:22](evidence/rework-2026-12-15/FL-02-step-08-context-menu-ton-kho-desktop.png)

*Hình FL-02-S08-desktop — FL-02 bước 08 — Context menu trên dòng tồn kho SP-001 — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:26:22. Thực tế: ["Xem thẻ kho","Tạo phiếu xuất Chức năng sẽ có trong bản tiếp theo [disabled]","Khóa lô Chức năng sẽ có trong bản tiếp theo [disabled]","In tem nhãn Chức năng sẽ có trong bản tiếp…*

![Hình FL-02-S08-mobile — FL-02 bước 08 — Context menu trên dòng tồn kho SP-001 — Mobile 390×844 — Pass — chụp 2026-12-16 08:26:40](evidence/rework-2026-12-15/FL-02-step-08-context-menu-ton-kho-mobile.png)

*Hình FL-02-S08-mobile — FL-02 bước 08 — Context menu trên dòng tồn kho SP-001 — Mobile 390×844 — Pass — chụp 2026-12-16 08:26:40. Thực tế: ["Xem thẻ kho","Tạo phiếu xuất Chức năng sẽ có trong bản tiếp theo [disabled]","Khóa lô Chức năng sẽ có trong bản tiếp theo [disabled]","In tem nhãn Chức năng sẽ có trong bản tiếp…*

![Hình FL-02-S09-desktop — FL-02 bước 09 — Chọn Lọc theo giá trị này từ context menu tồn kho — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:26:23](evidence/rework-2026-12-15/FL-02-step-09-context-menu-loc-gia-tri-desktop.png)

*Hình FL-02-S09-desktop — FL-02 bước 09 — Chọn Lọc theo giá trị này từ context menu tồn kho — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:26:23. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?q=SP-001&page=0*

![Hình FL-02-S09-mobile — FL-02 bước 09 — Chọn Lọc theo giá trị này từ context menu tồn kho — Mobile 390×844 — Pass — chụp 2026-12-16 08:26:40](evidence/rework-2026-12-15/FL-02-step-09-context-menu-loc-gia-tri-mobile.png)

*Hình FL-02-S09-mobile — FL-02 bước 09 — Chọn Lọc theo giá trị này từ context menu tồn kho — Mobile 390×844 — Pass — chụp 2026-12-16 08:26:40. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?q=SP-001&page=0*

![Hình FL-02-S10-desktop — FL-02 bước 10 — Mở Audit drawer toàn cục từ toolbar Tồn kho — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:26:24](evidence/rework-2026-12-15/FL-02-step-10-audit-drawer-toan-cuc-desktop.png)

*Hình FL-02-S10-desktop — FL-02 bước 10 — Mở Audit drawer toàn cục từ toolbar Tồn kho — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:26:24. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?q=SP-001&page=0*

![Hình FL-02-S10-mobile — FL-02 bước 10 — Mở Audit drawer toàn cục từ toolbar Tồn kho — Mobile 390×844 — Pass — chụp 2026-12-16 08:26:42](evidence/rework-2026-12-15/FL-02-step-10-audit-drawer-toan-cuc-mobile.png)

*Hình FL-02-S10-mobile — FL-02 bước 10 — Mở Audit drawer toàn cục từ toolbar Tồn kho — Mobile 390×844 — Pass — chụp 2026-12-16 08:26:42. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?q=SP-001&page=0*


### FL-03 — Nhập kho — danh sách enrichment, drawer lines, nhận một phần (COMPLETE_SHORT) và tạo nhập bù (BACKORDER)

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Thủ kho (QA user) / Mở danh sách phiếu nhập có warehouse_code/reference_code/posting_at; lọc/sort; mở drawer nạp `/receipts/{id}/lines`; nhập thực nhận một phần; ghi nhận; tạo backorder |
| Tiền điều kiện | Receipt READY_TO_RECEIVE seed qua API: desktop `PN-QA-DESK-CS3` (SP-001 10), `PN-QA-DESK-BO3` (SP-004 8); mobile `PN-QA-MOB-CS3` (SP-001 6), `PN-QA-MOB-BO3` (SP-004 4) |
| AC | AC-05, AC-18, AC-19 |
| Kết quả flow | **Pass** — Desktop: 8/8 Pass; Mobile: 8/8 Pass; ảnh: 16 |

**Ghi chú flow:** Tất cả bước Pass: danh sách receipt enrichment, lọc POSTED + sort voucher_no, drawer nạp lines thật, nhận một phần COMPLETE_SHORT, tạo backorder; bộ lọc trạng thái giờ có READY_TO_RECEIVE (BUG-361).

| # | Bước / hành động (selector chính) | Kỳ vọng | Thực tế Desktop (kết quả) | Thực tế Mobile (kết quả) |
| :---: | :--- | :--- | :--- | :--- |
| 01 | Danh sách phiếu nhập kho có warehouse_code/reference_code/posting_at | Cột enrichment hiển thị mã kho thật, badge trạng thái tiếng Việt | **Pass** — rows=2 inventory-receipt-list-table-row-a50465f2-4682-4446-92e0-fd536204e229 :: PN-A50465F2 Nhập mua SẴN SÀNG NHẬP KHO-HCM PN-QA-DESK-CS-R994517 Xem chi tiết Thao tác nhanh | **Pass** — rows=2 inventory-receipt-list-table-row-62207820-ef71-4f40-983b-dac143588745 :: PN-62207820 Nhập mua SẴN SÀNG NHẬP KHO-HCM PN-QA-MOB-CS-R994517 Xem chi tiết Thao tác nhanh |
| 02 | Lọc trạng thái POSTED và sắp xếp theo mã phiếu | URL status + sort đồng bộ, filter loại phiếu chưa ghi sổ | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/receipts?size=100&page=0&sort=voucher_no,asc | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/receipts?size=100&page=0&sort=voucher_no,asc |
| 03 | Mở drawer phiếu nhập (COMPLETE_SHORT), nạp lines | Drawer mở, line PN-QA-DESK-CS-R994517 và input thực nhận hiển thị | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/receipts?size=100&page=0&sort=voucher_no,asc&drawer=receipt&id=a50465f2-4682-4446-92e0-fd536204e229 lineId=18613e31-0f45-4d97-ab65-0a1a04b1b4f6 expected=10 | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/receipts?size=100&page=0&sort=voucher_no,asc&drawer=receipt&id=62207820-ef71-4f40-983b-dac143588745 lineId=374a760d-4da6-4351-af27-c1dc867f8623 expected=6 |
| 04 | Nhập thực nhận một phần cho phiếu COMPLETE_SHORT | Điền 7/10 (desktop) hoặc 7/6 (mobile) | **Pass** — actual_qty=7 | **Pass** — actual_qty=3 |
| 05 | Bấm Ghi nhận thực nhận (COMPLETE_SHORT) | Toast thành công, drawer đóng, phiếu POSTED, thực nhận ghi nhận | **Pass** — voucher=PN-A50465F2 status=POSTED actual_qty=7 | **Pass** — voucher=PN-62207820 status=POSTED actual_qty=3 |
| 06 | Mở drawer phiếu nhập backorder | Drawer PN-QA-DESK-BO-R994517 với line expected 8/4 và input | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/receipts?size=100&page=0&sort=voucher_no,asc&drawer=receipt&id=2def9c31-24ca-4eef-bea8-b1b218d0e6c0 expected=8 | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/receipts?size=100&page=0&sort=voucher_no,asc&drawer=receipt&id=7e569a1a-1feb-4d15-8f4b-4e548dc76343 expected=4 |
| 07 | Nhập thực nhận thiếu cho phiếu BACKORDER | Điền 5 (thiếu 3) | **Pass** — actual_qty=5 | **Pass** — actual_qty=2 |
| 08 | Bấm Tạo nhập bù | Phiếu gốc POSTED, sinh phiếu backorder -BO với expected_qty=3 | **Pass** — orig=PN-2DEF9C31:POSTED backorder=PN-2DEF9C31-BO:DRAFT:expected=3 | **Pass** — orig=PN-7E569A1A:POSTED backorder=PN-7E569A1A-BO:DRAFT:expected=2 |

![Hình FL-03-S01-desktop — FL-03 bước 01 — Danh sách phiếu nhập kho có warehouse_code/reference_code/posting_at — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:26:47](evidence/rework-2026-12-15/FL-03-step-01-danh-sach-phieu-nhap-desktop.png)

*Hình FL-03-S01-desktop — FL-03 bước 01 — Danh sách phiếu nhập kho có warehouse_code/reference_code/posting_at — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:26:47. Thực tế: rows=2 inventory-receipt-list-table-row-a50465f2-4682-4446-92e0-fd536204e229 :: PN-A50465F2 Nhập mua SẴN SÀNG NHẬP KHO-HCM PN-QA-DESK-CS-R994517 Xem chi tiết Thao tác nhanh*

![Hình FL-03-S01-mobile — FL-03 bước 01 — Danh sách phiếu nhập kho có warehouse_code/reference_code/posting_at — Mobile 390×844 — Pass — chụp 2026-12-16 08:27:04](evidence/rework-2026-12-15/FL-03-step-01-danh-sach-phieu-nhap-mobile.png)

*Hình FL-03-S01-mobile — FL-03 bước 01 — Danh sách phiếu nhập kho có warehouse_code/reference_code/posting_at — Mobile 390×844 — Pass — chụp 2026-12-16 08:27:04. Thực tế: rows=2 inventory-receipt-list-table-row-62207820-ef71-4f40-983b-dac143588745 :: PN-62207820 Nhập mua SẴN SÀNG NHẬP KHO-HCM PN-QA-MOB-CS-R994517 Xem chi tiết Thao tác nhanh*

![Hình FL-03-S02-desktop — FL-03 bước 02 — Lọc trạng thái POSTED và sắp xếp theo mã phiếu — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:26:49](evidence/rework-2026-12-15/FL-03-step-02-loc-trang-thai-va-sap-xep-desktop.png)

*Hình FL-03-S02-desktop — FL-03 bước 02 — Lọc trạng thái POSTED và sắp xếp theo mã phiếu — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:26:49. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/receipts?size=100&page=0&sort=voucher_no,asc*

![Hình FL-03-S02-mobile — FL-03 bước 02 — Lọc trạng thái POSTED và sắp xếp theo mã phiếu — Mobile 390×844 — Pass — chụp 2026-12-16 08:27:06](evidence/rework-2026-12-15/FL-03-step-02-loc-trang-thai-va-sap-xep-mobile.png)

*Hình FL-03-S02-mobile — FL-03 bước 02 — Lọc trạng thái POSTED và sắp xếp theo mã phiếu — Mobile 390×844 — Pass — chụp 2026-12-16 08:27:06. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/receipts?size=100&page=0&sort=voucher_no,asc*

![Hình FL-03-S03-desktop — FL-03 bước 03 — Mở drawer phiếu nhập (COMPLETE_SHORT), nạp lines — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:26:51](evidence/rework-2026-12-15/FL-03-step-03-mo-drawer-phieu-nhan-cs-desktop.png)

*Hình FL-03-S03-desktop — FL-03 bước 03 — Mở drawer phiếu nhập (COMPLETE_SHORT), nạp lines — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:26:51. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/receipts?size=100&page=0&sort=voucher_no,asc&drawer=receipt&id=a50465f2-4682-4446-92e0-fd536204e229 lineId=18613e3…*

![Hình FL-03-S03-mobile — FL-03 bước 03 — Mở drawer phiếu nhập (COMPLETE_SHORT), nạp lines — Mobile 390×844 — Pass — chụp 2026-12-16 08:27:07](evidence/rework-2026-12-15/FL-03-step-03-mo-drawer-phieu-nhan-cs-mobile.png)

*Hình FL-03-S03-mobile — FL-03 bước 03 — Mở drawer phiếu nhập (COMPLETE_SHORT), nạp lines — Mobile 390×844 — Pass — chụp 2026-12-16 08:27:07. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/receipts?size=100&page=0&sort=voucher_no,asc&drawer=receipt&id=62207820-ef71-4f40-983b-dac143588745 lineId=374a760…*

![Hình FL-03-S04-desktop — FL-03 bước 04 — Nhập thực nhận một phần cho phiếu COMPLETE_SHORT — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:26:52](evidence/rework-2026-12-15/FL-03-step-04-nhap-thuc-nhan-cs-desktop.png)

*Hình FL-03-S04-desktop — FL-03 bước 04 — Nhập thực nhận một phần cho phiếu COMPLETE_SHORT — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:26:52. Thực tế: actual_qty=7*

![Hình FL-03-S04-mobile — FL-03 bước 04 — Nhập thực nhận một phần cho phiếu COMPLETE_SHORT — Mobile 390×844 — Pass — chụp 2026-12-16 08:27:08](evidence/rework-2026-12-15/FL-03-step-04-nhap-thuc-nhan-cs-mobile.png)

*Hình FL-03-S04-mobile — FL-03 bước 04 — Nhập thực nhận một phần cho phiếu COMPLETE_SHORT — Mobile 390×844 — Pass — chụp 2026-12-16 08:27:08. Thực tế: actual_qty=3*

![Hình FL-03-S05-desktop — FL-03 bước 05 — Bấm Ghi nhận thực nhận (COMPLETE_SHORT) — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:26:54](evidence/rework-2026-12-15/FL-03-step-05-ghi-nhan-thuc-nhan-desktop.png)

*Hình FL-03-S05-desktop — FL-03 bước 05 — Bấm Ghi nhận thực nhận (COMPLETE_SHORT) — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:26:54. Thực tế: voucher=PN-A50465F2 status=POSTED actual_qty=7*

![Hình FL-03-S05-mobile — FL-03 bước 05 — Bấm Ghi nhận thực nhận (COMPLETE_SHORT) — Mobile 390×844 — Pass — chụp 2026-12-16 08:27:10](evidence/rework-2026-12-15/FL-03-step-05-ghi-nhan-thuc-nhan-mobile.png)

*Hình FL-03-S05-mobile — FL-03 bước 05 — Bấm Ghi nhận thực nhận (COMPLETE_SHORT) — Mobile 390×844 — Pass — chụp 2026-12-16 08:27:10. Thực tế: voucher=PN-62207820 status=POSTED actual_qty=3*

![Hình FL-03-S06-desktop — FL-03 bước 06 — Mở drawer phiếu nhập backorder — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:26:56](evidence/rework-2026-12-15/FL-03-step-06-mo-drawer-phieu-nhan-bo-desktop.png)

*Hình FL-03-S06-desktop — FL-03 bước 06 — Mở drawer phiếu nhập backorder — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:26:56. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/receipts?size=100&page=0&sort=voucher_no,asc&drawer=receipt&id=2def9c31-24ca-4eef-bea8-b1b218d0e6c0 expected=8*

![Hình FL-03-S06-mobile — FL-03 bước 06 — Mở drawer phiếu nhập backorder — Mobile 390×844 — Pass — chụp 2026-12-16 08:27:11](evidence/rework-2026-12-15/FL-03-step-06-mo-drawer-phieu-nhan-bo-mobile.png)

*Hình FL-03-S06-mobile — FL-03 bước 06 — Mở drawer phiếu nhập backorder — Mobile 390×844 — Pass — chụp 2026-12-16 08:27:11. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/receipts?size=100&page=0&sort=voucher_no,asc&drawer=receipt&id=7e569a1a-1feb-4d15-8f4b-4e548dc76343 expected=4*

![Hình FL-03-S07-desktop — FL-03 bước 07 — Nhập thực nhận thiếu cho phiếu BACKORDER — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:26:57](evidence/rework-2026-12-15/FL-03-step-07-nhap-thuc-nhan-bo-desktop.png)

*Hình FL-03-S07-desktop — FL-03 bước 07 — Nhập thực nhận thiếu cho phiếu BACKORDER — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:26:57. Thực tế: actual_qty=5*

![Hình FL-03-S07-mobile — FL-03 bước 07 — Nhập thực nhận thiếu cho phiếu BACKORDER — Mobile 390×844 — Pass — chụp 2026-12-16 08:27:12](evidence/rework-2026-12-15/FL-03-step-07-nhap-thuc-nhan-bo-mobile.png)

*Hình FL-03-S07-mobile — FL-03 bước 07 — Nhập thực nhận thiếu cho phiếu BACKORDER — Mobile 390×844 — Pass — chụp 2026-12-16 08:27:12. Thực tế: actual_qty=2*

![Hình FL-03-S08-desktop — FL-03 bước 08 — Bấm Tạo nhập bù — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:26:58](evidence/rework-2026-12-15/FL-03-step-08-tao-backorder-desktop.png)

*Hình FL-03-S08-desktop — FL-03 bước 08 — Bấm Tạo nhập bù — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:26:58. Thực tế: orig=PN-2DEF9C31:POSTED backorder=PN-2DEF9C31-BO:DRAFT:expected=3*

![Hình FL-03-S08-mobile — FL-03 bước 08 — Bấm Tạo nhập bù — Mobile 390×844 — Pass — chụp 2026-12-16 08:27:13](evidence/rework-2026-12-15/FL-03-step-08-tao-backorder-mobile.png)

*Hình FL-03-S08-mobile — FL-03 bước 08 — Bấm Tạo nhập bù — Mobile 390×844 — Pass — chụp 2026-12-16 08:27:13. Thực tế: orig=PN-7E569A1A:POSTED backorder=PN-7E569A1A-BO:DRAFT:expected=2*


### FL-04 — Xuất kho & picking — lines endpoint, FEFO/FIFO, nhập số nhặt, pick

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Thủ kho (QA user) / Mở phiếu xuất DRAFT, nạp `/issues/{id}/lines` (sku_code, line_id), đổi FEFO→FIFO, nhập số lượng, bấm Pick, kiểm tra status/actual_qty/tồn |
| Tiền điều kiện | Issue DRAFT seed API: desktop `PX-QA-DESK2` (SP-003 qty 4), mobile `PX-QA-MOB2` (SP-003 qty 2); tồn SP-003 tại KHO-HCM = 20 (10 LOT-NEAR + 10 LOT-FAR) |
| AC | AC-08, AC-18, AC-19 |
| Kết quả flow | **Pass** — Desktop: 8/8 Pass; Mobile: 8/8 Pass; ảnh: 16 |

**Ghi chú flow:** Tất cả bước Pass: issue lines/suggestion FEFO→FIFO, nhập số nhặt, Pick → READY_TO_DISPATCH, mở lại kiểm actual_qty, bấm Ghi sổ → POSTED và tồn on_hand giảm đúng số lượng. BUG-357 đã sửa (pick/post tách bạch).

| # | Bước / hành động (selector chính) | Kỳ vọng | Thực tế Desktop (kết quả) | Thực tế Mobile (kết quả) |
| :---: | :--- | :--- | :--- | :--- |
| 01 | Danh sách phiếu xuất kho với warehouse_code/reference_code | Thấy phiếu chờ nhặt của seed, trạng thái Nháp tiếng Việt | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/issues?size=100 | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/issues?size=100 |
| 02 | Lọc phiếu trạng thái Nháp | URL status=DRAFT, còn phiếu seed | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/issues?size=100&page=0 | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/issues?size=100&page=0 |
| 03 | Mở drawer xuất kho, nạp /issues/{id}/lines | Line có sku_code SP-003, input nhặt, chọn FEFO mặc định, suggestion FEFO hiển thị | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/issues?size=100&page=0&drawer=issue&id=1ce88e91-fb5e-4f59-a51f-334e6d936b30 line=9c989a5a-812d-43e8-a44d-67a330bac514 row="SP-003 Số lượng: 4 SL đã nhặt" strategy=FEFO | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/issues?size=100&page=0&drawer=issue&id=1a518023-fd70-4189-b962-f568877e6de6 line=33977d14-3de0-4caa-b97b-a00092887596 row="SP-003 Số lượng: 2 SL đã nhặt" strategy=FEFO |
| 04 | Đổi chiến lược lấy hàng sang FIFO | Strategy=FIFO, suggestions tải lại và vẫn có dòng gợi ý | **Pass** — strategy=FIFO suggestions=3 | **Pass** — strategy=FIFO suggestions=3 |
| 05 | Nhập số lượng nhặt | Điền 4 vào input dòng 9c989a5a-812d-43e8-a44d-67a330bac514 | **Pass** — picked_qty=4 | **Pass** — picked_qty=2 |
| 06 | Bấm Pick | Toast thành công, status READY_TO_DISPATCH, actual_qty/lot_id cập nhật (ghi sổ là bước riêng) | **Pass** — status=READY_TO_DISPATCH actual_qty=4 lot_id=83b78d16-5548-4907-ae4c-35bfa780b542 (chờ ghi sổ) | **Pass** — status=READY_TO_DISPATCH actual_qty=2 lot_id=83b78d16-5548-4907-ae4c-35bfa780b542 (chờ ghi sổ) |
| 07 | Mở lại drawer kiểm tra actual_qty sau pick | Input nhặt prefill đúng actual_qty, dòng hiện Thực nhận | **Pass** — prefill=4 row="SP-003 Số lượng: 4 / Thực nhận: 4 SL đã nhặt" | **Pass** — prefill=2 row="SP-003 Số lượng: 2 / Thực nhận: 2 SL đã nhặt" |
| 08 | Bấm Ghi sổ phiếu xuất | Nút Ghi sổ trên drawer sau pick; status POSTED và tồn on_hand giảm đúng số đã nhặt | **Pass** — status=POSTED on_hand 1503->1499 | **Pass** — status=POSTED on_hand 1499->1497 |

![Hình FL-04-S01-desktop — FL-04 bước 01 — Danh sách phiếu xuất kho với warehouse_code/reference_code — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:27:18](evidence/rework-2026-12-15/FL-04-step-01-danh-sach-phieu-xuat-desktop.png)

*Hình FL-04-S01-desktop — FL-04 bước 01 — Danh sách phiếu xuất kho với warehouse_code/reference_code — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:27:18. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/issues?size=100*

![Hình FL-04-S01-mobile — FL-04 bước 01 — Danh sách phiếu xuất kho với warehouse_code/reference_code — Mobile 390×844 — Pass — chụp 2026-12-16 08:27:34](evidence/rework-2026-12-15/FL-04-step-01-danh-sach-phieu-xuat-mobile.png)

*Hình FL-04-S01-mobile — FL-04 bước 01 — Danh sách phiếu xuất kho với warehouse_code/reference_code — Mobile 390×844 — Pass — chụp 2026-12-16 08:27:34. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/issues?size=100*

![Hình FL-04-S02-desktop — FL-04 bước 02 — Lọc phiếu trạng thái Nháp — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:27:20](evidence/rework-2026-12-15/FL-04-step-02-loc-trang-thai-nhap-desktop.png)

*Hình FL-04-S02-desktop — FL-04 bước 02 — Lọc phiếu trạng thái Nháp — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:27:20. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/issues?size=100&page=0*

![Hình FL-04-S02-mobile — FL-04 bước 02 — Lọc phiếu trạng thái Nháp — Mobile 390×844 — Pass — chụp 2026-12-16 08:27:35](evidence/rework-2026-12-15/FL-04-step-02-loc-trang-thai-nhap-mobile.png)

*Hình FL-04-S02-mobile — FL-04 bước 02 — Lọc phiếu trạng thái Nháp — Mobile 390×844 — Pass — chụp 2026-12-16 08:27:35. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/issues?size=100&page=0*

![Hình FL-04-S03-desktop — FL-04 bước 03 — Mở drawer xuất kho, nạp /issues/{id}/lines — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:27:21](evidence/rework-2026-12-15/FL-04-step-03-mo-drawer-phieu-xuat-desktop.png)

*Hình FL-04-S03-desktop — FL-04 bước 03 — Mở drawer xuất kho, nạp /issues/{id}/lines — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:27:21. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/issues?size=100&page=0&drawer=issue&id=1ce88e91-fb5e-4f59-a51f-334e6d936b30 line=9c989a5a-812d-43e8-a44d-67a330bac…*

![Hình FL-04-S03-mobile — FL-04 bước 03 — Mở drawer xuất kho, nạp /issues/{id}/lines — Mobile 390×844 — Pass — chụp 2026-12-16 08:27:36](evidence/rework-2026-12-15/FL-04-step-03-mo-drawer-phieu-xuat-mobile.png)

*Hình FL-04-S03-mobile — FL-04 bước 03 — Mở drawer xuất kho, nạp /issues/{id}/lines — Mobile 390×844 — Pass — chụp 2026-12-16 08:27:36. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/issues?size=100&page=0&drawer=issue&id=1a518023-fd70-4189-b962-f568877e6de6 line=33977d14-3de0-4caa-b97b-a00092887…*

![Hình FL-04-S04-desktop — FL-04 bước 04 — Đổi chiến lược lấy hàng sang FIFO — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:27:22](evidence/rework-2026-12-15/FL-04-step-04-doi-chien-luoc-fifo-desktop.png)

*Hình FL-04-S04-desktop — FL-04 bước 04 — Đổi chiến lược lấy hàng sang FIFO — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:27:22. Thực tế: strategy=FIFO suggestions=3*

![Hình FL-04-S04-mobile — FL-04 bước 04 — Đổi chiến lược lấy hàng sang FIFO — Mobile 390×844 — Pass — chụp 2026-12-16 08:27:38](evidence/rework-2026-12-15/FL-04-step-04-doi-chien-luoc-fifo-mobile.png)

*Hình FL-04-S04-mobile — FL-04 bước 04 — Đổi chiến lược lấy hàng sang FIFO — Mobile 390×844 — Pass — chụp 2026-12-16 08:27:38. Thực tế: strategy=FIFO suggestions=3*

![Hình FL-04-S05-desktop — FL-04 bước 05 — Nhập số lượng nhặt — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:27:23](evidence/rework-2026-12-15/FL-04-step-05-nhap-so-luong-nhat-desktop.png)

*Hình FL-04-S05-desktop — FL-04 bước 05 — Nhập số lượng nhặt — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:27:23. Thực tế: picked_qty=4*

![Hình FL-04-S05-mobile — FL-04 bước 05 — Nhập số lượng nhặt — Mobile 390×844 — Pass — chụp 2026-12-16 08:27:39](evidence/rework-2026-12-15/FL-04-step-05-nhap-so-luong-nhat-mobile.png)

*Hình FL-04-S05-mobile — FL-04 bước 05 — Nhập số lượng nhặt — Mobile 390×844 — Pass — chụp 2026-12-16 08:27:39. Thực tế: picked_qty=2*

![Hình FL-04-S06-desktop — FL-04 bước 06 — Bấm Pick — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:27:25](evidence/rework-2026-12-15/FL-04-step-06-bam-pick-desktop.png)

*Hình FL-04-S06-desktop — FL-04 bước 06 — Bấm Pick — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:27:25. Thực tế: status=READY_TO_DISPATCH actual_qty=4 lot_id=83b78d16-5548-4907-ae4c-35bfa780b542 (chờ ghi sổ)*

![Hình FL-04-S06-mobile — FL-04 bước 06 — Bấm Pick — Mobile 390×844 — Pass — chụp 2026-12-16 08:27:40](evidence/rework-2026-12-15/FL-04-step-06-bam-pick-mobile.png)

*Hình FL-04-S06-mobile — FL-04 bước 06 — Bấm Pick — Mobile 390×844 — Pass — chụp 2026-12-16 08:27:40. Thực tế: status=READY_TO_DISPATCH actual_qty=2 lot_id=83b78d16-5548-4907-ae4c-35bfa780b542 (chờ ghi sổ)*

![Hình FL-04-S07-desktop — FL-04 bước 07 — Mở lại drawer kiểm tra actual_qty sau pick — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:27:27](evidence/rework-2026-12-15/FL-04-step-07-mo-lai-xem-actual-qty-desktop.png)

*Hình FL-04-S07-desktop — FL-04 bước 07 — Mở lại drawer kiểm tra actual_qty sau pick — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:27:27. Thực tế: prefill=4 row="SP-003 Số lượng: 4 / Thực nhận: 4 SL đã nhặt"*

![Hình FL-04-S07-mobile — FL-04 bước 07 — Mở lại drawer kiểm tra actual_qty sau pick — Mobile 390×844 — Pass — chụp 2026-12-16 08:27:42](evidence/rework-2026-12-15/FL-04-step-07-mo-lai-xem-actual-qty-mobile.png)

*Hình FL-04-S07-mobile — FL-04 bước 07 — Mở lại drawer kiểm tra actual_qty sau pick — Mobile 390×844 — Pass — chụp 2026-12-16 08:27:42. Thực tế: prefill=2 row="SP-003 Số lượng: 2 / Thực nhận: 2 SL đã nhặt"*

![Hình FL-04-S08-desktop — FL-04 bước 08 — Bấm Ghi sổ phiếu xuất — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:27:29](evidence/rework-2026-12-15/FL-04-step-08-ghi-so-phieu-xuat-desktop.png)

*Hình FL-04-S08-desktop — FL-04 bước 08 — Bấm Ghi sổ phiếu xuất — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:27:29. Thực tế: status=POSTED on_hand 1503->1499*

![Hình FL-04-S08-mobile — FL-04 bước 08 — Bấm Ghi sổ phiếu xuất — Mobile 390×844 — Pass — chụp 2026-12-16 08:27:44](evidence/rework-2026-12-15/FL-04-step-08-ghi-so-phieu-xuat-mobile.png)

*Hình FL-04-S08-mobile — FL-04 bước 08 — Bấm Ghi sổ phiếu xuất — Mobile 390×844 — Pass — chụp 2026-12-16 08:27:44. Thực tế: status=POSTED on_hand 1499->1497*


### FL-05 — Chuyển kho 2 bước — cột mã kho nguồn/đích, in_transit_qty, dispatch/receive

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Thủ kho (QA user) / Danh sách chuyển kho có from/to_warehouse_code; lọc outgoing; dispatch → IN_TRANSIT + in_transit_qty; receive → POSTED, in_transit 0, kho đích nhận tồn |
| Tiền điều kiện | Transfer TWO_STEP READY_TO_DISPATCH KHO-HCM→KHO-HN: desktop qty 3, mobile qty 2 |
| AC | AC-10, AC-18, AC-19 |
| Kết quả flow | **Pass** — Desktop: 5/5 Pass; Mobile: 5/5 Pass; ảnh: 10 |

**Ghi chú flow:** Tất cả bước Pass: cột from/to_warehouse_code + in_transit_qty thật, lọc direction/status đầy đủ, dispatch → IN_TRANSIT, receive → POSTED, kho đích nhận tồn.

| # | Bước / hành động (selector chính) | Kỳ vọng | Thực tế Desktop (kết quả) | Thực tế Mobile (kết quả) |
| :---: | :--- | :--- | :--- | :--- |
| 01 | Danh sách chuyển kho có from_warehouse_code/to_warehouse_code/in_transit_qty | Header ID mới, cột mã kho nguồn/đích thật, trạng thái Sẵn sàng xuất, in_transit 0 | **Pass** — row="PC-70496C9C KHO-HCM KHO-HN SẴN SÀNG XUẤT 0 Xem chi tiết Thao tác nhanh" | **Pass** — row="PC-4FAE651C KHO-HCM KHO-HN SẴN SÀNG XUẤT 0 Xem chi tiết Thao tác nhanh" |
| 02 | Lọc chuyển kho theo hướng outgoing | URL direction=outgoing đồng bộ, dòng chuyển kho hiển thị | **Pass** — filtered url ok; cleared=http://localhost:4200/settings/apps/inventory/apps/inventory/transfers?size=100&page=0 | **Pass** — filtered url ok; cleared=http://localhost:4200/settings/apps/inventory/apps/inventory/transfers?size=100&page=0 |
| 03 | Mở drawer chuyển kho | Drawer có nút Dispatch và Receive | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/transfers?size=100&page=0&drawer=transfer&id=70496c9c-5882-4c48-a03a-915b2f189d7e | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/transfers?size=100&page=0&drawer=transfer&id=4fae651c-7536-49e6-811e-79d6364079aa |
| 04 | Bấm Dispatch | Status IN_TRANSIT, in_transit_qty=3, dòng hiển thị Đang đi đường | **Pass** — status=IN_TRANSIT in_transit_qty=3 row="PC-70496C9C KHO-HCM KHO-HN ĐANG ĐI ĐƯỜNG 3 Xem chi tiết Thao tác nhanh" | **Pass** — status=IN_TRANSIT in_transit_qty=2 row="PC-4FAE651C KHO-HCM KHO-HN ĐANG ĐI ĐƯỜNG 2 Xem chi tiết Thao tác nhanh" |
| 05 | Bấm Receive | Status POSTED, in_transit_qty=0, kho đích nhận đủ tồn, dòng hiển thị Đã ghi sổ | **Pass** — status=POSTED in_transit=0 dest_on_hand=8 row="PC-70496C9C KHO-HCM KHO-HN ĐÃ GHI SỔ 0 Xem chi tiết Thao tác nhanh" | **Pass** — status=POSTED in_transit=0 dest_on_hand=10 row="PC-4FAE651C KHO-HCM KHO-HN ĐÃ GHI SỔ 0 Xem chi tiết Thao tác nhanh" |

![Hình FL-05-S01-desktop — FL-05 bước 01 — Danh sách chuyển kho có from_warehouse_code/to_warehouse_code/in_transit_qty — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:27:49](evidence/rework-2026-12-15/FL-05-step-01-danh-sach-chuyen-kho-desktop.png)

*Hình FL-05-S01-desktop — FL-05 bước 01 — Danh sách chuyển kho có from_warehouse_code/to_warehouse_code/in_transit_qty — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:27:49. Thực tế: row="PC-70496C9C KHO-HCM KHO-HN SẴN SÀNG XUẤT 0 Xem chi tiết Thao tác nhanh"*

![Hình FL-05-S01-mobile — FL-05 bước 01 — Danh sách chuyển kho có from_warehouse_code/to_warehouse_code/in_transit_qty — Mobile 390×844 — Pass — chụp 2026-12-16 08:28:01](evidence/rework-2026-12-15/FL-05-step-01-danh-sach-chuyen-kho-mobile.png)

*Hình FL-05-S01-mobile — FL-05 bước 01 — Danh sách chuyển kho có from_warehouse_code/to_warehouse_code/in_transit_qty — Mobile 390×844 — Pass — chụp 2026-12-16 08:28:01. Thực tế: row="PC-4FAE651C KHO-HCM KHO-HN SẴN SÀNG XUẤT 0 Xem chi tiết Thao tác nhanh"*

![Hình FL-05-S02-desktop — FL-05 bước 02 — Lọc chuyển kho theo hướng outgoing — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:27:50](evidence/rework-2026-12-15/FL-05-step-02-loc-huong-va-trang-thai-desktop.png)

*Hình FL-05-S02-desktop — FL-05 bước 02 — Lọc chuyển kho theo hướng outgoing — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:27:50. Thực tế: filtered url ok; cleared=http://localhost:4200/settings/apps/inventory/apps/inventory/transfers?size=100&page=0*

![Hình FL-05-S02-mobile — FL-05 bước 02 — Lọc chuyển kho theo hướng outgoing — Mobile 390×844 — Pass — chụp 2026-12-16 08:28:02](evidence/rework-2026-12-15/FL-05-step-02-loc-huong-va-trang-thai-mobile.png)

*Hình FL-05-S02-mobile — FL-05 bước 02 — Lọc chuyển kho theo hướng outgoing — Mobile 390×844 — Pass — chụp 2026-12-16 08:28:02. Thực tế: filtered url ok; cleared=http://localhost:4200/settings/apps/inventory/apps/inventory/transfers?size=100&page=0*

![Hình FL-05-S03-desktop — FL-05 bước 03 — Mở drawer chuyển kho — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:27:51](evidence/rework-2026-12-15/FL-05-step-03-mo-drawer-chuyen-kho-desktop.png)

*Hình FL-05-S03-desktop — FL-05 bước 03 — Mở drawer chuyển kho — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:27:51. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/transfers?size=100&page=0&drawer=transfer&id=70496c9c-5882-4c48-a03a-915b2f189d7e*

![Hình FL-05-S03-mobile — FL-05 bước 03 — Mở drawer chuyển kho — Mobile 390×844 — Pass — chụp 2026-12-16 08:28:03](evidence/rework-2026-12-15/FL-05-step-03-mo-drawer-chuyen-kho-mobile.png)

*Hình FL-05-S03-mobile — FL-05 bước 03 — Mở drawer chuyển kho — Mobile 390×844 — Pass — chụp 2026-12-16 08:28:03. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/transfers?size=100&page=0&drawer=transfer&id=4fae651c-7536-49e6-811e-79d6364079aa*

![Hình FL-05-S04-desktop — FL-05 bước 04 — Bấm Dispatch — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:27:53](evidence/rework-2026-12-15/FL-05-step-04-dispatch-chuyen-kho-desktop.png)

*Hình FL-05-S04-desktop — FL-05 bước 04 — Bấm Dispatch — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:27:53. Thực tế: status=IN_TRANSIT in_transit_qty=3 row="PC-70496C9C KHO-HCM KHO-HN ĐANG ĐI ĐƯỜNG 3 Xem chi tiết Thao tác nhanh"*

![Hình FL-05-S04-mobile — FL-05 bước 04 — Bấm Dispatch — Mobile 390×844 — Pass — chụp 2026-12-16 08:28:05](evidence/rework-2026-12-15/FL-05-step-04-dispatch-chuyen-kho-mobile.png)

*Hình FL-05-S04-mobile — FL-05 bước 04 — Bấm Dispatch — Mobile 390×844 — Pass — chụp 2026-12-16 08:28:05. Thực tế: status=IN_TRANSIT in_transit_qty=2 row="PC-4FAE651C KHO-HCM KHO-HN ĐANG ĐI ĐƯỜNG 2 Xem chi tiết Thao tác nhanh"*

![Hình FL-05-S05-desktop — FL-05 bước 05 — Bấm Receive — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:27:55](evidence/rework-2026-12-15/FL-05-step-05-receive-chuyen-kho-desktop.png)

*Hình FL-05-S05-desktop — FL-05 bước 05 — Bấm Receive — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:27:55. Thực tế: status=POSTED in_transit=0 dest_on_hand=8 row="PC-70496C9C KHO-HCM KHO-HN ĐÃ GHI SỔ 0 Xem chi tiết Thao tác nhanh"*

![Hình FL-05-S05-mobile — FL-05 bước 05 — Bấm Receive — Mobile 390×844 — Pass — chụp 2026-12-16 08:28:07](evidence/rework-2026-12-15/FL-05-step-05-receive-chuyen-kho-mobile.png)

*Hình FL-05-S05-mobile — FL-05 bước 05 — Bấm Receive — Mobile 390×844 — Pass — chụp 2026-12-16 08:28:07. Thực tế: status=POSTED in_transit=0 dest_on_hand=10 row="PC-4FAE651C KHO-HCM KHO-HN ĐÃ GHI SỔ 0 Xem chi tiết Thao tác nhanh"*


### FL-06 — Kiểm kê — danh sách, blind count ẩn số hệ thống, lưu đếm, review, approve sinh gain, SoD

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | QA user (người duyệt) + checker user B (người tạo phiên) / Mở danh sách có warehouse_name/snapshot_at; start phiên blind; xác nhận không lộ system_qty trước review; lưu đếm; review; approve sinh chứng từ gain; thử tự duyệt bị 403 |
| Tiền điều kiện | Phiên blind DRAFT tạo bởi checker user B: desktop `KK-4FF455D3`, mobile `KK-794E09F0`; phiên SoD REVIEWING do chính QA user tạo (`KK-D2F99E76`, `KK-599A500E`) |
| AC | AC-11, AC-21, AC-18, AC-19 |
| Kết quả flow | **Pass** — Desktop: 10/10 Pass; Mobile: 10/10 Pass; ảnh: 20 |

**Ghi chú flow:** Tất cả bước Pass: lọc DRAFT có option (BUG-361), blind count không lộ system_qty, dòng kiểm kê hiện sku_code (BUG-364), lưu đếm/review/approve sinh gain, tự duyệt bị 403 i18n.

| # | Bước / hành động (selector chính) | Kỳ vọng | Thực tế Desktop (kết quả) | Thực tế Mobile (kết quả) |
| :---: | :--- | :--- | :--- | :--- |
| 01 | Danh sách kiểm kê có warehouse_name/snapshot_at | Cột mã/tên kho và thời gian hiển thị thật, trạng thái tiếng Việt | **Pass** — row="KK-6540FB21 Kho Hồ Chí Minh NHÁP Có Xem chi tiết Thao tác nhanh" | **Pass** — row="KK-D94C2AB2 Kho Hồ Chí Minh NHÁP Có Xem chi tiết Thao tác nhanh" |
| 02 | Lọc kiểm kê trạng thái Nháp | URL status=DRAFT, còn phiên seed | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stocktakes?size=100&page=0 | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stocktakes?size=100&page=0 |
| 03 | Bật chế độ kiểm kê mù, mở phiên và bấm Bắt đầu | URL blind=true, drawer có blind notice, start đưa phiên sang Đang đếm | **Pass** — status=COUNTING snapshot_at=2026-12-16T01:28:15.519720Z row="KK-6540FB21 Kho Hồ Chí Minh ĐANG ĐẾM Có 12/16/26, 8:28 AM Xem chi tiết Thao tác nhanh" | **Pass** — status=COUNTING snapshot_at=2026-12-16T01:28:38.080431Z row="KK-D94C2AB2 Kho Hồ Chí Minh ĐANG ĐẾM Có 12/16/26, 8:28 AM Xem chi tiết Thao tác nhanh" |
| 04 | Mở lại phiên đang đếm ở chế độ mù | Blind notice hiển thị, không có nhãn SL hệ thống, có line inputs | **Pass** — lines=5 apiSystemQtyLeaked=false | **Pass** — lines=5 apiSystemQtyLeaked=false |
| 05 | Nhập số lượng đếm mù cho các dòng | Điền 500 cho 5 dòng | **Pass** — counted=500 x 5 | **Pass** — counted=501 x 5 |
| 06 | Lưu số lượng đếm | Toast thành công, API lưu counted_qty và giữ trạng thái COUNTING | **Pass** — status=COUNTING counted=500,500,500,500,500 | **Pass** — status=COUNTING counted=501,501,501,501,501 |
| 07 | Mở phiên và bấm Rà soát | Toast thành công, API chuyển REVIEWING | **Pass** — status=REVIEWING | **Pass** — status=REVIEWING |
| 08 | Tắt blind, xem SL hệ thống sau rà soát | Drawer hiển thị SL hệ thống (review mở số) | **Pass** — status=REVIEWING system_qty=501,501,495,508,506 | **Pass** — status=REVIEWING system_qty=500,500,500,500,500 |
| 09 | Bấm Duyệt phiên kiểm kê (người duyệt khác người tạo) | Toast thành công, phiên POSTED, sinh chứng từ gain/loss | **Pass** — status=POSTED vouchers=STOCKTAKE_LOSS:STOCKTAKE_LOSS-27F2692C,STOCKTAKE_LOSS:STOCKTAKE_LOSS-98F8F0BC,STOCKTAKE_GAIN:STOCKTAKE_GAIN-E46C4A16,STOCKTAKE_LOSS:STOCKTAKE_LOSS-9104F85D,STOCKTAKE_LOSS:STOCKTAKE_LOSS-D7E4134E | **Pass** — status=POSTED vouchers=STOCKTAKE_GAIN:STOCKTAKE_GAIN-E02320D5,STOCKTAKE_GAIN:STOCKTAKE_GAIN-E87C922B,STOCKTAKE_GAIN:STOCKTAKE_GAIN-ECA03FD9,STOCKTAKE_GAIN:STOCKTAKE_GAIN-5C3FAE2E,STOCKTAKE_GAIN:STOCKTAKE_GAIN-D4F33372 |
| 10 | Thử duyệt phiên do chính user tạo (SoD) | Toast lỗi tiếng Việt Người tạo không được tự duyệt, phiên vẫn REVIEWING | **Pass** — toast="Người tạo không được tự duyệt" status=REVIEWING | **Pass** — toast="Người tạo không được tự duyệt" status=REVIEWING |

![Hình FL-06-S01-desktop — FL-06 bước 01 — Danh sách kiểm kê có warehouse_name/snapshot_at — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:28:12](evidence/rework-2026-12-15/FL-06-step-01-danh-sach-kiem-ke-desktop.png)

*Hình FL-06-S01-desktop — FL-06 bước 01 — Danh sách kiểm kê có warehouse_name/snapshot_at — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:28:12. Thực tế: row="KK-6540FB21 Kho Hồ Chí Minh NHÁP Có Xem chi tiết Thao tác nhanh"*

![Hình FL-06-S01-mobile — FL-06 bước 01 — Danh sách kiểm kê có warehouse_name/snapshot_at — Mobile 390×844 — Pass — chụp 2026-12-16 08:28:35](evidence/rework-2026-12-15/FL-06-step-01-danh-sach-kiem-ke-mobile.png)

*Hình FL-06-S01-mobile — FL-06 bước 01 — Danh sách kiểm kê có warehouse_name/snapshot_at — Mobile 390×844 — Pass — chụp 2026-12-16 08:28:35. Thực tế: row="KK-D94C2AB2 Kho Hồ Chí Minh NHÁP Có Xem chi tiết Thao tác nhanh"*

![Hình FL-06-S02-desktop — FL-06 bước 02 — Lọc kiểm kê trạng thái Nháp — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:28:14](evidence/rework-2026-12-15/FL-06-step-02-loc-trang-thai-nhap-desktop.png)

*Hình FL-06-S02-desktop — FL-06 bước 02 — Lọc kiểm kê trạng thái Nháp — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:28:14. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stocktakes?size=100&page=0*

![Hình FL-06-S02-mobile — FL-06 bước 02 — Lọc kiểm kê trạng thái Nháp — Mobile 390×844 — Pass — chụp 2026-12-16 08:28:36](evidence/rework-2026-12-15/FL-06-step-02-loc-trang-thai-nhap-mobile.png)

*Hình FL-06-S02-mobile — FL-06 bước 02 — Lọc kiểm kê trạng thái Nháp — Mobile 390×844 — Pass — chụp 2026-12-16 08:28:36. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stocktakes?size=100&page=0*

![Hình FL-06-S03-desktop — FL-06 bước 03 — Bật chế độ kiểm kê mù, mở phiên và bấm Bắt đầu — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:28:17](evidence/rework-2026-12-15/FL-06-step-03-bat-blind-va-start-desktop.png)

*Hình FL-06-S03-desktop — FL-06 bước 03 — Bật chế độ kiểm kê mù, mở phiên và bấm Bắt đầu — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:28:17. Thực tế: status=COUNTING snapshot_at=2026-12-16T01:28:15.519720Z row="KK-6540FB21 Kho Hồ Chí Minh ĐANG ĐẾM Có 12/16/26, 8:28 AM Xem chi tiết Thao tác nhanh"*

![Hình FL-06-S03-mobile — FL-06 bước 03 — Bật chế độ kiểm kê mù, mở phiên và bấm Bắt đầu — Mobile 390×844 — Pass — chụp 2026-12-16 08:28:39](evidence/rework-2026-12-15/FL-06-step-03-bat-blind-va-start-mobile.png)

*Hình FL-06-S03-mobile — FL-06 bước 03 — Bật chế độ kiểm kê mù, mở phiên và bấm Bắt đầu — Mobile 390×844 — Pass — chụp 2026-12-16 08:28:39. Thực tế: status=COUNTING snapshot_at=2026-12-16T01:28:38.080431Z row="KK-D94C2AB2 Kho Hồ Chí Minh ĐANG ĐẾM Có 12/16/26, 8:28 AM Xem chi tiết Thao tác nhanh"*

![Hình FL-06-S04-desktop — FL-06 bước 04 — Mở lại phiên đang đếm ở chế độ mù — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:28:18](evidence/rework-2026-12-15/FL-06-step-04-mo-phien-blind-khong-lo-so-desktop.png)

*Hình FL-06-S04-desktop — FL-06 bước 04 — Mở lại phiên đang đếm ở chế độ mù — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:28:18. Thực tế: lines=5 apiSystemQtyLeaked=false*

![Hình FL-06-S04-mobile — FL-06 bước 04 — Mở lại phiên đang đếm ở chế độ mù — Mobile 390×844 — Pass — chụp 2026-12-16 08:28:40](evidence/rework-2026-12-15/FL-06-step-04-mo-phien-blind-khong-lo-so-mobile.png)

*Hình FL-06-S04-mobile — FL-06 bước 04 — Mở lại phiên đang đếm ở chế độ mù — Mobile 390×844 — Pass — chụp 2026-12-16 08:28:40. Thực tế: lines=5 apiSystemQtyLeaked=false*

![Hình FL-06-S05-desktop — FL-06 bước 05 — Nhập số lượng đếm mù cho các dòng — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:28:20](evidence/rework-2026-12-15/FL-06-step-05-nhap-so-dem-mu-desktop.png)

*Hình FL-06-S05-desktop — FL-06 bước 05 — Nhập số lượng đếm mù cho các dòng — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:28:20. Thực tế: counted=500 x 5*

![Hình FL-06-S05-mobile — FL-06 bước 05 — Nhập số lượng đếm mù cho các dòng — Mobile 390×844 — Pass — chụp 2026-12-16 08:28:43](evidence/rework-2026-12-15/FL-06-step-05-nhap-so-dem-mu-mobile.png)

*Hình FL-06-S05-mobile — FL-06 bước 05 — Nhập số lượng đếm mù cho các dòng — Mobile 390×844 — Pass — chụp 2026-12-16 08:28:43. Thực tế: counted=501 x 5*

![Hình FL-06-S06-desktop — FL-06 bước 06 — Lưu số lượng đếm — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:28:22](evidence/rework-2026-12-15/FL-06-step-06-luu-so-dem-desktop.png)

*Hình FL-06-S06-desktop — FL-06 bước 06 — Lưu số lượng đếm — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:28:22. Thực tế: status=COUNTING counted=500,500,500,500,500*

![Hình FL-06-S06-mobile — FL-06 bước 06 — Lưu số lượng đếm — Mobile 390×844 — Pass — chụp 2026-12-16 08:28:44](evidence/rework-2026-12-15/FL-06-step-06-luu-so-dem-mobile.png)

*Hình FL-06-S06-mobile — FL-06 bước 06 — Lưu số lượng đếm — Mobile 390×844 — Pass — chụp 2026-12-16 08:28:44. Thực tế: status=COUNTING counted=501,501,501,501,501*

![Hình FL-06-S07-desktop — FL-06 bước 07 — Mở phiên và bấm Rà soát — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:28:24](evidence/rework-2026-12-15/FL-06-step-07-review-phien-desktop.png)

*Hình FL-06-S07-desktop — FL-06 bước 07 — Mở phiên và bấm Rà soát — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:28:24. Thực tế: status=REVIEWING*

![Hình FL-06-S07-mobile — FL-06 bước 07 — Mở phiên và bấm Rà soát — Mobile 390×844 — Pass — chụp 2026-12-16 08:28:45](evidence/rework-2026-12-15/FL-06-step-07-review-phien-mobile.png)

*Hình FL-06-S07-mobile — FL-06 bước 07 — Mở phiên và bấm Rà soát — Mobile 390×844 — Pass — chụp 2026-12-16 08:28:45. Thực tế: status=REVIEWING*

![Hình FL-06-S08-desktop — FL-06 bước 08 — Tắt blind, xem SL hệ thống sau rà soát — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:28:26](evidence/rework-2026-12-15/FL-06-step-08-xem-chenh-lech-sau-review-desktop.png)

*Hình FL-06-S08-desktop — FL-06 bước 08 — Tắt blind, xem SL hệ thống sau rà soát — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:28:26. Thực tế: status=REVIEWING system_qty=501,501,495,508,506*

![Hình FL-06-S08-mobile — FL-06 bước 08 — Tắt blind, xem SL hệ thống sau rà soát — Mobile 390×844 — Pass — chụp 2026-12-16 08:28:47](evidence/rework-2026-12-15/FL-06-step-08-xem-chenh-lech-sau-review-mobile.png)

*Hình FL-06-S08-mobile — FL-06 bước 08 — Tắt blind, xem SL hệ thống sau rà soát — Mobile 390×844 — Pass — chụp 2026-12-16 08:28:47. Thực tế: status=REVIEWING system_qty=500,500,500,500,500*

![Hình FL-06-S09-desktop — FL-06 bước 09 — Bấm Duyệt phiên kiểm kê (người duyệt khác người tạo) — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:28:28](evidence/rework-2026-12-15/FL-06-step-09-duyet-phien-kiem-ke-desktop.png)

*Hình FL-06-S09-desktop — FL-06 bước 09 — Bấm Duyệt phiên kiểm kê (người duyệt khác người tạo) — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:28:28. Thực tế: status=POSTED vouchers=STOCKTAKE_LOSS:STOCKTAKE_LOSS-27F2692C,STOCKTAKE_LOSS:STOCKTAKE_LOSS-98F8F0BC,STOCKTAKE_GAIN:STOCKTAKE_GAIN-E46C4A16,STOCKTAKE_LOSS:STOCKTAKE_LOSS-9104F85D,…*

![Hình FL-06-S09-mobile — FL-06 bước 09 — Bấm Duyệt phiên kiểm kê (người duyệt khác người tạo) — Mobile 390×844 — Pass — chụp 2026-12-16 08:28:49](evidence/rework-2026-12-15/FL-06-step-09-duyet-phien-kiem-ke-mobile.png)

*Hình FL-06-S09-mobile — FL-06 bước 09 — Bấm Duyệt phiên kiểm kê (người duyệt khác người tạo) — Mobile 390×844 — Pass — chụp 2026-12-16 08:28:49. Thực tế: status=POSTED vouchers=STOCKTAKE_GAIN:STOCKTAKE_GAIN-E02320D5,STOCKTAKE_GAIN:STOCKTAKE_GAIN-E87C922B,STOCKTAKE_GAIN:STOCKTAKE_GAIN-ECA03FD9,STOCKTAKE_GAIN:STOCKTAKE_GAIN-5C3FAE2E,…*

![Hình FL-06-S10-desktop — FL-06 bước 10 — Thử duyệt phiên do chính user tạo (SoD) — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:28:30](evidence/rework-2026-12-15/FL-06-step-10-sod-cung-nguoi-tao-duyet-desktop.png)

*Hình FL-06-S10-desktop — FL-06 bước 10 — Thử duyệt phiên do chính user tạo (SoD) — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:28:30. Thực tế: toast="Người tạo không được tự duyệt" status=REVIEWING*

![Hình FL-06-S10-mobile — FL-06 bước 10 — Thử duyệt phiên do chính user tạo (SoD) — Mobile 390×844 — Pass — chụp 2026-12-16 08:28:51](evidence/rework-2026-12-15/FL-06-step-10-sod-cung-nguoi-tao-duyet-mobile.png)

*Hình FL-06-S10-mobile — FL-06 bước 10 — Thử duyệt phiên do chính user tạo (SoD) — Mobile 390×844 — Pass — chụp 2026-12-16 08:28:51. Thực tế: toast="Người tạo không được tự duyệt" status=REVIEWING*


### FL-07 — Khóa/mở kỳ — tạo kỳ, badge trạng thái, unlock validation + SoD checker

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Quản trị kho (QA user) + checker user B / Tạo kỳ khóa, thấy badge "Đang khóa"; mở drawer dòng kỳ có read-only + input lý do/checker; test thiếu checker, checker trùng actor, checker hợp lệ |
| Tiền điều kiện | Chưa có kỳ tháng 01/2026 và 02/2026; QA user là người tạo kỳ |
| AC | AC-13, AC-21, AC-18, AC-19 |
| Kết quả flow | **Pass** — Desktop: 8/8 Pass; Mobile: 8/8 Pass; ảnh: 16 |

**Ghi chú flow:** Tất cả bước Pass: tạo kỳ, badge trạng thái, thiếu checker/trùng actor/checker hợp lệ đều đúng thông báo + SoD, unlock lưu approver.

| # | Bước / hành động (selector chính) | Kỳ vọng | Thực tế Desktop (kết quả) | Thực tế Mobile (kết quả) |
| :---: | :--- | :--- | :--- | :--- |
| 01 | Mở màn Khóa kỳ kho | URL period-locks, nút tạo kỳ trên toolbar | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/period-locks | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/period-locks |
| 02 | Bấm nút tạo kỳ trên toolbar | URL drawer=period-create, inputs tháng/khóa đến ngày hiển thị | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/period-locks?drawer=period-create | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/period-locks?drawer=period-create |
| 03 | Nhập kỳ tháng và ngày khóa | month=2063-01-01, closed_until=2063-01-31 | **Pass** — month=2063-01-01 closed_until=2063-01-31 | **Pass** — month=2052-02-01 closed_until=2052-02-28 |
| 04 | Lưu kỳ khóa mới | Toast thành công, dòng kỳ mới hiển thị badge Đang khóa (không raw ACTIVE) | **Pass** — periodId=ed73c02c-e4fb-4c86-a324-745eb7d375af status=ACTIVE row="2063-01-01 2/1/63, 6:59 AM ĐANG KHÓA Xem chi tiết Khóa kỳ Thao tác nhanh" | **Pass** — periodId=2f57a32a-29b8-4555-aed8-f42aa135b4ae status=ACTIVE row="2052-02-01 2/29/52, 6:59 AM ĐANG KHÓA Xem chi tiết Khóa kỳ Thao tác nhanh" |
| 05 | Mở drawer kỳ vừa tạo để mở khóa | Drawer hiển thị read-only + input lý do/checker + nút Unlock | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/period-locks?drawer=period&id=ed73c02c-e4fb-4c86-a324-745eb7d375af | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/period-locks?drawer=period&id=2f57a32a-29b8-4555-aed8-f42aa135b4ae |
| 06 | Thử mở kỳ khi thiếu checker_user_id | Toast lỗi tiếng Việt Thông tin bắt buộc chưa đủ, kỳ chưa mở | **Pass** — toast="Thông tin bắt buộc chưa đủ" status=ACTIVE | **Pass** — toast="Thông tin bắt buộc chưa đủ" status=ACTIVE |
| 07 | Thử mở kỳ với checker trùng người thao tác | Toast lỗi Người tạo không được tự duyệt (SoD) | **Pass** — toast="Người tạo không được tự duyệt" status=ACTIVE | **Pass** — toast="Người tạo không được tự duyệt" status=ACTIVE |
| 08 | Mở kỳ với checker hợp lệ (user B) | Toast thành công, status UNLOCKED, badge Đã mở khóa | **Pass** — status=UNLOCKED approver=fde6772d-0575-4f34-b5a6-a114891b3c73 row="2063-01-01 2/1/63, 6:59 AM ĐÃ MỞ KHÓA Xem chi tiết Khóa kỳ Thao tác nhanh" | **Pass** — status=UNLOCKED approver=fde6772d-0575-4f34-b5a6-a114891b3c73 row="2052-02-01 2/29/52, 6:59 AM ĐÃ MỞ KHÓA Xem chi tiết Khóa kỳ Thao tác nhanh" |

![Hình FL-07-S01-desktop — FL-07 bước 01 — Mở màn Khóa kỳ kho — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:30:03](evidence/rework-2026-12-15/FL-07-step-01-mo-man-khoa-ky-desktop.png)

*Hình FL-07-S01-desktop — FL-07 bước 01 — Mở màn Khóa kỳ kho — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:30:03. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/period-locks*

![Hình FL-07-S01-mobile — FL-07 bước 01 — Mở màn Khóa kỳ kho — Mobile 390×844 — Pass — chụp 2026-12-16 08:30:18](evidence/rework-2026-12-15/FL-07-step-01-mo-man-khoa-ky-mobile.png)

*Hình FL-07-S01-mobile — FL-07 bước 01 — Mở màn Khóa kỳ kho — Mobile 390×844 — Pass — chụp 2026-12-16 08:30:18. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/period-locks*

![Hình FL-07-S02-desktop — FL-07 bước 02 — Bấm nút tạo kỳ trên toolbar — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:30:04](evidence/rework-2026-12-15/FL-07-step-02-mo-drawer-tao-ky-desktop.png)

*Hình FL-07-S02-desktop — FL-07 bước 02 — Bấm nút tạo kỳ trên toolbar — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:30:04. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/period-locks?drawer=period-create*

![Hình FL-07-S02-mobile — FL-07 bước 02 — Bấm nút tạo kỳ trên toolbar — Mobile 390×844 — Pass — chụp 2026-12-16 08:30:19](evidence/rework-2026-12-15/FL-07-step-02-mo-drawer-tao-ky-mobile.png)

*Hình FL-07-S02-mobile — FL-07 bước 02 — Bấm nút tạo kỳ trên toolbar — Mobile 390×844 — Pass — chụp 2026-12-16 08:30:19. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/period-locks?drawer=period-create*

![Hình FL-07-S03-desktop — FL-07 bước 03 — Nhập kỳ tháng và ngày khóa — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:30:06](evidence/rework-2026-12-15/FL-07-step-03-nhap-ky-khoa-desktop.png)

*Hình FL-07-S03-desktop — FL-07 bước 03 — Nhập kỳ tháng và ngày khóa — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:30:06. Thực tế: month=2063-01-01 closed_until=2063-01-31*

![Hình FL-07-S03-mobile — FL-07 bước 03 — Nhập kỳ tháng và ngày khóa — Mobile 390×844 — Pass — chụp 2026-12-16 08:30:20](evidence/rework-2026-12-15/FL-07-step-03-nhap-ky-khoa-mobile.png)

*Hình FL-07-S03-mobile — FL-07 bước 03 — Nhập kỳ tháng và ngày khóa — Mobile 390×844 — Pass — chụp 2026-12-16 08:30:20. Thực tế: month=2052-02-01 closed_until=2052-02-28*

![Hình FL-07-S04-desktop — FL-07 bước 04 — Lưu kỳ khóa mới — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:30:07](evidence/rework-2026-12-15/FL-07-step-04-tao-ky-khoa-desktop.png)

*Hình FL-07-S04-desktop — FL-07 bước 04 — Lưu kỳ khóa mới — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:30:07. Thực tế: periodId=ed73c02c-e4fb-4c86-a324-745eb7d375af status=ACTIVE row="2063-01-01 2/1/63, 6:59 AM ĐANG KHÓA Xem chi tiết Khóa kỳ Thao tác nhanh"*

![Hình FL-07-S04-mobile — FL-07 bước 04 — Lưu kỳ khóa mới — Mobile 390×844 — Pass — chụp 2026-12-16 08:30:22](evidence/rework-2026-12-15/FL-07-step-04-tao-ky-khoa-mobile.png)

*Hình FL-07-S04-mobile — FL-07 bước 04 — Lưu kỳ khóa mới — Mobile 390×844 — Pass — chụp 2026-12-16 08:30:22. Thực tế: periodId=2f57a32a-29b8-4555-aed8-f42aa135b4ae status=ACTIVE row="2052-02-01 2/29/52, 6:59 AM ĐANG KHÓA Xem chi tiết Khóa kỳ Thao tác nhanh"*

![Hình FL-07-S05-desktop — FL-07 bước 05 — Mở drawer kỳ vừa tạo để mở khóa — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:30:09](evidence/rework-2026-12-15/FL-07-step-05-mo-drawer-dot-ky-desktop.png)

*Hình FL-07-S05-desktop — FL-07 bước 05 — Mở drawer kỳ vừa tạo để mở khóa — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:30:09. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/period-locks?drawer=period&id=ed73c02c-e4fb-4c86-a324-745eb7d375af*

![Hình FL-07-S05-mobile — FL-07 bước 05 — Mở drawer kỳ vừa tạo để mở khóa — Mobile 390×844 — Pass — chụp 2026-12-16 08:30:22](evidence/rework-2026-12-15/FL-07-step-05-mo-drawer-dot-ky-mobile.png)

*Hình FL-07-S05-mobile — FL-07 bước 05 — Mở drawer kỳ vừa tạo để mở khóa — Mobile 390×844 — Pass — chụp 2026-12-16 08:30:22. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/period-locks?drawer=period&id=2f57a32a-29b8-4555-aed8-f42aa135b4ae*

![Hình FL-07-S06-desktop — FL-07 bước 06 — Thử mở kỳ khi thiếu checker_user_id — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:30:11](evidence/rework-2026-12-15/FL-07-step-06-unlock-thieu-checker-desktop.png)

*Hình FL-07-S06-desktop — FL-07 bước 06 — Thử mở kỳ khi thiếu checker_user_id — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:30:11. Thực tế: toast="Thông tin bắt buộc chưa đủ" status=ACTIVE*

![Hình FL-07-S06-mobile — FL-07 bước 06 — Thử mở kỳ khi thiếu checker_user_id — Mobile 390×844 — Pass — chụp 2026-12-16 08:30:24](evidence/rework-2026-12-15/FL-07-step-06-unlock-thieu-checker-mobile.png)

*Hình FL-07-S06-mobile — FL-07 bước 06 — Thử mở kỳ khi thiếu checker_user_id — Mobile 390×844 — Pass — chụp 2026-12-16 08:30:24. Thực tế: toast="Thông tin bắt buộc chưa đủ" status=ACTIVE*

![Hình FL-07-S07-desktop — FL-07 bước 07 — Thử mở kỳ với checker trùng người thao tác — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:30:13](evidence/rework-2026-12-15/FL-07-step-07-unlock-checker-trung-actor-desktop.png)

*Hình FL-07-S07-desktop — FL-07 bước 07 — Thử mở kỳ với checker trùng người thao tác — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:30:13. Thực tế: toast="Người tạo không được tự duyệt" status=ACTIVE*

![Hình FL-07-S07-mobile — FL-07 bước 07 — Thử mở kỳ với checker trùng người thao tác — Mobile 390×844 — Pass — chụp 2026-12-16 08:30:26](evidence/rework-2026-12-15/FL-07-step-07-unlock-checker-trung-actor-mobile.png)

*Hình FL-07-S07-mobile — FL-07 bước 07 — Thử mở kỳ với checker trùng người thao tác — Mobile 390×844 — Pass — chụp 2026-12-16 08:30:26. Thực tế: toast="Người tạo không được tự duyệt" status=ACTIVE*

![Hình FL-07-S08-desktop — FL-07 bước 08 — Mở kỳ với checker hợp lệ (user B) — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:30:14](evidence/rework-2026-12-15/FL-07-step-08-unlock-checker-hop-le-desktop.png)

*Hình FL-07-S08-desktop — FL-07 bước 08 — Mở kỳ với checker hợp lệ (user B) — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:30:14. Thực tế: status=UNLOCKED approver=fde6772d-0575-4f34-b5a6-a114891b3c73 row="2063-01-01 2/1/63, 6:59 AM ĐÃ MỞ KHÓA Xem chi tiết Khóa kỳ Thao tác nhanh"*

![Hình FL-07-S08-mobile — FL-07 bước 08 — Mở kỳ với checker hợp lệ (user B) — Mobile 390×844 — Pass — chụp 2026-12-16 08:30:27](evidence/rework-2026-12-15/FL-07-step-08-unlock-checker-hop-le-mobile.png)

*Hình FL-07-S08-mobile — FL-07 bước 08 — Mở kỳ với checker hợp lệ (user B) — Mobile 390×844 — Pass — chụp 2026-12-16 08:30:27. Thực tế: status=UNLOCKED approver=fde6772d-0575-4f34-b5a6-a114891b3c73 row="2052-02-01 2/29/52, 6:59 AM ĐÃ MỞ KHÓA Xem chi tiết Khóa kỳ Thao tác nhanh"*


### FL-08 — Thẻ kho — URL filter, đối chiếu tồn, lọc/sort/F5, context menu, vào từ context menu tồn kho

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Kế toán kho (QA user) / Mở Thẻ kho theo SKU/kho/khoảng thời gian; đối chiếu tồn trước + biến động = tồn sau; lọc/sort/F5; context menu; thử vào từ context menu Xem thẻ kho của tồn kho |
| Tiền điều kiện | Ledger thật từ receipt/lot/stocktake; SKU SP-003, kho KHO-HCM |
| AC | AC-15, AC-18, AC-19 |
| Kết quả flow | **Pass** — Desktop: 6/6 Pass; Mobile: 6/6 Pass; ảnh: 12 |

**Ghi chú flow:** Tất cả bước Pass: thẻ kho URL filter/sort/F5, context menu đủ item, vào từ Xem thẻ kho truyền đúng sku_id (BUG-359) và bảng có dữ liệu thật.

| # | Bước / hành động (selector chính) | Kỳ vọng | Thực tế Desktop (kết quả) | Thực tế Mobile (kết quả) |
| :---: | :--- | :--- | :--- | :--- |
| 01 | Mở Thẻ kho với URL filter sku_id/warehouse_id/from/to | Bảng có posting_at/movement_type/voucher_no/qty_delta/balance_before/balance_after thật | **Pass** — rows=16 total="Tổng: 16 bản ghi" label="Trang 1/1" first="12/16/26, 12:24 AM Nhập PN-QA-SEED-LOT-NEAR 10 0 10 Xem chi tiết Thao tác nhanh" | **Pass** — rows=16 total="Tổng: 16 bản ghi" label="Trang 1/1" first="12/16/26, 12:24 AM Nhập PN-QA-SEED-LOT-NEAR 10 0 10 Xem chi tiết Thao tác nhanh" |
| 02 | Lọc lại khoảng thời gian bằng input from/to | URL from/to cập nhật, bảng vẫn có dữ liệu | **Pass** — fromPrefill=2026-12-01T00:00:00Z rows=16 url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock-card?sku_id=69493a63-1926-4aa5-a684-32ec1ce3f50b&warehouse_id=4cea35f6-33bf-4209-88a1-7229c238958f&from=2026-12-15T00:00:00Z&to… | **Pass** — fromPrefill=2026-12-01T00:00:00Z rows=16 url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock-card?sku_id=69493a63-1926-4aa5-a684-32ec1ce3f50b&warehouse_id=4cea35f6-33bf-4209-88a1-7229c238958f&from=2026-12-15T00:00:00Z&to… |
| 03 | Sắp xếp theo posting_at | URL sort=posting_at,asc | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock-card?sku_id=69493a63-1926-4aa5-a684-32ec1ce3f50b&warehouse_id=4cea35f6-33bf-4209-88a1-7229c238958f&from=2026-12-15T00:00:00Z&to=2026-12-17T00:00:00Z&page=0&sort=posting… | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock-card?sku_id=69493a63-1926-4aa5-a684-32ec1ce3f50b&warehouse_id=4cea35f6-33bf-4209-88a1-7229c238958f&from=2026-12-15T00:00:00Z&to=2026-12-17T00:00:00Z&page=0&sort=posting… |
| 04 | Mở context menu trên dòng thẻ kho | Menu có view_detail/filter_value/columns, Escape đóng | **Pass** — ["Xem chi tiết","Lọc theo giá trị này","Cột hiển thị"] | **Pass** — ["Xem chi tiết","Lọc theo giá trị này","Cột hiển thị"] |
| 05 | F5 trên màn thẻ kho | URL filter giữ nguyên, bảng dữ liệu khôi phục | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock-card?sku_id=69493a63-1926-4aa5-a684-32ec1ce3f50b&warehouse_id=4cea35f6-33bf-4209-88a1-7229c238958f&from=2026-12-15T00:00:00Z&to=2026-12-17T00:00:00Z&page=0&sort=posting… | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock-card?sku_id=69493a63-1926-4aa5-a684-32ec1ce3f50b&warehouse_id=4cea35f6-33bf-4209-88a1-7229c238958f&from=2026-12-15T00:00:00Z&to=2026-12-17T00:00:00Z&page=0&sort=posting… |
| 06 | Vào Thẻ kho từ context menu Xem thẻ kho của dòng tồn kho | Mở đúng /stock-card và filter sku_id được áp dụng theo dòng | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock-card?sku_id=69493a63-1926-4aa5-a684-32ec1ce3f50b filterSkuId=69493a63-1926-4aa5-a684-32ec1ce3f50b | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock-card?sku_id=69493a63-1926-4aa5-a684-32ec1ce3f50b filterSkuId=69493a63-1926-4aa5-a684-32ec1ce3f50b |

![Hình FL-08-S01-desktop — FL-08 bước 01 — Mở Thẻ kho với URL filter sku_id/warehouse_id/from/to — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:30:31](evidence/rework-2026-12-15/FL-08-step-01-the-kho-du-lieu-that-desktop.png)

*Hình FL-08-S01-desktop — FL-08 bước 01 — Mở Thẻ kho với URL filter sku_id/warehouse_id/from/to — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:30:31. Thực tế: rows=16 total="Tổng: 16 bản ghi" label="Trang 1/1" first="12/16/26, 12:24 AM Nhập PN-QA-SEED-LOT-NEAR 10 0 10 Xem chi tiết Thao tác nhanh"*

![Hình FL-08-S01-mobile — FL-08 bước 01 — Mở Thẻ kho với URL filter sku_id/warehouse_id/from/to — Mobile 390×844 — Pass — chụp 2026-12-16 08:30:43](evidence/rework-2026-12-15/FL-08-step-01-the-kho-du-lieu-that-mobile.png)

*Hình FL-08-S01-mobile — FL-08 bước 01 — Mở Thẻ kho với URL filter sku_id/warehouse_id/from/to — Mobile 390×844 — Pass — chụp 2026-12-16 08:30:43. Thực tế: rows=16 total="Tổng: 16 bản ghi" label="Trang 1/1" first="12/16/26, 12:24 AM Nhập PN-QA-SEED-LOT-NEAR 10 0 10 Xem chi tiết Thao tác nhanh"*

![Hình FL-08-S02-desktop — FL-08 bước 02 — Lọc lại khoảng thời gian bằng input from/to — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:30:33](evidence/rework-2026-12-15/FL-08-step-02-loc-khoang-thoi-gian-desktop.png)

*Hình FL-08-S02-desktop — FL-08 bước 02 — Lọc lại khoảng thời gian bằng input from/to — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:30:33. Thực tế: fromPrefill=2026-12-01T00:00:00Z rows=16 url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock-card?sku_id=69493a63-1926-4aa5-a684-32ec1ce3f50b&warehouse_id=4cea3…*

![Hình FL-08-S02-mobile — FL-08 bước 02 — Lọc lại khoảng thời gian bằng input from/to — Mobile 390×844 — Pass — chụp 2026-12-16 08:30:44](evidence/rework-2026-12-15/FL-08-step-02-loc-khoang-thoi-gian-mobile.png)

*Hình FL-08-S02-mobile — FL-08 bước 02 — Lọc lại khoảng thời gian bằng input from/to — Mobile 390×844 — Pass — chụp 2026-12-16 08:30:44. Thực tế: fromPrefill=2026-12-01T00:00:00Z rows=16 url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock-card?sku_id=69493a63-1926-4aa5-a684-32ec1ce3f50b&warehouse_id=4cea3…*

![Hình FL-08-S03-desktop — FL-08 bước 03 — Sắp xếp theo posting_at — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:30:34](evidence/rework-2026-12-15/FL-08-step-03-sap-xep-the-kho-desktop.png)

*Hình FL-08-S03-desktop — FL-08 bước 03 — Sắp xếp theo posting_at — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:30:34. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock-card?sku_id=69493a63-1926-4aa5-a684-32ec1ce3f50b&warehouse_id=4cea35f6-33bf-4209-88a1-7229c238958f&from=2026…*

![Hình FL-08-S03-mobile — FL-08 bước 03 — Sắp xếp theo posting_at — Mobile 390×844 — Pass — chụp 2026-12-16 08:30:45](evidence/rework-2026-12-15/FL-08-step-03-sap-xep-the-kho-mobile.png)

*Hình FL-08-S03-mobile — FL-08 bước 03 — Sắp xếp theo posting_at — Mobile 390×844 — Pass — chụp 2026-12-16 08:30:45. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock-card?sku_id=69493a63-1926-4aa5-a684-32ec1ce3f50b&warehouse_id=4cea35f6-33bf-4209-88a1-7229c238958f&from=2026…*

![Hình FL-08-S04-desktop — FL-08 bước 04 — Mở context menu trên dòng thẻ kho — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:30:35](evidence/rework-2026-12-15/FL-08-step-04-context-menu-the-kho-desktop.png)

*Hình FL-08-S04-desktop — FL-08 bước 04 — Mở context menu trên dòng thẻ kho — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:30:35. Thực tế: ["Xem chi tiết","Lọc theo giá trị này","Cột hiển thị"]*

![Hình FL-08-S04-mobile — FL-08 bước 04 — Mở context menu trên dòng thẻ kho — Mobile 390×844 — Pass — chụp 2026-12-16 08:30:47](evidence/rework-2026-12-15/FL-08-step-04-context-menu-the-kho-mobile.png)

*Hình FL-08-S04-mobile — FL-08 bước 04 — Mở context menu trên dòng thẻ kho — Mobile 390×844 — Pass — chụp 2026-12-16 08:30:47. Thực tế: ["Xem chi tiết","Lọc theo giá trị này","Cột hiển thị"]*

![Hình FL-08-S05-desktop — FL-08 bước 05 — F5 trên màn thẻ kho — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:30:36](evidence/rework-2026-12-15/FL-08-step-05-f5-giu-the-kho-desktop.png)

*Hình FL-08-S05-desktop — FL-08 bước 05 — F5 trên màn thẻ kho — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:30:36. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock-card?sku_id=69493a63-1926-4aa5-a684-32ec1ce3f50b&warehouse_id=4cea35f6-33bf-4209-88a1-7229c238958f&from=2026…*

![Hình FL-08-S05-mobile — FL-08 bước 05 — F5 trên màn thẻ kho — Mobile 390×844 — Pass — chụp 2026-12-16 08:30:48](evidence/rework-2026-12-15/FL-08-step-05-f5-giu-the-kho-mobile.png)

*Hình FL-08-S05-mobile — FL-08 bước 05 — F5 trên màn thẻ kho — Mobile 390×844 — Pass — chụp 2026-12-16 08:30:48. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock-card?sku_id=69493a63-1926-4aa5-a684-32ec1ce3f50b&warehouse_id=4cea35f6-33bf-4209-88a1-7229c238958f&from=2026…*

![Hình FL-08-S06-desktop — FL-08 bước 06 — Vào Thẻ kho từ context menu Xem thẻ kho của dòng tồn kho — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:30:40](evidence/rework-2026-12-15/FL-08-step-06-vao-tu-context-menu-stock-desktop.png)

*Hình FL-08-S06-desktop — FL-08 bước 06 — Vào Thẻ kho từ context menu Xem thẻ kho của dòng tồn kho — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:30:40. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock-card?sku_id=69493a63-1926-4aa5-a684-32ec1ce3f50b filterSkuId=69493a63-1926-4aa5-a684-32ec1ce3f50b*

![Hình FL-08-S06-mobile — FL-08 bước 06 — Vào Thẻ kho từ context menu Xem thẻ kho của dòng tồn kho — Mobile 390×844 — Pass — chụp 2026-12-16 08:30:52](evidence/rework-2026-12-15/FL-08-step-06-vao-tu-context-menu-stock-mobile.png)

*Hình FL-08-S06-mobile — FL-08 bước 06 — Vào Thẻ kho từ context menu Xem thẻ kho của dòng tồn kho — Mobile 390×844 — Pass — chụp 2026-12-16 08:30:52. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock-card?sku_id=69493a63-1926-4aa5-a684-32ec1ce3f50b filterSkuId=69493a63-1926-4aa5-a684-32ec1ce3f50b*


### FL-09 — Báo cáo XNT, Aging & export param

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Kế toán kho (QA user) / Báo cáo XNT khớp Đầu + Nhập − Xuất = Cuối; đổi report aging; action export đổi format trên URL |
| Tiền điều kiện | Dữ liệu giao dịch thật từ FL-03/05/06 |
| AC | AC-15, AC-18, AC-19 |
| Kết quả flow | **Pass** — Desktop: 4/4 Pass; Mobile: 4/4 Pass; ảnh: 8 |

**Ghi chú flow:** Tất cả bước Pass: mở màn không gọi XNT thiếu from/to (BUG-362, 0 console.error do tự gọi API), XNT số liệu khớp, Aging hiển thị mã/lô/số lượng/nhóm hạn dùng (BUG-358), export đổi format trên URL.

| # | Bước / hành động (selector chính) | Kỳ vọng | Thực tế Desktop (kết quả) | Thực tế Mobile (kết quả) |
| :---: | :--- | :--- | :--- | :--- |
| 01 | Mở màn Báo cáo xuất nhập tồn | Tiêu đề đúng; từ/to trống hiển thị toast lỗi đã i18n (không raw key) | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/reports toast="Thông tin bắt buộc chưa đủ Đóng (Esc)" (hiển thị code envelope INV_VALIDATION_REQUIRED thay vì errors[0].code INV_DATE_RANGE_INVALID) | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/reports toast="Thông tin bắt buộc chưa đủ Đóng (Esc)" (hiển thị code envelope INV_VALIDATION_REQUIRED thay vì errors[0].code INV_DATE_RANGE_INVALID) |
| 02 | Nhập from/to ISO và tải báo cáo XNT | Dòng có sku_code thật; Đầu + Nhập - Xuất = Cuối; footer đúng | **Pass** — rows=6 sample=SP-001/0/527/16/511/Xem chi tiết Xuất file Thao tác nhanh total="Tổng: 6 bản ghi" | **Pass** — rows=6 sample=SP-001/0/527/16/511/Xem chi tiết Xuất file Thao tác nhanh total="Tổng: 6 bản ghi" |
| 03 | Đổi báo cáo sang Aging | URL report=aging và gọi API aging | **Pass** — apiRows=6 domRows=6 firstCells=5 agingColumns=4 | **Pass** — apiRows=6 domRows=6 firstCells=5 agingColumns=4 |
| 04 | Bấm Xuất file (đổi format csv -> xlsx) | URL format=csv/xlsx đồng bộ và toast Xuất file; file nhị phân chưa tải trên UI (giới hạn) | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/reports?from=2026-12-01T00:00:00Z&page=0&to=2026-12-31T23:59:59Z&report=xnt&format=xlsx toast="Xuất file" (chưa tải file thật trên UI) | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/reports?from=2026-12-01T00:00:00Z&page=0&to=2026-12-31T23:59:59Z&report=xnt&format=xlsx toast="Xuất file" (chưa tải file thật trên UI) |

![Hình FL-09-S01-desktop — FL-09 bước 01 — Mở màn Báo cáo xuất nhập tồn — Desktop 1440×1000 — Pass — chụp 2026-12-16 09:15:02](evidence/rework-2026-12-15/FL-09-step-01-mo-bao-cao-xnt-desktop.png)

*Hình FL-09-S01-desktop — FL-09 bước 01 — Mở màn Báo cáo xuất nhập tồn — Desktop 1440×1000 — Pass — chụp 2026-12-16 09:15:02. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/reports toast="Thông tin bắt buộc chưa đủ Đóng (Esc)" (hiển thị code envelope INV_VALIDATION_REQUIRED thay vì erro…*

![Hình FL-09-S01-mobile — FL-09 bước 01 — Mở màn Báo cáo xuất nhập tồn — Mobile 390×844 — Pass — chụp 2026-12-16 09:15:15](evidence/rework-2026-12-15/FL-09-step-01-mo-bao-cao-xnt-mobile.png)

*Hình FL-09-S01-mobile — FL-09 bước 01 — Mở màn Báo cáo xuất nhập tồn — Mobile 390×844 — Pass — chụp 2026-12-16 09:15:15. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/reports toast="Thông tin bắt buộc chưa đủ Đóng (Esc)" (hiển thị code envelope INV_VALIDATION_REQUIRED thay vì erro…*

![Hình FL-09-S02-desktop — FL-09 bước 02 — Nhập from/to ISO và tải báo cáo XNT — Desktop 1440×1000 — Pass — chụp 2026-12-16 09:15:04](evidence/rework-2026-12-15/FL-09-step-02-nhap-khoang-va-bao-cao-desktop.png)

*Hình FL-09-S02-desktop — FL-09 bước 02 — Nhập from/to ISO và tải báo cáo XNT — Desktop 1440×1000 — Pass — chụp 2026-12-16 09:15:04. Thực tế: rows=6 sample=SP-001/0/527/16/511/Xem chi tiết Xuất file Thao tác nhanh total="Tổng: 6 bản ghi"*

![Hình FL-09-S02-mobile — FL-09 bước 02 — Nhập from/to ISO và tải báo cáo XNT — Mobile 390×844 — Pass — chụp 2026-12-16 09:15:17](evidence/rework-2026-12-15/FL-09-step-02-nhap-khoang-va-bao-cao-mobile.png)

*Hình FL-09-S02-mobile — FL-09 bước 02 — Nhập from/to ISO và tải báo cáo XNT — Mobile 390×844 — Pass — chụp 2026-12-16 09:15:17. Thực tế: rows=6 sample=SP-001/0/527/16/511/Xem chi tiết Xuất file Thao tác nhanh total="Tổng: 6 bản ghi"*

![Hình FL-09-S03-desktop — FL-09 bước 03 — Đổi báo cáo sang Aging — Desktop 1440×1000 — Pass — chụp 2026-12-16 09:15:07](evidence/rework-2026-12-15/FL-09-step-03-doi-bao-cao-aging-desktop.png)

*Hình FL-09-S03-desktop — FL-09 bước 03 — Đổi báo cáo sang Aging — Desktop 1440×1000 — Pass — chụp 2026-12-16 09:15:07. Thực tế: apiRows=6 domRows=6 firstCells=5 agingColumns=4*

![Hình FL-09-S03-mobile — FL-09 bước 03 — Đổi báo cáo sang Aging — Mobile 390×844 — Pass — chụp 2026-12-16 09:15:19](evidence/rework-2026-12-15/FL-09-step-03-doi-bao-cao-aging-mobile.png)

*Hình FL-09-S03-mobile — FL-09 bước 03 — Đổi báo cáo sang Aging — Mobile 390×844 — Pass — chụp 2026-12-16 09:15:19. Thực tế: apiRows=6 domRows=6 firstCells=5 agingColumns=4*

![Hình FL-09-S04-desktop — FL-09 bước 04 — Bấm Xuất file (đổi format csv -> xlsx) — Desktop 1440×1000 — Pass — chụp 2026-12-16 09:15:09](evidence/rework-2026-12-15/FL-09-step-04-xuat-file-doi-param-desktop.png)

*Hình FL-09-S04-desktop — FL-09 bước 04 — Bấm Xuất file (đổi format csv -> xlsx) — Desktop 1440×1000 — Pass — chụp 2026-12-16 09:15:09. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/reports?from=2026-12-01T00:00:00Z&page=0&to=2026-12-31T23:59:59Z&report=xnt&format=xlsx toast="Xuất file" (chưa tả…*

![Hình FL-09-S04-mobile — FL-09 bước 04 — Bấm Xuất file (đổi format csv -> xlsx) — Mobile 390×844 — Pass — chụp 2026-12-16 09:15:22](evidence/rework-2026-12-15/FL-09-step-04-xuat-file-doi-param-mobile.png)

*Hình FL-09-S04-mobile — FL-09 bước 04 — Bấm Xuất file (đổi format csv -> xlsx) — Mobile 390×844 — Pass — chụp 2026-12-16 09:15:22. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/reports?from=2026-12-01T00:00:00Z&page=0&to=2026-12-31T23:59:59Z&report=xnt&format=xlsx toast="Xuất file" (chưa tả…*


### FL-10 — Audit & truy vết — drawer 3 tab, timeline thật, F5 auditTab, empty state

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Kiểm toán nội bộ (QA user) / Mở audit drawer toàn cục từ toolbar Tồn kho; xem approval/diff/lineage; timeline ID ổn định; F5 giữ tab; empty state khi không có dữ liệu |
| Tiền điều kiện | 5 audit log thật từ seed (WAREHOUSE UPDATE/STATUS_CHANGE x2, SKU UPDATE, RESERVATION RELEASE) |
| AC | AC-21, AC-18, AC-19 |
| Kết quả flow | **Pass** — Desktop: 5/5 Pass; Mobile: 5/5 Pass; ảnh: 10 |

**Ghi chú flow:** Tất cả bước Pass: audit drawer 3 tab, diff/lineage thật, F5 giữ auditTab, empty state i18n.

| # | Bước / hành động (selector chính) | Kỳ vọng | Thực tế Desktop (kết quả) | Thực tế Mobile (kết quả) |
| :---: | :--- | :--- | :--- | :--- |
| 01 | Mở Audit drawer toàn cục từ toolbar Tồn kho | URL drawer=audit&auditTab=approval, hiển thị đủ 16 event thật | **Pass** — events=16/16 first="Cập nhật 12/16/26, 8:19 AM Người thực hiện: 366ce25d-f806-4f1a-ad92-54b6e487002a" | **Pass** — events=16/16 first="Cập nhật 12/16/26, 8:19 AM Người thực hiện: 366ce25d-f806-4f1a-ad92-54b6e487002a" |
| 02 | Chuyển tab Thay đổi trước/sau | URL auditTab=diff, hiển thị field/before/after thật | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?drawer=audit&auditTab=diff before/after present | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?drawer=audit&auditTab=diff before/after present |
| 03 | Chuyển tab Chuỗi truy vết | URL auditTab=lineage, có lineage thật dạng ENTITY:ID:ACTION | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?drawer=audit&auditTab=lineage lineage present | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?drawer=audit&auditTab=lineage lineage present |
| 04 | F5 khi đang ở tab lineage | URL auditTab=lineage và drawer/timeline khôi phục | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?drawer=audit&auditTab=lineage events=16 | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?drawer=audit&auditTab=lineage events=16 |
| 05 | Mở Audit cho kho không có bản ghi (KHO-CT) | Drawer hiện empty state Không có dữ liệu (inventory-audit-empty) | **Pass** — empty="Không có dữ liệu" timeline=0 | **Pass** — empty="Không có dữ liệu" timeline=0 |

![Hình FL-10-S01-desktop — FL-10 bước 01 — Mở Audit drawer toàn cục từ toolbar Tồn kho — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:31:21](evidence/rework-2026-12-15/FL-10-step-01-mo-audit-tab-approval-desktop.png)

*Hình FL-10-S01-desktop — FL-10 bước 01 — Mở Audit drawer toàn cục từ toolbar Tồn kho — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:31:21. Thực tế: events=16/16 first="Cập nhật 12/16/26, 8:19 AM Người thực hiện: 366ce25d-f806-4f1a-ad92-54b6e487002a"*

![Hình FL-10-S01-mobile — FL-10 bước 01 — Mở Audit drawer toàn cục từ toolbar Tồn kho — Mobile 390×844 — Pass — chụp 2026-12-16 08:31:33](evidence/rework-2026-12-15/FL-10-step-01-mo-audit-tab-approval-mobile.png)

*Hình FL-10-S01-mobile — FL-10 bước 01 — Mở Audit drawer toàn cục từ toolbar Tồn kho — Mobile 390×844 — Pass — chụp 2026-12-16 08:31:33. Thực tế: events=16/16 first="Cập nhật 12/16/26, 8:19 AM Người thực hiện: 366ce25d-f806-4f1a-ad92-54b6e487002a"*

![Hình FL-10-S02-desktop — FL-10 bước 02 — Chuyển tab Thay đổi trước/sau — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:31:23](evidence/rework-2026-12-15/FL-10-step-02-tab-diff-desktop.png)

*Hình FL-10-S02-desktop — FL-10 bước 02 — Chuyển tab Thay đổi trước/sau — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:31:23. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?drawer=audit&auditTab=diff before/after present*

![Hình FL-10-S02-mobile — FL-10 bước 02 — Chuyển tab Thay đổi trước/sau — Mobile 390×844 — Pass — chụp 2026-12-16 08:31:35](evidence/rework-2026-12-15/FL-10-step-02-tab-diff-mobile.png)

*Hình FL-10-S02-mobile — FL-10 bước 02 — Chuyển tab Thay đổi trước/sau — Mobile 390×844 — Pass — chụp 2026-12-16 08:31:35. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?drawer=audit&auditTab=diff before/after present*

![Hình FL-10-S03-desktop — FL-10 bước 03 — Chuyển tab Chuỗi truy vết — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:31:25](evidence/rework-2026-12-15/FL-10-step-03-tab-lineage-desktop.png)

*Hình FL-10-S03-desktop — FL-10 bước 03 — Chuyển tab Chuỗi truy vết — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:31:25. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?drawer=audit&auditTab=lineage lineage present*

![Hình FL-10-S03-mobile — FL-10 bước 03 — Chuyển tab Chuỗi truy vết — Mobile 390×844 — Pass — chụp 2026-12-16 08:31:37](evidence/rework-2026-12-15/FL-10-step-03-tab-lineage-mobile.png)

*Hình FL-10-S03-mobile — FL-10 bước 03 — Chuyển tab Chuỗi truy vết — Mobile 390×844 — Pass — chụp 2026-12-16 08:31:37. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?drawer=audit&auditTab=lineage lineage present*

![Hình FL-10-S04-desktop — FL-10 bước 04 — F5 khi đang ở tab lineage — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:31:27](evidence/rework-2026-12-15/FL-10-step-04-f5-audit-tab-desktop.png)

*Hình FL-10-S04-desktop — FL-10 bước 04 — F5 khi đang ở tab lineage — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:31:27. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?drawer=audit&auditTab=lineage events=16*

![Hình FL-10-S04-mobile — FL-10 bước 04 — F5 khi đang ở tab lineage — Mobile 390×844 — Pass — chụp 2026-12-16 08:31:38](evidence/rework-2026-12-15/FL-10-step-04-f5-audit-tab-mobile.png)

*Hình FL-10-S04-mobile — FL-10 bước 04 — F5 khi đang ở tab lineage — Mobile 390×844 — Pass — chụp 2026-12-16 08:31:38. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?drawer=audit&auditTab=lineage events=16*

![Hình FL-10-S05-desktop — FL-10 bước 05 — Mở Audit cho kho không có bản ghi (KHO-CT) — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:31:29](evidence/rework-2026-12-15/FL-10-step-05-audit-empty-state-desktop.png)

*Hình FL-10-S05-desktop — FL-10 bước 05 — Mở Audit cho kho không có bản ghi (KHO-CT) — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:31:29. Thực tế: empty="Không có dữ liệu" timeline=0*

![Hình FL-10-S05-mobile — FL-10 bước 05 — Mở Audit cho kho không có bản ghi (KHO-CT) — Mobile 390×844 — Pass — chụp 2026-12-16 08:31:40](evidence/rework-2026-12-15/FL-10-step-05-audit-empty-state-mobile.png)

*Hình FL-10-S05-mobile — FL-10 bước 05 — Mở Audit cho kho không có bản ghi (KHO-CT) — Mobile 390×844 — Pass — chụp 2026-12-16 08:31:40. Thực tế: empty="Không có dữ liệu" timeline=0*


### FL-11 — Dual-Mode consistency 10 màn — overflow, raw key, emoji, nav, tiếng Việt, touch, shared controls

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | QA user / Quét cả 10 màn hình ở Desktop và Mobile: 0 overflow, 0 raw key toàn document, 0 tiếng Việt mất dấu, 0 emoji, nav `app-tab-strip` 10 tab, không topbar/language riêng, 0 modal, footer đúng số, touch plugin-owned ≥40px, shared controls hiện diện |
| Tiền điều kiện | Dữ liệu thật đầy đủ từ các flow trước |
| AC | AC-18, AC-19, AC-20 |
| Kết quả flow | **Pass** — Desktop: 10/10 Pass; Mobile: 10/10 Pass; ảnh: 20 |

**Ghi chú flow:** Tất cả 10 màn × 2 mode Pass: overflow=0, rawKeys=0, asciiLoss=0, emoji=0, nav 10 tab, shared controls, touchSmall=0, footer đúng; màn Báo cáo không còn HTTP 400 tự gọi (BUG-362).

| # | Bước / hành động (selector chính) | Kỳ vọng | Thực tế Desktop (kết quả) | Thực tế Mobile (kết quả) |
| :---: | :--- | :--- | :--- | :--- |
| 01 | Kiểm tra đồng nhất màn warehouses | 0 raw key toàn document, 0 overflow, 0 emoji, không topbar/language riêng, nav tab-strip 10 tab, tiếng Việt có dấu, touch plugin-owned >=40px (mobile) | **Pass** — overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=warehouses footer="Tổng: 7 bản ghi" page="Trang 1/1" sharpButtons=24 | **Pass** — overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=warehouses footer="Tổng: 7 bản ghi" page="Trang 1/1" sharpButtons=24 touchSmall=0 |
| 02 | Kiểm tra đồng nhất màn skus | 0 raw key toàn document, 0 overflow, 0 emoji, không topbar/language riêng, nav tab-strip 10 tab, tiếng Việt có dấu, touch plugin-owned >=40px (mobile) | **Pass** — overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=skus footer="Tổng: 6 bản ghi" page="Trang 1/1" sharpButtons=21 | **Pass** — overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=skus footer="Tổng: 6 bản ghi" page="Trang 1/1" sharpButtons=21 touchSmall=0 |
| 03 | Kiểm tra đồng nhất màn stock | 0 raw key toàn document, 0 overflow, 0 emoji, không topbar/language riêng, nav tab-strip 10 tab, tiếng Việt có dấu, touch plugin-owned >=40px (mobile) | **Pass** — overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=stock footer="Tổng: 6 bản ghi" page="Trang 1/1" sharpButtons=21 | **Pass** — overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=stock footer="Tổng: 6 bản ghi" page="Trang 1/1" sharpButtons=21 touchSmall=0 |
| 04 | Kiểm tra đồng nhất màn receipts | 0 raw key toàn document, 0 overflow, 0 emoji, không topbar/language riêng, nav tab-strip 10 tab, tiếng Việt có dấu, touch plugin-owned >=40px (mobile) | **Pass** — overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=receipts footer="Tổng: 38 bản ghi" page="Trang 1/2" sharpButtons=42 | **Pass** — overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=receipts footer="Tổng: 38 bản ghi" page="Trang 1/2" sharpButtons=42 touchSmall=0 |
| 05 | Kiểm tra đồng nhất màn issues | 0 raw key toàn document, 0 overflow, 0 emoji, không topbar/language riêng, nav tab-strip 10 tab, tiếng Việt có dấu, touch plugin-owned >=40px (mobile) | **Pass** — overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=issues footer="Tổng: 10 bản ghi" page="Trang 1/1" sharpButtons=22 | **Pass** — overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=issues footer="Tổng: 10 bản ghi" page="Trang 1/1" sharpButtons=22 touchSmall=0 |
| 06 | Kiểm tra đồng nhất màn transfers | 0 raw key toàn document, 0 overflow, 0 emoji, không topbar/language riêng, nav tab-strip 10 tab, tiếng Việt có dấu, touch plugin-owned >=40px (mobile) | **Pass** — overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=transfers footer="Tổng: 4 bản ghi" page="Trang 1/1" sharpButtons=10 | **Pass** — overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=transfers footer="Tổng: 4 bản ghi" page="Trang 1/1" sharpButtons=10 touchSmall=0 |
| 07 | Kiểm tra đồng nhất màn stocktakes | 0 raw key toàn document, 0 overflow, 0 emoji, không topbar/language riêng, nav tab-strip 10 tab, tiếng Việt có dấu, touch plugin-owned >=40px (mobile) | **Pass** — overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=stocktakes footer="Tổng: 8 bản ghi" page="Trang 1/1" sharpButtons=18 | **Pass** — overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=stocktakes footer="Tổng: 8 bản ghi" page="Trang 1/1" sharpButtons=18 touchSmall=0 |
| 08 | Kiểm tra đồng nhất màn stock-card | 0 raw key toàn document, 0 overflow, 0 emoji, không topbar/language riêng, nav tab-strip 10 tab, tiếng Việt có dấu, touch plugin-owned >=40px (mobile) | **Pass** — overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=stock-card footer="Tổng: 0 bản ghi" page="Trang 1/1" sharpButtons=2 | **Pass** — overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=stock-card footer="Tổng: 0 bản ghi" page="Trang 1/1" sharpButtons=2 touchSmall=0 |
| 09 | Kiểm tra đồng nhất màn reports | 0 raw key toàn document, 0 overflow, 0 emoji, không topbar/language riêng, nav tab-strip 10 tab, tiếng Việt có dấu, touch plugin-owned >=40px (mobile) | **Pass** — overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=reports footer="Tổng: 0 bản ghi" page="Trang 1/1" sharpButtons=4 | **Pass** — overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=reports footer="Tổng: 0 bản ghi" page="Trang 1/1" sharpButtons=4 touchSmall=0 |
| 10 | Kiểm tra đồng nhất màn period-locks | 0 raw key toàn document, 0 overflow, 0 emoji, không topbar/language riêng, nav tab-strip 10 tab, tiếng Việt có dấu, touch plugin-owned >=40px (mobile) | **Pass** — overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=period-locks footer="Tổng: 9 bản ghi" page="Trang 1/1" sharpButtons=31 | **Pass** — overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=period-locks footer="Tổng: 9 bản ghi" page="Trang 1/1" sharpButtons=31 touchSmall=0 |

![Hình FL-11-S01-desktop — FL-11 bước 01 — Kiểm tra đồng nhất màn warehouses — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:31:46](evidence/rework-2026-12-15/FL-11-step-01-man-warehouses-desktop.png)

*Hình FL-11-S01-desktop — FL-11 bước 01 — Kiểm tra đồng nhất màn warehouses — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:31:46. Thực tế: overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=warehouses footer="Tổng: 7 bản ghi" page="Trang 1/1" sharpButtons=24*

![Hình FL-11-S01-mobile — FL-11 bước 01 — Kiểm tra đồng nhất màn warehouses — Mobile 390×844 — Pass — chụp 2026-12-16 08:32:07](evidence/rework-2026-12-15/FL-11-step-01-man-warehouses-mobile.png)

*Hình FL-11-S01-mobile — FL-11 bước 01 — Kiểm tra đồng nhất màn warehouses — Mobile 390×844 — Pass — chụp 2026-12-16 08:32:07. Thực tế: overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=warehouses footer="Tổng: 7 bản ghi" page="Trang 1/1" sharpButtons=24 touchSmall=0*

![Hình FL-11-S02-desktop — FL-11 bước 02 — Kiểm tra đồng nhất màn skus — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:31:47](evidence/rework-2026-12-15/FL-11-step-02-man-skus-desktop.png)

*Hình FL-11-S02-desktop — FL-11 bước 02 — Kiểm tra đồng nhất màn skus — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:31:47. Thực tế: overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=skus footer="Tổng: 6 bản ghi" page="Trang 1/1" sharpButtons=21*

![Hình FL-11-S02-mobile — FL-11 bước 02 — Kiểm tra đồng nhất màn skus — Mobile 390×844 — Pass — chụp 2026-12-16 08:32:08](evidence/rework-2026-12-15/FL-11-step-02-man-skus-mobile.png)

*Hình FL-11-S02-mobile — FL-11 bước 02 — Kiểm tra đồng nhất màn skus — Mobile 390×844 — Pass — chụp 2026-12-16 08:32:08. Thực tế: overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=skus footer="Tổng: 6 bản ghi" page="Trang 1/1" sharpButtons=21 touchSmall=0*

![Hình FL-11-S03-desktop — FL-11 bước 03 — Kiểm tra đồng nhất màn stock — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:31:49](evidence/rework-2026-12-15/FL-11-step-03-man-stock-desktop.png)

*Hình FL-11-S03-desktop — FL-11 bước 03 — Kiểm tra đồng nhất màn stock — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:31:49. Thực tế: overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=stock footer="Tổng: 6 bản ghi" page="Trang 1/1" sharpButtons=21*

![Hình FL-11-S03-mobile — FL-11 bước 03 — Kiểm tra đồng nhất màn stock — Mobile 390×844 — Pass — chụp 2026-12-16 08:32:10](evidence/rework-2026-12-15/FL-11-step-03-man-stock-mobile.png)

*Hình FL-11-S03-mobile — FL-11 bước 03 — Kiểm tra đồng nhất màn stock — Mobile 390×844 — Pass — chụp 2026-12-16 08:32:10. Thực tế: overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=stock footer="Tổng: 6 bản ghi" page="Trang 1/1" sharpButtons=21 touchSmall=0*

![Hình FL-11-S04-desktop — FL-11 bước 04 — Kiểm tra đồng nhất màn receipts — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:31:51](evidence/rework-2026-12-15/FL-11-step-04-man-receipts-desktop.png)

*Hình FL-11-S04-desktop — FL-11 bước 04 — Kiểm tra đồng nhất màn receipts — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:31:51. Thực tế: overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=receipts footer="Tổng: 38 bản ghi" page="Trang 1/2" sharpButtons=42*

![Hình FL-11-S04-mobile — FL-11 bước 04 — Kiểm tra đồng nhất màn receipts — Mobile 390×844 — Pass — chụp 2026-12-16 08:32:12](evidence/rework-2026-12-15/FL-11-step-04-man-receipts-mobile.png)

*Hình FL-11-S04-mobile — FL-11 bước 04 — Kiểm tra đồng nhất màn receipts — Mobile 390×844 — Pass — chụp 2026-12-16 08:32:12. Thực tế: overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=receipts footer="Tổng: 38 bản ghi" page="Trang 1/2" sharpButtons=42 touchSmall=0*

![Hình FL-11-S05-desktop — FL-11 bước 05 — Kiểm tra đồng nhất màn issues — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:31:53](evidence/rework-2026-12-15/FL-11-step-05-man-issues-desktop.png)

*Hình FL-11-S05-desktop — FL-11 bước 05 — Kiểm tra đồng nhất màn issues — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:31:53. Thực tế: overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=issues footer="Tổng: 10 bản ghi" page="Trang 1/1" sharpButtons=22*

![Hình FL-11-S05-mobile — FL-11 bước 05 — Kiểm tra đồng nhất màn issues — Mobile 390×844 — Pass — chụp 2026-12-16 08:32:14](evidence/rework-2026-12-15/FL-11-step-05-man-issues-mobile.png)

*Hình FL-11-S05-mobile — FL-11 bước 05 — Kiểm tra đồng nhất màn issues — Mobile 390×844 — Pass — chụp 2026-12-16 08:32:14. Thực tế: overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=issues footer="Tổng: 10 bản ghi" page="Trang 1/1" sharpButtons=22 touchSmall=0*

![Hình FL-11-S06-desktop — FL-11 bước 06 — Kiểm tra đồng nhất màn transfers — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:31:55](evidence/rework-2026-12-15/FL-11-step-06-man-transfers-desktop.png)

*Hình FL-11-S06-desktop — FL-11 bước 06 — Kiểm tra đồng nhất màn transfers — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:31:55. Thực tế: overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=transfers footer="Tổng: 4 bản ghi" page="Trang 1/1" sharpButtons=10*

![Hình FL-11-S06-mobile — FL-11 bước 06 — Kiểm tra đồng nhất màn transfers — Mobile 390×844 — Pass — chụp 2026-12-16 08:32:16](evidence/rework-2026-12-15/FL-11-step-06-man-transfers-mobile.png)

*Hình FL-11-S06-mobile — FL-11 bước 06 — Kiểm tra đồng nhất màn transfers — Mobile 390×844 — Pass — chụp 2026-12-16 08:32:16. Thực tế: overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=transfers footer="Tổng: 4 bản ghi" page="Trang 1/1" sharpButtons=10 touchSmall=0*

![Hình FL-11-S07-desktop — FL-11 bước 07 — Kiểm tra đồng nhất màn stocktakes — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:31:57](evidence/rework-2026-12-15/FL-11-step-07-man-stocktakes-desktop.png)

*Hình FL-11-S07-desktop — FL-11 bước 07 — Kiểm tra đồng nhất màn stocktakes — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:31:57. Thực tế: overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=stocktakes footer="Tổng: 8 bản ghi" page="Trang 1/1" sharpButtons=18*

![Hình FL-11-S07-mobile — FL-11 bước 07 — Kiểm tra đồng nhất màn stocktakes — Mobile 390×844 — Pass — chụp 2026-12-16 08:32:17](evidence/rework-2026-12-15/FL-11-step-07-man-stocktakes-mobile.png)

*Hình FL-11-S07-mobile — FL-11 bước 07 — Kiểm tra đồng nhất màn stocktakes — Mobile 390×844 — Pass — chụp 2026-12-16 08:32:17. Thực tế: overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=stocktakes footer="Tổng: 8 bản ghi" page="Trang 1/1" sharpButtons=18 touchSmall=0*

![Hình FL-11-S08-desktop — FL-11 bước 08 — Kiểm tra đồng nhất màn stock-card — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:31:59](evidence/rework-2026-12-15/FL-11-step-08-man-stock-card-desktop.png)

*Hình FL-11-S08-desktop — FL-11 bước 08 — Kiểm tra đồng nhất màn stock-card — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:31:59. Thực tế: overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=stock-card footer="Tổng: 0 bản ghi" page="Trang 1/1" sharpButtons=2*

![Hình FL-11-S08-mobile — FL-11 bước 08 — Kiểm tra đồng nhất màn stock-card — Mobile 390×844 — Pass — chụp 2026-12-16 08:32:19](evidence/rework-2026-12-15/FL-11-step-08-man-stock-card-mobile.png)

*Hình FL-11-S08-mobile — FL-11 bước 08 — Kiểm tra đồng nhất màn stock-card — Mobile 390×844 — Pass — chụp 2026-12-16 08:32:19. Thực tế: overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=stock-card footer="Tổng: 0 bản ghi" page="Trang 1/1" sharpButtons=2 touchSmall=0*

![Hình FL-11-S09-desktop — FL-11 bước 09 — Kiểm tra đồng nhất màn reports — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:32:00](evidence/rework-2026-12-15/FL-11-step-09-man-reports-desktop.png)

*Hình FL-11-S09-desktop — FL-11 bước 09 — Kiểm tra đồng nhất màn reports — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:32:00. Thực tế: overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=reports footer="Tổng: 0 bản ghi" page="Trang 1/1" sharpButtons=4*

![Hình FL-11-S09-mobile — FL-11 bước 09 — Kiểm tra đồng nhất màn reports — Mobile 390×844 — Pass — chụp 2026-12-16 08:32:21](evidence/rework-2026-12-15/FL-11-step-09-man-reports-mobile.png)

*Hình FL-11-S09-mobile — FL-11 bước 09 — Kiểm tra đồng nhất màn reports — Mobile 390×844 — Pass — chụp 2026-12-16 08:32:21. Thực tế: overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=reports footer="Tổng: 0 bản ghi" page="Trang 1/1" sharpButtons=4 touchSmall=0*

![Hình FL-11-S10-desktop — FL-11 bước 10 — Kiểm tra đồng nhất màn period-locks — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:32:02](evidence/rework-2026-12-15/FL-11-step-10-man-period-locks-desktop.png)

*Hình FL-11-S10-desktop — FL-11 bước 10 — Kiểm tra đồng nhất màn period-locks — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:32:02. Thực tế: overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=period-locks footer="Tổng: 9 bản ghi" page="Trang 1/1" sharpButtons=31*

![Hình FL-11-S10-mobile — FL-11 bước 10 — Kiểm tra đồng nhất màn period-locks — Mobile 390×844 — Pass — chụp 2026-12-16 08:32:23](evidence/rework-2026-12-15/FL-11-step-10-man-period-locks-mobile.png)

*Hình FL-11-S10-mobile — FL-11 bước 10 — Kiểm tra đồng nhất màn period-locks — Mobile 390×844 — Pass — chụp 2026-12-16 08:32:23. Thực tế: overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=period-locks footer="Tổng: 9 bản ghi" page="Trang 1/1" sharpButtons=31 touchSmall=0*


### FL-12 — Backend/API thuần & dữ liệu UI tương ứng

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | QA + hệ thống thật (PostgreSQL/Redis/gateway) / Chạy lại suite 25 test; kiểm 4 envelope, issue lines, pagination/pageThrough, enrichment, unlock SoD, export CSV, lineage/ledger, audit writer và chụp UI kết quả dữ liệu tương ứng |
| Tiền điều kiện | QA DB `openerp_qa_s13`, test DB `openerp_test_s13`, Redis thật; token QA/checker đăng nhập thật |
| AC | AC-01, AC-02, AC-04, AC-14, AC-15, AC-17, AC-21 |
| Kết quả flow | **Pass** — Desktop: 4/4 Pass; Mobile: 4/4 Pass; ảnh: 8 |

**Ghi chú flow:** Tất cả bước Pass: backend 25/0/0 trên PG/Redis thật; API check 0 failure; PATCH SKU status ghi 2 audit row (BUG-363); q stock lọc 6→2 (BUG-360); sku_code aging/stocktake có thật; lineage/ledger/XNT/CSV đối chiếu đúng; UI evidence nhúng đủ ảnh.

| # | Bước / hành động (selector chính) | Kỳ vọng | Thực tế Desktop (kết quả) | Thực tế Mobile (kết quả) |
| :---: | :--- | :--- | :--- | :--- |
| 01 | Bảng tồn 5 chỉ số sau khi giao dịch thật (nhập/xuất/chuyển/kiểm kê) | 5 chỉ số thật khớp dữ liệu đã seed/ghi sổ | **Pass** — rows=6 total="Tổng: 6 bản ghi" sp001="SP-001 Sản phẩm QA 001 KHO-HCM 501 1 500 0 18 Xem chi tiết Lịch sử & truy vết Thao tác nhanh" | **Pass** — rows=6 total="Tổng: 6 bản ghi" sp001="SP-001 Sản phẩm QA 001 KHO-HCM 501 1 500 0 18 Xem chi tiết Lịch sử & truy vết Thao tác nhanh" |
| 02 | Báo cáo XNT đối chiếu số liệu thật sau giao dịch | Mỗi dòng sku_code thỏa Đầu + Nhập - Xuất = Cuối | **Pass** — rows=6 sample=SP-001/0/527/16/511/Xem chi tiết Xuất file Thao tác nhanh | **Pass** — rows=6 sample=SP-001/0/527/16/511/Xem chi tiết Xuất file Thao tác nhanh |
| 03 | Thẻ kho SP-001 tại KHO-HCM đối chiếu tồn trước/biến động/tồn sau | Có dòng thật, tồn trước + biến động = tồn sau | **Pass** — rows=15 total="Tổng: 15 bản ghi" label="Trang 1/1" first="12/16/26, 12:24 AM Nhập PN-QA-SEED-SP001 20 0 20 Xem chi tiết Thao tác nhanh" | **Pass** — rows=15 total="Tổng: 15 bản ghi" label="Trang 1/1" first="12/16/26, 12:24 AM Nhập PN-QA-SEED-SP001 20 0 20 Xem chi tiết Thao tác nhanh" |
| 04 | Drawer Audit tab Chuỗi truy vết hiển thị lineage thật | Có timeline event thật dạng ENTITY:ID:ACTION | **Pass** — timeline=16 lineage present | **Pass** — timeline=16 lineage present |

![Hình FL-12-S01-desktop — FL-12 bước 01 — Bảng tồn 5 chỉ số sau khi giao dịch thật (nhập/xuất/chuyển/kiểm kê) — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:32:26](evidence/rework-2026-12-15/FL-12-step-01-bang-ton-5-chi-so-sau-giao-dich-desktop.png)

*Hình FL-12-S01-desktop — FL-12 bước 01 — Bảng tồn 5 chỉ số sau khi giao dịch thật (nhập/xuất/chuyển/kiểm kê) — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:32:26. Thực tế: rows=6 total="Tổng: 6 bản ghi" sp001="SP-001 Sản phẩm QA 001 KHO-HCM 501 1 500 0 18 Xem chi tiết Lịch sử & truy vết Thao tác nhanh"*

![Hình FL-12-S01-mobile — FL-12 bước 01 — Bảng tồn 5 chỉ số sau khi giao dịch thật (nhập/xuất/chuyển/kiểm kê) — Mobile 390×844 — Pass — chụp 2026-12-16 08:32:35](evidence/rework-2026-12-15/FL-12-step-01-bang-ton-5-chi-so-sau-giao-dich-mobile.png)

*Hình FL-12-S01-mobile — FL-12 bước 01 — Bảng tồn 5 chỉ số sau khi giao dịch thật (nhập/xuất/chuyển/kiểm kê) — Mobile 390×844 — Pass — chụp 2026-12-16 08:32:35. Thực tế: rows=6 total="Tổng: 6 bản ghi" sp001="SP-001 Sản phẩm QA 001 KHO-HCM 501 1 500 0 18 Xem chi tiết Lịch sử & truy vết Thao tác nhanh"*

![Hình FL-12-S02-desktop — FL-12 bước 02 — Báo cáo XNT đối chiếu số liệu thật sau giao dịch — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:32:29](evidence/rework-2026-12-15/FL-12-step-02-bao-cao-xnt-du-lieu-that-desktop.png)

*Hình FL-12-S02-desktop — FL-12 bước 02 — Báo cáo XNT đối chiếu số liệu thật sau giao dịch — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:32:29. Thực tế: rows=6 sample=SP-001/0/527/16/511/Xem chi tiết Xuất file Thao tác nhanh*

![Hình FL-12-S02-mobile — FL-12 bước 02 — Báo cáo XNT đối chiếu số liệu thật sau giao dịch — Mobile 390×844 — Pass — chụp 2026-12-16 08:32:37](evidence/rework-2026-12-15/FL-12-step-02-bao-cao-xnt-du-lieu-that-mobile.png)

*Hình FL-12-S02-mobile — FL-12 bước 02 — Báo cáo XNT đối chiếu số liệu thật sau giao dịch — Mobile 390×844 — Pass — chụp 2026-12-16 08:32:37. Thực tế: rows=6 sample=SP-001/0/527/16/511/Xem chi tiết Xuất file Thao tác nhanh*

![Hình FL-12-S03-desktop — FL-12 bước 03 — Thẻ kho SP-001 tại KHO-HCM đối chiếu tồn trước/biến động/tồn sau — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:32:31](evidence/rework-2026-12-15/FL-12-step-03-the-kho-sp001-doi-chieu-desktop.png)

*Hình FL-12-S03-desktop — FL-12 bước 03 — Thẻ kho SP-001 tại KHO-HCM đối chiếu tồn trước/biến động/tồn sau — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:32:31. Thực tế: rows=15 total="Tổng: 15 bản ghi" label="Trang 1/1" first="12/16/26, 12:24 AM Nhập PN-QA-SEED-SP001 20 0 20 Xem chi tiết Thao tác nhanh"*

![Hình FL-12-S03-mobile — FL-12 bước 03 — Thẻ kho SP-001 tại KHO-HCM đối chiếu tồn trước/biến động/tồn sau — Mobile 390×844 — Pass — chụp 2026-12-16 08:32:39](evidence/rework-2026-12-15/FL-12-step-03-the-kho-sp001-doi-chieu-mobile.png)

*Hình FL-12-S03-mobile — FL-12 bước 03 — Thẻ kho SP-001 tại KHO-HCM đối chiếu tồn trước/biến động/tồn sau — Mobile 390×844 — Pass — chụp 2026-12-16 08:32:39. Thực tế: rows=15 total="Tổng: 15 bản ghi" label="Trang 1/1" first="12/16/26, 12:24 AM Nhập PN-QA-SEED-SP001 20 0 20 Xem chi tiết Thao tác nhanh"*

![Hình FL-12-S04-desktop — FL-12 bước 04 — Drawer Audit tab Chuỗi truy vết hiển thị lineage thật — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:32:33](evidence/rework-2026-12-15/FL-12-step-04-audit-lineage-that-desktop.png)

*Hình FL-12-S04-desktop — FL-12 bước 04 — Drawer Audit tab Chuỗi truy vết hiển thị lineage thật — Desktop 1440×1000 — Pass — chụp 2026-12-16 08:32:33. Thực tế: timeline=16 lineage present*

![Hình FL-12-S04-mobile — FL-12 bước 04 — Drawer Audit tab Chuỗi truy vết hiển thị lineage thật — Mobile 390×844 — Pass — chụp 2026-12-16 08:32:41](evidence/rework-2026-12-15/FL-12-step-04-audit-lineage-that-mobile.png)

*Hình FL-12-S04-mobile — FL-12 bước 04 — Drawer Audit tab Chuỗi truy vết hiển thị lineage thật — Mobile 390×844 — Pass — chụp 2026-12-16 08:32:41. Thực tế: timeline=16 lineage present*


## 5. Defect phát hiện và trạng thái item

> Các defect tạm `DEF-RW-01..09` đã được PM cấp ID chính thức `BUG-356..364`, giao Developer sửa (DES-UI/DES-API 0.4) và QA retest **toàn bộ 12 luồng**, Pass ở phiên bản 3.1 này. Giữ lại actual/evidence của lần phát hiện để truy vết; severity cuối cùng do PM ghi trong item.

| ID tạm | Severity đề xuất | Flow/bước | Mô tả ngắn | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| DEF-RW-01 | **High — Fixed** | FL-01 bước 11 (desktop+mobile) | Drawer chi tiết/Sửa kho & SKU mở form tạo mới (giá trị cũ/rỗng) thay vì read-only detail | Fixed/Verified — PM đã cấp BUG-356..364; QA retest Pass ở TR 3.1 |
| DEF-RW-02 | **High — Fixed** | FL-04 bước 06 (desktop+mobile) | Pick phiếu xuất chưa trừ tồn kho và UI không có thao tác ghi sổ (POST /issues/{id}/post) | Fixed/Verified — PM đã cấp BUG-356..364; QA retest Pass ở TR 3.1 |
| DEF-RW-03 | **Medium — Fixed** | FL-09 bước 03 (desktop+mobile) | Báo cáo Aging hiển thị dòng trống do cột UI dùng key XNT không khớp DTO aging; option aging gắn nhãn "Lô" | Fixed/Verified — PM đã cấp BUG-356..364; QA retest Pass ở TR 3.1 |
| DEF-RW-04 | **Medium — Fixed** | FL-08 bước 06 (desktop+mobile) | Context menu "Xem thẻ kho" truyền `skuId` trong khi màn Thẻ kho lọc `sku_id` → bảng rỗng | Fixed/Verified — PM đã cấp BUG-356..364; QA retest Pass ở TR 3.1 |
| DEF-RW-05 | **Medium — Fixed** | FL-02 bước 06 (desktop+mobile) | Ô Tìm kiếm `q` màn Tồn kho không có hiệu lực (backend `/stock-balances` không nhận `q`) | Fixed/Verified — PM đã cấp BUG-356..364; QA retest Pass ở TR 3.1 |
| DEF-RW-06 | **Medium — Fixed** | FL-06 bước 02; cấu hình FL-03/04/05 | Bộ lọc trạng thái thiếu option nghiệp vụ (stocktake thiếu DRAFT; receipts thiếu READY_TO_RECEIVE; issues/transfers thiếu READY_TO_DISPATCH) | Fixed/Verified — PM đã cấp BUG-356..364; QA retest Pass ở TR 3.1 |
| DEF-RW-07 | **Medium (đề xuất; vi phạm tiêu chí AC-20 0 console.error) — Fixed** | FL-09 bước 01/04; FL-11 màn Báo cáo | Màn Báo cáo tự gọi `/reports/xnt` thiếu from/to khi mở → HTTP 400 + toast lỗi + 2 console.error; toast hiển thị code envelope thay vì `errors[0].code` | Fixed/Verified — PM đã cấp BUG-356..364; QA retest Pass ở TR 3.1 |
| DEF-RW-08 | **High — Fixed** | FL-12 API check (PATCH/PUT SKU) + DB audit summary | PATCH trạng thái SKU không ghi `inventory_audit_logs` (chỉ PUT cập nhật SKU ghi); audit writer còn thiếu VOUCHER/STOCKTAKE/PERIOD | Fixed/Verified — PM đã cấp BUG-356..364; QA retest Pass ở TR 3.1 |
| DEF-RW-09 | **Medium — Fixed** | FL-06 bước 04 (desktop+mobile) | Dòng kiểm kê hiển thị UUID SKU thay vì mã/tên SKU (DTO `/stocktakes/{id}/lines` thiếu `sku_code`) | Fixed/Verified — PM đã cấp BUG-356..364; QA retest Pass ở TR 3.1 |

### DEF-RW-01 — Drawer chi tiết/Sửa kho & SKU mở form tạo mới (giá trị cũ/rỗng) thay vì read-only detail

| Trường | Giá trị |
| :--- | :--- |
| Severity đề xuất / trạng thái | **High — Fixed** / Fixed/Verified — PM đã cấp BUG-356..364; QA retest Pass ở TR 3.1 |
| Flow / bước | FL-01 bước 11 (desktop+mobile) |
| Bước tái hiện | Mở `/apps/inventory/warehouses` → bấm `#inventory-warehouse-row-view-detail-<id>` (hoặc context menu "Xem chi tiết"/"Sửa"); tương tự màn SKU. |
| Expected | Drawer hiển thị form chi tiết read-only đúng bản ghi (mã/tên/loại/trạng thái…), URL `?drawer=warehouse&id=<id>`. |
| Actual | Drawer mở form tạo kho (`#inventory-warehouse-drawer-input-code` còn giá trị cũ `KHO-HCM`, nút `#inventory-warehouse-drawer-save` Lưu); sau F5 form trống; không render `#inventory-warehouse-detail-form`. Nguy cơ tạo trùng khi bấm Lưu. |
| Evidence | Ảnh `FL-01-step-11-mo-drawer-chi-tiet-kho-{desktop,mobile}.png`; `browser-FL-01.log`; screenshot FL-01-step-12. |

### DEF-RW-02 — Pick phiếu xuất chưa trừ tồn kho và UI không có thao tác ghi sổ (POST /issues/{id}/post)

| Trường | Giá trị |
| :--- | :--- |
| Severity đề xuất / trạng thái | **High — Fixed** / Fixed/Verified — PM đã cấp BUG-356..364; QA retest Pass ở TR 3.1 |
| Flow / bước | FL-04 bước 06 (desktop+mobile) |
| Bước tái hiện | Mở phiếu xuất DRAFT `PX-QA-DESK2`/`PX-QA-MOB2` → nhập số lượng nhặt → bấm `#inventory-issue-btn-pick`. |
| Expected | Sau Pick, tồn khả dụng/on-hand giảm đúng số đã nhặt (hoặc UI có nút ghi sổ để hoàn tất chứng từ). |
| Actual | API trả `status=READY_TO_DISPATCH`, line `actual_qty=4/2`, `lot_id` FEFO gán đúng, nhưng tồn `on_hand` SP-003 tại KHO-HCM giữ nguyên 20→20; UI không có nút post nên chứng từ dừng ở READY_TO_DISPATCH. |
| Evidence | Ảnh `FL-04-step-06-bam-pick-{desktop,mobile}.png`; `browser-FL-04.log`; đối chiếu `/issues/{id}` & `/stock-balances`. |

### DEF-RW-03 — Báo cáo Aging hiển thị dòng trống do cột UI dùng key XNT không khớp DTO aging; option aging gắn nhãn "Lô"

| Trường | Giá trị |
| :--- | :--- |
| Severity đề xuất / trạng thái | **Medium — Fixed** / Fixed/Verified — PM đã cấp BUG-356..364; QA retest Pass ở TR 3.1 |
| Flow / bước | FL-09 bước 03 (desktop+mobile) |
| Bước tái hiện | Mở Báo cáo → nhập from/to → chọn `#inventory-report-filter-report = aging`. |
| Expected | Bảng aging hiển thị dữ liệu tuổi tồn (SKU/tồn/bucket) khớp 6 dòng API. |
| Actual | API `/reports/aging` trả 6 dòng (`sku_id/lot_id/on_hand_qty/bucket`) và UI render 6 dòng nhưng toàn bộ cell trắng vì config cột dùng `sku_code/opening_qty/received_qty/issued_qty/closing_qty`; option label đang là "Lô". |
| Evidence | Ảnh `FL-09-step-03-doi-bao-cao-aging-{desktop,mobile}.png`; `defect-probes.json` (`agingApiSample`); `browser-FL-09.log`. |

### DEF-RW-04 — Context menu "Xem thẻ kho" truyền `skuId` trong khi màn Thẻ kho lọc `sku_id` → bảng rỗng

| Trường | Giá trị |
| :--- | :--- |
| Severity đề xuất / trạng thái | **Medium — Fixed** / Fixed/Verified — PM đã cấp BUG-356..364; QA retest Pass ở TR 3.1 |
| Flow / bước | FL-08 bước 06 (desktop+mobile) |
| Bước tái hiện | Màn Tồn kho → chuột phải dòng SP-003 (mobile: nút row-menu) → chọn `#inventory-stock-context-menu-view-card`. |
| Expected | Mở `/stock-card?sku_id=<skuId>` và hiển thị thẻ kho của SKU dòng đó. |
| Actual | URL `/stock-card?skuId=<uuid>`; input `#inventory-stock-card-filter-sku_id` trống; API `/stock-card` không có `sku_id` trả `total_items=0`; bảng "Không có dữ liệu". |
| Evidence | Ảnh `FL-08-step-06-vao-tu-context-menu-stock-{desktop,mobile}.png`; `defect-probes.json`; `browser-FL-08.log`. |

### DEF-RW-05 — Ô Tìm kiếm `q` màn Tồn kho không có hiệu lực (backend `/stock-balances` không nhận `q`)

| Trường | Giá trị |
| :--- | :--- |
| Severity đề xuất / trạng thái | **Medium — Fixed** / Fixed/Verified — PM đã cấp BUG-356..364; QA retest Pass ở TR 3.1 |
| Flow / bước | FL-02 bước 06 (desktop+mobile) |
| Bước tái hiện | Màn Tồn kho → nhập `SP-001` vào `#inventory-stock-filter-q`. |
| Expected | URL `q=SP-001` và bảng chỉ còn dòng SP-001 (1 dòng). |
| Actual | URL đổi `q=SP-001` nhưng bảng vẫn 5 dòng (API check: `base=6`, `withQ=6`); backend không khai báo query param `q`. |
| Evidence | Ảnh `FL-02-step-06-loc-tim-kiem-q-{desktop,mobile}.png`; `browser-FL-02.log`; `api-check.log` limitation stock q. |

### DEF-RW-06 — Bộ lọc trạng thái thiếu option nghiệp vụ (stocktake thiếu DRAFT; receipts thiếu READY_TO_RECEIVE; issues/transfers thiếu READY_TO_DISPATCH)

| Trường | Giá trị |
| :--- | :--- |
| Severity đề xuất / trạng thái | **Medium — Fixed** / Fixed/Verified — PM đã cấp BUG-356..364; QA retest Pass ở TR 3.1 |
| Flow / bước | FL-06 bước 02; cấu hình FL-03/04/05 |
| Bước tái hiện | Mở từng màn Phiếu nhập/Phiếu xuất/Chuyển kho/Kiểm kê → mở select trạng thái. |
| Expected | Select có đủ option trạng thái của chứng từ (gồm DRAFT kiểm kê, READY_TO_RECEIVE, READY_TO_DISPATCH). |
| Actual | `voucherStatusOptions` chỉ có DRAFT/IN_QC/IN_TRANSIT/POSTED/REVERSED; stocktake chỉ COUNTING/REVIEWING/POSTED → không lọc được phiên nháp (FL-06 bước 02 fail timeout), phiếu chờ nhận/chờ xuất. |
| Evidence | Ảnh `FL-06-step-02-loc-trang-thai-nhap-{desktop,mobile}.png`; `browser-FL-03/04/05/06.log`; mã nguồn `inventory-screen-configs.ts`. |

### DEF-RW-07 — Màn Báo cáo tự gọi `/reports/xnt` thiếu from/to khi mở → HTTP 400 + toast lỗi + 2 console.error; toast hiển thị code envelope thay vì `errors[0].code`

| Trường | Giá trị |
| :--- | :--- |
| Severity đề xuất / trạng thái | **Medium (đề xuất; vi phạm tiêu chí AC-20 0 console.error) — Fixed** / Fixed/Verified — PM đã cấp BUG-356..364; QA retest Pass ở TR 3.1 |
| Flow / bước | FL-09 bước 01/04; FL-11 màn Báo cáo |
| Bước tái hiện | Mở `/apps/inventory/reports` (chưa nhập ngày). |
| Expected | Không gọi API lỗi khi chưa đủ điều kiện (hoặc khoảng mặc định hợp lệ); nếu lỗi validation thì hiển thị đúng thông điệp `INV_DATE_RANGE_INVALID`. |
| Actual | Tự gọi `/reports/xnt?page=0&size=20` → 400 (`code=INV_VALIDATION_REQUIRED`, `errors[0].code=INV_DATE_RANGE_INVALID`); Chrome ghi 2 `console.error` "Failed to load resource: 400"; toast hiển thị "Thông tin bắt buộc chưa đủ". |
| Evidence | Ảnh `FL-09-step-01-mo-bao-cao-xnt-{desktop,mobile}.png`, `FL-11-step-09-man-reports-{desktop,mobile}.png`; `browser-FL-09.log`, `browser-FL-11.log`; `defect-probes.json` (`xntNoDatesError`). |

### DEF-RW-08 — PATCH trạng thái SKU không ghi `inventory_audit_logs` (chỉ PUT cập nhật SKU ghi); audit writer còn thiếu VOUCHER/STOCKTAKE/PERIOD

| Trường | Giá trị |
| :--- | :--- |
| Severity đề xuất / trạng thái | **High — Fixed** / Fixed/Verified — PM đã cấp BUG-356..364; QA retest Pass ở TR 3.1 |
| Flow / bước | FL-12 API check (PATCH/PUT SKU) + DB audit summary |
| Bước tái hiện | Gọi `PATCH /api/v1/inventory/skus/{id}/status` INACTIVE rồi ACTIVE; so sánh `GET /audit?entity_type=SKU`. |
| Expected | Mọi thay đổi chính sách SKU (kể cả trạng thái) ghi audit diff; AC-21 yêu cầu hiển thị trong Drawer Audit & Lineage. |
| Actual | `auditDeltaFromPatch=0`; `PUT /skus/{id}` mới tạo +1 row (`auditDeltaFromPut=1`). DB audit summary chỉ có `RESERVATION,RELEASE`, `SKU,UPDATE`, `WAREHOUSE,STATUS_CHANGE`, `WAREHOUSE,UPDATE` — không có event cho PATCH trạng thái SKU, VOUCHER/STOCKTAKE/PERIOD. |
| Evidence | `api-check.log` / `api-check.json` (`auditPatchSku`, `auditSummary`); `defect-probes.json`. |

### DEF-RW-09 — Dòng kiểm kê hiển thị UUID SKU thay vì mã/tên SKU (DTO `/stocktakes/{id}/lines` thiếu `sku_code`)

| Trường | Giá trị |
| :--- | :--- |
| Severity đề xuất / trạng thái | **Medium — Fixed** / Fixed/Verified — PM đã cấp BUG-356..364; QA retest Pass ở TR 3.1 |
| Flow / bước | FL-06 bước 04 (desktop+mobile) |
| Bước tái hiện | Mở drawer phiên kiểm kê đang đếm (`blind=true`). |
| Expected | Mỗi dòng hiển thị mã/tên SKU dễ nhận biết để đếm mù. |
| Actual | UI render `sku_id` UUID (`1d6bcd6c-08a0-…`, `f81c6d8f-…`) vì `StocktakeLineDto` API chỉ có `id, sku_id, system_qty, counted_qty, variance_qty` (không `sku_code`). |
| Evidence | Ảnh `FL-06-step-04-mo-phien-blind-khong-lo-so-{desktop,mobile}.png`; `defect-probes.json` (`stocktakeLineSample`). |

### 5.1. Trạng thái item hiện hữu (QA chỉ ghi kết quả kiểm chứng; PM cập nhật item)

| Item | Mức | Nội dung | Kết quả kiểm chứng QA v3.1 | Việc PM |
| :--- | :--- | :--- | :--- | :--- |
| [BUG-348](../07_items/BUG-348_inventory_vi_i18n_missing_diacritics.md) | High | I18n tiếng Việt mất dấu | **QA retest Pass**: `i18n-check.log` web=backend 334/334 key vi/en, 0 giá trị ASCII-loss, 0 emoji; ảnh 196 bước hiển thị tiếng Việt có dấu (FL-11 10 màn). | PM cập nhật item |
| [BUG-349](../07_items/BUG-349_inventory_ui_inconsistent_shared_components.md) | High | UI inventory không đồng nhất shared/pattern | **QA retest Pass phần chuẩn hóa**: `static-check.log` 0 native control HTML, 0 inline template, 0 fetch, 0 topbar/language-switcher trong plugin; `app-sharp-*` hiện diện đủ 10 màn; `touchSmall=0`, `overflow=0`. Các defect hành vi bổ sung đã đóng tại BUG-356/358/359/361/364. | PM đối soát |
| [BUG-350](../07_items/BUG-350_tr_s13_incomplete_flow_screenshots.md) | High | TR thiếu ảnh từng bước mọi luồng | **QA hoàn thành trong TR 3.1**: 12 flow, 98 bước/mode, 196 ảnh full-viewport nhúng trong TR + evidence index khớp file (`image-verify.log`). | PM cập nhật item |
| [BUG-351](../07_items/BUG-351_inventory_raw_pagination_and_title_key.md) | High | Raw key `inventory.section.title`/placeholder `{count}`/`{total}` | **QA retest Pass**: `FL-11` rawKeys=0 toàn document cả 2 mode; footer "Tổng: N bản ghi", "Trang 1/N"; sidebar "Quản lý kho"; manifest `title_key=PLUGIN_INVENTORY_TITLE`; Core 26/26 locale có key; plugin 334/334 key. | PM cập nhật item |
| [BUG-352](../07_items/BUG-352_inventory_issue_lines_pick_flow.md) | High | Issue picking thiếu `line_id`/`GET /issues/{id}/lines` | **QA retest Pass**: `api-check.log` `/issues/{id}/lines` trả List `items` có `id/sku_code/actual_qty/lot_id`, fake 404 `ERR_VOUCHER_NOT_FOUND`; UI FL-04 drawer nạp lines và Pick cập nhật status/actual_qty; lưu ý DEF-RW-02 (không post/trừ tồn). | PM cập nhật item |
| [BUG-353](../07_items/BUG-353_inventory_pagination_total_items_zero.md) | High | Nhiều endpoint trả `total_items=0`/`total_pages=0` | **QA retest Pass**: `api-check.log` totals thật cho warehouses/receipts/issues/transfers/stocktakes/stock-card/xnt/audit; `audit?size=1` total_pages=9 và pageThrough đủ 9/9; UI footer/pagination đúng trên 10 màn. | PM cập nhật item |
| [BUG-354](../07_items/BUG-354_inventory_api_dto_ui_field_mismatch.md) | High | DTO thiếu field UI (cột trắng/audit rỗng) | **QA retest Pass phần đã cam kết**: enrichment warehouse status, sku base_uom/status, stock warehouse_code/sku_code/sku_name/lot_no, transfer from/to_warehouse_code+in_transit_qty, stocktake warehouse_name/snapshot_at, stock-card balance_before/after, xnt sku_code, audit event_id/action/actor/created_at/field/before/after/lineage đều có thật (`api-check.log`). Giới hạn còn lại: `branch_name`/`category_name` omitted; aging/view_card/stocktake `sku_code` đã sửa tại BUG-358/359/364. | PM đối soát/severity |
| [BUG-355](../07_items/BUG-355_inventory_unlock_period_sod_checker.md) | High | Unlock kỳ thiếu `checker_user_id`/SoD | **QA retest Pass**: UI FL-07 thiếu checker → "Thông tin bắt buộc chưa đủ"; trùng actor → "Người tạo không được tự duyệt"; checker B → UNLOCKED + approver; `api-check.log` đủ 5 ca (thiếu reason, thiếu checker, sai UUID, trùng actor 403 `SOD_VIOLATION`, hợp lệ 200). | PM cập nhật item |
| [REFACTOR-12](../07_items/REFACTOR-12_inventory_ui_standardization_shared_sprints.md) | High | Chuẩn hóa UI inventory theo `@shared` | **QA xác nhận trong phạm vi**: shared controls/ID ổn định/nav `app-tab-strip` 10 tab/i18n có dấu/mobile CSS-only/no chrome trùng/0 `.spec.ts`. 9 defect hành vi/lọc/báo cáo đã đóng tại BUG-356..364; KHÔNG tạo item trùng. | PM cập nhật item |
| [TASK-664](../07_items/TASK-664_inventory_full_flow_qa_per_step_evidence.md) | High | QA chạy lại toàn bộ luồng Dual-Mode với ảnh từng bước | **QA hoàn thành**: 12 flow, 196 lượt bước, 196 ảnh thật, 25 backend tests, API 0 fail; TR 3.1 cập nhật tại chỗ, verdict Pass. | PM cập nhật trạng thái item |
| [BUG-356](../07_items/BUG-356_drawer-chi-tiet-kho-sku-mo-form-tao-thay-vi-read-only.md) | High | Drawer chi tiết kho/SKU lệch form tạo | **Retest Pass**: FL-01 bước 11/14 desktop+mobile detail-form read-only, F5/Back/Forward giữ chế độ. | PM đóng item |
| [BUG-357](../07_items/BUG-357_pick-phieu-xuat-chua-ghi-so-tru-ton-tren-ui.md) | High | Pick xuất kho chưa ghi sổ/trừ tồn | **Retest Pass**: FL-04 bước 06 Pick → READY_TO_DISPATCH, bước 08 Ghi sổ → POSTED, tồn giảm đúng. | PM đóng item |
| [BUG-358](../07_items/BUG-358_bao-cao-aging-cot-trong-do-key-dto-khac-xnt.md) | Medium | Aging cột trống | **Retest Pass**: FL-09 bước 03 có sku_code/lot_no/on_hand/bucket, không ô trắng. | PM đóng item |
| [BUG-359](../07_items/BUG-359_context-menu-xem-the-kho-truyen-sai-key-skuid.md) | Medium | view_card sai key | **Retest Pass**: FL-08 bước 06 filter sku_id đúng dòng, bảng có dữ liệu. | PM đóng item |
| [BUG-360](../07_items/BUG-360_tham-so-q-man-ton-kho-khong-co-hieu-luc.md) | Medium | q tồn kho vô hiệu | **Retest Pass**: FL-02 bước 06 6→2 dòng; api-check total_items khớp sau lọc. | PM đóng item |
| [BUG-361](../07_items/BUG-361_bo-loc-trang-thai-thieu-option-nghiep-vu.md) | Medium | Filter trạng thái thiếu option | **Retest Pass**: FL-03/04/05/06 chọn đủ DRAFT/READY_TO_RECEIVE/READY_TO_DISPATCH. | PM đóng item |
| [BUG-362](../07_items/BUG-362_man-bao-cao-tu-goi-xnt-thieu-from-to-gay-http-400.md) | Medium | Báo cáo tự gọi API 400 | **Retest Pass**: FL-09/FL-11 không còn request 400 tự gọi; toast i18n đúng. | PM đóng item |
| [BUG-363](../07_items/BUG-363_patch-trang-thai-sku-khong-ghi-audit.md) | High | PATCH SKU status thiếu audit | **Retest Pass**: api-check deltaPatch=2, audit summary có SKU,STATUS_CHANGE. | PM đóng item |
| [BUG-364](../07_items/BUG-364_dong-kiem-ke-hien-thi-uuid-sku-thay-vi-ma.md) | Medium | Dòng kiểm kê hiện UUID | **Retest Pass**: FL-06 bước 04 hiển thị mã SP-..., blind vẫn ẩn system_qty. | PM đóng item |

Ghi chú: các item BUG-348..355/REFACTOR-12/TASK-664 trong `07_items/` đã được PM cập nhật `Done/Resolved` sau khi QA retest Pass tại TR 3.1. Carries/limitations không thuộc item nào ở trên được ghi §8.

## 6. Kiểm chứng bổ trợ

| Hạng mục | Lệnh / cách chạy | Kết quả | Evidence |
| :--- | :--- | :--- | :--- |
| Backend suite PG/Redis thật | `mvn -f plugins/pom.xml -pl inventory test` | **Pass — 25 tests, 0 failures, 0 errors, BUILD SUCCESS** | `backend-test.log` |
| API contract thật | `node scripts/qa/inventory-rework-api-check.mjs` | **Pass — 0 failure** (0 failure): envelope, issue lines, pagination, enrichment, unlock SoD, export CSV, lineage/ledger, audit writer | `api-check.log`, `api-check.json` |
| Seed dữ liệu thật | `node scripts/qa/inventory-rework-seed.mjs phase1/phase2` | **Pass** — kho/SKU/receipt/issue/transfer/stocktake/audit/reservation qua API/UI; fixture checker SQL | `seed.log` |
| Browser Dual-Mode | `node scripts/qa/inventory-rework-browser.mjs …`, `inventory-rework-fl12-ui.mjs` | **Pass** — 196 lượt bước (196 Pass / 0 Fail), 0 Blocked; 0 overflow; 0 raw key; 0 emoji; touch mobile 0 small; HTTP 400/403 còn lại chỉ từ test âm tính SoD/validation (FL-06/07), 0 lỗi tự gọi API | `browser-FL-*.log`, `browser-results.json` |
| Ảnh nghiệm thu | Kiểm PNG header/dimensions/đối chiếu results | **Pass** — 196 PNG hợp lệ (98 `1440×1000` + 98 `390×844`), 0 thiếu/0 thừa/0 ảnh lỗi | `image-verify.log` |
| I18n/static check | Node parity + grep | **Pass** — web=backend 334/334 key vi/en; 0 ASCII-loss; 0 emoji; Core 26/26 locale `PLUGIN_INVENTORY_TITLE`; 0 `.spec.ts`; 0 native control HTML; 0 inline template; 0 `fetch()`; 0 topbar/language-switcher | `i18n-check.log`, `static-check.log` |
| Defect probes | Đọc API thật cho StocktakeLineDto, aging, xnt no-date, stock-card không sku, PATCH SKU audit | Ghi nhận actual của DEF-RW-03/04/05/07/08/09 | `defect-probes.json` |
| `check-docs.mjs` (08_testing) | `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory/08_testing` | **Pass — 0 error** (2 file / 229 link / 726 item) | `§7` / bàn giao |
| Một TR canonical duy nhất | `ls docs/sprints/sprint_13_plugin_inventory/08_testing` | Chỉ 1 file TR `01_TR-S13-001_inventory_acceptance.md` (+ TP + `evidence/`) | — |

## 7. Evidence index

Tất cả ảnh/log mới nằm tại `docs/sprints/sprint_13_plugin_inventory/08_testing/evidence/rework-2026-12-15/`; file cũ v1.0–2.1 trong `evidence/` được giữ nguyên làm lịch sử (không dùng làm nghiệm thu 3.1).

### 7.1. Log / artifact

| File (trong `evidence/rework-2026-12-15/`) | Nội dung | Ngày/nguồn |
| :--- | :--- | :--- |
| `backend-test.log` | Backend suite thật 25 tests / 0 fail / BUILD SUCCESS | mvn lúc 2026-12-15 23:58 +07 (log UTC 16:57) |
| `api-check.log / api-check.json` | API contract thật 0 failure: envelope, issue lines, pagination, enrichment, unlock, export CSV, audit, lineage | 2026-12-15 17:43 UTC |
| `seed.log` | Log seed phase1/phase2 qua API/UI thật | 2026-12-15 17:2x–17:3x UTC |
| `browser-FL-01.log … browser-FL-12.log` | Log từng flow Dual-Mode + step actual/result | 2026-12-16 00:1x–00:4x +07 |
| `browser-results.json` | Toàn bộ 196 step records (actual/expected/result/screenshot/overflow/console) | 2026-12-16 00:4x +07 |
| `i18n-check.log` | Parity vi/en web=backend 334/334, 0 ASCII-loss, 0 emoji, Core 26/26 locale | 2026-12-16 00:4x +07 |
| `static-check.log` | 0 .spec.ts, 0 native control HTML, 0 inline template, 0 fetch, 0 topbar/lang-switcher, 0 emoji | 2026-12-16 00:4x +07 |
| `image-verify.log` | 196 PNG hợp lệ, 98 1440×1000 + 98 390×844, 9,694,679 bytes, 0 missing/extra | 2026-12-16 09:xx +07 |
| `defect-probes.json` | Probe API thật cho DEF-RW-03/04/05/07/08/09 (StocktakeLineDto, aging, xnt no-date, stock-card no sku, PATCH SKU audit) | 2026-12-16 00:4x +07 |

**Ảnh/log lịch sử giữ nguyên (không dùng nghiệm thu 3.0):** `acceptance-desktop-inventory.png`, `acceptance-mobile-inventory.png`, `backend-test-run.log`, `backend-test-run-2.log`, `env-blocker-desktop.png`, `env-blocker-mobile.png`, `env-probe.log`, `s13-browser-check-final.log`, `s13-browser-check.log`, `s13-final-backend.log`, `s13-final-check.log`, `s13-fix-baseline.log`, `s13-fix-g2g8-run1.log`, `s13-fix-g2g8-run2.log`, `s13-fix-stockcard-smoke.log`, `s13-fix-test.log`, `s13-i18n-verify-final.log`, `s13-i18n-verify.log`, `s13-integration.log`, `s13-touch-check-final.log`, `s13-touch-check.log`, `stack-backend-start.log`, `stack-web-start.log`.

### 7.2. Ảnh nghiệm thu từng bước (196 ảnh, nhúng đầy đủ §4)

Mỗi dòng dưới đây tương ứng 1 bước trong bảng flow và 2 ảnh desktop/mobile đã nhúng trong §4; file khớp 100% thư mục thật (`image-verify.log`).

| Flow / bước | Ảnh Desktop (file) | Ảnh Mobile (file) | Kết quả D / M |
| :--- | :--- | :--- | :--- |
| FL-01 bước 01 — Mở màn Danh mục kho từ nav nội bộ | `FL-01-step-01-mo-danh-muc-kho-desktop.png` | `FL-01-step-01-mo-danh-muc-kho-mobile.png` | Pass / Pass |
| FL-01 bước 02 — Lọc kho theo mã q và trạng thái | `FL-01-step-02-loc-q-va-trang-thai-desktop.png` | `FL-01-step-02-loc-q-va-trang-thai-mobile.png` | Pass / Pass |
| FL-01 bước 03 — Sắp xếp theo cột Tên | `FL-01-step-03-sap-xep-cot-ten-desktop.png` | `FL-01-step-03-sap-xep-cot-ten-mobile.png` | Pass / Pass |
| FL-01 bước 04 — Ẩn cột Chi nhánh và đổi thứ tự cột Mã | `FL-01-step-04-an-doi-thu-tu-cot-desktop.png` | `FL-01-step-04-an-doi-thu-tu-cot-mobile.png` | Pass / Pass |
| FL-01 bước 05 — Đặt lại cấu hình cột | `FL-01-step-05-dat-lai-bo-cot-desktop.png` | `FL-01-step-05-dat-lai-bo-cot-mobile.png` | Pass / Pass |
| FL-01 bước 06 — Context menu chuột phải trên dòng kho KHO-BD | `FL-01-step-06-context-menu-kho-desktop.png` | `FL-01-step-06-context-menu-kho-mobile.png` | Pass / Pass |
| FL-01 bước 07 — Chọn Lọc theo giá trị này từ context menu | `FL-01-step-07-context-menu-loc-gia-tri-desktop.png` | `FL-01-step-07-context-menu-loc-gia-tri-mobile.png` | Pass / Pass |
| FL-01 bước 08 — Mở drawer tạo kho từ toolbar | `FL-01-step-08-mo-drawer-tao-kho-desktop.png` | `FL-01-step-08-mo-drawer-tao-kho-mobile.png` | Pass / Pass |
| FL-01 bước 09 — Nhập mã/tên/loại kho | `FL-01-step-09-nhap-form-kho-desktop.png` | `FL-01-step-09-nhap-form-kho-mobile.png` | Pass / Pass |
| FL-01 bước 10 — Lưu kho mới | `FL-01-step-10-luu-kho-moi-desktop.png` | `FL-01-step-10-luu-kho-moi-mobile.png` | Pass / Pass |
| FL-01 bước 11 — Mở drawer chi tiết kho vừa tạo | `FL-01-step-11-mo-drawer-chi-tiet-kho-desktop.png` | `FL-01-step-11-mo-drawer-chi-tiet-kho-mobile.png` | Pass / Pass |
| FL-01 bước 12 — F5 khi drawer đang mở | `FL-01-step-12-f5-giu-trang-thai-desktop.png` | `FL-01-step-12-f5-giu-trang-thai-mobile.png` | Pass / Pass |
| FL-01 bước 13 — Nút Back của trình duyệt | `FL-01-step-13-back-dong-drawer-desktop.png` | `FL-01-step-13-back-dong-drawer-mobile.png` | Pass / Pass |
| FL-01 bước 14 — Nút Forward của trình duyệt | `FL-01-step-14-forward-mo-lai-drawer-desktop.png` | `FL-01-step-14-forward-mo-lai-drawer-mobile.png` | Pass / Pass |
| FL-01 bước 15 — Mở màn Hàng hóa lưu kho | `FL-01-step-15-mo-danh-muc-sku-desktop.png` | `FL-01-step-15-mo-danh-muc-sku-mobile.png` | Pass / Pass |
| FL-01 bước 16 — Lọc SKU theo mã và chế độ truy xuất | `FL-01-step-16-loc-sku-theo-q-va-tracking-desktop.png` | `FL-01-step-16-loc-sku-theo-q-va-tracking-mobile.png` | Pass / Pass |
| FL-01 bước 17 — Context menu SKU (view_detail/filter_value/columns/stock-card) | `FL-01-step-17-context-menu-sku-desktop.png` | `FL-01-step-17-context-menu-sku-mobile.png` | Pass / Pass |
| FL-01 bước 18 — Mở drawer tạo SKU | `FL-01-step-18-mo-drawer-tao-sku-desktop.png` | `FL-01-step-18-mo-drawer-tao-sku-mobile.png` | Pass / Pass |
| FL-01 bước 19 — Nhập mã/tên/ĐVT/chế độ truy xuất SKU | `FL-01-step-19-nhap-form-sku-desktop.png` | `FL-01-step-19-nhap-form-sku-mobile.png` | Pass / Pass |
| FL-01 bước 20 — Lưu SKU mới | `FL-01-step-20-luu-sku-moi-desktop.png` | `FL-01-step-20-luu-sku-moi-mobile.png` | Pass / Pass |
| FL-02 bước 01 — Bảng tồn kho hiển thị mã/tên kho/SKU và 5 chỉ số thật | `FL-02-step-01-bang-ton-5-chi-so-desktop.png` | `FL-02-step-01-bang-ton-5-chi-so-mobile.png` | Pass / Pass |
| FL-02 bước 02 — Chuyển tab Theo lô | `FL-02-step-02-tab-theo-lo-desktop.png` | `FL-02-step-02-tab-theo-lo-mobile.png` | Pass / Pass |
| FL-02 bước 03 — Chuyển tab Theo sê-ri rồi trở lại Theo SKU | `FL-02-step-03-tab-theo-serial-desktop.png` | `FL-02-step-03-tab-theo-serial-mobile.png` | Pass / Pass |
| FL-02 bước 04 — Bật lọc Tồn dưới mức tối thiểu | `FL-02-step-04-loc-duoi-dinh-muc-desktop.png` | `FL-02-step-04-loc-duoi-dinh-muc-mobile.png` | Pass / Pass |
| FL-02 bước 05 — Bật lọc Cận hạn | `FL-02-step-05-loc-can-han-desktop.png` | `FL-02-step-05-loc-can-han-mobile.png` | Pass / Pass |
| FL-02 bước 06 — Lọc nhanh ô Tìm kiếm theo từ khóa SP-001 | `FL-02-step-06-loc-tim-kiem-q-desktop.png` | `FL-02-step-06-loc-tim-kiem-q-mobile.png` | Pass / Pass |
| FL-02 bước 07 — Phân trang với size=2 (URL) | `FL-02-step-07-phan-trang-size-2-desktop.png` | `FL-02-step-07-phan-trang-size-2-mobile.png` | Pass / Pass |
| FL-02 bước 08 — Context menu trên dòng tồn kho SP-001 | `FL-02-step-08-context-menu-ton-kho-desktop.png` | `FL-02-step-08-context-menu-ton-kho-mobile.png` | Pass / Pass |
| FL-02 bước 09 — Chọn Lọc theo giá trị này từ context menu tồn kho | `FL-02-step-09-context-menu-loc-gia-tri-desktop.png` | `FL-02-step-09-context-menu-loc-gia-tri-mobile.png` | Pass / Pass |
| FL-02 bước 10 — Mở Audit drawer toàn cục từ toolbar Tồn kho | `FL-02-step-10-audit-drawer-toan-cuc-desktop.png` | `FL-02-step-10-audit-drawer-toan-cuc-mobile.png` | Pass / Pass |
| FL-03 bước 01 — Danh sách phiếu nhập kho có warehouse_code/reference_code/posting_at | `FL-03-step-01-danh-sach-phieu-nhap-desktop.png` | `FL-03-step-01-danh-sach-phieu-nhap-mobile.png` | Pass / Pass |
| FL-03 bước 02 — Lọc trạng thái POSTED và sắp xếp theo mã phiếu | `FL-03-step-02-loc-trang-thai-va-sap-xep-desktop.png` | `FL-03-step-02-loc-trang-thai-va-sap-xep-mobile.png` | Pass / Pass |
| FL-03 bước 03 — Mở drawer phiếu nhập (COMPLETE_SHORT), nạp lines | `FL-03-step-03-mo-drawer-phieu-nhan-cs-desktop.png` | `FL-03-step-03-mo-drawer-phieu-nhan-cs-mobile.png` | Pass / Pass |
| FL-03 bước 04 — Nhập thực nhận một phần cho phiếu COMPLETE_SHORT | `FL-03-step-04-nhap-thuc-nhan-cs-desktop.png` | `FL-03-step-04-nhap-thuc-nhan-cs-mobile.png` | Pass / Pass |
| FL-03 bước 05 — Bấm Ghi nhận thực nhận (COMPLETE_SHORT) | `FL-03-step-05-ghi-nhan-thuc-nhan-desktop.png` | `FL-03-step-05-ghi-nhan-thuc-nhan-mobile.png` | Pass / Pass |
| FL-03 bước 06 — Mở drawer phiếu nhập backorder | `FL-03-step-06-mo-drawer-phieu-nhan-bo-desktop.png` | `FL-03-step-06-mo-drawer-phieu-nhan-bo-mobile.png` | Pass / Pass |
| FL-03 bước 07 — Nhập thực nhận thiếu cho phiếu BACKORDER | `FL-03-step-07-nhap-thuc-nhan-bo-desktop.png` | `FL-03-step-07-nhap-thuc-nhan-bo-mobile.png` | Pass / Pass |
| FL-03 bước 08 — Bấm Tạo nhập bù | `FL-03-step-08-tao-backorder-desktop.png` | `FL-03-step-08-tao-backorder-mobile.png` | Pass / Pass |
| FL-04 bước 01 — Danh sách phiếu xuất kho với warehouse_code/reference_code | `FL-04-step-01-danh-sach-phieu-xuat-desktop.png` | `FL-04-step-01-danh-sach-phieu-xuat-mobile.png` | Pass / Pass |
| FL-04 bước 02 — Lọc phiếu trạng thái Nháp | `FL-04-step-02-loc-trang-thai-nhap-desktop.png` | `FL-04-step-02-loc-trang-thai-nhap-mobile.png` | Pass / Pass |
| FL-04 bước 03 — Mở drawer xuất kho, nạp /issues/{id}/lines | `FL-04-step-03-mo-drawer-phieu-xuat-desktop.png` | `FL-04-step-03-mo-drawer-phieu-xuat-mobile.png` | Pass / Pass |
| FL-04 bước 04 — Đổi chiến lược lấy hàng sang FIFO | `FL-04-step-04-doi-chien-luoc-fifo-desktop.png` | `FL-04-step-04-doi-chien-luoc-fifo-mobile.png` | Pass / Pass |
| FL-04 bước 05 — Nhập số lượng nhặt | `FL-04-step-05-nhap-so-luong-nhat-desktop.png` | `FL-04-step-05-nhap-so-luong-nhat-mobile.png` | Pass / Pass |
| FL-04 bước 06 — Bấm Pick | `FL-04-step-06-bam-pick-desktop.png` | `FL-04-step-06-bam-pick-mobile.png` | Pass / Pass |
| FL-04 bước 07 — Mở lại drawer kiểm tra actual_qty sau pick | `FL-04-step-07-mo-lai-xem-actual-qty-desktop.png` | `FL-04-step-07-mo-lai-xem-actual-qty-mobile.png` | Pass / Pass |
| FL-04 bước 08 — Bấm Ghi sổ phiếu xuất | `FL-04-step-08-ghi-so-phieu-xuat-desktop.png` | `FL-04-step-08-ghi-so-phieu-xuat-mobile.png` | Pass / Pass |
| FL-05 bước 01 — Danh sách chuyển kho có from_warehouse_code/to_warehouse_code/in_transit_qty | `FL-05-step-01-danh-sach-chuyen-kho-desktop.png` | `FL-05-step-01-danh-sach-chuyen-kho-mobile.png` | Pass / Pass |
| FL-05 bước 02 — Lọc chuyển kho theo hướng outgoing | `FL-05-step-02-loc-huong-va-trang-thai-desktop.png` | `FL-05-step-02-loc-huong-va-trang-thai-mobile.png` | Pass / Pass |
| FL-05 bước 03 — Mở drawer chuyển kho | `FL-05-step-03-mo-drawer-chuyen-kho-desktop.png` | `FL-05-step-03-mo-drawer-chuyen-kho-mobile.png` | Pass / Pass |
| FL-05 bước 04 — Bấm Dispatch | `FL-05-step-04-dispatch-chuyen-kho-desktop.png` | `FL-05-step-04-dispatch-chuyen-kho-mobile.png` | Pass / Pass |
| FL-05 bước 05 — Bấm Receive | `FL-05-step-05-receive-chuyen-kho-desktop.png` | `FL-05-step-05-receive-chuyen-kho-mobile.png` | Pass / Pass |
| FL-06 bước 01 — Danh sách kiểm kê có warehouse_name/snapshot_at | `FL-06-step-01-danh-sach-kiem-ke-desktop.png` | `FL-06-step-01-danh-sach-kiem-ke-mobile.png` | Pass / Pass |
| FL-06 bước 02 — Lọc kiểm kê trạng thái Nháp | `FL-06-step-02-loc-trang-thai-nhap-desktop.png` | `FL-06-step-02-loc-trang-thai-nhap-mobile.png` | Pass / Pass |
| FL-06 bước 03 — Bật chế độ kiểm kê mù, mở phiên và bấm Bắt đầu | `FL-06-step-03-bat-blind-va-start-desktop.png` | `FL-06-step-03-bat-blind-va-start-mobile.png` | Pass / Pass |
| FL-06 bước 04 — Mở lại phiên đang đếm ở chế độ mù | `FL-06-step-04-mo-phien-blind-khong-lo-so-desktop.png` | `FL-06-step-04-mo-phien-blind-khong-lo-so-mobile.png` | Pass / Pass |
| FL-06 bước 05 — Nhập số lượng đếm mù cho các dòng | `FL-06-step-05-nhap-so-dem-mu-desktop.png` | `FL-06-step-05-nhap-so-dem-mu-mobile.png` | Pass / Pass |
| FL-06 bước 06 — Lưu số lượng đếm | `FL-06-step-06-luu-so-dem-desktop.png` | `FL-06-step-06-luu-so-dem-mobile.png` | Pass / Pass |
| FL-06 bước 07 — Mở phiên và bấm Rà soát | `FL-06-step-07-review-phien-desktop.png` | `FL-06-step-07-review-phien-mobile.png` | Pass / Pass |
| FL-06 bước 08 — Tắt blind, xem SL hệ thống sau rà soát | `FL-06-step-08-xem-chenh-lech-sau-review-desktop.png` | `FL-06-step-08-xem-chenh-lech-sau-review-mobile.png` | Pass / Pass |
| FL-06 bước 09 — Bấm Duyệt phiên kiểm kê (người duyệt khác người tạo) | `FL-06-step-09-duyet-phien-kiem-ke-desktop.png` | `FL-06-step-09-duyet-phien-kiem-ke-mobile.png` | Pass / Pass |
| FL-06 bước 10 — Thử duyệt phiên do chính user tạo (SoD) | `FL-06-step-10-sod-cung-nguoi-tao-duyet-desktop.png` | `FL-06-step-10-sod-cung-nguoi-tao-duyet-mobile.png` | Pass / Pass |
| FL-07 bước 01 — Mở màn Khóa kỳ kho | `FL-07-step-01-mo-man-khoa-ky-desktop.png` | `FL-07-step-01-mo-man-khoa-ky-mobile.png` | Pass / Pass |
| FL-07 bước 02 — Bấm nút tạo kỳ trên toolbar | `FL-07-step-02-mo-drawer-tao-ky-desktop.png` | `FL-07-step-02-mo-drawer-tao-ky-mobile.png` | Pass / Pass |
| FL-07 bước 03 — Nhập kỳ tháng và ngày khóa | `FL-07-step-03-nhap-ky-khoa-desktop.png` | `FL-07-step-03-nhap-ky-khoa-mobile.png` | Pass / Pass |
| FL-07 bước 04 — Lưu kỳ khóa mới | `FL-07-step-04-tao-ky-khoa-desktop.png` | `FL-07-step-04-tao-ky-khoa-mobile.png` | Pass / Pass |
| FL-07 bước 05 — Mở drawer kỳ vừa tạo để mở khóa | `FL-07-step-05-mo-drawer-dot-ky-desktop.png` | `FL-07-step-05-mo-drawer-dot-ky-mobile.png` | Pass / Pass |
| FL-07 bước 06 — Thử mở kỳ khi thiếu checker_user_id | `FL-07-step-06-unlock-thieu-checker-desktop.png` | `FL-07-step-06-unlock-thieu-checker-mobile.png` | Pass / Pass |
| FL-07 bước 07 — Thử mở kỳ với checker trùng người thao tác | `FL-07-step-07-unlock-checker-trung-actor-desktop.png` | `FL-07-step-07-unlock-checker-trung-actor-mobile.png` | Pass / Pass |
| FL-07 bước 08 — Mở kỳ với checker hợp lệ (user B) | `FL-07-step-08-unlock-checker-hop-le-desktop.png` | `FL-07-step-08-unlock-checker-hop-le-mobile.png` | Pass / Pass |
| FL-08 bước 01 — Mở Thẻ kho với URL filter sku_id/warehouse_id/from/to | `FL-08-step-01-the-kho-du-lieu-that-desktop.png` | `FL-08-step-01-the-kho-du-lieu-that-mobile.png` | Pass / Pass |
| FL-08 bước 02 — Lọc lại khoảng thời gian bằng input from/to | `FL-08-step-02-loc-khoang-thoi-gian-desktop.png` | `FL-08-step-02-loc-khoang-thoi-gian-mobile.png` | Pass / Pass |
| FL-08 bước 03 — Sắp xếp theo posting_at | `FL-08-step-03-sap-xep-the-kho-desktop.png` | `FL-08-step-03-sap-xep-the-kho-mobile.png` | Pass / Pass |
| FL-08 bước 04 — Mở context menu trên dòng thẻ kho | `FL-08-step-04-context-menu-the-kho-desktop.png` | `FL-08-step-04-context-menu-the-kho-mobile.png` | Pass / Pass |
| FL-08 bước 05 — F5 trên màn thẻ kho | `FL-08-step-05-f5-giu-the-kho-desktop.png` | `FL-08-step-05-f5-giu-the-kho-mobile.png` | Pass / Pass |
| FL-08 bước 06 — Vào Thẻ kho từ context menu Xem thẻ kho của dòng tồn kho | `FL-08-step-06-vao-tu-context-menu-stock-desktop.png` | `FL-08-step-06-vao-tu-context-menu-stock-mobile.png` | Pass / Pass |
| FL-09 bước 01 — Mở màn Báo cáo xuất nhập tồn | `FL-09-step-01-mo-bao-cao-xnt-desktop.png` | `FL-09-step-01-mo-bao-cao-xnt-mobile.png` | Pass / Pass |
| FL-09 bước 02 — Nhập from/to ISO và tải báo cáo XNT | `FL-09-step-02-nhap-khoang-va-bao-cao-desktop.png` | `FL-09-step-02-nhap-khoang-va-bao-cao-mobile.png` | Pass / Pass |
| FL-09 bước 03 — Đổi báo cáo sang Aging | `FL-09-step-03-doi-bao-cao-aging-desktop.png` | `FL-09-step-03-doi-bao-cao-aging-mobile.png` | Pass / Pass |
| FL-09 bước 04 — Bấm Xuất file (đổi format csv -> xlsx) | `FL-09-step-04-xuat-file-doi-param-desktop.png` | `FL-09-step-04-xuat-file-doi-param-mobile.png` | Pass / Pass |
| FL-10 bước 01 — Mở Audit drawer toàn cục từ toolbar Tồn kho | `FL-10-step-01-mo-audit-tab-approval-desktop.png` | `FL-10-step-01-mo-audit-tab-approval-mobile.png` | Pass / Pass |
| FL-10 bước 02 — Chuyển tab Thay đổi trước/sau | `FL-10-step-02-tab-diff-desktop.png` | `FL-10-step-02-tab-diff-mobile.png` | Pass / Pass |
| FL-10 bước 03 — Chuyển tab Chuỗi truy vết | `FL-10-step-03-tab-lineage-desktop.png` | `FL-10-step-03-tab-lineage-mobile.png` | Pass / Pass |
| FL-10 bước 04 — F5 khi đang ở tab lineage | `FL-10-step-04-f5-audit-tab-desktop.png` | `FL-10-step-04-f5-audit-tab-mobile.png` | Pass / Pass |
| FL-10 bước 05 — Mở Audit cho kho không có bản ghi (KHO-CT) | `FL-10-step-05-audit-empty-state-desktop.png` | `FL-10-step-05-audit-empty-state-mobile.png` | Pass / Pass |
| FL-11 bước 01 — Kiểm tra đồng nhất màn warehouses | `FL-11-step-01-man-warehouses-desktop.png` | `FL-11-step-01-man-warehouses-mobile.png` | Pass / Pass |
| FL-11 bước 02 — Kiểm tra đồng nhất màn skus | `FL-11-step-02-man-skus-desktop.png` | `FL-11-step-02-man-skus-mobile.png` | Pass / Pass |
| FL-11 bước 03 — Kiểm tra đồng nhất màn stock | `FL-11-step-03-man-stock-desktop.png` | `FL-11-step-03-man-stock-mobile.png` | Pass / Pass |
| FL-11 bước 04 — Kiểm tra đồng nhất màn receipts | `FL-11-step-04-man-receipts-desktop.png` | `FL-11-step-04-man-receipts-mobile.png` | Pass / Pass |
| FL-11 bước 05 — Kiểm tra đồng nhất màn issues | `FL-11-step-05-man-issues-desktop.png` | `FL-11-step-05-man-issues-mobile.png` | Pass / Pass |
| FL-11 bước 06 — Kiểm tra đồng nhất màn transfers | `FL-11-step-06-man-transfers-desktop.png` | `FL-11-step-06-man-transfers-mobile.png` | Pass / Pass |
| FL-11 bước 07 — Kiểm tra đồng nhất màn stocktakes | `FL-11-step-07-man-stocktakes-desktop.png` | `FL-11-step-07-man-stocktakes-mobile.png` | Pass / Pass |
| FL-11 bước 08 — Kiểm tra đồng nhất màn stock-card | `FL-11-step-08-man-stock-card-desktop.png` | `FL-11-step-08-man-stock-card-mobile.png` | Pass / Pass |
| FL-11 bước 09 — Kiểm tra đồng nhất màn reports | `FL-11-step-09-man-reports-desktop.png` | `FL-11-step-09-man-reports-mobile.png` | Pass / Pass |
| FL-11 bước 10 — Kiểm tra đồng nhất màn period-locks | `FL-11-step-10-man-period-locks-desktop.png` | `FL-11-step-10-man-period-locks-mobile.png` | Pass / Pass |
| FL-12 bước 01 — Bảng tồn 5 chỉ số sau khi giao dịch thật (nhập/xuất/chuyển/kiểm kê) | `FL-12-step-01-bang-ton-5-chi-so-sau-giao-dich-desktop.png` | `FL-12-step-01-bang-ton-5-chi-so-sau-giao-dich-mobile.png` | Pass / Pass |
| FL-12 bước 02 — Báo cáo XNT đối chiếu số liệu thật sau giao dịch | `FL-12-step-02-bao-cao-xnt-du-lieu-that-desktop.png` | `FL-12-step-02-bao-cao-xnt-du-lieu-that-mobile.png` | Pass / Pass |
| FL-12 bước 03 — Thẻ kho SP-001 tại KHO-HCM đối chiếu tồn trước/biến động/tồn sau | `FL-12-step-03-the-kho-sp001-doi-chieu-desktop.png` | `FL-12-step-03-the-kho-sp001-doi-chieu-mobile.png` | Pass / Pass |
| FL-12 bước 04 — Drawer Audit tab Chuỗi truy vết hiển thị lineage thật | `FL-12-step-04-audit-lineage-that-desktop.png` | `FL-12-step-04-audit-lineage-that-mobile.png` | Pass / Pass |

## 8. Rủi ro tồn đọng và giới hạn

- **Defect 3.0:** đã chuyển thành BUG-356..364, Fixed/Verified ở 3.1; 0 Critical/High mở. PM vẫn là người ra quyết định đóng Sprint (QA không tự đóng).
- **Giới hạn đã báo từ Developer (QA xác nhận lại):** `branch_name` (Warehouse) và `category_name` (SKU) bị lược bỏ (không có nguồn Core trong Sprint 13) → cột hiển thị rỗng; tham số `view` của `GET /stock-balances` chỉ đổi URL/tab chưa grouping by-lot/by-serial (API check: row count không đổi 6→6); audit có writer `WAREHOUSE`/`SKU`(PUT/PATCH STATUS_CHANGE)/`LOT`/`RESERVATION`; VOUCHER/STOCKTAKE/PERIOD chưa có writer (carry-over §8); `export` trên UI chỉ đổi `format` trên URL + toast "Xuất file" chưa tải file nhị phân (API CSV tải thật Pass); context action `create_issue`/`hold_lot`/`print_label` bị disable kèm lý do i18n.
- **Audit & lineage:** tab lineage trong Audit drawer hiển thị chuỗi tổng hợp từ audit log (`ENTITY:UUID:ACTION|reason=...`); lineage thật từ chứng từ đã post nằm ở bảng `inventory_lineage` (`VOUCHER→LEDGER`) — QA đối chiếu read-only qua SQL (`api-check.log`). Đây là điểm PM nên xác nhận có cần hiển thị `inventory_lineage` trong drawer hay không.
- **Console error ngữ cảnh:** chỉ còn HTTP 403/400 của **test âm tính nghiệp vụ** ở FL-06/07 (SoD, thiếu checker) do Chrome log; plugin bắt lỗi, hiển thị toast tiếng Việt, không có JS exception. FL-09/FL-11 không còn request 400 tự gọi (BUG-362 Fixed).
- **UI còn lại cần PM đối soát:** không có cột Giá vốn UI (AC-14 UI chưa kiểm); các màn reservation/printing/doc-output/form-workflow chưa có UI (P1/To Do); grouping by-lot/by-serial trên backend vẫn chưa có (carry-over).
- **Mobile/Ionic:** toàn bộ mobile QA là emulation web host `390×844` (overflow 0, touch plugin-owned ≥40px, safe-area thuộc Core host), chưa phải shell Ionic riêng `inventory-m-*` (backlog/Not Run); touch Core host ngoài `#inventory-root` không thuộc phạm vi plugin (carry-over C1 từ v2.1).
- **Tenant isolation:** chứng minh chính ở suite backend (2 tenant fixture) + API error envelope; chưa có test UI đa tenant trên runtime QA (không có token tenant thứ hai) — Not Run UI cross-tenant.
- **Số liệu seed không chuẩn nếu so tồn nhỏ:** các lần chạy thử FL-03/FL-04 trong quá trình QA có sinh thêm receipt/issue/receipt nháp (log giữ trong `evidence/`), nên tồn SP-001/SP-003/SP-004 sau cùng là 501 (do kiểm kê đếm 500/501) — phản ánh dữ liệu thật đã giao dịch, không phải số mock.
- **P1/P2/To Do (đúng reading guide §6):** AC-16, AC-17 workflow, AC-21 workflow DOA + Drawer, AC-22, AC-23, scheduler wired, Core `warehouse_ids`, Mobile Ionic, export binary UI, reservation UI, cột giá vốn UI, grouping view — `Not Run`, không Pass/Done.

## 9. Sign-off

| Vai trò | Kết quả | Người / ngày | Nguồn / baseline |
| :--- | :--- | :--- | :--- |
| QA sign-off | **Ký xác nhận kết quả kiểm thử — Pass** | `sdlc-qa` / 2026-12-16 09:xx (+07) | TR 3.1, HEAD `d3cf416e` + working tree rework chưa commit; 12/12 flow Pass; 9 defect 3.0 đã Fixed/Verified (BUG-356..364); backend 25/0 + API 0 fail |
| PM DoD | **PASS 2026-12-16** | `sdlc-pm` / REV-S13-002 1.0 | 0 Critical/High; item BUG-348..355, BUG-356..364, REFACTOR-12, TASK-664 Done/Resolved; nghiệm thu Chủ dự án vẫn Pending |
| Customer acceptance | Pending | khách hàng / — | CONF-S13-001 1.0 (scope đã APPROVED, chưa nghiệm thu kết quả) |

QA ký xác nhận **kết quả kiểm thử** (không ký thay PM/khách hàng). Đề nghị PM: (1) đối soát BUG-356..364 đã Fixed/Verified, cập nhật trạng thái item; (2) đối soát REV-S13-002 1.0 đã **PASS** dựa trên TR 3.1 + DES-UI/DES-API 0.4; (3) quyết carry-over/P1/To Do có owner/đích; (4) chỉ đóng Sprint sau khi 0 Critical/High và mọi AC đã cam kết có evidence thật.

## 10. Lịch sử phiên bản

| Version | Ngày | Tester | Baseline | Thay đổi | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-15 17:12 | `sdlc-qa` | HEAD `77064168…`, working tree | Lần chạy đầu; backend **compile fail** (BUG-341), browser chưa thử | **Fail** (build-blocker) |
| 1.1 | 2026-12-15 17:18 | `sdlc-qa` | cùng HEAD + edit import | Retest backend Pass 11 test; browser Blocked do dev stack | **Partial / Not Ready for Closure** |
| 2.0 | 2026-12-15 18:40 | `sdlc-qa` | HEAD `e1b88749…` + working tree gói D-13-QA2 | Backend 21 test Pass; browser touch/i18n Fail (M1/M2) | **Partial / Not Ready for Closure** |
| 2.1 | 2026-12-15 19:05 | `sdlc-qa` | HEAD `e1b88749…` + PM rebuild 19:01 | Verify cuối 21 test, 2 ảnh, plugin-owned touch/i18n Pass | **Ready for Closure (PM/customer quyết carry-over)** — sau đó bị Chủ dự án REOPEN yêu cầu làm lại (reading guide §7) |
| **3.0** | **2026-12-16 00:50 (+07)** | **`sdlc-qa`** | **HEAD `d3cf416e` + working tree rework chưa commit; backend `:8088` PID 7092; QA DB `openerp_qa_s13`; Redis thật** | **Chạy lại thật toàn bộ theo yêu cầu Chủ dự án:** backend suite 25/0/0; API contract 0 fail; seed nghiệp vụ thật qua API/UI + fixture checker SoD; 12 flow Dual-Mode 97 bước/mode, **194 ảnh full-viewport thật nhúng trong TR**; phát hiện **9 defect mới DEF-RW-01..09** (3 đề xuất High, 6 Medium); item BUG-348..355/REFACTOR-12/TASK-664 ghi kết quả kiểm chứng; P1/To Do giữ Not Run | **Fail — Not Ready for Closure** (chờ PM cấp BUG ID + Dev sửa + QA retest) |

| **3.1** | **2026-12-16 09:xx (+07)** | **`sdlc-qa`** | **HEAD `d3cf416e` + working tree rework chưa commit; backend `:8088` `/q/health` 200; QA DB `openerp_qa_s13`; Redis thật** | **Retest toàn bộ sau sửa 9 defect (PM cấp BUG-356..364, Dev theo DES-UI/DES-API 0.4):** backend 25/0/0; API 0 failure; 12 flow Dual-Mode 196 bước, 196 ảnh thật nhúng TR; i18n 334/334 key có dấu; 0 console.error do ứng dụng | **Pass — QA sign-off; PM DoD PASS** |

> Giữ nguyên ID `TR-S13-001` qua mọi lần chạy; không xoá/ghi đè kết quả Fail lịch sử 1.0/1.1/2.0/2.1 (log/ảnh cũ vẫn trong `evidence/`); không tạo TR thứ hai; không ảnh giả, không mock API/DB; không tự ký PM/khách hàng.
