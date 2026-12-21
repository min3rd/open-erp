import { CommonModule } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import {
  ModuleContributionOutletComponent,
  ModuleHostContribution,
  ModuleHostService,
  ModuleSlotComponent,
  TabItem,
  TabStripComponent,
  TranslatePipe,

  PageHeaderComponent
} from '@shared';
import { ModuleContextService } from '../../../core/services/module-context.service';

interface SystemTab extends TabItem {
  contribution?: ModuleHostContribution;
}

@Component({
  selector: 'app-system-settings',
  standalone: true,
  imports: [
    CommonModule,
    RouterLink,
    TranslatePipe,
    TabStripComponent,
    ModuleSlotComponent,
    ModuleContributionOutletComponent,

    PageHeaderComponent
  ],
  templateUrl: './system-settings.component.html',
})
export class SystemSettingsComponent implements OnInit {
  host = inject(ModuleHostService);
  private route = inject(ActivatedRoute);
  private router = inject(Router);
  moduleContext = inject(ModuleContextService);

  readonly loading = signal(true);
  readonly activeTab = signal('general');
  readonly coreTabs: ReadonlyArray<TabItem> = [
    { id: 'general', labelKey: 'SETTINGS_SYSTEM_TAB_GENERAL' },
    { id: 'plugins', labelKey: 'SETTINGS_SYSTEM_TAB_PLUGINS' },
  ];

  readonly moduleTabs = computed<SystemTab[]>(() => {
    const slot = this.host.slot('core.settings.system.tabs');
    const platform = typeof window !== 'undefined' && window.innerWidth < 768 ? 'mobile' : 'desktop';
    return (slot?.contributions ?? [])
      .filter((contribution) => (contribution.platforms ?? ['desktop']).includes(platform))
      .map((contribution) => ({
        id: contribution.contribution_id || contribution.id || contribution.title_key,
        labelKey: contribution.title_key,
        contribution,
      }));
  });

  readonly tabs = computed<SystemTab[]>(() => [
    ...this.coreTabs.map((tab) => ({ ...tab })),
    ...this.moduleTabs(),
  ]);

  readonly activeContribution = computed<ModuleHostContribution | null>(() =>
    this.tabs().find((tab) => tab.id === this.activeTab())?.contribution ?? null
  );

  readonly activeLabelKey = computed(() => {
    const active = this.tabs().find((tab) => tab.id === this.activeTab());
    return active?.labelKey ?? 'SETTINGS_SYSTEM_TAB_GENERAL';
  });

  readonly hostContractVersion = computed(() => {
    const host = this.host.slot('core.settings.system.tabs')?.host;
    if (host && typeof host === 'object') {
      return host.contract_version ?? '1.0';
    }
    return '1.0';
  });

  async ngOnInit(): Promise<void> {
    await this.host.loadManifest();
    this.loading.set(false);
    this.route.queryParamMap.subscribe((params) => {
      const requested = params.get('tab') || 'general';
      this.activeTab.set(this.tabs().some((tab) => tab.id === requested) ? requested : 'general');
    });
  }

  onTabChange(id: string): void {
    void this.router.navigate([], {
      relativeTo: this.route,
      queryParams: { tab: id },
      queryParamsHandling: 'merge',
      replaceUrl: true,
    });
  }

  retry(): void {
    void this.host.loadManifest(true).then(() => this.loading.set(false));
  }
}
