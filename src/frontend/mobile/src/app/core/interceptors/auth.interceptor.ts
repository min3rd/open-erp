import {
  HttpBackend,
  HttpErrorResponse,
  HttpHeaders,
  HttpInterceptorFn,
  HttpRequest,
  HttpResponse
} from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { Observable, catchError, defer, filter, finalize, firstValueFrom, of, shareReplay, switchMap, throwError } from 'rxjs';
import { AUTH_RETRIED } from '@shared';
import { environment } from '../../../environments/environment';
import { STORAGE_KEY_SESSION_ID, STORAGE_KEY_TENANT_TOKEN } from '../storage-keys';

const REFRESH_TOKEN_KEY = 'openerp_refresh_token';
const USER_KEY = 'openerp_user';

interface RefreshEnvelopeData {
  access_token?: string;
  refresh_token?: string;
  session_id?: string;
}

interface RefreshEnvelope {
  data?: RefreshEnvelopeData;
  access_token?: string;
  refresh_token?: string;
  session_id?: string;
}

interface WebLocksLike {
  request(name: string, callback: () => Promise<string>): Promise<string>;
}

let refreshInFlight$: Observable<string> | null = null;
let redirecting = false;

/** Public auth endpoints must never receive a stale token or session header. */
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

function clearSessionAndRedirect(router: Router): void {
  localStorage.removeItem(STORAGE_KEY_TENANT_TOKEN);
  localStorage.removeItem(REFRESH_TOKEN_KEY);
  localStorage.removeItem(STORAGE_KEY_SESSION_ID);
  localStorage.removeItem(USER_KEY);
  window.dispatchEvent(new CustomEvent('openerp:session-expired'));
  if (redirecting || router.url.startsWith('/login')) {
    return;
  }
  redirecting = true;
  void router.navigate(['/login'], { queryParams: { expired: 'true' } });
}

async function performRefresh(httpBackend: HttpBackend, failedToken: string | null): Promise<string> {
  if (failedToken) {
    const current = localStorage.getItem(STORAGE_KEY_TENANT_TOKEN);
    if (current && current !== failedToken) {
      return current;
    }
  }
  const refreshToken = localStorage.getItem(REFRESH_TOKEN_KEY);
  if (!refreshToken) {
    throw { code: 'AUTH_REFRESH_TOKEN_INVALID_OR_REVOKED' };
  }
  const request = new HttpRequest(
    'POST',
    `${environment.apiBaseUrl}/api/v1/auth/refresh`,
    { refresh_token: refreshToken },
    { headers: new HttpHeaders({ 'Content-Type': 'application/json' }) }
  );
  // Angular 22 FetchBackend emits `HttpEventType.Sent` before the response;
  // only the final `HttpResponse` carries the refresh payload.
  const response = await firstValueFrom(
    httpBackend.handle(request).pipe(
      filter((event): event is HttpResponse<RefreshEnvelope> => event instanceof HttpResponse)
    )
  );
  const body = response.body;
  const data: RefreshEnvelopeData | undefined = body?.data ?? (body as RefreshEnvelopeData | undefined);
  const accessToken = data?.access_token;
  if (!accessToken) {
    throw { code: 'AUTH_REFRESH_TOKEN_INVALID_OR_REVOKED' };
  }
  localStorage.setItem(STORAGE_KEY_TENANT_TOKEN, accessToken);
  if (data?.refresh_token) {
    localStorage.setItem(REFRESH_TOKEN_KEY, data.refresh_token);
  }
  if (data?.session_id) {
    localStorage.setItem(STORAGE_KEY_SESSION_ID, data.session_id);
  }
  redirecting = false;
  window.dispatchEvent(new CustomEvent('openerp:session-refresh', {
    detail: {
      access_token: accessToken,
      refresh_token: data?.refresh_token,
      session_id: data?.session_id,
    },
  }));
  return accessToken;
}

async function runWithLock(httpBackend: HttpBackend, failedToken: string | null): Promise<string> {
  const locks = typeof navigator !== 'undefined'
    ? (navigator as unknown as { locks?: WebLocksLike }).locks
    : undefined;
  if (locks && typeof locks.request === 'function') {
    return locks.request('openerp-session-refresh', () => performRefresh(httpBackend, failedToken));
  }
  return performRefresh(httpBackend, failedToken);
}

function requestRefresh(httpBackend: HttpBackend, failedToken: string | null): Observable<string> {
  if (failedToken) {
    const current = localStorage.getItem(STORAGE_KEY_TENANT_TOKEN);
    if (current && current !== failedToken) {
      return of(current);
    }
  }
  if (refreshInFlight$) {
    return refreshInFlight$;
  }
  refreshInFlight$ = defer(() => runWithLock(httpBackend, failedToken)).pipe(
    finalize(() => {
      refreshInFlight$ = null;
    }),
    shareReplay(1)
  );
  return refreshInFlight$;
}

/**
 * Attaches the tenant token (and session id) to every non-public request so the
 * **shared** library services (e.g. `CatalogService` used by the catalogue
 * picker and the mobile browse page) are authenticated exactly like the
 * app-local `ApiService` calls, and recovers expired sessions via refresh.
 *
 * ADR-S13-009 D10 / BUG-765: rotated `refresh_token`/`session_id` are persisted,
 * `openerp:session-refresh` updates AuthService signals, and a failed refresh
 * clears the session and routes to `/login?expired=true` exactly once.
 */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const httpBackend = inject(HttpBackend);
  const router = inject(Router);

  const token = localStorage.getItem(STORAGE_KEY_TENANT_TOKEN);
  const sessionId = localStorage.getItem(STORAGE_KEY_SESSION_ID);
  const isPublicAuthRequest = PUBLIC_AUTH_PATHS.some((path) => req.url.includes(path));
  const callerProvidedAuth = req.headers.has('Authorization');

  let authReq = req;
  if (!isPublicAuthRequest && !callerProvidedAuth && (token || sessionId)) {
    const headers: Record<string, string> = {};
    if (token) {
      headers['Authorization'] = `Bearer ${token}`;
    }
    if (sessionId) {
      headers['X-Session-Id'] = sessionId;
    }
    authReq = req.clone({ setHeaders: headers });
  }

  return next(authReq).pipe(
    catchError((error: unknown) => {
      const isUnauthorized = error instanceof HttpErrorResponse && error.status === 401;
      const isAuthEndpoint = req.url.includes('/api/v1/auth/');
      const isPublicEndpoint = req.url.includes('/api/v1/public/');

      if (isPublicEndpoint) {
        return throwError(() => error);
      }

      if (!isUnauthorized || isAuthEndpoint || callerProvidedAuth) {
        return throwError(() => error);
      }

      if (req.context.get(AUTH_RETRIED)) {
        clearSessionAndRedirect(router);
        return throwError(() => ({ code: 'AUTH_REFRESH_TOKEN_INVALID_OR_REVOKED' }));
      }

      return requestRefresh(httpBackend, token).pipe(
        catchError(() => {
          clearSessionAndRedirect(router);
          return throwError(() => ({ code: 'AUTH_REFRESH_TOKEN_INVALID_OR_REVOKED' }));
        }),
        switchMap((newToken) => {
          const retryHeaders: Record<string, string> = { Authorization: `Bearer ${newToken}` };
          const newSessionId = localStorage.getItem(STORAGE_KEY_SESSION_ID);
          if (newSessionId) {
            retryHeaders['X-Session-Id'] = newSessionId;
          }
          return next(authReq.clone({
            setHeaders: retryHeaders,
            context: authReq.context.set(AUTH_RETRIED, true)
          }));
        })
      );
    })
  );
};
