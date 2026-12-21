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
import {
  BinDto,
  BulkLocationRequest,
  BulkLocationResultDto,
  InventoryApiService,
  RackDto,
  ZoneDto,
} from '../core/inventory-api.service';
import { InventoryErrorMapper } from '../core/inventory-error.mapper';
import { InventoryToastService } from '../core/inventory-toast.service';
import { focusInventoryElement } from '../core/inventory-confirm-escape';

interface PreviewRack {
  code: string;
  sortOrder: number;
  gridRow: number;
}

interface PreviewBin {
  rackCode: string;
  code: string;
  gridRow: number;
  gridCol: number;
}

interface WizardPreview {
  racks: PreviewRack[];
  bins: PreviewBin[];
  errors: string[];
  valid: boolean;
  duplicateCount: number;
}

const MAX_RACKS = 100;
const MAX_BINS = 2000;

function applyTemplate(template: string, values: Record<string, string | number>): string {
  return template.replace(/\{(zone|rack|rack_index|bin_index|index)(?::(\d+))?\}/g, (_match, token: string, pad?: string) => {
    const value = values[token];
    if (value === undefined || value === null) {
      return '';
    }
    if (pad) {
      const width = Math.max(1, Math.min(6, Number(pad)));
      return String(value).padStart(width, '0');
    }
    return String(value);
  });
}

function parsePositiveInt(raw: string): number | null {
  const text = raw.trim();
  if (!/^\d+$/.test(text)) {
    return null;
  }
  const value = Number(text);
  return Number.isInteger(value) && value >= 1 ? value : null;
}

/** Stacked drawer wizard for bulk zone/rack/bin grid creation (DES-UI-S13-003 §5.2). */
@Component({
  selector: 'app-inventory-location-grid-wizard',
  standalone: true,
  imports: [
    CommonModule,
    DrawerComponent,
    SharpButtonComponent,
    SharpInputComponent,
    SharpSelectComponent,
    TranslatePipe,

    FormActionsComponent,
    FormGridComponent
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './inventory-location-grid-wizard.component.html',
})
export class InventoryLocationGridWizardComponent {
  private api = inject(InventoryApiService);
  private i18n = inject(I18nService);
  private errors = inject(InventoryErrorMapper);
  private toast = inject(InventoryToastService);

  readonly warehouseId = input.required<string>();
  readonly zones = input<ZoneDto[]>([]);
  readonly racks = input<RackDto[]>([]);
  readonly bins = input<BinDto[]>([]);
  readonly canManage = input(false);
  readonly initialZoneId = input('');

  readonly saved = output<{ zoneId: string; result: BulkLocationResultDto | null }>();
  readonly closed = output<void>();

  readonly zoneMode = signal<'existing' | 'new'>('existing');
  readonly zoneId = signal('');
  readonly zoneCode = signal('');
  readonly zoneName = signal('');
  readonly rackCount = signal('1');
  readonly rackTemplate = signal('R{index:2}');
  readonly rackStart = signal('1');
  readonly binCount = signal('1');
  readonly binTemplate = signal('{zone}-{rack}-{index:2}');
  readonly binStart = signal('1');

  readonly busy = signal(false);
  readonly globalErrors = signal<string[]>([]);
  readonly fieldErrors = signal<Record<string, string>>({});
  readonly pendingIdempotencyKey = signal<string | null>(null);
  readonly pendingPayload = signal<string | null>(null);

  readonly zoneModeOptions: SelectOption[] = [
    { value: 'existing', labelKey: 'inventory.location.grid.wizard.zone.existing' },
    { value: 'new', labelKey: 'inventory.location.grid.wizard.zone.new' },
  ];

  readonly zoneOptions = computed<SelectOption[]>(() =>
    this.zones().map((zone) => ({
      value: zone.id,
      label: zone.name && zone.name !== zone.code ? `${zone.code} - ${zone.name}` : zone.code,
    })),
  );

  readonly zoneFieldErrors = computed<Record<string, string>>(() => {
    const errors: Record<string, string> = {};
    if (this.zoneMode() === 'existing') {
      if (!this.zoneId() || !this.zones().some((zone) => zone.id === this.zoneId())) {
        errors['zone'] = this.i18n.t('inventory.field.required');
      }
      return errors;
    }
    const code = this.zoneCode().trim();
    const name = this.zoneName().trim();
    if (!code) {
      errors['zone.code'] = this.i18n.t('inventory.field.required');
    } else if (code.length > 64) {
      errors['zone.code'] = this.i18n.t('inventory.error.INV_VALIDATION_MAX_LENGTH', { max: 64 });
    }
    if (!name) {
      errors['zone.name'] = this.i18n.t('inventory.field.required');
    } else if (name.length > 255) {
      errors['zone.name'] = this.i18n.t('inventory.error.INV_VALIDATION_MAX_LENGTH', { max: 255 });
    }
    return errors;
  });

  readonly preview = computed<WizardPreview>(() => {
    const errors: string[] = [];
    const racksOut: PreviewRack[] = [];
    const binsOut: PreviewBin[] = [];
    let duplicateCount = 0;

    const rackCountValue = parsePositiveInt(this.rackCount());
    const rackStartValue = parsePositiveInt(this.rackStart());
    const binCountValue = parsePositiveInt(this.binCount());
    const binStartValue = parsePositiveInt(this.binStart());
    if (
      rackCountValue === null || rackStartValue === null
      || binCountValue === null || binStartValue === null
    ) {
      errors.push(this.i18n.t('inventory.location.grid.wizard.invalid_number'));
      return { racks: [], bins: [], errors, valid: false, duplicateCount };
    }

    if (rackCountValue > MAX_RACKS || rackCountValue * binCountValue > MAX_BINS) {
      errors.push(this.i18n.t('inventory.location.grid.wizard.limit_exceeded', {
        max_racks: MAX_RACKS,
        max_bins: MAX_BINS,
      }));
      return { racks: [], bins: [], errors, valid: false, duplicateCount };
    }

    const selectedZone = this.zoneMode() === 'existing'
      ? this.zones().find((zone) => zone.id === this.zoneId()) ?? null
      : null;
    const zoneCodeValue = (this.zoneMode() === 'existing' ? selectedZone?.code ?? '' : this.zoneCode().trim());
    const zoneIdValue = this.zoneMode() === 'existing' ? selectedZone?.id ?? '' : '';

    const existingRacks = zoneIdValue ? this.racks().filter((rack) => rack.zone_id === zoneIdValue) : [];
    const existingBins = zoneIdValue ? this.bins().filter((bin) => bin.zone_id === zoneIdValue) : [];
    const existingRackCodes = new Set(existingRacks.map((rack) => rack.code));
    const existingBinCodes = new Set(existingBins.map((bin) => bin.code));
    const existingRackRows = new Set(
      existingRacks
        .map((rack) => rack.grid_row)
        .filter((value): value is number => value !== null && value !== undefined),
    );
    const existingBinSlots = new Set(
      existingBins
        .filter((bin) => bin.grid_row != null && bin.grid_col != null)
        .map((bin) => `${bin.grid_row}:${bin.grid_col}:${bin.grid_level ?? 0}`),
    );

    const rackCodes = new Set<string>();
    const rackRows = new Set<number>();
    const binCodes = new Set<string>();
    const binSlots = new Set<string>();
    let templateInvalid = false;

    const rackTemplateText = this.rackTemplate();
    const binTemplateText = this.binTemplate();

    for (let i = 0; i < rackCountValue; i += 1) {
      const seq = rackStartValue + i;
      const code = applyTemplate(rackTemplateText, { zone: zoneCodeValue, index: seq, rack_index: seq }).trim();
      if (!code || code.length > 64) {
        templateInvalid = true;
        continue;
      }
      if (rackCodes.has(code) || existingRackCodes.has(code)) {
        duplicateCount += 1;
      }
      if (rackRows.has(seq) || existingRackRows.has(seq)) {
        duplicateCount += 1;
      }
      rackCodes.add(code);
      rackRows.add(seq);
      racksOut.push({ code, sortOrder: seq, gridRow: seq });
    }

    for (const rack of racksOut) {
      for (let j = 0; j < binCountValue; j += 1) {
        const binSeq = binStartValue + j;
        const code = applyTemplate(binTemplateText, {
          zone: zoneCodeValue,
          rack: rack.code,
          index: binSeq,
          bin_index: binSeq,
        }).trim();
        if (!code || code.length > 64) {
          templateInvalid = true;
          continue;
        }
        const col = j + 1;
        const slot = `${rack.gridRow}:${col}:0`;
        if (binCodes.has(code) || existingBinCodes.has(code)) {
          duplicateCount += 1;
        }
        if (binSlots.has(slot) || existingBinSlots.has(`${rack.gridRow}:${col}:0`)) {
          duplicateCount += 1;
        }
        binCodes.add(code);
        binSlots.add(slot);
        binsOut.push({ rackCode: rack.code, code, gridRow: rack.gridRow, gridCol: col });
      }
    }

    if (templateInvalid) {
      errors.push(this.i18n.t('inventory.location.grid.wizard.invalid_template'));
    }
    if (duplicateCount > 0) {
      errors.push(this.i18n.t('inventory.location.grid.wizard.duplicates', { count: duplicateCount }));
    }
    const fieldInvalid = Object.keys(this.zoneFieldErrors()).length > 0;
    const valid = errors.length === 0 && !fieldInvalid && racksOut.length > 0 && binsOut.length > 0;
    return { racks: racksOut, bins: binsOut, errors, valid, duplicateCount };
  });

  readonly previewRacks = computed(() => this.preview().racks.slice(0, 20));
  readonly previewBins = computed(() => this.preview().bins.slice(0, 40));
  readonly canSave = computed(() => this.canManage() && !this.busy() && this.preview().valid);

  constructor() {
    effect(() => {
      const zones = this.zones();
      if (!zones.length || this.zoneId()) {
        return;
      }
      const preferred = this.initialZoneId();
      const found = zones.find((zone) => zone.id === preferred);
      this.zoneId.set(found?.id ?? zones[0].id);
    });
  }

  fieldError(key: string): string {
    return this.fieldErrors()[key] ?? this.zoneFieldErrors()[key] ?? '';
  }

  onZoneModeChange(value: string): void {
    this.zoneMode.set(value === 'new' ? 'new' : 'existing');
    this.globalErrors.set([]);
  }

  runPreview(): void {
    if (typeof document === 'undefined') {
      return;
    }
    const element = document.getElementById('inventory-location-grid-wizard-preview');
    element?.scrollIntoView({ block: 'nearest' });
  }

  close(): void {
    this.closed.emit();
  }

  save(): void {
    if (this.busy() || !this.canManage()) {
      return;
    }
    const preview = this.preview();
    if (!preview.valid) {
      return;
    }
    const request: BulkLocationRequest = {
      idempotency_key: '',
      racks: preview.racks.map((rack) => ({
        code: rack.code,
        name: null,
        sort_order: rack.sortOrder,
        grid_row: rack.gridRow,
      })),
      bins: preview.bins.map((bin) => ({
        rack_code: bin.rackCode,
        code: bin.code,
        name: null,
        grid_row: bin.gridRow,
        grid_col: bin.gridCol,
        grid_level: null,
      })),
    };
    if (this.zoneMode() === 'existing') {
      request.zone_id = this.zoneId();
    } else {
      request.zone = {
        code: this.zoneCode().trim(),
        name: this.zoneName().trim(),
        sort_order: 0,
      };
    }
    const payloadJson = JSON.stringify(request);
    let key = this.pendingIdempotencyKey();
    if (!key || this.pendingPayload() !== payloadJson) {
      key = this.newIdempotencyKey();
      this.pendingIdempotencyKey.set(key);
      this.pendingPayload.set(payloadJson);
    }
    request.idempotency_key = key;

    this.busy.set(true);
    this.globalErrors.set([]);
    this.fieldErrors.set({});
    this.api.bulkCreateLocations(this.warehouseId(), request).subscribe({
      next: (res) => {
        this.busy.set(false);
        this.pendingIdempotencyKey.set(null);
        this.pendingPayload.set(null);
        this.toast.notify('success', 'inventory.location.grid.wizard.saved');
        const result = res.data ?? null;
        const zoneId = result?.zone?.id || this.zoneId();
        this.saved.emit({ zoneId, result });
      },
      error: (err: ApiErrorResponse) => {
        this.busy.set(false);
        this.applyBulkError(err);
      },
    });
  }

  private newIdempotencyKey(): string {
    if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
      return crypto.randomUUID();
    }
    const bytes = new Uint8Array(16);
    if (typeof crypto !== 'undefined' && typeof crypto.getRandomValues === 'function') {
      crypto.getRandomValues(bytes);
    } else {
      for (let i = 0; i < bytes.length; i += 1) {
        bytes[i] = Math.floor(Math.random() * 256);
      }
    }
    bytes[6] = (bytes[6] & 0x0f) | 0x40;
    bytes[8] = (bytes[8] & 0x3f) | 0x80;
    const hex = Array.from(bytes, (byte) => byte.toString(16).padStart(2, '0')).join('');
    return `${hex.slice(0, 8)}-${hex.slice(8, 12)}-${hex.slice(12, 16)}-${hex.slice(16, 20)}-${hex.slice(20)}`;
  }

  private applyBulkError(err: ApiErrorResponse): void {
    const mapped = this.errors.map(err);
    const fields: Record<string, string> = {};
    const remaining: string[] = [];
    for (const item of mapped.fields) {
      if (item.field === 'zone.code') {
        fields['zone.code'] = item.message;
      } else if (item.field === 'zone.name') {
        fields['zone.name'] = item.message;
      } else if (item.field === 'zone') {
        fields['zone'] = item.message;
      } else {
        remaining.push(item.message);
      }
    }
    this.fieldErrors.set(fields);
    if (!mapped.fields.length) {
      this.globalErrors.set([mapped.message]);
    } else if (remaining.length) {
      const total = Number(mapped.params?.['total_errors'] ?? remaining.length);
      const shown = remaining.slice(0, 5);
      if (Number.isFinite(total) && total > shown.length) {
        shown.push(this.i18n.t('inventory.location.grid.wizard.more_errors', { count: total - shown.length }));
      }
      this.globalErrors.set(shown);
    } else {
      this.globalErrors.set([]);
    }
    const code = String(err?.code ?? '');
    if (code !== 'NETWORK_ERROR' && code !== 'TIMEOUT') {
      this.pendingIdempotencyKey.set(null);
      this.pendingPayload.set(null);
    }
    if (fields['zone.code']) {
      focusInventoryElement('inventory-location-grid-wizard-input-zone-code');
    } else if (fields['zone.name']) {
      focusInventoryElement('inventory-location-grid-wizard-input-zone-name');
    } else if (fields['zone']) {
      focusInventoryElement('inventory-location-grid-wizard-input-zone');
    } else if (code === 'NETWORK_ERROR') {
      // Keep the same idempotency key so a manual retry is idempotent.
    }
  }
}
