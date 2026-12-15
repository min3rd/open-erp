import { ChangeDetectionStrategy, Component, effect, inject, input, output, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ApiErrorResponse, DrawerComponent, I18nService, TranslatePipe } from '@shared';
import { InventoryApiService, AuditEventDto } from '../core/inventory-api.service';
import { formatDate } from '../core/inventory-display.util';

/** Stacked drawer (no modal): approval history / before-after diff / lineage. */
@Component({
  selector: 'app-inventory-audit-drawer',
  standalone: true,
  imports: [CommonModule, DrawerComponent, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './inventory-audit-drawer.component.html',
})
export class InventoryAuditDrawerComponent {
  private api = inject(InventoryApiService);
  private i18n = inject(I18nService);

  readonly panelId = input.required<string>();
  /** DES-UI stable-ID prefix for children (tabs, timeline, close). */
  readonly idPrefix = input('inventory-audit');
  readonly isOpen = input(false);
  readonly auditTab = input('approval');
  readonly entityType = input('');
  readonly entityId = input('');
  readonly readOnly = input(false);

  readonly close = output<void>();
  readonly tabChange = output<string>();
  readonly error = output<string>();

  readonly events = signal<AuditEventDto[]>([]);
  readonly loading = signal(false);
  readonly date = formatDate;

  constructor() {
    effect(() => {
      const open = this.isOpen();
      const tab = this.auditTab();
      const entityType = this.entityType();
      const entityId = this.entityId();
      if (!open || this.readOnly()) {
        return;
      }
      this.loading.set(true);
      this.loadAll(tab, entityType, entityId);
    });
  }

  /** pageThrough: never stop at the first page when loading an audit trail. */
  private loadAll(tab: string, entityType: string, entityId: string): void {
    const pageSize = 100;
    const collected: AuditEventDto[] = [];
    let page = 0;
    const fetchPage = (): void => {
      this.api.audit({
        auditTab: tab,
        entity_type: entityType || undefined,
        entity_id: entityId || undefined,
        page,
        size: pageSize,
      }).subscribe({
        next: (res) => {
          collected.push(...(res.data?.items ?? []));
          const totalPages = res.data?.total_pages ?? 0;
          if (page + 1 < totalPages) {
            page += 1;
            fetchPage();
            return;
          }
          this.events.set(collected);
          this.loading.set(false);
        },
        error: (err: ApiErrorResponse) => {
          this.events.set([]);
          this.loading.set(false);
          this.error.emit(this.i18n.t(`inventory.error.${err?.code ?? 'INTERNAL_SERVER_ERROR'}`, err?.params));
        },
      });
    };
    fetchPage();
  }

  eventText(event: AuditEventDto): string {
    return this.i18n.t(`enum.inventory.audit_event.${event.action}`, {});
  }
}
