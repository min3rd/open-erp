import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, throwError } from 'rxjs';
import { TraceContextService } from './trace-context.service';

const TOKEN_KEY = 'openerp_token';
const REFRESH_TOKEN_KEY = 'openerp_refresh_token';
const SESSION_ID_KEY = 'openerp_session_id';
const USER_KEY = 'openerp_user';

const PUBLIC_API_PREFIXES = [
  '/api/v1/public/',
  '/api/v1/form/public/',
  '/api/v1/attendance/kiosks/',
  '/api/v1/doctpl/signed-documents/',
];

function isPublicApi(url: string): boolean {
  return PUBLIC_API_PREFIXES.some((prefix) => url.includes(prefix));
}

/**
 * Attaches the caller credentials for module UIs plus the W3C `traceparent`
 * correlation headers (AC-S19-31).
 *
 * Module public surfaces send their own short-lived Bearer token on the
 * request, so an existing `Authorization` header is never overwritten and
 * public API paths never receive the tenant access token. If a 401 response
 * comes from a protected endpoint (e.g. JWT expired after 15m), the session is
 * cleared, `openerp:session-expired` is dispatched and the browser redirects
 * to login (BUG-179).
 */
export const authHeaderInterceptor: HttpInterceptorFn = (req, next) => {
  const trace = inject(TraceContextService);
  const token = localStorage.getItem(TOKEN_KEY);
  const sessionId = localStorage.getItem(SESSION_ID_KEY);
  const isPublicRequest = isPublicApi(req.url);
  const isAuthRequest = req.url.includes('/api/v1/auth/');

  const headers: Record<string, string> = {};
  if (!req.headers.has('Authorization') && !isPublicRequest && !isAuthRequest && token) {
    headers['Authorization'] = `Bearer ${token}`;
  }
  if (!req.headers.has('X-Session-Id') && !isPublicRequest && !isAuthRequest && sessionId) {
    headers['X-Session-Id'] = sessionId;
  }
  // Never overwrite a trace header a service already set (e.g. ApiService).
  for (const [key, value] of Object.entries(trace.headersFor(req.url, req.body))) {
    if (!req.headers.has(key)) {
      headers[key] = value;
    }
  }

  const authReq = Object.keys(headers).length ? req.clone({ setHeaders: headers }) : req;

  return next(authReq).pipe(
    catchError((error: unknown) => {
      if (error instanceof HttpErrorResponse && error.status === 401 && !isPublicRequest) {
        const isPublicPath = req.url.includes('/api/v1/public/') || req.url.includes('/api/v1/auth/');
        if (!isPublicPath && typeof window !== 'undefined') {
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
