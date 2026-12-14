# @open-erp/cli

CLI chung của hệ sinh thái Open-ERP (nhóm lệnh plugin là nhóm đầu tiên).

## Cài đặt

```bash
npm i -g @open-erp/cli
# hoặc dùng trực tiếp
npx @open-erp/cli help
```

## Lệnh

| Lệnh | Mô tả |
| :--- | :--- |
| *(không lệnh)* / `wizard` | Mở wizard tương tác: tạo plugin, entity, field, relation, CRUD, UI contribution, validate |
| `create` | Sinh plugin zero-DB (template 2.0 / manifest 2.1: backend Quarkus + plugin-sdk, `migrations/V1.0.0__init.sql` + `migrations/V1.0.0__init.down.sql`, metadata `checksum`/`rollback_file`/`rollback_checksum`/`destructive`/`requires_backup`, Web WC, deploy, CI) |
| `generate entity` | Sinh POJO + migration up/down (`.sql` + `.down.sql`) + query descriptor + quyền + normalized checksum |
| `generate field` | Thêm field + migration up/down + Java property + normalized checksum |
| `generate relation` | FK cùng plugin hoặc soft-ref Core/plugin khác + migration up/down + normalized checksum |
| `generate crud` | Sinh Angular list/drawer + Java DTO/service/resource + queries + screen |
| `generate menu` | Đăng ký màn hình riêng (route + menu + i18n) |
| `generate ui-contribution` | Đăng ký UI Contribution vào slot (`web-component` / `module-federation`) |
| `validate` | Offline manifest/field/relation/slot/migration (normalized SHA-256, unique version, fail-closed `rollback_file`/`rollback_checksum`, `destructive` + `requires_backup`, chặn path traversal); manifest 2.1 `database`/`cross_plugin_reads` fail-closed (`PLUGIN_CROSS_PLUGIN_CONTRACT_MISSING`); `--core-url` kiểm tra registry/slot |
| `checksum` | Tính normalized SHA-256 (`sha256:`, bỏ UTF-8 BOM, chuẩn hóa CRLF/CR → LF — khớp 100% `PluginMigrationExecutor.java`) cho 1 file SQL hoặc kiểm tra/`--update` toàn bộ migration trong `plugin.json` |
| `upgrade` | `--check`/`--apply` template, nâng manifest lên schema 2.1, chuẩn hóa normalized checksum + liên kết `.down.sql` + bổ sung `destructive`/`requires_backup`, backup `.open-erp/upgrade-*`, giữ file customized |
| `rollout` | Preflight thứ tự SOL §8 + kiểm tra migration checksum/rollback + `GATEWAY`/`SHADOW_READ`/`DIRECT`; mặc định dry-run, `--apply` gọi mode API khi có evidence |
| `package` | Build backend (uber-jar) + Web + `dist/bundle.zip` (layout ImageBuilder) + checksum SHA-256 + release manifest |
| `publish` | Upload bundle (`--source bundle`) hoặc image (`--source image`) lên registry nội bộ, in payload đăng ký version |
| `link` | Thêm repo plugin làm git submodule |
| `inspect` | In tóm tắt manifest + kết quả validate |
| `dev` | Sinh `docker-compose.dev.yml` chạy plugin local |

## Ví dụ

```bash
# Wizard tương tác
npx @open-erp/cli

# Hoặc chạy bằng flag (CI)
npx @open-erp/cli create --id open-erp-hrm --name "HRM" --target plugins/open-erp-hrm --non-interactive
cd plugins/open-erp-hrm
npx @open-erp/cli generate entity --name Employee --fields "code:string:required+unique,title:string"
npx @open-erp/cli generate relation --entity Employee --name department --target core.department --storage SOFT_REF
npx @open-erp/cli generate crud --entity Employee
npx @open-erp/cli generate ui-contribution --slot core.dashboard.widgets --render-mode web-component
npx @open-erp/cli validate --core-url http://localhost:8088 --token "$OPENERP_TOKEN"
npx @open-erp/cli checksum migrations/V1.0.0__init.sql
npx @open-erp/cli checksum --update
npx @open-erp/cli upgrade --check
npx @open-erp/cli rollout --dir plugins/catalog --mode SHADOW_READ --evidence evidence.json
npx @open-erp/cli package --with-web
npx @open-erp/cli publish --registry http://localhost:8088 --credential OPENERP_TOKEN
npx @open-erp/cli dev --core-url http://localhost:8088
```

## Quy chuẩn Migration (Sprint 21 / DES-DB-S21-001 §10.1–§10.4)

- **Normalized SHA-256 checksum**: đọc UTF-8, bỏ UTF-8 BOM (`\uFEFF`), chuẩn hóa `CRLF` (`\r\n`) và `CR` (`\r`) → `LF` (`\n`), hash SHA-256 hex thường với tiền tố `sha256:` (khớp 100% `PluginMigrationExecutor.checksum(byte[])`).
- **Rollback metadata (fail-closed)**: nếu khai báo `rollback_file` thì bắt buộc file tồn tại trong `migrations/` và có `rollback_checksum` khớp normalized SHA-256; nếu khai báo `rollback_checksum` mà thiếu `rollback_file` → lỗi.
- **Destructive / backup proof**: `destructive` và `requires_backup` là boolean; khi `destructive: true` (hoặc `transactional: false`) bắt buộc `requires_backup: true`.
- **An toàn đường dẫn & phiên bản**: cấm trùng `version` (SemVer `MAJOR.MINOR.PATCH`); cấm path traversal (`..`), đường dẫn tuyệt đối hoặc đường dẫn con trong `file`/`rollback_file`.

> Plugin **zero-DB**: không khai báo datasource/Flyway/Panache/`tenant_id`; DB đi qua `PluginDataClient` + query descriptor. Template mặc định dùng Web Component; iframe không còn được sinh.

## Kiểm thử

```bash
npm test   # node --test (smoke test create → generate → validate)
```
