# [BUG-381] Thông báo success/error đặt dưới chân bảng, chắn footer/phân trang

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint | BUG-381 / Sprint 13 — scope delta 2026-12-16 |
| Severity / trạng thái | **Medium** / **Verified/Done** — QA TR 4.5 §10.6: AC-27 Pass, toast góc trên phải/inline drawer, không đè footer; biến thể warning live Not Run (ghi rõ trong TR) |
| Reporter / owner-agent | Yêu cầu trực tiếp người dùng 2026-12-16 ("ông thật sự nghĩ để cái dòng thông báo ở cuối màn hình là hợp lý à") / `sdlc-developer` |
| AC / dependency | `CONF-S13-002` **AC-27** · `DES-UI-S13-001` 0.6 · block TASK-669 |

## 1. Bằng chứng
`inventory-list-screen.component.html` dòng 49-88: `#inventory-toast-error` / `#inventory-toast-success` là khối `shrink-0` nằm sau data view (flex-1), nên luôn dừng ở dưới cùng (xem ảnh FL-03-step-08, FL-05-step-04, FL-07-step-04 trong TR 4.4 — toast đè sát footer "Số dòng/trang 20 / Trang 1/1").

## 2. Kỳ vọng
- Chuyển thông báo tới vị trí hợp lý: góc trên phải gần vùng thao tác, hoặc inline trong drawer theo ngữ cảnh; **không** chắn footer/phân trang, không đẩy bảng.
- Phân loại success/error/warning; i18n 100% (không hardcode tiếng Việt); tự ẩn sau khoảng thời gian cấu hình; stable id `inventory-toast-<type>` + nút đóng có id riêng.
- Đánh giá impact: toast này là plugin-owned (`inventory-toast-*`), **không** nằm ở `src/frontend/shared/` — đổi trong plugin, không sửa component dùng chung. Cấm gán `bg-surface`/`border-t`/`p-*` vào `[drawer-footer]` (AGENTS cấm số 26).

## 3. Điều kiện Done
- QA chụp before/after cùng viewport trong TR bản mới; 0 console.error; mobile hitbox nút đóng >=40px; 0 item High mở.

## 4. Triển khai Developer (2026-12-16)
- **Baseline:** branch `feat/sprint-13-plugin-inventory`, HEAD thực tế `453e9017` (gói việc ghi `f5bbe582`); không đụng `src/frontend/shared/**`.
- **Thay đổi:** bỏ 2 khối toast `shrink-0` cuối section; stack cố định `id="inventory-toast-stack"` (`fixed end-2 top-2 z-40`, safe-area, mobile `top-3rem`), 3 biến thể `inventory-toast-{success|error|warning}` + nút đóng `-close`; toast sinh ra khi drawer mở render inline `inventory-<prefix>-drawer-toast-<type>` (không nhân đôi ID); `notify()` TTL success 3500 / warning 5000 / error 6000 ms, tối đa 1 toast/type, dọn timer trên `ngOnDestroy`; footer drawer vẫn chỉ `flex items-center gap-2` (không `bg-*`/`border-t`/`p-*`). Warning kích hoạt khi chuyển kho trùng kho đi/đến.
- Kiểm chứng: `npm run inventory:ui:build` EXIT 0; static-check sạch; browser self-check 1440×1000: toast inline hiển thị `"Kho này không nằm trong phạm vi được cấp"` khi drawer mở; khi không drawer toast ở stack có `boundingBox x=1048, y=8` (góc trên phải, không đè footer); 0 `console.error`. Chưa đánh Done/Pass; QA đo TTL/hitbox 40px trong TR bản mới.

## 5. Kết quả kiểm chứng QA (2026-12-16, TR-S13-001 4.5)

- **Verification status: QA verified — chờ PM; KHÔNG tự Done.**
- **AC-27 Pass:** đo runtime thật Desktop `x=1048,y=8` (khớp chỉ thị PM), Mobile `x=8,y=48`; `overlapsPagination=false` cả 2 mode; `role="alert"` cho error; nội dung `Kho này không nằm trong phạm vi được cấp` đã dịch, 0 raw key; `[drawer-footer]` chỉ `flex items-center gap-2` (0 `bg-*`/`border-t`/`p-*`).
- **Auto-hide đo thật (không đoán):** error `visibleAfter=477ms`, biến mất sau `measuredTTL≈6048ms` (Desktop) và `≈6016ms` (Mobile) — khớp cấu hình `error=6000ms`.
- **Giới hạn:** biến thể `warning` được xác nhận có ID/key i18n trong 4 file dictionary và mã nguồn (`notify('warning', ...)` khi dispatch trùng kho), nhưng **không kích hoạt live** trong đợt này (không tạo nghiệp vụ trùng kho ngoài seed) — ghi `Not Run` cho riêng ca warning trong TR, không đánh Pass khống. success thấy qua luồng thực nhận/backorder trong TR 4.4.


- **Retest 4.6 (full-flow v2):** toast success/thông báo vẫn không đè footer/pagination; FL-03 nhận hàng có toast Lưu thành công; warning-live giữ Not Run. Xem TR 4.6 §11.
