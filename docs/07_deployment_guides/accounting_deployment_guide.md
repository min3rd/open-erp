# Hướng Dẫn Triển Khai — Module Thu Chi & Kế Toán (`accounting`, Sprint 17)

## 1. Kiến trúc triển khai (`Modular Monolith SME`)
Module `accounting` chạy **in-process** (Module #13) trong cùng backend Fast-JAR Quarkus và cùng web dist same-origin (`/modules/accounting/main.js`). Không yêu cầu container riêng, không yêu cầu gRPC/Kafka/MongoDB.

## 2. Cơ sở dữ liệu, Persistence Units & Flyway migrations
- Schema thống nhất: `public` (Role runtime `openerp_app`, `NOSUPERUSER`, `NOBYPASSRLS`).
- `V12.18.0__accounting_module_schema.sql`: tạo **50 bảng `acc_*`**, bật `ENABLE` + `FORCE ROW LEVEL SECURITY`, policy tenant, trigger bất biến trên 5 bảng append-only, least-privilege grants cho `openerp_app`.
- `V12.19.0__accounting_module_seed.sql`: backfill `tenant_modules` (`module_key='accounting'`, `status='ACTIVE'`, `source='DEFAULT'`) idempotent (`ON CONFLICT DO NOTHING`), bỏ qua system tenant.
- `V12.20.0__accounting_hardening.sql`: gia cố hàm `SECURITY DEFINER` `public.fn_acc_delete_demo_append_only(uuid)` (kiểm tra `p_tenant = public.op_current_tenant()`, `REVOKE ALL FROM PUBLIC`, exception-safe GUC reset), unique index `(tenant_id, event_id)` trên `acc_inbox_events`, constraint `chk_acc_offset_diff_items` trên `acc_ar_ap_offset_lines`, và 3 covering indexes.
- Persistence Units khai báo cho module: `pu-accounting` (và wiring CDI in-process tới `pu-inventory`, `pu-crm`, `pu-purchasing` trong `plugins/accounting/src/main/resources/application.properties` — được `ModuleBoundaryArchitectureTest` bảo vệ chặt).

## 3. Tự động khởi tạo dữ liệu liên module (Idempotent Per-Tenant)
Khi người dùng gọi `POST /api/v1/accounting/settings/bootstrap-defaults` (hoặc kết xuất chứng từ lần đầu):
- **`document-template`**: `AccountingTemplateBootstrapApi` tự tạo & phát hành **10 mẫu `ACC_TPL_*`** kèm bảng `lines` và chữ ký.
- **`workflow`**: `WorkflowAccountingBootstrapApi` / `WorkflowAccountingDefinitionSeeder` tự tạo & phát hành **10 định nghĩa quy trình `accounting.*`**.
- **Outbox & Notification**: `AccountingEventPublisher` đẩy sự kiện `accounting.*` để `AccountingNotificationEventHandler` phát thông báo in-app; `AccountingOutboxEventHandler` tiêu thụ sự kiện `inventory.*`, `crm.*`, `purchasing.*` bằng `QuarkusTransaction.requiringNew()` riêng cho từng bước.

## 4. Build & Deploy cụm SME 4 container
```bash
# 1. Build backend plugins & fast-jar
mvn -f plugins/pom.xml -DskipTests install
mvn -f src/backend/pom.xml -DskipTests package -Dquarkus.package.type=fast-jar

# 2. Build 13 module UI bundles (kèm build-token cache-bust & 13 locale JSON)
node scripts/build-web-sme.mjs

# 3. Build & khởi động Docker images SME
docker compose build backend web
docker compose up -d --force-recreate backend web
```

## 5. Kiểm chứng sau triển khai (`2027-01-02`, bản v2)
- Docker images final:
  - `openerp/openerp-backend:sme-local`: `sha256:4c5904491003fa82773fa549aea7fad30a1b6eed1160f05976c18cafed6e43dc`
  - `openerp/openerp-web:sme-local`: `sha256:ecfca2747c8b5583b4160677e57c5dd172289e552c6ec5932811b565eb5e11bf`
- Static assets & cache:
  - `index.html`: `Cache-Control: no-cache`, `<meta name="openerp-build-token" content="aed72007dfdd1dc7">`
  - `/modules/accounting/main.js`: `200 OK`, `Cache-Control: no-cache`, **`706.1 kB`** (`723,065` bytes, SHA256 `eb83e14e6a175500` khớp served == container)
  - `/modules/accounting/i18n/{vi,en,zh-CN,ja,ko,es,fr,de,pt-BR,ru,ar,th,id}.json`: **13/13 HTTP 200 OK** (**`348` keys/locale**, `328` merged)
- **Office WebApp Direct Preview Check**:
  - `auth-header.interceptor.ts` đã bỏ `/api/v1/doctpl/signed-documents/` khỏi `PUBLIC_API_PREFIXES` (giữ guard `!callerProvidedAuth` cho cả `Authorization` và `X-Session-Id`) để Office WebApp mở trực tiếp PDF/DOCX/XLSX với JWT tenant.
  - `PdfLayoutEngine.java:518` & `DocumentRenderService.java:84` bỏ vẽ watermark khi giá trị là `"NONE"`.
  - Xác nhận trực tiếp `/settings/apps/office-webapp?fileUrl=...` mở được cả `DEMO-PC-001.pdf` (canvas `1`, không watermark `"NONE"`) và `trial-balance.csv` (Univer Excel grid, HTTP `200`).
- Database & RBAC: `V12.18.0`, `V12.19.0`, `V12.20.0` applied (`success=t`), `50/50` bảng `acc_*` `ENABLE+FORCE RLS`, `61` quyền `accounting:*:*`.

## 6. Sao lưu, tắt module & rollback
- Sao lưu trước nâng cấp: `pg_dump -Fc -d openerp -f backup_pre_s17.dump`.
- Khi cần tạm ngừng module: tắt `accounting` trên màn Quản trị Module (`tenant_modules.status = 'INACTIVE'`). Mọi API `/api/v1/accounting/**` trả `403 MODULE_DISABLED_FOR_TENANT` và giữ nguyên 100% dữ liệu `acc_*`.
