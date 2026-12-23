import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';
import { CommonModule } from '@angular/common';
import { DrawerComponent, TranslatePipe } from '@shared';
import { CrmAuditPanelComponent } from './crm-audit-panel.component';

/**
 * Stacked Audit & Lineage drawer opened by `?drawer=audit` / `?subDrawer=audit`
 * on any CRM screen (DES-UI-S14-001 §3 #16, §6.2).
 */
@Component({
  selector: 'app-crm-audit-drawer',
  standalone: true,
  imports: [CommonModule, DrawerComponent, CrmAuditPanelComponent, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './crm-audit-drawer.component.html',
  host: { id: 'crm-audit-drawer-root', class: 'contents' },
})
export class CrmAuditDrawerComponent {
  entityType = input<string>('');
  entityId = input<string>('');
  auditTab = input<string>('approval');

  closed = output<void>();
  tabChange = output<string>();

  onTabChange(tab: string): void {
    this.tabChange.emit(tab);
  }
}
