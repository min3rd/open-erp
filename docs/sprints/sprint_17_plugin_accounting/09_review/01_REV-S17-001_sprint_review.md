# Biên Bản Đánh Giá & Đóng Sprint 17 (`accounting`, Module #13 In-Process)

| Thuộc tính | Giá trị |
| :--- | :--- |
| ID | `REV-S17-001` |
| Sprint | Sprint 17 — `sprint_17_plugin_accounting` (`FEAT-90`, `TASK-837..843`) |
| Trạng thái | **CLOSED** (`PR #241 Open — Pending Owner merge`) |
| Phiên bản | `2.0` (bổ sung liên kết 11 module, Office WebApp direct preview, nâng cấp UI nghiệp vụ & QA v2) |
| Ngày | `2027-01-02` |
| Nhánh / Baseline | `feat/sprint-17-accounting` (tách từ `origin/develop` `5c3f2cf8`, PR `#241`) |
| Người đánh giá | `sdlc-pm` + Independent Code & QA Reviewer ([`REV-S17-002 v2.0`](./02_REV-S17-002_independent_review.md)) |
| Căn cứ | [TR-S17-001](../08_testing/01_TR-S17-001_accounting_acceptance.md) (`v2.0` PASS) · [REV-S17-002](./02_REV-S17-002_independent_review.md) (`v2.0` PASS) |

---

## 1. Kiểm Soát Sprint DoD Gate

| Tiêu chí DoD | Kết quả | Bằng chứng |
| :--- | :---: | :--- |
| `0` item `Critical` / `High` còn mở | **PASS** | `REV-S17-002 v2.0`: `Critical: 0`, `High: 0` (toàn bộ phát hiện R1 & R2 đã khắc phục & kiểm chứng); `FEAT-90`, `TASK-837..843` -> **Done** |
| Liên kết thực tế 11 module & Xem trực tiếp Office WebApp | **PASS** | `office-webapp` (PDF/DOCX/XLSX + CSV qua `@shared/office`), `document-template` (10 `ACC_TPL_*` auto-seed + history), `workflow` (10 `accounting.*` + `openInstance`), `form`, `crm`, `purchasing`, `inventory`, `employee`, `org-structure`, `catalog`, `in-app-notification` |
| Backend PG16 + Redis 7 thật (cấm H2) | **PASS** | `AccountingIntegrationTest` **4/4 PASS** (`104.7s`, `openerp_test_s17` + Redis `/10`), gồm `V12.20.0`, RLS, `SECURITY DEFINER`, append-only trigger, concurrency `SELECT FOR UPDATE` |
| Ranh giới kiến trúc & Registry | **PASS** | `ModuleBoundaryArchitectureTest` **6/6 PASS** (`2.918s`, 7 JAX-RS resources accounting), `ModuleRegistryTest` **6/6 PASS** (`0.061s`, 13 modules, 240 entities, 256 quyền) |
| Live API QA v2 | **PASS** | `evidence/qa-2027-01-02-r2/results-api.json`: **28/28 PASS, 0 FAIL** (`served==container` `eb83e14e6a175500`, `13/13` locale HTTP 200, `tpl=10 wf=10`, 11 module links, PDF/DOCX/XLSX magic bytes, 5 CSV exports) |
| Dual-Mode Browser QA v2 (cấm `.spec.ts`) | **PASS** | `evidence/qa-2027-01-02-r2/results-browser.json`: **15/15 PASS, 0 FAIL, `0` console/page/bad-API errors**, Download HTTP `200`, PDF trực tiếp không watermark `"NONE"`, CSV Univer grid với dữ liệu thật, Mobile `390×844` `overflow=0`, **12 ảnh r2** nhúng trong `TR-S17-001` |
| 13/13 ngôn ngữ bản ngữ & Zero-Emoji | **PASS** | `audit_acc_fe.mjs`: **`348` keys/locale**, `spec=0`, `emoji=0`, `usedIcons=38`, `badIcons=[]`, `i18nErr=0`, `hostErr=0` |
| Bộ 3 tài liệu & Entity Registry | **PASS** | [User Guide](../../../06_user_guides/sprint_17_accounting_user_guide.md) · [Deployment Guide](../../../07_deployment_guides/accounting_deployment_guide.md) · [Developer Guide](../../../08_developer_guides/accounting_developer_guide.md) · [Entity Registry](../../../system/entity_registry/README.md) (+50 `acc_*`) |
| `check-docs.mjs` | **PASS** | Exit `0` |
| GitHub Issues (`#233`–`#240`) & PR `#241` | **PASS** | Đã đóng `#233`–`#240`; cập nhật PR `#241` nhắm `develop` (**không tự động merge**) |

## 2. Ghi Nhận Follow-Up Backlog (`Medium: 3`, `Low: 5` — Không Chặn)
Xem chi tiết tại [`REV-S17-002 v2.0` §3](./02_REV-S17-002_independent_review.md#3-backlog-follow-up-kh%C3%B4ng-ch%E1%BA%B7n-release--0-critical--0-high): mở rộng phân trang lookup phụ, dọn 4 catch `ignored` trong `bootstrapDefaults`/`seedDemoData`, bổ sung seed CRM/Purchasing trong bộ regression kế tiếp, tách action `POST` cho xuất `bank.csv`, i18n vài nhãn HTML nhỏ, và dọn `triggerDownload()` thừa.

## 3. Quyết Định
**Chấp thuận đóng Sprint 17 (`CLOSED`)** và giữ PR `#241` mở về nhánh `develop` chờ Chủ dự án duyệt & merge.
