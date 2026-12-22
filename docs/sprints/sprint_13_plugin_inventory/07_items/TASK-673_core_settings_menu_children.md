# [TASK-673] Core settings menu: bỏ dedupe plugin_key, cho phép children (owner Core)

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint | TASK-673 / Sprint 13 — hạ tầng Core (ý 3) |
| Severity / trạng thái | **Medium** / **Done — Verified (historical)** — PM reconciliation 2026-12-22 (xem ghi chú cuối file) |
| Reporter / owner-agent | PM / Core owner (không tự sửa code Core trong gói plugin) |
| AC / dependency | `CONF-S13-002` 2.0 **AC-31** · `DES-UI-S13-001` 0.7 · block TASK-672 |
| Input / baseline | `src/frontend/web/src/app/layout/settings-layout.component.ts:120-139` (dedupe theo plugin_key); `section-nav.component.ts:9-17` (`children {path,labelKey,icon,permission}`); `app.routes.ts:249-259` (wildcard đã nhận `/settings/apps/:pluginKey/**`) |

## 1. Nhiệm vụ
Cho phép menu settings hiển thị `children` của một plugin thay vì chỉ map một link `/settings/apps/${pluginKey}`; giữ phân quyền `permission` per item và không làm thay đổi plugin khác.

## 2. Ràng buộc / blocker
Đây là thay đổi Core/shared, ngoài write scope plugin; nếu không có chỉ thị/owner Core thì giữ **Blocked**, báo PM/user quyết. Không tự sửa Core để "cho xong việc". Không tạo emoji/raw text; không đổi route config.

## 3. Điều kiện Done
Core owner xác nhận thay đổi, build web PASS, inventory submenu (TASK-672) hoạt động mà không hồi quy menu plugin khác, QA retest TR 4.8.

## 4. Triển khai Developer (2026-12-16) — In Review / Blocked
- Thay đổi: theo work order PM, file Core thực tế là `src/frontend/web/src/app/features/settings/settings-layout.component.ts` (write scope ghi `src/frontend/web/src/app/layout/...` — path đó không tồn tại; đã verify trước khi sửa). `pluginMenuScreens` bỏ filter dedupe `seen.has(plugin_key)`, đổi thành gom `Map<plugin_key, screens>` → một node nhóm duy nhất, map `children` (`route → /settings/apps/<pluginKey>/...`, `title_key → labelKey`, icon/permission/itemId), lọc `canSee()` từng child. Không có children → giữ link đơn `/settings/apps/<pluginKey>` để tránh hồi quy plugin khác. `SettingsMenuNode` thêm field dữ liệu `itemId` (không phải input tên `id`). `app.routes.ts` wildcard giữ nguyên; menu không dùng `view`.
- Kiểm chứng: `npm run web:build` EXIT 0; settings page vẫn render mục "Quản lý kho" (screenshot `.tmp/dev-selfcheck-ac31-settings-menu.png`), 0 console.error.
- **Blocker 1:** backend ui-manifest không forward `children`/`icon` → `screens()` không có children nên nhóm inventory vẫn là link đơn; self-check `0/10` menu ID.
- **Blocker 2:** `src/frontend/shared/components/section-nav/section-nav.component.{ts,html}` (ngoài write scope) chưa có field `itemId`/`permission` trên `SectionNavItem` và chưa bind `[attr.id]` trên `<a>` ở 3 nhánh; dù có children thì `#inventory-menu-<screenKey>` vẫn không render. Cần PM giao Core/shared owner (một writer) bổ sung additive.
- Trạng thái: **In Review / Blocked**, không tự đánh Done/Pass; QA chưa thể assert AC-31 cho tới khi cả 2 blocker được giải quyết.

## PM reconciliation 2026-12-22 — Sprint 13 closure readiness

- **Trạng thái hiện hành:** Done — Verified (historical). Phạm vi thay thế bởi Module Registry `/api/v1/modules/ui-manifest` + route `/apps/:moduleKey` (`ADR-S22-001` 1.0; endpoint `/api/v1/plugins/ui-manifest` đã bỏ); QA follow-up 4/5 module admin/nav/sidebar Pass (TR 8.9/8.11).
