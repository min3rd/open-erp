import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import {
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
  InventoryLotQcStatus,
  InventoryPeriodStatus,
  InventoryTrackingMode,
  InventoryVoucherStatus,
  InventoryVoucherType,
} from './inventory.enum';

/** Direct module API base (Sprint 22 modular monolith; DES-UI-S22-001 §4). */
const API = '/api/v1/inventory';

export interface WarehouseDto {
  id: string;
  code: string;
  name: string;
  warehouse_type: string;
  bin_mode: string;
  branch_id?: string | null;
  branch_name?: string | null;
  is_active?: boolean;
  status: InventoryActiveStatus;
  bins_count?: number;
}

export interface BinDto {
  id: string;
  warehouse_id?: string | null;
  code: string;
  name?: string | null;
  zone_id?: string | null;
  rack_id?: string | null;
  is_frozen: boolean;
  is_default: boolean;
}

export interface SkuDto {
  id: string;
  sku_code: string;
  name: string;
  base_uom_id?: string | null;
  base_uom?: string | null;
  tracking_mode: InventoryTrackingMode;
  category_id?: string | null;
  category_name?: string | null;
  is_active?: boolean;
  status: InventoryActiveStatus;
  min_qty?: number | null;
  safety_stock?: number | null;
}

export interface StockBalanceDto {
  id?: string;
  warehouse_id: string;
  warehouse_code?: string | null;
  sku_id: string;
  sku_code?: string | null;
  sku_name?: string | null;
  lot_id?: string | null;
  lot_no?: string | null;
  bin_id?: string | null;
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
  uom_id?: string | null;
  qty?: number | null;
  base_qty?: number | null;
  expected_qty?: number | null;
  actual_qty?: number | null;
  received_qty?: number | null;
  lot_id?: string | null;
  lot_no?: string | null;
  expiry_date?: string | null;
  bin_id?: string | null;
  serial_ids?: string[] | null;
  status?: string | null;
}

export interface VoucherDto {
  id: string;
  voucher_no: string;
  voucher_type: InventoryVoucherType;
  status: InventoryVoucherStatus;
  warehouse_id?: string | null;
  warehouse_code?: string | null;
  reference_code?: string | null;
  from_warehouse_id?: string | null;
  to_warehouse_id?: string | null;
  from_warehouse_code?: string | null;
  to_warehouse_code?: string | null;
  /** DES-UI 0.6 §14.2 additive: human-readable warehouse names. */
  from_warehouse_name?: string | null;
  to_warehouse_name?: string | null;
  in_transit_qty?: number | null;
  direction?: string | null;
  posting_at?: string | null;
  form_version?: string | null;
  lines?: VoucherLineDto[];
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
  /** DES-UI 0.6 §14.3.1 #3 additive display fields (never a UUID-only label). */
  sku_code?: string | null;
  sku_name?: string | null;
  lot_no?: string | null;
  bin_code?: string | null;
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
  status: string;
  warehouse_id?: string | null;
  warehouse_name?: string | null;
  /** DES-UI 0.6 §14.2 additive: session warehouse code. */
  warehouse_code?: string | null;
  blind_count: boolean;
  snapshot_at?: string | null;
  system_qty?: number | null;
  variance?: number | null;
}

export interface StocktakeLineDto {
  id: string;
  sku_id: string;
  sku_code?: string | null;
  counted_qty?: number | null;
  system_qty?: number | null;
  variance?: number | null;
}

export interface StockCardLineDto {
  id: string;
  posting_at?: string | null;
  movement_type: string;
  voucher_no?: string | null;
  qty_delta: number;
  balance_before: number;
  balance_after: number;
}

export interface ReportLineDto {
  id?: string;
  sku_id?: string;
  sku_code?: string | null;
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
  status: InventoryPeriodStatus;
  unlocked_at?: string | null;
  unlock_approver_id?: string | null;
  /** DES-UI 0.6 §14.3.1 #6 additive: display name (null until a user-directory source exists). */
  unlock_approver_name?: string | null;
}

export interface AuditEventDto {
  id?: number;
  event_id: string;
  entity_type?: string | null;
  entity_id?: string | null;
  action: InventoryAuditEvent;
  actor?: string | null;
  actor_id?: string | null;
  created_at?: string | null;
  reason?: string | null;
  field?: string | null;
  before_value?: string | null;
  after_value?: string | null;
  lineage?: string | null;
}

export interface ApiQuery {
  q?: string;
  page?: number;
  size?: number;
  sort?: string;
  direction?: string;
  [key: string]: string | number | boolean | null | undefined;
}

/** Typed gateway to the inventory plugin's own backend. No cross-plugin REST. */
@Injectable({ providedIn: 'root' })
export class InventoryApiService {
  private api = inject(ApiService);

  listWarehouses(query: ApiQuery = {}): Observable<ApiResponse<PagedData<WarehouseDto>>> {
    return this.api.get<PagedData<WarehouseDto>>(`${API}/warehouses${buildQuery(this.normalize(query))}`);
  }

  createWarehouse(body: unknown): Observable<ApiResponse<WarehouseDto>> {
    return this.api.post<WarehouseDto>(`${API}/warehouses`, body);
  }

  createSku(body: unknown): Observable<ApiResponse<SkuDto>> {
    return this.api.post<SkuDto>(`${API}/skus`, body);
  }

  listBins(warehouseId: string, query: ApiQuery = {}): Observable<ApiResponse<PagedData<BinDto>>> {
    return this.api.get<PagedData<BinDto>>(
      `${API}/warehouses/${encodeURIComponent(warehouseId)}/bins${buildQuery(this.normalize(query))}`,
    );
  }

  listSkus(query: ApiQuery = {}): Observable<ApiResponse<PagedData<SkuDto>>> {
    return this.api.get<PagedData<SkuDto>>(`${API}/skus${buildQuery(this.normalize(query))}`);
  }

  listStockBalances(query: ApiQuery = {}): Observable<ApiResponse<PagedData<StockBalanceDto>>> {
    return this.api.get<PagedData<StockBalanceDto>>(`${API}/stock-balances${buildQuery(this.normalize(query))}`);
  }

  listReceipts(query: ApiQuery = {}): Observable<ApiResponse<PagedData<VoucherDto>>> {
    return this.api.get<PagedData<VoucherDto>>(`${API}/receipts${buildQuery(this.normalize(query))}`);
  }

  getReceipt(id: string): Observable<ApiResponse<VoucherDto>> {
    return this.api.get<VoucherDto>(`${API}/receipts/${encodeURIComponent(id)}`);
  }

  receiptLines(id: string): Observable<ApiResponse<ListData<VoucherLineDto>>> {
    return this.api.get<ListData<VoucherLineDto>>(
      `${API}/receipts/${encodeURIComponent(id)}/lines`,
    );
  }

  receive(id: string, body: unknown): Observable<ApiResponse<VoucherDto>> {
    return this.api.post<VoucherDto>(`${API}/receipts/${encodeURIComponent(id)}/receive`, body);
  }

  listIssues(query: ApiQuery = {}): Observable<ApiResponse<PagedData<VoucherDto>>> {
    return this.api.get<PagedData<VoucherDto>>(`${API}/issues${buildQuery(this.normalize(query))}`);
  }

  getIssue(id: string): Observable<ApiResponse<VoucherDto>> {
    return this.api.get<VoucherDto>(`${API}/issues/${encodeURIComponent(id)}`);
  }

  issueLines(id: string): Observable<ApiResponse<ListData<VoucherLineDto>>> {
    return this.api.get<ListData<VoucherLineDto>>(
      `${API}/issues/${encodeURIComponent(id)}/lines`,
    );
  }

  pickingSuggestions(id: string, strategy: string): Observable<ApiResponse<ListData<PickingSuggestionDto>>> {
    return this.api.get<ListData<PickingSuggestionDto>>(
      `${API}/issues/${encodeURIComponent(id)}/picking-suggestions${buildQuery({ strategy })}`,
    );
  }

  pick(id: string, body: unknown): Observable<ApiResponse<VoucherDto>> {
    return this.api.post<VoucherDto>(`${API}/issues/${encodeURIComponent(id)}/pick`, body);
  }

  postIssue(id: string): Observable<ApiResponse<VoucherDto>> {
    return this.api.post<VoucherDto>(`${API}/issues/${encodeURIComponent(id)}/post`, {});
  }

  listReservations(query: ApiQuery = {}): Observable<ApiResponse<PagedData<ReservationDto>>> {
    return this.api.get<PagedData<ReservationDto>>(`${API}/reservations${buildQuery(this.normalize(query))}`);
  }

  releaseReservation(id: string, body: unknown): Observable<ApiResponse<ReservationDto>> {
    return this.api.post<ReservationDto>(`${API}/reservations/${encodeURIComponent(id)}/release`, body);
  }

  listTransfers(query: ApiQuery = {}): Observable<ApiResponse<PagedData<TransferDto>>> {
    return this.api.get<PagedData<TransferDto>>(`${API}/transfers${buildQuery(this.normalize(query))}`);
  }

  dispatchTransfer(id: string, body: unknown): Observable<ApiResponse<TransferDto>> {
    return this.api.post<TransferDto>(`${API}/transfers/${encodeURIComponent(id)}/dispatch`, body);
  }

  receiveTransfer(id: string, body: unknown): Observable<ApiResponse<TransferDto>> {
    return this.api.post<TransferDto>(`${API}/transfers/${encodeURIComponent(id)}/receive`, body);
  }

  listStocktakes(query: ApiQuery = {}): Observable<ApiResponse<PagedData<StocktakeDto>>> {
    return this.api.get<PagedData<StocktakeDto>>(`${API}/stocktakes${buildQuery(this.normalize(query))}`);
  }

  stocktakeLines(id: string, query: ApiQuery = {}): Observable<ApiResponse<PagedData<StocktakeLineDto>>> {
    return this.api.get<PagedData<StocktakeLineDto>>(
      `${API}/stocktakes/${encodeURIComponent(id)}/lines${buildQuery(this.normalize(query))}`,
    );
  }

  startStocktake(id: string): Observable<ApiResponse<StocktakeDto>> {
    return this.api.post<StocktakeDto>(`${API}/stocktakes/${encodeURIComponent(id)}/start`, {});
  }

  saveCounts(id: string, body: unknown): Observable<ApiResponse<StocktakeDto>> {
    return this.api.post<StocktakeDto>(`${API}/stocktakes/${encodeURIComponent(id)}/counts`, body);
  }

  reviewStocktake(id: string): Observable<ApiResponse<StocktakeDto>> {
    return this.api.post<StocktakeDto>(`${API}/stocktakes/${encodeURIComponent(id)}/review`, {});
  }

  approveStocktake(id: string): Observable<ApiResponse<StocktakeDto>> {
    return this.api.post<StocktakeDto>(`${API}/stocktakes/${encodeURIComponent(id)}/approve`, {});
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

  listPeriods(query: ApiQuery = {}): Observable<ApiResponse<PagedData<PeriodDto>>> {
    return this.api.get<PagedData<PeriodDto>>(`${API}/period-locks${buildQuery(this.normalize(query))}`);
  }

  closePeriod(body: unknown): Observable<ApiResponse<PeriodDto>> {
    return this.api.post<PeriodDto>(`${API}/period-locks`, body);
  }

  unlockPeriod(id: string, body: unknown): Observable<ApiResponse<PeriodDto>> {
    return this.api.post<PeriodDto>(`${API}/period-locks/${encodeURIComponent(id)}/unlock`, body);
  }

  audit(query: ApiQuery = {}): Observable<ApiResponse<PagedData<AuditEventDto>>> {
    return this.api.get<PagedData<AuditEventDto>>(`${API}/audit${buildQuery(this.normalize(query))}`);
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
