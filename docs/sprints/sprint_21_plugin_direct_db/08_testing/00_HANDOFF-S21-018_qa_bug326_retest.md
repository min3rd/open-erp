# HANDOFF-S21-018 — QA retest BUG-326 và cập nhật TR canonical

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | HANDOFF-S21-018 / QA work order / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Trạng thái / phiên bản / cập nhật | **Delivered — QA retest 32/32 PASS; TR 1.3; BUG-326 Resolved** / 1.1 / 2026-12-09 |
| Baseline | `develop` `86198b68` + working tree Sprint 21; `TR-S21-001` 1.2; BUG-326 hotfix + HANDOFF-S21-017 alignment; **ADR-S21-003 1.1 §2.2.4; DES-API 1.1 §3.1** (oracle sau alignment) |
| Output | Cập nhật **cùng một** `08_testing/02_TR-S21-001_plugin_direct_db_qa.md` lên **1.3**; evidence log mới trong `08_testing/evidence/logs/`; cập nhật `BUG-326`, `TASK-618`; không tạo TR thứ hai |
| Write scope | `08_testing/02_TR-S21-001_*.md`, `08_testing/evidence/**`, `07_items/BUG-326_*.md`, `07_items/TASK-618_*.md` |
| Không thuộc scope | Sửa code/design/ADR/confirmation/rules; commit/push; tuyên bố DoD/Closure |

## 1. Phạm vi retest

1. Đọc code `InternalCrossPluginWriteResource`, `CrossPluginWriteService`, `CrossPluginWriteCode`, test âm `CrossPluginWriteInternalResourceTest`; xác nhận không còn nhánh fanout token/header identity cho endpoint `/api/v1/internal/cross-plugin-writes`.
2. Chạy lại độc lập tối thiểu:
   - `CrossPluginWriteInternalResourceTest` (14 test, gồm fanout 403, tenant header mismatch 403, plugin header mismatch 403, audit DENY, no outbox).
   - `CrossPluginWriteOutboxTest`, `CrossPluginWriteConsumerTest` (regression) và `CrossPluginWriteKafkaTest` nếu Kafka sẵn sàng.
   - PostgreSQL/Redis thật; không H2/mock.
3. Kiểm chứng thủ công/DB:
   - Request JWT tenant A/plugin form + `X-Tenant-Id` tenant B → 403 `CROSS_PLUGIN_WRITE_TENANT_MISMATCH`, không outbox row cho tenant B, audit `REQUEST_DENIED`/`FAILED`/`decision=DENY`.
   - Request JWT plugin form + `X-Plugin-Key` plugin khác → 403 `..._SOURCE_MISMATCH`, audit đúng identity JWT.
   - Fanout token, kể cả kèm JWT → 403 `..._FANOUT_FORBIDDEN`, audit `tenant_id=null`/`plugin_key=unauthenticated` hoặc identity JWT nếu có.
   - Thiếu/sai token, **không** có fanout header → 401 đúng ADR-S21-003 1.1/DES-API 1.1: `UNAUTHORIZED` (thiếu/sai/hết hạn/sai type/tenant không UUID), `TENANT_CONTEXT_REQUIRED` (thiếu `tenant_id`), `CROSS_PLUGIN_WRITE_SOURCE_REQUIRED` (thiếu `plugin_key`); không còn mã 401 mới. 401 không ghi audit DENY.
4. Xác nhận BUG-326 fix không đổi response success/4 khuôn mẫu, không lộ token/secret/record.

## 2. TR canonical update

- Giữ **một** `TR-S21-001`; tăng **1.3**, thêm mục retest BUG-326, giữ lịch sử 1.0–1.2.
- Nếu pass: `BUG-326` → **Resolved** (ghi evidence/ngày), nhưng **không sign-off Sprint** vì AC-S21-13/04/06/09/11/12/14 vẫn Blocked và TASK-611/621/TASK-609/612 runtime chưa đủ.
- Nếu fail: giữ BUG-326 Open/Fix Failed, TR 1.3 FAIL/Blocked, ghi log/evidence.
- Ảnh nghiệm thu mới chỉ khi có thay đổi UI; BUG-326 backend nên dùng log/bảng, giữ ảnh cũ trong TR.
- Cập nhật `TASK-618` (In Review, không Done) và ghi rõ QA không sign-off nếu còn High/Blocked.

## 3. Điều kiện hoàn thành

- [ ] Test retest PASS thật, log/evidence path ghi trong TR.
- [ ] BUG-326 có verdict Resolved/Fail kèm bằng chứng; không tuyên bố DoD.
- [ ] TR 1.3 canonical duy nhất, history/lịch sử đầy đủ.
- [ ] `check-docs` 0 lỗi nếu sửa docs.

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-09 | PM giao QA retest BUG-326 sau hotfix + alignment; cập nhật cùng TR 1.3; không sign-off khi còn AC Blocked | BUG-326 0.2; HANDOFF-S21-015/017; TR-S21-001 1.2; ADR/DES-API 1.0 |
| 1.1 | 2026-12-09 | QA bàn giao: 30/30 core + 2/2 Kafka/OutboxDisabled PASS (sau làm sạch topic); TR-S21-001 **1.3** (259 lượt/202 unique; 9 AC Pass/7 Blocked/1 N/A); BUG-326 **Resolved 0.4**; QA không sign-off vì AC Blocked; OBS-05/06/07 | `19/20/21/23` logs; TR 1.3; BUG-326 0.4; TASK-618 0.5 |
