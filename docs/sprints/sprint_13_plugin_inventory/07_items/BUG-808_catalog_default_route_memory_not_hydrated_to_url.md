# [BUG-808] Catalog route mặc định áp bộ lọc từ bộ nhớ cho dữ liệu/control nhưng không hydrate URL (giữ `/all/-/100/1/-/list`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-808 / Bug P1-A URL-first hydration — catalog admin / Sprint 13 — follow-up 5 (2026-12-21) |
| Severity / trạng thái | **Medium** / **Verified — Done** (owner `sdlc-developer`; QA phát hiện TR 8.10; sửa xong 2026-12-22; QA retest TR 8.11 §30 ngày 2026-12-22 — Pass thật) |
| Reporter / owner-agent | `sdlc-qa` (HANDOFF-S13-FOLLOWUP5-QA 0.3, P1-A catalog); đề nghị `sdlc-developer` sửa `plugins/catalog/web/src/app/features/catalog/catalog-admin.component.ts` / `catalog-plugin-shell.component.ts` |
| AC / flow / mức | `AC-S13-006-07` (P1-A catalog: filter/status/as_of/relation/view URL-first + nhớ, hydrate replace khi URL thiếu/không khai báo, URL đúng); DES-UI-S13-005 §5.3 "áp bộ nhớ → một lần `listState.set(patch, keyword, extraQuery, { history: 'replace' })` (replaceUrl)"; `S-F87-13` · **Medium** (dữ liệu/control vẫn theo memory nên chức năng chính chạy; URL sai/không phản ánh trạng thái, history có push — bookmark/share/F5 dựa vào memory thay vì URL) |
| Cập nhật / input version | 2026-12-22 / [TR-S13-001 8.11 §30](../08_testing/01_TR-S13-001_inventory_acceptance.md) · [TR-S13-001 8.10 §29](../08_testing/01_TR-S13-001_inventory_acceptance.md) · DES-UI-S13-005 §5.3 |
| depends_on / blocks / parent | parent: [FEAT-87](./FEAT-87_context_continuity_minimal_actions.md); liên quan `TASK-798`; liên quan [BUG-806](./BUG-806_catalog_items_api_500_relation_type_filter.md) (cùng màn catalog, lỗi backend riêng) |

## 1. Hiện tượng (đo thật 1440×1000, admin, tenant T1)

- Thiết lập memory catalog tenant: mở `/settings/apps/catalog/COMMUNE/-/100/1/-/list?status=INACTIVE&view=tree` → memory `sections.tenant = {filter:"COMMUNE", status:"INACTIVE", view:"tree"}` (đạt).
- Mở route mặc định `/settings/apps/catalog` (và cả `/settings/apps/catalog/all/-/100/1/-/list`):
  - URL cuối: `/settings/apps/catalog/all/-/100/1/-/list` — **không có** `COMMUNE` ở path, **không có** `status=INACTIVE`/`view=tree` trên query.
  - History: `replace` `/settings/apps/catalog` rồi **`push`** `/settings/apps/catalog` (không phải replace của hydrate).
  - Control/nguồn dữ liệu lại **đã áp dụng memory**: select `#catalog-admin-filter-status` = `INACTIVE`, nút view `#catalog-admin-view-tree` `aria-pressed="true"`, request dữ liệu là `GET /api/v1/catalog/types/COMMUNE/items?status=INACTIVE&page=0&size=100` (đúng type COMMUNE) dù URL nói `/all/...`.
- Hệ quả: URL không phản ánh trạng thái thực (copy/share URL mất filter/status/view; URL nói `all` nhưng dữ liệu là `COMMUNE`); vi phạm URL-first/reflect và replace (history push).
- Đối chứng đạt: thao tác người dùng trên `/catalog` (chọn type, status, as_of, relation, view) ghi URL + memory đúng (`catalog.user_edits_url_and_memory` Pass); deep link `?status=ACTIVE&view=multi` thắng memory và cập nhật memory (`catalog.deeplink_wins_url_first_updates_memory` Pass); các module khác (`employee`, `modules`, `sample-records`, `doctpl`) hydrate URL bằng replace Pass.

## 2. Kết quả mong đợi

- Khi URL ở route mặc định/`filter=all` và memory có `filter` hợp lệ theo `types()` + `status/as_of/relationType/view` hợp lệ: sau khi `types()` sẵn sàng phải cập nhật URL **một lần bằng replace** (`/settings/apps/catalog/<CODE>/...?status=...&view=...`), không push history, rồi mới tải dữ liệu; không tải item trước khi hydrate; control và URL khớp nhau.
- Deep link có `filter/status/as_of/relation_type/view` vẫn thắng memory; memory cập nhật theo URL; các module khác giữ nguyên.

## 3. Bước tái hiện & evidence

1. (Admin) mở `/settings/apps/catalog/COMMUNE/-/100/1/-/list?status=INACTIVE&view=tree` (hoặc chọn type COMMUNE + status INACTIVE + view tree qua UI) → xác nhận memory `tenant.filter=COMMUNE, status=INACTIVE, view=tree`.
2. Mở `/settings/apps/catalog` → quan sát URL vẫn `/settings/apps/catalog/all/-/100/1/-/list`, history có push; nhưng control INACTIVE/tree và request dùng `types/COMMUNE/items?status=INACTIVE`.
3. Lặp lại với `/settings/apps/catalog/all/-/100/1/-/list` → cùng kết quả.

- Evidence: `08_testing/evidence/followup5-2026-12-21/data/p1-quickwins.json` — check `catalog.default_route_hydrates_filter_status_view_replace` (detail `url: /settings/apps/catalog/all/-/100/1/-/list`, `hist: [replace /settings/apps/catalog, push /settings/apps/catalog]`, `status: INACTIVE`), `catalog.user_edits_url_and_memory`, `catalog.deeplink_wins_url_first_updates_memory`; chi tiết `details.catalogHydrate`; ghi chú network probe (request `types/COMMUNE/items?status=INACTIVE`); ảnh `f07-p1-quickwins/1440x1000/04-catalog-filters-tree-memory.png` (trạng thái sau chỉnh sửa).

## 4. Phân tích kỹ thuật gợi ý (QA đọc code, không sửa)

- `catalog-admin.component.ts` `applyStateInternal` áp `filter/status/as_of/relation_type/view` từ memory vào signal/state nhưng nhánh route mặc định/`all` không gọi `listState.set(..., { history: 'replace' })` đồng bộ URL; `catalog-plugin-shell.component.ts` emit default route `/all/-/100/1/-/list` bằng push trước khi hydrate xong.
- Đề xuất: sau khi `types()` load và memory filter hợp lệ, gọi một lần `listState.set`/emit route với `history: 'replace'` (gồm cả filter code ở path + query status/as_of/relation_type/view), chờ emit rồi mới `loadItemsIfNeeded`; tránh push cho bước mặc định.

## 5. Lịch sử

| Phiên bản | Ngày | Người cập nhật | Trạng thái | Nội dung |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-21 | `sdlc-qa` | **Open** | QA follow-up 5 (P1-A catalog) phát hiện route mặc định áp memory cho data/control nhưng URL không hydrate (vẫn `/all/...`, push history); evidence JSON + ảnh |
| 0.2 | 2026-12-22 | `sdlc-developer` | **Fixed — chờ QA retest** | Hydrate URL một lần bằng replace sau `types()`, shell default replace + chống emit trùng, guard navigation/query key; smoke Dev `/catalog` + `/all/...`/edits/deep link Pass; chờ QA retest TR 8.11 |
| 0.3 | 2026-12-22 | `sdlc-qa` | **Verified — Done** | QA retest TR 8.11 §30 trên bundle served 5B: `/settings/apps/catalog` và `/all/-/100/1/-/list` hydrate URL `COMMUNE/...?status=...&relation_type=...&view=...` bằng replace 0 push trước khi tải dữ liệu lọc; deep link thắng; query-only/click type hoạt động; 10/10 check Pass |

## 6. Fix Dev (2026-12-22) — Fixed, chờ QA retest

- **Nguyên nhân:** route mặc định/`all` áp memory vào control/dữ liệu nhưng không đồng bộ URL (chỉ cập nhật signal, không gọi `listState.set(replace)`); shell catalog emit route mặc định bằng push và emit trùng sau khi host route áp dụng; trong quá trình sửa phát hiện thêm lỗi phụ do hydration/guard: navigation click loại bị re-entrant hydration hủy, query-only edits không tải lại do state key thiếu query params — đã sửa cùng đợt.
- **Sửa:** `CatalogPluginShellComponent` đánh dấu default route là replace, bỏ emit trùng liên tiếp; `CatalogAdminComponent` hydrate memory một lần duy nhất sau khi `types()` sẵn sàng bằng một `listState.set(patch, keyword, extra, { history: 'replace' })` gồm filter/status/as_of/relation_type/view; thêm guard `hydrating`/`uiNavigationPending` trì hoãn emission trung gian, key chống apply trùng gồm query params, và tắt fallback memory sau lần hydrate đầu để thao tác người dùng không bị ghi đè; query-only edits vẫn reload dữ liệu.
- **File:** `plugins/catalog/web/src/app/catalog-plugin-shell.component.ts`, `plugins/catalog/web/src/app/features/catalog/catalog-admin.component.ts`.
- **Kiểm chứng Dev (Playwright/Chromium trên bundle served, không phải QA Pass):** thao tác người dùng (chọn COMMUNE, status INACTIVE, relation HIERARCHY, view tree) → URL `/settings/apps/catalog/COMMUNE/-/100/1/-/list?status=INACTIVE&relation_type=HIERARCHY&view=tree`, memory `tenant` khớp; mở `/settings/apps/catalog` và `/settings/apps/catalog/all/-/100/1/-/list` → hydrate URL một lần bằng replace, 0 push, control/URL khớp; deep link `?status=ACTIVE&view=multi` thắng memory và cập nhật memory; 0 `console.error`/response 500. Chi tiết: `00_HANDOFF-S13-FOLLOWUP5B-DEV.md` 0.2 §6.5.

## 7. QA retest (TR-S13-001 8.11 §30 — 2026-12-22) — Verified — Done

- **Kết quả:** **Pass 10/10** — `data/bug-808.json`; ảnh Hình 30-43..30-44 (`f06-bug808-catalog-default-route/1024x800/01-catalog-default-route-hydrated-commune-inactive-tree-1024x800.png`, `1440x1000/02-catalog-deeplink-active-multi-wins.png`).
- **Đo thực:** thao tác thật (type COMMUNE, status INACTIVE, relation HIERARCHY, view tree) → URL `/settings/apps/catalog/COMMUNE/-/100/1/-/list?status=INACTIVE&relation_type=HIERARCHY&view=tree`, memory tenant 111 B; `/settings/apps/catalog` hydrate URL bằng `replace` (**0 push**) **trước** khi tải dữ liệu: các request item đều `types/COMMUNE/items?relation_type=HIERARCHY&status=INACTIVE&page=0&size=100` (không request unfiltered), control status INACTIVE/relation HIERARCHY/viewTree true khớp URL; `/settings/apps/catalog/all/-/100/1/-/list` hydrate y hệt; deep link `?status=ACTIVE&view=multi` thắng memory + cập nhật memory; query-only edit status INACTIVE cập nhật URL + reload dữ liệu lọc; click type JOB cập nhật path + tải dữ liệu JOB; 0 console/pageerror/500. Quan sát (không phải defect): sau khi click JOB từ COMMUNE, URL vẫn giữ `relation_type=HIERARCHY` (JOB chỉ cho `CLASSIFICATION`/`ALLOCATION`) → request 200 rỗng, control relation rỗng.
