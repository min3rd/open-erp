# Hướng Dẫn Triển Khai — Module Mua Hàng & Cung Ứng (`purchasing`, Sprint 15)

## 1. Kiến trúc triển khai (`Modular Monolith SME`)
Module `purchasing` chạy **in-process** (Module #12) trong cùng backend Fast-JAR Quarkus và cùng web dist same-origin (`/modules/purchasing/main.js`). Không yêu cầu container riêng, không yêu cầu gRPC/Kafka/MongoDB.

## 2. Cơ sở dữ liệu & Flyway migrations
- Schema thống nhất: `public` (Role runtime `openerp_app`, `NOSUPERUSER`, `NOBYPASSRLS`).
- `V12.16.0__purchasing_module_schema.sql`: tạo **41 bảng `pur_*`**, bật `ENABLE` + `FORCE ROW LEVEL SECURITY`, policy `pol_<table>_tenant`, trigger bất biến `fn_pur_prevent_mutation()` trên 6 bảng append-only, hàm hẹp `SECURITY DEFINER` `public.fn_pur_delete_demo_append_only(uuid)` phục vụ dọn dữ liệu mẫu `DEMO`.
- `V12.17.0__purchasing_module_seed.sql`: backfill `tenant_modules` (`module_key='purchasing'`, `status='ACTIVE'`, `source='DEFAULT'`) idempotent (`ON CONFLICT DO NOTHING`), bỏ qua system tenant.
- Persistence Unit: `pu-purchasing` (`src/backend/src/main/resources/application.properties`).

## 3. Build & Deploy cụm SME 4 container
```bash
# 1. Build backend plugins & fast-jar
mvn -f plugins/pom.xml -DskipTests install
mvn -f src/backend/pom.xml -DskipTests package -Dquarkus.package.type=fast-jar

# 2. Build 12 module UI bundles (kèm build-token cache-bust & 13 locale JSON)
node scripts/build-web-sme.mjs

# 3. Build & khởi động Docker images SME
docker build -f deployments/docker/Dockerfile.backend -t openerp/openerp-backend:sme-local .
docker build -f deployments/docker/Dockerfile.web -t openerp/openerp-web:sme-local .
docker compose up -d
```

## 4. Kiểm chứng sau triển khai (Baseline R3 `2027-01-01`)
- Docker images R3 final:
  - `openerp/openerp-backend:sme-local`: `sha256:f0aa3ca34e62d9d34e34d60204f00820d8df93b74fd1a5da7d1c05ea042032e6`
  - `openerp/openerp-web:sme-local`: `sha256:4f5780852f99edf8da0e89868ede15d3c2b6e404935be3780e39ae095d0e10b7`
- Static assets & cache:
  - `index.html`: `Cache-Control: no-cache`, `<meta name="openerp-build-token" content="6c987043fe8f45d9">`
  - `/modules/purchasing/main.js`: `200 OK`, `755510` bytes, `Cache-Control: no-cache`
  - `/modules/purchasing/i18n/{vi,en,zh-CN,ja,ko,es,fr,de,pt-BR,ru,ar,th,id}.json`: **13/13 HTTP 200 OK** (`424` key module merged; 15 key `PUR_MENU_*` nằm trong host `public/i18n/`)

## 5. Sao lưu, tắt module & rollback
- Sao lưu trước nâng cấp: `pg_dump -Fc -d openerp -f backup_pre_s15.dump`.
- Khi cần tạm ngừng module: tắt `purchasing` trên màn Quản trị Module (`tenant_modules.status = 'INACTIVE'`). Mọi API `/api/v1/purchasing/**` trả `403 MODULE_DISABLED_FOR_TENANT` và giữ nguyên 100% dữ liệu `pur_*`.
