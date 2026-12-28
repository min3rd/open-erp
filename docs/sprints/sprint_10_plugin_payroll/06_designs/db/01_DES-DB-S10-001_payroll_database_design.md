# [DES-DB-S10-001] Thiết Kế CSDL Module `payroll` (Schema `public`, 34 Bảng `pay_*`, RLS Fail-Closed)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `DES-DB-S10-001` / Thiết kế CSDL & Migration / Sprint 10 (`sprint_10_plugin_payroll`) |
| Trạng thái / phiên bản / cập nhật | Draft / Self-reviewed — Pending Owner Review / `0.1` / `2026-12-28` |
| Owner / reviewer | `sdlc-architect` (PM thực hiện tuần tự) / Self-reviewed; Pending Owner & Independent Review |
| Đầu vào | [DES-ARCH-S10-001](../architecture/01_DES-ARCH-S10-001_payroll_module_architecture.md) (v0.1), [ANL-S10-001](../../02_analysis/01_ANL-S10-001_payroll_plugin.md) (v1.0) |
| Đọc trước / đọc tiếp | Đọc trước: [DES-ARCH-S10-001](../architecture/01_DES-ARCH-S10-001_payroll_module_architecture.md) / Đọc tiếp: [DES-API-S10-001](../api/01_DES-API-S10-001_payroll_api_design.md) -> [DES-UI-S10-001](../ui/01_DES-UI-S10-001_payroll_ui_ux.md) |

---

## 1. Quy Ước Lưu Trữ, Cô Lập Tenant & Thứ Tự Migration

- **Một schema `public`:** **34 bảng mới** tiền tố **`pay_*`** (0 schema động).
- **Seed 2 Lớp:** mọi bảng master & giao dịch chính đều có cột `is_demo_data BOOLEAN NOT NULL DEFAULT FALSE`. Flyway `V12.23.0` CHỈ backfill `tenant_modules`.
- **Cô lập fail-closed:** `tenant_id UUID NOT NULL`, `ENABLE` + `FORCE ROW LEVEL SECURITY`, policy `tenant_id = public.op_current_tenant()`, `GRANT` tối thiểu cho role runtime `openerp_app`.
- **Kiểu dữ liệu:** tiền **`NUMERIC(19,4)`**, tỷ lệ `NUMERIC(6,4)`, giờ `NUMERIC(8,2)`, JSONB cho `custom_fields_data`.
- **Trigger bất biến `public.fn_pay_prevent_mutation()`:** chặn `UPDATE`/`DELETE` trên 5 bảng audit/access/lineage.
- **Flyway additive:** `V12.22.0__payroll_module_schema.sql` (34 bảng `pay_*`) & `V12.23.0__payroll_module_seed.sql` (backfill `tenant_modules` cho `module_key = 'payroll'`).

---

## 2. Sơ Đồ Quan Hệ Thực Thể (`ERD`)

```mermaid
erDiagram
    pay_structures ||--o{ pay_structure_items : "has"
    pay_components ||--o{ pay_structure_items : "used_in"
    pay_structures ||--o{ pay_employee_assignments : "assigned"
    pay_bands ||--o{ pay_employee_assignments : "checks"
    pay_tax_configs ||--o{ pay_tax_slabs : "slabs"
    pay_payroll_runs ||--o{ pay_run_lines : "lines"
    pay_run_lines ||--o{ pay_run_line_items : "breakdown"
    pay_payroll_runs ||--o{ pay_period_inputs : "inputs"
    pay_payroll_runs ||--o{ pay_payslips : "payslips"
    pay_payslips ||--o{ pay_payslip_confirmations : "confirms"
    pay_employee_advances ||--o{ pay_advance_ledger : "ledger"
    pay_employee_advances ||--o{ pay_advance_repayments : "repays"
```

---

## 3. Đặc Tả Chi Tiết 34 Bảng `pay_*` (8 Nhóm)

### 3.1. Nhóm 1 — Chính sách, Thành phần, Cấu trúc, `PayBand`, Gán NV & Quyết định (8 bảng)
| Bảng | Cột chính | Ràng buộc trọng tâm |
| :--- | :--- | :--- |
| `pay_tenant_policies` | `id`, `tenant_id`, `round_mode`, `max_advance_pct`, `carryover_negative_net`, `require_attendance_lock`, `sod_relaxed_small_team`, `sod_relaxed_reason` | `UNIQUE (tenant_id)` |
| `pay_components` | `id`, `tenant_id`, `code`, `name`, `component_type` (`EARNING\|DEDUCTION\|EMPLOYER_CONTRIBUTION`), `formula_expr`, `condition_expr`, `is_tax_exempt`, `is_insurance_base`, `sort_order`, `is_active`, `form_id`, `form_version`, `custom_fields_data JSONB`, `is_demo_data` | `UNIQUE (tenant_id, code)` |
| `pay_structures` | `id`, `tenant_id`, `code`, `name`, `version_no`, `status` (`DRAFT\|ACTIVE\|SUPERSEDED`), `has_payslips`, `is_demo_data` | `UNIQUE (tenant_id, code, version_no)` |
| `pay_structure_items` | `id`, `tenant_id`, `structure_id FK`, `component_id FK`, `seq_no`, `override_formula` | `UNIQUE (tenant_id, structure_id, component_id)` |
| `pay_bands` | `id`, `tenant_id`, `code`, `job_title_code`, `grade_code`, `min_amount`, `mid_amount`, `max_amount`, `is_active`, `is_demo_data` | `CHECK (min_amount <= mid_amount AND mid_amount <= max_amount)` |
| `pay_employee_assignments` | `id`, `tenant_id`, `employee_id`, `structure_id FK`, `pay_band_id NULL`, `base_salary`, `calc_mode` (`GROSS_TO_NET\|NET_TO_GROSS`), `effective_from`, `effective_to`, `is_demo_data` | Index `(tenant_id, employee_id, effective_from)` |
| `pay_salary_decisions` | `id`, `tenant_id`, `decision_no`, `employee_id`, `decision_type`, `old_salary`, `new_salary`, `effective_from`, `status`, `creator_user_id`, `approver_user_id`, `workflow_instance_id`, `form_id`, `form_version`, `custom_fields_data JSONB`, `is_demo_data` | `UNIQUE (tenant_id, decision_no)` |
| `pay_dependents_snapshot` | `id`, `tenant_id`, `run_id`, `employee_id`, `dependent_count`, `captured_at` | `UNIQUE (tenant_id, run_id, employee_id)` |

### 3.2. Nhóm 2 — Quy tắc Pháp lý (`Tax`, `Insurance`, `OT`, `Bonus`) (5 bảng)
| Bảng | Cột chính | Ràng buộc trọng tâm |
| :--- | :--- | :--- |
| `pay_tax_configs` | `id`, `tenant_id`, `config_name`, `effective_from`, `personal_deduction`, `dependent_deduction`, `status` | `UNIQUE (tenant_id, effective_from)` |
| `pay_tax_slabs` | `id`, `tenant_id`, `tax_config_id FK`, `slab_no`, `lower_bound`, `upper_bound NULL`, `rate_pct` | `CHECK (rate_pct >= 0 AND rate_pct <= 100)` |
| `pay_insurance_configs` | `id`, `tenant_id`, `ins_type` (`BHXH\|BHYT\|BHTN`), `region_zone`, `emp_rate_pct`, `er_rate_pct`, `cap_amount`, `min_wage_amount`, `effective_from` | `UNIQUE (tenant_id, ins_type, region_zone, effective_from)` |
| `pay_ot_policies` | `id`, `tenant_id`, `weekday_pct`, `weekend_pct`, `holiday_pct`, `night_bonus_pct`, `hours_per_day`, `effective_from` | `UNIQUE (tenant_id, effective_from)` |
| `pay_bonus_rules` | `id`, `tenant_id`, `rule_code`, `name`, `formula_expr`, `condition_expr`, `target_period_type`, `is_active` | `UNIQUE (tenant_id, rule_code)` |

### 3.3. Nhóm 3 — Kỳ lương, Đầu vào, Kết quả & Tổng hợp (6 bảng)
| Bảng | Cột chính | Ràng buộc trọng tâm |
| :--- | :--- | :--- |
| `pay_payroll_runs` | `id`, `tenant_id`, `run_code`, `period_key`, `run_type` (`CHI_TIET\|TONG_HOP`), `scope_type`, `scope_ref_id`, `calc_version`, `total_gross`, `total_emp_ins`, `total_pit`, `total_net`, `total_er_cost`, `status`, `maker_user_id`, `checker_user_id`, `locked_at`, `is_demo_data` | `UNIQUE (tenant_id, run_code)`; khóa `SELECT FOR UPDATE` |
| `pay_run_summaries` | `id`, `tenant_id`, `period_key`, `included_run_ids JSONB`, `total_gross`, `total_net`, `total_er_cost`, `status`, `created_at` | `UNIQUE (tenant_id, period_key)` |
| `pay_period_inputs` | `id`, `tenant_id`, `run_id FK`, `employee_id`, `component_id FK`, `source_type` (`MANUAL\|KPI_CHANNEL\|AUTO_BONUS`), `amount`, `reason`, `idempotency_key`, `form_id`, `form_version`, `custom_fields_data JSONB` | Partial unique `idempotency_key` |
| `pay_run_lines` | `id`, `tenant_id`, `run_id FK`, `employee_id`, `structure_version`, `std_work_days`, `actual_work_days`, `ot_minutes`, `gross_amount`, `emp_ins_amount`, `er_ins_amount`, `pit_amount`, `advance_deducted`, `net_amount`, `is_manually_adjusted`, `status` | `UNIQUE (tenant_id, run_id, employee_id)` |
| `pay_run_line_items` | `id`, `tenant_id`, `run_line_id FK`, `component_id`, `component_code`, `component_type`, `amount`, `is_manual_override`, `override_reason` | Index `(tenant_id, run_line_id)` |
| `pay_negative_net_carryovers` | `id`, `tenant_id`, `employee_id`, `source_run_id`, `carry_amount`, `remaining_amount`, `status` | `CHECK (remaining_amount >= 0)` |

### 3.4. Nhóm 4 — Tạm ứng & Dư nợ (3 bảng)
| Bảng | Cột chính | Ràng buộc trọng tâm |
| :--- | :--- | :--- |
| `pay_employee_advances` | `id`, `tenant_id`, `advance_code`, `employee_id`, `requested_amount`, `disbursed_amount`, `remaining_amount`, `target_period_key`, `reason`, `status`, `approver_user_id`, `form_id`, `form_version`, `custom_fields_data JSONB`, `is_demo_data` | `UNIQUE (tenant_id, advance_code)` |
| `pay_advance_ledger` | `id`, `tenant_id`, `advance_id FK`, `entry_type` (`DISBURSE\|REPAY\|REVERSAL`), `amount_delta`, `balance_after`, `ref_run_id`, `created_at` | Index `(tenant_id, advance_id, created_at DESC)` |
| `pay_advance_repayments` | `id`, `tenant_id`, `advance_id FK`, `run_id FK`, `amount`, `status` (`APPLIED\|REVERSED`) | `UNIQUE (tenant_id, advance_id, run_id)` |

### 3.5. Nhóm 5 — `Payslip` & Xác nhận Nhân viên (2 bảng)
| Bảng | Cột chính | Ràng buộc trọng tâm |
| :--- | :--- | :--- |
| `pay_payslips` | `id`, `tenant_id`, `run_id FK`, `run_line_id FK`, `employee_id`, `period_key`, `calc_version`, `structure_version`, `snapshot_json JSONB`, `status` (`PUBLISHED\|CONFIRMED\|DISPUTED\|FORCE_CLOSED\|SUPERSEDED`), `email_sent_at`, `is_demo_data` | Index `(tenant_id, employee_id, period_key)` |
| `pay_payslip_confirmations` | `id`, `tenant_id`, `payslip_id FK`, `action` (`CONFIRM\|DISPUTE\|FORCE_CLOSE`), `note`, `actor_user_id`, `created_at` | Index `(tenant_id, payslip_id)` |

### 3.6. Nhóm 6 — Xuất Kế toán (2 bảng)
| Bảng | Cột chính | Ràng buộc trọng tâm |
| :--- | :--- | :--- |
| `pay_export_templates` | `id`, `tenant_id`, `template_name`, `columns_json JSONB`, `is_default` | `UNIQUE (tenant_id, template_name)` |
| `pay_export_logs` | `id`, `tenant_id`, `run_id FK`, `export_type` (`ACCOUNTING_EXCEL\|BHXH_SUMMARY\|ANALYTICS`), `template_id`, `actor_user_id`, `created_at` | Index `(tenant_id, run_id)` |

### 3.7. Nhóm 7 — Tích hợp `Inbox`, Kênh `KPI` & Snapshot Công (3 bảng)
| Bảng | Cột chính | Ràng buộc trọng tâm |
| :--- | :--- | :--- |
| `pay_inbox_events` | `event_id VARCHAR(120) PK`, `tenant_id`, `event_type`, `source_module`, `payload_json JSONB`, `status`, `processed_at` | Idempotency tuyệt đối |
| `pay_kpi_channel_mappings` | `id`, `tenant_id`, `source_kpi_code`, `target_component_id FK`, `multiplier`, `is_active` | `UNIQUE (tenant_id, source_kpi_code)` |
| `pay_attendance_snapshots` | `id`, `tenant_id`, `run_id FK`, `employee_id`, `std_work_days`, `actual_work_days`, `ot_weekday_min`, `ot_weekend_min`, `ot_holiday_min`, `night_min`, `source_event_id` | `UNIQUE (tenant_id, run_id, employee_id)` |

### 3.8. Nhóm 8 — Lưu vết Kiểm toán 4 tầng & Truy cập Nhạy cảm (5 bảng)
| Bảng | Cột chính | Ràng buộc trọng tâm |
| :--- | :--- | :--- |
| `pay_approval_logs` | `id`, `tenant_id`, `entity_type`, `entity_id`, `action`, `actor_user_id`, `comment`, `created_at` | **Append-only** (trigger `fn_pay_prevent_mutation`) |
| `pay_audit_diffs` | `id`, `tenant_id`, `entity_type`, `entity_id`, `severity`, `before_json JSONB`, `after_json JSONB`, `reason`, `actor_user_id`, `created_at` | **Append-only** |
| `pay_lineage` | `id`, `tenant_id`, `source_type`, `source_id`, `target_type`, `target_id`, `relation_type`, `created_at` | **Append-only** |
| `pay_access_logs` | `id`, `tenant_id`, `actor_user_id`, `action` (`VIEW_RUN\|VIEW_PAYSLIP\|EXPORT`), `target_type`, `target_id`, `client_ip`, `created_at` | **Append-only** (log cả **xem**) |
| `pay_doc_reprint_logs` | `id`, `tenant_id`, `entity_type`, `entity_id`, `template_code`, `actor_user_id`, `created_at` | **Append-only** |

---

## 4. Lịch Sử Phiên Bản

| Phiên bản | Ngày | Thay đổi | Người thực hiện / Trạng thái |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-28 | Khởi tạo thiết kế CSDL **34 bảng `pay_*`**, RLS fail-closed, `is_demo_data`, trigger bất biến và Flyway `V12.22.0`/`V12.23.0` | `sdlc-architect` (PM tuần tự) / Draft — Self-reviewed |
