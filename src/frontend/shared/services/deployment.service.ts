import { Injectable, inject, signal } from '@angular/core';
import { Observable, catchError, map, of, tap } from 'rxjs';
import { ApiService } from './api.service';
import { ApiResponse } from '../models';
import { DeploymentMode } from '../enums/deployment-mode.enum';
import { SetupState } from '../enums/setup-state.enum';

export interface DeploymentContext {
  mode: DeploymentMode;
  single_company: boolean;
  registration_enabled: boolean;
  show_tenant_switcher: boolean;
  platform_portal_enabled: boolean;
  support_mode_enabled: boolean;
  first_run_completed: boolean;
  company_name: string;
  product_name: string;
}

export interface SetupPluginSummary {
  total: number;
  active: number;
  pending: number;
  failed: number;
}

export interface SetupSupportMode {
  enabled: boolean;
  expires_at: string | null;
}

export interface SetupStatus {
  mode: DeploymentMode;
  state: SetupState;
  installed: boolean;
  first_run_completed: boolean;
  company_name: string | null;
  company_slug: string | null;
  admin_email_masked: string | null;
  app_version: string | null;
  bundle_version: string | null;
  bundle_digest: string | null;
  schema_version: string | null;
  plugins: SetupPluginSummary;
  support_mode: SetupSupportMode;
}

export interface FirstRunPayload {
  company_name: string;
  company_slug: string;
  admin_email: string;
  admin_full_name: string;
  admin_password: string;
  setup_token?: string;
}

export interface FirstRunResult {
  tenant_id: string;
  tenant_slug: string;
  admin_user_id: string;
  admin_email: string;
  state: SetupState;
  plugins_pending: boolean;
  already_completed: boolean;
  next_action: string;
}

export const DEFAULT_DEPLOYMENT_CONTEXT: DeploymentContext = {
  mode: DeploymentMode.SAAS,
  single_company: false,
  registration_enabled: true,
  show_tenant_switcher: true,
  platform_portal_enabled: false,
  support_mode_enabled: false,
  first_run_completed: true,
  company_name: 'Open-ERP',
  product_name: 'Open-ERP'
};

/**
 * Sprint 20 / DES-UI-S20-001 §3.1: deployment mode/bootstrap context.
 * Loaded once before the shell renders; a failure falls back to SaaS flags so an
 * older backend cannot break the login page. Never logs to console.error.
 */
@Injectable({ providedIn: 'root' })
export class DeploymentService {
  private api = inject(ApiService);

  readonly context = signal<DeploymentContext>(DEFAULT_DEPLOYMENT_CONTEXT);
  readonly status = signal<SetupStatus | null>(null);
  readonly loaded = signal<boolean>(false);

  load(): Observable<DeploymentContext> {
    if (this.loaded()) {
      return of(this.context());
    }
    return this.api.get<DeploymentContext>('/api/v1/deployment/context').pipe(
      map((response: ApiResponse<DeploymentContext>) => response.data ?? DEFAULT_DEPLOYMENT_CONTEXT),
      tap((context) => {
        this.context.set(context);
        this.loaded.set(true);
      }),
      catchError(() => {
        this.context.set(DEFAULT_DEPLOYMENT_CONTEXT);
        this.loaded.set(true);
        return of(DEFAULT_DEPLOYMENT_CONTEXT);
      })
    );
  }

  isSingleCompany(): boolean {
    return this.context().single_company;
  }

  companyName(): string {
    return this.context().company_name || 'Open-ERP';
  }

  loadStatus(): Observable<SetupStatus | null> {
    return this.api.get<SetupStatus>('/api/v1/setup/status').pipe(
      map((response: ApiResponse<SetupStatus>) => response.data ?? null),
      tap((status) => this.status.set(status)),
      catchError(() => {
        this.status.set(null);
        return of(null);
      })
    );
  }

  firstRun(payload: FirstRunPayload): Observable<FirstRunResult> {
    return this.api.post<FirstRunResult>('/api/v1/setup/first-run', payload).pipe(
      map((response: ApiResponse<FirstRunResult>) => response.data as FirstRunResult),
      tap(() => this.loaded.set(false))
    );
  }

  retryPlugins(): Observable<unknown> {
    return this.api.post('/api/v1/setup/plugins/retry', {});
  }
}
