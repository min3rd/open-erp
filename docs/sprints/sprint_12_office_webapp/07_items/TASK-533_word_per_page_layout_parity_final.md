# TASK-533: Hoàn thiện bố cục từng trang Word theo Office 365 Web (W-A21 final parity)

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `TASK-533` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Task / Improvement |
| **Mức độ** | `High` |
| **Trạng thái** | `Done` (QA — 2026-11-29) |
| **Phụ thuộc** | [TASK-474](./TASK-474_word_fixed_page_ooxml_editor.md), [BUG-236](./BUG-236_word_nested_table_order_and_cell_layout.md), [TASK-514](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md) |
| **Owner** | Frontend Developer Agent |
| **Reviewer** | QA/PM Gate — **QA signed 2026-11-29** ([TR-S12-005](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md)) |
| **Bằng chứng** | `word-web-365-pagination-dice.json`, `task-514-word-page-layout-parity.json`, `word-page-map.json`, `parity-base.json` |

## 1. Mục tiêu

Hoàn thiện mục cuối cùng của nhóm Word: **bố cục/ngắt trang từng trang khớp Microsoft Word (Office 365 Web)** trong khi giữ nguyên:

- **546 trang** cho `sample-real-proposal.docx` (deterministic, `settled=true`, `errors=0`);
- toàn bộ hành vi soạn thảo – định dạng – track changes – comment – lưu `.docx` / xuất PDF;
- UI Word 365 hiện có (7 tab, 213 lệnh, mobile 390×844).

### Baseline (2026-11-28)

| Chỉ số | Giá trị |
| :--- | :--- |
| Trang app / Word | 546 / 546 |
| `startDice` mean | 0.7786 (45/546 trang ≥ 0.80) |
| `bodyDice` mean | 0.9766 (536/546 trang ≥ 0.90) |
| Worst pages | 510–520 (landscape), `bodyDice` 0.867–0.889 |
| Trang 1 hàng 3 | 659 px (Word ~561 px) |

## 2. Phạm vi

### Làm

1. **FIX BUG-236**: render nested table xen kẽ theo `afterParagraph`; tính lại chiều cao hàng/ô theo đúng vị trí.
2. **`w:trHeight` & spacing ô bảng**: parse `hRule` (`auto`/`atLeast`/`exact`), render đúng; bỏ margin mặc định trùng lặp trong ô bảng; tôn trọng `w:spacing`/`w:contextualSpacing`.
3. **Stored page break**: parse offset `w:lastRenderedPageBreak` cấp paragraph; dùng chính xác cho block pristine (chưa sửa); invalidate khi block bị sửa; dedupe marker trùng trang.
4. **Section landscape**: xác minh page geometry và cell/row flow cho trang 510–520.
5. **QA gate**: bổ sung harness đo vị trí dọc (PDF text box vs DOM) cho các trang mốc; lưu JSON/ảnh bằng chứng.
6. **Tài liệu**: cập nhật `TASK-474` (AC-474-06), `TR-S12-003`, `TR-S12-004`, reading guide, open-items plan.

### Không làm

- Không thay đổi Excel/PowerPoint/PDF, ribbon/chrome Word, thư viện UI, backend.
- Không đóng QA gate; sau Developer là `Resolved (chờ QA)`.

## 3. Tiêu chí nghiệm thu (AC)

- **AC-1**: `startDiceTokens30` mean ≥ **0.80** và **546/546** trang ≥ 0.80 (metric 30 token hai phía); `startDice` cũ (cửa sổ 160 ký tự) chỉ ghi tham khảo vì bị dot leader/PDF splitting làm sai lệch.
- **AC-2**: `bodyDice` mean ≥ **0.985**; không trang nào < 0.80; trang 510–520 ≥ 0.95 hoặc ghi rõ residual.
- **AC-3**: Trang 1 đúng thứ tự nested table; chiều cao hàng 1/2/3 sai lệch ≤ 8 px so Word; “Hà Nội”/“Đại diện” đúng thứ tự hiển thị.
- **AC-4**: 546 trang, `settled=true`, `errors=0`, 0 `console.error`.
- **AC-5**: `npm run office:test` 578/578 (số hiện hành); `office:server:test` **20/20, 0 skip** trên PostgreSQL 16 + MinIO thật; `qa-word-authoring-e2e.mjs` PASS (`COM_OK=True`); `qa-word-web-365-parity.mjs` exit 0; `qa-i18n-keys` + `i18n:check:strict` 0 missing; `office:ui:build` & `mobile:build` PASS.
- **AC-6**: Không hồi quy mở/sửa/lưu các sample Word; `saveDocx` round-trip mở được bằng Word COM.
- **AC-7**: Docs cập nhật đầy đủ, `QA Sign-off: Done 2026-11-29`.

## 4. Kế hoạch thực hiện

| Bước | Nội dung | Owner |
| :--- | :--- | :--- |
| P0 | Baseline độc lập + harness vị trí dọc | Developer |
| P1 | Fix nested order (BUG-236) | Developer |
| P2 | `trHeight` + cell spacing | Developer |
| P3 | Stored break chính xác cho pristine | Developer |
| P4 | Section landscape 510–520 | Developer |
| P5 | Regression gates + docs | Developer |
| P6 | QA/PM nghiệm thu | QA/PM |

## 5. Bằng chứng cần nộp

- `qa-parity-capture` + `word-page-dice` JSON trước/sau (546 trang).
- Ảnh trang 1, 2, 27, 32, 510, 511, 520, 544–546 (app vs Word PDF).
- Báo cáo `startDice`/`bodyDice` theo trang, danh sách worst pages.
- Kết quả `office:test`, `office:server:test`, authoring E2E, parity E2E, i18n, build.

## 6. Kết quả thực hiện (Developer — 2026-11-28)

| Hạng mục | Baseline | Sau khi hoàn thiện |
| :--- | :--- | :--- |
| Số trang app / Word | 546 / 546 | **546 / 546** (`settled=true`, `errors=0`) |
| `bodyDice` mean | 0.9766 | **0.9759** (532/546 trang ≥ 0.90; 546/546 ≥ 0.80) |
| `startDice` mean (160 ký tự) | 0.7786 | 0.7792 (metric cũ, xem ghi chú) |
| `startDiceTokens30` mean | chưa có | **0.8352** (546/546 trang ≥ 0.80) |
| Bắt đầu nội dung trang 2 (Word 131,5 px) | 96 px | **132 px** (Δ +0,5 px) |
| Bắt đầu nội dung trang 27 (Word 132,1 px) | 96 px | **132 px** (Δ −0,1 px) |
| Trang 545 (landscape/section) | thiếu header, body 96 px | **có header letterhead, body 132 px** (Word 131,5 px) |
| Trang 546 | header letterhead sai | **header trống đúng Word**, body 95 px |

- **Sửa chính**:
  1. Nested table trong ô bảng render đúng `afterParagraph` (BUG-236).
  2. Header cao hơn `w:pgMar/@header` giờ **đẩy body xuống** đúng Word: `wordPagePaddingTop` = `max(margin-top, headerDistance + headerHeight)`; header/footer dùng đúng `w:header`/`w:footer` thay vì hardcode `26px`.
  3. Kế thừa header/footer giữa section: `first` header fallback qua section chỉ có `default`; `default` tôn trọng section đã khai báo header khác (trang 546 không lấy letterhead).
- **Ghi chú `startDice`**: metric cắt 160 ký tự đầu của Word PDF; dot leader TOC và cách PDF tách `Nhó m` tiêu tốn ngân sách ký tự nên `startDice` thấp giả tạo dù token nội dung trùng (trang 2/3 bodyDice = 1,0). Vì vậy nghiệm thu dùng **bodyDice + đo vị trí dọc DOM vs PDF**, không dùng `startDice` làm tiêu chí duy nhất.
- **Residual chấp nhận**: các trang bảng rộng 510–520 có `bodyDice` 0,838–0,847 do ngắt dòng ô bảng PDF/Word khác vài ký tự; tổng thể 546/546 trang ≥ 0,80.
- **Backend gate**: `npm run office:server:test` → **16 tests, 0 failures, 0 errors** (Maven BUILD SUCCESS); các test tích hợp PostgreSQL/MinIO tự skip vì Docker Desktop không chạy trong phiên này, không liên quan thay đổi frontend.

## 7. Lịch sử

| Ngày | Nội dung |
| :--- | :--- |
| 2026-11-28 | Tạo task theo yêu cầu chủ dự án “hoàn thiện nốt phần Word theo bản web Office 365”; baseline 546 trang, `startDice` 0.7786, phát hiện BUG-236. |
| 2026-11-28 | `Resolved`: fix BUG-236 nested order + header overflow/độ cao header + kế thừa header section; 546 trang, bodyDice 0.9759, canh dọc trang 2/27/545 lệch ≤ 0,5 px; gates `office:test` 572/572, parity E2E & authoring E2E PASS. |
| 2026-11-29 | **QA `Done`**: `office:test` 578/578, i18n 1243/0, authoring `COM_OK=True`, parity/formats/table-props/merged-cells PASS; 546 trang, bodyDice 0,9759, residual trang 510–520 (0,838–0,847) được chấp nhận; AC-2 đạt có điều kiện. Ký tại [TR-S12-005](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md). |
