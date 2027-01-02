# Hướng Dẫn Triển Khai — Module Thu Chi & Kế Toán (`accounting`, Sprint 17)

## 1. Kiến trúc triển khai (`Modular Monolith SME`)
Module `accounting` chạy **in-process** (Module #13) trong cùng backend Fast-JAR Quarkus và cùng web dist same-origin (`/modules/accounting/main.js`). Không yêu cầu container riêng, không yêu cầu gRPC/Kafka/MongoDB.

## 2. Cơ sở dữ liệu & Flyway migrations
- Schema thống nhất: `public` (Role runtime `openerp_app`, `NOSUPERUSER`, `NOBYPASSRLS`).
- `V12.18.0__accounting_module_schema.sql`: tạo **50 bảng `acc_*`**, bật `ENABLE` + `FORCE ROW LEVEL SECURITY`, policy tenant, trigger bất biến trên 5 bảng append-only, least-privilege grants cho `openerp_app`.
- `V12.19.0__accounting_module_seed.sql`: backfill `tenant_modules` (`module_key='accounting'`, `status='ACTIVE'`, `source='DEFAULT'`) idempotent (`ON CONFLICT DO NOTHING`), bỏ qua system tenant.
- `V12.20.0__accounting_hardening.sql`: gia cố hàm `SECURITY DEFINER` `public.fn_acc_delete_demo_append_only(uuid)` (kiểm tra `p_tenant = public.op_current_tenant()`, `REVOKE ALL FROM PUBLIC`, exception-safe GUC reset), unique index `(tenant_id, event_id)` trên `acc_inbox_events`, constraint `chk_acc_offset_diff_items` trên `acc_ar_ap_offset_lines`, và 3 covering indexes.
- Persistence Unit: `pu-accounting` (`src/backend/src/main/resources/application.properties`).

## 3. Build & Deploy cụm SME 4 container
```bash
# 1. Build backend plugins & fast-jar
mvn -f plugins/pom.xml -DskipTests install
mvn -f src/backend/pom.xml -DskipTests package -Dquarkus.package.type=fast-jar

# 2. Build 13 module UI bundles (kèm build-token cache-bust & 13 locale JSON)
node scripts/build-web-sme.mjs

# 3. Build & khởi động Docker images SME
docker compose build backend web
docker compose up -d --no-deps backend web
```

## 4. Kiểm chứng sau triển khai (`2027-01-02`)
- Docker images final:
  - `openerp/openerp-backend:sme-local`: `sha256:4f443e4810d9eba0e349220db7050fd01e703698e09076b4922f0ec0559116b9`
  - `openerp/openerp-web:sme-local`: `sha256:ecdb4a1af30afdb182784bac6e0d173c04ab182931a5c1d578868d6b120e1bef`
- Static assets & cache:
  - `index.html`: `Cache-Control: no-cache`, `<meta name="openerp-build-token" content="d2653d3906fcd720">`
  - `/modules/accounting/main.js`: `200 OK`, `Cache-Control: no-cache`, `modules/accounting/main.js` `509.0 kB` (dist summary)
  - `/modules/accounting/i18n/{vi,en,zh-CN,ja,ko,es,fr,de,pt-BR,ru,ar,th,id}.json`: **13/13 HTTP 200 OK** (`228` key module merged; `248` tổng key/locale)
- Database & RBAC: `V12.18.0`, `V12.19.0`, `V12.20.0` applied (`success=t`), `50/50` bảng `acc_*` `ENABLE+FORCE RLS`, `61` quyền `accounting:*:*`.

## 5. Sao lưu, tắt module & rollback
- Sao lưu trước nâng cấp: `pg_dump -Fc -d openerp -f backup_pre_s17.dump`.
- Khi cần tạm ngừng module: tắt `accounting` trên màn Quản trị Module (`tenant_modules.status = 'INACTIVE'`). Mọi API `/api/v1/accounting/**` trả `403 MODULE_DISABLED_FOR_TENANT` và giữ nguyên 100% dữ liệu `acc_*`.
