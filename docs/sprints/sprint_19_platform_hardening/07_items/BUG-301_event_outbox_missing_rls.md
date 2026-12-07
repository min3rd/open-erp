# BUG-301: `event_outbox` có `tenant_id` nhưng không có RLS, relay đọc chéo tenant

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-301` |
| **Sprint** | Sprint 19 — `sprint_19_platform_hardening` |
| **Loại** | Security / Tenant isolation / G4 outbox |
| **Mức độ** | `High` — bảng tenant-scoped nằm ngoài RLS, payload có thể chứa dữ liệu tenant; runtime role đọc được toàn bộ |
| **Trạng thái** | `Resolved (QA retest)` — TR-S19-001 1.3 PASS (có ngoại lệ); `V10.2.1` dọn policy legacy `TO PUBLIC` (8→6 policy/0 PUBLIC), leak probe 1→0, idempotent; full suite **316/0/0/1**; **0 High mở** (2026-12-07) |
| **Owner** | Architect (quyết định policy platform job) + Developer G4 |
| **Phát hiện** | QA đối chiếu `V10.0.0__core_rls_tenant_isolation.sql`, `V10.1.0__event_outbox.sql` và work log 2026-12-07 |
| **Liên quan** | `FEAT-54`, `TASK-555`, `FEAT-58`, `TASK-563`, `TASK-564`; AC-S19-01, AC-S19-04, NFR-S19-01 |
| **Bằng chứng** | `V10.0.0` dòng 143/217 đưa `event_outbox` vào allowlist; `V10.1.0` tạo bảng có cột `tenant_id`; `s19-full-test.log`; work log ghi nhận gap. Retest 1.2: `V10.2.0`, `s19-bug301-targeted-20261207-023840.log`, `s19-bug301-outbox-suite-20261207-024219.log`, `s19-auth-rls-regression-20261207-0304.log`, `s19-full-test-final-20261207-0502.log`. Retest 1.3: `V10.2.1__event_outbox_rls_policy_cleanup.sql`, `s19-tr13-bug301-migration-cleanup-20261207.log`, `s19-tr13-qa-bug301-upgrade-path-20261207-0650.log`, `s19-tr13-full-suite-clean-20261207.log` |

## 1. Hiện tượng

Migration RLS `V10.0.0__core_rls_tenant_isolation.sql` loại `event_outbox` khỏi vòng lặp `ENABLE/FORCE ROW LEVEL SECURITY` và khỏi assertion coverage:

```sql
AND c.relname NOT IN (
    ...
    'event_outbox',
    'flyway_schema_history'
)
```

Trong khi `V10.1.0__event_outbox.sql` tạo bảng có `tenant_id UUID` và payload nghiệp vụ:

```sql
CREATE TABLE IF NOT EXISTS event_outbox (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID,
    ...
    payload JSONB NOT NULL DEFAULT '{}'::jsonb,
    ...
);
```

Work log 2026-12-07 ghi: "`event_outbox` cố ý nằm ngoài RLS (platform relay, cần Architect xác nhận)".

## 2. Kỳ vọng

- Bảng tenant-scoped phải có RLS policy tenant (hoặc policy platform job tường minh, gắn role `openerp_platform`/`openerp_job` được đặt tên và GUC riêng), không chỉ nằm ngoài allowlist.
- Tenant session không được đọc/ghi payload outbox của tenant khác; job relay cross-tenant phải dùng role/policy riêng có audit.
- Bổ sung test PostgreSQL thật: tenant A không thấy/không sửa event của tenant B; job role chỉ thấy đúng phạm vi được cấp.

## 3. Thực tế

- `event_outbox` không có `relrowsecurity`; runtime role `openerp_app` được cấp `SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA public` nên có thể đọc toàn bộ outbox.
- Không có policy/GUC tường minh cho relay; cơ chế bảo vệ duy nhất hiện tại là quy ước "platform job".
- Không có test cross-tenant cho outbox; `Outbox*Test` chỉ kiểm transaction/retry/DLQ/cache, không kiểm RLS.

## 4. Tác động

- Vi phạm bất biến cô lập tenant tại tầng CSDL và AC-S19-01 ("100% bảng Core tenant-scoped") nếu `event_outbox` được tính là bảng Core tenant-scoped.
- Payload có thể chứa email/OTP/thông báo hoặc dữ liệu nghiệp vụ; lỗi SQL injection hoặc role bị lạm dụng có thể đọc chéo tenant.
- Không chặn được ghi/sửa/xóa event của tenant khác ở tầng DB.

## 5. Cách tái hiện

1. Kết nối PostgreSQL test bằng role runtime `openerp_app` (hoặc role không phải owner).
2. Kiểm tra `pg_class.relrowsecurity` của `event_outbox`: trả `false`.
3. Set GUC tenant A, `SELECT * FROM event_outbox WHERE tenant_id = '<tenant B>'`: trả dữ liệu tenant B (không bị policy chặn).
4. Đối chiếu migration `V10.0.0` và `V10.1.0` như mục 1.

## 6. Đề xuất xử lý

- Architect chốt mô hình: (a) bật RLS + policy tenant cho `event_outbox` và cho relay dùng GUC/role platform tường minh; hoặc (b) tách bảng relay khỏi bảng tenant-facing, chỉ role job được grant.
- Không chỉ thêm `event_outbox` vào allowlist mà không có policy/role/GUC được review.
- Bổ sung test `OutboxRlsIsolationTest` trên PostgreSQL thật; cập nhật DES-DB/ADR-S19-001 và TR khi retest.

## 7. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-07 | QA tạo bug từ rà soát migration RLS và work log; `Open` | QA/QC |
| 0.2 | 2026-12-07 | Developer triển khai `V10.2.0` + role relay + `SET LOCAL ROLE`; targeted 17/17, outbox suite 14/14; bổ sung bind GUC registration; trạng thái `In Review / Testing` | Developer handoff; PM đối soát |
| 0.3 | 2026-12-07 | QA retest TR-S19-001 1.2: full suite final **308/308 PASS** (BUILD SUCCESS); targeted 17/17, outbox 14/14, Auth RLS 19/19; `OutboxRlsIsolationTest` 5/5, `TenantRlsCoverageTest` 5/5; đóng bug `Resolved (QA retest)` | QA/QC; evidence `s19-full-test-final-20261207-0502.log`, `s19-bug301-*`, `s19-auth-rls-regression-20261207-0304.log` |
| 0.4 | 2026-12-07 | **Reopen tại TR 1.3:** full suite trên DB `openerp_test` (đã áp `V10.2.0`) FAIL `appInsertIsCheckedPerTenant` expected 0 but 1. Nguyên nhân: policy cũ `pol_event_outbox_tenant_read` (`TO PUBLIC`, `USING tenant_id = op_current_tenant() OR tenant_id IS NULL`) còn sót, OR với policy canonical nên NULL-tenant event vẫn đọc được. `V10.2.0` chỉ drop policy canonical, không dọn policy lạ. Cần migration cleanup + test upgrade-path, không chỉ DB fresh. | PM probe `s19-tr13-bug301-upgrade-policy-leak-20261207.log`; surefire report `OutboxRlsIsolationTest` 06:32 |
| 0.5 | 2026-12-07 | Developer bổ sung `V10.2.1__event_outbox_rls_policy_cleanup.sql` dọn mọi policy ngoài 6 canonical, assert ENABLE+FORCE và 0 PUBLIC (idempotent); test thêm điều kiện 6 policy/0 PUBLIC. QA retest: DB upgrade 8 policy/2 PUBLIC → 6/0, probe leak **1→0**, `OutboxRlsIsolationTest` 5/5 + `TenantRlsCoverageTest` 5/5 hai lần (10/10), full suite **316/0/0/1**; **đóng bug `Resolved (QA retest)` tại TR-S19-001 1.3** | Developer handoff; QA `s19-tr13-qa-bug301-upgrade-path-20261207-0650.log`, `s19-tr13-bug301-migration-cleanup-20261207.log`, `s19-tr13-full-suite-clean-20261207.log` |

## 8. Kết quả close-out 2026-12-07

- Migration mới `V10.2.0__event_outbox_rls.sql`: `event_outbox` có `ENABLE + FORCE RLS`; 4 policy `openerp_app` (SELECT/INSERT/UPDATE/DELETE theo GUC) và 2 policy `openerp_outbox_relay` (SELECT/UPDATE toàn bộ); role relay `NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE`, chỉ `SELECT/UPDATE`, không membership cho `openerp_app`.
- `OutboxRelayService` assume role relay bằng `SET LOCAL ROLE`, fail-closed nếu không được, flush dưới role relay rồi reset trước email dispatcher.
- `AuthService` bind GUC tenant mới sau `Tenant.persist()` ở `verifyEmail`, `registerBusiness`, `resolveTenantAndIssueToken`, tránh RLS từ chối `role_data_policies`/outbox khi runtime là `openerp_app`.
- Test thật: `OutboxRlsIsolationTest` 5/5; `TenantRlsCoverageTest` 5/5; `Outbox*Test` 14/14; targeted `AuthServiceTest` 9/9; full suite final **308/308 PASS** (BUILD SUCCESS) trong TR-S19-001 1.2.
- Evidence: `08_testing/evidence/s19-bug301-targeted-20261207-023840.log`, `s19-bug301-outbox-suite-20261207-024219.log`, `s19-auth-rls-regression-20261207-0304.log`.
- Residual: production session backend phải có membership `openerp_outbox_relay` (pre-create DBA runbook) hoặc dùng datasource job; nếu chỉ `openerp_app` thuần, relay fail-closed. JPA/DBT và OTel không thuộc bug này.
- Trạng thái: **Resolved (QA retest) / Done (QA)** — TR-S19-001 1.2 xác nhận full suite final **308/308 PASS** (BUILD SUCCESS); không còn High mở. Residual vận hành: production session backend cần membership `openerp_outbox_relay` (DBA runbook) hoặc dùng datasource job; nếu chỉ `openerp_app` thuần, relay fail-closed.

## 9. Reopen TR 1.3 — lỗ rò trên DB đã migrate (upgrade path)

Full suite 2026-12-07 06:32 (DB `openerp_test`, không phải DB fresh) FAIL:

```
Tests run: 5, Failures: 1
appInsertIsCheckedPerTenant: NULL-tenant platform events must stay invisible to tenant sessions
==> expected: <0> but was: <1>
    at OutboxRlsIsolationTest.java:149
```

Truy vấn DB `openerp_test` cho thấy `V10.2.0` đã áp dụng nhưng còn policy cũ:

```
pol_event_outbox_tenant_read  | {public} | SELECT | (tenant_id = op_current_tenant()) OR (tenant_id IS NULL)
pol_event_outbox_tenant_write | {public} | ALL   | (tenant_id = op_current_tenant())
```

Policy `TO PUBLIC` là permissive, được OR với `pol_event_outbox_app_select`, nên tenant session vẫn thấy event `tenant_id IS NULL`. Probe thật trong `s19-tr13-bug301-upgrade-policy-leak-20261207.log`: owner insert platform event → `SET LOCAL ROLE openerp_app` + GUC tenant A → `visible_null_rows_for_tenant_A=1`.

Đây là lỗi **upgrade path**, không phải test pollution: DB fresh chỉ có 6 policy canonical nên targeted test 5/5; DB đã migrate còn policy lạ nên full suite fail. `V10.2.0` chỉ drop các tên policy canonical và relay, không dọn policy không tên trong danh sách.

**Yêu cầu fix (Developer):**
1. Migration mới (ví dụ `V10.2.1`) drop **mọi** policy trên `public.event_outbox` không nằm trong 6 policy canonical (hoặc tối thiểu `pol_event_outbox_tenant_read`/`_write`), rồi assert lại `ENABLE+FORCE`, đúng 6 policy canonical, không policy nào `TO PUBLIC`.
2. Test regression/upgrade: assert tổng policy `event_outbox` = 6 và không có policy `roles = {public}`; chạy được trên DB đã migrate lẫn DB fresh.
3. Retest: `OutboxRlsIsolationTest` + full suite trên `openerp_test` (upgrade) **và** DB fresh; chỉ đóng bug khi cả hai xanh.
4. Không sửa `V10.2.0` đã áp dụng (tránh checksum mismatch); dùng migration mới.

Trạng thái sau khi phát hiện: **Reopened / High** — QA không được sign-off TR 1.3 khi full suite còn failure này.

## 10. Đóng bug tại TR 1.3 (2026-12-07)

- `V10.2.1__event_outbox_rls_policy_cleanup.sql` (migration mới, không sửa `V10.2.0`): trong DO block drop **mọi** policy trên `public.event_outbox` không thuộc 6 tên canonical; assert `ENABLE+FORCE RLS`, 0 policy `TO PUBLIC`, đúng 6 policy nếu role canonical tồn tại; chạy lại lần hai `dropped=0` (idempotent).
- Probe DB upgrade (`openerp_test_upgradefix`) có policy legacy: 8 policy/2 PUBLIC trước; sau `V10.2.1` còn 6 canonical/0 PUBLIC; runtime `openerp_app` + GUC tenant A không còn thấy event `tenant_id IS NULL` — `visible_null_rows_for_tenant_A` **1→0**.
- Test regression bổ sung assert tổng policy = 6 và `public_policies = 0` trong `TenantRlsCoverageTest.eventOutboxIsTenantIsolated()`.
- Retest: `OutboxRlsIsolationTest` 5/5 + `TenantRlsCoverageTest` 5/5, lặp hai lần **10/10** (fresh + upgrade); full suite **316 test / 0 failure / 0 error / 1 skip môi trường** — BUILD SUCCESS; QA targeted OCI 4/4.
- Evidence: `08_testing/evidence/s19-tr13-bug301-migration-cleanup-20261207.log`, `s19-tr13-qa-bug301-upgrade-path-20261207-0650.log`, `s19-tr13-full-suite-clean-20261207.log`.
- **Trạng thái cuối: `Resolved (QA retest)` — TR-S19-001 1.3 PASS (có ngoại lệ), 0 High mở.** Residual vận hành giữ nguyên: backend session production cần membership `openerp_outbox_relay` hoặc datasource job; nếu chỉ `openerp_app`, relay fail-closed.
