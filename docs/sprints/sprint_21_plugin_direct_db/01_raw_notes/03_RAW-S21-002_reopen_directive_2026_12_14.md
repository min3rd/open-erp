# RAW-S21-002 — Chỉ thị mở lại Sprint 21 ngày 2026-12-14

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | RAW-S21-002 / Raw note (amendment) / Sprint 21 — `sprint_21_plugin_direct_db` |
| Trạng thái / phiên bản / cập nhật | Draft — ghi nhận chỉ thị, chờ xác nhận lại phần scope bị đảo ngược / 0.1 / 2026-12-14 |
| Owner / reviewer | `sdlc-ba` ghi nhận theo chỉ thị của người dùng (PM chuyển tiếp) / Chưa review độc lập |
| Nguồn | Chỉ thị của người dùng trong phiên chính ngày **2026-12-14**, PM chuyển tiếp cho BA. **Chính chỉ thị của người dùng là nguồn quyết định**; PM/BA ghi nhận, không tự ký thay khách hàng |
| Đầu vào | [RAW-S21-001](./01_RAW-S21-001_plugin_direct_db_access_requirements.md) 0.2; [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) 1.3 (Approved); [READ-S21-001](../00_READING_GUIDE.md) 1.24 (DONE/CLOSED technical) |
| Đọc trước / đọc tiếp | [RAW-S21-001](./01_RAW-S21-001_plugin_direct_db_access_requirements.md) / [ANL-S21-002](../02_analysis/02_ANL-S21-002_reopen_scope_analysis.md) · [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) 1.4 |

> [!IMPORTANT]
> RAW này **không tạo approval sản phẩm mới** và không tự ký thay khách hàng. Nó ghi nhận một chỉ thị của người dùng làm nguồn cho việc đổi scope/AC. Phần scope bị đảo ngược được đánh dấu rõ tại mục 5 và trong `CONF-S21-001` 1.4; mọi AC cũ bị thay thế đều phải nêu nguồn này, không được hạ cấp im lặng.

## 1. Nguyên văn chỉ thị của người dùng

> "sprint 21 chưa đạt. 1 các plugin gọi data của nhau qua grpc hoặc message broker, xóa hoàn toàn qua rest đi, auto scale nổi không? 2 plugin có quyền trực tiếp vào db rồi bỏ cái kiểu phải khai báo table, field của table bằng string đi, dùng entity, repository của framework cho đảm bảo, hỗ trợ cả trường hợp master (read-write) - slave (read-only) cho database để còn hỗ trợ scale lớn nữa. sửa lại hoàn toàn sprint 21 đi"

Nguồn: người dùng phiên chính, **2026-12-14** (PM chuyển tiếp cho BA). Giữ nguyên văn ở mục này; mọi nội dung từ mục 3 trở đi là **diễn giải**, không phải lời người dùng.

## 2. Bối cảnh ghi nhận

1. Sprint 21 hiện ở trạng thái **DONE/CLOSED (technical)** theo [READ-S21-001](../00_READING_GUIDE.md) 1.24 (`TR-S21-001` 1.6 PASS, PM DoD `REV-S21-002` 2.0 PASS, 2026-12-14). Chỉ thị "sprint 21 chưa đạt" **đảo ngược kết luận kỹ thuật đó**: đây không phải residual/bug nhỏ mà là yêu cầu **mở lại và sửa lại toàn bộ Sprint 21**.
2. Chỉ thị **đảo ngược trực tiếp** hai quyết định đã Approved: **Q6** (chọn "SQL/ORM tự do, cấm DDL") và **Q7** (chọn "bỏ gRPC và Internal Write Proxy, giữ Kafka"), cùng hệ quả là rule amendment #24 / §2.7 đã duyệt ngày 2026-12-08. Chi tiết tại mục 5.
3. Đây là **đổi scope/AC sau gate**: theo [core_sdlc.md](../../../../.agents/rules/core_sdlc.md) mục 1, phần thay đổi phải được xác nhận; BA ghi nhận chỉ thị của người dùng làm nguồn của phần thay đổi và chuyển lại cho PM để kiểm gate. Không tự động coi các AC còn lại tự động được duyệt lại.
4. Mâu thuẫn giữa chỉ thị 2026-12-14 và CONF 1.3: khi mâu thuẫn, **chỉ thị mới điều chỉnh phần bị đảo ngược**; các quyết định khác giữ nguyên trừ khi bị chỉ thị này hoặc xác nhận sau đó thay thế. Không suy diễn thêm ngoài nội dung mục 1 và bản decode của PM tại mục 3.

## 3. Diễn giải của PM/BA — tách khỏi lời người dùng

Phần này là **decode từ handoff của PM**, giữ ý của chỉ thị, không phải lời người dùng nguyên văn và không phải scope đã duyệt lại.

| Mã | Diễn giải | Liên quan trực tiếp đến cụm từ trong chỉ thị |
| :--- | :--- | :--- |
| D1 | Mọi lấy/ghi dữ liệu giữa các plugin **chỉ** qua gRPC hoặc message broker (Kafka). **Xóa hoàn toàn REST** cho cross-plugin data, gồm: Core internal proxy `/api/v1/internal/entity-write`, plugin-scoped `/api/v1/{pluginId}/internal/entity-write`, `/api/v1/internal/cross-plugin-writes` REST settlement endpoints, legacy resources, và mọi REST client plugin→plugin / plugin→Core dùng cho dữ liệu. HTTP điều khiển thuần túy (orchestration, không phải data) nếu còn phải liệt kê riêng, tối thiểu hóa và có lý do. | "các plugin gọi data của nhau qua grpc hoặc message broker, xóa hoàn toàn qua rest đi" |
| D2 | Cần trả lời **có/không tự động scale out được không**, kèm bằng chứng kiến trúc + phép thử tải/scale (stateless, tenant context không giữ trong bộ nhớ, connection pool theo `(tenant, plugin)`, Kafka consumer-group scale-out). | "auto scale nổi không?" |
| D3 | Bỏ hoàn toàn cách khai báo bảng/cột bằng chuỗi: SQL builder, `PluginSqlQuery`, query descriptor/string, `queryPage` string-based, ResponseKey map dùng cho data access. Dùng **Entity + Repository của framework** (Quarkus Hibernate ORM/Panache hoặc JPA chuẩn), type-safe, kiểm tra được tại compile time cho entity/field/chữ ký repository. | "bỏ cái kiểu phải khai báo table, field của table bằng string đi, dùng entity, repository của framework cho đảm bảo" |
| D4 | Hỗ trợ **master (read-write) / slave (read-only)**: ghi vào primary, đọc từ replica có kiểm soát read-after-write, fail-closed khi replica lag/lỗi; dynamic multi-tenancy theo schema `tenant_<id8>_<plugin>` với credential đã cấp. | "hỗ trợ cả trường hợp master (read-write) - slave (read-only) cho database để còn hỗ trợ scale lớn nữa" |
| D5 | Sửa lại toàn bộ Sprint 21: tài liệu, thiết kế, item, code, test, QA, DoD. Không hạ các AC đã duyệt; AC bị đảo ngược phải ghi rõ nguồn quyết định mới. | "sửa lại hoàn toàn sprint 21 đi" |

## 4. Xung đột với CONF 1.3 và quy định hiện hành

| Đối tượng | Nội dung đã Approved (CONF 1.3 / 2026-12-08) | Chỉ thị 2026-12-14 | Loại xung đột |
| :--- | :--- | :--- | :--- |
| Q6 | **B — SQL/ORM tự do, cấm DDL**: plugin dùng SQL/ORM trong schema, query tham số hóa/allowlist identifier. | D3: cấm khai báo table/field bằng chuỗi; dùng Entity + Repository type-safe. | **Đảo ngược** cơ chế truy cập dữ liệu; AC-S21-08 phải viết lại (không hạ cấp phần injection/least-privilege). |
| Q7 | **A + E — bỏ gRPC và Internal Write Proxy; giữ Kafka**; cross-plugin read do Architect đề xuất cơ chế kiểm soát. | D1: cross-plugin data **chỉ** gRPC hoặc Kafka; **xóa REST**, kể cả Internal Write Proxy và settlement endpoints. | **Đảo ngược** số phận gRPC và proxy; AC-S21-13 phải viết lại, giữ regression `SAAS`/`SINGLE_COMPANY`. |
| Rule amendment #24 / [agent_architect.md](../../../../.agents/rules/agent_architect.md) §2.7 | Đã duyệt 2026-12-08 theo Q1/Q6/Q7: plugin direct DB, SQL tự do, bỏ gRPC/proxy giữ Kafka. | D1 + D3: direct DB vẫn giữ, nhưng kênh liên plugin và lớp truy cập đổi. | **Sửa lại nội dung amendment**: PM/Architect cập nhật sau khi nội dung thay thế được xác nhận; BA/PM không tự sửa rule. |
| A3 (2026-12-12) | Triển khai endpoint legacy **S-30** `/api/v1/internal/entity-write` để test rollback `PROXY` tạm thời. | D1 liệt kê `/api/v1/internal/entity-write` là REST cần xóa. | **Bị supersede một phần**: phần S-30 mâu thuẫn trực tiếp với zero-REST; phần còn lại của A3 (100% AC, hạ tầng) giữ nguyên. Cần người dùng xác nhận cách xử lý S-30. |
| A2 (2026-12-12) | Cross-plugin read qua contract view `api_*_v` trong DB (`openerp_meta`). | D1: mọi cross-plugin data qua gRPC/Kafka. | **Câu hỏi mở**: đọc qua contract view có được tính là "cross-plugin data call" phải chuyển sang gRPC/Kafka hay không? BA không tự quyết. |
| Q1 / Q9 / Q11–Q14 | Đọc bảng Core read-only; primary ghi/replica đọc; dual-mode; backup proof gate; E2E một TR canonical. | D4 bổ sung fail-closed replica; D5 sửa toàn bộ. | **Giữ nguyên**, chỉ siết AC-S21-10 theo D4. Không hạ cấp. |

## 5. Phạm vi bị đảo ngược so với phần giữ lại

- **Bị đảo ngược / thay thế:** Q6, Q7, nội dung rule amendment #24 / §2.7 theo Q6/Q7, và phần S-30 của A3 (xung đột trực tiếp với D1).
- **Giữ nguyên trừ khi bị chỉ thị này hoặc xác nhận sau thay thế:** Q1, Q2, Q3, Q4, Q5, Q8, Q9, Q10, Q11, Q12, Q13, Q14; A1 (M-12 Phương án B, vẫn dùng Kafka), A2 (tùy câu hỏi mở tại mục 4), phần còn lại của A3; AC-S21-01…07, 09, 11, 12, 14…17 (không hạ cấp).
- Không tạo Sprint 22; không sửa `AGENTS.md` hoặc `.agents/rules`; không tạo item `FEAT/TASK/BUG/REFACTOR`; không sửa code trong bước BA này.

## 6. Câu hỏi mở phát sinh từ chỉ thị (BA không tự trả lời)

| Mã | Câu hỏi | Lý do |
| :--- | :--- | :--- |
| O-R21-01 | Contract view `api_*_v` (A2) đọc dữ liệu plugin khác trong DB có được giữ, hay phải chuyển sang gRPC/Kafka theo D1? | Xác định có phải bỏ hẳn cơ chế read-only view đã duyệt 2026-12-12 không. |
| O-R21-02 | Endpoint legacy S-30 `/api/v1/internal/entity-write` (A3) bị xóa có nghĩa là bỏ kịch bản rollback `PROXY` tạm thời, hay thay bằng rollback qua gRPC/Kafka? | Tránh mất đường rollback trong khi vẫn đạt zero-REST. |
| O-R21-03 | "HTTP điều khiển thuần túy" được phép giữ những endpoint nào (orchestration/health/config, không phải data)? | Giới hạn danh sách call-site phải xóa cho AC-S21-18. |
| O-R21-04 | "Entity + Repository của framework" chốt dùng Panache hay JPA thuần cho plugin SDK? | Ảnh hưởng contract SDK và bằng chứng compile-time của AC-S21-19. |
| O-R21-05 | Ngưỡng/pass của phép thử scale-out (số replica, số tenant, tải, độ trễ/chạm chỉ tiêu) lấy gì làm baseline? | AC-S21-20 cần tiêu chí có/không đo được, không tự bịa số liệu. |

## 7. Truy vết

| Nguồn | Được dùng tại | Ghi chú |
| :--- | :--- | :--- |
| Mục 1 (nguyên văn) | [ANL-S21-002](../02_analysis/02_ANL-S21-002_reopen_scope_analysis.md) mục 1–3; `CONF-S21-001` 1.4 mở đầu | Giữ nguyên văn; mọi AC mới truy về đây |
| Mục 3 (decode PM) | ANL-S21-002 mục 4–8; CONF 1.4 AC-S21-08/10/13/18/19/20 | Diễn giải, không phải lời người dùng |
| Mục 4 (xung đột) | ANL-S21-002 mục 5; CONF 1.4 "Decisions reversed/retained" | Nguồn đảo ngược = chỉ thị người dùng 2026-12-14 |
| Mục 6 (câu hỏi mở) | ANL-S21-002 mục 7; CONF 1.4 mục câu hỏi mở | Chờ xác nhận; không tự quyết |

## 8. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-14 | BA ghi nhận nguyên văn chỉ thị mở lại Sprint 21, decode D1–D5, bảng xung đột với CONF 1.3 Q6/Q7/rule amendment, phạm vi đảo ngược vs giữ lại, 5 câu hỏi mở và truy vết | Chỉ thị người dùng phiên chính 2026-12-14 (PM chuyển tiếp); BA ghi nhận, không tự ký thay khách hàng |
