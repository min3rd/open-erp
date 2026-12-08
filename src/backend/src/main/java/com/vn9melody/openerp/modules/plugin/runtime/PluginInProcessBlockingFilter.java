package com.vn9melody.openerp.modules.plugin.runtime;

import io.smallrye.common.annotation.Blocking;
import jakarta.annotation.Priority;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.ext.Provider;

/**
 * Sprint 20 / FEAT-68 (TASK-591): forces in-process plugin requests onto a
 * worker thread. Plugin resources are synchronous and call the blocking data
 * gateway; RESTEasy Reactive otherwise runs them on an IO thread after the
 * pre-matching gate rewrites the URI.
 */
@Provider
@ApplicationScoped
@Blocking
@Priority(Priorities.AUTHENTICATION + 1)
public class PluginInProcessBlockingFilter implements ContainerRequestFilter {

    @Override
    public void filter(ContainerRequestContext requestContext) {
        // Marker filter: the @Blocking annotation is the behaviour.
    }
}
