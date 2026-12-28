import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { ApiResponse, ApiService, ListData, PagedData, SESSION_TOKEN_KEY } from '@shared';
import {
  CrmAccount,
  CrmActivity,
  CrmAgingSummary,
  CrmAuditBundle,
  CrmApprovalHistory,
  CrmContact,
  CrmContextDto,
  CrmContract,
  CrmCreditCheckResult,
  CrmCsatResponse,
  CrmCustomer360Overview,
  CrmCustomerAgingRow,
  CrmDeliveryProgress,
  CrmDocumentLink,
  CrmDocumentRenderResult,
  CrmDuplicateRule,
  CrmEmailLog,
  CrmEmailSendResult,
  CrmExportResult,
  CrmFieldDiff,
  CrmFormSchema,
  CrmFormSnapshot,
  CrmLead,
  CrmLeadAssignmentRule,
  CrmLeadConversionResult,
  CrmLineageGraph,
  CrmListResult,
  CrmOpportunity,
  CrmOpportunityBoard,
  CrmOrderSummary,
  CrmOverviewDto,
  CrmPaymentMilestone,
  CrmPaymentReceipt,
  CrmPipeline,
  CrmPriceList,
  CrmPriceListItem,
  CrmQuotation,
  CrmQuotationVersion,
  CrmReceivableLedgerEntry,
  CrmReceivableSummary,
  CrmReportResult,
  CrmReservationRef,
  CrmReturnSettlement,
  CrmSalesOrder,
  CrmSalesOrderLine,
  CrmSalesReturn,
  CrmSalesReturnLine,
  CrmSignedUrl,
  CrmSlaPolicy,
  CrmTask,
  CrmTenantSettings,
  CrmTicket,
  CrmTicketSlaEvent,
  CrmTicketSummary,
} from './crm.model';

const CRM_API = '/api/v1/crm';

/**
 * Backend form-schema entity types (`CrmFormSupport.ENTITY_TYPES`). CRM
 * drawers use short names (`LEAD`, `SALES_ORDER`, ...); normalise them to the
 * `CRM_*` contract here so every caller hits the same endpoint contract
 * (BUG-811).
 */
const CRM_FORM_ENTITY_TYPES = [
  'CRM_LEAD',
  'CRM_ACCOUNT',
  'CRM_CONTACT',
  'CRM_OPPORTUNITY',
  'CRM_QUOTATION',
  'CRM_SALES_ORDER',
  'CRM_CONTRACT',
  'CRM_RMA',
  'CRM_TICKET',
  'CRM_CSAT',
] as const;

export function normalizeCrmFormEntityType(entityType: string): string {
  const raw = (entityType ?? '').trim().toUpperCase();
  if (!raw) {
    return '';
  }
  const allowed = CRM_FORM_ENTITY_TYPES as readonly string[];
  if (allowed.includes(raw)) {
    return raw;
  }
  const prefixed = raw.startsWith('CRM_') ? raw : `CRM_${raw}`;
  return allowed.includes(prefixed) ? prefixed : raw;
}

export type CrmQueryValue = string | number | boolean | undefined | null;

export function buildCrmQuery(params: Record<string, CrmQueryValue>): string {
  const search = new URLSearchParams();
  for (const [key, value] of Object.entries(params)) {
    if (value === undefined || value === null) {
      continue;
    }
    const text = String(value);
    if (text === '') {
      continue;
    }
    search.set(key, text);
  }
  const query = search.toString();
  return query ? `?${query}` : '';
}

/** Typed CRM API client — every call uses the shared ApiService (no native fetch). */
@Injectable({ providedIn: 'root' })
export class CrmApiService {
  private api = inject(ApiService);
  private http = inject(HttpClient);

  /**
   * Downloads an authenticated export artifact (CSV) as a Blob so the request
   * carries the same auth headers as API calls instead of a bare anchor URL.
   */
  downloadExport(downloadUrl: string): Observable<Blob> {
    return this.http.get(downloadUrl, { responseType: 'blob' });
  }

  /**
   * Downloads a signed document snapshot as a Blob. The shared
   * auth-header interceptor treats `/api/v1/doctpl/signed-documents/` as a
   * public path and never attaches the tenant token, while the backend still
   * requires an authenticated tenant context, so the Bearer token is attached
   * explicitly here. The signed URL is kept in memory only (never in history
   * or storage).
   */
  downloadSignedDocument(downloadUrl: string): Observable<Blob> {
    const token = typeof localStorage === 'undefined'
      ? null
      : localStorage.getItem(SESSION_TOKEN_KEY);
    const headers = token ? { Authorization: `Bearer ${token}` } : undefined;
    return this.http.get(downloadUrl, { responseType: 'blob', headers });
  }

  private url(path: string): string {
    return `${CRM_API}${path}`;
  }

  private paged<T>(path: string, query: Record<string, CrmQueryValue>): Observable<ApiResponse<PagedData<T>>> {
    return this.api.get<PagedData<T>>(`${this.url(path)}${buildCrmQuery(query)}`);
  }

  /* ------------------------------ Workspace ------------------------------ */

  overview(): Observable<ApiResponse<CrmOverviewDto>> {
    return this.api.get<CrmOverviewDto>(this.url('/overview'));
  }

  context(): Observable<ApiResponse<CrmContextDto>> {
    return this.api.get<CrmContextDto>(this.url('/context'));
  }

  /* -------------------------------- Leads -------------------------------- */

  listLeads(query: Record<string, CrmQueryValue>): Observable<ApiResponse<CrmListResult<CrmLead>>> {
    return this.paged<CrmLead>('/leads', query);
  }

  getLead(id: string): Observable<ApiResponse<CrmLead>> {
    return this.api.get<CrmLead>(this.url(`/leads/${encodeURIComponent(id)}`));
  }

  createLead(body: Record<string, unknown>): Observable<ApiResponse<CrmLead>> {
    return this.api.post<CrmLead>(this.url('/leads'), body);
  }

  updateLead(id: string, body: Record<string, unknown>): Observable<ApiResponse<CrmLead>> {
    return this.api.put<CrmLead>(this.url(`/leads/${encodeURIComponent(id)}`), body);
  }

  deleteLead(id: string): Observable<ApiResponse<unknown>> {
    return this.api.delete<unknown>(this.url(`/leads/${encodeURIComponent(id)}`));
  }

  assignLead(id: string, body: Record<string, unknown>): Observable<ApiResponse<CrmLead>> {
    return this.api.post<CrmLead>(this.url(`/leads/${encodeURIComponent(id)}/assign`), body);
  }

  convertLead(id: string, body: Record<string, unknown>): Observable<ApiResponse<CrmLeadConversionResult>> {
    return this.api.post<CrmLeadConversionResult>(this.url(`/leads/${encodeURIComponent(id)}/convert`), body);
  }

  disqualifyLead(id: string, body: Record<string, unknown>): Observable<ApiResponse<CrmLead>> {
    return this.api.post<CrmLead>(this.url(`/leads/${encodeURIComponent(id)}/disqualify`), body);
  }

  /* ------------------------------- Accounts ------------------------------ */

  listAccounts(query: Record<string, CrmQueryValue>): Observable<ApiResponse<CrmListResult<CrmAccount>>> {
    return this.paged<CrmAccount>('/accounts', query);
  }

  getAccount(id: string): Observable<ApiResponse<CrmAccount>> {
    return this.api.get<CrmAccount>(this.url(`/accounts/${encodeURIComponent(id)}`));
  }

  createAccount(body: Record<string, unknown>): Observable<ApiResponse<CrmAccount>> {
    return this.api.post<CrmAccount>(this.url('/accounts'), body);
  }

  updateAccount(id: string, body: Record<string, unknown>): Observable<ApiResponse<CrmAccount>> {
    return this.api.put<CrmAccount>(this.url(`/accounts/${encodeURIComponent(id)}`), body);
  }

  deleteAccount(id: string): Observable<ApiResponse<unknown>> {
    return this.api.delete<unknown>(this.url(`/accounts/${encodeURIComponent(id)}`));
  }

  accountOverview(id: string): Observable<ApiResponse<CrmCustomer360Overview>> {
    return this.api.get<CrmCustomer360Overview>(this.url(`/accounts/${encodeURIComponent(id)}/overview`));
  }

  accountContacts(id: string, query: Record<string, CrmQueryValue>): Observable<ApiResponse<PagedData<CrmContact>>> {
    return this.paged<CrmContact>(`/accounts/${encodeURIComponent(id)}/contacts`, query);
  }

  accountOrders(id: string, query: Record<string, CrmQueryValue>): Observable<ApiResponse<PagedData<CrmOrderSummary>>> {
    return this.paged<CrmOrderSummary>(`/accounts/${encodeURIComponent(id)}/orders`, query);
  }

  accountReceivableSummary(id: string): Observable<ApiResponse<CrmReceivableSummary>> {
    return this.api.get<CrmReceivableSummary>(this.url(`/accounts/${encodeURIComponent(id)}/receivable-summary`));
  }

  accountReceivableLedger(
    id: string,
    query: Record<string, CrmQueryValue>,
  ): Observable<ApiResponse<PagedData<CrmReceivableLedgerEntry>>> {
    return this.paged<CrmReceivableLedgerEntry>(`/accounts/${encodeURIComponent(id)}/receivable-ledger`, query);
  }

  accountTickets(id: string, query: Record<string, CrmQueryValue>): Observable<ApiResponse<PagedData<CrmTicketSummary>>> {
    return this.paged<CrmTicketSummary>(`/accounts/${encodeURIComponent(id)}/tickets`, query);
  }

  accountActivities(id: string, query: Record<string, CrmQueryValue>): Observable<ApiResponse<PagedData<CrmActivity>>> {
    return this.paged<CrmActivity>(`/accounts/${encodeURIComponent(id)}/activities`, query);
  }

  createAccountActivity(id: string, body: Record<string, unknown>): Observable<ApiResponse<CrmActivity>> {
    return this.api.post<CrmActivity>(this.url(`/accounts/${encodeURIComponent(id)}/activities`), body);
  }

  /* ------------------------------ Pipelines ------------------------------ */

  listPipelines(): Observable<ApiResponse<ListData<CrmPipeline>>> {
    return this.api.get<ListData<CrmPipeline>>(this.url('/pipelines'));
  }

  /* ---------------------------- Opportunities ---------------------------- */

  listOpportunities(query: Record<string, CrmQueryValue>): Observable<ApiResponse<CrmListResult<CrmOpportunity>>> {
    return this.paged<CrmOpportunity>('/opportunities', query);
  }

  opportunityBoard(query: Record<string, CrmQueryValue>): Observable<ApiResponse<CrmOpportunityBoard>> {
    return this.api.get<CrmOpportunityBoard>(`${this.url('/opportunities/board')}${buildCrmQuery(query)}`);
  }

  getOpportunity(id: string): Observable<ApiResponse<CrmOpportunity>> {
    return this.api.get<CrmOpportunity>(this.url(`/opportunities/${encodeURIComponent(id)}`));
  }

  createOpportunity(body: Record<string, unknown>): Observable<ApiResponse<CrmOpportunity>> {
    return this.api.post<CrmOpportunity>(this.url('/opportunities'), body);
  }

  updateOpportunity(id: string, body: Record<string, unknown>): Observable<ApiResponse<CrmOpportunity>> {
    return this.api.put<CrmOpportunity>(this.url(`/opportunities/${encodeURIComponent(id)}`), body);
  }

  deleteOpportunity(id: string): Observable<ApiResponse<unknown>> {
    return this.api.delete<unknown>(this.url(`/opportunities/${encodeURIComponent(id)}`));
  }

  moveOpportunityStage(id: string, body: Record<string, unknown>): Observable<ApiResponse<CrmOpportunity>> {
    return this.api.post<CrmOpportunity>(this.url(`/opportunities/${encodeURIComponent(id)}/stage`), body);
  }

  closeOpportunity(id: string, body: Record<string, unknown>): Observable<ApiResponse<CrmOpportunity>> {
    return this.api.post<CrmOpportunity>(this.url(`/opportunities/${encodeURIComponent(id)}/close`), body);
  }

  /* ------------------------------ Price lists ----------------------------- */

  listPriceLists(query: Record<string, CrmQueryValue>): Observable<ApiResponse<PagedData<CrmPriceList>>> {
    return this.paged<CrmPriceList>('/price-lists', query);
  }

  getPriceList(id: string): Observable<ApiResponse<CrmPriceList>> {
    return this.api.get<CrmPriceList>(this.url(`/price-lists/${encodeURIComponent(id)}`));
  }

  createPriceList(body: Record<string, unknown>): Observable<ApiResponse<CrmPriceList>> {
    return this.api.post<CrmPriceList>(this.url('/price-lists'), body);
  }

  updatePriceList(id: string, body: Record<string, unknown>): Observable<ApiResponse<CrmPriceList>> {
    return this.api.put<CrmPriceList>(this.url(`/price-lists/${encodeURIComponent(id)}`), body);
  }

  deletePriceList(id: string): Observable<ApiResponse<unknown>> {
    return this.api.delete<unknown>(this.url(`/price-lists/${encodeURIComponent(id)}`));
  }

  listPriceListItems(
    priceListId: string,
    query: Record<string, CrmQueryValue>,
  ): Observable<ApiResponse<PagedData<CrmPriceListItem>>> {
    return this.paged<CrmPriceListItem>(`/price-lists/${encodeURIComponent(priceListId)}/items`, query);
  }

  createPriceListItem(priceListId: string, body: Record<string, unknown>): Observable<ApiResponse<CrmPriceListItem>> {
    return this.api.post<CrmPriceListItem>(
      this.url(`/price-lists/${encodeURIComponent(priceListId)}/items`),
      body,
    );
  }

  updatePriceListItem(
    priceListId: string,
    itemId: string,
    body: Record<string, unknown>,
  ): Observable<ApiResponse<CrmPriceListItem>> {
    return this.api.put<CrmPriceListItem>(
      this.url(`/price-lists/${encodeURIComponent(priceListId)}/items/${encodeURIComponent(itemId)}`),
      body,
    );
  }

  deletePriceListItem(priceListId: string, itemId: string): Observable<ApiResponse<unknown>> {
    return this.api.delete<unknown>(
      this.url(`/price-lists/${encodeURIComponent(priceListId)}/items/${encodeURIComponent(itemId)}`),
    );
  }

  /* ------------------------------ Quotations ----------------------------- */

  listQuotations(query: Record<string, CrmQueryValue>): Observable<ApiResponse<CrmListResult<CrmQuotation>>> {
    return this.paged<CrmQuotation>('/quotations', query);
  }

  getQuotation(id: string): Observable<ApiResponse<CrmQuotation>> {
    return this.api.get<CrmQuotation>(this.url(`/quotations/${encodeURIComponent(id)}`));
  }

  createQuotation(body: Record<string, unknown>): Observable<ApiResponse<CrmQuotation>> {
    return this.api.post<CrmQuotation>(this.url('/quotations'), body);
  }

  updateQuotation(id: string, body: Record<string, unknown>): Observable<ApiResponse<CrmQuotation>> {
    return this.api.put<CrmQuotation>(this.url(`/quotations/${encodeURIComponent(id)}`), body);
  }

  deleteQuotation(id: string): Observable<ApiResponse<unknown>> {
    return this.api.delete<unknown>(this.url(`/quotations/${encodeURIComponent(id)}`));
  }

  createQuotationRevision(id: string, body: Record<string, unknown>): Observable<ApiResponse<CrmQuotationVersion>> {
    return this.api.post<CrmQuotationVersion>(this.url(`/quotations/${encodeURIComponent(id)}/revisions`), body);
  }

  listQuotationVersions(id: string): Observable<ApiResponse<ListData<CrmQuotationVersion>>> {
    return this.api.get<ListData<CrmQuotationVersion>>(this.url(`/quotations/${encodeURIComponent(id)}/versions`));
  }

  replaceQuotationLines(id: string, versionId: string, body: Record<string, unknown>): Observable<ApiResponse<CrmQuotation>> {
    return this.api.put<CrmQuotation>(
      this.url(`/quotations/${encodeURIComponent(id)}/versions/${encodeURIComponent(versionId)}/lines`),
      body,
    );
  }

  submitQuotation(id: string, body: Record<string, unknown>): Observable<ApiResponse<CrmQuotation>> {
    return this.api.post<CrmQuotation>(this.url(`/quotations/${encodeURIComponent(id)}/submit`), body);
  }

  quotationApprovalAction(id: string, body: Record<string, unknown>): Observable<ApiResponse<CrmQuotation>> {
    return this.api.post<CrmQuotation>(this.url(`/quotations/${encodeURIComponent(id)}/approval-action`), body);
  }

  acceptQuotation(id: string, body: Record<string, unknown>): Observable<ApiResponse<CrmQuotation>> {
    return this.api.post<CrmQuotation>(this.url(`/quotations/${encodeURIComponent(id)}/accept`), body);
  }

  /* --------------------------- Activities & Tasks -------------------------- */

  listActivities(query: Record<string, CrmQueryValue>): Observable<ApiResponse<CrmListResult<CrmActivity>>> {
    return this.paged<CrmActivity>('/activities', query);
  }

  /** Gap 808↔810 (d): deep-link activity load. */
  getActivity(id: string): Observable<ApiResponse<CrmActivity>> {
    return this.api.get<CrmActivity>(this.url(`/activities/${encodeURIComponent(id)}`));
  }

  createActivity(body: Record<string, unknown>): Observable<ApiResponse<CrmActivity>> {
    return this.api.post<CrmActivity>(this.url('/activities'), body);
  }

  updateActivity(id: string, body: Record<string, unknown>): Observable<ApiResponse<CrmActivity>> {
    return this.api.put<CrmActivity>(this.url(`/activities/${encodeURIComponent(id)}`), body);
  }

  deleteActivity(id: string): Observable<ApiResponse<unknown>> {
    return this.api.delete<unknown>(this.url(`/activities/${encodeURIComponent(id)}`));
  }

  listTasks(query: Record<string, CrmQueryValue>): Observable<ApiResponse<CrmListResult<CrmTask>>> {
    return this.paged<CrmTask>('/tasks', query);
  }

  getTask(id: string): Observable<ApiResponse<CrmTask>> {
    return this.api.get<CrmTask>(this.url(`/tasks/${encodeURIComponent(id)}`));
  }

  createTask(body: Record<string, unknown>): Observable<ApiResponse<CrmTask>> {
    return this.api.post<CrmTask>(this.url('/tasks'), body);
  }

  updateTask(id: string, body: Record<string, unknown>): Observable<ApiResponse<CrmTask>> {
    return this.api.put<CrmTask>(this.url(`/tasks/${encodeURIComponent(id)}`), body);
  }

  completeTask(id: string, body: Record<string, unknown>): Observable<ApiResponse<CrmTask>> {
    return this.api.post<CrmTask>(this.url(`/tasks/${encodeURIComponent(id)}/complete`), body);
  }

  deleteTask(id: string): Observable<ApiResponse<unknown>> {
    return this.api.delete<unknown>(this.url(`/tasks/${encodeURIComponent(id)}`));
  }

  /* --------------------------- Sales Orders (G) --------------------------- */

  listSalesOrders(query: Record<string, CrmQueryValue>): Observable<ApiResponse<CrmListResult<CrmSalesOrder>>> {
    return this.paged<CrmSalesOrder>('/sales-orders', query);
  }

  getSalesOrder(id: string): Observable<ApiResponse<CrmSalesOrder>> {
    return this.api.get<CrmSalesOrder>(this.url(`/sales-orders/${encodeURIComponent(id)}`));
  }

  createSalesOrder(body: Record<string, unknown>): Observable<ApiResponse<CrmSalesOrder>> {
    return this.api.post<CrmSalesOrder>(this.url('/sales-orders'), body);
  }

  updateSalesOrder(id: string, body: Record<string, unknown>): Observable<ApiResponse<CrmSalesOrder>> {
    return this.api.put<CrmSalesOrder>(this.url(`/sales-orders/${encodeURIComponent(id)}`), body);
  }

  salesOrderCreditCheck(id: string): Observable<ApiResponse<CrmCreditCheckResult>> {
    return this.api.get<CrmCreditCheckResult>(this.url(`/sales-orders/${encodeURIComponent(id)}/credit-check`));
  }

  confirmSalesOrder(id: string, body: Record<string, unknown>): Observable<ApiResponse<CrmSalesOrder>> {
    return this.api.post<CrmSalesOrder>(this.url(`/sales-orders/${encodeURIComponent(id)}/confirm`), body);
  }

  reserveSalesOrder(id: string, body: Record<string, unknown>): Observable<ApiResponse<CrmSalesOrder>> {
    return this.api.post<CrmSalesOrder>(this.url(`/sales-orders/${encodeURIComponent(id)}/reserve`), body);
  }

  cancelSalesOrder(id: string, body: Record<string, unknown>): Observable<ApiResponse<CrmSalesOrder>> {
    return this.api.post<CrmSalesOrder>(this.url(`/sales-orders/${encodeURIComponent(id)}/cancel`), body);
  }

  closeRemainingSalesOrder(id: string, body: Record<string, unknown>): Observable<ApiResponse<CrmSalesOrder>> {
    return this.api.post<CrmSalesOrder>(this.url(`/sales-orders/${encodeURIComponent(id)}/close-remaining`), body);
  }

  /**
   * Executes an APPROVE/REJECT action on an assigned workflow task through the
   * existing workflow API (BUG-828: credit override approval path from the
   * order drawer, permitted by {@code workflow:task:action}). The actor is
   * always derived from the authenticated caller on the server; the body must
   * not send {@code actor_user_id} (DES-API-S08-001 0.3 §4.1.3).
   */
  workflowTaskAction(taskId: string, body: Record<string, unknown>): Observable<ApiResponse<Record<string, unknown>>> {
    return this.api.post<Record<string, unknown>>(
      `/api/v1/workflow/tasks/${encodeURIComponent(taskId)}/actions`,
      body,
    );
  }

  salesOrderLines(id: string, query: Record<string, CrmQueryValue>): Observable<ApiResponse<PagedData<CrmSalesOrderLine>>> {
    return this.paged<CrmSalesOrderLine>(`/sales-orders/${encodeURIComponent(id)}/lines`, query);
  }

  salesOrderDeliveries(id: string, query: Record<string, CrmQueryValue>): Observable<ApiResponse<PagedData<CrmDeliveryProgress>>> {
    return this.paged<CrmDeliveryProgress>(`/sales-orders/${encodeURIComponent(id)}/deliveries`, query);
  }

  salesOrderReservations(id: string, query: Record<string, CrmQueryValue>): Observable<ApiResponse<PagedData<CrmReservationRef>>> {
    return this.paged<CrmReservationRef>(`/sales-orders/${encodeURIComponent(id)}/reservations`, query);
  }

  convertQuotationToOrder(id: string, body: Record<string, unknown>): Observable<ApiResponse<CrmSalesOrder>> {
    return this.api.post<CrmSalesOrder>(this.url(`/quotations/${encodeURIComponent(id)}/convert-to-order`), body);
  }

  /* ----------------------------- Contracts (H) ---------------------------- */

  listContracts(query: Record<string, CrmQueryValue>): Observable<ApiResponse<CrmListResult<CrmContract>>> {
    return this.paged<CrmContract>('/contracts', query);
  }

  getContract(id: string): Observable<ApiResponse<CrmContract>> {
    return this.api.get<CrmContract>(this.url(`/contracts/${encodeURIComponent(id)}`));
  }

  createContract(body: Record<string, unknown>): Observable<ApiResponse<CrmContract>> {
    return this.api.post<CrmContract>(this.url('/contracts'), body);
  }

  updateContract(id: string, body: Record<string, unknown>): Observable<ApiResponse<CrmContract>> {
    return this.api.put<CrmContract>(this.url(`/contracts/${encodeURIComponent(id)}`), body);
  }

  submitContract(id: string, body: Record<string, unknown>): Observable<ApiResponse<CrmContract>> {
    return this.api.post<CrmContract>(this.url(`/contracts/${encodeURIComponent(id)}/submit`), body);
  }

  contractApprovalAction(id: string, body: Record<string, unknown>): Observable<ApiResponse<CrmContract>> {
    return this.api.post<CrmContract>(this.url(`/contracts/${encodeURIComponent(id)}/approval-action`), body);
  }

  terminateContract(id: string, body: Record<string, unknown>): Observable<ApiResponse<CrmContract>> {
    return this.api.post<CrmContract>(this.url(`/contracts/${encodeURIComponent(id)}/terminate`), body);
  }

  contractOrders(id: string, query: Record<string, CrmQueryValue>): Observable<ApiResponse<PagedData<CrmSalesOrder>>> {
    return this.paged<CrmSalesOrder>(`/contracts/${encodeURIComponent(id)}/orders`, query);
  }

  linkContractOrders(id: string, body: Record<string, unknown>): Observable<ApiResponse<CrmContract>> {
    return this.api.post<CrmContract>(this.url(`/contracts/${encodeURIComponent(id)}/orders`), body);
  }

  contractMilestones(id: string): Observable<ApiResponse<ListData<CrmPaymentMilestone>>> {
    return this.api.get<ListData<CrmPaymentMilestone>>(this.url(`/contracts/${encodeURIComponent(id)}/milestones`));
  }

  createContractMilestone(id: string, body: Record<string, unknown>): Observable<ApiResponse<CrmPaymentMilestone>> {
    return this.api.post<CrmPaymentMilestone>(this.url(`/contracts/${encodeURIComponent(id)}/milestones`), body);
  }

  updateContractMilestone(id: string, milestoneId: string, body: Record<string, unknown>): Observable<ApiResponse<CrmPaymentMilestone>> {
    return this.api.put<CrmPaymentMilestone>(
      this.url(`/contracts/${encodeURIComponent(id)}/milestones/${encodeURIComponent(milestoneId)}`),
      body,
    );
  }

  deleteContractMilestone(id: string, milestoneId: string): Observable<ApiResponse<unknown>> {
    return this.api.delete<unknown>(
      this.url(`/contracts/${encodeURIComponent(id)}/milestones/${encodeURIComponent(milestoneId)}`),
    );
  }

  /* ---------------------- Payment Receipts & AR (I) ----------------------- */

  listPaymentReceipts(query: Record<string, CrmQueryValue>): Observable<ApiResponse<PagedData<CrmPaymentReceipt>>> {
    return this.paged<CrmPaymentReceipt>('/payment-receipts', query);
  }

  getPaymentReceipt(id: string): Observable<ApiResponse<CrmPaymentReceipt>> {
    return this.api.get<CrmPaymentReceipt>(this.url(`/payment-receipts/${encodeURIComponent(id)}`));
  }

  createPaymentReceipt(body: Record<string, unknown>): Observable<ApiResponse<CrmPaymentReceipt>> {
    return this.api.post<CrmPaymentReceipt>(this.url('/payment-receipts'), body);
  }

  reversePaymentReceipt(id: string, body: Record<string, unknown>): Observable<ApiResponse<CrmPaymentReceipt>> {
    return this.api.post<CrmPaymentReceipt>(this.url(`/payment-receipts/${encodeURIComponent(id)}/reverse`), body);
  }

  paymentReceiptAllocations(id: string): Observable<ApiResponse<ListData<Record<string, unknown>>>> {
    return this.api.get<ListData<Record<string, unknown>>>(
      this.url(`/payment-receipts/${encodeURIComponent(id)}/allocations`),
    );
  }

  createPaymentAllocation(id: string, body: Record<string, unknown>): Observable<ApiResponse<Record<string, unknown>>> {
    return this.api.post<Record<string, unknown>>(
      this.url(`/payment-receipts/${encodeURIComponent(id)}/allocations`),
      body,
    );
  }

  listReceivableLedger(query: Record<string, CrmQueryValue>): Observable<ApiResponse<PagedData<CrmReceivableLedgerEntry>>> {
    return this.paged<CrmReceivableLedgerEntry>('/receivables/ledger', query);
  }

  receivablesAgingSummary(query: Record<string, CrmQueryValue>): Observable<ApiResponse<CrmAgingSummary>> {
    return this.api.get<CrmAgingSummary>(`${this.url('/receivables/aging/summary')}${buildCrmQuery(query)}`);
  }

  receivablesAgingCustomers(query: Record<string, CrmQueryValue>): Observable<ApiResponse<PagedData<CrmCustomerAgingRow>>> {
    return this.paged<CrmCustomerAgingRow>('/receivables/aging/customers', query);
  }

  exportReceivablesAging(body: Record<string, unknown>): Observable<ApiResponse<CrmExportResult>> {
    return this.api.post<CrmExportResult>(this.url('/receivables/aging/export'), body);
  }

  /* --------------------------- Sales Returns (J) -------------------------- */

  listSalesReturns(query: Record<string, CrmQueryValue>): Observable<ApiResponse<CrmListResult<CrmSalesReturn>>> {
    return this.paged<CrmSalesReturn>('/sales-returns', query);
  }

  getSalesReturn(id: string): Observable<ApiResponse<CrmSalesReturn>> {
    return this.api.get<CrmSalesReturn>(this.url(`/sales-returns/${encodeURIComponent(id)}`));
  }

  createSalesReturn(body: Record<string, unknown>): Observable<ApiResponse<CrmSalesReturn>> {
    return this.api.post<CrmSalesReturn>(this.url('/sales-returns'), body);
  }

  updateSalesReturn(id: string, body: Record<string, unknown>): Observable<ApiResponse<CrmSalesReturn>> {
    return this.api.put<CrmSalesReturn>(this.url(`/sales-returns/${encodeURIComponent(id)}`), body);
  }

  submitSalesReturn(id: string, body: Record<string, unknown>): Observable<ApiResponse<CrmSalesReturn>> {
    return this.api.post<CrmSalesReturn>(this.url(`/sales-returns/${encodeURIComponent(id)}/submit`), body);
  }

  salesReturnApprovalAction(id: string, body: Record<string, unknown>): Observable<ApiResponse<CrmSalesReturn>> {
    return this.api.post<CrmSalesReturn>(this.url(`/sales-returns/${encodeURIComponent(id)}/approval-action`), body);
  }

  cancelSalesReturn(id: string, body: Record<string, unknown>): Observable<ApiResponse<CrmSalesReturn>> {
    return this.api.post<CrmSalesReturn>(this.url(`/sales-returns/${encodeURIComponent(id)}/cancel`), body);
  }

  salesReturnLines(id: string, query: Record<string, CrmQueryValue>): Observable<ApiResponse<PagedData<CrmSalesReturnLine>>> {
    return this.paged<CrmSalesReturnLine>(`/sales-returns/${encodeURIComponent(id)}/lines`, query);
  }

  salesReturnSettlements(id: string): Observable<ApiResponse<ListData<CrmReturnSettlement>>> {
    return this.api.get<ListData<CrmReturnSettlement>>(this.url(`/sales-returns/${encodeURIComponent(id)}/settlements`));
  }

  settleSalesReturn(id: string, body: Record<string, unknown>): Observable<ApiResponse<CrmReturnSettlement>> {
    return this.api.post<CrmReturnSettlement>(this.url(`/sales-returns/${encodeURIComponent(id)}/settle`), body);
  }

  /* -------------------------- Tickets & CSAT (K) -------------------------- */

  listTickets(query: Record<string, CrmQueryValue>): Observable<ApiResponse<CrmListResult<CrmTicket>>> {
    return this.paged<CrmTicket>('/tickets', query);
  }

  getTicket(id: string): Observable<ApiResponse<CrmTicket>> {
    return this.api.get<CrmTicket>(this.url(`/tickets/${encodeURIComponent(id)}`));
  }

  createTicket(body: Record<string, unknown>): Observable<ApiResponse<CrmTicket>> {
    return this.api.post<CrmTicket>(this.url('/tickets'), body);
  }

  updateTicket(id: string, body: Record<string, unknown>): Observable<ApiResponse<CrmTicket>> {
    return this.api.put<CrmTicket>(this.url(`/tickets/${encodeURIComponent(id)}`), body);
  }

  assignTicket(id: string, body: Record<string, unknown>): Observable<ApiResponse<CrmTicket>> {
    return this.api.post<CrmTicket>(this.url(`/tickets/${encodeURIComponent(id)}/assign`), body);
  }

  changeTicketStatus(id: string, body: Record<string, unknown>): Observable<ApiResponse<CrmTicket>> {
    return this.api.post<CrmTicket>(this.url(`/tickets/${encodeURIComponent(id)}/status`), body);
  }

  closeTicket(id: string, body: Record<string, unknown>): Observable<ApiResponse<CrmTicket>> {
    return this.api.post<CrmTicket>(this.url(`/tickets/${encodeURIComponent(id)}/close`), body);
  }

  ticketSlaEvents(id: string, query: Record<string, CrmQueryValue>): Observable<ApiResponse<PagedData<CrmTicketSlaEvent>>> {
    return this.paged<CrmTicketSlaEvent>(`/tickets/${encodeURIComponent(id)}/sla-events`, query);
  }

  ticketCsat(id: string): Observable<ApiResponse<ListData<CrmCsatResponse>>> {
    return this.api.get<ListData<CrmCsatResponse>>(this.url(`/tickets/${encodeURIComponent(id)}/csat`));
  }

  sendTicketCsat(id: string, body: Record<string, unknown>): Observable<ApiResponse<CrmCsatResponse>> {
    return this.api.post<CrmCsatResponse>(this.url(`/tickets/${encodeURIComponent(id)}/csat/send`), body);
  }

  submitCsatResponse(csatId: string, body: Record<string, unknown>): Observable<ApiResponse<CrmCsatResponse>> {
    return this.api.post<CrmCsatResponse>(this.url(`/csat/${encodeURIComponent(csatId)}/responses`), body);
  }

  listCsatResponses(query: Record<string, CrmQueryValue>): Observable<ApiResponse<PagedData<CrmCsatResponse>>> {
    return this.paged<CrmCsatResponse>('/csat/responses', query);
  }

  /* ------------------------------ Reports (M) ----------------------------- */

  report(code: string, query: Record<string, CrmQueryValue>): Observable<ApiResponse<CrmReportResult>> {
    return this.api.get<CrmReportResult>(`${this.url(`/reports/${encodeURIComponent(code)}`)}${buildCrmQuery(query)}`);
  }

  exportReport(body: Record<string, unknown>): Observable<ApiResponse<CrmExportResult>> {
    return this.api.post<CrmExportResult>(this.url('/reports/export'), body);
  }

  /* ------------------------ Settings & Forms (N) -------------------------- */

  getSettings(): Observable<ApiResponse<CrmTenantSettings>> {
    return this.api.get<CrmTenantSettings>(this.url('/settings'));
  }

  updateSettings(body: Record<string, unknown>): Observable<ApiResponse<CrmTenantSettings>> {
    return this.api.put<CrmTenantSettings>(this.url('/settings'), body);
  }

  listAssignmentRules(): Observable<ApiResponse<ListData<CrmLeadAssignmentRule>>> {
    return this.api.get<ListData<CrmLeadAssignmentRule>>(this.url('/settings/lead-assignment-rules'));
  }

  createAssignmentRule(body: Record<string, unknown>): Observable<ApiResponse<CrmLeadAssignmentRule>> {
    return this.api.post<CrmLeadAssignmentRule>(this.url('/settings/lead-assignment-rules'), body);
  }

  updateAssignmentRule(id: string, body: Record<string, unknown>): Observable<ApiResponse<CrmLeadAssignmentRule>> {
    return this.api.put<CrmLeadAssignmentRule>(
      this.url(`/settings/lead-assignment-rules/${encodeURIComponent(id)}`),
      body,
    );
  }

  deleteAssignmentRule(id: string): Observable<ApiResponse<unknown>> {
    return this.api.delete<unknown>(this.url(`/settings/lead-assignment-rules/${encodeURIComponent(id)}`));
  }

  listDuplicateRules(): Observable<ApiResponse<ListData<CrmDuplicateRule>>> {
    return this.api.get<ListData<CrmDuplicateRule>>(this.url('/settings/duplicate-rules'));
  }

  createDuplicateRule(body: Record<string, unknown>): Observable<ApiResponse<CrmDuplicateRule>> {
    return this.api.post<CrmDuplicateRule>(this.url('/settings/duplicate-rules'), body);
  }

  updateDuplicateRule(id: string, body: Record<string, unknown>): Observable<ApiResponse<CrmDuplicateRule>> {
    return this.api.put<CrmDuplicateRule>(this.url(`/settings/duplicate-rules/${encodeURIComponent(id)}`), body);
  }

  listSlaPolicies(): Observable<ApiResponse<ListData<CrmSlaPolicy>>> {
    return this.api.get<ListData<CrmSlaPolicy>>(this.url('/settings/sla-policies'));
  }

  createSlaPolicy(body: Record<string, unknown>): Observable<ApiResponse<CrmSlaPolicy>> {
    return this.api.post<CrmSlaPolicy>(this.url('/settings/sla-policies'), body);
  }

  updateSlaPolicy(id: string, body: Record<string, unknown>): Observable<ApiResponse<CrmSlaPolicy>> {
    return this.api.put<CrmSlaPolicy>(this.url(`/settings/sla-policies/${encodeURIComponent(id)}`), body);
  }

  deleteSlaPolicy(id: string): Observable<ApiResponse<unknown>> {
    return this.api.delete<unknown>(this.url(`/settings/sla-policies/${encodeURIComponent(id)}`));
  }

  formSchema(entityType: string, branchId?: string): Observable<ApiResponse<CrmFormSchema>> {
    const normalized = normalizeCrmFormEntityType(entityType);
    return this.api.get<CrmFormSchema>(
      `${this.url(`/forms/${encodeURIComponent(normalized)}/schema`)}${buildCrmQuery({ branch_id: branchId })}`,
    );
  }

  formSnapshots(query: Record<string, CrmQueryValue>): Observable<ApiResponse<PagedData<CrmFormSnapshot>>> {
    return this.paged<CrmFormSnapshot>('/forms/snapshots', query);
  }

  /* ------------------------------ Audit (O) ------------------------------- */

  auditApprovals(query: Record<string, CrmQueryValue>): Observable<ApiResponse<PagedData<CrmApprovalHistory>>> {
    return this.paged<CrmApprovalHistory>('/audit/approvals', query);
  }

  auditFieldDiffs(query: Record<string, CrmQueryValue>): Observable<ApiResponse<PagedData<CrmFieldDiff>>> {
    return this.paged<CrmFieldDiff>('/audit/field-diffs', query);
  }

  auditLineage(entityType: string, entityId: string): Observable<ApiResponse<CrmLineageGraph>> {
    return this.api.get<CrmLineageGraph>(
      `${this.url('/audit/lineage')}${buildCrmQuery({ entity_type: entityType, entity_id: entityId })}`,
    );
  }

  auditBundle(entityType: string, entityId: string): Observable<ApiResponse<CrmAuditBundle>> {
    return this.api.get<CrmAuditBundle>(
      this.url(`/audit/entities/${encodeURIComponent(entityType)}/${encodeURIComponent(entityId)}`),
    );
  }

  exportAudit(body: Record<string, unknown>): Observable<ApiResponse<CrmExportResult>> {
    return this.api.post<CrmExportResult>(this.url('/audit/export'), body);
  }

  /* ----------------------- Documents & Emails (P) ------------------------- */

  renderDocument(body: Record<string, unknown>): Observable<ApiResponse<CrmDocumentRenderResult>> {
    return this.api.post<CrmDocumentRenderResult>(this.url('/documents/render'), body);
  }

  sendDocumentEmail(body: Record<string, unknown>): Observable<ApiResponse<CrmEmailSendResult>> {
    return this.api.post<CrmEmailSendResult>(this.url('/documents/email'), body);
  }

  listDocuments(query: Record<string, CrmQueryValue>): Observable<ApiResponse<PagedData<CrmDocumentLink>>> {
    return this.paged<CrmDocumentLink>('/documents', query);
  }

  getDocument(id: string): Observable<ApiResponse<CrmDocumentLink>> {
    return this.api.get<CrmDocumentLink>(this.url(`/documents/${encodeURIComponent(id)}`));
  }

  documentDownloadUrl(id: string): Observable<ApiResponse<CrmSignedUrl>> {
    return this.api.post<CrmSignedUrl>(this.url(`/documents/${encodeURIComponent(id)}/download-url`), {});
  }

  listEmails(query: Record<string, CrmQueryValue>): Observable<ApiResponse<PagedData<CrmEmailLog>>> {
    return this.paged<CrmEmailLog>('/emails', query);
  }

  getEmail(id: string): Observable<ApiResponse<CrmEmailLog>> {
    return this.api.get<CrmEmailLog>(this.url(`/emails/${encodeURIComponent(id)}`));
  }

  resendEmail(id: string, body: Record<string, unknown>): Observable<ApiResponse<CrmEmailSendResult>> {
    return this.api.post<CrmEmailSendResult>(this.url(`/emails/${encodeURIComponent(id)}/resend`), body);
  }
}
