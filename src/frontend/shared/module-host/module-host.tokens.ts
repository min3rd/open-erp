import { InjectionToken } from '@angular/core';

export type ModulePermissionChecker = (permission?: string) => boolean;

export const MODULE_PERMISSION_CHECKER = new InjectionToken<ModulePermissionChecker>(
  'MODULE_PERMISSION_CHECKER',
  { providedIn: 'root', factory: () => () => true }
);

/**
 * @deprecated Sprint 22 compatibility alias kept only for module UIs that still
 * import the legacy token name. New code must use `MODULE_PERMISSION_CHECKER`.
 * Both constants reference the same InjectionToken instance, so providers and
 * injectors stay compatible during the transition.
 */
export const PLUGIN_PERMISSION_CHECKER = MODULE_PERMISSION_CHECKER;

/** @deprecated Use `ModulePermissionChecker`. */
export type PluginPermissionChecker = ModulePermissionChecker;
