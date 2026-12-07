# TASK-560: Vận hành database riêng — backup, restore, health và quan sát

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `TASK-560` |
| **Thuộc Feature** | [FEAT-56](./FEAT-56_database_per_tenant_large.md) |
| **Sprint** | Sprint 19 — `sprint_19_platform_hardening` |
| **Loại** | Infra / Operations |
| **Mức độ** | `Medium` |
| **Trạng thái** | `Done (QA)` — TR-S19-001 1.3 G2 PASS; backup/restore/health/metrics local trên PostgreSQL thật; dashboard + restore staging production là backlog Sprint 20 (2026-12-07) |
| **Tranche** | 3 |
| **Owner** | Developer Agent (infra) khi mở khóa |
| **Reviewer** | Architect; QA/QC; PM |
| **Nguồn** | [FEAT-56](./FEAT-56_database_per_tenant_large.md); [SOL-S19-002](../05_solutions/02_SOL-S19-002_tranche_2_3_roadmap.md) (dự kiến) |
| **Depends on** | `TASK-559` |
| **Blocks** | Vận hành production tenant lớn |

## 1. Mục tiêu

Bảo đảm database riêng của tenant lớn có backup/restore, health/readiness, metrics và runbook sự cố.

## 2. Phạm vi dự kiến

| Đường dẫn | Nội dung |
| :--- | :--- |
| `deployments/k8s/` | Backup job/CronJob, health probe, resource limits |
| `scripts/` | Backup/restore/verify drill |
| `docs/07_deployment_guides/` | Runbook dedicated DB |
| `src/backend/src/main/java/.../platform/service/` | Health/metrics cho DB riêng |

## 3. Tiêu chí hoàn thành

- [ ] Backup định kỳ và restore drill thành công trên DB riêng.
- [ ] Health/readiness phản ánh DB riêng; alert khi lỗi/lag.
- [ ] Metrics dung lượng, connection, latency, lỗi.
- [ ] Runbook failover/restore/rollback; không mất dữ liệu.
- [ ] Không lộ credential trong log/docs.

## 4. Kiểm chứng

- Chạy backup/restore drill trên môi trường staging; ghi thời gian và kết quả.
- Kiểm tra health endpoint/alert; ghi baseline.

## 5. Ghi chú

- Chi phí hạ tầng cần được duyệt cùng Chủ dự án.
- Không bật backup job nặng trong local dev mặc định.

## 6. Triển khai Developer (2026-12-07)

| Hạng mục | Nội dung |
| :--- | :--- |
| Baseline | `e6be3e9d` + working tree Sprint 19 (2026-12-07), không commit |
| Files | `core/tenancy/TenantDedicatedDatabaseHealthCheck.java`, `DedicatedTenantDatasourceFactory.java`; `scripts/ops/tenant-db-ops.mjs`; `application.properties` |
| Backup/restore | `scripts/ops/tenant-db-ops.mjs`: `pg_dump --format=custom`, `pg_restore --clean --if-exists`, idempotent; không in credential |
| Health | `TenantDedicatedDatabaseHealthCheck` nhóm `/q/health/tenant-databases`; chỉ probe tenant `ACTIVE DEDICATED`; không làm mất readiness toàn instance |
| Metrics | Micrometer: `openerp.tenant_db.pool_created`, `connection_failures`, `health_failures`, gauge `pools.active`; pool cache/health có timeout |
| Provision health | `TenantDatabaseProvisioner.healthCheck` kiểm `SELECT 1` + không có migration fail |
| Evidence | `08_testing/evidence/s19-tr13-g2-db-ops.log` |
| Full suite | `mvn -f src/backend/pom.xml clean test` — **316 tests, 0 failures, 0 errors, 1 skipped, BUILD SUCCESS** (31:01, 2026-12-07); log `s19-tr13-full-suite-clean-20261207.log`. Health group và datasource factory load trong suite; 1 skip có điều kiện ở `OciRegistryClientTest` (registry:2 cục bộ). |

### 6.1. Phần còn mở/backlog (đã chấp nhận trong TR 1.3)

- Dashboard dung lượng/connection/latency đầy đủ theo tenant và alert production chưa dựng (phụ thuộc Prometheus/Grafana ngoài repo).
- Chưa chạy restore drill trên staging/production; mới chạy backup/restore local trên PostgreSQL thật.
- Secret manager production (Vault/K8s Secret) chưa tích hợp; hiện `secret://env/<VAR>` + fallback dev.
- Runbook failover/restore production thuộc `docs/07_deployment_guides/` và cần DevOps duyệt.
- Full suite 316 test PASS ngày 2026-12-07 xác nhận health/metrics load được; chưa có dashboard Prometheus/Grafana thật và chưa diễn tập restore trên staging.

## 7. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | PM tạo task roadmap từ FEAT-56 | PM |
| 0.2 | 2026-12-07 | Developer: script backup/restore/health, health group, metrics cơ bản; còn dashboard/runbook production | Developer handoff |
| 0.3 | 2026-12-07 | Developer: xác nhận full suite sạch 316 test; ghi nhận dashboard/staging drill vẫn mở | Developer handoff |
| 0.4 | 2026-12-07 | QA TR-S19-001 1.3: G2 PASS — backup/restore local, health group `/q/health/tenant-databases`, metrics/pool cache load trong suite; chuyển `Done (QA)` với backlog dashboard + restore staging production | QA/QC; evidence `s19-tr13-g2-db-ops.log`, `s19-tr13-full-suite-clean-20261207.log` |
