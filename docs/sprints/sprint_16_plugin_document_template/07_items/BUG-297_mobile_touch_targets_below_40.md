# BUG-297: Nhiều nút/tab Mobile vẫn nhỏ hơn 40×40px

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-297` |
| **Sprint** | Sprint 16 — `document-template` |
| **Loại** | UI / Mobile accessibility (touch target) |
| **Mức độ** | `Medium` — nhiều control điều hướng/tiện ích dưới 40px; vẫn bấm được nhưng sai chuẩn AC |
| **Trạng thái** | `Done (QA)` — QA retest TR-S16-001 4.3 (2026-12-06): 4/7 checkbox đo live 40×40 tại 390×844; 3 checkbox Studio/Source không render ở mobile read-only (static 40×40 + desktop 16×16); 19 trạng thái 0 phần tử <40×40, overflow 390 |
| **Owner** | Developer Agent |
| **Phát hiện** | QA retest TR-S16-001 4.0 (viewport 390×844) |
| **Bằng chứng** | `08_testing/evidence/flow-15-mobile-registry.png`, `flow-16-mobile-outputs.png`, `flow-16b-mobile-settings.png`; số đo DOM bên dưới |
| **Liên quan** | `BUG-291` (nút refresh đã đạt 40×40), `TASK-551` §4.5 |

## 1. Hiện tượng

Đo `getBoundingClientRect()` tại 390×844 (`document.documentElement.scrollWidth = window.innerWidth = 390`, overflow đạt), các control sau vẫn `< 40` theo một chiều:

| Màn | ID | Kích thước |
| :--- | :--- | :--- |
| Kho mẫu | `doctpl-templates-btn-new` | 38×40 |
| Kho mẫu | `doctpl-templates-btn-columns` | 34×40 |
| Lịch sử xuất | `doctpl-outputs-btn-columns` | 30×40 |
| Cài đặt | `doctpl-settings-tab-brands` | 28×40 |
| Cài đặt | `doctpl-settings-tab-params` | 28×40 |
| Cài đặt | `doctpl-settings-mail-btn-columns` | 30×40 |

Tab Cài đặt (brands/params) chỉ rộng 28px — thấp hơn đáng kể so với ngưỡng 40px; các nút toolbar thiếu 2–10px.

## 2. Bước tái hiện

1. Set viewport 390×844, mở lần lượt `/templates`, `/outputs`, `/settings`.
2. Chạy:
   ```js
   [...document.querySelectorAll('#doctpl-app-root button,#doctpl-app-root input,#doctpl-app-root select')]
     .filter(e => e.offsetParent !== null)
     .map(e => { const r = e.getBoundingClientRect(); return { id: e.id, w: r.width, h: r.height }; })
     .filter(x => x.w < 40 || x.h < 40);
   ```
3. Quan sát danh sách trên.

## 3. Kỳ vọng / Thực tế

| Kỳ vọng | Thực tế |
| :--- | :--- |
| Mọi nút/tab/icon action `>= 40×40px` | 6 control có chiều rộng 28–38px |

## 4. Ảnh hưởng

- Vi phạm AC Mobile touch target `>= 40px`; tab Cài đặt khó chạm chính xác.
- Không tràn ngang: `scrollWidth = 390` đạt.

## 5. Hướng sửa

- Thêm `min-w-10`/`min-h-10` (hoặc padding ngang) cho tab Cài đặt, nút Cột hiển thị, Mẫu mới ở breakpoint `< sm`.
- Giữ nhãn icon-only + `aria-label` i18n; không tăng chiều cao quá 40px.
- Bổ sung assertion QA đo toàn bộ phần tử tương tác trên 390×844.

## 6. Kiểm chứng sau sửa

- 0 phần tử tương tác plugin `< 40×40` trên 390×844 ở mọi tab; `scrollWidth == innerWidth == 390`.
- QA retest cập nhật TR-S16-001 4.x và đóng bug khi Pass.

## 7. Bàn giao triển khai (Developer 2026-12-06)

- `doctpl-templates-btn-new`, `doctpl-templates-btn-columns`: thêm `min-w-10 justify-center` (đã có `min-h-10`).
- `doctpl-settings-tab-*` (email/sod/brands/params): thêm `min-w-10 justify-center` cạnh `min-h-10`.
- `doctpl-outputs-btn-columns`, `doctpl-settings-mail-btn-columns` (shared `app-table-columns`): thêm `min-w-10 justify-center` cho trigger (additive, tương thích consumer; desktop vẫn giữ `sm:min-h-0`).
- Không tăng chiều cao quá 40px; nhãn vẫn ẩn ở mobile với icon + `aria-label`.
- Kiểm chứng static: các class đã áp dụng; chưa chạy browser live (QA đo lại `getBoundingClientRect()` tại 390×844).

## 8. Retest 4.1 — số đo còn lại (390×844)

6 control nêu ở §1 đã đạt 40×40. Quét toàn bộ `#doctpl-app-root button,input,select` visible còn:

| Màn | ID | Kích thước |
| :--- | :--- | :--- |
| Hàng loạt | `doctpl-batch-btn-new` | 30×40 |
| Studio | `doctpl-studio-btn-new-version` | 34×40 |
| Studio | `doctpl-studio-btn-validate` | 34×40 |
| Studio | `doctpl-studio-btn-save` | 34×40 |
| Studio | `doctpl-studio-tab-design` | 32×40 |
| Studio | `doctpl-studio-tab-email` | 32×40 |
| Studio | `doctpl-studio-tab-params` | 32×40 |

Bằng chứng: `08_testing/evidence/bug-297-mobile-batch-v41.png`, `bug-297-mobile-studio-v41.png`, `bug-297-mobile-templates-v41.png`. `scrollWidth = innerWidth = 390`; 0 `console.error`/page error.

## 9. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | QA retest 4.0 đo 6 control <40px; tạo bug `Medium` | QA/QC |
| 0.2 | 2026-12-06 | Developer thêm `min-w-10 justify-center` cho 6 control + shared trigger; `Fixed (dev)` chờ QA retest | Developer |
| 0.3 | 2026-12-06 | QA retest 4.1 (390×844): 6 control cũ đạt 40×40; overflow 390=390; còn `doctpl-batch-btn-new` 30×40 và 6 control Studio (new-version/validate/save 34×40; tab design/email/params 32×40). Giữ `Open` (Medium), cần bổ sung `min-w-10` cho các control này | QA/QC |
| 0.4 | 2026-12-06 | Developer vòng sửa 3 thêm `min-w-10 justify-center` cho 7 control tàn dư; rà toàn bộ control icon/ngắn trong Studio/Batch (các nút còn lại có nhãn chữ hoặc đã đạt `min-h-10 min-w-10`); build/audit PASS, chưa browser live → `Fixed (dev)` | Developer |
| 0.5 | 2026-12-06 | QA retest 4.2 (390×844): 7 control vòng 3 đạt ≥40; còn `doctpl-settings-sod-mask` 16×16; overflow 390=390; 0 console.error → giữ `Open` (Medium) | QA/QC |
| 0.6 | 2026-12-06 | Developer vòng sửa 5: rà toàn plugin, áp `h-10 w-10 shrink-0 sm:h-4 sm:w-4` cho 7 checkbox `h-4 w-4` (Settings SoD/TLS, Batch duplex, Studio show-header/bold, Columns toggle, Source required); mobile ≥40×40, desktop giữ 16×16; build/audit/i18n/validate/server test/check-docs PASS; chưa browser live → `Fixed (dev)` chờ QA retest | Developer |
| 0.7 | 2026-12-06 | QA retest 4.3 (image `a93f8af1`, container `ad702fbf`): 4/7 checkbox live 40×40; 3 checkbox Studio/Source không render ở mobile read-only → static class + probe 40×40, desktop 16×16; 19 trạng thái 0 phần tử <40×40, `scrollWidth=390`, 0 console.error → `Done (QA)` | QA/QC |

## 10. Bàn giao triển khai vòng 3 (Developer, 2026-12-06)

| Màn | ID | Class thêm vào (giữ `min-h-10`/`h-10`, không tăng height) |
| :--- | :--- | :--- |
| Hàng loạt | `doctpl-batch-btn-new` | `min-w-10 justify-center` (cạnh `inline-flex min-h-10 items-center gap-1`) |
| Studio | `doctpl-studio-btn-new-version` | `min-w-10 justify-center` (cạnh `inline-flex h-10 items-center gap-1.5`) |
| Studio | `doctpl-studio-btn-validate` | `min-w-10 justify-center` |
| Studio | `doctpl-studio-btn-save` | `min-w-10 justify-center` |
| Studio | `doctpl-studio-tab-design` | `min-w-10 justify-center` (cạnh `inline-flex min-h-10 shrink-0 items-center gap-1.5`) |
| Studio | `doctpl-studio-tab-email` | `min-w-10 justify-center` |
| Studio | `doctpl-studio-tab-params` | `min-w-10 justify-center` |
| Studio | `doctpl-studio-tab-sources` | dùng chung class tab nên cũng đạt `min-w-10` (giữ badge số nguồn) |

- `doctpl-studio-btn-submit`, `-btn-fit`, `-btn-delete-element`, `-btn-validate-all`, `-email-btn-*`, `-source-tab-*` đã có nhãn chữ (rộng > 40px) hoặc đã có `min-w-10`; `-btn-copy-block-*`/`-btn-copy-tag-*` đã có `min-h-10 min-w-10`. Nút `md:flex` (toggle panel) không hiển thị ở 390px.
- Kiểm chứng static: UI build PASS, UI audit PASS; **chưa chạy browser live** — QA cần đo lại `getBoundingClientRect()` toàn bộ `#doctpl-app-root button,input,select` visible tại 390×844 và xác nhận `scrollWidth == innerWidth == 390`.

## 11. Retest 4.2 — kết quả đo (390×844)

Baseline: TR-S16-001 4.2, image `7c351e40`, container `743ba084`, UI `main 745.02 kB`. Quét `#doctpl-app-root button,input,select,[role="tab"]` visible (`offsetParent !== null`):

| Màn | Control visible | Phần tử <40×40 |
| :--- | ---: | --- |
| Kho mẫu | 32 | 0 |
| Lịch sử xuất | 35 | 0 |
| Nhật ký email | 23 | 0 |
| Hàng loạt | 28 | 0 (`doctpl-batch-btn-new` đã 40×40) |
| Settings mail / sod / brands / params | 19 / 13 / 17 / 17 | 0 / **1** / 0 / 0 |
| Studio design / sources / email / params | 10 / 14 / 10 / 10 | 0 / 0 / 0 / 0 |
| Verify | 1 | 0 |
| Drawer Lỗi lô | — | 0 |

Tàn dư duy nhất: `doctpl-settings-sod-mask` (`<input type="checkbox" class="h-4 w-4">`, nhãn "Che dữ liệu khi xác thực công khai") đo **16×16**. Toàn bộ màn `scrollWidth = innerWidth = 390`; 0 `console.error`, 0 page error.

Bằng chứng: `08_testing/evidence/bug-297-mobile-templates-v42.png`, `-outputs-v42.png`, `-emails-v42.png`, `-batch-v42.png`, `-settings-v42.png`, `-settings-sod-v42.png`, `-studio-design-v42.png`, `-studio-sources-v42.png`, `-studio-email-v42.png`, `-studio-params-v42.png`, `-verify-v42.png`.

**Kết luận:** chưa đạt đủ AC touch target; giữ `Open` (`Medium`). Đề xuất sửa: thêm `h-10 w-10` (hoặc `min-h-10 min-w-10`) cho checkbox, giữ label `min-h-10` và i18n.

## 12. Bàn giao triển khai vòng 5 (Developer, 2026-12-06)

Nguyên nhân gốc: CSS mobile của plugin cố ý loại `input[type='checkbox']` khỏi rule `min-height: 40px` (`styles.css`), nên mọi checkbox `h-4 w-4` đều 16×16. Vòng 5 rà toàn bộ plugin và áp cùng một class responsive cho cả 7 checkbox hiện có (không chỉ ca SoD) để tránh tái phát khi QA mở drawer/Studio.

| # | File:line | ID | Class sau sửa |
| :--- | :--- | :--- | :--- |
| 1 | `pages/batch-jobs.component.html:112` | `doctpl-batch-create-duplex` | `h-10 w-10 shrink-0 sm:h-4 sm:w-4` |
| 2 | `pages/settings.component.html:141` | `doctpl-settings-sod-mask` | `h-10 w-10 shrink-0 sm:h-4 sm:w-4` |
| 3 | `pages/settings.component.html:316` | `doctpl-settings-channel-tls` | `h-10 w-10 shrink-0 sm:h-4 sm:w-4` |
| 4 | `pages/studio.component.html:475` | `doctpl-studio-prop-show-header` | `h-10 w-10 shrink-0 sm:h-4 sm:w-4` |
| 5 | `pages/studio.component.html:499` | `doctpl-studio-prop-bold` | `h-10 w-10 shrink-0 sm:h-4 sm:w-4` |
| 6 | `pages/template-registry.component.html:178` | `doctpl-templates-columns-toggle-<key>` | `h-10 w-10 shrink-0 sm:h-4 sm:w-4` |
| 7 | `studio/source-editor.component.html:188` | `doctpl-source-required` | `h-10 w-10 shrink-0 sm:h-4 sm:w-4` |

- Mobile (< 640px): `getBoundingClientRect()` của chính `<input>` = 40×40; `shrink-0` chống co trong flex (Columns drawer, Studio params, Source Designer).
- Desktop (>= `sm` 640px): `sm:h-4 sm:w-4` override về 16×16, giao diện desktop không đổi.
- Giữ nguyên ID, nhãn i18n, `[checked]`/`(change)`, aria-label; label hiện có vẫn bọc input nên vùng bấm gồm cả text.
- Layout mobile: label dùng `min-h-10`/`items-center` sẵn có, hàng không tràn ngang; riêng danh sách Columns dùng `truncate` cho nhãn và `min-w-10` cho nút lên/xuống nên vẫn vừa 390px.
- Không sửa shared component, i18n, route, API, `08_testing/*`, reading guide, REV hay `docs/project_management/*`.

**Kiểm chứng static (2026-12-06):**

| Lệnh | Kết quả |
| :--- | :--- |
| `npm run document-template:ui:build` | PASS — `main.js` 745.24 kB / 160.35 kB transfer; `styles.css` 118.53 kB / 14.90 kB |
| `npm run document-template:ui:audit` | PASS — 0 lỗi; 601 key plugin / 4748 key Core |
| `npm run i18n:check` / `:strict` | PASS — web 4748 key, mobile 3599 key, 12 locale đều 100% (missing=0, extra=0) |
| `npm run document-template:validate` | PASS — `plugin.json OK (entities=16, permissions=13, contributions=1)` |
| `npm run document-template:server:test` | PASS — 8/8 test, 0 failure/error |
| `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_16_plugin_document_template` | PASS — 49 file, 415 link, 534 item, 31 ID, 0 lỗi |

**QA cần đo lại tại 390×844:** cả 7 ID trên phải có `getBoundingClientRect().width >= 40 && height >= 40`; mở SoD, Settings mail channel drawer (TLS), Batch create drawer, Studio design (chọn TABLE → show-header; chọn TEXT/FIELD → bold), Studio Sources bước cấu hình nguồn (required), Kho mẫu → drawer Cột hiển thị (mọi toggle). Đồng thời xác nhận `scrollWidth == innerWidth == 390`, không tràn ngang, 0 `console.error`. Tại >= 640px (desktop) checkbox vẫn 16×16. Chưa chạy browser live trong vòng này.

## 13. Retest 4.3 (QA, 2026-12-06)

Baseline TR-S16-001 4.3: `611174c1` + working tree vòng sửa 5; image `open-erp/document-template:1.0.0` `sha256:a93f8af1…` (created `10:44:22Z`); container `ad702fbf…` recreate trên `openerp-net` (log 0 `ERROR`/`Exception`); UI `main 745.24 kB`, `styles 118.53 kB`. Viewport Chrome CDP `390×844` (mobile) và `1440×1000` (desktop); đo `getBoundingClientRect()` của chính `<input>`.

| # | ID | Ngữ cảnh | Mobile 390×844 | Desktop 1440×1000 |
| :--- | :--- | :--- | :--- | :--- |
| 1 | `doctpl-batch-create-duplex` | drawer Tạo lô | **40×40** | 16×16 |
| 2 | `doctpl-settings-sod-mask` | Settings → SoD | **40×40** | 16×16 |
| 3 | `doctpl-settings-channel-tls` | drawer kênh email, provider SMTP | **40×40** | 16×16 |
| 4 | `doctpl-studio-prop-show-header` | Studio design, chọn TABLE `b-assign` | không render (Studio read-only mobile); class probe **40×40** | 16×16 |
| 5 | `doctpl-studio-prop-bold` | Studio design, chọn TEXT `b-title` | không render (Studio read-only mobile); class probe **40×40** | 16×16 |
| 6 | `doctpl-templates-columns-toggle-<key>` | drawer Cột hiển thị | **40×40** (11/11) | 16×16 (11/11) |
| 7 | `doctpl-source-required` | Source Designer bước 4 | không render (source editor desktop-only); class probe **40×40** | 16×16 |

**Quét toàn bộ `#doctpl-app-root button,input,select,[role=tab]` visible tại 390×844 (19 màn/trạng thái):** templates 32/0; templates+columns 68/0; outputs 35/0; output-drawer 39/0; emails 23/0; email-drawer 26/0; batch 28/0; batch-create 36/0; batch-errors 34/0; settings mail 19/0, channel SMTP 31/0, sod 13/0, brands 17/0, params 17/0; studio design 10/0, sources 14/0, email 10/0, params 10/0; verify 1/0 (số control/số phần tử <40). **Tổng 463 lượt control, 0 phần tử <40×40**; `scrollWidth = innerWidth = 390` toàn bộ; 0 `console.error`, 0 page error.

**Ghi chú 3 checkbox không render ở 390:** Studio Mobile là chế độ chỉ đọc (DES-UI 0.5 §4.5/§5 — không mở canvas/source-editor), nên DOM tại 390 không chứa 3 ID này. Class `h-10 w-10 shrink-0 sm:h-4 sm:w-4` có trong source + bundle; probe CSS tại 390 cho 40×40; desktop đo live 16×16. Không phải control tương tác trên Mobile nên không vi phạm AC touch target — ghi limitation tại TR 4.3 §8.

Bằng chứng: `08_testing/evidence/bug-297-mobile-templates-v43.png`, `-mobile-columns-drawer-v43.png`, `-mobile-outputs-v43.png`, `-mobile-emails-v43.png`, `-mobile-batch-v43.png`, `-mobile-batch-create-duplex-v43.png`, `-mobile-settings-mail-v43.png`, `-mobile-channel-tls-v43.png`, `-mobile-settings-sod-v43.png`, `-mobile-studio-design-v43.png`, `-mobile-studio-sources-v43.png`, `-mobile-studio-email-v43.png`, `-mobile-studio-params-v43.png`, `-mobile-verify-v43.png`, `-desktop-channel-tls-v43.png`. **Kết luận:** `Done (QA)`.
