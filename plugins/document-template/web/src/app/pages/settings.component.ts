import { CommonModule } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import {
  BadgeComponent,
  ColorVariant,
  DrawerComponent,
  IconComponent,
  SelectOption,
  SharpButtonComponent,

  SharpSelectComponent,

  TableColumn,
  TableComponent,
  TranslatePipe,
} from '@shared';
import {
  BrandAsset,
  MAIL_PROVIDER_TYPES,
  MailChannel,
  MailProviderType,
  Policy,
  RuntimeParamBinding,
  TemplateScopeLevel,
} from '../models/doctpl.model';
import { DoctplRouteService } from '../services/doctpl-route.service';
import { DoctplService } from '../services/doctpl.service';
import { DoctplUiService } from '../services/doctpl-ui.service';

type SettingsTab = 'mail' | 'sod' | 'brands' | 'params';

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

@Component({
  selector: 'app-doctpl-settings',
  standalone: true,
  imports: [
    CommonModule, FormsModule, TranslatePipe, BadgeComponent, DrawerComponent, IconComponent,
    SharpButtonComponent, SharpSelectComponent,
    TableComponent,
  ],
  templateUrl: './settings.component.html',
})
export class SettingsComponent implements OnInit {
  private api = inject(DoctplService);
  private nav = inject(DoctplRouteService);
  private ui = inject(DoctplUiService);

  readonly tab = signal<SettingsTab>('mail');
  readonly channels = signal<MailChannel[]>([]);
  readonly brands = signal<BrandAsset[]>([]);
  readonly params = signal<RuntimeParamBinding[]>([]);
  readonly policy = signal<Policy | null>(null);
  readonly loading = signal(false);
  readonly channelOpen = signal(false);
  readonly editingChannel = signal<MailChannel | null>(null);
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

  readonly channelColumns: TableColumn[] = [
    { key: 'provider_type', labelKey: 'doctpl.settings.provider', width: '14%' },
    { key: 'scope_level', labelKey: 'doctpl.table.scope', width: '10%' },
    { key: 'sender_email', labelKey: 'doctpl.settings.sender', width: '22%' },
    { key: 'webhook_url', labelKey: 'doctpl.settings.webhook', width: '34%', mono: true },
    { key: 'status', labelKey: 'doctpl.table.status', width: '10%' },
    { key: 'updated_at', labelKey: 'doctpl.table.updatedAt', width: '10%' },
  ];

  readonly brandColumns: TableColumn[] = [
    { key: 'asset_type', labelKey: 'doctpl.settings.assetType', width: '12%' },
    { key: 'name', labelKey: 'doctpl.table.name', width: '30%' },
    { key: 'scope_level', labelKey: 'doctpl.table.scope', width: '12%' },
    { key: 'mime_type', labelKey: 'doctpl.settings.mime', width: '18%' },
    { key: 'sha256_hash', labelKey: 'doctpl.table.sha256', width: '18%', mono: true },
    { key: 'status', labelKey: 'doctpl.table.status', width: '10%' },
  ];

  readonly paramColumns: TableColumn[] = [
    { key: 'template_code', labelKey: 'doctpl.table.template', width: '24%' },
    { key: 'entity_type', labelKey: 'doctpl.table.entityType', width: '22%' },
    { key: 'scope_level', labelKey: 'doctpl.table.scope', width: '12%' },
    { key: 'form_id', labelKey: 'doctpl.settings.formId', width: '30%', mono: true },
    { key: 'active', labelKey: 'doctpl.table.status', width: '12%' },
  ];

  readonly providerOptions: SelectOption[] = MAIL_PROVIDER_TYPES.map((provider) => ({
    value: provider, labelKey: `enum.doctpl_mail_provider.${provider}`,
  }));
  readonly scopeOptions: SelectOption[] = [
    { value: 'TENANT', labelKey: 'enum.doctpl_scope.TENANT' },
    { value: 'BRANCH', labelKey: 'enum.doctpl_scope.BRANCH' },
  ];

  readonly webhookProvider = computed(() => {
    const provider = this.mailForm().provider_type;
    return ['SENDGRID', 'AWS_SES', 'MAILGUN', 'POSTMARK'].includes(provider);
  });

  ngOnInit(): void {
    const query = this.nav.query();
    const tab = (query.get('settingsTab') as SettingsTab) || 'mail';
    if (['mail', 'sod', 'brands', 'params'].includes(tab)) {
      this.tab.set(tab);
    }
    this.loadAll();
  }

  loadAll(): void {
    this.loadChannels();
    this.loadPolicy();
    this.loadBrands();
    this.loadParams();
  }

  setTab(tab: SettingsTab): void {
    this.tab.set(tab);
    this.nav.patchQuery({ settingsTab: tab }, '/apps/document-template/settings');
  }

  loadChannels(): void {
    this.loading.set(true);
    this.api.mailChannels().subscribe({
      next: (response) => {
        this.loading.set(false);
        this.channels.set(response.data?.items ?? []);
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

  openChannel(channel?: MailChannel): void {
    this.editingChannel.set(channel ?? null);
    if (channel) {
      this.mailForm.set({
        provider_type: channel.provider_type, scope_level: channel.scope_level,
        branch_id: channel.branch_id ?? '', host: '', port: 587, use_tls: true,
        username: '', password: '', api_key: '', webhook_secret: '',
        sender_name: channel.sender_name, sender_email: channel.sender_email,
      });
    } else {
      this.mailForm.set({
        provider_type: 'SYSTEM_DEFAULT', scope_level: 'TENANT', branch_id: '', host: '', port: 587,
        use_tls: true, username: '', password: '', api_key: '', webhook_secret: '',
        sender_name: 'Open-ERP', sender_email: 'no-reply@openerp.9ms.io.vn',
      });
    }
    this.channelOpen.set(true);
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
        this.channelOpen.set(false);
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
      void this.ui.copy(channel.webhook_url);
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

  channelValue(row: MailChannel, key: string): string {
    const value = (row as unknown as Record<string, unknown>)[key];
    if (value == null || value === '') return '—';
    if (key === 'updated_at') return new Date(String(value)).toLocaleString();
    if (key === 'webhook_url') return String(value).replace(/^https?:\/\/[^/]+/, '…');
    if (key === 'provider_type') return String(value);
    return String(value);
  }

  brandValue(row: BrandAsset, key: string): string {
    const value = (row as unknown as Record<string, unknown>)[key];
    if (value == null || value === '') return '—';
    if (key === 'sha256_hash') return String(value).slice(0, 16) + '…';
    return String(value);
  }

  paramValue(row: RuntimeParamBinding, key: string): string {
    const value = (row as unknown as Record<string, unknown>)[key];
    return value == null || value === '' ? '—' : String(value);
  }
}
