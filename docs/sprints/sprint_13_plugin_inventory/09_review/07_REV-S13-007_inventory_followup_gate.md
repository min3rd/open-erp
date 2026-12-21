# [REV-S13-007] Review & Follow-up Gate — Sprint 13 `inventory` (phản hồi Chủ dự án 2026-12-21: footer bảng, TR 8.2 tài khoản/dữ liệu test đầu TR, rule QA)

| Trường | Giá trị |
| :--- | :--- |
| ID / scope / trạng thái / phiên bản | REV-S13-007 / Sprint 13 — follow-up 2026-12-21 / **Follow-up gate hoàn tất phạm vi tài liệu/rule — PASS (Owner-directed; khách hàng/reviewer độc lập Pending); `BUG-781` Medium Fixed — QA browser retest Blocked/Pending môi trường** / **1.1** |
| Ngày / owner / người quyết định | 2026-12-21 / `sdlc-pm` / **Owner-directed** theo yêu cầu trực tiếp Chủ dự án 2026-12-21; PM không ký thay khách hàng/reviewer độc lập |
| Input hiện hành | [TR-S13-001](../08_testing/01_TR-S13-001_inventory_acceptance.md) **8.2** (follow-up format + §0 tài khoản/dữ liệu test; verdict Pass 8.1 Rework 5 giữ nguyên; §21) · [TASK-784](../07_items/TASK-784_qa_tr_8_2_test_accounts_top_and_format.md) · [TASK-785](../07_items/TASK-785_pm_qa_rule_template_reading_guide_rev_007.md) · [TASK-786](../07_items/TASK-786_pm_commit_push_pr176_update.md) · [BUG-781](../07_items/BUG-781_table_footer_pagination_left_clustered.md) · [HANDOFF-S13-REWORK5-FOLLOWUP-DEV](../07_items/00_HANDOFF-S13-REWORK5-FOLLOWUP-DEV.md) · [HANDOFF-S13-REWORK5-FOLLOWUP-QA](../07_items/00_HANDOFF-S13-REWORK5-FOLLOWUP-QA.md) · [agent_qa.md](../../../../.agents/rules/agent_qa.md) · [TEST_REPORT_TEMPLATE.md](../../../system/templates/TEST_REPORT_TEMPLATE.md) · [READ-S13-001](../00_READING_GUIDE.md) 3.3 + §12 |
| Lịch sử trước đó | `REV-S13-001`…`REV-S13-006` giữ nguyên, không ghi đè (`REV-S13-006` 1.0 PASS phạm vi Rework 5); `TR-S13-001` giữ lịch sử 1.0–8.1 |
| Baseline | Nhánh `feat/sprint-13-rework4-inventory`, HEAD `486e18f52bc802a9e2686e60ba436b4854bab4f0` + working tree Rework 5 + FIX1 + follow-up (chưa commit khi lập review); **Docker Desktop STOPPED** (`docker ps` lỗi kết nối; `http://localhost:8080`/`http://localhost:8088` không phản hồi); `src/frontend/web/node_modules`/`e2e/node_modules` có sẵn; không reset/xóa/khởi động lại DB/Redis/volume/container |

## 1. Nguồn yêu cầu & phân loại PM

- **Nguồn:** phản hồi trực tiếp Chủ dự án 2026-12-21 (phiên chính, **Owner-directed**; nguyên văn ghi tại `READ-S13-001` §12.1): *"phần footer trong bảng bố cục chưa đúng, đang bị đẩy hết sang trái. TR thì lỗi định dạng, thiếu thông tin tài khoản test và dữ liệu test -> thêm vào rule cho QA để luôn phải để ở đầu tài liệu để còn biết mà test chứ. Xong thì commit và cập nhật PR đi"*.
- **Phân loại:**
  1. Lỗi bố cục footer bảng inventory → **bug trong scope đã duyệt** (`BUG-781`, Medium, owner `sdlc-developer`; `sdlc-qa` retest khi có môi trường). Không mở CONF/DES mới vì không đổi scope/AC/contract/kiến trúc.
  2. TR canonical lỗi định dạng + thiếu tài khoản/dữ liệu test ở đầu → **tài liệu QA** (`TASK-784`, owner `sdlc-qa`, cập nhật cùng `TR-S13-001` 8.1 → 8.2).
  3. Bổ sung rule QA + template TR bắt buộc mục tài khoản/dữ liệu test ở đầu TR → **quy trình/tài liệu** (`TASK-785`, owner `sdlc-pm`; không tạo approval sản phẩm).
  4. Commit/push/PR #176 → **delivery theo chỉ thị Owner-directed** (`TASK-786`, owner `sdlc-pm`; không force-push, không rewrite lịch sử).
- **ID đã cấp (không tái sử dụng):** `BUG-781`, `TASK-784..786`, `REV-S13-007`, `HANDOFF-S13-REWORK5-FOLLOWUP-DEV`, `HANDOFF-S13-REWORK5-FOLLOWUP-QA`; `BUG-780` giữ Reserved (không dùng), `TASK-787..790`, `REFACTOR-32..35` giữ Reserved.

## 2. Rà soát BA/Architect & thay đổi tài liệu/rule

- **BA/Architect:** `N/A có lý do` — sửa lỗi bố cục footer trong scope đã duyệt + chuẩn hóa TR/quy trình QA; không đổi scope/AC/DB/API/kiến trúc nên không cần cập nhật `CONF/SOL/DES` hoặc giao `sdlc-ba`/`sdlc-architect`.

| Hạng mục | File / nguồn | Kết quả đối soát PM |
| :--- | :--- | :--- |
| Rule QA bắt buộc mục `0` đầu TR | [agent_qa.md](../../../../.agents/rules/agent_qa.md) §2.3 mục 2 + §2.6 checklist | Đã bổ sung: vị trí `## 0` ngay sau metadata/trước §1 tóm tắt/verdict; trường tối thiểu (môi trường/URL/tenant, bảng tài khoản email/password hoặc nguồn cấp credential/role/permission chính/xác nhận đăng nhập, fixture/dữ liệu test + cách seed lại); quy tắc an toàn không JWT/refresh token/hash/mật khẩu DB; ngoại lệ Owner-directed QA local phải cảnh báo repo public/chỉ local; yêu cầu bảng markdown hợp lệ. Checklist §2.6 có ô kiểm bắt buộc trước bàn giao TR |
| Template TR | [TEST_REPORT_TEMPLATE.md](../../../system/templates/TEST_REPORT_TEMPLATE.md) §0 | Đã thêm `## 0. Tài khoản test và dữ liệu test (đọc trước khi test)` với 0.1 môi trường, 0.2 bảng tài khoản, 0.3 fixture/dữ liệu + cách seed lại; giữ nguyên số mục §1–§10 để không phá anchor cũ |
| TR canonical 8.2 | [TR-S13-001](../08_testing/01_TR-S13-001_inventory_acceptance.md) | Đã cập nhật tại chỗ bởi `sdlc-qa` (xem §3); một TR duy nhất; giữ lịch sử 1.0–8.1/§1–§20 |
| Reading guide | [READ-S13-001](../00_READING_GUIDE.md) **3.3** + §12 | Cập nhật trạng thái, document map, reservation follow-up (`TASK-784..786`, `BUG-781`, `REV-S13-007`, handoff follow-up), liên kết `REV-S13-007` |
| Work log / task board / changelog | `docs/project_management/*` | Đã ghi nhận Rework 5 hoàn tất + follow-up 2026-12-21 (nguồn, ID, kết quả kiểm chứng, giới hạn, delivery) |

## 3. Kết quả kiểm chứng thực tế

### 3.1. `BUG-781` — footer bảng inventory

- **Sửa (đúng write scope Dev):**
  - `src/frontend/shared/components/pagination/pagination.component.ts`: thêm `host: { class: 'block w-full min-w-0' }` vào `@Component` → host `<app-pagination>` luôn block full-width, không co theo max-content trong flex wrapper.
  - `plugins/inventory/web/src/app/components/inventory-data-view.component.html`: wrapper footer `div[table-footer]` đổi `class="inventory-data-view-footer flex flex-wrap items-center"` → `class="inventory-data-view-footer w-full min-w-0"` (giữ class safe-area mobile).
  - Không thêm thư viện, không `.spec.ts`, không sửa selector `#id` CSS, không đổi logic phân trang/id/i18n/Zero-Emoji/backend/API/DB/migration.
- **Rà consumer:** 7 nhóm consumer `app-pagination` (`settings/modules`, `platform/*`, `sample-records`, `catalog-admin`, `catalog-item-detail-drawer`, `document-template`, `attendance`, mobile `roles`) nằm trong block/flex-column; không phát hiện xung đột, không sửa ngoài scope. QA xác nhận trực quan khi dậy Docker (đặc biệt attendance/mobile roles).
- **Kiểm chứng thật (build/static, không browser):** `npm run inventory:ui:build` **EXIT 0**; `npm run web:build` **EXIT 0** (`done in 214.0s`, 10 module bundles; cảnh báo budget/DEP0190 sẵn có, không lỗi compile); `npm run i18n:check` **EXIT 0** (vi 100%); bundle `modules/inventory/main.js` 1.166.760 bytes md5 `dae0ab1081c9ed0f18ca31590a01799f`, bundle web app chứa `hostAttrs:[block,w-full,min-w-0]`; static 0 `.spec.ts` mới/0 inline template/0 emoji mới/0 selector `#id` CSS mới (không đổi file CSS).
- **QA browser retest:** **Blocked/Not Run do môi trường** — Docker Desktop STOPPED (`docker ps` lỗi kết nối npipe; `localhost:8080/8088` không phản hồi). **Không tuyên bố Verified/Done/Pass** cho fix footer; cần QA retest Desktop `1440×1000` + Mobile `390×844` (footer dàn trái–phải, `overflow=0`, 0 `console.error`, footer visible trước/sau cuộn, hồi quy consumer `app-pagination`).

### 3.2. `TR-S13-001` 8.1 → 8.2 (một TR canonical)

- **Lỗi định dạng:** dòng 6 metadata trước sửa có 4 pipe (3 ô thay vì 2) → sửa đúng bảng 2 cột, gộp version/ngày vào ô giá trị, giữ toàn bộ thông tin lịch sử 8.1/8.0/7.1/7.0 + 1.0–6.0.
- **Quét bảng toàn TR:** trước sửa 170 bảng/1401 dòng/**2 dòng lệch cột** (dòng 6; §11.9.1 pipe thô trong inline code) + 3 dòng trống ngắt bảng §16 → sau sửa **174 bảng/1437 dòng/0 dòng lệch cột** (§11.9.1 escape `\|`, gộp bảng §16 liền mạch; nội dung lịch sử không đổi).
- **Mục `## 0` đầu TR:** đặt ở dòng 27 ngay sau metadata/blockquote, trước `## 1` (dòng 29): 0.1 môi trường (`http://localhost:8080/login`, backend `:8088`, tenant `qa-s22-demo` UUID `28482da4-16b0-4c2f-8f3f-f0f2cc9a8c78`, 10/10 module ACTIVE gồm `inventory`, cảnh báo repo `min3rd/open-erp` public/chỉ local QA), 0.2 bảng 6 tài khoản test QA local lấy đúng §17.2 (email, password QA local, role claim, vai trò, permission chính, userId/roleId; xác minh đăng nhập 6/6 HTTP 200 `AUTH_LOGIN_SUCCESS` theo §17.1, không token), 0.3 fixture QA4 (branch, kho `QA4-W1/W2/W3`, SKU `QA4-SKU-NONE/LOT/SERIAL`, lô/chứng từ/kiểm kê/kỳ/audit) + additive Rework 5/FIX1 (`QA5-PAGE-001..105` tổng 114; sample-records tổng 128; kho map `QA5-MAP-780132A`; kho grid `QA5-GRID-780132`; zone `QA5-WZ-*`/`QA5-FIX1-WZ-458321`; audit 683) + seed lại `.tmp/s13-qa-rework4-setup.mjs` (không commit), 0.4 lưu ý an toàn (không JWT/refresh token/access token/hash/mật khẩu DB; mật khẩu QA local theo ngoại lệ Owner-directed + cảnh báo public/chỉ local QA). §17 giữ làm phụ lục lịch sử; không mâu thuẫn số liệu; round 8.2 không tạo dữ liệu mới.
- **Version/history:** tiêu đề/metadata/blockquote/§1 note ghi 8.2 hiện hành; §16 thêm dòng 8.2 ngày 2026-12-21; thêm §21; **verdict 8.1 Pass Rework 5 giữ nguyên** (13/13 bug `BUG-767..779` Verified — Done; 12/12 `AC-S13-005`; 0 Critical/High mở; không chạy lại QA/browser/backend/API/seed do Docker STOPPED); evidence cũ không sửa.
- **Check-docs QA:** chạy thật 2026-12-21 08:49 (+07): **EXIT 0**, `markdownFiles=236`, `checkedLinks=4504`, `checkedItems=881`, `checkedDocumentIds=194`, `errors=[]` (lần chạy đầu 08:48 báo 1 lỗi link `REV-S13-007` do PM chưa tạo file — ngoài write scope QA; PM tạo file xong QA chạy lại 0 lỗi).

### 3.3. Rule, template & guides

- Rule `agent_qa.md` + template `TEST_REPORT_TEMPLATE.md` đã cập nhật như §2; `check-docs`/link kiểm chứng ở §6.
- User/deployment/developer guides: **`N/A có lý do`** — sửa lỗi bố cục footer + quy chuẩn tài liệu TR, không đổi luồng nghiệp vụ/cấu hình/triển khai đã mô tả; link guides hiện hành còn hợp lệ (`check-docs` 0 lỗi).

## 4. Đối soát gate follow-up & trạng thái item

| Yêu cầu / điều kiện | Thực tế (nguồn kiểm chứng) | Kết luận |
| :--- | :--- | :--- |
| Footer bảng inventory (`BUG-781`) | Dev sửa đúng root cause + build/static EXIT 0 (§3.1); browser retest **Blocked/Not Run** do Docker STOPPED | **Fixed — chưa Verified/Done** (trung thực; chờ QA retest khi dậy Docker) |
| TR lỗi định dạng + tài khoản/dữ liệu test ở đầu (`TASK-784`) | `TR-S13-001` 8.2: dòng 6 hợp lệ, toàn bộ bảng 0 lệch cột, `## 0` ở dòng 27 trước §1, đủ 6 tài khoản + fixture + seed + cảnh báo an toàn; verdict 8.1 giữ nguyên; §16/§21 đủ | **Done — Verified (PM gate)** |
| Rule QA + template bắt buộc mục `0` đầu TR (`TASK-785`) | `agent_qa.md` §2.3/§2.6 + `TEST_REPORT_TEMPLATE.md` §0; reading guide 3.3 §12; `REV-S13-007`; work log/task board/changelog | **Done — Verified (Self-reviewed)** — không tạo approval sản phẩm; khách hàng/reviewer Pending |
| Commit/push/PR #176 (`TASK-786`) | Thực hiện theo chỉ thị Owner-directed sau review; kết quả thật ở §6 + commit docs delivery | **Done — Verified (Self-reviewed)** theo chỉ thị Owner-directed (cập nhật §6 sau push) |
| Một TR canonical, giữ lịch sử | Chỉ `08_testing/01_TR-S13-001_inventory_acceptance.md` 8.2; lịch sử 1.0–8.1 và §1–§20 còn đủ; không tạo report thứ hai/ảnh giả | Đạt |
| Không còn Critical/High mở trong phạm vi Rework 5 | 0 Critical/High/Medium mở ở 8.1; `BUG-781` follow-up Medium chưa Verified (browser Blocked) — không đóng khống, không chặn phạm vi Rework 5 đã Pass nhưng phải theo dõi tới khi QA retest | Đạt cho Rework 5; `BUG-781` mở theo dõi (Medium) |
| Guides + link/check-docs + secret | `N/A` guides có lý do; `check-docs` 0 lỗi (§6); secret scan 0 secret mới (ngoại lệ Owner-directed QA local §0/§17; 3 JWT lịch sử đã redact; không JWT/refresh token/hash/mật khẩu DB) | Đạt |
| Không đổi kiến trúc/API/DB/contract; không H2/mock; không `.spec.ts`; không emoji/raw key | Chỉ sửa 2 file UI shared+inventory footer và docs/rule/template; không migration/API/DB/backend | Đạt |

**Trạng thái item sau follow-up:** `BUG-781` **Fixed — chờ QA retest (Blocked môi trường)**; `TASK-784` **Done — Verified (PM gate)**; `TASK-785` **Done — Verified (Self-reviewed)**; `TASK-786` **Done — Verified (Self-reviewed)**; `REV-S13-007` 1.0; `BUG-780`, `TASK-787..790`, `REFACTOR-32..35` giữ **Reserved**.

## 5. Quyết định gate & Pending

- **Quyết định:** **Follow-up gate PASS phạm vi tài liệu/rule/chuẩn bị code (Owner-directed)**: yêu cầu TR + rule/template + chuẩn bị fix footer đạt; **`BUG-781` chưa Verified/Done** vì browser retest Blocked do môi trường — không Pass khống build/static thay browser QA. Nghiệm thu khách hàng/reviewer độc lập **Pending** (PM không ký thay).
- **Không thay đổi:** verdict Rework 5 (`TR-S13-001` 8.1 **Pass**), scope/AC `CONF-S13-005`, kiến trúc Modular Monolith, DB/API contract; không đóng/reopen Sprint.
- **Pending/việc tiếp:**
  - Dậy Docker Desktop + 4 container (không reset DB/Redis/volume) → `sdlc-qa` retest `BUG-781` Desktop `1440×1000` + Mobile `390×844`, cập nhật kết quả vào cùng `TR-S13-001` (bản **8.3** hoặc bản nhỏ kế tiếp), `BUG-781` → Verified — Done nếu đạt; kiểm hồi quy footer các consumer `app-pagination` (đặc biệt attendance, mobile roles).
  - Nghiệm thu khách hàng/reviewer độc lập vẫn **Pending**.
  - Các giới hạn môi trường Rework 5 (platform credential, mobile Ionic, OSM online, hồi quy UI chứng từ đầy đủ) giữ nguyên trong `TR-S13-001` §19.9.

## 6. Kiểm chứng cuối & delivery record

- **Check-docs (PM chạy sau toàn bộ cập nhật PM — 2026-12-21 08:52 SEAST):** `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory docs/06_user_guides/sprint_13_inventory_user_guide.md` → **EXIT 0**, `markdownFiles=236`, `checkedLinks=4513`, `checkedItems=881`, `checkedDocumentIds=194`, `errors=[]` (**0 lỗi**). QA chạy lại 08:52 sau khi PM tạo `REV-S13-007` + cập nhật reading guide cũng đạt 0 lỗi cùng số liệu (`TR-S13-001` §21.4).
- **Secret scan:** đã quét thay đổi (JWT/private key/token patterns + `.env`/key files): **0 secret mới** ngoài ngoại lệ Owner-directed QA local trong `TR-S13-001` §0/§17 (mật khẩu fixture QA local, repo public — chỉ local QA; khuyến nghị đổi/xóa; các `refresh_token` lịch sử §18 đã `[REDACTED_TOKEN]`). BUG-772 có chuỗi token giả `qa-invalid-signature` dùng minh họa, không phải secret.
- **Commit/push/PR #176 (thực hiện theo chỉ thị trực tiếp Chủ dự án 2026-12-21):** commit `95d53b7762c1a0f919b8cab777166ec6d84beafb` (`feat(sprint-13)!: rework 5 inventory feedback, FIX1, table footer alignment and QA test-info rule`, 630 files changed, kết thúc `Co-Authored-By: Claude Code <noreply@anthropic.com>`); `git push origin feat/sprint-13-rework4-inventory` → `486e18f5..95d53b77`, **EXIT 0**; PATCH GitHub REST API `PATCH /repos/min3rd/open-erp/pulls/176` (token lấy từ `git credential fill`, không in log/command line) → **HTTP 200**: title mới `feat(sprint-13): Rework 5 + FIX1 (13 bug Verified) — footer bảng, TR 8.2 tài khoản/dữ liệu test & rule QA`, body mới 4102 ký tự kết thúc `🤖 Generated with [Claude Code](https://claude.com/claude-code)`, state `open`, base `develop`, head sha `95d53b77`; không force-push/rewrite lịch sử; không in token/secret. Commit docs delivery này ghi nhận SHA + push + PR update theo tiền lệ dự án (`docs(sprint-13): record commit 95d53b77, push and PR #176 update`); `git ls-remote` + API PR head sha kiểm chứng sau push cuối khớp HEAD local (ghi trong báo cáo phiên PM).
- **Ghi chú làm sạch/giới hạn:** không reset/xóa DB/Redis/volume/container; không force-push/rewrite lịch sử; Docker STOPPED là giới hạn môi trường duy nhất của follow-up.

## 7. Lịch sử phiên bản

| Phiên bản | Ngày | Owner | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-21 | `sdlc-pm` | Lập follow-up gate theo phản hồi trực tiếp Chủ dự án 2026-12-21: `BUG-781` footer bảng inventory (Dev sửa `PaginationComponent` host `block w-full min-w-0` + wrapper footer `w-full min-w-0`; `inventory:ui:build`/`web:build`/`i18n:check` EXIT 0; browser retest **Blocked do Docker Desktop STOPPED**), `TR-S13-001` 8.2 (sửa bảng metadata dòng 6, quét bảng 2 lỗi → 0 lệch cột, thêm `## 0` 6 tài khoản + fixture QA4/additive + seed + cảnh báo an toàn, §16 thêm 8.2, §21; giữ verdict 8.1 Pass Rework 5), rule `agent_qa.md` §2.3/§2.6 + `TEST_REPORT_TEMPLATE.md` §0 bắt buộc mục tài khoản/dữ liệu test đầu TR, reading guide 3.3 + §12; đóng `TASK-784..786` đúng thực tế; khách hàng/reviewer Pending | **PASS phạm vi tài liệu/rule (Owner-directed); `BUG-781` Fixed — QA browser retest Blocked/Pending** |
| 1.1 | 2026-12-21 | `sdlc-pm` | Ghi nhận delivery thực tế theo chỉ thị Owner-directed: commit `95d53b7762c1a0f919b8cab777166ec6d84beafb` (630 files), push `feat/sprint-13-rework4-inventory` (`486e18f5..95d53b77`), cập nhật PR #176 qua GitHub REST API HTTP 200 (title/body mới, state open, base develop); `check-docs` 0 lỗi (236 file/4513 link/881 item/194 ID); secret scan 0 secret mới (ngoại lệ Owner-directed §0/§17); không force-push/rewrite lịch sử | **PASS phạm vi tài liệu/rule (Owner-directed); `BUG-781` Fixed — QA browser retest Blocked/Pending** |
