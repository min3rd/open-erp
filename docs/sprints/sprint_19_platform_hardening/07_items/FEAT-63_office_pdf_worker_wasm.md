# FEAT-63: PDF mã hóa/tệp lớn bằng Web Worker, OffscreenCanvas và WASM/server fallback

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `FEAT-63` |
| **Sprint** | Sprint 19 — `sprint_19_platform_hardening` |
| **Loại** | Feature / office-webapp PDF |
| **Mức độ** | `Medium` |
| **Trạng thái** | `Done (QA)` — TR-S19-001 1.7 PASS; PDFBox backend 26/26 + office 679/679; browser E2E Desktop/Mobile 8/8 (password, progress/cancel, oversize); BUG-307 Resolved (2026-12-07) |
| **Tranche** | 3 |
| **Owner** | Developer Agent (plugin office-webapp) khi mở khóa |
| **Reviewer** | Architect; QA/QC; PM |
| **Nguồn** | Goal Chủ dự án 2026-12-06, nhóm G7; [RAW-S19-001](../01_raw_notes/01_RAW-S19-001_platform_hardening_requirements.md); [ANL-S19-001](../02_analysis/01_ANL-S19-001_platform_hardening_analysis.md); [CONF-S19-001](../04_confirmation/01_CONF-S19-001_sprint_19_scope_and_ac.md); [SOL-S19-002](../05_solutions/02_SOL-S19-002_tranche_2_3_roadmap.md) |
| **AC liên quan** | `AC-S19-26`, `AC-S19-27`, `AC-S19-28` |
| **Depends on** | Tranche 2 QA Pass; `TASK-477` (PDF viewer Sprint 12); quyết định PDF password/server fallback tại `CONF-S19-001` |
| **Blocks** | `TASK-571`, `TASK-572`; mở PDF mã hóa và tệp lớn |

## 1. Mục tiêu

Mở rộng `office-webapp` ngoài giới hạn client-side hiện tại: giải mã/render PDF trong Web Worker với `OffscreenCanvas`, bổ sung adapter WASM/server-side fallback cho tệp lớn hoặc mã hóa, và nâng giới hạn 25 MB có kiểm soát.

## 2. Phạm vi

- Worker protocol cho parse/decrypt/render PDF; không block main thread.
- `OffscreenCanvas` khi trình duyệt hỗ trợ; fallback canvas chính.
- Adapter WASM hoặc server-side cho tệp mã hóa/lớn; chính sách lưu mật khẩu, không log bí mật.
- Nâng giới hạn tệp có streaming/chunk; thông báo lỗi i18n; đo bộ nhớ.

## 3. Không thuộc phạm vi

- Viết lại toàn bộ PDF editor.
- Word/Excel/PowerPoint.
- Lưu mật khẩu PDF vào log/analytics.

## 4. Task con

| Task | Nội dung | Trạng thái |
| :--- | :--- | :--- |
| [TASK-571](./TASK-571_pdf_decrypt_render_worker.md) | Worker giải mã/render PDF + OffscreenCanvas | Done (QA) |
| [TASK-572](./TASK-572_pdf_wasm_server_fallback_and_size.md) | Adapter WASM/server fallback + nâng giới hạn 25 MB | Done (QA) |

## 5. Tiêu chí hoàn thành

- [ ] PDF mã hóa mở được khi có mật khẩu hợp lệ; sai mật khẩu báo lỗi i18n, không crash.
- [ ] Render PDF lớn không treo UI; main thread responsive; bộ nhớ trong ngưỡng.
- [ ] Tệp > 25 MB xử lý qua fallback hoặc streaming, không tải toàn bộ vào RAM.
- [ ] Không log mật khẩu/nội dung tệp; tenant isolation giữ nguyên.
- [ ] QA desktop + mobile 390×844; 0 `console.error`.

## 6. Rủi ro

- WASM/server fallback tăng hạ tầng và chi phí.
- `OffscreenCanvas` không hỗ trợ đồng đều trên mobile/trình duyệt cũ.
- Giải mã PDF là bề mặt bảo mật nhạy cảm.

## 7. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | PM tạo FEAT roadmap từ goal Chủ dự án | PM |
| 0.2 | 2026-12-07 | QA TR-S19-001 1.3: PDFBox backend 26/26 + office 679/679, browser E2E đúng/sai mật khẩu desktop/mobile 2/2, 0 application console/overflow; `BUG-307` Resolved → `Done (QA)` | QA/QC; `s19-tr13-qa-pdf-e2e-20261207-0735.log`, `s19-tr13-pdf-backend-20261207-045452.log` |
