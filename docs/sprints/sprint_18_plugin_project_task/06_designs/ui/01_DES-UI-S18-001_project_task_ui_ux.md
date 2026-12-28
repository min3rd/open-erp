# [DES-UI-S18-001] Thiết Kế Chi Tiết Từng Màn Hình & Từng Nút Bấm — Dự Án, Việc Hàng Ngày & Liên Thông KPI (`project-task`)

> **Điểm Review 2 của Chủ dự án / Khách hàng:** Tài liệu này được chuẩn hóa theo [SA_UI_DESIGN_TEMPLATE.md](../../../../system/templates/SA_UI_DESIGN_TEMPLATE.md). Toàn bộ **20 màn hình/khung (`SCR-S18-00`..`SCR-S18-19`)** và **77 hành động/nút bấm (`ACT-S18-001`..`ACT-S18-077`)** được ánh xạ **1-1** với **77 bước thao tác (`FL01-S01`..`FL16-S04`)** tại [ANL-S18-001](../../02_analysis/01_ANL-S18-001_project_task_kpi_workflows.md) (`v1.0` — **Điểm Review 1**).

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `DES-UI-S18-001` / Thiết kế UI/UX màn hình & nút bấm (SA — Điểm Review 2) / Sprint 18 (`sprint_18_plugin_project_task`) |
| Trạng thái / phiên bản / cập nhật | Draft / Self-reviewed — Pending Owner Review / `0.1` / `2026-12-28` |
| Owner / reviewer | `sdlc-architect` (PM thực hiện tuần tự) / Self-reviewed; Pending Owner & Independent Review |
| Đầu vào | [ANL-S18-001](../../02_analysis/01_ANL-S18-001_project_task_kpi_workflows.md) (v1.0 — Điểm Review 1), [CONF-S18-001](../../04_confirmation/01_CONF-S18-001_sprint_18_scope_and_ac.md) (v1.0 + Delta v1.1), [DES-API-S18-001](../api/01_DES-API-S18-001_project_task_api_design.md) (v0.1), [ui_ux_standards.md](../../../../../.agents/rules/ui_ux_standards.md) §1–§13 |
| Đọc trước / đọc tiếp | Đọc trước: [ANL-S18-001](../../02_analysis/01_ANL-S18-001_project_task_kpi_workflows.md) -> [DES-API-S18-001](../api/01_DES-API-S18-001_project_task_api_design.md) / Đọc tiếp: [TRACE-S18-001](../01_TRACE-S18-001_requirements_traceability.md) |

---

## 1. Bất Biến UI/UX & Kiến Trúc Frontend Bắt Buộc

- **Đóng gói same-origin (`@shared/module-host`):** `/modules/project-task/main.js`, `/modules/project-task/styles.css?v=<build-token>`, `/modules/project-task/i18n/{vi,en}.json`; gọi trực tiếp `/api/v1/project-task/**` qua `@shared` (`ApiService`/`HttpClient`, cấm `fetch()`).
- **High-Density & Sharp + Anti-Modal + Route-Driven State:** `text-xs`/`text-sm`, `rounded-none`/`rounded-sm`, Split-View (`My Day`, `List + Detail`, `Backlog`), Stacked Drawers (`?drawer=kpi-evidence`, `?drawer=audit`, `?drawer=doc-output`); đồng bộ 2 chiều tab/view/filter/sort/page/size/columns/drawer lên URL.
- **Chuẩn Sprint 13/14 (`ui_ux_standards.md` §7–§13):** 1 `<h1>`/màn (`app-page-header`) + tối đa 1 `app-info-tooltip`; copy thuần nghiệp vụ (`vi`/`en` 100%, Zero-Emoji); `app-filter-toolbar`/`app-filter-field` (`32±1px` desktop, `>= 40px` mobile); `app-table` cố định Header/Footer mặc định `100` dòng/trang (`20/50/100/200`) + `app-table-columns` + `ContextMenuService`; Context Continuity `openerp.ctx.v1.project-task.<tenantId>.<userId>`; Stable ID `project-task-<screen>-<element>[-<key>]`; **0 file `.spec.ts`**.

---

## 2. Bảng Ánh Xạ 1-1 BA -> SA (`Master Map: 77/77 Thao Tác`)

| Mã BA (`OP ID`) | Tóm tắt thao tác BA | Màn hình (`SCR ID`) | Route / Query URL | Mã nút (`ACT ID`) | Nhãn & Vị trí | Stable Element `#id` | API / Event gọi | Nền tảng & AC |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL01-S01` | Tạo/sửa `Project Templates` | `SCR-S18-03` | `/apps/project-task/config?tab=templates` | `ACT-S18-001` | Tạo mẫu dự án (Header) | `project-task-cfg-btn-template` | `POST /templates` | Desktop · `AC-01` |
| `FL01-S02` | Tạo/sửa `Trackers` | `SCR-S18-03` | `/apps/project-task/config?tab=trackers` | `ACT-S18-002` | Thêm loại việc (Header) | `project-task-cfg-btn-tracker` | `POST /trackers` | Desktop · `AC-01` |
| `FL01-S03` | Cấu hình Workflow Jira & xuất bản | `SCR-S18-03` | `/apps/project-task/config?tab=workflows` | `ACT-S18-003` | Xuất bản quy trình (Footer) | `project-task-cfg-btn-wf-publish` | `PUT /workflows/{id}/publish` | Desktop · `AC-04` |
| `FL01-S04` | Cấu hình Ma trận `Role x Tracker x Status` | `SCR-S18-03` | `/apps/project-task/config?tab=matrix` | `ACT-S18-004` | Lưu ma trận trường (Footer) | `project-task-cfg-btn-matrix` | `PUT /field-matrix` | Desktop · `AC-05` |
| `FL01-S05` | Cấu hình Định mức Trọng số Chuẩn | `SCR-S18-03` | `/apps/project-task/config?tab=weights` | `ACT-S18-005` | Lưu trọng số (Header/Row) | `project-task-cfg-btn-weight` | `POST /weights` | Desktop · `AC-18` |
| `FL02-S01` | Tạo `Project Workspace` & Sub-project | `SCR-S18-02` | `/apps/project-task/containers?drawer=project` | `ACT-S18-006` | Tạo dự án (Header) | `project-task-cont-btn-create` | `POST /containers` | Desktop · `AC-01`, `AC-02` |
| `FL02-S02` | Tự sinh dự án từ `crm.contract.won` | `SCR-S18-02` | `/apps/project-task/containers?source=crm` | `ACT-S18-007` | Huy hiệu từ hợp đồng (Row) | `project-task-cont-crm-badge` | Outbox `crm.contract.won` | Hệ thống · `AC-12` |
| `FL02-S03` | Tạo `Department Routine Stream` | `SCR-S18-02` | `/apps/project-task/containers?tab=streams` | `ACT-S18-008` | Tạo luồng phòng ban (Header) | `project-task-cont-btn-stream` | `POST /containers` | Desktop · `AC-27` |
| `FL02-S04` | Điền & gửi duyệt `Project Charter` | `SCR-S18-02` | `/apps/project-task/containers/:id?tab=charter` | `ACT-S18-009` | Gửi duyệt Charter (Footer) | `project-task-charter-btn-submit` | `PUT /containers/{id}/charter` | Desktop · `AC-03` |
| `FL02-S05` | Xuất PDF `Project Charter` (`S16`) | `SCR-S18-02` | `?drawer=doc-output&entity=CHARTER` | `ACT-S18-010` | Xuất PDF Charter (Header) | `project-task-charter-btn-pdf` | `POST /documents/CHARTER/{id}/render` | Desktop · `AC-13` |
| `FL03-S01` | Phân rã WBS & `Shared Milestone` | `SCR-S18-04` | `/apps/project-task/projects/:id/wbs` | `ACT-S18-011` | Thêm WBS / Cột mốc (Header) | `project-task-wbs-btn-add` | `POST /containers/{id}/milestones` | Desktop · `AC-02` |
| `FL03-S02` | Tạo phụ thuộc Gantt & chặn vòng lặp | `SCR-S18-05` | `/apps/project-task/projects/:id/gantt` | `ACT-S18-012` | Tạo liên kết phụ thuộc | `project-task-gantt-btn-link` | `POST /work-items/{id}/relations` | Desktop · `AC-07` |
| `FL03-S03` | Hiện `Critical Path` & cuộn `% Done` | `SCR-S18-05` | `/apps/project-task/projects/:id/gantt` | `ACT-S18-013` | Bật đường găng (Toolbar) | `project-task-gantt-btn-critical` | `GET /containers/{id}/gantt` | Desktop · `AC-07` |
| `FL03-S04` | Xem trước & áp dụng dời lịch dây chuyền | `SCR-S18-05` | `/apps/project-task/projects/:id/gantt?drawer=impact` | `ACT-S18-014` | Áp dụng dời lịch (Footer) | `project-task-gantt-btn-reschedule` | `POST /gantt/apply-reschedule` | Desktop · `AC-07` |
| `FL03-S05` | Chốt kế hoạch gốc (`Lock Baseline`) | `SCR-S18-04` | `/apps/project-task/projects/:id/wbs` | `ACT-S18-015` | Chốt Baseline (Header) | `project-task-wbs-btn-lock` | `POST /containers/{id}/baseline/lock` | Desktop · `AC-06` |
| `FL03-S06` | Nộp & duyệt `Baseline Change Request` | `SCR-S18-04` | `?drawer=baseline-cr` | `ACT-S18-016` | Duyệt đổi Baseline (Footer) | `project-task-bcr-btn-decide` | `POST /baseline-cr/{id}/decide` | Desktop · `AC-06` |
| `FL04-S01` | Sắp xếp ưu tiên `Product Backlog` | `SCR-S18-06` | `/apps/project-task/projects/:id/backlog` | `ACT-S18-017` | Lưu thứ tự ưu tiên | `project-task-bkl-btn-rank` | `PUT /work-items/{id}` | Desktop · `AC-08` |
| `FL04-S02` | Lập `Sprint` đối chiếu `Capacity S09` | `SCR-S18-06` | `/apps/project-task/projects/:id/backlog` | `ACT-S18-018` | Tạo Sprint (Header) | `project-task-spr-btn-create` | `POST /containers/{id}/sprints` | Desktop · `AC-08`, `AC-09` |
| `FL04-S03` | Bắt đầu Sprint (`Commitment Baseline`) | `SCR-S18-06` | `/apps/project-task/projects/:id/backlog` | `ACT-S18-019` | Bắt đầu Sprint (Sprint Bar) | `project-task-spr-btn-start` | `POST /sprints/{id}/start` | Desktop · `AC-08` |
| `FL04-S04` | Kéo thả `Kanban` (`WIP Limit` & `Churn`) | `SCR-S18-07` | `/apps/project-task/projects/:id/board` | `ACT-S18-020` | Chuyển cột thẻ Kanban | `project-task-board-card-move` | `POST /work-items/{id}/transition` | Desktop · `AC-08` |
| `FL04-S05` | Hoàn tất Sprint & xem `Burndown/Velocity` | `SCR-S18-06` | `/apps/project-task/projects/:id/backlog?tab=reports` | `ACT-S18-021` | Hoàn tất Sprint (Sprint Bar) | `project-task-spr-btn-complete` | `POST /sprints/{id}/complete` | Desktop · `AC-08` |
| `FL05-S01` | Bắt đầu việc (`Start Progress`) | `SCR-S18-09` | `/apps/project-task/items/:key` | `ACT-S18-022` | Bắt đầu làm (Header) | `project-task-item-btn-start` | `POST /work-items/{id}/transition` | Desktop · `AC-04`, `AC-05` |
| `FL05-S02` | Báo `WAITING_BLOCKED` & miễn trừ trễ | `SCR-S18-09` | `/apps/project-task/items/:key?drawer=blocker` | `ACT-S18-023` | Báo tắc nghẽn (Header) | `project-task-item-btn-block` | `POST /work-items/{id}/blocker` | Desktop · `AC-04` |
| `FL05-S03` | Checklist `DoD 100%` & gửi `IN_REVIEW` | `SCR-S18-09` | `/apps/project-task/items/:key` | `ACT-S18-024` | Gửi nghiệm thu (Header) | `project-task-item-btn-review` | `POST /work-items/{id}/transition` | Desktop · `AC-04`, `AC-18` |
| `FL05-S04` | Nghiệm thu độc lập (`SoD`) chấm `Q_i` | `SCR-S18-09` | `/apps/project-task/items/:key` | `ACT-S18-025` | Xác nhận đạt (Footer) | `project-task-item-btn-accept` | `POST /work-items/{id}/accept` | Desktop · `AC-16`, `AC-18` |
| `FL05-S05` | Trả lại `REOPENED` & liên kết Bug | `SCR-S18-09` | `/apps/project-task/items/:key?drawer=reopen` | `ACT-S18-026` | Trả lại sửa (Footer) | `project-task-item-btn-reopen` | `POST /work-items/{id}/reopen` | Desktop · `AC-19` |
| `FL05-S06` | Đóng Hủy / Trùng lặp (`Resolution`) | `SCR-S18-09` | `/apps/project-task/items/:key?drawer=cancel` | `ACT-S18-027` | Đóng hủy / trùng (Ctx) | `project-task-item-ctx-cancel` | `POST /work-items/{id}/transition` | Desktop · `AC-04`, `AC-17` |
| `FL06-S01` | Xem `My Day` & ghim `Morning Focus` | `SCR-S18-01` | `/apps/project-task/my-day` | `ACT-S18-028` | Ghim ưu tiên (Row) | `project-task-myday-btn-pin` | `GET /my-day` | Desktop · `AC-27` |
| `FL06-S02` | Giao việc nhanh 1 chạm (`Quick Dispatch`) | `SCR-S18-01` | `/apps/project-task/my-day?drawer=dispatch` | `ACT-S18-029` | Giao việc nhanh (Header) | `project-task-myday-btn-dispatch` | `POST /work-items/quick-dispatch` | Desktop · `AC-27` |
| `FL06-S03` | Phối hợp liên phòng ban & `CSAT` | `SCR-S18-01` | `/apps/project-task/my-day?tab=inter-dept` | `ACT-S18-030` | Đánh giá CSAT (Row/Drawer) | `project-task-myday-btn-csat` | `POST /work-items/{id}/csat` | Desktop · `AC-27` |
| `FL06-S04` | Bàn giao Ca (`Shift Handover`) | `SCR-S18-01` | `/apps/project-task/my-day?drawer=handover` | `ACT-S18-031` | Bàn giao ca sau (Ctx/Footer) | `project-task-myday-btn-handover` | `POST /handover` | Desktop · `AC-29` |
| `FL06-S05` | Tự động thế chỗ khi nghỉ phép (`S09`) | `SCR-S18-01` | `/apps/project-task/my-day?tab=substituted` | `ACT-S18-032` | Huy hiệu làm thay (Card) | `project-task-myday-sub-badge` | Scheduler `MorningSubstitutionJob` | Hệ thống · `AC-30` |
| `FL07-S01` | Tạo mẫu 4 mô hình lặp lại | `SCR-S18-10` | `/apps/project-task/routines?drawer=create` | `ACT-S18-033` | Tạo mẫu việc lặp (Header) | `project-task-rtpl-btn-create` | `POST /recurring-templates` | Desktop · `AC-14`, `AC-28` |
| `FL07-S02` | Cấu hình `Backup Assignee Matrix` | `SCR-S18-10` | `/apps/project-task/routines?drawer=backups` | `ACT-S18-034` | Lưu người làm thay (Footer) | `project-task-rtpl-btn-backup` | `PUT /recurring-templates/{id}/backups` | Desktop · `AC-30` |
| `FL07-S03` | Thực thi & nộp `Daily Shift Runbook` | `SCR-S18-11` | `/apps/project-task/runbooks` | `ACT-S18-035` | Nộp phiếu ca (Footer) | `project-task-rbk-btn-submit` | `POST /runbooks/{id}/submit` | Desktop · `AC-29` |
| `FL07-S04` | Tự khóa quá hạn (`Auto-Expire`) | `SCR-S18-11` | `/apps/project-task/runbooks?status=missed` | `ACT-S18-036` | Huy hiệu bỏ lỡ kỳ (Row) | `project-task-rbk-missed-badge` | Scheduler `AutoExpireRunbookJob` | Hệ thống · `AC-31` |
| `FL07-S05` | Duyệt gộp tuần & `Spot-Check 10–20%` | `SCR-S18-12` | `/apps/project-task/weekly-signoffs` | `ACT-S18-037` | Duyệt gộp / Phạt mẫu (Footer) | `project-task-wk-btn-approve` | `POST /weekly-signoffs/{id}/approve-batch` | Desktop · `AC-31` |
| `FL08-S01` | Cấu hình `SLA Policy` theo lịch `S09` | `SCR-S18-13` | `/apps/project-task/service-desk?tab=sla` | `ACT-S18-038` | Lưu chính sách SLA (Header) | `project-task-sla-btn-policy` | `POST /sla-policies` | Desktop · `AC-15` |
| `FL08-S02` | Gửi `Ticket` từ Portal (`form`) | `SCR-S18-13` | `/apps/project-task/service-desk?drawer=ticket` | `ACT-S18-039` | Tạo yêu cầu (Header) | `project-task-sla-btn-create` | `POST /tickets` | Desktop · `AC-15` |
| `FL08-S03` | Tạm dừng SLA & cảnh báo `75/90/100%` | `SCR-S18-13` | `/apps/project-task/service-desk` | `ACT-S18-040` | Chờ phản hồi / Dừng SLA | `project-task-sla-btn-pause` | `POST /work-items/{id}/transition` | Desktop · `AC-15` |
| `FL08-S04` | Báo cáo `SLA Compliance (KPI-WRK-05)` | `SCR-S18-13` | `/apps/project-task/service-desk?tab=report` | `ACT-S18-041` | Chuyển thẻ báo cáo SLA | `project-task-sla-tab-report` | `GET /reports/sla` | Desktop · `AC-15` |
| `FL09-S01` | Xem `Workload Heatmap` (`S09`) | `SCR-S18-14` | `/apps/project-task/workload` | `ACT-S18-042` | Lọc tuần / phòng ban (Toolbar) | `project-task-wl-filter-range` | `GET /workload/heatmap` | Desktop · `AC-09` |
| `FL09-S02` | Kéo thả cân bằng tải nguồn lực | `SCR-S18-14` | `/apps/project-task/workload` | `ACT-S18-043` | Lưu điều phối (Header) | `project-task-wl-btn-reassign` | `POST /workload/reassign` | Desktop · `AC-09` |
| `FL09-S03` | `Live Timer` / Log `Worklog` đối soát `S09` | `SCR-S18-15` | `/apps/project-task/timesheets` | `ACT-S18-044` | Ghi giờ công (Header) | `project-task-ts-btn-log` | `POST /time-entries` | Desktop · `AC-10` |
| `FL09-S04` | Khóa kỳ `Timesheet` đẩy `S10/S17` | `SCR-S18-15` | `/apps/project-task/timesheets?tab=close` | `ACT-S18-045` | Khóa kỳ giờ công (Footer) | `project-task-ts-btn-lock` | `POST /time-entries/lock-period` | Desktop · `AC-11` |
| `FL10-S01` | Quản trị `RAID Log` dự án | `SCR-S18-16` | `/apps/project-task/projects/:id/raid` | `ACT-S18-046` | Thêm mục RAID (Header) | `project-task-raid-btn-create` | `POST /raid` | Desktop · `AC-12` |
| `FL10-S02` | Tạo `PR` mua sắm gắn `project_id` (`S15`) | `SCR-S18-16` | `/apps/project-task/projects/:id/raid?drawer=pr` | `ACT-S18-047` | Gửi sang Mua hàng (Header) | `project-task-raid-btn-pr` | `POST /containers/{id}/purchasing-pr` | Desktop · `AC-12` |
| `FL10-S03` | Nghiệm thu `Billing Milestone` | `SCR-S18-16` | `/apps/project-task/projects/:id/raid?tab=ms` | `ACT-S18-048` | Nghiệm thu cột mốc (Row) | `project-task-ms-btn-accept` | `POST /milestones/{id}/accept` | Desktop · `AC-12`, `AC-13` |
| `FL10-S04` | Xem `PM Cockpit` 5 chỉ số (`PM-01..05`) | `SCR-S18-00` | `/apps/project-task/home` | `ACT-S18-049` | Lọc dự án / kỳ (Toolbar) | `project-task-home-filter-period` | `GET /overview` | Desktop · `AC-01` |
| `FL10-S05` | Xuất Báo cáo Tiến độ Tuần/Tháng (`S16`) | `SCR-S18-16` | `?drawer=doc-output&entity=STATUS_REPORT` | `ACT-S18-050` | Xuất báo cáo tiến độ (Header) | `project-task-rep-btn-export` | `POST /documents/STATUS_REPORT/{id}/render` | Desktop · `AC-13` |
| `FL11-S01` | Ánh xạ 7 công thức & `KPI Source Mix` | `SCR-S18-17` | `/apps/project-task/kpi?tab=config` | `ACT-S18-051` | Lưu ánh xạ KPI (Footer) | `project-task-kpi-btn-map` | `PUT /kpi/mappings` | Desktop · `AC-32` |
| `FL11-S02` | Chạy tính thử & rà soát `Overdue Cutoff` | `SCR-S18-17` | `/apps/project-task/kpi?tab=preview` | `ACT-S18-052` | Tính thử KPI (Header) | `project-task-kpi-btn-preview` | `POST /kpi/preview` | Desktop · `AC-17`, `AC-18`, `AC-19` |
| `FL11-S03` | Đóng băng `TaskKpiLedgerSnapshot` | `SCR-S18-17` | `/apps/project-task/kpi?tab=preview` | `ACT-S18-053` | Đóng băng Snapshot (Footer) | `project-task-kpi-btn-freeze` | `POST /kpi/freeze` | Desktop · `AC-20` |
| `FL11-S04` | Đẩy outbox sang `kpi` (S11) | `SCR-S18-17` | `/apps/project-task/kpi?tab=sync` | `ACT-S18-054` | Đồng bộ KPI S11 (Header) | `project-task-kpi-btn-sync` | `POST /kpi/sync` | Desktop · `AC-20` |
| `FL11-S05` | Xem `?drawer=kpi-evidence` & xuất phiếu | `SCR-S18-17` | `/apps/project-task/kpi?drawer=kpi-evidence` | `ACT-S18-055` | Xem minh chứng / Xuất phiếu | `project-task-kpi-btn-evidence` | `GET /kpi/snapshots/{id}/evidence` | Desktop · `AC-20` |
| `FL11-S06` | Điều chỉnh `Post-Period Reopen` | `SCR-S18-17` | `/apps/project-task/kpi?tab=adjustments` | `ACT-S18-056` | Thẻ điều chỉnh kỳ sau (Tab) | `project-task-kpi-tab-adjust` | `GET /kpi/adjustments` | Desktop · `AC-21` |
| `FL12-S01` | Tạo & bật `No-Code Automation Rule` | `SCR-S18-18` | `/settings/apps/project-task?section=auto` | `ACT-S18-057` | Tạo quy tắc (Header) | `project-task-auto-btn-create` | `POST /automation-rules` | Desktop · `AC-22` |
| `FL12-S02` | Giám sát log thực thi Automation | `SCR-S18-18` | `/settings/apps/project-task?section=auto-log` | `ACT-S18-058` | Làm mới nhật ký (Toolbar) | `project-task-auto-btn-logs` | `GET /automation-logs` | Desktop · `AC-22` |
| `FL12-S03` | Mở Ngăn Kiểm toán 4 tầng (`?drawer=audit`) | `SCR-S18-18` | `?drawer=audit&entity=<t>&id=<id>` | `ACT-S18-059` | Lịch sử & Kiểm toán (Header) | `project-task-audit-btn-open` | `GET /audit/{entityType}/{entityId}` | Desktop · `AC-22` |
| `FL12-S04` | Lưu chính sách Tenant & cờ `SoD` | `SCR-S18-18` | `/settings/apps/project-task?section=policy` | `ACT-S18-060` | Lưu cấu hình (Footer) | `project-task-set-btn-save` | `PUT /settings/policy` | Desktop · `AC-24`, `AC-35` |
| `FL13-S01` | Mở thiết kế biểu mẫu 3 tầng (`form`) | `SCR-S18-18` | `/settings/apps/project-task?section=forms` | `ACT-S18-061` | Mở thiết kế biểu mẫu (Row) | `project-task-set-btn-form` | Route `/apps/form` | Desktop · `AC-03` |
| `FL13-S02` | Render đúng `form_version` lịch sử | `SCR-S18-18` | Mọi ngăn chi tiết có `form_version` | `ACT-S18-062` | Vùng trường mở rộng | `project-task-form-dynamic-host` | `FormDefinitionQueryApi` | Desktop & Mobile · `AC-03` |
| `FL13-S03` | Mở Ngăn xuất/email (`doc-output` S16) | `SCR-S18-18` | `?drawer=doc-output&entity=<t>&id=<id>` | `ACT-S18-063` | Tải tệp / Gửi email (Footer) | `project-task-docout-btn-export` | `POST /documents/{type}/{id}/render` | Desktop & Mobile · `AC-13` |
| `FL14-S01` | Lọc nâng cao JQL & lưu `Saved Views` | `SCR-S18-08` | `/apps/project-task/items` | `ACT-S18-064` | Lưu bộ lọc (Toolbar) | `project-task-list-btn-save-view` | `POST /saved-views` | Desktop · `AC-24` |
| `FL14-S02` | Tùy chỉnh cột & `100` dòng/trang | `SCR-S18-08` | `/apps/project-task/items` | `ACT-S18-065` | Tùy chỉnh cột (Toolbar) | `project-task-list-btn-columns` | `GET /work-items` | Desktop · `AC-23` |
| `FL14-S03` | Sửa hàng loạt (`Bulk Edit`) | `SCR-S18-08` | `/apps/project-task/items?drawer=bulk` | `ACT-S18-066` | Sửa hàng loạt (Bulk Bar) | `project-task-list-btn-bulk` | `POST /work-items/bulk-edit` | Desktop · `AC-05`, `AC-23` |
| `FL14-S04` | Thao tác `Context Menu` chuột phải | `SCR-S18-08` | `/apps/project-task/items` | `ACT-S18-067` | Menu ngữ cảnh dòng | `project-task-list-ctx-menu` | `ContextMenuService` | Desktop · `AC-23` |
| `FL15-S01` | Mobile: xem `My Day` | `SCR-S18-19` | `/apps/project-task/mobile/my-day` | `ACT-S18-068` | Làm mới việc hôm nay | `project-task-m-myday-btn-refresh` | `GET /my-day` | Mobile · `AC-25` |
| `FL15-S02` | Mobile: `Runbook` & chụp ảnh camera | `SCR-S18-19` | `/apps/project-task/mobile/runbook` | `ACT-S18-069` | Nộp phiếu ca | `project-task-m-rbk-btn-submit` | `POST /runbooks/{id}/submit` | Mobile · `AC-25`, `AC-29` |
| `FL15-S03` | Mobile: `Quick Dispatch` 1 chạm | `SCR-S18-19` | `/apps/project-task/mobile/dispatch` | `ACT-S18-070` | Giao việc nhanh | `project-task-m-dsp-btn-send` | `POST /work-items/quick-dispatch` | Mobile · `AC-25` |
| `FL15-S04` | Mobile: `Timer` & `Shift Handover` | `SCR-S18-19` | `/apps/project-task/mobile/timer` | `ACT-S18-071` | Bật Timer / Bàn giao ca | `project-task-m-tmr-btn-toggle` | `POST /time-entries` · `/handover` | Mobile · `AC-25` |
| `FL15-S05` | Mobile: duyệt nhanh (`CR/Batch/Accept`) | `SCR-S18-19` | `/apps/project-task/mobile/approvals` | `ACT-S18-072` | Duyệt / Từ chối | `project-task-m-apr-btn-approve` | `POST /{doc}/{id}/decide` | Mobile · `AC-25` |
| `FL15-S06` | Mobile: Action Sheet `My KPI` & PDF | `SCR-S18-19` | Action Sheet `...` | `ACT-S18-073` | Xem KPI / Chia sẻ PDF | `project-task-m-sheet-btn-kpi` | `GET /kpi/snapshots/{id}/evidence` | Mobile · `AC-25` |
| `FL16-S01` | Tự động bootstrap Lớp A khi bật module | `SCR-S18-18` | `/settings/apps/project-task?section=starter` | `ACT-S18-074` | Huy hiệu sẵn sàng (Checklist) | `project-task-starter-auto-status` | `GET /settings/readiness` | Hệ thống · `AC-33..35` |
| `FL16-S02` | Đồng bộ cấu hình mặc định còn thiếu | `SCR-S18-18` | `/settings/apps/project-task?section=starter` | `ACT-S18-075` | Đồng bộ còn thiếu (Header) | `project-task-set-btn-sync` | `POST /settings/bootstrap-defaults` | Desktop · `AC-33..35` |
| `FL16-S03` | Nạp dữ liệu mẫu Công ty Minh An (Lớp B) | `SCR-S18-18` | `/settings/apps/project-task?drawer=seed` | `ACT-S18-076` | Nạp dữ liệu mẫu (Footer) | `project-task-set-btn-seed` | `POST /settings/demo-data/seed` | Desktop · `AC-36` |
| `FL16-S04` | Xóa sạch dữ liệu mẫu `DEMO` (giữ thật) | `SCR-S18-18` | `/settings/apps/project-task?drawer=reset` | `ACT-S18-077` | Xóa sạch dữ liệu mẫu (Footer) | `project-task-set-btn-reset` | `POST /settings/demo-data/reset` | Desktop · `AC-36` |

---

## 3. Danh Mục Màn Hình, Route Canonical, Alias Matrix & Context Continuity

### 3.1. Danh mục 20 màn hình (`SCR-S18-00` – `SCR-S18-19`)
| Mã SCR | Tên màn hình | Loại | Route canonical | Root ID (`hostId`) | Title key (`<h1>`) |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `SCR-S18-00` | Tổng quan Dự án (`PM Cockpit`) | Page | `/apps/project-task/home` | `project-task-home-root` | `projectTask.home.title` |
| `SCR-S18-01` | Việc hôm nay (`My Day`) & Giao nhanh | Split-View | `/apps/project-task/my-day` | `project-task-myday-root` | `projectTask.myday.title` |
| `SCR-S18-02` | Dự án & Luồng Phòng ban | Page + Tabs | `/apps/project-task/containers` | `project-task-cont-root` | `projectTask.cont.title` |
| `SCR-S18-03` | Templates, `Tracker`, `Workflow` & Matrix | Page + Tabs | `/apps/project-task/config` | `project-task-cfg-root` | `projectTask.cfg.title` |
| `SCR-S18-04` | WBS, `Milestones` & `Baseline` | Page + Drawer | `/apps/project-task/projects/:id/wbs` | `project-task-wbs-root` | `projectTask.wbs.title` |
| `SCR-S18-05` | Biểu đồ Gantt (`Critical Path`) | Timeline | `/apps/project-task/projects/:id/gantt` | `project-task-gantt-root` | `projectTask.gantt.title` |
| `SCR-S18-06` | `Backlog` & `Sprint Planning` | Split-View | `/apps/project-task/projects/:id/backlog` | `project-task-bkl-root` | `projectTask.bkl.title` |
| `SCR-S18-07` | Bảng `Kanban` (`WIP Limit`) | Board | `/apps/project-task/projects/:id/board` | `project-task-board-root` | `projectTask.board.title` |
| `SCR-S18-08` | Danh sách Công việc (`JQL` / `Table`) | Page + Drawers | `/apps/project-task/items` | `project-task-list-root` | `projectTask.list.title` |
| `SCR-S18-09` | Chi tiết Công việc & Nghiệm thu `SoD` | Nested / Split | `/apps/project-task/items/:key` | `project-task-item-root` | `projectTask.item.title` |
| `SCR-S18-10` | Mẫu Việc lặp & `Backup Matrix` | Page + Drawers | `/apps/project-task/routines` | `project-task-rtpl-root` | `projectTask.rtpl.title` |
| `SCR-S18-11` | Phiếu Kiểm tra Ca (`Runbook`) | Page + Split | `/apps/project-task/runbooks` | `project-task-rbk-root` | `projectTask.rbk.title` |
| `SCR-S18-12` | Nghiệm thu Tuần (`Spot-Check 10–20%`) | Page + Drawer | `/apps/project-task/weekly-signoffs` | `project-task-wk-root` | `projectTask.wk.title` |
| `SCR-S18-13` | `Service Desk` & `Dual SLA Clocks` | Page + Tabs | `/apps/project-task/service-desk` | `project-task-sla-root` | `projectTask.sla.title` |
| `SCR-S18-14` | `Workload Heatmap` | Matrix View | `/apps/project-task/workload` | `project-task-wl-root` | `projectTask.wl.title` |
| `SCR-S18-15` | `Timesheet / Worklog` (`S09`) | Page + Tabs | `/apps/project-task/timesheets` | `project-task-ts-root` | `projectTask.ts.title` |
| `SCR-S18-16` | `RAID`, Mua sắm `S15` & Cột mốc | Page + Tabs | `/apps/project-task/projects/:id/raid` | `project-task-raid-root` | `projectTask.raid.title` |
| `SCR-S18-17` | `Task-to-KPI` (7 công thức & Minh chứng) | Page + Drawers | `/apps/project-task/kpi` | `project-task-kpi-root` | `projectTask.kpi.title` |
| `SCR-S18-18` | `Automation`, Audit 4 tầng & Cài đặt | Drawer / Settings | `/settings/apps/project-task` | `project-task-set-root` | `projectTask.set.title` |
| `SCR-S18-19` | Ứng dụng Di động Ionic | Mobile Tabs | `/apps/project-task/mobile/*` | `project-task-m-root` | `projectTask.mobile.title` |

### 3.2. Ma trận Entry Alias & Context Continuity
- `/apps/project-task`, `/apps/project-task/`, `/apps/project-task/home/` -> `replaceUrl` sang `/apps/project-task/home` (0 push thừa, 1 request `GET /overview`).
- `/apps/project-task/settings` -> `replaceUrl` sang `/settings/apps/project-task`.
- **Context Continuity key:** `openerp.ctx.v1.project-task.<tenantId>.<userId>` — chỉ lưu `containerId`, `periodKey`, `viewMode`, `activeTab` (`<= 2048 byte`).

---

## 4. Thiết Kế Chi Tiết Từng Màn Hình & Từng Nút Bấm (`SCR-S18-00` – `SCR-S18-19`)

*(Tất cả màn hình dùng chung `app-page-header` (1 `<h1>` + 1 `app-info-tooltip`), `app-filter-toolbar` (`32±1px` desktop / `>= 40px` mobile), `app-table` cố định Header/Footer mặc định `100` dòng/trang + `app-table-columns` + `ContextMenuService`, `app-drawer` stacked, `app-form-grid`/`app-form-section`/`app-form-field`/`app-form-actions`, và trạng thái `app-skeleton-table` / Empty CTA / Error retry / Forbidden 403 / Module Disabled.)*

### 4.1. `SCR-S18-00` — Tổng quan Dự án (`PM Cockpit`)
- **Phục vụ BA:** `FL10-S04`. 5 thẻ `SPI | Milestone On-Time | Sprint Churn | Resource Utilization | Bottleneck & Missed Rate`.
- **Nút bấm:** `ACT-S18-049` (`FL10-S04`, `project-task-home-filter-period`, `GET /overview`).

### 4.2. `SCR-S18-01` — Việc hôm nay (`My Day`) & Giao việc nhanh
- **Phục vụ BA:** `FL06-S01`..`FL06-S05`. Split-View gom 4 nhóm (Lặp hôm nay, Dự án đến hạn, Phối hợp mới, Quá hạn) + `Morning Focus`.
- **Nút bấm:**
  - `ACT-S18-028` (`FL06-S01`, `project-task-myday-btn-pin`, `GET /my-day`).
  - `ACT-S18-029` (`FL06-S02`, `project-task-myday-btn-dispatch`, `POST /work-items/quick-dispatch`).
  - `ACT-S18-030` (`FL06-S03`, `project-task-myday-btn-csat`, `POST /work-items/{id}/csat`, chặn tự chấm `403`).
  - `ACT-S18-031` (`FL06-S04`, `project-task-myday-btn-handover`, `POST /handover`).
  - `ACT-S18-032` (`FL06-S05`, `project-task-myday-sub-badge`, huy hiệu làm thay tự động).

### 4.3. `SCR-S18-02` — Danh sách Dự án & `Department Routine Streams`
- **Phục vụ BA:** `FL02-S01`..`FL02-S05`. Tabs: `Dự án & Hợp đồng` | `Luồng Phòng ban`.
- **Nút bấm:**
  - `ACT-S18-006` (`FL02-S01`, `project-task-cont-btn-create`, `POST /containers`).
  - `ACT-S18-007` (`FL02-S02`, `project-task-cont-crm-badge`, nhãn từ hợp đồng `CRM`).
  - `ACT-S18-008` (`FL02-S03`, `project-task-cont-btn-stream`, `POST /containers`).
  - `ACT-S18-009` (`FL02-S04`, `project-task-charter-btn-submit`, `PUT /containers/{id}/charter`).
  - `ACT-S18-010` (`FL02-S05`, `project-task-charter-btn-pdf`, `POST /documents/CHARTER/{id}/render`).

### 4.4. `SCR-S18-03` — Templates, `Tracker`, `Workflow`, `Field Matrix` & Trọng số
- **Phục vụ BA:** `FL01-S01`..`FL01-S05`. Tabs: `Templates` | `Trackers` | `Workflows` | `Field Matrix` | `Trọng số chuẩn`.
- **Nút bấm:**
  - `ACT-S18-001` (`FL01-S01`, `project-task-cfg-btn-template`, `POST /templates`).
  - `ACT-S18-002` (`FL01-S02`, `project-task-cfg-btn-tracker`, `POST /trackers`).
  - `ACT-S18-003` (`FL01-S03`, `project-task-cfg-btn-wf-publish`, `PUT /workflows/{id}/publish`).
  - `ACT-S18-004` (`FL01-S04`, `project-task-cfg-btn-matrix`, `PUT /field-matrix`).
  - `ACT-S18-005` (`FL01-S05`, `project-task-cfg-btn-weight`, `POST /weights`).

### 4.5. `SCR-S18-04` — WBS, `Milestones` & `Baseline`
- **Phục vụ BA:** `FL03-S01`, `FL03-S05`, `FL03-S06`. Bảng cây WBS cuộn trọng số + ngăn `Baseline CR`.
- **Nút bấm:**
  - `ACT-S18-011` (`FL03-S01`, `project-task-wbs-btn-add`, `POST /containers/{id}/milestones`).
  - `ACT-S18-015` (`FL03-S05`, `project-task-wbs-btn-lock`, `POST /containers/{id}/baseline/lock`).
  - `ACT-S18-016` (`FL03-S06`, `project-task-bcr-btn-decide`, `POST /baseline-cr/{id}/decide`).

### 4.6. `SCR-S18-05` — Biểu đồ Gantt (`FS/SS/FF/SF` + `Critical Path`)
- **Phục vụ BA:** `FL03-S02`..`FL03-S04`. Timeline SVG tự xây (không thư viện ngoài).
- **Nút bấm:**
  - `ACT-S18-012` (`FL03-S02`, `project-task-gantt-btn-link`, `POST /work-items/{id}/relations`, chặn vòng lặp `422`).
  - `ACT-S18-013` (`FL03-S03`, `project-task-gantt-btn-critical`, `GET /containers/{id}/gantt`).
  - `ACT-S18-014` (`FL03-S04`, `project-task-gantt-btn-reschedule`, `POST /gantt/apply-reschedule`).

### 4.7. `SCR-S18-06` — Agile `Backlog` & `Sprint Planning`
- **Phục vụ BA:** `FL04-S01`, `FL04-S02`, `FL04-S03`, `FL04-S05`.
- **Nút bấm:**
  - `ACT-S18-017` (`FL04-S01`, `project-task-bkl-btn-rank`, `PUT /work-items/{id}`).
  - `ACT-S18-018` (`FL04-S02`, `project-task-spr-btn-create`, `POST /containers/{id}/sprints`).
  - `ACT-S18-019` (`FL04-S03`, `project-task-spr-btn-start`, `POST /sprints/{id}/start`).
  - `ACT-S18-021` (`FL04-S05`, `project-task-spr-btn-complete`, `POST /sprints/{id}/complete`).

### 4.8. `SCR-S18-07` — Bảng `Kanban` (`WIP Limit`)
- **Phục vụ BA:** `FL04-S04`. Header mỗi cột hiện `Số lượng / WIP Limit`.
- **Nút bấm:** `ACT-S18-020` (`FL04-S04`, `project-task-board-card-move`, `POST /work-items/{id}/transition`).

### 4.9. `SCR-S18-08` — Danh sách Công việc (`JQL`, `Sticky Table`, `Bulk Edit`, `Context Menu`)
- **Phục vụ BA:** `FL14-S01`..`FL14-S04`.
- **Nút bấm:**
  - `ACT-S18-064` (`FL14-S01`, `project-task-list-btn-save-view`, `POST /saved-views`).
  - `ACT-S18-065` (`FL14-S02`, `project-task-list-btn-columns`, `GET /work-items`, mặc định `100`/trang).
  - `ACT-S18-066` (`FL14-S03`, `project-task-list-btn-bulk`, `POST /work-items/bulk-edit`).
  - `ACT-S18-067` (`FL14-S04`, `project-task-list-ctx-menu`, `ContextMenuService`).

### 4.10. `SCR-S18-09` — Chi tiết Công việc, Checklist `DoD`, Nghiệm thu `SoD` & `Reopen`
- **Phục vụ BA:** `FL05-S01`..`FL05-S06`.
- **Nút bấm:**
  - `ACT-S18-022` (`FL05-S01`, `project-task-item-btn-start`, `POST /work-items/{id}/transition`).
  - `ACT-S18-023` (`FL05-S02`, `project-task-item-btn-block`, `POST /work-items/{id}/blocker`).
  - `ACT-S18-024` (`FL05-S03`, `project-task-item-btn-review`, `POST /work-items/{id}/transition`).
  - `ACT-S18-025` (`FL05-S04`, `project-task-item-btn-accept`, `POST /work-items/{id}/accept`, chặn tự duyệt `403`).
  - `ACT-S18-026` (`FL05-S05`, `project-task-item-btn-reopen`, `POST /work-items/{id}/reopen`).
  - `ACT-S18-027` (`FL05-S06`, `project-task-item-ctx-cancel`, `POST /work-items/{id}/transition`).

### 4.11. `SCR-S18-10` — Mẫu Việc lặp (`4 Archetypes`) & `Backup Matrix`
- **Phục vụ BA:** `FL07-S01`, `FL07-S02`.
- **Nút bấm:**
  - `ACT-S18-033` (`FL07-S01`, `project-task-rtpl-btn-create`, `POST /recurring-templates`).
  - `ACT-S18-034` (`FL07-S02`, `project-task-rtpl-btn-backup`, `PUT /recurring-templates/{id}/backups`).

### 4.12. `SCR-S18-11` — Phiếu Kiểm tra Ca (`Daily Shift Runbook`) & `Auto-Expire`
- **Phục vụ BA:** `FL07-S03`, `FL07-S04`.
- **Nút bấm:**
  - `ACT-S18-035` (`FL07-S03`, `project-task-rbk-btn-submit`, `POST /runbooks/{id}/submit`, chặn `422` sau cutoff).
  - `ACT-S18-036` (`FL07-S04`, `project-task-rbk-missed-badge`, huy hiệu bỏ lỡ kỳ tự động).

### 4.13. `SCR-S18-12` — Nghiệm thu Gộp Tuần (`Weekly Batch & Spot-Check 10–20%`)
- **Phục vụ BA:** `FL07-S05`. Highlight dòng mẫu hậu kiểm bắt buộc xem trước khi duyệt gộp.
- **Nút bấm:** `ACT-S18-037` (`FL07-S05`, `project-task-wk-btn-approve`, `POST /weekly-signoffs/{id}/approve-batch`).

### 4.14. `SCR-S18-13` — `Service Desk` & `Dual SLA Clocks`
- **Phục vụ BA:** `FL08-S01`..`FL08-S04`.
- **Nút bấm:**
  - `ACT-S18-038` (`FL08-S01`, `project-task-sla-btn-policy`, `POST /sla-policies`).
  - `ACT-S18-039` (`FL08-S02`, `project-task-sla-btn-create`, `POST /tickets`).
  - `ACT-S18-040` (`FL08-S03`, `project-task-sla-btn-pause`, `POST /work-items/{id}/transition`).
  - `ACT-S18-041` (`FL08-S04`, `project-task-sla-tab-report`, `GET /reports/sla`).

### 4.15. `SCR-S18-14` — `Workload Heatmap` & Cân bằng tải
- **Phục vụ BA:** `FL09-S01`, `FL09-S02`.
- **Nút bấm:**
  - `ACT-S18-042` (`FL09-S01`, `project-task-wl-filter-range`, `GET /workload/heatmap`).
  - `ACT-S18-043` (`FL09-S02`, `project-task-wl-btn-reassign`, `POST /workload/reassign`).

### 4.16. `SCR-S18-15` — `Timesheet / Worklog` & Đối soát `S09`
- **Phục vụ BA:** `FL09-S03`, `FL09-S04`.
- **Nút bấm:**
  - `ACT-S18-044` (`FL09-S03`, `project-task-ts-btn-log`, `POST /time-entries`).
  - `ACT-S18-045` (`FL09-S04`, `project-task-ts-btn-lock`, `POST /time-entries/lock-period`).

### 4.17. `SCR-S18-16` — `RAID Log`, Mua sắm `S15`, Nghiệm thu `Milestone` & Báo cáo
- **Phục vụ BA:** `FL10-S01`, `FL10-S02`, `FL10-S03`, `FL10-S05`.
- **Nút bấm:**
  - `ACT-S18-046` (`FL10-S01`, `project-task-raid-btn-create`, `POST /raid`).
  - `ACT-S18-047` (`FL10-S02`, `project-task-raid-btn-pr`, `POST /containers/{id}/purchasing-pr`).
  - `ACT-S18-048` (`FL10-S03`, `project-task-ms-btn-accept`, `POST /milestones/{id}/accept`).
  - `ACT-S18-050` (`FL10-S05`, `project-task-rep-btn-export`, `POST /documents/STATUS_REPORT/{id}/render`).

### 4.18. `SCR-S18-17` — `Task-to-KPI` (7 công thức, `Snapshot`, `Evidence` & Điều chỉnh)
- **Phục vụ BA:** `FL11-S01`..`FL11-S06`.
- **Nút bấm:**
  - `ACT-S18-051` (`FL11-S01`, `project-task-kpi-btn-map`, `PUT /kpi/mappings`).
  - `ACT-S18-052` (`FL11-S02`, `project-task-kpi-btn-preview`, `POST /kpi/preview`).
  - `ACT-S18-053` (`FL11-S03`, `project-task-kpi-btn-freeze`, `POST /kpi/freeze`).
  - `ACT-S18-054` (`FL11-S04`, `project-task-kpi-btn-sync`, `POST /kpi/sync`).
  - `ACT-S18-055` (`FL11-S05`, `project-task-kpi-btn-evidence`, `GET /kpi/snapshots/{id}/evidence`).
  - `ACT-S18-056` (`FL11-S06`, `project-task-kpi-tab-adjust`, `GET /kpi/adjustments`).

### 4.19. `SCR-S18-18` — `Automation`, Kiểm toán 4 tầng, Biểu mẫu, Xuất mẫu & Gói Khởi tạo SME
- **Phục vụ BA:** `FL12-S01`..`FL12-S04`, `FL13-S01`..`FL13-S03`, `FL16-S01`..`FL16-S04`.
- **Nút bấm:**
  - `ACT-S18-057` (`FL12-S01`, `project-task-auto-btn-create`, `POST /automation-rules`).
  - `ACT-S18-058` (`FL12-S02`, `project-task-auto-btn-logs`, `GET /automation-logs`).
  - `ACT-S18-059` (`FL12-S03`, `project-task-audit-btn-open`, `GET /audit/{entityType}/{entityId}`).
  - `ACT-S18-060` (`FL12-S04`, `project-task-set-btn-save`, `PUT /settings/policy`).
  - `ACT-S18-061` (`FL13-S01`, `project-task-set-btn-form`, mở `/apps/form`).
  - `ACT-S18-062` (`FL13-S02`, `project-task-form-dynamic-host`, `FormDefinitionQueryApi`).
  - `ACT-S18-063` (`FL13-S03`, `project-task-docout-btn-export`, `POST /documents/{type}/{id}/render`).
  - `ACT-S18-074` (`FL16-S01`, `project-task-starter-auto-status`, `GET /settings/readiness`).
  - `ACT-S18-075` (`FL16-S02`, `project-task-set-btn-sync`, `POST /settings/bootstrap-defaults`).
  - `ACT-S18-076` (`FL16-S03`, `project-task-set-btn-seed`, `POST /settings/demo-data/seed`).
  - `ACT-S18-077` (`FL16-S04`, `project-task-set-btn-reset`, `POST /settings/demo-data/reset`).

### 4.20. `SCR-S18-19` — Ứng dụng Di động Ionic (`390x844`, Touch Target `>= 40px`)
- **Phục vụ BA:** `FL15-S01`..`FL15-S06`.
- **Nút bấm (`>= 40x40px`, `overflow = 0`):**
  - `ACT-S18-068` (`FL15-S01`, `project-task-m-myday-btn-refresh`, `GET /my-day`).
  - `ACT-S18-069` (`FL15-S02`, `project-task-m-rbk-btn-submit`, `POST /runbooks/{id}/submit`).
  - `ACT-S18-070` (`FL15-S03`, `project-task-m-dsp-btn-send`, `POST /work-items/quick-dispatch`).
  - `ACT-S18-071` (`FL15-S04`, `project-task-m-tmr-btn-toggle`, `POST /time-entries` / `/handover`).
  - `ACT-S18-072` (`FL15-S05`, `project-task-m-apr-btn-approve`, `POST /{doc}/{id}/decide`).
  - `ACT-S18-073` (`FL15-S06`, `project-task-m-sheet-btn-kpi`, `GET /kpi/snapshots/{id}/evidence`).

---

## 5. Stable Element ID Inventory, Từ Điển i18n, Static Cache & Ma Trận Viewport

- **Prefix ID:** `project-task-<screen>-<element>[-<key>]` (ASCII `kebab-case`, duy nhất DOM, 0 ID ngẫu nhiên).
- **Từ điển `vi.json`/`en.json`:** 100% enum, nhãn, tooltip, mã lỗi `PT_*` qua `TranslateDirective`/`TranslatePipe`; 0 emoji Unicode; 0 từ kỹ thuật.
- **Static Cache:** `/index.html` & `/modules/project-task/**` `no-cache` (`styles.css?v=<build-token>`); asset root có hash `immutable`; `served == local`.
- **Viewport Matrix:** `1440x1000`, `1366x768`, `840x700`, `390x844` (`overflow = 0`, touch `>= 40px`), `911x433`.

---

## 6. Checklist Cổng Review Điểm 2 (SA Screen & Button Gate)

- [x] Bảng ánh xạ Phần 2 phủ **77/77** thao tác `FL01-S01`..`FL16-S04` từ `ANL-S18-001` v1.0.
- [x] Đủ **20 màn hình `SCR-S18-00`..`SCR-S18-19`**, **77 `ACT-S18-001..077` duy nhất**, `#project-task-*` hợp lệ.
- [x] 100% component `@shared/*`; 0 Modal popup thay thế được bằng Drawer/Split-View; 0 emoji; 0 `.spec.ts`.

---

## 7. Lịch Sử Phiên Bản

| Phiên bản | Ngày | Thay đổi | Người thực hiện / Trạng thái |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-28 | Khởi tạo thiết kế 20 màn hình & 77 nút bấm ánh xạ 1-1 theo `ANL-S18-001` v1.0 (**Điểm Review 2**) | `sdlc-architect` (PM tuần tự) / Draft — Self-reviewed |
