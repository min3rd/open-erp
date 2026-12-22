# [TASK-812] Build 11 module, i18n, test baseline counts, 3 bộ tài liệu (User/Deployment/Developer), regression & Dev handoff (Sprint 14 — `FEAT-88`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `TASK-812` / Task triển khai (Bước 07) / Sprint 14 — `sprint_14_plugin_crm` |
| Severity / trạng thái | **High** / **Blocked — chờ TASK-804, TASK-809, TASK-811 (PM chưa dispatch Dev)** |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-qa` (kiểm sau handoff) / PM Gate DoD; independent reviewer **Pending** |
| Ngày / input version | 2026-12-22 / `READ-S14-001` 2.1; `CONF-S14-001` 3.0; `SOL-S14-001` 1.1; `ADR-S14-001` 1.1; `ADR-S14-002` 1.1; `DES-ARCH/DB/API/UI-S14-001` 1.1; `TRACE-S14-001` 1.1; `REV-S14-002` 1.0 (PM Gate DES PASS có điều kiện); baseline code `origin/develop` `2df114d8` (chưa gồm tài liệu Sprint 14; chốt commit sau khi PR #178/#179 merge) |
| depends_on / blocks | depends_on: `TASK-804`, `TASK-809`, `TASK-811` · blocks: `TASK-813` · parent: [`FEAT-88`](./FEAT-88_crm_module_11_inprocess.md) |
| Write scope (dự kiến) | Chỉ các đường dẫn dưới đây + cập nhật chính file item này và handoff/bằng chứng Dev theo quy định; **không** sửa ngoài scope, không sửa migration cũ, không `.spec.ts`, không H2/mock DB |

## 1. Mục tiêu & phạm vi

Chốt build/test baseline cho module #11 và bàn giao Dev: build web đủ 11/11 module; cập nhật đầy đủ test đếm 10→11 / 94→157 / 96→159 / 108→149 / 110→151 (ModuleBoundaryArchitectureTest, UnifiedSchemaRlsTest, các lookup khác); backend test suite module CRM + regression 10 module; i18n parity; static cache config; cập nhật 3 bộ tài liệu User Guide (kèm flows/ảnh sau QA), Deployment Guide (migration/backup/rollback/toggle/static cache), Developer Guide (module #11, contracts, roles, test commands); tạo `00_HANDOFF-S14-DEV.md` tổng hợp lệnh/evidence/limitations cho QA; **không** tạo TR/QA sign-off.

**Nguồn & hợp đồng:** [CONF-S14-001 3.0](../04_confirmation/01_CONF-S14-001_sprint_14_scope_and_ac.md) (AC `AC-17..AC-24, AC-29..AC-33`), [DES-ARCH/DB/API/UI](../06_designs/01_TRACE-S14-001_crm_traceability.md) 1.1, [REV-S14-002](../09_review/02_REV-S14-002_design_gate.md) 1.0, `AGENTS.md` + rule hiện hành; docs-only hiện tại, **chưa dispatch Dev** (chờ chỉ thị triển khai).

**Write scope đường dẫn cụ thể:**

- `src/backend/src/test/java/com/vn9melody/openerp/arch/ModuleBoundaryArchitectureTest.java (cập nhật đầy đủ 11 module/157/159/149 entity/resourceCount 11)`
- `src/backend/src/test/java/** (các file test đếm bị ảnh hưởng nếu còn 10/94/96/108/110; không nới assertion)`
- `scripts/build-web-sme.mjs, src/frontend/web/angular.json (nếu cần chỉnh cuối từ 804; ghi rõ)`
- `deployments/** (nginx cấu hình static cache/cache header nếu cần; không đổi dịch vụ ngoài)`
- `docs/06_user_guides/** (User Guide CRM/module #11; có thể bổ sung ảnh sau QA, không bịa evidence)`
- `docs/07_deployment_guides/** (migration V12.14/V12.15, backup/restore, toggle CRM, static cache) `
- `docs/08_developer_guides/** (module #11, in-process contracts, roles/data scope, build/test commands)`
- `docs/sprints/sprint_14_plugin_crm/07_items/00_HANDOFF-S14-DEV.md (mới — tổng hợp handoff Dev cho QA)`
- `docs/sprints/sprint_14_plugin_crm/07_items/TASK-812_crm_build_docs_i18n_handoff.md`

## 2. Deliverables / Output cần bàn giao

- Build web 11 module pass (đủ 11 `main.js` + styles + i18n), backend build/test module CRM + regression 10 module; test architecture/registry/foundation/RLS counts đạt 11/157/159/149/151; ghi đầy đủ lệnh/kết quả thực tế, DB/Redis test riêng.
- `00_HANDOFF-S14-DEV.md`: phạm vi đã làm, file/commit chưa commit, lệnh đã chạy, kết quả test/build, artifact build (không commit dist), evidence pre-check (nếu có), limitations/Not Run, hướng dẫn QA chạy lại; không ghi token/PII/secret.
- Cập nhật 3 bộ tài liệu liên quan đồng bộ (User/Deployment/Developer); link/anchor kiểm bằng `check-docs.mjs`; không tạo approval/TR.
- Cập nhật trạng thái các TASK đã hoàn tất (theo thực tế, không tự Done nếu chưa test); FEAT-88 giữ In Progress/Open chờ QA + Owner + merge.

## 3. Cách kiểm chứng & điều kiện hoàn thành (DoD task)

- `npm run web:build` (hoặc lệnh repo hiện hữu) exit 0, 11/11 module; `npm run i18n:check` parity; backend test suite CRM + regression 10 module trên PostgreSQL/Redis thật; architecture test pass với counts mới.
- Không còn assertion 10 module/94/96/108/110 ở test liên quan (grep); không H2/mock DB; không `.spec.ts`.
- Kiểm served==local pre-check Dev nếu deploy local: 11/11 module md5, build-token, cache headers; ghi rõ chưa thay QA độc lập.
- Chạy `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_14_plugin_crm docs/06_user_guides docs/07_deployment_guides docs/08_developer_guides docs/project_management` (hoặc phạm vi thay đổi) EXIT 0; `git diff --check`; secret scan 0.

- Ghi rõ lệnh đã chạy/chưa chạy, môi trường (PostgreSQL/Redis thật, schema/DB test riêng, không reset dữ liệu chung), kết quả thực tế; cập nhật trạng thái item + handoff; không tuyên bố QA Done/Closed thay QA/Owner.
- Không commit/push/PR nếu chưa có chỉ thị rõ ràng của người dùng/PM.

## 4. Lưu ý & giới hạn

- Không tạo TR/evidence QA chính thức, không sign-off thay QA; screenshot nghiệm thu QA do TASK-813 tạo mới 100% và nhúng vào TR canonical duy nhất.
- Không sửa docs Sprint 14 ngoài item/handoff được phép (reading guide/index PM sở hữu); nếu cần sửa docs khác ghi rõ cho PM.
- Không commit/push/PR khi chưa có chỉ thị; không đưa `.tmp`/dist/secret vào repo.
- Quy tắc chung: tenant `tenant_id` từ phiên đã xác thực + RLS fail-closed dưới `openerp_app`; không import internal module khác; API 4 khuôn mẫu + `code` UPPER_SNAKE_CASE + `ResponseKey` + DTO record + `@JsonProperty` snake_case; 100% i18n/Zero-Emoji; stable ID; không `.spec.ts`; test PostgreSQL/Redis thật; không sửa code/DB ngoài phạm vi.
- `REV-S14-002` là **PM Gate DES PASS có điều kiện**; independent reviewer **Pending**; điều kiện Gate phải được giữ trong handoff/QA/closure.

## 5. Lịch sử

| Phiên bản | Ngày | Owner | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-22 | `sdlc-pm` | Tạo item sau Owner confirmation 2026-12-22 + PM Gate DES `REV-S14-002`; xác định scope/dependency/output/kiểm chứng; **chưa dispatch Dev** | **Blocked — chờ TASK-804, TASK-809, TASK-811 (PM chưa dispatch Dev)** |
