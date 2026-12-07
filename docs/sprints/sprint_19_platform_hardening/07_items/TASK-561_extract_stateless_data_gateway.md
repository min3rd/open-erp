# TASK-561: Tách Plugin Data Gateway thành dịch vụ stateless

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `TASK-561` |
| **Thuộc Feature** | [FEAT-57](./FEAT-57_plugin_data_gateway_service.md) |
| **Sprint** | Sprint 19 — `sprint_19_platform_hardening` |
| **Loại** | Backend / Service extraction |
| **Mức độ** | `High` |
| **Trạng thái** | `Done (QA)` — TR-S19-001 1.3 PASS; stateless Plugin Data Gateway + failover (2026-12-07) |
| **Tranche** | 2 |
| **Owner** | Developer Agent (backend/platform) khi mở khóa |
| **Reviewer** | Architect; QA/QC |
| **Nguồn** | [FEAT-57](./FEAT-57_plugin_data_gateway_service.md); [SOL-S19-002](../05_solutions/02_SOL-S19-002_tranche_2_3_roadmap.md) (dự kiến) |
| **Depends on** | `FEAT-57`; Tranche 1 QA Pass; contract gateway hiện hữu |
| **Blocks** | `TASK-562`; scale ngang plugin data |

## 1. Mục tiêu

Tách phần xử lý `PluginDataServiceGrpc` khỏi Core thành dịch vụ stateless độc lập, giữ contract và tenant isolation.

## 2. Phạm vi dự kiến

| Đường dẫn | Nội dung |
| :--- | :--- |
| `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/data/` | Tách logic gateway/service |
| `plugins/sdk/src/main/proto/` | Contract gRPC; version nếu cần |
| `src/plugin-gateway/` hoặc module Maven mới | Ứng dụng Quarkus stateless |
| `deployments/k8s/` | Manifest riêng |

## 3. Tiêu chí hoàn thành

- [ ] Gateway chạy độc lập, không session cục bộ; scale ngang được.
- [ ] Contract gRPC tương thích; plugin hiện hữu không phải sửa.
- [ ] Auth mTLS/service token + tenant context kiểm tra tại gateway.
- [ ] Không truy cập bảng plugin trực tiếp trái quy tắc; vẫn qua schema/role được cấp.
- [ ] Có proxy tương thích và rollback về Core.
- [ ] Test contract + load test cơ bản trên PostgreSQL thật.

## 4. Kiểm chứng

- Chạy plugin mẫu qua gateway mới; so sánh response với Core.
- Load test nhẹ; ghi latency/error; ghi baseline.

## 5. Ghi chú

- Không đổi nghiệp vụ/plugin.
- Không gộp cache invalidation (FEAT-58).

## 6. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | PM tạo task roadmap từ FEAT-57 | PM |
