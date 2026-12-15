# Thiết Kế API — Cấp Connection/Credential, Trạng Thái và Dual-Mode

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | DES-API-S21-001 / Design (API) / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Trạng thái / phiên bản / cập nhật | **Draft — Proposed, Pending PM đối soát + reviewer độc lập re-check; KHÔNG Design ready, KHÔNG Approved** — 1.8: reconciliation hẹp B3/B4 — §20.1 ghi rõ 4 field `DocumentVerifyResult` được **khôi phục** (`source_status`/`issued_at_epoch_ms`/`masked_fields`/`warnings` — restoration của public contract S16, KHÔNG object/endpoint mới) + metadata `x-service-token` (B4, **KHÔNG mTLS**, mTLS = backlog hạ tầng có owner); 1.7: đóng riêng F-01 — catalog fanout `/internal/system-catalog/**` → Kafka (X13), phân loại đầy đủ resource/outbound (§4.2.2 ADR), allowlist A1–A9 + miễn trừ hạ tầng; 1.6: proto **code-complete** + 1 file canonical (F-02), A5 enumerate (F-06), deletion list mở rộng, catalog `code` fail-closed (F-04); 1.5 reopen giữ lịch sử / 1.8 / 2026-12-15 |
| Owner / reviewer | `sdlc-architect` / `sdlc-pm` đối soát; reviewer kỹ thuật độc lập **Pending re-check `REV-S21-003` 1.2** (1.0/1.1 FAIL giữ lịch sử; F-02…F-08 Fixed); Design ready **Pending** |
| Đầu vào | [ADR-S21-002](../../05_solutions/03_ADR-S21-002_credential_migration_ownership.md) 0.8; [ADR-S21-003](../../05_solutions/04_ADR-S21-003_protocol_disposition_rule_amendment.md) 1.2; [SOL-S21-001](../../05_solutions/01_SOL-S21-001_plugin_direct_db_solution.md) 1.0; [DES-ARCH-S21-001](../architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) 0.12; [DES-DB-S21-001](../db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) 0.12; [CONF-S21-001](../../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) 1.3; [HANDOFF-S21-028](../../05_solutions/09_HANDOFF-S21-028_architect_100pct_design.md) 1.0; [REV-S21-001](../../09_review/01_REV-S21-001_independent_design_review.md) 1.5; [TR-S21-001](../../08_testing/02_TR-S21-001_plugin_direct_db_qa.md) 1.4; [TASK-621](../../07_items/TASK-621_form_plugin_outbox_producer_target_consumer.md) 0.3; [TASK-622](../../07_items/TASK-622_core_cross_plugin_write_companion.md) 0.2; [TASK-623](../../07_items/TASK-623_target_plugin_entity_write_applier.md) 0.2; [BUG-326](../../07_items/BUG-326_cross_plugin_write_fanout_identity_spoof.md) 0.4; [api_standards.md](../../../../../.agents/rules/api_standards.md) |
| Đọc trước / đọc tiếp | [DES-ARCH-S21-001](../architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) / [DES-UI-S21-001](../ui/01_DES-UI-S21-001_plugin_db_admin_ui.md) |

> [!IMPORTANT]
> **Draft (Proposed), chưa phải Design ready.** API dưới đây là **contract nội bộ** cho plugin runtime/ops, không phải API người dùng cuối. Q13/Q14 đã chốt tại CONF 1.1 (CONF 1.2 bổ sung residual atomicity TASK-621 ngày 2026-12-09): mục 10–12 bổ sung backup proof/restore/health; Q14 là chuẩn bước 08. Bản 0.6 bổ sung **M-06** theo evidence runtime: `--role=<schema>_owner` cho drill/production; preflight owner/membership/object/PUBLIC; production drop/reprovision contract view + post-restore grant trước `VERIFIED`; `DROP ROLE prs_*` rc=0. **M-07** giữ 0.5 (proof attestation nội bộ, không HTTP; lỗi token/checksum/key), không thiết kế lại. Bản 0.8 đóng **S-26**: enum `PluginDbCredentialAction` (Java ↔ TS) có 3 action `RESTORE_CONTRACT_VIEW_DROP`/`_REPROVISION`/`_REPROVISION_SKIPPED`; DB `action varchar(64)`; `detail.error_code` chỉ là mã lỗi gốc, không thay `action`. Không đổi 4 khuôn mẫu. Không hardcode secret; không trả password/backup content/token trong log/trace/error. Developer chỉ code sau khi PM chốt Design ready và cấp item. API runtime **Not Run**; QA bước 08 kiểm.
>
> **Bản 1.0 (2026-12-08, BUG-326):** bổ sung §3.1 cho command endpoint `/api/v1/internal/cross-plugin-writes` — chỉ `PLUGIN_SERVICE` JWT, tenant/plugin từ JWT, cấm fanout token/header identity, 401/403 + audit DENY; **không đổi response success** và giữ đúng 4 khuôn mẫu. Nguồn quyết định: người dùng/điều phối viên chốt phương án 1 ngày 2026-12-08; ADR-S21-003 1.0 §2.2.4.
>
> **Bản 1.1 (2026-12-09):** đồng bộ §3.1 với code hotfix BUG-326 — request có `X-Plugin-Fanout-Token` khác rỗng → 403 `CROSS_PLUGIN_WRITE_FANOUT_FORBIDDEN` **bất kể JWT**; 401 chỉ khi không có fanout header và thiếu/sai service JWT, dùng mã hiện hữu `UNAUTHORIZED`/`TENANT_CONTEXT_REQUIRED`/`CROSS_PLUGIN_WRITE_SOURCE_REQUIRED` (bỏ các mã 401 mới của bản 1.0 chưa triển khai); 401 không ghi audit DENY; audit wire key `decision`/`reason`/`code`/`trace`. Không đổi response success/4 khuôn mẫu/contract version 1.0.
>
> **Bản 1.2 (2026-12-09, TASK-621):** thêm §3.2 status API cho producer, §3.3 target applier contract (Core → plugin), §3.4 event envelope `form.entity.write.*`; bổ sung endpoint list, auth, 4 khuôn mẫu, ResponseKey/DTO/enum, lỗi và V-API-35…38. Không đổi contract DB connection 1.0, không đổi response success/error của §3.1; các endpoint mới là additive nội bộ.
>
> **Bản 1.3 (2026-12-09, remediation REV-S21-001 1.4):** **M-10** §3.3 chốt target applier là dispatch-only: gateway/in-process gate trả 403 `PLUGIN_RUNTIME_PATH_FORBIDDEN`; chỉ `forwardInternalCommand` + dispatch token `aud=plugin-dispatch`/`dispatch_scope=CROSS_PLUGIN_WRITE`/tenant/target mới pass; target verify chữ ký + claim, không nhận user/fanout token. **M-11** §3.1/§3.3 thêm allowlist `cross_plugin_writes` từ target manifest, 403 producer/field, audit DENY, target re-validate và không silent-skip. **M-13** §3.1/§16 thống nhất duplicate settlement: cùng loại → 200 `_DUPLICATE`, khác loại → 409 `_ALREADY_SETTLED`. **S-29** §3.2 thêm bảng mapping/query xác định, DLQ thắng `ACK_TIMEOUT`.
>
> **Bản 1.4 (2026-12-12, HANDOFF-S21-028 & CONF-S21-001 1.3):** hoàn thiện 100% API contract: (1) **M-12 Phương án B (§3.1/§17/§18):** giữ nguyên 4 trạng thái status, không `LATE_APPLIED`, ops replay kiểm inbox; (2) **OBS-05/06 (§3.1):** khóa thứ tự kiểm fanout-trước-JWT & mã 401, chốt bắt buộc bổ sung `DECISION`/`REASON`/`CODE`/`TRACE` (wire `trace`) vào `CrossPluginWritePayloadKey`; (3) **S-35 & S-33 (§3.3):** gate chạy `isForbidden()` trước nhánh `asset=true` + từ chối `aud=plugin-dispatch` ngoài dispatch path; TTL dispatch token `<= 60s` + startup check; (4) **S-30 (§3.3):** đặc tả legacy target `POST /api/v1/internal/entity-write` cho `T21-08` `PROXY` rollback khi `entity-write-proxy-retired=false`; (5) **Contract Code Sync (§2/§8/§9/§12/§16):** đồng bộ guard `SUPER_ADMIN`/`SUPPORT_ENGINEER`, `404 PLUGIN_NOT_FOUND`, audit `MODE_CHANGE`/`PLATFORM_ACCESS`, `GET /database` trả `health` object (`PluginDbHealthSummary`) + `backup` (`PluginDbBackupSummary`), và 3 platform list success codes (`PLUGIN_DB_HEALTH_LIST_SUCCESS`, `PLUGIN_DB_BACKUP_LIST_SUCCESS`, `PLUGIN_DB_RESTORE_RUN_LIST_SUCCESS`). Chờ `REV-S21-001` 1.6 xác nhận.

> **Bản 1.8 (2026-12-15, HANDOFF-S21-079/076):** reconciliation hẹp B3/B4. §20.1 `DocumentVerifyResult` ghi rõ 4 field 6–9 là **khôi phục** public contract verify (S16) — restoration, không object/endpoint/bảng/cột/migration mới; V-S21-100 cập nhật tại ADR-S21-004 1.6. §20.1 bổ sung note: B4 dùng `x-service-token` trên `usePlaintext()`, **KHÔNG mTLS** (mTLS = target-state/backlog hạ tầng có owner). Không đổi 4 khuôn mẫu/`ResponseKey`/enum/i18n; không claim PASS/mTLS; không tự duyệt.

## 1. Phạm vi và nguyên tắc

1. API cấp **connection descriptor** (host/port/database/schema/role/password/TTL) cho plugin đã xác thực; không phải data API.
2. API thu hồi/rotation/trạng thái; API đổi `data_access_mode`.
3. Mọi response dùng đúng 4 khuôn mẫu tại [api_standards.md](../../../../../.agents/rules/api_standards.md); `code` UPPER_SNAKE_CASE; `errors` không chứa tiếng Việt.
4. Mọi key payload dùng `ResponseKey`; DTO `record` định kiểu mạnh; không `Map<String,Object>`.
5. Tenant chỉ từ token/filter đã xác thực; path `pluginKey` phải khớp token; không nhận `tenant_id` từ body/query.
6. Response chứa secret/connection descriptor/decryption key phải `Cache-Control: no-store`, `Pragma: no-cache`; không log.
7. Enum Java đồng bộ 1-1 TypeScript tại `@shared/enums`.
8. Q13: API backup/restore chỉ trả metadata/location/key reference; **không** trả nội dung dump, không lưu dump trong DB; proof/health không chứa secret/PII.
9. Q14: API phải có mã lỗi chuẩn hóa để QA map evidence trong `TR-S21-001`; không hardcode tiếng Việt.
10. Endpoint nội bộ `/api/v1/internal/cross-plugin-writes` (request/applied/failed) thuộc command plane Sprint 21; contract auth/response tại §3.1, theo ADR-S21-003 §2.2.4 và BUG-326. Không phải data API, không gọi REST plugin đích; response success giữ nguyên implementation hiện hành.
11. Endpoint nội bộ `/api/v1/internal/cross-plugin-writes/status` (§3.2) chỉ cho producer đọc trạng thái settlement của event do chính mình phát; không trả `record`/dữ liệu target.
12. Target applier `POST /api/v1/{targetPlugin}/internal-entity-write` (§3.3) là contract nội bộ Core → plugin đích (không phải plugin → plugin REST); Core mint service identity, target tự validate/ghi schema. Event envelope tại §3.4.

## 2. Xác thực, tenant, quyền

| Endpoint nhóm | Auth | Tenant | Quyền |
| :--- | :--- | :--- | :--- |
| Internal issue/revoke | Plugin service token `type=PLUGIN_SERVICE`, `aud=plugin-db`, claim `plugin_key`, `tenant_id`, `scope=TENANT`; mTLS ở SaaS | Từ token; path `pluginKey` phải khớp | Không cần permission người dùng; service scope |
| Platform list/rotate/revoke/mode | Platform JWT (`PlatformAdminRole`: `requireReadRole` = `SUPER_ADMIN \| SUPPORT_ENGINEER` cho GET list; `requireWriteRole` = `SUPER_ADMIN` cho rotate/revoke/mode; thiếu quyền → `403 PLATFORM_ACCESS_DENIED`) + mTLS nội bộ | Platform chọn `tenant_id` path/query; kiểm `pluginKey` tồn tại trong catalog (thiếu → `404 PLUGIN_NOT_FOUND`); ghi audit `PLATFORM_ACCESS`/`MODE_CHANGE` | `SUPER_ADMIN` \| `SUPPORT_ENGINEER` (GET list); `SUPER_ADMIN` (rotate/revoke/mode) |
| Tenant status/health | Tenant JWT | Từ token | `core:plugin:read` |
| Internal cross-plugin write | `PLUGIN_SERVICE` JWT trong `X-Plugin-Service-Token`; claim `tenant_id`, `plugin_key`; mTLS khi có hạ tầng | Từ JWT; `X-Tenant-Id`/`X-Plugin-Key` chỉ đối chiếu, lệch → 403 | Không permission người dùng; service scope |
| Internal cross-plugin status | `PLUGIN_SERVICE` JWT; claim `tenant_id`, `plugin_key` | Từ JWT; chỉ event `producer=plugin_key` cùng tenant | Không permission người dùng; service scope |
| Target applier (Core → plugin) | **Dispatch-only:** JWT do Core mint `type=PLUGIN_SERVICE`, `aud=plugin-dispatch`, `dispatch_scope=CROSS_PLUGIN_WRITE`; target plugin key/tenant/event trong token; verify chữ ký Core; không nhận user/fanout/data-plane token | Từ token; body/header `tenant_id` phải khớp; lệch → 403 | Không permission người dùng; endpoint chỉ Core dispatcher gọi, gateway/in-process gate chặn path |

**Quy tắc token nội bộ:**

- `Authorization: Bearer <token>`; token do Core gateway cấp cho plugin runtime, TTL 5 phút.
- Token sai/thiếu → 401 `PLUGIN_DB_SERVICE_TOKEN_REQUIRED`/`PLUGIN_DB_SERVICE_TOKEN_INVALID`.
- Token đúng nhưng `plugin_key` lệch path → 403 `PLUGIN_DB_PLUGIN_KEY_MISMATCH`.
- Token đúng nhưng tenant không có `tenant_plugins` `ACTIVE` → 403 `PLUGIN_DB_PLUGIN_NOT_ACTIVE`.
- Không đọc `X-Tenant-Id`/`X-Plugin-Key` từ client cho internal endpoint; chỉ token.
- Cross-plugin write: `X-Plugin-Fanout-Token` bị cấm — có mặt (khác rỗng) → 403 bất kể JWT; `X-Tenant-Id`/`X-Plugin-Key` chỉ để đối chiếu với JWT (lệch → 403), không phải nguồn identity. Chi tiết §3.1.
- Endpoint nội bộ nằm trong allowlist `TenantRequestPolicy`; filter xác thực service token và set `app.current_tenant_id` trong transaction từ tenant của token trước khi ghi `core_meta`; không yêu cầu user Bearer.

**mTLS:**

- SaaS: yêu cầu client cert; `PluginMtlsInterceptor` kiểm role `tenant`/`system`; thiếu → 401 `PLUGIN_DB_MTLS_REQUIRED`.
- On-prem loopback/in-process: có thể tắt mTLS có kiểm soát (`openerp.plugin.db.require-mtls=false`), nhưng token vẫn bắt buộc; ghi rõ trong deployment guide.

## 3. Danh sách endpoint

| # | Method/path | Mục đích | Response template | Permission |
| ---: | :--- | :--- | :--- | :--- |
| 1 | `POST /api/v1/internal/plugin-db/{pluginKey}/connections` | Cấp credential/descriptor | Single | Service token |
| 2 | `DELETE /api/v1/internal/plugin-db/{pluginKey}/connections/{credentialId}` | Thu hồi sớm | Single | Service token |
| 3 | `GET /api/v1/platform/plugins/{pluginKey}/db-credentials` | Danh sách credential (masked) | Paginated | `core:plugin:read` |
| 4 | `POST /api/v1/platform/plugins/{pluginKey}/tenants/{tenantId}/db-credentials/rotate` | Rotation thủ công | Single | `core:plugin:credential:manage` |
| 5 | `POST /api/v1/platform/plugins/{pluginKey}/tenants/{tenantId}/db-credentials/revoke` | Thu hồi thủ công | Single | `core:plugin:credential:manage` |
| 6 | `POST /api/v1/platform/plugins/{pluginKey}/tenants/{tenantId}/data-access-mode` | Đổi `GATEWAY`/`DIRECT`/`SHADOW_READ` | Single | `core:plugin:manage` |
| 7 | `GET /api/v1/tenant/plugins/{pluginKey}/database` | Trạng thái DB/credential/health + backup gần nhất (không secret) | Single | `core:plugin:read` |
| 8 | `POST /api/v1/internal/plugin-db/{pluginKey}/backup-runs` | Mở backup run; cấp location/key/fingerprint/deadline | Single | Service token |
| 9 | `POST /api/v1/internal/plugin-db/{pluginKey}/backup-runs/{backupRunId}/complete` | Báo proof backup để Core verify | Single | Service token |
| 10 | `POST /api/v1/internal/plugin-db/{pluginKey}/backup-runs/{backupRunId}/fail` | Báo backup fail | Single | Service token |
| 11 | `POST /api/v1/internal/plugin-db/{pluginKey}/restore-runs` | Mở restore/drill run; cấp `prs_*`/key | Single | Service token |
| 12 | `POST /api/v1/internal/plugin-db/{pluginKey}/restore-runs/{restoreRunId}/complete` | Báo kết quả restore/drill | Single | Service token |
| 13 | `PUT /api/v1/internal/plugin-db/{pluginKey}/health` | Plugin push health report | Single | Service token |
| 14 | `GET /api/v1/platform/plugins/{pluginKey}/db-health` | Aggregate health theo tenant | Paginated | `core:plugin:read` |
| 15 | `GET /api/v1/platform/plugins/{pluginKey}/db-backups` | Danh sách backup/proof metadata | Paginated | `core:plugin:read` |
| 16 | `GET /api/v1/platform/plugins/{pluginKey}/db-restore-runs` | Danh sách restore/drill run | Paginated | `core:plugin:read` |
| 17 | `POST /api/v1/internal/cross-plugin-writes` (+ `/{eventId}/applied`, `/{eventId}/failed`) | Enqueue/settle cross-plugin write qua outbox (command plane) | Single | `PLUGIN_SERVICE` JWT |
| 18 | `POST /api/v1/internal/cross-plugin-writes/status` | Producer đọc trạng thái settlement theo `idempotency_key` | Non-paginated list | `PLUGIN_SERVICE` JWT |
| 19 | `POST /api/v1/{targetPlugin}/internal-entity-write` | Target applier cho Core dispatcher (không phải Core API; **dispatch-only**, không route qua gateway/in-process gate) | Single | Dispatch JWT Core mint `aud=plugin-dispatch`/`dispatch_scope=CROSS_PLUGIN_WRITE` |

**Non-paginated list:** dùng cho cross-plugin status (§3.2, `data.items[]`); ngoài ra chưa có list policy/role trong Sprint 21 — nếu thêm, dùng cùng khuôn mẫu `{ "items": [] }`, không trả mảng trần. Không có endpoint bypass backup proof gate trong Sprint 21.

### 3.1. Endpoint nội bộ — Cross-plugin write command (BUG-326)

**Phạm vi:** enqueue và settlement cross-plugin write qua outbox; không gọi REST plugin đích, không trả dữ liệu nghiệp vụ. Contract này thay thế mô hình fanout token + header identity đã bị `BUG-326` bác bỏ; nguồn quyết định tại [ADR-S21-003 §2.2.4](../../05_solutions/04_ADR-S21-003_protocol_disposition_rule_amendment.md).

**Trạng thái code (1.1):** hành vi dưới đây khớp `InternalCrossPluginWriteResource` + `CrossPluginWriteService` và test `CrossPluginWriteInternalResourceTest` — 32/32 PASS trên PostgreSQL/Redis/Kafka thật (30/30 bắt buộc + 2/2 Kafka/disabled; log `logs/sprint21-dev/bug326-tests-2026-12-08.log`, `logs/sprint21-dev/bug326-kafka-test-2026-12-08.log`). QA retest `TR-S21-001` Pending; không tuyên bố QA Pass.

**Xác thực bắt buộc:**

| Hạng mục | Quy định |
| :--- | :--- |
| Header identity | `X-Plugin-Service-Token: <JWT>`; JWT `type=PLUGIN_SERVICE`, claim `tenant_id`, `plugin_key`. Token hiện phát hành thêm `scope=TENANT` và `aud=plugin-data`, nhưng hotfix chỉ enforce `type` + hai claim identity; chưa enforce `scope`/`aud` (hardening sau — câu hỏi mở §19). |
| Tenant/plugin nguồn | Chỉ từ JWT. `tenant_id`/`plugin_key` trong body (nếu có) bị bỏ qua; không dùng để ghi outbox/audit. |
| `X-Plugin-Fanout-Token` | **Cấm** trên endpoint này. Có mặt (khác rỗng) → **luôn 403** `CROSS_PLUGIN_WRITE_FANOUT_FORBIDDEN`, bất kể JWT hợp lệ hay không; không enqueue/settle, không fallback header. |
| `X-Tenant-Id`/`X-Plugin-Key` | Optional, chỉ đối chiếu. Khác claim JWT → 403 `CROSS_PLUGIN_WRITE_TENANT_MISMATCH`/`CROSS_PLUGIN_WRITE_SOURCE_MISMATCH`; không fallback sang header khi JWT thiếu claim. |
| mTLS | Khi hạ tầng có, client cert là identity bổ sung/bắt buộc theo deployment; Sprint 21 dùng service JWT. |
| Thứ tự kiểm | (1) **fanout header** — có `X-Plugin-Fanout-Token` khác rỗng → 403 ngay, không cần/không xét JWT; (2) service JWT thiếu/sai → 401 `UNAUTHORIZED`; (3) thiếu claim `tenant_id` → 401 `TENANT_CONTEXT_REQUIRED`; claim không phải UUID → 401 `UNAUTHORIZED`; (4) thiếu claim `plugin_key` → 401 `CROSS_PLUGIN_WRITE_SOURCE_REQUIRED`; (5) mismatch header/JWT → 403; (6) body/registry/idempotency hiện hành. 401/403 không tạo outbox row, không settlement. |
| Tenant GUC | Set `app.current_tenant_id`/`app.tenant_id` từ tenant JWT trước khi enqueue/audit; không dùng tenant header. |
| Mã 401 | Dùng mã hiện hữu, **không thêm mã 401 mới**: thiếu/sai/hết hạn/sai `type` JWT → `UNAUTHORIZED`; claim `tenant_id` không phải UUID → `UNAUTHORIZED`; thiếu claim `tenant_id` → `TENANT_CONTEXT_REQUIRED`; thiếu claim `plugin_key` → `CROSS_PLUGIN_WRITE_SOURCE_REQUIRED`. Các mã đề xuất `CROSS_PLUGIN_WRITE_SERVICE_TOKEN_REQUIRED`/`_INVALID`/`_TENANT_REQUIRED` ở bản 1.0 không được triển khai và bị bỏ khỏi contract 1.1. |
| Mã 403 | `CROSS_PLUGIN_WRITE_FANOUT_FORBIDDEN` (luôn 403, bất kể JWT), `CROSS_PLUGIN_WRITE_TENANT_MISMATCH`, `CROSS_PLUGIN_WRITE_SOURCE_MISMATCH`; settlement sai target giữ `CROSS_PLUGIN_WRITE_NOT_TARGET`. |

**Request — enqueue:**

```http
POST /api/v1/internal/cross-plugin-writes
X-Plugin-Service-Token: <plugin-service-jwt>
Content-Type: application/json

{
  "target_plugin": "employee",
  "target_entity": "Employee",
  "record": { "code": "S21-001", "name": "Cross plugin write" },
  "idempotency_key": "7f3c2a9e-1b2d-4c5e-9f00-123456789abc"
}
```

| Trường body | Kiểu | Bắt buộc | Ghi chú |
| :--- | :--- | :--- | :--- |
| `target_plugin` | string | Có | Phải khác plugin trong JWT; trùng → 400 `CROSS_PLUGIN_WRITE_SAME_PLUGIN`. |
| `target_entity` | string | Có | Phải đăng ký Entity Registry với `storage_type=TENANT` và thuộc `target_plugin`; thiếu/không hợp lệ → 404 `CROSS_PLUGIN_WRITE_TARGET_NOT_FOUND` hoặc 400 `CROSS_PLUGIN_WRITE_TARGET_NOT_TENANT_SCOPED`. |
| `record` | object JSON | Có | Không rỗng; không chứa secret; **mọi key phải nằm trong field allowlist `cross_plugin_writes` của target manifest cho producer JWT + entity**; field lạ/`tenant_id` → 403 `CROSS_PLUGIN_WRITE_FIELD_FORBIDDEN`, không tạo event. |
| `idempotency_key` | string | Có | ≤ 160 ký tự; trùng cùng request → 200 `CROSS_PLUGIN_WRITE_DUPLICATE`; khác request → 409 `CROSS_PLUGIN_WRITE_IDEMPOTENCY_CONFLICT`. |

`tenant_id`/`producer`/`plugin_key` không phải trường hợp lệ trong body; nếu client gửi `tenant_id` thì bị bỏ qua (unknown field) và không ảnh hưởng identity.

**M-11 — kiểm tra producer/field trước enqueue:** sau bước auth/target registry, Core tìm entry `cross_plugin_writes` trong manifest target theo `(producer=plugin JWT, entity=target_entity)`. Không có entry → **403 `CROSS_PLUGIN_WRITE_PRODUCER_FORBIDDEN`**; `record` có key ngoài `fields[]` hoặc `tenant_id` → **403 `CROSS_PLUGIN_WRITE_FIELD_FORBIDDEN`** (`params.field`); không tạo outbox row/settlement, audit DENY `REQUEST_DENIED` reason `PRODUCER_NOT_ALLOWED`/`FIELD_NOT_ALLOWED`, chỉ ghi tên field (không value/PII). Manifest target không có block `cross_plugin_writes` → deny mặc định. Nguồn allowlist: `plugin.json` của target đã publish, load qua `PluginDescriptorRegistry` theo `tenant_plugins.installed_version`; target applier kiểm lại lần hai (§3.3).

**Response 200 — Single (không đổi):**

```json
{
  "success": true,
  "code": "CROSS_PLUGIN_WRITE_ACCEPTED",
  "message": "Cross-plugin write event accepted.",
  "params": {},
  "data": {
    "event_id": "b1a2c3d4-1111-4222-8333-944455556666",
    "created": true
  }
}
```

| Endpoint | `code` thành công |
| :--- | :--- |
| `POST /cross-plugin-writes` (mới) | `CROSS_PLUGIN_WRITE_ACCEPTED` |
| `POST /cross-plugin-writes` (idempotent) | `CROSS_PLUGIN_WRITE_DUPLICATE`, `data.created=false` |
| `POST /{eventId}/applied` (lần đầu) | `CROSS_PLUGIN_WRITE_APPLIED`, `data.created=true` |
| `POST /{eventId}/applied` (lặp cùng loại) | `CROSS_PLUGIN_WRITE_DUPLICATE`, `data.created=false` |
| `POST /{eventId}/failed` (lần đầu) | `CROSS_PLUGIN_WRITE_FAILED_REPORTED`, `data.created=true` |
| `POST /{eventId}/failed` (lặp cùng loại) | `CROSS_PLUGIN_WRITE_DUPLICATE`, `data.created=false` |

**M-13 — duplicate settlement semantics (thống nhất DES-ARCH §16.5/DES-DB §10.6):** settlement thứ hai **cùng loại** (`applied` sau `applied`, `failed` sau `failed`) → **200 `CROSS_PLUGIN_WRITE_DUPLICATE`**, `data.created=false`, không ghi thêm row, audit `SETTLE_DUPLICATE`. Settlement **khác loại** (`applied` sau `failed` hoặc ngược lại) → **409 `CROSS_PLUGIN_WRITE_ALREADY_SETTLED`**, không đổi trạng thái, audit conflict. Unique race `23505` phải reload settlement rồi map đúng same-type/different-type; không trả 500.

Settlement body: `applied` dùng `{ "aggregate_id": "employee-1001" }`; `failed` dùng `{ "error_code": "TARGET_VALIDATION_FAILED" }`. Target plugin lấy từ JWT; tenant JWT phải khớp tenant của event, lệch → 404 `CROSS_PLUGIN_WRITE_EVENT_NOT_FOUND`; JWT plugin không phải target → 403 `CROSS_PLUGIN_WRITE_NOT_TARGET`.

**Lỗi auth (khuôn mẫu 4):**

| HTTP | `code` | `params` | Ghi chú |
| ---: | :--- | :--- | :--- |
| 401 | `UNAUTHORIZED` | `{}` | Không có/sai/hết hạn `X-Plugin-Service-Token`, sai `type`, hoặc claim `tenant_id` không phải UUID; chỉ xét khi không có fanout header. |
| 401 | `TENANT_CONTEXT_REQUIRED` | `{}` | JWT hợp lệ thiếu claim `tenant_id`. |
| 401 | `CROSS_PLUGIN_WRITE_SOURCE_REQUIRED` | `{}` | JWT hợp lệ thiếu claim `plugin_key`. |
| 403 | `CROSS_PLUGIN_WRITE_FANOUT_FORBIDDEN` | `{}` | Có `X-Plugin-Fanout-Token` khác rỗng trên endpoint này — luôn 403, bất kể JWT (kể cả không có JWT); không enqueue/settle. |
| 403 | `CROSS_PLUGIN_WRITE_TENANT_MISMATCH` | `{}` | `X-Tenant-Id` khác claim JWT. |
| 403 | `CROSS_PLUGIN_WRITE_SOURCE_MISMATCH` | `{}` | `X-Plugin-Key` khác claim JWT. |
| 403 | `CROSS_PLUGIN_WRITE_NOT_TARGET` | `{}` | Settlement: JWT plugin không phải target. |

**Error envelope mẫu:**

```json
{
  "success": false,
  "code": "CROSS_PLUGIN_WRITE_TENANT_MISMATCH",
  "message": "Authenticated tenant does not match the supplied tenant header.",
  "params": {},
  "errors": [
    {
      "field": "X-Tenant-Id",
      "code": "CROSS_PLUGIN_WRITE_TENANT_MISMATCH",
      "params": {}
    }
  ],
  "timestamp": "2026-12-08T10:00:00Z"
}
```

Các lỗi body/registry/idempotency/feature giữ nguyên 0.8, bổ sung M-11: 400 `CROSS_PLUGIN_WRITE_INVALID_REQUEST`/`_IDEMPOTENCY_KEY_REQUIRED`/`_IDEMPOTENCY_KEY_TOO_LONG`/`_SAME_PLUGIN`/`_TARGET_REQUIRED`/`_TARGET_NOT_TENANT_SCOPED`; 403 `_PRODUCER_FORBIDDEN`/`_FIELD_FORBIDDEN`; 404 `_TARGET_NOT_FOUND`/`_EVENT_NOT_FOUND`; 409 `_IDEMPOTENCY_CONFLICT`/`_ALREADY_SETTLED` (khác loại); 503 `_DISABLED`/`_OUTBOX_DISABLED`. 403 producer/field không retry; form ghi `FAILED` với `error_code` tương ứng.

**Mã trong code hotfix:** chỉ thêm 403 `CROSS_PLUGIN_WRITE_FANOUT_FORBIDDEN` và `CROSS_PLUGIN_WRITE_SOURCE_MISMATCH`; dùng lại `CROSS_PLUGIN_WRITE_TENANT_MISMATCH`, `CROSS_PLUGIN_WRITE_SOURCE_REQUIRED`, `CROSS_PLUGIN_WRITE_NOT_TARGET`. 401 dùng `ErrorCode.UNAUTHORIZED`/`ErrorCode.TENANT_CONTEXT_REQUIRED`; **không thêm mã 401 mới**. Các mã `_SERVICE_TOKEN_REQUIRED`/`_SERVICE_TOKEN_INVALID`/`_TENANT_REQUIRED` của bản 1.0 chưa từng được triển khai và bị bỏ khỏi contract 1.1. Không đổi mã success. Mã cross-plugin là nội bộ, không dùng cho i18n UI; `message` tiếng Anh, không tiếng Việt.

**Audit DENY:**

| Hạng mục | Quy định |
| :--- | :--- |
| Bảng/row | `plugin_operation_logs`: `operation=CROSS_PLUGIN_WRITE`, `step=REQUEST_DENIED`, `result=FAILED`; bảng append-only, không RLS tenant. |
| `detail` | Wire key `decision` (`DENY`), `reason` (`FANOUT_TOKEN_FORBIDDEN`/`TENANT_HEADER_MISMATCH`/`SOURCE_HEADER_MISMATCH`), `code` (mã 403 tương ứng), `trace` (chuỗi rỗng khi không có span hợp lệ). Không ghi `target_plugin`/`target_entity`/`idempotency_key`. **Chốt `OBS-05/06` (`HANDOFF-S21-028`):** `CrossPluginWritePayloadKey` bắt buộc bổ sung `DECISION("decision")`, `REASON("reason")`, `CODE("code")`, `TRACE("trace")` (khác `TRACE_ID("trace_id")`) để `CrossPluginWriteService` bỏ toàn bộ string literal; giữ đúng thứ tự kiểm fanout-trước-JWT và mã 401 hiện hữu ở §3.1. **M-12 Phương án B:** settlement từ chối `409 _ALREADY_SETTLED` nếu ack đến sau `ACK_TIMEOUT` (không tự `FAILED -> OK`, không thêm `LATE_APPLIED`). |
| Phạm vi ghi | Chỉ 403 do fanout header hoặc mismatch header/JWT ghi audit DENY. 401 (thiếu/sai JWT, thiếu claim) không ghi audit row trong hotfix này. |
| Identity audit | JWT hợp lệ → tenant/plugin đúng từ JWT; không có JWT hợp lệ (thiếu/sai) → `tenant_id=null`, `plugin_key='unauthenticated'`. **Không** ghi giá trị `X-Tenant-Id`/`X-Plugin-Key` giả làm tenant/plugin chuẩn. |
| Transaction | Ghi `REQUIRES_NEW` ở bean/method riêng (không self-invocation trong cùng transaction); 403 rollback không xóa row; lỗi ghi audit log + metric, không che 401/403. |
| Không chứa | Token, record, secret, PII. |

**`ResponseKey`/DTO:** response success dùng `data.event_id`/`data.created`; bổ sung `EVENT_ID`, `CREATED` vào `ResponseKey` nếu chưa có (kiểm tra trước, không tạo trùng); DTO `AcceptedResult` giữ nguyên, không `Map<String,Object>`. Request DTO dùng `@JsonProperty` snake_case; error envelope theo khuôn mẫu 4; không đổi response success so với implementation hiện hành.

### 3.2. Endpoint nội bộ — Trạng thái cross-plugin write (producer poll)

**Mục đích:** producer (form) đọc trạng thái settlement của các event do chính mình phát, theo `idempotency_key`; không trả `record`, không trả dữ liệu target. Đây là read-only command-plane query, không phải data API.

```http
POST /api/v1/internal/cross-plugin-writes/status
X-Plugin-Service-Token: <plugin-service-jwt>
Content-Type: application/json

{
  "idempotency_keys": [
    "form:a1b2c3d4-0000-4000-8000-000000000001",
    "form:a1b2c3d4-0000-4000-8000-000000000002"
  ]
}
```

| Trường | Kiểu | Bắt buộc | Ghi chú |
| :--- | :--- | :--- | :--- |
| `idempotency_keys` | array string | Có | 1…`status.max-keys` (mặc định 200); rỗng → 400; vượt → 400; key ≤ 160 ký tự |

**Response 200 — Non-paginated list:**

```json
{
  "success": true,
  "code": "CROSS_PLUGIN_WRITE_STATUS_SUCCESS",
  "message": "Cross-plugin write status retrieved.",
  "params": {},
  "data": {
    "items": [
      {
        "idempotency_key": "form:a1b2c3d4-0000-4000-8000-000000000001",
        "event_id": "b1a2c3d4-1111-4222-8333-944455556666",
        "target_plugin": "employee",
        "target_entity": "Employee",
        "status": "APPLIED",
        "error_code": null,
        "aggregate_id": "employee-1001",
        "created_at": "2026-12-09T09:00:00Z",
        "settled_at": "2026-12-09T09:00:02Z"
      },
      {
        "idempotency_key": "form:a1b2c3d4-0000-4000-8000-000000000002",
        "event_id": "c2b3d4e5-2222-4333-8444-a55566667777",
        "target_plugin": "employee",
        "target_entity": "Employee",
        "status": "PENDING",
        "error_code": null,
        "aggregate_id": null,
        "created_at": "2026-12-09T09:01:00Z",
        "settled_at": null
      }
    ]
  }
}
```

| Trường item | Kiểu | Ghi chú |
| :--- | :--- | :--- |
| `idempotency_key` | string | Key client gửi; chỉ trả key thuộc tenant/plugin JWT |
| `event_id` | UUID | Request event id; `null` nếu `NOT_FOUND` |
| `target_plugin`/`target_entity` | string | Từ payload; `null` nếu `NOT_FOUND` |
| `status` | enum | `PENDING`, `APPLIED`, `FAILED`, `NOT_FOUND`; `FAILED` gồm DLQ/timeout |
| `error_code` | string/null | Mã settlement/target; không phải text i18n |
| `aggregate_id` | string/null | Target trả khi applied |
| `created_at`/`settled_at` | ISO 8601 UTC | `settled_at=null` khi chưa settlement |

**Mapping trạng thái xác định (S-29 — đồng bộ DES-ARCH §16.6):**

| Request `event_outbox` (requested) | Settlement (applied/failed) | `status` API | `error_code` |
| :--- | :--- | :--- | :--- |
| Không có row | — | `NOT_FOUND` | `null` |
| `PENDING` | Không có | `PENDING` | `null` |
| `PUBLISHED` | Không có | `PENDING` | `null` |
| `DLQ` | Không có | `FAILED` | `CROSS_PLUGIN_WRITE_OUTBOX_DLQ` |
| Bất kỳ | `form.entity.write.applied` | `APPLIED` | `null` |
| Bất kỳ | `form.entity.write.failed` | `FAILED` | `error_code` trong payload (`ACK_TIMEOUT`, `OUTBOX_DLQ`, mã target) |

- Settlement thắng request row. Nếu chưa settlement và request `DLQ`, DLQ thắng `ACK_TIMEOUT`; timeout job settle `OUTBOX_DLQ` (không `ACK_TIMEOUT`) cho request đã DLQ. Consumer DLQ đã ghi `failed` với mã target thì settlement đó thắng.
- **Query:** request theo `tenant_id` + `idempotency_key` + `event_type='form.entity.write.requested'` (payload `producer` khớp JWT); settlement theo `tenant_id` + `aggregate_id=request.id::text` + event_type applied/failed. Unique index request + unique partial index settlement phục vụ query; không full scan; tenant GUC set trước.
- `FAILED` từ request `DLQ` không có settlement phải được timeout job settle trong batch kế tiếp; API vẫn trả `FAILED` `OUTBOX_DLQ` nhất quán trước/sau settlement.

**Quy tắc:**

- Tenant/plugin lấy từ JWT; chỉ event `event_type=form.entity.write.requested` và payload `producer=plugin_key`, `tenant_id` khớp. Key không thuộc producer/tenant → item `NOT_FOUND` (không phân biệt "không tồn tại" và "tenant khác").
- Không trả payload/record/answers/secret; không trả dữ liệu target.
- Thứ tự item giữ theo thứ tự key yêu cầu; key trùng trong request trả một item.
- Key do producer sinh; form dùng `form:<response_id>` (response id globally unique) thay vì raw submit key, vì `event_outbox.idempotency_key` unique toàn cục và hai tenant có thể trùng raw key. Key vẫn ≤160 ký tự.
- Thêm path `/api/v1/internal/cross-plugin-writes/status` vào allowlist `TenantRequestPolicy` như §3.1; filter set tenant GUC từ JWT trước query; không yêu cầu user Bearer.
- Core disabled → 503 `CROSS_PLUGIN_WRITE_DISABLED` (không có item).
- Retention: request row bị purge → `NOT_FOUND`; form đánh `FAILED` sau `enqueue-timeout` (DES-ARCH §16.6).

**Lỗi (khuôn mẫu 4):**

| HTTP | `code` | `params` | Ghi chú |
| ---: | :--- | :--- | :--- |
| 400 | `CROSS_PLUGIN_WRITE_STATUS_INVALID` | `field` | Body thiếu/sai kiểu/rỗng |
| 400 | `CROSS_PLUGIN_WRITE_STATUS_TOO_MANY` | `max_keys`, `received` | Vượt `status.max-keys` |
| 401 | `UNAUTHORIZED`/`TENANT_CONTEXT_REQUIRED`/`CROSS_PLUGIN_WRITE_SOURCE_REQUIRED` | `{}` | Như §3.1; không dùng fanout |
| 403 | `CROSS_PLUGIN_WRITE_FANOUT_FORBIDDEN`/`_TENANT_MISMATCH`/`_SOURCE_MISMATCH` | `{}` | Như §3.1 |
| 503 | `CROSS_PLUGIN_WRITE_DISABLED`/`_OUTBOX_DISABLED` | `{}` | Feature/outbox tắt |

### 3.3. Hợp đồng target applier (Core → target plugin)

**Phạm vi:** Core dispatcher gọi endpoint nội bộ của target plugin khi không có in-process handler. Đây **không** phải plugin → plugin REST, không phải data proxy: Core chỉ giao command đã có event; target plugin là chủ thể validate/ghi schema của mình. Endpoint **dispatch-only**, không public, không route qua `/api/v1/plugins/runtime/**` hoặc in-process gate; chỉ Core dispatcher gọi với dispatch identity do Core mint. Nguồn/quy tắc đầy đủ tại DES-ARCH §16.4.1/§16.4.2.

**M-10 — xác thực bắt buộc (dispatch-only):**

| Hạng mục | Quy định |
| :--- | :--- |
| Path (**S-35**) | `POST /api/v1/{targetPlugin}/internal-entity-write` là path dành riêng Core dispatcher. Gateway công khai `PluginRuntimeGatewayResource` và `PluginInProcessGateFilter` dùng `PluginInternalCommandPaths.isForbidden(pluginKey, rest)` chặn **mọi** path chứa segment `internal-entity-write` hoặc prefix `internal/entity-write` (kể cả `.`/`..`/double-slash/bad `%XX`) → **403 `PLUGIN_RUNTIME_PATH_FORBIDDEN`**. **Thứ tự bắt buộc trong `PluginInProcessGateFilter`:** chạy `isForbidden()` **TRƯỚC** nhánh asset public (`!rest.startsWith("api/") && !rest.startsWith("internal/")`) để đường không prefix `api/` không lọt qua nhánh `asset=true`; đồng thời `fromServiceToken()` từ chối mọi service JWT có `aud=plugin-dispatch` hoặc `dispatch_scope != null` trên tất cả path runtime khác (`401 UNAUTHORIZED`). |
| Dispatch token (**S-33**) | JWT ký Core do `generatePluginDispatchToken` phát **riêng cho một event** (claim `event_id`), TTL ngắn **`min 30 / max 60` giây** (`openerp.cross-plugin-write.dispatch-token-ttl-seconds` default `30`, max `60` fail-closed lúc startup): `type=PLUGIN_SERVICE`, `sub=core:cross-plugin-dispatcher`, `tenant_id`, `plugin_key=<target>`, `scope=TENANT`, `aud=plugin-dispatch`, `dispatch_scope=CROSS_PLUGIN_WRITE`, `event_id`, `jti`, `exp`. Token data-plane `aud=plugin-data`, token fanout và user Bearer **không** được chấp nhận; replay cùng event_id được chặn bởi inbox idempotency. |
| Target verify | Verify chữ ký bằng public key/JWKS Core (bắt buộc; thiếu cấu hình → fail-closed khi bật endpoint), rồi kiểm `type`, `aud`, `dispatch_scope`, `plugin_key`/path/body, `tenant_id`/header/body, `event_id`, `exp`; user context phải rỗng (`Authorization` user/`X-User-Id` không được dùng). Thiếu/sai → 401 `_TARGET_UNAUTHORIZED` hoặc 403 `_TARGET_DISPATCH_FORBIDDEN`; không ghi inbox/nghiệp vụ. |
| Network | Plugin container không publish port; K8s NetworkPolicy chỉ Core backend vào 8080; ingress không map path; deployment guide/runbook cập nhật. |
| In-process | Không có HTTP: chỉ bean `CrossPluginWriteTargetHandler` do `CrossPluginWriteConsumerService` gọi trong tiến trình Core; gate từ chối path applier cho mọi caller bên ngoài. |

**M-11 — producer/field authorization tại target:** target applier đọc allowlist `cross_plugin_writes` từ manifest của chính plugin (classpath manifest hoặc hằng sinh tự động, build test so khớp `plugin.json`). Envelope phải có entry `(producer, target_entity)`; mọi key trong `record` phải nằm trong `fields[]`; field lạ hoặc `tenant_id` → **403 `CROSS_PLUGIN_WRITE_TARGET_PRODUCER_FORBIDDEN`/`_TARGET_FIELD_FORBIDDEN`**, rollback toàn bộ, không silent-skip, không ghi inbox/nghiệp vụ. Core đã kiểm trước khi enqueue; target kiểm lại là defense-in-depth.

```http
POST /api/v1/employee/internal-entity-write
X-Plugin-Service-Token: <core-minted-dispatch-jwt aud=plugin-dispatch>
X-Tenant-Id: 11111111-1111-4111-8111-111111111111
Content-Type: application/json

{
  "event_version": "1.0",
  "event_id": "b1a2c3d4-1111-4222-8333-944455556666",
  "tenant_id": "11111111-1111-4111-8111-111111111111",
  "producer": "form",
  "target_plugin": "employee",
  "target_entity": "Employee",
  "record": {
    "employee_code": "S21-001",
    "full_name": "Nguyen Van A",
    "work_email": "a.nguyen@example.com"
  },
  "idempotency_key": "form:a1b2c3d4-0000-4000-8000-000000000001",
  "trace_id": "4bf92f3577b34da6a3ce929d0e0e4736"
}
```

| Trường | Kiểu | Bắt buộc | Ghi chú |
| :--- | :--- | :--- | :--- |
| `event_version` | string | Có (mới) | `1.0`; message cũ thiếu field được coi là `1.0` để backward-compatible |
| `event_id` | UUID | Có | Request event id; khóa idempotency target; phải khớp claim `event_id` của dispatch token |
| `tenant_id` | UUID | Có | Phải khớp tenant trong token/`X-Tenant-Id`; lệch → 403 |
| `producer` | string | Có | Plugin key producer; phải có entry `cross_plugin_writes` với target entity; không suy ra từ body/header khác |
| `target_plugin` | string | Có | Phải khớp plugin key của path/token; lệch → 403 |
| `target_entity` | string | Có | Phải đăng ký Entity Registry `storage_type=TENANT`, thuộc target plugin, và có entry `cross_plugin_writes` cho producer |
| `record` | object JSON | Có | Không rỗng; **chỉ field trong allowlist M-11**; không `tenant_id`; không secret; PII theo classification |
| `idempotency_key` | string | Có | `form:<response_id>`; ≤160 ký tự; unique theo tenant |
| `trace_id` | string | Không | W3C trace id (32 hex) nếu có; không chứa PII |

**Response 200 — Single:**

```json
{
  "success": true,
  "code": "CROSS_PLUGIN_WRITE_TARGET_APPLIED",
  "message": "Cross-plugin write applied.",
  "params": {},
  "data": {
    "aggregate_id": "employee-1001"
  }
}
```

**Quy tắc target:**

1. **Dispatch-only auth:** verify chữ ký dispatch token bằng public key/JWKS Core; kiểm `type=PLUGIN_SERVICE`, `aud=plugin-dispatch`, `dispatch_scope=CROSS_PLUGIN_WRITE`, `tenant_id`, `plugin_key`, `event_id`, `exp`; user context phải rỗng. Token data-plane `aud=plugin-data`/fanout/user Bearer → 401/403, không ghi. Endpoint chuyên dụng `internal-entity-write`; nếu tái dùng endpoint `/internal-events`, phải kiểm thêm event type `form.entity.write.requested` và dispatch scope (không khuyến nghị).
2. **M-11 producer/field:** validate entity thuộc plugin mình và `TENANT`; tìm entry `cross_plugin_writes` theo `(producer, target_entity)`; record không rỗng, mọi key nằm trong `fields[]`, không `tenant_id`; không tin `producer`/`tenant` từ body nếu lệch token. Field lạ → 403, rollback, không silent-skip.
3. Idempotency: bảng inbox `plg_<plugin>_cross_plugin_inbox` (`event_id` PK, `tenant_id`, `idempotency_key` unique, `target_entity`, `aggregate_id`, `applied_at`) trong schema target; insert cùng transaction với nghiệp vụ. Duplicate `event_id`/key → trả `aggregate_id` đã lưu, không ghi lại.
4. Ghi schema target trong một transaction; commit rồi mới trả 200. Lỗi nghiệp vụ → error envelope 4xx; lỗi tạm → 5xx để Core retry.
5. Không gọi REST plugin khác; không ghi Core/plugin schema khác; không trả record/dữ liệu nội bộ.
6. Audit local (nếu có) không chứa record/PII quá mức; không log token; audit DENY chỉ ghi producer/field/event id.

**Ánh xạ Core dispatcher:**

| Kết quả target | Settlement |
| :--- | :--- |
| 200 + `aggregate_id` | `form.entity.write.applied` (`aggregate_id`) |
| 409 `CROSS_PLUGIN_WRITE_TARGET_DUPLICATE` + `aggregate_id` | `applied` (duplicate idempotent) |
| 400/403/404/409/422 có error envelope hợp lệ | `form.entity.write.failed` (`error_code` từ envelope) |
| 401 | `failed` `CROSS_PLUGIN_WRITE_TARGET_UNAUTHORIZED` (config; không retry vô hạn) |
| 404/405 không có error envelope của target (endpoint không tồn tại) | `failed` `CROSS_PLUGIN_WRITE_TARGET_UNAVAILABLE` + DLQ; terminal |
| 408/429/5xx/timeout | Retry/backoff; quá max → DLQ + `failed` |

**Lỗi (khuôn mẫu 4):**

| HTTP | `code` | `params` | Ghi chú |
| ---: | :--- | :--- | :--- |
| 400 | `CROSS_PLUGIN_WRITE_TARGET_INVALID` | `field` | Body/record/entity không hợp lệ |
| 401 | `CROSS_PLUGIN_WRITE_TARGET_UNAUTHORIZED` | `{}` | Token thiếu/sai/hết hạn/sai chữ ký/type |
| 403 | `CROSS_PLUGIN_WRITE_TARGET_DISPATCH_FORBIDDEN` | `{}` | Token đúng type nhưng sai `aud`/`dispatch_scope`/tenant/target/event hoặc có user context |
| 403 | `CROSS_PLUGIN_WRITE_TARGET_ENTITY_FORBIDDEN` | `target_entity` | Entity không thuộc plugin/không TENANT |
| 403 | `CROSS_PLUGIN_WRITE_TARGET_PRODUCER_FORBIDDEN` | `producer`, `target_entity` | Producer không có entry `cross_plugin_writes` |
| 403 | `CROSS_PLUGIN_WRITE_TARGET_FIELD_FORBIDDEN` | `field` | Field ngoài allowlist/`tenant_id` |
| 403 | `CROSS_PLUGIN_WRITE_TARGET_TENANT_MISMATCH` | `{}` | Tenant body/token/header lệch |
| 409 | `CROSS_PLUGIN_WRITE_TARGET_DUPLICATE` | `event_id` | Có thể trả 200 + aggregate thay vì 409; nếu 409, Core coi duplicate thành công |
| 422 | `CROSS_PLUGIN_WRITE_TARGET_APPLY_FAILED` | `reason_code` | Lỗi nghiệp vụ; không retry |
| 500/503 | `CROSS_PLUGIN_WRITE_TARGET_UNAVAILABLE` | `{}` | Lỗi tạm; Core retry |

- Không hardcode tiếng Việt trong `message`/`errors`; `errors[]` theo khuôn mẫu 4.
- Endpoint chỉ chấp nhận dispatch token; không nhận fanout token/user token/data-plane token. Có `X-Plugin-Fanout-Token` khác rỗng hoặc `Authorization` user → 403, không ghi.
- Không gắn `@RequirePermission` người dùng; endpoint dispatch-only chỉ Core gọi; tenant/plugin/event lấy từ dispatch token; nếu thiếu tenant/token → 401/403 fail-closed. Gateway/in-process gate chặn path này từ bên ngoài (403 `PLUGIN_RUNTIME_PATH_FORBIDDEN`).

**Legacy target endpoint cho rollback `PROXY` (`S-30`, `CONF-S21-001` 1.3 A3):**

- Trong giai đoạn P1–P3 khi `openerp.plugin.data.entity-write-proxy-retired=false`, Core `InternalEntityWriteProxyResource` (`POST /api/v1/internal/entity-write/{pluginId}`) forward tới `POST /api/v1/internal/entity-write` trên plugin đích (`employee`, `catalog`) với payload `{ "entity_name": "...", "record": { ... }, "idempotency_key": "..." }`.
- Plugin đích phải cài đặt handler legacy này (chỉ kích hoạt khi `entity-write-proxy-retired=false`, dùng chung `plg_<plugin>_cross_plugin_inbox` `(tenant_id, idempotency_key)` để đảm bảo idempotent giữa `PROXY` và `OUTBOX` và chạy validator allowlist M-11) để drill `T21-08` chạy thông suốt.
- Khi `entity-write-proxy-retired=true` (sau P4), cả Core proxy và endpoint legacy trên target trả `410 ENTITY_WRITE_PROXY_RETIRED` trước khi xóa code. Đường gateway công khai/in-process gate luôn từ chối `internal/entity-write` (`403 PLUGIN_RUNTIME_PATH_FORBIDDEN`).

### 3.4. Event envelope `form.entity.write.*`

Envelope dùng cho outbox/Kafka/consumer và target applier; key snake_case; `event_version` hiện hành `1.0`.

| Field | requested | applied | failed | Ghi chú |
| :--- | :---: | :---: | :---: | :--- |
| `event_version` | Có | Có | Có | `1.0`; thiếu = `1.0` (legacy) |
| `event_id` | Có | Không | Không | Request event id; cũng là outbox row id/Kafka header |
| `request_event_id` | Không | Có | Có | Trỏ về request |
| `tenant_id` | Có | Có | Có | Tenant đã xác thực; không từ client |
| `producer` | Có | Không | Không | `form` |
| `target_plugin` | Có | Có | Có | Plugin đích |
| `target_entity` | Có | Có | Có | Entity registry name |
| `record` | Có | Không | Không | Chỉ mapped fields; PII; không log |
| `idempotency_key` | Có | Có | Có | `form:<response_id>`; globally unique; ≤160 |
| `trace_id` | Không | Không | Không | Optional; header `traceparent` mang trace |
| `aggregate_id` | Không | Có | Không | Target trả |
| `error_code` | Không | Không | Có | Mã chuẩn hóa; không text i18n |

**Requested — ví dụ:**

```json
{
  "event_version": "1.0",
  "event_id": "b1a2c3d4-1111-4222-8333-944455556666",
  "tenant_id": "11111111-1111-4111-8111-111111111111",
  "producer": "form",
  "target_plugin": "employee",
  "target_entity": "Employee",
  "record": {
    "employee_code": "S21-001",
    "full_name": "Nguyen Van A",
    "work_email": "a.nguyen@example.com"
  },
  "idempotency_key": "form:a1b2c3d4-0000-4000-8000-000000000001",
  "trace_id": "4bf92f3577b34da6a3ce929d0e0e4736"
}
```

**Applied — ví dụ:**

```json
{
  "event_version": "1.0",
  "request_event_id": "b1a2c3d4-1111-4222-8333-944455556666",
  "tenant_id": "11111111-1111-4111-8111-111111111111",
  "target_plugin": "employee",
  "target_entity": "Employee",
  "aggregate_id": "employee-1001",
  "idempotency_key": "form:a1b2c3d4-0000-4000-8000-000000000001"
}
```

**Failed — ví dụ:**

```json
{
  "event_version": "1.0",
  "request_event_id": "b1a2c3d4-1111-4222-8333-944455556666",
  "tenant_id": "11111111-1111-4111-8111-111111111111",
  "target_plugin": "employee",
  "target_entity": "Employee",
  "error_code": "CROSS_PLUGIN_WRITE_TARGET_APPLY_FAILED",
  "idempotency_key": "form:a1b2c3d4-0000-4000-8000-000000000001"
}
```

**Kafka headers (outbox relay):** `event_id`, `event_type`, `tenant_id`, `idempotency_key`, `trace_id`, `traceparent`, `dlq_reason` (chỉ DLQ). Consumer checkpoint dùng `(consumer_group, event_id)`; duplicate suppression theo `event_id`.

`CrossPluginWritePayloadKey` cần thêm `EVENT_VERSION` (wire `event_version`) và dùng cho cả 3 payload; parser coi thiếu field là `1.0` để đọc message cũ. Không string literal cho key; `trace_id` giữ wire `trace_id`, không đổi thành `trace`. Response DTO/status dùng `ResponseKey`, không trộn enum payload.

**PII/secret:** `record` có thể chứa PII theo mapping; không đưa `record`/`answers` vào log, audit `detail`, metric, error message hay DLQ reason. `idempotency_key` không phải secret; token/secret không nằm trong payload. Retention outbox/Kafka theo `status.retention-hours` và policy dữ liệu; xem DES-DB §10.8 (S-32) cho kiểm soát at-rest/role/purge.

**M-11:** `record` chỉ được chứa field trong `cross_plugin_writes.fields[]` của target manifest cho `(producer, target_entity)`; `producer` là plugin key từ JWT lúc enqueue, không do client tự khai; target applier từ chối field lạ. `event_version` giữ `1.0`; không thêm field dispatch vào payload (dispatch claims nằm trong token/header, không trong envelope).

## 4. Endpoint 1 — Cấp connection

### 4.1. Request

```http
POST /api/v1/internal/plugin-db/attendance/connections
Authorization: Bearer <plugin-service-token>
Content-Type: application/json
X-Plugin-DB-Contract: 1.0
Idempotency-Key: 7f3c2a9e-1b2d-4c5e-9f00-123456789abc
```

```json
{
  "contract_version": "1.0",
  "purpose": "READ_WRITE"
}
```

| Trường | Kiểu | Bắt buộc | Ghi chú |
| :--- | :--- | :--- | :--- |
| `contract_version` | string | Có | `1.0`; lệch → 400 `PLUGIN_DB_CONTRACT_UNSUPPORTED`. |
| `purpose` | enum `READ_WRITE`/`READ_ONLY` | Không, mặc định `READ_WRITE` | `READ_ONLY` là gợi ý cho SDK; role vẫn có DML, **không** dùng `purpose` làm ranh giới bảo mật. |
| `Idempotency-Key` header | string UUID | Không | Cùng key + cùng tenant/plugin/body trong 5 phút trả cùng credential nếu secret store đọc lại được; khác body hoặc không đọc lại được → 409 `PLUGIN_DB_IDEMPOTENCY_CONFLICT`. |

### 4.2. Response 200 — Single

```json
{
  "success": true,
  "code": "PLUGIN_DB_CONNECTION_ISSUED",
  "message": "Database connection issued.",
  "params": {},
  "data": {
    "contract_version": "1.0",
    "credential_id": "3f6b0d1e-8a2c-4f7b-9d10-5e6f7a8b9c0d",
    "tenant_id": "11111111-1111-4111-8111-111111111111",
    "plugin_key": "attendance",
    "schema": "tenant_11111111_attendance",
    "role": "pdb_11111111_1a2b3c4d_g0000003",
    "generation": 3,
    "settings_status": "APPLIED",
    "expires_at": "2026-12-08T10:15:00Z",
    "primary": {
      "host": "postgres.internal",
      "port": 5432,
      "database": "openerp",
      "sslmode": "verify-full",
      "username": "pdb_11111111_1a2b3c4d_g0000003",
      "password": "<secret>",
      "options": "application_name=openerp:11111111:attendance"
    },
    "replica": {
      "host": "postgres-replica.internal",
      "port": 5432,
      "database": "openerp",
      "sslmode": "verify-full",
      "username": "pdb_11111111_1a2b3c4d_g0000003",
      "password": "<secret>",
      "options": "application_name=openerp:11111111:attendance"
    },
    "session": {
      "search_path": "tenant_11111111_attendance, pg_catalog",
      "statement_timeout_ms": 3000,
      "idle_in_transaction_timeout_ms": 10000,
      "lock_timeout_ms": 2000,
      "application_name": "openerp:11111111:attendance"
    },
    "limits": {
      "max_pool_size": 5,
      "max_rows": 1000,
      "read_after_write_window_ms": 2000
    }
  }
}
```

**Headers bắt buộc:**

```http
Cache-Control: no-store
Pragma: no-cache
X-Content-Type-Options: nosniff
```

**Quy tắc:**

- `password` là secret một lần; không log; không cache ngoài process plugin; không gửi lại trong response khác.
- `replica` có thể `null`; `primary` luôn có.
- `role` phải khớp `username`; SDK validate.
- `schema`/`role`/`tenant_id` do Core sinh; plugin không gửi.
- `settings_status` chỉ trả khi `APPLIED` (role đã `LOGIN`); nếu `PENDING_DBA` Core trả lỗi `PLUGIN_DB_LOG_SETTINGS_PENDING` thay vì descriptor (M-02).

### 4.3. Lỗi

| HTTP | `code` | `params` | Retry |
| ---: | :--- | :--- | :--- |
| 400 | `PLUGIN_DB_CONTRACT_UNSUPPORTED` | `supported`: `["1.0"]`, `received` | Không |
| 400 | `PLUGIN_DB_REQUEST_INVALID` | `field` | Không |
| 401 | `PLUGIN_DB_SERVICE_TOKEN_REQUIRED` | `{}` | Không |
| 401 | `PLUGIN_DB_SERVICE_TOKEN_INVALID` | `reason` | Không |
| 401 | `PLUGIN_DB_MTLS_REQUIRED` | `{}` | Không |
| 403 | `PLUGIN_DB_PLUGIN_KEY_MISMATCH` | `plugin_key` | Không |
| 403 | `PLUGIN_DB_PLUGIN_NOT_ACTIVE` | `plugin_key`, `status` | Không |
| 403 | `PLUGIN_DB_POLICY_DENIED` | `policy_id` | Không |
| 409 | `PLUGIN_DB_IDEMPOTENCY_CONFLICT` | `idempotency_key` | Không |
| 409 | `PLUGIN_DB_ROTATION_IN_PROGRESS` | `credential_id` | Có, sau `retry_after` |
| 429 | `PLUGIN_DB_QUOTA_EXCEEDED` | `quota`, `current`, `retry_after` | Có |
| 429 | `PLUGIN_DB_RATE_LIMITED` | `retry_after` | Có |
| 503 | `PLUGIN_DB_SECRET_UNAVAILABLE` | `provider` | Có |
| 503 | `PLUGIN_DB_CONNECTION_UNAVAILABLE` | `database` | Có |
| 503 | `PLUGIN_DB_LOG_SETTINGS_PENDING` | `role`, `settings_deadline` | Có, sau DBA settings |
| 503 | `PLUGIN_DB_PROVISIONER_NOT_READY` | `role` | Không (ops fix) |
| 503 | `PLUGIN_DB_TIMEOUT` | `timeout_ms` | Có |
| 500 | `PLUGIN_DB_INTERNAL_ERROR` | `trace_id` | Có |

**Error envelope mẫu:**

```json
{
  "success": false,
  "code": "PLUGIN_DB_PLUGIN_NOT_ACTIVE",
  "message": "Plugin is not active for this tenant.",
  "params": {
    "plugin_key": "attendance",
    "status": "DISABLED"
  },
  "errors": [
    {
      "field": null,
      "code": "PLUGIN_DB_PLUGIN_NOT_ACTIVE",
      "params": {
        "plugin_key": "attendance",
        "status": "DISABLED"
      }
    }
  ],
  "timestamp": "2026-12-08T09:45:00Z"
}
```

- Không hardcode tiếng Việt trong `message`/`errors`.
- `timestamp` ISO 8601 UTC.

## 5. Endpoint 2 — Thu hồi credential

```http
DELETE /api/v1/internal/plugin-db/attendance/connections/3f6b0d1e-8a2c-4f7b-9d10-5e6f7a8b9c0d
Authorization: Bearer <plugin-service-token>
Content-Type: application/json
```

```json
{
  "reason": "PLUGIN_SHUTDOWN"
}
```

**Response 200 — Single:**

```json
{
  "success": true,
  "code": "PLUGIN_DB_CONNECTION_REVOKED",
  "message": "Database credential revoked.",
  "params": {},
  "data": {
    "credential_id": "3f6b0d1e-8a2c-4f7b-9d10-5e6f7a8b9c0d",
    "tenant_id": "11111111-1111-4111-8111-111111111111",
    "plugin_key": "attendance",
    "revoked_at": "2026-12-08T09:50:00Z",
    "revoke_reason": "PLUGIN_SHUTDOWN"
  }
}
```

**Lỗi:** 401/403 như trên; 404 `PLUGIN_DB_CREDENTIAL_NOT_FOUND`; 409 `PLUGIN_DB_CREDENTIAL_CONFLICT` nếu credential không thuộc plugin/tenant.

## 6. Endpoint 3 — Danh sách credential (platform)

```http
GET /api/v1/platform/plugins/attendance/db-credentials?tenant_id=11111111-1111-4111-8111-111111111111&status=ACTIVE&page=0&size=20&sort=expires_at,asc
Authorization: Bearer <platform-jwt>
```

**Response 200 — Paginated:**

```json
{
  "success": true,
  "code": "PLUGIN_DB_CREDENTIAL_LIST_SUCCESS",
  "message": "Database credentials retrieved.",
  "params": {},
  "data": {
    "items": [
      {
        "credential_id": "3f6b0d1e-8a2c-4f7b-9d10-5e6f7a8b9c0d",
        "tenant_id": "11111111-1111-4111-8111-111111111111",
        "plugin_key": "attendance",
        "role": "pdb_11111111_1a2b3c4d_g0000003",
        "schema": "tenant_11111111_attendance",
        "generation": 3,
        "status": "ACTIVE",
        "issued_at": "2026-12-08T09:00:00Z",
        "expires_at": "2026-12-08T10:15:00Z",
        "last_used_at": "2026-12-08T09:44:12Z",
        "revoked_at": null,
        "revoke_reason": null
      }
    ],
    "page": 0,
    "size": 20,
    "total_items": 1,
    "total_pages": 1
  }
}
```

- Không trả password/secret/ciphertext.
- `items` bắt buộc; cấm `content`/`records`/`total_elements`.
- Filter/sort/page phải đồng bộ URL nếu có UI; hiện API-only.

## 7. Endpoint 4/5 — Rotation/revoke thủ công

### 7.1. Rotate

```http
POST /api/v1/platform/plugins/attendance/tenants/11111111-1111-4111-8111-111111111111/db-credentials/rotate
Authorization: Bearer <platform-jwt>
Content-Type: application/json
```

```json
{
  "reason": "SCHEDULED_ROTATION"
}
```

**Response 200 — Single:**

```json
{
  "success": true,
  "code": "PLUGIN_DB_CREDENTIAL_ROTATED",
  "message": "Database credential rotated.",
  "params": {},
  "data": {
    "credential_id": "9a8b7c6d-5e4f-4a3b-8c2d-1e0f9a8b7c6d",
    "tenant_id": "11111111-1111-4111-8111-111111111111",
    "plugin_key": "attendance",
    "generation": 4,
    "previous_credential_id": "3f6b0d1e-8a2c-4f7b-9d10-5e6f7a8b9c0d",
    "expires_at": "2026-12-08T10:30:00Z",
    "grace_until": "2026-12-08T10:05:00Z"
  }
}
```

**Lỗi:** 404 credential/tenant; 409 rotation in progress; 503 secret/db; 429 quota.

### 7.2. Revoke

```http
POST /api/v1/platform/plugins/attendance/tenants/11111111-1111-4111-8111-111111111111/db-credentials/revoke
Authorization: Bearer <platform-jwt>
Content-Type: application/json
```

```json
{
  "reason": "SECURITY_INCIDENT",
  "credential_id": "3f6b0d1e-8a2c-4f7b-9d10-5e6f7a8b9c0d"
}
```

**Response 200 — Single:**

```json
{
  "success": true,
  "code": "PLUGIN_DB_CREDENTIAL_REVOKED",
  "message": "Database credential revoked.",
  "params": {},
  "data": {
    "credential_id": "3f6b0d1e-8a2c-4f7b-9d10-5e6f7a8b9c0d",
    "tenant_id": "11111111-1111-4111-8111-111111111111",
    "plugin_key": "attendance",
    "revoked_at": "2026-12-08T09:55:00Z",
    "revoke_reason": "SECURITY_INCIDENT"
  }
}
```

## 8. Endpoint 6 — Đổi `data_access_mode`

```http
POST /api/v1/platform/plugins/attendance/tenants/11111111-1111-4111-8111-111111111111/data-access-mode
Authorization: Bearer <platform-jwt>
Content-Type: application/json
```

```json
{
  "mode": "DIRECT",
  "reason": "ROLLOUT_PHASE_3"
}
```

**Preflight & auth bắt buộc:**

1. Caller phải có vai trò `PlatformAdminRole.SUPER_ADMIN` (`requireWriteRole`, thiếu → `403 PLATFORM_ACCESS_DENIED`); ghi audit `PluginDbCredentialAction.MODE_CHANGE` (không dùng string literal) vào `core_meta.plugin_db_audit`.
2. `pluginKey` phải tồn tại trong catalog (thiếu → `404 PLUGIN_NOT_FOUND`, `params.plugin_key`).
3. Plugin manifest hỗ trợ `DIRECT` (`database.access=DIRECT`).
4. Contract view/cross-plugin grant đủ.
5. Credential cấp được; ledger `ACTIVE`.
6. Không có migration/rotation đang chạy.
7. Nếu `SHADOW_READ`, gateway còn khả dụng.

**Response 200 — Single:**

```json
{
  "success": true,
  "code": "PLUGIN_DB_MODE_UPDATED",
  "message": "Plugin data access mode updated.",
  "params": {},
  "data": {
    "tenant_id": "11111111-1111-4111-8111-111111111111",
    "plugin_key": "attendance",
    "mode": "DIRECT",
    "previous_mode": "GATEWAY",
    "updated_at": "2026-12-08T09:56:00Z",
    "updated_by": "platform-admin@example.com"
  }
}
```

**Lỗi:** 400 `PLUGIN_DB_MODE_INVALID`; 403 `PLATFORM_ACCESS_DENIED`; 404 `PLUGIN_NOT_FOUND`; 409 `PLUGIN_DB_PREFLIGHT_FAILED`/`PLUGIN_DB_MODE_CONFLICT`.

## 9. Endpoint 7 — Trạng thái tenant

```http
GET /api/v1/tenant/plugins/attendance/database
Authorization: Bearer <tenant-jwt>
```

**Response 200 — Single:**

```json
{
  "success": true,
  "code": "PLUGIN_DB_STATUS_SUCCESS",
  "message": "Plugin database status retrieved.",
  "params": {},
  "data": {
    "tenant_id": "11111111-1111-4111-8111-111111111111",
    "plugin_key": "attendance",
    "mode": "DIRECT",
    "credential_status": "ACTIVE",
    "settings_status": "APPLIED",
    "role": "pdb_11111111_1a2b3c4d_g0000003",
    "generation": 3,
    "expires_at": "2026-12-08T10:15:00Z",
    "health": {
      "status": "UP",
      "reported_at": "2026-12-08T09:56:30Z",
      "stale_after": "2026-12-08T09:59:30Z",
      "stale": false
    },
    "backup": {
      "last_backup_id": "88888888-2222-4333-8444-999999999999",
      "last_backup_at": "2026-12-08T04:00:00Z",
      "last_backup_status": "VERIFIED",
      "backup_age_hours": 5.9,
      "last_restore_drill_at": "2026-12-01T03:00:00Z",
      "restore_drill_status": "VERIFIED"
    },
    "last_checked_at": "2026-12-08T09:56:30Z",
    "last_error_code": null
  }
}
```

- Không trả password/host/port/location/`secret_ref`. Schema JSON đồng bộ trực tiếp với DTO `PluginDbConnectionStatus`, `PluginDbHealthSummary` (`health`: object gồm `status` `UP|DEGRADED|DOWN|UNKNOWN`, `reported_at`, `stale_after`, `stale`) và `PluginDbBackupSummary` (`backup`: nullable khi chưa có backup).
- `credential_status`: `ACTIVE|ROTATING|REVOKED|EXPIRED`.
- Nếu chưa có health report, trả `health.status=UNKNOWN`, `reported_at=null`, `stale_after=null`, `stale=true`; không bịa trạng thái.

## 10. API backup proof (Q13)

### 10.1. Xác thực và nguyên tắc

- Internal endpoint dùng plugin service token `type=PLUGIN_SERVICE`, `aud=plugin-db`, claim `plugin_key`, `tenant_id`, `scope=TENANT`; mTLS ở SaaS; tenant từ token, không từ body.
- Chỉ plugin runtime của `(tenant, plugin)` được mở/complete run; operator/platform không được tạo proof thay plugin. Platform chỉ đọc metadata/audit.
- Response chứa `upload_credential`/`decryption_key` phải `Cache-Control: no-store`, `Pragma: no-cache`; không log/trace; DTO redacted.
- Core là writer duy nhất của `plugin_db_backup`; plugin không có quyền DB ghi metadata.
- **M-07:** Core verifier HEAD artifact/manifest, đối chiếu checksum/size/key trước khi set `VERIFIED`; proof gate dùng attestation/token nội bộ (mục 10.6), **không** có endpoint cấp token cho plugin. API runtime **Not Run** ở 0.6; QA bước 08 test.

### 10.2. `POST /api/v1/internal/plugin-db/{pluginKey}/backup-runs`

```json
{
  "contract_version": "1.0",
  "reason": "SCHEDULED"
}
```

**Response 200 — Single:**

```json
{
  "success": true,
  "code": "PLUGIN_DB_BACKUP_RUN_STARTED",
  "message": "Backup run started.",
  "params": {},
  "data": {
    "backup_run_id": "b1a2c3d4-1111-4222-8333-944455556666",
    "backup_id": "b1a2c3d4-1111-4222-8333-944455556666",
    "tenant_id": "11111111-1111-4111-8111-111111111111",
    "plugin_key": "attendance",
    "schema": "tenant_11111111_attendance",
    "scope": "SCHEMA",
    "format": "PG_DUMP_CUSTOM",
    "compression": "ZSTD",
    "encryption": "AGE_X25519",
    "key_id": "backup-key-attendance-v1",
    "public_key": "<age-public-key>",
    "role": "pbk_11111111_1a2b3c4d_r0000001",
    "connection": {
      "host": "postgres.internal",
      "port": 5432,
      "database": "openerp",
      "sslmode": "verify-full",
      "username": "pbk_11111111_1a2b3c4d_r0000001",
      "password": "<one-time-secret>",
      "options": "application_name=openerp-backup:11111111:attendance:r0000001"
    },
    "storage": {
      "provider": "S3",
      "location_uri": "s3://openerp-plugin-backups/11111111-1111-4111-8111-111111111111/attendance/b1a2c3d4-1111-4222-8333-944455556666/",
      "upload_credential": "<one-time-scoped-secret>"
    },
    "schema_fingerprint": "<sha256-hex-64>",
    "deadline_at": "2026-12-08T11:00:00Z",
    "retention_until": "2027-01-07T11:00:00Z"
  }
}
```

- `upload_credential` là secret một lần, scoped create-only vào prefix; hết deadline vô hiệu.
- `connection.password` là secret một lần cho `pbk_*`; `Cache-Control: no-store`; không log/trace; hết deadline role hết hiệu lực.
- `public_key` chỉ là public key; private key không rời Core.
- `schema_fingerprint` do Core tính; plugin phải gửi lại đúng khi complete; lệch → fail.

### 10.3. `POST /api/v1/internal/plugin-db/{pluginKey}/backup-runs/{backupRunId}/complete`

```json
{
  "artifact_sha256": "<sha256-hex-64>",
  "manifest_sha256": "<sha256-hex-64>",
  "artifact_size_bytes": 104857600,
  "taken_at": "2026-12-08T10:02:00Z",
  "schema_fingerprint": "<sha256-hex-64>",
  "table_count": 42,
  "tool": "pg_dump",
  "tool_version": "16.4",
  "pg_version": "16.4"
}
```

**Response 200 — Single:**

```json
{
  "success": true,
  "code": "PLUGIN_DB_BACKUP_PROOF_RECORDED",
  "message": "Backup proof recorded.",
  "params": {},
  "data": {
    "backup_run_id": "b1a2c3d4-1111-4222-8333-944455556666",
    "backup_id": "b1a2c3d4-1111-4222-8333-944455556666",
    "status": "RUNNING",
    "verification": "PENDING",
    "retention_until": "2027-01-07T11:00:00Z"
  }
}
```

- Core verify đồng bộ hoặc async; chỉ `status=VERIFIED` **sau khi HEAD artifact/manifest, checksum/size, `key_id` `ACTIVE`** mới dùng được cho proof gate. Response `RUNNING`/`VERIFIED`/`FAILED`; nếu async, platform `GET db-backups` hiển thị kết quả sau.
- `checksum` sai/không khớp `artifact_size_bytes`/location ngoài prefix/fingerprint lệch/key không tồn tại → `PLUGIN_DB_BACKUP_VERIFY_FAILED` (400/409) hoặc `PLUGIN_DB_BACKUP_KEY_UNAVAILABLE`, status `FAILED`, audit. **M-07:** metadata không tự được tin; verifier HEAD thật.
- Không trả nội dung dump; không trả storage credential.

### 10.4. `POST .../backup-runs/{backupRunId}/fail`

```json
{
  "error_code": "PLUGIN_DB_BACKUP_TIMEOUT",
  "retryable": true
}
```

**Response 200 — Single:** `code=PLUGIN_DB_BACKUP_RUN_FAILED`, `data.status=FAILED`, `error_code`; audit `BACKUP_FAILED`; alert.

### 10.5. Lỗi backup

| HTTP | `code` | `params` |
| ---: | :--- | :--- |
| 400 | `PLUGIN_DB_BACKUP_REQUEST_INVALID` | `field` |
| 403 | `PLUGIN_DB_BACKUP_SCOPE_MISMATCH` | `tenant_id`, `plugin_key`, `schema` |
| 404 | `PLUGIN_DB_BACKUP_RUN_NOT_FOUND` | `backup_run_id` |
| 409 | `PLUGIN_DB_BACKUP_ALREADY_COMPLETED` | `backup_run_id`, `status` |
| 409 | `PLUGIN_DB_BACKUP_DEADLINE_EXCEEDED` | `deadline_at` |
| 409 | `PLUGIN_DB_BACKUP_LOCATION_INVALID` | `location_uri` |
| 409 | `PLUGIN_DB_BACKUP_RETENTION_INVALID` | `retention_until` |
| 422 | `PLUGIN_DB_BACKUP_VERIFY_FAILED` | `reason`, `backup_id` |
| 503 | `PLUGIN_DB_BACKUP_STORAGE_UNAVAILABLE` | `provider` |
| 503 | `PLUGIN_DB_BACKUP_KEY_UNAVAILABLE` | `key_id` |
| 503 | `PLUGIN_DB_BACKUP_ROLE_UNAVAILABLE` | `schema` |

### 10.6. Proof attestation nội bộ (M-07, không HTTP)

**Không có endpoint REST cấp proof token cho plugin.** Migration/lifecycle chạy trong Core; `PluginDbBackupProofService` là CDI nội bộ, dùng `SET LOCAL ROLE openerp_verifier` và gọi `core_meta.op_issue_backup_proof_attestation`. Nếu sau này tách process, phải tạo endpoint nội bộ **chỉ Core service identity** (không dùng plugin service token) và giữ `no-store`; chưa có trong Sprint 21.

| Trường nội bộ | Giá trị |
| :--- | :--- |
| Input | `backup_id`, `operation` (`DROP_SCHEMA`/`ALTER_SCHEMA`/`UNINSTALL`/`MIGRATION_DESTRUCTIVE`), `token_hash` (SHA-256 hex), `storage_etag`/`storage_version_id`, `verification_method` (`STORAGE_HEAD_SHA256`/`STORAGE_DIGEST_HEAD`), `checked_at`, `ttl_seconds` (60–900, mặc định 300), `issued_by`, `trace_id`. |
| Verifier kiểm trước | Backup `VERIFIED`/`RESTORED`, scope/freshness/retention, `schema_fingerprint` hiện tại; HEAD artifact+manifest/size; checksum/digest; `key_id` `ACTIVE`; token hash format. |
| Output nội bộ | `attestation_id`, token thô 256-bit (chỉ bộ nhớ caller; **không** log/response/DB). |
| Gate | `op_assert_backup_proof(tenant, plugin, schema, operation, token)`; token một lần, TTL, đúng scope; consume trong transaction DDL. |
| Lỗi | `PLUGIN_DB_BACKUP_PROOF_TOKEN_REQUIRED`/`_TOKEN_CONSUMED`/`_TOKEN_EXPIRED`/`_TOKEN_MISMATCH`/`_CHECKSUM_MISMATCH`/`_UNVERIFIABLE`. |
| Audit | `BACKUP_PROOF_ATTESTED`, `VERIFIER_ROLE_USED`, `BACKUP_PROOF_CHECK`, `BACKUP_PROOF_DENIED`, `BACKUP_PROOF_TOKEN_REJECTED`; không token/secret. |
| Runtime | **Not Run** ở 0.6 (chưa có code); QA bước 08 test; reviewer chỉ static. |

## 11. API restore/drill (Q13)

### 11.1. `POST /api/v1/internal/plugin-db/{pluginKey}/restore-runs`

```json
{
  "backup_id": "b1a2c3d4-1111-4222-8333-944455556666",
  "mode": "DRILL",
  "reason": "SCHEDULED_DRILL"
}
```

**Response 200 — Single:**

```json
{
  "success": true,
  "code": "PLUGIN_DB_RESTORE_RUN_STARTED",
  "message": "Restore run started.",
  "params": {},
  "data": {
    "restore_run_id": "c2b3d4e5-2222-4333-8444-a55566667777",
    "backup_id": "b1a2c3d4-1111-4222-8333-944455556666",
    "tenant_id": "11111111-1111-4111-8111-111111111111",
    "plugin_key": "attendance",
    "mode": "DRILL",
    "restore_strategy": "DRILL_EMPTY_SCHEMA",
    "target_database": "openerp_drill_20261208",
    "target_schema": "tenant_11111111_attendance",
    "target_preprovisioned": true,
    "role": "prs_11111111_1a2b3c4d_r0000001",
    "connection": {
      "host": "postgres.internal",
      "port": 5432,
      "database": "openerp_drill_20261208",
      "sslmode": "verify-full",
      "username": "prs_11111111_1a2b3c4d_r0000001",
      "password": "<one-time-secret>",
      "options": "application_name=openerp-restore:11111111:attendance:r0000001"
    },
    "expires_at": "2026-12-08T11:10:00Z",
    "decryption_key": "<one-time-secret>",
    "location_uri": "s3://openerp-plugin-backups/11111111-1111-4111-8111-111111111111/attendance/b1a2c3d4-1111-4222-8333-944455556666/",
    "schema_fingerprint_before": "<sha256-hex-64>",
    "deadline_at": "2026-12-08T11:00:00Z"
  }
}
```

- `mode=RESTORE`: Core set `tenant_plugins.status='RESTORING'`, revoke/terminate direct credential trước khi trả; `mode=DRILL`: production credential không đổi, target DB drill riêng.
- `decryption_key` chỉ trả một lần; plugin không lưu bền; hết run/expiry key grant bị thu hồi.
- `role` là login tạm `prs_*`; `connection.password` là secret một lần; plugin dùng `pg_restore --role=<schema>_owner` (KHÔNG `SET ROLE` sang role khác) theo DES-DB; `prs_*` phải là member `<schema>_owner` `SET TRUE, INHERIT FALSE`.
- `connection.database` là DB đích (production hoặc drill); `target_database`/`target_schema` chỉ để hiển thị/audit.
- Chỉ backup `VERIFIED`/`RESTORED` còn retention; không restore chéo tenant/plugin.
- **M-06:** Core preflight `target_database` tồn tại (catalog trước `has_database_privilege`), DB/schema owner, `pg_has_role(prs, owner, 'SET')`, toàn bộ object owner `<schema>_owner` (trừ contract view owner `openerp_meta`), legacy owner → `PLUGIN_DB_RESTORE_OWNER_NOT_MIGRATED`, `REVOKE CREATE, CONNECT ON DATABASE ... FROM PUBLIC`, `prs_*` không `CREATE SCHEMA/DATABASE`; sau đó mới cấp `prs_*`. Drill DB/schema **pre-provisioned** (DBA/ops hoặc Core owner có `CREATEDB`), schema drill rỗng; `target_preprovisioned=true`. Thiếu → `PLUGIN_DB_RESTORE_DRILL_UNAVAILABLE`/`_SCHEMA_NOT_READY`/`_OWNER_NOT_MIGRATED`/`_ROLE_UNAVAILABLE`; không cấp role/key.
- **M-06:** `restore_strategy`: `DRILL_EMPTY_SCHEMA` → `pg_restore --role=<schema>_owner --no-owner --no-privileges --schema=<schema> -j 1` (không `--clean`); `RESTORE_IN_PLACE` → Core drop `api_*_v` trước, rồi `pg_restore --role=<schema>_owner --no-owner --no-privileges --schema=<schema> --clean --if-exists -j 1` (schema đã tồn tại; không drop/create schema). `prs_*` không tạo DB/schema; cấm `--clean` thiếu `--schema`; cấm `--no-owner` thiếu `--role`.
- **M-06 post-restore:** response `complete` chỉ `VERIFIED` sau khi Core re-grant ACL (`openerp_meta` source SELECT, `<schema>_app` DML/sequence, consumer contract SELECT), reprovision `api_*_v` owner `openerp_meta`, verify bằng role thật; thiếu → `PLUGIN_DB_RESTORE_VERIFY_FAILED`/`DEGRADED`. `--no-privileges` làm mất grant nên bước này bắt buộc.
- **M-07:** proof token không trả qua API này/không có endpoint công khai; attestation nội bộ tại §10.6. API runtime **Not Run**; QA bước 08 test.

### 11.2. `POST .../restore-runs/{restoreRunId}/complete`

```json
{
  "status": "SUCCEEDED",
  "restored_at": "2026-12-08T10:22:00Z",
  "schema_fingerprint_after": "<sha256-hex-64>",
  "table_count": 42,
  "error_code": null
}
```

**Response 200 — Single:**

```json
{
  "success": true,
  "code": "PLUGIN_DB_RESTORE_VERIFIED",
  "message": "Restore verified.",
  "params": {},
  "data": {
    "restore_run_id": "c2b3d4e5-2222-4333-8444-a55566667777",
    "backup_id": "b1a2c3d4-1111-4222-8333-944455556666",
    "mode": "DRILL",
    "status": "VERIFIED",
    "credential_reissued": false,
    "plugin_status": "ACTIVE"
  }
}
```

- Core chạy `PluginSchemaVerifier`/Entity Registry; **re-grant ACL** (vì `--no-privileges`): `openerp_meta` source SELECT, `<schema>_app` DML/sequence, consumer contract SELECT; reprovision contract view `api_*_v`/grant nếu producer có contract; verify `has_table_privilege` + `SELECT count(*)`; production restore reissue credential và set `ACTIVE`; drill trả `credential_reissued=false` và drop drill DB/role. Thiếu grant/reprovision → `PLUGIN_DB_RESTORE_VERIFY_FAILED`/`DEGRADED`, không `ACTIVE`. **S-26:** audit `RESTORE_CONTRACT_VIEW_DROP` (trước restore) / `RESTORE_CONTRACT_VIEW_REPROVISION` (sau restore) / `RESTORE_CONTRACT_VIEW_REPROVISION_SKIPPED` (restore fail sau drop view); action first-class trong CHECK/enum, `varchar(64)`; `detail` chứa `view_name`/`contract_name`/`backup_id`/`restore_run_id` và `error_code` gốc khi skip, không chứa SQL/secret.
- `status=FAILED`: Core set `RESTORE_FAILED`/`DEGRADED`, không activate, giữ backup; nếu `api_*_v` đã bị drop trước restore thì **không** reprovision trên schema partial (consumer fail-closed), retry/rollback theo runbook; audit `RESTORE_FAILED` + `RESTORE_CONTRACT_VIEW_REPROVISION_SKIPPED` (S-26)/alert.
- Không trả dump; không trả secret; không trả password credential.

### 11.3. Lỗi restore

| HTTP | `code` | `params` |
| ---: | :--- | :--- |
| 400 | `PLUGIN_DB_RESTORE_REQUEST_INVALID` | `field` |
| 404 | `PLUGIN_DB_RESTORE_SOURCE_NOT_FOUND` | `backup_id` |
| 409 | `PLUGIN_DB_RESTORE_SOURCE_INVALID` | `backup_id`, `status` |
| 409 | `PLUGIN_DB_RESTORE_SOURCE_EXPIRED` | `retention_until` |
| 409 | `PLUGIN_DB_RESTORE_ACTIVE_WRITERS` | `mode` |
| 409 | `PLUGIN_DB_RESTORE_ALREADY_COMPLETED` | `restore_run_id`, `status` |
| 503 | `PLUGIN_DB_RESTORE_DRILL_UNAVAILABLE` | `target_database` |
| 503 | `PLUGIN_DB_RESTORE_SCHEMA_NOT_READY` | `target_schema` |
| 409 | `PLUGIN_DB_RESTORE_OWNER_NOT_MIGRATED` | `target_schema` |
| 503 | `PLUGIN_DB_RESTORE_ROLE_UNAVAILABLE` | `schema` |
| 503 | `PLUGIN_DB_RESTORE_KEY_UNAVAILABLE` | `key_id` |
| 422 | `PLUGIN_DB_RESTORE_VERIFY_FAILED` | `reason` |

- `PLUGIN_DB_RESTORE_SCHEMA_NOT_READY` bao gồm schema không tồn tại, schema drill không rỗng, hoặc contract view `api_*_v` không thuộc `openerp_meta` (preflight).
- `PLUGIN_DB_RESTORE_OWNER_NOT_MIGRATED` khi schema owner hoặc bất kỳ object nghiệp vụ (bảng/sequence/index/function) không thuộc `<schema>_owner`; `params.target_schema`; `detail` không chứa SQL/tên dữ liệu nhạy cảm.
- `PLUGIN_DB_RESTORE_ROLE_UNAVAILABLE` khi `prs_*` thiếu membership `SET TRUE`, thiếu `CONNECT`, hoặc role settings chưa `APPLIED`.
- `PLUGIN_DB_RESTORE_VERIFY_FAILED` khi post-restore grant/reprovision contract view/Entity Registry fail; plugin giữ `RESTORING`/`DEGRADED`, backup giữ.

## 12. API health (Q13)

### 12.1. `PUT /api/v1/internal/plugin-db/{pluginKey}/health`

```json
{
  "status": "UP",
  "mode": "DIRECT",
  "db_reachable": true,
  "pool_active": 2,
  "pool_max": 5,
  "last_query_at": "2026-12-08T10:25:00Z",
  "last_error_code": null,
  "last_backup_id": "b1a2c3d4-1111-4222-8333-944455556666",
  "last_backup_at": "2026-12-08T10:02:00Z",
  "last_backup_status": "VERIFIED",
  "backup_age_hours": 0.4,
  "last_restore_drill_at": "2026-12-08T10:22:00Z",
  "restore_drill_status": "PASS",
  "schema_fingerprint": "<sha256-hex-64>",
  "checked_at": "2026-12-08T10:25:00Z"
}
```

**Response 200 — Single:**

```json
{
  "success": true,
  "code": "PLUGIN_DB_HEALTH_RECORDED",
  "message": "Health recorded.",
  "params": {},
  "data": {
    "tenant_id": "11111111-1111-4111-8111-111111111111",
    "plugin_key": "attendance",
    "status": "UP",
    "reported_at": "2026-12-08T10:25:01Z",
    "stale_after": "2026-12-08T10:28:01Z"
  }
}
```

- Tenant lấy từ token; body không có `tenant_id`; report tenant A không ghi tenant B.
- Không secret/PII; `last_error_code` mã chuẩn hóa.
- Report stale/thiếu → Core aggregate `UNKNOWN`/`DEGRADED`; plugin DB down không làm Core readiness DOWN.
- Lỗi: 400 `PLUGIN_DB_HEALTH_REQUEST_INVALID`; 403 `PLUGIN_DB_HEALTH_TENANT_MISMATCH`; 409 `PLUGIN_DB_HEALTH_STALE_REPORT` (checked_at quá cũ/trong tương lai).

### 12.2. `GET /api/v1/platform/plugins/{pluginKey}/db-health`

- **Auth & Audit:** `PlatformAdminRole.SUPER_ADMIN | SUPPORT_ENGINEER` (`requireReadRole`, thiếu → `403 PLATFORM_ACCESS_DENIED`); kiểm `pluginKey` tồn tại (`404 PLUGIN_NOT_FOUND`); ghi audit `PLATFORM_ACCESS` + tăng `plugin_db_platform_access_total`.
- Query: `tenant_id`, `status`, `stale`, `page`, `size`, `sort`.
- **Response 200 — Paginated (`code = PLUGIN_DB_HEALTH_LIST_SUCCESS`):** `items[]` gồm `tenant_id`, `plugin_key`, `status`, `mode`, `db_reachable`, `backup_age_hours`, `last_backup_status`, `last_restore_drill_at`, `restore_drill_status`, `reported_at`, `stale_after`, `stale` (boolean).
- Không trả secret/connection string. Platform chỉ đọc/gate; không override.

### 12.3. `GET /api/v1/platform/plugins/{pluginKey}/db-backups` và `/db-restore-runs`

- **Auth & Audit:** `PlatformAdminRole.SUPER_ADMIN | SUPPORT_ENGINEER` (`requireReadRole`, `403 PLATFORM_ACCESS_DENIED`); kiểm `pluginKey` (`404 PLUGIN_NOT_FOUND`); ghi audit `PLATFORM_ACCESS` + tăng `plugin_db_platform_access_total`.
- Query: `tenant_id`, `status`, `page`, `size`, `sort`; **Paginated**.
- `db-backups` (**`code = PLUGIN_DB_BACKUP_LIST_SUCCESS`**) items: `backup_id`, `tenant_id`, `schema`, `format`, `encryption`, `key_id`, `artifact_sha256`, `size_bytes`, `taken_at`, `retention_until`, `status`, `verification_method`, `verified_at`, `restore_test_status`; không `location_uri` đầy đủ nếu chứa credential (chỉ hiển thị provider/prefix an toàn), không nội dung dump.
- `db-restore-runs` (**`code = PLUGIN_DB_RESTORE_RUN_LIST_SUCCESS`**) items: `restore_run_id`, `backup_id`, `tenant_id`, `mode`, `status`, `requested_at`, `finished_at`, `error_code`; không key/secret.

## 13. Bốn khuôn mẫu áp dụng

| Khuôn mẫu | Endpoint | Ghi chú |
| :--- | :--- | :--- |
| 1. Single | Issue, revoke, rotate, mode, status; backup run start/complete/fail; restore run start/complete; health report; cross-plugin write request/applied/failed; target applier (§3.3) | `data` là object; `data: null` nếu không có. |
| 2. Paginated | Platform credential list; platform db-health/db-backups/db-restore-runs | `items/page/size/total_items/total_pages`. |
| 3. Non-paginated list | Cross-plugin status (§3.2); **N/A** cho list policy/role Sprint 21 | `data.items[]`; không mảng trần. |
| 4. Error | Tất cả lỗi 4xx/5xx, gồm status/target applier | `success=false`, `code`, `message`, `params`, `errors[]`, `timestamp`. |

**Cấm:** `content`, `records`, `total_elements`, `total`; mảng trần; tiếng Việt trong `errors`; `Map<String,Object>`.

## 14. `ResponseKey` và DTO

### 14.1. `ResponseKey` cần thêm (nếu chưa có)

| Key | Giá trị |
| :--- | :--- |
| `CONTRACT_VERSION` | `contract_version` |
| `CREDENTIAL_ID` | `credential_id` |
| `CREDENTIAL_STATUS` | `credential_status` |
| `GENERATION` | `generation` |
| `SETTINGS_STATUS` | `settings_status` |
| `SCHEMA` | `schema` |
| `ROLE` | `role` |
| `HEALTH` | `health` |
| `ISSUED_AT` | `issued_at` |
| `UPDATED_AT` | `updated_at` |
| `EXPIRES_AT` | `expires_at` |
| `PRIMARY` | `primary` |
| `REPLICA` | `replica` |
| `HOST` | `host` |
| `PORT` | `port` |
| `DATABASE` | `database` |
| `SSLMODE` | `sslmode` |
| `USERNAME` | `username` |
| `PASSWORD` | `password` |
| `OPTIONS` | `options` |
| `SESSION` | `session` |
| `SEARCH_PATH` | `search_path` |
| `STATEMENT_TIMEOUT_MS` | `statement_timeout_ms` |
| `IDLE_IN_TRANSACTION_TIMEOUT_MS` | `idle_in_transaction_timeout_ms` |
| `LOCK_TIMEOUT_MS` | `lock_timeout_ms` |
| `APPLICATION_NAME` | `application_name` |
| `LIMITS` | `limits` |
| `MAX_POOL_SIZE` | `max_pool_size` |
| `MAX_ROWS` | `max_rows` |
| `READ_AFTER_WRITE_WINDOW_MS` | `read_after_write_window_ms` |
| `DATA_ACCESS_MODE` | `data_access_mode` |
| `CREDENTIAL` | `credential` |
| `CREDENTIALS` | `credentials` |
| `LAST_USED_AT` | `last_used_at` |
| `REVOKED_AT` | `revoked_at` |
| `REVOKE_REASON` | `revoke_reason` |
| `TOTAL_ITEMS` | `total_items` |
| `TOTAL_PAGES` | `total_pages` |
| `PREVIOUS_MODE` | `previous_mode` |
| `PREVIOUS_CREDENTIAL_ID` | `previous_credential_id` |
| `UPDATED_BY` | `updated_by` |
| `GRACE_UNTIL` | `grace_until` |
| `LAST_CHECKED_AT` | `last_checked_at` |
| `LAST_ERROR_CODE` | `last_error_code` |
| `SUPPORTED` | `supported` |
| `RECEIVED` | `received` |
| `BACKUP_ID` | `backup_id` |
| `BACKUP_RUN_ID` | `backup_run_id` |
| `RESTORE_RUN_ID` | `restore_run_id` |
| `BACKUP_STATUS` | `backup_status` |
| `BACKUP_TAKEN_AT` | `backup_taken_at` |
| `BACKUP_AGE_HOURS` | `backup_age_hours` |
| `ARTIFACT_SHA256` | `artifact_sha256` |
| `MANIFEST_SHA256` | `manifest_sha256` |
| `SIZE_BYTES` | `size_bytes` |
| `FORMAT` | `format` |
| `COMPRESSION` | `compression` |
| `ENCRYPTION` | `encryption` |
| `KEY_ID` | `key_id` |
| `PUBLIC_KEY` | `public_key` |
| `LOCATION_URI` | `location_uri` |
| `STORAGE` | `storage` |
| `UPLOAD_CREDENTIAL` | `upload_credential` |
| `RETENTION_UNTIL` | `retention_until` |
| `SCHEMA_FINGERPRINT` | `schema_fingerprint` |
| `SCHEMA_FINGERPRINT_BEFORE` | `schema_fingerprint_before` |
| `SCHEMA_FINGERPRINT_AFTER` | `schema_fingerprint_after` |
| `TABLE_COUNT` | `table_count` |
| `DEADLINE_AT` | `deadline_at` |
| `VERIFICATION` | `verification` |
| `VERIFICATION_METHOD` | `verification_method` |
| `VERIFIED_AT` | `verified_at` |
| `RESTORE_MODE` | `restore_mode` |
| `RESTORE_STRATEGY` | `restore_strategy` |
| `TARGET_PREPROVISIONED` | `target_preprovisioned` |
| `RESTORE_STATUS` | `restore_status` |
| `RESTORED_AT` | `restored_at` |
| `RESTORE_TEST_STATUS` | `restore_test_status` |
| `LAST_BACKUP_ID` | `last_backup_id` |
| `LAST_BACKUP_AT` | `last_backup_at` |
| `LAST_BACKUP_STATUS` | `last_backup_status` |
| `LAST_RESTORE_DRILL_AT` | `last_restore_drill_at` |
| `RESTORE_DRILL_STATUS` | `restore_drill_status` |
| `TARGET_DATABASE` | `target_database` |
| `TARGET_SCHEMA` | `target_schema` |
| `DECRYPTION_KEY` | `decryption_key` |
| `DB_REACHABLE` | `db_reachable` |
| `POOL_ACTIVE` | `pool_active` |
| `POOL_MAX` | `pool_max` |
| `LAST_QUERY_AT` | `last_query_at` |
| `REPORTED_AT` | `reported_at` |
| `STALE_AFTER` | `stale_after` |
| `STALE` | `stale` |
| `CHECKED_AT` | `checked_at` |
| `CREDENTIAL_REISSUED` | `credential_reissued` |
| `EVENT_ID` | `event_id` |
| `CREATED` | `created` |
| `IDEMPOTENCY_KEYS` | `idempotency_keys` |
| `IDEMPOTENCY_KEY` | `idempotency_key` |
| `TARGET_PLUGIN` | `target_plugin` |
| `TARGET_ENTITY` | `target_entity` |
| `AGGREGATE_ID` | `aggregate_id` |
| `SETTLED_AT` | `settled_at` |
| `CREATED_AT` | `created_at` |
| `MAX_KEYS` | `max_keys` |
| `REASON_CODE` | `reason_code` |
| `STATUS` | `status` |

- Kiểm tra enum hiện có trước khi thêm; không tạo key trùng. `EVENT_ID`/`CREATED` dùng cho response cross-plugin write (§3.1); request/audit dùng `CrossPluginWritePayloadKey`, không trộn hai enum.
- Không dùng string literal trong code; `ResponseKey.<KEY>.getKey()`.

### 14.2. Java DTO (đề xuất)

```java
public record PluginDbConnectionIssueRequest(
        @JsonProperty("contract_version") String contractVersion,
        @JsonProperty("purpose") PluginDbConnectionPurpose purpose) {}

public record PluginDbEndpoint(
        @JsonProperty("host") String host,
        @JsonProperty("port") int port,
        @JsonProperty("database") String database,
        @JsonProperty("sslmode") String sslmode,
        @JsonProperty("username") String username,
        @JsonProperty("password") SecretString password,
        @JsonProperty("options") String options) {}

public record PluginDbSessionSettings(
        @JsonProperty("search_path") String searchPath,
        @JsonProperty("statement_timeout_ms") int statementTimeoutMs,
        @JsonProperty("idle_in_transaction_timeout_ms") int idleInTransactionTimeoutMs,
        @JsonProperty("lock_timeout_ms") int lockTimeoutMs,
        @JsonProperty("application_name") String applicationName) {}

public record PluginDbLimits(
        @JsonProperty("max_pool_size") int maxPoolSize,
        @JsonProperty("max_rows") int maxRows,
        @JsonProperty("read_after_write_window_ms") int readAfterWriteWindowMs) {}

public record PluginDbConnectionDescriptor(
        @JsonProperty("contract_version") String contractVersion,
        @JsonProperty("credential_id") UUID credentialId,
        @JsonProperty("tenant_id") UUID tenantId,
        @JsonProperty("plugin_key") String pluginKey,
        @JsonProperty("schema") String schema,
        @JsonProperty("role") String role,
        @JsonProperty("generation") int generation,
        @JsonProperty("settings_status") PluginDbSettingsStatus settingsStatus,
        @JsonProperty("expires_at") Instant expiresAt,
        @JsonProperty("primary") PluginDbEndpoint primary,
        @JsonProperty("replica") PluginDbEndpoint replica,
        @JsonProperty("session") PluginDbSessionSettings session,
        @JsonProperty("limits") PluginDbLimits limits) {}

public record PluginDbCredentialListItem(
        @JsonProperty("credential_id") UUID credentialId,
        @JsonProperty("tenant_id") UUID tenantId,
        @JsonProperty("plugin_key") String pluginKey,
        @JsonProperty("role") String role,
        @JsonProperty("schema") String schema,
        @JsonProperty("generation") int generation,
        @JsonProperty("settings_status") PluginDbSettingsStatus settingsStatus,
        @JsonProperty("status") PluginDbCredentialStatus status,
        @JsonProperty("issued_at") Instant issuedAt,
        @JsonProperty("expires_at") Instant expiresAt,
        @JsonProperty("last_used_at") Instant lastUsedAt,
        @JsonProperty("revoked_at") Instant revokedAt,
        @JsonProperty("revoke_reason") String revokeReason) {}
```

- `SecretString` là wrapper có `toString()` redacted, `@JsonValue` trả giá trị; không log.
- `PluginDbConnectionDescriptor` không dùng `Map`; mọi field định kiểu.
- `ApiResponse<T>` hiện hành bọc envelope; giữ nguyên.

**DTO Q13 (đề xuất):**

```java
public record PluginDbBackupRunRequest(
        @JsonProperty("contract_version") String contractVersion,
        @JsonProperty("reason") String reason) {}

public record PluginDbStorageDescriptor(
        @JsonProperty("provider") String provider,
        @JsonProperty("location_uri") String locationUri,
        @JsonProperty("upload_credential") SecretString uploadCredential) {}

public record PluginDbBackupRunDescriptor(
        @JsonProperty("backup_run_id") UUID backupRunId,
        @JsonProperty("backup_id") UUID backupId,
        @JsonProperty("tenant_id") UUID tenantId,
        @JsonProperty("plugin_key") String pluginKey,
        @JsonProperty("schema") String schema,
        @JsonProperty("scope") String scope,
        @JsonProperty("format") String format,
        @JsonProperty("compression") String compression,
        @JsonProperty("encryption") String encryption,
        @JsonProperty("key_id") String keyId,
        @JsonProperty("public_key") String publicKey,
        @JsonProperty("role") String role,
        @JsonProperty("connection") PluginDbEndpoint connection,
        @JsonProperty("storage") PluginDbStorageDescriptor storage,
        @JsonProperty("schema_fingerprint") String schemaFingerprint,
        @JsonProperty("deadline_at") Instant deadlineAt,
        @JsonProperty("retention_until") Instant retentionUntil) {}

public record PluginDbBackupProofRequest(
        @JsonProperty("artifact_sha256") String artifactSha256,
        @JsonProperty("manifest_sha256") String manifestSha256,
        @JsonProperty("artifact_size_bytes") long artifactSizeBytes,
        @JsonProperty("taken_at") Instant takenAt,
        @JsonProperty("schema_fingerprint") String schemaFingerprint,
        @JsonProperty("table_count") int tableCount,
        @JsonProperty("tool") String tool,
        @JsonProperty("tool_version") String toolVersion,
        @JsonProperty("pg_version") String pgVersion) {}

public record PluginDbRestoreRunRequest(
        @JsonProperty("backup_id") UUID backupId,
        @JsonProperty("mode") PluginDbRestoreMode mode,
        @JsonProperty("reason") String reason) {}

public record PluginDbRestoreRunDescriptor(
        @JsonProperty("restore_run_id") UUID restoreRunId,
        @JsonProperty("backup_id") UUID backupId,
        @JsonProperty("tenant_id") UUID tenantId,
        @JsonProperty("plugin_key") String pluginKey,
        @JsonProperty("mode") PluginDbRestoreMode mode,
        @JsonProperty("restore_strategy") PluginDbRestoreStrategy restoreStrategy,
        @JsonProperty("target_database") String targetDatabase,
        @JsonProperty("target_schema") String targetSchema,
        @JsonProperty("target_preprovisioned") boolean targetPreprovisioned,
        @JsonProperty("role") String role,
        @JsonProperty("connection") PluginDbEndpoint connection,
        @JsonProperty("expires_at") Instant expiresAt,
        @JsonProperty("decryption_key") SecretString decryptionKey,
        @JsonProperty("location_uri") String locationUri,
        @JsonProperty("schema_fingerprint_before") String schemaFingerprintBefore,
        @JsonProperty("deadline_at") Instant deadlineAt) {}

public record PluginDbRestoreResultRequest(
        @JsonProperty("status") PluginDbRestoreStatus status,
        @JsonProperty("restored_at") Instant restoredAt,
        @JsonProperty("schema_fingerprint_after") String schemaFingerprintAfter,
        @JsonProperty("table_count") int tableCount,
        @JsonProperty("error_code") String errorCode) {}

public record PluginDbHealthReportRequest(
        @JsonProperty("status") PluginDbHealthStatus status,
        @JsonProperty("mode") PluginDataAccessMode mode,
        @JsonProperty("db_reachable") Boolean dbReachable,
        @JsonProperty("pool_active") Integer poolActive,
        @JsonProperty("pool_max") Integer poolMax,
        @JsonProperty("last_query_at") Instant lastQueryAt,
        @JsonProperty("last_error_code") String lastErrorCode,
        @JsonProperty("last_backup_id") UUID lastBackupId,
        @JsonProperty("last_backup_at") Instant lastBackupAt,
        @JsonProperty("last_backup_status") PluginDbBackupStatus lastBackupStatus,
        @JsonProperty("backup_age_hours") BigDecimal backupAgeHours,
        @JsonProperty("last_restore_drill_at") Instant lastRestoreDrillAt,
        @JsonProperty("restore_drill_status") PluginDbRestoreStatus restoreDrillStatus,
        @JsonProperty("schema_fingerprint") String schemaFingerprint,
        @JsonProperty("checked_at") Instant checkedAt) {}
```

**DTO TASK-621 (đề xuất):**

```java
public record CrossPluginWriteStatusRequest(
        @JsonProperty("idempotency_keys") List<String> idempotencyKeys) {}

public record CrossPluginWriteStatusItem(
        @JsonProperty("idempotency_key") String idempotencyKey,
        @JsonProperty("event_id") UUID eventId,
        @JsonProperty("target_plugin") String targetPlugin,
        @JsonProperty("target_entity") String targetEntity,
        @JsonProperty("status") CrossPluginWriteStatus status,
        @JsonProperty("error_code") String errorCode,
        @JsonProperty("aggregate_id") String aggregateId,
        @JsonProperty("created_at") Instant createdAt,
        @JsonProperty("settled_at") Instant settledAt) {}

public record CrossPluginWriteStatusResult(
        @JsonProperty("items") List<CrossPluginWriteStatusItem> items) {}

public record CrossPluginWriteStatusResponse(
        @JsonProperty("success") boolean success,
        @JsonProperty("code") String code,
        @JsonProperty("message") String message,
        @JsonProperty("params") Map<String, Object> params,
        @JsonProperty("data") CrossPluginWriteStatusResult data) {}

public record CrossPluginWriteTargetRequest(
        @JsonProperty("event_version") String eventVersion,
        @JsonProperty("event_id") UUID eventId,
        @JsonProperty("tenant_id") UUID tenantId,
        @JsonProperty("producer") String producer,
        @JsonProperty("target_plugin") String targetPlugin,
        @JsonProperty("target_entity") String targetEntity,
        @JsonProperty("record") JsonNode record,
        @JsonProperty("idempotency_key") String idempotencyKey,
        @JsonProperty("trace_id") String traceId) {}

public record CrossPluginWriteTargetResult(
        @JsonProperty("aggregate_id") String aggregateId) {}
```

- Không DTO nào chứa dump/content; `SecretString` cho upload credential/decryption key.
- `PluginDbBackupStatus`: `REQUESTED`,`RUNNING`,`VERIFIED`,`FAILED`,`EXPIRED`,`RESTORED`.
- `PluginDbRestoreMode`: `RESTORE`,`DRILL`; `PluginDbRestoreStatus`: `REQUESTED`,`RUNNING`,`SUCCEEDED`,`FAILED`,`ABORTED`,`VERIFIED`.
- `PluginDbBackupVerificationMethod`: `CHECKSUM_RECOMPUTE`,`STORAGE_DIGEST`.

### 14.3. Enum Java ↔ TypeScript

| Java enum | Giá trị | TypeScript |
| :--- | :--- | :--- |
| `PluginDataAccessMode` | `GATEWAY`, `DIRECT`, `SHADOW_READ` | `PluginDataAccessMode` |
| `CrossPluginWriteStatus` | `PENDING`, `APPLIED`, `FAILED`, `NOT_FOUND` | `CrossPluginWriteStatus` (internal, no UI) |
| `FormEntityWriteStatus` | `SKIPPED`, `PENDING`, `OK`, `FAILED` | `FormEntityWriteStatus` (plugin web model; additive `PENDING`) |
| `PluginDbCredentialStatus` | `ACTIVE`, `ROTATING`, `REVOKED`, `EXPIRED` | `PluginDbCredentialStatus` |
| `PluginDbSettingsStatus` | `PENDING_DBA`, `APPLIED` | `PluginDbSettingsStatus` |
| `PluginDbConnectionPurpose` | `READ_WRITE`, `READ_ONLY` | `PluginDbConnectionPurpose` |
| `PluginDbHealthStatus` | `UP`, `DEGRADED`, `DOWN`, `UNKNOWN` | `PluginDbHealthStatus` |
| `PluginDbCredentialAction` | `ISSUE`, `ROTATE`, `REVOKE`, `DENY`, `EXPIRE`, `LEAK_DETECTED`, `POLICY_VIOLATION`, `MODE_CHANGE`, `VIEW_GRANT`, `VIEW_REVOKE`, `BACKUP_STARTED`, `BACKUP_COMPLETED`, `BACKUP_VERIFIED`, `BACKUP_FAILED`, `BACKUP_EXPIRED`, `BACKUP_PROOF_CHECK`, `BACKUP_PROOF_DENIED`, `BACKUP_PROOF_ATTESTED`, `BACKUP_PROOF_TOKEN_REJECTED`, `BACKUP_ROLE_ISSUED`, `BACKUP_ROLE_REVOKED`, `RESTORE_STARTED`, `RESTORE_SUCCEEDED`, `RESTORE_FAILED`, `RESTORE_DRILL_SUCCEEDED`, `RESTORE_DRILL_FAILED`, `RESTORE_ROLE_ISSUED`, `RESTORE_ROLE_REVOKED`, `RESTORE_CONTRACT_VIEW_DROP`, `RESTORE_CONTRACT_VIEW_REPROVISION`, `RESTORE_CONTRACT_VIEW_REPROVISION_SKIPPED`, `HEALTH_REPORT`, `HEALTH_STALE`, `CONTROL_ROLE_USED`, `MIGRATION_ROLE_USED`, `META_ROLE_USED`, `VERIFIER_ROLE_USED`, `LOG_SETTINGS_APPLIED`, `LOG_SETTINGS_PENDING`, `PROVISIONER_NOT_READY`, `PLATFORM_ACCESS` | `PluginDbCredentialAction` |
| `PluginDbBackupStatus` | `REQUESTED`, `RUNNING`, `VERIFIED`, `FAILED`, `EXPIRED`, `RESTORED` | `PluginDbBackupStatus` |
| `PluginDbRestoreMode` | `RESTORE`, `DRILL` | `PluginDbRestoreMode` |
| `PluginDbRestoreStrategy` | `RESTORE_IN_PLACE`, `DRILL_EMPTY_SCHEMA` | `PluginDbRestoreStrategy` |
| `PluginDbRestoreStatus` | `REQUESTED`, `RUNNING`, `SUCCEEDED`, `FAILED`, `ABORTED`, `VERIFIED` | `PluginDbRestoreStatus` |
| `PluginDbBackupVerificationMethod` | `CHECKSUM_RECOMPUTE`, `STORAGE_DIGEST` | `PluginDbBackupVerificationMethod` |
| `SecretProvider` | `VAULT`, `ENCRYPTED_DATABASE` | `SecretProvider` |

- Java enum hiện có trong Wave 1 tại `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/db/api/PluginDbCredentialAction.java` (package `com.vn9melody.openerp.modules.plugin.db.api`); Developer cập nhật 3 giá trị tại đây, không tạo enum trùng. Package `com.vn9melody.openerp.modules.plugin.enums` chỉ là gợi ý ban đầu.
- TS package: `src/frontend/shared/enums` (`@shared/enums`), export cùng tên/giá trị; không dùng string tự do.
- **S-26 (0.8):** 3 giá trị `RESTORE_CONTRACT_VIEW_*` là action first-class; chuỗi dài nhất `RESTORE_CONTRACT_VIEW_REPROVISION_SKIPPED` = 41 ký tự, khớp `core_meta.plugin_db_audit.action varchar(64)` (DES-DB §3.5). Không dùng `detail.error_code` thay action; `detail.error_code` chỉ giữ mã lỗi gốc khi skip/fail. Enum Java/TS phải được cập nhật cùng migration; thiếu một bên → audit insert fail (S-26).
- `PluginDataAccessMode` cũng dùng cho `tenant_plugins.data_access_mode` và `TenantContext.dataAccessMode`.

## 15. SDK config contract

> Phân biệt prefix: **Core** dùng `openerp.plugin.db.*` (ADR-S21-002); **plugin SDK** dùng `plugin.db.*` dưới đây. Không đặt credential tĩnh trong cả hai.

| Key | Kiểu | Mặc định | Ghi chú |
| :--- | :--- | :--- | :--- |
| `plugin.db.control-url` | string | `${plugin.core.internal-url}` | Endpoint Core control plane; không hardcode. |
| `plugin.db.contract-version` | string | `1.0` | Gửi trong body/header. |
| `plugin.db.require-mtls` | boolean | `true` | SaaS; on-prem có thể tắt có kiểm soát. |
| `plugin.db.tls-ca` | string | none | CA file; không trong image nếu có thể mount. |
| `plugin.db.request-timeout-ms` | int | `2000` | Timeout issue. |
| `plugin.db.pool.max-size` | int | `5` | Ghi đè bởi descriptor. |
| `plugin.db.statement-timeout-ms` | int | `3000` | Ghi đè bởi descriptor. |
| `plugin.db.read-after-write-window-ms` | int | `2000` | Ghi đè bởi descriptor. |
| `plugin.db.backup.enabled` | boolean | `true` | Bật backup client; server policy vẫn quyết định. |
| `plugin.db.backup.pg-dump-binary` | string | `pg_dump` | Binary trong runtime image. |
| `plugin.db.backup.pg-restore-binary` | string | `pg_restore` | Binary trong runtime image. |
| `plugin.db.backup.encrypt-binary` | string | `age` | Encrypt client-side; fallback AES-GCM library. |
| `plugin.db.backup.temp-dir` | string | system temp | Không nằm trong schema; xóa sau run. |
| `plugin.db.backup.request-timeout-ms` | int | `5000` | Control plane. |
| `plugin.db.backup.upload-timeout-seconds` | int | `3600` | Upload artifact. |
| `plugin.db.health.report-interval-seconds` | int | `60` | Push health. |
| `plugin.db.health.request-timeout-ms` | int | `2000` | Push timeout. |

- Không có `plugin.db.password`/`plugin.db.username` tĩnh.
- SDK không lưu credential ra file; chỉ memory.
- API không cấp grant contract view; contract do `PluginDbContractViewService` provision cho role ổn định `<consumer_schema>_app` (D04). Descriptor chỉ chứa role login generation; plugin không tự `GRANT`/`SET ROLE` ngoài role của mình.

## 16. Ví dụ lỗi và mã i18n

| `code` | HTTP | `params` | i18n key đề xuất |
| :--- | ---: | :--- | :--- |
| `PLUGIN_DB_CONNECTION_ISSUED` | 200 | `{}` | `API.PLUGIN_DB_CONNECTION_ISSUED` |
| `PLUGIN_DB_CONNECTION_REVOKED` | 200 | `{}` | `API.PLUGIN_DB_CONNECTION_REVOKED` |
| `PLUGIN_DB_CREDENTIAL_ROTATED` | 200 | `{}` | `API.PLUGIN_DB_CREDENTIAL_ROTATED` |
| `PLUGIN_DB_CREDENTIAL_LIST_SUCCESS` | 200 | `{}` | `API.PLUGIN_DB_CREDENTIAL_LIST_SUCCESS` |
| `PLUGIN_DB_HEALTH_LIST_SUCCESS` | 200 | `{}` | `API.PLUGIN_DB_HEALTH_LIST_SUCCESS` |
| `PLUGIN_DB_BACKUP_LIST_SUCCESS` | 200 | `{}` | `API.PLUGIN_DB_BACKUP_LIST_SUCCESS` |
| `PLUGIN_DB_RESTORE_RUN_LIST_SUCCESS` | 200 | `{}` | `API.PLUGIN_DB_RESTORE_RUN_LIST_SUCCESS` |
| `PLUGIN_DB_STATUS_SUCCESS` | 200 | `{}` | `API.PLUGIN_DB_STATUS_SUCCESS` |
| `PLUGIN_DB_MODE_UPDATED` | 200 | `{}` | `API.PLUGIN_DB_MODE_UPDATED` |
| `PLATFORM_ACCESS_DENIED` | 403 | `role` | `API.PLATFORM_ACCESS_DENIED` |
| `PLUGIN_NOT_FOUND` | 404 | `plugin_key` | `API.PLUGIN_NOT_FOUND` |
| `PLUGIN_DB_CONTRACT_UNSUPPORTED` | 400 | `supported`, `received` | `API.PLUGIN_DB_CONTRACT_UNSUPPORTED` |
| `PLUGIN_DB_REQUEST_INVALID` | 400 | `field` | `API.PLUGIN_DB_REQUEST_INVALID` |
| `PLUGIN_DB_MODE_INVALID` | 400 | `mode` | `API.PLUGIN_DB_MODE_INVALID` |
| `PLUGIN_DB_SERVICE_TOKEN_REQUIRED` | 401 | `{}` | `API.PLUGIN_DB_SERVICE_TOKEN_REQUIRED` |
| `PLUGIN_DB_SERVICE_TOKEN_INVALID` | 401 | `reason` | `API.PLUGIN_DB_SERVICE_TOKEN_INVALID` |
| `PLUGIN_DB_MTLS_REQUIRED` | 401 | `{}` | `API.PLUGIN_DB_MTLS_REQUIRED` |
| `PLUGIN_DB_TENANT_CONTEXT_REQUIRED` | 401 | `{}` | `API.PLUGIN_DB_TENANT_CONTEXT_REQUIRED` |
| `PLUGIN_DB_PLUGIN_KEY_MISMATCH` | 403 | `plugin_key` | `API.PLUGIN_DB_PLUGIN_KEY_MISMATCH` |
| `PLUGIN_DB_PLUGIN_NOT_ACTIVE` | 403 | `plugin_key`, `status` | `API.PLUGIN_DB_PLUGIN_NOT_ACTIVE` |
| `PLUGIN_DB_POLICY_DENIED` | 403 | `policy_id` | `API.PLUGIN_DB_POLICY_DENIED` |
| `PLUGIN_DB_CREDENTIAL_NOT_FOUND` | 404 | `credential_id` | `API.PLUGIN_DB_CREDENTIAL_NOT_FOUND` |
| `PLUGIN_DB_CREDENTIAL_CONFLICT` | 409 | `credential_id` | `API.PLUGIN_DB_CREDENTIAL_CONFLICT` |
| `PLUGIN_DB_IDEMPOTENCY_CONFLICT` | 409 | `idempotency_key` | `API.PLUGIN_DB_IDEMPOTENCY_CONFLICT` |
| `PLUGIN_DB_ROTATION_IN_PROGRESS` | 409 | `credential_id` | `API.PLUGIN_DB_ROTATION_IN_PROGRESS` |
| `PLUGIN_DB_PREFLIGHT_FAILED` | 409 | `check` | `API.PLUGIN_DB_PREFLIGHT_FAILED` |
| `PLUGIN_DB_MODE_CONFLICT` | 409 | `mode` | `API.PLUGIN_DB_MODE_CONFLICT` |
| `PLUGIN_DB_QUOTA_EXCEEDED` | 429 | `quota`, `current`, `retry_after` | `API.PLUGIN_DB_QUOTA_EXCEEDED` |
| `PLUGIN_DB_RATE_LIMITED` | 429 | `retry_after` | `API.PLUGIN_DB_RATE_LIMITED` |
| `PLUGIN_DB_SECRET_UNAVAILABLE` | 503 | `provider` | `API.PLUGIN_DB_SECRET_UNAVAILABLE` |
| `PLUGIN_DB_CONNECTION_UNAVAILABLE` | 503 | `database` | `API.PLUGIN_DB_CONNECTION_UNAVAILABLE` |
| `PLUGIN_DB_LOG_SETTINGS_PENDING` | 503 | `role`, `settings_deadline` | `API.PLUGIN_DB_LOG_SETTINGS_PENDING` |
| `PLUGIN_DB_PROVISIONER_NOT_READY` | 503 | `role` | `API.PLUGIN_DB_PROVISIONER_NOT_READY` |
| `PLUGIN_DB_TIMEOUT` | 503 | `timeout_ms` | `API.PLUGIN_DB_TIMEOUT` |
| `PLUGIN_DB_REPLICA_UNAVAILABLE` | 503 | `replica` | `API.PLUGIN_DB_REPLICA_UNAVAILABLE` |
| `PLUGIN_DB_IDENTITY_MISMATCH` | 500 | `expected_role`, `actual_role` | `API.PLUGIN_DB_IDENTITY_MISMATCH` |
| `PLUGIN_DB_ROW_LIMIT_EXCEEDED` | 400 | `max_rows` | `API.PLUGIN_DB_ROW_LIMIT_EXCEEDED` |
| `PLUGIN_DB_BACKUP_RUN_STARTED` | 200 | `{}` | `API.PLUGIN_DB_BACKUP_RUN_STARTED` |
| `PLUGIN_DB_BACKUP_PROOF_RECORDED` | 200 | `{}` | `API.PLUGIN_DB_BACKUP_PROOF_RECORDED` |
| `PLUGIN_DB_BACKUP_RUN_FAILED` | 200 | `{}` | `API.PLUGIN_DB_BACKUP_RUN_FAILED` |
| `PLUGIN_DB_BACKUP_REQUEST_INVALID` | 400 | `field` | `API.PLUGIN_DB_BACKUP_REQUEST_INVALID` |
| `PLUGIN_DB_BACKUP_SCOPE_MISMATCH` | 403 | `tenant_id`, `plugin_key`, `schema` | `API.PLUGIN_DB_BACKUP_SCOPE_MISMATCH` |
| `PLUGIN_DB_BACKUP_RUN_NOT_FOUND` | 404 | `backup_run_id` | `API.PLUGIN_DB_BACKUP_RUN_NOT_FOUND` |
| `PLUGIN_DB_BACKUP_ALREADY_COMPLETED` | 409 | `backup_run_id`, `status` | `API.PLUGIN_DB_BACKUP_ALREADY_COMPLETED` |
| `PLUGIN_DB_BACKUP_DEADLINE_EXCEEDED` | 409 | `deadline_at` | `API.PLUGIN_DB_BACKUP_DEADLINE_EXCEEDED` |
| `PLUGIN_DB_BACKUP_LOCATION_INVALID` | 409 | `location_uri` | `API.PLUGIN_DB_BACKUP_LOCATION_INVALID` |
| `PLUGIN_DB_BACKUP_RETENTION_INVALID` | 409 | `retention_until` | `API.PLUGIN_DB_BACKUP_RETENTION_INVALID` |
| `PLUGIN_DB_BACKUP_VERIFY_FAILED` | 422 | `reason`, `backup_id` | `API.PLUGIN_DB_BACKUP_VERIFY_FAILED` |
| `PLUGIN_DB_BACKUP_STORAGE_UNAVAILABLE` | 503 | `provider` | `API.PLUGIN_DB_BACKUP_STORAGE_UNAVAILABLE` |
| `PLUGIN_DB_BACKUP_KEY_UNAVAILABLE` | 503 | `key_id` | `API.PLUGIN_DB_BACKUP_KEY_UNAVAILABLE` |
| `PLUGIN_DB_BACKUP_ROLE_UNAVAILABLE` | 503 | `schema` | `API.PLUGIN_DB_BACKUP_ROLE_UNAVAILABLE` |
| `PLUGIN_DB_RESTORE_RUN_STARTED` | 200 | `{}` | `API.PLUGIN_DB_RESTORE_RUN_STARTED` |
| `PLUGIN_DB_RESTORE_VERIFIED` | 200 | `{}` | `API.PLUGIN_DB_RESTORE_VERIFIED` |
| `PLUGIN_DB_RESTORE_REQUEST_INVALID` | 400 | `field` | `API.PLUGIN_DB_RESTORE_REQUEST_INVALID` |
| `PLUGIN_DB_RESTORE_SOURCE_NOT_FOUND` | 404 | `backup_id` | `API.PLUGIN_DB_RESTORE_SOURCE_NOT_FOUND` |
| `PLUGIN_DB_RESTORE_SOURCE_INVALID` | 409 | `backup_id`, `status` | `API.PLUGIN_DB_RESTORE_SOURCE_INVALID` |
| `PLUGIN_DB_RESTORE_SOURCE_EXPIRED` | 409 | `retention_until` | `API.PLUGIN_DB_RESTORE_SOURCE_EXPIRED` |
| `PLUGIN_DB_RESTORE_ACTIVE_WRITERS` | 409 | `mode` | `API.PLUGIN_DB_RESTORE_ACTIVE_WRITERS` |
| `PLUGIN_DB_RESTORE_ALREADY_COMPLETED` | 409 | `restore_run_id`, `status` | `API.PLUGIN_DB_RESTORE_ALREADY_COMPLETED` |
| `PLUGIN_DB_RESTORE_DRILL_UNAVAILABLE` | 503 | `target_database` | `API.PLUGIN_DB_RESTORE_DRILL_UNAVAILABLE` |
| `PLUGIN_DB_RESTORE_SCHEMA_NOT_READY` | 503 | `target_schema` | `API.PLUGIN_DB_RESTORE_SCHEMA_NOT_READY` |
| `PLUGIN_DB_RESTORE_OWNER_NOT_MIGRATED` | 409 | `target_schema` | `API.PLUGIN_DB_RESTORE_OWNER_NOT_MIGRATED` |
| `PLUGIN_DB_RESTORE_ROLE_UNAVAILABLE` | 503 | `schema` | `API.PLUGIN_DB_RESTORE_ROLE_UNAVAILABLE` |
| `PLUGIN_DB_RESTORE_KEY_UNAVAILABLE` | 503 | `key_id` | `API.PLUGIN_DB_RESTORE_KEY_UNAVAILABLE` |
| `PLUGIN_DB_RESTORE_VERIFY_FAILED` | 422 | `reason` | `API.PLUGIN_DB_RESTORE_VERIFY_FAILED` |
| `PLUGIN_DB_HEALTH_RECORDED` | 200 | `{}` | `API.PLUGIN_DB_HEALTH_RECORDED` |
| `PLUGIN_DB_HEALTH_REQUEST_INVALID` | 400 | `field` | `API.PLUGIN_DB_HEALTH_REQUEST_INVALID` |
| `PLUGIN_DB_HEALTH_TENANT_MISMATCH` | 403 | `tenant_id` | `API.PLUGIN_DB_HEALTH_TENANT_MISMATCH` |
| `PLUGIN_DB_HEALTH_STALE_REPORT` | 409 | `checked_at` | `API.PLUGIN_DB_HEALTH_STALE_REPORT` |
| `PLUGIN_DB_BACKUP_PROOF_REQUIRED` | 409 | `operation`, `schema` | `API.PLUGIN_DB_BACKUP_PROOF_REQUIRED` |
| `PLUGIN_DB_BACKUP_PROOF_STALE` | 409 | `backup_id`, `max_age_hours` | `API.PLUGIN_DB_BACKUP_PROOF_STALE` |
| `PLUGIN_DB_BACKUP_PROOF_MISMATCH` | 409 | `backup_id`, `schema` | `API.PLUGIN_DB_BACKUP_PROOF_MISMATCH` |
| `PLUGIN_DB_BACKUP_PROOF_CHECKSUM_MISMATCH` | 409 | `backup_id` | `API.PLUGIN_DB_BACKUP_PROOF_CHECKSUM_MISMATCH` |
| `PLUGIN_DB_BACKUP_PROOF_UNVERIFIABLE` | 409 | `backup_id` | `API.PLUGIN_DB_BACKUP_PROOF_UNVERIFIABLE` |
| `PLUGIN_DB_BACKUP_PROOF_EXPIRED` | 409 | `backup_id`, `retention_until` | `API.PLUGIN_DB_BACKUP_PROOF_EXPIRED` |
| `PLUGIN_DB_INTERNAL_ERROR` | 500 | `trace_id` | `API.PLUGIN_DB_INTERNAL_ERROR` |
| `CROSS_PLUGIN_WRITE_STATUS_SUCCESS` | 200 | `{}` | `API.CROSS_PLUGIN_WRITE_STATUS_SUCCESS` |
| `CROSS_PLUGIN_WRITE_STATUS_INVALID` | 400 | `field` | `API.CROSS_PLUGIN_WRITE_STATUS_INVALID` |
| `CROSS_PLUGIN_WRITE_STATUS_TOO_MANY` | 400 | `max_keys`, `received` | `API.CROSS_PLUGIN_WRITE_STATUS_TOO_MANY` |
| `CROSS_PLUGIN_WRITE_ALREADY_SETTLED` | 409 | `event_id`, `status` | Chỉ khi settlement **khác loại** hoặc conflict không idempotent; same-type trả 200 `_DUPLICATE` (M-13) |
| `CROSS_PLUGIN_WRITE_PRODUCER_FORBIDDEN` | 403 | `producer`, `target_plugin`, `target_entity` | M-11; không tạo event, audit DENY |
| `CROSS_PLUGIN_WRITE_FIELD_FORBIDDEN` | 403 | `field` | M-11; field ngoài `cross_plugin_writes.fields[]`/`tenant_id`; không tạo event |
| `CROSS_PLUGIN_WRITE_TARGET_APPLIED` | 200 | `{}` | `API.CROSS_PLUGIN_WRITE_TARGET_APPLIED` |
| `CROSS_PLUGIN_WRITE_TARGET_INVALID` | 400 | `field` | `API.CROSS_PLUGIN_WRITE_TARGET_INVALID` |
| `CROSS_PLUGIN_WRITE_TARGET_DISPATCH_FORBIDDEN` | 403 | `{}` | M-10; token không phải dispatch Core (aud/scope/tenant/target/event/user context) |
| `CROSS_PLUGIN_WRITE_TARGET_ENTITY_FORBIDDEN` | 403 | `target_entity` | `API.CROSS_PLUGIN_WRITE_TARGET_ENTITY_FORBIDDEN` |
| `CROSS_PLUGIN_WRITE_TARGET_PRODUCER_FORBIDDEN` | 403 | `producer`, `target_entity` | M-11 target re-validate |
| `CROSS_PLUGIN_WRITE_TARGET_FIELD_FORBIDDEN` | 403 | `field` | M-11 target re-validate; không silent-skip |
| `CROSS_PLUGIN_WRITE_TARGET_TENANT_MISMATCH` | 403 | `{}` | `API.CROSS_PLUGIN_WRITE_TARGET_TENANT_MISMATCH` |
| `CROSS_PLUGIN_WRITE_TARGET_DUPLICATE` | 409 | `event_id` | `API.CROSS_PLUGIN_WRITE_TARGET_DUPLICATE` |
| `CROSS_PLUGIN_WRITE_TARGET_APPLY_FAILED` | 422 | `reason_code` | `API.CROSS_PLUGIN_WRITE_TARGET_APPLY_FAILED` |
| `CROSS_PLUGIN_WRITE_TARGET_UNAUTHORIZED` | 401 | `{}` | `API.CROSS_PLUGIN_WRITE_TARGET_UNAUTHORIZED` |
| `CROSS_PLUGIN_WRITE_TARGET_UNAVAILABLE` | 503 | `{}` | `API.CROSS_PLUGIN_WRITE_TARGET_UNAVAILABLE` |
| `CROSS_PLUGIN_WRITE_ACK_TIMEOUT` | 409 | `event_id` | `error_code` settlement, không phải HTTP response (xem ghi chú dưới) |
| `PLUGIN_RUNTIME_PATH_FORBIDDEN` | 403 | `{}` | M-10; gateway/in-process gate chặn path dispatch-only; audit DENY |

- `PLUGIN_DB_REPLICA_UNAVAILABLE`/`PLUGIN_DB_IDENTITY_MISMATCH`/`PLUGIN_DB_ROW_LIMIT_EXCEEDED` là lỗi phía plugin SDK, không phải Core control API; vẫn dùng cùng mã để frontend/i18n thống nhất.
- `PLUGIN_DB_BACKUP_PROOF_TOKEN_REQUIRED`/`_TOKEN_CONSUMED`/`_TOKEN_EXPIRED`/`_TOKEN_MISMATCH` do gate/verifier nội bộ (`op_assert_backup_proof`/`openerp_verifier`) raise, không phải HTTP endpoint công khai; Core lifecycle map sang `PLUGIN_DB_BACKUP_PROOF_*` khi cần expose; không trả token trong response/log.
- `CROSS_PLUGIN_WRITE_ACK_TIMEOUT`/`_OUTBOX_DLQ`/`_NOT_ENQUEUED` là `error_code` trong status/settlement (không phải HTTP response); frontend map nhãn nếu hiển thị, không đưa text tiếng Việt vào backend. S-29: request `DLQ` không settlement → `_OUTBOX_DLQ`; request còn `PENDING/PUBLISHED` quá TTL → `_ACK_TIMEOUT`; settlement có trước thắng.
- Không hardcode tiếng Việt; frontend i18n tự tra.

## 17. Versioning và tương thích

- `contract_version` hiện hành `1.0`; header `X-Plugin-DB-Contract`.
- Backup/restore/health dùng cùng `contract_version` `1.0`; thêm endpoint/field là additive.
- Thay đổi additive (thêm field) giữ `1.0`; client bỏ qua field lạ.
- Breaking change (đổi tên/xóa field/ngữ nghĩa) tăng `1.1`/`2.0`; Core hỗ trợ song song tối thiểu 1 phiên bản trước.
- Không đổi `code` đã phát hành; thêm code mới.
- `plugin.json` schema 2.1 khai báo `database.contract_version`; Core kiểm khi install/upgrade.
- Consumer list: SDK plugin runtime, platform admin/CLI, tenant status UI (nếu có), backup/restore worker. PM/Architect thông báo khi đổi.
- `ResponseKey` mới phải thêm vào enum Java và `@shared/enums`; không string literal.
- **TASK-621:** status API, target applier và `event_version=1.0` là additive; không đổi contract DB connection 1.0, không đổi response success/error của §3.1. Consumer bỏ qua field lạ; message thiếu `event_version` được coi là `1.0`. Breaking change tương lai (đổi nghĩa `FAILED`, bỏ field) phải tăng version envelope/endpoint và thông báo consumer.
- **M-10/M-11/M-12 (1.3–1.4):** dispatch-only path + dispatch token (`aud=plugin-dispatch`, `dispatch_scope`) và allowlist manifest `cross_plugin_writes` là kiểm soát bảo mật additive, không đổi envelope `event_version=1.0` hay 4 khuôn mẫu; target manifest không có block → deny mặc định. **`M-12` Phương án B (`CONF-S21-001` 1.3 A1):** giữ nguyên 4 trạng thái status (`PENDING`/`APPLIED`/`FAILED`/`NOT_FOUND`), **không** thêm `late`/`LATE_APPLIED`, không breaking change contract.

## 18. Kiểm chứng

| Mã | Kịch bản | Kỳ vọng |
| :--- | :--- | :--- |
| V-API-01 | Issue đúng token/tenant/plugin | 200; descriptor đúng; password không log |
| V-API-02 | Token sai/thiếu | 401; không cấp |
| V-API-03 | Path pluginKey lệch token | 403 |
| V-API-04 | Ledger DISABLED | 403 |
| V-API-05 | Quota vượt | 429 |
| V-API-06 | Secret store lỗi | 503 |
| V-API-07 | Revoke | 200; kết nối mới fail |
| V-API-08 | List platform | Paginated đúng `items/page/size/total_items/total_pages` |
| V-API-09 | Rotate | Generation mới; grace |
| V-API-10 | Mode đổi | Preflight; audit; rollback |
| V-API-11 | Status tenant | Không secret; health đúng |
| V-API-12 | Error envelope | `success=false`, `errors[]`, `timestamp`; không tiếng Việt |
| V-API-13 | Idempotency | Cùng key trả cùng credential; khác body 409 |
| V-API-14 | Contract version lệch | 400 |
| V-API-15 | Response headers | `Cache-Control: no-store` cho descriptor/secret |
| V-API-16 | Backup run start | 200; location/key/fingerprint/deadline; `upload_credential` no-store; audit |
| V-API-17 | Backup proof complete | 200; checksum/size/fingerprint; status RUNNING/VERIFIED; không trả dump |
| V-API-18 | Backup scope/deadline/location/retention sai | 403/409/422 đúng mã; không `VERIFIED` |
| V-API-19 | Restore drill | 200; `prs_*`/key/location; complete → VERIFIED; drill DB drop; production không đổi |
| V-API-20 | Restore production | `RESTORING`, credential revoked; complete → VERIFIED/reissue; fail → RESTORE_FAILED/DEGRADED |
| V-API-21 | Restore source invalid/expired/active writers | 404/409 đúng mã; không cấp role/key |
| V-API-22 | Health report | 200; tenant từ token; stale_after; tenant A không ghi B |
| V-API-23 | Health report invalid/stale/future | 400/409; audit; không crash Core |
| V-API-24 | Platform list | Paginated `items/page/size/total_items/total_pages`; không secret/dump |
| V-API-25 | Proof gate errors | 409 `PLUGIN_DB_BACKUP_PROOF_*` khi DDL/Schema drop thiếu proof; audit denial |
| V-API-26 | DBA settings pending (M-02) | Role `PENDING_DBA` → 503 `PLUGIN_DB_LOG_SETTINGS_PENDING`; không trả password/descriptor; `APPLIED` → 200 + `settings_status=APPLIED`; quá deadline audit + drop role. |
| V-API-27 | Provisioner not ready (M-05) | Migration/provisioning API trả `PLUGIN_DB_PROVISIONER_NOT_READY`; không DDL; audit; ops fix role/membership/settings. |
| V-API-28 | `settings_status` không chứa secret | Status/issue response chỉ `APPLIED`/`PENDING_DBA`; không log password; `Cache-Control: no-store`. |
| V-API-29 | M-06 restore/drill target | Restore run trả `restore_strategy`/`target_preprovisioned=true`; preflight DB tồn tại/schema/owner/`pg_has_role SET`/object owner/PUBLIC revoke; thiếu → `PLUGIN_DB_RESTORE_DRILL_UNAVAILABLE`/`_SCHEMA_NOT_READY`/`_OWNER_NOT_MIGRATED`/`_ROLE_UNAVAILABLE`; `prs_*` không tạo DB/schema; drill `--role=<schema>_owner --schema` không `--clean`; production `--role=<schema>_owner --clean` kèm `--schema`. |
| V-API-31 | M-06 contract view/post-restore grant (0.6) | Production có `api_*_v` phụ thuộc: Core drop view trước → restore 200; `complete` chỉ `VERIFIED` sau re-grant ACL + reprovision view + verify role thật; thiếu grant/reprovision → 422 `_VERIFY_FAILED`, plugin `RESTORING`/`DEGRADED`; không trả dump/secret. |
| V-API-32 | M-06 preflight/error mapping (0.6) | DB không tồn tại → `_DRILL_UNAVAILABLE` không gọi `has_database_privilege` lỗi; legacy object owner → `_OWNER_NOT_MIGRATED`; membership `SET` thiếu/không CONNECT → `_ROLE_UNAVAILABLE`; contract view sai owner → `_SCHEMA_NOT_READY`; response đúng 4 khuôn mẫu, `errors[]` không tiếng Việt. |
| V-API-30 | M-07 proof gate/attestation | Không có endpoint cấp token cho plugin; fake checksum/key/location không qua verifier; token expired/reused/wrong scope/tenant/plugin/schema/operation → `_TOKEN_EXPIRED`/`_TOKEN_CONSUMED`/`_TOKEN_MISMATCH`; metadata đổi sau token → `_CHECKSUM_MISMATCH`; DDL blocked; audit `BACKUP_PROOF_ATTESTED`/`BACKUP_PROOF_TOKEN_REJECTED`/`VERIFIER_ROLE_USED`. |
| V-API-33 | S-26 enum/audit action (0.8) | `PluginDbCredentialAction` Java ↔ TS có 3 action `RESTORE_CONTRACT_VIEW_DROP`/`_REPROVISION`/`_REPROVISION_SKIPPED`; audit insert 3 action rc=0, `_REPROVISION_SKIPPED` 41 ký tự; DB `action varchar(64)`; action lạ vẫn vi phạm CHECK; `UPDATE/DELETE` denied; response/error envelope giữ 4 khuôn mẫu. Actual PG16.16 `06_designs/db/evidence_0_8/01_s26_audit_action.log`. |
| V-API-34 | Cross-plugin write auth (BUG-326, 1.1) | Token thiếu/sai **và không có fanout header** → 401 `UNAUTHORIZED`; JWT thiếu `tenant_id` → 401 `TENANT_CONTEXT_REQUIRED`; thiếu `plugin_key` → 401 `CROSS_PLUGIN_WRITE_SOURCE_REQUIRED`; fanout token khác rỗng → 403 `_FANOUT_FORBIDDEN` **bất kể có/không có JWT**; JWT tenant A/plugin form + `X-Tenant-Id` tenant B → 403 `CROSS_PLUGIN_WRITE_TENANT_MISMATCH`; JWT plugin form + `X-Plugin-Key` plugin khác → 403 `_SOURCE_MISMATCH`; không outbox row/settlement cho tenant giả; audit `REQUEST_DENIED`/`FAILED` có wire key `decision=DENY`/`reason`/`code`/`trace`, tenant/plugin thật từ JWT hoặc `tenant_id=null`/`plugin_key='unauthenticated'`; JWT hợp lệ không header → 200, outbox tenant đúng; response lỗi đúng khuôn mẫu 4, không tiếng Việt. Code/test hotfix 32/32 PASS (30/30 bắt buộc + 2/2 Kafka/disabled) trên PostgreSQL/Redis/Kafka thật; QA retest Pending. |
| V-API-35 | Status API (TASK-621) | JWT form/tenant A + key của form tenant A → 200 `items[]` đúng thứ tự, `PENDING`/`APPLIED`/`FAILED`/`NOT_FOUND`; key tenant B/plugin khác → `NOT_FOUND`; > `max-keys`/rỗng/sai kiểu → 400; không trả `record`/answers; 4 khuôn mẫu, không tiếng Việt; mapping DLQ/timeout theo S-29. |
| V-API-36 | Target applier (TASK-621) | Dispatch token đúng tenant/target/event + body đúng → 200 `_TARGET_APPLIED` + `aggregate_id`; duplicate `event_id` → 200 cùng aggregate (hoặc 409 `_TARGET_DUPLICATE` được Core coi thành công); entity sai plugin/không TENANT → 403 `_TARGET_ENTITY_FORBIDDEN`; tenant/target lệch → 403; record rỗng → 400; lỗi tạm → 5xx để retry; fanout/user/data-plane token → 401/403; 4 khuôn mẫu. |
| V-API-37 | Event envelope (TASK-621) | `event_version=1.0`; requested/applied/failed đủ field bắt buộc; message cũ thiếu version parse như 1.0; `record` không có trong applied/failed; Kafka header `event_id`=payload=row id; không secret/PII trong log/audit; `record` chỉ field allowlist M-11. |
| V-API-38 | Settlement uniqueness/idempotency (TASK-621) | Cùng loại applied/applied hoặc failed/failed → 200 `_DUPLICATE`, `created=false`; khác loại applied↔failed → 409 `_ALREADY_SETTLED`; unique race 23505 map đúng; timeout + late applied: cùng loại no-op/khác loại 409, một settlement, audit; form status không đổi khi ack trùng; tenant A/B tách biệt. |
| V-API-39 | M-10 / `S-35` / `S-33` dispatch-only exposure (1.4) | `POST /api/v1/plugins/runtime/employee/api/v1/employee/internal-entity-write` (và path không prefix `api/` nếu cấu hình asset public) với user Bearer/plugin runtime token/service token thường (`aud=plugin-data`) → chạy `PluginInternalCommandPaths.isForbidden()` **trước** nhánh `asset=true` → 403 `PLUGIN_RUNTIME_PATH_FORBIDDEN`, không forward/rewrite, không target write/outbox, audit DENY; `fromServiceToken()` trên path khác từ chối JWT mang `aud=plugin-dispatch`/`dispatch_scope` (`401`); direct target call thiếu dispatch token → 401; dispatch token TTL > 60s fail-closed lúc startup (`S-33`); dispatch token sai tenant/target/aud/scope/event/exp → 401/403 `_TARGET_DISPATCH_FORBIDDEN`; token hợp lệ (`exp <= 60s`) → 200 một lần. |
| V-API-40 | M-11 producer/field authorization (1.3) | Producer không có entry `cross_plugin_writes` → 403 `_PRODUCER_FORBIDDEN`; field ngoài `fields[]`/`tenant_id` → 403 `_FIELD_FORBIDDEN`; target entity sai plugin/không TENANT → 403/404; không outbox/settlement/inbox; audit DENY đúng reason; target re-validate lần hai với cùng kết quả; không silent-skip. |
| V-API-41 | M-12 Phương án B (`CONF 1.3` A1) | Startup verify `ack-timeout-seconds` (1800s) > budget retry/DLQ (~1055s); ack muộn sau `ACK_TIMEOUT` trả 409 `CROSS_PLUGIN_WRITE_ALREADY_SETTLED`, status API giữ `FAILED` (không `LATE_APPLIED`); ops replay kiểm `plg_<plugin>_cross_plugin_inbox` không ghi trùng, audit + alert; ghi residual `R-S21-19`. |
| V-API-42 | S-29 status mapping (1.3) | Request `PENDING`/`PUBLISHED` không settlement → `PENDING`; `DLQ` không settlement → `FAILED` `_OUTBOX_DLQ`; settlement applied → `APPLIED`; settlement failed → `FAILED` + `error_code`; settlement thắng request row; query đúng tenant/producer, không full scan, không lộ tenant B; timeout job settle `_OUTBOX_DLQ` cho request DLQ. |
| V-API-43 | `S-30` Legacy proxy rollback (`T21-08`) | Khi `entity-write-proxy-retired=false` và `FORM_ENTITY_WRITE_MODE=PROXY`: Core `InternalEntityWriteProxyResource` forward tới target `POST /api/v1/internal/entity-write` ghi một lần qua inbox + M-11; bật `retired=true` → 410 `ENTITY_WRITE_PROXY_RETIRED`; public gate luôn trả 403. |
| V-API-44 | Platform guard, audit & `PluginDbHealthSummary` (`D-11`/`D-12`) | Rotate/revoke/mode bởi `SUPPORT_ENGINEER` → `403 PLATFORM_ACCESS_DENIED`; `SUPER_ADMIN` thành công và ghi audit `MODE_CHANGE`/`PLATFORM_ACCESS`; `pluginKey` không tồn tại → `404 PLUGIN_NOT_FOUND`; platform list `db-health`/`db-backups`/`db-restore-runs` trả đúng 3 success codes tương ứng; `GET /tenant/plugins/{pluginKey}/database` trả `health` object (`status`, `reported_at`, `stale_after`, `stale`) và `backup` object khớp `PluginDbConnectionStatus`. |

**Q14 evidence map:** V-API-01…34 chạy trên PostgreSQL/Redis thật; E2E gồm direct credential → backup proof/attestation → restore drill pre-provisioned → health → cross-tenant/plugin denial → DDL denial → credential leak scan; evidence/ảnh nhúng **một** `TR-S21-001` canonical. Reviewer độc lập không thay QA sign-off.

## 19. Câu hỏi mở

1. Có cần endpoint tenant tự rotate không? Đề xuất không; platform ops quản lý.
2. Có cần non-paginated list policy/role? Chưa trong Sprint 21.
3. `SecretString` dùng Jackson `@JsonValue` hay custom serializer? Developer chốt theo coding standards.
4. Upload backup trực tiếp bằng scoped storage credential hay qua Core relay? Đề xuất trực tiếp + credential create-only/TTL; nếu on-prem không cho outbound, Core relay là phương án dự phòng cần DES riêng.
5. **M-06 chốt:** drill DB/schema target do DBA/ops pre-provision (hoặc Core owner có `CREATEDB` tạo trước khi cấp `prs_*`); `prs_*` không tạo DB/schema; thiếu target/owner/`CONNECT` → fail-closed. Không còn tuỳ chọn dùng `prs_*` để tạo schema/DB.
6. Backup/restore có cần chạy async job/worker thay vì request đồng bộ? Đề xuất worker/job; complete endpoint chỉ ghi nhận/verify.
7. Có cần endpoint platform xem chi tiết artifact/checksum? Đề xuất metadata đủ; không cho tải dump qua API.
8. Proof max age/retention/drill interval cuối cùng do PM/QA chốt trong `TP-S21-001`.
9. **Audience/scope service JWT:** token data-plane hiện phát hành `aud=plugin-data`/`scope=TENANT`; M-10 đã tách **dispatch token** `aud=plugin-dispatch`/`dispatch_scope=CROSS_PLUGIN_WRITE` cho target applier, target bắt buộc verify. Token plugin→Core enqueue/settle vẫn dùng `aud=plugin-data` hiện hành; hardening enforce `aud`/`scope` toàn bộ internal endpoint là follow-up (không chặn M-10 vì target dispatch đã tách audience).
10. **mTLS plugin → Core:** chưa có hạ tầng trong Sprint 21; khi triển khai phải có ADR/thiết kế CA, client cert rotation và việc thay thế/bổ sung service JWT. Dispatch token dùng JWKS/public key Core; mTLS là lớp bổ sung sau.
11. **Fanout token cho internal endpoint khác:** `InternalWorkflowProxyResource`, `InternalEntityWriteProxyResource`, `InternalPluginEventResource`, `InternalTenantAdminsResource` còn nhận fanout token; PM cần cấp item riêng, không mở rộng hotfix BUG-326.
12. **`CrossPluginWritePayloadKey` (`OBS-05/06` — đã chốt 1.4):** `CrossPluginWritePayloadKey` bắt buộc bổ sung `DECISION("decision")`, `REASON("reason")`, `CODE("code")`, `TRACE("trace")` (tách biệt với `TRACE_ID("trace_id")`) để `CrossPluginWriteService` bỏ toàn bộ string literal (§3.1).
13. **Status push vs poll:** Sprint 21 chọn producer poll status khi đọc/submit lại (không có service token ngoài request); nếu cần cập nhật form row ngay cả khi không đọc, cần item callback/Event Hub riêng.
14. **Target applier HTTP vs Event Hub/Kafka consumer:** Sprint 21 chọn Core dispatcher gọi target applier (in-process handler hoặc HTTP) vì plugin runtime chưa có Kafka client/service token background; khi có hạ tầng, có thể chuyển target sang consumer riêng mà giữ envelope.
15. **Retention status:** chốt `status.retention-hours` (đề xuất 168) và retention `event_outbox` trong `TP-S21-001`; purge sớm → `NOT_FOUND`, form `FAILED` sau TTL.
16. **`M-12` Phương án B (đã chốt `CONF-S21-001` 1.3 A1):** giữ 4 trạng thái status API hiện hành (`PENDING`/`APPLIED`/`FAILED`/`NOT_FOUND`), không thêm `late`/`LATE_APPLIED`, xử lý ngoại lệ qua ops replay kiểm `plg_<plugin>_cross_plugin_inbox` + audit + alert, chấp nhận narrow residual `R-S21-19` (§3.1, §17, `DES-ARCH` §16.11).
17. **Manifest `cross_plugin_writes` (M-11):** field allowlist cuối cùng cho từng target/producer do business owner/PM chốt trong `plugin.json` trước rollout; baseline là đúng tập field applier hiện hành, không mở `*`/`tenant_id`. Target applier phải chứng minh build test khớp manifest.

## 20. Reopen amendment 2026-12-14 — gRPC contract, HTTP allowlist, xóa REST data

Nguồn: [ADR-S21-004](../../05_solutions/10_ADR-S21-004_rework_entity_repository_and_protocol.md) 1.0 mục 4–7. Các endpoint control-plane §4–§12 và 4 khuôn mẫu §13 giữ nguyên; mục này thay thế contract cho **data plane**.

### 20.1. Hợp đồng gRPC (thay REST data)

**Quyết định canonical (F-02):** dùng **MỘT** file `plugins/sdk/src/main/proto/cross_plugin_v1.proto`, package `openerp.crossplugin.v1`, phát hành cùng artifact `plugin-sdk` (`com.vn9melody.openerp.plugins:plugin-sdk`) để backend, `src/plugin-gateway` và 9 plugin cùng consume. Ba bản `plugin_data.proto` trùng bị xóa; health/ping gom thành `PluginHealthService.Ping`, **bỏ `Execute(query_id)`/`ExecuteBatch`** (không tái phạm descriptor chuỗi). Đây là nguồn duy nhất để Developer sinh stub typed; bảng dưới là field-level **code-complete** cho mọi service/rpc/message/rpc cần bởi ánh xạ 24 + X1…X12 (ADR-S21-004 §4.2/§4.2.1).

**Metadata bắt buộc (không nằm trong body, không tin client tự khai):** `x-openerp-tenant-id` (uuid), `x-openerp-plugin-key` (string), `x-openerp-trace-id` (string), `x-openerp-idempotency-key` (string) — lấy từ **mTLS + service token đã xác thực** qua `PluginMtlsInterceptor`/`PluginServiceIdentityResolver`; server interceptor từ chối nếu thiếu/lệch claim. Mọi `bytes .../json` dưới đây là DTO typed đã serialize, validate theo schema đăng ký (Entity Registry / event-type registry); **không** phải SQL/table/column string, type lạ → fail-closed. `code` = `UPPER_SNAKE_CASE` enum Java↔TS, không string literal.

> **B4 / bản 1.8 — credential thực tế của hop verify/notification:** câu mTLS ở trên là **target-state** của data plane cross-plugin. Riêng 2 hop `DocumentVerifyService.Verify` / `NotificationCommandService.NotifyOnboarding` trong rework này dùng metadata **`x-service-token`** (shared secret env-driven, so sánh constant-time `MessageDigest.isEqual`, **fail-closed 2 chiều**, không log token) trên channel `usePlaintext()`. **`B4 = service-token, KHÔNG mTLS`** — repo không provision cert/trust-store/keystore/mesh, QA **không** được đọc target-state mTLS thành mTLS đã có; mTLS là backlog hạ tầng có owner (PM/SRE), production phải set 3 env service-token cùng secret (`OPENERP_CROSSPLUGIN_GRPC_SERVICE_TOKEN`, `OPENERP_CROSSPLUGIN_DOCTPL_SERVICE_TOKEN`, `OPENERP_CROSSPLUGIN_NOTIFICATION_SERVICE_TOKEN`), unset/empty → receiver từ chối mọi call. Nếu production bắt buộc mTLS thật → PM mở Blocked item có owner. Không claim mTLS/PASS. Chi tiết [ADR-S21-004 1.6](../../05_solutions/10_ADR-S21-004_rework_entity_repository_and_protocol.md) §14.1.9.2 / [HANDOFF-S21-076](../../07_items/00_HANDOFF-S21-076_dev_b3_b4.md) §1.2.

```proto
syntax = "proto3";
package openerp.crossplugin.v1;
option java_multiple_files = true;
option java_package = "com.vn9melody.openerp.plugin.sdk.crossplugin.v1";

enum WriteStatus { WRITE_STATUS_UNSPECIFIED = 0; PENDING = 1; APPLIED = 2; FAILED = 3; NOT_FOUND = 4; }
enum TaskActionKind { TASK_ACTION_UNSPECIFIED = 0; APPROVE = 1; REJECT = 2; DELEGATE = 3; CLAIM = 4; }
enum NotifyLevel { NOTIFY_LEVEL_UNSPECIFIED = 0; INFO = 1; WARN = 2; }

service PluginHealthService { rpc Ping(PingRequest) returns (PingReply); }
service CrossPluginCommandService {
  rpc Enqueue(EntityWriteEnqueue) returns (EnqueueAck);
  rpc GetStatus(EntityWriteStatusQuery) returns (EntityWriteStatus);
}
service CrossPluginOpsService { rpc Replay(ReplayRequest) returns (ReplayAck); }
service WorkflowCommandService {
  rpc CreateInstance(WorkflowCreate) returns (WorkflowRef);
  rpc Act(TaskAction) returns (TaskActionAck);
}
service WorkflowQueryService { rpc GetInstance(WorkflowQuery) returns (WorkflowSnapshot); }
service WorkflowOpsService {
  rpc ScanSla(ScanSlaRequest) returns (ScanSlaReply);
  rpc BootstrapTenant(BootstrapTenantRequest) returns (BootstrapTenantReply);
}
service EmployeeQueryService { rpc OffboardingCheck(OffboardingQuery) returns (OffboardingResult); }
service TenantAdminQueryService {
  rpc List(AdminListQuery) returns (AdminList);
  rpc ListActiveTenants(TenantListQuery) returns (TenantList);
}
service ScopeProjectionService {
  rpc Upsert(ScopeProjectionUpsert) returns (ScopeProjectionAck);
  rpc Delete(ScopeProjectionDelete) returns (ScopeProjectionAck);
  rpc ReplaceClosure(DepartmentClosureReplace) returns (ScopeProjectionAck);
  rpc Rebuild(ScopeProjectionRebuild) returns (ScopeProjectionAck);
}
service DocumentVerifyService { rpc Verify(DocumentVerifyRequest) returns (DocumentVerifyResult); }
service NotificationCommandService { rpc NotifyOnboarding(OnboardingNotifyRequest) returns (OnboardingNotifyResult); }
service PluginCrossPluginDataService {
  rpc GetEmployeeAssignment(AssignmentQuery) returns (AssignmentList);
  rpc GetFormResponse(FormResponseQuery) returns (FormResponseView);
}

message PingRequest { string service = 1; }
message PingReply { bool ok = 1; string code = 2; string version = 3; }

message RecordRef { string record_type = 1; bytes typed_dto = 2; }
message EntityWriteEnqueue { string target_plugin = 1; string target_entity = 2; RecordRef record = 3; repeated string allowed_fields = 4; }
message EnqueueAck { bool accepted = 1; string code = 2; string event_id = 3; }
message EntityWriteStatusQuery { string event_id = 1; }
message EntityWriteStatus { string event_id = 1; WriteStatus status = 2; string code = 3; string error_code = 4; int64 updated_at_epoch_ms = 5; }
message ReplayRequest { string event_id = 1; string reason = 2; string actor_id = 3; }
message ReplayAck { bool replayed = 1; string code = 2; string event_id = 3; }

message WorkflowCreate { string definition_key = 1; bytes typed_context = 2; string source_ref_key = 3; string initiated_by = 4; }
message WorkflowRef { string instance_id = 1; string code = 2; int64 opened_at_epoch_ms = 3; }
message TaskAction { string task_id = 1; string actor_user_id = 2; TaskActionKind action = 3; string comment = 4; string target_step_node_id = 5; string target_user_id = 6; }
message TaskActionAck { string task_id = 1; string code = 2; bool applied = 3; }
message WorkflowQuery { string instance_id = 1; bool include_events = 2; }
message WorkflowTaskView { string task_id = 1; string node_id = 2; string status = 3; string assignee_user_id = 4; }
message WorkflowEventView { string event_id = 1; string event = 2; int64 at_epoch_ms = 3; }
message WorkflowSnapshot { string instance_id = 1; string definition_key = 2; string state = 3; repeated WorkflowTaskView tasks = 4; repeated WorkflowEventView events = 5; string code = 6; }
message ScanSlaRequest {}
message ScanSlaReply { int32 changes = 1; string code = 2; }
message BootstrapTenantRequest {}
message BootstrapTenantReply { string definition_key = 1; string code = 2; }

message OffboardingQuery { string user_id = 1; }
message OffboardingResult { bool last_owner = 1; bool last_admin = 2; bool platform_role = 3; int64 owner_count = 4; int64 admin_count = 5; repeated string platform_roles = 6; string code = 7; }
message AdminListQuery { bool active_only = 1; }
message AdminList { repeated string user_ids = 1; string code = 2; }
message TenantListQuery { string plugin_key = 1; }
message TenantList { repeated string tenant_ids = 1; string code = 2; }

message ScopeProjectionUpsert { string user_id = 1; string primary_branch_id = 2; string primary_department_id = 3; repeated string member_branch_ids = 4; repeated string managed_branch_ids = 5; repeated string department_ids = 6; int64 version = 7; }
message ScopeProjectionDelete { string user_id = 1; }
message ClosureEdge { string ancestor_id = 1; string descendant_id = 2; int32 depth = 3; }
message DepartmentClosureReplace { repeated ClosureEdge edges = 1; }
message ScopeProjectionRebuild {}
message ScopeProjectionAck { string code = 1; bool applied = 2; }

message DocumentVerifyRequest { string token = 1; }
// B3 / HANDOFF-S21-076 (bản 1.8): field 6–9 KHÔI PHỤC shape response public verify đã có
// trong QrVerifyResultDto (S16) trước khi hop Core→plugin chuyển REST→gRPC. Restoration,
// KHÔNG phải object/contract nghiệp vụ mới; fields 1–5 giữ nguyên. Giá trị map từ entity thật:
// masked_fields = entry "<field>=<value>" (edge dựng lại object), warnings = MÃ cảnh báo
// (không văn bản bản địa). Xem ADR-S21-004 1.6 §14.1.9.1.
message DocumentVerifyResult {
  bool valid = 1;
  string document_id = 2;
  string status = 3;
  string code = 4;
  int64 verified_at_epoch_ms = 5;
  string source_status = 6;
  int64 issued_at_epoch_ms = 7;
  repeated string masked_fields = 8;
  repeated string warnings = 9;
}
message OnboardingNotifyRequest { string recipient_email = 1; string invite_link = 2; string title = 3; string body = 4; string expires_at = 5; NotifyLevel level = 6; }
message OnboardingNotifyResult { string code = 1; bool notified = 2; string reason = 3; string user_id = 4; }

message AssignmentQuery { string entity_id = 1; string assignment_kind = 2; }
message AssignmentView { string user_id = 1; string role = 2; string branch_id = 3; }
message AssignmentList { repeated AssignmentView items = 1; string code = 2; }
message FormResponseQuery { string response_id = 1; bool include_files = 2; }
message FormResponseView { string response_id = 1; string form_key = 2; bytes typed_document = 3; repeated string file_ids = 4; string code = 5; }

// Kafka topics openerp.events / openerp.events.dlq — envelope/event typed, idempotent by event_delivery_id/event_id
message WorkflowInstanceCompleted { string change_request_id = 1; string business_key = 2; string outcome = 3; string comment = 4; }
message FormEntityWriteRequested { string event_id = 1; string target_plugin = 2; string target_entity = 3; RecordRef record = 4; repeated string allowed_fields = 5; }
message PluginBusinessEvent { string event_type = 1; string entity = 2; string aggregate_id = 3; bytes typed_payload = 4; }
message EventDeliveryEnvelope {
  string event_delivery_id = 1; string event = 2; string source_plugin = 3;
  string entity = 4; string aggregate_id = 5;
  oneof payload {
    WorkflowInstanceCompleted workflow_instance_completed = 6;
    FormEntityWriteRequested form_entity_write_requested = 7;
    PluginBusinessEvent plugin_business_event = 8;
  }
}
message EntityWriteApplied { string event_id = 1; string target_plugin = 2; string code = 3; int64 occurred_at_epoch_ms = 4; }
message EntityWriteFailed { string event_id = 1; string target_plugin = 2; string code = 3; string reason = 4; int64 occurred_at_epoch_ms = 5; }
```

**Ánh xạ rpc ↔ call-site (để Developer/QA đối chiếu):** #2/#16 → `Enqueue`; #13 → `GetStatus`; #5 → `Replay`; #3/#4 + Kafka settled → `EntityWriteApplied`/`EntityWriteFailed`; #10 X1/X12 → `CreateInstance`, X2 → `GetInstance`, X3 → `Act`, X4/X5/X6/X11 → `EventDeliveryEnvelope`/`PluginBusinessEvent` qua `openerp.events`; X7 → `ListActiveTenants`; X8 → `Verify`; X9 → `ScopeProjectionService.*`; X10 → `NotifyOnboarding`; A7 → `ScanSla`/`BootstrapTenant`; #11/X11 offboarding → `OffboardingCheck`; #12/#23 → `List`; #17/#24 → `Enqueue`/`CrossPluginCommandService` typed; #20/#21/#22 → Workflow services; assignment/form-response → `PluginCrossPluginDataService.*`. Không có rpc nào nhận `query_id` tự do hay SQL. Không trả secret/PII thừa; log ghi `code`/`event_id`/`trace_id`, không ghi `record`, email, token, checksum thô.

### 20.2. HTTP điều khiển thuần túy — allowlist giữ lại

| Endpoint/resource | Mục đích | Điều kiện |
| :--- | :--- | :--- |
| `PluginDbConnectionResource`: issue/revoke/rotate/`data-access-mode` | Cấp/xoay credential, đổi mode | Chỉ descriptor/secret reference một lần; tenant từ JWT; audit; không business payload |
| `PluginDbBackupResource`: start/complete/fail + list | Backup proof Q13 | Chỉ trạng thái/checksum/artifact key; không nội dung backup |
| `PluginDbRestoreResource`: start/complete + list | Restore drill Q13 | Chỉ run id/trạng thái; proof gate; không dữ liệu tenant |
| `PluginDbHealthResource`: push/list | Health aggregate AC-S21-11 | Chỉ status/metric; không PII |
| **A5** `PluginRuntimeGatewayResource` (`/api/v1/plugins/runtime/{pluginKey}/{path:.*}`, GET/POST/PUT/PATCH/DELETE) | Reverse proxy **browser→UI plugin** (Q12) | **Payload enumerate đầy đủ tại ADR-S21-004 §5.2 bảng A5** (HTML shell `Cache-Control: no-store`, asset tĩnh, `GET /signed-documents/{id}?tenant_id&sig` HMAC, POST/PUT/PATCH/DELETE user→own-plugin UI). Identity = user session/`SecurityContextService` hoặc signed link; **không** service-token data; `PluginInternalCommandPaths.isForbidden` chặn path nội bộ → 403 `PLUGIN_RUNTIME_PATH_FORBIDDEN` **trước auth**. Không phải cross-plugin data. |
| **A7** `WorkflowInternalResource` `/sla-scan`, `/tenant/bootstrap`; `FormInternalResource` `/tenant/bootstrap` | Scheduler/bootstrap control | Không field nghiệp vụ; ra `changes:int`/`definition_key`/`seeded:false`; service identity nội bộ + audit |
| **A8** `SupportSessionResource` `/api/v1/internal/support/sessions` | Platform support-session control | `ttl/reason/operator`, bootstrap secret, Caddy chặn public; không data tenant |
| **A7 (gọi tên đủ)** | 9 resource `*/tenant/bootstrap`: canonical `/internal/plugins/{catalog,employee,form,org-structure,workflow}/tenant/bootstrap` + legacy `/internal/tenant/bootstrap`, `/internal/tenant/{...}/bootstrap`, `/internal/bootstrap`, `WorkflowInternalResource`/`FormInternalResource` `/tenant/bootstrap`, `EmployeeResource:753` | Bootstrap control (seed defaults) | Không field tenant; ra `definition_key`/`seeded:false`/`changes:int`; chi tiết tại ADR-S21-004 §5.2 A7; nếu nhận payload nghiệp vụ → gRPC `WorkflowOpsService.BootstrapTenant` |
| **A9** | Đường **ngoài cross-plugin** (gọi tên): `AttendanceIngestResource POST /api/v1/attendance-ingest/{deviceCode}`, `PublicDocumentVerifyResource GET /api/v1/public/document-verify/{token}` (edge browser→Core), `EmployeeResource POST /internal/documents/{id}/scan-result` | Device/middleware→Core (device secret + nonce), public edge, user→own-plugin UI (guard `employee:document:manage`; grep source không có outbound cross-plugin caller) | **Không tính AC-S21-18** (scope = cross-plugin data). Field thực tế + điều kiện convert (device→Kafka `AttendancePunchIngested` idempotency=nonce; scan→gRPC `EmployeeDocumentService.RecordScanResult` trong proto canonical) tại ADR-S21-004 §5.2 A9 |

Ngoài allowlist A1–A9 này, mọi HTTP còn lại phải có ADR/CONF mới; `OnboardingNotificationClient` (X10), `PluginEventPublisher` (X11), event receivers (X4–X6) và **catalog fanout X13** (`PluginFanoutService`→`SystemCatalogSyncResource`) chuyển gRPC/Kafka (có business payload). A5 chỉ giữ nếu QA grep chứng minh không forward business data/service-to-service; vi phạm → thu hồi A5, đưa vào deletion list (F-06). **HTTP hạ tầng** (MinIO/Vault/OCI registry/Captcha/S3 backup) là outbound tới dịch vụ hạ tầng, **không** cross-plugin data, miễn trừ có field/lý do tại ADR-S21-004 §5.3 — **không** tính vào AC-S21-18.

### 20.3. REST data endpoints bị xóa (đối chiếu AC-S21-18)

`/api/v1/internal/entity-write/**` · `/api/v1/internal/cross-plugin-writes/**` (request/status/applied/failed) · `/api/v1/platform/cross-plugin-writes/**` · `/api/v1/employee/internal/entity-write` · `/api/v1/catalog/internal/entity-write` · `/api/v1/employee/internal-entity-write` · `/api/v1/catalog/internal-entity-write` · `/api/v1/internal/workflow/**` (data paths) · `/api/v1/internal/employees/{userId}/offboarding-check` · `/api/v1/internal/tenant-admins` · `/api/v1/internal/plugin-events` HTTP publish · `/api/v1/internal/notifications/onboarding-invite` HTTP · **bổ sung F-01 1.1 (X1…X12):** `/api/v1/workflow/internal/instances`, `/instances/{id}`, `/tasks/{id}/actions`, `/events` · `/api/v1/workflow/internal-events` · `/api/v1/employee/internal-events` · `/api/v1/attendance/internal/events` · `/api/v1/internal/tenants` · `/api/v1/doctpl/internal/verify/{token}` (chỉ hop Core→plugin; edge public ở A9) · `/api/v1/internal/scope-projections/**`, `/api/v1/internal/department-closure/**` · **bổ sung F-01 1.2 (X13, catalog fanout):** `/internal/system-catalog/snapshot`, `/internal/system-catalog/sync`, `/internal/system-catalog/tenant-sync` (receiver `SystemCatalogSyncResource`) + mọi call-site `HttpClient`/`gatewayService.baseUrl(path)` trong `PluginFanoutService` + trigger `/api/v1/platform/plugins/catalog/fanout`, `/catalog/tenants/{tenantId}/sync`; xóa header `X-Plugin-Fanout-Token`. Thay thế bằng Kafka/outbox sự kiện `CatalogSnapshotRequested`/`CatalogSnapshotPublished`/`CatalogSnapshotApplied`/`CatalogTenantSyncRequested`/`CatalogTenantSyncApplied` trên `openerp.events`, idempotency inbox `(event_id,tenant_id)`.

Grep **toàn source tree** (`src/backend`, `plugins`, `src/plugin-gateway`, `src/frontend`) phải quét **cả hai**: (1) khai báo `@Path` resource **và** (2) path-string call-site (`HttpClient`/gateway `baseUrl + path`) — kỳ vọng **0 cross-plugin data call-site**. Đối chiếu phân loại đầy đủ tại ADR-S21-004 §4.2.2 (G/K/C/O): data → gRPC canonical/Kafka (đã xóa path); control → allowlist A1–A9; ngoài cross-plugin → A9/§5.3 (có field thực tế). A9 (device/public edge/user-UI) và hạ tầng §5.3 (MinIO/Vault/OCI/Captcha/S3) **không tính** AC-S21-18; nếu QA đưa A9 vào scope thì path tương ứng phải có contract Kafka/gRPC. `check-docs`/build script không được tính miễn trừ. AC-S21-18 chỉ Pass khi grep = 0.

### 20.4. Response patterns, ResponseKey, error codes (giữ nguyên)

- Mọi HTTP control-plane vẫn dùng đúng 4 khuôn mẫu [api_standards.md](../../../../../.agents/rules/api_standards.md) mục 2: Single `{success,code,message,params,data}`, Paginated `{items,page,size,total_items,total_pages}`, List `{items}`, Error `{success:false,code,message,params,errors:[{field,code,params}],timestamp}`; **không** đổi tên field, không hardcode tiếng Việt vào `errors`.
- `ResponseKey` cho mọi payload key; DTO record định kiểu, cấm `Map<String,Object>` cho business data; enum Java ↔ TypeScript 1-1. Với gRPC, dùng enum sinh từ proto + `code` UPPER_SNAKE_CASE tương đương để frontend tra i18n.
- Mã lỗi reopen: `CROSS_PLUGIN_DATA_REST_FORBIDDEN` (call-site REST data bị chặn), `PLUGIN_ENTITY_TYPE_MISMATCH`, `PLUGIN_DATA_ACCESS_STRING_FORBIDDEN`, `CROSS_PLUGIN_GRPC_UNAVAILABLE`, `CROSS_PLUGIN_EVENT_DUPLICATE` (200 `_DUPLICATE`)/`_ALREADY_SETTLED` (409) giữ nguyên; `PLUGIN_RUNTIME_PATH_FORBIDDEN` giữ cho path cũ.
- **Catalog fail-closed canonical (F-04)** — thay các tên `PLUGIN_READ_REPLICA_LAG_FORBIDDEN`/`PLUGIN_READ_REPLICA_UNAVAILABLE`/`PLUGIN_DB_READ_UNAVAILABLE`/`PLUGIN_DB_REPLICA_UNAVAILABLE` (chỉ alias lịch sử): `PLUGIN_DB_READ_REPLICA_LAG`, `PLUGIN_DB_READ_REPLICA_UNAVAILABLE`, `PLUGIN_DB_READ_REPLICA_LAG_UNKNOWN`, `PLUGIN_DB_READ_FALLBACK_PRIMARY` (decision `PRIMARY_FALLBACK`, explicit + audited), `PLUGIN_DB_READ_HARD_ERROR` (decision `HARD_ERROR`), `PLUGIN_DB_ROUTE_FAILED`. Enum Java `PluginDbReadFailureCode` ↔ TypeScript `PluginDbReadFailureCode`; i18n khóa `plugin.db.read.failure.<CODE>` / `plugin.db.read.decision.<CODE>`; không hardcode tiếng Việt vào `errors`. Probe lag (nguồn/frequency/`unknown`→fail-closed/injection) tại DES-DB §17.2 + ADR-S21-004 §7.1.1. Ngưỡng chờ O-R21-05.
- Không secret/PII trong log/trace/error; audit ghi actor/tenant/plugin/trace/code, không record/email/token/checksum thô; S-07 retention/redaction giữ nguyên.

## 21. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-08 | Draft contract issue/revoke/list/rotate/mode/status; 4 khuôn mẫu; error catalog; ResponseKey/DTO/enum; SDK config | `sdlc-architect` theo HANDOFF-S21-002 1.2; Self-reviewed; chưa Design ready |
| 0.2 | 2026-12-08 | PM review D04: ghi rõ API không cấp contract grant; grant thuộc provisioning cho role ổn định; đồng bộ phiên bản input | PM review tại READ-S21-001 0.4 §10.3; Self-reviewed |
| 0.3 | 2026-12-08 | Q13/Q14 theo CONF 1.1: thêm endpoint 8–16 backup run/proof/fail, restore/drill, health; mục 10–12 contract/4 khuôn mẫu/lỗi; ResponseKey/DTO/enum; SDK config; V-API-16…25; không trả dump/secret | `sdlc-architect` theo HANDOFF-S21-002 1.5; Self-reviewed; chưa Design ready/Approved |
| 0.4 | 2026-12-08 | Remediation REV-S21-001: `settings_status` trong issue/status; lỗi `PLUGIN_DB_LOG_SETTINGS_PENDING` (M-02) và `PLUGIN_DB_PROVISIONER_NOT_READY` (M-05); `SETTINGS_STATUS` ResponseKey; V-API-26…28; giữ 4 khuôn mẫu, không đổi contract version | `sdlc-architect` theo HANDOFF-S21-002 1.6; REV-S21-001 1.0; Self-reviewed; **chưa Design ready/Approved** |
| 0.5 | 2026-12-08 | Remediation REV-S21-001 1.1: **M-06** restore target pre-provisioned (`restore_strategy`, `target_preprovisioned`, lỗi `_SCHEMA_NOT_READY`/`_OWNER_NOT_MIGRATED`, `prs_*` không tạo DB/schema) và **M-07** proof attestation nội bộ §10.6 (không HTTP, token one-time/TTL/scope, lỗi token/checksum/key); rà S-11…S-22; consistency pass bổ sung DTO/ResponseKey `restore_strategy`/`target_preprovisioned`, enum action proof/verifier, V-API-29/30; giữ 4 khuôn mẫu, không đổi contract version 1.0 | `sdlc-architect` theo HANDOFF-S21-002 1.8; REV-S21-001 1.1; Self-reviewed; **chưa Design ready/Approved** |
| 0.6 | 2026-12-08 | **M-06 remediation theo evidence runtime `evidence_rev_1_2`:** §11.1 `--role=<schema>_owner` cho drill/production; preflight DB/schema/owner/`SET`/object/PUBLIC; production drop `api_*_v` trước + post-restore re-grant ACL/reprovision trước `VERIFIED`; §11.2 complete chỉ `VERIFIED` sau grant/reprovision; §11.3 error mapping `_SCHEMA_NOT_READY`/`_OWNER_NOT_MIGRATED`/`_ROLE_UNAVAILABLE`/`_VERIFY_FAILED`; §18 V-API-29 cập nhật + V-API-31/32. M-07 giữ 0.5, không thiết kế lại; API runtime Not Run. | `sdlc-architect` theo HANDOFF-S21-004 1.0; REV-S21-001 1.1 + `09_review/evidence_rev_1_2/02_m06_restore_drill_output.log`; Self-reviewed; **chưa Design ready/Approved** |
| 0.8 | 2026-12-08 | **S-26 closure (Medium):** thêm 3 action `RESTORE_CONTRACT_VIEW_DROP`/`_REPROVISION`/`_REPROVISION_SKIPPED` vào enum `PluginDbCredentialAction` (Java ↔ TS); ghi rõ `action varchar(64)` + migration idempotent tại DES-DB §3.5; `detail.error_code` chỉ là mã lỗi gốc, không thay `action`; §11.2/§14.3/§18 V-API-33. **S-25:** đồng bộ refs ADR-002/ADR-003/DES-ARCH/DES-DB 0.8, REV 1.3, HANDOFF-004 1.2; HANDOFF-002 1.9 chỉ lịch sử. Actual PG16.16 `06_designs/db/evidence_0_8/01_s26_audit_action.log`. Không đổi 4 khuôn mẫu/contract version 1.0. | `sdlc-architect` theo HANDOFF-S21-009 1.0; REV-S21-001 1.3 §0.9.8; REV `05_audit_action_gap_output.log`; Self-reviewed; **chưa Design ready/Approved/Closed** |
| 1.0 | 2026-12-08 | **BUG-326 auth hardening (phương án 1):** thêm §3.1 endpoint nội bộ `/api/v1/internal/cross-plugin-writes` — chỉ `PLUGIN_SERVICE` JWT/mTLS, tenant/plugin từ JWT; cấm `X-Plugin-Fanout-Token` (403 `_FANOUT_FORBIDDEN`); `X-Tenant-Id`/`X-Plugin-Key` lệch JWT → 403 `_TENANT_MISMATCH`/`_SOURCE_MISMATCH`; 401 `_SERVICE_TOKEN_*`/`_TENANT_REQUIRED`; audit DENY `REQUEST_DENIED`/`FAILED`, `REQUIRES_NEW`, không dùng header làm identity; V-API-34; ResponseKey `EVENT_ID`/`CREATED`; **không đổi response success**, giữ 4 khuôn mẫu/contract version 1.0. Nội dung 0.8 giữ nguyên. | Người dùng/điều phối viên chốt 2026-12-08 (qua PM); HANDOFF-S21-015 1.0; BUG-326 0.2; ADR-S21-003 1.0 §2.2.4; `TR-S21-001` 1.2; `sdlc-architect`; Self-reviewed; **chưa Design ready/Approved** |
| 1.1 | 2026-12-09 | **Alignment sau code review (không đổi response success/contract version):** §3.1 fanout header khác rỗng → 403 bất kể JWT; thứ tự kiểm fanout trước service JWT; 401 dùng mã hiện hữu `UNAUTHORIZED`/`TENANT_CONTEXT_REQUIRED`/`CROSS_PLUGIN_WRITE_SOURCE_REQUIRED` và bỏ các mã 401 mới chưa triển khai; audit wire key `decision`/`reason`/`code`/`trace`, chỉ 403 ghi audit, follow-up `CrossPluginWritePayloadKey`; ghi rõ `scope`/`aud` chưa enforce; V-API-34 cập nhật theo code/test 32/32 PASS; Design ready vẫn NOT READY. | Code/test BUG-326 0.3 (`InternalCrossPluginWriteResource`, `CrossPluginWriteService`, `CrossPluginWriteInternalResourceTest`); ADR-S21-003 1.1; HANDOFF-S21-015 1.0; nguồn quyết định 2026-12-08/09; `sdlc-architect`; Self-reviewed; **chưa Design ready/Approved** |
| 1.2 | 2026-12-09 | **TASK-621 (HANDOFF-S21-019):** thêm §3.2 status API (non-paginated list, producer poll), §3.3 target applier contract (Core → plugin, idempotent inbox, không plugin→plugin REST), §3.4 event envelope `form.entity.write.*` (`event_version=1.0`, PII/log rules); endpoint list 18/19, auth rows, 4 khuôn mẫu, ResponseKey/DTO/enum `CrossPluginWriteStatus`/`FormEntityWriteStatus`, error catalog, V-API-35…38; additive, không đổi §3.1/contract version 1.0. | `sdlc-architect` theo HANDOFF-S21-019 1.0; ADR-S21-003 1.1; DES-ARCH 0.9; DES-DB 0.9; TASK-621 0.1; Self-reviewed; **chưa Design ready/Approved** |
| 1.3 | 2026-12-09 | **Remediation REV-S21-001 1.4/HANDOFF-S21-023:** M-10 §3.3 dispatch-only + dispatch token `aud=plugin-dispatch`/`dispatch_scope`/tenant/target/event + target verify chữ ký/claim + network + lỗi `PLUGIN_RUNTIME_PATH_FORBIDDEN`/`_TARGET_DISPATCH_FORBIDDEN`; M-11 §3.1/§3.3 allowlist `cross_plugin_writes`, 403 `_PRODUCER_FORBIDDEN`/`_FIELD_FORBIDDEN`/`_TARGET_*`, audit DENY, target re-validate không silent-skip; M-13 §3.1/§16 duplicate settlement cùng loại 200 `_DUPLICATE`/khác loại 409 `_ALREADY_SETTLED` + unique race; M-14 đầu vào CONF 1.2; S-29 §3.2 bảng mapping/query DLQ/timeout; V-API-39…42; M-12 vẫn blocker chưa duyệt; Design ready NOT READY. | HANDOFF-S21-023 1.0; REV-S21-001 1.4; CONF-S21-001 1.2; ADR-S21-003 1.1; DES-ARCH 0.10; DES-DB 0.10; TASK-621 0.3/TASK-622 0.2/TASK-623 0.2; Self-reviewed; **chưa Design ready/Approved** |
| 1.4 | 2026-12-12 | **Hoàn thiện 100% API contract (`HANDOFF-S21-028` & `CONF-S21-001` 1.3):** chốt `M-12` Phương án B (§3.1/§17/§18 `V-API-41`); khóa `OBS-05/06` (`CrossPluginWritePayloadKey` thêm `DECISION`/`REASON`/`CODE`/`TRACE`); chốt `S-35` (§3.3 gate `isForbidden` trước nhánh `asset=true` & từ chối `aud=plugin-dispatch` ngoài dispatch path) và `S-33` (`dispatch-token-ttl-seconds` `min 30 / max 60` + fail-closed startup); chốt `S-30` (§3.3 legacy target `POST /api/v1/internal/entity-write` cho `T21-08` khi `entity-write-proxy-retired=false`, `V-API-43`); đồng bộ code cho §2/§8/§9/§12/§16 (`SUPER_ADMIN`/`SUPPORT_ENGINEER` guard, `404 PLUGIN_NOT_FOUND`, audit `MODE_CHANGE`/`PLATFORM_ACCESS`, `GET /database` trả `health` object `PluginDbHealthSummary` + `backup`, 3 platform list success codes `PLUGIN_DB_HEALTH_LIST_SUCCESS`/`_BACKUP_LIST_SUCCESS`/`_RESTORE_RUN_LIST_SUCCESS`, `V-API-44`). Chờ `REV-S21-001` 1.6. | `CONF-S21-001` 1.3 (A1, A3); `HANDOFF-S21-028` 1.0; `REV-S21-001` 1.5; `TR-S21-001` 1.4 (`OBS-05/06`); `SOL` 1.0; `ADR-003` 1.2; `DES-ARCH` 0.12; `DES-DB` 0.12; code `PluginDbDataAccessModeService`, `PluginDbConnectionResource`, `PluginDbHealthResource`, `PluginDbBackupResource`, `PluginDbRestoreResource`, `PluginDbConnectionStatus`, `PluginErrorCode`, `PluginInProcessGateFilter`; Self-reviewed (`Ready for Independent Review`) |
| 1.5 | 2026-12-14 | **Reopen amendment:** thêm mục 20 — proto gRPC typed cho cross-plugin read/write (gom 3 bản trùng, cấm `Execute(query_id)` làm data plane), HTTP allowlist control-plane, danh sách REST data endpoints bị xóa (24 call-site), giữ 4 response patterns/`ResponseKey`/DTO enum + i18n, bổ sung error codes reopen, cấm secret/PII trong log. Header note đánh dấu 1.4 data-plane lỗi thời. | Chỉ thị người dùng 2026-12-14 ([RAW-S21-002](../../01_raw_notes/03_RAW-S21-002_reopen_directive_2026_12_14.md) mục 1); [CONF-S21-001](../../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) 1.4; [ADR-S21-004](../../05_solutions/10_ADR-S21-004_rework_entity_repository_and_protocol.md) 1.0; [api_standards.md](../../../../../.agents/rules/api_standards.md); `sdlc-architect` Self-reviewed; **Draft/Proposed, Pending** |
| 1.6 | 2026-12-14 | **Sửa F-01/F-02/F-04/F-06:** §20.1 proto **code-complete** — một file canonical `cross_plugin_v1.proto` trong `plugin-sdk`, mọi service/rpc/message/field/enum/oneof + ánh xạ rpc↔call-site (bỏ `Execute(query_id)`); metadata từ mTLS/token; §20.2 allowlist A5 enumerate route/payload + A7/A8; §20.3 deletion list +12 path; §20.4 catalog `code` fail-closed canonical (enum Java↔TS, i18n). Giữ 4 response patterns/`ResponseKey`/DTO/redaction. | `REV-S21-003` 1.0 F-01/F-02/F-04/F-06; [HANDOFF-S21-042](../../05_solutions/12_HANDOFF-S21-042_architect_review_remediation.md) 1.0; spot-check source read-only; `sdlc-architect` Self-reviewed; **Draft/Proposed, Pending re-check** |
| 1.7 | 2026-12-14 | **Đóng riêng F-01 (HANDOFF-S21-043 1.0), giữ FAIL 1.0/1.1 & F-02…F-08:** §20.3 thêm X13 catalog fanout `/internal/system-catalog/{snapshot,sync,tenant-sync}` → Kafka `CatalogSnapshot*`/`CatalogTenantSync*` (`openerp.events`, inbox) + trigger/platform + call-site `HttpClient`; grep quét **cả `@Path` lẫn path-string**, kỳ vọng 0 data call-site; §20.2 thêm A9 (device/public edge/user-UI, field + điều kiện convert) + gọi tên 9 bootstrap + miễn trừ hạ tầng (ADR §5.3). Không 3 proto, không `query_id`, không đổi scope/AC, không đụng F-02…F-08. | `REV-S21-003` 1.1 F-01; [HANDOFF-S21-043](../../05_solutions/13_HANDOFF-S21-043_architect_f01_narrow.md) 1.0; grep source read-only; `sdlc-architect` Self-reviewed; **Draft/Proposed, Pending re-check 1.2** |
| 1.8 | 2026-12-15 | **Reconciliation hẹp B3/B4 (HANDOFF-S21-079), không đổi scope/AC/contract nền:** §20.1 `DocumentVerifyResult` field 6–9 (`source_status`/`issued_at_epoch_ms`/`masked_fields`/`warnings`) được **khôi phục** — restoration của public `QrVerifyResultDto` (S16) trước khi hop Core→plugin sang gRPC, **KHÔNG object/endpoint/bảng/cột/migration mới**; fields 1–5 giữ nguyên. §20.1 thêm note credential thực tế: B4 = `x-service-token` trên `usePlaintext()`, **KHÔNG mTLS** (mTLS = target-state/backlog hạ tầng có owner, production set 3 env cùng secret); QA không đọc target-state thành mTLS đã có. Không claim mTLS/PASS; V-S21-100 cập nhật tại ADR-S21-004 1.6. | [HANDOFF-S21-079](../../05_solutions/17_HANDOFF-S21-079_architect_contract_reconcile.md) 1.0; [HANDOFF-S21-076](../../07_items/00_HANDOFF-S21-076_dev_b3_b4.md) 0.1; QA `TR-S21-001` 2.1 blocker B3 + coordinator 2026-12-14; `cross_plugin_v1.proto`; [S16 API](../../../sprint_16_plugin_document_template/06_designs/api/01_DES-API-S16-001_document_template_api.md) §QR Verify; `sdlc-architect` Self-reviewed; **Draft/Proposed, Pending PM đối soát + reviewer + QA; không self-approval** |
