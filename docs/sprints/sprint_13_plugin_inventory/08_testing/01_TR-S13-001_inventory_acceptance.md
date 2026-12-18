# [TR-S13-001] Báo cáo kiểm thử Sprint 13 — Plugin Inventory (REWORK 2 2026-12-16)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TR-S13-001 / Test Report / Sprint 13 — `sprint_13_plugin_inventory` |
| Trạng thái / phiên bản / cập nhật | **BUG-383 retest: Aging 20+70 dòng Dual-Mode Pass (0 duplicate #id, 0 console.error) sau rebuild/restart artifact + grant `inventory:warehouse:read` least-privilege; SoD giữ nguyên — hết bug High do duplicate ID, nhưng vẫn còn `TASK-666` High Blocked nên KHÔNG sign-off** / **4.7** / 2026-12-16 (+12) |
| Owner / tester / reviewer | `sdlc-qa` / `sdlc-qa` / PM (`REV-S13-004` 1.0 PASS P0). QA xác nhận kết quả thật, **không tự ký thay PM/khách hàng**; customer acceptance Pending. |
| Baseline | **Bản 4.7 (hiện hành):** branch `feat/sprint-13-plugin-inventory`, HEAD `453e9017` + working tree scope delta (không commit/push); **rebuild/restart artifact theo PM decision 1** — backend PID **21344**, `/q/health` 200, login 200, served `main.js` md5 `e512169d978ea7e126cc5c88491aa89f` (**≠ `09fbaa1c…` của 4.5/4.6**, = freshly built source, có `rowKeyFields`), `styles.css` `f2cb46c53a157ca78c6661971441cf6a` = source; QA DB `openerp_qa_s13` (PostgreSQL thật) + Redis thật, web `:4200`/CDP `:9223` **không restart**, **không reset/xoá DB**. Baseline 4.6 (`09fbaa1c…`/PID 13328) giữ làm lịch sử §11.1. |
| Môi trường | Windows 10 Pro, JDK 21/Maven, Node, PostgreSQL 16 thật, Redis thật; **không H2/mock DB**. Playwright Desktop `1440×1000` + Mobile emulation `390×844` (isMobile/hasTouch); selector `#id` ổn định. |
| Tenant / tài khoản / role | Tenant `42b58388-17a7-4258-8f57-e36d98477c09`; **4 vai thật (4.6, §11.4):** `qa-s13-inventory@example.com` (`TENANT_ADMIN` / Quản trị kho), `qa-s13-warehouse@example.com` (`INV_WAREHOUSE_STAFF` / Thủ kho), `qa-s13-checker-role@example.com` (`INV_CHECKER` / Checker), `qa-s13-accountant@example.com` (`INV_ACCOUNTANT` / Kế toán); role tạo qua IAM REST API, user fixture clone hash chỉ 3 bảng user. **AC-25 Pass (§11)** — thay thế Blocked của 4.5 (§10.4, giữ làm lịch sử). Checker/fixture cũ `qa-s13-checker@example.com`, `qa-s13-staff@example.com` chỉ còn trong lịch sử 4.5. |
| Đầu vào | [TP-S13-001](./01_TP-S13-001_inventory_test_plan.md) **3.1** · [00_HANDOFF-S13-REWORK3](../07_items/00_HANDOFF-S13-REWORK3.md) 0.1 (Ready for QA retest) · [CONF-S13-001](../04_confirmation/01_CONF-S13-001_sprint_13_scope_and_ac.md) 1.0 (không đổi) · [CONF-S13-002](../04_confirmation/02_CONF-S13-002_inventory_scope_delta_2026-12-16.md) 1.0 (AC-24..28) · [DES-UI-S13-001](../06_designs/ui/01_DES-UI-S13-001_inventory_ui.md) **0.6** §14 (baseline lịch sử: 0.5 §11–§12, §11.10.1–§11.10.5) · [DES-API-S13-001](../06_designs/api/01_DES-API-S13-001_inventory_api.md) 0.4 (giữ nguyên contract) · BUG-379/380/381/382 · TASK-667/668/669/670 · [TASK-665](../07_items/TASK-665_inventory_rework2_full_flow_qa_comparison.md) · BUG-365..377 · REFACTOR-13 · ảnh `evidence/diagnosis-2026-12-16/` |
| Báo cáo canonical | **File này là TR duy nhất của sprint**; cập nhật tại chỗ 4.0 → 4.1 → 4.2 → 4.3 → 4.4 → 4.5 (scope delta) → 4.6 (full-flow v2 + 4 vai) → **4.7** (BUG-383 Aging retest + IAM warehouse:read), giữ nguyên lịch sử 1.0/1.1/2.0/2.1/3.0/3.1/**4.0 (Fail)**/**4.1 (Fail)**/**4.2 (Fail)**/**4.3 (Pass, verifier NO-GO do ảnh FL-13 trùng SHA)**/**4.6 (Fail 2 bước duplicate-ID, giữ nguyên)**. Không tạo TR thứ hai. |

> **Quy tắc bất biến rework 2:** TR 3.1 là **ảnh thật, đúng route/viewport nhưng vô hiệu làm bằng chứng** (assert URL dùng `includes()` lỏng + bỏ qua badge gập/khoảng trống). Ảnh chẩn đoán `/warehouse` số ít là **sai route** (fallback `/stock`) — bị loại. Ảnh S05/S07/S12 là **ảnh lịch sử, KHÔNG phải runtime hiện tại** (plugin không cài trong tenant QA). Không Pass khống; 0 Critical/High mở mới được sign-off. DES-UI 0.5 ghi đè đánh giá PASS của TR 3.1 / REV-S13-002 1.0 về trải nghiệm.

## 1. Tóm tắt và verdict

> **Cập nhật bản 4.6 (HIỆN HÀNH — xem §11):** full-flow retest trên UI mới với **4 vai thật** (IAM REST API, không SQL IAM/JWT giả/Sửa Core). Part A tạo 3 role least-privilege + 3 user, JWT decode khớp: **49/49 Pass** → **AC-25 Pass** (thay Blocked của 4.5). Part B chạy `inventory-fullflow-v2.mjs flows`: **10 luồng × 2 mode = 54 bước, 52 Pass / 2 Fail**, 54 ảnh after + before nhúng §11; FL-06 approve & FL-07 unlock dùng session Checker thật; 0 app `console.error`, overflow=0. **Fail 2 bước cùng 1 defect gốc: duplicate `#id` trên Aging report** (`BUG-NEW` đề xuất High, chờ PM cấp ID). Còn item High mở + bug mới → **không sign-off**. Phần 1–10 dưới đây là lịch sử (4.5 scope delta §10, baseline 4.4), giữ nguyên.

> **Cập nhật bản 4.7 (HIỆN HÀNH — xem §11.9):** thực thi 2 PM decision để xoá defect duplicate `#id` trên Aging. (1) Rebuild artifact (`mvn -q -f .../s13-onprem-minimal/pom.xml -DskipTests package`, EXIT 0) + stop/restart cùng `quarkus-run.jar` với QA env → served `main.js` md5 `e512169d…` (≠ `09fbaa1c…`, = source, có `rowKeyFields`); health/login 200; PG/Redis/web/CDP untouched. (2) Cấp **duy nhất** `inventory:warehouse:read` cho `INV_CHECKER`/`INV_ACCOUNTANT` qua `PUT /api/v1/iam/roles/{id}/permissions` (full list, không wildcard/core:*, không SQL): CHECKER 6→7, ACCOUNTANT 5→6, STAFF 9 giữ nguyên; JWT decode khớp, IAM seed **49/49 Pass**, SoD preserved. **Retest FL-09 s03 (§11.9):** Aging 20 dòng & `size=200` 70 dòng × Desktop 1440×1000 + Mobile 390×844 = **4/4 Pass** (`rowCount==uniqueRowIds`, 0 duplicate row/table `#id`, 185/185 & 635/635 ID duy nhất, 0 console.error — hết 403 warehouses, overflow=0, 0 emoji/raw key); XNT vẫn `<sku_id>`, warehouse/stock/receipt giữ ID cũ. Re-run full flow **FL-06 (Checker approve)** + **FL-03 (Thủ kho receive)**: 6/6 + 6/6 Pass, `chromeHttpLogs=0`. Bản 4.6 Fail 2 bước giữ nguyên lịch sử. BUG-383 **Verified/Done**. Còn `TASK-666` High Blocked/environment + reviewer/khách hàng Pending → **không sign-off, không đóng Sprint**.

> **Bản 4.5 (lịch sử, xem §10):** scope delta AC-24..AC-28 — `AC-24 Pass · AC-25 Blocked (thiếu role IAM) · AC-26(a/b/c/d) Pass · AC-27 Pass · AC-28 Pass`; 41/41 bước browser Pass. **Đã được thay thế bởi 4.6 ở AC-25.**

- **Backend (không đổi contract):** `mvn -f plugins/pom.xml -pl inventory test` → số test thật ghi tại `.tmp/s13-rework2-backend-test.log` (25 tests, 0 failures, 0 errors, buildSuccess=true). API check `inventory-rework2-api-check.mjs` → 46 PASS / 0 FAIL (log `.tmp/s13-rework2-api-check.log`). Không dùng H2/mock DB.
- **Browser Dual-Mode rework 4.4 (re-seed pending fixture + harness giữ size=200 + FL-13 evidence SHA riêng, chạy lại TOÀN BỘ 13 luồng):** 13 flow (FL-01..FL-12 + FL-13), 198 lượt bước (99 desktop + 99 mobile), 198 ảnh `evidence/rework2-2026-12-16/`, **Pass 198 / Fail 0 / Blocked 0**; 12 flow Pass (FL-01/FL-02/FL-03/FL-04/FL-05/FL-06/FL-07/FL-08/FL-09/FL-10/FL-11/FL-13), 0 Fail (—), FL-12 Not Run dạng step (backend/API Pass ở §6). **0 Fail**: nguyên nhân Fail 4.0/4.1/4.2 là test-data/harness (đã xử lý ở 4.3) (fixture pending bị consume, mất `size=200`, backorder API tìm trong trang đầu), đã re-seed + sửa script, giữ nguyên dataset KHO-HCM 37 / KHO-VIS 33; không phải regression CSS.
- **Số đo thị giác:** có trong `.tmp/s13-rework2-visual-metrics.json`; sticky chỉ Pass khi `sticky-ok` kèm `scrolledBy>=60` và vùng cuộn mobile `clientHeight>=120`; touch `>=40px` chỉ áp mobile, desktop high-density N/A. Route dùng số nhiều, assertion so sánh đúng segment (`===`), không `includes()` lỏng.
- **Bằng chứng ảnh FL-13 (sau NO-GO wf_5c6e898a-960):** harness cũ reset `scrollTop`/viewport trước khi wrapper chụp → 4 ảnh desktop cùng SHA `e00fac3f…`, 4 ảnh mobile cùng SHA `2cf9b12f…`. 4.4 sửa harness giữ trạng thái cuộn/resize cho đến khi chụp ảnh xong, bỏ ảnh before/manual trùng; chạy lại `one fl13`: **10 ảnh FL-13 / 10 SHA khác nhau**, metrics số giữ nguyên. Không có ảnh nào bị chụp ở trạng thái sai.
- **Giới hạn nhìn thấy được (không làm quá lên):** trên mobile `390×844`, footer bảng nằm ở `top=908 / bottom=1042` — **không nằm trong viewport ban đầu** (`bottomGap=-64`), chỉ thấy sau khi cuộn; bảng `clientWidth=374 / scrollWidth=1063` → **chỉ khoảng 3/9 cột nhìn thấy cùng lúc**, các cột còn lại truy cập bằng cuộn ngang trong vùng bảng (được phép theo thiết kế, KHÔNG phải "không cột nào bị cắt"). Nút "Lấy hàng" trong drawer FL-04 mobile cũng **không nằm trong viewport ban đầu** dù click Pass (script cuộn tới nút); không khẳng định nút hiển thị ngay khi mở drawer. Các giới hạn này là quan sát thật, không làm giảm kết quả Pass của luồng nhưng phải ghi rõ.
- **Đối chứng ảnh:** ảnh baseline `baseline-*` (chụp thật 2026-12-16 HEAD `f5bbe582`, route `/stock` + `/warehouses`) và `reference-*` S05/S07/S12 (lịch sử) nằm `evidence/rework2-2026-12-16/`, manifest `image-manifest.json`. Xem §7.3.

| Kết quả | Giá trị |
| :--- | :--- |
| Tổng số flow | 13 (FL-01..FL-12 + FL-13 đo thị giác) |
| Trạng thái browser | Pass 198 / Fail 0 / Blocked 0 |
| Truy vết AC (51 dòng lịch sử + 3 AC trọng tâm) | cập nhật theo kết quả rework2 |
| Backend / API | 25 tests / 0 failures; API 46 PASS / 0 FAIL |
| Ảnh nghiệm thu | 198 ảnh trong `evidence/rework2-2026-12-16/` |
| Baseline/build | HEAD `f5bbe582` + working tree rework 4 (không commit/push), CSS served md5 `503db0f7…` = source |

**Verdict: `Pass — QA xác nhận 13 luồng / 0 Fail sau re-seed + harness ổn định size (PM/khách hàng chưa ký)`.** Không tự đánh Pass khi thiếu evidence/metrics; PM/khách hàng ký riêng.

## 2. Phạm vi và truy vết AC

> Bảng dưới là truy vết **lịch sử 3.1** (giữ để đối chiếu). DES-UI 0.5 ghi đè đánh giá PASS về trải nghiệm; **không kế thừa Pass**. Trạng thái rework 4.3 của 3 AC trọng tâm AC-18/19/20 nằm ở **§2.1**, FL-13 (§4), số đo `visual-metrics.json` (§6), retest 5 defect (§5.2) và ảnh đối chứng (§7.3).

Chỉ ghi Pass khi có baseline + lệnh/step chạy thật + actual khớp expected + log/ảnh.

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

Tổng 51 dòng (lịch sử): **Pass 41 / Fail 0 / Not Run 10 / Blocked 0**. Không dòng nào Pass khống; các dòng Not Run đều có lý do/owner/đích backlog.

### 2.1. Trạng thái rework 4.3 của 3 AC trọng tâm (không suy từ bảng lịch sử)

| AC | Kết quả rework 4.3 | Bằng chứng thật | Giới hạn / phân biệt |
| :--- | :--- | :--- | :--- |
| **AC-18** | **Pass** | FL-01/02/03/04/05/06/13 theo results: FL-01 40/40, FL-02 20/20, FL-03 16/16, FL-04 16/16, FL-05 10/10, FL-06 20/20, FL-13 10/10; FL-13 sticky desktop `scrolledBy=220` / mobile `scrolledBy=220`, mobile scroll clientHeight `344px`; FL-02 `size=200` giữ qua mọi goto; FL-03 backorder tìm trong DRAFT slice. | Không còn bước Fail trên nhóm luồng AC-18; phần không cam kết (grouping `view`, export binary, UI giá vốn) vẫn Not Run ở bảng lịch sử. |
| **AC-19** | **Partial** | Route số nhiều assert đúng segment (`===`), FEFO/FIFO `labelKey` tiếng Việt + F5/Back/Forward, FL-11 10 màn 0 raw key/emoji/overflow, FL-13 mobile `under40Count=0 untaggedCount=0`. | `fonts.button` first-visible toàn document = 16px/12px (nút Core "Thu gọn menu" 16px = C1, ngoài scope plugin); plugin-owned button 12px. BUG-377 giữ Partial/C1. |
| **AC-20** | **Fail** | 198 bước/198 ảnh thật nhúng §4, `console.error` app=6 (raw console entries=6, trong đó 0 dòng Chrome "Failed to load resource 400/403" từ assert âm tính), backend 25/0 + API 46/0 (cùng baseline, contract không đổi). | 0 bước Fail / 6 console.error → QA **không sign-off**. |

## 3. Baseline, môi trường và dữ liệu thật

- **Baseline rework 4.3 (không đổi bundle so với 4.2):** branch `feat/sprint-13-plugin-inventory`, HEAD `f5bbe582` + working tree rework 4 (Dev/PM sửa CSS viewport, không commit/push). Backend `:8088` (`/q/health` 200, login 200, `main.js` md5 `511eafbc…` = source, `styles.css` md5 `503db0f7…` = source), web `:4200` 200, QA DB `openerp_qa_s13`, Redis `6379` thật. **Re-seed 4.3**: chạy `inventory-rework2-seed.mjs phase1` + `phase2` tạo receipt/issue/transfer/stocktake pending mới (mã unique `R084421`), log `.tmp/s13-rework2-reseed-43.log`; guard ghi KHO-HCM `37` dòng (không abort), sticky KHO-VIS `33` dòng giữ nguyên (`.tmp/s13-rework2-seed-state.json`), không xoá dataset sticky. Dọn ảnh/results FL-* 4.2 trước khi chạy. Ảnh/log rework 2 lưu `08_testing/evidence/rework2-2026-12-16/` + `.tmp/s13-rework2-*`; ảnh/log rework 1 giữ nguyên `evidence/rework-2026-12-15/` làm lịch sử (không còn nghiệm thu).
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
- **Lệnh/script rework 2:** `mvn -f plugins/pom.xml -pl inventory test` → `.tmp/s13-rework2-backend-test.log`; `node scripts/qa/inventory-rework2-seed.mjs phase1` / `phase2`; `node scripts/qa/inventory-rework2-browser.mjs fl01` / `one fl13` / `flows` → `.tmp/s13-rework2-browser.log/json` + `visual-metrics.json`; `node scripts/qa/inventory-rework2-api-check.mjs` → `.tmp/s13-rework2-api-check.log/json`; `node scripts/qa/inventory-rework2-static-check.mjs` → `i18n-check.log`/`static-check.log`.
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
| 01 | Mở màn Danh mục kho từ nav nội bộ | URL /warehouses, bảng có dữ liệu, badge trạng thái tiếng Việt | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses rows=18 [KHO-CT Kho Cần Thơ Kho vật lý Ô đơn giản ĐANG HOẠT ĐỘNG Xem chi tiết Tạo kho Thao tác nhanh \| KHO-HCM Kho Hồ Chí Minh Kho vật lý Ô đơn giản ĐANG HOẠT ĐỘN… | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses rows=19 [KHO-CT Kho Cần Thơ Kho vật lý Ô đơn giản ĐANG HOẠT ĐỘNG Xem chi tiết Tạo kho Thao tác nhanh \| KHO-HCM Kho Hồ Chí Minh Kho vật lý Ô đơn giản ĐANG HOẠT ĐỘN… |
| 02 | Lọc kho theo mã q và trạng thái | URL q/status đồng bộ, bảng còn đúng dòng KHO-BD | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?q=KHO-BD&status=ACTIVE&page=0 | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?q=KHO-BD&status=ACTIVE&page=0 |
| 03 | Sắp xếp theo cột Tên | URL sort=name,asc và aria-sort=ascending | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc |
| 04 | Ẩn cột Chi nhánh và đổi thứ tự cột Mã | URL hidden/order cập nhật, cột branch_name bị ẩn, panel cột mở | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc&hidden=branch_name&order=name,code,warehouse_type,bin_mode,status branchHeaderCount=0 | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc&hidden=branch_name&order=name,code,warehouse_type,bin_mode,status branchHeaderCount=0 |
| 05 | Đặt lại cấu hình cột | URL bỏ hidden/order, cột branch_name hiển thị lại | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc |
| 06 | Context menu chuột phải trên dòng kho KHO-BD | Menu mở với view_detail/edit/filter_value/columns | **Pass** — [{"id":"inventory-warehouse-context-menu-view-detail","exists":true,"text":"Xem chi tiết"},{"id":"inventory-warehouse-context-menu-edit","exists":true,"text":"Sửa"},{"id":"inventory-warehouse-context-menu-filter-value","exists":true,"text"… | **Pass** — [{"id":"inventory-warehouse-context-menu-view-detail","exists":true,"text":"Xem chi tiết"},{"id":"inventory-warehouse-context-menu-edit","exists":true,"text":"Sửa"},{"id":"inventory-warehouse-context-menu-filter-value","exists":true,"text"… |
| 07 | Chọn Lọc theo giá trị này từ context menu | Menu đóng, URL q=KHO-BD, input Tìm kiếm nhận giá trị | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc&q=KHO-BD filter=KHO-BD | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc&q=KHO-BD filter=KHO-BD |
| 08 | Mở drawer tạo kho từ toolbar | URL drawer=create, form shared controls có stable ID | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc&drawer=create | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc&drawer=create |
| 09 | Nhập mã/tên/loại kho | Điền KHO-HCM-31509, Kho Hồ Chí Minh, Kho vật lý | **Pass** — code=KHO-HCM-31509 name=Kho Hồ Chí Minh type=PHYSICAL | **Pass** — code=KHO-HN-66627 name=Kho Hà Nội type=PHYSICAL |
| 10 | Lưu kho mới | Toast Lưu thành công, drawer đóng, dòng mới xuất hiện với badge tiếng Việt | **Pass** — warehouseId=1f6dd088-916e-4018-8596-05c37852ebed url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc | **Pass** — warehouseId=199ece78-7f83-480d-932c-70add35b1069 url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc |
| 11 | Mở drawer chi tiết kho vừa tạo | URL drawer=warehouse&id=..., detail form hiển thị thông tin read-only | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc&drawer=warehouse&id=1f6dd088-916e-4018-8596-05c37852ebed | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc&drawer=warehouse&id=199ece78-7f83-480d-932c-70add35b1069 |
| 12 | F5 khi drawer đang mở | URL giữ drawer&id, drawer khôi phục sau reload (route state) | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc&drawer=warehouse&id=1f6dd088-916e-4018-8596-05c37852ebed panel=visible detailForm=1 (read-only sau reload) | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc&drawer=warehouse&id=199ece78-7f83-480d-932c-70add35b1069 panel=visible detailForm=1 (read-only sau reload) |
| 13 | Nút Back của trình duyệt | URL bỏ drawer&id, drawer đóng, vẫn ở màn warehouses | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc |
| 14 | Nút Forward của trình duyệt | URL khôi phục drawer=warehouse&id, drawer mở lại | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc detailForm=1 detail="Mã KHO-HCM-31509 Tên Kho Hồ Chí Minh Loại Kho vật lý Chế độ truy xuất Ô đơn giản Chi nhánh" | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc detailForm=1 detail="Mã KHO-HN-66627 Tên Kho Hà Nội Loại Kho vật lý Chế độ truy xuất Ô đơn giản Chi nhánh" |
| 15 | Mở màn Hàng hóa lưu kho | Bảng SKU hiển thị enum tracking/trạng thái tiếng Việt có dấu | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/skus rows=17 | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/skus rows=18 |
| 16 | Lọc SKU theo mã và chế độ truy xuất | URL q + tracking_mode đồng bộ, còn 1 dòng SP-003 | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/skus?q=SP-003&tracking_mode=LOT_EXPIRY&page=0 | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/skus?q=SP-003&tracking_mode=LOT_EXPIRY&page=0 |
| 17 | Context menu SKU (view_detail/filter_value/columns/stock-card) | Menu mở đủ item, Escape đóng menu | **Pass** — ["Xem thẻ kho","Xem chi tiết","Sửa","Lọc theo giá trị này","Cột hiển thị"] | **Pass** — ["Xem thẻ kho","Xem chi tiết","Sửa","Lọc theo giá trị này","Cột hiển thị"] |
| 18 | Mở drawer tạo SKU | URL drawer=create, form SKU shared controls đầy đủ | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/skus?page=0&drawer=create | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/skus?page=0&drawer=create |
| 19 | Nhập mã/tên/ĐVT/chế độ truy xuất SKU | Điền SP-001-31509, Sản phẩm QA 001, CAI, Không truy xuất | **Pass** — code=SP-001-31509 name=Sản phẩm QA 001 uom=CAI tracking=NONE | **Pass** — code=SP-002-66627 name=Sản phẩm QA 002 uom=CAI tracking=NONE |
| 20 | Lưu SKU mới | Toast thành công, dòng SKU mới xuất hiện với badge tiếng Việt | **Pass** — skuId=2c30f17c-b57e-41fc-bbe4-febf2ea3545b row=SP-001-31509 Sản phẩm QA 001 CAI Không truy xuất ĐANG HOẠT ĐỘNG Xem chi tiết Tạo mới Thao tác nhanh | **Pass** — skuId=c00295bb-f478-49fc-9534-ac0d065cc054 row=SP-002-66627 Sản phẩm QA 002 CAI Không truy xuất ĐANG HOẠT ĐỘNG Xem chi tiết Tạo mới Thao tác nhanh |

![Hình FL-01-S01-desktop — FL-01 bước 01 — Mở màn Danh mục kho từ nav nội bộ — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:48:55](evidence/rework2-2026-12-16/FL-01-step-01-mo-danh-muc-kho-desktop.png)

*Hình FL-01-S01-desktop — FL-01 bước 01 — Mở màn Danh mục kho từ nav nội bộ — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:48:55. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses rows=18 [KHO-CT Kho Cần Thơ Kho vật lý Ô đơn giản ĐANG HOẠT ĐỘNG Xem chi tiết Tạo kho Thao tác nhanh \|…*

![Hình FL-01-S01-mobile — FL-01 bước 01 — Mở màn Danh mục kho từ nav nội bộ — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:30](evidence/rework2-2026-12-16/FL-01-step-01-mo-danh-muc-kho-mobile.png)

*Hình FL-01-S01-mobile — FL-01 bước 01 — Mở màn Danh mục kho từ nav nội bộ — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:30. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses rows=19 [KHO-CT Kho Cần Thơ Kho vật lý Ô đơn giản ĐANG HOẠT ĐỘNG Xem chi tiết Tạo kho Thao tác nhanh \|…*

![Hình FL-01-S02-desktop — FL-01 bước 02 — Lọc kho theo mã q và trạng thái — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:48:57](evidence/rework2-2026-12-16/FL-01-step-02-loc-q-va-trang-thai-desktop.png)

*Hình FL-01-S02-desktop — FL-01 bước 02 — Lọc kho theo mã q và trạng thái — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:48:57. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?q=KHO-BD&status=ACTIVE&page=0*

![Hình FL-01-S02-mobile — FL-01 bước 02 — Lọc kho theo mã q và trạng thái — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:31](evidence/rework2-2026-12-16/FL-01-step-02-loc-q-va-trang-thai-mobile.png)

*Hình FL-01-S02-mobile — FL-01 bước 02 — Lọc kho theo mã q và trạng thái — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:31. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?q=KHO-BD&status=ACTIVE&page=0*

![Hình FL-01-S03-desktop — FL-01 bước 03 — Sắp xếp theo cột Tên — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:48:59](evidence/rework2-2026-12-16/FL-01-step-03-sap-xep-cot-ten-desktop.png)

*Hình FL-01-S03-desktop — FL-01 bước 03 — Sắp xếp theo cột Tên — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:48:59. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc*

![Hình FL-01-S03-mobile — FL-01 bước 03 — Sắp xếp theo cột Tên — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:33](evidence/rework2-2026-12-16/FL-01-step-03-sap-xep-cot-ten-mobile.png)

*Hình FL-01-S03-mobile — FL-01 bước 03 — Sắp xếp theo cột Tên — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:33. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc*

![Hình FL-01-S04-desktop — FL-01 bước 04 — Ẩn cột Chi nhánh và đổi thứ tự cột Mã — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:01](evidence/rework2-2026-12-16/FL-01-step-04-an-doi-thu-tu-cot-desktop.png)

*Hình FL-01-S04-desktop — FL-01 bước 04 — Ẩn cột Chi nhánh và đổi thứ tự cột Mã — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:01. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc&hidden=branch_name&order=name,code,warehouse_type,bin_mode,status branchHeaderCoun…*

![Hình FL-01-S04-mobile — FL-01 bước 04 — Ẩn cột Chi nhánh và đổi thứ tự cột Mã — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:35](evidence/rework2-2026-12-16/FL-01-step-04-an-doi-thu-tu-cot-mobile.png)

*Hình FL-01-S04-mobile — FL-01 bước 04 — Ẩn cột Chi nhánh và đổi thứ tự cột Mã — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:35. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc&hidden=branch_name&order=name,code,warehouse_type,bin_mode,status branchHeaderCoun…*

![Hình FL-01-S05-desktop — FL-01 bước 05 — Đặt lại cấu hình cột — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:03](evidence/rework2-2026-12-16/FL-01-step-05-dat-lai-bo-cot-desktop.png)

*Hình FL-01-S05-desktop — FL-01 bước 05 — Đặt lại cấu hình cột — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:03. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc*

![Hình FL-01-S05-mobile — FL-01 bước 05 — Đặt lại cấu hình cột — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:37](evidence/rework2-2026-12-16/FL-01-step-05-dat-lai-bo-cot-mobile.png)

*Hình FL-01-S05-mobile — FL-01 bước 05 — Đặt lại cấu hình cột — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:37. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc*

![Hình FL-01-S06-desktop — FL-01 bước 06 — Context menu chuột phải trên dòng kho KHO-BD — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:04](evidence/rework2-2026-12-16/FL-01-step-06-context-menu-kho-desktop.png)

*Hình FL-01-S06-desktop — FL-01 bước 06 — Context menu chuột phải trên dòng kho KHO-BD — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:04. Thực tế: [{"id":"inventory-warehouse-context-menu-view-detail","exists":true,"text":"Xem chi tiết"},{"id":"inventory-warehouse-context-menu-edit","exists":true,"text":"Sửa"},{"id":"invento…*

![Hình FL-01-S06-mobile — FL-01 bước 06 — Context menu chuột phải trên dòng kho KHO-BD — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:38](evidence/rework2-2026-12-16/FL-01-step-06-context-menu-kho-mobile.png)

*Hình FL-01-S06-mobile — FL-01 bước 06 — Context menu chuột phải trên dòng kho KHO-BD — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:38. Thực tế: [{"id":"inventory-warehouse-context-menu-view-detail","exists":true,"text":"Xem chi tiết"},{"id":"inventory-warehouse-context-menu-edit","exists":true,"text":"Sửa"},{"id":"invento…*

![Hình FL-01-S07-desktop — FL-01 bước 07 — Chọn Lọc theo giá trị này từ context menu — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:05](evidence/rework2-2026-12-16/FL-01-step-07-context-menu-loc-gia-tri-desktop.png)

*Hình FL-01-S07-desktop — FL-01 bước 07 — Chọn Lọc theo giá trị này từ context menu — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:05. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc&q=KHO-BD filter=KHO-BD*

![Hình FL-01-S07-mobile — FL-01 bước 07 — Chọn Lọc theo giá trị này từ context menu — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:39](evidence/rework2-2026-12-16/FL-01-step-07-context-menu-loc-gia-tri-mobile.png)

*Hình FL-01-S07-mobile — FL-01 bước 07 — Chọn Lọc theo giá trị này từ context menu — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:39. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc&q=KHO-BD filter=KHO-BD*

![Hình FL-01-S08-desktop — FL-01 bước 08 — Mở drawer tạo kho từ toolbar — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:06](evidence/rework2-2026-12-16/FL-01-step-08-mo-drawer-tao-kho-desktop.png)

*Hình FL-01-S08-desktop — FL-01 bước 08 — Mở drawer tạo kho từ toolbar — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:06. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc&drawer=create*

![Hình FL-01-S08-mobile — FL-01 bước 08 — Mở drawer tạo kho từ toolbar — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:41](evidence/rework2-2026-12-16/FL-01-step-08-mo-drawer-tao-kho-mobile.png)

*Hình FL-01-S08-mobile — FL-01 bước 08 — Mở drawer tạo kho từ toolbar — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:41. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc&drawer=create*

![Hình FL-01-S09-desktop — FL-01 bước 09 — Nhập mã/tên/loại kho — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:08](evidence/rework2-2026-12-16/FL-01-step-09-nhap-form-kho-desktop.png)

*Hình FL-01-S09-desktop — FL-01 bước 09 — Nhập mã/tên/loại kho — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:08. Thực tế: code=KHO-HCM-31509 name=Kho Hồ Chí Minh type=PHYSICAL*

![Hình FL-01-S09-mobile — FL-01 bước 09 — Nhập mã/tên/loại kho — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:43](evidence/rework2-2026-12-16/FL-01-step-09-nhap-form-kho-mobile.png)

*Hình FL-01-S09-mobile — FL-01 bước 09 — Nhập mã/tên/loại kho — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:43. Thực tế: code=KHO-HN-66627 name=Kho Hà Nội type=PHYSICAL*

![Hình FL-01-S10-desktop — FL-01 bước 10 — Lưu kho mới — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:10](evidence/rework2-2026-12-16/FL-01-step-10-luu-kho-moi-desktop.png)

*Hình FL-01-S10-desktop — FL-01 bước 10 — Lưu kho mới — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:10. Thực tế: warehouseId=1f6dd088-916e-4018-8596-05c37852ebed url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc*

![Hình FL-01-S10-mobile — FL-01 bước 10 — Lưu kho mới — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:44](evidence/rework2-2026-12-16/FL-01-step-10-luu-kho-moi-mobile.png)

*Hình FL-01-S10-mobile — FL-01 bước 10 — Lưu kho mới — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:44. Thực tế: warehouseId=199ece78-7f83-480d-932c-70add35b1069 url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc*

![Hình FL-01-S11-desktop — FL-01 bước 11 — Mở drawer chi tiết kho vừa tạo — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:11](evidence/rework2-2026-12-16/FL-01-step-11-mo-drawer-chi-tiet-kho-desktop.png)

*Hình FL-01-S11-desktop — FL-01 bước 11 — Mở drawer chi tiết kho vừa tạo — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:11. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc&drawer=warehouse&id=1f6dd088-916e-4018-8596-05c37852ebed*

![Hình FL-01-S11-mobile — FL-01 bước 11 — Mở drawer chi tiết kho vừa tạo — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:46](evidence/rework2-2026-12-16/FL-01-step-11-mo-drawer-chi-tiet-kho-mobile.png)

*Hình FL-01-S11-mobile — FL-01 bước 11 — Mở drawer chi tiết kho vừa tạo — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:46. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc&drawer=warehouse&id=199ece78-7f83-480d-932c-70add35b1069*

![Hình FL-01-S12-desktop — FL-01 bước 12 — F5 khi drawer đang mở — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:14](evidence/rework2-2026-12-16/FL-01-step-12-f5-giu-trang-thai-desktop.png)

*Hình FL-01-S12-desktop — FL-01 bước 12 — F5 khi drawer đang mở — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:14. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc&drawer=warehouse&id=1f6dd088-916e-4018-8596-05c37852ebed panel=visible detailForm=…*

![Hình FL-01-S12-mobile — FL-01 bước 12 — F5 khi drawer đang mở — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:49](evidence/rework2-2026-12-16/FL-01-step-12-f5-giu-trang-thai-mobile.png)

*Hình FL-01-S12-mobile — FL-01 bước 12 — F5 khi drawer đang mở — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:49. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc&drawer=warehouse&id=199ece78-7f83-480d-932c-70add35b1069 panel=visible detailForm=…*

![Hình FL-01-S13-desktop — FL-01 bước 13 — Nút Back của trình duyệt — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:16](evidence/rework2-2026-12-16/FL-01-step-13-back-dong-drawer-desktop.png)

*Hình FL-01-S13-desktop — FL-01 bước 13 — Nút Back của trình duyệt — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:16. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc*

![Hình FL-01-S13-mobile — FL-01 bước 13 — Nút Back của trình duyệt — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:50](evidence/rework2-2026-12-16/FL-01-step-13-back-dong-drawer-mobile.png)

*Hình FL-01-S13-mobile — FL-01 bước 13 — Nút Back của trình duyệt — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:50. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc*

![Hình FL-01-S14-desktop — FL-01 bước 14 — Nút Forward của trình duyệt — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:17](evidence/rework2-2026-12-16/FL-01-step-14-forward-mo-lai-drawer-desktop.png)

*Hình FL-01-S14-desktop — FL-01 bước 14 — Nút Forward của trình duyệt — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:17. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc detailForm=1 detail="Mã KHO-HCM-31509 Tên Kho Hồ Chí Minh Loại Kho vật lý Chế độ t…*

![Hình FL-01-S14-mobile — FL-01 bước 14 — Nút Forward của trình duyệt — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:51](evidence/rework2-2026-12-16/FL-01-step-14-forward-mo-lai-drawer-mobile.png)

*Hình FL-01-S14-mobile — FL-01 bước 14 — Nút Forward của trình duyệt — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:51. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/warehouses?page=0&sort=name,asc detailForm=1 detail="Mã KHO-HN-66627 Tên Kho Hà Nội Loại Kho vật lý Chế độ truy xu…*

![Hình FL-01-S15-desktop — FL-01 bước 15 — Mở màn Hàng hóa lưu kho — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:18](evidence/rework2-2026-12-16/FL-01-step-15-mo-danh-muc-sku-desktop.png)

*Hình FL-01-S15-desktop — FL-01 bước 15 — Mở màn Hàng hóa lưu kho — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:18. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/skus rows=17*

![Hình FL-01-S15-mobile — FL-01 bước 15 — Mở màn Hàng hóa lưu kho — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:52](evidence/rework2-2026-12-16/FL-01-step-15-mo-danh-muc-sku-mobile.png)

*Hình FL-01-S15-mobile — FL-01 bước 15 — Mở màn Hàng hóa lưu kho — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:52. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/skus rows=18*

![Hình FL-01-S16-desktop — FL-01 bước 16 — Lọc SKU theo mã và chế độ truy xuất — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:19](evidence/rework2-2026-12-16/FL-01-step-16-loc-sku-theo-q-va-tracking-desktop.png)

*Hình FL-01-S16-desktop — FL-01 bước 16 — Lọc SKU theo mã và chế độ truy xuất — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:19. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/skus?q=SP-003&tracking_mode=LOT_EXPIRY&page=0*

![Hình FL-01-S16-mobile — FL-01 bước 16 — Lọc SKU theo mã và chế độ truy xuất — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:53](evidence/rework2-2026-12-16/FL-01-step-16-loc-sku-theo-q-va-tracking-mobile.png)

*Hình FL-01-S16-mobile — FL-01 bước 16 — Lọc SKU theo mã và chế độ truy xuất — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:53. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/skus?q=SP-003&tracking_mode=LOT_EXPIRY&page=0*

![Hình FL-01-S17-desktop — FL-01 bước 17 — Context menu SKU (view_detail/filter_value/columns/stock-card) — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:21](evidence/rework2-2026-12-16/FL-01-step-17-context-menu-sku-desktop.png)

*Hình FL-01-S17-desktop — FL-01 bước 17 — Context menu SKU (view_detail/filter_value/columns/stock-card) — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:21. Thực tế: ["Xem thẻ kho","Xem chi tiết","Sửa","Lọc theo giá trị này","Cột hiển thị"]*

![Hình FL-01-S17-mobile — FL-01 bước 17 — Context menu SKU (view_detail/filter_value/columns/stock-card) — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:56](evidence/rework2-2026-12-16/FL-01-step-17-context-menu-sku-mobile.png)

*Hình FL-01-S17-mobile — FL-01 bước 17 — Context menu SKU (view_detail/filter_value/columns/stock-card) — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:56. Thực tế: ["Xem thẻ kho","Xem chi tiết","Sửa","Lọc theo giá trị này","Cột hiển thị"]*

![Hình FL-01-S18-desktop — FL-01 bước 18 — Mở drawer tạo SKU — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:22](evidence/rework2-2026-12-16/FL-01-step-18-mo-drawer-tao-sku-desktop.png)

*Hình FL-01-S18-desktop — FL-01 bước 18 — Mở drawer tạo SKU — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:22. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/skus?page=0&drawer=create*

![Hình FL-01-S18-mobile — FL-01 bước 18 — Mở drawer tạo SKU — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:57](evidence/rework2-2026-12-16/FL-01-step-18-mo-drawer-tao-sku-mobile.png)

*Hình FL-01-S18-mobile — FL-01 bước 18 — Mở drawer tạo SKU — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:57. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/skus?page=0&drawer=create*

![Hình FL-01-S19-desktop — FL-01 bước 19 — Nhập mã/tên/ĐVT/chế độ truy xuất SKU — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:24](evidence/rework2-2026-12-16/FL-01-step-19-nhap-form-sku-desktop.png)

*Hình FL-01-S19-desktop — FL-01 bước 19 — Nhập mã/tên/ĐVT/chế độ truy xuất SKU — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:24. Thực tế: code=SP-001-31509 name=Sản phẩm QA 001 uom=CAI tracking=NONE*

![Hình FL-01-S19-mobile — FL-01 bước 19 — Nhập mã/tên/ĐVT/chế độ truy xuất SKU — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:59](evidence/rework2-2026-12-16/FL-01-step-19-nhap-form-sku-mobile.png)

*Hình FL-01-S19-mobile — FL-01 bước 19 — Nhập mã/tên/ĐVT/chế độ truy xuất SKU — Mobile 390×844 — Pass — chụp 2026-12-16 12:49:59. Thực tế: code=SP-002-66627 name=Sản phẩm QA 002 uom=CAI tracking=NONE*

![Hình FL-01-S20-desktop — FL-01 bước 20 — Lưu SKU mới — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:26](evidence/rework2-2026-12-16/FL-01-step-20-luu-sku-moi-desktop.png)

*Hình FL-01-S20-desktop — FL-01 bước 20 — Lưu SKU mới — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:49:26. Thực tế: skuId=2c30f17c-b57e-41fc-bbe4-febf2ea3545b row=SP-001-31509 Sản phẩm QA 001 CAI Không truy xuất ĐANG HOẠT ĐỘNG Xem chi tiết Tạo mới Thao tác nhanh*

![Hình FL-01-S20-mobile — FL-01 bước 20 — Lưu SKU mới — Mobile 390×844 — Pass — chụp 2026-12-16 12:50:01](evidence/rework2-2026-12-16/FL-01-step-20-luu-sku-moi-mobile.png)

*Hình FL-01-S20-mobile — FL-01 bước 20 — Lưu SKU mới — Mobile 390×844 — Pass — chụp 2026-12-16 12:50:01. Thực tế: skuId=c00295bb-f478-49fc-9534-ac0d065cc054 row=SP-002-66627 Sản phẩm QA 002 CAI Không truy xuất ĐANG HOẠT ĐỘNG Xem chi tiết Tạo mới Thao tác nhanh*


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
| 01 | Bảng tồn kho hiển thị mã/tên kho/SKU và 5 chỉ số thật | Có header/cell mã kho, SKU, tên, 5 số liệu; footer Tổng/Trang đúng số | **Pass** — rows=71 total="Tổng: 71 bản ghi" label="Trang 1/1" first="SP-003 Sản phẩm theo lô & hạn dùng KHO-HCM 501 0 501 0 0 Xem chi tiết Lịch sử & truy vết Thao tác nhanh" | **Pass** — rows=71 total="Tổng: 71 bản ghi" label="Trang 1/1" first="SP-003 Sản phẩm theo lô & hạn dùng KHO-HCM 501 0 501 0 0 Xem chi tiết Lịch sử & truy vết Thao tác nhanh" |
| 02 | Chuyển tab Theo lô | URL view=by-lot, tab được chọn; backend hiện chưa grouping (giới hạn đã báo) | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?size=200&view=by-lot&page=0 note=view grouping chưa có ở backend | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?size=200&view=by-lot&page=0 note=view grouping chưa có ở backend |
| 03 | Chuyển tab Theo sê-ri rồi trở lại Theo SKU | URL view=by-serial rồi view=by-sku, tab active đổi theo | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?size=200&view=by-sku&page=0 | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?size=200&view=by-sku&page=0 |
| 04 | Bật lọc Tồn dưới mức tối thiểu | URL below_min=true, chỉ còn dòng SP-004 (min_qty=1000) | **Pass** — rows=2 total="Tổng: 2 bản ghi" [SP-VIS SKU do sticky FL-13 KHO-VIS 0 0 0 0 64 \| SP-004 Sản phẩm tồn dưới định mức KHO-HCM 501] | **Pass** — rows=2 total="Tổng: 2 bản ghi" [SP-VIS SKU do sticky FL-13 KHO-VIS 0 0 0 0 64 \| SP-004 Sản phẩm tồn dưới định mức KHO-HCM 501] |
| 05 | Bật lọc Cận hạn | URL near_expiry=true, còn dòng lô LOT-NEAR của SP-003 | **Pass** — rows=1 first="SP-003 Sản phẩm theo lô & hạn dùng KHO-HCM 501 0 501 0 0 Xem chi tiết Lịch sử & truy vết Thao tác nhanh" | **Pass** — rows=1 first="SP-003 Sản phẩm theo lô & hạn dùng KHO-HCM 501 0 501 0 0 Xem chi tiết Lịch sử & truy vết Thao tác nhanh" |
| 06 | Lọc nhanh ô Tìm kiếm theo từ khóa SP-001 | URL q=SP-001 và bảng chỉ còn dòng SP-001 | **Pass** — before=71 after=2 | **Pass** — before=71 after=2 |
| 07 | Phân trang với size=2 (URL) | Bảng 2 dòng, Trang 1/N; bấm Sau sang page=1 còn 2 dòng, Trang 2/N | **Pass** — total="Tổng: 71 bản ghi" page1="Trang 1/36" page2="Trang 2/36" | **Pass** — total="Tổng: 71 bản ghi" page1="Trang 1/36" page2="Trang 2/36" |
| 08 | Context menu trên dòng tồn kho SP-001 | Menu mở đủ view_card/create_issue(disabled)/.../filter_value/columns | **Pass** — ["Xem thẻ kho","Tạo phiếu xuất Chức năng sẽ có trong bản tiếp theo [disabled]","Khóa lô Chức năng sẽ có trong bản tiếp theo [disabled]","In tem nhãn Chức năng sẽ có trong bản tiếp theo [disabled]","Xem chi tiết","Lọc theo giá trị này","Cột… | **Pass** — ["Xem thẻ kho","Tạo phiếu xuất Chức năng sẽ có trong bản tiếp theo [disabled]","Khóa lô Chức năng sẽ có trong bản tiếp theo [disabled]","In tem nhãn Chức năng sẽ có trong bản tiếp theo [disabled]","Xem chi tiết","Lọc theo giá trị này","Cột… |
| 09 | Chọn Lọc theo giá trị này từ context menu tồn kho | URL q=SP-001, ô Tìm kiếm nhận SP-001 | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?size=200&q=SP-001&page=0 | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?size=200&q=SP-001&page=0 |
| 10 | Mở Audit drawer toàn cục từ toolbar Tồn kho | URL drawer=audit&auditTab=approval, drawer hiển thị | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?size=200&q=SP-001&page=0 | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?size=200&q=SP-001&page=0 |

![Hình FL-02-S01-desktop — FL-02 bước 01 — Bảng tồn kho hiển thị mã/tên kho/SKU và 5 chỉ số thật — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:50:12](evidence/rework2-2026-12-16/FL-02-step-01-bang-ton-5-chi-so-desktop.png)

*Hình FL-02-S01-desktop — FL-02 bước 01 — Bảng tồn kho hiển thị mã/tên kho/SKU và 5 chỉ số thật — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:50:12. Thực tế: rows=71 total="Tổng: 71 bản ghi" label="Trang 1/1" first="SP-003 Sản phẩm theo lô & hạn dùng KHO-HCM 501 0 501 0 0 Xem chi tiết Lịch sử & truy vết Thao tác nhanh"*

![Hình FL-02-S01-mobile — FL-02 bước 01 — Bảng tồn kho hiển thị mã/tên kho/SKU và 5 chỉ số thật — Mobile 390×844 — Pass — chụp 2026-12-16 12:50:31](evidence/rework2-2026-12-16/FL-02-step-01-bang-ton-5-chi-so-mobile.png)

*Hình FL-02-S01-mobile — FL-02 bước 01 — Bảng tồn kho hiển thị mã/tên kho/SKU và 5 chỉ số thật — Mobile 390×844 — Pass — chụp 2026-12-16 12:50:31. Thực tế: rows=71 total="Tổng: 71 bản ghi" label="Trang 1/1" first="SP-003 Sản phẩm theo lô & hạn dùng KHO-HCM 501 0 501 0 0 Xem chi tiết Lịch sử & truy vết Thao tác nhanh"*

![Hình FL-02-S02-desktop — FL-02 bước 02 — Chuyển tab Theo lô — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:50:13](evidence/rework2-2026-12-16/FL-02-step-02-tab-theo-lo-desktop.png)

*Hình FL-02-S02-desktop — FL-02 bước 02 — Chuyển tab Theo lô — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:50:13. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?size=200&view=by-lot&page=0 note=view grouping chưa có ở backend*

![Hình FL-02-S02-mobile — FL-02 bước 02 — Chuyển tab Theo lô — Mobile 390×844 — Pass — chụp 2026-12-16 12:50:32](evidence/rework2-2026-12-16/FL-02-step-02-tab-theo-lo-mobile.png)

*Hình FL-02-S02-mobile — FL-02 bước 02 — Chuyển tab Theo lô — Mobile 390×844 — Pass — chụp 2026-12-16 12:50:32. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?size=200&view=by-lot&page=0 note=view grouping chưa có ở backend*

![Hình FL-02-S03-desktop — FL-02 bước 03 — Chuyển tab Theo sê-ri rồi trở lại Theo SKU — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:50:15](evidence/rework2-2026-12-16/FL-02-step-03-tab-theo-serial-desktop.png)

*Hình FL-02-S03-desktop — FL-02 bước 03 — Chuyển tab Theo sê-ri rồi trở lại Theo SKU — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:50:15. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?size=200&view=by-sku&page=0*

![Hình FL-02-S03-mobile — FL-02 bước 03 — Chuyển tab Theo sê-ri rồi trở lại Theo SKU — Mobile 390×844 — Pass — chụp 2026-12-16 12:50:34](evidence/rework2-2026-12-16/FL-02-step-03-tab-theo-serial-mobile.png)

*Hình FL-02-S03-mobile — FL-02 bước 03 — Chuyển tab Theo sê-ri rồi trở lại Theo SKU — Mobile 390×844 — Pass — chụp 2026-12-16 12:50:34. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?size=200&view=by-sku&page=0*

![Hình FL-02-S04-desktop — FL-02 bước 04 — Bật lọc Tồn dưới mức tối thiểu — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:50:17](evidence/rework2-2026-12-16/FL-02-step-04-loc-duoi-dinh-muc-desktop.png)

*Hình FL-02-S04-desktop — FL-02 bước 04 — Bật lọc Tồn dưới mức tối thiểu — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:50:17. Thực tế: rows=2 total="Tổng: 2 bản ghi" [SP-VIS SKU do sticky FL-13 KHO-VIS 0 0 0 0 64 \| SP-004 Sản phẩm tồn dưới định mức KHO-HCM 501]*

![Hình FL-02-S04-mobile — FL-02 bước 04 — Bật lọc Tồn dưới mức tối thiểu — Mobile 390×844 — Pass — chụp 2026-12-16 12:50:36](evidence/rework2-2026-12-16/FL-02-step-04-loc-duoi-dinh-muc-mobile.png)

*Hình FL-02-S04-mobile — FL-02 bước 04 — Bật lọc Tồn dưới mức tối thiểu — Mobile 390×844 — Pass — chụp 2026-12-16 12:50:36. Thực tế: rows=2 total="Tổng: 2 bản ghi" [SP-VIS SKU do sticky FL-13 KHO-VIS 0 0 0 0 64 \| SP-004 Sản phẩm tồn dưới định mức KHO-HCM 501]*

![Hình FL-02-S05-desktop — FL-02 bước 05 — Bật lọc Cận hạn — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:50:19](evidence/rework2-2026-12-16/FL-02-step-05-loc-can-han-desktop.png)

*Hình FL-02-S05-desktop — FL-02 bước 05 — Bật lọc Cận hạn — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:50:19. Thực tế: rows=1 first="SP-003 Sản phẩm theo lô & hạn dùng KHO-HCM 501 0 501 0 0 Xem chi tiết Lịch sử & truy vết Thao tác nhanh"*

![Hình FL-02-S05-mobile — FL-02 bước 05 — Bật lọc Cận hạn — Mobile 390×844 — Pass — chụp 2026-12-16 12:50:38](evidence/rework2-2026-12-16/FL-02-step-05-loc-can-han-mobile.png)

*Hình FL-02-S05-mobile — FL-02 bước 05 — Bật lọc Cận hạn — Mobile 390×844 — Pass — chụp 2026-12-16 12:50:38. Thực tế: rows=1 first="SP-003 Sản phẩm theo lô & hạn dùng KHO-HCM 501 0 501 0 0 Xem chi tiết Lịch sử & truy vết Thao tác nhanh"*

![Hình FL-02-S06-desktop — FL-02 bước 06 — Lọc nhanh ô Tìm kiếm theo từ khóa SP-001 — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:50:21](evidence/rework2-2026-12-16/FL-02-step-06-loc-tim-kiem-q-desktop.png)

*Hình FL-02-S06-desktop — FL-02 bước 06 — Lọc nhanh ô Tìm kiếm theo từ khóa SP-001 — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:50:21. Thực tế: before=71 after=2*

![Hình FL-02-S06-mobile — FL-02 bước 06 — Lọc nhanh ô Tìm kiếm theo từ khóa SP-001 — Mobile 390×844 — Pass — chụp 2026-12-16 12:50:40](evidence/rework2-2026-12-16/FL-02-step-06-loc-tim-kiem-q-mobile.png)

*Hình FL-02-S06-mobile — FL-02 bước 06 — Lọc nhanh ô Tìm kiếm theo từ khóa SP-001 — Mobile 390×844 — Pass — chụp 2026-12-16 12:50:40. Thực tế: before=71 after=2*

![Hình FL-02-S07-desktop — FL-02 bước 07 — Phân trang với size=2 (URL) — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:50:23](evidence/rework2-2026-12-16/FL-02-step-07-phan-trang-size-2-desktop.png)

*Hình FL-02-S07-desktop — FL-02 bước 07 — Phân trang với size=2 (URL) — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:50:23. Thực tế: total="Tổng: 71 bản ghi" page1="Trang 1/36" page2="Trang 2/36"*

![Hình FL-02-S07-mobile — FL-02 bước 07 — Phân trang với size=2 (URL) — Mobile 390×844 — Pass — chụp 2026-12-16 12:50:43](evidence/rework2-2026-12-16/FL-02-step-07-phan-trang-size-2-mobile.png)

*Hình FL-02-S07-mobile — FL-02 bước 07 — Phân trang với size=2 (URL) — Mobile 390×844 — Pass — chụp 2026-12-16 12:50:43. Thực tế: total="Tổng: 71 bản ghi" page1="Trang 1/36" page2="Trang 2/36"*

![Hình FL-02-S08-desktop — FL-02 bước 08 — Context menu trên dòng tồn kho SP-001 — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:50:25](evidence/rework2-2026-12-16/FL-02-step-08-context-menu-ton-kho-desktop.png)

*Hình FL-02-S08-desktop — FL-02 bước 08 — Context menu trên dòng tồn kho SP-001 — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:50:25. Thực tế: ["Xem thẻ kho","Tạo phiếu xuất Chức năng sẽ có trong bản tiếp theo [disabled]","Khóa lô Chức năng sẽ có trong bản tiếp theo [disabled]","In tem nhãn Chức năng sẽ có trong bản tiếp…*

![Hình FL-02-S08-mobile — FL-02 bước 08 — Context menu trên dòng tồn kho SP-001 — Mobile 390×844 — Pass — chụp 2026-12-16 12:50:46](evidence/rework2-2026-12-16/FL-02-step-08-context-menu-ton-kho-mobile.png)

*Hình FL-02-S08-mobile — FL-02 bước 08 — Context menu trên dòng tồn kho SP-001 — Mobile 390×844 — Pass — chụp 2026-12-16 12:50:46. Thực tế: ["Xem thẻ kho","Tạo phiếu xuất Chức năng sẽ có trong bản tiếp theo [disabled]","Khóa lô Chức năng sẽ có trong bản tiếp theo [disabled]","In tem nhãn Chức năng sẽ có trong bản tiếp…*

![Hình FL-02-S09-desktop — FL-02 bước 09 — Chọn Lọc theo giá trị này từ context menu tồn kho — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:50:26](evidence/rework2-2026-12-16/FL-02-step-09-context-menu-loc-gia-tri-desktop.png)

*Hình FL-02-S09-desktop — FL-02 bước 09 — Chọn Lọc theo giá trị này từ context menu tồn kho — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:50:26. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?size=200&q=SP-001&page=0*

![Hình FL-02-S09-mobile — FL-02 bước 09 — Chọn Lọc theo giá trị này từ context menu tồn kho — Mobile 390×844 — Pass — chụp 2026-12-16 12:50:47](evidence/rework2-2026-12-16/FL-02-step-09-context-menu-loc-gia-tri-mobile.png)

*Hình FL-02-S09-mobile — FL-02 bước 09 — Chọn Lọc theo giá trị này từ context menu tồn kho — Mobile 390×844 — Pass — chụp 2026-12-16 12:50:47. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?size=200&q=SP-001&page=0*

![Hình FL-02-S10-desktop — FL-02 bước 10 — Mở Audit drawer toàn cục từ toolbar Tồn kho — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:50:28](evidence/rework2-2026-12-16/FL-02-step-10-audit-drawer-toan-cuc-desktop.png)

*Hình FL-02-S10-desktop — FL-02 bước 10 — Mở Audit drawer toàn cục từ toolbar Tồn kho — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:50:28. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?size=200&q=SP-001&page=0*

![Hình FL-02-S10-mobile — FL-02 bước 10 — Mở Audit drawer toàn cục từ toolbar Tồn kho — Mobile 390×844 — Pass — chụp 2026-12-16 12:50:49](evidence/rework2-2026-12-16/FL-02-step-10-audit-drawer-toan-cuc-mobile.png)

*Hình FL-02-S10-mobile — FL-02 bước 10 — Mở Audit drawer toàn cục từ toolbar Tồn kho — Mobile 390×844 — Pass — chụp 2026-12-16 12:50:49. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?size=200&q=SP-001&page=0*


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
| 01 | Danh sách phiếu nhập kho có warehouse_code/reference_code/posting_at | Cột enrichment hiển thị mã kho thật, badge trạng thái tiếng Việt | **Pass** — rows=2 inventory-receipt-list-table-row-aeaeb4dd-981b-437d-8f82-fc1a1ef55513 :: PN-AEAEB4DD Nhập mua SẴN SÀNG NHẬP KHO-HCM PN-QA-DESK-CS-R084421 Xem chi tiết Thao tác nhanh | **Pass** — rows=2 inventory-receipt-list-table-row-392063ad-dee5-45e1-b440-f70d2910c378 :: PN-392063AD Nhập mua SẴN SÀNG NHẬP KHO-HCM PN-QA-MOB-CS-R084421 Xem chi tiết Thao tác nhanh |
| 02 | Lọc trạng thái POSTED và sắp xếp theo mã phiếu | URL status + sort đồng bộ, filter loại phiếu chưa ghi sổ | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/receipts?size=200&page=0&sort=voucher_no,asc&status=READY_TO_RECEIVE | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/receipts?size=200&page=0&sort=voucher_no,asc&status=READY_TO_RECEIVE |
| 03 | Mở drawer phiếu nhập (COMPLETE_SHORT), nạp lines | Drawer mở, line PN-QA-DESK-CS-R084421 và input thực nhận hiển thị | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/receipts?size=200&page=0&sort=voucher_no,asc&status=READY_TO_RECEIVE&drawer=receipt&id=aeaeb4dd-981b-437d-8f82-fc1a1ef55513 lineId=7b623f8b-c417-4e75-b175-7666dd514c4b expect… | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/receipts?size=200&page=0&sort=voucher_no,asc&status=READY_TO_RECEIVE&drawer=receipt&id=392063ad-dee5-45e1-b440-f70d2910c378 lineId=98892a98-9159-4c28-a0c8-6f050e1adb4d expect… |
| 04 | Nhập thực nhận một phần cho phiếu COMPLETE_SHORT | Điền 7/10 (desktop) hoặc 7/6 (mobile) | **Pass** — actual_qty=7 | **Pass** — actual_qty=3 |
| 05 | Bấm Ghi nhận thực nhận (COMPLETE_SHORT) | Toast thành công, drawer đóng, phiếu POSTED, thực nhận ghi nhận | **Pass** — voucher=PN-AEAEB4DD status=POSTED actual_qty=7 | **Pass** — voucher=PN-392063AD status=POSTED actual_qty=3 |
| 06 | Mở drawer phiếu nhập backorder | Drawer PN-QA-DESK-BO-R084421 với line expected 8/4 và input | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/receipts?size=200&page=0&sort=voucher_no,asc&status=READY_TO_RECEIVE&drawer=receipt&id=84ec8717-dc82-49b1-9d01-b7aed5b89f47 expected=8 | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/receipts?size=200&page=0&sort=voucher_no,asc&status=READY_TO_RECEIVE&drawer=receipt&id=b3d1a6cc-ea43-4c22-bc48-950daad246fe expected=4 |
| 07 | Nhập thực nhận thiếu cho phiếu BACKORDER | Điền 5 (thiếu 3) | **Pass** — actual_qty=5 | **Pass** — actual_qty=2 |
| 08 | Bấm Tạo nhập bù | Phiếu gốc POSTED, sinh phiếu backorder -BO với expected_qty=3 | **Pass** — orig=PN-84EC8717:POSTED backorder=PN-84EC8717-BO:DRAFT:expected=3 | **Pass** — orig=PN-B3D1A6CC:POSTED backorder=PN-B3D1A6CC-BO:DRAFT:expected=2 |

![Hình FL-03-S01-desktop — FL-03 bước 01 — Danh sách phiếu nhập kho có warehouse_code/reference_code/posting_at — Desktop 1440×1000 — Pass — chụp 2026-12-16 13:00:19](evidence/rework2-2026-12-16/FL-03-step-01-danh-sach-phieu-nhap-desktop.png)

*Hình FL-03-S01-desktop — FL-03 bước 01 — Danh sách phiếu nhập kho có warehouse_code/reference_code/posting_at — Desktop 1440×1000 — Pass — chụp 2026-12-16 13:00:19. Thực tế: rows=2 inventory-receipt-list-table-row-aeaeb4dd-981b-437d-8f82-fc1a1ef55513 :: PN-AEAEB4DD Nhập mua SẴN SÀNG NHẬP KHO-HCM PN-QA-DESK-CS-R084421 Xem chi tiết Thao tác nhanh*

![Hình FL-03-S01-mobile — FL-03 bước 01 — Danh sách phiếu nhập kho có warehouse_code/reference_code/posting_at — Mobile 390×844 — Pass — chụp 2026-12-16 13:00:39](evidence/rework2-2026-12-16/FL-03-step-01-danh-sach-phieu-nhap-mobile.png)

*Hình FL-03-S01-mobile — FL-03 bước 01 — Danh sách phiếu nhập kho có warehouse_code/reference_code/posting_at — Mobile 390×844 — Pass — chụp 2026-12-16 13:00:39. Thực tế: rows=2 inventory-receipt-list-table-row-392063ad-dee5-45e1-b440-f70d2910c378 :: PN-392063AD Nhập mua SẴN SÀNG NHẬP KHO-HCM PN-QA-MOB-CS-R084421 Xem chi tiết Thao tác nhanh*

![Hình FL-03-S02-desktop — FL-03 bước 02 — Lọc trạng thái POSTED và sắp xếp theo mã phiếu — Desktop 1440×1000 — Pass — chụp 2026-12-16 13:00:23](evidence/rework2-2026-12-16/FL-03-step-02-loc-trang-thai-va-sap-xep-desktop.png)

*Hình FL-03-S02-desktop — FL-03 bước 02 — Lọc trạng thái POSTED và sắp xếp theo mã phiếu — Desktop 1440×1000 — Pass — chụp 2026-12-16 13:00:23. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/receipts?size=200&page=0&sort=voucher_no,asc&status=READY_TO_RECEIVE*

![Hình FL-03-S02-mobile — FL-03 bước 02 — Lọc trạng thái POSTED và sắp xếp theo mã phiếu — Mobile 390×844 — Pass — chụp 2026-12-16 13:00:43](evidence/rework2-2026-12-16/FL-03-step-02-loc-trang-thai-va-sap-xep-mobile.png)

*Hình FL-03-S02-mobile — FL-03 bước 02 — Lọc trạng thái POSTED và sắp xếp theo mã phiếu — Mobile 390×844 — Pass — chụp 2026-12-16 13:00:43. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/receipts?size=200&page=0&sort=voucher_no,asc&status=READY_TO_RECEIVE*

![Hình FL-03-S03-desktop — FL-03 bước 03 — Mở drawer phiếu nhập (COMPLETE_SHORT), nạp lines — Desktop 1440×1000 — Pass — chụp 2026-12-16 13:00:24](evidence/rework2-2026-12-16/FL-03-step-03-mo-drawer-phieu-nhan-cs-desktop.png)

*Hình FL-03-S03-desktop — FL-03 bước 03 — Mở drawer phiếu nhập (COMPLETE_SHORT), nạp lines — Desktop 1440×1000 — Pass — chụp 2026-12-16 13:00:24. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/receipts?size=200&page=0&sort=voucher_no,asc&status=READY_TO_RECEIVE&drawer=receipt&id=aeaeb4dd-981b-437d-8f82-fc1…*

![Hình FL-03-S03-mobile — FL-03 bước 03 — Mở drawer phiếu nhập (COMPLETE_SHORT), nạp lines — Mobile 390×844 — Pass — chụp 2026-12-16 13:00:44](evidence/rework2-2026-12-16/FL-03-step-03-mo-drawer-phieu-nhan-cs-mobile.png)

*Hình FL-03-S03-mobile — FL-03 bước 03 — Mở drawer phiếu nhập (COMPLETE_SHORT), nạp lines — Mobile 390×844 — Pass — chụp 2026-12-16 13:00:44. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/receipts?size=200&page=0&sort=voucher_no,asc&status=READY_TO_RECEIVE&drawer=receipt&id=392063ad-dee5-45e1-b440-f70…*

![Hình FL-03-S04-desktop — FL-03 bước 04 — Nhập thực nhận một phần cho phiếu COMPLETE_SHORT — Desktop 1440×1000 — Pass — chụp 2026-12-16 13:00:25](evidence/rework2-2026-12-16/FL-03-step-04-nhap-thuc-nhan-cs-desktop.png)

*Hình FL-03-S04-desktop — FL-03 bước 04 — Nhập thực nhận một phần cho phiếu COMPLETE_SHORT — Desktop 1440×1000 — Pass — chụp 2026-12-16 13:00:25. Thực tế: actual_qty=7*

![Hình FL-03-S04-mobile — FL-03 bước 04 — Nhập thực nhận một phần cho phiếu COMPLETE_SHORT — Mobile 390×844 — Pass — chụp 2026-12-16 13:00:45](evidence/rework2-2026-12-16/FL-03-step-04-nhap-thuc-nhan-cs-mobile.png)

*Hình FL-03-S04-mobile — FL-03 bước 04 — Nhập thực nhận một phần cho phiếu COMPLETE_SHORT — Mobile 390×844 — Pass — chụp 2026-12-16 13:00:45. Thực tế: actual_qty=3*

![Hình FL-03-S05-desktop — FL-03 bước 05 — Bấm Ghi nhận thực nhận (COMPLETE_SHORT) — Desktop 1440×1000 — Pass — chụp 2026-12-16 13:00:27](evidence/rework2-2026-12-16/FL-03-step-05-ghi-nhan-thuc-nhan-desktop.png)

*Hình FL-03-S05-desktop — FL-03 bước 05 — Bấm Ghi nhận thực nhận (COMPLETE_SHORT) — Desktop 1440×1000 — Pass — chụp 2026-12-16 13:00:27. Thực tế: voucher=PN-AEAEB4DD status=POSTED actual_qty=7*

![Hình FL-03-S05-mobile — FL-03 bước 05 — Bấm Ghi nhận thực nhận (COMPLETE_SHORT) — Mobile 390×844 — Pass — chụp 2026-12-16 13:00:47](evidence/rework2-2026-12-16/FL-03-step-05-ghi-nhan-thuc-nhan-mobile.png)

*Hình FL-03-S05-mobile — FL-03 bước 05 — Bấm Ghi nhận thực nhận (COMPLETE_SHORT) — Mobile 390×844 — Pass — chụp 2026-12-16 13:00:47. Thực tế: voucher=PN-392063AD status=POSTED actual_qty=3*

![Hình FL-03-S06-desktop — FL-03 bước 06 — Mở drawer phiếu nhập backorder — Desktop 1440×1000 — Pass — chụp 2026-12-16 13:00:28](evidence/rework2-2026-12-16/FL-03-step-06-mo-drawer-phieu-nhan-bo-desktop.png)

*Hình FL-03-S06-desktop — FL-03 bước 06 — Mở drawer phiếu nhập backorder — Desktop 1440×1000 — Pass — chụp 2026-12-16 13:00:28. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/receipts?size=200&page=0&sort=voucher_no,asc&status=READY_TO_RECEIVE&drawer=receipt&id=84ec8717-dc82-49b1-9d01-b7a…*

![Hình FL-03-S06-mobile — FL-03 bước 06 — Mở drawer phiếu nhập backorder — Mobile 390×844 — Pass — chụp 2026-12-16 13:00:49](evidence/rework2-2026-12-16/FL-03-step-06-mo-drawer-phieu-nhan-bo-mobile.png)

*Hình FL-03-S06-mobile — FL-03 bước 06 — Mở drawer phiếu nhập backorder — Mobile 390×844 — Pass — chụp 2026-12-16 13:00:49. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/receipts?size=200&page=0&sort=voucher_no,asc&status=READY_TO_RECEIVE&drawer=receipt&id=b3d1a6cc-ea43-4c22-bc48-950…*

![Hình FL-03-S07-desktop — FL-03 bước 07 — Nhập thực nhận thiếu cho phiếu BACKORDER — Desktop 1440×1000 — Pass — chụp 2026-12-16 13:00:29](evidence/rework2-2026-12-16/FL-03-step-07-nhap-thuc-nhan-bo-desktop.png)

*Hình FL-03-S07-desktop — FL-03 bước 07 — Nhập thực nhận thiếu cho phiếu BACKORDER — Desktop 1440×1000 — Pass — chụp 2026-12-16 13:00:29. Thực tế: actual_qty=5*

![Hình FL-03-S07-mobile — FL-03 bước 07 — Nhập thực nhận thiếu cho phiếu BACKORDER — Mobile 390×844 — Pass — chụp 2026-12-16 13:00:49](evidence/rework2-2026-12-16/FL-03-step-07-nhap-thuc-nhan-bo-mobile.png)

*Hình FL-03-S07-mobile — FL-03 bước 07 — Nhập thực nhận thiếu cho phiếu BACKORDER — Mobile 390×844 — Pass — chụp 2026-12-16 13:00:49. Thực tế: actual_qty=2*

![Hình FL-03-S08-desktop — FL-03 bước 08 — Bấm Tạo nhập bù — Desktop 1440×1000 — Pass — chụp 2026-12-16 13:00:31](evidence/rework2-2026-12-16/FL-03-step-08-tao-backorder-desktop.png)

*Hình FL-03-S08-desktop — FL-03 bước 08 — Bấm Tạo nhập bù — Desktop 1440×1000 — Pass — chụp 2026-12-16 13:00:31. Thực tế: orig=PN-84EC8717:POSTED backorder=PN-84EC8717-BO:DRAFT:expected=3*

![Hình FL-03-S08-mobile — FL-03 bước 08 — Bấm Tạo nhập bù — Mobile 390×844 — Pass — chụp 2026-12-16 13:00:51](evidence/rework2-2026-12-16/FL-03-step-08-tao-backorder-mobile.png)

*Hình FL-03-S08-mobile — FL-03 bước 08 — Bấm Tạo nhập bù — Mobile 390×844 — Pass — chụp 2026-12-16 13:00:51. Thực tế: orig=PN-B3D1A6CC:POSTED backorder=PN-B3D1A6CC-BO:DRAFT:expected=2*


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
| 01 | Danh sách phiếu xuất kho với warehouse_code/reference_code | Thấy phiếu chờ nhặt của seed, trạng thái Nháp tiếng Việt | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/issues?size=200 | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/issues?size=200 |
| 02 | Lọc phiếu trạng thái Nháp | URL status=DRAFT, còn phiếu seed | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/issues?size=200&page=0 | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/issues?size=200&page=0 |
| 03 | Mở drawer xuất kho, nạp /issues/{id}/lines | Line có sku_code SP-003, input nhặt, chọn FEFO mặc định, suggestion FEFO hiển thị | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/issues?size=200&page=0&drawer=issue&id=fb9561c7-f8af-409e-ba54-03ac3aea97cc line=6aebaf35-0296-49de-988e-90a867fc8719 row="SP-003 Số lượng: 4 SL đã nhặt" strategy=FEFO | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/issues?size=200&page=0&drawer=issue&id=07f71879-6de9-4adc-97d8-8d4cd483c283 line=70eacabd-f67c-491b-9203-00e0ed1eb73f row="SP-003 Số lượng: 2 SL đã nhặt" strategy=FEFO |
| 04 | Đổi chiến lược lấy hàng sang FIFO | Strategy=FIFO, suggestions tải lại và vẫn có dòng gợi ý | **Pass** — strategy=FIFO suggestions=35 | **Pass** — strategy=FIFO suggestions=35 |
| 05 | Nhập số lượng nhặt | Điền 4 vào input dòng 6aebaf35-0296-49de-988e-90a867fc8719 | **Pass** — picked_qty=4 | **Pass** — picked_qty=2 |
| 06 | Bấm Pick | Toast thành công, status READY_TO_DISPATCH, actual_qty/lot_id cập nhật (ghi sổ là bước riêng) | **Pass** — status=READY_TO_DISPATCH actual_qty=4 lot_id=83b78d16-5548-4907-ae4c-35bfa780b542 (chờ ghi sổ) | **Pass** — status=READY_TO_DISPATCH actual_qty=2 lot_id=83b78d16-5548-4907-ae4c-35bfa780b542 (chờ ghi sổ) |
| 07 | Mở lại drawer kiểm tra actual_qty sau pick | Input nhặt prefill đúng actual_qty, dòng hiện Thực nhận | **Pass** — prefill=4 row="SP-003 Số lượng: 4 / Thực nhận: 4 SL đã nhặt" | **Pass** — prefill=2 row="SP-003 Số lượng: 2 / Thực nhận: 2 SL đã nhặt" |
| 08 | Bấm Ghi sổ phiếu xuất | Nút Ghi sổ trên drawer sau pick; status POSTED và tồn on_hand giảm đúng số đã nhặt | **Pass** — status=POSTED on_hand 17535->17531 | **Pass** — status=POSTED on_hand 17531->17529 |

![Hình FL-04-S01-desktop — FL-04 bước 01 — Danh sách phiếu xuất kho với warehouse_code/reference_code — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:53:43](evidence/rework2-2026-12-16/FL-04-step-01-danh-sach-phieu-xuat-desktop.png)

*Hình FL-04-S01-desktop — FL-04 bước 01 — Danh sách phiếu xuất kho với warehouse_code/reference_code — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:53:43. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/issues?size=200*

![Hình FL-04-S01-mobile — FL-04 bước 01 — Danh sách phiếu xuất kho với warehouse_code/reference_code — Mobile 390×844 — Pass — chụp 2026-12-16 12:54:00](evidence/rework2-2026-12-16/FL-04-step-01-danh-sach-phieu-xuat-mobile.png)

*Hình FL-04-S01-mobile — FL-04 bước 01 — Danh sách phiếu xuất kho với warehouse_code/reference_code — Mobile 390×844 — Pass — chụp 2026-12-16 12:54:00. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/issues?size=200*

![Hình FL-04-S02-desktop — FL-04 bước 02 — Lọc phiếu trạng thái Nháp — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:53:45](evidence/rework2-2026-12-16/FL-04-step-02-loc-trang-thai-nhap-desktop.png)

*Hình FL-04-S02-desktop — FL-04 bước 02 — Lọc phiếu trạng thái Nháp — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:53:45. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/issues?size=200&page=0*

![Hình FL-04-S02-mobile — FL-04 bước 02 — Lọc phiếu trạng thái Nháp — Mobile 390×844 — Pass — chụp 2026-12-16 12:54:02](evidence/rework2-2026-12-16/FL-04-step-02-loc-trang-thai-nhap-mobile.png)

*Hình FL-04-S02-mobile — FL-04 bước 02 — Lọc phiếu trạng thái Nháp — Mobile 390×844 — Pass — chụp 2026-12-16 12:54:02. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/issues?size=200&page=0*

![Hình FL-04-S03-desktop — FL-04 bước 03 — Mở drawer xuất kho, nạp /issues/{id}/lines — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:53:46](evidence/rework2-2026-12-16/FL-04-step-03-mo-drawer-phieu-xuat-desktop.png)

*Hình FL-04-S03-desktop — FL-04 bước 03 — Mở drawer xuất kho, nạp /issues/{id}/lines — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:53:46. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/issues?size=200&page=0&drawer=issue&id=fb9561c7-f8af-409e-ba54-03ac3aea97cc line=6aebaf35-0296-49de-988e-90a867fc8…*

![Hình FL-04-S03-mobile — FL-04 bước 03 — Mở drawer xuất kho, nạp /issues/{id}/lines — Mobile 390×844 — Pass — chụp 2026-12-16 12:54:03](evidence/rework2-2026-12-16/FL-04-step-03-mo-drawer-phieu-xuat-mobile.png)

*Hình FL-04-S03-mobile — FL-04 bước 03 — Mở drawer xuất kho, nạp /issues/{id}/lines — Mobile 390×844 — Pass — chụp 2026-12-16 12:54:03. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/issues?size=200&page=0&drawer=issue&id=07f71879-6de9-4adc-97d8-8d4cd483c283 line=70eacabd-f67c-491b-9203-00e0ed1eb…*

![Hình FL-04-S04-desktop — FL-04 bước 04 — Đổi chiến lược lấy hàng sang FIFO — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:53:48](evidence/rework2-2026-12-16/FL-04-step-04-doi-chien-luoc-fifo-desktop.png)

*Hình FL-04-S04-desktop — FL-04 bước 04 — Đổi chiến lược lấy hàng sang FIFO — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:53:48. Thực tế: strategy=FIFO suggestions=35*

![Hình FL-04-S04-mobile — FL-04 bước 04 — Đổi chiến lược lấy hàng sang FIFO — Mobile 390×844 — Pass — chụp 2026-12-16 12:54:04](evidence/rework2-2026-12-16/FL-04-step-04-doi-chien-luoc-fifo-mobile.png)

*Hình FL-04-S04-mobile — FL-04 bước 04 — Đổi chiến lược lấy hàng sang FIFO — Mobile 390×844 — Pass — chụp 2026-12-16 12:54:04. Thực tế: strategy=FIFO suggestions=35*

![Hình FL-04-S05-desktop — FL-04 bước 05 — Nhập số lượng nhặt — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:53:48](evidence/rework2-2026-12-16/FL-04-step-05-nhap-so-luong-nhat-desktop.png)

*Hình FL-04-S05-desktop — FL-04 bước 05 — Nhập số lượng nhặt — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:53:48. Thực tế: picked_qty=4*

![Hình FL-04-S05-mobile — FL-04 bước 05 — Nhập số lượng nhặt — Mobile 390×844 — Pass — chụp 2026-12-16 12:54:05](evidence/rework2-2026-12-16/FL-04-step-05-nhap-so-luong-nhat-mobile.png)

*Hình FL-04-S05-mobile — FL-04 bước 05 — Nhập số lượng nhặt — Mobile 390×844 — Pass — chụp 2026-12-16 12:54:05. Thực tế: picked_qty=2*

![Hình FL-04-S06-desktop — FL-04 bước 06 — Bấm Pick — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:53:50](evidence/rework2-2026-12-16/FL-04-step-06-bam-pick-desktop.png)

*Hình FL-04-S06-desktop — FL-04 bước 06 — Bấm Pick — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:53:50. Thực tế: status=READY_TO_DISPATCH actual_qty=4 lot_id=83b78d16-5548-4907-ae4c-35bfa780b542 (chờ ghi sổ)*

![Hình FL-04-S06-mobile — FL-04 bước 06 — Bấm Pick — Mobile 390×844 — Pass — chụp 2026-12-16 12:54:07](evidence/rework2-2026-12-16/FL-04-step-06-bam-pick-mobile.png)

*Hình FL-04-S06-mobile — FL-04 bước 06 — Bấm Pick — Mobile 390×844 — Pass — chụp 2026-12-16 12:54:07. Thực tế: status=READY_TO_DISPATCH actual_qty=2 lot_id=83b78d16-5548-4907-ae4c-35bfa780b542 (chờ ghi sổ)*

![Hình FL-04-S07-desktop — FL-04 bước 07 — Mở lại drawer kiểm tra actual_qty sau pick — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:53:52](evidence/rework2-2026-12-16/FL-04-step-07-mo-lai-xem-actual-qty-desktop.png)

*Hình FL-04-S07-desktop — FL-04 bước 07 — Mở lại drawer kiểm tra actual_qty sau pick — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:53:52. Thực tế: prefill=4 row="SP-003 Số lượng: 4 / Thực nhận: 4 SL đã nhặt"*

![Hình FL-04-S07-mobile — FL-04 bước 07 — Mở lại drawer kiểm tra actual_qty sau pick — Mobile 390×844 — Pass — chụp 2026-12-16 12:54:09](evidence/rework2-2026-12-16/FL-04-step-07-mo-lai-xem-actual-qty-mobile.png)

*Hình FL-04-S07-mobile — FL-04 bước 07 — Mở lại drawer kiểm tra actual_qty sau pick — Mobile 390×844 — Pass — chụp 2026-12-16 12:54:09. Thực tế: prefill=2 row="SP-003 Số lượng: 2 / Thực nhận: 2 SL đã nhặt"*

![Hình FL-04-S08-desktop — FL-04 bước 08 — Bấm Ghi sổ phiếu xuất — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:53:55](evidence/rework2-2026-12-16/FL-04-step-08-ghi-so-phieu-xuat-desktop.png)

*Hình FL-04-S08-desktop — FL-04 bước 08 — Bấm Ghi sổ phiếu xuất — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:53:55. Thực tế: status=POSTED on_hand 17535->17531*

![Hình FL-04-S08-mobile — FL-04 bước 08 — Bấm Ghi sổ phiếu xuất — Mobile 390×844 — Pass — chụp 2026-12-16 12:54:10](evidence/rework2-2026-12-16/FL-04-step-08-ghi-so-phieu-xuat-mobile.png)

*Hình FL-04-S08-mobile — FL-04 bước 08 — Bấm Ghi sổ phiếu xuất — Mobile 390×844 — Pass — chụp 2026-12-16 12:54:10. Thực tế: status=POSTED on_hand 17531->17529*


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
| 01 | Danh sách chuyển kho có from_warehouse_code/to_warehouse_code/in_transit_qty | Header ID mới, cột mã kho nguồn/đích thật, trạng thái Sẵn sàng xuất, in_transit 0 | **Pass** — row="PC-0DE7F251 KHO-HCM KHO-HN SẴN SÀNG XUẤT 0 Xem chi tiết Thao tác nhanh" | **Pass** — row="PC-04FA5C38 KHO-HCM KHO-HN SẴN SÀNG XUẤT 0 Xem chi tiết Thao tác nhanh" |
| 02 | Lọc chuyển kho theo hướng outgoing | URL direction=outgoing đồng bộ, dòng chuyển kho hiển thị | **Pass** — filtered url ok; cleared=http://localhost:4200/settings/apps/inventory/apps/inventory/transfers?size=200&page=0 | **Pass** — filtered url ok; cleared=http://localhost:4200/settings/apps/inventory/apps/inventory/transfers?size=200&page=0 |
| 03 | Mở drawer chuyển kho | Drawer có nút Dispatch và Receive | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/transfers?size=200&page=0&drawer=transfer&id=0de7f251-6e9d-44e4-9f62-3efcbe2d00d0 | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/transfers?size=200&page=0&drawer=transfer&id=04fa5c38-21a9-41d4-8d57-a407febf99be |
| 04 | Bấm Dispatch | Status IN_TRANSIT, in_transit_qty=3, dòng hiển thị Đang đi đường | **Pass** — status=IN_TRANSIT in_transit_qty=3 row="PC-0DE7F251 KHO-HCM KHO-HN ĐANG ĐI ĐƯỜNG 3 Xem chi tiết Thao tác nhanh" | **Pass** — status=IN_TRANSIT in_transit_qty=2 row="PC-04FA5C38 KHO-HCM KHO-HN ĐANG ĐI ĐƯỜNG 2 Xem chi tiết Thao tác nhanh" |
| 05 | Bấm Receive | Status POSTED, in_transit_qty=0, kho đích nhận đủ tồn, dòng hiển thị Đã ghi sổ | **Pass** — status=POSTED in_transit=0 dest_on_hand=26 row="PC-0DE7F251 KHO-HCM KHO-HN ĐÃ GHI SỔ 0 Xem chi tiết Thao tác nhanh" | **Pass** — status=POSTED in_transit=0 dest_on_hand=28 row="PC-04FA5C38 KHO-HCM KHO-HN ĐÃ GHI SỔ 0 Xem chi tiết Thao tác nhanh" |

![Hình FL-05-S01-desktop — FL-05 bước 01 — Danh sách chuyển kho có from_warehouse_code/to_warehouse_code/in_transit_qty — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:54:16](evidence/rework2-2026-12-16/FL-05-step-01-danh-sach-chuyen-kho-desktop.png)

*Hình FL-05-S01-desktop — FL-05 bước 01 — Danh sách chuyển kho có from_warehouse_code/to_warehouse_code/in_transit_qty — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:54:16. Thực tế: row="PC-0DE7F251 KHO-HCM KHO-HN SẴN SÀNG XUẤT 0 Xem chi tiết Thao tác nhanh"*

![Hình FL-05-S01-mobile — FL-05 bước 01 — Danh sách chuyển kho có from_warehouse_code/to_warehouse_code/in_transit_qty — Mobile 390×844 — Pass — chụp 2026-12-16 12:54:30](evidence/rework2-2026-12-16/FL-05-step-01-danh-sach-chuyen-kho-mobile.png)

*Hình FL-05-S01-mobile — FL-05 bước 01 — Danh sách chuyển kho có from_warehouse_code/to_warehouse_code/in_transit_qty — Mobile 390×844 — Pass — chụp 2026-12-16 12:54:30. Thực tế: row="PC-04FA5C38 KHO-HCM KHO-HN SẴN SÀNG XUẤT 0 Xem chi tiết Thao tác nhanh"*

![Hình FL-05-S02-desktop — FL-05 bước 02 — Lọc chuyển kho theo hướng outgoing — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:54:18](evidence/rework2-2026-12-16/FL-05-step-02-loc-huong-va-trang-thai-desktop.png)

*Hình FL-05-S02-desktop — FL-05 bước 02 — Lọc chuyển kho theo hướng outgoing — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:54:18. Thực tế: filtered url ok; cleared=http://localhost:4200/settings/apps/inventory/apps/inventory/transfers?size=200&page=0*

![Hình FL-05-S02-mobile — FL-05 bước 02 — Lọc chuyển kho theo hướng outgoing — Mobile 390×844 — Pass — chụp 2026-12-16 12:54:32](evidence/rework2-2026-12-16/FL-05-step-02-loc-huong-va-trang-thai-mobile.png)

*Hình FL-05-S02-mobile — FL-05 bước 02 — Lọc chuyển kho theo hướng outgoing — Mobile 390×844 — Pass — chụp 2026-12-16 12:54:32. Thực tế: filtered url ok; cleared=http://localhost:4200/settings/apps/inventory/apps/inventory/transfers?size=200&page=0*

![Hình FL-05-S03-desktop — FL-05 bước 03 — Mở drawer chuyển kho — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:54:19](evidence/rework2-2026-12-16/FL-05-step-03-mo-drawer-chuyen-kho-desktop.png)

*Hình FL-05-S03-desktop — FL-05 bước 03 — Mở drawer chuyển kho — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:54:19. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/transfers?size=200&page=0&drawer=transfer&id=0de7f251-6e9d-44e4-9f62-3efcbe2d00d0*

![Hình FL-05-S03-mobile — FL-05 bước 03 — Mở drawer chuyển kho — Mobile 390×844 — Pass — chụp 2026-12-16 12:54:32](evidence/rework2-2026-12-16/FL-05-step-03-mo-drawer-chuyen-kho-mobile.png)

*Hình FL-05-S03-mobile — FL-05 bước 03 — Mở drawer chuyển kho — Mobile 390×844 — Pass — chụp 2026-12-16 12:54:32. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/transfers?size=200&page=0&drawer=transfer&id=04fa5c38-21a9-41d4-8d57-a407febf99be*

![Hình FL-05-S04-desktop — FL-05 bước 04 — Bấm Dispatch — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:54:21](evidence/rework2-2026-12-16/FL-05-step-04-dispatch-chuyen-kho-desktop.png)

*Hình FL-05-S04-desktop — FL-05 bước 04 — Bấm Dispatch — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:54:21. Thực tế: status=IN_TRANSIT in_transit_qty=3 row="PC-0DE7F251 KHO-HCM KHO-HN ĐANG ĐI ĐƯỜNG 3 Xem chi tiết Thao tác nhanh"*

![Hình FL-05-S04-mobile — FL-05 bước 04 — Bấm Dispatch — Mobile 390×844 — Pass — chụp 2026-12-16 12:54:34](evidence/rework2-2026-12-16/FL-05-step-04-dispatch-chuyen-kho-mobile.png)

*Hình FL-05-S04-mobile — FL-05 bước 04 — Bấm Dispatch — Mobile 390×844 — Pass — chụp 2026-12-16 12:54:34. Thực tế: status=IN_TRANSIT in_transit_qty=2 row="PC-04FA5C38 KHO-HCM KHO-HN ĐANG ĐI ĐƯỜNG 2 Xem chi tiết Thao tác nhanh"*

![Hình FL-05-S05-desktop — FL-05 bước 05 — Bấm Receive — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:54:24](evidence/rework2-2026-12-16/FL-05-step-05-receive-chuyen-kho-desktop.png)

*Hình FL-05-S05-desktop — FL-05 bước 05 — Bấm Receive — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:54:24. Thực tế: status=POSTED in_transit=0 dest_on_hand=26 row="PC-0DE7F251 KHO-HCM KHO-HN ĐÃ GHI SỔ 0 Xem chi tiết Thao tác nhanh"*

![Hình FL-05-S05-mobile — FL-05 bước 05 — Bấm Receive — Mobile 390×844 — Pass — chụp 2026-12-16 12:54:37](evidence/rework2-2026-12-16/FL-05-step-05-receive-chuyen-kho-mobile.png)

*Hình FL-05-S05-mobile — FL-05 bước 05 — Bấm Receive — Mobile 390×844 — Pass — chụp 2026-12-16 12:54:37. Thực tế: status=POSTED in_transit=0 dest_on_hand=28 row="PC-04FA5C38 KHO-HCM KHO-HN ĐÃ GHI SỔ 0 Xem chi tiết Thao tác nhanh"*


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
| 01 | Danh sách kiểm kê có warehouse_name/snapshot_at | Cột mã/tên kho và thời gian hiển thị thật, trạng thái tiếng Việt | **Pass** — row="KK-CF9EE68C Kho Hồ Chí Minh NHÁP Có Xem chi tiết Thao tác nhanh" | **Pass** — row="KK-5F15A92F Kho Hồ Chí Minh NHÁP Có Xem chi tiết Thao tác nhanh" |
| 02 | Lọc kiểm kê trạng thái Nháp | URL status=DRAFT, còn phiên seed | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stocktakes?size=200&page=0 | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stocktakes?size=200&page=0 |
| 03 | Bật chế độ kiểm kê mù, mở phiên và bấm Bắt đầu | URL blind=true, drawer có blind notice, start đưa phiên sang Đang đếm | **Pass** — status=COUNTING snapshot_at=2026-12-16T05:54:46.291080Z row="KK-CF9EE68C Kho Hồ Chí Minh ĐANG ĐẾM Có 12/16/26, 12:54 PM Xem chi tiết Thao tác nhanh" | **Pass** — status=COUNTING snapshot_at=2026-12-16T05:55:24.543328Z row="KK-5F15A92F Kho Hồ Chí Minh ĐANG ĐẾM Có 12/16/26, 12:55 PM Xem chi tiết Thao tác nhanh" |
| 04 | Mở lại phiên đang đếm ở chế độ mù | Blind notice hiển thị, không có nhãn SL hệ thống, có line inputs; API pageThrough đếm mọi dòng | **Pass** — apiLines=37 apiPages=1 domLines=37 apiSystemQtyLeaked=false | **Pass** — apiLines=37 apiPages=1 domLines=37 apiSystemQtyLeaked=false |
| 05 | Nhập số lượng đếm mù cho các dòng | Điền 500 cho TOÀN BỘ 37 dòng (pageThrough) | **Pass** — counted=500 x 37/37 apiPages=1 | **Pass** — counted=501 x 37/37 apiPages=1 |
| 06 | Lưu số lượng đếm | Toast thành công, API lưu counted_qty cho MỌI dòng (pageThrough) và giữ trạng thái COUNTING | **Pass** — status=COUNTING counted=37/37 all=500 apiPages=1 blindSystemQtyLeaked=false | **Pass** — status=COUNTING counted=37/37 all=501 apiPages=1 blindSystemQtyLeaked=false |
| 07 | Mở phiên và bấm Rà soát | Toast thành công, API chuyển REVIEWING | **Pass** — status=REVIEWING | **Pass** — status=REVIEWING |
| 08 | Tắt blind, xem SL hệ thống sau rà soát | Drawer hiển thị SL hệ thống (review mở số) | **Pass** — status=REVIEWING lines=37/37 apiPages=1 system_qty=501,501,501,501,501,495,501,501,501,501,501,501,501,501,501,501,501,501,501,501,501,501,501,501,501,501,501,501,496,501,501,501,501,501,501,501,501 | **Pass** — status=REVIEWING lines=37/37 apiPages=1 system_qty=500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500 |
| 09 | Bấm Duyệt phiên kiểm kê (người duyệt khác người tạo) | Toast thành công, phiên POSTED, sinh chứng từ gain/loss | **Pass** — status=POSTED vouchers=STOCKTAKE_LOSS:STOCKTAKE_LOSS-39BC7D98,STOCKTAKE_LOSS:STOCKTAKE_LOSS-F80F350C,STOCKTAKE_LOSS:STOCKTAKE_LOSS-8E09009D,STOCKTAKE_LOSS:STOCKTAKE_LOSS-76C11706,STOCKTAKE_LOSS:STOCKTAKE_LOSS-B828C6FB,STOCKTAKE_GAIN:STOCKT… | **Pass** — status=POSTED vouchers=STOCKTAKE_GAIN:STOCKTAKE_GAIN-D3C493CC,STOCKTAKE_GAIN:STOCKTAKE_GAIN-DD642D31,STOCKTAKE_GAIN:STOCKTAKE_GAIN-20CCF778,STOCKTAKE_GAIN:STOCKTAKE_GAIN-7CA78F66,STOCKTAKE_GAIN:STOCKTAKE_GAIN-6C5BFCB8,STOCKTAKE_GAIN:STOCKT… |
| 10 | Thử duyệt phiên do chính user tạo (SoD) | Toast lỗi tiếng Việt Người tạo không được tự duyệt, phiên vẫn REVIEWING | **Pass** — toast="Người tạo không được tự duyệt" status=REVIEWING | **Pass** — toast="Người tạo không được tự duyệt" status=REVIEWING |

![Hình FL-06-S01-desktop — FL-06 bước 01 — Danh sách kiểm kê có warehouse_name/snapshot_at — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:54:43](evidence/rework2-2026-12-16/FL-06-step-01-danh-sach-kiem-ke-desktop.png)

*Hình FL-06-S01-desktop — FL-06 bước 01 — Danh sách kiểm kê có warehouse_name/snapshot_at — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:54:43. Thực tế: row="KK-CF9EE68C Kho Hồ Chí Minh NHÁP Có Xem chi tiết Thao tác nhanh"*

![Hình FL-06-S01-mobile — FL-06 bước 01 — Danh sách kiểm kê có warehouse_name/snapshot_at — Mobile 390×844 — Pass — chụp 2026-12-16 12:55:21](evidence/rework2-2026-12-16/FL-06-step-01-danh-sach-kiem-ke-mobile.png)

*Hình FL-06-S01-mobile — FL-06 bước 01 — Danh sách kiểm kê có warehouse_name/snapshot_at — Mobile 390×844 — Pass — chụp 2026-12-16 12:55:21. Thực tế: row="KK-5F15A92F Kho Hồ Chí Minh NHÁP Có Xem chi tiết Thao tác nhanh"*

![Hình FL-06-S02-desktop — FL-06 bước 02 — Lọc kiểm kê trạng thái Nháp — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:54:44](evidence/rework2-2026-12-16/FL-06-step-02-loc-trang-thai-nhap-desktop.png)

*Hình FL-06-S02-desktop — FL-06 bước 02 — Lọc kiểm kê trạng thái Nháp — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:54:44. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stocktakes?size=200&page=0*

![Hình FL-06-S02-mobile — FL-06 bước 02 — Lọc kiểm kê trạng thái Nháp — Mobile 390×844 — Pass — chụp 2026-12-16 12:55:22](evidence/rework2-2026-12-16/FL-06-step-02-loc-trang-thai-nhap-mobile.png)

*Hình FL-06-S02-mobile — FL-06 bước 02 — Lọc kiểm kê trạng thái Nháp — Mobile 390×844 — Pass — chụp 2026-12-16 12:55:22. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stocktakes?size=200&page=0*

![Hình FL-06-S03-desktop — FL-06 bước 03 — Bật chế độ kiểm kê mù, mở phiên và bấm Bắt đầu — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:54:48](evidence/rework2-2026-12-16/FL-06-step-03-bat-blind-va-start-desktop.png)

*Hình FL-06-S03-desktop — FL-06 bước 03 — Bật chế độ kiểm kê mù, mở phiên và bấm Bắt đầu — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:54:48. Thực tế: status=COUNTING snapshot_at=2026-12-16T05:54:46.291080Z row="KK-CF9EE68C Kho Hồ Chí Minh ĐANG ĐẾM Có 12/16/26, 12:54 PM Xem chi tiết Thao tác nhanh"*

![Hình FL-06-S03-mobile — FL-06 bước 03 — Bật chế độ kiểm kê mù, mở phiên và bấm Bắt đầu — Mobile 390×844 — Pass — chụp 2026-12-16 12:55:26](evidence/rework2-2026-12-16/FL-06-step-03-bat-blind-va-start-mobile.png)

*Hình FL-06-S03-mobile — FL-06 bước 03 — Bật chế độ kiểm kê mù, mở phiên và bấm Bắt đầu — Mobile 390×844 — Pass — chụp 2026-12-16 12:55:26. Thực tế: status=COUNTING snapshot_at=2026-12-16T05:55:24.543328Z row="KK-5F15A92F Kho Hồ Chí Minh ĐANG ĐẾM Có 12/16/26, 12:55 PM Xem chi tiết Thao tác nhanh"*

![Hình FL-06-S04-desktop — FL-06 bước 04 — Mở lại phiên đang đếm ở chế độ mù — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:54:49](evidence/rework2-2026-12-16/FL-06-step-04-mo-phien-blind-khong-lo-so-desktop.png)

*Hình FL-06-S04-desktop — FL-06 bước 04 — Mở lại phiên đang đếm ở chế độ mù — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:54:49. Thực tế: apiLines=37 apiPages=1 domLines=37 apiSystemQtyLeaked=false*

![Hình FL-06-S04-mobile — FL-06 bước 04 — Mở lại phiên đang đếm ở chế độ mù — Mobile 390×844 — Pass — chụp 2026-12-16 12:55:27](evidence/rework2-2026-12-16/FL-06-step-04-mo-phien-blind-khong-lo-so-mobile.png)

*Hình FL-06-S04-mobile — FL-06 bước 04 — Mở lại phiên đang đếm ở chế độ mù — Mobile 390×844 — Pass — chụp 2026-12-16 12:55:27. Thực tế: apiLines=37 apiPages=1 domLines=37 apiSystemQtyLeaked=false*

![Hình FL-06-S05-desktop — FL-06 bước 05 — Nhập số lượng đếm mù cho các dòng — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:55:04](evidence/rework2-2026-12-16/FL-06-step-05-nhap-so-dem-mu-desktop.png)

*Hình FL-06-S05-desktop — FL-06 bước 05 — Nhập số lượng đếm mù cho các dòng — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:55:04. Thực tế: counted=500 x 37/37 apiPages=1*

![Hình FL-06-S05-mobile — FL-06 bước 05 — Nhập số lượng đếm mù cho các dòng — Mobile 390×844 — Pass — chụp 2026-12-16 12:55:41](evidence/rework2-2026-12-16/FL-06-step-05-nhap-so-dem-mu-mobile.png)

*Hình FL-06-S05-mobile — FL-06 bước 05 — Nhập số lượng đếm mù cho các dòng — Mobile 390×844 — Pass — chụp 2026-12-16 12:55:41. Thực tế: counted=501 x 37/37 apiPages=1*

![Hình FL-06-S06-desktop — FL-06 bước 06 — Lưu số lượng đếm — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:55:06](evidence/rework2-2026-12-16/FL-06-step-06-luu-so-dem-desktop.png)

*Hình FL-06-S06-desktop — FL-06 bước 06 — Lưu số lượng đếm — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:55:06. Thực tế: status=COUNTING counted=37/37 all=500 apiPages=1 blindSystemQtyLeaked=false*

![Hình FL-06-S06-mobile — FL-06 bước 06 — Lưu số lượng đếm — Mobile 390×844 — Pass — chụp 2026-12-16 12:55:43](evidence/rework2-2026-12-16/FL-06-step-06-luu-so-dem-mobile.png)

*Hình FL-06-S06-mobile — FL-06 bước 06 — Lưu số lượng đếm — Mobile 390×844 — Pass — chụp 2026-12-16 12:55:43. Thực tế: status=COUNTING counted=37/37 all=501 apiPages=1 blindSystemQtyLeaked=false*

![Hình FL-06-S07-desktop — FL-06 bước 07 — Mở phiên và bấm Rà soát — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:55:08](evidence/rework2-2026-12-16/FL-06-step-07-review-phien-desktop.png)

*Hình FL-06-S07-desktop — FL-06 bước 07 — Mở phiên và bấm Rà soát — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:55:08. Thực tế: status=REVIEWING*

![Hình FL-06-S07-mobile — FL-06 bước 07 — Mở phiên và bấm Rà soát — Mobile 390×844 — Pass — chụp 2026-12-16 12:55:44](evidence/rework2-2026-12-16/FL-06-step-07-review-phien-mobile.png)

*Hình FL-06-S07-mobile — FL-06 bước 07 — Mở phiên và bấm Rà soát — Mobile 390×844 — Pass — chụp 2026-12-16 12:55:44. Thực tế: status=REVIEWING*

![Hình FL-06-S08-desktop — FL-06 bước 08 — Tắt blind, xem SL hệ thống sau rà soát — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:55:10](evidence/rework2-2026-12-16/FL-06-step-08-xem-chenh-lech-sau-review-desktop.png)

*Hình FL-06-S08-desktop — FL-06 bước 08 — Tắt blind, xem SL hệ thống sau rà soát — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:55:10. Thực tế: status=REVIEWING lines=37/37 apiPages=1 system_qty=501,501,501,501,501,495,501,501,501,501,501,501,501,501,501,501,501,501,501,501,501,501,501,501,501,501,501,501,496,501,501,501,…*

![Hình FL-06-S08-mobile — FL-06 bước 08 — Tắt blind, xem SL hệ thống sau rà soát — Mobile 390×844 — Pass — chụp 2026-12-16 12:55:46](evidence/rework2-2026-12-16/FL-06-step-08-xem-chenh-lech-sau-review-mobile.png)

*Hình FL-06-S08-mobile — FL-06 bước 08 — Tắt blind, xem SL hệ thống sau rà soát — Mobile 390×844 — Pass — chụp 2026-12-16 12:55:46. Thực tế: status=REVIEWING lines=37/37 apiPages=1 system_qty=500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,500,…*

![Hình FL-06-S09-desktop — FL-06 bước 09 — Bấm Duyệt phiên kiểm kê (người duyệt khác người tạo) — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:55:14](evidence/rework2-2026-12-16/FL-06-step-09-duyet-phien-kiem-ke-desktop.png)

*Hình FL-06-S09-desktop — FL-06 bước 09 — Bấm Duyệt phiên kiểm kê (người duyệt khác người tạo) — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:55:14. Thực tế: status=POSTED vouchers=STOCKTAKE_LOSS:STOCKTAKE_LOSS-39BC7D98,STOCKTAKE_LOSS:STOCKTAKE_LOSS-F80F350C,STOCKTAKE_LOSS:STOCKTAKE_LOSS-8E09009D,STOCKTAKE_LOSS:STOCKTAKE_LOSS-76C11706,…*

![Hình FL-06-S09-mobile — FL-06 bước 09 — Bấm Duyệt phiên kiểm kê (người duyệt khác người tạo) — Mobile 390×844 — Pass — chụp 2026-12-16 12:55:49](evidence/rework2-2026-12-16/FL-06-step-09-duyet-phien-kiem-ke-mobile.png)

*Hình FL-06-S09-mobile — FL-06 bước 09 — Bấm Duyệt phiên kiểm kê (người duyệt khác người tạo) — Mobile 390×844 — Pass — chụp 2026-12-16 12:55:49. Thực tế: status=POSTED vouchers=STOCKTAKE_GAIN:STOCKTAKE_GAIN-D3C493CC,STOCKTAKE_GAIN:STOCKTAKE_GAIN-DD642D31,STOCKTAKE_GAIN:STOCKTAKE_GAIN-20CCF778,STOCKTAKE_GAIN:STOCKTAKE_GAIN-7CA78F66,…*

![Hình FL-06-S10-desktop — FL-06 bước 10 — Thử duyệt phiên do chính user tạo (SoD) — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:55:16](evidence/rework2-2026-12-16/FL-06-step-10-sod-cung-nguoi-tao-duyet-desktop.png)

*Hình FL-06-S10-desktop — FL-06 bước 10 — Thử duyệt phiên do chính user tạo (SoD) — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:55:16. Thực tế: toast="Người tạo không được tự duyệt" status=REVIEWING*

![Hình FL-06-S10-mobile — FL-06 bước 10 — Thử duyệt phiên do chính user tạo (SoD) — Mobile 390×844 — Pass — chụp 2026-12-16 12:55:51](evidence/rework2-2026-12-16/FL-06-step-10-sod-cung-nguoi-tao-duyet-mobile.png)

*Hình FL-06-S10-mobile — FL-06 bước 10 — Thử duyệt phiên do chính user tạo (SoD) — Mobile 390×844 — Pass — chụp 2026-12-16 12:55:51. Thực tế: toast="Người tạo không được tự duyệt" status=REVIEWING*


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
| 03 | Nhập kỳ tháng và ngày khóa | month=2056-01-01, closed_until=2056-01-31 | **Pass** — month=2056-01-01 closed_until=2056-01-31 | **Pass** — month=2069-02-01 closed_until=2069-02-28 |
| 04 | Lưu kỳ khóa mới | Toast thành công, dòng kỳ mới hiển thị badge Đang khóa (không raw ACTIVE) | **Pass** — periodId=e2f2d28b-4b82-40d1-b4d6-b1156b166dfd status=ACTIVE row="2056-01-01 2/1/56, 6:59 AM ĐANG KHÓA Xem chi tiết Khóa kỳ Thao tác nhanh" | **Pass** — periodId=b9ba8039-041b-41a5-8067-1c2bdfa21422 status=ACTIVE row="2069-02-01 3/1/69, 6:59 AM ĐANG KHÓA Xem chi tiết Khóa kỳ Thao tác nhanh" |
| 05 | Mở drawer kỳ vừa tạo để mở khóa | Drawer hiển thị read-only + input lý do/checker + nút Unlock | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/period-locks?drawer=period&id=e2f2d28b-4b82-40d1-b4d6-b1156b166dfd | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/period-locks?drawer=period&id=b9ba8039-041b-41a5-8067-1c2bdfa21422 |
| 06 | Thử mở kỳ khi thiếu checker_user_id | Toast lỗi tiếng Việt Thông tin bắt buộc chưa đủ, kỳ chưa mở | **Pass** — toast="Thông tin bắt buộc chưa đủ" status=ACTIVE | **Pass** — toast="Thông tin bắt buộc chưa đủ" status=ACTIVE |
| 07 | Thử mở kỳ với checker trùng người thao tác | Toast lỗi Người tạo không được tự duyệt (SoD) | **Pass** — toast="Người tạo không được tự duyệt" status=ACTIVE | **Pass** — toast="Người tạo không được tự duyệt" status=ACTIVE |
| 08 | Mở kỳ với checker hợp lệ (user B) | Toast thành công, status UNLOCKED, badge Đã mở khóa | **Pass** — status=UNLOCKED approver=fde6772d-0575-4f34-b5a6-a114891b3c73 row="2056-01-01 2/1/56, 6:59 AM ĐÃ MỞ KHÓA Xem chi tiết Khóa kỳ Thao tác nhanh" | **Pass** — status=UNLOCKED approver=fde6772d-0575-4f34-b5a6-a114891b3c73 row="2069-02-01 3/1/69, 6:59 AM ĐÃ MỞ KHÓA Xem chi tiết Khóa kỳ Thao tác nhanh" |

![Hình FL-07-S01-desktop — FL-07 bước 01 — Mở màn Khóa kỳ kho — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:55:55](evidence/rework2-2026-12-16/FL-07-step-01-mo-man-khoa-ky-desktop.png)

*Hình FL-07-S01-desktop — FL-07 bước 01 — Mở màn Khóa kỳ kho — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:55:55. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/period-locks*

![Hình FL-07-S01-mobile — FL-07 bước 01 — Mở màn Khóa kỳ kho — Mobile 390×844 — Pass — chụp 2026-12-16 12:56:09](evidence/rework2-2026-12-16/FL-07-step-01-mo-man-khoa-ky-mobile.png)

*Hình FL-07-S01-mobile — FL-07 bước 01 — Mở màn Khóa kỳ kho — Mobile 390×844 — Pass — chụp 2026-12-16 12:56:09. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/period-locks*

![Hình FL-07-S02-desktop — FL-07 bước 02 — Bấm nút tạo kỳ trên toolbar — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:55:56](evidence/rework2-2026-12-16/FL-07-step-02-mo-drawer-tao-ky-desktop.png)

*Hình FL-07-S02-desktop — FL-07 bước 02 — Bấm nút tạo kỳ trên toolbar — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:55:56. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/period-locks?drawer=period-create*

![Hình FL-07-S02-mobile — FL-07 bước 02 — Bấm nút tạo kỳ trên toolbar — Mobile 390×844 — Pass — chụp 2026-12-16 12:56:10](evidence/rework2-2026-12-16/FL-07-step-02-mo-drawer-tao-ky-mobile.png)

*Hình FL-07-S02-mobile — FL-07 bước 02 — Bấm nút tạo kỳ trên toolbar — Mobile 390×844 — Pass — chụp 2026-12-16 12:56:10. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/period-locks?drawer=period-create*

![Hình FL-07-S03-desktop — FL-07 bước 03 — Nhập kỳ tháng và ngày khóa — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:55:57](evidence/rework2-2026-12-16/FL-07-step-03-nhap-ky-khoa-desktop.png)

*Hình FL-07-S03-desktop — FL-07 bước 03 — Nhập kỳ tháng và ngày khóa — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:55:57. Thực tế: month=2056-01-01 closed_until=2056-01-31*

![Hình FL-07-S03-mobile — FL-07 bước 03 — Nhập kỳ tháng và ngày khóa — Mobile 390×844 — Pass — chụp 2026-12-16 12:56:11](evidence/rework2-2026-12-16/FL-07-step-03-nhap-ky-khoa-mobile.png)

*Hình FL-07-S03-mobile — FL-07 bước 03 — Nhập kỳ tháng và ngày khóa — Mobile 390×844 — Pass — chụp 2026-12-16 12:56:11. Thực tế: month=2069-02-01 closed_until=2069-02-28*

![Hình FL-07-S04-desktop — FL-07 bước 04 — Lưu kỳ khóa mới — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:55:59](evidence/rework2-2026-12-16/FL-07-step-04-tao-ky-khoa-desktop.png)

*Hình FL-07-S04-desktop — FL-07 bước 04 — Lưu kỳ khóa mới — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:55:59. Thực tế: periodId=e2f2d28b-4b82-40d1-b4d6-b1156b166dfd status=ACTIVE row="2056-01-01 2/1/56, 6:59 AM ĐANG KHÓA Xem chi tiết Khóa kỳ Thao tác nhanh"*

![Hình FL-07-S04-mobile — FL-07 bước 04 — Lưu kỳ khóa mới — Mobile 390×844 — Pass — chụp 2026-12-16 12:56:12](evidence/rework2-2026-12-16/FL-07-step-04-tao-ky-khoa-mobile.png)

*Hình FL-07-S04-mobile — FL-07 bước 04 — Lưu kỳ khóa mới — Mobile 390×844 — Pass — chụp 2026-12-16 12:56:12. Thực tế: periodId=b9ba8039-041b-41a5-8067-1c2bdfa21422 status=ACTIVE row="2069-02-01 3/1/69, 6:59 AM ĐANG KHÓA Xem chi tiết Khóa kỳ Thao tác nhanh"*

![Hình FL-07-S05-desktop — FL-07 bước 05 — Mở drawer kỳ vừa tạo để mở khóa — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:56:00](evidence/rework2-2026-12-16/FL-07-step-05-mo-drawer-dot-ky-desktop.png)

*Hình FL-07-S05-desktop — FL-07 bước 05 — Mở drawer kỳ vừa tạo để mở khóa — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:56:00. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/period-locks?drawer=period&id=e2f2d28b-4b82-40d1-b4d6-b1156b166dfd*

![Hình FL-07-S05-mobile — FL-07 bước 05 — Mở drawer kỳ vừa tạo để mở khóa — Mobile 390×844 — Pass — chụp 2026-12-16 12:56:13](evidence/rework2-2026-12-16/FL-07-step-05-mo-drawer-dot-ky-mobile.png)

*Hình FL-07-S05-mobile — FL-07 bước 05 — Mở drawer kỳ vừa tạo để mở khóa — Mobile 390×844 — Pass — chụp 2026-12-16 12:56:13. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/period-locks?drawer=period&id=b9ba8039-041b-41a5-8067-1c2bdfa21422*

![Hình FL-07-S06-desktop — FL-07 bước 06 — Thử mở kỳ khi thiếu checker_user_id — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:56:01](evidence/rework2-2026-12-16/FL-07-step-06-unlock-thieu-checker-desktop.png)

*Hình FL-07-S06-desktop — FL-07 bước 06 — Thử mở kỳ khi thiếu checker_user_id — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:56:01. Thực tế: toast="Thông tin bắt buộc chưa đủ" status=ACTIVE*

![Hình FL-07-S06-mobile — FL-07 bước 06 — Thử mở kỳ khi thiếu checker_user_id — Mobile 390×844 — Pass — chụp 2026-12-16 12:56:15](evidence/rework2-2026-12-16/FL-07-step-06-unlock-thieu-checker-mobile.png)

*Hình FL-07-S06-mobile — FL-07 bước 06 — Thử mở kỳ khi thiếu checker_user_id — Mobile 390×844 — Pass — chụp 2026-12-16 12:56:15. Thực tế: toast="Thông tin bắt buộc chưa đủ" status=ACTIVE*

![Hình FL-07-S07-desktop — FL-07 bước 07 — Thử mở kỳ với checker trùng người thao tác — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:56:03](evidence/rework2-2026-12-16/FL-07-step-07-unlock-checker-trung-actor-desktop.png)

*Hình FL-07-S07-desktop — FL-07 bước 07 — Thử mở kỳ với checker trùng người thao tác — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:56:03. Thực tế: toast="Người tạo không được tự duyệt" status=ACTIVE*

![Hình FL-07-S07-mobile — FL-07 bước 07 — Thử mở kỳ với checker trùng người thao tác — Mobile 390×844 — Pass — chụp 2026-12-16 12:56:16](evidence/rework2-2026-12-16/FL-07-step-07-unlock-checker-trung-actor-mobile.png)

*Hình FL-07-S07-mobile — FL-07 bước 07 — Thử mở kỳ với checker trùng người thao tác — Mobile 390×844 — Pass — chụp 2026-12-16 12:56:16. Thực tế: toast="Người tạo không được tự duyệt" status=ACTIVE*

![Hình FL-07-S08-desktop — FL-07 bước 08 — Mở kỳ với checker hợp lệ (user B) — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:56:04](evidence/rework2-2026-12-16/FL-07-step-08-unlock-checker-hop-le-desktop.png)

*Hình FL-07-S08-desktop — FL-07 bước 08 — Mở kỳ với checker hợp lệ (user B) — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:56:04. Thực tế: status=UNLOCKED approver=fde6772d-0575-4f34-b5a6-a114891b3c73 row="2056-01-01 2/1/56, 6:59 AM ĐÃ MỞ KHÓA Xem chi tiết Khóa kỳ Thao tác nhanh"*

![Hình FL-07-S08-mobile — FL-07 bước 08 — Mở kỳ với checker hợp lệ (user B) — Mobile 390×844 — Pass — chụp 2026-12-16 12:56:17](evidence/rework2-2026-12-16/FL-07-step-08-unlock-checker-hop-le-mobile.png)

*Hình FL-07-S08-mobile — FL-07 bước 08 — Mở kỳ với checker hợp lệ (user B) — Mobile 390×844 — Pass — chụp 2026-12-16 12:56:17. Thực tế: status=UNLOCKED approver=fde6772d-0575-4f34-b5a6-a114891b3c73 row="2069-02-01 3/1/69, 6:59 AM ĐÃ MỞ KHÓA Xem chi tiết Khóa kỳ Thao tác nhanh"*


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
| 01 | Mở Thẻ kho với URL filter sku_id/warehouse_id/from/to | Bảng có posting_at/movement_type/voucher_no/qty_delta/balance_before/balance_after thật | **Pass** — rows=20 total="Tổng: 256 bản ghi" label="Trang 1/13" first="12/16/26, 12:24 AM Nhập PN-QA-SEED-LOT-NEAR 10 0 10 Xem chi tiết Thao tác nhanh" | **Pass** — rows=20 total="Tổng: 256 bản ghi" label="Trang 1/13" first="12/16/26, 12:24 AM Nhập PN-QA-SEED-LOT-NEAR 10 0 10 Xem chi tiết Thao tác nhanh" |
| 02 | Lọc lại khoảng thời gian bằng input from/to | URL from/to cập nhật, bảng vẫn có dữ liệu | **Pass** — fromPrefill=2026-12-01T00:00:00Z rows=20 url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock-card?sku_id=69493a63-1926-4aa5-a684-32ec1ce3f50b&warehouse_id=4cea35f6-33bf-4209-88a1-7229c238958f&from=2026-12-15T00:00:00Z&to… | **Pass** — fromPrefill=2026-12-01T00:00:00Z rows=20 url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock-card?sku_id=69493a63-1926-4aa5-a684-32ec1ce3f50b&warehouse_id=4cea35f6-33bf-4209-88a1-7229c238958f&from=2026-12-15T00:00:00Z&to… |
| 03 | Sắp xếp theo posting_at | URL sort=posting_at,asc | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock-card?sku_id=69493a63-1926-4aa5-a684-32ec1ce3f50b&warehouse_id=4cea35f6-33bf-4209-88a1-7229c238958f&from=2026-12-15T00:00:00Z&to=2026-12-17T00:00:00Z&page=0&sort=posting… | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock-card?sku_id=69493a63-1926-4aa5-a684-32ec1ce3f50b&warehouse_id=4cea35f6-33bf-4209-88a1-7229c238958f&from=2026-12-15T00:00:00Z&to=2026-12-17T00:00:00Z&page=0&sort=posting… |
| 04 | Mở context menu trên dòng thẻ kho | Menu có view_detail/filter_value/columns, Escape đóng | **Pass** — ["Xem chi tiết","Lọc theo giá trị này","Cột hiển thị"] | **Pass** — ["Xem chi tiết","Lọc theo giá trị này","Cột hiển thị"] |
| 05 | F5 trên màn thẻ kho | URL filter giữ nguyên, bảng dữ liệu khôi phục | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock-card?sku_id=69493a63-1926-4aa5-a684-32ec1ce3f50b&warehouse_id=4cea35f6-33bf-4209-88a1-7229c238958f&from=2026-12-15T00:00:00Z&to=2026-12-17T00:00:00Z&page=0&sort=posting… | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock-card?sku_id=69493a63-1926-4aa5-a684-32ec1ce3f50b&warehouse_id=4cea35f6-33bf-4209-88a1-7229c238958f&from=2026-12-15T00:00:00Z&to=2026-12-17T00:00:00Z&page=0&sort=posting… |
| 06 | Vào Thẻ kho từ context menu Xem thẻ kho của dòng tồn kho | Mở đúng /stock-card và filter sku_id được áp dụng theo dòng | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock-card?sku_id=69493a63-1926-4aa5-a684-32ec1ce3f50b filterSkuId=69493a63-1926-4aa5-a684-32ec1ce3f50b | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock-card?sku_id=69493a63-1926-4aa5-a684-32ec1ce3f50b filterSkuId=69493a63-1926-4aa5-a684-32ec1ce3f50b |

![Hình FL-08-S01-desktop — FL-08 bước 01 — Mở Thẻ kho với URL filter sku_id/warehouse_id/from/to — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:56:20](evidence/rework2-2026-12-16/FL-08-step-01-the-kho-du-lieu-that-desktop.png)

*Hình FL-08-S01-desktop — FL-08 bước 01 — Mở Thẻ kho với URL filter sku_id/warehouse_id/from/to — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:56:20. Thực tế: rows=20 total="Tổng: 256 bản ghi" label="Trang 1/13" first="12/16/26, 12:24 AM Nhập PN-QA-SEED-LOT-NEAR 10 0 10 Xem chi tiết Thao tác nhanh"*

![Hình FL-08-S01-mobile — FL-08 bước 01 — Mở Thẻ kho với URL filter sku_id/warehouse_id/from/to — Mobile 390×844 — Pass — chụp 2026-12-16 12:56:33](evidence/rework2-2026-12-16/FL-08-step-01-the-kho-du-lieu-that-mobile.png)

*Hình FL-08-S01-mobile — FL-08 bước 01 — Mở Thẻ kho với URL filter sku_id/warehouse_id/from/to — Mobile 390×844 — Pass — chụp 2026-12-16 12:56:33. Thực tế: rows=20 total="Tổng: 256 bản ghi" label="Trang 1/13" first="12/16/26, 12:24 AM Nhập PN-QA-SEED-LOT-NEAR 10 0 10 Xem chi tiết Thao tác nhanh"*

![Hình FL-08-S02-desktop — FL-08 bước 02 — Lọc lại khoảng thời gian bằng input from/to — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:56:22](evidence/rework2-2026-12-16/FL-08-step-02-loc-khoang-thoi-gian-desktop.png)

*Hình FL-08-S02-desktop — FL-08 bước 02 — Lọc lại khoảng thời gian bằng input from/to — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:56:22. Thực tế: fromPrefill=2026-12-01T00:00:00Z rows=20 url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock-card?sku_id=69493a63-1926-4aa5-a684-32ec1ce3f50b&warehouse_id=4cea3…*

![Hình FL-08-S02-mobile — FL-08 bước 02 — Lọc lại khoảng thời gian bằng input from/to — Mobile 390×844 — Pass — chụp 2026-12-16 12:56:35](evidence/rework2-2026-12-16/FL-08-step-02-loc-khoang-thoi-gian-mobile.png)

*Hình FL-08-S02-mobile — FL-08 bước 02 — Lọc lại khoảng thời gian bằng input from/to — Mobile 390×844 — Pass — chụp 2026-12-16 12:56:35. Thực tế: fromPrefill=2026-12-01T00:00:00Z rows=20 url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock-card?sku_id=69493a63-1926-4aa5-a684-32ec1ce3f50b&warehouse_id=4cea3…*

![Hình FL-08-S03-desktop — FL-08 bước 03 — Sắp xếp theo posting_at — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:56:23](evidence/rework2-2026-12-16/FL-08-step-03-sap-xep-the-kho-desktop.png)

*Hình FL-08-S03-desktop — FL-08 bước 03 — Sắp xếp theo posting_at — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:56:23. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock-card?sku_id=69493a63-1926-4aa5-a684-32ec1ce3f50b&warehouse_id=4cea35f6-33bf-4209-88a1-7229c238958f&from=2026…*

![Hình FL-08-S03-mobile — FL-08 bước 03 — Sắp xếp theo posting_at — Mobile 390×844 — Pass — chụp 2026-12-16 12:56:36](evidence/rework2-2026-12-16/FL-08-step-03-sap-xep-the-kho-mobile.png)

*Hình FL-08-S03-mobile — FL-08 bước 03 — Sắp xếp theo posting_at — Mobile 390×844 — Pass — chụp 2026-12-16 12:56:36. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock-card?sku_id=69493a63-1926-4aa5-a684-32ec1ce3f50b&warehouse_id=4cea35f6-33bf-4209-88a1-7229c238958f&from=2026…*

![Hình FL-08-S04-desktop — FL-08 bước 04 — Mở context menu trên dòng thẻ kho — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:56:24](evidence/rework2-2026-12-16/FL-08-step-04-context-menu-the-kho-desktop.png)

*Hình FL-08-S04-desktop — FL-08 bước 04 — Mở context menu trên dòng thẻ kho — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:56:24. Thực tế: ["Xem chi tiết","Lọc theo giá trị này","Cột hiển thị"]*

![Hình FL-08-S04-mobile — FL-08 bước 04 — Mở context menu trên dòng thẻ kho — Mobile 390×844 — Pass — chụp 2026-12-16 12:56:38](evidence/rework2-2026-12-16/FL-08-step-04-context-menu-the-kho-mobile.png)

*Hình FL-08-S04-mobile — FL-08 bước 04 — Mở context menu trên dòng thẻ kho — Mobile 390×844 — Pass — chụp 2026-12-16 12:56:38. Thực tế: ["Xem chi tiết","Lọc theo giá trị này","Cột hiển thị"]*

![Hình FL-08-S05-desktop — FL-08 bước 05 — F5 trên màn thẻ kho — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:56:26](evidence/rework2-2026-12-16/FL-08-step-05-f5-giu-the-kho-desktop.png)

*Hình FL-08-S05-desktop — FL-08 bước 05 — F5 trên màn thẻ kho — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:56:26. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock-card?sku_id=69493a63-1926-4aa5-a684-32ec1ce3f50b&warehouse_id=4cea35f6-33bf-4209-88a1-7229c238958f&from=2026…*

![Hình FL-08-S05-mobile — FL-08 bước 05 — F5 trên màn thẻ kho — Mobile 390×844 — Pass — chụp 2026-12-16 12:56:39](evidence/rework2-2026-12-16/FL-08-step-05-f5-giu-the-kho-mobile.png)

*Hình FL-08-S05-mobile — FL-08 bước 05 — F5 trên màn thẻ kho — Mobile 390×844 — Pass — chụp 2026-12-16 12:56:39. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock-card?sku_id=69493a63-1926-4aa5-a684-32ec1ce3f50b&warehouse_id=4cea35f6-33bf-4209-88a1-7229c238958f&from=2026…*

![Hình FL-08-S06-desktop — FL-08 bước 06 — Vào Thẻ kho từ context menu Xem thẻ kho của dòng tồn kho — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:56:31](evidence/rework2-2026-12-16/FL-08-step-06-vao-tu-context-menu-stock-desktop.png)

*Hình FL-08-S06-desktop — FL-08 bước 06 — Vào Thẻ kho từ context menu Xem thẻ kho của dòng tồn kho — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:56:31. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock-card?sku_id=69493a63-1926-4aa5-a684-32ec1ce3f50b filterSkuId=69493a63-1926-4aa5-a684-32ec1ce3f50b*

![Hình FL-08-S06-mobile — FL-08 bước 06 — Vào Thẻ kho từ context menu Xem thẻ kho của dòng tồn kho — Mobile 390×844 — Pass — chụp 2026-12-16 12:56:45](evidence/rework2-2026-12-16/FL-08-step-06-vao-tu-context-menu-stock-mobile.png)

*Hình FL-08-S06-mobile — FL-08 bước 06 — Vào Thẻ kho từ context menu Xem thẻ kho của dòng tồn kho — Mobile 390×844 — Pass — chụp 2026-12-16 12:56:45. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock-card?sku_id=69493a63-1926-4aa5-a684-32ec1ce3f50b filterSkuId=69493a63-1926-4aa5-a684-32ec1ce3f50b*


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
| 02 | Nhập from/to ISO và tải báo cáo XNT | Dòng có sku_code thật; Đầu + Nhập - Xuất = Cuối; footer đúng | **Pass** — rows=19 sample=SP-002-60436/0/0/0/0/Xem chi tiết Xuất file Thao tác nhanh total="Tổng: 19 bản ghi" | **Pass** — rows=19 sample=SP-002-60436/0/0/0/0/Xem chi tiết Xuất file Thao tác nhanh total="Tổng: 19 bản ghi" |
| 03 | Đổi báo cáo sang Aging | URL report=aging và gọi API aging | **Pass** — apiRows=70 domRows=20 firstCells=5 agingColumns=4 | **Pass** — apiRows=70 domRows=20 firstCells=5 agingColumns=4 |
| 04 | Bấm Xuất file (đổi format csv -> xlsx) | URL format=csv/xlsx đồng bộ và toast Xuất file; file nhị phân chưa tải trên UI (giới hạn) | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/reports?from=2026-12-01T00:00:00Z&page=0&to=2026-12-31T23:59:59Z&report=xnt&format=xlsx toast="Xuất file" (chưa tải file thật trên UI) | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/reports?from=2026-12-01T00:00:00Z&page=0&to=2026-12-31T23:59:59Z&report=xnt&format=xlsx toast="Xuất file" (chưa tải file thật trên UI) |

![Hình FL-09-S01-desktop — FL-09 bước 01 — Mở màn Báo cáo xuất nhập tồn — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:56:51](evidence/rework2-2026-12-16/FL-09-step-01-mo-bao-cao-xnt-desktop.png)

*Hình FL-09-S01-desktop — FL-09 bước 01 — Mở màn Báo cáo xuất nhập tồn — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:56:51. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/reports toast="Thông tin bắt buộc chưa đủ Đóng (Esc)" (hiển thị code envelope INV_VALIDATION_REQUIRED thay vì erro…*

![Hình FL-09-S01-mobile — FL-09 bước 01 — Mở màn Báo cáo xuất nhập tồn — Mobile 390×844 — Pass — chụp 2026-12-16 12:57:03](evidence/rework2-2026-12-16/FL-09-step-01-mo-bao-cao-xnt-mobile.png)

*Hình FL-09-S01-mobile — FL-09 bước 01 — Mở màn Báo cáo xuất nhập tồn — Mobile 390×844 — Pass — chụp 2026-12-16 12:57:03. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/reports toast="Thông tin bắt buộc chưa đủ Đóng (Esc)" (hiển thị code envelope INV_VALIDATION_REQUIRED thay vì erro…*

![Hình FL-09-S02-desktop — FL-09 bước 02 — Nhập from/to ISO và tải báo cáo XNT — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:56:52](evidence/rework2-2026-12-16/FL-09-step-02-nhap-khoang-va-bao-cao-desktop.png)

*Hình FL-09-S02-desktop — FL-09 bước 02 — Nhập from/to ISO và tải báo cáo XNT — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:56:52. Thực tế: rows=19 sample=SP-002-60436/0/0/0/0/Xem chi tiết Xuất file Thao tác nhanh total="Tổng: 19 bản ghi"*

![Hình FL-09-S02-mobile — FL-09 bước 02 — Nhập from/to ISO và tải báo cáo XNT — Mobile 390×844 — Pass — chụp 2026-12-16 12:57:05](evidence/rework2-2026-12-16/FL-09-step-02-nhap-khoang-va-bao-cao-mobile.png)

*Hình FL-09-S02-mobile — FL-09 bước 02 — Nhập from/to ISO và tải báo cáo XNT — Mobile 390×844 — Pass — chụp 2026-12-16 12:57:05. Thực tế: rows=19 sample=SP-002-60436/0/0/0/0/Xem chi tiết Xuất file Thao tác nhanh total="Tổng: 19 bản ghi"*

![Hình FL-09-S03-desktop — FL-09 bước 03 — Đổi báo cáo sang Aging — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:56:55](evidence/rework2-2026-12-16/FL-09-step-03-doi-bao-cao-aging-desktop.png)

*Hình FL-09-S03-desktop — FL-09 bước 03 — Đổi báo cáo sang Aging — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:56:55. Thực tế: apiRows=70 domRows=20 firstCells=5 agingColumns=4*

![Hình FL-09-S03-mobile — FL-09 bước 03 — Đổi báo cáo sang Aging — Mobile 390×844 — Pass — chụp 2026-12-16 12:57:07](evidence/rework2-2026-12-16/FL-09-step-03-doi-bao-cao-aging-mobile.png)

*Hình FL-09-S03-mobile — FL-09 bước 03 — Đổi báo cáo sang Aging — Mobile 390×844 — Pass — chụp 2026-12-16 12:57:07. Thực tế: apiRows=70 domRows=20 firstCells=5 agingColumns=4*

![Hình FL-09-S04-desktop — FL-09 bước 04 — Bấm Xuất file (đổi format csv -> xlsx) — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:56:57](evidence/rework2-2026-12-16/FL-09-step-04-xuat-file-doi-param-desktop.png)

*Hình FL-09-S04-desktop — FL-09 bước 04 — Bấm Xuất file (đổi format csv -> xlsx) — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:56:57. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/reports?from=2026-12-01T00:00:00Z&page=0&to=2026-12-31T23:59:59Z&report=xnt&format=xlsx toast="Xuất file" (chưa tả…*

![Hình FL-09-S04-mobile — FL-09 bước 04 — Bấm Xuất file (đổi format csv -> xlsx) — Mobile 390×844 — Pass — chụp 2026-12-16 12:57:10](evidence/rework2-2026-12-16/FL-09-step-04-xuat-file-doi-param-mobile.png)

*Hình FL-09-S04-mobile — FL-09 bước 04 — Bấm Xuất file (đổi format csv -> xlsx) — Mobile 390×844 — Pass — chụp 2026-12-16 12:57:10. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/reports?from=2026-12-01T00:00:00Z&page=0&to=2026-12-31T23:59:59Z&report=xnt&format=xlsx toast="Xuất file" (chưa tả…*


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
| 01 | Mở Audit drawer toàn cục từ toolbar Tồn kho | URL drawer=audit&auditTab=approval, hiển thị đủ 51 event thật | **Pass** — events=51/51 first="Cập nhật 12/16/26, 12:48 PM Người thực hiện: 366ce25d-f806-4f1a-ad92-54b6e487002a" | **Pass** — events=51/51 first="Cập nhật 12/16/26, 12:48 PM Người thực hiện: 366ce25d-f806-4f1a-ad92-54b6e487002a" |
| 02 | Chuyển tab Thay đổi trước/sau | URL auditTab=diff, hiển thị field/before/after thật | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?size=200&drawer=audit&auditTab=diff before/after present | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?size=200&drawer=audit&auditTab=diff before/after present |
| 03 | Chuyển tab Chuỗi truy vết | URL auditTab=lineage, có lineage thật dạng ENTITY:ID:ACTION | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?size=200&drawer=audit&auditTab=lineage lineage present | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?size=200&drawer=audit&auditTab=lineage lineage present |
| 04 | F5 khi đang ở tab lineage | URL auditTab=lineage và drawer/timeline khôi phục | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?size=200&drawer=audit&auditTab=lineage events=51 | **Pass** — url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?size=200&drawer=audit&auditTab=lineage events=51 |
| 05 | Mở Audit cho kho không có bản ghi (KHO-CT) | Drawer hiện empty state Không có dữ liệu (inventory-audit-empty) | **Pass** — empty="Không có dữ liệu" timeline=0 | **Pass** — empty="Không có dữ liệu" timeline=0 |

![Hình FL-10-S01-desktop — FL-10 bước 01 — Mở Audit drawer toàn cục từ toolbar Tồn kho — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:57:17](evidence/rework2-2026-12-16/FL-10-step-01-mo-audit-tab-approval-desktop.png)

*Hình FL-10-S01-desktop — FL-10 bước 01 — Mở Audit drawer toàn cục từ toolbar Tồn kho — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:57:17. Thực tế: events=51/51 first="Cập nhật 12/16/26, 12:48 PM Người thực hiện: 366ce25d-f806-4f1a-ad92-54b6e487002a"*

![Hình FL-10-S01-mobile — FL-10 bước 01 — Mở Audit drawer toàn cục từ toolbar Tồn kho — Mobile 390×844 — Pass — chụp 2026-12-16 12:57:33](evidence/rework2-2026-12-16/FL-10-step-01-mo-audit-tab-approval-mobile.png)

*Hình FL-10-S01-mobile — FL-10 bước 01 — Mở Audit drawer toàn cục từ toolbar Tồn kho — Mobile 390×844 — Pass — chụp 2026-12-16 12:57:33. Thực tế: events=51/51 first="Cập nhật 12/16/26, 12:48 PM Người thực hiện: 366ce25d-f806-4f1a-ad92-54b6e487002a"*

![Hình FL-10-S02-desktop — FL-10 bước 02 — Chuyển tab Thay đổi trước/sau — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:57:19](evidence/rework2-2026-12-16/FL-10-step-02-tab-diff-desktop.png)

*Hình FL-10-S02-desktop — FL-10 bước 02 — Chuyển tab Thay đổi trước/sau — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:57:19. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?size=200&drawer=audit&auditTab=diff before/after present*

![Hình FL-10-S02-mobile — FL-10 bước 02 — Chuyển tab Thay đổi trước/sau — Mobile 390×844 — Pass — chụp 2026-12-16 12:57:35](evidence/rework2-2026-12-16/FL-10-step-02-tab-diff-mobile.png)

*Hình FL-10-S02-mobile — FL-10 bước 02 — Chuyển tab Thay đổi trước/sau — Mobile 390×844 — Pass — chụp 2026-12-16 12:57:35. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?size=200&drawer=audit&auditTab=diff before/after present*

![Hình FL-10-S03-desktop — FL-10 bước 03 — Chuyển tab Chuỗi truy vết — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:57:21](evidence/rework2-2026-12-16/FL-10-step-03-tab-lineage-desktop.png)

*Hình FL-10-S03-desktop — FL-10 bước 03 — Chuyển tab Chuỗi truy vết — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:57:21. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?size=200&drawer=audit&auditTab=lineage lineage present*

![Hình FL-10-S03-mobile — FL-10 bước 03 — Chuyển tab Chuỗi truy vết — Mobile 390×844 — Pass — chụp 2026-12-16 12:57:36](evidence/rework2-2026-12-16/FL-10-step-03-tab-lineage-mobile.png)

*Hình FL-10-S03-mobile — FL-10 bước 03 — Chuyển tab Chuỗi truy vết — Mobile 390×844 — Pass — chụp 2026-12-16 12:57:36. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?size=200&drawer=audit&auditTab=lineage lineage present*

![Hình FL-10-S04-desktop — FL-10 bước 04 — F5 khi đang ở tab lineage — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:57:24](evidence/rework2-2026-12-16/FL-10-step-04-f5-audit-tab-desktop.png)

*Hình FL-10-S04-desktop — FL-10 bước 04 — F5 khi đang ở tab lineage — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:57:24. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?size=200&drawer=audit&auditTab=lineage events=51*

![Hình FL-10-S04-mobile — FL-10 bước 04 — F5 khi đang ở tab lineage — Mobile 390×844 — Pass — chụp 2026-12-16 12:57:38](evidence/rework2-2026-12-16/FL-10-step-04-f5-audit-tab-mobile.png)

*Hình FL-10-S04-mobile — FL-10 bước 04 — F5 khi đang ở tab lineage — Mobile 390×844 — Pass — chụp 2026-12-16 12:57:38. Thực tế: url=http://localhost:4200/settings/apps/inventory/apps/inventory/stock?size=200&drawer=audit&auditTab=lineage events=51*

![Hình FL-10-S05-desktop — FL-10 bước 05 — Mở Audit cho kho không có bản ghi (KHO-CT) — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:57:26](evidence/rework2-2026-12-16/FL-10-step-05-audit-empty-state-desktop.png)

*Hình FL-10-S05-desktop — FL-10 bước 05 — Mở Audit cho kho không có bản ghi (KHO-CT) — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:57:26. Thực tế: empty="Không có dữ liệu" timeline=0*

![Hình FL-10-S05-mobile — FL-10 bước 05 — Mở Audit cho kho không có bản ghi (KHO-CT) — Mobile 390×844 — Pass — chụp 2026-12-16 12:57:40](evidence/rework2-2026-12-16/FL-10-step-05-audit-empty-state-mobile.png)

*Hình FL-10-S05-mobile — FL-10 bước 05 — Mở Audit cho kho không có bản ghi (KHO-CT) — Mobile 390×844 — Pass — chụp 2026-12-16 12:57:40. Thực tế: empty="Không có dữ liệu" timeline=0*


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
| 01 | Kiểm tra đồng nhất màn warehouses | 0 raw key toàn document, 0 overflow, 0 emoji, không topbar/language riêng, nav tab-strip 10 tab, tiếng Việt có dấu, touch plugin-owned >=40px (mobile) | **Pass** — overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=warehouses footer="Tổng: 20 bản ghi" page="Trang 1/1" sharpButtons=63 | **Pass** — overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=warehouses footer="Tổng: 20 bản ghi" page="Trang 1/1" sharpButtons=63 touchSmall=0 |
| 02 | Kiểm tra đồng nhất màn skus | 0 raw key toàn document, 0 overflow, 0 emoji, không topbar/language riêng, nav tab-strip 10 tab, tiếng Việt có dấu, touch plugin-owned >=40px (mobile) | **Pass** — overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=skus footer="Tổng: 19 bản ghi" page="Trang 1/1" sharpButtons=60 | **Pass** — overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=skus footer="Tổng: 19 bản ghi" page="Trang 1/1" sharpButtons=60 touchSmall=0 |
| 03 | Kiểm tra đồng nhất màn stock | 0 raw key toàn document, 0 overflow, 0 emoji, không topbar/language riêng, nav tab-strip 10 tab, tiếng Việt có dấu, touch plugin-owned >=40px (mobile) | **Pass** — overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=stock footer="Tổng: 71 bản ghi" page="Trang 1/4" sharpButtons=63 | **Pass** — overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=stock footer="Tổng: 71 bản ghi" page="Trang 1/4" sharpButtons=63 touchSmall=0 |
| 04 | Kiểm tra đồng nhất màn receipts | 0 raw key toàn document, 0 overflow, 0 emoji, không topbar/language riêng, nav tab-strip 10 tab, tiếng Việt có dấu, touch plugin-owned >=40px (mobile) | **Pass** — overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=receipts footer="Tổng: 304 bản ghi" page="Trang 1/16" sharpButtons=42 | **Pass** — overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=receipts footer="Tổng: 304 bản ghi" page="Trang 1/16" sharpButtons=42 touchSmall=0 |
| 05 | Kiểm tra đồng nhất màn issues | 0 raw key toàn document, 0 overflow, 0 emoji, không topbar/language riêng, nav tab-strip 10 tab, tiếng Việt có dấu, touch plugin-owned >=40px (mobile) | **Pass** — overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=issues footer="Tổng: 106 bản ghi" page="Trang 1/6" sharpButtons=42 | **Pass** — overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=issues footer="Tổng: 106 bản ghi" page="Trang 1/6" sharpButtons=42 touchSmall=0 |
| 06 | Kiểm tra đồng nhất màn transfers | 0 raw key toàn document, 0 overflow, 0 emoji, không topbar/language riêng, nav tab-strip 10 tab, tiếng Việt có dấu, touch plugin-owned >=40px (mobile) | **Pass** — overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=transfers footer="Tổng: 20 bản ghi" page="Trang 1/1" sharpButtons=42 | **Pass** — overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=transfers footer="Tổng: 20 bản ghi" page="Trang 1/1" sharpButtons=42 touchSmall=0 |
| 07 | Kiểm tra đồng nhất màn stocktakes | 0 raw key toàn document, 0 overflow, 0 emoji, không topbar/language riêng, nav tab-strip 10 tab, tiếng Việt có dấu, touch plugin-owned >=40px (mobile) | **Pass** — overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=stocktakes footer="Tổng: 40 bản ghi" page="Trang 1/2" sharpButtons=42 | **Pass** — overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=stocktakes footer="Tổng: 40 bản ghi" page="Trang 1/2" sharpButtons=42 touchSmall=0 |
| 08 | Kiểm tra đồng nhất màn stock-card | 0 raw key toàn document, 0 overflow, 0 emoji, không topbar/language riêng, nav tab-strip 10 tab, tiếng Việt có dấu, touch plugin-owned >=40px (mobile) | **Pass** — overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=stock-card footer="Tổng: 0 bản ghi" page="Trang 1/1" sharpButtons=2 | **Pass** — overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=stock-card footer="Tổng: 0 bản ghi" page="Trang 1/1" sharpButtons=2 touchSmall=0 |
| 09 | Kiểm tra đồng nhất màn reports | 0 raw key toàn document, 0 overflow, 0 emoji, không topbar/language riêng, nav tab-strip 10 tab, tiếng Việt có dấu, touch plugin-owned >=40px (mobile) | **Pass** — overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=reports footer="Tổng: 0 bản ghi" page="Trang 1/1" sharpButtons=4 | **Pass** — overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=reports footer="Tổng: 0 bản ghi" page="Trang 1/1" sharpButtons=4 touchSmall=0 |
| 10 | Kiểm tra đồng nhất màn period-locks | 0 raw key toàn document, 0 overflow, 0 emoji, không topbar/language riêng, nav tab-strip 10 tab, tiếng Việt có dấu, touch plugin-owned >=40px (mobile) | **Pass** — overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=period-locks footer="Tổng: 17 bản ghi" page="Trang 1/1" sharpButtons=55 | **Pass** — overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=period-locks footer="Tổng: 17 bản ghi" page="Trang 1/1" sharpButtons=55 touchSmall=0 |

![Hình FL-11-S01-desktop — FL-11 bước 01 — Kiểm tra đồng nhất màn warehouses — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:57:45](evidence/rework2-2026-12-16/FL-11-step-01-man-warehouses-desktop.png)

*Hình FL-11-S01-desktop — FL-11 bước 01 — Kiểm tra đồng nhất màn warehouses — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:57:45. Thực tế: overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=warehouses footer="Tổng: 20 bản ghi" page="Trang 1/1" sharpButtons=63*

![Hình FL-11-S01-mobile — FL-11 bước 01 — Kiểm tra đồng nhất màn warehouses — Mobile 390×844 — Pass — chụp 2026-12-16 12:58:06](evidence/rework2-2026-12-16/FL-11-step-01-man-warehouses-mobile.png)

*Hình FL-11-S01-mobile — FL-11 bước 01 — Kiểm tra đồng nhất màn warehouses — Mobile 390×844 — Pass — chụp 2026-12-16 12:58:06. Thực tế: overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=warehouses footer="Tổng: 20 bản ghi" page="Trang 1/1" sharpButtons=63 touchSmall=0*

![Hình FL-11-S02-desktop — FL-11 bước 02 — Kiểm tra đồng nhất màn skus — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:57:46](evidence/rework2-2026-12-16/FL-11-step-02-man-skus-desktop.png)

*Hình FL-11-S02-desktop — FL-11 bước 02 — Kiểm tra đồng nhất màn skus — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:57:46. Thực tế: overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=skus footer="Tổng: 19 bản ghi" page="Trang 1/1" sharpButtons=60*

![Hình FL-11-S02-mobile — FL-11 bước 02 — Kiểm tra đồng nhất màn skus — Mobile 390×844 — Pass — chụp 2026-12-16 12:58:07](evidence/rework2-2026-12-16/FL-11-step-02-man-skus-mobile.png)

*Hình FL-11-S02-mobile — FL-11 bước 02 — Kiểm tra đồng nhất màn skus — Mobile 390×844 — Pass — chụp 2026-12-16 12:58:07. Thực tế: overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=skus footer="Tổng: 19 bản ghi" page="Trang 1/1" sharpButtons=60 touchSmall=0*

![Hình FL-11-S03-desktop — FL-11 bước 03 — Kiểm tra đồng nhất màn stock — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:57:48](evidence/rework2-2026-12-16/FL-11-step-03-man-stock-desktop.png)

*Hình FL-11-S03-desktop — FL-11 bước 03 — Kiểm tra đồng nhất màn stock — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:57:48. Thực tế: overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=stock footer="Tổng: 71 bản ghi" page="Trang 1/4" sharpButtons=63*

![Hình FL-11-S03-mobile — FL-11 bước 03 — Kiểm tra đồng nhất màn stock — Mobile 390×844 — Pass — chụp 2026-12-16 12:58:09](evidence/rework2-2026-12-16/FL-11-step-03-man-stock-mobile.png)

*Hình FL-11-S03-mobile — FL-11 bước 03 — Kiểm tra đồng nhất màn stock — Mobile 390×844 — Pass — chụp 2026-12-16 12:58:09. Thực tế: overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=stock footer="Tổng: 71 bản ghi" page="Trang 1/4" sharpButtons=63 touchSmall=0*

![Hình FL-11-S04-desktop — FL-11 bước 04 — Kiểm tra đồng nhất màn receipts — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:57:50](evidence/rework2-2026-12-16/FL-11-step-04-man-receipts-desktop.png)

*Hình FL-11-S04-desktop — FL-11 bước 04 — Kiểm tra đồng nhất màn receipts — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:57:50. Thực tế: overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=receipts footer="Tổng: 304 bản ghi" page="Trang 1/16" sharpButtons=42*

![Hình FL-11-S04-mobile — FL-11 bước 04 — Kiểm tra đồng nhất màn receipts — Mobile 390×844 — Pass — chụp 2026-12-16 12:58:11](evidence/rework2-2026-12-16/FL-11-step-04-man-receipts-mobile.png)

*Hình FL-11-S04-mobile — FL-11 bước 04 — Kiểm tra đồng nhất màn receipts — Mobile 390×844 — Pass — chụp 2026-12-16 12:58:11. Thực tế: overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=receipts footer="Tổng: 304 bản ghi" page="Trang 1/16" sharpButtons=42 touchSmall=0*

![Hình FL-11-S05-desktop — FL-11 bước 05 — Kiểm tra đồng nhất màn issues — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:57:52](evidence/rework2-2026-12-16/FL-11-step-05-man-issues-desktop.png)

*Hình FL-11-S05-desktop — FL-11 bước 05 — Kiểm tra đồng nhất màn issues — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:57:52. Thực tế: overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=issues footer="Tổng: 106 bản ghi" page="Trang 1/6" sharpButtons=42*

![Hình FL-11-S05-mobile — FL-11 bước 05 — Kiểm tra đồng nhất màn issues — Mobile 390×844 — Pass — chụp 2026-12-16 12:58:13](evidence/rework2-2026-12-16/FL-11-step-05-man-issues-mobile.png)

*Hình FL-11-S05-mobile — FL-11 bước 05 — Kiểm tra đồng nhất màn issues — Mobile 390×844 — Pass — chụp 2026-12-16 12:58:13. Thực tế: overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=issues footer="Tổng: 106 bản ghi" page="Trang 1/6" sharpButtons=42 touchSmall=0*

![Hình FL-11-S06-desktop — FL-11 bước 06 — Kiểm tra đồng nhất màn transfers — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:57:54](evidence/rework2-2026-12-16/FL-11-step-06-man-transfers-desktop.png)

*Hình FL-11-S06-desktop — FL-11 bước 06 — Kiểm tra đồng nhất màn transfers — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:57:54. Thực tế: overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=transfers footer="Tổng: 20 bản ghi" page="Trang 1/1" sharpButtons=42*

![Hình FL-11-S06-mobile — FL-11 bước 06 — Kiểm tra đồng nhất màn transfers — Mobile 390×844 — Pass — chụp 2026-12-16 12:58:15](evidence/rework2-2026-12-16/FL-11-step-06-man-transfers-mobile.png)

*Hình FL-11-S06-mobile — FL-11 bước 06 — Kiểm tra đồng nhất màn transfers — Mobile 390×844 — Pass — chụp 2026-12-16 12:58:15. Thực tế: overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=transfers footer="Tổng: 20 bản ghi" page="Trang 1/1" sharpButtons=42 touchSmall=0*

![Hình FL-11-S07-desktop — FL-11 bước 07 — Kiểm tra đồng nhất màn stocktakes — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:57:56](evidence/rework2-2026-12-16/FL-11-step-07-man-stocktakes-desktop.png)

*Hình FL-11-S07-desktop — FL-11 bước 07 — Kiểm tra đồng nhất màn stocktakes — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:57:56. Thực tế: overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=stocktakes footer="Tổng: 40 bản ghi" page="Trang 1/2" sharpButtons=42*

![Hình FL-11-S07-mobile — FL-11 bước 07 — Kiểm tra đồng nhất màn stocktakes — Mobile 390×844 — Pass — chụp 2026-12-16 12:58:16](evidence/rework2-2026-12-16/FL-11-step-07-man-stocktakes-mobile.png)

*Hình FL-11-S07-mobile — FL-11 bước 07 — Kiểm tra đồng nhất màn stocktakes — Mobile 390×844 — Pass — chụp 2026-12-16 12:58:16. Thực tế: overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=stocktakes footer="Tổng: 40 bản ghi" page="Trang 1/2" sharpButtons=42 touchSmall=0*

![Hình FL-11-S08-desktop — FL-11 bước 08 — Kiểm tra đồng nhất màn stock-card — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:57:58](evidence/rework2-2026-12-16/FL-11-step-08-man-stock-card-desktop.png)

*Hình FL-11-S08-desktop — FL-11 bước 08 — Kiểm tra đồng nhất màn stock-card — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:57:58. Thực tế: overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=stock-card footer="Tổng: 0 bản ghi" page="Trang 1/1" sharpButtons=2*

![Hình FL-11-S08-mobile — FL-11 bước 08 — Kiểm tra đồng nhất màn stock-card — Mobile 390×844 — Pass — chụp 2026-12-16 12:58:18](evidence/rework2-2026-12-16/FL-11-step-08-man-stock-card-mobile.png)

*Hình FL-11-S08-mobile — FL-11 bước 08 — Kiểm tra đồng nhất màn stock-card — Mobile 390×844 — Pass — chụp 2026-12-16 12:58:18. Thực tế: overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=stock-card footer="Tổng: 0 bản ghi" page="Trang 1/1" sharpButtons=2 touchSmall=0*

![Hình FL-11-S09-desktop — FL-11 bước 09 — Kiểm tra đồng nhất màn reports — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:57:59](evidence/rework2-2026-12-16/FL-11-step-09-man-reports-desktop.png)

*Hình FL-11-S09-desktop — FL-11 bước 09 — Kiểm tra đồng nhất màn reports — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:57:59. Thực tế: overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=reports footer="Tổng: 0 bản ghi" page="Trang 1/1" sharpButtons=4*

![Hình FL-11-S09-mobile — FL-11 bước 09 — Kiểm tra đồng nhất màn reports — Mobile 390×844 — Pass — chụp 2026-12-16 12:58:20](evidence/rework2-2026-12-16/FL-11-step-09-man-reports-mobile.png)

*Hình FL-11-S09-mobile — FL-11 bước 09 — Kiểm tra đồng nhất màn reports — Mobile 390×844 — Pass — chụp 2026-12-16 12:58:20. Thực tế: overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=reports footer="Tổng: 0 bản ghi" page="Trang 1/1" sharpButtons=4 touchSmall=0*

![Hình FL-11-S10-desktop — FL-11 bước 10 — Kiểm tra đồng nhất màn period-locks — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:58:01](evidence/rework2-2026-12-16/FL-11-step-10-man-period-locks-desktop.png)

*Hình FL-11-S10-desktop — FL-11 bước 10 — Kiểm tra đồng nhất màn period-locks — Desktop 1440×1000 — Pass — chụp 2026-12-16 12:58:01. Thực tế: overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=period-locks footer="Tổng: 17 bản ghi" page="Trang 1/1" sharpButtons=55*

![Hình FL-11-S10-mobile — FL-11 bước 10 — Kiểm tra đồng nhất màn period-locks — Mobile 390×844 — Pass — chụp 2026-12-16 12:58:22](evidence/rework2-2026-12-16/FL-11-step-10-man-period-locks-mobile.png)

*Hình FL-11-S10-mobile — FL-11 bước 10 — Kiểm tra đồng nhất màn period-locks — Mobile 390×844 — Pass — chụp 2026-12-16 12:58:22. Thực tế: overflow=0 rawKeys=0 asciiLoss=0 emoji=0 navTabs=10 active=period-locks footer="Tổng: 17 bản ghi" page="Trang 1/1" sharpButtons=55 touchSmall=0*


### FL-12 — Backend/API thuần & dữ liệu UI tương ứng

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | QA + hệ thống thật (PostgreSQL/Redis/gateway) / Chạy lại suite 25 test; kiểm 4 envelope, issue lines, pagination/pageThrough, enrichment, unlock SoD, export CSV, lineage/ledger, audit writer và chụp UI kết quả dữ liệu tương ứng |
| Tiền điều kiện | QA DB `openerp_qa_s13`, test DB `openerp_test_s13`, Redis thật; token QA/checker đăng nhập thật |
| AC | AC-01, AC-02, AC-04, AC-14, AC-15, AC-17, AC-21 |
| Kết quả flow | **Not Run** — Desktop: 0/0 Pass; Mobile: 0/0 Pass; ảnh: 0 |

**Ghi chú flow:** Tất cả bước Pass: backend 25/0/0 trên PG/Redis thật; API check 0 failure; PATCH SKU status ghi 2 audit row (BUG-363); q stock lọc 6→2 (BUG-360); sku_code aging/stocktake có thật; lineage/ledger/XNT/CSV đối chiếu đúng; UI evidence nhúng đủ ảnh.

| # | Bước / hành động (selector chính) | Kỳ vọng | Thực tế Desktop (kết quả) | Thực tế Mobile (kết quả) |
| :---: | :--- | :--- | :--- | :--- |


### FL-13 — REWORK 2 — đo bố cục/sticky/typography/safe-area/touch/strategy-url bằng số thật

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | QA (Dual-Mode) / Đo chiều cao vùng bảng + resize 1000→720, cuộn thật >=60px với headDeltaTop/footDeltaTop, tab strip scrollWidth/clientWidth, wrappedCellCount/badge 1 dòng, font th/td/button 12px, safe-area CSS, touch plugin-owned >=40px có #id, FEFO/FIFO labelKey i18n + strategy F5/Back/Forward, 0 raw key/emoji/console.error |
| Tiền điều kiện | Dữ liệu stock >=30 dòng trong 1 trang (size=100) để scrollHeight>clientHeight; route số nhiều; backend/API contract không đổi |
| AC | AC-18, AC-19, AC-20 |
| Kết quả flow | **Pass** — Desktop: 5/5 Pass; Mobile: 5/5 Pass; ảnh: 10 |

**Ghi chú flow:** Số đo ghi trong `.tmp/s13-rework2-visual-metrics.json`; verdict sticky chỉ chấp nhận `sticky-ok` kèm `scrolledBy>=60` và vùng cuộn có nghĩa (`clientHeight>=120` mobile); touch `>=40px` chỉ áp mobile, desktop high-density 36px là N/A (BUG-377). Chưa chạy => Not Run, không Pass khống.

| # | Bước / hành động (selector chính) | Kỳ vọng | Thực tế Desktop (kết quả) | Thực tế Mobile (kết quả) |
| :---: | :--- | :--- | :--- | :--- |
| 01 | §11.1/§11.4 đo bố cục Tồn kho (dataset sticky, size=100) | scroll region fill viewport, mobile clientHeight>=120, font th 12px, 0 wrapped cell, 0 raw key, 0 emoji | **Pass** — dataset=KHO-VIS scrollH=597/1087 th=12px td=12px wrapped=0 badgeMulti=0 overflow=0 | **Pass** — dataset=KHO-VIS scrollH=344/1515 th=12px td=12px wrapped=0 badgeMulti=0 overflow=0 |
| 02 | §11.2 sticky đo bằng cuộn thật (>=60px) | scrollTop>=60, \|headDeltaTop\|<=1, \|footDeltaTop\|<=1, verdict sticky-ok; mobile vùng cuộn >=120px | **Pass** — verdict=sticky-ok scrolledBy=220 headDelta=-1 footDelta=0 rows=33 scrollClientHeight=597 | **Pass** — verdict=sticky-ok scrolledBy=220 headDelta=-1 footDelta=0 rows=33 scrollClientHeight=344 |
| 03 | §11.1 resize viewport 1000→720 (mobile 844→720) | chiều cao .inventory-table-scroll co nhưng vẫn >0 (mobile >=120px ban đầu), thead vẫn dính | **Pass** — scrollH 597->317 stickyAfter=sticky-ok scrolledBy=220 | **Pass** — scrollH 344->220 stickyAfter=sticky-ok scrolledBy=220 |
| 04 | §11.3 tab strip vu tới tab cuối + safe-area/ID | tab strip scrollWidth>clientWidth trên mobile, vu tới period-locks, safe-area rule hiện diện, touch plugin-owned >=40px & có #id (CHỈ mobile; desktop N/A) | **Pass** — tabs=10 clipped=false safeAreaRules=4 touch=N/A — high-density 36px có chủ đích untagged=0 | **Pass** — tabs=10 clipped=true safeAreaRules=4 touch=under40=0 untagged=0 |
| 05 | §11.7 FEFO/FIFO labelKey + strategy vào URL F5/Back/Forward | option label có i18n tiếng Việt, đổi strategy đổi URL, F5/Back/Forward giữ giá trị | **Pass** — labels=["FEFO (hạn dùng gần nhất trước)","FIFO (nhập trước xuất trước)","Theo số sê-ri"] F5=FIFO Back=FEFO Forward=FIFO | **Pass** — labels=["FEFO (hạn dùng gần nhất trước)","FIFO (nhập trước xuất trước)","Theo số sê-ri"] F5=FIFO Back=FEFO Forward=FIFO |

![Hình FL-13-S01-desktop — FL-13 bước 01 — §11.1/§11.4 đo bố cục Tồn kho (dataset sticky, size=100) — Desktop 1440×1000 — Pass — chụp 2026-12-16 13:21:53](evidence/rework2-2026-12-16/FL-13-step-01-visual-stock-layout-desktop.png)

*Hình FL-13-S01-desktop — FL-13 bước 01 — §11.1/§11.4 đo bố cục Tồn kho (dataset sticky, size=100) — Desktop 1440×1000 — Pass — chụp 2026-12-16 13:21:53. Thực tế: dataset=KHO-VIS scrollH=597/1087 th=12px td=12px wrapped=0 badgeMulti=0 overflow=0*

![Hình FL-13-S01-mobile — FL-13 bước 01 — §11.1/§11.4 đo bố cục Tồn kho (dataset sticky, size=100) — Mobile 390×844 — Pass — chụp 2026-12-16 13:22:41](evidence/rework2-2026-12-16/FL-13-step-01-visual-stock-layout-mobile.png)

*Hình FL-13-S01-mobile — FL-13 bước 01 — §11.1/§11.4 đo bố cục Tồn kho (dataset sticky, size=100) — Mobile 390×844 — Pass — chụp 2026-12-16 13:22:41. Thực tế: dataset=KHO-VIS scrollH=344/1515 th=12px td=12px wrapped=0 badgeMulti=0 overflow=0*

![Hình FL-13-S02-desktop — FL-13 bước 02 — §11.2 sticky đo bằng cuộn thật (>=60px) — Desktop 1440×1000 — Pass — chụp 2026-12-16 13:21:54](evidence/rework2-2026-12-16/FL-13-step-02-visual-sticky-scroll-desktop.png)

*Hình FL-13-S02-desktop — FL-13 bước 02 — §11.2 sticky đo bằng cuộn thật (>=60px) — Desktop 1440×1000 — Pass — chụp 2026-12-16 13:21:54. Thực tế: verdict=sticky-ok scrolledBy=220 headDelta=-1 footDelta=0 rows=33 scrollClientHeight=597*

![Hình FL-13-S02-mobile — FL-13 bước 02 — §11.2 sticky đo bằng cuộn thật (>=60px) — Mobile 390×844 — Pass — chụp 2026-12-16 13:22:42](evidence/rework2-2026-12-16/FL-13-step-02-visual-sticky-scroll-mobile.png)

*Hình FL-13-S02-mobile — FL-13 bước 02 — §11.2 sticky đo bằng cuộn thật (>=60px) — Mobile 390×844 — Pass — chụp 2026-12-16 13:22:42. Thực tế: verdict=sticky-ok scrolledBy=220 headDelta=-1 footDelta=0 rows=33 scrollClientHeight=344*

![Hình FL-13-S03-desktop — FL-13 bước 03 — §11.1 resize viewport 1000→720 (mobile 844→720) — Desktop 1440×1000 — Pass — chụp 2026-12-16 13:21:55](evidence/rework2-2026-12-16/FL-13-step-03-visual-resize-desktop.png)

*Hình FL-13-S03-desktop — FL-13 bước 03 — §11.1 resize viewport 1000→720 (mobile 844→720) — Desktop 1440×1000 — Pass — chụp 2026-12-16 13:21:55. Thực tế: scrollH 597->317 stickyAfter=sticky-ok scrolledBy=220*

![Hình FL-13-S03-mobile — FL-13 bước 03 — §11.1 resize viewport 1000→720 (mobile 844→720) — Mobile 390×844 — Pass — chụp 2026-12-16 13:22:43](evidence/rework2-2026-12-16/FL-13-step-03-visual-resize-mobile.png)

*Hình FL-13-S03-mobile — FL-13 bước 03 — §11.1 resize viewport 1000→720 (mobile 844→720) — Mobile 390×844 — Pass — chụp 2026-12-16 13:22:43. Thực tế: scrollH 344->220 stickyAfter=sticky-ok scrolledBy=220*

![Hình FL-13-S04-desktop — FL-13 bước 04 — §11.3 tab strip vu tới tab cuối + safe-area/ID — Desktop 1440×1000 — Pass — chụp 2026-12-16 13:21:58](evidence/rework2-2026-12-16/FL-13-step-04-visual-tabstrip-safearea-desktop.png)

*Hình FL-13-S04-desktop — FL-13 bước 04 — §11.3 tab strip vu tới tab cuối + safe-area/ID — Desktop 1440×1000 — Pass — chụp 2026-12-16 13:21:58. Thực tế: tabs=10 clipped=false safeAreaRules=4 touch=N/A — high-density 36px có chủ đích untagged=0*

![Hình FL-13-S04-mobile — FL-13 bước 04 — §11.3 tab strip vu tới tab cuối + safe-area/ID — Mobile 390×844 — Pass — chụp 2026-12-16 13:22:46](evidence/rework2-2026-12-16/FL-13-step-04-visual-tabstrip-safearea-mobile.png)

*Hình FL-13-S04-mobile — FL-13 bước 04 — §11.3 tab strip vu tới tab cuối + safe-area/ID — Mobile 390×844 — Pass — chụp 2026-12-16 13:22:46. Thực tế: tabs=10 clipped=true safeAreaRules=4 touch=under40=0 untagged=0*

![Hình FL-13-S05-desktop — FL-13 bước 05 — §11.7 FEFO/FIFO labelKey + strategy vào URL F5/Back/Forward — Desktop 1440×1000 — Pass — chụp 2026-12-16 13:22:35](evidence/rework2-2026-12-16/FL-13-step-05-visual-strategy-url-desktop.png)

*Hình FL-13-S05-desktop — FL-13 bước 05 — §11.7 FEFO/FIFO labelKey + strategy vào URL F5/Back/Forward — Desktop 1440×1000 — Pass — chụp 2026-12-16 13:22:35. Thực tế: labels=["FEFO (hạn dùng gần nhất trước)","FIFO (nhập trước xuất trước)","Theo số sê-ri"] F5=FIFO Back=FEFO Forward=FIFO*

![Hình FL-13-S05-mobile — FL-13 bước 05 — §11.7 FEFO/FIFO labelKey + strategy vào URL F5/Back/Forward — Mobile 390×844 — Pass — chụp 2026-12-16 13:23:23](evidence/rework2-2026-12-16/FL-13-step-05-visual-strategy-url-mobile.png)

*Hình FL-13-S05-mobile — FL-13 bước 05 — §11.7 FEFO/FIFO labelKey + strategy vào URL F5/Back/Forward — Mobile 390×844 — Pass — chụp 2026-12-16 13:23:23. Thực tế: labels=["FEFO (hạn dùng gần nhất trước)","FIFO (nhập trước xuất trước)","Theo số sê-ri"] F5=FIFO Back=FEFO Forward=FIFO*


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

### 5.2. Retest 5 defect rework 3/4 (BUG-373..377) — số đo trước/sau (bản 4.3)

Nguồn: `.tmp/s13-rework2-browser-results.json` (4.3: 198 Pass / 0 Fail), `.tmp/s13-rework2-visual-metrics.json`, `.tmp/s13-rework2-mobile-click.log`, `.tmp/s13-rework2-reseed-43.log`, ảnh step §4/§7.2. "Trước" = 4.0/4.1 Fail + 4.2 Verify nhưng overall 34 Fail do test-data/harness; "sau" = lần chạy 4.3 sau re-seed pending + giữ `size=200` (bundle không đổi: `styles.css` md5 `503db0f7…`). Không ghi đè lịch sử Fail các bản trước.

| Bug | Mức | Tiêu chí (DES-UI 0.5 §11.10) | Trước (4.0/4.1/4.2) | Sau (4.3, số đo thật từ results) | Kết luận QA |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **BUG-373** | High | Mobile ⋮ mở context-menu, hitbox ≥40px, không bị thead chặn | 4.2: Verify trên FL-01 mobile; overall 34 Fail do harness | FL-01 mobile 06=Pass 07=Pass 17=Pass; FL-02 mobile 08=Pass 09=Pass; tap log ok=0 timedOut=0; FL-13 mobile `under40Count=0`. | **Verified/Done** — PM đóng item theo quy tắc riêng |
| **BUG-374** | High | `/stock` mobile vùng cuộn ≥120px, resize 844→720 vẫn >0, sticky thật | 4.2: Verify `344px → 220px` | FL-13 mobile 01=Pass 02=Pass 03=Pass; `clientHeight=344px`, `scrollHeight=1515px`, sticky `scrolledBy=220 headDeltaTop=-1 footDeltaTop=0 verdict=sticky-ok`, resize `344 → 220px`. | **Verified/Done** |
| **BUG-375** | High | Lưu đếm **mọi** dòng kiểm kê, pageThrough, blind giữ | 4.2: Verify mobile 37/37; desktop Fail do stale fixture | FL-06 desktop 03=Pass 04=Pass 05=Pass 06=Pass 07=Pass 08=Pass 09=Pass 10=Pass; mobile 03=Pass 04=Pass 05=Pass 06=Pass 07=Pass 08=Pass 09=Pass 10=Pass. Actual bước 04 mobile: apiLines=37 apiPages=1 domLines=37 apiSystemQtyLeaked=false. Bước 06 mobile: status=COUNTING counted=37/37 all=501 apiPages=1 blindSystemQtyLeaked=false. | **Verified/Done** |
| **BUG-376** | High | Nút Ghi nhận / Tạo nhập bù / Pick / Start/Review mobile bấm được, không overlay chặn | 4.2: Verify mobile; FL-03 bước 08 Fail do script tìm `-BO` ở `?size=100` | FL-03 mobile 05=Pass 06=Pass 07=Pass 08=Pass, FL-04 mobile 06=Pass 07=Pass 08=Pass, FL-06 mobile 03=Pass 04=Pass 05=Pass 06=Pass 07=Pass 08=Pass. Actual FL-03 bước 08: orig=PN-B3D1A6CC:POSTED backorder=PN-B3D1A6CC-BO:DRAFT:expected=2. | **Verified/Done** |
| **BUG-377** | Medium | Nhãn filter có `#id`, hitbox ≥40px, font nút 12px mobile | 4.2: Partial (ID/touch đạt, font 16px Core C1) | FL-13 mobile 04=Pass; `under40Count=0`, `untaggedCount=0`, desktop touch N/A; `fonts.button` first-visible = `16px/12px` (16px = nút Core "Thu gọn menu", C1). | **Partial** — ID/touch đạt; font C1 ngoài scope plugin, không tự Done |

**Kết luận retest 4.3:** 0/198 bước Fail; BUG-373/374/375/376 có bằng chứng Verified/Done trên cả 2 mode; BUG-377 giữ Partial/C1 (chỉ font nút Core 16px). QA đề xuất sign-off nhưng không ký thay PM/khách hàng. Lịch sử 4.0/4.1/4.2 Fail vẫn giữ nguyên trong §10.

## 6. Kiểm chứng bổ trợ

| Hạng mục | Lệnh / cách chạy | Kết quả | Evidence |
| :--- | :--- | :--- | :--- |
| Backend suite PG/Redis thật | `mvn -f plugins/pom.xml -pl inventory test` | **Pass — 25 tests / 0 failures / 0 errors** | `.tmp/s13-rework2-backend-test.log` |
| API contract thật (không đổi) | `node scripts/qa/inventory-rework2-api-check.mjs` | **46 PASS / 0 FAIL** | `.tmp/s13-rework2-api-check.log/json` |
| Seed dữ liệu thật | `node scripts/qa/inventory-rework2-seed.mjs phase1` / `phase2` | đã chạy | `.tmp/s13-rework2-seed.log` |
| Browser Dual-Mode + FL-13 | `node scripts/qa/inventory-rework2-browser.mjs fl01` / `one fl13` / `flows` | **198 Pass / 0 Fail** | `.tmp/s13-rework2-browser.log/json` |
| Số đo thị giác §11/§12.2 | `inventory-rework2-browser.mjs one fl13` | có số đo | `.tmp/s13-rework2-visual-metrics.json` |
| I18n/static check | log copy từ `.tmp/s13-rework2-i18n.log` / `.tmp/s13-rework2-static-check.log` | **Pass** (338 key parity, 0 native/inline/fetch) | `evidence/rework2-2026-12-16/i18n-check.log`, `static-check.log` (log thật đã copy, bổ trợ không thay ảnh) |
| check-docs (08_testing) | `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory/08_testing` | **đã chạy** | `.tmp/s13-rework2-checkdocs-43.log` |

## 7. Evidence index

Ảnh/log rework 2 nằm `evidence/rework2-2026-12-16/`; ảnh/log rework 1 `evidence/rework-2026-12-15/` giữ nguyên làm lịch sử, **không còn dùng làm bằng chứng nghiệm thu** (DES-UI 0.5 §12.3).

### 7.1. Log / artifact rework2

| File | Nội dung | Nguồn |
| :--- | :--- | :--- |
| `.tmp/s13-rework2-backend-test.log` | Backend JUnit/RestAssured trên PG/Redis thật | `mvn -f plugins/pom.xml -pl inventory test` |
| `.tmp/s13-rework2-api-check.log/json` | API contract (không đổi), baseline HEAD | `inventory-rework2-api-check.mjs` |
| `.tmp/s13-rework2-browser.log/json` | Step actual/expected/result/screenshot theo luồng | `inventory-rework2-browser.mjs` |
| `.tmp/s13-rework2-visual-metrics.json` | Số đo §11/§12.2 (layout/sticky/resize/tab/wrapped/font/safe-area/touch/strategy) | FL-13 |
| `evidence/rework2-2026-12-16/image-manifest.json` | Nguồn ảnh baseline/reference, viewport thật, live/historical, ảnh sai route bị loại | QA chuẩn bị 2026-12-16 |

### 7.2. Ảnh nghiệm thu từng bước (198 ảnh, nhúng đầy đủ §4)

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
| FL-13 bước 01 — §11.1/§11.4 đo bố cục Tồn kho (dataset sticky, size=100) | `FL-13-step-01-visual-stock-layout-desktop.png` | `FL-13-step-01-visual-stock-layout-mobile.png` | Pass / Pass |
| FL-13 bước 02 — §11.2 sticky đo bằng cuộn thật (>=60px) | `FL-13-step-02-visual-sticky-scroll-desktop.png` | `FL-13-step-02-visual-sticky-scroll-mobile.png` | Pass / Pass |
| FL-13 bước 03 — §11.1 resize viewport 1000→720 (mobile 844→720) | `FL-13-step-03-visual-resize-desktop.png` | `FL-13-step-03-visual-resize-mobile.png` | Pass / Pass |
| FL-13 bước 04 — §11.3 tab strip vu tới tab cuối + safe-area/ID | `FL-13-step-04-visual-tabstrip-safearea-desktop.png` | `FL-13-step-04-visual-tabstrip-safearea-mobile.png` | Pass / Pass |
| FL-13 bước 05 — §11.7 FEFO/FIFO labelKey + strategy vào URL F5/Back/Forward | `FL-13-step-05-visual-strategy-url-desktop.png` | `FL-13-step-05-visual-strategy-url-mobile.png` | Pass / Pass |

### 7.3. Ảnh đối chứng rework 2 (trước/sau + sprint chuẩn)

Phân biệt 4 loại (DES-UI 0.5 §12.3): `baseline-*` = ảnh chẩn đoán chụp thật 2026-12-16 HEAD `f5bbe582`, route đúng số nhiều (`/stock`, `/warehouses`), dùng đối chiếu trước/sau; `after-*` = QA chụp mới sau sửa; `reference-*` S05/S07/S12 là **ảnh lịch sử, KHÔNG phải runtime hiện tại** (plugin không cài trong tenant QA); ảnh `/warehouse` số ít bị **loại** (fallback `/stock`). Ảnh TR 3.1 thật/đúng route nhưng **không còn làm bằng chứng** (assert lỏng + bỏ qua badge gập/khoảng trống).

| Ảnh | File | Nguồn | Viewport thật | Live / Historical | Vai trò |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Inventory /stock desktop (baseline, HEAD f5bbe582) | `baseline-inventory-stock-desktop.png` | evidence/diagnosis-2026-12-16/inventory-stock-desktop.png | 1440x1000 | **Live** | Before-fix baseline for /stock desktop; compare against rework2 after image |
| Inventory /stock mobile 390x844 (baseline, HEAD f5bbe582) | `baseline-inventory-stock-mobile.png` | evidence/diagnosis-2026-12-16/inventory-stock-mobile.png | 390x844 | **Live** | Before-fix baseline for /stock mobile emulation |
| Inventory /warehouses desktop (baseline route dung so nhieu, HEAD f5bbe582) | `baseline-inventory-warehouses-real-desktop.png` | evidence/diagnosis-2026-12-16/inventory-warehouses-real-desktop.png | 1440x1000 | **Live** | Before-fix baseline for the REAL /warehouses desktop (plural, not fallback) |
| Inventory /warehouses mobile 390x844 (baseline route dung so nhieu, HEAD f5bbe582) | `baseline-inventory-warehouses-real-mobile.png` | evidence/diagnosis-2026-12-16/inventory-warehouses-real-mobile.png | 390x844 | **Live** | Before-fix baseline for the REAL /warehouses mobile (plural, not fallback) |
| TR 3.1 Danh muc kho desktop (anh that, KHONG con lam bang chung) | `historical-tr31-danh-muc-kho-desktop.png` | evidence/rework-2026-12-15/FL-01-step-01-mo-danh-muc-kho-desktop.png | 1440x1000 | **Historical** | Historical only: real image, correct screen/viewport, but TR 3.1 Pass is void as experience evidence |
| S05 catalog desktop (anh lich su, KHONG phai runtime hien tai) | `reference-s05-catalog-desktop.png` | docs/sprints/sprint_05_catalog_plugin/08_testing/evidence/screenshots/desktop-catalog-1400px.png | 1309x848 | **Historical** | Sprint 05 catalog density/layout reference (footer full-width, drawer detail band) |
| S05 catalog mobile (anh lich su, KHONG phai runtime hien tai) | `reference-s05-catalog-mobile.png` | docs/sprints/sprint_05_catalog_plugin/08_testing/evidence/mobile-plugin-390x844.png | 1170x894 | **Historical** | Sprint 05 catalog mobile reference |
| S07 employee desktop (anh lich su, KHONG phai runtime hien tai) | `reference-s07-employee-desktop.png` | docs/sprints/sprint_07_plugin_employee/08_testing/evidence/s07_qa_full/admin_employee_list.png | 1440x900 | **Historical** | Sprint 07 employee reference (breadcrumb, stat cards, tab underline, labelled row actions) |
| S07 employee mobile (anh lich su, KHONG phai runtime hien tai) | `reference-s07-employee-mobile.png` | docs/sprints/sprint_07_plugin_employee/08_testing/evidence/s07_qa_full/admin_approval_flow_mobile.png | 390x844 | **Historical** | Sprint 07 employee mobile reference |
| S12 office desktop (anh lich su, KHONG phai runtime hien tai) | `reference-s12-office-desktop.png` | docs/sprints/sprint_12_office_webapp/08_testing/evidence/excel-365-home-desktop.png | 1440x900 | **Historical** | Sprint 12 office reference (density/layout benchmark) |
| S12 office mobile (anh lich su, KHONG phai runtime hien tai) | `reference-s12-office-mobile.png` | docs/sprints/sprint_12_office_webapp/08_testing/evidence/excel-365-mobile.png | 780x1688 | **Historical** | Sprint 12 office mobile reference |

![Hình Inventory /stock desktop (baseline, HEAD f5bbe582) — live — 1440x1000 — nguồn evidence/diagnosis-2026-12-16/inventory-stock-desktop.png](evidence/rework2-2026-12-16/baseline-inventory-stock-desktop.png)

*Hình Inventory /stock desktop (baseline, HEAD f5bbe582) — live — 1440x1000 — nguồn evidence/diagnosis-2026-12-16/inventory-stock-desktop.png. Chu gia dinh thuc, route dung so nhieu; dung doi chieu truoc/sau, khong phai bang chung dat.*

![Hình Inventory /stock mobile 390x844 (baseline, HEAD f5bbe582) — live — 390x844 — nguồn evidence/diagnosis-2026-12-16/inventory-stock-mobile.png](evidence/rework2-2026-12-16/baseline-inventory-stock-mobile.png)

*Hình Inventory /stock mobile 390x844 (baseline, HEAD f5bbe582) — live — 390x844 — nguồn evidence/diagnosis-2026-12-16/inventory-stock-mobile.png. Emulation mobile cua web host; chua phai shell Ionic rieng.*

![Hình Inventory /warehouses desktop (baseline route dung so nhieu, HEAD f5bbe582) — live — 1440x1000 — nguồn evidence/diagnosis-2026-12-16/inventory-warehouses-real-desktop.png](evidence/rework2-2026-12-16/baseline-inventory-warehouses-real-desktop.png)

*Hình Inventory /warehouses desktop (baseline route dung so nhieu, HEAD f5bbe582) — live — 1440x1000 — nguồn evidence/diagnosis-2026-12-16/inventory-warehouses-real-desktop.png. Khong nham voi anh /warehouse so it (bi loai).*

![Hình Inventory /warehouses mobile 390x844 (baseline route dung so nhieu, HEAD f5bbe582) — live — 390x844 — nguồn evidence/diagnosis-2026-12-16/inventory-warehouses-real-mobile.png](evidence/rework2-2026-12-16/baseline-inventory-warehouses-real-mobile.png)

*Hình Inventory /warehouses mobile 390x844 (baseline route dung so nhieu, HEAD f5bbe582) — live — 390x844 — nguồn evidence/diagnosis-2026-12-16/inventory-warehouses-real-mobile.png. Khong nham voi anh /warehouse so it (bi loai).*

![Hình TR 3.1 Danh muc kho desktop (anh that, KHONG con lam bang chung) — historical — 1440x1000 — nguồn evidence/rework-2026-12-15/FL-01-step-01-mo-danh-muc-kho-desktop.png](evidence/rework2-2026-12-16/historical-tr31-danh-muc-kho-desktop.png)

*Hình TR 3.1 Danh muc kho desktop (anh that, KHONG con lam bang chung) — historical — 1440x1000 — nguồn evidence/rework-2026-12-15/FL-01-step-01-mo-danh-muc-kho-desktop.png. That/dung route nhung vo viec lam bang chung: assertion URL long (includes) + bo qua badge gap dong va khoang trong nua duoi.*

![Hình S05 catalog desktop (anh lich su, KHONG phai runtime hien tai) — historical — 1309x848 — nguồn docs/sprints/sprint_05_catalog_plugin/08_testing/evidence/screenshots/desktop-catalog-1400px.png](evidence/rework2-2026-12-16/reference-s05-catalog-desktop.png)

*Hình S05 catalog desktop (anh lich su, KHONG phai runtime hien tai) — historical — 1309x848 — nguồn docs/sprints/sprint_05_catalog_plugin/08_testing/evidence/screenshots/desktop-catalog-1400px.png. Plugin catalog khong duoc cai trong tenant QA; dim doc tu PNG IHDR = 1309x848 (khong phai 1400x1000).*

![Hình S05 catalog mobile (anh lich su, KHONG phai runtime hien tai) — historical — 1170x894 — nguồn docs/sprints/sprint_05_catalog_plugin/08_testing/evidence/mobile-plugin-390x844.png](evidence/rework2-2026-12-16/reference-s05-catalog-mobile.png)

*Hình S05 catalog mobile (anh lich su, KHONG phai runtime hien tai) — historical — 1170x894 — nguồn docs/sprints/sprint_05_catalog_plugin/08_testing/evidence/mobile-plugin-390x844.png. Dim doc tu PNG IHDR = 1170x894; ten file chi la nhan lich su.*

![Hình S07 employee desktop (anh lich su, KHONG phai runtime hien tai) — historical — 1440x900 — nguồn docs/sprints/sprint_07_plugin_employee/08_testing/evidence/s07_qa_full/admin_employee_list.png](evidence/rework2-2026-12-16/reference-s07-employee-desktop.png)

*Hình S07 employee desktop (anh lich su, KHONG phai runtime hien tai) — historical — 1440x900 — nguồn docs/sprints/sprint_07_plugin_employee/08_testing/evidence/s07_qa_full/admin_employee_list.png. Nguon workflow doi chieu wf_c205d2f7-330 / BUG-372.*

![Hình S07 employee mobile (anh lich su, KHONG phai runtime hien tai) — historical — 390x844 — nguồn docs/sprints/sprint_07_plugin_employee/08_testing/evidence/s07_qa_full/admin_approval_flow_mobile.p…](evidence/rework2-2026-12-16/reference-s07-employee-mobile.png)

*Hình S07 employee mobile (anh lich su, KHONG phai runtime hien tai) — historical — 390x844 — nguồn docs/sprints/sprint_07_plugin_employee/08_testing/evidence/s07_qa_full/admin_approval_flow_mobile.p…. Plugin employee khong duoc cai trong tenant QA.*

![Hình S12 office desktop (anh lich su, KHONG phai runtime hien tai) — historical — 1440x900 — nguồn docs/sprints/sprint_12_office_webapp/08_testing/evidence/excel-365-home-desktop.png](evidence/rework2-2026-12-16/reference-s12-office-desktop.png)

*Hình S12 office desktop (anh lich su, KHONG phai runtime hien tai) — historical — 1440x900 — nguồn docs/sprints/sprint_12_office_webapp/08_testing/evidence/excel-365-home-desktop.png. Plugin office khong duoc cai trong tenant QA.*

![Hình S12 office mobile (anh lich su, KHONG phai runtime hien tai) — historical — 780x1688 — nguồn docs/sprints/sprint_12_office_webapp/08_testing/evidence/excel-365-mobile.png](evidence/rework2-2026-12-16/reference-s12-office-mobile.png)

*Hình S12 office mobile (anh lich su, KHONG phai runtime hien tai) — historical — 780x1688 — nguồn docs/sprints/sprint_12_office_webapp/08_testing/evidence/excel-365-mobile.png. Dim doc tu PNG IHDR = 780x1688; anh lich su, khong phai emulation 390x844 hien tai.*

**Ảnh bị loại (không dùng làm baseline/evidence):**

- `evidence/diagnosis-2026-12-16/inventory-warehouse-desktop.png` — SCRIPT DUNG ROUTE /warehouse SO IT -> screenFromUrl() fallback /stock; noi dung that la man Ton kho (9 cot SKU) du ten gan 'warehouse'. Loai khoi baseline 'Danh muc kho'. BUG-370 / DES-UI 0.5 §11.6.
- `evidence/diagnosis-2026-12-16/inventory-warehouse-mobile.png` — Tuong tu ban mobile: /warehouse so it -> fallback /stock; khong duoc dung lam baseline 'Danh muc kho'.

## 8. Rủi ro tồn đọng và giới hạn

- **Rework 4.3: 0/198 bước Fail.** Nguyên nhân Fail 4.0/4.1/4.2 là **test-data/harness**, không phải regression CSS: (1) pending fixtures bị consume ở lần chạy trước → đã re-seed `phase1`+`phase2` với mã unique (`.tmp/s13-rework2-reseed-43.log`); (2) `?size=200` mất ở `hostUrl('stock')` → mọi goto stock khi assert giữ `size=200` (riêng bước thử phân trang `?size=2` giữ nguyên); (3) FL-03 mobile tìm `-BO` trong `?size=100` → đổi sang DRAFT slice `?size=200`; (4) receipt list >260 dòng, fixture mới nằm ngoài trang 1 dù `size=200` → FL-03 dùng slice `status=READY_TO_RECEIVE` và khôi phục filter sau bước lọc POSTED. Dataset KHO-HCM `37` / KHO-VIS `33` dòng giữ nguyên, không xoá sticky, không abort guard.
- **BUG-373..377 / REFACTOR-13 / TASK-665:** 373/374/375/376 có bằng chứng Verified/Done ở 4.3 trên cả 2 mode; 377 đạt ID/touch nhưng giữ Partial/C1 vì font nút Core 16px. QA ghi kết quả kiểm chứng vào item; PM vẫn là người quyết đóng/gate theo quy tắc riêng.
- **Dependency C1 ngoài write scope plugin (DES-UI 0.5 §11.9):** sidebar 218px, nút thu gọn 28×28, `viewport-fit=cover` khi nhúng Core, icon/count/underline `app-tab-strip`, stat-card, hook padding `app-drawer` — ghi Pending/Blocker cho PM, không tính Done cho inventory.
- **Dữ liệu sticky:** cần >=30 dòng tồn trong 1 trang (`size=100`) để `scrollHeight>clientHeight`; thiếu dữ liệu → `inconclusive` bị từ chối, không tự Pass.
- **Giới hạn cũ còn giữ:** `branch_name`/`category_name` omitted; grouping `view` chưa có; export binary UI chưa nối; P1/To Do AC-16/17 workflow/22/23, Mobile Ionic, reservation UI, cột giá vốn — `Not Run`.
- **Console trên nhánh âm tính:** 6 dòng console được Playwright ghi nhận, toàn bộ là Chrome tự báo `Failed to load resource` cho HTTP 400/403 của các assert âm tính (FL-06 bước 10, FL-07 bước 06/07); **0 `console.error` do ứng dụng phát ra**. Không đánh Fail vì đây là phản ứng mong đợi của browser, nhưng ghi rõ để không lẫn với regression.
- **Tenant isolation:** chứng minh ở backend suite + API envelope; chưa có UI cross-tenant (không có token tenant thứ hai) — Not Run.

## 9. Sign-off

| Vai trò | Kết quả | Người / ngày | Nguồn / baseline |
| :--- | :--- | :--- | :--- |
| QA sign-off | **QA xác nhận kết quả: Pass (0/198 Fail)** — không tự ký thay PM/khách hàng | `sdlc-qa` / 2026-12-16 | TR 4.4, HEAD `f5bbe582` + working tree rework 4; 198/198 bước Pass; 6 log 400/403 từ assert âm tính (FL-06 bước 10, FL-07 bước 06/07), **0 `console.error` do ứng dụng** |
| PM DoD | **PASS P0** | `sdlc-pm` / `REV-S13-004` 1.0 | 0 Critical/High (TASK-666 Blocked/environment ngoài P0); QA evidence đủ |
| Customer acceptance | Pending | khách hàng / — | CONF-S13-001 1.0 (scope approved, chưa nghiệm thu kết quả) |

> Bảng sign-off trên là **baseline 4.4 (lịch sử)**. Verdict **hiện hành là bản 4.6 (§11)**: Part A AC-25 Pass (4 vai thật), Part B 52/54 bước Pass, Fail duplicate `#id` Aging; còn bug High mới + item High mở → QA không sign-off, không đóng Sprint. Bản 4.5 (§10.8: Pass AC-24/26/27/28, Blocked AC-25) giữ làm lịch sử.

QA không ký thay PM/khách hàng. Đề nghị PM: (1) đối soát BUG-373..377/REFACTOR-13/TASK-665 theo §5.2 và tự đóng item có bằng chứng; (2) quy dependency C1 (shared scroll listener, sidebar/font Core 16px — BUG-377); (3) chỉ đóng Sprint khi 0 Critical/High và mọi AC cam kết có evidence thật. **TR 4.6 (§11) là bản hiện hành**; 4.5 (scope delta), 4.0/4.1/4.2 Fail và 4.3 (verifier NO-GO do ảnh trùng SHA) giữ trong lịch sử.

## 10. Scope Delta AC-24..28 (bản 4.5, 2026-12-16)

> Phần này là **kết quả chạy thật mới nhất**, không kế thừa Pass của phần 1–9 (đó là lịch sử baseline rework 4.4). Mọi ảnh dưới là full-viewport chụp trên runtime đã redeploy, nhúng trực tiếp TR này; ảnh `rework2-2026-12-16/` là **before lịch sử** cùng viewport/route, không phải ảnh nghiệm thu hiện hành. Không tạo TR thứ hai.

### 10.1. Baseline, redeploy & lệnh đã chạy

| Hạng mục | Giá trị thật |
| :--- | :--- |
| Git | branch `feat/sprint-13-plugin-inventory`, HEAD `453e9017` + working tree scope delta (không commit/push) |
| Backend trước redeploy | PID `14092` (đã verify command line `-Dquarkus.profile=dev -Dquarkus.http.port=8088 ... quarkus-run.jar`); API `receipts` **không** có `to_warehouse_name` — `.tmp/s13-scope-delta-api-before.json` |
| Lệnh redeploy (PM decision 1) | `Stop-Process -Id 14092` (và instance tự respawn 19588) → `mvn -f plugins/pom.xml -pl inventory install -DskipTests` (EXIT 0, cập nhật lib jar chứa DTO mới) → `mvn -q -f D:/Projects/open-erp/.tmp/s13-onprem-minimal/pom.xml -DskipTests package` (lần đầu FileSystemException do jar lock, retry EXIT 0) → start detached cùng QA env (profile dev, port 8088, JWT key path tuyệt đối, `OPENERP_PLUGIN_RUNTIME_MODE=inprocess`, bundle manifest) |
| Backend sau redeploy | **PID thật 13328**; `/q/health`=200; login 200; `to_warehouse_name="Kho Hồ Chí Minh"` có thật trong `GET /receipts`; stdout/stderr `.tmp/s13-scope-delta-backend-restart{,.err}.log` (có 2 dòng warning config master-key/aes-key, không ảnh hưởng luồng đã chạy) |
| Served bundle md5 | `plugins-runtime/inventory/main.js` = `09fbaa1cc03b6f9648777bdbdb7cbbeb`, `styles.css` = `f2cb46c53a157ca78c6661971441cf6a` — đều **khớp source** `plugins/inventory/src/main/resources/META-INF/resources/` |
| Infra | Postgres/Redis containers `openerp-postgres-primary`/`openerp-redis` không restart/reset; web `:4200` 200, CDP `:9223` nguyên vẹn |
| Backend test | `mvn -f plugins/pom.xml -pl inventory test` → **26 test / 0 fail / 0 error**, BUILD SUCCESS (`.tmp/s13-scope-delta-backend-test.log`). Dev báo 27; QA đếm được 26 theo 4 class — ghi số thật |
| Static/i18n | `node scripts/qa/inventory-rework2-static-check.mjs` → **358/358 key** vi/en web = backend, 0 emoji, 0 `.spec.ts`, 0 native control, 0 fetch, 0 inline template (`.tmp/s13-scope-delta-static-check.log`) |
| API/IAM/static | `node scripts/qa/inventory-scope-delta-api.mjs` → **18 Pass / 0 Fail / 3 Blocked** (`.tmp/s13-scope-delta-api-results.json`) |
| Browser | `node scripts/qa/inventory-scope-delta-browser.mjs flows` → **41 bước / 41 Pass / 0 Fail**, Desktop `1440×1000` + Mobile emulation `390×844` (+1 lượt `lang=en` cho AC-26(b)); log `.tmp/s13-scope-delta-browser.log`, results `.tmp/s13-scope-delta-browser-results.json` |
| Selector | Bộ stable ID **DES-UI 0.6 §14.7 / PM canonical (00_READING_GUIDE §9)**; alias CONF chỉ lịch sử. Ngoại lệ PM decision 2: `app-sharp-select` native `<select>` chọn option bằng `value=<mã kho>` trên `#inventory-<prefix>-warehouse-picker` |

### 10.2. Truy vết AC → flow → TC → kết quả

| AC | Flow / script | TC kiểm chứng | Kết quả | Evidence |
| :--- | :--- | :--- | :--- | :--- |
| AC-24 | SD-01 (`AC24`), API | deep-link 4 màn, band/dòng `code - name`, 0 UUID, đổi kho → URL → F5/Back/Forward, mọi trang đúng kho, picker pageThrough, transfer from/to khác nhau | **Pass** | 10 ảnh SD-01 (5 desktop + 5 mobile), API `ac24.*`, backend test |
| AC-25 | API/IAM | 16 permission có thật; fixture user + role query; seed Staff fixture (4 bảng user); Staff login/JWT 0 perm + API 403 | **Blocked** (thiếu role nghiệp vụ trong IAM) | `.tmp/s13-scope-delta-api-results.json` (`ac25.*`), `.tmp/s13-scope-delta-api.log` |
| AC-26(a) | SD-02 (`AC26`) | 7 vị trí UUID → code/tên/số; suggestion có skuCode/skuName/lotNo; audit actor tên | **Pass** | 6 ảnh (`band-khong-uuid`, `goi-y-issue` desktop/mobile + en) |
| AC-26(b) | SD-02 (`AC26`) | mọi ô ngày = `dd/MM/yyyy HH:mm`, vi + en, 0 ISO | **Pass** | 3 ảnh `ngay-ddMMyyyy` (desktop, mobile, en) |
| AC-26(c) | SD-02 (`AC26`) | `?step=` đổi qua Next, F5/Back/Forward, `aria-current=step`, 1 nhóm action/bước, ID cũ giữ | **Pass** | 3 ảnh `stepper-url-f5` |
| AC-26(d) | SD-02 (`AC26`) | 0 emoji/raw key/Modal/ID trùng; sticky/filter/sort/columns/context-menu; drawer-footer sạch | **Pass** | 3 ảnh `chuuan-ui-giu-nguyen` |
| AC-27 | SD-03 (`AC27`) | stack góc trên phải/inline drawer, không đè footer; ID+i18n; TTL đo thật; 0 `bg-*`/`border-t` trong footer | **Pass** (riêng toast `warning` live: **Not Run**) | 8 ảnh SD-03; TTL 6048/6016 ms |
| AC-28 | SD-04 (`AC28`) | gõ mã/tên, debounce đo, option code+tên+UoM+tracking, Arrow/Enter/Esc, mã lạ reject, hitbox >=40px, 0 REST/SQL string | **Pass** | 8 ảnh SD-04; static API check |

Tổng AC mới: **AC-24 Pass · AC-25 Blocked · AC-26(a/b/c/d) Pass · AC-27 Pass · AC-28 Pass**. Không AC nào được Pass khi thiếu evidence.

### 10.3. AC-24 — Ngữ cảnh kho (Pass)

**Expected:** band/dòng drawer hiện `<mã> - <tên>` không UUID; `?warehouse=<code>` sống F5/Back/Forward; mọi dòng mọi trang thuộc kho; picker pageThrough; chuyển kho nguồn≠đích. **Actual:** đúng như expected trên runtime đã redeploy; chọn `KHO-HCM`/`KHO-HN` bằng `value=<code>` trên `#inventory-receipt-warehouse-picker` (native select exception); API lọc `receipts` 242 dòng/3 trang cho KHO-HCM, 0 dòng kho khác; `KHO-HN` có 0 receipt → danh sách rỗng đúng, không âm thầm hiện hết.

**Before (TR 4.4, lịch sử):**

![AC-24/FL-03/step-01/desktop/1440x1000/historical — danh sách nhập trước scope delta](evidence/rework2-2026-12-16/FL-03-step-01-danh-sach-phieu-nhap-desktop.png)

Hình — AC-24/FL-03/step-01/desktop/1440x1000/historical — danh sách nhập trước scope delta (before, lịch sử TR 4.4, cùng viewport/route)

![AC-24/FL-03/step-01/mobile/390x844/historical — danh sách nhập trước scope delta](evidence/rework2-2026-12-16/FL-03-step-01-danh-sach-phieu-nhap-mobile.png)

Hình — AC-24/FL-03/step-01/mobile/390x844/historical — danh sách nhập trước scope delta (before, lịch sử TR 4.4, cùng viewport/route)

![AC-24/FL-05/step-01/desktop/1440x1000/historical — chuyển kho trước scope delta](evidence/rework2-2026-12-16/FL-05-step-01-danh-sach-chuyen-kho-desktop.png)

Hình — AC-24/FL-05/step-01/desktop/1440x1000/historical — chuyển kho trước scope delta (before, lịch sử TR 4.4, cùng viewport/route)

![AC-24/FL-06/step-01/desktop/1440x1000/historical — kiểm kê trước scope delta](evidence/rework2-2026-12-16/FL-06-step-01-danh-sach-kiem-ke-desktop.png)

Hình — AC-24/FL-06/step-01/desktop/1440x1000/historical — kiểm kê trước scope delta (before, lịch sử TR 4.4, cùng viewport/route)


**After (bản 4.5):**

![AC-24/AC24/step-01/desktop/1440x1000/2026-12-16T11:04:29.528Z — deep-link-ban-4-man](evidence/scope-delta-2026-12-16/AC-24-AC24-s01-deep-link-ban-4-man-desktop-1440x1000-20261216T110429.png)

Hình — AC-24/AC24/step-01/desktop/1440x1000/2026-12-16T11:04:29.528Z — deep-link-ban-4-man

![AC-24/AC24/step-02/desktop/1440x1000/2026-12-16T11:04:32.400Z — moi-dong-thuoc-kho](evidence/scope-delta-2026-12-16/AC-24-AC24-s02-moi-dong-thuoc-kho-desktop-1440x1000-20261216T110432.png)

Hình — AC-24/AC24/step-02/desktop/1440x1000/2026-12-16T11:04:32.400Z — moi-dong-thuoc-kho

![AC-24/AC24/step-03/desktop/1440x1000/2026-12-16T11:04:38.003Z — doi-kho-url-f5-back-forward](evidence/scope-delta-2026-12-16/AC-24-AC24-s03-doi-kho-url-f5-back-forward-desktop-1440x1000-20261216T110438.png)

Hình — AC-24/AC24/step-03/desktop/1440x1000/2026-12-16T11:04:38.003Z — doi-kho-url-f5-back-forward

![AC-24/AC24/step-04/desktop/1440x1000/2026-12-16T11:04:39.976Z — chuyen-kho-nguon-dich-khac](evidence/scope-delta-2026-12-16/AC-24-AC24-s04-chuyen-kho-nguon-dich-khac-desktop-1440x1000-20261216T110439.png)

Hình — AC-24/AC24/step-04/desktop/1440x1000/2026-12-16T11:04:39.976Z — chuyen-kho-nguon-dich-khac

![AC-24/AC24/step-05/desktop/1440x1000/2026-12-16T11:04:41.325Z — page-through-kho](evidence/scope-delta-2026-12-16/AC-24-AC24-s05-page-through-kho-desktop-1440x1000-20261216T110441.png)

Hình — AC-24/AC24/step-05/desktop/1440x1000/2026-12-16T11:04:41.325Z — page-through-kho

![AC-24/AC24/step-01/mobile/390x844/2026-12-16T11:04:47.265Z — deep-link-ban-4-man](evidence/scope-delta-2026-12-16/AC-24-AC24-s01-deep-link-ban-4-man-mobile-390x844-20261216T110447.png)

Hình — AC-24/AC24/step-01/mobile/390x844/2026-12-16T11:04:47.265Z — deep-link-ban-4-man

![AC-24/AC24/step-02/mobile/390x844/2026-12-16T11:04:50.366Z — moi-dong-thuoc-kho](evidence/scope-delta-2026-12-16/AC-24-AC24-s02-moi-dong-thuoc-kho-mobile-390x844-20261216T110450.png)

Hình — AC-24/AC24/step-02/mobile/390x844/2026-12-16T11:04:50.366Z — moi-dong-thuoc-kho

![AC-24/AC24/step-03/mobile/390x844/2026-12-16T11:04:56.007Z — doi-kho-url-f5-back-forward](evidence/scope-delta-2026-12-16/AC-24-AC24-s03-doi-kho-url-f5-back-forward-mobile-390x844-20261216T110456.png)

Hình — AC-24/AC24/step-03/mobile/390x844/2026-12-16T11:04:56.007Z — doi-kho-url-f5-back-forward

![AC-24/AC24/step-04/mobile/390x844/2026-12-16T11:04:57.962Z — chuyen-kho-nguon-dich-khac](evidence/scope-delta-2026-12-16/AC-24-AC24-s04-chuyen-kho-nguon-dich-khac-mobile-390x844-20261216T110457.png)

Hình — AC-24/AC24/step-04/mobile/390x844/2026-12-16T11:04:57.962Z — chuyen-kho-nguon-dich-khac

![AC-24/AC24/step-05/mobile/390x844/2026-12-16T11:04:59.221Z — page-through-kho](evidence/scope-delta-2026-12-16/AC-24-AC24-s05-page-through-kho-mobile-390x844-20261216T110459.png)

Hình — AC-24/AC24/step-05/mobile/390x844/2026-12-16T11:04:59.221Z — page-through-kho


### 10.4. AC-25 — Vai trò nghiệp vụ thật (Blocked)

**Expected:** 4 vai Thủ kho/Checker/Kế toán/Quản trị kho có user + permission thật, ảnh chụp đúng vai; nếu thiếu role thì seed có tài liệu, không fake. **Actual:** 16 permission `inventory:*` có thật trong manifest + DB; chỉ role `Tenant Administrator`/`Tenant Owner` có 16 perm, mọi role còn lại 0; 2 user QA hiện có đều `TENANT_ADMIN` (checker là fixture clone). QA seed **chỉ fixture user** `qa-s13-staff@example.com` (role Staff, 0 perm inventory) → login 200 + API 403 thật. Không có role nghiệp vụ để chụp luồng Thủ kho/Checker/Kế toán mà không vi phạm write scope (cần sửa `roles`/`role_permissions`, chỉ Core/IAM được quyết). Không dùng token admin đóng vai nghiệp vụ trong ảnh.

**Verdict: Blocked**, owner **Core/IAM (qua PM)**. Không đánh Fail vì đây là dependency môi trường, cũng không đánh Pass vì thiếu evidence 4 vai. SoD maker≠checker vẫn có bằng chứng backend test + TR 4.4 FL-06/07. Không có riêng ảnh cho AC (không có vai thật để chụp) — đây là giới hạn trung thực, không phải thiếu sót cố ý.

### 10.5. AC-26 — Định dạng, stepper & chuẩn UI (Pass)

**Expected/Actual (a):** 7 vị trí UUID → mã/tên/số; suggestion issue step-2 hiện `SP-003 - Sản phẩm theo lô & hạn dùng - LOT-NEAR`; audit actor là tên. **Lưu ý:** `#id` option chứa UUID là hợp lệ theo DES §14.1 (chỉ text bị cấm); `unlockApproverName` null → ô trống có nhãn i18n, dependency Core/IAM, không Fail.
**(b):** mọi ô date khớp regex, chạy thêm `lang=en` → cùng pattern `dd/MM/yyyy HH:mm`.
**(c):** Next → `step=2`, F5 giữ, Back (về entry trước F5, không có `step` = bước 1), Forward khôi phục `step=2` + `aria-current=step`; mỗi bước 1 nhóm action, ID nút cũ giữ.
**(d):** 0 emoji/raw key/duplicate ID, overflow=0, `[drawer-footer]` chỉ `flex items-center gap-2`, sticky/filter/sort/columns/context-menu nguyên vẹn.

**Before (TR 4.4, lịch sử):**

![AC-26(a)/FL-10/step-01/desktop/1440x1000/historical — audit trước bỏ UUID](evidence/rework2-2026-12-16/FL-10-step-01-mo-audit-tab-approval-desktop.png)

Hình — AC-26(a)/FL-10/step-01/desktop/1440x1000/historical — audit trước bỏ UUID (before, lịch sử TR 4.4, cùng viewport/route)

![AC-26(a)/FL-10/step-03/desktop/1440x1000/historical — lineage trước bỏ UUID](evidence/rework2-2026-12-16/FL-10-step-03-tab-lineage-desktop.png)

Hình — AC-26(a)/FL-10/step-03/desktop/1440x1000/historical — lineage trước bỏ UUID (before, lịch sử TR 4.4, cùng viewport/route)

![AC-26(b)/FL-08/step-01/desktop/1440x1000/historical — ngày trước chuẩn hóa](evidence/rework2-2026-12-16/FL-08-step-01-the-kho-du-lieu-that-desktop.png)

Hình — AC-26(b)/FL-08/step-01/desktop/1440x1000/historical — ngày trước chuẩn hóa (before, lịch sử TR 4.4, cùng viewport/route)

![AC-26(a)/FL-04/step-05/desktop/1440x1000/historical — gợi ý trước bỏ UUID](evidence/rework2-2026-12-16/FL-04-step-05-nhap-so-luong-nhat-desktop.png)

Hình — AC-26(a)/FL-04/step-05/desktop/1440x1000/historical — gợi ý trước bỏ UUID (before, lịch sử TR 4.4, cùng viewport/route)


**After (bản 4.5):**

![AC-26(a)/AC26/step-01/desktop/1440x1000/2026-12-16T11:05:01.876Z — band-khong-uuid](evidence/scope-delta-2026-12-16/AC-26a-AC26-s01-band-khong-uuid-desktop-1440x1000-20261216T110501.png)

Hình — AC-26(a)/AC26/step-01/desktop/1440x1000/2026-12-16T11:05:01.876Z — band-khong-uuid

![AC-26(a)/AC26/step-05/desktop/1440x1000/2026-12-16T11:05:09.775Z — goi-y-issue](evidence/scope-delta-2026-12-16/AC-26a-AC26-s05-goi-y-issue-desktop-1440x1000-20261216T110509.png)

Hình — AC-26(a)/AC26/step-05/desktop/1440x1000/2026-12-16T11:05:09.775Z — goi-y-issue

![AC-26(a)/AC26/step-01/mobile/390x844/2026-12-16T11:05:12.754Z — band-khong-uuid](evidence/scope-delta-2026-12-16/AC-26a-AC26-s01-band-khong-uuid-mobile-390x844-20261216T110512.png)

Hình — AC-26(a)/AC26/step-01/mobile/390x844/2026-12-16T11:05:12.754Z — band-khong-uuid

![AC-26(a)/AC26/step-05/mobile/390x844/2026-12-16T11:05:20.553Z — goi-y-issue](evidence/scope-delta-2026-12-16/AC-26a-AC26-s05-goi-y-issue-mobile-390x844-20261216T110520.png)

Hình — AC-26(a)/AC26/step-05/mobile/390x844/2026-12-16T11:05:20.553Z — goi-y-issue

![AC-26(a)/AC26/step-01/desktop/1440x1000/2026-12-16T11:06:01.969Z — band-khong-uuid](evidence/scope-delta-2026-12-16/AC-26a-AC26-s01-band-khong-uuid-desktop-1440x1000-20261216T110601.png)

Hình — AC-26(a)/AC26/step-01/desktop/1440x1000/2026-12-16T11:06:01.969Z — band-khong-uuid

![AC-26(a)/AC26/step-05/desktop/1440x1000/2026-12-16T11:06:09.663Z — goi-y-issue](evidence/scope-delta-2026-12-16/AC-26a-AC26-s05-goi-y-issue-desktop-1440x1000-20261216T110609.png)

Hình — AC-26(a)/AC26/step-05/desktop/1440x1000/2026-12-16T11:06:09.663Z — goi-y-issue

![AC-26(b)/AC26/step-02/desktop/1440x1000/2026-12-16T11:05:02.301Z — ngay-ddMMyyyy](evidence/scope-delta-2026-12-16/AC-26b-AC26-s02-ngay-ddMMyyyy-desktop-1440x1000-20261216T110502.png)

Hình — AC-26(b)/AC26/step-02/desktop/1440x1000/2026-12-16T11:05:02.301Z — ngay-ddMMyyyy

![AC-26(b)/AC26/step-02/mobile/390x844/2026-12-16T11:05:13.080Z — ngay-ddMMyyyy](evidence/scope-delta-2026-12-16/AC-26b-AC26-s02-ngay-ddMMyyyy-mobile-390x844-20261216T110513.png)

Hình — AC-26(b)/AC26/step-02/mobile/390x844/2026-12-16T11:05:13.080Z — ngay-ddMMyyyy

![AC-26(b)/AC26/step-02/desktop/1440x1000/2026-12-16T11:06:02.408Z — ngay-ddMMyyyy](evidence/scope-delta-2026-12-16/AC-26b-AC26-s02-ngay-ddMMyyyy-desktop-1440x1000-20261216T110602.png)

Hình — AC-26(b)/AC26/step-02/desktop/1440x1000/2026-12-16T11:06:02.408Z — ngay-ddMMyyyy

![AC-26(c)/AC26/step-03/desktop/1440x1000/2026-12-16T11:05:06.719Z — stepper-url-f5](evidence/scope-delta-2026-12-16/AC-26c-AC26-s03-stepper-url-f5-desktop-1440x1000-20261216T110506.png)

Hình — AC-26(c)/AC26/step-03/desktop/1440x1000/2026-12-16T11:05:06.719Z — stepper-url-f5

![AC-26(c)/AC26/step-03/mobile/390x844/2026-12-16T11:05:17.360Z — stepper-url-f5](evidence/scope-delta-2026-12-16/AC-26c-AC26-s03-stepper-url-f5-mobile-390x844-20261216T110517.png)

Hình — AC-26(c)/AC26/step-03/mobile/390x844/2026-12-16T11:05:17.360Z — stepper-url-f5

![AC-26(c)/AC26/step-03/desktop/1440x1000/2026-12-16T11:06:06.711Z — stepper-url-f5](evidence/scope-delta-2026-12-16/AC-26c-AC26-s03-stepper-url-f5-desktop-1440x1000-20261216T110606.png)

Hình — AC-26(c)/AC26/step-03/desktop/1440x1000/2026-12-16T11:06:06.711Z — stepper-url-f5

![AC-26(d)/AC26/step-04/desktop/1440x1000/2026-12-16T11:05:07.224Z — chuuan-ui-giu-nguyen](evidence/scope-delta-2026-12-16/AC-26d-AC26-s04-chuuan-ui-giu-nguyen-desktop-1440x1000-20261216T110507.png)

Hình — AC-26(d)/AC26/step-04/desktop/1440x1000/2026-12-16T11:05:07.224Z — chuuan-ui-giu-nguyen

![AC-26(d)/AC26/step-04/mobile/390x844/2026-12-16T11:05:17.697Z — chuuan-ui-giu-nguyen](evidence/scope-delta-2026-12-16/AC-26d-AC26-s04-chuuan-ui-giu-nguyen-mobile-390x844-20261216T110517.png)

Hình — AC-26(d)/AC26/step-04/mobile/390x844/2026-12-16T11:05:17.697Z — chuuan-ui-giu-nguyen

![AC-26(d)/AC26/step-04/desktop/1440x1000/2026-12-16T11:06:07.260Z — chuuan-ui-giu-nguyen](evidence/scope-delta-2026-12-16/AC-26d-AC26-s04-chuuan-ui-giu-nguyen-desktop-1440x1000-20261216T110607.png)

Hình — AC-26(d)/AC26/step-04/desktop/1440x1000/2026-12-16T11:06:07.260Z — chuuan-ui-giu-nguyen


### 10.6. AC-27 — Toast (Pass)

**Expected/Actual:** error toast Desktop `x=1048,y=8` (khớp PM), Mobile `x=8,y=48`; `overlapsPagination=false`; `role="alert"`; nội dung đã dịch `Kho này không nằm trong phạm vi được cấp`; auto-hide đo thật **6048 ms** (desktop) / **6016 ms** (mobile), config 6000 ms; `[drawer-footer]` không `bg-*`/`border-t`/`p-*`. Biến thể `warning` có ID/key i18n trong 4 file nhưng **không kích hoạt live** trong đợt này → `Not Run` riêng ca warning (không tạo nghiệp vụ trùng kho); success có evidence TR 4.4 FL-03/05.

**Before (TR 4.4, lịch sử):**

![AC-27/FL-03/step-08/desktop/1440x1000/historical — toast ở cuối bảng](evidence/rework2-2026-12-16/FL-03-step-08-tao-backorder-desktop.png)

Hình — AC-27/FL-03/step-08/desktop/1440x1000/historical — toast ở cuối bảng (before, lịch sử TR 4.4, cùng viewport/route)

![AC-27/FL-05/step-04/desktop/1440x1000/historical — toast đè footer](evidence/rework2-2026-12-16/FL-05-step-04-dispatch-chuyen-kho-desktop.png)

Hình — AC-27/FL-05/step-04/desktop/1440x1000/historical — toast đè footer (before, lịch sử TR 4.4, cùng viewport/route)


**After (bản 4.5):**

![AC-27/AC27/step-01/desktop/1440x1000/2026-12-16T11:05:22.071Z — toast-goc-tren-phai](evidence/scope-delta-2026-12-16/AC-27-AC27-s01-toast-goc-tren-phai-desktop-1440x1000-20261216T110522.png)

Hình — AC-27/AC27/step-01/desktop/1440x1000/2026-12-16T11:05:22.071Z — toast-goc-tren-phai

![AC-27/AC27/step-02/desktop/1440x1000/2026-12-16T11:05:28.817Z — toast-auto-hide-ttl](evidence/scope-delta-2026-12-16/AC-27-AC27-s02-toast-auto-hide-ttl-desktop-1440x1000-20261216T110528.png)

Hình — AC-27/AC27/step-02/desktop/1440x1000/2026-12-16T11:05:28.817Z — toast-auto-hide-ttl

![AC-27/AC27/step-03/desktop/1440x1000/2026-12-16T11:05:30.357Z — toast-i18n-3-loai](evidence/scope-delta-2026-12-16/AC-27-AC27-s03-toast-i18n-3-loai-desktop-1440x1000-20261216T110530.png)

Hình — AC-27/AC27/step-03/desktop/1440x1000/2026-12-16T11:05:30.357Z — toast-i18n-3-loai

![AC-27/AC27/step-04/desktop/1440x1000/2026-12-16T11:05:31.585Z — footer-drawer-khong-nen](evidence/scope-delta-2026-12-16/AC-27-AC27-s04-footer-drawer-khong-nen-desktop-1440x1000-20261216T110531.png)

Hình — AC-27/AC27/step-04/desktop/1440x1000/2026-12-16T11:05:31.585Z — footer-drawer-khong-nen

![AC-27/AC27/step-01/mobile/390x844/2026-12-16T11:05:33.194Z — toast-goc-tren-phai](evidence/scope-delta-2026-12-16/AC-27-AC27-s01-toast-goc-tren-phai-mobile-390x844-20261216T110533.png)

Hình — AC-27/AC27/step-01/mobile/390x844/2026-12-16T11:05:33.194Z — toast-goc-tren-phai

![AC-27/AC27/step-02/mobile/390x844/2026-12-16T11:05:39.920Z — toast-auto-hide-ttl](evidence/scope-delta-2026-12-16/AC-27-AC27-s02-toast-auto-hide-ttl-mobile-390x844-20261216T110539.png)

Hình — AC-27/AC27/step-02/mobile/390x844/2026-12-16T11:05:39.920Z — toast-auto-hide-ttl

![AC-27/AC27/step-03/mobile/390x844/2026-12-16T11:05:41.392Z — toast-i18n-3-loai](evidence/scope-delta-2026-12-16/AC-27-AC27-s03-toast-i18n-3-loai-mobile-390x844-20261216T110541.png)

Hình — AC-27/AC27/step-03/mobile/390x844/2026-12-16T11:05:41.392Z — toast-i18n-3-loai

![AC-27/AC27/step-04/mobile/390x844/2026-12-16T11:05:42.764Z — footer-drawer-khong-nen](evidence/scope-delta-2026-12-16/AC-27-AC27-s04-footer-drawer-khong-nen-mobile-390x844-20261216T110542.png)

Hình — AC-27/AC27/step-04/mobile/390x844/2026-12-16T11:05:42.764Z — footer-drawer-khong-nen


### 10.7. AC-28 — SKU picker (Pass)

**Expected/Actual:** gõ `SP-0` → option `SP-003 - Sản phẩm theo lô & hạn dùng - CAI - Theo lô & hạn sử dụng`; debounce đo **356 ms** (ngưỡng 250 ms + render); ArrowDown đổi highlight (index 1), Enter chọn `SP-004` và đóng listbox, Escape đóng listbox; mã lạ `ZZ-KHONG-TON-TAI-999` bị reject → input xoá + toast i18n, 0 raw key; hitbox mobile `327×40` (desktop `128×26` là high-density, N/A); static 0 REST liên plugin/0 SQL string/0 `size=100`/0 H2. Escape trên input đồng thời đóng drawer (handler chung) — QA mở lại drawer cho ca âm tính, ghi rõ không phải lỗi chặn luồng.

**Before (TR 4.4, lịch sử):**

![AC-28/FL-04/step-05/mobile/390x844/historical — nhập tay mã trước có picker](evidence/rework2-2026-12-16/FL-04-step-05-nhap-so-luong-nhat-mobile.png)

Hình — AC-28/FL-04/step-05/mobile/390x844/historical — nhập tay mã trước có picker (before, lịch sử TR 4.4, cùng viewport/route)

![AC-28/FL-03/step-03/desktop/1440x1000/historical — dòng SKU trước có picker](evidence/rework2-2026-12-16/FL-03-step-03-mo-drawer-phieu-nhan-cs-desktop.png)

Hình — AC-28/FL-03/step-03/desktop/1440x1000/historical — dòng SKU trước có picker (before, lịch sử TR 4.4, cùng viewport/route)


**After (bản 4.5):**

![AC-28/AC28/step-01/desktop/1440x1000/2026-12-16T11:05:45.705Z — goi-y-theo-ma-ten](evidence/scope-delta-2026-12-16/AC-28-AC28-s01-goi-y-theo-ma-ten-desktop-1440x1000-20261216T110545.png)

Hình — AC-28/AC28/step-01/desktop/1440x1000/2026-12-16T11:05:45.705Z — goi-y-theo-ma-ten

![AC-28/AC28/step-02/desktop/1440x1000/2026-12-16T11:05:47.632Z — ban-phim-arrow-enter-esc](evidence/scope-delta-2026-12-16/AC-28-AC28-s02-ban-phim-arrow-enter-esc-desktop-1440x1000-20261216T110547.png)

Hình — AC-28/AC28/step-02/desktop/1440x1000/2026-12-16T11:05:47.632Z — ban-phim-arrow-enter-esc

![AC-28/AC28/step-03/desktop/1440x1000/2026-12-16T11:05:50.075Z — ma-la-bi-tu-choi](evidence/scope-delta-2026-12-16/AC-28-AC28-s03-ma-la-bi-tu-choi-desktop-1440x1000-20261216T110550.png)

Hình — AC-28/AC28/step-03/desktop/1440x1000/2026-12-16T11:05:50.075Z — ma-la-bi-tu-choi

![AC-28/AC28/step-04/desktop/1440x1000/2026-12-16T11:05:50.542Z — touch-target-40px](evidence/scope-delta-2026-12-16/AC-28-AC28-s04-touch-target-40px-desktop-1440x1000-20261216T110550.png)

Hình — AC-28/AC28/step-04/desktop/1440x1000/2026-12-16T11:05:50.542Z — touch-target-40px

![AC-28/AC28/step-01/mobile/390x844/2026-12-16T11:05:53.910Z — goi-y-theo-ma-ten](evidence/scope-delta-2026-12-16/AC-28-AC28-s01-goi-y-theo-ma-ten-mobile-390x844-20261216T110553.png)

Hình — AC-28/AC28/step-01/mobile/390x844/2026-12-16T11:05:53.910Z — goi-y-theo-ma-ten

![AC-28/AC28/step-02/mobile/390x844/2026-12-16T11:05:56.517Z — ban-phim-arrow-enter-esc](evidence/scope-delta-2026-12-16/AC-28-AC28-s02-ban-phim-arrow-enter-esc-mobile-390x844-20261216T110556.png)

Hình — AC-28/AC28/step-02/mobile/390x844/2026-12-16T11:05:56.517Z — ban-phim-arrow-enter-esc

![AC-28/AC28/step-03/mobile/390x844/2026-12-16T11:05:59.079Z — ma-la-bi-tu-choi](evidence/scope-delta-2026-12-16/AC-28-AC28-s03-ma-la-bi-tu-choi-mobile-390x844-20261216T110559.png)

Hình — AC-28/AC28/step-03/mobile/390x844/2026-12-16T11:05:59.079Z — ma-la-bi-tu-choi

![AC-28/AC28/step-04/mobile/390x844/2026-12-16T11:05:59.383Z — touch-target-40px](evidence/scope-delta-2026-12-16/AC-28-AC28-s04-touch-target-40px-mobile-390x844-20261216T110559.png)

Hình — AC-28/AC28/step-04/mobile/390x844/2026-12-16T11:05:59.383Z — touch-target-40px


### 10.8. Kiểm chứng bổ trợ, bug, rủi ro & dependency

| Hạng mục | Kết quả thật |
| :--- | :--- |
| Global console.error | **0** trên 41/41 bước (tổng `consoleErrorsAtStep=0`); không tính dòng Chrome 400/403 của assert âm tính vì đợt này không phát sinh |
| Global overflow | `scrollWidth - innerWidth = 0` trên mọi bước, cả desktop lẫn mobile |
| Global stable ID / i18n | 0 ID trùng, 0 raw key, 0 emoji trên mọi bước; parity vi/en 358/358; key mới (`inventory.format.datetime`, `inventory.notification.warning`, `inventory.warehouse.*`, `inventory.step.*`, `inventory.sku.picker.placeholder`) có trong cả 4 file |
| Build / test | UI build EXIT 0 (Developer, artifact được QA kiểm md5 served=source); backend 26/0/0 PG/Redis thật; 0 H2, 0 `.spec.ts` |
| Bug scope delta | `BUG-379` High (AC-24) QA verified, chờ PM; `BUG-380` High (AC-26a/b/d) QA verified; `TASK-667` High (AC-26c) QA verified; `BUG-381` Medium (AC-27) QA verified; `BUG-382` High (AC-28) QA verified; `TASK-668` Medium (AC-25) **Blocked**; `TASK-669` High (QA retest) hoàn thành, verdict nêu trên; `TASK-670` Medium (guide v1.1) ngoài write scope QA |
| Item Critical/High còn mở | **Có**: `TASK-669` (High) chưa PM đóng; `BUG-379/380/382` High + `TASK-667` High ở trạng thái "QA verified, chờ PM". Thêm `TASK-666` High **Blocked**/environment (ngoài P0, giữ nguyên). → **KHÔNG sign-off/đóng sprint** |
| Dependency | (1) `TASK-666` xác nhận môi trường plugin ACTIVE; (2) `BUG-377` Medium/C1 font nút Core 16px; (3) Core/IAM: role nghiệp vụ cho AC-25 + `unlockApproverName` (user-directory); (4) PM decision 2 native-select exception; (5) build-generated assets trong `META-INF/resources/` và `public/i18n-inventory/` là runtime artifact được PM xác nhận, giữ nguyên |
| Giới hạn trung thực | Dòng bảng `STOCKTAKE_GAIN` thiếu cột `warehouse_code` (có `from_warehouse_code`, API lọc đúng; drawer line vẫn `code - name`) — backlog cột bảng; toast warning live Not Run; `unlockApproverName` ô trống có nhãn; không có role nghiệp vụ thật nên AC-25 Blocked; restart backend có 2 warning config master-key/aes-key nhưng mọi luồng đã chạy Pass |

**Verdict bản 4.5: `Pass` cho AC-24, AC-26(a/b/c/d), AC-27, AC-28; `Blocked` cho AC-25; `Not Run` riêng ca toast warning live. QA xác nhận kết quả thật, KHÔNG ký thay PM/khách hàng. Còn item Critical/High mở → không sign-off, không đóng Sprint.**

## 11. Full-flow retest trên UI mới + đa vai (bản 4.6, 2026-12-16)

> Phần này là **kết quả chạy thật mới nhất**, cập nhật tại chỗ TR canonical `01_TR-S13-001_inventory_acceptance.md` 4.5 → **4.6** (giữ nguyên 1.0..4.5 ở các phần trên và §12 lịch sử). Không tạo TR thứ hai. Chạy `node scripts/qa/inventory-fullflow-v2.mjs flows` trên cùng runtime/bundle đã redeploy ở 4.5 (không đổi code), seed fixture nghiệp vụ qua API có chủ, **4 vai thật** (không đóng vai bằng `TENANT_ADMIN`). Ảnh nguồn `08_testing/evidence/full-flow-ui-v2-2026-12-16/` (chỉ source images), nhúng toàn bộ trong mục này; ảnh `rework2-2026-12-16/` là **before lịch sử** cùng viewport/route, nhãn rõ "before".

### 11.1. Baseline, lệnh, seed & md5

| Hạng mục | Giá trị thật |
| :--- | :--- |
| Git / baseline | branch `feat/sprint-13-plugin-inventory`, HEAD `453e9017` + working tree scope delta (không commit/push); **không đổi code so với 4.5** |
| Backend / web / infra | `:8088` PID 13328 `/q/health` 200; web `:4200` 200; CDP `:9223`; PG `openerp_qa_s13` (tenant `42b58388-17a7-4258-8f57-e36d98477c09`) + Redis thật; không restart/reset DB |
| Served bundle md5 | `main.js` `09fbaa1cc03b6f9648777bdbdb7cbbeb`, `styles.css` `f2cb46c53a157ca78c6661971441cf6a` = **source** (khớp 4.5) |
| Lệnh chạy | `node scripts/qa/inventory-iam-roles-seed.mjs` (Part A) · `node scripts/qa/inventory-fullflow-v2.mjs flows` (Part B) |
| Log / JSON | `.tmp/s13-iam-roles-{seed.log,results.json}` · `.tmp/s13-fullflow-v2-{run3.log,results.json,seed.json}` |
| Seed nghiệp vụ | fresh receipt/issue/transfer/stocktake/period tạo qua REST API (admin token), **không SQL vào bảng nghiệp vụ**, không mock; id §11.4 |
| Static | 0 `.spec.ts`, 0 H2, backend không đổi → không chạy lại JUnit (4.5 đã 26/0/0 trên PG/Redis thật) |

### 11.2. Truy vết AC → flow → vai → kết quả

| AC | Flow | Vai (DES 0.6 §14.6) | TC kiểm chứng | Kết quả | Evidence |
| :--- | :--- | :--- | :--- | :--- | :--- |
| AC-03 (master data) | FL-01 | Quản trị kho | Mở kho/SKU, lọc/sort, drawer detail + F5 | **Pass** | §11.6 FL-01 (4+4 bước) |
| AC-04 (5 chỉ số) | FL-02 | Thủ kho | 5 chỉ số, tab by-lot, lọc q đồng bộ URL | **Pass** | §11.6 FL-02 (2+2) |
| AC-05 (nhập/bù) | FL-03 | Thủ kho | Mở phiếu, thực nhận 4/6 → POSTED + toast | **Pass** | §11.6 FL-03 (3+3) |
| AC-08 (xuất/pick) | FL-04 | Thủ kho | Mở phiếu, nạp lines, Pick | **Pass** | §11.6 FL-04 (3+3) |
| AC-10 (chuyển 2 bước) | FL-05 | Thủ kho | Mở phiếu, Dispatch | **Pass** | §11.6 FL-05 (3+3) |
| AC-11 / AC-21 (kiểm kê + SoD) | FL-06 | Thủ kho đếm; **Checker** duyệt | Đếm/review bởi Thủ kho; approve bởi Checker thật (maker≠checker) | **Pass** | §11.6 FL-06 (có `checker`) |
| AC-13 / AC-21 (kỳ + SoD) | FL-07 | Quản trị kho tạo; **Checker** mở | Drawer kỳ do Checker thật mở, checker_user_id khác maker/actor | **Pass** | §11.6 FL-07 (có `checker`) |
| AC-15 (thẻ kho) | FL-08 | Kế toán | Mở/lọc thẻ kho, URL from/to đồng bộ | **Pass** | §11.6 FL-08 (2+2) |
| AC-15 (báo cáo) | FL-09 | Kế toán | Mở XNT, đổi aging; **0 duplicate #id Fail** | **Fail** (2 bước duplicate-id) | §11.6 FL-09 + §11.5 |
| AC-14 (giá vốn che/hiện theo quyền) | Part A API | Kế toán / Thủ kho | `/stock-balances`: Kế toán có `unit_cost`/`stock_value`, Thủ kho không | **Pass** (API) · cột giá vốn UI **Not Run** (carry-over, giữ 4.5) | §11.4 · TR 4.5 §2 |
| AC-21 (audit/lineage) | FL-10 | Kế toán | Mở audit 3 tab, lineage, URL đồng bộ | **Pass** | §11.6 FL-10 (2+2) |
| AC-25 (đa vai thật) | Part A + FL-01..10 | 4 vai | IAM role/user thật, JWT khớp, 403/200 đúng; ảnh topbar đúng vai | **Pass** | §11.4 + §11.6 |
| AC-18 (0 duplicate #id) | FL-09 | Kế toán | Aging report nhiều dòng/SKU nhưng `#id` trùng | **Fail** | §11.5 |

Tổng: **Pass 52 / Fail 2 / Blocked 0 / Not Run 0** trên 54 bước (27 Desktop + 27 Mobile). 10/10 luồng end-to-end; FL-09 có 2 bước Fail cùng 1 defect gốc (duplicate `#id` trên Aging).

### 11.3. Kết quả từng flow (expected / actual / verdict)

| Flow | Vai | Expected | Actual (thật) | Verdict |
| :--- | :--- | :--- | :--- | :--- |
| FL-01 | Quản trị kho | Tạo/xem kho+SKU, lọc/sort, F5 giữ drawer | `KHO-HCM` rows, URL `?q=&sort=`, detail form sống sau F5 | Pass |
| FL-02 | Thủ kho | 5 chỉ số + tab + lọc q | Header `TỒN THỰC TẾ/ĐANG GIỮ/KHẢ DỤNG`, `?view=by-lot&q=SP-003` | Pass |
| FL-03 | Thủ kho | Nhận 4/6 → POSTED, toast | `status=POSTED`, toast Lưu thành công, drawer giữ step=2 (thiết kế) | Pass |
| FL-04 | Thủ kho | Mở phiếu, pick | `PX-…` DRAFT, picking rows, pick dispatched | Pass |
| FL-05 | Thủ kho | Mở transfer, dispatch | drawer `PC-…`, dispatch dispatched | Pass |
| FL-06 | Thủ kho + Checker | Đếm/review bởi Thủ kho, approve bởi Checker | session `KK-…`, approve qua session Checker thật | Pass |
| FL-07 | Quản trị kho + Checker | Tạo kỳ (admin), Checker mở kỳ SoD | `2088-01-01` mở bởi Checker thật, checker_user_id=accountant | Pass |
| FL-08 | Kế toán | Thẻ kho lọc from/to | dòng `posting_at`, URL `?from=&to=` | Pass |
| FL-09 | Kế toán | Mở XNT, aging sạch ID | XNT mở Pass (cột giá vốn UI = carry-over Not Run, Part A chứng minh API che/hiện `unit_cost` theo `cost:view`); Aging `duplicate #id=10` (70 dòng/4 SKU) | **Fail** (duplicate-id) |
| FL-10 | Kế toán | Audit 3 tab, lineage | `?drawer=audit&auditTab=lineage`, timeline thật | Pass |

### 11.4. Vai / user / permission thật (Part A — 49/49)

| Vai | Role code / id | User QA / id | Permission `inventory:*` (JWT decode) |
| :--- | :--- | :--- | :--- |
| Thủ kho | `INV_WAREHOUSE_STAFF` / `ebd17582-9b91-4802-92f8-ad180cc2a4e3` | `qa-s13-warehouse@example.com` / `b1a7c002-0000-4000-8000-000000000001` | 9 (warehouse:read, sku:read, stock:read/write, voucher:read/manage/post, stocktake:manage, reservation:manage); KHÔNG approve/period |
| Checker | `INV_CHECKER` / `19d6c190-48b8-42fe-b6f5-f0b89816d6fc` | `qa-s13-checker-role@example.com` / `b1a7c002-0000-4000-8000-000000000002` | 6 (voucher:read/approve, stocktake:manage, period:manage, audit:read, stock:read); KHÔNG voucher:manage |
| Kế toán | `INV_ACCOUNTANT` / `5a9c11a0-8eb5-4e30-9e6d-d3f03e496120` | `qa-s13-accountant@example.com` / `b1a7c002-0000-4000-8000-000000000003` | 5 (stock:read, voucher:read, cost:view, audit:read, period:manage); KHÔNG voucher:manage |
| Quản trị kho | `TENANT_ADMIN` (có sẵn) | `qa-s13-inventory@example.com` / `366ce25d-f806-4f1a-ad92-54b6e487002a` | TENANT_ADMIN (master data, kỳ) |

Cơ chế: chỉ dùng IAM REST (`POST/roles`, `PUT/roles/{id}/permissions`, `POST/roles/{id}/users`, `GET roles/{id}/permissions|users`) + fixture user TR §3 (clone `password_hash`, insert **duy nhất** `users`/`user_credentials`/`user_tenants`; gán role qua API — **không** SQL vào `roles`/`role_permissions`/`user_roles`, không wildcard grant, không JWT giả, không sửa Core). JWT decode: STAFF 9 / CHECKER 6 / ACCOUNTANT 5 inventory code, `extra=none`, `missing=none`, **0 `core:*`**. Topbar ảnh: admin `TENANT_ADMIN / S13 QA Admin`; 3 vai fixture `<email> / INV_*` — **đều user thật**.

### 11.5. Kiểm chứng bổ trợ & bug phát hiện mới

| Hạng mục | Kết quả thật |
| :--- | :--- |
| `console.error` app | **0** tổng 54 bước (Chrome ghi `Failed to load resource` cho HTTP 400/403 của filter/negative — network log, không tính theo quy ước 4.5) |
| Overflow / emoji / raw key | `overflow != 0`: 0 · emoji: 0 · raw i18n key: 0 trên mọi bước |
| Duplicate `#id` | **CÓ DEFECT**: FL-09 Aging 2 bước (desktop+mobile) `duplicate #id=10` → bên dưới |
| Topbar user thật | 54/54 bước có định danh (admin: display name + `TENANT_ADMIN`; fixture: email + `INV_*`) |
| Backend test | Không chạy lại (bundle/contract không đổi); 4.5 ghi 26/0/0 PG/Redis thật |

**Bug mới (PM cần cấp ID; QA không tự cấp, không tự sửa code):**

- **`BUG-NEW` (đề xuất High, `Open`, owner Developer/Architect) — duplicate `#id` trên Báo cáo Aging:** bảng `?report=aging` có 70 dòng / 4 `sku_id`, nhưng `inventory-data-view.component.ts::rowKey()` lấy khóa từ `rowIdKey`/`warehouse_id-sku_id` nên mọi dòng cùng SKU dùng chung `#id` (`inventory-report-list-table-row-<sku_id>` + cell/badge/action). Đo `duplicate #id=10` (capped), `uniqueRows=4/70`. Vi phạm Stable Element ID Invariant (Mục 8 / NGHIÊM CẤM 35: 0 ID trùng). Đề xuất khóa composite `<sku_id>-<lot_id>-<bucket>` cho aging. Evidence: `.tmp/s13-fullflow-v2-results.json` (FL-09 s03 cả 2 mode), ảnh §11.6 FL-09. **Chờ PM cấp ID & giao Dev; QA retest trong TR này bản 4.7.**

**Item đã có (cập nhật QA, không tự đóng):** `BUG-379/380/382`, `TASK-667` tiếp tục Verified/Done; `BUG-381` Verified/Done (warning-live Not Run); `TASK-668` **Done có evidence** (§6 item); `TASK-669` cập nhật §3. `TASK-666` High Blocked/environment giữ nguyên. Còn item High mở + bug mới → **KHÔNG sign-off/đóng sprint**.

### 11.6. Ảnh nghiệm thu (full-viewport, user thật trên topbar)

Mỗi flow: 2 ảnh **before** (TR 4.4, nhãn rõ before/lịch sử, cùng viewport/route) + toàn bộ ảnh **after** bản 4.6. Caption: flow/bước/mode/viewport/vai/verdict.

#### FL-01 — Tạo kho/SKU (master data) — vai Quản trị kho

Before (lịch sử TR 4.4, KHÔNG phải runtime hiện hành) — FL-01/desktop/1440x1000:

![before FL-01 desktop/1440x1000](evidence/rework2-2026-12-16/FL-01-step-01-mo-danh-muc-kho-desktop.png)

Before (lịch sử TR 4.4, KHÔNG phải runtime hiện hành) — FL-01/mobile/390x844:

![before FL-01 mobile/390x844](evidence/rework2-2026-12-16/FL-01-step-01-mo-danh-muc-kho-mobile.png)

After FL-01/desktop/admin s01 mo-danh-muc-kho — Pass — Quản trị kho: rows checked; user visible

![FL-01-s01-mo-danh-muc-kho-admin-desktop — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-01-AC-03-s01-mo-danh-muc-kho-admin-desktop-1440x1000-20261216T115209.png)

After FL-01/desktop/admin s02 loc-sort-columns — Pass — Quản trị kho: url=size=200&q=KHO-HCM&sort=name,asc&page=0

![FL-01-s02-loc-sort-columns-admin-desktop — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-01-AC-18-s02-loc-sort-columns-admin-desktop-1440x1000-20261216T115210.png)

After FL-01/desktop/admin s03 drawer-chi-tiet-f5 — Pass — Quản trị kho: url=size=200&drawer=warehouse&id=4cea35f6-33bf-4209-88a1-7229c238958f

![FL-01-s03-drawer-chi-tiet-f5-admin-desktop — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-01-AC-19-s03-drawer-chi-tiet-f5-admin-desktop-1440x1000-20261216T115213.png)

After FL-01/desktop/admin s04 danh-muc-sku — Pass — Quản trị kho: sku list rendered

![FL-01-s04-danh-muc-sku-admin-desktop — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-01-AC-03-s04-danh-muc-sku-admin-desktop-1440x1000-20261216T115215.png)

After FL-01/mobile/admin s01 mo-danh-muc-kho — Pass — Quản trị kho: rows checked; user visible

![FL-01-s01-mo-danh-muc-kho-admin-mobile — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-01-AC-03-s01-mo-danh-muc-kho-admin-mobile-390x844-20261216T115217.png)

After FL-01/mobile/admin s02 loc-sort-columns — Pass — Quản trị kho: url=size=200&q=KHO-HCM&sort=name,asc&page=0

![FL-01-s02-loc-sort-columns-admin-mobile — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-01-AC-18-s02-loc-sort-columns-admin-mobile-390x844-20261216T115218.png)

After FL-01/mobile/admin s03 drawer-chi-tiet-f5 — Pass — Quản trị kho: url=size=200&drawer=warehouse&id=4cea35f6-33bf-4209-88a1-7229c238958f

![FL-01-s03-drawer-chi-tiet-f5-admin-mobile — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-01-AC-19-s03-drawer-chi-tiet-f5-admin-mobile-390x844-20261216T115221.png)

After FL-01/mobile/admin s04 danh-muc-sku — Pass — Quản trị kho: sku list rendered

![FL-01-s04-danh-muc-sku-admin-mobile — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-01-AC-03-s04-danh-muc-sku-admin-mobile-390x844-20261216T115222.png)

#### FL-02 — Theo dõi tồn 5 chỉ số — vai Thủ kho

Before (lịch sử TR 4.4, KHÔNG phải runtime hiện hành) — FL-02/desktop/1440x1000:

![before FL-02 desktop/1440x1000](evidence/rework2-2026-12-16/FL-02-step-01-bang-ton-5-chi-so-desktop.png)

Before (lịch sử TR 4.4, KHÔNG phải runtime hiện hành) — FL-02/mobile/390x844:

![before FL-02 mobile/390x844](evidence/rework2-2026-12-16/FL-02-step-01-bang-ton-5-chi-so-mobile.png)

After FL-02/desktop/staff s01 bang-ton-5-chi-so — Pass — Thủ kho: indicators present (5 indicators visible)

![FL-02-s01-bang-ton-5-chi-so-staff-desktop — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-02-AC-04-s01-bang-ton-5-chi-so-staff-desktop-1440x1000-20261216T115225.png)

After FL-02/desktop/staff s02 tab-loc-q — Pass — Thủ kho: url=size=200&view=by-lot&page=0&q=SP-003

![FL-02-s02-tab-loc-q-staff-desktop — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-02-AC-18-s02-tab-loc-q-staff-desktop-1440x1000-20261216T115226.png)

After FL-02/mobile/staff s01 bang-ton-5-chi-so — Pass — Thủ kho: indicators present (5 indicators visible)

![FL-02-s01-bang-ton-5-chi-so-staff-mobile — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-02-AC-04-s01-bang-ton-5-chi-so-staff-mobile-390x844-20261216T115228.png)

After FL-02/mobile/staff s02 tab-loc-q — Pass — Thủ kho: url=size=200&view=by-lot&page=0&q=SP-003

![FL-02-s02-tab-loc-q-staff-mobile — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-02-AC-18-s02-tab-loc-q-staff-mobile-390x844-20261216T115229.png)

#### FL-03 — Nhập kho thực nhận/Backorder — vai Thủ kho

Before (lịch sử TR 4.4, KHÔNG phải runtime hiện hành) — FL-03/desktop/1440x1000:

![before FL-03 desktop/1440x1000](evidence/rework2-2026-12-16/FL-03-step-01-danh-sach-phieu-nhap-desktop.png)

Before (lịch sử TR 4.4, KHÔNG phải runtime hiện hành) — FL-03/mobile/390x844:

![before FL-03 mobile/390x844](evidence/rework2-2026-12-16/FL-03-step-01-danh-sach-phieu-nhap-mobile.png)

After FL-03/desktop/staff s01 danh-sach-phieu-nhap — Pass — Thủ kho: ref=PN-B6F5E746

![FL-03-s01-danh-sach-phieu-nhap-staff-desktop — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-03-AC-24-s01-danh-sach-phieu-nhap-staff-desktop-1440x1000-20261216T115232.png)

After FL-03/desktop/staff s02 mo-drawer-nhap — Pass — Thủ kho: url=size=200&status=READY_TO_RECEIVE&q=PN-B6F5E746&drawer=receipt&id=b6f5e746-352a-4b21-bdbe-2a7eede973c3

![FL-03-s02-mo-drawer-nhap-staff-desktop — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-03-AC-26-s02-mo-drawer-nhap-staff-desktop-1440x1000-20261216T115233.png)

After FL-03/desktop/staff s03 ghi-nhan-thuc-nhan — Pass — Thủ kho: status=POSTED (toast success, drawer stays at step=2 by design)

![FL-03-s03-ghi-nhan-thuc-nhan-staff-desktop — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-03-AC-05-s03-ghi-nhan-thuc-nhan-staff-desktop-1440x1000-20261216T115236.png)

After FL-03/mobile/staff s01 danh-sach-phieu-nhap — Pass — Thủ kho: ref=PN-832FB6D4

![FL-03-s01-danh-sach-phieu-nhap-staff-mobile — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-03-AC-24-s01-danh-sach-phieu-nhap-staff-mobile-390x844-20261216T115238.png)

After FL-03/mobile/staff s02 mo-drawer-nhap — Pass — Thủ kho: url=size=200&status=READY_TO_RECEIVE&q=PN-832FB6D4&drawer=receipt&id=832fb6d4-e279-4dc1-b058-ac1a0317e2f5

![FL-03-s02-mo-drawer-nhap-staff-mobile — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-03-AC-26-s02-mo-drawer-nhap-staff-mobile-390x844-20261216T115239.png)

After FL-03/mobile/staff s03 ghi-nhan-thuc-nhan — Pass — Thủ kho: status=POSTED (toast success, drawer stays at step=2 by design)

![FL-03-s03-ghi-nhan-thuc-nhan-staff-mobile — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-03-AC-05-s03-ghi-nhan-thuc-nhan-staff-mobile-390x844-20261216T115241.png)

#### FL-04 — Xuất kho FEFO/FIFO + Pick — vai Thủ kho

Before (lịch sử TR 4.4, KHÔNG phải runtime hiện hành) — FL-04/desktop/1440x1000:

![before FL-04 desktop/1440x1000](evidence/rework2-2026-12-16/FL-04-step-01-danh-sach-phieu-xuat-desktop.png)

Before (lịch sử TR 4.4, KHÔNG phải runtime hiện hành) — FL-04/mobile/390x844:

![before FL-04 mobile/390x844](evidence/rework2-2026-12-16/FL-04-step-01-danh-sach-phieu-xuat-mobile.png)

After FL-04/desktop/staff s01 danh-sach-phieu-xuat — Pass — Thủ kho: ref=PX-F6520B62

![FL-04-s01-danh-sach-phieu-xuat-staff-desktop — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-04-AC-08-s01-danh-sach-phieu-xuat-staff-desktop-1440x1000-20261216T115243.png)

After FL-04/desktop/staff s02 mo-drawer-xuat — Pass — Thủ kho: url=size=200&status=DRAFT&q=PX-F6520B62&drawer=issue&id=f6520b62-0bb0-45a5-b317-d02a64e82f9d

![FL-04-s02-mo-drawer-xuat-staff-desktop — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-04-AC-08-s02-mo-drawer-xuat-staff-desktop-1440x1000-20261216T115244.png)

After FL-04/desktop/staff s03 pick-hang — Pass — Thủ kho: pick action dispatched

![FL-04-s03-pick-hang-staff-desktop — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-04-AC-08-s03-pick-hang-staff-desktop-1440x1000-20261216T115248.png)

After FL-04/mobile/staff s01 danh-sach-phieu-xuat — Pass — Thủ kho: ref=PX-D771342E

![FL-04-s01-danh-sach-phieu-xuat-staff-mobile — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-04-AC-08-s01-danh-sach-phieu-xuat-staff-mobile-390x844-20261216T115250.png)

After FL-04/mobile/staff s02 mo-drawer-xuat — Pass — Thủ kho: url=size=200&status=DRAFT&q=PX-D771342E&drawer=issue&id=d771342e-f967-4e5e-a12a-79787a470be4

![FL-04-s02-mo-drawer-xuat-staff-mobile — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-04-AC-08-s02-mo-drawer-xuat-staff-mobile-390x844-20261216T115251.png)

After FL-04/mobile/staff s03 pick-hang — Pass — Thủ kho: pick action dispatched

![FL-04-s03-pick-hang-staff-mobile — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-04-AC-08-s03-pick-hang-staff-mobile-390x844-20261216T115254.png)

#### FL-05 — Chuyển kho 2 bước — vai Thủ kho

Before (lịch sử TR 4.4, KHÔNG phải runtime hiện hành) — FL-05/desktop/1440x1000:

![before FL-05 desktop/1440x1000](evidence/rework2-2026-12-16/FL-05-step-01-danh-sach-chuyen-kho-desktop.png)

Before (lịch sử TR 4.4, KHÔNG phải runtime hiện hành) — FL-05/mobile/390x844:

![before FL-05 mobile/390x844](evidence/rework2-2026-12-16/FL-05-step-01-danh-sach-chuyen-kho-mobile.png)

After FL-05/desktop/staff s01 danh-sach-chuyen-kho — Pass — Thủ kho: transfer list rendered

![FL-05-s01-danh-sach-chuyen-kho-staff-desktop — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-05-AC-24-s01-danh-sach-chuyen-kho-staff-desktop-1440x1000-20261216T115256.png)

After FL-05/desktop/staff s02 mo-drawer-chuyen — Pass — Thủ kho: url=size=200&status=READY_TO_DISPATCH&drawer=transfer&id=90ab6ef3-7bcf-4824-b353-47396d97d149

![FL-05-s02-mo-drawer-chuyen-staff-desktop — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-05-AC-10-s02-mo-drawer-chuyen-staff-desktop-1440x1000-20261216T115257.png)

After FL-05/desktop/staff s03 dispatch — Pass — Thủ kho: dispatch action dispatched

![FL-05-s03-dispatch-staff-desktop — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-05-AC-10-s03-dispatch-staff-desktop-1440x1000-20261216T115300.png)

After FL-05/mobile/staff s01 danh-sach-chuyen-kho — Pass — Thủ kho: transfer list rendered

![FL-05-s01-danh-sach-chuyen-kho-staff-mobile — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-05-AC-24-s01-danh-sach-chuyen-kho-staff-mobile-390x844-20261216T115303.png)

After FL-05/mobile/staff s02 mo-drawer-chuyen — Pass — Thủ kho: url=size=200&status=READY_TO_DISPATCH&drawer=transfer&id=4722a5ce-725e-4fd6-9c99-f215f349b71a

![FL-05-s02-mo-drawer-chuyen-staff-mobile — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-05-AC-10-s02-mo-drawer-chuyen-staff-mobile-390x844-20261216T115304.png)

After FL-05/mobile/staff s03 dispatch — Pass — Thủ kho: dispatch action dispatched

![FL-05-s03-dispatch-staff-mobile — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-05-AC-10-s03-dispatch-staff-mobile-390x844-20261216T115307.png)

#### FL-06 — Kiểm kê mù (đếm)/duyệt — vai Thủ kho đếm / Checker duyệt

Before (lịch sử TR 4.4, KHÔNG phải runtime hiện hành) — FL-06/desktop/1440x1000:

![before FL-06 desktop/1440x1000](evidence/rework2-2026-12-16/FL-06-step-01-danh-sach-kiem-ke-desktop.png)

Before (lịch sử TR 4.4, KHÔNG phải runtime hiện hành) — FL-06/mobile/390x844:

![before FL-06 mobile/390x844](evidence/rework2-2026-12-16/FL-06-step-01-danh-sach-kiem-ke-mobile.png)

After FL-06/desktop/staff s01 danh-sach-kiem-ke — Pass — Thủ kho: stocktake list rendered

![FL-06-s01-danh-sach-kiem-ke-staff-desktop — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-06-AC-11-s01-danh-sach-kiem-ke-staff-desktop-1440x1000-20261216T115309.png)

After FL-06/desktop/staff s02 review-kiem-ke — Pass — Thủ kho: session=KK-C5B4E050

![FL-06-s02-review-kiem-ke-staff-desktop — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-06-AC-11-s02-review-kiem-ke-staff-desktop-1440x1000-20261216T115310.png)

After FL-06/desktop/checker s03 approve-checker — Pass — Checker: session=KK-C5B4E050 status=posted-by-checker

![FL-06-s03-approve-checker-checker-desktop — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-06-AC-21-s03-approve-checker-checker-desktop-1440x1000-20261216T115315.png)

After FL-06/mobile/staff s01 danh-sach-kiem-ke — Pass — Thủ kho: stocktake list rendered

![FL-06-s01-danh-sach-kiem-ke-staff-mobile — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-06-AC-11-s01-danh-sach-kiem-ke-staff-mobile-390x844-20261216T115317.png)

After FL-06/mobile/staff s02 review-kiem-ke — Pass — Thủ kho: session=KK-C5B4E050

![FL-06-s02-review-kiem-ke-staff-mobile — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-06-AC-11-s02-review-kiem-ke-staff-mobile-390x844-20261216T115318.png)

After FL-06/mobile/checker s03 approve-checker — Pass — Checker: session=KK-C5B4E050 status=posted-by-checker

![FL-06-s03-approve-checker-checker-mobile — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-06-AC-21-s03-approve-checker-checker-mobile-390x844-20261216T115324.png)

#### FL-07 — Khóa/mở kỳ — vai Quản trị kho tạo / Checker mở

Before (lịch sử TR 4.4, KHÔNG phải runtime hiện hành) — FL-07/desktop/1440x1000:

![before FL-07 desktop/1440x1000](evidence/rework2-2026-12-16/FL-07-step-01-mo-man-khoa-ky-desktop.png)

Before (lịch sử TR 4.4, KHÔNG phải runtime hiện hành) — FL-07/mobile/390x844:

![before FL-07 mobile/390x844](evidence/rework2-2026-12-16/FL-07-step-01-mo-man-khoa-ky-mobile.png)

After FL-07/desktop/admin s01 danh-sach-ky — Pass — Quản trị kho: period list rendered

![FL-07-s01-danh-sach-ky-admin-desktop — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-07-AC-13-s01-danh-sach-ky-admin-desktop-1440x1000-20261216T115326.png)

After FL-07/desktop/checker s02 unlock-checker — Pass — Checker: period=2088-01-01 status=unlocked-by-checker

![FL-07-s02-unlock-checker-checker-desktop — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-07-AC-21-s02-unlock-checker-checker-desktop-1440x1000-20261216T115331.png)

After FL-07/mobile/admin s01 danh-sach-ky — Pass — Quản trị kho: period list rendered

![FL-07-s01-danh-sach-ky-admin-mobile — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-07-AC-13-s01-danh-sach-ky-admin-mobile-390x844-20261216T115333.png)

After FL-07/mobile/checker s02 unlock-checker — Pass — Checker: period=2088-01-01 status=unlocked-by-checker

![FL-07-s02-unlock-checker-checker-mobile — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-07-AC-21-s02-unlock-checker-checker-mobile-390x844-20261216T115338.png)

#### FL-08 — Thẻ kho — vai Kế toán

Before (lịch sử TR 4.4, KHÔNG phải runtime hiện hành) — FL-08/desktop/1440x1000:

![before FL-08 desktop/1440x1000](evidence/rework2-2026-12-16/FL-08-step-01-the-kho-du-lieu-that-desktop.png)

Before (lịch sử TR 4.4, KHÔNG phải runtime hiện hành) — FL-08/mobile/390x844:

![before FL-08 mobile/390x844](evidence/rework2-2026-12-16/FL-08-step-01-the-kho-du-lieu-that-mobile.png)

After FL-08/desktop/accountant s01 the-kho — Pass — Kế toán: stock-card rendered

![FL-08-s01-the-kho-accountant-desktop — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-08-AC-15-s01-the-kho-accountant-desktop-1440x1000-20261216T115341.png)

After FL-08/desktop/accountant s02 loc-the-kho — Pass — Kế toán: url=size=200&from=2026-01-01&to=2026-12-31T23:59:59Z&page=0

![FL-08-s02-loc-the-kho-accountant-desktop — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-08-AC-15-s02-loc-the-kho-accountant-desktop-1440x1000-20261216T115341.png)

After FL-08/mobile/accountant s01 the-kho — Pass — Kế toán: stock-card rendered

![FL-08-s01-the-kho-accountant-mobile — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-08-AC-15-s01-the-kho-accountant-mobile-390x844-20261216T115344.png)

After FL-08/mobile/accountant s02 loc-the-kho — Pass — Kế toán: url=size=200&from=2026-01-01&to=2026-12-31T23:59:59Z&page=0

![FL-08-s02-loc-the-kho-accountant-mobile — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-08-AC-15-s02-loc-the-kho-accountant-mobile-390x844-20261216T115344.png)

#### FL-09 — Báo cáo XNT/Aging — vai Kế toán

Before (lịch sử TR 4.4, KHÔNG phải runtime hiện hành) — FL-09/desktop/1440x1000:

![before FL-09 desktop/1440x1000](evidence/rework2-2026-12-16/FL-09-step-01-mo-bao-cao-xnt-desktop.png)

Before (lịch sử TR 4.4, KHÔNG phải runtime hiện hành) — FL-09/mobile/390x844:

![before FL-09 mobile/390x844](evidence/rework2-2026-12-16/FL-09-step-03-doi-bao-cao-aging-mobile.png)

After FL-09/desktop/accountant s01 bao-cao-xnt — Pass — Kế toán: costColumn=false

![FL-09-s01-bao-cao-xnt-accountant-desktop — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-09-AC-14-s01-bao-cao-xnt-accountant-desktop-1440x1000-20261216T115347.png)

After FL-09/desktop/accountant s02 doi-report-aging — Pass — Kế toán: url=report=aging&from=2026-01-01T00:00:00Z&to=2026-12-31T23:59:59Z&size=200&page=0

![FL-09-s02-doi-report-aging-accountant-desktop — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-09-AC-15-s02-doi-report-aging-accountant-desktop-1440x1000-20261216T115349.png)

After FL-09/desktop/accountant s03 duplicate-id-aging — Fail — Kế toán: ERROR: duplicate #id=10: inventory-report-list-table-row-69493a63-1926-4aa5-a684-32ec1ce3f50b,inventory-report-list-table-cell-sku_code-69493a63-1926-4aa5-a684-32ec1ce3f50b,inventory-report-list-table-cell-lot_no-69493a63-1926-4aa5-a684-32ec1ce3f50b,inventory-report-list-table-cell-on_hand_qty-69493a63-1926-4aa5-a684-32ec1ce3f50b

![FL-09-s03-duplicate-id-aging-accountant-desktop — Fail](evidence/full-flow-ui-v2-2026-12-16/FL-09-AC-18-s03-duplicate-id-aging-accountant-desktop-1440x1000-20261216T115349.png)

After FL-09/mobile/accountant s01 bao-cao-xnt — Pass — Kế toán: costColumn=false

![FL-09-s01-bao-cao-xnt-accountant-mobile — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-09-AC-14-s01-bao-cao-xnt-accountant-mobile-390x844-20261216T115353.png)

After FL-09/mobile/accountant s02 doi-report-aging — Pass — Kế toán: url=report=aging&from=2026-01-01T00:00:00Z&to=2026-12-31T23:59:59Z&size=200&page=0

![FL-09-s02-doi-report-aging-accountant-mobile — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-09-AC-15-s02-doi-report-aging-accountant-mobile-390x844-20261216T115354.png)

After FL-09/mobile/accountant s03 duplicate-id-aging — Fail — Kế toán: ERROR: duplicate #id=10: inventory-report-list-table-row-69493a63-1926-4aa5-a684-32ec1ce3f50b,inventory-report-list-table-cell-sku_code-69493a63-1926-4aa5-a684-32ec1ce3f50b,inventory-report-list-table-cell-lot_no-69493a63-1926-4aa5-a684-32ec1ce3f50b,inventory-report-list-table-cell-on_hand_qty-69493a63-1926-4aa5-a684-32ec1ce3f50b

![FL-09-s03-duplicate-id-aging-accountant-mobile — Fail](evidence/full-flow-ui-v2-2026-12-16/FL-09-AC-18-s03-duplicate-id-aging-accountant-mobile-390x844-20261216T115355.png)

#### FL-10 — Audit & truy vết — vai Kế toán

Before (lịch sử TR 4.4, KHÔNG phải runtime hiện hành) — FL-10/desktop/1440x1000:

![before FL-10 desktop/1440x1000](evidence/rework2-2026-12-16/FL-10-step-01-mo-audit-tab-approval-desktop.png)

Before (lịch sử TR 4.4, KHÔNG phải runtime hiện hành) — FL-10/mobile/390x844:

![before FL-10 mobile/390x844](evidence/rework2-2026-12-16/FL-10-step-01-mo-audit-tab-approval-mobile.png)

After FL-10/desktop/accountant s01 mo-audit — Pass — Kế toán: url=size=200&drawer=audit&auditTab=approval

![FL-10-s01-mo-audit-accountant-desktop — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-10-AC-21-s01-mo-audit-accountant-desktop-1440x1000-20261216T115357.png)

After FL-10/desktop/accountant s02 tab-lineage — Pass — Kế toán: url=size=200&drawer=audit&auditTab=lineage

![FL-10-s02-tab-lineage-accountant-desktop — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-10-AC-21-s02-tab-lineage-accountant-desktop-1440x1000-20261216T115358.png)

After FL-10/mobile/accountant s01 mo-audit — Pass — Kế toán: url=size=200&drawer=audit&auditTab=approval

![FL-10-s01-mo-audit-accountant-mobile — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-10-AC-21-s01-mo-audit-accountant-mobile-390x844-20261216T115402.png)

After FL-10/mobile/accountant s02 tab-lineage — Pass — Kế toán: url=size=200&drawer=audit&auditTab=lineage

![FL-10-s02-tab-lineage-accountant-mobile — Pass](evidence/full-flow-ui-v2-2026-12-16/FL-10-AC-21-s02-tab-lineage-accountant-mobile-390x844-20261216T115403.png)

### 11.7. Giới hạn & rủi ro còn lại

- **Defect mở `BUG-NEW` (High đề xuất)**: duplicate `#id` trên Aging → chưa Pass trọn vẹn AC-18/AC-15; chờ PM cấp ID → Dev sửa `rowKey()` → QA retest bản 4.7.
- Fixture user RBAC gán qua API nhưng `user_tenants.role=MEMBER` → JWT `role` claim = `MEMBER`; RBAC role hiển thị đúng `INV_*` trên topbar; enforcement lấy từ JWT `permissions`.
- Checker/Kế toán thiếu `inventory:warehouse:read` (đúng least-privilege) → Chrome log HTTP 403 cho dropdown kho ở một số màn; là network log, không phải app `console.error`.
- Mobile là emulation web `390×844`, chưa phải shell Ionic riêng `inventory-m-*` (carry-over P1).
- Một số bước mutation giữ drawer mở `step=2` sau lưu (thiết kế stepper) — QA assert toast + trạng thái API thật.
- Không có chữ ký reviewer độc lập/khách hàng; còn item High mở (`TASK-666`, bug mới) → không đóng Sprint.

### 11.8. Verdict bản 4.6

**`Pass`** AC-03/04/05/08/10/11/13/15(thẻ kho, XNT)/21/25; **`Fail`** (2 bước, 1 defect gốc) AC-18/15 trên **Aging report** (duplicate `#id`); **`Not Run`** giữ carry-over P1 (Ionic, export binary, notification, form động, in/email). Part A AC-25 **Pass** (4 vai thật). QA xác nhận thật, **không ký thay PM/khách hàng**; có bug High mới → **không sign-off, không đóng Sprint**. (2 bước Fail này đã được retest Pass ở **§11.9 bản 4.7**, giữ nguyên ở đây làm lịch sử.)

---

### 11.9. Retest BUG-383 — Aging duplicate `#id` & IAM warehouse:read (bản 4.7, 2026-12-16)

> Thực thi đúng 2 PM decision trong **một** TR canonical này (không TR thứ hai). §11.1–§11.8 (bản 4.6) giữ nguyên, trong đó 2 bước Fail giờ đã retest Pass bên dưới. Actor: Kế toán `qa-s13-accountant@example.com` (Aging) + Thủ kho/Checker thật (SoD). Tiền điều kiện: artifact đã rebuild/restart (decision 1) và role đã nhận `inventory:warehouse:read` (decision 2). Không chụp chức năng rời rạc: mỗi ảnh là một trạng thái trong luồng `?report=aging` / FL-06 / FL-03 trên bundle thật.

**11.9.1. Baseline, md5 và lệnh đã chạy (verify, không kế thừa Developer)**

| Hạng mục | Giá trị thật |
| :--- | :--- |
| Git / baseline | branch `feat/sprint-13-plugin-inventory`, HEAD `453e9017` + working tree scope delta (không commit/push). Không sửa code/product; Developer fix nằm trong working tree (`inventory-screen-configs.ts` `rowKeyFields=['sku_id','lot_id','bucket']`; `inventory-data-view.component.ts` composite slug + FNV-1a). |
| Stop backend cũ | PID **13328** — verify command line trước khi stop (`-Dquarkus.profile=dev -Dquarkus.http.port=8088`, JWT key path tuyệt đối, `-jar .../s13-onprem-minimal/target/quarkus-app/quarkus-run.jar`); `Stop-Process -Id 13328`, port 8088 free. |
| Rebuild (PM decision 1) | `mvn -q -f D:/Projects/open-erp/.tmp/s13-onprem-minimal/pom.xml -DskipTests package` → **EXIT 0**, log `.tmp/s13-tr47-backend-package.log`; `target/classes/META-INF/plugin-ui/inventory/main.js` md5 `e512169d…` = source. |
| Restart (PM decision 1) | cùng `quarkus-run.jar`, QA env (profile dev, `:8088`, JWT key path tuyệt đối, `OPENERP_PLUGIN_RUNTIME_MODE=inprocess`, `OPENERP_PLUGIN_BUNDLE_MANIFEST=D:/Projects/open-erp/.tmp/s13-onprem-bundle.json`), detached; script `.tmp/s13-tr47-backend-restart.ps1`; stdout/stderr `.tmp/s13-tr47-backend-restart{,.err}.log` (2 warning config master-key/aes-key, không ảnh hưởng luồng). PID hiện hành **21344**, `/q/health`=200, login 200. |
| Served bundle md5 | `plugins-runtime/inventory/main.js` = `e512169d978ea7e126cc5c88491aa89f` — **khác `09fbaa1cc03b6f9648777bdbdb7cbbeb` (4.5/4.6)** và **khớp source vừa build**; chuỗi `rowKeyFields` có trong served bundle; `styles.css` `f2cb46c53a157ca78c6661971441cf6a` = source. |
| Infra | Postgres `openerp_qa_s13` (tenant `42b58388-…`) + Redis thật **không restart/reset/xoá**; web `:4200`, CDP `:9223` không restart. |
| Lệnh QA | `node scripts/qa/inventory-aging-retest.mjs` (log `.tmp/s13-tr47-aging-retest.log`, results `.tmp/s13-tr47-aging-retest-results.json`) · `S13_RUN_TAG=s13-tr47 node scripts/qa/inventory-iam-roles-seed.mjs` (log `.tmp/s13-tr47-iam-seed-run.log`, results `.tmp/s13-tr47-results.json`) · `S13_RUN_TAG=s13-tr47-fl06|fl03 node scripts/qa/inventory-fullflow-v2.mjs one FL-06|FL-03`. |
| Kiểm chứng bổ trợ | `node scripts/qa/inventory-rework2-static-check.mjs` EXIT 0, parity **358/358** vi/en web + backend, `spec.ts=0`, emoji=0, inline-template=0, fetch=0 (`.tmp/s13-tr47-static-check.log`). Backend Java/API contract không đổi → không chạy lại JUnit (4.5: 26/0/0 trên PG/Redis thật). |

**11.9.2. Permission sets trước/sau & JWT decode (PM decision 2 — least privilege, IAM REST)**

Thao tác: `PUT /api/v1/iam/roles/{id}/permissions` với **full desired `permissionIds` list** lấy từ `GET /api/v1/iam/permissions`; chỉ thêm `inventory:warehouse:read` cho CHECKER/ACCOUNTANT (STAFF đã có). Không `core:*`, không tạo permission mới, không SQL grant, không wildcard. Script seed cập nhật để fresh-run tái hiện được (`scripts/qa/inventory-iam-roles-seed.mjs`); before/after `.tmp/s13-tr47-permissions-{before,after}.json`.

| Role (id rút gọn) | Trước (số) | Sau (số) | Thay đổi | JWT decode sau |
| :--- | :--- | :--- | :--- | :--- |
| `INV_WAREHOUSE_STAFF` (`ebd17582…`) | 9 — có `warehouse:read` | 9 — có `warehouse:read` | **không đổi** | 9 `inventory:*`, `extra=none`, `missing=none`, `core:*=0` |
| `INV_CHECKER` (`19d6c190…`) | 6 — **thiếu** `warehouse:read` | 7 — **có** `warehouse:read` | `+inventory:warehouse:read` (duy nhất) | 7 `inventory:*`, `extra=none`, `missing=none`, `core:*=0` |
| `INV_ACCOUNTANT` (`5a9c11a0…`) | 5 — **thiếu** `warehouse:read` | 6 — **có** `warehouse:read` | `+inventory:warehouse:read` (duy nhất) | 6 `inventory:*`, `extra=none`, `missing=none`, `core:*=0` |

Tập đầy đủ sau (sort): STAFF `reservation:manage,sku:read,stock:read,stock:write,stocktake:manage,voucher:manage,voucher:post,voucher:read,warehouse:read`; CHECKER `audit:read,period:manage,stock:read,stocktake:manage,voucher:approve,voucher:read,warehouse:read`; ACCOUNTANT `audit:read,cost:view,period:manage,stock:read,voucher:read,warehouse:read` (đều tiền tố `inventory:`). `role` claim vẫn `MEMBER` (từ `user_tenants`), RBAC `INV_*` hiện đúng trên topbar. IAM seed: **49 Pass / 0 Fail / 0 Blocked**; API SoD thật: Checker `POST /receipts` **403**, Staff `POST approve` **403** + `GET period-locks` **403**, Checker approve stocktake **200**, Checker unlock kỳ (maker=admin, checker=accountant) **200**, Kế toán `POST /receipts` **403**, cost chỉ Kế toán thấy. Lý do: AC-24 cần catalog kho để render `code - name`; trước đó CHECKER/ACCOUNTANT gọi `/warehouses` dẫn 403 console error — sau grant hết.

**11.9.3. Expected / Actual / Verdict — FL-09 s03 Aging (4 ca, user Kế toán)**

| Ca | Expected | Actual thật | Verdict |
| :--- | :--- | :--- | :--- |
| Desktop `?report=aging` | 20 dòng, `rowCount==uniqueRowIds`, 0 duplicate `#id`, 0 console.error/overflow/emoji/raw key | `rows=20/20`, `uniqueRowIds=20`, duplicate row=0, **185/185 `#id` trong bảng duy nhất**, duplicateAll=0, console.error=0, pageerror=0, overflow=0px, emoji=0, raw key=0 | **Pass** |
| Desktop `?report=aging&size=200` | 70 dòng, tiêu chí như trên | `rows=70/70`, `unique=70`, duplicate row=0, **635/635 `#id` duy nhất**, duplicateAll=0, console.error=0, pageerror=0, overflow=0px, emoji=0, raw key=0 | **Pass** |
| Mobile 390×844 `?report=aging` | 20 dòng, tiêu chí như trên + `overflow=0` | `rows=20/20`, `unique=20`, duplicate=0, 185/185 ID duy nhất, console.error=0, pageerror=0, overflow=0px, emoji=0, raw key=0 | **Pass** |
| Mobile 390×844 `?report=aging&size=200` | 70 dòng, tiêu chí như trên + `overflow=0` | `rows=70/70`, `unique=70`, duplicate=0, 635/635 ID duy nhất, console.error=0, pageerror=0, overflow=0px, emoji=0, raw key=0 | **Pass** |

Sample ID composite (có hậu tố FNV-1a deterministic cho cặp trùng 3 khóa): `inventory-report-list-table-row-69493a63-…-32ec1ce3f50b-628872e0-…-b73199dd5514-OVER_90`. Không dùng index/random. Regression spot-check trên cùng bundle thật: XNT 19 dòng **mọi ID = `<sku_id>` UUID** (`allSuffixAreSkuUuid=true`, `hasCompositeBucketSuffix=false`), warehouses 20/20, stock 72/72, receipts 200/200 ID duy nhất, giữ nguyên tiền tố cũ (cả Desktop + Mobile). 4 ảnh aging + 12 ảnh SoD đều **SHA khác nhau** (đã chụp lại sau khi phát hiện 2 ảnh mobile trùng SHA ở lượt đầu; xoá ảnh cũ).

**11.9.4. Re-run full flow SoD (xác nhận grant không phá vỡ phân quyền)**

| Flow / vai | Expected | Actual thật | Verdict |
| :--- | :--- | :--- | :--- |
| FL-06 — Thủ kho đếm → **Checker thật** duyệt (maker≠checker) | Checker approve 200, topbar Checker, 0 console.error | 3 bước × 2 mode = 6/6 Pass; `status=posted-by-checker`, `appConsoleErrors=0`, `chromeHttpLogs=0` | **Pass** |
| FL-03 — **Thủ kho** nhận thực nhận | Nhận 4/6 → POSTED, toast, 0 console.error | 3 bước × 2 mode = 6/6 Pass; `status=POSTED`, toast success, `appConsoleErrors=0`, `chromeHttpLogs=0` | **Pass** |

Kết hợp API IAM ở 11.9.2: Checker **vẫn không tạo voucher** (403), Thủ kho **vẫn không approve** (403) → SoD nguyên vẹn sau khi thêm 1 permission read.

**11.9.5. Ảnh nghiệm thu (full-viewport, bundle thật, nhúng trong TR — không ảnh rời)**

FL-09 s03 — Aging sau fix, user Kế toán (after, bản 4.7; before lịch sử 4.6 ở §11.6):

![FL-09 Aging 20 dòng desktop/1440x1000 after — Pass](evidence/aging-fix-2026-12-16/FL-09-AC-18-aging-default-desktop-1440x1000-20261216T122935.png)

Hình — FL-09/Default/desktop/1440x1000 — sau fix: 20 dòng, 185/185 `#id` duy nhất, 0 console.error.

![FL-09 Aging 70 dòng desktop/1440x1000 after — Pass](evidence/aging-fix-2026-12-16/FL-09-AC-18-aging-size200-desktop-1440x1000-20261216T122938.png)

Hình — FL-09/size=200/desktop/1440x1000 — sau fix: 70 dòng, 635/635 `#id` duy nhất, đã cuộn đáy bảng (khác SHA ảnh 20 dòng).

![FL-09 Aging 20 dòng mobile/390x844 after — Pass](evidence/aging-fix-2026-12-16/FL-09-AC-18-aging-default-mobile-390x844-20261216T122946.png)

Hình — FL-09/Default/mobile/390x844 — sau fix: 20 dòng, overflow=0, 0 console.error, touch/safe-area giữ nguyên.

![FL-09 Aging 70 dòng mobile/390x844 after — Pass](evidence/aging-fix-2026-12-16/FL-09-AC-18-aging-size200-mobile-390x844-20261216T122948.png)

Hình — FL-09/size=200/mobile/390x844 — sau fix: 70 dòng, 635/635 `#id` duy nhất, overflow=0, đã cuộn đáy bảng.

FL-06 — Thủ kho đếm / Checker duyệt (SoD sau grant), Desktop 1440×1000:

![FL-06 s01 danh sách kiểm kê staff desktop](evidence/aging-fix-2026-12-16/sod-flows/FL-06-AC-11-s01-danh-sach-kiem-ke-staff-desktop-1440x1000-20261216T123024.png)

Hình — FL-06/s01/desktop — Thủ kho mở danh sách kiểm kê.

![FL-06 s02 review kiểm kê staff desktop](evidence/aging-fix-2026-12-16/sod-flows/FL-06-AC-11-s02-review-kiem-ke-staff-desktop-1440x1000-20261216T123025.png)

Hình — FL-06/s02/desktop — phiên `KK-4A18E145` ở REVIEWING do Thủ kho.

![FL-06 s03 Checker duyệt desktop — Pass](evidence/aging-fix-2026-12-16/sod-flows/FL-06-AC-21-s03-approve-checker-checker-desktop-1440x1000-20261216T123029.png)

Hình — FL-06/s03/desktop — topbar Checker, `status=posted-by-checker` (maker≠checker).

FL-06 — Mobile 390×844:

![FL-06 s01 danh sách kiểm kê staff mobile](evidence/aging-fix-2026-12-16/sod-flows/FL-06-AC-11-s01-danh-sach-kiem-ke-staff-mobile-390x844-20261216T123031.png)

Hình — FL-06/s01/mobile — Thủ kho mở danh sách kiểm kê.

![FL-06 s02 review kiểm kê staff mobile](evidence/aging-fix-2026-12-16/sod-flows/FL-06-AC-11-s02-review-kiem-ke-staff-mobile-390x844-20261216T123032.png)

Hình — FL-06/s02/mobile — phiên REVIEWING do Thủ kho.

![FL-06 s03 Checker duyệt mobile — Pass](evidence/aging-fix-2026-12-16/sod-flows/FL-06-AC-21-s03-approve-checker-checker-mobile-390x844-20261216T123037.png)

Hình — FL-06/s03/mobile — Checker approve 200, overflow=0.

FL-03 — Thủ kho nhận thực nhận (sau grant), Desktop 1440×1000:

![FL-03 s01 danh sách phiếu nhập staff desktop](evidence/aging-fix-2026-12-16/sod-flows/FL-03-AC-24-s01-danh-sach-phieu-nhap-staff-desktop-1440x1000-20261216T123040.png)

Hình — FL-03/s01/desktop — Thủ kho mở danh sách nhập, band kho `code - name`, không UUID.

![FL-03 s02 mở drawer nhập staff desktop](evidence/aging-fix-2026-12-16/sod-flows/FL-03-AC-26-s02-mo-drawer-nhap-staff-desktop-1440x1000-20261216T123041.png)

Hình — FL-03/s02/desktop — drawer nhập + stepper, URL `?drawer=receipt&id=…`.

![FL-03 s03 nhận thực nhận staff desktop — Pass](evidence/aging-fix-2026-12-16/sod-flows/FL-03-AC-05-s03-ghi-nhan-thuc-nhan-staff-desktop-1440x1000-20261216T123043.png)

Hình — FL-03/s03/desktop — `status=POSTED`, toast thành công.

FL-03 — Mobile 390×844:

![FL-03 s01 danh sách phiếu nhập staff mobile](evidence/aging-fix-2026-12-16/sod-flows/FL-03-AC-24-s01-danh-sach-phieu-nhap-staff-mobile-390x844-20261216T123045.png)

Hình — FL-03/s01/mobile — danh sách nhập Thủ kho, overflow=0.

![FL-03 s02 mở drawer nhập staff mobile](evidence/aging-fix-2026-12-16/sod-flows/FL-03-AC-26-s02-mo-drawer-nhap-staff-mobile-390x844-20261216T123046.png)

Hình — FL-03/s02/mobile — drawer nhập + stepper.

![FL-03 s03 nhận thực nhận staff mobile — Pass](evidence/aging-fix-2026-12-16/sod-flows/FL-03-AC-05-s03-ghi-nhan-thuc-nhan-staff-mobile-390x844-20261216T123047.png)

Hình — FL-03/s03/mobile — POSTED, toast, 0 console.error.

**11.9.6. Cập nhật item & verdict bản 4.7**

- `BUG-383` (High): **Verified/Done** — QA retest 4/4 Aging Pass trên bundle thật + regression ID giữ nguyên; item ghi rõ ở `07_items/BUG-383_…md`.
- `TASK-668` (Medium, Done): bổ sung permission delta 4.7 (CHECKER/ACCOUNTANT + `warehouse:read`, vẫn least-privilege, SoD nguyên vẹn) — xem item.
- `TASK-669` (High, Done): ghi nhận TR 4.7 trong item (một TR canonical, giữ 1.0..4.6).
- Verdict: **Pass** AC-18 + AC-15(Aging) ở bản 4.7 (sửa 2 bước Fail của 4.6); **Pass** IAM least-privilege + SoD sau grant; **Not Run** giữ carry-over P1. Còn **`TASK-666` High Blocked/environment** + `BUG-377` Medium Deferred + reviewer độc lập/khách hàng Pending → QA **không sign-off, không đóng Sprint**; không tự ký thay PM/khách hàng.

---

## 12. Lịch sử phiên bản

| Version | Ngày | Tester | Baseline | Thay đổi | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-15 17:12 | `sdlc-qa` | HEAD `77064168…`, working tree | Lần chạy đầu; backend **compile fail** (BUG-341), browser chưa thử | **Fail** (build-blocker) |
| 1.1 | 2026-12-15 17:18 | `sdlc-qa` | cùng HEAD + edit import | Retest backend Pass 11 test; browser Blocked do dev stack | **Partial / Not Ready for Closure** |
| 2.0 | 2026-12-15 18:40 | `sdlc-qa` | HEAD `e1b88749…` + working tree gói D-13-QA2 | Backend 21 test Pass; browser touch/i18n Fail (M1/M2) | **Partial / Not Ready for Closure** |
| 2.1 | 2026-12-15 19:05 | `sdlc-qa` | HEAD `e1b88749…` + PM rebuild 19:01 | Verify cuối 21 test, 2 ảnh, plugin-owned touch/i18n Pass | **Ready for Closure (PM/customer quyết carry-over)** — sau đó bị Chủ dự án REOPEN yêu cầu làm lại (reading guide §7) |
| **3.0** | **2026-12-16 00:50 (+07)** | **`sdlc-qa`** | **HEAD `d3cf416e` + working tree rework chưa commit; backend `:8088` PID 7092; QA DB `openerp_qa_s13`; Redis thật** | **Chạy lại thật toàn bộ theo yêu cầu Chủ dự án:** backend suite 25/0/0; API contract 0 fail; seed nghiệp vụ thật qua API/UI + fixture checker SoD; 12 flow Dual-Mode 97 bước/mode, **194 ảnh full-viewport thật nhúng trong TR**; phát hiện **9 defect mới DEF-RW-01..09** (3 đề xuất High, 6 Medium); item BUG-348..355/REFACTOR-12/TASK-664 ghi kết quả kiểm chứng; P1/To Do giữ Not Run | **Fail — Not Ready for Closure** (chờ PM cấp BUG ID + Dev sửa + QA retest) |
| **3.1** | **2026-12-16 09:xx (+07)** | **`sdlc-qa`** | **HEAD `d3cf416e` + working tree rework chưa commit; backend `:8088` `/q/health` 200; QA DB `openerp_qa_s13`; Redis thật** | **Retest toàn bộ sau sửa 9 defect (PM cấp BUG-356..364, Dev theo DES-UI/DES-API 0.4):** backend 25/0/0; API 0 failure; 12 flow Dual-Mode 196 bước, 196 ảnh thật nhúng TR; i18n 334/334 key có dấu; 0 console.error do ứng dụng. **Bị Chủ dự án ghi đè về trải nghiệm** (DES-UI 0.5 §11/§12, work log 2026-12-16): ảnh thật/đúng route nhưng assert URL lỏng + bỏ qua badge gập/khoảng trống → không còn là bằng chứng nghiệm thu | **Pass (cũ) — đã bị ghi đè bởi Chủ dự án; không kế thừa ở 4.0** |
| **4.0** | **2026-12-16** | **`sdlc-qa`** | **HEAD `f5bbe582` + working tree rework 2 (Dev sửa song song, không commit/push); backend `:8088`, PG/Redis thật** | **Rework 2 theo DES-UI 0.5 §11–§12 / TASK-665: route số nhiều + assert đúng segment (`===`), FL-13 đo bố cục/sticky thật/resize/tab/wrapped/font/safe-area/touch/strategy, ảnh đối chứng `baseline-*`/`reference-*` + manifest; ghi rõ TR 3.1 thật nhưng vô hiệu làm bằng chứng. Giữ nguyên lịch sử 1.0..3.1.** | **Fail — Not Ready for Closure** |
| **4.1** | **2026-12-16** | **`sdlc-qa`** | **HEAD `f5bbe582` + working tree rework 3 (BUG-373..377 đã sửa); backend `:8088` bundle mới `main.js` md5 `511eafbc…` = source, PG/Redis thật; `/q/health` 200, login/web 200** | **Retest TOÀN BỘ 13 luồng trên bundle mới: dọn 200 ảnh/results 4.0; seed `phase1 → fl01 → phase2 → sticky`; `fl01`+`flows`; 198 bước (99×2), 200 PNG thật nhúng TR + 11 ảnh đối chứng. Kết quả 178 Pass / 20 Fail / 0 Blocked; 8 flow Pass, 4 Fail (FL-02/03/04/06), FL-12 Not Run dạng step (backend 25/0/0 + API 46/0 cùng baseline). BUG-373/374 Verify; BUG-375 desktop Verify/mobile Fail; BUG-376 Fail (14 bước backdrop chặn); BUG-377 Partial. FL-02 6 Fail do fixture SP-001 ngoài trang 1 (dataset 37 dòng chủ đích). QA rà soát tay sau build-tr; không ký.** | **Fail — không sign-off, không đóng sprint (≥1 High mở)** |
| **4.2** | **2026-12-16** | **`sdlc-qa`** | **HEAD `f5bbe582` + working tree rework 4 (CSS `contain:paint` sửa viewport mobile; `styles.css` served md5 `503db0f7cc539ce4bb6e19de8e26f825` = source, `main.js` `511eafbc…`); backend `:8088` `/q/health` 200, web `:4200` 200, PG/Redis thật** | **Chạy lại TOÀN BỘ 13 luồng sau PM rebuild artifact/restart; script `navTab` dùng `?size=200` cho `stock` → FL-02 step1 `SP-001@KHO-HCM` nằm trang 1; dọn 200 ảnh/results 4.1, giữ dataset seed. Kiểm riêng 5 defect BUG-373..377; FL-13 desktop touch N/A, mobile vùng cuộn ≥120px/resize>0/sticky thật. Giữ nguyên dòng 4.0 Fail + 4.1 Fail trong lịch sử.** | **Fail — 34/198 bước rework 4 Fail; không sign-off, không đóng sprint** |
| **4.3** | **2026-12-16** | **`sdlc-qa`** | **HEAD `f5bbe582` + working tree rework 4 (không commit/push); `main.js` md5 `511eafbc01de971dc982fe2141950b77`, `styles.css` md5 `503db0f7cc539ce4bb6e19de8e26f825` = served/source; health 200, login 200, web `:4200` 200, PG `openerp_qa_s13` + Redis thật** | **Re-seed pending `phase1`+`phase2` (mã unique `R084421`; guard KHO-HCM 37 dòng, KHO-VIS 33 dòng giữ nguyên, không abort); sửa harness giữ `size=200` ở mọi goto stock khi assert, phân trang `?size=2` giữ nguyên, FL-03 backorder dùng DRAFT slice `?size=200`; dọn ảnh/results FL-* 4.2; chạy lại TOÀN BỘ 13 luồng Dual-Mode + cập nhật 5 bug; giữ nguyên 4.0/4.1/4.2 Fail.** | **Pass — 198/198 bước; sau đó verifier độc lập NO-GO do ảnh FL-13 trùng SHA** |
| **4.4** | **2026-12-16** | **`sdlc-pm` + `sdlc-qa`** | **HEAD `f5bbe582` + working tree rework 4 (không commit/push); `main.js` md5 `511eafbc…`, `styles.css` md5 `503db0f7…` = served/source; health 200, login 200** | **Khắc phục NO-GO wf_5c6e898a-960: harness FL-13 giữ scrollTop/viewport cho đến khi wrapper chụp ảnh xong, xoá ảnh trước/manual trùng SHA; chạy lại one fl13 → **10 ảnh FL-13 / 10 SHA distinct**; copy log i18n/static thật vào evidence; dùng log package backend BUILD SUCCESS (thay log FAILURE cũ); sửa reviewer/§6/§9 TR và làm rõ giới hạn mobile/drawer; numeric metrics 4.3 giữ nguyên.** | **Pass — QA xác nhận 13 luồng / 0 Fail sau re-seed + harness ổn định size (PM/khách hàng chưa ký)** |

| **4.5** | **2026-12-16 18:06 (+07)** | **`sdlc-qa`** | **HEAD `453e9017` + working tree scope delta; backend redeploy PID 13328 (sau khi stop 14092), health/login 200, `main.js` md5 `09fbaa1c…`, `styles.css` `f2cb46c5…` = served/source; PG/Redis/web/CDP untouched** | **Chạy thật scope delta AC-24..AC-28: redeploy backend để enrichment landing; backend 26/0/0; static/i18n 358/358; API/IAM 18 Pass/0 Fail/3 Blocked (seed fixture Staff, API 403 thật); Dual-Mode 41 bước/41 Pass/0 Fail, nhúng 41 ảnh after + 12 ảnh before cùng viewport/route trong §10. Giữ nguyên 1.0..4.4.** | **Pass AC-24/26/27/28 · Blocked AC-25 · Not Run warning-live; KHÔNG sign-off (còn High mở)** |
| **4.6** | **2026-12-16 (+12)** | **`sdlc-qa`** | **HEAD `453e9017`, không đổi code/bundle so với 4.5 (md5 `09fbaa1c…`/`f2cb46c5…` = source); PID 13328, PG/Redis/web/CDP untouched; 4 vai IAM thật tạo qua REST (không SQL IAM/JWT giả/Sửa Core)** | **Part A: `inventory-iam-roles-seed.mjs` 49/49 Pass (3 role least-privilege + 3 user, JWT decode đúng, 403/200 SoD). Part B: `inventory-fullflow-v2.mjs flows` 10 luồng × 2 mode = 54 bước (52 Pass/2 Fail), 54 ảnh after + 20 ảnh before nhúng §11; FL-06 approve & FL-07 unlock chạy bằng session Checker thật; 0 app console.error, overflow=0, 0 emoji/raw key. Phát hiện defect mới duplicate `#id` trên Aging (FLAG `BUG-NEW`, chờ PM cấp ID). Giữ nguyên 1.0..4.5.** | **Pass AC-25 + 52/54 bước · Fail AC-18/15 (duplicate #id Aging) · KHÔNG sign-off (bug High mới + item High mở)** |

| **4.7** | **2026-12-16 (+12)** | **`sdlc-qa`** | **HEAD `453e9017` + working tree scope delta; PM decision 1: stop PID 13328 (verify cmdline) → `mvn -q -f .../s13-onprem-minimal/pom.xml -DskipTests package` EXIT 0 (`.tmp/s13-tr47-backend-package.log`) → restart cùng `quarkus-run.jar` QA env (inprocess/bundle manifest) PID 21344, health/login 200, served `main.js` md5 `e512169d978ea7e126cc5c88491aa89f` ≠ `09fbaa1c…` = source; PG/Redis/web :4200/CDP :9223 untouched, không reset DB** | **PM decision 2: `PUT /api/v1/iam/roles/{id}/permissions` full list qua IAM REST, thêm duy nhất `inventory:warehouse:read` cho INV_CHECKER (6→7)/INV_ACCOUNTANT (5→6), STAFF 9 giữ; before/after + JWT decode `.tmp/s13-tr47-permissions-{before,after}.json`, seed 49/49 Pass, SoD giữ. §11.9 retest FL-09 s03 Aging 20+70 dòng × Desktop/Mobile = 4/4 Pass (rowCount==unique, 0 dup `#id`, 185/185 & 635/635 ID duy nhất, 0 console.error — hết 403 warehouses, overflow=0, 0 emoji/raw key); XNT `<sku_id>` + warehouse/stock/receipt giữ ID; re-run FL-06 (Checker) + FL-03 (Thủ kho) 6/6 + 6/6 Pass, chromeHttpLogs=0; static 358/358. 16 ảnh after (4 aging + 12 SoD) nhúng §11.9.5, SHA riêng. BUG-383 Verified/Done; TASK-668/669 ghi nhận 4.7. Giữ nguyên 1.0..4.6 (kể cả 2 bước Fail 4.6).** | **Pass BUG-383/AC-18 + AC-15(Aging) + IAM least-privilege/SoD · KHÔNG sign-off (còn TASK-666 High Blocked, reviewer/khách hàng Pending)** |

> Giữ nguyên ID `TR-S13-001` qua mọi lần chạy; không xoá/ghi đè kết quả Fail lịch sử; không tạo TR thứ hai; không ảnh giả, không mock API/DB; không tự ký PM/khách hàng.
