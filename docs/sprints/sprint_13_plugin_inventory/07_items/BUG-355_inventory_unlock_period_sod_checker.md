# [BUG-355] Mở kỳ (unlock period) trên UI không gửi `checker_user_id`, backend bỏ qua SoD khi null

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint | BUG-355 / Sprint 13 (reopen 2026-12-15) |
| Severity / trạng thái | **High** (vi phạm AC-21 SoD; luồng mở kỳ không kiểm chứng được đúng nghiệp vụ) / **Done — QA retest Pass tại TR-S13-001 3.1; PM đối soát 2026-12-16** |
| Reporter / owner-agent | `sdlc-pm` (rà soát `inventory-list-screen.component.ts`, `ReversalService`, `SodGuard`) / `sdlc-architect` + `sdlc-developer` |
| AC / dependency | AC-21, AC-18, AC-19 / DES-API-S13-001 0.3, DES-UI-S13-001 0.2, BUG-354, TASK-664 |

## 1. Hiện tượng và bằng chứng

- UI `unlockPeriod()` chỉ gửi `{ reason }`; không có input/field `checker_user_id`.
- Backend `ReversalService.unlockPeriod` gọi `sod.requireDistinct(lock.closedBy, req.checkerUserId(), actorId, "UNLOCK_PERIOD")`; `SodGuard.requireDistinct` chỉ báo lỗi khi `makerId != null && checkerId != null && makerId.equals(checkerId)`. Vì UI gửi `checkerUserId = null`, **SoD bị bỏ qua** và `lock.unlockApproverId` ghi null; nếu người tạo/mở kỳ trùng nhau hoặc thiếu checker vẫn thành công.
- Ngoài ra `PeriodLockDto` không có `status`; sau khi unlock, UI không phân biệt được kỳ đang khóa/đã mở (xem thêm BUG-354). Drawer `period` hiện dùng chung form tạo kỳ (`formMonth`/`formClosedUntil`) cho cả thao tác mở kỳ trên dòng đã có; không có input lý do mở kỳ và dùng tạm `formName` làm reason. Cần tách rõ chế độ tạo kỳ (toolbar `close`) và chế độ xem/mở kỳ trên dòng hiện có (hiển thị kỳ, lý do, checker) với stable ID rõ ràng.

## 2. Expected / Actual

- **Expected:** `checker_user_id` là bắt buộc đối với unlock (validation lỗi `INV_VALIDATION_REQUIRED`/`SOD_VIOLATION` nếu thiếu hoặc trùng `closedBy`/actor); UI drawer mở kỳ có input `checker_user_id` (stable ID `inventory-period-input-checker-user-id`) hoặc cơ chế chọn checker rõ ràng; lưu `unlock_approver_id`; response/UI phản ánh trạng thái kỳ (`ACTIVE`/`UNLOCKED`) qua i18n.
- **Actual:** UI không gửi checker, backend cho qua khi null → vi phạm SoD; không thể chứng minh AC-21 end-to-end.

## 3. Phạm vi sửa (write scope)

- `sdlc-architect`: cập nhật DES-API 0.3 (unlock bắt buộc `checker_user_id`, quy tắc SoD) + DES-UI 0.2 (input/ID, trạng thái kỳ, nếu cần thông báo lỗi).
- `sdlc-developer`: `InventoryRequestDtos.UnlockRequest`/`ReversalService` (validate checker bắt buộc, cập nhật test SoD), `InventoryResponseDtos.PeriodLockDto` `status`; frontend `inventory-list-screen.component.{ts,html}`, `inventory-api.service.ts`, i18n key mới (vi/en + đồng bộ backend resource dictionaries) và test; rebuild bundle.
- Không đổi migration/DDL, không đổi scope/AC.

## 4. Điều kiện Done

- Backend reject unlock thiếu checker hoặc checker trùng người khóa (test PG/Redis thật Pass); unlock hợp lệ với checker khác lưu approver id và status UNLOCKED.
- UI có input checker (stable ID), gửi `checker_user_id`, hiển thị lỗi SoD đúng i18n; QA kiểm cả trường hợp thiếu/trùng và hợp lệ (nếu có user thứ 2) trong TR mới, ghi trung thực nếu môi trường chỉ có 1 user.
