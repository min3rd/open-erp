import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, switchMap, throwError } from 'rxjs';
import { TraceContextService } from './trace-context.service';
import {
  AUTH_RETRIED,
  SESSION_ID_KEY,
  SESSION_TOKEN_KEY,
  SessionRefreshService,
} from './session-refresh.service';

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
 * public API paths never receive the tenant access token. A protective 401
 * triggers exactly one refresh through the shared `SessionRefreshService`
 * (single-flight, rotated refresh token persisted) and one retry of the
 * original request (ADR-S13-009 D7 / BUG-765); only a failed refresh clears
 * the session and redirects to login.
 */
export const authHeaderInterceptor: HttpInterceptorFn = (req, next) => {
  const trace = inject(TraceContextService);
  const sessionRefresh = inject(SessionRefreshService);
  const token = localStorage.getItem(SESSION_TOKEN_KEY);
  const sessionId = localStorage.getItem(SESSION_ID_KEY);
  const isPublicRequest = isPublicApi(req.url);
  const isAuthRequest = req.url.includes('/api/v1/auth/');
  const callerProvidedAuth = req.headers.has('Authorization');

  const headers: Record<string, string> = {};
  if (!callerProvidedAuth && !isPublicRequest && !isAuthRequest && token) {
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
  const canRefresh = !isPublicRequest && !isAuthRequest && !callerProvidedAuth;

  return next(authReq).pipe(
    catchError((error: unknown) => {
      if (!(error instanceof HttpErrorResponse) || error.status !== 401 || !canRefresh) {
        return throwError(() => error);
      }
      if (req.context.get(AUTH_RETRIED)) {
        // Retry also returned 401: clear/redirect once and stop.
        sessionRefresh.expireSession();
        return throwError(() => ({ code: 'AUTH_REFRESH_TOKEN_INVALID_OR_REVOKED' }));
      }
      return sessionRefresh.refresh(token).pipe(
        catchError(() => throwError(() => ({ code: 'AUTH_REFRESH_TOKEN_INVALID_OR_REVOKED' }))),
        switchMap((newToken) => {
          const retryHeaders: Record<string, string> = { Authorization: `Bearer ${newToken}` };
          const newSessionId = localStorage.getItem(SESSION_ID_KEY);
          if (newSessionId) {
            retryHeaders['X-Session-Id'] = newSessionId;
          }
          return next(authReq.clone({
            setHeaders: retryHeaders,
            context: authReq.context.set(AUTH_RETRIED, true),
          }));
        }),
      );
    }),
  );
};
