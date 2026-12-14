# HANDOFF-S21-027 — Quyết định hướng DIRECT read cho TASK-625

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | HANDOFF-S21-027 / Architect work order / Sprint 21 |
| Trạng thái / phiên bản / cập nhật | **Ready — PM giao Architect** / 1.0 / 2026-12-09 |
| Baseline | `develop` `86198b68` + working tree; TASK-625 0.1 Open High; local V11 evidence `S21-021_07_shadow_runtime.log`; DES-ARCH 0.10; DES-API 1.3; DES-DB 0.10; TASK-599/600 SDK |
| Write scope | `05_solutions/01_SOL-S21-001_*.md` nếu cần, `06_designs/architecture/01_DES-ARCH-S21-001_*.md`, `06_designs/api/01_DES-API-S21-001_*.md`, `06_designs/db/01_DES-DB-S21-001_*.md`; không sửa code/test/TR/item/CONF |
| Không thuộc scope | Implement code; QA sign-off; PM Design ready; M-12; commit/push |

## 1. Vấn đề

Local V11 drill chứng minh mode API 8/9 plugin chuyển được DIRECT nhưng DIRECT read thật 0/9: 9 plugin vẫn gọi `PluginDataClient.query(<named query>)`; `DirectPluginDataAccess` chỉ hỗ trợ named query khi có `PluginQueryRegistry`, hiện không có implementation; shadow branch fallback gateway `PLUGIN_DATA_PROTOCOL_RETIRED` (employee.list, catalog.types.visible). Xem TASK-625, `S21-021_07_shadow_runtime.log`.

## 2. Việc phải chốt

1. So sánh 2 hướng: (A) implement `PluginQueryRegistry` + direct named query; (B) migrate call-site 9 plugin sang SQL/ORM qua `PluginDbClient`/`PluginDbSession`.
2. Chốt hướng, phạm vi, thứ tự plugin, ảnh hưởng contract/response/pool/tenant isolation, rollback GATEWAY, test plan direct-vs-gateway.
3. Cập nhật DES/SOL liên quan, tăng version, ghi lịch sử; nêu residual/rủi ro và item dependency (TASK-625).
4. Không tự chấp nhận M-12; không tuyên bố Design ready/QA.

## 3. Gate

- Quyết định có lý do, không hạ AC-S21-13.
- `check-docs` 0 lỗi; không commit/push.
- Bàn giao: hướng chốt, file/version đã sửa, phạm vi dev, test/evidence cần có.

## 4. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-09 | PM giao Architect chốt hướng DIRECT named-query cho TASK-625 sau local V11 drill | HANDOFF-S21-021; TASK-625 0.1; DES 0.10/0.10/1.3 |
