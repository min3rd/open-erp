# [TR-S16-001] QA Live Sprint 16 — Document Template Studio (một báo cáo duy nhất)

| Thuộc tính | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TR-S16-001 / Consolidated QA Report / Sprint 16 |
| Trạng thái | **PASS (live)** — 0 bug `Critical`/`High`; giao diện được thiết kế lại 2026-12-06; tồn đọng Medium/Low ghi tại §8 |
| Ngày / baseline | 2026-12-06 / Docker dev stack + working tree `develop` |
| Môi trường | PostgreSQL 16.16 (`openerp-postgres-primary`), Redis 7, MinIO 9000, Mailpit 8025, plugin container `openerp-plugin-document-template-1-0-0`, web dev 4200, backend gateway 8088 |
| Tenant QA | `integration-office` (`815326cf-1a59-4c18-bb70-605399d6c6d8`), user `integration@example.com` |
| Bằng chứng ảnh | Toàn bộ tại [08_testing/evidence](./evidence/) — ảnh theo luồng nghiệp vụ, không ảnh chức năng rời rạc |
| Phiên bản / cập nhật | 2.3 / 2026-12-06 |
| Quy tắc báo cáo | Đây là **báo cáo QA duy nhất** của Sprint 16; không tạo báo cáo QA thứ hai |

---

## 1. Tóm tắt điều hành

Sprint 16 được QA trên hạ tầng Docker thật: Core migration `V9.1.0` đã đăng ký plugin, cài plugin vào tenant qua API install, migration 16 bảng + 2 seed chạy trong schema `tenant_815326cf_document_template`, plugin container ACTIVE và UI manifest trả screen + slot. Các luồng nghiệp vụ đã đi qua trình duyệt thật (Chrome headless CDP, 1440×1000) và API gateway thật.

| Kết quả | Giá trị |
| :--- | :--- |
| Plugin | `document-template@1.0.0` — `ACTIVE` |
| Schema | `tenant_815326cf_document_template` |
| Seed templates | `HR_LABOR_CONTRACT`, `FORM_DYNAMIC_REQUEST` (`SYSTEM`, PUBLISHED) |
| Templates/versions | 6 templates / 7 versions |
| Outputs | 28 snapshot (PDF/DOCX/XLSX/HTML; PRINT/EXPORT/BATCH/EMAIL_ATTACHMENT) |
| Emails | 6 log `SENT`; Mailpit nhận 6 message |
| Batch jobs | 8 job (MERGED_PDF + BULK_ZIP) |
| Audit log | 3 approval entry (submit/approve/SoD) |
| Browser errors | **0 `console.error`, 0 page error** trong các luồng document-template |
| UI overflow | 1440×1000 và 390×844: `scrollWidth == innerWidth` |

---

## 1a. Phạm vi và truy vết AC

Nguồn AC: [CONF-S16-001 1.1](../04_confirmation/01_CONF-S16-001_sprint_16_scope_and_ac.md). Chỉ ghi `Pass` khi có actual/expected và bằng chứng; phần `Not Run`/`Pass một phần` không quy đổi thành Pass.

| AC | Luồng/kiểm chứng | Kết quả | Ghi chú |
| :--- | :--- | :--- | :--- |
| AC-01 | F-01, F-04, F-05, F-06 | Pass | Tenant isolation, signed URL và prefix tenant quan sát qua UI/API |
| AC-02 | F-01, F-02, F-04 | Pass | Resolve TENANT override và fallback SYSTEM qua API |
| AC-03 | F-02, F-03 | Pass | Merge-fields, 10 trường employee, formatter allowlist |
| AC-04 | F-03 | Pass một phần | Upload DOCX và tạo version DRAFT Pass; delegation office-webapp `Not Run` (fallback `DIRECT_UPLOAD_ONLY`) |
| AC-05 | F-02 | Pass một phần | Canvas/preview A4 Pass; khổ K80/tem mm `Not Run` |
| AC-06 | F-02, F-04 | Pass một phần | PDF tiếng Việt và preview Pass; bảng >=100 dòng/PDF fixture fidelity `Not Run` |
| AC-07 | F-04 | Pass | Xuất DOCX/XLSX từ output history |
| AC-08 | F-02, F-04 | Pass một phần | Formatter allowlist và dữ liệu preview Pass; num2words/IMAGE/SIGNATURE/VietQR chưa có ảnh riêng |
| AC-09 | F-03, F-04 | Pass | Watermark DRAFT và copy number trên output |
| AC-10 | F-06 | Pass | QR token hợp lệ, khớp chứng từ PUBLISHED |
| AC-11 | F-05 | Pass một phần | SMTP gửi 6 email SENT; provider webhook `Not Run` |
| AC-12 | F-05 | Pass một phần | Merged PDF + ZIP <=20 Pass; batch >20 async `Not Run` |
| AC-13 | F-01, F-02 | Pass | 2 seed SYSTEM và slot manifest; tích hợp S13–S15 chưa áp dụng |
| AC-14 | F-03, F-04 | Pass | Version cũ và output snapshot còn đọc lại được |
| AC-15 | F-02 | Pass | Dữ liệu liên plugin qua gateway; diagnostics allowlist đúng |
| AC-16 | — | Not Run | Auto-resize ảnh IMAGE chưa có trong scope lần chạy này (§8) |
| AC-17 | Kiểm chứng API §8 | Pass | API smoke trả code chuẩn; chưa thay browser QA |
| AC-18 | F-01, F-04, F-05 | Pass | Sticky Table, đổi cột, lọc/sort và context menu |
| AC-19 | Tất cả flow + build | Pass | Drawer/nested route, F5, i18n, zero emoji; không có `.spec.ts` |
| AC-20 | §8 | Pass | Backend 8/8 PostgreSQL/Redis thật; CDP desktop/mobile 0 console error |
| AC-21 | F-03, F-06 | Pass | SoD publish, audit 3 entry và settings tenant |
| AC-22 | — | Not Run | Form tham số động chưa có fixture trong lần chạy này |

---

## 2. Luồng 1 — Quản lý kho mẫu & tạo mẫu

**Kịch bản:** đăng nhập tenant → mở ứng dụng `document-template` → xem 2 mẫu SYSTEM + các bản override → mở drawer tạo mẫu.

![Kho mẫu](evidence/flow-01-template-registry.png)

*Hình 1 — Kho mẫu sau thiết kế lại: tiêu đề trang rõ ràng, tìm kiếm/lọc theo phân hệ–trạng thái–phạm vi, nút **Thiết kế** trên từng dòng, Sticky Table và bảng chọn cột trong drawer.*

![Drawer tạo mẫu](evidence/flow-02-create-template-drawer.png)

*Hình 2 — Drawer tạo mẫu chia nhóm **Mẫu / Thiết kế / Phạm vi**, đánh dấu trường bắt buộc, giữ nguyên ngữ cảnh kho mẫu phía sau. Không dùng modal.*

**Kiểm chứng API:** `GET /templates` trả 2 seed + override; `POST /templates/{id}/clone-override` tạo bản TENANT; `resolve?entity_type=employee` trả `resolved_from=TENANT`, version 1.

---

## 3. Luồng 2 — Studio thiết kế, đa nguồn dữ liệu & xem trước

**Kịch bản:** mở bản override TENANT → kiểm tra 3 vùng Studio → chọn nguồn dữ liệu → mở Data Source Designer 5 bước → xem trước PDF.

![Studio thiết kế](evidence/flow-03-studio-design.png)

*Hình 3 — Studio 3 vùng sau thiết kế lại: panel trái **Thành phần/Lớp** (palette nhấn để thêm hoặc kéo thả), canvas A4 ở giữa, panel phải **Xem trước PDF/Thuộc tính**. Nguồn ONE/MANY và trạng thái VALIDATED hiển thị thật.*

![Nguồn dữ liệu](evidence/flow-04-studio-sources.png)

*Hình 4 — Tab Nguồn dữ liệu dạng master–detail: danh sách nguồn bên trái, bảng field path/alias/type/sensitivity bên phải; diagnostics nguồn `branch` báo `PLUGIN_DATA_QUERY_NOT_ALLOWED` đúng allowlist; preview 40% thấy toàn trang.*

![Source Designer bước 1](evidence/flow-05-source-designer-step1.png)

*Hình 5 — Data Source Designer bước 1: catalog thật dạng thẻ, trạng thái khả dụng ONE/MANY; chọn thẻ rồi bấm **Tiếp tục**, không tự nhảy bước. Stepper 5 bước và footer luôn hiển thị.*

![Source Designer bước 3](evidence/flow-06-source-designer-step3.png)

*Hình 6 — Bước 3 ánh xạ trường: alias, kiểu dữ liệu, badge PII/INTERNAL, formatter allowlist cho 10 trường employee.*

![Live preview](evidence/flow-07-live-preview.png)

*Hình 7 — Live Preview PDF: dữ liệu thật `Nguyễn Văn An / EMP-0001`, bảng quá trình công tác, khối chữ ký, QR, footer Trang 1/1; zoom mặc định 40% vừa panel.*

**Kiểm chứng API:** `GET /merge-fields` trả đủ sources/fields; `POST /data-sources/validate` trả `valid=true`, `diagnostics=[]` sau khi đồng bộ schema seed; `POST /data-sources/preview` trả 1 dòng employee thật; `POST /versions/{id}/preview` trả **PDF 23–24 KB** (`application/pdf`) và HTML 4.7 KB.

---

## 4. Luồng 3 — Mẫu tệp Office & phát hành

![Office upload](evidence/flow-03b-office-upload.png)

*Hình 8 — Phiên bản `v2 DRAFT` sau khi upload `sample-edited.docx` thật qua API gateway; card Mẫu tệp Office hiển thị `DOCX`; preview có watermark `BẢN NHÁP`.*

**Kiểm chứng API:** `POST /templates/{id}/versions` → 201; `POST .../upload-office` multipart → `DOCTPL_OFFICE_TEMPLATE_UPLOADED`, `source_sha256=5efd993b...`, `validation_errors=[]`.
**Phát hành/SoD:** `PUT /settings/policy/sod` → `RELAXED_SINGLE_APPROVER` (tenant 1 approver) → submit → approve → version `PUBLISHED`; approval log ghi 3 entry. UI SoD hiển thị đúng ở Hình 12.

---

## 5. Luồng 4 — In / Xuất / Tải tệp

![Lịch sử xuất](evidence/flow-08-output-history.png)

*Hình 9 — Lịch sử 28 bản xuất: PDF/DOCX/XLSX/HTML; action PRINT/EXPORT/BATCH/EMAIL_ATTACHMENT; watermark `NONE`/`COPY_N`; copy number 0/2/3/4/5; SHA-256; Signed URL.*

**Kiểm chứng API:**

| Case | Kết quả |
| :--- | :--- |
| Render PDF `PRINT` | 201 `DOCTPL_OUTPUT_RENDERED`; snapshot `ac18cee9…`; copy number tăng theo lần in |
| Render DOCX | 201 `DOCTPL_OUTPUT_RENDERED`; SHA-256 `4e5ec73b…` |
| Render XLSX | 201 `DOCTPL_OUTPUT_RENDERED`; SHA-256 `4e3d7bb7…` |
| Render HTML | 201 `DOCTPL_OUTPUT_RENDERED`; SHA-256 `5a75f2c2…` |
| Signed URL | `GET` không Bearer → 200 `application/octet-stream`, `Content-Disposition: attachment`, 24.576 bytes PDF |
| Revoke / Reprint | API + audit ledger có mặt; UI Context Menu hiển thị |

---

## 6. Luồng 5 — Gửi Email, In gộp / ZIP hàng loạt

![Email log](evidence/flow-09-email-log.png)

*Hình 10 — 6 email `ĐÃ GỬI` tới `qa-doctpl@example.com`, subject/body thật; Mailpit nhận đủ 6 message.*

![Batch jobs](evidence/flow-10-batch-jobs.png)

*Hình 11 — Batch jobs: 7 `GỘP PDF` + 1 `BULK ZIP`; các job sau phát hành `HOÀN TẤT` (2/2), job trước phát hành `THẤT BẠI` (0/2) giữ lại làm bằng chứng lỗi nghiệp vụ.*

**Kiểm chứng API:** `POST /emails/send` → `DOCTPL_EMAIL_QUEUED` → `SENT` (Mailpit 1025); `POST /batch-jobs` `MERGED_PDF` 2 records → `COMPLETED`; `BULK_ZIP` 1 record → `COMPLETED`; signed download URL issue thành công.

---

## 7. Luồng 6 — Cài đặt & Xác thực QR bản giấy

![Cài đặt email](evidence/flow-11-settings-mail.png)

*Hình 12 — Cài đặt → Kênh email: bảng kênh, nút thêm kênh, tooltip giới hạn SMTP thường vs Provider Webhook.*

![Chính sách SoD](evidence/flow-12-settings-sod.png)

*Hình 13 — Chính sách SoD theo tenant: `RELAXED_SINGLE_APPROVER`, số approver = 1, lý do bắt buộc, badge cảnh báo và audit.*

![QR Verify](evidence/flow-13-verify.png)

*Hình 14 — Xác thực bản giấy: token `dtv1…`, kết quả `HỢP LỆ`, mã chứng từ `HR_LABOR_CONTRACT-6FAA0712`, trạng thái nguồn `PUBLISHED`, thời điểm phát hành/xác thực.*

**Kiểm chứng API:** `GET /api/v1/public/document-verify/{token}` (Core public route) → 200 `DOCTPL_QR_VERIFY_SUCCESS`, `status=VALID`; token sai → `DOCTPL_QR_TOKEN_INVALID`.

---

## 7a. Thiết kế lại giao diện (2026-12-06)

- **Thanh điều hướng**: bỏ 5 tab dạng nút chen chúc; dùng nav ngang có icon + nhãn, gạch chân accent, vùng chạm 40px trên mobile.
- **Kho mẫu**: tiêu đề trang, toolbar tìm kiếm/lọc có nhãn, drawer **Cột hiển thị** (ẩn/hiện + đổi thứ tự + khôi phục), nút **Thiết kế** trên từng dòng, drawer chi tiết mẫu (thông tin + hành động nhanh). Bấm dòng mở chi tiết; double-click mở Studio.
- **Studio**: 3 vùng rõ ràng; panel trái chuyển giữa **Thành phần/Lớp** và **Nguồn dữ liệu**; palette nhấn để thêm hoặc kéo thả; panel phải chuyển giữa **Xem trước PDF** và **Thuộc tính**; thanh trạng thái trang/toạ độ/zoom; nhãn "Có thay đổi chưa lưu".
- **Nguồn dữ liệu**: master–detail, bảng trường gọn 6 cột, không còn bảng tràn sang panel preview.
- **Data Source Designer**: drawer rộng hơn, stepper rõ, nút **Tiếp tục/Quay lại/Lưu** cố định, chọn nguồn không tự nhảy bước.
- **Route-driven**: sửa lỗi `ngOnInit` xoá query khi plugin host tạo lại element; drawer/tab/zoom/nguồn sống sót qua F5 và Back/Forward.
- **Ẩn/hiện panel**: panel trái/phải có nút toggle trên header và dải mở lại ở mép; **chế độ tập trung** ẩn cả hai, tự zoom canvas 75%, thoát thì trả zoom cũ; trạng thái `left=0`/`right=0` nằm trên URL. Khi đóng query, plugin gửi `?` rỗng để Core host không giữ query cũ.
- **Hạ tầng dev**: bổ sung proxy `/plugins-runtime` trong `proxy.conf.json` và `proxy.docker.conf.json` để nạp bundle plugin khi `apiBaseUrl=''`.
- **Kiểm chứng**: CDP 1440×1000 và 390×844, `scrollWidth == innerWidth`, 0 `console.error`; click palette thêm phần tử và mở đúng tab Thuộc tính; F5 mở lại drawer chi tiết; ảnh flow-01…13 đã chụp lại theo giao diện mới.

## 7b. Evidence index

| Hình | File | Flow | Viewport | Ngày / version |
| :--- | :--- | :--- | :--- | :--- |
| 1 | `evidence/flow-01-template-registry.png` | F-01 | 1440×1000 | 2026-12-06 / 2.3 |
| 2 | `evidence/flow-02-create-template-drawer.png` | F-01 | 1440×1000 | 2026-12-06 / 2.3 |
| 3 | `evidence/flow-03-studio-design.png` | F-02 | 1440×1000 | 2026-12-06 / 2.3 |
| 4 | `evidence/flow-04-studio-sources.png` | F-02 | 1440×1000 | 2026-12-06 / 2.3 |
| 5 | `evidence/flow-05-source-designer-step1.png` | F-02 | 1440×1000 | 2026-12-06 / 2.3 |
| 6 | `evidence/flow-06-source-designer-step3.png` | F-02 | 1440×1000 | 2026-12-06 / 2.3 |
| 7 | `evidence/flow-07-live-preview.png` | F-02 | 1440×1000 | 2026-12-06 / 2.3 |
| 8 | `evidence/flow-03b-office-upload.png` | F-03 | 1440×1000 | 2026-12-06 / 2.3 |
| 9 | `evidence/flow-08-output-history.png` | F-04 | 1440×1000 | 2026-12-06 / 2.3 |
| 10 | `evidence/flow-09-email-log.png` | F-05 | 1440×1000 | 2026-12-06 / 2.3 |
| 11 | `evidence/flow-10-batch-jobs.png` | F-05 | 1440×1000 | 2026-12-06 / 2.3 |
| 12 | `evidence/flow-11-settings-mail.png` | F-06 | 1440×1000 | 2026-12-06 / 2.3 |
| 13 | `evidence/flow-12-settings-sod.png` | F-06 | 1440×1000 | 2026-12-06 / 2.3 |
| 14 | `evidence/flow-13-verify.png` | F-06 | 1440×1000 | 2026-12-06 / 2.3 |

14/14 ảnh nghiệm thu được nhúng trong các mục flow; không còn file evidence orphan trong lần chạy hiện hành.

## 8. Kiểm chứng build, hạ tầng và tồn đọng

| Hạng mục | Kết quả |
| :--- | :--- |
| Core migration | `V9.1.0` applied; slot `core.document.print-actions` + plugin catalog/version + 13 permission |
| Plugin install | `PLUGIN_INSTALL_SUCCESS`, status `ACTIVE`, schema `tenant_815326cf_document_template` |
| Plugin manifest validate | `plugin.json OK (16 entities, 13 permissions, 1 contribution)` |
| Backend unit test | **8/8 PASS** (`FormatterServiceTest`, `TemplateExpressionsTest`) |
| Backend package + Core compile | PASS |
| Angular build | PASS (`document-template:ui:build`) — 782 kB initial, không warning template |
| i18n strict | PASS 13/13 locale |
| Browser CDP | 0 `console.error`, 0 page error; 1440×1000 & 390×844 overflow 0; click-to-add + F5 drawer + panel toggle/focus PASS |
| PostgreSQL/Redis/MinIO/Mailpit | Đã dùng PostgreSQL/Redis/Mailpit thật; MinIO đang chạy nhưng plugin đang dùng local blob fallback |
| Tồn đọng | Giao diện mới đã QA desktop/mobile; Office WebApp delegation proxy chưa cấu hình (fallback `DIRECT_UPLOAD_ONLY`); Provider webhook email chưa test; Batch >20 async và PDF fixture fidelity chưa đo; ảnh IMAGE auto-resize chưa có |

### Lỗi phát hiện & đã sửa trong QA (không còn mở)

| Mã nội bộ | Mô tả | Trạng thái |
| :--- | :--- | :--- |
| QA-16-01 | SYSTEM seed guard `RETURN OLD` làm UPDATE `active_version_id` bị revert | Fixed (`RETURN NEW` cho UPDATE) |
| QA-16-02 | Seed migration không tìm được tenant khi ledger chưa ghi schema | Fixed (resolve theo prefix schema) |
| QA-16-03 | Thiếu `created_at` ở 5 bảng làm query descriptor fail | Fixed (DDL + live schema) |
| QA-16-04 | Clone override copy data source từ version đích thay vì version nguồn | Fixed |
| QA-16-05 | Seed field `work_email`/`phone` cardinality là object do gọi helper sai | Fixed + đồng bộ schema hash |
| QA-16-06 | Plugin container fail vì `doctpl.pdf.font-path` rỗng | Fixed (DejaVu default) |
| QA-16-07 | JWT plugin runtime 4.320 ký tự vượt URL/header limit → 414 | Fixed (`max-header-size=16384`, same-origin proxy) |
| QA-16-08 | Dev web gọi backend cross-origin làm plugin script CORS fail | Fixed (`environment.apiBaseUrl=''` + Vite proxy) |
| QA-16-09 | Canvas/preview mặc định zoom quá lớn gây cắt nội dung | Fixed (canvas 50%, preview 60%) |
| QA-16-10 | Direct URL drawer bước 3 mất source đang sửa | Fixed (restore từ `sourceKey`) |
| QA-16-11 | `ngOnInit` ghi đè route bằng chuỗi rỗng khi host tạo lại element → drawer/tab route-driven đóng ngay | Fixed (chỉ đọc attribute khi property chưa được gán) |
| QA-16-12 | Dev web thiếu proxy `/plugins-runtime` khi `apiBaseUrl=''` → bundle plugin 404 trong profile mới | Fixed (proxy dev + docker) |
| QA-16-13 | Phần tử thêm nhanh có `yMm = NaN` khi layout chứa phần tử thiếu kích thước | Fixed (ép số an toàn) |
| QA-16-14 | Core host giữ query cũ khi plugin điều hướng không kèm query → panel ẩn bị dính sang màn khác | Fixed (gửi `?` rỗng để xác nhận query trống) |

---

## 9. Kết luận QA

- **PASS live** cho các luồng nghiệp vụ Sprint 16: kho mẫu, Studio kéo-thả/đa nguồn, upload Office, live preview, phát hành SoD, in/xuất PDF-DOCX-XLSX-HTML, signed download, email, batch PDF/ZIP, settings và QR verify.
- **0 bug `Critical`/`High`** sau QA; 14 lỗi phát hiện trong quá trình QA đã được sửa và kiểm chứng lại.
- Tồn đọng còn lại là Medium/Low (Office proxy delegation, provider webhook, batch >20 async, PDF fidelity, image resize) — không chặn phạm vi bàn giao UI/Studio theo yêu cầu Sprint 16.

---

## 10. Lịch sử phiên bản

| Version | Ngày | Tester | Baseline | Thay đổi | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-06 | QA | Docker dev stack + working tree `develop` | Lần chạy QA live đầu tiên; phát hiện 14 lỗi QA, 0 Critical/High | PASS |
| 2.0 | 2026-12-06 | QA | Docker dev stack + working tree `develop` | Thiết kế lại Kho mẫu/Studio/Nguồn dữ liệu/Source Designer; chụp lại ảnh luồng | PASS |
| 2.1 | 2026-12-06 | QA | Docker dev stack + working tree `develop` | Ẩn/hiện panel trái-phải, chế độ tập trung, route `left=0`/`right=0`; kiểm CDP desktop/mobile | PASS |
| 2.2 | 2026-12-06 | QA | Docker dev stack + working tree `develop` | Hợp nhất kết quả cuối, xác nhận 14 defect đã sửa, bổ sung lịch sử version | PASS |
| 2.3 | 2026-12-06 | QA | Docker dev stack + working tree `develop` | Chuẩn hoá theo rule một TR canonical: thêm ma trận AC→flow, evidence index; xoá ảnh QR trùng `flow-13-verify-valid.png` | PASS |