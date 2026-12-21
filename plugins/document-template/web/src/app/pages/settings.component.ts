import { CommonModule } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import {
  BadgeComponent,
  ColorVariant,
  ContextMenuComponent,
  ContextMenuItem,
  DrawerComponent,
  FilterFieldComponent,
  FilterToolbarComponent,
  FormActionsComponent,
  FormGridComponent,
  FormSectionComponent,
  I18nService,
  IconComponent,
  PageHeaderComponent,
  PaginationComponent,
  SelectOption,
  SharpButtonComponent,
  SharpInputComponent,
  SharpSelectComponent,
  SharpTextareaComponent,
  SharpToggleComponent,
  TableColumn,
  TableComponent,
  TableColumnsComponent,
  TranslatePipe
} from '@shared';
import {
  BrandAsset,
  MAIL_PROVIDER_TYPES,
  MailChannel,
  MailProviderType,
  Policy,
  RuntimeParamBinding,
  TEMPLATE_SCOPE_LEVELS,
  TemplateScopeLevel,
} from '../models/doctpl.model';
import { DoctplLabelPipe } from '../pipes/doctpl-label.pipe';
import { DoctplRouteService } from '../services/doctpl-route.service';
import { DoctplService } from '../services/doctpl.service';
import { DoctplUiService } from '../services/doctpl-ui.service';
import { friendlyMime, maskId } from '../services/doctpl-display.util';

type SettingsTab = 'mail' | 'sod' | 'brands' | 'params';
type Direction = 'asc' | 'desc';

interface MailForm {
  provider_type: MailProviderType;
  scope_level: TemplateScopeLevel;
  branch_id: string;
  host: string;
  port: number;
  use_tls: boolean;
  username: string;
  password: string;
  api_key: string;
  webhook_secret: string;
  sender_name: string;
  sender_email: string;
}

interface TablePrefs {
  order: string[];
  hidden: string[];
}

const MAIL_PREFS = 'openerp.doctpl.table.settings-mail.prefs';
const BRAND_PREFS = 'openerp.doctpl.table.settings-brands.prefs';
const PARAM_PREFS = 'openerp.doctpl.table.settings-params.prefs';

@Component({
  selector: 'app-doctpl-settings',
  standalone: true,
  imports: [
    CommonModule, FormsModule, TranslatePipe, DoctplLabelPipe,
    BadgeComponent, DrawerComponent, FilterFieldComponent, FilterToolbarComponent,
    FormActionsComponent, FormGridComponent, FormSectionComponent,
    IconComponent, PageHeaderComponent, SharpButtonComponent, SharpInputComponent,
    SharpSelectComponent, SharpTextareaComponent, SharpToggleComponent,
    TableComponent, TableColumnsComponent, PaginationComponent,
    ContextMenuComponent,
  ],
  templateUrl: './settings.component.html',
})
export class SettingsComponent implements OnInit {
  private api = inject(DoctplService);
  private nav = inject(DoctplRouteService);
  readonly ui = inject(DoctplUiService);
  readonly i18n = inject(I18nService);

  readonly tab = signal<SettingsTab>('mail');
  readonly sodModeOptions: SelectOption[] = [
    { value: 'ENFORCED', labelKey: 'enum.doctpl_sod_mode.ENFORCED' },
    { value: 'RELAXED_SINGLE_APPROVER', labelKey: 'enum.doctpl_sod_mode.RELAXED_SINGLE_APPROVER' }
  ];
  readonly channels = signal<MailChannel[]>([]);
  readonly brands = signal<BrandAsset[]>([]);
  readonly params = signal<RuntimeParamBinding[]>([]);
  readonly policy = signal<Policy | null>(null);
  readonly loading = signal(false);
  readonly savingChannel = signal(false);
  readonly savingPolicy = signal(false);
  readonly policyReason = signal('');
  readonly policyMode = signal<'ENFORCED' | 'RELAXED_SINGLE_APPROVER'>('ENFORCED');
  readonly maskPublicVerify = signal(false);
  readonly uploadingBrand = signal(false);

  readonly mailForm = signal<MailForm>({
    provider_type: 'SYSTEM_DEFAULT', scope_level: 'TENANT', branch_id: '', host: '', port: 587,
    use_tls: true, username: '', password: '', api_key: '', webhook_secret: '',
    sender_name: 'Open-ERP', sender_email: 'no-reply@openerp.9ms.io.vn',
  });

  // ---- mail table state
  readonly mailQ = signal('');
  readonly mailProvider = signal('');
  readonly mailScope = signal('');
  readonly mailStatus = signal('');
  readonly mailSort = signal('updated_at');
  readonly mailDir = signal<Direction>('desc');
  readonly mailPage = signal(0);
  readonly mailSize = signal(100);
  readonly mailPrefs = signal<TablePrefs>(this.loadPrefs(MAIL_PREFS, this.mobileHidden(['webhook_url'])));

  // ---- brands table state
  readonly brandQ = signal('');
  readonly brandType = signal('');
  readonly brandStatus = signal('');
  readonly brandSort = signal('created_at');
  readonly brandDir = signal<Direction>('desc');
  readonly brandPage = signal(0);
  readonly brandSize = signal(100);
  readonly brandPrefs = signal<TablePrefs>(this.loadPrefs(BRAND_PREFS, this.mobileHidden(['mime_type', 'sha256_hash'])));

  // ---- params table state
  readonly paramQ = signal('');
  readonly paramScope = signal('');
  readonly paramActive = signal('');
  readonly paramSort = signal('template_code');
  readonly paramDir = signal<Direction>('asc');
  readonly paramPage = signal(0);
  readonly paramSize = signal(100);
  readonly paramPrefs = signal<TablePrefs>(this.loadPrefs(PARAM_PREFS, this.mobileHidden(['entity_type'])));

  readonly editingChannel = computed<MailChannel | null>(() => {
    const id = this.nav.query().get('channelId');
    return id ? this.channels().find((channel) => channel.id === id) ?? null : null;
  });
  readonly channelOpen = computed(() => this.nav.query().get('drawer') === 'channel');

  readonly channelColumns: TableColumn[] = [
    { key: 'provider_type', labelKey: 'doctpl.settings.provider', width: '14%', sortable: true },
    { key: 'scope_level', labelKey: 'doctpl.table.scope', width: '10%' },
    { key: 'sender_email', labelKey: 'doctpl.settings.sender', width: '22%', sortable: true },
    { key: 'webhook_url', labelKey: 'doctpl.settings.webhook', width: '34%', mono: true },
    { key: 'status', labelKey: 'doctpl.table.status', width: '10%' },
    { key: 'updated_at', labelKey: 'doctpl.table.updatedAt', width: '10%', sortable: true },
    { key: 'actions', labelKey: 'COMMON_ACTIONS', align: 'right', width: '6%' },
  ];

  readonly brandColumns: TableColumn[] = [
    { key: 'asset_type', labelKey: 'doctpl.settings.assetType', width: '12%' },
    { key: 'name', labelKey: 'doctpl.table.name', width: '30%', sortable: true },
    { key: 'scope_level', labelKey: 'doctpl.table.scope', width: '12%' },
    { key: 'mime_type', labelKey: 'doctpl.settings.mime', width: '18%' },
    { key: 'sha256_hash', labelKey: 'doctpl.table.sha256', width: '18%', mono: true },
    { key: 'status', labelKey: 'doctpl.table.status', width: '10%' },
    { key: 'actions', labelKey: 'COMMON_ACTIONS', align: 'right', width: '6%' },
  ];

  readonly paramColumns: TableColumn[] = [
    { key: 'template_code', labelKey: 'doctpl.table.template', width: '24%', sortable: true },
    { key: 'entity_type', labelKey: 'doctpl.table.entityType', width: '22%' },
    { key: 'scope_level', labelKey: 'doctpl.table.scope', width: '12%' },
    { key: 'pinned_form_version', labelKey: 'doctpl.settings.formRef', width: '18%' },
    { key: 'active', labelKey: 'doctpl.table.status', width: '12%' },
  ];

  readonly providerOptions: SelectOption[] = MAIL_PROVIDER_TYPES.map((provider) => ({
    value: provider, labelKey: `enum.doctpl_mail_provider.${provider}`,
  }));
  readonly scopeOptions: SelectOption[] = [
    { value: 'TENANT', labelKey: 'enum.doctpl_scope.TENANT' },
    { value: 'BRANCH', labelKey: 'enum.doctpl_scope.BRANCH' },
  ];
  readonly scopeFilterOptions: SelectOption[] = [
    { value: '', labelKey: 'COMMON_ALL' },
    ...TEMPLATE_SCOPE_LEVELS.map((scope) => ({ value: scope, labelKey: `enum.doctpl_scope.${scope}` })),
  ];
  readonly statusFilterOptions: SelectOption[] = [
    { value: '', labelKey: 'COMMON_ALL' },
    { value: 'ACTIVE', labelKey: 'doctpl.status.active' },
    { value: 'INACTIVE', labelKey: 'doctpl.status.inactive' },
  ];
  readonly activeFilterOptions: SelectOption[] = [
    { value: '', labelKey: 'COMMON_ALL' },
    { value: 'true', labelKey: 'doctpl.status.active' },
    { value: 'false', labelKey: 'doctpl.status.inactive' },
  ];
  readonly providerFilterOptions: SelectOption[] = [
    { value: '', labelKey: 'COMMON_ALL' },
    ...MAIL_PROVIDER_TYPES.map((provider) => ({ value: provider, labelKey: `enum.doctpl_mail_provider.${provider}` })),
  ];
  readonly assetTypeOptions: SelectOption[] = [
    { value: '', labelKey: 'COMMON_ALL' },
    { value: 'LOGO', labelKey: 'enum.doctpl_asset_type.LOGO' },
    { value: 'STAMP', labelKey: 'enum.doctpl_asset_type.STAMP' },
    { value: 'SIGNATURE', labelKey: 'enum.doctpl_asset_type.SIGNATURE' },
  ];

  readonly webhookProvider = computed(() => {
    const provider = this.mailForm().provider_type;
    return ['SENDGRID', 'AWS_SES', 'MAILGUN', 'POSTMARK'].includes(provider);
  });

  readonly mailColumnOptions = this.channelColumns.map((column) => ({ key: column.key, labelKey: column.labelKey }));
  readonly brandColumnOptions = this.brandColumns.map((column) => ({ key: column.key, labelKey: column.labelKey }));
  readonly paramColumnOptions = this.paramColumns.map((column) => ({ key: column.key, labelKey: column.labelKey }));

  readonly visibleMailColumns = computed(() => this.visibleColumns(this.channelColumns, this.mailPrefs()));
  readonly visibleBrandColumns = computed(() => this.visibleColumns(this.brandColumns, this.brandPrefs()));
  readonly visibleParamColumns = computed(() => this.visibleColumns(this.paramColumns, this.paramPrefs()));

  readonly filteredChannels = computed(() => this.filterRows(
    this.channels(),
    this.mailQ(),
    (row) => `${row.sender_name} ${row.sender_email} ${row.provider_type}`,
    (row) => (!this.mailProvider() || row.provider_type === this.mailProvider())
      && (!this.mailScope() || row.scope_level === this.mailScope())
      && (!this.mailStatus() || row.status === this.mailStatus()),
    this.mailSort(),
    this.mailDir(),
  ));
  readonly filteredBrands = computed(() => this.filterRows(
    this.brands(),
    this.brandQ(),
    (row) => `${row.name} ${row.asset_type} ${row.mime_type}`,
    (row) => (!this.brandType() || row.asset_type === this.brandType())
      && (!this.brandStatus() || row.status === this.brandStatus()),
    this.brandSort(),
    this.brandDir(),
  ));
  readonly filteredParams = computed(() => this.filterRows(
    this.params(),
    this.paramQ(),
    (row) => `${row.template_code} ${row.entity_type}`,
    (row) => (!this.paramScope() || row.scope_level === this.paramScope())
      && (!this.paramActive() || String(row.active) === this.paramActive()),
    this.paramSort(),
    this.paramDir(),
  ));

  readonly mailRows = computed(() => this.pageRows(this.filteredChannels(), this.mailPage(), this.mailSize()));
  readonly brandRows = computed(() => this.pageRows(this.filteredBrands(), this.brandPage(), this.brandSize()));
  readonly paramRows = computed(() => this.pageRows(this.filteredParams(), this.paramPage(), this.paramSize()));
  readonly mailTotalPages = computed(() => this.totalPages(this.filteredChannels().length, this.mailSize()));
  readonly brandTotalPages = computed(() => this.totalPages(this.filteredBrands().length, this.brandSize()));
  readonly paramTotalPages = computed(() => this.totalPages(this.filteredParams().length, this.paramSize()));

  ngOnInit(): void {
    const query = this.nav.query();
    const tab = (query.get('settingsTab') as SettingsTab) || 'mail';
    if (['mail', 'sod', 'brands', 'params'].includes(tab)) {
      this.tab.set(tab);
    }
    this.readMailQuery(query);
    this.readBrandQuery(query);
    this.readParamQuery(query);
    this.loadAll();
  }

  private readMailQuery(query: URLSearchParams): void {
    this.mailQ.set(query.get('mailQ') ?? '');
    this.mailProvider.set(query.get('mailProvider') ?? '');
    this.mailScope.set(query.get('mailScope') ?? '');
    this.mailStatus.set(query.get('mailStatus') ?? '');
    this.mailSort.set(query.get('mailSort') ?? 'updated_at');
    this.mailDir.set((query.get('mailDir') as Direction) ?? 'desc');
    this.mailPage.set(Number(query.get('mailPage') ?? 0) || 0);
    this.mailSize.set(Number(query.get('mailSize') ?? 100) || 100);
  }

  private readBrandQuery(query: URLSearchParams): void {
    this.brandQ.set(query.get('brandQ') ?? '');
    this.brandType.set(query.get('brandType') ?? '');
    this.brandStatus.set(query.get('brandStatus') ?? '');
    this.brandSort.set(query.get('brandSort') ?? 'created_at');
    this.brandDir.set((query.get('brandDir') as Direction) ?? 'desc');
    this.brandPage.set(Number(query.get('brandPage') ?? 0) || 0);
    this.brandSize.set(Number(query.get('brandSize') ?? 100) || 100);
  }

  private readParamQuery(query: URLSearchParams): void {
    this.paramQ.set(query.get('paramQ') ?? '');
    this.paramScope.set(query.get('paramScope') ?? '');
    this.paramActive.set(query.get('paramActive') ?? '');
    this.paramSort.set(query.get('paramSort') ?? 'template_code');
    this.paramDir.set((query.get('paramDir') as Direction) ?? 'asc');
    this.paramPage.set(Number(query.get('paramPage') ?? 0) || 0);
    this.paramSize.set(Number(query.get('paramSize') ?? 100) || 100);
  }

  loadAll(): void {
    this.loadChannels();
    this.loadPolicy();
    this.loadBrands();
    this.loadParams();
  }

  setTab(tab: SettingsTab): void {
    this.tab.set(tab);
    this.nav.patchQuery({ settingsTab: tab }, '/settings');
  }

  loadChannels(): void {
    this.loading.set(true);
    this.api.mailChannels().subscribe({
      next: (response) => {
        this.loading.set(false);
        this.channels.set(response.data?.items ?? []);
        this.restoreChannelDrawer();
      },
      error: () => {
        this.loading.set(false);
        this.channels.set([]);
      },
    });
  }

  loadPolicy(): void {
    this.api.policy().subscribe({
      next: (response) => {
        const policy = response.data;
        this.policy.set(policy ?? null);
        if (policy) {
          this.policyMode.set(policy.sod_mode);
          this.policyReason.set(policy.sod_relaxed_reason ?? '');
          this.maskPublicVerify.set(policy.mask_public_verify);
        }
      },
      error: () => this.policy.set(null),
    });
  }

  loadBrands(): void {
    this.api.brandAssets().subscribe({
      next: (response) => this.brands.set(response.data?.items ?? []),
      error: () => this.brands.set([]),
    });
  }

  loadParams(): void {
    this.api.paramBindings().subscribe({
      next: (response) => this.params.set(response.data?.items ?? []),
      error: () => this.params.set([]),
    });
  }

  private restoreChannelDrawer(): void {
    if (!this.channelOpen()) {
      return;
    }
    const channel = this.editingChannel();
    if (channel) {
      this.applyChannelForm(channel);
    }
  }

  openChannel(channel?: MailChannel): void {
    if (channel) {
      this.applyChannelForm(channel);
    } else {
      this.mailForm.set({
        provider_type: 'SYSTEM_DEFAULT', scope_level: 'TENANT', branch_id: '', host: '', port: 587,
        use_tls: true, username: '', password: '', api_key: '', webhook_secret: '',
        sender_name: 'Open-ERP', sender_email: 'no-reply@openerp.9ms.io.vn',
      });
    }
    this.nav.patchQuery({ drawer: 'channel', channelId: channel?.id ?? null }, '/settings');
  }

  private applyChannelForm(channel: MailChannel): void {
    this.mailForm.set({
      provider_type: channel.provider_type, scope_level: channel.scope_level,
      branch_id: channel.branch_id ?? '', host: '', port: 587, use_tls: true,
      username: '', password: '', api_key: '', webhook_secret: '',
      sender_name: channel.sender_name, sender_email: channel.sender_email,
    });
  }

  closeChannel(): void {
    this.nav.patchQuery({ drawer: null, channelId: null }, '/settings');
  }

  patchMail(patch: Partial<MailForm>): void {
    this.mailForm.update((form) => ({ ...form, ...patch }));
  }

  saveChannel(): void {
    const form = this.mailForm();
    if (!form.sender_name.trim() || !form.sender_email.trim()) {
      this.ui.error('doctpl.error.required');
      return;
    }
    this.savingChannel.set(true);
    const payload: Record<string, unknown> = {
      provider_type: form.provider_type,
      scope_level: form.scope_level,
      branch_id: form.scope_level === 'BRANCH' ? form.branch_id || null : null,
      host: form.host || null,
      port: form.port || null,
      use_tls: form.use_tls,
      username: form.username || null,
      password: form.password || null,
      api_key: form.api_key || null,
      webhook_secret: form.webhook_secret || null,
      sender_name: form.sender_name,
      sender_email: form.sender_email,
    };
    this.api.saveMailChannel(payload, this.editingChannel()?.id).subscribe({
      next: () => {
        this.savingChannel.set(false);
        this.closeChannel();
        this.ui.success('doctpl.toast.saved');
        this.loadChannels();
      },
      error: (error) => {
        this.savingChannel.set(false);
        this.ui.error(error?.code ?? 'doctpl.error.save');
      },
    });
  }

  copyWebhook(channel: MailChannel): void {
    if (channel.webhook_url) {
      void this.ui.copy(channel.webhook_url, 'doctpl.toast.copyTechnical');
    }
  }

  copyText(value: string | null | undefined): void {
    if (value) {
      void this.ui.copy(value, 'doctpl.toast.copyTechnical');
    }
  }

  savePolicy(): void {
    if (this.policyMode() === 'RELAXED_SINGLE_APPROVER' && this.policyReason().trim().length < 10) {
      this.ui.error('doctpl.error.reasonTooShort');
      return;
    }
    this.savingPolicy.set(true);
    this.api.updateSodPolicy({
      sod_mode: this.policyMode(),
      reason: this.policyReason(),
      mask_public_verify: this.maskPublicVerify(),
    }).subscribe({
      next: (response) => {
        this.savingPolicy.set(false);
        this.policy.set(response.data);
        this.ui.success('doctpl.toast.saved');
      },
      error: (error) => {
        this.savingPolicy.set(false);
        this.ui.error(error?.code ?? 'doctpl.error.save');
      },
    });
  }

  uploadBrand(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    if (!file) return;
    this.uploadingBrand.set(true);
    this.api.uploadBrandAsset(file, 'LOGO', 'TENANT', '', file.name).subscribe({
      next: () => {
        this.uploadingBrand.set(false);
        this.ui.success('doctpl.toast.uploaded');
        this.loadBrands();
      },
      error: (error) => {
        this.uploadingBrand.set(false);
        this.ui.error(error?.code ?? 'doctpl.error.upload');
      },
    });
    input.value = '';
  }

  openBrand(brand: BrandAsset): void {
    if (brand.signed_url) {
      window.open(brand.signed_url, '_blank', 'noopener');
    }
  }

  statusVariant(status: string): ColorVariant {
    switch (status) {
      case 'ACTIVE':
      case 'DELIVERED':
      case 'COMPLETED': return ColorVariant.SUCCESS;
      case 'PENDING_APPROVAL':
      case 'DRAFT': return ColorVariant.WARNING;
      case 'INACTIVE':
      case 'FAILED': return ColorVariant.DANGER;
      default: return ColorVariant.DEFAULT;
    }
  }

  // ------------------------------------------------------------ query sync
  private patchMailQuery(patch: Record<string, string | number | null>): void {
    this.nav.patchQuery({
      mailQ: this.mailQ() || null, mailProvider: this.mailProvider() || null,
      mailScope: this.mailScope() || null, mailStatus: this.mailStatus() || null,
      mailSort: this.mailSort() === 'updated_at' ? null : this.mailSort(),
      mailDir: this.mailDir() === 'desc' ? null : this.mailDir(),
      mailPage: this.mailPage() > 0 ? this.mailPage() : null,
      mailSize: this.mailSize() === 100 ? null : this.mailSize(),
      ...patch,
    }, '/settings');
  }

  private patchBrandQuery(patch: Record<string, string | number | null>): void {
    this.nav.patchQuery({
      brandQ: this.brandQ() || null, brandType: this.brandType() || null,
      brandStatus: this.brandStatus() || null,
      brandSort: this.brandSort() === 'created_at' ? null : this.brandSort(),
      brandDir: this.brandDir() === 'desc' ? null : this.brandDir(),
      brandPage: this.brandPage() > 0 ? this.brandPage() : null,
      brandSize: this.brandSize() === 100 ? null : this.brandSize(),
      ...patch,
    }, '/settings');
  }

  private patchParamQuery(patch: Record<string, string | number | null>): void {
    this.nav.patchQuery({
      paramQ: this.paramQ() || null, paramScope: this.paramScope() || null,
      paramActive: this.paramActive() || null,
      paramSort: this.paramSort() === 'template_code' ? null : this.paramSort(),
      paramDir: this.paramDir() === 'asc' ? null : this.paramDir(),
      paramPage: this.paramPage() > 0 ? this.paramPage() : null,
      paramSize: this.paramSize() === 100 ? null : this.paramSize(),
      ...patch,
    }, '/settings');
  }

  setMailFilter(patch: { provider?: string; scope?: string; status?: string; q?: string }): void {
    if (patch.provider !== undefined) this.mailProvider.set(patch.provider);
    if (patch.scope !== undefined) this.mailScope.set(patch.scope);
    if (patch.status !== undefined) this.mailStatus.set(patch.status);
    if (patch.q !== undefined) this.mailQ.set(patch.q);
    this.mailPage.set(0);
    this.patchMailQuery({});
  }

  setBrandFilter(patch: { type?: string; status?: string; q?: string }): void {
    if (patch.type !== undefined) this.brandType.set(patch.type);
    if (patch.status !== undefined) this.brandStatus.set(patch.status);
    if (patch.q !== undefined) this.brandQ.set(patch.q);
    this.brandPage.set(0);
    this.patchBrandQuery({});
  }

  setParamFilter(patch: { scope?: string; active?: string; q?: string }): void {
    if (patch.scope !== undefined) this.paramScope.set(patch.scope);
    if (patch.active !== undefined) this.paramActive.set(patch.active);
    if (patch.q !== undefined) this.paramQ.set(patch.q);
    this.paramPage.set(0);
    this.patchParamQuery({});
  }

  setMailSort(field: string, direction: Direction): void {
    this.mailSort.set(field);
    this.mailDir.set(direction);
    this.patchMailQuery({});
  }

  setBrandSort(field: string, direction: Direction): void {
    this.brandSort.set(field);
    this.brandDir.set(direction);
    this.patchBrandQuery({});
  }

  setParamSort(field: string, direction: Direction): void {
    this.paramSort.set(field);
    this.paramDir.set(direction);
    this.patchParamQuery({});
  }

  mailPageChange(page: number): void {
    this.mailPage.set(page);
    this.patchMailQuery({});
  }

  mailSizeChange(size: number): void {
    this.mailSize.set(size);
    this.mailPage.set(0);
    this.patchMailQuery({});
  }

  brandPageChange(page: number): void {
    this.brandPage.set(page);
    this.patchBrandQuery({});
  }

  brandSizeChange(size: number): void {
    this.brandSize.set(size);
    this.brandPage.set(0);
    this.patchBrandQuery({});
  }

  paramPageChange(page: number): void {
    this.paramPage.set(page);
    this.patchParamQuery({});
  }

  paramSizeChange(size: number): void {
    this.paramSize.set(size);
    this.paramPage.set(0);
    this.patchParamQuery({});
  }

  onMailOrder(order: string[]): void {
    this.mailPrefs.update((prefs) => ({ ...prefs, order }));
    this.persistPrefs(MAIL_PREFS, this.mailPrefs());
  }

  onMailHidden(hidden: string[]): void {
    this.mailPrefs.update((prefs) => ({ ...prefs, hidden }));
    this.persistPrefs(MAIL_PREFS, this.mailPrefs());
  }

  onBrandOrder(order: string[]): void {
    this.brandPrefs.update((prefs) => ({ ...prefs, order }));
    this.persistPrefs(BRAND_PREFS, this.brandPrefs());
  }

  onBrandHidden(hidden: string[]): void {
    this.brandPrefs.update((prefs) => ({ ...prefs, hidden }));
    this.persistPrefs(BRAND_PREFS, this.brandPrefs());
  }

  onParamOrder(order: string[]): void {
    this.paramPrefs.update((prefs) => ({ ...prefs, order }));
    this.persistPrefs(PARAM_PREFS, this.paramPrefs());
  }

  onParamHidden(hidden: string[]): void {
    this.paramPrefs.update((prefs) => ({ ...prefs, hidden }));
    this.persistPrefs(PARAM_PREFS, this.paramPrefs());
  }

  // ------------------------------------------------------------ context menus
  mailContext = (row: MailChannel): ContextMenuItem[] => [
    { id: 'doctpl-settings-mail-context-edit', labelKey: 'doctpl.settings.mail.edit', icon: 'mail', action: () => this.openChannel(row) },
    { id: 'doctpl-settings-mail-context-copy-webhook', labelKey: 'doctpl.settings.webhook', icon: 'copy', action: () => this.copyWebhook(row) },
    { id: 'doctpl-settings-mail-context-copy-sender', labelKey: 'doctpl.settings.senderEmail', icon: 'copy', action: () => this.copyText(row.sender_email) },
    { id: 'doctpl-settings-mail-context-filter', labelKey: 'doctpl.context.filterByCell', icon: 'filter', action: () => this.setMailFilter({ provider: row.provider_type }) },
    { id: 'doctpl-settings-mail-context-sort', labelKey: 'doctpl.context.sortByColumn', icon: 'columns', action: () => this.setMailSort('updated_at', this.mailDir() === 'asc' ? 'desc' : 'asc') },
  ];

  brandContext = (row: BrandAsset): ContextMenuItem[] => [
    { id: 'doctpl-settings-brands-context-open', labelKey: 'doctpl.context.preview', icon: 'eye', action: () => this.openBrand(row) },
    { id: 'doctpl-settings-brands-context-copy-sha', labelKey: 'doctpl.context.copySha', icon: 'copy', action: () => this.copyText(row.sha256_hash) },
    { id: 'doctpl-settings-brands-context-filter', labelKey: 'doctpl.context.filterByCell', icon: 'filter', action: () => this.setBrandFilter({ type: row.asset_type }) },
    { id: 'doctpl-settings-brands-context-sort', labelKey: 'doctpl.context.sortByColumn', icon: 'columns', action: () => this.setBrandSort('created_at', this.brandDir() === 'asc' ? 'desc' : 'asc') },
  ];

  paramContext = (row: RuntimeParamBinding): ContextMenuItem[] => [
    { id: 'doctpl-settings-params-context-filter-template', labelKey: 'doctpl.context.filterByCell', icon: 'filter', action: () => this.setParamFilter({ q: row.template_code }) },
    { id: 'doctpl-settings-params-context-filter-active', labelKey: 'doctpl.settings.sod.mode', icon: 'filter', action: () => this.setParamFilter({ active: String(row.active) }) },
    { id: 'doctpl-settings-params-context-sort', labelKey: 'doctpl.context.sortByColumn', icon: 'columns', action: () => this.setParamSort('template_code', this.paramDir() === 'asc' ? 'desc' : 'asc') },
  ];

  // ------------------------------------------------------------ display helpers
  webhookShort(value: string | null | undefined): string {
    return value ? value.replace(/^https?:\/\/[^/]+/, '…') : this.i18n.t('doctpl.common.none');
  }

  channelValue(row: MailChannel, key: string): string {
    const value = (row as unknown as Record<string, unknown>)[key];
    if (value == null || value === '') return this.i18n.t('doctpl.common.none');
    if (key === 'updated_at') return new Date(String(value)).toLocaleString();
    return String(value);
  }

  brandValue(row: BrandAsset, key: string): string {
    const value = (row as unknown as Record<string, unknown>)[key];
    if (value == null || value === '') return this.i18n.t('doctpl.common.none');
    if (key === 'sha256_hash') return this.shaShort(String(value));
    if (key === 'mime_type') return friendlyMime(String(value));
    return String(value);
  }

  paramValue(row: RuntimeParamBinding, key: string): string {
    if (key === 'pinned_form_version') {
      return row.pinned_form_version ? `v${row.pinned_form_version}` : this.i18n.t('doctpl.common.none');
    }
    if (key === 'form_id') {
      return maskId(row.form_id);
    }
    const value = (row as unknown as Record<string, unknown>)[key];
    return value == null || value === '' ? this.i18n.t('doctpl.common.none') : String(value);
  }

  shaShort(value: string | null | undefined): string {
    return value ? `${value.slice(0, 12)}…` : this.i18n.t('doctpl.common.none');
  }

  private visibleColumns(columns: TableColumn[], prefs: TablePrefs): TableColumn[] {
    const order = prefs.order.length ? prefs.order : columns.map((column) => column.key);
    return order
      .map((key) => columns.find((column) => column.key === key))
      .filter((column): column is TableColumn => !!column && !prefs.hidden.includes(column.key));
  }

  private filterRows<T>(items: T[], term: string, text: (row: T) => string, filter: (row: T) => boolean,
                        sort: string, dir: Direction): T[] {
    const needle = term.trim().toLowerCase();
    return items
      .filter((row) => (!needle || text(row).toLowerCase().includes(needle)) && filter(row))
      .sort((left, right) => {
        const a = (left as unknown as Record<string, unknown>)[sort];
        const b = (right as unknown as Record<string, unknown>)[sort];
        const compare = String(a ?? '').localeCompare(String(b ?? ''), undefined, { numeric: true });
        return dir === 'asc' ? compare : -compare;
      });
  }

  private pageRows<T>(items: T[], page: number, size: number): T[] {
    const start = Math.max(0, page) * size;
    return items.slice(start, start + size);
  }

  private totalPages(total: number, size: number): number {
    return size > 0 ? Math.ceil(total / size) : 0;
  }

  private mobileHidden(keys: string[]): string[] {
    return typeof window !== 'undefined' && window.innerWidth < 768 ? keys : [];
  }

  private loadPrefs(key: string, defaults: string[] = []): TablePrefs {
    try {
      const raw = localStorage.getItem(key);
      if (!raw) return { order: [], hidden: defaults };
      const parsed = JSON.parse(raw) as TablePrefs;
      return { order: parsed.order ?? [], hidden: parsed.hidden ?? [] };
    } catch {
      return { order: [], hidden: [] };
    }
  }

  private persistPrefs(key: string, prefs: TablePrefs): void {
    localStorage.setItem(key, JSON.stringify(prefs));
  }
}
