# [TASK-829] Fix BUG-842 — PageHeader mobile layout với action buttons (CRM Receivables regression)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `TASK-829` / Task carry-over fix (Sprint 15 theo dõi hiện hành; **nguồn Sprint 14** `BUG-842`, hồi quy từ `BUG-835`) / Sprint 15 — `sprint_15_plugin_purchasing` |
| GitHub Issue | #220 (https://github.com/min3rd/open-erp/issues/220) |
| Severity / trạng thái | **High** / **Done — QA verified vòng 11 (2026-12-28, baseline `0f9a9ed0`, `TR-S14-001` 1.12; PM verified 2026-12-28; GitHub #220 Closed; PR #221 open)**; lịch sử: Fixed — chờ QA retest vòng 11 (2026-12-28, Developer handoff) |
| Owner/agent / reviewer | `sdlc-developer` (shared UI) / `sdlc-qa` (browser Desktop + mobile, regression shared) |
| Cập nhật / baseline | 2026-12-28 / nhánh `fix/sprint-14-carryover-bugs`; fix baseline `c6d55568280b05d2a075560797084096938c99d3`; nguồn `BUG-842` (#219) |
| depends_on / blocks / parent | depends_on `BUG-835` (`TASK-826`); blocks đóng `BUG-842` (#219), `BUG-835` (#200), `TASK-826` (#216) / parent: carry-over Sprint 15 §6 `READ-S15-001` |
| Input / liaison | [`BUG-842`](../../sprint_14_plugin_crm/07_items/BUG-842_mobile_receivables_page_header_h1_collapsed_regression.md); `TR-S14-001` 1.11 §4.22 R-24/§5; evidence `qa-2026-12-28-r10/results-browser.json`, `results-new-finding.json`, ảnh `r10-01`–`r10-06`; `ui_ux_standards` §8–§9; `src/frontend/shared/components/page-header/page-header.component.html` |
| Write scope | `src/frontend/shared/components/page-header/page-header.component.html` (và CSS/shared component liên quan tối thiểu); browser verification; **không** sửa plugin screens trừ khi bất khả kháng, không AGENTS/rules/TR/QA evidence/`.spec.ts`; không sửa tài liệu ngoài `BUG-842`/`TASK-829` (PM/QA cập nhật) |

## 1. Mục tiêu và scope

- Sửa hồi quy High từ fix `BUG-835`: trên mobile `390×844`, CRM Receivables có nhiều action buttons làm title container `flex-1` co width 0 → `<h1>` wrap 13 dòng (cao 260px), header 273px, footer `#crm-receivable-list-footer` ngoài viewport (875–985 > 844), trang không cuộn.
- Giữ đủ mục tiêu gốc `BUG-835`: tiêu đề dài (Leads "Khách hàng tiềm năng") mobile `390×844` hiển thị đầy đủ, không truncate; 1 `<h1>`/màn, giữ stable `titleId`, overflow ngang 0, desktop `>=1280px` không hồi quy, 100% i18n/Zero-Emoji, 0 `console.error`.
- Không sửa riêng từng plugin screen nếu fix shared PageHeader layout đủ; ưu tiên layout responsive cho title + action buttons (ví dụ title chiếm đủ hàng trên mobile hoặc đảm bảo title width > 0 và header không phình, footer vẫn hiển thị trong viewport).

## 2. Các thao tác

- [ ] Developer tái hiện bằng browser đo DOM (mobile `390×844` CRM Receivables): title width 0/cao 260, header 273, footer 875–985; xác nhận nguyên nhân flex-basis 0 + actions `shrink-0`.
- [ ] Sửa `page-header.component.html` (và CSS shared nếu cần) sao cho title có bề rộng hiển thị đủ mọi màn mobile (kể cả có nhiều action buttons) và footer vẫn trong viewport; desktop không đổi hồi quy.
- [ ] Rebuild web (`node scripts/build-web-sme.mjs`) và web image/container để kiểm live; chạy browser kiểm tối thiểu: CRM Receivables mobile `390×844` (title đủ, width > 0, header gọn, footer visible), Leads mobile (đủ 3 dòng, footer visible), tất cả màn CRM khác (leads/customers/orders/quotations/contracts/returns/tickets/receivables/opportunities/reports), inventory/core/employee shared header regression mobile + desktop `1440×1000`; `overflow=0`, 1 visible `<h1>`, stable `titleId`, 0 `console.error`, touch >= 40px.
- [ ] Bàn giao PM/QA; QA retest vòng 11 (browser + regression) tạo evidence mới, cập nhật `TR-S14-001` 1.12; chỉ đóng Issue #219/#220/#200/#216 sau QA Verified.

## 3. Tiêu chí và kiểm chứng

- [ ] `browser.390x844.crm-receivables`: h1`#crm-receivable-header-title` width > 0, text đầy đủ "Công nợ phải thu" (không 13 dòng dọc), header không phình (không > ~?; footer visible), `#crm-receivable-list-footer` top/bottom trong `0..844`, `document.documentElement.scrollWidth <= innerWidth`, `overflow=0`.
- [ ] Leads mobile vẫn đạt (title đầy đủ, footer 725–835); tất cả màn CRM mobile/desktop đạt title 1 `<h1>` visible + footer visible (nếu màn có footer), inventory/core/employee shared header không hồi quy; `console.error = 0`.
- [ ] Không `.spec.ts`, không sửa migration/backend; `check-docs.mjs` 0 lỗi; `git diff --check` 0.
- [ ] QA retest evidence mới 100% (md5 unique/cross-dir overlap 0) nhúng `TR-S14-001` canonical; `BUG-842`/`BUG-835` verified.

## 4. Bàn giao và lịch sử

- **Dispatch 2026-12-28:** `sdlc-developer`; baseline `c6d55568280b05d2a075560797084096938c99d3`; evidence r10 QA.
- **Developer handoff 2026-12-28 (baseline `3259917d` + 2 dòng shared PageHeader; host token `d4c0b063f94a0b0e`; web image `08bcf9bb2763`):** CRM Receivables mobile `390×844` h1 **144×20/1 dòng** "Công nợ phải thu", header **81px**, footer **725–835 visible**, overflow 0, 1 visible h1, stable `titleId`, touch 0 bad, 0 console.error; Leads mobile `85×60/3 dòng` giữ nguyên; 66/66 verify pass; served==host==container 74/74; không chạm backend/migration; không tạo evidence (QA r11 tạo mới).
- **Trạng thái:** **Done — QA verified vòng 11 (2026-12-28, baseline `0f9a9ed0`, `TR-S14-001` 1.12; PM verified 2026-12-28; GitHub #220 Closed; PR #221 open)**; lịch sử: Fixed — chờ QA retest vòng 11 (2026-12-28, Developer handoff)

## 5. QA retest vòng 11 (2026-12-28)

- QA retest vòng 11 **Verified** (2026-12-28, `TR-S14-001` 1.12, baseline `0f9a9ed0`, branch `fix/sprint-14-carryover-bugs`; image backend `434312fe9ab4` / web `6f131b91b6d6`; token `d4c0b063f94a0b0e`): CRM Receivables mobile `390×844` **đạt** — `#crm-receivable-header-title` "Công nợ phải thu" **144×20/1 dòng** (`lineCount=1`, `clientWidth=scrollWidth=144`, `fullyVisible`), header `#crm-receivable-header` **81px**, footer `#crm-receivable-list-footer` **725–835** visible, `overflow=0`, 1 visible h1, stable `titleId`, touch 81/0 bad, 0 console.error; desktop `1440×1000` h1 144×20/1 dòng, header 45px, footer visible; Leads mobile 85×60/3 dòng, desktop 186×20, rail 840×700 150×40; toàn bộ 18 màn × 4 viewport (14 CRM + inventory 2 + core modules/roles) + 840×560 + employee shadow DOM desktop/mobile: `browser-r11` **95/95** (0 app console.error/pageerror, overflow 0, touch 0 bad, 0 raw key/emoji); host rebuild `node scripts/build-web-sme.mjs` exit 0 (191.3s, 11 module bundles) token `d4c0b063f94a0b0e`; web image rebuild `6f131b91b6d6`; host==image==served **435/435**, index md5 `48f7d108ccc702268eda711a7a8605e9`; root `styles-75Q3FL5R.css` 74,638B selectors **834/834/834** 0 diff; `min-w-24`/`max-w-full` có ở root + 11 module; static **37/37**; cache **9/9**; evidence r11 **26 ảnh mới** + 8 JSON/TXT + manifest (md5 unique/cross-dir overlap 0), ảnh `r11-01` (Hình 287), `r11-02`–`r11-05`, `r11-23`; `TR-S14-001` 1.12 §4.23 R-27/§5; chưa commit/push/đóng GitHub issue (#219/#220/#200/#216 — PM xử lý sau xác minh).
