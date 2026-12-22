# [BUG-384] Footer bảng inventory lệch chuẩn app-pagination và lặp tổng bản ghi

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint | BUG-384 / Sprint 13 — scope 2026-12-16 (ý 1) |
| Severity / trạng thái | **Medium** / **Verified — Done (historical)** — PM reconciliation 2026-12-22 (xem ghi chú cuối file) |
| Reporter / owner-agent | Yêu cầu trực tiếp người dùng 2026-12-16 / `sdlc-developer` (phần inventory) |
| AC / dependency | `CONF-S13-002` 2.0 **AC-29** · `DES-UI-S13-001` 0.7 · `TASK-671` (shared pagination) · block TASK-679 |
| Input / baseline | HEAD `453e9017` + working tree hiện tại; `inventory-data-view.component.html:274-292`; `pagination.component.html:1-4`; script QA `inventory-rework-browser.mjs:553,584,619,1462` |

## 1. Vấn đề
Inventory tự bọc footer bằng `bg-surface + border-t` và tự render tổng bản ghi trong span `#...total` trong khi `app-pagination` cũng render cùng key → 2 lớp nền/viền và tổng bản ghi lặp; lệch canonical `border border-t-0 border-default bg-surface-muted px-2 py-1.5 text-[11px]`.

## 2. Kỳ vọng
- Dùng `app-pagination` canonical; xóa wrapper tự dựng và span tự render trong inventory; shared nhận input `totalId`/`showTotal` (TASK-671, owner Core/shared).
- Giữ nguyên mọi selector QA hiện có; 0 thay đổi màu ngoài token; không đụng document-template (backlog TASK-680).
- Desktop 1440×1000 + Mobile 390×844, footer dính dưới, 0 overflow/console.error.

## 3. Điều kiện Done
QA retest trong TR canonical bản 4.8 kèm ảnh before/after cùng viewport, static check sạch; PM đối soát.

## 4. Triển khai Developer (2026-12-16) — In Review
- Thay đổi: `plugins/inventory/web/src/app/components/inventory-data-view.component.html` — bỏ `border-t border-default bg-surface px-2 py-1 text-xs text-muted` khỏi wrapper `#...-footer` (giữ layout trong suốt `flex shrink-0 flex-wrap items-center`), xóa span tổng tự render, truyền `[totalId]="hostId()+'-total'"` và `[showTotal]="true"` cho `app-pagination`. `.ts` không đổi cho bug này (phần `afterRenderEffect` gắn id label giữ nguyên).
- Selector QA giữ nguyên: `#inventory-<prefix>-total`, `-pagination`, `-pagination-{size,prev,label,next}`, `-footer`; 4 dòng script QA không sửa.
- Kiểm chứng: `npm run inventory:ui:build` EXIT 0; static-check EXIT 0 (parity, 0 emoji, 0 pattern cấm); Playwright desktop 1440×1000 trên 10/10 màn: đúng 1 tổng, text khớp, footer không còn `border-t`/`bg-surface`, root pagination canonical, 0 console.error. Ảnh: `.tmp/dev-selfcheck-ac29-stock-footer.png`.
- Lưu ý môi trường: backend chạy jar đóng gói `.tmp/s13-onprem-minimal/...quarkus-run.jar` phục vụ bundle cũ; self-check dùng request interception để nạp bundle vừa build từ đĩa, không khởi động/reset infra. QA cần rebuild/redeploy plugin theo quy trình để ảnh TR phản ánh bundle mới.
- Trạng thái: **In Review**, chờ QA TR 4.8; document-template → backlog TASK-680 (không đụng).

## PM reconciliation 2026-12-22 — Sprint 13 closure readiness

- **Trạng thái hiện hành:** Verified — Done (historical). Đã đối soát 2026-12-22: code hiện hành `inventory-data-view.component.html` dùng `app-pagination` với `[totalId]`/`[showTotal]`; shared `pagination` đã có `totalId/showTotal` (`TASK-671`); QA follow-up 4/5 kiểm footer (TR 8.9/8.11) Pass; không còn lặp wrapper/tổng bản ghi.
