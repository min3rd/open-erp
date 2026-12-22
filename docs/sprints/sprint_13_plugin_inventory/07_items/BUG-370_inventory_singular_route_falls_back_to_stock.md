# [BUG-370] Deep-link `/warehouse` (số ít) âm thầm mở màn Tồn kho; QA cũ assert URL lỏng

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint | BUG-370 / Sprint 13 — rework 2 (2026-12-16) |
| Severity / trạng thái | **Medium** / **Verified — Done (historical)** — PM reconciliation 2026-12-22 (xem ghi chú cuối file) |
| Reporter / owner-agent | `sdlc-qa` (browser thật) + `sdlc-pm` / `sdlc-developer` + `sdlc-qa` |
| AC / dependency | AC-19 / `DES-UI-S13-001` bản mới · `TASK-665` |
| Input | `plugins/inventory/web/src/app/inventory-plugin-shell.component.ts`: `SCREEN_KEYS` gồm `warehouses`/`skus`/..., `DEFAULT_ROUTE='/stock'`, `screenFromUrl()` trả `stock` chosegment lạ; `scripts/qa/inventory-rework-browser.mjs` `hostUrl('warehouse')` + `waitUrl(u => u.includes('/apps/inventory/warehouse'))`; ảnh `evidence/diagnosis-2026-12-16/route-warehouse-direct-load-desktop.png`, `route-warehouse-after-tab-click-desktop.png`, `route-warehouse-after-f5-desktop.png` |

## 1. Hiện tượng

- Mở trực tiếp `/settings/apps/inventory/apps/inventory/warehouse`: thanh địa chỉ vẫn `/warehouse`, tab active là **Tồn kho**, tiêu đề **TỒN KHO**, bảng 9 cột SKU. Phải bấm tab "Danh mục kho" thì URL mới thành `/warehouses` và hiện đúng màn.
- Script QA cũ dùng `/warehouse` và assert `includes('/apps/inventory/warehouse')` — chuỗi này cũng khớp `/warehouses`, nên bước "route state Pass" không chứng minh deep-link đúng. Đây là một trong các lý do TR 3.1 không phản ánh trải nghiệm thực tế (không phải ảnh bị giả tạo — ảnh TR cũ thật, nhưng thiết bị đo route sai).

## 2. Yêu cầu sửa

- Chuẩn hóa route: chỉ dùng segment số nhiều; segment lạ chuyển hướng ổn định tới màn tương ứng hoặc hiển thị thông báo i18n thay vì âm thầm render `/stock`; cập nhật `DEFAULT_ROUTE` nếu cần.
- QA script mới (`TASK-665`) dùng route `/warehouses` và so sánh **đúng segment** (`pathname` tách '/' hoặc regex boundary), không `includes()` lỏng; kiểm thêm F5/Back/Forward ở deep-link.

## 3. Điều kiện Done

- Ảnh + log trong `TR-S13-001` bản mới chứng minh deep-link `/warehouses` mở đúng màn và F5 giữ nguyên; `/warehouse` có hành động rõ ràng (redirect/not-found i18n), không còn hành vi âm thầm nhầm màn.

## 4. Triển khai Developer (2026-12-16)

- Trạng thái: **In Review** — đã sửa code/build, chờ QA; KHÔNG tự đánh Pass/Done.
- Baseline: HEAD `f5bbe582` + working tree rework 2 (chưa commit). Input: `DES-UI-S13-001` 0.5, `.tmp/s13-ui-diagnosis-metrics.json`.
- File đã sửa: `inventory-plugin-shell.component.ts`: giữ `SCREEN_KEYS` số nhiều, thêm `ROUTE_ALIASES` + `canonicalSegment()`; segment số ít (vd `/warehouse`) được redirect ổn định tới segment số nhiều thay vì âm thầm render `/stock`.
- Kiểm chứng đã chạy: `npm run inventory:ui:build` EXIT 0 (log `.tmp/s13-rework2-build.log`); static self-check 0 native control / 0 inline template / 0 `fetch(` / 0 emoji / 0 `unknown-` / 0 raw FEFO-FIFO label (log `.tmp/s13-rework2-static-check.log`).
- Chưa chạy: QA Dual-Mode browser, sticky đo thật, ảnh nghiệm thu — thuộc `TASK-665` / `sdlc-qa`.
- Ghi chú: Không đổi route config (`plugin-main.ts`), KHÔNG đụng `scripts/qa/**` (diagnosis script giữ ảnh baseline sai route có chủ đích); QA script mới phải so sánh đúng segment.

## PM reconciliation 2026-12-22 — Sprint 13 closure readiness

- **Trạng thái hiện hành:** Verified — Done (historical). `REV-S13-004` 1.0 PASS phạm vi P0 ghi `BUG-365..376`/`REFACTOR-13` Verified/Done; `TR-S13-001` 4.4 Pass 198/198; route số nhiều giữ nguyên qua Rework 4/5.
