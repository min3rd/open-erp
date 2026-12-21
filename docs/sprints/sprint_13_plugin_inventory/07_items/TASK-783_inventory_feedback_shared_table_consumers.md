# [TASK-783] Đồng bộ footer bảng shared + mặc định 100 bản ghi cho module UI khác (attendance, catalog, document-template, form, organization, workflow)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-783 / Task follow-up Dev (thuộc Rework 5) / Sprint 13 — đợt bổ sung 2026-12-19 |
| Severity / trạng thái | **Medium** / **Done — Verified** — QA `TR-S13-001` 8.1 §19 `R5-F06` consumer doctpl/catalog/attendance footer Pass (23 Pass + 1 Blocked platform screens do thiếu credential); `BUG-771/778` Verified — Done |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-pm`, `sdlc-qa` |
| Cập nhật / input version | 2026-12-19 / [READ-S13-001](../00_READING_GUIDE.md) 2.8 · [FEAT-86](./FEAT-86_inventory_feedback_2026_12_19_rework5.md) · [BUG-762](./BUG-762_table_footer_obscured_all_tables.md) · [REFACTOR-31](./REFACTOR-31_default_page_size_100_and_rule_sync.md) · [DES-UI-S13-003](../06_designs/ui/03_DES-UI-S13-003_inventory_feedback_ui.md) §7 · [ADR-S13-010](../05_solutions/13_ADR-S13-010_shared_ui_table_error_detail_page_size.md) · [00_HANDOFF-S13-REWORK5-WEB.md](./00_HANDOFF-S13-REWORK5-WEB.md) §4 |
| depends_on / blocks / parent | `TASK-780` (shared đã sửa) / `TASK-781` QA / `FEAT-86` |

## 1. Lý do

Yêu cầu người dùng 2026-12-19 mục 6: “Tất cả các bảng đang để footer không hợp lý, tất cả đều đang bị che. và mặc định hiển thị phải là 100 record”. Shared `@shared` table/pagination đã được sửa ở `TASK-780`, nhưng các module UI ngoài inventory/core chưa nối `[table-footer]`/height chain và còn truyền default `size=20` (14 file trong `plugins/{attendance,catalog,document-template,form,organization,workflow}/web/src/**`). Cần đồng bộ để hoàn tất `AC-S13-005-06/07` trên phạm vi “tất cả các bảng”.

## 2. Write scope & kiểm chứng

Chỉ sửa `plugins/{attendance,catalog,document-template,form,organization,workflow}/web/src/**` (và `docs/.../TASK-783` + handoff `00_HANDOFF-S13-REWORK5-WEB2.md`). Không sửa `src/frontend/shared/**`, `src/frontend/web/**`, `src/frontend/mobile/**`, backend, inventory, rules, reading guide. Áp dụng pattern `app-table` `[table-footer]` + height chain + pagination default 100/options `[20,50,100,200]` theo `TASK-780`/DES-UI §7, giữ ID canonical; build `npm run web:build` EXIT 0, rebuild/restart chỉ `openerp-web`, kiểm healthy + md5 served, ghi log `.tmp/s13-rework5-web2-*.log`.

## 3. Triển khai (2026-12-19)

- Đã đồng bộ 28 file trong 6 module: attendance (4), catalog (8), document-template (13), form (1), organization (2), workflow (1) — chi tiết file, ID mới giữ canonical và màn không áp dụng footer tại [00_HANDOFF-S13-REWORK5-WEB2.md](./00_HANDOFF-S13-REWORK5-WEB2.md) §1–§2.
- `app-table` + `app-pagination` của catalog/document-template đã đưa pagination vào `[table-footer]`/`footerId`; form/workflow/organization/document-template studio dùng height chain + `scrollId` (không có phân trang do API `ListData`/bảng tĩnh); attendance bọc 14 cặp bảng native + `app-pagination` trong `.op-table-frame` (footer ngoài vùng cuộn).
- Mặc định `size=100`, options `[20,50,100,200]`: catalog-admin, catalog detail children, document-template (templates/outputs/emails/batch-jobs/settings mail/brands/params), attendance (signals đã 100 + service defaults → 100); giữ nguyên `size=200`/`size=100` cho nạp nội bộ; backend không sửa.
- Không thêm i18n key; thay glyph cấm có sẵn trong form/workflow bằng `app-icon`/CSS (Zero-Emoji); không `.spec.ts`, không inline template, không `#id` CSS, không sửa ngoài write scope.

## 4. Kiểm chứng (thật, log `.tmp/s13-rework5-web2-*.log`)

- `npm run web:build`: **EXIT 0** — 239.6s, 10 module bundles merged; dist 52,166,890 bytes/382 file (`.tmp/s13-rework5-web2-build.log`, `.tmp/s13-rework5-web2-build-metrics.log`).
- i18n: `npm run i18n:check` EXIT 0 (web vi 100%); parity vi/en 6 module PASS (document-template 601, form 330, workflow 196; không thêm key) — `.tmp/s13-rework5-web2-i18n-check.log`, `.tmp/s13-rework5-web2-i18n-parity.log`.
- Static check: PASS — 0 `.spec.ts`, 0 inline template, 0 emoji/glyph cấm, 0 default `size=20` trong màn hình, 0 file ngoài scope, 0 selector `#id` mới — `.tmp/s13-rework5-web2-static-check.log`.
- Docker/HTTP: `docker compose build web` + `docker compose up -d web` EXIT 0 — `openerp-web` healthy; HTTP `/` + 7 module `main.js` 200; md5 served == local (inventory + 6 module đã sửa); backend/postgres/redis vẫn healthy, không bị recreate — `.tmp/s13-rework5-web2-docker-*.log`.
- Chưa chạy: QA browser Dual-Mode (`TASK-781`) — không tự tuyên bố Pass/Done.

## 5. Ghi chú FIX1 Rework 5 (2026-12-19) — consumer impact shared

- Gói A FIX1 (`BUG-771`, work order [HANDOFF-S13-REWORK5-FIX1](./00_HANDOFF-S13-REWORK5-FIX1.md) 0.1) sửa chuỗi height dùng chung: `src/frontend/web/src/styles.css` thêm `main > router-outlet + *` flex column fill; `app-table` host thêm `flex min-h-0 min-w-0 flex-1 flex-col`; `app-module-web-component-loader`/`module-screen-host` host flex. Các consumer `app-table` (gồm 6 module TASK-783) hưởng lợi trực tiếp footprint footer, không cần sửa source plugin (không chạm `plugins/{attendance,catalog,document-template,form,organization,workflow}/web/**` trong FIX1).
- Smoke consumer thật desktop (`s13-fix1-web-consumer-smoke.log`): `/settings/modules` (table 804px, footer 925–987 visible, overflow 0, 0 ID trùng) và `/settings/apps/document-template/templates` (table 683px, footer 917–979 visible, overflow 0, 0 ID trùng) PASS. Các màn consumer còn lại (catalog, attendance, form, workflow, organization, doctpl templates/outputs/emails/batch-jobs) cần QA hồi quy footer/pagination trong `TR-S13-001` 8.1 (Dual-Mode).
- Chi tiết: [00_HANDOFF-S13-REWORK5-FIX1-WEB.md](./00_HANDOFF-S13-REWORK5-FIX1-WEB.md) 0.1 §2/§4/§5; không đổi trạng thái QA/không Done.
