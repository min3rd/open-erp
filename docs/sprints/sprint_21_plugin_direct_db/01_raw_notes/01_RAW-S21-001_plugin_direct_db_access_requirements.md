# RAW-S21-001 — Yêu cầu plugin tự kết nối và xử lý trực tiếp với CSDL

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | RAW-S21-001 / Raw note / Sprint 21 — `sprint_21_plugin_direct_db` |
| Trạng thái / phiên bản / cập nhật | Draft — đã chuẩn hóa / 0.2 / 2026-12-08 |
| Owner / reviewer | `sdlc-pm` ghi nhận gốc; `sdlc-ba` chuẩn hóa tại 0.2 / Chưa review độc lập |
| Nguồn | Tin nhắn trực tiếp của người dùng trong phiên chính ngày 2026-12-08, chuyển cho PM; không có yêu cầu nào khác kèm theo |
| Baseline | `develop` commit `8281238e`; working tree còn thay đổi Sprint 20 chưa commit |
| Đầu vào | [READ-S21-001](../00_READING_GUIDE.md) 0.1; [HANDOFF-S21-001](./02_HANDOFF-S21-001_sdlc_ba_work_order.md) 1.0 |
| Đọc trước / đọc tiếp | [READ-S21-001](../00_READING_GUIDE.md) / [ANL-S21-001](../02_analysis/01_ANL-S21-001_plugin_direct_db_analysis.md) · [BENCH-S21-001](../03_benchmarks/01_BENCH-S21-001_plugin_direct_db_benchmarks.md) · [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) |

## 1. Nguyên văn yêu cầu của người dùng

> "sửa cách xử lý dữ liệu với DB của plugin, chuyển sang cho phép plugin lấy thông tin kết nối DB và kết nối và xử lý trực tiếp với DB, không phải thông qua các giao thức trung gian hoặc giao tiếp giữa các plugin để lấy dữ liệu nữa"

Nguồn: người dùng phiên chính, 2026-12-08. Không có yêu cầu nào khác kèm theo trong cùng lượt.

## 2. Bối cảnh ghi nhận và giới hạn của RAW này

1. Đây là **một yêu cầu duy nhất**, phát biểu ở mức kiến trúc, không kèm màn hình, dữ liệu mẫu, tiêu chí đo hay danh sách plugin cụ thể.
2. Yêu cầu **không phải báo lỗi**: hệ thống đang chạy đúng thiết kế hiện hành (plugin không giữ credential, Core sở hữu schema/migration, dữ liệu đi qua gateway). Vì vậy RAW này được phân loại là **architecture refactor / ADR cấp nền tảng**, không phải bug hay feature nghiệp vụ.
3. Yêu cầu **đụng trực tiếp** [AGENTS.md](../../../../AGENTS.md) điều cấm #24 và [agent_architect.md](../../../../.agents/rules/agent_architect.md) mục 2.7. Hai quy định này chỉ được sửa sau khi người dùng duyệt thay đổi; BA/PM/Architect không tự sửa.
4. Mọi diễn giải kỹ thuật trong tài liệu này (mục 5 trở đi) là **của PM/BA**, không phải lời người dùng. Khi mâu thuẫn, mục 1 là nguồn duy nhất của lời người dùng.
5. Yêu cầu **không nêu** mô hình multi-tenant, on-premise/SaaS, MongoDB/Redis, migration dữ liệu, bảo mật, chi phí hay rollout. Các phần này phải hỏi lại tại Q1–Q14, không được tự quyết.

## 3. Thuật ngữ dùng trong Sprint 21

| Thuật ngữ | Nghĩa trong tài liệu này |
| :--- | :--- |
| Connection info | Bộ thông tin để mở kết nối PostgreSQL: host, port, database, schema, role, secret/secret reference, `sslmode`, tham số pool. Không phải connection string chứa secret plaintext. |
| `PluginDataServiceGrpc` / Gateway | Kênh gRPC hiện hành để plugin gửi `queryId` + tham số; Core/Gateway kiểm identity, tenant ledger, query descriptor rồi thực thi SQL. |
| Core Internal Write Proxy | Endpoint `/api/v1/internal/entity-write/...` do Core trung chuyển cho ghi dữ liệu liên plugin có kiểm soát. |
| Query descriptor / allowlist | Khai báo `queries` trong `plugin.json` (mode READ/WRITE, entity, select, filter, sort, page) mà Core biên dịch và thực thi. |
| Manifest | `plugin.json` schema 2.0: entities, queries, migrations, permissions, UI manifest, distribution. Hiện **không** có datasource. |
| Tenant ledger | Bảng `tenant_plugins` theo `(tenant_id, plugin_key)`, trạng thái `ACTIVE`/`DISABLED`/`UNINSTALLED`, `storage_schema`, `installed_version`. |
| RLS / GUC | PostgreSQL Row Level Security và biến phiên `app.current_tenant_id`/`app.tenant_id` đặt trong transaction; thiếu GUC phải fail-closed. |
| Schema-per-(Tenant, Plugin) | Mô hình hiện hành: mỗi cặp `(tenant, plugin)` có schema `tenant_<id8>_<plugin>` và role `<schema>_app`. |
| Database-per-Tenant | Mỗi tenant một database vật lý; các plugin của tenant dùng chung database đó (có thể tách schema). |
| Database-per-(Tenant, Plugin) | Mỗi cặp `(tenant, plugin)` một database vật lý riêng. |
| Runtime đa tenant | Một container/plugin/version phục vụ nhiều tenant (chế độ `SAAS`); ngược lại `SINGLE_COMPANY` nạp in-process cùng Core. |
| Credential lifecycle | Cấp, xoay, thu hồi, hết hạn credential khi cài/bật/tắt/nâng cấp/gỡ plugin và khi tenant bị khóa. |
| Migration ownership | Ai được tạo schema/role, ai chạy DDL, ai giữ history/checksum, ai rollback. |

## 4. Phân loại yêu cầu và lý do mở Sprint 21

| Hạng mục | Kết luận |
| :--- | :--- |
| Loại yêu cầu | **Architecture refactor / ADR cấp nền tảng**; có thể kéo theo thay đổi SDK, manifest, plugin runtime, migration tooling và rule. |
| Có phải bug? | Không. Không có hành vi sai so với thiết kế hiện hành; không có sự cố production được nêu trong yêu cầu. |
| Có phải feature nghiệp vụ? | Không. Không thêm màn hình hay quy trình nghiệp vụ mới. |
| Vì sao không dùng lại Sprint 19? | Sprint 19 đã close-out kỹ thuật, QA Pass 32/32 AC, chỉ còn nghiệm thu khách hàng; các quyết định RLS/GUC, datasource routing, gateway là **baseline cần thay đổi**, không phải item mở. |
| Vì sao không dùng lại Sprint 20? | Sprint 20 đang QA FAIL 1.0, còn 2 Critical + 6 High mở, scope là gói on-premise một lệnh. Trộn thay đổi ranh giới dữ liệu vào Sprint 20 sẽ sai scope và cản retest. |
| Sprint đích | **Sprint 21 — `sprint_21_plugin_direct_db`**, mở mới theo đúng 00–09. |
| Gate bắt buộc | `CONF` (người dùng quyết scope/AC/Q1–Q14) → `DES` (DB/API/runtime/security) → mới được code. Cấm nhảy cóc theo AGENTS.md điều cấm #1. |
| Ảnh hưởng bắt buộc | Phải có ADR thay thế/sửa đổi AGENTS.md #24 và `agent_architect.md` mục 2.7; phải phân tích rủi ro tenant isolation cho từng mô hình DB; phải có đường tương thích cho 9 plugin và cả `SAAS`/`SINGLE_COMPANY`. |

## 5. Diễn giải của PM — tách khỏi lời người dùng, chưa được xác nhận

Phần này là **diễn giải kỹ thuật**, không phải lời người dùng và không phải scope đã duyệt:

1. Plugin hiện không giữ datasource/credential; mọi truy cập dữ liệu đi qua `PluginDataClient` → gRPC `PluginDataServiceGrpc`/Gateway → Core `PluginDataExecutor`, hoặc qua Kafka/Internal Write Proxy cho các luồng liên plugin.
2. Người dùng muốn **đảo mô hình**: Core cấp connection info (hoặc secret reference) để plugin **tự kết nối** PostgreSQL và tự thực thi truy vấn/ghi dữ liệu của mình.
3. "Không phải thông qua các giao thức trung gian" có thể bao gồm: bỏ gRPC data gateway, bỏ HTTP nội bộ để lấy dữ liệu, bỏ việc plugin A gọi plugin B. Chưa rõ Kafka (sự kiện bất đồng bộ) có bị coi là "giao thức trung gian" cần bỏ hay không.
4. "Giao tiếp giữa các plugin để lấy dữ liệu" gợi ý người dùng muốn plugin **đọc dữ liệu liên plugin trực tiếp từ CSDL** thay vì gọi API/gRPC của nhau. Đây là điểm nguy hiểm nhất và phải được xác nhận rõ (xem Q1).
5. Yêu cầu **không** nói đến mô hình multi-tenant, on-premise, SaaS, migration dữ liệu hay bảo mật; các phần này phải được phân tích và hỏi lại, không được tự quyết.

## 6. Hiện trạng liên quan (đã kiểm tra source tại baseline `8281238e` + working tree)

| Thành phần | Hành vi hiện tại | Hệ quả nếu chuyển sang plugin tự kết nối |
| :--- | :--- | :--- |
| TenantDatasourceService.java (path lịch sử: `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/datasource/TenantDatasourceService.java`, đã xóa trong Sprint 22) | Core tạo schema `tenant_<id8>_<plugin>` + role `<schema>_app`; container mode dùng `LOGIN`, in-process dùng `NOLOGIN`; role bị `REVOKE ALL ON SCHEMA public`; quyền schema/tables/sequences được grant. | Có thể tái sử dụng role/schema làm điểm xuất phát, nhưng phải thiết kế lại vòng đời secret, quyền tối thiểu và cách chọn connection theo request. |
| PluginMigrationExecutor.java (path lịch sử: `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/data/PluginMigrationExecutor.java`, đã xóa trong Sprint 22) | Core chạy migration từ manifest/bundle hoặc thư mục mount, kiểm checksum SHA-256, ghi `plugin_schema_history` trong schema tenant; plugin container không chạy Flyway và không giữ quyền DDL. | Nếu plugin tự migrate, phải chuyển ownership, history, rollback, backup và chống migration giả mạo; nếu hai bên cùng chạy sẽ trùng/lệch history. |
| PluginDataExecutor.java (path lịch sử: `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/data/PluginDataExecutor.java`, đã xóa trong Sprint 22) | Core thực thi query descriptor đã khai báo; kiểm tenant ledger `ACTIVE`, schema, version; chặn WRITE chéo plugin; set `search_path`, `app.tenant_id`, `app.current_tenant_id`, `statement_timeout`; row limit mặc định 1000 (export 20000); idempotency và cache invalidation. | Nếu plugin tự SQL/ORM, các guard này mất trừ khi được thay bằng role/RLS + kiểm soát schema + audit + quota tương đương. |
| PluginDataGrpcService.java (path lịch sử: `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/data/PluginDataGrpcService.java`, đã xóa trong Sprint 22) | Là entrypoint gRPC; resolve identity từ metadata; có thể proxy qua Gateway; fallback Core executor chỉ khi bật cấu hình. | Là kênh bị yêu cầu thay đổi; cần quyết định bỏ/giữ/chuyển đổi (Q7) và đường tương thích cho 9 plugin. |
| [plugins/attendance/plugin.json](../../../../plugins/attendance/plugin.json) | Manifest schema 2.0 khai báo `entities`, `queries` (READ/WRITE, filter/sort/page), `migrations` có checksum, `ui_manifest`, `distribution`; **không có datasource**. | Cần schema manifest mới hoặc contract cấp connection; 9 plugin hiện hữu đều phải có đường chuyển đổi. |
| Đọc chéo plugin | `PluginDataExecutor.resolve` cho phép query ID có prefix plugin khác để READ từ schema plugin đích; có ít nhất các luồng `attendance → employee`, `document-template → employee/form`, `form → catalog`. | Nếu bỏ gateway mà không cho đọc chéo DB, các luồng này gãy; nếu cho đọc chéo DB, phải thiết kế grant/role và ranh giới module. |
| SDK/plugin | `plugin-sdk` không có Agroal/JDBC/PostgreSQL driver; plugin không cấu hình datasource. | Phải bổ sung DB client/pool/transaction/config hoặc dùng một lớp SDK mới; ảnh hưởng mọi plugin. |
| Runtime plugin | Một container/plugin/version phục vụ nhiều tenant (SaaS); `SINGLE_COMPANY` nạp in-process. | Nếu credential gắn theo tenant, một process đa tenant phải chọn đúng connection/role theo request; nếu không, phải tách process theo tenant. |
| RLS/GUC | `TenantGucFilter` set `app.current_tenant_id`; RLS fail-closed; Database-per-Tenant opt-in qua profile `dedicated-jpa` (ADR-S19-005). | Plugin tự kết nối phải tự set GUC đúng transaction hoặc dùng role/schema đúng; quên GUC có thể trả rỗng (fail-closed) hoặc rò dữ liệu nếu policy/role sai. |

## 7. Xung đột quy định phải được giải quyết

| Quy định | Nội dung | Trạng thái xử lý |
| :--- | :--- | :--- |
| [AGENTS.md](../../../../AGENTS.md) điều cấm #24 | "Frontend/Backend Plugin gọi thẳng REST API Plugin khác (phải qua `PluginDataServiceGrpc`, Kafka hoặc Core Internal Proxy)". | **Xung đột trực tiếp.** Cần ADR + người dùng duyệt trước khi sửa rule. |
| [agent_architect.md](../../../../.agents/rules/agent_architect.md) mục 2.7 | Plugin "tuyệt đối không được truy cập trực tiếp bảng CSDL"; giao tiếp liên plugin chỉ qua 3 kênh chuẩn hóa. | **Xung đột trực tiếp.** Nếu được duyệt phải viết ADR thay thế/sửa đổi rule này. |
| [AGENTS.md](../../../../AGENTS.md) — Tenant isolation | Mọi query/mutation/cache/message phải có tenant context đã xác thực; không tin tenant ID client. | **Không được nới lỏng.** Thiết kế mới phải chứng minh fail-closed bằng test trên PostgreSQL thật. |
| [AGENTS.md](../../../../AGENTS.md) — Entity Registry | Entity plugin phải đăng ký registry. | Phải xác định registry còn vai trò gì khi plugin tự sở hữu schema/table. |
| [AGENTS.md](../../../../AGENTS.md) điều cấm #3/#4 | Không truy vấn thiếu tenant; cài/nâng cấp/gỡ plugin phải qua migration/backup an toàn. | Ràng buộc bắt buộc cho mọi phương án; không có phương án "bỏ tenant_id/RLS". |

## 8. Ràng buộc và giả định chưa xác nhận

| Mã | Nội dung | Trạng thái |
| :--- | :--- | :--- |
| A-S21-01 | "DB" trong yêu cầu được hiểu là PostgreSQL — CSDL chính của nền tảng; MongoDB/Redis chưa thuộc phạm vi. | Chưa xác nhận |
| A-S21-02 | Người dùng muốn plugin tự chủ dữ liệu **của chính plugin**; việc đọc chéo plugin/Core là câu hỏi mở, chưa mặc định cho phép. | Chưa xác nhận |
| A-S21-03 | Multi-tenant SaaS vẫn là mục tiêu dài hạn; thay đổi không được biến hệ thống thành single-tenant-only. | Chưa xác nhận |
| A-S21-04 | Các bất biến bảo mật hiện hành (`tenant_id`, RLS, JWT, audit, TLS) vẫn giữ nguyên. | Chưa xác nhận |
| A-S21-05 | Kafka có thể vẫn cần cho sự kiện bất đồng bộ dù dữ liệu đồng bộ đi trực tiếp; chưa quyết định bỏ. | Chưa xác nhận |
| A-S21-06 | Thay đổi kênh chỉ áp dụng cho luồng dữ liệu đồng bộ của chính plugin; cross-plugin/async giữ nguyên cho đến khi Q7/Q8 được trả lời. | Chưa xác nhận |
| A-S21-07 | Credential cấp cho plugin là secret ngắn hạn/được quản lý, không lưu plaintext trong manifest, image, log hoặc tài liệu. | Chưa xác nhận |
| A-S21-08 | Không có nhu cầu đọc trực tiếp dữ liệu platform/global (tenants, users, plugin catalog, audit) từ plugin. | Chưa xác nhận |

## 9. Câu hỏi mở bắt buộc người dùng quyết định

Các câu hỏi dưới đây là **đầu vào cho BA** tại `CONF-S21-001`; BA phải trình phương án/trade-off, không tự trả lời thay người dùng. Nội dung giữ nguyên từ RAW 0.1 do PM ghi nhận.

### 9.1. Nhóm chặn scope/confirmation

| Mã | Câu hỏi | Vì sao quan trọng |
| :--- | :--- | :--- |
| Q1 | Plugin chỉ được truy cập dữ liệu **do chính plugin sở hữu**, hay được **đọc trực tiếp bảng của plugin khác và/hoặc bảng Core**? Nếu có đọc chéo, ranh giới module và cô lập tenant kiểm soát thế nào? | Quyết định có phá vỡ ranh giới plugin hay không; ảnh hưởng toàn bộ thiết kế schema/role. |
| Q2 | Mô hình CSDL đích: (A) Shared DB + RLS; (B) Schema-per-(Tenant, Plugin) như hiện tại; (C) Database-per-Tenant; (D) Database-per-(Tenant, Plugin); (E) mô hình khác? | Quyết định cô lập, migration, backup, chi phí vận hành. |
| Q3 | Connection info được cấp ở mức nào: per plugin, per tenant, hay per (tenant, plugin)? Với runtime một container/version phục vụ nhiều tenant, plugin chọn connection theo request thế nào? | Ảnh hưởng trực tiếp khả năng giữ SaaS multi-tenant và mô hình container/in-process. |
| Q4 | Ai quản lý credential DB của plugin: Core cấp động, Vault/secret manager, K8s Secret, hay cấu hình tĩnh? Rotation, thời hạn, thu hồi khi disable/uninstall? | Ảnh hưởng bảo mật và vận hành. |
| Q5 | Ai sở hữu schema/migration: plugin tự chạy migration của mình, hay Core vẫn migrate hộ? `Entity Registry` còn vai trò gì? | Ảnh hưởng toàn vẹn dữ liệu, nâng cấp/rollback, kiểm checksum. |

### 9.2. Nhóm chặn design

| Mã | Câu hỏi | Vì sao quan trọng |
| :--- | :--- | :--- |
| Q6 | Plugin được dùng SQL/ORM tự do, hay vẫn phải khai báo query descriptor/allowlist trong manifest? Có cho DDL không? | Kiểm soát SQL injection, DDL phá hoại, đọc chéo tenant. |
| Q7 | Số phận `PluginDataServiceGrpc`: bỏ hẳn, giữ cho cross-plugin read, hay giữ giai đoạn chuyển đổi? Kafka có bị bỏ không? Internal Write Proxy có bị bỏ không? | Quyết định phạm vi refactor và tương thích 9 plugin. |
| Q8 | Ghi dữ liệu liên plugin: vẫn bắt buộc qua Internal Write Proxy/event, hay cho phép plugin ghi trực tiếp bảng plugin khác? | Ảnh hưởng nhất quán giao dịch và rủi ro dữ liệu. |
| Q9 | Read-replica/Master-Slave: plugin nhận replica URL thế nào, có được ghi trực tiếp primary không, ai đảm bảo đọc-after-write? | Ảnh hưởng hiệu năng và đúng đắn dữ liệu. |
| Q10 | Kiểm soát plugin độc hại/lỗi: giới hạn schema/role, connection quota, query timeout, audit, phát hiện credential leak trong log? | Ảnh hưởng SLO, bảo mật, khả năng vận hành. |

### 9.3. Nhóm chặn triển khai/nghiệm thu

| Mã | Câu hỏi | Vì sao quan trọng |
| :--- | :--- | :--- |
| Q11 | Rollout: chuyển từng plugin hay big-bang? Có chế độ dual (gateway + direct) để rollback không? | Giảm rủi ro khi 9 plugin đang chạy. |
| Q12 | `SINGLE_COMPANY` in-process và `SAAS` container có dùng cùng cơ chế cấp connection không? Khác nhau thế nào? | Tránh phá Sprint 20 và tạo hai mô hình không kiểm chứng. |
| Q13 | Ai sở hữu backup/restore/health của DB plugin: Core, plugin, hay ops? | Ảnh hưởng vận hành on-prem và SaaS. |
| Q14 | Bằng chứng nghiệm thu bắt buộc: cross-tenant isolation, credential leak, SQL safety, failure isolation, E2E, tài liệu? | Xác định AC/QA ngay từ CONF. |

## 10. Ngoài phạm vi / chưa xác định

- Không thêm nghiệp vụ mới; không đổi scope Sprint 17/18/20.
- Không bỏ `tenant_id`/RLS; không dùng H2/mock DB.
- Không hardcode credential hoặc đưa secret thật vào docs/log/ảnh.
- Chưa xác định có hỗ trợ MongoDB/Redis trực tiếp hay không.
- Chưa xác định mức độ ưu tiên so với việc hoàn tất Sprint 20 (đang QA FAIL).
- Chưa xác định có cần admin UI cấu hình connection hay chỉ API/CLI; nếu có UI, phải theo chuẩn Desktop/Mobile và `#id` ổn định.

## 11. Truy vết và việc tiếp theo

| Nguồn | Được dùng tại | Trạng thái |
| :--- | :--- | :--- |
| Mục 1 (nguyên văn) | ANL mục 1–2; CONF mục 2–4 | Đã giữ nguyên |
| Mục 5 (diễn giải) | ANL mục 2, 8; CONF mục 4 | Chưa xác nhận |
| Mục 7 (xung đột) | ANL mục 2.4, 12; CONF mục 6 | Chờ người dùng duyệt |
| Mục 8 (giả định) | ANL mục 3, 13; CONF mục 7 | Chưa xác nhận |
| Mục 9 (Q1–Q14) | CONF mục 5 | Chưa trả lời |

1. BA đã hoàn tất `ANL-S21-001`, `BENCH-S21-001`, `CONF-S21-001` ở trạng thái Draft/Pending.
2. PM trình Q1–Q14 cho người dùng; không tự trả lời hoặc ký thay.
3. Chỉ mở `05_solutions/` sau khi có scope/AC được duyệt (CONF), và chỉ code sau khi có DES.

## 12. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-08 | PM ghi nhận nguyên văn, diễn giải, hiện trạng, xung đột rule, giả định và Q1–Q14 | Yêu cầu người dùng phiên chính 2026-12-08 |
| 0.2 | 2026-12-08 | BA chuẩn hóa: giữ nguyên mục 1; bổ sung bối cảnh, thuật ngữ, phân loại architecture refactor, 8 giả định có mã, liên kết source và truy vết; giữ nguyên nội dung Q1–Q14 | `sdlc-ba` theo [HANDOFF-S21-001](./02_HANDOFF-S21-001_sdlc_ba_work_order.md) 1.0; chưa review độc lập |
