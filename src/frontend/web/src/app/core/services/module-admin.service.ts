import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import {
  ApiResponse,
  ApiService,
  ListData,
  ModulePlatform,
  ResponseKey,
  TenantModuleStatus
} from '@shared';

/** DTO from `GET /api/v1/tenant/modules` (DES-API-S22-001 §5.1). */
export interface TenantModuleAdmin {
  module_key: string;
  name_key: string;
  description_key: string;
  version: string;
  status: TenantModuleStatus | string;
  enabled: boolean;
  default_enabled: boolean;
  dependencies: string[];
  dependents: string[];
  platforms: Array<ModulePlatform | string>;
  can_enable: boolean;
  can_disable: boolean;
  updated_at: string | null;
  row_version: number;
  /** Optional registry order when the backend includes it. */
  order?: number;
}

/** DTO from `GET /api/v1/platform/modules` (DES-API-S22-001 §5.3/§8.4). */
export interface PlatformModuleSummary {
  module_key: string;
  name_key: string;
  description_key: string;
  version: string;
  dependencies: string[];
  platforms: Array<ModulePlatform | string>;
  order: number;
  default_enabled: boolean;
}

/** DTO from `PUT /api/v1/tenant/modules/{moduleKey}` and platform variant. */
export interface TenantModuleStatusDto {
  module_key: string;
  status: TenantModuleStatus | string;
  previous_status?: TenantModuleStatus | string;
  row_version?: number;
  updated_at?: string | null;
}

export interface UpdateModuleStatusRequest {
  status: TenantModuleStatus;
  expected_version?: number;
}

@Injectable({ providedIn: 'root' })
export class ModuleAdminService {
  private api = inject(ApiService);

  getTenantModules(): Observable<ApiResponse<ListData<TenantModuleAdmin>>> {
    return this.api.get<ListData<TenantModuleAdmin>>('/api/v1/tenant/modules');
  }

  updateTenantModule(
    moduleKey: string,
    payload: UpdateModuleStatusRequest,
  ): Observable<ApiResponse<TenantModuleStatusDto>> {
    return this.api.put<TenantModuleStatusDto>(
      `/api/v1/tenant/modules/${encodeURIComponent(moduleKey)}`,
      this.statusPayload(payload),
    );
  }

  getPlatformModules(): Observable<ApiResponse<ListData<PlatformModuleSummary>>> {
    return this.api.get<ListData<PlatformModuleSummary>>('/api/v1/platform/modules');
  }

  getPlatformTenantModules(tenantId: string): Observable<ApiResponse<ListData<TenantModuleAdmin>>> {
    return this.api.get<ListData<TenantModuleAdmin>>(
      `/api/v1/platform/tenants/${encodeURIComponent(tenantId)}/modules`,
    );
  }

  updatePlatformTenantModule(
    tenantId: string,
    moduleKey: string,
    payload: UpdateModuleStatusRequest,
  ): Observable<ApiResponse<TenantModuleStatusDto>> {
    return this.api.put<TenantModuleStatusDto>(
      `/api/v1/platform/tenants/${encodeURIComponent(tenantId)}/modules/${encodeURIComponent(moduleKey)}`,
      this.statusPayload(payload),
    );
  }

  private statusPayload(payload: UpdateModuleStatusRequest): Record<string, unknown> {
    const body: Record<string, unknown> = {
      [ResponseKey.STATUS]: payload.status,
    };
    if (payload.expected_version !== undefined) {
      body['expected_version'] = payload.expected_version;
    }
    return body;
  }
}
