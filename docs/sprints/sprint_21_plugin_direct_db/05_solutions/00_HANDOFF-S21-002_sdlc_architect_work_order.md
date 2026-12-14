# HANDOFF-S21-002 — Work order bước 05–06 cho `sdlc-architect`

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | HANDOFF-S21-002 / Work order / Sprint 21 — `sprint_21_plugin_direct_db` |
| Trạng thái / phiên bản / cập nhật | **Architect 0.5 delivered — consistency pass M-06/M-07 + S-11…S-22; reviewer re-check requested; Design ready NOT READY** — CONF 1.1 Approved Q1–Q14; `REV-S21-001` 1.1 FAIL / 1.9 / 2026-12-08 |
| Owner / reviewer | `sdlc-pm` / `sdlc-architect` nhận việc; PM đối soát |
| Baseline | `develop` commit `86198b68` + working tree Sprint 21 chưa commit; tài liệu 0.5 |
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
4. **Q13–Q14 đã có quyết định** — Q13 plugin tự backup/restore/health, Core giữ backup proof gate + audit; Q14 E2E + chứng minh bảo mật runtime + một TR canonical. Architect phải cập nhật ADR/DES theo mục 1.3; không tự nới bất biến AGENTS #4.

## 1.3. Quyết định Q13–Q14 và yêu cầu revision (2026-12-08)

Nguồn: người dùng trả lời `AskUserQuestion` phiên chính, điều phối viên relay; PM ghi vào `CONF-S21-001` 1.1.

| Mã | Quyết định | Yêu cầu Architect cập nhật |
| :--- | :--- | :--- |
| Q13 | **Plugin tự lo backup/restore/health** schema/DB của mình; Core chỉ cấp hạ tầng. | ADR-S21-002 + DES-DB/ARCH: contract backup/restore/health (định dạng, vị trí, mã hóa, retention, khôi phục theo tenant); plugin backup bằng role/schema được cấp, **không superuser**; Core **backup proof gate** trước DROP/ALTER schema hoặc gỡ plugin (tenant scope, checksum, thời điểm; thiếu → fail-closed); Core audit metadata, không sở hữu nội dung backup; residual risk + phát hiện/cảnh báo/trách nhiệm hỗ trợ. |
| Q14 | **E2E + chứng minh bảo mật runtime**; QA trên PostgreSQL/Redis thật + script cross-tenant/plugin, DDL denial, không leak credential; một `TR-S21-001` canonical có ảnh. | SOL/DES bổ sung acceptance evidence/verification matrix; QA plan tương lai phải map AC-S21-17; không thay thế reviewer độc lập hiện tại. |

**Giữ nguyên baseline kỹ thuật 0.2** (không thiết kế lại mô hình direct DB); chỉ bổ sung Q13/Q14 và cập nhật version lên 0.3. Không sửa rule/AGENTS; không code/item.

## 1.4. Reviewer `REV-S21-001` FAIL — yêu cầu remediation 0.4 (2026-12-08)

Reviewer độc lập đã chạy PostgreSQL 16.16 thật và ghi `REV-S21-001` 1.0 **FAIL**. Architect phải sửa các Must-fix sau trong `SOL/ADR/DES` 0.4, cập nhật SQL/test tương ứng:

| Mã | Must-fix | Yêu cầu cụ thể |
| :--- | :--- | :--- |
| M-01 | `log_statement='ddl,mod'` invalid | Chọn `none|ddl|mod|all` hợp lệ; nếu cần cả DDL+mod dùng `pgaudit` hoặc `all` + redaction/retention; sửa DES-DB §5.3/§14, ADR-002 §2.10. |
| M-02 | `openerp_control` không set được GUC SUSET | Tách bước DBA/superuser set `log_statement`/`log_parameter_max_length`/`log_min_duration_statement`; control chỉ set tham số user-settable; ghi rõ runbook/fail-closed. |
| M-03 | `search_path` quoted thành một schema name | Bỏ quote bao quanh danh sách; test unqualified SELECT/INSERT; áp dụng `pdb_*`, `pbk_*`, `prs_*`. |
| M-04 | Thiếu sequence grant `plugin_db_audit` | Bổ sung `GRANT USAGE, SELECT ON SEQUENCE` cho `openerp_app`/`openerp_migrator`; test audit append-only. |
| M-05 | `openerp_migrator` NOLOGIN nhưng §7.5 yêu cầu connection | Định nghĩa login provisioner riêng (member `openerp_migrator` `SET TRUE`, audit) hoặc ghi rõ DBA/superuser chạy; bỏ câu “connection `openerp_migrator`” nếu giữ NOLOGIN. |

**Should-fix cần rà:** S-01 preflight/bootstrap ordering; S-02 `USAGE public`/`TEMP`; S-03 PgBouncer session/direct; S-04 Q13/Q14 0.3 review; S-05 `openerp_app`→`openerp_control`; S-06 `openerp_migrator`→`openerp_meta`; S-07 log PII; S-08 Q13 role backup/restore; S-09 DEDICATED DB; S-10 platform policy.

**Q13/Q14 0.3 chưa được reviewer test:** Architect phải giữ nội dung Q13/Q14 0.3, bổ sung test/verification matrix cho backup proof gate, `pbk_*`/`prs_*`/`<schema>_owner`, health; reviewer sẽ re-check 0.4.

**Giữ baseline kỹ thuật 0.3**, chỉ sửa lỗi và tăng version lên **0.4**. Không sửa rule/AGENTS; không code/item; không tuyên bố Design ready.

## 1.5. Reviewer `REV-S21-001` 1.1 FAIL — yêu cầu remediation 0.5 (2026-12-08)

Reviewer độc lập đã re-check 0.4 trên PostgreSQL 16.16 thật (`s21_review_r2`, role `s21r2_*`; không dùng `openerp_dev`). M-01…M-05 **Fixed**; còn **02 Must-fix High** và Should-fix S-11…S-22. Architect phải sửa trong `SOL/ADR/DES` 0.5, cập nhật SQL/test/runbook tương ứng:

| Mã | Must-fix | Yêu cầu cụ thể |
| :--- | :--- | :--- |
| M-06 | Restore drill command trong DES-DB §11.3 fail `permission denied for database` khi `prs_*` tạo lại schema; trái least privilege và câu “không drop schema”. | Sửa contract/runbook: drill DB + schema pre-provisioned (hoặc Core tạo bằng owner) và `prs_*` chỉ DDL trong schema target; dùng `pg_restore --role=<schema>_owner --no-owner --no-privileges --schema=<schema> -j 1` **không** `--clean` (hoặc lệnh đã test tương đương), test drill thành công 4 row, object owner `<schema>_owner`, production fingerprint không đổi, drill DB drop. Cập nhật DES-DB §5.6/§11.3, ADR-002 §2.11.2, runbook/AC-S21-14. |
| M-07 | `op_assert_backup_proof` không xác minh artifact/checksum/key; row giả `status=VERIFIED` với checksum 64 hex, `verified_at`/`verification_method` nhưng key/location/artifact không tồn tại vẫn được gate trả `backup_id` và cho phép `DROP SCHEMA`; `_CHECKSUM_MISMATCH` không thể xảy ra. | Gate phải xác minh artifact tồn tại/checksum/key tại thời điểm DDL (qua Core verifier/storage hoặc bảng trạng thái artifact có TTL do verifier cập nhật), hoặc thay đổi contract + xin chấp nhận residual rõ ràng; thêm test âm fake checksum/key/location. Cập nhật DES-DB §4.4/§11.4, ADR-002 §2.11.3, API backup verify. |

**Should-fix cần rà (S-11…S-22):**
- S-11 PgBouncer `pdb_*` Blocked: direct endpoint mặc định; nếu dùng PgBouncer phải session pooling + `auth_query`, test `session_user`/GUC/`CONNECTION LIMIT` trong TP/TR.
- S-12 API runtime Not Run: giữ contract static; QA bước 08 test issue/revoke/rotate/no-store/error envelope.
- S-13 `VALID UNTIL` chỉ chặn scram, local socket `trust` bypass; deployment guide bắt buộc scram/mTLS + terminate/drop role.
- S-14 DEDICATED DB/replica/Kafka/9-plugin/in-process Not Run; đưa vào TP/TR.
- S-15 `openerp_provisioner` default `search_path` còn `"$user", public`; đặt tối thiểu hoặc ghi rõ.
- S-16 version/index drift: READ 0.8, HANDOFF 1.7, DES-DB hash đổi giữa review; PM/Architect cập nhật history/version; reviewer không PASS dựa trên bản đã đổi.
- S-17 audit `MIGRATION_ROLE_USED` phải ghi bằng `openerp_migrator`/`openerp_app`, không phải `<schema>_owner`; ghi rõ điểm ghi.
- S-18 `plugin_db_backup.retention_until` chưa có CHECK `>= taken_at + retention_days`; enforce ở application/Core + test.
- S-19 `pgaudit` optional; log literal/PII residual; QA scan/retention/redaction.
- S-20 platform `USING(true)` audit application layer; API Not Run; test/metric `PLATFORM_ACCESS`.
- S-21 `pg_dump --exclude-table='api_*_v'` cần QA xác nhận pattern/tool version.
- S-22 body 1.0 có dev credential baseline lịch sử; không đưa secret thật vào docs, ghi rõ là historical/không dùng.

**Q13/Q14:** Q14 vẫn là chuẩn bước 08, chưa có TR; PgBouncer/API/DEDICATED/replica/Kafka/9-plugin Not Run, không tuyên bố PASS.

**Giữ baseline kỹ thuật 0.4**, chỉ sửa lỗi và tăng version lên **0.5**; ghi history cho các thay đổi sau 0.4 (DES-DB hash đổi giữa review). Không sửa rule/AGENTS; không code/item; không tuyên bố Design ready.

## 1.6. Architect 0.5 delivered — reviewer re-check requested (2026-12-08)

Architect đã bàn giao **SOL/ADR-001/ADR-002/ADR-003/DES-ARCH/DES-DB/DES-API 0.5** (DES-UI 0.5 N/A), tự ghi `Self-reviewed`, chưa `Approved`/`Design ready`. Nội dung chính:

1. **M-06:** restore/drill chỉ trên DB/schema **pre-provisioned**; `prs_*` không `CREATE DATABASE`/`CREATE SCHEMA`; drill `pg_restore --role=<schema>_owner --schema=<schema>` **không** `--clean`; production `--role=<schema>_owner --clean --if-exists` **kèm** `--schema`; object owner `<schema>_owner`; preflight owner/CONNECT fail-closed. Bản 0.6/0.7 là nguồn hiện hành; mục này chỉ giữ lịch sử work order.
2. **M-07:** `openerp_verifier` kiểm HEAD artifact/manifest/size/checksum/key rồi phát attestation token 256-bit (one-time, TTL 60–900s, đúng scope/operation); gate `op_assert_backup_proof(tenant, plugin, schema, operation, token)` bắt buộc token; metadata `VERIFIED` giả không qua gate; test âm fake checksum/key/location.
3. **S-11…S-22:** disposition tại SOL §12.1.4, DES-DB §13.1/§17, ADR-002 §2.5/§2.6/§2.9–§2.11/§6, ADR-003 §2.1/§6, DES-ARCH §5.2/§6.4/§9.2/§11–§15, DES-API §10–§12/§18; PgBouncer/API runtime vẫn `Blocked`/`Not Run`, không tuyên bố PASS.

**Trạng thái gate:** Design ready vẫn **NOT READY**. PM đã giao reviewer kỹ thuật độc lập (không phải Architect/PM) re-check 0.5 trên PostgreSQL 16.16 thật; chỉ khi reviewer **PASS** và PM kiểm gate mới tuyên bố Design ready. Work order reviewer: `09_review/00_HANDOFF-S21-003_independent_reviewer_0_5.md`.

## 2. Input và baseline

| Input | Yêu cầu |
| :--- | :--- |
| `RAW-S21-001` 0.2 | Nguyên văn + Q1–Q14 + giả định A-S21-01…08 |
| `ANL-S21-001` | Problem statement, luồng hiện tại, stories/BR, phân loại dữ liệu, risk, AC nháp |
| `BENCH-S21-001` | Nguồn thật; không bịa |
| `CONF-S21-001` 1.1 | **Approved Q1–Q14**; AC-S21-01…17; Q13 residual risk đã chấp nhận; Q14 là chuẩn bước 08 |
| `REV-S21-001` 1.0 | **FAIL** — 5 Must-fix M-01…M-05 + Should-fix S-01…S-10; evidence `09_review/evidence/**` |
| `REV-S21-001` 1.1 | **FAIL** — M-01…M-05 Fixed; **M-06/M-07** + Should-fix S-11…S-22; evidence `09_review/evidence_rev_1_1/**` |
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

> **Trạng thái giao việc:** `CONF-S21-001` 1.1 đã **Approved Q1–Q14** (nguồn: người dùng, `AskUserQuestion`, 2026-12-08), nên work order này **có hiệu lực**. Baseline kỹ thuật 0.2 đã PM đối soát đạt; revision này chỉ bổ sung Q13/Q14 và tăng version lên 0.3. Reviewer độc lập sẽ chạy sau khi Architect bàn giao 0.3.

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
- Q13: plugin tự backup/restore/health; Core cấp hạ tầng + backup proof gate/audit; contract backup (định dạng, vị trí, mã hóa, retention, restore tenant); residual risk.
- Pool/quota/timeout, connection lifecycle, fail-closed, health và audit.

### 4.4. `ADR-S21-003` — Migration, rollout dual-mode và sửa rule

- Q5: Core sở hữu schema/role/migration history; plugin cung cấp migration + checksum; Entity Registry bắt buộc; một writer; backup/rollback theo Q13 (plugin tự backup + Core proof gate).
- Q6: runtime SQL/ORM tự do nhưng không DDL; DDL chỉ qua migration Core quản.
- Q11: chuyển từng plugin, dual-mode có cờ, so sánh kết quả, rollback.
- Q7/Q8: bỏ `PluginDataServiceGrpc` và Internal Write Proxy; giữ Kafka cho event/outbox; không ghi chéo trực tiếp.
- **Đề xuất chính xác nội dung thay thế/sửa đổi** AGENTS.md điều cấm #24 và `agent_architect.md` mục 2.7, kèm lý do, phạm vi ngoại lệ, điều kiện hiệu lực và rollback.
- Ghi rõ: ADR chỉ có hiệu lực sau khi người dùng duyệt; Architect **không tự sửa** rule.

### 4.5. DES bước 06 (điều kiện)

- `DES-ARCH-S21-001`: luồng runtime, pool/connection per tenant, context propagation, failure isolation, circuit breaker, health (plugin-owned + Core aggregate), observability, rollback.
- `DES-DB-S21-001`: role/schema/database, RLS policy, search_path, migration/history/checksum, **backup/restore/health contract Q13 + backup proof gate**, credential rotation.
- `DES-API-S21-001`: contract cấp connection/secret cho plugin (nếu có), cấu hình SDK, mã lỗi `UPPER_SNAKE_CASE`, 4 khuôn mẫu API; không hardcode secret.
- `DES-UI-S21-001`: chỉ tạo nếu có màn hình cấu hình connection/health; nếu không, ghi N/A có lý do.
- Bổ sung **verification/acceptance matrix Q14** (E2E PostgreSQL/Redis thật, cross-tenant/plugin, DDL denial, credential leak, một TR canonical) vào SOL/DES; không thay thế reviewer hiện tại.
- Mọi DES ghi rõ **giả định**; Q13/Q14 đã chốt, không còn pending.

## 5. Ràng buộc kiến trúc bắt buộc

1. Giữ `tenant_id`/RLS; không có phương án bỏ cô lập tenant.
2. Không tin tenant ID client; tenant context lấy từ token/filter đã xác thực.
3. Không đưa nghiệp vụ vào Core; plugin vẫn là module/bundle độc lập.
4. Entity plugin vẫn đăng ký Entity Registry; migration/backup an toàn; **Q13 backup proof gate** trước DROP/ALTER/gỡ plugin; thiếu bằng chứng → fail-closed.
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
| Truy vết Q1–Q14 | Mỗi Q có quyết định và thiết kế tương ứng; Q13/Q14 có backup contract/acceptance evidence |
| Truy vết AC nháp | Mỗi AC-S21-01…17 có DES/item dự kiến hoặc lý do chưa |
| Tenant isolation | Có phân tích fail-closed và test dự kiến cross-tenant |
| Threat model | Có ít nhất 6 nhóm rủi ro + biện pháp |
| Migration path | 9 plugin có thứ tự/dual-mode/rollback; Q13 backup proof gate |
| Rule amendment | Có text đề xuất cho AGENTS #24 + architect §2.7, không tự áp dụng |
| Reviewer `REV-S21-001` | M-01…M-05 đóng; **M-06/M-07** đóng; Q13/Q14/S-11…S-22 được rà/test; reviewer re-check PASS |
| Link/ID | `check-docs` exit 0 |
| Trạng thái | SOL/ADR `Proposed`, DES `Draft`, Self-reviewed; Design ready Pending reviewer re-check |

## 8. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-08 | PM tạo work order bước 05–06; input/write scope/output/constraints/verification | READ-S21-001; RAW-S21-001; HANDOFF-S21-001 |
| 1.1 | 2026-12-08 | BA bàn giao 02–04; PM cập nhật input A-S21-01…08; đánh dấu **blocked by CONF approval**, chưa giao Architect | `sdlc-ba`; `agent_ba.md` mục 2; PM đối soát |
| 1.2 | 2026-12-08 | **CONF 1.0 Approved Q1–Q12**; PM bổ sung 12 quyết định + 4 ràng buộc cứng, cập nhật output ADR-001/002/003, giao Architect; Q13–Q14 Pending | Người dùng qua `AskUserQuestion` 2026-12-08; PM ghi nhận |
| 1.3 | 2026-12-08 | Architect bàn giao SOL/ADR/DES 0.1 Draft/Proposed; PM đối soát ghi 4 Must-fix + 4 Should-fix tại READ-S21-001 §10.3; Design ready **NOT READY**, cần revision | `sdlc-architect` bàn giao; PM đối soát tài liệu/baseline; chưa có reviewer độc lập |
| 1.4 | 2026-12-08 | Architect cập nhật **0.2**; PM đối soát lại **ĐẠT 0 Must-fix/0 Should-fix mở** (READ §10.4); Design ready **Pending reviewer độc lập + Q13/Q14** | `sdlc-architect` 0.2; PM đối soát; chưa có reviewer độc lập |
| 1.5 | 2026-12-08 | **CONF 1.1 Approved Q1–Q14**: bổ sung Q13 (plugin tự backup/restore/health + Core backup proof gate/audit + residual risk) và Q14 (E2E + security runtime + một TR canonical); yêu cầu Architect cập nhật ADR/DES lên 0.3, giữ baseline 0.2; reviewer độc lập sẽ chạy sau 0.3 | Người dùng qua `AskUserQuestion` 2026-12-08; điều phối viên relay; PM ghi nhận |
| 1.6 | 2026-12-08 | Reviewer `REV-S21-001` 1.0 **FAIL**; yêu cầu Architect 0.4 sửa M-01…M-05 + rà Q13/Q14/S-01…S-03/S-08; baseline 0.3; sau đó reviewer re-check 0.4 | Reviewer `sdlc-qa` độc lập; PM đối soát; `check-docs` exit 0 |
| 1.7 | 2026-12-08 | Architect bàn giao **0.4** SOL/ADR/DES (M-01…M-05 + Q13/Q14/S-01…S-10); PM ghi nhận, giao reviewer độc lập re-check 0.4; **Design ready vẫn Pending**, không tạo item/code | `sdlc-architect` bàn giao; PM đối soát; reviewer đang chạy |
| 1.8 | 2026-12-08 | Reviewer `REV-S21-001` 1.1 **FAIL**: M-01…M-05 Fixed; **M-06/M-07** High + S-11…S-22; PM giao Architect **0.5** sửa DES-DB/ADR-002/runbook/test, baseline 0.4; Design ready NOT READY; không item/code | Reviewer độc lập; PM đối soát; `check-docs` exit 0 |
| 1.9 | 2026-12-08 | Architect bàn giao **0.5** cho toàn bộ SOL/ADR-001…003/DES-ARCH/DB/API/UI: M-06 restore drill pre-provisioned + `--schema`, M-07 verifier attestation/token + gate 5 tham số, rà S-11…S-22; PM đối soát sơ bộ, giao reviewer độc lập re-check; Design ready vẫn NOT READY; không item/code | `sdlc-architect`; PM đối soát; `check-docs` exit 0 (51 file/1825 link/0 lỗi) |
