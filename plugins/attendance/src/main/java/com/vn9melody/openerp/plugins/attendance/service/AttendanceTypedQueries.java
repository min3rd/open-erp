package com.vn9melody.openerp.plugins.attendance.service;

import com.vn9melody.openerp.plugins.attendance.data.TypedStatement;
import com.vn9melody.openerp.plugins.attendance.entity.*;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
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
public final class AttendanceTypedQueries {

    // --- Own-schema column lists ---
    private static final String SHIFT_COLS =
            "t.id, t.code, t.name, t.startTime, t.endTime, t.graceInMinutes, "
            + "t.graceOutMinutes, t.breakMinutes, t.otGraceMinutes, t.minOtMinutes, "
            + "t.workingMinutes, t.isActive, t.updatedAt";
    private static final String ASSIGNMENT_COLS =
            "t.id, t.employeeId, t.workDate, t.shiftDefinitionId, t.source, t.reason";
    private static final String LOG_EMP_COLS =
            "t.id, t.employeeId, t.eventType, t.occurredAt, t.workDate, t.source, t.deviceId, t.meta";
    private static final String LOG_LIST_COLS =
            "t.id, t.employeeId, t.eventType, t.occurredAt, t.workDate, t.source, t.deviceId, "
            + "t.meta, t.deletedAt, t.deletedBy, t.deletedReason";
    private static final String REC_DATE_COLS =
            "t.id, t.employeeId, t.workDate, t.shiftDefinitionId, t.shiftNameSnapshot, t.status, "
            + "t.effectiveIn, t.effectiveOut, t.workedMinutes, t.lateMinutes, t.earlyLeaveMinutes, "
            + "t.otMinutes, t.calcVersion, t.isOverride, t.needsReview";
    private static final String REC_REVIEW_COLS =
            "t.id, t.employeeId, t.workDate, t.status, t.needsReview, t.reviewNote, t.updatedAt";
    private static final String REC_FULL_COLS =
            "t.id, t.employeeId, t.workDate, t.shiftDefinitionId, t.shiftNameSnapshot, t.status, "
            + "t.effectiveIn, t.effectiveOut, t.workedMinutes, t.lateMinutes, t.earlyLeaveMinutes, "
            + "t.otMinutes, t.calcVersion, t.isOverride, t.overrideReason, t.overrideBy, "
            + "t.needsReview, t.reviewNote, t.timesheetId, t.lockVersion, t.createdAt, t.updatedAt";
    private static final String DEVICE_LIST_COLS =
            "t.id, t.name, t.deviceType, t.branchId, t.deviceCode, t.isActive, t.lockedUntil, "
            + "t.secretRotatedAt, t.createdAt, t.updatedAt, t.publicToken";
    private static final String DEVICE_CODE_COLS =
            "t.id, t.name, t.deviceType, t.branchId, t.deviceCode, t.pinHash, t.ingestSecretHash, "
            + "t.isActive, t.lockedUntil, t.secretRotatedAt";
    private static final String SETTINGS_COLS =
            "t.id, t.hangingThresholdHours, t.geofenceRadiusM, t.defaultShiftDefinitionId, "
            + "t.mobileRequireGps, t.kioskEnabled, t.pushEnabled, t.workWeek, t.timezone";
    private static final String EMP_REF_COLS =
            "t.id, t.employeeId, t.employeeCode, t.fullName, t.userId, t.primaryBranchId, "
            + "t.primaryDepartmentId, t.managerEmployeeId, t.employmentStatus";
    private static final String EMP_REF_CODE_COLS =
            EMP_REF_COLS + ", t.kioskPinHash";
    private static final String TIMESHEET_FULL_COLS =
            "t.id, t.periodYear, t.periodMonth, t.scopeType, t.scopeId, t.wageCalcMode, t.step, "
            + "t.lockedAt, t.lockedBy, t.unlockedAt, t.unlockedBy, t.unlockReason, t.snapshot, "
            + "t.createdBy, t.createdAt, t.updatedAt";
    private static final String TIMESHEET_PERIOD_COLS =
            "t.id, t.periodYear, t.periodMonth, t.scopeType, t.scopeId, t.wageCalcMode, t.step, "
            + "t.lockedAt, t.lockedBy";
    private static final String CONFIRMATION_COLS =
            "t.id, t.timesheetId, t.employeeId, t.status, t.comment, t.sentAt, t.actedAt, t.actedBy";
    private static final String EXPORT_TPL_COLS =
            "t.id, t.name, t.columns, t.isDefault, t.createdAt, t.updatedAt";
    private static final String REQ_TYPE_COLS =
            "t.id, t.code, t.name, t.isSystem, t.isActive, t.formRef, t.workflowDefinitionKey, "
            + "t.statusMapping, t.windowDays, t.sortOrder, t.createdAt, t.updatedAt";
    private static final String REQUEST_COLS =
            "t.id, t.requestTypeId, t.code, t.subjectEmployeeId, t.submittedByUserId, "
            + "t.formVersion, t.response, t.status, t.workflowInstanceId, t.approvalMode, "
            + "t.fallbackApproverEmployeeId, t.fallbackComment, t.affectedWindow, "
            + "t.mappingStatus, t.mappingError, t.createdAt, t.updatedAt";
    private static final String LEAVE_TYPE_COLS =
            "t.id, t.code, t.name, t.paid, t.countsAsWork, t.deductBalance, t.allowNegative, "
            + "t.carryOverMaxDays, t.validityMonths, t.defaultAnnualGrant, t.isActive, "
            + "t.createdAt, t.updatedAt";
    private static final String LEAVE_LEDGER_COLS =
            "t.id, t.employeeId, t.leaveTypeId, t.entryType, t.days, t.validUntil, "
            + "t.sourceRequestId, t.source, t.note, t.createdBy, t.createdAt";
    private static final String LEAVE_BALANCE_COLS =
            "t.id, t.employeeId, t.leaveTypeId, t.granted, t.used, t.remaining, t.expiring, t.recomputedAt";
    private static final String OT_WINDOW_COLS =
            "t.id, t.employeeId, t.requestId, t.workDate, t.startAt, t.endAt, t.status, t.createdAt";
    private static final String AUDIT_COLS =
            "t.id, t.actorUserId, t.action, t.entityType, t.entityId, t.detail, t.createdAt";

    // --- Cross-plugin contract view allowlisted columns (CONF 1.3 A2 / DES-DB 0.12 §7.4) ---
    private static final String EMP_IDENTITY_VIEW_COLS =
            "t.employeeId, t.employeeCode, t.fullName, t.userId, t.status, "
            + "t.employee_type, t.exitDate, t.updatedAt";
    private static final String EMP_ASSIGNMENT_VIEW_COLS =
            "t.id, t.employeeId, t.branchId, t.department_id, t.job_title, t.managerEmployeeId, "
            + "t.is_primary, t.valid_from, t.valid_to, t.status, t.updatedAt";
    private static final String ORG_BRANCH_VIEW_COLS =
            "t.id, t.code, t.name, t.phone, t.address, t.isDefault, t.status, t.createdAt, t.updatedAt";
    private static final String ORG_DEPARTMENT_VIEW_COLS =
            "t.id, t.branchId, t.parent_id, t.code, t.name, t.manager_user_id, t.status, "
            + "t.createdAt, t.updatedAt";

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

    private AttendanceTypedQueries() {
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
     * {@code TypedStatement} is {@code null}.
     */
    public static TypedStatement build(String queryId, Map<String, ?> params, TenantContext context) {
        UUID tenantId = context != null ? context.tenantId() : null;
        return tenantId != null ? build(queryId, params, tenantId) : null;
    }

    public static TypedStatement build(String queryId, Map<String, ?> rawParams, UUID tenantId) {
        Objects.requireNonNull(tenantId, "tenantId is required");
        Map<String, ?> params = rawParams == null ? Map.of() : rawParams;
        return switch (queryId) {
            // --- SHIFTS & ASSIGNMENTS ---
            case "attendance.shift.list" -> shiftList(params, tenantId);
            case "attendance.shift.insert" -> insert(
                    AttendanceShiftDefinitionsEntity.class,
                    List.of(
                            new FieldSpec("code", "code", ValueKind.PLAIN, false, false),
                            new FieldSpec("name", "name", ValueKind.PLAIN, false, false),
                            new FieldSpec("startTime", "start_time", ValueKind.TIME, false, false),
                            new FieldSpec("endTime", "end_time", ValueKind.TIME, false, false),
                            new FieldSpec("graceInMinutes", "grace_in_minutes", ValueKind.INT, true, false),
                            new FieldSpec("graceOutMinutes", "grace_out_minutes", ValueKind.INT, true, false),
                            new FieldSpec("breakMinutes", "break_minutes", ValueKind.INT, true, false),
                            new FieldSpec("otGraceMinutes", "ot_grace_minutes", ValueKind.INT, true, false),
                            new FieldSpec("minOtMinutes", "min_ot_minutes", ValueKind.INT, true, false),
                            new FieldSpec("workingMinutes", "working_minutes", ValueKind.INT, false, false),
                            new FieldSpec("isActive", "is_active", ValueKind.BOOL, true, false)),
                    "id, code, name, start_time, end_time, working_minutes",
                    params, tenantId);
            case "attendance.assignment.list_by_date" -> pagedList(
                    AttendanceShiftAssignmentsEntity.class, ASSIGNMENT_COLS,
                    List.of("t.tenantId = ?", "t.workDate = ?"),
                    List.of(tenantId, requireDate(params, "work_date")),
                    "t.id ASC", params, 200, 500);
            case "attendance.assignment.insert" -> insert(
                    AttendanceShiftAssignmentsEntity.class,
                    List.of(
                            new FieldSpec("employeeId", "employee_id", ValueKind.UUID, false, false),
                            new FieldSpec("workDate", "work_date", ValueKind.DATE, false, false),
                            new FieldSpec("shiftDefinitionId", "shift_definition_id", ValueKind.UUID, true, true),
                            new FieldSpec("source", "source", ValueKind.PLAIN, false, false),
                            new FieldSpec("reason", "reason", ValueKind.PLAIN, true, true),
                            new FieldSpec("createdBy", "created_by", ValueKind.UUID, true, true)),
                    "id, employee_id, work_date, shift_definition_id, source",
                    params, tenantId);

            // --- LOGS ---
            case "attendance.log.insert" -> insert(
                    AttendanceLogsEntity.class,
                    List.of(
                            new FieldSpec("employeeId", "employee_id", ValueKind.UUID, false, false),
                            new FieldSpec("eventType", "event_type", ValueKind.PLAIN, false, false),
                            new FieldSpec("occurredAt", "occurred_at", ValueKind.TIMESTAMPTZ, false, false),
                            new FieldSpec("workDate", "work_date", ValueKind.DATE, false, false),
                            new FieldSpec("source", "source", ValueKind.PLAIN, false, false),
                            new FieldSpec("deviceId", "device_id", ValueKind.UUID, true, true),
                            new FieldSpec("meta", "meta", ValueKind.JSONB, true, true)),
                    "id, employee_id, event_type, occurred_at, work_date, source",
                    params, tenantId);
            case "attendance.log.list_by_employee" -> logListByEmployee(params, tenantId);
            case "attendance.log.list" -> logList(params, tenantId);
            case "attendance.log.soft_delete" -> update(
                    AttendanceLogsEntity.class,
                    List.of(
                            new FieldSpec("deletedBy", "deleted_by", ValueKind.UUID, false, false),
                            new FieldSpec("deletedReason", "deleted_reason", ValueKind.PLAIN, false, false),
                            new FieldSpec("deletedAt", "deleted_at", ValueKind.TIMESTAMPTZ, false, false)),
                    List.of("t.tenantId = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    "id, deleted_at", params);

            // --- DAILY RECORDS ---
            case "attendance.record.list_by_date" -> pagedList(
                    AttendanceRecordsEntity.class, REC_DATE_COLS,
                    List.of("t.tenantId = ?", "t.workDate = ?"),
                    List.of(tenantId, requireDate(params, "work_date")),
                    "t.id ASC", params, 200, 500);
            case "attendance.record.upsert" -> recordUpsert(params, tenantId);
            case "attendance.record.recalc_update" -> update(
                    AttendanceRecordsEntity.class,
                    List.of(
                            new FieldSpec("shiftDefinitionId", "shift_definition_id", ValueKind.UUID, true, true),
                            new FieldSpec("shiftNameSnapshot", "shift_name_snapshot", ValueKind.PLAIN, true, true),
                            new FieldSpec("status", "status", ValueKind.PLAIN, false, false),
                            new FieldSpec("effectiveIn", "effective_in", ValueKind.TIMESTAMPTZ, true, true),
                            new FieldSpec("effectiveOut", "effective_out", ValueKind.TIMESTAMPTZ, true, true),
                            new FieldSpec("workedMinutes", "worked_minutes", ValueKind.INT, true, false),
                            new FieldSpec("lateMinutes", "late_minutes", ValueKind.INT, true, false),
                            new FieldSpec("earlyLeaveMinutes", "early_leave_minutes", ValueKind.INT, true, false),
                            new FieldSpec("otMinutes", "ot_minutes", ValueKind.INT, true, false),
                            new FieldSpec("calcVersion", "calc_version", ValueKind.INT, true, false),
                            new FieldSpec("needsReview", "needs_review", ValueKind.BOOL, true, false),
                            new FieldSpec("reviewNote", "review_note", ValueKind.PLAIN, true, true),
                            new FieldSpec("updatedAt", "updated_at", ValueKind.TIMESTAMPTZ, false, false)),
                    List.of("t.tenantId = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    "id, employee_id, work_date, status, worked_minutes", params);
            case "attendance.record.list_review" -> pagedList(
                    AttendanceRecordsEntity.class, REC_REVIEW_COLS,
                    List.of("t.tenantId = ?", "t.needsReview = ?"),
                    List.of(tenantId, toBool(requireParam(params, "needs_review"))),
                    "t.workDate DESC", params, 50, 200);
            case "attendance.record.list_range" -> recordListRange(params, tenantId);
            case "attendance.record.get_by_id" -> singleRow(
                    AttendanceRecordsEntity.class, REC_FULL_COLS,
                    List.of("t.tenantId = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")));
            case "attendance.record.update_by_timesheet" -> update(
                    AttendanceRecordsEntity.class,
                    List.of(
                            new FieldSpec("status", "status", ValueKind.PLAIN, true, false),
                            new FieldSpec("workedMinutes", "worked_minutes", ValueKind.INT, true, false),
                            new FieldSpec("isOverride", "is_override", ValueKind.BOOL, true, false),
                            new FieldSpec("overrideReason", "override_reason", ValueKind.PLAIN, true, false),
                            new FieldSpec("overrideBy", "override_by", ValueKind.UUID, true, false),
                            new FieldSpec("updatedAt", "updated_at", ValueKind.TIMESTAMPTZ, false, false)),
                    List.of("t.tenantId = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    "id, status, worked_minutes, is_override", params);
            case "attendance.record.lock_by_id" -> update(
                    AttendanceRecordsEntity.class,
                    List.of(
                            new FieldSpec("timesheetId", "timesheet_id", ValueKind.UUID, true, true),
                            new FieldSpec("updatedAt", "updated_at", ValueKind.TIMESTAMPTZ, false, false)),
                    List.of("t.tenantId = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    "id, timesheet_id", params);

            // --- DEVICES & SETTINGS & EMPLOYEE REFS & OUTBOX ---
            case "attendance.device.list" -> deviceList(params, tenantId);
            case "attendance.device.get_by_code" -> singleRow(
                    AttendanceDevicesEntity.class, DEVICE_CODE_COLS,
                    List.of("t.tenantId = ?", "t.deviceCode = ?"),
                    List.of(tenantId, requireParam(params, "device_code")));
            case "attendance.device.insert" -> insert(
                    AttendanceDevicesEntity.class,
                    List.of(
                            new FieldSpec("name", "name", ValueKind.PLAIN, false, false),
                            new FieldSpec("deviceType", "device_type", ValueKind.PLAIN, false, false),
                            new FieldSpec("branchId", "branch_id", ValueKind.UUID, true, true),
                            new FieldSpec("deviceCode", "device_code", ValueKind.PLAIN, false, false),
                            new FieldSpec("pinHash", "pin_hash", ValueKind.PLAIN, true, true),
                            new FieldSpec("ingestSecretHash", "ingest_secret_hash", ValueKind.PLAIN, true, true),
                            new FieldSpec("isActive", "is_active", ValueKind.BOOL, true, false),
                            new FieldSpec("publicToken", "public_token", ValueKind.PLAIN, true, true)),
                    "id, name, device_type, device_code", params, tenantId);
            case "attendance.device.update" -> update(
                    AttendanceDevicesEntity.class,
                    List.of(
                            new FieldSpec("name", "name", ValueKind.PLAIN, true, false),
                            new FieldSpec("branchId", "branch_id", ValueKind.UUID, true, true),
                            new FieldSpec("isActive", "is_active", ValueKind.BOOL, true, false),
                            new FieldSpec("pinHash", "pin_hash", ValueKind.PLAIN, true, false),
                            new FieldSpec("publicToken", "public_token", ValueKind.PLAIN, true, true),
                            new FieldSpec("ingestSecretHash", "ingest_secret_hash", ValueKind.PLAIN, true, true),
                            new FieldSpec("secretRotatedAt", "secret_rotated_at", ValueKind.TIMESTAMPTZ, true, true)),
                    List.of("t.tenantId = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    "id, name, device_code, is_active", params);
            case "attendance.device.lock" -> update(
                    AttendanceDevicesEntity.class,
                    List.of(new FieldSpec("lockedUntil", "locked_until", ValueKind.TIMESTAMPTZ, false, false)),
                    List.of("t.tenantId = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    "id, locked_until", params);
            case "attendance.device.set_public_token" -> update(
                    AttendanceDevicesEntity.class,
                    List.of(
                            new FieldSpec("publicToken", "public_token", ValueKind.PLAIN, false, false),
                            new FieldSpec("ingestSecretHash", "ingest_secret_hash", ValueKind.PLAIN, false, false),
                            new FieldSpec("secretRotatedAt", "secret_rotated_at", ValueKind.TIMESTAMPTZ, false, false)),
                    List.of("t.tenantId = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    "id, device_code, public_token", params);
            case "attendance.settings.get" -> singleRow(
                    AttendanceSettingsEntity.class, SETTINGS_COLS,
                    List.of("t.tenantId = ?"), List.of(tenantId));
            case "attendance.employee_ref.get_by_id" -> singleRow(
                    AttendanceEmployeeRefsEntity.class, EMP_REF_COLS,
                    List.of("t.tenantId = ?", "t.employeeId = ?"),
                    List.of(tenantId, requireUuid(params, "employee_id")));
            case "attendance.employee_ref.get_by_code" -> singleRow(
                    AttendanceEmployeeRefsEntity.class, EMP_REF_CODE_COLS,
                    List.of("t.tenantId = ?", "t.employeeCode = ?"),
                    List.of(tenantId, requireParam(params, "employee_code")));
            case "attendance.employee_ref.get_by_user_id" -> singleRow(
                    AttendanceEmployeeRefsEntity.class, EMP_REF_COLS,
                    List.of("t.tenantId = ?", "t.userId = ?"),
                    List.of(tenantId, requireUuid(params, "user_id")));
            case "attendance.employee_ref.list_all" -> pagedList(
                    AttendanceEmployeeRefsEntity.class, EMP_REF_COLS,
                    List.of("t.tenantId = ?"), List.of(tenantId),
                    "t.employeeCode ASC", params, 200, 500);
            case "attendance.employee_ref.set_kiosk_pin" -> update(
                    AttendanceEmployeeRefsEntity.class,
                    List.of(
                            new FieldSpec("kioskPinHash", "kiosk_pin_hash", ValueKind.PLAIN, false, false),
                            new FieldSpec("kiosk_pin_updated_at", "kiosk_pin_updated_at", ValueKind.TIMESTAMPTZ, false, false)),
                    List.of("t.tenantId = ?", "t.employeeId = ?"),
                    List.of(tenantId, requireUuid(params, "employee_id")),
                    "id, employee_id", params);
            case "attendance.outbox.insert" -> insert(
                    AttendanceOutboxEntity.class,
                    List.of(
                            new FieldSpec("eventType", "event_type", ValueKind.PLAIN, false, false),
                            new FieldSpec("aggregateId", "aggregate_id", ValueKind.UUID, false, false),
                            new FieldSpec("payload", "payload", ValueKind.JSONB, false, false),
                            new FieldSpec("status", "status", ValueKind.PLAIN, false, false)),
                    "id, event_type, status", params, tenantId);

            // --- TIMESHEETS & CONFIRMATIONS & EXPORT TEMPLATES ---
            case "attendance.timesheet.list" -> timesheetList(params, tenantId);
            case "attendance.timesheet.get_by_id" -> singleRow(
                    AttendanceTimesheetsEntity.class, TIMESHEET_FULL_COLS,
                    List.of("t.tenantId = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")));
            case "attendance.timesheet.get_by_period" -> singleRow(
                    AttendanceTimesheetsEntity.class, TIMESHEET_PERIOD_COLS,
                    List.of("t.tenantId = ?", "t.scopeType = ?", "t.periodYear = ?", "t.periodMonth = ?"),
                    List.of(tenantId, requireParam(params, "scope_type"),
                            toInt(requireParam(params, "period_year")),
                            toInt(requireParam(params, "period_month"))));
            case "attendance.timesheet.insert" -> insert(
                    AttendanceTimesheetsEntity.class,
                    List.of(
                            new FieldSpec("periodYear", "period_year", ValueKind.INT, false, false),
                            new FieldSpec("periodMonth", "period_month", ValueKind.INT, false, false),
                            new FieldSpec("scopeType", "scope_type", ValueKind.PLAIN, false, false),
                            new FieldSpec("scopeId", "scope_id", ValueKind.UUID, true, true),
                            new FieldSpec("wageCalcMode", "wage_calc_mode", ValueKind.PLAIN, false, false),
                            new FieldSpec("step", "step", ValueKind.PLAIN, false, false),
                            new FieldSpec("createdBy", "created_by", ValueKind.UUID, true, true)),
                    "id, period_year, period_month, scope_type, scope_id, step",
                    params, tenantId);
            case "attendance.timesheet.update_step" -> update(
                    AttendanceTimesheetsEntity.class,
                    List.of(
                            new FieldSpec("step", "step", ValueKind.PLAIN, false, false),
                            new FieldSpec("snapshot", "snapshot", ValueKind.JSONB, true, true),
                            new FieldSpec("updatedAt", "updated_at", ValueKind.TIMESTAMPTZ, false, false)),
                    List.of("t.tenantId = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    "id, step, updated_at", params);
            case "attendance.timesheet.lock" -> update(
                    AttendanceTimesheetsEntity.class,
                    List.of(
                            new FieldSpec("lockedAt", "locked_at", ValueKind.TIMESTAMPTZ, false, false),
                            new FieldSpec("lockedBy", "locked_by", ValueKind.UUID, false, false),
                            new FieldSpec("updatedAt", "updated_at", ValueKind.TIMESTAMPTZ, false, false)),
                    List.of("t.tenantId = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    "id, locked_at, locked_by", params);
            case "attendance.timesheet.unlock" -> update(
                    AttendanceTimesheetsEntity.class,
                    List.of(
                            new FieldSpec("lockedAt", "locked_at", ValueKind.TIMESTAMPTZ, false, true),
                            new FieldSpec("lockedBy", "locked_by", ValueKind.UUID, false, true),
                            new FieldSpec("unlockedAt", "unlocked_at", ValueKind.TIMESTAMPTZ, false, false),
                            new FieldSpec("unlockedBy", "unlocked_by", ValueKind.UUID, false, false),
                            new FieldSpec("unlockReason", "unlock_reason", ValueKind.PLAIN, false, false),
                            new FieldSpec("updatedAt", "updated_at", ValueKind.TIMESTAMPTZ, false, false)),
                    List.of("t.tenantId = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    "id, unlocked_at, unlock_reason", params);
            case "attendance.confirmation.list" -> confirmationList(params, tenantId);
            case "attendance.confirmation.get_by_id" -> singleRow(
                    AttendanceTimesheetConfirmationsEntity.class, CONFIRMATION_COLS,
                    List.of("t.tenantId = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")));
            case "attendance.confirmation.insert" -> insert(
                    AttendanceTimesheetConfirmationsEntity.class,
                    List.of(
                            new FieldSpec("timesheetId", "timesheet_id", ValueKind.UUID, false, false),
                            new FieldSpec("employeeId", "employee_id", ValueKind.UUID, false, false),
                            new FieldSpec("status", "status", ValueKind.PLAIN, false, false)),
                    "id, timesheet_id, employee_id, status", params, tenantId);
            case "attendance.confirmation.update" -> update(
                    AttendanceTimesheetConfirmationsEntity.class,
                    List.of(
                            new FieldSpec("status", "status", ValueKind.PLAIN, false, false),
                            new FieldSpec("comment", "comment", ValueKind.PLAIN, true, true),
                            new FieldSpec("actedAt", "acted_at", ValueKind.TIMESTAMPTZ, false, false),
                            new FieldSpec("actedBy", "acted_by", ValueKind.UUID, false, false)),
                    List.of("t.tenantId = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    "id, status, acted_at", params);
            case "attendance.export_template.list" -> pagedList(
                    AttendanceExportTemplatesEntity.class, EXPORT_TPL_COLS,
                    List.of("t.tenantId = ?"), List.of(tenantId),
                    "t.createdAt DESC", params, 50, 100);
            case "attendance.export_template.get_by_id" -> singleRow(
                    AttendanceExportTemplatesEntity.class, EXPORT_TPL_COLS,
                    List.of("t.tenantId = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")));
            case "attendance.export_template.insert" -> insert(
                    AttendanceExportTemplatesEntity.class,
                    List.of(
                            new FieldSpec("name", "name", ValueKind.PLAIN, false, false),
                            new FieldSpec("columns", "columns", ValueKind.JSONB, false, false),
                            new FieldSpec("isDefault", "is_default", ValueKind.BOOL, true, false)),
                    "id, name, is_default", params, tenantId);
            case "attendance.export_template.update" -> update(
                    AttendanceExportTemplatesEntity.class,
                    List.of(
                            new FieldSpec("name", "name", ValueKind.PLAIN, true, false),
                            new FieldSpec("columns", "columns", ValueKind.JSONB, true, false),
                            new FieldSpec("isDefault", "is_default", ValueKind.BOOL, true, false),
                            new FieldSpec("updatedAt", "updated_at", ValueKind.TIMESTAMPTZ, false, false)),
                    List.of("t.tenantId = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    "id, name, is_default, updated_at", params);
            case "attendance.export_template.delete" -> TypedStatement.bulk("DELETE FROM AttendanceExportTemplatesEntity t WHERE t.tenantId = :tid AND t.id = :id", Map.of("tid", tenantId, "id", requireUuid(params, "id")));

            // --- REQUEST TYPES & REQUESTS ---
            case "attendance.request_type.list" -> requestTypeList(params, tenantId);
            case "attendance.request_type.get_by_id" -> singleRow(
                    AttendanceRequestTypesEntity.class, REQ_TYPE_COLS,
                    List.of("t.tenantId = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")));
            case "attendance.request_type.get_by_code" -> singleRow(
                    AttendanceRequestTypesEntity.class, REQ_TYPE_COLS,
                    List.of("t.tenantId = ?", "t.code = ?"),
                    List.of(tenantId, requireParam(params, "code")));
            case "attendance.request_type.insert" -> insert(
                    AttendanceRequestTypesEntity.class,
                    List.of(
                            new FieldSpec("code", "code", ValueKind.PLAIN, false, false),
                            new FieldSpec("name", "name", ValueKind.PLAIN, false, false),
                            new FieldSpec("isSystem", "is_system", ValueKind.BOOL, true, false),
                            new FieldSpec("isActive", "is_active", ValueKind.BOOL, true, false),
                            new FieldSpec("formRef", "form_ref", ValueKind.JSONB, true, true),
                            new FieldSpec("workflowDefinitionKey", "workflow_definition_key", ValueKind.PLAIN, true, true),
                            new FieldSpec("statusMapping", "status_mapping", ValueKind.JSONB, true, true),
                            new FieldSpec("windowDays", "window_days", ValueKind.INT, true, false),
                            new FieldSpec("sortOrder", "sort_order", ValueKind.INT, true, false)),
                    "id, code, name, is_system, is_active", params, tenantId);
            case "attendance.request_type.update" -> update(
                    AttendanceRequestTypesEntity.class,
                    List.of(
                            new FieldSpec("name", "name", ValueKind.PLAIN, true, false),
                            new FieldSpec("isActive", "is_active", ValueKind.BOOL, true, false),
                            new FieldSpec("formRef", "form_ref", ValueKind.JSONB, true, true),
                            new FieldSpec("workflowDefinitionKey", "workflow_definition_key", ValueKind.PLAIN, true, true),
                            new FieldSpec("statusMapping", "status_mapping", ValueKind.JSONB, true, true),
                            new FieldSpec("windowDays", "window_days", ValueKind.INT, true, false),
                            new FieldSpec("sortOrder", "sort_order", ValueKind.INT, true, false),
                            new FieldSpec("updatedAt", "updated_at", ValueKind.TIMESTAMPTZ, false, false)),
                    List.of("t.tenantId = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    "id, code, name, is_active", params);
            case "attendance.request_type.delete" -> TypedStatement.bulk("DELETE FROM AttendanceRequestTypesEntity t WHERE t.tenantId = :tid AND t.id = :id", Map.of("tid", tenantId, "id", requireUuid(params, "id")));
            case "attendance.request.list" -> requestList(params, tenantId);
            case "attendance.request.get_by_id" -> singleRow(
                    AttendanceRequestsEntity.class, REQUEST_COLS,
                    List.of("t.tenantId = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")));
            case "attendance.request.insert" -> insert(
                    AttendanceRequestsEntity.class,
                    List.of(
                            new FieldSpec("requestTypeId", "request_type_id", ValueKind.UUID, false, false),
                            new FieldSpec("code", "code", ValueKind.PLAIN, false, false),
                            new FieldSpec("subjectEmployeeId", "subject_employee_id", ValueKind.UUID, false, false),
                            new FieldSpec("submittedByUserId", "submitted_by_user_id", ValueKind.UUID, false, false),
                            new FieldSpec("formVersion", "form_version", ValueKind.INT, true, false),
                            new FieldSpec("response", "response", ValueKind.JSONB, false, false),
                            new FieldSpec("status", "status", ValueKind.PLAIN, false, false),
                            new FieldSpec("workflowInstanceId", "workflow_instance_id", ValueKind.UUID, true, true),
                            new FieldSpec("approvalMode", "approval_mode", ValueKind.PLAIN, false, false),
                            new FieldSpec("fallbackApproverEmployeeId", "fallback_approver_employee_id", ValueKind.UUID, true, true),
                            new FieldSpec("affectedWindow", "affected_window", ValueKind.JSONB, true, true),
                            new FieldSpec("mappingStatus", "mapping_status", ValueKind.PLAIN, false, false)),
                    "id, code, status", params, tenantId);
            case "attendance.request.update_status" -> update(
                    AttendanceRequestsEntity.class,
                    List.of(
                            new FieldSpec("status", "status", ValueKind.PLAIN, true, false),
                            new FieldSpec("workflowInstanceId", "workflow_instance_id", ValueKind.UUID, true, true),
                            new FieldSpec("fallbackApproverEmployeeId", "fallback_approver_employee_id", ValueKind.UUID, true, true),
                            new FieldSpec("fallbackComment", "fallback_comment", ValueKind.PLAIN, true, true),
                            new FieldSpec("mappingStatus", "mapping_status", ValueKind.PLAIN, true, false),
                            new FieldSpec("mappingError", "mapping_error", ValueKind.PLAIN, true, true),
                            new FieldSpec("updatedAt", "updated_at", ValueKind.TIMESTAMPTZ, false, false)),
                    List.of("t.tenantId = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    "id, code, status, mapping_status", params);

            // --- LEAVE TYPES, LEDGER & BALANCES ---
            case "attendance.leave_type.list" -> leaveTypeList(params, tenantId);
            case "attendance.leave_type.get_by_id" -> singleRow(
                    AttendanceLeaveTypesEntity.class, LEAVE_TYPE_COLS,
                    List.of("t.tenantId = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")));
            case "attendance.leave_type.get_by_code" -> singleRow(
                    AttendanceLeaveTypesEntity.class, LEAVE_TYPE_COLS,
                    List.of("t.tenantId = ?", "t.code = ?"),
                    List.of(tenantId, requireParam(params, "code")));
            case "attendance.leave_type.insert" -> insert(
                    AttendanceLeaveTypesEntity.class,
                    List.of(
                            new FieldSpec("code", "code", ValueKind.PLAIN, false, false),
                            new FieldSpec("name", "name", ValueKind.PLAIN, false, false),
                            new FieldSpec("paid", "paid", ValueKind.BOOL, true, false),
                            new FieldSpec("countsAsWork", "counts_as_work", ValueKind.BOOL, true, false),
                            new FieldSpec("deductBalance", "deduct_balance", ValueKind.BOOL, true, false),
                            new FieldSpec("allowNegative", "allow_negative", ValueKind.BOOL, true, false),
                            new FieldSpec("carryOverMaxDays", "carry_over_max_days", ValueKind.INT, true, false),
                            new FieldSpec("validityMonths", "validity_months", ValueKind.INT, true, true),
                            new FieldSpec("defaultAnnualGrant", "default_annual_grant", ValueKind.NUMERIC, true, true),
                            new FieldSpec("isActive", "is_active", ValueKind.BOOL, true, false)),
                    "id, code, name, is_active", params, tenantId);
            case "attendance.leave_type.update" -> update(
                    AttendanceLeaveTypesEntity.class,
                    List.of(
                            new FieldSpec("name", "name", ValueKind.PLAIN, true, false),
                            new FieldSpec("paid", "paid", ValueKind.BOOL, true, false),
                            new FieldSpec("countsAsWork", "counts_as_work", ValueKind.BOOL, true, false),
                            new FieldSpec("deductBalance", "deduct_balance", ValueKind.BOOL, true, false),
                            new FieldSpec("allowNegative", "allow_negative", ValueKind.BOOL, true, false),
                            new FieldSpec("carryOverMaxDays", "carry_over_max_days", ValueKind.INT, true, false),
                            new FieldSpec("validityMonths", "validity_months", ValueKind.INT, true, true),
                            new FieldSpec("defaultAnnualGrant", "default_annual_grant", ValueKind.NUMERIC, true, true),
                            new FieldSpec("isActive", "is_active", ValueKind.BOOL, true, false),
                            new FieldSpec("updatedAt", "updated_at", ValueKind.TIMESTAMPTZ, false, false)),
                    List.of("t.tenantId = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    "id, code, name, is_active", params);
            case "attendance.leave_type.delete" -> TypedStatement.bulk("DELETE FROM AttendanceLeaveTypesEntity t WHERE t.tenantId = :tid AND t.id = :id", Map.of("tid", tenantId, "id", requireUuid(params, "id")));
            case "attendance.leave_ledger.list" -> leaveLedgerList(params, tenantId);
            case "attendance.leave_ledger.insert" -> insert(
                    AttendanceLeaveLedgerEntity.class,
                    List.of(
                            new FieldSpec("employeeId", "employee_id", ValueKind.UUID, false, false),
                            new FieldSpec("leaveTypeId", "leave_type_id", ValueKind.UUID, false, false),
                            new FieldSpec("entryType", "entry_type", ValueKind.PLAIN, false, false),
                            new FieldSpec("days", "days", ValueKind.NUMERIC, false, false),
                            new FieldSpec("validUntil", "valid_until", ValueKind.DATE, true, true),
                            new FieldSpec("sourceRequestId", "source_request_id", ValueKind.UUID, true, true),
                            new FieldSpec("source", "source", ValueKind.PLAIN, true, false),
                            new FieldSpec("note", "note", ValueKind.PLAIN, true, true),
                            new FieldSpec("createdBy", "created_by", ValueKind.UUID, true, true)),
                    "id, employee_id, leave_type_id, entry_type, days", params, tenantId);
            case "attendance.leave_balance.get" -> singleRow(
                    AttendanceLeaveBalancesEntity.class, LEAVE_BALANCE_COLS,
                    List.of("t.tenantId = ?", "t.employeeId = ?", "t.leaveTypeId = ?"),
                    List.of(tenantId, requireUuid(params, "employee_id"), requireUuid(params, "leave_type_id")));
            case "attendance.leave_balance.list" -> leaveBalanceList(params, tenantId);
            case "attendance.leave_balance.upsert" -> leaveBalanceUpsert(params, tenantId);

            // --- OT WINDOWS & AUDIT LOGS ---
            case "attendance.ot_window.insert" -> insert(
                    AttendanceOtWindowsEntity.class,
                    List.of(
                            new FieldSpec("employeeId", "employee_id", ValueKind.UUID, false, false),
                            new FieldSpec("requestId", "request_id", ValueKind.UUID, true, true),
                            new FieldSpec("workDate", "work_date", ValueKind.DATE, false, false),
                            new FieldSpec("startAt", "start_at", ValueKind.TIMESTAMPTZ, false, false),
                            new FieldSpec("endAt", "end_at", ValueKind.TIMESTAMPTZ, false, false),
                            new FieldSpec("status", "status", ValueKind.PLAIN, false, false)),
                    "id, employee_id, work_date, status", params, tenantId);
            case "attendance.ot_window.list" -> otWindowList(params, tenantId);
            case "attendance.audit.insert" -> insert(
                    AttendanceAuditLogsEntity.class,
                    List.of(
                            new FieldSpec("actorUserId", "actor_user_id", ValueKind.UUID, true, true),
                            new FieldSpec("action", "action", ValueKind.PLAIN, false, false),
                            new FieldSpec("entityType", "entity_type", ValueKind.PLAIN, true, true),
                            new FieldSpec("entityId", "entity_id", ValueKind.UUID, true, true),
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

    private static TypedStatement shiftList(Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        where.add("t.tenantId = ?");
        args.add(tenantId);
        if (params.get("is_active") != null) {
            where.add("t.isActive = ?");
            args.add(toBool(params.get("is_active")));
        }
        return pagedList(AttendanceShiftDefinitionsEntity.class, SHIFT_COLS, where, args,
                "t.code ASC", params, 50, 100);
    }

    private static TypedStatement logListByEmployee(Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        where.add("t.tenantId = ?");
        args.add(tenantId);
        where.add("t.employeeId = ?");
        args.add(requireUuid(params, "employee_id"));
        if (hasText(params.get("from"))) {
            where.add("t.workDate >= ?");
            args.add(toLocalDate(params.get("from")));
        }
        if (hasText(params.get("to"))) {
            where.add("t.workDate <= ?");
            args.add(toLocalDate(params.get("to")));
        }
        return pagedList(AttendanceLogsEntity.class, LOG_EMP_COLS, where, args,
                "t.occurredAt ASC", params, 50, 200);
    }

    private static TypedStatement logList(Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        where.add("t.tenantId = ?");
        args.add(tenantId);
        if (hasText(params.get("employee_id"))) {
            where.add("t.employeeId = ?");
            args.add(toUuid(params.get("employee_id")));
        }
        if (hasText(params.get("source"))) {
            where.add("t.source = ?");
            args.add(String.valueOf(params.get("source")));
        }
        if (hasText(params.get("from"))) {
            where.add("t.workDate >= ?");
            args.add(toLocalDate(params.get("from")));
        }
        if (hasText(params.get("to"))) {
            where.add("t.workDate <= ?");
            args.add(toLocalDate(params.get("to")));
        }
        return pagedList(AttendanceLogsEntity.class, LOG_LIST_COLS, where, args,
                "t.occurredAt DESC", params, 50, 200);
    }

    private static TypedStatement recordUpsert(Map<String, ?> params, UUID tenantId) {
        if (params.get("id") != null && params.get("employee_id") == null) {
            return update(
                    AttendanceRecordsEntity.class,
                    List.of(
                            new FieldSpec("status", "status", ValueKind.PLAIN, true, false),
                            new FieldSpec("effectiveIn", "effective_in", ValueKind.TIMESTAMPTZ, true, true),
                            new FieldSpec("effectiveOut", "effective_out", ValueKind.TIMESTAMPTZ, true, true),
                            new FieldSpec("workedMinutes", "worked_minutes", ValueKind.INT, true, false),
                            new FieldSpec("lateMinutes", "late_minutes", ValueKind.INT, true, false),
                            new FieldSpec("earlyLeaveMinutes", "early_leave_minutes", ValueKind.INT, true, false),
                            new FieldSpec("otMinutes", "ot_minutes", ValueKind.INT, true, false),
                            new FieldSpec("isOverride", "is_override", ValueKind.BOOL, true, false),
                            new FieldSpec("overrideReason", "override_reason", ValueKind.PLAIN, true, true),
                            new FieldSpec("overrideBy", "override_by", ValueKind.UUID, true, true),
                            new FieldSpec("needsReview", "needs_review", ValueKind.BOOL, true, false),
                            new FieldSpec("reviewNote", "review_note", ValueKind.PLAIN, true, true)),
                    List.of("t.tenantId = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    "id, employee_id, work_date, status, worked_minutes, ot_minutes", params);
        }
        return insert(
                AttendanceRecordsEntity.class,
                List.of(
                        new FieldSpec("employeeId", "employee_id", ValueKind.UUID, false, false),
                        new FieldSpec("workDate", "work_date", ValueKind.DATE, false, false),
                        new FieldSpec("shiftDefinitionId", "shift_definition_id", ValueKind.UUID, true, true),
                        new FieldSpec("shiftNameSnapshot", "shift_name_snapshot", ValueKind.PLAIN, true, true),
                        new FieldSpec("status", "status", ValueKind.PLAIN, false, false),
                        new FieldSpec("effectiveIn", "effective_in", ValueKind.TIMESTAMPTZ, true, true),
                        new FieldSpec("effectiveOut", "effective_out", ValueKind.TIMESTAMPTZ, true, true),
                        new FieldSpec("workedMinutes", "worked_minutes", ValueKind.INT, true, false),
                        new FieldSpec("lateMinutes", "late_minutes", ValueKind.INT, true, false),
                        new FieldSpec("earlyLeaveMinutes", "early_leave_minutes", ValueKind.INT, true, false),
                        new FieldSpec("otMinutes", "ot_minutes", ValueKind.INT, true, false),
                        new FieldSpec("calcVersion", "calc_version", ValueKind.INT, true, false),
                        new FieldSpec("isOverride", "is_override", ValueKind.BOOL, true, false),
                        new FieldSpec("overrideReason", "override_reason", ValueKind.PLAIN, true, true),
                        new FieldSpec("overrideBy", "override_by", ValueKind.UUID, true, true),
                        new FieldSpec("needsReview", "needs_review", ValueKind.BOOL, true, false),
                        new FieldSpec("reviewNote", "review_note", ValueKind.PLAIN, true, true)),
                "id, employee_id, work_date, status, worked_minutes, ot_minutes",
                params, tenantId);
    }

    private static TypedStatement recordListRange(Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        where.add("t.tenantId = ?");
        args.add(tenantId);
        if (hasText(params.get("employee_id"))) {
            where.add("t.employeeId = ?");
            args.add(toUuid(params.get("employee_id")));
        }
        if (hasText(params.get("from"))) {
            where.add("t.workDate >= ?");
            args.add(toLocalDate(params.get("from")));
        }
        if (hasText(params.get("to"))) {
            where.add("t.workDate <= ?");
            args.add(toLocalDate(params.get("to")));
        }
        return pagedList(AttendanceRecordsEntity.class, REC_FULL_COLS, where, args,
                "t.workDate ASC", params, 500, 1000);
    }

    private static TypedStatement deviceList(Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        where.add("t.tenantId = ?");
        args.add(tenantId);
        if (hasText(params.get("device_type"))) {
            where.add("t.deviceType = ?");
            args.add(String.valueOf(params.get("device_type")));
        }
        if (params.get("is_active") != null) {
            where.add("t.isActive = ?");
            args.add(toBool(params.get("is_active")));
        }
        return pagedList(AttendanceDevicesEntity.class, DEVICE_LIST_COLS, where, args,
                "t.createdAt DESC", params, 50, 100);
    }

    private static TypedStatement timesheetList(Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        where.add("t.tenantId = ?");
        args.add(tenantId);
        if (params.get("period_year") != null) {
            where.add("t.periodYear = ?");
            args.add(toInt(params.get("period_year")));
        }
        if (params.get("period_month") != null) {
            where.add("t.periodMonth = ?");
            args.add(toInt(params.get("period_month")));
        }
        if (hasText(params.get("scope_type"))) {
            where.add("t.scopeType = ?");
            args.add(String.valueOf(params.get("scope_type")));
        }
        if (hasText(params.get("step"))) {
            where.add("t.step = ?");
            args.add(String.valueOf(params.get("step")));
        }
        return pagedList(AttendanceTimesheetsEntity.class, TIMESHEET_FULL_COLS, where, args,
                "t.periodYear DESC, t.periodMonth DESC", params, 20, 100);
    }

    private static TypedStatement confirmationList(Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        where.add("t.tenantId = ?");
        args.add(tenantId);
        where.add("t.timesheetId = ?");
        args.add(requireUuid(params, "timesheet_id"));
        if (hasText(params.get("status"))) {
            where.add("t.status = ?");
            args.add(String.valueOf(params.get("status")));
        }
        return pagedList(AttendanceTimesheetConfirmationsEntity.class, CONFIRMATION_COLS, where, args,
                "t.id ASC", params, 100, 500);
    }

    private static TypedStatement requestTypeList(Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        where.add("t.tenantId = ?");
        args.add(tenantId);
        if (params.get("is_active") != null) {
            where.add("t.isActive = ?");
            args.add(toBool(params.get("is_active")));
        }
        return pagedList(AttendanceRequestTypesEntity.class, REQ_TYPE_COLS, where, args,
                "t.sortOrder ASC", params, 50, 100);
    }

    private static TypedStatement requestList(Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        where.add("t.tenantId = ?");
        args.add(tenantId);
        if (hasText(params.get("subject_employee_id"))) {
            where.add("t.subjectEmployeeId = ?");
            args.add(toUuid(params.get("subject_employee_id")));
        }
        if (hasText(params.get("status"))) {
            where.add("t.status = ?");
            args.add(String.valueOf(params.get("status")));
        }
        if (hasText(params.get("request_type_id"))) {
            where.add("t.requestTypeId = ?");
            args.add(toUuid(params.get("request_type_id")));
        }
        if (hasText(params.get("fallback_approver_employee_id"))) {
            where.add("t.fallbackApproverEmployeeId = ?");
            args.add(toUuid(params.get("fallback_approver_employee_id")));
        }
        return pagedList(AttendanceRequestsEntity.class, REQUEST_COLS, where, args,
                "t.createdAt DESC", params, 50, 200);
    }

    private static TypedStatement leaveTypeList(Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        where.add("t.tenantId = ?");
        args.add(tenantId);
        if (params.get("is_active") != null) {
            where.add("t.isActive = ?");
            args.add(toBool(params.get("is_active")));
        }
        return pagedList(AttendanceLeaveTypesEntity.class, LEAVE_TYPE_COLS, where, args,
                "t.code ASC", params, 50, 100);
    }

    private static TypedStatement leaveLedgerList(Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        where.add("t.tenantId = ?");
        args.add(tenantId);
        if (hasText(params.get("employee_id"))) {
            where.add("t.employeeId = ?");
            args.add(toUuid(params.get("employee_id")));
        }
        if (hasText(params.get("leave_type_id"))) {
            where.add("t.leaveTypeId = ?");
            args.add(toUuid(params.get("leave_type_id")));
        }
        if (hasText(params.get("entry_type"))) {
            where.add("t.entryType = ?");
            args.add(String.valueOf(params.get("entry_type")));
        }
        return pagedList(AttendanceLeaveLedgerEntity.class, LEAVE_LEDGER_COLS, where, args,
                "t.createdAt DESC", params, 100, 500);
    }

    private static TypedStatement leaveBalanceList(Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        where.add("t.tenantId = ?");
        args.add(tenantId);
        if (hasText(params.get("employee_id"))) {
            where.add("t.employeeId = ?");
            args.add(toUuid(params.get("employee_id")));
        }
        if (hasText(params.get("leave_type_id"))) {
            where.add("t.leaveTypeId = ?");
            args.add(toUuid(params.get("leave_type_id")));
        }
        return pagedList(AttendanceLeaveBalancesEntity.class, LEAVE_BALANCE_COLS, where, args,
                "t.id ASC", params, 100, 500);
    }

    private static TypedStatement leaveBalanceUpsert(Map<String, ?> params, UUID tenantId) {
        Map<String, Object> match = new LinkedHashMap<>();
        match.put("tenantId", tenantId);
        match.put("employeeId", requireUuid(params, "employee_id"));
        match.put("leaveTypeId", requireUuid(params, "leave_type_id"));
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("granted", toBigDecimal(requireParam(params, "granted")));
        fields.put("used", toBigDecimal(requireParam(params, "used")));
        fields.put("remaining", toBigDecimal(requireParam(params, "remaining")));
        fields.put("expiring", toBigDecimal(requireParam(params, "expiring")));
        fields.put("recomputedAt", toTimestamp(requireParam(params, "recomputed_at")));
        return TypedStatement.upsert(AttendanceLeaveBalancesEntity.class, match, fields);
    }

    private static TypedStatement otWindowList(Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        where.add("t.tenantId = ?");
        args.add(tenantId);
        if (hasText(params.get("employee_id"))) {
            where.add("t.employeeId = ?");
            args.add(toUuid(params.get("employee_id")));
        }
        if (hasText(params.get("work_date"))) {
            where.add("t.workDate = ?");
            args.add(toLocalDate(params.get("work_date")));
        }
        if (hasText(params.get("status"))) {
            where.add("t.status = ?");
            args.add(String.valueOf(params.get("status")));
        }
        return pagedList(AttendanceOtWindowsEntity.class, OT_WINDOW_COLS, where, args,
                "t.startAt ASC", params, 50, 200);
    }

    private static TypedStatement auditList(Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        where.add("t.tenantId = ?");
        args.add(tenantId);
        if (hasText(params.get("action"))) {
            where.add("t.action = ?");
            args.add(String.valueOf(params.get("action")));
        }
        if (hasText(params.get("entity_type"))) {
            where.add("t.entityType = ?");
            args.add(String.valueOf(params.get("entity_type")));
        }
        return pagedList(AttendanceAuditLogsEntity.class, AUDIT_COLS, where, args,
                "t.createdAt DESC", params, 50, 200);
    }

    // --- Cross-plugin contract view builders (tenant-scoped via view's op_plugin_tenant()) ---

    private static TypedStatement orgBranchList(Map<String, ?> params, UUID tenantId) {
        String view = producerSchema(tenantId, "org-structure") + ".api_org_branch_v";
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        if (hasText(params.get("status"))) {
            where.add("t.status = ?");
            args.add(String.valueOf(params.get("status")));
        }
        return pagedViewList(view, ORG_BRANCH_VIEW_COLS, where, args,
                "t.isDefault DESC, t.code ASC", params, 200, 1000);
    }

    private static TypedStatement orgDepartmentList(Map<String, ?> params, UUID tenantId) {
        String view = producerSchema(tenantId, "org-structure") + ".api_org_department_v";
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        if (hasText(params.get("branch_id"))) {
            where.add("t.branchId = ?");
            args.add(toUuid(params.get("branch_id")));
        }
        if (hasText(params.get("status"))) {
            where.add("t.status = ?");
            args.add(String.valueOf(params.get("status")));
        }
        return pagedViewList(view, ORG_DEPARTMENT_VIEW_COLS, where, args,
                "t.code ASC", params, 200, 1000);
    }

    private static TypedStatement employeeAssignmentList(Map<String, ?> params, UUID tenantId) {
        String view = producerSchema(tenantId, "employee") + ".api_employee_assignment_v";
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        if (hasText(params.get("employee_id"))) {
            where.add("t.employeeId = ?");
            args.add(toUuid(params.get("employee_id")));
        }
        if (hasText(params.get("branch_id"))) {
            where.add("t.branchId = ?");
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

    private static TypedStatement employeeIdentityList(Map<String, ?> params, UUID tenantId) {
        String view = producerSchema(tenantId, "employee") + ".api_employee_identity_v";
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        if (hasText(params.get("status"))) {
            where.add("t.status = ?");
            args.add(String.valueOf(params.get("status")));
        }
        return pagedViewList(view, EMP_IDENTITY_VIEW_COLS, where, args,
                "t.employeeCode ASC", params, 200, 500);
    }

    private static TypedStatement employeeIdentityById(Map<String, ?> params, UUID tenantId) {
        String view = producerSchema(tenantId, "employee") + ".api_employee_identity_v";
        return singleViewRow(view, EMP_IDENTITY_VIEW_COLS,
                List.of("t.employeeId = ?"), List.of(requireUuid(params, "employee_id")));
    }

    private static TypedStatement employeeIdentityByUserId(Map<String, ?> params, UUID tenantId) {
        String view = producerSchema(tenantId, "employee") + ".api_employee_identity_v";
        return singleViewRow(view, EMP_IDENTITY_VIEW_COLS,
                List.of("t.userId = ?"), List.of(requireUuid(params, "user_id")));
    }

    private static TypedStatement employeeIdentityByCode(Map<String, ?> params, UUID tenantId) {
        String view = producerSchema(tenantId, "employee") + ".api_employee_identity_v";
        return singleViewRow(view, EMP_IDENTITY_VIEW_COLS,
                List.of("t.employeeCode = ?"), List.of(requireParam(params, "employee_code")));
    }

    // --- Core SQL building helpers ---

    // --- typed JPQL building helpers (entity names + mapped field paths only) ---

    private static TypedStatement singleRow(Class<?> entity, String cols,
                                            List<String> where, List<Object> baseArgs) {
        return readStatement(entity, where, baseArgs, null, false, Map.of(), 1, 1);
    }

    private static TypedStatement pagedList(Class<?> entity, String cols,
                                            List<String> where, List<Object> baseArgs,
                                            String orderBy, Map<String, ?> params,
                                            int defaultSize, int maxSize) {
        return readStatement(entity, where, baseArgs, orderBy, false, params, defaultSize, maxSize);
    }

    private static TypedStatement readStatement(Class<?> entity, List<String> where,
                                                List<Object> baseArgs, String orderBy,
                                                boolean descending, Map<String, ?> params,
                                                int defaultSize, int maxSize) {
        String name = entity.getSimpleName();
        Map<String, Object> bound = new LinkedHashMap<>();
        List<String> clauses = new ArrayList<>();
        for (int i = 0; i < where.size(); i++) {
            String clause = where.get(i);
            String param = "p" + (i + 1);
            clauses.add(clause.replace("?", ":" + param));
            bound.put(param, baseArgs.get(i));
        }
        String whereClause = clauses.isEmpty() ? "" : " WHERE " + String.join(" AND ", clauses);
        String jpql = "SELECT t FROM " + name + " t" + whereClause;
        String countJpql = "SELECT count(t) FROM " + name + " t" + whereClause;
        if (orderBy != null && !orderBy.isBlank()) {
            jpql += " ORDER BY " + orderBy;
        }
        int requestedSize = intParam(params, "size", defaultSize);
        int size = Math.max(1, Math.min(requestedSize, Math.max(1, maxSize)));
        int page = Math.max(0, intParam(params, "page", 0));
        return TypedStatement.readPage(jpql, bound, countJpql, bound, size, page * size);
    }

    private static TypedStatement singleViewRow(String view, String cols,
                                                List<String> where, List<Object> baseArgs) {
        String whereClause = where.isEmpty() ? "" : " WHERE " + String.join(" AND ", where);
        String sql = "SELECT " + cols + " FROM " + view + " t" + whereClause + " LIMIT 1";
        String countSql = "SELECT count(*) AS total FROM " + view + " t" + whereClause;
        return TypedStatement.viewRead(sql, List.copyOf(baseArgs), countSql, List.copyOf(baseArgs), 1, 0);
    }

    private static TypedStatement pagedViewList(String view, String cols,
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
        return TypedStatement.viewRead(sql, pageArgs, countSql, List.copyOf(baseArgs), size, offset);
    }

    private static TypedStatement insert(Class<?> entity, List<FieldSpec> specs,
                                         String returning, Map<String, ?> params, UUID tenantId) {
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("id", UUID.randomUUID());
        fields.put("tenantId", tenantId);
        for (FieldSpec spec : specs) {
            boolean present = params.containsKey(spec.param());
            Object raw = params.get(spec.param());
            if (!present) {
                if (spec.optional()) continue;
                throw new IllegalArgumentException("Missing required parameter: " + spec.param());
            }
            if (raw == null) {
                if (spec.allowNull()) { fields.put(spec.column(), null); continue; }
                if (spec.optional()) continue;
                throw new IllegalArgumentException("Missing required parameter: " + spec.param());
            }
            fields.put(spec.column(), convertValue(raw, spec.kind()));
        }
        return TypedStatement.insert(entity, fields);
    }

    private static TypedStatement update(Class<?> entity, List<FieldSpec> specs,
                                         List<String> where, List<Object> whereArgs,
                                         String returning, Map<String, ?> params) {
        Map<String, Object> match = new LinkedHashMap<>();
        for (int i = 0; i < where.size(); i++) {
            Matcher matcher = Pattern.compile("t\\.(\\w+)\\s*=\\s*\\?").matcher(where.get(i));
            if (!matcher.matches()) {
                throw new IllegalArgumentException("Only equality predicates are supported for typed update");
            }
            match.put(matcher.group(1), whereArgs.get(i));
        }
        Map<String, Object> fields = new LinkedHashMap<>();
        for (FieldSpec spec : specs) {
            boolean present = params.containsKey(spec.param());
            Object raw = params.get(spec.param());
            if (!present) {
                if (spec.optional()) continue;
                throw new IllegalArgumentException("Missing required parameter: " + spec.param());
            }
            if (raw == null) {
                if (spec.allowNull()) { fields.put(spec.column(), null); continue; }
                if (spec.optional()) continue;
                throw new IllegalArgumentException("Missing required parameter: " + spec.param());
            }
            fields.put(spec.column(), convertValue(raw, spec.kind()));
        }
        if (fields.isEmpty()) {
            throw new IllegalArgumentException("UPDATE has no bound values for " + entity.getSimpleName());
        }
        return TypedStatement.update(entity, match, fields);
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
