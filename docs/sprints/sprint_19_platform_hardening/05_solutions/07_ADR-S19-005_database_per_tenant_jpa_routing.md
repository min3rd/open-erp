# ADR-S19-005 — Database-per-Tenant cho JPA/EntityManager và Kafka production

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | ADR-S19-005 / Architecture Decision Record / Sprint 19 (`sprint_19_platform_hardening`) |
| Trạng thái / phiên bản / cập nhật | Proposed — implementation note bởi Developer / 0.1 / 2026-12-07 |
| Owner / reviewer | `sdlc-developer` (implementation note) / `sdlc-architect` review bắt buộc trước khi chuyển Accepted |
| Đầu vào | [FEAT-56](../07_items/FEAT-56_database_per_tenant_large.md); [TASK-559](../07_items/TASK-559_tenant_db_tiering_routing_provisioning.md); [TASK-560](../07_items/TASK-560_dedicated_db_ops_backup_health.md); [ADR-S19-002](./04_ADR-S19-002_read_write_datasource_pgbouncer.md); [DES-DB-S19-001](../06_designs/db/01_DES-DB-S19-001_rls_tenant_base_entity.md); [IMP-S19-001](./07_IMPLEMENTATION_BASELINE-S19-001.md) mục 3.6; baseline `e6be3e9d` |
| Đọc tiếp | [TR-S19-001](../08_testing/02_TR-S19-001_platform_hardening_qa.md); evidence `s19-tr13-g2-*.log`, `s19-tr13-g4-*.log` |

> [!IMPORTANT]
> Đây là **ghi chú triển khai của Developer**, không phải quyết định đã được Architect phê duyệt. Nội dung ghi lại phương án routing đã code/test trong Sprint 19 để Architect review; các giới hạn bên dưới phải được xác nhận trước khi dùng cho production tenant lớn.

## 1. Bối cảnh

`IMP-S19-001` mục 3.6 yêu cầu tenant `DEDICATED` dùng datasource riêng do `DedicatedTenantDatasourceFactory` cấp, cache theo tenant, có migration/health riêng. Baseline `e6be3e9d` mới chỉ có `TenantDatasourceResolver` trả JDBC URL từ registry; chưa có đường định tuyến cho JPA/Panache, trong khi:

- Toàn bộ Core dùng **một persistence unit** mặc định; platform job, auth/bootstrap và nhiều test chạy **không có request context**.
- Quarkus 3.15.1 hỗ trợ Hibernate ORM multitenancy `DATABASE` qua hai bean `io.quarkus.hibernate.orm.runtime.tenant.TenantResolver` và `TenantConnectionResolver`. `TenantConnectionResolver.resolve(tenantId)` trả Hibernate `ConnectionProvider`, và Quarkus cache provider theo tenant id.
- `HibernateCurrentTenantIdentifierResolver` của Quarkus chỉ gọi `TenantResolver` khi **CDI request context đang active**; ngoài request context nó trả `null`, rồi Hibernate dùng `TenantResolver.getDefaultTenantId()` cho "any connection".

## 2. Quyết định

### 2.1. Bật Hibernate DATABASE multitenancy trên PU mặc định (opt-in `dedicated-jpa`)

`quarkus.hibernate-orm.multitenant=DATABASE` chỉ bật trong profile `%dedicated-jpa`
(`-Dquarkus.profile=dedicated-jpa` hoặc `QUARKUS_PROFILE=dedicated-jpa`); mặc định
tắt để không phá background job chưa được bọc request context (xem mục 4). Khi bật,
hai bean sau được dùng:

| Bean | Vai trò |
| :--- | :--- |
| `HibernateTenantResolver` | Trả UUID tenant từ `TenantRequestContext`/`TenantJpaContext`; không có tenant → sentinel `__shared__`. |
| `HibernateTenantConnectionResolver` | Trả `RoutingConnectionProvider` theo tenant id; provider **động**, mỗi lần lấy connection đọc lại registry (cache ngắn). |

- Sentinel `__shared__` không phải UUID nên không thể trùng tenant id; nó ánh xạ về datasource mặc định (`write`).
- Platform/auth/bootstrap/job không có tenant tiếp tục dùng shared datasource như trước; đây là lý do không dùng nullable tenant id của Hibernate.
- HTTP tenant request đã có request context do `TenantGucFilter` mở; filter vẫn là chốt fail-closed `TENANT_CONTEXT_REQUIRED`.
- Job/test không có request context dùng `TenantJpaContext.withTenant(tenantId, work)` — helper này activate request context, gán tenant, chạy work, rồi phục hồi context.
- **Quan trọng:** Quarkus `HibernateCurrentTenantIdentifierResolver` trả `null` khi CDI request context **không active**, và Hibernate 6.6 ném `SessionFactory configured for multi-tenancy, but no tenant identifier specified` trước khi gọi connection resolver. Vì vậy toàn bộ Hibernate access phải có request context.
- `TenantJpaContext.withPlatformContext`/`withTenant` activate request context cho job/test. Hai job eventhub (`OutboxRelayJob`, `PluginEventRelayJob`) đã được bọc tường minh. Các job còn lại (`AuditMaintenanceJob`, `ImpersonationTimeoutJob`, `TenantLifecycleJob`, `PluginOperationRecoveryJob`, `WorkflowSlaScanJob`) nằm ngoài write scope Sprint 19 và **phải được bọc tương tự trước khi bật profile `dedicated-jpa` ở production**; nếu không chúng sẽ log `no tenant identifier specified` mỗi chu kỳ.
- CDI `@Decorator` trên `io.vertx.core.Vertx` đã thử nhưng **không áp dụng** cho synthetic Vertx bean của Quarkus, nên không dùng làm cơ chế toàn cục.

### 2.2. Registry và datasource riêng

| Thành phần | Hành vi |
| :--- | :--- |
| `TenantDatabaseRegistryReader` | Đọc `tenant_database_registry` bằng **pool metadata riêng** (auto-commit, không tham gia JTA) để không enlist thêm connection vào transaction đang mở; cache TTL `openerp.datasource.dedicated.registry-cache-seconds` (mặc định 30s). |
| `TenantDatasourceResolver` | Chuyển sang dùng reader trên; không còn query registry bằng `EntityManager` (tránh registry bị route sang DB riêng). |
| `DedicatedTenantDatasourceFactory` | Tạo `AgroalDataSource` theo tenant với `NarayanaTransactionIntegration`, `prepareThreshold=0`; cache theo `(jdbcUrl, secretRef)`; đóng pool khi đổi tier/URL hoặc tenant `DISABLED`. |
| `TenantSecretResolver` | `secret://env/<VAR>` chứa `username:password`; `secret://openerp/dedicated/<tenant>` fallback dev/test từ config. Không log giá trị; `Credentials.toString()` redacted. |
| GUC trên DB riêng | Khi lấy connection trong JTA transaction, set `app.current_tenant_id` + `app.tenant_id` bằng `set_config(..., true)` và `SET LOCAL ROLE openerp_app` nếu được. Ngoài transaction, không set (RLS fail-closed). |

### 2.3. Fail-closed

| Tình huống | Hành vi |
| :--- | :--- |
| Tenant id không phải UUID / không phải sentinel | `SQLException` từ connection provider; không fallback. |
| Registry `DEDICATED` nhưng `PROVISIONING`/`DISABLED` | `SQLException`; pool bị evict; không dùng shared. |
| Registry `DEDICATED` thiếu URL/secret ref | `SQLException` (ràng buộc CHECK của bảng cũng chặn ghi). |
| `openerp.datasource.dedicated.enabled=false` | Mọi tenant dùng shared — **công tắc rollback có chủ đích**. |
| Thiếu tenant context ở HTTP | `TenantGucFilter` trả `TENANT_CONTEXT_REQUIRED` trước khi query. |
| DB riêng lỗi khi provision | Giữ registry `PROVISIONING`; router từ chối tenant đó. |

### 2.4. Provisioning, health, backup

- `TenantDatabaseProvisioner`: tạo database vật lý qua kết nối admin (`postgres` maintenance DB), chạy Flyway `classpath:db/migration`, health check `SELECT 1` + `flyway_schema_history.success`. Idempotent: database tồn tại → bỏ qua; Flyway chỉ chạy migration còn thiếu.
- `TenantDedicatedDatabaseHealthCheck`: health group `/q/health/tenant-databases`, chỉ probe tenant `ACTIVE DEDICATED`; không làm mất readiness của toàn bộ instance khi một tenant DB lỗi.
- `scripts/ops/tenant-db-ops.mjs`: `provision` (tạo DB vật lý), `backup` (`pg_dump --format=custom`), `restore` (`pg_restore --clean --if-exists`), `health`; idempotent, không in credential.
- `scripts/ops/kafka-topic-provision.mjs`: tạo/alter/verify retention `openerp.events` + `openerp.events.dlq` (G4).

### 2.5. Kafka production (G4 — cùng đợt hardening)

- Producer outbox: `acks=all`, `enable.idempotence=true`, `retries` cấu hình, `max.in.flight <= 5`, `linger.ms` cấu hình.
- Topic retention: `retention.ms`, `retention.bytes`, `cleanup.policy=delete` do script ops hội tụ và verify; giá trị ghi trong `application.properties`.
- Metrics: Micrometer + Prometheus (`/q/metrics`) với counter `openerp.outbox.published`, `.retry`, `.dlq`, `.publish.failures`, gauge `.backlog`, và Kafka client metrics qua `KafkaClientMetrics`.
- Consumer idempotence: giữ `event_consumer_checkpoint (consumer_group, event_id)`; test chứng minh redelivery không tạo checkpoint thứ hai.

## 3. Phương án đã cân nhắc

| Phương án | Kết luận |
| :--- | :--- |
| A. Hibernate `DATABASE` + connection resolver động (chọn) | Ít thay đổi code, tận dụng PU/Panache hiện có, test được trên PostgreSQL thật. |
| B. `search_path` / schema-per-tenant | Loại: không đáp ứng Database-per-Tenant, dễ rò dữ liệu khi quên set. |
| C. SessionFactory riêng mỗi tenant | Loại: bootstrap mapping thủ công, trùng lặp metadata, khó test/rollback. |
| D. Chỉ JDBC route (baseline) | Loại: JPA/Panache vẫn ghi shared, không đáp ứng AC-S19-08. |

## 4. Hệ quả và giới hạn

1. **Không có tenant context = shared** là hành vi có chủ đích cho platform/auth/job. Tenant HTTP vẫn fail-closed tại filter; mã nghiệp vụ tenant không được gọi JPA ngoài `TenantJpaContext`/request context.
2. **JPA trên DB riêng phải chạy trong JTA transaction** để GUC được set. Query ngoài transaction không có GUC; RLS trả 0 dòng (an toàn nhưng có thể gây "rỗng oan" — phải dùng transaction).
2b. **Mọi Hibernate session phải có request context active** (xem 2.1). Job platform phải bọc `TenantJpaContext.withPlatformContext`; job tenant-specific bọc `withTenant`.
2c. **Profile `dedicated-jpa` là điều kiện bật**, không phải mặc định. Bật mặc định khi chưa bọc đủ 5 job ngoài scope sẽ làm job lỗi mỗi chu kỳ.
3. Provider được Hibernate cache theo tenant id, nhưng **quyết định shared/dedicated đọc lại mỗi lần lấy connection**; tier đổi có hiệu lực sau tối đa TTL cache registry (mặc định 30s), không cần restart.
4. Tenant `DEDICATED` cần row `tenants` ở **cả** DB shared (FK registry) và DB riêng (FK nghiệp vụ) trong giai đoạn chuyển đổi; runbook cutover phải copy/đồng bộ row này.
5. Migration DB riêng dùng đúng bộ Flyway Core; nếu tương lai có migration không idempotent/không chạy được ngoài shared cluster, cần tách location.
6. `SecretResolver` hiện hỗ trợ `secret://env/<VAR>` và fallback dev `secret://openerp/dedicated/<tenant>`; production phải dùng env/secret-manager. Chưa tích hợp Vault/K8s Secret API — thuộc TASK-560/DevOps.
7. Health group riêng không tự động làm readiness toàn cục DOWN; monitoring phải alert trên group `tenant-databases`.
8. Metrics dung lượng/connection chi tiết theo từng DB riêng mới ở mức pool cache/health counter; dashboard đầy đủ thuộc TASK-560.

## 5. Rollback

| Bước | Hành động |
| :--- | :--- |
| 1 | Đặt `openerp.datasource.dedicated.enabled=false` (mọi tenant về shared; DB riêng giữ nguyên dữ liệu). |
| 2 | Chuyển registry row về `SHARED` qua runbook; `TenantDatabaseRegistryReader.invalidate(tenantId)`/TTL áp dụng. |
| 3 | Sao lưu DB riêng (`tenant-db-ops.mjs backup`) trước khi thao tác dữ liệu. |
| 4 | Chỉ xóa DB/role sau khi PM/Architect duyệt và đã restore drill thành công. |
| 5 | Nếu connection resolver lỗi: bỏ profile `dedicated-jpa` (JPA quay lại shared như baseline) trong cửa sổ khẩn cấp có phê duyệt. |

## 6. Kiểm chứng (implementation 2026-12-07)

| Kịch bản | Test |
| :--- | :--- |
| Multitenancy bật qua `@TestProfile` (`quarkus.hibernate-orm.multitenant=DATABASE`) | `TenantJpaRoutingTest.DedicatedJpaProfile` |
| Tenant DEDICATED ghi/đọc Role qua Panache trong `openerp_tenant_jpa`; GUC + `current_user=openerp_app` được assert | `TenantJpaRoutingTest.dedicatedTenantWritesAndReadsItsOwnDatabase` |
| Tenant SHARED không thấy dữ liệu DEDICATED | `TenantJpaRoutingTest.sharedTenantKeepsUsingSharedDatabaseAndCannotSeeDedicatedData` |
| Thiếu/sai tenant context fail-closed | `TenantJpaRoutingTest.missingOrInvalidTenantContextFailsClosed` |
| Registry DISABLED fail-closed | `TenantJpaRoutingTest.inactiveDedicatedRegistrationFailsClosed` |
| Provision + Flyway + health idempotent | `TenantDatabaseProvisioningTest` |
| Kafka retention/DLQ/metrics | `OutboxKafkaProductionTest`, `scripts/ops/kafka-topic-provision.mjs` |
| Consumer idempotence | `EventConsumerCheckpointTest` |
| Full backend suite (profile mặc định, multitenancy tắt) | `mvn -f src/backend/pom.xml clean test` — **316 tests, 0 failures, 0 errors, 1 skipped, BUILD SUCCESS** (31:01, 2026-12-07) |

Chi tiết lệnh/kết quả nằm trong `08_testing/evidence/s19-tr13-g2-*.log`, `s19-tr13-g4-*.log` và `s19-tr13-full-suite-clean-20261207.log`.

**Ghi chú kiểm chứng full suite (2026-12-07):** lần chạy đầu tiên trên `openerp_test` cũ thất bại vì (a) policy legacy `pol_event_outbox_tenant_read/write` còn sót từ nhánh upgrade — BUG-301, evidence `s19-tr13-bug301-upgrade-policy-leak-20261207.log`; `V10.2.1__event_outbox_rls_policy_cleanup.sql` (owner BUG-301, ngoài write scope G2) sửa đường upgrade; và (b) boot Quarkus/Flyway timeout thoáng qua trên đĩa chậm. Sau khi reset `openerp_test` sạch (Flyway 10.0.0–10.2.1) và chạy `clean test`, full suite xanh 316 test. Log lần chạy trước khi reset: `s19-tr13-full-suite-prereset-20261207.log`.

## 7. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-07 | Ghi chú triển khai: Hibernate DATABASE + connection resolver động, sentinel shared, registry metadata pool, dedicated pool Narayana, fail-closed, provisioning/health/backup, Kafka production | Developer implementation; Architect review Pending |
| 0.2 | 2026-12-07 | Xác nhận full suite sạch 316 test (1 skip có điều kiện); ghi nhận policy legacy BUG-301 + V10.2.1 cleanup; profile `dedicated-jpa` vẫn opt-in | Developer handoff |
