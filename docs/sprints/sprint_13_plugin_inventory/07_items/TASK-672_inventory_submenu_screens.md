# [TASK-672] Đăng ký 10 màn inventory thành submenu dưới "Quản lý kho"

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint | TASK-672 / Sprint 13 — scope 2026-12-16 (ý 3) |
| Severity / trạng thái | **Medium** / **Done — Verified (historical)** — PM reconciliation 2026-12-22 (xem ghi chú cuối file) |
| Reporter / owner-agent | Yêu cầu trực tiếp người dùng 2026-12-16 / `sdlc-developer` |
| AC / dependency | `CONF-S13-002` 2.0 **AC-31** · `TASK-673` (Core menu children) · block TASK-679 |
| Input / baseline | `plugins/inventory/plugin.json:124-146` (mới 2 screen); `inventory-plugin-shell.component.ts:15-51,178-186,205-221` (10 SCREEN_KEYS/tab strip); `settings-layout.component.ts:120-139`; `app.routes.ts:249-259` |

## 1. Nhiệm vụ
Khai báo đủ 10 screen trong `ui_manifest`/`plugin.json` với `labelKey`, `path`, `icon`, `permission` đúng chuẩn `SectionNavItem.children`, dùng chung một danh sách 10 key với tab strip trong shell. Giữ tab strip để deep-link/F5/Back ổn định; ghi rõ tradeoff hai lớp điều hướng vào DES; không đưa `view` query param lên menu.

## 2. Ràng buộc
Không sửa Core trong item này (TASK-673 riêng); không route mới ngoài wildcard đã có; 100% i18n; stable `#id` cho menu item; 0 emoji.

## 3. Điều kiện Done
QA xác nhận submenu mở đúng 10 màn, tab strip vẫn khớp URL, F5/Back/Forward không mất trạng thái, mobile hitbox >=40px.

## 4. Triển khai Developer (2026-12-16) — In Review / Blocked
- Thay đổi: `plugins/inventory/plugin.json` `ui_manifest.screens[0]` bổ sung additive `itemId: inventory-menu-root` và `children[]` gồm đúng 10 màn theo `SCREEN_KEYS` (warehouses, skus, stock, receipts, issues, transfers, stocktakes, stock-card, reports, period-locks), mỗi mục `{route,title_key,icon,permission,itemId,order}`; entry mount `/apps/inventory/m` giữ nguyên, không thêm route config, không `view` query param.
- Core dictionary: bổ sung 10 key `PLUGIN_INVENTORY_MENU_<SCREEN>` vào cả 13 locale web + 13 mobile (`src/frontend/*/public/i18n/*.json`); vi/en theo DES §15.3.3, 11 locale còn lại dùng giá trị en làm fallback. Shell/tab strip giữ nguyên (không cần sửa).
- Kiểm chứng JSON: `plugin.json` parse OK, 10 children, id đầu `inventory-menu-warehouses`; 26 file dictionary parse OK, mỗi file đủ 10 key. `npm run web:build` EXIT 0, `npm run inventory:ui:build` EXIT 0.
- **Blocker (không tự sửa ngoài scope):** API `/api/v1/plugins/ui-manifest` trả về 2 screen inventory và **không có trường `children`** (`PluginResponses.UiScreen`/`PluginUiManifestService` trong backend Java — ngoài write scope). Hệ quả: Core settings chưa có dữ liệu để render submenu; self-check found `0/10` `#inventory-menu-<screenKey>`. Thêm `children` vào plugin.json là additive nhưng chưa có hiệu lực runtime cho đến khi backend forward field. Cần PM giao item backend/Architect cập nhật contract.
- Trạng thái: **In Review / Blocked**, chờ backend pass-through + QA TR 4.8; không tự đánh Done/Pass.

## PM reconciliation 2026-12-22 — Sprint 13 closure readiness

- **Trạng thái hiện hành:** Done — Verified (historical). Phạm vi thay thế bởi kiến trúc Module Registry `/apps/:moduleKey` + module host (`ADR-S22-001` 1.0); inventory có nav 14 màn trong module, QA follow-up 2/4/5 kiểm nav/rail/sidebar/14 màn Pass (TR 8.5/8.9/8.11).
