# TASK-562: Deploy, scale và tương thích consumer cho Plugin Data Gateway

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `TASK-562` |
| **Thuộc Feature** | [FEAT-57](./FEAT-57_plugin_data_gateway_service.md) |
| **Sprint** | Sprint 19 — `sprint_19_platform_hardening` |
| **Loại** | Infra / Deployment & contract |
| **Mức độ** | `High` |
| **Trạng thái** | `Done (QA)` — TR-S19-001 1.3 PASS; gateway 2 replica/PDB/readiness; kill pod thật `RESULT=FAILOVER_PASS`; HPA/NetworkPolicy/HA đa node là backlog (2026-12-07) |
| **Tranche** | 2 |
| **Owner** | Developer Agent (infra/platform) khi mở khóa |
| **Reviewer** | Architect; QA/QC; PM |
| **Nguồn** | [FEAT-57](./FEAT-57_plugin_data_gateway_service.md); [SOL-S19-002](../05_solutions/02_SOL-S19-002_tranche_2_3_roadmap.md) (dự kiến) |
| **Depends on** | `TASK-561` |
| **Blocks** | Cutover gateway production |

## 1. Mục tiêu

Đưa gateway lên K8s với autoscaling, health, rate limit, observability và kế hoạch cutover/rollback tương thích consumer.

## 2. Phạm vi dự kiến

| Đường dẫn | Nội dung |
| :--- | :--- |
| `deployments/k8s/` | Deployment/Service/HPA/PDB/NetworkPolicy |
| `docs/07_deployment_guides/` | Cutover, rollback, SLO |
| `src/backend/src/main/resources/application*.properties` | Cấu hình client/proxy |
| `docs/08_developer_guides/` | Contract cho plugin developer |

## 3. Tiêu chí hoàn thành

- [ ] Gateway deploy K8s, HPA theo tải; resource limits rõ.
- [ ] Health/readiness/metrics/tracing hoạt động.
- [ ] Rate limit/timeout/retry có kiểm soát; không khuếch đại lỗi.
- [ ] Cutover từng phần có feature flag; rollback trong một bước.
- [ ] Plugin consumer hiện hữu PASS qua gateway; tài liệu cập nhật.
- [ ] Không lộ secret/token.

## 4. Kiểm chứng

- Deploy staging; chạy smoke/load; so sánh SLO trước/sau.
- Diễn tập rollback; ghi runbook và kết quả.

## 5. Ghi chú

- Không thay thế K8s smoke pipeline của FEAT-64; task này chỉ phục vụ gateway.
- Giữ tenant isolation và audit.

## 6. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | PM tạo task roadmap từ FEAT-57 | PM |
| 0.2 | 2026-12-07 | Dev: triển khai gateway 2 replica trên kind, diễn tập failover thật PASS; thêm script smoke/evidence; trạng thái In Review, chờ QA | Dev platform/DevOps |
| 0.3 | 2026-12-07 | QA TR-S19-001 1.3: xác nhận 2 replica/endpoints/PDB, force delete pod, `endpoints_after_kill=1`, health/gRPC/execute qua pod còn lại, recovery 2/2, `RESULT=FAILOVER_PASS`; chuyển `Done (QA)`, giữ backlog HPA/NetworkPolicy/HA đa node | QA/QC; `s19-tr13-g3-gateway-failover-manual-20261207-070744.log`, `s19-tr13-g3-gateway-final-state-20261207.log` |

## 7. Kết quả triển khai và kiểm chứng 2026-12-07

**Baseline:** `develop` `e6be3e9d` + working tree Sprint 19 chưa commit. Không sửa `src/backend`, `src/frontend`, `plugins/office-webapp`, `plugins/catalog/web`, `e2e`.

### 7.1. Phần đã làm

- Gateway image build thật từ `src/plugin-gateway/Dockerfile` với `--build-arg QUARKUS_OTEL_ENABLED=true`; Dockerfile chạy numeric non-root `USER 999:999` để kubelet chấp nhận `runAsNonRoot`.
- Manifest smoke `deployments/k8s/smoke/gateway.yaml`: Deployment `replicas: 2`, Service `openerp-plugin-gateway` (8089/9091), PDB `minAvailable: 1`, readiness `/q/health/ready`, liveness `/q/health/live`, resource limits, security context non-root.
- `deployments/k8s/plugin-gateway/` (Kustomize production): Deployment 2 replica, Service, PDB, HPA min 2/max 6, NetworkPolicy, ConfigMap.
- Script tái lập `scripts/smoke-gateway-k8s.mjs`: build image gateway/backend OTel/probe, tạo kind cluster, deploy Core PostgreSQL/Redis/backend + gateway + OTel collector, chạy failover, thu evidence.
- Hướng dẫn vận hành/cutover/rollback: `docs/07_deployment_guides/k8s_production_guide.md` mục 2.5.

### 7.2. Kết quả failover thật (kind)

- Cluster `openerp-gateway` (kind, single control-plane), namespace `openerp-gateway-failover`; PostgreSQL/Redis/backend chạy thật trong cụm, gateway 2 pod Ready.
- Trước khi kill: Service có 2 endpoint; 4 lần gọi health qua Service, gRPC ping và execute `catalog.types.visible` đều `RESULT=OK` (`PLUGIN_DATA_SUCCESS`, `total_rows=5`).
- Kill pod đang phục vụ `openerp-plugin-gateway-7f9db79564-pn68r` (`--grace-period=0 --force`); Service hội tụ còn 1 endpoint.
- Sau khi kill: 4 lần health + gRPC ping + execute qua Service đều `RESULT=OK` qua pod còn lại `openerp-plugin-gateway-7f9db79564-vzcdv`.
- Deployment tự phục hồi `recovered_ready_replicas=2`; PDB `minAvailable=1`, `disruptionsAllowed=1`.
- Kết luận run: `RESULT=FAILOVER_PASS`.
- Evidence: `08_testing/evidence/s19-tr13-g3-gateway-failover-manual-20261207-070744.log`
  (chi tiết kill/endpoints/PDB) và `08_testing/evidence/s19-tr13-g3-gateway-final-state-20261207.log`
  (deployment 2/2, Service 8089/9091, endpoints, PDB, collector trước teardown).
- Sau khi lưu evidence: đã xóa kind cluster `openerp-gateway` và registry container `openerp-registry-s19`; image Docker còn lại trong máy dev để chạy lại khi cần.

### 7.3. File thay đổi (trong write scope)

- `src/plugin-gateway/Dockerfile`
- `src/plugin-gateway/src/main/resources/application.properties`
- `deployments/k8s/plugin-gateway/configmap.yaml`
- `deployments/k8s/smoke/gateway.yaml`
- `deployments/k8s/smoke/kind-gateway-config.yaml`
- `deployments/k8s/smoke/probe/GatewayProbe.java`, `deployments/k8s/smoke/probe/Dockerfile`
- `scripts/smoke-gateway-k8s.mjs`
- `docs/07_deployment_guides/k8s_production_guide.md` (mục 2.5/2.6)
- `plugins/catalog/pom.xml` (opt-in OTel profile, TASK-575)

### 7.4. Giới hạn chưa kiểm chứng

- kind single-node: failover pod-level, **không** kiểm chứng node failure/anti-affinity đa node.
- HPA và NetworkPolicy có manifest nhưng chưa bật/chạy thử trong kind (metrics-server/CNI policy không có trong cụm smoke).
- Chưa chạy load test/SLO, chưa kiểm chứng rate limit/timeout/retry dưới tải.
- Chưa deploy staging/production thật; image smoke tag `1.0.0-g3` do registry kind nội bộ, manifest production vẫn dùng `ghcr.io/open-erp/plugin-gateway:1.0.0`.
- Image build dùng local registry `localhost:5001` + CRI pull; pipeline CI thật chưa chạy.
- `scripts/smoke-gateway-k8s.mjs` là orchestrator tái lập đã viết và kiểm tra cú pháp, nhưng **chưa được chạy full PASS end-to-end** sau các sửa đổi image-load; evidence PASS ở trên lấy từ run tay trên cùng manifest/image. QA cần chạy script để xác nhận trước khi dùng làm pipeline chuẩn.

### 7.5. Việc tiếp theo cho QA

- Chạy lại `node scripts/smoke-gateway-k8s.mjs` trên cụm kind/ staging có tối thiểu 2 node, xác nhận evidence mới.
- Kiểm tra HPA scale theo tải, NetworkPolicy chỉ cho Core/plugin gọi 9091.
- Diễn tập rollback một bước theo mục 2.5 (bỏ `OPENERP_PLUGIN_DATA_GATEWAY_URL`, scale gateway về 0 sau khi rollback Core).
- Đối chiếu AC-S19-11; QA đã đóng tại TR-S19-001 1.3 (failover PASS, AC-S19-09/11 Pass). HPA/NetworkPolicy/HA đa node vẫn là backlog riêng, không hồi tố thành PASS.

