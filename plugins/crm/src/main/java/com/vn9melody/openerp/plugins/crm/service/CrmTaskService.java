package com.vn9melody.openerp.plugins.crm.service;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.port.PageResult;
import com.vn9melody.openerp.plugins.crm.api.CrmErrorCode;
import com.vn9melody.openerp.plugins.crm.api.CrmResponseKey;
import com.vn9melody.openerp.plugins.crm.api.CrmSupport;
import com.vn9melody.openerp.plugins.crm.dto.CrmActivityDtos.CompleteTaskRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmActivityDtos.CreateTaskRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmActivityDtos.TaskDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmActivityDtos.UpdateTaskRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmCommonDtos.DeletedDto;
import com.vn9melody.openerp.plugins.crm.entity.CrmTask;
import com.vn9melody.openerp.plugins.crm.enums.CrmEntityType;
import com.vn9melody.openerp.plugins.crm.enums.TaskPriority;
import com.vn9melody.openerp.plugins.crm.enums.TaskStatus;
import com.vn9melody.openerp.plugins.crm.repository.CrmTaskRepository;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Group L — Tasks (DES-API §5.12): CRUD, idempotent completion and cancellation
 * with diff audit and data scope.
 */
@ApplicationScoped
public class CrmTaskService {

    private static final List<String> SORT_FIELDS = List.of("due_at", "created_at");

    @Inject CrmTx tx;
    @Inject CrmContextSupport ctx;
    @Inject CrmDataScopeService dataScope;
    @Inject CrmSodGuard sod;
    @Inject CrmAuditService audit;
    @Inject CrmActivityService activityService;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmTaskRepository tasks;

    public record TaskFilter(String status, UUID assigneeEmployeeId, String priority,
                             LocalDate dueFrom, LocalDate dueTo, String entityType,
                             UUID entityId, int page, Integer size, String sort,
                             String direction) {}

    public PageResult<TaskDto> list(UUID tenantId, TaskFilter filter) {
        TaskFilter f = filter == null ? new TaskFilter(null, null, null, null, null, null, null, 0,
            null, null, null) : filter;
        int page = CrmSupport.page(f.page());
        int size = CrmSupport.size(f.size());
        String sort = CrmSupport.sortField(f.sort(), "due_at", SORT_FIELDS);
        String direction = CrmSupport.direction(f.direction(), "asc");
        TaskStatus status = CrmSupport.parseEnum(TaskStatus.class, f.status(), "status", null);
        TaskPriority priority = CrmSupport.parseEnum(TaskPriority.class, f.priority(), "priority",
            null);
        CrmEntityType entityType = CrmSupport.parseEnum(CrmEntityType.class, f.entityType(),
            "entity_type", null);
        CrmSupport.validateDateRange(f.dueFrom(), f.dueTo(), "due_at");
        return tx.run(tenantId, () -> {
            List<CrmTask> rows = new ArrayList<>();
            for (CrmTask task : tasks.find("tenantId = ?1", tenantId).list()) {
                if (!dataScope.inScope(task.assigneeEmployeeId, null, null, task.createdBy)) {
                    continue;
                }
                if (status != null && task.status != status) continue;
                if (f.assigneeEmployeeId() != null
                    && !f.assigneeEmployeeId().equals(task.assigneeEmployeeId)) continue;
                if (priority != null && task.priority != priority) continue;
                if (entityType != null && task.entityType != entityType) continue;
                if (f.entityId() != null && !f.entityId().equals(task.entityId)) continue;
                if (!inDateRange(task.dueAt, f.dueFrom(), f.dueTo())) continue;
                rows.add(task);
            }
            Comparator<CrmTask> cmp = "created_at".equals(sort)
                ? Comparator.comparing((CrmTask t) -> t.createdAt,
                    Comparator.nullsLast(Comparator.naturalOrder()))
                : Comparator.comparing((CrmTask t) -> t.dueAt,
                    Comparator.nullsLast(Comparator.naturalOrder()));
            if ("desc".equals(direction)) {
                cmp = cmp.reversed();
            }
            rows.sort(cmp);
            long total = rows.size();
            int from = Math.min(page * size, rows.size());
            List<TaskDto> items = rows.subList(from, Math.min(from + size, rows.size())).stream()
                .map(this::toDto).toList();
            int totalPages = total == 0 ? 0 : (int) ((total + size - 1) / size);
            return new PageResult<>(items, page, size, total, totalPages);
        });
    }

    public TaskDto get(UUID tenantId, UUID actorId, UUID id) {
        return tx.run(tenantId, () -> toDto(requireTask(tenantId, id)));
    }

    public TaskDto create(UUID tenantId, UUID actorId, CreateTaskRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("TASK_CREATE");
            if (req == null) {
                throw CrmSupport.validation("body", "VALIDATION_REQUIRED", Map.of());
            }
            String title = CrmSupport.maxLength(CrmSupport.requireText(req.title(), "title"), 255,
                "title");
            String description = CrmSupport.trimToNull(req.description());
            CrmEntityType entityType = CrmSupport.parseEnum(CrmEntityType.class, req.entityType(),
                "entity_type", null);
            if (entityType != null) {
                if (req.entityId() == null) {
                    throw CrmSupport.validation("entity_id", "VALIDATION_REQUIRED", Map.of());
                }
                activityService.requireEntityInScope(tenantId, entityType, req.entityId());
            } else if (req.entityId() != null) {
                throw CrmSupport.validation("entity_type", "VALIDATION_REQUIRED", Map.of());
            }
            TaskPriority priority = CrmSupport.parseEnum(TaskPriority.class, req.priority(),
                "priority", TaskPriority.MEDIUM);
            TaskStatus status = CrmSupport.parseEnum(TaskStatus.class, req.status(), "status",
                TaskStatus.OPEN);
            if (status == TaskStatus.DONE || status == TaskStatus.CANCELLED) {
                throw CrmSupport.validation("status", "VALIDATION_INVALID", Map.of());
            }
            UUID assignee = req.assigneeEmployeeId() != null ? req.assigneeEmployeeId()
                : dataScope.callerEmployeeId();
            if (assignee != null) {
                requireActiveEmployee(assignee);
                if (req.assigneeEmployeeId() != null) {
                    dataScope.requireEmployeeInScope(assignee);
                }
            }
            Instant now = Instant.now();
            CrmTask task = new CrmTask();
            task.id = UUID.randomUUID();
            task.tenantId = tenantId;
            task.entityType = entityType;
            task.entityId = entityType == null ? null : req.entityId();
            task.title = title;
            task.description = description;
            task.dueAt = req.dueAt();
            task.assigneeEmployeeId = assignee;
            task.status = status;
            task.priority = priority;
            task.createdBy = actorId;
            task.createdAt = now;
            task.updatedBy = actorId;
            task.updatedAt = now;
            tasks.persist(task);
            audit.recordDiff(tenantId, actorId, "TASK", task.id, "task", null, summary(task),
                "CREATE");
            return toDto(task);
        });
    }

    public TaskDto update(UUID tenantId, UUID actorId, UUID id, UpdateTaskRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("TASK_UPDATE");
            CrmTask task = requireTask(tenantId, id);
            if (req == null) {
                throw CrmSupport.validation("body", "VALIDATION_REQUIRED", Map.of());
            }
            List<CrmAuditService.Change> changes = new ArrayList<>();
            if (req.title() != null) {
                String title = CrmSupport.maxLength(CrmSupport.requireText(req.title(), "title"),
                    255, "title");
                changes.add(new CrmAuditService.Change("title", task.title, title));
                task.title = title;
            }
            if (req.description() != null) {
                String description = CrmSupport.trimToNull(req.description());
                changes.add(new CrmAuditService.Change("description", task.description,
                    description));
                task.description = description;
            }
            if (req.dueAt() != null) {
                changes.add(new CrmAuditService.Change("due_at", task.dueAt, req.dueAt()));
                task.dueAt = req.dueAt();
            }
            if (req.assigneeEmployeeId() != null) {
                requireActiveEmployee(req.assigneeEmployeeId());
                dataScope.requireEmployeeInScope(req.assigneeEmployeeId());
                changes.add(new CrmAuditService.Change("assignee_employee_id",
                    task.assigneeEmployeeId, req.assigneeEmployeeId()));
                task.assigneeEmployeeId = req.assigneeEmployeeId();
            }
            if (req.priority() != null) {
                TaskPriority priority = CrmSupport.requireEnum(TaskPriority.class,
                    CrmSupport.parseEnum(TaskPriority.class, req.priority(), "priority", null),
                    "priority");
                changes.add(new CrmAuditService.Change("priority",
                    task.priority == null ? null : task.priority.name(), priority.name()));
                task.priority = priority;
            }
            if (req.status() != null) {
                TaskStatus status = CrmSupport.requireEnum(TaskStatus.class,
                    CrmSupport.parseEnum(TaskStatus.class, req.status(), "status", null), "status");
                if (status == TaskStatus.DONE && task.completedAt == null) {
                    task.completedAt = Instant.now();
                }
                changes.add(new CrmAuditService.Change("status",
                    task.status == null ? null : task.status.name(), status.name()));
                task.status = status;
            }
            task.updatedBy = actorId;
            task.updatedAt = Instant.now();
            audit.recordChanges(tenantId, actorId, "TASK", task.id, "UPDATE", changes);
            return toDto(task);
        });
    }

    public TaskDto complete(UUID tenantId, UUID actorId, UUID id, CompleteTaskRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("TASK_COMPLETE");
            CrmTask task = requireTask(tenantId, id);
            if (task.status == TaskStatus.DONE) {
                return toDto(task);
            }
            if (task.status == TaskStatus.CANCELLED) {
                throw CrmSupport.conflict(CrmErrorCode.CRM_TASK_INVALID_STATE,
                    Map.of(CrmResponseKey.Json.CURRENT_STATUS, task.status.name()));
            }
            TaskStatus old = task.status;
            Instant now = Instant.now();
            task.status = TaskStatus.DONE;
            task.completedAt = now;
            task.updatedBy = actorId;
            task.updatedAt = now;
            audit.recordDiff(tenantId, actorId, "TASK", task.id, "status",
                old == null ? null : old.name(), TaskStatus.DONE.name(), "COMPLETE");
            if (req != null && CrmSupport.trimToNull(req.note()) != null) {
                audit.recordDiff(tenantId, actorId, "TASK", task.id, "complete_note", null,
                    CrmSupport.trimToNull(req.note()), "COMPLETE");
            }
            return toDto(task);
        });
    }

    public DeletedDto cancel(UUID tenantId, UUID actorId, UUID id) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("TASK_CANCEL");
            CrmTask task = requireTask(tenantId, id);
            if (task.status == TaskStatus.CANCELLED) {
                return new DeletedDto(id, true);
            }
            if (task.status == TaskStatus.DONE) {
                throw CrmSupport.conflict(CrmErrorCode.CRM_TASK_INVALID_STATE,
                    Map.of(CrmResponseKey.Json.CURRENT_STATUS, task.status.name()));
            }
            TaskStatus old = task.status;
            task.status = TaskStatus.CANCELLED;
            task.updatedBy = actorId;
            task.updatedAt = Instant.now();
            audit.recordDiff(tenantId, actorId, "TASK", task.id, "status",
                old == null ? null : old.name(), TaskStatus.CANCELLED.name(), "CANCEL");
            return new DeletedDto(id, true);
        });
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    public CrmTask requireTask(UUID tenantId, UUID id) {
        if (id == null) {
            throw CrmSupport.notFound(CrmErrorCode.CRM_TASK_NOT_FOUND, Map.of());
        }
        CrmTask task = tasks.find("tenantId = ?1 and id = ?2", tenantId, id).firstResult();
        if (task == null) {
            throw CrmSupport.notFound(CrmErrorCode.CRM_TASK_NOT_FOUND,
                Map.of(CrmResponseKey.Json.ID, id.toString()));
        }
        if (!dataScope.inScope(task.assigneeEmployeeId, null, null, task.createdBy)) {
            throw CrmSupport.notFound(CrmErrorCode.CRM_TASK_NOT_FOUND,
                Map.of(CrmResponseKey.Json.ID, id.toString()));
        }
        return task;
    }

    private void requireActiveEmployee(UUID employeeId) {
        var employee = ctx.findEmployee(employeeId);
        if (employee.isEmpty() || !"ACTIVE".equalsIgnoreCase(employee.get().status())
            || employee.get().exitDate() != null) {
            throw CrmSupport.validation("assignee_employee_id", "CRM_EMPLOYEE_NOT_FOUND",
                Map.of("employee_id", employeeId.toString()));
        }
    }

    private static boolean inDateRange(Instant value, LocalDate from, LocalDate to) {
        if (from == null && to == null) {
            return true;
        }
        if (value == null) {
            return false;
        }
        LocalDate date = value.atZone(ZoneOffset.UTC).toLocalDate();
        if (from != null && date.isBefore(from)) {
            return false;
        }
        return to == null || !date.isAfter(to);
    }

    private static Map<String, Object> summary(CrmTask task) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put(CrmResponseKey.Json.TITLE, task.title);
        map.put(CrmResponseKey.Json.STATUS, task.status == null ? null : task.status.name());
        map.put(CrmResponseKey.Json.PRIORITY,
            task.priority == null ? null : task.priority.name());
        map.put(CrmResponseKey.Json.ASSIGNEE_EMPLOYEE_ID,
            task.assigneeEmployeeId == null ? null : task.assigneeEmployeeId.toString());
        return map;
    }

    public TaskDto toDto(CrmTask task) {
        return new TaskDto(task.id, task.entityType == null ? null : task.entityType.name(),
            task.entityId, task.title, task.description, task.dueAt, task.assigneeEmployeeId,
            ctx.employeeDisplay(task.assigneeEmployeeId),
            task.status == null ? null : task.status.name(),
            task.priority == null ? null : task.priority.name(), task.completedAt, task.createdAt,
            task.updatedAt);
    }
}
