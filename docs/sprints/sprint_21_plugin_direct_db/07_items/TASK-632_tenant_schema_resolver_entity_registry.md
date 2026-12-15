# TASK-632 — Tenant/schema resolver (tenant,plugin) + Entity Registry

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-632 / Task / Sprint 21 (mở lại 2026-12-14) |
| Trạng thái / phiên bản / severity | **Done 1.0 / High (QA TR-S21-001 3.0 PASS sign-off 2026-12-15; PM DoD REV-S21-002 5.0 CLOSED)** — tenant/schema resolver + Entity Registry; HANDOFF-S21-046/069; live PU PoC PASS; AC-S21-19 Pass |
| Owner / reviewer | `sdlc-developer` / `sdlc-qa` + `sdlc-pm` |
| Đầu vào | `CONF-S21-001` 1.4 (AC-S21-19); `ADR-S21-004` 1.2 §3.1/§3.2-E1; `ADR-S21-001` 0.11 §2.1.1; `DES-DB` 0.14 §17.1.1; `DES-ARCH` 0.15 §19.2 |
| depends_on / blocks | `REFACTOR-10`, Design ready PASS / blocks `TASK-634…636` (PoC schema resolver), QA AC-S21-19 |

## Mục tiêu / AC
Hiện thực `TenantSchemaResolver` do Core cung cấp: nhận `(tenant, plugin)` từ request đã xác thực, connection provider `SET LOCAL search_path = "tenant_<id8>_<plugin>"` trong JTA transaction. Chọn phương án khuyến nghị persistence unit riêng `pu-<plugin>` (dự phòng resolver composite); 6 bước cấu hình cho 9 plugin; regex + Entity Registry validate chống đưa chuỗi bảng/cột trở lại. Không reintroduce string table/column; DDL vẫn Core-only + backup proof gate (Q13). **PoC trên PostgreSQL thật là điều kiện để AC-S21-19 Pass** — trước đó ghi Blocked, không tuyên bố khả thi.

## Write scope (chỉ)
`src/backend/src/main/java/com/vn9melody/openerp/core/tenancy/**`, `core/datasource/**`, `core/registry/**`, `src/backend/src/main/resources/application.properties`, test tương ứng. KHÔNG sửa 9 plugin (thuộc tranche), sdk, rules, docs thiết kế.

## Output
Resolver + datasource/schema routing theo `(tenant,plugin)`, cấu hình Hibernate cho pu-`<plugin>`, Entity Registry mở rộng metadata entity/field/repository/signature, PoC log trên PG thật.

## Kiểm chứng
Test PostgreSQL 16 thật: 2 tenant cùng plugin đọc đúng schema riêng, cross-tenant denied, search_path fail-closed; `mvn` targeted PASS; grep không có string table/column trong resolver config; cấm H2.

## Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-14 | PM tạo item theo reservation | Chỉ thị 2026-12-14; ADR-S21-004 1.2 |
