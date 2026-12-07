# BUG-302: Role runtime RLS không có quyền CREATE database, plugin install/upgrade trả 500

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-302` |
| **Sprint** | Sprint 19 — `sprint_19_platform_hardening` |
| **Loại** | Backend / Plugin lifecycle / RLS runtime role regression |
| **Mức độ** | `High` — chặn cài/nâng cấp/gỡ plugin qua API; 12 test full suite fail |
| **Trạng thái** | `Resolved (QA retest)` / **Done (QA)** — 2026-12-07; full suite 299/299 PASS trên DB fresh `openerp_test_s19_fix` |
| **Owner** | Developer G1/G3 (plugin lifecycle) + Architect (quyết định role provisioning) |
| **Phát hiện** | Full suite `mvn -f src/backend/pom.xml test` trên `openerp_test_s19`; log `s19-full-test.log` |
| **Liên quan** | `FEAT-54`, `TASK-555`, `FEAT-57`, `TASK-561`, `FEAT-58`; AC-S19-02, AC-S19-09, NFR-S19-03 |
| **Bằng chứng** | 1.0: `s19-full-test.log` dòng 2318-2330 và 890-900; stack trace `TenantDatasourceService.ensureDatasource:47`; `TenantGucFilter.applyRuntimeRole()`. Retest 1.1: `.s19-full-test-final.log` (299/299 PASS; plugin lifecycle 13/13, bundle 3/3) |

## 1. Hiện tượng

Full backend suite trên PostgreSQL thật (`openerp_test_s19`) có **16 failure**, trong đó **12 failure** cùng một nguyên nhân:

- `PluginLifecycleApiTest`: 10/13 test fail, expected 200 nhưng thực tế 500.
- `PluginBundleImageApiTest`: 2/3 test fail, expected 200 nhưng thực tế 500.

Stack trace gốc:

```text
ERROR: permission denied for database openerp_test_s19
  at TenantDatasourceService.ensureDatasource(TenantDatasourceService.java:47)
  at PluginLifecycleService.install(PluginLifecycleService.java:186)
...
ERROR: current transaction is aborted, commands ignored until end of transaction block
  insert into plugin_operation_logs (...)
```

`TenantDatasourceService.ensureDatasource` chạy `CREATE SCHEMA IF NOT EXISTS ...` trong transaction của request. Request tenant đã bị `TenantGucFilter` đổi sang role `openerp_app` (`SET LOCAL ROLE openerp_app`). Role này được tạo `NOCREATEDB` và migration `V10.0.0` chỉ grant `USAGE` trên schema `public`, DML trên bảng/sequence; **không grant `CREATE` trên database**.

## 2. Kỳ vọng

- Cài/nâng cấp/gỡ plugin qua API phải trả 200 và hoàn tất provisioning schema như trước Sprint 19.
- Việc tạo schema/role plugin phải chạy bằng role có quyền phù hợp (owner/migration role hoặc job provisioning được đặt tên), không làm yếu least privilege của role runtime.
- Full suite backend phải xanh trên PostgreSQL thật; các test `PluginLifecycleApiTest`, `PluginBundleImageApiTest` không được 500.

## 3. Thực tế

- Role runtime `openerp_app` không có `CREATE` trên database, nên `CREATE SCHEMA` fail SQLState `42501`.
- Lỗi xảy ra trong transaction đã mở; các insert audit/operation log sau đó fail `25P02` (transaction aborted), làm API trả 500.
- Targeted G1/G2/G6 24/24 PASS vì các test này không gọi `CREATE SCHEMA`; lỗi chỉ lộ khi chạy full suite có plugin lifecycle.

## 4. Cách tái hiện

1. Dùng PostgreSQL thật, DB tạo mới từ migration (chưa grant tay), role owner `openerp` và role `openerp_app` do migration tạo.
2. Chạy full suite:
   ```bash
   mvn -f src/backend/pom.xml test \
     -Dquarkus.datasource.jdbc.url=jdbc:postgresql://localhost:5432/openerp_test_s19
   ```
3. Quan sát `PluginLifecycleApiTest` và `PluginBundleImageApiTest`: 12 test fail 500, log có `permission denied for database openerp_test_s19`.
4. Hoặc gọi API cài plugin bằng token tenant; request đi qua `TenantGucFilter` và fail tại `TenantDatasourceService.ensureDatasource`.

### 4.1. Ghi chú môi trường 2026-12-07

Sau full suite, QA kiểm tra ACL `openerp_test_s19` thấy `openerp_app=C/openerp` — grant `CREATE` này **không có trong migration/repo** (đã grep `GRANT CREATE ON DATABASE`: 0 kết quả), tức DB test đã bị grant tay ngoài luồng. Vì vậy:

- Kết quả full suite 16 fail là trên DB trước khi có grant tay.
- Retest BUG-302 phải dùng **database mới tạo từ migration** (không dùng DB đã grant tay), nếu không sẽ che mất lỗi.
- Evidence: `evidence/s19-rls-gap-evidence.log` ghi ACL và xác nhận migration không grant.

## 5. Đề xuất xử lý

- Tách provisioning schema/role plugin sang job/role platform được cấp quyền có kiểm soát, không chạy trong transaction request tenant.
- Hoặc cấp `CREATE` trên database cho role provisioning riêng (không cấp cho `openerp_app`) và cấu hình service dùng role đó.
- Bổ sung test hồi quy: cài plugin thành công dưới role runtime RLS; schema/role được tạo đúng; không rò quyền owner.
- Ghi rõ quyết định trong ADR-S19-001/DES-DB và TR retest.

## 6. Retest 1.1 — 2026-12-07

**Trạng thái sau retest:** `Resolved (QA retest)` / **Done (QA)**.

### 6.1. Fix đã kiểm chứng

- `TenantDatasourceService` mở connection provisioning riêng bằng role owner/provisioner qua `openerp.plugin.provisioning.username` / `openerp.plugin.provisioning.password` (fallback datasource mặc định), không chạy DDL/DCL trong transaction request của role runtime `openerp_app`.
- `PluginBundleImageService` suspend transaction quanh bước build bundle image để build không chạy trong transaction request và lỗi builder không đánh dấu transaction rollback-only.
- Migration `V10.2.0` đã được xóa; không còn file `V10.2.0` trong `src/backend/src/main/resources/db/migration`.
- Retest dùng DB fresh `openerp_test_s19_fix` tạo từ migration (không dùng DB 1.0 đã bị grant tay `openerp_app=C/openerp`).

### 6.2. Kết quả chạy lại

| Hạng mục | Lệnh | Kết quả | Bằng chứng |
| :--- | :--- | :--- | :--- |
| Targeted plugin/password | `mvn -f src/backend/pom.xml test -Dtest=PlatformPasswordChangeFlowTest,PluginLifecycleApiTest,PluginBundleImageApiTest` trên DB fresh `openerp_test_s19_fix` | **17/17 PASS** (`1 + 13 + 3`); không còn 500/`permission denied` | [.s19-full-test-final.log](../08_testing/evidence/s19-full-test-final.log) xác nhận `PluginLifecycleApiTest` 13/13, `PluginBundleImageApiTest` 3/3, `PlatformPasswordChangeFlowTest` 1/1 |
| Full backend suite | `mvn -f src/backend/pom.xml test` trên DB fresh `openerp_test_s19_fix`, PostgreSQL/Redis thật, không H2 | **299/299 PASS**, 0 failure, 0 error, BUILD SUCCESS | [.s19-full-test-final.log](../08_testing/evidence/s19-full-test-final.log) |

**Kết luận:** BUG-302 đủ điều kiện đóng ở mức QA; lỗi 1.0 vẫn giữ trong lịch sử. Full suite xanh không thay QA sign-off Sprint vì còn `BUG-301` High và Medium 306/307/308.

## 7. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-07 | QA tạo bug từ full suite 299 test/16 fail; nhóm 12 fail cùng root cause CREATE SCHEMA permission | QA/QC |
| 0.2 | 2026-12-07 | QA retest 1.1 PASS: provisioning role riêng + bundle suspend transaction; targeted 17/17, full suite 299/299; chuyển `Resolved (QA retest)` / `Done (QA)` | QA/QC; TR-S19-001 1.1; `.s19-full-test-final.log` |
