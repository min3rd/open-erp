# BUG-303: Audit DENIED không ghi nhận trong full suite (order-dependent)

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-303` |
| **Sprint** | Sprint 19 — `sprint_19_platform_hardening` |
| **Loại** | Security audit / Test isolation |
| **Mức độ** | `Medium` — full suite fail; chạy cô lập PASS nên chưa xác định được tác động production; nếu tái hiện trên môi trường thật phải nâng `High` |
| **Trạng thái** | `Resolved (QA retest)` — 2026-12-07; audit 7/7 và full suite 299/299 PASS |
| **Owner** | Developer G1 (TenantGucFilter/audit transaction) |
| **Phát hiện** | Full suite `mvn -f src/backend/pom.xml test`; log `s19-full-test.log` |
| **Liên quan** | `FEAT-54`, `TASK-555`, `AuditWiringTest`, `PermissionEnforcementFilter`, NFR-S19-01 |
| **Bằng chứng** | 1.0: `s19-full-test.log` dòng 134-143; chạy cô lập `AuditWiringTest,PlatformPasswordChangeFlowTest` 4/4 PASS. Retest 1.1: `.s19-auditwiring-retest.log` 3/3, `.s19-auditchain-retest.log` 4/4, `.s19-full-test-final.log` 299/299 |

## 1. Hiện tượng

Full suite:

```text
AuditWiringTest.testDeniedPermissionIsAudited:81 expected: <1> but was: <0>
```

Test gửi request thiếu quyền (`GET /api/v1/iam/roles` → 403 `IAM_PERMISSION_DENIED_FUNCTIONAL`), sau đó đếm `platform_audit_logs` theo `tenant_id`, `action=IAM_PERMISSION_DENIED`, `result=DENIED`; kỳ vọng 1, thực tế 0.

Chạy cô lập cùng class hoặc cùng `PlatformPasswordChangeFlowTest`:

```bash
mvn -f src/backend/pom.xml test \
  -Dtest='AuditWiringTest,PlatformPasswordChangeFlowTest' \
  -Dquarkus.datasource.jdbc.url=jdbc:postgresql://localhost:5432/openerp_test_s19
# Tests run: 4, Failures: 0, Errors: 0
```

Vì vậy lỗi mang tính order/state-dependent trong full suite, chưa kết luận được đây là lỗi production hay lỗi cô lập test.

## 2. Kỳ vọng

- Mọi request bị từ chối quyền phải để lại đúng một audit `DENIED` bền vững, kể cả khi response 403.
- Full suite phải xanh; audit không được phụ thuộc thứ tự test hoặc trạng thái transaction còn sót.

## 3. Thực tế

- Full suite trả 0 bản ghi audit; không thấy lỗi SQL khi insert audit trong log.
- `AuditLogService.record` đã dùng `QuarkusTransaction.requiringNew()` cho entry `DENIED`, nên giả thuyết "bị rollback cùng request" không còn là nguyên nhân chính.
- Cần xác định vì sao trong full suite bản ghi không xuất hiện: `openerp.platform.audit.recorder-enabled`/profile `AuditEnabledTestProfile` không được áp dụng, `resolveFallbackActor` trả null, hoặc thứ tự test làm mất context. Chạy cô lập lại PASS, nên chưa kết luận được tác động production.

## 4. Cách tái hiện

1. Chạy full backend suite trên PostgreSQL thật:
   ```bash
   mvn -f src/backend/pom.xml test \
     -Dquarkus.datasource.jdbc.url=jdbc:postgresql://localhost:5432/openerp_test_s19
   ```
2. Quan sát `AuditWiringTest.testDeniedPermissionIsAudited` fail `expected <1> but was <0>`.
3. Chạy cô lập `-Dtest=AuditWiringTest` hoặc `-Dtest=AuditWiringTest,PlatformPasswordChangeFlowTest`: PASS.

## 5. Đề xuất xử lý

- Xác định config/profile nào đang tắt audit recorder trong full suite; kiểm tra `openerp.platform.audit.recorder-enabled` và `AuditEnabledTestProfile`.
- Kiểm tra `resolveFallbackActor` và security context sau 403; log hiện tại không có warning "No actor available".
- Bổ sung test khẳng định audit tồn tại sau 403 trong cả full suite và isolated; ghi rõ thứ tự test.
- Nếu xác nhận production cũng mất audit, nâng severity `High` và chặn sign-off.

## 6. Retest 1.1 — 2026-12-07

**Trạng thái sau retest:** `Resolved (QA retest)`.

### 6.1. Fix đã kiểm chứng

- `AuditLogService` tách `recordInternal`; entry `DENIED` được ghi bằng `QuarkusTransaction.requiringNew()` để commit trước khi `TenantGucFilter` rollback transaction request cho response 4xx. Entry `SUCCESS` giữ propagation REQUIRED (fail-closed với business transaction).
- Audit DENIED không còn phụ thuộc thứ tự test: bản ghi tồn tại trong full suite, không chỉ khi chạy cô lập.

### 6.2. Kết quả chạy lại

| Hạng mục | Lệnh | Kết quả | Bằng chứng |
| :--- | :--- | :--- | :--- |
| Audit wiring isolated | `mvn -f src/backend/pom.xml test -Dtest=AuditWiringTest` | **3/3 PASS** | [.s19-auditwiring-retest.log](../08_testing/evidence/s19-auditwiring-retest.log) |
| Audit chain isolated | `mvn -f src/backend/pom.xml test -Dtest=AuditChainTest` | **4/4 PASS** | [.s19-auditchain-retest.log](../08_testing/evidence/s19-auditchain-retest.log) |
| Full backend suite | `mvn -f src/backend/pom.xml test` trên DB fresh `openerp_test_s19_fix`, PostgreSQL/Redis thật, không H2 | **299/299 PASS**, 0 failure/0 error; `AuditWiringTest` 3/3, `AuditChainTest` 4/4 | [.s19-full-test-final.log](../08_testing/evidence/s19-full-test-final.log) |

**Kết luận:** audit DENIED đã ghi nhận đúng trong full suite; BUG-303 `Resolved (QA retest)`. Không thay QA sign-off Sprint vì còn `BUG-301` High và Medium 306/307/308.

## 7. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-07 | QA tạo bug từ full suite; ghi nhận isolated PASS để tránh kết luận quá mức | QA/QC |
| 0.2 | 2026-12-07 | QA retest 1.1 PASS: DENIED transaction riêng; AuditWiring 3/3 + AuditChain 4/4; full suite 299/299; chuyển `Resolved (QA retest)` | QA/QC; TR-S19-001 1.1 |
