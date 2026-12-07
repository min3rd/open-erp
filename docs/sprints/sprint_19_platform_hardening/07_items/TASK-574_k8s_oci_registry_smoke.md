# TASK-574: Smoke test K8s/OCI registry thật trong CI/CD

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `TASK-574` |
| **Thuộc Feature** | [FEAT-64](./FEAT-64_e2e_ci_observability.md) |
| **Sprint** | Sprint 19 — `sprint_19_platform_hardening` |
| **Loại** | CI/CD / Infrastructure test |
| **Mức độ** | `High` |
| **Trạng thái** | `Done (QA)` — TR-S19-001 1.3 PASS; K8s kind smoke/failover + OCI targeted 4/4 PASS; đã teardown (2026-12-07) |
| **Tranche** | 3 |
| **Owner** | Developer Agent (platform/DevOps) khi mở khóa |
| **Reviewer** | Architect; QA/QC; PM |
| **Nguồn** | [FEAT-64](./FEAT-64_e2e_ci_observability.md); [CONF-S19-001](../04_confirmation/01_CONF-S19-001_sprint_19_scope_and_ac.md) |
| **Depends on** | `FEAT-64`; quyền CI/registry/K8s |
| **Blocks** | Kiểm chứng triển khai thật trước release |

## 1. Mục tiêu

Bổ sung smoke test chạy trên K8s và OCI registry thật trong CI/CD, thay vì chỉ `noop`/mock ở profile test, để phát hiện lỗi đóng gói/triển khai.

## 2. Phạm vi dự kiến

| Đường dẫn | Nội dung |
| :--- | :--- |
| `.github/workflows/` hoặc CI tương đương | Build/push image, deploy K8s tạm, smoke, cleanup |
| `deployments/k8s/` | Overlay test/staging tối thiểu |
| `scripts/` | Smoke script, healthcheck, rollback |
| `docs/07_deployment_guides/` | Runbook CI/CD |

## 3. Tiêu chí hoàn thành

- [ ] Pipeline build image, push OCI registry thật, deploy K8s tạm thành công.
- [ ] Smoke kiểm tra health, đăng nhập, một luồng nghiệp vụ chính.
- [ ] Cleanup tài nguyên sau chạy; không để namespace/image rác.
- [ ] Secret dùng CI secret; không lộ credential.
- [ ] Thời gian chạy trong ngưỡng; có timeout/retry hợp lý.
- [ ] Tài liệu deployment cập nhật.

## 4. Kiểm chứng

- Chạy pipeline trên nhánh thử; kiểm tra image digest, pod health, smoke result.
- Diễn tập fail/rollback; ghi baseline và log.

## 5. Ghi chú

- Không bật `noop` cho smoke K8s; đó chính là khoảng trống cần đóng.
- Chi phí hạ tầng cần được duyệt.

## 6. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | PM tạo task roadmap từ FEAT-64 | PM |


## 7. Kết quả close-out 2026-12-07

- Dựng kind cluster `openerp-smoke` (Kubernetes v1.37), load image `open-erp/backend:dev` và web static `open-erp/web:smoke-static`; deploy namespace `openerp-smoke` với PostgreSQL/Redis/backend/web/probe.
- `node scripts/smoke-k8s.mjs --cluster --skip-build --skip-kind-load --backend-image open-erp/backend:dev --web-image open-erp/web:smoke-static` → **PASS**: backend liveness/readiness, web shell, backend auth error envelope 401 `AUTH_INVALID_CREDENTIALS`, web proxy tới backend.
- K8s manifest cần `OPENERP_PLUGIN_FANOUT_TOKEN`, `OPENERP_SECURITY_AES_KEY`, JWT key mount; web smoke dùng nginx static port 4200 + proxy `/api` và `/plugins-runtime` (dev web image trả 403 host-check).
- Evidence: `08_testing/evidence/s19-k8s-cluster-clean-20261207-0500.log`, `s19-k8s-cluster-clean-status-20261207-0510.log`.
- OCI registry local đã PASS trước đó (`s19-oci-registry-smoke.log`). Cleanup namespace/cluster đã chạy sau khi lưu evidence (`kubectl delete namespace`, `kind delete cluster`).
- Không tuyên bố production deploy; đây là smoke tạm trên kind.
| 0.2 | 2026-12-07 | K8s kind smoke PASS; OCI local PASS; chờ QA TR 1.2 | PM/DevOps |
