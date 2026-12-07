# BUG-304: Platform forced-password-change flow trả 403 ở `/account/profile` trong full suite

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-304` |
| **Sprint** | Sprint 19 — `sprint_19_platform_hardening` |
| **Loại** | Platform auth / Tenant filter regression / Test isolation |
| **Mức độ** | `Medium` — full suite fail; chạy cô lập PASS, chưa xác nhận production; nếu tái hiện thật phải nâng `High` vì có thể khóa platform admin |
| **Trạng thái** | `Resolved (QA retest)` — 2026-12-07; `PlatformPasswordChangeFlowTest` 1/1 và full suite 299/299 PASS |
| **Owner** | Developer G1 (TenantGucFilter) + platform auth owner |
| **Phát hiện** | Full suite `mvn -f src/backend/pom.xml test`; log `s19-full-test.log` |
| **Liên quan** | `FEAT-54`, `TASK-555`, `TenantGucFilter`, `PlatformRoleRequiredFilter`, `PlatformPasswordChangeFlowTest` |
| **Bằng chứng** | 1.0: `s19-full-test.log` dòng 505-535; isolated `AuditWiringTest,PlatformPasswordChangeFlowTest` 4/4 PASS. Retest 1.1: `.s19-full-test-final.log` 299/299, `PlatformPasswordChangeFlowTest` 1/1 |

## 1. Hiện tượng

Full suite:

```text
PlatformPasswordChangeFlowTest.testPasswordChangeReleasesPlatformAdmin:89
1 expectation failed. Expected status code <200> but was <403>.
```

Bước 2 của flow ép đổi mật khẩu: platform admin có `must_change_password=true` gọi `GET /api/v1/account/profile`; kỳ vọng 200 (allowlist của `PlatformRoleRequiredFilter`), thực tế 403.

Chạy cô lập cùng `AuditWiringTest`:

```bash
mvn -f src/backend/pom.xml test \
  -Dtest='AuditWiringTest,PlatformPasswordChangeFlowTest' \
  -Dquarkus.datasource.jdbc.url=jdbc:postgresql://localhost:5432/openerp_test_s19
# Tests run: 4, Failures: 0, Errors: 0
```

## 2. Kỳ vọng

- Trong thời gian `must_change_password`, platform admin vẫn gọi được `GET /api/v1/account/profile` và `POST /api/v1/account/change-password` để mở khóa tài khoản.
- Mọi endpoint platform khác vẫn fail-closed 403.
- Full suite phải xanh, không phụ thuộc thứ tự test.

## 3. Thực tế

- Full suite trả 403 ở `/account/profile`.
- `TenantRequestPolicy` không whitelist `api/v1/account/profile`; `TenantGucFilter` từ chối platform token ở mọi path không whitelist với 403 "Platform tokens cannot access tenant endpoints".
- `PlatformRoleRequiredFilter.guardForcedPlatformPasswordChange` lại cho phép path này, tạo xung đột giữa hai filter. Chạy cô lập PASS nên cần xác định filter/order/state nào che khuất lỗi trong full suite.

## 4. Cách tái hiện

1. Chạy full backend suite trên PostgreSQL thật:
   ```bash
   mvn -f src/backend/pom.xml test \
     -Dquarkus.datasource.jdbc.url=jdbc:postgresql://localhost:5432/openerp_test_s19
   ```
2. Quan sát `PlatformPasswordChangeFlowTest` fail tại dòng 89 (profile 403).
3. Chạy cô lập cùng `AuditWiringTest`: PASS.

## 5. Đề xuất xử lý

- Rà lại `TenantRequestPolicy`/`TenantGucFilter` cho token platform trên account self-service; thống nhất allowlist với `PlatformRoleRequiredFilter`.
- Không để platform token bị chặn bởi tenant filter ở `/account/profile` và `/account/change-password` khi `must_change_password`.
- Bổ sung test full-suite ordering hoặc test cô lập cho filter chain; xác nhận lại trên DB sạch.
- Nếu xác nhận production, nâng `High` vì platform admin có thể bị khóa vòng lặp đổi mật khẩu.

## 6. Retest 1.1 — 2026-12-07

**Trạng thái sau retest:** `Resolved (QA retest)`.

### 6.1. Fix đã kiểm chứng

- `TenantRequestPolicy` whitelist chính xác hai endpoint self-service cho platform token: `api/v1/account/profile` và `api/v1/account/change-password`.
- `TenantGucFilter` cho platform token đi qua hai path này mà không cần tenant GUC, thống nhất với allowlist của `PlatformRoleRequiredFilter`; mọi endpoint platform khác vẫn fail-closed 403.
- Flow forced-password-change không còn 403 ở `/account/profile` trong full suite.

### 6.2. Kết quả chạy lại

| Hạng mục | Lệnh | Kết quả | Bằng chứng |
| :--- | :--- | :--- | :--- |
| Platform password flow | `mvn -f src/backend/pom.xml test -Dtest=PlatformPasswordChangeFlowTest` | **1/1 PASS** | [.s19-full-test-final.log](../08_testing/evidence/s19-full-test-final.log) |
| Full backend suite | `mvn -f src/backend/pom.xml test` trên DB fresh `openerp_test_s19_fix`, PostgreSQL/Redis thật, không H2 | **299/299 PASS**, 0 failure/0 error; `PlatformPasswordChangeFlowTest` 1/1 | [.s19-full-test-final.log](../08_testing/evidence/s19-full-test-final.log) |

**Kết luận:** platform admin không còn bị 403 ở account self-service trong full suite; BUG-304 `Resolved (QA retest)`. Không thay QA sign-off Sprint vì còn `BUG-301` High và Medium 306/307/308.

## 7. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-07 | QA tạo bug từ full suite; ghi nhận isolated PASS | QA/QC |
| 0.2 | 2026-12-07 | QA retest 1.1 PASS: allowlist account profile/change-password; 1/1; full suite 299/299; chuyển `Resolved (QA retest)` | QA/QC; TR-S19-001 1.1 |
