# [HANDOFF-S13-REWORK5-WEB2] Developer — Đồng bộ footer bảng shared + mặc định 100 cho 6 module UI (TASK-783)

| Trường | Giá trị |
| :--- | :--- |
| ID / scope / phiên bản | `HANDOFF-S13-REWORK5-WEB2` / Sprint 13 — Rework 5 bổ sung (2026-12-19) — 6 module UI: attendance, catalog, document-template, form, organization, workflow / 0.1 |
| Trạng thái tài liệu / handoff | Draft (Developer lập, chuyển PM) / **In Review** — KHÔNG phải QA Pass/Done/Approved |
| Người giao / nhận | `sdlc-developer` / `sdlc-pm` (gate, điều phối) + `sdlc-qa` (`TASK-781`) |
| Input đã đọc (bản hiện hành) | [TASK-783](./TASK-783_inventory_feedback_shared_table_consumers.md) 0.1 · [BUG-762](./BUG-762_table_footer_obscured_all_tables.md) · [REFACTOR-31](./REFACTOR-31_default_page_size_100_and_rule_sync.md) · [00_HANDOFF-S13-REWORK5-WEB.md](./00_HANDOFF-S13-REWORK5-WEB.md) 0.1 §2/§4 · [DES-UI-S13-003](../06_designs/ui/03_DES-UI-S13-003_inventory_feedback_ui.md) §7 · [ADR-S13-010](../05_solutions/13_ADR-S13-010_shared_ui_table_error_detail_page_size.md) |
| Baseline | Branch `feat/sprint-13-rework4-inventory`, HEAD `486e18f5` + working tree Rework 5 chưa commit (gói 1 BE + gói 2 shared/core/inventory). Không commit/push, không reset/restore DB/Redis/volume, không chạm container `openerp-backend`/`openerp-postgres-primary`/`openerp-redis`; chỉ rebuild/restart `openerp-web`. |
| Write scope đã dùng | `plugins/attendance/web/src/**`; `plugins/catalog/web/src/**`; `plugins/document-template/web/src/**`; `plugins/form/web/src/**`; `plugins/organization/web/src/**`; `plugins/workflow/web/src/**`; `07_items/TASK-783_inventory_feedback_shared_table_consumers.md`; `07_items/00_HANDOFF-S13-REWORK5-WEB2.md`. **Không sửa `src/frontend/shared/**`, `src/frontend/web/**`, `src/frontend/mobile/**`, `plugins/inventory/**`, backend/migration, `.agents/**`, reading guide/TR/TP/guide hay item khác.** |

## 1. File đã thay đổi (28 file, chưa commit)

**Attendance (4 file):**
- `plugins/attendance/web/src/app/attendance-screen.component.html` — root/desktop height chain (`flex h-full min-h-0 flex-1 flex-col overflow-hidden`, `main min-h-0 flex-1 overflow-y-auto`); 14 cặp bảng + `app-pagination` (pag-1..9, 11..15) bọc trong `.op-table-frame` / `.op-table-scroll` + ID mới `attendance-screen-frame-<n>` / `attendance-screen-scroll-<n>`; pagination nằm ngoài vùng cuộn, luôn hiện; pag-3 (Approvals split-view) dùng `op-table-frame-fill`; giữ nguyên toàn bộ `paginationId` (`attendance-screen-pag-1..15`), `data-testid`, table columns/sort/context menu.
- `plugins/attendance/web/src/app/attendance-screen.component.ts` — `pageSizeOptions` đổi `[10,20,50,100]` → `[20,50,100,200]`; các signal size mặc định đã là `100`; URL sync `page/size` giữ nguyên.
- `plugins/attendance/web/src/app/attendance.service.ts` — default size của các method danh sách màn (`myRequests`, `requestInbox`, `adminRecords`, `timesheets`, `myTimesheets`) → `100`; giữ nguyên các chỗ nạp đầy đủ nội bộ (`size=200`, `size=100`, `page=1&size=200`).
- `plugins/attendance/web/src/styles.css` — thêm `.op-table-frame` (flex column, giới hạn chiều cao `min(70vh, calc(100dvh - 16rem))` khi hỗ trợ `dvh`), `.op-table-frame > .op-table-scroll` (flex-1/min-height 0/max-height none), `.op-table-frame > app-pagination` (shrink-0), `.op-table-frame-fill` + media query <1024px; không dùng selector `#id`.

**Catalog (8 file):**
- `plugins/catalog/web/src/app/features/catalog/catalog-admin.component.html` — height chain cho khu items + `app-table` (`class="flex min-h-0 flex-1 flex-col"`, `scrollId="catalog-admin-scroll"`, `footerId="catalog-admin-footer"`), chuyển `app-pagination` (giữ `catalog-admin-pagination`) vào `[table-footer]`; wrapper mobile `max-lg:h-[60dvh]`; tree/multi có vùng cuộn riêng; giữ toàn bộ ID dòng/cột/nút/reset canonical.
- `plugins/catalog/web/src/app/features/catalog/catalog-admin.component.ts` — `size` mặc định `100`; `pageSizeOptions` `[20,50,100,200]`; thêm host class flex cho component.
- `plugins/catalog/web/src/app/core/services/catalog-admin.service.ts` — `DEFAULT_PAGE_SIZE = 100` (UI vẫn gửi `size` tường minh).
- `plugins/catalog/web/src/app/catalog-plugin-shell.component.ts` + `.html` + `plugins/catalog/web/src/plugin-main.ts` — route mặc định `/all/-/100/1/-/list`; shell flex column bảo toàn height chain.
- `plugins/catalog/web/src/app/features/catalog/catalog-item-detail-drawer.component.{ts,html}` — children pagination mặc định `100`, options `[20,50,100,200]`, handler `onChildrenPageSizeChange`, danh sách children giới hạn `max-h-64 overflow-y-auto` để footer phân trang không bị cuộn khuất.
- `plugins/catalog/web/src/app/features/catalog/catalog-api-drawer.component.ts` — sample response/snippet dùng `size=100`/`size: 100`.

**Document-template (13 file):**
- `plugins/document-template/web/src/app/pages/template-registry.component.{html,ts}`, `output-history.component.{html,ts}`, `mail-log.component.{html,ts}`, `batch-jobs.component.{html,ts}` — bỏ wrapper cuộn ngoài; `app-table` nhận `[scrollId]`/`[footerId]`/`[scrollClass]` + host class flex-1, `app-pagination` (giữ nguyên `paginationId`) chuyển vào `[table-footer]`; default `size=100` và đọc URL `size ?? 100`; options `[20,50,100,200]` giữ nguyên; các ID canonical (`doctpl-*-table`, `doctpl-*-pagination`, row/action/columns) không đổi.
- `plugins/document-template/web/src/app/pages/settings.component.html` + `settings.component.ts` — 3 tab mail/brands/params có height chain + `[table-footer]` cho pagination (`doctpl-settings-*-pagination` giữ nguyên; thêm `doctpl-settings-*-scroll`/`-footer`); tab `sod` giữ vùng cuộn riêng; `mailSize`/`brandSize`/`paramSize` mặc định `100`, URL default `100` và bỏ khỏi URL khi bằng `100`.
- `plugins/document-template/web/src/styles.css` — rule `.op-doctpl-root app-table` đổi thành flex column (`min-height:0`, `min-width:0`, `max-width:100%`) để host tham gia height chain; `.doctpl-table-scroll` thêm `min-width:0`; giữ `thead sticky`/nowrap.

**Form (1 file):**
- `plugins/form/web/src/app/form-screen.component.html` — root/main height chain (`flex h-full min-h-0 flex-1 flex-col overflow-hidden`, main flex column); tab Forms: `app-table` (`class="flex min-h-0 flex-1 flex-col"`, `scrollId="form-screen-scroll-1"`, không có phân trang/footer); tab Responses: grid bounded + `app-table` (`scrollId="form-screen-scroll-2"`, `max-xl:h-[45dvh]`) + detail panel cuộn riêng; tab Builder height chain; tab Summary bọc vùng cuộn; thay các glyph cấm có sẵn (`⚠`, `✓`, `ℹ`, `✕`, `☐`, `★/☆`) bằng `app-icon`/CSS shape (Zero-Emoji).

**Organization (2 file):**
- `plugins/organization/web/src/app/org-screen.component.html` — root height chain; header/nav shrink-0; wrapper tab flex-1; `app-org-structure` host flex, `app-org-members`/`app-org-branch-access` cuộn riêng.
- `plugins/organization/web/src/app/org-structure.component.html` — root/grid 2 cột height chain (`max-xl:overflow-y-auto`); danh sách cây và graph có vùng cuộn; cột branches `app-table` (`class="flex min-h-0 flex-1 flex-col"`, `scrollId="organization-org-structure-scroll-1"`) không có phân trang/footer; ID canonical giữ nguyên.

**Workflow (1 file):**
- `plugins/workflow/web/src/app/workflow-screen.component.html` — root/main height chain; tab Inbox/Flows: `app-table` host flex + `scrollId="workflow-screen-scroll-1/2"`; tab Runs: grid bounded + `app-table` (`scrollId="workflow-screen-scroll-3"`, `max-xl:h-[45dvh]`) + detail panel cuộn riêng; tab Builder height chain; tab Reports vùng cuộn; thay `🔗`/`✓` có sẵn bằng `app-icon` (Zero-Emoji). Không có phân trang/footer (API trả `ListData` toàn bộ).

**Tài liệu cập nhật:** `07_items/TASK-783_inventory_feedback_shared_table_consumers.md`, `07_items/00_HANDOFF-S13-REWORK5-WEB2.md` (file này).

## 2. Màn đã áp dụng / không áp dụng footer

**Đã nối `[table-footer]` + footerId (hoặc frame footer tương đương) + height chain:**
- Catalog: `catalog-admin` bảng items (pagination `catalog-admin-pagination` trong footer `catalog-admin-footer`); `catalog-item-detail-drawer` danh sách children (pagination trong drawer, không dùng `app-table`).
- Document-template: `template-registry`, `output-history`, `mail-log`, `batch-jobs`, `settings` (mail/brands/params).
- Attendance: 14 bảng native có `app-pagination` (pag-1..9, 11..15) bọc `.op-table-frame` để pagination luôn nằm ngoài `.op-table-scroll`.

**Có height chain/sticky header nhưng không có phân trang/footer (không áp dụng `app-pagination`):**
- Form: `form-screen` tab Forms (`form-screen-tbl-1`) và tab Responses (`form-screen-tbl-2`) — API `FormService.list()/responses()` trả `ListData` toàn bộ, không có contract phân trang; chỉ nối height chain + `scrollId`, không thêm footer giả.
- Workflow: `workflow-screen` tab Inbox (`workflow-screen-tbl-1`), Flows (`workflow-screen-tbl-2`), Runs (`workflow-screen-tbl-3`) — `WorkflowService.definitions()/instances()/inbox()` trả `ListData`; chỉ nối height chain + `scrollId`.
- Organization: `org-structure` bảng branches (`organization-org-structure-tbl-1`) — `OrgService.getBranches()` trả `ListData`; chỉ nối height chain + `scrollId`.
- Document-template `studio` bảng source fields (`doctpl-studio-source-fields-table`): bảng tĩnh trong drawer, không phân trang; chỉ giữ tương thích CSS host flex (không phá layout), không thêm footer.
- Attendance các bảng native không có `app-pagination` (báo cáo, drawer, workflow catalog...) giữ nguyên `.op-table-scroll` (đã sticky thead + cuộn riêng); `admin-shifts` là lưới card không phải bảng nên không bọc frame.

**Ghi chú kỹ thuật:**
- Không thay đổi bất kỳ `paginationId`/`tableId`/row ID canonical nào; chỉ thêm ID mới theo prefix module (`attendance-screen-frame/scroll-*`, `catalog-admin-scroll/footer`, `doctpl-*-scroll/footer`, `form-screen-scroll-*`, `workflow-screen-scroll-*`, `organization-org-structure-scroll-1`).
- Không thêm i18n key mới (tái sử dụng key hiện có); vi/en parity không đổi. Không sửa backend (backend vẫn default 20); UI gửi `size` tường minh.
- Không viết `.spec.ts`; không thêm inline template; không thêm thư viện; không dùng selector `#id` trong CSS; không đổi API contract.

## 3. Kiểm chứng đã chạy thật (log `.tmp/s13-rework5-web2-*.log`)

| Lệnh / kiểm tra | Môi trường | Kết quả | Log / số liệu |
| :--- | :--- | :--- | :--- |
| `npm run web:build` | local repo, final clean run sau toàn bộ sửa đổi | **EXIT 0** — 239.6s, 10 module bundles merged | `.tmp/s13-rework5-web2-build.log`; `dist/web/browser` = 52,166,890 bytes / 382 file; `modules/catalog/main.js` = 444,321 bytes md5 `6cbb0784f7a6e46214b0ad294444511e`; `modules/org-structure/main.js` = 353,379 bytes md5 `c23dce5314bc3a47af37f1ab6d44fb16`; `modules/form/main.js` = 534,180 bytes md5 `ce1b022c4a7edc248a777f542d3b2aad`; `modules/workflow/main.js` = 364,559 bytes md5 `1816c9a0c0a5bf193c654168d7586798`; `modules/attendance/main.js` = 621,154 bytes md5 `40000a940559a1193bda45129467a296`; `modules/document-template/main.js` = 670,763 bytes md5 `129fa4d422df45d8ae17b9a8a9437433`; `modules/inventory/main.js` = 1,166,225 bytes md5 `a12284b5039699c5fe4dea0bd17ecb3f`; core `main-MDIBKR3C.js` = 22,905 bytes md5 `227b62665451933786a0f0a67d29db4b` (không đổi). Cảnh báo budget plugin có sẵn (catalog/org/form/workflow/attendance/document-template/employee/office), không chặn exit. `.tmp/s13-rework5-web2-build-metrics.log` |
| `npm run i18n:check` | local repo | **EXIT 0** — web vi 100% (0 missing); các locale khác INCOMPLETE có sẵn từ trước, không do đợt này | `.tmp/s13-rework5-web2-i18n-check.log` |
| Parity vi/en 6 module web (script node) | `plugins/{attendance,catalog,document-template,form,organization,workflow}/web/src/i18n` | **PASS** — document-template vi/en 601/601 (0 diff), form vi/en 330/330 (0 diff), workflow vi/en 196/196 (0 diff); attendance/catalog/organization không có thư mục i18n riêng (dùng dictionary core, không đổi); không thêm key mới | `.tmp/s13-rework5-web2-i18n-parity.log` |
| Static self-check | 28 file trong write scope | **PASS** — 0 `.spec.ts`, 0 inline template, 0 emoji/glyph cấm trong file đã sửa (`⚠ ✓ ✕ ☐ ★ ☆ ℹ 🔗`), 0 default `size=20` còn lại trong màn hình (chỉ còn `size=100/200` nạp nội bộ), 0 file ngoài `plugins/*/web/src/**`, 0 selector `#id` CSS mới; toàn bộ `paginationId`/`tableId` canonical cũ được giữ, ID mới không trùng | `.tmp/s13-rework5-web2-static-check.log` (`RESULT PASS`) |
| Kiểm tra ID mới trong bundle đã build | `dist/modules/*/main.js` | **PASS** — thấy `catalog-admin-footer`, `organization-org-structure-scroll-1`, `form-screen-scroll-1`, `workflow-screen-scroll-1`, `attendance-screen-frame-1`, `doctpl-batch-footer` | lệnh grep trên bundle local |
| `docker compose ps` baseline | Docker | `openerp-backend`/`openerp-postgres-primary`/`openerp-redis`/`openerp-web` đều healthy trước khi rebuild web | `.tmp/s13-rework5-web2-docker-before.log` |
| `docker compose build web && docker compose up -d web` + HTTP/md5 | Docker (chỉ service `web`) | **EXIT 0** — image `openerp/openerp-web:sme-local` build xong; `openerp-web` Recreated/Healthy; `openerp-backend`/`openerp-postgres-primary`/`openerp-redis` không bị recreate (vẫn healthy, created 2h/38h/6h); HTTP `/` 200; `/modules/{inventory,catalog,attendance,document-template,form,workflow,org-structure}/main.js` đều 200; md5 served == local: inventory `a12284b5039699c5fe4dea0bd17ecb3f`, catalog `6cbb0784f7a6e46214b0ad294444511e`, attendance `40000a940559a1193bda45129467a296`, document-template `129fa4d422df45d8ae17b9a8a9437433`, form `ce1b022c4a7edc248a777f542d3b2aad`, workflow `1816c9a0c0a5bf193c654168d7586798`, org-structure `c23dce5314bc3a47af37f1ab6d44fb16` (khớp toàn bộ 7 module kiểm); `/i18n-inventory/vi.json` 200 | `.tmp/s13-rework5-web2-docker-build.log`, `.tmp/s13-rework5-web2-docker-up.log`, `.tmp/s13-rework5-web2-docker-http.log`, `.tmp/s13-rework5-web2-docker-after.log` |

## 4. Giới hạn / rủi ro / việc QA cần kiểm

- **Chưa chạy QA browser Dual-Mode** (Playwright/device emulation, screenshot nghiệm thu, `overflow=0`, touch ≥40px, 0 `console.error` runtime) — thuộc `TASK-781` (QA), không tự tuyên bố Pass.
- **Attendance vẫn dùng bảng native** (không migrate sang `app-table` trong phạm vi này): footer pagination được cố định bằng `.op-table-frame` (flex column) thay vì slot `[table-footer]` của shared; cần QA kiểm desktop + mobile 390×844 (trên mobile 390px màn attendance dùng layout mobile riêng không có các bảng này; desktop kiểm frame/footer và sticky thead).
- **Form/Workflow/Organization/Document-template studio** không có phân trang (API `ListData` / bảng tĩnh); chỉ height chain + cuộn vùng dữ liệu; không có footer tổng. Nếu PM/Architect muốn bổ sung pagination cho các API đó cần task + contract riêng.
- **Chuẩn hóa emoji trong file đã chạm:** `form-screen.component.html`, `workflow-screen.component.html` có glyph cấm từ trước (`⚠ ✓ ℹ ✕ ☐ ★/☆ 🔗`) đã thay bằng `app-icon`/CSS; các ký hiệu typographic cũ khác (`→`, `↵`, `•`, `×`...) không phải emoji và giữ nguyên.
- Cảnh báo budget bundle của plugin (form/workflow/attendance/document-template/org/employee/catalog) là cảnh báo có sẵn khi build production, không chặn exit code; không thay đổi `angular.json` (ngoài write scope).
- `catalog-item-detail-drawer` hiển thị pagination children khi `totalPages > 1` hoặc `children.length > 20` (để đổi được 20/50/100/200 khi có nhiều con); nếu QA kỳ vọng luôn hiện footer cho mọi danh sách cần xác nhận lại với PM.
- Không có unit test frontend theo quy tắc (không viết `.spec.ts`); QA cần kiểm runtime.

## 5. Việc tiếp theo cho QA (`TASK-781`)

1. Catalog admin: bảng items desktop + mobile 390×844 — header cố định, chỉ tbody cuộn, footer `catalog-admin-footer`/`catalog-admin-pagination` luôn hiện; default 100, đổi 20/50/100/200; `size` lưu URL/F5 (route `/all/-/100/1/-/list`); tree/multi vẫn cuộn đúng; drawer detail children pagination default 100.
2. Document-template: templates/outputs/emails/batch-jobs + settings mail/brands/params — footer trong `[table-footer]` không bị che, default 100, options `[20,50,100,200]`, F5 giữ `size/page`; tab sod vẫn cuộn; studio source-fields bảng tĩnh không vỡ layout.
3. Form: tab Forms/Responses — header bảng cố định, chỉ tbody cuộn, không tràn ngang mobile; Responses detail panel cuộn riêng; builder/summary vẫn cuộn được.
4. Workflow: Inbox/Flows/Runs — bảng cuộn trong vùng, footer/detail không bị che; builder/reports cuộn đúng; icon thay emoji hiển thị đúng.
5. Organization: cây/list/graph + branches table cuộn đúng desktop/mobile; tab members/branch-access cuộn đúng; không tràn ngang 390×844.
6. Attendance desktop: 14 bảng có pagination — footer nằm trong frame, không bị che; Approvals split-view (pag-3) desktop/mobile; default size 100, options `[20,50,100,200]`; mobile layout 390×844 không tràn.
7. Bất biến chung: 0 emoji, 100% i18n vi/en, stable ID canonical không đổi, không modal thay drawer, không `fetch()` mới, không `#id` selector CSS mới, không `.spec.ts`, 0 `console.error`.

## 6. Xác nhận phạm vi

- Không commit/push; không reset/xóa DB/Redis/volume; không chạm container backend/postgres/redis; chỉ rebuild/restart `openerp-web`.
- Không sửa confirmation/design/test plan/TR/evidence/index/ID của PM; không sửa item khác ngoài `TASK-783`.
