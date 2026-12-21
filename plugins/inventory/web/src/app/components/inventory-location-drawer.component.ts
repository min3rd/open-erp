import { ChangeDetectionStrategy, Component, computed, effect, inject, input, output, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import {
  ApiErrorResponse,
  DrawerComponent,
  I18nService,
  SelectOption,
  SharpButtonComponent,
  SharpInputComponent,
  SharpSelectComponent,
  TranslatePipe,

  FormActionsComponent,
  FormGridComponent
} from '@shared';
import { InventoryApiService, RackDto, ZoneDto } from '../core/inventory-api.service';
import { InventoryErrorMapper } from '../core/inventory-error.mapper';
import { InventoryToastService } from '../core/inventory-toast.service';
import { focusFirstInventoryField } from '../core/inventory-confirm-escape';
import { InventoryToastStackComponent } from './inventory-toast-stack.component';

/** Create Zone / Rack / Bin under a warehouse (F2). */
@Component({
  selector: 'app-inventory-location-drawer',
  standalone: true,
  imports: [
    CommonModule,
    DrawerComponent,
    SharpButtonComponent,
    SharpInputComponent,
    SharpSelectComponent,
    TranslatePipe,
    InventoryToastStackComponent,

    FormActionsComponent,
    FormGridComponent
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './inventory-location-drawer.component.html',
})
export class InventoryLocationDrawerComponent {
  private api = inject(InventoryApiService);
  private i18n = inject(I18nService);
  private errors = inject(InventoryErrorMapper);
  private toast = inject(InventoryToastService);

  readonly kind = input<'zone' | 'rack' | 'bin'>('zone');
  readonly warehouseId = input('');
  readonly zoneId = input('');
  readonly rackId = input('');

  readonly close = output<void>();
  readonly saved = output<void>();

  readonly code = signal('');
  readonly name = signal('');
  readonly sortOrder = signal('0');
  readonly zone = signal('');
  readonly rack = signal('');
  readonly zones = signal<ZoneDto[]>([]);
  readonly racks = signal<RackDto[]>([]);
  readonly busy = signal(false);
  readonly errorText = signal('');
  readonly fieldErrors = signal<Record<string, string>>({});

  readonly titleKey = computed(() =>
    this.kind() === 'zone' ? 'inventory.location.zone.create'
      : this.kind() === 'rack' ? 'inventory.location.rack.create' : 'inventory.location.bin.create');
  readonly zoneOptions = computed<SelectOption[]>(() => [
    { value: '', labelKey: 'inventory.field.zone_select' },
    ...this.zones().map((z) => ({ value: z.id, label: `${z.code}${z.name && z.name !== z.code ? ` - ${z.name}` : ''}` })),
  ]);
  readonly rackOptions = computed<SelectOption[]>(() => [
    { value: '', labelKey: 'inventory.field.rack_select' },
    ...this.racks().map((r) => ({ value: r.id, label: `${r.code}${r.name && r.name !== r.code ? ` - ${r.name}` : ''}` })),
  ]);

  constructor() {
    let initialized = false;
    effect(() => {
      const kind = this.kind();
      const warehouseId = this.warehouseId();
      if (kind === 'bin' && this.zoneId()) {
        this.zone.set(this.zoneId());
      }
      if (kind === 'bin' && this.rackId()) {
        this.rack.set(this.rackId());
      }
      if (!initialized && kind === 'bin' && warehouseId) {
        initialized = true;
        this.loadZones();
        this.loadRacks();
      }
    });
  }

  private loadZones(): void {
    this.api.listZones(this.warehouseId()).subscribe({
      next: (res) => this.zones.set(res.data?.items ?? []),
      error: () => this.zones.set([]),
    });
  }

  private loadRacks(): void {
    this.api.listRacks(this.warehouseId()).subscribe({
      next: (res) => this.racks.set(res.data?.items ?? []),
      error: () => this.racks.set([]),
    });
  }

  fieldError(field: string): string {
    return this.fieldErrors()[field] ?? '';
  }

  submit(): void {
    if (this.busy()) {
      return;
    }
    const errors: Record<string, string> = {};
    if (!this.code().trim()) {
      errors['code'] = this.i18n.t('inventory.field.required');
    }
    if (this.kind() !== 'bin' && !this.name().trim()) {
      errors['name'] = this.i18n.t('inventory.field.required');
    }
    if (this.kind() === 'rack' && !this.zoneId()) {
      errors['zone_id'] = this.i18n.t('inventory.field.required');
    }
    this.fieldErrors.set(errors);
    if (Object.keys(errors).length) {
      this.focusFirstFieldError(errors);
      return;
    }
    this.busy.set(true);
    this.errorText.set('');
    const sort = Number(this.sortOrder()) || 0;
    const onSuccess = (messageKey: string): void => {
      this.busy.set(false);
      this.toast.notify('success', messageKey);
      this.saved.emit();
      this.close.emit();
    };
    const onError = (err: ApiErrorResponse): void => this.applyError(err);

    if (this.kind() === 'zone') {
      this.api.createZone(this.warehouseId(), {
        code: this.code().trim(),
        name: this.name().trim(),
        sort_order: sort,
      }).subscribe({
        next: () => onSuccess('inventory.toast.zone_created'),
        error: onError,
      });
    } else if (this.kind() === 'rack') {
      this.api.createRack(this.zoneId(), {
        code: this.code().trim(),
        name: this.name().trim(),
        sort_order: sort,
      }).subscribe({
        next: () => onSuccess('inventory.toast.rack_created'),
        error: onError,
      });
    } else {
      this.api.createBin(this.warehouseId(), {
        code: this.code().trim(),
        name: this.name().trim() || null,
        zone_id: this.zone() || null,
        rack_id: this.rack() || null,
      }).subscribe({
        next: () => onSuccess('inventory.toast.bin_created'),
        error: onError,
      });
    }
  }

  private focusFirstFieldError(fields: Record<string, string>): void {
    focusFirstInventoryField(fields, [
      ['code', 'inventory-location-input-code'],
      ['name', 'inventory-location-input-name'],
      ['zone_id', 'inventory-location-input-zone'],
      ['rack_id', 'inventory-location-input-rack'],
    ]);
  }

  private applyError(err: ApiErrorResponse): void {
    this.busy.set(false);
    const mapped = this.errors.map(err);
    const fields: Record<string, string> = {};
    for (const item of mapped.fields) {
      if (item.field) {
        fields[item.field] = item.message;
      }
    }
    this.fieldErrors.set(fields);
    if (Object.keys(fields).length) {
      this.errorText.set('');
      this.focusFirstFieldError(fields);
    } else {
      this.errorText.set(mapped.message);
    }
  }
}
