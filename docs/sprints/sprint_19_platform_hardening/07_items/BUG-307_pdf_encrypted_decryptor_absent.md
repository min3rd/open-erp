# BUG-307: PDF mã hóa chưa có WASM/server decryptor, chỉ trả lỗi có kiểm soát

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-307` |
| **Sprint** | Sprint 19 — `sprint_19_platform_hardening` |
| **Loại** | G7 / Office PDF encrypted fallback |
| **Mức độ** | `Medium` — QA retest 1.3 PASS; AC-S19-27 Pass; `Resolved (QA retest)` (2026-12-07) |
| **Trạng thái** | `Resolved (QA retest)` — backend **26/26**; browser E2E nhập mật khẩu thật Desktop 1440×900 + Mobile 390×844 **2/2 PASS**; QA đã rerun độc lập và đóng AC-S19-27 (2026-12-07) |
| **Owner** | Developer G7 (`TASK-571`, `TASK-572`) |
| **Phát hiện** | `qa-pdf-worker.mjs` + đọc adapter; `pdf-engine-adapters.ts` |
| **Liên quan** | `FEAT-63`, `TASK-571`, `TASK-572`; AC-S19-27, AC-S19-28 |
| **Bằng chứng** | `evidence/s19-pdf-worker.log`; `pdf-engine-adapters.ts` đầu file ghi rõ "No WASM binary or server renderer is shipped"; QA E2E 1.3 `evidence/s19-tr13-qa-pdf-e2e-20261207-0735.log`, `s19-tr13-qa-pdf-e2e-summary-20261207.json` |

## 1. Hiện tượng

`node plugins/office-webapp/web/scripts/qa-pdf-worker.mjs` PASS cho worker/OffscreenCanvas và fallback main-thread:

- worker `maxLongTaskMs` 181 ms so với main-thread 1029 ms (lần chạy 2026-12-07), 0 `console.error`;
- tệp lớn vượt ngưỡng cấu hình trả lỗi i18n đúng;
- PDF mã hóa trả `OFFICE_PDF_ENCRYPTED_REQUIRES_ENGINE`, password panel ẩn.

Tuy nhiên chưa có decryptor thật. `pdf-engine-adapters.ts` ghi:

```text
No WASM binary or server renderer is shipped in this repository yet. These
classes are explicit integration points...
```

## 2. Kỳ vọng

- AC-S19-27: người dùng nhập mật khẩu, PDF mã hóa được giải mã trong worker hoặc server fallback; sai mật khẩu trả lỗi i18n chuẩn; mật khẩu không lưu/log/telemetry.
- Có test với ít nhất một tệp PDF mã hóa thật trên Desktop và Mobile.

## 3. Thực tế

- Chưa có WASM binary hoặc server renderer/decryptor trong repo.
- Luồng hiện tại chỉ phát hiện `/Encrypt` và trả lỗi có kiểm soát; không mở được nội dung PDF mã hóa dù người dùng có mật khẩu.
- Chưa test mobile 390x844, chưa đo bộ nhớ/thời gian giải mã.

## 4. Cách tái hiện

1. Chạy `node plugins/office-webapp/web/scripts/qa-pdf-worker.mjs`.
2. Quan sát kết quả encrypted: `code: OFFICE_PDF_ENCRYPTED_REQUIRES_ENGINE`, `passwordPanel: false`.
3. Kiểm tra `plugins/office-webapp/web/src/app/core/office/pdf-engine-adapters.ts` và tìm binary WASM/server endpoint: không có.

## 5. Đề xuất xử lý

- Chọn và tích hợp decryptor WASM (ví dụ thư viện có license phù hợp) hoặc server fallback có kiểm quyền tenant.
- Bổ sung fixture PDF mã hóa đúng/sai/thiếu mật khẩu; test dual-mode, 0 console.error, không log mật khẩu.
- Cập nhật tài liệu deployment/developer và TR retest.

## 6. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-07 | QA xác nhận adapter-only, encrypted path chưa giải mã | QA/QC |
| 0.2 | 2026-12-07 | Developer thêm endpoint PDFBox + frontend decrypt fallback; test backend 25/25, office 679/679; chờ QA browser E2E | Developer handoff; PM đối soát |
| 0.3 | 2026-12-07 | QA retest TR-S19-001 1.2: `OfficePdfDecryptResourceTest` 5/5 + oversize 1/1, `office:test` 679/679, frontend fallback harness PASS; browser E2E nhập mật khẩu thật chưa chạy; giữ `Open` Medium, AC-S19-27 Partial | QA/QC; evidence `s19-bug307-backend-20261207-025951.log`, `s19-bug307-office-test-20261207-030740.log`, `s19-bug307-frontend-decrypt-harness-20261207-030856.log` |
| 0.4 | 2026-12-07 | Developer đóng gap browser E2E: fixture AES-128 thật (password `secret`), Playwright Desktop 1440×900 + Mobile 390×844 PASS 2/2; backend 26/26; thêm id ổn định `#office-file-input`; chuyển `In Review`, chờ QA xác nhận AC-S19-27 | Developer handoff; evidence `s19-tr13-pdf-playwright-20261207-051920.log`, `s19-tr13-pdf-results-20261207-051920.json`, assets `s19-g7-pdf-{desktop,mobile}-*.png` |
| 0.5 | 2026-12-07 | QA retest TR-S19-001 1.3: rerun PDF E2E **2/2 PASS** desktop/mobile (wrong 400/correct 200, 0 app console, đúng 1 network log 400 chủ ý, canvas ink 6134/6252); backend 26/26; **Resolved (QA retest)**, AC-S19-27 Pass, TR 1.3 nhúng 6 ảnh | QA/QC; evidence `s19-tr13-qa-pdf-e2e-20261207-0735.log`, `s19-tr13-qa-pdf-e2e-summary-20261207.json` |

## 7. Kết quả close-out 2026-12-07

- Backend `POST /api/v1/office/pdf/decrypt` (multipart `file`, optional `password`, `office:document:read`) dùng Apache PDFBox 3.0.3; trả PDF gốc nếu không mã hóa, PDF đã bỏ security handler nếu đúng mật khẩu; sai/thiếu mật khẩu trả `OFFICE_PDF_INVALID_PASSWORD`/`OFFICE_PDF_PASSWORD_REQUIRED`; giới hạn `OFFICE_PDF_DECRYPT_MAX_BYTES`; không log/lưu mật khẩu.
- Frontend `pdfDecryptUrl` (global/meta) + `createHttpPdfDecryptor`; engine chain chỉ gọi server decrypt sau khi local báo encrypted, retry một lần trên bytes đã giải mã; password panel hiện có dùng i18n.
- Test thật: `OfficePdfDecryptResourceTest` 5/5 + oversize 1/1; `mvn -f plugins/pom.xml -pl office-webapp -am test` 25/25; `office:test` 679/679; PDF worker PASS 87 ms vs 407 ms, 0 console error; office UI build PASS.
- Evidence: `08_testing/evidence/s19-bug307-backend-20261207-025951.log`, `s19-bug307-office-test-20261207-030740.log`, `s19-bug307-pdf-worker-20261207-030753.log`, `s19-bug307-office-web-build-20261207-030236.log`.
- Tại thời điểm QA retest 1.2, browser E2E nhập mật khẩu trên deployment có `pdfDecryptUrl` chưa chạy; trạng thái khi đó `Open` Medium, AC-S19-27 Partial. Sau close-out, Developer đã bổ sung browser E2E thật tại mục 8 (2/2 PASS) và chuyển `In Review`; **QA đã retest 1.3 độc lập** và đóng bug (xem mục 9).

## 8. Browser E2E bổ sung 2026-12-07 (Developer; QA retest 1.3 PASS)

- **Môi trường thật:** Angular production bundle hiện tại của `office-webapp` (served từ `src/main/resources/META-INF/resources`) + Quarkus artifact `plugins/office-webapp/target/quarkus-app/quarkus-run.jar` với endpoint `POST /api/v1/office/pdf/decrypt`; PostgreSQL/Redis thật có sẵn nhưng endpoint decrypt không phụ thuộc DB.
- **Gateway relay:** vì plugin container là internal-only, harness `e2e/scripts/office-pdf-e2e-server.mjs` đóng vai trò Core runtime gateway: overwrite `X-Tenant-Id`/`X-User-Id`/`X-User-Permissions: office:document:read` trước khi forward. Đây **không phải mock decrypt**; endpoint, PDFBox, permission filter và UI là thật. Chưa chạy full Core + deploy plugin qua `PluginRuntimeGatewayService`.
- **Fixture:** `plugins/office-webapp/web/samples/pdf-qa-encrypted.pdf` được thay bằng PDF AES-128 thật (1 trang, user password `secret`, owner password `owner-secret`); test backend mới `committedAes128FixtureIsDecryptedWithTheKnownPassword` PASS.
- **Kết quả Playwright** (`E2E_OFFICE_PDF_URL=http://127.0.0.1:4180 E2E_OFFICE_PDF_AUTOSTART=1`, plugin port 8098, 2 project `desktop-chromium` 1440×900 / `mobile-chromium` 390×844, 2/2 PASS):
  - Mở file qua `#office-file-input`, panel `#office-pdf-password` hiện, title/hint/submit/cancel i18n tiếng Việt, không emoji.
  - Sai mật khẩu: endpoint trả `400` `OFFICE_PDF_INVALID_PASSWORD`; UI hiện `#office-pdf-password-error` “Mật khẩu PDF không đúng. Vui lòng thử lại.”; không render tài liệu.
  - Đúng mật khẩu: endpoint trả `200 application/pdf`; viewer mount `#office-pdf-body`, canvas có 6.134 (desktop) / 6.252 (mobile) pixel mực, text layer chứa “Open-ERP encrypted PDF QA fixture”.
  - `overflow = 0`, `applicationConsoleErrors = 0`, `pageErrors = 0`; riêng browser log 1 network error cho chính response 400 chủ ý (đã assert đây là failed response duy nhất; URL `/api/v1/office/pdf/decrypt`). Không có `console.error` từ ứng dụng.
  - Mobile touch target nút Mở khóa/Hủy ≥ 40 px.
  - Mật khẩu không xuất hiện trong URL/localStorage/sessionStorage; server log không chứa password.
- **Evidence:** `08_testing/evidence/s19-tr13-pdf-playwright-20261207-051920.log`, `s19-tr13-pdf-results-20261207-051920.json`, `s19-tr13-pdf-server-20261207-050003.log`, `s19-tr13-pdf-backend-20261207-045452.log` (26/26), `s19-tr13-pdf-ui-build-20261207-045156.log`, `s19-tr13-pdf-package-20261207-050924.log`, `s19-tr13-pdf-office-test-retry-20261207-051422.log` (679/679; lần đầu fail do `spellMs 2525 > 2000` timing, retry PASS; manifest check PASS ở lần đầu), `s19-tr13-pdf-worker-20261207-051451.log` (encrypted controlled error PASS, 0 console); ảnh `assets/s19-g7-pdf-{desktop,mobile}-{password-panel,invalid-password,unlocked}.png`.
- **Chưa kiểm:** full Core deployment + auth JWT + plugin deploy thật; browser Safari/Firefox; test tệp PDF mã hóa lớn hơn giới hạn. Đây là giới hạn phạm vi, không chặn AC-S19-27.

## 9. QA retest 1.3 — đóng bug (2026-12-07)

- QA chạy lại độc lập `npx playwright test tests/pdf-decrypt.e2e.ts --project=desktop-chromium --project=mobile-chromium --workers=1` với `E2E_OFFICE_PDF_URL=http://127.0.0.1:4180`, `E2E_OFFICE_PDF_AUTOSTART=1`, artifact office Quarkus hiện hành: **2/2 PASS** (40,4 s).
- Desktop 1440×900 + Mobile 390×844: `wrongStatus=400`, `correctStatus=200`, `panelTitle="Tài liệu được bảo vệ"`, `errorText="Mật khẩu PDF không đúng. Vui lòng thử lại."`, `canvasInk=6134/6252`, `overflow=0`, `applicationConsoleErrors=0`, `pageErrors=0`, `expectedNetworkLogs=1` (đúng response 400 chủ ý), không có network failure nào khác.
- Ảnh nghiệm thu 6 ảnh `assets/s19-g7-pdf-{desktop,mobile}-{password-panel,invalid-password,unlocked}.png` timestamp 2026-12-07 07:35, đã nhúng trong TR-S19-001 1.3 mục F-07 (Hình 14–19).
- Evidence: `08_testing/evidence/s19-tr13-qa-pdf-e2e-20261207-0735.log`, `s19-tr13-qa-pdf-e2e-summary-20261207.json`; backend 26/26 và office 679/679 giữ từ close-out.
- **Kết luận:** QA xác nhận AC-S19-27 Pass trong phạm vi relay harness; chuyển `BUG-307` sang `Resolved (QA retest)`, giữ Medium cho lịch sử severity, không còn mở.
