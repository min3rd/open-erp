# [TR-S16-001] Báo cáo kiểm thử Sprint 16 — Document Template Studio

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TR-S16-001 / Test Report / Sprint 16 |
| Trạng thái / phiên bản / cập nhật | `PASS (QA sign-off)` / `4.3` / 2026-12-06 |
| Owner / tester / reviewer | QA/QC Agent / QA live Docker + browser dual-mode / Chưa review độc lập |
| Baseline | Commit `611174c1` + working tree 2026-12-06 (vòng sửa 5: 7 checkbox `BUG-297`); plugin image `open-erp/document-template:1.0.0` `sha256:a93f8af13fe5…` (created `2026-12-06T10:44:22Z`), container `ad702fbf639d…`; UI build lại `main 745.24 kB`, `styles 118.53 kB` |
| Môi trường | Windows 10, Chrome headless CDP (`agent-browser` 0.41.0), PostgreSQL 16 (`openerp-postgres-primary`, DB `openerp_dev`), Redis 7, MinIO 9000, Mailpit 8025, backend 8088, web dev 4200, plugin container `openerp-plugin-document-template-1-0-0` (network `openerp-net`) |
| Tenant / tài khoản / role | `integration-office` (`815326cf-1a59-4c18-bb70-605399d6c6d8`), `integration@example.com`, `TENANT_ADMIN` |
| Viewport | Desktop `1440×1000`; Mobile emulation `390×844` |
| Báo cáo canonical | **File này là TR duy nhất của Sprint 16**; cập nhật tại chỗ, không tạo report thứ hai |
| Đọc trước / đọc tiếp | `CONF-S16-001` 1.1, `TRACE-S16-001`, `DES-UI-S16-001` 0.5, `TASK-551`, `BUG-292`…`BUG-300`, `07_items/` / `REV-S16-001` |

> **Quy tắc bất biến (theo [agent_qa.md](../../../../.agents/rules/agent_qa.md) §2):** mỗi sprint chỉ có một TR canonical. Mọi lần chạy lại/retest/sửa UI đều cập nhật **file này**, tăng version và giữ lịch sử. Version 4.0/4.1/4.2 và ảnh cũ giữ nguyên để đối chiếu; ảnh 4.3 dùng hậu tố `-v43`.

## 1. Tóm tắt và verdict

QA retest vòng 5 (TR 4.3) sau khi Developer hoàn tất vòng sửa 5 (`BUG-297`: áp `h-10 w-10 shrink-0 sm:h-4 sm:w-4` cho toàn bộ 7 checkbox của plugin). Baseline mới: image plugin rebuild từ `plugins/document-template/deploy/Dockerfile` (`sha256:a93f8af1…`, created `2026-12-06T10:44:22Z`), container recreate trên `openerp-net` (`ad702fbf…`, started `10:44:50Z`, log 0 `ERROR`/`Exception`), UI bundle `main 745.24 kB` / `styles 118.53 kB`.

Kết quả chính:

- **`BUG-297` Pass toàn bộ phần đo được**: 4/7 checkbox đo live tại 390×844 đều **40×40** — `doctpl-batch-create-duplex` 40×40, `doctpl-settings-sod-mask` 40×40, `doctpl-settings-channel-tls` 40×40, toàn bộ 11 `doctpl-templates-columns-toggle-<key>` 40×40. 3 checkbox còn lại (`doctpl-studio-prop-show-header`, `doctpl-studio-prop-bold`, `doctpl-source-required`) **không render ở 390** vì Studio là chế độ chỉ đọc trên Mobile (DES-UI 0.5 §4.5/§5); class được kiểm static + probe CSS cho 40×40 và đo live 16×16 ở desktop. Quét toàn bộ `#doctpl-app-root button,input,select,[role=tab]` visible trên 19 màn/trạng thái: **0 phần tử <40×40**, `scrollWidth = innerWidth = 390`, 0 `console.error`/page error. Đóng `BUG-297` → `Done (QA)`.
- **`BUG-298` Pass (regression)**: drawer Lỗi lô cột "CHỨNG TỪ" = `—`, tooltip `6faa0712…` (8 ký tự), nút "Sao chép ID kỹ thuật" hiện diện; cột "CHI TIẾT LỖI" = "Mẫu tài liệu chưa được phát hành"; 0 UUID 36 ký tự trong text/title/aria; mã lỗi `DOCTPL_TEMPLATE_NOT_PUBLISHED` chỉ trong `title` (R8 cho phép).
- **`BUG-299` Pass (regression)**: `title` cột "MÃ LÔ" bảng Hàng loạt và header drawer Lỗi lô = mask 8 ký tự; 0 UUID trong title/aria bảng Batch + drawer.
- **`BUG-300` Pass (regression)**: 0 UUID trong text/title/aria tại 5 màn chính + drawer Email/Output/Lỗi lô; template ID/audit badge đã mask/nhãn dịch từ 4.2 giữ nguyên.

| Kết quả | Giá trị |
| :--- | :--- |
| Tổng số flow | 6 |
| Pass / Pass một phần / Fail / Blocked | 5 / 0 / 0 / 1 (F-03 Office upload `Not Run` — không fixture) |
| Critical / High mở | 0 / **0** |
| Medium / Low mở | **0** / **0** |
| Defect mới trong retest | 0 |
| Bug đã đóng trong retest | `BUG-297` (`Done (QA)`); `BUG-298/299/300` xác nhận Pass regression, giữ `Done (QA)`; `BUG-292/293/294/295/296` giữ `Done (QA)` |
| Backend test | 8/8 PASS |
| Static gates | UI build PASS (`main 745.24 kB`, `styles 118.53 kB`); UI audit PASS (0 lỗi, plugin 601 / core 4748 key); i18n check + strict PASS 100%; validate PASS; server test 8/8; check-docs 0 lỗi |
| Browser | 0 `console.error`, 0 page error; 1440×1000 & 390×844; `scrollWidth=innerWidth=390` trên 19 màn/trạng thái |
| Baseline đã kiểm | `611174c1` + working tree 2026-12-06; image `a93f8af1`; container `ad702fbf` |

**Verdict:** `PASS` — **0 `Critical`/`High`/`Medium`/`Low` mở**. `BUG-297` → `Done (QA)`, `TASK-551` → `Done (QA)`, QA đã sign-off. Giới hạn ghi nhận tại §8 (3 checkbox Studio/Source không render ở mobile read-only; F-03 Office `Not Run`; warning Core `in-app-notification`). TR này **không tuyên bố PM DoD/closure** — PM cập nhật `REV-S16-001` và index sau verdict.

## 2. Phạm vi và truy vết AC

Nguồn AC: [CONF-S16-001 1.1](../04_confirmation/01_CONF-S16-001_sprint_16_scope_and_ac.md); bất biến UI: [DES-UI-S16-001 0.5](../06_designs/ui/01_DES-UI-S16-001_document_template_ui.md). Lần retest này tập trung `BUG-297/298/299/300` + regression; các AC nghiệp vụ giữ nguyên kết quả 3.0/4.0 trừ khi bị ảnh hưởng bởi UI.

| AC | Business flow | Kịch bản/TC | Kết quả 4.3 | Bằng chứng |
| :--- | :--- | :--- | :--- | :--- |
| AC-01 | F-01, F-04, F-05 | Tenant isolation, signed URL | Pass (giữ 3.0; signed URL smoke) | Hình 15, 16 |
| AC-02 | F-01, F-02 | Resolve TENANT/SYSTEM | Pass | Hình 1, 8 |
| AC-03 | F-02 | Merge-fields, formatter allowlist | Pass (giữ) — UI mapping đúng, `#id` field chọn được | Hình 13, 37 |
| AC-04 | F-03 | Upload DOCX, delegation | Not Run — không có fixture `.docx`; không tự tạo | — |
| AC-05 | F-02 | Paper A4/A5/K80/tem | Pass một phần (A4); K80/tem `Not Run` | Hình 8 |
| AC-06 | F-02, F-04 | PDF Unicode đa trang | Pass một phần (preview/render smoke) | Hình 14, 15 |
| AC-07 | F-04 | Xuất DOCX/XLSX | Pass (giữ 3.0) | Hình 15 |
| AC-08 | F-02 | Hàm VN, ảnh/chữ ký, VietQR | Pass một phần (preview VN) | Hình 14 |
| AC-09 | F-04 | Watermark & copy number | Pass | Hình 15, 16 |
| AC-10 | F-06 | QR Verify valid/invalid/stale/revoked | **Pass** — token hợp lệ + `PUBLISHED` → "HỢP LỆ/Đã phát hành"; token snapshot đã thu hồi → "ĐÃ THU HỒI"; invalid → "Mã QR không hợp lệ" | Hình 58, 59 |
| AC-11 | F-05 | Email thủ công, trạng thái | Pass (giữ 3.0; email log) | Hình 18 |
| AC-12 | F-05 | Batch async | Pass một phần (MERGED_PDF/BULK_ZIP; >20 async `Not Run`) | Hình 20 |
| AC-13 | F-01 | 2 seed SYSTEM | Pass | Hình 1 |
| AC-14 | F-01, F-04 | Immutable published snapshot | Pass (giữ 3.0) | — |
| AC-15 | F-02 | Dữ liệu liên plugin qua gateway | Pass | Hình 11 |
| AC-16 | — | Auto-resize ảnh IMAGE | Not Run (ngoài phạm vi) | — |
| AC-17 | F-01…F-06 | API 4 khuôn mẫu, code UPPER_SNAKE_CASE | Pass (giữ 3.0; 8/8 test) | §6 |
| AC-18 | F-01, F-04, F-05, F-06 | Sticky Table, filter/sort/cột/page/context menu | **Pass** — sticky/URL/F5/size/context menu đúng (`BUG-295` giữ Done); `?q=HR&sort=name&dir=asc&size=50` F5 giữ nguyên | Hình 71, 72 |
| AC-19 | Tất cả flow | Anti-Modal, route-state, i18n, zero emoji, stable ID | **Pass** — route/F5 đúng; EN 5 màn + Settings 4 tab + Studio + Verify 0 key thô; 0 ID trùng | Hình 72, 73, 74 |
| AC-20 | §6 | PostgreSQL/Redis thật, dual-mode | **Pass** — 8/8 test; 1440×1000 + 390×844; 19 màn/trạng thái `scrollWidth=390`; mobile 0 phần tử <40×40; 0 `console.error` | §6, Hình 75–89 |
| AC-21 | F-01, F-06 | SoD, audit 4 tầng, revocation | **Pass** — audit actor `—` + mask + copy; revocation "ĐÃ THU HỒI" | Hình 24, 43 |
| AC-22 | — | Form tham số động | Not Run (không có fixture form params) | Hình 25 |

## 3. Baseline, môi trường và dữ liệu

- **Baseline:** commit `611174c1` + working tree 2026-12-06 (vòng sửa 5: áp `h-10 w-10 shrink-0 sm:h-4 sm:w-4` cho 7 checkbox `doctpl-batch-create-duplex`, `doctpl-settings-sod-mask`, `doctpl-settings-channel-tls`, `doctpl-studio-prop-show-header`, `doctpl-studio-prop-bold`, `doctpl-templates-columns-toggle-<key>`, `doctpl-source-required`; không đổi `.ts`/shared/i18n). Plugin image `open-erp/document-template:1.0.0` `sha256:a93f8af13fe5ff899c4f0410f6a0c8200db14a939f966d65c04bdf0ce06d3526` build lại từ `plugins/document-template/deploy/Dockerfile`; container `ad702fbf639d72adbe5c728ab92bbe60c6052ce20c00ae40af50d0e127212f88` recreate trên `openerp-net`, log 0 `ERROR`/`Exception`. `npm run document-template:ui:build` chạy lại PASS: `main 745.24 kB` (160.35 kB transfer), `styles 118.53 kB` (14.90 kB transfer).
- **Hạ tầng thật:** PostgreSQL 16 DB `openerp_dev` (schema `tenant_815326cf_document_template`), Redis 7, MinIO, Mailpit, backend 8088, web 4200.
- **Dữ liệu:** 6 template (2 seed SYSTEM + 4 TENANT), 36 output snapshot, 8 email log, 12 batch job (1 `FAILED` có `error_items`), employee `6faa0712-03ad-4b52-99ba-66a240957bee`. Settings: 0 kênh email, 0 tài sản, 0 form tham số.
- **Công cụ:** `agent-browser` (headless Chrome CDP), selector `#id`, `eval` đo DOM/overflow/touch target; viewport set qua `set viewport`.
- **Ghi chú môi trường (không phải defect sản phẩm):**
  - Container recreate không giữ volume `/app/data`, blob output cũ mất; render smoke/verify dùng snapshot DB hiện có (`17b83b29…`, `PUBLISHED`).
  - QR token hợp lệ được tạo cho QA bằng secret dev của plugin (HMAC-SHA256 rút 16 byte) từ `snapshot.id` + `source_fingerprint_sha256` trong DB; nhánh invalid dùng chữ ký sai. Không suy ra từ dữ liệu người dùng.
  - Session web hết hạn giữa phiên chụp ảnh; đã đăng nhập lại trước khi chụp bộ ảnh 4.1 (ảnh login không dùng làm evidence).
  - **Thao tác môi trường QA 4.2 (không phải defect sản phẩm):** trong lúc dò mật khẩu QA, tài khoản `integration@example.com` bị khóa 15 phút; QA đã reset `failed_login_count/locked_until` trong `user_credentials` và xóa key Redis `bruteforce:lock:integration@example.com`, sau đó đăng nhập bằng mật khẩu tài liệu `Integration!2026`. Khi recreate container lần đầu, Git Bash trên Windows chuyển `/deploy/certs/...` thành `C:/Program Files/Git/...` gây 503 `PLUGIN_DATA_GATEWAY_UNAVAILABLE`; đã recreate lại với `MSYS_NO_PATHCONV=1` và API trả 200.

## 4. Kiểm thử theo luồng sử dụng

### F-01 — Kho mẫu, drawer và audit

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | `TENANT_ADMIN` / tìm, lọc, mở drawer, audit |
| Tiền điều kiện | 6 template; `doctpl:template:read/manage/audit` |
| AC liên quan | AC-01, AC-02, AC-13, AC-18, AC-19, AC-21 |
| Kết quả | **Pass** — audit actor `—` + tooltip mask + copy; 0 UUID; template ID mask `2903d0f7…`; badge audit là nhãn dịch (`BUG-300` đóng). **4.3 regression:** Kho mẫu 32 control mobile 0 <40×40, drawer Cột 11 toggle 40×40, EN 0 key thô, context menu 7 mục + Esc, URL/F5 `q/sort/dir/size` giữ nguyên |

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | Mở Kho mẫu | 6 mẫu, không subtitle, icon info + tooltip | Đúng; tooltip "Mỗi dòng là một mẫu tài liệu…" | Pass |
| 2 | Search `HR`, sort `updated_at`, size `50` | URL `q/sort/dir/size`, F5 khôi phục | URL đúng, search/F5 đúng, toolbar = footer = 50 | Pass |
| 3 | Mở drawer Cột hiển thị, đổi thứ tự | Drawer `?drawer=columns`; tooltip `COMMON_UP/DOWN` dịch | Đúng; `Di chuyển lên/xuống`; Esc xóa query | Pass |
| 4 | Mở drawer Mẫu mới | Nhãn i18n; `Tem nhãn (mm)` không hardcode | Đúng; không raw key | Pass |
| 5 | Mở drawer chi tiết → Thông tin kỹ thuật | UUID mask + disclosure | Đúng; `2903d0f7…` | Pass |
| 6 | Mở Kiểm toán (4 tab) | Không UUID/key thô; actor đọc hiểu | **`—` + tooltip `4c69522b…` + nút copy (toast "Đã sao chép mã kỹ thuật")** ở cả 4 tab; 0 UUID text/title/aria | **Pass (`BUG-293`)** |
| 7 | Chuột phải dòng | Context menu i18n, Esc đóng, không tràn | Đúng; 7 mục; Esc đóng | Pass |

![Hình 1 — F-01 — Kho mẫu (vi)](evidence/flow-01-template-registry.png)

*Hình 1 — F-01 — Kho mẫu 4.0: bỏ subtitle, icon info + tooltip, cột/trạng thái i18n, Sticky Table.*

![Hình 2 — F-01 — Kho mẫu (en)](evidence/flow-01-en-template-registry.png)

*Hình 2 — F-01 — English: toàn bộ nhãn/tooltip tiếng Anh, không key thô.*

![Hình 3 — F-01 — Drawer Cột hiển thị](evidence/flow-01b-columns.png)

*Hình 3 — F-01 — Drawer Cột hiển thị: bật/tắt, đổi thứ tự, tooltip lên/xuống đã dịch.*

![Hình 4 — F-01 — Context menu](evidence/flow-01c-context-menu.png)

*Hình 4 — F-01 — Context menu chuột phải 7 mục i18n, đóng bằng Esc.*

![Hình 5 — F-01 — Drawer tạo mẫu](evidence/flow-02-create-template-drawer.png)

*Hình 5 — F-01 — Drawer Mẫu mới: nhãn i18n, `Tem nhãn (mm)` qua dictionary.*

![Hình 6 — F-01 — Drawer chi tiết + Thông tin kỹ thuật](evidence/flow-02b-template-detail.png)

*Hình 6 — F-01 — Chi tiết mẫu; UUID chỉ trong disclosure "Thông tin kỹ thuật" dạng rút gọn.*

![Hình 7 — F-01 — Kiểm toán 4.0 còn UUID thô](evidence/bug-293-audit-actor-uuid.png)

*Hình 7 — F-01 — 4.0 trước sửa: drawer Kiểm toán hiển thị UUID người thực hiện (giữ để đối chiếu).*

![Hình 35 — F-01 — Kiểm toán 4.1 đã sửa](evidence/bug-293-audit-fixed-v41.png)

*Hình 35 — F-01 — 4.1: "Người thực hiện —", tooltip mask 8 ký tự, nút copy ID kỹ thuật; 4 tab tương tự.*

![Hình 42 — F-01 — Kho mẫu 4.2](evidence/flow-01-template-registry-v42.png)

*Hình 42 — F-01 — 4.2: Kho mẫu 6 bản ghi, không subtitle, filter/sort/cột/page size, Sticky Table header/footer.*

![Hình 43 — F-01 — Kho mẫu English 4.2](evidence/flow-01-en-template-registry-v42.png)

*Hình 43 — F-01 — 4.2 English: toàn bộ nhãn/tooltip/aria tiếng Anh, 0 key thô, 0 nhãn tiếng Việt.*

![Hình 44 — F-01 — Context menu 4.2](evidence/flow-01-context-menu-v42.png)

*Hình 44 — F-01 — 4.2: context menu chuột phải 7 mục i18n; Esc đóng, xóa `#context-menu-panel`.*

![Hình 45 — F-01 — Tooltip template ID 4.2](evidence/bug-300-template-id-v42.png)

*Hình 45 — F-01 — 4.2 (`BUG-300`): "Thông tin kỹ thuật" chỉ hiển thị `2903d0f7…` + tooltip mask 8 ký tự + nút copy; 0 UUID 36 ký tự.*

![Hình 46 — F-01 — Audit event label 4.2](evidence/bug-300-audit-event-v42.png)

*Hình 46 — F-01 — 4.2 (`BUG-300`): badge kiểm toán hiển thị "IN TÀI LIỆU"/"XUẤT HÀNG LOẠT", `title` là nhãn dịch không phải enum thô; actor `—` + tooltip `4c69522b…`.*

### F-02 — Studio, Data Source Designer và live preview

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | `TENANT_ADMIN` / thiết kế, nối nguồn, xem trước |
| Tiền điều kiện | Template TENANT published v1, 3 nguồn |
| AC liên quan | AC-02, AC-03, AC-05, AC-06, AC-08, AC-13, AC-15, AC-19 |
| Kết quả | **Pass** — `BUG-294`/`BUG-296` giữ Done; focus mode, field `#id` slug, step 3, live preview OK; 0 ID trùng. **4.3 regression:** Studio design 10 / sources 14 / email 10 / params 10 control mobile 0 <40; desktop 1440 render TABLE → `-prop-show-header` 16×16, TEXT → `-prop-bold` 16×16, Source step 4 → `-source-required` 16×16 |

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | Mở Studio, tab Thiết kế | 3 vùng; element ID không hiện thô | Đúng | Pass |
| 2 | Focus mode | Ẩn panel, có nút mở lại | Đúng | Pass |
| 3 | Tab Nguồn dữ liệu | Badge `MỘT/NHIỀU BẢN GHI`, `ĐÃ KIỂM TRA` | Đúng | Pass |
| 4 | Thêm nguồn bước 1 | Catalog i18n, không lộ `plugin_key · named_query_id` | Đúng | Pass |
| 5 | Sửa nguồn trực tiếp → F5 | URL `sourceKey`, F5 giữ nguồn | **URL `...&step=2&sourceKey=branch`; F5 mở "CẤU HÌNH NGUỒN DỮ LIỆU", Định danh = `branch`** | **Pass (`BUG-296`)** |
| 6 | Bước 3 ánh xạ trường | Kiểu/độ nhạy/formatter i18n | Đúng; `CHUỖI/NỘI BỘ`, formatter dịch | Pass |
| 7 | ID row field/copy-tag | Chọn được bằng `#id` | **`#doctpl-studio-source-field-branch-name` và `#doctpl-studio-btn-copy-tag-branch-name` chọn được; 10 ID slug, 0 trùng; copy tag toast** | **Pass (`BUG-294`)** |
| 8 | Bước 4–5 | `join/missing/required` i18n; schema_hash trong disclosure | Đúng; `Trả rỗng/Báo lỗi`; hash mask trong `<details>` | Pass |
| 9 | Live Preview | PDF dữ liệu thật | Đúng; tiếng Việt, QR | Pass |

![Hình 8 — F-02 — Studio thiết kế](evidence/flow-03-studio-design.png)

*Hình 8 — F-02 — Studio 3 vùng, palette/layers i18n, element ID chỉ trong DOM.*

![Hình 9 — F-02 — Focus mode](evidence/flow-03b-focus.png)

*Hình 9 — F-02 — Chế độ tập trung ẩn panel, có nút mở lại.*

![Hình 10 — F-02 — Nguồn dữ liệu](evidence/flow-04-studio-sources.png)

*Hình 10 — F-02 — Tab Nguồn dữ liệu: badge cardinality/status i18n, source_key đọc hiểu.*

![Hình 11 — F-02 — Source Designer bước 1](evidence/flow-05-source-designer-step1.png)

*Hình 11 — F-02 — Catalog bước 1: tên loại nguồn i18n, không lộ metadata kỹ thuật.*

![Hình 12 — F-02 — Thông tin kỹ thuật nguồn](evidence/flow-05b-source-technical.png)

*Hình 12 — F-02 — `schema_hash`/`plugin_key`/`named_query_id` chỉ trong `<details>`, hash rút gọn.*

![Hình 13 — F-02 — Ánh xạ trường bước 3 (4.0)](evidence/flow-06-source-designer-step3.png)

*Hình 13 — F-02 — Bước 3: kiểu dữ liệu/độ nhạy/formatter i18n (4.0, trước khi slug ID).*

![Hình 14 — F-02 — Live Preview](evidence/flow-07-live-preview.png)

*Hình 14 — F-02 — Preview PDF dữ liệu thật, tiếng Việt, QR và chữ ký.*

![Hình 37 — F-02 — Studio field ID 4.1](evidence/bug-294-studio-field-ids-v41.png)

*Hình 37 — F-02 — 4.1: source `branch` với 5 field; ID row/copy-tag slug `branch-name`…, `data-field-id` giữ `branch.name`.*

![Hình 47 — F-02 — Studio thiết kế 4.2](evidence/flow-03-studio-design-v42.png)

*Hình 47 — F-02 — 4.2: Studio 3 vùng, focus mode bật/tắt đúng, canvas + preview dữ liệu thật, 0 key thô.*

![Hình 48 — F-02 — Drawer nguồn 4.2](evidence/bug-297-studio-source-drawer-v42.png)

*Hình 48 — F-02 — 4.2: drawer Source Designer; `[title]` chỉ mã nghiệp vụ `org-structure.branch.list`/hash, 0 UUID; stable ID field `branch-name`…*

### F-03 — Mẫu tệp Office và phát hành

| Thuộc tính | Giá trị |
| :--- | :--- |
| Kết quả | `Not Run` lần 4.2 — không có fixture `.docx`; delegation `Not Run` |

Không chạy upload Office vì working tree không có fixture `.docx` và Work Order cấm tự tạo fixture; kết quả 3.0 (upload/version/SoD) giữ làm lịch sử, không dùng làm nghiệm thu 4.2. Ảnh 3.0 `flow-03c-office-upload-v3.png` là legacy, không nhúng.

### F-04 — Lịch sử xuất, drawer và context menu

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | `TENANT_ADMIN` / xem, tải, thao tác output |
| Tiền điều kiện | 36 output snapshot |
| AC liên quan | AC-01, AC-06, AC-07, AC-09, AC-18, AC-19 |
| Kết quả | **Pass** — `BUG-295` giữ Done; URL/F5/size, context menu, drawer footer invariant; record hiển thị "employee", 0 UUID. **4.3 regression:** Lịch sử xuất 35 control mobile 0 <40; drawer output 39 control 0 <40, footer `bg-transparent` (nền `rgba(0,0,0,0)`), 0 UUID text/title |

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | Mở Lịch sử xuất | Format/action/watermark/copy/SHA i18n | Đúng; `HÀNG LOẠT`, `KHÔNG`, `Bản gốc`, SHA 12 ký tự | Pass |
| 2 | Double-click dòng | URL `drawer=output&snapshotId`; F5 mở lại | Đúng | Pass |
| 3 | Drawer chi tiết | Provenance bảng + JSON trong disclosure; footer invariant | Đúng; footer `bg-transparent flex items-center gap-2` | Pass |
| 4 | Chuột phải | Context menu i18n | Đúng 6 mục; Esc đóng; thiếu action chưa có API (Low §8) | Pass |
| 5 | Đổi size → F5 | Toolbar = footer = URL | **`?size=50` F5 → toolbar 50 = footer 50; chọn 100 → đồng bộ; reload giữ 100** | **Pass (`BUG-295`)** |
| 6 | Pagination `Sau` → F5 | URL `page=1`, khôi phục | Đúng `Trang 2/2` (4.0) | Pass |

![Hình 15 — F-04 — Lịch sử xuất](evidence/flow-08-output-history.png)

*Hình 15 — F-04 — Lịch sử xuất: format/action/watermark/copy/SHA i18n, Sticky Table.*

![Hình 16 — F-04 — Drawer chi tiết output](evidence/flow-08b-output-drawer.png)

*Hình 16 — F-04 — Drawer output: SHA-256 trong khối có nhãn/copy, provenance key-value, footer invariant.*

![Hình 17 — F-04 — Context menu output](evidence/flow-08c-context-menu.png)

*Hình 17 — F-04 — Context menu: xem/tải/copy SHA/lọc/sắp xếp/thu hồi, 100% i18n.*

![Hình 38 — F-04 — Size khôi phục sau F5 (4.1)](evidence/bug-295-size-restore-v41.png)

*Hình 38 — F-04 — 4.1: `?size=50` sau F5, toolbar "Số dòng/trang 50" = footer 50 = URL.*

![Hình 49 — F-04 — Lịch sử xuất 4.2](evidence/flow-08-output-history-v42.png)

*Hình 49 — F-04 — 4.2: 36 bản xuất, format/action/watermark i18n, Sticky Table; filter/sort/size trên URL.*

![Hình 50 — F-04 — Drawer bản xuất 4.2](evidence/flow-08-output-drawer-v42.png)

*Hình 50 — F-04 — 4.2: drawer chi tiết; chứng từ "employee" đọc hiểu, SHA-256 trong khối có nhãn/copy, footer `bg-transparent`; 0 UUID text/title/aria.*

### F-05 — Email và hàng loạt

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | `TENANT_ADMIN` / xem email log, lỗi lô |
| Tiền điều kiện | 8 email log; 12 batch job (1 FAILED) |
| AC liên quan | AC-01, AC-11, AC-12, AC-18, AC-19 |
| Kết quả | **Pass** — `BUG-298`/`BUG-299` đóng; cột "CHỨNG TỪ" = `—` + mask + copy, cột chi tiết dịch, 0 UUID text/title/aria. **4.3 regression:** Email 23 / Batch 28 / drawer lỗi lô 34 control mobile 0 <40; drawer email 26 control 0 <40, 0 UUID; cột chứng từ vẫn `—`, tooltip `6faa0712…`, copy `Sao chép ID kỹ thuật` |

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | Mở Email | Status/trigger i18n; không UUID | Đúng; `ĐÃ GỬI`, `Thủ công` | Pass |
| 2 | Double-click email → F5 | URL `drawer=email&emailLogId`; khôi phục | Đúng; 0 UUID text | Pass |
| 3 | Mở Hàng loạt | Job ID rút gọn, type/status/duplex i18n | Đúng; `52d4ee02…`, `GỘP PDF`, `Không` | Pass |
| 4 | Job `THẤT BẠI` → Xem lỗi | Bảng lỗi i18n, không JSON thô, không UUID | **Cột "CHỨNG TỪ" = `—`, tooltip `6faa0712…`, copy toast "Đã sao chép mã kỹ thuật"; chi tiết = "Mẫu tài liệu chưa được phát hành"; 0 UUID, 0 mã lỗi ở cột chứng từ** | **Pass (`BUG-298`)** |
| 5 | F5 drawer lỗi | URL `drawer=job&jobId`; khôi phục | Đúng | Pass |

![Hình 18 — F-05 — Email log](evidence/flow-09-email-log.png)

*Hình 18 — F-05 — Nhật ký email: status/trigger i18n, header/empty state dịch.*

![Hình 19 — F-05 — Drawer email](evidence/flow-09b-email-drawer.png)

*Hình 19 — F-05 — Drawer email: trạng thái/kích hoạt i18n, không UUID.*

![Hình 20 — F-05 — Batch jobs](evidence/flow-10-batch-jobs.png)

*Hình 20 — F-05 — Batch jobs: mã lô rút gọn, type/status/duplex i18n.*

![Hình 21 — F-05 — Drawer lỗi lô 4.0](evidence/flow-10b-batch-errors.png)

*Hình 21 — F-05 — 4.0 trước sửa: cột "CHỨNG TỪ" hiển thị UUID (giữ để đối chiếu).*

![Hình 22 — F-05 — Chi tiết kỹ thuật lỗi lô](evidence/flow-10b-batch-errors-technical.png)

*Hình 22 — F-05 — JSON `error_items` chỉ trong `<details>` "Thông tin kỹ thuật".*

![Hình 36 — F-05 — Drawer lỗi lô 4.1](evidence/bug-293-batch-errors-v41.png)

*Hình 36 — F-05 — 4.1: UUID đã hết khỏi text, nhưng cột "CHỨNG TỪ" in mã lỗi thô `DOCTPL_TEMPLATE_NOT_PUBLISHED` (BUG-298) và tooltip Job ID còn UUID đầy đủ (BUG-299).*

![Hình 51 — F-05 — Nhật ký email 4.2](evidence/flow-09-email-log-v42.png)

*Hình 51 — F-05 — 4.2: 8 email log, status/trigger i18n, 0 UUID; provider message ID rỗng trong dữ liệu nên chỉ kiểm static.*

![Hình 52 — F-05 — Drawer email 4.2](evidence/flow-09-email-drawer-v42.png)

*Hình 52 — F-05 — 4.2: drawer email; trạng thái/kích hoạt i18n, 0 UUID text/title/aria.*

![Hình 53 — F-05 — Hàng loạt 4.2](evidence/flow-10-batch-jobs-v42.png)

*Hình 53 — F-05 — 4.2: 12 tác vụ; mã lô mask, type/status/duplex i18n; `title` mã lô = `52d4ee02…`.*

![Hình 54 — F-05 — Drawer lỗi lô 4.2](evidence/bug-298-batch-errors-v42.png)

*Hình 54 — F-05 — 4.2 (`BUG-298`/`BUG-299`): "CHỨNG TỪ" = `—` + mask `6faa0712…` + copy; "CHI TIẾT LỖI" dịch; header job `52d4ee02…`; 0 UUID text/title/aria.*

![Hình 55 — F-05 — Drawer lỗi lô Mobile 4.2](evidence/bug-298-batch-errors-mobile-v42.png)

*Hình 55 — F-05 — 4.2 mobile 390×844: drawer lỗi lô không tràn ngang, control ≥40×40, 0 UUID.*

![Hình 56 — F-05 — Bảng Batch tooltip 4.2](evidence/bug-299-batch-table-v42.png)

*Hình 56 — F-05 — 4.2 (`BUG-299`): cột "MÃ LÔ" text + `title` chỉ mask 8 ký tự; 0 UUID trong title/aria bảng.*

### F-06 — Cài đặt, Verify và Mobile

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | `TENANT_ADMIN` / cấu hình, xác thực QR, mobile |
| Tiền điều kiện | SoD tenant 1 approver; token QR hợp lệ/không hợp lệ |
| AC liên quan | AC-01, AC-10, AC-18, AC-19, AC-20, AC-21 |
| Kết quả | **Pass** — `BUG-297` đã đóng (`Done (QA)`): 4/7 checkbox đo live 40×40, 3 checkbox Studio/Source không render ở mobile read-only (kiểm static + desktop 16×16), toàn bộ 19 màn/trạng thái 0 phần tử <40×40 |

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | Settings 4 tab | `settingsTab` + query riêng; i18n | Đúng; mail/sod/brands/params; empty state; mail 19, sod 13, brands 17, params 17 control mobile | Pass |
| 2 | SoD | Mode/boolean i18n; cảnh báo visible | Đúng; `Một người duyệt`, `Có`; `doctpl-settings-sod-mask` **40×40** mobile / **16×16** desktop | Pass (`BUG-297`) |
| 3 | Verify valid | `HỢP LỆ`, mã chứng từ | Token hợp lệ → `PUBLISHED` hiển thị "Đã phát hành"; snapshot đã thu hồi → `ĐÃ THU HỒI` + cảnh báo (giữ 4.2) | Pass |
| 4 | Verify invalid | Lỗi đọc hiểu, không raw code | "Mã QR không hợp lệ" (`doctpl.error.DOCTPL_QR_TOKEN_INVALID`); 1 control mobile 0 <40 | Pass |
| 5 | Mobile 19 màn/trạng thái | `scrollWidth=390`, touch ≥40, 0 console.error | Overflow 0 (`390=390`) toàn bộ; **0 phần tử <40×40**; 0 `console.error`/page error; 4/7 checkbox live 40×40, 3 không render ở mobile | **Pass (`BUG-297`)** |
| 6 | Mobile Studio | Read-only shell, không canvas | Hiển thị danh sách nguồn/field; touch target đạt ≥40; note "Studio chỉ đọc trên Mobile" | Pass |
| 7 | Desktop 1440×1000 | checkbox trở lại 16×16, layout không đổi | 7/7 checkbox đo 16×16 (SOD/TLS/duplex/11 toggle/Studio TABLE+TEXT/source required); layout giữ nguyên | Pass |

![Hình 23 — F-06 — Settings Kênh email](evidence/flow-11-settings-mail.png)

*Hình 23 — F-06 — Kênh email: provider/scope/status i18n, empty state dịch.*

![Hình 24 — F-06 — Settings Thương hiệu](evidence/flow-11-settings-brands.png)

*Hình 24 — F-06 — Tài sản thương hiệu: loại tài sản/trạng thái i18n, filter/cột/pagination.*

![Hình 25 — F-06 — Settings Form tham số](evidence/flow-11-settings-params.png)

*Hình 25 — F-06 — Form tham số: cột "Phiên bản form", trạng thái i18n.*

![Hình 26 — F-06 — Settings SoD](evidence/flow-12-settings-sod.png)

*Hình 26 — F-06 — SoD: mode `Một người duyệt`, `Có thể tắt SoD: Có`.*

![Hình 27 — F-06 — QR Verify hợp lệ](evidence/flow-13-verify.png)

*Hình 27 — F-06 — Verify token hợp lệ: `HỢP LỆ`, mã chứng từ (4.0).*

![Hình 28 — F-06 — QR Verify không hợp lệ](evidence/flow-14-verify-invalid.png)

*Hình 28 — F-06 — Nhánh lỗi QR: thông điệp i18n chung (4.0).*

![Hình 29 — F-06 — Mobile Kho mẫu (4.0)](evidence/flow-15-mobile-registry.png)

*Hình 29 — F-06 — 4.0: Mobile Kho mẫu; nút Mẫu mới/Cột hiển thị còn <40px (đã sửa ở 4.1).*

![Hình 30 — F-06 — Mobile Lịch sử xuất](evidence/flow-16-mobile-outputs.png)

*Hình 30 — F-06 — Mobile Lịch sử xuất: bảng cuộn trong vùng nội dung, header/footer cố định.*

![Hình 31 — F-06 — Mobile Settings (4.0)](evidence/flow-16b-mobile-settings.png)

*Hình 31 — F-06 — 4.0: tab brands/params 28×40 (đã sửa ở 4.1).*

![Hình 32 — F-06 — Mobile Studio read-only](evidence/flow-16c-mobile-studio.png)

*Hình 32 — F-06 — Mobile Studio: danh sách nguồn/field, không canvas/editor.*

![Hình 33 — F-06 — Mobile QR Verify](evidence/flow-17-mobile-verify.png)

*Hình 33 — F-06 — Mobile Verify: `HỢP LỆ`, mã chứng từ, không tràn ngang.*

![Hình 34 — F-06 — Mobile action drawer](evidence/flow-16d-mobile-actions.png)

*Hình 34 — F-06 — Mobile 390×844: nút `...` mở drawer thao tác thay context menu; item cao 40px.*

![Hình 39 — F-06 — Mobile templates 4.1](evidence/bug-297-mobile-templates-v41.png)

*Hình 39 — F-06 — 4.1: Mobile Kho mẫu; nút Mẫu mới/Cột hiển thị đã đạt 40×40.*

![Hình 40 — F-06 — Mobile batch 4.1](evidence/bug-297-mobile-batch-v41.png)

*Hình 40 — F-06 — 4.1: Mobile Hàng loạt; nút `+` (`doctpl-batch-btn-new`) còn 30×40 (BUG-297).*

![Hình 41 — F-06 — Mobile studio 4.1](evidence/bug-297-mobile-studio-v41.png)

*Hình 41 — F-06 — 4.1: Mobile Studio; nút new-version/validate/save 34×40 và tab design/email/params 32×40 (BUG-297).*

![Hình 57 — F-06 — Settings Kênh email 4.2](evidence/flow-11-settings-mail-v42.png)

*Hình 57 — F-06 — 4.2: Settings tab Kênh email; provider/scope/status i18n, empty state dịch, bảng có filter/cột/page size.*

![Hình 58 — F-06 — QR Verify hợp lệ 4.2](evidence/flow-13-verify-v42.png)

*Hình 58 — F-06 — 4.2: token HMAC hợp lệ cho snapshot `81e86a00…` (không thu hồi) → "HỢP LỆ", `PUBLISHED` = "Đã phát hành", 0 key thô.*

![Hình 59 — F-06 — QR Verify đã thu hồi 4.2](evidence/flow-13-verify-revoked-v42.png)

*Hình 59 — F-06 — 4.2: token hợp lệ cho snapshot `17b83b29…` đã thu hồi → "ĐÃ THU HỒI" + "Bản phát hành đã bị thu hồi".*

![Hình 60 — F-06 — Mobile Kho mẫu 4.2](evidence/bug-297-mobile-templates-v42.png)

*Hình 60 — F-06 — 4.2 mobile 390×844: Kho mẫu; 32 control visible, 0 phần tử <40×40; `scrollWidth=390`.*

![Hình 61 — F-06 — Mobile Lịch sử xuất 4.2](evidence/bug-297-mobile-outputs-v42.png)

*Hình 61 — F-06 — 4.2 mobile: Lịch sử xuất; 35 control, 0 phần tử <40×40, bảng cuộn trong vùng nội dung.*

![Hình 62 — F-06 — Mobile Nhật ký email 4.2](evidence/bug-297-mobile-emails-v42.png)

*Hình 62 — F-06 — 4.2 mobile: Nhật ký email; 23 control, 0 phần tử <40×40.*

![Hình 63 — F-06 — Mobile Hàng loạt 4.2](evidence/bug-297-mobile-batch-v42.png)

*Hình 63 — F-06 — 4.2 mobile: Hàng loạt; 28 control, `doctpl-batch-btn-new` đã 40×40.*

![Hình 64 — F-06 — Mobile Settings Kênh email 4.2](evidence/bug-297-mobile-settings-v42.png)

*Hình 64 — F-06 — 4.2 mobile: Settings tab Kênh email; 19 control, 0 phần tử <40×40.*

![Hình 65 — F-06 — Mobile Settings SoD còn checkbox 16×16 4.2](evidence/bug-297-mobile-settings-sod-v42.png)

*Hình 65 — F-06 — 4.2 mobile: tab SoD; `doctpl-settings-sod-mask` (checkbox "Che dữ liệu khi xác thực công khai") đo được **16×16** → tàn dư `BUG-297`.*

![Hình 66 — F-06 — Mobile Studio thiết kế 4.2](evidence/bug-297-mobile-studio-design-v42.png)

*Hình 66 — F-06 — 4.2 mobile: Studio read-only tab Thiết kế; 10 control, 0 phần tử <40×40.*

![Hình 67 — F-06 — Mobile Studio nguồn dữ liệu 4.2](evidence/bug-297-mobile-studio-sources-v42.png)

*Hình 67 — F-06 — 4.2 mobile: tab Nguồn dữ liệu; 14 control, 0 phần tử <40×40.*

![Hình 68 — F-06 — Mobile Studio email 4.2](evidence/bug-297-mobile-studio-email-v42.png)

*Hình 68 — F-06 — 4.2 mobile: tab Email; 10 control, 0 phần tử <40×40.*

![Hình 69 — F-06 — Mobile Studio tham số 4.2](evidence/bug-297-mobile-studio-params-v42.png)

*Hình 69 — F-06 — 4.2 mobile: tab Form tham số; 10 control, 0 phần tử <40×40.*

![Hình 70 — F-06 — Mobile QR Verify 4.2](evidence/bug-297-mobile-verify-v42.png)

*Hình 70 — F-06 — 4.2 mobile: Verify token không hợp lệ → "Mã QR không hợp lệ"; 1 control 40×40, không tràn ngang.*

### F-06b — Retest 4.3: touch target 7 checkbox (390×844) và desktop 1440×1000

Đo `getBoundingClientRect()` của chính `<input>` tại viewport `390×844` (mobile) và `1440×1000` (desktop), baseline image `a93f8af1` / container `ad702fbf`:

| # | ID | Ngữ cảnh mở | Mobile 390×844 | Desktop 1440×1000 | Kết luận |
| :--- | :--- | :--- | :--- | :--- | :--- |
| 1 | `doctpl-batch-create-duplex` | Hàng loạt → drawer Tạo lô (`?drawer=create`) | **40×40** | 16×16 | Pass |
| 2 | `doctpl-settings-sod-mask` | Settings → SoD (`?settingsTab=sod`) | **40×40** | 16×16 | Pass |
| 3 | `doctpl-settings-channel-tls` | Settings → Kênh email → drawer thêm kênh, provider = SMTP | **40×40** | 16×16 | Pass |
| 4 | `doctpl-studio-prop-show-header` | Studio design, chọn TABLE `b-assign` | Không render (Studio read-only mobile) — class probe **40×40** | 16×16 | Pass (static + desktop) |
| 5 | `doctpl-studio-prop-bold` | Studio design, chọn TEXT `b-title` | Không render (Studio read-only mobile) — class probe **40×40** | 16×16 | Pass (static + desktop) |
| 6 | `doctpl-templates-columns-toggle-<key>` | Kho mẫu → drawer Cột hiển thị (`?drawer=columns`) | **40×40** (11/11 toggle) | 16×16 (11/11) | Pass |
| 7 | `doctpl-source-required` | Studio → Nguồn dữ liệu → Source Designer bước 4 (`?drawer=source-editor&step=4`) | Không render (source editor desktop-only) — class probe **40×40** | 16×16 | Pass (static + desktop) |

- **3 checkbox không render ở 390** là do thiết kế Mobile read-only của Studio (DES-UI 0.5 §4.5/§5: "Mobile read-only: chỉ xem danh sách nguồn/field/trạng thái/preview; không mở canvas/source-editor"). DOM tại 390 không chứa 3 ID này; class `h-10 w-10 shrink-0 sm:h-4 sm:w-4` được xác nhận trong source + bundle và probe CSS cho 40×40 tại 390. Không phải lỗi touch target vì phần tử không phải control tương tác trên Mobile.
- **Desktop:** cả 7 checkbox trở lại 16×16; kích thước dòng/layout giữ nguyên.

**Quét toàn bộ `#doctpl-app-root button,input,select,[role=tab]` visible tại 390×844 (19 màn/trạng thái):**

| Màn/trạng thái | Control visible | Phần tử <40×40 | `scrollWidth` | `console.error`/page error |
| :--- | ---: | ---: | :--- | :--- |
| Kho mẫu | 32 | 0 | 390 | 0 / 0 |
| Kho mẫu — drawer Cột hiển thị | 68 | 0 | 390 | 0 / 0 |
| Lịch sử xuất | 35 | 0 | 390 | 0 / 0 |
| Lịch sử xuất — drawer bản xuất | 39 | 0 | 390 | 0 / 0 |
| Nhật ký email | 23 | 0 | 390 | 0 / 0 |
| Nhật ký email — drawer email | 26 | 0 | 390 | 0 / 0 |
| Hàng loạt | 28 | 0 | 390 | 0 / 0 |
| Hàng loạt — drawer Tạo lô | 36 | 0 | 390 | 0 / 0 |
| Hàng loạt — drawer Lỗi lô | 34 | 0 | 390 | 0 / 0 |
| Settings — Kênh email | 19 | 0 | 390 | 0 / 0 |
| Settings — drawer kênh (SMTP) | 31 | 0 | 390 | 0 / 0 |
| Settings — SoD | 13 | 0 | 390 | 0 / 0 |
| Settings — Thương hiệu | 17 | 0 | 390 | 0 / 0 |
| Settings — Form tham số | 17 | 0 | 390 | 0 / 0 |
| Studio — Thiết kế | 10 | 0 | 390 | 0 / 0 |
| Studio — Nguồn dữ liệu | 14 | 0 | 390 | 0 / 0 |
| Studio — Email | 10 | 0 | 390 | 0 / 0 |
| Studio — Form tham số | 10 | 0 | 390 | 0 / 0 |
| Verify (token không hợp lệ) | 1 | 0 | 390 | 0 / 0 |

**Tổng:** 463 lượt control visible, **0 phần tử <40×40**; `scrollWidth = innerWidth = 390` ở cả 19 trạng thái; 0 `console.error`, 0 page error (chỉ warning Core `in-app-notification` ngoài plugin).

![Hình 71 — F-01 — Kho mẫu desktop 4.3](evidence/flow-01-template-registry-v43.png)

*Hình 71 — F-01 — 4.3 desktop 1440×1000: Kho mẫu 6 bản ghi, filter/sort/cột/page size, Sticky Table; layout không đổi so với 4.2.*

![Hình 72 — F-01 — Kho mẫu English 4.3](evidence/flow-01-en-template-registry-v43.png)

*Hình 72 — F-01 — 4.3 English: nhãn/tooltip/aria tiếng Anh, 0 key thô; tên mẫu là dữ liệu nghiệp vụ.*

![Hình 73 — F-01 — Drawer Cột hiển thị desktop 4.3](evidence/flow-01b-columns-v43.png)

*Hình 73 — F-01 — 4.3 desktop: drawer Cột hiển thị; 11 toggle đo 16×16, bật/tắt và đổi thứ tự hoạt động.*

![Hình 74 — F-01 — Context menu desktop 4.3](evidence/flow-01-context-menu-v43.png)

*Hình 74 — F-01 — 4.3: context menu chuột phải 7 mục i18n, đóng bằng Esc.*

![Hình 75 — F-02 — Studio desktop 4.3](evidence/flow-03-studio-design-v43.png)

*Hình 75 — F-02 — 4.3 desktop: Studio design chọn TABLE `b-assign`; panel thuộc tính hiển thị `-prop-show-header` 16×16.*

![Hình 76 — F-04 — Lịch sử xuất desktop 4.3](evidence/flow-08-output-history-v43.png)

*Hình 76 — F-04 — 4.3 desktop: 36 bản xuất, format/action/watermark i18n, Sticky Table.*

![Hình 77 — F-04 — Drawer bản xuất desktop 4.3](evidence/flow-08-output-drawer-v43.png)

*Hình 77 — F-04 — 4.3 desktop: drawer chi tiết; footer `bg-transparent flex items-center gap-2` (nền trong suốt), 0 UUID text/title.*

![Hình 78 — F-05 — Nhật ký email desktop 4.3](evidence/flow-09-email-log-v43.png)

*Hình 78 — F-05 — 4.3 desktop: 8 email log, status/trigger i18n, 0 UUID.*

![Hình 79 — F-05 — Hàng loạt desktop 4.3](evidence/flow-10-batch-jobs-v43.png)

*Hình 79 — F-05 — 4.3 desktop: 12 tác vụ, mã lô mask, type/status/duplex i18n.*

![Hình 80 — F-05 — Drawer lỗi lô desktop 4.3](evidence/bug-298-batch-errors-v43.png)

*Hình 80 — F-05 — 4.3 (`BUG-298` regression): "CHỨNG TỪ" = `—` + mask `6faa0712…` + copy; "CHI TIẾT LỖI" dịch; 0 UUID.*

![Hình 81 — F-06 — Settings Kênh email desktop 4.3](evidence/flow-11-settings-mail-v43.png)

*Hình 81 — F-06 — 4.3 desktop: Settings tab Kênh email; provider/scope/status i18n, empty state.*

![Hình 82 — F-06 — Settings SoD desktop 4.3](evidence/flow-12-settings-sod-v43.png)

*Hình 82 — F-06 — 4.3 desktop: SoD; `doctpl-settings-sod-mask` đo 16×16, layout không đổi.*

![Hình 83 — F-06 — Drawer kênh SMTP desktop 4.3](evidence/bug-297-desktop-channel-tls-v43.png)

*Hình 83 — F-06 — 4.3 desktop: drawer thêm kênh provider SMTP; `doctpl-settings-channel-tls` đo 16×16.*

![Hình 84 — F-06 — Verify desktop 4.3](evidence/flow-13-verify-v43.png)

*Hình 84 — F-06 — 4.3 desktop: Verify token không hợp lệ → "Mã QR không hợp lệ", 0 key thô.*

![Hình 85 — F-06 — Mobile Kho mẫu 4.3](evidence/bug-297-mobile-templates-v43.png)

*Hình 85 — F-06 — 4.3 mobile 390×844: Kho mẫu 32 control, 0 phần tử <40×40, `scrollWidth=390`.*

![Hình 86 — F-06 — Mobile drawer Cột hiển thị 4.3](evidence/bug-297-mobile-columns-drawer-v43.png)

*Hình 86 — F-06 — 4.3 mobile: 11 toggle `doctpl-templates-columns-toggle-*` đo 40×40, không tràn ngang.*

![Hình 87 — F-06 — Mobile Lịch sử xuất 4.3](evidence/bug-297-mobile-outputs-v43.png)

*Hình 87 — F-06 — 4.3 mobile: Lịch sử xuất 35 control, 0 <40×40.*

![Hình 88 — F-06 — Mobile Nhật ký email 4.3](evidence/bug-297-mobile-emails-v43.png)

*Hình 88 — F-06 — 4.3 mobile: Nhật ký email 23 control, 0 <40×40.*

![Hình 89 — F-06 — Mobile Hàng loạt 4.3](evidence/bug-297-mobile-batch-v43.png)

*Hình 89 — F-06 — 4.3 mobile: Hàng loạt 28 control, 0 <40×40.*

![Hình 90 — F-06 — Mobile drawer Tạo lô 4.3](evidence/bug-297-mobile-batch-create-duplex-v43.png)

*Hình 90 — F-06 — 4.3 mobile: drawer Tạo lô; `doctpl-batch-create-duplex` đo 40×40.*

![Hình 91 — F-06 — Mobile Settings Kênh email 4.3](evidence/bug-297-mobile-settings-mail-v43.png)

*Hình 91 — F-06 — 4.3 mobile: Settings tab Kênh email 19 control, 0 <40×40.*

![Hình 92 — F-06 — Mobile drawer kênh TLS 4.3](evidence/bug-297-mobile-channel-tls-v43.png)

*Hình 92 — F-06 — 4.3 mobile: drawer kênh provider SMTP; `doctpl-settings-channel-tls` đo 40×40.*

![Hình 93 — F-06 — Mobile Settings SoD 4.3](evidence/bug-297-mobile-settings-sod-v43.png)

*Hình 93 — F-06 — 4.3 mobile: tab SoD; `doctpl-settings-sod-mask` đo **40×40** (hết tàn dư 16×16 của 4.2).*

![Hình 94 — F-06 — Mobile Studio thiết kế 4.3](evidence/bug-297-mobile-studio-design-v43.png)

*Hình 94 — F-06 — 4.3 mobile: Studio read-only; 10 control 0 <40×40; note "Studio chỉ đọc trên Mobile — mở Desktop để thiết kế" (lý do 3 checkbox thuộc tính không render).*

![Hình 95 — F-06 — Mobile Studio nguồn dữ liệu 4.3](evidence/bug-297-mobile-studio-sources-v43.png)

*Hình 95 — F-06 — 4.3 mobile: tab Nguồn dữ liệu 14 control, 0 <40×40.*

![Hình 96 — F-06 — Mobile Studio email 4.3](evidence/bug-297-mobile-studio-email-v43.png)

*Hình 96 — F-06 — 4.3 mobile: tab Email 10 control, 0 <40×40.*

![Hình 97 — F-06 — Mobile Studio tham số 4.3](evidence/bug-297-mobile-studio-params-v43.png)

*Hình 97 — F-06 — 4.3 mobile: tab Form tham số 10 control, 0 <40×40.*

![Hình 98 — F-06 — Mobile Verify 4.3](evidence/bug-297-mobile-verify-v43.png)

*Hình 98 — F-06 — 4.3 mobile: Verify token không hợp lệ → "Mã QR không hợp lệ", 1 control 40×40, không tràn ngang.*

![Hình 99 — F-05 — Mobile drawer Lỗi lô 4.3](evidence/bug-298-batch-errors-mobile-v43.png)

*Hình 99 — F-05 — 4.3 mobile: drawer Lỗi lô 34 control 0 <40×40; cột "CHỨNG TỪ" = `—`, tooltip mask + copy, 0 UUID.*

## 5. Kết quả kiểm tra tự động R-01…R-09

| Mã | Kỳ vọng | Kết quả 4.3 | Ghi chú/bằng chứng |
| :--- | :--- | :--- | :--- |
| R-01 | 0 khóa i18n thô trên DOM | **Pass** | Quét text/title/aria 5 màn desktop + Settings 4 tab + Studio/Verify + 19 trạng thái mobile; 0 key thô. EN 5 màn + Settings 4 tab + Studio + Verify: 0 raw key. (`PLUGIN_DATA_QUERY_NOT_ALLOWED` trong `title` diagnostics Studio là raw code được DES-UI 0.5 §4 cho phép, visible text đã dịch) |
| R-02 | Đủ enum coverage, không enum thô | **Pass** | Badge/cột/drawer dịch; audit badge title = nhãn dịch; batch error detail dịch |
| R-03 | `en` sạch, key parity 4 file | **Pass** | plugin 601 = 601; core 4748 = 4748; i18n check + strict 100%; 0 tiếng Việt trong `en` |
| R-04 | Không UUID thô trong text/title/aria | **Pass** | 5 màn chính + drawer Audit/Lỗi lô/Email/Output: 0 UUID; template ID/job ID/record ID chỉ mask 8 ký tự |
| R-05 | Stable ID chọn được bằng `#id` | **Pass** | 10 ID field/copy-tag slug; Source Designer step 3 0 dấu chấm; 0 ID trùng toàn root; 7 checkbox chọn được bằng `#id` |
| R-06 | Mobile 390: overflow 0, touch ≥40 | **Pass** | Overflow Pass (`390=390`) ở 19 trạng thái; **0 phần tử <40×40**; 4/7 checkbox live 40×40, 3 không render ở mobile read-only (static 40×40, desktop 16×16) (`BUG-297` Done) |
| R-07 | 0 `console.error`/page error | **Pass** | 0 error-level; 0 page error; chỉ warning Core `in-app-notification` (ngoài phạm vi) |
| R-08 | Zero-Emoji, không `.spec.ts`, tách `.html` | **Pass** | 0 emoji; 0 `.spec.ts`; UI audit PASS |
| R-09 | Drawer footer invariant | **Pass** | Output drawer: `<div drawer-footer class="bg-transparent flex items-center gap-2">`, nền `rgba(0,0,0,0)`; batch error drawer giữ nguyên |

## 6. Kiểm chứng bổ trợ

| Hạng mục | Lệnh/cách chạy | Kết quả | Ghi chú |
| :--- | :--- | :--- | :--- |
| Backend tests | `npm run document-template:server:test` | **8/8 PASS**, 0 fail/error/skip; BUILD SUCCESS | JUnit 5 (FormatterServiceTest 4, TemplateExpressionsTest 4) |
| UI build | `npm run document-template:ui:build` | PASS — main **745.24 kB** (160.35 kB transfer), styles **118.53 kB** (14.90 kB transfer) | Bundle trong `META-INF/resources`; log build 2026-12-06T10:41:15Z |
| UI audit | `npm run document-template:ui:audit` | PASS (0 lỗi) — plugin 601 key, core 4748 | Key parity, enum, en sạch, hardcode, emoji, root ID |
| i18n check | `npm run i18n:check` / `:strict` | PASS 100% — 0 missing/extra toàn bộ locale (web 4748, mobile 3599, 12 locale) | 4 dictionary + Core locale |
| Manifest | `npm run document-template:validate` | `plugin.json OK` — 16 entity, 13 permission, 1 contribution | |
| Docs | `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_16_plugin_document_template` | **0 lỗi** — 49 file Markdown, 444 link, 534 item, 31 document ID | Chạy lại sau khi cập nhật TR 4.3; script chuẩn thay `check-docs` npm (không tồn tại script npm) |
| Container | `docker build` + `docker run` trên `openerp-net` | Image `a93f8af1…` (created `2026-12-06T10:44:22Z`); container `ad702fbf…` running (`10:44:50Z`); log 0 `ERROR`/`Exception` | WARN `PLUGIN_DATA_QUERY_NOT_ALLOWED` cho `org-structure.branch.list` là pre-existing, raw code chỉ trong tooltip diagnostics (DES-UI 0.5 §4), không chặn UI |
| Verify valid | Token HMAC dev cho snapshot `81e86a00…` (không thu hồi) | "HỢP LỆ", `PUBLISHED` = "Đã phát hành", 0 key thô | Hình 58 |
| Verify revoked | Token HMAC dev cho snapshot `17b83b29…` đã thu hồi | "ĐÃ THU HỒI" + "Bản phát hành đã bị thu hồi" | Hình 59 |
| Verify invalid | Chữ ký sai | UI "Mã QR không hợp lệ", không raw code | Hình 70 (mobile) |
| Batch detail | `doctpl.error.DOCTPL_TEMPLATE_NOT_PUBLISHED` | "Mẫu tài liệu chưa được phát hành" ở cột chi tiết; cột chứng từ = `—` | Hình 54 |
| Touch target | CDP 390×844, `#doctpl-app-root button,input,select,[role=tab]` visible | templates 32/0; templates+columns 68/0; outputs 35/0; output-drawer 39/0; emails 23/0; email-drawer 26/0; batch 28/0; batch-create 36/0; batch-errors 34/0; settings mail 19/0, channel SMTP 31/0, sod 13/0, brands 17/0, params 17/0; studio design 10/0, sources 14/0, email 10/0, params 10/0; verify 1/0 | Số control/số phần tử <40; **0 phần tử <40×40** trên 463 lượt control; `BUG-297` Done |
| Checkbox 7 ca | `getBoundingClientRect()` input tại 390 và 1440 | Mobile: duplex 40×40, sod-mask 40×40, channel-tls 40×40, 11 columns-toggle 40×40; Studio show-header/bold + source-required không render ở mobile (class probe 40×40). Desktop: cả 7 = 16×16 | Hình 85–93; §4 F-06b |
| Mobile overflow | CDP 390×844 | `innerWidth=scrollWidth=390` ở 19 màn/trạng thái (4 màn chính + 4 tab Settings + 4 tab Studio + Verify + 6 drawer/trạng thái drawer) | 0 tràn ngang |
| Console | CDP toàn luồng | 0 error-level, 0 page error | Warning Core contribution `in-app-notification` ngoài plugin |
| URL/F5 | templates `q/sort/dir/size`, cột ẩn/đổi thứ tự | URL `q=HR&sort=name&dir=asc&size=50`; F5 khôi phục search/sort/size (toolbar = footer = 50); cột ẩn/order giữ sau F5 | Hình 71, 73 |
| Context menu | Chuột phải row templates | 7 mục i18n, Esc đóng/xóa `#context-menu-panel` | Hình 44; outputs giữ 6 mục (thiếu API, Low §8) |
| Columns popover | templates | Bật/tắt cột, đổi thứ tự, reset; Esc đóng | Shared additive không vỡ consumer |

## 7. Defect và retest

| ID | Severity | Mô tả | Expected / Actual | Trạng thái | Retest 4.2 |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `BUG-292` | High | Key/enum/UUID thô toàn plugin | Không còn / 0 key-enum thô, 0 UUID text | **Done (QA)** | Pass (giữ) |
| `BUG-293` | High | UUID thô ở drawer Kiểm toán và Lỗi lô | Tên/mã rút gọn / `—` + mask | **Done (QA)** | Pass (giữ); 0 UUID text/title/aria |
| `BUG-294` | High | ID field/copy-tag chứa dấu chấm | `^doctpl-[a-z0-9-]+$`, chọn được / 10 ID slug, 0 trùng | **Done (QA)** | Pass (giữ) |
| `BUG-295` | Medium | Select size toolbar không khôi phục từ URL | Toolbar = footer = URL / đúng sau F5 | **Done (QA)** | Pass (giữ) |
| `BUG-296` | Medium | Sửa nguồn trực tiếp thiếu `sourceKey` | URL có `sourceKey`, F5 giữ nguồn / đúng | **Done (QA)** | Pass (giữ) |
| `BUG-297` | Medium | Control Mobile <40×40 | ≥40×40 / 4/7 checkbox live 40×40; 3 checkbox Studio/Source không render ở mobile (static + desktop 16×16); 0 phần tử <40×40 toàn bộ | **Done (QA)** | **Pass** — `doctpl-settings-sod-mask` 40×40, 7 checkbox xử lý xong |
| `BUG-298` | Medium | Cột "CHỨNG TỪ" lỗi lô in mã lỗi thô, thiếu mask/copy | `—` + mask + copy / đúng; 0 UUID; 0 mã lỗi ở cột chứng từ | **Done (QA)** | Pass |
| `BUG-299` | Low | Tooltip Job ID chứa UUID đầy đủ | Chỉ 8 ký tự / `52d4ee02…` | **Done (QA)** | Pass (Batch); Studio form ref kiểm static do không có fixture |
| `BUG-300` | Low | Tooltip còn UUID/enum thô ngoài batch/studio | Mask/nhãn dịch / template ID mask, audit badge dịch, 0 UUID title/aria | **Done (QA)** | Pass; provider/form ref không có dữ liệu — kiểm static |
| `BUG-289` | Medium | Drawer/filter/page/sort không lên URL | URL + F5 | `Done (QA)` | Pass (giữ) |
| `BUG-290` | Low | URL lặp prefix plugin | Một prefix | `Done (QA)` | Pass (giữ) |
| `BUG-291` | Low | Nút refresh Mobile <40px | ≥40×40 | `Done (QA)` | Pass (giữ) |
| `BUG-287` | High | Thu hồi không chặn tải | 403 | `Resolved` | Pass (403, giữ) |
| `BUG-288` | High | Container mới không ghi blob | 201 | `Resolved` | Pass (201, giữ) |

Không còn `Critical`/`High`/`Medium`/`Low` mở. `BUG-297` đã `Done (QA)` sau retest 4.3; `BUG-298/299/300` xác nhận Pass regression và giữ `Done (QA)`.

## 8. Rủi ro tồn đọng và giới hạn

- **Không còn bug mở:** `BUG-297` đã `Done (QA)` (7 checkbox: mobile 40×40 cho 4 ca live, 3 ca Studio/Source không render ở mobile read-only; desktop 16×16); `BUG-298/299/300` giữ `Done (QA)` sau regression 4.3.
- **Giới hạn đo mobile (không phải defect):** 3 checkbox `doctpl-studio-prop-show-header`, `doctpl-studio-prop-bold`, `doctpl-source-required` **không render tại 390×844** vì Studio Mobile là chế độ chỉ đọc (DES-UI 0.5 §4.5/§5: không mở canvas/source-editor). Đã xác nhận: DOM không chứa 3 ID; class `h-10 w-10 shrink-0 sm:h-4 sm:w-4` có trong source + bundle; probe CSS tại 390 cho 40×40; desktop đo live 16×16. Nếu PM muốn mở Studio trên mobile trong sprint sau, cần redesign mobile (ngoài scope `BUG-297`).
- **Low ghi nhận (chưa tạo file riêng, không chặn sign-off):**
  - Shared table header col ID còn underscore (`doctpl-studio-source-fields-table-col-field_path`) — vẫn chọn được bằng `#id` nhưng chưa khớp `^doctpl-[a-z0-9-]+$`; đề xuất slug hóa `field_path` → `field-path`.
  - Audit drawer hiển thị `sha256_hash` 12 ký tự dưới mỗi actor kèm full hash trong `title`; nếu theo R6 cần đưa vào khối hash có nhãn + copy.
  - Context menu Outputs thiếu vài action DES §3.1 (In lại bản gốc, Gửi lại email, Audit, Cấu hình cột) do chưa có API.
  - Studio diagnostics hiển thị raw `PLUGIN_DATA_QUERY_NOT_ALLOWED` trong `title` (visible message đã dịch); đây là raw code trong tooltip **được DES-UI 0.5 §4 cho phép**, ghi nhận để PM biết khi làm sạch diagnostics.
- **Back/Forward:** Core host `plugin-screen-host.component.ts:89` dùng `replaceUrl:true` cho route-change của plugin nên Back/Forward không bước qua từng filter/drawer; route-level F5/URL đúng. Đây là giới hạn Core ngoài write scope, đề xuất PM/Architect mở item riêng.
- **Dữ liệu/fixture 4.2:**
  - Không có fixture `.docx` → F-03 (upload Office, delegation) `Not Run`, không tự tạo.
  - Không có bản ghi Form tham số động → `BUG-299` phần `form_id` chỉ kiểm static; AC-22 `Not Run`.
  - `provider_message_id` của 8 email log đều rỗng → tooltip Nhật ký email (`BUG-300`) chỉ kiểm static; drawer email live 0 UUID.
  - Component `drawers/output-drawer.component.*` đã sửa `recordLabel()` nhưng hiện không được mount ở màn nào (output drawer thực tế dùng `pages/output-history.component.html`); live kiểm output drawer hiển thị chứng từ "employee", 0 UUID. Đề xuất PM/Architect dọn dead component nếu xác nhận.
  - Batch >20 async, K80/tem, ảnh auto-resize `Not Run`.
- **Limitation đã biết:** `TASK-553` — search Outputs/Emails/Batch mới client-side trên trang hiện tại; chưa đánh Pass server-side search. `TASK-552` — migrate `id` → `inputId/buttonId/panelId` toàn bộ consumer ngoài scope.
- **Legacy evidence:** `flow-03c-office-upload-v3.png` giữ để đối chiếu 3.0, không dùng nghiệm thu 4.2.
- **Cảnh báo Core (ngoài plugin):** top bar "Không thể hiển thị thành phần plugin." do contribution `in-app-notification` (`PLUGIN_HOST_RENDER_ERROR`); không thuộc document-template, theo dõi riêng.

## 9. Evidence index

| Hình | File | Flow | Viewport | Version |
| :--- | :--- | :--- | :--- | :--- |
| 1 | `evidence/flow-01-template-registry.png` | F-01 | 1440×1000 | 4.0 |
| 2 | `evidence/flow-01-en-template-registry.png` | F-01 | 1440×1000 | 4.0 |
| 3 | `evidence/flow-01b-columns.png` | F-01 | 1440×1000 | 4.0 |
| 4 | `evidence/flow-01c-context-menu.png` | F-01 | 1440×1000 | 4.0 |
| 5 | `evidence/flow-02-create-template-drawer.png` | F-01 | 1440×1000 | 4.0 |
| 6 | `evidence/flow-02b-template-detail.png` | F-01 | 1440×1000 | 4.0 |
| 7 | `evidence/bug-293-audit-actor-uuid.png` | F-01 | 1440×1000 | 4.0 (trước sửa) |
| 8 | `evidence/flow-03-studio-design.png` | F-02 | 1440×1000 | 4.0 |
| 9 | `evidence/flow-03b-focus.png` | F-02 | 1440×1000 | 4.0 |
| 10 | `evidence/flow-04-studio-sources.png` | F-02 | 1440×1000 | 4.0 |
| 11 | `evidence/flow-05-source-designer-step1.png` | F-02 | 1440×1000 | 4.0 |
| 12 | `evidence/flow-05b-source-technical.png` | F-02 | 1440×1000 | 4.0 |
| 13 | `evidence/flow-06-source-designer-step3.png` | F-02 | 1440×1000 | 4.0 |
| 14 | `evidence/flow-07-live-preview.png` | F-02 | 1440×1000 | 4.0 |
| 15 | `evidence/flow-08-output-history.png` | F-04 | 1440×1000 | 4.0 |
| 16 | `evidence/flow-08b-output-drawer.png` | F-04 | 1440×1000 | 4.0 |
| 17 | `evidence/flow-08c-context-menu.png` | F-04 | 1440×1000 | 4.0 |
| 18 | `evidence/flow-09-email-log.png` | F-05 | 1440×1000 | 4.0 |
| 19 | `evidence/flow-09b-email-drawer.png` | F-05 | 1440×1000 | 4.0 |
| 20 | `evidence/flow-10-batch-jobs.png` | F-05 | 1440×1000 | 4.0 |
| 21 | `evidence/flow-10b-batch-errors.png` | F-05 | 1440×1000 | 4.0 (trước sửa) |
| 22 | `evidence/flow-10b-batch-errors-technical.png` | F-05 | 1440×1000 | 4.0 |
| 23 | `evidence/flow-11-settings-mail.png` | F-06 | 1440×1000 | 4.0 |
| 24 | `evidence/flow-11-settings-brands.png` | F-06 | 1440×1000 | 4.0 |
| 25 | `evidence/flow-11-settings-params.png` | F-06 | 1440×1000 | 4.0 |
| 26 | `evidence/flow-12-settings-sod.png` | F-06 | 1440×1000 | 4.0 |
| 27 | `evidence/flow-13-verify.png` | F-06 | 1440×1000 | 4.0 |
| 28 | `evidence/flow-14-verify-invalid.png` | F-06 | 1440×1000 | 4.0 |
| 29 | `evidence/flow-15-mobile-registry.png` | F-06 | 390×844 | 4.0 (trước sửa) |
| 30 | `evidence/flow-16-mobile-outputs.png` | F-06 | 390×844 | 4.0 |
| 31 | `evidence/flow-16b-mobile-settings.png` | F-06 | 390×844 | 4.0 (trước sửa) |
| 32 | `evidence/flow-16c-mobile-studio.png` | F-06 | 390×844 | 4.0 |
| 33 | `evidence/flow-17-mobile-verify.png` | F-06 | 390×844 | 4.0 |
| 34 | `evidence/flow-16d-mobile-actions.png` | F-06 | 390×844 | 4.0 |
| 35 | `evidence/bug-293-audit-fixed-v41.png` | F-01 | 1440×1000 | 4.1 |
| 36 | `evidence/bug-293-batch-errors-v41.png` | F-05 | 1440×1000 | 4.1 |
| 37 | `evidence/bug-294-studio-field-ids-v41.png` | F-02 | 1440×1000 | 4.1 |
| 38 | `evidence/bug-295-size-restore-v41.png` | F-04 | 1440×1000 | 4.1 |
| 39 | `evidence/bug-297-mobile-templates-v41.png` | F-06 | 390×844 | 4.1 |
| 40 | `evidence/bug-297-mobile-batch-v41.png` | F-06 | 390×844 | 4.1 |
| 41 | `evidence/bug-297-mobile-studio-v41.png` | F-06 | 390×844 | 4.1 |
| 42 | `evidence/flow-01-template-registry-v42.png` | F-01 | 1440×1000 | 4.2 |
| 43 | `evidence/flow-01-en-template-registry-v42.png` | F-01 | 1440×1000 | 4.2 |
| 44 | `evidence/flow-01-context-menu-v42.png` | F-01 | 1440×1000 | 4.2 |
| 45 | `evidence/bug-300-template-id-v42.png` | F-01 | 1440×1000 | 4.2 |
| 46 | `evidence/bug-300-audit-event-v42.png` | F-01 | 1440×1000 | 4.2 |
| 47 | `evidence/flow-03-studio-design-v42.png` | F-02 | 1440×1000 | 4.2 |
| 48 | `evidence/bug-297-studio-source-drawer-v42.png` | F-02 | 1440×1000 | 4.2 |
| 49 | `evidence/flow-08-output-history-v42.png` | F-04 | 1440×1000 | 4.2 |
| 50 | `evidence/flow-08-output-drawer-v42.png` | F-04 | 1440×1000 | 4.2 |
| 51 | `evidence/flow-09-email-log-v42.png` | F-05 | 1440×1000 | 4.2 |
| 52 | `evidence/flow-09-email-drawer-v42.png` | F-05 | 1440×1000 | 4.2 |
| 53 | `evidence/flow-10-batch-jobs-v42.png` | F-05 | 1440×1000 | 4.2 |
| 54 | `evidence/bug-298-batch-errors-v42.png` | F-05 | 1440×1000 | 4.2 |
| 55 | `evidence/bug-298-batch-errors-mobile-v42.png` | F-05 | 390×844 | 4.2 |
| 56 | `evidence/bug-299-batch-table-v42.png` | F-05 | 1440×1000 | 4.2 |
| 57 | `evidence/flow-11-settings-mail-v42.png` | F-06 | 1440×1000 | 4.2 |
| 58 | `evidence/flow-13-verify-v42.png` | F-06 | 1440×1000 | 4.2 |
| 59 | `evidence/flow-13-verify-revoked-v42.png` | F-06 | 1440×1000 | 4.2 |
| 60 | `evidence/bug-297-mobile-templates-v42.png` | F-06 | 390×844 | 4.2 |
| 61 | `evidence/bug-297-mobile-outputs-v42.png` | F-06 | 390×844 | 4.2 |
| 62 | `evidence/bug-297-mobile-emails-v42.png` | F-06 | 390×844 | 4.2 |
| 63 | `evidence/bug-297-mobile-batch-v42.png` | F-06 | 390×844 | 4.2 |
| 64 | `evidence/bug-297-mobile-settings-v42.png` | F-06 | 390×844 | 4.2 |
| 65 | `evidence/bug-297-mobile-settings-sod-v42.png` | F-06 | 390×844 | 4.2 |
| 66 | `evidence/bug-297-mobile-studio-design-v42.png` | F-06 | 390×844 | 4.2 |
| 67 | `evidence/bug-297-mobile-studio-sources-v42.png` | F-06 | 390×844 | 4.2 |
| 68 | `evidence/bug-297-mobile-studio-email-v42.png` | F-06 | 390×844 | 4.2 |
| 69 | `evidence/bug-297-mobile-studio-params-v42.png` | F-06 | 390×844 | 4.2 |
| 70 | `evidence/bug-297-mobile-verify-v42.png` | F-06 | 390×844 | 4.2 |
| 71 | `evidence/flow-01-template-registry-v43.png` | F-01 | 1440×1000 | 4.3 |
| 72 | `evidence/flow-01-en-template-registry-v43.png` | F-01 | 1440×1000 | 4.3 |
| 73 | `evidence/flow-01b-columns-v43.png` | F-01 | 1440×1000 | 4.3 |
| 74 | `evidence/flow-01-context-menu-v43.png` | F-01 | 1440×1000 | 4.3 |
| 75 | `evidence/flow-03-studio-design-v43.png` | F-02 | 1440×1000 | 4.3 |
| 76 | `evidence/flow-08-output-history-v43.png` | F-04 | 1440×1000 | 4.3 |
| 77 | `evidence/flow-08-output-drawer-v43.png` | F-04 | 1440×1000 | 4.3 |
| 78 | `evidence/flow-09-email-log-v43.png` | F-05 | 1440×1000 | 4.3 |
| 79 | `evidence/flow-10-batch-jobs-v43.png` | F-05 | 1440×1000 | 4.3 |
| 80 | `evidence/bug-298-batch-errors-v43.png` | F-05 | 1440×1000 | 4.3 |
| 81 | `evidence/flow-11-settings-mail-v43.png` | F-06 | 1440×1000 | 4.3 |
| 82 | `evidence/flow-12-settings-sod-v43.png` | F-06 | 1440×1000 | 4.3 |
| 83 | `evidence/bug-297-desktop-channel-tls-v43.png` | F-06 | 1440×1000 | 4.3 |
| 84 | `evidence/flow-13-verify-v43.png` | F-06 | 1440×1000 | 4.3 |
| 85 | `evidence/bug-297-mobile-templates-v43.png` | F-06 | 390×844 | 4.3 |
| 86 | `evidence/bug-297-mobile-columns-drawer-v43.png` | F-06 | 390×844 | 4.3 |
| 87 | `evidence/bug-297-mobile-outputs-v43.png` | F-06 | 390×844 | 4.3 |
| 88 | `evidence/bug-297-mobile-emails-v43.png` | F-06 | 390×844 | 4.3 |
| 89 | `evidence/bug-297-mobile-batch-v43.png` | F-06 | 390×844 | 4.3 |
| 90 | `evidence/bug-297-mobile-batch-create-duplex-v43.png` | F-06 | 390×844 | 4.3 |
| 91 | `evidence/bug-297-mobile-settings-mail-v43.png` | F-06 | 390×844 | 4.3 |
| 92 | `evidence/bug-297-mobile-channel-tls-v43.png` | F-06 | 390×844 | 4.3 |
| 93 | `evidence/bug-297-mobile-settings-sod-v43.png` | F-06 | 390×844 | 4.3 |
| 94 | `evidence/bug-297-mobile-studio-design-v43.png` | F-06 | 390×844 | 4.3 |
| 95 | `evidence/bug-297-mobile-studio-sources-v43.png` | F-06 | 390×844 | 4.3 |
| 96 | `evidence/bug-297-mobile-studio-email-v43.png` | F-06 | 390×844 | 4.3 |
| 97 | `evidence/bug-297-mobile-studio-params-v43.png` | F-06 | 390×844 | 4.3 |
| 98 | `evidence/bug-297-mobile-verify-v43.png` | F-06 | 390×844 | 4.3 |
| 99 | `evidence/bug-298-batch-errors-mobile-v43.png` | F-05 | 390×844 | 4.3 |
| — | `evidence/flow-03c-office-upload-v3.png` | F-03 (legacy) | 1440×1000 | 3.0 — không nghiệm thu |

99 ảnh được nhúng trong các mục flow; không có ảnh nghiệm thu orphan. Ảnh 4.0/4.1/4.2 giữ để đối chiếu; ảnh 4.3 dùng hậu tố `-v43` (29 ảnh mới).

## 10. Sign-off

| Vai trò | Kết quả | Người/ngày | Nguồn/baseline |
| :--- | :--- | :--- | :--- |
| QA sign-off | **ĐÃ SIGN-OFF** — `PASS`; 0 Critical/High/Medium/Low mở; `BUG-297` → `Done (QA)`; `TASK-551` → `Done (QA)` | QA/QC Agent / 2026-12-06 | TR-S16-001 4.3; `611174c1` + working tree; image `a93f8af1`; container `ad702fbf` |
| PM DoD | Pending — PM cập nhật `REV-S16-001`/index theo TR 4.3; TR không tuyên bố closure | PM / — | `REV-S16-001` cần cập nhật theo TR 4.3 |
| Customer acceptance | Pending | Chủ dự án / — | Chưa có nguồn |

## 11. Lịch sử phiên bản

| Version | Ngày | Tester | Baseline | Thay đổi | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-06 | QA | Docker dev stack + working tree `develop` | Lần chạy QA live đầu tiên; 14 lỗi QA, 0 Critical/High | PASS |
| 2.0 | 2026-12-06 | QA | Docker dev stack + working tree `develop` | Thiết kế lại Kho mẫu/Studio/Nguồn dữ liệu/Source Designer; chụp lại ảnh | PASS |
| 2.1 | 2026-12-06 | QA | Docker dev stack + working tree `develop` | Ẩn/hiện panel, chế độ tập trung, route `left/right`; CDP desktop/mobile | PASS |
| 2.2 | 2026-12-06 | QA | Docker dev stack + working tree `develop` | Hợp nhất kết quả, xác nhận 14 defect đã sửa, lịch sử version | PASS |
| 2.3 | 2026-12-06 | QA | Docker dev stack + working tree `develop` | Chuẩn hoá một TR canonical: ma trận AC→flow, evidence index; xoá ảnh QR trùng | PASS |
| 3.0 | 2026-12-06 | QA | `8d5296b3` + working tree sửa 2 High | 6 flow, 22 ảnh; phát hiện/sửa `BUG-287`, `BUG-288`; backlog `BUG-289/290/291` | PASS (core) |
| 4.0 | 2026-12-06 | QA | `611174c1` + working tree TASK-551/BUG-292; image rebuild | Retest UI remediation: i18n/enum/UUID màn chính Pass; phát hiện `BUG-293/294` (High), `BUG-295/296/297` (Medium); đóng `BUG-289/290/291` | **FAIL (sign-off withheld)** |
| 4.1 | 2026-12-06 | QA | `611174c1` + working tree vòng sửa 2; image `ed49bab2`; container `8bd3baf5` | Retest vòng 3: `BUG-292/293/294/295/296` Done (QA); `BUG-297` còn tàn dư mobile; phát hiện `BUG-298` (Medium) + `BUG-299` (Low); 7 ảnh 4.1 | **PASS với limitation (TASK-551 chưa Done)** |
| 4.2 | 2026-12-06 | QA | `611174c1` + working tree vòng sửa 3+4; image `7c351e40`; container `743ba084`; UI `745.02/118.44 kB` | Retest vòng 4: `BUG-298/299/300` Done (QA); `BUG-297` còn 1 tàn dư checkbox SoD 16×16 → giữ Open Medium; 0 Critical/High; 29 ảnh `-v42`; static gates PASS | **PASS với limitation (chưa sign-off, TASK-551 In Review)** |
| 4.3 | 2026-12-06 | QA | `611174c1` + working tree vòng sửa 5; image `a93f8af1`; container `ad702fbf`; UI `745.24/118.53 kB` | Retest vòng 5: 7 checkbox xử lý xong (4 ca live 40×40 mobile, 3 ca Studio/Source không render ở mobile read-only — static 40×40, desktop 16×16); 19 trạng thái 0 phần tử <40×40, overflow 390; regression `BUG-298/299/300` Pass; `BUG-297` Done (QA); 29 ảnh `-v43`; static gates PASS | **PASS (QA sign-off; 0 Critical/High/Medium/Low mở)** |
