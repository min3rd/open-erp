# Hướng Dẫn Triển Khai Hệ Thống Lên Kubernetes (K8s Production)

Tài liệu này hướng dẫn chi tiết quy trình triển khai nền tảng `open-erp` lên cụm Kubernetes (EKS, GKE, AKS, hoặc On-Premise K8s) sử dụng **Kustomize**.

> **Cập nhật Sprint 22 (2026-12-17 — Modular Monolith SME):** theo [ADR-S22-001](../sprints/sprint_22_modular_monolith/05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md) 1.0 + chỉ thị người dùng 2026-12-17, `deployments/k8s/base` triển khai **backend monolith** (một image fast-jar Core + 10 module in-process, HTTP 8080, không port 9090/gRPC/mTLS/`plugin-gateway`) và **web** (nginx serve một web dist + `/modules/` tĩnh + proxy `/api/`); bỏ `deployments/k8s/plugin-gateway/**`, bỏ `QUARKUS_GRPC_SERVER_*`; PgBouncer/replica/OTel collector chỉ là optional overlay tùy chọn (không nằm trong mặc định SME). **Scale-out/HA/production hardening ngoài phạm vi Sprint 22** — tài liệu này không tuyên bố production/HA đã kiểm chứng; các mục 2.5/2.6 dưới đây là **lịch sử Superseded** Sprint 19 (plugin-gateway 2 replica, gRPC mTLS).

---

## 1. Cấu Trúc Manifest K8s
Thư mục `deployments/k8s/` được tổ chức theo chuẩn Kustomize:
- `base/`: Khai báo các tài nguyên dùng chung cho monolith (backend deployment/service HTTP 8080, web deployment/service nginx, Ingress, Resource limits, Healthchecks; không còn plugin-gateway/gRPC port).
- `overlays/staging/`: Cấu hình riêng cho môi trường Staging (Namespace: `openerp-staging`, Host: `staging.openerp.vn`).
- `overlays/production/`: Cấu hình riêng cho môi trường Production (Namespace: `openerp-prod`, Replicas: Backend=5, Web=3, Host: `app.openerp.vn` — là cấu hình mẫu, không phải HPA/scale-out đã chứng minh trong Sprint 22).

---

## 2. Các Bước Triển Khai

### 2.1. Kiểm Tra Kết Nối Cụm K8s
```bash
kubectl cluster-info
kubectl get nodes
```

### 2.2. Triển Khai Bằng Runner Tự Động
```bash
# Triển khai môi trường Staging
node scripts/run.mjs deploy-k8s staging

# Triển khai môi trường Production
node scripts/run.mjs deploy-k8s production
```

### 2.3. Kiểm Tra Trạng Thái Pods & Ingress
```bash
kubectl get pods -n openerp-prod -o wide
kubectl get ingress -n openerp-prod
```

### 2.4. Smoke tạm trên kind (không thay production)
```bash
# Cluster kind + image backend/web đã build; chạy namespace openerp-smoke
node scripts/smoke-k8s.mjs --cluster --skip-build \
  --backend-image open-erp/backend:dev \
  --web-image open-erp/web:smoke-static \
  --keep --timeout 600
```
Script kiểm tra backend liveness/readiness, web shell, envelope lỗi đăng nhập `AUTH_INVALID_CREDENTIALS` và proxy web → backend. K8s smoke dùng PostgreSQL/Redis trong namespace tạm, không dùng H2; dọn namespace/cluster sau khi lưu log. Với web dev image, cần cấu hình host-check hoặc dùng static nginx image; manifest smoke hiện dùng cổng 4200.

### 2.5. Plugin Data Gateway 2 replica, failover và OTel (Sprint 19) — LỊCH SỬ, Superseded 2026-12-17

> **Superseded theo ADR-S22-001 1.0 + ADR-S22-002 1.0:** `src/plugin-gateway`, `deployments/k8s/plugin-gateway/**`, gRPC mTLS cổng 9090/9091, `cross_plugin_v1.proto`, plugin-gateway HPA/PDB/NetworkPolicy và các script `smoke-gateway-k8s.mjs` bị xóa/dọn (W3/W9). Giao tiếp liên module hiện hành là **in-process CDI `api` + outbox `module_outbox_events`**; không tuyên bố HA/failover gateway. Nội dung dưới đây giữ nguyên làm lịch sử Sprint 19 (CLOSED 2026-12-15).

Manifest production nằm tại `deployments/k8s/plugin-gateway/` (Kustomize): Deployment
`replicas: 2`, HPA `minReplicas: 2`, PDB `minAvailable: 1`, readiness
`/q/health/ready`, liveness `/q/health/live`, NetworkPolicy chỉ cho Core/plugin
gọi gRPC `9091`. Image phải chạy non-root; Dockerfile gateway tạo user `openerp`
và manifest đặt `runAsNonRoot: true`, `readOnlyRootFilesystem: true`.

Kiểm chứng kind (không thay thế production, dùng PostgreSQL/Redis thật trong cụm):

```bash
# LỊCH SỬ Sprint 19 — script đã bị xóa/dọn ở W9 Sprint 22; không chạy cho monolith.
# node scripts/smoke-gateway-k8s.mjs
```

Script Sprint 19 ghi evidence `s19-tr13-g3-*.log`, `s19-tr13-otel-*.log`,
`s19-tr13-otel-traces-*.json` và summary vào
`docs/sprints/sprint_19_platform_hardening/08_testing/evidence/`.

Rollback gateway Sprint 19 (lịch sử): bỏ `OPENERP_PLUGIN_DATA_GATEWAY_URL`;
Sprint 22 không còn gateway để rollback — rollback triển khai monolith dựa trên backup DB + deploy lại artifact trước Sprint 22 (xem [onpremise_operator_runbook.md](onpremise_operator_runbook.md)).

### 2.6. OTel collector cho gateway/plugin — LỊCH SỬ, Superseded 2026-12-17

> **Superseded:** OTel là tùy chọn tắt mặc định trong monolith SME (`quarkus.otel.enabled=false`); không còn span gateway/gRPC/`plugin_key`. Nếu bật OTel, cấu hình qua biến môi trường backend/web và optional collector overlay; không bắt buộc cho luồng mặc định. Nội dung dưới đây giữ nguyên làm lịch sử Sprint 19.

Gateway image phải build với `--build-arg QUARKUS_OTEL_ENABLED=true`; cấu hình
runtime dùng `QUARKUS_OTEL_ENABLED=true`,
`QUARKUS_OTEL_EXPORTER_OTLP_TRACES_ENDPOINT=http://otel-collector:4317`,
`QUARKUS_OTEL_PROPAGATORS=tracecontext,baggage`. Core gửi `traceparent` qua
`PluginDataGatewayClient` (W3C), gateway extract và nối span; span gateway gắn
`tenant_id`, `plugin_key`, `query_id`, `plugin_version` (không PII).

Plugin container: profile Maven `opentelemetry` trong `plugins/catalog/pom.xml`
chỉ bật khi build với `QUARKUS_OTEL_ENABLED=true`, tránh bật exporter mặc định
trong dev. Collector mẫu `deployments/k8s/smoke/otel-collector.yaml` dùng OTLP
gRPC/HTTP + file exporter để lấy trace nghiệm thu.

Khi chạy smoke full-chain, backend cũng phải được cấu hình
`QUARKUS_OTEL_EXPORTER_OTLP_TRACES_ENDPOINT=http://otel-collector:4317`
(script `smoke-gateway-k8s.mjs` đặt qua `kubectl set env`). Nếu thiếu, gateway
vẫn nối `traceparent` và tạo span con nhưng span Core không tới collector; khi
đó kết quả là `PARTIAL`, không phải PASS. Trace PASS được lưu tại
`s19-tr13-otel-trace-fullchain-*.log` và `s19-tr13-otel-traces-fullchain-*.json`.

---

## 3. Quản Lý Secret & Biến Môi Trường Bảo Mật
Các thông tin nhạy cảm (mật khẩu CSDL, khóa JWT private key, Kafka credentials) **bắt buộc** phải được tạo dưới dạng Kubernetes Secrets:
```bash
kubectl create secret generic openerp-db-secrets \
  --from-literal=POSTGRES_PASSWORD='your_strong_secret_password' \
  -n openerp-prod
```

### 3.1. Secret & cấu hình nền tảng (Sprint 02)

```bash
kubectl create secret generic openerp-platform-secrets \
  --from-literal=OPENERP_ADMIN_BOOTSTRAP_SECRET='doi-secret-manh' \
  -n openerp-prod
```

| Biến môi trường | Nguồn | Mô tả |
| :--- | :--- | :--- |
| `OPENERP_ADMIN_BOOTSTRAP_SECRET` | Secret | Bootstrap first-run + Offline CLI; thiếu → bootstrap bỏ qua an toàn. |
| `OPENERP_PLATFORM_BOOTSTRAP_EMAILS` | ConfigMap/Secret | CSV email Super Admin khởi tạo (chỉ chạy khi không còn SUPER_ADMIN `ACTIVE`). |
| `OPENERP_PLATFORM_PLUGIN_CATALOG` | Lịch sử — đã bỏ | Sprint 22 dùng `ModuleRegistry` tĩnh (`/api/v1/modules`, `/api/v1/platform/modules`). |
| `OPENERP_FRONTEND_URL` | ConfigMap | URL frontend cho email (prod: `https://openerp.9ms.io.vn`). |
| `OPENERP_PLATFORM_IMPERSONATION_TTL_SECONDS` | ConfigMap | TTL phiên Impersonation (mặc định `1800`). |

**CSDL cho plugin Danh mục (Sprint 05)** — xem [docker_deployment_guide.md](docker_deployment_guide.md) mục 5: migration `V4.0.0` cần extension `btree_gist` + `pg_trgm` (trusted, không cần superuser) và seed dữ liệu địa giới đóng gói trong JAR; giới hạn import qua `OPENERP_CATALOG_IMPORT_MAX_ROWS` (mặc định `20000`).

### 3.2. RLS, datasource, outbox và OTel (cập nhật monolith — Sprint 22)

| Biến / cấu hình | Giá trị production | Ghi chú |
| :--- | :--- | :--- |
| `QUARKUS_DATASOURCE_JDBC_URL` | PostgreSQL primary (mặc định) | Một schema `public` + RLS; Flyway V1…V12 chạy khi boot (V12.11 fail nếu thiếu RLS). |
| `QUARKUS_DATASOURCE_READ_JDBC_URL` / `OPENERP_DATASOURCE_READ_ENABLED` | Tùy chọn (mặc định `false`) | Replica là extras ngoài SME; bật cần routing + probe fail-closed như DES-ARCH §6. |
| `QUARKUS_HIBERNATE_ORM_*` / PU `pu-*` | 10 PU `datasource=<default>`, `multitenant=DATABASE`, `packages=...entity` | Resolver trả schema `public` + GUC/role `openerp_app` trong JTA transaction. |
| `OPENERP_MODULE_EVENTS_*` | `enabled=true`, `relay-interval-seconds=5`, `max-attempts=8`, backoff… | Outbox in-process `module_outbox_events`; **không Kafka** cho luồng chính (`%test` tắt relay). |
| `OPENERP_OUTBOX_RELAY_ROLE` | `openerp_outbox_relay` (nếu còn dùng outbox email) | Role NOLOGIN/NOBYPASSRLS; không cấp cho `openerp_app`; không còn relay Kafka. |
| `KAFKA_BOOTSTRAP_SERVERS` / `OPENERP_OUTBOX_TOPIC` | **Không bắt buộc** (chỉ extras nếu có dịch vụ dùng Kafka) | Luồng chính monolith không cần Kafka; không có Kafka producer/consumer trong backend. |
| `OPENERP_PLUGIN_*` (deployer/provisioning/db/runtime/credential/master-key) | **Đã bỏ** | Thuộc plugin runtime/Sprint 21 (Superseded); thay bằng `ModuleRegistry`/`tenant_modules`; role migration dùng owner/provisioner riêng cho Flyway. |
| `QUARKUS_OPENTELEMETRY_ENABLED` | Tùy chọn (mặc định `false`) | Nếu bật: `quarkus.otel.enabled` là build-time; span không còn `plugin_key`/`query_id` gateway; dùng `module_key`/`tenant_id` không PII nếu cấu hình. |
| `OFFICE_PDF_DECRYPT_MAX_BYTES` | `104857600` | Giới hạn endpoint `POST /api/v1/office/pdf/decrypt`; frontend bật bằng `pdfDecryptUrl`, không log password. |
| Role runtime | `openerp_app` `NOBYPASSRLS`, `NOCREATEROLE`, không owner | Role chung cho Core + 10 module; RLS ENABLE/FORCE + GUC transaction-local `app.current_tenant_id`/`app.tenant_id`. PgBouncer chỉ optional overlay (nếu dùng phải `pool_mode=session` + `auth_query`, không transaction pooling cho GUC session). |

> **Ghi chú lịch sử:** các biến `OPENERP_OUTBOX_ENABLED` Kafka, `OPENERP_PLUGIN_PROVISIONING_*`, `OPENERP_PLUGIN_DATA_GATEWAY_URL`, mTLS/gRPC `QUARKUS_GRPC_SERVER_*` và `event_outbox` relay Kafka thuộc baseline trước Sprint 22 — bị xóa/dọn theo ADR-S22-002 (W3). Nội dung chi tiết cũ đã được thay trong bảng trên; không dùng lại cho triển khai Sprint 22.

> `event_outbox` đã được đưa vào RLS bằng `V10.2.0` (BUG-301): `openerp_app` chỉ thấy tenant GUC; relay dùng role `openerp_outbox_relay` qua `SET LOCAL ROLE` và fail-closed nếu không assume được. Registration (`verifyEmail`, `registerBusiness`, `resolveTenantAndIssueToken`) bind GUC tenant mới trước khi ghi role-data-policy/outbox. Production phải pre-create role theo runbook DBA và đảm bảo session backend có membership; nếu chỉ chạy `openerp_app` thuần, outbox relay sẽ dừng an toàn thay vì đọc chéo.
>
> Khi nâng cấp từ DB đã từng chạy bản nháp RLS, `V10.2.1__event_outbox_rls_policy_cleanup.sql` dọn mọi policy không canonical còn sót (ví dụ `pol_event_outbox_tenant_read` `TO PUBLIC`), rồi fail-hard nếu `event_outbox` không hội tụ đúng 6 policy canonical và 0 policy PUBLIC. Chạy migration này trước khi mở traffic; backup theo quy trình trước migration.

- Jobs nền chạy trong pod backend (`audit partition/retention`, `tenant lifecycle`, `impersonation timeout` interval `300s`); với deployment nhiều replica (HPA), Quarkus đảm bảo timer chạy trên từng node nhưng job dùng transaction/row-lock an toàn — theo dõi log `Impersonation timeout` trên `vert.x-worker-thread-*`.
- **Lưu ý timezone**: lưu UTC trong CSDL; hiển thị theo timezone người dùng ở frontend. Không cấu hình TZ địa phương cho container.
- Vận hành khẩn cấp khi mất toàn bộ admin: mở shell vào pod backend và chạy Offline CLI:
  ```bash
  kubectl exec -it deploy/openerp-backend -n openerp-prod -- \
    java -jar quarkus-run.jar admin-cli list-admins
  ```
  Lệnh hỗ trợ: `bootstrap`, `list-admins`, `grant-admin --email X --role R`, `revoke-admin --email X`; không nhận mật khẩu qua tham số; audit `actor_type = CLI`.

---

## 4. Cơ Chế Tự Động Co Giãn (Horizontal Pod Autoscaling - HPA)
Production hỗ trợ HPA tự động tăng số lượng Pod khi tải CPU > 75% hoặc Memory > 80%:
```bash
kubectl autoscale deployment openerp-backend --cpu-percent=75 --min=3 --max=20 -n openerp-prod
```
> **Giới hạn Sprint 22:** scale-out/HA/production hardening **ngoài phạm vi** Sprint 22 (CONF-S22-001 §2.2, NFR-S22-11, A-S22-10). HPA là cấu hình tùy chọn, chưa được kiểm chứng load/replica trong Sprint 22; không tuyên bố đã scale được. Nếu chạy nhiều replica backend với scheduled job (`ModuleEventRelayJob`), cần thiết kế khóa/idempotency trước khi bật (ngoài phạm vi).
