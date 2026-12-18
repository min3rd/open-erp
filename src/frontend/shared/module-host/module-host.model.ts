import { IconNameValue } from '../enums';
import { ModulePlatform, TenantModuleStatus } from './module-key';

/** Additive manifest field declared by a module for grouped settings menus. */
export interface ModuleHostMenuChild {
  route?: string;
  title_key?: string;
  icon?: IconNameValue;
  permission?: string;
  itemId?: string;
  order?: number;
}

/** A module screen mounted by the fixed Core host (`/api/v1/modules/ui-manifest`). */
export interface ModuleHostScreen {
  module_key: string;
  route: string;
  title_key: string;
  permission?: string | null;
  order?: number;
  render_mode?: string;
  /** Same-origin static bundle path, e.g. `/modules/<key>/main.js`. */
  entry?: string;
  tag_name?: string;
  platforms?: Array<ModulePlatform | string>;
  read_only?: boolean;
  /** Host mount isolation; defaults to Light DOM. */
  isolation?: 'shadow' | 'light' | null;
  /** Optional menu children (Sprint 13 additive manifest field). */
  children?: ReadonlyArray<ModuleHostMenuChild>;
  icon?: IconNameValue;
  itemId?: string;
}

/** A component contributed by a module into a Core- or module-hosted slot. */
export interface ModuleHostContribution {
  contribution_id?: string;
  /** Legacy alias accepted while older manifests are still served. */
  id?: string;
  module_key: string;
  title_key: string;
  render_mode?: string;
  entry: string;
  tag_name?: string;
  platforms?: Array<ModulePlatform | string>;
  isolation?: 'shadow' | 'light' | null;
  icon?: string;
  permission?: string | null;
  order?: number;
  contract_version?: string;
}

export interface ModuleHostSlotHost {
  type?: 'CORE' | 'MODULE';
  module_key?: string;
  contract_version?: string;
}

export interface ModuleHostSlot {
  slot_code: string;
  host?: string | ModuleHostSlotHost;
  contributions: ModuleHostContribution[];
}

/** Module summary returned in the UI manifest `modules[]`. */
export interface ModuleUiModuleSummary {
  module_key: string;
  name_key: string;
  description_key: string;
  version?: string;
  entry?: string;
  platforms?: Array<ModulePlatform | string>;
  order?: number;
}

export interface ModuleUiManifest {
  contract_version?: string;
  modules?: ModuleUiModuleSummary[];
  screens: ModuleHostScreen[];
  slots: ModuleHostSlot[];
}

/** Module summary returned by `GET /api/v1/modules` (DES-API-S22-001 §3). */
export interface ModuleSummary {
  module_key: string;
  name_key: string;
  description_key: string;
  version?: string;
  status: TenantModuleStatus | string;
  enabled: boolean;
  default_enabled?: boolean;
  dependencies?: string[];
  platforms?: Array<ModulePlatform | string>;
  order?: number;
}

export interface ModuleTenantSummary {
  id: string;
  name: string;
  slug?: string;
  role?: string;
  status?: string;
  is_default?: boolean;
}

/** Context passed to every module contribution. Data is serializable; actions are callbacks. */
export interface ModuleContext {
  module_key?: string;
  theme: 'light' | 'dark';
  language: string;
  direction: 'ltr' | 'rtl';
  tenant: { id: string; name: string } | null;
  user: { id: string; name: string; email: string } | null;
  permissions: string[];
  apiBaseUrl: string;
  /** Tenants available to the current user, for the account-menu switcher. */
  tenants?: ModuleTenantSummary[];
  /** Host-owned switch; modules never handle tenant tokens themselves. */
  switchTenant?: (tenantId: string) => Promise<void>;
  navigate?: (path: string) => void;
  notify?: (payload: ModuleNotifyPayload) => void;
  resize?: () => void;
  /** Short-lived public surface token for anonymous module surfaces (form/kiosk). */
  token?: string;
}

export interface ModuleNotifyPayload {
  level: 'info' | 'success' | 'warning' | 'error';
  code: string;
  params?: Record<string, unknown>;
}

// Route payload types live in their own module; re-exported here so loaders
// can keep importing the host model alongside the host contract.
export type {
  ModuleRouteChangePayload,
  ModuleRouteChangeV1,
  ModuleRouteChangeV2,
  ModuleRouteErrorCode,
  ModuleRouteSource,
  ModuleRouteTarget,
  ModuleRouteValidation,
} from './module-route';
