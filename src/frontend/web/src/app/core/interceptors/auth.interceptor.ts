import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, switchMap, throwError } from 'rxjs';
import {
  AUTH_RETRIED,
  SESSION_ID_KEY,
  SESSION_TOKEN_KEY,
  SessionRefreshService,
} from '@shared';
import { IMPERSONATION_SESSION_KEY, IMPERSONATION_TOKEN_KEY } from '../services/impersonation.service';

function clearImpersonationAndRedirect(router: Router): void {
  localStorage.removeItem(IMPERSONATION_TOKEN_KEY);
  localStorage.removeItem(IMPERSONATION_SESSION_KEY);
  window.dispatchEvent(new CustomEvent('openerp:impersonation-ended'));
  if (!router.url.startsWith('/platform/tenants')) {
    router.navigate(['/platform/tenants']);
  }
}

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const router = inject(Router);
  const sessionRefresh = inject(SessionRefreshService);

  const impersonationToken = localStorage.getItem(IMPERSONATION_TOKEN_KEY);
  const token = impersonationToken || localStorage.getItem(SESSION_TOKEN_KEY);
  const sessionId = impersonationToken ? null : localStorage.getItem(SESSION_ID_KEY);

  // Public auth endpoints must never receive a stale access token / session header,
  // otherwise the backend security layer rejects the request before it reaches the endpoint.
  const PUBLIC_AUTH_PATHS = [
    '/api/v1/auth/login',
    '/api/v1/auth/register/',
    '/api/v1/auth/verify-email',
    '/api/v1/auth/forgot-password',
    '/api/v1/auth/reset-password',
    '/api/v1/auth/refresh',
    '/api/v1/auth/resend-verification',
    '/api/v1/auth/2fa/verify-login',
    '/api/v1/auth/select-tenant',
    '/api/v1/public/'
  ];
  const isPublicAuthRequest = PUBLIC_AUTH_PATHS.some((path) => req.url.includes(path));

  let authReq = req;
  if (!isPublicAuthRequest && (token || sessionId)) {
    const headers: Record<string, string> = {};
    if (token) headers['Authorization'] = `Bearer ${token}`;
    if (sessionId) headers['X-Session-Id'] = sessionId;
    authReq = req.clone({ setHeaders: headers });
  }

  return next(authReq).pipe(
    catchError((error: unknown) => {
      const isUnauthorized = error instanceof HttpErrorResponse && error.status === 401;
      const isAuthEndpoint = req.url.includes('/api/v1/auth/');
      const isPublicSession = req.url.includes('/api/v1/public/');

      if (isPublicSession) {
        return throwError(() => error);
      }

      if (impersonationToken) {
        if (isUnauthorized) {
          clearImpersonationAndRedirect(router);
        }
        return throwError(() => error);
      }

      if (!isUnauthorized || isAuthEndpoint) {
        return throwError(() => error);
      }

      if (req.context.get(AUTH_RETRIED)) {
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
        })
      );
    })
  );
};
