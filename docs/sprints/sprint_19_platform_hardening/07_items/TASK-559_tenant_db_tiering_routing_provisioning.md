# TASK-559: Phân hạng tenant, registry định tuyến và provisioning database riêng

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `TASK-559` |
| **Thuộc Feature** | [FEAT-56](./FEAT-56_database_per_tenant_large.md) |
| **Sprint** | Sprint 19 — `sprint_19_platform_hardening` |
| **Loại** | Backend / Multi-tenant provisioning |
| **Mức độ** | `Medium` |
| **Trạng thái** | `Done (QA)` — TR-S19-001 1.3 G2 PASS; JPA/EntityManager DBT routing + provisioning + fail-closed; 5 job nền đã bọc `TenantJpaContext` + test 14/14 (2026-12-07) |
| **Tranche** | 3 |
| **Owner** | Developer Agent (backend/infra) khi mở khóa |
| **Reviewer** | Architect; QA/QC; PM |
| **Nguồn** | [FEAT-56](./FEAT-56_database_per_tenant_large.md); [SOL-S19-002](../05_solutions/02_SOL-S19-002_tranche_2_3_roadmap.md) (dự kiến) |
| **Depends on** | `FEAT-56`; Tranche 2 QA Pass; quyết định ngưỡng tenant lớn |
| **Blocks** | `TASK-560`; chuyển tenant lớn sang DB riêng |

## 1. Mục tiêu

Xác định tiêu chí tenant lớn, lưu registry định tuyến shared/dedicated, và provision database/role riêng có migration an toàn.

## 2. Phạm vi dự kiến

| Đường dẫn | Nội dung |
| :--- | :--- |
| `src/backend/src/main/java/com/vn9melody/openerp/core/tenant/` | Tiering, routing registry, tenant DB descriptor |
| `src/backend/src/main/resources/db/migration/` | Bảng/registry metadata; không trộn dữ liệu tenant |
| `scripts/` hoặc `tools/` | Provision/migrate/rollback dedicated DB |
| `deployments/k8s/` | Secret/config cho DB riêng nếu cần |

## 3. Tiêu chí hoàn thành

- [ ] Tiêu chí tiering được Chủ dự án duyệt và ghi trong CONF/ADR.
- [ ] Registry định tuyến có kiểm soát, không tin tenant ID client; fail closed nếu thiếu.
- [ ] Provision DB/role riêng chạy idempotent; migration `up/down` có kiểm chứng.
- [ ] Chuyển tenant mẫu từ shared sang dedicated thành công, rollback được.
- [ ] RLS vẫn bật nếu DB riêng dùng chung cluster; audit platform access.
- [ ] Không phá vỡ Entity Registry/plugin schema.

## 4. Kiểm chứng

- Diễn tập provision + migrate + rollback trên PostgreSQL thật với dữ liệu mẫu.
- So sánh dữ liệu trước/sau; test tenant isolation; ghi runbook.

## 5. Ghi chú

- Không tự động chuyển toàn bộ tenant; chỉ tenant được chọn.
- Không đưa credential DB vào repo.

## 6. Triển khai Developer (2026-12-07)

| Hạng mục | Nội dung |
| :--- | :--- |
| Baseline | `e6be3e9d` + working tree Sprint 19 (2026-12-07), không commit |
| Files | `core/tenancy/*`; `core/datasource/TenantDatasourceResolver.java`; `modules/eventhub/{outbox,service}/*Relay*`; `application.properties`; `pom.xml`; `src/test/java/.../core/tenancy/*`; `scripts/ops/tenant-db-ops.mjs` |
| Routing JPA | Hibernate `DATABASE` multitenancy: `HibernateTenantResolver` + `HibernateTenantConnectionResolver`; sentinel `__shared__` cho platform/job; registry đọc qua pool metadata riêng (`TenantDatabaseRegistryReader`) |
| Dedicated pool | `DedicatedTenantDatasourceFactory` tạo Agroal pool theo tenant với Narayana, cache/evict theo `(jdbcUrl, secretRef)`, không log credential |
| Fail-closed | Tenant id sai, registry `DEDICATED` không `ACTIVE`, thiếu URL/secret → `SQLException`; không fallback shared khi `dedicated.enabled=true`; `enabled=false` là rollback switch |
| Background job | `TenantJpaContext.withPlatformContext`/`withTenant` bọc job eventhub; profile `dedicated-jpa` opt-in để không phá 5 job ngoài write scope chưa được bọc |
| Provision | `TenantDatabaseProvisioner` tạo database vật lý + Flyway `classpath:db/migration` + health check, idempotent |
| Ops | `scripts/ops/tenant-db-ops.mjs` (provision/backup/restore/health) |
| Tài liệu | [ADR-S19-005](../05_solutions/07_ADR-S19-005_database_per_tenant_jpa_routing.md) — Developer implementation note, Architect review Pending |
| Test | `TenantJpaRoutingTest`, `TenantDatabaseProvisioningTest` trên PostgreSQL thật (`openerp_test`, `openerp_tenant_jpa`, `openerp_tenant_jpa_probe`) |
| Evidence | `08_testing/evidence/s19-tr13-g2-*.log` |
| Full suite | `mvn -f src/backend/pom.xml clean test` — **316 tests, 0 failures, 0 errors, 1 skipped, BUILD SUCCESS** (31:01, 2026-12-07); log `s19-tr13-full-suite-clean-20261207.log`. Test skip có điều kiện: `OciRegistryClientTest` cần registry:2 cục bộ. |

### 6.1. Rủi ro/giới hạn

- **Multitenancy là opt-in `dedicated-jpa`:** mặc định tắt để giữ nguyên bộ test mặc định (316 test sau khi bổ sung G2/G4) và background job. Trước khi bật production phải bọc request context cho 5 job ngoài write scope (`AuditMaintenanceJob`, `ImpersonationTimeoutJob`, `TenantLifecycleJob`, `PluginOperationRecoveryJob`, `WorkflowSlaScanJob`) — nếu không Hibernate ném "no tenant identifier specified" mỗi chu kỳ. Hai job eventhub đã bọc.
- Test JPA routing chạy dưới `@TestProfile` bật `quarkus.hibernate-orm.multitenant=DATABASE`.
- JPA trên DB riêng phải chạy trong JTA transaction để set GUC; query ngoài transaction không thấy dữ liệu (RLS fail-closed).
- Provider cache theo tenant id nhưng đọc lại registry mỗi lần lấy connection; tier đổi có hiệu lực sau TTL cache (mặc định 30s).
- Tenant `DEDICATED` cần row `tenants` ở cả DB shared (FK registry) và DB riêng; cutover phải đồng bộ.
- `TenantDatabaseProvisioner` chưa có endpoint/CLI admin chính thức; runbook hiện gọi qua job/ops. Không thêm API contract mới trong sprint này.
- Secret resolver mới hỗ trợ `secret://env/<VAR>` + fallback dev; tích hợp secret manager production thuộc TASK-560/DevOps.
- Full suite chỉ xanh trên `openerp_test` sạch. DB test cũ còn policy legacy `pol_event_outbox_tenant_read/write` (BUG-301 upgrade path) làm `OutboxRlsIsolationTest` fail và gây boot timeout; đã reset DB test và chạy `clean test`. `V10.2.1__event_outbox_rls_policy_cleanup.sql` do owner BUG-301 bổ sung, không thuộc write scope G2. Log trước reset: `08_testing/evidence/s19-tr13-full-suite-prereset-20261207.log`.

## 7. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | PM tạo task roadmap từ FEAT-56 | PM |
| 0.2 | 2026-12-07 | Developer: triển khai routing JPA/DATABASE, dedicated pool, provisioning, fail-closed, test PostgreSQL thật; chuyển In Review (QA pending) | Developer handoff |
| 0.3 | 2026-12-07 | Developer: xác nhận full suite sạch 316 test sau khi reset `openerp_test` và áp V10.2.1; ghi nhận giới hạn môi trường/upgrade path | Developer handoff |
| 0.4 | 2026-12-07 | QA TR-S19-001 1.3: G2 PASS — `TenantJpaRoutingTest` 5/5 + `TenantDatabaseProvisioningTest` 1/1, resolver/connection provider, dedicated pool, Flyway provision, fail-closed; chuyển `Done (QA)`, giữ backlog bọc context 5 job trước production | QA/QC; evidence `s19-tr13-g2-jpa-routing-optin-20261207.log`, `s19-tr13-g2-jpa-routing-20261207.log` |
| 0.5 | 2026-12-07 | Production-readiness: bọc `TenantJpaContext` cho 5 job nền (`AuditMaintenanceJob`, `ImpersonationTimeoutJob`, `TenantLifecycleJob`, `PluginOperationRecoveryJob`, `WorkflowSlaScanJob`) + `BackgroundJobTenantContextTest` 7/7 và job tests 7/7, tổng 14/14 PASS trên PostgreSQL thật; `%dedicated-jpa` vẫn opt-in, dashboard/restore staging giữ Sprint 20 | Developer handoff; `s19-tr14-g2-jobs-20261207.log`; QA TR 1.4 pending |
