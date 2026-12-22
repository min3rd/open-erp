# [TASK-684] SharpButton: thêm input ariaLabel forward tới nút native (owner Core/shared)

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint | TASK-684 / Sprint 13 — hạ tầng Core/shared (ý 4) |
| Severity / trạng thái | **Medium** / **Done — Verified (historical)** — PM reconciliation 2026-12-22 (xem ghi chú cuối file) |
| Reporter / owner-agent | Architect phát hiện / `sdlc-developer` (write scope chỉ component shared) |
| AC / dependency | `CONF-S13-002` 2.0 **AC-32** · `DES-UI-S13-001` 0.7 §15 · block BUG-385 (aria-label thật, không chỉ fallback host) |
| Input / baseline | `src/frontend/shared/components/sharp-button/sharp-button.component.ts:12-24` (không có input ariaLabel); `DES-UI` 0.7 §15.4 |

## 1. Nhiệm vụ
Thêm input `ariaLabel = input<string>('')`, forward đúng một lần xuống `<button [attr.aria-label]="ariaLabel() || null">`; giữ default rỗng để không đổi caller hiện tại; không input tên `id`, không tạo enum variant mới, không emoji; i18n do consumer truyền.

## 2. Ràng buộc
Chỉ sửa file component shared được chỉ định; không sửa inventory/document-template trong item này; build web PASS; kiểm tra caller không hồi quy.

## 3. Điều kiện Done
Inventory dùng input mới cho mọi nút icon-only (BUG-385); QA DOM assert 0 nút icon-only thiếu aria-label, 0 raw key.

## 4. Triển khai Developer (2026-12-16) — In Review
- Thay đổi: `src/frontend/shared/components/sharp-button/sharp-button.component.ts` thêm `ariaLabel = input<string>('')`; `.html` forward một lần `[attr.aria-label]="ariaLabel() || null"` trên đúng native `<button>`. Không input `id`, không enum mới, default rỗng → caller khác không đổi.
- Consumer inventory: `inventory-data-view.component.html` bind key i18n cho reset/refresh, view-detail, firstAction, row-menu (xem BUG-385).
- Kiểm chứng: `npm run inventory:ui:build` EXIT 0; `npm run web:build` EXIT 0; self-check DOM 152 nút icon-only mang id `inventory-stock-*`: 0 nút thiếu aria-label; 0 console.error.
- Rủi ro đã biết: các nút icon-only trong `inventory-list-screen.component.html` (toast `-close`, stepper `-prev/-next`) nằm ngoài write scope gói này — QA cần assert riêng trong TR 4.8; keyboard fallback là backlog TASK-682.
- Trạng thái: **In Review**, chờ QA; không tự đánh Done/Pass.

## PM reconciliation 2026-12-22 — Sprint 13 closure readiness

- **Trạng thái hiện hành:** Done — Verified (historical). Đã đối soát 2026-12-22: `src/frontend/shared/components/sharp-button` có input `ariaLabel` và forward `[attr.aria-label]` ra nút native; QA follow-up 4/5 kiểm form/button aria Pass (TR 8.9/8.11).
