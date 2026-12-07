/**
 * Runtime feature flags for the plugin host.
 *
 * Extracted from `PluginHostService.featureFlag()` so the E2E rollback proof
 * (`e2e/harness/runtime-proof.ts`) can toggle the *real* flag semantics on the
 * same host instead of re-implementing the localStorage contract.
 *
 * `off` / `false` / `0` disable a flag; any other stored value keeps it on.
 * A storage failure keeps the caller-provided fallback.
 */
export type PluginFeatureFlag = 'shadowDom' | 'sharedRuntime';

export function pluginFeatureFlagKey(name: PluginFeatureFlag): string {
  return `openerp.feature.${name}`;
}

export function readPluginFeatureFlag(name: PluginFeatureFlag, fallback = true): boolean {
  try {
    const raw = localStorage.getItem(pluginFeatureFlagKey(name));
    if (raw === null) {
      return fallback;
    }
    return raw !== 'off' && raw !== 'false' && raw !== '0';
  } catch {
    return fallback;
  }
}
