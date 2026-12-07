import { Injectable, InjectionToken, inject } from '@angular/core';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Observable, catchError, throwError } from 'rxjs';
import { ApiErrorResponse, ApiResponse } from '../models';
import { TraceContextService } from './trace-context.service';

/**
 * Base URL for core/plugin API calls. Core provides the environment URL;
 * embedded plugins provide an empty string because the core gateway already
 * routes `/api/...`.
 */
export const API_BASE_URL = new InjectionToken<string>('API_BASE_URL', {
  providedIn: 'root',
  factory: () => ''
});

@Injectable({ providedIn: 'root' })
export class ApiService {
  private http = inject(HttpClient);
  private baseUrl = inject(API_BASE_URL);
  private trace = inject(TraceContextService);

  get<T>(path: string): Observable<ApiResponse<T>> {
    return this.http
      .get<ApiResponse<T>>(`${this.baseUrl}${path}`, this.traceOptions(path))
      .pipe(catchError(this.handleError));
  }

  post<T>(path: string, body: unknown): Observable<ApiResponse<T>> {
    return this.http
      .post<ApiResponse<T>>(`${this.baseUrl}${path}`, body, this.traceOptions(path, body))
      .pipe(catchError(this.handleError));
  }

  postForm<T>(path: string, form: FormData): Observable<ApiResponse<T>> {
    return this.http
      .post<ApiResponse<T>>(`${this.baseUrl}${path}`, form, this.traceOptions(path))
      .pipe(catchError(this.handleError));
  }

  put<T>(path: string, body: unknown): Observable<ApiResponse<T>> {
    return this.http
      .put<ApiResponse<T>>(`${this.baseUrl}${path}`, body, this.traceOptions(path, body))
      .pipe(catchError(this.handleError));
  }

  patch<T>(path: string, body: unknown): Observable<ApiResponse<T>> {
    return this.http
      .patch<ApiResponse<T>>(`${this.baseUrl}${path}`, body, this.traceOptions(path, body))
      .pipe(catchError(this.handleError));
  }

  delete<T>(path: string, body?: unknown): Observable<ApiResponse<T>> {
    const options: { body?: unknown; headers?: Record<string, string> } =
      body !== undefined ? { body } : {};
    const trace = this.trace.headersFor(`${this.baseUrl}${path}`, body);
    if (Object.keys(trace).length) {
      options.headers = trace;
    }
    return this.http
      .delete<ApiResponse<T>>(`${this.baseUrl}${path}`, options)
      .pipe(catchError(this.handleError));
  }

  /** W3C traceparent + safe correlation headers; empty when not applicable. */
  private traceOptions(path: string, body?: unknown): { headers?: Record<string, string> } {
    const headers = this.trace.headersFor(`${this.baseUrl}${path}`, body);
    return Object.keys(headers).length ? { headers } : {};
  }

  private handleError(error: unknown) {
    if (error instanceof HttpErrorResponse) {
      if (error.status === 401 && typeof window !== 'undefined') {
        const path = window.location.pathname;
        const isPublic = path.startsWith('/login') ||
          path.startsWith('/public') ||
          path.startsWith('/verify-email') ||
          path.startsWith('/reset-password');
        if (!isPublic) {
          localStorage.removeItem('openerp_token');
          localStorage.removeItem('openerp_refresh_token');
          localStorage.removeItem('openerp_session_id');
          localStorage.removeItem('openerp_user');
          window.dispatchEvent(new CustomEvent('openerp:session-expired'));
          const returnUrl = encodeURIComponent(path + window.location.search);
          window.location.href = `/login?expired=true&returnUrl=${returnUrl}`;
        }
      }
      if (error.error && typeof error.error === 'object' && (error.error as ApiErrorResponse).code) {
        return throwError(() => error.error as ApiErrorResponse);
      }
      const codeByStatus: Record<number, string> = {
        0: 'NETWORK_ERROR',
        400: 'VALIDATION_FAILED',
        401: 'UNAUTHORIZED',
        403: 'FORBIDDEN',
        404: 'NOT_FOUND',
        409: 'CONFLICT',
        423: 'AUTH_ACCOUNT_LOCKED',
        429: 'TOO_MANY_REQUESTS'
      };
      const code = codeByStatus[error.status] ?? 'INTERNAL_SERVER_ERROR';
      return throwError(() => ({ code, message: error.message } as ApiErrorResponse));
    }
    return throwError(() => error);
  }
}
