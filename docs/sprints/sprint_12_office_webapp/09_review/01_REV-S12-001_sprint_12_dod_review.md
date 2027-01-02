# [REV-S12-001] Nghiệm thu & Đóng Sprint 12 — Plugin Office WebApp

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | REV-S12-001 / Sprint review & DoD / Sprint 12 |
| Trạng thái / phiên bản / ngày | **PM DoD PASS — Ready for Owner Acceptance (Reopened Sprint 12 Complete + 5-Surface M365 Parity & Popover Positioning)** — 0 `Critical`/`High`; Start Screen, Word, Excel, PowerPoint Light/Dark Mode, PDF Desktop/Mobile, Popover Positioning Gate 6/6, F1/F2/F3 & PDF shading đều hoàn tất; `open-office-webapp@1.1.1` PR `#1` & `open-erp` PR `#231` / 3.2 / 2027-01-02 |
| Owner / reviewer | PM Agent / QA/QC + Chờ Owner formal acceptance |
| Phạm vi đóng | Start Screen, Word, Excel, PDF, **PowerPoint M365 Fluent 2 (Light & Dark Mode)**, Unified Compact File Dropdown, Popover Positioning Gate 6/6, Shell, Mobile, ERP Storage, mở tệp toàn hệ thống trong tab mới, và thư viện độc lập [`open-office-webapp@1.1.1`](https://github.com/min3rd/open-office-webapp.git) |
| Baseline | `open-erp` nhánh PR `feat/sprint-12-office-webapp-ppt-darkmode` (PR `#231`, base `origin/develop`) · standalone `open-office-webapp` nhánh PR `fix/ppt-darkmode-and-ui-polish` (PR `#1`, base `main`, `v1.1.1`) · Office bundle & Mobile build PASS |
| Bằng chứng | [TR-S12-017 3.2 — báo cáo QA tổng hợp duy nhất](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md), `task-476-ppt-qa.json`, `task-476-geometry.json`, `task-476-dark-*.png`, `s12-*.png`, `part-coverage.json` (`100/100`), `task-477-pdf-qa.json`, `office-open-in-new-tab.json`, `office-large-file-bench.json`, `plugin-office-integration-report.json` |

---

## 1. Tóm tắt điều hành

Sprint 12 bàn giao plugin `office-webapp` cho phép mở, xem và chỉnh sửa tệp Office ngay trên trình duyệt, không upload nội dung khi xử lý cục bộ, lưu trữ phiên bản theo tenant qua ERP Storage.

| Hạng mục | Kết quả |
| :--- | :--- |
| **Word** | 47/47 item `Done` (32 Bug + 15 Task); 546 trang parity, bodyDice 0,9759; QA [TR-S12-005](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md) 2026-11-29 |
| **Excel** | 26/26 item `Resolved`/`Done`; authoring 19/19; 505 hàm đăng ký, **155 case kỳ vọng độc lập PASS + 649 scalar/635 đánh giá + 38 array khớp Excel 16.0 COM, 0 lệch (486/505 hàm)**, 746 probe tên hàm `UNVERIFIED`; visual 12/12 drift 0,00%; QA [TR-S12-017](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md) 2026-12-04 |
| **PDF** | 13/13 AC PASS; shell M365 48/31/45/25, toolbar icon, thumbnail rail, status zoom/fit/rotate; canvas thuần TS, text layer tiếng Việt, search, annotation, rotate, thumbnail, mobile; `qa:pdf` 2026-12-05 PASS |
| **Open mọi tệp hệ thống** | `FEAT-53`/`TASK-549` ĐẠT: deep-link `docId`/`fileUrl`, File Hub `?drawer=erp`, tab mới, Employee Documents; QA [TR-S12-013](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md) |
| **Shell / Mobile / ERP** | Shell 4 định dạng, File menu, Share ACL, i18n 13 locale; Mobile read-only overflow 0, touch ≥ 40px; IndexedDB draft + drawer `?drawer=drafts` |
| **PowerPoint** | **`Done (QA)` 2027-01-02** — M365 Fluent 2 Titlebar `P` + 10-tab Ribbon (0px overflow) + Tabstrip-Right pills (`#office-ppt-tab-share` cam đỏ) + Status Bar + Thumb toggle + `18×18` SVG rotate handle + **full Dark & Light Mode**, Compact File Dropdown, Undo/Redo, định dạng shape, Viewing Mode lock, `BroadcastChannel` Presenter View, Morph/animation, single slideshow overlay, URL state, `qa-ppt-full.mjs` PASS (`0` console error, `0` overflow, `seOffsetDx/Dy = 0`, 16 ảnh nghiệm thu) |
| **Popover & 5 bề mặt** | **`Done (QA)` 2027-01-02** — Start Screen Dark + 4-app/PDF icons + copy `.xml`, Excel Dark Name Box/Formula Bar, PDF Dark toggle + Mobile PDF full-height (`100dvh - 96px`), Unified Compact File Dropdown cả 4 app, Popover Positioning Gate **6/6** (`wordGoTo`, `wordMode`, `wordShare`, `embedFile` `240/48px`, `transformedMode`, `xlZoom`) |
| **Thư viện độc lập** | [`open-office-webapp@1.1.1`](https://github.com/min3rd/open-office-webapp.git) (PR `#1`) — `0` `@shared` import, `1860/1860` i18n, `typecheck`, `13` artifact `dist/`, `724/724` smoke, `100/100` part coverage, `test:entry`, `pack:test` (`1.2 MB`, `280` file) |

---

## 2. Điều kiện DoD

| Điều kiện | Kết quả | Ghi chú |
| :--- | :--- | :--- |
| 0 item `Critical`/`High` tồn đọng | **ĐẠT** | [TR-S12-017](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md) — F1 High Resolved 2026-12-05 (IndexedDB draft + drawer); F2/F3 Medium accepted backlog |
| Word QA gate | **ĐẠT có điều kiện** | TR-S12-017: formats/table/merge/views/panels/authoring/visual PASS; `BUG-279` Medium (dark URL) |
| Excel QA gate | **ĐẠT có điều kiện** | TR-S12-017: 19 authoring + 135 classic + 102 single + persist/visual/parity PASS; `BUG-280` Medium (context menu) |
| PDF QA gate | **ĐẠT** | TR-S12-017: 20 nhóm PASS, 0 console |
| Open-in-Office QA | **ĐẠT** | TR-S12-017: `fileUrl`, File Hub in-place, `docId` deep link |
| Large-file performance | **ĐẠT** | TR-S12-017: PDF 546 trang open 1.228 ms, text cache 0,3 ms, RAM sau 370 MB |
| Live plugin integration | **ĐẠT** | TR-S12-017: 8 plugin ACTIVE, 7 UI screen, Employee→Office, theme, File Hub, 0 console |
| Build Web + Mobile | **ĐẠT** | `office:ui:build`, `mobile:build`, `employee-plugin` |
| PowerPoint QA gate | **ĐẠT** | [TR-S12-017](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md) 3.0 §14: `qa-ppt-full.mjs` PASS, 6 ảnh mới, `seOffsetDx/Dy = 0`, `overflow = 0`, `0` console error, `0` upload |
| `part-coverage.json` (AC-14) | **ĐẠT** | `100/100` part bảo toàn (`100%`) trên `11` fixture (`7 docx`, `2 xlsx`, `2 pptx`) |
| Share Role UI (AC-10) | **ĐẠT UI/Contract** | `#office-share-select-subject-type` (`USER`/`ROLE`) cả plugin lẫn standalone |
| Standalone `open-office-webapp` | **ĐẠT** | `v1.1.1`, nhánh PR `fix/ppt-darkmode-and-ui-polish`, 7/7 gate PASS |
| Smoke core | **ĐẠT** | **724/724** (cả `open-erp` và `open-office-webapp`) |
| Backend PostgreSQL + MinIO thật | **ĐẠT (bằng chứng 2026-11-29)** | `office:server:test` 20/20, 0 skip (Docker không bật lại trong lượt 2027-01-02) |
| i18n 0 missing | **ĐẠT (`office.*`)** | `qa-i18n-keys`: **1602/1602, 0 missing** (`strayCount: 0` trên 43 file JSON) ở 13 locale Web/Mobile + standalone `vi/en`. Ghi chú trung thực: `i18n:check:strict` fail do 86 khóa có sẵn ngoài `office.*` (`plugin.db.read.failure.*`, `MODULE_HOST_*`) |
| User Guide có ảnh | **ĐẠT** | [UG-S12-001](../../../06_user_guides/sprint_12_office_webapp_user_guide.md) |
| Deployment Guide | **ĐẠT** | [DEP-S12-001](../../../07_deployment_guides/office_webapp_deployment_guide.md) |
| Developer Guide | **ĐẠT** | [DEV-S12-001](../../../08_developer_guides/office_webapp_developer_guide.md) |
| 0 `console.error` luồng chính | **ĐẠT** | PDF 0; Word/Excel đã ký 0 |

---

## 3. Đối chiếu phạm vi `CONF-S12-001` 1.4

| Nhóm | Trạng thái | Bằng chứng |
| :--- | :--- | :--- |
| Shell & Plugin install | ĐẠT | TR-S12-005/011 |
| Word đầy đủ client (trừ dịch vụ Microsoft) | ĐẠT | TR-S12-005, TR-S12-017 3.0 §14 |
| Excel đầy đủ catalogue hàm + CF/DV/Pivot/Chart | ĐẠT | TR-S12-011, TR-S12-017 3.0 §14 (`FORECAST.ETS*`, `TBILLEQ`) |
| PDF render/search/annotation/rotate/thumbnail/mobile + `sh` shading | ĐẠT | TR-S12-012, TR-S12-017 3.0 §14 (`qa:pdf` PASS) |
| PowerPoint đầy đủ client (`.pptx` authoring/effects/Morph/export, `.ppt` read-only, chặn macro) | ĐẠT | `TASK-476`, `TASK-548`, `FEAT-50`, TR-S12-017 3.0 §14 (`qa-ppt-full.mjs` PASS) |
| ERP Storage, version, ACL share, tenant isolation | ĐẠT | `office:server:test` 20/20 PostgreSQL + MinIO + F2 Share Role UI |
| Bảo toàn part OOXML (AC-14) | ĐẠT | `evidence/part-coverage.json` (`100/100` part trên 11 fixture) |
| Mobile read-only 4 định dạng | ĐẠT | Word/Excel/PDF/PPT (`overflow = 0`) |
| i18n 13 locale (`office.*`), zero emoji, shared UI | ĐẠT | `qa-i18n-keys` `1602/1602`, `0` missing, `strayCount: 0` |
| Thư viện độc lập `open-office-webapp@1.1.1` | ĐẠT | PR `#1` nhánh `fix/ppt-darkmode-and-ui-polish` trên `https://github.com/min3rd/open-office-webapp.git` |

---

## 4. Tồn đọng chuyển tiếp

| Item | Nội dung | Trạng thái | Ghi chú |
| :--- | :--- | :--- | :--- |
| `TASK-476` | PowerPoint stage/SVG overlay/slideshow | ✅ `Done (QA)` `2027-01-02` | Hoàn tất toàn bộ 26 AC trong [TR-S12-017](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md) 3.0 §14 |
| `TASK-548` | QA dual-mode, ảnh, User Guide PowerPoint | ✅ `Done (QA)` `2027-01-02` | 6 ảnh mới + `UG-S12-001` 2.0 + `DEP-S12-001` 1.1 + `DEV-S12-001` 1.2 |
| Residual Word trang 510–520 | Sai lệch layout nhỏ | Chấp nhận | Đã ghi trong TR-S12-017 |
| Shading gradient PDF | `sh` Type 2 axial & Type 3 radial | ✅ `Resolved` `2027-01-02` | Đã cài đặt trong `pdf-render.ts`, `qa:pdf` PASS |
| `F1` | Draft IndexedDB + drawer khôi phục/xóa nháp (AC-08) | ✅ `Resolved` 2026-12-05 | `OfficeDraftService` binary + autosave + `?drawer=drafts`; `qa:pdf` assert draft/drawer/delete PASS |
| `F2` | Share UI `USER`/`ROLE` picker (AC-10) | ✅ `Resolved` `2027-01-02` | `#office-share-select-subject-type` (`USER`/`ROLE`) cả plugin lẫn standalone; lưu ý chưa chạy lại E2E 2 tài khoản backend do Docker không bật lượt này |
| `F3` | AC-14 `part-coverage.json` | ✅ `Resolved` `2027-01-02` | `verify-part-coverage.mjs` PASS `100/100` part trên `11` fixture |
| `BUG-279` | `?dark=1` standalone bị host theme ghi đè khi F5 | ✅ `Resolved` | Parity gate exit 0; `dark/shellDark=true` |
| `BUG-280` | Context menu Excel góc phải-dưới tràn viewport | ✅ `Resolved` | Clamp theo rect thật; 17 mục; shell gate PASS |

Không còn bug `Critical`/`High`/`Medium` mở trong phạm vi `office-webapp`.

### 4.1. Release notes & lưu ý trung thực

- **AC-08 / AC-10 / AC-12 / AC-14:** Đã hoàn tất phía code/client/UI; riêng E2E 2 tài khoản backend của Share (`AC-10`) và mở `.pptx` bằng Microsoft PowerPoint/LibreOffice desktop binary ngoài chưa chạy lại trong lượt `2027-01-02` (đã xác nhận bằng XML/package round-trip + `part-coverage.json` `100/100`).
- **Pre-existing ngoài phạm vi:** `npm run i18n:check:strict` trong `open-erp` báo thiếu 86 khóa không thuộc `office.*` (`plugin.db.read.failure.*`, `MODULE_HOST_*`); `qa-i18n-keys.mjs` cho riêng Office đạt `1602/1602` (`0` thiếu, `strayCount: 0`).
- **Standalone library:** `open-office-webapp@1.1.1` cập nhật trên PR `#1` (`fix/ppt-darkmode-and-ui-polish` → `main`).

---

## 5. Quyết định

1. **PM DoD: PASS** cho đầy đủ phạm vi Start Screen / Word / Excel / PDF / **PowerPoint** / Compact File Dropdown / Popover Positioning Gate 6/6 / Shell / Mobile / ERP Storage / F1/F2/F3 và thư viện độc lập `open-office-webapp@1.1.1` (PR `#1`) ngày `2027-01-02`.
2. **Trạng thái nghiệm thu:** **Ready for Owner Acceptance (Reopened Sprint 12 Complete)**. Chữ ký nghiệm thu chính thức của Chủ dự án (Owner acceptance) vẫn là bước tách biệt — tài liệu PM DoD này không tự thay thế chữ ký Owner.
3. Theo yêu cầu trực tiếp của người dùng (`"xong thì tạo PR đi nhé"`), commit & push được thực hiện trên 2 nhánh PR `min3rd/open-office-webapp#1` (`fix/ppt-darkmode-and-ui-polish`) và `min3rd/open-erp#231` (`feat/sprint-12-office-webapp-ppt-darkmode`), không push trực tiếp lên `main`/`develop`.

---

## 6. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-03 | Lập REV-S12-001 sau khi PDF đạt gate; kết luận READY TO CLOSE, PowerPoint ngoài phạm vi | PM Agent; TR-S12-012 |
| 1.1 | 2026-12-03 | Bổ sung `FEAT-53`/`TASK-549` mở mọi tệp bằng tab mới; smoke 659/659; giữ kết luận READY TO CLOSE | PM Agent; TR-S12-013 |
| 1.2 | 2026-12-03 | QA retest toàn Sprint (`TR-S12-014`) phát hiện `BUG-276` High (Excel Single/Review hit-target); chuyển trạng thái sang **TẠM HOÃN ĐÓNG** | QA Agent; TR-S12-014 |
| 1.3 | 2026-12-03 | `BUG-276` Resolved (CSS compact label); rerun sweep 0 finding, layout/visual PASS; trở lại **SẴN SÀNG ĐÓNG** | Developer/QA |
| 1.4 | 2026-12-04 | QA retest toàn Sprint 12 ([TR-S12-017](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md)): Word/Excel/PDF/Open/Integration PASS, 0 `Critical`/`High`; mở `BUG-279`, `BUG-280` Medium; giữ **SẴN SÀNG ĐÓNG** | QA/QC Agent |
| 1.5 | 2026-12-04 | `BUG-279`/`BUG-280` Resolved & retest; Word parity/authoring/sub-range exit 0; Excel shell/ribbon 0 finding; function matrix minh bạch 155 case có kỳ vọng độc lập; giữ **SẴN SÀNG ĐÓNG** | Developer + QA/QC |
| 1.6 | 2026-12-04 | Sửa tiếp `BUG-281`..`BUG-285`: formula engine (ISBLANK/WEEKDAY/ROUND/ROUNDUP/ROUNDDOWN/MOD/EDATE/TEXT/NUMBERVALUE/YEARFRAC/PRODUCT/AND/OR/XOR), table gallery 60/60, native spellcheck, Shift+Click ô bảng, phím tắt Excel; smoke **671/671**; giữ **SẴN SÀNG ĐÓNG** | Developer + QA/QC |
| 2.0 | 2026-12-05 | **ĐÓNG SPRINT 12**: PDF shell M365 + IndexedDB draft/drawer (F1 Resolved), smoke 679/679, `qa:pdf` PASS, baseline `1db1609b`; F2/F3 Medium accepted backlog; Customer acceptance tách riêng | PM Agent; TR-S12-017 2.1 |
| 3.0 | 2027-01-02 | **Mở lại & hoàn tất Sprint 12 (PM DoD PASS — Ready for Owner Acceptance)**: hoàn tất PowerPoint (`TASK-476`, `TASK-548`, `FEAT-50`), đóng F2 (`AC-10` Share Role UI), F3 (`AC-14` `part-coverage.json` `100/100`), PDF `sh` shading, Excel `FORECAST.ETS*`/`TBILLEQ`, Word comment lifecycle, smoke `720/720`, xuất bản `open-office-webapp@1.1.0` (`074292a`) lên GitHub; giữ PM DoD tách biệt Owner acceptance | PM Agent; TR-S12-017 3.0 |
| 3.1 | 2027-01-02 | Hoàn thiện giao diện PowerPoint M365 Fluent 2 & Dark Mode đầy đủ, smoke `724/724`, `open-office-webapp@1.1.1` PR `#1`, `open-erp` PR `#231` | PM Agent; TR-S12-017 3.1 |
| 3.2 | 2027-01-02 | Đồng bộ M365 5 bề mặt (Start Screen, Word, Excel Dark, PPT, PDF Dark & Mobile `100dvh - 96px`), Unified Compact File Dropdown, làm sạch 43 file i18n JSON (`1602/1602`, `strayCount: 0`), Popover Positioning Gate **6/6** (đo `originRect` tại `(0px, 0px)`), cập nhật PR `#1` & PR `#231` | PM Agent; TR-S12-017 3.2 |
