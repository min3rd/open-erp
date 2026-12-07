# TASK-571: Giải mã và render PDF trong Web Worker với OffscreenCanvas

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `TASK-571` |
| **Thuộc Feature** | [FEAT-63](./FEAT-63_office_pdf_worker_wasm.md) |
| **Sprint** | Sprint 19 — `sprint_19_platform_hardening` |
| **Loại** | Frontend / PDF engine |
| **Mức độ** | `Medium` |
| **Trạng thái** | `Done (QA)` — TR-S19-001 1.3 PASS; PDFBox backend 26/26; browser E2E Desktop/Mobile PASS 2/2 (2026-12-07) |
| **Tranche** | 3 |
| **Owner** | Developer Agent (office-webapp) khi mở khóa |
| **Reviewer** | Architect; QA/QC |
| **Nguồn** | [FEAT-63](./FEAT-63_office_pdf_worker_wasm.md); `TASK-477` Sprint 12; [CONF-S19-001](../04_confirmation/01_CONF-S19-001_sprint_19_scope_and_ac.md) |
| **Depends on** | `FEAT-63`; Tranche 2 QA Pass; `TASK-477` |
| **Blocks** | `TASK-572`; mở PDF mã hóa |

## 1. Mục tiêu

Đưa parse/decrypt/render PDF sang Web Worker với `OffscreenCanvas`, không block main thread và không lưu mật khẩu/nội dung nhạy cảm.

## 2. Phạm vi dự kiến

| Đường dẫn | Nội dung |
| :--- | :--- |
| `plugins/office-webapp/web/src/app/core/office/pdf*.ts` | Worker protocol, decrypt/render |
| `plugins/office-webapp/web/src/app/core/office/pdf.worker.ts` | Worker xử lý PDF |
| `plugins/office-webapp/web/src/app/ui/pdf/` | Trạng thái loading/error/password |
| `plugins/office-webapp/web/src/i18n/` | Thông báo lỗi i18n |

## 3. Tiêu chí hoàn thành

- [ ] PDF thường và PDF mã hóa (có mật khẩu đúng) render được.
- [ ] Sai/thiếu mật khẩu báo lỗi i18n, không crash, không log mật khẩu.
- [ ] Render trong Worker; main thread không đứng khi tệp lớn.
- [ ] `OffscreenCanvas` dùng khi hỗ trợ; fallback canvas chính khi không.
- [ ] Không log nội dung tệp; tenant isolation giữ nguyên.
- [ ] QA desktop/mobile; 0 `console.error`.

## 4. Kiểm chứng

- Thử PDF thường, mã hóa đúng/sai mật khẩu, tệp nhiều trang.
- Đo thời gian main thread block; ghi baseline và ảnh.

## 5. Ghi chú

- Không thêm thư viện PDF bên thứ ba nếu chưa được duyệt.
- Không lưu mật khẩu vào IndexedDB/localStorage.

## 6. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | PM tạo task roadmap từ FEAT-63 | PM |
| 0.2 | 2026-12-07 | Browser E2E nhập mật khẩu thật Desktop/Mobile PASS 2/2; worker/fallback render PDF đã giải mã; backend 26/26 | Developer handoff; evidence `s19-tr13-pdf-playwright-20261207-051920.log`, `s19-tr13-pdf-results-20261207-051920.json` |
