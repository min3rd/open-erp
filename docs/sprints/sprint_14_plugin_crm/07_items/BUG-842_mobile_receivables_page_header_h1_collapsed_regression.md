# [BUG-842] Mobile CRM Receivables PageHeader `<h1>` collapses to width 0 — regression từ fix `BUG-835` (High)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `BUG-842` / Bug hồi quy UI shared component (`PageHeader`) / Theo dõi tại Sprint 15 `sprint_15_plugin_purchasing`; **nguồn Sprint 14** (`sprint_14_plugin_crm`, QA retest carry-over vòng 10) |
| GitHub Issue | #219 (https://github.com/min3rd/open-erp/issues/219) |
| Severity / trạng thái | **High** / **Verified — QA retest vòng 11 (2026-12-28, baseline `0f9a9ed0`, `TR-S14-001` 1.12): CRM Receivables mobile 390×844 h1 144×20/1 dòng "Công nợ phải thu", header 81px, footer 725–835 visible, overflow 0, 1 visible h1, touch 81/0 bad, 0 console.error; `browser-r11` 95/95**; lịch sử: Open — High phát hiện QA r10 → PM cấp ID + `TASK-829` (#220) 2026-12-28 → Developer Fixed → QA Verified r11 |
| Reporter / owner-agent / reviewer | `sdlc-qa` (retest vòng 10, 2026-12-28, baseline `c6d55568`) / `sdlc-developer` / `sdlc-qa` |
| Ngày / baseline / môi trường | Phát hiện 2026-12-28 / baseline `c6d55568280b05d2a075560797084096938c99d3` (nhánh `fix/sprint-14-carryover-bugs`); image backend `434312fe9ab4`, web `498f3b72076d`; token `eaaea3ae5f4fdd25`; PostgreSQL 16 + Redis 7.2 thật, browser Playwright |
| Input / dependency / blocks | `TR-S14-001` 1.11 §4.22 R-24/§5, evidence `qa-2026-12-28-r10/results-browser.json`, `results-new-finding.json`, ảnh `r10-01`–`r10-06`; hồi quy từ fix `BUG-835` (`TASK-826`, #200/#216); depends_on `BUG-835`; blocks đóng `BUG-835`/`TASK-826` và PR carry-over |
| Write scope khi fix | `src/frontend/shared/components/page-header/page-header.component.html` (và CSS/shared component liên quan tối thiểu); browser verification; **không** sửa plugin screens trừ khi bất khả kháng, không AGENTS/rules/TR/QA evidence/`.spec.ts` |

## 1. Hiện tượng và hệ quả

Trên mobile `390×844`, màn CRM Receivables (`/settings/apps/crm/receivables`):
- `<h1 id="crm-receivable-header-title">` (text "Công nợ phải thu") có `getBoundingClientRect().width = 0`, `height = 260px` — chữ xuống **13 dòng dọc**, không đọc được.
- Header cao `273px`; footer `#crm-receivable-list-footer` ở `top=875, bottom=985` so với viewport `844` (`docScrollH=844`, trang không cuộn) → footer phân trang/tổng hợp **không hiển thị**.
- QA `browser-r10` chỉ đạt **42/43** (`browser.390x844.crm-receivables` Fail); 0 `console.error`, overflow ngang 0.

**Nguyên nhân:** fix `BUG-835` đổi `<h1>` từ `truncate` sang `whitespace-normal break-words` trong `page-header.component.html`; title container `flex min-w-0 flex-1` có `flex-basis: 0%` nên khi màn có nhiều action buttons (actions container `shrink-0` rộng), flex row cấp bề rộng 0 cho title container → text wrap từng ký tự thành cột dọc làm header phình 273px. Inject CSS `truncate` cũ runtime-only (không sửa source) khôi phục header `53px`/footer `725–835`, xác nhận hồi quy do fix `BUG-835` trên màn có action buttons.

## 2. Tái hiện (QA r10)

1. Mở `/settings/apps/crm/receivables` ở mobile `390×844` (Playwright/Edge emulation), chờ `#crm-receivable-list-root`.
2. Đo `h1#crm-receivable-header-title`: width 0 / height 260, `Range.getClientRects()` = 13 dòng; header height 273; `#crm-receivable-list-footer` top 875 > innerHeight 844.
3. So sánh runtime-only injection `#crm-receivable-header-title { white-space: nowrap; overflow: hidden; text-overflow: ellipsis }`: footer về 725–835.

## 3. Actual và expected

- **Actual:** title width 0, wrap 13 dòng, header 273px, footer 875–985 > viewport 844, không cuộn; `browser.390x844.crm-receivables` Fail.
- **Expected:** `<h1>` mobile hiển thị đầy đủ tiêu đề (width > 0, không cắt), header gọn, footer `#crm-receivable-list-footer` hiển thị trong viewport; `overflow=0`; 1 `<h1>`/màn; giữ stable `id` (`titleId`); Leads mobile vẫn đủ tiêu đề; desktop `>=1280px` không hồi quy; mọi màn CRM/inventory/core/employee mobile không hồi quy; 100% i18n/Zero-Emoji; 0 `console.error`; không `.spec.ts`.

## 4. Sửa và retest

| Lần / baseline / môi trường | Actual / expected | Kết quả | Evidence / QA / ngày |
| :--- | :--- | :--- | :--- |
| QA retest vòng 10 — baseline `c6d55568`, image `434312fe9ab4`/`498f3b72076d`, token `eaaea3ae5f4fdd25` | CRM Receivables mobile 390×844: h1 width 0/cao 260 (13 dòng), header 273, footer 875–985 > 844; Leads mobile vẫn đạt; inject CSS truncate cũ giúp header 53/footer 725–835 | **Open — High (phát hiện mới)** | `TR-S14-001` 1.11 §4.22 R-24/§5; evidence `qa-2026-12-28-r10/results-browser.json`, `results-new-finding.json`, ảnh `r10-01`–`r10-06`; `sdlc-qa` / 2026-12-28 |
| PM cấp ID/cấp task — 2026-12-28 | `BUG-842` High, GitHub #219; `TASK-829` #220 | **In Progress — dispatched `sdlc-developer`** | `TASK-829`; PM decision 2026-12-28 |
| Developer fix — 2026-12-28 (baseline `3259917d` + shared `page-header.component.html` 2 dòng; host build token `d4c0b063f94a0b0e`; web image `08bcf9bb276339e12a57790195e44baf51dc466efe5669e93cd461bb6aa6ec3b`) | CRM Receivables mobile `390×844`: h1 **144×20, 1 dòng** "Công nợ phải thu", header **81px**, footer **725–835 visible**, overflow 0, 1 visible h1, stable `titleId`, touch 0 bad, 0 console.error; Leads mobile/desktop/840×700 giữ nguyên; 66/66 verify pass; served==host==container 74/74 | **Fixed — chờ QA retest vòng 11** | `.tmp/dev-842/verify-after.json`, `served-check.json`, `logs/05-verify-after.log`; `sdlc-developer` / 2026-12-28 |
| QA retest vòng 11 — 2026-12-28 (baseline `0f9a9ed0`, branch `fix/sprint-14-carryover-bugs`; image backend `434312fe9ab4` / web `6f131b91b6d6`; token `d4c0b063f94a0b0e`) | CRM Receivables mobile `390×844`: `#crm-receivable-header-title` "Công nợ phải thu" **144×20/1 dòng** (`lineCount=1`, `clientWidth=scrollWidth=144`, `fullyVisible`), header `#crm-receivable-header` **81px** (r10: 273px), footer `#crm-receivable-list-footer` **725–835** trong viewport 844 (`visible=true`), overflow 0, 1 visible h1, stable `titleId`, touch 81/0 bad, 0 console.error; desktop 1440 h1 144×20/1 dòng, header 45px, footer visible; Leads mobile/desktop/rail không hồi quy; `browser-r11` **95/95**; host==image==served 435/435 (`min-w-24` + `max-w-full` root + 11 module) / Kỳ vọng đạt | **Pass** | `TR-S14-001` 1.12 §4.23 R-27/§5; evidence `qa-2026-12-28-r11/results-browser.json`, ảnh `r11-01` (Hình 287), `r11-05`, `r11-23`, `r11-02`–`r11-04`; lịch sử Fail r10/evidence r10 giữ nguyên / `sdlc-qa` / 2026-12-28 |


## 5. Bàn giao / liên kết

- **Fix task:** [`TASK-829`](../../sprint_15_plugin_purchasing/07_items/TASK-829_fix_bug_842_page_header_mobile_action_buttons.md) — GitHub #220; GitHub BUG #219.
- **Liên kết:** [`BUG-835`](./BUG-835_page_header_mobile_h1_truncated.md) / [`TASK-826`](../../sprint_15_plugin_purchasing/07_items/TASK-826_fix_bug_835_page_header_mobile_h1_truncate.md); [`TR-S14-001`](../08_testing/01_TR-S14-001_crm_module_acceptance.md) 1.11; [`TR-S14-001` 1.10 lịch sử](../08_testing/01_TR-S14-001_crm_module_acceptance.md); `sprint_15_plugin_purchasing/00_READING_GUIDE.md` §6.

## 6. QA retest vòng 11 (2026-12-28)

- **QA retest vòng 11 — Verified** (`TR-S14-001` 1.12, baseline `0f9a9ed0`, 2026-12-28): CRM Receivables mobile `390×844` **đạt** — `#crm-receivable-header-title` "Công nợ phải thu" **144×20/1 dòng** (`lineCount=1`, `clientWidth=scrollWidth=144`, `fullyVisible`), header `#crm-receivable-header` **81px**, footer `#crm-receivable-list-footer` **725–835** trong viewport 844 (`visible=true`), `overflow=0`, 1 visible h1, stable `titleId`, touch 81/0 bad, 0 console.error; desktop `1440×1000` h1 144×20/1 dòng, header 45px, footer visible; `BUG-835` Leads mobile 85×60/3 dòng, desktop 186×20, rail 840×700 150×40; `browser-r11` **95/95** (18 màn × 4 viewport + 840×560 + employee/roles/core/inventory; 0 app console.error, overflow 0, touch 0 bad, 0 raw key/emoji); `crm-settings` mobile redirect `/settings/apps/crm/home` theo thiết kế (desktop-only); roles baseline raw role code `CRM_ADMIN` + touch <40 pre-existing ghi chú §8 TR; host rebuild 191.3s token `d4c0b063f94a0b0e`; host==image==served **435/435**, CSS `min-w-24`/`max-w-full` root+11 module, selectors **834/834** 0 diff; static **37/37**; cache **9/9**; evidence r11 **26 ảnh mới** + 8 JSON/TXT + manifest (md5 unique/cross-dir overlap 0), ảnh `r11-01-bug842-receivables-mobile.png` (Hình 287) + `r11-05`, `r11-23`, `r11-02`–`r11-04`; `TR-S14-001` 1.12 §4.23 R-27, §5; chưa commit/push/đóng GitHub issue (#219/#220 — PM xử lý sau xác minh).
