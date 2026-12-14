# HANDOFF-S21-017 — BUG-326 contract alignment (401 codes + payload keys)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | HANDOFF-S21-017 / Work order / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Trạng thái / phiên bản / cập nhật | **Partly superseded — chỉ còn follow-up payload key enum; phần 401 đã hủy theo ADR 1.1/DES-API 1.1** / 1.1 / 2026-12-09 |
| Baseline | `develop` `86198b68` + working tree Sprint 21; BUG-326 hotfix đã có 32/32 test PASS; ADR-S21-003 **1.1** §2.2.4; DES-API 1.1 §3.1 |
| Write scope | `src/backend/.../eventhub/crossplugin/CrossPluginWriteCode.java`, `CrossPluginWritePayloadKey.java`, `CrossPluginWriteService.java`, `.../eventhub/resource/InternalCrossPluginWriteResource.java`, test `CrossPluginWriteInternalResourceTest.java`; `07_items/BUG-326_*.md`, `TASK-610_*.md` |
| Không thuộc scope | Thay đổi hành vi 403/audit đã test; form/TASK-621; runtime 9 plugin; TR; ADR/DES; commit/push |

## 1. Mục tiêu

Đồng bộ code với contract **ADR-S21-003 1.1** §2.2.4 và **DES-API 1.1** §3.1, không đổi hành vi bảo mật đã pass:

1. **Đã hủy phần 401 mã mới.** ADR 1.1/DES-API 1.1 chốt giữ mã hiện hữu `UNAUTHORIZED`/`TENANT_CONTEXT_REQUIRED`/`CROSS_PLUGIN_WRITE_SOURCE_REQUIRED`; **không** thêm `_SERVICE_TOKEN_REQUIRED`/`_INVALID`/`_TENANT_REQUIRED`. Không sửa code/test 401.
2. **Follow-up còn lại (không chặn QA retest):** thay string literal key audit bằng `CrossPluginWritePayloadKey`:
   - Thêm `DECISION("decision")`, `REASON("reason")`, `CODE("code")`, `TRACE("trace")` vào enum (wire key là `trace`, không phải `trace_id`).
   - `CrossPluginWriteService.auditRequestDenied` dùng enum wire name.
   - Không hardcode `"decision"`/`"reason"`/`"code"`/`"trace"` trong service.
3. Giữ nguyên hành vi: fanout header khác rỗng → 403 bất kể JWT; mismatch header → 403 + audit DENY; 401 không ghi audit.

## 2. Kiểm chứng

- `mvn -f src/backend/pom.xml -Dtest=CrossPluginWriteInternalResourceTest test` → 14/14 PASS, không đổi số test.
- Chạy thêm `CrossPluginWriteOutboxTest,CrossPluginWriteConsumerTest` nếu không xung đột; ghi log.
- `check-docs` nếu sửa item docs; không sửa TR.
- PostgreSQL/Redis thật; không H2/mock.

## 3. Bàn giao

Cập nhật `TASK-610` (ghi follow-up enum); không sửa `BUG-326`/TR khi QA đang retest. Không tuyên bố Resolved/QA Pass/DoD.

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-08 | PM mở follow-up alignment sau Architect bàn giao ADR 1.0/DES-API 1.0; đồng bộ 401 codes + payload key enum, không đổi hành vi | ADR-S21-003 1.0; DES-API 1.0; BUG-326 0.2; HANDOFF-S21-015 1.0 |
| 1.1 | 2026-12-09 | Hủy phần 401 mã mới theo ADR 1.1/DES-API 1.1 (giữ mã hiện hữu); chỉ giữ follow-up `CrossPluginWritePayloadKey` với wire key `trace`; không chặn QA retest | Architect alignment 2026-12-09; ADR-S21-003 1.1 §2.2.4; DES-API 1.1 §3.1 |
