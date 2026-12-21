import { Component, OnDestroy, OnInit, computed, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import {
  IonHeader,
  IonToolbar,
  IonTitle,
  IonContent,
  IonButtons,
  IonBackButton,
  IonMenuButton,
  NavController,
} from '@ionic/angular/standalone';
import { IamService } from '../../../core/iam.service';
import {
  BadgeComponent,
  ColorVariant,
  FilterItem,
  FilterStripComponent,
  I18nService,
  ListState,
  PaginationComponent,
  PathListStateService,
  Role,
  SharpButtonComponent,
  TranslateDirective,
  TranslatePipe,
  apiMessage,
} from '@shared';

type RoleFilter = 'all' | 'system' | 'custom';

/**
 * Mobile representative screen for the shared List State contract (AC-S19-20).
 * Everything that belongs in the URL lives there: `filter`, `q`, `page` and
 * `pageSize`; F5 / Back / Forward restore the exact list state.
 */
@Component({
  selector: 'app-roles',
  standalone: true,
  providers: [PathListStateService],
  imports: [
    CommonModule,
    FormsModule,
    IonHeader,
    IonToolbar,
    IonTitle,
    IonContent,
    IonButtons,
    IonBackButton,
    IonMenuButton,
    BadgeComponent,
    FilterStripComponent,
    PaginationComponent,
    SharpButtonComponent,
    TranslateDirective,
    TranslatePipe
  ],
  templateUrl: './roles.page.html'
})
export class RolesPage implements OnInit, OnDestroy {
  private iam = inject(IamService);
  private navCtrl = inject(NavController);
  private i18n = inject(I18nService);
  private listState = inject(PathListStateService);

  readonly badgeSystem = ColorVariant.DEFAULT;
  readonly badgeCustom = ColorVariant.INFO;
  readonly buttonSecondary = ColorVariant.SECONDARY;

  roles = signal<Role[]>([]);
  loading = signal<boolean>(true);
  error = signal<string | null>(null);
  keyword = signal<string>('');
  filter = signal<RoleFilter>('all');
  page = signal<number>(0);
  pageSize = signal<number>(100);

  readonly filterItems: ReadonlyArray<FilterItem<RoleFilter>> = [
    { id: 'all', labelKey: 'COMMON_ALL' },
    { id: 'system', labelKey: 'IAM_ROLE_SYSTEM_BADGE' },
    { id: 'custom', labelKey: 'IAM_ROLE_CUSTOM_BADGE' },
  ];

  readonly filteredRoles = computed<Role[]>(() => {
    const term = this.keyword().trim().toLowerCase();
    const filter = this.filter();
    return this.roles().filter((role) => {
      const matchesFilter = filter === 'all'
        || (filter === 'system' && role.is_system)
        || (filter === 'custom' && !role.is_system);
      if (!matchesFilter) {
        return false;
      }
      return !term
        || role.name.toLowerCase().includes(term)
        || role.code.toLowerCase().includes(term);
    });
  });

  readonly totalItems = computed(() => this.filteredRoles().length);
  readonly totalPages = computed(() => Math.max(1, Math.ceil(this.totalItems() / this.pageSize())));
  readonly pagedRoles = computed<Role[]>(() => {
    const start = this.page() * this.pageSize();
    return this.filteredRoles().slice(start, start + this.pageSize());
  });

  private searchTimer?: ReturnType<typeof setTimeout>;

  ngOnInit() {
    this.listState.bind('/settings/roles', (state) => this.applyState(state), {
      encoding: 'query',
      defaults: { pageSize: 100 },
    });
    this.load();
  }

  ngOnDestroy(): void {
    clearTimeout(this.searchTimer);
  }

  private applyState(state: ListState): void {
    this.keyword.set(state.q);
    this.filter.set(
      state.filter === 'system' || state.filter === 'custom' ? state.filter : 'all'
    );
    this.pageSize.set(state.pageSize);
    this.page.set(Math.max(0, Math.min(state.page - 1, this.totalPages() - 1)));
  }

  load() {
    this.loading.set(true);
    this.error.set(null);
    this.iam.getRoles().subscribe({
      next: res => {
        this.roles.set(res.data?.items || []);
        this.loading.set(false);
      },
      error: err => {
        this.roles.set([]);
        this.loading.set(false);
        this.error.set(apiMessage(this.i18n, err));
      }
    });
  }

  onSearch(value: string): void {
    this.keyword.set(value);
    clearTimeout(this.searchTimer);
    this.searchTimer = setTimeout(() => {
      void this.listState.set(
        { q: value.trim(), page: 1, id: null },
        undefined,
        undefined,
        { history: 'replace' },
      );
    }, 250);
  }

  onFilterChange(filter: RoleFilter): void {
    void this.listState.set({ filter, page: 1, id: null }, undefined, undefined, { history: 'push' });
  }

  onPageChange(page: number): void {
    void this.listState.set({ page: page + 1 });
  }

  onPageSizeChange(size: number): void {
    void this.listState.set({ pageSize: size, page: 1 });
  }

  openRole(role: Role) {
    this.navCtrl.navigateForward(['/settings/roles', role.id]);
  }
}
