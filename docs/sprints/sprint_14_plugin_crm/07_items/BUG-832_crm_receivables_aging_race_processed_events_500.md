# [BUG-832] Race `CrmSlaService.evaluateReceivables` ghi trùng `crm_processed_events` khi mở Receivables lần đầu → HTTP 500 `aging/customers` + 1 `console.error` (`OBS-03`, Medium)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `BUG-832` / Bug đồng thời–idempotency SLA/Receivables (`OBS-03`) / Sprint 14 — `sprint_14_plugin_crm` (2026-12-23 phát hiện; PM cấp ID 2026-12-28) |
| Severity / trạng thái | **Medium** / **In Progress — carry-over fix Sprint 15 (`TASK-825`, #215); trước đó Open — Deferred theo PM decision 2026-12-28** (owner `sdlc-architect` + `sdlc-developer`; đích **Sprint 15 backlog + Architect**; workaround **reload** lần 2 trả 200; backend code không đổi từ `a275a6cd`; QA phát hiện trong QA retest vòng 5 `TR-S14-001` 1.5) |
| Reporter / owner-agent / reviewer | `sdlc-qa` (QA retest vòng 5, `OBS-03`) / `sdlc-developer` (khi fix ở Sprint 15) / `sdlc-qa` retest cùng `TR-S14-001`; PM decision 2026-12-28 |
| Cập nhật / baseline / môi trường | 2026-12-23 (phát hiện) / 2026-12-28 (PM cấp ID/quyết định) / `origin/develop` `71fb4c78` (local `82a09249`, tree trùng `fcd2ad9b`); web image `a11a8a7c188c`, backend image `552c856d2e11` (không đổi từ `a275a6cd`); PostgreSQL 16 + Redis 7 thật, stack QA local; token `c7c511cb9cb9192e` |
| Input / dependency / write scope | `TR-S14-001` 1.5 §1/§5/§8 `OBS-03`; `CONF-S14-001` 3.0 `AC-13`, `AC-20`, `AC-33`; `DES-DB-S14-001` 1.2 (`crm_processed_events` append-only/unique `(tenant_id, event_id)`); write scope khi fix (Sprint 15): `plugins/crm/src/main/java/com/vn9melody/openerp/plugins/crm/service/CrmSlaService.java`, `CrmReceivableService.java`/outbox handler liên quan, test PostgreSQL/Redis thật; không sửa migration cũ/AGENTS/rules/`.spec.ts` |
| GitHub Issue | #213 (https://github.com/min3rd/open-erp/issues/213) — tạo bổ sung 2026-12-28 theo `core_sdlc.md` §3.1 |

## 1. Hiện tượng và hệ quả

Trên baseline `71fb4c78` (backend code không đổi từ `a275a6cd`), khi `TENANT_ADMIN` mở `/settings/apps/crm/receivables` lần đầu trên tenant có khoản quá hạn, UI gọi song song `GET /api/v1/crm/receivables/aging/summary` và `GET /api/v1/crm/receivables/aging/customers`. `CrmSlaService.evaluateReceivables` (gọi trong luồng aging) ghi `crm_processed_events` cho cùng event; hai request đồng thời vi phạm unique constraint `uq_crm_processed_events` → một request trả **HTTP 500** `aging/customers` + **1 `console.error`**; reload trả 200. Backend log ghi `duplicate key value violates unique constraint "uq_crm_processed_events"` và rollback commit.

Hệ quả: vi phạm tạm thời bất biến 0 `console.error`/không HTTP 500 ở một màn nghiệp vụ (Receivables/AR Aging), có workaround reload; không mất dữ liệu, không rò rỉ tenant/scope, không chặn thao tác khác. Đây là lỗi race/idempotency có sẵn từ trước r4, phát hiện ở QA retest r5, ngoài phạm vi `TASK-819` (PR #190 chỉ sửa UI permission gating workflow + role badge i18n).

## 2. Tái hiện (theo `TR-S14-001` 1.5 §5/§8)

1. Tenant QA có ít nhất một khoản receivable quá hạn; đăng nhập `TENANT_ADMIN`.
2. Mở `/settings/apps/crm/receivables` lần đầu (fresh cache/session) để UI gọi song song `aging/summary` + `aging/customers`.
3. Quan sát network/console/backend log: `aging/customers` có thể trả 500 `Internal Server Error` + 1 `console.error`; backend log `uq_crm_processed_events`.
4. Reload lại route → 200 bình thường.

Tái hiện có kiểm soát (r5): tạo 2 account/đơn quá hạn mới `SO-00049`/`SO-00050` (`expected_delivery_date=2026-12-20`, DELIVERED) rồi gọi song song `aging/summary` + `aging/customers`; backend log ghi thêm 2 lần vi phạm `uq_crm_processed_events`/rollback commit (06:46:56Z, 06:47:01Z; lần này HTTP trả 200 do lỗi phát sinh lúc commit).

## 3. Actual và expected

- **Actual:** `GET /api/v1/crm/receivables/aging/customers?page=0&size=100&sort=account_code&direction=asc` → HTTP 500 (06:44:15Z) + 1 `console.error` khi `aging/summary` chạy song song lần đầu có khoản quá hạn; backend `duplicate key value violates unique constraint "uq_crm_processed_events"` trong `CrmSlaService.evaluateReceivables`/`CrmReceivableService.agingCustomers`; reload 200.
- **Expected:** `evaluateReceivables` idempotent dưới gọi đồng thời (ví dụ `INSERT ... ON CONFLICT DO NOTHING`/xử lý unique violation theo event, hoặc serialize theo tenant/khóa advisory), cả hai request trả 200, 0 `console.error`, 0 duplicate-key log; dữ liệu SLA/receivable không đổi.
- **Evidence (r5, không commit `.tmp`):** `.tmp/qa-s14-r5/results-cache-r5-receivables-500.json`, `results-obs03-repro.json`, `logs/repro-obs03b.log`; backend log container `uq_crm_processed_events`; tham chiếu trong `TR-S14-001` 1.5 §5 OBS-03, §6.2, §8.

## 4. Sửa và re-test

| Lần / baseline / môi trường / lệnh-bước | Actual / expected | Kết quả | Evidence / QA / ngày |
| :--- | :--- | :--- | :--- |
| Phát hiện — `TR-S14-001` 1.5 `OBS-03` trên `origin/develop` `71fb4c78` (local `82a09249`), web `a11a8a7c188c`/backend `552c856d2e11`, token `c7c511cb9cb9192e`, stack QA local | Mở Receivables lần đầu có khoản quá hạn: `aging/customers` 500 + 1 `console.error` (race `uq_crm_processed_events`); reload 200; tái hiện thêm 2 constraint violation qua `repro-obs03b.mjs` / kỳ vọng 200, 0 `console.error`, idempotent | **Open** — QA verdict `CONDITIONAL`, báo PM cấp ID/quyết định (đề xuất Medium) | `TR-S14-001` 1.5 §1/§5 OBS-03/§6.2/§8; `.tmp/qa-s14-r5/results-cache-r5-receivables-500.json`, `results-obs03-repro.json`, `logs/repro-obs03b.log` / `sdlc-qa` / 2026-12-23 |
| PM decision 2026-12-28 — cấp `BUG-832`, severity **Medium**; không sửa trong Sprint 14; không retest sửa | Kỳ vọng theo `TR-S14-001` 1.5 §8: Medium có workaround reload, 1 màn, không mất dữ liệu/rò rỉ; PM quyết định **defer**: giữ **Open — Deferred**, owner `sdlc-developer`, đích **Sprint 15 backlog + Architect**, workaround reload; **không chặn QA Pass** phạm vi Sprint 14 theo DoD (Medium còn lại có lý do/owner/đích) | **Open — Deferred (PM decision 2026-12-28)** | `TR-S14-001` 1.5/1.6 §8; PM decision / `sdlc-pm` / 2026-12-28 |
| QA retest vòng 5 (ghi nhận) trên cùng baseline | Không retest sửa (ngoài phạm vi `TASK-819`, backend không đổi); giữ hiện trạng race cho tới Sprint 15 | **Open — Deferred** (không chặn QA Pass nếu QA đồng thuận sau khi cập nhật TR 1.6) | `TR-S14-001` 1.5/1.6 §5/§8 / `sdlc-qa` / 2026-12-23 → 2026-12-28 |

## 5. Bàn giao / liên kết

- **Đích Sprint 15 backlog + Architect:** thiết kế idempotency cho `evaluateReceivables`/`crm_processed_events` (insert `ON CONFLICT DO NOTHING` hoặc khóa theo tenant/event), bổ sung test đồng thời trên PostgreSQL/Redis thật (2 request song song `aging/summary` + `aging/customers` với khoản quá hạn, cả hai 200, 0 duplicate key/console.error), QA retest cập nhật TR của sprint đích; giữ lịch sử `BUG-832` trong Sprint 14.
- **Liên kết:** [`TR-S14-001`](../08_testing/01_TR-S14-001_crm_module_acceptance.md) 1.5/1.6 (`OBS-03`); [`TASK-819`](./TASK-819_crm_qa_retest_round4_fixes.md); liên quan `BUG-824` (outbox/idempotency `crm_processed_events`), `TASK-816`.


## 6. Theo dõi carry-over (Sprint 15 — 2026-12-28)

- **Sprint nguồn:** Sprint 14 (đã Closed 2026-12-28); **Sprint theo dõi hiện hành:** Sprint 15 `sprint_15_plugin_purchasing`.
- **Fix task:** [`TASK-825`](../../sprint_15_plugin_purchasing/07_items/TASK-825_fix_bug_832_receivables_aging_processed_events_race.md) — GitHub #215; nhánh `fix/sprint-14-carryover-bugs` từ `origin/develop` `a74c95c6`; baseline `a74c95c6`.
- **Trạng thái:** In Progress — dispatch `sdlc-architect` chốt idempotency + `sdlc-developer` fix/test đồng thời; chỉ Verified/Closed sau QA retest.
