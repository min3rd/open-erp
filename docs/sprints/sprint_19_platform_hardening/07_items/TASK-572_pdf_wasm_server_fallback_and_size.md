# TASK-572: Adapter WASM/server-side fallback và nâng giới hạn tệp 25 MB

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `TASK-572` |
| **Thuộc Feature** | [FEAT-63](./FEAT-63_office_pdf_worker_wasm.md) |
| **Sprint** | Sprint 19 — `sprint_19_platform_hardening` |
| **Loại** | Frontend/Backend / PDF fallback |
| **Mức độ** | `Medium` |
| **Trạng thái** | `Done (QA)` — TR-S19-001 1.3 PASS; PDFBox backend + server fallback; browser E2E mật khẩu đúng/sai Desktop/Mobile 2/2, BUG-307 Resolved (2026-12-07) |
| **Tranche** | 3 |
| **Owner** | Developer Agent (office-webapp/backend) khi mở khóa |
| **Reviewer** | Architect; QA/QC |
| **Nguồn** | [FEAT-63](./FEAT-63_office_pdf_worker_wasm.md); [CONF-S19-001](../04_confirmation/01_CONF-S19-001_sprint_19_scope_and_ac.md) |
| **Depends on** | `TASK-571`; quyết định server/WASM tại CONF |
| **Blocks** | Mở tệp lớn/mã hóa ngoài client |

## 1. Mục tiêu

Bổ sung adapter WASM hoặc server-side fallback cho PDF mã hóa/tệp lớn và nâng giới hạn 25 MB có streaming, thông báo lỗi rõ.

## 2. Phạm vi dự kiến

| Đường dẫn | Nội dung |
| :--- | :--- |
| `plugins/office-webapp/web/src/app/core/office/pdf-*` | Adapter interface, chọn WASM/server |
| `plugins/office-webapp/src/main/java/` | Endpoint fallback nếu chọn server-side |
| `plugins/office-webapp/web/src/app/office-webapp.component.ts` | Bỏ hard limit 25 MB; streaming/chunk |
| `docs/07_deployment_guides/` | Cấu hình fallback, giới hạn, bảo mật |

## 3. Tiêu chí hoàn thành

- [ ] Tệp > 25 MB mở được qua fallback hoặc streaming; không nạp toàn bộ vào RAM.
- [ ] PDF mã hóa xử lý được qua fallback khi client không hỗ trợ.
- [ ] Giới hạn mới có cấu hình, thông báo i18n; không hardcode rải rác.
- [ ] Mật khẩu/nội dung không lưu log; tenant isolation và quyền tệp giữ nguyên.
- [ ] QA desktop/mobile, đo bộ nhớ/thời gian; 0 `console.error`.
- [ ] Tài liệu deployment/developer cập nhật.

## 4. Kiểm chứng

- Thử tệp 30–100 MB, PDF mã hóa, mobile; đo memory/latency.
- Kiểm tra fallback khi WASM/server không khả dụng; ghi baseline.

## 5. Ghi chú

- Server-side fallback phải qua API chuẩn và kiểm quyền tenant.
- Không đưa binary WASM lớn vào bundle nếu không được duyệt.

## 6. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | PM tạo task roadmap từ FEAT-63 | PM |
| 0.2 | 2026-12-07 | Developer bổ sung browser E2E thật cho server fallback: fixture AES-128, Playwright desktop/mobile 2/2 PASS, backend 26/26; chuyển `In Review`, chờ QA | Developer handoff; evidence `s19-tr13-pdf-playwright-20261207-051920.log`, `s19-tr13-pdf-results-20261207-051920.json`, `s19-tr13-pdf-backend-20261207-045452.log` |
| 0.3 | 2026-12-07 | QA TR-S19-001 1.3 rerun độc lập: sai mật khẩu `400 OFFICE_PDF_INVALID_PASSWORD` + i18n, đúng `200 application/pdf`, canvas ink, 0 application console/pageerror, overflow 0, 6 ảnh; `BUG-307` Resolved → `Done (QA)` | QA/QC; `s19-tr13-qa-pdf-e2e-20261207-0735.log`, `s19-tr13-qa-pdf-e2e-summary-20261207.json` |
