# HANDOFF-S21-021 — Dựng local V11 từ source và rollout 9 plugin

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | HANDOFF-S21-021 / Developer/Ops work order / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Trạng thái / phiên bản / cập nhật | **Ready — PM giao Developer/Ops** / 1.0 / 2026-12-09 |
| Baseline | `develop` `86198b68` + working tree Sprint 21; backend V11 source + migration V11.0.0–11.0.3; dev DB `openerp_dev` V11.0.2; PostgreSQL/Redis/Kafka đang chạy; TASK-611 mode API 5/5; CONF 1.2 |
| Write scope | Không sửa source Sprint 21; chỉ dùng bản copy tạm/DB test riêng, log/evidence trong `08_testing/evidence/logs/`; có thể tạo file cấu hình tạm ngoài repo |
| Không thuộc scope | Sửa code/design/TR/items; commit/push; thay đổi DB on-prem shared ngoài DB test riêng |

## 1. Mục tiêu

1. Build backend V11 hiện tại từ source (không dùng image on-prem cũ V10.3.4).
2. Provision DB mới cùng migration V11 (ví dụ `openerp_s21v11`) hoặc dùng `openerp_dev` V11.0.2 nếu an toàn; áp migration còn thiếu (V11.0.3/11.0.4 nếu có).
3. Dựng control-plane roles/binding/credential `ACTIVE`/`APPLIED`: tenant/plugin ledger, role binding, credential, DBA settings; plugin in-process với 9 manifest đã có.
4. Gọi mode API `POST /api/v1/platform/plugins/{pluginKey}/tenants/{tenantId}/data-access-mode` theo thứ tự `GATEWAY → SHADOW_READ → DIRECT`; so sánh read shadow, rollback `GATEWAY`; ghi evidence canary/shadow/rollback từng plugin/tenant.
5. Nếu wall thật (thiếu superuser/DBA, không build, thiếu secret/port), ghi **log chẩn đoán chính xác** (lệnh, exit code, lỗi), giữ Blocked, báo PM; không tự hạ AC, không tuyên bố runtime PASS.

## 2. Ràng buộc

- Dùng bản copy tạm (ví dụ `C:\Users\Minh\AppData\Local\Temp\s21-v11-runtime`) và DB `openerp_s21v11`/port riêng; không dùng chung `src/backend/target`/DB test với Developer TASK-622 đang chạy.
- Không chạy Maven/Java đồng thời trên cùng target; kiểm tra process trước khi build/test.
- Ghi log tại `docs/sprints/sprint_21_plugin_direct_db/08_testing/evidence/logs/S21-021-*`; không commit.
- Bảo mật: không ghi password/secret/token vào log/TR; dùng biến môi trường tạm.

## 3. Bàn giao

- Kết quả build, DB/migration level, role/binding/credential state, mode API response, rollout từng plugin (GATEWAY/SHADOW_READ/DIRECT/rollback), wall nếu có.
- Không sửa item; PM cập nhật `TASK-611`/`TASK-609`/`TASK-612` sau.
- Không tuyên bố QA/DoD.

## 4. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-09 | PM mở work order dựng local V11 + rollout 9 plugin theo quyết định điều phối viên; ghi wall thật, không hạ AC | Quyết định điều phối viên chuyển tiếp 2026-12-09; TASK-611 0.4; HANDOFF-S21-016; CONF 1.2 |
