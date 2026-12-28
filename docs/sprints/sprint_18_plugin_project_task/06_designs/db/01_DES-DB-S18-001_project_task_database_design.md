# [DES-DB-S18-001] Thiết Kế CSDL Module `project-task` (Schema `public`, 48 Bảng `pt_*`, RLS Fail-Closed)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `DES-DB-S18-001` / Thiết kế CSDL & Migration / Sprint 18 (`sprint_18_plugin_project_task`) |
| Trạng thái / phiên bản / cập nhật | Draft / Self-reviewed — Pending Owner Review / `0.1` / `2026-12-28` |
| Owner / reviewer | `sdlc-architect` (PM thực hiện tuần tự) / Self-reviewed; Pending Owner & Independent Review |
| Đầu vào | [DES-ARCH-S18-001](../architecture/01_DES-ARCH-S18-001_project_task_module_architecture.md) (v0.1), [ANL-S18-001](../../02_analysis/01_ANL-S18-001_project_task_kpi_workflows.md) (v1.0), [DES-DB-S17-001](../../../sprint_17_plugin_accounting/06_designs/db/01_DES-DB-S17-001_accounting_database_design.md) (v0.1) |
| Đọc trước / đọc tiếp | Đọc trước: [DES-ARCH-S18-001](../architecture/01_DES-ARCH-S18-001_project_task_module_architecture.md) / Đọc tiếp: [DES-API-S18-001](../api/01_DES-API-S18-001_project_task_api_design.md) -> [DES-UI-S18-001](../ui/01_DES-UI-S18-001_project_task_ui_ux.md) |

---

## 1. Quy Ước Lưu Trữ, Cô Lập Tenant & Thứ Tự Migration

- **Một schema `public`:** **48 bảng mới** dùng tiền tố **`pt_*`** (tuyệt đối không tạo schema động theo tenant/module).
- **Tách biệt Seed 2 Lớp:** mọi bảng master & giao dịch chính đều có cột **`is_demo_data BOOLEAN NOT NULL DEFAULT FALSE`** kèm chỉ mục lọc nhanh khi reset dữ liệu mẫu (`FL16-S04`). Flyway `V12.21.0` CHỈ backfill `tenant_modules`.
- **Cô lập tenant fail-closed:** 100% bảng có `tenant_id UUID NOT NULL`, `ENABLE` + `FORCE ROW LEVEL SECURITY`, policy `tenant_id = public.op_current_tenant()`, `GRANT` tối thiểu cho role runtime `openerp_app` (`NOSUPERUSER`, `NOBYPASSRLS`).
- **Kiểu dữ liệu chuẩn:** PK `UUID DEFAULT gen_random_uuid()`, thời gian `TIMESTAMPTZ`, ngày `DATE`, giờ/trọng số/điểm `NUMERIC(10,2)`, tỷ lệ `%` `NUMERIC(5,2)`, form động `JSONB`, enum `VARCHAR` + `CHECK`.
- **Trigger bất biến `public.fn_pt_prevent_mutation()`:** chặn `UPDATE`/`DELETE` trên `pt_audit_logs`, `pt_field_diffs`, `pt_document_lineage`, `pt_kpi_snapshot_items`, `pt_spot_check_audits`.
- **Thứ tự Flyway additive (`src/backend/src/main/resources/db/migration/`):**
  1. `V12.20.0__project_task_module_schema.sql`: tạo **48 bảng `pt_*`**, PK/FK/Unique/Check/Index, trigger bất biến, RLS `ENABLE`+`FORCE`, `GRANT` cho `openerp_app`.
  2. `V12.21.0__project_task_module_seed.sql`: backfill `tenant_modules` (`module_key='project-task'`, `status='ACTIVE'`, `source='DEFAULT'`) cho các tenant (trừ system tenant `00000000-0000-0000-0000-000000000001`), `ON CONFLICT DO NOTHING`.

---

## 2. Sơ Đồ Quan Hệ Thực Thể (`ERD`)

```mermaid
erDiagram
    pt_project_templates ||--o{ pt_work_containers : "configures"
    pt_work_containers ||--o{ pt_container_members : "members"
    pt_work_containers ||--o{ pt_milestones : "milestones"
    pt_work_containers ||--o{ pt_sprints : "sprints"
    pt_work_containers ||--o{ pt_work_items : "items"
    pt_work_items ||--o{ pt_work_item_assignees : "assignees"
    pt_work_items ||--o{ pt_work_item_relations : "links"
    pt_work_items ||--o{ pt_work_item_checklists : "dod"
    pt_work_items ||--o{ pt_time_entries : "worklogs"
    pt_recurring_templates ||--o{ pt_backup_matrices : "backups"
    pt_recurring_templates ||--o{ pt_recurring_occurrences : "instances"
    pt_recurring_templates ||--o{ pt_daily_runbooks : "runbooks"
    pt_daily_runbooks ||--o{ pt_runbook_items : "rows"
    pt_weekly_signoffs ||--o{ pt_spot_check_audits : "audits"
    pt_kpi_snapshots ||--o{ pt_kpi_snapshot_items : "evidence"
```

---

## 3. Đặc Tả Chi Tiết 48 Bảng `pt_*` (10 Nhóm)

### 3.1. Nhóm 1 — Chính sách, Templates, Tracker, Workflow & Trọng số (7 bảng)
| Bảng | Khóa & Cột chính | Ràng buộc Unique / Check / Index |
| :--- | :--- | :--- |
| `pt_tenant_policies` | `id`, `tenant_id`, `efficiency_cap_pct`, `spot_check_sample_pct`, `spot_check_penalty_multiplier`, `spot_check_escalated_pct`, `worklog_attendance_policy` (`AUDIT_FLAG\|STRICT_BLOCK`), `worklog_tolerance_minutes`, `automation_max_depth`, `overdue_grace_minutes`, `sod_relaxed_small_team`, `sod_relaxed_reason` | `UNIQUE (tenant_id)` |
| `pt_project_templates` | `id`, `tenant_id`, `template_code`, `name`, `execution_mode`, `enabled_modules_json JSONB`, `is_active`, `is_demo_data` | `UNIQUE (tenant_id, template_code)` |
| `pt_trackers` | `id`, `tenant_id`, `tracker_code`, `name`, `requires_kpi_acceptance`, `linked_form_code`, `is_active` | `UNIQUE (tenant_id, tracker_code)` |
| `pt_workflow_defs` | `id`, `tenant_id`, `workflow_code`, `tracker_code`, `statuses_json JSONB`, `is_published`, `version_no` | `UNIQUE (tenant_id, workflow_code)` |
| `pt_workflow_transitions` | `id`, `tenant_id`, `workflow_id FK`, `from_status`, `to_status`, `conditions_json JSONB`, `validators_json JSONB`, `transition_screen_json JSONB`, `post_functions_json JSONB` | Index `(tenant_id, workflow_id, from_status)` |
| `pt_field_permission_matrix` | `id`, `tenant_id`, `tracker_code`, `role_code`, `status_code`, `field_name`, `access_mode` (`READ_ONLY\|REQUIRED\|EDITABLE`) | `UNIQUE (tenant_id, tracker_code, role_code, status_code, field_name)` |
| `pt_weight_catalog` | `id`, `tenant_id`, `weight_code`, `tracker_code`, `label`, `points NUMERIC(10,2)`, `ref_hours NUMERIC(10,2)` | `UNIQUE (tenant_id, weight_code)`; `CHECK (points > 0)` |

### 3.2. Nhóm 2 — Không gian công việc, Thành viên, Cột mốc & Sprint (5 bảng)
| Bảng | Khóa & Cột chính | Ràng buộc Unique / Check / Index |
| :--- | :--- | :--- |
| `pt_work_containers` | `id`, `tenant_id`, `container_code`, `name`, `container_type` (`PROJECT_WORKSPACE\|DEPARTMENT_ROUTINE_STREAM\|DAILY_DIRECT`), `template_id FK NULL`, `parent_container_id NULL`, `department_id`, `branch_id`, `crm_contract_id`, `cost_center_id`, `pm_user_id`, `inherit_members`, `baseline_version`, `start_date`, `end_date`, `status`, `form_id`, `form_version`, `custom_fields_data JSONB`, `is_demo_data` | `UNIQUE (tenant_id, container_code)`; khóa `SELECT FOR UPDATE` khi chốt baseline |
| `pt_container_members` | `id`, `tenant_id`, `container_id FK`, `user_id`, `employee_id`, `project_role_code`, `capacity_hours_per_day` | `UNIQUE (tenant_id, container_id, user_id)` |
| `pt_milestones` | `id`, `tenant_id`, `container_id FK`, `milestone_code`, `name`, `target_date`, `is_billing_milestone`, `shared_scope` (`NONE\|DESCENDANTS`), `billing_amount`, `status`, `accepted_at`, `is_demo_data` | `UNIQUE (tenant_id, container_id, milestone_code)` |
| `pt_sprints` | `id`, `tenant_id`, `container_id FK`, `sprint_name`, `goal`, `start_date`, `end_date`, `status` (`FUTURE\|ACTIVE\|CLOSED`), `committed_points`, `committed_item_ids JSONB`, `velocity_completed`, `is_demo_data` | Index `(tenant_id, container_id, status)` |
| `pt_sprint_scope_changes` | `id`, `tenant_id`, `sprint_id FK`, `work_item_id`, `change_type` (`ADDED_MID_SPRINT\|REMOVED_MID_SPRINT`), `points_delta`, `changed_by`, `changed_at` | Index `(tenant_id, sprint_id)` |

### 3.3. Nhóm 3 — Đầu việc, Liên kết Gantt, Checklist & Baseline (6 bảng)
| Bảng | Khóa & Cột chính | Ràng buộc Unique / Check / Index |
| :--- | :--- | :--- |
| `pt_work_items` | `id`, `tenant_id`, `item_key`, `container_id FK`, `parent_item_id NULL`, `milestone_id NULL`, `sprint_id NULL`, `tracker_code`, `title`, `description`, `priority_code`, `status_code`, `status_category` (`TO_DO\|IN_PROGRESS\|WAITING_BLOCKED\|IN_REVIEW\|DONE\|CANCELLED`), `resolution_code`, `points_mode` (`PARENT_OWNS\|SUM_FROM_CHILDREN`), `baseline_start_date`, `baseline_due_date`, `baseline_est_hours`, `baseline_points`, `start_date`, `due_date`, `est_hours`, `remaining_hours`, `points`, `done_ratio`, `quality_factor NUMERIC(4,2)`, `reopen_count`, `carryover_count`, `rank_order`, `pin_manual_schedule`, `inter_dept_flag`, `morning_focus_date`, `assignee_user_id`, `reviewer_user_id`, `reporter_user_id`, `actual_started_at`, `completed_at`, `form_id`, `form_version`, `custom_fields_data JSONB`, `is_demo_data` | `UNIQUE (tenant_id, item_key)`; index `(tenant_id, container_id, status_category, due_date)`; index `(tenant_id, assignee_user_id, due_date)` |
| `pt_work_item_assignees` | `id`, `tenant_id`, `work_item_id FK`, `user_id`, `employee_id`, `is_primary`, `contribution_ratio NUMERIC(5,2)` | `CHECK (contribution_ratio > 0 AND contribution_ratio <= 100)` |
| `pt_work_item_relations` | `id`, `tenant_id`, `source_item_id FK`, `target_item_id FK`, `relation_type` (`BLOCKS\|PRECEDES\|CAUSES\|DUPLICATES\|RELATES_TO`), `dependency_kind` (`FS\|SS\|FF\|SF`), `lag_days` | `CHECK (source_item_id <> target_item_id)`; unique cặp hướng |
| `pt_work_item_checklists` | `id`, `tenant_id`, `work_item_id FK`, `seq_no`, `label`, `is_required`, `is_done`, `done_by`, `done_at` | Index `(tenant_id, work_item_id, seq_no)` |
| `pt_baseline_snapshots` | `id`, `tenant_id`, `container_id FK`, `version_label`, `items_snapshot_json JSONB`, `locked_by`, `locked_at` | `UNIQUE (tenant_id, container_id, version_label)` |
| `pt_baseline_change_requests` | `id`, `tenant_id`, `work_item_id FK`, `reason_code`, `old_due_date`, `new_due_date`, `old_points`, `new_points`, `kpi_baseline_policy` (`RESET_KPI_BASELINE\|KEEP_ORIGINAL_BASELINE`), `status`, `requester_user_id`, `approver_user_id`, `workflow_instance_id`, `form_id`, `form_version`, `custom_fields_data JSONB` | `CHECK (approver_user_id IS NULL OR approver_user_id <> requester_user_id)` |

### 3.4. Nhóm 4 — Tạm dừng, Bàn giao ca & `RAID Log` (3 bảng)
| Bảng | Khóa & Cột chính | Ràng buộc Unique / Check / Index |
| :--- | :--- | :--- |
| `pt_pause_logs` | `id`, `tenant_id`, `work_item_id FK`, `reason_code`, `evidence_ref`, `started_at`, `ended_at`, `waiver_status` (`PENDING\|APPROVED\|REJECTED`), `approved_by` | Index `(tenant_id, work_item_id)` |
| `pt_handover_logs` | `id`, `tenant_id`, `work_item_id FK NULL`, `runbook_id NULL`, `from_user_id`, `to_user_id`, `contribution_split_pct`, `note`, `handed_over_at` | Index `(tenant_id, to_user_id, handed_over_at DESC)` |
| `pt_raid_items` | `id`, `tenant_id`, `container_id FK`, `raid_type` (`RISK\|ASSUMPTION\|ISSUE\|DEPENDENCY`), `category_code`, `title`, `impact_level`, `mitigation_plan`, `owner_user_id`, `due_date`, `status`, `is_demo_data` | Index `(tenant_id, container_id, raid_type, status)` |

### 3.5. Nhóm 5 — Việc Lặp lại, `Backup Matrix`, `Runbook Ca` & Nghiệm thu Tuần (7 bảng)
| Bảng | Khóa & Cột chính | Ràng buộc Unique / Check / Index |
| :--- | :--- | :--- |
| `pt_recurring_templates` | `id`, `tenant_id`, `template_code`, `container_id FK`, `archetype` (`CALENDAR_SHIFT\|ROLLING_AFTER_COMPLETE\|EVENT_SOP_BUNDLE\|DAILY_RUNBOOK_CONSOLIDATED`), `title`, `schedule_json JSONB`, `holiday_shift_policy`, `shift_code`, `cutoff_time_rule`, `weight_points`, `runbook_rows_json JSONB`, `is_active`, `is_demo_data` | `UNIQUE (tenant_id, template_code)` |
| `pt_backup_matrices` | `id`, `tenant_id`, `recurring_template_id FK`, `priority_order`, `user_id`, `employee_id`, `role_slot` (`PRIMARY\|BACKUP`) | `UNIQUE (tenant_id, recurring_template_id, priority_order)` |
| `pt_recurring_occurrences` | `id`, `tenant_id`, `recurring_template_id FK`, `work_date`, `effective_due_at`, `expiration_cutoff_at`, `primary_user_id`, `assigned_user_id`, `status` (`SCHEDULED\|SUBSTITUTED\|DONE\|MISSED_OCCURRENCE`), `completed_at`, `is_demo_data` | `UNIQUE (tenant_id, recurring_template_id, work_date)` |
| `pt_daily_runbooks` | `id`, `tenant_id`, `runbook_code`, `recurring_template_id FK`, `shift_date`, `shift_code`, `operator_user_id`, `expiration_cutoff_at`, `completion_pct`, `status` (`OPEN\|IN_PROGRESS\|SUBMITTED\|VERIFIED\|EXPIRED_MISSED\|SPOT_CHECK_FAILED`), `submitted_at`, `form_id`, `form_version`, `custom_fields_data JSONB`, `is_demo_data` | `UNIQUE (tenant_id, runbook_code)` |
| `pt_runbook_items` | `id`, `tenant_id`, `runbook_id FK`, `seq_no`, `time_slot`, `label`, `measured_value`, `evidence_file_id`, `is_checked`, `checked_at` | `UNIQUE (tenant_id, runbook_id, seq_no)` |
| `pt_weekly_signoffs` | `id`, `tenant_id`, `container_id FK`, `week_key`, `department_id`, `total_occurrences`, `sample_size`, `sample_pct`, `status` (`PENDING_REVIEW\|SPOT_CHECKING\|APPROVED_BATCH\|REJECTED_PENALIZED`), `reviewer_user_id`, `decided_at`, `is_demo_data` | `UNIQUE (tenant_id, container_id, week_key)`; khóa `SELECT FOR UPDATE` |
| `pt_spot_check_audits` | `id`, `tenant_id`, `signoff_id FK`, `target_type` (`OCCURRENCE\|RUNBOOK`), `target_id`, `operator_user_id`, `result` (`PASS\|FAIL_FABRICATED`), `penalty_multiplier`, `reason`, `checked_by`, `checked_at` | **Append-only** (trigger `fn_pt_prevent_mutation`) |

### 3.6. Nhóm 6 — `Service Desk SLA` (3 bảng)
| Bảng | Khóa & Cột chính | Ràng buộc Unique / Check / Index |
| :--- | :--- | :--- |
| `pt_sla_policies` | `id`, `tenant_id`, `policy_code`, `tracker_code`, `priority_code`, `first_response_minutes`, `resolution_minutes`, `pause_statuses_json JSONB`, `is_active` | `UNIQUE (tenant_id, tracker_code, priority_code)` |
| `pt_sla_instances` | `id`, `tenant_id`, `work_item_id FK`, `policy_id FK`, `fr_due_at`, `fr_met_at`, `fr_breached`, `res_due_at`, `res_met_at`, `res_breached`, `is_paused`, `alert_level_sent` | `UNIQUE (tenant_id, work_item_id)` |
| `pt_sla_pause_logs` | `id`, `tenant_id`, `sla_instance_id FK`, `paused_at`, `resumed_at`, `reason_status` | Index `(tenant_id, sla_instance_id)` |

### 3.7. Nhóm 7 — `Worklog / Timesheet` & Khóa kỳ (2 bảng)
| Bảng | Khóa & Cột chính | Ràng buộc Unique / Check / Index |
| :--- | :--- | :--- |
| `pt_time_entries` | `id`, `tenant_id`, `work_item_id FK`, `user_id`, `employee_id`, `spent_on DATE`, `hours NUMERIC(6,2)`, `activity_code`, `is_billable`, `attendance_check_status` (`VALID\|PENDING_AUDIT\|BLOCKED`), `memo`, `is_locked`, `form_id`, `form_version`, `custom_fields_data JSONB`, `is_demo_data` | `CHECK (hours > 0 AND hours <= 24)`; index `(tenant_id, user_id, spent_on)` |
| `pt_timesheet_locks` | `id`, `tenant_id`, `period_key`, `total_billable_hours`, `total_non_billable_hours`, `locked_by`, `locked_at` | `UNIQUE (tenant_id, period_key)` |

### 3.8. Nhóm 8 — `Task-to-KPI` (6 bảng)
| Bảng | Khóa & Cột chính | Ràng buộc Unique / Check / Index |
| :--- | :--- | :--- |
| `pt_kpi_mix_profiles` | `id`, `tenant_id`, `profile_code`, `name`, `project_weight_pct`, `routine_weight_pct`, `is_active` | `UNIQUE (tenant_id, profile_code)`; `CHECK (project_weight_pct + routine_weight_pct = 100)` |
| `pt_kpi_mappings` | `id`, `tenant_id`, `mix_profile_id FK`, `formula_code` (`KPI-WRK-01..07`), `external_kpi_code`, `direction` (`HIGHER_IS_BETTER\|LOWER_IS_BETTER`), `is_enabled` | `UNIQUE (tenant_id, mix_profile_id, formula_code)` |
| `pt_kpi_snapshots` | `id`, `tenant_id`, `period_key`, `period_type` (`MONTHLY\|QUARTERLY`), `version_no`, `status` (`PREVIEW\|FROZEN\|SYNCED_KPI`), `frozen_by`, `frozen_at`, `is_demo_data` | `UNIQUE (tenant_id, period_key, version_no)`; khóa `SELECT FOR UPDATE` |
| `pt_kpi_snapshot_items` | `id`, `tenant_id`, `snapshot_id FK`, `employee_id`, `formula_code`, `actual_value NUMERIC(12,4)`, `numerator NUMERIC(12,4)`, `denominator NUMERIC(12,4)`, `evidence_json JSONB`, `created_at` | **Append-only** (trigger `fn_pt_prevent_mutation`); index `(tenant_id, snapshot_id, employee_id)` |
| `pt_kpi_adjustments` | `id`, `tenant_id`, `ref_snapshot_id FK`, `target_period_key`, `employee_id`, `formula_code`, `delta_value NUMERIC(12,4)`, `source_item_id`, `reason`, `created_at` | Index `(tenant_id, target_period_key, employee_id)` |
| `pt_kpi_sync_logs` | `id`, `tenant_id`, `snapshot_id FK`, `idempotency_key VARCHAR(64)`, `sync_status` (`PENDING\|SYNCED\|FAILED`), `error_code`, `synced_at` | `UNIQUE (tenant_id, idempotency_key)` |

### 3.9. Nhóm 9 — `Automation`, `Saved Views` & `Inbox` (4 bảng)
| Bảng | Khóa & Cột chính | Ràng buộc Unique / Check / Index |
| :--- | :--- | :--- |
| `pt_automation_rules` | `id`, `tenant_id`, `container_id NULL`, `rule_name`, `trigger_event`, `condition_json JSONB`, `action_json JSONB`, `max_depth INTEGER DEFAULT 5`, `is_enabled` | Index `(tenant_id, trigger_event, is_enabled)` |
| `pt_automation_logs` | `id`, `tenant_id`, `rule_id FK`, `source_item_id`, `execution_depth`, `status` (`OK\|STOPPED_MAX_DEPTH\|FAILED`), `message`, `executed_at` | Index `(tenant_id, rule_id, executed_at DESC)` |
| `pt_saved_views` | `id`, `tenant_id`, `owner_user_id`, `view_name`, `jql_query`, `columns_json JSONB`, `is_shared` | Index `(tenant_id, owner_user_id)` |
| `pt_inbox_events` | `event_id VARCHAR(120) PK`, `tenant_id`, `event_type`, `source_module`, `payload_json JSONB`, `status`, `processed_at` | Idempotency tuyệt đối cho consumer outbox |

### 3.10. Nhóm 10 — Lưu vết 4 tầng bất biến, `CSAT` & `Reprint Log` (5 bảng)
| Bảng | Khóa & Cột chính | Ràng buộc Unique / Check / Index |
| :--- | :--- | :--- |
| `pt_audit_logs` | `id`, `tenant_id`, `entity_type`, `entity_id`, `action`, `actor_user_id`, `comment`, `created_at` | **Append-only** (trigger `fn_pt_prevent_mutation`) |
| `pt_field_diffs` | `id`, `tenant_id`, `entity_type`, `entity_id`, `severity` (`INFO\|HIGH\|CRITICAL`), `before_json JSONB`, `after_json JSONB`, `reason`, `actor_user_id`, `created_at` | **Append-only** |
| `pt_document_lineage` | `id`, `tenant_id`, `source_module`, `source_type`, `source_id`, `target_type`, `target_id`, `relation_type`, `created_at` | **Append-only** |
| `pt_csat_ratings` | `id`, `tenant_id`, `work_item_id FK`, `requester_user_id`, `score INTEGER`, `feedback`, `rated_at` | `CHECK (score >= 1 AND score <= 5)`; `UNIQUE (tenant_id, work_item_id)` |
| `pt_doc_reprint_logs` | `id`, `tenant_id`, `entity_type`, `entity_id`, `template_code`, `format`, `actor_user_id`, `created_at` | Index `(tenant_id, entity_type, entity_id)` |

---

## 4. Lịch Sử Phiên Bản

| Phiên bản | Ngày | Thay đổi | Người thực hiện / Trạng thái |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-28 | Khởi tạo thiết kế CSDL **48 bảng `pt_*`**, RLS fail-closed, `is_demo_data`, trigger bất biến và Flyway `V12.20.0`/`V12.21.0` | `sdlc-architect` (PM tuần tự) / Draft — Self-reviewed |
