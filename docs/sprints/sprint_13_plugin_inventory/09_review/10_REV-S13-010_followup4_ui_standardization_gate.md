# [REV-S13-010] Review & Gate follow-up 4 — Sprint 13 `inventory` (UX/UI toàn màn: Screen Header, Information Copy, Filter Toolbar, Form/Drawer Layout — `BUG-783/790..798/800..802`, TR 8.9)

| Trường | Giá trị |
| :--- | :--- |
| ID / scope / trạng thái / phiên bản | REV-S13-010 / Sprint 13 — follow-up 4 (2026-12-21) / **PASS phạm vi follow-up 4 (Owner-directed; khách hàng/reviewer độc lập Pending; Not Run/OBS ghi rõ)** / **1.1** |
| Ngày / owner / người quyết định | 2026-12-21 / `sdlc-pm` / **Owner-directed** theo phản hồi trực tiếp Chủ dự án 2026-12-21 (title/subtitle lặp, copy lộ rule lập trình, filter/button lệch, form/drawer lệch) + chỉ thị coordinator; PM không ký thay khách hàng/reviewer độc lập |
| Input hiện hành | [TR-S13-001](../08_testing/01_TR-S13-001_inventory_acceptance.md) **8.9** (§28, giữ §26 8.7 Fail/§27 8.8 Fail làm lịch sử) · [TP-S13-001](../08_testing/01_TP-S13-001_inventory_test_plan.md) **5.8** · [DES-UI-S13-004](../06_designs/ui/04_DES-UI-S13-004_shared_screen_header_filter_toolbar_form_layout.md) 0.1 · [HANDOFF-S13-FOLLOWUP4-ARCH](../07_items/00_HANDOFF-S13-FOLLOWUP4-ARCH.md) · [HANDOFF-S13-FOLLOWUP4-DEV](../07_items/00_HANDOFF-S13-FOLLOWUP4-DEV.md) 0.2 · [HANDOFF-S13-FOLLOWUP4C-DEV](../07_items/00_HANDOFF-S13-FOLLOWUP4C-DEV.md) 0.2 · [HANDOFF-S13-FOLLOWUP4E-DEV](../07_items/00_HANDOFF-S13-FOLLOWUP4E-DEV.md) 0.2 · [HANDOFF-S13-FOLLOWUP4-QA](../07_items/00_HANDOFF-S13-FOLLOWUP4-QA.md) 0.1 · [HANDOFF-S13-FOLLOWUP4D-QA](../07_items/00_HANDOFF-S13-FOLLOWUP4D-QA.md) 0.1 · [HANDOFF-S13-FOLLOWUP4F-QA](../07_items/00_HANDOFF-S13-FOLLOWUP4F-QA.md) 0.1 · [TASK-794](../07_items/TASK-794_pm_followup4_gate_docs_commit_pr.md) · [READ-S13-001](../00_READING_GUIDE.md) |
| Lịch sử trước đó | `REV-S13-009` follow-up 3 giữ nguyên; `BUG-781..789` (trừ `BUG-788` backlog) Verified — Done giữ nguyên; `BUG-788` Medium backlog; `BUG-780` Reserved |
| Baseline | Nhánh `feat/sprint-13-rework4-inventory`, HEAD `bbd537719d81b50a68de4eb83bb8dd563f85c012` + working tree follow-up 3+4B+4C+4E (chưa commit khi review); 4 container healthy (`openerp-web` HTTP 200 `/healthz`, `openerp-backend` ready 200, `openerp-postgres-primary`, `openerp-redis`); backend đã rebuild/redeploy cho `BUG-795/797` (giữ DB/Redis/volume); served `index.html` md5 `d901572470c90ed68f10cf0c4e6d9f5e`, token `eb0ffb0ef2dfea89`, 10/10 module `main.js` served==local; form `main.js` cuối `c298523c5394aded2594461ae96c7013`; cache headers `BUG-789` intact |

## 1. Nguồn yêu cầu & phân loại PM

- **Nguồn:** phản hồi trực tiếp Chủ dự án 2026-12-21 (4 nhóm A/B/C/D):
  - A: *"tất cả các màn đều có 1 thiết kế rất ngu ngốc, nguyên dãy ở trên tận 4 lần title và subtitle có nội dung giống hệt nhau..."*
  - B: *"rất nhiều chỗ đánh dấu information nhưng lại mô tả rule lập trình???"*
  - C: *"các vùng tìm kiếm và filter cũng chưa tốt, căn chỉnh các button và các ô tìm kiếm đang lệch nhau, màn nào cũng bị"*
  - D: *"kiểm tra lại cả tất cả các form nữa, form nào cũng lệch"*
- **Phân loại:** bug UX/UI toàn màn + hồi quy phát hiện trong QA; không đổi kiến trúc API/DB/permission (trừ fix contract `BUG-795` snake_case + mapping entity `BUG-797` đã test PG/Redis thật); Owner-directed; khách hàng/reviewer độc lập **Pending**.
- **ID đã dùng:** `BUG-790` (High, title/subtitle/section-bar lặp), `BUG-791` (High, copy lộ rule lập trình/kiến trúc), `BUG-792` (High, filter/search toolbar lệch), `BUG-793` (High, form/drawer lệch); QA mở thêm/Reopen `BUG-783` (High, hồi quy footer viewport thấp), `BUG-794` (High, shared CSS min-h-10 desktop 40px), `BUG-795` (High, doctpl camelCase/snake_case), `BUG-796` (Medium, footer order), `BUG-797` (High, employee documents API 500), `BUG-798` (Low, mobile drawer -8px), `BUG-800` (Medium, employee tab IDs), `BUG-801` (High, mất header actions inventory), `BUG-802` (Medium, mobile filter toolbar cao), `BUG-799` (Medium backlog URL filter/tab state). `TASK-791..794`, handoff `FOLLOWUP4-ARCH/4-DEV/4B-DEV/4C-DEV/4E-DEV/4-QA/4D-QA/4F-QA`, `DES-UI-S13-004`.

## 2. Rà soát thực tế & các vòng QA

| Vòng | Kết quả QA | Điểm chính | Xử lý PM/Dev |
| :--- | :--- | :--- | :--- |
| QA 8.7 (`followup4-2026-12-21/`, 313 file = 285 PNG + 28 JSON/TXT) | **Fail** (A 93/98, B 99/99, C 100/146, D 71/127) | `BUG-791` Verified; `BUG-790/792/793` Reopened; `BUG-783` Reopened; mở `BUG-794..802` | PM gate Dev 4B Not Accepted; mở fix round 4C (`FOLLOWUP4C-DEV`) |
| QA 8.8 (`followup4d-2026-12-21/`, 391 file = 364 PNG + 27 JSON/TXT; cross-dir trùng 76 md5 với `followup4-2026-12-21/` do màn không đổi, 0 trùng thư mục cũ khác, 0 ảnh cũ sửa — deviation ghi rõ ở §4) | **Fail** (A 98/98, B 0 hit, C 146/146, D 125/127) | 11/12 bug 4C Verified; còn `BUG-793` Reopened do 3 toggle form-builder thiếu label row (2 row fail) | PM mở fix cuối `FOLLOWUP4E-DEV` (chỉ `form-screen.component.html`) |
| QA 8.9 (`followup4e-2026-12-21/`, 26 file = 6 PNG mới + 20 JSON/TXT; **cross-dir md5 overlap = 0**, 0 ảnh cũ sửa) | **Pass phạm vi follow-up 4E** (D 127/127 Pass; A 98/98; C 146/146; regression Pass) | `BUG-793` Verified — Done; 0 Critical/High mở; 0 bug mới | PM gate `REV-S13-010` PASS phạm vi follow-up 4 |

- **A (`BUG-790`) — Pass:** 33 màn × 3 VP = 99 dòng, 98 test / 1 NA (`form@390`); 98 Pass, h1 98/98, duplicate 98/98, retired ID 98/98, subtitle 98/98, header info 98/98, overflow 0, lỗi 0; `inventory-lots` h1 "Quản lý lô & serial" ≠ tab, `document-template` h1 "Quản lý kho mẫu" ≠ tab.
- **B (`BUG-791`) — Pass:** static 166 file / 625.743 key 0 hit; served 35/35 / 158.341 key 0 hit; browser vi/en 0 hit; `npm run i18n:check` EXIT 0; 0 `inventory.tooltip.sticky`; copy nghiệp vụ giữ; OBS-9 backend `PublicFormPageResource.java` hardcode vẫn còn (không chặn).
- **C (`BUG-792`/`BUG-794`) — Pass:** 162 dòng (54 scene × 3 VP), 146 test / 16 NA → 146 Pass/0 Fail; 130 toolbar/319 field; desktop control/button 32±1px, mobile 38/38 Pass; overflow 0; raw picker waiver 11; `attendance-admin-records` toggle Pass.
- **D (`BUG-793`/`BUG-794/796/798/800`) — Pass:** 134 dòng / 127 test / 7 NA → 127 Pass/0 Fail; btn40=0, toggle=0, inputGroup=0, footerOrder=0, panelViewport=0; validation single-display + aria Pass; form-builder 3 toggle `form-screen-tgl-1/2/3` label row 16px/control 32px, topDelta=0/heightDelta=0 tại 1440×1000 + 840×700, 390×844 NA; behavior click Pass, 0 write.
- **Contract/API fixes:** `BUG-795` doctpl DTO 60/60 record `@JsonNaming(SnakeCaseStrategy)`; API list/detail/data-sources 200 snake_case; UI registry/studio/source-editor row id đúng, 0 undefined/405; test `S13Followup4cIntegrationTest` 2/2. `BUG-797` `EmployeeDocumentEntity` mapping `created_at` (cột đã có V12.3.0, không migration); API `GET /api/v1/employee/employees/{id}/documents` **200**; test PG/Redis thật 21/21 combined + plugin tests BUILD SUCCESS; backend rebuild/redeploy giữ DB/Redis/volume.
- **`BUG-801`:** 8 màn inventory × admin/V2/V1; admin 8/8 action visible, V2 đúng quyền, V1 không nút tạo; click mở drawer/export/close Pass; `hideActions()` không trùng ID; h1=1; 0 lỗi.
- **`BUG-802`:** mobile 390×844 filter collapse mặc định, bảng 399/480px (trước 55–62px), toggle `inventory-<screen>-filters-toggle` + `?filters=1`, F5/Back giữ, mở filter controls ≥40px/không lệch; desktop filter luôn hiện.
- **Regression:** login/`/apps/inventory`→home/4 module route/public form/rail 840×700/footer 911×433 (footer y=374..420, scroll 111px, 0 double scroll)/map Esri 6/6+Photon 5/office 840×560/workflow+form 840×560/context menu/drawer tab 0 reload/mobile 390×844 overflow 0/touch<40=0/footer in viewport/cache headers (`57/57` root hashed immutable + md5 match, `306/306` `/modules/**` no-cache, `19/19` root static no-cache, token served==recompute) + warm-cache (0 unversioned style, reload 304) Pass; 0 console.error/404 ngoài known baseline employee `/me` 404; `BUG-789` giữ Verified.
- **Not Run / limitation:** platform `/platform/*` (thiếu credential platform-admin); catalog grants/sync drawer; attendance kiosk runtime (thiếu device token); employee assignment/contract sub-form; office share popover; doctpl write flow create/edit/clone/publish (read-only; covered Dev integration test 2/2); `form@390×844` NA, desktop attendance tabs @390; 11 locale khác vi/en thiếu key baseline; OBS-9; backend test không chạy lại ở 8.9 (backend không đổi từ 4C); `BUG-799`/`BUG-788` Medium backlog; `BUG-780` Reserved.

## 3. Đối soát gate follow-up 4

| Yêu cầu / điều kiện | Thực tế (nguồn kiểm chứng) | Kết luận |
| :--- | :--- | :--- |
| A — mỗi màn 1 h1, 0 title/subtitle/section-bar lặp | QA 8.9 §28 + 8.8 §27: A 98/98 Pass; `BUG-790` Verified | **Đạt** |
| B — tooltip/info/hint copy nghiệp vụ, 0 chuỗi kỹ thuật/rule lập trình | QA 8.7 §26: static 166 file/625k key 0 hit; served/browser vi/en 0 hit; `BUG-791` Verified; `i18n:check` EXIT 0 | **Đạt** |
| C — filter/search toolbar/button thẳng hàng | QA 8.9 §28: C 146/146 Pass, desktop 32±1/mobile ≥40, overflow 0; `BUG-792/794` Verified | **Đạt** |
| D — toàn bộ form/drawer/builder căn chuẩn, footer không che, validation không xô lệch | QA 8.9 §28: D 127/127 Pass; form-builder 3 toggle top/height delta 0; `BUG-793/794/796/798/800` Verified | **Đạt** |
| Không mất chức năng/regression (header actions, doctpl, employee docs, footer thấp, mobile table) | `BUG-801` admin 8/8; `BUG-795` API/UI 0 405; `BUG-797` docs 200; `BUG-783` footer in viewport; `BUG-802` mobile table 399–480px; regression Pass | **Đạt** |
| 0 Critical/High mở | `BUG-783/790..798/800..802` Verified — Done; `BUG-791` Verified; `BUG-788`/`BUG-799` Medium backlog có owner/đích | **Đạt** |
| Rules/DES/guides/TR canonical/evidence | `ui_ux_standards.md` §9–§12, `agent_ba.md` §4, `documentation_standards.md` §7, `agent_qa.md` §2.6; DES-UI-S13-004 0.1; TR 8.9 §28 (1 TR canonical, giữ lịch sử); evidence cross-dir overlap 0 ở 8.9; guides cập nhật 3.4/0.8/0.8 | **Đạt** |
| Trung thực QA/evidence & gate | QA 8.7 Fail → 8.8 Fail → 8.9 Pass thật; 0 Pass khống; deviation evidence 8.8 (76 md5 trùng `followup4-2026-12-21/` do màn không đổi, 0 trùng thư mục cũ khác, 0 ảnh cũ sửa) ghi rõ; 8.9 cross-dir 0 | **Đạt (có ghi chú deviation)** |
| Ký nghiệm thu khách hàng/reviewer độc lập | **Pending** — PM không tự ký thay | **Pending** |

## 4. Trạng thái item sau gate

- `BUG-783` **Verified — Done** (mở lại 8.7, retest 8.8 Pass); `BUG-790` **Verified — Done**; `BUG-791` **Verified — Done**; `BUG-792` **Verified — Done**; `BUG-793` **Verified — Done** (8.9); `BUG-794` **Verified — Done**; `BUG-795` **Verified — Done**; `BUG-796` **Verified — Done**; `BUG-797` **Verified — Done**; `BUG-798` **Verified — Done**; `BUG-800` **Verified — Done**; `BUG-801` **Verified — Done**; `BUG-802` **Verified — Done**.
- Backlog: `BUG-788` Medium (owner `sdlc-developer`, đích follow-up sau), `BUG-799` Medium (owner `sdlc-developer`, đích follow-up 5/backlog — chưa sửa đợt 4); `BUG-780` Reserved.
- `TASK-791` Architect Done — Self-reviewed; `TASK-792` Dev 4/4B/4C/4E delivered; `TASK-793` QA **Done — Verified** (8.9); `TASK-794` PM docs/REV/delivery.

## 5. Quyết định gate & Pending

- **Quyết định:** **PASS phạm vi follow-up 4 (Owner-directed)** — A/B/C/D + 12 bug follow-up 4 + regression đạt thật trên bundle cuối (web+backend) với QA 8.9; 0 Critical/High mở; không thay thế nghiệm thu khách hàng/reviewer độc lập (**Pending**).
- **Ghi chú deviation evidence 8.8:** QA chụp mới 364 PNG trong phiên, không copy/sửa ảnh cũ, nhưng 76 md5 trùng nội dung với `followup4-2026-12-21/` ở các màn không đổi giao diện (47 form mobile, 32 A/B, 6 C, 1 copy, 1 office); 0 trùng với followup2/3/rework5 hay thư mục khác. QA 8.9 đã đạt **cross-dir md5 overlap 0** với toàn bộ 2.492 file cũ (26 file mới = 6 PNG + 20 JSON/TXT). PM chấp nhận deviation 8.8 vì phản ánh trung thực ảnh chụp mới trên UI không đổi; không chỉnh ảnh để né trùng.
- **Pending/việc tiếp:** follow-up 5 `FEAT-87` Context Continuity (Dev/QA/PM) đang/tiếp tục; delivery gộp follow-up 3+4(+5) commit/push/PR #176 ghi bản 1.1; `BUG-799`/`BUG-788` backlog; OBS-9/Not Run ghi rõ; khách hàng/reviewer Pending.

## 6. Kiểm chứng cuối & delivery record

- **Check-docs (QA 8.9 + PM cuối):** QA 8.9 EXIT 0 (`295/6048/915/234`); **PM chạy lại sau cập nhật follow-up 5(+5B) tại bản 1.1:** `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory docs/06_user_guides/sprint_13_inventory_user_guide.md` → **EXIT 0**, `markdownFiles=306`, `checkedLinks=6416`, `checkedItems=922`, `checkedDocumentIds=243`, `errors=[]`.
- **Secret scan:** 0 JWT/password/credential/private key mới trong diff/untracked/evidence/TR (PM quét diff + untracked + evidence follow-up 3/4/4d/4e/5/5b = 0 hit; QA `verify-evidence.json` secretHits 0, raw token `regression.json` đã thay `<build-token>`); build token/secret đã mask trong evidence; ảnh chỉ email fixture topbar như các đợt trước; ngoại lệ QA local chỉ TR §0/§17; `.tmp` không commit.
- **Commit/push/PR #176 (bản 1.1 — gộp delivery follow-up 3+4+5+5B theo chỉ thị coordinator):** commit `fb3a8deaa1fed4fcd0560c701a76df0e79238811` (`feat(sprint-13)!: static cache, shared screen/form UI, context continuity (BUG-789, BUG-783/790..798/800..809, FEAT-87)`, 1412 file, +178079/−31691, trailer `Co-Authored-By: Claude Code <noreply@anthropic.com>`); push `bbd53771..fb3a8dea` **EXIT 0** (không force-push); PR #176 PATCH **HTTP 200** title `feat(sprint-13): follow-up 3–5 — static cache, shared UI/form, context continuity (FEAT-87, BUG-789/783/790..809 Verified; TR 8.11)`, body 4318 ký tự kết thúc `🤖 Generated with [Claude Code](https://claude.com/claude-code)`, state `open`, base `develop`, head `fb3a8dea`; `git ls-remote` khớp; 4 container healthy, served `/index.html` md5 `653fefec6870a22d12389fa82987ec85`, token `eb0ffb0ef2dfea89`, 10/10 module main served==local; commit delivery record kế tiếp ghi nhận.
- **Ghi chú:** giữ DB/Redis/volume/container; không force-push/rewrite lịch sử; không sửa evidence cũ; backend đã rebuild lại từ working tree 4C (follow-up 4) và 5B (BUG-806) giữ nguyên ở 5B.

## 7. Lịch sử phiên bản

| Phiên bản | Ngày | Owner | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-21 | `sdlc-pm` | Lập gate follow-up 4 sau QA 8.9 Pass: A/B/C/D đạt; 12 bug follow-up 4 Verified (`BUG-790..798`, `800..802`) + `BUG-783` Verified; `BUG-791` Verified; 0 Critical/High mở; `BUG-788`/`BUG-799` Medium backlog; TR 8.9 §28; evidence 8.9 cross-dir 0, deviation 8.8 ghi rõ; rules/DES/guides cập nhật; khách hàng/reviewer Pending | **PASS phạm vi follow-up 4 (Owner-directed; khách hàng/reviewer Pending)** |
| 1.1 | 2026-12-22 | `sdlc-pm` | Delivery gộp follow-up 3+4+5+5B: commit `fb3a8deaa1fed4fcd0560c701a76df0e79238811` (1412 file, +178079/−31691), push `bbd53771..fb3a8dea` EXIT 0, PR #176 PATCH HTTP 200 title/body mới head `fb3a8dea` state open base develop; `check-docs` cuối EXIT 0 (306/6416/922/243); secret scan 0 secret mới; 4 container healthy, served `653fefec…`/token `eb0ffb0e…`, 10/10 module main served==local | **PASS phạm vi follow-up 4 (Owner-directed; khách hàng/reviewer Pending)** |
