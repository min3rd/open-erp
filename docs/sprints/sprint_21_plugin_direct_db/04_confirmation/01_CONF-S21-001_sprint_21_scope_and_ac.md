# Xác Nhận Phạm Vi và Tiêu Chí Nghiệm Thu — Sprint 21: Plugin tự kết nối CSDL

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | CONF-S21-001 / Confirmation / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Trạng thái / phiên bản / cập nhật | **Approved — Scope approval** (Q1–Q12); Q13–Q14 Pending / 1.0 / 2026-12-08 |
| Owner / reviewer | `sdlc-ba` / Người dùng quyết định scope/AC; `sdlc-pm` đối soát nguồn |
| Nguồn quyết định | Người dùng trả lời **Q1–Q12** qua `AskUserQuestion` trong phiên chính Claude Code ngày **2026-12-08**; điều phối viên phiên chính ghi lại và chuyển PM. PM ghi nhận nguyên văn lựa chọn, không tự ký thay. Q13–Q14 chưa trả lời. |
| Đầu vào | [RAW-S21-001](../01_raw_notes/01_RAW-S21-001_plugin_direct_db_access_requirements.md) 0.2; [ANL-S21-001](../02_analysis/01_ANL-S21-001_plugin_direct_db_analysis.md) 0.1; [BENCH-S21-001](../03_benchmarks/01_BENCH-S21-001_plugin_direct_db_benchmarks.md) 0.1; baseline `develop` commit `8281238e` + working tree Sprint 20 chưa commit |
| Đọc trước / đọc tiếp | [READ-S21-001](../00_READING_GUIDE.md) · [ANL-S21-001](../02_analysis/01_ANL-S21-001_plugin_direct_db_analysis.md) / `SOL-S21-001`, `ADR-S21-001…003`, `DES` (Architect đang thực hiện theo HANDOFF-S21-002 1.2) |

> [!IMPORTANT]
> **Scope approval đã có nguồn cho Q1–Q12** (người dùng, `AskUserQuestion` phiên chính, 2026-12-08). Các quyết định được ghi nguyên văn tại mục 4 và dùng làm ràng buộc cho Architect.
>
> **Q13–Q14 chưa được trả lời**; chúng **không chặn bước 05–06** nhưng **chặn bước 07/08** (backup/health ownership và bằng chứng nghiệm thu). Đề xuất mặc định được ghi tại mục 4.3 nhưng **không đánh dấu approved**.
>
> **Bất biến không đổi:** "đọc cả bảng Core" theo Q1 **chỉ** được đọc dữ liệu Core trong **tenant đã xác thực**, read-only, qua role/view/RLS do Core cấp; cấm đọc dữ liệu tenant khác và cấm đọc bảng platform-admin. Mọi AC/thiết kế phải chứng minh fail-closed.
>
> **Ghi chú nguồn:** PM ghi nhận câu trả lời theo bản relay của điều phối viên phiên chính từ `AskUserQuestion`; PM không tự tạo câu trả lời và không ký thay. Nếu cần kiểm toán, đối chiếu transcript `AskUserQuestion` cùng ngày.

## 1. Mục tiêu và nguyên tắc xác nhận

1. Chuyển yêu cầu "plugin nhận connection info và tự kết nối/xử lý trực tiếp với CSDL, bỏ giao thức trung gian" thành scope/AC có thể thiết kế và kiểm chứng.
2. Giữ nguyên các bất biến nền tảng: multi-tenant, `tenant_id`, RLS, quyền tối thiểu, audit, TLS/JWT/AES, migration/backup an toàn, không H2/mock DB.
3. Làm rõ **xung đột quy định** với [AGENTS.md](../../../../AGENTS.md) điều cấm #24 và [agent_architect.md](../../../../.agents/rules/agent_architect.md) mục 2.7. Người dùng đã chọn thay đổi kiến trúc tại Q1/Q7; Architect phải có ADR sửa/thay thế rule, PM chỉ cập nhật AGENTS.md/rules sau khi nội dung ADR được duyệt.
4. Không tạo item `FEAT/TASK/REFACTOR/BUG` và không code trước khi có CONF + DES. Q13–Q14 còn Pending chặn bước 07/08, không chặn bước 05–06.
5. BA/PM chỉ ghi nhận câu trả lời và nguồn; không ký thay khách hàng.

## 2. Phạm vi

### 2.1. Trong phạm vi (đã chốt cho Q1–Q12)

| Nhóm | Hạng mục | Nội dung | Câu hỏi liên quan |
| :--- | :--- | :--- | :--- |
| G1. Mô hình kết nối | Connection contract và runtime | Plugin nhận connection info/secret reference theo `(tenant, plugin)`; tự mở pool/kết nối PostgreSQL; dùng SQL/ORM tự do trong schema của mình (cấm DDL runtime); chọn đúng tenant theo request; áp dụng cho `SAAS` container và `SINGLE_COMPANY` in-process. | Q1–Q3, Q6, Q12 |
| G2. Cô lập và bảo mật | Schema/role/RLS, Core-table read, credential, audit | Giữ schema-per-(Tenant, Plugin); role least privilege; không owner/`BYPASSRLS`/`SUPERUSER`; fail-closed khi thiếu tenant; **ma trận đọc bảng Core trong cùng tenant, read-only**; cấp/xoay/thu hồi credential; audit; quota/timeout; chống leak. | Q1–Q4, Q10 |
| G3. Schema và migration | Ownership, history, checksum, backup/rollback | Core tạo/drop schema, role, migration history; plugin đóng gói migration + checksum; DDL chỉ qua migration do Core quản; Entity Registry vẫn bắt buộc; backup/rollback (Q13 pending). | Q5–Q6 |
| G4. Giao thức và tương thích | Bỏ gRPC/Proxy, giữ Kafka, 9 plugin | Direct DB cho đọc/ghi dữ liệu của plugin; **bỏ `PluginDataServiceGrpc` và Core Internal Write Proxy**; giữ Kafka cho event async/outbox/đồng bộ; dual-mode có cờ theo từng plugin trong giai đoạn chuyển đổi; regression `SAAS`/`SINGLE_COMPANY`. | Q7–Q8, Q11–Q12 |
| G5. Vận hành và kiểm chứng | Read-replica, audit/quota, docs, rule | Ghi primary, đọc replica có kiểm soát; read-after-write; audit/quota/timeout; failure isolation; log không lộ secret; tài liệu developer/deployment; ADR sửa rule #24/2.7; test cross-tenant/security/E2E (Q13–Q14 pending). | Q9–Q14 |

### 2.2. Ngoài phạm vi

1. Không thêm nghiệp vụ mới; không thay đổi scope Sprint 17/18/20.
2. Không bỏ `tenant_id`/RLS; không chuyển sang single-tenant-only; không dùng H2/in-memory.
3. Không hardcode credential/secret thật vào docs, log, ảnh, manifest hoặc image.
4. Không hạ cấp JWT/AES/TLS/audit/permission.
5. Không mở rộng sang MongoDB/Redis trực tiếp trong Sprint 21 trừ khi người dùng nêu rõ và được ghi thành scope mới.
6. **Không đọc bảng platform-admin, bảng hệ thống toàn cục hoặc dữ liệu tenant khác**, kể cả khi Q1 cho đọc bảng Core.
7. Không tạo item/code trước CONF + DES.
8. Không sửa AGENTS.md/rules trước khi nội dung ADR được duyệt.
9. Không cam kết SLA/hiệu năng chưa đo; mọi ngưỡng phải có bằng chứng ở DES/QA.

### 2.3. Điều kiện biên

- Mọi AC backend phải kiểm trên PostgreSQL/Redis thật; cấm H2/in-memory cho luồng chính.
- Nếu phát sinh UI quản trị connection/health, phải kiểm Desktop ≥1280px và Mobile 390x844, 0 `console.error`, `#id` ổn định, i18n đầy đủ.
- Sprint 20 đang QA FAIL; mọi thay đổi ảnh hưởng `SINGLE_COMPANY` phải ghi dependency và không sửa file Sprint 20.
- Một `TR-S21-001` canonical duy nhất; ảnh/log nghiệm thu nhúng trong TR.
- **Q1 – đọc bảng Core:** chỉ trong tenant đã xác thực, read-only, qua role/view/RLS do Core cấp; cấm đọc bảng platform-admin, bảng hệ thống toàn cục, dữ liệu tenant khác. Architect phải lập **ma trận bảng Core được đọc** (bảng nào, cột nào, view/role nào, điều kiện lọc tenant) và chứng minh fail-closed.
- **Q7 – bỏ gRPC/Proxy:** đường đồng bộ qua gRPC và Internal Write Proxy bị loại bỏ; plugin đọc/ghi dữ liệu của mình trực tiếp DB; ghi/đồng bộ liên plugin chỉ qua Kafka/outbox. Cross-plugin read (nếu còn) phải được Architect đề xuất cơ chế có kiểm soát, không mặc định cấp quyền bảng plugin khác.
- **Q13–Q14 pending:** đề xuất mặc định Core sở hữu backup/restore/health cho mọi schema plugin; QA E2E + screenshot theo chuẩn hiện hành. Không đánh dấu approved; chặn bước 07/08.

## 3. Tiêu chí nghiệm thu (AC-S21-01…16)

**Quy ước:** AC dưới đây được chốt theo Q1–Q12. AC-S21-14 phụ thuộc Q13 (Pending); AC-S21-15/16 dùng đề xuất Q14 (Pending) và phải được xác nhận trước bước 08. Cột Desktop/Mobile ghi N/A kèm lý do nếu không có UI.

| AC | Tiêu chí nghiệm thu | Truy vết | Desktop/Mobile |
| :--- | :--- | :--- | :--- |
| AC-S21-01 | Plugin nhận connection info/secret reference đúng `(tenant, plugin)`; Core cấp động qua secret manager/bí mật đọc một lần; không hardcode; secret không xuất hiện trong log/image/docs/manifest; contract có version, lỗi chuẩn hóa và timeout. | US-S21-01; BR-S21-06; Q3/Q4 | N/A (backend) |
| AC-S21-02 | Trên PostgreSQL thật, role tenant A/plugin X không đọc, ghi, sửa, xóa được dữ liệu tenant B (cả schema plugin và bảng Core); thiếu tenant context fail-closed; test connection reuse và PgBouncer nếu dùng. | US-S21-02; BR-S21-01/02; Q1/Q2 | N/A |
| AC-S21-03 | Role plugin không sở hữu bảng, không `SUPERUSER`/`BYPASSRLS`/`CREATEDB`/`CREATEROLE`; không có quyền trên `public`, schema Core platform, schema tenant khác hoặc schema plugin khác; truy cập trái phép trả `permission denied`/mã lỗi xác định. | US-S21-02/03; BR-S21-05/09; Q2/Q10 | N/A |
| AC-S21-04 | **Đọc bảng Core (Q1):** chỉ bảng/cột trong ma trận được Core duyệt, cùng tenant đã xác thực, read-only qua view/role/RLS; cấm bảng platform-admin/toàn cục; cấm tenant khác; mọi truy cập trái phép fail-closed và audit. Các luồng đọc chéo hiện có (`attendance → employee`, `document-template → employee/form`, `form → catalog`) phải có cơ chế thay thế được test, không mặc định cấp quyền ghi. | US-S21-07; BR-S21-04; Q1/Q8 | N/A |
| AC-S21-05 | Credential cấp khi `ACTIVE`, xoay được, thu hồi khi `DISABLED`/`UNINSTALLED`; sau thu hồi kết nối mới thất bại; không còn secret trong file/log; rotation có audit. | US-S21-04; BR-S21-06/07; Q4/Q11 | N/A |
| AC-S21-06 | Core tạo/drop schema, role, migration history; plugin đóng gói migration + checksum; một writer duy nhất; chạy trùng/checksum sai fail-closed; upgrade/rollback có backup và test restore. | US-S21-05/06; BR-S21-08/10; Q5 | N/A |
| AC-S21-07 | Runtime plugin **không có quyền DDL**; DDL chỉ qua migration do Core quản; `DROP`/`ALTER` trên `public`/schema Core/schema tenant khác bị từ chối; destructive migration cần backup/approval. | US-S21-05; BR-S21-09/10; Q5/Q6 | N/A |
| AC-S21-08 | Plugin dùng SQL/ORM tự do trong schema của mình nhưng mọi query phải tham số hóa/allowlist identifier; test injection không đọc/ghi được ngoài phạm vi; không nối chuỗi SQL từ input. | US-S21-01; BR-S21-05; Q6 | N/A |
| AC-S21-09 | Connection quota/timeout/row limit theo plugin/tenant; một plugin chạy query nặng hoặc mở nhiều connection không làm cạn pool của Core/plugin khác; có metric/alert. | US-S21-08; BR-S21-11; Q9/Q10 | N/A |
| AC-S21-10 | Ghi primary; đọc replica có kiểm soát; read-after-write đọc primary trong cửa sổ đồng bộ; replica lỗi không làm mất ghi; chính sách được test. | US-S21-08; BR-S21-14; Q9 | N/A |
| AC-S21-11 | Một plugin mất DB/treo không làm Core hoặc plugin khác DOWN; health từng plugin phản ánh đúng; circuit breaker hoạt động. | US-S21-08; BR-S21-13; Q10/Q13 | N/A |
| AC-S21-12 | Audit ghi DDL, cấp/xoay/thu hồi credential, đọc bảng Core, cross-plugin access, lỗi xác thực; có tenant/plugin/trace; không chứa secret/PII. | US-S21-03; BR-S21-12; Q10/Q14 | N/A |
| AC-S21-13 | 9 plugin chuyển đổi **từng plugin**, có feature flag dual-mode (gateway/direct) để so sánh kết quả và rollback; sau chuyển đổi bỏ gRPC/Internal Write Proxy; Kafka giữ cho event/outbox; regression `SAAS` multi-tenant và `SINGLE_COMPANY` in-process Pass; plugin chưa chuyển đổi vẫn chạy. | US-S21-09; Q7/Q11/Q12 | N/A trừ khi có UI admin |
| AC-S21-14 | Backup/restore/health theo Q13 (Pending; đề xuất Core sở hữu cho mọi schema plugin); restore drill thành công; runbook có lệnh thật; rollback không mất dữ liệu. | US-S21-06; BR-S21-17; Q13 | N/A |
| AC-S21-15 | Tài liệu developer/deployment cập nhật; ADR sửa AGENTS #24 và `agent_architect.md` mục 2.7 được duyệt; `check-docs` Pass, không link gãy. | Q14; AGENTS #24 | N/A |
| AC-S21-16 | Nếu có UI cấu hình/health connection: Desktop ≥1280px và Mobile 390x844; 0 `console.error`; `#id` ổn định; i18n 100%; filter/sort/page đồng bộ URL nếu là màn hình dữ liệu. | AGENTS UI; Q14 | Desktop và Mobile bắt buộc |

**Ghi chú AC:** AC-S21-02/03/04/05/06/07/08/12 là **bắt buộc tối thiểu** theo Q1–Q7. AC-S21-14 chờ Q13; AC-S21-15/16 dùng đề xuất Q14 và phải xác nhận trước QA. AC-S21-16 chỉ áp dụng nếu phát sinh UI; nếu không, ghi N/A có lý do trong TR.

## 4. Câu hỏi và quyết định của người dùng (Q1–Q14)

Cột "Trả lời" ghi quyết định của người dùng cho Q1–Q12 (nguồn: `AskUserQuestion` phiên chính, 2026-12-08; điều phối viên ghi lại). Q13–Q14 **để Pending**, kèm đề xuất mặc định nhưng không đánh dấu approved. "Khuyến nghị của BA" chỉ là tham khảo lịch sử, không thay quyết định.

### 4.1. Nhóm chặn CONF — đã có quyết định Q1–Q5

| Mã | Câu hỏi | Phương án | Trade-off | Khuyến nghị của BA (tham khảo) | Trả lời của người dùng |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Q1 | Plugin được truy cập dữ liệu nào? | A. Chỉ dữ liệu của chính plugin. B. Được đọc chéo plugin qua cơ chế kiểm soát. C. Được đọc cả bảng Core. | A an toàn nhất, ít phá ranh giới; B đáp ứng nhu cầu thực nhưng phải mở quyền/view/allowlist và audit; C rủi ro cao nhất, phá ranh giới Core/Plugin. | A + B giới hạn. | **C — Đọc cả bảng Core**, với ràng buộc cứng: chỉ dữ liệu Core trong **tenant đã xác thực**, **read-only**, qua role/view/RLS do Core cấp; cấm tenant khác và bảng platform-admin. |
| Q2 | Mô hình CSDL đích? | A. Shared DB + RLS. B. Schema-per-(Tenant, Plugin) như hiện tại. C. Database-per-Tenant. D. Database-per-(Tenant, Plugin). E. Hybrid/tiered. | A rẻ nhất nhưng RLS/GUC phức tạp, rủi ro plugin độc hại; B ít thay đổi, cô lập schema/role; C cô lập vật lý, chi phí/vận hành cao; D cô lập tối đa, chi phí rất cao; E linh hoạt nhưng hai code path. | B cho giai đoạn đầu; E dài hạn. | **B — Schema-per-(Tenant, Plugin)**; giữ schema `tenant_<id8>_<plugin>` và role theo cặp. |
| Q3 | Connection info cấp ở mức nào và runtime đa tenant chọn thế nào? | A. Per plugin. B. Per tenant. C. Per (tenant, plugin). D. Kèm runtime per-tenant. | A đơn giản nhưng không cô lập tenant; B giảm số credential nhưng plugin dùng chung quyền trong tenant; C cô lập tốt nhất, nhiều credential; D giảm rủi ro multi-tenant nhưng tăng chi phí process. | C. | **C — Per (tenant, plugin)**; credential riêng từng cặp, chọn theo request đã xác thực, không cache toàn cục. |
| Q4 | Ai quản lý credential; rotation/TTL/thu hồi? | A. Core cấp động. B. Vault/secret manager. C. K8s Secret. D. Config tĩnh. | A linh hoạt, không thêm dịch vụ; B mạnh nhưng nặng cho on-prem; C phù hợp K8s nhưng không phải on-prem; D rủi ro leak, không rotation. | A + secret manager. | **A + B — Core cấp động + secret manager/Vault**; TTL/rotation/thu hồi; **cấm config tĩnh**. |
| Q5 | Ai sở hữu schema/migration; Entity Registry còn vai trò gì? | A. Plugin tự migrate. B. Core migrate hộ. C. Hybrid: Core sở hữu schema/role/history, plugin cung cấp migration và có thể chạy qua migration role. | A tự chủ nhưng khó kiểm soát/checksum/rollback; B an toàn nhưng plugin phụ thuộc Core; C cân bằng nhưng cần contract rõ. | C. | **C — Core sở hữu, plugin cung cấp**: Core tạo/drop schema, role, migration history; plugin đóng gói migration + checksum; Entity Registry vẫn bắt buộc. |

### 4.2. Nhóm chặn DES — đã có quyết định Q6–Q8

| Mã | Câu hỏi | Phương án | Trade-off | Khuyến nghị của BA (tham khảo) | Trả lời của người dùng |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Q6 | Kiểm soát truy vấn: descriptor/allowlist hay SQL/ORM tự do; có DDL? | A. Giữ descriptor/allowlist. B. SQL/ORM tự do trong schema của mình. C. Hybrid: descriptor cho cross-plugin/sensitive, SQL tự do cho nội bộ. D. Cho DDL tự do. | A kiểm soát tốt nhưng hạn chế; B tự chủ nhưng injection/leak; C cân bằng; D rủi ro phá dữ liệu. | C. | **B — SQL/ORM tự do, cấm DDL**: plugin dùng SQL/ORM trong schema của mình; DDL chỉ qua migration do Core quản; cấm runtime role có quyền DDL. |
| Q7 | Số phận `PluginDataServiceGrpc`, Kafka, Internal Write Proxy? | A. Bỏ hẳn gRPC. B. Giữ gRPC cho cross-plugin read. C. Dual-mode chuyển đổi. D. Bỏ Kafka. E. Bỏ Internal Write Proxy. | A gãy cross-plugin/plugin chưa chuyển đổi; B giữ kiểm soát; C an toàn nhưng hai mô hình; D mất event-driven; E mất kiểm soát ghi chéo. | B + C. | **A + E — bỏ gRPC và Internal Write Proxy; giữ Kafka** cho event async/outbox/đồng bộ. Giai đoạn chuyển đổi vẫn có cờ dual-mode theo Q11 để so sánh/rollback. |
| Q8 | Ghi dữ liệu liên plugin: trực tiếp hay qua proxy/event? | A. Ghi trực tiếp bảng plugin khác. B. Qua Internal Write Proxy. C. Qua event/Kafka. | A đơn giản nhưng mất nhất quán/quyền; B kiểm soát, có trễ; C async, không phù hợp giao dịch đồng bộ. | B đồng bộ; C async. | **C — Event/outbox qua Kafka**; không ghi chéo trực tiếp bảng plugin khác. |

### 4.3. Nhóm triển khai/nghiệm thu — Q9–Q12 đã có quyết định; Q13–Q14 Pending

| Mã | Câu hỏi | Phương án | Trade-off | Khuyến nghị của BA (tham khảo) | Trả lời của người dùng |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Q9 | Read-replica cấp thế nào; ghi primary; read-after-write? | A. Chỉ primary. B. Replica cho read, primary cho write. C. Replica tùy chọn theo plugin. | A đơn giản, tải đọc cao; B tăng hiệu năng nhưng lag; C linh hoạt, phức tạp. | B. | **B — Ghi primary, đọc replica có kiểm soát**; read-after-write đọc primary trong cửa sổ đồng bộ; replica lỗi không làm mất ghi. |
| Q10 | Kiểm soát plugin độc hại/lỗi, quota, timeout, audit, leak? | A. Chỉ role least privilege. B. A + quota/timeout/circuit breaker. C. B + audit/redaction/scan. | A chưa đủ; B giảm resource exhaustion; C đầy đủ nhưng vận hành nhiều. | C. | **C — Audit + quota + timeout đầy đủ**: audit DDL/truy vấn nhạy cảm, quota thời gian/kết nối/row, timeout, phát hiện credential leak. |
| Q11 | Rollout từng plugin hay big-bang; dual-mode/rollback? | A. Big-bang. B. Từng plugin + dual-mode. C. Từng tenant. | A nhanh nhưng rủi ro cao; B an toàn, thời gian dài; C phù hợp SaaS nhưng phức tạp. | B. | **B — Từng plugin, dual-mode có cờ**: chuyển lần lượt, feature flag, so sánh kết quả, rollback theo plugin. |
| Q12 | `SINGLE_COMPANY` và `SAAS` dùng cùng cơ chế? | A. Cùng contract, khác transport. B. Hai contract riêng. C. Chỉ làm `SAAS`. | A đồng nhất nhưng cần test hai runtime; B linh hoạt nhưng trùng lặp; C bỏ sót on-prem. | A. | **A — SAAS multi-tenant + in-process**: giữ kiến trúc hiện tại, routing credential theo tenant, không thêm hạ tầng per-tenant. |
| Q13 | Ai sở hữu backup/restore/health của DB plugin? | A. Core/ops. B. Plugin. C. Chia sẻ: Core backup hạ tầng, plugin chịu semantics dữ liệu. | A tập trung, an toàn; B plugin tự chủ nhưng khó chuẩn hóa; C cân bằng, cần contract. | C. | **Chưa trả lời — Pending.** Đề xuất mặc định: **Core sở hữu backup/restore/health cho mọi schema plugin**; plugin cung cấp metadata/migration. Chặn bước 07/08, không đánh dấu approved. |
| Q14 | Bằng chứng nghiệm thu bắt buộc? | A. Chỉ unit test. B. Cross-tenant + credential + SQL safety + failure isolation + E2E + docs. C. B + security review độc lập. | A không đủ; B đủ cho QA; C mạnh hơn nhưng cần reviewer. | C nếu có reviewer; tối thiểu B. | **Chưa trả lời — Pending.** Đề xuất mặc định: QA E2E + screenshot theo chuẩn hiện hành + cross-tenant/credential/SQL safety/failure isolation; chặn bước 08, không đánh dấu approved. |

### 4.4. Trạng thái trả lời

- **Q1–Q12: đã có quyết định** của người dùng ngày 2026-12-08; dùng làm ràng buộc cho Architect.
- **Q13–Q14: Pending**; đề xuất mặc định đã ghi nhưng chưa approved; chặn bước 07/08.
- Không suy diễn câu trả lời cho Q13–Q14 từ im lặng; PM phải hỏi lại trước khi QA/DoD.

## 5. Ảnh hưởng đến quy định hiện hành

Người dùng đã chọn thay đổi kiến trúc tại **Q1 (đọc bảng Core)** và **Q7 (bỏ gRPC/Internal Write Proxy, giữ Kafka)**. Vì vậy phải có ADR sửa/thay thế rule trước khi code; PM **giữ nguyên** AGENTS.md và rules trong lúc chờ ADR.

| Quy định | Nội dung hiện tại | Quyết định/Q1–Q12 | Việc phải làm |
| :--- | :--- | :--- | :--- |
| [AGENTS.md](../../../../AGENTS.md) điều cấm #24 | Plugin không gọi thẳng REST API plugin khác; chỉ qua `PluginDataServiceGrpc`, Kafka hoặc Core Internal Proxy. | Q7 bỏ gRPC/Internal Write Proxy; Q1 cho đọc bảng Core; Q8 giữ Kafka cho event/outbox. | Architect viết `ADR-S21-003` sửa/thay thế rule #24; nêu rõ phạm vi direct DB, Core-table read read-only, Kafka cho async; PM chỉ cập nhật AGENTS.md sau khi ADR được duyệt. |
| [agent_architect.md](../../../../.agents/rules/agent_architect.md) mục 2.7 | Plugin tuyệt đối không truy cập trực tiếp bảng CSDL; chỉ 3 kênh chuẩn hóa. | Q1/Q6/Q7 chọn direct DB + SQL/ORM + Core-table read read-only. | Architect viết ADR thay thế/sửa đổi mục 2.7; nêu ngoại lệ, điều kiện, thời hạn, rollback; reviewer kỹ thuật duyệt. |
| [AGENTS.md](../../../../AGENTS.md) — Tenant isolation | Mọi query/mutation/cache/message phải có tenant context đã xác thực; không tin tenant ID client. | Không đổi; Q1 nhấn mạnh chỉ đọc Core trong tenant đã xác thực, read-only. | Thiết kế phải chứng minh fail-closed bằng test trên PostgreSQL thật; cấm đọc tenant khác/platform-admin. |
| [AGENTS.md](../../../../AGENTS.md) — Entity Registry | Entity plugin phải đăng ký registry. | Q5 giữ Entity Registry bắt buộc. | Giữ nguyên; mở rộng metadata nếu cần. |

**Quy trình sửa rule:** CONF đã có quyết định → Architect viết `ADR-S21-003` (ranh giới Core/Plugin + protocol disposition + rule amendment) → PM cập nhật AGENTS.md/rules đúng phạm vi được duyệt → QA kiểm docs. PM/BA không tự sửa trước khi ADR được duyệt.

## 6. Gate

| Gate | Trạng thái | Người quyết định | Nguồn/phiên bản/ngày |
| :--- | :--- | :--- | :--- |
| Scope approval | **Approved cho Q1–Q12** | Người dùng | `AskUserQuestion` phiên chính Claude Code, 2026-12-08; điều phối viên ghi lại; `CONF-S21-001` 1.0 |
| Design ready | **Pending** | PM sau đối soát Architect + reviewer kỹ thuật | Chưa có SOL/ADR/DES |
| QA xác nhận | **Pending** | QA | Chưa có item/code; Q14 Pending |
| PM đánh giá DoD | **Pending** | PM | Chưa có TR |
| Customer acceptance | **Pending** | Người dùng/khách hàng | Chưa có nghiệm thu |
| Closure | **Pending** | PM sau nghiệm thu | Chưa đóng |

> **Q13–Q14 chưa được duyệt.** Chúng không chặn bước 05–06 nhưng **chặn bước 07/08**. PM phải ghi nhận câu trả lời hoặc quyết định mặc định có nguồn trước khi QA/DoD; không suy diễn từ im lặng.

## 7. Giả định và rủi ro nếu thiếu thông tin

| Mã | Nội dung | Trạng thái | Ghi chú |
| :--- | :--- | :--- | :--- |
| A-S21-01 | "DB" là PostgreSQL; MongoDB/Redis ngoài phạm vi. | **Confirmed** | Không mở Mongo/Redis trong Sprint 21. |
| A-S21-02 | Plugin tự chủ dữ liệu của mình; đọc chéo là câu hỏi mở. | **Confirmed theo Q1** | Được đọc bảng Core trong tenant, read-only; cross-plugin read phải có cơ chế kiểm soát, không mặc định. |
| A-S21-03 | SaaS multi-tenant vẫn là mục tiêu. | **Confirmed theo Q12** | Giữ SaaS multi-tenant + in-process. |
| A-S21-04 | Giữ `tenant_id`, RLS, JWT, audit, TLS. | **Confirmed** | Không nới lỏng; test cross-tenant bắt buộc. |
| A-S21-05 | Kafka vẫn cần cho async. | **Confirmed theo Q7** | Giữ Kafka; bỏ gRPC/Proxy. |
| A-S21-06 | Chỉ thay đổi luồng đồng bộ của chính plugin; cross-plugin/async giữ nguyên. | **Confirmed theo Q7/Q8** | Direct DB cho dữ liệu plugin; async qua Kafka; không ghi chéo trực tiếp. |
| A-S21-07 | Credential ngắn hạn/không plaintext. | **Confirmed theo Q4** | Core + secret manager; TTL/rotation/thu hồi. |
| A-S21-08 | Không đọc trực tiếp platform/global. | **Confirmed theo Q1** | Cấm bảng platform-admin/toàn cục; chỉ Core table trong tenant. |

**Rủi ro còn lại:** Q13 (backup/health ownership) và Q14 (bằng chứng nghiệm thu) chưa được trả lời. Đề xuất mặc định đã ghi tại mục 4.3 nhưng **chưa approved**; phải chốt trước bước 07/08. Không được suy diễn câu trả lời từ im lặng.

## 8. Truy vết

| Nguồn | Phân tích | Đối chuẩn | Xác nhận |
| :--- | :--- | :--- | :--- |
| [RAW-S21-001](../01_raw_notes/01_RAW-S21-001_plugin_direct_db_access_requirements.md) mục 1 + giả định A-S21-01…08 | [ANL-S21-001](../02_analysis/01_ANL-S21-001_plugin_direct_db_analysis.md) mục 1–17 | [BENCH-S21-001](../03_benchmarks/01_BENCH-S21-001_plugin_direct_db_benchmarks.md) B-S21-01…06 | `CONF-S21-001` AC-S21-01…16, Q1–Q14 |
| RAW mục 1 — connection info/tự kết nối | ANL 2–3, 9 | B-S21-01…06 | AC-S21-01/02/13; Q2/Q3/Q7 |
| RAW mục 1 — bỏ giao tiếp plugin | ANL 3.2, 10, 11 | B-S21-01/02 | AC-S21-04/13; Q1/Q7/Q8 |
| AGENTS #24 / architect 2.7 | ANL 4 | Không có nguồn ngoài thay thế | CONF mục 5; Q1/Q7/Q8 |
| Tenant isolation | ANL 9, 12 | B-S21-04/05 | AC-S21-02/03; Q2/Q3/Q10 |
| Credential | ANL 9, 12 | B-S21-06 | AC-S21-05; Q4 |
| Migration/Entity Registry | ANL 10 | B-S21-01/03/05 | AC-S21-06/07/14; Q5/Q6 |
| 9 plugin/SDK | ANL 10 | B-S21-01/02 | AC-S21-13; Q7/Q11 |
| Vận hành/kiểm chứng | ANL 11–14 | B-S21-04/05/06 | AC-S21-09…16; Q9–Q14 |

## 9. Phần chưa làm và chưa kiểm chứng

- Q1–Q12 đã có quyết định; **Q13–Q14 chưa trả lời**.
- Chưa có `SOL-S21-001`, `ADR-S21-001…003`, `DES-ARCH/DB/API/UI`; bước 05 chỉ mở sau khi CONF 1.0 (đã đạt) và PM giao Architect.
- Chưa tạo item `FEAT-71…`, `TASK-596…`, `REFACTOR-7…`, `BUG-326…`; chưa có code.
- Chưa có đo đạc hiệu năng/latency của mô hình hiện tại hoặc mô hình mới; không có số liệu để biện minh bằng hiệu năng.
- Chưa có benchmark thực tế trên open-erp; `BENCH-S21-001` là desk research tài liệu chính thức.
- Chưa xác minh Vault/K8s Secret/secret manager trong môi trường on-prem thực tế.
- Chưa có QA/test plan/TR; chưa có bằng chứng cross-tenant hay credential leak.
- Chưa có quyết định sửa AGENTS.md #24/`agent_architect.md` 2.7; rule giữ nguyên chờ ADR.
- `check-docs` đã chạy exit 0 sau khi BA bàn giao; sẽ chạy lại sau cập nhật CONF/Architect.

## 10. Bước tiếp theo

1. PM giao `sdlc-architect` theo [HANDOFF-S21-002](../05_solutions/00_HANDOFF-S21-002_sdlc_architect_work_order.md) 1.2: SOL/ADR/DES, ADR sửa rule #24/2.7, threat model, Core-table access matrix, credential/runtime routing, migration, dual-mode rollout.
2. Architect bàn giao; PM kiểm Design ready và reviewer kỹ thuật.
3. Trước bước 07/08, người dùng chốt Q13–Q14 hoặc PM ghi quyết định mặc định có nguồn; không đánh dấu approved khi chưa có.
4. PM cấp item sau Design ready; Developer code; QA lập `TP-S21-001` và một `TR-S21-001` canonical.

## 11. Lịch sử

| Phiên bản | Ngày | Thay đổi | Người review/phê duyệt và nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-08 | BA soạn Draft: scope in/out, AC-S21-01…16 đề xuất, Q1–Q14 với phương án/trade-off/khuyến nghị, ảnh hưởng rule #24/2.7, gate Pending | `sdlc-ba` theo [HANDOFF-S21-001](../01_raw_notes/02_HANDOFF-S21-001_sdlc_ba_work_order.md) 1.0; chưa có câu trả lời người dùng; **không có trạng thái duyệt/chữ ký** |
| 1.0 | 2026-12-08 | **Scope approval Q1–Q12**: Q1 đọc bảng Core (read-only, cùng tenant, qua role/view/RLS); Q2 Schema-per-(Tenant,Plugin); Q3 per (tenant,plugin); Q4 Core + secret manager; Q5 Core sở hữu/plugin cung cấp; Q6 SQL/ORM tự do, cấm DDL; Q7 bỏ gRPC/Proxy, giữ Kafka; Q8 event/outbox; Q9 primary ghi/replica đọc; Q10 audit+quota+timeout; Q11 từng plugin/dual-mode; Q12 SaaS multi-tenant + in-process. AC cập nhật; Q13–Q14 Pending chặn bước 07/08 | Người dùng qua `AskUserQuestion` phiên chính Claude Code 2026-12-08; điều phối viên ghi lại, PM ghi nhận; không tự ký thay |
