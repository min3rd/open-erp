# [REV-S16-001] Nghiệm thu Sprint 16 — Document Template Studio

| Thuộc tính | Giá trị |
| :--- | :--- |
| ID / loại / sprint | REV-S16-001 / Sprint review & DoD / Sprint 16 |
| Trạng thái | **PASS — READY FOR OWNER ACCEPTANCE (2.0, 2026-12-06)**; **0 bug `Critical`/`High`/`Medium`/`Low` mở trong phạm vi Sprint 16**; UI remediation hoàn tất theo `TR-S16-001` 4.3; nghiệm thu của Chủ dự án là bước ký riêng, chưa đóng Sprint |
| Người quyết định | PM Agent (DoD gate) / QA/QC (sign-off 4.3) / Chủ dự án (customer acceptance — Pending) |
| Baseline | Commit `611174c1` + working tree 2026-12-06 (vòng sửa 5); plugin image `open-erp/document-template:1.0.0` `sha256:a93f8af1…` (created `2026-12-06T10:44:22Z`), container `ad702fbf…` trên `openerp-net` |
| Bằng chứng | [TR-S16-001 4.3](../08_testing/01_TR-S16-001_sprint_16_qa.md) — báo cáo QA canonical duy nhất, 99 ảnh nhúng (29 ảnh `-v43`); 6 flow end-to-end; 22 AC |

---

## 1. Tóm tắt điều hành

Plugin `document-template` đã được cài thật trên hạ tầng Docker, migration 16 bảng + 2 seed chạy trong schema tenant, plugin container `ACTIVE` và UI hiển thị trong Core shell. Sau yêu cầu trực tiếp của Chủ dự án ngày 2026-12-06 về khả năng đọc hiểu và mật độ, UI được **thiết kế lại và remediation qua 5 vòng QA**: loại bỏ khóa i18n thô/enum thô/UUID thô khỏi text, tooltip, aria-label; giảm label/subtitle, chuyển sang icon ngữ nghĩa + tooltip; Sticky Scroll Table + filter/sort/cột/cỡ trang + Context Menu đồng bộ URL; stable ID; mobile 390×844 không tràn và toàn bộ control tương tác `>= 40×40`; 0 `console.error`.

| Hạng mục | Kết quả |
| :--- | :--- |
| Plugin install | **PASS** — `PLUGIN_INSTALL_SUCCESS`, `ACTIVE`, schema `tenant_815326cf_document_template` |
| Core slot/UI manifest | **PASS** — `core.document.print-actions` + screen `op-document-template-app` |
| Studio & Data Source Designer | **PASS** — 3 vùng, 5 bước, catalog thật, source `ONE/MANY`, preview |
| Live preview & PDF | **PASS** — PDF Unicode, HTML, watermark DRAFT, QR |
| DOCX/XLSX/HTML output | **PASS** — output snapshot, render thật |
| Office template upload | **PASS một phần** — upload trực tiếp đã kiểm 3.0; lượt retest 4.3 `Not Run` vì không có fixture `.docx` |
| Email | **PASS** — email log + Mailpit nhận thư |
| Batch | **PASS** — `MERGED_PDF` + `BULK_ZIP`; case lỗi giữ `FAILED`; >20 async `Not Run` |
| QR Verify | **PASS** — public route `VALID/INVALID/REVOKED`, nhãn i18n |
| SoD & Revocation | **PASS** — policy tenant, audit log; bản thu hồi bị chặn tải |
| Build/test | **PASS** — backend 8/8, Angular build, UI audit 0 lỗi, i18n 100%, validate PASS |
| Browser | **PASS** — 0 `console.error`, 0 page error, overflow 0; 19 màn/trạng thái mobile 0 control `< 40×40` |

---

## 2. Điều kiện DoD

| Điều kiện | Kết quả | Ghi chú |
| :--- | :--- | :--- |
| 0 bug `Critical`/`High` | **ĐẠT** | 0 mở; toàn bộ 9 bug High/Medium/Low của remediation (`BUG-292`…`BUG-300`) đã `Done (QA)` |
| 0 bug `Medium`/`Low` trong phạm vi | **ĐẠT** | `BUG-297` mobile và `BUG-298` cột chứng từ được sửa và retest 4.3, không defer |
| Giao diện đọc hiểu, không ID/key thô | **ĐẠT** | Không khóa i18n thô, enum thô, UUID trong text/title/aria; `en.json` sạch tiếng Việt; audit script 601 key plugin / 4748 key Core |
| Mật độ ERP, icon + tooltip | **ĐẠT** | Label/subtitle rút gọn, tooltip i18n; `text-xs`/`sm`, spacing chuẩn ERP |
| Sticky Table + filter/sort/cột/cỡ trang/context menu | **ĐẠT** | 5 bảng chính + 3 bảng Settings; header/footer cố định; context menu + Esc |
| Route-Driven State | **ĐẠT** | Tab/filter/sort/page/size/drawer/stepper lên URL; F5 khôi phục; Back/Forward từng filter còn giới hạn Core `replaceUrl:true` |
| Stable Element ID | **ĐẠT** | `doctpl-*` kebab-case, script QA chọn `#id`; ID có dấu chấm đã slug (`branch.name` → `branch-name`) |
| Mobile `>= 40px`, overflow 0 | **ĐẠT** | 19 màn/trạng thái, 463 lượt control, 0 phần tử `< 40×40`; `scrollWidth = innerWidth = 390` |
| Multi-tenant & RLS | **ĐẠT (schema)** | Schema riêng + `tenant_id` + RLS; QA trên tenant thật |
| In/xuất & QR | **ĐẠT** | PDF/DOCX/XLSX/HTML, Signed URL, QR public verify |
| Email & Batch | **ĐẠT** | Mailpit thật; Merged PDF + ZIP |
| SoD & Audit | **ĐẠT** | Policy `RELAXED_SINGLE_APPROVER`, approval log append-only |
| Tài liệu 3 bộ + TR canonical | **ĐẠT** | User/Deployment/Developer Guide; duy nhất TR-S16-001 4.3; `check-docs` 0 lỗi |

---

## 3. Thay đổi phạm vi nhỏ đã ghi nhận

- **UI remediation 2026-12-06**: `DES-UI-S16-001` 0.5 bổ sung Readable Content Invariant R1–R10, Density & Tooltip, Stable ID, route-state 7 bảng, ma trận screen/ID, catalog i18n và QA R-01..R-09; không đổi AC/API/DB.
- Permission `doctpl:reprint:override` (thay mã 4-segment trong design để pass validator manifest).
- Office WebApp delegation dùng fallback `DIRECT_UPLOAD_ONLY` khi Core Proxy chưa cấu hình; upload tải trực tiếp đã kiểm chứng ở baseline 3.0.
- Batch >20 async, provider webhook email, K80/tem, Form tham số động và PDF fixture benchmark chưa chạy trong các lượt QA remediation; ngoài phạm vi UI, theo dõi tại `TASK-S16-008`.
- Thay đổi additive tại shared UI trong Sprint 16 (ID inputs, `tableId`, `panelId`, context menu IDs) đã được kiểm không phá consumer; migrate toàn bộ repo tách `TASK-552`.

---

## 4. Tồn đọng chuyển tiếp (ngoài phạm vi nghiệm thu UI)

| Item | Nội dung | Mức | Trạng thái / Owner |
| :--- | :--- | :--- | :--- |
| `TASK-S16-008` | Office delegation proxy thật + provider webhook + batch >20 async + PDF fixture benchmark | Medium | Open (hardening) — Developer |
| `TASK-S16-010` | Image auto-resize theo DPI và tối ưu PDF lớn | Low | Backlog — Developer |
| `TASK-552` | Migrate `inputId`/`buttonId`/`panelId` toàn bộ shared UI/consumer | Medium | Backlog — Developer |
| `TASK-553` | Server-side `q` cho Outputs/Emails/Batch (hiện lọc client-side trang hiện tại) | Medium | Backlog — Architect/Developer |
| Giới hạn QA | F-03 Office upload `Not Run` (thiếu fixture `.docx`); AC-22/K80/tem/>20 async/auto-resize `Not Run`; provider message/form ref không có dữ liệu để hover | — | Ghi tại TR 4.3 §8, không chặn UI |

---

## 5. Bàn giao

- Source: `plugins/document-template/` (backend, web, migrations, deploy), Core `V9.1.0__document_template_slot.sql`, `PublicDocumentVerifyResource`.
- Tài liệu: [User Guide](../../../06_user_guides/sprint_16_document_template_user_guide.md), [Deployment Guide](../../../07_deployment_guides/document_template_deployment_guide.md), [Developer Guide](../../../08_developer_guides/document_template_developer_guide.md).
- QA duy nhất: [TR-S16-001 4.3](../08_testing/01_TR-S16-001_sprint_16_qa.md) — 6 flow end-to-end, 99 ảnh nhúng tại `08_testing/evidence/`, ma trận 22 AC, 0 Critical/High/Medium/Low mở.
- **Trạng thái nghiệm thu**: PM DoD gate **PASS**, sẵn sàng để Chủ dự án nghiệm thu. Sprint 16 **chưa đóng**; chỉ đóng sau xác nhận của Chủ dự án.

## 6. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0–1.4 | 2026-12-05/06 | Nghiệm thu live baseline, 0 Critical/High; UI redesign lần 1 | QA 3.0 |
| 2.0 | 2026-12-06 | Đóng gate remediation: TR 4.3 PASS, `BUG-292`…`BUG-300` Done (QA), 0 Critical/High/Medium/Low mở; chuyển Ready for Owner Acceptance | QA/PM |
