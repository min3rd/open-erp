# BUG-255: Thước (ruler) khó đọc và không bám trang — nhãn số mờ, nút "L" không rõ nghĩa, thanh thước phủ toàn bộ editor

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-255` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug (Hiển thị / Editor chrome) |
| **Mức độ** | `Medium` |
| **Trạng thái** | `Resolved` (QA ký `2026-11-30`, xem kết luận cuối tài liệu) |
| **Phụ thuộc** | — |
| **Owner** | Frontend Developer Agent |
| **Người báo cáo** | QA Agent (`2026-11-29`, QA thị giác) |
| **Bằng chứng** | `08_testing/evidence/visual/ribbon/home-classic-1440.png`, `.../ribbon/layout-classic-1024.png`, `word-visual-qa-report.json` → `phases.inspect.{ruler,page,tabtypes}` |

## 1. Mô tả lỗi & Tác động

- `.op-word-ruler-bar` có rect **0..1440 × 18 px** trong khi trang `.op-word-page` là **312..1128** → thanh thước trải hết editor thay vì bám bề rộng trang/vùng soạn thảo (Word: thước đúng bằng vùng text của trang).
- Nhãn số 1..7 và các vạch chia dùng màu xám nhạt trên nền `#f3f2f1`, rất khó đọc ở 1440 và gần như mất khi zoom 100% trên màn hình thường.
- Nút `.op-word-ruler-tabtype` 16×16 ở đầu thước chỉ hiển thị một glyph "L" không có tooltip rõ nghĩa → người dùng không biết đây là bộ chọn loại tab.

## 2. Các bước tái hiện

1. 1440×900, mở tài liệu, bật thước (tab Xem ▸ Thước nếu chưa bật).
2. So sánh `rect(.op-word-ruler-bar)` với `rect(.op-word-page)`.
3. Đọc nhãn số trên thước và rê chuột vào nút "L" ở đầu thước.

## 3. Kết quả mong đợi

- Thanh thước bám đúng vùng text của trang (bằng `page width - margins`), khi thu nhỏ cửa sổ vẫn thẳng hàng với trang.
- Nhãn/vạch thước tương phản ≥ 3:1 (đồ hoạ) và ≥ 4.5:1 (chữ số).
- Nút chọn loại tab có icon ngữ nghĩa + `title`/tooltip i18n.

## 4. Nguyên nhân gốc

`.op-word-ruler-bar` là phần tử full-width trong `.op-word-canvas-col`; các mốc chia được vẽ bằng `padding` cố định, không tính theo `getBoundingClientRect()` của trang (hàm `scheduleRulerAlign()` chỉ canh lại sau resize, không set bề rộng theo trang).

## 5. Hướng sửa đề xuất

- Set `width` + `margin-left` của thước theo rect trang (đã có `scheduleRulerAlign()` — bổ sung đo bề rộng/mép trang).
- Tăng tương phản vạch/nhãn, thêm tooltip cho nút loại tab.

## 6. Acceptance Criteria

- [ ] `rect(.op-word-ruler-bar).left ≈ rect(.op-word-page).left + margin` (sai số ≤ 2 px) ở 1024/1280/1440.
- [ ] Không còn nhãn/đồ hoạ thước dưới 3:1.
- [ ] Nút loại tab có `aria-label` + tooltip đã dịch.

## 7. Kiểm chứng

- Trước sửa: ruler 0..1440 vs page 312..1128.
- Sau sửa: chạy `--phase=inspect` và so `shells`/`page`/`ruler`.

## Kết luận QA (2026-11-30)

- Trạng thái: `Resolved` — QA chạy lại toàn bộ ma trận Word trên bundle mới nhất.
- Bằng chứng: `08_testing/evidence/word-full-qa-report.json` (453 bước, 0 failed), `08_testing/evidence/word-visual-qa-report.json` (0 High/Medium), `08_testing/evidence/visual/baseline.json` + `visual/baseline/` (12 ảnh, sai lệch ≤ 3%).
- Ghi chú: các vi phạm còn lại chỉ ở mức `Low` do mật độ ribbon bám Word (nút 20×12, hàng Arrange 18 px) và đã ghi trong baseline thị giác; không còn `Critical`/`High`/`Medium`.
