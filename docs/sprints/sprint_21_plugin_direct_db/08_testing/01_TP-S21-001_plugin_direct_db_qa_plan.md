# TP-S21-001 — Kế hoạch kiểm thử Sprint 21: Plugin tự kết nối CSDL

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TP-S21-001 / Test Plan / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Trạng thái / phiên bản / cập nhật | **Executed — 1.0** / 1.0 / 2026-12-08 |
| Owner / tester | `sdlc-qa` / QA chạy độc lập trên baseline `develop` `86198b68` + working tree |
| Baseline | `develop` `86198b68` + working tree Sprint 21 (chưa commit); PostgreSQL 16.16, Redis 7.2, Kafka 7.6.0; web onprem image `openerp-web-onprem:1.0.0` |
| Input | [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) 1.1; [SOL-S21-001](../05_solutions/01_SOL-S21-001_plugin_direct_db_solution.md) 0.8; ADR-S21-001/002/003 0.8; DES-ARCH/DB/API/UI 0.8; [REV-S21-001](../09_review/01_REV-S21-001_independent_design_review.md) 1.3; 32 item `07_items/`; dev handoff 007/008/010/011/012/014 |
| Output | `02_TR-S21-001_plugin_direct_db_qa.md` (TR canonical duy nhất); evidence `08_testing/evidence/**`; bug `07_items/BUG-326…` |
| Đọc trước / đọc tiếp | CONF 1.1 §3/§4 / TR-S21-001; PM DoD `REV-S21-002` |

## 1. Mục tiêu và phạm vi

Kiểm chứng trên **PostgreSQL 16.16, Redis 7.2 và Kafka 7.6.0 thật** (không H2/mock DB) rằng Sprint 21 đáp ứng AC-S21-01…17: credential per `(tenant, plugin)`; DIRECT query/write trong schema riêng; cô lập chéo tenant/plugin; GUC spoof bị vô hiệu; runtime không DDL; injection bị chặn; quota/timeout; migration/checksum/lock/rollback; backup/restore/proof/health Q13; dual-mode GATEWAY/DIRECT/SHADOW_READ + Kafka/outbox; tài liệu/rule; và bằng chứng Q14.

**Ngoài phạm vi:** không có UI plugin DB trong Sprint 21 (DES-UI 0.8 N/A); browser regression chỉ kiểm Web/Mobile hiện hữu, không tạo ảnh cho chức năng Sprint 21 không có. Không kiểm MongoDB/Redis direct, không thay đổi scope/AC, không sửa code/design/confirmation/rules.

## 2. Môi trường và baseline

| Hạng mục | Giá trị thực tế |
| :--- | :--- |
| OS / toolchain | Windows 10 Pro 19045; JDK 21.0.12.1 (Temurin); Maven 3.9.12; Node 24.15.0 |
| PostgreSQL | Container `openerp-postgres-primary`, image `postgres:16-alpine`, server 16.16, host `localhost:5432` |
| Redis | Container `openerp-redis`, image `redis:7.2-alpine`, host `localhost:6379` |
| Kafka | Container `openerp-kafka`, image `confluentinc/cp-kafka:7.6.0`, host `localhost:9092` |
| DB kiểm thử | `openerp_test` (shared test DB, Flyway V11.0.3); DB disposable `openerp_test_s21`, `openerp_test_s21e`, `openerp_test_s21f`, `s21_dev_g`, `s21_dev_s26`, `sdk_s21_*` do test/harness tạo và xóa |
| Web/Mobile | Container `openerp-onprem-web` (`openerp-web-onprem:1.0.0`, port 8080) + `openerp-onprem-backend` (`openerp-backend-onprem:1.0.0`); browser agent-browser/Chrome headless; desktop 1440×900, mobile 390×844 |
| Tài khoản | Tenant admin `admin@example.com` trên onprem web (password đọc từ runtime secret, không ghi vào TR/log); plugin service token do `JwtTokenService` sinh trong test |
| Baseline git | `86198b68da7e709cc3ff4e999d365e0403bba03c`; working tree Sprint 21 chưa commit — ghi nhận đúng trạng thái |
| Cấm | Không H2/in-memory/mock DB; không `.spec.ts` frontend |

## 3. Dữ liệu kiểm thử

| Fixture | Mô tả | Dùng cho |
| :--- | :--- | :--- |
| Tenant/plugin disposable | `PluginDbTestFixture`/`S21gTestDatabase`/`SdkTestDatabase` tạo tenant UUID, `plugin_catalog`, `tenant_plugins ACTIVE`, schema `tenant_<id8>_<plugin>`, role `<schema>_app/_owner/_backup`, reader, login `pdb_*`; cleanup cuối test | FLOW-01/02/04 |
| Tenant A/B SQL | `tenant_aaaaaaaa_*` / `tenant_bbbbbbbb_*` trong DB disposable Package E | FLOW-02 |
| Migration fixtures | `plugin_schema_history`, `plugin_migration_run`, manifest migration + checksum/rollback | FLOW-03 |
| Backup/restore fixtures | Artifact filesystem `backup.dump` + `manifest.json`, backup key/attestation, drill DB `s21g_drill_*` pre-provisioned, contract view `api_*_v` | FLOW-04 |
| Kafka fixtures | `event_outbox`, `event_consumer_retry`, cross-plugin write event, consumer target test handler | FLOW-05 |
| Browser fixtures | 9 plugin đã cài trên onprem tenant `Open ERP`; không tạo dữ liệu nghiệp vụ mới | FLOW-07 |

## 4. Điều kiện vào/ra

**Entry:** Design ready READY (`REV-S21-001` 1.3 PASS); 32 item tồn tại; dev handoff 007/008/010/011/012/014 có baseline/actual; PostgreSQL/Redis/Kafka thật sẵn sàng; web onprem healthy.

**Exit (QA):** tất cả AC có kết quả Pass/Fail/Blocked/Not Run kèm evidence; 0 Critical/High mở mới được QA Pass; TP + đúng một TR canonical + ảnh nhúng; bug Critical/High tách file; TASK-618 cập nhật; không tuyên bố DoD/Closure.

## 5. Luồng kiểm thử end-to-end

| Flow | Actor / mục tiêu | Phạm vi | AC |
| :--- | :--- | :--- | :--- |
| F-01 | Plugin runtime / nhận credential, mở kết nối, đọc-ghi dữ liệu của mình, bị thu hồi thì không kết nối mới | issue → DBA settings → ACTIVE → DIRECT SELECT/INSERT → revoke → login fail; no-store; secret không plaintext/log | AC-S21-01/05/08/17 |
| F-02 | Plugin tenant A / không đọc-ghi được tenant B, không DDL, không injection, không vượt quota/timeout | cross-tenant, cross-plugin, GUC spoof, base table Core, contract view, DDL, prepared statement, pool/statement timeout | AC-S21-02/03/04/07/08/09 |
| F-03 | Platform/Core / sở hữu schema/role/migration, một writer, checksum/rollback, proof gate trước DDL phá hủy | provisioner→migrator→owner, checksum mismatch, advisory lock, rollback file, destructive proof | AC-S21-06/07 |
| F-04 | Plugin team + ops / backup, verify proof, restore drill, production restore có contract view, health aggregate | backup run → verifier HEAD/checksum/key → token → gate; drill `--role --schema` no `--clean`; production drop/reprovision `api_*_v` + re-grant; health stale/spoof | AC-S21-11/14 |
| F-05 | Ops/plugin / dual-mode và event async | GATEWAY/DIRECT/SHADOW_READ, kill switch, shadow fallback, outbox → Kafka → consumer → applied/failed/DLQ; 9 plugin package/CLI rollout preflight | AC-S21-13 |
| F-06 | PM/Dev/QA / tài liệu và rule | ADR-003 Accepted, AGENTS #24/§2.7, developer/deployment guide, check-docs | AC-S21-15 |
| F-07 | Tenant admin / regression Web desktop + Mobile emulation | login → dashboard → plugin list/filter/detail → F5/Back/Forward → theme light/dark/system → i18n vi/en → menu/touch/overflow; 0 console.error | AC-S21-16 (N/A cho UI Sprint 21) |

## 6. Ma trận test case

| TC | Flow | Mô tả | Mức | Kết quả dự kiến |
| :--- | :--- | :--- | :--- | :--- |
| TC-S21-01 | F-01 | Issue credential trước DBA settings → 503 `PLUGIN_DB_LOG_SETTINGS_PENDING`; role NOLOGIN; audit | Bắt buộc | Pass/Fail |
| TC-S21-02 | F-01 | DBA settings APPLIED → issue descriptor 1.0; login role; `Cache-Control: no-store`; secret redacted | Bắt buộc | Pass/Fail |
| TC-S21-03 | F-01 | DIRECT SELECT/INSERT trong schema; `current_schema`/`search_path` đúng | Bắt buộc | Pass/Fail |
| TC-S21-04 | F-01 | Revoke → secret xóa, role NOLOGIN/terminate, kết nối mới fail; cross-tenant revoke 404 | Bắt buộc | Pass/Fail |
| TC-S21-05 | F-01 | Rotation tạo generation mới; generation cũ ROTATING/grace; audit ROTATE; secret khác | Bắt buộc | Pass/Fail |
| TC-S21-06 | F-02 | Tenant A không đọc/ghi tenant B; `SET app.current_tenant_id` spoof vô hiệu | Bắt buộc | Pass/Fail |
| TC-S21-07 | F-02 | Plugin role không đọc base table Core/control plane/schema plugin khác; `SET ROLE`/`SET SESSION AUTHORIZATION` denied | Bắt buộc | Pass/Fail |
| TC-S21-08 | F-02 | DDL `CREATE/DROP/ALTER` bị `42501`; runtime không DDL | Bắt buộc | Pass/Fail |
| TC-S21-09 | F-02 | Prepared statement với `' OR 1=1 --` không đổi kết quả; row limit/timeout/quota | Bắt buộc | Pass/Fail |
| TC-S21-10 | F-02 | Contract view `security_barrier`, owner `openerp_meta`, grant consumer `_app`, revoke, rotation stable, cross-tenant 0 row | Bắt buộc | Pass/Fail |
| TC-S21-11 | F-03 | Provisioner login → migrator → owner; role attributes; schema guard; audit riêng transaction | Bắt buộc | Pass/Fail |
| TC-S21-12 | F-03 | Checksum mismatch/version trùng; advisory lock timeout; rollback file/checksum; destructive thiếu proof fail-closed | Bắt buộc | Pass/Fail |
| TC-S21-13 | F-04 | Backup complete/verify; fake checksum/metadata; token one-time/expired/scope; key revoke; fingerprint/stale/retention | Bắt buộc | Pass/Fail |
| TC-S21-14 | F-04 | Drill pre-provisioned `--role=<owner> --schema` không `--clean`; 4 row; owner/fingerprint; DROP ROLE rc=0; DB thiếu `3D000`→`_DRILL_UNAVAILABLE` | Bắt buộc | Pass/Fail |
| TC-S21-15 | F-04 | Production restore có `api_*_v`: drop/reprovision view owner `openerp_meta`, re-grant ACL, 4 row, schema OID unchanged | Bắt buộc | Pass/Fail |
| TC-S21-16 | F-04 | Health fresh→UP, stale→UNKNOWN, tenant spoof không ghi đè, stale report 409 | Bắt buộc | Pass/Fail |
| TC-S21-17 | F-05 | Facade GATEWAY/DIRECT/SHADOW_READ, kill switch, shadow mismatch/fallback, write chỉ gateway | Bắt buộc | Pass/Fail |
| TC-S21-18 | F-05 | Outbox event + consumer idempotent/retry/DLQ; tenant isolation; Kafka broker thật producer/consumer duplicate | Bắt buộc | Pass/Fail |
| TC-S21-19 | F-05 | 9 plugin manifest 2.1 + package; CLI rollout dry-run/guard evidence; runtime DIRECT/shadow | Bắt buộc | Pass/Fail/Blocked |
| TC-S21-20 | F-06 | ADR-003 0.9 Accepted; AGENTS #24/§2.7 đúng text; guide developer/deployment; check-docs 0 error | Bắt buộc | Pass/Fail |
| TC-S21-21 | F-07 | Desktop 1440×900: login→dashboard→plugin list/filter/detail; F5/Back/Forward; light/dark; 0 console.error | Bắt buộc | Pass/Fail |
| TC-S21-22 | F-07 | Mobile 390×844: overflow=0; menu drawer; touch target ≥40px; safe-area; theme; i18n; 0 console.error | Bắt buộc | Pass/Fail |
| TC-S21-23 | F-07 | Stable ID phần tử thuộc luồng Sprint 21: **N/A** (không có UI Sprint 21); ghi nhận ID thiếu ở UI hiện hữu là backlog ngoài scope | Bắt buộc | N/A/Note |

## 7. Truy vết AC → flow → TC

| AC | Flow | TC | AC | Flow | TC |
| :--- | :--- | :--- | :--- | :--- | :--- |
| AC-S21-01 | F-01 | TC-01/02/03 | AC-S21-10 | F-01/02 | TC-03/09 |
| AC-S21-02 | F-02 | TC-06 | AC-S21-11 | F-04 | TC-16 |
| AC-S21-03 | F-02 | TC-07 | AC-S21-12 | F-01/02/03/04 | TC-01/04/05/10/13 |
| AC-S21-04 | F-02 | TC-10/19 | AC-S21-13 | F-05 | TC-17/18/19 |
| AC-S21-05 | F-01 | TC-04/05 | AC-S21-14 | F-04 | TC-13/14/15/16 |
| AC-S21-06 | F-03 | TC-11/12 | AC-S21-15 | F-06 | TC-20 |
| AC-S21-07 | F-02/03 | TC-08/11/12 | AC-S21-16 | F-07 | TC-21/22/23 (N/A UI) |
| AC-S21-08 | F-01/02 | TC-03/09 | AC-S21-17 | F-01…F-07 | Toàn bộ TR + evidence |
| AC-S21-09 | F-02 | TC-09 | | | |

## 8. Rủi ro và giới hạn của kế hoạch

1. **PgBouncer transaction pooling**: chưa có môi trường; Blocked, không tuyên bố Pass (S-03/S-11).
2. **DEDICATED DB, S3/MinIO, KMS/Vault server thật**: chưa có; fail-closed được test, adapter thật Not Run.
3. **9 plugin runtime DIRECT/SHADOW_READ**: phụ thuộc credential control plane + DBA settings + endpoint mode; nếu thiếu → Blocked, không suy diễn Pass từ SDK/package.
4. **Shadow E2E với Core gateway thật**: unit test facade + PG thật; E2E cross-process Not Run nếu không dựng được plugin runtime.
5. **Kafka DLQ topic thật**: outbox/consumer retry/DLQ state test trên PG; publish DLQ ra topic thật chỉ test ở mức Kafka ack/duplicate; ghi rõ.
6. **Browser regression**: onprem web image hiện hữu có cảnh báo `plugin-host`/notification-bell và một số i18n key thô; là baseline hiện hữu ngoài Sprint 21, ghi observation không tạo Pass giả.
7. **Vault/KMS/mTLS/PgBouncer/platform JWT flow** chưa có runtime; Not Run/Blocked.

## 9. Vai trò và lịch

| Vai trò | Trách nhiệm |
| :--- | :--- |
| QA | Lập TP/TR, chạy test PostgreSQL/Redis/Kafka thật, browser regression, evidence, bug, cập nhật TASK-618 |
| Developer | Fix bug High/Medium theo PM; cung cấp runtime direct/backup khi mở Blocked |
| PM | Điều phối retest, quyết định residual, gate DoD; không thay QA sign-off |
| Architect | Xác nhận mô hình auth fanout / contract / backup; cập nhật DESIGN nếu đổi |

Lịch: QA chạy 2026-12-08; retest sau khi Dev/PM xử lý High và mở Blocked; cập nhật **cùng TR canonical**, tăng version.

## 10. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-08 | Lập TP và thực thi lần đầu: 7 flow, 23 TC, ma trận AC-S21-01…17, môi trường PostgreSQL 16.16/Redis 7.2/Kafka 7.6.0, browser desktop/mobile; ghi rõ UI Sprint 21 N/A | HANDOFF-S21-013 1.0; CONF 1.1; REV 1.3; DES/ADR 0.8; dev handoff |
