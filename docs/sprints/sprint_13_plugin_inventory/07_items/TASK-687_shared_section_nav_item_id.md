# [TASK-687] Shared section-nav: itemId + permission + bind [attr.id] (AC-31)

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint | TASK-687 / Sprint 13 — Core/shared (ý 3) |
| Severity / trạng thái | **High** / **Done — Verified (historical)** — PM reconciliation 2026-12-22 (xem ghi chú cuối file) |
| Reporter / owner-agent | `sdlc-developer` (dev work order 1) / `sdlc-developer` (write scope shared) |
| AC / dependency | `CONF-S13-002` 2.0 **AC-31** · `DES-UI-S13-001` 0.7 §15.3 · `TASK-686` |
| Input / baseline | `src/frontend/shared/components/section-nav/section-nav.component.{ts,html}` — `SectionNavItem` chưa có `itemId`/`permission`; 3 nhánh template chưa bind `[attr.id]` |

## 1. Nhiệm vụ
Thêm input/field tối thiểu `itemId` (và `permission` nếu đã có cấu trúc nhưng chưa dùng ở template) vào `SectionNavItem`, forward `[attr.id]="'inventory-menu-' + ..."` hoặc id do consumer truyền xuống đúng một phần tử native ở **cả 3 nhánh** (parent, child, fallback link). Không input tên `id`, không đổi class/style, không variant enum; default rỗng để không đổi caller khác.

## 2. Ràng buộc
Chỉ sửa 2 file component shared; build web/mobile PASS; i18n không đổi; QA selector `#inventory-menu-<screenKey>` phải định vị được cả 10 màn.

## 3. Điều kiện Done
QA DOM assert 10 id duy nhất, 0 ID trùng, F5/Back/Forward khớp tab strip; TR 4.8.

## PM reconciliation 2026-12-22 — Sprint 13 closure readiness

- **Trạng thái hiện hành:** Done — Verified (historical). Đã đối soát 2026-12-22: `SectionNavItem.itemId` + `itemDomId()` bind `[attr.id]` cả 3 nhánh template (`section-nav.component.html`); QA follow-up 4/5 sidebar/nav IDs Pass (TR 8.9/8.11).
