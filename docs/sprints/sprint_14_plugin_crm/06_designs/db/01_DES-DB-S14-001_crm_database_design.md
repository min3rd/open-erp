# DES-DB-S14-001 — Thiết Kế CSDL Module `crm` (Schema `public`, RLS Fail-Closed, `pu-crm`)

| Thuộc tính | Giá trị |
| :--- | :--- |
| ID / loại / sprint | DES-DB-S14-001 / Thiết kế CSDL & Migration / Sprint 14 (`sprint_14_plugin_crm`) |
| Trạng thái / phiên bản / ngày | Design Ready — PM Gate DES PASS có điều kiện (REV-S14-002, 2026-12-22); đồng bộ thiết kế với triển khai thực tế + TR-S14-001 1.2 (QA Pass) 2026-12-23; **bổ sung 1.3 (2026-12-28): ghi chú carry-over Sprint 15 — `BUG-815`/`TASK-824` migration inventory `V12.15.1` (`stock_reservations.bin_allocations JSONB`), `BUG-832`/`TASK-825` không đổi schema (khóa dòng `crm_accounts`), `BUG-836`/`TASK-827` và `BUG-837`/`TASK-828` không đổi DB** — không tạo approval mới / `1.3` / `2026-12-28` |
| Owner / reviewer | `sdlc-architect` / PM Gate DES — **PASS có điều kiện** (`REV-S14-002`, 2026-12-22); independent design reviewer **Pending** (chưa review độc lập). Bản 1.2 đồng bộ thiết kế với triển khai thực tế + TR-S14-001 1.2; bản 1.3 ghi chú thiết kế carry-over Sprint 15 (`BUG-815` migration inventory additive; `BUG-832` không đổi schema) — giữ nguyên Gate DES `REV-S14-002` 1.0, không tạo approval mới, không đổi Owner acceptance/QA verdict; chưa khẳng định code/QA carry-over đã chạy |
| Đầu vào | [SOL-S14-001](../../05_solutions/01_SOL-S14-001_crm_module_solution.md) 1.1; [ADR-S14-001](../../05_solutions/02_ADR-S14-001_crm_module_11_modular_monolith.md) 1.1; [ADR-S14-002](../../05_solutions/03_ADR-S14-002_crm_inprocess_integration_contracts.md) 1.4; [ANL-S14-001](../../02_analysis/01_ANL-S14-001_crm_customer_workflows.md) 1.1; [CONF-S14-001](../../04_confirmation/01_CONF-S14-001_sprint_14_scope_and_ac.md) 3.0; [TR-S14-001](../../08_testing/01_TR-S14-001_crm_module_acceptance.md) 1.2; [REV-S14-003](../../09_review/03_REV-S14-003_dod_gate.md) 1.3; [BUG-815](../../07_items/BUG-815_inventory_bin_mode_availability_reservation_mismatch.md); [BUG-832](../../07_items/BUG-832_crm_receivables_aging_race_processed_events_500.md); [TASK-824](../../../sprint_15_plugin_purchasing/07_items/TASK-824_fix_bug_815_inventory_bin_aware_availability_reservation.md); [TASK-825](../../../sprint_15_plugin_purchasing/07_items/TASK-825_fix_bug_832_receivables_aging_processed_events_race.md); source `V12.0.0__unified_schema_foundation.sql`, `V12.10.0__inventory_module_schema.sql`, `V12.11.0__module_rls_and_grants.sql`, `V12.12.0__tenant_modules_backfill.sql`, `V12.13.0__inventory_feedback_columns.sql`, `V12.14.0__crm_module_schema.sql`, `V12.15.0__crm_module_seed.sql`, `plugins/inventory/.../entity/StockReservation.java`, `plugins/inventory/.../service/ReservationService.java`, `plugins/crm/.../service/CrmSlaService.java`, `plugins/crm/.../bootstrap/CrmRolePermissionSeeder.java`, `DES-DB-S22-001` |
| Đọc trước / đọc tiếp | Đọc trước: [ADR-S14-002](../../05_solutions/03_ADR-S14-002_crm_inprocess_integration_contracts.md). Đọc tiếp: [DES-API-S14-001](../api/01_DES-API-S14-001_crm_api_design.md) → [DES-UI-S14-001](../ui/01_DES-UI-S14-001_crm_ui_design.md) → [TRACE-S14-001](../01_TRACE-S14-001_crm_traceability.md) |

**Lịch sử phiên bản**

| Phiên bản | Ngày | Người thực hiện | Nội dung |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-22 | `sdlc-architect` | Thiết kế 41 bảng `crm_*` trong schema `public`, migration additive `V12.14.0`/`V12.15.0`, RLS/grant, append-only, index/constraint, backfill, retention/PII |
| 1.1 | 2026-12-22 | `sdlc-architect` / PM Gate DES | Bổ sung cột/constraint/index Referral (`referrer_*`) trên `crm_leads` và `crm_accounts` theo `AC-34`/`BR-C24`; giữ 41 bảng (không bảng hoa hồng); cập nhật role seed, PII, test; PM Gate DES PASS có điều kiện (`REV-S14-002`), independent reviewer Pending |
| 1.2 | 2026-12-23 | `sdlc-architect` | **Đồng bộ thiết kế với triển khai thực tế + `TR-S14-001` 1.2 (QA Pass)** — không tạo approval mới: xác nhận `V12.14.0`/`V12.15.0` đã áp dụng (41 bảng `crm_*`, backfill 11 module/tenant, 41/41 RLS ENABLE+FORCE); sửa heading §3.2 còn ghi "13 bảng" → "25 bảng" (tổng vẫn 41); thêm §10 đồng bộ B3 (form `SYSTEM` tier chưa có global cross-tenant row — câu hỏi mở Owner/Architect), B5 (RLS production seeder global role cần datasource owner/BYPASSRLS hoặc phương án migration/DBA — Pending, RLS fail-closed không đổi), B4 duplicate-rules dùng bảng `crm_duplicate_rules` hiện hữu, `BUG-815` bin-aware reservation Open — Deferred, kết quả test DB thực tế; giữ 1.0/1.1 lịch sử |
| 1.3 | 2026-12-28 | `sdlc-architect` | **Ghi chú thiết kế carry-over Sprint 15 (`BUG-815`/`TASK-824`, `BUG-832`/`TASK-825`, `BUG-836`/`TASK-827`, `BUG-837`/`TASK-828`)** — không tạo approval mới, giữ Gate DES `REV-S14-002` 1.0: thêm ghi chú migration inventory additive `V12.15.1__inventory_reservation_bin_allocations.sql` (`stock_reservations.bin_allocations JSONB` nullable, RLS/grant `stock_reservations` kế thừa, `@RegisterEntity` thêm `binAllocations`, không thêm bảng/entity, giữ 41 bảng `crm_*`/149 entity/151 bảng RLS); `BUG-832` không đổi schema/migration (khóa dòng `crm_accounts` + giữ `uq_crm_processed_events`/append-only); `BUG-836`/`BUG-837` không đổi DB; thêm §10.7; giữ 1.0–1.2 lịch sử; chưa khẳng định code/QA carry-over đã chạy |

> **Trạng thái 1.2:** §1–§9 giữ **thiết kế nền** (bản 1.1); `V12.14.0`/`V12.15.0` đã được triển khai và kiểm chứng trên PostgreSQL 16 thật theo `TR-S14-001` 1.2 (QA Pass) — trạng thái thực tế, mục mở B3/B4/B5/`BUG-815` và kết quả test ghi tại **§10**. Gate DES `REV-S14-002` 1.0 giữ nguyên; không tạo approval mới; Owner acceptance vẫn "Chưa nghiệm thu".

---

## 1. Nguyên Tắc & Phạm Vi

- **Một schema `public`**: toàn bộ 41 bảng mới dùng prefix `crm_` để tránh trùng bảng chung (ví dụ `inventory` dùng `stock_reservations`, `skus`...). Không tạo schema `tenant_<id>_crm`.
- **Tenant cô lập**: mọi bảng có `tenant_id UUID NOT NULL` + RLS `ENABLE` + `FORCE` + policy `tenant_id = public.op_current_tenant()`; role runtime `openerp_app` (`NOSUPERUSER`, `NOBYPASSRLS`, không sở hữu bảng); GUC transaction-local `app.current_tenant_id`/`app.tenant_id`; `TenantGucFilter`/`TenantGucTransaction` + `pu-crm` resolver áp GUC + `SET LOCAL ROLE openerp_app`.
- **Kiểu dữ liệu**: PK `UUID DEFAULT gen_random_uuid()`; thời gian `TIMESTAMPTZ`; ngày `DATE`; tiền `NUMERIC(19,2)` (giá trị chứng từ/tổng), đơn giá `NUMERIC(19,4)`; tỷ lệ `NUMERIC(5,2)`; số lượng `NUMERIC(18,6)`; JSON mở rộng/audit `JSONB`; enum `VARCHAR` + `CHECK` đồng bộ enum Java/TS (không PostgreSQL ENUM để tránh migration khó).
- **Audit columns**: bảng nghiệp vụ chuẩn dùng `created_by UUID`, `created_at TIMESTAMPTZ NOT NULL DEFAULT now()`, `updated_by UUID`, `updated_at TIMESTAMPTZ NOT NULL DEFAULT now()`; bảng append-only chỉ `created_by`/`created_at` (hoặc `changed_at`/`decided_at`/`occurred_at` tùy loại).
- **Soft delete/archival**: `archived_at TIMESTAMPTZ` cho Lead/Account/Contact/Opportunity/Quotation/Sales Order/Contract/Ticket (bản ghi bị lưu trữ vẫn đọc theo quyền, ẩn mặc định khỏi danh sách; không xóa cứng dữ liệu tài chính/audit).
- **Entity Registry**: mọi entity CRM đăng ký `@RegisterEntity(moduleKey="crm", table="crm_*", schema="public", fields=[...])`; tổng module entity 108 + 41 = **149**; tổng bảng RLS 149 + `tenant_modules` + `module_outbox_events` = **151**.
- **Referral (Owner-confirmed 2026-12-22):** `crm_leads` và `crm_accounts` lưu `referrer_type`/`referrer_employee_id`/`referrer_account_id`/`referrer_name`/`referrer_phone`/`referrer_note`; **không** tạo bảng công thức/phiếu/ledger hoa hồng (tính hoa hồng out-of-scope) — tổng bảng giữ **41**.
- **Flyway only**: migration tại `src/backend/src/main/resources/db/migration`, chạy qua Flyway `migrate-at-start=true`; không DDL runtime/`CREATE TABLE` trong code.

---

## 2. Migration Additive

### 2.1. Thứ tự & nội dung

| Migration | Nội dung | Ghi chú |
| :--- | :--- | :--- |
| `V12.14.0__crm_module_schema.sql` | Tạo 41 bảng `crm_*`, PK/FK/unique/check/index; hàm + trigger append-only; `ENABLE` + `FORCE` RLS + policy tenant; `GRANT` cho `openerp_app`; invariant checks (bảng tồn tại, RLS đầy đủ, role không superuser/bypass) | Sau `V12.13.0`; không sửa migration cũ; chạy trước `V12.15.0`. **Đã áp dụng + kiểm chứng (TR 1.2):** 41 bảng `crm_*`, Flyway success; `CrmRlsIntegrationTest` 6/6, `CrmAppendOnlyIntegrationTest` 3/3 |
| `V12.15.0__crm_module_seed.sql` | Backfill `tenant_modules` cho module `crm` trên mọi tenant hiện hữu (trừ system tenant `00000000-0000-0000-0000-000000000001`): `status='ACTIVE'`, `source='DEFAULT'`, `enabled_at=now()`, `ON CONFLICT (tenant_id, module_key) DO NOTHING`; set GUC tenant-local theo từng tenant như `V12.12.0` | Không sửa `V12.12.0`; permission CRM do `ModulePermissionSeeder`/`CrmRolePermissionSeeder` seed lúc startup (idempotent), không cần migration permission. **Đã áp dụng + kiểm chứng (TR 1.2):** `CrmMigrationBackfillIntegrationTest` 2/2; tenant QA 11/11 module ACTIVE |
| `V12.16.0__...` (nếu cần) | Chỉ tạo nếu implementation cần bổ sung cột/index sau review; đánh số tiếp theo, additive | Không đặc tả trước nội dung chưa chốt |

> **Không** đưa DDL vào `V12.14.0` cho module khác (inventory/doctpl); các thay đổi payload/contract của module khác thuộc task riêng và migration riêng nếu có (ví dụ cột `source_line_id` không bắt buộc vì CRM phân bổ FIFO theo SKU).

> **Carry-over Sprint 15 (1.3 — `BUG-815`/`TASK-824`):** thay đổi schema duy nhất nằm ở module `inventory`, không thuộc 41 bảng `crm_*`: migration additive **`V12.15.1__inventory_reservation_bin_allocations.sql`** thêm cột nullable `public.stock_reservations.bin_allocations JSONB` (+ comment; check khuyến nghị `bin_allocations IS NULL OR jsonb_typeof(bin_allocations) = 'array'`), không backfill, không sửa `V12.10.0`/`V12.11.0`. Đánh số `V12.15.1` (không dùng `V12.16.0`) để không trùng `V12.16.0__purchasing_module_schema.sql`/`V12.17.0` đã dự kiến tại Sprint 15 `DES-DB-S15-001` (Flyway xếp `V12.15.1` trước `V12.16.0`). Bảng `stock_reservations` đã `ENABLE`+`FORCE` RLS + policy tenant và grant table-level cho `openerp_app` từ `V12.11.0` — cột mới kế thừa, không cần policy/grant mới; `@RegisterEntity` của `StockReservation` bổ sung field `binAllocations`; không thêm bảng/entity (giữ 41 bảng CRM, 149 module entity, 151 bảng RLS). `V12.14.0`/`V12.15.0` và `crm_processed_events` (`uq_crm_processed_events`, trigger append-only, grant `SELECT,INSERT`) **không đổi**. Backup trước deploy; rollback = deploy artifact trước (cột nullable bị bỏ qua), không drop cột.

### 2.2. Mẫu tạo bảng & ràng buộc chung

```sql
SET search_path = public;

CREATE TABLE IF NOT EXISTS public.crm_leads (
    id                    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id             UUID NOT NULL,
    lead_code             VARCHAR(40) NOT NULL,
    name                  VARCHAR(255) NOT NULL,
    company_name          VARCHAR(255),
    tax_code              VARCHAR(32),
    phone                 VARCHAR(32),
    phone_normalized      VARCHAR(32),
    email                 VARCHAR(255),
    email_normalized      VARCHAR(255),
    source_code           VARCHAR(64),
    industry_code         VARCHAR(64),
    referrer_type         VARCHAR(16) NOT NULL DEFAULT 'NONE',
    referrer_employee_id  UUID,
    referrer_account_id   UUID,
    referrer_name         VARCHAR(255),
    referrer_phone        VARCHAR(32),
    referrer_note         VARCHAR(500),
    owner_employee_id     UUID,
    branch_id             UUID,
    team_id               UUID,
    status                VARCHAR(24) NOT NULL DEFAULT 'NEW',
    first_contact_at      TIMESTAMPTZ,
    sla_deadline_at       TIMESTAMPTZ,
    reclaim_at            TIMESTAMPTZ,
    lost_reason_code      VARCHAR(64),
    converted_account_id  UUID,
    converted_contact_id  UUID,
    converted_opportunity_id UUID,
    converted_at          TIMESTAMPTZ,
    custom_fields_data    JSONB,
    form_version          VARCHAR(32),
    archived_at           TIMESTAMPTZ,
    created_by            UUID,
    created_at            TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by            UUID,
    updated_at            TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_crm_lead_code UNIQUE (tenant_id, lead_code),
    CONSTRAINT chk_crm_lead_status CHECK (status IN
        ('NEW','CONTACTED','QUALIFIED','UNQUALIFIED','CONVERTED','RECLAIMED')),
    CONSTRAINT chk_crm_lead_referrer_type CHECK (referrer_type IN ('NONE','EMPLOYEE','CUSTOMER','OTHER')),
    CONSTRAINT chk_crm_lead_referrer_shape CHECK (
        (referrer_type = 'NONE' AND referrer_employee_id IS NULL AND referrer_account_id IS NULL
         AND referrer_name IS NULL AND referrer_phone IS NULL AND referrer_note IS NULL)
        OR (referrer_type = 'EMPLOYEE' AND referrer_employee_id IS NOT NULL AND referrer_account_id IS NULL)
        OR (referrer_type = 'CUSTOMER' AND referrer_account_id IS NOT NULL AND referrer_employee_id IS NULL)
        OR (referrer_type = 'OTHER' AND referrer_name IS NOT NULL
            AND referrer_employee_id IS NULL AND referrer_account_id IS NULL)
    ),
    CONSTRAINT fk_crm_lead_referrer_account FOREIGN KEY (referrer_account_id)
        REFERENCES public.crm_accounts(id) ON DELETE RESTRICT
);
```

- FK trong cùng schema: `REFERENCES public.crm_<table>(id) ON DELETE RESTRICT` (trừ quan hệ cấu hình phụ dùng `ON DELETE CASCADE` khi bảng con không còn giá trị lịch sử; bảng tài chính/audit dùng `RESTRICT`). Dịch vụ bắt buộc xác thực bản ghi tham chiếu thuộc cùng tenant (query dưới RLS trả 0 → 404).
- **Thứ tự tạo bảng do FK Referral:** tạo nhóm cấu hình (`crm_price_lists`...) → `crm_accounts` (self-FK `parent_account_id`/`merged_into_account_id`/`referrer_account_id`) → `crm_leads` (FK `referrer_account_id` → `crm_accounts`) → các bảng còn lại; nếu migration giữ thứ tự khác thì thêm FK `fk_crm_lead_referrer_account` bằng `ALTER TABLE ... ADD CONSTRAINT` sau khi tạo đủ hai bảng. `crm_accounts.referrer_account_id` là FK self `REFERENCES public.crm_accounts(id) ON DELETE RESTRICT` kèm check `referrer_account_id <> id` khi `referrer_type='CUSTOMER'`.
- Khi cập nhật bản ghi: service set `updated_by`/`updated_at`; không dùng trigger chung để tránh ẩn hành vi; riêng append-only dùng trigger chặn cập nhật/xóa.
- Không dùng `ON DELETE CASCADE` từ `crm_accounts` sang bảng chứng từ/công nợ/audit; xóa mềm/archival.

---

## 3. Danh Sách Bảng Đầy Đủ (41 Bảng)

### 3.1. Cấu hình (8 bảng)

| # | Bảng | Cột chính (ngoài `id`, `tenant_id`, audit chuẩn) | PK / FK / Unique / Check | Index chính |
| :---: | :--- | :--- | :--- | :--- |
| 1 | `crm_tenant_settings` | `lead_layer_enabled BOOLEAN DEFAULT true`, `discount_approval_threshold_pct NUMERIC(5,2)`, `discount_approval_threshold_amount NUMERIC(19,2)`, `preorder_backorder_enabled BOOLEAN DEFAULT false`, `csat_enabled BOOLEAN DEFAULT true`, `credit_override_enabled BOOLEAN DEFAULT true`, `lead_sla_hours INT`, `sla_work_hours JSONB`, `workflow_definition_map JSONB`, `currency_code VARCHAR(3) DEFAULT 'VND'`, `timezone VARCHAR(64)`, `settings_version INT DEFAULT 0` | `UNIQUE(tenant_id)`; check `settings_version >= 0`, `lead_sla_hours > 0` khi không null | PK `(id)`; unique tenant |
| 2 | `crm_lead_assignment_rules` | `branch_id UUID`, `team_id UUID`, `source_code VARCHAR(64)`, `strategy VARCHAR(16)`, `target_employee_ids UUID[] DEFAULT '{}'`, `next_pointer INT DEFAULT 0`, `priority INT DEFAULT 100`, `sla_first_contact_hours INT`, `auto_reclaim BOOLEAN DEFAULT false`, `is_active BOOLEAN DEFAULT true` | Check `strategy IN ('ROUND_ROBIN','TERRITORY')`, `auto_reclaim` boolean, `sla_first_contact_hours > 0` khi not null | `(tenant_id, is_active, priority)`; `(tenant_id, branch_id, source_code)` |
| 3 | `crm_duplicate_rules` | `field_code VARCHAR(32)`, `mode VARCHAR(16)`, `applies_to VARCHAR(16)`, `is_active BOOLEAN DEFAULT true` | `UNIQUE(tenant_id, field_code, applies_to)`; check `field_code IN ('TAX_CODE','PHONE','EMAIL')`, `mode IN ('WARN','BLOCK')`, `applies_to IN ('LEAD','ACCOUNT','BOTH')` | unique trên |
| 4 | `crm_pipelines` | `code VARCHAR(64)`, `name VARCHAR(200)`, `is_default BOOLEAN DEFAULT false`, `is_active BOOLEAN DEFAULT true`, `sort_order INT DEFAULT 0` | `UNIQUE(tenant_id, code)`; unique partial `(tenant_id) WHERE is_default` | `(tenant_id, is_active, sort_order)` |
| 5 | `crm_pipeline_stages` | `pipeline_id UUID NOT NULL FK crm_pipelines`, `code VARCHAR(64)`, `name VARCHAR(200)`, `sort_order INT`, `win_probability NUMERIC(5,2)`, `stage_type VARCHAR(16)`, `guardrails JSONB`, `is_active BOOLEAN DEFAULT true` | `UNIQUE(tenant_id, pipeline_id, code)`; check `win_probability BETWEEN 0 AND 100`, `stage_type IN ('OPEN','WON','LOST')` | `(tenant_id, pipeline_id, sort_order)` |
| 6 | `crm_price_lists` | `code VARCHAR(64)`, `name VARCHAR(200)`, `applies_to VARCHAR(16)`, `customer_id UUID`, `tier VARCHAR(32)`, `branch_id UUID`, `currency_code VARCHAR(3)`, `valid_from DATE`, `valid_to DATE`, `priority INT DEFAULT 100`, `is_active BOOLEAN DEFAULT true` | `UNIQUE(tenant_id, code)`; check `applies_to IN ('CUSTOMER','TIER','BRANCH','STANDARD')`, `valid_to IS NULL OR valid_from IS NULL OR valid_to >= valid_from` | `(tenant_id, is_active, valid_from, valid_to)`, `(tenant_id, customer_id)`, `(tenant_id, tier)` |
| 7 | `crm_price_list_items` | `price_list_id UUID NOT NULL FK crm_price_lists`, `sku_id UUID NOT NULL`, `uom_code VARCHAR(32)`, `unit_price NUMERIC(19,4) NOT NULL`, `min_qty NUMERIC(18,6) DEFAULT 1`, `discount_pct NUMERIC(5,2) DEFAULT 0` | `UNIQUE(tenant_id, price_list_id, sku_id, uom_code, min_qty)`; check `unit_price >= 0`, `min_qty > 0`, `discount_pct BETWEEN 0 AND 100` | `(tenant_id, price_list_id)`, `(tenant_id, sku_id)` |
| 8 | `crm_sla_policies` | `code VARCHAR(64)`, `name VARCHAR(200)`, `priority VARCHAR(16)`, `first_response_hours NUMERIC(8,2)`, `resolution_hours NUMERIC(8,2)`, `work_hours JSONB`, `pause_on_waiting_customer BOOLEAN DEFAULT true`, `warning_pct INT DEFAULT 75`, `escalation_user_ids UUID[] DEFAULT '{}'`, `is_active BOOLEAN DEFAULT true` | `UNIQUE(tenant_id, code)`; check `priority IN ('LOW','MEDIUM','HIGH','URGENT')`, `first_response_hours > 0`, `resolution_hours > 0`, `warning_pct BETWEEN 1 AND 99` | `(tenant_id, priority, is_active)` |

### 3.2. Khách hàng, Lead, Cơ hội, Chứng từ & Công nợ (25 bảng)

| # | Bảng | Cột chính (ngoài `id`, `tenant_id`, audit chuẩn) | PK / FK / Unique / Check | Index chính |
| :---: | :--- | :--- | :--- | :--- |
| 9 | `crm_leads` | Xem mẫu §2.2 đầy đủ (mã, tên, MST, SĐT/Email chuẩn hóa, nguồn, **`referrer_type`, `referrer_employee_id`, `referrer_account_id`, `referrer_name`, `referrer_phone`, `referrer_note`**, owner/branch/team, trạng thái, SLA, convert refs, custom fields, form_version, archived_at) | `UNIQUE(tenant_id, lead_code)`; check status; check `referrer_type`/shape; FK `referrer_account_id` → `crm_accounts`; `archived_at` nullable | `(tenant_id, status, owner_employee_id)`, `(tenant_id, phone_normalized)`, `(tenant_id, email_normalized)`, `(tenant_id, tax_code)`, `(tenant_id, sla_deadline_at)`, `(tenant_id, branch_id, created_at DESC)`, `(tenant_id, referrer_type)`, `(tenant_id, referrer_employee_id)`, `(tenant_id, referrer_account_id)` |
| 10 | `crm_accounts` | `account_code VARCHAR(40)`, `name VARCHAR(255)`, `customer_type VARCHAR(8)`, `parent_account_id UUID FK crm_accounts`, `tax_code`, `phone`, `email`, `tier VARCHAR(32)`, `payment_term_code VARCHAR(64)`, `credit_limit NUMERIC(19,2) DEFAULT 0`, `credit_limit_unlimited BOOLEAN DEFAULT false`, `credit_limit_pending NUMERIC(19,2)`, **`referrer_type VARCHAR(16) NOT NULL DEFAULT 'NONE'`, `referrer_employee_id UUID`, `referrer_account_id UUID FK crm_accounts`, `referrer_name VARCHAR(255)`, `referrer_phone VARCHAR(32)`, `referrer_note VARCHAR(500)`**, `owner_employee_id`, `branch_id`, `team_id`, `price_list_id UUID FK crm_price_lists`, `currency_code`, `status VARCHAR(16)`, `blacklist_reason VARCHAR(500)`, `merged_into_account_id UUID FK crm_accounts`, `custom_fields_data JSONB`, `form_version`, `archived_at` | `UNIQUE(tenant_id, account_code)`; check `customer_type IN ('B2B','B2C')`, `status IN ('ACTIVE','INACTIVE','BLACKLISTED')`, `credit_limit >= 0`, `parent_account_id <> id`, check `referrer_type`/shape (như `crm_leads`), check `referrer_type <> 'CUSTOMER' OR referrer_account_id <> id` | `(tenant_id, tax_code)`, `(tenant_id, phone)`, `(tenant_id, email)`, `(tenant_id, owner_employee_id, status)`, `(tenant_id, branch_id, status)`, `(tenant_id, parent_account_id)`, `(tenant_id, referrer_type)`, `(tenant_id, referrer_employee_id)`, `(tenant_id, referrer_account_id)` |
| 11 | `crm_contacts` | `account_id UUID NOT NULL FK crm_accounts`, `full_name VARCHAR(255)`, `title VARCHAR(128)`, `email VARCHAR(255)`, `phone VARCHAR(32)`, `role VARCHAR(32)`, `is_primary BOOLEAN DEFAULT false`, `is_active BOOLEAN DEFAULT true`, `custom_fields_data JSONB`, `form_version` | FK account; check `role IN ('DECISION_MAKER','ACCOUNTING','RECEIVER','OTHER')` | `(tenant_id, account_id)`, `(tenant_id, email)`; unique partial `(tenant_id, account_id) WHERE is_primary` |
| 12 | `crm_account_addresses` | `account_id UUID NOT NULL FK crm_accounts`, `address_type VARCHAR(16)`, `label VARCHAR(64)`, `recipient_name VARCHAR(255)`, `phone VARCHAR(32)`, `address_line1 VARCHAR(255)`, `address_line2 VARCHAR(255)`, `ward VARCHAR(128)`, `district VARCHAR(128)`, `province VARCHAR(128)`, `country VARCHAR(64) DEFAULT 'VN'`, `is_default BOOLEAN DEFAULT false` | FK account; check `address_type IN ('BILLING','SHIPPING','OTHER')` | `(tenant_id, account_id, address_type)`; unique partial `(tenant_id, account_id, address_type) WHERE is_default` |
| 13 | `crm_opportunities` | `opportunity_code VARCHAR(40)`, `account_id UUID NOT NULL FK crm_accounts`, `contact_id UUID FK crm_contacts`, `pipeline_id UUID NOT NULL FK crm_pipelines`, `stage_id UUID NOT NULL FK crm_pipeline_stages`, `name VARCHAR(255)`, `expected_amount NUMERIC(19,2) DEFAULT 0`, `currency_code`, `probability NUMERIC(5,2)`, `weighted_amount NUMERIC(19,2)`, `expected_close_date DATE`, `status VARCHAR(16)`, `lost_reason_code VARCHAR(64)`, `owner_employee_id`, `branch_id`, `team_id`, `source_lead_id UUID`, `stage_entered_at TIMESTAMPTZ`, `custom_fields_data JSONB`, `form_version`, `archived_at` | `UNIQUE(tenant_id, opportunity_code)`; check `status IN ('OPEN','WON','LOST')`, `probability BETWEEN 0 AND 100`, `expected_amount >= 0` | `(tenant_id, pipeline_id, stage_id, status)`, `(tenant_id, account_id)`, `(tenant_id, owner_employee_id, status)`, `(tenant_id, expected_close_date)`, `(tenant_id, branch_id, status)` |
| 14 | `crm_credit_snapshots` | `account_id UUID NOT NULL FK crm_accounts`, `credit_limit NUMERIC(19,2)`, `credit_limit_unlimited BOOLEAN`, `open_receivable NUMERIC(19,2) DEFAULT 0`, `pending_exposure NUMERIC(19,2) DEFAULT 0`, `remaining_credit NUMERIC(19,2)`, `currency_code`, `as_of TIMESTAMPTZ` | `UNIQUE(tenant_id, account_id)`; check `open_receivable >= 0`, `pending_exposure >= 0`, `credit_limit >= 0` | `(tenant_id, account_id)`; khóa `SELECT FOR UPDATE` theo account_id |
| 15 | `crm_quotations` | `quotation_no VARCHAR(40)`, `account_id UUID NOT NULL FK crm_accounts`, `opportunity_id UUID FK crm_opportunities`, `contact_id UUID FK crm_contacts`, `price_list_id UUID FK crm_price_lists`, `currency_code`, `status VARCHAR(28)`, `current_version_id UUID`, `valid_until DATE`, `subtotal NUMERIC(19,2)`, `discount_total NUMERIC(19,2)`, `tax_total NUMERIC(19,2)`, `grand_total NUMERIC(19,2)`, `owner_employee_id`, `branch_id`, `team_id`, `source_type VARCHAR(16)`, `source_ref_id UUID`, `custom_fields_data JSONB`, `form_version`, `archived_at` | `UNIQUE(tenant_id, quotation_no)`; check status enum (`DRAFT`,`PENDING_APPROVAL`,`APPROVED`,`SENT`,`ACCEPTED`,`REJECTED`,`EXPIRED`,`SUPERSEDED`,`CANCELLED`,`CONVERTED`), `source_type IN ('LEAD','OPPORTUNITY','CUSTOMER')`, total >= 0 | `(tenant_id, status)`, `(tenant_id, account_id, status)`, `(tenant_id, owner_employee_id, status)`, `(tenant_id, branch_id, created_at DESC)`, `(tenant_id, valid_until)` |
| 16 | `crm_quotation_versions` | `quotation_id UUID NOT NULL FK crm_quotations`, `version_no INT`, `status VARCHAR(24)`, `subtotal NUMERIC(19,2)`, `discount_total NUMERIC(19,2)`, `tax_total NUMERIC(19,2)`, `grand_total NUMERIC(19,2)`, `currency_code`, `valid_until DATE`, `revision_reason VARCHAR(500)`, `is_current BOOLEAN DEFAULT false`, `approved_at TIMESTAMPTZ`, `approved_by UUID`, `created_by UUID`, `created_at TIMESTAMPTZ DEFAULT now()` | `UNIQUE(tenant_id, quotation_id, version_no)`; unique partial `(tenant_id, quotation_id) WHERE is_current`; check `version_no >= 1`, status enum | `(tenant_id, quotation_id)`; `(tenant_id, status)` |
| 17 | `crm_quotation_lines` | `quotation_version_id UUID NOT NULL FK crm_quotation_versions`, `line_no INT`, `sku_id UUID NOT NULL`, `sku_code VARCHAR(64)`, `description VARCHAR(500)`, `uom_code VARCHAR(32)`, `qty NUMERIC(18,6)`, `unit_price NUMERIC(19,4)`, `discount_pct NUMERIC(5,2)`, `discount_amount NUMERIC(19,2)`, `tax_rate NUMERIC(5,2)`, `line_subtotal NUMERIC(19,2)`, `line_total NUMERIC(19,2)`, `custom_fields_data JSONB`, `form_version` | `UNIQUE(tenant_id, quotation_version_id, line_no)`; check `qty > 0`, `unit_price >= 0`, `discount_pct BETWEEN 0 AND 100`, `tax_rate BETWEEN 0 AND 100` | `(tenant_id, quotation_version_id)`, `(tenant_id, sku_id)` |
| 18 | `crm_sales_orders` | `order_no VARCHAR(40)`, `account_id UUID NOT NULL FK crm_accounts`, `opportunity_id UUID FK crm_opportunities`, `quotation_id UUID FK crm_quotations`, `quotation_version_id UUID FK crm_quotation_versions`, `contract_id UUID FK crm_contracts`, `price_list_id UUID FK crm_price_lists`, `status VARCHAR(28)`, `confirmation_mode VARCHAR(16)`, `currency_code`, `subtotal`, `discount_total`, `tax_total`, `grand_total`, `delivered_amount NUMERIC(19,2) DEFAULT 0`, `owner_employee_id`, `branch_id`, `team_id`, `source_type VARCHAR(16)`, `source_ref_id UUID`, `expected_delivery_date DATE`, `confirmed_at TIMESTAMPTZ`, `confirmed_by UUID`, `cancelled_at TIMESTAMPTZ`, `cancelled_by UUID`, `close_remaining_reason VARCHAR(500)`, `custom_fields_data JSONB`, `form_version`, `archived_at` | `UNIQUE(tenant_id, order_no)`; check status enum (`DRAFT`,`PENDING_APPROVAL`,`APPROVED`,`CONFIRMED`,`CONFIRMED_BACKORDER`,`PARTIAL_DELIVERED`,`DELIVERED`,`CANCELLED`,`CLOSED_REMAINING`,`CLOSED`), `confirmation_mode IN ('STOCK_RESERVED','BACKORDER')` hoặc null, `source_type IN ('QUOTATION','OPPORTUNITY','CUSTOMER')` | `(tenant_id, account_id, status)`, `(tenant_id, status, created_at DESC)`, `(tenant_id, branch_id, created_at DESC)`, `(tenant_id, owner_employee_id, status)` |
| 19 | `crm_sales_order_lines` | `order_id UUID NOT NULL FK crm_sales_orders`, `line_no INT`, `sku_id UUID NOT NULL`, `sku_code`, `description`, `uom_code`, `qty NUMERIC(18,6)`, `delivered_qty NUMERIC(18,6) DEFAULT 0`, `closed_remaining_qty NUMERIC(18,6) DEFAULT 0`, `reserved_qty NUMERIC(18,6) DEFAULT 0`, `stock_reservation_ids JSONB`, `unit_price NUMERIC(19,4)`, `discount_pct`, `discount_amount`, `tax_rate`, `line_subtotal`, `line_total`, `custom_fields_data JSONB`, `form_version` | `UNIQUE(tenant_id, order_id, line_no)`; check `qty > 0`, `delivered_qty >= 0`, `closed_remaining_qty >= 0`, `delivered_qty + closed_remaining_qty <= qty` | `(tenant_id, order_id)`, `(tenant_id, sku_id)` |
| 20 | `crm_contracts` | `contract_no VARCHAR(40)`, `account_id UUID NOT NULL FK crm_accounts`, `title VARCHAR(255)`, `status VARCHAR(24)`, `signed_date DATE`, `start_date DATE`, `end_date DATE`, `contract_value NUMERIC(19,2)`, `currency_code`, `owner_employee_id`, `branch_id`, `team_id`, `renewal_notice_days INT DEFAULT 30`, `custom_fields_data JSONB`, `form_version`, `archived_at` | `UNIQUE(tenant_id, contract_no)`; check status enum (`DRAFT`,`PENDING_APPROVAL`,`ACTIVE`,`EXPIRING_SOON`,`EXPIRED`,`TERMINATED`,`REJECTED`), `end_date IS NULL OR start_date IS NULL OR end_date >= start_date` | `(tenant_id, account_id)`, `(tenant_id, status, end_date)`, `(tenant_id, branch_id)` |
| 21 | `crm_contract_orders` | `contract_id UUID NOT NULL FK crm_contracts`, `sales_order_id UUID NOT NULL FK crm_sales_orders`, `created_by`, `created_at` | `UNIQUE(tenant_id, contract_id, sales_order_id)` | `(tenant_id, sales_order_id)` |
| 22 | `crm_payment_milestones` | `contract_id UUID FK crm_contracts`, `sales_order_id UUID FK crm_sales_orders`, `milestone_no INT`, `name VARCHAR(200)`, `due_date DATE`, `amount NUMERIC(19,2)`, `paid_amount NUMERIC(19,2) DEFAULT 0`, `status VARCHAR(16)` | Check `(contract_id IS NOT NULL OR sales_order_id IS NOT NULL)`, `amount > 0`, `paid_amount >= 0`, `status IN ('PLANNED','DUE','PARTIALLY_PAID','PAID','OVERDUE','CANCELLED')`; unique partial `(tenant_id, contract_id, milestone_no) WHERE contract_id IS NOT NULL`, `(tenant_id, sales_order_id, milestone_no) WHERE sales_order_id IS NOT NULL` | `(tenant_id, due_date, status)`, `(tenant_id, contract_id)`, `(tenant_id, sales_order_id)` |
| 23 | `crm_payment_receipts` | `receipt_no VARCHAR(40)`, `account_id UUID NOT NULL FK crm_accounts`, `receipt_date DATE`, `amount NUMERIC(19,2)`, `currency_code`, `payment_method VARCHAR(24)`, `bank_reference VARCHAR(128)`, `status VARCHAR(24)`, `note VARCHAR(500)`, `idempotency_key VARCHAR(160)`, `created_by/created_at`, `posted_by/posted_at`, `reversed_by/reversed_at`, `reversal_receipt_id UUID FK crm_payment_receipts` | `UNIQUE(tenant_id, receipt_no)`; unique partial `(tenant_id, idempotency_key) WHERE idempotency_key IS NOT NULL`; check `amount > 0`, `payment_method IN ('CASH','BANK_TRANSFER','OTHER')`, status (`DRAFT`,`PENDING_APPROVAL`,`POSTED`,`REVERSAL_PENDING`,`REVERSED`,`CANCELLED`) | `(tenant_id, account_id, receipt_date DESC)`, `(tenant_id, status)` |
| 24 | `crm_payment_allocations` | `receipt_id UUID NOT NULL FK crm_payment_receipts`, `account_id UUID NOT NULL`, `order_id UUID FK crm_sales_orders`, `milestone_id UUID FK crm_payment_milestones`, `amount NUMERIC(19,2)`, `allocation_type VARCHAR(16)`, `created_by`, `created_at` | Check `amount > 0`, `allocation_type IN ('ORDER','MILESTONE','ON_ACCOUNT')`, `order_id IS NOT NULL OR milestone_id IS NOT NULL OR allocation_type='ON_ACCOUNT'` | `(tenant_id, receipt_id)`, `(tenant_id, order_id)`, `(tenant_id, milestone_id)` |
| 25 | `crm_receivable_ledger` | `account_id UUID NOT NULL FK crm_accounts`, `order_id UUID FK crm_sales_orders`, `rma_id UUID FK crm_sales_returns`, `receipt_id UUID FK crm_payment_receipts`, `entry_type VARCHAR(24)`, `entry_date DATE`, `due_date DATE`, `debit_amount NUMERIC(19,2) DEFAULT 0`, `credit_amount NUMERIC(19,2) DEFAULT 0`, `currency_code`, `source_type VARCHAR(24)`, `source_id UUID`, `source_line_id UUID`, `description VARCHAR(500)`, `reverses_entry_id UUID FK crm_receivable_ledger`, `idempotency_key VARCHAR(160)`, `created_by`, `created_at` | Check `debit_amount >= 0`, `credit_amount >= 0`, `(debit_amount > 0) <> (credit_amount > 0)`, `entry_type IN ('ORDER_DELIVERED','RETURN_CREDIT','PAYMENT','REVERSAL','ADJUSTMENT','OPENING')`; unique partial `(tenant_id, idempotency_key) WHERE idempotency_key IS NOT NULL`; **append-only** (trigger + grant) | `(tenant_id, account_id, entry_date)`, `(tenant_id, account_id, due_date)`, `(tenant_id, order_id)`, `(tenant_id, entry_type)` |
| 26 | `crm_sales_returns` | `rma_no VARCHAR(40)`, `order_id UUID NOT NULL FK crm_sales_orders`, `account_id UUID NOT NULL FK crm_accounts`, `status VARCHAR(32)`, `method VARCHAR(16)`, `reason_code VARCHAR(64)`, `reason_note VARCHAR(500)`, `requested_by UUID`, `approved_by UUID`, `approved_at TIMESTAMPTZ`, `inventory_voucher_id UUID`, `inventory_voucher_no VARCHAR(40)`, `stock_received_at TIMESTAMPTZ`, `restocking_fee NUMERIC(19,2) DEFAULT 0`, `accepted_return_amount NUMERIC(19,2)`, `currency_code`, `exchange_order_id UUID FK crm_sales_orders`, `custom_fields_data JSONB`, `form_version`, `idempotency_key VARCHAR(160)`, `archived_at` | `UNIQUE(tenant_id, rma_no)`; unique partial `(tenant_id, idempotency_key) WHERE idempotency_key IS NOT NULL`; check status enum (`DRAFT`,`PENDING_APPROVAL`,`REJECTED`,`APPROVED_WAIT_INVENTORY`,`STOCK_RECEIVED`,`COMPLETED`,`CANCELLED`), `method IN ('CREDIT_NOTE','REFUND','EXCHANGE')`, `restocking_fee >= 0`, `accepted_return_amount >= 0` | `(tenant_id, order_id, status)`, `(tenant_id, account_id, status)`, `(tenant_id, status, created_at DESC)` |
| 27 | `crm_sales_return_lines` | `rma_id UUID NOT NULL FK crm_sales_returns`, `order_line_id UUID NOT NULL FK crm_sales_order_lines`, `line_no INT`, `sku_id UUID NOT NULL`, `uom_code VARCHAR(32)`, `qty NUMERIC(18,6)`, `unit_price NUMERIC(19,4)`, `accepted_amount NUMERIC(19,2)`, `restocking_fee NUMERIC(19,2) DEFAULT 0`, `lot_id UUID`, `serial_nos JSONB`, `condition VARCHAR(16)` | `UNIQUE(tenant_id, rma_id, line_no)`; check `qty > 0`, `condition IN ('GOOD','QUARANTINE')` | `(tenant_id, rma_id)`, `(tenant_id, order_line_id)` |
| 28 | `crm_return_settlements` | `rma_id UUID NOT NULL FK crm_sales_returns`, `method VARCHAR(16)`, `ledger_entry_id UUID FK crm_receivable_ledger`, `refund_receipt_id UUID FK crm_payment_receipts`, `exchange_order_id UUID FK crm_sales_orders`, `amount NUMERIC(19,2)`, `status VARCHAR(16)`, `idempotency_key VARCHAR(160)`, `created_by`, `created_at` | `UNIQUE(tenant_id, rma_id)` (1 settlement/RMA); check `method IN ('CREDIT_NOTE','REFUND','EXCHANGE')`, `amount >= 0`, `status IN ('POSTED','REVERSED')` | `(tenant_id, rma_id)`, `(tenant_id, ledger_entry_id)` |
| 29 | `crm_support_tickets` | `ticket_code VARCHAR(40)`, `account_id UUID NOT NULL FK crm_accounts`, `order_id UUID FK crm_sales_orders`, `contact_id UUID FK crm_contacts`, `serial_no VARCHAR(128)`, `subject VARCHAR(255)`, `description TEXT`, `priority VARCHAR(16)`, `category_code VARCHAR(64)`, `status VARCHAR(24)`, `assignee_employee_id`, `branch_id`, `team_id`, `sla_policy_id UUID FK crm_sla_policies`, `first_response_due_at TIMESTAMPTZ`, `resolution_due_at TIMESTAMPTZ`, `first_responded_at TIMESTAMPTZ`, `paused_at TIMESTAMPTZ`, `paused_total_seconds BIGINT DEFAULT 0`, `sla_state VARCHAR(24)`, `closed_at TIMESTAMPTZ`, `closed_by UUID`, `custom_fields_data JSONB`, `form_version`, `archived_at` | `UNIQUE(tenant_id, ticket_code)`; check priority enum (`LOW`,`MEDIUM`,`HIGH`,`URGENT`), status enum (`NEW`,`OPEN`,`IN_PROGRESS`,`WAITING_CUSTOMER`,`RESOLVED`,`CLOSED`,`CANCELLED`), `sla_state IN ('ON_TRACK','WARNING','BREACHED','PAUSED','CLOSED')`, `paused_total_seconds >= 0` | `(tenant_id, status, priority)`, `(tenant_id, assignee_employee_id, status)`, `(tenant_id, account_id)`, `(tenant_id, sla_state, resolution_due_at)` |
| 30 | `crm_ticket_sla_events` | `ticket_id UUID NOT NULL FK crm_support_tickets`, `event_type VARCHAR(24)`, `occurred_at TIMESTAMPTZ NOT NULL`, `actor_id UUID`, `detail JSONB`, `created_at TIMESTAMPTZ DEFAULT now()` | Check event type enum (`FIRST_RESPONSE_DUE_SET`,`RESPONSE_LOG`,`PAUSE`,`RESUME`,`WARNING_75`,`BREACH_100`,`ESCALATE`,`CLOSE`,`REOPEN`); **append-only** | `(tenant_id, ticket_id, occurred_at)` |
| 31 | `crm_csat_responses` | `ticket_id UUID NOT NULL FK crm_support_tickets`, `account_id UUID NOT NULL FK crm_accounts`, `contact_id UUID FK crm_contacts`, `score INT`, `status VARCHAR(16)`, `comment VARCHAR(1000)`, `channel VARCHAR(16)`, `sent_at TIMESTAMPTZ`, `responded_at TIMESTAMPTZ`, `form_id UUID`, `form_version VARCHAR(32)` | Check `score IS NULL OR score BETWEEN 1 AND 5`, `status IN ('PENDING','SENT','RESPONDED','EXPIRED','CANCELLED')`, `channel IN ('IN_APP','EMAIL','PUBLIC_FORM','PHONE')` | `(tenant_id, ticket_id)`, `(tenant_id, account_id, status)` |
| 32 | `crm_activities` | `entity_type VARCHAR(24)`, `entity_id UUID`, `activity_type VARCHAR(24)`, `subject VARCHAR(255)`, `content TEXT`, `happened_at TIMESTAMPTZ NOT NULL`, `owner_employee_id`, `branch_id`, `location JSONB`, `source_event_id UUID`, `metadata JSONB`, `created_by`, `created_at` | Check `entity_type IN ('LEAD','ACCOUNT','CONTACT','OPPORTUNITY','QUOTATION','SALES_ORDER','CONTRACT','RMA','TICKET')`, `activity_type IN ('CALL','MEETING','EMAIL','NOTE','CHECK_IN','STATUS_CHANGE','SYSTEM','DIRECT_SALES')` | `(tenant_id, entity_type, entity_id, happened_at DESC)`, `(tenant_id, owner_employee_id, happened_at DESC)`, `(tenant_id, activity_type, happened_at)` |
| 33 | `crm_tasks` | `entity_type VARCHAR(24)`, `entity_id UUID`, `title VARCHAR(255)`, `description TEXT`, `due_at TIMESTAMPTZ`, `assignee_employee_id`, `status VARCHAR(16)`, `priority VARCHAR(16)`, `completed_at TIMESTAMPTZ` | Check status (`OPEN`,`IN_PROGRESS`,`DONE`,`CANCELLED`), priority (`LOW`,`MEDIUM`,`HIGH`) | `(tenant_id, assignee_employee_id, status, due_at)`, `(tenant_id, entity_type, entity_id)` |

### 3.3. Audit & tích hợp (8 bảng)

| # | Bảng | Cột chính (ngoài `id`, `tenant_id`) | PK / FK / Unique / Check | Index chính |
| :---: | :--- | :--- | :--- | :--- |
| 34 | `crm_approval_history` | `entity_type VARCHAR(24)`, `entity_id UUID`, `workflow_instance_id UUID`, `step_no INT`, `decision VARCHAR(24)`, `actor_id UUID`, `actor_role VARCHAR(64)`, `comment VARCHAR(1000)`, `decided_at TIMESTAMPTZ NOT NULL`, `source_event_id UUID`, `created_at TIMESTAMPTZ DEFAULT now()` | Check decision (`SUBMIT`,`APPROVE`,`REJECT`,`REQUEST_CHANGES`,`DELEGATE`,`ESCALATE`); **append-only** | `(tenant_id, entity_type, entity_id, decided_at)`, `(tenant_id, workflow_instance_id)` |
| 35 | `crm_field_diffs` | `entity_type VARCHAR(24)`, `entity_id UUID`, `field_name VARCHAR(128)`, `old_value JSONB`, `new_value JSONB`, `reason VARCHAR(500)`, `changed_by UUID`, `changed_at TIMESTAMPTZ NOT NULL DEFAULT now()`, `workflow_instance_id UUID`, `source_event_id UUID` | **append-only** | `(tenant_id, entity_type, entity_id, changed_at DESC)`, `(tenant_id, field_name)` |
| 36 | `crm_lineage_edges` | `from_type VARCHAR(24)`, `from_id UUID`, `to_type VARCHAR(24)`, `to_id UUID`, `relation VARCHAR(32)`, `created_at TIMESTAMPTZ NOT NULL DEFAULT now()`, `created_by UUID` | `UNIQUE(tenant_id, from_type, from_id, to_type, to_id, relation)`; check relation enum (`CONVERTED_TO`,`REVISED_FROM`,`QUOTED_TO`,`ORDERED_FROM`,`RESERVED_BY`,`DELIVERED_BY`,`INVOICED_BY`,`PAID_BY`,`RETURNED_BY`,`SETTLED_BY`,`DOCUMENTED_BY`,`TICKET_FOR`,`CSAT_FOR`); **append-only** | `(tenant_id, from_type, from_id)`, `(tenant_id, to_type, to_id)` |
| 37 | `crm_form_snapshots` | `entity_type VARCHAR(24)`, `entity_id UUID`, `form_id UUID`, `form_version VARCHAR(32)`, `schema_json JSONB`, `custom_fields_data JSONB`, `system_locked_hash VARCHAR(64)`, `captured_at TIMESTAMPTZ DEFAULT now()`, `created_by UUID` | **Append-only**; index unique `(tenant_id, entity_type, entity_id, form_id, form_version)` | `(tenant_id, entity_type, entity_id, captured_at DESC)` |
| 38 | `crm_workflow_links` | `entity_type VARCHAR(24)`, `entity_id UUID`, `trigger_code VARCHAR(64)`, `definition_key VARCHAR(128)`, `workflow_instance_id UUID NOT NULL`, `status VARCHAR(24)`, `requested_by UUID`, `requested_at TIMESTAMPTZ NOT NULL DEFAULT now()`, `completed_at TIMESTAMPTZ`, `updated_at TIMESTAMPTZ DEFAULT now()` | `UNIQUE(tenant_id, workflow_instance_id)`; check status (`OPEN`,`APPROVED`,`REJECTED`,`CANCELLED`,`ESCALATED`) | `(tenant_id, entity_type, entity_id)`, `(tenant_id, status)` |
| 39 | `crm_document_links` | `entity_type VARCHAR(24)`, `entity_id UUID`, `document_type VARCHAR(32)`, `template_code VARCHAR(80)`, `doctpl_snapshot_id UUID`, `document_code VARCHAR(80)`, `format VARCHAR(8)`, `watermark_mode VARCHAR(24)`, `status VARCHAR(24)`, `issued_at TIMESTAMPTZ`, `created_by`, `created_at` | Check `document_type IN ('QUOTATION','SALES_ORDER','CONTRACT','AR_STATEMENT','RMA','OTHER')`, `format IN ('PDF','DOCX','XLSX','HTML')`, `watermark_mode IN ('NONE','DRAFT_PENDING_APPROVAL')`; unique partial `(tenant_id, doctpl_snapshot_id) WHERE doctpl_snapshot_id IS NOT NULL` | `(tenant_id, entity_type, entity_id)`, `(tenant_id, document_type)` |
| 40 | `crm_email_logs` | `entity_type VARCHAR(24)`, `entity_id UUID`, `doctpl_email_log_id UUID`, `doctpl_snapshot_id UUID`, `subject VARCHAR(500)`, `status VARCHAR(24)`, `recipient_count INT`, `sent_at TIMESTAMPTZ`, `source_event_id UUID`, `created_at TIMESTAMPTZ DEFAULT now()` | `UNIQUE(tenant_id, doctpl_email_log_id)`; unique partial `(tenant_id, source_event_id) WHERE source_event_id IS NOT NULL`; check status (`QUEUED`,`SENT`,`FAILED`,`BOUNCED`) | `(tenant_id, entity_type, entity_id, created_at DESC)` |
| 41 | `crm_processed_events` | `event_id UUID NOT NULL`, `event_type VARCHAR(150)`, `source_module VARCHAR(100)`, `aggregate_id VARCHAR(200)`, `processed_at TIMESTAMPTZ DEFAULT now()`, `result_code VARCHAR(100)` | `UNIQUE(tenant_id, event_id)`; **insert-only** | `(tenant_id, event_type, processed_at)` |

### 3.4. Lưu Người Giới Thiệu — Referral (Owner-confirmed 2026-12-22)

- **Áp dụng cho:** `crm_leads` và `crm_accounts` (cùng bộ 6 cột, không bảng riêng, không bảng hoa hồng — tổng bảng giữ **41**).
- **Quy tắc DB shape:** `referrer_type` ∈ `NONE|EMPLOYEE|CUSTOMER|OTHER` (mặc định `NONE`); `NONE` mọi trường referrer khác NULL; `EMPLOYEE` bắt buộc `referrer_employee_id`, `referrer_account_id` NULL; `CUSTOMER` bắt buộc `referrer_account_id`, `referrer_employee_id` NULL, với `crm_accounts` thêm `referrer_account_id <> id`; `OTHER` bắt buộc `referrer_name`, hai ID NULL. `referrer_name` có thể lưu snapshot hiển thị cho `EMPLOYEE`/`CUSTOMER`; `referrer_phone`/`referrer_note` tuỳ chọn.
- **Validate ứng dụng (bắt buộc):** `EMPLOYEE` qua `EmployeeDirectoryPort` (active + trong phạm vi caller); `CUSTOMER` qua repository CRM (cùng tenant/RLS + data scope, không tự giới thiệu); mọi thay đổi referrer ghi `crm_field_diffs` Before/After; lỗi field → 400 `CRM_REFERRER_INVALID`, ngoài scope → 403 `CRM_DATA_SCOPE_DENIED`, tự giới thiệu → 422 `CRM_REFERRER_SELF_REFERENCE`; không ghi một phần.
- **Không có:** cột/bảng/trigger/công thức/phiếu/ledger hoa hồng; không lưu PII referrer vào payload outbox; khi nhân viên/khách giới thiệu ngừng hoạt động, giữ ID + snapshot lịch sử, UI hiển thị nhãn i18n "Không còn hiệu lực".
- **Index:** `(tenant_id, referrer_type)`, `(tenant_id, referrer_employee_id)`, `(tenant_id, referrer_account_id)` trên cả hai bảng (phục vụ filter theo referrer nếu bật; không bắt buộc sort).

---

## 4. Quan Hệ / ERD Tóm Tắt

```mermaid
erDiagram
    CRM_ACCOUNTS ||--o{ CRM_CONTACTS : has
    CRM_ACCOUNTS ||--o{ CRM_ACCOUNT_ADDRESSES : has
    CRM_ACCOUNTS ||--o{ CRM_OPPORTUNITIES : owns
    CRM_ACCOUNTS ||--|| CRM_CREDIT_SNAPSHOTS : snapshot
    CRM_PIPELINES ||--o{ CRM_PIPELINE_STAGES : stages
    CRM_PIPELINE_STAGES ||--o{ CRM_OPPORTUNITIES : stage
    CRM_PRICE_LISTS ||--o{ CRM_PRICE_LIST_ITEMS : items
    CRM_ACCOUNTS ||--o{ CRM_QUOTATIONS : has
    CRM_QUOTATIONS ||--o{ CRM_QUOTATION_VERSIONS : versions
    CRM_QUOTATION_VERSIONS ||--o{ CRM_QUOTATION_LINES : lines
    CRM_QUOTATIONS ||--o{ CRM_SALES_ORDERS : converts
    CRM_SALES_ORDERS ||--o{ CRM_SALES_ORDER_LINES : lines
    CRM_ACCOUNTS ||--o{ CRM_CONTRACTS : signs
    CRM_CONTRACTS ||--o{ CRM_CONTRACT_ORDERS : links
    CRM_CONTRACTS ||--o{ CRM_PAYMENT_MILESTONES : milestones
    CRM_ACCOUNTS ||--o{ CRM_PAYMENT_RECEIPTS : pays
    CRM_PAYMENT_RECEIPTS ||--o{ CRM_PAYMENT_ALLOCATIONS : allocates
    CRM_ACCOUNTS ||--o{ CRM_RECEIVABLE_LEDGER : ledger
    CRM_SALES_ORDERS ||--o{ CRM_SALES_RETURNS : returns
    CRM_SALES_RETURNS ||--o{ CRM_SALES_RETURN_LINES : lines
    CRM_SALES_RETURNS ||--o| CRM_RETURN_SETTLEMENTS : settles
    CRM_ACCOUNTS ||--o{ CRM_SUPPORT_TICKETS : tickets
    CRM_SUPPORT_TICKETS ||--o{ CRM_TICKET_SLA_EVENTS : sla
    CRM_SUPPORT_TICKETS ||--o{ CRM_CSAT_RESPONSES : csat
    CRM_LEADS ||--o| CRM_ACCOUNTS : converts
```

---

## 5. RLS, Grant, Append-Only & Invariant

### 5.1. Policy mẫu (áp cho cả 41 bảng)

```sql
ALTER TABLE public.crm_leads ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.crm_leads FORCE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS pol_crm_leads_tenant ON public.crm_leads;
CREATE POLICY pol_crm_leads_tenant ON public.crm_leads
  FOR ALL
  USING (tenant_id = public.op_current_tenant())
  WITH CHECK (tenant_id = public.op_current_tenant());
```

- Cùng mẫu cho 41 bảng (tên policy `pol_<table>_tenant`); không có bảng nào `tenant_id` nullable; không dùng system-tenant row (không có dữ liệu hệ thống dùng chung trong CRM).
- `public.op_current_tenant()` đã tồn tại (`V10.0.0`/`V12.0.0`); không cần function mới. Nếu cần helper append-only thì tạo function trong `V12.14.0` (xem §5.3).
- Invariant check cuối `V12.14.0`: mọi bảng `crm_*` tồn tại, có `rowsecurity` + `forcerowsecurity` + ≥ 1 policy; `openerp_app` không phải superuser/bypass; không có bảng `crm_*` nào thiếu `tenant_id`.

### 5.2. Grant cho `openerp_app`

```sql
-- Bảng nghiệp vụ thường
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE public.crm_leads TO openerp_app;
-- Bảng append-only (ledger, approval_history, field_diffs, lineage_edges,
-- form_snapshots, ticket_sla_events, processed_events)
GRANT SELECT, INSERT ON TABLE public.crm_receivable_ledger TO openerp_app;
REVOKE UPDATE, DELETE ON TABLE public.crm_receivable_ledger FROM openerp_app;
```

- Role `openerp_app` không sở hữu bảng/schema; migration chạy bằng owner/superuser; `GRANT USAGE ON SCHEMA public TO openerp_app` đã có.
- Không cấp quyền trên `legacy_migration_runs` (giữ nguyên).

### 5.3. Append-only (DB + ứng dụng)

```sql
CREATE OR REPLACE FUNCTION public.crm_block_append_only_mutation()
RETURNS trigger
LANGUAGE plpgsql
AS $$
BEGIN
  RAISE EXCEPTION 'append-only table % does not allow %', TG_TABLE_NAME, TG_OP;
END
$$;

CREATE TRIGGER trg_crm_receivable_ledger_append_only
  BEFORE UPDATE OR DELETE ON public.crm_receivable_ledger
  FOR EACH ROW EXECUTE FUNCTION public.crm_block_append_only_mutation();
```

- Áp trigger tương tự cho 7 bảng append-only: `crm_receivable_ledger`, `crm_approval_history`, `crm_field_diffs`, `crm_lineage_edges`, `crm_form_snapshots`, `crm_ticket_sla_events`, `crm_processed_events`.
- Phía ứng dụng: repository chỉ expose `persist`/`find` cho các bảng này, không có `update/delete`; sai sót dữ liệu tài chính ghi bút toán `REVERSAL`/`ADJUSTMENT` mới tham chiếu `reverses_entry_id`.
- Lưu ý migration/seed: không seed rồi update các bảng append-only; nếu cần sửa dữ liệu vận hành phải do owner thực hiện ngoài app kèm quy trình/backup.

### 5.4. Concurrency & idempotency DB

| Tình huống | Cơ chế DB |
| :--- | :--- |
| Xác nhận SO đồng thời cùng khách (AC-10) | `SELECT ... FROM crm_credit_snapshots WHERE tenant_id = ? AND account_id = ? FOR UPDATE`; nếu chưa có row → `INSERT ... ON CONFLICT (tenant_id, account_id) DO NOTHING` rồi `SELECT FOR UPDATE`; tính `remaining = credit_limit - (open_receivable + pending_exposure)` sau lock; 1 transaction/đơn |
| Double confirm/cancel SO | Trạng thái + điều kiện update (`WHERE status IN (...)`), kiểm `rowcount`; unique/khóa trạng thái; idempotency key reserve/release |
| Double event delivery | `crm_processed_events UNIQUE(tenant_id, event_id)`; insert trước/song song; nếu conflict → bỏ qua effect |
| Double ledger (DELIVERY_OUT/RETURN_IN) | Unique partial theo `idempotency_key` (ví dụ `ledger:<event_id>:<source_line_id>:<entry_type>`) + `crm_processed_events` |
| Idempotent receipt/RMA | Unique partial `(tenant_id, idempotency_key)` + mã chứng từ unique |
| Credit snapshot | Cập nhật cùng transaction với ledger; `updated_at`/`updated_by`; không cache làm nguồn sự thật |

---

## 6. Mapping Entity → Table → Entity Registry

- Quy ước tên: `Crm<TênPascalCase>`; mọi entity có `@Entity`, `@Table(name="<table>")`, `@RegisterEntity(moduleKey="crm", table="<table>", schema="public", fields={...})`, repository `@PersistenceUnit("pu-crm")`.

| # | Entity (`com.vn9melody.openerp.plugins.crm.entity.*`) | Table | Entity Registry `module_key` |
| :---: | :--- | :--- | :--- |
| 1 | `CrmTenantSettings` | `crm_tenant_settings` | `crm` |
| 2 | `CrmLeadAssignmentRule` | `crm_lead_assignment_rules` | `crm` |
| 3 | `CrmDuplicateRule` | `crm_duplicate_rules` | `crm` |
| 4 | `CrmPipeline` | `crm_pipelines` | `crm` |
| 5 | `CrmPipelineStage` | `crm_pipeline_stages` | `crm` |
| 6 | `CrmPriceList` | `crm_price_lists` | `crm` |
| 7 | `CrmPriceListItem` | `crm_price_list_items` | `crm` |
| 8 | `CrmSlaPolicy` | `crm_sla_policies` | `crm` |
| 9 | `CrmLead` | `crm_leads` | `crm` |
| 10 | `CrmAccount` | `crm_accounts` | `crm` |
| 11 | `CrmContact` | `crm_contacts` | `crm` |
| 12 | `CrmAccountAddress` | `crm_account_addresses` | `crm` |
| 13 | `CrmOpportunity` | `crm_opportunities` | `crm` |
| 14 | `CrmCreditSnapshot` | `crm_credit_snapshots` | `crm` |
| 15 | `CrmQuotation` | `crm_quotations` | `crm` |
| 16 | `CrmQuotationVersion` | `crm_quotation_versions` | `crm` |
| 17 | `CrmQuotationLine` | `crm_quotation_lines` | `crm` |
| 18 | `CrmSalesOrder` | `crm_sales_orders` | `crm` |
| 19 | `CrmSalesOrderLine` | `crm_sales_order_lines` | `crm` |
| 20 | `CrmContract` | `crm_contracts` | `crm` |
| 21 | `CrmContractOrder` | `crm_contract_orders` | `crm` |
| 22 | `CrmPaymentMilestone` | `crm_payment_milestones` | `crm` |
| 23 | `CrmPaymentReceipt` | `crm_payment_receipts` | `crm` |
| 24 | `CrmPaymentAllocation` | `crm_payment_allocations` | `crm` |
| 25 | `CrmReceivableLedger` | `crm_receivable_ledger` | `crm` |
| 26 | `CrmSalesReturn` | `crm_sales_returns` | `crm` |
| 27 | `CrmSalesReturnLine` | `crm_sales_return_lines` | `crm` |
| 28 | `CrmReturnSettlement` | `crm_return_settlements` | `crm` |
| 29 | `CrmSupportTicket` | `crm_support_tickets` | `crm` |
| 30 | `CrmTicketSlaEvent` | `crm_ticket_sla_events` | `crm` |
| 31 | `CrmCsatResponse` | `crm_csat_responses` | `crm` |
| 32 | `CrmActivity` | `crm_activities` | `crm` |
| 33 | `CrmTask` | `crm_tasks` | `crm` |
| 34 | `CrmApprovalHistory` | `crm_approval_history` | `crm` |
| 35 | `CrmFieldDiff` | `crm_field_diffs` | `crm` |
| 36 | `CrmLineageEdge` | `crm_lineage_edges` | `crm` |
| 37 | `CrmFormSnapshot` | `crm_form_snapshots` | `crm` |
| 38 | `CrmWorkflowLink` | `crm_workflow_links` | `crm` |
| 39 | `CrmDocumentLink` | `crm_document_links` | `crm` |
| 40 | `CrmEmailLog` | `crm_email_logs` | `crm` |
| 41 | `CrmProcessedEvent` | `crm_processed_events` | `crm` |

---

## 7. Index Cho Bộ Lọc / Sắp Xếp URL State

- Allowlist sort/filter API (`DES-API` §5) chỉ cho cột có index dẫn đầu `tenant_id`; ví dụ:
  - Leads: `created_at`, `updated_at`, `lead_code`, `status`, `owner_employee_id`, `branch_id`, `sla_deadline_at`.
  - Accounts: `created_at`, `account_code`, `name`, `status`, `owner_employee_id`, `branch_id`, `tier`.
  - Opportunities: `expected_close_date`, `expected_amount`, `weighted_amount`, `created_at`.
  - Quotations/Orders: `created_at`, `quotation_no`/`order_no`, `status`, `grand_total`, `valid_until`/`expected_delivery_date`.
  - Receivables/Aging: query theo `entry_date`/`due_date`/`account_id`; rổ tuổi nợ tính theo `due_date` so với ngày hiện tại; index `(tenant_id, account_id, due_date)`.
  - Tickets: `created_at`, `priority`, `status`, `sla_state`, `resolution_due_at`, `assignee_employee_id`.
- Cột JSONB động (`custom_fields_data`) lọc theo nhu cầu: dùng biểu thức GIN nếu implementation xác nhận cần (`CREATE INDEX ... USING GIN (custom_fields_data jsonb_path_ops)`); không bắt buộc ở Sprint 14; nếu không index, filter cột động giới hạn tập dữ liệu theo index thời gian/tenant trước.
- Từ chối sort/filter ngoài allowlist → 400 (`VALIDATION_INVALID_ENUM`/`VALIDATION_UNSUPPORTED_SORT`), không 500.

---

## 8. Backfill, Nâng Cấp & Rollback

### 8.1. Backfill `tenant_modules` (V12.15.0)

- Mỗi tenant (trừ system tenant) nhận thêm row `module_key='crm'`: `status='ACTIVE'`, `source='DEFAULT'`, `enabled_at=now()`; `ON CONFLICT (tenant_id, module_key) DO NOTHING` (không ghi đè trạng thái nếu đã có do platform/tenant tắt).
- Tenant mới: `TenantOnboardingService`/`enableDefaults` gọi `TenantModuleService.enableDefaults` với 11 module (sau khi implementation cập nhật registry); nếu onboarding chưa đổi kịp, row thiếu → `ModuleAccessFilter` fail-closed 403 và `GET /api/v1/modules` trả `INACTIVE` (log warn), không tự chèn trong GET.
- Permission & role: `ModulePermissionSeeder` startup upsert 63 `crm:*` + gán `TENANT_OWNER`/`TENANT_ADMIN`; seed idempotent 3 vai trò hệ thống mới `CFO` (CFO/Kế toán trưởng), `BRANCH_MANAGER` (Quản lý Chi nhánh), `AUDITOR` (Kiểm toán) và mapping quyền mặc định 9 vai trò theo [DES-API-S14-001](../api/01_DES-API-S14-001_crm_api_design.md) §1.5; không nới quyền hệ thống role khác ngoài mapping đã duyệt (Owner-confirmed 2026-12-22).
- Migration seed không xóa/ghi đè `tenant_modules` 10 module hiện hữu.

### 8.2. Rollback

- Migration additive: rollback an toàn ở mức ứng dụng bằng deploy bản trước/tắt module; **không** chạy `DROP TABLE crm_*` tự động để tránh mất dữ liệu tenant.
- Nếu migration lỗi giữa chừng: Flyway transaction rollback (PostgreSQL) + xác nhận `flyway_schema_history`; khôi phục từ backup nếu cần; ghi rõ quy trình deployment guide.
- Tắt module `crm`: dữ liệu 41 bảng giữ nguyên; bật lại phục hồi; outbox event của CRM nếu target tắt bị `SKIPPED` (không tự chạy lại — ops theo dõi).
- Backup: `sme:backup`/`pg_dump` trước deploy production; test restore trên môi trường QA trước khi chạy migration.

### 8.3. Data retention & PII

- Trường PII/nhạy cảm: `crm_leads.phone/email/tax_code`, `crm_accounts.phone/email/tax_code`, `crm_contacts.full_name/email/phone`, địa chỉ, **`crm_leads`/`crm_accounts.referrer_name/referrer_phone/referrer_note`**, `crm_support_tickets.description`, `crm_activities.content/location`, `crm_csat_responses.comment`, `crm_email_logs.subject`.
- Không đưa các trường này vào payload outbox (chỉ ID/mã/trạng thái/severity/recipient ids) hoặc log; không log token.
- Retention: cấu hình theo tenant/registry; archival (`archived_at`) thay vì xóa cứng; dữ liệu tài chính/audit (ledger, approval, diff, lineage) giữ theo chính sách kế toán/kiểm toán; không xóa ngoài quy trình có audit/backup.
- Export/report tôn trọng Data Scope + RLS; không xuất dữ liệu ngoài tenant.

---

## 9. Test CSDL Dự Kiến (Chưa Chạy — tại bản 1.1; kết quả thực tế xem §10.1)

| Nhóm test | Nội dung | File dự kiến |
| :--- | :--- | :--- |
| Schema/RLS | 41 bảng tồn tại, ENABLE/FORCE RLS, policy đủ; `openerp_app` không owner/superuser; GUC thiếu → 0 dòng/ghi bị chặn; tenant A không thấy tenant B | `src/backend/src/test/java/com/vn9melody/openerp/db/UnifiedSchemaRlsTest.java` (cập nhật) + `plugins/crm/src/test/java/.../CrmRlsIntegrationTest.java` (mới, PostgreSQL thật) |
| Append-only | UPDATE/DELETE trên 7 bảng append-only bị trigger + grant chặn | `CrmAppendOnlyIntegrationTest` (PostgreSQL thật) |
| Concurrency | 5 request confirm SO đồng thời cùng account khi còn 1 slot credit → đúng 1 thành công (hoặc credit override), 0 vượt trần | `CrmCreditConcurrencyIntegrationTest` |
| Idempotency | Outbox event trùng `event_id`; reserve/release trùng `idempotencyKey`; ledger không cộng trùng | `CrmIdempotencyIntegrationTest` |
| Migration | V12.14/V12.15 chạy trên DB migrated; backfill 11 module/tenant; idempotent chạy lại (Flyway) | `UnifiedSchemaRlsTest` + `CrmMigrationBackfillIntegrationTest` |
| Referral DB shape | `crm_leads`/`crm_accounts` lưu đủ 6 cột referrer; check constraint từ chối shape sai; `referrer_account_id` FK cùng tenant/RLS; không có bảng hoa hồng (tổng 41 bảng); cross-tenant referrer không đọc được | `CrmLeadApiIntegrationTest`, `CrmAccountApiIntegrationTest`, `CrmRlsIntegrationTest` (PostgreSQL thật) |

- Tất cả test chạy trên **PostgreSQL & Redis thật** với dữ liệu seeded/migrated; **không** H2/in-memory mock DB; **chưa chạy** ở đợt docs-only này.

---

## 10. Đồng Bộ Triển Khai Thực Tế & Mục Mở (1.2 — `TR-S14-001` 1.2 QA Pass)

> Nguồn: triển khai thực tế + `TR-S14-001` 1.2 (QA Pass, 34/34 AC, 143/143 backend test, 58/58 static) + `REV-S14-003` 1.3. Bản 1.2 chỉ **đồng bộ tài liệu thiết kế** với thực tế; không tạo approval mới, không thay đổi Gate DES `REV-S14-002` 1.0, không đổi trạng thái Owner acceptance/closure.

### 10.1. Migration, RLS & test DB thực tế

| Hạng mục | Kết quả thực tế (`TR-S14-001` 1.2) |
| :--- | :--- |
| Flyway | `V12.14.0` (`crm module schema`) + `V12.15.0` (`crm module seed`) success=`t` trên PostgreSQL 16; **41 bảng `crm_*`**; không có migration mới ở lượt retest vòng 2; không sửa `V12.0.0`…`V12.13.0` |
| RLS / grant / invariant | 41/41 bảng `crm_*` `ENABLE` + `FORCE` RLS + policy `pol_<table>_tenant`; `openerp_app` `NOSUPERUSER NOBYPASSRLS`, không owner; grant SELECT/INSERT đủ 41 bảng, UPDATE/DELETE 34 bảng thường, 7 bảng append-only chỉ SELECT/INSERT; invariant checks trong `V12.14.0` |
| Backfill | `tenant_modules` 11 module/tenant; tenant QA 11/11 ACTIVE; không ghi đè trạng thái CRM đã tắt; không đổi 10 module cũ/system tenant |
| Test DB (PostgreSQL 16 + Redis 7 thật) | `CrmRlsIntegrationTest` 6/6, `CrmAppendOnlyIntegrationTest` 3/3, `CrmMigrationBackfillIntegrationTest` 2/2, `UnifiedSchemaRlsTest` 11/11; tổng backend 143/143 Pass (CRM 22 class/78 test; DB/Redis QA riêng `openerp_test_s14_qa3_*` + Redis `/3`,`/4`,`/5`,`/10`); 0 H2/mock |
| Tenant QA | 11/11 module ACTIVE; 41 bảng `crm_*`; 58 lead, 15 quotation, 12 đơn, 6 hợp đồng, 5 receivable, 7 ticket, 25 email log tại cuối retest (additive fixture) |

### 10.2. B3 — Form `SYSTEM` tier (Pending Owner/Architect)

- Tầng `scope_level=SYSTEM` hiện là form `PUBLISHED` **tenant-visible** (row theo tenant), **chưa có global cross-tenant row**; `FormDefinitionQueryApiImpl` đọc form `PUBLISHED` theo tenant và phân giải Branch → Tenant → System; `system_locked_fields` gộp mặc định + field khóa của form + document.
- **Không thay đổi schema CRM** trong Sprint 14; `AC-22` đã triển khai/kiểm qua TENANT/BRANCH + system locked fields + `crm_form_snapshots` + schema `CRM_*` 200 (`CrmFormIntegrationTest` 2/2, `FormDefinitionQueryContractsIntegrationTest` 5/5, QA form 7/7).
- **Câu hỏi mở cho Owner/Architect:** có cần global cross-tenant row cho tầng `SYSTEM` hay giữ mô hình tenant-visible? **Giữ Pending — không tự quyết định thay Owner/Architect**; nếu cần thì phải thiết kế bảng/row toàn cục + cơ chế seed/đọc có kiểm soát (ngoài phạm vi 1.2).

### 10.3. B5 — RLS production seeder global role (Pending Owner/Architect/vận hành)

- `CrmRolePermissionSeeder` (startup, idempotent) upsert 3 vai trò hệ thống mới `CFO`/`BRANCH_MANAGER`/`AUDITOR` + 6 role nghiệp vụ vào `roles` với `tenant_id IS NULL` qua `AgroalDataSource`; `roles` có FORCE RLS. Trên local/QA datasource user là superuser nên seed thành công.
- **Production:** seed global role `tenant_id IS NULL` dưới FORCE RLS cần datasource owner/BYPASSRLS hoặc phương án migration/DBA (chạy seed bằng owner/migration role, hoặc cấp quyền tối thiểu cho bước seed). **Pending Owner/Architect/vận hành** — chốt trước triển khai production.
- **Không thay đổi thiết kế RLS fail-closed:** runtime vẫn `openerp_app` `NOSUPERUSER NOBYPASSRLS`, không owner; thiếu GUC fail-closed 0 dòng/không ghi; invariant check `V12.14.0` giữ nguyên; `UnifiedSchemaRlsTest` 11/11, `CrmRlsIntegrationTest` 6/6.

### 10.4. B4 — `POST /api/v1/crm/settings/duplicate-rules` (additive, Pending Owner/Architect)

- Dùng bảng `crm_duplicate_rules` **hiện hữu** (không đổi schema/migration): `UNIQUE (tenant_id, field_code, applies_to)` + check `field_code IN ('TAX_CODE','PHONE','EMAIL')`, `mode IN ('WARN','BLOCK')`, `applies_to IN ('LEAD','ACCOUNT','BOTH')`; service kiểm trùng trước khi persist → 409 `CRM_DUPLICATE_RULE_EXISTS`; audit ghi `crm_field_diffs` (`entity_type='DUPLICATE_RULE'`, `field_name='rule'`).
- Contract chi tiết tại `DES-API-S14-001` 1.2 §5.17.1 / `ADR-S14-002` 1.2 §13.3; **B4 Pending Owner/Architect** (chốt bổ sung chính thức hoặc giữ backlog). Không phát outbox event, không có cột `idempotency_key`.

### 10.5. `BUG-815` — bin-aware reservation (thiết kế chốt 1.3; carry-over `TASK-824`)

- **Lịch sử 1.2:** nguyên nhân DB/schema: `stock_reservations` (inventory) chưa có thông tin bin; `ReservationService.reserveInCurrentTransaction` khóa balance dòng `bin_id IS NULL` trong khi `InventoryAvailabilityApiImpl.check` cộng cả dòng theo bin → kho `bin_mode=SIMPLE` availability 5 nhưng reserve 0 → CRM confirm 422 `CRM_ORDER_INSUFFICIENT_STOCK`. PM decision 2026-12-23: **Open — Deferred** (Sprint 15 backlog + Architect), workaround `bin_mode=NONE`, owner `sdlc-developer`, không chặn QA Pass; không thay đổi schema CRM/inventory trong Sprint 14.
- **Thiết kế chốt 1.3 (2026-12-28 — `TASK-824`):** thêm **cột additive nullable `stock_reservations.bin_allocations JSONB`** qua migration `V12.15.1__inventory_reservation_bin_allocations.sql` (chi tiết §2.1) — **không thêm `bin_id` đơn lẻ** vì một reservation line có thể phân bổ trên nhiều bin để khớp tổng availability cấp kho mà vẫn giữ 1 dòng reservation + 1 `ReservedLine`/request line (contract `InventoryReservationApi` không đổi); JSONB lưu mảng `{bin_id, sku_id, lot_id, qty}` (decimal string), tổng `qty` = phần còn giữ; dòng `bin_mode=NONE`/legacy để `bin_allocations = NULL` và release fallback `bin_id NULL` như hiện hữu. RLS/policy (`pol_stock_reservations_tenant`), grant `openerp_app` (`V12.11.0`) và Entity Registry (`StockReservation` thêm field `binAllocations`) cập nhật additive; không đổi 41 bảng `crm_*`/149 entity/151 bảng RLS; không đổi `crm_processed_events` hay CRM schema. Backup trước deploy; rollback artifact cũ tương thích (bỏ qua cột), không drop cột.
- **Trạng thái:** thiết kế sẵn sàng Developer/QA Sprint 15; code/test/QA carry-over chưa chạy/không ghi Pass ở bản 1.3. Quyết định/invariants/test matrix đầy đủ: [ADR-S14-002](../../05_solutions/03_ADR-S14-002_crm_inprocess_integration_contracts.md) 1.4 §2.2.1/§13.6.

### 10.6. Ghi chú đồng bộ khác

- **`TASK-816`/`BUG-824` (đã đóng):** Core `ModuleEventPublisherImpl.sourceModule` map `doctpl.*` → `document-template`; outbox `doctpl.email.sent`/`doctpl.output.issued` ghi đúng `source_module`; CRM xử lý idempotent qua `crm_processed_events` (`UNIQUE (tenant_id, event_id)`) + `crm_email_logs.source_event_id`; các dòng lịch sử trước fix vẫn `source_module='core'` (không backfill).
- **Export CSV-only (deviation):** không đổi DB; `XLSX` không hỗ trợ (400 `CRM_INVALID_ENUM`); backlog Architect/BA (chi tiết `DES-API` 1.2 §5.17.2).
- **QA/Gate:** `TR-S14-001` 1.2 Pass (34/34 AC, 0 Critical/High mở); `REV-S14-003` 1.3 PM Gate DoD PASS; **Owner acceptance vẫn "Chưa nghiệm thu"**, independent reviewer Pending; không tạo approval mới.

### 10.7. `BUG-832` / `BUG-836` / `BUG-837` — không đổi schema CRM (1.3)

- **`BUG-832`/`TASK-825`:** không có migration/schema change. Giữ nguyên `crm_processed_events` (`uq_crm_processed_events UNIQUE (tenant_id, event_id)`, trigger `trg_crm_processed_events_append_only`, grant `SELECT, INSERT` cho `openerp_app`); xử lý race bằng khóa pessimistic dòng `crm_accounts` (bảng thường, đã có grant/RLS) theo thứ tự UUID trước khi check/ghi processed event + outbox trong cùng transaction; không thêm cột/bảng/index/unique mới, không sửa `V12.14.0`/`V12.15.0`. Chi tiết: [ADR-S14-002](../../05_solutions/03_ADR-S14-002_crm_inprocess_integration_contracts.md) 1.4 §13.9.
- **`BUG-836`/`TASK-827` và `BUG-837`/`TASK-828`:** docs/build-only — không đổi DB/migration/RLS (chi tiết `DES-API-S14-001` 1.4 §5.19.3–§5.19.4, `DES-ARCH-S14-001` 1.3 §4.2.1/§11.9–§11.10).

---

## 11. Liên Kết

- [SOL-S14-001](../../05_solutions/01_SOL-S14-001_crm_module_solution.md) · [ADR-S14-001](../../05_solutions/02_ADR-S14-001_crm_module_11_modular_monolith.md) · [ADR-S14-002](../../05_solutions/03_ADR-S14-002_crm_inprocess_integration_contracts.md)
- [DES-ARCH-S14-001](../architecture/01_DES-ARCH-S14-001_crm_module_architecture.md) · [DES-API-S14-001](../api/01_DES-API-S14-001_crm_api_design.md) · [DES-UI-S14-001](../ui/01_DES-UI-S14-001_crm_ui_design.md) · [TRACE-S14-001](../01_TRACE-S14-001_crm_traceability.md)
- [TR-S14-001](../../08_testing/01_TR-S14-001_crm_module_acceptance.md) · [REV-S14-003](../../09_review/03_REV-S14-003_dod_gate.md) · [TASK-805](../../07_items/TASK-805_crm_database_migrations_rls_seed.md) · [BUG-815](../../07_items/BUG-815_inventory_bin_mode_availability_reservation_mismatch.md) · [BUG-832](../../07_items/BUG-832_crm_receivables_aging_race_processed_events_500.md) · [BUG-836](../../07_items/BUG-836_ac21_account_merge_wording_reconciliation.md) · [BUG-837](../../07_items/BUG-837_host_dist_tailwind_deviation.md)
- Carry-over Sprint 15: [TASK-824](../../../sprint_15_plugin_purchasing/07_items/TASK-824_fix_bug_815_inventory_bin_aware_availability_reservation.md) · [TASK-825](../../../sprint_15_plugin_purchasing/07_items/TASK-825_fix_bug_832_receivables_aging_processed_events_race.md) · [TASK-827](../../../sprint_15_plugin_purchasing/07_items/TASK-827_reconcile_bug_836_ac21_des_api_trace_wording.md) · [TASK-828](../../../sprint_15_plugin_purchasing/07_items/TASK-828_fix_bug_837_tailwind_content_scope_host_image.md)
- [DES-DB-S22-001](../../../sprint_22_modular_monolith/06_designs/db/01_DES-DB-S22-001_unified_schema_rls_legacy_migration.md) · [ADR-S22-003](../../../sprint_22_modular_monolith/05_solutions/04_ADR-S22-003_unified_schema_rls_and_legacy_migration.md)
