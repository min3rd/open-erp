# ADR-S19-002 — Read/Write Datasource, Read-Your-Writes và PgBouncer

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | ADR-S19-002 / Architecture Decision Record / Sprint 19 (`sprint_19_platform_hardening`) |
| Trạng thái / phiên bản / cập nhật | Accepted (Self-reviewed, owner-directed) / 1.0 / 2026-12-06 |
| Owner / reviewer | `sdlc-architect` / Reviewer kỹ thuật + DevOps chưa xác nhận (Q5) |
| Đầu vào | [RAW-S19-001](../01_raw_notes/01_RAW-S19-001_platform_hardening_requirements.md) mục 2.2; [ANL-S19-001](../02_analysis/01_ANL-S19-001_platform_hardening_analysis.md) US-S19-02/BR-S19-04,06,07; [CONF-S19-001](../04_confirmation/01_CONF-S19-001_sprint_19_scope_and_ac.md) AC-S19-05..07; baseline `e6be3e9d` |
| Đọc trước / đọc tiếp | [SOL-S19-001](./01_SOL-S19-001_platform_hardening_solution.md) · [ADR-S19-001](./03_ADR-S19-001_rls_session_tenant_guc.md) / [DES-DB-S19-001](../06_designs/db/01_DES-DB-S19-001_rls_tenant_base_entity.md) · [DES-ARCH-S19-001](../06_designs/architecture/01_DES-ARCH-S19-001_tranche_1_runtime_and_dataflow.md) |

> [!IMPORTANT]
> **Lịch sử 0.1 — Proposed, không phải quyết định đã duyệt.** Chờ `CONF-S19-001` được ký, Q5 có câu trả lời và reviewer kỹ thuật chấp thuận. Các ngưỡng pool/lag trong tài liệu là **Đề xuất**, không phải số liệu đo.

> Implementation baseline: [IMP-S19-001](./07_IMPLEMENTATION_BASELINE-S19-001.md)
> Bản 1.0 chuyển theo owner direction 2026-12-06; các mục "điều kiện chuyển Accepted"/"gate" bên dưới giữ làm lịch sử 0.1; reviewer độc lập vẫn Pending.

## 1. Bối cảnh

### 1.1. Vấn đề

Một datasource duy nhất chịu cả đọc và ghi; replica chỉ được dùng cho health check. Khi số tenant/plugin tăng, primary chịu toàn bộ tải đọc, pool 16 connection dễ cạn, và không có đường mở rộng ngoài scale dọc.

Bằng chứng tại baseline `e6be3e9d`:

| Nội dung | Kết quả | Đường dẫn |
| :--- | :--- | :--- |
| Datasource | Một datasource, `max-size=16`, `min-size=2` | `src/backend/src/main/resources/application.properties` khoảng dòng 24–29 |
| Replica | Chỉ service Docker profile `full`/`replica` cổng 5433 | `docker-compose.yml` khoảng dòng 53–74 |
| Kiểm tra replica | `pg_is_in_recovery()`/lag trong health check, không định tuyến | `src/backend/src/main/java/com/vn9melody/openerp/modules/platform/service/PlatformHealthService.java` |
| PgBouncer | Không có trong repo | Toàn repo |
| Read/write trong code | Không có datasource/annotation định tuyến | `src/backend` (grep) |

### 1.2. Ràng buộc

- **Quy định:** tenant context phải đi cùng mọi truy vấn, kể cả truy vấn đọc replica.
- **Quy định:** không tin `tenant_id` client; auth/RBAC luôn là nguồn sự thật mới nhất.
- **Ràng buộc:** PgBouncer transaction pooling **không giữ session state**; `SET` session-level, prepared statement session-scoped, advisory lock session-scoped không dùng được.
- **Ràng buộc:** PostgreSQL 16; JDBC driver PostgreSQL; Quarkus 3.15.1/Agroal.

## 2. Quyết định

### 2.1. Hai datasource độc lập

| Datasource | Vai trò | Mặc định | Ghi chú |
| :--- | :--- | :--- | :--- |
| `write` (mặc định) | Primary, mọi mutation, auth/RBAC, đọc cần dữ liệu mới nhất | `quarkus.datasource.jdbc.url` | Giữ tên mặc định để không phá code hiện có |
| `read` | Replica, chỉ danh sách/báo cáo được chỉ định | Cùng URL primary ở dev/test; URL replica khi bật profile | Tên logic `read`; inject qua `@DataSource("read")` |

- Định tuyến **tường minh**: chỉ method/repository được khai báo dùng `read` mới đi replica; mặc định là `write`.
- Không dùng `@Transactional(readOnly = true)` làm tín hiệu định tuyến: Hibernate read-only không đổi datasource và dễ tạo cảm giác sai.
- Đề xuất lớp `ReadQueryExecutor` (JDBC, datasource `read`) cho danh sách được chỉ định trong Tranche 1; Hibernate/Panache giữ `write`.
  - Lý do: tránh second persistence unit (tốn bộ nhớ, cấu hình mapping) khi nhu cầu Tranche 1 chỉ là một danh sách API hữu hạn.
  - Phương án thay thế (để sau): named persistence unit `read` nếu số endpoint đọc tăng và cần ORM.

### 2.2. Danh sách API đọc được chỉ định

Tranche 1 chỉ chuyển các endpoint thỏa **cả ba** điều kiện:

1. Chỉ đọc, không phụ thuộc dữ liệu vừa ghi trong cùng request;
2. Không phải auth/RBAC/permission/security context;
3. Dữ liệu cũ trong vài giây không làm sai nghiệp vụ (hoặc có read-your-writes bù).

Danh sách cụ thể do TASK-557 chốt và ghi trong DES/TR; đề xuất ban đầu: danh sách tenant (platform), audit log (platform), danh sách plugin (platform), danh sách phân trang không tham gia quyết định quyền. **Không** đưa vào: `SecurityContextService`, kiểm tra quyền, idempotency, plugin data gateway, bất kỳ truy vấn nào dùng để quyết định ghi.

### 2.3. Read-your-writes

Ba lớp bảo vệ:

| Lớp | Cơ chế | Phạm vi |
| :--- | :--- | :--- |
| L1 | `WriteTracker` request-scoped: mutation đặt cờ; mọi read trong cùng request dùng `write` | Trong một request |
| L2 | Cửa sổ read-your-writes: sau mutation, ghi Redis `ryw:{tenantId}:{userId}` TTL cấu hình (đề xuất 2s); read kiểm tra key và dùng `write` nếu còn | Xuyên request, nhiều instance |
| L3 | Replica-lag guard: nếu lag > ngưỡng (đề xuất 5s) hoặc không đọc được trạng thái replica → read dùng `write` và ghi metric | Toàn cục |

- Nếu Redis lỗi khi kiểm tra L2: **dùng `write`** (an toàn hơn dữ liệu cũ).
- Client có thể yêu cầu mạnh hơn bằng header `X-Consistency: strong` (đề xuất) cho màn hình nhạy cảm; header này chỉ có thể **siết** lên primary, không thể nới lỏng.
- Ngưỡng L2/L3 là cấu hình, không hardcode; giá trị cuối cùng phải đo với replica thật.

### 2.4. PgBouncer

| Tham số | Đề xuất | Lý do |
| :--- | :--- | :--- |
| `pool_mode` | `transaction` | Tăng mật độ connection; không giữ session state |
| `max_client_conn` | Theo tải đo được, khởi điểm 500 | Tránh cạn file descriptor |
| `default_pool_size` | Khởi điểm 20 mỗi database/user | Đo và chỉnh; không đặt quá cao hơn `max_connections` PostgreSQL |
| `min_pool_size` | 5 | Giữ kết nối ấm |
| `reserve_pool_size` | 5 | Burst ngắn |
| `server_reset_query` | Để trống | Không dùng reset query trong transaction pooling |
| `server_reset_query_always` | `0` | Tránh `DISCARD ALL` phá transaction pooling |
| `ignore_startup_parameters` | `extra_float_digits` (và tham số driver thực tế) | Tránh lỗi startup |
| `auth_type` | `scram-sha-256` | Không dùng `trust` ngoài local |
| JDBC `prepareThreshold` | `0` trong Tranche 1 | Tránh prepared statement session-scoped; đo lại nếu cần tối ưu |

- Tenant GUC vẫn đặt bằng `set_config('app.tenant_id', ?, true)` trong transaction (ADR-S19-001).
- Không dùng `SET search_path` session-level cho tenant Core; `search_path` của luồng plugin đã đặt trong transaction qua `PluginDataExecutor`, giữ nguyên.
- Nếu phiên bản PgBouncer hỗ trợ `max_prepared_statements` và được xác nhận, có thể bật lại prepared statement sau khi đo; **chưa kiểm chứng** phiên bản trong repo (repo chưa có PgBouncer).

### 2.5. Health, fallback và circuit

- Health check riêng: `write` (primary) và `read` (replica + lag). Readiness của app không phụ thuộc replica; nếu replica lỗi, app vẫn phục vụ bằng primary và báo `degraded`.
- Khi replica lỗi/lag cao: route read → `write`, metric `openerp.read_fallback_total{reason}`.
- Khi PgBouncer lỗi: app có thể trỏ trực tiếp PostgreSQL qua cấu hình khẩn cấp (rollback, Mục 5).
- Không retry mù các mutation; chỉ retry lỗi kết nối idempotent theo chính sách hiện có.

## 3. Phương án đã cân nhắc

| Phương án | Mô tả | Ưu điểm | Nhược điểm | Kết luận |
| :--- | :--- | :--- | :--- | :--- |
| **A. Hai datasource + định tuyến tường minh + PgBouncer transaction** | Như Mục 2 | Kiểm soát rõ, test được, rollback đơn giản | Cần sửa nơi dùng, cấu hình pool, vận hành PgBouncer | **Chọn** |
| B. Giữ một datasource | Không đổi | Không rủi ro | Không giải quyết tải đọc; primary tiếp tục chịu toàn bộ | Loại |
| C. Annotation magic (`@ReadOnly`, `@Transactional(readOnly)`) | Tự định tuyến theo annotation | Ít sửa code | Hibernate không tự đổi datasource; dễ định tuyến nhầm; khó kiểm chứng | Loại |
| D. PgBouncer session pooling | Giữ session state | Tương thích `SET` session | Không tăng mật độ connection; session state vẫn rò giữa request | Loại |
| E. Không dùng PgBouncer | Kết nối trực tiếp | Đơn giản | Cạn connection khi số instance/tenant tăng; không có lớp pool tập trung | Loại cho deploy; giữ làm đường rollback |

## 4. Hệ quả

### 4.1. Nhất quán

- Đọc replica là **eventual**; màn hình phải chịu được dữ liệu cũ vài giây hoặc được đánh dấu strong.
- Auth/RBAC/permission luôn đọc primary; không có ngoại lệ.
- Read-your-writes là heuristic theo thời gian, không phải bảo đảm tuyệt đối; test phải đo với replica thật và ghi rõ giới hạn.

### 4.2. Pool sizing

- `write` pool (Agroal) và `read` pool tách biệt; tổng connection vật lý = client pool × PgBouncer server pool. Cần tính theo `max_connections` PostgreSQL và số replica app.
- Đề xuất khởi điểm: write 16, read 8 mỗi instance; PgBouncer `default_pool_size=20`; đo lại trước khi chốt.
- Không đặt `max-size` lớn hơn nhu cầu thực tế; pool lớn làm tăng connection giữ idle.

### 4.3. Prepared statement

- `prepareThreshold=0` làm mất lợi ích prepare server-side; đổi lại tương thích transaction pooling. Đo chi phí trước/sau; nếu cần, bật `max_prepared_statements` của PgBouncer sau khi xác nhận phiên bản.
- Tuyệt đối không dùng `PGStatement.setPrepareThreshold(1)` mặc định mà không kiểm tra pooling.

### 4.4. Observability

- Metric: `openerp.db.pool.active{datasource}`, `openerp.db.pool.wait_seconds{datasource}`, `openerp.read_replica_lag_seconds`, `openerp.read_fallback_total{reason}`, `openerp.pgbouncer.pool_wait_seconds`.
- Log một dòng khi fallback read → write, có `tenant_id` (không PII) và lý do.
- Alert: lag vượt ngưỡng, pool wait cao, fallback tăng bất thường.

### 4.5. Local dev

| Profile | `write` | `read` | PgBouncer |
| :--- | :--- | :--- | :--- |
| default/dev | `localhost:5432/openerp_dev` | Cùng primary (routing vẫn được test ở mức code) | Không bắt buộc |
| `replica` | primary | `localhost:5433/openerp_dev` | Không bắt buộc |
| `pooler` (đề xuất) | Qua PgBouncer 6432 | Qua PgBouncer 6432/6433 | Bật service PgBouncer |
| `test` | PostgreSQL thật (không H2) | Cùng primary trừ test replica | Không bắt buộc; smoke riêng |

- AC-S19-05 cần môi trường có replica thật; QA phải bật profile `replica` (hoặc CI tương đương) và ghi rõ trong TR. Không được tuyên bố Pass nếu chỉ chạy read trỏ primary.

## 5. Rollout và rollback

| Bước | Hành động | Điều kiện | Rollback |
| :--- | :--- | :--- | :--- |
| 1 | Thêm datasource `read` (trỏ primary), chưa dùng | Suite hiện có pass | Xóa cấu hình `read` |
| 2 | Bật `ReadQueryExecutor` cho 1 endpoint đọc ít rủi ro | Test so sánh kết quả read/write | Tắt cờ `openerp.datasource.read.enabled=false` |
| 3 | Bật read-your-writes L1/L2 + lag guard | Đo lag thật; test ghi-rồi-đọc | Tắt L2, giữ L1 |
| 4 | Trỏ `read` sang replica ở staging | Replica đồng bộ; lag trong ngưỡng | Trỏ `read` về primary |
| 5 | Dựng PgBouncer trước primary/replica; chuyển URL | Smoke 2 transaction/2 tenant pass | Trỏ URL trực tiếp PostgreSQL |
| 6 | Mở rộng danh sách endpoint đọc | Mỗi endpoint có test + review | Thu hẹp danh sách |
| 7 | Production | Runbook + alert + backup | Rollback theo bước tương ứng |

## 6. Verification và truy vết AC

| AC | Kịch bản kiểm | Kỳ vọng | Môi trường |
| :--- | :--- | :--- | :--- |
| AC-S19-05 | Ghi qua `write`; đọc qua `read` với profile replica; health riêng | Dữ liệu ghi vào primary; đọc replica thấy; health báo riêng | PostgreSQL thật + replica profile |
| AC-S19-06 | Ghi rồi đọc ngay (cùng request và request kế tiếp) | Read dùng primary trong cửa sổ RYW; không trả dữ liệu cũ gây sai nghiệp vụ | PostgreSQL thật + replica |
| AC-S19-07 | Smoke qua PgBouncer: 2 transaction liên tiếp, 2 tenant; chạy 2 lần | Không lỗi prepared statement; GUC không rò; pool ổn định | PgBouncer + PostgreSQL thật |

Bổ sung:

- Test fallback: dừng replica hoặc đặt lag giả lập → read chuyển primary, metric tăng.
- Test auth/RBAC: luôn đọc primary (không phụ thuộc replication).
- Test cấu hình: `prepareThreshold=0` hiện diện trong URL/pool; không có `SET` session-level trong code.

## 7. Điều kiện chuyển Accepted

1. `CONF-S19-001` được ký; Q5 trả lời (managed/self-hosted, môi trường nào bắt buộc transaction pooling).
2. Reviewer kỹ thuật chấp thuận; DevOps xác nhận pool sizing/credential/runbook.
3. Có môi trường replica + PgBouncer thật để chạy AC-05/07; kết quả được ghi trong TR-S19-001.

## 8. Tham chiếu

- PgBouncer: `features.html`, `config.html` (đối chuẩn tại BENCH-S19-001 B-S19-02).
- PostgreSQL: `sql-set` (đối chuẩn tại BENCH-S19-001 B-S19-01).
- [DES-DB-S19-001](../06_designs/db/01_DES-DB-S19-001_rls_tenant_base_entity.md) mục 7.
- [ADR-S19-001](./03_ADR-S19-001_rls_session_tenant_guc.md).

## 9. Lịch sử

| Phiên bản | Ngày | Thay đổi | Người review/phê duyệt và nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | Khởi tạo ADR Proposed: hai datasource, định tuyến tường minh, read-your-writes 3 lớp, PgBouncer transaction pooling, rollout/rollback | `sdlc-architect` soạn; chưa review độc lập; chưa Accepted |
| 1.0 | 2026-12-06 | Chuyển sang Accepted (Self-reviewed, owner-directed) theo owner direction 2026-12-06; tham chiếu IMP-S19-001; reviewer độc lập/QA vẫn Pending | `sdlc-architect` self-review; không phải chữ ký khách hàng |
