# Hướng Dẫn Xây Dựng Một Plugin Mới (Plugin Development Guide)

> **SUPERSEDED (2026-12-17) — Lịch sử, không còn hiệu lực cho phát triển mới.** Theo [ADR-S22-001](../sprints/sprint_22_modular_monolith/05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md) 1.0 + chỉ thị người dùng 2026-12-17, open-erp chuyển sang **Modular Monolith SME**: module nghiệp vụ là Maven library in-process trong `src/backend`, không còn `plugin.json` runtime/plugin lifecycle/deployer/container/gRPC/Kafka data plane/schema `tenant_<id8>_<plugin>`. Hướng dẫn hiện hành: **[create_new_module_guide.md](create_new_module_guide.md)** · [coding_standards.md](coding_standards.md) · [SYSTEM_BLUEPRINT.md](../system/architecture/SYSTEM_BLUEPRINT.md). Nội dung dưới đây giữ nguyên làm lịch sử Sprint 05/06/20/21.

Tài liệu này hướng dẫn tạo và phát triển plugin bằng CLI chung **`@open-erp/cli`** (khuyến nghị), kèm cấu trúc tham chiếu khi cần chỉnh tay.

> **Sprint 21 — plugin direct DB (rework 2026-12-14).** Template CLI 2.0 hiện vẫn sinh plugin zero-DB (dữ liệu qua `PluginDataClient`/Gateway) để giữ tương thích 9 plugin. Mô hình direct DB đã được làm lại: truy cập dữ liệu qua **Entity/Repository của framework** (`@Entity`/`@Table`/`@Column` + `PanacheRepositoryBase` + `@RegisterEntity`) trong `pu-<plugin>`, artifact `com.vn9melody.openerp.plugins:plugin-persistence-spi`; cross-plugin data **chỉ gRPC canonical `cross_plugin_v1.proto` hoặc Kafka/outbox — ZERO REST**; ghi primary/đọc replica fail-closed; rollback về `GATEWAY` gRPC qua `openerp.plugin.db.direct-enabled=false` (không REST proxy/S-30). Dual-mode `GATEWAY → SHADOW_READ → DIRECT → GATEWAY` dùng `plugin.data.mode`. Manifest **2.2** không còn `queries`/`table`/`columns` descriptor cho data access. Scale-out **chưa chứng minh được** (câu trả lời AC-S21-20 là **KHÔNG** trên host đơn 8-vCPU, kèm blocker/owner). Sprint 21 **CLOSED 2026-12-15** (`TR-S21-001` 3.0 PASS sign-off; `REV-S21-002` 5.0). Trước khi tự chuyển plugin sang direct DB, đọc [plugin_db_direct_access_guide.md](plugin_db_direct_access_guide.md); không sửa tay generated code để "giả lập" direct DB.

---

## 1. Cài đặt CLI

```bash
npm i -g @open-erp/cli
# hoặc dùng npx
npx @open-erp/cli help
```

Yêu cầu: Node.js ≥ 20. CLI **zero-dependency**, không cần cài thêm gói.

---

## 2. Tạo dự án plugin (template 2.0)

```bash
# Trong monorepo (khuyến nghị — dùng @shared)
npx @open-erp/cli create --id open-erp-sales --name "Bán Hàng" \
  --packaging image --with-web --target plugins/open-erp-sales --non-interactive

# Hoặc mở wizard tương tác
npx @open-erp/cli
```

CLI sinh plugin zero-DB gồm:

```
plugins/open-erp-sales/
├── plugin.json                 # Manifest 2.0: schema_version, entities/fields,
│                               # relations, queries, migrations, ui_manifest
├── pom.xml                     # Quarkus + plugin-sdk; không JDBC/Panache/Flyway
├── src/main/java/...           # POJO + DTO + service/resource dùng PluginDataClient
├── migrations/V1.0.0__initial_schema.sql
├── src/test/java/...           # Test mẫu (JUnit 5 + RestAssured, PostgreSQL/Redis thật)
├── web/                        # Angular 22 WC: screen + header contribution
├── deploy/Dockerfile + k8s.yaml
├── ci/github-actions.yml
└── README.md
```

> **DB/security do core quản trị (zero-DB plugin)**: core deployer cấp schema, chạy migration bundle và inject `PLUGIN_DATA_GATEWAY_URL`, `PLUGIN_DATA_TLS_*` qua env. Plugin **không** khai báo URL/user/password, không dùng datasource/EntityManager/Flyway/Panache/repository, model là POJO. `plugin.json` khai báo `entities[].storage_scope` (`TENANT`/`CORE`), `relations`, `queries` (query DSL), `ui_manifest` và `migrations` (file + SHA-256); DDL đặt trong `migrations/` của plugin và được core chạy trong schema riêng của tenant. Service token được gateway mint theo từng request (`X-Plugin-Service-Token`), không dùng `TENANT_ID`/`PLUGIN_SERVICE_TOKEN` cố định.
> **Quyền**: đăng ký mã `domain:resource:action` trong `plugin.json`; khi cài, TENANT_OWNER nhận quyền tự động.
> **Read/write path P3–P4.1 (2026-10-28)**: plugin đọc/ghi qua `PluginDataClient` bằng `queries` descriptor trong `plugin.json` (không gửi SQL); cache Redis do **plugin tự quản lý** với namespace riêng, TTL ngắn và generation invalidation sau write. Write dùng idempotency key + `ExecuteBatch`; import, seeder và system fan-out cũng đã qua gateway. Descriptor WRITE scope `TENANT` có thể khai báo `"system_row": true` để ghi/đọc đúng các row `tenant_id IS NULL` trong schema của chính plugin (dùng cho seeding/fan-out system data; core từ chối nếu có join hoặc scope khác TENANT). Xem [TASK-402](../sprints/sprint_05_catalog_plugin/07_items/TASK-402_plugin_data_gateway_grpc.md).
> **Direct DB (Sprint 21 scope mở lại, CLOSED 2026-12-15)**: plugin dùng `@Entity`/`PanacheRepositoryBase<Entity, ID>` trong `pu-<plugin>` (SPI `plugin-persistence-spi`), schema `tenant_<id8>_<plugin>` do `TenantSchemaResolver` theo `(tenant, plugin)` set qua `SET LOCAL search_path` do Core trong JTA. **Không** khai báo bảng/cột bằng chuỗi: 0 `PluginSqlQuery`/SQL builder/`queryPage(string)`/`ResponseKey`-map cho data access (manifest 2.2: 0 `queries`/`table`/`columns`); query động dùng named/typed query hoặc Criteria, predicate là bound parameter. Nạp liên plugin/bulk dùng `pageThrough`, cấm `size=100`. Cross-plugin data chỉ gRPC typed (`cross_plugin_v1.proto`) hoặc Kafka/outbox; HTTP control-plane A1–A9 không mang payload. Đọc `api_*_v`/`core_read.*` là DB-level view bằng credential plugin (không REST/gRPC). Không credential tĩnh, không DDL runtime, DDL/migration do Core sở hữu. Plugin-side health/backup/restore dùng `PluginDbHealthReporter`/`PluginDbBackupClient`/`PluginDbRestoreClient`. Xem [plugin_db_direct_access_guide.md](plugin_db_direct_access_guide.md).

---

## 3. Sinh mã trong dự án

```bash
# Entity + migration + quyền + query descriptor + checksum
npx @open-erp/cli generate entity --name Invoice --fields "code:string:required+unique,total:decimal,status:string"

# Field / quan hệ (FK self hoặc soft-ref Core/plugin)
npx @open-erp/cli generate field --entity Invoice --name status --type enum --enum-values ACTIVE,INACTIVE
npx @open-erp/cli generate relation --entity Invoice --name customer --target core.user --storage SOFT_REF

# CRUD Angular (list + drawer) + Java DTO/service/resource + queries + screen
npx @open-erp/cli generate crud --entity Invoice

# Màn hình riêng (menu + route + i18n) — WC/MF
npx @open-erp/cli generate menu --route /apps/open-erp-sales --title-key PLUGIN_SALES_MENU

# UI Contribution nhúng vào slot Core
npx @open-erp/cli generate ui-contribution --slot core.layout.header.actions --render-mode web-component
```

- Quy ước ID: lowercase kebab-case, 3–50 ký tự, không trùng `core`, `iam`, `platform`, `organization`, `plugins`.
- `generate` merge an toàn vào `plugin.json`; file mã nguồn đã tồn tại cần `--force`.
- `--render-mode` chỉ nhận `web-component` hoặc `module-federation`; **iframe không còn được hỗ trợ**.
- Core **không hardcode menu plugin**: đọc `ui_manifest.screens`, map `route`/`title_key`/`permission` thành menu và mount qua host cố định `/settings/apps/:pluginKey`.
- Contribution đọc context (`theme`, `language`, `tenant`, `user`, `permissions`) và phát event `op:navigate`/`op:notify`/`op:resize`; Core là bên render slot.
- Entry/static asset tải qua gateway với `plugin_token` ngắn hạn; API calls dùng JWT Core.

---

## 4. Kiểm tra, đóng gói và chạy local

```bash
npx @open-erp/cli validate            # offline: manifest/field/relation/slot/checksum
npx @open-erp/cli validate --core-url http://localhost:8088 --token "$OPENERP_TOKEN"
npx @open-erp/cli upgrade --check     # MISSING/OUTDATED/CUSTOMIZED so với template 2.0
npx @open-erp/cli upgrade --apply --yes  # backup .open-erp/upgrade-*; không ghi đè file custom
npx @open-erp/cli package --with-web  # build + checksum SHA-256 + dist/release-manifest.json
npx @open-erp/cli dev --core-url http://localhost:8088
npx @open-erp/cli link --repo git@github.com:org/open-erp-sales.git --id open-erp-sales
```

- `package` tạo `dist/plugin-backend.jar`, `dist/web/`, `dist/checksums.txt`, `dist/release-manifest.json` để đăng ký với Plugin Manager (kênh Docker/registry hoặc JAR bundle upload).
- `dev` sinh `docker-compose.dev.yml` (Postgres dev + container plugin + biến `PLUGIN_DATA_GATEWAY_URL`, `PLUGIN_DATA_TLS_CA/CERT/KEY`, `PLUGIN_SCOPE`, `CORE_DEV_URL`); service token do gateway mint theo request, không cấu hình `TENANT_ID`/`PLUGIN_SERVICE_TOKEN` cố định. Chạy `docker compose -f docker-compose.dev.yml up -d` hoặc thêm `--run`.
- Khi dùng direct DB (Sprint 21 scope mở lại, CLOSED 2026-12-15): dùng PostgreSQL/Redis thật, depend `plugin-persistence-spi` + `quarkus-hibernate-orm-panache`/`quarkus-jdbc-postgresql`, cấu hình PU `quarkus.hibernate-orm."pu-<plugin>".datasource/multitenant=DATABASE/packages`, `plugin.data.mode=DIRECT`, `plugin.data.direct-enabled=true`, `plugin.db.control-url`; **không** đặt username/password/token tĩnh trong compose/source. Test cả `GATEWAY` (gRPC) và `DIRECT` (repository) trước khi gửi review; xem [plugin_db_direct_access_guide.md](plugin_db_direct_access_guide.md).

---

## 5. Đăng ký plugin với nền tảng

1. **Super Admin** (plugin công khai) hoặc **Tenant Admin** (plugin riêng, khi được bật `allow_custom_plugins`) đăng ký artifact:
   - Docker Hub / Image Registry: nhập image ref + credentials.
   - JAR bundle: tải lên `dist/` (Core kiểm tra manifest + checksum, build image và deploy).
2. Phiên bản vào trạng thái `DRAFT` → **Công bố** để tenant cài.
3. Tenant cài từ Marketplace: Core tạo schema tenant, chạy migration bundle của plugin, cấp credential/role theo `data_access_mode` (nếu direct) và deploy runtime tương ứng. Với direct DB, Core verify `@RegisterEntity`/Entity Registry, provision contract view/`core_read` grant, cấu hình DBA settings và bật mode theo canary; plugin không tự tạo schema/role/grant.

---

## 6. Template 2.0, in-process và direct DB

Sprint 06 đã bỏ mô hình plugin core in-process cho SaaS. Mọi plugin nghiệp vụ (kể cả `catalog`) là **plugin độc lập**: artifact/container riêng, schema tenant riêng, API qua gateway, UI manifest riêng. Template CLI 2.0 sinh đúng mô hình zero-DB. Sprint 20 mở lại **in-process có kiểm soát** cho `SINGLE_COMPANY`; Sprint 21 giữ nguyên nguyên tắc cô lập nhưng data access của plugin đi qua **Entity/Repository định kiểu trong `pu-<plugin>`** khi `data_access_mode` là `DIRECT` (mặc định vẫn `GATEWAY` gRPC).

| Phần | Quy ước |
| :--- | :--- |
| Manifest | `plugin.json` tại gốc plugin; `schema_version: "2.0"`, `template_version: "2.0.0"`. Manifest **2.2** (`database`, PU/resolver, migration checksum/rollback/destructive) đã đồng bộ scope mở lại — **0 `queries`/`table`/`columns` descriptor** cho data access; `TR-S21-001` 3.0 PASS sign-off |
| Backend | Quarkus + `plugin-sdk` (+ `plugin-persistence-spi`, `quarkus-hibernate-orm-panache`, `quarkus-jdbc-postgresql` cho direct); zero-DB dùng `PluginDataClient`; direct DB dùng `@Entity`/`PanacheRepositoryBase` + `@RegisterEntity` |
| Migration | `migrations/` + SHA-256 trong `plugin.json.migrations[]`; Core chạy trong schema tenant; plugin **không** DDL runtime; Entity Registry do Core verify |
| Direct DB | Descriptor ngắn hạn từ Core; pool per `(tenant, plugin)`; `pu-<plugin>` + `TenantSchemaResolver` theo `(tenant, plugin)`; role `pdb_*`; không credential tĩnh; cross-plugin gRPC/Kafka, ZERO REST |
| UI | Web Component (`main.js`) hoặc Module Federation; screen + contribution trong `ui_manifest` |
| Nguồn dùng chung | `@shared` (monorepo) hoặc UI SDK publish (follow-up cho repo ngoài) |

**Bản mẫu tham chiếu:** `plugins/catalog/` (`entity/`, `repository/` với `PanacheRepositoryBase`, `application.properties` PU `pu-catalog`), artifact `plugins/persistence-spi/` (`plugin-persistence-spi`). Mẫu direct DB đã được kiểm chứng: `TR-S21-001` 3.0 AC-S21-19 **Pass** (9/9 plugin typed, live PU PoC V-S21-98/99/100), `REV-S21-002` 5.0 CLOSED.

---

## 7. Tham chiếu kỹ thuật

- Manifest & UI slot API: `docs/sprints/sprint_06_plugin_dev_platform/06_designs/api/01_DES-API-S06-001_manifest_and_ui_manifest.md`.
- Vòng đời & deploy: `docs/sprints/sprint_03_plugin_manager/05_solutions/SOL-02_plugin_distribution_runtime_and_isolation.md`.
- CLI/codegen: `docs/sprints/sprint_06_plugin_dev_platform/06_designs/arch/02_DES-ARCH-S06-002_cli_interactive_and_codegen.md`.
- **Direct DB (Sprint 21 scope mở lại)**: [plugin_db_direct_access_guide.md](plugin_db_direct_access_guide.md); [ADR-S21-004](../sprints/sprint_21_plugin_direct_db/05_solutions/10_ADR-S21-004_rework_entity_repository_and_protocol.md) **1.6**; [CONF-S21-001](../sprints/sprint_21_plugin_direct_db/04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) **1.4**; [DES-ARCH](../sprints/sprint_21_plugin_direct_db/06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) **0.17**; [DES-DB](../sprints/sprint_21_plugin_direct_db/06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) **0.16**; [DES-API](../sprints/sprint_21_plugin_direct_db/06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) **1.8**; [DES-UI 0.9.1](../sprints/sprint_21_plugin_direct_db/06_designs/ui/01_DES-UI-S21-001_plugin_db_admin_ui.md); [REV-S21-003](../sprints/sprint_21_plugin_direct_db/09_review/05_REV-S21-003_independent_design_recheck.md) **1.5 PASS**; [TR-S21-001](../sprints/sprint_21_plugin_direct_db/08_testing/02_TR-S21-001_plugin_direct_db_qa.md) **3.0 PASS sign-off**; [REV-S21-002](../sprints/sprint_21_plugin_direct_db/09_review/02_REV-S21-002_pm_dod_gate.md) **5.0 CLOSED**.
- Triển khai direct DB/runbook: [plugin_db_direct_access_deployment_guide.md](../07_deployment_guides/plugin_db_direct_access_deployment_guide.md).
- Chuẩn UI/UX, shared components: `.agents/rules/ui_ux_standards.md`, `docs/08_developer_guides/shared_ui_contribution_guide.md`.
- **Bắt buộc**: template `.html` tách riêng, 100% i18n, không unit test frontend, backend test trên PostgreSQL/Redis thật (không H2). Mọi màn hình/phần tử tương tác/dữ liệu có `id` ổn định theo [UI/UX standards](../../.agents/rules/ui_ux_standards.md) Mục 8 (prefix `plugin_key`); script QA chọn `#id`. Sprint 21 không có UI mới.
