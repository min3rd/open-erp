import { Pipe, PipeTransform, inject } from '@angular/core';
import { I18nService } from './i18n.service';

/**
 * Localizes a role code (e.g. `CRM_ADMIN`) via the `ROLE_<CODE>` i18n key.
 * Custom roles without a dictionary entry fall back to a humanized label so a
 * raw `UPPER_SNAKE` code is never rendered in the UI (BUG-831 / OBS-02).
 */
@Pipe({
  name: 'roleLabel',
  standalone: true,
  pure: false
})
export class RoleLabelPipe implements PipeTransform {
  private i18n = inject(I18nService);

  transform(role: string | null | undefined): string {
    const normalized = (role ?? '').trim().toUpperCase();
    const code = normalized || 'MEMBER';
    const key = `ROLE_${code.replace(/[^A-Z0-9]+/g, '_').replace(/^_+|_+$/g, '')}`;
    if (this.i18n.hasTranslation(key)) {
      return this.i18n.t(key);
    }
    const humanized = code
      .split(/[^A-Z0-9]+/)
      .filter(Boolean)
      .map((part) => part.charAt(0) + part.slice(1).toLowerCase())
      .join(' ');
    return humanized || this.i18n.t('ROLE_MEMBER');
  }
}
