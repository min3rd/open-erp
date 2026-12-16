# [TASK-664] QA lại toàn bộ luồng inventory Dual-Mode với ảnh từng bước trên dữ liệu thật

- **Mã Công Việc**: TASK-664
- **Phân Loại**: QA/Verification Task
- **Mức Độ Ưu Tiên**: [x] Critical / [ ] High / [ ] Medium / [ ] Low
- **Người Phụ Trách (Assignee)**: `sdlc-qa`
- **Reviewer**: PM (đối soát gate 09) · QA không tự ký Done/Pass thay PM/khách hàng
- **Thuộc Sprint**: Sprint 13 — Plugin Inventory (reopen 2026-12-15)
- **Trạng Thái**: [ ] To Do / [ ] In Progress / [ ] In Review / [x] Done — QA 12 flow Pass, 196 ảnh nhúng TR-S13-001 3.1 (2026-12-16)
- **AC phủ**: AC-01…AC-23 (tập trung AC-03/04/05/06/07/08/10/11/15/18/19/20/21)
- **Baseline**: branch `feat/sprint-13-plugin-inventory`, HEAD `e1b88749` + working tree rework (ghi rõ commit/working tree + file đổi trong TR)
- **Input**: `CONF-S13-001` 1.0, `DES-UI-S13-001` 0.2, `TP-S13-001` version mới, handoff developer, `BUG-348/349/350/351`, `REFACTOR-12`
- **Write scope**: `docs/sprints/sprint_13_plugin_inventory/08_testing/**`, `scripts/qa/inventory-*` (script QA), `.tmp/**` (log/ảnh nháp, không commit); không sửa code sản phẩm/design/REV.

## 1. Mục tiêu

Chạy lại **thật** toàn bộ phạm vi plugin inventory trên baseline sau rework, trên PostgreSQL + Redis thật, backend + web thật, và ghi toàn bộ kết quả vào **một TR canonical duy nhất** `08_testing/01_TR-S13-001_inventory_acceptance.md` (tăng version, giữ lịch sử cũ; không tạo TR thứ hai).

## 2. Phạm vi kiểm thử bắt buộc

1. **Backend thật:** chạy lại suite JUnit 5 + RestAssured trên PostgreSQL/Redis thật (không H2/mock) trên baseline mới; ghi log/lệnh/kết quả. Nếu suite hiện có thiếu flow nào trong AC P0 (ví dụ nhập/QC/backorder, release/cancel/expiry, AVCO/XNT/export, stock-card, period lock, audit 4 tầng), QA ghi rõ phần thiếu và tạo BUG/TASK đề xuất cho PM thay vì tự sửa code; nếu developer bổ sung test trong gói này thì chạy và ghi nhận.
2. **Dữ liệu QA thật:** tạo dữ liệu nghiệp vụ thật qua API/UI trên tenant QA (kho, SKU, tồn, phiếu nhập/xuất, chuyển, kiểm kê, kỳ, audit...) đủ để mọi màn hình có dòng dữ liệu và mọi drawer/action có thể thao tác; không mock API/DB.
3. **Browser Dual-Mode thật:** Web Desktop `1440×1000` (≥1280px) và Mobile emulation `390×844`; chọn phần tử bằng `#id`; kiểm `overflow = 0`, `0 console.error`, touch target plugin-owned ≥40px trên mobile, route state/F5/Back/Forward, context menu chuột phải, drawer stacking, 100% tiếng Việt có dấu.
4. **Mọi luồng UI end-to-end:** tối thiểu 10 màn hình (`warehouses`, `skus`, `stock`, `receipts`, `issues`, `transfers`, `stocktakes`, `stock-card`, `reports`, `period-locks`) + audit drawer + các action/drawer hiện có (tạo kho, tạo SKU, nhận hàng/backorder, picking/xuất, kiểm kê, khóa/mở kỳ, context menu, lọc/sort/ẩn-hiện/đổi thứ tự cột, phân trang, export param). Mỗi luồng phải có bảng bước actual/expected/kết quả **và ảnh full-viewport cho từng bước test** được nhúng trong TR (file ảnh trong `08_testing/evidence/`).
5. **Luồng backend/không có UI:** ghi flow với bước test thật + log backend; nếu yêu cầu "ảnh từng bước" không áp dụng được cho API thuần, ghi rõ lý do và bổ sung ảnh màn hình UI tương ứng thể hiện kết quả dữ liệu sau bước đó khi có thể; không tạo ảnh giả.
6. **Truy vết AC:** bảng AC → flow → step/TC → kết quả (`Pass/Fail/Blocked/Not Run`) → evidence; không đánh Pass khi chưa chạy thật. Phần P1/chưa triển khai vẫn `Not Run` kèm owner/đích.

## 3. Báo cáo & điều kiện bàn giao

- Cập nhật `01_TP-S13-001_inventory_test_plan.md` version mới (kế hoạch flow/step/ảnh) trước/đồng thời khi test.
- Cập nhật `01_TR-S13-001_inventory_acceptance.md` tại chỗ (version mới, lịch sử version đầy đủ; giữ kết quả cũ); nhúng toàn bộ ảnh nghiệm thu mới theo đúng flow/step; evidence index khớp file thực tế.
- Chạy `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory/08_testing` và ghi kết quả.
- Trả handoff cho PM: baseline thật, lệnh đã chạy, kết quả Pass/Fail/Blocked/Not Run, số ảnh thực tế, danh sách luồng/bước, bug mở (nếu có), giới hạn môi trường trung thực. Không tự ký sign-off/đóng sprint.
