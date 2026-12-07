# FEAT-56: Database-per-Tenant cho khách thuê lớn

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `FEAT-56` |
| **Sprint** | Sprint 19 — `sprint_19_platform_hardening` |
| **Loại** | Feature / Multi-tenant scale-out |
| **Mức độ** | `Medium` |
| **Trạng thái** | `Done (QA)` — TR-S19-001 1.3 G2 PASS; JPA/EntityManager DBT routing, provisioning, fail-closed, health/backup local; 5 job nền đã bọc context + test 14/14; dashboard/restore staging backlog Sprint 20 (2026-12-07) |
| **Tranche** | 3 |
| **Owner** | Developer Agent (backend/infra) khi mở khóa |
| **Reviewer** | Architect; QA/QC; PM |
| **Nguồn** | Goal Chủ dự án 2026-12-06, nhóm G2; [RAW-S19-001](../01_raw_notes/01_RAW-S19-001_platform_hardening_requirements.md); [ANL-S19-001](../02_analysis/01_ANL-S19-001_platform_hardening_analysis.md); [CONF-S19-001](../04_confirmation/01_CONF-S19-001_sprint_19_scope_and_ac.md); [SOL-S19-002](../05_solutions/02_SOL-S19-002_tranche_2_3_roadmap.md) |
| **AC liên quan** | `AC-S19-08` |
| **Depends on** | Tranche 2 QA Pass; `FEAT-55`; quyết định ngưỡng tenant lớn tại `CONF-S19-001` |
| **Blocks** | `TASK-559`, `TASK-560` |

## 1. Mục tiêu

Bổ sung mô hình Database-per-Tenant cho một số khách thuê lớn, giảm phình schema/role trên cụm dùng chung và cô lập tài nguyên theo hợp đồng.

## 2. Phạm vi

- Tiêu chí phân hạng tenant (quy mô dữ liệu, tải, SLA, hợp đồng) và registry định tuyến.
- Provisioning database/role riêng, migration, backup/restore, health/observability.
- Chuyển tenant từ shared DB sang dedicated DB có kiểm soát, rollback được.
- Admin/platform vẫn có đường vận hành có audit.

## 3. Không thuộc phạm vi

- Tự động chuyển toàn bộ tenant trong Sprint 19.
- Thay đổi mô hình plugin zero-DB (thuộc `FEAT-57`).

## 4. Task con

| Task | Nội dung | Trạng thái |
| :--- | :--- | :--- |
| [TASK-559](./TASK-559_tenant_db_tiering_routing_provisioning.md) | Tiering, routing registry, provisioning | Done (QA) |
| [TASK-560](./TASK-560_dedicated_db_ops_backup_health.md) | Vận hành DB riêng, backup/restore, health | Done (QA) — dashboard/staging backlog |

## 5. Tiêu chí hoàn thành

- [ ] Có tiêu chí và quy trình chọn tenant lớn được Chủ dự án duyệt.
- [ ] Tenant được định tuyến đúng DB, không lẫn dữ liệu; RLS vẫn bật nếu dùng chung cluster.
- [ ] Migration/rollback và backup/restore được diễn tập trên dữ liệu thật.
- [ ] Health/metrics hiển thị DB riêng; có runbook vận hành.

## 6. Rủi ro

- Chi phí hạ tầng và độ phức tạp vận hành tăng.
- Migration dữ liệu lớn có downtime; cần cửa sổ bảo trì và rollback.
- Không được phá vỡ tenant isolation hoặc Entity Registry.

## 7. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | PM tạo FEAT roadmap từ goal Chủ dự án | PM |
| 0.2 | 2026-12-07 | Owner-directed implementation + QA TR-S19-001 1.3: G2 PASS — `TenantJpaRoutingTest` 5/5, `TenantDatabaseProvisioningTest` 1/1, dedicated pool/Flyway/health/backup local; `Done (QA)` với backlog dashboard/restore staging và bọc context 5 job trước production | QA/QC; `s19-tr13-g2-*.log`, `s19-tr13-full-suite-clean-20261207.log` |
| 0.3 | 2026-12-07 | Production-readiness: 5 job nền bọc `TenantJpaContext.withPlatformContext`/`withTenant`; `WorkflowSlaScanJob` forward từng tenant; `BackgroundJobTenantContextTest` 7/7 + job tests 7/7, tổng 14/14 PASS; `%dedicated-jpa` vẫn opt-in | Developer handoff; `s19-tr14-g2-jobs-20261207.log`; QA TR 1.4 pending |
