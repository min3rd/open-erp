# [REV-S12-001] Nghiệm thu & Đóng Sprint 12 — Plugin Office WebApp

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | REV-S12-001 / Sprint review & DoD / Sprint 12 |
| Trạng thái / phiên bản / ngày | **ĐÃ ĐÓNG (CLOSED)** — 0 `Critical`/`High` mở; F1 Resolved; F2/F3 Medium accepted backlog; PowerPoint ngoài phạm vi / 2.0 / 2026-12-05 |
| Owner / reviewer | PM Agent / Chủ dự án (Product Owner) + QA/QC |
| Phạm vi đóng | Word, Excel, PDF, Shell, Mobile, ERP Storage, mở tệp toàn hệ thống trong tab mới; **PowerPoint ngoài phạm vi** theo yêu cầu chủ dự án 2026-12-03 |
| Baseline | Commit `1db1609b` ngày 2026-12-05 (PDF shell + IndexedDB draft), Office bundle rebuild PASS; Web/Mobile build PASS; Mobile lazy `office-viewer-page` giữ chunk riêng |
| Bằng chứng | [TR-S12-017 — báo cáo QA tổng hợp duy nhất](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md) (thay thế TR-S12-SLICE/002…016), `task-477-pdf-qa.json`, `office-open-in-new-tab.json`, `office-large-file-bench.json`, `plugin-office-integration-report.json`, `task-475-functions-summary.json`, `word-command-audit.json` |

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
| **PowerPoint** | **Tạm dừng 2026-12-03**, `TASK-476` giữ `Open` trong backlog, ngoài phạm vi đóng Sprint 12; QA/tài liệu PPT chuyển `TASK-548` |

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
| Smoke core | **ĐẠT** | **679/679** |
| Backend PostgreSQL + MinIO thật | **ĐẠT** | `office:server:test` 20/20, 0 skip (2026-11-29) |
| i18n 0 missing | **ĐẠT** | `qa-i18n-keys`, `i18n:check:strict` |
| User Guide có ảnh | **ĐẠT** | [UG-S12-001](../../../06_user_guides/sprint_12_office_webapp_user_guide.md) |
| Deployment Guide | **ĐẠT** | [DEP-S12-001](../../../07_deployment_guides/office_webapp_deployment_guide.md) |
| Developer Guide | **ĐẠT** | [DEV-S12-001](../../../08_developer_guides/office_webapp_developer_guide.md) |
| 0 `console.error` luồng chính | **ĐẠT** | PDF 0; Word/Excel đã ký 0 |

---

## 3. Đối chiếu phạm vi `CONF-S12-001` 1.2

| Nhóm | Trạng thái | Bằng chứng |
| :--- | :--- | :--- |
| Shell & Plugin install | ĐẠT | TR-S12-005/011 |
| Word đầy đủ client (trừ dịch vụ Microsoft) | ĐẠT | TR-S12-005 |
| Excel đầy đủ catalogue hàm + CF/DV/Pivot/Chart | ĐẠT | TR-S12-011 |
| PDF render/search/annotation/rotate/thumbnail/mobile | ĐẠT | TR-S12-012 |
| ERP Storage, version, ACL share, tenant isolation | ĐẠT | `office:server:test` 20/20 PostgreSQL + MinIO |
| Mobile read-only 4 định dạng | ĐẠT (PDF mới; Word/Excel trước đó) | TR-S12-005/012 |
| i18n 13 locale, zero emoji, shared UI | ĐẠT | QA i18n scripts |
| PowerPoint | **NGOÀI PHẠM VI ĐÓNG** | Tạm dừng 2026-12-03; `TASK-476`, `TASK-548` backlog |

---

## 4. Tồn đọng chuyển tiếp

| Item | Nội dung | Trạng thái | Ghi chú |
| :--- | :--- | :--- | :--- |
| `TASK-476` | PowerPoint stage/SVG overlay/slideshow | `Open` — backlog | Ngoài phạm vi đóng Sprint 12; FR/AC giữ nguyên |
| `TASK-548` | QA dual-mode, ảnh, User Guide PowerPoint | `Open` — backlog | Tách từ phần PPT của `TASK-478` |
| Residual Word trang 510–520 | Sai lệch layout nhỏ | Chấp nhận | Đã ghi trong TR-S12-017 |
| Shading gradient PDF | `sh` chưa render | Chấp nhận | Ngoài phạm vi “text run cơ bản + ảnh” của TASK-477 |
| `F1` | Draft IndexedDB + drawer khôi phục/xóa nháp (AC-08) | ✅ `Resolved` 2026-12-05 | `OfficeDraftService` binary + autosave + `?drawer=drafts`; `qa:pdf` assert draft/drawer/delete PASS |
| `F2` | Share UI chưa có role picker + E2E 2 tài khoản | `Accepted backlog` — Medium | Chủ dự án chốt đóng Sprint 2026-12-05; release note ghi AC-10 chưa đạt đủ |
| `F3` | AC-14 chưa có `part-coverage.json` | `Accepted backlog` — Medium | Chủ dự án chốt đóng Sprint 2026-12-05; giữ best effort |
| `BUG-279` | `?dark=1` standalone bị host theme ghi đè khi F5 | ✅ `Resolved` | Parity gate exit 0; `dark/shellDark=true` |
| `BUG-280` | Context menu Excel góc phải-dưới tràn viewport | ✅ `Resolved` | Clamp theo rect thật; 17 mục; shell gate PASS |

Không còn bug `Critical`/`High`/`Medium` mở trong item list; F2/F3 Medium là gap AC được chấp nhận backlog, `BUG-279`/`BUG-280` Resolved.

### 4.1. Release note deviations (bắt buộc công bố)

- **AC-08:** ĐẠT — nháp IndexedDB lưu binary, autosave 700ms/3s, drawer `?drawer=drafts` khôi phục/xóa.
- **AC-10:** PARTIAL — backend USER/ROLE/ACL PASS; UI mới hỗ trợ chia sẻ theo USER, chưa có role picker/E2E 2 tài khoản. Không quảng cáo “đạt đủ AC-10”.
- **AC-14:** NOT PROVEN — chưa có `part-coverage.json`; chỉ cam kết round-trip theo fixture đã kiểm chứng. Không quảng cáo “không mất part 100%”.
- **PowerPoint:** ngoài phạm vi đóng; `TASK-476`/`TASK-548` giữ backlog.

---

## 5. Quyết định

1. **PM DoD: PASS** cho phạm vi Word/Excel/PDF/Shell/Mobile/ERP Storage sau khi `BUG-276` được sửa và retest; QA retest 2026-12-04 xác nhận 0 `Critical`/`High`.
2. **PDF gate: ACCEPTED** ngày 2026-12-03; giữ hiệu lực sau retest 2026-12-04.
3. **Sprint 12: ĐÃ ĐÓNG (CLOSED) ngày 2026-12-05** theo chỉ đạo Chủ dự án; F1 Resolved, F2/F3 Medium accepted backlog, baseline `1db1609b` sạch; PowerPoint vẫn ngoài phạm vi theo chỉ đạo 2026-12-03.
4. Chữ ký nghiệm thu khách hàng (Customer acceptance) vẫn là bước riêng; tài liệu này không thay thế chữ ký khách hàng. Release note phải nêu F2/F3 Medium backlog và AC-10/AC-14 chưa đạt đủ.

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
