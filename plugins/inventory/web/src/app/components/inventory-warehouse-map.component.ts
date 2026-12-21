import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  ElementRef,
  computed,
  effect,
  inject,
  input,
  output,
  signal,
  untracked,
  viewChild,
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { HttpBackend, HttpHeaders, HttpRequest, HttpResponse } from '@angular/common/http';
import { firstValueFrom, timeout } from 'rxjs';
import * as L from 'leaflet';
import { IconComponent, I18nService, SharpButtonComponent, SharpInputComponent, TranslatePipe } from '@shared';
import { InventoryApiService, MapConfigDto } from '../core/inventory-api.service';
import {
  formatCoordinate,
  validCoordinatePair,
  validateLocationFields,
} from '../core/inventory-display.util';

interface GeocodeResult {
  lat: number;
  lon: number;
  display_name: string;
}

const DEFAULT_CENTER: [number, number] = [16.0, 107.0];
const DEFAULT_ZOOM = 5;
const SELECTED_ZOOM = 15;
const MAX_RESULTS = 5;

let cachedMapConfig: MapConfigDto | null = null;

/**
 * Warehouse map (DES-UI-S13-003 §4 / TASK-777 / BUG-763).
 * Leaflet is bundled same-origin; tile URL/attribution/max zoom and geocoder
 * come from `GET /workspace/map-config`. Manual lat/lng/address inputs always
 * work, including when tiles/geocoder are offline.
 */
@Component({
  selector: 'app-inventory-warehouse-map',
  standalone: true,
  imports: [
    CommonModule,
    SharpButtonComponent,
    SharpInputComponent,
    IconComponent,
    TranslatePipe,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './inventory-warehouse-map.component.html',
})
export class InventoryWarehouseMapComponent {
  private api = inject(InventoryApiService);
  private i18n = inject(I18nService);
  private httpBackend = inject(HttpBackend);
  private destroyRef = inject(DestroyRef);

  readonly latitude = input<string>('');
  readonly longitude = input<string>('');
  readonly address = input<string>('');
  readonly editable = input<boolean>(false);
  readonly externalErrors = input<Record<string, string>>({});

  readonly latitudeChange = output<string>();
  readonly longitudeChange = output<string>();
  readonly addressChange = output<string>();
  readonly cleared = output<void>();

  readonly config = signal<MapConfigDto | null>(null);
  readonly configLoading = signal<boolean>(true);
  readonly configError = signal<boolean>(false);
  readonly ready = signal<boolean>(false);
  readonly offline = signal<boolean>(false);

  readonly searchQuery = signal<string>('');
  readonly searchBusy = signal<boolean>(false);
  readonly searchStatus = signal<'' | 'empty' | 'error' | 'rate_limited'>('');
  readonly results = signal<GeocodeResult[]>([]);

  readonly localErrors = computed(() =>
    validateLocationFields(this.latitude(), this.longitude(), this.address(), (key, params) =>
      this.i18n.t(key, params),
    ),
  );
  readonly latError = computed(() =>
    String(this.externalErrors()['latitude'] ?? '') || this.localErrors().latitude || '',
  );
  readonly lngError = computed(() =>
    String(this.externalErrors()['longitude'] ?? '') || this.localErrors().longitude || '',
  );
  readonly addressError = computed(() =>
    String(this.externalErrors()['address'] ?? '') || this.localErrors().address || '',
  );

  readonly hasCoordinates = computed(() =>
    validCoordinatePair(this.latitude(), this.longitude()) !== null,
  );
  readonly mapVisible = computed(() => this.editable() || this.hasCoordinates());
  readonly coordsText = computed(() => {
    const pair = validCoordinatePair(this.latitude(), this.longitude());
    return pair ? `${formatCoordinate(pair.lat)}, ${formatCoordinate(pair.lng)}` : '';
  });
  readonly statusText = computed(() => {
    const text = this.coordsText();
    return text ? `${this.i18n.t('inventory.warehouse.map.current')}: ${text}` : '';
  });

  private readonly canvas = viewChild<ElementRef<HTMLDivElement>>('mapCanvas');

  private map: L.Map | null = null;
  private marker: L.Marker | null = null;
  private tileLayer: L.TileLayer | null = null;
  private tileErrorTimes: number[] = [];
  private lastSearchAt = 0;
  private panTimer: ReturnType<typeof setTimeout> | null = null;
  private initializedContainer: HTMLElement | null = null;

  constructor() {
    this.loadConfig(false);

    effect(() => {
      const element = this.canvas()?.nativeElement;
      const cfg = this.config();
      const visible = this.mapVisible();
      if (!element || !cfg || !visible) {
        return;
      }
      untracked(() => this.initMap(element, cfg));
    });

    effect(() => {
      const pair = validCoordinatePair(this.latitude(), this.longitude());
      const editable = this.editable();
      untracked(() => {
        if (this.map) {
          this.syncMarker(pair, editable);
        }
      });
    });

    this.destroyRef.onDestroy(() => {
      if (this.panTimer) {
        clearTimeout(this.panTimer);
      }
      this.destroyMap();
    });
  }

  retry(): void {
    if (this.configError()) {
      this.configError.set(false);
      this.configLoading.set(true);
      this.loadConfig(true);
      return;
    }
    this.retryTiles();
  }

  private loadConfig(force: boolean): void {
    if (!force && cachedMapConfig) {
      this.config.set(cachedMapConfig);
      this.configLoading.set(false);
      return;
    }
    this.configLoading.set(true);
    this.configError.set(false);
    this.api.getMapConfig().subscribe({
      next: (res) => {
        this.configLoading.set(false);
        const data = res.data;
        if (!data) {
          this.configError.set(true);
          return;
        }
        cachedMapConfig = data;
        this.config.set(data);
      },
      error: () => {
        this.configLoading.set(false);
        this.configError.set(true);
      },
    });
  }

  private initMap(element: HTMLElement, cfg: MapConfigDto): void {
    if (this.map && this.initializedContainer === element) {
      this.ensureTileLayer(cfg);
      return;
    }
    this.destroyMap();
    const pair = validCoordinatePair(this.latitude(), this.longitude());
    const center: [number, number] = pair ? [pair.lat, pair.lng] : DEFAULT_CENTER;
    const zoom = pair ? SELECTED_ZOOM : DEFAULT_ZOOM;
    const map = L.map(element, {
      center,
      zoom,
      zoomControl: true,
      attributionControl: false,
    });
    this.map = map;
    this.initializedContainer = element;
    if (this.editable()) {
      map.on('click', (event: L.LeafletMouseEvent) => {
        if (!this.editable()) {
          return;
        }
        this.emitCoordinates(event.latlng.lat, event.latlng.lng);
      });
    }
    this.tileErrorTimes = [];
    this.offline.set(false);
    this.ensureTileLayer(cfg);
    this.syncMarker(pair, this.editable());
    this.ready.set(true);
    setTimeout(() => {
      if (this.map) {
        this.map.invalidateSize();
      }
    }, 0);
  }

  private ensureTileLayer(cfg: MapConfigDto): void {
    if (!this.map || this.tileLayer) {
      return;
    }
    const layer = L.tileLayer(cfg.tile_url_template, {
      maxZoom: cfg.max_zoom,
      attribution: cfg.tile_attribution,
    });
    layer.on('tileerror', () => this.onTileError());
    layer.addTo(this.map);
    this.tileLayer = layer;
  }

  private onTileError(): void {
    const now = Date.now();
    this.tileErrorTimes = this.tileErrorTimes.filter((time) => now - time <= 5000);
    this.tileErrorTimes.push(now);
    if (this.tileErrorTimes.length >= 2 && !this.offline()) {
      this.offline.set(true);
      if (this.tileLayer) {
        this.tileLayer.remove();
        this.tileLayer = null;
      }
    }
  }

  private retryTiles(): void {
    const cfg = this.config();
    if (!this.map || !cfg) {
      return;
    }
    this.offline.set(false);
    this.tileErrorTimes = [];
    if (this.tileLayer) {
      this.tileLayer.remove();
      this.tileLayer = null;
    }
    this.ensureTileLayer(cfg);
  }

  private syncMarker(pair: { lat: number; lng: number } | null, editable: boolean): void {
    if (!this.map) {
      return;
    }
    if (!pair) {
      if (this.marker) {
        this.marker.remove();
        this.marker = null;
      }
      return;
    }
    if (!this.marker) {
      const icon = L.divIcon({
        className: 'inventory-map-marker-wrapper',
        html: '<span class="inventory-map-marker"></span>',
        iconSize: [24, 24],
        iconAnchor: [12, 12],
      });
      const marker = L.marker([pair.lat, pair.lng], { icon, draggable: editable });
      marker.on('dragend', () => {
        if (!this.editable()) {
          return;
        }
        const position = marker.getLatLng();
        this.emitCoordinates(position.lat, position.lng);
      });
      marker.addTo(this.map);
      this.marker = marker;
      return;
    }
    this.marker.setLatLng([pair.lat, pair.lng]);
    if (this.marker.dragging) {
      if (editable) {
        this.marker.dragging.enable();
      } else {
        this.marker.dragging.disable();
      }
    }
  }

  private emitCoordinates(lat: number, lng: number): void {
    this.latitudeChange.emit(formatCoordinate(lat));
    this.longitudeChange.emit(formatCoordinate(lng));
  }

  private schedulePan(): void {
    if (this.panTimer) {
      clearTimeout(this.panTimer);
    }
    this.panTimer = setTimeout(() => {
      this.panTimer = null;
      const pair = validCoordinatePair(this.latitude(), this.longitude());
      if (pair && this.map) {
        this.map.panTo([pair.lat, pair.lng]);
      }
    }, 150);
  }

  onLatitudeChange(value: string): void {
    if (!this.editable()) {
      return;
    }
    this.latitudeChange.emit(value);
    this.schedulePan();
  }

  onLongitudeChange(value: string): void {
    if (!this.editable()) {
      return;
    }
    this.longitudeChange.emit(value);
    this.schedulePan();
  }

  onAddressChange(value: string): void {
    if (!this.editable()) {
      return;
    }
    this.addressChange.emit(value);
  }

  clearLocation(): void {
    if (!this.editable()) {
      return;
    }
    this.results.set([]);
    this.searchStatus.set('');
    this.searchQuery.set('');
    this.latitudeChange.emit('');
    this.longitudeChange.emit('');
    this.addressChange.emit('');
    this.cleared.emit();
    if (this.marker) {
      this.marker.remove();
      this.marker = null;
    }
  }

  onSearchInput(event: Event): void {
    this.searchQuery.set((event.target as HTMLInputElement).value);
  }

  onSearchKeydown(event: Event): void {
    if ((event as KeyboardEvent).key === 'Enter') {
      event.preventDefault();
      void this.runSearch();
    }
  }

  selectResult(item: GeocodeResult): void {
    if (!this.editable()) {
      return;
    }
    this.latitudeChange.emit(formatCoordinate(item.lat));
    this.longitudeChange.emit(formatCoordinate(item.lon));
    this.addressChange.emit(item.display_name);
    this.results.set([]);
    this.searchStatus.set('');
    this.searchQuery.set(item.display_name);
    setTimeout(() => {
      if (this.map) {
        this.map.setView([item.lat, item.lon], SELECTED_ZOOM);
      }
    }, 0);
  }

  async runSearch(): Promise<void> {
    const cfg = this.config();
    if (!this.editable() || !cfg || !cfg.geocoder_enabled) {
      return;
    }
    const query = this.searchQuery().trim();
    if (!query || this.searchBusy()) {
      return;
    }
    const now = Date.now();
    if (this.lastSearchAt && now - this.lastSearchAt < 1000) {
      this.searchStatus.set('rate_limited');
      return;
    }
    const base = (cfg.geocoder_url ?? '').trim();
    if (!base) {
      this.searchStatus.set('error');
      return;
    }
    this.lastSearchAt = now;
    this.searchBusy.set(true);
    this.searchStatus.set('');
    this.results.set([]);
    const url = `${base}${base.includes('?') ? '&' : '?'}format=jsonv2&limit=${MAX_RESULTS}&q=${encodeURIComponent(query)}`;
    try {
      const request = new HttpRequest('GET', url, null, {
        responseType: 'json',
        headers: new HttpHeaders({ Accept: 'application/json' }),
      });
      const event = await firstValueFrom(this.httpBackend.handle(request).pipe(timeout(8000)));
      const response = event as HttpResponse<unknown>;
      const raw = Array.isArray(response.body) ? response.body : [];
      const parsed: GeocodeResult[] = [];
      for (const item of raw.slice(0, MAX_RESULTS)) {
        const record = item as Record<string, unknown>;
        const lat = Number(record['lat']);
        const lon = Number(record['lon']);
        if (!Number.isFinite(lat) || !Number.isFinite(lon)) {
          continue;
        }
        const displayName = typeof record['display_name'] === 'string' && record['display_name'].trim()
          ? record['display_name'].trim()
          : `${formatCoordinate(lat)}, ${formatCoordinate(lon)}`;
        parsed.push({ lat, lon, display_name: displayName });
      }
      this.searchBusy.set(false);
      if (!parsed.length) {
        this.searchStatus.set('empty');
        return;
      }
      this.results.set(parsed);
    } catch {
      this.searchBusy.set(false);
      this.searchStatus.set('error');
    }
  }

  private destroyMap(): void {
    if (this.marker) {
      this.marker.remove();
      this.marker = null;
    }
    if (this.tileLayer) {
      this.tileLayer.remove();
      this.tileLayer = null;
    }
    if (this.map) {
      this.map.remove();
      this.map = null;
    }
    this.initializedContainer = null;
    this.ready.set(false);
  }
}
