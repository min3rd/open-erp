# [ADR-S16-001] Kiến Trúc In-House Layout Engine (`PdfLayoutEngine`), OOXML Coalescer & Chuẩn PDF Tiếng Việt

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | ADR-S16-001 / Quyết định kiến trúc (ADR) / Sprint 16 |
| Trạng thái / phiên bản / cập nhật | Design Ready — Pending Owner Approval (Self-reviewed; `DR-S16-06` đã đóng ở mức tài liệu, chờ review độc lập) / 0.3 / 2026-12-05 |
| Owner / reviewer | Solution Architect / Self-reviewed (chờ Chủ dự án duyệt) |
| Đầu vào | [CONF-S16-001](../04_confirmation/01_CONF-S16-001_sprint_16_scope_and_ac.md) 1.1 (`Q2`, `Q5`, `Q6`, `AC-04`..`AC-08`, `AC-16`); [OPENQ-S16-001](../04_confirmation/02_OPENQ-S16-001_pre_solution_gap_analysis.md) 1.0 (`Q-S16-15`, `Q-S16-22`, `F-06`, `F-07`, `F-08`) |
| Đọc trước / đọc tiếp | [SOL-S16-001](./01_SOL-S16-001_document_template_architecture.md) / [ADR-S16-002](./03_ADR-S16-002_three_tier_inheritance_and_unified_merge_context.md) |

---

## 1. Bối cảnh và vấn đề

1. Theo `OPENQ-S16-001` (`Q-S16-15`, `Q-S16-22`), Chủ dự án chốt phương án **tự làm toàn bộ engine dàn trang và kết xuất PDF trong nội bộ hệ thống**, **không dùng container chuyển đổi ngoài (Gotenberg / LibreOffice)** và không sử dụng thư viện HTML-to-PDF LGPL (`OpenHTMLToPDF`).
2. Engine phải xử lý đồng thời hai nhóm nguồn mẫu:
   - **OOXML (`.docx`, `.xlsx`)**: trộn thẻ `{{tag}}`, giữ công thức Excel `=SUM(...)`, sau đó dàn trang và ghi ra `.pdf` tiếng Việt Unicode chuẩn xác.
   - **Visual Print & Label DSL (`A4`, `A5`, `K80/K58`, Tem nhãn `mm`)**: lặp tiêu đề bảng `thead`, giữ nguyên hàng bảng & khối chữ ký không bị cắt đôi (`keep-together`), đánh số `Trang X / Y`, chèn ảnh/chữ ký/Watermark/`Barcode 1D`/`QR Verify`/`VietQR`.

---

## 2. Các phương án xem xét

| Phương án | Mô tả | Đánh giá |
| :--- | :--- | :--- |
| **A. Gotenberg (Chromium + LibreOffice) + OpenHTMLToPDF** | Dùng container ngoài và thư viện LGPL | **Loại bỏ** theo `Q-S16-15` & `Q-S16-22` (Chủ dự án chốt tự làm toàn bộ, tránh container nặng và phụ thuộc LGPL). |
| **B. In-House `PdfLayoutEngine` trên nền Apache POI + Apache PDFBox + ZXing (Được chọn)** | Tự xây bộ chuyển đổi `DocLayoutAst` + thuật toán đo chữ/ngắt dòng/phân trang trong JVM; dùng **Apache PDFBox** (Apache-2.0) làm bộ ghi PDF stream/subset font và **ZXing** (Apache-2.0) làm bộ sinh mã vạch/QR. | Đáp ứng `100%` quyết định tự chủ `Q-S16-15`/`Q-S16-22`, 0 container render phụ trợ, 100% license Apache-2.0. Đòi hỏi cổng spike kiểm chứng sớm (`M3.0`) với bộ fixture thật để kiểm soát rủi ro lệch trang Word phức tạp. |

---

## 3. Quyết định kiến trúc: Pipeline `InHousePdfLayoutEngine`

### 3.1. Interface nội bộ & Mô hình tài liệu trung gian (`DocLayoutAst`)

Toàn bộ phần render PDF đứng sau một interface nội bộ duy nhất `PdfLayoutEngine` để tách rời hợp đồng API/DB khỏi chi tiết thuật toán dàn trang:

```
┌───────────────────────────┐   ┌───────────────────────────────┐
│ Nhánh OOXML (POI 5.5.1)   │   │ Nhánh Visual Print & Label    │
│ - DocxRunCoalescer (EC-02)│   │ - visual_layout JSONB DSL     │
│ - XlsxRowShifter (EC-09)  │   │ - Page/Margins/Bands/Barcode  │
│ - DocxLayoutMapper        │   │ - VisualDslLayoutMapper       │
│ - XlsxLayoutMapper        │   └───────────────┬───────────────┘
└─────────────┬─────────────┘                   │
              └──────────────┬──────────────────┘
                             ▼
              ┌──────────────────────────────┐
              │       DocLayoutAst           │
              │ (PageSpec, Header/Footer,    │
              │  Paragraph, StyledRun, Table │
              │  KeepTogetherBlock, Image)   │
              └──────────────┬───────────────┘
                             ▼
              ┌──────────────────────────────┐
              │  InHousePdfLayoutEngine      │
              │ - TTF Metrics & VN Word Wrap │
              │ - Pagination, thead Repeat   │
              │ - Signature Keep-Together    │
              │ - Page X/Y & Watermark Layer │
              └──────────────┬───────────────┘
                             ▼
              ┌──────────────────────────────┐
              │  PdfBoxStreamWriter (PDFBox) │
              │ - Embed TTF Subset + ToUnicode│
              │ - Vector Tables & Images     │
              └──────────────────────────────┘
```

### 3.2. Nhánh OOXML (`.docx` & `.xlsx`) dùng `Apache POI 5.5.1`
1. **`DocxRunCoalescer` (`EC-02`)**: Hợp nhất các XML `<w:r>/<w:t>` bị Word chia cắt trong phạm vi `{{...}}` (tại thân văn bản, ô bảng `<w:tbl>`, `header*.xml`, `footer*.xml`) về `<w:r>` đầu tiên, giữ nguyên `<w:rPr>`. Hỗ trợ `{{#each lines}}...{{/each}}`, `{{#if ...}}...{{/if}}`, và chèn ảnh inline tính theo `EMU` giữ nguyên tỷ lệ.
2. **`XlsxRowShifter` & `FormulaExpander` (`EC-09`, `AC-07`)**: Dịch chuyển dòng bên dưới vùng lặp `sheet.shiftRows(...)`, tự mở rộng dải công thức (`=SUM(E10:E10)` → `=SUM(E10:E34)`), chạy `FormulaEvaluator.evaluateAll()` và bật `forceFormulaRecalculation = true`.
3. **`TemplateTagValidator` (`AC-04`, `BR-D11`)**: Kiểm tra cân bằng `{{`/`}}`, đóng mở block `{{#each}}`/`{{#if}}`, đối chiếu biến với `MergeFieldDescriptor` ngay khi upload/sync từ `office-webapp` hoặc trước Live Preview.
4. **`DocxLayoutMapper` & `XlsxLayoutMapper`**:
   - Với `.docx`: ánh xạ section (`w:pgSz`, `w:pgMar`), paragraph (`w:jc`, line spacing, indent), run (font, size, bold/italic/underline/color), table (`w:tblGrid` column widths, cell borders, shading, `w:tblHeader` lặp đầu trang, `w:cantSplit`), header/footer và ảnh DrawingML sang `DocLayoutAst`.
   - Với `.xlsx`: đọc vùng in (`PrintArea` hoặc vùng dữ liệu thực), độ rộng cột/chiều cao hàng, merge cell, border, định dạng số/ngày đã tính từ `FormulaEvaluator`, tự chia trang ngang/dọc theo cấu hình `FitToPage` / `Scale` để dựng `DocLayoutAst`.

### 3.3. Bộ dàn trang `InHousePdfLayoutEngine` & Ghi PDF `Apache PDFBox`
1. **Đo chữ & Ngắt dòng Tiếng Việt**: Nạp file `.ttf` đóng gói sẵn trong `resources/fonts/` (`LiberationSerif`, `LiberationSans`, `Roboto`, `Inter`) qua `PDType0Font.load(doc, stream, true)` (bật `embedSubset = true`). Tính bề rộng chuỗi tiếng Việt dựng sẵn Unicode NFC theo glyph advance width thực tế của font TTF, ngắt dòng theo ranh giới từ và xuống dòng cứng `\n`.
2. **Phân trang & Giữ nguyên khối (`EC-03`, `AC-06`)**:
   - Lặp lại `HeaderBand` / `FooterBand` và tính động `Trang X / Y` bằng cơ chế **2-pass layout** (Pass 1 dàn trang lấy tổng số trang `Y`, Pass 2 ghi `Trang X / Y` và vẽ nội dung).
   - Bảng có `repeatHeader = true`: tự động chèn lại hàng `thead` lên đầu trang mới khi bảng tràn trang.
   - Bọc mỗi hàng bảng (`tr`) và **Khối Chữ Ký 2–5 cột** trong `KeepTogetherBlock`: nếu chiều cao còn lại trên trang `< blockHeight` (và `blockHeight <= usablePageHeight`), đẩy toàn bộ khối sang trang kế tiếp để không bao giờ rách đôi.
3. **Lớp Watermark (`EC-04`, `AC-09`)**: Vẽ chữ chìm xoay `-35 deg` với `PDExtendedGraphicsState` (`setNonStrokingAlphaConstant(0.16f)`) trực tiếp vào content stream của mọi trang PDF ở chế độ `DRAFT`, `PENDING_APPROVAL`, `CANCELLED`, hoặc `COPY #N`.

### 3.4. Bộ hàm nghiệp vụ VN, Mã vạch & Nén ảnh (`AC-08`, `EC-06`, `BR-D11`)
- **`num2words_vi` / `num2words_en`**: `BigDecimal`, chuẩn kế toán VN (*linh/lẻ, mốt/tư/lăm, nghìn/triệu/tỷ đồng chẵn*).
- **`vietQr`**: Sinh chuỗi payload EMVCo/Napas 247 + CRC-16/CCITT-FALSE, render PNG/SVG bằng `ZXing core`.
- **`barcode1d` / `qrVerify`**: `ZXing core` (`Code128`, `EAN13`, `QR_CODE`) ở độ phân giải vector/`>= 300 DPI`.
- **`ImageResizer` (`EC-06`)**: Dùng JDK `javax.imageio.ImageIO` + `BufferedImage` (`SCALE_SMOOTH` / `RenderingHints.VALUE_INTERPOLATION_BICUBIC`) nén ảnh `IMAGE_UPLOAD`/`SIGNATURE` theo profile `EMAIL` (`maxWidth = 1200px`, `150 DPI`, JPEG `0.80`) hoặc `PRINT` (`maxWidth = 2400px`, `300 DPI`) để PDF đính kèm Email gọn `< 5 MB`.
- **`MissingFieldPolicy` (`BR-D11`)**: `PREVIEW` hiển thị badge cảnh báo biến thiếu; `ISSUE` xuất chuỗi rỗng sạch, cấm lộ `{{...}}` hoặc `null`.

### 3.5. Kiểm kê thư viện & License (`F-08`)

| Thư viện | Mục đích | License | Ghi chú |
| :--- | :--- | :--- | :--- |
| `org.apache.poi:poi-ooxml` (`5.5.1`) | Đọc/trộn `.docx` & `.xlsx`, tính công thức | `Apache-2.0` | Đã khai báo sẵn trong `plugins/pom.xml` |
| `org.apache.pdfbox:pdfbox` (`3.0.x`) | Ghi PDF stream, nhúng TTF subset `ToUnicode`, ghép PDF `Batch` | `Apache-2.0` | Chỉ dùng làm PDF writer/merger; toàn bộ layout do S16 tự xây |
| `com.google.zxing:core` (`3.5.x`) | Sinh ma trận `Code128`, `EAN13`, `QR_CODE`, `VietQR` | `Apache-2.0` | Không phụ thuộc dịch vụ ngoài |
| `javax.imageio` (JDK 21) | Resize & nén JPEG ảnh `IMAGE_UPLOAD` | `GPLv2+CE` (JDK chuẩn) | Có sẵn trong Java 21 runtime |

---

## 4. Kế hoạch Spike Kiểm Chứng (`M3.0`, 3–5 ngày) & Bộ Fixture Nghiệm Thu `AC-06`

Theo `OPENQ-S16-001` Mục 5 & Mục 6: để tránh rủi ro trễ dây chuyền sang Sprint 13–15 khi tự làm toàn bộ layout Word/Excel → PDF, nhóm phát triển **bắt buộc thực hiện cổng Spike `M3.0` (3–5 ngày)** trước khi khóa toàn bộ ước lượng `M3`:

| Fixture thật bắt buộc | Nội dung kiểm chứng | Tiêu chí đạt & Giới hạn cam kết `AC-06` |
| :--- | :--- | :--- |
| **Fixture 1 (`.docx` Hợp đồng)** | Hợp đồng kinh tế 10–15 trang tiếng Việt Unicode, Heading, đoạn căn đều, bảng điều khoản/hàng hóa tràn trang và khối chữ ký 4 cột | 100% ký tự tiếng Việt copy/search được (`ToUnicode` chuẩn, không mất dấu); lặp `thead`; khối chữ ký không rách; tổng số trang sai lệch tối đa `<= ±1 trang` so với Microsoft Word/LibreOffice và không đè/mất chữ. |
| **Fixture 2 (`.xlsx` Bảng kê)** | Bảng kê báo giá/công nợ 120 dòng có công thức `=SUM(E10:E10)` dịch thành `=SUM(E10:E129)` và ô tổng cuối trang | Giá trị tính toán đúng 100%, không tràn cắt chữ trong cột đã cấu hình `PrintArea` / `FitToPage`, ngắt trang sạch theo bảng. |
| **Fixture 3 (Visual Print + Label)** | Phiếu A4 120 dòng + 3 ảnh `IMAGE_UPLOAD` `8 MB` + chữ ký `SIGNATURE` + Tem `50x30 mm` (`Code128` + `QR`) | Kích thước PDF PageBox chính xác `mm`, QR/Barcode quét đọc được ở `300 DPI`, dung lượng PDF chế độ Email `< 5 MB`. |

### 4.1. Cổng Go/No-Go `M3.0` & xử lý FAIL (`DR-S16-06` — Closed)

| Hạng mục | Quy định |
| :--- | :--- |
| Fixture IDs | `FIX-S16-M30-01` (`.docx` hợp đồng 10–15 trang), `FIX-S16-M30-02` (`.xlsx` bảng kê 120 dòng), `FIX-S16-M30-03` (Visual A4 120 dòng + Tem `50x30 mm`). Checksum `sha256` của từng file được ghi vào report và migration/QA fixture manifest; fixture đổi ⇒ bump ID (`-01a`) và chạy lại gate. |
| Artifact bắt buộc | `spike-report-s16-m30.md` gồm: môi trường (JDK/POI/PDFBox/font version), checksum fixture, lệnh chạy, PDF kết quả + ảnh từng trang, bảng sai lệch số trang/ký tự/overlap, thời gian render, bộ nhớ đỉnh, kết luận `GO` / `NO_GO` / `GO_WITH_LIMITS`, danh sách giới hạn `AC-06` được cam kết. |
| Người quyết định | Solution Architect đề xuất; **Chủ dự án quyết định** go/no-go trong Gate Design Ready hoặc một quyết định riêng có ngày/người ký. QA lead xác nhận số đo; PM ghi vào `PLAN`/`TRACE`. |
| Tiêu chí GO | Cả 3 fixture: 100% ký tự tiếng Việt copy/search được, không mất dấu; `.docx`/`.xlsx` sai lệch tổng trang `<= ±1` so với Word/LibreOffice; không đè/mất chữ; `thead` lặp; khối chữ ký không rách; PDF Email `< 5 MB`; QR/Barcode đọc được ở 300 DPI. |
| Xử lý FAIL | `M3` **không được khóa**, `AC-06` giữ `Not Run`, **không mở code đại trà** cho layout ngoài phạm vi. Architect trình 3 phương án: giảm cam kết fixture, bổ sung thời gian/nhân lực, hoặc quay lại `CONF` xin đổi engine. Chủ dự án chọn; mọi thay đổi scope phải qua `CONF`/`OPENQ` gate mới. |
| GO_WITH_LIMITS | Được phép chỉ khi giới hạn được ghi thành danh sách đóng (loại tài liệu, tính năng layout bị loại) trong `ADR`, `TRACE`, User Guide và thông báo cho Chủ dự án; các mục ngoài danh sách vẫn `Not Run`, không tuyên bố đạt `AC-06`. |
| Thời điểm | Đầu `M3`, trước khi ước lượng/khóa `M3` và trước khi mở task layout. Không chạy spike song song với code đại trà. |

> [!WARNING]
> **Ràng buộc phạm vi cam kết (`OPENQ-S16-001` §5)**: Nếu kết quả Spike `M3.0` cho thấy sai lệch bố cục nghiêm trọng đối với `.docx` phức tạp (như floating anchor, nested table nhiều cấp), Architect phải báo cáo ngay Chủ dự án trước khi cam kết `AC-06` cho nhóm tài liệu ngoài 3 mẫu cấu trúc chuẩn thuộc bộ fixture trên. Report/checksum/decision là điều kiện đóng `DR-S16-06`; tài liệu này chỉ chốt **quy trình**, việc chạy spike thuộc `M3.0`.

---

## 5. Lịch sử phiên bản

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-11-27 | Thiết kế Dual Engine (Gotenberg + OpenHTMLToPDF + POI) | Solution Architect |
| 0.2 | 2026-11-27 | Viết lại theo `Q-S16-15`, `Q-S16-22`, `F-06..F-08`: bỏ Gotenberg/OpenHTMLToPDF, dùng `InHousePdfLayoutEngine` + `PDFBox` + `ZXing`, bổ sung bảng license và kế hoạch Spike 3–5 ngày + 3 fixture thật | Solution Architect |
| 0.3 | 2026-12-05 | Đóng `DR-S16-06`: fixture IDs/checksum, artifact report, người quyết định, tiêu chí GO/GO_WITH_LIMITS và xử lý FAIL không mở code đại trà | Solution Architect |
