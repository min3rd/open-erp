# [DES-UI-S10-001] Thiết Kế Chi Tiết Từng Màn Hình & Từng Nút Bấm — Module Tiền Lương (`payroll`)

> **Điểm Review 2 của Chủ dự án / Khách hàng:** Tài liệu này là **một trong hai điểm review trọng tâm** (cùng [ANL-S10-001](../../02_analysis/01_ANL-S10-001_payroll_plugin.md) v1.0). SA thiết kế **16 màn hình (`SCR-S10-00`..`SCR-S10-15`)**, từng trường/cột/bộ lọc và **58 hành động/nút bấm (`ACT-S10-001`..`ACT-S10-058`)** ánh xạ **1-1 theo mọi `FL01-S01`..`FL14-S04`** do BA phân tích.

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `DES-UI-S10-001` / Thiết kế UI/UX màn hình & nút bấm (SA — Điểm Review 2) / Sprint 10 (`sprint_10_plugin_payroll`) |
| Trạng thái / phiên bản / cập nhật | Draft / Self-reviewed — Pending Owner Review / `0.1` / `2026-12-28` |
| Owner / reviewer | `sdlc-architect` (PM thực hiện tuần tự) / Self-reviewed; Pending Owner & Independent Review |
| Đầu vào | [ANL-S10-001](../../02_analysis/01_ANL-S10-001_payroll_plugin.md) (v1.0), [CONF-S10-001](../../04_confirmation/01_CONF-S10-001_sprint_10_scope_and_ac.md) (v1.2), [DES-API-S10-001](../api/01_DES-API-S10-001_payroll_api_design.md) (v0.1), [DES-DB-S10-001](../db/01_DES-DB-S10-001_payroll_database_design.md) (v0.1), [SA_UI_DESIGN_TEMPLATE.md](../../../../system/templates/SA_UI_DESIGN_TEMPLATE.md), [ui_ux_standards.md](../../../../../.agents/rules/ui_ux_standards.md) §1–§13 |
| Đọc trước / đọc tiếp | Đọc trước: `ANL-S10-001` (Điểm Review 1) -> `DES-API-S10-001` / Đọc tiếp: [TRACE-S10-001](../01_TRACE-S10-001_requirements_traceability.md) -> `07_items/` |

---

## 1. Bất Biến UI/UX & Kiến Trúc Frontend Bắt Buộc

- **Đóng gói same-origin (`@shared/module-host`):** bundle tĩnh `/modules/payroll/main.js`, `/modules/payroll/styles.css?v=<build-token>`, `/modules/payroll/i18n/{vi,en}.json`; manifest từ `GET /api/v1/modules/ui-manifest` (lọc `ACTIVE` + quyền); gọi trực tiếp `/api/v1/payroll/**` qua `@shared` (`HttpClient`/`ApiService`, cấm `fetch()`).
- **High-Density & Sharp + Anti-Modal + Route-Driven State:** `text-xs`/`text-sm`, `rounded-none`/`rounded-sm`, cấm `rounded-xl`/`rounded-full`; thay modal bằng Nested Routes, Split-View, Stacked Drawers (`?drawer=...`); đồng bộ tab/filter/sort/page/size/columns/drawer/selectedId/stepper lên URL 2 chiều.
- **Chuẩn Sprint 13/14 (`ui_ux_standards.md` §9–§13):**
  - **1 `<h1>`/màn** qua `app-page-header` (không lặp title/subtitle/section-bar/breadcrumb); tối đa 1 `app-info-tooltip` nghiệp vụ.
  - **Copy thuần nghiệp vụ (§10):** 0 từ kỹ thuật (route, permission key, UUID, DB/Redis/SQL/API/JSON/XML/outbox/module key) trong nhãn, placeholder, tooltip, lỗi, thông báo rỗng và toast; parity `vi`/`en` 100%; Zero-Emoji (chỉ dùng `app-icon` SVG).
  - **Alignment (§11–§12):** `app-filter-toolbar` + `app-filter-field` (desktop `32±1px`, mobile `>=40px`, thu gọn `?filters=1` giữ bảng `>=200px`); `app-form-grid`/`app-form-section`/`app-form-field`/`app-input-group`/`app-form-actions` (footer phụ -> chính, không che field cuối, không gán `bg-*`/`border-t` vào `[drawer-footer]`).
  - **Context Continuity (§13):** key `openerp.ctx.v1.payroll.<tenantId>.<userId>`, whitelist an toàn (`runId`, `departmentId`, `periodMonth`, `activeTab`, `columns`, `pageSize`; tối đa `2048 byte`; cấm lưu số tiền lương, thông tin cá nhân, từ khóa tìm kiếm, token); URL-first `replaceUrl`, 1 request scoped.
  - **Data View Table (§7):** `app-table` cố định header/footer chỉ cuộn content, mặc định `100` dòng/trang (`20/50/100/200`), ẩn/hiện & đổi thứ tự cột (`app-table-columns`), `ContextMenuService` chuột phải (fallback mobile Action Sheet `>=40px`).
  - **Stable Element ID (§8):** `payroll-<screen>-<element>[-<key>]` ASCII `kebab-case`; shared component dùng `hostId`/`titleId`/`inputId`/`buttonId`/`panelId` (cấm input tên `id`); cấm ID ngẫu nhiên/trùng.
  - **Static Cache & Kiểm thử:** `index.html`/SPA fallback & `/modules/payroll/**` `no-cache`, root asset hash `immutable`, served == local; kiểm chứng tại `1440x1000`, `1366x768`, `840x700`, `390x844`, `911x433`; tuyệt đối không viết file `.spec.ts`.

---

## 2. Bảng Ánh Xạ 1-1 BA -> SA (`Master BA Operation -> Screen & Button Map`, 58/58)

> Phủ **100% (58/58)** `FL01-S01`..`FL14-S04` trong `ANL-S10-001` v1.0. Thao tác hệ thống tự động (`FL10-S02`, `FL14-S01`, `FL04-S04`, `FL06-S04`) vẫn có điểm neo hiển thị trạng thái/nút điều hướng rõ ràng trên màn hình tương ứng.

| Mã thao tác BA (OP ID) | Tóm tắt thao tác BA | Màn hình / Drawer (`SCR ID`) | Route / Query URL | Mã hành động / Nút (`ACT ID`) | Nhãn nghiệp vụ & Vị trí nút | Stable Element `#id` | API / Event gọi | Desktop / Mobile & AC |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL01-S01` | Thêm thành phần lương, chạy thử công thức AST & lưu | `SCR-S10-01` | `/apps/payroll/components?drawer=component-edit` | `ACT-S10-001` | Thêm thành phần / Lưu (`Header / Drawer`) | `payroll-components-btn-save` | `POST /api/v1/payroll/components/sandbox`, `POST /components` | Desktop · `AC-S01` |
| `FL01-S02` | Tạo/sửa cấu trúc lương & tự tạo phiên bản mới khi đã có phiếu | `SCR-S10-01` | `/apps/payroll/components?tab=structures&drawer=structure-edit` | `ACT-S10-002` | Tạo cấu trúc / Lưu phiên bản (`Tab / Drawer`) | `payroll-components-btn-save-structure` | `POST /api/v1/payroll/structures`, `PUT /structures/{id}` | Desktop · `AC-S02` |
| `FL01-S03` | Gán cấu trúc lương, mức lương & kiểu tính cho nhân viên | `SCR-S10-02` | `/apps/payroll/assignments?drawer=assign` | `ACT-S10-003` | Gán cấu trúc (`Header / Drawer`) | `payroll-assignments-btn-assign` | `POST /api/v1/payroll/assignments` | Desktop · `AC-S03` |
| `FL01-S04` | Tạo/sửa khung lương `PayBand` (`min/mid/max`) | `SCR-S10-02` | `/apps/payroll/assignments?tab=pay-bands&drawer=band-edit` | `ACT-S10-004` | Thêm khung lương (`Tab / Drawer`) | `payroll-assignments-btn-save-band` | `POST /api/v1/payroll/pay-bands`, `PUT /pay-bands/{id}` | Desktop · `AC-A02` |
| `FL01-S05` | Xem/chỉnh 10+ phụ cấp chuẩn & cờ miễn thuế | `SCR-S10-01` | `/apps/payroll/components?tab=allowances&drawer=allowance-edit` | `ACT-S10-005` | Lưu phụ cấp (`Tab / Drawer`) | `payroll-components-btn-save-allowance` | `PUT /api/v1/payroll/components/{id}` | Desktop · `AC-S01` |
| `FL02-S01` | Lập quyết định lương/thưởng & gửi duyệt | `SCR-S10-03` | `/apps/payroll/decisions?drawer=create` | `ACT-S10-006` | Lưu & Gửi duyệt (`Drawer Footer`) | `payroll-decisions-btn-submit` | `POST /api/v1/payroll/decisions` | Desktop · `AC-S04` |
| `FL02-S02` | Phê duyệt / từ chối quyết định lương (`SoD`) | `SCR-S10-03` | `/apps/payroll/decisions?drawer=detail&id=<id>` | `ACT-S10-007` | Phê duyệt / Từ chối (`Drawer Footer`) | `payroll-decisions-btn-decide` | `POST /api/v1/payroll/decisions/{id}/decide` | Desktop · `AC-S04` |
| `FL02-S03` | Áp dụng quyết định lương theo ngày hiệu lực | `SCR-S10-03` | `/apps/payroll/decisions?drawer=detail&id=<id>` | `ACT-S10-008` | Áp dụng (`Drawer Header`) | `payroll-decisions-btn-apply` | `POST /api/v1/payroll/decisions/{id}/apply` | Desktop · `AC-S04` |
| `FL02-S04` | Xuất PDF/DOCX quyết định lương kèm `QR Verify` | `SCR-S10-03` | `/apps/payroll/decisions?drawer=doc-output&id=<id>` | `ACT-S10-009` | Xuất PDF/DOCX (`Drawer Header`) | `payroll-decisions-btn-export-doc` | `POST /api/v1/payroll/documents/decision/{id}/render` | Desktop · `AC-S04` |
| `FL03-S01` | Xem/tạo phiên bản thuế TNCN 7 bậc theo ngày hiệu lực | `SCR-S10-04` | `/apps/payroll/rules?tab=tax&drawer=tax-edit` | `ACT-S10-010` | Tạo phiên bản thuế (`Tab / Drawer`) | `payroll-rules-btn-save-tax` | `POST /api/v1/payroll/tax-configs` | Desktop · `AC-T01` |
| `FL03-S02` | Chỉnh tỷ lệ bảo hiểm, trần đóng & lương tối thiểu vùng | `SCR-S10-04` | `/apps/payroll/rules?tab=insurance&drawer=ins-edit` | `ACT-S10-011` | Lưu cấu hình bảo hiểm (`Tab / Drawer`) | `payroll-rules-btn-save-ins` | `POST /api/v1/payroll/insurance-configs` | Desktop · `AC-T02` |
| `FL03-S03` | Chạy công cụ tính thử `Gross <-> Net` | `SCR-S10-04` | `/apps/payroll/rules?tab=calculator` | `ACT-S10-012` | Tính thử (`Thanh hành động`) | `payroll-rules-btn-preview-calc` | `POST /api/v1/payroll/calculator/preview` | Desktop · `AC-T03`, `AC-T04` |
| `FL03-S04` | Cấu hình hệ số làm thêm giờ & quy tắc thưởng tự động | `SCR-S10-04` | `/apps/payroll/rules?tab=ot-bonus` | `ACT-S10-013` | Lưu hệ số & thưởng (`Tab Footer`) | `payroll-rules-btn-save-ot-bonus` | `PUT /api/v1/payroll/ot-policies`, `POST /bonus-rules` | Desktop · `AC-R07` |
| `FL04-S01` | Khởi tạo kỳ lương mới (`CHI_TIET`/`TONG_HOP`) | `SCR-S10-05` | `/apps/payroll/runs?drawer=create` | `ACT-S10-014` | Khởi tạo kỳ lương (`Drawer Footer`) | `payroll-runs-btn-create` | `POST /api/v1/payroll/runs` | Desktop · `AC-R01` |
| `FL04-S02` | Đồng bộ công đã khóa từ Chấm công (S09) | `SCR-S10-05` | `/apps/payroll/runs?drawer=attendance&id=<id>` | `ACT-S10-015` | Đồng bộ công (`Header / Drawer`) | `payroll-runs-btn-sync-attendance` | `POST /api/v1/payroll/runs/{id}/sync-attendance` | Desktop · `AC-I03` |
| `FL04-S03` | Nhập tay/import đầu vào kỳ lương kèm ghi chú | `SCR-S10-06` | `/apps/payroll/runs/<runId>/inputs?drawer=input-edit` | `ACT-S10-016` | Thêm đầu vào (`Header / Drawer`) | `payroll-inputs-btn-save` | `POST /api/v1/payroll/runs/{id}/inputs` | Desktop · `AC-R03` |
| `FL04-S04` | Xem & đối chiếu dữ liệu từ kênh thưởng `KPI` mở | `SCR-S10-06` | `/apps/payroll/runs/<runId>/inputs?tab=kpi` | `ACT-S10-017` | Làm mới kênh KPI (`Tab Header`) | `payroll-inputs-btn-refresh-kpi` | `GET /api/v1/payroll/runs/{id}/inputs?source=KPI_CHANNEL`, `POST /inputs/kpi-channel` | Desktop · `AC-I05` |
| `FL04-S05` | Áp dụng quy tắc thưởng tự động vào kỳ lương | `SCR-S10-06` | `/apps/payroll/runs/<runId>/inputs?tab=bonus` | `ACT-S10-018` | Áp dụng vào kỳ (`Tab Header`) | `payroll-inputs-btn-apply-bonus` | `POST /api/v1/payroll/runs/{id}/apply-bonus` | Desktop · `AC-R03` |
| `FL05-S01` | Chạy tính lương toàn kỳ (`Gross <-> Net`) | `SCR-S10-07` | `/apps/payroll/runs/<runId>` | `ACT-S10-019` | Chạy tính lương (`Header Actions`) | `payroll-run-detail-btn-calculate` | `POST /api/v1/payroll/runs/{id}/calculate` | Desktop · `AC-R02` |
| `FL05-S02` | Sửa thành phần ngoại lệ trên dòng NV (bắt buộc lý do) | `SCR-S10-07` | `/apps/payroll/runs/<runId>?drawer=edit-line&lineId=<id>` | `ACT-S10-020` | Cập nhật dòng (`Drawer Footer`) | `payroll-run-detail-btn-update-line` | `PUT /api/v1/payroll/runs/{id}/lines/{lineId}` | Desktop · `AC-R04` |
| `FL05-S03` | Tính lại toàn kỳ lương (`Recompute`) | `SCR-S10-07` | `/apps/payroll/runs/<runId>` | `ACT-S10-021` | Tính lại toàn kỳ (`Header Actions`) | `payroll-run-detail-btn-recompute` | `POST /api/v1/payroll/runs/{id}/calculate` | Desktop · `AC-R04` |
| `FL05-S04` | Gửi duyệt, phê duyệt & khóa kỳ lương (`SoD`) | `SCR-S10-07` | `/apps/payroll/runs/<runId>?drawer=approval` | `ACT-S10-022` | Duyệt & Khóa kỳ (`Header / Drawer`) | `payroll-run-detail-btn-lock` | `POST /api/v1/payroll/runs/{id}/decide`, `POST /lock` | Desktop · `AC-R05`, `AC-R06` |
| `FL05-S05` | Mở khóa kỳ lương (Admin, lý do `>=20` ký tự) | `SCR-S10-07` | `/apps/payroll/runs/<runId>?drawer=reopen` | `ACT-S10-023` | Mở khóa kỳ (`Drawer Footer`) | `payroll-run-detail-btn-reopen` | `POST /api/v1/payroll/runs/{id}/reopen` | Desktop · `AC-R06` |
| `FL06-S01` | Nhân viên đăng ký tạm ứng lương & gửi duyệt | `SCR-S10-08` | `/apps/payroll/advances?drawer=create` | `ACT-S10-024` | Gửi duyệt tạm ứng (`Drawer Footer`) | `payroll-advances-btn-submit` | `POST /api/v1/payroll/advances` | Desktop & Mobile · `AC-I04` |
| `FL06-S02` | Quản lý duyệt / đánh dấu đã giải ngân tạm ứng | `SCR-S10-08` | `/apps/payroll/advances?drawer=detail&id=<id>` | `ACT-S10-025` | Phê duyệt / Giải ngân (`Drawer Footer`) | `payroll-advances-btn-decide` | `POST /api/v1/payroll/advances/{id}/decide` | Desktop & Mobile · `AC-I04` |
| `FL06-S03` | Lọc & xem sổ dư nợ tạm ứng toàn công ty | `SCR-S10-08` | `/apps/payroll/advances?tab=ledger` | `ACT-S10-026` | Xem sổ dư nợ (`Tab Strip`) | `payroll-advances-btn-open-ledger` | `GET /api/v1/payroll/advances/ledger` | Desktop · `AC-I04` |
| `FL06-S04` | Xem khoản cấn trừ tạm ứng tự động trong kỳ lương | `SCR-S10-08` | `/apps/payroll/advances?tab=ledger&drawer=repayments&id=<id>` | `ACT-S10-027` | Xem lịch sử trừ nợ (`Dòng / Context Menu`) | `payroll-advances-btn-view-repayments` | `GET /api/v1/payroll/advances/ledger` | Desktop · `AC-I04` |
| `FL07-S01` | Sinh phiếu lương hàng loạt sau khi duyệt kỳ | `SCR-S10-09` | `/apps/payroll/payslips` | `ACT-S10-028` | Sinh phiếu lương (`Header Actions`) | `payroll-payslips-btn-publish` | `POST /api/v1/payroll/runs/{id}/publish-payslips` | Desktop · `AC-P01` |
| `FL07-S02` | Gửi email phiếu lương hàng loạt qua mẫu in | `SCR-S10-09` | `/apps/payroll/payslips?drawer=doc-output` | `ACT-S10-029` | Gửi email hàng loạt (`Drawer Footer`) | `payroll-payslips-btn-batch-email` | `POST /api/v1/payroll/documents/payslip/{id}/batch-email` | Desktop · `AC-P01` |
| `FL07-S03` | Nhân viên xem & tải phiếu lương cá nhân | `SCR-S10-10` | `/apps/payroll/my-payslips?drawer=detail&id=<id>` | `ACT-S10-030` | Tải PDF phiếu lương (`Drawer Header`) | `payroll-my-payslips-btn-download` | `GET /api/v1/payroll/my-payslips`, `POST /documents/payslip/{id}/render` | Desktop & Mobile · `AC-P01` |
| `FL07-S04` | Nhân viên xác nhận đúng hoặc phản hồi sai lệch | `SCR-S10-10` | `/apps/payroll/my-payslips?drawer=detail&id=<id>` | `ACT-S10-031` | Xác nhận / Phản hồi (`Drawer Footer`) | `payroll-my-payslips-btn-confirm` | `POST /api/v1/payroll/payslips/{id}/confirm` | Desktop & Mobile · `AC-P02` |
| `FL07-S05` | Quản lý nhân sự chốt quá hạn phiếu chưa xác nhận | `SCR-S10-09` | `/apps/payroll/payslips?drawer=force-close` | `ACT-S10-032` | Chốt quá hạn (`Header / Context Menu`) | `payroll-payslips-btn-force-close` | `POST /api/v1/payroll/payslips/{id}/force-close` | Desktop · `AC-P02` |
| `FL08-S01` | Lọc & xem bảng tổng quan chi phí lương | `SCR-S10-00` | `/apps/payroll/home` | `ACT-S10-033` | Lọc kỳ / Phòng ban (`Thanh lọc`) | `payroll-home-btn-apply-filter` | `GET /api/v1/payroll/analytics/dashboard` | Desktop & Mobile · `AC-A01` |
| `FL08-S02` | Phân tích khung lương & vị trí từng nhân sự | `SCR-S10-11` | `/apps/payroll/analytics?tab=pay-bands` | `ACT-S10-034` | Xem phân tích khung (`Tab Strip`) | `payroll-analytics-btn-view-bands` | `GET /api/v1/payroll/analytics/pay-bands` | Desktop · `AC-A02` |
| `FL08-S03` | Trưởng bộ phận xem biến động quỹ lương nhóm mình | `SCR-S10-11` | `/apps/payroll/analytics?tab=team` | `ACT-S10-035` | Xem báo cáo nhóm (`Tab Strip`) | `payroll-analytics-btn-view-team` | `GET /api/v1/payroll/analytics/team` | Desktop & Mobile · `AC-A03` |
| `FL08-S04` | Xuất tệp bảng tính phân tích lương | `SCR-S10-11` | `/apps/payroll/analytics?drawer=doc-output` | `ACT-S10-036` | Xuất Excel phân tích (`Header Actions`) | `payroll-analytics-btn-export` | `POST /api/v1/payroll/documents/analytics/{id}/render` | Desktop · `AC-A04` |
| `FL09-S01` | Thiết lập & lưu mẫu cột xuất kế toán | `SCR-S10-12` | `/apps/payroll/exports?tab=templates&drawer=tpl-edit` | `ACT-S10-037` | Lưu mẫu cột (`Drawer Footer`) | `payroll-exports-btn-save-template` | `POST /api/v1/payroll/export-templates` | Desktop · `AC-I01` |
| `FL09-S02` | Xuất tệp Excel kế toán hoặc tổng hợp bảo hiểm | `SCR-S10-12` | `/apps/payroll/exports?tab=files` | `ACT-S10-038` | Xuất Excel / BHXH (`Header Actions`) | `payroll-exports-btn-export-file` | `POST /api/v1/payroll/runs/{id}/export` | Desktop · `AC-I01` |
| `FL09-S03` | Theo dõi & gửi lại đồng bộ sang Kế toán (S17) | `SCR-S10-12` | `/apps/payroll/exports?tab=sync` | `ACT-S10-039` | Gửi lại đồng bộ (`Bảng / Dòng`) | `payroll-exports-btn-retry-sync` | `GET /api/v1/payroll/sync/accounting` | Desktop · `AC-I01` |
| `FL10-S01` | Mở ngăn kiểm toán 4 tầng của chứng từ lương | `SCR-S10-13` | `/apps/payroll/audit?drawer=audit&entityId=<id>` | `ACT-S10-040` | Chuyển 4 thẻ kiểm toán (`Drawer Tabs`) | `payroll-audit-btn-switch-tab` | `GET /api/v1/payroll/audit/{entityType}/{entityId}` | Desktop · `AC-I07` |
| `FL10-S02` | Tra cứu nhật ký ai đã xem dữ liệu lương nhạy cảm | `SCR-S10-13` | `/apps/payroll/audit?tab=access` | `ACT-S10-041` | Lọc nhật ký xem (`Thanh lọc`) | `payroll-audit-btn-filter-access` | `GET /api/v1/payroll/audit/{entityType}/{entityId}` | Desktop · `AC-I07` |
| `FL10-S03` | Lưu chính sách đơn vị (làm tròn, trần tạm ứng, `SoD`) | `SCR-S10-13` | `/apps/payroll/settings?tab=policy` | `ACT-S10-042` | Lưu chính sách (`Form Footer`) | `payroll-settings-btn-save-policy` | `PUT /api/v1/payroll/settings/policy` | Desktop · `AC-I07` |
| `FL11-S01` | Mở thiết kế 1 trong 5 biểu mẫu động mặc định | `SCR-S10-14` | `/apps/payroll/settings?tab=forms` | `ACT-S10-043` | Mở thiết kế biểu mẫu (`Dòng`) | `payroll-settings-btn-open-form` | Điều hướng `/apps/form?moduleKey=payroll` | Desktop · `AC-D01` |
| `FL11-S02` | Hiển thị trường mở rộng theo đúng phiên bản lịch sử | `SCR-S10-14` | `/apps/payroll/settings?tab=forms&drawer=preview` | `ACT-S10-044` | Xem trước biểu mẫu (`Dòng / Drawer`) | `payroll-settings-btn-preview-form` | `FormDefinitionQueryApi` (in-process) | Desktop & Mobile · `AC-D01` |
| `FL11-S03` | Chọn mẫu in & tải tệp / gửi email trong ngăn tài liệu | `SCR-S10-14` | `/apps/payroll/settings?tab=templates&drawer=doc-output` | `ACT-S10-045` | Tải tệp / Gửi email (`Drawer Footer`) | `payroll-settings-btn-doc-output` | `POST /api/v1/payroll/documents/{type}/{id}/render` | Desktop & Mobile · `AC-D01` |
| `FL12-S01` | Lọc bảng lương theo tên/mã, đơn vị, xác nhận, chỉnh tay | `SCR-S10-07` | `/apps/payroll/runs/<runId>?q=&departmentId=&status=&edited=` | `ACT-S10-046` | Áp dụng lọc / Xóa lọc (`Thanh lọc`) | `payroll-run-detail-btn-filter` | `GET /api/v1/payroll/runs/{id}/lines` | Desktop · `AC-I07` |
| `FL12-S02` | Tùy chỉnh cột ẩn/hiện, thứ tự & `20/50/100/200` dòng | `SCR-S10-07` | `/apps/payroll/runs/<runId>?size=100&cols=...` | `ACT-S10-047` | Tùy chỉnh cột (`Thanh công cụ bảng`) | `payroll-run-detail-btn-columns` | `GET /api/v1/payroll/runs/{id}/lines?size=100` | Desktop · `AC-I07` |
| `FL12-S03` | Mở khung chia đôi đối chiếu công & từng khoản của NV | `SCR-S10-07` | `/apps/payroll/runs/<runId>?selectedId=<lineId>` | `ACT-S10-048` | Mở chi tiết dòng (`Dòng bảng`) | `payroll-run-detail-btn-select-line` | `GET /api/v1/payroll/runs/{id}/lines` | Desktop · `AC-I07` |
| `FL12-S04` | Chuột phải dòng NV mở menu thao tác nhanh | `SCR-S10-07` | `/apps/payroll/runs/<runId>` | `ACT-S10-049` | Menu ngữ cảnh (`Chuột phải dòng`) | `payroll-run-detail-ctx-row` | `ContextMenuService` -> các drawer tương ứng | Desktop · `AC-I07` |
| `FL13-S01` | Nhân viên xem tóm tắt phiếu lương trên điện thoại | `SCR-S10-15` | `/m/payroll/payslips` | `ACT-S10-050` | Mở chi tiết tháng (`Thẻ phiếu lương`) | `payroll-mobile-btn-open-payslip` | `GET /api/v1/payroll/my-payslips` | Mobile `390x844` · `AC-I06` |
| `FL13-S02` | Tải / chia sẻ PDF phiếu lương từ menu di động | `SCR-S10-15` | `/m/payroll/payslips?sheet=actions` | `ACT-S10-051` | Tải / Chia sẻ PDF (`Action Sheet`) | `payroll-mobile-btn-share-pdf` | `POST /api/v1/payroll/documents/payslip/{id}/render` | Mobile `390x844` · `AC-I06` |
| `FL13-S03` | Chạm xác nhận đúng hoặc từ chối phiếu lương | `SCR-S10-15` | `/m/payroll/payslips/<id>` | `ACT-S10-052` | Xác nhận / Phản hồi (`Thanh đáy >=40px`) | `payroll-mobile-btn-confirm` | `POST /api/v1/payroll/payslips/{id}/confirm` | Mobile `390x844` · `AC-P02` |
| `FL13-S04` | Xem dư nợ & gửi đơn tạm ứng nhanh trên di động | `SCR-S10-15` | `/m/payroll/advances` | `ACT-S10-053` | Gửi tạm ứng (`Form di động`) | `payroll-mobile-btn-submit-advance` | `POST /api/v1/payroll/advances` | Mobile `390x844` · `AC-I06` |
| `FL13-S05` | Duyệt / từ chối nhanh bảng lương, quyết định, tạm ứng | `SCR-S10-15` | `/m/payroll/approvals` | `ACT-S10-054` | Duyệt / Từ chối (`Thẻ chờ duyệt`) | `payroll-mobile-btn-decide` | `POST /decide` tương ứng | Mobile `390x844` · `AC-R05` |
| `FL14-S01` | Xem kết quả tự khởi tạo 6 hạng mục mặc định SME | `SCR-S10-14` | `/apps/payroll/settings?tab=starter-pack` | `ACT-S10-055` | Xem danh mục sẵn sàng (`Tab Strip`) | `payroll-settings-btn-readiness` | `GET /api/v1/payroll/settings/readiness` | Desktop · `AC-D02` |
| `FL14-S02` | Đồng bộ bổ sung các hạng mục mặc định còn thiếu | `SCR-S10-14` | `/apps/payroll/settings?tab=starter-pack` | `ACT-S10-056` | Đồng bộ phần thiếu (`Header Actions`) | `payroll-settings-btn-bootstrap` | `POST /api/v1/payroll/settings/bootstrap-defaults` | Desktop · `AC-D02`, `AC-D03` |
| `FL14-S03` | Nạp bộ dữ liệu mẫu dùng thử (Công ty Minh An) | `SCR-S10-14` | `/apps/payroll/settings?tab=starter-pack&drawer=demo-seed` | `ACT-S10-057` | Nạp dữ liệu mẫu (`Drawer Footer`) | `payroll-settings-btn-seed-demo` | `POST /api/v1/payroll/settings/demo-data/seed` | Desktop · `AC-D04` |
| `FL14-S04` | Xóa sạch dữ liệu mẫu dùng thử (giữ nguyên dữ liệu thật) | `SCR-S10-14` | `/apps/payroll/settings?tab=starter-pack&drawer=demo-reset` | `ACT-S10-058` | Xác nhận xóa mẫu (`Drawer Footer`) | `payroll-settings-btn-reset-demo` | `POST /api/v1/payroll/settings/demo-data/reset` | Desktop · `AC-D04` |

---

## 3. Danh Mục Màn Hình, Route Canonical, Alias Matrix & Đồng Bộ URL

### 3.1. Danh mục 16 màn hình (`SCR-S10-00`..`SCR-S10-15`)

| Mã màn hình | Tên màn hình | Loại | Route canonical & Query keys | Root ID (`hostId`) | Title key (`<h1>`) | Component `@shared/*` chính | Desktop | Mobile `390x844` |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :---: | :---: |
| `SCR-S10-00` | Tổng quan chi phí lương | Page | `/apps/payroll/home?period=&departmentId=` | `payroll-home-root` | `payroll.home.title` | `app-page-header`, `app-info-tooltip`, `app-filter-toolbar`, `app-skeleton-card` | Đầy đủ | Tóm tắt `>=40px` |
| `SCR-S10-01` | Thành phần, Cấu trúc & Phụ cấp | Page + Drawer | `/apps/payroll/components?tab=&q=&status=&drawer=` | `payroll-components-root` | `payroll.components.title` | `app-tab-strip`, `app-table`, `app-drawer`, `app-form-grid` | Đầy đủ | Ẩn cấu hình |
| `SCR-S10-02` | Gán nhân viên & Khung lương | Page + Drawer | `/apps/payroll/assignments?tab=&q=&departmentId=&drawer=` | `payroll-assignments-root` | `payroll.assignments.title` | `app-table`, `app-badge`, `app-entity-picker`, `app-drawer` | Đầy đủ | Ẩn cấu hình |
| `SCR-S10-03` | Quyết định lương | Page + Drawer | `/apps/payroll/decisions?q=&status=&drawer=&id=` | `payroll-decisions-root` | `payroll.decisions.title` | `app-table`, `app-drawer`, `app-request-timeline`, `app-file-row` | Đầy đủ | Xem / Duyệt |
| `SCR-S10-04` | Thuế, Bảo hiểm, OT, Thưởng & Tính thử | Page + Tabs | `/apps/payroll/rules?tab=&effectiveDate=&drawer=` | `payroll-rules-root` | `payroll.rules.title` | `app-tab-strip`, `app-form-section`, `app-input-group`, `app-table` | Đầy đủ | Chỉ xem |
| `SCR-S10-05` | Danh sách kỳ lương | Page + Drawer | `/apps/payroll/runs?year=&status=&type=&drawer=&id=` | `payroll-runs-root` | `payroll.runs.title` | `app-table`, `app-month-field`, `app-period-stepper`, `app-drawer` | Đầy đủ | Chỉ xem |
| `SCR-S10-06` | Đầu vào kỳ & Kênh KPI | Nested Page | `/apps/payroll/runs/:runId/inputs?tab=&q=&drawer=` | `payroll-inputs-root` | `payroll.inputs.title` | `app-tab-strip`, `app-table`, `app-filter-toolbar`, `app-drawer` | Đầy đủ | Ẩn |
| `SCR-S10-07` | Chi tiết bảng lương (Split-View) | Split-View | `/apps/payroll/runs/:runId?q=&departmentId=&status=&edited=&size=&cols=&selectedId=&drawer=` | `payroll-run-detail-root` | `payroll.runDetail.title` | `app-table`, `app-table-columns`, `app-pagination`, `ContextMenuService`, `app-drawer` | Đầy đủ | Xem tóm tắt |
| `SCR-S10-08` | Tạm ứng & Sổ dư nợ | Page + Drawer | `/apps/payroll/advances?tab=&q=&status=&drawer=&id=` | `payroll-advances-root` | `payroll.advances.title` | `app-tab-strip`, `app-table`, `app-drawer`, `app-detail-list` | Đầy đủ | Đầy đủ `>=40px` |
| `SCR-S10-09` | Quản lý phiếu lương (HR) | Page + Drawer | `/apps/payroll/payslips?runId=&status=&q=&drawer=` | `payroll-payslips-root` | `payroll.payslips.title` | `app-table`, `app-badge`, `app-operation-progress`, `app-drawer` | Đầy đủ | Ẩn |
| `SCR-S10-10` | Phiếu lương của tôi | Page + Drawer | `/apps/payroll/my-payslips?year=&drawer=&id=` | `payroll-my-payslips-root` | `payroll.myPayslips.title` | `app-table`, `app-detail-list`, `app-detail-item`, `app-drawer` | Đầy đủ | Đầy đủ `>=40px` |
| `SCR-S10-11` | Phân tích khung lương & Nhóm | Page + Tabs | `/apps/payroll/analytics?tab=&departmentId=&period=&drawer=` | `payroll-analytics-root` | `payroll.analytics.title` | `app-tab-strip`, `app-filter-toolbar`, `app-table`, `app-drawer` | Đầy đủ | Xem nhóm |
| `SCR-S10-12` | Xuất kế toán, BHXH & Đồng bộ | Page + Tabs | `/apps/payroll/exports?tab=&runId=&drawer=` | `payroll-exports-root` | `payroll.exports.title` | `app-tab-strip`, `app-table`, `app-file-row`, `app-badge` | Đầy đủ | Ẩn |
| `SCR-S10-13` | Kiểm toán nhạy cảm & Chính sách | Page + Drawer | `/apps/payroll/audit`, `/apps/payroll/settings?tab=policy` | `payroll-audit-root` | `payroll.audit.title` | `app-tab-strip`, `app-table`, `app-form-section`, `app-sharp-toggle` | Đầy đủ | Ẩn |
| `SCR-S10-14` | Biểu mẫu, Mẫu in & Gói khởi tạo DN nhỏ | Nested Tabs | `/apps/payroll/settings?tab=forms/templates/starter-pack&drawer=` | `payroll-settings-root` | `payroll.settings.title` | `app-tab-strip`, `app-badge`, `app-drawer`, `app-operation-progress` | Đầy đủ | Ẩn |
| `SCR-S10-15` | Tiền lương Di động (Ionic) | Mobile Pages | `/m/payroll/{payslips,advances,approvals}` | `payroll-mobile-root` | `payroll.mobile.title` | `app-mobile-nav-drawer`, `app-detail-list`, `app-badge`, `app-sharp-button` | Chuyển hướng | Đầy đủ `>=40px` |

### 3.2. Ma trận Entry Alias & Context Continuity

| Entry URL | Xử lý (`replaceUrl`) | History | Số request ban đầu | Ghi chú |
| :--- | :--- | :--- | :--- | :--- |
| `/apps/payroll` | `replaceUrl` -> `/apps/payroll/home` | 0 push thừa; Back đúng | 1 request dashboard scoped | Không vòng lặp |
| `/apps/payroll/` | `replaceUrl` -> `/apps/payroll/home` | 0 push thừa | 1 request dashboard scoped | Bỏ trailing slash |
| `/apps/payroll/home/` | `replaceUrl` -> `/apps/payroll/home` | 0 push thừa | 1 request dashboard scoped | Canonical |
| `/settings/apps/payroll` | `replaceUrl` -> `/apps/payroll/settings?tab=policy` | 0 push thừa | 1 request settings scoped | Tương thích liên kết cài đặt |
| `/m/payroll` | `replaceUrl` -> `/m/payroll/payslips` | 0 push thừa | 1 request `my-payslips` | Mobile default |

- **Context Continuity key:** `openerp.ctx.v1.payroll.<tenantId>.<userId>` — chỉ lưu `runId`, `departmentId`, `periodMonth`, `activeTab`, `columns`, `pageSize` (`<=2048 byte`). Tuyệt đối không lưu tiền lương, tên nhân viên, số tài khoản, từ khóa tìm kiếm hoặc mã xác thực.

---

## 4. Thiết Kế Chi Tiết Từng Màn Hình & Từng Nút Bấm (`4.1` – `4.16`)

### 4.1. `SCR-S10-00` — Tổng quan chi phí lương (`FL08-S01`)
#### 4.1.1. Thông tin chung & Wireframe
- **Mục đích:** Nắm bắt nhanh tổng quỹ lương, bảo hiểm doanh nghiệp, thuế TNCN và xu hướng biến động theo phòng ban.
- **Route / Quyền / BA:** `/apps/payroll/home?period=&departmentId=` · Quyền xem lương toàn đơn vị · Phục vụ `FL08-S01`.
- **Header:** `<h1>` = `payroll.home.title` (`payroll-home-title`) + 1 `app-info-tooltip`.
```text
+------------------------------------------------------------------------------+
| [H1] Tổng quan tiền lương (i)                     [Lập kỳ lương mới]         |
+------------------------------------------------------------------------------+
| [Kỳ lương: 12/2026 v]  [Phòng ban: Tất cả v]             [Áp dụng] [Xóa lọc] |
+------------------------------------------------------------------------------+
| [Tổng thu nhập] | [Bảo hiểm DN] | [Thuế TNCN] | [Thực lĩnh]                  |
| [Biểu đồ chi phí theo tháng]    | [Cơ cấu chi phí theo phòng ban]            |
+------------------------------------------------------------------------------+
```
#### 4.1.2. Trường / Cột / Bộ lọc
| Nhóm | Nhãn (`i18n`) | Component | Kiểu / Validation | Sort / URL | Stable `#id` |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Filter | `payroll.home.filter.period` | `app-month-field` | Tháng/năm `YYYY-MM` | `?period=` | `payroll-home-filter-period` |
| Filter | `payroll.home.filter.department` | `app-sharp-select` | Danh sách đơn vị theo phạm vi | `?departmentId=` | `payroll-home-filter-department` |
| Card | `payroll.home.card.totalCost` | `app-skeleton-card` | Số tiền làm tròn theo chính sách | Không sort | `payroll-home-card-total-cost` |
#### 4.1.3. Nút bấm & Hành động
| `ACT ID` | `OP ID` | Vị trí | Nhãn & Icon | Style | `#id` | Điều kiện | Hành vi / API / Lỗi | Desktop / Mobile |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `ACT-S10-033` | `FL08-S01` | Thanh lọc | Áp dụng lọc (`filter`) | `PRIMARY / SM / SHARP` | `payroll-home-btn-apply-filter` | Có quyền xem tổng quan | Cập nhật URL `?period=&departmentId=` -> `GET /api/v1/payroll/analytics/dashboard`; rỗng -> hướng dẫn chọn kỳ đã khóa | Desktop `h-8`; Mobile `>=40px` |
#### 4.1.4. Trạng thái & Responsive
- Loading `app-skeleton-card`; Empty nêu rõ chưa có kỳ lương nào đã khóa; Error kèm nút thử lại; `390x844` xếp 1 cột thẻ KPI, `overflow=0`.

### 4.2. `SCR-S10-01` — Thành phần, Cấu trúc & Phụ cấp (`FL01-S01`, `FL01-S02`, `FL01-S05`)
#### 4.2.1. Thông tin chung & Wireframe
- **Mục đích:** Quản lý thành phần thu nhập/khấu trừ, 10+ phụ cấp chuẩn và lắp ghép cấu trúc lương có phiên bản.
- **Route / Quyền / BA:** `/apps/payroll/components?tab=&q=&status=&drawer=` · Quyền cấu hình lương · Phục vụ `FL01-S01`, `FL01-S02`, `FL01-S05`.
```text
+------------------------------------------------------------------------------+
| [H1] Thành phần & Cấu trúc lương (i)                     [+ Thêm thành phần] |
+------------------------------------------------------------------------------+
| [Thành phần]  [Cấu trúc lương]  [Phụ cấp chuẩn]                              |
| [Tìm kiếm]  [Loại v]  [Trạng thái v]                     [Xóa lọc] [Cột]     |
| Bảng cố định Header/Footer: Mã | Tên | Loại | Cách tính | Miễn thuế | TT     |
| Footer: Tổng X bản ghi | 100/trang v | < 1 >                                 |
+------------------------------------------------------------------------------+
```
#### 4.2.2. Trường / Cột / Bộ lọc
| Nhóm | Nhãn (`i18n`) | Component | Kiểu / Validation | Sort / URL | Stable `#id` |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Column | `payroll.components.col.code` | `app-table` | Mã duy nhất | Sort; `?sort=` | `payroll-components-col-code` |
| Column | `payroll.components.col.type` | `app-badge` | Enum `ComponentType` qua từ điển | Lọc `?type=` | `payroll-components-col-type` |
| Form | `payroll.components.field.formula` | `app-sharp-textarea` | Công thức an toàn, chặn vòng lặp | Lỗi inline 1 nơi | `payroll-components-field-formula` |
| Form | `payroll.components.field.taxExempt` | `app-sharp-toggle` | Có/Không | Lưu cấu hình | `payroll-components-field-tax-exempt` |
#### 4.2.3. Nút bấm & Hành động
| `ACT ID` | `OP ID` | Vị trí | Nhãn & Icon | Style | `#id` | Điều kiện | Hành vi / API / Lỗi | Desktop / Mobile |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `ACT-S10-001` | `FL01-S01` | Header / Drawer Footer | Chạy thử & Lưu thành phần (`save`) | `PRIMARY / SM / SHARP` | `payroll-components-btn-save` | Có quyền quản lý cấu hình | `POST /components/sandbox` kiểm AST -> `POST /components`; lỗi vòng lặp -> inline rõ ràng | Desktop `h-8`; Mobile ẩn |
| `ACT-S10-002` | `FL01-S02` | Tab Cấu trúc / Drawer | Lưu phiên bản cấu trúc (`layers`) | `PRIMARY / SM / SHARP` | `payroll-components-btn-save-structure` | Đã chọn ít nhất 1 thành phần | `POST/PUT /structures`; nếu đã gắn phiếu cũ tự yêu cầu tạo phiên bản mới | Desktop `h-8`; Mobile ẩn |
| `ACT-S10-005` | `FL01-S05` | Tab Phụ cấp / Drawer | Lưu phụ cấp (`save`) | `PRIMARY / SM / SHARP` | `payroll-components-btn-save-allowance` | Có quyền quản lý cấu hình | `PUT /components/{id}`; xóa phụ cấp đang dùng -> cảnh báo chặn | Desktop `h-8`; Mobile ẩn |
#### 4.2.4. Trạng thái & Responsive
- Loading `app-skeleton-table`; Empty kèm nút `+ Thêm thành phần`; cấu hình bảng khóa ở mobile, hiện nhắc mở máy tính để thiết kế công thức.

### 4.3. `SCR-S10-02` — Gán nhân viên & Khung lương (`FL01-S03`, `FL01-S04`)
#### 4.3.1. Thông tin chung & Wireframe
- **Mục đích:** Gán cấu trúc/kiểu tính lương cho từng nhân viên theo ngày hiệu lực và quản lý khung lương chuẩn theo chức danh.
- **Route / Quyền / BA:** `/apps/payroll/assignments?tab=&q=&departmentId=&drawer=` · Phục vụ `FL01-S03`, `FL01-S04`.
```text
+------------------------------------------------------------------------------+
| [H1] Gán lương & Khung lương (i)                           [+ Gán nhân viên] |
+------------------------------------------------------------------------------+
| [Danh sách gán]  [Khung lương theo chức danh]                                |
| [Tìm NV]  [Phòng ban v]  [Kiểu tính v]                  [Xóa lọc] [Cột]      |
| Bảng: Nhân viên (tên + mã) | Cấu trúc | Lương cơ bản | Vị trí khung | HL     |
| Footer: Tổng X dòng | 100/trang v | < 1 2 >                                  |
+------------------------------------------------------------------------------+
```
#### 4.3.2. Trường / Cột / Bộ lọc
| Nhóm | Nhãn (`i18n`) | Component | Kiểu / Validation | Sort / URL | Stable `#id` |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Form | `payroll.assignments.field.employee` | `app-entity-picker` | Bắt buộc, nhân viên đang làm việc | Drawer | `payroll-assignments-field-employee` |
| Form | `payroll.assignments.field.calcMode` | `app-sharp-select` | `CalcMode` (`Gross -> Net` / `Net -> Gross`) | Drawer | `payroll-assignments-field-calc-mode` |
| Form | `payroll.assignments.field.bandRange` | `app-input-group` | `0 <= min <= mid <= max` | Lỗi inline 1 nơi | `payroll-assignments-field-band-range` |
#### 4.3.3. Nút bấm & Hành động
| `ACT ID` | `OP ID` | Vị trí | Nhãn & Icon | Style | `#id` | Điều kiện | Hành vi / API / Lỗi | Desktop / Mobile |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `ACT-S10-003` | `FL01-S03` | Header / Drawer Footer | Gán cấu trúc (`user-check`) | `PRIMARY / SM / SHARP` | `payroll-assignments-btn-assign` | Ngày hiệu lực không chồng lấn | `POST /assignments`; ngoài khung lương -> hiện cảnh báo vàng | Desktop `h-8`; Mobile ẩn |
| `ACT-S10-004` | `FL01-S04` | Tab Khung lương / Drawer | Lưu khung lương (`save`) | `PRIMARY / SM / SHARP` | `payroll-assignments-btn-save-band` | `min <= mid <= max` | `POST/PUT /pay-bands`; sai thứ tự -> lỗi inline | Desktop `h-8`; Mobile ẩn |
#### 4.3.4. Trạng thái & Responsive
- Loading skeleton bảng; Empty nhắc chưa gán nhân viên nào; cảnh báo ngoài khung dùng `app-badge` không emoji.

### 4.4. `SCR-S10-03` — Quyết định lương (`FL02-S01`..`FL02-S04`)
#### 4.4.1. Thông tin chung & Wireframe
- **Mục đích:** Lập, duyệt (chống tự duyệt), áp dụng theo ngày hiệu lực và xuất văn bản quyết định lương có mã xác thực.
- **Route / Quyền / BA:** `/apps/payroll/decisions?q=&status=&drawer=&id=` · Phục vụ `FL02-S01`..`FL02-S04`.
```text
+------------------------------------------------------------------------------+
| [H1] Quyết định lương (i)                               [+ Lập quyết định]   |
+------------------------------------------------------------------------------+
| [Tìm số QĐ/NV]  [Trạng thái v]  [Ngày hiệu lực]          [Xóa lọc] [Cột]     |
| Bảng: Số QĐ | Nhân viên | Mức cũ | Mức mới | Ngày HL | Trạng thái            |
| Drawer chi tiết: Đối chiếu mức cũ/mới + khung + Lịch sử duyệt + [Xuất PDF]   |
+------------------------------------------------------------------------------+
```
#### 4.4.2. Trường / Cột / Bộ lọc
| Nhóm | Nhãn (`i18n`) | Component | Kiểu / Validation | Sort / URL | Stable `#id` |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Filter | `payroll.decisions.filter.status` | `app-sharp-select` | Enum `DecisionStatus` | `?status=` | `payroll-decisions-filter-status` |
| Form | `payroll.decisions.field.number` | `app-sharp-input` | Bắt buộc, duy nhất | Drawer | `payroll-decisions-field-number` |
| Form | `payroll.decisions.field.effectiveDate` | `app-date-field` | Không thuộc kỳ đã khóa | Lỗi inline | `payroll-decisions-field-effective-date` |
#### 4.4.3. Nút bấm & Hành động
| `ACT ID` | `OP ID` | Vị trí | Nhãn & Icon | Style | `#id` | Điều kiện | Hành vi / API / Lỗi | Desktop / Mobile |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `ACT-S10-006` | `FL02-S01` | Drawer Footer | Lưu & Gửi duyệt (`send`) | `PRIMARY / SM / SHARP` | `payroll-decisions-btn-submit` | Form hợp lệ, số QĐ chưa trùng | `POST /decisions` -> trạng thái Chờ duyệt; trùng số/kỳ khóa -> báo lỗi rõ | Desktop `h-8`; Mobile ẩn |
| `ACT-S10-007` | `FL02-S02` | Drawer Footer | Phê duyệt / Từ chối (`check`) | `PRIMARY / SM / SHARP` | `payroll-decisions-btn-decide` | Không phải người lập | `POST /decisions/{id}/decide`; tự duyệt -> chặn 403 rõ nghĩa | Desktop `h-8`; Mobile `>=40px` |
| `ACT-S10-008` | `FL02-S03` | Drawer Header | Áp dụng (`play`) | `SECONDARY / SM / SHARP` | `payroll-decisions-btn-apply` | Đã duyệt & kỳ chưa khóa | `POST /decisions/{id}/apply` -> cập nhật lịch sử gán hiệu lực | Desktop `h-8`; Mobile ẩn |
| `ACT-S10-009` | `FL02-S04` | Drawer Header | Xuất PDF/DOCX (`file-text`) | `SECONDARY / SM / SHARP` | `payroll-decisions-btn-export-doc` | Mẫu in sẵn sàng | Mở `?drawer=doc-output` -> `POST /documents/decision/{id}/render`; bản nháp có dấu chìm | Desktop `h-8`; Mobile `>=40px` |
#### 4.4.4. Trạng thái & Responsive
- Drawer chi tiết tách label–giá trị `gap-2`; lỗi validate 1 nơi; mobile chỉ hỗ trợ xem và duyệt quyết định.

### 4.5. `SCR-S10-04` — Thuế, Bảo hiểm, OT, Thưởng & Tính thử (`FL03-S01`..`FL03-S04`)
#### 4.5.1. Thông tin chung & Wireframe
- **Mục đích:** Quản lý phiên bản biểu thuế TNCN 7 bậc, tỷ lệ bảo hiểm/lương tối thiểu vùng, hệ số làm thêm giờ, quy tắc thưởng và hộp cát tính thử.
- **Route / Quyền / BA:** `/apps/payroll/rules?tab=&effectiveDate=&drawer=` · Phục vụ `FL03-S01`..`FL03-S04`.
```text
+------------------------------------------------------------------------------+
| [H1] Quy tắc pháp lý & Tính thử (i)                                          |
+------------------------------------------------------------------------------+
| [Thuế TNCN]  [Bảo hiểm & Vùng]  [Làm thêm & Thưởng]  [Hộp cát Gross <-> Net] |
| Bảng bậc thuế / tỷ lệ 2 phía HOẶC khung nhập mức lương + bảng giải thích đồng|
+------------------------------------------------------------------------------+
```
#### 4.5.2. Trường / Cột / Bộ lọc
| Nhóm | Nhãn (`i18n`) | Component | Kiểu / Validation | Sort / URL | Stable `#id` |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Form | `payroll.rules.field.effectiveFrom` | `app-date-field` | Bắt buộc, không chồng lấn | Drawer | `payroll-rules-field-effective-from` |
| Form | `payroll.rules.field.region` | `app-sharp-select` | Vùng I–IV | Tab Bảo hiểm | `payroll-rules-field-region` |
| Form | `payroll.rules.field.calcAmount` | `app-sharp-input` | Số tiền `>=0` | Tab Tính thử | `payroll-rules-field-calc-amount` |
| Form | `payroll.rules.field.dependents` | `app-sharp-input` | Số nguyên `>=0` | Tab Tính thử | `payroll-rules-field-dependents` |
#### 4.5.3. Nút bấm & Hành động
| `ACT ID` | `OP ID` | Vị trí | Nhãn & Icon | Style | `#id` | Điều kiện | Hành vi / API / Lỗi | Desktop / Mobile |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `ACT-S10-010` | `FL03-S01` | Tab Thuế / Drawer | Tạo phiên bản thuế (`save`) | `PRIMARY / SM / SHARP` | `payroll-rules-btn-save-tax` | Các bậc liên tục không hở | `POST /tax-configs`; chồng lấn -> lỗi inline | Desktop `h-8`; Mobile chỉ xem |
| `ACT-S10-011` | `FL03-S02` | Tab Bảo hiểm / Drawer | Lưu cấu hình bảo hiểm (`shield`) | `PRIMARY / SM / SHARP` | `payroll-rules-btn-save-ins` | Tỷ lệ `[0..100]`, trần `>=` sàn | `POST /insurance-configs`; sai ngưỡng -> lỗi inline | Desktop `h-8`; Mobile chỉ xem |
| `ACT-S10-012` | `FL03-S03` | Tab Tính thử | Tính thử (`calculator`) | `PRIMARY / SM / SHARP` | `payroll-rules-btn-preview-calc` | Đủ số tiền, vùng & người phụ thuộc | `POST /calculator/preview` -> hiện chi tiết từng bậc thuế & BH 2 phía | Desktop `h-8`; Mobile `>=40px` |
| `ACT-S10-013` | `FL03-S04` | Tab Làm thêm & Thưởng | Lưu hệ số & thưởng (`save`) | `PRIMARY / SM / SHARP` | `payroll-rules-btn-save-ot-bonus` | Công thức thưởng hợp lệ | `PUT /ot-policies`, `POST /bonus-rules` | Desktop `h-8`; Mobile chỉ xem |
#### 4.5.4. Trạng thái & Responsive
- Bảng tính thử giải thích rõ từng bậc thuế; trường hợp không hội tụ hiện thông báo nghiệp vụ dễ hiểu; mobile chỉ cho tra cứu & tính thử nhanh.

### 4.6. `SCR-S10-05` — Danh sách kỳ lương (`FL04-S01`, `FL04-S02`)
#### 4.6.1. Thông tin chung & Wireframe
- **Mục đích:** Tạo nhiều kỳ lương song song trong tháng (chi tiết/tổng hợp), theo dõi tiến trình và đồng bộ dữ liệu công đã khóa.
- **Route / Quyền / BA:** `/apps/payroll/runs?year=&status=&type=&drawer=&id=` · Phục vụ `FL04-S01`, `FL04-S02`.
```text
+------------------------------------------------------------------------------+
| [H1] Kỳ lương (i)                                       [+ Khởi tạo kỳ mới]  |
+------------------------------------------------------------------------------+
| [Năm: 2026 v]  [Loại v]  [Trạng thái v]                  [Xóa lọc] [Cột]     |
| Bảng: Tên kỳ | Tháng/Năm | Loại | Tiến trình | Số NV | Tổng thực lĩnh | TT   |
| Footer: Tổng X kỳ | 100/trang v | < 1 >                                      |
+------------------------------------------------------------------------------+
```
#### 4.6.2. Trường / Cột / Bộ lọc
| Nhóm | Nhãn (`i18n`) | Component | Kiểu / Validation | Sort / URL | Stable `#id` |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Filter | `payroll.runs.filter.status` | `app-sharp-select` | Enum `RunStatus` | `?status=` | `payroll-runs-filter-status` |
| Column | `payroll.runs.col.type` | `app-badge` | Enum `RunType` | Sort; `?sort=` | `payroll-runs-col-type` |
| Form | `payroll.runs.field.period` | `app-month-field` | Bắt buộc `YYYY-MM` | Drawer | `payroll-runs-field-period` |
#### 4.6.3. Nút bấm & Hành động
| `ACT ID` | `OP ID` | Vị trí | Nhãn & Icon | Style | `#id` | Điều kiện | Hành vi / API / Lỗi | Desktop / Mobile |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `ACT-S10-014` | `FL04-S01` | Drawer Footer | Khởi tạo kỳ lương (`plus`) | `PRIMARY / SM / SHARP` | `payroll-runs-btn-create` | Tên kỳ không trùng phạm vi | `POST /runs` -> mở kỳ nháp nạp danh sách nhân viên | Desktop `h-8`; Mobile ẩn |
| `ACT-S10-015` | `FL04-S02` | Header / Drawer | Đồng bộ công (`refresh`) | `SECONDARY / SM / SHARP` | `payroll-runs-btn-sync-attendance` | Kỳ chưa khóa | `POST /runs/{id}/sync-attendance`; công chưa chốt -> cảnh báo vàng | Desktop `h-8`; Mobile ẩn |
#### 4.6.4. Trạng thái & Responsive
- Dùng `app-period-stepper` hiển thị 5 chặng `Nháp -> Đã tính -> Chờ duyệt -> Đã duyệt -> Đã khóa`.

### 4.7. `SCR-S10-06` — Đầu vào kỳ & Kênh KPI (`FL04-S03`..`FL04-S05`)
#### 4.7.1. Thông tin chung & Wireframe
- **Mục đích:** Quản lý tập trung thưởng/khấu trừ tay, dữ liệu từ kênh đánh giá hiệu suất mở và chạy quy tắc thưởng tự động trước khi tính lương.
- **Route / Quyền / BA:** `/apps/payroll/runs/:runId/inputs?tab=&q=&drawer=` · Phục vụ `FL04-S03`..`FL04-S05`.
```text
+------------------------------------------------------------------------------+
| [H1] Đầu vào kỳ lương (i)                     [Quay lại bảng lương] [+ Thêm] |
+------------------------------------------------------------------------------+
| [Nhập tay / Tệp]  [Kênh thưởng hiệu suất]  [Thưởng tự động]                  |
| Bảng: Nhân viên | Khoản | Nguồn | Số tiền | Ghi chú đối chiếu                |
| Footer: Tổng X dòng | 100/trang v | < 1 >                                    |
+------------------------------------------------------------------------------+
```
#### 4.7.2. Trường / Cột / Bộ lọc
| Nhóm | Nhãn (`i18n`) | Component | Kiểu / Validation | Sort / URL | Stable `#id` |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Column | `payroll.inputs.col.source` | `app-badge` | Enum `PeriodInputSource` | `?tab=` | `payroll-inputs-col-source` |
| Form | `payroll.inputs.field.amount` | `app-sharp-input` | Số hợp lệ | Drawer | `payroll-inputs-field-amount` |
| Form | `payroll.inputs.field.reason` | `app-sharp-textarea` | Bắt buộc để lưu vết | Lỗi inline | `payroll-inputs-field-reason` |
#### 4.7.3. Nút bấm & Hành động
| `ACT ID` | `OP ID` | Vị trí | Nhãn & Icon | Style | `#id` | Điều kiện | Hành vi / API / Lỗi | Desktop / Mobile |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `ACT-S10-016` | `FL04-S03` | Header / Drawer Footer | Thêm đầu vào (`plus`) | `PRIMARY / SM / SHARP` | `payroll-inputs-btn-save` | Kỳ chưa khóa | `POST /runs/{id}/inputs`; kỳ khóa -> chặn rõ | Desktop `h-8`; Mobile ẩn |
| `ACT-S10-017` | `FL04-S04` | Tab Kênh hiệu suất | Làm mới kênh KPI (`refresh`) | `SECONDARY / SM / SHARP` | `payroll-inputs-btn-refresh-kpi` | Có quyền xem kỳ lương | `GET /runs/{id}/inputs?source=KPI_CHANNEL`; chưa bật KPI -> trạng thái rỗng sạch | Desktop `h-8`; Mobile ẩn |
| `ACT-S10-018` | `FL04-S05` | Tab Thưởng tự động | Áp dụng vào kỳ (`sparkles`) | `PRIMARY / SM / SHARP` | `payroll-inputs-btn-apply-bonus` | Đã tích ít nhất 1 quy tắc | `POST /runs/{id}/apply-bonus` (thay thế an toàn không cộng đúp) | Desktop `h-8`; Mobile ẩn |
#### 4.7.4. Trạng thái & Responsive
- Trạng thái rỗng kênh KPI nêu rõ doanh nghiệp vẫn có thể nhập thưởng tay bình thường.

### 4.8. `SCR-S10-07` — Chi tiết bảng lương `Split-View` (`FL05-S01`..`FL05-S05`, `FL12-S01`..`FL12-S04`)
#### 4.8.1. Thông tin chung & Wireframe
- **Mục đích:** Màn hình nghiệp vụ trung tâm để tính lương, rà soát từng nhân viên dạng chia đôi màn hình, tùy chỉnh cột, lọc sâu, sửa ngoại lệ có kiểm toán, duyệt và khóa kỳ.
- **Route / Quyền / BA:** `/apps/payroll/runs/:runId?q=&departmentId=&status=&edited=&size=&cols=&selectedId=&drawer=` · Phục vụ `FL05-S01`..`FL05-S05`, `FL12-S01`..`FL12-S04`.
```text
+------------------------------------------------------------------------------+
| [H1] Bảng lương 12/2026 (i)   [Tính lại] [Chạy tính] [Duyệt & Khóa] [Mở khóa]|
+------------------------------------------------------------------------------+
| [Tìm NV] [Phòng ban v] [Xác nhận v] [Chỉnh tay v]  [Áp dụng] [Xóa lọc] [Cột] |
+--------------------------------------------------+---------------------------+
| Bảng cố định Header/Footer (100 dòng/trang):     | Chi tiết NV đang chọn:    |
| Mã | Họ tên | Công | Gross | BH | Thuế | Net | TT| - Đối chiếu công          |
| (Chuột phải mở Menu thao tác nhanh)              | - Từng khoản + ghi chú    |
+--------------------------------------------------+---------------------------+
| Footer cố định: Tổng quỹ Gross/BH/Thuế/Net | 100/trang v | < 1 2 >           |
+------------------------------------------------------------------------------+
```
#### 4.8.2. Trường / Cột / Bộ lọc
| Nhóm | Nhãn (`i18n`) | Component | Kiểu / Validation | Sort / URL | Stable `#id` |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Filter | `payroll.runDetail.filter.q` | `app-filter-field` + `app-sharp-input` | Tên/mã NV (không lưu ctx) | `?q=` | `payroll-run-detail-filter-q` |
| Filter | `payroll.runDetail.filter.edited` | `app-sharp-select` | Tất cả / Đã chỉnh tay | `?edited=` | `payroll-run-detail-filter-edited` |
| Column | `payroll.runDetail.col.net` | `app-table` | Số tiền căn phải, tổng footer | Sort; `?cols=` | `payroll-run-detail-col-net` |
| Form | `payroll.runDetail.field.overrideReason` | `app-sharp-textarea` | Bắt buộc khi sửa tay | Drawer | `payroll-run-detail-field-override-reason` |
| Form | `payroll.runDetail.field.reopenReason` | `app-sharp-textarea` | Tối thiểu 20 ký tự | Drawer | `payroll-run-detail-field-reopen-reason` |
#### 4.8.3. Nút bấm & Hành động
| `ACT ID` | `OP ID` | Vị trí | Nhãn & Icon | Style | `#id` | Điều kiện | Hành vi / API / Lỗi | Desktop / Mobile |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `ACT-S10-019` | `FL05-S01` | Header Actions | Chạy tính lương (`play`) | `PRIMARY / SM / SHARP` | `payroll-run-detail-btn-calculate` | Kỳ chưa khóa | `POST /runs/{id}/calculate` + `app-operation-progress`; lỗi hội tụ gắn cờ dòng | Desktop `h-8`; Mobile ẩn |
| `ACT-S10-020` | `FL05-S02` | Drawer sửa dòng | Cập nhật dòng (`save`) | `PRIMARY / SM / SHARP` | `payroll-run-detail-btn-update-line` | Bắt buộc nhập lý do sửa | `PUT /runs/{id}/lines/{lineId}` -> lưu vết & tính lại thuế/thực lĩnh | Desktop `h-8`; Mobile ẩn |
| `ACT-S10-021` | `FL05-S03` | Header Actions | Tính lại toàn kỳ (`refresh`) | `SECONDARY / SM / SHARP` | `payroll-run-detail-btn-recompute` | Kỳ chưa khóa | `POST /runs/{id}/calculate` (chống bấm đúp đồng thời) | Desktop `h-8`; Mobile ẩn |
| `ACT-S10-022` | `FL05-S04` | Header / Drawer duyệt | Duyệt & Khóa kỳ (`lock`) | `PRIMARY / SM / SHARP` | `payroll-run-detail-btn-lock` | Không phải người tính / hết dòng lỗi | `POST /decide` -> `POST /lock` -> kỳ bất biến & đồng bộ kế toán | Desktop `h-8`; Mobile `>=40px` duyệt |
| `ACT-S10-023` | `FL05-S05` | Drawer mở khóa | Mở khóa kỳ (`unlock`) | `DANGER / SM / SHARP` | `payroll-run-detail-btn-reopen` | Chỉ quản trị viên + lý do `>=20` ký tự | `POST /runs/{id}/reopen` -> ghi kiểm toán mức cao, về Nháp | Desktop `h-8`; Mobile ẩn |
| `ACT-S10-046` | `FL12-S01` | Thanh lọc | Áp dụng lọc / Xóa lọc (`filter`) | `SECONDARY / SM / SHARP` | `payroll-run-detail-btn-filter` | Mọi người dùng có quyền xem | Đồng bộ URL -> `GET /runs/{id}/lines` | Desktop `h-8`; Mobile thu gọn |
| `ACT-S10-047` | `FL12-S02` | Thanh công cụ bảng | Tùy chỉnh cột (`columns`) | `GHOST / SM / SHARP` | `payroll-run-detail-btn-columns` | Mặc định `100` dòng/trang (`20/50/100/200`) | Mở `app-table-columns`, lưu thứ tự cột & cỡ trang vào URL/context | Desktop `h-8`; Mobile ẩn |
| `ACT-S10-048` | `FL12-S03` | Dòng bảng | Xem khung phải (`panel-right`) | Dòng chọn | `payroll-run-detail-btn-select-line` | Nhấp 1 dòng nhân viên | Cập nhật `?selectedId=` -> mở khung đối chiếu công & từng khoản | Desktop đầy đủ; Mobile mở Drawer |
| `ACT-S10-049` | `FL12-S04` | Context Menu dòng | Thao tác nhanh dòng (`more-vertical`) | Context Menu | `payroll-run-detail-ctx-row` | Ẩn mục thiếu quyền/kỳ khóa | `Sửa thành phần`, `Xem kiểm toán`, `Xem phiếu lương`, `Gửi lại email` | Desktop chuột phải; Mobile `>=40px` |
#### 4.8.4. Trạng thái & Responsive
- Header & Footer tổng quỹ cố định 100%, chỉ cuộn phần dòng dữ liệu; `840x700` tự chuyển khung phải thành Drawer trượt để không bóp nghẹt bảng.

### 4.9. `SCR-S10-08` — Tạm ứng & Sổ dư nợ (`FL06-S01`..`FL06-S04`)
#### 4.9.1. Thông tin chung & Wireframe
- **Mục đích:** Đăng ký tạm ứng kiểm trần tự động, phê duyệt/giải ngân, theo dõi sổ dư nợ và lịch sử cấn trừ từng kỳ.
- **Route / Quyền / BA:** `/apps/payroll/advances?tab=&q=&status=&drawer=&id=` · Phục vụ `FL06-S01`..`FL06-S04`.
```text
+------------------------------------------------------------------------------+
| [H1] Tạm ứng lương (i)                                  [+ Đăng ký tạm ứng]  |
+------------------------------------------------------------------------------+
| [Đơn tạm ứng]  [Sổ dư nợ]                                                    |
| Bảng: Nhân viên | Số tiền | Đã trừ | Còn nợ | Kỳ dự kiến | Trạng thái        |
| Footer: Tổng dư nợ | 100/trang v | < 1 >                                     |
+------------------------------------------------------------------------------+
```
#### 4.9.2. Trường / Cột / Bộ lọc
| Nhóm | Nhãn (`i18n`) | Component | Kiểu / Validation | Sort / URL | Stable `#id` |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Column | `payroll.advances.col.status` | `app-badge` | Enum `AdvanceStatus` | `?status=` | `payroll-advances-col-status` |
| Form | `payroll.advances.field.amount` | `app-sharp-input` | `<=` trần `%` thực lĩnh | Lỗi inline 1 nơi | `payroll-advances-field-amount` |
#### 4.9.3. Nút bấm & Hành động
| `ACT ID` | `OP ID` | Vị trí | Nhãn & Icon | Style | `#id` | Điều kiện | Hành vi / API / Lỗi | Desktop / Mobile |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `ACT-S10-024` | `FL06-S01` | Drawer Footer | Gửi duyệt tạm ứng (`send`) | `PRIMARY / SM / SHARP` | `payroll-advances-btn-submit` | Không vượt trần tạm ứng | `POST /advances`; vượt trần -> báo rõ hạn mức | Desktop & Mobile `>=40px` |
| `ACT-S10-025` | `FL06-S02` | Drawer Footer | Phê duyệt / Giải ngân (`check`) | `PRIMARY / SM / SHARP` | `payroll-advances-btn-decide` | Không phải người đăng ký | `POST /advances/{id}/decide` | Desktop & Mobile `>=40px` |
| `ACT-S10-026` | `FL06-S03` | Tab Strip | Sổ dư nợ (`book-open`) | Tab | `payroll-advances-btn-open-ledger` | Có quyền xem sổ nợ | `GET /advances/ledger` -> tổng dư nợ chân bảng | Desktop |
| `ACT-S10-027` | `FL06-S04` | Dòng / Context Menu | Xem lịch sử trừ nợ (`history`) | `GHOST / SM / SHARP` | `payroll-advances-btn-view-repayments` | Dòng có phát sinh cấn trừ | Mở drawer hiện từng kỳ đã trừ & phần nợ chuyển kỳ (nếu vượt thực lĩnh) | Desktop |
#### 4.9.4. Trạng thái & Responsive
- Footer luôn hiện tổng dư nợ còn lại; mobile tối ưu form gửi tạm ứng `>=40px`.

### 4.10. `SCR-S10-09` — Quản lý phiếu lương (HR) (`FL07-S01`, `FL07-S02`, `FL07-S05`)
#### 4.10.1. Thông tin chung & Wireframe
- **Mục đích:** Phát hành phiếu lương sau khi duyệt kỳ, gửi email hàng loạt bảo mật riêng từng người và chốt quá hạn phiếu chưa xác nhận.
- **Route / Quyền / BA:** `/apps/payroll/payslips?runId=&status=&q=&drawer=` · Phục vụ `FL07-S01`, `FL07-S02`, `FL07-S05`.
```text
+------------------------------------------------------------------------------+
| [H1] Quản lý phiếu lương (i)  [Chốt quá hạn] [Gửi email hàng loạt] [Sinh PL] |
+------------------------------------------------------------------------------+
| [Kỳ lương v]  [Trạng thái xác nhận v]  [Tìm NV]          [Xóa lọc] [Cột]     |
| Bảng: Nhân viên | Phiên bản | Thực lĩnh | Trạng thái email | Xác nhận | Ngày |
+------------------------------------------------------------------------------+
```
#### 4.10.2. Trường / Cột / Bộ lọc
| Nhóm | Nhãn (`i18n`) | Component | Kiểu / Validation | Sort / URL | Stable `#id` |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Filter | `payroll.payslips.filter.status` | `app-sharp-select` | Enum `PayslipStatus` | `?status=` | `payroll-payslips-filter-status` |
| Progress | `payroll.payslips.progress.email` | `app-operation-progress` | Đã gửi / Lỗi | Drawer gửi email | `payroll-payslips-progress-email` |
#### 4.10.3. Nút bấm & Hành động
| `ACT ID` | `OP ID` | Vị trí | Nhãn & Icon | Style | `#id` | Điều kiện | Hành vi / API / Lỗi | Desktop / Mobile |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `ACT-S10-028` | `FL07-S01` | Header Actions | Sinh phiếu lương (`file-plus`) | `PRIMARY / SM / SHARP` | `payroll-payslips-btn-publish` | Kỳ đã duyệt hoặc khóa | `POST /runs/{id}/publish-payslips` | Desktop `h-8`; Mobile ẩn |
| `ACT-S10-029` | `FL07-S02` | Header / Drawer Footer | Gửi email hàng loạt (`mail`) | `SECONDARY / SM / SHARP` | `payroll-payslips-btn-batch-email` | Đã bật mẫu in tài liệu | `POST /documents/payslip/{id}/batch-email` (mỗi người chỉ nhận đúng phiếu mình) | Desktop `h-8`; Mobile ẩn |
| `ACT-S10-032` | `FL07-S05` | Header / Context Menu | Chốt quá hạn (`check-circle`) | `SECONDARY / SM / SHARP` | `payroll-payslips-btn-force-close` | Quản lý nhân sự; cảnh báo nếu có phản hồi | `POST /payslips/{id}/force-close` | Desktop `h-8`; Mobile ẩn |
#### 4.10.4. Trạng thái & Responsive
- Nếu có nhân viên đang phản hồi sai lệch, hiển thị băng cảnh báo nhẹ yêu cầu kiểm tra trước khi chốt quá hạn.

### 4.11. `SCR-S10-10` — Phiếu lương của tôi (`FL07-S03`, `FL07-S04`)
#### 4.11.1. Thông tin chung & Wireframe
- **Mục đích:** Nhân viên tự tra cứu, tải PDF và xác nhận hoặc gửi phản hồi sai lệch trên chính phiếu lương của mình.
- **Route / Quyền / BA:** `/apps/payroll/my-payslips?year=&drawer=&id=` · Quyền tự xem chính chủ · Phục vụ `FL07-S03`, `FL07-S04`.
```text
+------------------------------------------------------------------------------+
| [H1] Phiếu lương của tôi (i)                              [Năm: 2026 v]      |
+------------------------------------------------------------------------------+
| Bảng: Tháng/Năm | Tổng thu nhập | Bảo hiểm | Thuế | Thực lĩnh | Trạng thái   |
| Drawer chi tiết: 3 nhóm Thu nhập / Khấu trừ / BH công ty | [Tải] [Xác nhận]  |
+------------------------------------------------------------------------------+
```
#### 4.11.2. Trường / Cột / Bộ lọc
| Nhóm | Nhãn (`i18n`) | Component | Kiểu / Validation | Sort / URL | Stable `#id` |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Column | `payroll.myPayslips.col.status` | `app-badge` | Enum `PayslipStatus` | `?year=` | `payroll-my-payslips-col-status` |
| Form | `payroll.myPayslips.field.disputeNote` | `app-sharp-textarea` | Bắt buộc khi phản hồi sai lệch | Lỗi inline 1 nơi | `payroll-my-payslips-field-dispute-note` |
#### 4.11.3. Nút bấm & Hành động
| `ACT ID` | `OP ID` | Vị trí | Nhãn & Icon | Style | `#id` | Điều kiện | Hành vi / API / Lỗi | Desktop / Mobile |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `ACT-S10-030` | `FL07-S03` | Drawer Header | Tải PDF phiếu lương (`download`) | `SECONDARY / SM / SHARP` | `payroll-my-payslips-btn-download` | Chính chủ | `POST /documents/payslip/{id}/render` (ghi nhận lượt tải bảo mật) | Desktop & Mobile `>=40px` |
| `ACT-S10-031` | `FL07-S04` | Drawer Footer | Xác nhận đúng / Phản hồi (`check`) | `PRIMARY / SM / SHARP` | `payroll-my-payslips-btn-confirm` | Phản hồi bắt buộc ghi chú | `POST /payslips/{id}/confirm` -> cập nhật ngay huy hiệu trạng thái | Desktop & Mobile `>=40px` |
#### 4.11.4. Trạng thái & Responsive
- Màn hình cá nhân cô lập tuyệt đối: mọi yêu cầu xem phiếu người khác đều bị từ chối rõ ràng.

### 4.12. `SCR-S10-11` — Phân tích khung lương & Nhóm (`FL08-S02`..`FL08-S04`)
#### 4.12.1. Thông tin chung & Wireframe
- **Mục đích:** Đánh giá công bằng lương nội bộ theo khung `PayBand`, theo dõi quỹ lương nhóm cho trưởng bộ phận và xuất báo cáo bảng tính.
- **Route / Quyền / BA:** `/apps/payroll/analytics?tab=&departmentId=&period=&drawer=` · Phục vụ `FL08-S02`..`FL08-S04`.
```text
+------------------------------------------------------------------------------+
| [H1] Phân tích & Báo cáo lương (i)                     [Xuất Excel phân tích]|
+------------------------------------------------------------------------------+
| [Khung lương & Công bằng]  [Báo cáo nhóm của tôi]                            |
| Bảng: Chức danh / Nhân viên | Thấp nhất | Chuẩn | Cao nhất | Thực tế | Tỷ lệ |
+------------------------------------------------------------------------------+
```
#### 4.12.2. Trường / Cột / Bộ lọc
| Nhóm | Nhãn (`i18n`) | Component | Kiểu / Validation | Sort / URL | Stable `#id` |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Filter | `payroll.analytics.filter.department` | `app-sharp-select` | Giới hạn theo phạm vi quyền | `?departmentId=` | `payroll-analytics-filter-department` |
| Column | `payroll.analytics.col.compaRatio` | `app-badge` | Phần trăm & cảnh báo dưới/vượt | Sort | `payroll-analytics-col-compa-ratio` |
#### 4.12.3. Nút bấm & Hành động
| `ACT ID` | `OP ID` | Vị trí | Nhãn & Icon | Style | `#id` | Điều kiện | Hành vi / API / Lỗi | Desktop / Mobile |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `ACT-S10-034` | `FL08-S02` | Tab Strip | Khung lương (`bar-chart-2`) | Tab | `payroll-analytics-btn-view-bands` | Quyền xem lương toàn đơn vị | `GET /analytics/pay-bands` -> tô nổi nhân sự dưới/vượt khung | Desktop |
| `ACT-S10-035` | `FL08-S03` | Tab Strip | Báo cáo nhóm (`users`) | Tab | `payroll-analytics-btn-view-team` | Trưởng bộ phận (phạm vi nhóm) | `GET /analytics/team` -> chặn ngoài phạm vi | Desktop & Mobile |
| `ACT-S10-036` | `FL08-S04` | Header Actions | Xuất Excel phân tích (`download`) | `SECONDARY / SM / SHARP` | `payroll-analytics-btn-export` | Quyền xuất dữ liệu | `POST /documents/analytics/{id}/render` | Desktop `h-8` |
#### 4.12.4. Trạng thái & Responsive
- Chức danh chưa có khung lương hiển thị nhắc bổ sung cấu hình gọn trên thanh trạng thái.

### 4.13. `SCR-S10-12` — Xuất kế toán, BHXH & Đồng bộ (`FL09-S01`..`FL09-S03`)
#### 4.13.1. Thông tin chung & Wireframe
- **Mục đích:** Tạo mẫu cột xuất kế toán, xuất tệp kỳ lương đã khóa, tổng hợp BHXH và theo dõi trạng thái chuyển dữ liệu sang Kế toán.
- **Route / Quyền / BA:** `/apps/payroll/exports?tab=&runId=&drawer=` · Phục vụ `FL09-S01`..`FL09-S03`.
```text
+------------------------------------------------------------------------------+
| [H1] Xuất kế toán & Bảo hiểm (i)                   [Xuất Excel] [Xuất BHXH]  |
+------------------------------------------------------------------------------+
| [Mẫu cột xuất]  [Tệp đã xuất]  [Trạng thái đồng bộ Kế toán]                  |
| Bảng: Kỳ lương | Loại tệp | Người xuất | Thời điểm | Trạng thái | Tải lại    |
+------------------------------------------------------------------------------+
```
#### 4.13.2. Trường / Cột / Bộ lọc
| Nhóm | Nhãn (`i18n`) | Component | Kiểu / Validation | Sort / URL | Stable `#id` |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Column | `payroll.exports.col.type` | `app-badge` | Enum `ExportType` | `?tab=` | `payroll-exports-col-type` |
| Form | `payroll.exports.field.columns` | `app-form-field` | Ít nhất 1 cột được chọn | Drawer | `payroll-exports-field-columns` |
#### 4.13.3. Nút bấm & Hành động
| `ACT ID` | `OP ID` | Vị trí | Nhãn & Icon | Style | `#id` | Điều kiện | Hành vi / API / Lỗi | Desktop / Mobile |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `ACT-S10-037` | `FL09-S01` | Drawer Footer | Lưu mẫu cột (`save`) | `PRIMARY / SM / SHARP` | `payroll-exports-btn-save-template` | Chọn `>=1` cột | `POST /export-templates` | Desktop `h-8` |
| `ACT-S10-038` | `FL09-S02` | Header Actions | Xuất Excel / BHXH (`download`) | `PRIMARY / SM / SHARP` | `payroll-exports-btn-export-file` | Kỳ đã khóa | `POST /runs/{id}/export` (ghi nhận lượt xuất bảo mật) | Desktop `h-8` |
| `ACT-S10-039` | `FL09-S03` | Bảng đồng bộ | Gửi lại đồng bộ (`refresh`) | `SECONDARY / SM / SHARP` | `payroll-exports-btn-retry-sync` | Trạng thái lỗi / chờ | `GET /sync/accounting`; chưa bật Kế toán -> giữ chờ an toàn | Desktop `h-8` |
#### 4.13.4. Trạng thái & Responsive
- Kỳ chưa khóa tự vô hiệu hóa nút xuất kèm giải thích ngắn qua tooltip.

### 4.14. `SCR-S10-13` — Kiểm toán nhạy cảm & Chính sách (`FL10-S01`..`FL10-S03`)
#### 4.14.1. Thông tin chung & Wireframe
- **Mục đích:** Cung cấp 4 tầng kiểm toán (phê duyệt, thay đổi số liệu, liên kết chứng từ, nhật ký xem dữ liệu) và cài đặt chính sách đơn vị.
- **Route / Quyền / BA:** `/apps/payroll/audit` & `/apps/payroll/settings?tab=policy` · Phục vụ `FL10-S01`..`FL10-S03`.
```text
+------------------------------------------------------------------------------+
| [H1] Kiểm toán & Chính sách lương (i)                                        |
+------------------------------------------------------------------------------+
| [Lịch sử duyệt]  [Thay đổi số liệu]  [Liên kết]  [Lịch sử xem dữ liệu]       |
| Bảng bất biến: Thời điểm | Người thực hiện | Thao tác | Đối tượng | Ghi chú  |
+------------------------------------------------------------------------------+
```
#### 4.14.2. Trường / Cột / Bộ lọc
| Nhóm | Nhãn (`i18n`) | Component | Kiểu / Validation | Sort / URL | Stable `#id` |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Column | `payroll.audit.col.tab` | `app-badge` | Enum `AuditTabType` | `?tab=` | `payroll-audit-col-tab` |
| Form | `payroll.settings.field.maxAdvancePct` | `app-sharp-input` | `0..100` | Tab Chính sách | `payroll-settings-field-max-advance-pct` |
| Form | `payroll.settings.field.sodRelaxed` | `app-sharp-toggle` | Bật bắt buộc lý do `>=20` ký tự | Tab Chính sách | `payroll-settings-field-sod-relaxed` |
#### 4.14.3. Nút bấm & Hành động
| `ACT ID` | `OP ID` | Vị trí | Nhãn & Icon | Style | `#id` | Điều kiện | Hành vi / API / Lỗi | Desktop / Mobile |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `ACT-S10-040` | `FL10-S01` | Drawer Tabs | Chuyển 4 thẻ kiểm toán (`shield`) | Tab | `payroll-audit-btn-switch-tab` | Quyền kiểm toán | `GET /audit/{entityType}/{entityId}` | Desktop |
| `ACT-S10-041` | `FL10-S02` | Thanh lọc nhật ký xem | Lọc nhật ký xem (`search`) | `SECONDARY / SM / SHARP` | `payroll-audit-btn-filter-access` | Quyền kiểm toán | `GET /audit/{entityType}/{entityId}` (không để lộ số tiền nhạy cảm) | Desktop `h-8` |
| `ACT-S10-042` | `FL10-S03` | Form Footer | Lưu chính sách (`save`) | `PRIMARY / SM / SHARP` | `payroll-settings-btn-save-policy` | Quản trị viên; đủ lý do nếu nới lỏng | `PUT /settings/policy` -> ghi lưu vết mức cao | Desktop `h-8` |
#### 4.14.4. Trạng thái & Responsive
- Mọi nhật ký chỉ đọc, không có nút sửa/xóa.

### 4.15. `SCR-S10-14` — Biểu mẫu, Mẫu in & Gói khởi tạo DN nhỏ (`FL11-S01`..`FL11-S03`, `FL14-S01`..`FL14-S04`)
#### 4.15.1. Thông tin chung & Wireframe
- **Mục đích:** Quản lý 5 biểu mẫu động, 5 mẫu in/email, bảng kiểm sẵn sàng khởi tạo cho doanh nghiệp nhỏ và công cụ nạp/xóa dữ liệu mẫu dùng thử tách biệt 2 lớp.
- **Route / Quyền / BA:** `/apps/payroll/settings?tab=forms/templates/starter-pack&drawer=` · Phục vụ `FL11-S01`..`FL11-S03`, `FL14-S01`..`FL14-S04`.
```text
+------------------------------------------------------------------------------+
| [H1] Cài đặt biểu mẫu & Khởi tạo nhanh (i)   [Đồng bộ thiếu] [Nạp mẫu] [Xóa] |
+------------------------------------------------------------------------------+
| [Biểu mẫu]  [Mẫu in & Email]  [Gói khởi tạo doanh nghiệp nhỏ]                |
| Bảng kiểm 6 hạng mục: Danh mục | Thành phần | Thuế/BH | Chính sách | Mẫu | QT|
+------------------------------------------------------------------------------+
```
#### 4.15.2. Trường / Cột / Bộ lọc
| Nhóm | Nhãn (`i18n`) | Component | Kiểu / Validation | Sort / URL | Stable `#id` |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Column | `payroll.settings.col.readiness` | `app-badge` | Sẵn sàng / Thiếu / Chờ đồng bộ | Tab Gói khởi tạo | `payroll-settings-col-readiness` |
| Form | `payroll.settings.field.resetConfirm` | `app-sharp-input` | Cụm xác nhận xóa mẫu | Drawer xóa | `payroll-settings-field-reset-confirm` |
#### 4.15.3. Nút bấm & Hành động
| `ACT ID` | `OP ID` | Vị trí | Nhãn & Icon | Style | `#id` | Điều kiện | Hành vi / API / Lỗi | Desktop / Mobile |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `ACT-S10-043` | `FL11-S01` | Dòng biểu mẫu | Mở thiết kế biểu mẫu (`edit`) | `SECONDARY / SM / SHARP` | `payroll-settings-btn-open-form` | Đã bật module Biểu mẫu | Điều hướng sang thiết kế biểu mẫu (khóa trường lõi) | Desktop `h-8` |
| `ACT-S10-044` | `FL11-S02` | Dòng / Drawer | Xem trước biểu mẫu (`eye`) | `GHOST / SM / SHARP` | `payroll-settings-btn-preview-form` | Luôn khả dụng | Hiển thị trường mở rộng theo đúng phiên bản lịch sử | Desktop & Mobile |
| `ACT-S10-045` | `FL11-S03` | Drawer tài liệu | Tải tệp / Gửi email (`download`) | `PRIMARY / SM / SHARP` | `payroll-settings-btn-doc-output` | Đã bật module Mẫu tài liệu | `POST /documents/{type}/{id}/render` | Desktop & Mobile |
| `ACT-S10-055` | `FL14-S01` | Tab Gói khởi tạo | Xem danh mục sẵn sàng (`check-square`) | Tab | `payroll-settings-btn-readiness` | Quản trị viên | `GET /settings/readiness` (hiển thị 6 hạng mục tự nạp) | Desktop |
| `ACT-S10-056` | `FL14-S02` | Header Actions | Đồng bộ phần thiếu (`refresh`) | `PRIMARY / SM / SHARP` | `payroll-settings-btn-bootstrap` | Quản trị viên | `POST /settings/bootstrap-defaults` (không ghi đè bản đã chỉnh) | Desktop `h-8` |
| `ACT-S10-057` | `FL14-S03` | Drawer Footer | Nạp dữ liệu mẫu (`database`) | `SECONDARY / SM / SHARP` | `payroll-settings-btn-seed-demo` | Môi trường dùng thử / kiểm thử | `POST /settings/demo-data/seed` (Công ty Minh An) | Desktop `h-8` |
| `ACT-S10-058` | `FL14-S04` | Drawer Footer | Xác nhận xóa mẫu (`trash-2`) | `DANGER / SM / SHARP` | `payroll-settings-btn-reset-demo` | Nhập đúng cụm xác nhận | `POST /settings/demo-data/reset` (chỉ xóa mẫu, giữ dữ liệu thật) | Desktop `h-8` |
#### 4.15.4. Trạng thái & Responsive
- Có băng thông báo phân biệt rõ dữ liệu mặc định cấu hình (không giao dịch giả) và dữ liệu mẫu dùng thử.

### 4.16. `SCR-S10-15` — Tiền lương Di động (`FL13-S01`..`FL13-S05`)
#### 4.16.1. Thông tin chung & Wireframe
- **Mục đích:** Tối ưu trải nghiệm nhân viên xem/tải/xác nhận phiếu lương, gửi tạm ứng và sếp duyệt nhanh trên màn hình `390x844px`.
- **Route / Quyền / BA:** `/m/payroll/{payslips,advances,approvals}` · Phục vụ `FL13-S01`..`FL13-S05`.
```text
+-----------------------------------+
| [Menu] Tiền lương                 |
+-----------------------------------+
| [Phiếu lương] [Tạm ứng] [Duyệt]   |
| Thẻ tháng 12/2026                 |
| Tổng thu nhập / BH / Thuế / Lĩnh  |
| [...]  [Xác nhận đúng / Phản hồi] |
+-----------------------------------+
```
#### 4.16.2. Trường / Cột / Bộ lọc
| Nhóm | Nhãn (`i18n`) | Component | Kiểu / Validation | Sort / URL | Stable `#id` |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Card | `payroll.mobile.card.net` | `app-detail-item` | Căn phải, chữ rõ dễ đọc | Không sort | `payroll-mobile-card-net` |
| Sheet | `payroll.mobile.sheet.actions` | `app-mobile-nav-drawer` | Chạm `>=40px` | `?sheet=actions` | `payroll-mobile-sheet-actions` |
#### 4.16.3. Nút bấm & Hành động
| `ACT ID` | `OP ID` | Vị trí | Nhãn & Icon | Style | `#id` | Điều kiện | Hành vi / API / Lỗi | Desktop / Mobile |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `ACT-S10-050` | `FL13-S01` | Thẻ phiếu lương | Mở chi tiết tháng (`chevron-right`) | Touch target `>=44px` | `payroll-mobile-btn-open-payslip` | Chính chủ | `GET /my-payslips` | Mobile `390x844` |
| `ACT-S10-051` | `FL13-S02` | Action Sheet `...` | Tải / Chia sẻ PDF (`share-2`) | Touch target `>=44px` | `payroll-mobile-btn-share-pdf` | Chính chủ | `POST /documents/payslip/{id}/render` | Mobile `390x844` |
| `ACT-S10-052` | `FL13-S03` | Thanh đáy chi tiết | Xác nhận / Phản hồi (`check`) | `PRIMARY / MD / SHARP` | `payroll-mobile-btn-confirm` | Phản hồi cần ghi chú | `POST /payslips/{id}/confirm` | Mobile `390x844` |
| `ACT-S10-053` | `FL13-S04` | Form di động | Gửi tạm ứng (`send`) | `PRIMARY / MD / SHARP` | `payroll-mobile-btn-submit-advance` | Kiểm trần tự động | `POST /advances` | Mobile `390x844` |
| `ACT-S10-054` | `FL13-S05` | Thẻ chờ duyệt | Duyệt / Từ chối (`check`) | `PRIMARY / MD / SHARP` | `payroll-mobile-btn-decide` | Không tự duyệt | `POST /decide` tương ứng | Mobile `390x844` |
#### 4.16.4. Trạng thái & Responsive
- Kiểm chứng `390x844px` và `911x433px`: `overflow = 0`, 100% nút `>=40x40px`, safe-area padding đầy đủ, menu ẩn mặc định mở dạng off-canvas.

---

## 5. Tổng Hợp Stable Element ID Inventory, Từ Điển i18n, Static Cache & Viewport Matrix

### 5.1. Quy tắc ID & nhóm từ điển `vi.json` / `en.json`
- Prefix `payroll-<screen>-<element>[-<key>]` (ASCII `kebab-case`, duy nhất trong cùng DOM; shared component dùng `hostId`/`titleId`/`inputId`/`buttonId`/`panelId`).
- Bắt buộc ánh xạ qua từ điển (0 mã enum thô, 0 UUID, 0 boolean `true/false`): `ComponentType`, `CalcMode`, `StructureStatus`, `DecisionStatus`, `InsuranceType`, `RunType`, `RunStatus`, `PeriodInputSource`, `AdvanceStatus`, `PayslipStatus`, `ExportType`, `AuditTabType`, và toàn bộ `PAYROLL_*` error codes.

### 5.2. Chính sách Static Cache & Kiểm Chứng `served == local`
| Tài nguyên | `Cache-Control` | Ghi chú |
| :--- | :--- | :--- |
| `/index.html`, SPA fallback/deep link | `no-cache` | Nhận ngay mã phiên bản build mới |
| Asset root có hash (`main-*.js`, ...) | `public, max-age=31536000, immutable` | Đổi hash mỗi bản build |
| `/modules/payroll/**` (không hash) | `no-cache` | `styles.css?v=<build-token>` khớp meta `openerp-build-token` |

### 5.3. Ma trận Viewport kiểm chứng
- Desktop: `1440x1000`, `1366x768`; Rail/Tablet: `840x700`; Mobile: `390x844`; Low viewport: `911x433`.
- QA phải thực hiện **Dual-Mode Browser Testing**, 0 `console.error`, `overflow = 0`, không viết `.spec.ts`.

---

## 6. Checklist Cổng Review Điểm 2 (SA Screen & Button Gate)

- [x] Bảng ánh xạ Phần 2 phủ **100% (58/58)** `FL01-S01`..`FL14-S04` từ `ANL-S10-001` v1.0 (0 thiếu, 0 mồ côi).
- [x] Đủ **16 màn hình (`SCR-S10-00`..`SCR-S10-15`)** kèm Wireframe, trường/cột/filter, bảng nút bấm (`ACT-S10-001`..`ACT-S10-058`, `#id`, quyền, API, lỗi, Desktop/Mobile) và trạng thái Loading/Empty/Error/Responsive.
- [x] 100% component dùng thật từ `@shared/components/index.ts`; 0 Modal popup thay thế được; 0 emoji Unicode; 0 từ kỹ thuật trong copy người dùng cuối.
- [x] Đủ quy chuẩn Sprint 13/14 (1 `<h1>`, alignment `32±1px`/`>=40px`, Context Continuity, URL state, static cache, viewport matrix).
- [ ] **Chờ Chủ dự án duyệt Điểm Review 2** trước khi tách `07_items/` và lập trình.

---

## 7. Lịch Sử Phiên Bản

| Phiên bản | Ngày | Thay đổi | Người thực hiện / Trạng thái review |
| :--- | :--- | :--- | :--- |
| `0.1` | `2026-12-28` | Khởi tạo theo `SA_UI_DESIGN_TEMPLATE.md` (**Điểm Review 2**): **16 màn hình (`SCR-S10-00`..`SCR-S10-15`)**, **58/58 ánh xạ 1-1 (`ACT-S10-001`..`ACT-S10-058`)** | `sdlc-architect` (PM thực hiện tuần tự) / Draft — Self-reviewed; Pending Owner Review |
