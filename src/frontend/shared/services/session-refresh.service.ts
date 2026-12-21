import { Injectable, inject } from '@angular/core';
import {
  HttpBackend,
  HttpContextToken,
  HttpErrorResponse,
  HttpHeaders,
  HttpRequest,
  HttpResponse,
} from '@angular/common/http';
import { Observable, defer, filter, finalize, firstValueFrom, of, shareReplay, throwError } from 'rxjs';
import { API_BASE_URL } from './api.service';

/** Marks a request that already retried once after a session refresh (ADR-S13-009 D6). */
export const AUTH_RETRIED = new HttpContextToken<boolean>(() => false);

export const SESSION_TOKEN_KEY = 'openerp_token';
export const SESSION_REFRESH_TOKEN_KEY = 'openerp_refresh_token';
export const SESSION_ID_KEY = 'openerp_session_id';
export const SESSION_USER_KEY = 'openerp_user';

export interface SessionRefreshDetail {
  access_token: string;
  refresh_token?: string;
  session_id?: string;
}

interface RefreshEnvelopeData {
  access_token?: string;
  refresh_token?: string;
  refresh_expires_in?: number;
  session_id?: string;
  expires_in?: number;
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

/**
 * Shared refresh coordinator (ADR-S13-009 D6 / BUG-765).
 *
 * - Per-app single-flight plus `navigator.locks` when available so the Core web
 *   app and an embedded module UI (two Angular apps on the same origin) do not
 *   rotate the same refresh token concurrently.
 * - Inside the lock the latest `openerp_refresh_token` is read from storage.
 * - Rotated `refresh_token` / `session_id` from `/api/v1/auth/refresh` are
 *   persisted and announced with `openerp:session-refresh` so AuthServices can
 *   update their signals.
 * - Refresh failure clears the four session keys and redirects to
 *   `/login?expired=true&returnUrl=...` exactly once.
 */
@Injectable({ providedIn: 'root' })
export class SessionRefreshService {
  private httpBackend = inject(HttpBackend);
  private baseUrl = inject(API_BASE_URL);

  /**
   * Refreshes the access token once (single-flight). `failedAccessToken` is the
   * token whose request returned 401; if another tab/app already rotated the
   * session the fresh stored token is returned without an extra network call.
   */
  refresh(failedAccessToken?: string | null): Observable<string> {
    if (typeof localStorage === 'undefined') {
      return throwError(() => ({ code: 'AUTH_REFRESH_TOKEN_INVALID_OR_REVOKED' }));
    }
    if (failedAccessToken) {
      const current = localStorage.getItem(SESSION_TOKEN_KEY);
      if (current && current !== failedAccessToken) {
        return of(current);
      }
    }
    if (refreshInFlight$) {
      return refreshInFlight$;
    }
    if (!localStorage.getItem(SESSION_REFRESH_TOKEN_KEY)) {
      this.expireSession();
      return throwError(() => ({ code: 'AUTH_REFRESH_TOKEN_INVALID_OR_REVOKED' }));
    }

    refreshInFlight$ = defer(() => this.runWithLock(failedAccessToken ?? null)).pipe(
      finalize(() => {
        refreshInFlight$ = null;
      }),
      shareReplay(1),
    );
    return refreshInFlight$;
  }

  /**
   * Clears the session storage, announces `openerp:session-expired` and sends
   * the browser to `/login?expired=true&returnUrl=...` at most once.
   */
  expireSession(): void {
    this.clearStorage();
    if (typeof window !== 'undefined') {
      window.dispatchEvent(new CustomEvent('openerp:session-expired'));
    }
    this.redirectOnce();
  }

  clearStorage(): void {
    if (typeof localStorage === 'undefined') {
      return;
    }
    localStorage.removeItem(SESSION_TOKEN_KEY);
    localStorage.removeItem(SESSION_REFRESH_TOKEN_KEY);
    localStorage.removeItem(SESSION_ID_KEY);
    localStorage.removeItem(SESSION_USER_KEY);
  }

  private redirectOnce(): void {
    if (typeof window === 'undefined' || redirecting) {
      return;
    }
    const path = window.location?.pathname ?? '';
    const publicPrefixes = ['/login', '/public', '/verify-email', '/reset-password'];
    if (publicPrefixes.some((prefix) => path.startsWith(prefix))) {
      return;
    }
    redirecting = true;
    const returnUrl = encodeURIComponent(path + (window.location.search || ''));
    window.location.href = `/login?expired=true&returnUrl=${returnUrl}`;
  }

  private async runWithLock(failedAccessToken: string | null): Promise<string> {
    const locks = typeof navigator !== 'undefined'
      ? (navigator as unknown as { locks?: WebLocksLike }).locks
      : undefined;
    if (locks && typeof locks.request === 'function') {
      return locks.request('openerp-session-refresh', () => this.performRefresh(failedAccessToken));
    }
    return this.performRefresh(failedAccessToken);
  }

  private async performRefresh(failedAccessToken: string | null): Promise<string> {
    if (failedAccessToken) {
      const current = localStorage.getItem(SESSION_TOKEN_KEY);
      if (current && current !== failedAccessToken) {
        return current;
      }
    }
    const refreshToken = localStorage.getItem(SESSION_REFRESH_TOKEN_KEY);
    if (!refreshToken) {
      this.expireSession();
      throw { code: 'AUTH_REFRESH_TOKEN_INVALID_OR_REVOKED' };
    }
    try {
      const request = new HttpRequest(
        'POST',
        `${this.baseUrl}/api/v1/auth/refresh`,
        { refresh_token: refreshToken },
        { headers: new HttpHeaders({ 'Content-Type': 'application/json' }) },
      );
      // Angular 22 FetchBackend emits `HttpEventType.Sent` (type 0) before the
      // response; only the final `HttpResponse` carries the refresh payload.
      const response = await firstValueFrom(
        this.httpBackend.handle(request).pipe(
          filter((event): event is HttpResponse<RefreshEnvelope> => event instanceof HttpResponse),
        ),
      );
      const body = response.body;
      const data: RefreshEnvelopeData | undefined = body?.data ?? (body as RefreshEnvelopeData | undefined);
      const accessToken = data?.access_token;
      if (!accessToken) {
        throw { code: 'AUTH_REFRESH_TOKEN_INVALID_OR_REVOKED' };
      }
      localStorage.setItem(SESSION_TOKEN_KEY, accessToken);
      if (data?.refresh_token) {
        localStorage.setItem(SESSION_REFRESH_TOKEN_KEY, data.refresh_token);
      }
      if (data?.session_id) {
        localStorage.setItem(SESSION_ID_KEY, data.session_id);
      }
      redirecting = false;
      if (typeof window !== 'undefined') {
        const detail: SessionRefreshDetail = {
          access_token: accessToken,
          refresh_token: data?.refresh_token,
          session_id: data?.session_id,
        };
        window.dispatchEvent(new CustomEvent('openerp:session-refresh', { detail }));
      }
      return accessToken;
    } catch (error) {
      // Only an explicit auth rejection (400/401/403) or an invalid refresh
      // payload clears the session; transient network/5xx errors must not.
      if (
        error instanceof HttpErrorResponse
        && error.status !== 400
        && error.status !== 401
        && error.status !== 403
      ) {
        throw error;
      }
      this.expireSession();
      if (error instanceof HttpErrorResponse) {
        throw { code: 'AUTH_REFRESH_TOKEN_INVALID_OR_REVOKED' };
      }
      throw error;
    }
  }
}
