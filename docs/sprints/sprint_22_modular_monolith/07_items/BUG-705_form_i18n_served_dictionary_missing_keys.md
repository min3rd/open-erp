# [BUG-705] Public form hiển thị raw i18n key `FORM_NOT_PUBLISHED`/`FORM_NOT_FOUND` và bảng câu trả lời hiện `PLUGIN_FORM_ENTITY_WRITE_STATUS_SKIPPED` do dictionary form được serve thiếu 13 key

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-705 / Bug / Sprint 22 — `sprint_22_modular_monolith` |
| Severity / trạng thái | **Medium** / **Verified/Done (QA retest Pass tại TR-S22-001 1.2, 2026-12-18)** — QA retest Pass trên backend image SME thật (QA harness) + web dist fix vòng 2 (dictionary serve đủ 13 key, UI hết raw key) |
| Reporter / owner đề xuất | `sdlc-qa` (TR-S22-001 1.1) / `sdlc-developer` — Frontend/i18n build (`src/frontend/web/public/i18n/{vi,en}.json` hợp nhất từ `plugins/form/web/src/i18n/`) + Plugin Form web |
| AC / dependency | AC-S22-05 (100% i18n, không raw key trên UI) và phần còn lại của BUG-689; [CONF-S22-001](../04_confirmation/01_CONF-S22-001_sprint_22_scope_and_ac.md); [TR-S22-001](../08_testing/02_TR-S22-001_modular_monolith_acceptance.md); [BUG-689](BUG-689_public_form_page_blank_typeerror.md) |
| Component / write scope đề xuất | Frontend i18n dictionary đã build/serve (`/modules/form/i18n/{vi,en}.json`) + `plugins/form/web/src/i18n/` — QA chỉ đọc, không sửa code |
| Baseline | Branch `feat/sprint-13-plugin-inventory`, HEAD `453e9017` + working tree Sprint 13 + Sprint 22 W1–W10 + fix round BUG-689…703 (uncommitted; QA không commit/push) |
| Môi trường | Windows 10, JDK 21 / Quarkus `quarkus-run.jar` `:8090`, PostgreSQL 16 `openerp-postgres-primary` DB `openerp_qa_s22`, Redis `openerp-redis`, web dist `src/frontend/web/dist/web/browser` qua nginx `:4200`, Playwright Chromium Desktop `1440x1000` / Mobile `390x844`, tài khoản `TENANT_ADMIN` tenant `qa-s22-demo` |

## 1. Hiện tượng và bằng chứng

- Dictionary module form được web serve tại `/modules/form/i18n/vi.json` và `/modules/form/i18n/en.json` (200, ~268 KB / ~266 KB) **thiếu 13 key** có trong nguồn `plugins/form/web/src/i18n/{vi,en}.json` (330 key nguồn; bản public 4.993 key nhưng không chứa 13 key này): `FORM_NOT_PUBLISHED`, `FORM_NOT_FOUND`, `PLUGIN_FORM_RESPONSE_ENTITY_EVENT`, `PLUGIN_FORM_ENTITY_WRITE_STATUS_PENDING`, `..._OK`, `..._FAILED`, `..._SKIPPED`, `..._UNKNOWN`, và 5 key `..._HINT` tương ứng.
- Hệ quả trên trang public form (Desktop 1440×1000, không cần đăng nhập):
  - Form chưa publish `/public/forms/qa-s22-demo/qa-s22-draft-mxrrqmtd`: trang không còn trắng/crash (BUG-689 đã hết), `op-form-fill` mount và gọi `GET /api/v1/form/public/forms/{slug}` nhận `404 FORM_NOT_PUBLISHED`, nhưng tiêu đề lỗi hiển thị **chuỗi raw `FORM_NOT_PUBLISHED`** thay vì thông báo tiếng Việt.
  - Slug không tồn tại `/public/forms/qa-s22-demo/qa-s22-no-such-form`: nhận `404 FORM_NOT_FOUND` nhưng hiển thị **raw `FORM_NOT_FOUND`**.
- Hệ quả trên UI quản trị `/settings/apps/form` → `Câu trả lời` (`form responses`): các câu trả lời đã submit có `entity_write_status=SKIPPED` hiển thị raw key `PLUGIN_FORM_ENTITY_WRITE_STATUS_SKIPPED` (xem ảnh `retest-f06-form-responses-desktop.png`).
- Đối chiếu nguồn (chỉ đọc): fix BUG-689 §5.2 đã bổ sung `FORM_NOT_FOUND`, `FORM_NOT_PUBLISHED` vào `plugins/form/web/src/i18n/*.json`, nhưng dictionary public được serve (`src/frontend/web/public/i18n/{vi,en}.json`) không được cập nhật/hợp nhất lại các key này khi build web dist; 13 key còn lại của nguồn plugin form cũng chưa có trong dictionary public.

Bằng chứng: [bug-705-form-i18n-dictionary-missing-keys.log](../08_testing/evidence/s22-qa-2026-12-17/retest/bug-705-form-i18n-dictionary-missing-keys.log) · [retest-f07-public-form-unpublished-error-desktop.png](../08_testing/evidence/s22-qa-2026-12-17/retest/retest-f07-public-form-unpublished-error-desktop.png) · [retest-f07-public-form-notfound-error-desktop.png](../08_testing/evidence/s22-qa-2026-12-17/retest/retest-f07-public-form-notfound-error-desktop.png) · [retest-f06-form-responses-desktop.png](../08_testing/evidence/s22-qa-2026-12-17/retest/retest-f06-form-responses-desktop.png) · [qa-retest-browser.log](../08_testing/evidence/s22-qa-2026-12-17/retest/qa-retest-browser.log) (bước `F07-689-2b` Fail) · [qa-retest-api.log](../08_testing/evidence/s22-qa-2026-12-17/retest/qa-retest-api.log).

## 2. Các bước tái hiện

1. Chạy backend `:8090` + web dist same-origin `:4200`; seed form `qa-s22-form` (PUBLISHED) và form nháp `qa-s22-draft-*` (DRAFT) bằng `scripts/qa/s22-api-seed.mjs` / API chính thức.
2. Tải `GET http://localhost:4200/modules/form/i18n/vi.json` (và `en.json`): kiểm tra không có các key `FORM_NOT_PUBLISHED`, `FORM_NOT_FOUND`, `PLUGIN_FORM_ENTITY_WRITE_STATUS_SKIPPED`.
3. Mở `/public/forms/qa-s22-demo/qa-s22-draft-mxrrqmtd` (hoặc slug form nháp hiện hành) trên Chromium Desktop: trang hiển thị chuỗi `FORM_NOT_PUBLISHED` ở khu vực tiêu đề lỗi.
4. Mở `/public/forms/qa-s22-demo/qa-s22-no-such-form`: trang hiển thị chuỗi `FORM_NOT_FOUND`.
5. Đăng nhập `TENANT_ADMIN`, mở `/settings/apps/form` → `Câu trả lời`: cột/tag trạng thái ghi entity hiển thị raw `PLUGIN_FORM_ENTITY_WRITE_STATUS_SKIPPED`.

## 3. Expected / Actual

- **Expected:** Mọi chuỗi trên UI đi qua i18n (100% i18n, không raw key): form chưa publish hiển thị thông báo tiếng Việt/tiếng Anh theo dictionary (`FORM_NOT_PUBLISHED`), form không tồn tại hiển thị `FORM_NOT_FOUND`, trạng thái ghi entity trong bảng câu trả lời hiển thị nhãn i18n tương ứng; dictionary `/modules/form/i18n/{vi,en}.json` được serve phải chứa đủ key mà bundle/module dùng.
- **Actual:** Dictionary được serve thiếu 13 key; trang lỗi public form và bảng câu trả lời hiển thị raw key (`FORM_NOT_PUBLISHED`, `FORM_NOT_FOUND`, `PLUGIN_FORM_ENTITY_WRITE_STATUS_SKIPPED`). Trang không trắng, không `console.error`, không crash.

## 4. Hệ quả và hướng xử lý đề xuất

- **Hệ quả:** Vi phạm quy chuẩn 100% i18n trên đường lỗi của public form (BF-UI/AC-S22-05) và trên màn hình câu trả lời form; người dùng cuối thấy mã kỹ thuật raw thay vì thông báo nghiệp vụ. Không chặn submit public form (đường thành công đã Pass) nhưng là defect người dùng thấy trực tiếp, liên quan phần còn lại của BUG-689 (yêu cầu hiển thị lỗi i18n rõ ràng khi form chưa publish).
- **Đề xuất:** Cập nhật/đồng bộ lại dictionary public `src/frontend/web/public/i18n/{vi,en}.json` (và các locale khác nếu thuộc phạm vi build) từ nguồn `plugins/form/web/src/i18n/*.json` hoặc sửa bước merge i18n của `scripts/build-web-sme.mjs` để mọi key plugin (gồm 13 key thiếu) được đưa vào dictionary được serve; rebuild web dist và kiểm tra `node scripts/check-i18n-parity.mjs` + so khớp key giữa nguồn plugin và bản serve; bổ sung kiểm tra tự động chặn raw key trên trang public form và bảng câu trả lời.
- **QA/PM gate:** QA không sửa code, không tự đóng bug; chuyển PM giao `sdlc-developer`; sau khi fix rebuild lại web dist và retest đúng baseline, cập nhật cùng TR-S22-001 (giữ lịch sử 1.1).

## 5. Fix vòng 2

> Trạng thái fix: **Resolved** — Developer đã sửa, rebuild web dist và kiểm chứng cục bộ; chờ QA retest xác nhận Verified/Done tại TR-S22-001 1.2. Bug chưa được đánh Verified/Closed.

### 5.1 Nguyên nhân gốc

- Nguồn dictionary thật phục vụ `/modules/form/i18n/{locale}.json`: `angular.json` project `form-plugin` (và 8 module khác dùng nguồn host) khai báo assets `{ "glob": "**/*.json", "input": "public/i18n", "output": "i18n" }` — đường dẫn `public/i18n` tính theo workspace `src/frontend/web`, nên bundle module copy **`src/frontend/web/public/i18n/{locale}.json`**, KHÔNG phải `plugins/form/web/src/i18n/{locale}.json` (chỉ `inventory-plugin` dùng `public/i18n-inventory`, 358 key riêng).
- Fix round trước (BUG-689) bổ sung 13 key vào `plugins/form/web/src/i18n/*.json` (14 locale) lúc 22:41 nhưng không đồng bộ lại `src/frontend/web/public/i18n/*.json` (bản cuối 15:39) → dictionary web/app và module được serve thiếu 13 key. `op-form-fill` tải `/modules/form/i18n/{lang}.json`; màn hình form/câu trả lời dùng dictionary host `/i18n/{lang}.json`; `I18nService.t()` trả raw code khi thiếu key.
- Pipeline `scripts/build-web-sme.mjs` chỉ copy output build module (đã lấy từ `public/i18n`) và chưa merge các key chỉ có trong `plugins/*/web/src/i18n/*.json`. Kiểm tra chéo: `workflow`/`document-template` nguồn khớp host 0 thiếu; `office-webapp` module dict thiếu 17 key PDF/shape (overlay riêng xử lý phần PDF) — pipeline merge tổng quát xử lý luôn.

### 5.2 Thay đổi đã thực hiện

- `src/frontend/web/public/i18n/*.json` (đủ 14 locale: `vi,en,ar,de,es,fr,id,ja,ko,pt-BR,ru,th,zh-CN`): merge 13 key còn thiếu từ `plugins/form/web/src/i18n/<locale>.json` (không ghi đè key cũ; giá trị trùng khớp nguồn 100%). Số key:
  - `vi`, `en`: **4993 → 5006** key.
  - 12 locale còn lại: **4862 → 4875** key (giữ parity hiện có của các locale này).
  - 13 key đã bổ sung: `FORM_NOT_PUBLISHED`, `FORM_NOT_FOUND`, `PLUGIN_FORM_RESPONSE_ENTITY_EVENT`, `PLUGIN_FORM_ENTITY_WRITE_STATUS_PENDING`, `PLUGIN_FORM_ENTITY_WRITE_STATUS_OK`, `PLUGIN_FORM_ENTITY_WRITE_STATUS_FAILED`, `PLUGIN_FORM_ENTITY_WRITE_STATUS_SKIPPED`, `PLUGIN_FORM_ENTITY_WRITE_STATUS_UNKNOWN`, `PLUGIN_FORM_ENTITY_WRITE_STATUS_PENDING_HINT`, `PLUGIN_FORM_ENTITY_WRITE_STATUS_OK_HINT`, `PLUGIN_FORM_ENTITY_WRITE_STATUS_FAILED_HINT`, `PLUGIN_FORM_ENTITY_WRITE_STATUS_SKIPPED_HINT`, `PLUGIN_FORM_ENTITY_WRITE_STATUS_UNKNOWN_HINT`. (Nguồn `plugins/form/web/src/i18n` có 330 key; sau fix khớp host 0 thiếu mọi locale.)
- `scripts/build-web-sme.mjs`: thêm bước `mergeModuleSourceI18n()` sau khi build 10 module: với mỗi module có `plugins/<module>/web/src/i18n/*.json`, merge các key còn thiếu vào `dist/web/browser/modules/<key>/i18n/<locale>.json` (chỉ thêm, không xóa/ghi đè key host) để dictionary module được serve luôn đủ key nguồn; đã merge 17 key cho `modules/office-webapp/i18n/{vi,en}.json`.

### 5.3 Kiểm chứng

- `npm --prefix src/frontend/web run build -- --configuration production` → exit 0; `node scripts/build-web-sme.mjs` → exit 0 (10 module bundle merge, log có `merged 17 i18n keys ... modules/office-webapp/i18n/{vi,en}.json`).
- Kiểm tra file dist sau rebuild: `src/frontend/web/dist/web/browser/modules/form/i18n/{vi,en}.json` **5006 key, JSON hợp lệ, thiếu 13/13 = 0**, khớp 100% nguồn `plugins/form/web/src/i18n/{vi,en}.json`; `dist/web/browser/i18n/{vi,en}.json` cũng 5006 key, thiếu 0; 14 locale form nguồn vs public thiếu 0, giá trị khác 0; `modules/office-webapp/i18n/{vi,en}.json` thiếu 17→0.
- `node scripts/check-i18n-parity.mjs` → exit 0; `vi` 100.0% (`missing=0 extra=0`), các locale khác giữ nguyên tình trạng non-strict trước đó.
- Smoke thật trên `:4200` (web dist rebuild, backend `:8090`, Playwright 1440×1000/390×844; log tạm `.tmp/s22-fix2-smoke.log`): `GET /modules/form/i18n/vi.json` 200 (269804 bytes, 5006 key, thiếu 0), `en.json` 200 (267216 bytes, 5006 key, thiếu 0); public form nháp hiển thị “Biểu mẫu chưa được phát hành hoặc hiện không khả dụng.” (không còn raw `FORM_NOT_PUBLISHED`); slug không tồn tại hiển thị “Không tìm thấy biểu mẫu.” (không còn raw `FORM_NOT_FOUND`); bảng Câu trả lời hiển thị badge “Bỏ qua” cho `entity_write_status=SKIPPED` (không còn raw `PLUGIN_FORM_ENTITY_WRITE_STATUS_SKIPPED`), 0 application `console.error`/pageerror (chỉ 2 network log 404 dự kiến của public view nháp/slug không tồn tại).

### 5.4 Ghi chú bàn giao

- Không sửa `V12*.sql`; không đổi contract API; language khác `vi/en` dùng fallback tiếng Anh như nguồn form hiện có.
- QA retest sử dụng web dist đã rebuild (`node scripts/build-web-sme.mjs`), kiểm `/modules/form/i18n/{vi,en}.json` + UI public form lỗi + bảng Câu trả lời; cập nhật cùng TR-S22-001 (1.2).

## 6. QA retest TR-S22-001 1.2 (2026-12-18) — Pass / Verified/Done

**Baseline retest:** branch `feat/sprint-13-plugin-inventory`, HEAD `453e9017` + working tree fix vòng 2 (uncommitted); backend container `openerp-qa-backend-s22` từ image `openerp/openerp-backend:sme-local` (QA harness `:8088`) + PostgreSQL 16/Redis thật; web dist fix vòng 2 (5006 key) phục vụ qua QA nginx tạm `http://localhost:8080`; tenant `qa-s22-demo` seed qua API chính thức. Chi tiết TR-S22-001 1.2 §12.

- **Dictionary được serve (`scripts/qa/s22-retest2-api.mjs`, 61 Pass / 0 Fail / 3 Info):**
  - `B705-dict-vi` / `B705-dict-en`: `GET /modules/form/i18n/vi.json` (200, 269.804 byte, **5006 key**) và `en.json` (200, 267.216 byte, **5006 key**), JSON hợp lệ, **đủ 13/13 key** trước đây thiếu, khớp nguồn `plugins/form/web/src/i18n/*.json` (`missingVsSource: 0`); `PLUGIN_FORM_ENTITY_WRITE_STATUS_SKIPPED` = “Bỏ qua” (vi) / “Skipped” (en).
  - `B705-host-vi` / `B705-host-en`: `/i18n/vi.json` và `/i18n/en.json` (host) cũng 200/5006 key, đủ 13 key.
  - Bằng chứng: [qa-s22-retest2-api.log](../08_testing/evidence/s22-qa-2026-12-18/qa-s22-retest2-api.log).
- **Browser Desktop 1440×1000 + Mobile 390×844 (`scripts/qa/s22-retest2-browser.mjs`, 12 Pass / 0 Fail):**
  - `B705-public-draft-desktop` / `B705-public-draft-mobile`: form nháp `/public/forms/qa-s22-demo/qa-s22-draft-*` hiển thị thông báo tiếng Việt “Biểu mẫu chưa được phát hành hoặc hiện không khả dụng.”, **không còn raw `FORM_NOT_PUBLISHED`**; Mobile overflow=0, 0 app console.error.
  - `B705-public-notfound-desktop`: slug không tồn tại hiển thị “Không tìm thấy biểu mẫu.”, **không còn raw `FORM_NOT_FOUND`**.
  - `B705-form-responses-i18n-desktop`: `/settings/apps/form` → tab Câu trả lời hiển thị 6/6 badge `BỎ QUA` (CSS uppercase của “Bỏ qua”) cho `entity_write_status=SKIPPED`, **không còn raw `PLUGIN_FORM_ENTITY_WRITE_STATUS_*`**, 0 id trùng.
  - `B705-public-submit-desktop` + `B705-public-submit-mobile` + `B705-E2E-desktop/mobile`: public form submit thành công thật Desktop & Mobile (`FORM_PUBLIC_SUBMIT_SUCCESS`, response id `2f077d3c-ea2f-4d16-815b-34c8c9370b1d` / `685dc07e-01fe-4689-99af-069652cedd79`), outbox `form.response.submitted` `DELIVERED`, workflow instance được tạo; overflow=0, 0 app `console.error`.
  - Ảnh: [retest2-bug705-public-draft-desktop.png](../08_testing/evidence/s22-qa-2026-12-18/retest2-bug705-public-draft-desktop.png), [retest2-bug705-public-notfound-desktop.png](../08_testing/evidence/s22-qa-2026-12-18/retest2-bug705-public-notfound-desktop.png), [retest2-bug705-form-responses-desktop.png](../08_testing/evidence/s22-qa-2026-12-18/retest2-bug705-form-responses-desktop.png), [retest2-bug705-public-submit-desktop.png](../08_testing/evidence/s22-qa-2026-12-18/retest2-bug705-public-submit-desktop.png), [retest2-bug705-public-draft-mobile.png](../08_testing/evidence/s22-qa-2026-12-18/retest2-bug705-public-draft-mobile.png), [retest2-bug705-public-submit-mobile.png](../08_testing/evidence/s22-qa-2026-12-18/retest2-bug705-public-submit-mobile.png); log [qa-s22-retest2-browser.log](../08_testing/evidence/s22-qa-2026-12-18/qa-s22-retest2-browser.log).
- **Kết luận:** dictionary serve đủ 13 key, trang lỗi public form và bảng câu trả lời hết raw key i18n trên desktop + mobile; lỗi gốc BUG-705 đã hết — **Verified/Done** (QA chuyển trạng thái; PM quyết định đóng item). Ghi chú phạm vi: vòng này kiểm giá trị dictionary cả `vi`/`en` và UI tiếng Việt; chưa bật switcher sang tiếng Anh trên UI public form (giữ giới hạn như 1.1).

## 7. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-17 | QA tạo bug từ kết quả retest TR-S22-001 1.1 (bước `F07-689-2b` Fail; raw key trên trang lỗi public form + bảng câu trả lời form); trạng thái Open, severity Medium | QA retest 2026-12-17; evidence `../08_testing/evidence/s22-qa-2026-12-17/retest/` |
| 0.3 | 2026-12-18 | Developer fix vòng 2 theo work order PM: đồng bộ 13 key form vào public i18n 14 locale, thêm merge i18n module vào `build-web-sme.mjs`, rebuild web dist; chuyển trạng thái **Resolved** (chờ QA retest TR-S22-001 1.2 xác nhận Verified/Done) | Developer fix vòng 2 — xem mục 5 |
| 0.4 | 2026-12-18 | QA retest trên baseline fix vòng 2 tại TR-S22-001 1.2: dictionary serve `/modules/form/i18n/{vi,en}.json` 5006 key đủ 13 key; UI public form nháp/không tồn tại + badge câu trả lời “Bỏ qua” hết raw key; public submit Desktop+Mobile + E2E outbox/workflow Pass → chuyển trạng thái **Verified/Done** (PM tự quyết định đóng item) | QA retest 2026-12-18; TR-S22-001 1.2 §12; evidence `../08_testing/evidence/s22-qa-2026-12-18/` |
