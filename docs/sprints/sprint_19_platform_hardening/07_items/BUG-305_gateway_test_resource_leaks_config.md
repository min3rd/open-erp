# BUG-305: `GatewayStubResource` rò `gateway-url` sang test khác, 2 gateway test fail trong full suite

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-305` |
| **Sprint** | Sprint 19 — `sprint_19_platform_hardening` |
| **Loại** | Test isolation / G3 gateway |
| **Mức độ** | `Medium` — full suite fail, không phải lỗi chức năng production đã chứng minh |
| **Trạng thái** | `Resolved (QA retest)` — 2026-12-07; `PluginDataGatewayTest` 18/18 và full suite 299/299 PASS |
| **Owner** | Developer G3 (test infrastructure) |
| **Phát hiện** | Full suite `mvn -f src/backend/pom.xml test`; log `s19-full-test.log` |
| **Liên quan** | `FEAT-57`, `TASK-561`, `PluginDataGatewayProxyTest`, `PluginDataGatewayTest`, AC-S19-09, AC-S19-10 |
| **Bằng chứng** | 1.0: `s19-full-test.log` dòng 610-640; `GatewayStubResource.start()` trả config `openerp.plugin.data.gateway-url`. Retest 1.1: `.s19-full-test-final.log` 299/299, `PluginDataGatewayTest` 18/18, proxy 1/1 |

## 1. Hiện tượng

Full suite:

```text
PluginDataGatewayTest.grpcRejectsRequestWithoutToken:496 expected: not <null>
PluginDataGatewayTest.grpcExecuteUsesServiceTokenAndReturnsRows:484 expected: <2> but was: <1>
```

Hai test này PASS khi chạy riêng và trong targeted G3/G4 12/12. Trong full suite, `PluginDataGrpcService.execute` proxy sang gateway stub thay vì chạy local executor:

- `grpcExecuteUsesServiceTokenAndReturnsRows` nhận 1 row `"proxied"` thay vì 2 row tenant.
- `grpcRejectsRequestWithoutToken` không nhận lỗi vì gateway stub không kiểm token.

## 2. Nguyên nhân

`PluginDataGatewayProxyTest` khai báo:

```java
@QuarkusTestResource(GatewayStubResource.class)
```

`GatewayStubResource.start()` trả về config cho **toàn bộ Quarkus test application**:

```java
return Map.of("openerp.plugin.data.gateway-url", "http://localhost:" + server.getPort());
```

Quarkus dùng chung test application cho nhiều `@QuarkusTest` class, nên config gateway còn hiệu lực khi `PluginDataGatewayTest` chạy sau đó. `PluginDataGrpcService` thấy `gatewayClient.enabled()` và proxy sang stub, bỏ qua identity resolver và local executor.

## 3. Kỳ vọng

- Test resource chỉ áp dụng cho class được annotate (`restrictToAnnotatedClass = true`) hoặc dùng profile/port riêng.
- `PluginDataGatewayTest` luôn chạy local executor, không bị ảnh hưởng bởi test proxy.
- Full suite xanh và kết quả không phụ thuộc thứ tự class.

## 4. Cách tái hiện

1. Chạy full suite trên PostgreSQL thật:
   ```bash
   mvn -f src/backend/pom.xml test \
     -Dquarkus.datasource.jdbc.url=jdbc:postgresql://localhost:5432/openerp_test_s19
   ```
2. Quan sát 2 failure `PluginDataGatewayTest` như trên.
3. Chạy riêng `-Dtest=PluginDataGatewayTest`: PASS 18/18.
4. Chạy `-Dtest=PluginDataGatewayProxyTest,PluginDataGatewayTest` cùng JVM để tái hiện nhanh.

## 5. Đề xuất xử lý

- Sửa `@QuarkusTestResource(value = GatewayStubResource.class, restrictToAnnotatedClass = true)` hoặc tương đương để không rò config.
- Hoặc tách profile test riêng cho proxy và đảm bảo `gateway-url` trống ở các class khác.
- Bổ sung kiểm tra thứ tự test/CI để tránh tái diễn.

## 6. Retest 1.1 — 2026-12-07

**Trạng thái sau retest:** `Resolved (QA retest)`.

### 6.1. Fix đã kiểm chứng

- `PluginDataGatewayProxyTest` đổi sang `@QuarkusTestResource(value = GatewayStubResource.class, restrictToAnnotatedClass = true)` để config `openerp.plugin.data.gateway-url` không rò sang test application dùng chung.
- `PluginDataGatewayTest` chạy lại local executor, không proxy sang gateway stub; kết quả không còn phụ thuộc thứ tự class.

### 6.2. Kết quả chạy lại

| Hạng mục | Lệnh | Kết quả | Bằng chứng |
| :--- | :--- | :--- | :--- |
| Gateway local executor | Full backend suite, `PluginDataGatewayTest` | **18/18 PASS** | [.s19-full-test-final.log](../08_testing/evidence/s19-full-test-final.log) |
| Gateway proxy | Full backend suite, `PluginDataGatewayProxyTest` | **1/1 PASS** | [.s19-full-test-final.log](../08_testing/evidence/s19-full-test-final.log) |
| Full backend suite | `mvn -f src/backend/pom.xml test` trên DB fresh `openerp_test_s19_fix`, PostgreSQL/Redis thật, không H2 | **299/299 PASS**, 0 failure/0 error, BUILD SUCCESS | [.s19-full-test-final.log](../08_testing/evidence/s19-full-test-final.log) |

**Kết luận:** config không còn rò giữa test class; BUG-305 `Resolved (QA retest)`. Không thay QA sign-off Sprint vì còn `BUG-301` High và Medium 306/307/308.

## 7. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-07 | QA tạo bug từ full suite; xác định config leak của `GatewayStubResource` | QA/QC |
| 0.2 | 2026-12-07 | QA retest 1.1 PASS: `restrictToAnnotatedClass = true`; PluginDataGatewayTest 18/18; full suite 299/299; chuyển `Resolved (QA retest)` | QA/QC; TR-S19-001 1.1 |
