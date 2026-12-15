# Xác Nhận Phạm Vi và Tiêu Chí Nghiệm Thu — Sprint 21: Plugin tự kết nối CSDL

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | CONF-S21-001 / Confirmation / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Trạng thái / phiên bản / cập nhật | **Reopened — pending re-approval of reversed scope** (chỉ thị người dùng 2026-12-14 đảo ngược Q6/Q7 và rule amendment); các quyết định không bị đảo ngược giữ nguyên nguồn Approved 2026-12-08/09/12 / 1.4 / 2026-12-14 |
| Owner / reviewer | `sdlc-ba` / Người dùng quyết định scope/AC (chính chỉ thị 2026-12-14 là nguồn quyết định phần đảo ngược); `sdlc-pm` đối soát nguồn |
| Nguồn quyết định | **Chỉ thị của người dùng ngày 2026-12-14** (nguyên văn tại [RAW-S21-002](../01_raw_notes/03_RAW-S21-002_reopen_directive_2026_12_14.md) mục 1) đảo ngược Q6/Q7 + rule amendment #24/§2.7. Các quyết định còn lại: người dùng trả lời **Q1–Q14** qua `AskUserQuestion` phiên chính ngày **2026-12-08**, residual atomicity TASK-621 ngày **2026-12-09**, **A1–A3** ngày **2026-12-12** (điều phối viên chuyển tiếp cho PM/BA). **PM/BA ghi nhận chỉ thị của người dùng, không tự ký thay khách hàng.** |
| Đầu vào | [RAW-S21-002](../01_raw_notes/03_RAW-S21-002_reopen_directive_2026_12_14.md) 0.1; [ANL-S21-002](../02_analysis/02_ANL-S21-002_reopen_scope_analysis.md) 0.1; [BENCH-S21-002](../03_benchmarks/02_BENCH-S21-002_entity_repository_scale_benchmarks.md) 0.1; [RAW-S21-001](../01_raw_notes/01_RAW-S21-001_plugin_direct_db_access_requirements.md) 0.2; [ANL-S21-001](../02_analysis/01_ANL-S21-001_plugin_direct_db_analysis.md) 0.1; [BENCH-S21-001](../03_benchmarks/01_BENCH-S21-001_plugin_direct_db_benchmarks.md) 0.1; [DES-ARCH-S21-001](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) 0.11 (§16.10 #10, §16.11); [DES-DB-S21-001](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) 0.11 (§7.7); baseline `develop` commit `8281238e` + working tree Sprint 20 chưa commit |
| Đọc trước / đọc tiếp | [READ-S21-001](../00_READING_GUIDE.md) · **đọc block "Reopen amendment 2026-12-14" bên dưới trước các mục 1–11** / [ANL-S21-002](../02_analysis/02_ANL-S21-002_reopen_scope_analysis.md) · `SOL-S21-001`, `ADR-S21-001…003`, `DES` (Architect cập nhật theo phần bị đảo ngược) |

> [!IMPORTANT]
> **Reopen amendment 2026-12-14 — đọc trước toàn tài liệu.**
>
> **Nguồn / nguyên văn chỉ thị của người dùng** (phiên chính 2026-12-14, PM chuyển tiếp; [RAW-S21-002](../01_raw_notes/03_RAW-S21-002_reopen_directive_2026_12_14.md) mục 1):
>
> > "sprint 21 chưa đạt. 1 các plugin gọi data của nhau qua grpc hoặc message broker, xóa hoàn toàn qua rest đi, auto scale nổi không? 2 plugin có quyền trực tiếp vào db rồi bỏ cái kiểu phải khai báo table, field của table bằng string đi, dùng entity, repository của framework cho đảm bảo, hỗ trợ cả trường hợp master (read-write) - slave (read-only) cho database để còn hỗ trợ scale lớn nữa. sửa lại hoàn toàn sprint 21 đi"
>
> **Decode (PM/BA, không phải lời người dùng):** D1 cross-plugin data **chỉ** gRPC hoặc Kafka, xóa hoàn toàn REST gồm `/api/v1/internal/entity-write`, `/api/v1/{pluginId}/internal/entity-write`, `/api/v1/internal/cross-plugin-writes`, legacy resources và REST client plugin→plugin/plugin→Core dùng cho dữ liệu; HTTP điều khiển thuần túy phải liệt kê/tối thiểu; D2 câu hỏi **auto scale có/không** cần bằng chứng + phép thử; D3 bỏ khai báo bảng/cột bằng chuỗi, dùng **Entity + Repository** type-safe; D4 **primary ghi / replica đọc**, read-after-write, fail-closed khi lag/lỗi; D5 **sửa lại toàn bộ Sprint 21**, không hạ AC cũ.
>
> **Quyết định bị đảo ngược / thay thế bởi chỉ thị này:** **Q6** (SQL/ORM tự do → Entity/Repository type-safe); **Q7** (bỏ gRPC/Proxy giữ Kafka → cross-plugin chỉ gRPC/Kafka, ZERO REST); **rule amendment #24 / [agent_architect.md](../../../../.agents/rules/agent_architect.md) §2.7** theo Q6/Q7; **phần S-30 của A3** (`/api/v1/internal/entity-write` xung đột trực tiếp với zero-REST).
>
> **Quyết định giữ nguyên** (trừ khi bị chỉ thị này hoặc xác nhận sau thay thế): **Q1–Q5, Q8–Q14, A1, A2** (A2 còn tùy câu hỏi O-R21-01), **phần còn lại của A3**, và **AC-S21-01…07, 09, 11, 12, 14…17** (không hạ cấp). AC bị đổi: **08, 10, 13**; AC mới: **18, 19, 20**.
>
> **Nguồn và trạng thái:** chính chỉ thị của người dùng là nguồn quyết định phần đảo ngược. **PM/BA ghi nhận chỉ thị của người dùng, không tự ký thay khách hàng.** Gate chuyển sang **Reopened — pending re-approval of reversed scope**; không tuyên bố `Approved` cho scope mới khi chưa có xác nhận lại. Mâu thuẫn giữa block này và các mục 1–11: block này điều chỉnh phần bị đảo ngược, phần còn lại giữ nguyên.

> [!IMPORTANT]
> **Scope approval đã có nguồn cho Q1–Q14** (người dùng, `AskUserQuestion` phiên chính, 2026-12-08). Các quyết định được ghi nguyên văn tại mục 4 và dùng làm ràng buộc cho Architect/Reviewer.
>
> **Q13 = Plugin tự lo backup/restore/health** schema/DB của mình; Core chỉ cấp hạ tầng và giữ **backup proof gate** trước DROP/ALTER schema hoặc gỡ plugin. **Q13 có residual risk đã được chấp nhận**: plugin backup sai có thể mất dữ liệu tenant; Core/PM phải có audit, health, cảnh báo và trách nhiệm hỗ trợ.
>
> **Q14 = E2E + chứng minh bảo mật runtime**: QA chạy luồng E2E trên PostgreSQL/Redis thật + script chứng minh cô lập chéo tenant/plugin (đọc trái phép bị chặn, DDL bị từ chối, không leak credential) + **một TR canonical** có ảnh nghiệm thu. Q14 là chuẩn nghiệm thu bước 08, chưa phải bằng chứng hiện tại.
>
> **Bất biến không đổi:** "đọc cả bảng Core" theo Q1 **chỉ** được đọc dữ liệu Core trong **tenant đã xác thực**, read-only, qua role/view/RLS do Core cấp; cấm đọc dữ liệu tenant khác và cấm đọc bảng platform-admin. Mọi AC/thiết kế phải chứng minh fail-closed.
>
> **Ghi chú nguồn:** PM/BA ghi nhận câu trả lời theo bản relay của điều phối viên phiên chính từ `AskUserQuestion`; không tự tạo câu trả lời và không ký thay khách hàng. Nếu cần kiểm toán, đối chiếu transcript `AskUserQuestion` các ngày 2026-12-08, 2026-12-09 và 2026-12-12.
>
> **Bổ sung quyết định A1–A3 (2026-12-12, `AskUserQuestion` phiên chính):** (1) **A1 (M-12 late-success):** chọn **Phương án B** tại [DES-ARCH-S21-001 §16.11](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) (`ack-timeout` 1800s > ~1055s + ops replay có kiểm soát + chấp nhận residual hẹp, không mở `LATE_APPLIED`, không tự `FAILED -> OK`); (2) **A2 (TASK-627 PII contract view):** duyệt mở `api_employee_profile_v` và bổ sung `api_form_response_v` theo allowlist chặt chẽ để 9/9 plugin chạy `DIRECT`, bắt buộc `api_*_v` của `openerp_meta` (`security_barrier=true`), tenant isolation theo `session_user`, có audit, không bảng gốc/platform; (3) **A3 (Phạm vi 100%):** làm đầy đủ 100% AC Sprint 21 gồm endpoint legacy **S-30** trên target cho `T21-08` rollback `PROXY` (vẫn retire sau P4) và bật/kiểm chứng đầy đủ `PgBouncer`, `MinIO`, `Vault`, `postgres-replica`, `Prometheus`, plugin-side health/backup/restore client, `PLATFORM_ACCESS`/Core-read audit log sink, E2E 3 container thật (`T21-11`).

## 1. Mục tiêu và nguyên tắc xác nhận

1. Chuyển yêu cầu "plugin nhận connection info và tự kết nối/xử lý trực tiếp với CSDL, bỏ giao thức trung gian" thành scope/AC có thể thiết kế và kiểm chứng.
2. Giữ nguyên các bất biến nền tảng: multi-tenant, `tenant_id`, RLS, quyền tối thiểu, audit, TLS/JWT/AES, migration/backup an toàn, không H2/mock DB.
3. Làm rõ **xung đột quy định** với [AGENTS.md](../../../../AGENTS.md) điều cấm #24 và [agent_architect.md](../../../../.agents/rules/agent_architect.md) mục 2.7. Người dùng đã chọn thay đổi kiến trúc tại Q1/Q7; Architect phải có ADR sửa/thay thế rule, PM chỉ cập nhật AGENTS.md/rules sau khi nội dung ADR được duyệt.
4. Không tạo item `FEAT/TASK/REFACTOR/BUG` và không code trước khi có CONF + DES. Q1–Q14 đã chốt; Q14 là chuẩn nghiệm thu bước 08, chưa phải bằng chứng hiện tại. Design ready/QA/DoD vẫn Pending.
5. BA/PM chỉ ghi nhận câu trả lời và nguồn; không ký thay khách hàng.

## 2. Phạm vi

> **Amendment 2026-12-14:** các dòng G1/G4/G5 và mục 2.3 dưới đây là phạm vi CONF 1.3; phần **Q6/Q7 và rule amendment** đã bị đảo ngược bởi block ở đầu tài liệu. Khi đọc, thay "SQL/ORM tự do" bằng Entity/Repository type-safe và "bỏ gRPC/Proxy giữ Kafka" bằng cross-plugin chỉ gRPC/Kafka, ZERO REST. Phạm vi C1–C5 cập nhật tại [ANL-S21-002](../02_analysis/02_ANL-S21-002_reopen_scope_analysis.md) mục 2. Không hạ cấp các dòng còn lại.

### 2.1. Trong phạm vi (đã chốt cho Q1–Q14)

| Nhóm | Hạng mục | Nội dung | Câu hỏi liên quan |
| :--- | :--- | :--- | :--- |
| G1. Mô hình kết nối | Connection contract và runtime | Plugin nhận connection info/secret reference theo `(tenant, plugin)`; tự mở pool/kết nối PostgreSQL; dùng SQL/ORM tự do trong schema của mình (cấm DDL runtime); chọn đúng tenant theo request; áp dụng cho `SAAS` container và `SINGLE_COMPANY` in-process. | Q1–Q3, Q6, Q12 |
| G2. Cô lập và bảo mật | Schema/role/RLS, Core-table read, credential, audit | Giữ schema-per-(Tenant, Plugin); role least privilege; không owner/`BYPASSRLS`/`SUPERUSER`; fail-closed khi thiếu tenant; **ma trận đọc bảng Core trong cùng tenant, read-only**; **contract view PII allowlist chặt chẽ qua `api_*_v` (`openerp_meta`, `security_barrier=true`) cho `document-template`** (A2); cấp/xoay/thu hồi credential; audit (`PLATFORM_ACCESS` app-layer + Core-read log sink); quota/timeout; chống leak. | Q1–Q4, Q10, A2, A3 |
| G3. Schema và migration | Ownership, history, checksum, backup/rollback | Core tạo/drop schema, role, migration history; plugin đóng gói migration + checksum; DDL chỉ qua migration do Core quản; Entity Registry vẫn bắt buộc; **plugin tự backup/restore/health schema/DB của mình (MinIO S3 + plugin-side client), Core giữ backup proof gate** trước DROP/ALTER/gỡ plugin. | Q5–Q6, Q13, A3 |
| G4. Giao thức và tương thích | Bỏ gRPC/Proxy, giữ Kafka, 9 plugin | Direct DB cho đọc/ghi dữ liệu của 9/9 plugin; **bỏ `PluginDataServiceGrpc` và Core Internal Write Proxy**; giữ Kafka cho event async/outbox/đồng bộ (M-12 Phương án B, không `LATE_APPLIED`); dual-mode có cờ theo từng plugin trong giai đoạn chuyển đổi; triển khai endpoint legacy **S-30** trên target để test `T21-08` rollback `PROXY` tạm thời (retire sau P4); E2E 3 container thật (`T21-11`); regression `SAAS`/`SINGLE_COMPANY`. | Q7–Q8, Q11–Q12, A1, A3 |
| G5. Vận hành và kiểm chứng | Read-replica, audit/quota, docs, rule | Ghi primary, đọc `postgres-replica` có kiểm soát + read-after-write; `PgBouncer` (session pooling + `auth_query`), `MinIO`, `Vault`, `Prometheus` metric/alert; plugin-side health push; `PLATFORM_ACCESS` app-layer audit + Core-read log sink; failure isolation; log không lộ secret; tài liệu developer/deployment; ADR sửa rule #24/2.7; **QA E2E + chứng minh bảo mật runtime trên PostgreSQL/Redis thật, một TR canonical có ảnh**. | Q9–Q14, A3 |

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
- **Q13 – plugin tự backup/restore/health:** plugin chịu trách nhiệm backup/restore/health schema/DB của mình; Core cấp hạ tầng, giữ **backup proof gate** trước DROP/ALTER schema hoặc gỡ plugin và audit các lần backup/restore. Không có bằng chứng backup hợp lệ (tenant scope, checksum, thời điểm) → fail-closed. Residual risk: plugin backup sai có thể mất dữ liệu tenant; phải có audit/health/cảnh báo/trách nhiệm hỗ trợ.
- **Q14 – E2E + chứng minh bảo mật runtime:** QA chạy E2E trên PostgreSQL/Redis thật + script cô lập chéo tenant/plugin (đọc trái phép bị chặn, DDL bị từ chối, không leak credential) + một `TR-S21-001` canonical có ảnh nghiệm thu. Chưa phải bằng chứng hiện tại; áp dụng bước 08.
- **A1 (M-12 late-success — Phương án B):** `ack-timeout` > ngân sách retry/DLQ (`1800s` > `~1055s`) + ops replay có kiểm soát; chấp nhận residual hẹp khi response mất ở lần cuối sau hết retry/DLQ (target có thể có data trong khi form giữ `FAILED`, bắt buộc cảnh báo + ops replay có kiểm soát, không tự đổi `FAILED -> OK`, không mở `LATE_APPLIED`).
- **A2 (TASK-627 PII contract view):** chỉ cấp cột allowlist được duyệt trong thiết kế qua `api_employee_profile_v` (`document-template -> employee.get`) và bổ sung `responder_email` + `entity_write_*` vào `api_form_response_v` (`document-template -> form.response.get`); bắt buộc qua `api_*_v` do `openerp_meta` sở hữu (`security_barrier=true`), lọc `op_plugin_tenant()` / tenant isolation theo `session_user`, có audit, cấm `SELECT *`, cấm mở bảng gốc hoặc bảng platform.
- **A3 (Phạm vi 100%):** không cắt giảm AC/hạ tầng; target plugin triển khai endpoint legacy **S-30** (`/api/v1/internal/entity-write`) để kiểm chứng `T21-08` rollback `PROXY` tạm thời (vẫn bị retire khi bật `entity-write-proxy-retired=true` sau P4); bật và kiểm chứng đầy đủ `PgBouncer`, `MinIO`, `Vault`, `postgres-replica`, `Prometheus` metric/alert, plugin-side health push & backup/restore client, `PLATFORM_ACCESS` app-layer audit & Core-read log sink, và E2E 3 container thật (`T21-11`).

## 3. Tiêu chí nghiệm thu (AC-S21-01…20)

**Quy ước:** AC dưới đây được chốt theo **Q1–Q14**, với **amendment 2026-12-14** điều chỉnh AC-S21-08/10/13 và bổ sung AC-S21-18/19/20 (nguồn: chỉ thị người dùng, [RAW-S21-002](../01_raw_notes/03_RAW-S21-002_reopen_directive_2026_12_14.md)). AC-S21-14 là Q13 (plugin tự backup/restore/health + Core backup proof gate); AC-S21-17 là Q14 (E2E + chứng minh bảo mật runtime + một TR canonical). Q13 có residual risk đã được người dùng chấp nhận; AC-S21-15/16 vẫn áp dụng theo chuẩn hiện hành. Cột Desktop/Mobile ghi N/A kèm lý do nếu không có UI. **Không AC nào bị hạ cấp:** phần bị thay thế là cơ chế bị đảo ngược, có nguồn 2026-12-14; mọi ràng buộc cũ còn lại giữ nguyên hoặc siết thêm.

| AC | Tiêu chí nghiệm thu | Truy vết | Desktop/Mobile |
| :--- | :--- | :--- | :--- |
| AC-S21-01 | Plugin nhận connection info/secret reference đúng `(tenant, plugin)`; Core cấp động qua secret manager/bí mật đọc một lần; không hardcode; secret không xuất hiện trong log/image/docs/manifest; contract có version, lỗi chuẩn hóa và timeout. | US-S21-01; BR-S21-06; Q3/Q4 | N/A (backend) |
| AC-S21-02 | Trên PostgreSQL thật, role tenant A/plugin X không đọc, ghi, sửa, xóa được dữ liệu tenant B (cả schema plugin và bảng Core); thiếu tenant context fail-closed; test connection reuse và PgBouncer nếu dùng. | US-S21-02; BR-S21-01/02; Q1/Q2 | N/A |
| AC-S21-03 | Role plugin không sở hữu bảng, không `SUPERUSER`/`BYPASSRLS`/`CREATEDB`/`CREATEROLE`; không có quyền trên `public`, schema Core platform, schema tenant khác hoặc schema plugin khác; truy cập trái phép trả `permission denied`/mã lỗi xác định. | US-S21-02/03; BR-S21-05/09; Q2/Q10 | N/A |
| AC-S21-04 | **Đọc bảng Core (Q1) & Contract view PII (A2):** chỉ bảng/cột trong ma trận được Core duyệt, cùng tenant đã xác thực, read-only qua view/role/RLS; cấm bảng platform-admin/toàn cục; cấm tenant khác; mọi truy cập trái phép fail-closed và audit. Các luồng đọc chéo (`attendance -> employee/organization`, `document-template -> employee/form/workflow/organization`, `form -> catalog`) dùng contract view `api_*_v` do `openerp_meta` sở hữu (`security_barrier=true`), tenant isolation theo `session_user`/`op_plugin_tenant()`, không cấp bảng gốc, không `SELECT *`; riêng PII cho `document-template` mở theo allowlist chặt chẽ (`api_employee_profile_v` cho `employee.get`; `api_form_response_v` bổ sung `responder_email` + `entity_write_*` cho `form.response.get`) kèm audit đầy đủ để 9/9 plugin chạy `DIRECT`. | US-S21-07; BR-S21-04; Q1/Q8; A2 | N/A |
| AC-S21-05 | Credential cấp khi `ACTIVE`, xoay được, thu hồi khi `DISABLED`/`UNINSTALLED`; sau thu hồi kết nối mới thất bại; không còn secret trong file/log; rotation có audit. | US-S21-04; BR-S21-06/07; Q4/Q11 | N/A |
| AC-S21-06 | Core tạo/drop schema, role, migration history; plugin đóng gói migration + checksum; một writer duy nhất; chạy trùng/checksum sai fail-closed; upgrade/rollback có backup do plugin cung cấp và test restore; Core kiểm backup proof trước thao tác phá hủy. | US-S21-05/06; BR-S21-08/10; Q5/Q13 | N/A |
| AC-S21-07 | Runtime plugin **không có quyền DDL**; DDL chỉ qua migration do Core quản; `DROP`/`ALTER` trên `public`/schema Core/schema tenant khác bị từ chối; destructive migration cần backup proof/approval. | US-S21-05; BR-S21-09/10; Q5/Q6/Q13 | N/A |
| AC-S21-08 | **Viết lại theo chỉ thị 2026-12-14 (đảo Q6 cũ):** plugin truy cập dữ liệu qua **Entity + Repository của framework** (Panache/JPA), type-safe; **không** khai báo bảng/cột bằng chuỗi, không dùng SQL builder, `PluginSqlQuery`, query descriptor/`queryPage` string-based hay map key dạng `ResponseKey` cho data access; bằng chứng tại AC-S21-19. **Giữ nguyên, không hạ:** mọi query tham số hóa/allowlist identifier, test injection không đọc/ghi được ngoài phạm vi, cấm nối chuỗi SQL từ input; entity vẫn đăng ký Entity Registry. | US-S21-01/11; BR-S21-05/19; Q6 mới; RAW-S21-002 D3 | N/A |
| AC-S21-09 | Connection quota/timeout/row limit theo plugin/tenant; một plugin chạy query nặng hoặc mở nhiều connection không làm cạn pool của Core/plugin khác; có metric/alert. | US-S21-08; BR-S21-11; Q9/Q10 | N/A |
| AC-S21-10 | **Siết theo chỉ thị 2026-12-14 (D4):** ghi luôn đi **primary (read-write)**, đọc đi **replica (read-only)**; read-after-write đọc primary trong cửa sổ đồng bộ được cấu hình; **fail-closed** khi replica lag vượt ngưỡng hoặc replica lỗi (không âm thầm trả dữ liệu cũ); replica lỗi không làm mất ghi; có metric/alert và chính sách được test trên PostgreSQL thật. Giữ nguyên yêu cầu Q9 cũ. | US-S21-08/13; BR-S21-14/21; Q9; RAW-S21-002 D4 | N/A |
| AC-S21-11 | Một plugin mất DB/treo không làm Core hoặc plugin khác DOWN; **plugin tự health-check schema/DB của mình**, báo trạng thái cho Core; Core aggregate/health control plane, không sở hữu nội dung health; circuit breaker hoạt động. | US-S21-08; BR-S21-13; Q10/Q13 | N/A |
| AC-S21-12 | Audit ghi DDL, cấp/xoay/thu hồi credential, đọc bảng Core, cross-plugin access, lỗi xác thực; có tenant/plugin/trace; không chứa secret/PII. | US-S21-03; BR-S21-12; Q10/Q14 | N/A |
| AC-S21-13 | **Viết lại theo chỉ thị 2026-12-14 (đảo Q7 cũ):** dữ liệu plugin↔plugin và plugin→Core **chỉ** qua **gRPC hoặc Kafka**; **ZERO REST cho data**, gồm `/api/v1/internal/entity-write`, `/api/v1/{pluginId}/internal/entity-write`, `/api/v1/internal/cross-plugin-writes`, legacy resources và REST client dùng cho dữ liệu — bằng chứng tại AC-S21-18. HTTP điều khiển thuần túy (orchestration, không phải data) nếu còn phải liệt kê riêng, tối thiểu hóa và duyệt riêng. **Giữ nguyên, không hạ:** 9 plugin chuyển đổi từng plugin, feature flag dual-mode so sánh/rollback, Kafka giữ cho event/outbox (A1 M-12 B), regression `SAAS` multi-tenant và `SINGLE_COMPANY` in-process Pass, plugin chưa chuyển đổi vẫn chạy. | US-S21-09/12; BR-S21-20; Q7 mới/Q11/Q12; RAW-S21-002 D1 | N/A trừ khi có UI admin |
| AC-S21-14 | **Backup/restore/health theo Q13:** plugin tự backup/restore/health schema/DB của mình bằng role/schema được cấp (không superuser); Core cấp hạ tầng, giữ **backup proof gate** trước DROP/ALTER schema hoặc gỡ plugin (tenant scope, checksum, thời điểm; thiếu → fail-closed), audit các lần backup/restore; restore drill thành công; runbook có lệnh thật; rollback không mất dữ liệu; residual risk được ghi và có cảnh báo/trách nhiệm hỗ trợ. | US-S21-06; BR-S21-17; Q13 | N/A |
| AC-S21-15 | Tài liệu developer/deployment cập nhật; ADR sửa AGENTS #24 và `agent_architect.md` mục 2.7 được duyệt; `check-docs` Pass, không link gãy. | AGENTS #24; Q13/Q14 docs | N/A |
| AC-S21-16 | Nếu có UI cấu hình/health connection: Desktop ≥1280px và Mobile 390x844; 0 `console.error`; `#id` ổn định; i18n 100%; filter/sort/page đồng bộ URL nếu là màn hình dữ liệu. | AGENTS UI; Q14 | Desktop và Mobile bắt buộc |
| AC-S21-17 | **Bằng chứng nghiệm thu Q14:** QA chạy E2E trên PostgreSQL/Redis thật + script chứng minh cô lập chéo tenant/plugin (đọc trái phép bị chặn, DDL từ role plugin bị từ chối, không leak credential trong log) + **một `TR-S21-001` canonical** có ảnh nghiệm thu; kết quả PASS/FAIL và evidence nằm trong TR. | US-S21-02/03/08; Q14 | N/A |
| AC-S21-18 | **Zero-REST cross-plugin (mới, D1):** số call-site REST dùng cho dữ liệu liên plugin/plugin→Core = **0**, có bằng chứng grep trên toàn source tree (`src/backend`, `plugins`, `src/plugin-gateway`, `src/frontend`) và danh sách endpoint bị xóa đối chiếu từng cái: `/api/v1/internal/entity-write`, `/api/v1/{pluginId}/internal/entity-write`, `/api/v1/internal/cross-plugin-writes`, legacy resources, REST client plugin→plugin/plugin→Core. Mọi HTTP còn lại phải nằm trong danh sách "điều khiển thuần túy" được duyệt riêng (O-R21-03). Không tính `check-docs`/build script vào miễn trừ. | US-S21-12; BR-S21-20; AC-S21-13; RAW-S21-002 D1 | N/A |
| AC-S21-19 | **Entity/Repository conversion (mới, D3):** 100% truy cập dữ liệu của 9 plugin đi qua Entity + Repository định kiểu; số chỗ còn khai báo bảng/cột bằng chuỗi (SQL builder, `PluginSqlQuery`, query descriptor/`queryPage` string-based, `ResponseKey` map cho data access) = **0**; có danh mục entity/repository đã chuyển đổi theo plugin + bằng chứng compile-time: build PASS, compiler kiểm tra entity/field/chữ ký repository, grep string-based = 0, entity đăng ký Entity Registry. Không tuyên bố "mọi query compile-time checked" (HQL động vẫn là chuỗi); với query động dùng named/typed query hoặc Criteria, cấm nối input. Giữ nguyên injection test của AC-S21-08. | US-S21-11; BR-S21-19; AC-S21-08; BENCH-S21-002 B-S21-07 | N/A |
| AC-S21-20 | **Bằng chứng scale-out (mới, D2):** CONF/TR phải trả lời rõ **CÓ / KHÔNG** hệ thống tự scale out được, kèm evidence: service stateless (không tenant context/credential trong singleton/static), pool theo `(tenant, plugin)` có giới hạn và mở lazy, Kafka consumer-group scale-out (partition >= consumer mục tiêu), phép thử tải tăng replica 1→N với số liệu throughput/độ trễ/error rate, 0 cross-tenant leak và 0 REST data call-site trong lúc scale. Nếu "Không" phải nêu điều kiện block + owner; nếu "Có" phải có log/baseline/thời điểm/lệnh và nhúng trong `TR-S21-001`. Ngưỡng pass chờ xác nhận O-R21-05, không tự bịa số liệu. | US-S21-14; BR-S21-22; ANL-S21-002 §6; BENCH-S21-002 B-S21-10 | N/A |

**Ghi chú AC:** AC-S21-02/03/04/05/06/07/08/12 là **bắt buộc tối thiểu** theo Q1–Q7. AC-S21-14 là Q13 (plugin tự backup/restore/health + Core proof gate; residual risk đã chấp nhận). AC-S21-17 là Q14 (E2E + security runtime + một TR canonical). AC-S21-16 chỉ áp dụng nếu phát sinh UI; nếu không, ghi N/A có lý do trong TR.

> **Đối chiếu amendment 2026-12-14 cho các ghi chú lịch sử:** các cụm "Q1–Q7", "bỏ gRPC/Proxy" trong các đoạn residual/TASK-621/A1 bên dưới là **văn bản lịch sử** của CONF 1.3. Theo chỉ thị người dùng 2026-12-14, **Q6/Q7 đã bị đảo ngược**: đọc "SQL/ORM tự do" thành "Entity/Repository type-safe" (AC-S21-08/19) và "bỏ gRPC/Proxy giữ Kafka" thành "cross-plugin chỉ gRPC/Kafka, ZERO REST" (AC-S21-13/18). Phần **M-12 Phương án B (A1)** và residual atomicity TASK-621 **vẫn giữ nguyên** vì vẫn dùng Kafka/outbox; chỉ cơ chế cross-plugin data bị thay. Không hiểu các đoạn lịch sử này là cho phép REST data call-site.

**Bổ sung AC-S21-13 — quyết định residual atomicity TASK-621 (2026-12-09):** Người dùng duyệt qua phiên chính 2026-12-09 (điều phối viên chuyển tiếp; PM ghi nguồn, không tự ký thay) chấp nhận mô hình **`response-first + enqueue idempotent + status/read-repair`** tại DES-ARCH 0.9 §16.10 cho form cross-plugin write. Phần form của AC-S21-13 được đánh giá theo mô hình này, **không tuyên bố atomic tuyệt đối** giữa form response và Core outbox; các yêu cầu còn lại của AC-S21-13 (9 plugin dual-mode, bỏ gRPC/Proxy, Kafka/outbox, regression SaaS/in-process) vẫn giữ nguyên. Residual/điều kiện: enqueue idempotent theo `event_id`/`idempotency_key`, status API/read-repair, target inbox/idempotency, retry/DLQ/timeout; nếu QA phát hiện mất event/không read-repair được thì vẫn Fail, không dùng residual để bỏ qua. Nguồn: quyết định điều phối viên chuyển tiếp 2026-12-09; TASK-621 0.3; DES-ARCH 0.9 §16.10.

**Bổ sung AC-S21-13 — quyết định A1 (M-12 late-success, 2026-12-12):** Người dùng chọn **Phương án B** tại [DES-ARCH-S21-001 §16.11](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) qua `AskUserQuestion` trong phiên chính ngày **2026-12-12** (điều phối viên chuyển tiếp cho PM/BA; không tự ký thay khách hàng):
- Cấu hình `ack-timeout` > ngân sách retry/DLQ (`1800s` > `~1055s`) và triển khai quy trình ops replay có kiểm soát cho các trường hợp ambiguous last-attempt.
- **Chấp nhận residual hẹp:** nếu response mất ở lần cuối cùng sau khi hết retry/DLQ, target có thể đã có data trong khi form giữ `FAILED`; bắt buộc phát sinh cảnh báo và thực hiện ops replay có kiểm soát.
- **Ràng buộc giữ nguyên:** không tự động chuyển `FAILED -> OK`, **không mở `LATE_APPLIED`** (không thêm trạng thái `form.entity.write.late_applied` / `late=true`), giữ nguyên settlement unique và invariant chuyển trạng thái form `PENDING -> OK|FAILED`.

**Bổ sung AC-S21-04 — quyết định A2 (TASK-627 PII contract view allowlist, 2026-12-12):** Người dùng duyệt mở contract view PII theo allowlist chặt chẽ qua `AskUserQuestion` trong phiên chính ngày **2026-12-12** (điều phối viên chuyển tiếp cho PM/BA; không tự ký thay khách hàng) để **9/9 plugin chạy `DIRECT`** (đối chiếu [DES-DB-S21-001 §7.7](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md)):
- `document-template -> employee.get`: đọc qua view `api_employee_profile_v` (chỉ gồm các cột allowlist được duyệt trong thiết kế, không cấp bảng gốc, không `SELECT *`, lọc `op_plugin_tenant()`).
- `document-template -> form.response.get`: đọc qua view `api_form_response_v` bổ sung `responder_email` + `entity_write_*` (`entity_write_status`, `entity_write_error`, `entity_write_event_id`) theo allowlist.
- **Ràng buộc cứng:** chỉ đọc qua `api_*_v` do `openerp_meta` sở hữu (`security_barrier=true`), cô lập tenant theo `session_user` / `op_plugin_tenant()`, có audit truy cập, tuyệt đối không mở bảng gốc và không mở bảng platform.

**Bổ sung Phạm vi 100% — quyết định A3 (2026-12-12):** Người dùng xác nhận qua `AskUserQuestion` trong phiên chính ngày **2026-12-12** (điều phối viên chuyển tiếp cho PM/BA; không tự ký thay khách hàng) thực hiện **đầy đủ 100% các AC cam kết trong Sprint 21**, bao gồm:
- Triển khai endpoint legacy **S-30** (`/api/v1/internal/entity-write`) trên target plugin để phục vụ kiểm chứng `T21-08` rollback `PROXY` tạm thời (đối chiếu [DES-ARCH-S21-001 §16.10 #10](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md)); endpoint này vẫn bị retire khi bật `entity-write-proxy-retired=true` sau P4 theo Q7/`ADR-S21-003`.
- Bật và kiểm chứng đầy đủ profile hạ tầng & runtime: `PgBouncer` (session pooling + `auth_query`), `MinIO` (S3 backup artifact storage), `Vault` (KV/secret store), `postgres-replica` (read-replica routing + read-after-write), `Prometheus` metric/alert (`AC-S21-09`), plugin-side health push & backup/restore client (`AC-S21-11`/`AC-S21-14`), `PLATFORM_ACCESS` app-layer audit & Core-read log sink (`AC-S21-12`), và E2E 3 container thật (`T21-11`).

## 4. Câu hỏi và quyết định của người dùng (Q1–Q14)

Cột "Trả lời" ghi quyết định của người dùng cho **Q1–Q14** (nguồn: `AskUserQuestion` phiên chính, 2026-12-08; điều phối viên ghi lại). Q13/Q14 đã có quyết định; Q13 kèm residual risk và backup proof gate. "Khuyến nghị của BA" chỉ là tham khảo lịch sử, không thay quyết định.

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

### 4.3. Nhóm triển khai/nghiệm thu — Q9–Q14 đã có quyết định

| Mã | Câu hỏi | Phương án | Trade-off | Khuyến nghị của BA (tham khảo) | Trả lời của người dùng |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Q9 | Read-replica cấp thế nào; ghi primary; read-after-write? | A. Chỉ primary. B. Replica cho read, primary cho write. C. Replica tùy chọn theo plugin. | A đơn giản, tải đọc cao; B tăng hiệu năng nhưng lag; C linh hoạt, phức tạp. | B. | **B — Ghi primary, đọc replica có kiểm soát**; read-after-write đọc primary trong cửa sổ đồng bộ; replica lỗi không làm mất ghi. |
| Q10 | Kiểm soát plugin độc hại/lỗi, quota, timeout, audit, leak? | A. Chỉ role least privilege. B. A + quota/timeout/circuit breaker. C. B + audit/redaction/scan. | A chưa đủ; B giảm resource exhaustion; C đầy đủ nhưng vận hành nhiều. | C. | **C — Audit + quota + timeout đầy đủ**: audit DDL/truy vấn nhạy cảm, quota thời gian/kết nối/row, timeout, phát hiện credential leak. |
| Q11 | Rollout từng plugin hay big-bang; dual-mode/rollback? | A. Big-bang. B. Từng plugin + dual-mode. C. Từng tenant. | A nhanh nhưng rủi ro cao; B an toàn, thời gian dài; C phù hợp SaaS nhưng phức tạp. | B. | **B — Từng plugin, dual-mode có cờ**: chuyển lần lượt, feature flag, so sánh kết quả, rollback theo plugin. |
| Q12 | `SINGLE_COMPANY` và `SAAS` dùng cùng cơ chế? | A. Cùng contract, khác transport. B. Hai contract riêng. C. Chỉ làm `SAAS`. | A đồng nhất nhưng cần test hai runtime; B linh hoạt nhưng trùng lặp; C bỏ sót on-prem. | A. | **A — SAAS multi-tenant + in-process**: giữ kiến trúc hiện tại, routing credential theo tenant, không thêm hạ tầng per-tenant. |
| Q13 | Ai sở hữu backup/restore/health của DB plugin? | A. Core/ops. B. Plugin. C. Chia sẻ: Core backup hạ tầng, plugin chịu semantics dữ liệu. | A tập trung, an toàn; B plugin tự chủ nhưng khó chuẩn hóa; C cân bằng, cần contract. | C. | **B — Plugin tự lo**: mỗi plugin tự backup/restore và health-check schema/DB của mình; Core chỉ cấp hạ tầng. **Ràng buộc cứng:** Core giữ **backup proof gate** trước DROP/ALTER schema hoặc gỡ plugin; plugin phải xuất trình bằng chứng backup hợp lệ (tenant scope, checksum, thời điểm); thiếu → fail-closed; Core audit các lần backup/restore. **Residual risk đã được chấp nhận:** plugin backup sai có thể mất dữ liệu tenant; phải có audit/health/cảnh báo/trách nhiệm hỗ trợ. |
| Q14 | Bằng chứng nghiệm thu bắt buộc? | A. Chỉ unit test. B. Cross-tenant + credential + SQL safety + failure isolation + E2E + docs. C. B + security review độc lập. | A không đủ; B đủ cho QA; C mạnh hơn nhưng cần reviewer. | C nếu có reviewer; tối thiểu B. | **B — E2E + chứng minh bảo mật runtime:** QA chạy luồng E2E trên PostgreSQL/Redis thật + script chứng minh cô lập chéo tenant/plugin (thử đọc trái phép bị chặn, DDL từ role plugin bị từ chối, không leak credential) + **một `TR-S21-001` canonical** có ảnh nghiệm thu. Đây là chuẩn bước 08, chưa phải bằng chứng hiện tại. |

### 4.4. Trạng thái trả lời

- **Q1–Q14: đã có quyết định** của người dùng ngày 2026-12-08; dùng làm ràng buộc cho Architect/Reviewer.
- **Q13** có residual risk đã được chấp nhận; **Q14** là chuẩn nghiệm thu bước 08, chưa phải bằng chứng hiện tại.
- Không suy diễn thêm quyết định ngoài bảng trên; thay đổi scope/AC sau thời điểm này phải có xác nhận mới.

### 4.5. Ràng buộc Q13 — backup proof gate và residual risk

1. **Không vi phạm AGENTS.md điều cấm #4:** cài/nâng cấp/gỡ plugin không được phá CSDL hoặc mất dữ liệu tenant nếu không qua migration/backup.
2. **Backup proof gate:** trước `DROP`/`ALTER` schema hoặc gỡ plugin, plugin phải xuất trình bằng chứng backup hợp lệ, tối thiểu gồm: định danh tenant/plugin/schema, thời điểm, checksum, phạm vi; thiếu hoặc không verify được → **fail-closed**, không cho thao tác.
3. **Core không sở hữu nội dung backup** nhưng giữ metadata/audit của các lần backup/restore do plugin thực hiện; health/restore drill phải có bằng chứng.
4. **Residual risk:** plugin không backup đúng có thể mất dữ liệu tenant. Biện pháp phát hiện: audit bắt buộc, health-check định kỳ, cảnh báo khi thiếu/không verify backup, định nghĩa trách nhiệm hỗ trợ giữa Core/plugin/ops.
5. **Không superuser:** plugin backup/restore bằng role/schema được cấp; không dùng quyền DDL runtime hoặc superuser.

### 4.6. Ràng buộc Q14 — bằng chứng nghiệm thu

- QA chạy E2E trên **PostgreSQL/Redis thật**, không H2/mock.
- Script chứng minh: đọc chéo tenant/plugin trái phép bị chặn; DDL từ role plugin bị từ chối; không leak credential trong log/response.
- Một **`TR-S21-001` canonical** duy nhất, ảnh nghiệm thu nhúng trong TR; không tách ảnh/không tạo TR thứ hai.
- **Q14** là chuẩn bước 08; reviewer độc lập hiện tại chỉ kiểm thiết kế/runtime proof, không thay QA sign-off.

### 4.7. Quyết định bổ sung ngày 2026-12-12 (A1–A3)

Nguồn: người dùng trả lời qua `AskUserQuestion` trong phiên chính ngày **2026-12-12**; điều phối viên chuyển tiếp cho PM/BA ghi nhận vào `CONF-S21-001` 1.3 (không tự ký thay khách hàng).

| Mã | Chủ đề | Tham chiếu thiết kế | Quyết định của người dùng | Ràng buộc và tác động AC |
| :--- | :--- | :--- | :--- | :--- |
| A1 | M-12 late-success sau ack-timeout | [DES-ARCH-S21-001 §16.11](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) | **Chọn Phương án B:** `ack-timeout` > ngân sách retry/DLQ (`1800s` > `~1055s`) + ops replay có kiểm soát + **chấp nhận residual hẹp** (nếu response mất ở lần cuối sau hết retry/DLQ, target có thể có data trong khi form giữ `FAILED`, cần cảnh báo + ops replay có kiểm soát). | Không tự đổi `FAILED -> OK`; **không mở `LATE_APPLIED`**; cập nhật AC-S21-13 và mục residual. |
| A2 | TASK-627 PII contract view | [DES-DB-S21-001 §7.7](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) | **Duyệt mở contract view PII theo allowlist chặt chẽ** để 9/9 plugin chạy `DIRECT`: `document-template -> employee.get` qua `api_employee_profile_v`; `document-template -> form.response.get` qua `api_form_response_v` bổ sung `responder_email` + `entity_write_*`. | Chỉ qua `api_*_v` sở hữu bởi `openerp_meta` (`security_barrier=true`), lọc `op_plugin_tenant()` / tenant isolation theo `session_user`, không `SELECT *`, có audit, không mở bảng gốc/platform; cập nhật AC-S21-04. |
| A3 | Phạm vi hoàn thành Sprint 21 | [DES-ARCH-S21-001 §16.10 #10](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) | **Làm đầy đủ 100% các AC cam kết trong Sprint 21:** triển khai endpoint legacy **S-30** (`/api/v1/internal/entity-write`) trên target plugin cho `T21-08` rollback `PROXY` tạm thời; bật và kiểm chứng đầy đủ `PgBouncer`, `MinIO`, `Vault`, `postgres-replica`, `Prometheus` metric/alert, plugin-side health push & backup/restore client, `PLATFORM_ACCESS` app-layer audit & Core-read log sink, E2E 3 container thật (`T21-11`). | S-30 vẫn bị retire khi bật `entity-write-proxy-retired=true` sau P4 theo Q7/`ADR-S21-003`; toàn bộ profile hạ tầng và runtime được kiểm chứng theo AC-S21-01…17. |

## 5. Ảnh hưởng đến quy định hiện hành

Người dùng đã chọn thay đổi kiến trúc tại **Q1 (đọc bảng Core)** và **Q7**; **Q7 đã bị đảo ngược ngày 2026-12-14** (xem block đầu tài liệu): nội dung ADR phải thể hiện **cross-plugin chỉ gRPC/Kafka, ZERO REST** và **Entity/Repository thay SQL/khai báo chuỗi**, không phải "bỏ gRPC/Proxy giữ Kafka / SQL tự do" như bản cũ. Phải có ADR sửa/thay thế rule trước khi code; PM **giữ nguyên** AGENTS.md và rules trong lúc chờ nội dung ADR mới được xác nhận. Bảng dưới là văn bản lịch sử CONF 1.3; cột "Quyết định/Q1–Q14" cho Q6/Q7 đã lỗi thời.

| Quy định | Nội dung hiện tại | Quyết định/Q1–Q14 | Việc phải làm |
| :--- | :--- | :--- | :--- |
| [AGENTS.md](../../../../AGENTS.md) điều cấm #24 | Plugin không gọi thẳng REST API plugin khác; chỉ qua `PluginDataServiceGrpc`, Kafka hoặc Core Internal Proxy. | Q7 bỏ gRPC/Internal Write Proxy; Q1 cho đọc bảng Core; Q8 giữ Kafka cho event/outbox. | Architect viết `ADR-S21-003` sửa/thay thế rule #24; nêu rõ phạm vi direct DB, Core-table read read-only, Kafka cho async; PM chỉ cập nhật AGENTS.md sau khi ADR được duyệt. |
| [AGENTS.md](../../../../AGENTS.md) điều cấm #4 | Cài/nâng cấp/gỡ Plugin phá vỡ CSDL hoặc mất dữ liệu Tenant không qua Migration/Backup. | Q13 plugin tự backup/restore/health, nhưng Core giữ backup proof gate trước DROP/ALTER/gỡ; thiếu bằng chứng → fail-closed. | Architect bổ sung ADR/DES backup contract, proof gate, audit; PM/QA kiểm trên PostgreSQL thật; residual risk ghi rõ. |
| [agent_architect.md](../../../../.agents/rules/agent_architect.md) mục 2.7 | Plugin tuyệt đối không truy cập trực tiếp bảng CSDL; chỉ 3 kênh chuẩn hóa. | Q1/Q6/Q7 chọn direct DB + SQL/ORM + Core-table read read-only. | Architect viết ADR thay thế/sửa đổi mục 2.7; nêu ngoại lệ, điều kiện, thời hạn, rollback; reviewer kỹ thuật duyệt. |
| [AGENTS.md](../../../../AGENTS.md) — Tenant isolation | Mọi query/mutation/cache/message phải có tenant context đã xác thực; không tin tenant ID client. | Không đổi; Q1 nhấn mạnh chỉ đọc Core trong tenant đã xác thực, read-only. | Thiết kế phải chứng minh fail-closed bằng test trên PostgreSQL thật; cấm đọc tenant khác/platform-admin. |
| [AGENTS.md](../../../../AGENTS.md) — Entity Registry | Entity plugin phải đăng ký registry. | Q5 giữ Entity Registry bắt buộc. | Giữ nguyên; mở rộng metadata nếu cần. |

**Quy trình sửa rule:** CONF đã có quyết định → Architect viết `ADR-S21-003` (ranh giới Core/Plugin + protocol disposition + rule amendment) → PM cập nhật AGENTS.md/rules đúng phạm vi được duyệt → QA kiểm docs. PM/BA không tự sửa trước khi ADR được duyệt.

## 6. Gate

| Gate | Trạng thái | Người quyết định | Nguồn/phiên bản/ngày |
| :--- | :--- | :--- | :--- |
| Scope approval | **Reopened — pending re-approval of reversed scope** (Q6/Q7 + rule amendment #24/§2.7 + phần S-30 của A3 bị chỉ thị 2026-12-14 đảo ngược; Q1–Q5/Q8–Q14/A1/A2/phần còn lại của A3 giữ nguyên) | Người dùng | Chỉ thị người dùng phiên chính **2026-12-14** ([RAW-S21-002](../01_raw_notes/03_RAW-S21-002_reopen_directive_2026_12_14.md) mục 1) cho phần đảo ngược; `AskUserQuestion` 2026-12-08/09/12 cho phần giữ nguyên; `CONF-S21-001` **1.4** |
| Design ready | **Reopened — pending re-approval** (thiết kế cũ 0.12/1.4 mô tả Q6/Q7 cũ, không còn đại diện cho scope mới; cần Architect sửa SOL/ADR/DES theo AC-S21-08/10/13/18/19/20 rồi review lại) | PM sau đối soát Architect + reviewer kỹ thuật | Chỉ thị 2026-12-14; [ANL-S21-002](../02_analysis/02_ANL-S21-002_reopen_scope_analysis.md) 0.1; SOL/ADR/DES hiện hành (cần cập nhật) |
| QA xác nhận | **Reopened — pending re-test** (`TR-S21-001` 1.6 PASS của scope cũ không tự áp dụng cho AC mới; cần test lại zero-REST/entity-repo/fail-closed/scale-out) | QA | Chỉ thị 2026-12-14; AC-S21-18/19/20 |
| PM đánh giá DoD | **Reopened — pending re-approval** (`REV-S21-002` 2.0 PASS/technical closure của scope cũ không tự có hiệu lực với phần bị đảo ngược) | PM | Chỉ thị 2026-12-14; gate DoD cũ `REV-S21-002` 2.0 |
| Customer acceptance | **Pending** | Người dùng/khách hàng | Chưa có nghiệm thu scope reopen |
| Closure | **Reopened — pending** | PM sau nghiệm thu scope mới | Không tự mở lại/ký thay; PM kiểm gate sau xác nhận |

> **Q13/Q14 đã có quyết định và vẫn giữ nguyên.** Q13 có residual risk đã được chấp nhận và backup proof gate; Q14 là chuẩn nghiệm thu bước 08. Chỉ thị 2026-12-14 **không** hạ Q13/Q14. PM/BA ghi nhận chỉ thị của người dùng làm nguồn phần đảo ngược, **không tự ký thay khách hàng**; scope mới chưa được tuyên bố `Approved`.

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

**Rủi ro còn lại:**
- **Q13 (backup/restore/health):** plugin tự backup/restore/health; residual risk là plugin backup sai có thể mất dữ liệu tenant. Bắt buộc Core backup proof gate, audit, health/cảnh báo và trách nhiệm hỗ trợ (mục 4.5).
- **Q14 (nghiệm thu bước 08):** E2E + chứng minh bảo mật runtime + một `TR-S21-001` canonical là chuẩn bước 08, chưa phải bằng chứng hiện tại khi chưa chạy QA đầy đủ.
- **TASK-621 atomicity (2026-12-09):** `response-first + enqueue idempotent + status/read-repair` chấp nhận không atomic tuyệt đối giữa form response và Core outbox; bắt buộc idempotent/status/read-repair/retry/DLQ hoạt động đúng (QA vẫn Fail nếu mất event hoặc không read-repair được).
- **A1 — M-12 late-success Phương án B (2026-12-12):** với `ack-timeout` 1800s > ngân sách retry/DLQ ~1055s + ops replay có kiểm soát, residual hẹp là nếu response mất ở lần cuối cùng sau hết retry/DLQ, dữ liệu target có thể đã ghi trong khi form giữ `FAILED`; bắt buộc cảnh báo + ops replay có kiểm soát, không tự đổi `FAILED -> OK`, không mở `LATE_APPLIED`.
- **A2 — PII contract view allowlist (2026-12-12):** rủi ro mở rộng PII ngoài ý muốn được kiểm soát bằng ràng buộc cứng chỉ qua `api_*_v` của `openerp_meta` (`security_barrier=true`), allowlist cột cụ thể, `op_plugin_tenant()` / `session_user`, cấm `SELECT *`, cấm bảng gốc/platform và audit truy cập.

## 8. Truy vết

| Nguồn | Phân tích | Đối chuẩn | Xác nhận |
| :--- | :--- | :--- | :--- |
| [RAW-S21-001](../01_raw_notes/01_RAW-S21-001_plugin_direct_db_access_requirements.md) mục 1 + giả định A-S21-01…08 | [ANL-S21-001](../02_analysis/01_ANL-S21-001_plugin_direct_db_analysis.md) mục 1–17 | [BENCH-S21-001](../03_benchmarks/01_BENCH-S21-001_plugin_direct_db_benchmarks.md) B-S21-01…06 | `CONF-S21-001` AC-S21-01…17, Q1–Q14 |
| RAW mục 1 — connection info/tự kết nối | ANL 2–3, 9 | B-S21-01…06 | AC-S21-01/02/13; Q2/Q3/Q7 |
| RAW mục 1 — bỏ giao tiếp plugin | ANL 3.2, 10, 11 | B-S21-01/02 | AC-S21-04/13; Q1/Q7/Q8 |
| AGENTS #24 / architect 2.7 | ANL 4 | Không có nguồn ngoài thay thế | CONF mục 5; Q1/Q7/Q8 |
| Tenant isolation | ANL 9, 12 | B-S21-04/05 | AC-S21-02/03; Q2/Q3/Q10 |
| Credential | ANL 9, 12 | B-S21-06 | AC-S21-05; Q4 |
| Migration/Entity Registry | ANL 10 | B-S21-01/03/05 | AC-S21-06/07/14; Q5/Q6 |
| 9 plugin/SDK | ANL 10 | B-S21-01/02 | AC-S21-13; Q7/Q11 |
| Vận hành/kiểm chứng | ANL 11–14 | B-S21-04/05/06 | AC-S21-09…17; Q9–Q14 |

## 9. Phần chưa làm và chưa kiểm chứng

- Q1–Q14 đã có quyết định; Q13 residual risk đã được chấp nhận; Q14 là chuẩn bước 08.
- Đã có `SOL-S21-001`, `ADR-S21-001…003`, `DES-ARCH/DB/API/UI` 0.2 Draft/Proposed; **chưa Design ready** vì chưa có reviewer độc lập và Architect chưa cập nhật Q13/Q14.
- Chưa tạo item `FEAT-71…`, `TASK-596…`, `REFACTOR-7…`, `BUG-326…`; chưa có code.
- Chưa có đo đạc hiệu năng/latency của mô hình hiện tại hoặc mô hình mới; không có số liệu để biện minh bằng hiệu năng.
- Chưa có benchmark thực tế trên open-erp; `BENCH-S21-001` là desk research tài liệu chính thức.
- Chưa xác minh Vault/K8s Secret/secret manager trong môi trường on-prem thực tế.
- Chưa có QA/test plan/TR; chưa có bằng chứng cross-tenant hay credential leak; reviewer độc lập sẽ kiểm runtime trước Design ready.
- Chưa có quyết định sửa AGENTS.md #24/`agent_architect.md` 2.7; rule giữ nguyên chờ ADR.
- `check-docs` đã chạy exit 0 sau khi BA bàn giao; sẽ chạy lại sau cập nhật CONF/Architect.

## 10. Bước tiếp theo

> **Cập nhật theo amendment 2026-12-14 (ưu tiên so với danh sách lịch sử dưới đây):** PM trình người dùng xác nhận lại phần bị đảo ngược (Q6/Q7/rule amendment/S-30 của A3) và các câu hỏi mở O-R21-01…05; **không tuyên bố `Approved` cho scope mới khi chưa có xác nhận**. Sau đó PM giao Architect sửa SOL/ADR/DES theo AC-S21-08/10/13/18/19/20 và [ANL-S21-002](../02_analysis/02_ANL-S21-002_reopen_scope_analysis.md) (entity/repository, zero-REST gRPC/Kafka, primary/replica fail-closed, scale-out), reviewer kỹ thuật kiểm lại, rồi QA test lại AC mới trong **một `TR-S21-001` canonical duy nhất** (tăng version, giữ lịch sử; không tạo TR thứ hai). Không mở code/item trước CONF re-approval + DES mới.

Danh sách dưới đây là bước tiếp theo của CONF 1.3 (lịch sử, đã bị thay bởi block trên cho phần đảo ngược):

1. PM cập nhật [HANDOFF-S21-002](../05_solutions/00_HANDOFF-S21-002_sdlc_architect_work_order.md) lên bản mới, yêu cầu Architect bổ sung Q13/Q14 vào ADR/DES: backup/restore/health contract, backup proof gate, residual risk, Q14 acceptance evidence; giữ baseline kỹ thuật 0.2.
2. PM giao **reviewer kỹ thuật độc lập** (không phải Architect/PM) đọc SOL/ADR/DES 0.2 và chạy kiểm chứng runtime trên PostgreSQL thật (provisioning contract view, `NOBYPASSRLS`, `openerp_control`, `SET LOCAL ROLE`, PgBouncer session/direct, cross-tenant/plugin, DDL denial, credential leak); ghi `REV-S21-001` PASS/FAIL + evidence.
3. Chỉ khi reviewer PASS và PM kiểm gate mới tuyên bố **Design ready**; sau đó cấp item `FEAT-71…` và giao Developer.
4. Q14 là chuẩn nghiệm thu bước 08; QA lập `TP-S21-001` và một `TR-S21-001` canonical có ảnh; chỉ đóng Sprint khi 0 `Critical`/`High`.

## 11. Lịch sử

| Phiên bản | Ngày | Thay đổi | Người review/phê duyệt và nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-08 | BA soạn Draft: scope in/out, AC-S21-01…16 đề xuất, Q1–Q14 với phương án/trade-off/khuyến nghị, ảnh hưởng rule #24/2.7, gate Pending | `sdlc-ba` theo [HANDOFF-S21-001](../01_raw_notes/02_HANDOFF-S21-001_sdlc_ba_work_order.md) 1.0; chưa có câu trả lời người dùng; **không có trạng thái duyệt/chữ ký** |
| 1.0 | 2026-12-08 | **Scope approval Q1–Q12**: Q1 đọc bảng Core (read-only, cùng tenant, qua role/view/RLS); Q2 Schema-per-(Tenant,Plugin); Q3 per (tenant,plugin); Q4 Core + secret manager; Q5 Core sở hữu/plugin cung cấp; Q6 SQL/ORM tự do, cấm DDL; Q7 bỏ gRPC/Proxy, giữ Kafka; Q8 event/outbox; Q9 primary ghi/replica đọc; Q10 audit+quota+timeout; Q11 từng plugin/dual-mode; Q12 SaaS multi-tenant + in-process. AC cập nhật; Q13–Q14 Pending chặn bước 07/08 | Người dùng qua `AskUserQuestion` phiên chính Claude Code 2026-12-08; điều phối viên ghi lại, PM ghi nhận; không tự ký thay |
| 1.1 | 2026-12-08 | **Q13–Q14 approved**: Q13 plugin tự backup/restore/health, Core giữ backup proof gate + audit, residual risk đã chấp nhận; Q14 E2E + chứng minh bảo mật runtime + một TR canonical có ảnh. Cập nhật AC-S21-06/07/11/14/15/16/17, thêm mục 4.5/4.6, gate Scope Approved Q1–Q14; Design ready/QA/DoD vẫn Pending. Đồng bộ editorial: link HANDOFF 1.6, bỏ câu "Q13–Q14 còn Pending" | Người dùng qua `AskUserQuestion` phiên chính 2026-12-08; điều phối viên relay; PM ghi nhận, không tự ký thay |
| 1.2 | 2026-12-09 | **Bổ sung AC-S21-13:** người dùng duyệt residual atomicity TASK-621 `response-first + enqueue idempotent + status/read-repair` (DES-ARCH 0.9 §16.10); phần form của AC-S21-13 đánh giá theo residual, không tuyên bố atomic tuyệt đối; giữ nguyên 9-plugin dual-mode/bỏ gRPC/Proxy/Kafka/regression. QA/DoD vẫn Pending; không tự ký thay khách hàng | Điều phối viên chuyển tiếp quyết định người dùng qua phiên chính 2026-12-09; DES-ARCH 0.9 §16.10; TASK-621 0.3 |
| 1.3 | 2026-12-12 | **Bổ sung quyết định A1–A3 (phạm vi 100% Sprint 21):** (A1) M-12 late-success chọn **Phương án B** tại DES-ARCH §16.11 (`ack-timeout` 1800s > ~1055s + ops replay có kiểm soát + chấp nhận residual hẹp target có data trong khi form giữ `FAILED`, cảnh báo + ops replay, không tự `FAILED -> OK`, không mở `LATE_APPLIED`), cập nhật AC-S21-13 & mục residual; (A2) TASK-627 duyệt mở contract view PII theo allowlist chặt chẽ (`api_employee_profile_v` cho `employee.get`, `api_form_response_v` bổ sung `responder_email` + `entity_write_*` cho `form.response.get`) để 9/9 plugin chạy `DIRECT`, `api_*_v` của `openerp_meta` (`security_barrier=true`), tenant isolation theo `session_user`/`op_plugin_tenant()`, không `SELECT *`, có audit, không bảng gốc/platform, cập nhật AC-S21-04; (A3) làm đầy đủ 100% AC Sprint 21 gồm endpoint legacy **S-30** (`/api/v1/internal/entity-write`) trên target phục vụ `T21-08` rollback `PROXY` (vẫn retire sau P4 theo Q7/ADR-S21-003) và bật/kiểm chứng đầy đủ `PgBouncer`, `MinIO`, `Vault`, `postgres-replica`, `Prometheus` metric/alert, plugin-side health push & backup/restore client, `PLATFORM_ACCESS` app-layer audit & Core-read log sink, E2E 3 container thật (`T21-11`). | Người dùng quyết định qua `AskUserQuestion` phiên chính 2026-12-12; điều phối viên chuyển tiếp cho PM/BA; BA cập nhật, không tự ký thay khách hàng; DES-ARCH 0.11 §16.10 #10/§16.11; DES-DB 0.11 §7.7 |
| 1.4 | 2026-12-14 | **Reopen amendment theo chỉ thị người dùng:** đảo ngược **Q6** (SQL/ORM tự do → Entity/Repository type-safe), **Q7** (bỏ gRPC/Proxy giữ Kafka → cross-plugin chỉ gRPC/Kafka, ZERO REST) và rule amendment #24/§2.7; phần S-30 của A3 bị supersede (xung đột zero-REST). Viết lại **AC-S21-08/10/13** (không hạ cấp phần còn lại), bổ sung **AC-S21-18** (zero-REST call-site = 0 + grep evidence), **AC-S21-19** (entity/repository conversion + compile-time proof), **AC-S21-20** (scale-out có/không + evidence). Thêm block "Reopen amendment 2026-12-14" ở đầu; gate chuyển **Reopened — pending re-approval of reversed scope**; giữ Q1–Q5/Q8–Q14/A1/A2/phần còn lại của A3 và AC-S21-01…07/09/11/12/14…17. Thêm input [RAW-S21-002](../01_raw_notes/03_RAW-S21-002_reopen_directive_2026_12_14.md), [ANL-S21-002](../02_analysis/02_ANL-S21-002_reopen_scope_analysis.md), [BENCH-S21-002](../03_benchmarks/02_BENCH-S21-002_entity_repository_scale_benchmarks.md). | **Chỉ thị của người dùng phiên chính 2026-12-14** (nguyên văn tại RAW-S21-002 mục 1; PM chuyển tiếp) là nguồn quyết định phần đảo ngược; BA ghi nhận, **không tự ký thay khách hàng**; scope mới chưa `Approved`, chờ xác nhận lại phần đổi |
