# BUG-282: Table Style gallery Word resolve nhầm preset legacy và 60 lệnh bị audit báo thiếu dispatch

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-282` |
| **Sprint** | Sprint 12 — `office-webapp` |
| **Loại** | UI / Word table style |
| **Mức độ** | `Low` — sai trạng thái chọn gallery, không mất dữ liệu |
| **Trạng thái** | ✅ `Resolved` — sửa & retest `2026-12-04` |
| **Owner** | Developer Agent |
| **Bằng chứng** | `npm run office:test` **671/671**; `word-command-audit.json` 0 missing dispatch; `word-command-audit.json` 343 key i18n, 0 missing |

---

## 1. Hiện tượng

1. `tableStylePresetOf()` ưu tiên bảng alias legacy (`TABLE_STYLE_IDS`) hơn preset gallery import từ Word. Vì `mediumShadingAccent1` và `mediumShading1Accent1` cùng trỏ tới `MediumShading1-Accent1`, bảng vừa áp style bị resolve về preset legacy → gallery không hiển thị đúng mục đang chọn.
2. `audit-word-commands.mts` chỉ nhận diện lệnh qua `case '...'` literal; 60 lệnh `tableStyleWord…AccentN` được dispatch bằng regex ở đầu `runWordCommand()` nên bị báo `missing_dispatch` sai, làm audit exit `1`.

## 2. Bản sửa

- Đảo thứ tự map: preset gallery stock thắng alias legacy khi cùng style id.
- Audit mô phỏng đúng regex dispatch và đối chiếu preset với `WORD_ACCENT_TABLE_PRESETS`; report còn **0 missing dispatch**.
- Thêm smoke test áp **toàn bộ 60 preset** gallery, kiểm tra `applyTableStyle` trả `true` và `tableStylePresetOf` resolve đúng preset.

## 3. Kiểm chứng

- `npm run office:test`: **671/671** PASS, gồm `word table gallery applies every imported style` **60/60**.
- `node .tmp/audit-word.mjs` (audit-word-commands): 309 item, 252 dispatched command, **0 missing_dispatch**, `missing_vi/en = []`, exit `0`.

## 4. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-04 | Sửa thứ tự resolve preset; audit nhận regex dispatch; smoke 60/60 preset | Developer + QA/QC |
