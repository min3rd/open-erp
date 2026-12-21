import { CommonModule } from '@angular/common';
import { Component, computed, input, output } from '@angular/core';
import { TranslatePipe } from '../../i18n/translate.pipe';
import { IconComponent } from '../icon/icon.component';

export interface TabItem {
  id: string;
  labelKey: string;
  icon?: string;
  badge?: string;
  disabled?: boolean;
}

export interface TabGroup {
  id: string;
  labelKey: string;
  tabs: TabItem[];
}

/**
 * Compact, sharp tab strip used by settings and plugin settings tabs.
 * Supports an optional two-level `groups` mode (DES-UI-S13-003 §2.2 /
 * ADR-S13-010 D6); without `groups` the previous one-level strip renders
 * unchanged.
 */
@Component({
  selector: 'app-tab-strip',
  standalone: true,
  imports: [CommonModule, TranslatePipe, IconComponent],
  templateUrl: './tab-strip.component.html',
})
export class TabStripComponent {
  /** Stable id prefix for the root and each tab (`<prefix>-tab-<id>`). */
  tabIdPrefix = input<string>('');
  /** Stable id forwarded to the tablist root. */
  hostId = input<string>('');
  tabs = input<ReadonlyArray<TabItem>>([]);
  /** Optional two-level groups; when present the strip renders groups + tabs. */
  groups = input<ReadonlyArray<TabGroup> | null>(null);
  activeId = input.required<string>();
  /** Optional id of the panel controlled by the active tab (aria-controls). */
  panelId = input<string>('');
  activeChange = output<string>();

  readonly hasGroups = computed(() => (this.groups()?.length ?? 0) > 0);

  readonly activeGroup = computed<TabGroup | null>(() => {
    const groups = this.groups() ?? [];
    if (!groups.length) {
      return null;
    }
    return groups.find((group) => group.tabs.some((tab) => tab.id === this.activeId())) ?? groups[0];
  });

  readonly visibleTabs = computed<ReadonlyArray<TabItem>>(() => {
    if (this.hasGroups()) {
      return this.activeGroup()?.tabs ?? [];
    }
    return this.tabs();
  });

  groupButtonId(groupId: string): string | null {
    return this.hostId() ? `${this.hostId()}-group-${groupId}` : null;
  }

  tabId(id: string): string {
    return this.tabIdPrefix() ? `${this.tabIdPrefix()}-tab-${id}` : `tab-${id}`;
  }

  tabPanelId(tabId: string): string | null {
    const panel = this.panelId();
    return panel ? `${panel}-${tabId}` : null;
  }

  select(id: string): void {
    if (id !== this.activeId()) {
      this.activeChange.emit(id);
    }
  }

  selectTab(tab: TabItem): void {
    if (tab.disabled) {
      return;
    }
    this.select(tab.id);
  }

  groupActive(group: TabGroup): boolean {
    return group.tabs.some((tab) => tab.id === this.activeId());
  }

  selectGroup(group: TabGroup): void {
    if (this.groupActive(group)) {
      return;
    }
    const first = group.tabs.find((tab) => !tab.disabled) ?? group.tabs[0];
    if (first) {
      this.select(first.id);
    }
  }

  onGroupKeydown(event: KeyboardEvent, index: number): void {
    const groups = this.groups() ?? [];
    if (groups.length === 0) {
      return;
    }
    let next = index;
    switch (event.key) {
      case 'ArrowRight':
        next = (index + 1) % groups.length;
        break;
      case 'ArrowLeft':
        next = (index - 1 + groups.length) % groups.length;
        break;
      case 'Home':
        next = 0;
        break;
      case 'End':
        next = groups.length - 1;
        break;
      default:
        return;
    }
    event.preventDefault();
    this.selectGroup(groups[next]);
    const target = document.getElementById(this.groupButtonId(groups[next].id) ?? '');
    target?.focus();
  }

  onKeydown(event: KeyboardEvent, index: number): void {
    const tabs = this.visibleTabs().filter((tab) => !tab.disabled);
    if (tabs.length === 0) {
      return;
    }
    const current = tabs.findIndex((tab) => tab.id === this.visibleTabs()[index]?.id);
    const safeIndex = current >= 0 ? current : 0;
    let next = safeIndex;
    switch (event.key) {
      case 'ArrowRight':
        next = (safeIndex + 1) % tabs.length;
        break;
      case 'ArrowLeft':
        next = (safeIndex - 1 + tabs.length) % tabs.length;
        break;
      case 'Home':
        next = 0;
        break;
      case 'End':
        next = tabs.length - 1;
        break;
      default:
        return;
    }
    event.preventDefault();
    this.select(tabs[next].id);
    const target = document.getElementById(this.tabId(tabs[next].id));
    target?.focus();
  }
}
