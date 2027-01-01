# [TASK-824] Fix BUG-815 — bin-aware Inventory availability/reservation (`bin_mode=SIMPLE`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `TASK-824` / Task carry-over fix (Sprint 15 theo dõi hiện hành; **nguồn Sprint 14** `BUG-815`) / Sprint 15 — `sprint_15_plugin_purchasing` |
| GitHub Issue | #214 (https://github.com/min3rd/open-erp/issues/214) |
| Severity / trạng thái | **Medium** / **Done — QA verified vòng 11 (2026-12-28, baseline `0f9a9ed0`, `TR-S14-001` 1.12; PM verified 2026-12-28; GitHub #214 Closed; PR #221 open)**; lịch sử: Done — QA retest vòng 10 Verified, In Progress — dispatched `sdlc-architect` + `sdlc-developer` (2026-12-28) |
| Owner/agent / reviewer | `sdlc-architect` (contract/design) + `sdlc-developer` (code/test) / `sdlc-qa` (retest + regression) |
| Cập nhật / baseline | 2026-12-28 / nhánh `fix/sprint-14-carryover-bugs` từ `origin/develop` `a74c95c6`; nguồn `BUG-815` Sprint 14 |
| depends_on / blocks / parent | depends_on `BUG-815`; blocks đóng `BUG-815` (#212) / parent: carry-over Sprint 15 §6 `READ-S15-001` |
| Input / liaison | [`BUG-815`](../../sprint_14_plugin_crm/07_items/BUG-815_inventory_bin_mode_availability_reservation_mismatch.md); [`ADR-S14-002`](../../sprint_14_plugin_crm/05_solutions/03_ADR-S14-002_crm_inprocess_integration_contracts.md) §2.1–§2.2, §13.6; [`DES-API-S14-001`](../../sprint_14_plugin_crm/06_designs/api/01_DES-API-S14-001_crm_api_design.md) §6; `plugins/inventory` |
| Write scope | `sdlc-architect`: contract/design inventory (`ADR-S14-002`, `DES-API-S14-001`, `DES-ARCH-S14-001`, `DES-DB-S14-001` nếu cần) + `TASK-824`/`BUG-815` history; `sdlc-developer`: `plugins/inventory/src/main/java/**`, `plugins/inventory/src/test/java/**`, `plugins/crm/src/test/java/**` nếu bổ sung luồng CRM confirm, docs item; **không** sửa migration cũ tùy tiện, AGENTS/rules/`.spec.ts`/TR/QA evidence |

## 1. Mục tiêu và scope

- Làm `InventoryAvailabilityApi.checkAvailability` và `InventoryReservationApi.reserve/release` nhất quán cho kho có bin (`bin_mode=SIMPLE`), giữ nguyên hành vi mặc định kho `bin_mode=NONE`.
- Yêu cầu: tồn khả dụng báo cho kho bin SIMPLE phải giữ được (hoặc nếu có phần không giữ được phải phản ánh đúng trong availability); CRM confirm SO trên kho `bin_mode=SIMPLE` có đủ tồn phải thành công 200; không hồi quy kho `bin_mode=NONE` / các API inventory hiện hữu.
- Không đổi schema CRM; nếu cần schema/contract inventory, Architect chốt phương án tối thiểu, migration an toàn + RLS/Entity Registry đầy đủ (nếu áp dụng).

## 2. Các thao tác

- [ ] Architect đọc code `InventoryAvailabilityApiImpl`, `InventoryReservationApiImpl`, `ReservationService`, `InventoryInProcessSupport`, `InventoryPostingService`, `StockReservation`; chốt phương án bin-aware (bảng contract/design cập nhật + version/history).
- [ ] Developer triển khai fix + integration test PostgreSQL 16/Redis 7 thật (availability/reservation + CRM confirm luồng `bin_mode=SIMPLE`; regression `bin_mode=NONE`).
- [ ] Cập nhật lịch sử `BUG-815`/`TASK-824`; bàn giao QA.
- [ ] QA retest + regression, cập nhật TR canonical; chỉ đóng Issue #212/#214 sau QA Verified.

## 3. Tiêu chí và kiểm chứng

- [ ] Kho `bin_mode=SIMPLE`: nhập tồn vào bin → availability báo đúng → CRM confirm SO thành công (200) khi đủ tồn; reservation/release cân đối `reserved/available`; không 422 sai.
- [ ] Kho `bin_mode=NONE`: hành vi cũ giữ nguyên; regression test inventory + CRM pass.
- [ ] Backend tests chạy trên PostgreSQL 16 + Redis 7 thật, DB/Redis riêng, không H2/mock.
- [ ] Tài liệu contract/design đồng bộ code; `check-docs` 0 lỗi; `git diff --check` 0.

## 4. Bàn giao và lịch sử

- **Dispatch 2026-12-28:** `sdlc-architect` chốt contract bin-aware; `sdlc-developer` triển khai; baseline `a74c95c6` trên nhánh `fix/sprint-14-carryover-bugs`.
- **Trạng thái:** **Done — QA retest vòng 10 Verified (2026-12-28, baseline `c6d55568`, `TR-S14-001` 1.11; PM verified 2026-12-28; GitHub Closed; PR #221 open)**; lịch sử: In Progress — dispatched `sdlc-architect` + `sdlc-developer` (2026-12-28)

## 5. QA retest vòng 10 (2026-12-28)

- QA retest vòng 10 **Verified** (2026-12-28, `TR-S14-001` 1.11, baseline `c6d55568`): `BUG-815` đạt — migration `V12.15.1` applied + RLS/Entity Registry verified; inventory full **19 class / 60 test Pass** (gồm `InventoryBinReservationIntegrationTest` 6/6 trên DB/Redis QA10 mới); API live **35/35** — SIMPLE/FULL_TREE confirm qty4 200 `CONFIRMED/STOCK_RESERVED` + `bin_allocations` A:3/B:1, cancel 200 `CANCELLED/RELEASED` buckets, qty6 422 `available=5 requested=6` DRAFT; NONE regression giữ nguyên. Evidence `results-api.json`, `results-backend.json`, `results-deploy-check.txt`; `TR-S14-001` 1.11 §4.22 R-22; chưa commit/push/đóng GitHub issue (PM xử lý).

## 6. QA retest vòng 11 (2026-12-28)

- QA retest vòng 11 **Verified** (2026-12-28, `TR-S14-001` 1.12, baseline `0f9a9ed0`): backend/migration/inventory source diff 0 từ r10 (`results-backend-carryforward.json`; inventory full 19 class / 60 test kế thừa); API live r11 **35/35** fixture mới 3 bộ kho/SKU `SIMPLE`/`FULL_TREE`/`NONE` — availability 5, confirm qty 4 → 200 `CONFIRMED/STOCK_RESERVED` `bin_allocations` A:3/B:1, balances `3/3/0` & `2/1/1`, cancel 200 `RELEASED` release 4 → available 5, qty 6 → 422 `available=5 requested=6` DRAFT; `NONE` `bin_allocations=null`, `5/4/1`→`5/0/5`; `V12.15.1`/RLS/registry verified (`results-deploy-check.txt`). Evidence `results-api.json`, `results-deploy-check.txt`, `results-backend-carryforward.json`; `TR-S14-001` 1.12 §4.23 R-29; chưa commit/push/đóng GitHub issue (PM xử lý).
