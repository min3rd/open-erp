# [BUG-809] Route `/settings/apps/inventory` (và trailing slash) khi memory A: history `replace` + `push` (+2), 2 request overview, Back kẹt tại home thay vì về `/account/detail`

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-809 / Bug URL-first & history (hồi quy còn sót sau fix `BUG-803`) / Sprint 13 — follow-up 5B (2026-12-22) |
| Severity / trạng thái | **Medium** / **Open — PM triage: backlog Medium** (owner `sdlc-developer`, đích **follow-up 6/backlog**; QA phát hiện TR 8.11 §30 khi retest `BUG-803`; workaround `/apps/inventory` hoặc `/settings/apps/inventory/home`; không phải route menu; không chặn DoD vì Medium; ghi rõ REV-S13-011/TR 8.11/guide 3.5 §3D) |
| Reporter / owner-agent | `sdlc-qa` (`HANDOFF-S13-FOLLOWUP5B-QA` 0.1, retest `BUG-803` mở rộng `/settings/apps/inventory`); đề nghị `sdlc-developer` sửa `plugins/inventory/web/src/app/inventory-plugin-shell.component.ts` (default route replace + hydration) / Core route |
| AC / flow / mức | Liên quan `AC-S13-006-01`(b), `AC-S13-006-03`(b), `S-F87-02` (URL-first/hydrate replace, Back không kẹt); **Medium** — route không nằm trong menu (menu trỏ `/settings/apps/inventory/home`), workaround `/apps/inventory` hoặc `/settings/apps/inventory/home`; final URL có A đúng; tác động: history +2 (push), tải overview 2 lần, Back kẹt tại home khi truy cập trực tiếp settings-root |
| Cập nhật / input version | 2026-12-22 / [TR-S13-001 8.11 §30](../08_testing/01_TR-S13-001_inventory_acceptance.md) (`data/bug-809.json`) · DES-UI-S13-005 0.1 · CONF-S13-006 0.1 |
| depends_on / blocks / parent | parent: [FEAT-87](./FEAT-87_context_continuity_minimal_actions.md); liên quan [BUG-803](./BUG-803_legacy_apps_inventory_bare_entry_url_and_back_loop.md) (Verified — Done cho `/apps/inventory` bare/slash), `TASK-797` |

## 1. Hiện tượng (đo thật 1024×800, V4, tenant `qa-s22-demo`, context nhớ `QA4-W1`)

Thiết lập: V4 đăng nhập → `/settings/apps/inventory/home` chọn kho `QA4-W1` (memory `openerp.ctx.v1.inventory.<T1>.<V4>` = `{context:{warehouseCode:"QA4-W1"}}`) → rời module sang `/account/detail` → mở `/settings/apps/inventory` (hoặc `/settings/apps/inventory/`).

- **Memory A, `/settings/apps/inventory`:**
  - URL cuối: `/settings/apps/inventory/home?warehouse=QA4-W1` — chip/picker A đúng (`QA4-W1 - Kho QA4 W1 (NONE)`).
  - History: `replace /settings/apps/inventory` → **`push /settings/apps/inventory`** → `replace /settings/apps/inventory/home`; history length `4 → 6` (**+2**, thay vì +1, có 1 `push`).
  - Network: **2 request** `GET /api/v1/inventory/workspace/overview?warehouse_id=5adefac1-616e-446a-a1c1-b241165a9f0a` giống hệt nhau.
  - **Back kẹt:** bấm Back vẫn đứng tại `/settings/apps/inventory/home?warehouse=QA4-W1` (`hlen` 6, `inInventory:true`), không về `/account/detail`.
- **Trailing slash `/settings/apps/inventory/`:** kết quả y hệt (`replace /settings/apps/inventory/` → `push /settings/apps/inventory` → `replace /settings/apps/inventory/home`, `4 → 6`, 2 overview, Back kẹt home A).
- **Memory `ALL`:** `/settings/apps/inventory` → `replace + push`, tới `/settings/apps/inventory/home` không param, chip "Tất cả kho", `hlen` `3 → 5` (+2), 2 overview, Back kẹt home. `/settings/apps/inventory/` y hệt.
- **Không có memory (none):** `/settings/apps/inventory` → `replace + push`, tới `/settings/apps/inventory/home` không param, chip "Tất cả kho", `hlen` `2 → 4` (+2), 2 overview, Back kẹt home. `/settings/apps/inventory/` y hệt.
- **Đối chứng (control) đạt:** `/apps/inventory` bare, `/apps/inventory/`, `/apps/inventory/home` (đã fix `BUG-803`): URL cuối `/settings/apps/inventory/home?warehouse=QA4-W1` với A, history chỉ `replace` (0 push), 1 overview A, Back về `/account/detail`, 0 loop. 0 console/pageerror/bad response/failed request ở mọi ca `BUG-809`.

## 2. Kết quả mong đợi

- Mở `/settings/apps/inventory` (hoặc `/settings/apps/inventory/`) khi memory có A phải hydrate `?warehouse=QA4-W1` bằng **replace** (0 push, history +1), chỉ **1** request overview scoped A, Back trở về `/account/detail` — cùng hành vi `/apps/inventory/home`.
- Memory `ALL`/none: tới `/settings/apps/inventory/home` không param, chip "Tất cả kho", 1 replace, 1 overview, Back về `/account/detail`.
- Không tạo entry history `push` cho route rỗng/default và không remount gây tải overview lần 2.

## 3. Bước tái hiện & evidence

1. V4 đăng nhập → `/settings/apps/inventory/home` → chọn `QA4-W1` (xác nhận memory lưu A).
2. Sang `/account/detail` (hoặc trang trước bất kỳ), mở `/settings/apps/inventory`.
3. Quan sát URL/chip/network/history; bấm Back → vẫn ở `/settings/apps/inventory/home?warehouse=QA4-W1`.
4. Lặp lại với `/settings/apps/inventory/`, memory `ALL`, không memory; đối chứng `/apps/inventory` và `/apps/inventory/home`.

- Evidence: `08_testing/evidence/followup5b-2026-12-21/data/bug-809.json` (18 check: **8 Pass / 10 Fail**; fail: `settings_root_A.hydrate_replace_no_push_history_plus1`, `settings_root_A.single_overview_scoped_A`, `settings_root_A.back_returns_account_detail_no_loop`, `settings_root_ALL.no_param_chip_all_replace_single_overview_back`, `settings_root_none.home_no_param_chip_all_replace_single_overview_back` và 5 check tương ứng của `/settings/apps/inventory/`), ảnh `08_testing/evidence/followup5b-2026-12-21/f01-bug803-legacy-entry/1024x800/05-settings-apps-inventory-root-push-1024x800.png` (Hình 30-4 TR 8.11 §30).

## 4. Phân tích kỹ thuật gợi ý (QA đọc code, không sửa)

- `src/frontend/web/src/app/core/guards/legacy-module-redirect.guard.ts` hiện chỉ chuẩn hóa `/apps/inventory` bare/trailing slash → `/settings/apps/inventory/home`; đường dẫn chuẩn `/settings/apps/inventory` (và `/settings/apps/inventory/`) vẫn vào Core route rỗng của host.
- `plugins/inventory/web/src/app/inventory-plugin-shell.component.ts`: host route rỗng được shell chuyển sang `/home` qua `applyHostRoute`/`emitRoute` với `history: 'push'` (không nằm trong nhánh `defaultRedirectReplace` đã sửa cho `BUG-803`), sau đó hydrate `?warehouse=A` bằng replace → còn entry `push /settings/apps/inventory` trong history và remount gọi overview lần 2; entry bare/root khiến Back lặp lại redirect → push lại `/home`.
- Đề xuất: mở rộng xử lý default-segment/root cho mọi đường dẫn root của module (kể cả `/settings/apps/inventory` và trailing slash) bằng replace trước khi emit, tránh push khi chỉ là redirect mặc định, và đảm bảo hydration `?warehouse` giữ nguyên sau khi host nhận route; giữ `/apps/inventory` và `/apps/inventory/home` không hồi quy.

## 5. Lịch sử

| Phiên bản | Ngày | Người cập nhật | Trạng thái | Nội dung |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-22 | `sdlc-qa` | **Open** | QA retest follow-up 5B (TR 8.11 §30) phát hiện khi kiểm mở rộng `/settings/apps/inventory` + trailing slash: `replace + push`, history +2, 2 overview, Back kẹt home (A/ALL/none); control `/apps/inventory`, `/apps/inventory/`, `/apps/inventory/home` Pass; 10 Fail / 8 Pass, 0 console; đề nghị `sdlc-developer` sửa `inventory-plugin-shell.component.ts` / Core route |
