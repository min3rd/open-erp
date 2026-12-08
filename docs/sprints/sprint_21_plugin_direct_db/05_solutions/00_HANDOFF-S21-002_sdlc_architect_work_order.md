# HANDOFF-S21-002 — Work order bước 05–06 cho `sdlc-architect`

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | HANDOFF-S21-002 / Work order / Sprint 21 — `sprint_21_plugin_direct_db` |
| Trạng thái / phiên bản / cập nhật | **Assigned** — CONF 1.0 Approved Q1–Q12; Q13–Q14 Pending / 1.2 / 2026-12-08 |
| Owner / reviewer | `sdlc-pm` / `sdlc-architect` nhận việc; PM đối soát |
| Baseline | `develop` commit `8281238e` + working tree Sprint 20 chưa commit |
| Đọc trước | [READ-S21-001](../00_READING_GUIDE.md) · [RAW-S21-001](../01_raw_notes/01_RAW-S21-001_plugin_direct_db_access_requirements.md) · `02_analysis/01_ANL-S21-001…` · `03_benchmarks/01_BENCH-S21-001…` · `04_confirmation/01_CONF-S21-001…` |

## 1. Mục tiêu gói việc

Chuyển scope/AC và các câu hỏi Q1–Q14 thành **phương án kiến trúc có thể quyết định**:

1. `SOL-S21-001`: so sánh phương án, trade-off, threat model, roadmap chuyển đổi 9 plugin.
2. `ADR-S21-001`: mô hình plugin truy cập CSDL và mức cấp connection.
3. `ADR-S21-002`: credential lifecycle + schema/migration ownership.
4. `ADR-S21-003`: số phận `PluginDataServiceGrpc`/Kafka/Internal Write Proxy và **đề xuất sửa AGENTS.md điều cấm #24 + `agent_architect.md` mục 2.7**.
5. DES DB/API/runtime đủ contract để code **sau khi** người dùng trả lời Q1–Q5 và CONF được duyệt.

**Không** code, **không** tạo item, **không** tuyên bố Design ready/Approved.

## 1.1. Quyết định đã chốt của người dùng (Q1–Q12)

Nguồn: người dùng trả lời qua `AskUserQuestion` trong phiên chính Claude Code ngày **2026-12-08**; điều phối viên ghi lại, PM ghi vào `CONF-S21-001` 1.0.

| Mã | Quyết định | Ràng buộc thiết kế |
| :--- | :--- | :--- |
| Q1 | **Đọc cả bảng Core** | Chỉ dữ liệu Core trong tenant đã xác thực, read-only, qua role/view/RLS Core cấp; cấm tenant khác và bảng platform-admin. Phải có **ma trận bảng/cột/view/role/filter tenant** và chứng minh fail-closed. |
| Q2 | **Schema-per-(Tenant, Plugin)** | Giữ schema `tenant_<id8>_<plugin>` + role `<schema>_app`; không chuyển DB-per-tenant. |
| Q3 | **Per (tenant, plugin)** | Credential riêng từng cặp; chọn theo request đã xác thực; không cache credential toàn cục; không tin tenant client. |
| Q4 | **Core + secret manager** | Core cấp động + Vault/secret manager; TTL/rotation/thu hồi; cấm config tĩnh/plaintext trong manifest/image/log. |
| Q5 | **Core sở hữu, plugin cung cấp** | Core tạo/drop schema, role, migration history; plugin đóng gói migration + checksum; Entity Registry bắt buộc. |
| Q6 | **SQL/ORM tự do, cấm DDL** | Plugin dùng SQL/ORM tham số hóa trong schema của mình; runtime role **không có DDL**; DDL chỉ qua migration Core quản. |
| Q7 | **Bỏ gRPC/Proxy, giữ Kafka** | Direct DB cho đọc/ghi dữ liệu plugin; bỏ `PluginDataServiceGrpc` và Internal Write Proxy; Kafka giữ cho event async/outbox/đồng bộ. |
| Q8 | **Event/outbox qua Kafka** | Không ghi chéo trực tiếp bảng plugin khác; ghi/đồng bộ liên plugin qua Kafka. |
| Q9 | **Ghi primary, đọc replica có kiểm soát** | Read-after-write đọc primary trong cửa sổ đồng bộ; replica lỗi không làm mất ghi. |
| Q10 | **Audit + quota + timeout đầy đủ** | Audit DDL/truy vấn nhạy cảm/credential; quota connection-thời gian-row; phát hiện credential leak. |
| Q11 | **Từng plugin, dual-mode có cờ** | Chuyển lần lượt, feature flag, so sánh kết quả gateway/direct, rollback theo plugin. |
| Q12 | **SAAS multi-tenant + in-process** | Giữ kiến trúc hiện tại; routing credential theo tenant; không thêm hạ tầng per-tenant; không phá Sprint 20. |

## 1.2. Bốn ràng buộc cứng PM yêu cầu

1. **"Đọc cả bảng Core" không được phá cô lập tenant** — bất biến AGENTS.md vẫn giữ. Plugin chỉ đọc dữ liệu Core **trong tenant đã xác thực**, read-only, qua role/view/RLS; cấm nhìn tenant khác hoặc bảng platform-admin. Phải có test cross-tenant chứng minh fail-closed.
2. **ADR riêng cho ranh giới Core/Plugin** — gồm ma trận quyền truy cập bảng Core (bảng nào, cột nào, view/role nào, lọc tenant thế nào) và score rủi ro; Q1 + Q7 + Q11 là thay đổi lớn nhất.
3. **ADR bắt buộc sửa/thay thế** AGENTS.md điều cấm #24 và `.agents/rules/agent_architect.md` mục 2.7. PM **giữ nguyên rule**; Architect soạn nội dung thay thế, người dùng duyệt sau; không tự sửa file rule.
4. **Q13–Q14 Pending** — ghi thành open item chặn bước 07/08; đề xuất mặc định: Core sở hữu backup/restore/health cho mọi schema plugin; QA E2E + screenshot theo chuẩn hiện hành. Không đánh dấu approved khi chưa có nguồn.

## 2. Input và baseline

| Input | Yêu cầu |
| :--- | :--- |
| `RAW-S21-001` 0.2 | Nguyên văn + Q1–Q14 + giả định A-S21-01…08 |
| `ANL-S21-001` | Problem statement, luồng hiện tại, stories/BR, phân loại dữ liệu, risk, AC nháp |
| `BENCH-S21-001` | Nguồn thật; không bịa |
| `CONF-S21-001` 1.0 | **Approved Q1–Q12**; AC-S21-01…16 đã cập nhật; Q13–Q14 Pending (chặn bước 07/08) |
| Sprint 19 | `ADR-S19-001…005`, `DES-DB-S19-001`, RLS/GUC/datasource/gateway |
| Sprint 20 | `ADR-S20-002`, `DES-ARCH-S20-002` (in-process `SINGLE_COMPANY`, container `SAAS`) |
| Source | `TenantDatasourceService`, `PluginMigrationExecutor`, `PluginDataExecutor`, `PluginDataGrpcService`, `plugins/sdk/.../PluginDataClient`, `InternalEntityWriteProxyResource`, 9 `plugin.json` |
| Git | `develop` `8281238e`; working tree Sprint 20 chưa commit |

## 3. Owner, write scope, dependency

| Trường | Giá trị |
| :--- | :--- |
| Owner | `sdlc-architect` |
| Reviewer | `sdlc-pm`; reviewer kỹ thuật độc lập Pending |
| Write scope | `docs/sprints/sprint_21_plugin_direct_db/05_solutions/**` và `docs/sprints/sprint_21_plugin_direct_db/06_designs/**` |
| Không được ghi | `AGENTS.md`, `.agents/rules/**`, `src/**`, `plugins/**`, `07_items/**`, `docs/README.md`, task board/work log/changelog, file Sprint 19/20 |
| depends_on | BA bàn giao ANL/BENCH/CONF (đã có); Q1–Q5 cần người dùng trả lời trước khi chốt ADR; **CONF phải được duyệt** |
| blocks | Item bước 07 và toàn bộ code Sprint 21 |

> **Trạng thái giao việc:** `CONF-S21-001` 1.0 đã **Approved Q1–Q12** (nguồn: người dùng, `AskUserQuestion`, 2026-12-08), nên work order này **có hiệu lực**. Q13–Q14 vẫn Pending, chặn bước 07/08; Architect được phép thiết kế với đề xuất mặc định nhưng phải ghi rõ là giả định chờ duyệt.

## 4. Output bắt buộc

### 4.1. `SOL-S21-001` — Giải pháp tổng thể

- Bối cảnh, vấn đề, mục tiêu, phạm vi.
- Phân tích hiện trạng có dẫn source: plugin không giữ credential; Core sở hữu schema/migration; query descriptor; cross-plugin WRITE denied; runtime đa tenant.
- So sánh tối thiểu 3 phương án:
  - A. Giữ gateway, chỉ tối ưu (baseline).
  - B. Plugin tự kết nối DB **chỉ dữ liệu của mình**, Core cấp credential + role/schema; cross-plugin vẫn qua event/proxy.
  - C. Plugin tự kết nối và **đọc chéo bảng plugin/Core** trực tiếp.
  - Có thể thêm D (Database-per-Tenant-Plugin, per-tenant runtime).
- Trade-off: cô lập tenant, bảo mật, hiệu năng, vận hành, migration, chi phí, khả năng giữ SaaS multi-tenant.
- Threat model: plugin độc hại, SQL injection/DDL, credential leak, cross-tenant, resource exhaustion, supply chain.
- Roadmap chuyển đổi 9 plugin, dual-mode/feature flag, rollback, tiêu chí go/no-go.
- Truy vết `Q1–Q14` → quyết định/phương án; `AC nháp` → thiết kế dự kiến.

### 4.2. `ADR-S21-001` — Ranh giới Core/Plugin và truy cập bảng Core

Phải trả lời rõ:

- Q1: plugin được đọc bảng Core nào, cột nào, qua view/role nào, lọc tenant thế nào; bảng platform-admin/toàn cục bị cấm.
- **Ma trận quyền truy cập bảng Core** đầy đủ (bảng/view/cột/role/điều kiện tenant/audit) và chứng minh fail-closed.
- Q2: giữ Schema-per-(Tenant, Plugin); không chuyển DB-per-tenant.
- Ranh giới Core/Plugin sau khi bỏ gRPC/Proxy; cross-plugin read (nếu còn) phải có cơ chế kiểm soát, không mặc định cấp quyền bảng plugin khác.
- Rủi ro và score: Q1 + Q7 + Q11 là thay đổi lớn nhất.

### 4.3. `ADR-S21-002` — Datasource, credential và runtime routing

- Q3: credential per `(tenant, plugin)`; runtime `SAAS` multi-tenant và `SINGLE_COMPANY` in-process chọn connection/role theo request đã xác thực; không cache toàn cục.
- Q4: Core cấp động + secret manager/Vault; TTL/rotation/thu hồi; không plaintext/log/manifest/image.
- Q12: giữ kiến trúc hiện tại, không thêm hạ tầng per-tenant; không phá Sprint 20.
- Pool/quota/timeout, connection lifecycle, fail-closed, health và audit.

### 4.4. `ADR-S21-003` — Migration, rollout dual-mode và sửa rule

- Q5: Core sở hữu schema/role/migration history; plugin cung cấp migration + checksum; Entity Registry bắt buộc; một writer; backup/rollback (Q13 pending).
- Q6: runtime SQL/ORM tự do nhưng không DDL; DDL chỉ qua migration Core quản.
- Q11: chuyển từng plugin, dual-mode có cờ, so sánh kết quả, rollback.
- Q7/Q8: bỏ `PluginDataServiceGrpc` và Internal Write Proxy; giữ Kafka cho event/outbox; không ghi chéo trực tiếp.
- **Đề xuất chính xác nội dung thay thế/sửa đổi** AGENTS.md điều cấm #24 và `agent_architect.md` mục 2.7, kèm lý do, phạm vi ngoại lệ, điều kiện hiệu lực và rollback.
- Ghi rõ: ADR chỉ có hiệu lực sau khi người dùng duyệt; Architect **không tự sửa** rule.

### 4.5. DES bước 06 (điều kiện)

- `DES-ARCH-S21-001`: luồng runtime, pool/connection per tenant, context propagation, failure isolation, circuit breaker, health, observability, rollback.
- `DES-DB-S21-001`: role/schema/database, RLS policy, search_path, migration/history/checksum, backup/restore, credential rotation.
- `DES-API-S21-001`: contract cấp connection/secret cho plugin (nếu có), cấu hình SDK, mã lỗi `UPPER_SNAKE_CASE`, 4 khuôn mẫu API; không hardcode secret.
- `DES-UI-S21-001`: chỉ tạo nếu có màn hình cấu hình connection/health; nếu không, ghi N/A có lý do.
- Mọi DES ghi rõ **giả định** theo Q chưa trả lời; không giả lập quyết định của người dùng.

## 5. Ràng buộc kiến trúc bắt buộc

1. Giữ `tenant_id`/RLS; không có phương án bỏ cô lập tenant.
2. Không tin tenant ID client; tenant context lấy từ token/filter đã xác thực.
3. Không đưa nghiệp vụ vào Core; plugin vẫn là module/bundle độc lập.
4. Entity plugin vẫn đăng ký Entity Registry; migration/backup an toàn.
5. Không dùng H2/mock DB; test trên PostgreSQL/Redis thật.
6. Không hardcode credential/URL; dùng config/secret.
7. Không phá `SINGLE_COMPANY` in-process hoặc `SAAS` container đang có.
8. Mọi thay đổi contract phải có version, consumer, migration path, rollback.
9. **Không giả định RLS đã có trên bảng plugin.** Kiểm tra thực tế: phần lớn migration plugin không bật `ENABLE ROW LEVEL SECURITY` (chỉ `document-template` có policy); cô lập hiện dựa vào schema-per-(tenant,plugin) + quyền role + `search_path` + tenant predicate do Core sinh. Thiết kế direct access phải nêu rõ bổ sung RLS hay dựa vào role/schema, kèm test cross-tenant thật.
10. **Phải xử lý các phụ thuộc đọc chéo đang có**: `attendance → employee.assignment.list`; `document-template → employee.get/assignment.list`, `form.file.get/response`; `form → catalog.items.by.type/types.by.code/types.visible`. Nêu rõ giữ gateway cho cross-plugin READ hay cấp quyền DB trực tiếp; nếu cấp quyền, phải có allowlist/contract và test.
11. Mọi test/kiểm chứng dùng PostgreSQL/Redis thật; không H2/mock DB.
12. **Core-table read (Q1):** chỉ bảng/cột trong ma trận, cùng tenant đã xác thực, read-only, qua role/view/RLS; cấm bảng platform-admin/toàn cục/tenant khác; phải có test cross-tenant và audit.
13. **Q13–Q14:** ghi giả định đề xuất (Core sở hữu backup/restore/health; QA E2E + screenshot) và đánh dấu **Pending**, không coi là approved; chặn bước 07/08.
14. **Rule amendment:** `ADR-S21-003` đề xuất text thay thế AGENTS #24 + `agent_architect.md` 2.7; Architect không sửa file rule, PM chỉ cập nhật sau duyệt.

## 6. Điều cấm

- Không code, không sửa source/plugin/SDK/migration.
- Không tạo item hoặc file `07_items/`.
- Không sửa AGENTS.md/rules; chỉ đề xuất.
- Không tuyên bố `Approved`, `Design ready`, `QA Pass`.
- Không bịa nguồn/benchmark/kết quả test.
- Không sửa file Sprint 19/20 hoặc index do PM sở hữu.

## 7. Cách kiểm chứng và điều kiện hoàn thành

| Kiểm tra | Điều kiện đạt |
| :--- | :--- |
| Truy vết Q1–Q14 | Mỗi Q có phương án/khuyến nghị và điểm còn chờ người dùng |
| Truy vết AC nháp | Mỗi AC có DES/item dự kiến hoặc lý do chưa |
| Tenant isolation | Có phân tích fail-closed và test dự kiến cross-tenant |
| Threat model | Có ít nhất 6 nhóm rủi ro + biện pháp |
| Migration path | 9 plugin có thứ tự/dual-mode/rollback |
| Rule amendment | Có text đề xuất cho AGENTS #24 + architect §2.7, không tự áp dụng |
| Link/ID | `check-docs` exit 0 |
| Trạng thái | SOL/ADR `Proposed`, DES `Draft`, Self-reviewed; Design ready Pending |

## 8. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-08 | PM tạo work order bước 05–06; input/write scope/output/constraints/verification | READ-S21-001; RAW-S21-001; HANDOFF-S21-001 |
| 1.1 | 2026-12-08 | BA bàn giao 02–04; PM cập nhật input A-S21-01…08; đánh dấu **blocked by CONF approval**, chưa giao Architect | `sdlc-ba`; `agent_ba.md` mục 2; PM đối soát |
| 1.2 | 2026-12-08 | **CONF 1.0 Approved Q1–Q12**; PM bổ sung 12 quyết định + 4 ràng buộc cứng, cập nhật output ADR-001/002/003, giao Architect; Q13–Q14 Pending | Người dùng qua `AskUserQuestion` 2026-12-08; PM ghi nhận |
