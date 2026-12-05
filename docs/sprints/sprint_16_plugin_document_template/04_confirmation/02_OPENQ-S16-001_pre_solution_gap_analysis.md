# Phân Tích Sprint 16 & Biên Bản Chốt Điểm Vướng Mắc (`plugins/document-template`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | OPENQ-S16-001 / Phân tích & biên bản chốt câu hỏi / Sprint 16 |
| Trạng thái / phiên bản / cập nhật | **APPROVED 1.0** + **Addendum 1.1** (2026-12-05, không đổi quyết định) — Chủ dự án chốt 14/14 câu (`Q-S16-13`..`Q-S16-26`); gói `05`–`06` đã cập nhật phiên bản hiện hành `0.3`/`0.4` và đóng `DR-S16-01..09` tại Mục 7 |
| Owner / reviewer | Coordinator + Solution Architect / Chủ dự án |
| Đầu vào | [00_READING_GUIDE.md](../00_READING_GUIDE.md) 1.1 · [CONF-S16-001](01_CONF-S16-001_sprint_16_scope_and_ac.md) 1.0 · [SOL-S16-001](../05_solutions/01_SOL-S16-001_document_template_architecture.md) 0.1 · [ADR-S16-001](../05_solutions/02_ADR-S16-001_dual_render_engine_and_vietnamese_pdf.md)..[ADR-S16-004](../05_solutions/05_ADR-S16-004_async_batch_kafka_and_mail_merge_outbox.md) 0.1 · nhóm `DES-*` + `TRACE` + `HANDOFF` 0.1 |
| Đọc trước / đọc tiếp | [CONF-S16-001](01_CONF-S16-001_sprint_16_scope_and_ac.md) / `05_solutions` + `06_designs` bản kế tiếp (sau khi Architect cập nhật) |

---

## 1. Kết Luận

1. **Gói tài liệu Sprint 16 đã đủ bước 00–06** (SOL, 4 ADR, 4 DES, TRACE 22 AC, HANDOFF). Không thiếu artifact quy trình.
2. **Đã chốt xong 14 quyết định nghiệp vụ/kỹ thuật** với Chủ dự án. Không còn câu hỏi mở.
3. **Tại thời điểm 1.0 (2026-11-27)**: Gói `05`–`06` đã được Architect cập nhật lên `0.2` theo đủ 7/7 hạng mục Mục 6, nhưng review implementation-readiness đã phát hiện thêm blocker contract `DR-S16-01..07` trong [HANDOFF-S16-001](../06_designs/02_HANDOFF-S16-001_design_to_dev_handoff.md) §5; Gate Design Ready khi đó **Blocked — Re-Review Required**. **Trạng thái hiện tại 2026-12-05**: gói hiện hành `0.3`/`0.4` đã đóng `DR-S16-01..09`, Gate chuyển **Ready for Owner Approval** — xem Mục 7; `07_items/` vẫn chưa mở.
4. **Rủi ro lớn nhất đã được ghi nhận:** tự làm toàn bộ layout Word/Excel → PDF là khối lượng ngang một sprint riêng. Đề xuất kiểm chứng bằng spike 3 file thật trước khi khóa `M3` (không đổi scope, chỉ đặt cổng kỹ thuật).

---

## 2. Hiện Trạng & Bằng Chứng

| Hạng mục | Hiện trạng | Bằng chứng |
| :--- | :--- | :--- |
| Bước 04 | `CONF-S16-001` APPROVED 1.0 (2026-11-15) | `01_CONF-S16-001` dòng 8, 13 |
| Bước 05–06 | Tại 2026-11-27: 6 file `05_solutions/`, 6 file `06_designs/`, tất cả `In Review (Self-reviewed)`. Hiện tại (2026-12-05): `Design Ready — Pending Owner Approval`, `DR-S16-01..09` Closed ở mức tài liệu — xem Mục 7 | `00_READING_GUIDE` §2–§4 |
| Traceability | `TRACE` tự khai 22/22 AC, chưa QA | `HANDOFF` Mục 3 dòng 46 |
| Plugin nền | `org-structure`, `catalog`, `employee`, `form`, `workflow`, `in-app-notification`, `office-webapp` có code | `plugins/*/pom.xml` |
| Form/Workflow | S08 CLOSED; có `form.version.list`, `workflow.instance.list`, `workflow.event.list_by_instance` | `plugins/form/plugin.json` dòng 665; `plugins/workflow/plugin.json` dòng 775, 1091 |
| Gateway Signed URL | Core đã có passthrough HMAC + TTL cho `/signed-documents/` (S07 QA 9/9) | `sprint_07/08_testing/03_TR-S07-001` dòng 295, 353 |
| MinIO presign | Chưa có; `ObjectStorage` chỉ `put`/`get` | `core/storage/ObjectStorage.java` dòng 14–21 |
| Render engine | Chưa có Gotenberg/LibreOffice/OpenHTMLToPDF; chỉ có Apache POI 5.5.1 | `plugins/pom.xml` dòng 29; `docker-compose.yml` dòng 95–192 |
| Kafka | Profile tùy chọn; thiếu broker → `UNKNOWN` | `docker-compose.yml` dòng 95–98; `PlatformHealthService.java` dòng 131–135 |
| SMTP | Mailer toàn cục; plugin có Redis nhưng chưa có SMTP riêng tenant | `src/backend/.../application.properties` dòng 53–57; `plugins/form/.../application.properties` dòng 23 |
| `office-webapp` API | Element `<op-office-webapp-app>` không có `@Input`/`@Output`; chỉ mở file local hoặc tài liệu ERP của chính nó qua `?docId=` | `plugin-main.ts` dòng 16–20; `office-webapp.component.ts` dòng 305–309, 3824 |
| Core slots | Chỉ có `core.layout.header.actions`, `core.settings.system.tabs` (+ dashboard/settings); không có `core.document.print-actions` | `V6.0.0__plugin_ui_slots_v1.sql` dòng 21–31 |
| Sprint 12 | 10 bug `Critical` Open (mất dữ liệu, XSS, outage CRUD); phân trang chưa khớp `TASK-514` | `sprint_12/00_READING_GUIDE.md` dòng 57–62, 79–82 |

---

## 3. Biên Bản Chốt 14 Quyết Định

| Mã | Chủ đề | Quyết định của Chủ dự án (2026-11-27) | Gói thiết kế 0.1 | Việc phải làm |
| :--- | :--- | :--- | :--- | :--- |
| `Q-S16-13` | Chia giai đoạn | Làm trọn một lượt (26 US/22 AC) | `PLAN` một lộ trình `M0`–`M6` | Giữ nguyên |
| `Q-S16-14` | Phụ thuộc `office-webapp` | Nêu rõ phụ thuộc → chốt tiếp tại `Q-S16-24` | Khai dependency tùy chọn, dùng API chưa tồn tại | Sửa theo `Q-S16-24` |
| `Q-S16-15` | Engine render | **Tự làm toàn bộ**, không dùng engine ngoài | Gotenberg + OpenHTMLToPDF | Viết lại `ADR-S16-001` |
| `Q-S16-16` | Batch > 20 | Hybrid: Kafka nếu có, fallback DB + scheduler | Đúng | Giữ nguyên |
| `Q-S16-17` | Đếm bản in | Server render `action_mode = PRINT` là 1 lần in | Đúng (`copy_number` 0-based) | Sửa wording `AC-09` |
| `Q-S16-18` | Email & bounce | SMTP riêng tenant + `BOUNCED` qua provider webhook | SMTP 3 tầng đúng; `BOUNCED` không có cơ chế | Sửa `ADR-S16-004` + `DES-API` |
| `Q-S16-19` | Seed S13–S15 | Chỉ seed phần đã có | 14 mẫu, 12 mẫu S13–S15 | Sửa `DES-DB`, `PLAN`, `TRACE` |
| `Q-S16-20` | Tải file | Chốt lại tại `Q-S16-23` | HMAC passthrough | Giữ nguyên |
| `Q-S16-21` | `SoD` tenant 1 người | Cấu hình theo tenant (mặc định bật, tắt được khi < 2 người duyệt, có audit) | Chưa có | Bổ sung `ADR-S16-003`, `DES-DB`, `DES-API`, `DES-UI` |
| `Q-S16-22` | Mức tự làm engine | **Tự làm toàn bộ layout** (`.docx/.xlsx → PDF`) | Chưa có | Viết lại `ADR-S16-001` + `PLAN M3`; thêm spike kiểm chứng |
| `Q-S16-23` | Cơ chế tải file | **HMAC passthrough** của Core (Signed URL + TTL) | Đúng | Giữ nguyên; ghi rõ `AC-01` vẫn đạt |
| `Q-S16-24` | Tích hợp `office-webapp` | **Ủy thác lưu trữ**: upload mẫu thành `OfficeDocument`, mở bằng `?docId=`, lấy bytes mới qua API S12 | Dùng event/API không tồn tại | Sửa `DES-ARCH` Luồng 1, `DES-UI` 4.1, `PLAN M5` |
| `Q-S16-25` | Seed & `AC-13` | **Chỉ 2 mẫu đã có** (`HR_LABOR_CONTRACT`, `FORM_DYNAMIC_REQUEST`); S13–S15 tự đóng góp | 14 mẫu | Sửa `DES-DB` `V1.0.1`, `PLAN M1`, `TRACE` AC-13 |
| `Q-S16-26` | Nhận `BOUNCED` | **Bắt buộc provider webhook** theo tenant | Không có | Bổ sung tích hợp provider + endpoint webhook + secret |

---

## 4. Phát Hiện Kỹ Thuật Đã Ghi Nhận

| Mã | Phát hiện | Bằng chứng | Xử lý |
| :--- | :--- | :--- | :--- |
| `F-01` | Cầu nối `office-webapp` trong `DES` chưa tồn tại (không input/output/event) | `plugin-main.ts` dòng 16–20; `office-webapp.component.ts` dòng 305–309, 3824 | Đổi sang ủy thác lưu trữ (`Q-S16-24`); chèn tag tại con trỏ hạ xuống "copy tag + dán", ghi rõ giới hạn `AC-04` |
| `F-02` | Core slot `core.document.print-actions` chưa được seed; chưa có màn hình S13–S15 để render | `V6.0.0__plugin_ui_slots_v1.sql` dòng 21–31; `DES-UI` dòng 29, 64 | Thêm migration Core; `AC-13` chỉ nghiệm thu registry + component, tích hợp kiểm chứng ở S13–S15 |
| `F-03` | `BOUNCED` không có cơ chế với SMTP thường | `ADR-S16-004` dòng 35; `DES-API` dòng 124 | Bổ sung provider webhook (`Q-S16-26`) |
| `F-04` | 14 seed vượt quyết định, 12 mẫu thuộc plugin chưa tồn tại | `DES-DB` dòng 129–146; `PLAN` dòng 27 | Rút còn 2 seed (`Q-S16-25`) |
| `F-05` | Chưa có cờ `SoD` theo tenant | `DES-API` dòng 87–92; `DES-DB` nhóm approval | Bổ sung bảng/cột + API + audit (`Q-S16-21`) |
| `F-06` | Gotenberg `512M` không đủ cho Chromium + LibreOffice (nếu còn dùng ở nhánh phụ) | `ADR-S16-001` dòng 81; `PLAN` dòng 26 | Không còn áp dụng sau `Q-S16-22`; nếu giữ làm công cụ nội bộ thì nâng `1G`–`2G` |
| `F-07` | Fallback `DOCX → PDF` bằng POI + HTML không trung thực bố cục Word | `ADR-S16-001` dòng 64 | Không còn áp dụng sau `Q-S16-22`; thay bằng layout engine tự viết + bộ fixture thật |
| `F-08` | 4 dependency mới chưa qua bước xem xét (`OpenHTMLToPDF` LGPL, `PDFBox`, `ZXing`, Gotenberg image) | `ADR-S16-001` dòng 29, 63, 72; `ADR-S16-004` dòng 50 | Sau `Q-S16-22` chỉ còn `PDFBox` + `ZXing` (Apache-2.0); ghi license vào ADR |
| `F-09` | Mâu thuẫn nhỏ: token QR 16+8 byte rồi thêm `tenantId` 16 byte; `PLAN` 13 bảng vs `DES-DB` 15 bảng; `next_copy_number` vs `print_count` | `ADR-S16-003` dòng 59, 65; `PLAN` dòng 27; `DES-DB` dòng 36 | Architect sửa cùng lượt |
| `F-10` | `RAW`/`ANL`/`BENCH` còn ghi `Draft / Chờ review` dù gate đã `Approved (Baseline)` | `01_RAW` dòng 8; `02_ANL` dòng 8; `03_BENCH` dòng 8 | BA đồng bộ metadata, không đổi nội dung |

> **Cập nhật trạng thái bằng chứng (2026-12-05, không thay đổi quyết định):** dòng “Sprint 12 — 10 bug Critical Open” và các viện dẫn `TASK-514` trong bảng trên phản ánh hiện trạng ngày 2026-11-27. Sprint 12 đạt PM DoD PASS (SẴN SÀNG ĐÓNG) theo [REV-S12-001](../../sprint_12_office_webapp/09_review/01_REV-S12-001_sprint_12_dod_review.md) ngày 2026-12-04: **0 bug `Critical/High/Medium` mở**, API `office-webapp 1.0.0` là baseline. Các quyết định `Q-S16-14`/`Q-S16-24` giữ nguyên; S16 dùng adapter Core Internal Proxy theo `DES-API-S16-001` §2.1a.

---

## 5. Hệ Quả Của `Q-S16-22` (Tự Làm Toàn Bộ Engine) — Phải Đọc Trước Khi Lập Task

Chọn tự làm toàn bộ nghĩa là S16 tự chịu trách nhiệm cả **layout file Word/Excel → PDF**, không chỉ phần trộn. Khối lượng tối thiểu:

1. **Đọc OOXML**: Apache POI đọc `.docx/.xlsx` (đã có), nhưng POI **không dàn trang**; phải tự dựng mô hình tài liệu (section, paragraph, run, table, header/footer).
2. **Layout engine**: đo font, xuống dòng, ngắt trang, bảng lặp `thead`, hàng không tách, khối chữ ký `keep-together`, số trang `X/Y`, lề/khổ giấy, ảnh inline.
3. **Font & PDF writer**: đọc TTF, nhúng subset Unicode tiếng Việt, ghi content stream + font descriptor + ToUnicode; hoặc dùng `PDFBox` cho phần ghi PDF và tự làm layout.
4. **XLSX → PDF**: vùng in, ngắt trang, công thức đã tính, định dạng số/ngày.
5. **Kiểm chứng**: bộ fixture `.docx/.xlsx` thật (hợp đồng 10–20 trang, bảng 120 dòng, ảnh 8 MB, 3–5 cột chữ ký) + so sánh từng trang với file mở bằng Word/LibreOffice.

**Rủi ro phải báo trước (đánh giá ngày 2026-11-27; cập nhật trạng thái 2026-12-05):** Sprint 12 đã dành trọn một sprint cho renderer Word trên trình duyệt và khi đó còn lệch bố cục từng trang (`TASK-514`) cùng 10 bug `Critical`. Tự làm layout Word trong S16 có xác suất cao làm trễ S13–S15 — trong khi chính S16 được ưu tiên để 3 sprint sau không phải làm lại. **Cập nhật:** Sprint 12 đạt PM DoD PASS ngày 2026-12-04 (SẴN SÀNG ĐÓNG) với 0 bug `Critical/High/Medium`; rủi ro layout của S16 vẫn giữ nguyên và được kiểm soát bằng cổng spike `M3.0` tại `ADR-S16-001` §4.1.

**Đề xuất giảm rủi ro (không đổi scope):**
- Tách `PdfLayoutEngine` sau một interface nội bộ, để có thể thay implementation mà không đổi API/DB.
- Đặt **spike 3–5 ngày** ngay đầu `M3` với 3 file thật; nếu sai lệch bố cục nghiêm trọng, báo Chủ dự án trước khi cam kết `AC-06` cho hợp đồng Word dài.
- Giới hạn cam kết `AC-06` theo bộ fixture đã thống nhất, không cam kết "mọi file Word bất kỳ".

---

## 6. Việc Phải Làm Trước Khi Mở `07_items/`

1. **Architect — `ADR-S16-001`**: viết lại theo engine tự làm (bỏ Gotenberg; nêu rõ `PDFBox`/`ZXing` là thư viện ghi PDF/mã vạch, layout do S16 tự làm); thêm kế hoạch spike + bộ fixture + tiêu chí sai lệch cho phép.
2. **Architect — `DES-ARCH` Luồng 1, `DES-UI` 4.1, `PLAN M5`**: đổi tích hợp `office-webapp` sang ủy thác lưu trữ (`OfficeDocument` + `?docId=` + API lấy bytes); ghi rõ giới hạn chèn tag (copy/paste). Yêu cầu “rủi ro bug `Critical` của S12” là ghi nhận lịch sử ngày 2026-11-27; S12 nay đạt PM DoD PASS (SẴN SÀNG ĐÓNG), 0 bug `Critical/High/Medium`.
3. **Architect — `DES-DB` `V1.0.1`, `PLAN M1`, `TRACE` AC-13**: rút còn 2 seed; ghi rõ S13–S15 đóng góp seed qua migration của chính plugin đó; `AC-13` nghiệm thu phần registry + component, tích hợp kiểm chứng khi S13–S15 có mặt.
4. **Architect — `ADR-S16-004` + `DES-API`**: thêm provider email theo tenant (loại provider, webhook URL/secret, mapping trạng thái `DELIVERED/BOUNCED/COMPLAINT`), endpoint nhận webhook có xác thực chữ ký, và quy tắc khi tenant dùng SMTP không có webhook (không cam kết `BOUNCED`).
5. **Architect — `ADR-S16-003` + `DES-DB` + `DES-API` + `DES-UI`**: bổ sung cấu hình `SoD` theo tenant (`sod_mode`, điều kiện tắt, quyền `doctpl:sod:configure`, audit khi tắt/bật); sửa `F-09`.
6. **BA**: sửa wording `AC-09` (định nghĩa lần in), `AC-11` (`BOUNCED` chỉ khi provider webhook), `AC-13` (2 seed + đóng góp sau), `AC-01` (Signed URL = HMAC passthrough); đồng bộ metadata `RAW`/`ANL`/`BENCH`; ghi rõ đây là phần đổi AC có ngày + người chốt.
7. **PM**: cập nhật `HANDOFF` + `TRACE` trạng thái `Not Run`, chỉ mở `07_items/` sau khi Architect xong 1–5 và Chủ dự án xác nhận lại Gate Design Ready.

---

## 7. Phụ Lục 1.1 — Đóng Blocker Thiết Kế (2026-12-05, bổ sung; không đổi quyết định)

- Gói `05`–`06` đã cập nhật `v0.4` và đóng **`DR-S16-01..09`** ở mức tài liệu; bảng đối chiếu evidence nằm tại [HANDOFF-S16-001 §5](../06_designs/02_HANDOFF-S16-001_design_to_dev_handoff.md).
- `DR-S16-01`: topology schema-per-(tenant, plugin) + migration/rollback runbook tại `DES-DB-S16-001` §1.1/§5.
- `DR-S16-02`: Signed URL canonical HMAC + nguồn tenant tại `DES-API-S16-001` §1.1 và `ADR-S16-003` §2.4.
- `DR-S16-03`: DTO/HTTP status/idempotency toàn bộ endpoint tại `DES-API-S16-001` §2.10.
- `DR-S16-04`: adapter S12 thật qua Core Internal Proxy + fallback tại `DES-API-S16-001` §2.1a; baseline S12 đạt PM DoD PASS.
- `DR-S16-05`: webhook per provider + dedup/rotation tại `ADR-S16-004` §2.1a, `DES-API-S16-001` §2.5a, `DES-DB-S16-001` §2.2.
- `DR-S16-06`: cổng spike `M3.0` + fixture/report/owner tại `ADR-S16-001` §4.1.
- `DR-S16-07`: 16 entity/table/registry/query names tại `DES-DB-S16-001` §5.3 và `DES-ARCH-S16-001` §2.
- `DR-S16-08`: DDL/index/RLS + execution plan đa nguồn tại `DES-DB-S16-001` §2.1a, `DES-API-S16-001` §2.8a, `DES-ARCH-S16-001` §3.7.
- `DR-S16-09`: field registry/diagnostics/provenance + UI acceptance tại `ADR-S16-002` §2.2a, `DES-UI-S16-001` §4.1a.
- Gate Design Ready chuyển **Ready for Owner Approval**; **chưa** phải approval và **chưa** mở `07_items/`. Mọi kiểm thử vẫn `Not Run`.

## 8. Lịch Sử Thay Đổi

| Phiên bản | Ngày | Nội dung | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-11-27 | Lập phân tích khoảng trống trước `SOL`, 9 câu hỏi `Q-S16-13`..`Q-S16-21` | Đọc 5 tài liệu Sprint 16 + khảo sát `docker-compose`, `core/storage`, `plugins/*`, `ADR-S06-001`, Sprint 12 |
| 0.2 | 2026-11-27 | Ghi 9 phản hồi đầu tiên; thêm mô tả phụ thuộc `office-webapp`, worker chuyển đổi, bounce | Trả lời trực tiếp của Chủ dự án |
| 0.3 | 2026-11-27 | Đối chiếu gói `05`–`06` với 9 quyết định; thêm `F-01`..`F-09`; 5 câu còn mở `Q-S16-22`..`26` | Rà `SOL`, 4 `ADR`, 4 `DES`, `TRACE`, `HANDOFF`; đối chiếu code `office-webapp`, `V6.0.0`, `ObjectStorage`, `plugin.json` |
| 1.0 | 2026-11-27 | Chốt 14/14 câu; ghi hệ quả engine tự làm; chốt danh sách việc Architect/BA/PM phải sửa trước Gate Design Ready. Ghi chú cùng ngày: Architect đã cập nhật gói `05`–`06` lên `0.2` đủ 7/7 hạng mục, Gate chuyển `Ready for Review (v0.2)` | Trả lời trực tiếp của Chủ dự án + `HANDOFF-S16-001` 0.2 |
| 1.1 | 2026-12-05 | Addendum: cập nhật trạng thái S12 đạt PM DoD PASS (REV-S12-001, SẴN SÀNG ĐÓNG), đóng `DR-S16-01..09` ở mức tài liệu, Gate chuyển `Ready for Owner Approval`; không thay đổi quyết định/scope đã duyệt | `HANDOFF-S16-001` 1.0 + `DES-*` v0.4 |
