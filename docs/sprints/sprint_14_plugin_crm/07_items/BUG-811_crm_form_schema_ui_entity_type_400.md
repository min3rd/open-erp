# [BUG-811] Drawer CRM gọi `/crm/forms/{LEAD|OPPORTUNITY|…}/schema` (thiếu tiền tố `CRM_`) → 400 mọi drawer, `console.error` và form động không hiển thị

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-811 / Bug contract API↔UI (form schema) / Sprint 14 (2026-12-22) |
| Severity / trạng thái | **High** / **Verified** (QA retest 2026-12-23 — `TR-S14-001` 1.1) (owner `sdlc-developer`; QA phát hiện trên UI flow F1/F2/F3/F4/F5/F6/F9; gây `console.error` trên mọi drawer và vô hiệu hóa form động AC-22 ở UI) |
| Reporter / owner-agent / reviewer | `sdlc-qa` / `sdlc-developer` / QA |
| Cập nhật / baseline / môi trường | 2026-12-22 / branch `docs/sprint-14-crm-monolith-rework`, HEAD `9bf01cbb6ab0f1c474667f99cd3f981122a8c735` + working tree (96 file) / stack QA local (`openerp-web` :8080 image rebuild, `openerp-backend` :8088, PostgreSQL 16 + Redis 7), tenant `qa-s14-crm` |
| Input / dependency / write scope | `CONF-S14-001` 3.0 AC-22, `DES-API-S14-001` §5.14 (`GET /forms/{entityType}/schema` với `CRM_LEAD`, `CRM_ACCOUNT`, …), `DES-UI-S14-001` §4, `TR-S14-001` 1.0 §UI F1–F9; write scope gợi ý: `plugins/crm/web/src/app/components/*-drawer.component.html` hoặc `crm-form-schema.component.ts` |

## 1. Hiện tượng và hệ quả

Mỗi lần mở drawer CRM (Lead, Customer, Opportunity, Quotation, Sales Order, Contract, RMA, Ticket), component `app-crm-form-schema` gọi `GET /api/v1/crm/forms/<entityType>/schema` với `entityType` **dạng ngắn** (`LEAD`, `OPPORTUNITY`, `QUOTATION`, `SALES_ORDER`, `CONTRACT`, `RMA`, `TICKET`, `ACCOUNT`), trong khi backend `CrmFormSupport.ENTITY_TYPES` chỉ nhận `CRM_LEAD`, `CRM_ACCOUNT`, `CRM_OPPORTUNITY`, `CRM_QUOTATION`, `CRM_SALES_ORDER`, `CRM_CONTRACT`, `CRM_RMA`, `CRM_TICKET`, `CRM_CSAT`.

Kết quả đo thật (một phiên admin 1440×1000, flow F1–F9):
- 8 request 400 `CRM_INVALID_ENUM` trong console: `forms/LEAD/schema?branch_id=…`, `forms/OPPORTUNITY/schema?branch_id=…`, `forms/QUOTATION/schema?branch_id=…`, `forms/SALES_ORDER/schema`, `forms/CONTRACT/schema?branch_id=…`, `forms/RMA/schema` (×2), `forms/TICKET/schema`.
- `console.error` "Failed to load resource: the server responded with a status of 400 (Bad Request)" xuất hiện ở **mọi viewport** khi mở drawer đơn hàng (6/6 viewport trong `results-browser-viewports.json`) → vi phạm yêu cầu 0 `console.error` của TP §5.
- Component "degrade silently" (`fields=[]`) nên form động 3 tầng (Branch→Tenant→System) **không bao giờ render** trên UI, dù API `GET /crm/forms/CRM_LEAD/schema` hoạt động đúng khi có definition (QA đã tạo form TENANT/BRANCH và xác nhận 200 + `system_locked_fields`, `form_version`, snapshot `custom_fields_data`).

## 2. Tái hiện

1. Đăng nhập admin tenant `qa-s14-crm` trên `http://localhost:8080`.
2. Mở `/settings/apps/crm/leads` → click 1 dòng để mở drawer (`?drawer=lead&id=…`) — hoặc mở trực tiếp URL drawer bất kỳ (order/contract/rma/ticket/quotation/opportunity/customer).
3. Quan sát Network/Console: `GET /api/v1/crm/forms/LEAD/schema?branch_id=<CN-HN>` → **400** `{"success":false,"code":"CRM_INVALID_ENUM",…}`; console.error tương ứng.
4. Gọi đối chứng `GET /api/v1/crm/forms/CRM_LEAD/schema` (sau khi tạo + publish form `qa-lead-tenant`/`qa-lead-branch-hn`) → 200 `CRM_FORM_SCHEMA_SUCCESS` với `scope_level=TENANT/BRANCH`, `form_version`, `system_locked_fields` (11 trường hệ thống + field tenant/branch).

## 3. Actual và expected

- **Actual:** UI dùng `entityType="LEAD"`/`"OPPORTUNITY"`/`"QUOTATION"`/`"SALES_ORDER"`/`"CONTRACT"`/`"RMA"`/`"TICKET"`/`"ACCOUNT"` (xem `plugins/crm/web/src/app/components/crm-lead-drawer.component.html:225`, `crm-quotation-drawer.component.html:125`, `crm-order-drawer.component.html:120`, `crm-contract-drawer.component.html:138`, `crm-rma-drawer.component.html:130,215`, `crm-ticket-drawer.component.html:169,180`, `crm-opportunity-drawer.component.html:190`, `crm-customer-drawer.component.html:206`) → backend trả 400 `CRM_INVALID_ENUM`; 0 field động; console.error.
- **Expected (AC-22 / DES-API §5.14):** UI gọi đúng `CRM_*` (hoặc `CrmFormSchemaComponent`/`CrmApiService.formSchema` chuẩn hóa `LEAD → CRM_LEAD`) để nhận 200/404 `CRM_FORM_NOT_FOUND` (không 400), render field động + `form_version`, 0 `console.error`.
- **Evidence:** `.tmp/qa-s14/results-browser-flows.json` (`consoleErrors`, `formSchemaCalls`, `F9`), `.tmp/qa-s14/results-browser-viewports.json` (`vp.*.console`), `.tmp/qa-s14/results-api.json` (`form.*`), ảnh `evidence/qa-2026-12-22/f04-lead-drawer-referrer-fallback.png`, `f12-quotation-drawer-pending-approval.png`, `f14-order-drawer-delivered.png`, `f28-doc-output-drawer-preview.png`.

## 4. Sửa và re-test

| Lần / baseline / môi trường / lệnh-bước | Actual / expected | Kết quả | Evidence / QA / ngày |
| :--- | :--- | :--- | :--- |
| Lần 1 / HEAD `9bf01cbb` + working tree / stack QA local / mở drawer qua flow F1–F9 + viewport matrix | 8 request 400 `CRM_INVALID_ENUM`; console.error mọi drawer; form động rỗng / 200 hoặc 404 `CRM_FORM_NOT_FOUND`, form render, 0 console.error | **Fail** | `results-browser-flows.json`, `results-browser-viewports.json` / `sdlc-qa` / 2026-12-22 |
| Fix vòng 1 / HEAD `9bf01cbb` + working tree (2026-12-22) / build local `ng build crm-plugin` + `build-web-sme` + probe Playwright trên local dist (proxy :8088, admin QA) mở drawer lead l1 (`?drawer=lead&id=…`) | Trước: `GET /crm/forms/LEAD/schema` 400 ×8 drawer, console.error, form động rỗng. Sau: `CrmApiService.formSchema()` chuẩn hóa một điểm short→`CRM_*` (`normalizeCrmFormEntityType`); `crm-form-schema.component.ts` đọc thêm `schema_json.items` (form builder dùng `ref`) nên render field; probe: `200 GET /api/v1/crm/forms/CRM_LEAD/schema?branch_id=…`, `#crm-lead-drawer-form-schema` render field `Branch field`, 0 console.error | **Fixed — chờ QA retest** (probe local dist; build exit 0; entity chưa publish form vẫn trả 404 `CRM_FORM_NOT_FOUND` theo contract, không còn 400) | `.tmp/dev-814/probe2.log`, `.tmp/dev-814/crm-plugin-build2.log` / `sdlc-developer` / 2026-12-22 |
| QA retest 2026-12-23 (`TR-S14-001` 1.1) / HEAD `9bf01cbb` + working tree + `TASK-814`/`TASK-815`; image backend `c353167ad755`, web `5a25aaa82588`; token `3a3e73eae15a5e18`; tenant `qa-s14-crm`; form fixtures đã publish: `qa-lead-tenant` + `qa-lead-branch-hn` (CRM_LEAD) và 7 form TENANT mới `qa-crm-{account,opportunity,quotation,sales-order,contract,rma,ticket}-tenant` (CRM_ACCOUNT/OPPORTUNITY/QUOTATION/SALES_ORDER/CONTRACT/RMA/TICKET); `api-retest.mjs`; `browser-flows.mjs` F1–F6/F9 | Schema 8/8 entity `CRM_*` 200; short name `LEAD` vẫn 400 `CRM_INVALID_ENUM` (contract giữ nguyên); `CRM_CSAT` 404 `CRM_FORM_NOT_FOUND`; UI 7 drawer (Lead/Cơ hội/Báo giá/Đơn/HĐ/RMA/Ticket) gọi schema `CRM_*` 200, form động render (`crm-*-drawer-form-field-*`), `F10.form-schema.all-200-CRM` đủ 8 call 200; `F10.console.zero` consoleErrors=0 / kỳ vọng schema `CRM_*` 200/404 contract, form động hiển thị, 0 `console.error` | **Verified** | `results-api.json` `form.*`, `results-browser-flows.json` `F1/F2/F3/F4/F5/F6.drawer-form-schema`, `F10.form-schema.all-200-CRM`, `f12b-quotation-drawer-form-schema.png` / `sdlc-qa` / 2026-12-23 |

## 5. Bàn giao

- Chuyển `sdlc-developer` sửa mapping entity type ở UI (hoặc chuẩn hóa ở `CrmFormSchemaComponent`/`CrmApiService.formSchema`); giữ hợp đồng backend `CRM_*`.
- **Fix vòng 1 (2026-12-22) — `sdlc-developer`:** đã sửa `plugins/crm/web/src/app/core/crm-api.service.ts` (`normalizeCrmFormEntityType`, map `LEAD`→`CRM_LEAD`, `ACCOUNT`→`CRM_ACCOUNT`, `OPPORTUNITY`→`CRM_OPPORTUNITY`, `QUOTATION`→`CRM_QUOTATION`, `SALES_ORDER`→`CRM_SALES_ORDER`, `CONTRACT`→`CRM_CONTRACT`, `RMA`→`CRM_RMA`, `TICKET`→`CRM_TICKET`, giữ nguyên `CRM_*`; backend cũng nhận `CRM_CONTACT`) và `plugins/crm/web/src/app/components/crm-form-schema.component.ts` đọc document form builder `items`/`ref`; không đổi contract backend. QA retest: mở 8 drawer với form TENANT/BRANCH đã publish; lưu ý các entity **chưa có** form publish vẫn trả `404 CRM_FORM_NOT_FOUND` theo contract (browser ghi network 404 — không phải 400 `CRM_INVALID_ENUM`); muốn 0 `console.error` cho entity đó cần publish form tương ứng trong tenant QA. Cập nhật cùng `TR-S14-001` + ảnh mới.
- QA re-test: mở từng drawer (8 loại) với form TENANT/BRANCH đã publish → xác nhận 200, field render, 0 console.error; cập nhật cùng `TR-S14-001` + ảnh mới.
