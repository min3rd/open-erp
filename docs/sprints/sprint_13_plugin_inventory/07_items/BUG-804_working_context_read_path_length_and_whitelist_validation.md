# [BUG-804] Đọc working context không kiểm tra độ dài/section whitelist: envelope >2048 bytes vẫn được áp dụng và lần ghi sau không ghi đè được; section lạ còn sót sau khi ghi

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-804 / Bug bảo mật/an toàn lưu trữ working context (P0 AC-02(c)) / Sprint 13 — follow-up 5 (2026-12-21) |
| Severity / trạng thái | **Medium** / **Verified — Done** (owner `sdlc-developer`; QA phát hiện TR 8.10; sửa xong 2026-12-22; QA retest TR 8.11 §30 ngày 2026-12-22 — Pass thật) |
| Reporter / owner-agent | `sdlc-qa` (HANDOFF-S13-FOLLOWUP5-QA 0.3, localStorage/security); đề nghị `sdlc-developer` sửa `src/frontend/shared/utils/working-context.ts` |
| AC / flow / mức | `AC-S13-006-02`(c) "schema/version/độ dài validate khi đọc; dữ liệu hỏng/sai schema ... → degrade im lặng"; "localStorage chỉ chứa whitelist"; DES-UI-S13-005 §8.4 "sửa value thành JSON lỗi/sai `v`/field lạ/quá dài → tải lại màn ... dùng URL/mặc định, lần ghi sau ghi đè schema hợp lệ" · **Medium** (chỉ phát sinh khi localStorage bị sửa/quá kích thước — writer bình thường luôn ≤2048; có workaround xóa key; nhưng vi phạm trực tiếp điều khoản validate khi đọc và làm hỏng vĩnh viễn việc lưu ngữ cảnh) |
| Cập nhật / input version | 2026-12-22 / [TR-S13-001 8.11 §30](../08_testing/01_TR-S13-001_inventory_acceptance.md) · [TR-S13-001 8.10 §29](../08_testing/01_TR-S13-001_inventory_acceptance.md) · DES-UI-S13-005 0.1 |
| depends_on / blocks / parent | parent: [FEAT-87](./FEAT-87_context_continuity_minimal_actions.md); liên quan `TASK-796` |

## 1. Hiện tượng (đo thật, admin, tenant T1)

Key `openerp.ctx.v1.inventory.<T1>.<adminUserId>`. Các ca đặt trước localStorage bằng script (mô phỏng dữ liệu hỏng/bị sửa) rồi mở `/settings/apps/inventory/stock`:

- **Envelope > 2048 bytes vẫn được đọc và áp dụng:**
  - Đặt `{"v":1,"sections":{"context":{"warehouseCode":"QA4-W1"},"junk":{"blob":"XXXX…(3000 ký tự)"}}}` (3076 bytes).
  - Mở màn stock: URL thành `/settings/apps/inventory/stock?warehouse=QA4-W1`, picker = `QA4-W1`, chip `QA4-W1 - Kho QA4 W1 (NONE)` → **không** bị bỏ qua về mặc định/ALL như AC-02(c) yêu cầu.
  - Sau đó chọn kho `QA4-W2` trên UI: URL/UI đổi sang W2 nhưng **localStorage không đổi** — vẫn `stored: "QA4-W1"`, `bytes: 3076`, `hasJunk: true`. Nguyên nhân: `writeWorkingContextSection` đọc envelope cũ (còn section `junk` 3KB) rồi merge → chuỗi > 2048 → trả `false` im lặng. Từ đây mọi thay đổi ngữ cảnh không bao giờ được lưu nữa (kẹt vĩnh viễn ở giá trị cũ).
- **Section lạ còn sót sau khi ghi schema hợp lệ:**
  - Đặt `{"v":1,"sections":{"context":{"warehouseCode":"QA4-W1","token":"x","search":"secret","qty":5},"evil":{"a":"b"}}}` → mở màn, chọn `QA4-W2`. Kết quả lưu: `{"v":1,"sections":{"context":{"warehouseCode":"QA4-W2"},"evil":{"a":"b"}}}` — field lạ trong `context` bị loại (đạt), nhưng section `evil` được giữ nguyên (không whitelist section khi đọc/merge).
- **Đối chứng đạt:** JSON hỏng, sai `v` (v2), `warehouseCode` chứa `<script>` (không áp dụng, hiển thị ALL, 0 console.error), storage bị chặn (nút/UI vẫn chạy, 0 console.error) — tất cả Pass.

## 2. Kết quả mong đợi

- Đọc envelope phải kiểm tra: `v === 1`, `sections` là object, **tổng độ dài UTF-8 ≤ 2048 bytes**, section/field thuộc whitelist; envelope quá dài/sai schema bị coi là hỏng → bỏ qua, fallback `Tất cả kho`, không `console.error`.
- Khi ghi sau đó, envelope hợp lệ mới (≤2048) phải ghi đè được (kể cả trường hợp key cũ đang quá dài) và không giữ section lạ như `evil`.
- Giữ nguyên hành vi các ca đối chứng đạt và giới hạn 2048 bytes khi ghi.

## 3. Bước tái hiện & evidence

1. (Admin) mở devtools/script, set key `openerp.ctx.v1.inventory.<T1>.<adminUserId>` = envelope 3076 bytes như trên (có `context.warehouseCode=QA4-W1` + `junk.blob` dài).
2. Mở `/settings/apps/inventory/stock` → quan sát URL/picker áp dụng A; chọn `QA4-W2` → đọc lại localStorage thấy vẫn A/3076 bytes (ghi thất bại âm thầm).
3. Lặp lại với envelope có field lạ `token/search/qty` + section `evil` → chọn B → localStorage còn `evil`.
4. Đối chứng: JSON hỏng / `v:2` / `<script>` / storage bị chặn → fallback ALL, 0 console.error.

- Evidence: `08_testing/evidence/followup5-2026-12-21/data/url-first-security.json` — checks `storage.oversized_envelope_ignored` (`st.url = /settings/apps/inventory/stock?warehouse=QA4-W1`, `picker=QA4-W1`, `afterSelectB: {bytes: 3076, stored: "QA4-W1", hasJunk: true}`), `storage.unknown_fields_sanitized_then_rewrite_clean` (`env.sections` còn `evil`), đối chứng `storage.corrupt_json_fallback_all`, `storage.wrong_version_v2_ignored`, `storage.unsafe_warehouse_code_dropped`, `storage.storage_blocked_ui_works_no_console`.

## 4. Phân tích kỹ thuật gợi ý (QA đọc code, không sửa)

- `src/frontend/shared/utils/working-context.ts`: `WORKING_CONTEXT_MAX_BYTES = 2048` chỉ được kiểm tra trong `writeWorkingContextSection` (dòng ~221) và `clearWorkingContextSection`; `parseEnvelope` (dòng ~101–133) không kiểm tra độ dài chuỗi gốc, không giới hạn tên section theo whitelist (chỉ giới hạn số section ≤ 12).
- `writeWorkingContextSection` merge `{ ...existing }` gồm cả section lạ; envelope cũ quá dài làm mọi lần ghi sau vượt 2048 → `return false` âm thầm (UI không biết).
- Đề xuất: validate `utf8ByteLength(raw) <= WORKING_CONTEXT_MAX_BYTES` trong `parseEnvelope`/read; chỉ chấp nhận section thuộc whitelist scope (hoặc truyền danh sách section hợp lệ) và bỏ section lạ khi merge; khi ghi nếu key hiện tại hỏng/quá dài thì ghi đè bằng envelope mới sạch thay vì từ chối.

## 5. Lịch sử

| Phiên bản | Ngày | Người cập nhật | Trạng thái | Nội dung |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-21 | `sdlc-qa` | **Open** | QA follow-up 5: envelope >2048 bytes vẫn được áp dụng và khoá việc ghi sau; section lạ `evil` còn sót sau ghi; các ca hỏng/sai version/unsafe/blocked đạt; evidence JSON |
| 0.2 | 2026-12-22 | `sdlc-developer` | **Fixed — chờ QA retest** | Validate byte cap ≤2048 + whitelist section/field khi đọc/ghi, ghi đè envelope sạch; smoke Dev oversized/evil/corrupt/v2/unsafe Pass; chờ QA retest TR 8.11 |
| 0.3 | 2026-12-22 | `sdlc-qa` | **Verified — Done** | QA retest TR 8.11 §30 trên bundle served 5B: envelope 3076 B bị bỏ qua → fallback ALL + rewrite sạch 57 B; evil/unknown fields bị loại khi ghi lại; corrupt/v2/unsafe/blocked fallback ALL; 9/9 check Pass |

## 6. Fix Dev (2026-12-22) — Fixed, chờ QA retest

- **Nguyên nhân:** `parseEnvelope`/đọc working context chỉ kiểm `v===1` và `sections` là object, không kiểm tổng UTF-8 ≤ 2048 bytes, không giới hạn section/field theo whitelist scope; `writeWorkingContextSection` merge lại section lạ (`evil`/`junk`) nên envelope cũ >2048 làm mọi lần ghi sau bị từ chối âm thầm.
- **Sửa:** thêm `SCOPE_WHITELIST` section/field theo từng scope (`inventory`, `attendance`, `catalog`, `doctpl`, `employee`, `core-settings`); `parseEnvelope`/read bỏ envelope quá 2048 bytes UTF-8 hoặc sai schema, lọc bỏ section/field ngoài whitelist; write lọc lại whitelist, bỏ section lạ và ghi đè envelope hỏng/quá dài bằng envelope v1 sạch ≤2048; giữ giới hạn 2048 khi ghi và các ca đối chứng.
- **File:** `src/frontend/shared/utils/working-context.ts`.
- **Kiểm chứng Dev (Playwright/Chromium trên bundle served, không phải QA Pass):** envelope 3076 bytes có `junk.blob` bị bỏ qua → `/stock` fallback `Tất cả kho`, chọn `QA4-W2` ghi đè 57 bytes sạch; envelope có `evil` + field lạ `token/search/qty` → áp `QA4-W1` đúng, chọn `QA4-W2` ghi đè chỉ còn `sections.context.warehouseCode`; JSON hỏng/v2/`<script>` fallback ALL, 0 `console.error`/`pageerror`. Chi tiết: `00_HANDOFF-S13-FOLLOWUP5B-DEV.md` 0.2 §6.5.

## 7. QA retest (TR-S13-001 8.11 §30 — 2026-12-22) — Verified — Done

- **Kết quả:** **Pass 9/9** — `data/bug-804.json`, bổ sung `data/url-first-security.json` (`storage.*`); ảnh Hình 30-39..30-40 (`f03-bug804-storage/1440x1000/01-oversized-envelope-ignored-fallback-all.png`, `02-evil-envelope-applied-A-before-rewrite.png`).
- **Đo thực:** envelope 3076 B (> 2048) bị **bỏ qua** → `/stock` URL sạch, picker rỗng, chip "Tất cả kho", stored còn 3076 B, 0 console; chọn `QA4-W2` ghi đè sạch **57 B** `{"v":1,"sections":{"context":{"warehouseCode":"QA4-W2"}}}` (sections `["context"]`, 0 junk); envelope có `evil` + field lạ: chỉ áp A an toàn (`?warehouse=QA4-W1`, picker/chip A, 0 console), rewrite sau đó sạch 57 B (evil/unknown bị loại, chỉ còn `warehouseCode`); JSON hỏng, `v:2`, unsafe `<script>alert(1)</script>` → fallback ALL, key bị xóa (`after:null`), 0 console; storage bị chặn → UI chạy bằng URL (`?warehouse=QA4-W1`, chip A), 0 key, 0 console.
