# [BUG-812] Drawer `doc-output` gọi `/crm/emails` với `size=10` → 400 `CRM_INVALID_PAGE_SIZE`, `console.error` và lịch sử email không tải

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-812 / Bug contract API↔UI (phân trang) / Sprint 14 (2026-12-22) |
| Severity / trạng thái | **High** / **Verified** (QA retest 2026-12-23 — `TR-S14-001` 1.1) (owner `sdlc-developer`; QA phát hiện flow F9 Document/Email; gây `console.error` + lịch sử email của drawer không bao giờ hiển thị) |
| Reporter / owner-agent / reviewer | `sdlc-qa` / `sdlc-developer` / QA |
| Cập nhật / baseline / môi trường | 2026-12-22 / branch `docs/sprint-14-crm-monolith-rework`, HEAD `9bf01cbb6ab0f1c474667f99cd3f981122a8c735` + working tree (96 file) / stack QA local (`openerp-web` :8080, `openerp-backend` :8088, PostgreSQL 16 + Redis 7), tenant `qa-s14-crm` |
| Input / dependency / write scope | `CONF-S14-001` 3.0 (AC-23 Document/Email, quy tắc `size` 20/50/100/200), `DES-API-S14-001` §3/§4, `TR-S14-001` 1.0 §UI F9; write scope gợi ý: `plugins/crm/web/src/app/components/crm-doc-output-drawer.component.ts` |

## 1. Hiện tượng và hệ quả

Khi mở drawer `?drawer=doc-output&entity=QUOTATION&id=…`, `CrmDocOutputDrawerComponent` gọi `GET /api/v1/crm/emails?entity_type=QUOTATION&entity_id=…&page=0&size=10&sort=created_at&direction=desc`. Backend chỉ chấp nhận `size ∈ {20, 50, 100, 200}` (`CrmSupport.size`) → trả **400 `CRM_INVALID_PAGE_SIZE`**; trình duyệt ghi `console.error` (2 lần trong flow F9) và khối lịch sử/email của drawer không bao giờ có dữ liệu.

Đo thật:
- UI network (F9): `GET /api/v1/crm/emails?...&size=10` → 400 ×2, console error "Failed to load resource: the server responded with a status of 400 (Bad Request)".
- Gọi trực tiếp API: `size=10` → 400 `CRM_INVALID_PAGE_SIZE` `params.allowed=[20,50,100,200]`; `size=20` → 200 `CRM_EMAIL_LIST_SUCCESS`.

## 2. Tái hiện

1. Đăng nhập admin tenant `qa-s14-crm`.
2. Mở `/settings/apps/crm/quotations?drawer=doc-output&entity=QUOTATION&id=<q3>&templateId=<QA_BAO_GIA>&format=pdf`.
3. Quan sát Network: `GET /api/v1/crm/emails?...&size=10` → 400 `CRM_INVALID_PAGE_SIZE`; console.error.
4. Đối chứng: cùng URL với `size=20` → 200.

## 3. Actual và expected

- **Actual:** `crm-doc-output-drawer.component.ts:195-200` truyền `size: 10` → 400; lịch sử email rỗng/không tải; `console.error` trong flow Document/Email.
- **Expected (DES-API §4 / quy tắc page size):** UI gửi `size` tường minh thuộc `20/50/100/200` (ví dụ 20) → 200 `CRM_EMAIL_LIST_SUCCESS`, hiển thị lịch sử email, 0 `console.error`.
- **Evidence:** `.tmp/qa-s14/results-browser-flows.json` (`consoleErrors` — 2 mục `/api/v1/crm/emails?...&size=10`, `F9.doc-output.*`), `.tmp/qa-s14/results-api.json` (`contract.page-size-allowlist`, `document.*`), ảnh `evidence/qa-2026-12-22/f28-doc-output-drawer-preview.png`.

## 4. Sửa và re-test

| Lần / baseline / môi trường / lệnh-bước | Actual / expected | Kết quả | Evidence / QA / ngày |
| :--- | :--- | :--- | :--- |
| Lần 1 / HEAD `9bf01cbb` + working tree / stack QA local / flow F9 mở drawer doc-output | 400 `CRM_INVALID_PAGE_SIZE`, console.error ×2, lịch sử email không tải / 200, lịch sử hiển thị, 0 console.error | **Fail** | `results-browser-flows.json` / `sdlc-qa` / 2026-12-22 |
| Fix vòng 1 / HEAD `9bf01cbb` + working tree (2026-12-22) / build local `ng build crm-plugin` + `build-web-sme` + probe Playwright local dist mở drawer `?drawer=doc-output&entity=QUOTATION&id=q3&templateId=…&format=pdf` | Trước: `GET /crm/emails?...&size=10` 400; sau: `crm-doc-output-drawer.component.ts` đổi `size: 10` → `size: 20`; audit toàn bộ `paged()`/`size:` trong `plugins/crm/web` chỉ còn `20/50/100/200` (0 giá trị khác); probe: `200 GET /api/v1/crm/emails?entity_type=QUOTATION&entity_id=…&page=0&size=20&sort=created_at&direction=desc`, 0 console.error | **Fixed — chờ QA retest** (probe local dist; build exit 0) | `.tmp/dev-814/probe2.log`, `.tmp/dev-814/crm-plugin-build2.log` / `sdlc-developer` / 2026-12-22 |
| QA retest 2026-12-23 (`TR-S14-001` 1.1) / HEAD `9bf01cbb` + working tree + `TASK-814`/`TASK-815`; image backend `c353167ad755`, web `5a25aaa82588`; token `3a3e73eae15a5e18`; tenant `qa-s14-crm`; `api-retest.mjs`; `browser-flows.mjs` F9; `probe-824.mjs` | `GET /crm/emails?size=20` 200 `CRM_EMAIL_LIST_SUCCESS`; `size=10` vẫn 400 `CRM_INVALID_PAGE_SIZE` (contract allowlist giữ nguyên); drawer `doc-output` gọi `/crm/emails…size=20` 200, lịch sử email render (`F9.doc-output.history-rendered`, `F9.doc-output.email-row-visible` emailRows=2), `F9.doc-output.emails-200` không có 4xx; gửi email qua drawer UI 200 `CRM_DOCUMENT_EMAIL_SUCCESS`; 0 `console.error` / kỳ vọng size hợp lệ 200, lịch sử tải, 0 console.error | **Verified** | `results-api.json` `emails.*`/`email.*`, `results-browser-flows.json` F9, `f28-doc-output-drawer-preview.png` / `sdlc-qa` / 2026-12-23 |

## 5. Bàn giao

- Chuyển `sdlc-developer` đổi `size: 10` → `20` (hoặc giá trị hợp lệ) trong `crm-doc-output-drawer.component.ts`; rà soát các lời gọi `paged()` khác của CRM web đảm bảo chỉ dùng 20/50/100/200.
- **Fix vòng 1 (2026-12-22) — `sdlc-developer`:** đã đổi `size: 20` tại `plugins/crm/web/src/app/components/crm-doc-output-drawer.component.ts`; rà soát `plugins/crm/web/src/app/**` không còn hardcode size ngoài `20/50/100/200`. QA retest flow F9 trên bundle rebuild: `/crm/emails?...&size=20` trả 200, lịch sử email tải được, 0 `console.error`; cập nhật cùng `TR-S14-001` + ảnh mới.
- QA re-test flow F9: mở drawer doc-output, xác nhận `/crm/emails` 200, 0 console.error; cập nhật cùng `TR-S14-001` + ảnh mới.
