import { ChangeDetectionStrategy, Component, effect, inject, input, output, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import {
  ApiErrorResponse,
  DrawerComponent,
  I18nService,
  SharpButtonComponent,
  SkeletonComponent,
  TabGroup,
  TabItem,
  TabStripComponent,
  TranslatePipe,

  FormActionsComponent
} from '@shared';
import { InventoryApiService, AuditEventDto } from '../core/inventory-api.service';
import { InventoryErrorMapper } from '../core/inventory-error.mapper';
import { formatDate } from '../core/inventory-display.util';
import { formatAuditValue } from '../core/inventory-audit-format.util';

/** Stacked drawer (no modal): approval history / before-after diff / lineage. */
@Component({
  selector: 'app-inventory-audit-drawer',
  standalone: true,
  imports: [CommonModule, DrawerComponent, SharpButtonComponent, SkeletonComponent, TabStripComponent, TranslatePipe,
    FormActionsComponent
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './inventory-audit-drawer.component.html',
})
export class InventoryAuditDrawerComponent {
  private api = inject(InventoryApiService);
  private i18n = inject(I18nService);
  private errors = inject(InventoryErrorMapper);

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
  readonly errorText = signal('');
  readonly date = formatDate;

  readonly tabs: ReadonlyArray<TabItem> = [
    { id: 'timeline', labelKey: 'inventory.audit.tab.timeline' },
    { id: 'approval', labelKey: 'inventory.audit.tab.approval' },
    { id: 'diff', labelKey: 'inventory.audit.tab.diff' },
    { id: 'lineage', labelKey: 'inventory.audit.tab.lineage' },
  ];

  readonly tabGroups: ReadonlyArray<TabGroup> = [
    {
      id: 'history',
      labelKey: 'inventory.audit.tab.group_history',
      tabs: [
        { id: 'timeline', labelKey: 'inventory.audit.tab.timeline' },
        { id: 'approval', labelKey: 'inventory.audit.tab.approval' },
      ],
    },
    {
      id: 'detail',
      labelKey: 'inventory.audit.tab.group_detail',
      tabs: [
        { id: 'diff', labelKey: 'inventory.audit.tab.diff' },
        { id: 'lineage', labelKey: 'inventory.audit.tab.lineage' },
      ],
    },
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
      this.loadAll(tab, entityType, entityId);
    });
  }

  retry(): void {
    this.loadAll(this.auditTab(), this.entityType(), this.entityId());
  }

  /** pageThrough with size 200 (never stops at the first page). */
  private loadAll(tab: string, entityType: string, entityId: string): void {
    const pageSize = 200;
    const collected: AuditEventDto[] = [];
    this.loading.set(true);
    this.errorText.set('');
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
          if (page + 1 < totalPages && page < 100) {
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
          const message = this.errors.text(err);
          this.errorText.set(message);
          this.error.emit(message);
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

  /** BUG-731: diff tab formats before/after (mask UUID, format date/JSON/enum). */
  beforeText(event: AuditEventDto): string {
    return formatAuditValue(event.before_value, this.i18n);
  }

  afterText(event: AuditEventDto): string {
    return formatAuditValue(event.after_value, this.i18n);
  }

  diffField(event: AuditEventDto): string {
    return formatAuditValue(event.field, this.i18n);
  }

  /** Never display a UUID as the audit actor or entity. */
  private isUuid(value: string): boolean {
    return /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i.test(value);
  }

  displayActor(actor: string | null | undefined): string {
    const text = actor && !this.isUuid(actor) ? actor : '';
    return text || this.i18n.t('inventory.actor.unknown');
  }

  displayLineage(lineage: string | null | undefined): string {
    if (!lineage) {
      return '';
    }
    const uuid = /[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}/i;
    return uuid.test(lineage) ? '' : lineage;
  }
}
