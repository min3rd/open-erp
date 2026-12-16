# [BUG-350] `TR-S13-001` v2.1 chưa đủ luồng và chưa có ảnh từng bước cho mọi luồng

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint / sprint nguồn | BUG-350 / Sprint 13 (reopen 2026-12-15) / Sprint 13 (`feat/sprint-13-plugin-inventory`) |
| Severity / trạng thái | **High** (báo cáo nghiệm thu không đủ bằng chứng; người dùng từ chối) / **Done — QA hoàn thành 12 luồng/196 ảnh trong TR-S13-001 3.1; PM đối soát 2026-12-16** |
| Reporter / owner-agent | `sdlc-pm` (đối soát TR + yêu cầu người dùng) / `sdlc-qa` |
| AC / dependency | AC-18, AC-19, AC-20; toàn bộ AC P0/P1 / BUG-348, BUG-349, BUG-351, REFACTOR-12, TASK-664 |
| Môi trường | `docs/sprints/sprint_13_plugin_inventory/08_testing/01_TR-S13-001_inventory_acceptance.md` v2.1 (2026-12-15) |

## 1. Hiện tượng và bằng chứng

- TR canonical `TR-S13-001` 2.1 dù ghi 14 flows nhưng:
  - Chỉ nhúng **2 ảnh** nghiệm thu (`acceptance-desktop-inventory.png`, `acceptance-mobile-inventory.png`) cho một màn hình tồn kho rỗng dữ liệu. Các flow F-01…F-12 chỉ là bảng text test backend, **không có ảnh từng bước** của hành trình người dùng.
  - Ảnh Mobile 390×844 thực tế vẫn là bố cục desktop thu nhỏ, chưa chứng minh giao diện mobile đồng nhất/dùng được; ảnh có nhãn tiếng Việt không dấu (BUG-348) và chrome trùng/sidebar raw key (BUG-349/351).
  - QA DB chưa seed dữ liệu nghiệp vụ nên bảng rỗng, không có dòng để kiểm Context Menu, filter có dữ liệu, drawer form, toast/row sau submit; nhiều flow UI A/C (tạo kho/SKU, nhập/QC, xuất/picking, kiểm kê, khóa kỳ, audit drawer) chỉ có backend test hoặc Not Run.
  - 10 màn hình plugin (warehouses, skus, stock, receipts, issues, transfers, stocktakes, stock-card, reports, period-locks) + audit drawer chưa có bộ ảnh theo bước tương ứng.
- Người dùng yêu cầu: "test report phải đủ tất cả các luồng, các luồng đủ tất cả các ảnh từng bước test".

## 2. Expected / Actual

- **Expected:** Một TR canonical duy nhất (giữ ID `TR-S13-001`, tăng version, giữ lịch sử cũ) test theo **mọi luồng nghiệp vụ end-to-end** của plugin (tối thiểu các luồng UI 10 màn hình + drawer + audit + các luồng backend nhập/QC/giới hạn/xuất/chuyển/kiểm kê/đảo/kỳ/báo cáo), mỗi luồng có bảng bước actual/expected và **ảnh full-viewport cho từng bước test** được nhúng trong TR (file gốc trong `08_testing/evidence/`), ảnh chụp trên dữ liệu thật với tiếng Việt có dấu và giao diện đồng nhất.
- **Actual:** Chỉ 2 ảnh tổng hợp rỗng dữ liệu, thiếu ảnh theo bước cho hầu hết luồng; nhiều AC chỉ dựa vào text backend/Not Run.

## 3. Phạm vi sửa (write scope)

- `sdlc-qa`: cập nhật `08_testing/01_TP-S13-001_inventory_test_plan.md` (version mới) và **cập nhật tại chỗ** `08_testing/01_TR-S13-001_inventory_acceptance.md` lên version mới (không tạo TR thứ hai), thêm ảnh mới vào `08_testing/evidence/` (giữ ảnh/log lịch sử cũ; ảnh cũ không dùng làm nghiệm thu hiện hành), nhúng đầy đủ ảnh trong TR kèm caption/flow/step.
- Không tự sửa code; phát hiện lỗi sản phẩm tạo BUG riêng cho PM cấp ID/owner (hoặc ghi nhận trong TR nếu PM chưa cấp ID).
- Không đánh Done/Pass/sign-off thay PM/khách hàng; dùng đúng Pass/Fail/Blocked/Not Run.

## 4. Điều kiện Done

- TR có đủ phần metadata theo `agent_qa.md` §2.3, bảng truy vết AC→flow→step→kết quả→evidence, mọi ảnh tồn tại thực tế và link đúng tên, caption rõ; ảnh hiển thị tiếng Việt có dấu/UI mới; các flow có bước và ảnh từng bước.
- `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory/08_testing` không báo lỗi link ảnh.
- Có log backend test thật PG/Redis và log/ảnh browser thật; ghi rõ phần chưa kiểm/giới hạn trung thực.
- QA retest chỉ Pass khi 0 Critical/High mở trong phạm vi plugin; PM đối soát tại gate 09.
