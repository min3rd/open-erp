# FEAT-64: Playwright E2E song chế độ, smoke K8s/OCI và OpenTelemetry

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `FEAT-64` |
| **Sprint** | Sprint 19 — `sprint_19_platform_hardening` |
| **Loại** | Feature / Test automation & observability |
| **Mức độ** | `High` |
| **Trạng thái** | `Done (QA)` — TR-S19-001 1.7 PASS; catalog 2/2 + route-change 2/2 + PDF 8/8, K8s failover PASS; OTel web `c8a40e…` 72 span/10 check + Kafka tenant `6b1d9e…` 14/14; TASK-575 Done (2026-12-07) |
| **Tranche** | 3 |
| **Owner** | Developer Agent (QA tooling/platform) khi mở khóa |
| **Reviewer** | QA/QC; Architect; PM |
| **Nguồn** | Goal Chủ dự án 2026-12-06, nhóm G8; [RAW-S19-001](../01_raw_notes/01_RAW-S19-001_platform_hardening_requirements.md); [ANL-S19-001](../02_analysis/01_ANL-S19-001_platform_hardening_analysis.md); [CONF-S19-001](../04_confirmation/01_CONF-S19-001_sprint_19_scope_and_ac.md); [SOL-S19-002](../05_solutions/02_SOL-S19-002_tranche_2_3_roadmap.md) |
| **AC liên quan** | `AC-S19-29`, `AC-S19-30`, `AC-S19-31`, `AC-S19-32` |
| **Depends on** | Tranche 2 QA Pass; stable ID shared UI (`REFACTOR-3`); hạ tầng CI/registry/OTel |
| **Blocks** | `TASK-573`, `TASK-574`, `TASK-575`; kiểm thử hồi quy khi plugin tăng |

## 1. Mục tiêu

Bù khoảng trống kiểm thử hạ tầng và giám sát: Playwright E2E Desktop + Mobile 390×844 dựa trên `#id`, smoke test trên K8s/OCI registry thật trong CI/CD, và OpenTelemetry tracing xuyên Core, gateway, plugin, Kafka.

## 2. Phạm vi

- Playwright fixtures, Page Objects theo inventory `#id`, chạy song chế độ; không thay browser manual QA của QA agent.
- Smoke pipeline: build image, push OCI registry, deploy K8s tạm, healthcheck, chạy luồng chính, cleanup.
- OTel SDK/agent, context propagation HTTP/gRPC/Kafka, sampling, export; dashboard/trace ID trong log.
- Giữ chính sách không viết `.spec.ts` frontend; E2E là test hạ tầng, không phải unit test component.

## 3. Không thuộc phạm vi

- Viết unit test Angular.
- Thay thế TR canonical/browser QA thủ công.
- Hạ tầng observability production đầy đủ ngoài phạm vi được duyệt.

## 4. Task con

| Task | Nội dung | Trạng thái |
| :--- | :--- | :--- |
| [TASK-573](./TASK-573_playwright_dual_mode_e2e.md) | Playwright E2E Desktop/Mobile dựa trên `#id` | Done (QA) |
| [TASK-574](./TASK-574_k8s_oci_registry_smoke.md) | Smoke K8s/OCI registry thật trong CI/CD | Done (QA) |
| [TASK-575](./TASK-575_opentelemetry_tracing.md) | OpenTelemetry tracing xuyên suốt | In Progress (Partial) |

## 5. Tiêu chí hoàn thành

- [ ] Playwright chạy 2 viewport, assert bằng `#id`, 0 selector theo text/class; pipeline fail đúng.
- [ ] Smoke K8s/OCI chạy trên registry thật, không dùng image local; cleanup tài nguyên.
- [ ] Trace nối được request Core → gateway → plugin/Kafka; có trace ID trong log.
- [ ] Không đưa credentials vào repo/log; dùng secret CI.
- [ ] Tài liệu developer/deployment cập nhật; QA dùng được kết quả.

## 6. Rủi ro

- Playwright dễ flaky nếu thiếu stable ID/wait chuẩn.
- K8s smoke tốn tài nguyên/chi phí; cần giới hạn thời gian và cleanup.
- OTel sampling/overhead ảnh hưởng hiệu năng; cần cấu hình theo môi trường.

## 7. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | PM tạo FEAT roadmap từ goal Chủ dự án | PM |
| 0.2 | 2026-12-07 | QA TR-S19-001 1.3: catalog E2E 2/2 (aria-sort/F5/Back/Forward), PDF E2E 2/2, K8s failover `RESULT=FAILOVER_PASS`, OCI targeted 4/4; OTel Core→Gateway cùng trace nhưng plugin/Kafka Partial → `Done (QA, có ngoại lệ)`, TASK-575 giữ In Progress | QA/QC; `s19-tr13-qa-catalog-e2e-clean-20261207-0737.log`, `s19-tr13-qa-pdf-e2e-20261207-0735.log`, `s19-tr13-g3-gateway-failover-manual-20261207-070744.log`, `s19-tr13-otel-traces-fullchain-20261207.json` |
| 0.3 | 2026-12-07 | Fallback Docker non-kind: trace `c1b2c3d4...` 7 span plugin HTTP/gRPC client → gateway gRPC → PostgreSQL + Redis; Kafka producer span chưa có runtime evidence → AC-S19-31/32 vẫn Partial, TASK-575 chưa đóng; QA TR 1.4 sẽ xác nhận | Developer handoff; `s19-tr14-otel/trace-spans.json`; QA TR 1.4 pending |
| 0.4 | 2026-12-07 | QA TR-S19-001 1.4: độc lập gọi lại `e1b2c3d4…` 7 span; full suite 323/0/0/0; Kafka/Web-Core vẫn Partial → `Done (QA, có ngoại lệ)`, TASK-575 giữ In Progress | QA/QC; `s19-tr14-otel/trace-spans-e1b2.json`, `s19-tr14-full-suite-20261207.log` |
