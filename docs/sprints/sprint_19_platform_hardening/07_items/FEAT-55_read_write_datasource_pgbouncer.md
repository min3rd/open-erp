# FEAT-55: Tách Read/Write datasource và PgBouncer cho PostgreSQL

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `FEAT-55` |
| **Sprint** | Sprint 19 — `sprint_19_platform_hardening` |
| **Loại** | Feature / Data access scale-out |
| **Mức độ** | `High` |
| **Trạng thái** | `Done (QA)` — TR-S19-001 1.3 PASS; read/write + PgBouncer; 0 High (2026-12-07) |
| **Tranche** | 1 |
| **Owner** | Developer Agent (backend/infra) |
| **Reviewer** | Architect; QA/QC; PM |
| **Nguồn** | Goal Chủ dự án 2026-12-06, nhóm G2; [RAW-S19-001](../01_raw_notes/01_RAW-S19-001_platform_hardening_requirements.md); [ANL-S19-001](../02_analysis/01_ANL-S19-001_platform_hardening_analysis.md); [CONF-S19-001](../04_confirmation/01_CONF-S19-001_sprint_19_scope_and_ac.md); [ADR-S19-002](../05_solutions/04_ADR-S19-002_read_write_datasource_pgbouncer.md) |
| **AC liên quan** | `AC-S19-05`, `AC-S19-06`, `AC-S19-07` |
| **Depends on** | `CONF-S19-001`; `SOL-S19-001`; `ADR-S19-002`; `DES-DB-S19-001` |
| **Blocks** | `TASK-557`, `TASK-558`; `FEAT-56` (dùng chung routing registry) |

## 1. Mục tiêu

Giảm tải single-primary bằng cách tách luồng đọc sang read-replica có kiểm soát, đặt PgBouncer phía trước PostgreSQL, và bảo đảm ngữ nghĩa read-after-write không bị phá vỡ.

## 2. Phạm vi

- Cấu hình Quarkus datasource read/write riêng; cơ chế chọn datasource tường minh theo use case, không dựa vào annotation transaction mặc định.
- PgBouncer transaction pooling cho ứng dụng; xử lý `SET LOCAL`, prepared statement và session state.
- Health/readiness, metrics, timeout, retry/fallback khi replica lag hoặc replica down.
- Quy tắc read-after-write: request ghi xong đọc từ primary trong cửa sổ nhất quán; các màn hình chấp nhận eventual consistency phải khai báo.

## 3. Không thuộc phạm vi

- Database-per-Tenant (`FEAT-56`).
- Tối ưu câu truy vấn nghiệp vụ từng plugin.
- Kafka/outbox (`FEAT-58`).

## 4. Task con

| Task | Nội dung | Trạng thái |
| :--- | :--- | :--- |
| [TASK-557](./TASK-557_quarkus_read_write_datasource.md) | Quarkus read/write datasource + routing + consistency guard | Blocked |
| [TASK-558](./TASK-558_pgbouncer_deployment_and_pooling.md) | PgBouncer Docker/K8s, pooling, health/metrics | Blocked |

## 5. Tiêu chí hoàn thành

- [ ] Có datasource read/write riêng, cấu hình qua `@ConfigProperty`, không hardcode URL.
- [ ] Luồng đọc chấp nhận replica được khai báo rõ; luồng cần nhất quán mạnh dùng primary.
- [ ] PgBouncer transaction pooling chạy với RLS `SET LOCAL`; không rò tenant context giữa connection.
- [ ] Khi replica lag/down, hệ thống degrade có kiểm soát và có cảnh báo.
- [ ] Có test tích hợp PostgreSQL thật + đo latency trước/sau.

## 6. Rủi ro và phụ thuộc

- Transaction pooling không hỗ trợ session-level `SET`; phải dùng `SET LOCAL` trong transaction.
- Replica lag có thể gây đọc dữ liệu cũ; cần fallback primary cho luồng nhạy cảm.
- Chi phí vận hành PgBouncer; cần quyết định managed/self-hosted tại CONF.

## 7. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | PM tạo FEAT từ goal Chủ dự án | PM |
