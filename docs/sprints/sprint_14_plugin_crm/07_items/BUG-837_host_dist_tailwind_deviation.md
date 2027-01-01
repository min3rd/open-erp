# [BUG-837] Host dist `index.html`/`styles.css` khác image/served dist do phạm vi Tailwind (`IR-06`, Low deviation)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `BUG-837` / Bug deviation build/pipeline — host dist vs image/served (`IR-06`) / Sprint 14 — `sprint_14_plugin_crm` (phát hiện `REV-S14-005` 1.0 ngày 2026-12-28; PM cấp ID 2026-12-28) |
| GitHub Issue | #202 (https://github.com/min3rd/open-erp/issues/202) |
| Severity / trạng thái | **Low (deviation đã ghi)** / **Verified — QA retest vòng 11 (2026-12-28, baseline `0f9a9ed0`, `TR-S14-001` 1.12): host==image==served 435/435, token `d4c0b063f94a0b0e`, index md5 `48f7d108…`, selector parity 834/834 + 11 module 0 diff, `min-w-24`/`max-w-full` root+11 module; static 37/37, cache 9/9**; lịch sử: QA retest vòng 10 Verified (2026-12-28, baseline `c6d55568`), Open — Deferred PM decision 2026-12-28 (owner `sdlc-developer` + `sdlc-architect`) |
| Reporter / owner-agent / reviewer | Independent reviewer `REV-S14-005` 1.0 (`IR-06`) / `sdlc-developer` + `sdlc-architect` (khi xử lý ở Sprint 15) / `sdlc-qa` kiểm chứng lại; PM decision 2026-12-28 |
| Ngày / baseline / môi trường | Phát hiện 2026-12-28 / baseline `78c9d450` + nền `origin/develop` `71fb4c78`; `TR-S14-001` 1.6 §1/§6.3/§8 (evidence r5) |
| Input / dependency / write scope | `REV-S14-005` 1.0 §3.4 `IR-06`; `TR-S14-001` 1.6 §1/§6.3/§8; build scripts `scripts/build-web-sme.mjs`/Tailwind web config; write scope khi xử lý (Sprint 15): build script/Tailwind config/docs deviation; không sửa migration cũ/AGENTS/rules/`.spec.ts` |

## 1. Hiện tượng và hệ quả

Trên baseline `78c9d450`, host dist local (`src/frontend/web/dist` build trên host) có `index.html`/`styles.css` khác với image/served dist: host token `87d8c2df8df42cf7`, served/image token `c7c511cb9cb9192e`; `hostOnlySelectors=80`, `imageOnlySelectors=0` (Tailwind base scan phạm vi khác giữa host và container image). Đã chứng minh **served == image 100%** (67/67) nên production không lệch; deviation được ghi giải trình trong `TR-S14-001` 1.6 §1/§6.3/§8, nhưng chưa cố định phạm vi quét Tailwind trong build script. Hệ quả: kiểm chứng served==local trên host có nhiễu token/selector phụ (không ảnh hưởng bundle served), cần quy trình rõ ràng.

## 2. Tái hiện (theo `REV-S14-005` §3.4)

1. Build web dist trên host và build image/served tương ứng cùng baseline.
2. So sánh token `meta[name=openerp-build-token]` + `styles.css`: host `87d8c2df8df42cf7` vs served/image `c7c511cb9cb9192e`; khác 80 selector chỉ có ở host, 0 selector chỉ có ở image.
3. Đối chiếu served==image: 67/67 file khớp.

## 3. Actual và expected

- **Actual:** host dist khác image/served (80 selector Tailwind-only host, 0 ngược lại); served==image 100%; deviation đã ghi trong TR nhưng build script chưa cố định phạm vi quét.
- **Expected:** xác nhận/cố định content scope Tailwind để host dist trùng image/served (token/selector), hoặc chốt deviation văn bản trong Architect/Deployment Guide và quy trình QA kiểm served==image là tiêu chuẩn; QA kiểm chứng lại và cập nhật TR sprint đích.

## 4. Sửa và re-test

| Lần / baseline / môi trường | Actual / expected | Kết quả | Evidence / QA / ngày |
| :--- | :--- | :--- | :--- |
| Phát hiện — `REV-S14-005` 1.0 trên baseline `78c9d450`/`71fb4c78` | Host token `87d8c2df8df42cf7` khác served/image `c7c511cb9cb9192e`; `hostOnlySelectors=80`/`imageOnlySelectors=0`; served==image 100% (67/67); deviation đã ghi TR 1.6 §1/§6.3/§8 | **Open — Low deviation (đã ghi giải trình)** | `REV-S14-005` §3.4; `TR-S14-001` 1.6 §1/§6.3/§8 / independent reviewer / 2026-12-28 |
| PM decision 2026-12-28 — cấp `BUG-837`, severity **Low (deviation)** | Production served==image 100%, không lỗi chức năng; PM giữ **Open — Deferred**, owner `sdlc-developer` + `sdlc-architect`, đích **Sprint 15 backlog**; không chặn QA Pass/closure Sprint 14 theo DoD | **Open — Deferred (PM decision 2026-12-28)** | `REV-S14-005` §3.4; PM decision / `sdlc-pm` / 2026-12-28 |
| QA retest vòng 10 2026-12-28 (`TR-S14-001` 1.11, baseline `c6d55568`; image backend `434312fe9ab4` / web `498f3b72076d`; token `eaaea3ae5f4fdd25`) | Host rebuild `node scripts/build-web-sme.mjs` exit 0 (531.0s, 11 module bundles); host == image == served **435/435 file**, token cả 3 `eaaea3ae5f4fdd25`, index md5 `800be1464f0eb9f606002d79db9e09b4`; root styles 74,592B selectors **833/833** hostOnly=0/imageOnly=0/servedVsImage=0; 11/11 module main+styles + selector diff 0; đủ 4 utility shared; `static-check-r10` **36/36**; browser computed CSSOM/grid `260px 360px 524px`/maxHeight 520px; cache **9/9** fresh/warm/old-token/persistent; headers no-cache/immutable; 404 module không SPA / host token == image == served, selector parity 0, utilities không mất | **Verified** | Evidence `qa-2026-12-28-r10/results-static-check.json`, `results-cache.json`, ảnh `r10-cache-01..03`; `TR-S14-001` 1.11 §4.22 R-26, §6.3 / `sdlc-qa` / 2026-12-28 |
| QA retest vòng 11 2026-12-28 (`TR-S14-001` 1.12, baseline `0f9a9ed0`; image backend `434312fe9ab4` / web `6f131b91b6d6`; token `d4c0b063f94a0b0e`) | Host rebuild exit 0 (191.3s, 11 module bundles); host == image == served **435/435**, index md5 `48f7d108ccc702268eda711a7a8605e9`; root `styles-75Q3FL5R.css` 74,638B selectors **834/834/834** 0 diff; 11 module main+styles + selector 0 diff; 6 utility gồm `min-w-24`/`max-w-full` root + 11 module; `static-check-r11` **37/37**; browser CSSOM 6 utility + computed 11px + roles grid/max-h; cache **9/9** fresh/warm/persistent (DCL 110ms) / Kỳ vọng đã đạt | **Pass** | `TR-S14-001` 1.12 §4.23 R-31; evidence `qa-2026-12-28-r11/results-static-check.json`, `results-cache.json`, ảnh `r11-20`, `r11-cache-01..03` / `sdlc-qa` / 2026-12-28 |


## 5. Bàn giao / liên kết

- **Đích Sprint 15 backlog:** cố định content scope Tailwind/build-web-sme để host dist == image dist (hoặc chốt deviation văn bản + quy trình QA served==image); QA kiểm chứng lại bằng token/selector/diff; cập nhật TR sprint đích; không chặn Sprint 14.
- **Liên kết:** [`REV-S14-005`](../09_review/05_REV-S14-005_independent_review_rereview.md) §3.4; [`TR-S14-001`](../08_testing/01_TR-S14-001_crm_module_acceptance.md) 1.6 §1/§6.3/§8.


## Closure Sprint 14 (2026-12-28)

- Sprint 14 **CLOSED (2026-12-28)** — `REV-S14-003` 3.0 Closed; `FEAT-88` Done; PR #194 merged `57e8a46a`; QA sign-off `TR-S14-001` 1.10; `REV-S14-007` 1.0 PASS.
- Item này giữ nguyên **Open — Deferred** theo PM decision 2026-12-28 (Low, owner + đích Sprint 15 backlog, đã rollover `docs/sprints/sprint_15_plugin_purchasing/00_READING_GUIDE.md` §6); GitHub Issue giữ mở; không chặn closure Sprint 14 theo DoD (Low có item/owner/đích).


## Theo dõi carry-over (Sprint 15 — 2026-12-28)

- **Sprint nguồn:** Sprint 14 (đã Closed 2026-12-28); **Sprint theo dõi hiện hành:** Sprint 15 `sprint_15_plugin_purchasing`.
- **Fix task:** [`TASK-828`](../../sprint_15_plugin_purchasing/07_items/TASK-828_fix_bug_837_tailwind_content_scope_host_image.md) — GitHub #218; GitHub BUG #202; nhánh `fix/sprint-14-carryover-bugs` từ `origin/develop` `a74c95c6`; baseline `a74c95c6`.
- **Trạng thái (QA retest vòng 10):** **Verified — QA retest vòng 10 (`TR-S14-001` 1.11, baseline `c6d55568`, 2026-12-28; PM verified 2026-12-28; GitHub Closed; PR #221 open); chỉ Verified/Closed chính thức sau PM xác minh; lịch sử: In Progress — dispatch `sdlc-architect`/`sdlc-developer`.**
- **Trạng thái (QA retest vòng 11):** **Verified — QA retest vòng 11 (`TR-S14-001` 1.12, baseline `0f9a9ed0`, 2026-12-28; PM verified 2026-12-28; GitHub #202/#218 Closed; PR #221 open)**; host==image==served 435/435, selector 834/834, cache 9/9; lịch sử QA retest r10 Verified giữ nguyên.
