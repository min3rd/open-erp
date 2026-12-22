# [BUG-371] Mobile: nút thu gọn menu và nhãn filter dưới 40px, không có `id` ổn định

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint | BUG-371 / Sprint 13 — rework 2 (2026-12-16) |
| Severity / trạng thái | **Medium** / **Verified — Done (historical)** — PM reconciliation 2026-12-22 (xem ghi chú cuối file) |
| Reporter / owner-agent | `sdlc-qa` (chẩn đoán browser) / `sdlc-developer` (phần plugin) + Core/shared owner (phần host, carry-over C1) |
| AC / dependency | AC-18, AC-19 / `DES-UI-S13-001` bản mới |
| Input | `D:/Projects/open-erp/.tmp/s13-ui-diagnosis-metrics.json`: mobile `under40Count=3` trên màn `/warehouses` — nút "Thu gọn menu" `28×28` không id, 2 nhãn "Tìm kiếm"/"Trạng thái" cao `15px` không id; carry-over C1 trong reading guide §6 |

## 1. Yêu cầu

- Phần thuộc plugin (nhãn filter/control): gắn `id` ổn định (`inventory-<screen>-filter-*-label` theo Mục 8) và đảm bảo vùng nhấn `>=40px` trên mobile mà không làm phình control desktop.
- Phần "Thu gọn menu" thuộc Core host: ghi rõ là carry-over C1 (ngoài scope plugin), không tự sửa Core trong gói này; PM giữ owner/đích backlog.

## 2. Điều kiện Done

- QA đo lại của plugin: mọi phần tử tương tác của luồng AC có `#id` và mobile `>=40px`; phần Core ghi rõ còn mở/carry-over, không tính Done cho inventory.

## 4. Triển khai Developer (2026-12-16)

- Trạng thái: **In Review** — đã sửa code/build, chờ QA; KHÔNG tự đánh Pass/Done.
- Baseline: HEAD `f5bbe582` + working tree rework 2 (chưa commit). Input: `DES-UI-S13-001` 0.5, `.tmp/s13-ui-diagnosis-metrics.json`.
- File đã sửa: `inventory-data-view.component.html`: wrapper filter nhận `[id]="hostId() + '-filter-' + filter.key + '-label'"`; mọi control plugin-owned giữ `inputId`/`buttonId` ổn định; `styles.css` mobile `min-height: 2.5rem` + font 12px.
- Kiểm chứng đã chạy: `npm run inventory:ui:build` EXIT 0 (log `.tmp/s13-rework2-build.log`); static self-check 0 native control / 0 inline template / 0 `fetch(` / 0 emoji / 0 `unknown-` / 0 raw FEFO-FIFO label (log `.tmp/s13-rework2-static-check.log`).
- Chưa chạy: QA Dual-Mode browser, sticky đo thật, ảnh nghiệm thu — thuộc `TASK-665` / `sdlc-qa`.
- Ghi chú: Nút "Thu gọn menu" 28×28 và 2 `<label>` nội bộ của shared control là C1/Core-owned, không tự sửa; PM giữ owner/đích backlog.

## PM reconciliation 2026-12-22 — Sprint 13 closure readiness

- **Trạng thái hiện hành:** Verified — Done (historical). `REV-S13-004` 1.0 PASS phạm vi P0 ghi `BUG-365..376`/`REFACTOR-13` Verified/Done; `TR-S13-001` 4.4 Pass 198/198; UI sau đó được tái chuẩn hóa bởi Rework 4/5.
