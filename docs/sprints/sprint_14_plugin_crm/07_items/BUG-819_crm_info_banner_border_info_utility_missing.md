# [BUG-819] Utility `border-info/40` trong banner thông tin Lead/Quotation không được sinh (thiếu token `--color-info`) — viền banner dùng màu mặc định

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-819 / Bug UI token/CSS (Low) / Sprint 14 (2026-12-22) |
| Severity / trạng thái | **Low** / **Verified** (QA retest 2026-12-23 — `TR-S14-001` 1.1) (owner `sdlc-developer`, đích backlog; QA phát hiện khi đối chiếu class dùng trong template CRM với CSS serve; chỉ ảnh hưởng màu viền banner thông tin) |
| Reporter / owner-agent / reviewer | `sdlc-qa` / `sdlc-developer` / QA |
| Cập nhật / baseline / môi trường | 2026-12-22 / branch `docs/sprint-14-crm-monolith-rework`, HEAD `9bf01cbb6ab0f1c474667f99cd3f981122a8c735` + working tree (96 file) / bundle serve `openerp-web` :8080 (image rebuild), tenant `qa-s14-crm` |
| Input / dependency / write scope | `CONF-S14-001` 3.0 (Design Token Enums / theme), `DES-UI-S14-001` §6 (UI tokens), `TR-S14-001` 1.0 §CSS coverage; write scope gợi ý: `src/frontend/web/src/styles.css` (`@theme inline`) hoặc `plugins/crm/web/src/app/components/crm-{lead,quotation}-drawer.component.html` |

## 1. Hiện tượng và hệ quả

Hai banner thông tin trong drawer CRM dùng class `border-info/40` (`crm-lead-drawer.component.html:52`, `crm-quotation-drawer.component.html:48`), nhưng `@theme inline` trong `src/frontend/web/src/styles.css` chỉ khai báo `--color-surface`, `--color-ink`, `--color-muted`, `--color-default`, `--color-accent`, `--color-danger`, `--color-warning`, `--color-success`, `--color-topbar*`, `--color-sidebar*` — **không có `--color-info`**. Vì vậy Tailwind không sinh selector `.border-info\/40` (0 lần xuất hiện trong cả CSS serve lẫn CSS build host); viền banner rơi về màu mặc định thay vì màu info như thiết kế.

Ghi chú liên quan (ngoài CRM, không tạo bug riêng): một số component shared dùng `text-primary`/`bg-primary/5`/`py-0.2` cũng không sinh selector — QA ghi nhận là quan sát, không ảnh hưởng luồng CRM đã kiểm.

## 2. Tái hiện

1. Đối chiếu class dùng trong template CRM/shared với CSS serve: `node .tmp/qa-s14/css-coverage.mjs` (đọc `.tmp/qa-s14/served-crm-styles.css`).
2. Kết quả: 507 class quét, 13 class không có selector; 9 class là custom/component-scoped hợp lệ (`crm-context-bar`, `crm-nav-scroll`, `skeleton`, `top-progress-*`, `filter-strip-*`…); còn lại `border-info/40` (CRM), `bg-primary/5`, `text-primary`, `py-0.2` (shared).
3. `grep 'border-info' served-crm-styles.css` → 0; `grep -- '--color-info' src/frontend/web/src/styles.css` → 0.

## 3. Actual và expected

- **Actual:** `border-info/40` không có trong CSS serve/local; banner thông tin (lead/quotation drawer) không có viền màu info.
- **Expected:** token `info` được khai báo trong theme (hoặc dùng token hiện có như `border-accent/40`/`border-default`) để utility được sinh và banner hiển thị đúng màu thiết kế.
- **Evidence:** `.tmp/qa-s14/css-coverage.mjs` output, `.tmp/qa-s14/static-check-results-v2.json` (`host-vs-image.crm-styles` — `imageOnlySelectors: 0`), ảnh `evidence/qa-2026-12-22/f04-lead-drawer-referrer-fallback.png`, `f12-quotation-drawer-pending-approval.png`.

## 4. Sửa và re-test

| Lần / baseline / môi trường / lệnh-bước | Actual / expected | Kết quả | Evidence / QA / ngày |
| :--- | :--- | :--- | :--- |
| Lần 1 / HEAD `9bf01cbb` + working tree / bundle serve QA local / `css-coverage.mjs` | `border-info/40` không sinh selector / selector tồn tại, banner đúng màu | **Fail** | `css-coverage.mjs` output / `sdlc-qa` / 2026-12-22 |
| Fix vòng 1 / HEAD `9bf01cbb` + working tree (2026-12-22) / `ng build crm-plugin` + `build-web-sme` + kiểm CSS dist `modules/crm/styles.css` | Đổi `border-info/40` → `border-accent/40` (token hiện có) tại `crm-lead-drawer.component.html` (banner converted) và `crm-quotation-drawer.component.html`; CSS dist có selector `.border-accent\/40`, 0 lần `border-info` | **Fixed — chờ QA retest** (selector được sinh trong CSS local/dist; build exit 0) | `.tmp/dev-814/crm-plugin-build2.log`, `src/frontend/web/dist/modules/crm/styles.css` / `sdlc-developer` / 2026-12-22 |
| QA retest 2026-12-23 (`TR-S14-001` 1.1) / HEAD `9bf01cbb` + working tree + `TASK-814`/`TASK-815`; image backend `c353167ad755`, web `5a25aaa82588`; token `3a3e73eae15a5e18`; tenant `qa-s14-crm`; `static-check-v2.mjs`; `browser-flows.mjs` F3 | CSS serve có selector `border-accent\/40`; 0 selector `border-info`; banner thông tin báo giá dùng `border-accent/40` và computed border được render (`F3.quotation.immutable-banner-accent`, borderColor oklab/0.4, borderWidth) / kỳ vọng selector `border-accent/40` có trong CSS serve, banner viền đúng, 0 `border-info` | **Verified** | `static-check-results-v2.json` `css.crm.border-accent-40`/`css.crm.no-border-info`, `results-browser-flows.json` F3 / `sdlc-qa` / 2026-12-23 |

## 5. Bàn giao

- Chuyển `sdlc-developer` (Low — backlog/PM điều phối): bổ sung token `info` hoặc đổi class banner sang token hiện có; kiểm tra các class shared nêu trên khi làm token layer.
- **Fix vòng 1 (2026-12-22) — `sdlc-developer`:** đổi class banner thông tin Lead/Quotation sang `border-accent/40` (token `--color-accent` hiện có trong theme, không thêm token mới, không sửa theme/shared); đã kiểm selector `.border-accent\/40` có trong CSS build/dist CRM. QA retest bằng `css-coverage.mjs` + ảnh drawer mới; không chặn DoD (Low).
- QA re-test bằng `css-coverage.mjs` + ảnh drawer mới khi có bản sửa; không chặn DoD (Low).
