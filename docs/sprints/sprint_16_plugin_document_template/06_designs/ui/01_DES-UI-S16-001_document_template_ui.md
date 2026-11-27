# [DES-UI-S16-001] Thiết Kế Giao Diện UI/UX Web & Mobile Ionic (`plugins/document-template`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | DES-UI-S16-001 / Thiết kế UI/UX (Web & Mobile) / Sprint 16 |
| Trạng thái / phiên bản / cập nhật | In Review (Self-reviewed — đã cập nhật theo OPENQ-S16-001 1.0, chờ Chủ dự án duyệt Design Ready) / 0.2 / 2026-11-27 |
| Owner / reviewer | Solution Architect / Self-reviewed (chờ Chủ dự án duyệt) |
| Đầu vào | [DES-API-S16-001](../api/01_DES-API-S16-001_document_template_api.md) 0.2, [ui_ux_standards.md](../../../../../.agents/rules/ui_ux_standards.md), [CONF-S16-001](../../04_confirmation/01_CONF-S16-001_sprint_16_scope_and_ac.md) 1.1 (`AC-18`–`AC-20`), [OPENQ-S16-001](../../04_confirmation/02_OPENQ-S16-001_pre_solution_gap_analysis.md) 1.0 (`Q-S16-21`, `Q-S16-24`, `Q-S16-26`) |
| Đọc trước / đọc tiếp | [DES-API-S16-001](../api/01_DES-API-S16-001_document_template_api.md) / [TRACE-S16-001](../01_TRACE-S16-001_requirements_traceability.md) |

---

## 1. Quy chuẩn bất biến bắt buộc (`ui_ux_standards.md` & `AGENTS.md`)

- **High-Density & Sharp**: Font bảng/biểu mẫu `text-xs` (`12px`) / `text-sm` (`13px`), padding `p-1`, `p-1.5`, `p-2`, `gap-1`, `space-y-1.5`; góc mặc định `rounded-none`/`rounded-sm`, viền `border border-neutral-200 dark:border-neutral-800`; sử dụng Design Token Enums `@shared/enums` (`ColorVariant`, `SizeVariant`, `ShapeVariant`).
- **Anti-Modal & Route-Driven State**: Cấm lạm dụng Modal popup; thay bằng **Nested Routes**, **Split-View**, và **Stacked Drawers (`app-drawer`)**. Toàn bộ tab, filter, search, sort, page, size, drawer (`?drawer=...`), stepper đồng bộ 2 chiều qua `ActivatedRoute` & `Router.navigate`.
- **Drawer Footer Invariant (`AGENTS.md` #26)**: `<div drawer-footer>` bắt buộc trong suốt (`bg-transparent flex items-center gap-2`), tuyệt đối không thêm `bg-surface`, `bg-*`, `border-t`, `p-*`.
- **Zero-Emoji & 100% i18n**: 0 ký tự emoji Unicode trong nhãn/nút/bảng/context menu; icon dùng `app-icon` SVG độc lập kèm tooltip ngữ nghĩa; 100% chuỗi, enum status, tooltip, `aria-label` qua `TranslatePipe` (`vi.json`/`en.json`).
- **Tách HTML & Zero Frontend Unit Test**: 100% component Angular tách file `.html` riêng; **tuyệt đối không tạo `.spec.ts`**; giao tiếp API qua `@shared` `HttpClient`/`ApiService` (cấm `fetch()`).

---

## 2. Bản đồ Route & Đồng bộ URL (Route-Driven State)

| Nền tảng | Route / Query Params Contract | Màn hình & Trạng thái khôi phục khi F5 / Back-Forward |
| :--- | :--- | :--- |
| **Web Desktop** | `/apps/document-template?tab=templates\|outputs\|emails\|batch-jobs\|settings&module=...&scope=SYSTEM\|TENANT\|BRANCH&branchId=...&status=...&q=...&sort=...&page=0&size=20` | Không gian chính gồm 5 tab nghiệp vụ + Sticky Scroll Table; mọi filter/sort/page/tab nằm trên URL. |
| **Web Desktop** | `/apps/document-template/studio/:templateId?versionId=...&studioTab=design\|email\|params&previewRecordId=...&officeDocId=...&zoom=100` | Dual-Mode Designer Split-View (Merge Field Picker + `office-webapp` delegation `?docId=` / Visual Label Studio + Live PDF Preview). |
| **Cross-Plugin Drawer** | `?drawer=doc-output&entityType=...&recordId=...&branchId=...&templateId=...&format=PDF\|DOCX\|XLSX&step=preview\|email` | `<op-doctpl-output-drawer>` gắn qua slot `core.document.print-actions` (`V6.x__document_template_slot.sql`). |
| **Audit Stacked Drawer** | `?drawer=audit&auditTargetType=template\|output&auditTargetId=...&auditTab=approval\|diff\|lineage\|print-log` | Stacked Drawer xem kiểm toán 4 tầng bất biến (`AC-21`). |
| **Public / Auth Verify** | `/document-template/verify/:token` | Trang xác thực bản giấy qua mã `QR Verify` (công khai rate-limited hoặc nội bộ). |
| **Mobile Ionic (`390x844`)** | `/m/document-template?mTab=templates\|verify\|approvals` & `?drawer=doc-output...` | Tra cứu mẫu hiệu lực, Xem nhanh PDF + In/Chia sẻ OS + Gửi Email nhanh, Quét QR Camera/Manual, Duyệt `SoD`. |

---

## 3. Kiến trúc Sticky Scroll Table & Context Menu Chuột Phải (`AC-18`)

Tất cả 4 danh sách (*Templates Registry*, *Output & Print Log*, *Mail Distribution Log*, *Batch Jobs*) dùng `@shared/components/table` (`app-table`), `app-table-columns`, `app-table-sort`, `app-pagination`, `app-filter-strip` và `ContextMenuService`:
- **Vỏ cuộn cố định Header/Footer**: `<div class="flex-1 min-h-0 flex flex-col overflow-hidden">` chứa thanh Filter (`shrink-0`), vùng bảng `<div class="flex-1 min-h-0 overflow-auto">` với `thead` `sticky top-0 z-10`, và Footer `app-pagination` (`shrink-0 border-t`).
- **Tùy biến cột & mật độ**: `app-table-columns` cho phép bật/tắt ẩn-hiện từng cột, đổi thứ tự cột trái/phải, nút **Khôi phục mặc định**, và chọn số hàng/trang (`20 / 50 / 100 / 200`). Lưu preference vào `localStorage` theo khóa `doctpl.table.<tab>.prefs`.
- **Context Menu Chuột Phải (Desktop) & Action Sheet `>= 40px` (Mobile)**:

| Bảng dữ liệu | Cột mặc định (có thể ẩn/đổi thứ tự) | Bộ lọc chính | Hành động Context Menu chuột phải (100% i18n, 0 Emoji) |
| :--- | :--- | :--- | :--- |
| **1. Kho Mẫu (`templates`)** | `template_code`, `name`, `module_code`, `scope_level`, `branch_name`, `designer_mode`, `paper_preset`, `lang`, `active_version`, `version_status`, `updated_at` | `module`, `scope`, `branchId`, `designerMode`, `lang`, `status`, `q` | Mở Studio Thiết kế; Xem trước PDF mẫu; Nhân bản Override (Tenant/Branch); Trình duyệt Publish; Duyệt Publish (`Checker`); Xem Diff & Audit (`?drawer=audit`); Lưu trữ (`Archive`); Lọc theo ô đang chọn. |
| **2. Lịch sử Kết xuất & In (`outputs`)** | `source_doc_code`, `source_entity_type`, `branch_name`, `template_code`, `template_version`, `output_format`, `action_mode`, `watermark_applied`, `copy_number`, `sha256_short`, `created_by_name`, `created_at` | `entityType`, `branchId`, `format`, `watermark`, `from`, `to`, `q` | Tải tệp gốc (`Signed URL`); Xem lại bản chụp PDF; Kiểm tra `QR Verify` / Sao chép `SHA-256`; Yêu cầu In lại Bản gốc (`Reprint Override`); Gửi lại qua Email (`?drawer=doc-output&step=email`); Thu hồi bản phát hành (`Revoke`); Mở Audit 4 tầng (`?drawer=audit`). |
| **3. Nhật ký Email (`emails`)** | `source_doc_code`, `to_addresses`, `subject`, `trigger_mode`, `status` (`QUEUED/SENT/DELIVERED/FAILED/BOUNCED/COMPLAINT`), `bounce_reason`, `retry_count`, `provider_message_id`, `sent_at` | `status`, `triggerMode`, `from`, `to`, `q` | Xem nội dung Email đã trộn & đính kèm; Xem chi tiết lỗi SMTP/Bounce; Sửa người nhận & Gửi lại (`Resend`); Mở bản PDF đính kèm; Mở chứng từ nguồn. |
| **4. Tác vụ Hàng loạt (`batch-jobs`)** | `id_short`, `job_type`, `entity_type`, `template_code`, `total_count`, `processed_count`, `failed_count`, `status`, `duplex_padding`, `expires_at`, `created_at` | `jobType`, `status`, `q` | Tải tệp Merged PDF / Bulk ZIP (`Signed URL`); Xem danh sách chứng từ lỗi (`error_items`); Chạy lại các chứng từ lỗi. |

---

## 4. Đặc tả các giao diện trọng tâm

### 4.1. Dual-Mode Split-View Studio (`/apps/document-template/studio/:id`)
- **Top Compact Toolbar (`40px`)**: Quay lại Kho mẫu, Tên mẫu + Badge tầng (`BRANCH / TENANT / SYSTEM`), Chọn phiên bản `v1/v2`, Trạng thái (`DRAFT/PUBLISHED`), Chuyển tab `Thiết kế | Email Đi Kèm | Form Tham Số`, nút `Lưu Nháp`, `Kiểm Tra Biến`, `Trình Duyệt Publish`.
- **Khung Trái (`280px` có nút thu gọn)**: **Cây Biến Trộn (`Merge Field Picker`)** chia 5 nhóm có ô tìm kiếm nhanh: `org.*`, `doc.*`, `custom.*` (32 loại trường `plugins/form` gồm `GRID`, `IMAGE_UPLOAD`, `SIGNATURE`), `approval.*`, `params.*`, và `Formatters` (`num2words_vi`, `num2words_en`, `vietQr`, `qrVerify`, `barcode1d`). Click 1 chạm **Copy cú pháp `{{...}}`** vào Clipboard kèm toast nhỏ thông báo đã sao chép.
- **Khung Giữa (Linh hoạt)**:
  - Nếu `OFFICE_FILE` (`Q-S16-24`, `F-01`):
    1. Cung cấp thanh tác vụ Upload / Tải về `.docx/.xlsx` trực tiếp (hoạt động độc lập 100%).
    2. Khi bấm **"Mở chỉnh sửa trên Office WebApp"**: gọi `POST /office-session` để tạo/cập nhật `OfficeDocument` bên Sprint 12 và mở trang `/apps/office?docId=<office_doc_id>` trong Split-View/Iframe hoặc tab liền kề. Người dùng sao chép thẻ `{{...}}` từ Cây Biến Trộn bên trái và **dán (`Ctrl+V`)** vào tài liệu trên `office-webapp`, bấm Lưu trên S12, rồi bấm **"Đồng bộ bản nháp & Kiểm tra thẻ (`Sync & Validate`)"** gọi `POST /sync-from-office`.
    3. Hiển thị tooltip cảnh báo nhẹ (icon `alert-triangle` + i18n) về giới hạn phân trang/lưu trên phiên bản hiện tại của `office-webapp` để Designer luôn chạy `Live PDF Preview` kiểm tra trước khi trình duyệt.
    4. Thanh thông báo lỗi Validator (`EC-02` / biến sai) gắn ngay đáy vùng thiết kế.
  - Nếu `VISUAL_PRINT` / `VISUAL_LABEL`: Visual Canvas hỗ trợ kéo-thả/cấu hình `A4/A5/K80/K58` hoặc Tem nhãn `mm` (`width_mm`, `height_mm`, `columns_per_row`), Band Header lặp trang, Bảng lặp dòng, Khối Chữ ký `2–5` cột (`keep-together`), `Barcode 1D / QR / VietQR` và Footer `Trang X / Y`.
- **Khung Phải (`42%` màn hình, đóng mở được)**: **Live PDF Preview** chọn bản ghi thật từ danh sách chứng từ gần nhất -> render PDF nhúng qua `InHousePdfLayoutEngine` kèm thanh zoom (`75% / 100% / 125%`) và đánh dấu cảnh báo biến thiếu (`BR-D11`).

### 4.2. Reusable Cross-Plugin Stacked Drawer (`<op-doctpl-output-drawer>`)
- Đăng ký vào Core slot **`core.document.print-actions`** (`V6.x__document_template_slot.sql`), gắn trên màn hình chứng từ `employee`, `form`, và sau này `inventory`, `crm`, `purchasing`.
- Layout Split-View bên trong `app-drawer` (`w-screen max-w-5xl`, hỗ trợ `shiftLeft` khi mở Stacked Drawer `Audit & Lineage`):
  - **Cột Trái (`360px`)**: Chọn Mẫu (hiển thị nhãn tầng), Chọn Định dạng (`PDF` / `DOCX` / `XLSX`, khóa `DOCX/XLSX` kèm tooltip khi chưa duyệt), Stepper chuyển `In & Xuất Tệp` / `Gửi Email Đối tác`:
    - Bước `preview`: Render **Form Tham số Động (`plugins/form`)** bằng 100% `@shared/*` (`app-sharp-input`, `app-sharp-select`, `app-date-field`, `app-sharp-toggle`).
    - Bước `email`: Nhập `To / CC / BCC`, `Subject`, `Body HTML`, đính kèm; hiển thị badge trạng thái hỗ trợ Bounce Webhook của kênh gửi hiện hành (`SMTP thường` vs `Provider Webhook`).
  - **Cột Phải (`flex-1`)**: Khung xem trước `PDF` thật.
  - **Footer (`<div drawer-footer class="bg-transparent flex items-center gap-2">`)**: `Làm mới Xem trước`, `Tải Xuống`, `In Ngay` (cảnh báo rõ nếu là `BẢN SAO LẦN N` + nút xin `Reprint Override`), `Gửi Email`.

### 4.3. Mobile Ionic (`390x844 px`) & QR Verify Scanner
- `overflow = 0`, `touch target >= 40x40 px`, safe-area padding (`env(safe-area-inset-bottom)`):
  1. **Danh sách mẫu hiệu lực** theo Chi nhánh (chỉ đọc).
  2. **Xem nhanh PDF chứng từ & Gửi Email nhanh**: Bấm nút `...` (`>= 44px`) mở Action Sheet / Drawer xem PDF, Chia sẻ / In OS, hoặc Gửi Email nhanh.
  3. **Quét `QR Verify` bản giấy**: Camera (`BarcodeDetector` / `getUserMedia` + ô nhập mã thủ công dự phòng) gọi `/api/v1/public/document-verify/{token}`, badge `Xanh` (`VALID`), `Đỏ` (`STALE_MODIFIED / SOURCE_CANCELLED`), `Xám` (`REVOKED / INVALID`).
  4. **Phê duyệt `SoD` & Xem Audit gần nhất**: Duyệt/Từ chối trên `Workflow` inbox với ô lý do bắt buộc và nút `>= 44px`.

### 4.4. Tab Cài Đặt (`tab=settings` — Provider Email Webhook & Chính Sách `SoD` Tenant)
1. **Quản lý Kênh Email & Webhook (`Q-S16-26`)**:
   - Sticky Table danh sách kênh theo `TENANT` / `BRANCH`; Drawer cấu hình chọn `MailProviderType` (`SYSTEM_DEFAULT`, `SMTP`, `SENDGRID`, `AWS_SES`, `MAILGUN`, `POSTMARK`).
   - Với nhóm Provider có Webhook: hiển thị ô read-only `Webhook Callback URL` (`/api/v1/public/document-mail-webhooks/{channelToken}`) kèm nút **Copy URL**, ô nhập `API Key` & `Webhook Secret` (che dạng password, không trả lại sau khi lưu).
   - Với `SMTP` / `SYSTEM_DEFAULT`: hiển thị icon `info` + tooltip i18n giải thích *"Kênh SMTP thường chỉ ghi nhận tới SENT/FAILED, không nhận BOUNCED bất đồng bộ"*.
2. **Chính sách `SoD` theo Tenant (`Q-S16-21`, `F-05`)**:
   - Chỉ kích hoạt chỉnh sửa cho user có quyền **`doctpl:sod:configure`**.
   - Hiển thị số lượng `active_approver_count` hiện tại trong Tenant.
   - Nếu `active_approver_count >= 2`: khóa chuyển sang `RELAXED_SINGLE_APPROVER` kèm tooltip giải thích (`DOCTPL_SOD_RELAX_DENIED_MULTI_APPROVER`).
   - Nếu `< 2`: cho phép bật `RELAXED_SINGLE_APPROVER` sau khi nhập lý do bắt buộc (`>= 10` ký tự); hiển thị badge cảnh báo `SoD Đang Tắt (1 Người Duyệt)` trên đầu Drawer `Audit & Lineage`.

---

## 5. Danh mục nhóm i18n Keys & Trạng thái UI

- **Nhóm khóa bắt buộc trong `assets/i18n/vi.json` & `en.json`**:
  - `doctpl.nav.*`, `doctpl.table.*`, `doctpl.context.*`, `doctpl.studio.*`, `doctpl.drawer.*`, `doctpl.verify.*`, `doctpl.batch.*`, `doctpl.settings.mail.*`, `doctpl.settings.sod.*`, `doctpl.error.<UPPER_SNAKE_CASE>`.
  - Toàn bộ giá trị Enum qua từ điển: `enum.doctpl_scope.*`, `enum.doctpl_version_status.*`, `enum.doctpl_watermark.*`, `enum.doctpl_verify_status.*`, `enum.doctpl_mail_provider.*`, `enum.doctpl_email_status.*`, `enum.doctpl_sod_mode.*`, `enum.doctpl_batch_status.*`.
- **Loading / Empty / Error**: `app-skeleton`, Empty state i18n, Error banner tra cứu từ `code` + nút `Thử lại`.

---

## 6. Checklist Kiểm Chứng Dual-Mode Browser QA (Bước 08)

| Hạng mục kiểm chứng | Desktop Web (`>= 1280px`) | Mobile Ionic (`390x844 px`) |
| :--- | :--- | :--- |
| Sticky Scroll Table + Columns + URL Sync | Cuộn trong `tbody`, Header/Footer cố định; F5 giữ nguyên `tab/filter/sort/page/size` | Fallback nút `...` `>= 40px` thay thế chuột phải, không tràn ngang |
| Context Menu chuột phải | Mở đủ mục theo quyền, không tràn mép viewport, đóng bằng `Esc` | Dùng Action Sheet chuẩn Ionic `>= 40px` |
| Dual-Mode Studio & Ủy thác `office-webapp` | Tạo `office-session` (`?docId=`), copy/paste `{{tag}}`, `Sync & Validate`, Live PDF Preview tiếng Việt | Ẩn Studio thiết kế (hiển thị thông báo định hướng sang Desktop) |
| Settings Webhook & Tenant `SoD` | Cấu hình Provider Webhook URL/Secret; khóa tắt `SoD` khi `>= 2` approver, ghi Audit khi tắt | Chỉ xem trạng thái trên Mobile |
| Stacked Drawer Output / Email / Audit | Mở `?drawer=doc-output` (`core.document.print-actions`) và chồng `?drawer=audit`; footer không 2 lớp nền/viền; 0 `console.error` | Xem PDF + Gửi Email nhanh + QR Verify Scanner (`overflow = 0`, `console.error = 0`) |

---

## 7. Lịch sử phiên bản

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-11-27 | Thiết kế UI/UX Desktop Web, Reusable Drawer, Sticky Table/Context Menu và Mobile Ionic | Solution Architect |
| 0.2 | 2026-11-27 | Cập nhật `office-webapp` sang ủy thác lưu trữ (`?docId=` + Copy/Paste + Sync), bổ sung Settings Provider Webhook & Tenant `SoD` (`doctpl:sod:configure`), mở rộng trạng thái Email `DELIVERED/COMPLAINT` | Solution Architect |
