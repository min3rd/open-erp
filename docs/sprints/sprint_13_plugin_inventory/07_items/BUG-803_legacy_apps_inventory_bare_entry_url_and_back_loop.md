# [BUG-803] Vào lại module bằng `/apps/inventory` (bare/trailing slash) không hydrate `?warehouse=A`: URL thiếu param, push history, tải overview 2 lần, Back kẹt vòng

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-803 / Bug URL-first & history (P0 context continuity) / Sprint 13 — follow-up 5 (2026-12-21) |
| Severity / trạng thái | **High** / **Verified — Done** (owner `sdlc-developer`; QA phát hiện TR 8.10; sửa xong 2026-12-22; QA retest TR 8.11 §30 ngày 2026-12-22 — Pass thật) |
| Reporter / owner-agent | `sdlc-qa` (HANDOFF-S13-FOLLOWUP5-QA 0.3, P0 E2E + AC-S13-006-01/03); đề nghị `sdlc-developer` sửa core legacy redirect / inventory shell default route |
| AC / flow / mức | `AC-S13-006-01`(b) URL phản ánh `?warehouse=A` khi URL ban đầu không có, hydrate bằng `replaceUrl`, không thêm history; `AC-S13-006-03`(b) Back không bị kẹt do redirect vòng, không tải 2 lần; DES-UI-S13-005 §3.2/§8.2 `S-F87-02` (quay lại `/apps/inventory` → home hydrate `?warehouse=A` replaceUrl, 1 lần tải) · **High** (P0 AC sai trong đúng luồng S-F87-02, Back bị kẹt vòng không workaround bằng nút Back; tải overview 2 lần; URL không phản ánh ngữ cảnh) |
| Cập nhật / input version | 2026-12-22 / [TR-S13-001 8.11 §30](../08_testing/01_TR-S13-001_inventory_acceptance.md) · [TR-S13-001 8.10 §29](../08_testing/01_TR-S13-001_inventory_acceptance.md) · DES-UI-S13-005 0.1 · CONF-S13-006 0.1 |
| depends_on / blocks / parent | parent: [FEAT-87](./FEAT-87_context_continuity_minimal_actions.md); liên quan `TASK-797` |

## 1. Hiện tượng (đo thật 1440×1000, V4, tenant T1, context nhớ `QA4-W1`)

Thiết lập: V4 đăng nhập → `/settings/apps/inventory/home` chọn kho `QA4-W1` (memory `openerp.ctx.v1.inventory.<T1>.<V4>` = `{context:{warehouseCode:"QA4-W1"}}`) → rời module sang Core `/account` → mở lại module.

- **Vào `/apps/inventory` (bare) hoặc `/apps/inventory/`:**
  - URL cuối: `/settings/apps/inventory/home` — **thiếu `?warehouse=QA4-W1`**; chip/picker vẫn hiển thị A (ngữ cảnh từ memory vẫn áp) nhưng URL không phản ánh.
  - History: `replace` tại `/apps/inventory` → **`push`** `/settings/apps/inventory` → `/settings/apps/inventory/home` (history length `4 → 6`, +2 entry thay vì +1).
  - Network: **2 request** `GET /api/v1/inventory/workspace/overview?warehouse_id=5adefac1-...` giống hệt nhau (tải 2 lần; không có nháy dữ liệu ALL nhưng vẫn double load).
  - **Back kẹt vòng:** bấm Back lần 1 và lần 2 đều trở lại/đứng ở `/settings/apps/inventory/home` (history length vẫn 6), không quay về `/account/detail`.
- **Đối chứng (control) — `/apps/inventory/home`:** URL cuối `/settings/apps/inventory/home?warehouse=QA4-W1` (hydrate replace, 0 push), 1 request overview scope A, Back về `/account/detail` — đạt.
- Trailing slash `/apps/inventory/` lỗi giống hệt bare (URL thiếu param, push, 2 overview).

## 2. Kết quả mong đợi

- Vào `/apps/inventory` đường dẫn cũ (bare hoặc có `/`) khi memory có A: màn home phải hydrate `?warehouse=QA4-W1` bằng **replace** (không push, history +1), chỉ **1** request overview scoped A, Back trở về trang trước (`/account/detail`); hành vi bằng đường dẫn chuẩn `/apps/inventory/home`.
- Không tạo vòng redirect khi Back; giữ chip/picker A và drawer prefill A như hiện tại.

## 3. Bước tái hiện & evidence

1. V4 đăng nhập → `/settings/apps/inventory/home` → chọn `QA4-W1` (xác nhận memory lưu A).
2. Đi tới `/account` (Core Settings) rồi mở `/apps/inventory` (và lặp lại với `/apps/inventory/`).
3. Quan sát URL/chip/network/history; bấm Back 2 lần → vẫn ở `/settings/apps/inventory/home`.
4. Đối chứng: lặp lại với `/apps/inventory/home` → đạt.

- Evidence: `08_testing/evidence/followup5-2026-12-21/data/entry-legacy-apps.json` (cases `bare`, `slash`, `home`; checks `bare.url_reflects_warehouse_A`, `bare.hydrate_replace_no_push`, `bare.single_scoped_overview_request`, `bare.back_returns_to_settings_account_no_loop`, `bare.history_len_delta_plus1`, `control_apps_inventory_home.*`), ảnh `f02-url-first-history/1440x1000/03-legacy-bare-apps-inventory-arrived.png`, `04-legacy-apps-inventory-home-control-arrived.png`, `04-legacy-apps-inventory-home-control-after-back.png`.

## 4. Phân tích kỹ thuật gợi ý (QA đọc code, không sửa)

- `src/frontend/web/src/app/core/guards/legacy-module-redirect.guard.ts`: `/apps/inventory` → `router.parseUrl('/settings/apps/inventory')` (không có screen segment); host route rỗng được shell inventory tự chuyển sang `/home` và phát `history: 'push'` (xem `plugins/inventory/web/src/app/inventory-plugin-shell.component.ts` `applyHostRoute` + `emitRoute` dùng `this.navigation.consume()` mặc định push).
- Do route rỗng/đích mặc định được host ghi đè bằng push sau hydrate, patch `?warehouse=A` (replace) bị mất và home mount lại → gọi overview lần 2; entry `/settings/apps/inventory` còn lại trong history khiến Back lặp lại redirect → push lại `/home`.
- Đề xuất: xử lý default segment (bare/root) bằng replace trước khi emit; tránh push khi chỉ là redirect mặc định; đảm bảo hydration `?warehouse` giữ nguyên sau khi host nhận route.

## 5. Lịch sử

| Phiên bản | Ngày | Người cập nhật | Trạng thái | Nội dung |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-21 | `sdlc-qa` | **Open** | QA follow-up 5 phát hiện trên baseline 8.10: `/apps/inventory` bare/trailing slash không hydrate `?warehouse=A`, push history, 2 overview, Back kẹt vòng; control `/apps/inventory/home` đạt; evidence JSON + ảnh |
| 0.2 | 2026-12-22 | `sdlc-developer` | **Fixed — chờ QA retest** | Sửa legacy redirect + inventory shell replace/hydration reset; smoke Dev bare/slash/no-memory/ALL Pass; chờ QA retest TR 8.11 |
| 0.3 | 2026-12-22 | `sdlc-qa` | **Verified — Done** | QA retest TR 8.11 §30 trên bundle served 5B: `/apps/inventory` bare + `/apps/inventory/` (memory A/ALL/none) → final URL `?warehouse=QA4-W1` với A, history chỉ replace (0 push, +1), 1 overview A, Back về `/account/detail`, 0 loop; control `/apps/inventory/home` + drawer prefill A Pass; 22/22 check Pass. Lưu ý: route `/settings/apps/inventory` còn lỗi riêng → `BUG-809` (Medium, Open) |

## 6. Fix Dev (2026-12-22) — Fixed, chờ QA retest

- **Nguyên nhân:** guard legacy `/apps/inventory` (bare/trailing slash) chuẩn hóa về `/settings/apps/inventory` không có screen segment; Core route rỗng khiến shell inventory tự chuyển `/home` bằng `push`, ghi đè hydration replace trước đó, host remount gây 2 request overview và history có entry bare khiến Back lặp redirect; hydration cache trong `InventoryWorkingContextService` còn sót qua remount.
- **Sửa:** `legacyModuleRedirectGuard` chuẩn hóa trực tiếp `inventory` bare/trailing slash sang `/settings/apps/inventory/home` (giữ nguyên query, ví dụ `?warehouse=QA4-W1`); shell inventory đánh dấu redirect default/unknown là URL normalization và emit `history: 'replace'`; `InventoryWorkingContextService.resetForShellMount()` xóa cache hydrate khi shell mount lại.
- **File:** `src/frontend/web/src/app/core/guards/legacy-module-redirect.guard.ts`, `plugins/inventory/web/src/app/inventory-plugin-shell.component.ts`, `plugins/inventory/web/src/app/core/inventory-working-context.service.ts`.
- **Kiểm chứng Dev (Playwright/Chromium trên bundle served, không phải QA Pass):** bare `/apps/inventory` và `/apps/inventory/` → URL `/settings/apps/inventory/home?warehouse=QA4-W1`, 0 push / replace, 1 request `workspace/overview?warehouse_id=<QA4-W1>`, history +1, Back về `/account/detail`; memory ALL/không có memory → `/home`, 0 push, 1 overview, Back về `/account/detail`; 0 `console.error`/`pageerror`. Chi tiết: `00_HANDOFF-S13-FOLLOWUP5B-DEV.md` 0.2 §6.5.

## 7. QA retest (TR-S13-001 8.11 §30 — 2026-12-22) — Verified — Done

- **Kết quả:** **Pass 22/22** — `data/bug-803.json`, `data/entry-legacy-apps.json`; ảnh Hình 30-1..30-3 (`f01-bug803-legacy-entry/1366x768/02-bare-entry-home-A-url-hydrated-1366x768.png`, `03-bare-entry-drawer-prefill-A-1366x768.png`, `04-bare-entry-all-memory-home-1366x768.png`).
- **Đo thực:** `/apps/inventory` bare, memory A → `/settings/apps/inventory/home?warehouse=QA4-W1`, chip/picker A; history `replace /apps/inventory` → `replace /settings/apps/inventory/home` (`hlen` 4→5, 0 push); 1 request `GET /api/v1/inventory/workspace/overview?warehouse_id=5adefac1-616e-446a-a1c1-b241165a9f0a`; Back → `/account/detail` (`hlen` 5, `inInventory:false`), Forward → home A; memory ALL → home không param, chip "Tất cả kho", 1 replace, 1 overview; memory none → tương tự; trailing slash `/apps/inventory/` kết quả y hệt; control `/apps/inventory/home` Pass; từ bare mở tạo nhập → `/receipts?warehouse=QA4-W1&drawer=create&kind=receipt` prefill `QA4-W1` + `PURCHASE_IN`; 0 console/pageerror/bad response/failed request.
- **Ghi chú phạm vi:** QA kiểm thêm `/settings/apps/inventory` và `/settings/apps/inventory/` (root settings, không phải route `/apps/inventory` của bug này) → phát hiện lỗi mới: cuối cùng tới home A nhưng history có `push`, `+2`, 2 request overview, Back kẹt home → tách thành `BUG-809` Medium Open (8 Pass / 10 Fail, `data/bug-809.json`).
