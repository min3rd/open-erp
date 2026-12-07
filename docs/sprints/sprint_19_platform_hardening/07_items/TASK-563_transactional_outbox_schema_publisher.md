# TASK-563: Transactional Outbox — schema, publisher và migration

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `TASK-563` |
| **Thuộc Feature** | [FEAT-58](./FEAT-58_outbox_kafka_cache_invalidation.md) |
| **Sprint** | Sprint 19 — `sprint_19_platform_hardening` |
| **Loại** | Backend / Eventing |
| **Mức độ** | `High` |
| **Trạng thái** | `Done (QA)` — TR-S19-001 1.3 PASS; transactional outbox schema/publisher; BUG-301 Resolved (2026-12-07) |
| **Tranche** | 2 |
| **Owner** | Developer Agent (backend/platform) khi mở khóa |
| **Reviewer** | Architect; QA/QC |
| **Nguồn** | [FEAT-58](./FEAT-58_outbox_kafka_cache_invalidation.md); [SOL-S19-002](../05_solutions/02_SOL-S19-002_tranche_2_3_roadmap.md) (dự kiến) |
| **Depends on** | `FEAT-58`; Tranche 1 QA Pass |
| **Blocks** | `TASK-564`; side effect nhất quán |

## 1. Mục tiêu

Thêm bảng outbox và publisher ghi sự kiện trong cùng transaction DB, làm nguồn cho relay Kafka.

## 2. Phạm vi dự kiến

| Đường dẫn | Nội dung |
| :--- | :--- |
| `src/backend/src/main/resources/db/migration/` | Bảng `event_outbox` (tenant_id, aggregate, type, payload, status, attempts, timestamps) |
| `src/backend/src/main/java/.../eventhub/` | Publisher/service ghi outbox |
| `src/backend/src/main/java/.../iam/service/` | Chuyển side effect OTP/email/sự kiện phụ sang outbox/after-commit |
| `src/backend/src/test/java/` | Test transaction rollback không để lại outbox |

## 3. Tiêu chí hoàn thành

- [ ] Outbox ghi cùng transaction nghiệp vụ; rollback DB thì không có outbox.
- [ ] Payload có tenant_id, event type, idempotency key, occurred_at.
- [ ] Có index cho relay (status, next_attempt_at); không quét toàn bảng.
- [ ] Không log nội dung nhạy cảm (OTP/mật khẩu).
- [ ] Side effect OTP/email không còn gửi trước khi transaction commit nếu thuộc phạm vi.
- [ ] Test PostgreSQL thật PASS.

## 4. Kiểm chứng

- Test rollback/commit; kiểm tra outbox rows; test tenant isolation.
- Chạy migration trên dữ liệu hiện hữu; có rollback.

## 5. Ghi chú

- Không thay đổi nội dung email/OTP.
- Outbox relay thuộc TASK-564.

## 6. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | PM tạo task roadmap từ FEAT-58 | PM |
