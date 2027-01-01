# [BUG-835] `<h1>` mobile `390×844` bị cắt (`truncate`) — PageHeader (`IR-04`, Low)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `BUG-835` / Bug hiển thị UI shared component (`IR-04`) / Sprint 14 — `sprint_14_plugin_crm` (phát hiện `REV-S14-005` 1.0 ngày 2026-12-28; PM cấp ID 2026-12-28) |
| GitHub Issue | #200 (https://github.com/min3rd/open-erp/issues/200) |
| Severity / trạng thái | **Low** / **Verified — QA retest vòng 11 (2026-12-28, baseline `0f9a9ed0`, `TR-S14-001` 1.12): Leads mobile 390×844 `#crm-lead-header-title` đủ "Khách hàng tiềm năng" 85×60/3 dòng, desktop 186×20/1 dòng, rail 840×700 150×40/2 dòng; `browser-r11` 95/95**; lịch sử: **Fail** QA retest vòng 10 (2026-12-28, baseline `c6d55568`, `TR-S14-001` 1.11 — fix đạt Leads mobile nhưng gây hồi quy High mới trên CRM Receivables mobile, đề xuất `BUG-842`/`TASK-829`), Open — Deferred PM decision 2026-12-28 (owner `sdlc-developer`), In Progress `TASK-826` (#216) |
| Reporter / owner-agent / reviewer | Independent reviewer `REV-S14-005` 1.0 (`IR-04`) / `sdlc-developer` (khi fix ở Sprint 15) / `sdlc-qa` retest cập nhật TR sprint đích; PM decision 2026-12-28 |
| Ngày / baseline / môi trường | Phát hiện 2026-12-28 / baseline `78c9d450` + nền `origin/develop` `71fb4c78`; evidence r5 `r5-34-mobile-leads-status-new-size20.png`; browser Playwright Desktop/mobile `390×844` |
| Input / dependency / write scope | `REV-S14-005` 1.0 §3.4 `IR-04`; `TR-S14-001` 1.6 (gap ghi nhận); `ui_ux_standards` §8–§9 (1 `<h1>`/màn, mobile overflow=0); write scope khi fix (Sprint 15): `src/frontend/shared/components/page-header/page-header.component.html` (và CSS/shared component liên quan), test/browser QA; không sửa migration cũ/AGENTS/rules/`.spec.ts` |

## 1. Hiện tượng và hệ quả

`<h1>` trong `src/frontend/shared/components/page-header/page-header.component.html:10` dùng `class="min-w-0 truncate text-sm font-semibold uppercase tracking-wider leading-5 text-ink"`. Trên mobile `390×844`, tiêu đề màn Leads/trạng thái dài bị cắt thành `KHÁCH H...` (ảnh r5-34 `r5-34-mobile-leads-status-new-size20.png`). Hệ quả: người dùng mobile không đọc được đầy đủ tiêu đề; không ảnh hưởng nghiệp vụ/dữ liệu/API. `REV-S14-005` ghi nhận `IR-04` là Low còn mở, chưa có item riêng; `TR-S14-001` 1.6 không ghi mục này.

## 2. Tái hiện (theo `REV-S14-005` §3.4)

1. Mở route Leads/trạng thái có tiêu đề dài ở viewport mobile `390×844` (Playwright/Ionic emulation, size=20) — ảnh r5-34.
2. Quan sát `<h1>` trong PageHeader: chỉ hiển thị `KHÁCH H...` do `truncate`.

## 3. Actual và expected

- **Actual:** `<h1>` mobile bị cắt bằng `truncate`, tiêu đề `KHÁCH H...` ở `390×844`.
- **Expected:** tiêu đề `<h1>` hiển thị đủ (wrap/auto-shrink hoặc bỏ `truncate` trong khi vẫn giữ đúng một `<h1>`/màn, không tràn ngang `overflow=0`); Desktop `>= 1280px` không hồi quy; 100% i18n/Zero-Emoji giữ nguyên; không phá `id` ổn định `titleId`.

## 4. Sửa và re-test

| Lần / baseline / môi trường | Actual / expected | Kết quả | Evidence / QA / ngày |
| :--- | :--- | :--- | :--- |
| Phát hiện — `REV-S14-005` 1.0 trên baseline `78c9d450`/`71fb4c78` | `<h1>` mobile `390×844` bị `truncate`; ảnh r5-34 hiển thị `KHÁCH H...`; TR 1.6 không ghi nhận | **Open — Low (backlog)** | `REV-S14-005` §3.4; `page-header.component.html:10`; ảnh r5-34 / independent reviewer / 2026-12-28 |
| PM decision 2026-12-28 — cấp `BUG-835`, severity **Low**; không sửa trong đợt fix `IR-07`/`IR-08` | Chỉ hiển thị, không lỗi chức năng; PM giữ **Open — Deferred**, owner `sdlc-developer`, đích **Sprint 15 backlog**; không chặn QA Pass/closure Sprint 14 theo DoD (Low còn lại có item/owner/đích) | **Open — Deferred (PM decision 2026-12-28)** | `REV-S14-005` §3.4; PM decision / `sdlc-pm` / 2026-12-28 |
| Fix bổ sung BUG-842 2026-12-28 (baseline `3259917d` + shared PageHeader 2 dòng; web image `08bcf9bb2763`; token `d4c0b063f94a0b0e`) | CRM Receivables mobile `390×844` h1 144×20/1 dòng "Công nợ phải thu", header 81px, footer 725–835 visible, overflow 0, 1 visible h1; Leads mobile 85×60/3 dòng giữ nguyên; 66/66 verify pass; served==host==container 74/74 | **Fixed — chờ QA retest vòng 11** | `.tmp/dev-842/verify-after.json`, `served-check.json`; `sdlc-developer` / 2026-12-28 |
| QA retest vòng 10 2026-12-28 (`TR-S14-001` 1.11, baseline `c6d55568`; image backend `434312fe9ab4` / web `498f3b72076d`; token `eaaea3ae5f4fdd25`) | Leads mobile `390×844` **đạt** — `#crm-lead-header-title` "Khách hàng tiềm năng" đủ 3 dòng (85×60, fullyVisible), footer 725–835; desktop 1 dòng 186×20; rail 840×700 2 dòng 150×40; **nhưng CRM Receivables mobile `390×844` Fail** — `#crm-receivable-header-title` "Công nợ phải thu" width 0/cao 260px (13 dòng chữ dọc), header 273px, footer `#crm-receivable-list-footer` 875–985 > viewport 844, không cuộn; CSS truncate cũ runtime-only khôi phục header 53px/footer 725–835; `browser.390x844.crm-receivables` Fail (42/43) / Kỳ vọng title hiển thị đủ mọi màn mobile + footer visible; **installed regression High → đề xuất `BUG-842` + `TASK-829`** | **Fail** (regression mới) | Evidence `qa-2026-12-28-r10/results-browser.json`, `results-new-finding.json`, ảnh `r10-01`–`r10-06`; `TR-S14-001` 1.11 §4.22 R-24, §5 / `sdlc-qa` / 2026-12-28 |
| QA retest vòng 11 2026-12-28 (`TR-S14-001` 1.12, baseline `0f9a9ed0`; image backend `434312fe9ab4` / web `6f131b91b6d6`; token `d4c0b063f94a0b0e`) | Leads mobile `390×844` `#crm-lead-header-title` "Khách hàng tiềm năng" đủ **85×60/3 dòng**, `fullyVisible=true`, không truncate/ellipsis, footer 725–835; desktop `1440×1000` 1 dòng **186×20**; rail `840×700` 2 dòng **150×40**; Receivables mobile fixed (`BUG-842` Verified: h1 144×20/1 dòng, header 81px, footer 725–835); `browser-r11` **95/95** 0 app console.error/overflow 0/touch 0 bad / Kỳ vọng đạt | **Pass** | `TR-S14-001` 1.12 §4.23 R-27; evidence `qa-2026-12-28-r11/results-browser.json`, ảnh `r11-02`–`r11-04` (Hình 288–290), `r11-01` (Hình 287); lịch sử Fail r10 giữ nguyên / `sdlc-qa` / 2026-12-28 |


## 5. Bàn giao / liên kết

- **Đích Sprint 15 backlog:** sửa `page-header.component.html` cho `<h1>` mobile không bị cắt (bỏ `truncate` hoặc wrap/auto-shrink phù hợp, vẫn 1 `<h1>`/màn, `overflow=0`); QA kiểm Desktop `>=1280` và mobile `390×844` với tiêu đề dài, evidence mới nhúng TR sprint đích; không chặn Sprint 14.
- **Liên kết:** [`REV-S14-005`](../09_review/05_REV-S14-005_independent_review_rereview.md) §3.4; [`TR-S14-001`](../08_testing/01_TR-S14-001_crm_module_acceptance.md) 1.6.


## Closure Sprint 14 (2026-12-28)

- Sprint 14 **CLOSED (2026-12-28)** — `REV-S14-003` 3.0 Closed; `FEAT-88` Done; PR #194 merged `57e8a46a`; QA sign-off `TR-S14-001` 1.10; `REV-S14-007` 1.0 PASS.
- Item này giữ nguyên **Open — Deferred** theo PM decision 2026-12-28 (Low, owner + đích Sprint 15 backlog, đã rollover `docs/sprints/sprint_15_plugin_purchasing/00_READING_GUIDE.md` §6); GitHub Issue giữ mở; không chặn closure Sprint 14 theo DoD (Low có item/owner/đích).


## Theo dõi carry-over (Sprint 15 — 2026-12-28)

- **Sprint nguồn:** Sprint 14 (đã Closed 2026-12-28); **Sprint theo dõi hiện hành:** Sprint 15 `sprint_15_plugin_purchasing`.
- **Fix task:** [`TASK-826`](../../sprint_15_plugin_purchasing/07_items/TASK-826_fix_bug_835_page_header_mobile_h1_truncate.md) — GitHub #216; GitHub BUG #200; nhánh `fix/sprint-14-carryover-bugs` từ `origin/develop` `a74c95c6`; baseline `a74c95c6`.
- **Trạng thái (QA retest vòng 10):** **Fail — QA retest vòng 10 (`TR-S14-001` 1.11, baseline `c6d55568`, 2026-12-28): fix đạt Leads mobile nhưng gây hồi quy High mới trên CRM Receivables mobile `390×844`; `browser.390x844.crm-receivables` Fail; đề xuất PM cấp `BUG-842` High + `TASK-829`; `TASK-826` tiếp tục In Progress — cần fix bổ sung + QA retest; chưa Verified/Closed.**
- **Trạng thái (QA retest vòng 11):** **Verified — QA retest vòng 11 (`TR-S14-001` 1.12, baseline `0f9a9ed0`, 2026-12-28; PM verified 2026-12-28; GitHub #200/#216 Closed; PR #221 open)**; Leads mobile/desktop/rail đạt, không hồi quy; lịch sử Fail r10 giữ nguyên.
