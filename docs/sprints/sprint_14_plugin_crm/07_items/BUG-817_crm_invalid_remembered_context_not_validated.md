# [BUG-817] Ngữ cảnh nhớ chứa chi nhánh không còn tồn tại vẫn được áp vào URL + gửi request dữ liệu (0 dòng) thay vì validate/bỏ qua + fallback sạch

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-817 / Bug Context Continuity (validate trước khi áp/fallback) / Sprint 14 (2026-12-22) |
| Severity / trạng thái | **Medium** / **Verified** (QA retest 2026-12-23 — `TR-S14-001` 1.1) (owner `sdlc-developer`; QA phát hiện ở kịch bản fallback Context Continuity; danh sách rỗng do bộ nhớ cũ, không có thông báo/fallback) |
| Reporter / owner-agent / reviewer | `sdlc-qa` / `sdlc-developer` / QA |
| Cập nhật / baseline / môi trường | 2026-12-22 / branch `docs/sprint-14-crm-monolith-rework`, HEAD `9bf01cbb6ab0f1c474667f99cd3f981122a8c735` + working tree (96 file) / stack QA local (`openerp-web` :8080, `openerp-backend` :8088), tenant `qa-s14-crm`, admin |
| Input / dependency / write scope | `CONF-S14-001` 3.0 (Context Continuity), `DES-UI-S14-001` §5 ("Validate trước khi áp … sai → bỏ qua im lặng, dùng URL/mặc định"; "ngữ cảnh nhớ bị xóa/thu hồi quyền/ngoài phạm vi → 0 request dữ liệu nghiệp vụ với ngữ cảnh không hợp lệ, fallback sạch"), `TP-S14-001` §4.2; write scope gợi ý: `plugins/crm/web/src/app/core/crm-working-context.service.ts` (`hydrateList`) |

## 1. Hiện tượng và hệ quả

Khi `localStorage['openerp.ctx.v1.crm.<tenantId>.<userId>']` chứa `sections.context.branch_id` (và `filters.branch_id`) là một UUID hợp lệ về hình thức nhưng **không còn trong danh sách chi nhánh khả dụng** (`GET /crm/context` chỉ trả CN-HN, CN-HCM), mở `/settings/apps/crm/leads` sẽ:
- Áp thẳng giá trị vào URL: `/settings/apps/crm/leads?branch=00000000-0000-4000-8000-000000000999`.
- Gửi request dữ liệu với ngữ cảnh không hợp lệ: `GET /api/v1/crm/leads?page=0&size=100&sort=created_at&direction=desc&branch_id=00000000-0000-4000-8000-000000000999`.
- Danh sách hiển thị **0 bản ghi**; bộ nhớ không được dọn; không có fallback về "Tất cả"/mặc định; không có thông báo (không phải forbidden).

## 2. Tái hiện

1. Đăng nhập admin tenant `qa-s14-crm`.
2. Gán vào localStorage key `openerp.ctx.v1.crm.5e14c0de-0000-4000-8000-000000000001.5e14c000-0000-4000-8000-000000000001`:
   `{"v":1,"schema":"crm.context.v1","updated_at":"<now>","sections":{"context":{"branch_id":"00000000-0000-4000-8000-000000000999"}}}`.
3. Mở `/settings/apps/crm/leads`.
4. Quan sát URL, request `/crm/leads`, số dòng, localStorage.

## 3. Actual và expected

- **Actual:** `url=/settings/apps/crm/leads?branch=00000000-0000-4000-8000-000000000999`; request `branch_id=00000000-0000-4000-8000-000000000999`; `rows=0`; stored context còn nguyên.
- **Expected (DES-UI §5):** trước khi áp phải đối chiếu ngữ cảnh nhớ với danh sách khả dụng/scope (chi nhánh còn tồn tại); giá trị không hợp lệ bị **bỏ qua im lặng**, dùng URL/mặc định, **0 request dữ liệu với ngữ cảnh không hợp lệ**, dọn bộ nhớ (fallback sạch), danh sách hiển thị bình thường.
- **Evidence:** `.tmp/qa-s14/results-browser-routes.json` (`ctx.invalid-fallback` Fail: `rows=0 url=…branch=00000000-0000-4000-8000-000000000999 errDelta=0`), output `probe-ctx2.mjs` (B), `.tmp/qa-s14/logs/browser-routes.log`.

## 4. Sửa và re-test

| Lần / baseline / môi trường / lệnh-bước | Actual / expected | Kết quả | Evidence / QA / ngày |
| :--- | :--- | :--- | :--- |
| Lần 1 / HEAD `9bf01cbb` + working tree / stack QA local / `browser-routes.mjs` (C) + `probe-ctx2.mjs` | Áp branch không tồn tại, 0 dòng, không dọn bộ nhớ / bỏ qua + fallback sạch + 0 request sai | **Fail** | `results-browser-routes.json` / `sdlc-qa` / 2026-12-22 |
| Fix vòng 1 / HEAD `9bf01cbb` + working tree (2026-12-22) / build local `ng build crm-plugin` + `build-web-sme` + probe Playwright local dist (seed context/filters branch `00000000-0000-4000-8000-000000000999`) | Trước: URL `?branch=…999`, request `branch_id=…999`, 0 dòng, memory còn nguyên. Sau: `CrmWorkingContextService` chờ options (`whenOptionsReady`), validate `branch`/`pipeline` theo options trước hydrate (`resolveRememberedValue`), bỏ qua im lặng + dọn memory; probe: URL `/settings/apps/crm/leads?size=20`, request `GET /api/v1/crm/leads?page=0&size=20&sort=created_at&direction=desc` (không `branch_id`), rows=18, 0 request chứa UUID lỗi, memory chỉ còn `{table:{size:20}}` | **Fixed — chờ QA retest** (probe local dist; build exit 0; deep link URL hợp lệ không đổi hành vi forbidden) | `.tmp/dev-814/probe2.log` / `sdlc-developer` / 2026-12-22 |
| QA retest 2026-12-23 (`TR-S14-001` 1.1) / HEAD `9bf01cbb` + working tree + `TASK-814`/`TASK-815`; image backend `c353167ad755`, web `5a25aaa82588`; token `3a3e73eae15a5e18`; tenant `qa-s14-crm`; `browser-routes.mjs` | `ctx.invalid-branch-fallback`: branch `…999` bị bỏ qua im lặng, rows=50, URL sạch `/leads`, `badReqs=[]`, `storedContext=null`, `storedFilters=null`, errDelta=0; `ctx.invalid-pipeline-fallback`: pipeline sai bị bỏ qua, rows=3, `badReqs=[]`, memory sạch, 0 console.error / kỳ vọng bỏ qua im lặng, 0 request sai, dọn memory, fallback sạch, list bình thường | **Verified** | `results-browser-routes.json` `ctx.invalid-*` / `sdlc-qa` / 2026-12-23 |

## 5. Bàn giao

- Chuyển `sdlc-developer` validate `branch_id`/`pipeline_id` nhớ theo danh sách options đã tải (và xóa khỏi bộ nhớ nếu không còn); không gọi API dữ liệu trước khi validate.
- **Fix vòng 1 (2026-12-22) — `sdlc-developer`:** sửa `plugins/crm/web/src/app/core/crm-working-context.service.ts` (validate branch/pipeline theo `branches()`/`pipelines()`, chờ `whenOptionsReady`, xóa giá trị lỗi khỏi memory/filters) và các screen `crm-home-screen.component.ts`, `crm-list-screen.component.ts`, `crm-entity-list-screen.component.ts`, `crm-receivable-screen.component.ts`, `crm-report-screen.component.ts` (chờ options trước hydrate khi có context nhớ, hủy nếu component destroyed). QA retest kịch bản fallback (chi nhánh bị xóa/thu hồi quyền) + deep link URL hợp lệ vẫn giữ forbidden message; cập nhật cùng `TR-S14-001`.
- QA re-test kịch bản fallback (chi nhánh bị xóa/thu hồi quyền) + đảm bảo deep link URL hợp lệ vẫn giữ forbidden message; cập nhật cùng `TR-S14-001`.
