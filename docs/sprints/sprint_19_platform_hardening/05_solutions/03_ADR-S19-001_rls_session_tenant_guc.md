# ADR-S19-001 — RLS, `TenantBaseEntity` và Tenant GUC theo Transaction

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | ADR-S19-001 / Architecture Decision Record / Sprint 19 (`sprint_19_platform_hardening`) |
| Trạng thái / phiên bản / cập nhật | Accepted (Self-reviewed, owner-directed) / 1.0 / 2026-12-06 |
| Owner / reviewer | `sdlc-architect` / Reviewer kỹ thuật + Chủ dự án chưa quyết (Q4); DevOps chưa xác nhận role |
| Đầu vào | [RAW-S19-001](../01_raw_notes/01_RAW-S19-001_platform_hardening_requirements.md) mục 2.1; [ANL-S19-001](../02_analysis/01_ANL-S19-001_platform_hardening_analysis.md) US-S19-01/BR-S19-01..05; [CONF-S19-001](../04_confirmation/01_CONF-S19-001_sprint_19_scope_and_ac.md) AC-S19-01..04; baseline `e6be3e9d` |
| Đọc trước / đọc tiếp | [SOL-S19-001](./01_SOL-S19-001_platform_hardening_solution.md) / [DES-DB-S19-001](../06_designs/db/01_DES-DB-S19-001_rls_tenant_base_entity.md) · [DES-ARCH-S19-001](../06_designs/architecture/01_DES-ARCH-S19-001_tranche_1_runtime_and_dataflow.md) |

> [!IMPORTANT]
> **Lịch sử 0.1 — Proposed, không phải quyết định đã duyệt.** ADR này chờ `CONF-S19-001` được ký và reviewer kỹ thuật chấp thuận. Nội dung là **Đề xuất**; phần **Chưa kiểm chứng** được đánh dấu rõ. Không dùng ADR để mở code.

> Implementation baseline: [IMP-S19-001](./07_IMPLEMENTATION_BASELINE-S19-001.md)
> Bản 1.0 chuyển theo owner direction 2026-12-06; các mục "điều kiện chuyển Accepted"/"gate" bên dưới giữ làm lịch sử 0.1; reviewer độc lập vẫn Pending.

## 1. Bối cảnh

### 1.1. Vấn đề

Cô lập tenant hiện phụ thuộc hoàn toàn vào code: mỗi repository/service tự thêm `tenant_id` vào truy vấn. Chỉ cần một truy vấn thiếu điều kiện là trả dữ liệu tenant khác, và CSDL không có lớp chặn nào.

Bằng chứng tại baseline `e6be3e9d`:

| Nội dung | Kết quả | Đường dẫn |
| :--- | :--- | :--- |
| `TenantBaseEntity` | Không tồn tại | `src/backend` (grep toàn bộ Java) |
| RLS trong Core | Không có | `src/backend/src/main/resources/db/migration/` |
| RLS precedent | `ENABLE ROW LEVEL SECURITY` cho 16 bảng, policy `tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid`; chưa `FORCE` | `plugins/document-template/migrations/V1.0.0__document_template_schema.sql` khoảng dòng 498–535 |
| Tenant GUC trong plugin | `set_config('app.tenant_id', ?, true)` trong transaction | `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/data/PluginDataExecutor.java` khoảng dòng 188–199 |
| Tenant GUC trong Core | Không có | `SecurityContextService`, các resource IAM/Platform |
| Role runtime | Một datasource dùng `openerp` (superuser trong Docker dev) | `src/backend/src/main/resources/application.properties` khoảng dòng 24–29; `docker-compose.yml` |

### 1.2. Ràng buộc

- **Quy định:** tenant context chỉ lấy từ token/phiên đã xác thực; không tin `tenant_id` client gửi.
- **Quy định:** backend test trên PostgreSQL thật; cấm H2/in-memory.
- **Ràng buộc kỹ thuật:** PostgreSQL 16 (theo `docker-compose.yml`); Quarkus 3.15.1; Hibernate ORM/Panache; PgBouncer transaction pooling (ADR-S19-002).
- **Ràng buộc vận hành:** không downtime ngoài cửa sổ bảo trì; migration có rollback; backup trước thay đổi lớn.

### 1.3. Hành vi PostgreSQL cần tôn trọng

1. Table owner **mặc định bypass** RLS trừ khi `ALTER TABLE ... FORCE ROW LEVEL SECURITY`.
2. **Superuser và role có `BYPASSRLS` luôn bypass**, kể cả khi đã `FORCE`. Vì vậy test/dev chạy bằng `openerp` (superuser) sẽ cho kết quả RLS giả.
3. `current_setting('app.tenant_id', true)` trả `NULL` khi GUC chưa set; so sánh `tenant_id = NULL` không đúng → 0 dòng (fail-closed).
4. `set_config(name, value, true)` và `SET LOCAL` chỉ có hiệu lực trong transaction hiện tại; commit/rollback tự xóa.
5. RLS không thay thế index: policy thêm predicate `tenant_id`, nên index bắt đầu bằng `tenant_id` là cần thiết.

## 2. Quyết định

### 2.1. Phạm vi bảng

Áp RLS cho **bảng Core tenant-scoped** trong danh mục chốt tại [DES-DB-S19-001](../06_designs/db/01_DES-DB-S19-001_rls_tenant_base_entity.md) mục 2. Danh mục cuối cùng phụ thuộc Q4; ADR này chốt **tiêu chí phân loại**:

| Loại | Tiêu chí | Xử lý |
| :--- | :--- | :--- |
| Tenant-scoped | Có `tenant_id NOT NULL` và dữ liệu thuộc một tenant | Bật RLS + policy tenant |
| Tenant-scoped, cột nullable | `tenant_id` nullable cho dòng hệ thống/dùng chung | Policy đọc cho phép `tenant_id = GUC OR tenant_id IS NULL`; policy ghi chỉ `tenant_id = GUC` |
| Platform-global | Không có `tenant_id`, hoặc dữ liệu thuộc platform (`tenants`, `users`, `plugin_catalog`, `platform_*`) | Không bật RLS tenant; kiểm soát bằng RBAC platform/whitelist |
| Ngoại lệ có tên | Bảng do job cross-tenant sở hữu (`plugin_events`, `plugin_event_deliveries`, `plugin_public_sessions`) | Whitelist; job dùng role `openerp_job` có `BYPASSRLS` |

### 2.2. `TenantBaseEntity`

Đề xuất `@MappedSuperclass` tại `com.vn9melody.openerp.core.persistence.TenantBaseEntity`:

```java
@MappedSuperclass
public abstract class TenantBaseEntity extends PanacheEntityBase {
    @Column(name = "tenant_id", nullable = false, updatable = false)
    public UUID tenantId;
}
```

- Mọi entity tenant-scoped kế thừa; entity platform-global **không** kế thừa.
- `@PrePersist` kiểm tra `tenantId != null` và (đề xuất) khớp tenant context; ném lỗi cấu hình nếu thiếu.
- Test kiến trúc quét entity/migration phát hiện entity/bảng tenant-scoped thiếu `tenant_id` và làm build fail; danh sách ngoại lệ nằm trong một file cấu hình có review.
- Không dùng Hibernate `@Filter` trong Tranche 1: RLS là lớp thực thi; `@Filter` thêm failure mode với lazy loading và dễ tạo cảm giác an toàn giả. Ghi nhận là lựa chọn bổ sung về sau nếu cần.

### 2.3. Policy và hàm tenant hiện tại

Đề xuất hàm ổn định trong schema `public`:

```sql
CREATE OR REPLACE FUNCTION public.op_current_tenant()
RETURNS uuid
LANGUAGE plpgsql
STABLE
PARALLEL SAFE
AS $$
DECLARE
    raw text := current_setting('app.tenant_id', true);
BEGIN
    IF raw IS NULL OR raw = '' THEN
        RETURN NULL;
    END IF;
    RETURN raw::uuid;
EXCEPTION WHEN invalid_text_representation THEN
    RETURN NULL;
END;
$$;
```

Policy mẫu cho bảng tenant-scoped thuần:

```sql
ALTER TABLE user_roles ENABLE ROW LEVEL SECURITY;
ALTER TABLE user_roles FORCE ROW LEVEL SECURITY;

CREATE POLICY pol_user_roles_tenant ON user_roles
    USING (tenant_id = public.op_current_tenant())
    WITH CHECK (tenant_id = public.op_current_tenant());
```

Policy cho bảng có `tenant_id` nullable (ví dụ `roles` có role template hệ thống):

```sql
CREATE POLICY pol_roles_tenant_read ON roles
    FOR SELECT
    USING (tenant_id = public.op_current_tenant() OR tenant_id IS NULL);

CREATE POLICY pol_roles_tenant_write ON roles
    FOR ALL
    USING (tenant_id = public.op_current_tenant())
    WITH CHECK (tenant_id = public.op_current_tenant());
```

Ghi chú: policy `FOR ALL` và `FOR SELECT` được OR cho lệnh SELECT; với INSERT/UPDATE/DELETE chỉ policy áp dụng cho lệnh đó có hiệu lực. Dòng `tenant_id IS NULL` chỉ đọc, không ghi được bởi tenant.

### 2.4. Tenant GUC theo transaction

- Đặt bằng `SELECT set_config('app.tenant_id', :tenantId, true)` (tương đương `SET LOCAL`), **bên trong transaction**.
- **Cấm** `SET app.tenant_id = ...` session-level trên connection pool.
- GUC phải được đặt **trước** truy vấn tenant đầu tiên và **cùng connection** với truy vấn đó.
- Cơ chế gắn GUC vào transaction: **Đề xuất** một trong hai, chọn sau spike bắt buộc tại TASK-555:
  - **Cơ chế A (ưu tiên):** JAX-RS `ContainerRequestFilter` là CDI bean có `@Transactional`, resolve tenant từ JWT, gọi `set_config` qua connection của transaction, rồi `chain.doFilter`; các `@Transactional` phía sau join cùng transaction.
  - **Cơ chế B:** wrapper `DataSource`/Hibernate `ConnectionProvider` đặt GUC ngay sau khi mượn connection trong transaction, dựa trên `TenantContext` request-scoped.
- Tiêu chí chọn: test connection reuse + PgBouncer phải chứng minh GUC không rò sau commit/rollback; không phụ thuộc thứ tự gọi service; không làm tăng thời gian giữ connection quá ngưỡng đã đo.
- **Chưa kiểm chứng:** hành vi chính xác của Hibernate 6/Agroal khi `set_config` được gọi trước `BEGIN` và ảnh hưởng của `autoCommit=false`; đây là lý do bắt buộc spike.

### 2.5. Role runtime và quyền

| Role | Thuộc tính | Mục đích | Ghi chú |
| :--- | :--- | :--- | :--- |
| `openerp` | Superuser (dev) / owner object (prod) | Migration, DDL, backfill | Không dùng cho runtime HTTP |
| `openerp_migrator` | Owner object hoặc được grant DDL | Flyway/migration ở production | Tách khỏi owner superuser nếu có |
| `openerp_app` | `LOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE` | Runtime HTTP/gRPC | Không phải owner; RLS áp dụng kể cả khi không `FORCE` |
| `openerp_platform` | `LOGIN NOSUPERUSER BYPASSRLS` | Endpoint `/api/v1/platform/**` sau khi xác thực platform token | Ngoại lệ **có tên** cho platform administration; không dùng cho endpoint tenant; cần Q4 chấp thuận. Cơ chế đề xuất: `GRANT openerp_platform TO openerp_app WITH INHERIT FALSE` và platform filter chạy `SET LOCAL ROLE openerp_platform` trong transaction (tự hết hiệu lực khi commit/rollback). Nếu Q4 không chấp nhận, platform endpoint phải set GUC theo từng tenant hoặc giữ whitelist riêng. |
| `openerp_job` | `LOGIN NOSUPERUSER BYPASSRLS` | Job cross-tenant có tên (event hub relay, lifecycle) | Credential riêng, xoay vòng; không dùng cho HTTP |

- Bật `FORCE ROW LEVEL SECURITY` cho bảng tenant-scoped như lớp phòng thủ bổ sung (owner cũng bị policy).
- Grant tối thiểu: `USAGE` schema, `SELECT/INSERT/UPDATE/DELETE` bảng, `USAGE/SELECT` sequence; `ALTER DEFAULT PRIVILEGES` cho bảng tạo sau.
- Role `openerp_job` là ngoại lệ **có tên và có audit**; mọi truy vấn cross-tenant của job phải nằm trong danh sách job được review.

### 2.6. Whitelist platform/auth

Các nhóm sau **không** nhận tenant GUC và **không** chịu policy tenant:

- `/api/v1/auth/**` (login/register/OTP/reset/refresh) — cần đọc `users`, `user_credentials`, `tenants` trước khi có tenant context.
- `/api/v1/platform/**` — platform token, RBAC platform riêng.
- `/api/v1/public/**` — bề mặt công khai có rate limit riêng.
- Health/OpenAPI `/q/**`.
- Bảng identity toàn cục: `users`, `user_credentials`, `user_two_factor`, `user_profiles`, `password_reset_tokens`.
- Bảng platform: `tenants`, `platform_super_admins`, `platform_impersonation_logs`, `platform_audit_logs`, `plugin_catalog`, `plugin_versions`.
- Bảng event hub cross-tenant: `plugin_events`, `plugin_event_deliveries`, `plugin_public_sessions`.
- Bảng plugin trộn platform/tenant trong Tranche 1: `plugin_credentials`, `plugin_operation_logs` — whitelist có lý do; chi tiết tại [DES-DB-S19-001](../06_designs/db/01_DES-DB-S19-001_rls_tenant_base_entity.md) mục 2.2.

Whitelist nằm trong một file cấu hình có review (đề xuất `TenantRlsPolicy`/`tenant-rls-tables.yaml`), không hardcode rải rác. Mọi thay đổi whitelist phải có test chứng minh không mở đường đọc chéo.

## 3. Phương án đã cân nhắc

| Phương án | Mô tả | Ưu điểm | Nhược điểm | Kết luận |
| :--- | :--- | :--- | :--- | :--- |
| **A. RLS + role non-owner/FORCE + GUC** | Như Mục 2 | Bảo vệ độc lập với code; fail-closed; audit được | Cần migration/role/vận hành; ảnh hưởng hiệu năng | **Chọn** |
| B. Chỉ code filter | Giữ hiện trạng, thêm test/review | Không migration | Không có lớp CSDL; một lỗi là rò dữ liệu; không trả lời được kiểm toán | Loại |
| C. RLS nhưng không FORCE, dùng owner | Bật ENABLE, app chạy owner | Ít thay đổi role | Owner bypass → RLS chỉ là hình thức; superuser bypass hoàn toàn | Loại |
| D. Security definer view | Bọc mọi bảng bằng view lọc tenant | Có thể kiểm soát tập trung | Phải thay toàn bộ truy vấn/ORM; view lồng view khó bảo trì; không bảo vệ truy vấn trực tiếp bảng | Loại cho Tranche 1 |
| E. Chỉ Database-per-Tenant | Mỗi tenant một DB | Cô lập mạnh | Chi phí vận hành lớn; không giải quyết tenant dùng chung; thuộc Tranche 3 | Loại cho Tranche 1 |

## 4. Hệ quả

### 4.1. Hiệu năng

- Mỗi truy vấn tenant thêm predicate `tenant_id = op_current_tenant()`; hàm `STABLE` được đánh giá một lần trong transaction (đề xuất; **chưa đo**).
- Cần index bắt đầu bằng `tenant_id`; audit `pg_indexes` và `EXPLAIN` trước/sau. Không đặt ngưỡng số khi chưa có baseline (NFR-S19-02).
- `FORCE` không thêm chi phí đáng kể so với `ENABLE`; khác biệt chính là owner cũng bị policy.

### 4.2. Migration và backfill

- Bảng đã có `tenant_id NOT NULL`: chỉ cần `ENABLE`/`FORCE` + policy + index.
- Bảng có `tenant_id` nullable: cần quyết định policy nullable (Mục 2.1) và backfill nếu dữ liệu phải thuộc tenant.
- Bảng chưa có `tenant_id` nhưng tenant-scoped: add cột nullable → backfill → `NOT NULL` → RLS. Backfill theo lô, có `lock_timeout`.
- Migration chạy bằng role owner/migrator; không chạy bằng `openerp_app`.

### 4.3. Kiểm thử

- Test RLS **bắt buộc** chạy bằng `openerp_app`; thêm assert `current_user` không phải owner và `current_setting('is_superuser') = 'off'` (hoặc kiểm `rolsuper`/`rolbypassrls` của role).
- Test connection reuse: 2 request liên tiếp trên cùng connection, tenant A rồi B; sau mỗi commit/rollback GUC phải rỗng.
- Test thiếu GUC: truy vấn trả 0 dòng, không lỗi SQL; API trả 401/403 trước khi truy vấn nếu thiếu tenant context.
- Test INSERT chéo tenant bị `WITH CHECK` từ chối.
- Test role bypass: `openerp_app` không đọc được dữ liệu tenant khác; `openerp_job` chỉ dùng trong job được đặt tên.

### 4.4. PgBouncer

- `set_config(..., true)` tương thích transaction pooling; **cấm** session-level `SET`.
- Prepared statement phải cấu hình phù hợp (ADR-S19-002): `prepareThreshold=0` trong Tranche 1.
- Smoke test qua PgBouncer với 2 transaction liên tiếp và 2 tenant là bắt buộc trước khi tuyên bố AC-02/AC-07 đạt.

### 4.5. Vận hành

- Cần runbook: cấp/xoay credential `openerp_app`, `openerp_job`; kiểm tra role; backup trước migration; rollback.
- Cần dashboard/alert: lỗi policy, `tenant_guc_missing_total`, query chậm bất thường sau bật RLS.
- Ở production, nếu app đang chạy bằng role owner/superuser, phải chuyển sang `openerp_app` **trước** khi bật `FORCE`; nếu không, hành vi sẽ khác giữa môi trường.

## 5. Rollout theo bảng

| Bước | Hành động | Điều kiện vào | Rollback |
| :--- | :--- | :--- | :--- |
| 1 | Audit bảng/cột/index; chốt danh mục tenant-scoped/whitelist | Q4 trả lời | Không đổi dữ liệu |
| 2 | Tạo role `openerp_app`/`openerp_job`/`openerp_platform`, grant, `ALTER DEFAULT PRIVILEGES`; chuyển datasource runtime sang `openerp_app` | DevOps xác nhận; test `npm`/suite pass | Trỏ datasource về role cũ |
| 3 | Add cột `tenant_id` nullable cho bảng thiếu; thêm FK `NOT VALID` | Backup xong | Drop cột/FK |
| 4 | Backfill theo lô (`ctid`/PK range), `lock_timeout` | Cửa sổ bảo trì | Không cần (dữ liệu additive) |
| 5 | `VALIDATE CONSTRAINT`; `SET NOT NULL` (dùng check `NOT VALID` + validate để tránh scan) | Backfill 100% | Drop constraint/check |
| 6 | `ENABLE` + `FORCE ROW LEVEL SECURITY`; tạo policy; tạo index `tenant_id` | Bước 5 xong | `DISABLE ROW LEVEL SECURITY`, drop policy (giữ cột/index) |
| 7 | Monitor: lỗi policy, 0 dòng bất thường, latency, connection pool | Ít nhất một chu kỳ tải | Tắt RLS theo bảng |
| 8 | Siết: bỏ whitelist tạm, thêm test kiến trúc, chặn entity thiếu `tenant_id` | Monitor ổn định | Revert whitelist/test |

Nguyên tắc: mỗi bước là một migration hoặc runbook riêng, có thể dừng giữa các bước; không gộp bước 3–6 vào một script duy nhất cho bảng lớn.

## 6. Verification và truy vết AC

| AC | Kịch bản kiểm | Kỳ vọng | Loại test |
| :--- | :--- | :--- | :--- |
| AC-S19-01 | Seed tenant A/B; query không GUC; query GUC A; INSERT `tenant_id` B khi GUC A | 0 dòng; chỉ dữ liệu A; INSERT bị từ chối | JUnit 5 + RestAssured trên PostgreSQL thật, role `openerp_app` |
| AC-S19-02 | 2 request liên tiếp cùng connection; request thiếu tenant | GUC rỗng sau commit/rollback; 4xx `TENANT_CONTEXT_REQUIRED`; không chạy truy vấn tenant | Integration + test hạ tầng |
| AC-S19-03 | Quét entity/migration thiếu `tenant_id` | Build fail; whitelist có review | Architecture test |
| AC-S19-04 | Request tenant thường đọc bảng platform/tenant khác; role `openerp_job` chỉ trong job | Không đọc chéo; bypass chỉ trong job đặt tên | Integration + code review |

Bổ sung test bắt buộc:

- `current_user` của suite là `openerp_app`, `rolsuper=false`, `rolbypassrls=false`.
- Test qua PgBouncer (không chỉ PostgreSQL trực tiếp) cho AC-02/AC-07.
- Test rollback: sau lỗi nghiệp vụ, GUC không còn và request sau không thấy dữ liệu tenant trước.

## 7. Điều kiện chuyển Accepted

1. `CONF-S19-001` được ký; Q4 trả lời danh mục bảng/whitelist/role bypass.
2. Reviewer kỹ thuật chấp thuận ADR và DES-DB tương ứng.
3. Spike GUC (TASK-555) chứng minh cơ chế A hoặc B bằng test connection reuse + PgBouncer.
4. DevOps xác nhận role `openerp_app`/`openerp_job` và quy trình migration/backup.

## 8. Tham chiếu

- PostgreSQL: `ddl-rowsecurity`, `sql-set`, `functions-admin` (nguồn chính thức; đã đối chuẩn tại BENCH-S19-001 B-S19-01).
- [BENCH-S19-001](../03_benchmarks/01_BENCH-S19-001_platform_hardening_benchmarks.md) mục 3.1.
- [DES-DB-S19-001](../06_designs/db/01_DES-DB-S19-001_rls_tenant_base_entity.md).
- [ADR-S19-002](./04_ADR-S19-002_read_write_datasource_pgbouncer.md) cho PgBouncer.

## 9. Lịch sử

| Phiên bản | Ngày | Thay đổi | Người review/phê duyệt và nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | Khởi tạo ADR Proposed: RLS + role non-owner/FORCE + GUC transaction + whitelist; rollout 8 bước; verification AC-01..04 | `sdlc-architect` soạn; chưa review độc lập; chưa Accepted |
| 1.0 | 2026-12-06 | Chuyển sang Accepted (Self-reviewed, owner-directed) theo owner direction 2026-12-06; tham chiếu IMP-S19-001; reviewer độc lập/QA vẫn Pending | `sdlc-architect` self-review; không phải chữ ký khách hàng |
| 1.1 | 2026-12-07 | Addendum BUG-301: RLS `event_outbox`, role relay `openerp_outbox_relay`, registration bind GUC; thay whitelist cũ | PM/Developer close-out; QA retest Pending |
| 1.2 | 2026-12-07 | Addendum upgrade-path: `V10.2.1` dọn policy không canonical còn sót trên DB đã migrate; regression test đúng 6 policy/0 PUBLIC | PM/Developer TR 1.3; QA retest Pending |

## 10. Addendum BUG-301 — `event_outbox` RLS và relay role (2026-12-07)

> Phiên bản 1.1 — bổ sung addendum; không thay đổi quyết định nền của 1.0.

`event_outbox` là bảng tenant-scoped nhưng được tạo sau `V10.0.0`, nên trước đây nằm ngoài vòng RLS. Addendum này chốt mô hình thay thế cho whitelist cũ:

| Đối tượng | Policy / quyền |
| :--- | :--- |
| `openerp_app` | 4 policy: SELECT/UPDATE/DELETE `USING (tenant_id = public.op_current_tenant())`; INSERT `WITH CHECK (tenant_id IS NULL OR tenant_id = public.op_current_tenant())` |
| `openerp_outbox_relay` | `NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE`; chỉ `SELECT, UPDATE` trên `event_outbox`; 2 policy `TO openerp_outbox_relay USING (true)`; không INSERT/DELETE |
| Relay job | `SET LOCAL ROLE openerp_outbox_relay` trong transaction; fail-closed nếu không assume được role; `RESET ROLE` trước email dispatcher |
| Registration flow | `AuthService` bind GUC tenant mới ngay sau `Tenant.persist()` cho `verifyEmail`, `registerBusiness`, `resolveTenantAndIssueToken`; nhờ đó các insert `role_data_policies`/outbox không bị RLS từ chối khi runtime là `openerp_app` |

Migration mới: `V10.2.0__event_outbox_rls.sql` (idempotent, fail-hard nếu thiếu policy/role). Test: `OutboxRlsIsolationTest` 5/5 và `TenantRlsCoverageTest` 5/5 trên PostgreSQL thật; full suite xác nhận 0 failure. Điểm còn mở: production phải cấu hình datasource/job user có membership `openerp_outbox_relay` hoặc pre-create role theo runbook DBA; nếu app chạy bằng `openerp_app` thuần, relay sẽ fail-closed thay vì đọc chéo.

Cập nhật này không thay đổi AC/scope; nó thay thế dòng whitelist `event_outbox` trong IMP-S19-001 mục outbox. Reviewer độc lập/QA vẫn phải xác nhận trên môi trường thật.

### 10.1 Upgrade path `V10.2.1` (TR 1.3, 2026-12-07)

`V10.2.0` chỉ drop/recreate các policy do nó sở hữu theo tên. Một DB đã từng áp dụng bản nháp RLS trước đó còn policy permissive `pol_event_outbox_tenant_read` (`TO PUBLIC`, `USING tenant_id = public.op_current_tenant() OR tenant_id IS NULL`); PostgreSQL OR các policy permissive nên tenant session vẫn đọc được event `tenant_id IS NULL`, làm `OutboxRlsIsolationTest` fail trên DB cũ dù DB fresh xanh.

`V10.2.1__event_outbox_rls_policy_cleanup.sql` xử lý upgrade path:

- Drop mọi policy trên `public.event_outbox` không thuộc 6 tên canonical; không recreate policy/role, không sửa `V10.2.0`, không đụng bảng khác.
- Fail-hard nếu `event_outbox` mất `ENABLE+FORCE RLS`, còn policy `TO PUBLIC`, hoặc (khi 2 role tồn tại) không đúng 6 policy canonical.
- Idempotent: DB đã hội tụ thì `dropped=0`.
- `TenantRlsCoverageTest` bổ sung assert tổng policy = 6 và `public_policies = 0`, chạy trên DB fresh và DB mô phỏng upgrade.
- Bằng chứng: `08_testing/evidence/s19-tr13-bug301-upgrade-policy-leak-20261207.log` (trước cleanup `visible_null_rows=1`), `s19-tr13-qa-bug301-upgrade-path-20261207-0650.log` (sau cleanup `0`, idempotent).
