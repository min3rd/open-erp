# [FEAT-S16-001] Document Template Studio — Thiết kế kéo-thả, đa nguồn dữ liệu & xem trước

| Thuộc tính | Giá trị |
| :--- | :--- |
| ID / loại / sprint | FEAT-S16-001 / Feature / Sprint 16 |
| Trạng thái | **Done (QA) — TR-S16-001 4.3 PASS (2026-12-06)** — build PASS, QA live Docker, 0 bug `Critical`/`High`/`Medium`/`Low` mở trong phạm vi |
| Owner | Developer Agent (Web/Plugin UI) |
| Module | `plugins/document-template/web` · `plugins/document-template/src/main/resources/META-INF/resources` |
| Phụ thuộc | FEAT-S16-002 (API plugin), `@shared/*`, Sprint 12 baseline |
| AC liên quan | `AC-03`, `AC-04` (UI upload/direct mode), `AC-05`, `AC-08` (preview formatters), `AC-18`, `AC-19`, `AC-22` (UI) |

## 1. Phạm vi đã giao

- Shell plugin `<op-document-template-app>` 5 tab: Kho mẫu, Lịch sử xuất, Email, Hàng loạt, Cài đặt; route-driven state (`?tab=`, `?studioTab=`, `?sourceKey=`, `?drawer=...`, `?step=`, `?zoom=`, `?versionId=`, `?previewRecordId=`).
- Kho mẫu dùng `@shared` Sticky Table: lọc/sắp xếp/ẩn-hiện & đổi thứ tự cột, số hàng/trang, lưu preference `localStorage`, Context Menu chuột phải đầy đủ và Action Sheet `>= 40px` trên Mobile.
- Studio 3 vùng: Merge Field Picker + Data Source Designer (5 bước) + Visual Canvas kéo-thả/vẽ + Live Preview.
- Visual Canvas hỗ trợ Text, Field, Table lặp dòng, Image, Signature (keep-together), Barcode/QR, Line, Page break; kéo từ palette, kéo di chuyển, resize, chỉnh toạ độ/kích thước/cỡ chữ/căn lề/nội dung.
- Data Source Designer: catalog named-query thật từ `employee`, `org-structure`, `form`, `workflow` (workflow hiển thị unavailable nếu named-query chưa allowlist), alias/join/limits/timeout/on_missing, validate + preview 20 dòng.
- Live preview client-side (PDF-like HTML) dùng cùng layout, formatters `num2words_vi`, `formatCurrency`, `formatDate`, `formatBytes`, `vietQR`; watermark trạng thái; QR preview; tải PDF mẫu từ backend.
- Shell phụ trợ: Lịch sử xuất (Signed URL/revoke/SHA-256/provenance), Email log (resend/body), Batch jobs (merged PDF/ZIP, retry), Settings (Mail channel/SoD/Brand assets/Param binding), QR Verify, `<op-doctpl-output-drawer>` cho slot `core.document.print-actions`.
- Mobile `390x844`: Studio read-only shell, bảng cuộn trong vùng nội dung, action sheet `>= 40px`, `overflow = 0`, 0 `console.error` (CDP harness).

## 2. Bằng chứng

- `npm run document-template:ui:build` PASS (initial total 782 kB; main 653 kB / styles 129 kB).
- `npm run i18n:check:strict` PASS 13 locale.
- CDP dual-mode: 1440×1000 và 390×844 — `scrollWidth == innerWidth`, 0 console error, 0 page error.
- Ảnh theo luồng: [kho mẫu](../08_testing/evidence/flow-01-template-registry.png), [Studio](../08_testing/evidence/flow-03-studio-design.png), [live preview](../08_testing/evidence/flow-07-live-preview.png); toàn bộ ảnh tại [TR-S16-001](../08_testing/01_TR-S16-001_sprint_16_qa.md) (bản hiện hành 4.3, 99 ảnh nhúng).

## 3. Giới hạn đã biết

- Office WebApp delegation dùng fallback `DIRECT_UPLOAD_ONLY` khi Core Proxy/S12 không khả dụng; upload `.docx/.xlsx` trực tiếp vẫn hoạt động.
- Canvas là absolute-position; các thay đổi layout được lưu qua `PUT /versions/{id}` khi phiên bản chưa phát hành.
- Mobile chỉ đọc theo thiết kế, không mở canvas/editor.
