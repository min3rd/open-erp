# [TASK-828] Fix BUG-837 — cố định Tailwind content scope để host dist == image/served

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `TASK-828` / Task carry-over fix (Sprint 15 theo dõi hiện hành; **nguồn Sprint 14** `BUG-837`) / Sprint 15 — `sprint_15_plugin_purchasing` |
| GitHub Issue | #218 (https://github.com/min3rd/open-erp/issues/218) |
| Severity / trạng thái | **Low (deviation)** / **Done — QA verified vòng 11 (2026-12-28, baseline `0f9a9ed0`, `TR-S14-001` 1.12; PM verified 2026-12-28; GitHub #218 Closed; PR #221 open)**; lịch sử: Done — QA retest vòng 10 Verified, In Progress — dispatched `sdlc-architect` + `sdlc-developer` (2026-12-28) |
| Owner/agent / reviewer | `sdlc-architect` (build/Tailwind scope design) + `sdlc-developer` (build script/CSS/config) / `sdlc-qa` (build lại host + image, kiểm token/selector/served==image) |
| Cập nhật / baseline | 2026-12-28 / nhánh `fix/sprint-14-carryover-bugs` từ `origin/develop` `a74c95c6`; nguồn `BUG-837` Sprint 14 (#202) |
| depends_on / blocks / parent | depends_on `BUG-837`; blocks đóng `BUG-837` (#202) / parent: carry-over Sprint 15 §6 `READ-S15-001` |
| Input / liaison | [`BUG-837`](../../sprint_14_plugin_crm/07_items/BUG-837_host_dist_tailwind_deviation.md); `REV-S14-005` 1.0 §3.4 `IR-06`; `src/frontend/web/src/styles.css`; `src/frontend/web/.postcssrc.json`; `scripts/build-web-sme.mjs`; `deployments/docker/Dockerfile.web`; `TR-S14-001` 1.6 §1/§6.3/§8 |
| Write scope | `sdlc-architect`: design/build deviation doc (`DES-ARCH`/`DEP-CRM-001` nếu cần) + `TASK-828`/`BUG-837`; `sdlc-developer`: `src/frontend/web/src/styles.css`, `plugins/*/web/src/styles.css` (nếu cần), `scripts/build-web-sme.mjs`, `src/frontend/web/angular.json`/PostCSS config nếu cần; **không** sửa migration cũ/AGENTS/rules/`.spec.ts`/TR/QA evidence; ưu tiên fix thật để host==image==served, nếu bất khả thi mới chốt deviation văn bản + QA xác nhận |

## 1. Mục tiêu và scope

- Cố định content scope Tailwind (v4) để build host và image/served cho cùng `index.html`/`styles.css` token và selector (ưu tiên fix thật, không chỉ chốt deviation).
- Hiện tại host token `87d8c2df8df42cf7` khác served/image `c7c511cb9cb9192e`, `hostOnlySelectors=80`, `imageOnlySelectors=0`; nguyên nhân nghi do auto source detection quét khác nhau giữa host (repo có docs/.tmp) và Docker context (`.dockerignore` loại docs/.tmp). Architect xác nhận và chốt scope tường minh (ví dụ `@import 'tailwindcss' source(none)` + `@source` core/shared/module) sao cho host == image.
- Đảm bảo không mất utility cho web/shared/module; `served==image` 100%; nếu sửa shared CSS cần regression module/core settings theo rule.

## 2. Các thao tác

- [ ] Architect xác nhận nguyên nhân khác biệt Tailwind host vs image (auto-detection / `.dockerignore`), chốt content scope tường minh + cập nhật tài liệu design/build nếu cần.
- [ ] Developer sửa CSS/build config; build lại host dist và image web; kiểm token + selector diff (`hostOnlySelectors`, `imageOnlySelectors`) và 11 module bundle/styles.
- [ ] QA rebuild/redeploy web image (và host dist), kiểm token/md5/served==image, cache/headers, browser Desktop+Mobile regression; evidence mới; cập nhật TR canonical.
- [ ] Cập nhật `BUG-837`/`TASK-828`; chỉ đóng Issue #202/#218 sau QA Verified (hoặc deviation được QA/Architect xác nhận nếu không khả thi — nhưng ưu tiên fix thật).

## 3. Tiêu chí và kiểm chứng

- [ ] Host dist token == image/served token; `hostOnlySelectors=0`, `imageOnlySelectors=0` (hoặc khác 0 có giải trình/QA xác nhận nếu deviation bất khả kháng); served==image 100%.
- [ ] Không mất CSS utility ảnh hưởng UI (regression browser Desktop+Mobile, 0 `console.error`); 11 module bundles/styles hợp lệ.
- [ ] Build script/Dockerfile cập nhật (nếu cần) và tài liệu đồng bộ; `check-docs` 0 lỗi; `git diff --check` 0.

## 4. Bàn giao và lịch sử

- **Dispatch 2026-12-28:** `sdlc-architect` + `sdlc-developer`; baseline `a74c95c6`.
- **Trạng thái:** **Done — QA retest vòng 10 Verified (2026-12-28, baseline `c6d55568`, `TR-S14-001` 1.11; PM verified 2026-12-28; GitHub Closed; PR #221 open)**; lịch sử: In Progress — dispatched `sdlc-architect` + `sdlc-developer` (2026-12-28)

## 5. QA retest vòng 10 (2026-12-28)

- QA retest vòng 10 **Verified** (2026-12-28, `TR-S14-001` 1.11, baseline `c6d55568`): Tailwind content scope tường minh; host rebuild `node scripts/build-web-sme.mjs` exit 0 (531.0s, 11 module bundles); host == image == served **435/435**, token cả 3 `eaaea3ae5f4fdd25`, index md5 `800be146…`; root styles selectors **833/833** hostOnly=0/imageOnly=0/servedVsImage=0; 11/11 module main+styles + selector diff 0; đủ 4 utility shared; `static-check-r10` 36/36; browser computed CSSOM/grid/maxHeight đúng; cache 9/9 fresh/warm/old-token/persistent; headers no-cache/immutable; 404 module không SPA. Evidence `results-static-check.json`, `results-cache.json`, `r10-cache-01..03`; `TR-S14-001` 1.11 §4.22 R-26; chưa commit/push/đóng GitHub issue (PM xử lý).

## 6. QA retest vòng 11 (2026-12-28)

- QA retest vòng 11 **Verified** (2026-12-28, `TR-S14-001` 1.12, baseline `0f9a9ed0`): host rebuild `node scripts/build-web-sme.mjs` exit 0 (191.3s, 11 module bundles); host == image == served **435/435**, token cả 3 `d4c0b063f94a0b0e`, index md5 `48f7d108…`; root `styles-75Q3FL5R.css` 74,638B selectors **834/834/834** 0 diff; 11/11 module main+styles + selector diff 0; 6 utility gồm `min-w-24`/`max-w-full` root+11 module; `static-check-r11` **37/37**; browser CSSOM 6 utility + computed 11px + roles grid/max-h; cache **9/9** fresh/warm/old-token/persistent (DCL 110ms); headers no-cache/immutable, 404 module không SPA. Evidence `results-static-check.json`, `results-cache.json`, `r11-20`, `r11-cache-01..03`; `TR-S14-001` 1.12 §4.23 R-31; chưa commit/push/đóng GitHub issue (PM xử lý).
