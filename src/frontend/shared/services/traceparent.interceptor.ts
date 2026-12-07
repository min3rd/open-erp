import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { TraceContextService } from './trace-context.service';

/**
 * Adds W3C `traceparent` (plus safe `X-Query-Id` / `X-Plugin-Key`
 * correlation) to Core API and plugin-runtime HTTP calls (AC-S19-31).
 *
 * `authHeaderInterceptor` (registered by plugins and Mobile) applies the same
 * headers; the Web app calls `ApiService`, which sets them explicitly. Headers
 * already set by the caller are never overwritten.
 */
export const traceparentInterceptor: HttpInterceptorFn = (req, next) => {
  const trace = inject(TraceContextService);
  const headers = trace.headersFor(req.url, req.body);
  const missing: Record<string, string> = {};
  for (const [key, value] of Object.entries(headers)) {
    if (!req.headers.has(key)) {
      missing[key] = value;
    }
  }
  return Object.keys(missing).length ? next(req.clone({ setHeaders: missing })) : next(req);
};
