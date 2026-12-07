# FEAT-58: Transactional Outbox, Kafka retry/DLQ và vô hiệu hóa cache tập trung

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `FEAT-58` |
| **Sprint** | Sprint 19 — `sprint_19_platform_hardening` |
| **Loại** | Feature / Eventing & consistency |
| **Mức độ** | `High` |
| **Trạng thái** | `Done (QA)` — TR-S19-001 1.3 PASS; BUG-301 Resolved; Kafka production/retention/DLQ/metrics PASS (2026-12-07) |
| **Tranche** | 2 |
| **Owner** | Developer Agent (backend/platform) khi mở khóa |
| **Reviewer** | Architect; QA/QC; PM |
| **Nguồn** | Goal Chủ dự án 2026-12-06, nhóm G4; [RAW-S19-001](../01_raw_notes/01_RAW-S19-001_platform_hardening_requirements.md); [ANL-S19-001](../02_analysis/01_ANL-S19-001_platform_hardening_analysis.md); [CONF-S19-001](../04_confirmation/01_CONF-S19-001_sprint_19_scope_and_ac.md); [SOL-S19-002](../05_solutions/02_SOL-S19-002_tranche_2_3_roadmap.md) |
| **AC liên quan** | `AC-S19-13`, `AC-S19-14`, `AC-S19-15`, `AC-S19-16` |
| **Depends on** | Tranche 1 QA Pass; quyết định Kafka production tại `CONF-S19-001` |
| **Blocks** | `TASK-563`, `TASK-564`, `TASK-565`; độ tin cậy sự kiện liên plugin |

## 1. Mục tiêu

Loại bỏ ghi ngoài transaction và stale cache: side effect như OTP/email/sự kiện plugin được ghi vào outbox cùng transaction DB, relay qua Kafka có retry/DLQ/idempotency; cache plugin được vô hiệu hóa qua sự kiện chuẩn từ `plugin-sdk`.

## 2. Phạm vi

- Bảng outbox, publisher ghi cùng transaction; relay worker/batch.
- Kafka producer, retry có backoff, DLQ, idempotent consumer, message key theo tenant.
- Contract sự kiện cache invalidation phát từ Gateway qua `plugin-sdk`.
- Chuyển OTP/email/sự kiện phụ ra khỏi transaction hiện tại theo mẫu outbox hoặc after-commit có kiểm soát.

## 3. Không thuộc phạm vi

- Kafka Streams/analytics nâng cao.
- Thay đổi nội dung email/OTP.
- Cache cục bộ trong trình duyệt.

## 4. Task con

| Task | Nội dung | Trạng thái |
| :--- | :--- | :--- |
| [TASK-563](./TASK-563_transactional_outbox_schema_publisher.md) | Outbox schema, publisher cùng transaction, migration | To Do |
| [TASK-564](./TASK-564_kafka_relay_retry_dlq_idempotency.md) | Kafka relay, retry/backoff, DLQ, idempotency | To Do |
| [TASK-565](./TASK-565_plugin_sdk_cache_invalidation_events.md) | Contract cache invalidation trong `plugin-sdk` | To Do |

## 5. Tiêu chí hoàn thành

- [ ] Không còn side effect nghiệp vụ quan trọng ghi ngoài transaction DB mà không có outbox/after-commit.
- [ ] Sự kiện không mất khi Kafka tạm down; retry và DLQ có thể vận hành.
- [ ] Consumer idempotent; message có tenant key và không rò chéo tenant.
- [ ] Plugin nhận sự kiện invalidation qua SDK, không tự quản lý cache rời rạc.
- [ ] Có test PostgreSQL/Redis/Kafka thật và runbook replay DLQ.

## 6. Rủi ro

- Kafka là dịch vụ nặng; local dev chỉ bật profile khi cần.
- Outbox relay sai có thể gửi trùng; cần idempotency.
- Chuyển OTP/email có thể ảnh hưởng luồng đăng ký/đăng nhập; cần test hồi quy.

## 7. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | PM tạo FEAT roadmap từ goal Chủ dự án | PM |
