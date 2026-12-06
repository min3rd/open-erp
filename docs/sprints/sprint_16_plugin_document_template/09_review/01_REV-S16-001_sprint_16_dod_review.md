# [REV-S16-001] Nghiệm thu Sprint 16 — Document Template Studio

| Thuộc tính | Giá trị |
| :--- | :--- |
| ID / loại / sprint | REV-S16-001 / Sprint review & DoD / Sprint 16 |
| Trạng thái | **PASS LIVE — DELIVERED (2026-12-06, cập nhật 1.3 sau thiết kế lại UI và ẩn/hiện panel)**; 0 bug `Critical`/`High`; 14 lỗi QA đã sửa; tồn đọng Medium/Low ghi §4 |
| Người quyết định | Chủ dự án (yêu cầu QA live) / PM Agent / QA/QC |
| Baseline | Docker dev stack ngày 2026-12-06; plugin `document-template@1.0.0` ACTIVE trên tenant `integration-office`; UI redesign 2026-12-06 |
| Bằng chứng | [TR-S16-001](../08_testing/01_TR-S16-001_sprint_16_qa.md) (báo cáo QA duy nhất) · ảnh luồng [evidence/](../08_testing/evidence/) |

---

## 1. Tóm tắt điều hành

Plugin `document-template` đã được cài thật qua API trên hạ tầng Docker, migration 16 bảng + 2 seed chạy trong schema tenant, plugin container ACTIVE và UI hiển thị trong Core shell. QA live đã đi qua toàn bộ luồng nghiệp vụ: kho mẫu, Studio kéo-thả, Data Source Designer đa nguồn, upload DOCX/XLSX, live PDF preview, phát hành SoD, in/xuất PDF-DOCX-XLSX-HTML, Signed URL, email qua Mailpit, batch PDF/ZIP, settings và QR verify công khai. Ngày 2026-12-06 giao diện được **thiết kế lại** theo phản hồi “chưa thuận tiện cho người dùng”: nav rõ ràng, Kho mẫu có chi tiết/cột/hành động trực tiếp, Studio 3 vùng có Lớp + Thuộc tính, Data Source Designer có nút Tiếp tục; route/F5 được sửa và QA lại desktop/mobile, 0 `console.error`.

| Hạng mục | Kết quả |
| :--- | :--- |
| Plugin install | **PASS** — `PLUGIN_INSTALL_SUCCESS`, `ACTIVE`, schema `tenant_815326cf_document_template` |
| Core slot/UI manifest | **PASS** — `core.document.print-actions` + screen `op-document-template-app` |
| Studio & Data Source Designer | **PASS** — 3 vùng, 5 bước, catalog thật, source ONE/MANY, preview |
| Live preview & PDF | **PASS** — PDF Unicode 23–24 KB, HTML, watermark DRAFT, QR |
| DOCX/XLSX/HTML output | **PASS** — 201 `DOCTPL_OUTPUT_RENDERED` |
| Office template upload | **PASS** — DOCX thật, SHA-256, validator 0 lỗi; proxy delegation dùng fallback |
| Email | **PASS** — 6 `SENT`, Mailpit nhận 6 |
| Batch | **PASS** — MERGED_PDF + BULK_ZIP `COMPLETED`; case lỗi trước phát hành giữ đúng trạng thái `FAILED` |
| QR Verify | **PASS** — public route `VALID`; token sai bị chặn |
| SoD | **PASS** — policy tenant, submit/approve, audit log |
| Build/test | **PASS** — backend 8/8 unit, package, Core compile, Angular build, i18n strict |
| Browser | **PASS** — 0 `console.error`, 0 page error, overflow 0 ở 1440×1000 |

---

## 2. Điều kiện DoD

| Điều kiện | Kết quả | Ghi chú |
| :--- | :--- | :--- |
| 0 bug `Critical`/`High` | **ĐẠT** | 10 lỗi phát hiện trong QA đã sửa, không còn mở |
| Giao diện đồng nhất plugin/layout | **ĐẠT** | `@shared` table/drawer/badge/select; Core shell; dark theme |
| Kéo-thả/vẽ thiết kế biểu mẫu | **ĐẠT** | Visual Canvas, palette 8 loại, inspector, page preset |
| Kết nối nhiều loại dữ liệu | **ĐẠT (UI/API)** | Entity/Form/Workflow/Param/Computed; catalog và preview thật |
| Xem trước bản thiết kế | **ĐẠT** | Live PDF-like preview + backend PDF/HTML |
| Multi-tenant & RLS | **ĐẠT (schema)** | Schema riêng + tenant_id + RLS; QA trên tenant thật |
| In/xuất & QR | **ĐẠT** | PDF/DOCX/XLSX/HTML, Signed URL, QR public verify |
| Email & Batch | **ĐẠT** | Mailpit thật; Merged PDF + ZIP |
| SoD & Audit | **ĐẠT** | Policy `RELAXED_SINGLE_APPROVER` đúng guard, approval log append-only |
| Tài liệu 3 bộ | **ĐẠT** | User/Deployment/Developer Guide + QA report duy nhất |

---

## 3. Thay đổi phạm vi nhỏ đã ghi nhận

- **UI redesign 2026-12-06**: thanh nav ngang, Kho mẫu + drawer chi tiết/cột, Studio 3 vùng với Lớp/Thuộc tính, palette nhấn-để-thêm, Source Designer có nút Tiếp tục; sửa route reset khi plugin host tạo lại element. Bổ sung **ẩn/hiện panel trái-phải + chế độ tập trung** (zoom 75%) với trạng thái `left=0`/`right=0` trên URL.
- Permission `doctpl:reprint:override` (thay mã 4-segment trong design để pass validator manifest).
- Office WebApp delegation dùng fallback `DIRECT_UPLOAD_ONLY` khi Core Proxy chưa cấu hình; upload tải trực tiếp đã kiểm chứng.
- Batch >20 async và Provider Webhook email chưa test trong lượt QA này; không chặn phạm vi Studio.
- PDF fidelity theo fixture Word chưa đo sai lệch; QA xác nhận PDF Unicode và các block layout chạy thật.

---

## 4. Tồn đọng chuyển tiếp

| Item | Nội dung | Mức | Trạng thái |
| :--- | :--- | :--- | :--- |
| `TASK-S16-008` | Office delegation proxy thật + provider webhook + batch >20 async + PDF fixture benchmark | Medium | Open (hardening) |
| `TASK-S16-010` | Image auto-resize theo DPI và tối ưu PDF lớn | Low | Backlog |

## 5. Bàn giao

- Source: `plugins/document-template/` (backend, web, migrations, deploy), Core `V9.1.0__document_template_slot.sql`, `PublicDocumentVerifyResource`.
- Tài liệu: [User Guide](../../../06_user_guides/sprint_16_document_template_user_guide.md), [Deployment Guide](../../../07_deployment_guides/document_template_deployment_guide.md), [Developer Guide](../../../08_developer_guides/document_template_developer_guide.md).
- QA duy nhất: [TR-S16-001](../08_testing/01_TR-S16-001_sprint_16_qa.md) với 14 ảnh theo luồng tại `08_testing/evidence/`.
