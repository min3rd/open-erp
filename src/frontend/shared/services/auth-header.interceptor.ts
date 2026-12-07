import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, throwError } from 'rxjs';
import { TraceContextService } from './trace-context.service';

const TOKEN_KEY = 'openerp_token';
const REFRESH_TOKEN_KEY = 'openerp_refresh_token';
const SESSION_ID_KEY = 'openerp_session_id';
const USER_KEY = 'openerp_user';

/**
 * Attaches the caller credentials for standalone plugin UIs plus the W3C
 * `traceparent` correlation headers (AC-S19-31). If a 401 UNAUTHORIZED
 * response is returned (e.g. JWT expired after 15m), clears the session,
 * dispatches 'openerp:session-expired' and redirects to login (BUG-179).
 */
export const authHeaderInterceptor: HttpInterceptorFn = (req, next) => {
  const trace = inject(TraceContextService);
  const token = localStorage.getItem(TOKEN_KEY);
  const sessionId = localStorage.getItem(SESSION_ID_KEY);
  const publicPluginToken =
    typeof window !== 'undefined' ? (window as unknown as { __opPluginToken?: string }).__opPluginToken : undefined;

  const headers: Record<string, string> = {};
  if (publicPluginToken && req.url.includes('/api/v1/plugins/runtime/')) {
    // Anonymous public surfaces (e.g. kiosk) mint a short-lived, device-scoped
    // plugin token; prefer it over any stale core session on the same origin.
    headers['X-Plugin-Token'] = publicPluginToken;
  } else {
    if (token) {
      headers['Authorization'] = `Bearer ${token}`;
    }
    if (sessionId) {
      headers['X-Session-Id'] = sessionId;
    }
  }
  // Never overwrite a trace header a service already set (e.g. ApiService).
  for (const [key, value] of Object.entries(trace.headersFor(req.url, req.body))) {
    if (!req.headers.has(key)) {
      headers[key] = value;
    }
  }

  let authReq = Object.keys(headers).length ? req.clone({ setHeaders: headers }) : req;

  return next(authReq).pipe(
    catchError((error: unknown) => {
      if (error instanceof HttpErrorResponse && error.status === 401) {
        const isPublic = req.url.includes('/api/v1/public/') || req.url.includes('/api/v1/auth/');
        if (!isPublic && typeof window !== 'undefined') {
          localStorage.removeItem(TOKEN_KEY);
          localStorage.removeItem(REFRESH_TOKEN_KEY);
          localStorage.removeItem(SESSION_ID_KEY);
          localStorage.removeItem(USER_KEY);
          window.dispatchEvent(new CustomEvent('openerp:session-expired'));
          const currentPath = window.location.pathname;
          if (!currentPath.startsWith('/login') && !currentPath.startsWith('/public')) {
            const returnUrl = encodeURIComponent(currentPath + window.location.search);
            window.location.href = `/login?expired=true&returnUrl=${returnUrl}`;
          }
        }
      }
      return throwError(() => error);
    })
  );
};
