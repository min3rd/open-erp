# HANDOFF-S21-068 — QA: final retest B1/B2 vào MỘT TR canonical (2.1)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | HANDOFF-S21-068 / Work order output (QA → PM) / Sprint 21 rework |
| Trạng thái / bản / ngày | **Prepared 1.0 / 2026-12-14** — TR canonical đã cập nhật 2.0 → 2.1, chờ PM đối soát |
| Owner / reviewer | `sdlc-qa` / `sdlc-pm` |
| Input | [HANDOFF-S21-066](../07_items/00_HANDOFF-S21-066_dev_grpc_receivers.md) (TASK-646 fix B1/B2); [HANDOFF-S21-067](../07_items/00_HANDOFF-S21-067_dev_task642_scale.md) (TASK-642 scale); [HANDOFF-S21-065](./00_HANDOFF-S21-065_qa_final_retest.md); [TR-S21-001 2.0 → 2.1](./02_TR-S21-001_plugin_direct_db_qa.md); CONF-S21-001 1.4; ADR-S21-004 1.4; REV-S21-003 1.4 PASS |

## 1. TR / baseline / môi trường

- **TR:** `08_testing/02_TR-S21-001_plugin_direct_db_qa.md` — **2.0 → 2.1**, một file duy nhất; lịch sử 1.0–2.0 và verdict từng bản giữ nguyên (§1.0a, §11). Không TR thứ hai.
- **Baseline:** HEAD `931df4fdbd8f46582dd3b85e5920e3b513b9a410`, nhánh `feat/sprint-21-plugin-direct-db`, working tree reopen chưa commit; không commit/push.
- **Hạ tầng thật:** PostgreSQL 16.16 primary + replica (`≈12ms`), Redis 7.2, Kafka 7.6, MinIO; Netty gRPC `forPort(0)` random port (B2 log 58360), HTTP/gRPC test-port 0; DB disposable `openerp_test_s21grpc_doctpl`/`_notif` do test tạo/xoá. Không H2, không `.spec.ts`. Không UI mới → không ảnh mới (giữ ảnh 1.5/1.6).
- **Lệnh QA trực tiếp 2.1:** `bash scripts/qa/s21/s21_grep_evidence.sh /tmp/s21-068-grep` (log copy prefix `S21-068_` vào `evidence/logs/`); `mvn -o -f plugins/pom.xml -pl document-template,in-app-notification -Dtest=DocumentVerifyGrpcReceiverIntegrationTest,NotificationCommandGrpcReceiverIntegrationTest -Dsurefire.failIfNoSpecifiedTests=false test`; `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs <TR>`.

## 2. B1/B2 — CLOSED

| | Trạng thái | Bằng chứng |
| :--- | :--- | :--- |
| **B1** doc-template verify receiver | **Closed** | `DocumentVerifyGrpcService.java` = `@GrpcService extends DocumentVerifyServiceImplBase`, `quarkus-grpc` trong POM (`pom.xml:72`); `DocumentVerifyGrpcReceiverIntegrationTest` **3/3 PASS** (Netty random port, PG thật, snapshot thật, metadata-only identity, 2 negative fail-closed). Core `PublicDocumentVerifyResource` dùng typed `DocumentVerifyServiceGrpc`, **không HttpClient REST hop** |
| **B2** in-app-notification onboarding receiver | **Closed** | `NotificationCommandGrpcService.java` = `@GrpcService extends NotificationCommandServiceImplBase`, `quarkus-grpc` trong POM (`pom.xml:62`); `NotificationCommandGrpcReceiverIntegrationTest` **3/3 PASS** (Netty port 58360, ghi 1 row qua Panache `pu-in-app-notification` trong caller tenant, assert JDBC thật, 2 negative fail-closed). Core `InternalNotificationResource` dùng typed `NotificationCommandServiceGrpc`, **không PII HTTP forward** |

Tổng **6/6 PASS, 0 failure/error/skip, BUILD SUCCESS** — log `S21-068_20261214T154212Z_04_grpc_receiver_tests.log` + 2 surefire XML (3/0/0/0). Log dòng `ERROR ... JTA`/JUL là negative case chủ đích & harness warning, không phải test fail.

## 3. AC-S21-18 — ba con số grep (fresh timestamped set)

`S21-068_20261214T154212Z_*`: **DATA_CALLSITE_COUNT=0**, **LOGICAL_DATA_GROUP_COUNT=0**, **REVIEW_UNCLASSIFIED_COUNT=0** (thêm `STRING_BASED_HIT_COUNT=0`, entity 82/59/82/0). Khớp PM grep; không còn call-site REST dữ liệu kể cả Core→plugin verify/onboarding. Negative 14 case vẫn 405 (B6) → không ép Pass.

## 4. AC-S21-19 / AC-S21-20 — không đổi

- **AC-S21-19 = Blocked:** live PU PoC V-S21-98/99 chưa chạy; executor là fixed bound-statement catalog theo ADR 1.4 (a), không tuyên bố mọi query compile-time checked. Receiver B1/B2 dùng Panache nhưng không thay PoC executor.
- **AC-S21-20 = KHÔNG:** TASK-642 đo thật N=1/2/4 = **3.77/1.98/3.48 rps** (p95 74/180/87ms, error 0) nhưng là **health-probe `/q/health`**, không tăng theo N (client-bound); consumer **53.25 → 90.42 events/s** dùng record synthetic → **idempotency inbox NOT exercised**; **business-path load + cross-tenant-on-4-replica + idempotency-event assertions NOT done**; O-R21-05 pending. 2 cache đã sang Redis (`ScaleRedisSharedStateTest` 4/4, `KioskSecurityServiceTest` 5/5). Không đổi KHÔNG → CÓ, không bịa số.

## 5. Bug / blocker mở

- **0 bug sản phẩm Critical/High mở.** BUG-326/327/328/329 giữ Resolved; B1/B2 đã Closed; không defect mới; QA không cấp BUG ID.
- **4 blocker Medium còn mở, có owner:** B3 public verify response shape (thiếu `source_status`/`issued_at`/`masked_fields`/`warnings`); B4 gRPC `usePlaintext()` chưa mTLS; B5 replica lag harness insert-trước-pause; B6 negative 405 thay 404/410. Không tự đóng.

## 6. check-docs

`node .agents/skills/sdlc-workflow/scripts/check-docs.mjs <TR>` → **exit 0, `errors: []`**.

## 7. Verdict + rủi ro + việc tiếp theo

- **Verdict: FAIL — Blocked, KHÔNG QA sign-off (2.1).** Lý do: **0 Critical/High mở nhưng 2 AC chưa thỏa mãn (19 Blocked, 20 KHÔNG)** → sprint **không signable** (`all AC Pass/NA` không thỏa). Không ký thay PM DoD/khách hàng; CONF 1.4 vẫn `Reopened — pending re-approval`.
- **Rủi ro/giới hạn:** live PU PoC; business-path scale + cross-tenant + idempotency event; B3/B4/B5/B6; deviation `exclude-types` legacy class (HANDOFF-066 §3.1); ledger assertion bỏ do side-effect; regression 1.5/1.6 dùng lại; PgBouncer/DEDICATED/HPA/encryption at-rest residual.
- **Việc tiếp theo (PM):** đối soát B1/B2 Closed + deviation exclude-types; giữ AC-S21-19 Blocked tới V-S21-98/99; chốt O-R21-05 + TASK-642 (business-path load, cross-tenant assert, consumer idempotency trước khi đổi CÓ); phán quyết B3/B4/B5/B6 + scope re-approval; QA retest cùng TR (tăng version) khi có fix — không tạo TR thứ hai.
- **Evidence logs:** `08_testing/evidence/logs/S21-068_*` bị `.gitignore` ẩn; PM cần `git add -f` nếu muốn commit (cùng cách HANDOFF-063b). QA không commit/push.

## Lịch sử

| Bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-14 | Final retest B1/B2; TR 2.0 → 2.1; B1/B2 Closed; grep 0/0/0; AC-19 Blocked, AC-20 KHÔNG; 0 Critical/High; check-docs exit 0; FAIL/Blocked no sign-off | `sdlc-qa` theo HANDOFF-066/067; baseline `931df4fd` |
