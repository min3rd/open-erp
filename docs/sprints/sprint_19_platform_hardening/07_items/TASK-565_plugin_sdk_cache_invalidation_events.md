# TASK-565: Contract vô hiệu hóa cache tập trung trong `plugin-sdk`

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `TASK-565` |
| **Thuộc Feature** | [FEAT-58](./FEAT-58_outbox_kafka_cache_invalidation.md) |
| **Sprint** | Sprint 19 — `sprint_19_platform_hardening` |
| **Loại** | SDK / Cache consistency |
| **Mức độ** | `High` |
| **Trạng thái** | `Done (QA)` — TR-S19-001 1.3 PASS; cache invalidation events (2026-12-07) |
| **Tranche** | 2 |
| **Owner** | Developer Agent (plugin SDK) khi mở khóa |
| **Reviewer** | Architect; QA/QC |
| **Nguồn** | [FEAT-58](./FEAT-58_outbox_kafka_cache_invalidation.md); [SOL-S19-002](../05_solutions/02_SOL-S19-002_tranche_2_3_roadmap.md) (dự kiến) |
| **Depends on** | `TASK-563`; `TASK-564` |
| **Blocks** | Plugin dùng cache thống nhất; tránh stale |

## 1. Mục tiêu

Định nghĩa trong `plugin-sdk` contract nhận sự kiện vô hiệu hóa cache do Gateway phát, để plugin không tự quản lý cache rời rạc.

## 2. Phạm vi dự kiến

| Đường dẫn | Nội dung |
| :--- | :--- |
| `plugins/sdk/src/main/java/` | Interface/annotation/key cho cache invalidation |
| `plugins/sdk/src/main/proto/` | Event contract nếu dùng gRPC/Kafka |
| `plugins/*/src/main/java/` | Consumer mẫu; migration dần |
| `docs/08_developer_guides/` | Hướng dẫn plugin dùng cache đúng |

## 3. Tiêu chí hoàn thành

- [ ] Contract event có tenant, cache namespace/key, version, idempotency.
- [ ] SDK cung cấp API đăng ký invalidation; plugin không cần tự parse message.
- [ ] Plugin mẫu dùng contract; cache cũ bị xóa đúng phạm vi.
- [ ] Không rò dữ liệu tenant qua cache key.
- [ ] Tài liệu và test tích hợp PASS.

## 4. Kiểm chứng

- Chạy 2 plugin mẫu; thay đổi dữ liệu ở một plugin, xác nhận cache bên kia invalidated.
- Kiểm tra key có tenant; ghi baseline.

## 5. Ghi chú

- Không thay thế cache Redis hiện hữu trong một lần; migration theo plugin.
- Không đưa logic nghiệp vụ vào SDK.

## 6. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | PM tạo task roadmap từ FEAT-58 | PM |
