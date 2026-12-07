# TASK-557: Read/Write datasource trong Quarkus và consistency guard

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `TASK-557` |
| **Thuộc Feature** | [FEAT-55](./FEAT-55_read_write_datasource_pgbouncer.md) |
| **Sprint** | Sprint 19 — `sprint_19_platform_hardening` |
| **Loại** | Backend / Data access |
| **Mức độ** | `High` |
| **Trạng thái** | `Done (QA)` — TR-S19-001 1.3 PASS; read/write datasource + replica routing (2026-12-07) |
| **Tranche** | 1 |
| **Owner** | Developer Agent (backend) |
| **Reviewer** | Architect; QA/QC |
| **Nguồn** | [FEAT-55](./FEAT-55_read_write_datasource_pgbouncer.md); [CONF-S19-001](../04_confirmation/01_CONF-S19-001_sprint_19_scope_and_ac.md); [ADR-S19-002](../05_solutions/04_ADR-S19-002_read_write_datasource_pgbouncer.md) (dự kiến) |
| **Depends on** | `CONF-S19-001`; `ADR-S19-002`; `DES-DB-S19-001` |
| **Blocks** | `TASK-558`; luồng đọc replica |

## 1. Mục tiêu

Cấu hình datasource read/write riêng trong Quarkus và cơ chế chọn datasource tường minh, kèm quy tắc read-after-write để không trả dữ liệu cũ ngoài ý muốn.

## 2. Phạm vi dự kiến

| Đường dẫn | Nội dung |
| :--- | :--- |
| `src/backend/src/main/resources/application*.properties` | `quarkus.datasource.*` read/write; config theo môi trường |
| `src/backend/src/main/java/com/vn9melody/openerp/core/persistence/` | Routing/consistency service hoặc annotation có kiểm soát |
| `src/backend/src/main/java/com/vn9melody/openerp/modules/**` | Chọn read cho truy vấn được khai báo; write dùng primary |
| `src/backend/src/test/java/` | Test routing/consistency |

## 3. Tiêu chí hoàn thành

- [ ] Có datasource read và write riêng; URL/credential qua config, không hardcode.
- [ ] Cơ chế chọn datasource tường minh; không giả định `@Transactional` tự route.
- [ ] Luồng read-after-write dùng primary trong cửa sổ nhất quán; luồng eventual consistency được khai báo.
- [ ] Fallback primary khi replica lag/down; có health/metric.
- [ ] Không ảnh hưởng tenant GUC/RLS; test tích hợp PostgreSQL thật PASS.
- [ ] Có tài liệu developer/deployment cho cấu hình mới.

## 4. Kiểm chứng

- Chạy backend trên PostgreSQL primary + replica giả lập; xác nhận query đi đúng datasource qua log/metric.
- Test ghi rồi đọc ngay trả dữ liệu mới; test replica lag fallback.
- Ghi baseline/lệnh/kết quả vào handoff.

## 5. Ghi chú

- Không đổi API contract.
- Không tự bật read-replica nặng trong local dev mặc định; dùng profile khi cần.

## 6. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | PM tạo task từ FEAT-55 | PM |
