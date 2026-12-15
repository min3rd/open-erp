# Phân Tích Mở Lại — Sprint 21: Entity/Repository, Zero-REST Cross-Plugin và Scale-Out

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | ANL-S21-002 / Phân tích yêu cầu (amendment) / Sprint 21 — `sprint_21_plugin_direct_db` |
| Trạng thái / phiên bản / cập nhật | Draft — đề xuất, chờ xác nhận lại phần scope bị đảo ngược / 0.1 / 2026-12-14 |
| Owner / reviewer | `sdlc-ba` / Chưa review độc lập; `sdlc-pm` đối soát nguồn; người dùng xác nhận phần đổi |
| Đầu vào | [RAW-S21-002](../01_raw_notes/03_RAW-S21-002_reopen_directive_2026_12_14.md) 0.1 (nguyên văn + decode D1–D5); [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) 1.3; [ANL-S21-001](./01_ANL-S21-001_plugin_direct_db_analysis.md) 0.1; [BENCH-S21-002](../03_benchmarks/02_BENCH-S21-002_entity_repository_scale_benchmarks.md) 0.1 |
| Đọc trước / đọc tiếp | [RAW-S21-002](../01_raw_notes/03_RAW-S21-002_reopen_directive_2026_12_14.md) · [ANL-S21-001](./01_ANL-S21-001_plugin_direct_db_analysis.md) / [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) 1.4 · [BENCH-S21-002](../03_benchmarks/02_BENCH-S21-002_entity_repository_scale_benchmarks.md) |

> [!IMPORTANT]
> Tài liệu này **phân tích thay đổi**, không thiết kế kỹ thuật, không code và không tự trả lời câu hỏi mở. Nguồn quyết định là chỉ thị của người dùng 2026-12-14 ([RAW-S21-002](../01_raw_notes/03_RAW-S21-002_reopen_directive_2026_12_14.md) mục 1). PM/BA ghi nhận, **không tự ký thay khách hàng**. ANL-S21-001 vẫn là phân tích gốc cho phần không bị đảo ngược.

## 1. Problem statement

Sprint 21 đã đóng kỹ thuật ngày 2026-12-14 (`TR-S21-001` 1.6 PASS, DoD `REV-S21-002` 2.0 PASS). Người dùng cùng ngày ra chỉ thị **"sprint 21 chưa đạt … sửa lại hoàn toàn sprint 21 đi"**. Vấn đề không phải lỗi chức năng mà là **kiến trúc bị duyệt sai hướng ở hai điểm**:

1. **Lớp truy cập dữ liệu (Q6 cũ):** quyết định "SQL/ORM tự do" dẫn đến việc khai báo bảng/cột bằng chuỗi (SQL builder, `PluginSqlQuery`, query descriptor, `queryPage`, map key dạng `ResponseKey`). Người dùng yêu cầu bỏ kiểu khai báo chuỗi, dùng **Entity + Repository của framework** để type-safe/compile-time checked.
2. **Kênh dữ liệu liên plugin (Q7 cũ):** quyết định "bỏ gRPC và Internal Write Proxy, giữ Kafka" là không đúng ý muốn. Người dùng yêu cầu dữ liệu giữa plugin **chỉ qua gRPC hoặc message broker**, **xóa hoàn toàn REST** (kể cả các endpoint internal proxy/settlement/legacy và REST client plugin→plugin/plugin→Core dùng cho data).
3. **Khả năng scale (D2/D4):** chỉ thị hỏi trực tiếp "auto scale nổi không?" và yêu cầu hỗ trợ master (read-write)/slave (read-only) để scale lớn. CONF 1.3 có AC-S21-10 (primary/replica) nhưng **chưa có AC bắt buộc chứng minh scale-out có/không kèm bằng chứng**.

Hệ quả: phải mở lại Steps 04–09 của Sprint 21. BA chỉ làm Steps 01–04 amendment; Architect/Developer/QA/PM xử lý phần còn lại theo gate mới. Không tạo Sprint 22.

## 2. Changed scope — in-scope / out-of-scope

### 2.1. In-scope (mới hoặc siết lại theo chỉ thị)

| Nhóm | Thay đổi so với CONF 1.3 | Nguồn |
| :--- | :--- | :--- |
| C1. Lớp dữ liệu | Thay SQL/string descriptor bằng Entity + Repository (Panache/JPA), type-safe; 0 khai báo table/column bằng chuỗi cho data access; giữ injection safety và least privilege (không hạ cấp). | D3; AC-S21-08/19 |
| C2. Cross-plugin | Dữ liệu plugin↔plugin chỉ gRPC hoặc Kafka; xóa mọi REST data call-site; giữ dual-mode/regression `SAAS` + `SINGLE_COMPANY` theo Q11/Q12. | D1; AC-S21-13/18 |
| C3. Primary/replica | Ghi primary, đọc replica; read-after-write có cửa sổ xác định; **fail-closed** khi replica lag/lỗi thay vì âm thầm trả dữ liệu cũ. | D4; AC-S21-10 |
| C4. Scale-out | Bằng chứng có/không tự động scale out: service stateless, tenant context không giữ in-memory, pool theo `(tenant, plugin)`, Kafka consumer-group scale-out, phép thử tải/scale. | D2; AC-S21-20 |
| C5. Sửa toàn bộ | Rà soát lại CONF/SOL/ADR/DES/item/code/test/QA/DoD của Sprint 21 theo A1–A4; ghi rõ AC bị đảo ngược, không hạ cấp AC còn lại. | D5 |

### 2.2. Out-of-scope / giữ nguyên

Không tạo Sprint 22; không sửa `AGENTS.md`/`.agents/rules` (PM sau ADR); không tạo item/code ở bước BA; không mở MongoDB/Redis trực tiếp; không đổi Q1–Q5, Q8–Q14, A1, phần còn lại của A3 trừ phần bị supersede; không hạ cấp tenant isolation, credential, migration/backup proof gate, audit, E2E một TR canonical.

## 3. Tác động lên AC-S21-01…17 (không hạ cấp)

| AC | Đánh giá | Hành động |
| :--- | :--- | :--- |
| AC-S21-01…07 | **Giữ nguyên** (connection info, tenant isolation, role, Core-table read, credential, migration, DDL) | Không sửa; truy vết Q1–Q5/Q13 giữ nguyên. |
| AC-S21-08 | **Bị đảo ngược bởi Q6 mới** | Viết lại: Entity/Repository type-safe, 0 table/column/descriptor string; giữ injection safety/least privilege (xem mục 4). |
| AC-S21-09 | **Giữ nguyên** (quota/timeout) | Không sửa. |
| AC-S21-10 | **Siết theo D4** | Thêm fail-closed replica lag/error, routing ghi→primary/đọc→replica rõ ràng; không bỏ read-after-write cũ. |
| AC-S21-11, 12 | **Giữ nguyên** | Không sửa. |
| AC-S21-13 | **Bị đảo ngược bởi Q7 mới** | Viết lại: cross-plugin chỉ gRPC/Kafka, ZERO REST; giữ 9-plugin dual-mode, Kafka outbox, regression `SAAS`/`SINGLE_COMPANY` (xem mục 4). |
| AC-S21-14…17 | **Giữ nguyên** (backup proof gate, docs, UI, E2E/TR canonical) | Không sửa. Lưu ý AC-S21-15 nhắc ADR sửa rule #24/§2.7 — nội dung ADR phải đổi theo amendment. |
| Mới | AC-S21-18, 19, 20 | Bổ sung: zero-REST call-site count, entity/repository conversion count, scale-out proof yes/no. |

Nguyên tắc: khi AC bị thay thế, **mạnh hơn hoặc bằng** AC cũ trên các trục cũ (tenant, credential, audit, regression); phần duy nhất bị bỏ là cơ chế bị chỉ thị đảo ngược, có nguồn 2026-12-14. Không dùng từ "Approved" cho AC mới khi chưa có xác nhận lại.

## 4. User stories và business rules bổ sung

Các US/BR dưới đây là **đề xuất của BA**, kế thừa US-S21-01…10/BR-S21-01…18 của ANL-S21-001.

| Mã | User story / quy tắc | Truy vết |
| :--- | :--- | :--- |
| US-S21-11 | Là plugin developer, tôi muốn dùng Entity/Repository được kiểm tra kiểu để truy cập dữ liệu plugin mà không phải khai báo bảng/cột bằng chuỗi. | D3; AC-S21-08/19 |
| US-S21-12 | Là architect, tôi muốn mọi dữ liệu liên plugin đi qua gRPC hoặc Kafka để không còn call-site REST nào phải audit riêng. | D1; AC-S21-13/18 |
| US-S21-13 | Là platform ops, tôi muốn ghi vào primary và đọc từ replica nhưng fail-closed khi replica lag để không đọc dữ liệu cũ nhầm. | D4; AC-S21-10 |
| US-S21-14 | Là SRE, tôi muốn chứng minh hệ thống scale out được (hay không) bằng phép thử tải có bằng chứng, để quyết định chiến lược mở rộng. | D2; AC-S21-20 |
| BR-S21-19 | Mọi truy cập dữ liệu của plugin đi qua entity/repository định kiểu; cấm SQL builder/query descriptor string/`ResponseKey` map cho data access; mọi entity vẫn đăng ký Entity Registry. | D3; Q5/Q6 mới |
| BR-S21-20 | Không có REST call-site nào cho dữ liệu liên plugin/plugin→Core; ngoại lệ HTTP điều khiển thuần túy phải được liệt kê, tối thiểu và duyệt riêng. | D1 |
| BR-S21-21 | Ghi đi primary; đọc đi replica; nếu replica lag vượt ngưỡng hoặc lỗi thì fail-closed (không fallback âm thầm sang dữ liệu cũ trừ khi có chính sách được duyệt + audit). | D4 |
| BR-S21-22 | Tenant context và credential được resolve theo request đã xác thực, không lưu trong singleton/static/state in-memory của service; pool bị giới hạn theo `(tenant, plugin)`. | D2; Q3/Q4 |

## 5. Threat model delta (bổ sung vào ANL-S21-001 §12)

| Mã | Mối đe dọa mới/đổi | Tác nhân | Kiểm soát | Truy vết |
| :--- | :--- | :--- | :--- | :--- |
| T-S21-13 | Call-site REST cross-plugin còn sót lại sau retirement (gồm legacy/S-30), tạo kênh dữ liệu không kiểm soát và không audit được. | Plugin/Core code cũ | grep source tree = 0 call-site; AC-S21-18; danh sách endpoint bị xóa | D1 |
| T-S21-14 | SQL động/khai báo chuỗi vẫn tồn tại dù đã convert entity/repository, làm injection/leak và lệch compile-time guarantee. | Plugin code, SDK facade | grep = 0 string-based data access; build type-safe PASS; AC-S21-19 | D3 |
| T-S21-15 | Đọc replica trả dữ liệu cũ sau ghi (read-after-write) hoặc replica lỗi nhưng service vẫn trả kết quả. | Điều kiện lag/lỗi replica | fail-closed theo ngưỡng + audit; AC-S21-10 | D4 |
| T-S21-16 | Tenant context/cache/credential giữ trong state in-memory của instance → scale out gặp tenant nhầm hoặc tăng replica không tăng throughput. | Thiết kế service | stateless, resolve per-request, pool per `(tenant, plugin)`; AC-S21-20 | D2 |
| T-S21-17 | Kafka consumer-group scale out gây xử lý trùng/mất event khi tăng consumer hoặc rebalance. | Rebalance, payload không idempotent | idempotency key, partitions >= consumers, rebalance chiến lược, lag bound; AC-S21-13/20 | D1/D2 + A1 |

Các threat T-S21-01…12 của ANL-S21-001 vẫn áp dụng; không xóa khi chuyển sang Entity/Repository.

## 6. Thiết kế chấp nhận scale-out (cơ sở cho AC-S21-20)

Đây là **thiết kế kiểm chứng đề xuất**, không phải kết quả đo. BA mô tả tiêu chí để QA/Architect chứng minh; không tự khẳng định "có scale out".

| Trục | Điều kiện kiểm chứng | Bằng chứng yêu cầu |
| :--- | :--- | :--- |
| Stateless | Không có tenant/plugin context, credential hay connection trong static/singleton; mọi request resolve từ token đã xác thực. | Source review + test two tenants interleave trên cùng replica instance |
| Pool | Pool theo `(tenant, plugin)` có giới hạn, mở lazy, đóng idle; không giữ connection cố định cho tenant đầu tiên. | Cấu hình + test nhiều tenant/instance |
| Kafka | Số partition >= số consumer mục tiêu; thêm consumer làm lag giảm, throughput tăng; idempotency chặn trùng khi rebalance. | Consumer-group metrics + test scale consumer 1→N |
| Phép thử tải | Tăng replica service 1→N dưới tải nhiều tenant; đo throughput/độ trễ/error rate, kiểm 0 cross-tenant leak và 0 REST data call-site trong lúc scale. | Kết quả load/scale test có baseline, thời điểm, lệnh, log; nhúng trong `TR-S21-001` |
| Câu trả lời | CONF ghi rõ **Có / Không** kèm danh sách evidence ID; nếu "Không" phải nêu điều kiện block và owner, không tự chuyển thành "có điều kiện". | AC-S21-20 + evidence matrix |

## 7. Câu hỏi mở (kế thừa RAW-S21-002 mục 6)

O-R21-01…05 (contract view A2 có phải cross-plugin data không; S-30 rollback thay thế thế nào; danh sách HTTP điều khiển được phép; Panache hay JPA; baseline/pass ngưỡng scale) **vẫn mở**. BA không tự trả lời; PM trình người dùng trước khi Architect chốt ADR/DES. Nếu chưa có trả lời, AC-S21-18/19/20 ghi rõ giả định đo được và chờ xác nhận thay vì tự chọn.

## 8. Truy vết amendment

| Nguồn | Phân tích | AC/CONF |
| :--- | :--- | :--- |
| RAW-S21-002 mục 1 (chỉ thị) | ANL mục 1, 2 | CONF 1.4 mở đầu; nguồn mọi AC mới |
| D3 / RAW mục 3 | ANL mục 2.1 C1, mục 4, 5 (T-14) | AC-S21-08, AC-S21-19 |
| D1 / RAW mục 3 | ANL mục 2.1 C2, mục 4, 5 (T-13/T-17) | AC-S21-13, AC-S21-18 |
| D4 / RAW mục 3 | ANL mục 2.1 C3, mục 5 (T-15) | AC-S21-10 |
| D2 / RAW mục 3 | ANL mục 2.1 C4, mục 6, mục 5 (T-16) | AC-S21-20 |
| D5 / RAW mục 3 | ANL mục 2, 3 | Gate "Reopened"; lịch sử CONF 1.4 |
| [BENCH-S21-002](../03_benchmarks/02_BENCH-S21-002_entity_repository_scale_benchmarks.md) | ANL mục 6 | Bằng chứng framework cho AC-S21-19/20 |

## 9. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-14 | BA phân tích mở lại: problem statement, changed scope, tác động AC-S21-01…20 (giữ/hạ không im lặng), US-S21-11…14, BR-S21-19…22, threat delta T-S21-13…17, thiết kế chấp nhận scale-out, câu hỏi mở và truy vết | Chỉ thị người dùng 2026-12-14 qua [RAW-S21-002](../01_raw_notes/03_RAW-S21-002_reopen_directive_2026_12_14.md) 0.1; BA ghi nhận, chưa review độc lập |
