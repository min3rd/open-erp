# HANDOFF-S21-076 — Developer bàn giao B3/B4 (TASK-649)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | HANDOFF-S21-076 / Dev handoff / Sprint 21 |
| Trạng thái / phiên bản / cập nhật | **In Review / Testing — chờ PM + QA verify** / 0.1 / 2026-12-15 |
| Owner / reviewer | `sdlc-developer` / `sdlc-pm` đối soát; `sdlc-qa` verify trong TR canonical (không tự đánh Done/Pass) |
| Item / work order | `TASK-649`; `00_HANDOFF-S21-074` §2 (B3), §3 (B4). B5/B6 do agent khác đóng — không đụng |
| Baseline | HEAD `931df4fdbd8f46582dd3b85e5920e3b513b9a410`, nhánh `feat/sprint-21-plugin-direct-db`, working tree reopen chưa commit (có thay đổi của tranche agent ngoài scope này — không ghi đè) |
| Input đã đọc | TR-S21-001 2.1 §6.0/§6.0a B3/B4; ADR-S21-004 1.5 §14.1.8 + V-S21-100; CONF-S21-001 1.4; AGENTS.md #24; agent_developer §35; `cross_plugin_v1.proto` (canonical) |

## 1. Phạm vi đã làm (chỉ trong write scope)

### 1.1. B3 — khôi phục 4 field public verify

- `plugins/sdk/src/main/proto/cross_plugin_v1.proto`: `DocumentVerifyResult` thêm field `6 source_status` (string), `7 issued_at_epoch_ms` (int64 timestamp), `8 masked_fields` (`repeated string` dạng `<field>=<value>`), `9 warnings` (`repeated string` — **mã cảnh báo, không chứa tiếng Việt/localized text**). Các field 1–5 giữ nguyên.
- `plugins/document-template/.../doctpl/grpc/DocumentVerifyGrpcService.java`: map trực tiếp từ `OutputService.verify()` / `QrVerifyResultDto` thật (`sourceStatus`, `issuedAt`, `maskedFields` JsonNode → entry list, `warnings` codes), không hardcode giá trị. Thêm `VerifyResponseMapper.java` (cùng package `grpc`) để chuyển JsonNode → `repeated string`; helper `epochMs`.
- `src/backend/.../eventhub/resource/PublicDocumentVerifyResource.java`: `VerifyView` bổ sung `source_status`, `issued_at` (ISO instant), `masked_fields` (map string→string dựng lại từ entry proto), `warnings` (mảng code) — khớp shape JSON public trước khi chuyển Core→plugin sang gRPC. Không màn hình/route/i18n key/`#id` mới.
- `PublicDocumentVerifyGrpcTest`: assert đủ 4 field đi từ proto → view, gồm `masked_fields` object và `warnings` code (`DOCTPL_QR_SOURCE_CANCELLED`).
- `DocumentVerifyGrpcReceiverIntegrationTest`: assert `source_status=ACTIVE`, `issued_at_epoch_ms>0`, `masked_fields` chứa `document_code=DOC-S21-646`/`source_status=ACTIVE`, `warnings` rỗng với token hợp lệ; thêm ca fingerprint sai → `STALE_MODIFIED` + `warnings=[DOCTPL_QR_STALE_MODIFIED]` (chứng minh warning code đi từ entity thật).
- **Contract flag (bắt buộc PM/Architect xử lý):** đây là **thay đổi proto contract** so với phát biểu `V-S21-100 Contract unchanged` trong ADR-S21-004 1.5 (không proto/DTO mới). Developer **không tự duyệt** thay đổi này; đã implement theo phương án (a) của HANDOFF-074 §2 theo chỉ thị work order. Cần PM/Architect đối soát ADR/DES-API và QA confirm shape browser trước khi chốt B3.

### 1.2. B4 — service token bắt buộc (KHÔNG phải mTLS)

Cơ chế chọn: **shared service-token trong gRPC metadata (`x-service-token`), fail-closed 2 chiều** — cơ chế kiểm chứng được trong repo (không có cert/keystore/mesh được provision). `usePlaintext()` vẫn còn ở channel client; **không tuyên bố mTLS**, không có TLS cert/trust-store nào được cấu hình trong gói này.

- Receiver `DocumentVerifyGrpcService` + `NotificationCommandGrpcService`: inject `@ConfigProperty` dạng `Optional<String>`; `GrpcCallerMetadata.read(...)` (cả 2 plugin) giờ **bắt buộc** config không blank + token metadata không blank + so sánh constant-time (`MessageDigest.isEqual`); thiếu/sai → `UNAUTHENTICATED` với code `PLUGIN_GRPC_SERVICE_TOKEN_NOT_CONFIGURED` / `_REQUIRED` / `_INVALID`. Không log token.
- Client Core: `GrpcDispatchTransport`, `PublicDocumentVerifyResource`, `InternalNotificationResource` inject cùng config key `openerp.crossplugin.grpc.service-token` và gọi `CrossPluginGrpcCredentials.attach(...)` trên **mọi** call; blank → `IllegalStateException` trước khi rời Core (dispatch → `unavailable`, verify → 503, notification → skipped). Helper mới `eventhub/grpc/CrossPluginGrpcCredentials.java`.
- Config env-driven (không secret literal/path cứng trong code):
  - Core: `openerp.crossplugin.grpc.service-token=${OPENERP_CROSSPLUGIN_GRPC_SERVICE_TOKEN:}`
  - doctpl: `openerp.crossplugin.doctpl.grpc.service-token=${OPENERP_CROSSPLUGIN_DOCTPL_SERVICE_TOKEN:}`
  - notification: `openerp.crossplugin.notification.grpc.service-token=${OPENERP_CROSSPLUGIN_NOTIFICATION_SERVICE_TOKEN:}`
  - **Ops note:** 3 biến env trên phải cùng giá trị shared secret; unset/empty → receiver từ chối mọi call (fail-closed).
- Test bảo mật: receiver doctpl 6/6 (trong đó 2 ca no-token/wrong-token denied + ca valid allowed), receiver notification 5/5 (2 ca denied + ca valid allowed); 3 test Core kiểm tra token được attach trên metadata và 3 ca blank-token fail-closed. Error description/trailer assertions đảm bảo không lộ token; quét log bằng chứng ở mục 2.

### 1.3. File đã sửa (tương đối tại repo root)

- `plugins/sdk/src/main/proto/cross_plugin_v1.proto`
- `plugins/document-template/src/main/java/com/vn9melody/openerp/plugins/doctpl/grpc/{DocumentVerifyGrpcService,GrpcCallerMetadata,VerifyResponseMapper}.java`
- `plugins/document-template/src/test/java/com/vn9melody/openerp/plugins/doctpl/grpc/DocumentVerifyGrpcReceiverIntegrationTest.java`
- `plugins/document-template/src/main/resources/application.properties`
- `plugins/in-app-notification/src/main/java/com/vn9melody/openerp/plugins/inappnotification/grpc/{NotificationCommandGrpcService,GrpcCallerMetadata}.java`
- `plugins/in-app-notification/src/test/java/com/vn9melody/openerp/plugins/inappnotification/grpc/NotificationCommandGrpcReceiverIntegrationTest.java`
- `plugins/in-app-notification/src/main/resources/application.properties`
- `src/backend/src/main/java/com/vn9melody/openerp/modules/eventhub/grpc/{CrossPluginGrpcCredentials,GrpcDispatchTransport}.java`
- `src/backend/src/main/java/com/vn9melody/openerp/modules/eventhub/resource/PublicDocumentVerifyResource.java`
- `src/backend/src/main/java/com/vn9melody/openerp/modules/notification/resource/InternalNotificationResource.java`
- `src/backend/src/main/resources/application.properties`
- `src/backend/src/test/java/com/vn9melody/openerp/modules/{eventhub/grpc/GrpcDispatchTransportTest,eventhub/resource/PublicDocumentVerifyGrpcTest,notification/resource/InternalNotificationGrpcTest}.java`
- `docs/sprints/sprint_21_plugin_direct_db/07_items/00_HANDOFF-S21-076_dev_b3_b4.md`; evidence `S21-076_20261214T173910Z_*`

## 2. Kiểm chứng thật (lệnh / môi trường / kết quả)

Môi trường: Windows 10 Pro 19045, JDK 21.0.12.1, Maven 3.9.12; PostgreSQL 16.16 thật (`openerp-postgres-primary:5432`), Redis 7.2, Kafka 7.6 thật; DB dùng cho test: `openerp_test_s21grpc_doctpl` / `openerp_test_s21grpc_notif` (tự tạo/xoá bởi test), `openerp_test_s21pc` (PU test có sẵn), `openerp_test_s21b34` (backend targeted, tự tạo/xoá). Port gRPC/HTTP `0` (ngẫu nhiên). Kafka 7.6 thật đang chạy nhưng luồng B3/B4 không phát event nên không có assertion Kafka trong gói này. Không H2, không `.spec.ts`, không commit/push. Log evidence: `08_testing/evidence/logs/S21-076_20261214T173910Z_*`.

| # | Lệnh | Kết quả thật | Log |
| :--- | :--- | :--- | :--- |
| 1 | `mvn -f plugins/pom.xml -B -ntp -pl sdk -am install -DskipTests` | **PASS** exit 0 — publish proto mới vào local repo | `_01` |
| 2 | `mvn -f plugins/pom.xml -B -ntp -pl sdk,document-template,in-app-notification -am verify` (lần đầu, thiếu env) | **FAIL** — compile test `Map.of` 11 args (đã sửa `Map.ofEntries`) | `_02` |
| 3 | `PLUGIN_PERSISTENCE_DATASOURCE='<default>' QUARKUS_DATASOURCE_*=... mvn -f plugins/pom.xml -B -ntp -pl document-template,in-app-notification verify` (lần trung gian) | **FAIL** — (a) `@ConfigProperty` empty-string inject lỗi (đổi `Optional<String>`); (b) override datasource URL toàn cục làm `LivePuInterleavePostgresTest` ghi nhầm DB | `_03`–`_06` (giữ lịch sử, không che) |
| 4 | `PLUGIN_PERSISTENCE_DATASOURCE='<default>' QUARKUS_DATASOURCE_JDBC_URL=jdbc:postgresql://localhost:5432/openerp_test ... mvn -f plugins/pom.xml -B -ntp -pl in-app-notification verify` | **PASS 9/9**, 0 fail/error/skip — receiver notification **5/5** | `_07` |
| 5 | `PLUGIN_PERSISTENCE_DATASOURCE='<default>' QUARKUS_DATASOURCE_JDBC_URL=jdbc:postgresql://localhost:5432/openerp_test_s21pc ... mvn -f plugins/pom.xml -B -ntp -pl document-template verify` | **PASS 22/22**, 0 fail/error/skip — receiver doctpl **6/6** (B3 fields + B4 denied/allowed) | `_09` |
| 6 | `mvn -f src/backend/pom.xml -B -ntp -Dtest='PublicDocumentVerifyGrpcTest,GrpcDispatchTransportTest,InternalNotificationGrpcTest' -Dquarkus.datasource.jdbc.url=jdbc:postgresql://localhost:5432/openerp_test_s21b34 -Dquarkus.http.test-port=0 -Dquarkus.grpc.server.test-port=0 test` | **PASS 13/13**, 0 fail/error/skip — 3 client token-attach + 3 blank-token fail-closed + B3 view mapping | `_10` (fail 2/13, lịch sử), `_12` (PASS) |
| 7 | `bash scripts/qa/s21/s21_grep_evidence.sh <temp dir>` (read-only) | **PASS** `DATA_CALLSITE_COUNT=0`, `LOGICAL_DATA_GROUP_COUNT=0`, `REVIEW_UNCLASSIFIED_COUNT=0`, `STRING_BASED_HIT_COUNT=0` | `_08` |
| 8 | `grep -c` 5 token giá trị test trên toàn bộ log S21-076 (chỉ in số đếm) | **65/65 count = 0**, `NONZERO_COUNT=0` — log không chứa token/secret | `_11` |
| 9 | `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_21_plugin_direct_db/07_items/00_HANDOFF-S21-076_dev_b3_b4.md` | **PASS** exit 0 — 1 file, 682 item, **0 error** | `_13` |

> Lần chạy backend đầu (`_10`) fail 2/13 do gán trực tiếp field config trên bean `@ApplicationScoped` (CDI client proxy) không tới contextual instance; đã thêm test-seam `setServiceTokenForTest(...)` (method call đi qua proxy), chạy lại `_12`.

## 3. Chưa kiểm chứng / rủi ro / blocker

1. **Contract change (B3):** proto canonical đổi field 6–9. V-S21-100 trong ADR-S21-004 1.5 nói "không proto/DTO mới" — cần PM/Architect reconcile + QA xác nhận public edge; Developer không tự sửa ADR/CONF/DES/TR và không tự đóng B3.
2. **B4 không phải mTLS:** chỉ service-token metadata (`usePlaintext()` còn lại ở Core clients). Nếu production yêu cầu mTLS thật (keystore/trust-store/mesh), gói này **chưa đáp ứng** — PM/Architect quyết chấp nhận token-only hay giữ blocker.
3. **Ops config:** 3 env service-token phải cùng secret; chưa có deployment manifest/CI secret được cập nhật trong write scope này (nằm ngoài scope, báo PM).
4. Không có UI mới; grep frontend không tìm thấy consumer TS của `masked_fields/source_status`, nên không sửa TS. QA vẫn cần regression public verify edge theo TR.
5. Các thay đổi tranche (typed query/SPI) của agent khác trên cùng working tree không bị đụng; test plugin chạy với env riêng theo từng module để tránh xung đột datasource.

## 4. Việc tiếp theo cho PM / QA

- PM: đối soát flag contract (V-S21-100), quyết token-only vs mTLS, cập nhật ADR/DES nếu chấp nhận proto mới; Không đánh Done thay QA.
- QA: chạy lại TR canonical (tăng version, KHÔNG tạo TR mới) kiểm B3 shape + warning codes, B4 denied/allowed + quét secret log; verify public browser edge; giữ verdict trung thực.

## Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-15 | Implement B3 (4 proto fields + map + public view) và B4 (service-token fail-closed 2 chiều), test + evidence S21-076 | Work order HANDOFF-S21-074 §2–3; `sdlc-developer`; In Review/Testing |
