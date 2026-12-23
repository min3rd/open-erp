import {
  ChangeDetectionStrategy,
  Component,
  OnChanges,
  SimpleChanges,
  computed,
  inject,
  input,
  output,
  signal,
} from '@angular/core';
import { CommonModule } from '@angular/common';
import {
  ApiErrorResponse,
  BadgeComponent,
  I18nService,
  SharpButtonComponent,
  SkeletonComponent,
  TabItem,
  TabStripComponent,
  TranslatePipe,
} from '@shared';
import { AuditTab } from '@shared/enums/crm.enum';
import { CrmApiService } from '../core/crm-api.service';
import { CrmErrorMapper } from '../core/crm-error.mapper';
import {
  CrmApprovalHistory,
  CrmAuditBundle,
  CrmFieldDiff,
  CrmLineageEdge,
  CrmLineageNode,
} from '../core/crm.model';
import { CrmPermissionService } from '../core/crm-permission.service';
import {
  crmBadgeVariant,
  crmEnumLabel,
  formatCrmDate,
  hasUuid,
  slugKey,
} from '../core/crm-display.util';
import { downloadCrmBlob } from '../core/crm-ui.util';

const AUDIT_TABS = Object.values(AuditTab) as string[];

/**
 * Audit & Lineage panel (DES-API §5.15, DES-UI §3 #16): approval history,
 * field diffs and lineage graph for one entity plus CSV export.
 */
@Component({
  selector: 'app-crm-audit-panel',
  standalone: true,
  imports: [CommonModule, TabStripComponent, BadgeComponent, SharpButtonComponent, SkeletonComponent, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './crm-audit-panel.component.html',
})
export class CrmAuditPanelComponent implements OnChanges {
  private api = inject(CrmApiService);
  private errors = inject(CrmErrorMapper);
  private i18n = inject(I18nService);
  readonly permissions = inject(CrmPermissionService);

  entityType = input<string>('');
  entityId = input<string>('');
  activeTab = input<string>(AuditTab.APPROVAL);
  /** Prefix for tabs/state/export ids (e.g. `crm-audit-drawer`). */
  panelPrefix = input<string>('crm-audit-drawer');
  /** Prefix for content tables (e.g. `crm-audit`). */
  contentPrefix = input<string>('crm-audit');
  showTabs = input<boolean>(true);

  tabChange = output<string>();

  readonly loading = signal(false);
  readonly errorText = signal('');
  readonly bundle = signal<CrmAuditBundle | null>(null);
  readonly exporting = signal(false);
  readonly downloadingExport = signal(false);
  readonly exportError = signal('');
  readonly downloadUrl = signal('');
  readonly exportRowCount = signal(0);

  readonly tabs: TabItem[] = [
    { id: AuditTab.APPROVAL, labelKey: 'crm.audit.drawer.tab.approval' },
    { id: AuditTab.DIFF, labelKey: 'crm.audit.drawer.tab.diff' },
    { id: AuditTab.LINEAGE, labelKey: 'crm.audit.drawer.tab.lineage' },
  ];

  readonly resolvedTab = computed(() => {
    const raw = (this.activeTab() || '').toLowerCase();
    return AUDIT_TABS.includes(raw) ? raw : AuditTab.APPROVAL;
  });

  readonly approvals = computed<CrmApprovalHistory[]>(() => this.bundle()?.approval_history ?? []);
  readonly diffs = computed<CrmFieldDiff[]>(() => this.bundle()?.field_diffs ?? []);
  readonly lineageNodes = computed<CrmLineageNode[]>(() => this.bundle()?.lineage?.nodes ?? []);
  readonly lineageEdges = computed<CrmLineageEdge[]>(() => this.bundle()?.lineage?.edges ?? []);

  readonly tabStripHostId = computed(() => this.panelPrefix());
  readonly tabStripPrefix = computed(() => this.panelPrefix());

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['entityType'] || changes['entityId']) {
      this.load();
    }
  }

  private load(): void {
    const entityType = (this.entityType() || '').trim().toUpperCase();
    const entityId = (this.entityId() || '').trim();
    this.bundle.set(null);
    this.errorText.set('');
    this.downloadUrl.set('');
    this.exportError.set('');
    if (!entityType || !entityId) {
      return;
    }
    this.loading.set(true);
    this.api.auditBundle(entityType, entityId).subscribe({
      next: (response) => {
        this.bundle.set(response?.data ?? null);
        this.loading.set(false);
      },
      error: (error: ApiErrorResponse) => {
        this.loading.set(false);
        this.errorText.set(this.errors.map(error).message);
      },
    });
  }

  retry(): void {
    this.load();
  }

  onTabChange(tabId: string): void {
    if (AUDIT_TABS.includes(tabId) && tabId !== this.resolvedTab()) {
      this.tabChange.emit(tabId);
    }
  }

  decisionLabel(value: unknown): string {
    const raw = String(value ?? '').toUpperCase();
    return raw ? crmEnumLabel(this.i18n, 'approval_decision', raw) : '';
  }

  decisionVariant(value: unknown): 'success' | 'warning' | 'danger' | 'info' | 'default' {
    return crmBadgeVariant(value);
  }

  entityTypeLabel(value: unknown): string {
    const raw = String(value ?? '').toUpperCase();
    return raw ? crmEnumLabel(this.i18n, 'crm_entity_type', raw) : '';
  }

  relationLabel(value: unknown): string {
    const raw = String(value ?? '').toUpperCase();
    return raw ? crmEnumLabel(this.i18n, 'lineage_relation', raw) : '';
  }

  actorText(value: unknown): string {
    const raw = (value ?? '').toString().trim();
    if (!raw || hasUuid(raw)) {
      return this.i18n.t('crm.common.hidden_value');
    }
    return raw;
  }

  valueText(value: unknown): string {
    if (value === null || value === undefined || value === '') {
      return this.i18n.t('COMMON_EMPTY_VALUE');
    }
    if (typeof value === 'object') {
      try {
        return JSON.stringify(value);
      } catch {
        return this.i18n.t('COMMON_EMPTY_VALUE');
      }
    }
    const text = String(value);
    return hasUuid(text) ? this.i18n.t('crm.common.hidden_value') : text;
  }

  dateText(value: unknown): string {
    return formatCrmDate(value) || '—';
  }

  nodeKey(node: CrmLineageNode, index: number): string {
    const raw = (node.code || node.id || '').toString();
    return `${slugKey(String(node.type ?? 'node'))}-${slugKey(raw || String(index + 1))}`;
  }

  nodeDisplay(node: CrmLineageNode): string {
    const code = (node.code ?? '').trim();
    const name = (node.name ?? '').trim();
    if (name && code) {
      return `${name} - ${code}`;
    }
    return name || code || this.i18n.t('crm.common.hidden_value');
  }

  edgeKey(edge: CrmLineageEdge, index: number): string {
    return `edge-${index + 1}-${slugKey(String(edge.relation ?? 'relation'))}`;
  }

  edgeFrom(edge: CrmLineageEdge): string {
    const code = this.nodeCode(edge.from_type, edge.from_id);
    return `${this.entityTypeLabel(edge.from_type)}${code ? ` ${code}` : ''}`;
  }

  edgeTo(edge: CrmLineageEdge): string {
    const code = this.nodeCode(edge.to_type, edge.to_id);
    return `${this.entityTypeLabel(edge.to_type)}${code ? ` ${code}` : ''}`;
  }

  private nodeCode(type: string | null | undefined, id: string | null | undefined): string {
    const node = this.lineageNodes().find(
      (item) => item.id === id && (item.type ?? '').toUpperCase() === (type ?? '').toUpperCase(),
    );
    return (node?.code ?? '').trim() || (node?.name ?? '').trim();
  }

  canExport(): boolean {
    return this.permissions.has('crm:audit:read');
  }

  exportCsv(): void {
    if (this.exporting() || !this.canExport()) {
      return;
    }
    const entityType = (this.entityType() || '').trim().toUpperCase();
    const entityId = (this.entityId() || '').trim();
    if (!entityType || !entityId) {
      return;
    }
    this.exporting.set(true);
    this.exportError.set('');
    this.downloadUrl.set('');
    this.api.exportAudit({
      entity_type: entityType,
      entity_id: entityId,
      format: 'CSV',
    }).subscribe({
      next: (response) => {
        this.exporting.set(false);
        const data = response?.data;
        if (data?.download_url) {
          this.downloadUrl.set(data.download_url);
          this.exportRowCount.set(Number(data.row_count ?? 0));
        } else {
          this.exportError.set(this.i18n.t('crm.error.internal_server_error'));
        }
      },
      error: (error: ApiErrorResponse) => {
        this.exporting.set(false);
        this.exportError.set(this.errors.map(error).message);
      },
    });
  }

  downloadExportFile(): void {
    const url = this.downloadUrl();
    if (this.downloadingExport() || !url) {
      return;
    }
    this.downloadingExport.set(true);
    this.exportError.set('');
    this.api.downloadExport(url).subscribe({
      next: (blob) => {
        this.downloadingExport.set(false);
        downloadCrmBlob(blob, `crm-audit-${this.entityType().toLowerCase() || 'export'}.csv`);
      },
      error: (error: ApiErrorResponse) => {
        this.downloadingExport.set(false);
        this.exportError.set(this.errors.map(error).message);
      },
    });
  }
}
