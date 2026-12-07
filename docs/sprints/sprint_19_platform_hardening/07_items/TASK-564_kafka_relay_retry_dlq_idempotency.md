# TASK-564: Kafka relay với retry, DLQ và idempotency

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `TASK-564` |
| **Thuộc Feature** | [FEAT-58](./FEAT-58_outbox_kafka_cache_invalidation.md) |
| **Sprint** | Sprint 19 — `sprint_19_platform_hardening` |
| **Loại** | Backend / Messaging |
| **Mức độ** | `High` |
| **Trạng thái** | `Done (QA)` — TR-S19-001 1.3 PASS; Kafka retry/backoff→DLQ/idempotency/retention; `OutboxKafkaProductionTest` 1/1 (2026-12-07) |
| **Tranche** | 2 |
| **Owner** | Developer Agent (backend/platform) khi mở khóa |
| **Reviewer** | Architect; QA/QC |
| **Nguồn** | [FEAT-58](./FEAT-58_outbox_kafka_cache_invalidation.md); [SOL-S19-002](../05_solutions/02_SOL-S19-002_tranche_2_3_roadmap.md) (dự kiến) |
| **Depends on** | `TASK-563`; Kafka production được duyệt |
| **Blocks** | Sự kiện liên plugin tin cậy; cache invalidation |

## 1. Mục tiêu

Relay outbox sang Kafka với retry/backoff, DLQ và consumer idempotent; không mất sự kiện khi broker down.

## 2. Phạm vi dự kiến

| Đường dẫn | Nội dung |
| :--- | :--- |
| `src/backend/src/main/java/.../eventhub/` | Relay worker, retry scheduler, DLQ producer |
| `src/backend/src/main/resources/application*.properties` | Kafka topic/retry/DLQ config |
| `docker-compose.yml` | Profile Kafka tối thiểu; không bật mặc định |
| `docs/07_deployment_guides/` | Runbook replay DLQ, retention |

## 3. Tiêu chí hoàn thành

- [ ] Relay gửi đúng topic, key theo tenant/aggregate.
- [ ] Retry có backoff; sau ngưỡng chuyển DLQ, không mất message.
- [ ] Consumer idempotent theo event ID; xử lý trùng không gây sai dữ liệu.
- [ ] Có metric outbox pending/age, retry, DLQ.
- [ ] Replay DLQ có script/runbook; không sửa tay dữ liệu production.
- [ ] Test với Kafka thật; local chỉ bật profile khi cần.

## 4. Kiểm chứng

- Test broker down/up, retry, DLQ, replay; ghi kết quả.
- Kiểm tra tenant key không rò dữ liệu; ghi baseline.

## 5. Ghi chú

- Kafka optional ở dev; production cần quyết định tại CONF.
- Không dùng outbox làm analytics store.

## 6. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | PM tạo task roadmap từ FEAT-58 | PM |
