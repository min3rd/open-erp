# TR-S12-007: QA **thị giác** Word — chấm điểm hiển thị 8 bề mặt, 676 vi phạm đo được, 11 BUG + 3 TASK

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `TR-S12-007` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Test Report (QA thị giác / Visual audit) |
| **Ngày chạy** | `2026-11-29` |
| **Người chạy** | QA Agent |
| **Yêu cầu gốc** | Chủ dự án: *"ngoài kiểm tra tính năng pass/fail còn phải kiểm tra xem hiển thị đã phù hợp và đẹp chưa nữa nhé"* |
| **Liên quan** | [`TR-S12-006`](./06_TR-S12-006_word_full_ui_qa.md) (QA chức năng, 10 BUG + 1 TASK), [`AUDIT-S12-001`](../03_benchmarks/04_AUDIT-S12-001_m365_web_command_coverage.md) |
| **Phạm vi** | 8 nhóm bề mặt: ribbon (10 tab × 2 chế độ × 3 bề rộng), 46/50 panel, popover/dialog/menu, trang soạn thảo, shell, trạng thái rỗng/lỗi, mobile 390×844, dark theme |
| **Phương pháp** | **2 lớp**: (A) đo computed style + hình học qua CDP trên 117 bề mặt; (B) agent mở từng ảnh chấm rubric 1–5, đối chiếu ảnh Word 365 Web thật |
| **Driver** | [`plugins/office-webapp/web/scripts/qa-word-visual-audit.mjs`](../../../../plugins/office-webapp/web/scripts/qa-word-visual-audit.mjs) — phase `inspect`, `shell`, `ribbon`, `panels`, `dialogs`, `editor`, `states`, `mobile`, `dark`, `summary` |
| **Bằng chứng** | `08_testing/evidence/word-visual-qa-report.json` (117 bề mặt, 676 vi phạm), `08_testing/evidence/visual/**` (116 ảnh chụp + 11 ảnh có chú thích cho các bề mặt được mở item) |
| **Kết luận** | Chức năng đã QA ở `TR-S12-006`; **hiển thị CHƯA ĐẠT**: 3 lỗi `High` (dark mode không đọc được, mobile chồng/cắt nội dung, mobile cắt ribbon/tab) + 8 lỗi `Medium`/`Low` về token. Không có lỗi tràn ngang hay lỗi console. |

---

## 1. Vì sao phải QA thị giác riêng

QA chức năng (`TR-S12-006`) chỉ trả lời "bấm có ăn không". Một màn hình có thể **pass 100% chức năng mà vẫn sai**: nhãn 9px màu `#d2d0ce` trên nền trắng vẫn bấm được, dark mode vẫn gõ được nhưng không đọc được, mobile vẫn cuộn được nhưng nội dung bị cắt.

Vì vậy đợt này thêm hai lớp đo:

| Lớp | Công cụ | Trả lời câu hỏi |
| :--- | :--- | :--- |
| **A — Máy đo** | `qa-word-visual-audit.mjs` (CDP `Runtime.evaluate` + `Page.captureScreenshot`) | Có đúng token/ngưỡng không? Bao nhiêu chỗ lệch? Ở selector nào? |
| **B — Người nhìn** | agent mở PNG bằng công cụ xem ảnh, chấm rubric, đặt cạnh ảnh Word 365 Web | Có **đẹp** và **hợp lý** không? Có giống Word không? |

Pixel-diff với Word **không** dùng làm cổng pass/fail (khác engine render), chỉ dùng để tham chiếu.

---

## 2. Ma trận bề mặt & độ phủ

| # | Bề mặt | Phạm vi đã chụp | Ảnh | Vi phạm |
| :--- | :--- | :--- | ---: | ---: |
| S1 | Ribbon | 10 tab × {classic, single} @1440 + 3 tab @1280/1024 + hover | 26 | 393 |
| S2 | Panel/drawer | **46/50** panel (4 panel `url:false`: `insertTable`, `arrange`, `formatPicture`, `splitCells`) | 46 | 14 |
| S3 | Popover/dialog/menu | Lưới chèn bảng, color picker, launcher, context menu (đoạn/bảng), File menu + 4 submenu, share | 11 | 42 |
| S4 | Trang soạn thảo | Trang, bảng, header/footer, zoom 100 & 150 | 5 | **0** |
| S5 | Shell | Titlebar, tab strip, status bar, File menu | 7 | 58 |
| S6 | Trạng thái | Start screen, ribbon không tài liệu, panel bình luận rỗng, Find 0 kết quả | 4 | 18 |
| S7 | Mobile | 390×844: shell, ribbon (home/insert), File menu, 3 panel, trang tài liệu | 11 | 76 |
| S8 | Dark theme | Shell, tab strip, ribbon, panel Find, trang tài liệu | 6 | 75 |
| | **Tổng** | **117 bề mặt** (116 ảnh + 11 ảnh chú thích) | **116** | **676** |

**Điểm sáng cần giữ**: `overflowX = 0` ở **117/117** bề mặt (kể cả 390 px); **0 lỗi console** ở mọi phase; hover của 5/5 control mẫu có thay đổi thị giác; không có emoji trong nhãn; không lộ key i18n; không có mojibake.

---

## 3. Ngưỡng đo (Lớp A) và kết quả

| Nhóm | Ngưỡng | Vi phạm | Mức | Item |
| :--- | :--- | ---: | :--- | :--- |
| Typography | nhãn chrome ∈ {11, 12, 13} px | **267** | Low/Medium | `BUG-258` |
| Spacing | padding/gap trên lưới 2 px | **152** | Low | `BUG-259` |
| Hit target | ≥ 20 px desktop, ≥ 40 px mobile | **109** | Medium | `BUG-254` |
| Bo góc | ≤ 2 px (theme SHARP) | **93** | Low/Medium | `BUG-257` |
| Tương phản | ≥ 4.5:1 text, ≥ 3:1 large | **55** | High/Medium | `BUG-250`, `BUG-253` |
| Cắt chữ (đo `scrollWidth`) | không cắt, ưu tiên ellipsis | 0 | — | (Lớp B vẫn thấy nhãn tab bị cắt ở 390 — `BUG-252`) |
| Chồng lấn control trong chrome | không chồng | 0 | — | — |
| Emoji / i18n thô / mojibake | 0 | 0 | — | — |
| Hover không đổi trạng thái | phải đổi | 0 | — | — |

Phân bố mức độ: **High 57 · Medium 371 · Low 248**.

### Chi tiết tương phản (55 vi phạm, đã khử dương tính giả)

| Màu đo được | Tỉ lệ | Vùng | Số lần |
| :--- | ---: | :--- | ---: |
| `#1f4e79` trên `#292929` | **1.68:1** | Nội dung tài liệu ở **dark mode** | 25 |
| `#d2d0ce` trên `#ffffff` | **1.54:1** | Nhãn phụ gallery Kiểu | 25 |
| `#ffffff` trên `#2886de` | 3.78:1 | Avatar chữ viết tắt | 3 |
| `#ffffff` trên `#479ef5` | 2.81:1 | Badge số bình luận (dark) | 2 |

> Ghi chú phương pháp: phiên bản đầu của bộ đo lấy nền từ `parentElement` nên báo sai badge/avatar là "trắng trên trắng". Đã sửa để lấy chính phần tử + bỏ qua tổ tiên có `background-image`; 2 dương tính giả đã bị loại trước khi ghi item.

---

## 4. Bảng điểm thẩm mỹ (Lớp B — agent chấm sau khi xem ảnh)

| Bề mặt | Điểm | Nhận xét chính |
| :--- | :---: | :--- |
| S1 Ribbon classic | **3/5** | Bố cục nhóm giống Word 365, mật độ tốt; trừ vì nhãn phụ gallery không đọc được, stepper 14×9, launcher 12×12, khung ribbon bo 8 px |
| S1′ Ribbon single | **3/5** | Một hàng gọn, đúng mô hình "simplified ribbon"; thiếu affordance cho nhóm bị ẩn |
| S2 Panel/drawer | **4/5** | Header + filter + đóng nhất quán, card bình luận gọn; timestamp 9 px hơi nhỏ |
| S3 Popover/menu | **4/5** | File menu rõ thứ bậc, mục nguy hiểm tô đỏ, icon đồng nhất; bo góc 8 px lệch theme |
| S4 Trang soạn thảo | **4/5** | Typography trang, lề, bảng, header/footer đúng tỉ lệ Word; **0 vi phạm đo được**; trừ điểm vì thước mờ/lệch |
| S5 Shell | **3/5** | Titlebar/status bar gọn nhưng padding 3/7 px lệch lưới, chuỗi "Khả năng truy cập: 2 vấn đề" dài, icon button 16 px |
| S6 Start screen | **3/5** | Thẻ ứng dụng rõ ràng; nhiều khoảng trống chết, subtitle dài, status bar chỉ có "Thu phóng 100%" |
| S7 Mobile 390 | **2/5** | Header chồng nội dung, chữ bị cắt hai bên, ribbon cắt cụt, tab cắt giữa từ |
| S8 Dark theme | **2/5** | Chrome tối đúng và đẹp; **nội dung tài liệu 1.68:1 — không đọc được** |
| **Trung bình** | **3.1/5** | Đạt "dùng được", chưa đạt "đẹp/chuẩn ERP" |

---

## 5. Đối chiếu Word 365 Web (ảnh thật trong `03_benchmarks/evidence/`)

| Điểm | App | Word 365 Web | Kết luận |
| :--- | :--- | :--- | :--- |
| Thứ bậc ribbon (nhóm, đường phân cách, nhãn nhóm dưới) | Có | Có | **Đạt** |
| File menu dạng dropdown tại chỗ | Có (11 dòng, 4 submenu) | Backstage toàn màn hình | Khác biệt có chủ ý — chấp nhận |
| Gallery Kiểu: tên kiểu + font/cỡ | Có nhưng **không đọc được** | Đọc rõ, chữ xám đậm 11 px | **Chưa đạt** (`BUG-253`) |
| Dark mode: nền tối + chữ sáng | **Không** (chữ giữ màu gốc) | Có | **Chưa đạt** (`BUG-250`) |
| Ruler: bám vùng text, nhãn rõ | Lệch + mờ | Bám text, rõ | **Chưa đạt** (`BUG-255`) |
| Mobile: fit trang, tab cuộn được | Cắt nội dung | Fit + pan | **Chưa đạt** (`BUG-251`, `BUG-252`) |
| Panel bình luận: card, avatar, resolve | Có | Có | **Đạt** |
| Trạng thái lưu trong titlebar | Có ("Đã lưu" + icon đám mây) | Có | **Đạt** |

---

## 6. Danh sách lỗi/task đã mở

| ID | Mức | Tóm tắt |
| :--- | :--- | :--- |
| [`BUG-250`](../07_items/BUG-250_word_dark_mode_document_text_unreadable.md) | **High** | Dark mode không đổi màu chữ tài liệu → 1.68:1, không đọc được |
| [`BUG-251`](../07_items/BUG-251_word_mobile_header_overlaps_paragraph_and_clips_content.md) | **High** | Mobile 390: header chồng đoạn văn đầu (186×35 px) + nội dung bị cắt hai bên |
| [`BUG-252`](../07_items/BUG-252_word_mobile_ribbon_and_tabstrip_truncated.md) | **High** | Mobile 390: ribbon cắt cụt control ở mép, tab cắt giữa từ, không có overflow |
| [`BUG-253`](../07_items/BUG-253_word_styles_gallery_sub_label_contrast_and_size.md) | Medium | Gallery Kiểu: nhãn phụ `#d2d0ce`/9 px (1.54:1) |
| [`BUG-254`](../07_items/BUG-254_word_tiny_hit_targets_in_ribbon_and_ruler.md) | Medium | Nhiều vùng chạm < 20 px (stepper 14×9, launcher 12×12, ô lưới bảng 18×18) |
| [`BUG-255`](../07_items/BUG-255_word_ruler_illegible_and_not_aligned_to_page.md) | Medium | Thước: nhãn mờ, nút "L" không rõ nghĩa, phủ toàn editor thay vì bám trang |
| [`BUG-256`](../07_items/BUG-256_word_nav_float_button_overlaps_ruler.md) | Medium | Nút nav float 32×32 đè thanh thước |
| [`BUG-257`](../07_items/BUG-257_word_border_radius_exceeds_sharp_theme.md) | Low | Bo góc 6/8/10 px trái theme SHARP |
| [`BUG-258`](../07_items/BUG-258_word_typography_off_density_scale.md) | Low | Cỡ chữ 12.5/11.5/9 px trái thang 11/12/13 px |
| [`BUG-259`](../07_items/BUG-259_word_spacing_off_two_px_grid.md) | Low | Padding 3/7 px trái lưới 2 px |
| [`BUG-260`](../07_items/BUG-260_word_start_screen_density_and_redundant_zoom.md) | Low | Start screen: khoảng trống lớn, subtitle dài, zoom vô nghĩa |
| [`TASK-536`](../07_items/TASK-536_word_icon_tooltip_instead_of_long_strings.md) | Low | Thay chuỗi dài bằng icon + tooltip i18n |
| [`TASK-537`](../07_items/TASK-537_word_visual_qa_automated_gate.md) | Low | Đưa QA thị giác vào gate tự động + baseline ảnh |
| [`TASK-538`](../07_items/TASK-538_word_css_hardcoded_colour_audit.md) | Low | Rà soát hex cứng trong `styles.css` → token sáng/tối |

**Chưa mở item cho**: 4 panel `url:false` (không địa chỉ hoá được bằng `?drawer=` — chờ `BUG-249`/`TASK-535` xử lý đường vào), print preview, clipboard (ngoài phạm vi thị giác).

---

## 7. Cách tái chạy

```powershell
# Toàn bộ (khoảng 12 phút, mỗi phase một trình duyệt riêng)
foreach ($p in 'inspect','shell','ribbon','panels','dialogs','editor','states','mobile','dark','summary') {
  node plugins/office-webapp/web/scripts/qa-word-visual-audit.mjs --phase=$p
}
# Một bề mặt cụ thể
node plugins/office-webapp/web/scripts/qa-word-visual-audit.mjs --phase=ribbon
node plugins/office-webapp/web/scripts/qa-word-visual-audit.mjs --phase=inspect --dark=1 --vp=390x844
```

Report được **merge theo phase** (chạy lại 1 phase chỉ thay dữ liệu của phase đó). Ảnh ghi vào `08_testing/evidence/visual/<phase>/<key>.png`; ảnh có vi phạm kèm bản `-annotated.png` (khung đỏ) — trong bundle đã commit chỉ giữ 11 ảnh chú thích cho các bề mặt được mở item, phần còn lại chạy lại driver sẽ tự sinh.

---

## 8. Giới hạn & chưa kết luận

1. **Không chấm được "đẹp" bằng máy** — điểm rubric ở §4 do agent chấm sau khi xem ảnh; là đánh giá định tính, không phải cổng tự động.
2. **4 panel không địa chỉ hoá được** (`insertTable`, `arrange`, `formatPicture`, `splitCells`) — không chụp được qua route; cần sửa đường vào trước.
3. **Chưa kiểm tra**: animation/transition, in ấn, clipboard, màn hình > 1440 px, zoom trình duyệt 125/150%, theme thay thế (`ShapeVariant` SOFT).
4. **Dark mode**: chỉ kiểm với 1 tài liệu mẫu; tài liệu có ảnh/bảng tô màu chi tiết có thể phát sinh thêm lỗi tương phản.
5. **Ảnh chụp** dùng `Page.captureScreenshot` headless; đã thêm "repaint nudge" để tránh khung hình ghost giữa transition (một ảnh `dialogs/file-menu` ở lần chạy đầu bị nhân đôi khung — **không** phải lỗi app, đã chụp lại).
6. Các lỗi `Critical` của `TR-S12-006` (mất dữ liệu khi gõ/chèn ảnh/ngắt trang) **vẫn còn**; đợt này không sửa, chỉ ghi nhận thêm phần hiển thị.

---

## 9. Lịch sử

| Ngày | Thay đổi | Người |
| :--- | :--- | :--- |
| `2026-11-29` | Tạo mới: driver thị giác 10 phase, 117 bề mặt, 676 vi phạm, 11 BUG + 3 TASK | QA Agent |
