/** CRM wire models (snake_case, mirroring DES-API-S14-001 §2 DTOs). */

export interface CrmOptionItem {
  id: string;
  code: string;
  name: string;
  inactive?: boolean;
}

export interface CrmPipelineStage {
  id: string;
  code?: string;
  name?: string;
  stage_name?: string;
  sort_order?: number;
  win_probability?: number | string | null;
  probability?: number | string | null;
  stage_type?: string;
  is_active?: boolean;
}

export interface CrmPipeline {
  id: string;
  code?: string;
  name?: string;
  is_default?: boolean;
  is_active?: boolean;
  stages?: CrmPipelineStage[];
}

export interface CrmContextEmployee {
  id: string;
  code?: string;
  name?: string;
  branch_id?: string | null;
  team_id?: string | null;
}

export interface CrmContextDto {
  branches?: unknown[];
  branch_options?: unknown[];
  /** Gap 808↔810 (a): active employees within the caller data scope. */
  employees?: CrmContextEmployee[] | unknown[];
  employee_options?: unknown[];
  owners?: unknown[];
  owner_options?: unknown[];
  /** Gap 808↔810 (a): pipelines now carry their `stages` array. */
  pipelines?: CrmPipeline[] | unknown[];
  pipeline_options?: unknown[];
  default_branch_id?: string | null;
  default_pipeline_id?: string | null;
  default_price_list_id?: string | null;
  branch_id?: string | null;
  pipeline_id?: string | null;
  price_list_id?: string | null;
  user_id?: string | null;
  data_scope?: string | null;
  permissions?: string[];
  roles?: string[];
}

export interface CrmOverviewDto {
  generated_at?: string;
  lead_counts?: Record<string, unknown> | number;
  open_opportunity_count?: number;
  weighted_pipeline_amount?: string | number;
  pending_orders?: number;
  ar_due_amount?: string | number;
  tickets_sla?: number;
  my_tasks?: Record<string, unknown> | unknown[];
  count?: number;
  // Tolerant aliases (older payload shapes).
  leads?: Record<string, unknown> | number;
  opportunities?: Record<string, unknown> | number;
  orders?: Record<string, unknown> | number;
  receivables?: Record<string, unknown> | number;
  tickets?: Record<string, unknown> | number;
  lead_count?: number;
  new_lead_count?: number;
  overdue_lead_count?: number;
  weighted_opportunity_amount?: string | number;
  pending_order_count?: number;
  ar_overdue_amount?: string | number;
  ticket_sla_breach_count?: number;
  my_task_count?: number;
  tasks?: unknown[];
}

export interface CrmReferralFields {
  referrer_type?: string | null;
  referrer_employee_id?: string | null;
  referrer_account_id?: string | null;
  referrer_name?: string | null;
  referrer_phone?: string | null;
  referrer_note?: string | null;
  referrer_display?: string | null;
  referrer_inactive?: boolean | null;
  referrer_active?: boolean | null;
  referrer_status?: string | null;
}

export interface CrmLead extends CrmReferralFields {
  id: string;
  lead_code?: string;
  name?: string;
  company_name?: string;
  phone?: string;
  phone_normalized?: string;
  email?: string;
  tax_code?: string;
  source_code?: string;
  owner_employee_id?: string | null;
  owner_display?: string | null;
  branch_id?: string | null;
  branch_display?: string | null;
  status?: string;
  sla_deadline_at?: string | null;
  converted_account_id?: string | null;
  converted_contact_id?: string | null;
  converted_opportunity_id?: string | null;
  converted_at?: string | null;
  lost_reason_code?: string | null;
  archived_at?: string | null;
  created_at?: string;
  updated_at?: string;
  custom_fields_data?: Record<string, unknown> | null;
  form_version?: string | null;
}

export interface CrmAccount extends CrmReferralFields {
  id: string;
  account_code?: string;
  name?: string;
  customer_type?: string;
  parent_account_id?: string | null;
  parent_display?: string | null;
  tax_code?: string;
  phone?: string;
  email?: string;
  tier?: string | null;
  payment_term_code?: string | null;
  credit_limit?: string | number | null;
  credit_limit_unlimited?: boolean | null;
  credit_limit_pending?: string | number | null;
  currency_code?: string | null;
  price_list_id?: string | null;
  owner_employee_id?: string | null;
  owner_display?: string | null;
  branch_id?: string | null;
  branch_name?: string | null;
  branch_display?: string | null;
  team_id?: string | null;
  status?: string;
  blacklist_reason?: string | null;
  merged_into_account_id?: string | null;
  merged_into_display?: string | null;
  archived_at?: string | null;
  created_at?: string;
  updated_at?: string;
  custom_fields_data?: Record<string, unknown> | null;
  form_version?: string | null;
}

export interface CrmContact {
  id: string;
  account_id?: string;
  full_name?: string;
  title?: string | null;
  phone?: string | null;
  email?: string | null;
  role?: string | null;
  is_active?: boolean;
  created_at?: string;
}

export interface CrmOrdersSummary {
  total_orders?: number | null;
  total_amount?: string | number | null;
  pending_count?: number | null;
}

export interface CrmTicketsSummary {
  total_tickets?: number | null;
  open_tickets?: number | null;
}

export interface CrmCustomer360Overview {
  profile?: CrmAccount;
  account?: CrmAccount;
  contacts?: CrmContact[] | { items?: CrmContact[] };
  open_opportunities?: CrmOpportunity[] | number;
  opportunities?: unknown[] | number;
  orders_summary?: CrmOrdersSummary & Record<string, unknown>;
  orders?: unknown[] | number | Record<string, unknown>;
  ar_summary?: CrmReceivableSummary;
  receivable?: Record<string, unknown>;
  receivable_summary?: Record<string, unknown>;
  tickets_summary?: CrmTicketsSummary & Record<string, unknown>;
  tickets?: unknown[] | number | Record<string, unknown>;
  recent_activities?: CrmActivity[];
  activities?: unknown[];
  [key: string]: unknown;
}

export interface CrmOpportunity {
  id: string;
  opportunity_code?: string;
  name?: string;
  account_id?: string;
  account_display?: string | null;
  pipeline_id?: string;
  stage_id?: string;
  stage_name?: string | null;
  expected_amount?: string | number | null;
  currency_code?: string | null;
  probability?: string | number | null;
  weighted_amount?: string | number | null;
  expected_close_date?: string | null;
  status?: string;
  lost_reason_code?: string | null;
  owner_employee_id?: string | null;
  owner_display?: string | null;
  branch_id?: string | null;
  branch_display?: string | null;
  custom_fields_data?: Record<string, unknown> | null;
  form_version?: string | null;
  created_at?: string;
  updated_at?: string;
}

export interface CrmOpportunityBoardStage {
  id?: string;
  stage_id?: string;
  stage_code?: string;
  code?: string;
  name?: string;
  stage_name?: string;
  stage_type?: string;
  sort_order?: number;
  win_probability?: number | string | null;
  probability?: number | string | null;
  items?: CrmOpportunity[];
  opportunities?: CrmOpportunity[];
  total_items?: number;
  has_more?: boolean;
  total_expected_amount?: string | number | null;
  total_weighted_amount?: string | number | null;
  page?: number;
}

export interface CrmOpportunityBoard {
  pipeline_id?: string;
  pipeline_code?: string;
  pipeline_name?: string;
  stages?: CrmOpportunityBoardStage[];
  items?: CrmOpportunity[];
  total_items?: number;
}

export interface CrmQuotationLine {
  id?: string;
  line_no?: number;
  lineNo?: number;
  sku_id?: string | null;
  sku_code?: string | null;
  sku_name?: string | null;
  description?: string | null;
  uom_code?: string | null;
  uom_id?: string | null;
  uom_name?: string | null;
  qty?: string | number | null;
  quantity?: string | number | null;
  unit_price?: string | number | null;
  discount_pct?: string | number | null;
  discount_percent?: string | number | null;
  tax_rate?: string | number | null;
  line_subtotal?: string | number | null;
  line_total?: string | number | null;
  available_qty?: string | number | null;
}

export interface CrmQuotationVersion {
  id: string;
  version_no?: number;
  version?: number;
  status?: string;
  is_current?: boolean;
  subtotal?: string | number | null;
  discount_total?: string | number | null;
  tax_total?: string | number | null;
  grand_total?: string | number | null;
  currency_code?: string | null;
  valid_until?: string | null;
  revision_reason?: string | null;
  approved_at?: string | null;
  approved_by?: string | null;
  created_at?: string;
}

export interface CrmQuotation {
  id: string;
  quotation_no?: string;
  account_id?: string;
  account_display?: string | null;
  opportunity_id?: string | null;
  opportunity_display?: string | null;
  contact_id?: string | null;
  status?: string;
  current_version_id?: string | null;
  currency_code?: string | null;
  grand_total?: string | number | null;
  subtotal?: string | number | null;
  discount_total?: string | number | null;
  tax_total?: string | number | null;
  valid_until?: string | null;
  owner_employee_id?: string | null;
  owner_display?: string | null;
  branch_id?: string | null;
  price_list_id?: string | null;
  source_type?: string | null;
  note?: string | null;
  versions?: CrmQuotationVersion[];
  lines?: CrmQuotationLine[];
  approval_task_id?: string | null;
  pending_task_id?: string | null;
  task_id?: string | null;
  custom_fields_data?: Record<string, unknown> | null;
  form_version?: string | null;
  created_at?: string;
  updated_at?: string;
}

export interface CrmPriceList {
  id: string;
  code?: string;
  name?: string;
  applies_to?: string | null;
  customer_id?: string | null;
  customer_display?: string | null;
  tier?: string | null;
  branch_id?: string | null;
  branch_display?: string | null;
  currency_code?: string | null;
  valid_from?: string | null;
  valid_to?: string | null;
  priority?: number | null;
  is_active?: boolean;
  items_count?: number | null;
  created_at?: string;
  updated_at?: string;
}

export interface CrmPriceListItem {
  id?: string;
  price_list_id?: string;
  sku_id?: string;
  sku_code?: string | null;
  sku_name?: string | null;
  uom_code?: string | null;
  uom_id?: string | null;
  unit_price?: string | number | null;
  min_qty?: string | number | null;
  discount_pct?: string | number | null;
  created_at?: string;
  updated_at?: string;
}

export interface CrmActivity {
  id: string;
  entity_type?: string | null;
  entity_id?: string | null;
  /** Gap 808↔810 (e): human-readable related record (name + code). */
  entity_display?: string | null;
  entity_code?: string | null;
  activity_type?: string;
  subject?: string | null;
  content?: string | null;
  happened_at?: string;
  owner_employee_id?: string | null;
  owner_display?: string | null;
  branch_id?: string | null;
  created_at?: string;
}

export interface CrmTask {
  id: string;
  entity_type?: string | null;
  entity_id?: string | null;
  entity_display?: string | null;
  title?: string | null;
  name?: string | null;
  subject?: string | null;
  description?: string | null;
  due_at?: string | null;
  assignee_employee_id?: string | null;
  assignee_display?: string | null;
  status?: string;
  priority?: string;
  completed_at?: string | null;
  created_at?: string;
  updated_at?: string;
}

export interface CrmReceivableAgingBucket {
  bucket?: string;
  /** `AgingBucketAmountDto` serialises the bucket name under `buckets`. */
  buckets?: string;
  amount?: string | number | null;
  count?: number | null;
}

export interface CrmReceivableSummary {
  account_id?: string;
  currency_code?: string | null;
  open_amount?: string | number | null;
  overdue_count?: number | null;
  overdue_amount?: string | number | null;
  total_debit?: string | number | null;
  total_credit?: string | number | null;
  balance?: string | number | null;
  aging_buckets?: CrmReceivableAgingBucket[];
  open?: string | number | null;
  buckets?: Record<string, unknown> | unknown[];
  current?: string | number | null;
  days_1_30?: string | number | null;
  days_31_60?: string | number | null;
  days_61_90?: string | number | null;
  over_90?: string | number | null;
  [key: string]: unknown;
}

export interface CrmReceivableLedgerEntry {
  id: string;
  entry_type?: string;
  entry_date?: string;
  due_date?: string | null;
  debit_amount?: string | number | null;
  credit_amount?: string | number | null;
  currency_code?: string | null;
  order_id?: string | null;
  rma_id?: string | null;
  receipt_id?: string | null;
  source_type?: string | null;
  source_id?: string | null;
  description?: string | null;
  created_at?: string;
}

export interface CrmOrderSummary {
  id: string;
  order_no?: string;
  status?: string;
  confirmation_mode?: string | null;
  currency_code?: string | null;
  grand_total?: string | number | null;
  delivered_amount?: string | number | null;
  expected_delivery_date?: string | null;
  confirmed_at?: string | null;
  created_at?: string;
}

export interface CrmTicketSummary {
  id: string;
  ticket_code?: string;
  subject?: string;
  priority?: string;
  status?: string;
  sla_state?: string;
  assignee_employee_id?: string | null;
  assignee_display?: string | null;
  first_response_due_at?: string | null;
  resolution_due_at?: string | null;
  created_at?: string;
}

export interface CrmLeadConversionResult {
  lead_id?: string;
  account_id?: string;
  contact_id?: string;
  opportunity_id?: string;
  mode?: string;
  converted_at?: string;
}

export interface CrmListResult<T> {
  items: T[];
  page: number;
  size: number;
  total_items: number;
  total_pages: number;
}

/* --------------------------- Sales Orders (G) --------------------------- */

export interface CrmSalesOrderLine {
  id?: string;
  order_id?: string;
  line_no?: number;
  sku_id?: string | null;
  sku_code?: string | null;
  sku_name?: string | null;
  description?: string | null;
  uom_code?: string | null;
  qty?: string | number | null;
  delivered_qty?: string | number | null;
  closed_remaining_qty?: string | number | null;
  reserved_qty?: string | number | null;
  unit_price?: string | number | null;
  discount_pct?: string | number | null;
  discount_amount?: string | number | null;
  tax_rate?: string | number | null;
  line_subtotal?: string | number | null;
  line_total?: string | number | null;
  custom_fields_data?: Record<string, unknown> | null;
  form_version?: string | null;
}

export interface CrmSalesOrder {
  id: string;
  order_no?: string;
  account_id?: string | null;
  account_display?: string | null;
  opportunity_id?: string | null;
  quotation_id?: string | null;
  contract_id?: string | null;
  price_list_id?: string | null;
  status?: string;
  confirmation_mode?: string | null;
  currency_code?: string | null;
  subtotal?: string | number | null;
  discount_total?: string | number | null;
  tax_total?: string | number | null;
  grand_total?: string | number | null;
  delivered_amount?: string | number | null;
  owner_employee_id?: string | null;
  owner_display?: string | null;
  branch_id?: string | null;
  branch_display?: string | null;
  source_type?: string | null;
  expected_delivery_date?: string | null;
  confirmed_at?: string | null;
  cancelled_at?: string | null;
  close_remaining_reason?: string | null;
  lines?: CrmSalesOrderLine[];
  custom_fields_data?: Record<string, unknown> | null;
  form_version?: string | null;
  approval_task_id?: string | null;
  created_at?: string;
  updated_at?: string;
}

export interface CrmCreditCheckResult {
  account_id?: string | null;
  credit_limit?: string | number | null;
  credit_limit_unlimited?: boolean | null;
  open_receivable?: string | number | null;
  pending_exposure?: string | number | null;
  remaining_credit?: string | number | null;
  required?: string | number | null;
  allowed?: boolean | null;
  override_needed?: boolean | null;
  currency_code?: string | null;
  as_of?: string | null;
}

export interface CrmDeliveryProgress {
  id?: string;
  voucher_id?: string | null;
  voucher_no?: string | null;
  voucher_date?: string | null;
  delivery_date?: string | null;
  date?: string | null;
  sku_code?: string | null;
  sku_name?: string | null;
  line_no?: number | null;
  qty?: string | number | null;
  quantity?: string | number | null;
  status?: string | null;
  created_at?: string;
}

export interface CrmReservationRef {
  id?: string;
  reservation_id?: string | null;
  order_id?: string | null;
  warehouse_id?: string | null;
  warehouse_display?: string | null;
  sku_code?: string | null;
  sku_name?: string | null;
  qty?: string | number | null;
  quantity?: string | number | null;
  status?: string | null;
  created_at?: string;
}

/* ---------------------------- Contracts (H) ----------------------------- */

export interface CrmContract {
  id: string;
  contract_no?: string;
  account_id?: string | null;
  account_display?: string | null;
  title?: string | null;
  status?: string;
  signed_date?: string | null;
  start_date?: string | null;
  end_date?: string | null;
  contract_value?: string | number | null;
  currency_code?: string | null;
  owner_employee_id?: string | null;
  owner_display?: string | null;
  branch_id?: string | null;
  branch_display?: string | null;
  renewal_notice_days?: number | null;
  custom_fields_data?: Record<string, unknown> | null;
  form_version?: string | null;
  approval_task_id?: string | null;
  created_at?: string;
  updated_at?: string;
}

export interface CrmPaymentMilestone {
  id: string;
  contract_id?: string | null;
  sales_order_id?: string | null;
  milestone_no?: number | null;
  name?: string | null;
  due_date?: string | null;
  amount?: string | number | null;
  paid_amount?: string | number | null;
  status?: string | null;
  created_at?: string;
  updated_at?: string;
}

/* ----------------------- Receivables / Payments (I) --------------------- */

export interface CrmPaymentAllocation {
  id?: string;
  receipt_id?: string;
  account_id?: string;
  order_id?: string | null;
  order_display?: string | null;
  milestone_id?: string | null;
  milestone_display?: string | null;
  amount?: string | number | null;
  allocation_type?: string | null;
  created_at?: string;
}

export interface CrmPaymentReceipt {
  id: string;
  receipt_no?: string;
  account_id?: string | null;
  account_display?: string | null;
  receipt_date?: string | null;
  amount?: string | number | null;
  currency_code?: string | null;
  payment_method?: string | null;
  bank_reference?: string | null;
  status?: string | null;
  note?: string | null;
  allocations?: CrmPaymentAllocation[];
  created_at?: string;
  updated_at?: string;
}

export interface CrmAgingBucketAmount {
  bucket?: string;
  amount?: string | number | null;
  count?: number | null;
}

export interface CrmAgingSummary {
  as_of?: string | null;
  branch_id?: string | null;
  currency_code?: string | null;
  buckets?: CrmAgingBucketAmount[];
  total_outstanding?: string | number | null;
  total_overdue?: string | number | null;
  total_customers?: number | null;
  total_amount?: string | number | null;
  overdue_amount?: string | number | null;
  overdue_count?: number | null;
  [key: string]: unknown;
}

export interface CrmCustomerAgingRow {
  account_id?: string;
  account_code?: string | null;
  account_display?: string | null;
  account_name?: string | null;
  currency_code?: string | null;
  as_of?: string | null;
  current?: string | number | null;
  days_1_30?: string | number | null;
  days_31_60?: string | number | null;
  days_61_90?: string | number | null;
  over_90?: string | number | null;
  total_outstanding?: string | number | null;
  overdue_amount?: string | number | null;
  open_amount?: string | number | null;
  buckets?: CrmAgingBucketAmount[];
  [key: string]: unknown;
}

export interface CrmExportResult {
  download_url?: string | null;
  row_count?: number | null;
  format?: string | null;
  generated_at?: string | null;
}

/* ---------------------------- Sales Returns (J) ------------------------- */

export interface CrmSalesReturnLine {
  id?: string;
  rma_id?: string;
  order_line_id?: string | null;
  line_no?: number;
  sku_id?: string | null;
  sku_code?: string | null;
  sku_name?: string | null;
  description?: string | null;
  uom_code?: string | null;
  qty?: string | number | null;
  unit_price?: string | number | null;
  accepted_amount?: string | number | null;
  restocking_fee?: string | number | null;
  condition?: string | null;
  lot_id?: string | null;
  serial_nos?: unknown;
}

export interface CrmSalesReturn {
  id: string;
  rma_no?: string;
  order_id?: string | null;
  order_no?: string | null;
  order_display?: string | null;
  account_id?: string | null;
  account_display?: string | null;
  status?: string;
  method?: string | null;
  reason_code?: string | null;
  reason_note?: string | null;
  restocking_fee?: string | number | null;
  accepted_return_amount?: string | number | null;
  currency_code?: string | null;
  inventory_voucher_id?: string | null;
  inventory_voucher_no?: string | null;
  stock_received_at?: string | null;
  exchange_order_id?: string | null;
  lines?: CrmSalesReturnLine[];
  custom_fields_data?: Record<string, unknown> | null;
  form_version?: string | null;
  approval_task_id?: string | null;
  created_at?: string;
  updated_at?: string;
}

export interface CrmReturnSettlement {
  id?: string;
  rma_id?: string;
  method?: string | null;
  amount?: string | number | null;
  status?: string | null;
  currency_code?: string | null;
  ledger_entry_id?: string | null;
  exchange_order_id?: string | null;
  settled_at?: string | null;
  created_at?: string;
}

/* ------------------------- Tickets / SLA / CSAT (K) --------------------- */

export interface CrmTicket {
  id: string;
  ticket_code?: string;
  account_id?: string | null;
  account_display?: string | null;
  order_id?: string | null;
  order_no?: string | null;
  contact_id?: string | null;
  serial_no?: string | null;
  subject?: string | null;
  description?: string | null;
  priority?: string;
  status?: string;
  category_code?: string | null;
  assignee_employee_id?: string | null;
  assignee_display?: string | null;
  sla_policy_id?: string | null;
  sla_state?: string | null;
  first_response_due_at?: string | null;
  resolution_due_at?: string | null;
  paused_total_seconds?: number | null;
  closed_at?: string | null;
  resolution_note?: string | null;
  custom_fields_data?: Record<string, unknown> | null;
  form_version?: string | null;
  created_at?: string;
  updated_at?: string;
}

export interface CrmTicketSlaEvent {
  id?: string;
  ticket_id?: string;
  event_type?: string | null;
  happened_at?: string | null;
  occurred_at?: string | null;
  due_at?: string | null;
  note?: string | null;
  detail?: unknown;
  actor_id?: string | null;
  created_at?: string;
}

export interface CrmCsatResponse {
  id?: string;
  ticket_id?: string | null;
  account_id?: string | null;
  status?: string | null;
  channel?: string | null;
  score?: number | null;
  comment?: string | null;
  sent_at?: string | null;
  responded_at?: string | null;
  expires_at?: string | null;
  created_at?: string;
}

/* ------------------------------ Audit (O) ------------------------------- */

export interface CrmApprovalHistory {
  id?: string;
  entity_type?: string | null;
  entity_id?: string | null;
  workflow_instance_id?: string | null;
  step_no?: number | null;
  decision?: string | null;
  actor_id?: string | null;
  actor_role?: string | null;
  comment?: string | null;
  decided_at?: string | null;
  source_event_id?: string | null;
}

export interface CrmFieldDiff {
  id?: string;
  entity_type?: string | null;
  entity_id?: string | null;
  field_name?: string | null;
  old_value?: unknown;
  new_value?: unknown;
  reason?: string | null;
  changed_by?: string | null;
  changed_at?: string | null;
  workflow_instance_id?: string | null;
  source_event_id?: string | null;
}

export interface CrmLineageNode {
  type?: string | null;
  id?: string | null;
  code?: string | null;
  name?: string | null;
}

export interface CrmLineageEdge {
  from_type?: string | null;
  from_id?: string | null;
  to_type?: string | null;
  to_id?: string | null;
  relation?: string | null;
  created_at?: string | null;
}

export interface CrmLineageGraph {
  nodes?: CrmLineageNode[];
  edges?: CrmLineageEdge[];
}

export interface CrmAuditBundle {
  entity_type?: string | null;
  entity_id?: string | null;
  approval_history?: CrmApprovalHistory[];
  field_diffs?: CrmFieldDiff[];
  lineage?: CrmLineageGraph | null;
  ledger_refs?: CrmReceivableLedgerEntry[];
}

/* --------------------------- Settings / Forms (N) ----------------------- */

export interface CrmTenantSettings {
  settings_id?: string | null;
  lead_layer_enabled?: boolean | null;
  discount_approval_threshold_pct?: string | number | null;
  discount_approval_threshold_amount?: string | number | null;
  preorder_backorder_enabled?: boolean | null;
  csat_enabled?: boolean | null;
  credit_override_enabled?: boolean | null;
  lead_sla_hours?: number | null;
  sla_work_hours?: unknown;
  workflow_definition_map?: unknown;
  currency_code?: string | null;
  timezone?: string | null;
  settings_version?: number | null;
  created_at?: string;
  updated_at?: string;
}

export interface CrmLeadAssignmentRule {
  id: string;
  branch_id?: string | null;
  branch_display?: string | null;
  team_id?: string | null;
  team_display?: string | null;
  source_code?: string | null;
  strategy?: string | null;
  target_employee_ids?: string[];
  next_pointer?: number | null;
  priority?: number | null;
  sla_first_contact_hours?: number | null;
  auto_reclaim?: boolean | null;
  is_active?: boolean | null;
  created_at?: string;
  updated_at?: string;
}

export interface CrmDuplicateRule {
  id: string;
  field_code?: string | null;
  mode?: string | null;
  applies_to?: string | null;
  is_active?: boolean | null;
  created_at?: string;
  updated_at?: string;
}

export interface CrmSlaPolicy {
  id: string;
  code?: string | null;
  name?: string | null;
  priority?: string | null;
  first_response_hours?: string | number | null;
  resolution_hours?: string | number | null;
  work_hours?: unknown;
  pause_on_waiting_customer?: boolean | null;
  warning_pct?: number | null;
  escalation_user_ids?: string[];
  is_active?: boolean | null;
  created_at?: string;
  updated_at?: string;
}

export interface CrmFormSchema {
  entity_type?: string | null;
  form_id?: string | null;
  form_version?: number | string | null;
  schema_json?: unknown;
  system_locked_fields?: string[];
  scope_level?: string | null;
}

export interface CrmFormSnapshot {
  id?: string;
  entity_type?: string | null;
  entity_id?: string | null;
  form_id?: string | null;
  form_version?: string | null;
  schema_json?: unknown;
  custom_fields_data?: Record<string, unknown> | null;
  system_locked_hash?: string | null;
  captured_at?: string | null;
  created_by?: string | null;
}

/* ----------------------- Documents / Emails (P) ------------------------- */

export interface CrmDocumentLink {
  id?: string;
  entity_type?: string | null;
  entity_id?: string | null;
  document_type?: string | null;
  template_id?: string | null;
  template_code?: string | null;
  format?: string | null;
  snapshot_id?: string | null;
  doctpl_snapshot_id?: string | null;
  document_code?: string | null;
  watermark_mode?: string | null;
  watermarked?: boolean | null;
  status?: string | null;
  issued_at?: string | null;
  created_at?: string;
}

export interface CrmEmailLog {
  id?: string;
  entity_type?: string | null;
  entity_id?: string | null;
  template_code?: string | null;
  doctpl_email_log_id?: string | null;
  doctpl_snapshot_id?: string | null;
  subject?: string | null;
  status?: string | null;
  recipient_count?: number | null;
  recipients?: string[];
  to?: string[];
  sent_at?: string | null;
  created_at?: string;
}

export interface CrmDocumentRenderResult {
  snapshot_id?: string | null;
  document_id?: string | null;
  id?: string | null;
  document_code?: string | null;
  document_type?: string | null;
  watermark_mode?: string | null;
  watermarked?: boolean | null;
  verify_token?: string | null;
  issued_at?: string | null;
  download_url?: string | null;
  format?: string | null;
  template_code?: string | null;
}

export interface CrmSignedUrl {
  url?: string | null;
  expires_at?: string | null;
}

export interface CrmEmailSendResult {
  email_log_id?: string | null;
  id?: string | null;
  status?: string | null;
  subject?: string | null;
  queued_at?: string | null;
}

export interface CrmReportResult {
  [key: string]: unknown;
}
