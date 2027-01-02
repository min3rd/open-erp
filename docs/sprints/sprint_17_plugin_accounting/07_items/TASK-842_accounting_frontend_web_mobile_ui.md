# [TASK-842] Accounting Frontend Web/Mobile UI (`SCR-S17-00..19`) & 13-Locale Native i18n

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `TASK-842` / Task / Sprint 17 (`sprint_17_plugin_accounting`) |
| GitHub Issue | #239 (https://github.com/min3rd/open-erp/issues/239) |
| Severity / trạng thái | **High** / **Done** |
| Parent / depends_on | `FEAT-90` / `TASK-837`, `TASK-840`, `TASK-841` |
| Owner / reviewer | `sdlc-developer` / `sdlc-qa` |
| Write scope | `plugins/accounting/web/**`, `src/frontend/web/public/i18n/*.json`, `src/frontend/mobile/public/i18n/*.json` |

## 1. Mục tiêu
- Xây dựng `plugins/accounting/web` (`op-accounting-app`) đóng gói same-origin `/modules/accounting/main.js` phủ 20 màn hình `SCR-S17-00..19` & 80 hành động `ACT-S17-001..080`.
- Dùng 100% `@shared/*` (Sticky Scroll Table cố định header/footer mặc định 100 dòng/trang, Context Menu + Mobile Action Sheet `>= 40px`, Stacked Drawers, Split-View, `app-page-header` đúng 1 `<h1>`, URL-driven state, context continuity `openerp.ctx.v1.accounting.<tenantId>.<userId>`).
- Tích hợp 4 component sâu: `accounting-form-schema`, `accounting-doc-output-drawer` (13 ngôn ngữ, `VietQR`, `Watermark`), `accounting-proof-capture`, `accounting-audit-drawer`, kèm chế độ Mobile Ionic `390x844`.
- **13/13 ngôn ngữ bản ngữ** (`vi, en, zh-CN, ja, ko, es, fr, de, pt-BR, ru, ar, th, id`) cho module và host Web/Mobile, Zero-Emoji, **0 file `.spec.ts`**, drawer `maxTopDelta=0px`.

## 2. Tiêu chí kiểm chứng
- `node scripts/build-web-sme.mjs` PASS (13 module merged + `openerp-build-token`).
- Audit i18n 13/13 parity (`missing=0, extra=0, emojis=0, .spec.ts=0`).

## Kết quả nghiệm thu
- Trạng thái cuối: **Done** (2027-01-02).
- Kiểm chứng: [TR-S17-001](../08_testing/01_TR-S17-001_accounting_acceptance.md) (v1.1 PASS — `AccountingIntegrationTest` 4/4 PG16+Redis7, Arch/Registry 12/12, API 52/52, Browser R2 34/34) & [REV-S17-002](../09_review/02_REV-S17-002_independent_review.md) (0 Critical / 0 High mở).
