package com.vn9melody.openerp.plugins.attendance.service;

import com.vn9melody.openerp.plugin.sdk.data.PluginSqlQuery;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Parameterized PostgreSQL builder matching every one of the 70 own-schema query
 * descriptors in {@code plugins/attendance/plugin.json} 1:1 plus the 4 approved
 * cross-plugin contract views (TASK-625 / TASK-626 / DES-ARCH 0.12 §17.5 /
 * DES-DB 0.12 §7.4):
 * <ul>
 *   <li>{@code tenant_<id8>_employee.api_employee_identity_v} (8 cols)</li>
 *   <li>{@code tenant_<id8>_employee.api_employee_assignment_v} (11 cols)</li>
 *   <li>{@code tenant_<id8>_org_structure.api_org_branch_v} (9 cols)</li>
 *   <li>{@code tenant_<id8>_org_structure.api_org_department_v} (9 cols)</li>
 * </ul>
 *
 * <p>All bind values use positional {@code ?} placeholders; identifiers are
 * compile-time constants or strictly validated {@code tenant_<id8>_<plugin>};
 * cross-plugin reads select only allowlisted contract view columns (never base
 * tables of another plugin).</p>
 */
public final class AttendanceSqlBuilder {

    // --- Own-schema column lists ---
    private static final String SHIFT_COLS =
            "t.id, t.code, t.name, t.start_time, t.end_time, t.grace_in_minutes, "
            + "t.grace_out_minutes, t.break_minutes, t.ot_grace_minutes, t.min_ot_minutes, "
            + "t.working_minutes, t.is_active, t.updated_at";
    private static final String ASSIGNMENT_COLS =
            "t.id, t.employee_id, t.work_date, t.shift_definition_id, t.source, t.reason";
    private static final String LOG_EMP_COLS =
            "t.id, t.employee_id, t.event_type, t.occurred_at, t.work_date, t.source, t.device_id, t.meta";
    private static final String LOG_LIST_COLS =
            "t.id, t.employee_id, t.event_type, t.occurred_at, t.work_date, t.source, t.device_id, "
            + "t.meta, t.deleted_at, t.deleted_by, t.deleted_reason";
    private static final String REC_DATE_COLS =
            "t.id, t.employee_id, t.work_date, t.shift_definition_id, t.shift_name_snapshot, t.status, "
            + "t.effective_in, t.effective_out, t.worked_minutes, t.late_minutes, t.early_leave_minutes, "
            + "t.ot_minutes, t.calc_version, t.is_override, t.needs_review";
    private static final String REC_REVIEW_COLS =
            "t.id, t.employee_id, t.work_date, t.status, t.needs_review, t.review_note, t.updated_at";
    private static final String REC_FULL_COLS =
            "t.id, t.employee_id, t.work_date, t.shift_definition_id, t.shift_name_snapshot, t.status, "
            + "t.effective_in, t.effective_out, t.worked_minutes, t.late_minutes, t.early_leave_minutes, "
            + "t.ot_minutes, t.calc_version, t.is_override, t.override_reason, t.override_by, "
            + "t.needs_review, t.review_note, t.timesheet_id, t.lock_version, t.created_at, t.updated_at";
    private static final String DEVICE_LIST_COLS =
            "t.id, t.name, t.device_type, t.branch_id, t.device_code, t.is_active, t.locked_until, "
            + "t.secret_rotated_at, t.created_at, t.updated_at, t.public_token";
    private static final String DEVICE_CODE_COLS =
            "t.id, t.name, t.device_type, t.branch_id, t.device_code, t.pin_hash, t.ingest_secret_hash, "
            + "t.is_active, t.locked_until, t.secret_rotated_at";
    private static final String SETTINGS_COLS =
            "t.id, t.hanging_threshold_hours, t.geofence_radius_m, t.default_shift_definition_id, "
            + "t.mobile_require_gps, t.kiosk_enabled, t.push_enabled, t.work_week, t.timezone";
    private static final String EMP_REF_COLS =
            "t.id, t.employee_id, t.employee_code, t.full_name, t.user_id, t.primary_branch_id, "
            + "t.primary_department_id, t.manager_employee_id, t.employment_status";
    private static final String EMP_REF_CODE_COLS =
            EMP_REF_COLS + ", t.kiosk_pin_hash";
    private static final String TIMESHEET_FULL_COLS =
            "t.id, t.period_year, t.period_month, t.scope_type, t.scope_id, t.wage_calc_mode, t.step, "
            + "t.locked_at, t.locked_by, t.unlocked_at, t.unlocked_by, t.unlock_reason, t.snapshot, "
            + "t.created_by, t.created_at, t.updated_at";
    private static final String TIMESHEET_PERIOD_COLS =
            "t.id, t.period_year, t.period_month, t.scope_type, t.scope_id, t.wage_calc_mode, t.step, "
            + "t.locked_at, t.locked_by";
    private static final String CONFIRMATION_COLS =
            "t.id, t.timesheet_id, t.employee_id, t.status, t.comment, t.sent_at, t.acted_at, t.acted_by";
    private static final String EXPORT_TPL_COLS =
            "t.id, t.name, t.columns, t.is_default, t.created_at, t.updated_at";
    private static final String REQ_TYPE_COLS =
            "t.id, t.code, t.name, t.is_system, t.is_active, t.form_ref, t.workflow_definition_key, "
            + "t.status_mapping, t.window_days, t.sort_order, t.created_at, t.updated_at";
    private static final String REQUEST_COLS =
            "t.id, t.request_type_id, t.code, t.subject_employee_id, t.submitted_by_user_id, "
            + "t.form_version, t.response, t.status, t.workflow_instance_id, t.approval_mode, "
            + "t.fallback_approver_employee_id, t.fallback_comment, t.affected_window, "
            + "t.mapping_status, t.mapping_error, t.created_at, t.updated_at";
    private static final String LEAVE_TYPE_COLS =
            "t.id, t.code, t.name, t.paid, t.counts_as_work, t.deduct_balance, t.allow_negative, "
            + "t.carry_over_max_days, t.validity_months, t.default_annual_grant, t.is_active, "
            + "t.created_at, t.updated_at";
    private static final String LEAVE_LEDGER_COLS =
            "t.id, t.employee_id, t.leave_type_id, t.entry_type, t.days, t.valid_until, "
            + "t.source_request_id, t.source, t.note, t.created_by, t.created_at";
    private static final String LEAVE_BALANCE_COLS =
            "t.id, t.employee_id, t.leave_type_id, t.granted, t.used, t.remaining, t.expiring, t.recomputed_at";
    private static final String OT_WINDOW_COLS =
            "t.id, t.employee_id, t.request_id, t.work_date, t.start_at, t.end_at, t.status, t.created_at";
    private static final String AUDIT_COLS =
            "t.id, t.actor_user_id, t.action, t.entity_type, t.entity_id, t.detail, t.created_at";

    // --- Cross-plugin contract view allowlisted columns (CONF 1.3 A2 / DES-DB 0.12 §7.4) ---
    private static final String EMP_IDENTITY_VIEW_COLS =
            "t.employee_id, t.employee_code, t.full_name, t.user_id, t.status, "
            + "t.employee_type, t.exit_date, t.updated_at";
    private static final String EMP_ASSIGNMENT_VIEW_COLS =
            "t.id, t.employee_id, t.branch_id, t.department_id, t.job_title, t.manager_employee_id, "
            + "t.is_primary, t.valid_from, t.valid_to, t.status, t.updated_at";
    private static final String ORG_BRANCH_VIEW_COLS =
            "t.id, t.code, t.name, t.phone, t.address, t.is_default, t.status, t.created_at, t.updated_at";
    private static final String ORG_DEPARTMENT_VIEW_COLS =
            "t.id, t.branch_id, t.parent_id, t.code, t.name, t.manager_user_id, t.status, "
            + "t.created_at, t.updated_at";

    private enum ValueKind {
        PLAIN,
        UUID,
        DATE,
        TIME,
        TIMESTAMPTZ,
        JSONB,
        NUMERIC,
        INT,
        BOOL
    }

    private record FieldSpec(String column, String param, ValueKind kind,
                             boolean optional, boolean allowNull) {
    }

    private AttendanceSqlBuilder() {
    }

    /**
     * Resolves producer schema name matching Core {@code PluginDbContractViewService}:
     * {@code tenant_<id8>_<plugin>} (e.g. {@code org-structure} → {@code tenant_<id8>_org_structure}).
     */
    public static String producerSchema(UUID tenantId, String producerPlugin) {
        Objects.requireNonNull(tenantId, "tenantId is required");
        String suffix = tenantId.toString().replace("-", "").substring(0, 8)
                .toLowerCase(Locale.ROOT);
        String sanitized = producerPlugin == null ? ""
                : producerPlugin.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "_");
        if (sanitized.isEmpty()) {
            throw new IllegalArgumentException("producerPlugin is required");
        }
        return "tenant_" + suffix + "_" + sanitized;
    }

    /**
     * Builds the direct SQL when an authenticated tenant context is present, or
     * returns {@code null} for legacy unit tests that instantiate services with a
     * stubbed {@code PluginDataClient} and no {@code TenantContext}. Note that in
     * {@code DIRECT} mode, {@code DirectPluginDataAccess} always fails closed if
     * {@code PluginSqlQuery} is {@code null}.
     */
    public static PluginSqlQuery buildOrNull(String queryId, Map<String, ?> params, TenantContext context) {
        UUID tenantId = context != null ? context.tenantId() : null;
        return tenantId != null ? build(queryId, params, tenantId) : null;
    }

    public static PluginSqlQuery build(String queryId, Map<String, ?> rawParams, UUID tenantId) {
        Objects.requireNonNull(tenantId, "tenantId is required");
        Map<String, ?> params = rawParams == null ? Map.of() : rawParams;
        return switch (queryId) {
            // --- SHIFTS & ASSIGNMENTS ---
            case "attendance.shift.list" -> shiftList(params, tenantId);
            case "attendance.shift.insert" -> insert(
                    "plg_attendance_shift_definitions",
                    List.of(
                            new FieldSpec("code", "code", ValueKind.PLAIN, false, false),
                            new FieldSpec("name", "name", ValueKind.PLAIN, false, false),
                            new FieldSpec("start_time", "start_time", ValueKind.TIME, false, false),
                            new FieldSpec("end_time", "end_time", ValueKind.TIME, false, false),
                            new FieldSpec("grace_in_minutes", "grace_in_minutes", ValueKind.INT, true, false),
                            new FieldSpec("grace_out_minutes", "grace_out_minutes", ValueKind.INT, true, false),
                            new FieldSpec("break_minutes", "break_minutes", ValueKind.INT, true, false),
                            new FieldSpec("ot_grace_minutes", "ot_grace_minutes", ValueKind.INT, true, false),
                            new FieldSpec("min_ot_minutes", "min_ot_minutes", ValueKind.INT, true, false),
                            new FieldSpec("working_minutes", "working_minutes", ValueKind.INT, false, false),
                            new FieldSpec("is_active", "is_active", ValueKind.BOOL, true, false)),
                    "id, code, name, start_time, end_time, working_minutes",
                    params, tenantId);
            case "attendance.assignment.list_by_date" -> pagedList(
                    "plg_attendance_shift_assignments", ASSIGNMENT_COLS,
                    List.of("t.tenant_id = ?", "t.work_date = ?"),
                    List.of(tenantId, requireDate(params, "work_date")),
                    "t.id ASC", params, 200, 500);
            case "attendance.assignment.insert" -> insert(
                    "plg_attendance_shift_assignments",
                    List.of(
                            new FieldSpec("employee_id", "employee_id", ValueKind.UUID, false, false),
                            new FieldSpec("work_date", "work_date", ValueKind.DATE, false, false),
                            new FieldSpec("shift_definition_id", "shift_definition_id", ValueKind.UUID, true, true),
                            new FieldSpec("source", "source", ValueKind.PLAIN, false, false),
                            new FieldSpec("reason", "reason", ValueKind.PLAIN, true, true),
                            new FieldSpec("created_by", "created_by", ValueKind.UUID, true, true)),
                    "id, employee_id, work_date, shift_definition_id, source",
                    params, tenantId);

            // --- LOGS ---
            case "attendance.log.insert" -> insert(
                    "plg_attendance_logs",
                    List.of(
                            new FieldSpec("employee_id", "employee_id", ValueKind.UUID, false, false),
                            new FieldSpec("event_type", "event_type", ValueKind.PLAIN, false, false),
                            new FieldSpec("occurred_at", "occurred_at", ValueKind.TIMESTAMPTZ, false, false),
                            new FieldSpec("work_date", "work_date", ValueKind.DATE, false, false),
                            new FieldSpec("source", "source", ValueKind.PLAIN, false, false),
                            new FieldSpec("device_id", "device_id", ValueKind.UUID, true, true),
                            new FieldSpec("meta", "meta", ValueKind.JSONB, true, true)),
                    "id, employee_id, event_type, occurred_at, work_date, source",
                    params, tenantId);
            case "attendance.log.list_by_employee" -> logListByEmployee(params, tenantId);
            case "attendance.log.list" -> logList(params, tenantId);
            case "attendance.log.soft_delete" -> update(
                    "plg_attendance_logs",
                    List.of(
                            new FieldSpec("deleted_by", "deleted_by", ValueKind.UUID, false, false),
                            new FieldSpec("deleted_reason", "deleted_reason", ValueKind.PLAIN, false, false),
                            new FieldSpec("deleted_at", "deleted_at", ValueKind.TIMESTAMPTZ, false, false)),
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    "id, deleted_at", params);

            // --- DAILY RECORDS ---
            case "attendance.record.list_by_date" -> pagedList(
                    "plg_attendance_records", REC_DATE_COLS,
                    List.of("t.tenant_id = ?", "t.work_date = ?"),
                    List.of(tenantId, requireDate(params, "work_date")),
                    "t.id ASC", params, 200, 500);
            case "attendance.record.upsert" -> recordUpsert(params, tenantId);
            case "attendance.record.recalc_update" -> update(
                    "plg_attendance_records",
                    List.of(
                            new FieldSpec("shift_definition_id", "shift_definition_id", ValueKind.UUID, true, true),
                            new FieldSpec("shift_name_snapshot", "shift_name_snapshot", ValueKind.PLAIN, true, true),
                            new FieldSpec("status", "status", ValueKind.PLAIN, false, false),
                            new FieldSpec("effective_in", "effective_in", ValueKind.TIMESTAMPTZ, true, true),
                            new FieldSpec("effective_out", "effective_out", ValueKind.TIMESTAMPTZ, true, true),
                            new FieldSpec("worked_minutes", "worked_minutes", ValueKind.INT, true, false),
                            new FieldSpec("late_minutes", "late_minutes", ValueKind.INT, true, false),
                            new FieldSpec("early_leave_minutes", "early_leave_minutes", ValueKind.INT, true, false),
                            new FieldSpec("ot_minutes", "ot_minutes", ValueKind.INT, true, false),
                            new FieldSpec("calc_version", "calc_version", ValueKind.INT, true, false),
                            new FieldSpec("needs_review", "needs_review", ValueKind.BOOL, true, false),
                            new FieldSpec("review_note", "review_note", ValueKind.PLAIN, true, true),
                            new FieldSpec("updated_at", "updated_at", ValueKind.TIMESTAMPTZ, false, false)),
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    "id, employee_id, work_date, status, worked_minutes", params);
            case "attendance.record.list_review" -> pagedList(
                    "plg_attendance_records", REC_REVIEW_COLS,
                    List.of("t.tenant_id = ?", "t.needs_review = ?"),
                    List.of(tenantId, toBool(requireParam(params, "needs_review"))),
                    "t.work_date DESC", params, 50, 200);
            case "attendance.record.list_range" -> recordListRange(params, tenantId);
            case "attendance.record.get_by_id" -> singleRow(
                    "plg_attendance_records", REC_FULL_COLS,
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")));
            case "attendance.record.update_by_timesheet" -> update(
                    "plg_attendance_records",
                    List.of(
                            new FieldSpec("status", "status", ValueKind.PLAIN, true, false),
                            new FieldSpec("worked_minutes", "worked_minutes", ValueKind.INT, true, false),
                            new FieldSpec("is_override", "is_override", ValueKind.BOOL, true, false),
                            new FieldSpec("override_reason", "override_reason", ValueKind.PLAIN, true, false),
                            new FieldSpec("override_by", "override_by", ValueKind.UUID, true, false),
                            new FieldSpec("updated_at", "updated_at", ValueKind.TIMESTAMPTZ, false, false)),
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    "id, status, worked_minutes, is_override", params);
            case "attendance.record.lock_by_id" -> update(
                    "plg_attendance_records",
                    List.of(
                            new FieldSpec("timesheet_id", "timesheet_id", ValueKind.UUID, true, true),
                            new FieldSpec("updated_at", "updated_at", ValueKind.TIMESTAMPTZ, false, false)),
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    "id, timesheet_id", params);

            // --- DEVICES & SETTINGS & EMPLOYEE REFS & OUTBOX ---
            case "attendance.device.list" -> deviceList(params, tenantId);
            case "attendance.device.get_by_code" -> singleRow(
                    "plg_attendance_devices", DEVICE_CODE_COLS,
                    List.of("t.tenant_id = ?", "t.device_code = ?"),
                    List.of(tenantId, requireParam(params, "device_code")));
            case "attendance.device.insert" -> insert(
                    "plg_attendance_devices",
                    List.of(
                            new FieldSpec("name", "name", ValueKind.PLAIN, false, false),
                            new FieldSpec("device_type", "device_type", ValueKind.PLAIN, false, false),
                            new FieldSpec("branch_id", "branch_id", ValueKind.UUID, true, true),
                            new FieldSpec("device_code", "device_code", ValueKind.PLAIN, false, false),
                            new FieldSpec("pin_hash", "pin_hash", ValueKind.PLAIN, true, true),
                            new FieldSpec("ingest_secret_hash", "ingest_secret_hash", ValueKind.PLAIN, true, true),
                            new FieldSpec("is_active", "is_active", ValueKind.BOOL, true, false),
                            new FieldSpec("public_token", "public_token", ValueKind.PLAIN, true, true)),
                    "id, name, device_type, device_code", params, tenantId);
            case "attendance.device.update" -> update(
                    "plg_attendance_devices",
                    List.of(
                            new FieldSpec("name", "name", ValueKind.PLAIN, true, false),
                            new FieldSpec("branch_id", "branch_id", ValueKind.UUID, true, true),
                            new FieldSpec("is_active", "is_active", ValueKind.BOOL, true, false),
                            new FieldSpec("pin_hash", "pin_hash", ValueKind.PLAIN, true, false),
                            new FieldSpec("public_token", "public_token", ValueKind.PLAIN, true, true),
                            new FieldSpec("ingest_secret_hash", "ingest_secret_hash", ValueKind.PLAIN, true, true),
                            new FieldSpec("secret_rotated_at", "secret_rotated_at", ValueKind.TIMESTAMPTZ, true, true)),
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    "id, name, device_code, is_active", params);
            case "attendance.device.lock" -> update(
                    "plg_attendance_devices",
                    List.of(new FieldSpec("locked_until", "locked_until", ValueKind.TIMESTAMPTZ, false, false)),
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    "id, locked_until", params);
            case "attendance.device.set_public_token" -> update(
                    "plg_attendance_devices",
                    List.of(
                            new FieldSpec("public_token", "public_token", ValueKind.PLAIN, false, false),
                            new FieldSpec("ingest_secret_hash", "ingest_secret_hash", ValueKind.PLAIN, false, false),
                            new FieldSpec("secret_rotated_at", "secret_rotated_at", ValueKind.TIMESTAMPTZ, false, false)),
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    "id, device_code, public_token", params);
            case "attendance.settings.get" -> singleRow(
                    "plg_attendance_settings", SETTINGS_COLS,
                    List.of("t.tenant_id = ?"), List.of(tenantId));
            case "attendance.employee_ref.get_by_id" -> singleRow(
                    "plg_attendance_employee_refs", EMP_REF_COLS,
                    List.of("t.tenant_id = ?", "t.employee_id = ?"),
                    List.of(tenantId, requireUuid(params, "employee_id")));
            case "attendance.employee_ref.get_by_code" -> singleRow(
                    "plg_attendance_employee_refs", EMP_REF_CODE_COLS,
                    List.of("t.tenant_id = ?", "t.employee_code = ?"),
                    List.of(tenantId, requireParam(params, "employee_code")));
            case "attendance.employee_ref.get_by_user_id" -> singleRow(
                    "plg_attendance_employee_refs", EMP_REF_COLS,
                    List.of("t.tenant_id = ?", "t.user_id = ?"),
                    List.of(tenantId, requireUuid(params, "user_id")));
            case "attendance.employee_ref.list_all" -> pagedList(
                    "plg_attendance_employee_refs", EMP_REF_COLS,
                    List.of("t.tenant_id = ?"), List.of(tenantId),
                    "t.employee_code ASC", params, 200, 500);
            case "attendance.employee_ref.set_kiosk_pin" -> update(
                    "plg_attendance_employee_refs",
                    List.of(
                            new FieldSpec("kiosk_pin_hash", "kiosk_pin_hash", ValueKind.PLAIN, false, false),
                            new FieldSpec("kiosk_pin_updated_at", "kiosk_pin_updated_at", ValueKind.TIMESTAMPTZ, false, false)),
                    List.of("t.tenant_id = ?", "t.employee_id = ?"),
                    List.of(tenantId, requireUuid(params, "employee_id")),
                    "id, employee_id", params);
            case "attendance.outbox.insert" -> insert(
                    "plg_attendance_outbox",
                    List.of(
                            new FieldSpec("event_type", "event_type", ValueKind.PLAIN, false, false),
                            new FieldSpec("aggregate_id", "aggregate_id", ValueKind.UUID, false, false),
                            new FieldSpec("payload", "payload", ValueKind.JSONB, false, false),
                            new FieldSpec("status", "status", ValueKind.PLAIN, false, false)),
                    "id, event_type, status", params, tenantId);

            // --- TIMESHEETS & CONFIRMATIONS & EXPORT TEMPLATES ---
            case "attendance.timesheet.list" -> timesheetList(params, tenantId);
            case "attendance.timesheet.get_by_id" -> singleRow(
                    "plg_attendance_timesheets", TIMESHEET_FULL_COLS,
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")));
            case "attendance.timesheet.get_by_period" -> singleRow(
                    "plg_attendance_timesheets", TIMESHEET_PERIOD_COLS,
                    List.of("t.tenant_id = ?", "t.scope_type = ?", "t.period_year = ?", "t.period_month = ?"),
                    List.of(tenantId, requireParam(params, "scope_type"),
                            toInt(requireParam(params, "period_year")),
                            toInt(requireParam(params, "period_month"))));
            case "attendance.timesheet.insert" -> insert(
                    "plg_attendance_timesheets",
                    List.of(
                            new FieldSpec("period_year", "period_year", ValueKind.INT, false, false),
                            new FieldSpec("period_month", "period_month", ValueKind.INT, false, false),
                            new FieldSpec("scope_type", "scope_type", ValueKind.PLAIN, false, false),
                            new FieldSpec("scope_id", "scope_id", ValueKind.UUID, true, true),
                            new FieldSpec("wage_calc_mode", "wage_calc_mode", ValueKind.PLAIN, false, false),
                            new FieldSpec("step", "step", ValueKind.PLAIN, false, false),
                            new FieldSpec("created_by", "created_by", ValueKind.UUID, true, true)),
                    "id, period_year, period_month, scope_type, scope_id, step",
                    params, tenantId);
            case "attendance.timesheet.update_step" -> update(
                    "plg_attendance_timesheets",
                    List.of(
                            new FieldSpec("step", "step", ValueKind.PLAIN, false, false),
                            new FieldSpec("snapshot", "snapshot", ValueKind.JSONB, true, true),
                            new FieldSpec("updated_at", "updated_at", ValueKind.TIMESTAMPTZ, false, false)),
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    "id, step, updated_at", params);
            case "attendance.timesheet.lock" -> update(
                    "plg_attendance_timesheets",
                    List.of(
                            new FieldSpec("locked_at", "locked_at", ValueKind.TIMESTAMPTZ, false, false),
                            new FieldSpec("locked_by", "locked_by", ValueKind.UUID, false, false),
                            new FieldSpec("updated_at", "updated_at", ValueKind.TIMESTAMPTZ, false, false)),
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    "id, locked_at, locked_by", params);
            case "attendance.timesheet.unlock" -> update(
                    "plg_attendance_timesheets",
                    List.of(
                            new FieldSpec("locked_at", "locked_at", ValueKind.TIMESTAMPTZ, false, true),
                            new FieldSpec("locked_by", "locked_by", ValueKind.UUID, false, true),
                            new FieldSpec("unlocked_at", "unlocked_at", ValueKind.TIMESTAMPTZ, false, false),
                            new FieldSpec("unlocked_by", "unlocked_by", ValueKind.UUID, false, false),
                            new FieldSpec("unlock_reason", "unlock_reason", ValueKind.PLAIN, false, false),
                            new FieldSpec("updated_at", "updated_at", ValueKind.TIMESTAMPTZ, false, false)),
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    "id, unlocked_at, unlock_reason", params);
            case "attendance.confirmation.list" -> confirmationList(params, tenantId);
            case "attendance.confirmation.get_by_id" -> singleRow(
                    "plg_attendance_timesheet_confirmations", CONFIRMATION_COLS,
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")));
            case "attendance.confirmation.insert" -> insert(
                    "plg_attendance_timesheet_confirmations",
                    List.of(
                            new FieldSpec("timesheet_id", "timesheet_id", ValueKind.UUID, false, false),
                            new FieldSpec("employee_id", "employee_id", ValueKind.UUID, false, false),
                            new FieldSpec("status", "status", ValueKind.PLAIN, false, false)),
                    "id, timesheet_id, employee_id, status", params, tenantId);
            case "attendance.confirmation.update" -> update(
                    "plg_attendance_timesheet_confirmations",
                    List.of(
                            new FieldSpec("status", "status", ValueKind.PLAIN, false, false),
                            new FieldSpec("comment", "comment", ValueKind.PLAIN, true, true),
                            new FieldSpec("acted_at", "acted_at", ValueKind.TIMESTAMPTZ, false, false),
                            new FieldSpec("acted_by", "acted_by", ValueKind.UUID, false, false)),
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    "id, status, acted_at", params);
            case "attendance.export_template.list" -> pagedList(
                    "plg_attendance_export_templates", EXPORT_TPL_COLS,
                    List.of("t.tenant_id = ?"), List.of(tenantId),
                    "t.created_at DESC", params, 50, 100);
            case "attendance.export_template.get_by_id" -> singleRow(
                    "plg_attendance_export_templates", EXPORT_TPL_COLS,
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")));
            case "attendance.export_template.insert" -> insert(
                    "plg_attendance_export_templates",
                    List.of(
                            new FieldSpec("name", "name", ValueKind.PLAIN, false, false),
                            new FieldSpec("columns", "columns", ValueKind.JSONB, false, false),
                            new FieldSpec("is_default", "is_default", ValueKind.BOOL, true, false)),
                    "id, name, is_default", params, tenantId);
            case "attendance.export_template.update" -> update(
                    "plg_attendance_export_templates",
                    List.of(
                            new FieldSpec("name", "name", ValueKind.PLAIN, true, false),
                            new FieldSpec("columns", "columns", ValueKind.JSONB, true, false),
                            new FieldSpec("is_default", "is_default", ValueKind.BOOL, true, false),
                            new FieldSpec("updated_at", "updated_at", ValueKind.TIMESTAMPTZ, false, false)),
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    "id, name, is_default, updated_at", params);
            case "attendance.export_template.delete" -> PluginSqlQuery.writeReturning(
                    "DELETE FROM plg_attendance_export_templates t WHERE t.tenant_id = ? AND t.id = ? RETURNING id",
                    List.of(tenantId, requireUuid(params, "id")));

            // --- REQUEST TYPES & REQUESTS ---
            case "attendance.request_type.list" -> requestTypeList(params, tenantId);
            case "attendance.request_type.get_by_id" -> singleRow(
                    "plg_attendance_request_types", REQ_TYPE_COLS,
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")));
            case "attendance.request_type.get_by_code" -> singleRow(
                    "plg_attendance_request_types", REQ_TYPE_COLS,
                    List.of("t.tenant_id = ?", "t.code = ?"),
                    List.of(tenantId, requireParam(params, "code")));
            case "attendance.request_type.insert" -> insert(
                    "plg_attendance_request_types",
                    List.of(
                            new FieldSpec("code", "code", ValueKind.PLAIN, false, false),
                            new FieldSpec("name", "name", ValueKind.PLAIN, false, false),
                            new FieldSpec("is_system", "is_system", ValueKind.BOOL, true, false),
                            new FieldSpec("is_active", "is_active", ValueKind.BOOL, true, false),
                            new FieldSpec("form_ref", "form_ref", ValueKind.JSONB, true, true),
                            new FieldSpec("workflow_definition_key", "workflow_definition_key", ValueKind.PLAIN, true, true),
                            new FieldSpec("status_mapping", "status_mapping", ValueKind.JSONB, true, true),
                            new FieldSpec("window_days", "window_days", ValueKind.INT, true, false),
                            new FieldSpec("sort_order", "sort_order", ValueKind.INT, true, false)),
                    "id, code, name, is_system, is_active", params, tenantId);
            case "attendance.request_type.update" -> update(
                    "plg_attendance_request_types",
                    List.of(
                            new FieldSpec("name", "name", ValueKind.PLAIN, true, false),
                            new FieldSpec("is_active", "is_active", ValueKind.BOOL, true, false),
                            new FieldSpec("form_ref", "form_ref", ValueKind.JSONB, true, true),
                            new FieldSpec("workflow_definition_key", "workflow_definition_key", ValueKind.PLAIN, true, true),
                            new FieldSpec("status_mapping", "status_mapping", ValueKind.JSONB, true, true),
                            new FieldSpec("window_days", "window_days", ValueKind.INT, true, false),
                            new FieldSpec("sort_order", "sort_order", ValueKind.INT, true, false),
                            new FieldSpec("updated_at", "updated_at", ValueKind.TIMESTAMPTZ, false, false)),
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    "id, code, name, is_active", params);
            case "attendance.request_type.delete" -> PluginSqlQuery.writeReturning(
                    "DELETE FROM plg_attendance_request_types t WHERE t.tenant_id = ? AND t.id = ? RETURNING id",
                    List.of(tenantId, requireUuid(params, "id")));
            case "attendance.request.list" -> requestList(params, tenantId);
            case "attendance.request.get_by_id" -> singleRow(
                    "plg_attendance_requests", REQUEST_COLS,
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")));
            case "attendance.request.insert" -> insert(
                    "plg_attendance_requests",
                    List.of(
                            new FieldSpec("request_type_id", "request_type_id", ValueKind.UUID, false, false),
                            new FieldSpec("code", "code", ValueKind.PLAIN, false, false),
                            new FieldSpec("subject_employee_id", "subject_employee_id", ValueKind.UUID, false, false),
                            new FieldSpec("submitted_by_user_id", "submitted_by_user_id", ValueKind.UUID, false, false),
                            new FieldSpec("form_version", "form_version", ValueKind.INT, true, false),
                            new FieldSpec("response", "response", ValueKind.JSONB, false, false),
                            new FieldSpec("status", "status", ValueKind.PLAIN, false, false),
                            new FieldSpec("workflow_instance_id", "workflow_instance_id", ValueKind.UUID, true, true),
                            new FieldSpec("approval_mode", "approval_mode", ValueKind.PLAIN, false, false),
                            new FieldSpec("fallback_approver_employee_id", "fallback_approver_employee_id", ValueKind.UUID, true, true),
                            new FieldSpec("affected_window", "affected_window", ValueKind.JSONB, true, true),
                            new FieldSpec("mapping_status", "mapping_status", ValueKind.PLAIN, false, false)),
                    "id, code, status", params, tenantId);
            case "attendance.request.update_status" -> update(
                    "plg_attendance_requests",
                    List.of(
                            new FieldSpec("status", "status", ValueKind.PLAIN, true, false),
                            new FieldSpec("workflow_instance_id", "workflow_instance_id", ValueKind.UUID, true, true),
                            new FieldSpec("fallback_approver_employee_id", "fallback_approver_employee_id", ValueKind.UUID, true, true),
                            new FieldSpec("fallback_comment", "fallback_comment", ValueKind.PLAIN, true, true),
                            new FieldSpec("mapping_status", "mapping_status", ValueKind.PLAIN, true, false),
                            new FieldSpec("mapping_error", "mapping_error", ValueKind.PLAIN, true, true),
                            new FieldSpec("updated_at", "updated_at", ValueKind.TIMESTAMPTZ, false, false)),
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    "id, code, status, mapping_status", params);

            // --- LEAVE TYPES, LEDGER & BALANCES ---
            case "attendance.leave_type.list" -> leaveTypeList(params, tenantId);
            case "attendance.leave_type.get_by_id" -> singleRow(
                    "plg_attendance_leave_types", LEAVE_TYPE_COLS,
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")));
            case "attendance.leave_type.get_by_code" -> singleRow(
                    "plg_attendance_leave_types", LEAVE_TYPE_COLS,
                    List.of("t.tenant_id = ?", "t.code = ?"),
                    List.of(tenantId, requireParam(params, "code")));
            case "attendance.leave_type.insert" -> insert(
                    "plg_attendance_leave_types",
                    List.of(
                            new FieldSpec("code", "code", ValueKind.PLAIN, false, false),
                            new FieldSpec("name", "name", ValueKind.PLAIN, false, false),
                            new FieldSpec("paid", "paid", ValueKind.BOOL, true, false),
                            new FieldSpec("counts_as_work", "counts_as_work", ValueKind.BOOL, true, false),
                            new FieldSpec("deduct_balance", "deduct_balance", ValueKind.BOOL, true, false),
                            new FieldSpec("allow_negative", "allow_negative", ValueKind.BOOL, true, false),
                            new FieldSpec("carry_over_max_days", "carry_over_max_days", ValueKind.INT, true, false),
                            new FieldSpec("validity_months", "validity_months", ValueKind.INT, true, true),
                            new FieldSpec("default_annual_grant", "default_annual_grant", ValueKind.NUMERIC, true, true),
                            new FieldSpec("is_active", "is_active", ValueKind.BOOL, true, false)),
                    "id, code, name, is_active", params, tenantId);
            case "attendance.leave_type.update" -> update(
                    "plg_attendance_leave_types",
                    List.of(
                            new FieldSpec("name", "name", ValueKind.PLAIN, true, false),
                            new FieldSpec("paid", "paid", ValueKind.BOOL, true, false),
                            new FieldSpec("counts_as_work", "counts_as_work", ValueKind.BOOL, true, false),
                            new FieldSpec("deduct_balance", "deduct_balance", ValueKind.BOOL, true, false),
                            new FieldSpec("allow_negative", "allow_negative", ValueKind.BOOL, true, false),
                            new FieldSpec("carry_over_max_days", "carry_over_max_days", ValueKind.INT, true, false),
                            new FieldSpec("validity_months", "validity_months", ValueKind.INT, true, true),
                            new FieldSpec("default_annual_grant", "default_annual_grant", ValueKind.NUMERIC, true, true),
                            new FieldSpec("is_active", "is_active", ValueKind.BOOL, true, false),
                            new FieldSpec("updated_at", "updated_at", ValueKind.TIMESTAMPTZ, false, false)),
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    "id, code, name, is_active", params);
            case "attendance.leave_type.delete" -> PluginSqlQuery.writeReturning(
                    "DELETE FROM plg_attendance_leave_types t WHERE t.tenant_id = ? AND t.id = ? RETURNING id",
                    List.of(tenantId, requireUuid(params, "id")));
            case "attendance.leave_ledger.list" -> leaveLedgerList(params, tenantId);
            case "attendance.leave_ledger.insert" -> insert(
                    "plg_attendance_leave_ledger",
                    List.of(
                            new FieldSpec("employee_id", "employee_id", ValueKind.UUID, false, false),
                            new FieldSpec("leave_type_id", "leave_type_id", ValueKind.UUID, false, false),
                            new FieldSpec("entry_type", "entry_type", ValueKind.PLAIN, false, false),
                            new FieldSpec("days", "days", ValueKind.NUMERIC, false, false),
                            new FieldSpec("valid_until", "valid_until", ValueKind.DATE, true, true),
                            new FieldSpec("source_request_id", "source_request_id", ValueKind.UUID, true, true),
                            new FieldSpec("source", "source", ValueKind.PLAIN, true, false),
                            new FieldSpec("note", "note", ValueKind.PLAIN, true, true),
                            new FieldSpec("created_by", "created_by", ValueKind.UUID, true, true)),
                    "id, employee_id, leave_type_id, entry_type, days", params, tenantId);
            case "attendance.leave_balance.get" -> singleRow(
                    "plg_attendance_leave_balances", LEAVE_BALANCE_COLS,
                    List.of("t.tenant_id = ?", "t.employee_id = ?", "t.leave_type_id = ?"),
                    List.of(tenantId, requireUuid(params, "employee_id"), requireUuid(params, "leave_type_id")));
            case "attendance.leave_balance.list" -> leaveBalanceList(params, tenantId);
            case "attendance.leave_balance.upsert" -> leaveBalanceUpsert(params, tenantId);

            // --- OT WINDOWS & AUDIT LOGS ---
            case "attendance.ot_window.insert" -> insert(
                    "plg_attendance_ot_windows",
                    List.of(
                            new FieldSpec("employee_id", "employee_id", ValueKind.UUID, false, false),
                            new FieldSpec("request_id", "request_id", ValueKind.UUID, true, true),
                            new FieldSpec("work_date", "work_date", ValueKind.DATE, false, false),
                            new FieldSpec("start_at", "start_at", ValueKind.TIMESTAMPTZ, false, false),
                            new FieldSpec("end_at", "end_at", ValueKind.TIMESTAMPTZ, false, false),
                            new FieldSpec("status", "status", ValueKind.PLAIN, false, false)),
                    "id, employee_id, work_date, status", params, tenantId);
            case "attendance.ot_window.list" -> otWindowList(params, tenantId);
            case "attendance.audit.insert" -> insert(
                    "plg_attendance_audit_logs",
                    List.of(
                            new FieldSpec("actor_user_id", "actor_user_id", ValueKind.UUID, true, true),
                            new FieldSpec("action", "action", ValueKind.PLAIN, false, false),
                            new FieldSpec("entity_type", "entity_type", ValueKind.PLAIN, true, true),
                            new FieldSpec("entity_id", "entity_id", ValueKind.UUID, true, true),
                            new FieldSpec("detail", "detail", ValueKind.JSONB, true, true)),
                    "id, action, created_at", params, tenantId);
            case "attendance.audit.list" -> auditList(params, tenantId);

            // --- CROSS-PLUGIN CONTRACT VIEW READS (CONF 1.3 A2 / DES-DB 0.12 §7.4) ---
            case "org-structure.branch.list" -> orgBranchList(params, tenantId);
            case "org-structure.department.list" -> orgDepartmentList(params, tenantId);
            case "employee.assignment.list" -> employeeAssignmentList(params, tenantId);
            case "employee.identity.list" -> employeeIdentityList(params, tenantId);
            case "employee.identity.get" -> employeeIdentityById(params, tenantId);
            case "employee.identity.get_by_user_id" -> employeeIdentityByUserId(params, tenantId);
            case "employee.identity.get_by_code" -> employeeIdentityByCode(params, tenantId);

            default -> throw new IllegalArgumentException("Unsupported attendance queryId: " + queryId);
        };
    }

    private static PluginSqlQuery shiftList(Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        where.add("t.tenant_id = ?");
        args.add(tenantId);
        if (params.get("is_active") != null) {
            where.add("t.is_active = ?");
            args.add(toBool(params.get("is_active")));
        }
        return pagedList("plg_attendance_shift_definitions", SHIFT_COLS, where, args,
                "t.code ASC", params, 50, 100);
    }

    private static PluginSqlQuery logListByEmployee(Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        where.add("t.tenant_id = ?");
        args.add(tenantId);
        where.add("t.employee_id = ?");
        args.add(requireUuid(params, "employee_id"));
        if (hasText(params.get("from"))) {
            where.add("t.work_date >= ?");
            args.add(toLocalDate(params.get("from")));
        }
        if (hasText(params.get("to"))) {
            where.add("t.work_date <= ?");
            args.add(toLocalDate(params.get("to")));
        }
        return pagedList("plg_attendance_logs", LOG_EMP_COLS, where, args,
                "t.occurred_at ASC", params, 50, 200);
    }

    private static PluginSqlQuery logList(Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        where.add("t.tenant_id = ?");
        args.add(tenantId);
        if (hasText(params.get("employee_id"))) {
            where.add("t.employee_id = ?");
            args.add(toUuid(params.get("employee_id")));
        }
        if (hasText(params.get("source"))) {
            where.add("t.source = ?");
            args.add(String.valueOf(params.get("source")));
        }
        if (hasText(params.get("from"))) {
            where.add("t.work_date >= ?");
            args.add(toLocalDate(params.get("from")));
        }
        if (hasText(params.get("to"))) {
            where.add("t.work_date <= ?");
            args.add(toLocalDate(params.get("to")));
        }
        return pagedList("plg_attendance_logs", LOG_LIST_COLS, where, args,
                "t.occurred_at DESC", params, 50, 200);
    }

    private static PluginSqlQuery recordUpsert(Map<String, ?> params, UUID tenantId) {
        if (params.get("id") != null && params.get("employee_id") == null) {
            return update(
                    "plg_attendance_records",
                    List.of(
                            new FieldSpec("status", "status", ValueKind.PLAIN, true, false),
                            new FieldSpec("effective_in", "effective_in", ValueKind.TIMESTAMPTZ, true, true),
                            new FieldSpec("effective_out", "effective_out", ValueKind.TIMESTAMPTZ, true, true),
                            new FieldSpec("worked_minutes", "worked_minutes", ValueKind.INT, true, false),
                            new FieldSpec("late_minutes", "late_minutes", ValueKind.INT, true, false),
                            new FieldSpec("early_leave_minutes", "early_leave_minutes", ValueKind.INT, true, false),
                            new FieldSpec("ot_minutes", "ot_minutes", ValueKind.INT, true, false),
                            new FieldSpec("is_override", "is_override", ValueKind.BOOL, true, false),
                            new FieldSpec("override_reason", "override_reason", ValueKind.PLAIN, true, true),
                            new FieldSpec("override_by", "override_by", ValueKind.UUID, true, true),
                            new FieldSpec("needs_review", "needs_review", ValueKind.BOOL, true, false),
                            new FieldSpec("review_note", "review_note", ValueKind.PLAIN, true, true)),
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    "id, employee_id, work_date, status, worked_minutes, ot_minutes", params);
        }
        return insert(
                "plg_attendance_records",
                List.of(
                        new FieldSpec("employee_id", "employee_id", ValueKind.UUID, false, false),
                        new FieldSpec("work_date", "work_date", ValueKind.DATE, false, false),
                        new FieldSpec("shift_definition_id", "shift_definition_id", ValueKind.UUID, true, true),
                        new FieldSpec("shift_name_snapshot", "shift_name_snapshot", ValueKind.PLAIN, true, true),
                        new FieldSpec("status", "status", ValueKind.PLAIN, false, false),
                        new FieldSpec("effective_in", "effective_in", ValueKind.TIMESTAMPTZ, true, true),
                        new FieldSpec("effective_out", "effective_out", ValueKind.TIMESTAMPTZ, true, true),
                        new FieldSpec("worked_minutes", "worked_minutes", ValueKind.INT, true, false),
                        new FieldSpec("late_minutes", "late_minutes", ValueKind.INT, true, false),
                        new FieldSpec("early_leave_minutes", "early_leave_minutes", ValueKind.INT, true, false),
                        new FieldSpec("ot_minutes", "ot_minutes", ValueKind.INT, true, false),
                        new FieldSpec("calc_version", "calc_version", ValueKind.INT, true, false),
                        new FieldSpec("is_override", "is_override", ValueKind.BOOL, true, false),
                        new FieldSpec("override_reason", "override_reason", ValueKind.PLAIN, true, true),
                        new FieldSpec("override_by", "override_by", ValueKind.UUID, true, true),
                        new FieldSpec("needs_review", "needs_review", ValueKind.BOOL, true, false),
                        new FieldSpec("review_note", "review_note", ValueKind.PLAIN, true, true)),
                "id, employee_id, work_date, status, worked_minutes, ot_minutes",
                params, tenantId);
    }

    private static PluginSqlQuery recordListRange(Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        where.add("t.tenant_id = ?");
        args.add(tenantId);
        if (hasText(params.get("employee_id"))) {
            where.add("t.employee_id = ?");
            args.add(toUuid(params.get("employee_id")));
        }
        if (hasText(params.get("from"))) {
            where.add("t.work_date >= ?");
            args.add(toLocalDate(params.get("from")));
        }
        if (hasText(params.get("to"))) {
            where.add("t.work_date <= ?");
            args.add(toLocalDate(params.get("to")));
        }
        return pagedList("plg_attendance_records", REC_FULL_COLS, where, args,
                "t.work_date ASC", params, 500, 1000);
    }

    private static PluginSqlQuery deviceList(Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        where.add("t.tenant_id = ?");
        args.add(tenantId);
        if (hasText(params.get("device_type"))) {
            where.add("t.device_type = ?");
            args.add(String.valueOf(params.get("device_type")));
        }
        if (params.get("is_active") != null) {
            where.add("t.is_active = ?");
            args.add(toBool(params.get("is_active")));
        }
        return pagedList("plg_attendance_devices", DEVICE_LIST_COLS, where, args,
                "t.created_at DESC", params, 50, 100);
    }

    private static PluginSqlQuery timesheetList(Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        where.add("t.tenant_id = ?");
        args.add(tenantId);
        if (params.get("period_year") != null) {
            where.add("t.period_year = ?");
            args.add(toInt(params.get("period_year")));
        }
        if (params.get("period_month") != null) {
            where.add("t.period_month = ?");
            args.add(toInt(params.get("period_month")));
        }
        if (hasText(params.get("scope_type"))) {
            where.add("t.scope_type = ?");
            args.add(String.valueOf(params.get("scope_type")));
        }
        if (hasText(params.get("step"))) {
            where.add("t.step = ?");
            args.add(String.valueOf(params.get("step")));
        }
        return pagedList("plg_attendance_timesheets", TIMESHEET_FULL_COLS, where, args,
                "t.period_year DESC, t.period_month DESC", params, 20, 100);
    }

    private static PluginSqlQuery confirmationList(Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        where.add("t.tenant_id = ?");
        args.add(tenantId);
        where.add("t.timesheet_id = ?");
        args.add(requireUuid(params, "timesheet_id"));
        if (hasText(params.get("status"))) {
            where.add("t.status = ?");
            args.add(String.valueOf(params.get("status")));
        }
        return pagedList("plg_attendance_timesheet_confirmations", CONFIRMATION_COLS, where, args,
                "t.id ASC", params, 100, 500);
    }

    private static PluginSqlQuery requestTypeList(Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        where.add("t.tenant_id = ?");
        args.add(tenantId);
        if (params.get("is_active") != null) {
            where.add("t.is_active = ?");
            args.add(toBool(params.get("is_active")));
        }
        return pagedList("plg_attendance_request_types", REQ_TYPE_COLS, where, args,
                "t.sort_order ASC", params, 50, 100);
    }

    private static PluginSqlQuery requestList(Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        where.add("t.tenant_id = ?");
        args.add(tenantId);
        if (hasText(params.get("subject_employee_id"))) {
            where.add("t.subject_employee_id = ?");
            args.add(toUuid(params.get("subject_employee_id")));
        }
        if (hasText(params.get("status"))) {
            where.add("t.status = ?");
            args.add(String.valueOf(params.get("status")));
        }
        if (hasText(params.get("request_type_id"))) {
            where.add("t.request_type_id = ?");
            args.add(toUuid(params.get("request_type_id")));
        }
        if (hasText(params.get("fallback_approver_employee_id"))) {
            where.add("t.fallback_approver_employee_id = ?");
            args.add(toUuid(params.get("fallback_approver_employee_id")));
        }
        return pagedList("plg_attendance_requests", REQUEST_COLS, where, args,
                "t.created_at DESC", params, 50, 200);
    }

    private static PluginSqlQuery leaveTypeList(Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        where.add("t.tenant_id = ?");
        args.add(tenantId);
        if (params.get("is_active") != null) {
            where.add("t.is_active = ?");
            args.add(toBool(params.get("is_active")));
        }
        return pagedList("plg_attendance_leave_types", LEAVE_TYPE_COLS, where, args,
                "t.code ASC", params, 50, 100);
    }

    private static PluginSqlQuery leaveLedgerList(Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        where.add("t.tenant_id = ?");
        args.add(tenantId);
        if (hasText(params.get("employee_id"))) {
            where.add("t.employee_id = ?");
            args.add(toUuid(params.get("employee_id")));
        }
        if (hasText(params.get("leave_type_id"))) {
            where.add("t.leave_type_id = ?");
            args.add(toUuid(params.get("leave_type_id")));
        }
        if (hasText(params.get("entry_type"))) {
            where.add("t.entry_type = ?");
            args.add(String.valueOf(params.get("entry_type")));
        }
        return pagedList("plg_attendance_leave_ledger", LEAVE_LEDGER_COLS, where, args,
                "t.created_at DESC", params, 100, 500);
    }

    private static PluginSqlQuery leaveBalanceList(Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        where.add("t.tenant_id = ?");
        args.add(tenantId);
        if (hasText(params.get("employee_id"))) {
            where.add("t.employee_id = ?");
            args.add(toUuid(params.get("employee_id")));
        }
        if (hasText(params.get("leave_type_id"))) {
            where.add("t.leave_type_id = ?");
            args.add(toUuid(params.get("leave_type_id")));
        }
        return pagedList("plg_attendance_leave_balances", LEAVE_BALANCE_COLS, where, args,
                "t.id ASC", params, 100, 500);
    }

    private static PluginSqlQuery leaveBalanceUpsert(Map<String, ?> params, UUID tenantId) {
        String sql = "INSERT INTO plg_attendance_leave_balances "
                + "(tenant_id, employee_id, leave_type_id, granted, used, remaining, expiring, recomputed_at) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?) "
                + "ON CONFLICT (tenant_id, employee_id, leave_type_id) DO UPDATE SET "
                + "granted = EXCLUDED.granted, used = EXCLUDED.used, remaining = EXCLUDED.remaining, "
                + "expiring = EXCLUDED.expiring, recomputed_at = EXCLUDED.recomputed_at "
                + "RETURNING id, employee_id, leave_type_id, remaining";
        List<Object> args = List.of(
                tenantId,
                requireUuid(params, "employee_id"),
                requireUuid(params, "leave_type_id"),
                toBigDecimal(requireParam(params, "granted")),
                toBigDecimal(requireParam(params, "used")),
                toBigDecimal(requireParam(params, "remaining")),
                toBigDecimal(requireParam(params, "expiring")),
                toTimestamp(requireParam(params, "recomputed_at")));
        return PluginSqlQuery.writeReturning(sql, args);
    }

    private static PluginSqlQuery otWindowList(Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        where.add("t.tenant_id = ?");
        args.add(tenantId);
        if (hasText(params.get("employee_id"))) {
            where.add("t.employee_id = ?");
            args.add(toUuid(params.get("employee_id")));
        }
        if (hasText(params.get("work_date"))) {
            where.add("t.work_date = ?");
            args.add(toLocalDate(params.get("work_date")));
        }
        if (hasText(params.get("status"))) {
            where.add("t.status = ?");
            args.add(String.valueOf(params.get("status")));
        }
        return pagedList("plg_attendance_ot_windows", OT_WINDOW_COLS, where, args,
                "t.start_at ASC", params, 50, 200);
    }

    private static PluginSqlQuery auditList(Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        where.add("t.tenant_id = ?");
        args.add(tenantId);
        if (hasText(params.get("action"))) {
            where.add("t.action = ?");
            args.add(String.valueOf(params.get("action")));
        }
        if (hasText(params.get("entity_type"))) {
            where.add("t.entity_type = ?");
            args.add(String.valueOf(params.get("entity_type")));
        }
        return pagedList("plg_attendance_audit_logs", AUDIT_COLS, where, args,
                "t.created_at DESC", params, 50, 200);
    }

    // --- Cross-plugin contract view builders (tenant-scoped via view's op_plugin_tenant()) ---

    private static PluginSqlQuery orgBranchList(Map<String, ?> params, UUID tenantId) {
        String view = producerSchema(tenantId, "org-structure") + ".api_org_branch_v";
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        if (hasText(params.get("status"))) {
            where.add("t.status = ?");
            args.add(String.valueOf(params.get("status")));
        }
        return pagedViewList(view, ORG_BRANCH_VIEW_COLS, where, args,
                "t.is_default DESC, t.code ASC", params, 200, 1000);
    }

    private static PluginSqlQuery orgDepartmentList(Map<String, ?> params, UUID tenantId) {
        String view = producerSchema(tenantId, "org-structure") + ".api_org_department_v";
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        if (hasText(params.get("branch_id"))) {
            where.add("t.branch_id = ?");
            args.add(toUuid(params.get("branch_id")));
        }
        if (hasText(params.get("status"))) {
            where.add("t.status = ?");
            args.add(String.valueOf(params.get("status")));
        }
        return pagedViewList(view, ORG_DEPARTMENT_VIEW_COLS, where, args,
                "t.code ASC", params, 200, 1000);
    }

    private static PluginSqlQuery employeeAssignmentList(Map<String, ?> params, UUID tenantId) {
        String view = producerSchema(tenantId, "employee") + ".api_employee_assignment_v";
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        if (hasText(params.get("employee_id"))) {
            where.add("t.employee_id = ?");
            args.add(toUuid(params.get("employee_id")));
        }
        if (hasText(params.get("branch_id"))) {
            where.add("t.branch_id = ?");
            args.add(toUuid(params.get("branch_id")));
        }
        if (hasText(params.get("department_id"))) {
            where.add("t.department_id = ?");
            args.add(toUuid(params.get("department_id")));
        }
        if (hasText(params.get("status"))) {
            where.add("t.status = ?");
            args.add(String.valueOf(params.get("status")));
        }
        return pagedViewList(view, EMP_ASSIGNMENT_VIEW_COLS, where, args,
                "t.is_primary DESC, t.valid_from DESC", params, 200, 1000);
    }

    private static PluginSqlQuery employeeIdentityList(Map<String, ?> params, UUID tenantId) {
        String view = producerSchema(tenantId, "employee") + ".api_employee_identity_v";
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        if (hasText(params.get("status"))) {
            where.add("t.status = ?");
            args.add(String.valueOf(params.get("status")));
        }
        return pagedViewList(view, EMP_IDENTITY_VIEW_COLS, where, args,
                "t.employee_code ASC", params, 200, 500);
    }

    private static PluginSqlQuery employeeIdentityById(Map<String, ?> params, UUID tenantId) {
        String view = producerSchema(tenantId, "employee") + ".api_employee_identity_v";
        return singleViewRow(view, EMP_IDENTITY_VIEW_COLS,
                List.of("t.employee_id = ?"), List.of(requireUuid(params, "employee_id")));
    }

    private static PluginSqlQuery employeeIdentityByUserId(Map<String, ?> params, UUID tenantId) {
        String view = producerSchema(tenantId, "employee") + ".api_employee_identity_v";
        return singleViewRow(view, EMP_IDENTITY_VIEW_COLS,
                List.of("t.user_id = ?"), List.of(requireUuid(params, "user_id")));
    }

    private static PluginSqlQuery employeeIdentityByCode(Map<String, ?> params, UUID tenantId) {
        String view = producerSchema(tenantId, "employee") + ".api_employee_identity_v";
        return singleViewRow(view, EMP_IDENTITY_VIEW_COLS,
                List.of("t.employee_code = ?"), List.of(requireParam(params, "employee_code")));
    }

    // --- Core SQL building helpers ---

    private static PluginSqlQuery singleRow(String table, String cols,
                                            List<String> where, List<Object> baseArgs) {
        String whereClause = " WHERE " + String.join(" AND ", where);
        String sql = "SELECT " + cols + " FROM " + table + " t" + whereClause + " LIMIT 1";
        String countSql = "SELECT count(*) AS total FROM " + table + " t" + whereClause;
        return PluginSqlQuery.readPage(sql, countSql, baseArgs, baseArgs);
    }

    private static PluginSqlQuery singleViewRow(String view, String cols,
                                                List<String> where, List<Object> baseArgs) {
        String whereClause = where.isEmpty() ? "" : " WHERE " + String.join(" AND ", where);
        String sql = "SELECT " + cols + " FROM " + view + " t" + whereClause + " LIMIT 1";
        String countSql = "SELECT count(*) AS total FROM " + view + " t" + whereClause;
        return PluginSqlQuery.readPage(sql, countSql, baseArgs, baseArgs);
    }

    private static PluginSqlQuery pagedList(String table, String cols,
                                            List<String> where, List<Object> baseArgs,
                                            String orderBy, Map<String, ?> params,
                                            int defaultSize, int maxSize) {
        int requestedSize = intParam(params, "size", defaultSize);
        int size = Math.max(1, Math.min(requestedSize, Math.max(1, maxSize)));
        int page = Math.max(0, intParam(params, "page", 0));
        int offset = page * size;
        String whereClause = " WHERE " + String.join(" AND ", where);
        String sql = "SELECT " + cols + " FROM " + table + " t" + whereClause
                + " ORDER BY " + orderBy + " LIMIT ? OFFSET ?";
        String countSql = "SELECT count(*) AS total FROM " + table + " t" + whereClause;
        List<Object> pageArgs = new ArrayList<>(baseArgs.size() + 2);
        pageArgs.addAll(baseArgs);
        pageArgs.add(size);
        pageArgs.add(offset);
        return PluginSqlQuery.readPage(sql, countSql, pageArgs, baseArgs);
    }

    private static PluginSqlQuery pagedViewList(String view, String cols,
                                                List<String> where, List<Object> baseArgs,
                                                String orderBy, Map<String, ?> params,
                                                int defaultSize, int maxSize) {
        int requestedSize = intParam(params, "size", defaultSize);
        int size = Math.max(1, Math.min(requestedSize, Math.max(1, maxSize)));
        int page = Math.max(0, intParam(params, "page", 0));
        int offset = page * size;
        String whereClause = where.isEmpty() ? "" : " WHERE " + String.join(" AND ", where);
        String sql = "SELECT " + cols + " FROM " + view + " t" + whereClause
                + " ORDER BY " + orderBy + " LIMIT ? OFFSET ?";
        String countSql = "SELECT count(*) AS total FROM " + view + " t" + whereClause;
        List<Object> pageArgs = new ArrayList<>(baseArgs.size() + 2);
        pageArgs.addAll(baseArgs);
        pageArgs.add(size);
        pageArgs.add(offset);
        return PluginSqlQuery.readPage(sql, countSql, pageArgs, baseArgs);
    }

    private static PluginSqlQuery insert(String table, List<FieldSpec> specs,
                                         String returning, Map<String, ?> params, UUID tenantId) {
        List<String> columns = new ArrayList<>();
        List<String> placeholders = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        for (FieldSpec spec : specs) {
            boolean present = params.containsKey(spec.param());
            Object raw = params.get(spec.param());
            if (!present) {
                if (spec.optional()) continue;
                throw new IllegalArgumentException("Missing required parameter: " + spec.param());
            }
            if (raw == null) {
                if (spec.allowNull()) {
                    columns.add(spec.column());
                    placeholders.add(placeholder(spec.kind()));
                    args.add(null);
                    continue;
                }
                if (spec.optional()) continue;
                throw new IllegalArgumentException("Missing required parameter: " + spec.param());
            }
            columns.add(spec.column());
            placeholders.add(placeholder(spec.kind()));
            args.add(convertValue(raw, spec.kind()));
        }
        columns.add("tenant_id");
        placeholders.add("?");
        args.add(tenantId);
        String sql = "INSERT INTO " + table + " (" + String.join(", ", columns) + ") VALUES ("
                + String.join(", ", placeholders) + ") RETURNING " + returning;
        return PluginSqlQuery.writeReturning(sql, args);
    }

    private static PluginSqlQuery update(String table, List<FieldSpec> specs,
                                         List<String> where, List<Object> whereArgs,
                                         String returning, Map<String, ?> params) {
        List<String> assignments = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        for (FieldSpec spec : specs) {
            boolean present = params.containsKey(spec.param());
            Object raw = params.get(spec.param());
            if (!present) {
                if (spec.optional()) continue;
                throw new IllegalArgumentException("Missing required parameter: " + spec.param());
            }
            if (raw == null) {
                if (spec.allowNull()) {
                    assignments.add(spec.column() + " = " + placeholder(spec.kind()));
                    args.add(null);
                    continue;
                }
                if (spec.optional()) continue;
                throw new IllegalArgumentException("Missing required parameter: " + spec.param());
            }
            assignments.add(spec.column() + " = " + placeholder(spec.kind()));
            args.add(convertValue(raw, spec.kind()));
        }
        if (assignments.isEmpty()) {
            throw new IllegalArgumentException("UPDATE has no bound values for table " + table);
        }
        args.addAll(whereArgs);
        String sql = "UPDATE " + table + " t SET " + String.join(", ", assignments)
                + " WHERE " + String.join(" AND ", where) + " RETURNING " + returning;
        return PluginSqlQuery.writeReturning(sql, args);
    }

    private static String placeholder(ValueKind kind) {
        return kind == ValueKind.JSONB ? "CAST(? AS jsonb)" : "?";
    }

    private static Object convertValue(Object raw, ValueKind kind) {
        if (raw == null) return null;
        return switch (kind) {
            case UUID -> toUuid(raw);
            case DATE -> toLocalDate(raw);
            case TIME -> toLocalTime(raw);
            case TIMESTAMPTZ -> toTimestamp(raw);
            case JSONB -> raw instanceof String s ? s : String.valueOf(raw);
            case NUMERIC -> toBigDecimal(raw);
            case INT -> toInt(raw);
            case BOOL -> toBool(raw);
            case PLAIN -> raw;
        };
    }

    private static boolean hasText(Object value) {
        return value != null && !String.valueOf(value).isBlank();
    }

    private static int intParam(Map<String, ?> params, String key, int fallback) {
        Object value = params.get(key);
        if (value == null) return fallback;
        if (value instanceof Number n) return n.intValue();
        try {
            return Integer.parseInt(String.valueOf(value).trim());
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static Object requireParam(Map<String, ?> params, String key) {
        Object value = params.get(key);
        if (value == null) {
            throw new IllegalArgumentException("Missing required parameter: " + key);
        }
        return value;
    }

    private static UUID requireUuid(Map<String, ?> params, String key) {
        return toUuid(requireParam(params, key));
    }

    private static LocalDate requireDate(Map<String, ?> params, String key) {
        return toLocalDate(requireParam(params, key));
    }

    private static UUID toUuid(Object value) {
        if (value == null) return null;
        if (value instanceof UUID u) return u;
        return UUID.fromString(String.valueOf(value).trim());
    }

    private static LocalDate toLocalDate(Object value) {
        if (value == null) return null;
        if (value instanceof LocalDate ld) return ld;
        String text = String.valueOf(value).trim();
        return LocalDate.parse(text.length() > 10 ? text.substring(0, 10) : text);
    }

    private static LocalTime toLocalTime(Object value) {
        if (value == null) return null;
        if (value instanceof LocalTime lt) return lt;
        return LocalTime.parse(String.valueOf(value).trim());
    }

    private static Object toTimestamp(Object value) {
        if (value == null) return null;
        if (value instanceof OffsetDateTime || value instanceof Instant) return value;
        String text = String.valueOf(value).trim();
        try {
            return OffsetDateTime.parse(text);
        } catch (DateTimeParseException ignored) {
            try {
                return Instant.parse(text);
            } catch (DateTimeParseException ignoredAgain) {
                return LocalDate.parse(text);
            }
        }
    }

    private static BigDecimal toBigDecimal(Object value) {
        if (value == null) return null;
        if (value instanceof BigDecimal bd) return bd;
        if (value instanceof Number n) return BigDecimal.valueOf(n.doubleValue());
        return new BigDecimal(String.valueOf(value).trim());
    }

    private static int toInt(Object value) {
        if (value instanceof Number n) return n.intValue();
        return Integer.parseInt(String.valueOf(value).trim());
    }

    private static boolean toBool(Object value) {
        if (value instanceof Boolean b) return b;
        return Boolean.parseBoolean(String.valueOf(value).trim());
    }
}
