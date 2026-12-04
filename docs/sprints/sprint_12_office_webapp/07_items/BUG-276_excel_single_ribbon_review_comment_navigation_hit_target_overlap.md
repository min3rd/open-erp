# BUG-276: Single-Line Excel — icon "Bình luận sau" phủ lên nút "Bình luận trước" (hit-target sai)

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-276` |
| **Sprint** | Sprint 12 — `office-webapp` |
| **Loại** | UI / Hit-target regression |
| **Mức độ** | `High` |
| **Trạng thái** | ✅ `Resolved` — QA xác nhận `2026-12-03` (sweep 0 finding, probe hit=true) |
| **Owner** | Developer Agent |
| **Bằng chứng** | [TR-S12-014](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md), `evidence/excel-full-qa-report.json`, `evidence/excel-review-hit-probe.log`, `scripts/qa-excel-review-hit-probe.mjs` |

---

## 1. Môi trường

- Edge headless CDP, viewport `1280×800`, Excel Web, ribbon **Single-Line**, tab **Xem lại**.
- File `sample-cf-dv.xlsx`, không bật bảo vệ sheet.

## 2. Các bước tái lập

1. Mở Excel WebApp, mở `sample-cf-dv.xlsx`.
2. Chuyển ribbon sang **Single-Line**.
3. Chọn tab **Xem lại**.
4. Bấm **Hiện bình luận** (mở pane bình luận).
5. Đo hit-test tại tâm nút **Bình luận trước** (`x≈151, y≈103`).

## 3. Kết quả thực tế

- Nút **Bình luận trước** có `getBoundingClientRect = x 139–163`.
- `document.elementFromPoint(151,103)` trả về **SVG icon** của nút **Bình luận sau**.
- Icon của nút "Bình luận sau" có rect `x 135–151` dù button cha rect `x 165–189`; icon vẽ lấn trái ~30 px và phủ lên nút trước.
- Hệ quả: click vào vùng trung tâm nút "Bình luận trước" có thể kích hoạt nhầm nút "Bình luận sau".

## 4. Kỳ vọng

- Mỗi nút chỉ nhận click trong rect của chính nó; icon không vẽ/hit-test ra ngoài button cha.
- `elementFromPoint` tại tâm "Bình luận trước" phải trả về chính nút đó.

## 5. Phạm vi ảnh hưởng

- Excel Single-Line ribbon, tab Xem lại, cặp nút điều hướng bình luận.
- Các cặp nút compact cùng `op-rb-stack` có thể bị tương tự; cần kiểm tra bằng QA sweep.

## 6. Nguyên nhân & cách sửa

- Nguyên nhân: rule `.op-ribbon-single .op-rb-label { display: inline }` vẫn hiện label trong nút `.op-rb-compact` rộng 24px. Nội dung 53px bị căn giữa và tràn sang trái ~30px, icon của nút sau phủ lên nút trước.
- Sửa: thêm rule `.op-ribbon-excel.op-ribbon-single .op-rb-compact > .op-rb-label { display: none; }` trong `styles.css`, giữ icon trong đúng hit box 24px.
- Xác nhận: `qa-excel-review-hit-probe.mjs` → `hit=true`, `ok=true`; `qa-excel-full-ui-audit --phase=ribbon_sweep` → `findings=0`; layout audit + visual regression 12/12 drift 0,00%.

## 7. Hướng điều tra đề xuất (đã đóng)

- Đã kiểm tra CSS `.op-rb-stack` / `.op-rb-compact` / `.op-rb-icon`; nguyên nhân là label tràn, không phải duplicate DOM.
- Đã bổ sung assertion hit-test vào `qa-excel-full-ui-audit.mjs` (đã có) và chạy lại sau khi sửa.

## 8. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-03 | Ghi nhận từ QA hồi quy `TR-S12-014` | QA Agent |
| 1.0 | 2026-12-03 | Resolved: ẩn label trong compact single-line, xác nhận hit-test/sweep/layout/visual | QA/Developer |
