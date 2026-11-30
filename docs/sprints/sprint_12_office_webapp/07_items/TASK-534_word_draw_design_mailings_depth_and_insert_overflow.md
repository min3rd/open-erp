# TASK-534: Đào sâu tab Vẽ / Thiết kế / Thư tín + hết tràn nhóm WordArt (Word web 365)

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `TASK-534` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Task / Improvement |
| **Mức độ** | `High` |
| **Trạng thái** | `Done` (QA ký `2026-11-30`, xem kết luận cuối tài liệu) |
| **Phụ thuộc** | [BUG-238](./BUG-238_word_ribbon_tabs_layout_and_command_parity.md) §8, [BUG-239](./BUG-239_word_panel_shell_overlay_and_editor_layout.md) |
| **Owner** | Frontend Developer Agent |
| **Bằng chứng** | `word-panels-modals-report.json` (`ribbon` + `merge`), `word-mailmerge-wizard.png` |

## 1. Mục tiêu

Đóng 4 tồn đọng mà `BUG-238` §8 để lại sau khi bộ 10 tab đã chạy được:

1. Tab **Vẽ** mới chỉ có 1 nhóm (Bút) — thiếu nhóm chọn/lasso và nhóm công cụ nét.
2. Tab **Thiết kế** mới có 2 nhóm — thiếu gallery **Kiểu** (Styles) so với Word 365.
3. Tab **Thư tín** có đủ 5 nhóm nhưng wizard Trộn thư **không chạy trọn luồng**.
4. Tab **Chèn** tại đúng 1440 px vẫn đẩy nhóm **Văn bản** (WordArt/Equation/Symbol/Emoji) vào menu `…`.

## 2. Phạm vi

### Làm

1. **Vẽ**: tách 3 nhóm theo Word 365 — `pens` (Bút, dạ quang, tẩy, bút yêu thích), `drawSelection` (Chọn, Chọn bằng lasso), `drawTools` (Vẽ bằng chuột/cảm ứng, Thước, Xoá nét).
2. **Thiết kế**: thêm `documentStyles` (gallery 6 kiểu: Thường, Không giãn cách, Tiêu đề lớn, Phụ đề, Tiêu đề 1, …) + control giãn cách dòng (`designSpacing`) vào nhóm Định dạng tài liệu.
3. **Thư tín**: wizard Trộn thư 4 bước (Bắt đầu → Người nhận → Trường → Xem trước), mỗi bước là một khối dữ liệu hiện có, có nút Quay lại/Tiếp, đếm bước và đồng bộ `?mergeStep=`.
4. **Chèn**: bỏ tràn nhóm `text` ở 1440 px bằng cách chỉnh hằng số đo (`measureRibbonOverflowNow()` gap 6 → 2) và padding nhóm (`2` → `1`), **không** ẩn lệnh.

### Không làm

- Chưa dựng canvas vẽ nét riêng (ink engine hiện có), chưa có theme marketplace thật cho tab Thiết kế, chưa gửi email sau khi trộn (chỉ tạo tài liệu trộn).

## 3. Kết quả

| Hạng mục | Trước | Sau |
| :--- | :--- | :--- |
| Tab Vẽ | 1 nhóm / 9 lệnh | **3 nhóm** (`pens` 7 + `drawSelection` 2 + `drawTools` 4), `clip:false` |
| Tab Thiết kế | 2 nhóm | **3 nhóm**, gallery **6 kiểu** + control giãn cách dòng |
| Nhóm Chọn (Vẽ) | không có | `Chọn` + `Chọn bằng lasso`, tiêu đề nhóm `office.rb.group.drawSelect` (đã i18n 13 locale) |
| Trộn thư | form phẳng, không URL | **wizard 4 bước**, `?mergeStep=2|3|4`, nút Tiếp `disabled` ở bước 4, gợi ý `office.mailMerge.noData` khi chưa chọn nguồn |
| Tab Chèn @1440 | nhóm `text` rơi vào `…` | **8 nhóm hiển thị đủ**, `clip:false`, `overflow` không bật |

## 4. Tiêu chí nghiệm thu (AC)

- **AC-1**: Tab Vẽ có 3 nhóm, tab Thiết kế có 3 nhóm; mọi nhóm `clip:false` ở 1440 px và vẫn không cắt ở chế độ một dòng.
- **AC-2**: Gallery Kiểu ở tab Thiết kế chọn được kiểu và áp dụng cho đoạn đang chọn; control giãn cách dòng mở popover (không phải item chết — `qa-ribbon-audit.mjs` phải `failures []`).
- **AC-3**: Trộn thư đi đủ 4 bước, tiến/lùi được, bước hiện tại lên URL và khôi phục đúng khi F5.
- **AC-4**: Tab Chèn tại 1440 px hiển thị đủ 8 nhóm, không nhóm nào vào menu `…`.
- **AC-5**: `office:ui:build` PASS, `office:test` **578/578**, `i18n:check:strict` 100 %, `qa-ribbon-audit.mjs` OK, `qa-word-panels-modals.mjs` PASS, `qa-word-web-365-parity.mjs` exit 0.

## 5. Kiểm chứng (2026-11-29)

| Gate | Kết quả |
| :--- | :--- |
| `qa-word-panels-modals.mjs` → `ribbon` | Vẽ: `pens` 7, `drawSelection` 2, `drawTools` 4; Thiết kế: `themes/styleSets/spacing`, `styles`, `pageColor/pageBorders/watermark`; tất cả `clip:false` |
| `qa-word-panels-modals.mjs` → `merge` | `steps 4`, URL `2,3,4`, `nextDisabled true`, không raw key |
| `qa-ribbon-audit.mjs` | `failures []` (sau khi chuyển `designSpacing` sang item có `control: 'spacing'`) |
| `qa-word-web-365-parity.mjs` | 10 tab `clip:false`; `ribbonOverflowCheck.overflow 0`, `hiddenGroups ["styles","editing"]` (đúng Word, không phải nhóm `text`) |
| Browser 1440×900 | Tab Chèn: 8 nhóm, `textBox,equation,symbol,emoji` hiển thị |
| `office:test` | **578 passed, 0 failed** |
| `i18n:check:strict` | 13/13 locale 100 % |

## 6. Tồn đọng còn lại

- Trộn thư chưa có bước **lọc/sắp xếp người nhận nâng cao** (chỉ tìm + chọn/bỏ chọn) và chưa xuất từng bản cho mail merge hàng loạt.
- Tab Vẽ chưa có **canvas nét độc lập** và **replay nét** như Word 365; tab Thiết kế chưa có dữ liệu theme thật (Designer).

## Kết luận QA (2026-11-30)

- Trạng thái: `Done` — QA chạy lại toàn bộ ma trận Word trên bundle mới nhất.
- Bằng chứng: `08_testing/evidence/word-full-qa-report.json` (p6 14/14, p3 65/65), `08_testing/evidence/word-visual-qa-report.json`, `plugins/office-webapp/web/scripts/qa-word-visual-regression.mjs`.
- Ghi chú: các vi phạm còn lại chỉ ở mức `Low` do mật độ ribbon bám Word (nút 20×12, hàng Arrange 18 px) và đã ghi trong baseline thị giác; không còn `Critical`/`High`/`Medium`.
