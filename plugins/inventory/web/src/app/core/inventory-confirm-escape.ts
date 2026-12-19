import { DestroyRef } from '@angular/core';

/**
 * BUG-740: Escape must cancel an inline confirm block before anything else
 * (drawer/nav). Registered in the capture phase so the shared drawer's
 * document keydown listener never closes the drawer while a confirm is open.
 * When no confirm is open the handler does nothing and Esc falls through to
 * the existing drawer/nav behaviour.
 */
export function bindConfirmEscape(
  isOpen: () => boolean,
  cancel: () => void,
  destroyRef: DestroyRef,
): void {
  if (typeof document === 'undefined') {
    return;
  }
  const onKeydown = (event: KeyboardEvent): void => {
    if (event.key !== 'Escape' || !isOpen()) {
      return;
    }
    event.preventDefault();
    event.stopPropagation();
    event.stopImmediatePropagation();
    cancel();
  };
  document.addEventListener('keydown', onKeydown, true);
  destroyRef.onDestroy(() => document.removeEventListener('keydown', onKeydown, true));
}

/** Restore focus to a stable control after a confirm block is dismissed. */
export function focusInventoryElement(id: string): void {
  if (typeof document === 'undefined' || !id) {
    return;
  }
  let attempts = 0;
  const attempt = (): void => {
    const element = document.getElementById(id) as HTMLElement | null;
    if (element) {
      element.scrollIntoView({ block: 'nearest' });
      element.focus();
      return;
    }
    attempts += 1;
    if (attempts < 15) {
      setTimeout(attempt, 20);
    }
  };
  setTimeout(attempt, 0);
}

/**
 * BUG-745: after an inline validation failure, move focus to the first field
 * with an error in form order. `order` pairs field keys with stable element IDs.
 */
export function focusFirstInventoryField(
  fields: Record<string, string>,
  order: ReadonlyArray<[string, string]>,
): void {
  for (const [field, elementId] of order) {
    if (fields[field]) {
      focusInventoryElement(elementId);
      return;
    }
  }
}
