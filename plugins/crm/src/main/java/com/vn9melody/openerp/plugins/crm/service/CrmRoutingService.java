package com.vn9melody.openerp.plugins.crm.service;

import com.vn9melody.openerp.plugins.crm.entity.CrmLead;
import com.vn9melody.openerp.plugins.crm.entity.CrmLeadAssignmentRule;
import com.vn9melody.openerp.plugins.crm.enums.AssignmentStrategy;
import com.vn9melody.openerp.plugins.crm.enums.LeadSlaState;
import com.vn9melody.openerp.plugins.crm.enums.LeadStatus;
import com.vn9melody.openerp.plugins.crm.repository.CrmLeadAssignmentRuleRepository;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Lead routing (Round-Robin / Territory) and SLA state computation (AC-03).
 */
@ApplicationScoped
public class CrmRoutingService {

    @Inject
    @PersistenceUnit("pu-crm")
    CrmLeadAssignmentRuleRepository rules;

    public record RouteResult(UUID ownerEmployeeId, UUID branchId, UUID teamId,
                              Integer slaHours, UUID ruleId) {}

    public RouteResult route(UUID tenantId, UUID branchId, UUID teamId, String sourceCode,
                             Integer settingsSlaHours) {
        List<CrmLeadAssignmentRule> active = rules.find(
                "tenantId = ?1 and isActive = true order by priority asc, createdAt asc", tenantId)
            .list();
        active.sort(Comparator
            .comparingInt((CrmLeadAssignmentRule r) -> r.priority == null ? 100 : r.priority)
            .thenComparing(r -> r.createdAt == null ? Instant.EPOCH : r.createdAt));
        for (CrmLeadAssignmentRule rule : active) {
            if (rule.branchId != null && !rule.branchId.equals(branchId)) {
                continue;
            }
            if (rule.sourceCode != null && (sourceCode == null
                || !rule.sourceCode.trim().equalsIgnoreCase(sourceCode.trim()))) {
                continue;
            }
            UUID[] targets = rule.targetEmployeeIds;
            if (targets == null || targets.length == 0) {
                continue;
            }
            int pointer = rule.nextPointer == null ? 0 : rule.nextPointer;
            UUID owner;
            if (rule.strategy == AssignmentStrategy.TERRITORY) {
                owner = targets[0];
            } else {
                int index = Math.floorMod(pointer, targets.length);
                owner = targets[index];
                rule.nextPointer = (index + 1) % targets.length;
            }
            UUID effectiveBranch = branchId != null ? branchId : rule.branchId;
            UUID effectiveTeam = teamId != null ? teamId : rule.teamId;
            Integer slaHours = rule.slaFirstContactHours != null
                ? rule.slaFirstContactHours : settingsSlaHours;
            return new RouteResult(owner, effectiveBranch, effectiveTeam, slaHours, rule.id);
        }
        return new RouteResult(null, branchId, teamId, settingsSlaHours, null);
    }

    public static Instant slaDeadline(Instant from, Integer hours) {
        if (hours == null || hours <= 0) {
            return null;
        }
        return from.plus(Duration.ofHours(hours));
    }

    public static LeadSlaState slaState(CrmLead lead, Instant now) {
        if (lead == null) {
            return LeadSlaState.ON_TRACK;
        }
        if (lead.reclaimAt != null || lead.status == LeadStatus.RECLAIMED) {
            return LeadSlaState.RECLAIMED;
        }
        if (lead.firstContactAt != null) {
            return LeadSlaState.ON_TRACK;
        }
        if (lead.slaDeadlineAt == null) {
            return LeadSlaState.ON_TRACK;
        }
        Instant current = now == null ? Instant.now() : now;
        if (!current.isBefore(lead.slaDeadlineAt)) {
            return LeadSlaState.BREACHED;
        }
        Instant created = lead.createdAt == null ? lead.slaDeadlineAt.minus(Duration.ofHours(1))
            : lead.createdAt;
        long totalMillis = Duration.between(created, lead.slaDeadlineAt).toMillis();
        long remainingMillis = Duration.between(current, lead.slaDeadlineAt).toMillis();
        if (totalMillis > 0 && remainingMillis * 4 <= totalMillis) {
            return LeadSlaState.WARNING;
        }
        return LeadSlaState.ON_TRACK;
    }

    public static boolean matchesSlaState(String requested, LeadSlaState actual) {
        if (requested == null || requested.isBlank()) {
            return true;
        }
        return actual.name().equalsIgnoreCase(requested.trim().toUpperCase(Locale.ROOT));
    }
}
