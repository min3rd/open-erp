# [BUG-712] Bảng `Lượt chạy` workflow còn `id` trùng giữa các dòng: `workflow-screen-btn-23`, `workflow-screen-badge-10`, `workflow-screen-badge-11` lặp 5 lần

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-712 / Bug / Sprint 22 — `sprint_22_modular_monolith` |
| Severity / trạng thái | **Low** / **Reopened** — QA retest TR-S22-001 1.3 (2026-12-18): 3 id tĩnh đã nêu (`workflow-screen-btn-23`, `workflow-screen-badge-10/11`) đã hết và nút/badge bảng Lượt chạy, Việc của tôi, Luồng đã keyed theo UUID; **nhưng** tab Luồng còn id trùng `workflow-screen-icon-13` (2 lần với 2 định nghĩa, Desktop+Mobile) → chưa đạt “DOM audit 0 duplicate id”; chờ developer sửa nốt |
| Reporter / owner đề xuất | `sdlc-qa` (TR-S22-001 1.2, retest BUG-704/706 trên web dist fix vòng 2) / `sdlc-developer` — Module web `workflow` (`plugins/workflow/web/src/app/workflow-screen.component.html`) |
| AC / dependency | AC-S22-05 (stable element ID invariant — id ổn định, duy nhất); [CONF-S22-001](../04_confirmation/01_CONF-S22-001_sprint_22_scope_and_ac.md); [TR-S22-001](../08_testing/02_TR-S22-001_modular_monolith_acceptance.md) 1.2 §12; [BUG-706](BUG-706_residual_stable_id_gaps.md) (đã verified cho các phần trong phạm vi bug đó) |
| Component / write scope đề xuất | `plugins/workflow/web/src/app/workflow-screen.component.html` — nút mở chi tiết dòng và badge trạng thái/kết quả theo dòng — QA chỉ đọc, không sửa code |
| Baseline | Branch `feat/sprint-13-plugin-inventory`, HEAD `453e9017` + working tree Sprint 13 + Sprint 22 W1–W10 + fix round 1/2 (uncommitted; QA không commit/push) |
| Môi trường | Windows 10 Pro, Playwright Chromium Desktop `1440×1000` + Mobile `390×844` (isMobile/hasTouch/DSF 3); web `http://localhost:8080` (QA nginx tạm phục vụ web dist build sau fix vòng 2), backend `http://localhost:8088` (QA harness từ image SME); tenant `qa-s22-demo`, 5 lượt chạy workflow (3 definition, 6 instance trong DB) |

## 1. Hiện tượng và bằng chứng

Trong lúc retest BUG-704/706 trên tab `Lượt chạy` của `/settings/apps/workflow` (Desktop 1440×1000):

1. 5 tab chính đã có `id` đúng theo fix BUG-706: `workflow-screen-tab-inbox`, `workflow-screen-tab-flows`, `workflow-screen-tab-builder`, `workflow-screen-tab-runs`, `workflow-screen-tab-reports`.
2. Bảng lượt chạy hiển thị 5 dòng; bấm tab `Lượt chạy` (selector `#workflow-screen-tab-runs`) thấy **5 nút mở chi tiết cùng id `workflow-screen-btn-23`**, và các tag trạng thái/kết quả dùng lại **`workflow-screen-badge-10`** và **`workflow-screen-badge-11`** cho cả 5 dòng (audit DOM ghi nhận `runButtonCount: 5`, `workflowDuplicates: ["workflow-screen-badge-10","workflow-screen-badge-11","workflow-screen-btn-23"]`).
3. Hệ quả thao tác: QA phải dùng `locator('#workflow-screen-btn-23').first()` để mở chi tiết dòng đầu; script automation chọn `#workflow-screen-btn-23` không xác định được dòng, dễ mở sai lượt chạy; vi phạm yêu cầu `id` duy nhất của Stable Element ID Invariant (AGENTS.md/UI-UX §8).
4. Luồng nghiệp vụ không bị chặn: chi tiết lượt chạy vẫn mở được (BUG-704 đã verified); đây là phần tử phụ/lặp id nên QA xếp severity **Low**, cùng nhóm với BUG-706 nhưng ngoài phạm vi đã fix của BUG-706 (BUG-706 chỉ xử lý 5 tab workflow + form row buttons/tabs + mobile drawer/hamburger; developer ghi chú giữ nguyên `workflow-screen-btn-*` hiện có ngoài phạm vi).

Bằng chứng: [qa-s22-retest2-browser.log](../08_testing/evidence/s22-qa-2026-12-18/qa-s22-retest2-browser.log) (bước `B704-workflow-run-detail-desktop`: `runButtonCount:5`, `workflowDuplicates`...) · [retest2-bug704-workflow-run-detail-desktop.png](../08_testing/evidence/s22-qa-2026-12-18/retest2-bug704-workflow-run-detail-desktop.png) (5 dòng lượt chạy + panel chi tiết) · [retest2-bug704-workflow-run-detail-mobile.png](../08_testing/evidence/s22-qa-2026-12-18/retest2-bug704-workflow-run-detail-mobile.png).

## 2. Các bước tái hiện

1. Chạy backend + web same-origin (`http://localhost:8080`), đăng nhập `TENANT_ADMIN` tenant `qa-s22-demo` có ≥2 lượt chạy workflow.
2. Mở `/settings/apps/workflow`, chờ tab `#workflow-screen-tab-runs`; bấm tab `Lượt chạy`.
3. Audit toàn bộ `[id]` trong bảng lượt chạy hoặc đếm `document.querySelectorAll('[id="workflow-screen-btn-23"]').length` → 5; tương tự `workflow-screen-badge-10`, `workflow-screen-badge-11` → lặp theo dòng.
4. Quan sát nút "Mở" mỗi dòng dùng cùng id tĩnh; thử chọn dòng thứ 2 bằng `#workflow-screen-btn-23` để thấy không định vị được duy nhất.

## 3. Expected / Actual

- **Expected:** Mỗi nút mở chi tiết và badge trạng thái/kết quả theo dòng có `id` duy nhất gắn khóa dòng/lượt chạy, ví dụ `workflow-screen-btn-open-<runId>` / `workflow-screen-badge-status-<runId>` (hoặc theo chỉ số/key ổn định), không trùng giữa các dòng; DOM audit 0 duplicate id.
- **Actual:** Cả 5 dòng dùng chung id tĩnh `workflow-screen-btn-23` (nút Mở), `workflow-screen-badge-10` và `workflow-screen-badge-11` (badge); tổng cộng 3 id bị lặp.

## 4. Hệ quả và hướng xử lý đề xuất

- **Hệ quả:** vi phạm Stable Element ID Invariant ở màn hình workflow (AC-S22-05), script QA/automation không chọn được dòng cụ thể bằng `#id`; thao tác tay vẫn hoạt động nên Low, không chặn AC-S22-06.
- **Đề xuất:** trong `workflow-screen.component.html`, sinh id theo khóa dòng cho nút mở chi tiết và các badge trạng thái/kết quả (tương tự cách BUG-706 đã làm cho form: `form-screen-btn-open-<id>`/`form-screen-badge-status-<id>`), thống nhất helper/pattern `*-screen-*-<key>`; rà soát các bảng khác trong module workflow (tasks/reports) cùng mẫu id tĩnh; bổ sung DOM audit chặn id trùng. Không đổi contract API/hành vi.
- **QA/PM gate:** QA không sửa code; chuyển PM giao `sdlc-developer`; xử lý cùng đợt với các bug High BUG-708/709/710/711/713 và retest tại TR-S22-001 (1.3).

## 5. Fix vòng 3 (2026-12-18)

> Trạng thái fix: **Resolved** — Developer đã sửa template, rebuild web dist + web image; chờ QA retest TR-S22-001 1.3 xác nhận Verified/Done. Bug chưa được đánh Verified/Closed.

- **Nguyên nhân gốc:** `plugins/workflow/web/src/app/workflow-screen.component.html` dùng `badgeId`/`buttonId` tĩnh trong các `@for` theo dòng (`workflow-screen-badge-10`, `workflow-screen-badge-11`, `workflow-screen-btn-23` cho bảng Lượt chạy; tương tự badge/nút tĩnh cho bảng Việc của tôi và Luồng) nên mọi dòng dùng chung `id`.
- **File sửa:** `plugins/workflow/web/src/app/workflow-screen.component.html` — sinh id theo khoá dòng (UUID entity), giữ nguyên hành vi/API:
  - **Lượt chạy (`runs`)**: nút mở `workflow-screen-btn-open-<instance.id>`, badge trạng thái `workflow-screen-badge-status-<instance.id>`, badge kết quả `workflow-screen-badge-result-<instance.id>` (thay `workflow-screen-btn-23`, `workflow-screen-badge-10`, `workflow-screen-badge-11`).
  - **Việc của tôi (`inbox`)**: `workflow-screen-badge-overdue-<task.id>`, `workflow-screen-badge-status-<task.id>`, `workflow-screen-btn-open-<task.id>`.
  - **Luồng (`flows`)**: `workflow-screen-badge-status-<definition.id>`, `workflow-screen-btn-edit-<definition.id>`, `workflow-screen-btn-publish-<definition.id>`, `workflow-screen-btn-publish-confirm-<definition.id>`, `workflow-screen-btn-cancel-publish-<definition.id>`.
  - Các id tĩnh số còn lại nằm ngoài vòng lặp (control đơn) hoặc đã keyed theo `task.id`/`event.id`/node id (bảng task/event trong chi tiết lượt chạy); không còn id tĩnh lặp giữa các dòng.
- **QA selector note (cần cập nhật script):** bỏ selector cũ `#workflow-screen-btn-23`, `#workflow-screen-badge-10`, `#workflow-screen-badge-11`; dùng pattern `#workflow-screen-btn-open-<runId>`, `#workflow-screen-badge-status-<runId>`, `#workflow-screen-badge-result-<runId>` (UUID lượt chạy lấy từ dữ liệu/`#workflow-screen-tbl-3`).
- **Kiểm chứng thật:**
  - `node scripts/build-web-sme.mjs` → **exit 0** (461.2s, 10 module bundles merged; host dist `src/frontend/web/dist/web/browser` đồng bộ), log `.tmp/s22-fix3/host-web-build.log`.
  - Bundle `workflow/main.js` (host dist và trong web image vừa build): chuỗi cũ `workflow-screen-btn-23`, `workflow-screen-badge-10`, `workflow-screen-badge-11` xuất hiện **0 lần**; template mới có `workflow-screen-btn-open-` (2), `workflow-screen-badge-status-` (3), `workflow-screen-badge-result-` (1).
  - Web container tạm phục vụ `/modules/workflow/main.js` → **200**; Docker web image rebuild exit 0.
- **Chưa chạy / giới hạn:** Developer không chạy lại Playwright/DOM audit Desktop/Mobile (QA thực hiện ở retest 1.3).

## 6. QA retest TR-S22-001 1.3 (2026-12-18) — Partial / Reopened (Low)

**Baseline retest:** cụm SME thật từ `npm run sme:up` (web image `openerp/openerp-web:sme-local` build sau fix vòng 3); web `http://localhost:8080`, backend `http://localhost:8088`; tenant `qa-s22-demo` seed qua API chính thức; 3 lượt chạy workflow (`COMPLETED`), 2 định nghĩa workflow (`qa-s22-form-flow` + định nghĩa thứ 2 từ retest API). Script: `scripts/qa/s22-retest3-browser.mjs`, `scripts/qa/s22-retest3-bug712-audit.mjs`. Log/ảnh sanitized tại `../08_testing/evidence/s22-qa-2026-12-18-r3/`.

- **Phần đã Pass (đúng 3 id được nêu trong bug):**
  - Tab **Lượt chạy** Desktop `1440×1000` (3 dòng): `workflow-screen-btn-23`, `workflow-screen-badge-10`, `workflow-screen-badge-11` xuất hiện **0 lần**; mỗi dòng có nút mở `workflow-screen-btn-open-<runId>`, badge trạng thái `workflow-screen-badge-status-<runId>`, badge kết quả `workflow-screen-badge-result-<runId>` (đủ 3+3+3, unique, đúng UUID lượt chạy); mở chi tiết **dòng thứ 2** bằng `#workflow-screen-btn-open-<runId>` → API `GET /api/v1/workflow/instances/<runId>` 200/1.690 byte, panel “Tiến trình” hiển thị, 0 id trùng toàn trang.
  - Tab **Lượt chạy** Mobile `390×844`: 2 dòng hiển thị, id keyed theo UUID, mở chi tiết bằng selector mới thành công, `overflow=0`, 0 app `console.error`, 0 id trùng.
  - Tab **Việc của tôi**: 0 dòng task trong dữ liệu retest, 0 id trùng; template đã keyed theo `task.id` (đối chiếu source).
  - Tab **Luồng**: nút sửa `workflow-screen-btn-edit-<definitionId>` (2 nút, unique, đúng UUID định nghĩa), badge trạng thái `workflow-screen-badge-status-<definitionId>` (2 badge, keyed) — không còn nút/badge id tĩnh trong vòng lặp.
- **Phần còn Fail (residual):** trên tab **Luồng** với 2 định nghĩa, DOM audit ghi nhận **`workflow-screen-icon-13` xuất hiện 2 lần** (Desktop: `icon13Occurrences=2`, duplicates `[{id:"workflow-screen-icon-13",count:2}]`; Mobile: `icon13Occurrences=2`, duplicates `[{id:"workflow-screen-icon-13",count:2}]`). Nguyên nhân: `plugins/workflow/web/src/app/workflow-screen.component.html` dòng ~269 vẫn dùng `[hostId]="'workflow-screen-icon-13'"` cho icon trong nút Sửa nằm trong `@for` theo dòng định nghĩa (lỗi y hệt pattern BUG-706 đã sửa cho `form-screen-icon-edit-<id>`). Do đó tiêu chí “DOM audit 0 duplicate id” của bug chưa đạt.
- **Ảnh:** [r3-bug712-workflow-runs-desktop.png](../08_testing/evidence/s22-qa-2026-12-18-r3/r3-bug712-workflow-runs-desktop.png) · [r3-bug712-workflow-runs-mobile.png](../08_testing/evidence/s22-qa-2026-12-18-r3/r3-bug712-workflow-runs-mobile.png) · [r3-bug712-workflow-flows-desktop.png](../08_testing/evidence/s22-qa-2026-12-18-r3/r3-bug712-workflow-flows-desktop.png) (2 dòng định nghĩa → 2 lần id trùng) · [r3-bug712-workflow-flows-mobile.png](../08_testing/evidence/s22-qa-2026-12-18-r3/r3-bug712-workflow-flows-mobile.png).
- **Log:** [qa-s22-retest3-browser.log](../08_testing/evidence/s22-qa-2026-12-18-r3/qa-s22-retest3-browser.log) · [qa-s22-retest3-bug712-audit.log](../08_testing/evidence/s22-qa-2026-12-18-r3/qa-s22-retest3-bug712-audit.log) (B712-A1/A3 Pass; B712-A2/A4 Fail do `workflow-screen-icon-13`).
- **Kết luận / hướng sửa đề xuất:** giữ severity **Low**, chuyển trạng thái **Reopened** — phần 3 id được nêu đã sửa đúng, nhưng cần keyed nốt icon trong nút Sửa của bảng Luồng (ví dụ `'workflow-screen-icon-edit-' + definition.id`), rà soát các bảng khác (boards/reports/task/event chi tiết, tab Builder node icon) cho các `hostId` tĩnh số trong vòng lặp, rebuild web dist + web image rồi QA audit lại DOM Desktop+Mobile (≥2 định nghĩa, 0 duplicate id). Không chặn AC-S22-06; là caveat Low của AC-S22-05/trạng thái 1.3.

## 7. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-18 | QA tạo bug từ retest TR-S22-001 1.2 (audit DOM tab Lượt chạy workflow: 3 id lặp giữa 5 dòng); trạng thái Open, severity Low | QA retest 2026-12-18; evidence `../08_testing/evidence/s22-qa-2026-12-18/qa-s22-retest2-browser.log` |
| 0.2 | 2026-12-18 | Developer fix vòng 3: sinh id duy nhất theo UUID dòng cho bảng Lượt chạy (`btn-open-<runId>`, `badge-status-<runId>`, `badge-result-<runId>`) và tương tự cho Việc của tôi/Luồng; rebuild host web dist + web image, bundle cũ 0 lần xuất hiện; chuyển trạng thái **Resolved** (chờ QA retest 1.3 + cập nhật selector) | Developer fix vòng 3 — xem mục 5; log `.tmp/s22-fix3/host-web-build.log`, `.tmp/s22-fix3/docker-build-web.log` |
| 0.3 | 2026-12-18 | QA retest TR-S22-001 1.3 trên cụm SME thật: 3 id `workflow-screen-btn-23`/`badge-10`/`badge-11` đã hết; nút/badge bảng Lượt chạy + Việc của tôi + Luồng keyed theo UUID và unique; mở chi tiết dòng 2 bằng `#workflow-screen-btn-open-<runId>` Pass Desktop+Mobile; **tuy nhiên** tab Luồng còn duplicate `workflow-screen-icon-13` (2 định nghĩa → 2 lần, Desktop+Mobile) nên chưa đạt DOM audit 0 duplicate id → chuyển trạng thái **Reopened** (Low), chờ developer sửa nốt | QA retest 2026-12-18; TR-S22-001 1.3 §13; evidence `../08_testing/evidence/s22-qa-2026-12-18-r3/` |
