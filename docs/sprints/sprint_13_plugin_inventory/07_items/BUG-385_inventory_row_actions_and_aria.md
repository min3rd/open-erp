# [BUG-385] Nhất quán hành động dòng: click = chi tiết, tác vụ phụ vào context menu, aria-label

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint | BUG-385 / Sprint 13 — scope 2026-12-16 (ý 4) |
| Severity / trạng thái | **Medium** / **Verified — Done (historical)** — PM reconciliation 2026-12-22 (xem ghi chú cuối file) |
| Reporter / owner-agent | Yêu cầu trực tiếp người dùng 2026-12-16 / `sdlc-developer` |
| AC / dependency | `CONF-S13-002` 2.0 **AC-32** · `DES-UI-S13-001` 0.7 · block TASK-679 |
| Input / baseline | HEAD `453e9017`; `inventory-data-view.component.html:205,229-265`; `inventory-screen-configs.ts:118-123`; `sharp-button.component.ts:12-24` |

## 1. Vấn đề
Nút action có cái có nhãn ("Xem chi tiết"), cái chỉ icon không `aria-label`; click dòng chưa mở chi tiết; ba mục context menu `create_issue/hold_lot/print_label` ở trạng thái disabled nhưng vẫn hiện.

## 2. Kỳ vọng
- Click vào record mở drawer chi tiết; bỏ nhãn "Xem chi tiết" cột action; edit + tác vụ phụ chỉ qua context menu/3 chấm; nút tạo chính vẫn có label.
- Mọi nút icon-only có `[attr.aria-label]` qua i18n; giữ mọi ID ổn định hiện có cho QA.
- Ẩn hẳn 3 mục disable (không implement nghiệp vụ mới trong đợt này); fallback bàn phím/shared table → backlog TASK-682.

## 3. Điều kiện Done
QA retest FL-01/02/08 context menu + click dòng both mode trong TR 4.8; 0 emoji/raw key, 0 console.error/overflow.

## 5. Triển khai Developer (2026-12-16) — In Review
- Thay đổi: `inventory-data-view.component.html` — `<tr>` có `(click)="onRowClick(row)"`; bỏ `<span>` nhãn "Xem chi tiết" khỏi nút view-detail; 3 nút icon-only action + reset/refresh bind `[ariaLabel]` i18n; `.ts` thêm `onRowClick()` (emit `view_detail`) và `onRowAction()` (stopPropagation rồi emit action đúng) để click nút không kéo mở drawer.
- `inventory-screen-configs.ts` — bỏ hẳn 3 item `create_issue/hold_lot/print_label` khỏi `stockContext` (điểm duy nhất cấp `contextMenuResolver`); không implement nghiệp vụ mới. Các ID `view-detail`, `edit`, `filter-value`, `columns`, `view-card` giữ nguyên.
- Shared `app-sharp-button.ariaLabel` (TASK-684) dùng thật, không dùng fallback host.
- Kiểm chứng: Playwright self-check: action column không có text "Xem chi tiết"; click dòng mở `#inventory-stock-drawer-panel`; 152 nút icon-only đều có aria-label dịch; 3 ID context menu vắng mặt; F5 giữ URL/drawer; 0 console.error. Ảnh `.tmp/dev-selfcheck-ac32-row-drawer.png`, `.tmp/dev-selfcheck-ac32-context-menu.png`.
- Blocker ngoài scope: thử nghiệm trên bundle cũ (`view-detail` cũ) cũng cho thấy Back làm URL mất `drawer=` nhưng drawer vẫn mở → lỗi đồng bộ host Core ↔ web component có sẵn, không do thay đổi này; cần item riêng. Keyboard fallback → TASK-682.
- Trạng thái: **In Review**, chờ QA TR 4.8; không tự đánh Done/Pass.

## PM reconciliation 2026-12-22 — Sprint 13 closure readiness

- **Trạng thái hiện hành:** Verified — Done (historical). Đã đối soát 2026-12-22: data view hiện hành click dòng mở chi tiết (`onRowClick`), tác vụ phụ qua context menu, nút icon dùng `ariaLabel` shared (`sharp-button`); QA Rework 4 AC-17 + follow-up 4/5 context menu/drawer Pass (TR 7.0/8.9/8.11).
