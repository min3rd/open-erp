# [DES-DB-S17-001] Thiết Kế CSDL Module `accounting` (Schema `public`, 50 Bảng `acc_*`, RLS Fail-Closed)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `DES-DB-S17-001` / Thiết kế CSDL & Migration / Sprint 17 (`sprint_17_plugin_accounting`) |
| Trạng thái / phiên bản / cập nhật | Draft / Self-reviewed — Pending Owner Review / `0.1` / `2026-12-28` |
| Owner / reviewer | `sdlc-architect` (PM thực hiện tuần tự) / Self-reviewed; Pending Owner & Independent Review |
| Đầu vào | [DES-ARCH-S17-001](../architecture/01_DES-ARCH-S17-001_accounting_module_architecture.md) (v0.1), [ANL-S17-001](../../02_analysis/01_ANL-S17-001_accounting_finance_workflows.md) (v1.0), [DES-DB-S15-001](../../../sprint_15_plugin_purchasing/06_designs/db/01_DES-DB-S15-001_purchasing_database_design.md) (v0.2) |
| Đọc trước / đọc tiếp | Đọc trước: [DES-ARCH-S17-001](../architecture/01_DES-ARCH-S17-001_accounting_module_architecture.md) / Đọc tiếp: [DES-API-S17-001](../api/01_DES-API-S17-001_accounting_api_design.md) -> [DES-UI-S17-001](../ui/01_DES-UI-S17-001_accounting_ui_ux.md) |

---

## 1. Quy Ước Lưu Trữ, Cô Lập Tenant & Thứ Tự Migration

- **Một schema `public`:** **50 bảng mới** dùng tiền tố **`acc_*`** (tuyệt đối không tạo schema động `tenant_<id8>_accounting`).
- **Tách biệt Seed 2 Lớp:** mọi bảng master & giao dịch chính đều có cột **`is_demo_data BOOLEAN NOT NULL DEFAULT FALSE`** kèm index lọc nhanh khi dọn dữ liệu mẫu (`FL16-S04`). Flyway `V12.19.0` CHỈ backfill `tenant_modules` (không chèn giao dịch giả).
- **Cô lập tenant fail-closed:** 100% bảng có `tenant_id UUID NOT NULL`, `ENABLE` + `FORCE ROW LEVEL SECURITY`, policy `tenant_id = public.op_current_tenant()`, `GRANT` tối thiểu cho role runtime `openerp_app` (`NOSUPERUSER`, `NOBYPASSRLS`).
- **Kiểu dữ liệu chuẩn:** PK `UUID DEFAULT gen_random_uuid()`, tiền **`NUMERIC(19,4)`**, tỷ giá **`NUMERIC(19,8)`**, tỷ lệ `NUMERIC(5,2)`, số lượng `NUMERIC(18,6)`, dữ liệu form động `JSONB`, enum `VARCHAR` + `CHECK` đồng bộ 1-1 Java/TS.
- **Bảo vệ bất biến cấp DB:** trigger `public.fn_acc_prevent_mutation()` chặn `UPDATE`/`DELETE` trên `acc_journal_lines`, `acc_approval_logs`, `acc_field_audit_diffs`, `acc_document_lineage` và chặn xóa/sửa cột tiền-tài khoản khi `acc_journal_entries.status = 'POSTED'` hoặc `acc_cash_vouchers.status = 'EXECUTED'`.
- **Thứ tự Flyway additive (`src/backend/src/main/resources/db/migration/`):**
  1. `V12.18.0__accounting_module_schema.sql`: tạo **50 bảng `acc_*`**, PK/FK/Unique/Check/Index, trigger bất biến, RLS `ENABLE`+`FORCE`, `GRANT` cho `openerp_app`.
  2. `V12.19.0__accounting_module_seed.sql`: backfill `tenant_modules` (`module_key='accounting'`, `status='ACTIVE'`, `source='DEFAULT'`) cho các tenant (trừ system tenant `00000000-0000-0000-0000-000000000001`), `ON CONFLICT DO NOTHING`.

---

## 2. Sơ Đồ Quan Hệ Thực Thể (`ERD`)

```mermaid
erDiagram
    acc_accounts ||--o{ acc_journal_lines : "account_code"
    acc_fiscal_periods ||--o{ acc_journal_entries : "period_id"
    acc_journal_entries ||--o{ acc_journal_lines : "lines"
    acc_cash_accounts ||--o{ acc_cash_vouchers : "cash_account"
    acc_payment_requests ||--o{ acc_payment_request_lines : "lines"
    acc_payment_requests ||--o{ acc_cash_vouchers : "converts"
    acc_employee_advances ||--o{ acc_expense_claims : "settles"
    acc_expense_claims ||--o{ acc_expense_claim_lines : "items"
    acc_bank_statement_imports ||--o{ acc_bank_statement_lines : "rows"
    acc_open_items ||--o{ acc_ar_ap_allocations : "settled_by"
    acc_cash_vouchers ||--o{ acc_ar_ap_allocations : "allocates"
    acc_ar_ap_offsets ||--o{ acc_ar_ap_offset_lines : "pairs"
    acc_payment_runs ||--o{ acc_payment_run_lines : "batches"
    acc_fixed_assets ||--o{ acc_asset_events : "history"
    acc_fs_dossiers ||--o{ acc_fs_note_entries : "notes"
    acc_fs_dossiers ||--o{ acc_audit_adjustments : "aje_rje"
```

---

## 3. Đặc Tả Chi Tiết 50 Bảng `acc_*` (10 Nhóm)

### 3.1. Nhóm 1 — Cấu hình, `COA`, Quỹ/NH, Kỳ & Số dư Đầu kỳ (6 bảng)
| Bảng | Khóa & Cột chính | Ràng buộc Unique / Check / Index |
| :--- | :--- | :--- |
| `acc_tenant_policies` | `id`, `tenant_id`, `accounting_mode` (`CASHBOOK_ONLY\|VAS_TT133\|VAS_TT200`), `base_currency`, `cash_liquidity_policy`, `bank_liquidity_policy`, `max_advance_per_employee`, `advance_overdue_days_alert`, `block_new_advance_if_overdue`, `four_eyes_cash_threshold`, `rounding_diff_tolerance`, `cit_rate_default`, `is_public_listed_company`, `sod_relaxed_small_team`, `sod_relaxed_reason` | `UNIQUE (tenant_id)` |
| `acc_accounts` | `id`, `tenant_id`, `account_code VARCHAR(20)`, `name`, `parent_code`, `normal_side` (`DEBIT\|CREDIT\|BOTH`), `track_partner`, `track_currency`, `track_project`, `is_active`, `is_demo_data` | `UNIQUE (tenant_id, account_code)`; index `(tenant_id, parent_code)` |
| `acc_cash_accounts` | `id`, `tenant_id`, `code`, `name`, `account_type` (`CASH\|BANK`), `branch_id`, `currency_code`, `gl_account_code`, `custodian_employee_id`, `bank_name`, `bank_bin`, `bank_account_no`, `opening_balance NUMERIC(19,4)`, `physical_balance NUMERIC(19,4)`, `committed_outflow NUMERIC(19,4)`, `pending_inflow NUMERIC(19,4)`, `is_ipo_proceed_account`, `is_active`, `is_demo_data` | `UNIQUE (tenant_id, code)`; khóa `SELECT FOR UPDATE` |
| `acc_fiscal_periods` | `id`, `tenant_id`, `fiscal_year`, `period_no`, `period_key VARCHAR(16)`, `start_date`, `end_date`, `status` (`OPEN\|SOFT_LOCKED\|HARD_LOCKED`), `temp_unlock_until TIMESTAMPTZ`, `locked_by`, `locked_at` | `UNIQUE (tenant_id, period_key)` |
| `acc_cashflow_categories` | `id`, `tenant_id`, `code`, `name`, `direction` (`IN\|OUT`), `b03_code`, `default_gl_account`, `is_active` | `UNIQUE (tenant_id, code)` |
| `acc_opening_balance_batches` | `id`, `tenant_id`, `batch_code`, `as_of_date`, `total_debit`, `total_credit`, `status` (`DRAFT\|POSTED`), `journal_entry_id`, `posted_by`, `posted_at`, `is_demo_data` | `CHECK (status <> 'POSTED' OR total_debit = total_credit)` |

### 3.2. Nhóm 2 — Đề nghị Thu/Chi, Phiếu Thu/Chi/UNC & Chuyển quỹ Nội bộ (4 bảng)
| Bảng | Khóa & Cột chính | Ràng buộc Unique / Check / Index |
| :--- | :--- | :--- |
| `acc_payment_requests` | `id`, `tenant_id`, `request_code`, `direction` (`RECEIPT\|PAYMENT`), `partner_type`, `partner_id`, `currency_code`, `fx_rate`, `total_amount`, `base_amount`, `is_related_party`, `rpt_resolution_no`, `rpt_resolution_file_id`, `status`, `requester_user_id`, `workflow_instance_id`, `form_id`, `form_version`, `custom_fields_data JSONB`, `is_demo_data` | `UNIQUE (tenant_id, request_code)`; index `(tenant_id, status, requester_user_id)` |
| `acc_payment_request_lines` | `id`, `tenant_id`, `request_id FK`, `line_no`, `cashflow_category_code`, `amount`, `branch_id`, `department_id`, `project_id`, `business_segment_id`, `allocation_pct`, `ipo_proceed_item_id`, `note` | `CHECK (amount > 0)` |
| `acc_cash_vouchers` | `id`, `tenant_id`, `voucher_code`, `voucher_type` (`RECEIPT_01TT\|PAYMENT_02TT\|BANK_ORDER_UNC\|ADVANCE_DISB\|REVERSAL`), `request_id FK NULL`, `cash_account_id FK`, `partner_type`, `partner_id`, `currency_code`, `fx_rate`, `amount`, `base_amount`, `voucher_date`, `actual_cash_date`, `status`, `preparer_user_id`, `cashier_user_id`, `reversed_voucher_id`, `journal_entry_id`, `reprint_count`, `signature_file_id`, `form_id`, `form_version`, `custom_fields_data JSONB`, `is_demo_data` | `UNIQUE (tenant_id, voucher_code)`; index `(tenant_id, cash_account_id, status, actual_cash_date)` |
| `acc_fund_transfers` | `id`, `tenant_id`, `transfer_code`, `source_account_id FK`, `target_account_id FK`, `amount`, `currency_code`, `fx_rate`, `transfer_date`, `status`, `journal_entry_id`, `is_demo_data` | `CHECK (source_account_id <> target_account_id AND amount > 0)` |

### 3.3. Nhóm 3 — Tạm ứng (`141`) & Hoàn ứng (`Expense Claim`) (3 bảng)
| Bảng | Khóa & Cột chính | Ràng buộc Unique / Check / Index |
| :--- | :--- | :--- |
| `acc_employee_advances` | `id`, `tenant_id`, `advance_code`, `employee_id`, `requester_user_id`, `project_id`, `department_id`, `requested_amount`, `disbursed_amount`, `settled_amount`, `due_date`, `reason`, `status`, `disburse_voucher_id`, `form_id`, `form_version`, `custom_fields_data JSONB`, `is_demo_data` | `UNIQUE (tenant_id, advance_code)`; index `(tenant_id, employee_id, status, due_date)` |
| `acc_expense_claims` | `id`, `tenant_id`, `claim_code`, `employee_id`, `advance_id FK NULL`, `total_claimed`, `total_approved`, `diff_amount`, `settlement_mode` (`NONE\|EXTRA_PAYMENT\|CASH_REFUND\|PAYROLL_DEDUCT`), `status`, `settlement_doc_id`, `form_id`, `form_version`, `custom_fields_data JSONB`, `is_demo_data` | `UNIQUE (tenant_id, claim_code)` |
| `acc_expense_claim_lines` | `id`, `tenant_id`, `claim_id FK`, `line_no`, `expense_group_code`, `amount_before_tax`, `vat_rate`, `vat_amount`, `invoice_no`, `invoice_file_id`, `department_id`, `project_id`, `description` | `CHECK (amount_before_tax >= 0)` |

### 3.4. Nhóm 4 — Sao kê Ngân hàng, Quy tắc Đối soát & Tỷ giá (4 bảng)
| Bảng | Khóa & Cột chính | Ràng buộc Unique / Check / Index |
| :--- | :--- | :--- |
| `acc_bank_statement_imports` | `id`, `tenant_id`, `bank_account_id FK`, `bank_template_code`, `file_name`, `total_rows`, `inserted_rows`, `duplicate_rows`, `imported_by`, `imported_at` | Index `(tenant_id, bank_account_id, imported_at DESC)` |
| `acc_bank_statement_lines` | `id`, `tenant_id`, `import_id FK NULL`, `bank_account_id FK`, `source_type` (`FILE\|VIETQR_WEBHOOK`), `tx_date`, `amount`, `description`, `bank_ref_no`, `tx_hash VARCHAR(64)`, `match_status` (`UNMATCHED\|MATCHED\|IGNORED`), `matched_refs JSONB`, `matched_by`, `matched_at` | `UNIQUE (tenant_id, bank_account_id, tx_hash)` |
| `acc_bank_recon_rules` | `id`, `tenant_id`, `rule_name`, `keyword_pattern`, `direction`, `target_gl_account`, `cashflow_category_code`, `priority`, `is_active` | Index `(tenant_id, is_active, priority)` |
| `acc_fx_revaluation_runs` | `id`, `tenant_id`, `period_key`, `rates_json JSONB`, `total_gain`, `total_loss`, `journal_entry_id`, `status` (`POSTED\|REVERSED`), `created_by`, `created_at` | Partial unique `status = 'POSTED'` theo `(tenant_id, period_key)` |

### 3.5. Nhóm 5 — Công nợ `AR/AP`, Gạch nợ, Bù trừ 2 chiều & `Payment Run` (6 bảng)
| Bảng | Khóa & Cột chính | Ràng buộc Unique / Check / Index |
| :--- | :--- | :--- |
| `acc_open_items` | `id`, `tenant_id`, `item_type` (`AR\|AP\|PREPAYMENT`), `source_module`, `source_doc_id`, `source_doc_code`, `partner_type`, `partner_id`, `partner_tax_code`, `is_related_party`, `is_intercompany`, `currency_code`, `fx_rate`, `original_amount`, `open_amount`, `issue_date`, `due_date`, `status` (`OPEN\|PARTIAL\|SETTLED`), `is_demo_data` | `CHECK (open_amount >= 0 AND open_amount <= original_amount)`; index `(tenant_id, item_type, status, due_date)` |
| `acc_ar_ap_allocations` | `id`, `tenant_id`, `open_item_id FK`, `voucher_id FK NULL`, `prepayment_item_id NULL`, `settled_amount`, `discount_amount`, `fx_diff_amount`, `allocated_by`, `allocated_at` | **Append-only**; index `(tenant_id, open_item_id)` |
| `acc_ar_ap_offsets` | `id`, `tenant_id`, `offset_code`, `partner_id`, `partner_tax_code`, `offset_date`, `total_offset_amount`, `fx_diff_amount`, `status`, `maker_user_id`, `checker_user_id`, `journal_entry_id`, `is_demo_data` | `UNIQUE (tenant_id, offset_code)` |
| `acc_ar_ap_offset_lines` | `id`, `tenant_id`, `offset_id FK`, `ar_item_id FK`, `ap_item_id FK`, `amount` | `CHECK (amount > 0)` |
| `acc_payment_runs` | `id`, `tenant_id`, `run_code`, `bank_account_id FK`, `scheduled_date`, `total_amount`, `bank_export_template`, `status`, `workflow_instance_id`, `created_by`, `is_demo_data` | `UNIQUE (tenant_id, run_code)` |
| `acc_payment_run_lines` | `id`, `tenant_id`, `run_id FK`, `open_item_id FK`, `supplier_id`, `pay_amount`, `bank_account_snapshot JSONB`, `voucher_id NULL` | `CHECK (pay_amount > 0)` |

### 3.6. Nhóm 6 — `Auto-Posting Matrix`, Sổ cái `GL`, Giá thành `154` & Inbox (5 bảng)
| Bảng | Khóa & Cột chính | Ràng buộc Unique / Check / Index |
| :--- | :--- | :--- |
| `acc_posting_rules` | `id`, `tenant_id`, `rule_code`, `accounting_mode`, `event_type`, `category_code`, `payment_method`, `debit_account`, `credit_account`, `tax_account`, `priority`, `is_active` | `UNIQUE (tenant_id, rule_code)` |
| `acc_journal_entries` | `id`, `tenant_id`, `entry_code`, `entry_type` (`AUTO\|MANUAL\|REVERSAL\|OPENING\|CLOSING\|DEPRECIATION\|FX\|COST_154`), `period_id FK`, `posting_date`, `currency_code`, `total_debit_base`, `total_credit_base`, `description`, `source_module`, `source_doc_id`, `source_doc_code`, `reversed_entry_id`, `status`, `maker_user_id`, `checker_user_id`, `posted_at`, `form_id`, `form_version`, `custom_fields_data JSONB`, `is_demo_data` | `UNIQUE (tenant_id, entry_code)`; `CHECK (status <> 'POSTED' OR total_debit_base = total_credit_base)` |
| `acc_journal_lines` | `id`, `tenant_id`, `entry_id FK`, `line_no`, `account_code`, `debit_foreign`, `credit_foreign`, `fx_rate`, `debit_base`, `credit_base`, `branch_id`, `department_id`, `project_id`, `partner_id`, `business_segment_id`, `geographic_region_id`, `cashflow_b03_code`, `is_related_party`, `is_intercompany`, `ipo_proceed_item_id`, `memo` | **Append-only**; index `(tenant_id, account_code, entry_id)` |
| `acc_cost_allocation_runs` | `id`, `tenant_id`, `period_key`, `allocation_basis` (`MATERIAL\|LABOR\|QUANTITY`), `total_627_allocated`, `summary_json JSONB`, `journal_entry_id`, `status` (`POSTED\|REVERSED`), `created_at` | Partial unique `status = 'POSTED'` theo `(tenant_id, period_key)` |
| `acc_inbox_events` | `event_id VARCHAR(120) PK`, `tenant_id`, `event_type`, `source_module`, `payload_json JSONB`, `status` (`PROCESSED\|FAILED_MAPPING`), `error_code`, `processed_at` | Idempotency tuyệt đối cho consumer outbox |

### 3.7. Nhóm 7 — TSCĐ, CCDC/`242` & Thuế GTGT (`VAT`) (5 bảng)
| Bảng | Khóa & Cột chính | Ràng buộc Unique / Check / Index |
| :--- | :--- | :--- |
| `acc_fixed_assets` | `id`, `tenant_id`, `asset_code`, `name`, `asset_type` (`FIXED_TANGIBLE\|FIXED_INTANGIBLE\|TOOL_242\|PREPAID_242`), `vendor_bill_id`, `original_cost`, `salvage_value`, `accumulated_depr`, `useful_life_months`, `start_date`, `department_id`, `cost_account_code`, `depr_account_code`, `status`, `form_id`, `form_version`, `custom_fields_data JSONB`, `is_demo_data` | `UNIQUE (tenant_id, asset_code)`; `CHECK (original_cost > 0 AND useful_life_months > 0)` |
| `acc_asset_events` | `id`, `tenant_id`, `asset_id FK`, `event_type` (`ACQUIRE\|TRANSFER\|UPGRADE\|DISPOSE`), `effective_date`, `before_snapshot JSONB`, `after_snapshot JSONB`, `journal_entry_id`, `reason`, `created_by`, `created_at` | Index `(tenant_id, asset_id, effective_date)` |
| `acc_depreciation_runs` | `id`, `tenant_id`, `period_key`, `asset_count`, `total_amount`, `journal_entry_id`, `status` (`POSTED\|REVERSED`), `created_by`, `created_at` | Partial unique `status = 'POSTED'` theo `(tenant_id, period_key)` |
| `acc_vat_invoices` | `id`, `tenant_id`, `direction` (`INPUT\|OUTPUT`), `partner_tax_code`, `invoice_series`, `invoice_number`, `invoice_date`, `tax_code`, `amount_before_tax`, `vat_amount`, `source_doc_id`, `ref_invoice_id NULL`, `adjustment_type`, `period_key`, `is_demo_data` | Partial `UNIQUE (tenant_id, partner_tax_code, invoice_series, invoice_number) WHERE direction = 'INPUT' AND adjustment_type IS NULL` |
| `acc_vat_deduction_runs` | `id`, `tenant_id`, `period_key`, `input_vat`, `output_vat`, `deducted_amount`, `carry_forward_input`, `payable_amount`, `journal_entry_id`, `status` | Partial unique `status = 'POSTED'` theo `(tenant_id, period_key)` |

### 3.8. Nhóm 8 — Đóng kỳ, Dự phòng, Thuế TNDN & Hồ sơ BCTC / Kiểm toán (6 bảng)
| Bảng | Khóa & Cột chính | Ràng buộc Unique / Check / Index |
| :--- | :--- | :--- |
| `acc_closing_runs` | `id`, `tenant_id`, `period_key`, `checklist_json JSONB`, `attachments_json JSONB`, `passed_count`, `closing_entry_id`, `status`, `updated_by`, `updated_at` | `UNIQUE (tenant_id, period_key)` |
| `acc_provision_runs` | `id`, `tenant_id`, `period_key`, `provision_type` (`AR_2293\|INV_2294\|INVEST_2291\|WARRANTY_352`), `calc_snapshot JSONB`, `adjustment_amount`, `journal_entry_id`, `status` | Index `(tenant_id, period_key, provision_type)` |
| `acc_cit_tax_runs` | `id`, `tenant_id`, `period_key`, `accounting_profit`, `perm_adj`, `temp_diff`, `cit_rate`, `current_cit`, `deferred_tax_asset_243`, `deferred_tax_liab_347`, `journal_entry_id`, `status` | Partial unique `status = 'POSTED'` theo `(tenant_id, period_key)` |
| `acc_fs_dossiers` | `id`, `tenant_id`, `dossier_code`, `period_type` (`MONTH\|QUARTER\|SEMI_ANNUAL\|ANNUAL`), `period_key`, `status` (`SELF_PREPARED\|PUBLISHED_PRE_AUDIT\|UNDER_AUDIT_REVIEW\|AUDITED_PUBLISHED`), `reclassify_short_long`, `b01_json JSONB`, `b02_json JSONB`, `b03_direct_json JSONB`, `b03_indirect_json JSONB`, `balance_diff NUMERIC(19,4)`, `cf_diff NUMERIC(19,4)`, `pre_audit_snapshot JSONB`, `approvals_json JSONB`, `is_demo_data` | `UNIQUE (tenant_id, dossier_code)` |
| `acc_fs_note_entries` | `id`, `tenant_id`, `dossier_id FK`, `note_code VARCHAR(32)`, `title`, `auto_table_json JSONB`, `narrative_text`, `updated_by`, `updated_at` | `UNIQUE (tenant_id, dossier_id, note_code)` |
| `acc_audit_adjustments` | `id`, `tenant_id`, `dossier_id FK`, `adj_code`, `adj_type` (`AJE\|RJE`), `lines_json JSONB`, `total_amount`, `reason`, `status`, `maker_user_id`, `checker_user_id`, `created_at` | `UNIQUE (tenant_id, dossier_id, adj_code)` |

### 3.9. Nhóm 9 — Vốn cổ phần, `EPS`, `RPT`, Hợp nhất `TT202`, `CBTT TT96`, Vốn IPO & `IFRS` (8 bảng)
| Bảng | Khóa & Cột chính | Ràng buộc Unique / Check / Index |
| :--- | :--- | :--- |
| `acc_equity_events` | `id`, `tenant_id`, `event_code`, `event_type` (`IPO_ISSUE\|ESOP\|TREASURY_419\|DIVIDEND_CASH\|DIVIDEND_STOCK`), `effective_date`, `share_delta`, `par_value`, `issue_price`, `issue_cost`, `resolution_no`, `resolution_file_id`, `journal_entry_id`, `status`, `is_demo_data` | `UNIQUE (tenant_id, event_code)` |
| `acc_eps_calculations` | `id`, `tenant_id`, `period_key`, `net_profit_parent`, `bonus_welfare_353`, `preferred_dividends`, `weighted_avg_shares`, `dilutive_shares`, `basic_eps`, `diluted_eps`, `calculated_at` | `UNIQUE (tenant_id, period_key)` |
| `acc_related_parties` | `id`, `tenant_id`, `partner_id`, `employee_id`, `relationship_type`, `board_approval_threshold`, `valid_from`, `valid_to`, `is_active`, `is_demo_data` | Index `(tenant_id, is_active, partner_id)` |
| `acc_group_entities` | `id`, `tenant_id`, `entity_code`, `name`, `entity_role` (`PARENT\|SUBSIDIARY\|ASSOCIATE`), `ownership_pct`, `voting_pct`, `nci_pct`, `partner_ic_id`, `is_active` | `CHECK (ownership_pct + nci_pct <= 100.00)` |
| `acc_consolidation_runs` | `id`, `tenant_id`, `period_key`, `elimination_entries_json JSONB`, `separate_summary_json JSONB`, `consolidated_summary_json JSONB`, `ic_diff`, `status`, `created_by`, `created_at` | Index `(tenant_id, period_key)` |
| `acc_disclosure_filings` | `id`, `tenant_id`, `filing_code`, `period_key`, `filing_type` (`QUARTER\|SEMI_ANNUAL\|ANNUAL\|PROFIT_EXPLANATION`), `due_date`, `trigger_reasons JSONB`, `variance_yoy_pct`, `variance_audit_pct`, `status`, `doc_output_id`, `filed_at`, `is_demo_data` | `UNIQUE (tenant_id, filing_code)` |
| `acc_ipo_proceed_items` | `id`, `tenant_id`, `item_code`, `name`, `prospectus_limit`, `disbursed_amount`, `amendment_resolution_no`, `status` | `CHECK (prospectus_limit >= 0 AND disbursed_amount >= 0)` |
| `acc_ifrs_adjustments` | `id`, `tenant_id`, `period_key`, `adj_code`, `standard_code` (`IFRS9\|IFRS15\|IFRS16`), `lines_json JSONB`, `total_amount`, `description`, `status`, `created_by`, `approved_by` | `UNIQUE (tenant_id, period_key, adj_code)` |

### 3.10. Nhóm 10 — Lưu vết Kiểm toán 4 tầng bất biến (3 bảng)
| Bảng | Khóa & Cột chính | Ràng buộc Unique / Check / Index |
| :--- | :--- | :--- |
| `acc_approval_logs` | `id`, `tenant_id`, `entity_type`, `entity_id`, `step_no`, `action`, `actor_user_id`, `actor_role`, `comment`, `client_ip`, `created_at` | **Append-only** (trigger `fn_acc_prevent_mutation`); index `(tenant_id, entity_type, entity_id, created_at)` |
| `acc_field_audit_diffs` | `id`, `tenant_id`, `entity_type`, `entity_id`, `severity` (`INFO\|HIGH\|CRITICAL`), `before_json JSONB`, `after_json JSONB`, `reason`, `actor_user_id`, `created_at` | **Append-only**; index `(tenant_id, entity_type, entity_id, created_at DESC)` |
| `acc_document_lineage` | `id`, `tenant_id`, `source_module`, `source_type`, `source_id`, `source_code`, `target_type`, `target_id`, `target_code`, `relation_type`, `created_at` | **Append-only**; index `(tenant_id, source_type, source_id)` và `(tenant_id, target_type, target_id)` |

---

## 4. Lịch Sử Phiên Bản

| Phiên bản | Ngày | Thay đổi | Người thực hiện / Trạng thái |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-28 | Khởi tạo thiết kế CSDL **50 bảng `acc_*`**, RLS fail-closed, `is_demo_data`, trigger bất biến và Flyway `V12.18.0`/`V12.19.0` | `sdlc-architect` (PM tuần tự) / Draft — Self-reviewed |
