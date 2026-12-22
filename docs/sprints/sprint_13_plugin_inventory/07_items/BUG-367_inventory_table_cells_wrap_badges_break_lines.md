# [BUG-367] Ô bảng và badge inventory gập dòng dù có width cố định

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint | BUG-367 / Sprint 13 — rework 2 (2026-12-16) |
| Severity / trạng thái | **High** / **Verified — Done (historical)** — PM reconciliation 2026-12-22 (xem ghi chú cuối file) |
| Reporter / owner-agent | `sdlc-pm` (ảnh browser thật + đối chiếu code) / `sdlc-developer` |
| AC / dependency | AC-18, AC-19 / `DES-UI-S13-001` bản mới · `REFACTOR-13` |
| Input | Ảnh `evidence/diagnosis-2026-12-16/inventory-stock-mobile.png`; TR cũ `evidence/rework-2026-12-15/FL-01-step-01-mo-danh-muc-kho-desktop.png` (badge "ĐANG HOẠT ĐỘNG" gập 2 dòng); khảo sát code `plugins/inventory/web/src/app/components/inventory-data-view.component.html:150`, `plugins/inventory/web/src/app/core/inventory-screen-configs.ts:126-131,149-154,174-183,207-213`; đối chứng `plugins/catalog/web/src/app/features/catalog/catalog-admin.component.html:262,269-271` |

## 1. Hiện tượng và nguyên nhân code

- Mobile `390×844`: bảng rộng `679px` bị ép, ô `KHO-CT`/`Sản phẩm theo lô & hạn dùng`/trạng thái gập 2–3 dòng; desktop badge trạng thái cũng gập ("ĐANG HOẠT / ĐỘNG").
- `inventory-data-view.component.html:150` dùng `<td class="px-2 py-1 text-xs text-ink">` — **thiếu `whitespace-nowrap`/`truncate`** trong khi `inventory-screen-configs.ts` gán width cố định `7rem/9rem/10rem`; header shared ở `table.component.ts:33` đã có `whitespace-nowrap` nên chỉ phần thân gập.
- Catalog đối chứng dùng `whitespace-nowrap` cho ô mã/ngày/trạng thái (`catalog-admin.component.html:262,269-271`).

## 2. Yêu cầu sửa

- Ô dữ liệu (mã, tên, kho, số lượng, trạng thái, ngày): `whitespace-nowrap`, `truncate`/`text-ellipsis`, tooltip i18n khi nội dung bị cắt; badge một dòng.
- Mobile: khai báo `min-width` tối thiểu cho tập cột quan trọng và cho phép horizontal scroll **trong vùng bảng**, không ép gập chữ để vừa khung; ưu tiên ẩn cột qua bộ chọn cột thay vì wrap.
- Giữ stable ID của `td`/badge (`...-cell-<col>-<key>`, `...-badge-<col>-<key>`).

## 3. Điều kiện Done

- Ảnh Desktop + Mobile sau sửa: không còn ô/badge gập dòng; bảng cuộn ngang trong vùng riêng; QA đo chiều cao dòng trước/sau và nhúng ảnh đối chứng vào `TR-S13-001` bản mới.

## 4. Triển khai Developer (2026-12-16)

- Trạng thái: **In Review** — đã sửa code/build, chờ QA; KHÔNG tự đánh Pass/Done.
- Baseline: HEAD `f5bbe582` + working tree rework 2 (chưa commit). Input: `DES-UI-S13-001` 0.5, `.tmp/s13-ui-diagnosis-metrics.json`.
- File đã sửa: `plugins/inventory/web/src/app/components/inventory-data-view.component.html`: `<td>` thêm `whitespace-nowrap truncate overflow-hidden text-ellipsis` + `[attr.title]="cellText(row, column)"`; `app-badge` thêm `inline-flex whitespace-nowrap`; giữ ID `-cell-<col>-<key>`/`-badge-<col>-<key>`. `styles.css`: th 12px, td text sans-serif (giữ mono cho code/number).
- Kiểm chứng đã chạy: `npm run inventory:ui:build` EXIT 0 (log `.tmp/s13-rework2-build.log`); static self-check 0 native control / 0 inline template / 0 `fetch(` / 0 emoji / 0 `unknown-` / 0 raw FEFO-FIFO label (log `.tmp/s13-rework2-static-check.log`).
- Chưa chạy: QA Dual-Mode browser, sticky đo thật, ảnh nghiệm thu — thuộc `TASK-665` / `sdlc-qa`.
- Ghi chú: Giữ nguyên row 28–34px theo high-density (không copy 48px của S07) — giải thích trong TR bởi QA.

## PM reconciliation 2026-12-22 — Sprint 13 closure readiness

- **Trạng thái hiện hành:** Verified — Done (historical). `REV-S13-004` 1.0 PASS phạm vi P0 ghi `BUG-365..376`/`REFACTOR-13` Verified/Done; `TR-S13-001` 4.4 Pass 198/198; UI sau đó được tái chuẩn hóa bởi Rework 4/5.
