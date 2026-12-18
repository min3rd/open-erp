# [BUG-689] Trang public form trắng trang và ném TypeError `t.includes is not a function` khi mở `/public/forms/:tenant/:slug`

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-689 / Bug / Sprint 22 — `sprint_22_modular_monolith` |
| Severity / trạng thái | **High** / **Verified/Done (QA retest Pass tại TR-S22-001 1.1, 2026-12-17)** — QA retest Pass phần lỗi gốc; caveat theo dõi ở bug mới liên quan |
| Reporter / owner đề xuất | `sdlc-qa` (TR-S22-001 1.0) / `sdlc-developer` — Core Web (`src/frontend/web/src/app/features/public-form/public-form-page.component.*`) |
| AC / dependency | AC-S22-05, AC-S22-06 — [CONF-S22-001](../04_confirmation/01_CONF-S22-001_sprint_22_scope_and_ac.md); [TR-S22-001](../08_testing/02_TR-S22-001_modular_monolith_acceptance.md); [TASK-697](TASK-697_W10_monolith_tests_arch_static_qa_handoff.md) |
| Component / write scope đề xuất | Core Web — Public form page + shared i18n/TranslatePipe — QA chỉ đọc, không sửa code |
| Baseline | Branch `feat/sprint-13-plugin-inventory`, HEAD `453e9017` + working tree Sprint 13 + Sprint 22 W1–W10 (uncommitted; QA không commit/push) |
| Môi trường | Windows 10, JDK 21 / Quarkus `quarkus-run.jar` `:8090`, PostgreSQL 16 `openerp-postgres-primary` DB `openerp_qa_s22`, Redis `openerp-redis`, web dist `src/frontend/web/dist/web/browser` qua nginx `:4200`, Playwright Chromium Desktop `1440x1000` / Mobile `390x844` |

## 1. Hiện tượng và bằng chứng

Mở `/public/forms/qa-s22-demo/qa-s22-form` (Desktop và Mobile): trang chỉ render khung lỗi rỗng, `document.body.innerText` rỗng; console có `ERROR TypeError: t.includes is not a function` tại `TranslatePipe.transform` → `I18nService.t`. Không có request `GET /api/v1/form/public/forms/...`; `op-form-fill` đã được define nhưng không được mount (`#public-form-fill` không tồn tại). Lỗi xảy ra cả với slug không tồn tại (`/public/forms/qa-s22-demo/nonexistent`), trong khi tenant slug sai (`/public/forms/bad/bad`) lại render bình thường “Không tìm thấy doanh nghiệp.”.

Bằng chứng: [bug-689-public-form-page-blank.log](../08_testing/evidence/s22-qa-2026-12-17/bug-689-public-form-page-blank.log) · [f07-public-form-blocked-desktop.png](../08_testing/evidence/s22-qa-2026-12-17/f07-public-form-blocked-desktop.png) · [f07-public-form-blocked-mobile.png](../08_testing/evidence/s22-qa-2026-12-17/f07-public-form-blocked-mobile.png).

## 2. Các bước tái hiện

1. Chạy backend `:8090` + web dist same-origin `:4200`; mở trang công khai `/public/forms/qa-s22-demo/qa-s22-form` (không cần đăng nhập) bằng Chromium.
2. Quan sát bằng chứng network/console/DOM: `POST /api/v1/public/session/form` 200, `/modules/form/styles.css` + `/modules/form/main.js` 200, nhưng không có `GET /api/v1/form/public/forms/qa-s22-form`; DOM có `<div id="public-form-error" role="alert"></div>` rỗng, không có `#public-form-fill`/`op-form-fill`.
3. Đọc console: `ERROR TypeError: t.includes is not a function at n.t (chunk-Bd4Gh6Ex.js) → n.transform`; thử lại với slug `nonexistent` cho cùng kết quả; với `/public/forms/bad/bad` hiển thị thông báo lỗi i18n bình thường.
4. Đối chiếu mã nguồn (chỉ đọc, không sửa): `PublicFormPageComponent.ngOnInit` gọi `this.host().nativeElement.appendChild(...)` khi `loading()` vẫn `true`; `#host` nằm trong nhánh `@else` của template nên `viewChild.required('host')` ném lỗi Angular có `code` dạng số; `errorCodeFrom()` trả `code` số này vào `errorCode()`, rồi `{{ error | translate }}` truyền số vào `I18nService.t` gây `t.includes is not a function`.

## 3. Expected / Actual

- **Expected:** Trang public form render được form công khai (hoặc ít nhất hiển thị lỗi i18n rõ ràng nếu form chưa publish/unavailable) trên Desktop + Mobile, không `console.error`; gọi `GET /api/v1/form/public/forms/{slug}` với Bearer public session; mount `op-form-fill`/`#public-form-fill` khi thành công. Khi form chưa publish (BUG-690), phải hiện thông báo lỗi i18n thay vì trắng trang.
- **Actual:** Trang trắng; `#public-form-error` rỗng; `TypeError: t.includes is not a function`; `op-form-fill` không được mount; public form flow bị chặn hoàn toàn dù form đã publish hay chưa.

## 4. Hệ quả và hướng xử lý đề xuất

- **Hệ quả:** Chặn F-07 (public form end-to-end) Desktop + Mobile, chặn AC-S22-05/06; cũng là đường vào của F-08 nếu form public submit được dùng. Lỗi độc lập với BUG-690: sửa publish vẫn còn trang trắng.
- **Đề xuất:** Sửa `PublicFormPageComponent` (và/hoặc `errorCodeFrom`) để không đọc required `viewChild` khi `#host` chưa được render (ví dụ render `#host` luôn tồn tại hoặc dùng `viewChild` không required + kiểm tra null sau khi set `loading(false)`, hoặc tách bước mount sang `afterNextRender`/effect), và đảm bảo `errorCode` luôn là chuỗi i18n code trước khi truyền `TranslatePipe`. QA không sửa code.
- **QA/PM gate:** QA không tự sửa code/không tự đóng bug; chuyển PM giao owner, sau khi fix phải retest trên đúng baseline và cập nhật cùng TR-S22-001 (giữ lịch sử Fail cũ).

## 5. Fix

> Trạng thái fix: **In Review** — Developer đã triển khai và kiểm chứng cục bộ; chờ QA retest và cập nhật TR-S22-001. Bug chưa được đóng/Verified.

### 5.1 Nguyên nhân gốc

`PublicFormPageComponent` dùng `viewChild.required('host')` và gọi `this.host().nativeElement.appendChild(...)` trong `ngOnInit` khi `loading()` còn `true`; `#host` lại nằm trong nhánh `@else` của template nên Angular ném lỗi có `code` dạng số trong khi `#public-form-fill`/`op-form-fill` chưa từng được mount. `errorCodeFrom()` đưa `code` số này vào `errorCode()`, rồi `TranslatePipe`/`I18nService.t` gọi `t.includes(...)` trên số → `TypeError: t.includes is not a function`, trang trắng.

### 5.2 Thay đổi đã thực hiện

- `src/frontend/web/src/app/features/public-form/public-form-page.component.html`: luôn render `<div id="public-form-fill" #host class="w-full" [hidden]="loading() || errorCode() !== null"></div>` ngoài các nhánh điều kiện loading/error để host luôn tồn tại khi mount.
- `src/frontend/web/src/app/features/public-form/public-form-page.component.ts`: `viewChild` không còn required, có fallback `document.querySelector('#public-form-fill')`; nếu vẫn thiếu host thì ném lỗi code chuỗi `MODULE_HOST_UNAVAILABLE`; `errorCodeFrom()` chỉ chấp nhận chuỗi code không rỗng (bỏ qua `code` số của Angular).
- `plugins/form/web/src/i18n/{ar,de,en,es,fr,id,ja,ko,pt-BR,ru,th,vi,zh-CN}.json`: bổ sung `FORM_NOT_FOUND`, `FORM_NOT_PUBLISHED` (vi/en dịch nghiệp vụ, các locale khác dùng chuỗi tiếng Anh) để `op-form-fill` hiển thị lỗi i18n thay vì raw key.

### 5.3 Kiểm chứng

- Build frontend: `npm --prefix src/frontend/web run build -- --configuration production` → exit 0 (chỉ còn cảnh báo budget bundle sẵn có 886.02 kB > 800 kB); `node scripts/build-web-sme.mjs` → exit 0 (10 module bundle + dist web, 270.1s).
- `node scripts/check-i18n-parity.mjs` → exit 0; các key form mới hiện diện đủ 14 locale (kiểm tra riêng file JSON).
- Static scan file frontend đã sửa: không `console.error`, không native `fetch(`, không emoji, không tạo `.spec.ts`.
- Chưa chạy Playwright smoke trong môi trường fix; QA retest giao diện trên baseline mới theo TR-S22-001.
- Liên kết backend: `S22BugFixIntegrationTest.formPublishPersists` PASS (publish form lưu DB, public session + `GET /api/v1/form/public/forms/{slug}` trả 200) — đủ điều kiện QA retest luồng public form end-to-end.

### 5.4 Ghi chú bàn giao

- Khi form chưa publish, trang public hiển thị thông báo lỗi i18n qua `FORM_NOT_PUBLISHED` thay vì trắng trang; khi publish thành công sẽ mount `#public-form-fill`/`op-form-fill`.
- Cần QA retest Desktop + Mobile `390x844`, xác nhận không còn `TypeError`, có request `GET /api/v1/form/public/forms/{slug}` và `console.error` = 0.

## 6. QA retest TR-S22-001 1.1 (2026-12-17) — Pass / Verified/Done

**Baseline retest:** branch `feat/sprint-13-plugin-inventory`, HEAD `453e9017` + working tree fix round (uncommitted), QA backend jar `:8090` + PostgreSQL `openerp_qa_s22` + Redis + web dist same-origin `:4200`; tenant `qa-s22-demo` seed qua API chính thức (`scripts/qa/s22-api-seed.mjs` 53 Pass/0 Fail/7 Info). Kết quả tổng: API 54 Pass/2 Fail (2 Fail do BUG-704), Browser 30 Pass/1 Fail (1 Fail do BUG-705). Chi tiết TR-S22-001 1.1.

- **API/DB:** B690-1…B690-14 Pass (form PUBLISHED trong list/GET/DB; public session `PUBLIC_SESSION_ISSUED` scope form/slug TTL 900; `GET /api/v1/form/public/forms/qa-s22-form` 200 `FORM_PUBLIC_VIEW_SUCCESS`; scope mismatch 403 `PUBLIC_SURFACE_SCOPE_FORBIDDEN`; draft-only form public view 404 `FORM_NOT_PUBLISHED`) — [qa-retest-api.log](../08_testing/evidence/s22-qa-2026-12-17/retest/qa-retest-api.log).
- **Browser Desktop 1440×1000:** `F07-689-1` Pass — trang `/public/forms/qa-s22-demo/qa-s22-form` mount `#public-form-fill`/`op-form-fill`, gọi `GET /api/v1/form/public/forms/qa-s22-form` 200, điền `#input-full_name` + `#form-fill-btn-4` submit thành công (`POST /api/v1/form/public/forms/qa-s22-form/submit` 200, response id ghi nhận trên UI), 0 `console.error`. Ảnh: [retest-f07-public-form-desktop.png](../08_testing/evidence/s22-qa-2026-12-17/retest/retest-f07-public-form-desktop.png), [retest-f07-public-form-success-desktop.png](../08_testing/evidence/s22-qa-2026-12-17/retest/retest-f07-public-form-success-desktop.png).
- **Browser Mobile 390×844:** `F07-689-3` Pass — render + fill + submit thành công, `overflow=0`, 0 `console.error`. Ảnh: [retest-f07-public-form-mobile.png](../08_testing/evidence/s22-qa-2026-12-17/retest/retest-f07-public-form-mobile.png), [retest-f07-public-form-success-mobile.png](../08_testing/evidence/s22-qa-2026-12-17/retest/retest-f07-public-form-success-mobile.png).
- **Negative:** `F07-689-2` Pass — trang form nháp và slug không tồn tại mount `op-form-fill` không trắng trang, không `TypeError`, không crash; gọi public view nhận 404. **Caveat:** tiêu đề lỗi hiển thị raw key `FORM_NOT_PUBLISHED`/`FORM_NOT_FOUND` thay vì chuỗi i18n — bước `F07-689-2b` Fail và được tách thành bug mới [BUG-705](BUG-705_form_i18n_served_dictionary_missing_keys.md) (dictionary serve thiếu key). Ảnh: [retest-f07-public-form-unpublished-error-desktop.png](../08_testing/evidence/s22-qa-2026-12-17/retest/retest-f07-public-form-unpublished-error-desktop.png), [retest-f07-public-form-notfound-error-desktop.png](../08_testing/evidence/s22-qa-2026-12-17/retest/retest-f07-public-form-notfound-error-desktop.png).
- **Kết luận:** lỗi gốc BUG-689 (trắng trang/TypeError/không mount form) đã hết, luồng public form chạy end-to-end Desktop + Mobile — **Verified/Done**. Phần hiển thị lỗi i18n khi form chưa publish/không tồn tại còn raw key, theo dõi tại BUG-705.

## 7. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-17 | QA tạo bug từ kết quả chạy thật TR-S22-001 1.0; trạng thái Open | QA run 2026-12-17; evidence `../08_testing/evidence/s22-qa-2026-12-17/` |
| 0.2 | 2026-12-17 | Developer fix theo work order PM; thêm mục 5 Fix, chuyển trạng thái **In Review** (chờ QA retest) | Developer fix Sprint 22 — xem mục 5 |
| 0.3 | 2026-12-17 | QA retest trên baseline fix (TR-S22-001 1.1): Pass phần lỗi gốc — chuyển trạng thái **Verified/Done** (PM tự quyết đóng item) | QA retest 2026-12-17; TR-S22-001 1.1; evidence `../08_testing/evidence/s22-qa-2026-12-17/retest/` |
