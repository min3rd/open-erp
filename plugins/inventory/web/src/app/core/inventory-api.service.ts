import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpErrorResponse, HttpResponse } from '@angular/common/http';
import { Observable, catchError, from, map, switchMap, throwError } from 'rxjs';
import {
  ApiErrorResponse,
  ApiResponse,
  ApiService,
  ListData,
  PagedData,
  ResponseKey,
  buildQuery,
} from '@shared';
import {
  InventoryActiveStatus,
  InventoryAuditEvent,
  InventoryDiscrepancyResolution,
  InventoryLotQcStatus,
  InventoryPeriodStatus,
  InventoryScanMatchType,
  InventorySerialStatus,
  InventoryStocktakeStatus,
  InventoryTrackingMode,
  InventoryVoucherStatus,
  InventoryVoucherType,
  InventoryWarehouseType,
  InventoryBinMode,
} from './inventory.enum';

/** Direct module API base (Sprint 22 modular monolith; DES-UI-S22-001 §4). */
const API = '/api/v1/inventory';

export interface WarehouseDto {
  id: string;
  code: string;
  name: string;
  name_en?: string | null;
  warehouse_type: InventoryWarehouseType | string;
  bin_mode: InventoryBinMode | string;
  branch_id?: string | null;
  branch_code?: string | null;
  branch_name?: string | null;
  allow_negative_stock?: boolean | null;
  require_qc?: boolean | null;
  form_version?: string | null;
  is_active?: boolean;
  status: InventoryActiveStatus;
  bins_count?: number;
  latitude?: number | null;
  longitude?: number | null;
  address?: string | null;
}

export interface ZoneDto {
  id: string;
  code: string;
  name?: string | null;
  sort_order?: number | null;
}

export interface RackDto {
  id: string;
  zone_id?: string | null;
  code: string;
  name?: string | null;
  sort_order?: number | null;
  grid_row?: number | null;
}

export interface BinDto {
  id: string;
  warehouse_id?: string | null;
  code: string;
  name?: string | null;
  zone_id?: string | null;
  rack_id?: string | null;
  zone_code?: string | null;
  rack_code?: string | null;
  zone_name?: string | null;
  rack_name?: string | null;
  is_active?: boolean;
  grid_row?: number | null;
  grid_col?: number | null;
  grid_level?: number | null;
  is_frozen: boolean;
  is_default: boolean;
  freeze_reason?: string | null;
  frozen_at?: string | null;
}

export interface MapConfigDto {
  tile_url_template: string;
  tile_attribution: string;
  tile_attribution_url?: string | null;
  max_zoom: number;
  geocoder_enabled: boolean;
  geocoder_url?: string | null;
}

export interface BulkZoneRequest {
  code: string;
  name?: string | null;
  sort_order?: number | null;
}

export interface BulkRackRequest {
  code: string;
  name?: string | null;
  sort_order?: number | null;
  grid_row?: number | null;
}

export interface BulkBinRequest {
  rack_id?: string | null;
  rack_code?: string | null;
  code: string;
  name?: string | null;
  grid_row?: number | null;
  grid_col?: number | null;
  grid_level?: number | null;
}

export interface BulkLocationRequest {
  idempotency_key: string;
  zone_id?: string | null;
  zone?: BulkZoneRequest | null;
  racks: BulkRackRequest[];
  bins: BulkBinRequest[];
}

export interface BulkLocationResultDto {
  zone: ZoneDto;
  racks: RackDto[];
  racks_created: number;
  bins_created: number;
}

export interface SkuDto {
  id: string;
  sku_code: string;
  name: string;
  name_en?: string | null;
  barcode?: string | null;
  base_uom_id?: string | null;
  base_uom?: string | null;
  tracking_mode: InventoryTrackingMode | string;
  category_id?: string | null;
  category_name?: string | null;
  is_active?: boolean;
  status: InventoryActiveStatus;
  min_qty?: number | null;
  max_qty?: number | null;
  safety_stock?: number | null;
}

export interface SkuUomDto {
  id?: string;
  uom_id?: string | null;
  uom_code: string;
  conversion_factor: number;
  is_base: boolean;
}

export interface LotDto {
  id: string;
  sku_id: string;
  sku_code?: string | null;
  sku_name?: string | null;
  lot_no: string;
  expiry_date?: string | null;
  qc_status: InventoryLotQcStatus | string;
  unit_cost?: number | null;
}

export interface SerialDto {
  id: string;
  sku_id: string;
  sku_code?: string | null;
  sku_name?: string | null;
  serial_no: string;
  status: InventorySerialStatus | string;
  warehouse_id?: string | null;
  current_warehouse_code?: string | null;
  current_warehouse_name?: string | null;
}

export interface StockBalanceDto {
  id?: string;
  warehouse_id: string;
  warehouse_code?: string | null;
  warehouse_name?: string | null;
  sku_id: string;
  sku_code?: string | null;
  sku_name?: string | null;
  lot_id?: string | null;
  lot_no?: string | null;
  bin_id?: string | null;
  bin_code?: string | null;
  bin_name?: string | null;
  serial_no?: string | null;
  on_hand_qty: number;
  reserved_qty: number;
  available_qty: number;
  in_transit_qty: number;
  incoming_qty: number;
  unit_cost?: number | null;
  stock_value?: number | null;
}

export interface VoucherLineDto {
  id: string;
  voucher_id?: string | null;
  line_no?: number | null;
  sku_id: string;
  sku_code?: string | null;
  sku_name?: string | null;
  uom_id?: string | null;
  uom_code?: string | null;
  qty?: number | null;
  base_qty?: number | null;
  expected_qty?: number | null;
  actual_qty?: number | null;
  received_qty?: number | null;
  lot_id?: string | null;
  lot_no?: string | null;
  expiry_date?: string | null;
  bin_id?: string | null;
  bin_code?: string | null;
  bin_name?: string | null;
  serial_ids?: string[] | null;
  status?: string | null;
  qc_status?: string | null;
  tracking_mode?: InventoryTrackingMode | string | null;
  backorder_voucher_id?: string | null;
}

export interface VoucherDto {
  id: string;
  voucher_no: string;
  voucher_type: InventoryVoucherType | string;
  status: InventoryVoucherStatus | string;
  warehouse_id?: string | null;
  warehouse_code?: string | null;
  warehouse_name?: string | null;
  reference_code?: string | null;
  from_warehouse_id?: string | null;
  to_warehouse_id?: string | null;
  from_warehouse_code?: string | null;
  to_warehouse_code?: string | null;
  from_warehouse_name?: string | null;
  to_warehouse_name?: string | null;
  in_transit_qty?: number | null;
  direction?: string | null;
  posting_at?: string | null;
  form_version?: string | null;
  parent_voucher_id?: string | null;
  reversal_of_id?: string | null;
  reversal_voucher_id?: string | null;
  lines?: VoucherLineDto[];
}

export interface TransferDiscrepancyDto {
  id: string;
  voucher_id?: string | null;
  line_id: string;
  line_no?: number | null;
  sku_id?: string | null;
  sku_code?: string | null;
  sku_name?: string | null;
  lot_id?: string | null;
  lot_no?: string | null;
  dispatched_qty: number;
  received_qty: number;
  damaged_qty: number;
  discrepancy_qty: number;
  reason_code?: string | null;
  resolution_status: InventoryDiscrepancyResolution | string;
  resolved_at?: string | null;
  resolved_by_name?: string | null;
}

export interface ReservationDto {
  id: string;
  reservation_no: string;
  status: string;
  sku_id?: string | null;
  sku_code?: string | null;
  qty_requested: number;
  qty_released: number;
  qty_consumed: number;
  warehouse_id?: string | null;
  hold_expires_at?: string | null;
}

export interface PickingSuggestionDto {
  sku_id: string;
  lot_id?: string | null;
  bin_id?: string | null;
  expiry_date?: string | null;
  suggested_qty: number;
  sku_code?: string | null;
  sku_name?: string | null;
  lot_no?: string | null;
  bin_code?: string | null;
  bin_name?: string | null;
}

export interface TransferDto extends VoucherDto {
  from_warehouse_id?: string | null;
  to_warehouse_id?: string | null;
  from_warehouse_code?: string | null;
  to_warehouse_code?: string | null;
  direction?: string | null;
  in_transit_qty?: number | null;
}

export interface StocktakeDto {
  id: string;
  session_no: string;
  status: InventoryStocktakeStatus | string;
  warehouse_id?: string | null;
  warehouse_name?: string | null;
  warehouse_code?: string | null;
  scope_type?: string | null;
  blind_count: boolean;
  snapshot_at?: string | null;
  system_qty?: number | null;
  variance?: number | null;
}

export interface StocktakeLineDto {
  id: string;
  sku_id: string;
  sku_code?: string | null;
  sku_name?: string | null;
  uom_code?: string | null;
  lot_id?: string | null;
  lot_no?: string | null;
  bin_id?: string | null;
  bin_code?: string | null;
  bin_name?: string | null;
  counted_qty?: number | null;
  system_qty?: number | null;
  variance_qty?: number | null;
  status?: string | null;
}

export interface StockCardLineDto {
  id: string | number;
  posting_at?: string | null;
  movement_type: string;
  voucher_no?: string | null;
  qty_delta: number;
  balance_before: number;
  balance_after: number;
  unit_cost?: number | null;
  sku_code?: string | null;
  sku_name?: string | null;
  warehouse_code?: string | null;
  warehouse_name?: string | null;
  bin_code?: string | null;
  bin_name?: string | null;
  lot_no?: string | null;
}

export interface ReportLineDto {
  id?: string;
  sku_id?: string;
  sku_code?: string | null;
  sku_name?: string | null;
  lot_id?: string | null;
  lot_no?: string | null;
  on_hand_qty?: number;
  bucket?: string | null;
  opening_qty?: number;
  received_qty?: number;
  issued_qty?: number;
  closing_qty?: number;
}

export interface PeriodDto {
  id: string;
  period_month: string;
  closed_until: string;
  closed_by?: string | null;
  closed_at?: string | null;
  closed_by_name?: string | null;
  status: InventoryPeriodStatus | string;
  unlocked_at?: string | null;
  unlock_reason?: string | null;
  unlock_approver_id?: string | null;
  unlock_approver_name?: string | null;
}

export interface AuditEventDto {
  id?: number;
  event_id: string;
  entity_type?: string | null;
  entity_id?: string | null;
  action: InventoryAuditEvent | string;
  actor?: string | null;
  actor_id?: string | null;
  created_at?: string | null;
  reason?: string | null;
  field?: string | null;
  before_value?: string | null;
  after_value?: string | null;
  before_data?: unknown;
  after_data?: unknown;
  lineage?: string | null;
}

export interface ConfigDto {
  costing_method: string;
  allow_negative_default: boolean;
  require_qc_default: boolean;
  near_expiry_days: number;
  stale_transit_days: number;
}

export interface WarehouseRefDto {
  id: string;
  code: string;
  name: string;
}

export interface WorkspaceOverviewDto {
  generated_at?: string | null;
  warehouse?: WarehouseRefDto | null;
  permissions: string[];
  receipts?: { ready_to_receive: number; in_qc: number; draft: number; backorder_draft: number };
  issues?: { draft: number; ready_to_dispatch: number };
  transfers?: { ready_to_dispatch: number; in_transit_incoming: number; open_discrepancies: number };
  stocktakes?: { draft: number; counting: number; reviewing: number };
  master_data?: {
    warehouses: number;
    warehouses_without_bins: number;
    bins: number;
    frozen_bins: number;
    skus: number;
    inactive_skus: number;
    lots: number;
    blocked_lots: number;
  };
  policy?: {
    costing_method: string;
    allow_negative_default: boolean;
    require_qc_default: boolean;
    near_expiry_days: number;
    stale_transit_days: number;
    configured: boolean;
  };
  controls?: { active_periods: number; nearest_closed_until?: string | null };
  recent_audit?: AuditEventDto[];
}

export interface BranchOptionDto {
  id: string;
  code: string;
  name: string;
}

export interface BranchOptionsDto {
  available: boolean;
  items: BranchOptionDto[];
}

export interface ScanMatchDto {
  match_type: InventoryScanMatchType | string;
  sku_id?: string | null;
  sku_code?: string | null;
  sku_name?: string | null;
  lot_id?: string | null;
  lot_no?: string | null;
  serial_id?: string | null;
  serial_no?: string | null;
  bin_id?: string | null;
  bin_code?: string | null;
  warehouse_id?: string | null;
  warehouse_code?: string | null;
  warehouse_name?: string | null;
  bin_name?: string | null;
}

export interface ScanResultDto {
  query: string;
  items: ScanMatchDto[];
}

/* ------------------------- Typed request bodies ------------------------- */

export interface CreateWarehouseRequest {
  code: string;
  name: string;
  name_en?: string | null;
  branch_id?: string | null;
  warehouse_type: string;
  bin_mode: string;
  allow_negative_stock?: boolean;
  require_qc?: boolean;
  latitude?: number | null;
  longitude?: number | null;
  address?: string | null;
}
export interface UpdateWarehouseRequest {
  name: string;
  name_en?: string | null;
  branch_id?: string | null;
  require_qc?: boolean;
  allow_negative_stock?: boolean;
  latitude?: number | null;
  longitude?: number | null;
  address?: string | null;
  clear_location?: boolean | null;
}
export interface StatusRequest { status: string; }
export interface FreezeRequest { frozen: boolean; reason: string; }
export interface CreateZoneRequest { code: string; name: string; sort_order?: number; }
export interface CreateRackRequest { code: string; name: string; sort_order?: number; grid_row?: number | null; }
export interface CreateBinRequest {
  zone_id?: string | null; rack_id?: string | null; code: string; name?: string | null;
  grid_row?: number | null; grid_col?: number | null; grid_level?: number | null;
}
export interface SkuUomRequest { uom_code: string; conversion_factor: number; is_base?: boolean; barcode?: string | null; }
export interface CreateSkuRequest {
  sku_code: string; name: string; name_en?: string | null; barcode?: string | null;
  tracking_mode: string; min_qty?: number; max_qty?: number | null; safety_stock?: number;
  uoms: SkuUomRequest[];
}
export interface UpdateSkuRequest {
  name: string; name_en?: string | null; barcode?: string | null;
  min_qty?: number; max_qty?: number | null; safety_stock?: number;
}
export interface LotQcHoldRequest { hold: boolean; reason: string; }
export interface ReceiptLineRequest {
  sku_id: string; uom_id?: string | null; expected_qty: number;
  lot_no?: string | null; expiry_date?: string | null; serial_ids?: string[] | null;
}
export interface CreateReceiptRequest {
  voucher_type: string; warehouse_id: string; lines: ReceiptLineRequest[];
  reference_code?: string | null;
}
export interface ReceiveLineRequest {
  line_id: string; actual_qty: number; lot_no?: string | null; expiry_date?: string | null;
  serial_ids?: string[] | null; bin_id?: string | null;
}
export interface ReceiveRequest {
  lines: ReceiveLineRequest[]; partial_action?: string | null;
}
export interface QcRequest { line_id: string; pass_qty: number; fail_qty: number; }
export interface IssueLineRequest {
  sku_id: string; uom_id?: string | null; qty: number;
  lot_id?: string | null; serial_ids?: string[] | null; bin_id?: string | null;
}
export interface CreateIssueRequest {
  voucher_type: string; from_warehouse_id: string; lines: IssueLineRequest[];
  reference_code?: string | null;
}
export interface PickLineRequest {
  line_id: string; picked_qty: number; lot_id?: string | null; serial_ids?: string[] | null; bin_id?: string | null;
}
export interface PickRequest { lines: PickLineRequest[]; }
export interface TransferLineRequest {
  sku_id: string; uom_id?: string | null; qty: number;
  lot_id?: string | null; serial_ids?: string[] | null; bin_id?: string | null;
}
export interface CreateTransferRequest {
  from_warehouse_id: string; to_warehouse_id: string; mode: string; lines: TransferLineRequest[];
}
export interface DispatchLineRequest {
  line_id: string; lot_id?: string | null; serial_ids?: string[] | null; bin_id?: string | null;
}
export interface DispatchRequest { lines: DispatchLineRequest[]; }
export interface ReceiveTransferLineRequest {
  line_id: string; received_qty: number; damaged_qty: number;
  reason_code?: string | null; bin_id?: string | null;
}
export interface ReceiveTransferRequest { lines: ReceiveTransferLineRequest[]; }
export interface ResolveDiscrepancyRequest { line_id: string; resolution: string; reason: string; }
export interface CreateStocktakeRequest {
  warehouse_id: string; scope_type: string; blind_count: boolean; bin_ids?: string[] | null;
}
export interface CountLineRequest { line_id: string; counted_qty: number; }
export interface CountRequest { lines: CountLineRequest[]; }
export interface ReverseRequest { reason: string; posting_at?: string | null; }
export interface PeriodLockRequest { period_month: string; closed_until: string; }
export interface UnlockRequest { reason: string; checker_user_id: string; }
export interface ConfigUpdateRequest {
  costing_method?: string;
  allow_negative_default?: boolean;
  require_qc_default?: boolean;
  near_expiry_days?: number;
  stale_transit_days?: number;
}

export interface ApiQuery {
  q?: string;
  page?: number;
  size?: number;
  sort?: string;
  direction?: string;
  [key: string]: string | number | boolean | null | undefined;
}

export interface XntExportResult {
  blob: Blob;
  filename: string;
}

/** Typed gateway to the inventory plugin's own backend. No cross-plugin REST. */
@Injectable({ providedIn: 'root' })
export class InventoryApiService {
  private api = inject(ApiService);
  private http = inject(HttpClient);

  /* ------------------------------ Workspace ------------------------------ */

  getWorkspaceOverview(warehouseId?: string | null): Observable<ApiResponse<WorkspaceOverviewDto>> {
    return this.api.get<WorkspaceOverviewDto>(
      `${API}/workspace/overview${buildQuery(this.normalize({ warehouse_id: warehouseId ?? undefined }))}`,
    );
  }

  getWorkspaceBranches(): Observable<ApiResponse<BranchOptionsDto>> {
    return this.api.get<BranchOptionsDto>(`${API}/workspace/branches`);
  }

  scan(q: string, warehouseId?: string | null): Observable<ApiResponse<ScanResultDto>> {
    return this.api.get<ScanResultDto>(
      `${API}/scan${buildQuery(this.normalize({ q, warehouse_id: warehouseId ?? undefined }))}`,
    );
  }

  getMapConfig(): Observable<ApiResponse<MapConfigDto>> {
    return this.api.get<MapConfigDto>(`${API}/workspace/map-config`);
  }

  /* ------------------------------ Warehouses ----------------------------- */

  listWarehouses(query: ApiQuery = {}): Observable<ApiResponse<PagedData<WarehouseDto>>> {
    return this.api.get<PagedData<WarehouseDto>>(`${API}/warehouses${buildQuery(this.normalize(query))}`);
  }

  getWarehouse(id: string): Observable<ApiResponse<WarehouseDto>> {
    return this.api.get<WarehouseDto>(`${API}/warehouses/${encodeURIComponent(id)}`);
  }

  createWarehouse(body: CreateWarehouseRequest): Observable<ApiResponse<WarehouseDto>> {
    return this.api.post<WarehouseDto>(`${API}/warehouses`, body);
  }

  updateWarehouse(id: string, body: UpdateWarehouseRequest): Observable<ApiResponse<WarehouseDto>> {
    return this.api.put<WarehouseDto>(`${API}/warehouses/${encodeURIComponent(id)}`, body);
  }

  patchWarehouseStatus(id: string, body: StatusRequest): Observable<ApiResponse<WarehouseDto>> {
    return this.api.patch<WarehouseDto>(`${API}/warehouses/${encodeURIComponent(id)}/status`, body);
  }

  listZones(warehouseId: string): Observable<ApiResponse<ListData<ZoneDto>>> {
    return this.api.get<ListData<ZoneDto>>(`${API}/warehouses/${encodeURIComponent(warehouseId)}/zones`);
  }

  createZone(warehouseId: string, query: CreateZoneRequest): Observable<ApiResponse<ZoneDto>> {
    return this.api.post<ZoneDto>(`${API}/warehouses/${encodeURIComponent(warehouseId)}/zones`, {
      code: query.code,
      name: query.name,
      sort_order: query.sort_order ?? 0,
    });
  }

  bulkCreateLocations(
    warehouseId: string,
    body: BulkLocationRequest,
  ): Observable<ApiResponse<BulkLocationResultDto>> {
    return this.api.post<BulkLocationResultDto>(
      `${API}/warehouses/${encodeURIComponent(warehouseId)}/locations/bulk`,
      body,
    );
  }

  listRacks(warehouseId: string, zoneId?: string | null): Observable<ApiResponse<ListData<RackDto>>> {
    return this.api.get<ListData<RackDto>>(
      `${API}/warehouses/${encodeURIComponent(warehouseId)}/racks${buildQuery(this.normalize({ zone_id: zoneId ?? undefined }))}`,
    );
  }

  createRack(zoneId: string, body: CreateRackRequest): Observable<ApiResponse<RackDto>> {
    return this.api.post<RackDto>(`${API}/zones/${encodeURIComponent(zoneId)}/racks`, body);
  }

  listBins(warehouseId: string, query: ApiQuery = {}): Observable<ApiResponse<PagedData<BinDto>>> {
    return this.api.get<PagedData<BinDto>>(
      `${API}/warehouses/${encodeURIComponent(warehouseId)}/bins${buildQuery(this.normalize(query))}`,
    );
  }

  createBin(warehouseId: string, body: CreateBinRequest): Observable<ApiResponse<BinDto>> {
    return this.api.post<BinDto>(`${API}/warehouses/${encodeURIComponent(warehouseId)}/bins`, body);
  }

  freezeBin(id: string, body: FreezeRequest): Observable<ApiResponse<BinDto>> {
    return this.api.patch<BinDto>(`${API}/bins/${encodeURIComponent(id)}/freeze`, body);
  }

  patchBinDefault(id: string): Observable<ApiResponse<BinDto>> {
    return this.api.patch<BinDto>(`${API}/bins/${encodeURIComponent(id)}/default`, {});
  }

  /* -------------------------------- SKUs -------------------------------- */

  listSkus(query: ApiQuery = {}): Observable<ApiResponse<PagedData<SkuDto>>> {
    return this.api.get<PagedData<SkuDto>>(`${API}/skus${buildQuery(this.normalize(query))}`);
  }

  getSku(id: string): Observable<ApiResponse<SkuDto>> {
    return this.api.get<SkuDto>(`${API}/skus/${encodeURIComponent(id)}`);
  }

  createSku(body: CreateSkuRequest): Observable<ApiResponse<SkuDto>> {
    return this.api.post<SkuDto>(`${API}/skus`, body);
  }

  updateSku(id: string, body: UpdateSkuRequest): Observable<ApiResponse<SkuDto>> {
    return this.api.put<SkuDto>(`${API}/skus/${encodeURIComponent(id)}`, body);
  }

  patchSkuStatus(id: string, body: StatusRequest): Observable<ApiResponse<SkuDto>> {
    return this.api.patch<SkuDto>(`${API}/skus/${encodeURIComponent(id)}/status`, body);
  }

  listSkuUoms(id: string): Observable<ApiResponse<ListData<SkuUomDto>>> {
    return this.api.get<ListData<SkuUomDto>>(`${API}/skus/${encodeURIComponent(id)}/uoms`);
  }

  createSkuUom(id: string, body: SkuUomRequest): Observable<ApiResponse<SkuUomDto>> {
    return this.api.post<SkuUomDto>(`${API}/skus/${encodeURIComponent(id)}/uoms`, body);
  }

  /* -------------------------- Lots & serials ----------------------------- */

  listLots(query: ApiQuery = {}): Observable<ApiResponse<PagedData<LotDto>>> {
    return this.api.get<PagedData<LotDto>>(`${API}/lots${buildQuery(this.normalize(query))}`);
  }

  qcHoldLot(id: string, body: LotQcHoldRequest): Observable<ApiResponse<LotDto>> {
    return this.api.post<LotDto>(`${API}/lots/${encodeURIComponent(id)}/qc-hold`, body);
  }

  listSerials(query: ApiQuery = {}): Observable<ApiResponse<PagedData<SerialDto>>> {
    return this.api.get<PagedData<SerialDto>>(`${API}/serials${buildQuery(this.normalize(query))}`);
  }

  /* ------------------------------- Receipts ------------------------------ */

  listReceipts(query: ApiQuery = {}): Observable<ApiResponse<PagedData<VoucherDto>>> {
    return this.api.get<PagedData<VoucherDto>>(`${API}/receipts${buildQuery(this.normalize(query))}`);
  }

  getReceipt(id: string): Observable<ApiResponse<VoucherDto>> {
    return this.api.get<VoucherDto>(`${API}/receipts/${encodeURIComponent(id)}`);
  }

  receiptLines(id: string): Observable<ApiResponse<ListData<VoucherLineDto>>> {
    return this.api.get<ListData<VoucherLineDto>>(`${API}/receipts/${encodeURIComponent(id)}/lines`);
  }

  createReceipt(body: CreateReceiptRequest): Observable<ApiResponse<VoucherDto>> {
    return this.api.post<VoucherDto>(`${API}/receipts`, body);
  }

  submitReceipt(id: string): Observable<ApiResponse<VoucherDto>> {
    return this.api.post<VoucherDto>(`${API}/receipts/${encodeURIComponent(id)}/submit`, {});
  }

  receive(id: string, body: ReceiveRequest): Observable<ApiResponse<VoucherDto>> {
    return this.api.post<VoucherDto>(`${API}/receipts/${encodeURIComponent(id)}/receive`, body);
  }

  recordQc(id: string, body: QcRequest): Observable<ApiResponse<VoucherDto>> {
    return this.api.post<VoucherDto>(`${API}/receipts/${encodeURIComponent(id)}/qc`, body);
  }

  /* -------------------------------- Issues ------------------------------- */

  listIssues(query: ApiQuery = {}): Observable<ApiResponse<PagedData<VoucherDto>>> {
    return this.api.get<PagedData<VoucherDto>>(`${API}/issues${buildQuery(this.normalize(query))}`);
  }

  getIssue(id: string): Observable<ApiResponse<VoucherDto>> {
    return this.api.get<VoucherDto>(`${API}/issues/${encodeURIComponent(id)}`);
  }

  issueLines(id: string): Observable<ApiResponse<ListData<VoucherLineDto>>> {
    return this.api.get<ListData<VoucherLineDto>>(`${API}/issues/${encodeURIComponent(id)}/lines`);
  }

  createIssue(body: CreateIssueRequest): Observable<ApiResponse<VoucherDto>> {
    return this.api.post<VoucherDto>(`${API}/issues`, body);
  }

  pickingSuggestions(id: string, strategy: string): Observable<ApiResponse<ListData<PickingSuggestionDto>>> {
    return this.api.get<ListData<PickingSuggestionDto>>(
      `${API}/issues/${encodeURIComponent(id)}/picking-suggestions${buildQuery({ strategy })}`,
    );
  }

  pick(id: string, body: PickRequest): Observable<ApiResponse<VoucherDto>> {
    return this.api.post<VoucherDto>(`${API}/issues/${encodeURIComponent(id)}/pick`, body);
  }

  postIssue(id: string): Observable<ApiResponse<VoucherDto>> {
    return this.api.post<VoucherDto>(`${API}/issues/${encodeURIComponent(id)}/post`, {});
  }

  /* ------------------------------ Transfers ------------------------------ */

  listTransfers(query: ApiQuery = {}): Observable<ApiResponse<PagedData<TransferDto>>> {
    return this.api.get<PagedData<TransferDto>>(`${API}/transfers${buildQuery(this.normalize(query))}`);
  }

  getTransfer(id: string): Observable<ApiResponse<TransferDto>> {
    return this.api.get<TransferDto>(`${API}/transfers/${encodeURIComponent(id)}`);
  }

  getTransferLines(id: string): Observable<ApiResponse<ListData<VoucherLineDto>>> {
    return this.api.get<ListData<VoucherLineDto>>(`${API}/transfers/${encodeURIComponent(id)}/lines`);
  }

  getTransferDiscrepancies(id: string): Observable<ApiResponse<ListData<TransferDiscrepancyDto>>> {
    return this.api.get<ListData<TransferDiscrepancyDto>>(
      `${API}/transfers/${encodeURIComponent(id)}/discrepancies`,
    );
  }

  createTransfer(body: CreateTransferRequest): Observable<ApiResponse<TransferDto>> {
    return this.api.post<TransferDto>(`${API}/transfers`, body);
  }

  dispatchTransfer(id: string, body: DispatchRequest): Observable<ApiResponse<TransferDto>> {
    return this.api.post<TransferDto>(`${API}/transfers/${encodeURIComponent(id)}/dispatch`, body);
  }

  receiveTransfer(id: string, body: ReceiveTransferRequest): Observable<ApiResponse<TransferDto>> {
    return this.api.post<TransferDto>(`${API}/transfers/${encodeURIComponent(id)}/receive`, body);
  }

  resolveDiscrepancy(id: string, body: ResolveDiscrepancyRequest): Observable<ApiResponse<TransferDto>> {
    return this.api.post<TransferDto>(`${API}/transfers/${encodeURIComponent(id)}/resolve-discrepancy`, body);
  }

  reverseVoucher(id: string, body: ReverseRequest): Observable<ApiResponse<VoucherDto>> {
    return this.api.post<VoucherDto>(`${API}/vouchers/${encodeURIComponent(id)}/reverse`, body);
  }

  /* ------------------------------ Stocktakes ----------------------------- */

  listStocktakes(query: ApiQuery = {}): Observable<ApiResponse<PagedData<StocktakeDto>>> {
    return this.api.get<PagedData<StocktakeDto>>(`${API}/stocktakes${buildQuery(this.normalize(query))}`);
  }

  createStocktake(body: CreateStocktakeRequest): Observable<ApiResponse<StocktakeDto>> {
    return this.api.post<StocktakeDto>(`${API}/stocktakes`, body);
  }

  stocktakeLines(id: string, query: ApiQuery = {}): Observable<ApiResponse<PagedData<StocktakeLineDto>>> {
    return this.api.get<PagedData<StocktakeLineDto>>(
      `${API}/stocktakes/${encodeURIComponent(id)}/lines${buildQuery(this.normalize(query))}`,
    );
  }

  startStocktake(id: string): Observable<ApiResponse<StocktakeDto>> {
    return this.api.post<StocktakeDto>(`${API}/stocktakes/${encodeURIComponent(id)}/start`, {});
  }

  saveCounts(id: string, body: CountRequest): Observable<ApiResponse<StocktakeDto>> {
    return this.api.post<StocktakeDto>(`${API}/stocktakes/${encodeURIComponent(id)}/counts`, body);
  }

  reviewStocktake(id: string): Observable<ApiResponse<StocktakeDto>> {
    return this.api.post<StocktakeDto>(`${API}/stocktakes/${encodeURIComponent(id)}/review`, {});
  }

  approveStocktake(id: string, thresholdCheck: boolean): Observable<ApiResponse<StocktakeDto>> {
    return this.api.post<StocktakeDto>(
      `${API}/stocktakes/${encodeURIComponent(id)}/approve${buildQuery({ threshold_check: thresholdCheck })}`,
      {},
    );
  }

  stocktakeVouchers(id: string): Observable<ApiResponse<ListData<VoucherDto>>> {
    return this.api.get<ListData<VoucherDto>>(`${API}/stocktakes/${encodeURIComponent(id)}/vouchers`);
  }

  /* --------------------------- Stock & reports --------------------------- */

  listStockBalances(query: ApiQuery = {}): Observable<ApiResponse<PagedData<StockBalanceDto>>> {
    return this.api.get<PagedData<StockBalanceDto>>(`${API}/stock-balances${buildQuery(this.normalize(query))}`);
  }

  stockCard(query: ApiQuery = {}): Observable<ApiResponse<PagedData<StockCardLineDto>>> {
    return this.api.get<PagedData<StockCardLineDto>>(`${API}/stock-card${buildQuery(this.normalize(query))}`);
  }

  xntReport(query: ApiQuery = {}): Observable<ApiResponse<PagedData<ReportLineDto>>> {
    return this.api.get<PagedData<ReportLineDto>>(`${API}/reports/xnt${buildQuery(this.normalize(query))}`);
  }

  agingReport(query: ApiQuery = {}): Observable<ApiResponse<PagedData<ReportLineDto>>> {
    return this.api.get<PagedData<ReportLineDto>>(`${API}/reports/aging${buildQuery(this.normalize(query))}`);
  }

  /**
   * CSV export (DES-API §5.7): `text/csv` (no JSON envelope on 200). Errors are
   * JSON envelopes even with `responseType: 'blob'`, so parse the blob text.
   */
  exportXntCsv(query: ApiQuery): Observable<XntExportResult> {
    const url = `${API}/reports/xnt/export${buildQuery(this.normalize(query))}`;
    return this.http
      .get(url, { observe: 'response', responseType: 'blob', headers: { Accept: 'text/csv' } })
      .pipe(
        map((response: HttpResponse<Blob>) => ({
          blob: response.body ?? new Blob(),
          filename: this.filenameFrom(response.headers.get('Content-Disposition')),
        })),
        catchError((error: unknown) => this.handleBlobError(error)),
      );
  }

  private filenameFrom(disposition: string | null): string {
    if (!disposition) {
      return 'inventory-xnt.csv';
    }
    const quoted = /filename\*?=(?:UTF-8''|")?([^";]+)/i.exec(disposition);
    const name = quoted?.[1]?.trim();
    return name ? decodeURIComponent(name) : 'inventory-xnt.csv';
  }

  private handleBlobError(error: unknown): Observable<never> {
    if (error instanceof HttpErrorResponse && error.error instanceof Blob) {
      return from(error.error.text()).pipe(
        switchMap((text: string) => {
          try {
            const parsed = JSON.parse(text) as ApiErrorResponse;
            return throwError(() => parsed);
          } catch {
            return throwError(() => ({ code: 'INTERNAL_SERVER_ERROR', message: 'Export failed' } as ApiErrorResponse));
          }
        }),
      );
    }
    if (error instanceof HttpErrorResponse) {
      const body = error.error;
      if (body && typeof body === 'object' && (body as ApiErrorResponse).code) {
        return throwError(() => body as ApiErrorResponse);
      }
      const codeByStatus: Record<number, string> = {
        0: 'NETWORK_ERROR', 400: 'INV_VALIDATION_REQUIRED', 401: 'INV_UNAUTHENTICATED',
        403: 'INV_FORBIDDEN', 404: 'NOT_FOUND', 413: 'INV_EXPORT_TOO_LARGE',
        500: 'INTERNAL_SERVER_ERROR',
      };
      const status = error.status ?? 0;
      return throwError(() => ({
        code: codeByStatus[status] ?? 'INTERNAL_SERVER_ERROR',
        message: 'Export failed',
      } as ApiErrorResponse));
    }
    return throwError(() => ({ code: 'NETWORK_ERROR', message: 'Network error' } as ApiErrorResponse));
  }

  /* ----------------------------- Governance ------------------------------ */

  listPeriods(query: ApiQuery = {}): Observable<ApiResponse<PagedData<PeriodDto>>> {
    return this.api.get<PagedData<PeriodDto>>(`${API}/period-locks${buildQuery(this.normalize(query))}`);
  }

  closePeriod(body: PeriodLockRequest): Observable<ApiResponse<PeriodDto>> {
    return this.api.post<PeriodDto>(`${API}/period-locks`, body);
  }

  unlockPeriod(id: string, body: UnlockRequest): Observable<ApiResponse<PeriodDto>> {
    return this.api.post<PeriodDto>(`${API}/period-locks/${encodeURIComponent(id)}/unlock`, body);
  }

  getConfig(): Observable<ApiResponse<ConfigDto>> {
    return this.api.get<ConfigDto>(`${API}/config`);
  }

  updateConfig(body: ConfigUpdateRequest): Observable<ApiResponse<ConfigDto>> {
    return this.api.put<ConfigDto>(`${API}/config`, body);
  }

  audit(query: ApiQuery = {}): Observable<ApiResponse<PagedData<AuditEventDto>>> {
    return this.api.get<PagedData<AuditEventDto>>(`${API}/audit${buildQuery(this.normalize(query))}`);
  }

  listAudit(query: ApiQuery = {}): Observable<ApiResponse<PagedData<AuditEventDto>>> {
    return this.audit(query);
  }

  getAudit(entityType: string, entityId: string): Observable<ApiResponse<ListData<AuditEventDto>>> {
    return this.api.get<ListData<AuditEventDto>>(
      `${API}/audit/${encodeURIComponent(entityType)}/${encodeURIComponent(entityId)}`,
    );
  }

  /** Normalizes numeric page/size and drops empty values without losing typed keys. */
  private normalize(query: ApiQuery): ApiQuery {
    const out: ApiQuery = { ...query };
    if (out.page !== undefined && out.page !== null) out.page = Number(out.page);
    if (out.size !== undefined && out.size !== null) out.size = Number(out.size);
    for (const key of Object.keys(out)) {
      const value = out[key];
      if (value === '' || value === undefined || value === null) delete out[key];
    }
    return out;
  }
}

/** Re-exported enum helpers so screens use domain tokens, not free strings. */
export const InventoryDomain = {
  QC_STATUS: InventoryLotQcStatus,
  TRACKING: InventoryTrackingMode,
  VOUCHER_TYPE: InventoryVoucherType,
  VOUCHER_STATUS: InventoryVoucherStatus,
  RESPONSE_KEY: ResponseKey,
};
