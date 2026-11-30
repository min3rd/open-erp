# BUG-251: Mobile 390×844 — header trang chồng lên đoạn văn đầu và nội dung tài liệu bị cắt hai bên

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-251` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug (Hiển thị / Responsive — Editor mobile) |
| **Mức độ** | `High` |
| **Trạng thái** | `Resolved` (QA ký `2026-11-30`, xem kết luận cuối tài liệu) |
| **Phụ thuộc** | — |
| **Owner** | Frontend Developer Agent |
| **Người báo cáo** | QA Agent (`2026-11-29`, QA thị giác) |
| **Bằng chứng** | `08_testing/evidence/visual/mobile/word-home-390.png`, `.../mobile/editor-page-390.png`, phép đo trong `word-visual-qa-report.json` → `phases.inspect.headerVsParagraph` |

## 1. Mô tả lỗi & Tác động

Ở khung nhìn 390×844 (touch emulation):

- Trang tài liệu được thu về 348 px nhưng **nội dung bên trong không co theo**: `.op-word-header` (x 102, y 259, 186×35) **chồng lên** đoạn văn đầu tiên (x 21, y 243, 348×78) — diện tích chồng **186×35 px**.
- Chữ bị cắt ở cả hai mép trang: tiêu đề "BÁO CÁO KIỂM THỬ TOÀN BỘ CHỨC NĂNG WORD" mất chữ ở lề phải; dòng "Định dạng ký tự: chữ đậm, chữ nghiêng…" bị cắt giữa từ.
- `overflowX = 0` nên **không có thanh cuộn ngang để đọc phần bị cắt** → mất nội dung thật sự, không chỉ xấu.

## 2. Các bước tái hiện (thao tác thật)

1. `Emulation.setDeviceMetricsOverride` 390×844, mobile = true.
2. Mở `qa-word-full-feature.docx`.
3. Quan sát vùng trang: header trùng lên tiêu đề; đo rect của `.op-word-header` và `.op-word-p` đầu tiên.

## 3. Kết quả mong đợi

- Mobile: trang phải được **fit theo bề rộng** (scale nội dung, giữ tỉ lệ) hoặc cho phép pan/zoom; giống Word mobile web — nội dung không bao giờ chồng nhau, không bị cắt mà không có cách đọc.
- Header/footer phải nằm trong vùng lề của trang đã scale, cùng hệ số với body.

## 4. Nguyên nhân gốc (điều tra)

Lớp `.op-word-page` bị scale bề rộng ở mobile, nhưng kích thước chữ/lề bên trong (`padding: 95px`, font-size theo pt của tài liệu) vẫn là giá trị desktop → hộp header giữ inset 95 px trong khi body tràn gần hết trang.

## 5. Hướng sửa đề xuất

- Dùng `transform: scale()` trên cả trang (khung + nội dung) với `transform-origin: top left` thay vì chỉ đổi `width`.
- Hoặc bọc nội dung trong `.op-word-body` theo `zoom` của editor và tính lại inset header/footer theo cùng hệ số.

## 6. Acceptance Criteria

- [ ] 390×844: `getBoundingClientRect(.op-word-header)` ∩ `.op-word-p` = ∅.
- [ ] Không dòng chữ nào của tài liệu bị cắt mà không có pan/zoom.
- [ ] `overflowX` vẫn = 0 (không sinh cuộn ngang toàn trang).

## 7. Kiểm chứng

- Trước sửa: `phases.inspect.headerVsParagraph.overlap = { w: 186, h: 35 }`.
- Sau sửa: chạy `--phase=inspect --vp=390x844`, kỳ vọng `overlap: null`.

## Kết luận QA (2026-11-30)

- Trạng thái: `Resolved` — QA chạy lại toàn bộ ma trận Word trên bundle mới nhất.
- Bằng chứng: `08_testing/evidence/word-full-qa-report.json` (453 bước, 0 failed), `08_testing/evidence/word-visual-qa-report.json` (0 High/Medium), `08_testing/evidence/visual/baseline.json` + `visual/baseline/` (12 ảnh, sai lệch ≤ 3%).
- Ghi chú: các vi phạm còn lại chỉ ở mức `Low` do mật độ ribbon bám Word (nút 20×12, hàng Arrange 18 px) và đã ghi trong baseline thị giác; không còn `Critical`/`High`/`Medium`.
