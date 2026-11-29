# BUG-235: Các lỗi Charts, Ngắt dòng `-`, Markdown table, Equation, Tìm `wholeWord`, Chính tả, Protect, Accessibility, Index, Extra và `zip`/`doc`/`thesaurus`

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-235` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug |
| **Mức độ** | `Medium` |
| **Trạng thái** | `Done` (QA — 2026-11-29) |
| **Phụ thuộc** | [TASK-524](./TASK-524_word_reading_rendering_editing_365_completion.md), [TASK-530](./TASK-530_word_find_highlight_spellcheck_squiggles_and_authoring_tools.md) |
| **Owner** | Frontend Developer Agent |
| **Người báo cáo** | QA Forensic Audit (`2026-11-26`) |
| **Bằng chứng** | [04_TR-S12-004_word_365_web_audit_and_tickets.md](../08_testing/04_TR-S12-004_word_365_web_audit_and_tickets.md) |

## 1. Mô tả lỗi & Tác động

Tổng hợp các lỗi logic đã xác minh trên nhóm module phụ trợ và tiện ích binary:

1. **Biểu đồ (`word-chart.ts` & `chart.ts`)**: Danh mục đa cấp `c:multiLvlStrCache` bị rỗng do chỉ tìm con trực tiếp `c:pt` thay vì trong `<c:lvl>`; index thưa `idx="0"`, `idx="2"` bị nén sát làm lệch cột dữ liệu; biểu đồ tròn `100%` (1 lát cắt `2pi`) tạo SVG arc điểm đầu trùng điểm cuối nên **tàng hình**; chú giải pie chỉ hiện `"Series 1"` thay vì danh mục lát cắt; bar chart ngang vẽ nhầm dọc; scatter plot bỏ qua giá trị X thực `c:xVal`.
2. **Đo chữ & ngắt dòng (`word-text-metrics.ts`)**: `WRAP_PATTERN = /\s+|[^\s-]*-(?=[^\s-])|[^\s-]+/g` không khớp dấu `-` khi theo sau là `-`, khoảng trắng hoặc cuối chuỗi (`--`, ` - `, `abc-`) và không reset `lastIndex`, làm **rơi mất dấu gạch nối `-`** ngay tại ranh giới ngắt dòng (ví dụ `wrapTextLines("foo--bar", ...)` làm mất `-` ở giữa).
3. **Xuất Markdown (`word-markdown.ts`)**: Ô bảng có `<w:br/>` (`\n`) làm vỡ cú pháp bảng GFM; bọc `**Hello **` sai CommonMark; không escape `*`, `_`, `[`, `]`; `if (!text) return ''` làm mất Equation, TextBox, NoteRef, Chart, SmartArt, bảng lồng và thụt lề list nhiều cấp.
4. **Equation (`word-equation.ts`)**: `deleteEquation` chỉ xóa khỏi XML mà không xóa `run.equation` khỏi `paragraph.runs` (vẫn hiện trên trang và có thể hồi sinh khi `rewriteParagraphRuns` chạy); `parseEquations` bỏ qua bảng.
5. **Find (`word-find.ts`), Spell (`word-spell.ts`), Thesaurus (`word-thesaurus.ts`)**: `wholeWord` nhảy `at + target.length` thay vì `at + 1` nên bỏ sót kết quả gối nhau (`"a a"` trong `"xa a a"`); 1 chữ có dấu (`café`, `Đà Nẵng`) tắt sạch kiểm tra tiếng Anh & từ lặp của cả đoạn; danh sách lỗi tiếng Việt match `indexOf` không biên từ (`"hệ thông"` trong `"hệ thông tin"`) và bắt oan từ đúng (`"khống"`, `"giãi"`); URL (`https://...`) bị báo lỗi dấu cách sau `:`; Thesaurus match substring ngắn (`"a"`) và tự tham chiếu `'phát triển'`.
6. **Protect (`word-protect.ts`), Accessibility (`word-accessibility.ts`), Index (`word-index.ts`), Citations (`word-citations.ts`), Extra (`word-extra.ts`)**:
   - `parseProtection` coi thiếu `w:enforcement` hoặc `w:enforcement="false"` là đang khóa (sai chuẩn `ST_OnOff` của Word) và cho phép mở khóa tài liệu đặt mật khẩu mà không kiểm tra mật khẩu.
   - `insertWordImage` ghi `alt` ở `wp:docPr` nhưng `scanAccessibility` chỉ đọc `pic:cNvPr` -> **báo sai `IMAGE_ALT_MISSING` trên mọi ảnh vừa chèn**; `paragraphIndex` luôn `-1`; `setImageAlt` không đồng bộ `wp:docPr` & `run.alt`.
   - `word-index.ts` bỏ sót `XE` dạng phức hợp (`fldChar`) và ghi raw `\t` thay vì `<w:tab/>`; `insertCitation` ghi raw `tags` chưa lọc và thiếu `\m`.
   - `word-extra.ts`: Watermark thiếu `<v:shapetype id="_x0000_t136">` và chỉ sửa Section 0; Table of Figures hardcode số trang tăng dần `1, 2, 3...` và bắt nhầm đoạn thường; `insertCaption` đếm sai & không bọc ngoặc kép `SEQ`; `insertCoverPage` thiếu format trên model trước khi save; tồn tại file chết `word-merge.ts` sai chuẩn RFC-4180 CSV.
7. **Low Hygiene ở Binary Core (`zip.ts`, `doc.ts`, `word-ooxml-util.ts`)**: `findEocd` không khớp comment-length, `readZip` không kiểm tra CRC-32 / bỏ qua `UTF8_FLAG` / chặn nhầm tên `report..v2.png`; `doc.ts` dùng `fieldMode` scalar làm rò code khi field lồng, `ToggleOperand` `0x80` thành `false`, `parseSubstoryHeaders` sai off-by-one bỏ sót footer; `ensureContentTypeXml` phân biệt hoa-thường & dấu nháy đơn.

## 2. Nguyên nhân gốc (File & Dòng mã)

- `plugins/office-webapp/web/src/app/core/office/word-chart.ts:41-48, 91-94, 123-139` & `chart.ts:108-134, 156-182, 226-241`
- `plugins/office-webapp/web/src/app/core/office/word-text-metrics.ts:22, 39-63`
- `plugins/office-webapp/web/src/app/core/office/word-markdown.ts:6-43`; `word-equation.ts:83-100`; `word-find.ts:40-50, 91-98`
- `plugins/office-webapp/web/src/app/core/office/word-spell.ts:86, 88, 219-241, 308-310`; `word-thesaurus.ts:20, 36-38`
- `plugins/office-webapp/web/src/app/core/office/word-protect.ts:8-32`; `word-accessibility.ts:38-55` + `word-insert.ts:136, 141`
- `plugins/office-webapp/web/src/app/core/office/word-index.ts:29-40, 55-68`; `word-citations.ts:98-101`; `word-extra.ts:66-181`; `word-merge.ts:10-41`
- `plugins/office-webapp/web/src/app/core/binary/zip.ts:53, 61, 64, 96-99, 181-187`; `doc.ts:472-499, 814-818, 938-945`; `word-ooxml-util.ts:158-159`

## 3. Các bước tái hiện

1. Gọi `wrapTextLines("foo--bar", 20, s => s.length * 10)` -> thiếu dấu `-` tại index 3.
2. Vẽ biểu đồ Pie có đúng 1 giá trị `100%` -> vòng tròn không hiển thị trên trang.
3. Chèn ảnh mới có nhập Alt text, mở panel Trợ năng (Accessibility) -> vẫn báo thiếu Alt text cho ảnh vừa chèn.
4. Tìm kiếm `"a a"` (Whole word) trong chuỗi `"xa a a"` -> không tìm thấy kết quả hợp lệ ở vị trí 3.

## 4. Kết quả thực tế vs. Kỳ vọng

| Nhóm | Thực tế | Kỳ vọng |
| :--- | :--- | :--- |
| Metrics / Markdown / Chart | Rơi `-` khi wrap, vỡ bảng GFM, Pie 100% tàng hình, Bar ngang dựng dọc | Không rơi ký tự nào ở `WRAP_PATTERN`, giữ `<br>` trong GFM, render đủ các loại biểu đồ |
| Find / Spell / Equation / A11y / Protect | Bỏ sót whole-word gối, tắt sai English spell, Xóa equation sót trên UI, báo lỗi giả A11y, khóa nhầm `w:enforcement="false"` | Chính xác theo biên từ, đồng bộ XML <-> model tức thì, kiểm tra `w:enforcement` đúng chuẩn `ST_OnOff` |

## 5. Tiêu chí nghiệm thu (AC)

- **AC-1**: Sửa `WRAP_PATTERN` & reset `lastIndex` trong `word-text-metrics.ts`; sửa `word-chart.ts`/`chart.ts` cho 6 lỗi biểu đồ; sửa `word-markdown.ts` xử lý `\n`, escape markdown và inline object.
- **AC-2**: Đồng bộ xóa `word-equation.ts`; sửa bước nhảy `at + 1` trong `word-find.ts`; sửa biên từ, URL exemption và bilingual detection ở `word-spell.ts` + exact match trong `word-thesaurus.ts`.
- **AC-3**: Sửa chuẩn `ST_OnOff` & verify mật khẩu ở `word-protect.ts`, đồng bộ `wp:docPr`/`pic:cNvPr` ở `word-accessibility.ts`, hoàn thiện `word-index.ts`/`word-extra.ts`/`word-citations.ts` và sửa các lỗi `zip.ts`/`doc.ts`/`word-ooxml-util.ts` kèm unit test regression.


## 6. Ghi nhận xử lý & Kiểm chứng (Developer — 2026-11-27)

- **Cách xử lý**: Khắc phục đồng bộ các module phụ trợ (`word-text-metrics.ts`, `word-chart.ts`/`chart.ts`, `word-markdown.ts`, `word-equation.ts`, `word-find.ts`, `word-spell.ts`, `word-thesaurus.ts`, `word-protect.ts`, `word-accessibility.ts`, `word-index.ts`, `word-extra.ts`, `word-citations.ts`, `zip.ts`, `doc.ts`, `word-ooxml-util.ts`) đúng spec `ST_OnOff`, mật khẩu hash, `wp:docPr`/`pic:cNvPr`, quét chính tả song ngữ & bỏ qua URL, bước nhảy `wholeWord`, equation đa tầng trong bảng và index/TOC/watermark.
- **Kiểm chứng**: Đầy đủ smoke tests hồi quy `BUG-235` PASS trong `npm run office:test` (**568/568**, `0` failed); `office:ui:build` PASS; `qa-word-web-365-parity.mjs` & `qa-word-authoring-e2e.mjs` exit `0`. Trạng thái: `Resolved`, chờ QA xác nhận `Done`.
