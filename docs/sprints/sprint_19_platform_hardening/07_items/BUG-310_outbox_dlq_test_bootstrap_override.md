# BUG-310: `OutboxRelayDlqTest` không override đúng bootstrap mà `OutboxPublisher` đọc

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-310` |
| **Sprint** | Sprint 19 — `sprint_19_platform_hardening` |
| **Loại** | Backend / Test configuration — Outbox Kafka DLQ (chỉ test, không phải hành vi sản phẩm) |
| **Mức độ** | `Medium` — test mất khả năng kiểm chứng DLQ ở mức unit; hành vi DLQ sản phẩm đã được `OutboxKafkaProductionTest` chứng minh 1/1 |
| **Trạng thái** | `Resolved (QA retest)` — TR-S19-001 1.6: targeted 8/8 PASS; full suite **323 test / 0 failure / 0 error / 0 skipped — BUILD SUCCESS**, `OutboxRelayDlqTest` 1/1 trong suite (2026-12-07) |
| **Owner** | Developer backend (`eventhub/outbox` test) |
| **Phát hiện** | QA full suite TR-S19-001 1.5, 2026-12-07 (log `s19-tr15-qa-full-suite-20261207-1200.log`) |
| **Liên quan** | AC-S19-14, `FEAT-58`, `TASK-564`, `OutboxRelayDlqTest`, `OutboxPublisher`; không liên quan `BUG-301` (RLS outbox đã Resolved) |
| **Bằng chứng** | Full suite 1.6: [s19-tr16-qa-full-suite-20261207-1230.log](../08_testing/evidence/s19-tr16-qa-full-suite-20261207-1230.log); lần đỏ 1.5: [s19-tr15-qa-full-suite-20261207-1200.log](../08_testing/evidence/s19-tr15-qa-full-suite-20261207-1200.log), [targeted 1/1 FAIL](../08_testing/evidence/s19-tr15-qa-outbox-dlq-targeted-20261207-1218.log) |

## 1. Hiện tượng

Full suite 1.5 (323 test) có đúng 1 failure deterministic:

```text
OutboxRelayDlqTest.unreachableBrokerMovesEventToDlqAfterMaxAttempts:51
expected: <DLQ> but was: <PUBLISHED>
```

Targeted rerun `mvn -f src/backend/pom.xml test -Dtest=OutboxRelayDlqTest` fail lại y hệt (1/1), nên không phải flake.

Luồng test:

1. `DlqProfile.getConfigOverrides()` đặt `kafka.bootstrap.servers=localhost:1` và `openerp.outbox.max-attempts=1`.
2. `OutboxPublisher` khởi tạo producer và log `Outbox Kafka producer bootstrap=localhost:9092` — tức không nhận override.
3. Vì Kafka thật `localhost:9092` đang chạy, publish thành công, `event.status=PUBLISHED`, `attempts=1`; assertion kỳ vọng `DLQ` thất bại.

## 2. Kỳ vọng

- Test profile phải trỏ đúng property mà `OutboxPublisher` đọc, để publish thất bại và event chuyển `DLQ` sau `max-attempts=1`.
- Không cần thay đổi code sản phẩm.

## 3. Thực tế / nguyên nhân gốc

- `OutboxPublisher` đọc `openerp.outbox.kafka.bootstrap.servers` (`src/backend/src/main/resources/application.properties:303`, mặc định `localhost:9092`).
- `DlqProfile` chỉ override `kafka.bootstrap.servers=localhost:1` (property không được publisher dùng), nên publisher vẫn nối Kafka thật và publish thành công.
- Đây là **defect cấu hình test**, không phải lỗi hành vi DLQ: `OutboxKafkaProductionTest` 1/1 trên Kafka thật (main topic cố ý sai → retry/backoff → DLQ, header `event_id/tenant_id/dlq_reason`, metric backlog) vẫn PASS trong cùng full suite.

## 4. Cách tái hiện (trước fix)

1. Reset `openerp_test` sạch, Kafka/Redis/PostgreSQL thật đang chạy.
2. Chạy `mvn -f src/backend/pom.xml clean test`.
3. Quan sát `OutboxRelayDlqTest` fail tại `OutboxRelayDlqTest.java:51`; log `Outbox Kafka producer bootstrap=localhost:9092`.
4. Chạy targeted `mvn -f src/backend/pom.xml test -Dtest=OutboxRelayDlqTest` — fail lại cùng assertion.

## 5. Fix

Developer sửa **một dòng** trong `src/backend/src/test/java/com/vn9melody/openerp/modules/eventhub/outbox/OutboxRelayDlqTest.java` (DlqProfile):

```java
"kafka.bootstrap.servers", "localhost:1",
"openerp.outbox.kafka.bootstrap.servers", "localhost:1",
```

Không thay đổi `OutboxPublisher`, `OutboxRelayService` hay bất kỳ code sản phẩm nào; không đổi scope/AC.

## 6. Retest 1.6 (2026-12-07)

| Hạng mục | Lệnh / cách chạy | Kết quả | Bằng chứng |
| :--- | :--- | :--- | :--- |
| Targeted batch outbox/Kafka/email | `mvn -f src/backend/pom.xml test -Dtest=OutboxRelayDlqTest,OutboxRelayNoopTest,OutboxKafkaRelayTest,OutboxKafkaProductionTest,AuthEmailAfterCommitTest,EventConsumerCheckpointTest` | **8 test / 0 failure / 0 error / 0 skipped — BUILD SUCCESS** (3m24s); `OutboxRelayDlqTest` 1/1, log `Outbox Kafka producer bootstrap=localhost:1`, event `moved to DLQ ... attempts=1` | Log targeted do Developer chạy tại `src/backend/target/s19-outbox-batch.log` (gitignored, đã bị `clean` của full suite xóa); kết quả được xác nhận lại trong full suite bên dưới |
| Full suite in-suite | `mvn -f src/backend/pom.xml clean test` trên `openerp_test` drop/recreate sạch (55 migration → `10.2.1`), PostgreSQL/Redis thật, không H2, `openerp-registry` bật | **323 test / 0 failure / 0 error / 0 skipped — BUILD SUCCESS** (15m51s); `OutboxRelayDlqTest` **1/1** với `bootstrap=localhost:1`, event `moved to DLQ ... attempts=1`; `OutboxKafkaProductionTest` 1/1, `OutboxKafkaRelayTest` 1/1, `OutboxRelayNoopTest` 2/2, `AuthEmailAfterCommitTest` 2/2, `EventConsumerCheckpointTest` 1/1; `OciRegistryClientTest` 4/4 | [s19-tr16-qa-full-suite-20261207-1230.log](../08_testing/evidence/s19-tr16-qa-full-suite-20261207-1230.log) |

**Kết luận retest:** fix test-config một dòng đã được xác nhận bằng targeted batch 8/8 và bằng full suite xanh 323/0/0/0; test DLQ kiểm chứng đúng nhánh broker không truy cập được (`bootstrap=localhost:1`, `attempts=1`, `DLQ`). Chuyển `Resolved (QA retest)`. Severity giữ `Medium` (lịch sử); không có bug sản phẩm nào được tạo thay thế.

## 7. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-07 | QA ghi nhận full suite 1.5 **323/1/0/0 FAIL** tại `OutboxRelayDlqTest`; targeted rerun 1/1 fail; xác định nguyên nhân test override sai property (`kafka.bootstrap.servers` thay vì `openerp.outbox.kafka.bootstrap.servers`); PM cấp ID `BUG-310`; mức `Medium` test-config | QA/QC; [s19-tr15-qa-full-suite-20261207-1200.log](../08_testing/evidence/s19-tr15-qa-full-suite-20261207-1200.log), [s19-tr15-qa-outbox-dlq-targeted-20261207-1218.log](../08_testing/evidence/s19-tr15-qa-outbox-dlq-targeted-20261207-1218.log) |
| 0.2 | 2026-12-07 | Developer thêm một dòng override `openerp.outbox.kafka.bootstrap.servers=localhost:1`; không đổi code sản phẩm; targeted batch **8/8 PASS** (bootstrap `localhost:1`, `DLQ attempts=1`) | Developer backend; targeted log `src/backend/target/s19-outbox-batch.log` (gitignored) |
| 0.3 | 2026-12-07 | QA retest TR-S19-001 1.6: full suite **323/0/0/0 BUILD SUCCESS** trên `openerp_test` reset; `OutboxRelayDlqTest` 1/1 trong suite; chuyển `Resolved (QA retest)` | QA/QC; [s19-tr16-qa-full-suite-20261207-1230.log](../08_testing/evidence/s19-tr16-qa-full-suite-20261207-1230.log) |
