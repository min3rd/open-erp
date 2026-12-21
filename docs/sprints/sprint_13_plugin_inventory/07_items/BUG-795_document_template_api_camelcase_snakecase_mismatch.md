# [BUG-795] Document-template: API trả camelCase nhưng UI đọc snake_case → row id `undefined`, cột `—`, nút "Thiết kế" mở `/studio/undefined`, studio gọi `versions//data-sources` 405

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-795 / Bug tích hợp API↔UI (document-template) / Sprint 13 — follow-up 4 (2026-12-21) |
| Severity / trạng thái | **High** / **Verified — Done** (2026-12-21; QA retest 8.8 trên bundle follow-up 4C — xem §5; đã QA Verified) |
| Reporter / owner-agent | `sdlc-qa` (kiểm D `document-template` 12 màn, HANDOFF-S13-FOLLOWUP4-QA 0.1); đề nghị `sdlc-developer` xác nhận baseline + sửa contract |
| AC / flow / mức | Bất biến stable ID (`<module>-<screen>-<element>`), API contract 4 khuôn mẫu + UI document-template hoạt động (list → detail → studio); 0 `console.error` · **High** (luồng Kho mẫu → Thiết kế/Studio bị hỏng, row ID `undefined`, 405 mỗi lần mở Studio) |
| Cập nhật / input version | 2026-12-21 / [TR-S13-001 8.7 §26](../08_testing/01_TR-S13-001_inventory_acceptance.md) · baseline `bbd53771` + working tree follow-up 4 |
| depends_on / blocks / parent | phát hiện trong đợt follow-up 4 (có thể tồn tại từ baseline — Dev xác nhận); parent: [FEAT-86](./FEAT-86_inventory_feedback_2026_12_19_rework5.md) |

## 1. Hiện tượng

- Mở `/settings/apps/document-template`: bảng "Kho mẫu" có 1 dòng "Mẫu QA S22" nhưng các cột Phân hệ/Phạm vi/Chế độ/Phiên bản/Trạng thái/Cập nhật đều hiển thị `—`; DOM row id là `doctpl-templates-row-undefined` (kèm `doctpl-templates-row-undefined-scope`, `-status`, `-open`, `-actions`).
- Nút "Thiết kế" điều hướng tới `/settings/apps/document-template/studio/undefined`; mở trực tiếp `/settings/apps/document-template/studio/<template-id-hợp-lệ>` gọi `GET /api/v1/doctpl/templates/<id>/versions//data-sources?size=200` (version rỗng) → **405 Method Not Allowed** (2 request, `console.error`); trang `source-editor` bị cùng lỗi.
- **Nguyên nhân:** `GET /api/v1/doctpl/templates?size=5` trả `data.items[0]` với key **camelCase**: `templateId, templateCode, name, moduleCode, entityType, formId, scopeLevel, branchId, branchName, lang, designerMode, paperPreset, activeVersionId, activeVersionNumber, versionStatus, sourceFormat, systemReadonly, status, updatedAt`. UI đọc **snake_case**: `row.template_id` (`plugins/document-template/web/src/app/models/doctpl.model.ts:130,153,316`), `template-registry.component.html:107,126,131,149,156`, `template-registry.component.ts:412` (`/studio/${row.template_id}`), `output-drawer.component.ts:75,129`, `studio.component.ts:360` (`listDataSources(this.templateId, versionId)` với `versionId` lấy từ `active_version_id` undefined).
- Đây là defect phát hiện khi QA mở đủ 12 màn document-template theo DES-UI-S13-004 §7; cần Dev xác nhận có thuộc baseline trước follow-up 4 hay không (API/UI DTO lệch nhau).

## 2. Kết quả mong đợi

- Thống nhất contract JSON giữa backend document-template và UI (snake_case theo model UI hiện tại hoặc cập nhật model/UI theo camelCase — một nguồn duy nhất, giữ API standards 4 khuôn mẫu).
- Bảng Kho mẫu hiển thị đủ Phân hệ/Phạm vi/Chế độ/Phiên bản/Trạng thái; row id ổn định `doctpl-templates-row-<template_id>`; nút Thiết kế mở `/studio/<id>`; Studio lấy đúng version đang active, không gọi URL `versions//data-sources`, 0 `console.error`.

## 3. Bước tái hiện & evidence

1. Đăng nhập admin → `/settings/apps/document-template` (1440×1000): quan sát cột `—`, DOM id `doctpl-templates-row-undefined*`.
2. Bấm "Thiết kế" → URL `/studio/undefined`; hoặc mở `/settings/apps/document-template/studio/b6b44a4a-1a33-42b7-9494-c7a63c2436e5` → Network 405 `.../versions//data-sources?size=200` ×2 (`doctpl-studio` 1440/840/390, `doctpl-source-editor` 1440/390).
3. API: `GET /api/v1/doctpl/templates?size=5` (admin) → 200, keys camelCase; `GET .../templates/<id>/versions//data-sources?size=200` → 405 `METHOD_NOT_ALLOWED`.
- Evidence: `08_testing/evidence/followup4-2026-12-21/data/api-defect-probes.json` (mẫu response + 405), `data/forms-d.json` (rows `doctpl-studio`, `doctpl-source-editor`), `data/copy-forms.json`; ảnh `f01-matrix-ab/1440x1000/20-document-template.png` (cột `—`), `f03-forms-d/1440x1000/028-doctpl-studio.png`, `039-doctpl-source-editor.png`, `036-doctpl-outputs.png`.

## 4. Dev xử lý 4C (2026-12-21) — Fixed — chờ QA retest

- **Xác nhận baseline:** lỗi tồn tại trước follow-up 4 — backend document-template serialize camelCase mặc định Jackson trong khi UI/model `doctpl.model.ts`, `template-registry`, `studio`, `source-editor` đọc snake_case.
- **Contract thống nhất (snake_case):** `plugins/document-template/src/main/java/com/vn9melody/openerp/plugins/doctpl/dto/DocumentTemplateDtos.java` thêm `@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)` cho **60/60 record** (request + response); response trả `template_id, template_code, module_code, scope_level, active_version_id, active_version_number, version_status, designer_mode, paper_preset, updated_at...`; request UI gửi snake_case được nhận đúng; giữ 4 khuôn mẫu API, route/status/mã phản hồi, không đổi DB/migration.
- **UI:** `template-registry` dùng `row.template_id` cho `doctpl-templates-row-<template_id>`, hiển thị đủ cột Phân hệ/Phạm vi/Chế độ/Phiên bản/Trạng thái/Cập nhật; nút Thiết kế mở `/settings/apps/document-template/studio/<id>`; `studio.component.ts` lấy `active_version_id` (fallback version đầu) và gọi `/versions/<versionId>/data-sources`; `source-editor` nhận `versionId` từ studio, không còn `versions//data-sources` 405.
- **Kiểm chứng thực tế:** API deployed `GET /api/v1/doctpl/templates?size=5` → **200**, có `template_id`/không có `templateId`; `GET /templates/<id>` 200; `GET /templates/<id>/versions/<active_version_id>/data-sources?size=200` **200** `DOCTPL_DATA_SOURCE_LIST_SUCCESS`. UI desktop: row ID `doctpl-templates-row-b6b44a4a-1a33-42b7-9494-c7a63c2436e5` (không `undefined`), cột có giá trị; bấm "Thiết kế" → `/studio/b6b44a4a-...`; deep link studio `h1=1`, 0 raw key, 0 405/bad response, 0 console.error. Test `S13Followup4cIntegrationTest.doctplTemplatesUseSnakeCaseContract` **PASS** trên PostgreSQL/Redis thật.

## 5. QA retest 8.8 (2026-12-21) — **Pass → Verified — Done**

- **Baseline:** branch `feat/sprint-13-rework4-inventory`, HEAD `bbd537719d81b50a68de4eb83bb8dd563f85c012` + working tree follow-up 3+4B+4C chưa commit (QA không sửa code/config/nginx/loader/DB; không commit/push); 4 container healthy; served `index.html` md5 `d901572470c90ed68f10cf0c4e6d9f5e`; token served == recompute 10 styles (mask trong evidence); 10/10 module `main.js` served==local; tenant `qa-s22-demo`; QA read-only 0 write. Chi tiết + ảnh: [TR-S13-001 8.8 §27](../08_testing/01_TR-S13-001_inventory_acceptance.md).
- **API (`docs/sprints/sprint_13_plugin_inventory/08_testing/evidence/followup4d-2026-12-21/data/bugs-a.json` `api`):** `GET /api/v1/doctpl/templates?size=5` = 200 `DOCTPL_TEMPLATE_LIST_SUCCESS`, 19 key snake_case (`template_id, template_code, module_code, scope_level, active_version_id, active_version_number, version_status, updated_at...`), `camelKeys=[]`; `GET .../templates/<id>` = 200 `DOCTPL_TEMPLATE_GET_SUCCESS` (active version `975f8c83-bb88-422a-946e-81a152d0ae1a`); `data-sources?size=200` = 200 `DOCTPL_DATA_SOURCE_LIST_SUCCESS` cho active version.
- **UI (`bugs-a.json` `doctpl`, `bugs-a2.json`; ảnh `docs/sprints/sprint_13_plugin_inventory/08_testing/evidence/followup4d-2026-12-21/f06-bug-verify/{1440x1000,840x700,390x844}/795-*.png`, `doctpl-1440x1000/795-*.png`):**
  - Kho mẫu 3 VP: row id `doctpl-templates-row-b6b44a4a-1a33-42b7-9494-c7a63c2436e5` (không `undefined`), đủ cột MẪU/PHÂN HỆ/PHẠM VI/CHẾ ĐỘ/PHIÊN BẢN/TRẠNG THÁI/CẬP NHẬT/THAO TÁC; nút Thiết kế mở `/studio/<id>`.
  - Studio 3 VP: data-sources 200, `/versions//` = 0, 405 = 0, console = 0, không `undefined`.
  - Source-editor drawer 3 VP (`add-source` 1440/840, `mobile-add-source` 390): URL `?studioTab=sources&drawer=source-editor&step=1`, mở trên active version, 2 call data-sources đều 200, 0 405/undefined; quan sát: 14/17 button toolbar 24–32px @1440/840 (pre-existing, mobile 390 17/17 ≥40px).
  - 11 màn doctpl + studio + source-editor: 0 raw key/undefined; `verify` có 404 `/api/v1/doctpl/verify/qa-dummy-token` (mã QR giả lập — negative-path hợp lệ, hiển thị thông báo inline).
- **Not Run:** write flow tạo/sửa/clone/publish (read-only) — covered Dev `S13Followup4cIntegrationTest` 2/2 PASS trên PostgreSQL/Redis thật (theo handoff 4C).
- **Kết luận:** `BUG-795` **Pass → Verified — Done** (đóng); giữ lịch sử Reopened 8.7.
