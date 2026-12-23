# [BUG-816] "Bỏ ngữ cảnh" (forget) không xóa `filters.branch_id` trong bộ nhớ → sang màn khác chi nhánh vừa quên được áp lại từ Context Continuity

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-816 / Bug Context Continuity (forget/xóa bộ nhớ) / Sprint 14 (2026-12-22) |
| Severity / trạng thái | **Medium** / **Verified** (QA retest 2026-12-23 — `TR-S14-001` 1.1) (owner `sdlc-developer`; QA phát hiện ở kịch bản Context Continuity; vi phạm "bỏ chọn xóa cả URL + bộ nhớ", không chặn luồng chính) |
| Reporter / owner-agent / reviewer | `sdlc-qa` / `sdlc-developer` / QA |
| Cập nhật / baseline / môi trường | 2026-12-22 / branch `docs/sprint-14-crm-monolith-rework`, HEAD `9bf01cbb6ab0f1c474667f99cd3f981122a8c735` + working tree (96 file) / stack QA local (`openerp-web` :8080), tenant `qa-s14-crm`, admin user `5e14c000-…-0001` |
| Input / dependency / write scope | `CONF-S14-001` 3.0 (Context Continuity), `DES-UI-S14-001` §5 ("bỏ chọn xóa cả URL + bộ nhớ"), `TP-S14-001` §4.2, `TR-S14-001` 1.0 §Context; write scope gợi ý: `plugins/crm/web/src/app/core/crm-working-context.service.ts` (`forgetContext`/`hydrateList`) |

## 1. Hiện tượng và hệ quả

Sau khi chọn ngữ cảnh chi nhánh (ví dụ CN-HCM) và bấm nút "Bỏ ngữ cảnh" (`#crm-context-btn-forget`), URL và section `context` được xóa đúng, nhưng section `filters` trong localStorage vẫn giữ `branch_id` của chi nhánh vừa quên. Khi điều hướng sang màn danh sách khác (Orders), `hydrateList` đọc `filters.branch_id` từ bộ nhớ và **áp lại `?branch=<CN-HCM>`** — chi nhánh vừa "quên" tự quay lại, người dùng phải bỏ chọn lần nữa.

Đo thật (admin, `openerp.ctx.v1.crm.5e14c0de-0000-4000-8000-000000000001.5e14c000-0000-4000-8000-000000000001`):
- Trước forget: URL `/settings/apps/crm/leads?branch=<CN-HCM>&status=NEW&size=20`; bộ nhớ `{table:{size:20}, filters:{branch_id:<CN-HCM>, status:NEW}, context:{branch_id:<CN-HCM>}}`.
- Sau click forget: URL `/settings/apps/crm/leads?status=NEW&size=20` (đúng), bộ nhớ `{table:{size:20}, filters:{branch_id:<CN-HCM>, status:NEW}}` — `context` đã xóa nhưng `filters.branch_id` còn.
- Sang `/settings/apps/crm/orders`: URL `/settings/apps/crm/orders?branch=<CN-HCM>&size=20`; select ngữ cảnh = CN-HCM.

## 2. Tái hiện

1. Đăng nhập admin tenant `qa-s14-crm`, mở `/settings/apps/crm/leads?branch=<CN-HCM>&status=NEW&size=20`.
2. Bấm `#crm-context-btn-forget`.
3. Kiểm tra `localStorage['openerp.ctx.v1.crm.<tenantId>.<userId>']`: `sections.filters.branch_id` vẫn là `<CN-HCM>`.
4. Mở `/settings/apps/crm/orders` → URL có `?branch=<CN-HCM>`, chip chi nhánh hiển thị CN-HCM.

## 3. Actual và expected

- **Actual:** forget chỉ xóa section `context` + query URL; `filters.branch_id` còn trong bộ nhớ và được tái áp dụng ở màn kế tiếp.
- **Expected (DES-UI §5 "Hiển thị & xóa"):** bỏ chọn xóa cả URL **và bộ nhớ** — sau forget, mọi màn sau không được tự áp lại chi nhánh đó (chip "Tất cả", URL không có `branch`).
- **Evidence:** `.tmp/qa-s14/results-browser-routes.json` (`ctx.forget` Pass nhưng `ctx.forget.persists-next-screen` Fail), `.tmp/qa-s14/logs/browser-routes.log`, output probe `.tmp/qa-s14/probe-ctx2.mjs`.

## 4. Sửa và re-test

| Lần / baseline / môi trường / lệnh-bước | Actual / expected | Kết quả | Evidence / QA / ngày |
| :--- | :--- | :--- | :--- |
| Lần 1 / HEAD `9bf01cbb` + working tree / stack QA local / `browser-routes.mjs` (C) + `probe-ctx2.mjs` | `filters.branch_id` còn; orders nhận lại `?branch=CN-HCM` / không tái áp dụng sau forget | **Fail** | `results-browser-routes.json` / `sdlc-qa` / 2026-12-22 |
| Fix vòng 1 / HEAD `9bf01cbb` + working tree (2026-12-22) / build local `ng build crm-plugin` + `build-web-sme` + probe Playwright local dist (admin, seed context/filters branch CN-HCM) | Trước: forget chỉ xóa `context`, còn `filters.branch_id`, sang Orders tái áp dụng `?branch=CN-HCM`. Sau: `CrmWorkingContextService.forgetContext()` xóa cả `context` + `filters.branch_id`/`filters.pipeline_id`; `setContext` đồng bộ `filters`; probe: sau forget URL `?status=NEW&size=20`, memory `filters={status:NEW}` (không còn branch), sang `/settings/apps/crm/orders` URL `?size=20`, 0 request `branch_id=CN-HCM`, memory không còn branch | **Fixed — chờ QA retest** (probe local dist; build exit 0) | `.tmp/dev-814/probe2.log` / `sdlc-developer` / 2026-12-22 |
| QA retest 2026-12-23 (`TR-S14-001` 1.1) / HEAD `9bf01cbb` + working tree + `TASK-814`/`TASK-815`; image backend `c353167ad755`, web `5a25aaa82588`; token `3a3e73eae15a5e18`; tenant `qa-s14-crm`; `browser-routes.mjs` | `ctx.forget`: URL bỏ context + q, `context=null`, `filters=null`; mở `/orders` kế tiếp URL sạch, không tái áp `?branch=` / kỳ vọng forget xóa URL + bộ nhớ (`context` + `filters.branch_id`), màn sau không tái áp | **Verified** | `results-browser-routes.json` `ctx.forget*` / `sdlc-qa` / 2026-12-23 |

## 5. Bàn giao

- Chuyển `sdlc-developer` cho `forgetContext()` xóa cả `filters.branch_id`/`filters.pipeline_id` (hoặc không hydrate context từ `filters` khi context trống).
- **Fix vòng 1 (2026-12-22) — `sdlc-developer`:** sửa `plugins/crm/web/src/app/core/crm-working-context.service.ts` (`forgetContext` xóa `context` + `filters.branch_id`/`filters.pipeline_id`; `setContext` patch cả hai section). QA retest luồng forget → điều hướng Leads/Customers/Orders/Tickets, xác nhận URL + memory sạch, không tái áp dụng; cập nhật cùng `TR-S14-001`.
- QA re-test lại luồng forget → điều hướng Leads/Customers/Orders/Tickets, xác nhận không tái áp dụng; cập nhật cùng `TR-S14-001`.
