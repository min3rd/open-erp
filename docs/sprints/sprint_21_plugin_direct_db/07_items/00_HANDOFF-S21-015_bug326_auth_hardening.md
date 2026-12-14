# HANDOFF-S21-015 — Hotfix BUG-326 auth cross-plugin write

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | HANDOFF-S21-015 / Work order / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Trạng thái / phiên bản / cập nhật | **Ready — PM giao Architect + Developer** / 1.0 / 2026-12-08 |
| Baseline | `develop` `86198b68` + working tree Sprint 21 chưa commit; `TR-S21-001` 1.2; `BUG-326` 0.1 |
| Nguồn quyết định | Người dùng/điều phối viên chốt phương án 1 ngày 2026-12-08: plugin → Core bắt buộc `PLUGIN_SERVICE` JWT/mTLS; bỏ fanout token cho chiều này; không chấp nhận residual khi chưa duyệt |
| Write scope | Architect: `05_solutions/04_ADR-S21-003_protocol_disposition_rule_amendment.md`, `06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md`; Developer: `src/backend/.../eventhub/resource/InternalCrossPluginWriteResource.java`, `.../crossplugin/CrossPluginWriteCode.java`, `.../crossplugin/CrossPluginWritePayloadKey.java` (audit decision/reason enum, không string literal), `.../crossplugin/CrossPluginWriteService.java` (audit deny), test `.../crossplugin/CrossPluginWriteInternalResourceTest.java`, `07_items/BUG-326_*.md`, `07_items/TASK-610_*.md` |
| Không thuộc scope | Form plugin/TASK-621 (mở sau khi auth chốt); runtime 9 plugin/TASK-611; sửa `AGENTS.md`/rules; sửa TR; commit/push |

## 1. Quyết định auth bắt buộc

1. `/api/v1/internal/cross-plugin-writes` (request/applied/failed) chỉ chấp nhận **`PLUGIN_SERVICE` JWT** trong `X-Plugin-Service-Token`; identity tenant/plugin lấy từ JWT, không từ header.
2. Bỏ nhánh fanout token cho chiều plugin → Core. Nếu request có `X-Plugin-Fanout-Token`, trả **403** với mã `UPPER_SNAKE_CASE` ổn định (ví dụ `CROSS_PLUGIN_WRITE_FANOUT_FORBIDDEN`); fanout token chỉ còn Core → plugin hoặc per-plugin binding nếu Architect chọn.
3. Nếu `X-Tenant-Id`/`X-Plugin-Key` có mặt và khác claim JWT: **403** (`..._TENANT_MISMATCH`/`..._SOURCE_MISMATCH`) và ghi audit DENY; không dùng header làm identity.
4. Audit DENY: `plugin_operation_logs` step `REQUEST_DENIED`, result `FAILED`, detail có `decision=DENY`, `reason`, trace; **không ghi tenant/plugin giả làm tenant/plugin chuẩn**. Với JWT hợp lệ, audit dùng tenant/plugin thật từ JWT; fanout-only không có identity thì dùng tenant null/plugin `unauthenticated` hoặc ghi security log theo thiết kế Architect, miễn không tin header.
5. `applied`/`failed` cũng chỉ nhận service JWT; target plugin lấy từ JWT; service hiện kiểm `targetPlugin == request.targetPlugin()` và tenant khớp event.

## 2. Package A — Architect (documentation)

- Cập nhật `ADR-S21-003` lên **1.0** (giữ history 0.9; ghi nguồn quyết định người dùng/điều phối viên 2026-12-08) với mục **2.2.4 Internal command-plane auth**:
  - Plugin→Core chỉ service JWT/mTLS; fanout token không dùng cho chiều này.
  - Không tin `X-Tenant-Id`/`X-Plugin-Key`; mismatch 403 + audit DENY.
  - Nêu rõ nếu chọn phương án khác phải có ADR/CONF và người dùng duyệt; không residual ngầm.
- Cập nhật `DES-API-S21-001` mục endpoint nội bộ: auth header, error codes 401/403, audit DENY, không đổi 4 khuôn mẫu response.
- Chạy `check-docs`; không sửa code/test/TR.

## 3. Package B — Developer (hotfix + test âm)

- Sửa `InternalCrossPluginWriteResource`:
  - Chỉ parse service JWT; bỏ nhánh fanout/header identity.
  - Thêm kiểm tra mismatch header/JWT → 403 + audit DENY.
  - Giữ `X-Tenant-Id`/`X-Plugin-Key` optional để phát hiện spoof; không dùng làm identity.
- Thêm mã lỗi vào `CrossPluginWriteCode`; audit DENY qua service method transaction riêng (REQUIRES_NEW) để không rollback khi throw.
- Cập nhật `CrossPluginWriteInternalResourceTest`:
  - Chuyển các ca fanout cũ sang service JWT.
  - **Test âm bắt buộc:** JWT tenant A/plugin form + `X-Tenant-Id` tenant B → 403; JWT plugin form + `X-Plugin-Key` plugin khác → 403; fanout token → 403/401 không enqueue; audit DENY có row, không có event cho tenant giả.
  - Giữ các ca idempotent/settlement/tenant isolation hiện có.
- Chạy trên PostgreSQL/Redis thật (và Kafka nếu test eventhub cần): `CrossPluginWriteInternalResourceTest`, `CrossPluginWriteOutboxTest`, `CrossPluginWriteConsumerTest`, `CrossPluginWriteKafkaTest`; ghi log/evidence.
- Cập nhật `BUG-326` (Fix In Progress/Resolved? chỉ Resolved khi QA retest; PM không cho Done) và `TASK-610` 0.4; không sửa TR.
- Không commit/push.

## 4. Điều kiện hoàn thành

- [ ] Service JWT là identity duy nhất; fanout/header spoof bị 403; audit DENY đúng, không enqueue event giả.
- [ ] Test âm + regression PASS trên PostgreSQL/Redis thật; log thật.
- [ ] ADR/DES-API 1.0 đồng bộ; `check-docs` 0 lỗi.
- [ ] BUG-326 có evidence; QA retest cùng `TR-S21-001` tăng version sau đó.

## 5. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-08 | PM mở hotfix BUG-326 theo phương án 1; giao Architect cập nhật ADR/DES-API, Developer sửa resource + test âm + audit DENY; TASK-621 mở sau auth | TR-S21-001 1.2; BUG-326 0.1; quyết định điều phối viên 2026-12-08 |
