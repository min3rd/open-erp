package com.vn9melody.openerp.plugins.attendance.repository;

import com.vn9melody.openerp.plugins.attendance.entity.AttendanceTimesheetConfirmationsEntity;
import io.quarkus.hibernate.orm.PersistenceUnit;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.UUID;

/** Real framework Panache repository for {@code plg_attendance_timesheet_confirmations}, bound to pu-attendance. */
@ApplicationScoped
@PersistenceUnit("pu-attendance")
public class AttendanceTimesheetConfirmationsRepository implements PanacheRepositoryBase<AttendanceTimesheetConfirmationsEntity, UUID> {}
