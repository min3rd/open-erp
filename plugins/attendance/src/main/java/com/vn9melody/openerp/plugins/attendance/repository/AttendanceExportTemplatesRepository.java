package com.vn9melody.openerp.plugins.attendance.repository;

import com.vn9melody.openerp.plugins.attendance.entity.AttendanceExportTemplatesEntity;
import io.quarkus.hibernate.orm.PersistenceUnit;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.UUID;

/** Real framework Panache repository for {@code plg_attendance_export_templates}, bound to pu-attendance. */
@ApplicationScoped
@PersistenceUnit("pu-attendance")
public class AttendanceExportTemplatesRepository implements PanacheRepositoryBase<AttendanceExportTemplatesEntity, UUID> {}
