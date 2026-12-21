/**
 * Shared focus-trap helper used by `app-drawer` and off-canvas navigation
 * panels (DES-UI-S13-003 §2.1 / §10). Keeps focus inside a container while a
 * modal surface is open and returns Tab/Shift+Tab to the edges.
 */
export const FOCUSABLE_SELECTOR = [
  'a[href]',
  'button:not([disabled])',
  'textarea:not([disabled])',
  'input:not([disabled]):not([type="hidden"])',
  'select:not([disabled])',
  '[tabindex]:not([tabindex="-1"])'
].join(', ');

export function getFocusableElements(container: HTMLElement | null | undefined): HTMLElement[] {
  if (!container) {
    return [];
  }
  return Array.from(container.querySelectorAll<HTMLElement>(FOCUSABLE_SELECTOR))
    .filter(element => !element.hasAttribute('disabled') && element.tabIndex !== -1);
}

export function focusFirstElement(container: HTMLElement | null | undefined): void {
  const [first] = getFocusableElements(container);
  first?.focus();
}

/** Handles Tab/Shift+Tab inside `container`; returns true when it trapped. */
export function trapTabKey(event: KeyboardEvent, container: HTMLElement | null | undefined): boolean {
  if (!container) {
    return false;
  }
  const focusables = getFocusableElements(container);
  if (focusables.length === 0) {
    event.preventDefault();
    container.focus();
    return true;
  }
  const first = focusables[0];
  const last = focusables[focusables.length - 1];
  const active = document.activeElement as HTMLElement | null;
  const inside = !!active && container.contains(active);

  if (event.shiftKey) {
    if (!inside || active === first) {
      event.preventDefault();
      last.focus();
      return true;
    }
  } else if (!inside || active === last) {
    event.preventDefault();
    first.focus();
    return true;
  }
  return false;
}
