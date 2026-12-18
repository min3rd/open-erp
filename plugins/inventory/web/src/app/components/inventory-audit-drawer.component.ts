import { ChangeDetectionStrategy, Component, effect, inject, input, output, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import {
  ApiErrorResponse,
  DrawerComponent,
  I18nService,
  SharpButtonComponent,
  SkeletonComponent,
  TabItem,
  TabStripComponent,
  TranslatePipe,
} from '@shared';
import { InventoryApiService, AuditEventDto } from '../core/inventory-api.service';
import { formatDate } from '../core/inventory-display.util';

/** Stacked drawer (no modal): approval history / before-after diff / lineage. */
@Component({
  selector: 'app-inventory-audit-drawer',
  standalone: true,
  imports: [CommonModule, DrawerComponent, SharpButtonComponent, SkeletonComponent, TabStripComponent, TranslatePipe],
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
  /** Human-readable entity label (voucher/session number); the UUID stays in the URL only. */
  readonly entityLabel = input('');
  readonly readOnly = input(false);

  readonly close = output<void>();
  readonly tabChange = output<string>();
  readonly error = output<string>();

  readonly events = signal<AuditEventDto[]>([]);
  readonly loading = signal(false);
  readonly date = formatDate;

  readonly tabs: ReadonlyArray<TabItem> = [
    { id: 'approval', labelKey: 'inventory.audit.tab.approval' },
    { id: 'diff', labelKey: 'inventory.audit.tab.diff' },
    { id: 'lineage', labelKey: 'inventory.audit.tab.lineage' },
  ];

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
          const key = `inventory.error.${err?.code ?? 'INTERNAL_SERVER_ERROR'}`;
          const translated = this.i18n.t(key, err?.params);
          this.error.emit(translated === key
            ? this.i18n.t('inventory.error.INTERNAL_SERVER_ERROR')
            : translated);
        },
      });
    };
    fetchPage();
  }

  eventText(event: AuditEventDto): string {
    const key = `enum.inventory.audit_event.${event.action}`;
    const translated = this.i18n.t(key, {});
    return translated === key ? String(event.action ?? '') : translated;
  }

  /** DES-UI 0.6 §14.3.1 #7: never display a UUID as the audit actor or entity. */
  private isUuid(value: string): boolean {
    return /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i.test(value);
  }

  displayActor(actor: string | null | undefined): string {
    return actor && !this.isUuid(actor) ? actor : '';
  }

  displayLineage(lineage: string | null | undefined): string {
    if (!lineage) {
      return '';
    }
    const uuid = /[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}/i;
    return uuid.test(lineage) ? '' : lineage;
  }
}
