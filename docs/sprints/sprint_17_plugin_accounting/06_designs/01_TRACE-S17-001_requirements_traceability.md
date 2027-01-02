# [TRACE-S17-001] Ma Trận Truy Vết Yêu Cầu -> Thao Tác BA -> Màn Hình / Nút Bấm SA -> Kiểm Chứng (`accounting`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `TRACE-S17-001` / Ma trận truy vết / Sprint 17 (`sprint_17_plugin_accounting`) |
| Trạng thái / phiên bản / cập nhật | Verified / `1.0` / `2027-01-02` |
| Owner / reviewer | `sdlc-pm` / `sdlc-architect` / Self-reviewed; Pending Owner Review |
| Đầu vào | [RAW-S17-001](../01_raw_notes/01_RAW-S17-001_accounting_finance_requirements.md) (v0.3), [ANL-S17-001](../02_analysis/01_ANL-S17-001_accounting_finance_workflows.md) (v1.0), [CONF-S17-001](../04_confirmation/01_CONF-S17-001_sprint_17_scope_and_ac.md) (v1.1), [SOL-S17-001](../05_solutions/01_SOL-S17-001_accounting_architecture_solution.md) (v0.1), [DES-UI-S17-001](./ui/01_DES-UI-S17-001_accounting_ui_ux.md) (v0.1) |
| Đọc trước / đọc tiếp | Đọc trước: [DES-UI-S17-001](./ui/01_DES-UI-S17-001_accounting_ui_ux.md) / Đọc tiếp: `07_items/` (chỉ mở sau khi Owner duyệt Điểm 1 & 2) |

---

## 1. Ma Trận Truy Vết Đầu-Cuối (`AC-01`–`AC-31`, `BR-A01`–`BR-A28`, `EC-01`–`EC-18`, `US-ACC-01`–`US-ACC-37`)

| Nguồn `US / BR / EC` | Mã thao tác BA (`OP ID`) | `CONF-S17-001` AC | Thiết kế Kiến trúc / DB / API | Màn hình / Nút bấm SA (`SCR / ACT`) | Item (`07_items/`) | Kết quả QA |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `US-ACC-01`, `US-ACC-02`, `BR-A08`, `EC-09`, `EC-18` | `FL01-S01`, `FL01-S02`, `FL01-S03` | `AC-01` | `SOL-S17-001` `DEC-S17-08`, `DES-DB-S17-001` §3.1 | `SCR-S17-01`, `02` / `ACT-S17-001..003` | `FEAT-90`, `TASK-837..843` | **PASS** (`TR-S17-001` v1.1) |
| `US-ACC-04`, `BR-A02` | `FL01-S04`, `FL01-S05` | `AC-02` | `DES-DB-S17-001` §3.1 (`acc_opening_balance_batches`) | `SCR-S17-01`, `02` / `ACT-S17-004`, `005` | `FEAT-90`, `TASK-837..843` | **PASS** (`TR-S17-001` v1.1) |
| `US-ACC-05`, `BR-A04` | `FL02-S01`, `FL02-S04`, `FL15-S01` | `AC-03` | `DES-API-S17-001` `/overview` | `SCR-S17-00`, `04`, `19` / `ACT-S17-007`, `010`, `072` | `FEAT-90`, `TASK-837..843` | **PASS** (`TR-S17-001` v1.1) |
| `US-ACC-06`, `US-ACC-07`, `US-ACC-08`, `BR-A05`, `EC-03`, `EC-06`, `EC-17` | `FL02-S02`..`FL02-S05`, `FL15-S04` | `AC-04` | `SOL-S17-001` `DEC-S17-02` (`FOR UPDATE`), `DES-ARCH-S17-001` §4.1 | `SCR-S17-03`, `04`, `19` / `ACT-S17-008..011`, `075` | `FEAT-90`, `TASK-837..843` | **PASS** (`TR-S17-001` v1.1) |
| `US-ACC-09`, `BR-A12` | `FL02-S06` | `AC-05` | `DES-DB-S17-001` §3.2 (`acc_fund_transfers`) | `SCR-S17-04` / `ACT-S17-012` | `FEAT-90`, `TASK-837..843` | **PASS** (`TR-S17-001` v1.1) |
| `US-ACC-10`, `US-ACC-11`, `BR-A09`, `BR-A10`, `EC-04` | `FL03-S01`..`FL03-S05`, `FL15-S02` | `AC-06` | `DES-DB-S17-001` §3.3 | `SCR-S17-05`, `19` / `ACT-S17-014..018`, `073` | `FEAT-90`, `TASK-837..843` | **PASS** (`TR-S17-001` v1.1) |
| `US-ACC-12`, `US-ACC-13`, `BR-A11`, `EC-01` | `FL04-S01`..`FL04-S03` | `AC-07` | `SOL-S17-001` `DEC-S17-09` (`tx_hash`), `DES-DB-S17-001` §3.4 | `SCR-S17-06` / `ACT-S17-019..021` | `FEAT-90`, `TASK-837..843` | **PASS** (`TR-S17-001` v1.1) |
| `US-ACC-16`, `BR-A02`, `EC-07` | `FL04-S04`, `FL04-S05` | `AC-08` | `SOL-S17-001` `DEC-S17-03`, `DES-DB-S17-001` §3.4 | `SCR-S17-06` / `ACT-S17-022`, `023` | `FEAT-90`, `TASK-837..843` | **PASS** (`TR-S17-001` v1.1) |
| `US-ACC-14`, `US-ACC-15`, `BR-A13`, `EC-02` | `FL05-S01`..`FL05-S04` | `AC-09` | `DES-DB-S17-001` §3.5 | `SCR-S17-07` / `ACT-S17-024..027` | `FEAT-90`, `TASK-837..843` | **PASS** (`TR-S17-001` v1.1) |
| `US-ACC-16`, `EC-05` | `FL05-S05` | `AC-10` | `DES-DB-S17-001` §3.5 (`acc_payment_runs`) | `SCR-S17-08` / `ACT-S17-028` | `FEAT-90`, `TASK-837..843` | **PASS** (`TR-S17-001` v1.1) |
| `US-ACC-03`, `US-ACC-17`, `BR-A03`, `BR-A14` | `FL06-S01`, `FL06-S02` | `AC-11` | `DES-ARCH-S17-001` §2 & §4.2 (`acc_inbox_events`) | `SCR-S17-09` / `ACT-S17-030`, `031` | `FEAT-90`, `TASK-837..843` | **PASS** (`TR-S17-001` v1.1) |
| `US-ACC-18`, `BR-A03` | `FL06-S03`, `FL06-S05`, `FL06-S06` | `AC-12` | `DES-DB-S17-001` §3.6 (`acc_cost_allocation_runs`) | `SCR-S17-10` / `ACT-S17-032`, `034`, `035` | `FEAT-90`, `TASK-837..843` | **PASS** (`TR-S17-001` v1.1) |
| `US-ACC-19`, `BR-A16`, `EC-08` | `FL07-S01`..`FL07-S05` | `AC-13` | `DES-DB-S17-001` §3.7 | `SCR-S17-11` / `ACT-S17-036..040` | `FEAT-90`, `TASK-837..843` | **PASS** (`TR-S17-001` v1.1) |
| `US-ACC-20`, `BR-A15` | `FL08-S01`..`FL08-S04` | `AC-14` | `SOL-S17-001` `DEC-S17-09`, `DES-DB-S17-001` §3.7 | `SCR-S17-12` / `ACT-S17-041..044` | `FEAT-90`, `TASK-837..843` | **PASS** (`TR-S17-001` v1.1) |
| `US-ACC-21`, `BR-A07` | `FL01-S06`, `FL09-S01`..`FL09-S05` | `AC-15` | `DES-DB-S17-001` §3.8 | `SCR-S17-02`, `13` / `ACT-S17-006`, `045..049` | `FEAT-90`, `TASK-837..843` | **PASS** (`TR-S17-001` v1.1) |
| `US-ACC-22`, `US-ACC-28`, `BR-A20`, `BR-A21`, `EC-11`, `EC-14` | `FL10-S01`..`FL10-S06` | `AC-16` | `SOL-S17-001` `DEC-S17-07`, `DES-ARCH-S17-001` §4.3 | `SCR-S17-14` / `ACT-S17-050..055` | `FEAT-90`, `TASK-837..843` | **PASS** (`TR-S17-001` v1.1) |
| `US-ACC-23`, `US-ACC-24`, `BR-A23`, `EC-13` | `FL11-S01`..`FL11-S05`, `FL12-S03` | `AC-17` | `DES-DB-S17-001` §3.9 | `SCR-S17-15`, `16`, `17` / `ACT-S17-056..060`, `063` | `FEAT-90`, `TASK-837..843` | **PASS** (`TR-S17-001` v1.1) |
| `US-ACC-25`, `US-ACC-26`, `US-ACC-27`, `BR-A22`, `BR-A24`, `EC-12` | `FL12-S01`, `FL12-S02`, `FL12-S04`..`FL12-S06` | `AC-18` | `SOL-S17-001` `DEC-S17-07`, `DES-DB-S17-001` §3.9 | `SCR-S17-15`, `16`, `17` / `ACT-S17-061`, `062`, `064..066` | `FEAT-90`, `TASK-837..843` | **PASS** (`TR-S17-001` v1.1) |
| `US-ACC-29`, `BR-A06`, `BR-A17` | `FL02-S07`, `FL06-S04`, `FL13-S02`, `FL15-S03` | `AC-19` | `SOL-S17-001` `DEC-S17-04/05` (`AccSodGuard`) | `SCR-S17-04`, `10`, `18`, `19` / `ACT-S17-013`, `033`, `068`, `074` | `FEAT-90`, `TASK-837..843` | **PASS** (`TR-S17-001` v1.1) |
| `US-ACC-30`, `BR-A06` | `FL13-S01` | `AC-20` | `DES-DB-S17-001` §3.10 (3 bảng audit bất biến) | `SCR-S17-18` / `ACT-S17-067` | `FEAT-90`, `TASK-837..843` | **PASS** (`TR-S17-001` v1.1) |
| `US-ACC-31`, `BR-A18` | `FL14-S01`, `FL14-S02` | `AC-21` | `SOL-S17-001` `DEC-S17-06` (`JSONB` + `form_version`) | `SCR-S17-18` / `ACT-S17-069`, `070` | `FEAT-90`, `TASK-837..843` | **PASS** (`TR-S17-001` v1.1) |
| `US-ACC-32`, `US-ACC-33`, `BR-A19`, `EC-10` | `FL05-S06`, `FL14-S03`, `FL15-S05` | `AC-22` | `SOL-S17-001` `DEC-S17-10` (`DocumentOutputApi`) | `SCR-S17-07`, `18`, `19` / `ACT-S17-029`, `071`, `076` | `FEAT-90`, `TASK-837..843` | **PASS** (`TR-S17-001` v1.1) |
| `BR-A01` | Mọi màn hình danh sách | `AC-23` | `DES-UI-S17-001` §1 (Sticky table, context menu) | `SCR-S17-01..17` | `FEAT-90`, `TASK-837..843` | **PASS** (`TR-S17-001` v1.1) |
| `BR-A01`, `BR-A27` | `FL13-S02`, `FL15-S01..05` | `AC-24` | `DES-DB-S17-001` §1 (RLS), `DES-UI-S17-001` §5 | `SCR-S17-00..19` | `FEAT-90`, `TASK-837..843` | **PASS** (`TR-S17-001` v1.1) |
| `BR-A20`, `BR-A22` | `FL10-S01`, `FL10-S05`, `FL11-S02`, `FL12-S02`, `FL12-S04` | `AC-25` | `ANL-S17-001` §1.5 (`BigDecimal`, `EPS`, `TT96`) | `SCR-S17-14..17` | `FEAT-90`, `TASK-837..843` | **PASS** (`TR-S17-001` v1.1) |
| Toàn bộ backend | `FL01`–`FL16` | `AC-26` | `DES-API-S17-001` §4 (PG/Redis thật, 0 H2) | N/A | `FEAT-90`, `TASK-837..843` | **PASS** (`TR-S17-001` v1.1) |
| Toàn bộ frontend | `FL01`–`FL16` | `AC-27` | `DES-UI-S17-001` §5 (5 viewports, 0 `.spec.ts`) | `SCR-S17-00..19` | `FEAT-90`, `TASK-837..843` | **PASS** (`TR-S17-001` v1.1) |
| `US-ACC-34`, `BR-A25`, `BR-A26`, `EC-15` | `FL16-S01`, `FL16-S02` | `AC-28` | `SOL-S17-001` §3.2 (`Form/DocTpl Seeders`) | `SCR-S17-18` / `ACT-S17-077`, `078` | `FEAT-90`, `TASK-839`, `TASK-843` | **PASS** (`TR-S17-001` v1.1) |
| `US-ACC-35`, `BR-A25`, `BR-A26` | `FL16-S01`, `FL16-S02` | `AC-29` | `SOL-S17-001` §3.2 (`Catalog/COA/Matrix/Policy Seeders`) | `SCR-S17-18` / `ACT-S17-077`, `078` | `FEAT-90`, `TASK-839`, `TASK-843` | **PASS** (`TR-S17-001` v1.1) |
| `US-ACC-36`, `BR-A25`, `BR-A27` | `FL13-S02`, `FL16-S01`, `FL16-S02` | `AC-30` | `SOL-S17-001` §3.2 (`WorkflowAccountingDefinitionSeeder`) | `SCR-S17-18` / `ACT-S17-068`, `077`, `078` | `FEAT-90`, `TASK-839`, `TASK-843` | **PASS** (`TR-S17-001` v1.1) |
| `US-ACC-37`, `BR-A28`, `EC-16` | `FL16-S03`, `FL16-S04` | `AC-31` | `SOL-S17-001` §3.2 (`AccountingDemoDataSeeder`, `is_demo_data`) | `SCR-S17-18` / `ACT-S17-079`, `080` | `FEAT-90`, `TASK-839`, `TASK-843` | **PASS** (`TR-S17-001` v1.1) |

---

## 2. Lịch Sử Phiên Bản

| Phiên bản | Ngày | Thay đổi | Người thực hiện / Trạng thái |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-28 | Khởi tạo ma trận truy vết phủ `AC-01..31`, `BR-A01..28`, `EC-01..18`, `US-ACC-01..37` và 80 thao tác `FL01-S01..FL16-S04` | `sdlc-pm` / Draft — Self-reviewed |
| 1.0 | 2027-01-02 | Hoàn tất triển khai `FEAT-90` / `TASK-837..843`, xác minh `AC-01..31` đạt tại `TR-S17-001` v1.1 (`AccountingIntegrationTest` 4/4 PG16+Redis7, Arch/Reg 12/12, API 52/52, Browser R2 34/34) & `REV-S17-002` v1.1 PASS | `sdlc-pm` / Verified |
