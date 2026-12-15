# [TR-S13-001] Báo cáo kiểm thử Sprint 13 — Plugin Inventory

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TR-S13-001 / Test Report / Sprint 13 — `sprint_13_plugin_inventory` |
| Trạng thái / phiên bản / cập nhật | **Draft — Partial / Not Ready for Closure** / **1.1** / 2026-12-15 |
| Owner / tester / reviewer | `sdlc-qa` / `sdlc-qa` (chạy thật) / PM (chưa review) |
| Baseline | branch `feat/sprint-13-plugin-inventory`, HEAD `770641682f81822c5be150496b80cb8ee7dc7d93`, working tree **bẩn** (xem §3; có edit đồng thời lúc 17:13:26) |
| Môi trường | Windows 10 Pro, JDK 21.0.12.1, Maven 3.9.12, Node 24.15.0, PostgreSQL 16 `localhost:5432/openerp_test_s13`, Redis `localhost:6379`, Docker Compose 5.3.1, Playwright (`e2e/node_modules`) |
| Tenant / tài khoản / role | Tenant test `a1000000-0000-4000-8000-000000000001` / `b2000000-0000-4000-8000-000000000002`; actor `MAKER`/`CHECKER`; quyền `ALL_PERMISSIONS` / `NO_COST_PERMISSIONS` (JWT giả qua header RestAssured) |
| Báo cáo canonical | **File này là TR duy nhất của sprint** |
| Đọc trước / đọc tiếp | [TP-S13-001](./01_TP-S13-001_inventory_test_plan.md), CONF-S13-001 v1.0, DES-API/UI 0.1, TRACE-S13-001 0.1, HANDOFF-S13-BE / `09_review` (PM) |

> **Quy tắc bất biến (agent_qa.md §2):** mỗi sprint chỉ một TR canonical. Mọi lần chạy lại/retest/sửa UI cập nhật **file này**, tăng version và ghi lịch sử (§10); không tạo report thứ hai, không ghi đè kết quả Fail/Blocked cũ.

## 1. Tóm tắt và verdict

Đã kiểm chứng backend P0 trên **PostgreSQL/Redis thật**: `mvn -f plugins/pom.xml -pl inventory test` chạy **11 tests, 0 failures/errors, BUILD SUCCESS** (8 integration + 3 contract) ở lần retest v1.1. Lần chạy đầu (v1.0, 17:12) **Fail ngay lúc compile** do thiếu import `InventoryAuditLogRepository` → BUG-341 (High), đã được edit đồng thời sửa lúc 17:13:26 và QA tự retest Pass lúc 17:15:27. Kiểm chứng tĩnh đạt: 25 entity `@RegisterEntity`, 0 REST liên plugin, 0 `Map<String,Object>` trong DTO response, 0 emoji, 0 `.spec.ts`, i18n `vi/en` parity (plugin web 317/317, backend 318/318, core web 4857/4857, mobile 3708/3708), stable ID theo DES-UI §4 có mặt trong source.

**Browser Dual-Mode bị Blocked:** `npm run backend` khởi tạo `openerp-backend-dev` nhưng container **exit 1** do Flyway checksum mismatch trên DB dùng chung `openerp_dev` (migration 9.1.0 checksum lệch; các migration 10.x/11.x "applied but not resolved locally"). Web `ng serve` lên tại `:4200`, nhưng route `/apps/inventory` redirect về `/login`, `#inventory-root` không render, API proxy trả **502**; không có bằng chứng nghiệm thu Desktop/Mobile hợp lệ. Theo chỉ thị, ghi `Blocked`/`Not Run`, **không chụp ảnh giả, không dùng mock API, không ghi Pass khi chưa chạy**.

Các hạng mục P1 (AC-16 end-to-end, AC-17 workflow callback, AC-21 workflow+drawer, AC-22, AC-23) và UI To Do (Mobile Ionic, export nhị phân, cột Giá vốn, bảng reservation riêng, Dispatch/Receive mutation) ghi `Not Run`/`To Do` kèm lý do — **không** Pass/Done.

| Kết quả | Giá trị |
| :--- | :--- |
| Tổng số flow | 15 |
| Pass / Fail / Blocked / Not Run | **7 / 0 / 1 / 7** |
| Critical / High mở | **0 / 0** (BUG-341 High đã Resolved + retest Pass) |
| Medium / Low mở | 0 (không có bug sản phẩm khác xác nhận) |
| AC P0 đã Pass (theo tiêu chí con) | 13 dòng; 14 dòng `Not Run` (thiếu executable test/P1); 3 dòng `Blocked` (browser) |
| Baseline/build đã kiểm | HEAD `77064168…` working tree; backend retest 17:15:27 |

**Verdict: `Partial / Not Ready for Closure`.** Lý do: (1) thiếu browser evidence Dual-Mode (Blocked, §8); (2) còn P1/To Do chưa thực thi đúng phân rã SOL §6.2; (3) một số tiêu chí con P0 chỉ có seed/static, chưa có assert executable (§2). **Không** tự đánh Done/Pass/Approved; PM quyết gate 09.

## 2. Phạm vi và truy vết AC

Chỉ ghi Pass khi có baseline + lệnh + actual/expected + log/ảnh thật. Tiêu chí AC compound được tách thành dòng con để mỗi dòng có **một** kết quả trong tập `Pass/Fail/Blocked/Not Run`.

| AC (phần) | Business flow | Kịch bản / TC | Kết quả | Bằng chứng |
| :--- | :--- | :--- | :--- | :--- |
| AC-01 | F-01 | BE-IT `tenantIsolationAndFourResponseTemplates` | **Pass** | `backend-test-run-2.log` test #2 |
| AC-02 | F-01 | Contract `manifestDeclaresAll25EntitiesAndTwoScreens` + static | **Pass** | `backend-test-run-2.log` test #11; §6 |
| AC-03 (tạo/cập nhật Kho-Zone-Rack-Bin, 3 tracking mode, quy đổi UoM) | F-02 | chỉ seed tĩnh + FEFO/serial dùng mode; **không có test API tạo & assert UoM 1=24** | **Not Run** | §8 giới hạn G2 |
| AC-04 (5 chỉ số, `available=on_hand-reserved`) | F-03 | BE-IT `fiveIndicatorsAndCostFieldMasking` | **Pass** | `backend-test-run-2.log` test #3 |
| AC-04 (khớp `SUM(qty_delta)` ledger) | F-04 | không có assert đối chiếu ledger riêng | **Not Run** | §8 G3 |
| AC-05 (nhập 4 nguồn + QC + Backorder) | F-05 | **không có test receive/QC/backorder** trong suite | **Not Run** | §8 G4 |
| AC-06 (10 request → đúng 1 thắng, 9 lỗi chuẩn) | F-06 | BE-IT `reservationConcurrencyOnlyOneWins` | **Pass** | `backend-test-run-2.log` test #4 |
| AC-07 (hủy/giảm trả Available; quá hạn tự nhả) | F-07 | chỉ có hook `releaseExpired`, không có test release/cancel/scheduler | **Not Run** | handoff R3, §8 G5 |
| AC-08 (FEFO lô gần nhất; serial sai kho bị chặn) | F-08 | BE-IT `fefoAndSerialRules` | **Pass** | `backend-test-run-2.log` test #5 |
| AC-08 (FIFO; chặn serial đang ở nơi khác toàn phần) | F-09 | không có test FIFO riêng | **Not Run** | §8 G6 |
| AC-09 (`STRICT_BLOCK` / allow-negative + audit) | F-09 | không có test âm kho riêng | **Not Run** | §8 G6 |
| AC-10 (chuyển 2 bước conservation, in_transit=0) | F-10 | BE-IT `twoStepTransferConservation` | **Pass** | `backend-test-run-2.log` test #6 |
| AC-11 (blind ẩn system_qty/variance; sinh GAIN/LOSS) | F-11 | BE-IT `blindCountHidesSystemQuantityAndPostsGain` | **Pass** | `backend-test-run-2.log` test #7 |
| AC-12 (ledger bất biến; POSTED không sửa; reverse bị period chặn) | F-12 | BE-IT `sodImmutabilityAndPeriodClose` | **Pass** | `backend-test-run-2.log` test #8 |
| AC-12 (reversal dấu ngược khôi phục tồn; chặn âm lịch sử) | F-12 | không có test reverse thành công/negative | **Not Run** | §8 G7 |
| AC-13 (`ERR_PERIOD_CLOSED`; unlock một mắt `SOD_VIOLATION`) | F-12 | BE-IT `sodImmutabilityAndPeriodClose` | **Pass** | `backend-test-run-2.log` test #8 |
| AC-14 (che giấu `unit_cost`/`stock_value` theo quyền) | F-03 | BE-IT `fiveIndicatorsAndCostFieldMasking` | **Pass** | `backend-test-run-2.log` test #3 |
| AC-14 (AVCO đúng công thức sau mỗi nhập/xuất) | F-04 | không có assert tính AVCO riêng | **Not Run** | §8 G3 |
| AC-15 (Thẻ kho/XNT đối chiếu + export đúng lọc) | F-13 | không có test stock-card/XNT/export; UI export binary To Do | **Not Run** | TASK-660 §5, §8 G8 |
| AC-16 (notification end-to-end 3 loại) | F-15 | P1: inventory chỉ phát outbox row | **Not Run** | TRACE §2 P1 |
| AC-17 (API: 4 template, code, DTO record, ResponseKey, 0 Map) | F-01 | BE-IT template + Contract `responseKey…`, `i18n…` + static | **Pass** | `backend-test-run-2.log` test #2, #10, #11; §6 |
| AC-17 (workflow callback duyệt phiếu) | F-15 | P1: chưa code | **Not Run** | TRACE §2 P1 |
| AC-18 (Sticky table, lọc/sort/cột/trang, URL, Context Menu) | F-14 | Browser Desktop ≥1280px | **Blocked** | §4 F-14, §8 B1 |
| AC-19 (Anti-Modal, Route-State, i18n, Zero-Emoji, 0 spec) | F-14 | Browser Dual-Mode + static | **Blocked** | §4 F-14, §6 (static Pass); browser chưa |
| AC-20 (backend JUnit5+RestAssured PG/Redis thật) | F-01…F-12 | BE-IT 11 tests | **Pass** | `backend-test-run-2.log` |
| AC-20 (Dual-Mode browser, overflow/touch/console/ảnh) | F-14 | Browser Desktop+Mobile | **Blocked** | §4 F-14, evidence blocker |
| AC-21 (SoD `403`; 4 bảng audit có bản ghi) | F-12 | BE-IT `sodImmutability…` + static 25 entity/registry | **Pass** | `backend-test-run-2.log` test #8; §6 |
| AC-21 (workflow DOA + Drawer Audit 3-tab đầy đủ) | F-15 | P1: UI drawer dựng nhưng workflow callback chưa | **Not Run** | TASK-660/661 §5, TRACE §2 P1 |
| AC-22 (form resolve 3 tầng, System Locked, form_version) | F-15 | P1: không code | **Not Run** | TRACE §2 P1 |
| AC-23 (in/email qua document-template, tem QR, Batch Print) | F-15 | P1: không code, chừa slot | **Not Run** | TRACE §2 P1 |

## 3. Môi trường, baseline và dữ liệu

- **Baseline v1.0 (17:12):** HEAD `77064168…`, working tree bẩn; `InventoryAuditTrail.java` mtime 17:11:38, **chưa có import** → compile fail.
- **Baseline v1.1 (17:15):** cùng HEAD/working tree, cộng edit đồng thời lúc **17:13:26** thêm `import com.vn9melody.openerp.plugins.inventory.repository.InventoryAuditLogRepository;` tại dòng 6 của `InventoryAuditTrail.java`. QA **không** sửa code; edit đến từ luồng Developer ngoài handoff. PM cần freeze baseline cho các lần sau.
- **Hạ tầng thật:** PG 16 `openerp_test_s13` (test BE), Redis `localhost:6379`; dev stack `docker compose --profile dev` (pg-primary/redis healthy, `openerp-backend-dev` **exit 1**, `openerp-web-dev` up tại `:4200`). Không dùng H2/mock. MinIO/Kafka không bật (ngoài scope, `-am` test fail như handoff R1).
- **Dữ liệu:** 7 migration + fixture JDBC trong `@BeforeAll` (2 tenant chồng code `WH1`, SKU NONE/LOT/SERIAL, lô gần `2026-12-20`/xa `2027-12-31`, `Available=1` cho concurrency). Schema drop/create mỗi lần chạy.
- **Công cụ/lệnh:** `mvn -f plugins/pom.xml -pl inventory test` (không `-am`), Playwright `scripts/qa/inventory-env-probe.mjs`, viewport `1440×1000` & `390×844`, selector `#id`.
- **Giới hạn môi trường:** DB `openerp_dev` dùng chung có Flyway checksum lệch → backend dev không start (B1); plugin inventory chưa được deploy vào plugin runtime gateway của dev stack; không có tài khoản/tenant thật để đăng nhập shell.

## 4. Kiểm thử theo luồng sử dụng

### F-01 — Truy cập dữ liệu kho đa tenant & 4 khuôn mẫu API

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Thủ kho tenant A / chỉ thấy dữ liệu kho của mình, nhận API đúng chuẩn |
| Tiền điều kiện | Fixture 2 tenant, schema `tenant_a1000000_inventory` / `tenant_b2000000_inventory` |
| AC | AC-01, AC-02, AC-17(API), AC-20(backend) |
| Kết quả | **Pass** |

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | `GET /warehouses?page=0&size=20` với tenant A | 200, `INV_WAREHOUSE_LIST_SUCCESS`, có `WH1`, không có `WH_B1` | Đúng; paginated đủ `items/page/size/total_items/total_pages` | Pass |
| 2 | `GET /warehouses` tenant B | chỉ thấy `WH_B1` | Đúng | Pass |
| 3 | `GET /warehouses/{WH_B1}` với tenant A | 404 `INV_WAREHOUSE_NOT_FOUND`, có `errors`+`timestamp`, message không tiếng Việt | Đúng | Pass |
| 4 | `GET /skus/{SKU_NONE}/uoms` | List template `data.items` là mảng | Đúng | Pass |

### F-02 — Tạo/cấu hình kho & SKU (Master data)

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Quản trị kho / tạo Warehouse-Zone-Rack-Bin, SKU 2 cấp UoM, 3 chế độ truy xuất |
| Tiền điều kiện | Schema tenant đã migrate |
| AC | AC-03 |
| Kết quả | **Not Run** |

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | Seed fixture + check schema | Có 3 tracking mode, warehouse/bin | Seed có đủ `NONE/LOT_EXPIRY/SERIAL`, 2 warehouse | Pass (seed) |
| 2 | `POST /warehouses`, `POST /skus` kèm `uoms[].conversion_factor=24`, assert quy đổi về Base UoM | Tạo thành công, 1 thùng = 24 cái | **Không có test thực thi** trong suite | Not Run |

> G2: phần tạo/cập nhật và quy đổi UoM chưa có assert executable; chỉ có seed tĩnh và việc FEFO/serial dùng mode. Không suy Pass AC-03.

### F-03 — Đọc tồn 5 chỉ số & che giấu Giá vốn

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Thủ kho / kế toán kho / đúng 5 chỉ số, ẩn chi phí theo quyền |
| Tiền điều kiện | Seed balance `24/5/19/0/0` cho `WH_A1`+`SKU_NONE` |
| AC | AC-04 (phần 5 chỉ số), AC-14 (phần masking) |
| Kết quả | **Pass** |

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | `GET /stock-balances/available?warehouse_id=WH_A1&sku_id=SKU_NONE` | on_hand 24, reserved 5, available 19, in_transit 0, incoming 0 | Đúng từng giá trị | Pass |
| 2 | `GET /stock-balances` với `ALL_PERMISSIONS` | có `unit_cost`, `stock_value` | Có | Pass |
| 3 | `GET /stock-balances` với `NO_COST_PERMISSIONS` | **không** có 2 field cost, vẫn 200 | Đúng | Pass |

### F-04 — Đối chiếu Ledger & AVCO

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Kế toán kho / tồn khớp tổng biến động sổ cái, giá vốn đúng sau mỗi giao dịch |
| AC | AC-04 (ledger sum), AC-14 (AVCO) |
| Kết quả | **Not Run** |

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | `SUM(stock_ledger_entries.qty_delta)` vs 5 chỉ số; tính AVCO sau nhập/xuất | Khớp 100%, làm tròn đúng | Không có assert riêng trong suite | Not Run |

> G3: AC-04/14 có phần được chứng minh ở F-03, nhưng phần đối chiếu tổng ledger và công thức AVCO chưa có test.

### F-05 — Lập nhập kho / QC / Backorder

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Thủ kho / ghi nhận thực nhận, QC, sinh backorder phần thiếu |
| AC | AC-05 |
| Kết quả | **Not Run** |

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | `POST /receipts` → `/submit` → `/receive` (100 expected/80 actual) → `/qc` | QUARANTINE Available=0 → Pass → tăng; backorder 20 | **Không có test receive/QC/backorder** trong suite | Not Run |

> G4: handoff có nhắc fixture `FIX-S13-QC-01` nhưng suite thực tế chỉ có 8 test (không có test này). Xem lại FEAT-75/TASK-656.

### F-06 — Giữ hàng đồng thời (Concurrency)

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Thủ kho / `Available=1`, 10 request giữ cùng lúc chỉ 1 thắng |
| Tiền điều kiện | Seed `WH_A1`+`SKU_CONC` available=1; PG + Redis thật |
| AC | AC-06 |
| Kết quả | **Pass** |

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | 10 luồng `POST /reservations` (idempotency_key riêng) | đúng 1×201, 9×`ERR_INSUFFICIENT_AVAILABLE_STOCK` | Đúng 1/9 | Pass |
| 2 | `GET /stock-balances/available` sau đó | reserved=1, available=0, không âm | Đúng | Pass |

### F-07 — Giải phóng giữ hàng & quá hạn

| AC | AC-07 | Kết quả | **Not Run** |
| :--- | :--- | :--- | :--- |

Chỉ có hook `ReservationService.releaseExpired(tenantId)`, chưa wired scheduler; không có test release/cancel/`hold_expires_at`. (handoff R3, G5).

### F-08 — Xuất kho FEFO & kiểm tra Serial

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Thủ kho / lấy lô hạn gần nhất, chặn serial sai kho |
| AC | AC-08 (phần FEFO/serial) |
| Kết quả | **Pass** |

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | `POST /issues` SKU_LOT → `GET /picking-suggestions?strategy=FEFO` | `lot_id[0]` = `LOT_NEAR` (2026-12-20) | Đúng | Pass |
| 2 | `POST /issues/{id}/pick` với `SERIAL_WRONG` (đang ở `WH_A2`) | 422 `ERR_SERIAL_WRONG_WAREHOUSE` | Đúng | Pass |

### F-09 — FIFO & kiểm soát âm kho

| AC | AC-08 (FIFO), AC-09 | Kết quả | **Not Run** |
| :--- | :--- | :--- | :--- |

Không có test FIFO riêng, không có test `ERR_NEGATIVE_STOCK_BLOCKED`/allow-negative config (G6). Code có error code trong DES-API §6 nhưng chưa được assert chạy thật.

### F-10 — Chuyển kho 2 bước (In-Transit)

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Thủ kho / bảo toàn tồn giữa kho gửi và kho nhận |
| AC | AC-10 |
| Kết quả | **Pass** |

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | `POST /transfers` TWO_STEP (2 đơn vị) → `/dispatch` | nguồn on_hand 24→22, đích in_transit=2 | Đúng | Pass |
| 2 | `/receive` | đích on_hand=2, in_transit=0 | Đúng | Pass |

### F-11 — Kiểm kê mù & sinh chứng từ cân bằng

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Nhân viên kiểm kê / không thấy số hệ thống khi đếm mù; duyệt sinh GAIN |
| AC | AC-11 |
| Kết quả | **Pass** |

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | `POST /stocktakes` blind=true → `/start` → `GET /lines` | mọi line **không** có `system_qty`/`variance_qty` | Đúng | Pass |
| 2 | `/counts` (9) → `/review` → `/approve` bởi CHECKER | `INV_STOCKTAKE_POSTED`, có gain voucher | Đúng | Pass |

### F-12 — Bất biến sổ cái, Đảo phiếu, Khóa kỳ & SoD

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Kế toán kho / chặn tự duyệt, sổ cái append-only, khóa kỳ, mất audit |
| AC | AC-12 (phần immutability), AC-13, AC-21 (SoD + audit tables) |
| Kết quả | **Pass** |

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | Tạo DISPOSAL_OUT, pick, rồi **MAKER tự post** | 403 `SOD_VIOLATION` | Đúng | Pass |
| 2 | `UPDATE stock_ledger_entries SET qty_delta = qty_delta` trực tiếp SQL | trigger chặn, message chứa `immutable` | Đúng | Pass |
| 3 | `POST /period-locks` (closed_until = now+1h), rồi reverse voucher đã dispatch | 422 `ERR_PERIOD_CLOSED` | Đúng | Pass |
| 4 | Unlock với `checker_user_id = MAKER` | 403 `SOD_VIOLATION` | Đúng | Pass |

> G7: reverse thành công (dấu ngược, khôi phục tồn) và chặn reverse gây âm lịch sử chưa có test riêng.

### F-13 — Thẻ kho / Báo cáo XNT / Export

| AC | AC-15 | Kết quả | **Not Run** |
| :--- | :--- | :--- | :--- |

Không có test stock-card/XNT/export trong suite; UI nút export mới chỉ đổi query param `format` + toast, chưa nối endpoint binary (TASK-660 §5, G8).

### F-14 — Luồng giao diện end-to-end Desktop & Mobile Ionic

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Thủ kho / mở màn hình → lọc → mở drawer → submit → toast/row, cả Desktop & Mobile |
| AC | AC-18, AC-19, AC-20 (browser) |
| Tiền điều kiện | Dev stack chạy được, có tài khoản/tenant, plugin inventory được deploy |
| Kết quả | **Blocked** |

| # | Thao tác / lệnh | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | `npm run backend` | backend-dev healthy | Container **exit 1**: `FlywayValidateException`, checksum 9.1.0 lệch, 10.x/11.x unresolved | Blocked |
| 2 | `npm run web` | ng serve tại :4200 | Up, bundle xong 25s, `:4200` → 200 | Pass (web only) |
| 3 | Playwright `goto http://localhost:4200/apps/inventory` (1440×1000) | redirect login → đăng nhập → `#inventory-root` render | Redirect `/login?returnUrl=/apps/inventory`; `hasInventoryRoot=false`; không có tài khoản/backend | Blocked |
| 4 | Mobile 390×844 | `overflow=0`, touch ≥40px, 0 console.error | Redirect login; ghi nhận **1 console.error** `Failed to load resource: 502 (Bad Gateway)` | Blocked |

**Bằng chứng blocker (KHÔNG phải ảnh nghiệm thu):**

![Hình 1 — F-14 — Desktop 1440x1000, backend 502, redirect login](evidence/env-blocker-desktop.png)

*Hình 1 — F-14 — Desktop 1440×1000: route `/apps/inventory` redirect về `/login`, `#inventory-root` không render. Ảnh chụp thật lúc 17:17 để chứng minh trạng thái Blocked; KHÔNG dùng làm nghiệm thu Pass.*

![Hình 2 — F-14 — Mobile 390x844, backend 502, redirect login](evidence/env-blocker-mobile.png)

*Hình 2 — F-14 — Mobile 390×844: cùng trạng thái Blocked; `scrollWidth=390=innerWidth` (overflow=0) nhưng có 1 console.error 502 do backend down.*

> Không có ảnh nghiệm thu end-to-end nào được chụp vì luồng không chạy được. Theo agent_qa.md §2.5, TR không có ảnh Pass cho flow Blocked — ghi rõ thay vì chụp ảnh giả/dùng mock API.

### F-15 — Các luồng P1 & UI To Do (không code trong gói việc)

| AC | Nội dung | Lý do Not Run |
| :--- | :--- | :--- |
| AC-16 | Notification end-to-end 3 loại | Inventory chỉ phát outbox row; cần fixture notification (TRACE §2 P1) |
| AC-17 (workflow) | Callback duyệt phiếu | Chưa code (SOL §6.2) |
| AC-21 (workflow+drawer) | DOA + Drawer Audit 3-tab UI đầy đủ | Drawer dựng TASK-661 nhưng workflow callback P1; chưa browser test |
| AC-22 | Form resolve 3 tầng | P1, cần `api_form_response_v` ổn định |
| AC-23 | Document-template in/email | P1, ủy thác S16 GA; chỉ chừa slot `?drawer=doc-output` |
| UI To Do | Mobile Ionic `inventory-m-*`, export binary, cột Giá vốn, bảng reservation riêng, Dispatch/Receive mutation | TASK-660/661 §5 ghi To Do; PM quyết gói riêng |

Tất cả: **Not Run / To Do**, không đánh Pass/Done.

## 5. Defect phát hiện

| ID | Severity | Mô tả | Bước tái hiện | Expected / Actual | Trạng thái | Retest |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| [BUG-341](../07_items/BUG-341_inventory_audit_trail_missing_import_build_blocker.md) | **High** | `InventoryAuditTrail.java` thiếu import `InventoryAuditLogRepository` → build fail, 0 test chạy | `mvn -f plugins/pom.xml -pl inventory test` trên baseline 17:12 | Expected build ok/11 test; Actual compile `cannot find symbol`, exit 1 | **Resolved** (edit đồng thời 17:13:26, KHÔNG qua handoff) | v1.1 17:15:27 — **Pass**, 11 tests, 0 failures; giữ lần Fail cũ |

Không còn bug Critical/High mở. BUG-341 Resolved không tự Done — PM đối chiếu nguồn edit tại gate 09. Không có bug Medium/Low sản phẩm xác nhận. Blocker môi trường Flyway (B1) ghi ở §8, không phải bug code inventory.

## 6. Kiểm chứng bổ trợ

| Hạng mục | Lệnh / cách chạy | Kết quả | Ghi chú |
| :--- | :--- | :--- | :--- |
| Backend test PG/Redis thật | `mvn -f plugins/pom.xml -pl inventory test` (v1.1) | **Pass — 11 tests, 0 failures/errors** | 8 integration (`InventoryRealDbIntegrationTest`) + 3 contract; log `backend-test-run-2.log`. Log có dòng `ERROR SqlExceptionHelper Plugin schema routing requires an active JTA transaction` nhưng không làm test fail (row routing fallback), PM/Dev nên rà |
| Backend test (lần đầu, v1.0) | cùng lệnh lúc 17:12 | **Fail — compile error** | `backend-test-run.log`; BUG-341 |
| `-am test` (SDK) | (không chạy lại) | Ngoài scope | Dev báo fail do SDK MinIO (handoff R1); đúng chỉ thị dùng module-only |
| 0 `.spec.ts` | `find plugins/inventory/web -name '*.spec.ts'` | **Pass (0)** | — |
| 0 `fetch()` / inline `template:` / `console.error` trong web src | grep | **Pass (0/0/0)** | 4 component dùng `templateUrl` |
| 0 emoji Unicode | quét `.java/.ts/.html/.json/.css` (range 1F000–1FAFF, 2600–27BF, 2B00–2BFF, FE0F) | **Pass (0)** | backend + web |
| `Map<String,Object>` trong DTO response | grep `dto/`, `api/` | **Pass (0 DTO response)** | 7 hit là `params` map trong `InventorySupport` helper exception — đúng chuẩn envelope, không phải DTO trả về |
| 25 entity `@RegisterEntity` | grep + plugin.json + entity_registry README | **Pass (25/25/25)** | manifest: 25 entities, 7 migrations, 2 screens |
| 0 REST liên plugin / 0 `size=100` | grep outbound HTTP client (WebClient/RestTemplate/@RegisterRestClient) | **Pass (0/0)** | 6 file dùng grpc/kafka/read-contract/outbox; `pageThrough` 0 vì P0 không có cross-plugin data read → N/A |
| Stable ID theo DES-UI §4 | grep `idPrefix`/`hostId`/`tableId`/`inventory-root`/context-menu | **Pass (source)** | ID ghép runtime từ `idPrefix`; **chưa assert bằng browser** (F-14 Blocked) |
| i18n `vi/en` parity | script JSON so sánh key | **Pass** | plugin web 317/317, backend 318/318, core web 4857/4857, mobile 3708/3708; 0 key lệch 2 chiều |
| `npm run i18n:check` | dev đã chạy exit 0 (handoff) | Pass (theo handoff) | PM merge bản packaged 318/318 — QA verify lại đúng 318/318 ở backend |

> Kiểm chứng tĩnh/build **không thay** browser QA. F-14 vẫn Blocked.

## 7. Evidence index

| # | File | Flow / mục đích | Viewport / môi trường | Ngày / version |
| :--- | :--- | :--- | :--- | :--- |
| E1 | `evidence/backend-test-run.log` | v1.0 compile-fail (BUG-341) | Maven/PG/Redis | 2026-12-15 / 1.0 |
| E2 | `evidence/backend-test-run-2.log` | v1.1 11 tests Pass | Maven/PG/Redis | 2026-12-15 / 1.1 |
| E3 | `evidence/stack-backend-start.log` | F-14 backend-dev exit | Docker Compose | 2026-12-15 / 1.1 |
| E4 | `evidence/stack-web-start.log` | F-14 web-dev up | Docker Compose | 2026-12-15 / 1.1 |
| E5 | `evidence/env-probe.log` | F-14 Playwright probe (URL, root, console) | Desktop + Mobile | 2026-12-15 / 1.1 |
| E6 | `evidence/env-blocker-desktop.png` | Hình 1 — blocker (KHÔNG phải nghiệm thu) | 1440×1000 | 2026-12-15 / 1.1 |
| E7 | `evidence/env-blocker-mobile.png` | Hình 2 — blocker (KHÔNG phải nghiệm thu) | 390×844 | 2026-12-15 / 1.1 |

Tất cả file tồn tại trong `08_testing/evidence/`, do QA tự chạy/thu thập. Không có ảnh ngoài repo, không link rời, không ảnh chức năng rời rạc được dùng làm nghiệm thu.

## 8. Rủi ro tồn đọng và giới hạn

- **B1 (Blocker browser):** `docker compose --profile dev up -d backend-dev` → `openerp-backend-dev` exit 1, `FlywayValidateException: Validate failed` (checksum 9.1.0 applied `1255718697` vs local `-2116364379`; 10.0.0…11.0.5 applied but unresolved) trên `openerp_dev`. Cần PM reset/repair DB dùng chung **hoặc** cấp DB QA riêng + deploy plugin inventory vào runtime. Không tự sửa DB/schema (ngoài write scope). Hệ quả: AC-18/19/AC-20-browser `Blocked`.
- **G2–G8 (Not Run tiêu chí con P0):** AC-03 tạo/UoM, AC-04 đối chiếu ledger, AC-05 nhập/QC/backorder, AC-07 release/expiry, AC-08 FIFO, AC-09 âm kho, AC-12 reverse dương, AC-14 AVCO, AC-15 stock-card/XNT/export — suite 11 test không assert các phần này dù code/error code có trong source. Đề xuất PM giao Developer bổ sung test thực hoặc tách gói QA tiếp; **không** suy Pass từ "11 tests Pass".
- **R2 (handoff):** `TenantContext` SDK chỉ có `branchIds()`, không có `warehouse_ids`; scope kho dùng branch scope — AC-01 chưa phủ toàn phần "giới hạn theo warehouse_ids". Cần Core bổ sung projection.
- **R3/R7:** auto-release reservation chưa wired scheduler; outbox chưa Kafka drain (đúng nghĩa vụ P0 AC-16 phát row); `pageThrough` không có vì P0 không có cross-plugin read.
- **Moving baseline:** edit đồng thời 17:13:26 (BUG-341) ngoài handoff → nguy cơ QA retest trên code không ổn định. PM freeze baseline trước gate.
- **MinIO/Kafka tắt:** `-am test` SDK fail ngoài scope (handoff R1) — không ảnh hưởng module inventory nhưng là rủi ro khi đóng gói.
- **Không có Medium/Low bug mở**; không có Critical/High mở.

## 9. Sign-off

| Vai trò | Kết quả | Người / ngày | Nguồn / baseline |
| :--- | :--- | :--- | :--- |
| QA sign-off | **Pending — Partial / Not Ready for Closure** | `sdlc-qa` / 2026-12-15 | TR v1.1, HEAD `77064168…` + edit 17:13:26 |
| PM DoD | Pending | PM / — | `09_review` (chưa có) |
| Customer acceptance | Pending | khách hàng / — | CONF-S13-001 v1.0 (đã APPROVED scope, chưa nghiệm thu kết quả) |

QA **không** ký Done/Pass/Approved. Khuyến nghị PM: (1) xử lý B1 để mở browser Dual-Mode; (2) quyết đích G2–G8 & P1; (3) freeze baseline; (4) đối chiếu BUG-341 nguồn edit. Chỉ đóng Sprint khi 0 Critical/High và đủ evidence AC cam kết.

## 10. Lịch sử phiên bản

| Version | Ngày | Tester | Baseline | Thay đổi | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-15 17:12 | `sdlc-qa` | HEAD `77064168…`, working tree (chưa có import) | Lần chạy đầu; backend **compile fail** (BUG-341), browser chưa thử | **Fail** (build-blocker) |
| 1.1 | 2026-12-15 17:18 | `sdlc-qa` | cùng HEAD, + edit đồng thời 17:13:26 (`InventoryAuditTrail` import) | Retest backend **Pass 11 tests**; thử dev stack → backend Flyway exit, browser **Blocked**; bổ sung static/i18n/entity checks, evidence E1–E7 | **Partial / Not Ready for Closure** |

> Giữ nguyên ID `TR-S13-001` qua mọi lần chạy. Không xoá/ghi đè kết quả Fail của v1.0 (xem E1 & BUG-341).
