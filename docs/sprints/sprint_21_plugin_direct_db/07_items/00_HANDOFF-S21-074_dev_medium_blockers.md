# HANDOFF-S21-074 — Work order W4: đóng 4 blocker Medium B3/B4/B5/B6

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | HANDOFF-S21-074 / Work order (PM → Developer) / Sprint 21 |
| Trạng thái / phiên bản / cập nhật | **Prepared 0.1 / 2026-12-14 — dispatch sau W2A/W2C** |
| Owner / reviewer | `sdlc-pm` giao / `sdlc-developer` nhận; `sdlc-qa` verify |
| Item | `TASK-649` (To Do) |

## 1. Bối cảnh
QA `TR-S21-001` 2.1 ghi 4 blocker Medium (B3/B4/B5/B6) với owner. Để QA sign-off PASS (0 blocker) phải đóng các blocker này có bằng chứng thật, không tự tuyên bố.

## 2. B3 — public verify response shape
`TR 2.1` B3: response verify sau đổi sang proto canonical mất `source_status`/`issued_at`/`masked_fields`/`warnings`. Chọn một: (a) thêm lại 4 field vào proto message + `@GrpcService` map từ entity thật, có test assert đủ field + contract frontend confirm; hoặc (b) chốt contract mới có test + ghi rõ đổi contract, PM/QA duyệt. **Không** giữ shape thiếu mà không test. Write scope: `plugins/document-template/src/main/**`, proto thêm field nếu cần (phối hợp architect — proto là data contract, đổi phải review), test.

## 3. B4 — gRPC usePlaintext() → mTLS/token
`TR 2.1` B4: Core gRPC clients + receivers dùng `usePlaintext()`. Cấu hình mTLS (trust-store/keystore) hoặc service-token bắt buộc + verify metadata fail-closed; **không tuyên bố mTLS nếu không có evidence**. Test bảo mật: request không token → denied; có token → allowed; log không secret. Write scope: `src/backend/.../eventhub/grpc/**`, `plugins/{document-template,in-app-notification}/.../grpc/**`, `application.properties` (config), test.

## 4. B5 — replica lag harness V-S21-88a
`TR 2.1` B5: `ReplicaLagProbeIntegrationTest` cấu trúc insert-trước-pause → V-S21-88a Fail. Sửa thành `pause replica → insert on primary → sleep → assert lag>threshold → fail-closed` (đúng chiều), rerun trên replica thật (container `openerp-postgres-replica`, port 5433) → V-S21-88a Pass, evidence log `S21-075_*`. Không giả lag. Write scope: `src/backend/src/test/java/.../core/readwrite/**`, evidence logs.

## 5. B6 — retired path → 404/410
`TR 2.1` B6: 14 `RemovedRestDataEndpointsTest` cases trả 405 thay vì 404/410 (hành vi chung của path không tồn tại). Map retired data path (entity-write proxy, cross-plugin-writes, internal/entity-write) → trả `404`/`410 ENTITY_WRITE_PROXY_RETIRED` rõ ràng; negative test Pass. Không đổi allowlist control-plane. Write scope: `src/backend/.../plugin/runtime/PluginInternalCommandPaths.java` + filter/resource mapping, test `RemovedRestDataEndpointsTest`.

## 6. Điều kiện / kiểm chứng
- Dispatch sau khi W2A/W2C bàn giao (tránh đụng doctpl/in-app-notification đang convert bởi tranche agent).
- DB test riêng `openerp_test_s21med`. Real PG + Redis + Kafka; random test ports; NO H2/.spec.ts; NO commit/push.
- Mỗi blocker có evidence log + test Pass; handoff `00_HANDOFF-S21-075_dev_medium_blockers.md`. Không tự đánh Done/Pass; QA verify trong TR.

## Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-14 | PM chuẩn bị work order W4 blockers Medium | Coordinator 2026-12-14; TR 2.1 §6.0 |
