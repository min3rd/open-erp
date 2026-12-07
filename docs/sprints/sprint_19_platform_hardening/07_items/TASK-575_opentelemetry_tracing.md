# TASK-575: OpenTelemetry tracing xuyên Core, gateway, plugin và Kafka

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `TASK-575` |
| **Thuộc Feature** | [FEAT-64](./FEAT-64_e2e_ci_observability.md) |
| **Sprint** | Sprint 19 — `sprint_19_platform_hardening` |
| **Loại** | Observability / Tracing |
| **Mức độ** | `High` |
| **Trạng thái** | `Done (QA)` — TR-S19-001 1.7: web full-chain `c8a40e39f1ecc8d61b883e972d756ca0` 72 span/10 check (browser→Core→plugin→gRPC gateway→PostgreSQL/Redis) + Kafka tenant `6b1d9e3f5a7c4b208d4e6f8a0b2c4d6e` producer/consumer 14/14 với `tenant_id`/`plugin_key`/`query_id`; QA rerun `12c8d437…` 98 span/10 check; AC-S19-31/32 Pass (2026-12-07) |
| **Tranche** | 3 |
| **Owner** | Developer Agent (platform) khi mở khóa |
| **Reviewer** | Architect; QA/QC; PM |
| **Nguồn** | [FEAT-64](./FEAT-64_e2e_ci_observability.md); [CONF-S19-001](../04_confirmation/01_CONF-S19-001_sprint_19_scope_and_ac.md) |
| **Depends on** | `FEAT-64`; quyết định OTel backend/sampling; gateway/outbox nếu có |
| **Blocks** | Chẩn đoán liên dịch vụ |

## 1. Mục tiêu

Tích hợp OpenTelemetry xuyên Core, Plugin Data Gateway, plugin runtime và Kafka; propagate context qua HTTP/gRPC/message và có trace ID trong log.

## 2. Phạm vi dự kiến

| Đường dẫn | Nội dung |
| :--- | :--- |
| `src/backend/pom.xml` + config | OTel SDK/exporter |
| `src/plugin-gateway/` | Tracing cho gateway |
| `plugins/sdk/` | Context propagation cho plugin |
| `deployments/k8s/` | Collector/agent, sampling config |
| `docs/07_deployment_guides/` | Hướng dẫn vận hành |

## 3. Tiêu chí hoàn thành

- [ ] Trace nối được request Core → gateway → plugin; span có tenant/plugin attribute an toàn.
- [ ] Context propagate qua Kafka message header.
- [ ] Trace ID xuất hiện trong log; sampling theo môi trường.
- [ ] Không ghi dữ liệu nhạy cảm/PII vào span attribute.
- [ ] Overhead trong ngưỡng; có dashboard/query mẫu.
- [ ] Tài liệu deployment/developer cập nhật.

## 4. Kiểm chứng

- Chạy luồng mẫu, kiểm tra trace trong backend OTel; đo overhead.
- Kiểm tra correlation log/trace; ghi baseline.

## 5. Ghi chú

- Không bật exporter nặng trong local dev mặc định.
- Chọn backend theo quyết định CONF (Jaeger/Tempo/Collector).

## 6. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | PM tạo task roadmap từ FEAT-64 | PM |
| 0.2 | 2026-12-07 | Trace thật Core/HTTP/Redis với tenant/plugin/query; Web/Gateway/Plugin/DB còn Partial | PM/DevOps |
| 0.3 | 2026-12-07 | Gateway OTel + Core → Gateway cùng trace_id PASS trên kind; plugin container/Kafka Partial; In Review | Dev platform/DevOps |
| 0.4 | 2026-12-07 | QA TR-S19-001 1.3 xác nhận trace `d6f70f6a…` 2 span parent/child Core→Gateway, attributes tenant/plugin/query/version; plugin container/DB/Redis/Kafka vẫn thiếu → giữ `In Progress (Partial)`, AC-S19-31 Partial; không đóng task | QA/QC; `s19-tr13-otel-traces-fullchain-20261207.json`, `s19-tr13-otel-trace-fullchain-20261207.log` |
| 0.5 | 2026-12-07 | Fallback Docker (không kind): SDK inject W3C `traceparent` + client span; gateway gRPC server join trace; gateway PostgreSQL span; plugin Redis `get/setex`; trace `c1b2c3d4e5f60718293a4b5c6d7e8f90` **7 span**; Kafka producer span mới có code, chưa có broker/outbox runtime → **vẫn Partial**, AC-S19-31/32 chưa Pass | Developer handoff; `s19-tr14-otel/trace-spans.json`, `collector-trace-c1b2.json`, `run.log`; QA TR 1.4 pending |
| 0.6 | 2026-12-07 | QA TR-S19-001 1.4: gọi lại flow độc lập `e1b2c3d4…` cũng **7 span** đúng parent/child; full suite 323/0/0/0; Kafka producer/Web-Core full causal vẫn thiếu → giữ `In Progress (Partial)`, AC-S19-31/32 Partial; không đóng task | QA/QC; `s19-tr14-otel/trace-spans-e1b2.json`, `qa-trace-e1b2-run.log`, `s19-tr14-full-suite-20261207.log` |


## 7. Kết quả close-out 2026-12-07

- Bổ sung `RequestTraceFilter` gắn `tenant_id`, `plugin_key`, `query_id` lên span OTel hiện hành (không PII); `PluginDataExecutor` tiếp tục gắn `tenant_id`/`plugin_key`/`query_id`/`plugin_version`.
- Chạy `TenantGucFilterApiTest` với `quarkus.otel.enabled=true`, sampler `always_on`, exporter OTLP `localhost:4317`: **6/6 PASS**.
- Collector `otel/opentelemetry-collector-contrib` nhận trace thật và ghi file exporter; span `GET /api/v1/test/tenant-guc-probe` có `trace_id=44cdfbaeff320ae57a747dc28743a7ca`, `tenant_id=664eebe9-4258-4f48-8996-327a9f97450a`, `plugin_key=catalog`, `query_id=s19-otel-e2e-1`, status 200; có span Redis DB.
- Evidence: `08_testing/evidence/s19-otel-trace-20261207-0332.log`, `s19-otel-trace-summary.json`, `.tmp/otel/out/traces.json`.
- Còn thiếu: trace xuyên Web → Gateway → Plugin → DB query (Kafka/plugin runtime) trong một luồng thật; AC-S19-31 ghi **Partial**, không tuyên bố full Pass.

## 8. Kết quả gateway/plugin OTel 2026-12-07

**Baseline:** `develop` `e6be3e9d` + working tree Sprint 19 chưa commit. Không sửa `src/backend/src/main/resources/application.properties` (backend Core do agent khác phụ trách).

### 8.1. Gateway OTel

- Build gateway image thật từ `src/plugin-gateway/Dockerfile` với `--build-arg QUARKUS_OTEL_ENABLED=true`.
- `src/plugin-gateway/src/main/resources/application.properties` dùng đúng key Quarkus 3.15: `quarkus.otel.enabled`, `quarkus.otel.exporter.otlp.traces.endpoint`, `quarkus.otel.propagators=tracecontext,baggage`, sampler `parentbased_traceidratio` (arg 0.1).
- `deployments/k8s/plugin-gateway/configmap.yaml` bổ sung env exporter/propagator cho runtime.
- Gateway extract `traceparent` W3C do Core gửi qua `PluginDataGatewayClient`; `GatewayDataExecutor.spanAttributes` gắn `tenant_id`, `plugin_key`, `query_id`, `plugin_version` lên span hiện hành (không PII).

### 8.2. Collector và trace full-chain

- Collector `otel/opentelemetry-collector-contrib` (OTLP gRPC 4317/HTTP 4318 + file exporter `/out/traces.json`) chạy trong namespace `openerp-gateway-failover`; manifest `deployments/k8s/smoke/otel-collector.yaml`.
- Core backend smoke image build với `-Dquarkus.otel.enabled=true`; runtime trong cụm được cấu hình qua `kubectl set env` (không sửa file config backend):
  `QUARKUS_OTEL_ENABLED=true`, `QUARKUS_OPENTELEMETRY_ENABLED=true`,
  `QUARKUS_OTEL_EXPORTER_OTLP_TRACES_ENDPOINT=http://otel-collector:4317`,
  `QUARKUS_OTEL_PROPAGATORS=tracecontext,baggage`.
- Probe trong cụm gọi Core gRPC `openerp-backend-svc:9090` (service token plugin `catalog`), Core proxy sang Gateway `openerp-plugin-gateway:9091`; kết quả `PLUGIN_DATA_SUCCESS`, `total_rows=5`.
- Trace `d6f70f6a799da7816ff987e2f4f9c6d5` có đúng 2 span cùng trace:
  - Core backend: `openerp.plugin.data.v1.PluginDataService/Execute`, kind SERVER, `span_id=3f32bc7e1fdce20b`, parent là traceparent do probe gửi.
  - Gateway: cùng tên span, kind SERVER, `span_id=c0bcfa7ca1f9cb79`, `parent_span_id=3f32bc7e1fdce20b` (đúng span Core), attributes `tenant_id=00000000-0000-0000-0000-000000000001`, `plugin_key=catalog`, `query_id=catalog.types.visible`, `plugin_version=1.0.0`.
- Gateway-direct trace `11112222333344445555666677778888` cũng PASS với đủ attributes trên.
- Evidence:
  - `08_testing/evidence/s19-tr13-otel-trace-fullchain-20261207.log`
  - `08_testing/evidence/s19-tr13-otel-traces-fullchain-20261207.json`
  - `08_testing/evidence/s19-tr13-otel-trace-20261207.log`
  - `08_testing/evidence/s19-tr13-otel-traces-20261207.json`

### 8.3. Plugin runtime OTel (PARTIAL)

- `plugins/catalog/pom.xml` thêm Maven profile `opentelemetry`, chỉ active khi build với env `QUARKUS_OTEL_ENABLED=true`; build thử `QUARKUS_OTEL_ENABLED=true mvn -q -B -f plugins/pom.xml -pl catalog -am package -Dmaven.test.skip=true` PASS và `quarkus-application.dat` chứa OTel.
- Trong deployment hiện tại, catalog query được `GatewayDataExecutor` thực thi trong gateway; không có catalog container riêng nên không thu được span plugin container.
- Plugin là gRPC client gọi Core cần SDK tự inject `traceparent` ra ngoài (`plugins/sdk` Java code); thay đổi này ngoài write scope được giao nên chưa làm. Không tuyên bố PASS cho plugin container.
- Kafka/outbox header propagation chưa chạy thử trong đợt này.

### 8.4. Kết luận mức độ

| Hạng mục | Kết quả |
| :--- | :--- |
| Gateway exporter/propagator/W3C extraction | PASS |
| Core → Gateway cùng `trace_id`, quan hệ parent-child | PASS |
| Span attributes `tenant_id`/`plugin_key`/`query_id`/`plugin_version` trên gateway | PASS |
| Plugin container execution span | PARTIAL/BLOCKED (SDK change ngoài scope) |
| Kafka trace propagation | Chưa kiểm chứng |
| Web → Core trace | Chưa chạy trong đợt này (đã có trace Core/HTTP trước đó) |

### 8.5. Việc tiếp theo

- QA TR-S19-001 1.3 đã đối chiếu evidence và xác nhận AC-S19-31 vẫn **Partial**, không đóng task. Lưu ý: trace PASS ở mục 8.2 lấy từ run tay trên cùng image/manifest; script orchestrator đã có nhưng chưa được xác nhận full PASS end-to-end.
- Architect/plugin owner quyết định bổ sung traceparent injection vào `plugins/sdk` và build plugin container có OTel; sau đó mở lại TASK-575 để kiểm chứng span plugin.
- Bổ sung test Kafka header propagation khi outbox/Kafka được bật trong môi trường QA.

## 9. Fallback Docker non-kind 2026-12-07 (TR 1.4)

- SDK `PluginDataClient` tạo span CLIENT `plugin.data.gateway.Execute`, inject W3C `traceparent` vào gRPC metadata; gateway extract đúng nên span gateway nối cùng trace.
- Trace nghiệm thu `c1b2c3d4e5f60718293a4b5c6d7e8f90`, 7 span:
  1. `plugin-catalog` — `GET /api/v1/catalog/types` (SERVER, remote parent).
  2. `plugin-catalog` — `get` Redis (CLIENT).
  3. `plugin-catalog` — `get` Redis (CLIENT).
  4. `plugin-catalog` — `plugin.data.gateway.Execute` (CLIENT, gRPC).
  5. `openerp-plugin-gateway` — `openerp.plugin.data.v1.PluginDataService/Execute` (SERVER).
  6. `openerp-plugin-gateway` — `postgresql catalog.types.visible` (CLIENT; `db.system=postgresql`, `db.operation=LIST`, `db.sql.table=catalog_types`, `db.response.returned_rows=5`, `tenant_id`, `plugin_key`, `query_id`).
  7. `plugin-catalog` — `setex` Redis (CLIENT).
- Gateway phải build với `-Dquarkus.otel.enabled=true`; chỉ set env runtime không đủ (lần đầu bị cố định `false`).
- **Chưa đạt:** Kafka producer span chưa có evidence runtime (broker/outbox flow chưa chạy trong fallback); chưa có Web→Core HTTP span trong chính trace này (dùng W3C `traceparent` header; Web trace trước đó đã chứng minh propagation). Vì vậy AC-S19-31/32 **giữ Partial**, không đóng task.
- Evidence: `08_testing/evidence/s19-tr14-otel/trace-spans.json`, `collector-trace-c1b2.json`, `run.log`, `containers.log`.

## 10. Kết quả full-chain Web + Kafka 2026-12-07 (TR 1.6)

- **Web full-chain (Docker local, không kind):** trace `c8a40e39f1ecc8d61b883e972d756ca0`, **72 span / 10/10 check**. Browser `traceparent` `00-c8a40e…-4ff971f7adc6cac0-01`; Core HTTP `GET /api/v1/plugins/runtime/{pluginKey}/{path:.*}` (`410fe4a658e2f25f`, parent = browser `4ff971f7adc6cac0`, HTTP 200, `tenant_id`/`plugin_key=catalog`/`query_id`) → plugin HTTP `d2eaf6a9fddf5710` → plugin gRPC client `ae8ad791b56f88cf` → gateway gRPC server `4d3c1fe6be8a61b5` → gateway PostgreSQL `26c830dff3c4007c` (`catalog.types.visible`, 5 rows, `tenant_id/plugin_key/query_id`); Redis `711214ab45b3a5b6` cùng trace. QA rerun trace `12c8d437f8aa60f6ba1ab08ffa83c90d`, **98 span/10 check** (lần đầu hit Redis cache 7/10, đã ghi lịch sử trong TR 1.5).
- **Kafka tenant:** trace `6b1d9e3f5a7c4b208d4e6f8a0b2c4d6e`, **14/14 check**. Producer `kafka publish openerp.events` `ce645b8181f7b946` (PRODUCER, parent synthetic `0000000000000001`) → consumer `outbox.consume` `ead48ad195d452ae` (CONSUMER, parent = producer). Cả hai span có `tenant_id=815326cf-1a59-4c18-bb70-605399d6c6d8`, `plugin_key=catalog`, `query_id=catalog.types.visible`; Kafka headers có `event_id/event_type/tenant_id/trace_id` và `traceparent=00-6b1d…-ce645b8181f7b946-01`; outbox row `PUBLISHED attempts=1`, checkpoint `outbox-email` đã ghi.
- **Cấu hình:** `OutboxPublisher` đọc `openerp.outbox.kafka.bootstrap.servers` runtime (container dùng `kafka:29092`); OTel backend build-time `-Dquarkus.otel.enabled=true`; catalog OTel container mang network alias `openerp-plugin-catalog-1-0-0` (container cũ đã stop); gateway plaintext nội bộ với `publicKey.pem`.
- **Giới hạn:** browser không có OTel SDK nên span browser chỉ là W3C `traceparent` (không export); producer parent synthetic vì `event_outbox` chỉ lưu `trace_id`; consumer là in-process post-commit dispatcher (broker header được kiểm riêng); OTel activation là build-time, plain `docker build src/backend` sẽ tắt tracing.
- **Kết luận:** AC-S19-31/32 **Pass**; `TASK-575` **Done (QA)**. Evidence: `08_testing/evidence/trace-spans-web-core.json`/`.log`, `s19-tr15-otel-kafka-tenant-20261207-044053.json`/`.log`, `s19-tr15-otel-browser-headers-20261207-044107.log`, `s19-tr15-otel-collector-subset-20261207-044107.json`.
