# [BUG-815] Kho `bin_mode=SIMPLE` có tồn trong bin: `InventoryAvailabilityApi` báo còn hàng nhưng `InventoryReservationApi` chỉ khóa dòng `bin_id IS NULL` → CRM confirm 422 `CRM_ORDER_INSUFFICIENT_STOCK`

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-815 / Bug tích hợp in-process Inventory ↔ CRM (tồn kho theo bin) / Sprint 14 (2026-12-22) |
| Severity / trạng thái | **Medium** / **In Progress — carry-over fix Sprint 15 (`TASK-824`, #214); trước đó Open — Deferred theo PM decision 2026-12-23** (Sprint 15 backlog + Architect; workaround `bin_mode=NONE` — mặc định khi tạo kho qua API; owner `sdlc-architect` + `sdlc-developer`; QA phát hiện khi seed luồng SO confirm; ảnh hưởng kho bật bin) |
| Reporter / owner-agent / reviewer | `sdlc-qa` / `sdlc-developer` / QA |
| Cập nhật / baseline / môi trường | 2026-12-22 / branch `docs/sprint-14-crm-monolith-rework`, HEAD `9bf01cbb6ab0f1c474667f99cd3f981122a8c735` + working tree (96 file) / stack QA local (`openerp-backend` :8088 image rebuild, PostgreSQL 16 + Redis 7), tenant `qa-s14-crm` |
| Input / dependency / write scope | `CONF-S14-001` 3.0 AC-09/AC-10/AC-25 (SO confirm giữ hàng thật qua in-process API), `DES-API-S14-001` §6 (`InventoryReservationApi`/`InventoryAvailabilityApi`), `TASK-806`; write scope gợi ý: `plugins/inventory/src/main/java/com/vn9melody/openerp/plugins/inventory/service/InventoryAvailabilityApiImpl.java` / `ReservationService.java` / `InventoryInProcessSupport.java` |
| GitHub Issue | #212 (https://github.com/min3rd/open-erp/issues/212) — tạo bổ sung 2026-12-28 theo `core_sdlc.md` §3.1 |

## 1. Hiện tượng và hệ quả

Với kho `bin_mode=SIMPLE` (có bin mặc định), nhập kho ghi tồn vào dòng `stock_balances` theo `bin_id`. Khi xác nhận đơn CRM:
- `InventoryAvailabilityApiImpl.check()` cộng **tất cả** dòng balance theo `(warehouse, sku)` (bao gồm dòng theo bin) → báo `available=5` tại kho bin; CRM chọn kho này để giữ hàng.
- `InventoryReservationApiImpl.reserve()` → `ReservationService.reserveInCurrentTransaction()` khóa balance bằng `posting.lockBalance(tenantId, warehouseId, null, skuId, lotId)` — chỉ đọc dòng **`bin_id IS NULL`** (đang 0) → ném `ERR_INSUFFICIENT_AVAILABLE_STOCK`, CRM map thành **422 `CRM_ORDER_INSUFFICIENT_STOCK`** (params `available:"0"`).

Kết quả: đơn CRM không xác nhận được dù tồn kho thực tế còn, và thông báo lỗi tự mâu thuẫn với `GET /inventory/stock-balances` (cùng kho báo available 5). Workaround QA đã dùng: tạo kho `bin_mode=NONE` (mặc định của `MasterDataService.createWarehouse` khi bỏ trống `bin_mode`) → SO confirm thành công.

## 2. Tái hiện

1. Tenant `qa-s14-crm`, admin: `POST /inventory/warehouses` `{code:"WH-QA-BIN-…", name:"Kho QA bin SIMPLE", branch_id:<CN-HN>, warehouse_type:"PHYSICAL", bin_mode:"SIMPLE"}` → 201.
2. `POST /inventory/warehouses/{id}/bins` `{code:"BIN-QA-…", name:"Vị trí mặc định"}` → 201; `PATCH /inventory/bins/{binId}/default` → 200.
3. `POST /inventory/receipts` (PURCHASE_IN, kho trên, `SKU-S14-001` qty 5) → submit → receive → 200 `INV_RECEIPT_POSTED`.
4. `GET /inventory/stock-balances?warehouse_id=<kho>&sku_id=<SKU-S14-001>` → 1 dòng: `bin_code=BIN-QA-…`, `on_hand=5`, `reserved=0`, `available=5`.
5. `POST /crm/sales-orders` (account `ACC-S14-005`, 5 × `SKU-S14-001` @200.000) → `POST /crm/sales-orders/{id}/confirm` `{idempotency_key:…}` → **422 `CRM_ORDER_INSUFFICIENT_STOCK`** với `params.warehouse_id=<kho bin>`, `available:"0"`, `requested:"5.000000"`, `alternatives` gồm `WH-QA-HN` available 80.

## 3. Actual và expected

- **Actual:** availability (cộng dòng bin) và reservation (chỉ dòng `bin_id NULL`) không nhất quán → 422 dù tồn kho khả dụng 5.
- **Expected:** với kho bật bin, reservation phải giữ được tồn trong bin (tổng available theo bin hoặc dùng bin mặc định/định tuyến bin) để khớp `InventoryAvailabilityApi`, hoặc availability không được báo khả dụng cho phần tồn mà reservation không giữ được; CRM confirm phải thành công khi tồn thực tế đủ.
- **Evidence:** `.tmp/qa-s14/bin-mode-repro.json` (toàn bộ bước + balances + params 422), log seed `.tmp/qa-s14/state.json` (kho `WH-S14-HN`/`WH-S14-HCM` ban đầu `bin_mode=SIMPLE` gây cùng lỗi trước khi chuyển sang `WH-QA-HN`/`WH-QA-HCM` `bin_mode=NONE`).
- **Code refs (QA đọc, không sửa):** `InventoryAvailabilityApiImpl.check` (sum theo `warehouseId, skuId` không lọc bin); `ReservationService.reserveInCurrentTransaction` (`lockBalance(..., null, ...)`); `InventoryInProcessSupport.alternatives` (`b.binId is null`); `InventoryPostingService.lockBalance` (khóa theo `bin_id`).

## 4. Sửa và re-test

| Lần / baseline / môi trường / lệnh-bước | Actual / expected | Kết quả | Evidence / QA / ngày |
| :--- | :--- | :--- | :--- |
| Lần 1 / HEAD `9bf01cbb` + working tree / stack QA local / `bin-mode-repro.mjs` | Balances bin available 5; confirm 422 `CRM_ORDER_INSUFFICIENT_STOCK` available 0 / confirm thành công hoặc availability khớp reservation | **Fail** | `.tmp/qa-s14/bin-mode-repro.json` / `sdlc-qa` / 2026-12-22 |
| PM decision 2026-12-23 (không retest sửa theo `TASK-813` §4C) / HEAD `9bf01cbb` + working tree + `TASK-814`/`TASK-815`; image backend `c353167ad755`, web `5a25aaa82588`; token `3a3e73eae15a5e18` | Không chạy lại `bin-mode-repro`; giữ hiện trạng 422 cho kho `bin_mode=SIMPLE` / PM quyết định defer: giữ **Open**, workaround mặc định `bin_mode=NONE` (kho QA `WH-QA-HN`/`WH-QA-HCM` dùng trong toàn bộ retest SO/merge), owner `sdlc-developer`, đích **Sprint 15 backlog + Architect**, **không chặn QA Pass** | **Open — Deferred (PM decision 2026-12-23)** | `TASK-813` §4C; `TR-S14-001` 1.1 §8 / `sdlc-pm` / 2026-12-23 |
| QA retest vòng 2 2026-12-23 (`TR-S14-001` 1.2) / HEAD `9bf01cbb` + working tree + `TASK-814`/`TASK-815`/`TASK-816`; image backend `d5e1542ae1a9`, web `8b7d34223576`; token `c7c511cb9cb9192e` | Không retest sửa theo PM decision (không chạy lại `bin-mode-repro`); workaround `bin_mode=NONE` vẫn dùng trong SO merge SoD retest (kho `WH-QA-HCM`: confirm 200, DELIVERY_OUT post, SO `DELIVERED`, AR mở 500.000) / giữ **Open — Deferred** theo PM decision (Sprint 15 backlog + Architect, workaround `bin_mode=NONE`, owner `sdlc-developer`, không chặn QA Pass) | **Open — Deferred (PM decision 2026-12-23)** | `results-api.json` `sod.merge.*`; `TR-S14-001` 1.2 §8 / `sdlc-qa` / 2026-12-23 |

## 5. Bàn giao

- Chuyển `sdlc-developer` thống nhất cơ chế tồn theo bin giữa availability và reservation (hoặc tài liệu hóa/validate ràng buộc kho bin không hỗ trợ giữ hàng và chặn ở availability).
- QA re-test bằng `bin-mode-repro.mjs` sau khi sửa; xác nhận kho `bin_mode=NONE` (mặc định) không hồi quy; cập nhật cùng `TR-S14-001`.


## 6. Theo dõi carry-over (Sprint 15 — 2026-12-28)

- **Sprint nguồn:** Sprint 14 (đã Closed 2026-12-28); **Sprint theo dõi hiện hành:** Sprint 15 `sprint_15_plugin_purchasing`.
- **Fix task:** [`TASK-824`](../../sprint_15_plugin_purchasing/07_items/TASK-824_fix_bug_815_inventory_bin_aware_availability_reservation.md) — GitHub #214; nhánh `fix/sprint-14-carryover-bugs` từ `origin/develop` `a74c95c6`; baseline `a74c95c6`.
- **Trạng thái:** In Progress — dispatch `sdlc-architect` chốt contract bin-aware + `sdlc-developer` fix/test; chỉ Verified/Closed sau QA retest.
