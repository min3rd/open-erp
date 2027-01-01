# [TASK-835] Frontend `plugins/purchasing/web` (`SCR-S15-00..16`, Desktop & Mobile)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `TASK-835` / Task / Sprint 15 (`sprint_15_plugin_purchasing`) |
| GitHub Issue | #228 (https://github.com/min3rd/open-erp/issues/228) |
| Severity / trạng thái | **High** / **Done (`CLOSED` — PR #230 Open, Pending Owner merge)** |
| Parent / depends_on | `FEAT-89` / `TASK-833`, `TASK-834` |
| Owner / reviewer | `sdlc-developer` / `sdlc-qa` |
| Write scope | `plugins/purchasing/web/**`, `src/frontend/shared/enums/purchasing.enum.ts`, `src/frontend/shared/enums/index.ts`, `src/frontend/web/angular.json`, `scripts/build-web-sme.mjs`, `src/frontend/web/public/i18n/{vi,en}.json` |

## 1. Mục tiêu
- Xây dựng web component `op-purchasing-app` đóng gói same-origin `/modules/purchasing/main.js` (không `.spec.ts`).
- Phủ trọn bộ màn hình `SCR-S15-00..16` (Desktop + Mobile responsive Ionic layout `>= 40px` touch target, `overflow=0`): Home, Suppliers, Supplier 360 (nested routes), AVL/Pricelist/Scorecard, Budgets, PR (reorder/CRM demands/consolidate), RFQ + Bid Matrix Split-View + BAFO, Blanket Orders, PO + Change Order + Schedules, SES, Landed Cost, Bills + 3-Way Match 3-col Split-View, AP/Payments/Aging/Reports, Returns/Debit Notes, Audit 4-layer drawer, Doc-output drawer, Settings/SME Starter Pack/Demo Data.
- Tuân thủ `@shared/*`, 1 `<h1>`/màn, 100% i18n `vi`/`en` parity, Zero-Emoji, sticky header/footer table, URL-synced filters/tabs/drawers, stable element IDs `purchasing-*`, context continuity.

## 2. Tiêu chí kiểm chứng
- `node scripts/build-web-sme.mjs` build thành công 12 module bundles, `styles.css?v=<build-token>` được inject.

## 3. Bằng chứng hoàn thành (2027-01-01)
- Thiết kế lại toàn bộ `plugins/purchasing/web` đồng bộ với `@shared/*` & `plugins/crm/web`: nav 2 tầng `app-purchasing-nav` + off-canvas mobile `?nav=1`, `app-purchasing-data-view` (dùng `app-page-header`, `app-table-columns`, `app-filter-toolbar`, `app-tab-strip`, `app-table`, `app-pagination` 100 mặc định, `app-badge shape="sharp"`, `app-context-menu`), `app-drawer`, `app-form-grid`, `app-sharp-input/select/toggle/button`, `purchasing.enum.ts`.
- Sửa 6 tên icon sidebar trái trong `ModuleRegistry.java` khớp `ICON_DATA`.
- Khớp 100% API↔DTO (`PurchasingDtos.java`): `/suppliers/{id}`, `payment_hold_pending_bank`, `score_grade`, `invoice_series`/`invoice_number`, `grand_total`, `valid_from`/`valid_to`, `budget_limit`/`actual_spent`/`remaining_amount`, `pricelists` paged, `ap/aging` rows, `bid-matrix` `rows/cells`; căn thẳng hàng thanh nút `XOA DEMO`.
- Audit i18n/icon/emoji: **278/278 key** sử dụng (`322` key merged VI/EN), `0` thiếu, `0` lệch parity, `0` emoji, `0` chuỗi hardcode, `32/32` icon hợp lệ.
- `ng build purchasing-plugin` EXIT 0; Docker `openerp-web` build EXIT 0 (`main.js` `430054` bytes, `Cache-Control: no-cache`, `openerp-build-token=94db07e7a38079de`).
- Dual-Mode Browser QA R2 (`TR-S15-001` v1.0): **32/32 PASS, 0 FAIL, 0 console/page errors, 0 raw i18n keys (VI+EN), 0 overflow, `h1=1`/màn**.
- Cập nhật R3 (`TR-S15-001` v2.0, `REV-S15-002`): **13/13 ngôn ngữ bản ngữ (`439` key/locale, `sameAsEn`: 0–8)** + host Web/Mobile **13/13 × 18 key**; căn chỉnh **13 drawer/form (`maxTopDelta=0px`, height `30..34px`)**; hoàn thành secondary drawers, `purchasing-form-schema`, `purchasing-doc-output-drawer` (default `currentLang()`, 13 ngôn ngữ), `purchasing-proof-capture`; Browser R3 **39/39 PASS, 0 console/page errors, `leakedEn=0` (VI/EN/JA/ZH-CN/AR-RTL/Mobile)**; `main.js` `755510` bytes (`openerp-build-token=6c987043fe8f45d9`).
