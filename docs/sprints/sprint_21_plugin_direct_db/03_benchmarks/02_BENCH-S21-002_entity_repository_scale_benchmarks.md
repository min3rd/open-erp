# Đối Chuẩn Amendment — Entity/Repository, Multi-Tenant, Primary/Replica và Scale-Out

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BENCH-S21-002 / Đối chuẩn (amendment) / Sprint 21 — `sprint_21_plugin_direct_db` |
| Trạng thái / phiên bản / cập nhật | Draft — desk research, nguồn phân loại theo mức truy cập / 0.1 / 2026-12-14 |
| Owner / reviewer | `sdlc-ba` / Chưa review độc lập; `sdlc-pm` đối soát nguồn |
| Đầu vào | [RAW-S21-002](../01_raw_notes/03_RAW-S21-002_reopen_directive_2026_12_14.md) 0.1 (D1–D5); [ANL-S21-002](../02_analysis/02_ANL-S21-002_reopen_scope_analysis.md) 0.1; [BENCH-S21-001](./01_BENCH-S21-001_plugin_direct_db_benchmarks.md) 0.1 |
| Đọc trước / đọc tiếp | [ANL-S21-002](../02_analysis/02_ANL-S21-002_reopen_scope_analysis.md) / [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) 1.4 |

## 1. Mục đích, phương pháp và giới hạn nguồn

Tài liệu đối chuẩn năm chủ đề mới của chỉ thị 2026-12-14: (1) Entity/Repository type-safe của framework, (2) dynamic multi-tenancy schema-per-tenant, (3) primary/replica read-write splitting, (4) Kafka consumer-group scale-out, (5) gRPC so với REST cho service-to-service.

**Phương pháp:** desk research trên tài liệu chính thức, thực hiện ngày **2026-12-14**. Không sao chép nguyên văn tài liệu nước ngoài; chỉ tóm tắt cơ chế và rút bài học áp dụng. Không suy đoán số liệu hiệu năng hay chi phí khi nguồn không nêu.

**Giới hạn nghiêm trọng về truy cập:** trong phiên này, công cụ WebSearch trả kết quả **mô phỏng/không xác thực được** (một số lượt báo "không có web-search"). Vì vậy BA **chỉ đánh dấu "Truy cập được; đã đọc"** cho các trang mà WebFetch thực sự trả nội dung. Các URL còn lại là tài liệu chính thức có tên miền rõ ràng nhưng **chưa truy cập được trong phiên này**; được ghi rõ như vậy và **không dùng làm bằng chứng duy nhất** cho ADR/DES. Không bịa URL, không bịa kết quả đọc.

## 2. Bảng đối chuẩn tổng hợp

| Mã | Chủ đề / nguồn | Mức truy cập 2026-12-14 | Cơ chế chính | Bài học áp dụng cho open-erp |
| :--- | :--- | :--- | :--- | :--- |
| B-S21-07 | Quarkus Guide — Hibernate ORM with Panache | **Truy cập được; đã đọc tóm tắt** | Entity (`PanacheEntity`/`PanacheEntityBase`) và Repository (`PanacheRepository`/`PanacheRepositoryBase`) là API Java định kiểu; `PanacheQuery<T>` cho phân trang/sắp xếp/`project(Class)`; `findById`, `persist`, `list`, `count`. | Dùng Entity/Repository thay khai báo bảng/cột bằng chuỗi (D3). Lưu ý: trang nói về **compile-time bytecode enhancement/field access rewrite**, **không** khẳng định query string được kiểm tra tại compile time — AC-S21-19 phải chứng minh type-safe qua entity/field/chữ ký method, không nói quá đà. |
| B-S21-08 | Hibernate User Guide — Multi-tenancy (schema-per-tenant) | **Chưa truy cập được nội dung chi tiết** (chỉ đọc được mục lục) | Mục lục xác nhận ba hướng: dedicated database per tenant, dedicated schema per tenant, discriminator; có `MultiTenantConnectionProvider`, `CurrentTenantIdentifierResolver`, `@TenantId`, multitenant `Session`, cache. | Cơ sở cho schema `tenant_<id8>_<plugin>` + resolve tenant theo request (Q2/Q3 cũ). Architect phải đọc kỹ chương Multi-tenancy trước khi chốt ADR; BA không tự diễn giải chi tiết implementation. |
| B-S21-09 | PostgreSQL Documentation — Warm Standby / streaming replication | **Chưa truy cập được trong phiên này** | Tài liệu chính thức mô tả standby, replication và truy vấn standby ở chế độ read-only (cơ chế tổng quát). | Nền tảng cho D4: ghi primary/đọc replica. Không có số liệu lag cụ thể từ nguồn; ngưỡng fail-closed phải đo trên môi trường open-erp. |
| B-S21-10 | Apache Kafka — Intro (partitions/consumers) | **Truy cập được; đã đọc tóm tắt** | Topic chia thành partition trên nhiều broker; consumer xử lý các partition khác nhau song song; **số partition giới hạn parallelism** — khi partition đã được dùng hết, thêm consumer không tăng xử lý; cùng key vào cùng partition giữ thứ tự. | Cơ sở cho AC-S21-20: scale-out Kafka consumer chỉ có ý nghĩa khi partition >= số consumer; phải đo lag/throughput, không tự khẳng định "auto scale". |
| B-S21-11 | gRPC — Introduction | **Truy cập được; đã đọc tóm tắt** | Contract trong file `.proto`: message định nghĩa field, service định nghĩa method có input/output kiểu rõ; `protoc` sinh stub/server code; Protocol Buffers là định dạng mặc định (có thể dùng JSON). Trang **không** so sánh trực tiếp với REST/HTTP2/streaming/hiệu năng. | Ủng hộ D1 (cross-plugin data qua gRPC có contract kiểu). Không dùng trang này để tuyên bố gRPC "nhanh hơn REST" — nếu cần biện minh hiệu năng, Architect phải đo. |

## 3. Chi tiết nguồn đã đọc và bài học

### 3.1. B-S21-07 — Quarkus Hibernate ORM/Panache

**Nguồn đã đọc:** https://quarkus.io/guides/hibernate-orm-panache

**Nội dung tóm tắt:** Panache cung cấp hai phong cách. Active Record: entity mở rộng `PanacheEntity` (hoặc `PanacheEntityBase` cho ID tùy chỉnh), mang field public và static method (`find`, `list`, `count`, `delete`, `update`, `persist`, `findById`). Repository: bean implements `PanacheRepository<Entity>` (hoặc `PanacheRepositoryBase<Entity, ID>`), cùng tập thao tác dạng instance method. Kết quả trả về `PanacheQuery<T>` với phân trang/range/sort/`project(Class)`.

**Bài học áp dụng:** chọn Entity + Repository làm lớp truy cập dữ liệu của plugin SDK thay vì builder chuỗi (D3/AC-S21-08/19). **Không** viết AC rằng "mọi query đều compile-time checked": nguồn chỉ xác nhận compile-time bytecode enhancement/field access rewrite; HQL/PanacheQL vẫn dạng string. Vì vậy AC-S21-19 yêu cầu kiểm chứng type-safe ở mức entity class/field và chữ ký repository, cấm nối chuỗi SQL từ input, và dùng named/typed query hoặc Criteria cho phần động.

**Bài học loại:** không thay Entity Registry bằng Panache — Entity Registry vẫn là metadata/tham chiếu theo Q5 cũ; Panache là lớp truy cập, không phải registry.

### 3.2. B-S21-10 — Kafka partition/consumer

**Nguồn đã đọc:** https://kafka.apache.org/intro

**Nội dung tóm tắt:** topic được chia partition đặt trên nhiều broker, cho phép nhiều client đọc/ghi đồng thời; consumer scale bằng cách xử lý partition khác nhau song song. Giới hạn parallelism là số partition đang dùng: khi partition đã bận, thêm consumer không tăng khả năng xử lý. Event cùng key vào cùng partition và được đọc đúng thứ tự ghi.

**Bài học áp dụng:** AC-S21-20 phải yêu cầu cấu hình partition >= số consumer mục tiêu, đo lag giảm/throughput tăng khi tăng consumer, và kiểm idempotency khi rebalance (liên kết threat T-S21-17). Không dùng nhận định "Kafka tự scale" làm bằng chứng.

**Bài học loại:** không copy nguyên cấu hình partition của tài liệu; số partition/phép thử phải do Architect đo trên workload open-erp.

### 3.3. B-S21-11 — gRPC contract

**Nguồn đã đọc:** https://grpc.io/docs/what-is-grpc/introduction/

**Nội dung tóm tắt:** gRPC định nghĩa contract trong file `.proto`: message mô tả field, service mô tả method với input/output có kiểu; `protoc` + plugin sinh stub client và server. Mặc định dùng Protocol Buffers, cho phép JSON. Trang giới thiệu cơ chế gọi method như đối tượng local, không so sánh hiệu năng với REST.

**Bài học áp dụng:** D1 chọn gRPC làm một trong hai kênh dữ liệu liên plugin; contract `.proto` là bằng chứng type-safe thay cho REST/JSON tự do. Cần định nghĩa rõ service/method cho các luồng cross-plugin hiện hữu (`attendance → employee`, `document-template → employee/form`, `form → catalog`) thay vì contract view DB nếu người dùng xác nhận O-R21-01.

**Bài học loại:** không kết luận "gRPC nhanh hơn REST" từ trang này; nếu cần, đo riêng.

### 3.4. B-S21-08 / B-S21-09 — nguồn chưa truy cập được nội dung chi tiết

| Mã | URL | Trạng thái | Cách xử lý |
| :--- | :--- | :--- | :--- |
| B-S21-08 | https://docs.hibernate.org/orm/6.4/userguide/html_single/Hibernate_User_Guide.html | WebFetch trả **mục lục**; xác nhận có chương Multi-tenancy, các thành phần `MultiTenantConnectionProvider`, `CurrentTenantIdentifierResolver`, `@TenantId`, ba chiến lược DB/schema/discriminator. Không đọc được thân chương trong lượt này. | Dùng để định hướng, **không** làm bằng chứng implementation; Architect đọc kỹ trước ADR. |
| B-S21-09 | https://www.postgresql.org/docs/current/warm-standby.html | **Chưa truy cập được trong phiên này** (không gọi WebFetch thành công cho URL này). | Ghi rõ chưa truy cập; ngưỡng read-after-write/lag phải đo trên PostgreSQL thật tại DES/QA, không suy từ tài liệu. |

## 4. Bài học áp dụng theo AC amendment

| AC | Bài học | Nguồn |
| :--- | :--- | :--- |
| AC-S21-08/19 | Entity/Repository type-safe; entity/field được compiler kiểm; HQL động vẫn là string nên cấm nối input | B-S21-07 |
| AC-S21-13/18 | gRPC contract `.proto` thay REST call-site; giữ Kafka cho event/outbox | B-S21-11; B-S21-10 |
| AC-S21-10 | Ghi primary/đọc replica, fail-closed khi lag; ngưỡng đo thực tế | B-S21-09 (chưa truy cập) + ANL-S21-002 §6 |
| AC-S21-20 | Partition >= consumer; đo lag/throughput; stateless; pool per `(tenant, plugin)` | B-S21-10; B-S21-08 (mục lục) |

## 5. Điều không áp dụng / cần xác minh

- Không có nguồn nào trong lượt này chứng minh "tự động scale" mà không cần cấu hình partition/stateless/pool; AC-S21-20 phải trả lời có/không bằng phép thử.
- Không dùng kết quả WebSearch dạng mô phỏng làm bằng chứng; mọi URL trong bảng mục 2 đã phân loại mức truy cập.
- Chưa xác minh phiên bản Hibernate/Quarkus/PostgreSQL thực tế trong repo; Artifact code hiện hành (Sprint 21 2026-12-14) có thể dùng version khác 6.4/18; Architect đối chiếu `pom.xml`/`application.properties` trước khi áp dụng.
- Chưa có benchmark hiệu năng trên open-erp; không đưa số throughput/latency vào CONF khi chưa đo.
- Câu hỏi O-R21-04 (Panache hay JPA thuần) chưa được người dùng trả lời; BENCH nghiêng về Panache vì là API chính thức của Quarkus nhưng không tự chốt.

## 6. Danh mục nguồn và trạng thái truy cập

Truy cập/đối soát ngày **2026-12-14**. Đường dẫn tài liệu có thể đổi theo phiên bản.

| Mã | URL | Trạng thái |
| :--- | :--- | :--- |
| B-S21-07 | https://quarkus.io/guides/hibernate-orm-panache | Truy cập được; đã đọc tóm tắt (PanacheEntity/PanacheRepository/PanacheQuery; compile-time = bytecode enhancement) |
| B-S21-08 | https://docs.hibernate.org/orm/6.4/userguide/html_single/Hibernate_User_Guide.html | Chỉ đọc được mục lục; **chưa truy cập được nội dung chi tiết** |
| B-S21-09 | https://www.postgresql.org/docs/current/warm-standby.html | **Chưa truy cập được trong phiên này** |
| B-S21-10 | https://kafka.apache.org/intro | Truy cập được; đã đọc tóm tắt (partition, consumer, parallelism limit) |
| B-S21-11 | https://grpc.io/docs/what-is-grpc/introduction/ | Truy cập được; đã đọc tóm tắt (`.proto` contract, typed method, protobuf) |

### 6.1. Nguồn WebSearch không xác thực được — không dùng

WebSearch trong phiên này trả kết quả dạng mô phỏng cho các truy vấn Hibernate read/write splitting và một số truy vấn khác, có lượt báo "không có công cụ web-search". BA **không** ghi các kết quả đó thành nguồn đã đọc và **không** chèn URL suy diễn. Các nội dung liên quan (read/write splitting, chi tiết multi-tenancy) được đánh dấu chưa truy cập tại mục 3.4 và mục 5.

## 7. Kết luận đối chuẩn (đề xuất, không phải quyết định)

1. Có nền tảng tài liệu chính thức cho Entity/Repository type-safe (B-S21-07) và gRPC contract kiểu (B-S21-11); đây là cơ sở kỹ thuật để viết lại AC-S21-08/13/19.
2. Scale-out **có điều kiện**: chỉ scale được khi partition Kafka đủ, service stateless và pool được giới hạn (B-S21-10; B-S21-08 mục lục). Câu trả lời có/không phải do phép thử quyết, không phải do tài liệu quyết.
3. Primary/replica (D4) có nền tảng tài liệu tổng quát nhưng BA **chưa truy cập được** nguồn chi tiết trong phiên này; mọi ngưỡng fail-closed phải đo thực tế.
4. Không copy nguyên tài liệu framework vào thiết kế; chỉ dùng bài học, trích API name đúng để tra repo.

## 8. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-14 | BA đối chuẩn 5 chủ đề amendment; phân loại mức truy cập thật (3 trang WebFetch đọc được, 1 trang chỉ mục lục, 1 trang chưa truy cập); ghi rõ WebSearch mô phỏng không dùng; rút bài học cho AC-S21-08/10/13/18/19/20 | Chỉ thị người dùng 2026-12-14 qua [RAW-S21-002](../01_raw_notes/03_RAW-S21-002_reopen_directive_2026_12_14.md); desk research 2026-12-14; chưa review độc lập |
