# [TRACE-S15-001] Ma Trận Truy Vết Yêu Cầu → Thao Tác BA → Màn Hình / Nút Bấm SA → Kiểm Chứng (`purchasing`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `TRACE-S15-001` / Ma trận truy vết / Sprint 15 (`sprint_15_plugin_purchasing`) |
| Trạng thái / phiên bản / cập nhật | Draft / Self-reviewed — Pending Owner Review / `0.2` / `2026-12-28` |
| Owner / reviewer | `sdlc-pm` / `sdlc-architect` / Self-reviewed; Pending Owner Review |
| Đầu vào | [RAW-S15-001](../01_raw_notes/01_RAW-S15-001_purchasing_supply_requirements.md) (v0.5), [ANL-S15-001](../02_analysis/01_ANL-S15-001_purchasing_supply_workflows.md) (v1.1), [CONF-S15-001](../04_confirmation/01_CONF-S15-001_sprint_15_scope_and_ac.md) (v1.1), [SOL-S15-001](../05_solutions/01_SOL-S15-001_purchasing_architecture_solution.md) (v0.2), [DES-UI-S15-001](./ui/01_DES-UI-S15-001_purchasing_ui_ux.md) (v0.2) |
| Đọc trước / đọc tiếp | Đọc trước: [DES-UI-S15-001](./ui/01_DES-UI-S15-001_purchasing_ui_ux.md) / Đọc tiếp: `07_items/` (chỉ mở sau khi Owner duyệt Điểm 1 & 2) |

---

## 1. Ma Trận Truy Vết Đầu-Cuối (`AC-01` – `AC-27`, `BR-P01` – `BR-P24`)

| Nguồn `US / BR` | Mã thao tác BA (`OP ID`) | `CONF-S15-001` AC | Thiết kế Kiến trúc / DB / API | Màn hình / Nút bấm SA (`SCR / ACT / #id`) | Item (`07_items/`) | Test Case / Kết quả |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `US-S15-01`, `BR-P01` | `FL01-S01`, `FL01-S03` | `AC-01` | `DES-DB-S15-001` §1 (RLS), `DES-ARCH-S15-001` §1 | `SCR-S15-00..16` / `ACT-S15-010`, `020` / `#purchasing-supplier-filter-q` | Pending Owner 2-Point Review | Not Run |
| `BR-P08`, `BR-P14` | `FL02-S01`, `FL04-S02`, `FL04-S03`, `FL08-S01` | `AC-02` | `SOL-S15-001` §2 (CDI `api/` + outbox), `DES-DB-S15-001` §3 | `SCR-S15-05` / `ACT-S15-051`, `052` / `#purchasing-pr-btn-reorder` | Pending Owner 2-Point Review | Not Run |
| `US-S15-01`, `US-S15-02`, `BR-P03` | `FL01-S01`..`FL01-S07`, `FL02-S01`, `FL02-S02` | `AC-03` | `DES-DB-S15-001` §3.1, `DES-API-S15-001` §3.1 | `SCR-S15-01..03` / `ACT-S15-010..031` / `#purchasing-supplier-btn-create`, `#purchasing-avl-btn-create` | Pending Owner 2-Point Review | Not Run |
| `US-S15-03`, `BR-P04`, `EC-01` | `FL03-S01`..`FL03-S03`, `FL04-S04`, `FL04-S05`, `FL07-S02` | `AC-04` | `SOL-S15-001` `DEC-S15-02` (`SELECT FOR UPDATE`), `DES-DB-S15-001` §3.2 | `SCR-S15-04`, `05`, `09` / `ACT-S15-040..042`, `053`, `054`, `091` | Pending Owner 2-Point Review | Not Run |
| `US-S15-05`, `US-S15-06`, `BR-P02`, `EC-02` | `FL04-S01`..`FL04-S07` | `AC-05` | `DES-DB-S15-001` §3.3, `DES-API-S15-001` §3.3 | `SCR-S15-05` / `ACT-S15-050..056` / `#purchasing-pr-btn-consolidate-rfq` | Pending Owner 2-Point Review | Not Run |
| `US-S15-07`, `US-S15-08`, `BR-P05`, `EC-08` | `FL05-S01`..`FL05-S06` | `AC-06` | `DES-DB-S15-001` §3.3, `DES-API-S15-001` §3.3 | `SCR-S15-06..07` / `ACT-S15-060..073` / `#purchasing-bid-btn-split-award` | Pending Owner 2-Point Review | Not Run |
| `US-S15-09`, `BR-P06`, `EC-09` | `FL06-S01`..`FL06-S03` | `AC-07` | `SOL-S15-001` `DEC-S15-02`, `DES-DB-S15-001` §3.4 | `SCR-S15-08` / `ACT-S15-080..082` / `#purchasing-bpa-ctx-release` | Pending Owner 2-Point Review | Not Run |
| `US-S15-10`, `BR-P02`, `BR-P08` | `FL07-S01`, `FL07-S02`, `FL07-S05` | `AC-08` | `DES-ARCH-S15-001` §4.1, `DES-API-S15-001` §3.4 | `SCR-S15-09` / `ACT-S15-090`, `091`, `094` / `#purchasing-po-btn-approve` | Pending Owner 2-Point Review | Not Run |
| `US-S15-11`, `BR-P07`, `EC-06` | `FL07-S03`, `FL07-S04` | `AC-09` | `DES-DB-S15-001` §3.4 (`pur_po_revisions`), `DES-API-S15-001` §3.4 | `SCR-S15-09` / `ACT-S15-092`, `093` / `#purchasing-po-btn-change-order` | Pending Owner 2-Point Review | Not Run |
| `US-S15-12`, `EC-03`, `EC-04` | `FL08-S01` | `AC-10` | `DES-ARCH-S15-001` §2 (`inventory.voucher.posted`) | `SCR-S15-09` / `ACT-S15-095` / `#purchasing-po-tab-receipts` | Pending Owner 2-Point Review | Not Run |
| `US-S15-13`, `BR-P15` | `FL08-S02`, `FL08-S03`, `FL14-S03` | `AC-11` | `DES-DB-S15-001` §3.5, `DES-API-S15-001` §3.4 | `SCR-S15-10`, `16` / `ACT-S15-100`, `101`, `162` / `#purchasing-ses-btn-create` | Pending Owner 2-Point Review | Not Run |
| `US-S15-14`, `EC-05` | `FL08-S04`, `FL08-S05` | `AC-12` | `SOL-S15-001` `DEC-S15-07`, `DES-DB-S15-001` §3.5 | `SCR-S15-11` / `ACT-S15-110`, `111` / `#purchasing-lcv-btn-post` | Pending Owner 2-Point Review | Not Run |
| `US-S15-15`, `US-S15-16`, `BR-P09`, `BR-P10`, `EC-07` | `FL09-S01`..`FL09-S04` | `AC-13` | `SOL-S15-001` `DEC-S15-03`, `DES-DB-S15-001` §3.6 (unique invoice) | `SCR-S15-12` / `ACT-S15-120..123` / `#purchasing-match-btn-post` | Pending Owner 2-Point Review | Not Run |
| `US-S15-17`, `BR-P13` | `FL10-S01`..`FL10-S03` | `AC-14` | `DES-DB-S15-001` §3.6 (`pur_ap_ledger`), `DES-API-S15-001` §3.5 | `SCR-S15-13` / `ACT-S15-130..132` / `#purchasing-ap-tab-aging` | Pending Owner 2-Point Review | Not Run |
| `US-S15-18`, `BR-P11`, `EC-10` | `FL11-S01`..`FL11-S03` | `AC-15` | `DES-ARCH-S15-001` §4.2, `DES-DB-S15-001` §3.6 | `SCR-S15-14` / `ACT-S15-140..142` / `#purchasing-return-btn-create` | Pending Owner 2-Point Review | Not Run |
| `US-S15-04`, `US-S15-19`, `US-S15-20`, `BR-P12` | `FL02-S03`, `FL02-S04`, `FL06-S02`, `FL10-S04` | `AC-16` | `DES-ARCH-S15-001` §2 (alerts outbox), `DES-DB-S15-001` §3.1 | `SCR-S15-03`, `13` / `ACT-S15-032`, `033`, `133` | Pending Owner 2-Point Review | Not Run |
| `BR-P14` | `FL01`–`FL14` | `AC-17` | `DES-API-S15-001` §1–§2 (4 archetypes, DTO `record`, `BigDecimal`) | N/A (API contract) | Pending Owner 2-Point Review | Not Run |
| `US-S15-21`, `US-S15-22` | `FL01-S01`, `FL14-S05` (mọi bảng) | `AC-18` | `DES-UI-S15-001` §1 & §4 (sticky table, 100/trang, context menu) | `SCR-S15-01..14`, `16` / `ACT-S15-010`, `012`, `164` | Pending Owner 2-Point Review | Not Run |
| `US-S15-23`, `US-S15-24` | `FL14-S01`..`FL14-S05` | `AC-19` | `DES-UI-S15-001` §1, §3, §5 (Anti-Modal, URL state, i18n, Zero-Emoji) | `SCR-S15-00..16` | Pending Owner 2-Point Review | Not Run |
| `US-S15-23` | `FL14-S01`..`FL14-S05` | `AC-20` | `DES-API-S15-001` §4 (PG/Redis thật), `DES-UI-S15-001` §5 (5 viewports) | `SCR-S15-16` / `ACT-S15-160..164` | Pending Owner 2-Point Review | Not Run |
| `US-S15-25`, `BR-P15`, `BR-P16` | `FL01-S04`..`FL01-S06`, `FL03-S02`, `FL04-S05`, `FL05-S06`, `FL07-S02`, `FL08-S02`, `FL08-S03`, `FL09-S04`, `FL12-S01`, `FL12-S02`, `FL14-S02` | `AC-21` | `SOL-S15-001` `DEC-S15-04/05` (`PurSodGuard` + 4 tầng bất biến) | `SCR-S15-15` / `ACT-S15-150`, `151` / `#purchasing-audit-btn-open` | Pending Owner 2-Point Review | Not Run |
| `US-S15-26`, `BR-P17`, `BR-P18` | `FL04-S01`, `FL08-S02`, `FL13-S01`, `FL13-S02` | `AC-22` | `SOL-S15-001` `DEC-S15-06` (`JSONB` + `form_version`) | `SCR-S15-15` / `ACT-S15-152`, `153` / `#purchasing-form-dynamic-host` | Pending Owner 2-Point Review | Not Run |
| `US-S15-27`, `BR-P19` | `FL05-S02`, `FL07-S05`, `FL11-S03`, `FL13-S03`, `FL14-S05` | `AC-23` | `SOL-S15-001` §2 (`DocumentOutputApi` / `DocumentEmailApi`) | `SCR-S15-06`, `09`, `14`, `15`, `16` / `ACT-S15-061`, `094`, `142`, `154`, `164` | Pending Owner 2-Point Review | Not Run |
| `US-S15-28`, `BR-P20`, `BR-P23` | `FL01-S08`, `FL15-S01`, `FL15-S02` | `AC-24` | `SOL-S15-001` §3.2 (`FormPurchasingDefinitionSeeder`, `DocumentTemplatePurchasingSeeder`) | `SCR-S15-02`, `15` / `ACT-S15-025`, `155`, `156` / `#purchasing-settings-btn-sync-defaults` | Pending Owner Delta 1.1 | Not Run |
| `US-S15-29`, `BR-P20`, `BR-P22`, `EC-11` | `FL05-S07`, `FL07-S06`, `FL09-S05`, `FL15-S01`, `FL15-S02` | `AC-25` | `SOL-S15-001` §3.2 (`CatalogPurchasingSeeder`, `PurchasingPolicySeeder`), `DES-DB-S15-001` (`pur_po_pr_allocations`) | `SCR-S15-07`, `09`, `12`, `15` / `ACT-S15-074`, `096`, `124`, `155`, `156` | Pending Owner Delta 1.1 | Not Run |
| `US-S15-30`, `BR-P21`, `BR-P24`, `EC-12`, `EC-13` | `FL10-S05`, `FL11-S04`, `FL15-S01`, `FL15-S02` | `AC-26` | `SOL-S15-001` §3.2 (`WorkflowPurchasingDefinitionSeeder`, `sod_relaxed_small_team`) | `SCR-S15-13`, `14`, `15` / `ACT-S15-134`, `143`, `155`, `156` | Pending Owner Delta 1.1 | Not Run |
| `US-S15-31`, `BR-P20`, `EC-14` | `FL15-S03`, `FL15-S04` | `AC-27` | `SOL-S15-001` `DEC-S15-09` (`PurchasingDemoDataSeeder`, `is_demo_data`) | `SCR-S15-15` / `ACT-S15-157`, `158` / `#purchasing-settings-btn-seed-demo`, `#purchasing-settings-btn-reset-demo` | Pending Owner Delta 1.1 | Not Run |

---

## 2. Lịch Sử Phiên Bản

| Phiên bản | Ngày | Thay đổi | Người thực hiện / Trạng thái |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-28 | Khởi tạo ma trận truy vết đầy đủ `US/BR -> FLxx-Syy -> AC-01..23 -> SOL/DES -> SCR/ACT/#id` | `sdlc-pm` / Draft — Self-reviewed |
| 0.2 | 2026-12-28 | Mở rộng phủ `AC-01..27`, `BR-P01..24`, `EC-01..14`, `US-S15-01..31` và 71 bước thao tác `FL01-S01..FL15-S04` | `sdlc-pm` / Draft — Self-reviewed |
