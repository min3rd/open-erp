# [HANDOFF-S13-FOLLOWUP4E-DEV] Fix cuối `BUG-793` — 3 toggle form-builder (`form-screen-tgl-1/2/3`) thiếu label row, lệch sibling 20px

| Trường | Giá trị |
| :--- | :--- |
| ID / phiên bản / trạng thái | HANDOFF-S13-FOLLOWUP4E-DEV / 0.2 / **Delivered 4E — Dev đã hoàn tất, chờ QA retest 8.9** |
| Ngày / owner / người giao | 2026-12-21 / `sdlc-pm` → `sdlc-developer` |
| Input hiện hành | QA `TR-S13-001` **8.8 §27** (Fail duy nhất `BUG-793`) · [BUG-793](./BUG-793_form_drawer_layout_field_alignment.md) **§6 QA 8.8 Reopened** · [HANDOFF-S13-FOLLOWUP4C-DEV](./00_HANDOFF-S13-FOLLOWUP4C-DEV.md) 0.2 · probe `docs/sprints/sprint_13_plugin_inventory/08_testing/evidence/followup4d-2026-12-21/data/probe-form-builder.json` |
| depends_on / blocks | depends: Dev 4C; blocks: QA retest 8.9 (`BUG-793` Verified) + PM gate `REV-S13-010` + follow-up 5; backend không đổi; web rebuild/redeploy giữ DB/Redis/volume |

## 1. Lỗi còn lại (QA 8.8)

- Matrix D 8.8: **125 Pass / 2 Fail**; 2 fail còn lại đều `form-builder` tại `1440×1000` và `840×700` (mobile 390 NA):
  - `row top control spread 20`: `form-screen-tgl-1` (toggle "Bắt buộc") nằm trong `div.flex.items-end.pb-1.5` cạnh `form-screen-inp-7` (label row) → control top lệch 20px.
  - `form-screen-tgl-2`/`tgl-3` ("Ngắt dòng"/"Ẩn trên mobile") nằm trong `div.flex.flex-col.justify-end.gap-1.5.pb-1 > div.flex.items-center` không có label row → lệch sibling `form-screen-sel-10`/`inp-8` 20px.
- Toggle height đã đúng 32px (`BUG-794` Pass); vấn đề chỉ là field anatomy: toggle phải có label row chuẩn như sibling (DES-UI-S13-004 §6.1/§6.4/§7). `app-sharp-toggle` đã hỗ trợ `[label]` (`showField()` render label row h-4 + control row sm:h-8); có thể dùng trực tiếp `[label]` (bỏ wrapper/span text bên ngoài) hoặc bọc `app-form-field` chuẩn để control top khớp sibling ±1px.

## 2. Việc phải làm

- Sửa `plugins/form/web/src/app/form-screen.component.html` (và `.ts` nếu cần): 3 toggle `form-screen-tgl-1/2/3` có label row chuẩn (label row 16px + control 32px desktop, ≥40px mobile), control top/height khớp sibling ±1px tại `1440×1000`, `840×700`, `390×844`; giữ nguyên ID, `ariaLabel`/`aria-checked`, hành vi `updateItem`, i18n key hiện có, không lặp text label 2 lần; grid/row form-builder vẫn thẳng cột, không overflow.
- Không sửa ngoài `form-screen.component.{html,ts}` (và i18n nếu bắt buộc — hạn chế); không đổi shared components đã Verified 4C; không sửa backend/API/DB/nginx/build token/loader; giữ toàn bộ fix 4C/4B.
- Kiểm chứng: `npm run web:build` EXIT 0 (đủ 10 module), `npm run i18n:check` EXIT 0, static 0 `.spec.ts`/inline/emoji/CSS `#id` mới/raw-key 0; `git diff --check` sạch file sửa. Có thể dùng Playwright/Chromium sẵn có để đo `form-builder` 3 viewport (nếu không có thì ghi rõ).
- Rebuild/redeploy **web** (`docker compose build web && docker compose up -d --no-deps web`) giữ DB/Redis/volume, backend không cần đổi; verify 4 container healthy, `/healthz` 200, served `/index.html` md5/token mới, 10/10 module main served==local, cache headers BUG-789 intact.
- Cập nhật `BUG-793` → `Fixed — chờ QA retest` (ghi §6/§7 fix 3 toggle + số đo; không claim Verified; `BUG-792`/others đã Verified giữ nguyên); điền §5 delivery vào file này; cập nhật `TASK-792` thêm dòng 4E. Không sửa TR/TP/evidence/rules/guides/reading guide/logs/REV; không commit/push; không in token/credential. Báo PM ngắn gọn: file sửa, số đo 3 viewport, build/deploy/served md5/token mới.

## 5. Delivery 4E — Dev bàn giao (2026-12-21)

### 5.1. File đã sửa

- `plugins/form/web/src/app/form-screen.component.html`: 3 toggle `form-screen-tgl-1/2/3` chuyển sang `app-sharp-toggle` có `[label]` chuẩn (label row 16px + control 32px desktop / ≥40px mobile theo shared component), bỏ wrapper `div.flex.items-end.pb-1.5`, `div.flex.flex-col.justify-end.gap-1.5.pb-1 > div.flex.items-center` và `span` text lặp ngoài; giữ nguyên ID, `ariaLabel`, `role="switch"`, `aria-checked`, `(checkedChange)="updateItem(...)"` và i18n key. Không sửa `.ts`, i18n, shared component, backend/API/DB/nginx/build token/loader; giữ toàn bộ fix 4C/4B.
- `docs/sprints/sprint_13_plugin_inventory/07_items/BUG-793_form_drawer_layout_field_alignment.md`: §8 Dev 4E + trạng thái `Fixed — chờ QA retest`.
- `docs/sprints/sprint_13_plugin_inventory/07_items/TASK-792_dev_followup4_shared_ui_form_copy.md`: dòng 4E.
- `docs/sprints/sprint_13_plugin_inventory/07_items/00_HANDOFF-S13-FOLLOWUP4E-DEV.md`: §5 delivery (file này). Không sửa TR/TP/evidence/rules/guides/reading guide/logs/REV.

### 5.2. Kiểm chứng & số đo

- `npm run web:build` → **EXIT 0** (đủ 10 module bundle, token local `01ebdfcafc309a9e`).
- `npm run i18n:check` → **EXIT 0**.
- Static: `plugins/form` 0 `.spec.ts`, 0 inline template, 0 emoji, 0 CSS `#id` mới; 3 key `PLUGIN_FORM_REQUIRED`/`PLUGIN_FORM_ROW_BREAK`/`PLUGIN_FORM_HIDE_ON_MOBILE` có đủ 13 locale; `git diff --check` file sửa sạch.
- Playwright headless (QA lib `.tmp/s13-followup4d-qa/lib.mjs`, script dev `.tmp/s13-followup4e-dev/`, không sửa script QA, không ghi dữ liệu nghiệp vụ):
  - **1440×1000:** `tgl-1` y=717.7 h=32 vs `inp-7` y=717.7 h=32 → topDelta **0**, heightDelta **0**; `tgl-2` y=1017 h=32 vs `sel-10` y=1017 h=32 → topDelta **0**, heightDelta **0**; `tgl-3` label y=1077 h=16, control y=1097 h=32; mỗi toggle 1 label row 16px, aria/role khớp; `overflowPx=0`; 0 console.error/pageError/badResponse.
  - **840×700:** `tgl-1` y=2209.5 h=32 vs `inp-7` y=2209.5 h=32 → topDelta **0**, heightDelta **0**; `tgl-2` y=2508.8 h=32 vs `sel-10` y=2508.8 h=32 → topDelta **0**, heightDelta **0**; `tgl-3` label y=2568.8 h=16, control y=2588.8 h=32; `overflowPx=0`; 0 console.error/pageError/badResponse.
  - **390×844:** `form-builder` NA (desktop-only, giữ phân loại QA 8.8 §7); 3 toggle không render; `overflowPx=0`; 0 console.error/pageError/badResponse.
  - **Behavior:** click từng toggle đổi `aria-checked` rồi khôi phục (`tgl-1` true→false→true; `tgl-2`/`tgl-3` false→true→false); không save → 0 write API.

### 5.3. Rebuild / redeploy web only & verify served

- `docker compose build web && docker compose up -d --no-deps web` → **EXIT 0**; giữ nguyên DB/Postgres/Redis/volume/backend (không `down -v`, không migrate/reset).
- 4 container healthy: `openerp-web`, `openerp-backend`, `openerp-postgres-primary`, `openerp-redis`; `GET /healthz` = **200**; `GET :8088/q/health/ready` = **200**.
- Served `/index.html`: md5 **`d901572470c90ed68f10cf0c4e6d9f5e`**, token **`eb0ffb0ef2dfea89`** — **trùng 4C** vì 10 module `styles.css` không đổi (token = hash 10 module styles); form `main.js` mới md5 served==local **`c298523c5394aded2594461ae96c7013`** (4C cũ `da0d3d7184d1eb48b32b9f8b55ee2950`).
- 10/10 module `main.js` served==local dist; cache headers BUG-789 intact (`/index.html`, `/modules/**` main/styles/i18n, versioned `?v=` → `no-cache`; ETag/Last-Modified hiện diện).
- Lưu ý: local dist index md5 `285c457dd2664f38005435b4f26b618c` / token `01ebdfcafc309a9e` khác served do container build Tailwind scan khác local đã ghi ở các baseline trước; QA dùng served.

### 5.4. Việc tiếp theo cho QA / PM

- QA retest 8.9: chỉ cần retest `form-builder` 1440×1000 + 840×700 (`tgl-1` vs `inp-7`, `tgl-2` vs `sel-10`, `tgl-3` anatomy, ID/aria/behavior); 390×844 giữ NA; xác nhận `BUG-793` trên TR canonical 8.9 (dev không tự Verified). Không có yêu cầu cập nhật Architect/BA.
