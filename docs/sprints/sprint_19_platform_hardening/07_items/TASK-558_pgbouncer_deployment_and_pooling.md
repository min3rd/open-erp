# TASK-558: PgBouncer, transaction pooling và vận hành kết nối PostgreSQL

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `TASK-558` |
| **Thuộc Feature** | [FEAT-55](./FEAT-55_read_write_datasource_pgbouncer.md) |
| **Sprint** | Sprint 19 — `sprint_19_platform_hardening` |
| **Loại** | Infra / Database pooling |
| **Mức độ** | `High` |
| **Trạng thái** | `Done (QA)` — TR-S19-001 1.3 PASS; PgBouncer pooling (2026-12-07) |
| **Tranche** | 1 |
| **Owner** | Developer Agent (infra/backend) |
| **Reviewer** | Architect; QA/QC; PM |
| **Nguồn** | [FEAT-55](./FEAT-55_read_write_datasource_pgbouncer.md); [CONF-S19-001](../04_confirmation/01_CONF-S19-001_sprint_19_scope_and_ac.md); [ADR-S19-002](../05_solutions/04_ADR-S19-002_read_write_datasource_pgbouncer.md) (dự kiến) |
| **Depends on** | `TASK-557`; `DES-DB-S19-001` |
| **Blocks** | QA tải; cấu hình production |

## 1. Mục tiêu

Đặt PgBouncer trước PostgreSQL với transaction pooling, cấu hình an toàn cho RLS `SET LOCAL`, có health/metrics và runbook vận hành.

## 2. Phạm vi dự kiến

| Đường dẫn | Nội dung |
| :--- | :--- |
| `docker-compose.yml` / `scripts/` | Profile PgBouncer local, healthcheck, giới hạn RAM |
| `deployments/k8s/` | Deployment/Service/ConfigMap/Secret cho PgBouncer |
| `docs/07_deployment_guides/` | Hướng dẫn cấu hình, pool size, sự cố |
| `src/backend/src/main/resources/application*.properties` | Trỏ datasource qua PgBouncer |

## 3. Tiêu chí hoàn thành

- [ ] PgBouncer chạy được ở local qua profile tối giản; không bắt buộc bật mặc định.
- [ ] `pool_mode=transaction`; `SET LOCAL` hoạt động đúng với RLS.
- [ ] Cấu hình pool size/timeout hợp lý; có healthcheck và metrics.
- [ ] K8s manifest có resource limits/requests, secret không hardcode.
- [ ] Runbook: quá tải, connection storm, pool exhaustion, failover primary/replica.
- [ ] Test backend qua PgBouncer PASS; không rò tenant GUC.

## 4. Kiểm chứng

- Chạy backend qua PgBouncer + PostgreSQL thật; chạy lại test RLS `TASK-556`.
- Kiểm tra `SHOW POOLS`, `SHOW STATS`; log lỗi khi pool cạn.
- Ghi baseline/lệnh/kết quả vào handoff.

## 5. Ghi chú

- Không dùng session pooling nếu vi phạm mục tiêu scale; nếu phải dùng, Architect phải ghi lý do.
- Không đưa mật khẩu vào manifest plaintext; dùng Secret.

## 6. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | PM tạo task từ FEAT-55 | PM |
