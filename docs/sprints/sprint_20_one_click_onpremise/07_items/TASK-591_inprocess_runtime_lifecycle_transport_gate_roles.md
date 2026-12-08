# TASK-591 — In-process runtime: lifecycle, gate, transport, tenant role, seeder (D-01…D-05, D-07)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-591 / Task / Sprint 20 |
| Severity / trạng thái | Critical / **In Progress — QA Fail 1.1** (QA retest TR-S20-001 1.1) |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-architect` + QA |
| Cập nhật / input version | 2026-12-07 / `ADR-S20-002` 1.0/1.1 §2.12 D-01…D-05, D-07; `DES-ARCH-S20-002` 1.0/1.1 |
| depends_on / blocks / parent | `TASK-590` / QA E2E / [FEAT-68](./FEAT-68_inprocess_plugin_runtime_onprem.md) |
| Write scope / baseline | `src/backend/**` Core runtime/gate/strategy/seeder; `plugins/*/src/main/java/**` bootstrap path; `plugins/*/src/main/resources/**` config namespaced; `deployments/onprem/**`; baseline `develop` `8281238e` + working tree |

## 1. Mục tiêu và scope

Triển khai runtime in-process production theo D-01…D-05, D-07: canonical bootstrap path + alias container; gate `@PreMatching` xác thực một điểm và `TenantGucFilter` return sớm; `InProcessPluginRuntimeStrategy` (không deploy container); `PluginDataExecutor` với `SET LOCAL ROLE` schema tenant + backfill; `OnpremPluginCatalogSeeder` + version pin; fanout token `Optional` fail-closed. Không dùng `runtime=noop`/grant tạm/seed tay.

## 2. Các thao tác

- [ ] D-01: `POST /internal/plugins/{pluginKey}/tenant/bootstrap` canonical; alias legacy chỉ container; Core kiểm service token/tenant/ledger.
- [ ] D-03: gate verify Core JWT/service token, `tenant_plugins ACTIVE`, set property bất biến, rewrite; filter Core return sớm; proxy chặn internal.
- [ ] D-04: role `tenant_<id8>_<plugin>_app` NOLOGIN + grant/backfill; executor connection riêng, search_path/GUC/`SET LOCAL ROLE`, reset.
- [ ] D-05: seeder upsert `plugin_catalog`/`plugin_versions` từ `plugin.json` + checksum trước provisioning.
- [ ] D-07: fanout token `Optional`, thiếu key = publish off + internal deny; installer sinh token ≥32.
- [ ] Install/rerun idempotent; failure isolation ledger/health.

## 3. Tiêu chí và kiểm chứng

- [ ] AC-S20-06/12: 9 plugin in-process; catalog/org/employee/form/workflow E2E; cross-tenant 0 dòng; `SAAS` container không hồi quy.
- [ ] Test backend PostgreSQL/Redis thật; token sai 401, tenant sai/plugin tắt 403, cross-plugin write 403.
- [ ] Không auto-baseline; migration guard ordering Pass.
- [ ] Reviewer xác nhận; QA browser/console riêng.

| Kiểm tra / baseline / môi trường | Kết quả | Evidence |
| :--- | :--- | :--- |
| In-process install/rerun | **PASS**: fresh tenant `c35157ea…` → 5 locked default plugin ACTIVE (`catalog 1.0.10`, `org-structure 1.1.3`, `employee 1.2.2`, `form 1.0.8`, `workflow 1.0.13`), `deploy_ref.runtime=inprocess`, migration 10 file áp dụng; restart không tạo bản ghi trùng (`plugin_catalog=13`, `plugin_versions=11`) | `logs/sprint20-onprem/lifecycle-evidence.txt`, `backend-lifecycle.log`, `backend-restart.log` |
| D-01 canonical bootstrap + alias | **PASS**: `POST /api/v1/plugins/runtime/catalog/internal/tenant/bootstrap` + service token → 200 `SYSTEM_CATALOG_SYNC_SUCCESS`; legacy `/internal/tenant/bootstrap` → 405 (không phơi); service token sai plugin → 401 | `logs/sprint20-onprem/bootstrap-evidence.txt` |
| D-03 gate single auth | **PASS**: no token 401; valid plugin token 200; wrong plugin 401; tenant không entitlement 403 `PLUGIN_DISABLED_FOR_TENANT`; plugin tắt 403; thiếu permission 403 `IAM_PERMISSION_DENIED_FUNCTIONAL`; asset anonymous 200 796.599 byte | `logs/sprint20-onprem/gate-evidence.txt` |
| D-04 role/schema | **PASS**: 9 role `tenant_815326cf_*_app` NOLOGIN, member `openerp`; `openerp_app` không có USAGE trên schema tenant; catalog query 200 sau `SET LOCAL ROLE` | `logs/sprint20-onprem/role-evidence.txt` |
| D-05 seeder/checksum | **PASS**: `PLUGIN_CATALOG_SEED_OK plugins=9`; checksum sai → startup fail `PLUGIN_MANIFEST_CHECKSUM_MISMATCH` exit 1 | `logs/sprint20-onprem/seeder-checksum-negative.log` |
| In-process inventory | **PASS**: `GET /api/v1/plugins/inprocess/inventory` HTTP 200; 9 item; `runtime=inprocess` | `logs/sprint20-onprem/inventory.json` |
| D-07 fanout Optional | **PASS (code)**: `Optional<String>` no default ở Core; thiếu key không chặn start (local chạy với token); internal auth fail-closed | `src/backend/.../InternalCallAuthService.java`, `PluginFanoutService.java`, `PluginLifecycleService.java` |
| Cross-tenant RLS plugin in-process | **PASS (probe)**: chèn `X_TENANT_ISOLATION_PROBE` vào schema tenant A; API tenant A thấy 2 lần, tenant system B thấy 0 | `logs/sprint20-onprem/gate-evidence.txt` |
| Cross-plugin WRITE deny | **Not Run** | Cần gRPC client/probe; logic `PluginDataExecutor` giữ nguyên; evidence cũ S2 `logs/sprint20-spike/s2-cross-plugin-write.json` |
| Readiness plugin health check | **Not Run / chưa implement** | `PluginInProcessHealthCheck` design §4.5 chưa tạo; `/q/health/ready` hiện 200 nhờ DB/Redis/gRPC |
| Full E2E catalog/org/employee/form/workflow | **Not Run** | QA browser/API E2E |
| SaaS plugin-container regression | **Not Run** | QA regression đủ 9 plugin (TASK-577…583) |

**Ghi chú triển khai (2026-12-07):**
- Core mới: `modules/plugin/runtime/PluginInProcessGateFilter`, `PluginInProcessLedgerFilter`, `PluginInProcessBlockingFilter`, `PluginInProcessAssetResource`, `PluginInProcessInventoryResource`, `PluginRoleBackfillJob`, `OnpremPluginCatalogSeeder`, `OnpremBundleRegistry`.
- SDK mới: `InProcessTenantContextFilter` (`@IfBuildProperty inprocess`); `TenantContextFilter` container-only.
- Dữ liệu plugin in-process vẫn qua Core `PluginDataExecutor` (loopback gRPC + service token); không dùng static/global state. `PluginDataExecutor` `SET LOCAL ROLE tenant_<id8>_<plugin>_app` quanh query, `RESET ROLE` trước idempotency bookkeeping.
- Lifecycle `inprocess` bỏ deploy container; `deployRef={"runtime":"inprocess","plugin_key":...,"version":...}`.
- Hạn chế: gate pre-matching không được Quarkus dispatch sang worker, nên ledger check tách sang filter `@Blocking`; plugin resource classes được thêm `@Blocking` (35 class).
- Chưa implement `PluginInProcessHealthCheck`/circuit breaker production; chưa chạy cross-plugin write và full E2E. Không tuyên bố Pass QA.

## 4. Bàn giao và lịch sử

Diff Core/plugin, test output, log lifecycle. Không commit.

| Phiên bản | Ngày | Thay đổi | Người cập nhật |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-07 | Tạo item từ FEAT-68/G4 và D-01…D-05, D-07 | PM |

## QA

- `TR-S20-001` **1.1** (2026-12-08): **FAIL** — QA sign-off withheld. BUG-321. Chi tiết tại `08_testing/02_TR-S20-001_sprint_20_qa.md`.
