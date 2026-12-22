# [TASK-666] Xác nhận môi trường Chủ dự án đang xem; plugin inventory chỉ có trong DB QA

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint | TASK-666 / Sprint 13 — rework 2 (2026-12-16) |
| Severity / trạng thái | **High** / **Done — Verified (historical)** — PM reconciliation 2026-12-22 (xem ghi chú cuối file) |
| Owner | `sdlc-pm` (xác nhận/điều phối) + `sdlc-developer` (đóng gói/cài đặt khi được chỉ thị) |
| AC / dependency | AC-02, AC-18, AC-20 / blocks nghiệm thu; không đổi `CONF-S13-001` 1.0 |

## 1. Bằng chứng

- Backend đang chạy `:8088` dùng `openerp_qa_s13` (`docker-compose.s13-qa.override.yml`: `QUARKUS_DATASOURCE_JDBC_URL=.../openerp_qa_s13`); trong DB này `tenant_plugins` có `inventory|ACTIVE|1.0.0` cho tenant QA `42b58388-17a7-4258-8f57-e36d98477c09`.
- Trong DB mặc định `openerp_dev`: `select ... from tenant_plugins where plugin_key='inventory'` → **0 dòng**; `plugin_catalog` cũng không có inventory. Các plugin khác (catalog, employee, form, office-webapp, workflow...) đã ACTIVE ở đây.
- Ảnh chẩn đoán `evidence/diagnosis-2026-12-16/comparison-catalog-*.png`, `comparison-employee-*.png`, `comparison-office-*.png`: route plugin chưa cài trong tenant QA trả về dòng **"Plugin không khả dụng"** ở cả 2 viewport.

## 2. Vấn đề

Nếu Chủ dự án mở môi trường dev/thật (không phải DB QA), họ có thể không thấy giao diện inventory hoặc thấy "Plugin không khả dụng" — điều này đủ để đánh giá "hoàn toàn chưa đạt" dù TR 3.1 có 196 ảnh ở môi trường QA. PM **không giả định** đây là nguyên nhân duy nhất; cần xác nhận.

## 3. Việc tiếp theo

1. Hỏi Chủ dự án: đang mở URL/origin nào, tenant/account nào, và có thấy "Plugin không khả dụng" hay thấy bảng inventory nhưng lệch bố cục?
2. Nếu xác nhận môi trường thiếu plugin: Developer đóng gói bundle `npm run inventory:ui:build`, cài/activate plugin qua migration có backup theo quy trình, QA chụp lại trên đúng môi trường đó. **Không tự cài vào DB của người dùng khi chưa có chỉ thị/xác nhận.**
3. Ghi kết quả xác nhận vào `TR-S13-001` bản mới và `REV-S13-003`; nếu vẫn chưa xác nhận được, gate nghiệm thu giữ Pending.

## 4. Điều kiện Done

- Có câu trả lời/evidence về môi trường thực tế; inventory hiển thị được tại môi trường đó hoặc ghi rõ blocker + owner. Không tự đánh Done khi còn Pending.

## PM reconciliation 2026-12-22 — Sprint 13 closure readiness

- **Trạng thái hiện hành:** Done — Verified (historical). Blocker môi trường lịch sử không còn hiệu lực sau Sprint 22 Modular Monolith (`ADR-S22-001` 1.0): `inventory` là module in-process trong backend duy nhất; tenant `qa-s22-demo` có 10/10 module ACTIVE; QA `TR-S13-001` 8.11 chạy thật trên stack 4 container (`/healthz` 200, backend ready 200). Không còn High Blocked.
