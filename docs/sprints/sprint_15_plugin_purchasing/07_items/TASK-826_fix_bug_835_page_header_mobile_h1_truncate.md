# [TASK-826] Fix BUG-835 — PageHeader `<h1>` mobile `390×844` không bị truncate

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `TASK-826` / Task carry-over fix (Sprint 15 theo dõi hiện hành; **nguồn Sprint 14** `BUG-835`) / Sprint 15 — `sprint_15_plugin_purchasing` |
| GitHub Issue | #216 (https://github.com/min3rd/open-erp/issues/216) |
| Severity / trạng thái | **Low** / **Done — QA verified vòng 11 (2026-12-28, baseline `0f9a9ed0`, `TR-S14-001` 1.12; PM verified 2026-12-28; GitHub #216 Closed; PR #221 open)**; lịch sử: **Fail** QA retest vòng 10 (2026-12-28, baseline `c6d55568`, `TR-S14-001` 1.11 — fix đạt Leads mobile nhưng gây hồi quy High mới trên CRM Receivables mobile; đề xuất `BUG-842`/`TASK-829`), Fixed chờ QA retest vòng 11 sau fix bổ sung, In Progress — dispatched `sdlc-developer` (2026-12-28) |
| Owner/agent / reviewer | `sdlc-developer` (shared UI) / `sdlc-qa` (browser Desktop + mobile, regression shared) |
| Cập nhật / baseline | 2026-12-28 / nhánh `fix/sprint-14-carryover-bugs` từ `origin/develop` `a74c95c6`; nguồn `BUG-835` Sprint 14 (#200) |
| depends_on / blocks / parent | depends_on `BUG-835`; blocks đóng `BUG-835` (#200) / parent: carry-over Sprint 15 §6 `READ-S15-001` |
| Input / liaison | [`BUG-835`](../../sprint_14_plugin_crm/07_items/BUG-835_page_header_mobile_h1_truncated.md); `REV-S14-005` 1.0 §3.4 `IR-04`; `ui_ux_standards` §8–§9; ảnh r5-34 |
| Write scope | `src/frontend/shared/components/page-header/page-header.component.html` (và component/CSS shared liên quan tối thiểu), docs item; **không** sửa plugin khác, AGENTS/rules/`.spec.ts`/TR/QA evidence |

## 1. Mục tiêu và scope

- `<h1>` trong PageHeader mobile `390×844` hiển thị đầy đủ tiêu đề (không còn `KHÁCH H...`), không tràn ngang (`overflow=0`), vẫn đúng 1 `<h1>`/màn, giữ stable `id` (`titleId`), desktop `>=1280px` không hồi quy.
- 100% i18n/Zero-Emoji giữ nguyên; không viết `.spec.ts`; touch target >=40px mobile nếu có thay đổi liên quan.

## 2. Các thao tác

- [ ] Developer sửa class/layout `<h1>` trong `page-header.component.html` (bỏ `truncate`, cho phép wrap/auto-shrink phù hợp, kiểm flex/min-w-0 không đẩy tràn ngang).
- [ ] Build web/module liên quan; QA browser kiểm tiêu đề dài ở mobile `390×844` + desktop `1440×1000`/`>=1280`, 1 `<h1>`, stable `id`, overflow 0, 0 `console.error`; regression shared components/module screens theo matrix phù hợp.
- [ ] Cập nhật lịch sử `BUG-835`/`TASK-826`; bàn giao QA; chỉ đóng Issue #200/#216 sau QA Verified.

## 3. Tiêu chí và kiểm chứng

- [ ] Tiêu đề dài (Leads/trạng thái `KHÁCH H...`) hiển thị đủ trên mobile `390×844`, không cắt; `document.documentElement.scrollWidth <= innerWidth`; `overflow=0`.
- [ ] Desktop `>=1280px` không hồi quy layout; 1 `<h1>`/màn; `titleId` giữ nguyên; 0 `console.error`.
- [ ] Browser QA evidence mới, desktop + mobile; regression shared/route liên quan.

## 4. Bàn giao và lịch sử

- **Dispatch 2026-12-28:** `sdlc-developer`; baseline `a74c95c6`.
- **Trạng thái:** **In Progress — QA retest vòng 10 Fail (2026-12-28, baseline `c6d55568`, `TR-S14-001` 1.11): fix đạt Leads mobile nhưng gây hồi quy High mới trên CRM Receivables mobile `390×844`; đề xuất PM cấp `BUG-842` High + `TASK-829`; cần fix bổ sung + QA retest**; lịch sử: In Progress — dispatched `sdlc-developer` (2026-12-28)
- **Trạng thái (QA retest vòng 11 — 2026-12-28):** **Done — QA verified vòng 11** (`TR-S14-001` 1.12, baseline `0f9a9ed0`): Leads mobile 390×844 `#crm-lead-header-title` "Khách hàng tiềm năng" đủ **85×60/3 dòng**, desktop 186×20/1 dòng, rail 840×700 150×40/2 dòng; Receivables mobile fixed (`BUG-842` Verified: h1 144×20/1 dòng, header 81px, footer 725–835); `browser-r11` 95/95 (0 app console.error, overflow 0, touch 0 bad); PM verified 2026-12-28; GitHub Closed; PR #221 open; lịch sử Fail r10 + handoff `TASK-829` giữ nguyên.

## 5. QA retest vòng 10 (2026-12-28)

- QA retest vòng 10 **Fail** (2026-12-28, `TR-S14-001` 1.11, baseline `c6d55568`): Leads mobile `390×844` đạt (`#crm-lead-header-title` "Khách hàng tiềm năng" đủ 3 dòng 85×60, footer 725–835, overflow 0); desktop/rail không hồi quy; **nhưng** CRM Receivables mobile `390×844` Fail — `#crm-receivable-header-title` "Công nợ phải thu" width 0/cao 260px (13 dòng chữ dọc), header 273px, footer `#crm-receivable-list-footer` 875–985 > viewport 844, trang không cuộn (`browser.390x844.crm-receivables` Fail, 42/43); tiêm CSS truncate cũ runtime-only khôi phục header 53px/footer 725–835 → hồi quy do fix trên màn có action buttons. Đề xuất PM cấp `BUG-842` (High) + `TASK-829`; evidence `results-browser.json`, `results-new-finding.json`, `r10-01`–`r10-06`; `TR-S14-001` 1.11 §4.22 R-24; chưa Verified/Closed.

## 6. Fix bổ sung BUG-842 / QA retest vòng 11 (2026-12-28 — QA verified)

- **Ngày 2026-12-28:** `BUG-842` High/`TASK-829` được cấp cho hồi quy mobile CRM Receivables; `sdlc-developer` sửa shared `page-header.component.html`: title container `min-w-0` → `min-w-24` (sàn 96px), action wrapper thêm `max-w-full`; baseline `3259917d`; host token `d4c0b063f94a0b0e`, web image `08bcf9bb2763`; Receivables mobile `390×844` h1 144×20/1 dòng, header 81px, footer 725–835 visible, overflow 0, 1 visible h1, 0 console.error; Leads mobile 85×60/3 dòng giữ nguyên; 66/66 verify pass; 74/74 served==host==container. QA retest vòng 11 (evidence mới) sẽ chốt `BUG-835`/`TASK-826`.

- **QA retest vòng 11 — 2026-12-28 (`TR-S14-001` 1.12, baseline `0f9a9ed0`; image backend `434312fe9ab4` / web `6f131b91b6d6`; token `d4c0b063f94a0b0e`):** **Pass** — Leads mobile/desktop/rail đạt (85×60/3 dòng, 186×20/1 dòng, 150×40/2 dòng), Receivables mobile fixed (`r11-01`, h1 144×20/1 dòng, header 81px, footer 725–835, overflow 0, touch 81/0 bad, 0 console); `browser-r11` **95/95**; host==image==served 435/435, token `d4c0b063f94a0b0e`, selectors 834/834 0 diff (`min-w-24`/`max-w-full` root+11 module); static 37/37; cache 9/9; evidence r11 26 ảnh mới + 8 JSON/TXT + manifest (md5 unique/cross-dir overlap 0), ảnh `r11-01`–`r11-04`; `TR-S14-001` 1.12 §4.23 R-27; chưa commit/push/đóng GitHub issue (PM xử lý).
