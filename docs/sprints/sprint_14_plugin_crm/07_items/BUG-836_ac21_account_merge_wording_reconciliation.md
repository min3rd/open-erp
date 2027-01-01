# [BUG-836] AC-21 / DES-API wording account merge — SoD/workflow chỉ khi có công nợ mở (`IR-05`, Low)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `BUG-836` / Bug tài liệu — lệch diễn đạt AC/design (`IR-05`) / Sprint 14 — `sprint_14_plugin_crm` (phát hiện `REV-S14-005` 1.0 ngày 2026-12-28; PM cấp ID 2026-12-28) |
| GitHub Issue | #201 (https://github.com/min3rd/open-erp/issues/201) |
| Severity / trạng thái | **Low** / **Verified — QA retest vòng 11 (2026-12-28, baseline `0f9a9ed0`, `TR-S14-001` 1.12, docs-only): cross-check lại 6/6, AC-21 ↔ DES-API 1.4 §5.3/§5.19.3 ↔ TRACE 1.3 §7.5 ↔ code `CrmAccountService.java:703-727`, `git diff a74c95c6..0f9a9ed0` = 0 byte**; lịch sử: QA retest vòng 10 Verified (2026-12-28, baseline `c6d55568`), Open — Deferred PM decision 2026-12-28 (owner `sdlc-ba` + `sdlc-architect`) |
| Reporter / owner-agent / reviewer | Independent reviewer `REV-S14-005` 1.0 (`IR-05`) / `sdlc-ba` (AC-21) + `sdlc-architect` (DES-API/TRACE) / PM decision 2026-12-28 |
| Ngày / baseline / môi trường | Phát hiện 2026-12-28 / baseline `78c9d450` + nền `origin/develop` `71fb4c78`; văn bản: `CONF-S14-001` AC-21 dòng 124; `DES-API-S14-001` dòng 288 |
| Input / dependency / write scope | `REV-S14-005` 1.0 §3.4 `IR-05`; [`CONF-S14-001`](../04_confirmation/01_CONF-S14-001_sprint_14_scope_and_ac.md) AC-21; [`DES-API-S14-001`](../06_designs/api/01_DES-API-S14-001_crm_api_design.md); `TRACE-S14-001`; code tham chiếu `plugins/crm/src/main/java/com/vn9melody/openerp/plugins/crm/service/CrmAccountService.java:705-729`; write scope khi xử lý (Sprint 15): tài liệu CONF/DES-API/TRACE (không sửa code nếu chỉ đồng bộ văn bản) |

## 1. Hiện tượng và hệ quả

`CrmAccountService.java:705-729` chỉ đưa luồng merge account vào SoD/workflow khi `sourceOpen.signum() > 0 && approvedLink == null` (có công nợ mở). Trong khi đó `CONF-S14-001` AC-21 (dòng 124) diễn đạt rộng hơn, chưa có điều kiện "có công nợ mở khi chưa duyệt"; `DES-API-S14-001` dòng 288 mới ghi điều kiện hẹp. Hệ quả: lệch diễn đạt tài liệu giữa AC và design/code; hành vi hiện tại không sai theo code/design nhưng AC chưa khớp; chưa có quyết định văn bản bổ sung trong baseline.

## 2. Tái hiện (theo `REV-S14-005` §3.4)

1. Đối chiếu `CONF-S14-001` AC-21 (dòng 124) với `DES-API-S14-001` dòng 288 và `CrmAccountService.java:705-729`.
2. Quan sát: code/design giới hạn SoD/workflow ở trường hợp có công nợ mở; AC-21 không nêu điều kiện này.

## 3. Actual và expected

- **Actual:** AC-21 rộng hơn DES-API/code; chưa có bản cập nhật văn bản/TRACE thống nhất.
- **Expected:** chốt quyết định tài liệu — bổ sung điều kiện "có công nợ mở khi chưa duyệt" vào AC-21 (hoặc chỉnh DES-API/code nếu nghiệp vụ muốn rộng hơn), cập nhật version và TRACE-S14-001; ghi rõ trong TR sprint đích; không có thay đổi hành vi ngoài quyết định.

## 4. Sửa và re-test

| Lần / baseline / môi trường | Actual / expected | Kết quả | Evidence / QA / ngày |
| :--- | :--- | :--- | :--- |
| Phát hiện — `REV-S14-005` 1.0 trên baseline `78c9d450`/`71fb4c78` | AC-21 chưa có điều kiện "có công nợ mở"; DES-API/code hẹp hơn; chưa có văn bản cập nhật | **Open — Low (backlog)** | `REV-S14-005` §3.4; `CrmAccountService.java:705-729`; `CONF-S14-001` AC-21 dòng 124; `DES-API-S14-001` dòng 288 / independent reviewer / 2026-12-28 |
| PM decision 2026-12-28 — cấp `BUG-836`, severity **Low** | Quan sát văn bản, không lỗi code; PM giữ **Open — Deferred**, owner `sdlc-ba` + `sdlc-architect`, đích **Sprint 15 backlog**; không chặn QA Pass/closure Sprint 14 theo DoD | **Open — Deferred (PM decision 2026-12-28)** | `REV-S14-005` §3.4; PM decision / `sdlc-pm` / 2026-12-28 |
| QA retest vòng 10 2026-12-28 (`TR-S14-001` 1.11, baseline `c6d55568`) | Docs-only đối chiếu: `CONF-S14-001` 3.1 `AC-21` ↔ `DES-API-S14-001` 1.4 §5.3/§5.19.3 ↔ `TRACE-S14-001` 1.3 §7.5 ↔ code `CrmAccountService.java:703-727` (`sourceOpen.signum() > 0 && approvedLink == null`) khớp; `git diff a74c95c6..c6d55568 -- CrmAccountService.java` = 0 byte; version history giữ nguyên; `results-bug836-crosscheck.json` `allChecksPass=true` (6/6); `check-docs.mjs` 0 lỗi / Cùng điều kiện "có công nợ mở và chưa có phê duyệt workflow"; không đổi code/hành vi/scope/approval | **Verified** | Evidence `qa-2026-12-28-r10/results-bug836-crosscheck.json`; `TR-S14-001` 1.11 §4.22 R-25 / `sdlc-qa` / 2026-12-28 |
| QA retest vòng 11 2026-12-28 (`TR-S14-001` 1.12, baseline `0f9a9ed0`) | Docs-only: `CONF-S14-001` 3.1 `AC-21` ↔ `DES-API-S14-001` 1.4 §5.3/§5.19.3 ↔ `TRACE-S14-001` 1.3 §7.5 ↔ code `CrmAccountService.java:703-727` khớp; `git diff a74c95c6..0f9a9ed0 -- CrmAccountService.java` = **0 byte**; version history giữ nguyên; `results-bug836-crosscheck.json` `allChecksPass=true` 6/6 / Kỳ vọng đã đạt | **Pass** | `TR-S14-001` 1.12 §4.23 R-31; evidence `qa-2026-12-28-r11/results-bug836-crosscheck.json` / `sdlc-qa` / 2026-12-28 |


## 5. Bàn giao / liên kết

- **Đích Sprint 15 backlog:** BA/Architect chốt AC-21 và DES-API/TRACE-S14-001 (điều kiện công nợ mở khi chưa duyệt); nếu đổi hành vi thì mở task riêng + test thật + QA; không chặn Sprint 14.
- **Liên kết:** [`REV-S14-005`](../09_review/05_REV-S14-005_independent_review_rereview.md) §3.4; [`CONF-S14-001`](../04_confirmation/01_CONF-S14-001_sprint_14_scope_and_ac.md) AC-21; [`DES-API-S14-001`](../06_designs/api/01_DES-API-S14-001_crm_api_design.md); [`TR-S14-001`](../08_testing/01_TR-S14-001_crm_module_acceptance.md) 1.6.


## Closure Sprint 14 (2026-12-28)

- Sprint 14 **CLOSED (2026-12-28)** — `REV-S14-003` 3.0 Closed; `FEAT-88` Done; PR #194 merged `57e8a46a`; QA sign-off `TR-S14-001` 1.10; `REV-S14-007` 1.0 PASS.
- Item này giữ nguyên **Open — Deferred** theo PM decision 2026-12-28 (Low, owner + đích Sprint 15 backlog, đã rollover `docs/sprints/sprint_15_plugin_purchasing/00_READING_GUIDE.md` §6); GitHub Issue giữ mở; không chặn closure Sprint 14 theo DoD (Low có item/owner/đích).


## Theo dõi carry-over (Sprint 15 — 2026-12-28)

- **Sprint nguồn:** Sprint 14 (đã Closed 2026-12-28); **Sprint theo dõi hiện hành:** Sprint 15 `sprint_15_plugin_purchasing`.
- **Fix task:** [`TASK-827`](../../sprint_15_plugin_purchasing/07_items/TASK-827_reconcile_bug_836_ac21_des_api_trace_wording.md) — GitHub #217; GitHub BUG #201; nhánh `fix/sprint-14-carryover-bugs` từ `origin/develop` `a74c95c6`; baseline `a74c95c6`.
- **Trạng thái (QA retest vòng 10):** **Verified — QA retest vòng 10 (`TR-S14-001` 1.11, baseline `c6d55568`, 2026-12-28; PM verified 2026-12-28; GitHub Closed; PR #221 open); chỉ Verified/Closed chính thức sau PM xác minh; lịch sử: In Progress — dispatch `sdlc-architect`/`sdlc-developer`.**
- **Trạng thái (QA retest vòng 11):** **Verified — QA retest vòng 11 (`TR-S14-001` 1.12, baseline `0f9a9ed0`, 2026-12-28, docs-only; PM verified 2026-12-28; GitHub #201/#217 Closed; PR #221 open)**; cross-check 6/6, code diff 0; lịch sử QA retest r10 Verified giữ nguyên.
