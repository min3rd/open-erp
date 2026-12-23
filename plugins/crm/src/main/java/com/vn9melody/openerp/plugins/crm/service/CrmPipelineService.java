package com.vn9melody.openerp.plugins.crm.service;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugins.crm.api.CrmErrorCode;
import com.vn9melody.openerp.plugins.crm.api.CrmResponseKey;
import com.vn9melody.openerp.plugins.crm.api.CrmSupport;
import com.vn9melody.openerp.plugins.crm.dto.CrmCommonDtos.DeletedDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmOpportunityDtos.CreatePipelineRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmOpportunityDtos.CreateStageRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmOpportunityDtos.PipelineDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmOpportunityDtos.PipelineStageDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmOpportunityDtos.UpdatePipelineRequest;
import com.vn9melody.openerp.plugins.crm.dto.CrmOpportunityDtos.UpdateStageRequest;
import com.vn9melody.openerp.plugins.crm.entity.CrmOpportunity;
import com.vn9melody.openerp.plugins.crm.entity.CrmPipeline;
import com.vn9melody.openerp.plugins.crm.entity.CrmPipelineStage;
import com.vn9melody.openerp.plugins.crm.enums.OpportunityStatus;
import com.vn9melody.openerp.plugins.crm.enums.PipelineStageType;
import com.vn9melody.openerp.plugins.crm.repository.CrmOpportunityRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmPipelineRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmPipelineStageRepository;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Group D — Pipelines & stages (DES-API §5.4): default pipeline uniqueness,
 * stage probability validation, guardrails and stage-in-use protection.
 */
@ApplicationScoped
public class CrmPipelineService {

    @Inject CrmTx tx;
    @Inject CrmSodGuard sod;
    @Inject CrmAuditService audit;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmPipelineRepository pipelines;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmPipelineStageRepository stages;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmOpportunityRepository opportunities;

    public List<PipelineDto> list(UUID tenantId) {
        return tx.run(tenantId, () -> pipelines.find(
                "tenantId = ?1 and isActive = true order by sortOrder asc, code asc", tenantId)
            .list().stream().map(this::toDto).toList());
    }

    public PipelineDto create(UUID tenantId, UUID actorId, CreatePipelineRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("PIPELINE_CREATE");
            if (req == null) {
                throw CrmSupport.validation("body", "VALIDATION_REQUIRED", Map.of());
            }
            String code = CrmSupport.maxLength(CrmSupport.requireText(req.code(), "code"), 64,
                "code");
            String name = CrmSupport.maxLength(CrmSupport.requireText(req.name(), "name"), 255,
                "name");
            if (pipelines.count("tenantId = ?1 and code = ?2", tenantId, code) > 0) {
                throw CrmSupport.validation("code", "CRM_DUPLICATE_VALUE", Map.of());
            }
            Instant now = Instant.now();
            boolean isDefault = Boolean.TRUE.equals(req.isDefault());
            if (isDefault) {
                unsetOtherDefaults(tenantId, null, actorId, now);
            }
            CrmPipeline pipeline = new CrmPipeline();
            pipeline.id = UUID.randomUUID();
            pipeline.tenantId = tenantId;
            pipeline.code = code;
            pipeline.name = name;
            pipeline.isDefault = isDefault;
            pipeline.isActive = req.isActive() == null ? Boolean.TRUE : req.isActive();
            pipeline.sortOrder = req.sortOrder() == null ? 0 : req.sortOrder();
            pipeline.createdBy = actorId;
            pipeline.createdAt = now;
            pipeline.updatedBy = actorId;
            pipeline.updatedAt = now;
            pipelines.persist(pipeline);
            List<String> stageCodes = new ArrayList<>();
            if (req.stages() != null) {
                int order = 0;
                for (CreateStageRequest stageReq : req.stages()) {
                    if (stageReq == null) {
                        throw CrmSupport.validation("stages", "VALIDATION_REQUIRED", Map.of());
                    }
                    String stageCode = CrmSupport.maxLength(
                        CrmSupport.requireText(stageReq.code(), "stages.code"), 64,
                        "stages.code");
                    if (stageCodes.contains(stageCode)) {
                        throw CrmSupport.validation("stages.code", "CRM_DUPLICATE_VALUE", Map.of());
                    }
                    stageCodes.add(stageCode);
                    CrmPipelineStage stage = new CrmPipelineStage();
                    stage.id = UUID.randomUUID();
                    stage.tenantId = tenantId;
                    stage.pipelineId = pipeline.id;
                    stage.code = stageCode;
                    stage.name = CrmSupport.maxLength(
                        CrmSupport.requireText(stageReq.name(), "stages.name"), 255,
                        "stages.name");
                    stage.sortOrder = stageReq.sortOrder() == null ? order : stageReq.sortOrder();
                    stage.winProbability = validateProbability(stageReq.winProbability(), 0,
                        "stages.win_probability");
                    stage.stageType = CrmSupport.parseEnum(PipelineStageType.class,
                        stageReq.stageType(), "stages.stage_type", PipelineStageType.OPEN);
                    stage.guardrails = validateGuardrails(stageReq.guardrails());
                    stage.isActive = stageReq.isActive() == null ? Boolean.TRUE
                        : stageReq.isActive();
                    stage.createdBy = actorId;
                    stage.createdAt = now;
                    stage.updatedBy = actorId;
                    stage.updatedAt = now;
                    stages.persist(stage);
                    order++;
                }
            }
            audit.recordDiff(tenantId, actorId, "PIPELINE", pipeline.id, "pipeline", null,
                pipelineSummary(pipeline), "CREATE");
            return toDto(pipeline);
        });
    }

    public PipelineDto update(UUID tenantId, UUID actorId, UUID id, UpdatePipelineRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("PIPELINE_UPDATE");
            CrmPipeline pipeline = requirePipeline(tenantId, id);
            if (req == null) {
                throw CrmSupport.validation("body", "VALIDATION_REQUIRED", Map.of());
            }
            List<CrmAuditService.Change> changes = new ArrayList<>();
            if (req.name() != null) {
                String name = CrmSupport.maxLength(CrmSupport.requireText(req.name(), "name"), 255,
                    "name");
                changes.add(new CrmAuditService.Change("name", pipeline.name, name));
                pipeline.name = name;
            }
            Instant now = Instant.now();
            if (req.isDefault() != null) {
                changes.add(new CrmAuditService.Change("is_default", pipeline.isDefault,
                    req.isDefault()));
                if (req.isDefault() && !Boolean.TRUE.equals(pipeline.isDefault)) {
                    unsetOtherDefaults(tenantId, pipeline.id, actorId, now);
                }
                pipeline.isDefault = req.isDefault();
            }
            if (req.isActive() != null) {
                changes.add(new CrmAuditService.Change("is_active", pipeline.isActive,
                    req.isActive()));
                pipeline.isActive = req.isActive();
            }
            if (req.sortOrder() != null) {
                changes.add(new CrmAuditService.Change("sort_order", pipeline.sortOrder,
                    req.sortOrder()));
                pipeline.sortOrder = req.sortOrder();
            }
            pipeline.updatedBy = actorId;
            pipeline.updatedAt = now;
            audit.recordChanges(tenantId, actorId, "PIPELINE", pipeline.id, "UPDATE", changes);
            return toDto(pipeline);
        });
    }

    public PipelineStageDto createStage(UUID tenantId, UUID actorId, UUID pipelineId,
                                        CreateStageRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("STAGE_CREATE");
            CrmPipeline pipeline = requirePipeline(tenantId, pipelineId);
            if (req == null) {
                throw CrmSupport.validation("body", "VALIDATION_REQUIRED", Map.of());
            }
            String code = CrmSupport.maxLength(CrmSupport.requireText(req.code(), "code"), 64,
                "code");
            if (stages.count("tenantId = ?1 and pipelineId = ?2 and code = ?3", tenantId,
                    pipeline.id, code) > 0) {
                throw CrmSupport.validation("code", "CRM_DUPLICATE_VALUE", Map.of());
            }
            Instant now = Instant.now();
            CrmPipelineStage stage = new CrmPipelineStage();
            stage.id = UUID.randomUUID();
            stage.tenantId = tenantId;
            stage.pipelineId = pipeline.id;
            stage.code = code;
            stage.name = CrmSupport.maxLength(CrmSupport.requireText(req.name(), "name"), 255,
                "name");
            stage.sortOrder = req.sortOrder() == null ? 0 : req.sortOrder();
            stage.winProbability = validateProbability(req.winProbability(), 0, "win_probability");
            stage.stageType = CrmSupport.parseEnum(PipelineStageType.class, req.stageType(),
                "stage_type", PipelineStageType.OPEN);
            stage.guardrails = validateGuardrails(req.guardrails());
            stage.isActive = req.isActive() == null ? Boolean.TRUE : req.isActive();
            stage.createdBy = actorId;
            stage.createdAt = now;
            stage.updatedBy = actorId;
            stage.updatedAt = now;
            stages.persist(stage);
            audit.recordDiff(tenantId, actorId, "PIPELINE_STAGE", stage.id, "stage", null,
                stageSummary(stage), "CREATE");
            return toStageDto(stage);
        });
    }

    public PipelineStageDto updateStage(UUID tenantId, UUID actorId, UUID pipelineId, UUID stageId,
                                        UpdateStageRequest req) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("STAGE_UPDATE");
            requirePipeline(tenantId, pipelineId);
            CrmPipelineStage stage = stages.find(
                "tenantId = ?1 and pipelineId = ?2 and id = ?3", tenantId, pipelineId, stageId)
                .firstResult();
            if (stage == null) {
                throw CrmSupport.notFound(CrmErrorCode.CRM_STAGE_NOT_FOUND,
                    Map.of(CrmResponseKey.Json.STAGE_ID, stageId.toString()));
            }
            if (req == null) {
                throw CrmSupport.validation("body", "VALIDATION_REQUIRED", Map.of());
            }
            List<CrmAuditService.Change> changes = new ArrayList<>();
            if (req.name() != null) {
                String name = CrmSupport.maxLength(CrmSupport.requireText(req.name(), "name"), 255,
                    "name");
                changes.add(new CrmAuditService.Change("name", stage.name, name));
                stage.name = name;
            }
            if (req.sortOrder() != null) {
                changes.add(new CrmAuditService.Change("sort_order", stage.sortOrder,
                    req.sortOrder()));
                stage.sortOrder = req.sortOrder();
            }
            BigDecimal oldProbability = stage.winProbability;
            if (req.winProbability() != null) {
                BigDecimal probability = validateProbability(req.winProbability(), 0,
                    "win_probability");
                changes.add(new CrmAuditService.Change("win_probability", stage.winProbability,
                    probability));
                stage.winProbability = probability;
            }
            if (req.stageType() != null) {
                PipelineStageType type = CrmSupport.requireEnum(PipelineStageType.class,
                    CrmSupport.parseEnum(PipelineStageType.class, req.stageType(), "stage_type",
                        null), "stage_type");
                changes.add(new CrmAuditService.Change("stage_type",
                    stage.stageType == null ? null : stage.stageType.name(), type.name()));
                stage.stageType = type;
            }
            if (req.guardrails() != null) {
                changes.add(new CrmAuditService.Change("guardrails", stage.guardrails,
                    req.guardrails()));
                stage.guardrails = validateGuardrails(req.guardrails());
            }
            if (req.isActive() != null) {
                changes.add(new CrmAuditService.Change("is_active", stage.isActive,
                    req.isActive()));
                stage.isActive = req.isActive();
            }
            stage.updatedBy = actorId;
            stage.updatedAt = Instant.now();
            audit.recordChanges(tenantId, actorId, "PIPELINE_STAGE", stage.id, "UPDATE", changes);
            if (req.winProbability() != null
                && (oldProbability == null || oldProbability.compareTo(stage.winProbability) != 0)) {
                // existing open opportunities follow the new stage probability and are audited
                for (CrmOpportunity opp : opportunities.find(
                        "tenantId = ?1 and stageId = ?2 and archivedAt is null and status = ?3",
                        tenantId, stage.id, OpportunityStatus.OPEN).list()) {
                    BigDecimal oldWeighted = opp.weightedAmount;
                    opp.probability = stage.winProbability;
                    opp.weightedAmount = CrmLeadService.weighted(opp.expectedAmount,
                        stage.winProbability);
                    opp.updatedBy = actorId;
                    opp.updatedAt = Instant.now();
                    audit.recordDiff(tenantId, actorId, "OPPORTUNITY", opp.id, "probability",
                        oldProbability, opp.probability, "STAGE_PROBABILITY_UPDATE");
                    audit.recordDiff(tenantId, actorId, "OPPORTUNITY", opp.id, "weighted_amount",
                        oldWeighted, opp.weightedAmount, "STAGE_PROBABILITY_UPDATE");
                }
            }
            return toStageDto(stage);
        });
    }

    public DeletedDto deleteStage(UUID tenantId, UUID actorId, UUID pipelineId, UUID stageId) {
        return tx.run(tenantId, () -> {
            sod.requireNotAuditor("STAGE_DELETE");
            requirePipeline(tenantId, pipelineId);
            CrmPipelineStage stage = stages.find(
                "tenantId = ?1 and pipelineId = ?2 and id = ?3", tenantId, pipelineId, stageId)
                .firstResult();
            if (stage == null) {
                throw CrmSupport.notFound(CrmErrorCode.CRM_STAGE_NOT_FOUND,
                    Map.of(CrmResponseKey.Json.STAGE_ID, stageId.toString()));
            }
            long openCount = opportunities.count(
                "tenantId = ?1 and stageId = ?2 and archivedAt is null and status = ?3", tenantId,
                stage.id, OpportunityStatus.OPEN);
            if (openCount > 0) {
                Map<String, Object> params = new LinkedHashMap<>();
                params.put(CrmResponseKey.Json.STAGE_ID, stage.id.toString());
                params.put(CrmResponseKey.Json.COUNT, openCount);
                throw CrmSupport.conflict(CrmErrorCode.CRM_STAGE_IN_USE, params);
            }
            if (Boolean.TRUE.equals(stage.isActive)) {
                stage.isActive = false;
                stage.updatedBy = actorId;
                stage.updatedAt = Instant.now();
                audit.recordDiff(tenantId, actorId, "PIPELINE_STAGE", stage.id, "is_active", true,
                    false, "DELETE");
            }
            return new DeletedDto(stageId, true);
        });
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    public CrmPipeline requirePipeline(UUID tenantId, UUID id) {
        if (id == null) {
            throw CrmSupport.notFound(CrmErrorCode.CRM_PIPELINE_NOT_FOUND, Map.of());
        }
        CrmPipeline pipeline = pipelines.find("tenantId = ?1 and id = ?2", tenantId, id)
            .firstResult();
        if (pipeline == null) {
            throw CrmSupport.notFound(CrmErrorCode.CRM_PIPELINE_NOT_FOUND,
                Map.of(CrmResponseKey.Json.PIPELINE_ID, id.toString()));
        }
        return pipeline;
    }

    private void unsetOtherDefaults(UUID tenantId, UUID exceptId, UUID actorId, Instant now) {
        for (CrmPipeline other : pipelines.find(
                "tenantId = ?1 and isDefault = true", tenantId).list()) {
            if (exceptId != null && exceptId.equals(other.id)) {
                continue;
            }
            other.isDefault = false;
            other.updatedBy = actorId;
            other.updatedAt = now;
        }
    }

    private static BigDecimal validateProbability(BigDecimal value, int min, String field) {
        if (value == null) {
            return CrmSupport.rate(BigDecimal.ZERO);
        }
        if (value.compareTo(BigDecimal.valueOf(min)) < 0) {
            throw CrmSupport.validation(field, "VALIDATION_MIN_VALUE", Map.of("min", min));
        }
        if (value.compareTo(new BigDecimal("100")) > 0) {
            throw CrmSupport.validation(field, "VALIDATION_MAX_VALUE", Map.of("max", 100));
        }
        return CrmSupport.rate(value);
    }

    private static com.fasterxml.jackson.databind.JsonNode validateGuardrails(
        com.fasterxml.jackson.databind.JsonNode guardrails) {
        if (guardrails == null || guardrails.isNull()) {
            return null;
        }
        if (!guardrails.isObject()) {
            throw CrmSupport.validation("guardrails", "VALIDATION_INVALID", Map.of());
        }
        com.fasterxml.jackson.databind.JsonNode required = guardrails.get(
            CrmResponseKey.Json.REQUIRED_FIELDS);
        if (required != null && !required.isArray()) {
            throw CrmSupport.validation("guardrails.required_fields", "VALIDATION_INVALID",
                Map.of());
        }
        return guardrails;
    }

    private PipelineDto toDto(CrmPipeline pipeline) {
        List<PipelineStageDto> stageDtos = stages.find(
                "tenantId = ?1 and pipelineId = ?2 order by sortOrder asc, code asc",
                pipeline.tenantId, pipeline.id).list().stream().map(CrmPipelineService::toStageDto)
            .toList();
        return new PipelineDto(pipeline.id, pipeline.code, pipeline.name, pipeline.isDefault,
            pipeline.isActive, pipeline.sortOrder, stageDtos, pipeline.createdAt,
            pipeline.updatedAt);
    }

    private static PipelineStageDto toStageDto(CrmPipelineStage s) {
        return new PipelineStageDto(s.id, s.pipelineId, s.code, s.name, s.sortOrder,
            s.winProbability, s.stageType == null ? null : s.stageType.name(), s.guardrails,
            s.isActive);
    }

    private static Map<String, Object> pipelineSummary(CrmPipeline p) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put(CrmResponseKey.Json.CODE, p.code);
        map.put(CrmResponseKey.Json.NAME, p.name);
        map.put(CrmResponseKey.Json.IS_DEFAULT, p.isDefault);
        return map;
    }

    private static Map<String, Object> stageSummary(CrmPipelineStage s) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put(CrmResponseKey.Json.CODE, s.code);
        map.put(CrmResponseKey.Json.NAME, s.name);
        map.put(CrmResponseKey.Json.STAGE_TYPE,
            s.stageType == null ? null : s.stageType.name());
        map.put(CrmResponseKey.Json.WIN_PROBABILITY, s.winProbability);
        return map;
    }
}
