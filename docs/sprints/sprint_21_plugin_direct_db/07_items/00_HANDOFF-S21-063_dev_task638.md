# HANDOFF-S21-063 — Developer bàn giao TASK-638 (đồng bộ guide theo scope mở lại)

| Trường | Giá trị |
| :--- | :--- |
| Item / trạng thái | TASK-638 / **In Review** (không Done/Fixed/Resolved thay QA/PM) |
| Ngày / owner | 2026-12-14 / `sdlc-developer` |
| Baseline | Working tree uncommitted `931df4fd` + docs/items PM/Architect; **không commit/push** |
| Đầu vào | TASK-638 0.1; [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) 1.4; [ADR-S21-004](../05_solutions/10_ADR-S21-004_rework_entity_repository_and_protocol.md) 1.4 (§3/§4/§6–8/§14.1.7); [REV-S21-003](../09_review/05_REV-S21-003_independent_design_recheck.md) 1.4 PASS (design-level); [DES-API](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) 1.7 §20.4; [DES-UI](../06_designs/ui/01_DES-UI-S21-001_plugin_db_admin_ui.md) 0.9.1; AGENTS #24 / agent_architect §2.7 / agent_developer §35 (PM-owned, chỉ đọc) |
| Write scope | Chỉ `docs/06_user_guides/**`, `docs/07_deployment_guides/**`, `docs/08_developer_guides/**` (file liên quan plugin DB), `src/frontend/shared/enums/**`, `vi.json`/`en.json`; cộng file handoff này theo chỉ thị giao việc |

## 1. Tóm tắt thay đổi

Đồng bộ 4 guide + 1 user guide từ mô hình CONF 1.3 (SQL/string, REST proxy/S-30) sang **scope mở lại 2026-12-14**:

- Data access: `@Entity`/`@Table`/`@Column` + `PanacheRepositoryBase<Entity,ID>` + `@RegisterEntity`, artifact `plugin-persistence-spi` (`plugins/persistence-spi/`), PU `pu-<plugin>` + `TenantSchemaResolver` theo `(tenant, plugin)` → `SET LOCAL search_path = tenant_<id8>_<plugin>` do Core trong JTA; manifest 2.2 (0 `queries`/`table`/`columns`); fixed bound-statement catalog là execution seam nội bộ (ADR 1.4 §14.1.7), không nối input, không nói quá đà "mọi query compile-time checked".
- Cross-plugin data: **ZERO REST** — gRPC canonical `plugins/sdk/src/main/proto/cross_plugin_v1.proto` (typed, mTLS, tenant từ token) hoặc Kafka/outbox `openerp.events`; HTTP chỉ allowlist control-plane A1–A9; endpoint REST data/S-30 liệt kè là đã xóa; rollback `GATEWAY` gRPC qua `openerp.plugin.db.direct-enabled=false`.
- Primary/replica: ghi primary, đọc replica có điều kiện + RYW L1/L2, fail-closed 6 mã `PluginDbReadFailureCode`, audit `DB_READ_ROUTE_DECISION`; ngưỡng 2s/5s/probe 1s ghi rõ **đề xuất chờ O-R21-05**.
- Scale-out: ghi **KHÔNG proven** — interleave PASS, load 1→N **Not Run** (replica Created/5433 đóng), 2 cache process-local + `TenantJpaContext` ThreadLocal + 6 registry/cache là blocker kèm owner; không tuyên bố scale được.
- UI: N/A có lý do theo DES-UI 0.9.1 trong cả 4 guide + user guide mới; AC-S21-16/17/18/19/20 N/A cho UI, evidence là grep/build/log/load test trong TR canonical.

## 2. File đã sửa (đường dẫn tuyệt đối)

- `D:\Projects\open-erp\docs\08_developer_guides\plugin_db_direct_access_guide.md` (viết lại bản 1.2)
- `D:\Projects\open-erp\docs\07_deployment_guides\plugin_db_direct_access_deployment_guide.md` (bản 1.2)
- `D:\Projects\open-erp\docs\07_deployment_guides\plugin_manager_infrastructure_guide.md`
- `D:\Projects\open-erp\docs\08_developer_guides\create_new_plugin_guide.md`
- `D:\Projects\open-erp\docs\06_user_guides\sprint_21_plugin_db_direct_access_user_guide.md` (mới, N/A có lý do)
- `D:\Projects\open-erp\src\frontend\shared\enums\plugin-db-read-failure-code.enum.ts` (mới, 6 mã + i18n/kind map)
- `D:\Projects\open-erp\src\frontend\shared\enums\index.ts` (export enum mới)
- `D:\Projects\open-erp\src\frontend\web\public\i18n\en.json`, `vi.json`
- `D:\Projects\open-erp\src\frontend\mobile\public\i18n\en.json`, `vi.json` (6 key `plugin.db.read.*` mỗi file)
- `D:\Projects\open-erp\docs\sprints\sprint_21_plugin_direct_db\07_items\00_HANDOFF-S21-063_dev_task638.md` (file này)

## 3. Kiểm chứng (lệnh thật, kết quả thật)

| Kiểm chứng | Lệnh | Kết quả |
| :--- | :--- | :--- |
| Docs | `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs <5 guide>` | **PASS** — `markdownFiles:5, checkedLinks:86, checkedItems:680, checkedDocumentIds:3, errors:[]`, exit 0 |
| Enum Java↔TS | script đọc `PluginDbReadFailureCode.java` + file TS, so sánh danh sách mã | **PASS** — 6/6 khớp, cùng thứ tự: `...REPLICA_LAG`, `...REPLICA_UNAVAILABLE`, `...REPLICA_LAG_UNKNOWN`, `...FALLBACK_PRIMARY`, `...HARD_ERROR`, `PLUGIN_DB_ROUTE_FAILED` |
| i18n | `JSON.parse` 4 file `vi.json`/`en.json` (web + mobile), kiểm 6 key từ Java | **PASS** — 6/6 present ở cả 4 file, missing = 0 |
| Config/key examples | `grep -rlF` 13 key trong `application.properties` backend + 9 plugin | **PASS** — 13/13 hiện hữu; key `openerp.plugin.db.replica.fail-mode` được ghi rõ là **đề xuất, chưa có trong code**, không trình bày là cấu hình thật |

Chạy trong working tree hiện tại, node v24.15.0. **Không** chạy build Angular/backend, không chạy runtime/QA, không tạo `.spec.ts` — ngoài phạm vi item và theo luật cấm unit test frontend. Không có `console.error` mới (chỉ thêm enum/i18n tĩnh).

## 4. Rủi ro / blocker / chưa kiểm

1. Gate scope `Reopened — pending re-approval`; `REV-S21-003` 1.4 PASS là **design-level**, không phải runtime proof. Guide ghi đúng trạng thái, không tuyên bố Approved/QA Pass.
2. AC-S21-19 vẫn **Blocked** tới V-S21-98/99 (live PU PoC) trong `TR-S21-001`; guide nêu rõ executor residual (fixed bound-statement catalog) để QA không đọc nhầm thành "mọi query compile-time checked".
3. Scale-out **KHÔNG proven**: load test 1→N Not Run; replica container Created/5433 đóng; 2 cache plugin-local + `TenantJpaContext` ThreadLocal + 6 registry/cache chưa refactor. Không bịa throughput/latency. Ngưỡng chờ O-R21-05.
4. TASK-633 handoff ghi "6 `PLUGIN_DB_READ_*` + `PLUGIN_DB_ROUTE_FAILED`" (7) nhưng catalog ADR/DES/REV liệt **6 mã tổng**; tôi theo design (6) và bám enum Java — cần PM/Architect xác nhận nếu ý định là 7.
5. Không đụng rules/AGENTS.md, Sprint-Pack khác, TR, code business logic, proto. Không commit/push.

## 5. Việc tiếp theo cho QA (qua PM)

- Đối soát enum Java↔TS + 6 key i18n trong TR canonical; xác nhận O-R21-05 trước khi dùng ngưỡng làm tiêu chí Pass.
- Kiểm zero-REST bằng grep cả `@Path` lẫn path-string; kiểm Entity/Repository + `@RegisterEntity` + grep string-based = 0 (V-S21-98); PoC PU sống 2 plugin × 2 tenant (V-S21-99).
- Injection fail-closed 4 nhánh (lag/stop replica/lag sample missing/stop primary) trên PostgreSQL thật + replica thật, audit `DB_READ_ROUTE_DECISION`, 0 stale, write không mất.
- Load test 1→N + evidence nhúng **một** `TR-S21-001` (tăng version); kết luận CÓ/KHÔNG kèm blocker/owner. Không tạo TR thứ hai, không chụp ảnh UI giả.
