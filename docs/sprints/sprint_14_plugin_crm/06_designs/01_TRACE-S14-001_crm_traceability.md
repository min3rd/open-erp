# TRACE-S14-001 — Ma Trận Truy Vết AC ↔ US ↔ BR ↔ Luồng ↔ EC ↔ DES ↔ Test Dự Kiến (Sprint 14)

| Thuộc tính | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TRACE-S14-001 / Traceability Matrix / Sprint 14 (`sprint_14_plugin_crm`) |
| Trạng thái / phiên bản / ngày | Design Ready — PM Gate DES PASS có điều kiện (REV-S14-002, 2026-12-22); Owner-confirmed 2026-12-22; đồng bộ thiết kế với triển khai thực tế + TR-S14-001 1.2 (QA Pass) 2026-12-23; **bổ sung 1.3 (2026-12-28): đồng bộ carry-over Sprint 15 — `BUG-836`/`TASK-827` AC-21 wording (khớp `CONF-S14-001` 3.1 + `DES-API-S14-001` 1.4 §5.3 + code), ghi chú `BUG-815`/`TASK-824`, `BUG-832`/`TASK-825`, `BUG-837`/`TASK-828`; giữ nguyên ma trận 34 AC/32 US/24 BR/13 EC/10 luồng** — không tạo approval mới / `1.3` / `2026-12-28` |
| Owner / reviewer | `sdlc-architect` / PM Gate DES — **PASS có điều kiện** (`REV-S14-002`, 2026-12-22); independent design reviewer **Pending** (chưa review độc lập). Bản 1.2 đồng bộ thiết kế với triển khai thực tế + TR-S14-001 1.2; bản 1.3 đồng bộ văn bản carry-over Sprint 15 (`BUG-836` + ghi chú `BUG-815`/`BUG-832`/`BUG-837`, `TASK-824/825/827/828`) — giữ nguyên Gate DES `REV-S14-002` 1.0, không tạo approval mới, không đổi Owner acceptance/QA verdict; ma trận 34 AC/32 US/24 BR/13 EC/10 luồng không đổi |
| Đầu vào | [CONF-S14-001](../04_confirmation/01_CONF-S14-001_sprint_14_scope_and_ac.md) 3.0 (+ 3.1 đồng bộ văn bản AC-21); [ANL-S14-001](../02_analysis/01_ANL-S14-001_crm_customer_workflows.md) 1.1; [SOL-S14-001](../05_solutions/01_SOL-S14-001_crm_module_solution.md) 1.1; [ADR-S14-001](../05_solutions/02_ADR-S14-001_crm_module_11_modular_monolith.md) 1.1; [ADR-S14-002](../05_solutions/03_ADR-S14-002_crm_inprocess_integration_contracts.md) 1.4; [DES-ARCH-S14-001](./architecture/01_DES-ARCH-S14-001_crm_module_architecture.md) 1.3; [DES-DB-S14-001](./db/01_DES-DB-S14-001_crm_database_design.md) 1.3; [DES-API-S14-001](./api/01_DES-API-S14-001_crm_api_design.md) 1.4; [DES-UI-S14-001](./ui/01_DES-UI-S14-001_crm_ui_design.md) 1.2; [TR-S14-001](../08_testing/01_TR-S14-001_crm_module_acceptance.md) 1.2; [REV-S14-001](../09_review/01_REV-S14-001_sprint_14_analysis_design_review.md) 1.0; [REV-S14-002](../09_review/02_REV-S14-002_design_gate.md) 1.0; [REV-S14-003](../09_review/03_REV-S14-003_dod_gate.md) 1.3; [REV-S14-005](../09_review/05_REV-S14-005_independent_review_rereview.md) 1.0 §3.4 (`IR-05`/`IR-06`); [BUG-815](../07_items/BUG-815_inventory_bin_mode_availability_reservation_mismatch.md); [BUG-832](../07_items/BUG-832_crm_receivables_aging_race_processed_events_500.md); [BUG-836](../07_items/BUG-836_ac21_account_merge_wording_reconciliation.md); [BUG-837](../07_items/BUG-837_host_dist_tailwind_deviation.md); [TASK-824](../../sprint_15_plugin_purchasing/07_items/TASK-824_fix_bug_815_inventory_bin_aware_availability_reservation.md); [TASK-825](../../sprint_15_plugin_purchasing/07_items/TASK-825_fix_bug_832_receivables_aging_processed_events_race.md); [TASK-827](../../sprint_15_plugin_purchasing/07_items/TASK-827_reconcile_bug_836_ac21_des_api_trace_wording.md); [TASK-828](../../sprint_15_plugin_purchasing/07_items/TASK-828_fix_bug_837_tailwind_content_scope_host_image.md) |
| Đọc trước / đọc tiếp | Đọc trước: 05 (`SOL`, `ADR-S14-001`, `ADR-S14-002`) → 06 (`DES-ARCH`, `DES-DB`, `DES-API`, `DES-UI`). Đọc tiếp: PM kiểm Gate DES; sau đó mở `07_items/` và `08_testing/` (chưa tạo) |

**Lịch sử phiên bản**

| Phiên bản | Ngày | Người thực hiện | Nội dung |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-22 | `sdlc-architect` | Lập ma trận 33 AC ↔ 31 US ↔ 23 BR ↔ 10 luồng ↔ 12 EC ↔ DES ↔ test dự kiến; đánh dấu AC Pending Owner confirmation; test plan/Not Run |
| 1.1 | 2026-12-22 | `sdlc-architect` / PM Gate DES | Cập nhật Owner confirmation 2026-12-22: 34 AC ↔ 32 US ↔ 24 BR ↔ 10 luồng ↔ 13 EC; thêm `AC-34`/`US-S14-32`/`BR-C24`/`EC-13` (Referral chỉ lưu người giới thiệu), role matrix/test, bỏ nhãn Pending; PM Gate DES PASS có điều kiện (`REV-S14-002`), independent reviewer Pending; giữ 1.0 lịch sử |
| 1.2 | 2026-12-23 | `sdlc-architect` | **Đồng bộ thiết kế với triển khai thực tế + `TR-S14-001` 1.2 (QA Pass)** — không tạo approval mới, giữ nguyên ma trận 34 AC / 32 US / 24 BR / 13 EC / 10 luồng, 0 mồ côi; thêm §7 ghi kết quả thực thi test/QA (143/143 backend, 34/34 AC Pass), ghi chú deviation/additive (CSV-only, `DEV-S14-ROUTE-01`, B3/B4/B5, `BUG-815`, `TASK-816`/`BUG-824`, `downloadUrl`/`templateCode`); cập nhật §4/§5 chú thích trạng thái thực tế; giữ 1.0/1.1 lịch sử |
| 1.3 | 2026-12-28 | `sdlc-architect` | **Đồng bộ carry-over Sprint 15 — không đổi ma trận 34 AC / 32 US / 24 BR / 13 EC / 10 luồng, 0 mồ côi** — không tạo approval mới, giữ Gate DES `REV-S14-002` 1.0: thêm §7.5 ghi `BUG-836`/`TASK-827` (AC-21 wording khớp `CONF-S14-001` 3.1 + `DES-API-S14-001` 1.4 §5.3 + code `CrmAccountService.java:703-727`; không đổi hành vi/scope), ghi chú `BUG-815`/`TASK-824` (bin-aware reservation design), `BUG-832`/`TASK-825` (idempotency `evaluateReceivables`), `BUG-837`/`TASK-828` (Tailwind content scope); cập nhật dòng `AC-21` thêm tham chiếu `DES-API` §5.3/`ADR-S14-002` §13.9 (không đổi số dòng/cột ma trận); giữ 1.0–1.2 lịch sử; chưa khẳng định code/QA carry-over đã chạy |

> **Lưu ý phạm vi:** Bản 1.1 (2026-12-22) là **docs-only**; PM đã mở `07_items/` (`FEAT-88`, `TASK-804..816`) và `08_testing/` sau Gate DES; khi đó **chưa chạy** bất kỳ test/QA nào. **Bản 1.2 (2026-12-23):** triển khai đã hoàn tất và được QA kiểm chứng theo `TR-S14-001` 1.2 (QA Pass — 34/34 AC Pass, 0 Critical/High mở); kết quả thực tế và ghi chú deviation/additive ghi tại **§7**; ma trận AC/US/BR/EC giữ nguyên, 0 mồ côi. Gate DES `REV-S14-002` 1.0 giữ nguyên; không tạo approval mới; Owner acceptance vẫn "Chưa nghiệm thu".

---

## 1. Ma Trận Truy Vết Theo AC (AC-01 – AC-34)

> Cột **Trạng thái**: `Kế thừa APPROVED 1.0 (2026-11-15)` = phần nghiệp vụ cốt lõi kế thừa bản 1.0; `APPROVED delta — Owner-confirmed 2026-12-22` = AC sửa/bổ sung đã được Chủ dự án xác nhận interactive 2026-12-22 theo `CONF-S14-001` 3.0 (`AC-01/02/07/09/11/14/17/18/19/20/21/22/23`, `AC-24..AC-34`); các NFR ghi thêm `Theo rule hiện hành`. **Independent reviewer Pending** (không thay thế xác nhận độc lập).

| AC | US | BR | Luồng | EC | DES / ADR tham chiếu | Test dự kiến (chưa chạy) | Trạng thái |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `AC-01` | `US-S14-01`, `US-S14-04`, `US-S14-21`, `US-S14-24`, `US-S14-25`, `US-S14-32` | `BR-C01`, `BR-C14`, `BR-C16`, `BR-C24` | 1, 4, 8 | `EC-09`, `EC-13` | `DES-ARCH` §3, §5.1; `DES-DB` §1, §5; `DES-API` §1.1, §4; `DES-UI` §2.3 | `TC-S14-001` — `CrmRlsIntegrationTest`, `CrmApiContractIntegrationTest` | APPROVED delta — Owner-confirmed 2026-12-22 (phần sửa) |
| `AC-02` | `US-S14-09`, `US-S14-11`, `US-S14-17`, `US-S14-26`, `US-S14-27` | `BR-C14`, `BR-C17` | 3, 4, 9, 10 | `EC-03` | `ADR-S14-001` §2–§3; `ADR-S14-002` §1–§3, §8–§12; `DES-ARCH` §1–§3; `DES-DB` §1, §6 | `TC-S14-002` — `CrmApiContractIntegrationTest`, `CrmModuleLifecycleIntegrationTest` | APPROVED delta — Owner-confirmed 2026-12-22 (phần sửa) |
| `AC-03` | `US-S14-01`, `US-S14-02` | `BR-C02` | 1 | `EC-04` | `DES-DB` §3.2; `DES-API` §5.2; `DES-UI` §3, §8 | `TC-S14-003` — `CrmLeadApiIntegrationTest` | Kế thừa APPROVED 1.0 (2026-11-15) |
| `AC-04` | `US-S14-03` | `BR-C02`, `BR-C03` | 1 | `EC-04` | `DES-ARCH` §2.3; `DES-DB` §3.2; `DES-API` §5.2; `DES-UI` §2.2 | `TC-S14-004` — `CrmLeadApiIntegrationTest` | Kế thừa APPROVED 1.0 (2026-11-15) |
| `AC-05` | `US-S14-04`, `US-S14-05`, `US-S14-23` | `BR-C01`, `BR-C02` | 1, 7 | `EC-04` | `DES-DB` §3.2; `DES-API` §5.3; `DES-UI` §2.1, §3, §6 | `TC-S14-005` — `CrmAccountApiIntegrationTest` | Kế thừa APPROVED 1.0 (2026-11-15) |
| `AC-06` | `US-S14-06`, `US-S14-07` | `BR-C04` | 2 | `EC-08` | `DES-DB` §3.2; `DES-API` §5.4; `DES-UI` §2.3, §3 | `TC-S14-006` — `CrmOpportunityApiIntegrationTest` | Kế thừa APPROVED 1.0 (2026-11-15) |
| `AC-07` | `US-S14-08`, `US-S14-09` | `BR-C05`, `BR-C06` | 3 | `EC-08` | `ADR-S14-002` §2.1; `DES-DB` §3.2; `DES-API` §5.5–§5.6; `DES-UI` §3 | `TC-S14-007` — `CrmQuotationApiIntegrationTest` | APPROVED delta — Owner-confirmed 2026-12-22 (phần sửa) |
| `AC-08` | `US-S14-10` | `BR-C13`, `BR-C15` | 3, 8 | `EC-08` | `ADR-S14-002` §4; `DES-API` §5.6; `DES-DB` §3.3; `DES-UI` §3 | `TC-S14-008` — `CrmQuotationApiIntegrationTest` | Kế thừa APPROVED 1.0 (2026-11-15) |
| `AC-09` | `US-S14-11`, `US-S14-13` | `BR-C05`, `BR-C08`, `BR-C14` | 4 | `EC-02`, `EC-03` | `ADR-S14-002` §2.2, §8–§10; `DES-ARCH` §2.1, §3; `DES-API` §5.7 | `TC-S14-009` — `CrmSalesOrderApiIntegrationTest` | APPROVED delta — Owner-confirmed 2026-12-22 (phần sửa) |
| `AC-10` | `US-S14-12`, `US-S14-13` | `BR-C07` | 4 | `EC-01` | `DES-ARCH` §3, §5.1; `DES-DB` §3.2, §5.4; `DES-API` §5.7 | `TC-S14-010` — `CrmCreditConcurrencyIntegrationTest` | Kế thừa APPROVED 1.0 (2026-11-15) |
| `AC-11` | `US-S14-13` | `BR-C08` | 4 | `EC-02` | `ADR-S14-002` §2.2; `DES-API` §5.7; `DES-DB` §5.4 | `TC-S14-011` — `CrmSalesOrderApiIntegrationTest` | APPROVED delta — Owner-confirmed 2026-12-22 (phần sửa) |
| `AC-12` | `US-S14-14` | `BR-C13`, `BR-C16` | 5 | `EC-05` | `DES-DB` §3.2, §3.3; `DES-API` §5.8; `ADR-S14-002` §8 | `TC-S14-012` — `CrmContractArApiIntegrationTest` | Kế thừa APPROVED 1.0 (2026-11-15) |
| `AC-13` | `US-S14-15`, `US-S14-16` | `BR-C09`, `BR-C16` | 5 | `EC-05` | `DES-DB` §3.2, §5.3; `DES-API` §5.9; `DES-UI` §3 | `TC-S14-013` — `CrmContractArApiIntegrationTest` | Kế thừa APPROVED 1.0 (2026-11-15) |
| `AC-14` | `US-S14-17` | `BR-C10`, `BR-C11`, `BR-C13` | 6 | `EC-06`, `EC-07` | `ADR-S14-002` §2.3, §9–§10; `DES-DB` §3.2; `DES-API` §5.10; `DES-UI` §3 | `TC-S14-014` — `CrmRmaApiIntegrationTest` | APPROVED delta — Owner-confirmed 2026-12-22 (phần sửa) |
| `AC-15` | `US-S14-18`, `US-S14-19` | `BR-C12` | 7 | `EC-10` | `DES-DB` §3.2; `DES-API` §5.11; `ADR-S14-002` §6, §8 | `TC-S14-015` — `CrmTicketApiIntegrationTest` | Kế thừa APPROVED 1.0 (2026-11-15) |
| `AC-16` | `US-S14-20` | `BR-C01`, `BR-C16` | 2, 4, 5, 7 | `EC-05` | `DES-API` §5.13; `DES-ARCH` §6; `DES-DB` §3.2; `DES-UI` §3 | `TC-S14-016` — `CrmReportApiIntegrationTest` | Kế thừa APPROVED 1.0 (2026-11-15) |
| `AC-17` | `US-S14-01`, `US-S14-09`, `US-S14-11`, `US-S14-17`, `US-S14-21`, `US-S14-25`, `US-S14-32` | `BR-C14`, `BR-C16`, `BR-C24` | 4, 10 | `EC-03`, `EC-13` | `DES-API` §1–§4, §7; `DES-DB` §6 | `TC-S14-017` — `CrmApiContractIntegrationTest` | APPROVED delta — Owner-confirmed 2026-12-22 (phần sửa) |
| `AC-18` | `US-S14-21`, `US-S14-22` | `BR-C01`, `BR-C14` | 1, 2, 3, 4, 5, 6, 7, 10 | `EC-09` | `DES-UI` §3, §4.5, §8; `DES-API` §4, §5 | `TC-S14-018` — QA Dual-Mode + `CrmApiContractIntegrationTest` | APPROVED delta — Owner-confirmed 2026-12-22 (phần sửa) |
| `AC-19` | `US-S14-04`, `US-S14-05`, `US-S14-21`, `US-S14-22`, `US-S14-23`, `US-S14-25`, `US-S14-26`, `US-S14-27`, `US-S14-32` | `BR-C14`, `BR-C16` | 1, 2, 3, 4, 5, 6, 7, 8, 9, 10 | `EC-09`, `EC-13` | `DES-UI` §1, §2, §4.6, §6, §8 | `TC-S14-019` — QA Dual-Mode (URL/i18n/Zero-Emoji) | APPROVED delta — Owner-confirmed 2026-12-22 (phần sửa); NFR Theo rule hiện hành |
| `AC-20` | `US-S14-01`–`US-S14-32` | `BR-C14`, `BR-C16`, `BR-C24` | 1, 2, 3, 4, 5, 6, 7, 8, 9, 10 | `EC-01`, `EC-03`, `EC-06`, `EC-07`, `EC-09`, `EC-11`, `EC-12`, `EC-13` | `DES-API` §7; `DES-UI` §8; `TRACE-S14-001` §4 | `TC-S14-020` — toàn bộ test backend PostgreSQL/Redis + QA Dual-Mode + 1 `TR-S14-001` | APPROVED delta — Owner-confirmed 2026-12-22 (phần sửa); NFR Theo rule hiện hành |
| `AC-21` | `US-S14-10`, `US-S14-12`, `US-S14-17`, `US-S14-25` | `BR-C13`, `BR-C15`, `BR-C16` | 8 | `EC-09` | `DES-ARCH` §5.1; `DES-DB` §3.3, §5.3; `DES-API` §5.3 (merge: SoD/workflow khi có công nợ mở chưa duyệt — 1.4), §5.6, §5.7, §5.10, §5.15; `ADR-S14-002` §4, §4.4; `ADR-S14-002` §13.9 (1.4) | `TC-S14-021` — `CrmAuditApiIntegrationTest`, `CrmApiContractIntegrationTest` | APPROVED delta — Owner-confirmed 2026-12-22 (phần sửa); wording 1.3 đồng bộ `CONF-S14-001` 3.1 (`BUG-836`) |
| `AC-22` | `US-S14-26` | `BR-C17`, `BR-C18` | 9 | — | `ADR-S14-002` §5; `DES-DB` §3.2, §3.3; `DES-API` §5.14; `DES-UI` §3 | `TC-S14-022` — `CrmFormIntegrationTest` | APPROVED delta — Owner-confirmed 2026-12-22 (phần sửa) |
| `AC-23` | `US-S14-27` | `BR-C19` | 10 | — | `ADR-S14-002` §3; `DES-DB` §3.3; `DES-API` §5.16; `DES-UI` §3 | `TC-S14-023` — `CrmDocumentApiIntegrationTest` | APPROVED delta — Owner-confirmed 2026-12-22 (phần sửa) |
| `AC-24` | `US-S14-24` | `BR-C14` | 1, 2, 3, 4, 5, 6, 7, 8, 9, 10 | `EC-03` | `ADR-S14-001` §2–§6; `ADR-S14-002` §1; `DES-ARCH` §1, §4; `DES-DB` §2; `DES-API` §1.1 | `TC-S14-024` — `CrmModuleLifecycleIntegrationTest` | APPROVED delta — Owner-confirmed 2026-12-22 |
| `AC-25` | `US-S14-28`, `US-S14-29` | `BR-C20`, `BR-C21` | 1, 3, 4 | `EC-04`, `EC-11` | `SOL` §5.4; `ADR-S14-002` §2.1, §2.2; `DES-DB` §3.2; `DES-API` §5.2, §5.7; `DES-UI` §3 | `TC-S14-025` — `CrmSalesOrderApiIntegrationTest`, `CrmLeadApiIntegrationTest` | APPROVED delta — Owner-confirmed 2026-12-22 |
| `AC-26` | `US-S14-17`, `US-S14-30` | `BR-C11`, `BR-C22` | 6 | `EC-06`, `EC-07`, `EC-12` | `SOL` §5.5; `ADR-S14-002` §2.3, §9; `DES-DB` §3.2; `DES-API` §5.10; `DES-UI` §3 | `TC-S14-026` — `CrmRmaApiIntegrationTest` | APPROVED delta — Owner-confirmed 2026-12-22 |
| `AC-27` | `US-S14-19`, `US-S14-31` | `BR-C23` | 7 | `EC-12` | `ADR-S14-002` §5, §6; `DES-DB` §3.2; `DES-API` §5.11; `DES-UI` §3 | `TC-S14-027` — `CrmTicketApiIntegrationTest` | APPROVED delta — Owner-confirmed 2026-12-22 |
| `AC-28` | `US-S14-24` | `BR-C01`, `BR-C13`, `BR-C20`, `BR-C21`, `BR-C23` | 1, 4, 7, 8 | `EC-11` | `SOL` §5.4; `DES-DB` §3.1; `DES-API` §5.14; `DES-UI` §3, §5 | `TC-S14-028` — `CrmSettingsApiIntegrationTest` | APPROVED delta — Owner-confirmed 2026-12-22 |
| `AC-29` | `US-S14-04`, `US-S14-05`, `US-S14-21`, `US-S14-22`, `US-S14-23`, `US-S14-29` | `BR-C01`, `BR-C14` | 1, 2, 3, 4, 5, 6, 7, 9, 10 | `EC-11` | `DES-UI` §5, §2.3; `DES-API` §1.1; `DES-ARCH` §1 | `TC-S14-029` — QA Dual-Mode (Context Continuity) | APPROVED delta — Owner-confirmed 2026-12-22; NFR Theo rule hiện hành |
| `AC-30` | `US-S14-21`, `US-S14-22`, `US-S14-23`, `US-S14-24`, `US-S14-26`, `US-S14-32` | `BR-C14`, `BR-C17`, `BR-C24` | 1, 2, 3, 4, 5, 6, 7, 8, 9, 10 | `EC-06`, `EC-07` | `DES-UI` §4.1–§4.4, §3.1; `DES-API` §2 | `TC-S14-030` — QA Dual-Mode (header/filter/form bounding box) | APPROVED delta — Owner-confirmed 2026-12-22; NFR Theo rule hiện hành |
| `AC-31` | `US-S14-04`, `US-S14-07`, `US-S14-21`, `US-S14-22`, `US-S14-23`, `US-S14-25` | `BR-C14` | 1, 2, 3, 4, 5, 6, 7, 8, 9, 10 | `EC-08`, `EC-09` | `DES-UI` §2.1–§2.3; `DES-ARCH` §4; `DES-API` §5.1 | `TC-S14-031` — QA Dual-Mode (route alias/URL state) | APPROVED delta — Owner-confirmed 2026-12-22; NFR Theo rule hiện hành |
| `AC-32` | `US-S14-21`, `US-S14-22`, `US-S14-23`, `US-S14-25`, `US-S14-26`, `US-S14-32` | `BR-C16`, `BR-C24` | 1, 2, 3, 4, 5, 6, 7, 8, 9, 10 | `EC-09` | `DES-UI` §6; `ui_ux_standards` §8 | `TC-S14-032` — QA Dual-Mode (stable ID audit bằng `#id`) | APPROVED delta — Owner-confirmed 2026-12-22; NFR Theo rule hiện hành |
| `AC-33` | `US-S14-23`, `US-S14-27` | `BR-C14` | 1, 2, 3, 4, 5, 6, 7, 8, 9, 10 | — | `DES-UI` §7, §8; `DES-ARCH` §4.2; `ADR-S14-001` §5.1 | `TC-S14-033` — QA/curl md5/header + `build-web-sme` (11/11 module) | APPROVED delta — Owner-confirmed 2026-12-22; NFR Theo rule hiện hành |
| `AC-34` | `US-S14-32` | `BR-C24` | 1, 7 | `EC-13` | `DES-DB` §2.2, §3.2, §3.4; `DES-API` §1.4–§1.5, §2, §3, §5.2–§5.3; `DES-UI` §4.4, §4.5, §6.2, §9; `DES-ARCH` §5.1 | `TC-S14-034` — `CrmLeadApiIntegrationTest`, `CrmAccountApiIntegrationTest`, QA Dual-Mode Referral | APPROVED delta — Owner-confirmed 2026-12-22; NFR Theo rule hiện hành |

---

## 2. Đối Soát Phủ (Reverse Coverage)

### 2.1. User Stories (`US-S14-01` – `US-S14-32`)

| US | AC tham chiếu | US | AC tham chiếu |
| :--- | :--- | :--- | :--- |
| `US-S14-01` | `AC-01`, `AC-03`, `AC-17` | `US-S14-17` | `AC-02`, `AC-14`, `AC-17`, `AC-21`, `AC-26` |
| `US-S14-02` | `AC-03` | `US-S14-18` | `AC-15` |
| `US-S14-03` | `AC-04` | `US-S14-19` | `AC-15`, `AC-27` |
| `US-S14-04` | `AC-01`, `AC-05`, `AC-19`, `AC-29`, `AC-31` | `US-S14-20` | `AC-16` |
| `US-S14-05` | `AC-05`, `AC-19`, `AC-29` | `US-S14-21` | `AC-01`, `AC-17`, `AC-18`, `AC-19`, `AC-29`, `AC-30`, `AC-31`, `AC-32` |
| `US-S14-06` | `AC-06` | `US-S14-22` | `AC-18`, `AC-19`, `AC-29`, `AC-30`, `AC-31`, `AC-32` |
| `US-S14-07` | `AC-06`, `AC-31` | `US-S14-23` | `AC-05`, `AC-19`, `AC-29`, `AC-30`, `AC-31`, `AC-32`, `AC-33` |
| `US-S14-08` | `AC-07` | `US-S14-24` | `AC-01`, `AC-24`, `AC-28`, `AC-30` |
| `US-S14-09` | `AC-02`, `AC-07`, `AC-17` | `US-S14-25` | `AC-01`, `AC-17`, `AC-19`, `AC-21`, `AC-31`, `AC-32` |
| `US-S14-10` | `AC-08`, `AC-21` | `US-S14-26` | `AC-02`, `AC-19`, `AC-22`, `AC-30`, `AC-32` |
| `US-S14-11` | `AC-02`, `AC-09`, `AC-17` | `US-S14-27` | `AC-02`, `AC-19`, `AC-23`, `AC-33` |
| `US-S14-12` | `AC-10`, `AC-21` | `US-S14-28` | `AC-25` |
| `US-S14-13` | `AC-09`, `AC-10`, `AC-11` | `US-S14-29` | `AC-25`, `AC-29` |
| `US-S14-14` | `AC-12` | `US-S14-30` | `AC-26` |
| `US-S14-15` | `AC-13` | `US-S14-31` | `AC-27` |
| `US-S14-16` | `AC-13` | `US-S14-32` | `AC-01`, `AC-17`, `AC-19`, `AC-20`, `AC-30`, `AC-32`, `AC-34` |

- **Phủ:** 32/32 US có ít nhất 1 AC tham chiếu; 0 US mồ côi. Referral chỉ lưu người giới thiệu là trong phạm vi (`US-S14-32`, `BR-C24`, `AC-34`); **tính/thu chi hoa hồng (công thức/phiếu/ledger)** là Out-of-Scope phase sau (xem §5).

### 2.2. Business Rules (`BR-C01` – `BR-C24`)

| BR | AC tham chiếu | BR | AC tham chiếu |
| :--- | :--- | :--- | :--- |
| `BR-C01` | `AC-01`, `AC-05`, `AC-16`, `AC-28`, `AC-29` | `BR-C13` | `AC-08`, `AC-12`, `AC-14`, `AC-21`, `AC-28` |
| `BR-C02` | `AC-03`, `AC-04`, `AC-05` | `BR-C14` | `AC-01`, `AC-02`, `AC-09`, `AC-17`, `AC-18`, `AC-19`, `AC-20`, `AC-24`, `AC-29`, `AC-30`, `AC-31`, `AC-33` |
| `BR-C03` | `AC-04` | `BR-C15` | `AC-08`, `AC-21` |
| `BR-C04` | `AC-06` | `BR-C16` | `AC-01`, `AC-12`, `AC-13`, `AC-16`, `AC-17`, `AC-18`, `AC-19`, `AC-20`, `AC-21`, `AC-32` |
| `BR-C05` | `AC-07`, `AC-09` | `BR-C17` | `AC-02`, `AC-22`, `AC-30` |
| `BR-C06` | `AC-07` | `BR-C18` | `AC-22` |
| `BR-C07` | `AC-10` | `BR-C19` | `AC-23` |
| `BR-C08` | `AC-09`, `AC-11` | `BR-C20` | `AC-25`, `AC-28` |
| `BR-C09` | `AC-13` | `BR-C21` | `AC-25`, `AC-28` |
| `BR-C10` | `AC-14` | `BR-C22` | `AC-26` |
| `BR-C11` | `AC-14`, `AC-26` | `BR-C23` | `AC-27`, `AC-28` |
| `BR-C12` | `AC-15` | `BR-C24` | `AC-01`, `AC-17`, `AC-20`, `AC-30`, `AC-32`, `AC-34` |

- **Phủ:** 24/24 BR có ít nhất 1 AC tham chiếu; 0 BR mồ côi.

### 2.3. Edge Cases (`EC-01` – `EC-13`) & Luồng (`1` – `10`)

| EC | AC tham chiếu | Luồng | AC tham chiếu |
| :--- | :--- | :--- | :--- |
| `EC-01` | `AC-10`, `AC-20` | Luồng 1 — Lead/Duplicate/Routing/Convert/Direct path | `AC-01`, `AC-03`, `AC-04`, `AC-05`, `AC-18`, `AC-19`, `AC-20`, `AC-24`, `AC-25`, `AC-28`, `AC-29`, `AC-30`, `AC-31`, `AC-32`, `AC-33`, `AC-34` |
| `EC-02` | `AC-09`, `AC-11` | Luồng 2 — Opportunity Pipeline & Forecast | `AC-06`, `AC-16`, `AC-18`, `AC-19`, `AC-20`, `AC-24`, `AC-29`, `AC-30`, `AC-31`, `AC-32`, `AC-33` |
| `EC-03` | `AC-02`, `AC-09`, `AC-17`, `AC-20`, `AC-24` | Luồng 3 — Price List/Quotation/Versioning | `AC-02`, `AC-07`, `AC-08`, `AC-18`, `AC-19`, `AC-20`, `AC-24`, `AC-25`, `AC-29`, `AC-30`, `AC-31`, `AC-32`, `AC-33` |
| `EC-04` | `AC-03`, `AC-04`, `AC-05`, `AC-25` | Luồng 4 — Sales Order/Credit/Inventory/Pre-order | `AC-01`, `AC-02`, `AC-09`, `AC-10`, `AC-11`, `AC-16`, `AC-17`, `AC-18`, `AC-19`, `AC-20`, `AC-24`, `AC-25`, `AC-28`, `AC-29`, `AC-30`, `AC-31`, `AC-32`, `AC-33` |
| `EC-05` | `AC-12`, `AC-13`, `AC-16` | Luồng 5 — Contract & AR | `AC-12`, `AC-13`, `AC-16`, `AC-18`, `AC-19`, `AC-20`, `AC-24`, `AC-29`, `AC-30`, `AC-31`, `AC-32`, `AC-33` |
| `EC-06` | `AC-14`, `AC-20`, `AC-26`, `AC-30` | Luồng 6 — RMA khép kín | `AC-14`, `AC-18`, `AC-19`, `AC-20`, `AC-24`, `AC-26`, `AC-29`, `AC-30`, `AC-31`, `AC-32`, `AC-33` |
| `EC-07` | `AC-14`, `AC-20`, `AC-26`, `AC-30` | Luồng 7 — Activities, Ticket SLA & CSAT | `AC-05`, `AC-15`, `AC-16`, `AC-18`, `AC-19`, `AC-20`, `AC-24`, `AC-27`, `AC-28`, `AC-29`, `AC-30`, `AC-31`, `AC-32`, `AC-33`, `AC-34` |
| `EC-08` | `AC-06`, `AC-07`, `AC-08`, `AC-31` | Luồng 8 — DOA/SoD & 4-layer audit | `AC-01`, `AC-08`, `AC-18`, `AC-19`, `AC-20`, `AC-21`, `AC-24`, `AC-28`, `AC-29`, `AC-30`, `AC-31`, `AC-32`, `AC-33` |
| `EC-09` | `AC-01`, `AC-18`, `AC-19`, `AC-20`, `AC-21`, `AC-31`, `AC-32` | Luồng 9 — Dynamic Form Builder | `AC-02`, `AC-18`, `AC-19`, `AC-20`, `AC-22`, `AC-24`, `AC-29`, `AC-30`, `AC-31`, `AC-32`, `AC-33` |
| `EC-10` | `AC-15` | Luồng 10 — Document output/email | `AC-02`, `AC-18`, `AC-19`, `AC-20`, `AC-23`, `AC-24`, `AC-29`, `AC-30`, `AC-31`, `AC-32`, `AC-33` |
| `EC-11` | `AC-20`, `AC-25`, `AC-28`, `AC-29` | — | — |
| `EC-12` | `AC-20`, `AC-26`, `AC-27` | — | — |
| `EC-13` | `AC-20`, `AC-34` | — | — |

- **Phủ:** 13/13 EC và 10/10 luồng có ít nhất 1 AC tham chiếu; 0 mồ côi.
- **Out-of-Scope:** **tính/thu chi hoa hồng tham chiếu (công thức/phiếu/ledger)** — Owner-confirmed 2026-12-22 chỉ lưu người giới thiệu (`AC-34`), phần tính/thu chi hoa hồng dời phase sau; không có AC/US/BR triển khai hoa hồng trong Sprint 14.

---

## 3. Tổng Hợp Coverage & Trạng Thái

| Nhóm | Tổng | Được AC tham chiếu | Mồ côi | Ghi chú |
| :--- | :---: | :---: | :---: | :--- |
| AC | 34 | 34 (100%) | 0 | Mỗi AC có US, BR, Luồng, DES, test dự kiến; EC có thể `—` khi không phù hợp (`AC-22`, `AC-23`, `AC-33`) |
| US (`US-S14-01`–`US-S14-32`) | 32 | 32 (100%) | 0 | 0 out-of-scope trong 32 US (Referral partial scope là in-scope) |
| BR (`BR-C01`–`BR-C24`) | 24 | 24 (100%) | 0 | 0 out-of-scope trong 24 BR |
| EC (`EC-01`–`EC-13`) | 13 | 13 (100%) | 0 | Tất cả có ít nhất 1 AC |
| Luồng (`1`–`10`) | 10 | 10 (100%) | 0 | Theo `ANL-S14-001` §2 |
| AC Owner-confirmed delta 2026-12-22 | — | — | — | `AC-24`–`AC-34` + phần sửa của `AC-01`, `AC-02`, `AC-07`, `AC-09`, `AC-11`, `AC-14`, `AC-17`, `AC-18`, `AC-19`, `AC-20`, `AC-21`, `AC-22`, `AC-23` (theo `CONF-S14-001` 3.0) |
| AC kế thừa APPROVED 1.0 | — | — | — | `AC-03`, `AC-04`, `AC-05`, `AC-06`, `AC-08`, `AC-10`, `AC-12`, `AC-13`, `AC-15`, `AC-16` (phần nghiệp vụ cốt lõi) |
| NFR rule hiện hành | — | — | — | Các tiêu chí UI/API/test/evidence theo rule hiện hành ghi "Theo rule hiện hành" (`AC-17`, `AC-19`, `AC-20`, `AC-29`–`AC-33`) |
| Independent reviewer | — | — | — | **Pending** — PM Gate DES PASS có điều kiện không thay thế review độc lập |

---

## 4. Test Plan Sơ Bộ (Kế Hoạch 1.1 — Đã Thực Thi Theo TR-S14-001 1.2; Kết Quả Ở §7)

> §4.1–§4.2 là kế hoạch dự kiến của bản 1.1; kết quả thực thi test/QA thực tế được ghi tại **§7**.

### 4.1. Backend — PostgreSQL 16 & Redis 7 thật

- **Nguyên tắc:** JUnit 5 + RestAssured với dữ liệu seeded/migrated; **cấm H2/in-memory mock DB**; **không viết `.spec.ts`**; mọi endpoint list/detail/subresource có test 200 đúng 4 khuôn mẫu, 400 filter/enum invalid, 401/403 scope/module disabled, 404, 409 nghiệp vụ, **không 500**.
- **Module lifecycle/registry:** `CrmModuleLifecycleIntegrationTest` — boot 11 PU; `ModuleRegistry` 11 module, 157 module permission/159 tổng; `tenant_modules` 11 row; manifest `/apps/crm`; toggle off → API 403 `MODULE_DISABLED_FOR_TENANT`, data giữ; bật lại phục hồi; dependency conflict.
- **RLS/cross-tenant:** `CrmRlsIntegrationTest` — 41 bảng `crm_*` ENABLE/FORCE RLS; GUC thiếu fail-closed; tenant A không đọc/ghi tenant B dưới `openerp_app`; append-only trigger/grant; 0 dòng khi thiếu context.
- **Domain/API:** các class tại `DES-API-S14-001` §7.1 (`CrmLeadApiIntegrationTest`, `CrmAccountApiIntegrationTest`, `CrmOpportunityApiIntegrationTest`, `CrmQuotationApiIntegrationTest`, `CrmSalesOrderApiIntegrationTest`, `CrmContractArApiIntegrationTest`, `CrmRmaApiIntegrationTest`, `CrmTicketApiIntegrationTest`, `CrmSettingsApiIntegrationTest`, `CrmFormIntegrationTest`, `CrmAuditApiIntegrationTest`, `CrmDocumentApiIntegrationTest`, `CrmReportApiIntegrationTest`, `CrmApiContractIntegrationTest`).
- **Roles/Permissions & Referral:** `CrmRolePermissionIntegrationTest` (seed 3 vai trò mới `CFO`/`BRANCH_MANAGER`/`AUDITOR` + mapping 9 vai trò; Auditor chỉ đọc/export; SoD self-approval chặn), `CrmLeadApiIntegrationTest`/`CrmAccountApiIntegrationTest` (4 loại `referrer_type`, validate/data scope/self-ref/audit, snapshot fallback, không bảng/endpoint hoa hồng, không PII trong outbox).
- **Concurrency credit:** `CrmCreditConcurrencyIntegrationTest` — 5 request xác nhận SO đồng thời cùng account còn đủ 1 slot; đúng 1 thành công (hoặc chuyển credit override), 0 vượt hạn mức; kiểm `crm_credit_snapshots` lock/kết quả.
- **Outbox/idempotency:** `CrmOutboxIdempotencyIntegrationTest` — publish trong transaction, rollback không để event; handler idempotent `event_id`; reserve/release/receipt/RMA/email trùng `idempotencyKey`; không double ledger; retry/backoff; payload không log.
- **In-process contracts:** inventory reserve rollback khi thiếu hàng; cancel release; RMA `RETURN_IN` event → STOCK_RECEIVED → settle; workflow callback + SoD; doctpl email event → timeline; module đích tắt fail-closed.
- **API contract subresources:** tất cả subresource list/detail (`/accounts/{id}/orders`, `/quotations/{id}/versions/{versionId}`, `/sales-orders/{id}/lines`, `/sales-orders/{id}/deliveries`, `/contracts/{id}/milestones`, `/sales-returns/{id}/lines`, `/sales-returns/{id}/settlements`, `/tickets/{id}/sla-events`, `/tickets/{id}/csat`, `/audit/*`, `/documents/*`, `/emails/*`) có test trên dữ liệu thật, response snake_case khớp model UI.
- **Chưa chạy:** chưa có code/migration/test CRM; mọi test dự kiến ở trạng thái Not Run.

### 4.2. Frontend QA — Dual-Mode Browser Testing

- **Viewport matrix:** `1440×1000`, `1366×768`, `840×700`, `840×560`, `911×433`, `390×844`; `overflow=0`, `0 console.error`, touch `>=40px`, safe-area; ảnh nghiệm thu mới 100% mỗi build/lượt, cross-dir md5 overlap `0`, nhúng đủ ảnh vào **1 TR canonical** `TR-S14-001`, có mục `## 0 Tài khoản test và dữ liệu test`, test theo luồng E2E (không chức năng rời rạc), không Pass cho `Not Run`/`Blocked`.
- **Route/alias/URL state:** `/apps/crm`, `/apps/crm/`, `/apps/crm/home`, `/settings/apps/crm` (và trailing slash) hydrate bằng replace, 0 push thừa, +1 history, đúng 1 request overview/dữ liệu scoped, Back/Forward đúng; Customer 360 nested route; F5/deep link giữ filter/sort/page/drawer/tab; không signal-only.
- **UI standards:** 1 `<h1>`/màn, 0 cặp text trùng, copy nghiệp vụ (0 từ cấm), filter/form 32±1px desktop/≥40px mobile, lỗi 1 nơi không xô lệch (±1px), footer thứ tự phụ→chính không che field, drawer mobile trọn viewport, table mặc định 100/20-50-100-200, sticky header/footer, scroll reachability, context menu đầy đủ, filter mobile `?filters=1` bảng ≥200px, i18n vi/en parity, Zero-Emoji, stable ID (`#id`), admin prefix.
- **Context Continuity:** chọn ngữ cảnh A một lần, đi ≥4 màn, rời module/quay lại, F5/Back/Forward, đăng nhập lại cùng user/tenant: 0 lần chọn lại A; deep link B thắng bộ nhớ A; fallback sạch retry 1 lần; localStorage chỉ key đúng scope + whitelist, 0 token/PII/giá/số lượng/lý do/serial/lô/search; user/tenant khác không thấy ngữ cảnh người trước; tạo 3 bản ghi liên tiếp giảm ≥60% thao tác chọn lại ngữ cảnh.
- **Static cache/served==local:** header thật, md5 served==local (`index.html`, module `main.js`), token meta == query styles, 11/11 module `main.js`, 404 module không SPA fallback, fresh + warm/persistent + old-cache (hard-refresh 1 lần nếu cần), rebuild/redeploy đúng container.
- **Regression:** khi sửa shared/route/API/CSS/i18n/module host phải regression bug đã `Verified` + matrix 10 module cũ/core settings/platform modules; ghi kết quả/evidence.
- **Chưa chạy:** không có browser/build/QA nào được chạy trong đợt docs-only.

---

## 5. Gap, Limitation & Not Run Dự Kiến (tại 1.1 — trạng thái thực tế xem §7)

| Hạng mục | Trạng thái | Ghi chú / xử lý |
| :--- | :---: | :--- |
| Owner xác nhận delta AC/NFR (`CONF-S14-001` 3.0 §5) | **Đã đạt — Owner confirmation 2026-12-22** | Toàn bộ delta `AC-24`–`AC-34`, phần sửa `AC-01`–`AC-23`, Q1/Q5 (A+B)/RMA/CSAT/US-24 + 3 vai trò; Referral chỉ lưu người giới thiệu; independent reviewer vẫn Pending |
| Gate DES | **PASS có điều kiện — PM Gate DES (`REV-S14-002`, 2026-12-22)** | Đủ điều kiện mở `07_items`/`08_testing`; independent design reviewer Pending; điều kiện implementation/QA ghi tại `REV-S14-002` |
| `07_items/` | **Đã mở sau Gate DES** | `FEAT-88` + `TASK-804..813` (10 task); trạng thái `To Do` — chưa dispatch Dev |
| `08_testing/` | **Đã tạo test plan — chưa có TR** | `TP-S14-001` đã tạo; **chưa có** `TR-S14-001`; QA chỉ chạy sau Dev handoff và giữ 1 TR canonical duy nhất |
| Code/migration/UI CRM | **Chưa triển khai** | Đợt 2026-12-22 docs-only |
| Test backend/QA browser | **Not Run** | Chưa có build/DB/UI; mọi `TC-S14-*` là dự kiến |
| `inventory` contract `PROPOSED` + payload event extension | **Chưa triển khai** | Cần task riêng ở `inventory`; ảnh hưởng `AC-07`, `AC-09`, `AC-10`, `AC-11`, `AC-14`, `AC-25`, `AC-26` |
| `document-template` CDI API + publish `doctpl.email.sent` | **Chưa triển khai** | Cần task riêng ở `document-template`; ảnh hưởng `AC-23` |
| `in-app-notification` consumer event CRM | **Chưa triển khai** | Cần task riêng; ảnh hưởng cảnh báo SLA/công nợ/hợp đồng |
| `workflow` definition key CRM | **Chưa triển khai** | Cần seed/cấu hình theo tenant; thiếu → 409 `CRM_WORKFLOW_DEFINITION_MISSING` |
| `form` definition API `PROPOSED` | **Chưa triển khai** | Cần bổ sung `FormDefinitionQueryApi` hoặc contract tương đương; ảnh hưởng `AC-22` |
| Referral Commission payout | **Out-of-Scope (Owner-confirmed 2026-12-22)** | Chỉ lưu người giới thiệu (`AC-34`); **không** công thức/phiếu/ledger/tính thu chi hoa hồng trong Sprint 14; dời phase sau |
| Independent reviewer | **Pending** | Chưa có reviewer độc lập review bộ 05–06; PM Gate DES không thay thế |
| Baseline hiệu năng trang CRM | **Chưa có** | Ghi vào TR khi có build; không đặt ngưỡng blocking nếu Owner chưa chốt trong delta |

---

## 6. Ghi Chú Bàn Giao

- `TRACE-S14-001` 1.1 phản ánh `CONF-S14-001` 3.0 (Owner-confirmed 2026-12-22), PM Gate DES PASS có điều kiện (`REV-S14-002`) và item `FEAT-88`/`TASK-804..813` + `TP-S14-001`. **Không** phải test report/QA Done; `TR-S14-001` sẽ do QA tạo/cập nhật trong `08_testing/` sau khi có implementation và Dev handoff.
- **Không** sửa code/DB/ModuleKey/ModuleRegistry/tests/AGENTS/rules trong đợt docs-only này; independent reviewer **Pending**.
- **Bản 1.2 (2026-12-23):** chỉ đồng bộ tài liệu truy vết với triển khai thực tế + `TR-S14-001` 1.2 (QA Pass) + `REV-S14-003` 1.3; giữ nguyên ma trận §1–§3 (34 AC / 32 US / 24 BR / 13 EC / 10 luồng, 0 mồ côi); kết quả thực thi, deviation/additive và mục mở ghi tại §7; không tạo approval mới, không thay đổi Gate DES `REV-S14-002` 1.0.

---

## 7. Đồng Bộ Triển Khai Thực Tế & TR-S14-001 1.2 (1.2)

> Nguồn: `TR-S14-001` 1.2 (QA Pass 2026-12-23), `REV-S14-003` 1.3 (PM Gate DoD PASS — chờ closure), code + test thực tế. Bản 1.2 **không thay đổi** ma trận truy vết §1–§3.

### 7.1. Đối soát phủ (giữ nguyên 1.1, xác nhận lại 1.2)

| Nhóm | Tổng | Được tham chiếu | Mồ côi | Xác nhận thực tế (`TR-S14-001` 1.2) |
| :--- | :---: | :---: | :---: | :--- |
| AC (`AC-01`–`AC-34`) | 34 | 34 (100%) | 0 | QA **34/34 AC Pass** — 0 Fail / 0 Blocked / 0 Not Run; 10/10 flow E2E Pass |
| US (`US-S14-01`–`US-S14-32`) | 32 | 32 (100%) | 0 | Không đổi mapping; không thêm/bớt US |
| BR (`BR-C01`–`BR-C24`) | 24 | 24 (100%) | 0 | Không đổi mapping; không thêm/bớt BR |
| EC (`EC-01`–`EC-13`) | 13 | 13 (100%) | 0 | Không đổi mapping; không thêm/bớt EC |
| Luồng (`1`–`10`) | 10 | 10 (100%) | 0 | 10 flow E2E Pass (F-01…F-10) |

- Cách kiểm: đối chiếu bảng §1 (`AC-01..AC-34`), §2.1 (`US-S14-01..32`), §2.2 (`BR-C01..24`), §2.3 (`EC-01..13`, luồng `1..10`); mọi ID đều có ít nhất 1 tham chiếu chéo. Không sửa/xóa dòng nào trong ma trận ở bản 1.2.

### 7.2. Kết quả thực thi test/QA theo `TR-S14-001` 1.2

| Nhóm kiểm chứng | Kết quả thực tế |
| :--- | :--- |
| Backend PostgreSQL 16 + Redis 7 thật | **143/143 Pass** — 0 Fail/Error/Skipped: CRM 22 class/78 test (gồm `CrmRlsIntegrationTest` 6, `CrmAppendOnlyIntegrationTest` 3, `CrmMigrationBackfillIntegrationTest` 2, `CrmOwnDataScopeIntegrationTest` 2, `CrmSodGuardIntegrationTest` 5, `CrmRolePermissionIntegrationTest` 5, `CrmOutboxIdempotencyIntegrationTest` 4, `CrmDocumentApiIntegrationTest` 4, `CrmApiContractIntegrationTest` 6, ...); inventory 5; doctpl 9; form 5; workflow 8; notification 5; boundary/registry 12; foundation 4; `UnifiedSchemaRlsTest` 11; Core event 6 |
| API checks | **136/136** — scope 15/15, SoD 18/18, Referral 14/14, settings 9/9, form 7/7, emails/signed/document 25+6+7, module toggle 9/9, contract 5/5 |
| Static / served==local | **58/58** — served == image dist md5, token `c7c511cb9cb9192e`, 11/11 module, cache fresh/warm/persistent/old |
| Browser Dual-Mode | flows **84/84**, viewport matrix **169/169**, routes **38/38**, ID scan 22 màn/**9076 ID** (0 trùng, 0 raw key), module toggle 8/8, smoke 13 màn cũ, 0 `console.error` |
| Ảnh nghiệm thu | **83 ảnh mới 100%** trong `08_testing/evidence/qa-2026-12-23-r2/` (83/83 md5 duy nhất; cross-dir md5 overlap 0), nhúng đủ `TR-S14-001` 1.2 |
| Bug | 15/16 `Verified` (`BUG-810..814`, `BUG-816..825`); `BUG-815` Medium **Open — Deferred** theo PM decision 2026-12-23 |
| Not Run (TR 1.2) | XLSX export (deviation CSV-only); DOCX/HTML & VietQR visual; deep browser regression 10 module cũ (chỉ smoke 13 màn); cross-tenant UI browser; real Ionic device; real SMTP (mail mock) |

### 7.3. Deviation, additive & mục mở (không phá counts)

| Hạng mục | Ảnh hưởng AC | Trạng thái / ghi chú |
| :--- | :--- | :--- |
| Export CSV-only (`XLSX` → 400 `CRM_INVALID_ENUM`) | `AC-16` **Pass** (CSV); `XLSX` `Not Run/Deviation` | Deviation so với `DES-API` §5.13 bản 1.1 (`XLSX/CSV`); backlog Architect/BA; xem `DES-API` 1.2 §5.17.2 |
| Route deviation `DEV-S14-ROUTE-01` | `AC-31` **Pass** | Core `legacyModuleRedirectGuard` rewrite `/apps/crm*` → `/settings/apps/crm*`; root/alias hydrate `/home` replace; Settings `/settings/apps/crm/settings` + alias `/apps/crm/settings`; không sửa Core; owner Architect/Core guard (backlog); xem `DES-UI` 1.2 §2.4 |
| B3 — form `SYSTEM` tier | `AC-22` **Pass** | `scope_level=SYSTEM` tenant-visible, chưa có global cross-tenant row; TENANT/BRANCH + system locked fields + snapshot + schema `CRM_*` 200; câu hỏi mở Owner/Architect **Pending**; xem `DES-ARCH` 1.2 §11.2 |
| B4 — `POST /api/v1/crm/settings/duplicate-rules` | `AC-28` (settings) không hồi quy | Endpoint additive ngoài `DES-API` §5.14; **Pending Owner/Architect**; xem `DES-API` 1.2 §5.17.1 |
| B5 — RLS production seeder global role | `AC-01`/`AC-24` Pass trên local/QA | Production cần datasource owner/BYPASSRLS hoặc phương án migration/DBA; **Pending Owner/Architect/vận hành**; RLS fail-closed không đổi; xem `DES-DB` 1.2 §10.3 |
| `BUG-815` — bin-aware reservation | `AC-09` **Pass** (ghi chú workaround) | Medium **Open — Deferred** theo PM decision 2026-12-23; workaround `bin_mode=NONE`; owner `sdlc-developer`; đích Sprint 15 backlog + Architect; không chặn QA Pass; xem `ADR-S14-002` 1.2 §13.6 |
| `TASK-816`/`BUG-824` — Core `source_module` | `AC-23` **Pass** | **Đã đóng**: `doctpl.*` → `source_module='document-template'`; `doctpl.email.sent`/`doctpl.output.issued`; CRM activity `EMAIL` idempotent; dòng lịch sử `core` không backfill |
| `DocumentOutputApi.downloadUrl`/`SignedUrl` + `templateCode` additive | `AC-23` **Pass** | Đã triển khai; QA signed 6/6 + 410 expired, `BUG-825` Verified; xem `ADR-S14-002` 1.2 §13.1–§13.2 |
| Contract assumptions | Không chặn AC | `GET /price-lists` chưa có `q`; `/reports/receivables-aging` bỏ qua `aging_bucket`; `UpdateLeadRequest` không đổi `status`; `note` chỉ ở submit/accept/convert quotation |

### 7.4. Gate & trạng thái (không tự tạo approval)

- `REV-S14-002` 1.0 (Gate DES PASS có điều kiện, `C-01..C-06`) **giữ nguyên**; không tạo approval mới.
- `TR-S14-001` 1.2 **QA Pass**; `REV-S14-003` 1.3 **PM Gate DoD PASS — chờ closure**; **Owner acceptance vẫn "Chưa nghiệm thu"**; independent reviewer **Pending**; Sprint 14 **chưa Closed**.
- Bản 1.2 không thay đổi scope/AC (34 AC), không thêm item, không sửa code/test/migration/guide/status doc.

### 7.5. Đồng Bộ Carry-Over Sprint 15 (1.3 — Không Đổi Ma Trận 34 AC / 32 US / 24 BR / 13 EC)

> Nguồn: `BUG-815`/`TASK-824`, `BUG-832`/`TASK-825`, `BUG-836`/`TASK-827`, `BUG-837`/`TASK-828`; `REV-S14-005` 1.0 §3.4 `IR-05`/`IR-06`; PM decision 2026-12-28. Bản 1.3 không thêm/bớt AC/US/BR/EC/luồng, không tạo approval mới, giữ Gate DES `REV-S14-002` 1.0; chưa khẳng định code/QA carry-over đã chạy.

| Nguồn | Nội dung đồng bộ 1.3 | Tham chiếu thiết kế | Ảnh hưởng ma trận / AC |
| :--- | :--- | :--- | :--- |
| `BUG-836` / `TASK-827` | Câu chữ `AC-21` thống nhất: "`Customer Merge` vào SoD/workflow `crm.customer_merge` khi có công nợ mở và chưa có phê duyệt workflow (không tự gộp nếu có công nợ mở khi chưa duyệt)" — tương đương `sourceOpen.signum() > 0 && approvedLink == null` tại `CrmAccountService.java:703-727`; khớp `CONF-S14-001` 3.1 (BA cập nhật song song) và `DES-API-S14-001` 1.4 §5.3 | `CONF-S14-001` 3.1 AC-21; `DES-API-S14-001` 1.4 §5.19.3; `DES-ARCH-S14-001` 1.3 §11.10; `REV-S14-005` §3.4 `IR-05` | Ma trận giữ nguyên 34 AC/32 US/24 BR/13 EC/10 luồng; dòng `AC-21` chỉ bổ sung tham chiếu `DES-API` §5.3 và ghi chú wording; **không đổi code/hành vi/scope/approval** |
| `BUG-815` / `TASK-824` | Thiết kế bin-aware reservation: availability cấp kho cộng mọi bucket; reserve phân bổ theo bin/default bin/bucket di sản lưu `stock_reservations.bin_allocations JSONB` (migration inventory `V12.15.1`), contract `InventoryReservationApi` không đổi, 1 `ReservedLine`/request line, release/cancel/expire/consume đúng bucket, `bin_mode=NONE` giữ nguyên | `ADR-S14-002` 1.4 §2.1/§2.2.1/§13.6; `DES-API-S14-001` 1.4 §5.19.1/§6; `DES-ARCH-S14-001` 1.3 §11.5; `DES-DB-S14-001` 1.3 §2.1/§10.5/§10.7 | `AC-09`/`AC-11`/`AC-25` đã Pass trước đây với workaround `bin_mode=NONE`; thiết kế bổ sung không đổi AC, QA retest `TASK-824` + hồi quy `bin_mode=NONE` cập nhật cùng `TR-S14-001` 1.11 |
| `BUG-832` / `TASK-825` | Idempotency `CrmSlaService.evaluateReceivables`: khóa pessimistic dòng `CrmAccount` theo thứ tự UUID trước khi check/ghi `crm_processed_events` + outbox trong cùng transaction; hai request song song `aging/summary` + `aging/customers` đều 200, 1 processed event + 1 outbox/account; không đổi schema/API/event | `ADR-S14-002` 1.4 §13.9; `DES-API-S14-001` 1.4 §5.9/§5.19.2/§7.5; `DES-ARCH-S14-001` 1.3 §11.8; `DES-DB-S14-001` 1.3 §10.7 | `AC-13`/`AC-20`/`AC-33` (0 `console.error`, không 500) được củng cố bởi test đồng thời mới; không đổi ma trận/AC; QA retest cập nhật cùng `TR-S14-001` 1.11 |
| `BUG-837` / `TASK-828` | Tailwind content scope tường minh (`@import 'tailwindcss' source(none)` + `@source` core/shared/module) để host dist == image/served (token/selector/md5), 11 module bundles/styles giữ đủ utility; không đổi API/runtime contract | `DES-ARCH-S14-001` 1.3 §4.2.1/§11.9; `DEP-CRM-001` 1.7 §5; `DES-API-S14-001` 1.4 §5.19.4/§7.5 | `AC-20`/`AC-33` (served==local, static cache, evidence mới) củng cố; không đổi AC/ma trận; QA rebuild host + image, verify token/selector/served==image và regression browser cập nhật cùng `TR-S14-001` 1.11 |

---

## 8. Liên Kết

- [CONF-S14-001](../04_confirmation/01_CONF-S14-001_sprint_14_scope_and_ac.md) · [ANL-S14-001](../02_analysis/01_ANL-S14-001_crm_customer_workflows.md) · [RAW-S14-001](../01_raw_notes/01_RAW-S14-001_crm_customer_requirements.md) · [BENCH-S14-001](../03_benchmarks/01_BENCH-S14-001_crm_customer_benchmarks.md)
- [SOL-S14-001](../05_solutions/01_SOL-S14-001_crm_module_solution.md) · [ADR-S14-001](../05_solutions/02_ADR-S14-001_crm_module_11_modular_monolith.md) · [ADR-S14-002](../05_solutions/03_ADR-S14-002_crm_inprocess_integration_contracts.md)
- [DES-ARCH-S14-001](./architecture/01_DES-ARCH-S14-001_crm_module_architecture.md) · [DES-DB-S14-001](./db/01_DES-DB-S14-001_crm_database_design.md) · [DES-API-S14-001](./api/01_DES-API-S14-001_crm_api_design.md) · [DES-UI-S14-001](./ui/01_DES-UI-S14-001_crm_ui_design.md)
- [TR-S14-001](../08_testing/01_TR-S14-001_crm_module_acceptance.md) · [REV-S14-003](../09_review/03_REV-S14-003_dod_gate.md) · [REV-S14-005](../09_review/05_REV-S14-005_independent_review_rereview.md) · [TASK-816](../07_items/TASK-816_crm_qa_retest_defect_fixes_round2.md) · [BUG-815](../07_items/BUG-815_inventory_bin_mode_availability_reservation_mismatch.md) · [BUG-832](../07_items/BUG-832_crm_receivables_aging_race_processed_events_500.md) · [BUG-836](../07_items/BUG-836_ac21_account_merge_wording_reconciliation.md) · [BUG-837](../07_items/BUG-837_host_dist_tailwind_deviation.md)
- Carry-over Sprint 15: [TASK-824](../../sprint_15_plugin_purchasing/07_items/TASK-824_fix_bug_815_inventory_bin_aware_availability_reservation.md) · [TASK-825](../../sprint_15_plugin_purchasing/07_items/TASK-825_fix_bug_832_receivables_aging_processed_events_race.md) · [TASK-827](../../sprint_15_plugin_purchasing/07_items/TASK-827_reconcile_bug_836_ac21_des_api_trace_wording.md) · [TASK-828](../../sprint_15_plugin_purchasing/07_items/TASK-828_fix_bug_837_tailwind_content_scope_host_image.md)
- [READ-S14-001](../00_READING_GUIDE.md) · [REV-S14-001](../09_review/01_REV-S14-001_sprint_14_analysis_design_review.md) · [REV-S14-002](../09_review/02_REV-S14-002_design_gate.md) · [TP-S14-001](../08_testing/01_TP-S14-001_crm_module_test_plan.md) · [FEAT-88](../07_items/FEAT-88_crm_module_11_inprocess.md)
