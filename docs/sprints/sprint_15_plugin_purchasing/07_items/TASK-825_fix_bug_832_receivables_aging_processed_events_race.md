# [TASK-825] Fix BUG-832 — idempotent/concurrency-safe `CrmSlaService.evaluateReceivables` / `crm_processed_events`

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `TASK-825` / Task carry-over fix (Sprint 15 theo dõi hiện hành; **nguồn Sprint 14** `BUG-832`) / Sprint 15 — `sprint_15_plugin_purchasing` |
| GitHub Issue | #215 (https://github.com/min3rd/open-erp/issues/215) |
| Severity / trạng thái | **Medium** / **Done — QA verified vòng 11 (2026-12-28, baseline `0f9a9ed0`, `TR-S14-001` 1.12; PM verified 2026-12-28; GitHub #215 Closed; PR #221 open)**; lịch sử: Done — QA retest vòng 10 Verified, In Progress — dispatched `sdlc-architect` + `sdlc-developer` (2026-12-28) |
| Owner/agent / reviewer | `sdlc-architect` (design idempotency) + `sdlc-developer` (code/test) / `sdlc-qa` (retest đồng thời + regression) |
| Cập nhật / baseline | 2026-12-28 / nhánh `fix/sprint-14-carryover-bugs` từ `origin/develop` `a74c95c6`; nguồn `BUG-832` Sprint 14 |
| depends_on / blocks / parent | depends_on `BUG-832`; blocks đóng `BUG-832` (#213) / parent: carry-over Sprint 15 §6 `READ-S15-001` |
| Input / liaison | [`BUG-832`](../../sprint_14_plugin_crm/07_items/BUG-832_crm_receivables_aging_race_processed_events_500.md); `CrmSlaService.evaluateReceivables`; `CrmAuditService.recordProcessedEvent`; `CrmProcessedEvent`; `uq_crm_processed_events`; `TR-S14-001` 1.5/1.6 `OBS-03` |
| Write scope | `sdlc-architect`: `ADR-S14-002`/`DES-API-S14-001` liên quan nếu cần + `TASK-825`/`BUG-832`; `sdlc-developer`: `plugins/crm/src/main/java/**` (`CrmSlaService`, `CrmAuditService`, repository/entity liên quan nếu cần), test CRM mới dưới `plugins/crm/src/test/java/**`; **không** sửa migration cũ tùy tiện, AGENTS/rules/`.spec.ts`/TR/QA evidence |

## 1. Mục tiêu và scope

- Loại bỏ race `uq_crm_processed_events` khi 2 request đồng thời gọi `aging/summary` + `aging/customers` lần đầu trên tenant có khoản quá hạn: cả hai trả 200, 0 duplicate-key/500, 0 `console.error`.
- Đảm bảo `evaluateReceivables` idempotent/atomic theo tenant/account/event (không phát sinh notification/outbox trùng; dữ liệu SLA/receivable không đổi); giữ hành vi hiện hữu khi gọi tuần tự.
- Không thay đổi API contract/schema ngoài phạm vi cần thiết; nếu cần thay đổi DB, Architect chốt phương án an toàn (migration mới, RLS/Entity Registry nếu áp dụng).

## 2. Các thao tác

- [ ] Architect chốt cơ chế idempotent/concurrency-safe (ví dụ khóa pessimistic theo account/tenant trước khi kiểm `firstTime` hoặc cơ chế DB phù hợp rule không string-SQL) và cập nhật design liên quan.
- [ ] Developer triển khai fix + test đồng thời thật (parallel `aging/summary` + `aging/customers`) trên PostgreSQL 16/Redis 7, kiểm 0 duplicate-key/500, outbox/processed event không trùng; regression test CRM.
- [ ] Cập nhật lịch sử `BUG-832`/`TASK-825`; bàn giao QA.
- [ ] QA retest (parallel nhiều lần + reload + API 200; browser 0 `console.error`) và cập nhật TR canonical; chỉ đóng Issue #213/#215 sau QA Verified.

## 3. Tiêu chí và kiểm chứng

- [ ] Gọi song song `aging/summary` + `aging/customers` (nhiều lần, account quá hạn) → tất cả 200; 0 log duplicate key; 0 `console.error`; reload vẫn 200.
- [ ] Notification/outbox `crm.receivable.overdue` không bị nhân đôi; `crm_processed_events` đúng 1 bản ghi/event.
- [ ] Backend tests PostgreSQL 16 + Redis 7 thật, DB/Redis riêng, không H2/mock; regression CRM pass.

## 4. Bàn giao và lịch sử

- **Dispatch 2026-12-28:** `sdlc-architect` + `sdlc-developer`; baseline `a74c95c6`.
- **Trạng thái:** **Done — QA retest vòng 10 Verified (2026-12-28, baseline `c6d55568`, `TR-S14-001` 1.11; PM verified 2026-12-28; GitHub Closed; PR #221 open)**; lịch sử: In Progress — dispatched `sdlc-architect` + `sdlc-developer` (2026-12-28)

## 5. QA retest vòng 10 (2026-12-28)

- QA retest vòng 10 **Verified** (2026-12-28, `TR-S14-001` 1.11, baseline `c6d55568`): `CrmSlaService.evaluateReceivables` khóa `CrmAccount` pessimistic; `CrmReceivablesAgingConcurrencyIntegrationTest` 1/1 trong CRM full suite; API live **11/11** — 5 vòng song song + burst 12 request đều 200, processed 2 (1/account), outbox 2 (1/account), dup 0, sequential reload ổn định, 0 duplicate key/ERROR/500 log; browser fresh/warm C/D 200/200, rows 43, 0 app console, 0 duplicate log; cache 9/9 Pass. Evidence `results-api.json`, `results-cache.json`, `results-backend.json`; `TR-S14-001` 1.11 §4.22 R-23; chưa commit/push/đóng GitHub issue (PM xử lý).

## 6. QA retest vòng 11 (2026-12-28)

- QA retest vòng 11 **Verified** (2026-12-28, `TR-S14-001` 1.12, baseline `0f9a9ed0`): CRM source diff 0 từ r10 (`results-backend-carryforward.json`; CRM full 28 class / 102 test kế thừa gồm `CrmReceivablesAgingConcurrencyIntegrationTest` 1/1); API live r11 **11/11** — fixture mới A/B (`SO-00103`/`SO-00104`), **5 vòng song song** (burst vòng 5; 12 request) đều 200, ~305ms trung bình, `processed=2` (1/account), outbox=2 (1/account), dup=0, sequential reload 4×200 ổn định, backend log 57 dòng `duplicateKey=0 errors=0`; browser cache fresh/warm G/H (`SO-00111`/`SO-00112`): parallel aging 200/200 rows 51, h1=1, overflow 0, 0 app console, processed 2/outbox 2/dup 0, log 36 dòng dup 0; warm reload 200/200 footer visible; persistent orders DCL 110ms; cache **9/9**. Evidence `results-api.json`, `results-cache.json`, `results-backend-carryforward.json`; `TR-S14-001` 1.12 §4.23 R-30; chưa commit/push/đóng GitHub issue (PM xử lý).
