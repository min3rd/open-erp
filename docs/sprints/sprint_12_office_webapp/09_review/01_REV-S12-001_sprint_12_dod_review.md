# [REV-S12-001] Nghiệm thu & Đóng Sprint 12 — Plugin Office WebApp

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | REV-S12-001 / Sprint review & DoD / Sprint 12 |
| Trạng thái / phiên bản / ngày | **SẴN SÀNG ĐÓNG** — `BUG-276` đã Resolved / 1.3 / 2026-12-03 |
| Owner / reviewer | PM Agent / Chủ dự án (Product Owner) + QA/QC |
| Phạm vi đóng | Word, Excel, PDF, Shell, Mobile, ERP Storage, mở tệp toàn hệ thống trong tab mới; **PowerPoint ngoài phạm vi** theo yêu cầu chủ dự án 2026-12-03 |
| Baseline | Branch `fix/office-excel-sort-filter`, working tree 2026-12-03; Web bundle 3.09 MB; Mobile lazy `office-viewer-page` 422.72 kB |
| Bằng chứng | [TR-S12-005](../08_testing/05_TR-S12-005_word_qa_gate_signoff.md) (Word), [TR-S12-011](../08_testing/11_TR-S12-011_excel_defect_fix_signoff.md) (Excel), [TR-S12-012](../08_testing/12_TR-S12-012_pdf_viewer_qa_signoff.md) (PDF), [TR-S12-013](../08_testing/13_TR-S12-013_system_wide_open_in_office_qa.md) (open-in-new-tab), [TR-S12-014](../08_testing/14_TR-S12-014_full_sprint_12_regression_qa.md) (full regression), [TR-S12-015](../08_testing/15_TR-S12-015_large_file_performance.md) (large-file performance), `task-477-pdf-qa.json`, `office-open-in-new-tab.json`, `office-large-file-bench.json` |

---

## 1. Tóm tắt điều hành

Sprint 12 bàn giao plugin `office-webapp` cho phép mở, xem và chỉnh sửa tệp Office ngay trên trình duyệt, không upload nội dung khi xử lý cục bộ, lưu trữ phiên bản theo tenant qua ERP Storage.

| Hạng mục | Kết quả |
| :--- | :--- |
| **Word** | 47/47 item `Done` (32 Bug + 15 Task); 546 trang parity, bodyDice 0,9759; QA [TR-S12-005](../08_testing/05_TR-S12-005_word_qa_gate_signoff.md) 2026-11-29 |
| **Excel** | 26/26 item `Resolved`/`Done`; authoring 19/19; 505 hàm/1.010 case; visual 12/12 drift 0,00%; QA [TR-S12-011](../08_testing/11_TR-S12-011_excel_defect_fix_signoff.md) 2026-12-03 |
| **PDF** | 13/13 AC PASS; canvas thuần TS, text layer tiếng Việt, search, annotation, rotate, thumbnail, mobile; QA [TR-S12-012](../08_testing/12_TR-S12-012_pdf_viewer_qa_signoff.md) 2026-12-03 |
| **Open mọi tệp hệ thống** | `FEAT-53`/`TASK-549` ĐẠT: deep-link `docId`/`fileUrl`, File Hub `?drawer=erp`, tab mới, Employee Documents; QA [TR-S12-013](../08_testing/13_TR-S12-013_system_wide_open_in_office_qa.md) |
| **Shell / Mobile / ERP** | Shell 4 định dạng, File menu, Share ACL, i18n 13 locale; Mobile read-only overflow 0, touch ≥ 40px |
| **PowerPoint** | **Tạm dừng 2026-12-03**, `TASK-476` giữ `Open` trong backlog, ngoài phạm vi đóng Sprint 12; QA/tài liệu PPT chuyển `TASK-548` |

---

## 2. Điều kiện DoD

| Điều kiện | Kết quả | Ghi chú |
| :--- | :--- | :--- |
| 0 item `Critical`/`High` tồn đọng | **ĐẠT** | `BUG-276` đã `Resolved`; [TR-S12-014](../08_testing/14_TR-S12-014_full_sprint_12_regression_qa.md) PASS |
| Word QA gate | **ĐẠT** | TR-S12-005 |
| Excel QA gate | **ĐẠT** | TR-S12-011 |
| PDF QA gate | **ĐẠT** | TR-S12-012 |
| Open-in-Office QA | **ĐẠT** | TR-S12-013 |
| Large-file performance | **ĐẠT** | TR-S12-015: PDF 546 trang lazy index, RAM 408→361 MB, text cache 0,3 ms |
| Live plugin integration | **ĐẠT** | TR-S12-016: 8 plugin ACTIVE, 7 UI screen, Employee→Office tab mới, Office Storage gateway |
| Build Web + Mobile | **ĐẠT** | `office:ui:build`, `mobile:build`, `employee-plugin` |
| Smoke core | **ĐẠT** | **659/659** |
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
| Residual Word trang 510–520 | Sai lệch layout nhỏ | Chấp nhận | Đã ghi trong TR-S12-005 |
| Shading gradient PDF | `sh` chưa render | Chấp nhận | Ngoài phạm vi “text run cơ bản + ảnh” của TASK-477 |

Không còn bug `Critical`/`High`/`Medium`/`Low` mở trong phạm vi đóng.

---

## 5. Quyết định

1. **PM DoD: PASS** cho phạm vi Word/Excel/PDF/Shell/Mobile/ERP Storage sau khi `BUG-276` được sửa và retest.
2. **PDF gate: ACCEPTED** ngày 2026-12-03 (TR-S12-012).
3. **Sprint 12: SẴN SÀNG ĐÓNG**; PowerPoint vẫn ngoài phạm vi theo chỉ đạo chủ dự án 2026-12-03.
4. Chữ ký nghiệm thu khách hàng (Customer acceptance) vẫn là bước riêng; tài liệu này không thay thế chữ ký khách hàng.

---

## 6. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-03 | Lập REV-S12-001 sau khi PDF đạt gate; kết luận READY TO CLOSE, PowerPoint ngoài phạm vi | PM Agent; TR-S12-012 |
| 1.1 | 2026-12-03 | Bổ sung `FEAT-53`/`TASK-549` mở mọi tệp bằng tab mới; smoke 659/659; giữ kết luận READY TO CLOSE | PM Agent; TR-S12-013 |
| 1.2 | 2026-12-03 | QA retest toàn Sprint (`TR-S12-014`) phát hiện `BUG-276` High (Excel Single/Review hit-target); chuyển trạng thái sang **TẠM HOÃN ĐÓNG** | QA Agent; TR-S12-014 |
| 1.3 | 2026-12-03 | `BUG-276` Resolved (CSS compact label); rerun sweep 0 finding, layout/visual PASS; trở lại **SẴN SÀNG ĐÓNG** | Developer/QA |
