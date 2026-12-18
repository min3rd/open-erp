import { CommonModule } from '@angular/common';
import { Component, OnInit, computed, inject, input, output } from '@angular/core';
import { TranslatePipe } from '../../i18n/translate.pipe';
import { ModuleHostService } from '../module-host.service';
import {
  ModuleContext,
  ModuleHostContribution,
  ModuleNotifyPayload,
  ModuleRouteChangePayload,
} from '../module-host.model';
import { ModuleContributionOutletComponent } from '../module-contribution-outlet/module-contribution-outlet.component';

/**
 * Core-owned slot renderer. It resolves contributions from the UI manifest and
 * delegates each one to the outlet. Modules only declare a slot + component;
 * the core decides where and whether it is rendered.
 */
@Component({
  selector: 'app-module-slot',
  standalone: true,
  imports: [CommonModule, TranslatePipe, ModuleContributionOutletComponent],
  templateUrl: './module-slot.component.html',
})
export class ModuleSlotComponent implements OnInit {
  private hostService = inject(ModuleHostService);

  slot = input.required<string>();
  context = input<ModuleContext | null>(null);
  emptyKey = input<string>('MODULE_SLOT_EMPTY');
  maxContributions = input<number | null>(null);

  failed = output<{ contribution: ModuleHostContribution; code: string }>();
  routeChange = output<ModuleRouteChangePayload>();
  navigate = output<string>();
  notify = output<ModuleNotifyPayload>();

  readonly host = computed(() => this.hostService.slot(this.slot()));
  readonly contributions = computed(() => {
    const contributions = [...(this.host()?.contributions ?? [])];
    const limit = this.maxContributions();
    return limit && limit > 0 ? contributions.slice(0, limit) : contributions;
  });
  readonly hostContractVersion = computed(() => {
    const host = this.host()?.host;
    if (host && typeof host === 'object') {
      return host.contract_version ?? '1.0';
    }
    return '1.0';
  });

  ngOnInit(): void {
    if (!this.hostService.manifest()) {
      void this.hostService.loadManifest();
    }
  }

  trackContribution(_index: number, contribution: ModuleHostContribution): string {
    return `${contribution.module_key}:${contribution.contribution_id ?? contribution.id ?? contribution.title_key}`;
  }
}
