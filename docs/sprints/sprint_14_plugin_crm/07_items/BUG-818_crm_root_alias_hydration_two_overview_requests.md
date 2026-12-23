# [BUG-818] Hydrate root/alias CRM (`/apps/crm`, `/apps/crm/`, `/settings/apps/crm`, `/settings/apps/crm/`) phát 2 request `GET /api/v1/crm/overview` (thay vì 1)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-818 / Bug URL-first & hydration (request thừa) / Sprint 14 (2026-12-22) |
| Severity / trạng thái | **Medium** / **Verified** (QA retest 2026-12-23 — `TR-S14-001` 1.1) (owner `sdlc-developer`; QA phát hiện ở kiểm route alias/hydration; không push thừa, không kẹt Back/Forward, nhưng phát sinh request dữ liệu lần 2 khi vào root/alias) |
| Reporter / owner-agent / reviewer | `sdlc-qa` / `sdlc-developer` / QA |
| Cập nhật / baseline / môi trường | 2026-12-22 / branch `docs/sprint-14-crm-monolith-rework`, HEAD `9bf01cbb6ab0f1c474667f99cd3f981122a8c735` + working tree (96 file) / stack QA local (`openerp-web` :8080, `openerp-backend` :8088), tenant `qa-s14-crm`, admin, 1440×1000 |
| Input / dependency / write scope | `CONF-S14-001` 3.0 (route alias/URL-first), `DES-UI-S14-001` §2/§5 ("hydrate bằng replaceUrl (không push thừa, không nháy dữ liệu cũ); không gọi API dữ liệu trước khi resolve/validate ngữ cảnh"), AGENTS.md điều 39 ("hydrate route alias/root bằng push tạo history thừa, 2 request hoặc kẹt Back/Forward"), `TP-S14-001` §4.2, `TR-S14-001` 1.0 §Route; write scope gợi ý: `src/frontend/web/src/app/core/guards/legacy-module-redirect.guard.ts` / `module-screen-host.component.ts` / `crm-plugin-shell.component.ts` |

## 1. Hiện tượng và hệ quả

Vào các URL root/alias của CRM (chưa có segment màn hình), shell CRM và Core host hydrate về `/settings/apps/crm/home` bằng `replace` (0 `push` — đạt), nhưng phát sinh **2 request** `GET /api/v1/crm/overview` cho một lần vào trang (màn `/apps/crm/home` chỉ 1 request). Đo bằng `performance.getEntriesByType('resource')` và request listener trên trang mới (localStorage context đã xóa):

| URL vào | URL cuối | push | replace | `GET /crm/overview` |
| :--- | :--- | :--- | :--- | :--- |
| `/apps/crm` | `/settings/apps/crm/home` | 0 | 2 | **2** |
| `/apps/crm/` | `/settings/apps/crm/home` | 0 | 2 | **2** |
| `/settings/apps/crm` | `/settings/apps/crm/home` | 0 | 2 | **2** |
| `/settings/apps/crm/` | `/settings/apps/crm/home` | 0 | 2 | **2** |
| `/apps/crm/home` (đối chứng) | `/settings/apps/crm/home` | 0 | 1 | 1 |
| `/apps/crm/settings` (alias) | `/settings/apps/crm/settings` | 0 | 1 | 0 |

Nguyên nhân khả năng: khi host route rỗng, shell hiển thị/khởi tạo màn home (gọi overview) trước khi redirect `/home` (replace) hoàn tất → màn home khởi tạo lần 2 và gọi overview lần 2.

## 2. Tái hiện

1. Đăng nhập admin tenant `qa-s14-crm` trên `http://localhost:8080`.
2. Mở tab mới tới `http://localhost:8080/apps/crm` (hoặc `/apps/crm/`, `/settings/apps/crm`, `/settings/apps/crm/`) với localStorage không có `openerp.ctx.v1.crm.*`.
3. Theo dõi Network/`performance.getEntriesByType('resource')`: `GET /api/v1/crm/overview` xuất hiện 2 lần; `history.pushState` = 0, `replaceState` = 2.
4. Đối chứng `/apps/crm/home`: 1 request overview, 1 replace.

## 3. Actual và expected

- **Actual:** 2 request `GET /api/v1/crm/overview` cho 4 đường dẫn root/alias (kèm 2 replace); 0 push.
- **Expected:** hydrate root/alias về `/settings/apps/crm/home` bằng replace, **1 request** `GET /api/v1/crm/overview` duy nhất, 0 push, không nháy dữ liệu cũ (đối chiếu `/apps/crm/home`).
- **Evidence:** `.tmp/qa-s14/results-browser-routes.json` (`aliases` — `root-alias`, `root-alias-slash`, `settings-root`, `settings-root-slash` có `overviewCalls: 2`), `.tmp/qa-s14/logs/browser-routes.log`; probe request log `.tmp/qa-s14/probe-ctx.mjs` (`["GET /api/v1/crm/context","GET /api/v1/crm/overview","GET /api/v1/crm/overview"]`).

## 4. Sửa và re-test

| Lần / baseline / môi trường / lệnh-bước | Actual / expected | Kết quả | Evidence / QA / ngày |
| :--- | :--- | :--- | :--- |
| Lần 1 / HEAD `9bf01cbb` + working tree / stack QA local / `browser-routes.mjs` (A) | 2 overview, 2 replace, 0 push / 1 overview, replace, 0 push | **Fail** | `results-browser-routes.json` / `sdlc-qa` / 2026-12-22 |
| Fix vòng 1 / HEAD `9bf01cbb` + working tree (2026-12-22) / build local `ng build crm-plugin` + `build-web-sme` + probe Playwright local dist (context mới, localStorage context đã xóa) 4 URL root/alias | Nguyên nhân: Core chuyển giữa 2 child route (`path: ''` và `path: '**'` cùng `ModuleScreenHostComponent`) khi redirect root → `/home` làm shell/home khởi tạo lại lần 2 → 2 request overview. Sửa trong `CrmPluginShellComponent` (CRM shell): `isCrmRootRoute` phát route `/home` bằng `replace` trước khi mount embedded home. Probe: cả 4 alias `/apps/crm`, `/apps/crm/`, `/settings/apps/crm`, `/settings/apps/crm/` → URL cuối `/settings/apps/crm/home`, `GET /api/v1/crm/overview` = **1** (chờ thêm vẫn 1), `push=0`, `replace=2`, `#crm-home-root` hiển thị, không loop | **Fixed — chờ QA retest** (probe local dist; build exit 0; không sửa Core `module-screen-host.component.ts`/routes) | `.tmp/dev-814/probe-final.log` / `sdlc-developer` / 2026-12-22 |
| QA retest 2026-12-23 (`TR-S14-001` 1.1) / HEAD `9bf01cbb` + working tree + `TASK-814`/`TASK-815`; image backend `c353167ad755`, web `5a25aaa82588`; token `3a3e73eae15a5e18`; tenant `qa-s14-crm`; `browser-routes.mjs` | `/apps/crm`, `/apps/crm/`, `/settings/apps/crm`, `/settings/apps/crm/` → `/settings/apps/crm/home` replace, **overview=1**, push=0, h1=1, không loop; `/apps/crm/home` replace=1 overview=1; `/apps/crm/settings` → `/settings/apps/crm/settings` replace=1 overview=0 / kỳ vọng 1 `GET /crm/overview`, 0 push, replace đúng | **Verified** | `results-browser-routes.json` `route.root-alias*`, `route.settings-alias` / `sdlc-qa` / 2026-12-23 |

## 5. Bàn giao

- Chuyển `sdlc-developer` tránh mount/gọi dữ liệu home trước khi redirect default route hoàn tất (chỉ khởi tạo màn sau khi route `/home` được áp bằng replace), giữ `/apps/crm/home` và các alias khác không hồi quy.
- **Fix vòng 1 (2026-12-22) — `sdlc-developer`:** sửa `plugins/crm/web/src/app/crm-plugin-shell.component.ts` (`isCrmRootRoute`/`splitRouteQuery`/`emitRoutePayload`): root/alias không mount home trước khi replace sang `/home`; giữ `DEV-S14-ROUTE-01`, không sửa Core host/routes. QA retest 12 alias trong `browser-routes.mjs`, xác nhận `overview=1`, push=0, không loop, giữ 1 replace chain; cập nhật cùng `TR-S14-001`.
- QA re-test 12 alias trong `browser-routes.mjs`, xác nhận `overview=1`, push=0; cập nhật cùng `TR-S14-001`.
