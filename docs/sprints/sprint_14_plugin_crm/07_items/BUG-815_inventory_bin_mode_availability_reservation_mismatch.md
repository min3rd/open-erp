# [BUG-815] Kho `bin_mode=SIMPLE` có tồn trong bin: `InventoryAvailabilityApi` báo còn hàng nhưng `InventoryReservationApi` chỉ khóa dòng `bin_id IS NULL` → CRM confirm 422 `CRM_ORDER_INSUFFICIENT_STOCK`

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-815 / Bug tích hợp in-process Inventory ↔ CRM (tồn kho theo bin) / Sprint 14 (2026-12-22) |
| Severity / trạng thái | **Medium** / **Verified — QA retest vòng 11 (2026-12-28, baseline `0f9a9ed0`, `TR-S14-001` 1.12): kế thừa backend r10 19 class / 60 test Pass (backend source diff 0); API live r11 35/35 fixture mới SIMPLE/FULL_TREE/NONE; migration `V12.15.1` + RLS/registry verified**; lịch sử: QA retest vòng 10 Verified (2026-12-28, baseline `c6d55568`), Open — Deferred PM decision 2026-12-23 (workaround `bin_mode=NONE`; owner `sdlc-architect` + `sdlc-developer`) |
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
| QA retest vòng 10 2026-12-28 (`TR-S14-001` 1.11, baseline `c6d55568`, branch `fix/sprint-14-carryover-bugs`; image backend `434312fe9ab4` / web `498f3b72076d`; token `eaaea3ae5f4fdd25`; Flyway `V12.15.1`; DB/Redis QA10 mới) | Migration `V12.15.1` (`bin_allocations JSONB` nullable, `chk_res_bin_allocations_array`, RLS `t|t` + policy 1 + grants, Entity Registry `binAllocations`); inventory full **19 class / 60 test Pass** gồm `InventoryBinReservationIntegrationTest` 6/6 trên `openerp_test_s14_qa10_inv` + `/10`; API live **35/35** — SIMPLE/FULL_TREE (bin 3+2): availability 5, confirm qty 4 → 200 `CONFIRMED/STOCK_RESERVED` 1 reservation `bin_allocations` A:3/B:1, balances `3/3/0` & `2/1/1`, cancel 200 `CANCELLED/RELEASED` release 4 về available 3/2, qty 6 → 422 `CRM_ORDER_INSUFFICIENT_STOCK` `available=5 requested=6` DRAFT không reservation; NONE regression `bin_allocations=null`, confirm/cancel 200, balances `5/4/1`→`5/0/5`, qty 6 422 / giữ hành vi cũ | **Verified** | Evidence `qa-2026-12-28-r10/results-api.json` (bug815 35/35), `results-backend.json`, `results-deploy-check.txt`; `TR-S14-001` 1.11 §4.22 R-22, §6.1/§6.2 / `sdlc-qa` / 2026-12-28 |
| QA retest vòng 11 2026-12-28 (`TR-S14-001` 1.12, baseline `0f9a9ed0`, branch `fix/sprint-14-carryover-bugs`; image backend `434312fe9ab4` giữ nguyên / web `6f131b91b6d6`; token `d4c0b063f94a0b0e`; Flyway `V12.15.1`) | Backend/migration/inventory source diff 0 từ r10 (`results-backend-carryforward.json`; inventory full 19 class / 60 test kế thừa); API live r11 **35/35** — fixture mới 3 bộ kho/SKU `WH-00-BIN11`/`TREE11`/`NONE11`: `SIMPLE`/`FULL_TREE` availability 5, confirm qty 4 → 200 `CONFIRMED/STOCK_RESERVED` 1 reservation `bin_allocations` A:3/B:1, balances `3/3/0` & `2/1/1`, cancel 200 `RELEASED` release 4 → available 5, qty 6 → 422 `available=5 requested=6` DRAFT; `NONE` `bin_allocations=null`, `5/4/1`→`5/0/5`; migration `V12.15.1` + schema/RLS/registry verified / kỳ vọng đã đạt | **Pass** | `TR-S14-001` 1.12 §4.23 R-29; evidence `qa-2026-12-28-r11/results-api.json`, `results-deploy-check.txt`, `results-backend-carryforward.json`; `/ `sdlc-qa` / 2026-12-28 |


## 5. Bàn giao

- Chuyển `sdlc-developer` thống nhất cơ chế tồn theo bin giữa availability và reservation (hoặc tài liệu hóa/validate ràng buộc kho bin không hỗ trợ giữ hàng và chặn ở availability).
- QA re-test bằng `bin-mode-repro.mjs` sau khi sửa; xác nhận kho `bin_mode=NONE` (mặc định) không hồi quy; cập nhật cùng `TR-S14-001`.


## 6. Theo dõi carry-over (Sprint 15 — 2026-12-28)

- **Sprint nguồn:** Sprint 14 (đã Closed 2026-12-28); **Sprint theo dõi hiện hành:** Sprint 15 `sprint_15_plugin_purchasing`.
- **Fix task:** [`TASK-824`](../../sprint_15_plugin_purchasing/07_items/TASK-824_fix_bug_815_inventory_bin_aware_availability_reservation.md) — GitHub #214; nhánh `fix/sprint-14-carryover-bugs` từ `origin/develop` `a74c95c6`; baseline `a74c95c6`.
- **Trạng thái (QA retest vòng 10):** **Verified — QA retest vòng 10 (`TR-S14-001` 1.11, baseline `c6d55568`, 2026-12-28; PM verified 2026-12-28; GitHub Closed; PR #221 open); chỉ Verified/Closed chính thức sau PM xác minh; lịch sử: In Progress — dispatch `sdlc-architect`/`sdlc-developer`.**
- **Trạng thái (QA retest vòng 11):** **Verified — QA retest vòng 11 (`TR-S14-001` 1.12, baseline `0f9a9ed0`, 2026-12-28; PM verified 2026-12-28; GitHub #212/#214 Closed; PR #221 open)**; backend source diff 0 từ r10, API r11 35/35 fixture mới; lịch sử QA retest r10 Verified giữ nguyên.
