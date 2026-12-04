# BUG-236: Nested table trong ô bảng bị render sai thứ tự và làm thổi phồng chiều cao hàng (lệch bố cục trang Word)

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-236` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug |
| **Mức độ** | `High` |
| **Trạng thái** | `Done` (QA — 2026-11-29) |
| **Phụ thuộc** | [TASK-474](./TASK-474_word_fixed_page_ooxml_editor.md), [TASK-514](#) (W-A21) |
| **Owner** | Frontend Developer Agent |
| **Người báo cáo** | Điều phối viên (theo yêu cầu chủ dự án `2026-11-28`) |
| **Bằng chứng** | `sample-real-proposal.docx` trang 1; `word-pdf-pages.json`; `parity-base.json`; `word-web-365-pagination-dice.json` |

## 1. Mô tả lỗi & Tác động

Trong ô bảng có chứa nested table, parser `docx.ts` đã ghi nhận vị trí chèn `WordNestedTable.afterParagraph`, nhưng template `tableTemplate` lại render **toàn bộ paragraph của ô trước**, rồi mới render nested table ở cuối ô. Hệ quả:

1. Thứ tự nội dung trong ô sai so với `word/document.xml`: ví dụ trang bìa `sample-real-proposal.docx`, XML là `quote → empty → nested table “Đại diện hợp pháp” → empty → “Hà Nội, 06/2026”`, nhưng DOM app là `quote → 10 empty → “Hà Nội” → nested table`.
2. Chiều cao ô/hàng bị thổi phồng: hàng 3 của bảng bìa đo được **659 px** thay vì ~**561 px** (Word), do các đoạn rỗng + nested table bị dồn cuối và cộng dồn sai vị trí.
3. Ngắt trang lệch theo: `startDice` mean 0.7786, trang 1 và các trang có bảng lồng bị lệch dòng bắt đầu.

Lỗi ảnh hưởng mọi tài liệu Word có bảng lồng trong ô (proposal, bảng biểu nhiều tầng, chữ ký, bảng trong bảng).

## 2. Nguyên nhân gốc (File & Dòng mã)

- `plugins/office-webapp/web/src/app/core/office/docx.ts:1316-1340`: parser lưu `afterParagraph` đúng.
- `plugins/office-webapp/web/src/app/core/office/types.ts:244-260`: `WordNestedTable` có `afterParagraph`.
- `plugins/office-webapp/web/src/app/office-webapp.component.html:1647-1712`: `tableTemplate` render `@for (paragraph of cell)` rồi mới `@for (child of nestedTablesIn(...))` — **bỏ qua `afterParagraph`**.
- `plugins/office-webapp/web/src/app/core/office/word-paginate.ts:112-118` (`rowHeight`) và phần đo chiều cao trong `office-webapp.component.ts`: cộng nested height ở cuối thay vì theo vị trí.

## 3. Các bước tái hiện

1. Mở `plugins/office-webapp/web/samples/sample-real-proposal.docx` bằng office-webapp.
2. Cuộn trang 1, đo DOM của ô bảng bìa: 14 `<p>` trực tiếp + `div.op-word-table-wrap` nằm **sau** `“Hà Nội, 06/2026”`.
3. Đối chiếu `word/document.xml`: nested table nằm giữa các đoạn, trước `“Hà Nội”`.
4. Đo `getBoundingClientRect()` hàng 3: `659 px` (Word PDF: ~`561 px`), `“Hà Nội”` tại ~`859 px` thay vì ~`380 px`.

## 4. Kết quả thực tế vs. Kỳ vọng

| Hạng mục | Thực tế | Kỳ vọng |
| :--- | :--- | :--- |
| Thứ tự ô | Paragraph hết rồi nested table | Đúng `afterParagraph` xen kẽ |
| Chiều cao hàng 3 | 659 px | ~561 px (sai lệch ≤ 8 px) |
| Trang 1 | “Hà Nội” trước “Đại diện” | Đúng thứ tự XML/Word |
| Pagination | 546 trang nhưng `startDice` 0.7786 | Giữ 546 trang, `startDice` cải thiện |

## 5. Tiêu chí nghiệm thu (AC)

- **AC-1**: `tableTemplate` render paragraph và nested table theo `afterParagraph` cho cả ô cấp 0 và nested/fragment; nested `afterParagraph=0` đứng trước paragraph đầu, `afterParagraph=k` đứng sau paragraph thứ k.
- **AC-2**: Chiều cao hàng/ô tính nested table theo đúng vị trí; hàng 3 trang bìa sai lệch ≤ 8 px so Word.
- **AC-3**: Smoke test mới kiểm tra thứ tự DOM và round-trip `saveDocx` giữ nguyên XML.
- **AC-4**: 546 trang, `errors=0`; `startDice` không giảm so baseline.

## 6. Ghi nhận xử lý & Kiểm chứng (Developer — 2026-11-28)

- **Cách xử lý**: `tableTemplate` render paragraph và nested table xen kẽ theo `WordNestedTable.afterParagraph` (thêm helper `nestedTablesBeforeParagraph` / `nestedTablesAfterParagraph` / `nestedTablesAfterCell`); áp dụng cho ô cấp 0, bảng lồng và fragment `splitRows`. Nested table không còn bị dồn xuống cuối ô.
- **Đo lại trang 1 `sample-real-proposal.docx`** (DOM so Word PDF, cùng khổ `816×1056`):
  - `Đai diện hợp pháp của nhà thầu`: app **619,75 px** / Word **617,48 px** (Δ +2,3 px), đúng thứ tự trước `Hà Nội`.
  - `Hà Nội, 06/2026`: app **927,30 px** / Word **920,89 px** (Δ +6,4 px).
  - Hàng 3 bảng bìa: **619,2 px** / Word **631,1 px** (Δ −11,9 px); cả bảng **817,7 px** / Word **823,7 px** (Δ −6 px).
- **Kiểm chứng**: `npm run office:test` **572/572**; `qa-word-web-365-parity.mjs` exit **0**; `qa-word-authoring-e2e.mjs` PASS (`COM_OK=True`); 546 trang, `errors=0`.
- **QA (`2026-11-29`)**: `office:test` **578/578**, authoring/parity/formats/merged-cells PASS, 546 trang, 0 lỗi console; nested merge E2E PASS; ký tại [TR-S12-005](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md).
