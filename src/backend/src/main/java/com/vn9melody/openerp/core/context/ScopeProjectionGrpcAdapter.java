package com.vn9melody.openerp.core.context;

import com.vn9melody.openerp.core.api.ApiException;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Typed data-plane adapter for {@code ScopeProjectionService} (DES-API 1.7
 * §20.1, proto package {@code openerp.crossplugin.v1}). Replaces the removed
 * REST data paths for scope-projection upsert/delete/rebuild and department
 * closure replacement (see the deletion list in DES-API 1.7 §20.3).
 *
 * <p>The tenant comes only from verified gRPC metadata (mTLS/service token),
 * never from a client-supplied path parameter; {@code user_id} is a typed
 * message field. Transport binding to the generated {@code *Grpc.*ImplBase} is
 * pending REFACTOR-10's canonical {@code cross_plugin_v1.proto}; this class is
 * the transport-agnostic typed stub and delegates to the existing
 * {@link ScopeProjectionService} so no business logic is duplicated.</p>
 */
@ApplicationScoped
public class ScopeProjectionGrpcAdapter {

    /** Verified metadata supplied by the future gRPC identity interceptor. */
    public record GrpcCaller(UUID tenantId, String pluginKey, String traceId) {
        public GrpcCaller {
            if (tenantId == null) {
                throw new ApiException(401, "TENANT_CONTEXT_REQUIRED", "tenant metadata is required");
            }
            if (pluginKey == null || pluginKey.isBlank()) {
                throw new ApiException(401, "UNAUTHORIZED", "plugin_key metadata is required");
            }
        }
    }

    /** Mirrors proto {@code ScopeProjectionUpsert}. */
    public record UpsertCommand(UUID userId, UUID primaryBranchId, UUID primaryDepartmentId,
                                Set<UUID> memberBranchIds, Set<UUID> managedBranchIds,
                                Set<UUID> departmentIds, long version) {}

    /** Mirrors proto {@code ClosureEdge}. */
    public record ClosureEdge(String ancestorId, String descendantId, int depth) {}

    /** Mirrors proto {@code DepartmentClosureReplace}. */
    public record ReplaceClosureCommand(List<ClosureEdge> edges) {}

    /** Mirrors proto {@code ScopeProjectionAck}. */
    public record Ack(String code, boolean applied) {}

    @Inject
    ScopeProjectionService service;

    public Ack upsert(GrpcCaller caller, UpsertCommand command) {
        require(command);
        service.upsert(caller.tenantId(), command.userId(),
                new ScopeProjectionService.Projection(
                        command.primaryBranchId(), command.primaryDepartmentId(),
                        orEmpty(command.memberBranchIds()), orEmpty(command.managedBranchIds()),
                        orEmpty(command.departmentIds())),
                command.version());
        return new Ack("CORE_SCOPE_PROJECTION_UPSERTED", true);
    }

    public Ack delete(GrpcCaller caller, UUID userId) {
        if (userId == null) {
            throw new ApiException(400, "VALIDATION_REQUIRED", "user_id is required");
        }
        service.delete(caller.tenantId(), userId);
        return new Ack("CORE_SCOPE_PROJECTION_DELETED", true);
    }

    public Ack replaceClosure(GrpcCaller caller, ReplaceClosureCommand command) {
        List<Object[]> edges = new ArrayList<>();
        if (command != null && command.edges() != null) {
            for (ClosureEdge edge : command.edges()) {
                if (edge.ancestorId() != null && edge.descendantId() != null) {
                    edges.add(new Object[]{UUID.fromString(edge.ancestorId()),
                            UUID.fromString(edge.descendantId()), edge.depth()});
                }
            }
        }
        service.replaceClosure(caller.tenantId(), edges);
        return new Ack("CORE_DEPARTMENT_CLOSURE_UPDATED", true);
    }

    public Ack rebuild(GrpcCaller caller) {
        service.rebuildFromLegacy(caller.tenantId());
        return new Ack("CORE_SCOPE_PROJECTION_REBUILT", true);
    }

    private static void require(UpsertCommand command) {
        if (command == null || command.userId() == null) {
            throw new ApiException(400, "VALIDATION_REQUIRED", "user_id is required");
        }
    }

    private static Set<UUID> orEmpty(Set<UUID> values) {
        return values == null ? Set.of() : values;
    }
}
