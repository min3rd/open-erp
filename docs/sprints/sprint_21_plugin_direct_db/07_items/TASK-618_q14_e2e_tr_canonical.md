# TASK-618 — Q14 E2E/security evidence + TR canonical

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-618 / Task / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Severity / trạng thái | **High** / **Done (QA TR-S21-001 3.0 PASS sign-off 2026-12-15; PM DoD REV-S21-002 5.0 CLOSED 2026-12-15)** — Q14 E2E + một TR canonical; TR-S21-001 3.0 duy nhất (19 AC Pass / 1 N/A); AC-S21-17 Pass |
| Owner/agent / reviewer | `sdlc-qa` / `sdlc-pm` + QA/reviewer độc lập |
| Cập nhật / input version | 2026-12-12 / [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) **1.3**; [SOL-S21-001](../05_solutions/01_SOL-S21-001_plugin_direct_db_solution.md) 1.0; [ADR-S21-001](../05_solutions/02_ADR-S21-001_plugin_db_access_model.md) 0.9; [ADR-S21-002](../05_solutions/03_ADR-S21-002_credential_migration_ownership.md) 0.8; [ADR-S21-003](../05_solutions/04_ADR-S21-003_protocol_disposition_rule_amendment.md) 1.2; [DES-ARCH](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) 0.12; [DES-DB](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) 0.12; [DES-API](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) 1.4; [DES-UI](../06_designs/ui/01_DES-UI-S21-001_plugin_db_admin_ui.md) 0.8 (N/A) |
| depends_on / blocks / parent | TASK-599…TASK-630; dev handoff / Sprint DoD, customer acceptance / FEAT-74 |
| Write scope / baseline | `docs/sprints/.../08_testing/01_TP-S21-001_*.md`, `02_TR-S21-001_*.md`, `08_testing/evidence/**` / `develop` `86198b68` + working tree Sprint 21 docs 0.6/0.7; Design ready `REV-S21-001` 1.3 PASS + PM gate 2026-12-08 |

## 1. Mục tiêu và scope

Lập TP và một TR canonical; E2E PostgreSQL/Redis thật, cross-tenant/plugin, DDL denial, credential leak, backup/restore/proof, dual-mode/regression; nhúng ảnh/log nghiệm thu; map AC-S21-01…17.

## 2. AC và truy vết

| AC | Kịch bản/điều kiện | Design/version | Test/evidence |
| :--- | :--- | :--- | :--- |
| AC-S21-17 | Theo CONF 1.1; chi tiết tại mục 1 và design link | CONF 1.1; DES-DB 0.7 / ADR-002 0.7 / DES-ARCH-API 0.6 | Not Run |

## 3. Các thao tác

- [x] Lập TP-S21-001 flow E2E/TC/môi trường/dữ liệu/điều kiện.
- [x] Chạy flow; cập nhật một TR-S21-001 canonical, tăng version, giữ Fail/Blocked.
- [x] Nhúng ảnh/log nghiệm thu; bug riêng; không TR thứ hai; không sign-off khi Critical/High.

## 4. Tiêu chí và kiểm chứng

- [x] Đáp ứng AC/thiết kế hiện hành, có diff và docs liên quan.
- [x] Backend test trên PostgreSQL/Redis thật, không H2/mock; frontend không viết `.spec.ts`.
- [x] Tenant isolation, 4 khuôn mẫu API, i18n/Zero-Emoji/stable ID nếu có UI.
- [ ] Reviewer/QA xác nhận; phần N/A ghi lý do — QA verdict **FAIL/Blocked**, chưa Pass.

| Kiểm tra / baseline / môi trường | Kết quả | Evidence |
| :--- | :--- | :--- |
| Build/test/script theo mục 3 | **Executed** | 227 lượt test PASS trước + 32 lượt retest BUG-326 PASS (tổng 259 lượt, 202 unique); SQL Wave1/Package E/S-26 PASS; browser desktop/mobile; xem TR 1.3 |

## 5. Bàn giao và lịch sử

Files đổi, kiểm tra đã/chưa chạy, rủi ro/blocker, người nhận, bước tiếp. Chỉ Done khi reviewer/QA xác nhận; không tự chuyển Done từ build PASS.

### 5.1. Kết quả QA lần 1 (2026-12-08, TR 1.2)

- **Output:** `08_testing/01_TP-S21-001_plugin_direct_db_qa_plan.md` 1.0; `08_testing/02_TR-S21-001_plugin_direct_db_qa.md` **1.2** (TR canonical duy nhất); 13 ảnh PNG thật trong `08_testing/evidence/screens/`; 19 log trong `08_testing/evidence/logs/`; bug `07_items/BUG-326_cross_plugin_write_fanout_identity_spoof.md` (**High, Open**).
- **Môi trường:** PostgreSQL 16.16, Redis 7.2, Kafka 7.6.0 thật; không H2/mock; backend compile PASS; 9/9 plugin package PASS; CLI 15/15; `check-docs` 1860 link/0 error.
- **Kết quả:** **227 lượt test PASS** (154 lần đầu + 57 R3 + 16 migration; unique 202), 0 failure/error/skip; SQL Wave1 S21A01–A16 PASS, Package E PASS, S-26 PASS; 7 flow (5 Pass, 2 Blocked); AC **9 Pass / 7 Blocked / 0 Fail / 1 Not Run (N/A UI)**.
- **Blocked chính:** AC-S21-04/06/09/11/12/13/14 — 9 plugin runtime DIRECT/shadow, form outbox, bỏ gRPC/Proxy, backup/health phía plugin, metric/alert, Core-read log audit, upgrade/backup E2E. TASK-609/612 **In Review** (retirement gate + regression PASS; runtime còn Blocked); TASK-611 **In Review** (manifest/config PASS; runtime Blocked); TASK-621 **Blocked** (form producer/target consumer); TASK-610 form client vẫn dùng Proxy.
- **Verdict QA:** **FAIL — Blocked; không sign-off** (BUG-326 High mở). Không tuyên bố DoD/Closure.
- **Việc tiếp:** PM/Dev xử lý BUG-326 và mở các Blocked; QA retest cập nhật **cùng TR-S21-001**, tăng version; giữ lịch sử 1.0.

### 5.2. Retest BUG-326 (2026-12-09, TR 1.3)

- **Output:** `08_testing/02_TR-S21-001_plugin_direct_db_qa.md` **1.3** (vẫn là TR canonical duy nhất); log mới `19-bug326-retest.log`, `20-bug326-kafka-retest.log` (first-run fail do backlog topic), `21-bug326-kafka-retest-clean.log`, `23-check-docs-after-bug326-retest.log`.
- **Kết quả:** `CrossPluginWriteInternalResourceTest` 14/14 + `CrossPluginWriteOutboxTest` 7/7 + `CrossPluginWriteConsumerTest` 9/9 = **30/30 PASS**; `CrossPluginWriteKafkaTest` 1/1 + `CrossPluginWriteOutboxDisabledTest` 1/1 = **2/2 PASS** sau khi làm sạch topic; PostgreSQL 16.16/Redis 7.2/Kafka 7.6.0 thật, không H2/mock.
- **Hành vi:** fanout token (không/kèm JWT) → 403 `_FANOUT_FORBIDDEN`; `X-Tenant-Id`/`X-Plugin-Key` lệch JWT → 403 `_TENANT_MISMATCH`/`_SOURCE_MISMATCH`; audit `REQUEST_DENIED`/`FAILED`/`decision=DENY` đúng identity JWT (fanout-only: tenant null/plugin `unauthenticated`); không outbox/settlement cho tenant giả; success response unchanged.
- **BUG-326:** **Resolved** ngày 2026-12-09. Còn OBS-05 (401 codes/HANDOFF-S21-017 alignment chưa có trong working tree) và OBS-06 (thứ tự fanout vs ADR/DES), OBS-07 (Kafka test isolation) — PM/Architect đối soát.
- **Verdict QA:** vẫn **FAIL — Blocked; không sign-off, không Done** vì AC-S21-04/06/09/11/12/13/14 Blocked và TASK-611/621 runtime chưa đủ.

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-08 | PM tạo item sau Design ready; giao Developer/QA theo dependency | READ-S21-001 1.3; CONF 1.1; DES-DB 0.7 |
| 0.2 | 2026-12-08 | QA bàn giao TP/TR 1.0 + evidence + BUG-326 High; verdict FAIL/Blocked; chuyển In Review (không Done) | HANDOFF-S21-013 1.0; TR-S21-001 1.0; BUG-326 0.1 |
| 0.3 | 2026-12-08 | QA cập nhật TR **1.1**: R3 TASK-609/612 In Review, rerun 57 test PASS; TASK-611/621 vẫn Blocked; verdict vẫn FAIL/Blocked, BUG-326 High Open | TR-S21-001 1.1; TASK-609 0.2; TASK-612 0.2; TASK-621 0.1 |
| 0.4 | 2026-12-08 | QA cập nhật TR **1.2**: rerun migration lifecycle 16/16 PASS; tổng 227 lượt test; AC-S21-06/F-03 cập nhật; verdict vẫn FAIL/Blocked | TR-S21-001 1.2; `18-migration-lifecycle.log` |
| 0.5 | 2026-12-09 | QA cập nhật TR **1.3**: retest BUG-326 30/30 core + 2/2 Kafka/OutboxDisabled PASS; BUG-326 Resolved; OBS-05/06/07 ghi nhận; vẫn **In Review, không Done** vì 7 AC Blocked/runtime và QA không sign-off | HANDOFF-S21-018 1.0; TR-S21-001 1.3; BUG-326 0.4; logs 19/20/21 |
