# Sprint 19 Reading Guide — Gia cố Nền tảng: Cô lập Tenant, Mở rộng Dữ liệu, Gateway, Sự kiện & Micro-Frontend

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | READ-S19-001 / Reading guide / Sprint 19 |
| Trạng thái / phiên bản / cập nhật | **CLOSED 2026-12-15** — Sprint 19 đóng kỹ thuật + nghiệm thu người dùng ghi nhận / 1.8 / 2026-12-15 (QA `TR-S19-001` 1.7 PASS, 32/32 AC Pass, 0 Critical/High/Medium/Low mở; PM DoD `REV-S19-001` **1.6 CLOSED**; nguồn đóng: yêu cầu trực tiếp của người dùng phiên chính 2026-12-15 *"hoàn thành sprint 19 đi nhé và tạo PR đóng sprint đi"* — PM ghi nhận, không tự ký thay khách hàng; code Sprint 19 đã commit `8281238e`, có mặt trong `origin/develop`; `TASK-560` backlog có owner/đích tại `REV-S20-001`) |
| Owner / reviewer | `sdlc-pm` / Chưa review độc lập |
| Đầu vào | Goal trực tiếp của Chủ dự án ngày 2026-12-06; baseline `develop` commit `e6be3e9d`, working tree Sprint 19 chưa commit |
| Đọc trước / đọc tiếp | [AGENTS.md](../../../AGENTS.md) · [core_sdlc.md](../../../.agents/rules/core_sdlc.md) · [documentation_standards.md](../../../.agents/rules/documentation_standards.md) / [RAW-S19-001](./01_raw_notes/01_RAW-S19-001_platform_hardening_requirements.md) |

## 1. Mục tiêu Sprint 19

Chương trình cải tiến kiến trúc nền tảng của open-erp theo 8 nhóm vấn đề do Chủ dự án đặt ngày 2026-12-06:

1. Cô lập dữ liệu Core bằng PostgreSQL RLS, `TenantBaseEntity` và `SET LOCAL` tenant GUC theo phiên kết nối.
2. Giảm nghẽn single-primary và phình schema bằng Read/Write datasource, PgBouncer và Database-per-Tenant cho khách thuê lớn.
3. Tách Plugin Data Gateway thành dịch vụ stateless độc lập để scale ngang.
4. Bảo đảm nhất quán ngoài transaction bằng Transactional Outbox + Kafka retry/DLQ và phát sự kiện vô hiệu hóa cache tập trung qua `plugin-sdk`.
5. Giảm phình bundle và xung đột CSS micro-frontend bằng shared singleton runtime có kiểm soát phiên bản và Open Shadow DOM + CSS Variables.
6. Chuẩn hóa List State về `@shared`, payload `op:route-change`, `ErrorCode` enum, API định danh `#id`, phiên bản Node và phát hành `@open-erp/cli`/`@open-erp/ui-sdk`.
7. Nâng giới hạn `office-webapp` cho PDF mã hóa/tệp lớn bằng Web Worker `OffscreenCanvas` và adapter WASM/server-side fallback.
8. Bổ sung Playwright E2E song chế độ theo `#id`, smoke test K8s/OCI registry thật trong CI/CD và OpenTelemetry tracing xuyên suốt.

Sprint 19 là **chương trình gia cố nền tảng**, không thay thế nghiệp vụ Sprint 17/18. Hai sprint 17/18 hiện chỉ có bước 00–04, `CONF-S17-001`/`CONF-S18-001` đã Approve nhưng chưa có `SOL`/`DES`/item; Sprint 19 không chiếm dụng ID hoặc pack của hai sprint này.

## 2. Trạng thái Sprint 17/18 tại thời điểm mở Sprint 19

| Sprint | Trạng thái thực tế | Ảnh hưởng tới Sprint 19 |
| :--- | :--- | :--- |
| Sprint 17 `sprint_17_plugin_accounting` | Có 00–04; `CONF-S17-001` 1.0 Approved 2026-11-15; chưa có `05_solutions/` và `06_designs/` | Thiết kế accounting sau này phải tuân RLS/tenant GUC, datasource routing và gateway contract của Sprint 19 |
| Sprint 18 `sprint_18_plugin_project_task` | Có 00–04; `CONF-S18-001` 1.0 Approved 2026-11-15; chưa có `05_solutions/` và `06_designs/` | Thiết kế project-task sau này phải tuân outbox/cache invalidation và tenant isolation của Sprint 19 |

## 3. Lộ trình đọc và bản đồ tài liệu

Khách hàng đọc 01–04 và 08–09. Developer đọc CONF, SOL/ADR, DES, item, QA/review. Người mới đọc [Developer Reading Guide](../../08_developer_guides/00_READING_GUIDE.md) trước.

| Thứ tự | ID | Link file | Nội dung | Owner | Trạng thái |
| :--- | :--- | :--- | :--- | :--- | :--- |
| 00 | READ-S19-001 | [00_READING_GUIDE.md](./00_READING_GUIDE.md) | Mục tiêu, lộ trình, gate, danh mục ID | PM | Close-out 1.7 |
| 01.01 | RAW-S19-001 | [01_RAW-S19-001_platform_hardening_requirements.md](./01_raw_notes/01_RAW-S19-001_platform_hardening_requirements.md) | Nguyên văn 8 nhóm vấn đề/giải pháp, tách yêu cầu và phương hướng kỹ thuật | BA | Draft |
| 02.01 | ANL-S19-001 | [01_ANL-S19-001_platform_hardening_analysis.md](./02_analysis/01_ANL-S19-001_platform_hardening_analysis.md) | Problem statement, scope, user stories, AC nháp, risk, tranche | BA | Draft |
| 03.01 | BENCH-S19-001 | [01_BENCH-S19-001_platform_hardening_benchmarks.md](./03_benchmarks/01_BENCH-S19-001_platform_hardening_benchmarks.md) | Đối chuẩn RLS, PgBouncer, Outbox, Module Federation, Shadow DOM, Playwright, OTel | BA | Draft |
| 04.01 | CONF-S19-001 | [01_CONF-S19-001_sprint_19_scope_and_ac.md](./04_confirmation/01_CONF-S19-001_sprint_19_scope_and_ac.md) | Scope/AC, câu hỏi cần Chủ dự án quyết, gate Pending | BA + Chủ dự án | Draft, Pending sign-off |
| 05.01 | SOL-S19-001 | [01_SOL-S19-001_platform_hardening_solution.md](./05_solutions/01_SOL-S19-001_platform_hardening_solution.md) | Giải pháp tổng thể, trade-off, dependency | Architect | Draft (Provisional) 0.1 |
| 05.02 | SOL-S19-002 | [02_SOL-S19-002_tranche_2_3_roadmap.md](./05_solutions/02_SOL-S19-002_tranche_2_3_roadmap.md) | Roadmap Tranche 2–3, điều kiện mở khóa | Architect | Draft (Provisional) 0.1 |
| 05.03 | ADR-S19-001 | [03_ADR-S19-001_rls_session_tenant_guc.md](./05_solutions/03_ADR-S19-001_rls_session_tenant_guc.md) | Quyết định RLS + session tenant GUC + `TenantBaseEntity` | Architect | Proposed 0.1 |
| 05.04 | ADR-S19-002 | [04_ADR-S19-002_read_write_datasource_pgbouncer.md](./05_solutions/04_ADR-S19-002_read_write_datasource_pgbouncer.md) | Quyết định Read/Write datasource + PgBouncer | Architect | Proposed 0.1 |
| 05.05 | ADR-S19-003 | [05_ADR-S19-003_error_code_enum.md](./05_solutions/05_ADR-S19-003_error_code_enum.md) | Quyết định `ErrorCode` từ hằng String sang Enum | Architect | Proposed 0.1 |
| 05.06 | ADR-S19-004 | [06_ADR-S19-004_shared_list_state_route_change.md](./05_solutions/06_ADR-S19-004_shared_list_state_route_change.md) | Quyết định List State `@shared` + payload `op:route-change` | Architect | Proposed 0.1 |
| 06.01 | DES-ARCH-S19-001 | [01_DES-ARCH-S19-001_tranche_1_runtime_and_dataflow.md](./06_designs/architecture/01_DES-ARCH-S19-001_tranche_1_runtime_and_dataflow.md) | Kiến trúc/flow Tranche 1 | Architect | Draft (Provisional) 0.1 |
| 06.02 | DES-DB-S19-001 | [01_DES-DB-S19-001_rls_tenant_base_entity.md](./06_designs/db/01_DES-DB-S19-001_rls_tenant_base_entity.md) | DB: tenant columns, RLS policy, migration/backfill, pooling | Architect | Draft (Provisional) 0.1 |
| 06.03 | DES-API-S19-001 | [01_DES-API-S19-001_error_code_enum_contract.md](./06_designs/api/01_DES-API-S19-001_error_code_enum_contract.md) | API: enum contract, serialization, TS parity | Architect | Draft (Provisional) 0.1 |
| 06.04 | DES-UI-S19-001 | [01_DES-UI-S19-001_shared_list_state_route_change.md](./06_designs/ui/01_DES-UI-S19-001_shared_list_state_route_change.md) | UI: List State, route-change payload, Web/Mobile/plugin | Architect | Draft (Provisional) 0.1 |
| 07 | FEAT/TASK/REFACTOR | [07_items/](./07_items/) | Backlog toàn chương trình; 36 item có file riêng + `BUG-310` | Developer | Done (QA) — `TASK-575` Done, `REFACTOR-3` Done, `BUG-306`/`BUG-310` Resolved |
| 08.01 | TP-S19-001 | [01_TP-S19-001](./08_testing/01_TP-S19-001_platform_hardening_test_plan.md) | Test plan Tranche 1; 8 flow F-01…F-08 | QA | Used 1.0 |
| 08.02 | TR-S19-001 | [02_TR-S19-001](./08_testing/02_TR-S19-001_platform_hardening_qa.md) (một TR canonical duy nhất) | Baseline, luồng E2E, ảnh nhúng | QA | Used 1.7 — PASS; 32/32 AC; 0 mọi mức mở |
| 09.01 | REV-S19-001 | [01_REV-S19-001](./09_review/01_REV-S19-001_sprint_19_dod_review.md) | DoD, backlog, closure | PM | Used 1.6 — **CLOSED 2026-12-15**; nghiệm thu người dùng ghi nhận (nguồn yêu cầu trực tiếp 2026-12-15) |

## 4. Phân đợt triển khai (Tranche)

| Tranche | Phạm vi | Điều kiện mở khóa | Trạng thái |
| :--- | :--- | :--- | :--- |
| Tranche 1 | RLS + `TenantBaseEntity` + session tenant GUC; Read/Write datasource + PgBouncer; `ErrorCode` enum; List State + `op:route-change` về `@shared` | `CONF-S19-001` owner-directed; `SOL/ADR/DES` Implementation Baseline (Self-reviewed) | Done (QA) — TR 1.7 |
| Tranche 2 | Tách Plugin Data Gateway; Transactional Outbox + Kafka retry/DLQ + cache invalidation `plugin-sdk`; API `#id` shared component; đồng bộ Node; phát hành `@open-erp/cli`/`@open-erp/ui-sdk` | Tranche 1 QA và quyết định owner về registry/package | Done (QA) — publish Verdaccio PASS; gateway failover PASS; BUG-306 Resolved |
| Tranche 3 | Database-per-Tenant cho tenant lớn; shared MFE runtime + Open Shadow DOM; PDF Worker/WASM; Playwright dual-mode, K8s/OCI smoke, OpenTelemetry | Tranche 2 QA; hạ tầng CI/registry/OTel sẵn sàng | Done (QA) — TR 1.7; G2 JPA/provisioning/job context, G5 12/12, G7 8/8, G8 OTel web/Kafka tái sử dụng PASS; TASK-560 dashboard/staging backlog Sprint 20 |

## 5. Gate riêng biệt

| Gate | Trạng thái | Người quyết định | Nguồn/phiên bản/ngày |
| :--- | :--- | :--- | :--- |
| Scope approval | **Owner-directed implementation** | Chủ dự án (goal 2026-12-06) + Stop hook | `CONF-S19-001` 1.0; không phải chữ ký khách hàng |
| Design ready | **Implementation Baseline (Self-reviewed)** | Architect self-review + PM | SOL/ADR/DES 1.0 đã freeze; reviewer độc lập vẫn Pending |
| QA sign-off | **PASS** | QA | TR-S19-001 1.7: **32/32 AC Pass**; full suite **323/0/0/0**, BUILD SUCCESS (15m39s); gateway 7/7; build 11/11; OCI 4/4; strict ID 1.398/0; DOM 8+3 màn 0 trùng; OTel web `c8a40e…` 72 span/10 check + Kafka `6b1d9e…` 14/14; 0 mọi mức mở |
| PM đánh giá DoD | **ĐẠT + CLOSED** | PM | `REV-S19-001` **1.6 CLOSED 2026-12-15** (1.5 ĐẠT kỹ thuật 2026-12-07): 0 Critical/High/Medium/Low; TR 1.7; 32/32 AC; G1–G8 PASS; TASK-560 backlog có owner/đích |
| Customer acceptance | **GHI NHẬN cho đóng Sprint** | Chủ dự án | Yêu cầu trực tiếp phiên chính 2026-12-15 (*"hoàn thành sprint 19 đi nhé và tạo PR đóng sprint đi"*, chuyển tiếp qua điều phối); PM ghi nhận, không tự ký thay khách hàng; `REV-S19-001` 1.6 §4/§6 |
| Closure | **CLOSED 2026-12-15** | PM | `REV-S19-001` 1.6 §6; baseline HEAD `87fb8bf1`, branch `docs/sprint-19-closure`, PR stacked; code đã trong `origin/develop` (`8281238e`) |

## 6. Confirmation Checklist

| Hạng mục | Mô tả kiểm tra | Trạng thái | Ghi chú |
| :--- | :--- | :--- | :--- |
| `RAW-S19-001` | Ghi đủ 8 nhóm vấn đề/giải pháp nguyên văn, tách yêu cầu khỏi phương hướng kỹ thuật | Completed | BA tạo; PM đối soát nguồn |
| `ANL-S19-001` | Problem statement, scope, user stories, AC nháp, risk, tranche | Completed | Phải truy vết đủ 8 nhóm |
| `BENCH-S19-001` | Có nguồn tham khảo cho RLS, PgBouncer, Outbox, Module Federation, Shadow DOM, Playwright, OTel | Completed | Không bịa nguồn |
| `CONF-S19-001` | Scope/AC và câu hỏi owner được trả lời, có nguồn/ngày/phiên bản | Owner-directed decision applied | Không tự ký thay Chủ dự án |
| `SOL/ADR` Tranche 1 | RLS, datasource, ErrorCode, List State có quyết định và trade-off | Implementation Baseline (Self-reviewed) | Reviewer độc lập Pending |
| `DES` Tranche 1 | DB/API/UI đủ contract, migration/rollback, tenant/security | Implementation Baseline (Self-reviewed) | Reviewer độc lập Pending |
| Item files | Mỗi FEAT/TASK/REFACTOR có file riêng, dependency, severity, tranche | Reviewed | PM cấp ID, không tái sử dụng; G2/G3/G4/G6/G7 chuyển QA Done |
| QA | Một TR canonical `TR-S19-001`, ảnh nhúng, test theo luồng | PASS | TR 1.7; 32/32 AC Pass; full suite 323/0/0/0; build 11/11; 50 ảnh nhúng; 0 High |

## 7. Danh mục ID và reservation

### 7.1. Tài liệu Sprint 19

| ID | File/reservation | Owner | Tình trạng |
| :--- | :--- | :--- | :--- |
| READ-S19-001 | `00_READING_GUIDE.md` | PM | Used |
| RAW-S19-001 | `01_raw_notes/01_RAW-S19-001_platform_hardening_requirements.md` | BA | Reserved |
| ANL-S19-001 | `02_analysis/01_ANL-S19-001_platform_hardening_analysis.md` | BA | Reserved |
| BENCH-S19-001 | `03_benchmarks/01_BENCH-S19-001_platform_hardening_benchmarks.md` | BA | Reserved |
| CONF-S19-001 | `04_confirmation/01_CONF-S19-001_sprint_19_scope_and_ac.md` | BA + Chủ dự án | Reserved |
| SOL-S19-001 | `05_solutions/01_SOL-S19-001_platform_hardening_solution.md` | Architect | Reserved |
| SOL-S19-002 | `05_solutions/02_SOL-S19-002_tranche_2_3_roadmap.md` | Architect | Reserved |
| ADR-S19-001 | `05_solutions/03_ADR-S19-001_rls_session_tenant_guc.md` | Architect | Reserved |
| ADR-S19-002 | `05_solutions/04_ADR-S19-002_read_write_datasource_pgbouncer.md` | Architect | Reserved |
| ADR-S19-003 | `05_solutions/05_ADR-S19-003_error_code_enum.md` | Architect | Reserved |
| ADR-S19-004 | `05_solutions/06_ADR-S19-004_shared_list_state_route_change.md` | Architect | Reserved |
| ADR-S19-005 | `05_solutions/07_ADR-S19-005_database_per_tenant_jpa_routing.md` | Architect/Developer G2 | Reserved cho TR 1.3 |
| DES-ARCH-S19-001 | `06_designs/architecture/01_DES-ARCH-S19-001_tranche_1_runtime_and_dataflow.md` | Architect | Reserved |
| DES-DB-S19-001 | `06_designs/db/01_DES-DB-S19-001_rls_tenant_base_entity.md` | Architect | Reserved |
| DES-API-S19-001 | `06_designs/api/01_DES-API-S19-001_error_code_enum_contract.md` | Architect | Reserved |
| DES-UI-S19-001 | `06_designs/ui/01_DES-UI-S19-001_shared_list_state_route_change.md` | Architect | Reserved |
| TP-S19-001 | `08_testing/` | QA | Reserved |
| TR-S19-001 | `08_testing/` — một TR canonical duy nhất | QA | Reserved |
| REV-S19-001 | `09_review/` | PM | Reserved |
| BUG-301…310 | Dải bug mới của Sprint 19, cấp tăng dần khi QA phát hiện | QA/PM | Used — BUG-301…BUG-310 (2 High: 301/302; 8 Medium: 303…310; tất cả Resolved; xem `07_items/`) |

### 7.2. Item toàn chương trình

| ID | Slug | Tranche | Severity dự kiến | Depends on | Trạng thái |
| :--- | :--- | :--- | :--- | :--- | :--- |
| FEAT-54 | `tenant_isolation_rls` | 1 | Critical | CONF | Done (QA) |
| TASK-554 | `tenant_base_entity_and_backfill` | 1 | Critical | FEAT-54 | Done (QA) |
| TASK-555 | `rls_policies_and_session_guc` | 1 | Critical | TASK-554 | Done (QA) |
| TASK-556 | `rls_postgresql_cross_tenant_tests` | 1 | High | TASK-555 | Done (QA) |
| FEAT-55 | `read_write_datasource_pgbouncer` | 1 | High | CONF | Done (QA) |
| TASK-557 | `quarkus_read_write_datasource` | 1 | High | FEAT-55 | Done (QA) |
| TASK-558 | `pgbouncer_deployment_and_pooling` | 1 | High | TASK-557 | Done (QA) |
| FEAT-56 | `database_per_tenant_large` | 3 | Medium | Tranche 2 QA | Done (QA) — JPA/DBT + 5 job context 14/14; ops dashboard backlog |
| TASK-559 | `tenant_db_tiering_routing_provisioning` | 3 | Medium | FEAT-56 | Done (QA) — JPA routing/provisioning/fail-closed + job context |
| TASK-560 | `dedicated_db_ops_backup_health` | 3 | Medium | TASK-559 | Done (QA) — backup/restore/health local; dashboard/staging backlog |
| FEAT-57 | `plugin_data_gateway_service` | 2 | High | Tranche 1 QA | Done (QA) — proto compat 2/2 + gRPC 5/5, module 7/7 |
| TASK-561 | `extract_stateless_data_gateway` | 2 | High | FEAT-57 | Done (QA) |
| TASK-562 | `gateway_deploy_scale_contract` | 2 | High | TASK-561 | Done (QA) — 2 replica/PDB/kill-pod failover PASS; HPA/NetworkPolicy backlog |
| FEAT-58 | `outbox_kafka_cache_invalidation` | 2 | High | Tranche 1 QA | Done (QA) |
| TASK-563 | `transactional_outbox_schema_publisher` | 2 | High | FEAT-58 | Done (QA) |
| TASK-564 | `kafka_relay_retry_dlq_idempotency` | 2 | High | TASK-563 | Done (QA) |
| TASK-565 | `plugin_sdk_cache_invalidation_events` | 2 | High | FEAT-58 | Done (QA) |
| FEAT-59 | `shared_mfe_runtime_shadow_dom` | 3 | Medium | Tranche 2 QA | Done (QA) — runtime 12/12, route/data rollback |
| TASK-566 | `versioned_shared_singleton_runtime` | 3 | Medium | FEAT-59 | Done (QA) |
| TASK-567 | `open_shadow_dom_css_variables` | 3 | Medium | TASK-566 | Done (QA) |
| FEAT-60 | `shared_list_state_route_change` | 1 | High | CONF | Done (QA) — BUG-309 Resolved |
| REFACTOR-2 | `shared_list_state_consolidation` | 1 | High | FEAT-60 | Done (QA) — BUG-309 Resolved |
| TASK-568 | `route_change_payload_v2` | 1 | High | FEAT-60 | Done (QA) |
| FEAT-61 | `error_code_enum` | 1 | High | CONF | Done (QA) |
| REFACTOR-1 | `error_code_string_to_enum` | 1 | High | FEAT-61 | Done (QA) |
| FEAT-62 | `internal_standards_and_sdk_release` | 2 | Medium | Tranche 1 QA | Done (QA) — BUG-306 Resolved |
| REFACTOR-3 | `shared_component_stable_id_api` | 2 | Medium | FEAT-62; TASK-552 | Done (QA) — strict 1.398/0, DOM 0 trùng |
| TASK-569 | `node_version_alignment` | 2 | Medium | FEAT-62 | Done (QA) |
| TASK-570 | `publish_cli_and_ui_sdk` | 2 | Medium | FEAT-62; TASK-569 | Done (QA) |
| FEAT-63 | `office_pdf_worker_wasm` | 3 | Medium | Tranche 2 QA | Done (QA) — office 679/0; PDF E2E 8/8 desktop/mobile |
| TASK-571 | `pdf_decrypt_render_worker` | 3 | Medium | FEAT-63; TASK-477 | Done (QA) |
| TASK-572 | `pdf_wasm_server_fallback_and_size` | 3 | Medium | TASK-571 | Done (QA) — browser password E2E PASS |
| FEAT-64 | `e2e_ci_observability` | 3 | High | Tranche 2 QA | Done (QA) — OTel web `c8a40e…` 72 span/10 check + Kafka `6b1d9e…` 14/14 |
| TASK-573 | `playwright_dual_mode_e2e` | 3 | High | FEAT-64 | Done (QA) |
| TASK-574 | `k8s_oci_registry_smoke` | 3 | High | FEAT-64 | Done (QA) |
| TASK-575 | `opentelemetry_tracing` | 3 | High | FEAT-64 | Done (QA) — web full-chain `c8a40e…` + Kafka tenant `6b1d9e…` |

Không tái sử dụng ID đã dùng toàn repo: trước Sprint 19, mức cao nhất là `FEAT-53`, `TASK-553`, `BUG-300`; `REFACTOR` chưa từng dùng nên bắt đầu `REFACTOR-1`.

### 7.3. Bản đồ 8 nhóm yêu cầu → item

| Nhóm | Chủ đề | FEAT | Task/Refactor |
| :--- | :--- | :--- | :--- |
| G1 | RLS + `TenantBaseEntity` + tenant GUC | [FEAT-54](./07_items/FEAT-54_tenant_isolation_rls.md) | `TASK-554`…`TASK-556` |
| G2 | Read/Write datasource + PgBouncer + Database-per-Tenant | [FEAT-55](./07_items/FEAT-55_read_write_datasource_pgbouncer.md), [FEAT-56](./07_items/FEAT-56_database_per_tenant_large.md) | `TASK-557`…`TASK-560` |
| G3 | Plugin Data Gateway độc lập | [FEAT-57](./07_items/FEAT-57_plugin_data_gateway_service.md) | `TASK-561`, `TASK-562` |
| G4 | Outbox + Kafka retry/DLQ + cache invalidation | [FEAT-58](./07_items/FEAT-58_outbox_kafka_cache_invalidation.md) | `TASK-563`…`TASK-565` |
| G5 | Shared MFE runtime + Open Shadow DOM | [FEAT-59](./07_items/FEAT-59_shared_mfe_runtime_shadow_dom.md) | `TASK-566`, `TASK-567` |
| G6 | List State/route-change, ErrorCode, #id, Node, SDK | [FEAT-60](./07_items/FEAT-60_shared_list_state_route_change.md), [FEAT-61](./07_items/FEAT-61_error_code_enum.md), [FEAT-62](./07_items/FEAT-62_internal_standards_and_sdk_release.md) | `REFACTOR-1`…`REFACTOR-3`, `TASK-568`…`TASK-570` |
| G7 | PDF Worker/WASM, giới hạn tệp, font | [FEAT-63](./07_items/FEAT-63_office_pdf_worker_wasm.md) | `TASK-571`, `TASK-572` |
| G8 | Playwright E2E, K8s/OCI smoke, OTel | [FEAT-64](./07_items/FEAT-64_e2e_ci_observability.md) | `TASK-573`…`TASK-575` |

## 8. Phụ thuộc và phạm vi không làm

- Không mở code Tranche 1 khi `CONF-S19-001` chưa được Chủ dự án ký và `DES` chưa được review.
- Không thay đổi scope/AC của Sprint 17/18; nếu thiết kế hai sprint này dùng contract mới thì Architect cập nhật sau khi gate Sprint 19 mở.
- Không gộp `TASK-552` (stable ID shared UI, Sprint 16 backlog) vào `REFACTOR-3` bằng cách tái sử dụng ID; `REFACTOR-3` kế thừa và hoàn thiện, giữ link tới `TASK-552`.
- Không dùng H2/mock DB; mọi kiểm chứng backend phải trên PostgreSQL/Redis thật.
- Không tạo TR thứ hai; `TR-S19-001` là canonical duy nhất.

## 9. Việc tiếp theo

**Sprint 19 đã CLOSED ngày 2026-12-15** (QA `TR-S19-001` 1.7 PASS; PM `REV-S19-001` 1.6; nghiệm thu người dùng ghi nhận từ yêu cầu trực tiếp *"hoàn thành sprint 19 đi nhé và tạo PR đóng sprint đi"*). Không còn việc mở trong scope Sprint 19. Việc còn lại duy nhất:

1. `TASK-560` dashboard/staging restore production — backlog carry-over có owner (`sdlc-developer`) và đích sprint hardening tương lai, đã ghi tại `REV-S20-001`; không phải lỗi sản phẩm mở, không chặn closure.

## 10. Lịch sử

| Phiên bản | Ngày | Thay đổi | Người review/phê duyệt và nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | Khởi tạo reading guide, gate, danh mục ID và tranche | PM, từ goal Chủ dự án ngày 2026-12-06; chưa review độc lập |
| 0.2 | 2026-12-06 | Hoàn tất 00–07: BA tạo RAW/ANL/BENCH/CONF; Architect tạo SOL/ADR/DES Tranche 1 + roadmap; PM tạo 36 item; gate vẫn Pending | PM tổng hợp; BA/Architect bàn giao; chưa review độc lập/khách hàng |
| 1.0 | 2026-12-06 | Chuyển sang Owner-directed implementation; mở code 8 nhóm; CONF 1.0 ghi quyết định mặc định Q1–Q14 | Chủ dự án goal 2026-12-06 + Stop hook yêu cầu thực thi; không phải chữ ký khách hàng |
| 1.1 | 2026-12-07 | Retest QA 1.1: full suite 299/299 PASS; BUG-302/303/304/305 Resolved; còn BUG-301 High + 306/307/308 Medium; K8s/OTel Blocked | QA `TR-S19-001` 1.1; PM đối soát |
| 1.2 | 2026-12-07 | Thực thi close-out: BUG-301 RLS outbox, PDFBox decrypt, Verdaccio publish, G5 runtime, G8 real-app E2E, K8s kind smoke, OTel trace | Developer/DevOps/QA/PM; evidence trong `08_testing/evidence/` |
| 1.3 | 2026-12-07 | Close-out: full suite 308/308 PASS; 0 Critical/High; QA TR 1.2 PASS có ngoại lệ; PM `REV-S19-001` 1.1 ĐẠT kỹ thuật; Medium 306/307/309 backlog; customer acceptance Pending | QA `TR-S19-001` 1.2; PM `REV-S19-001` 1.1 |
| 1.4 | 2026-12-07 | TR 1.3: full suite 316/0/0/1 skip + OCI targeted 4/4; G2 JPA/DBT, G3 kill-pod failover, G4 Kafka, G6 BUG-309, G7 PDF E2E PASS; BUG-301 `V10.2.1` upgrade-path Resolved; BUG-307/309 Resolved; OTel plugin/Kafka Partial; QA PASS có ngoại lệ; PM `REV-S19-001` 1.2 ĐẠT kỹ thuật có ngoại lệ | QA `TR-S19-001` 1.3; PM đối soát; customer acceptance Pending |
| 1.5 | 2026-12-07 | TR 1.4: full suite **323/0/0/0** (OCI 4/4, không skip); G2 5 job tenant context 14/14; OTel fallback **7 span** `c1b2…` plugin→gateway→PostgreSQL/Redis + QA rerun `e1b2…`; Kafka producer/Web-Core full causal Partial; QA PASS có ngoại lệ; PM `REV-S19-001` 1.3 ĐẠT kỹ thuật có ngoại lệ | QA `TR-S19-001` 1.4; PM đối soát; customer acceptance Pending |
| 1.6 | 2026-12-07 | TR 1.5/1.6: BUG-306 codemod 1.220→0, strict 1.398/0, build 11/11, DOM 8+3 màn 0 trùng; OTel web `c8a40e…` 72 span/10 check + QA rerun `12c8d4…` 98 span + Kafka tenant `6b1d9e…` 14/14; full suite 1.5 đỏ 323/1 do test-config → `BUG-310` fix một dòng, targeted 8/8, full suite 1.6 **323/0/0/0**; QA PASS, PM `REV-S19-001` 1.4 ĐẠT kỹ thuật, 0 mọi mức mở; customer acceptance Pending | QA `TR-S19-001` 1.6; PM `REV-S19-001` 1.4; `TASK-560` backlog Sprint 20 |
| 1.7 | 2026-12-07 | Đóng 5 AC Partial: AC-S19-12 gateway compat **2/2 + 5/5**, module **7/7** (test-isolation fix); AC-S19-19 rollback route/data **12/12**; AC-S19-21 route-change v2/v1 app thật **2/2**; AC-S19-24 Node/npm ci/CI **Pass**; AC-S19-28 PDF **679/0 + 8/8**, 10 ảnh; full suite **323/0/0/0** (15m39s), build **11/11**, strict ID **1.398/0**, DOM **8+3** 0 trùng; **32/32 AC Pass**, 0 bug mở; QA `TR-S19-001` 1.7 PASS, PM `REV-S19-001` 1.5 ĐẠT kỹ thuật; customer acceptance Pending | QA `TR-S19-001` 1.7; PM `REV-S19-001` 1.5; `TASK-560` backlog Sprint 20 |
| 1.8 | 2026-12-15 | **FINAL CLOSURE — Sprint 19 CLOSED 2026-12-15**: đối soát lại toàn pack (1 TR canonical 1.7 PASS; 0 Critical/High/Medium/Low mở; BUG-301…310 Resolved; TASK-560 backlog có owner/đích tại `REV-S20-001`); xác minh code Sprint 19 đã commit `8281238e` trong `origin/develop` — closure docs-only; ghi nhận nghiệm thu người dùng từ yêu cầu trực tiếp phiên chính 2026-12-15 (*"hoàn thành sprint 19 đi nhé và tạo PR đóng sprint đi"*), PM không tự ký thay khách hàng; `REV-S19-001` 1.6 §6 closure; cập nhật §3/§5/§9, docs README, Developer Reading Guide, task board, work log, changelog; commit/push/PR theo chỉ thị người dùng (branch `docs/sprint-19-closure`, PR stacked lên `feat/sprint-21-plugin-direct-db`) | Yêu cầu người dùng 2026-12-15; `TR-S19-001` 1.7; `REV-S19-001` 1.6; `check-docs` |
