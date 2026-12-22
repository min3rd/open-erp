# [REFACTOR-13] Chuẩn hóa chuỗi chiều cao data view inventory theo pattern sprint đối chứng

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint | REFACTOR-13 / Sprint 13 — rework 2 (2026-12-16) |
| Severity / trạng thái | **High** / **Verified — Done (historical)** — PM reconciliation 2026-12-22 (xem ghi chú cuối file) |
| Owner / reviewer | `sdlc-developer` / `sdlc-architect` (DES-UI bản mới) + QA |
| AC / dependency | AC-18, AC-19, AC-20 / blocks `BUG-365`, `BUG-366`, `BUG-367` |
| Input | Khảo sát code `plugins/inventory/web/src/app/screens/inventory-list-screen.component.html:5-35` (host `app-inventory-data-view` thiếu `flex min-h-0 flex-1 flex-col`), `.../components/inventory-data-view.component.html:1` (`h-full`), `...component.ts:47-66` (không có host style); đối chứng `plugins/catalog/web/src/app/features/catalog/catalog-admin.component.html:1,82`; chẩn đoán browser `.tmp/s13-ui-diagnosis-metrics.json` |

## 1. Mục tiêu

Sửa dây chuyền chiều cao `host → shell → router outlet → screen host → data view → table scroll → footer` để data view chiếm đúng vùng nội dung host, vùng bảng tự co giãn và là **vùng cuộn duy nhất** của plugin; trên mobile không để `MAIN.overflow-y-auto` của host cuộn thay làm header/footer trôi đi.

## 2. Phạm vi

- `plugins/inventory/web/src/app/screens/inventory-list-screen.component.html/.ts` (host class), `components/inventory-data-view.component.html/.ts` (host class/`h-full`/flex), `plugins/inventory/web/src/styles.css` (sticky/overflow; bỏ rule `tfoot` vô dụng vì shared `app-table` không render `tfoot`).
- Không đụng `src/frontend/shared/**`; không cài thư viện; không viết `.spec.ts`; giữ toàn bộ stable ID hiện có.

## 3. Tiêu chí hoàn thành

- DES-UI cập nhật (version mới, ghi bên trước code) mô tả rõ chuỗi flex/height, vùng scroll, behavior mobile và tiêu chí đo.
- Desktop `1440×1000`: bảng + footer phủ vùng nội dung; resize viewport vùng bảng đổi chiều cao.
- Mobile `390×844`: header/footer dính khi cuộn chính vùng bảng; tab strip không cắt mù; sidebar thu gọn; `overflow` trang = 0.
- QA xác nhận bằng ảnh/thước đo trong `TR-S13-001` bản mới; PM đối soát tại `REV-S13-003`.

## 4. Triển khai Developer (2026-12-16)

- Trạng thái: **In Review** — đã sửa code/build, chờ QA; KHÔNG tự đánh Pass/Done.
- Baseline: HEAD `f5bbe582` + working tree rework 2 (chưa commit). Input: `DES-UI-S13-001` 0.5, `.tmp/s13-ui-diagnosis-metrics.json`.
- File đã sửa: Chuỗi flex hoàn chỉnh: `app-inventory-data-view` có class `flex min-h-0 flex-1 flex-col` ở element và host metadata; inner root `min-h-0 flex-1`; `.inventory-table-scroll` một vùng cuộn, `thead th sticky`, footer div ngoài vùng cuộn; bỏ rule `tfoot` vô dụng.
- Kiểm chứng đã chạy: `npm run inventory:ui:build` EXIT 0 (log `.tmp/s13-rework2-build.log`); static self-check 0 native control / 0 inline template / 0 `fetch(` / 0 emoji / 0 `unknown-` / 0 raw FEFO-FIFO label (log `.tmp/s13-rework2-static-check.log`).
- Chưa chạy: QA Dual-Mode browser, sticky đo thật, ảnh nghiệm thu — thuộc `TASK-665` / `sdlc-qa`.
- Ghi chú: Build `npm run inventory:ui:build` EXIT 0; resize/sticky đo bằng cuộn thật chờ QA (TASK-665). Không đụng shared, không `.spec.ts`.

## PM reconciliation 2026-12-22 — Sprint 13 closure readiness

- **Trạng thái hiện hành:** Verified — Done (historical). `REV-S13-004` 1.0 PASS phạm vi P0 ghi `BUG-365..376`/`REFACTOR-13` Verified/Done; `TR-S13-001` 4.4 Pass 198/198; shared layout sau đó tiếp tục chuẩn hóa bởi follow-up 4 (TR 8.9).
