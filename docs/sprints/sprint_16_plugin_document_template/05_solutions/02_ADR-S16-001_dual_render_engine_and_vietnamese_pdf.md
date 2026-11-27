# [ADR-S16-001] Kiến Trúc Dual Render Engine, OOXML Coalescer & Chuẩn PDF Tiếng Việt

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | ADR-S16-001 / Quyết định kiến trúc (ADR) / Sprint 16 |
| Trạng thái / phiên bản / cập nhật | In Review (Self-reviewed — chờ Chủ dự án duyệt Design Ready) / 0.1 / 2026-11-27 |
| Owner / reviewer | Solution Architect / Self-reviewed (chờ Chủ dự án duyệt) |
| Đầu vào | [CONF-S16-001](../04_confirmation/01_CONF-S16-001_sprint_16_scope_and_ac.md) Q2, Q5, Q6, AC-04..AC-08, AC-16; [BENCH-S16-001](../03_benchmarks/01_BENCH-S16-001_document_template_benchmarks.md) L01, L05, L06 |
| Đọc trước / đọc tiếp | [SOL-S16-001](./01_SOL-S16-001_document_template_architecture.md) / [ADR-S16-002](./03_ADR-S16-002_three_tier_inheritance_and_unified_merge_context.md) |

---

## 1. Bối cảnh và vấn đề

`plugins/document-template` phải đáp ứng đồng thời hai nhóm tài liệu rất khác nhau đã chốt tại `Q2` và `Q5`:
1. **Tài liệu hành chính, hợp đồng pháp lý, bảng kê công thức (`.docx`, `.xlsx`)**: giữ nguyên định dạng Word/Excel gốc (lề, heading, điều khoản, công thức `=SUM(...)`) và cho phép chuyển đổi sang `.pdf` trung thực bố cục.
2. **Phiếu in nghiệp vụ, hóa đơn nhiệt & tem nhãn (`A4`, `A5`, `K80/K58`, `50x30 mm`)**: thiết kế trực quan trên Web, lặp tiêu đề bảng `thead` qua nhiều trang, **không cắt đôi khối chữ ký**, hỗ trợ tiếng Việt Unicode không lỗi dấu và gắn mã `Barcode 1D / QR / VietQR`.

Ngoài ra, theo `AGENTS.md` #8 và `docker-compose.yml`, môi trường phát triển tối giản chỉ chạy PostgreSQL + Redis (`npm run infra`), không ép dev lúc nào cũng phải bật container nặng.

---

## 2. Các phương án xem xét

| Phương án | Mô tả | Ưu điểm | Nhược điểm |
| :--- | :--- | :--- | :--- |
| **A. Thuần thư viện Java (OpenHTMLToPDF + POI tự convert PDF)** | Mọi render PDF (kể cả `.docx/.xlsx -> .pdf`) chạy trong JVM | Không cần container phụ | POI XWPF/XSSF tự chuyển PDF hay lệch bố cục phức tạp của Word/Excel; OpenHTMLToPDF hạn chế CSS Flexbox/Grid hiện đại |
| **B. Thuần Gotenberg (Chromium + LibreOffice)** | Toàn bộ HTML và Office đẩy qua Gotenberg REST | Chất lượng CSS `@page` & Office-to-PDF rất cao | Bắt buộc có Gotenberg đang chạy cả khi dev chạy unit/integration test tối giản |
| **C. Dual Engine + Worker Profile `doc-render` + Fallback In-JVM (Được chọn)** | **Gotenberg** (profile `doc-render`, RAM `512M`) làm engine chính cho CSS Paged Media & Office-to-PDF; **Apache POI 5.5.1** làm OOXML merger/formula shifter; **OpenHTMLToPDF** (nhúng font Unicode) làm fallback tự động khi không cấu hình Gotenberg | Đạt chất lượng in ấn cao nhất ở Staging/Prod/Full-QA nhưng vẫn chạy thông suốt Backend Test trên `npm run infra` tối giản | Cần kiểm soát đồng nhất bộ font Unicode giữa container Gotenberg và JAR fallback |

---

## 3. Quyết định kiến trúc

### 3.1. Nhánh OOXML (`.docx` & `.xlsx`) dùng Apache POI `5.5.1`
`plugins/pom.xml` đã khai báo `<poi.version>5.5.1</poi.version>`. Nhánh OOXML tự xây 3 thành phần chuẩn hóa không phụ thuộc SaaS ngoài:
1. **`DocxRunCoalescer` (Xử lý `EC-02`)**:
   - Microsoft Word và `<op-office-webapp-app>` thường chia nhỏ chuỗi `{{doc.code}}` thành nhiều thẻ XML `<w:r><w:t>{{</w:t></w:r><w:r><w:t>doc.code</w:t></w:r><w:r><w:t>}}</w:t></w:r>`.
   - Trước khi thay thế biến, engine duyệt từng `<w:p>` (cả thân văn bản, `<w:tbl>` ô bảng, `header*.xml` và `footer*.xml`), gộp văn bản liên tiếp trong vùng thẻ `{{...}}` về `<w:r>` đầu tiên của thẻ và giữ nguyên định dạng `<w:rPr>` của ký tự mở thẻ.
   - Hỗ trợ block lặp bảng `{{#each lines}}...{{/each}}` (nhân bản `<w:tr>` giữ nguyên độ rộng cột và border), block điều kiện `{{#if ...}}...{{/if}}` và chèn ảnh inline (`IMAGE_UPLOAD`, `SIGNATURE`, `QR`, `VietQR`) tính theo `EMU` giữ đúng tỷ lệ khung hình.
2. **`XlsxRowShifter` & `FormulaExpander` (Xử lý `EC-09`, `AC-07`)**:
   - Đánh dấu vùng lặp theo cú pháp marker trên hàng mẫu (`{{#each lines}}` ... `{{/each}}`).
   - Khi tập dữ liệu có `N` dòng (`N >= 0`), thực hiện `sheet.shiftRows(...)` cho toàn bộ dòng bên dưới để không đè lên dòng chữ ký/tổng cộng.
   - Tự động viết lại công thức (`SUM`, `SUBTOTAL`, `AVERAGE`, `COUNT`) có tham chiếu dải trong vùng lặp (ví dụ `=SUM(E10:E10)` thành `=SUM(E10:E34)` với `N = 25`), và gọi `FormulaEvaluator.evaluateAll()` (đồng thời đánh dấu `forceFormulaRecalculation = true`).
3. **`TemplateTagValidator` (`AC-04`, `BR-D11`)**:
   - Chạy ngay khi Upload, lưu từ `office-webapp`, hoặc trước Live Preview: kiểm tra cân bằng ngoặc `{{`/`}}`, đóng mở `{{#each}}`/`{{#if}}`, và đối chiếu đường dẫn biến với cây `MergeFieldDescriptor` của `entity_type / form_id`.
   - Trả về danh sách lỗi có vị trí đoạn/ô (`field_path`, `error_code`, `suggestion`) để hiển thị trực tiếp trên Split-View Studio.

### 3.2. Nhánh Visual Print & Label (`A4/A5/K80/K58/Tem mm`) & Render PDF
1. **DSL Cấu trúc Visual Template (`visual_layout` JSONB)**:
   - Lưu cấu trúc band-based chuẩn ERP: `pageConfig` (`paper_preset`, `width_mm`, `height_mm`, `orientation`, `margins_mm`, `columns_per_row` cho tem nhãn nhiều tem/hàng), `headerBand` (lặp mỗi trang), `bodyBlocks` (Grid thông tin 2–3 cột, Bảng dữ liệu lặp `thead`), `signatureBand` (2–5 cột ký tên), `footerBand` (`page_x_of_y`, `qr_verify`), và `customCss`.
   - Biên dịch DSL trên server sang HTML5/CSS Paged Media sạch (sanitize hoàn toàn chống SSRF/XSS, **chặn mọi URL ngoài whitelist nội bộ** khi render HTML).
2. **Quy tắc CSS Paged Media bắt buộc (`AC-06`, `EC-03`)**:
   - `@page { size: <width> <height>; margin: ...; }`
   - Lặp tiêu đề bảng: `thead { display: table-header-group; }`, `tfoot { display: table-footer-group; }`, `tr { break-inside: avoid; page-break-inside: avoid; }`
   - Khóa nguyên khối chữ ký: `.doctpl-signature-block { break-inside: avoid; page-break-inside: avoid; }`
3. **Chiến lược PDF Renderer (`Gotenberg` + Fallback `OpenHTMLToPDF`)**:
   - Cấu hình `@ConfigProperty(name = "doctpl.render.gotenberg-url", defaultValue = "")`.
   - Khi bật profile `doc-render` (`http://gotenberg:3000`):
     - HTML → PDF qua `POST /forms/chromium/convert/html` (đính kèm font cục bộ & ảnh đã render inline/base64, tắt truy cập mạng ngoài).
     - DOCX/XLSX → PDF qua `POST /forms/libreoffice/convert` (để bảo toàn chuẩn định dạng Word/Excel).
   - Khi không cấu hình `gotenberg-url` (môi trường dev tối giản):
     - HTML → PDF qua `OpenHTMLToPDF` (`PdfRendererBuilder`) nhúng sẵn bộ font Unicode tiếng Việt đóng gói trong `resources/fonts/` (`LiberationSerif`, `LiberationSans`, `Roboto`, `Inter`).
     - DOCX → PDF sử dụng chuyển đổi AST chuẩn cơ bản qua POI + HTML Paged Media fallback (đánh dấu header `X-Render-Engine: FALLBACK_IN_JVM` để QA nhận biết khi test đối chiếu).

### 3.3. Bộ hàm nghiệp vụ VN & Mã vạch (`AC-08`, `EC-06`, `BR-D11`)
| Thành phần | Đặc tả kỹ thuật |
| :--- | :--- |
| **`num2words_vi(amount, currency)`** | Dùng `BigDecimal`, chuẩn kế toán Việt Nam: xử lý chính xác `linh/lẻ`, `mươi/mười`, `mốt` (`21 -> hai mươi mốt`), `tư` (`24 -> hai mươi tư`), `lăm` (`15 -> mười lăm`), phân lớp `nghìn / triệu / tỷ / nghìn tỷ`, hậu tố `đồng chẵn` (hoặc đơn vị tiền tệ theo `catalog`). |
| **`num2words_en(amount, currency)`** | Chuẩn tiếng Anh thương mại (`One hundred twenty-five million VND only`). |
| **`formatCurrency`, `formatDateVi`** | Định dạng dấu ngăn cách thập phân/hàng nghìn theo locale (`vi-VN` / `en-US`), `Ngày DD tháng MM năm YYYY`. |
| **`vietQr(bankBin, accountNo, amount, purpose)`** | Sinh payload chuỗi tiêu chuẩn **EMVCo / Napas 247** kèm **CRC-16/CCITT-FALSE** và render ảnh PNG/SVG qua **ZXing core** (không phụ thuộc API ngoài mạng). |
| **`barcode1d` & `qrCode` & `qrVerify`** | Sinh bằng **ZXing core** (`Code128`, `EAN13`, `QR_CODE`) dưới dạng SVG vector sắc nét hoặc PNG `>= 300 DPI` cho máy in tem nhiệt. |
| **`ImageResizer` (`EC-06`)** | Chuẩn hóa ảnh `IMAGE_UPLOAD` / `SIGNATURE` trước khi nhúng: profile `EMAIL` (`maxWidth = 1200px`, `150 DPI`, JPEG quality `0.80`), profile `PRINT` (`maxWidth = 2400px`, `300 DPI`). Tự động giữ tỷ lệ khung hình, loại bỏ EXIF orientation lệch. |
| **`MissingFieldPolicy` (`BR-D11`)** | Chế độ `PREVIEW`: render `<span class="doctpl-missing-var">[MISSING: doc.xyz]</span>` tô nền vàng cảnh báo. Chế độ `ISSUE`: biến khuyết trả chuỗi rỗng `""`, tuyệt đối không in ra `{{...}}` hay `null`. |

---

## 4. Hệ quả và kiểm chứng

- **Ràng buộc triển khai**: Container `gotenberg/gotenberg:8` trong `docker-compose.yml` (profile `doc-render`) bắt buộc giới hạn `resources.limits.memory: 512M` và chạy trên mạng nội bộ không mở truy cập Internet ra ngoài để chống SSRF.
- **Kiểm chứng bắt buộc**:
  - Test tự động JUnit 5 tái hiện `EC-02` (file `.docx` có thẻ bị Word chia 3 XML runs), `EC-09` (file `.xlsx` `25` dòng với `=SUM(E10:E10)`), `EC-03` (bảng `120` dòng + khối chữ ký 4 cột không rách qua trang), `EC-06` (ảnh `4000x3000px` nén xuống PDF `< 5 MB`), `num2words_vi` (tới hàng tỷ + số lẻ) và tiếng Việt có dấu Unicode đầy đủ.

---

## 5. Lịch sử phiên bản

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-11-27 | Chốt kiến trúc Dual Render Engine, OOXML Coalescer/FormulaExpander và bộ hàm VN | Solution Architect |
