# [DES-DB-S15-001] Thiết Kế CSDL Module `purchasing` (Schema `public`, RLS Fail-Closed, `pu-purchasing`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `DES-DB-S15-001` / Thiết kế CSDL & Migration / Sprint 15 (`sprint_15_plugin_purchasing`) |
| Trạng thái / phiên bản / cập nhật | Draft / Self-reviewed — Pending Owner Review / `0.2` / `2026-12-28` |
| Owner / reviewer | `sdlc-architect` (PM thực hiện tuần tự) / Self-reviewed; Pending Owner & Independent Review |
| Đầu vào | [DES-ARCH-S15-001](../architecture/01_DES-ARCH-S15-001_purchasing_module_architecture.md) (v0.1), [ANL-S15-001](../../02_analysis/01_ANL-S15-001_purchasing_supply_workflows.md) (v1.0), [DES-DB-S14-001](../../../sprint_14_plugin_crm/06_designs/db/01_DES-DB-S14-001_crm_database_design.md) (v1.2 — quy ước schema `public` + RLS) |
| Đọc trước / đọc tiếp | Đọc trước: [DES-ARCH-S15-001](../architecture/01_DES-ARCH-S15-001_purchasing_module_architecture.md) / Đọc tiếp: [DES-API-S15-001](../api/01_DES-API-S15-001_purchasing_api_design.md) → [DES-UI-S15-001](../ui/01_DES-UI-S15-001_purchasing_ui_ux.md) |

---

## 1. Quy Ước Lưu Trữ, Cô Lập Tenant & Thứ Tự Migration

- **Một schema `public`:** **41 bảng mới** dùng tiền tố **`pur_*`** (không tạo schema riêng `tenant_<id8>_purchasing`).
- **Tách biệt Seed 2 Lớp:** mọi bảng master & giao dịch chính đều có cột **`is_demo_data BOOLEAN NOT NULL DEFAULT FALSE`** kèm index lọc nhanh khi dọn dữ liệu mẫu (`FL15-S04`). Flyway `V12.17.0` CHỈ backfill `tenant_modules` (và cấu hình Lớp A qua bootstrap seeders), **tuyệt đối không chèn giao dịch mẫu vào migration production**.
- **Tenant cô lập fail-closed:** 100% bảng có `tenant_id UUID NOT NULL`, `ENABLE` + `FORCE ROW LEVEL SECURITY`, policy `tenant_id = public.op_current_tenant()`, `GRANT` tối thiểu cho role runtime `openerp_app` (`NOSUPERUSER`, `NOBYPASSRLS`).
- **Kiểu dữ liệu chuẩn:** PK `UUID DEFAULT gen_random_uuid()`, thời gian `TIMESTAMPTZ`, ngày `DATE`, tiền tổng `NUMERIC(19,2)`, đơn giá `NUMERIC(19,4)`, tỷ lệ `NUMERIC(5,2)`, số lượng `NUMERIC(18,6)`, dữ liệu form động `JSONB`, enum `VARCHAR` + `CHECK` đồng bộ 1-1 Java/TS.
- **Bảo vệ bất biến cấp DB:** trigger `public.fn_pur_prevent_mutation()` chặn mọi `UPDATE` / `DELETE` trên 6 bảng append-only (`pur_budget_ledger`, `pur_ap_ledger`, `pur_approval_logs`, `pur_field_audit_diffs`, `pur_document_lineage`, `pur_po_revisions`).
- **Thứ tự Flyway additive (`src/backend/src/main/resources/db/migration/`):**
  1. `V12.16.0__purchasing_module_schema.sql`: tạo **41 bảng `pur_*`**, PK/FK/Unique/Check/Index, trigger bất biến, RLS `ENABLE`+`FORCE`, `GRANT` cho `openerp_app`.
  2. `V12.17.0__purchasing_module_seed.sql`: backfill `tenant_modules` (`module_key='purchasing'`, `status='ACTIVE'`, `source='DEFAULT'`) cho mọi tenant trừ system tenant `00000000-0000-0000-0000-000000000001` (`ON CONFLICT DO NOTHING`).
- **Sao lưu & Rollback:** trước khi áp dụng trên môi trường thật chạy `pg_dump -Fc` toàn schema `public`; nếu cần tắt module không xóa bảng mà chuyển `tenant_modules.status = 'INACTIVE'`. Không chạy DDL runtime trong mã ứng dụng.

---

## 2. Sơ Đồ Quan Hệ Thực Thể (`ERD`)

```mermaid
erDiagram
    pur_suppliers ||--o{ pur_supplier_bank_accounts : "has_banks"
    pur_suppliers ||--o{ pur_supplier_change_requests : "maker_checker"
    pur_suppliers ||--o{ pur_supplier_contacts : "has_contacts"
    pur_suppliers ||--o{ pur_avl_items : "approved_for"
    pur_avl_items ||--o{ pur_vendor_pricelists : "has_pricelists"
    pur_vendor_pricelists ||--o{ pur_vendor_pricelist_tiers : "has_tiers"
    pur_suppliers ||--o{ pur_supplier_scorecards : "scored_in"
    pur_department_budgets ||--o{ pur_budget_ledger : "tracks"
    pur_requisitions ||--o{ pur_requisition_lines : "contains"
    pur_rfqs ||--o{ pur_rfq_lines : "requests"
    pur_rfqs ||--o{ pur_rfq_suppliers : "invites"
    pur_rfqs ||--o{ pur_supplier_quotations : "receives"
    pur_supplier_quotations ||--o{ pur_quotation_lines : "quotes"
    pur_blanket_orders ||--o{ pur_blanket_lines : "caps"
    pur_blanket_orders ||--o{ pur_purchase_orders : "releases"
    pur_purchase_orders ||--o{ pur_po_lines : "orders"
    pur_purchase_orders ||--o{ pur_po_revisions : "revises"
    pur_purchase_orders ||--o{ pur_service_entry_sheets : "accepts"
    pur_service_entry_sheets ||--o{ pur_ses_lines : "details"
    pur_landed_cost_vouchers ||--o{ pur_landed_cost_allocations : "allocates"
    pur_purchase_orders ||--o{ pur_vendor_bills : "bills"
    pur_vendor_bills ||--o{ pur_vendor_bill_lines : "matches"
    pur_vendor_payments ||--o{ pur_payment_allocations : "applies"
    pur_vendor_bills ||--o{ pur_payment_allocations : "settled_by"
    pur_suppliers ||--o{ pur_ap_ledger : "posts"
    pur_purchase_orders ||--o{ pur_purchase_returns : "returns"
    pur_purchase_returns ||--o{ pur_purchase_return_lines : "items"
    pur_purchase_returns ||--o| pur_debit_notes : "generates"
```

---

## 3. Đặc Tả Chi Tiết 41 Bảng `pur_*`

### 3.1. Nhóm Nhà Cung Cấp 360, KYC, `AVL`, Bảng Giá & Scorecard (9 bảng)

| Bảng | Khóa chính & Cột chính | Ràng buộc Unique / Check / Index trọng tâm |
| :--- | :--- | :--- |
| `pur_suppliers` | `id`, `tenant_id`, `supplier_code VARCHAR(40)`, `name VARCHAR(255)`, `tax_code VARCHAR(32)`, `tax_code_normalized VARCHAR(32)`, `group_code`, `currency_code`, `payment_term_code`, `address`, `lifecycle_status` (`PROBATION\|ACTIVE\|WATCH\|BLACKLISTED`), `payment_hold_pending_bank BOOLEAN`, `latest_score NUMERIC(5,2)`, `score_grade VARCHAR(2)` (`A\|B\|C\|D`), `is_demo_data BOOLEAN DEFAULT FALSE`, `form_id UUID`, `form_version INTEGER`, `custom_fields_data JSONB`, audit cols | `UNIQUE (tenant_id, supplier_code)`; `UNIQUE (tenant_id, tax_code_normalized) WHERE tax_code_normalized IS NOT NULL`; index `(tenant_id, lifecycle_status, name)` |
| `pur_supplier_kyc_documents` | `id`, `tenant_id`, `supplier_id FK`, `doc_type_code` (`PUR_KYC_DOC_TYPE`), `doc_number`, `issued_date DATE`, `expiry_date DATE`, `attachment_file_id UUID`, `alert_status` (`VALID\|EXPIRING_SOON\|EXPIRED`), `expiry_notified_at TIMESTAMPTZ`, `is_demo_data BOOLEAN DEFAULT FALSE` | `CHECK (expiry_date IS NULL OR issued_date IS NULL OR expiry_date >= issued_date)`; index `(tenant_id, supplier_id, expiry_date)` |
| `pur_supplier_bank_accounts` | `id`, `tenant_id`, `supplier_id FK`, `bank_name`, `branch_name`, `account_number`, `account_holder`, `is_default BOOLEAN`, `status` (`ACTIVE\|INACTIVE`), `approved_by UUID`, `approved_at TIMESTAMPTZ` | Index `(tenant_id, supplier_id, status)`; tối đa 1 tài khoản `is_default = true` đang `ACTIVE` |
| `pur_supplier_change_requests` | `id`, `tenant_id`, `supplier_id FK`, `change_type` (`BANK_ACCOUNT\|TAX_CODE\|UNBLACKLIST`), `before_snapshot JSONB`, `proposed_snapshot JSONB`, `reason VARCHAR(500)`, `attachment_file_ids JSONB`, `status` (`PENDING_APPROVAL\|APPROVED\|REJECTED`), `maker_user_id UUID`, `checker_user_id UUID`, `decision_comment`, `decided_at TIMESTAMPTZ` | `CHECK (checker_user_id IS NULL OR checker_user_id <> maker_user_id)`; partial unique 1 request `PENDING_APPROVAL` mỗi `(tenant_id, supplier_id, change_type)` |
| `pur_supplier_contacts` | `id`, `tenant_id`, `supplier_id FK`, `full_name`, `job_title`, `email`, `phone`, `is_primary BOOLEAN`, `is_active BOOLEAN` | Partial unique `is_primary = true AND is_active = true` theo `(tenant_id, supplier_id)` |
| `pur_avl_items` | `id`, `tenant_id`, `supplier_id FK`, `sku_id UUID`, `sku_code`, `sku_name_snapshot`, `vendor_sku_code`, `purchase_uom_code`, `uom_factor NUMERIC(18,6)`, `moq NUMERIC(18,6)`, `lead_time_days INTEGER`, `is_preferred BOOLEAN`, `approval_status` (`PENDING\|APPROVED\|SUSPENDED`), `approved_by UUID` | `UNIQUE (tenant_id, supplier_id, sku_id)`; `CHECK (moq > 0 AND lead_time_days >= 0)` |
| `pur_vendor_pricelists` | `id`, `tenant_id`, `avl_item_id FK`, `currency_code`, `tax_rate NUMERIC(5,2)`, `valid_from DATE`, `valid_to DATE`, `version_no INTEGER`, `status` (`ACTIVE\|INACTIVE`) | `CHECK (valid_to IS NULL OR valid_to >= valid_from)`; index `(tenant_id, avl_item_id, status, valid_from)` |
| `pur_vendor_pricelist_tiers` | `id`, `tenant_id`, `pricelist_id FK`, `min_qty NUMERIC(18,6)`, `max_qty NUMERIC(18,6)`, `unit_price NUMERIC(19,4)`, `discount_pct NUMERIC(5,2)` | `CHECK (min_qty >= 0 AND (max_qty IS NULL OR max_qty >= min_qty) AND unit_price > 0)`; chống chồng lấn trong service transaction |
| `pur_supplier_scorecards` | `id`, `tenant_id`, `supplier_id FK`, `period_key VARCHAR(16)`, `otd_pct NUMERIC(5,2)`, `quality_pct NUMERIC(5,2)`, `match_compliance_pct NUMERIC(5,2)`, `overall_score NUMERIC(5,2)`, `sample_count INTEGER`, `calculated_at TIMESTAMPTZ` | `UNIQUE (tenant_id, supplier_id, period_key)`; cấm endpoint sửa tay cột điểm |

### 3.2. Nhóm Ngân Sách Phòng Ban (2 bảng)

| Bảng | Khóa chính & Cột chính | Ràng buộc Unique / Check / Index trọng tâm |
| :--- | :--- | :--- |
| `pur_department_budgets` | `id`, `tenant_id`, `branch_id UUID`, `department_id UUID`, `cost_center_code`, `expense_category_code`, `period_type` (`MONTH\|QUARTER\|YEAR`), `period_key VARCHAR(16)`, `budget_limit NUMERIC(19,2)`, `committed_amount NUMERIC(19,2)`, `actual_spent NUMERIC(19,2)`, `over_budget_policy` (`WARN_ESCALATE\|STRICT_BLOCK`), `status` (`ACTIVE\|CLOSED`) | `UNIQUE (tenant_id, department_id, expense_category_code, period_key)`; `CHECK (budget_limit >= 0 AND committed_amount >= 0 AND actual_spent >= 0)`; khóa `SELECT FOR UPDATE` khi duyệt `PR/PO` |
| `pur_budget_ledger` | `id`, `tenant_id`, `budget_id FK`, `entry_type` (`INIT\|ADJUST\|COMMIT\|RELEASE\|ACTUAL\|REVERSAL`), `amount_delta NUMERIC(19,2)`, `balance_after NUMERIC(19,2)`, `ref_doc_type`, `ref_doc_id UUID`, `ref_doc_code`, `reason`, `created_by UUID`, `created_at TIMESTAMPTZ` | **Append-only** (trigger `fn_pur_prevent_mutation`); index `(tenant_id, budget_id, created_at DESC)` |

### 3.3. Nhóm `PR`, `RFQ` & Báo Giá NCC (7 bảng)

| Bảng | Khóa chính & Cột chính | Ràng buộc Unique / Check / Index trọng tâm |
| :--- | :--- | :--- |
| `pur_requisitions` | `id`, `tenant_id`, `pr_code VARCHAR(40)`, `source_type` (`DEPARTMENT_PR\|MIN_REPLENISHMENT\|BACK_TO_BACK`), `ref_type`, `ref_id UUID`, `ref_code`, `branch_id UUID`, `department_id UUID`, `requester_user_id UUID`, `required_date DATE`, `total_estimated NUMERIC(19,2)`, `budget_status` (`OK\|EXCEEDED_WARN\|BLOCKED`), `status`, `workflow_instance_id UUID`, `form_id`, `form_version`, `custom_fields_data JSONB` | `UNIQUE (tenant_id, pr_code)`; index `(tenant_id, status, department_id, required_date)` |
| `pur_requisition_lines` | `id`, `tenant_id`, `pr_id FK`, `line_no INTEGER`, `item_type` (`STOCKABLE\|SERVICE_OR_EXPENSE`), `sku_id UUID`, `item_name`, `uom_code`, `base_uom_code`, `uom_factor`, `qty NUMERIC(18,6)`, `base_qty NUMERIC(18,6)`, `ordered_qty NUMERIC(18,6)`, `estimated_unit_price NUMERIC(19,4)`, `cost_center_code`, `expense_category_code`, `suggested_supplier_id UUID` | `CHECK (qty > 0 AND ordered_qty >= 0)` |
| `pur_rfqs` | `id`, `tenant_id`, `rfq_code VARCHAR(40)`, `title`, `quote_round INTEGER DEFAULT 1`, `quote_deadline DATE`, `delivery_terms`, `status`, `award_justification VARCHAR(1000)`, `requires_award_approval BOOLEAN`, `workflow_instance_id UUID`, `is_demo_data BOOLEAN DEFAULT FALSE`, `form_id`, `form_version`, `custom_fields_data JSONB` | `UNIQUE (tenant_id, rfq_code)` |
| `pur_rfq_lines` | `id`, `tenant_id`, `rfq_id FK`, `line_no`, `item_type`, `sku_id UUID`, `item_name`, `base_uom_code`, `qty NUMERIC(18,6)`, `source_pr_line_ids JSONB`, `awarded_supplier_id UUID`, `awarded_quotation_line_id UUID` | Index `(tenant_id, rfq_id)` |
| `pur_rfq_suppliers` | `id`, `tenant_id`, `rfq_id FK`, `supplier_id FK`, `invite_email`, `invite_status` (`PENDING\|SENT\|FAILED\|QUOTED\|DECLINED`), `email_log_id UUID`, `sent_at TIMESTAMPTZ` | `UNIQUE (tenant_id, rfq_id, supplier_id)` |
| `pur_supplier_quotations` | `id`, `tenant_id`, `rfq_id FK`, `supplier_id FK`, `quote_no`, `currency_code`, `lead_time_days INTEGER`, `payment_term_code`, `shipping_fee NUMERIC(19,2)`, `valid_until DATE`, `total_landed_amount NUMERIC(19,2)`, `status` (`RECEIVED\|SELECTED\|PARTIALLY_SELECTED\|NOT_SELECTED`) | `UNIQUE (tenant_id, rfq_id, supplier_id)` |
| `pur_quotation_lines` | `id`, `tenant_id`, `quotation_id FK`, `rfq_line_id FK`, `quoted_uom_code`, `uom_factor NUMERIC(18,6)`, `quoted_unit_price NUMERIC(19,4)`, `base_unit_price NUMERIC(19,4)`, `discount_pct NUMERIC(5,2)`, `tax_rate NUMERIC(5,2)`, `effective_landed_unit_price NUMERIC(19,4)`, `is_awarded BOOLEAN` | `CHECK (quoted_unit_price >= 0)` |

### 3.4. Nhóm Hợp Đồng Khung (`Blanket`) & Đơn Đặt Hàng (`PO`) (7 bảng)

| Bảng | Khóa chính & Cột chính | Ràng buộc Unique / Check / Index trọng tâm |
| :--- | :--- | :--- |
| `pur_blanket_orders` | `id`, `tenant_id`, `blanket_code VARCHAR(40)`, `supplier_id FK`, `cap_type` (`AMOUNT\|QUANTITY`), `max_amount NUMERIC(19,2)`, `used_amount NUMERIC(19,2)`, `valid_from DATE`, `valid_to DATE`, `status` (`DRAFT\|PENDING_APPROVAL\|ACTIVE\|EXHAUSTED\|EXPIRED\|CLOSED`), `threshold_85_notified BOOLEAN`, `workflow_instance_id UUID`, `form_id`, `form_version`, `custom_fields_data JSONB` | `UNIQUE (tenant_id, blanket_code)`; `CHECK (valid_to >= valid_from AND used_amount >= 0)`; khóa `SELECT FOR UPDATE` khi tạo `Release PO` |
| `pur_blanket_lines` | `id`, `tenant_id`, `blanket_id FK`, `line_no`, `item_type`, `sku_id UUID`, `item_name`, `uom_code`, `agreed_unit_price NUMERIC(19,4)`, `max_qty NUMERIC(18,6)`, `used_qty NUMERIC(18,6)` | `CHECK (used_qty >= 0 AND (max_qty IS NULL OR max_qty > 0))` |
| `pur_purchase_orders` | `id`, `tenant_id`, `po_code VARCHAR(40)`, `po_type` (`STANDARD\|RELEASE`), `blanket_order_id FK NULL`, `source_rfq_id FK NULL`, `supplier_id FK`, `branch_id UUID`, `department_id UUID`, `warehouse_id UUID NULL`, `buyer_user_id UUID`, `currency_code`, `payment_term_code`, `prepayment_pct NUMERIC(5,2) DEFAULT 0`, `expected_date DATE`, `subtotal NUMERIC(19,2)`, `tax_total NUMERIC(19,2)`, `grand_total NUMERIC(19,2)`, `current_revision INTEGER DEFAULT 1`, `status`, `incoming_sync_id UUID NULL`, `last_sent_at TIMESTAMPTZ`, `is_demo_data BOOLEAN DEFAULT FALSE`, `form_id`, `form_version`, `custom_fields_data JSONB` | `UNIQUE (tenant_id, po_code)`; index `(tenant_id, status, supplier_id, expected_date)` |
| `pur_po_delivery_schedules` | `id`, `tenant_id`, `po_id FK`, `po_line_id FK`, `batch_no INTEGER`, `expected_date DATE`, `scheduled_qty NUMERIC(18,6)`, `received_qty NUMERIC(18,6) DEFAULT 0`, `note` | `CHECK (scheduled_qty > 0 AND received_qty >= 0)`; `UNIQUE (tenant_id, po_line_id, batch_no)` |
| `pur_po_pr_allocations` | `id`, `tenant_id`, `po_line_id FK`, `pr_id FK`, `pr_line_id FK`, `department_id UUID`, `budget_id UUID NULL`, `allocated_qty NUMERIC(18,6)`, `allocated_ratio_pct NUMERIC(5,2)`, `allocated_amount NUMERIC(19,2)` | Hỗ trợ phân bổ ngân sách đa phòng ban khi gộp `PR` (`BR-P22`, `EC-11`); index `(tenant_id, po_line_id, department_id)` |
| `pur_po_lines` | `id`, `tenant_id`, `po_id FK`, `line_no`, `item_type` (`STOCKABLE\|SERVICE_OR_EXPENSE`), `sku_id UUID`, `item_name`, `uom_code`, `base_uom_code`, `uom_factor`, `ordered_qty NUMERIC(18,6)`, `received_qty NUMERIC(18,6)`, `accepted_qty NUMERIC(18,6)`, `qc_failed_qty NUMERIC(18,6)`, `billed_qty NUMERIC(18,6)`, `returned_qty NUMERIC(18,6)`, `unit_price NUMERIC(19,4)`, `discount_pct NUMERIC(5,2)`, `tax_rate NUMERIC(5,2)`, `line_total NUMERIC(19,2)`, `source_pr_line_ids JSONB` | `CHECK (ordered_qty > 0 AND received_qty >= 0 AND accepted_qty >= 0 AND billed_qty >= 0)` |
| `pur_po_revisions` | `id`, `tenant_id`, `po_id FK`, `revision_no INTEGER`, `change_reason VARCHAR(500)`, `before_snapshot JSONB`, `after_snapshot JSONB`, `delta_amount NUMERIC(19,2)`, `requires_reapproval BOOLEAN`, `changed_by UUID`, `created_at TIMESTAMPTZ` | **Append-only**; `UNIQUE (tenant_id, po_id, revision_no)` |

### 3.5. Nhóm Nghiệm Thu Dịch Vụ (`SES`) & Phân Bổ Chi Phí Mua Hàng (`Landed Cost`) (4 bảng)

| Bảng | Khóa chính & Cột chính | Ràng buộc Unique / Check / Index trọng tâm |
| :--- | :--- | :--- |
| `pur_service_entry_sheets` | `id`, `tenant_id`, `ses_code VARCHAR(40)`, `po_id FK`, `acceptance_date DATE`, `acceptor_user_id UUID`, `total_accepted_amount NUMERIC(19,2)`, `status` (`DRAFT\|PENDING_APPROVAL\|APPROVED\|REJECTED`), `workflow_instance_id UUID`, `form_id`, `form_version`, `custom_fields_data JSONB` (gồm `GRID`, ảnh, chữ ký) | `UNIQUE (tenant_id, ses_code)`; service kiểm `acceptor_user_id != po.buyer_user_id` |
| `pur_ses_lines` | `id`, `tenant_id`, `ses_id FK`, `po_line_id FK`, `accepted_qty NUMERIC(18,6)`, `completion_pct NUMERIC(5,2)`, `unit_price NUMERIC(19,4)`, `line_amount NUMERIC(19,2)` | `CHECK (accepted_qty > 0)` |
| `pur_landed_cost_vouchers` | `id`, `tenant_id`, `lcv_code VARCHAR(40)`, `allocation_method` (`BY_VALUE\|BY_QUANTITY\|BY_WEIGHT_VOLUME`), `total_charge_amount NUMERIC(19,2)`, `charges_json JSONB`, `status` (`DRAFT\|POSTED\|REVERSED`), `posted_at TIMESTAMPTZ`, `posted_by UUID` | `UNIQUE (tenant_id, lcv_code)`; `CHECK (total_charge_amount > 0)` |
| `pur_landed_cost_allocations` | `id`, `tenant_id`, `lcv_id FK`, `gr_voucher_id UUID`, `gr_voucher_code`, `sku_id UUID`, `base_value NUMERIC(19,2)`, `allocated_amount NUMERIC(19,2)`, `stock_portion NUMERIC(19,2)`, `cogs_portion NUMERIC(19,2)` | Index `(tenant_id, lcv_id, gr_voucher_id)` |

### 3.6. Nhóm Hóa Đơn NCC, Thanh Toán, `AP Ledger`, Trả Hàng & `Debit Note` (8 bảng)

| Bảng | Khóa chính & Cột chính | Ràng buộc Unique / Check / Index trọng tâm |
| :--- | :--- | :--- |
| `pur_vendor_bills` | `id`, `tenant_id`, `bill_code VARCHAR(40)`, `supplier_id FK`, `po_id FK NULL`, `invoice_series VARCHAR(32)`, `invoice_number VARCHAR(64)`, `invoice_date DATE`, `due_date DATE`, `subtotal NUMERIC(19,2)`, `tax_total NUMERIC(19,2)`, `grand_total NUMERIC(19,2)`, `paid_amount NUMERIC(19,2)`, `match_status` (`PENDING\|MATCHED\|BLOCKED_MISMATCH\|OVERRIDE_APPROVED`), `status`, `override_reason VARCHAR(500)`, `override_by_user_id UUID`, `form_id`, `form_version`, `custom_fields_data JSONB` | **Chống trùng hóa đơn:** `UNIQUE (tenant_id, supplier_id, invoice_series, invoice_number) WHERE status <> 'CANCELLED'` |
| `pur_vendor_bill_lines` | `id`, `tenant_id`, `bill_id FK`, `po_line_id FK NULL`, `sku_id UUID`, `item_name`, `billed_uom_code`, `uom_factor`, `billed_qty NUMERIC(18,6)`, `base_billed_qty NUMERIC(18,6)`, `billed_unit_price NUMERIC(19,4)`, `base_unit_price NUMERIC(19,4)`, `po_unit_price_snapshot NUMERIC(19,4)`, `accepted_qty_snapshot NUMERIC(18,6)`, `qty_variance NUMERIC(18,6)`, `price_variance_pct NUMERIC(7,4)`, `line_match_result` (`MATCHED\|QTY_EXCEEDED\|PRICE_EXCEEDED\|BOTH_EXCEEDED`) | Index `(tenant_id, bill_id)` |
| `pur_vendor_payments` | `id`, `tenant_id`, `payment_code VARCHAR(40)`, `supplier_id FK`, `payment_type` (`BILL_PAYMENT\|PREPAYMENT\|REVERSAL`), `bank_account_id FK NULL`, `payment_date DATE`, `method_code`, `amount NUMERIC(19,2)`, `unallocated_amount NUMERIC(19,2)`, `reversed_payment_id UUID NULL`, `reversal_reason VARCHAR(500)`, `status` (`POSTED\|REVERSED`), `is_demo_data BOOLEAN DEFAULT FALSE`, `note` | `UNIQUE (tenant_id, payment_code)`; `CHECK (amount > 0 AND unallocated_amount >= 0)` |
| `pur_payment_allocations` | `id`, `tenant_id`, `payment_id FK`, `bill_id FK NULL`, `po_id FK NULL`, `debit_note_id FK NULL`, `allocated_amount NUMERIC(19,2)`, `created_at TIMESTAMPTZ` | `CHECK (allocated_amount > 0)` |
| `pur_ap_ledger` | `id`, `tenant_id`, `supplier_id FK`, `entry_type` (`BILL_CREDIT\|PAYMENT_DEBIT\|PREPAYMENT_DEBIT\|DEBIT_NOTE_DEBIT\|OFFSET\|REVERSAL`), `credit_amount NUMERIC(19,2)`, `debit_amount NUMERIC(19,2)`, `running_balance NUMERIC(19,2)`, `ref_doc_type`, `ref_doc_id UUID`, `ref_doc_code`, `due_date DATE`, `created_by UUID`, `created_at TIMESTAMPTZ` | **Append-only** (trigger `fn_pur_prevent_mutation`); index `(tenant_id, supplier_id, created_at DESC)` |
| `pur_purchase_returns` | `id`, `tenant_id`, `return_code VARCHAR(40)`, `po_id FK`, `gr_voucher_id UUID`, `supplier_id FK`, `return_source_type` (`QC_QUARANTINE\|POST_RECEIPT`), `return_reason`, `status` (`DRAFT\|PENDING_APPROVAL\|WAITING_WAREHOUSE\|RETURNED\|REJECTED\|CANCELLED`), `inventory_voucher_id UUID NULL`, `debit_note_id UUID NULL`, `is_demo_data BOOLEAN DEFAULT FALSE`, `form_id`, `form_version`, `custom_fields_data JSONB` | `UNIQUE (tenant_id, return_code)` |
| `pur_purchase_return_lines` | `id`, `tenant_id`, `return_id FK`, `po_line_id FK`, `sku_id UUID`, `return_qty NUMERIC(18,6)`, `unit_price_snapshot NUMERIC(19,4)`, `line_amount NUMERIC(19,2)`, `condition_code` | `CHECK (return_qty > 0)` |
| `pur_debit_notes` | `id`, `tenant_id`, `debit_note_code VARCHAR(40)`, `supplier_id FK`, `purchase_return_id FK NULL`, `bill_id FK NULL`, `amount NUMERIC(19,2)`, `applied_amount NUMERIC(19,2)`, `status` (`POSTED\|PARTIALLY_APPLIED\|APPLIED`), `reason`, `posted_at TIMESTAMPTZ` | `UNIQUE (tenant_id, debit_note_code)`; `CHECK (amount > 0 AND applied_amount >= 0)` |

### 3.7. Nhóm Chính Sách Tenant & Kiểm Toán 4 Tầng (4 bảng)

| Bảng | Khóa chính & Cột chính | Ràng buộc Unique / Check / Index trọng tâm |
| :--- | :--- | :--- |
| `pur_tenant_policies` | `id`, `tenant_id`, `strict_avl_required BOOLEAN DEFAULT FALSE`, `rfq_required_threshold NUMERIC(19,2) DEFAULT 20000000`, `min_rfq_suppliers INTEGER DEFAULT 2`, `default_over_budget_policy`, `match_qty_tolerance_pct NUMERIC(5,2) DEFAULT 0`, `match_price_tolerance_pct NUMERIC(5,2) DEFAULT 2`, `match_price_tolerance_amt NUMERIC(19,2) DEFAULT 500000`, `po_change_reapprove_pct NUMERIC(5,2) DEFAULT 5`, `score_weight_otd NUMERIC(5,2) DEFAULT 40`, `score_weight_quality NUMERIC(5,2) DEFAULT 40`, `score_weight_match NUMERIC(5,2) DEFAULT 20`, `sod_enforced BOOLEAN DEFAULT TRUE`, `sod_relaxed_small_team BOOLEAN DEFAULT FALSE`, `updated_by`, `updated_at` | `UNIQUE (tenant_id)`; `CHECK (score_weight_otd + score_weight_quality + score_weight_match = 100)` |
| `pur_approval_logs` | `id`, `tenant_id`, `entity_type`, `entity_id UUID`, `step_no INTEGER`, `actor_user_id UUID`, `actor_role`, `decision` (`SUBMIT\|APPROVE\|REJECT\|REQUEST_CHANGES\|DELEGATE\|TIMEOUT_ESCALATE`), `comment`, `device_channel`, `decided_at TIMESTAMPTZ` | **Append-only** (trigger `fn_pur_prevent_mutation`); index `(tenant_id, entity_type, entity_id, decided_at)` |
| `pur_field_audit_diffs` | `id`, `tenant_id`, `entity_type`, `entity_id UUID`, `field_name`, `old_value_json JSONB`, `new_value_json JSONB`, `reason`, `changed_by UUID`, `changed_at TIMESTAMPTZ` | **Append-only** (trigger `fn_pur_prevent_mutation`); index `(tenant_id, entity_type, entity_id, changed_at DESC)` |
| `pur_document_lineage` | `id`, `tenant_id`, `from_doc_type`, `from_doc_id UUID`, `from_doc_code`, `to_doc_type`, `to_doc_id UUID`, `to_doc_code`, `relation_type`, `created_at TIMESTAMPTZ` | **Append-only** (trigger `fn_pur_prevent_mutation`); `UNIQUE (tenant_id, from_doc_type, from_doc_id, to_doc_type, to_doc_id, relation_type)` |

---

## 4. Lịch Sử Phiên Bản

| Phiên bản | Ngày | Thay đổi | Người thực hiện / Trạng thái |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-28 | Thiết kế 38 bảng `pur_*` schema `public` + RLS fail-closed + Flyway `V12.16.0`/`V12.17.0` | `sdlc-architect` (PM tuần tự) / Draft — Self-reviewed |
| 0.2 | 2026-12-28 | Mở rộng lên **41 bảng `pur_*`**: thêm `pur_supplier_kyc_documents`, `pur_po_delivery_schedules`, `pur_po_pr_allocations`; thêm `is_demo_data`, `score_grade`, `quote_round`, `prepayment_pct`, `reversed_payment_id`, `return_source_type`, `sod_relaxed_small_team` đồng bộ `ANL-S15-001` v1.1 | `sdlc-architect` (PM tuần tự) / Draft — Self-reviewed |
