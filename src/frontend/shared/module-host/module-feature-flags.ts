/**
 * Runtime feature flags for the module host.
 *
 * `off` / `false` / `0` disable a flag; any other stored value keeps it on.
 * A storage failure keeps the caller-provided fallback.
 */
export type ModuleFeatureFlag = 'shadowDom' | 'sharedRuntime';

export function moduleFeatureFlagKey(name: ModuleFeatureFlag): string {
  return `openerp.feature.${name}`;
}

export function readModuleFeatureFlag(name: ModuleFeatureFlag, fallback = true): boolean {
  try {
    const raw = localStorage.getItem(moduleFeatureFlagKey(name));
    if (raw === null) {
      return fallback;
    }
    return raw !== 'off' && raw !== 'false' && raw !== '0';
  } catch {
    return fallback;
  }
}
