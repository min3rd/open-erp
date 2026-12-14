# Work Order Chặng 08 — QA retest 1.6 (BUG-329 fix, Sprint 21)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | HANDOFF-S21-040 / Handoff (Work Order QA) / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Trạng thái / phiên bản / cập nhật | **Ready — giao `sdlc-qa`** / 1.0 / 2026-12-14 |
| Người giao / người nhận | `sdlc-pm` / `sdlc-qa` |
| Baseline | `feat/sprint-21-plugin-direct-db` + working tree sau W9 `HANDOFF-S21-039`: V1.0.1 revert checksum `28ef…`, `V1.0.2` giữ nguyên, Core migration `V11.0.5` grant cột `tenants.id`, `TenantDatasourceService.grantTenantLookup`, `PluginMigrationExecutor` set GUC/continue; QA kỳ vọng dựa trên `TR-S21-001` 1.5 |
| Input | `TR-S21-001` 1.5; `BUG-329` 0.2 Fixed — In Review; `BUG-328` Fixed — In Review; `HANDOFF-S21-039`; log `S21-039_00_w9_upgrade_immutability.log` |
| Write scope | `08_testing/02_TR-S21-001_*.md` (cập nhật **1.6**, giữ 1.0–1.5), `08_testing/evidence/**` (`S21-040_*`), bug file mới nếu có lỗi thật; không sửa code/CONF/DES/READ/REV/items; không commit/push |

## 1. Mục tiêu

Retest độc lập đúng các điểm FAIL của 1.5 và chốt sign-off nếu đạt:
1. **BUG-329/AC-S21-06:** chạy lại đúng kịch bản upgrade đã fail ở 1.5 (`S21-035_07_upgrade_checksum.log`): clone DB tenant cũ có `plugin_schema_history` `1.0.1 = 28ef…`, boot Core build hiện hành; phải không còn `PLUGIN_MIGRATION_CHECKSUM_MISMATCH`, schema bootstrap chạy, `V1.0.2` được áp, 16 policy `plg_doctpl_*` dùng `public.op_plugin_tenant()`.
2. **BUG-328/AC-S21-13:** trên tenant upgrade đó, chứng minh DIRECT parity: role binding ACTIVE không set GUC đọc đúng 6 row/3 ACTIVE; role không binding 0 row; không lộ tenant khác; nếu chạy được HTTP endpoint DIRECT/GATEWAY thì ghi thêm.
3. **Robustness:** fresh install document-template qua Core executor với GUC tenant **không set** phải PASS (không hồi quy); quyền chỉ `SELECT (id)` trên `public.tenants` cho owner/provisioner, không bảng/cột khác.
4. **Regression tối thiểu:** `mvn -f plugins/pom.xml -B -ntp -pl document-template test` (16/16) + Core targeted 84/84 (hoặc tối thiểu `PluginMigrationExecutorTest`, `DocumentTemplateUpgradeImmutableMigrationPgTest`, `PluginDataGatewayTest`, `PluginDataProtocolRetiredSwitchTest`, `OnpremInProcessRegressionTest`, `PluginRuntimeGatewayLegacyEntityWriteTest`); chạy lại T21 3-container (`run_t21_3container_e2e.ps1`) phải `T21_3CONTAINER_E2E_RESULT=PASS`.
5. **Bảo mật/log:** secret/PII scan `S21-040_*` + log mới = 0; không in token/password.
6. **UI/browser:** 1.5 đã có 11 ảnh desktop/mobile 0 console.error; nếu không thay đổi UI, được phép tái sử dụng ảnh 1.5 trong TR 1.6 với ghi chú "giữ nguyên bằng chứng 1.5, UI không đổi"; nếu chạy lại thì cập nhật ảnh mới.

## 2. Điều kiện sign-off

- TR 1.6 cùng file, lịch sử 1.0–1.5 giữ nguyên, ghi baseline/môi trường/lệnh/kết quả/log/ảnh.
- Chỉ PASS khi: 0 Critical/High bug mở; 0 AC Blocked/Fail; T21-01…15 Pass; BUG-328/329 Resolved; browser/secret đạt.
- Nếu còn Fail/Blocked: verdict FAIL, nêu chính xác kịch bản/log/owner.

## 3. Môi trường

- PostgreSQL 16.16/Redis/Kafka/MinIO/Vault thật đang chạy; DB clone disposable cho upgrade, DB disposable cho T21; dọn sau.
- Core build hiện hành `src/backend/target/quarkus-app` (W9 đã rebuild); plugin `document-template` build hiện hành.
- Không chạy build song song trên cùng target; dừng dev server thừa trước T21 (1.5 ghi OBS-08 cold-start).
