# FEAT-57: Tách Plugin Data Gateway thành dịch vụ stateless độc lập

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `FEAT-57` |
| **Sprint** | Sprint 19 — `sprint_19_platform_hardening` |
| **Loại** | Feature / Architecture extraction |
| **Mức độ** | `High` |
| **Trạng thái** | `Done (QA)` — TR-S19-001 1.7 PASS; gateway 2 replica/PDB/kill-pod failover; proto compat 2/2 + gRPC 5/5, module 7/7; 0 High (2026-12-07) |
| **Tranche** | 2 |
| **Owner** | Developer Agent (backend/platform) khi mở khóa |
| **Reviewer** | Architect; QA/QC; PM |
| **Nguồn** | Goal Chủ dự án 2026-12-06, nhóm G3; [RAW-S19-001](../01_raw_notes/01_RAW-S19-001_platform_hardening_requirements.md); [ANL-S19-001](../02_analysis/01_ANL-S19-001_platform_hardening_analysis.md); [CONF-S19-001](../04_confirmation/01_CONF-S19-001_sprint_19_scope_and_ac.md); [SOL-S19-002](../05_solutions/02_SOL-S19-002_tranche_2_3_roadmap.md) |
| **AC liên quan** | `AC-S19-09`, `AC-S19-10`, `AC-S19-11`, `AC-S19-12` |
| **Depends on** | Tranche 1 QA Pass; `ADR-S19-002`; contract gateway hiện hữu |
| **Blocks** | `TASK-561`, `TASK-562`; scale ngang plugin data traffic |

## 1. Mục tiêu

Tách phần xử lý truy vấn `PluginDataServiceGrpc` khỏi Core Quarkus thành dịch vụ stateless độc lập, scale ngang theo lưu lượng plugin mà không kéo theo IAM/Platform.

## 2. Phạm vi

- Xác định bề mặt gRPC/HTTP, auth mTLS/service token, tenant context, schema routing.
- Dịch vụ stateless: không session cục bộ; config/secret qua môi trường.
- Tương thích contract hiện hữu cho plugin zero-DB; giai đoạn chuyển đổi có proxy.
- Deploy K8s, HPA, health/readiness, rate limit, observability.

## 3. Không thuộc phạm vi

- Viết lại plugin SDK.
- Thay đổi nghiệp vụ của plugin.
- Cache invalidation (thuộc `FEAT-58`).

## 4. Task con

| Task | Nội dung | Trạng thái |
| :--- | :--- | :--- |
| [TASK-561](./TASK-561_extract_stateless_data_gateway.md) | Tách service, contract, auth, tenant routing | To Do |
| [TASK-562](./TASK-562_gateway_deploy_scale_contract.md) | Deploy/scale/observability + tương thích consumer | To Do |

## 5. Tiêu chí hoàn thành

- [ ] Gateway chạy độc lập, scale ngang không cần scale Core IAM.
- [ ] Contract gRPC tương thích; plugin hiện hữu không phải sửa hàng loạt.
- [ ] Tenant context và quyền plugin được kiểm tra ở gateway; không tin client.
- [ ] Có load test và SLO latency/error trước khi cắt traffic.
- [ ] Rollback về Core proxy trong một bước.

## 6. Rủi ro

- Tách service làm tăng số hop và độ phức tạp vận hành.
- Auth/service token và tenant context sai có thể gây rò dữ liệu.
- Cần tránh phân mảnh contract giữa Core và gateway.

## 7. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | PM tạo FEAT roadmap từ goal Chủ dự án | PM |
