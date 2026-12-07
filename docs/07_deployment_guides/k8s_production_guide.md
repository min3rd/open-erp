# Hướng Dẫn Triển Khai Hệ Thống Lên Kubernetes (K8s Production)

Tài liệu này hướng dẫn chi tiết quy trình triển khai nền tảng `open-erp` lên cụm Kubernetes (EKS, GKE, AKS, hoặc On-Premise K8s) sử dụng **Kustomize**.

---

## 1. Cấu Trúc Manifest K8s
Thư mục `deployments/k8s/` được tổ chức theo chuẩn Kustomize:
- `base/`: Khai báo các tài nguyên dùng chung (Deployments, Services, Ingress, Resource limits, Healthchecks).
- `overlays/staging/`: Cấu hình riêng cho môi trường Staging (Namespace: `openerp-staging`, Host: `staging.openerp.vn`).
- `overlays/production/`: Cấu hình riêng cho môi trường Production (Namespace: `openerp-prod`, Replicas: Backend=5, Web=3, Host: `app.openerp.vn`).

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

### 2.5. Plugin Data Gateway 2 replica, failover và OTel (Sprint 19)

Manifest production nằm tại `deployments/k8s/plugin-gateway/` (Kustomize): Deployment
`replicas: 2`, HPA `minReplicas: 2`, PDB `minAvailable: 1`, readiness
`/q/health/ready`, liveness `/q/health/live`, NetworkPolicy chỉ cho Core/plugin
gọi gRPC `9091`. Image phải chạy non-root; Dockerfile gateway tạo user `openerp`
và manifest đặt `runAsNonRoot: true`, `readOnlyRootFilesystem: true`.

Kiểm chứng kind (không thay thế production, dùng PostgreSQL/Redis thật trong cụm):

```bash
# Build gateway OTel + backend fast-jar OTel + probe image, tạo kind cluster,
# load image, deploy Core/Gateway/Collector, kill 1 gateway pod và kiểm tra
# request tiếp theo qua Service; sau đó gọi Core -> Gateway và lưu trace JSON.
node scripts/smoke-gateway-k8s.mjs

# Dùng lại image/cluster đã build khi lặp lại:
node scripts/smoke-gateway-k8s.mjs --skip-build --reuse --keep
```

Script ghi evidence `s19-tr13-g3-*.log`, `s19-tr13-otel-*.log`,
`s19-tr13-otel-traces-*.json` và summary vào
`docs/sprints/sprint_19_platform_hardening/08_testing/evidence/`. Script chỉ
PASS khi: 2 endpoint ready trước khi kill; sau khi kill pod còn lại phục vụ
health + gRPC ping + execute; Deployment tự phục hồi 2 endpoint; và trace
gateway có `tenant_id`/`plugin_key`/`query_id`. Trường hợp Core→Gateway không
tạo đủ 2 span, script ghi `PARTIAL`, không tuyên bố PASS toàn chuỗi.

Rollback gateway một bước: bỏ `OPENERP_PLUGIN_DATA_GATEWAY_URL`
(`openerp.plugin.data.gateway-url`) để Core quay lại executor nội bộ, hoặc scale
`openerp-plugin-gateway` về 0 sau khi đã rollback Core. Không xóa schema/plugin
ledger khi rollback.

### 2.6. OTel collector cho gateway/plugin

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
| `OPENERP_PLATFORM_PLUGIN_CATALOG` | ConfigMap | CSV plugin tùy chọn (`key[:name_key[:description_key]]`); trống → chỉ `core`. |
| `OPENERP_FRONTEND_URL` | ConfigMap | URL frontend cho email (prod: `https://openerp.9ms.io.vn`). |
| `OPENERP_PLATFORM_IMPERSONATION_TTL_SECONDS` | ConfigMap | TTL phiên Impersonation (mặc định `1800`). |

**CSDL cho plugin Danh mục (Sprint 05)** — xem [docker_deployment_guide.md](docker_deployment_guide.md) mục 5: migration `V4.0.0` cần extension `btree_gist` + `pg_trgm` (trusted, không cần superuser) và seed dữ liệu địa giới đóng gói trong JAR; giới hạn import qua `OPENERP_CATALOG_IMPORT_MAX_ROWS` (mặc định `20000`).

### 3.2. Sprint 19 — RLS, datasource, outbox và OTel

| Biến / cấu hình | Giá trị production | Ghi chú |
| :--- | :--- | :--- |
| `QUARKUS_DATASOURCE_READ_JDBC_URL` | `jdbc:postgresql://pgbouncer:6432/openerp_write` hoặc replica | Read datasource tách primary/replica. |
| `OPENERP_DATASOURCE_READ_ENABLED` | `true` khi có replica | Mặc định `false` để app boot không cần replica. |
| `OPENERP_DATASOURCE_READ_YOUR_WRITES_TTL_SECONDS` | `2` | Read-your-writes qua Redis key tenant/user. |
| PgBouncer | profile `pgbouncer`, `pool_mode=transaction`, port `6432` | Manifest `deployments/k8s/base/pgbouncer-*.yaml`; không dùng session-level `SET`. |
| `OPENERP_PLUGIN_PROVISIONING_USERNAME/PASSWORD` | Secret của role provisioner | Role có quyền tạo schema/role plugin; **không** dùng `openerp_app`. Nếu trống fallback datasource owner (chỉ dev). |
| `OPENERP_OUTBOX_ENABLED` | `true` nếu dùng Kafka | Relay retry/backoff/DLQ; bảng `event_outbox` cần retention/purge. |
| `OPENERP_OUTBOX_RELAY_ROLE` | `openerp_outbox_relay` | Role NOLOGIN/NOBYPASSRLS, chỉ SELECT/UPDATE `event_outbox`; migration `V10.2.0`. Session backend phải có membership role này (migrator/job user); không cấp cho `openerp_app`. |
| `KAFKA_BOOTSTRAP_SERVERS` / `OPENERP_OUTBOX_TOPIC` | broker + topic | DLQ mặc định `openerp.events.dlq`. |
| `QUARKUS_OPENTELEMETRY_ENABLED` | `true` khi có collector | Key đúng Quarkus 3.15: `quarkus.otel.enabled`, `quarkus.otel.exporter.otlp.traces.endpoint`, `quarkus.otel.traces.sampler`, `quarkus.otel.traces.sampler.arg`. Request trace tự gắn `tenant_id`, `plugin_key`, `query_id` (không PII) lên span; Plugin Data Executor gắn thêm `plugin_version`. **`quarkus.otel.enabled` là build-time**: phải build backend với `-Dquarkus.otel.enabled=true` (hoặc `QUARKUS_OTEL_ENABLED=true` trong bước Maven package); `docker build src/backend` mặc định bake `false` và bật env runtime sẽ không tạo span. Sampler cũng là build-time (`parentbased_always_on`, arg `1.0` khi cần thu đủ evidence). |
| `OFFICE_PDF_DECRYPT_MAX_BYTES` | `104857600` | Giới hạn endpoint `POST /api/v1/office/pdf/decrypt`; frontend bật bằng `pdfDecryptUrl` (global/meta), password chỉ trong multipart, không log. |
| Role runtime | `openerp_app` `NOBYPASSRLS`, `NOCREATEROLE` | Migration `V10.0.0`; platform/job role dùng policy/GUC tường minh, không BYPASSRLS trần. |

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
