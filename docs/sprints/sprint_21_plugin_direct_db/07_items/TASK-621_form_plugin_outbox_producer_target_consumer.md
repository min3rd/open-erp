# TASK-621 — Form plugin outbox producer và target consumer

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-621 / Task / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Severity / trạng thái | **High** / **Done (QA TR-S21-001 1.6 PASS 2026-12-14; PM DoD REV-S21-002 2.0)** — form producer `OUTBOX` + target applier employee/catalog đã code; **QA retest 1.4 automated PASS**; W5-A đối soát W4-B: **T21-11 FAIL** (`employee.cross_plugin_inbox.get` lỗi `column t.id does not exist`, form `PENDING`, retry 4 → target unavailable), **T21-08 chưa được chạy**, **T21-15 chưa có evidence runtime**; DIRECT 9/9 đã có evidence runtime (W5-A) nhưng T21-08/11/15 + bundle in-process vẫn mở — không Done/QA Pass |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-pm` + QA/reviewer độc lập |
| Cập nhật / input version | 2026-12-14 / [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) **1.3**; [SOL-S21-001](../05_solutions/01_SOL-S21-001_plugin_direct_db_solution.md) 1.0; [ADR-S21-003](../05_solutions/04_ADR-S21-003_protocol_disposition_rule_amendment.md) 1.2; [DES-ARCH](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) 0.12 §16; [DES-DB](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) 0.12; [DES-API](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) 1.4; [TASK-610](TASK-610_kafka_form_write_outbox.md) 0.4; [BUG-326](BUG-326_cross_plugin_write_fanout_identity_spoof.md) 0.4 Resolved; [TR-S21-001](../08_testing/02_TR-S21-001_plugin_direct_db_qa.md) 1.4; [REV-S21-001](../09_review/01_REV-S21-001_independent_design_review.md) 1.5; [HANDOFF-S21-026](00_HANDOFF-S21-026_cross_plugin_security_and_route_remediation.md) 1.0; [HANDOFF-S21-028](../05_solutions/09_HANDOFF-S21-028_architect_100pct_design.md) 1.0 |
| depends_on / blocks / parent | TASK-610, TASK-599, TASK-600, quyết định auth BUG-326, **TASK-622 (Core companion), TASK-623 (target applier)** / TASK-609 (bật retirement), TASK-611 (9 plugin direct), TASK-618 (retest) / FEAT-74 |
| Write scope / baseline | `plugins/form/**` (service/outbox/migration), `plugins/employee/**`, `plugins/catalog/**` target applier, manifest/query/migration liên quan; test plugin; không sửa backend eventhub / `develop` `86198b68` + working tree Sprint 21 |

## 1. Mục tiêu và scope

Chuyển form plugin khỏi `EntityWriteProxyClient` sang **Core command plane** (TASK-610): form gọi `POST /api/v1/internal/cross-plugin-writes` bằng `PLUGIN_SERVICE` JWT, response commit trước với `entity_write_status=PENDING`, enqueue idempotent sau; target plugin nhận command qua Core dispatch (in-process handler hoặc endpoint `POST /api/v1/{targetPlugin}/internal-entity-write`), ghi schema của mình, phát `applied`/`failed`; form cập nhật trạng thái qua status API/read-repair. Không ghi chéo bảng plugin khác, không gọi REST plugin→plugin.

## 2. AC và truy vết

| AC | Kịch bản/điều kiện | Design/version | Test/evidence |
| :--- | :--- | :--- | :--- |
| AC-S21-13 | **Residual đã duyệt 2026-12-09:** form response commit-first + enqueue idempotent + status/read-repair (không atomic tuyệt đối); event `form.entity.write.requested` → target consumer → `applied`/`failed`; idempotent/retry/DLQ; tenant isolation; không còn gọi `EntityWriteProxyClient` ở mode OUTBOX | CONF 1.3; ADR-003 1.2; DES-ARCH 0.12 §16; DES-API 1.4 §3.2–3.4; TASK-610/622/623 | Plugin-scope **PASS** (W4-A/QA); W5-A regression Core 65/65 PASS; **T21-11 W4-B FAIL** (`employee.cross_plugin_inbox.get` — `column t.id does not exist`), **T21-08/T21-15 vẫn thiếu evidence** — **AC chưa đóng** |

## 3. Các thao tác

- [x] Chốt mô hình auth plugin → Core cho cross-plugin write (service JWT/mTLS; bỏ fanout token + header tự khai — BUG-326); QA retest **Resolved** 2026-12-09.
- [x] Architect chốt **Core command plane** (DES-ARCH 0.9 §16; DES-API 1.2 §3.2–3.4; DES-DB 0.9 status/constraint) thay form-owned outbox; ghi residual strict atomicity §16.10.
- [x] Form plugin: `FORM_ENTITY_WRITE_MODE=OUTBOX|PROXY`; OUTBOX insert response `PENDING` commit trước, enqueue `form:<response_id>` bằng `TenantContext.serviceToken()`, bỏ gọi `EntityWriteProxyClient` ở OUTBOX (lazy `Instance` chỉ dùng ở PROXY); PROXY giữ rollback, `entity-write-proxy-retired=false`.
- [x] Target applier employee/catalog: `POST /api/v1/{plugin}/internal-entity-write`, inbox `plg_<plugin>_cross_plugin_inbox`, validate service token/tenant/entity, ghi inbox + entity trong một batch transaction, duplicate no-op — triển khai tại TASK-623.
- [x] Feature flag rollback `FORM_ENTITY_WRITE_MODE=PROXY`; cập nhật config/manifest/form migration `V1.1.0`.
- [x] Test plugin-scope trên PostgreSQL thật (form schema + employee/catalog schema, Core command-plane stub cho producer; không H2/mock DB); E2E PostgreSQL/Redis/Kafka qua TASK-622 **chưa chạy** vì Core companion chưa sẵn sàng.

## 4. Tiêu chí và kiểm chứng

- [x] Form response commit trước, enqueue idempotent sau; enqueue lỗi tạm giữ `PENDING` + retry khi submit lại/đọc; lỗi xác định → `FAILED` + mã Core; không mất event im lặng.
- [x] Response `PENDING` được refresh qua status API `get`/`list` theo lô cấu hình (`form.entity-write.status-refresh.max-keys`, không hardcode 100); `NOT_FOUND` sau TTL → `FAILED` `CROSS_PLUGIN_WRITE_NOT_ENQUEUED`; status API lỗi tạm giữ `PENDING`.
- [x] Target applier validate entity thuộc plugin, tenant từ service token, ghi inbox + entity cùng transaction; duplicate `event_id`/`idempotency_key` trả aggregate id, không ghi lại; không đọc/ghi schema plugin khác.
- [x] Không leak secret/PII vào log/audit (client chỉ log target/status/event id, không log record/answers/token); response lỗi theo khuôn mẫu 4.
- [x] Backend/plugin test trên PostgreSQL thật, không H2/mock; frontend không viết `.spec.ts` (UI N/A — TASK-624 backlog).
- [ ] QA/reviewer xác nhận; **không đánh Done/QA Pass từ build PASS**.

| Kiểm tra / baseline / môi trường | Kết quả | Evidence |
| :--- | :--- | :--- |
| `mvn -f plugins/pom.xml -pl sdk -DskipTests install` (SDK local) | **PASS** | `logs/sprint21-dev/task621_623-sdk-install.log` |
| `mvn -f plugins/pom.xml -pl form test` — PostgreSQL `openerp_dev`, schema tạm `form_it_*` áp `V1.0.0`+`V1.1.0`, Core command-plane stub (HTTP local) | **PASS 23/23** (9 producer: happy/PENDING→APPLIED, list refresh, duplicate retry, terminal 422, missing token, NOT_FOUND TTL, status 503, tenant A/B, PROXY; 1 manifest; 13 validator cũ) | `docs/sprints/sprint_21_plugin_direct_db/08_testing/evidence/logs/27-task621-form-producer-tests.log` |
| `mvn -f plugins/pom.xml -pl employee test` — PostgreSQL thật, schema tạm `employee_it_*` áp `V1.0.0`+`V1.2.1` | **PASS 29/29** (9 applier: apply+duplicate, duplicate key, forbidden entity/tenant, 422/401, rollback inbox; manifest; resource fanout 403; test cũ) | `docs/sprints/sprint_21_plugin_direct_db/08_testing/evidence/logs/28-task623-employee-applier-tests.log` |
| `mvn -f plugins/pom.xml -pl catalog test` — PostgreSQL thật, schema tạm `catalog_it_*` áp `V1.0.0`+`V1.1.1` | **PASS 9/9** (apply+duplicate, duplicate key, forbidden entity/tenant, 422, FK rollback, 401; manifest; fanout 403) | `docs/sprints/sprint_21_plugin_direct_db/08_testing/evidence/logs/29-task623-catalog-applier-tests.log` |
| `mvn -f plugins/pom.xml -pl form,employee,catalog -am -DskipTests package` | **PASS** — Quarkus augmentation 3 plugin | `docs/sprints/sprint_21_plugin_direct_db/08_testing/evidence/logs/30-task621-623-package.log` |
| E2E T21-01…12 qua Core dispatcher/status/Kafka/DLQ | **NOT RUN — Blocked bởi TASK-622**; không dùng stub để tuyên bố E2E Pass | TASK-622 |

## 5. QA verdict — TR-S21-001 1.4 (2026-12-09)

- **QA automated: PASS** — form producer **23/23** (9 outbox/status), employee applier **39/39**, catalog applier **18/18** trên PostgreSQL 16.16/Redis thật; Core cross-plugin **79/79** non-Kafka + **2/2** Kafka PASS. T21-01…07/09/10/12/13/14 đạt ở mức Core/plugin/HTTP.
- **Overall: Blocked — không Done/QA Pass.** **T21-08** target legacy `/api/v1/internal/entity-write` chưa có implementation (S-30), **T21-11** container Core→target chưa chạy, **T21-15/M-12** late-success chưa có quyết định người dùng; **AC-S21-13 vẫn Blocked** vì 9/9 DIRECT runtime chưa có (TASK-625/626/627).
- QA không tuyên bố atomic tuyệt đối; residual `response-first + enqueue idempotent + status/read-repair` đã duyệt tại CONF 1.2, M-12 tách riêng.
- Evidence: `TR-S21-001` 1.4 §4.4; logs `32-qa-s21-1.4-employee-applier.log`, `33-qa-s21-1.4-catalog-applier.log`, `34-qa-s21-1.4-form-producer.log`, `35-qa-s21-1.4-core-crossplugin.log`, `36b-qa-s21-1.4-kafka-dlq-clean.log`.

## 5.1 W5-A đối soát W4-B (2026-12-14)

| Target | Evidence | Kết quả |
| :--- | :--- | :--- |
| `T21-11` container Core→Kafka→target | `08_testing/evidence/logs/S21-033_12_w4b_t21_3container_e2e.log` | **FAIL** — form response `PENDING`; consumer employee lỗi `PluginDataExecutor ... query=employee.cross_plugin_inbox.get: ERROR: column t.id does not exist`; retry attempts 1–4 `CROSS_PLUGIN_WRITE_TARGET_UNAVAILABLE`; assertion settlement/read-repair fail |
| `T21-08` legacy target rollback | không có bước legacy trong log 3-container | **Missing** (chưa chạy) |
| `T21-15` / M-12 Phương án B | chỉ có `CrossPluginWriteAckTimeoutTest`; không có runtime evidence | **Missing** |
| Q13 backup/restore/health | `S21-033_11_w4b_q13_backup_restore_health.log` | **PASS** |
| W4-A dual-mode 9 plugin | `S21-033_00_w4a_dual_mode_tests.log` | **PASS 159/159** |
| W5-A DIRECT runtime 9/9 | `S21-034_03_w5a_direct_runtime.log` | **PASS** pool thật 9/9, 0 fallback; `document-template` 0/6 row do RLS `app.tenant_id` |

Không sửa code trong W5-A; T21-11/T21-08/T21-15 cần item sửa (inbox query) và QA/Architect xác nhận trước khi đóng.

## 6. Bàn giao và lịch sử

**Đã triển khai (working tree, chưa commit):**

- Form: `FormResponseService`, `FormEntityWriteClient`, `FormEntityWriteMode`, `EntityWriteProxyClient` (bỏ fanout/token tĩnh, dùng `TenantContext.serviceToken()`), `FormResponse`/`FormResponseDto` thêm `entity_write_event_id`, migration `V1.1.0` + down, `plugin.json` (PENDING, query update, checksum/rollback), config `form.entity-write.*`.
- Employee: inbox migration `V1.2.1` + down, `CrossPluginEntityWriteService`, `EmployeeInternalEntityWriteResource`, DTO/codes/token parser, manifest entity/queries/checksum.
- Catalog: inbox migration `V1.1.1` + down, `CrossPluginEntityWriteService`, `CatalogInternalEntityWriteResource`, DTO/codes/token parser, manifest entity/queries/checksum.
- Test plugin: form 9 producer + manifest; employee 9 applier + manifest + fanout; catalog 7 applier + manifest + fanout.

**Rủi ro/blocker hiện tại:**

1. **E2E chưa chạy — phụ thuộc TASK-622 (Package A):** working tree đã có status API/dispatcher Core do developer khác triển khai, nhưng Package B chưa có evidence E2E/deploy end-to-end; T21-01…12 chưa chạy qua Core dispatcher/Kafka/DLQ. Plugin tests dùng Core command-plane stub, không tuyên bố E2E Pass.
2. **Strict atomicity đã duyệt residual:** form response và Core outbox là hai transaction/datasource; chuẩn Sprint 21 là `response-first + enqueue idempotent + status/read-repair` (CONF 1.2).
3. **Không có push ack:** row `PENDING` chỉ đổi khi có lượt đọc/submit lại; nếu cần cập nhật ngay cả khi không đọc phải mở item callback/Event Hub.
4. **SaaS target applier chưa test qua runtime gateway:** endpoint đã code và test service trên PostgreSQL thật; T21-11 cần Core dispatch + container deploy.
5. **PROXY rollback end-to-end (S-30):** Theo `CONF-S21-001` 1.3 (A3, 2026-12-12), endpoint legacy `/api/v1/internal/entity-write` trên target plugin được triển khai trong `TASK-623` để kiểm chứng `T21-08` rollback `PROXY` khi `entity-write-proxy-retired=false`, và vẫn bị retire (`410`) khi bật `entity-write-proxy-retired=true` sau P4.
6. **UI `PENDING`:** TASK-624 backlog; response model/DTO backend đã trả `PENDING`/`entity_write_event_id`.
7. Bản ghi migration checksum/rollback đã cập nhật manifest; cần reviewer/DBA xác nhận khi apply qua `PluginMigrationExecutor` trên môi trường thật.
8. **M-12 Phương án B (đã duyệt CONF 1.3, 2026-12-12):** cấu hình `ack-timeout` > ngân sách retry/DLQ (1800s > ~1055s) + ops replay có kiểm soát + residual hẹp (không thêm `LATE_APPLIED`, không tự `FAILED -> OK`).

**Bước tiếp:** sau khi hoàn tất `TASK-622` (M-12 Phương án B / S-34 / OBS-05), `TASK-623` (S-30 legacy endpoint), `TASK-629` (E2E 3 container thật T21-11/T21-08), QA retest và cập nhật `TR-S21-001` canonical.

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-08 | PM tạo item follow-up sau QA `TR-S21-001` 1.2/BUG-326 và dev R3/TASK-610 residual; trạng thái Blocked, chưa có code | TR-S21-001 1.2; BUG-326 0.1; TASK-610 0.3; TASK-609 0.2 |
| 0.2 | 2026-12-09 | BUG-326 Resolved; Architect chốt Core command plane (DES-ARCH 0.9 §16, DES-DB 0.9, DES-API 1.2 §3.2–3.4); ghi residual strict atomicity (đã duyệt ở bản 0.3 / CONF 1.2); TASK-621 vẫn Blocked, chưa code | DES-ARCH 0.9; DES-DB 0.9; DES-API 1.2; BUG-326 0.4; TR-S21-001 1.3; HANDOFF-S21-019 |
| 0.3 | 2026-12-09 | **Người dùng duyệt residual atomicity** qua phiên chính (điều phối viên chuyển tiếp): `response-first + enqueue idempotent + status/read-repair`; CONF 1.2 bổ sung AC-S21-13; chuyển TASK-621 **In Progress**, triển khai form producer + TASK-622/623; không tuyên bố atomic tuyệt đối | Quyết định điều phối viên chuyển tiếp 2026-12-09; CONF 1.2; DES-ARCH 0.9 §16.10; HANDOFF-S21-020 |
| 0.4 | 2026-12-09 | Developer Package B: form producer OUTBOX/PROXY + status read-repair + migration V1.1.0; target applier employee/catalog + inbox migration; plugin-scope test PostgreSQL thật **PASS 23/23 form, 29/29 employee, 9/9 catalog**; package PASS; chuyển **In Review**, E2E vẫn Blocked bởi TASK-622, không QA Pass/Done | HANDOFF-S21-020 1.0; CONF 1.2; DES-ARCH 0.9 §16; DES-API 1.2 §3.2–3.4; DES-DB 0.9 §10.5–10.7; TASK-623 0.3; evidence logs 27–30 |
| 0.5 | 2026-12-09 | PM đồng bộ DES 0.10/DES-API 1.3/REV 1.5; residual CONF 1.2 giữ đúng phạm vi, **M-12 không gộp**; E2E và auth/field verify target thuộc **HANDOFF-S21-026**; giữ In Review, chưa QA | REV-S21-001 1.5; DES 0.10/1.3; CONF 1.2; HANDOFF-S21-026 |
| 0.6 | 2026-12-09 | QA verdict TR-S21-001 1.4: form 23/23 + employee 39/39 + catalog 18/18 + Core 79/79 non-Kafka + 2/2 Kafka PASS; T21-08/11/15 vẫn Blocked, AC-S21-13 Blocked (TASK-625/626/627 + M-12); giữ **In Review**, không Done/QA Pass | TR-S21-001 1.4; logs `32/33/34/35/36b-qa-s21-1.4-*` |
| 0.7 | 2026-12-12 | PM đóng M-14 + đồng bộ `CONF-S21-001` 1.3 (A1 M-12 Phương án B, A3 S-30 target legacy, E2E 3 container qua TASK-629); trỏ DES 0.12/1.4; giữ In Review chờ E2E/QA | CONF-S21-001 1.3; HANDOFF-S21-028; REV-S21-001 1.5 |
| 0.8 | 2026-12-14 | Developer W5-A (HANDOFF-S21-034) đối soát W4-B: T21-11 **FAIL** (`employee.cross_plugin_inbox.get` — `column t.id does not exist`; retry 4; form `PENDING`), T21-08 **Missing**, T21-15 **Missing**; Q13 PASS; W4-A 159/159 PASS; W5-A DIRECT 9/9 pool thật (document-template 0/6 RLS finding); giữ **In Review**, không Done/QA Pass | HANDOFF-S21-034; `S21-033_11`, `S21-033_12`, `S21-034_03`, `S21-034_06` |
