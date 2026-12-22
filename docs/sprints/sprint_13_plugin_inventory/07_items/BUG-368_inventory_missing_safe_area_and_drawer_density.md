# [BUG-368] Inventory thiếu safe-area và drawer thừa khoảng trắng so với chuẩn high-density

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint | BUG-368 / Sprint 13 — rework 2 (2026-12-16) |
| Severity / trạng thái | **Medium** / **Verified — Done (historical)** — PM reconciliation 2026-12-22 (xem ghi chú cuối file) |
| Reporter / owner-agent | `sdlc-pm` / `sdlc-developer` |
| AC / dependency | AC-18, AC-20 / `DES-UI-S13-001` bản mới |
| Input | `.tmp/s13-ui-diagnosis-metrics.json`: `safeArea.bottomBarPaddingBottom=0px` tại footer plugin và thanh điều hướng; `plugins/inventory/web/src/styles.css:1-55` không có `env(safe-area-inset-*)`; `plugins/inventory/web/src/plugin-index.html:7` thiếu `viewport-fit=cover`; `src/frontend/shared/components/drawer/drawer.component.html:53,58` dùng `p-4`/`px-4 py-2.5`; đối chứng `plugins/office-webapp/web/src/styles.css:3619,3759,4365-4366,4482` |

## 1. Yêu cầu sửa

- Thêm `viewport-fit=cover` vào `plugin-index.html` (nếu không xung đột host) và `env(safe-area-inset-bottom, 0px)` cho footer/bottom bar/drawer footer của plugin, scope trong `.inventory-embed`, không đụng Core chrome.
- Drawer inventory (detail, form, audit) dùng class/layout-density để nội dung `space-y-1.5`, padding `p-2` thay vì `p-4` của shared mặc định; footer drawer chỉ layout `flex items-center gap-2`, không thêm nền/viền lồng nhau (NGHIÊM CẤM #26).
- Giữ zIndex 50/60 xếp chồng, ID ổn định, không Modal.

## 2. Điều kiện Done

- QA đo `paddingBottom` tại footer/drawer trên mobile emulation và ghi vào `TR-S13-001` bản mới cùng ảnh; 0 lỗi i18n/ID phát sinh.

## 4. Triển khai Developer (2026-12-16)

- Trạng thái: **In Review** — đã sửa code/build, chờ QA; KHÔNG tự đánh Pass/Done.
- Baseline: HEAD `f5bbe582` + working tree rework 2 (chưa commit). Input: `DES-UI-S13-001` 0.5, `.tmp/s13-ui-diagnosis-metrics.json`.
- File đã sửa: `plugin-index.html` thêm `viewport-fit=cover`; `styles.css` thêm `env(safe-area-inset-bottom, 0px)` cho footer và vỏ `app-drawer`; `inventory-list-screen.component.html` + `inventory-audit-drawer.component.html` bọc nội dung projection `p-2 space-y-1.5`, `[drawer-footer]` giữ layout-only, zIndex 50/60.
- Kiểm chứng đã chạy: `npm run inventory:ui:build` EXIT 0 (log `.tmp/s13-rework2-build.log`); static self-check 0 native control / 0 inline template / 0 `fetch(` / 0 emoji / 0 `unknown-` / 0 raw FEFO-FIFO label (log `.tmp/s13-rework2-static-check.log`).
- Chưa chạy: QA Dual-Mode browser, sticky đo thật, ảnh nghiệm thu — thuộc `TASK-665` / `sdlc-qa`.
- Ghi chú: Shared `app-drawer` vẫn có `p-4` nội bộ (không sửa shared) → dependency C1 cho Core/shared owner; `viewport-fit=cover` khi nhúng Core cũng là C1.

## PM reconciliation 2026-12-22 — Sprint 13 closure readiness

- **Trạng thái hiện hành:** Verified — Done (historical). `REV-S13-004` 1.0 PASS phạm vi P0 ghi `BUG-365..376`/`REFACTOR-13` Verified/Done; `TR-S13-001` 4.4 Pass 198/198; UI sau đó được tái chuẩn hóa bởi Rework 4/5.
