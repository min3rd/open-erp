import { CommonModule, DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, effect, inject, input, output, signal } from '@angular/core';
import { BadgeComponent, DrawerComponent, SharpButtonComponent, TabItem, TabStripComponent, TranslatePipe } from '@shared';
import { AccountingApiService } from '../core/accounting-api.service';

@Component({
  selector: 'app-accounting-audit-drawer',
  standalone: true,
  imports: [CommonModule, DatePipe, DrawerComponent, TabStripComponent, BadgeComponent, SharpButtonComponent, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './accounting-audit-drawer.component.html',
})
export class AccountingAuditDrawerComponent {
  private api = inject(AccountingApiService);

  readonly entityType = input.required<string>();
  readonly entityId = input.required<string>();
  readonly closed = output<void>();

  readonly activeTab = signal('approvals');
  readonly approvals = signal<any[]>([]);
  readonly diffs = signal<any[]>([]);
  readonly lineage = signal<any[]>([]);

  readonly tabs: TabItem[] = [
    { id: 'approvals', labelKey: 'ACC_AUDIT_TAB_APPROVALS' },
    { id: 'diffs', labelKey: 'ACC_AUDIT_TAB_DIFFS' },
    { id: 'lineage', labelKey: 'ACC_AUDIT_TAB_LINEAGE' },
  ];

  constructor() {
    effect(() => {
      this.api.get<any>(`/audit/${this.entityType()}/${this.entityId()}`).subscribe({
        next: (res) => {
          const d = res?.data;
          this.approvals.set(d?.approvals ?? []);
          this.diffs.set(d?.diffs ?? []);
          this.lineage.set(d?.lineage ?? []);
        },
      });
    });
  }
}
