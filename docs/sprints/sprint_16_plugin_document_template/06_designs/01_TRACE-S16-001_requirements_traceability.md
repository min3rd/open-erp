# [TRACE-S16-001] Ma Trận Truy Vết Yêu Cầu Tới Thiết Kế & Kiểm Chứng (Sprint 16)

| Trường | Giá trị |
| :--- | :--- |
| ID / trạng thái / phiên bản | TRACE-S16-001 / **Live QA baseline 1.0** (giữ nguyên cột thiết kế `0.4`; kết quả live tại Addendum 1d) / 1.0 + Addendum 1e (truy vết UI remediation 2026-12-06) |
| Owner / reviewer / cập nhật | Solution Architect & Coordinator / QA + PM (REV-S16-001 2.0) / 2026-12-06 |
| Đầu vào / đọc trước / đọc tiếp | [CONF-S16-001](../04_confirmation/01_CONF-S16-001_sprint_16_scope_and_ac.md) 1.1 (APPROVED), [OPENQ-S16-001](../04_confirmation/02_OPENQ-S16-001_pre_solution_gap_analysis.md) 1.0 (APPROVED) / [ANL-S16-001](../02_analysis/01_ANL-S16-001_document_template_workflows.md) 0.1 / [HANDOFF-S16-001](./02_HANDOFF-S16-001_design_to_dev_handoff.md) 1.0 |

> Tài liệu đối chiếu 100% tiêu chí `AC-01`–`AC-22` (`CONF-S16-001` 1.1), 26 quyết định (`Q1`–`Q12` & `Q-S16-13`–`Q-S16-26`), `26 User Stories`, `18 Business Rules` và `10 Edge Cases` tới thiết kế Bước 05–06 (`v0.4`). Cột `Baseline/kết quả` trong mục 1 giữ nguyên trạng thái **tại thời điểm thiết kế `0.4`** (`Not Run`); kết quả QA live 2026-12-06 được ghi tại **Addendum 1d** và trong [TR-S16-001](../08_testing/01_TR-S16-001_sprint_16_qa.md) — báo cáo QA duy nhất của Sprint 16.
>
> **Baseline S12 dùng để nghiệm thu `AC-04`/`AC-13`**: `office-webapp 1.0.0`, `REV-S12-001` 2026-12-04 (0 bug `Critical/High/Medium` mở); API `/api/v1/office/documents` + Core Internal Proxy theo `DES-API-S16-001` §2.1a.

---

## 1. Ma trận truy vết `AC-01` – `AC-22`

| Nguồn RAW/US/BR/EC | CONF/AC | Thiết kế/version | Mốc đề xuất (`PLAN-S16-001`) | Kịch bản kiểm thử dự kiến (Bước 08) | Baseline/kết quả | Evidence/REV |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `RAW §4`, `BR-D01`, `BR-D14`, `US-S16-01`, `US-S16-26`, `Q-S16-23` | [CONF-S16-001/AC-01](../04_confirmation/01_CONF-S16-001_sprint_16_scope_and_ac.md) | [SOL-S16-001](../05_solutions/01_SOL-S16-001_document_template_architecture.md) 0.3, [ADR-S16-003](../05_solutions/04_ADR-S16-003_paper_security_qr_verify_and_four_layer_audit.md) 0.3, [DES-DB-S16-001](./db/01_DES-DB-S16-001_document_template_schema.md) 0.4 | `M1` | `BE-IT`: Test 2 tenant chồng dữ liệu trên PostgreSQL RLS + MinIO key prefix + Core Gateway HMAC passthrough `/signed-documents/`: sai `sig` `401 DOCTPL_SIGNED_URL_INVALID`, quá `exp` `410 DOCTPL_SIGNED_URL_EXPIRED`, snapshot revoke `403 DOCTPL_OUTPUT_REVOKED` | Not Run | Chưa có |
| `RAW §2.3`, `BR-D01`, `BR-D02`, `EC-08`, `US-S16-01` | [CONF-S16-001/AC-02](../04_confirmation/01_CONF-S16-001_sprint_16_scope_and_ac.md) | [ADR-S16-002](../05_solutions/03_ADR-S16-002_three_tier_inheritance_and_unified_merge_context.md) 0.4, [DES-DB-S16-001](./db/01_DES-DB-S16-001_document_template_schema.md) 0.4, [DES-API-S16-001](./api/01_DES-API-S16-001_document_template_api.md) 0.4 | `M1` | `BE-IT`: Resolve `Branch -> Tenant -> System` theo `branch_id` & `lang`; chặn sửa/xóa bản `SYSTEM` | Not Run | Chưa có |
| `RAW §2.2`, `BR-D03`, `BR-D04`, `US-S16-02` | [CONF-S16-001/AC-03](../04_confirmation/01_CONF-S16-001_sprint_16_scope_and_ac.md) | [ADR-S16-002](../05_solutions/03_ADR-S16-002_three_tier_inheritance_and_unified_merge_context.md) 0.4, [DES-UI-S16-001](./ui/01_DES-UI-S16-001_document_template_ui.md) 0.4 | `M2`, `M5` | `BE-IT` + `QA-Web`: `GET /merge-fields` nạp đủ Core + 32 loại trường `plugins/form` (`GRID`, `IMAGE_UPLOAD`, `SIGNATURE`) + `approval.steps` | Not Run | Chưa có |
| `RAW §2.1`, `BR-D06`, `EC-02`, `US-S16-03`, `Q-S16-24` | [CONF-S16-001/AC-04](../04_confirmation/01_CONF-S16-001_sprint_16_scope_and_ac.md) | [ADR-S16-001](../05_solutions/02_ADR-S16-001_dual_render_engine_and_vietnamese_pdf.md) 0.3, [DES-ARCH-S16-001](./arch/01_DES-ARCH-S16-001_components_and_flows.md) 0.4, [DES-UI-S16-001](./ui/01_DES-UI-S16-001_document_template_ui.md) 0.4 | `M3`, `M5` | `BE-IT` + `QA-Web`: Upload/tải `.docx` và ủy thác `office-session` (`?docId=` S12) + copy/paste tag + `sync-from-office`; `DocxRunCoalescer` trộn đúng thẻ chia 3 `<w:r>`; Validator báo lỗi cú pháp | Not Run | Chưa có |
| `RAW §2.1`, `US-S16-04`, `US-S16-12` | [CONF-S16-001/AC-05](../04_confirmation/01_CONF-S16-001_sprint_16_scope_and_ac.md) | [ADR-S16-001](../05_solutions/02_ADR-S16-001_dual_render_engine_and_vietnamese_pdf.md) 0.3, [DES-UI-S16-001](./ui/01_DES-UI-S16-001_document_template_ui.md) 0.4 | `M3`, `M5` | `BE-IT` + `QA-Web`: Render `A4`, `A5`, `K80`, Tem `50x30 mm` + `Code128`/`QR` bằng `InHousePdfLayoutEngine`; kiểm kích thước PDF PageBox bằng PDFBox | Not Run | Chưa có |
| `RAW §2.4`, `BR-D05`, `EC-03`, `US-S16-06`, `US-S16-07`, `Q-S16-15`, `Q-S16-22` | [CONF-S16-001/AC-06](../04_confirmation/01_CONF-S16-001_sprint_16_scope_and_ac.md) | [ADR-S16-001](../05_solutions/02_ADR-S16-001_dual_render_engine_and_vietnamese_pdf.md) 0.3 | `M3.0` (Spike), `M3` | `BE-IT`: `FIX-S16-M30-01..03` + `spike-report-s16-m30.md`; quyết định `GO/GO_WITH_LIMITS` có ngày/người ký; chỉ chạy layout đại trà sau `GO`; không lỗi font/ToUnicode, lặp `thead`, keep-together chữ ký | Not Run | Chưa có |
| `RAW §2.4`, `BR-D04`, `BR-D06`, `EC-09`, `US-S16-08` | [CONF-S16-001/AC-07](../04_confirmation/01_CONF-S16-001_sprint_16_scope_and_ac.md) | [ADR-S16-001](../05_solutions/02_ADR-S16-001_dual_render_engine_and_vietnamese_pdf.md) 0.3 | `M3` | `BE-IT`: Xuất `.docx` & `.xlsx` 25 dòng bằng POI kiểm chứng công thức dịch thành `=SUM(E10:E34)` | Not Run | Chưa có |
| `RAW §2.5`, `BR-D04`, `US-S16-05`, `US-S16-09` | [CONF-S16-001/AC-08](../04_confirmation/01_CONF-S16-001_sprint_16_scope_and_ac.md) | [ADR-S16-001](../05_solutions/02_ADR-S16-001_dual_render_engine_and_vietnamese_pdf.md) 0.3, [ADR-S16-002](../05_solutions/03_ADR-S16-002_three_tier_inheritance_and_unified_merge_context.md) 0.4 | `M3` | `BE-IT`: Test `num2words_vi`/`en` tới hàng tỷ + lẻ; ảnh `IMAGE_UPLOAD`/`SIGNATURE` lấy bytes qua Core `InternalPluginFileProxyResource` (checksum/MIME/tenant) rồi nhúng; kiểm payload CRC `VietQR` | Not Run | Chưa có |
| `RAW §2.6`, `BR-D07`, `BR-D08`, `EC-04`, `US-S16-10`, `Q-S16-17` | [CONF-S16-001/AC-09](../04_confirmation/01_CONF-S16-001_sprint_16_scope_and_ac.md) | [ADR-S16-003](../05_solutions/04_ADR-S16-003_paper_security_qr_verify_and_four_layer_audit.md) 0.3, [DES-DB-S16-001](./db/01_DES-DB-S16-001_document_template_schema.md) 0.4 | `M4` | `BE-IT`: Chứng từ `DRAFT` dính watermark + chặn `DOCX` (`403`); server render `action_mode = PRINT` song song 2 luồng chỉ có 1 `ORIGINAL` (`copy_number = 0`), lần 2 thành `COPY #1` | Not Run | Chưa có |
| `RAW §2.6`, `BR-D09`, `EC-10`, `US-S16-11`, `US-S16-25` | [CONF-S16-001/AC-10](../04_confirmation/01_CONF-S16-001_sprint_16_scope_and_ac.md) | [ADR-S16-003](../05_solutions/04_ADR-S16-003_paper_security_qr_verify_and_four_layer_audit.md) 0.3, [DES-API-S16-001](./api/01_DES-API-S16-001_document_template_api.md) 0.4, [DES-UI-S16-001](./ui/01_DES-UI-S16-001_document_template_ui.md) 0.4 | `M0`, `M4`, `M5` | `BE-IT` + `QA-Mobile`: Public/Auth `QR Verify` (40B+16B HMAC) trả `VALID`, đổi tổng tiền/hủy nguồn trả `STALE_MODIFIED`/`SOURCE_CANCELLED` | Not Run | Chưa có |
| `RAW §2.7`, `BR-D12`, `EC-07`, `US-S16-13`, `US-S16-14`, `US-S16-15`, `US-S16-18`, `Q-S16-26` | [CONF-S16-001/AC-11](../04_confirmation/01_CONF-S16-001_sprint_16_scope_and_ac.md) | [ADR-S16-004](../05_solutions/05_ADR-S16-004_async_batch_kafka_and_mail_merge_outbox.md) 0.3, [DES-ARCH-S16-001](./arch/01_DES-ARCH-S16-001_components_and_flows.md) 0.4, [DES-API-S16-001](./api/01_DES-API-S16-001_document_template_api.md) 0.4 | `M0`, `M4`, `M5` | `BE-IT` (Mailpit thật + Webhook signature test) + `QA-Web`: Gửi thủ công & auto từ `workflow.instance.completed`; SMTP lỗi ghi `FAILED` + `Resend`; Provider Webhook có chữ ký hợp lệ cập nhật `DELIVERED/BOUNCED/COMPLAINT` + `in-app-notification` | Not Run | Chưa có |
| `RAW §2.8`, `BR-D13`, `EC-05`, `US-S16-16`, `US-S16-17`, `Q-S16-16` | [CONF-S16-001/AC-12](../04_confirmation/01_CONF-S16-001_sprint_16_scope_and_ac.md) | [ADR-S16-004](../05_solutions/05_ADR-S16-004_async_batch_kafka_and_mail_merge_outbox.md) 0.3, [DES-API-S16-001](./api/01_DES-API-S16-001_document_template_api.md) 0.4 | `M4`, `M5` | `BE-IT`: Lô `<= 20` trả `Merged PDF` (PDFBox + Duplex Padding); lô `25` phiếu chạy Kafka/DB `SKIP LOCKED` fallback trả `.zip` + `in-app-notification` | Not Run | Chưa có |
| `ANL Luồng 7`, `US-S16-01`, `Q-S16-25`, `F-02` | [CONF-S16-001/AC-13](../04_confirmation/01_CONF-S16-001_sprint_16_scope_and_ac.md) | [DES-DB-S16-001](./db/01_DES-DB-S16-001_document_template_schema.md) 0.4, [DES-ARCH-S16-001](./arch/01_DES-ARCH-S16-001_components_and_flows.md) 0.4, [DES-UI-S16-001](./ui/01_DES-UI-S16-001_document_template_ui.md) 0.4 | `M0`, `M1`, `M5` | `BE-IT` + `QA-Web`: Migration `V1.0.1` có đúng **2 System Seeded Templates** (`HR_LABOR_CONTRACT`, `FORM_DYNAMIC_REQUEST`); Core migration `V9.1.0` seed slot `core.document.print-actions` & `<op-doctpl-output-drawer>` gắn được trên `employee`/`form` *(tích hợp S13–S15 kiểm chứng khi S13–S15 có mặt)* | Not Run | Chưa có |
| `BR-D10`, `EC-01`, `US-S16-21` | [CONF-S16-001/AC-14](../04_confirmation/01_CONF-S16-001_sprint_16_scope_and_ac.md) | [ADR-S16-002](../05_solutions/03_ADR-S16-002_three_tier_inheritance_and_unified_merge_context.md) 0.4, [ADR-S16-003](../05_solutions/04_ADR-S16-003_paper_security_qr_verify_and_four_layer_audit.md) 0.3 | `M2`, `M4` | `BE-IT`: Nâng Form v1->v2 & Template v1->v2; chứng từ cũ vẫn mở lại đúng snapshot + `SHA-256` đã phát hành | Not Run | Chưa có |
| `RAW §4`, `BR-D03`, `BR-D14` | [CONF-S16-001/AC-15](../04_confirmation/01_CONF-S16-001_sprint_16_scope_and_ac.md) | [ADR-S16-002](../05_solutions/03_ADR-S16-002_three_tier_inheritance_and_unified_merge_context.md) 0.4, [DES-ARCH-S16-001](./arch/01_DES-ARCH-S16-001_components_and_flows.md) 0.4 | `M2` | `BE-IT` + Code Review: `GrpcPageThroughHelper` nạp `> 250` dòng qua `PluginDataServiceGrpc`; 0 REST chéo, 0 hardcode `size = 100` | Not Run | Chưa có |
| `BR-D11`, `EC-06`, `US-S16-06` | [CONF-S16-001/AC-16](../04_confirmation/01_CONF-S16-001_sprint_16_scope_and_ac.md) | [ADR-S16-001](../05_solutions/02_ADR-S16-001_dual_render_engine_and_vietnamese_pdf.md) 0.3 | `M3` | `BE-IT`: Ảnh `4000x3000px` nén xuống PDF `< 5 MB`; biến thiếu khi phát hành xuất chuỗi rỗng sạch | Not Run | Chưa có |
| `RAW §4`, `api_standards` | [CONF-S16-001/AC-17](../04_confirmation/01_CONF-S16-001_sprint_16_scope_and_ac.md) | [DES-API-S16-001](./api/01_DES-API-S16-001_document_template_api.md) 0.4 | `M0`–`M4` | `BE-IT`: Schema validation 4 khuôn mẫu JSON, `UPPER_SNAKE_CASE`, `ResponseKey`, 0 `Map<String,Object>` | Not Run | Chưa có |
| `ANL §6.1`, `BR-D18`, `US-S16-23`, `US-S16-24` | [CONF-S16-001/AC-18](../04_confirmation/01_CONF-S16-001_sprint_16_scope_and_ac.md) | [DES-UI-S16-001](./ui/01_DES-UI-S16-001_document_template_ui.md) 0.4 | `M5` | `QA-Browser`: 4 bảng Sticky Scroll cố định Header/Footer, ẩn/hiện & đổi thứ tự cột, Context Menu chuột phải + Mobile `>= 40px` | Not Run | Chưa có |
| `ANL §6.2`, `ui_ux_standards`, `US-S16-25` | [CONF-S16-001/AC-19](../04_confirmation/01_CONF-S16-001_sprint_16_scope_and_ac.md) | [DES-UI-S16-001](./ui/01_DES-UI-S16-001_document_template_ui.md) 0.4 | `M5` | `QA-Browser` + Static check: F5 giữ URL state, 0 Modal lạm dụng, 0 emoji Unicode, 100% `vi/en`, 0 `.spec.ts` | Not Run | Chưa có |
| `RAW §4`, `Q1`–`Q12` | [CONF-S16-001/AC-20](../04_confirmation/01_CONF-S16-001_sprint_16_scope_and_ac.md) | [PLAN-S16-001](../05_solutions/06_PLAN-S16-001_sprint_16_delivery_direction.md) 0.3, [DES-UI-S16-001](./ui/01_DES-UI-S16-001_document_template_ui.md) 0.4 | `M6` | `BE-IT` (PG/Redis/MinIO/Mailpit thật) + `QA Dual-Mode`: Desktop `>= 1280px` & Mobile `390x844` (`overflow=0`, `0 console.error`, ảnh) | Not Run | Chưa có |
| `RAW §2.9`, `BR-D15`, `BR-D16`, `US-S16-19`, `US-S16-20`, `US-S16-21`, `Q-S16-21` | [CONF-S16-001/AC-21](../04_confirmation/01_CONF-S16-001_sprint_16_scope_and_ac.md) | [ADR-S16-003](../05_solutions/04_ADR-S16-003_paper_security_qr_verify_and_four_layer_audit.md) 0.3, [DES-DB-S16-001](./db/01_DES-DB-S16-001_document_template_schema.md) 0.4, [DES-API-S16-001](./api/01_DES-API-S16-001_document_template_api.md) 0.4, [DES-UI-S16-001](./ui/01_DES-UI-S16-001_document_template_ui.md) 0.4 | `M4`, `M5` | `BE-IT` + `QA-Browser`: `ENFORCED` chặn `Maker == Checker` (`403 DOCTPL_SOD_VIOLATION`); `RELAXED_SINGLE_APPROVER` chỉ bật được khi `< 2` approver (`409` nếu `>= 2`, có audit log); DB trigger chặn `UPDATE/DELETE` audit; Drawer `Audit & Lineage` đủ 4 tab | Not Run | Chưa có |
| `RAW §2.10`, `BR-D17`, `BR-D18`, `US-S16-22` | [CONF-S16-001/AC-22](../04_confirmation/01_CONF-S16-001_sprint_16_scope_and_ac.md) | [ADR-S16-002](../05_solutions/03_ADR-S16-002_three_tier_inheritance_and_unified_merge_context.md) 0.4, [DES-DB-S16-001](./db/01_DES-DB-S16-001_document_template_schema.md) 0.4, [DES-UI-S16-001](./ui/01_DES-UI-S16-001_document_template_ui.md) 0.4 | `M2`, `M5` | `BE-IT` + `QA-Web`: Phân giải Form Tham số 3 tầng qua `plugins/form`; truyền `runtime_params_data` vào `{{params.*}}` và xem lại ở Snapshot | Not Run | Chưa có |

---

## 1a. Kịch bản bổ sung cho hợp đồng đa nguồn (vẫn `Not Run`)

| AC | Kịch bản cần kiểm chứng | Thiết kế liên quan | Evidence placeholder |
| :--- | :--- | :--- | :--- |
| `AC-03` | 2 nguồn `ONE` + 1 nguồn `MANY`; field registry có source/alias/type; alias trùng và join thiếu bị từ chối | `DES-DB/API/ARCH/UI` v0.4, `ADR-S16-002` | `FIX-S16-MS-001`, checksum TBD, Not Run |
| `AC-15` | `pageThrough` hơn 250 dòng tới exhaustion; tenant/branch forbidden; timeout/circuit-breaker; deterministic ordering | `DES-ARCH/API` v0.4 | `FIX-S16-MS-002`, checksum TBD, Not Run |
| `AC-22` | required source `FAIL`, optional source `EMPTY`, stale form/query/schema version; preview/render/email dùng cùng provenance | `DES-DB/API/ARCH/UI` v0.4 | `FIX-S16-MS-003`, checksum TBD, Not Run |

Các fixture IDs trên là placeholder thiết kế, chưa phải evidence nghiệm thu. AC-06 vẫn phụ thuộc spike `M3.0`; không suy ra Pass từ traceability.

## 1b. Danh mục Fixture, Evidence & Cổng chặn (`DR-S16-06` — Closed)

| Fixture / Evidence ID | Nội dung | Dùng cho | Điều kiện hợp lệ |
| :--- | :--- | :--- | :--- |
| `FIX-S16-M30-01` | `.docx` hợp đồng 10–15 trang tiếng Việt, bảng tràn trang, chữ ký 4 cột | `AC-06`, `AC-04` | Checksum `sha256` ghi trong `spike-report-s16-m30.md`; đổi file ⇒ bump `-01a` và chạy lại `M3.0` |
| `FIX-S16-M30-02` | `.xlsx` bảng kê 120 dòng có `=SUM(...)` | `AC-06`, `AC-07` | Như trên |
| `FIX-S16-M30-03` | Visual A4 120 dòng + 3 ảnh 8 MB + Tem `50x30 mm` | `AC-05`, `AC-06`, `AC-08` | Như trên |
| `FIX-S16-MS-001` | Dataset 2 nguồn `ONE` + 1 `MANY`, alias trùng, join thiếu | `AC-03`, `AC-15`, `AC-22` | Seed PostgreSQL thật; checksum SQL ghi trong test report |
| `FIX-S16-MS-002` | Dataset `> 250` dòng cho `pageThrough`, tenant/branch forbidden | `AC-15` | Seed thật; chứng minh không sót dòng, không lộ tenant |
| `FIX-S16-MS-003` | Form v1/v2 lệch schema, query version cũ/mới | `AC-14`, `AC-22` | Snapshot cũ giữ nguyên bytes/manifest |
| `UI-DS-01..06` | 6 kịch bản Data Source Designer | `AC-03`, `AC-18`, `AC-19` | Ảnh nghiệm thu Desktop/Mobile + 0 `console.error` |
| `WH-S16-01..04` | Webhook replay/skew/signature/rotation cho 4 provider | `AC-11` | Bản ghi ledger + response log; replay `duplicates=1` |
| `MIG-S16-01` | Backup/restore schema tenant | `AC-01`, `AC-21` | Dump + restore + test resolve/snapshot/QR sau restore |
| `DEPT-S16-01` | Adapter S12: create/upload/conflict/unavailable | `AC-04` | Log proxy + mã lỗi map đúng; fallback UI |

**Quy tắc evidence:** fixture ID không thay thế kết quả test; mọi dòng vẫn `Not Run` đến khi QA chạy trên PostgreSQL/Redis/MinIO/Mailpit thật. `M3.0` phải có quyết định `GO|GO_WITH_LIMITS|NO_GO` có ngày/người ký trước khi `AC-06` được đánh giá. Không chuyển `Not Run` thành Pass nếu thiếu artifact/checksum.

### 1c. Đối chiếu đóng blocker thiết kế

| Blocker | Evidence tài liệu | Trạng thái |
| :--- | :--- | :--- |
| `DR-S16-01` | `DES-DB` §1.1, §5.1–5.3; `SOL` §2.2; `PLAN` M1 | Closed (document) |
| `DR-S16-02` | `DES-API` §1.1; `ADR-S16-003` §2.4 | Closed (document) |
| `DR-S16-03` | `DES-API` §2.10 (DTO/status/idempotency toàn bộ) | Closed (document) |
| `DR-S16-04` | `DES-API` §2.1a; `DES-ARCH` §1.2/§3.1; `DES-UI` §4.1; S12 `REV-S12-001` | Closed (document) |
| `DR-S16-05` | `ADR-S16-004` §2.1a; `DES-API` §2.5a; `DES-DB` ledger dedup | Closed (document) |
| `DR-S16-06` | `ADR-S16-001` §4.1; `PLAN` M3.0; mục 1b | Closed (document) |
| `DR-S16-07` | `DES-DB` §5.3; `DES-ARCH` §2 | Closed (document) |
| `DR-S16-08` | `DES-DB` §2.1a; `DES-API` §2.8a; `DES-ARCH` §3.7 | Closed (document) |
| `DR-S16-09` | `ADR-S16-002` §2.2a; `DES-API` §2.8a; `DES-UI` §4.1a; mục 1b | Closed (document) |

## 2. Đối chiếu phủ sóng `26 User Stories`, `18 Business Rules`, `10 Edge Cases` & `Q1`–`Q-S16-26`

| Nhóm đầu vào | Tổng số | Phạm vi phủ sóng trong Bước 05–06 (`v0.4`) | Thiếu sót |
| :--- | :---: | :--- | :---: |
| Quyết định `Q1`–`Q12` (`CONF-S16-001`) | `12/12` | Phủ toàn bộ tại `SOL-S16-001`, `ADR-S16-001..004`, `PLAN-S16-001` và `DES-*` bản `0.4` | `0` |
| Quyết định mới `Q-S16-13`–`Q-S16-26` (`OPENQ-S16-001`) | `14/14` | Engine tự làm (`ADR-S16-001`), ủy thác S12 (`DES-ARCH`, `DES-UI`), 2 seed (`DES-DB`), Provider Webhook (`ADR-S16-004`, `DES-API`), Tenant `SoD` (`ADR-S16-003`, `DES-DB/API/UI`), Core slot migration (`DES-ARCH`) | `0` |
| Quy tắc `BR-D01`–`BR-D18` (`ANL-S16-001`) | `18/18` | Phủ toàn bộ tại `ADR-S16-001..004`, `DES-DB-S16-001` (16 bảng + RLS + trigger), `DES-API-S16-001` và `DES-UI-S16-001` | `0` |
| Ngoại lệ `EC-01`–`EC-10` (`ANL-S16-001`) | `10/10` | `EC-01` (`ADR-S16-002`), `EC-02/03/06/09` (`ADR-S16-001`), `EC-04/10` (`ADR-S16-003`), `EC-05/07` (`ADR-S16-004`), `EC-08` (`ADR-S16-002` + `DES-DB-S16-001`) | `0` |
| User Stories `US-S16-01`–`US-S16-26` | `26/26` | Nhóm A (`01..06`), Nhóm B (`07..12`), Nhóm C (`13..18`), Nhóm D (`19..26`) đều có endpoint trong `DES-API-S16-001` và màn hình/drawer trong `DES-UI-S16-001` | `0` |

---

## 1d. Kết quả kiểm chứng live (2026-12-06)

- **PASS live** các luồng chính: registry/clone/resolve, Studio thiết kế, Data Source Designer, live preview PDF, upload Office trực tiếp, render PDF/DOCX/XLSX/HTML, signed URL, print/copy counter, email SMTP qua Mailpit, batch `MERGED_PDF`/`BULK_ZIP` ≤ 20, SoD, QR public `VALID`, Sticky Table/Context Menu, dual-mode 1440×1000 & 390×844.
- **PARTIAL** (đã ghi trong tồn đọng): Office delegation proxy (fallback `DIRECT_UPLOAD_ONLY`), provider webhook email, batch > 20 async, PDF fixture fidelity, ảnh lớn/auto-resize (`TASK-S16-010`).
- **Bằng chứng tại thời điểm 1d**: TR-S16-001 bản 3.0 (bản hiện hành 4.3 nằm cùng file canonical) với 6 flow/22 ảnh nhúng; REV-S16-001 bản 1.4 (bản hiện hành 2.0) PASS LIVE — DELIVERED; 2 High đã sửa, route-state backlog `TASK-S16-011`. Kết quả remediation hiện hành xem mục 1f.

## 1e. Addendum truy vết UI remediation (2026-12-06)

Yêu cầu trực tiếp của Chủ dự án ngày 2026-12-06 (đọc hiểu nội dung, giảm label/subtitle, icon + tooltip, không lộ ID/key i18n) được PM phân loại là **thay đổi UI trong scope Sprint 16, không đổi nghiệp vụ/AC**. Các dòng dưới bổ sung đường truy vết sang thiết kế `DES-UI-S16-001` 0.5 và item remediation; **không thay đổi kết quả live tại mục 1d** và không chuyển `Not Run` thành Pass.

| AC / bất biến | Nội dung remediation | Thiết kế (0.5) | Item | Cách QA kiểm |
| :--- | :--- | :--- | :--- | :--- |
| `AC-19` (i18n, Zero-Emoji, route-state) | 100% chuỗi đọc hiểu; không khóa i18n thô, enum thô, UUID thô; `en.json` 100% tiếng Anh; tooltip i18n | `DES-UI` 0.5 §1.1, §1.2, §2, §5 | `TASK-551`, `BUG-292` | `R-01..R-04`, `R-08`; kiểm `vi`/`en` trên từng màn hình |
| `AC-18` (Data View, Sticky Table, Context Menu) | Bổ sung filter/sort/column visibility/order/page size + context menu cho 3 bảng Settings; giữ header/footer cố định; URL state | `DES-UI` 0.5 §3, §4.4, §2.3 | `TASK-551` | `R-05`, `R-06`; QA thao tác từng bảng Desktop/Mobile |
| `AC-19` (Stable Element ID) | ID ổn định cho 100% phần tử tương tác/dữ liệu; inventory selector QA | `DES-UI` 0.5 §1.3, §4.0 | `TASK-551` | `R-05`; script chọn `#id` end-to-end |
| `AC-19` (Route-Driven State) | Filter/search/page/size/sort/drawer/stepper lên URL; F5/Back/Forward; chống lặp prefix | `DES-UI` 0.5 §2.1–§2.4 | `TASK-551` (`BUG-289`, `BUG-290`) | Mở drawer/F5/Back; assert URL một prefix |
| `AC-20` (Dual-mode) | Mobile 390x844 không tràn, touch `>= 40px`, 0 `console.error` | `DES-UI` 0.5 §4.3, §6 | `TASK-551` (`BUG-291`) | `R-06`, `R-07`; ảnh luồng end-to-end |

**Giới hạn:** Addendum này chỉ là đường truy vết yêu cầu; nghiệm thu thực tế vẫn phụ thuộc QA retest TR-S16-001 4.0 và PM DoD. Không có phê duyệt DES 0.5 độc lập trong biên bản này.

## 1f. Kết quả đóng UI remediation (2026-12-06)

QA retest 5 vòng trên cùng TR canonical; version cuối **TR-S16-001 4.3 PASS**, PM DoD **REV-S16-001 2.0**. Không đổi AC/API/DB; kết quả live baseline tại mục 1d được giữ, các dòng remediation dưới đây là trạng thái nghiệm thu hiện hành.

| AC / bất biến | Kết quả 4.3 | Bằng chứng | Item đã đóng |
| :--- | :--- | :--- | :--- |
| `AC-18` (Data View, Sticky Table, Context Menu) | **Pass** — 5 bảng chính + 3 bảng Settings; header/footer cố định; filter/sort/cột/cỡ trang/URL; context menu 6–7 mục + Esc | TR 4.3 Hình 1–4, 15, 17, 20 | `BUG-289`, `BUG-295` |
| `AC-19` (i18n, Zero-Emoji, route-state, stable ID) | **Pass** — 0 khóa i18n thô, 0 enum thô, 0 UUID text/title/aria; `en` sạch; F5 khôi phục URL; `#id` slug chọn được | TR 4.3 Hình 7, 35, 37, 41 | `TASK-551`, `BUG-290/292/293/294/296/299/300` |
| `AC-20` (Dual-mode, mobile) | **Pass** — 19 màn/trạng thái, 463 lượt control, 0 phần tử `< 40×40`; `scrollWidth=innerWidth=390`; 0 `console.error` | TR 4.3 ảnh `-v43` mobile | `BUG-291`, `BUG-297` |
| Cột "CHỨNG TỪ" lỗi lô | **Pass** — `—` + mask 8 ký tự + copy; mã lỗi chỉ ở cột chi tiết | TR 4.3 `bug-298-*` | `BUG-298` |
| Tooltip kỹ thuật | **Pass** — Job/template/provider/record ID chỉ mask; badge audit dùng nhãn dịch | TR 4.3 `bug-299-*`, `bug-300-*` | `BUG-299/300` |

**Giới hạn còn lại:** F-03 Office upload, AC-22, K80/tem, batch >20 async, auto-resize ảnh và provider webhook `Not Run` do thiếu fixture/phạm vi; Back/Forward từng filter phụ thuộc Core host `replaceUrl:true`; server-side search tại `TASK-553`. Các mục này không chặn DoD UI và đã có owner/backlog.

## 3. Vấn đề mở & bước tiếp theo

- **Đã xong**: `DR-S16-01..09` đóng ở mức tài liệu; Bước 07 (`07_items/`), Bước 08 (`08_testing/`) và Bước 09 (`09_review/`) hoàn tất; QA 4.3 PASS, PM DoD 2.0 PASS — Ready for Owner Acceptance.
- **UI remediation 2026-12-06**: `TASK-551` và `BUG-292`…`BUG-300` đã `Done (QA)`; 0 Critical/High/Medium/Low mở trong phạm vi. Kết quả nghiệm thu hiện hành tại mục 1e/1f và `TR-S16-001` 4.3; Chủ dự án xác nhận nghiệm thu là bước ký riêng.
- **Hardening chuyển tiếp**: `TASK-S16-008` (Medium) và `TASK-S16-010` (Low) — xem mục 1d và REV-S16-001 §4.
- **Rủi ro còn lại**: schema drift từ plugin consumer S13–S15 (validate allowlist khi họ đóng góp) và proxy S12 downtime (đã có fallback).
