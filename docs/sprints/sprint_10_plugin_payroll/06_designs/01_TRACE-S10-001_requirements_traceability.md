# [TRACE-S10-001] Ma Trận Truy Vết Yêu Cầu — Thiết Kế — Kiểm Thử (`payroll`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `TRACE-S10-001` / Ma trận truy vết (Traceability) / Sprint 10 (`sprint_10_plugin_payroll`) |
| Trạng thái / phiên bản / cập nhật | Draft / Self-reviewed — Pending Owner Review / `0.1` / `2026-12-28` |
| Owner / reviewer | `sdlc-architect` (PM thực hiện tuần tự) / Self-reviewed; Pending Owner & Independent Review |
| Đầu vào | [RAW-S10-001](../01_raw_notes/01_RAW-S10-001_payroll_plugin_requirements.md) (v0.3), [ANL-S10-001](../02_analysis/01_ANL-S10-001_payroll_plugin.md) (v1.0), [BENCH-S10-001](../03_benchmarks/01_BENCH-S10-001_payroll_benchmarks.md) (v0.1), [CONF-S10-001](../04_confirmation/01_CONF-S10-001_sprint_10_scope_and_ac.md) (v1.2), [SOL-S10-001](../05_solutions/01_SOL-S10-001_payroll_architecture_solution.md) (v0.1), [DES-ARCH-S10-001](./architecture/01_DES-ARCH-S10-001_payroll_module_architecture.md) (v0.1), [DES-DB-S10-001](./db/01_DES-DB-S10-001_payroll_database_design.md) (v0.1), [DES-API-S10-001](./api/01_DES-API-S10-001_payroll_api_design.md) (v0.1), [DES-UI-S10-001](./ui/01_DES-UI-S10-001_payroll_ui_ux.md) (v0.1) |
| Chuẩn tham chiếu | [TRACEABILITY_TEMPLATE.md](../../../system/templates/TRACEABILITY_TEMPLATE.md), [core_sdlc.md](../../../../.agents/rules/core_sdlc.md) |

---

## 1. Tổng Quan Độ Phủ

| Chỉ số | Tổng | Đã ánh xạ thiết kế | Trạng thái |
| :--- | :---: | :---: | :--- |
| Thao tác BA (`FL01-S01`..`FL14-S04`) | `58` | `58 / 58` | 100% ánh xạ 1-1 sang `SCR-S10-00..15` & `ACT-S10-001..058` |
| Tiêu chí nghiệm thu (`AC-*`) | `32` (`28` nền + `4` Delta 1.2) | `32 / 32` | `AC-S01..04`, `AC-T01..04`, `AC-R01..07`, `AC-P01..02`, `AC-A01..04`, `AC-I01..07`, `AC-D01..04` |
| User Stories (`US-*`) | `29` (`25` nền + `4` Delta 1.2) | `29 / 29` | Phủ đủ 7 nhóm `S`, `T`, `R`, `P`, `A`, `I`, `D` |
| Quy tắc nghiệp vụ (`BR-P01`..`BR-P20`) | `20` | `20 / 20` | Phủ DB/API/UI/Guard |
| Trường hợp biên (`E01`..`E15`) | `15` | `15 / 15` | Đủ kiểm chứng JUnit 5 PG/Redis thật |
| Bảng CSDL (`pay_*`) | `34` | `34 / 34` | Schema `public`, RLS fail-closed `openerp_app`, `V12.22.0`/`V12.23.0` |
| Hạng mục code / QA | Chưa tạo | `0` | Chờ Chủ dự án duyệt Điểm Review 1, Điểm Review 2 & Delta 1.2 |

---

## 2. Truy Vết Tiêu Chí Nghiệm Thu (`32 AC`)

| AC ID | Nhóm | Luồng & Thao tác BA | Giải pháp / DB / API | Màn hình & Nút SA (`DES-UI`) | Kịch bản kiểm thử dự kiến |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `AC-S01` | Cấu trúc | `FL01-S01`, `FL01-S05` | `SOL`, `pay_components`, `POST /components/sandbox` | `SCR-S10-01` / `ACT-S10-001`, `ACT-S10-005` | Chặn circular formula, lưu phụ cấp miễn thuế |
| `AC-S02` | Cấu trúc | `FL01-S02` | `pay_structures`, `pay_structure_items` | `SCR-S10-01` / `ACT-S10-002` | Pin version khi sửa cấu trúc đã có phiếu |
| `AC-S03` | Cấu trúc | `FL01-S03` | `pay_employee_assignments` | `SCR-S10-02` / `ACT-S10-003` | Chặn chồng lấn ngày hiệu lực, cảnh báo ngoài khung |
| `AC-S04` | Quyết định | `FL02-S01`..`FL02-S04` | `pay_salary_decisions`, `PaySodGuard`, `DocumentOutputApi` | `SCR-S10-03` / `ACT-S10-006..009` | SoD, áp dụng đúng ngày, xuất PDF QR Verify |
| `AC-T01` | Thuế | `FL03-S01` | `pay_tax_configs`, `pay_tax_slabs` | `SCR-S10-04` / `ACT-S10-010` | Phiên bản 7 bậc liên tục không hở/chồng |
| `AC-T02` | Bảo hiểm | `FL03-S02` | `pay_insurance_configs` | `SCR-S10-04` / `ACT-S10-011` | Tỷ lệ 2 phía & lương tối thiểu vùng I–IV |
| `AC-T03` | `Gross->Net` | `FL03-S03` | `POST /calculator/preview` | `SCR-S10-04` / `ACT-S10-012` | Khớp từng bậc thuế `BigDecimal` |
| `AC-T04` | `Net->Gross` | `FL03-S03` | `POST /calculator/preview` (binary search) | `SCR-S10-04` / `ACT-S10-012` | Hội tụ `<= 1 VND` trong tối đa 60 vòng |
| `AC-R01` | Kỳ lương | `FL04-S01` | `pay_payroll_runs` | `SCR-S10-05` / `ACT-S10-014` | Nhiều kỳ lương song song (`CHI_TIET`/`TONG_HOP`) |
| `AC-R02` | Tính lương | `FL05-S01` | `pay_run_lines`, `pay_run_line_items` | `SCR-S10-07` / `ACT-S10-019` | Chạy tính toàn kỳ chính xác, chống âm Net |
| `AC-R03` | Đầu vào | `FL04-S03`, `FL04-S05` | `pay_period_inputs`, `pay_bonus_rules` | `SCR-S10-06` / `ACT-S10-016`, `ACT-S10-018` | Nhập tay & áp dụng thưởng tự động không cộng đúp |
| `AC-R04` | Sửa & Tính lại | `FL05-S02`, `FL05-S03` | `pay_audit_diffs`, `SELECT FOR UPDATE` | `SCR-S10-07` / `ACT-S10-020`, `ACT-S10-021` | Bắt buộc lý do sửa, tính lại đồng bộ |
| `AC-R05` | Duyệt | `FL05-S04`, `FL13-S05` | `pay_approval_logs`, `PaySodGuard` | `SCR-S10-07` / `ACT-S10-022`, `SCR-S10-15` / `ACT-S10-054` | Chống tự duyệt cả Desktop lẫn Mobile |
| `AC-R06` | Khóa / Mở khóa | `FL05-S04`, `FL05-S05` | `fn_pay_prevent_mutation()`, `POST /reopen` | `SCR-S10-07` / `ACT-S10-022`, `ACT-S10-023` | Khóa bất biến, mở khóa Admin lý do `>=20` ký tự |
| `AC-R07` | Làm thêm giờ | `FL03-S04` | `pay_ot_policies` | `SCR-S10-04` / `ACT-S10-013` | OT `150/200/300%` + ca đêm `+30%` |
| `AC-P01` | Phiếu lương | `FL07-S01`, `FL07-S02`, `FL07-S03` | `pay_payslips`, `DocumentEmailApi` | `SCR-S10-09` / `ACT-S10-028..029`, `SCR-S10-10` / `ACT-S10-030` | Sinh & gửi PDF hàng loạt không lộ chéo |
| `AC-P02` | Xác nhận | `FL07-S04`, `FL07-S05`, `FL13-S03` | `pay_payslip_confirmations` | `SCR-S10-10` / `ACT-S10-031`, `SCR-S10-09` / `ACT-S10-032`, `SCR-S10-15` / `ACT-S10-052` | Xác nhận / từ chối có ghi chú / chốt quá hạn |
| `AC-A01` | Dashboard | `FL08-S01` | `pay_run_summaries`, `GET /analytics/dashboard` | `SCR-S10-00` / `ACT-S10-033` | Chi phí lương theo kỳ & phòng ban |
| `AC-A02` | `PayBand` | `FL01-S04`, `FL08-S02` | `pay_bands`, `GET /analytics/pay-bands` | `SCR-S10-02` / `ACT-S10-004`, `SCR-S10-11` / `ACT-S10-034` | `Compa-Ratio %` dưới/trong/vượt khung |
| `AC-A03` | Nhóm | `FL08-S03` | `ScopeProjectionService` (`DEPT`) | `SCR-S10-11` / `ACT-S10-035` | Chặn 403 ngoài phòng ban quản lý |
| `AC-A04` | Xuất báo cáo | `FL08-S04` | `DocumentOutputApi` (`PAY_TPL_ANALYTICS`) | `SCR-S10-11` / `ACT-S10-036` | Tải Excel phân tích ghi audit nhạy cảm |
| `AC-I01` | Xuất kế toán | `FL09-S01`..`FL09-S03` | `pay_export_templates`, `pay_export_logs`, `module_outbox_events` | `SCR-S10-12` / `ACT-S10-037..039` | Excel kế toán, BHXH & outbox sang S17 |
| `AC-I02` | Di động | `FL13-S01`..`FL13-S05` | Ionic `/m/payroll/*` | `SCR-S10-15` / `ACT-S10-050..054` | Touch `>=40px`, `overflow = 0` |
| `AC-I03` | Công S09 | `FL04-S02` | `pay_attendance_snapshots`, `pay_inbox_events` | `SCR-S10-05` / `ACT-S10-015` | Nhận công khóa S09 idempotent |
| `AC-I04` | Tạm ứng | `FL06-S01`..`FL06-S04` | `pay_employee_advances`, `pay_advance_ledger`, `pay_advance_repayments` | `SCR-S10-08` / `ACT-S10-024..027` | Kiểm trần `50%`, tự cấn trừ, carryover |
| `AC-I05` | Kênh KPI | `FL04-S04` | `pay_kpi_channel_mappings`, `POST /inputs/kpi-channel` | `SCR-S10-06` / `ACT-S10-017` | Kênh thưởng mở idempotent |
| `AC-I06` | Mobile UX | `FL13-S01`, `FL13-S02`, `FL13-S04` | `GET /my-payslips`, `POST /advances` | `SCR-S10-15` / `ACT-S10-050..051`, `ACT-S10-053` | Dual-mode `390x844`, Action Sheet |
| `AC-I07` | Kiểm toán & Bảng | `FL10-S01..03`, `FL12-S01..04` | `pay_access_logs`, `pay_tenant_policies`, `app-table` | `SCR-S10-13` / `ACT-S10-040..042`, `SCR-S10-07` / `ACT-S10-046..049` | Log xem/sửa, Sticky Table 100/trang, Context Menu |
| `AC-D01` | Delta Form/Tpl | `FL11-S01`..`FL11-S03` | `FormDefinitionQueryApi`, `DocumentOutputApi` | `SCR-S10-14` / `ACT-S10-043..045` | 5 biểu mẫu & 5 mẫu in mặc định |
| `AC-D02` | Delta Danh mục | `FL14-S01`, `FL14-S02` | 6 seeders Lớp A, `bootstrap-defaults` | `SCR-S10-14` / `ACT-S10-055..056` | Auto-bootstrap 0 giao dịch giả, không ghi đè |
| `AC-D03` | Delta Quy trình | `FL14-S02`, `FL10-S03` | 6 workflow `payroll.*`, `PaySodGuard` | `SCR-S10-14` / `ACT-S10-056`, `SCR-S10-13` / `ACT-S10-042` | Quy trình duyệt SME & cờ nới lỏng `SoD` có audit |
| `AC-D04` | Delta Mẫu 2 lớp | `FL14-S03`, `FL14-S04` | `is_demo_data`, `demo-data/seed`, `demo-data/reset` | `SCR-S10-14` / `ACT-S10-057..058` | Nạp/xóa sạch dữ liệu mẫu Công ty Minh An |

---

## 3. Truy Vết `User Stories` (`29 US`)

- Cấu trúc (`S`): `US-S01`, `US-S02`, `US-S03`, `US-S04` -> `FL01`–`FL02` -> `SCR-S10-01`..`SCR-S10-03`.
- Thuế & BH (`T`): `US-T01`, `US-T02`, `US-T03` -> `FL03` -> `SCR-S10-04`.
- Kỳ & Tính lương (`R`): `US-R01`, `US-R02`, `US-R03`, `US-R04`, `US-R05`, `US-R06`, `US-R07` -> `FL04`–`FL05` -> `SCR-S10-05`..`SCR-S10-07`.
- Phiếu lương (`P`): `US-P01`, `US-P02`, `US-P03`, `US-P04` -> `FL07` -> `SCR-S10-09`, `SCR-S10-10`.
- Phân tích (`A`): `US-A01`, `US-A02`, `US-A03`, `US-A04` -> `FL08` -> `SCR-S10-00`, `SCR-S10-11`.
- Tích hợp & Mobile (`I`): `US-I01`, `US-I02`, `US-I03` -> `FL09`, `FL12`, `FL13` -> `SCR-S10-12`, `SCR-S10-15`.
- Gói Khởi tạo DN nhỏ (`D` — Delta 1.2): `US-D01`, `US-D02`, `US-D03`, `US-D04` -> `FL11`, `FL14` -> `SCR-S10-14`.

---

## 4. Truy Vết Quy Tắc Nghiệp Vụ (`BR-P01`..`BR-P20`) & Trường Hợp Biên (`E01`..`E15`)

### 4.1. `BR-P01` – `BR-P20`
| BR ID | Nội dung tóm tắt | Lớp thực thi | Màn hình / Nút |
| :--- | :--- | :--- | :--- |
| `BR-P01` | Công thức thuần, chặn tham chiếu vòng | AST Parser / `POST /components/sandbox` | `SCR-S10-01` / `ACT-S10-001` |
| `BR-P02` | Thuế/BH dữ liệu versioned không hardcode | `pay_tax_configs`, `pay_insurance_configs` | `SCR-S10-04` / `ACT-S10-010..011` |
| `BR-P03` | Chỉ nhận công từ bảng công đã khóa | `pay_attendance_snapshots`, `pay_inbox_events` | `SCR-S10-05` / `ACT-S10-015` |
| `BR-P04` | Khóa kỳ 1 chiều bất biến | `fn_pay_prevent_mutation()`, `POST /lock` | `SCR-S10-07` / `ACT-S10-022` |
| `BR-P05` | Tách quyền `payroll:read` vs `self:read` + audit | RBAC Filter + `pay_access_logs` | `SCR-S10-10`, `SCR-S10-13` |
| `BR-P06` | Hệ số OT `150/200/300%` + ca đêm `+30%` | `pay_ot_policies` + Engine | `SCR-S10-04` / `ACT-S10-013` |
| `BR-P07` | Thuế TNCN lũy tiến từng bậc | `pay_tax_slabs` + Pure Engine | `SCR-S10-04` / `ACT-S10-012` |
| `BR-P08` | Quyết định lương `effective-dated` | `pay_salary_decisions` -> `pay_employee_assignments` | `SCR-S10-03` / `ACT-S10-008` |
| `BR-P09` | Làm tròn tiền & chống âm `Net` | `pay_tenant_policies`, `pay_negative_net_carryovers` | `SCR-S10-07` / `ACT-S10-019` |
| `BR-P10` | Cô lập đa tenant RLS fail-closed | `openerp_app` + `tenant_id` RLS 34 bảng | Toàn bộ 16 màn hình |
| `BR-P11` | Phát outbox `payroll.run.locked` / `payslip.published` | `module_outbox_events` | `SCR-S10-12` / `ACT-S10-039` |
| `BR-P12` | Tạm ứng kiểm trần & tự cấn trừ dư nợ | `pay_employee_advances`, `pay_advance_ledger` | `SCR-S10-08` / `ACT-S10-024..027` |
| `BR-P13` | Ủy quyền kết xuất PDF/Email cho `document-template` S16 | `DocumentOutputApi`, `DocumentEmailApi` | `SCR-S10-03`, `SCR-S10-09`, `SCR-S10-14` |
| `BR-P14` | Khóa cứng trường lõi biểu mẫu `form` | `FormDefinitionQueryApi` | `SCR-S10-14` / `ACT-S10-043` |
| `BR-P15` | `SoD` theo `userId` (cấm tự duyệt) | `PaySodGuard` | `SCR-S10-03`, `SCR-S10-07`, `SCR-S10-08`, `SCR-S10-15` |
| `BR-P16` | Nhật ký xem dữ liệu nhạy cảm | `pay_access_logs` | `SCR-S10-13` / `ACT-S10-041` |
| `BR-P17` | Auto-bootstrap Lớp A 0 giao dịch giả | 6 seeders Lớp A | `SCR-S10-14` / `ACT-S10-055` |
| `BR-P18` | `bootstrap-defaults` không ghi đè tùy biến | Seeder idempotent | `SCR-S10-14` / `ACT-S10-056` |
| `BR-P19` | Nới lỏng `SoD` đội nhỏ bắt buộc lý do `>=20` ký tự | `pay_tenant_policies` + `pay_audit_diffs` | `SCR-S10-13` / `ACT-S10-042` |
| `BR-P20` | Cách ly & xóa sạch dữ liệu mẫu `is_demo_data = true` | `demo-data/seed`, `demo-data/reset` | `SCR-S10-14` / `ACT-S10-057..058` |

### 4.2. `E01` – `E15`
| EC ID | Kịch bản biên | Cơ chế xử lý thiết kế |
| :--- | :--- | :--- |
| `E01` | Vào/nghỉ giữa kỳ | Prorate ngày công thực theo `pay_attendance_snapshots` |
| `E02` | Đổi cấu trúc lương giữa kỳ | Tách 2 đoạn tính theo `effective_from` từ `pay_employee_assignments` |
| `E03` | Đổi luật thuế/BH giữa năm | Chọn bản hiệu lực theo ngày kỳ lương (`pay_tax_configs`) |
| `E04` | Lương Net công ty chịu thuế/BH | Thuật toán binary search `Net -> Gross` `<= 1 VND` |
| `E05` | Đổi số người phụ thuộc giữa kỳ | Chụp tại `pay_dependents_snapshot` lúc chạy kỳ |
| `E06` | Chạy nhiều kỳ lương trong 1 tháng | Phân biệt qua `RunType` (`CHI_TIET`/`TONG_HOP`) & phạm vi |
| `E07` | Thuế TNCN âm | Cắt về `0 VND` tại Pure Engine |
| `E08` | Chạy lại sau khi đã duyệt | Đánh dấu hủy hiệu lực duyệt, buộc duyệt lại |
| `E09` | Chấm công S09 chưa chốt kỳ | Cảnh báo vàng rõ, cho chờ hoặc nhập tay theo chính sách |
| `E10` | Đơn vị tiền tệ duy nhất | VND `NUMERIC(19,4)` trên toàn bộ bảng tiền tệ |
| `E11` | `Net->Gross` không hội tụ sau 60 vòng | Trả `422 PAYROLL_NET_TO_GROSS_NOT_CONVERGED`, gắn cờ dòng |
| `E12` | Khấu trừ tạm ứng vượt `Net` | Áp `Net = 0`, đẩy dư nợ sang `pay_negative_net_carryovers` |
| `E13` | Module phụ thuộc tắt lúc bootstrap | Đánh dấu `Chờ đồng bộ`, không hỏng giao dịch bật module |
| `E14` | Dữ liệu thật tham chiếu bản ghi `DEMO` | Chặn xóa riêng phần vướng FK (`409 PAYROLL_DEMO_REFERENCED_BY_REAL`) |
| `E15` | Bấm tính lại / khóa kỳ đồng thời | Khóa bi quan `SELECT FOR UPDATE` trên `pay_payroll_runs` |

---

## 5. Lịch Sử Phiên Bản

| Phiên bản | Ngày | Thay đổi | Người thực hiện / Trạng thái |
| :--- | :--- | :--- | :--- |
| `0.1` | `2026-12-28` | Khởi tạo ma trận truy vết phủ `58/58` thao tác, `32/32` AC, `29/29` US, `20/20` BR, `15/15` EC, `34/34` bảng `pay_*` | `sdlc-architect` (PM thực hiện tuần tự) / Draft — Self-reviewed |
