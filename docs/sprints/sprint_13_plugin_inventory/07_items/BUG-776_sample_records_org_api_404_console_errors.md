# [BUG-776] Core `/settings/sample-records` gọi 3 API `/api/v1/organization/*` trả 404 → 3 `console.error` trên mọi màn có shell settings

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-776 / Bug Core web — API prefix/console error (pre-existing, phát hiện trong phạm vi AC-12/AC-06) / Sprint 13 — Rework 5 (2026-12-19) |
| Severity / trạng thái | **Medium** / **Verified — Done** — `sdlc-qa` retest FIX1 2026-12-19 ([TR-S13-001 **8.1 §19**](../08_testing/01_TR-S13-001_inventory_acceptance.md), evidence `08_testing/evidence/rework5-fix1-2026-12-19/`): đạt toàn bộ tiêu chí retest; QA xác nhận Pass, không sửa code (nguồn: QA phát hiện Rework 5; `sdlc-developer` sửa FIX1) |
| Reporter / owner-agent | `sdlc-qa` (TR-S13-001 8.0 §18, flow `R5-F06`/`R5-F11`) / đề xuất `sdlc-developer` (`src/frontend/web/src/app/core/services/organization.service.ts` hoặc route backend tương ứng) |
| AC / flow / mức | AC-S13-005-12(b) `0 console.error`, AC-S13-005-06(e) · flow `R5-F06` (s8), `R5-F11` (console mobileAdmin) · **Medium** (pre-existing) |
| Cập nhật / input version | 2026-12-19 / TR-S13-001 **8.0** §18 · TP-S13-001 5.0 · evidence `rework5-2026-12-19/` · [HANDOFF-S13-REWORK5-QA](./00_HANDOFF-S13-REWORK5-QA.md) 0.1 · [HANDOFF-S13-REWORK5-FIX1](./00_HANDOFF-S13-REWORK5-FIX1.md) Gói A · QA retest FIX1 TR-S13-001 **8.1 §19** (2026-12-19, evidence `rework5-fix1-2026-12-19/`) |
| Input / baseline | Branch `feat/sprint-13-rework4-inventory`, HEAD `486e18f5` + working tree Rework 5 chưa commit; `openerp-web` :8080, `openerp-backend` :8088; tenant `qa-s22-demo`; admin desktop 1440×1000 + mobile 390×844. · **Retest baseline FIX1:** `openerp-web` md5 inventory `95abe96f2afa64f2764146e454d55c7a`, `openerp-backend` FIX1 healthy Flyway `V12.13.0`, 4 container healthy, tenant QA `qa-s22-demo`. |
| depends / blocks / parent | blocks: AC-S13-005-12(b) (0 `console.error`) + AC-S13-005-06(e) · parent: [TASK-781](./TASK-781_qa_tr_canonical_rework5.md), [FEAT-86](./FEAT-86_inventory_feedback_2026_12_19_rework5.md) |

## 1. Vấn đề

Khi mở các màn core trong shell settings (ví dụ `/settings/sample-records`) bằng admin, ứng dụng gọi 3 endpoint `/api/v1/organization/branches`, `/api/v1/organization/departments/tree`, `/api/v1/organization/memberships` đều trả `404 Not Found`, sinh 3 `console.error` (`Failed to load resource: ... 404`) và 3 `badResponses`. Mã nguồn `src/frontend/web/src/app/core/services/organization.service.ts` (dòng 53/79/113) gọi prefix `/api/v1/organization/...` — không khớp route backend hiện hành (module org-structure cung cấp API khác) → lỗi lookup; màn vẫn render danh sách sample records nhưng console lỗi và lookup branch/department/membership rỗng.

## 2. Kỳ vọng (Expected)

- Mở `/settings/sample-records` (desktop + mobile): 0 `console.error`, 0 response 404; các lookup branch/department/membership gọi đúng endpoint (hoặc bỏ gọi nếu không cần) và tải được dữ liệu.
- AC-S13-005-12(b) yêu cầu `0 console.error` trên các luồng kiểm Rework 5.

## 3. Thực tế (Actual)

- `R5-F06` s8 (desktop `/settings/sample-records`, admin): `consoleErrors=[{"text":"Failed to load resource: the server responded with a status of 404 (Not Found)","url":"/api/v1/organization/departments/tree"}, {"...","url":"/api/v1/organization/branches"}, {"...","url":"/api/v1/organization/memberships"}]`; `badResponses=["404 /api/v1/organization/departments/tree","404 /api/v1/organization/branches","404 /api/v1/organization/memberships"]`.
- `R5-F11` mobileAdmin (mobile `/settings/roles` dưới settings layout): cùng 3 lỗi 404 xuất hiện khi shell settings khởi tạo lookup → chứng tỏ lỗi phát sinh từ shell/route dùng chung, không chỉ sample-records.
- Các flow khác không thấy 3 lỗi này (chỉ khi vào nhánh có gọi `OrganizationService`).

## 4. Bước tái hiện

1. Đăng nhập admin desktop 1440×1000, mở DevTools Console/Network.
2. Mở `/settings/sample-records` (hoặc `/settings/roles` trên mobile 390×844).
3. Quan sát 3 request `/api/v1/organization/branches`, `/api/v1/organization/departments/tree`, `/api/v1/organization/memberships` → 404; console có 3 lỗi `Failed to load resource: ... 404`.
4. Đối chiếu backend routes: không có các path `/api/v1/organization/*` này (module `org-structure`/`organization` dùng route khác).

## 5. Bằng chứng (evidence)

- `08_testing/evidence/rework5-2026-12-19/qa-rework5-results.json` — `R5-F06` s8 (`consoleErrors`, `badResponses`), `R5-F11.console.mobileAdmin`.
- [`09-core-sample-records-before-scroll.png`](../08_testing/evidence/rework5-2026-12-19/R5-F06/desktop/09-core-sample-records-before-scroll.png) — R5-F06/desktop/1440×1000 — màn sample-records nơi phát sinh 404 lookup.

![BUG-776 — R5-F06/desktop/1440×1000 — core /settings/sample-records gọi /api/v1/organization/* 404](../08_testing/evidence/rework5-2026-12-19/R5-F06/desktop/09-core-sample-records-before-scroll.png)

Hình — BUG-776 — R5-F06/desktop/1440×1000 — màn tạo 3 `console.error` 404 từ lookup `/api/v1/organization/*`.

## 6. Đề xuất xử lý & tiêu chí retest

- Sửa `OrganizationService` (hoặc route backend) dùng đúng endpoint `/api/v1/org/*`/module API công bố; nếu các lookup không cần cho màn thì gọi có điều kiện/không gọi; kiểm tenant/RLS/permission.
- Retest desktop + mobile: mở `/settings/sample-records`, `/settings/roles` → 0 response 404, 0 `console.error`; dữ liệu branch/department/membership hiển thị đúng nếu có dùng; các flow R5-F06 khác không hồi quy.

## 7. Triển khai Developer (2026-12-19 — FIX1 Rework 5, `HANDOFF-S13-REWORK5-FIX1` Gói A, chờ QA retest)

- **Nguyên nhân:** `OrganizationService` web/mobile gọi `/api/v1/organization/{branches,departments/tree,memberships}` không tồn tại; backend `OrganizationResource` có `@Path("/api/v1/org")` với `/branches`, `/departments`, `/memberships`, `/branch-access`.
- **Sửa:** `src/frontend/web/src/app/core/services/organization.service.ts` đổi base `/api/v1/org`, `/departments/tree` → `/departments` + dựng cây client theo `parent_id`, `/branch-assignments` → `/branch-access`; `getMemberships` gọi `?all=true` (khi không lọc `user_id`), enrich tên/email qua `/api/v1/iam/users?page=0&size=200` có kiểm `core:user:read` + `catchError` fallback; `sample-record-list.component.ts` chỉ gọi các lookup org khi permission claim cho phép (tránh 403/console.error cho user không có quyền org); `src/frontend/mobile/src/app/core/organization.service.ts` đổi base `/api/v1/org`, `/departments` + dựng cây, `/memberships?all=true`. Giữ kiểu response `ListData`/`DepartmentNode`; `moveDepartment` giữ path `/api/v1/org/departments/{id}/move` (backend chưa có endpoint move, không có consumer — ghi rủi ro).
- **Smoke browser/UI thật (`s13-fix1-web-smoke.log`):** admin desktop + mobile `/settings/sample-records`: `GET /api/v1/org/branches` **200**, `/api/v1/org/departments` **200**, `/api/v1/org/memberships?all=true` **200**, `/api/v1/iam/users?page=0&size=200` **200**; `consoleErrors=[]`, `badResp=[]`; dữ liệu lookup tải được (branches 1, departments 1, memberships 0 tenant QA local).
- **API cross-check:** gọi thật bằng token `qa-admin@example.com` (không in token/password): `branches` 200 `ORGANIZATION_BRANCH_LIST_SUCCESS` (1 item), `departments` 200 `ORGANIZATION_DEPARTMENT_LIST_SUCCESS` (1 item), `memberships?all=true` 200 `ORGANIZATION_MEMBERSHIP_LIST_SUCCESS` (0 item), `iam/users` 200 `IAM_USER_LIST_SUCCESS` (6 item). Grep source web/mobile/shared/plugin inventory: còn **0** URL `/api/v1/organization`.
- **Chưa chạy trong smoke:** mobile Ionic app pages (không có server trong cụm 4 container; `npm run mobile:build` EXIT 0); UI branch/department/membership đầy đủ dữ liệu (tenant QA hiện 0 membership — form drawer hiển thị rỗng hợp lệ); QA retest desktop + mobile (AC-12(b), AC-06(e)).
- **Kiểm chứng chung:** **Kiểm chứng chung (thật, log `.tmp/s13-rework5-fix1-web-*.log`):** `npm run inventory:ui:build` **EXIT 0** (73.7s; `modules/inventory/main.js` 1.166.734 bytes, md5 `95abe96f2afa64f2764146e454d55c7a`); `npm run web:build` **EXIT 0** (323.2s, 10 module bundles, dist 51MB); `npm run mobile:build` **EXIT 0** (54.9s, còn cảnh báo budget có sẵn); `npm run i18n:check` **EXIT 0**; parity inventory vi/en 1099/1099 (plugin = mirror), core 5011/5011, mobile 3782/3782 (0 thiếu); static: 0 `.spec.ts`, 0 inline template, 0 native `fetch()`, 0 `console.error` mới, 0 emoji, 0 selector `#id` mới, 0 `/api/v1/organization` còn sót. Chỉ rebuild/restart `openerp-web`: `docker compose build web` EXIT 0; `docker compose up -d web` EXIT 0 — `openerp-web` id mới `8955b42a908d5a6429750b551ff4ee55b13e8383da791c44f01cea17eab003de` healthy; `openerp-backend` (`0bd13950b413…`), `openerp-postgres-primary` (`32cec72a0ad1…`), `openerp-redis` (`16dfcf31d94a…`) giữ nguyên id/không chạm; HTTP `/` + 7 module `main.js` 200, `served_md5 == local_md5` (inventory `95abe96f2afa64f2764146e454d55c7a`), 7 module `styles.css` + `i18n-inventory/{vi,en}.json` 200.
- **Trạng thái / owner:** `sdlc-developer`; **Fixed — chờ QA retest** (không tự Done/Verified/Closed); chi tiết bàn giao [00_HANDOFF-S13-REWORK5-FIX1-WEB.md](./00_HANDOFF-S13-REWORK5-FIX1-WEB.md) 0.1. Không commit/push; không sửa backend/TR/TP/evidence/guide/rules.

## 8. Lịch sử / retest

| Phiên bản | Ngày | Người cập nhật | Trạng thái | Nội dung |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-19 | `sdlc-qa` | **Open** | Phát hiện Rework 5 `TR-S13-001` 8.0 §18 (BUG-776); QA không sửa/retest |
| 0.2 | 2026-12-19 | `sdlc-developer` | **Fixed — chờ QA retest** | `HANDOFF-S13-REWORK5-FIX1` Gói A: sửa nguyên nhân gốc + kiểm chứng thật (§7); build inventory/web/mobile/i18n EXIT 0; chỉ rebuild/restart `openerp-web` healthy, md5 served == local; smoke 19/19 PASS; chờ QA retest `TR-S13-001` 8.1 |
| 1.0 | 2026-12-19 | `sdlc-qa` | **Verified — Done** | Retest FIX1 theo [TR-S13-001 **8.1 §19**](../08_testing/01_TR-S13-001_inventory_acceptance.md): FIX1 `OrganizationService` dùng `/api/v1/org/*` — 0 response 404, 0 `console.error`; `R5-F06` s8 (desktop), `R5-F11` console mobile, API trực tiếp `bug776-org-api.json` — tất cả bước liên quan Pass (chi tiết §9); evidence `08_testing/evidence/rework5-fix1-2026-12-19/`; QA không sửa code. |

## 9. Kiểm chứng QA retest (2026-12-19 — FIX1, TR-S13-001 8.1 §19)

- **Kết quả:** **Verified — Done** (Pass) — đủ toàn bộ tiêu chí retest tại §6/§7. QA không sửa code; `sdlc-developer` giữ trạng thái bàn giao, QA xác nhận bằng bằng chứng mới.
- **Baseline retest:** branch `feat/sprint-13-rework4-inventory`, HEAD `486e18f5` + working tree Rework 5 + FIX1 chưa commit (không commit/push); `openerp-web` :8080 md5 inventory `95abe96f2afa64f2764146e454d55c7a` (= local), `openerp-backend` :8088 FIX1 healthy Flyway `V12.13.0`; tenant QA `qa-s22-demo`; không reset DB/Redis/volume.
- **Kịch bản / bước (thật, Playwright Dual-Mode):** `R5-F06` s8 (desktop), `R5-F11` console mobile, API trực tiếp `bug776-org-api.json`.
- **Kết quả đo (actual):** F06 s8 `/settings/sample-records`: `consoleErrors=[]`, `badResponses=[]`; F11 console mobile admin `[]`; API thật `GET /api/v1/org/branches` 200 `ORGANIZATION_BRANCH_LIST_SUCCESS` (1 item), `/api/v1/org/departments` 200 `ORGANIZATION_DEPARTMENT_LIST_SUCCESS` (1), `/api/v1/org/memberships?all=true` 200 `ORGANIZATION_MEMBERSHIP_LIST_SUCCESS` (0), `/api/v1/iam/users?page=0&size=200` 200 `IAM_USER_LIST_SUCCESS` (6); static `staleOrganizationApi hits=0` trên shared/web/mobile/inventory.
- **Kiểm chứng mở rộng trong đợt:** Không có regression trong các flow liên quan.
- **Ảnh nghiệm thu full-viewport (nhúng dưới đây; bản gốc trong `08_testing/evidence/rework5-fix1-2026-12-19/`):**

![BUG-776 — R5-F06/desktop/1440×1000 — sample-records 0 console.error/0 404](../08_testing/evidence/rework5-fix1-2026-12-19/R5-F06/desktop/09-core-sample-records-before-scroll.png)

Hình 776.1 — BUG-776 — R5-F06/desktop/1440×1000 — sample-records 0 console.error/0 404.

![BUG-776 — R5-F06/mobile/390×844 — sample-records mobile 0 console.error](../08_testing/evidence/rework5-fix1-2026-12-19/R5-F06/mobile/18-mobile-sample-records-footer.png)

Hình 776.2 — BUG-776 — R5-F06/mobile/390×844 — sample-records mobile 0 console.error.

- **Tham chiếu đầy đủ:** [TR-S13-001 **8.1 §19**](../08_testing/01_TR-S13-001_inventory_acceptance.md) — kết quả từng bước, evidence index toàn bộ 149 ảnh và bảng AC-S13-005; bug không còn mở.
