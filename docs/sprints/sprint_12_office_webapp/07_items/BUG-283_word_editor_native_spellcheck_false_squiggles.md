# BUG-283: Word editor bật spellcheck native của trình duyệt — gạch đỏ từ tiếng Việt đúng

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-283` |
| **Sprint** | Sprint 12 — `office-webapp` |
| **Loại** | UI / Proofing |
| **Mức độ** | `Medium` — hiển thị sai lỗi chính tả trên văn bản đúng, khác Office Web |
| **Trạng thái** | ✅ `Resolved` — sửa & retest `2026-12-04` |
| **Owner** | Developer Agent |
| **Bằng chứng** | `word-web-365-parity-report.json` (`urlHydrateCheck.nativeSpellcheck = "false"`), `word-web-365-home-light.png`, `qa-word-authoring-e2e.mjs` PASS |

---

## 1. Hiện tượng

`.op-word-stage` là `contenteditable` nhưng không đặt `spellcheck`, nên Edge bật spellcheck native và gạch đỏ các từ tiếng Việt hợp lệ ("Hạng mục", "Hoàn thành"…) vì máy không có từ điển VI. Office Web dùng proofing riêng, không vẽ gạch native.

App đã có lớp proofing riêng (`CSS.highlights` `op-spell-error` / `op-grammar-error`) nên gạch native là trùng lặp và sai.

## 2. Bản sửa

- Thêm `spellcheck="false"` cho `.op-word-stage`, header edit và footer edit.
- QA parity bổ sung assertion `nativeSpellcheck === "false"` và `shellDark === true` khi `?dark=1`.

## 3. Kiểm chứng

- `qa-word-web-365-parity.mjs`: exit `0`; `urlHydrateCheck = { dark: true, shellDark: true, nativeSpellcheck: "false" }`; 0 console/page error.
- `qa-word-authoring-e2e.mjs`: exit `0`, `COM_OK=True paras=14 tables=1`.
- Ảnh `word-web-365-home-light.png` không còn gạch đỏ dưới các từ tiếng Việt đúng.

## 4. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-04 | Tắt native spellcheck trên stage/header/footer; parity assert bổ sung | Developer + QA/QC |
