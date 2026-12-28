# [TRACE-S18-001] Ma Trận Truy Vết Yêu Cầu -> Thao Tác BA -> Màn Hình / Nút Bấm SA -> Kiểm Chứng (`project-task`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `TRACE-S18-001` / Ma trận truy vết / Sprint 18 (`sprint_18_plugin_project_task`) |
| Trạng thái / phiên bản / cập nhật | Draft / Self-reviewed — Pending Owner Review / `0.1` / `2026-12-28` |
| Owner / reviewer | `sdlc-pm` / `sdlc-architect` / Self-reviewed; Pending Owner Review |
| Đầu vào | [RAW-S18-001](../01_raw_notes/01_RAW-S18-001_project_task_management_requirements.md) (v0.3), [ANL-S18-001](../02_analysis/01_ANL-S18-001_project_task_kpi_workflows.md) (v1.0), [CONF-S18-001](../04_confirmation/01_CONF-S18-001_sprint_18_scope_and_ac.md) (v1.1), [SOL-S18-001](../05_solutions/01_SOL-S18-001_project_task_architecture_solution.md) (v0.1), [DES-UI-S18-001](./ui/01_DES-UI-S18-001_project_task_ui_ux.md) (v0.1) |
| Đọc trước / đọc tiếp | Đọc trước: [DES-UI-S18-001](./ui/01_DES-UI-S18-001_project_task_ui_ux.md) / Đọc tiếp: `07_items/` (chỉ mở sau khi Owner duyệt Điểm 1 & 2) |

---

## 1. Ma Trận Truy Vết Đầu-Cuối (`AC-01`–`AC-36`, `BR-W01`–`BR-W32`, `EC-01`–`EC-19`, `US-WRK-01`–`US-WRK-40`)

| Nguồn `US / BR / EC` | Mã thao tác BA (`OP ID`) | `CONF-S18-001` AC | Thiết kế Kiến trúc / DB / API | Màn hình / Nút bấm SA (`SCR / ACT`) | Item (`07_items/`) | Kết quả QA |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `US-WRK-01`, `BR-W01`, `BR-W02` | `FL01-S01`, `FL01-S02`, `FL02-S01`, `FL10-S04` | `AC-01` | `DES-DB-S18-001` §3.1/3.2 (RLS) | `SCR-S18-00`, `02`, `03` / `ACT-S18-001`, `002`, `006`, `049` | Pending Review | Not Run |
| `US-WRK-06`, `EC-11` | `FL02-S01`, `FL03-S01` | `AC-02` | `DES-DB-S18-001` §3.2 (`pt_milestones`) | `SCR-S18-02`, `04` / `ACT-S18-006`, `011` | Pending Review | Not Run |
| `US-WRK-04`, `BR-W21` | `FL02-S04`, `FL13-S01`, `FL13-S02` | `AC-03` | `SOL-S18-001` `DEC-S18-07` (`JSONB`) | `SCR-S18-02`, `18` / `ACT-S18-009`, `061`, `062` | Pending Review | Not Run |
| `US-WRK-03`, `BR-W03` | `FL01-S03`, `FL05-S01..S03`, `FL05-S06` | `AC-04` | `DES-DB-S18-001` §3.1 (`pt_workflow_*`) | `SCR-S18-03`, `09` / `ACT-S18-003`, `022..024`, `027` | Pending Review | Not Run |
| `US-WRK-02`, `BR-W04` | `FL01-S04`, `FL14-S03` | `AC-05` | `DES-DB-S18-001` §3.1 (`pt_field_permission_matrix`) | `SCR-S18-03`, `08` / `ACT-S18-004`, `066` | Pending Review | Not Run |
| `US-WRK-16`, `BR-W05`, `BR-W06`, `EC-18` | `FL03-S05`, `FL03-S06` | `AC-06` | `DES-ARCH-S18-001` §4.1 | `SCR-S18-04` / `ACT-S18-015`, `016` | Pending Review | Not Run |
| `US-WRK-07`, `US-WRK-08`, `BR-W08`, `BR-W09`, `EC-09` | `FL03-S02`..`FL03-S04` | `AC-07` | `SOL-S18-001` `DEC-S18-03` (DFS Cycle Guard) | `SCR-S18-05` / `ACT-S18-012..014` | Pending Review | Not Run |
| `US-WRK-09`, `US-WRK-10`, `EC-07` | `FL04-S01`..`FL04-S05` | `AC-08` | `DES-DB-S18-001` §3.2 (`pt_sprints`) | `SCR-S18-06`, `07` / `ACT-S18-017..021` | Pending Review | Not Run |
| `US-WRK-11`, `BR-W12`, `EC-04` | `FL09-S01`, `FL09-S02` | `AC-09` | `DES-API-S18-001` `/workload/heatmap` | `SCR-S18-14` / `ACT-S18-042`, `043` | Pending Review | Not Run |
| `US-WRK-18`, `BR-W11`, `EC-06` | `FL09-S03` | `AC-10` | `DES-DB-S18-001` §3.7 (`pt_time_entries`) | `SCR-S18-15` / `ACT-S18-044` | Pending Review | Not Run |
| `US-WRK-19`, `BR-W20` | `FL09-S04` | `AC-11` | `DES-ARCH-S18-001` §2 (outbox `timesheets.period_closed`) | `SCR-S18-15` / `ACT-S18-045` | Pending Review | Not Run |
| `US-WRK-05`, `US-WRK-20`, `US-WRK-21`, `US-WRK-28`, `EC-08` | `FL02-S02`, `FL10-S01..S03` | `AC-12` | `DES-ARCH-S18-001` §2 (`crm`/`purchasing`/`accounting`) | `SCR-S18-02`, `16` / `ACT-S18-007`, `046..048` | Pending Review | Not Run |
| `US-WRK-21`, `US-WRK-28` | `FL02-S05`, `FL10-S05`, `FL13-S03` | `AC-13` | `SOL-S18-001` §2 (`DocumentOutputApi`) | `SCR-S18-02`, `16`, `18` / `ACT-S18-010`, `050`, `063` | Pending Review | Not Run |
| `US-WRK-22`, `BR-W24`, `EC-14` | `FL07-S01` | `AC-14` | `DES-DB-S18-001` §3.5 (`pt_recurring_templates`) | `SCR-S18-10` / `ACT-S18-033` | Pending Review | Not Run |
| `US-WRK-23`, `BR-W10`, `BR-W18` | `FL08-S01`..`FL08-S04` | `AC-15` | `DES-DB-S18-001` §3.6 (`pt_sla_*`) | `SCR-S18-13` / `ACT-S18-038..041` | Pending Review | Not Run |
| `US-WRK-15`, `BR-W07`, `EC-03` | `FL05-S04` | `AC-16` | `SOL-S18-001` `DEC-S18-04` (`PtSodGuard`) | `SCR-S18-09` / `ACT-S18-025` | Pending Review | Not Run |
| `US-WRK-17`, `BR-W13`, `EC-01` | `FL11-S02` | `AC-17` | `ANL-S18-001` §1.5 (`KPI-WRK-01`) | `SCR-S18-17` / `ACT-S18-052` | Pending Review | Not Run |
| `US-WRK-14`, `BR-W16`, `BR-W17`, `EC-02` | `FL01-S05`, `FL05-S03`, `FL05-S04`, `FL11-S02` | `AC-18` | `SOL-S18-001` `DEC-S18-08` (`Double-Count Guard`) | `SCR-S18-03`, `09`, `17` / `ACT-S18-005`, `024`, `025`, `052` | Pending Review | Not Run |
| `BR-W14`, `BR-W15`, `EC-10` | `FL05-S05`, `FL11-S02` | `AC-19` | `ANL-S18-001` §1.5 (`KPI-WRK-03`, `04`) | `SCR-S18-09`, `17` / `ACT-S18-026`, `052` | Pending Review | Not Run |
| `US-WRK-25`, `US-WRK-26`, `BR-W19`, `EC-12` | `FL11-S03..S05` | `AC-20` | `DES-ARCH-S18-001` §4.3 (`pt_kpi_snapshots`) | `SCR-S18-17` / `ACT-S18-053..055` | Pending Review | Not Run |
| `BR-W19`, `EC-05` | `FL11-S06` | `AC-21` | `DES-DB-S18-001` §3.8 (`pt_kpi_adjustments`) | `SCR-S18-17` / `ACT-S18-056` | Pending Review | Not Run |
| `US-WRK-27`, `US-WRK-29`, `BR-W22`, `EC-19` | `FL12-S01..S03` | `AC-22` | `SOL-S18-001` `DEC-S18-06/09`, `DES-DB-S18-001` §3.9/3.10 | `SCR-S18-18` / `ACT-S18-057..059` | Pending Review | Not Run |
| `US-WRK-12`, `US-WRK-13` | `FL14-S02..S04` | `AC-23` | `DES-UI-S18-001` §1 & §4.9 (Sticky table, ctx menu) | `SCR-S18-08` / `ACT-S18-065..067` | Pending Review | Not Run |
| `BR-W01` | `FL12-S04`, `FL14-S01` | `AC-24` | `DES-UI-S18-001` §5 (URL state, i18n, Zero-Emoji) | `SCR-S18-00..19` | Pending Review | Not Run |
| `US-WRK-30` | `FL15-S01..S06` | `AC-25` | `DES-UI-S18-001` §4.20 (5 viewports, 0 `.spec.ts`) | `SCR-S18-19` / `ACT-S18-068..073` | Pending Review | Not Run |
| Toàn bộ backend | `FL01`–`FL16` | `AC-26` | `DES-API-S18-001` §4 (PG/Redis thật, 0 H2) | N/A | Pending Review | Not Run |
| `US-WRK-31`, `US-WRK-32`, `US-WRK-36`, `BR-W23` | `FL02-S03`, `FL06-S01..S03` | `AC-27` | `DES-DB-S18-001` §3.2 (`pt_work_containers`) | `SCR-S18-01`, `02` / `ACT-S18-008`, `028..030` | Pending Review | Not Run |
| `US-WRK-22`, `BR-W24` | `FL07-S01` | `AC-28` | `DES-DB-S18-001` §3.5 (4 archetypes) | `SCR-S18-10` / `ACT-S18-033` | Pending Review | Not Run |
| `US-WRK-33`, `US-WRK-34`, `BR-W28` | `FL06-S04`, `FL07-S03`, `FL15-S02` | `AC-29` | `DES-DB-S18-001` §3.4/3.5 (`pt_daily_runbooks`) | `SCR-S18-01`, `11`, `19` / `ACT-S18-031`, `035`, `069` | Pending Review | Not Run |
| `US-WRK-33`, `BR-W25`, `EC-13` | `FL06-S05`, `FL07-S02` | `AC-30` | `DES-ARCH-S18-001` §4.2 (`MorningSubstitutionJob`) | `SCR-S18-01`, `10` / `ACT-S18-032`, `034` | Pending Review | Not Run |
| `US-WRK-35`, `BR-W26`, `BR-W27`, `EC-15` | `FL07-S04`, `FL07-S05` | `AC-31` | `SOL-S18-001` `DEC-S18-05` (`Auto-Expire` & `Spot-Check`) | `SCR-S18-11`, `12` / `ACT-S18-036`, `037` | Pending Review | Not Run |
| `US-WRK-24`, `BR-W28` | `FL11-S01` | `AC-32` | `DES-DB-S18-001` §3.8 (`pt_kpi_mix_profiles`) | `SCR-S18-17` / `ACT-S18-051` | Pending Review | Not Run |
| `US-WRK-37`, `BR-W29`, `BR-W30`, `EC-16` | `FL16-S01`, `FL16-S02` | `AC-33` | `SOL-S18-001` §3.2 (`Form/DocTpl Seeders`) | `SCR-S18-18` / `ACT-S18-074`, `075` | Pending Delta 1.1 | Not Run |
| `US-WRK-38`, `BR-W29`, `BR-W30` | `FL16-S01`, `FL16-S02` | `AC-34` | `SOL-S18-001` §3.2 (`Catalog/Template/Mix/Policy Seeders`) | `SCR-S18-18` / `ACT-S18-074`, `075` | Pending Delta 1.1 | Not Run |
| `US-WRK-39`, `BR-W29`, `BR-W31` | `FL12-S04`, `FL16-S01`, `FL16-S02` | `AC-35` | `SOL-S18-001` §3.2 (`WorkflowProjectTaskDefinitionSeeder`) | `SCR-S18-18` / `ACT-S18-060`, `074`, `075` | Pending Delta 1.1 | Not Run |
| `US-WRK-40`, `BR-W32`, `EC-17` | `FL16-S03`, `FL16-S04` | `AC-36` | `SOL-S18-001` §3.2 (`ProjectTaskDemoDataSeeder`, `is_demo_data`) | `SCR-S18-18` / `ACT-S18-076`, `077` | Pending Delta 1.1 | Not Run |

---

## 2. Lịch Sử Phiên Bản

| Phiên bản | Ngày | Thay đổi | Người thực hiện / Trạng thái |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-28 | Khởi tạo ma trận truy vết phủ `AC-01..36`, `BR-W01..32`, `EC-01..19`, `US-WRK-01..40` và 77 thao tác `FL01-S01..FL16-S04` | `sdlc-pm` / Draft — Self-reviewed |
