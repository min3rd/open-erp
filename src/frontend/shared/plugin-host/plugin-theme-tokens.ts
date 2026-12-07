/**
 * CSS custom properties the host copies into an Open Shadow DOM mount.
 *
 * Custom properties inherit through the shadow boundary, but a plugin stylesheet
 * that defines its own `:root` block can shadow inherited values. Copying the
 * live tokens onto the mounted element makes the theme deterministic after a
 * runtime light/dark or theme switch.
 */
export const PLUGIN_THEME_TOKENS = [
  '--op-surface',
  '--op-surface-muted',
  '--op-surface-raised',
  '--op-text',
  '--op-text-muted',
  '--op-border',
  '--op-accent',
  '--op-accent-contrast',
  '--op-danger',
  '--op-warning',
  '--op-success',
  '--op-topbar-bg',
  '--op-topbar-text',
  '--op-topbar-border',
  '--op-sidebar-bg',
  '--op-sidebar-text',
  '--op-sidebar-active-bg',
  '--op-sidebar-active-text',
  '--op-radius-control',
  '--op-radius-container',
  '--op-radius-inline',
  '--op-panel-shadow',
  '--op-duration-fast',
  '--op-duration-base',
  '--op-duration-slow',
  '--op-ease-standard',
  '--op-ease-decelerate',
  '--op-ease-accelerate',
  '--op-stagger-step',
  '--color-surface',
  '--color-surface-muted',
  '--color-surface-raised',
  '--color-ink',
  '--color-muted',
  '--color-default',
  '--color-accent',
  '--color-accent-contrast',
  '--color-danger',
  '--color-warning',
  '--color-success',
  '--color-topbar',
  '--color-topbar-text',
  '--color-topbar-border',
  '--color-sidebar',
  '--color-sidebar-text',
  '--color-sidebar-active',
  '--color-sidebar-active-text',
] as const;

/** Copies the live host tokens onto the element mounted inside a shadow root. */
export function copyPluginThemeTokens(element: HTMLElement): void {
  if (typeof getComputedStyle === 'undefined') {
    return;
  }
  const styles = getComputedStyle(document.documentElement);
  for (const token of PLUGIN_THEME_TOKENS) {
    const value = styles.getPropertyValue(token).trim();
    if (value) {
      element.style.setProperty(token, value);
    }
  }
  const colorScheme = styles.getPropertyValue('color-scheme').trim();
  if (colorScheme) {
    element.style.setProperty('color-scheme', colorScheme);
  }
}

/** Shared base style so the shadow host mirrors the light-DOM sizing contract. */
export function appendPluginShadowBaseStyle(root: ShadowRoot): void {
  const style = document.createElement('style');
  style.setAttribute('data-op-plugin-host', '');
  style.textContent = `
    :host {
      display: block;
      width: 100%;
      height: 100%;
      color: var(--op-text, inherit);
      font-family: inherit;
      font-size: inherit;
      background: transparent;
    }
  `;
  root.appendChild(style);
}
