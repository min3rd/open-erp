# [TASK-671] Shared app-pagination: thêm input totalId/showTotal (chủ sở hữu Core/shared)

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint | TASK-671 / Sprint 13 — hạ tầng dùng chung (ý 1) |
| Severity / trạng thái | **Medium** / **Done — Verified (historical)** — PM reconciliation 2026-12-22 (xem ghi chú cuối file) |
| Reporter / owner-agent | PM / `sdlc-developer` (write scope chỉ component shared) |
| AC / dependency | `CONF-S13-002` 2.0 **AC-29** · `DES-UI-S13-001` 0.7 · block BUG-384 · một writer/file |
| Input / baseline | `src/frontend/shared/components/pagination/pagination.component.{ts,html}`; canonical class ở `pagination.component.html:1-4` |

## 1. Nhiệm vụ
Thêm hai input tối thiểu `showTotal` (boolean, default giữ hành vi cũ) và `totalId` (string, forward xuống đúng một phần tử native tổng bản ghi) mà **không** đổi class/API hiện có, không input tên `id`, không tạo variant enum mới. Kiểm tra mọi caller hiện tại của `app-pagination` để bảo đảm default không đổi giao diện.

## 2. Ràng buộc
Chỉ sửa 2 file component shared; không đụng inventory/document-template trong item này; không cài thư viện; i18n key nếu cần phải có trong vi/en; stable ID do consumer truyền.

## 3. Điều kiện Done
Build web EXIT 0; inventory dùng input mới (BUG-384) và QA xác nhận 1 tổng bản ghi/footer đúng chuẩn; document-template chỉ ghi backlog TASK-680.

## 4. Triển khai Developer (2026-12-16) — In Review
- Thay đổi: `src/frontend/shared/components/pagination/pagination.component.ts` thêm đúng 2 input `showTotal = input(true)` và `totalId = input('')`; `.html` bọc span tổng bằng `@if (showTotal())` và forward `[attr.id]="totalId() || null"` xuống đúng một `<span>`. Class canonical, `paginationId` và các ID `-size/-prev/-label/-next` không đổi; không input tên `id`, không enum mới.
- Caller đã rà: 19 vị trí `app-pagination` trong web/mobile/attendance/catalog/document-template (không đụng file), default `showTotal=true`/`totalId=''` giữ nguyên giao diện. document-template để backlog TASK-680.
- Kiểm chứng: `npm run inventory:ui:build` EXIT 0 (cảnh báo budget 911.79 kB > 900 kB); `npm run web:build` EXIT 0; Playwright self-check trên 10 màn: đúng 1 `#inventory-<prefix>-total`/màn, text `Tổng: N bản ghi`, root pagination giữ `border-t-0 bg-surface-muted`, 0 console.error.
- Baseline: working tree trước sửa (HEAD `453e9017` + các thay đổi có sẵn); chỉ 2 file shared thuộc write scope.
- Trạng thái: **In Review**, chờ QA TR 4.8; không tự đánh Done/Pass.

## PM reconciliation 2026-12-22 — Sprint 13 closure readiness

- **Trạng thái hiện hành:** Done — Verified (historical). Đã đối soát 2026-12-22: `src/frontend/shared/components/pagination` có input `showTotal`/`totalId` và forward ra span `totalId`; inventory dùng `[totalId]`/`[showTotal]`; QA follow-up 4/5 footer/shared regression Pass (TR 8.9/8.11).
