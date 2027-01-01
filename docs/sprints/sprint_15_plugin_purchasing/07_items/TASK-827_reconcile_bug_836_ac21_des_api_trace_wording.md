# [TASK-827] Reconcile BUG-836 — AC-21/DES-API/TRACE account merge wording

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `TASK-827` / Task carry-over docs-only (Sprint 15 theo dõi hiện hành; **nguồn Sprint 14** `BUG-836`) / Sprint 15 — `sprint_15_plugin_purchasing` |
| GitHub Issue | #217 (https://github.com/min3rd/open-erp/issues/217) |
| Severity / trạng thái | **Low** / **Done — QA verified vòng 11 (2026-12-28, baseline `0f9a9ed0`, `TR-S14-001` 1.12, docs-only; PM verified 2026-12-28; GitHub #217 Closed; PR #221 open)**; lịch sử: Done — QA retest vòng 10 Verified, In Progress — dispatched `sdlc-ba` + `sdlc-architect` (2026-12-28) |
| Owner/agent / reviewer | `sdlc-ba` (AC-21) + `sdlc-architect` (DES-API/TRACE) / `sdlc-qa` (đối chiếu văn bản/TR) |
| Cập nhật / baseline | 2026-12-28 / nhánh `fix/sprint-14-carryover-bugs` từ `origin/develop` `a74c95c6`; nguồn `BUG-836` Sprint 14 (#201) |
| depends_on / blocks / parent | depends_on `BUG-836`; blocks đóng `BUG-836` (#201) / parent: carry-over Sprint 15 §6 `READ-S15-001` |
| Input / liaison | [`BUG-836`](../../sprint_14_plugin_crm/07_items/BUG-836_ac21_account_merge_wording_reconciliation.md); [`CONF-S14-001`](../../sprint_14_plugin_crm/04_confirmation/01_CONF-S14-001_sprint_14_scope_and_ac.md) AC-21; [`DES-API-S14-001`](../../sprint_14_plugin_crm/06_designs/api/01_DES-API-S14-001_crm_api_design.md) §5.3; [`TRACE-S14-001`](../../sprint_14_plugin_crm/06_designs/01_TRACE-S14-001_crm_traceability.md); `CrmAccountService.java:705-729` |
| Write scope | `CONF-S14-001` (AC-21 wording; version/history), `DES-API-S14-001` (§5.3 merge row; version/history), `TRACE-S14-001` (nếu cần version/history), `TASK-827`/`BUG-836`; **không** sửa code/hành vi, không tạo approval mới ngoài căn cứ đã có |

## 1. Mục tiêu và scope

- Đồng bộ diễn đạt AC-21 (`CONF-S14-001`) với `DES-API-S14-001` §5.3 và code `CrmAccountService` (chỉ vào SoD/workflow khi `sourceOpen > 0 && approvedLink == null` — có công nợ mở khi chưa duyệt).
- Giữ nguyên hành vi/scope đã duyệt; ghi rõ căn cứ design/code đã duyệt + lịch sử `REV-S14-005` `IR-05`/`REV-S14-007`; cập nhật version/history (không tạo approval mới ngoài căn cứ đã có).
- Đối chiếu `TRACE-S14-001` AC-21 → BR/EC/flow/DES/TC khớp văn bản mới.

## 2. Các thao tác

- [ ] Architect/Ba đối chiếu `CrmAccountService.java:705-729`, `DES-API-S14-001` dòng 288 và `CONF-S14-001` AC-21; chốt câu chữ thống nhất ("Customer Merge/Reassign khi có công nợ mở chưa được duyệt..." / tương đương).
- [ ] BA cập nhật `CONF-S14-001` AC-21 (tăng version, lịch sử, ghi rõ không đổi scope/hành vi).
- [ ] Architect cập nhật `DES-API-S14-001` (nếu cần) + `TRACE-S14-001` đồng bộ, ghi version/lịch sử.
- [ ] QA/PM đối chiếu văn bản + `check-docs.mjs` 0 lỗi; cập nhật `BUG-836`/`TASK-827`; chỉ đóng Issue #201/#217 sau xác nhận QA/document verification.

## 3. Tiêu chí và kiểm chứng

- [ ] AC-21, DES-API §5.3, TRACE-S14-001 và code mô tả cùng điều kiện "có công nợ mở khi chưa duyệt"; không mâu thuẫn.
- [ ] Version/lịch sử được tăng/ghi, không xóa lịch sử cũ; `check-docs.mjs` 0 lỗi.
- [ ] Không sửa code sản phẩm/hành vi; không tạo approval mới trái thẩm quyền.

## 4. Bàn giao và lịch sử

- **Dispatch 2026-12-28:** `sdlc-ba` + `sdlc-architect`; baseline `a74c95c6`.
- **Trạng thái:** **Done — QA retest vòng 10 Verified (2026-12-28, baseline `c6d55568`, `TR-S14-001` 1.11, docs-only; PM verified 2026-12-28; GitHub Closed; PR #221 open)**; lịch sử: In Progress — dispatched `sdlc-ba` + `sdlc-architect` (2026-12-28)

## 5. QA retest vòng 10 (2026-12-28)

- QA retest vòng 10 **Verified** (2026-12-28, `TR-S14-001` 1.11, baseline `c6d55568`): `CONF-S14-001` 3.1 `AC-21` ↔ `DES-API-S14-001` 1.4 §5.3/§5.19.3 ↔ `TRACE-S14-001` 1.3 §7.5 ↔ code `CrmAccountService.java:703-727` (`sourceOpen.signum() > 0 && approvedLink == null`) khớp; `git diff a74c95c6..c6d55568 -- CrmAccountService.java` = 0 byte; version history giữ nguyên; `results-bug836-crosscheck.json` 6/6 `allChecksPass=true`; `check-docs.mjs` 0 lỗi. Evidence `results-bug836-crosscheck.json`; `TR-S14-001` 1.11 §4.22 R-25; không đổi code/hành vi/scope; chưa commit/push/đóng GitHub issue (PM xử lý).

## 6. QA retest vòng 11 (2026-12-28)

- QA retest vòng 11 **Verified** (2026-12-28, `TR-S14-001` 1.12, baseline `0f9a9ed0`, docs-only): `CONF-S14-001` 3.1 `AC-21` ↔ `DES-API-S14-001` 1.4 §5.3/§5.19.3 ↔ `TRACE-S14-001` 1.3 §7.5 ↔ code `CrmAccountService.java:703-727` khớp; `git diff a74c95c6..0f9a9ed0 -- CrmAccountService.java` = **0 byte**; version history giữ nguyên (CONF 3.1, DES-API 1.4, TRACE 1.3, DES-ARCH 1.3, DES-DB 1.3, ADR-S14-002 1.4, DEP-CRM-001 1.7); `results-bug836-crosscheck.json` `allChecksPass=true` **6/6**. Evidence `results-bug836-crosscheck.json`; `TR-S14-001` 1.12 §4.23 R-31; chưa commit/push/đóng GitHub issue (PM xử lý).
