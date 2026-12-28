# [DES-API-S10-001] Thiết Kế API Contract, Enums, `ResponseKey` & Error Codes (`payroll`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `DES-API-S10-001` / Thiết kế API Contract / Sprint 10 (`sprint_10_plugin_payroll`) |
| Trạng thái / phiên bản / cập nhật | Draft / Self-reviewed — Pending Owner Review / `0.1` / `2026-12-28` |
| Owner / reviewer | `sdlc-architect` (PM thực hiện tuần tự) / Self-reviewed; Pending Owner & Independent Review |
| Đầu vào | [DES-DB-S10-001](../db/01_DES-DB-S10-001_payroll_database_design.md) (v0.1), [ANL-S10-001](../../02_analysis/01_ANL-S10-001_payroll_plugin.md) (v1.0), [api_standards.md](../../../../../.agents/rules/api_standards.md) §1–§6 |
| Đọc trước / đọc tiếp | Đọc trước: [DES-DB-S10-001](../db/01_DES-DB-S10-001_payroll_database_design.md) / Đọc tiếp: [DES-UI-S10-001](../ui/01_DES-UI-S10-001_payroll_ui_ux.md) |

---

## 1. Quy Ước Bất Biến (`api_standards.md` §1–§6)

- **Base Path trực tiếp:** **`/api/v1/payroll`** (Modular Monolith SME).
- **4 khuôn mẫu response:** Single, Paginated (`page` 0-based, UI gửi `size` tường minh `20/50/100/200`), List, Error (`UPPER_SNAKE_CASE`, cấm text Việt cứng).
- **DTO `record` định kiểu mạnh + `@JsonProperty("snake_case")`**; cấm `Map<String, Object>`; dùng `PayrollResponseKey`.
- **Enum sai -> `400 PAYROLL_INVALID_FILTER_ENUM`**; module tắt -> **`403 MODULE_DISABLED_FOR_TENANT`** (`params.module = "payroll"`).

---

## 2. Enums Đồng Bộ Java <-> TypeScript (`1-1`)

- `ComponentType`: `EARNING | DEDUCTION | EMPLOYER_CONTRIBUTION`
- `CalcMode`: `GROSS_TO_NET | NET_TO_GROSS`
- `StructureStatus`: `DRAFT | ACTIVE | SUPERSEDED`
- `DecisionStatus`: `DRAFT | PENDING_APPROVAL | APPROVED | APPLIED | REJECTED`
- `InsuranceType`: `BHXH | BHYT | BHTN`
- `RunType`: `CHI_TIET | TONG_HOP`
- `RunStatus`: `DRAFT | CALCULATED | PENDING_APPROVAL | APPROVED | LOCKED`
- `PeriodInputSource`: `MANUAL | KPI_CHANNEL | AUTO_BONUS`
- `AdvanceStatus`: `DRAFT | PENDING_APPROVAL | APPROVED | DISBURSED | REPAYING | SETTLED | REJECTED`
- `PayslipStatus`: `PUBLISHED | CONFIRMED | DISPUTED | FORCE_CLOSED | SUPERSEDED`
- `ExportType`: `ACCOUNTING_EXCEL | BHXH_SUMMARY | ANALYTICS`
- `AuditTabType`: `APPROVAL | DIFF | LINEAGE | ACCESS`

---

## 3. Danh Mục Endpoints (`/api/v1/payroll`)

### 3.1. Cấu trúc, `PayBand`, Quyết định & Quy tắc Pháp lý (`FL01`–`FL03`)
| Method & Path | Quyền | Response | Lỗi chính |
| :--- | :--- | :--- | :--- |
| `GET /components` · `POST /components` · `PUT /components/{id}` · `POST /components/sandbox` | `payroll:config:read/manage` | Paginated / Single | `422 PAYROLL_FORMULA_CIRCULAR` |
| `GET /structures` · `POST /structures` · `PUT /structures/{id}` | `payroll:config:read/manage` | Paginated / Single | `409` buộc tạo version mới |
| `GET /pay-bands` · `POST /pay-bands` · `PUT /pay-bands/{id}` | `payroll:config:read/manage` | Paginated / Single | `400` sai thứ tự min/mid/max |
| `GET /assignments` · `POST /assignments` | `payroll:read/manage` | Paginated / Single | `409` chồng lấn ngày |
| `GET /decisions` · `POST /decisions` · `POST /decisions/{id}/decide` · `POST /decisions/{id}/apply` | `payroll:read/manage/approve` | Paginated / Single | `403 PAYROLL_SOD_VIOLATION`, `409` kỳ khóa |
| `GET /tax-configs` · `POST /tax-configs` · `GET /insurance-configs` · `POST /insurance-configs` | `payroll:config:read/manage` | List / Single | `400` chồng lấn bậc |
| `POST /calculator/preview` · `GET /ot-policies` · `PUT /ot-policies` · `GET /bonus-rules` · `POST /bonus-rules` | `payroll:read/config:manage` | Single / List | `422 PAYROLL_NET_TO_GROSS_NOT_CONVERGED` |

### 3.2. Kỳ lương, Đầu vào, Tính lương, Tạm ứng & Phiếu lương (`FL04`–`FL07`, `FL12`, `FL13`)
| Method & Path | Quyền | Response | Lỗi chính |
| :--- | :--- | :--- | :--- |
| `GET /runs` · `POST /runs` · `POST /runs/{id}/sync-attendance` | `payroll:read/manage` | Paginated / Single | `409` trùng tên kỳ |
| `GET /runs/{id}/inputs` · `POST /runs/{id}/inputs` · `POST /runs/{id}/apply-bonus` | `payroll:read/manage` | Paginated / Single | `409` kỳ đã khóa |
| `POST /inputs/kpi-channel` | `payroll:kpi:ingest` | Single | `409` trùng idempotency |
| `POST /runs/{id}/calculate` · `GET /runs/{id}/lines` · `PUT /runs/{id}/lines/{lineId}` | `payroll:read/manage` | Single / Paginated | `409` kỳ khóa, `422` không hội tụ |
| `POST /runs/{id}/decide` · `POST /runs/{id}/lock` · `POST /runs/{id}/reopen` | `payroll:approve/admin` | Single | `403 PAYROLL_SOD_VIOLATION` |
| `GET /advances` · `POST /advances` · `POST /advances/{id}/decide` · `GET /advances/ledger` | `payroll:self:read/advance:approve` | Paginated / Single | `409 PAYROLL_ADVANCE_LIMIT_EXCEEDED` |
| `POST /runs/{id}/publish-payslips` · `GET /payslips` · `GET /my-payslips` · `POST /payslips/{id}/confirm` · `POST /payslips/{id}/force-close` | `payroll:self:read/read/manage` | Paginated / Single | `403` xem lương người khác |

### 3.3. Phân tích, Xuất kế toán, Audit, Tài liệu & SME Starter Pack (`FL08`–`FL11`, `FL14`)
| Method & Path | Quyền | Response | Lỗi chính |
| :--- | :--- | :--- | :--- |
| `GET /analytics/dashboard` · `GET /analytics/pay-bands` · `GET /analytics/team` | `payroll:read` / `payroll:team:read` | Single | `403` ngoài scope `DEPT` |
| `GET /export-templates` · `POST /export-templates` · `POST /runs/{id}/export` · `GET /sync/accounting` | `payroll:read/export` | List / Single | `409` chưa khóa kỳ |
| `GET /audit/{entityType}/{entityId}` | `payroll:audit:read` | Single | `403` |
| `POST /documents/{entityType}/{id}/render` · `POST /documents/{entityType}/{id}/batch-email` | `payroll:self:read/export` | Single | `403 MODULE_DISABLED_FOR_TENANT` |
| `GET /settings/policy` · `PUT /settings/policy` | `payroll:admin` | Single | `400 PAYROLL_SOD_REASON_REQUIRED` |
| `GET /settings/readiness` · `POST /settings/bootstrap-defaults` · `POST /settings/demo-data/seed` · `POST /settings/demo-data/reset` | `payroll:admin` | Single | `409 PAYROLL_DEMO_REFERENCED_BY_REAL` |

---

## 4. Bộ Mã Lỗi `UPPER_SNAKE_CASE` & Ma Trận Kiểm Thử Backend

- Mã lỗi: `PAYROLL_INVALID_FILTER_ENUM`, `PAYROLL_FORMULA_CIRCULAR`, `PAYROLL_NET_TO_GROSS_NOT_CONVERGED`, `PAYROLL_SOD_VIOLATION`, `PAYROLL_SOD_REASON_REQUIRED`, `PAYROLL_ADVANCE_LIMIT_EXCEEDED`, `PAYROLL_PERIOD_LOCKED`, `PAYROLL_DEMO_REFERENCED_BY_REAL`, `MODULE_DISABLED_FOR_TENANT`.
- **JUnit 5 + RestAssured (PostgreSQL 16 + Redis 7 thật, cấm H2):** cô lập tenant RLS; tách quyền `payroll:read` vs `payroll:self:read` (chặn 403 chéo NV); `pay_access_logs` ghi đủ lượt xem; Formula AST chặn circular; Tax Engine khớp từng bậc; `Net->Gross` hội tụ `<= 1 VND`; `Negative Net carryover`; `E02` đổi lương giữa kỳ; `E15` `SELECT FOR UPDATE`; `bootstrap-defaults` không ghi đè; `demo-data/reset` giữ 100% dữ liệu thật.

---

## 5. Lịch Sử Phiên Bản

| Phiên bản | Ngày | Thay đổi | Người thực hiện / Trạng thái |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-28 | Khởi tạo API Contract `/api/v1/payroll`, enums 1-1, endpoints phủ `FL01`–`FL14` | `sdlc-architect` (PM tuần tự) / Draft — Self-reviewed |
