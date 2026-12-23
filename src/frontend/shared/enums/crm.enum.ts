/**
 * CRM module enums (DES-API-S14-001 §1.4).
 *
 * Mirrors 1-1 the Java enums under
 * `com.vn9melody.openerp.plugins.crm.enums` (values equal `name()`).
 * i18n label keys follow `enum.crm.<enum_snake>.<value_snake>`.
 */

export enum LeadStatus {
  NEW = 'NEW',
  CONTACTED = 'CONTACTED',
  QUALIFIED = 'QUALIFIED',
  UNQUALIFIED = 'UNQUALIFIED',
  CONVERTED = 'CONVERTED',
  RECLAIMED = 'RECLAIMED',
}

export enum ReferrerType {
  NONE = 'NONE',
  EMPLOYEE = 'EMPLOYEE',
  CUSTOMER = 'CUSTOMER',
  OTHER = 'OTHER',
}

export enum OpportunityStatus {
  OPEN = 'OPEN',
  WON = 'WON',
  LOST = 'LOST',
}

export enum PipelineStageType {
  OPEN = 'OPEN',
  WON = 'WON',
  LOST = 'LOST',
}

export enum QuotationStatus {
  DRAFT = 'DRAFT',
  PENDING_APPROVAL = 'PENDING_APPROVAL',
  APPROVED = 'APPROVED',
  SENT = 'SENT',
  ACCEPTED = 'ACCEPTED',
  REJECTED = 'REJECTED',
  EXPIRED = 'EXPIRED',
  SUPERSEDED = 'SUPERSEDED',
  CANCELLED = 'CANCELLED',
  CONVERTED = 'CONVERTED',
}

export enum SalesOrderStatus {
  DRAFT = 'DRAFT',
  PENDING_APPROVAL = 'PENDING_APPROVAL',
  APPROVED = 'APPROVED',
  CONFIRMED = 'CONFIRMED',
  CONFIRMED_BACKORDER = 'CONFIRMED_BACKORDER',
  PARTIAL_DELIVERED = 'PARTIAL_DELIVERED',
  DELIVERED = 'DELIVERED',
  CANCELLED = 'CANCELLED',
  CLOSED_REMAINING = 'CLOSED_REMAINING',
  CLOSED = 'CLOSED',
}

export enum ConfirmationMode {
  STOCK_RESERVED = 'STOCK_RESERVED',
  BACKORDER = 'BACKORDER',
}

export enum ContractStatus {
  DRAFT = 'DRAFT',
  PENDING_APPROVAL = 'PENDING_APPROVAL',
  ACTIVE = 'ACTIVE',
  EXPIRING_SOON = 'EXPIRING_SOON',
  EXPIRED = 'EXPIRED',
  TERMINATED = 'TERMINATED',
  REJECTED = 'REJECTED',
}

export enum MilestoneStatus {
  PLANNED = 'PLANNED',
  DUE = 'DUE',
  PARTIALLY_PAID = 'PARTIALLY_PAID',
  PAID = 'PAID',
  OVERDUE = 'OVERDUE',
  CANCELLED = 'CANCELLED',
}

export enum PaymentReceiptStatus {
  DRAFT = 'DRAFT',
  PENDING_APPROVAL = 'PENDING_APPROVAL',
  POSTED = 'POSTED',
  REVERSAL_PENDING = 'REVERSAL_PENDING',
  REVERSED = 'REVERSED',
  CANCELLED = 'CANCELLED',
}

export enum PaymentMethod {
  CASH = 'CASH',
  BANK_TRANSFER = 'BANK_TRANSFER',
  OTHER = 'OTHER',
}

export enum ReceivableEntryType {
  ORDER_DELIVERED = 'ORDER_DELIVERED',
  RETURN_CREDIT = 'RETURN_CREDIT',
  PAYMENT = 'PAYMENT',
  REVERSAL = 'REVERSAL',
  ADJUSTMENT = 'ADJUSTMENT',
  OPENING = 'OPENING',
}

export enum RmaStatus {
  DRAFT = 'DRAFT',
  PENDING_APPROVAL = 'PENDING_APPROVAL',
  REJECTED = 'REJECTED',
  APPROVED_WAIT_INVENTORY = 'APPROVED_WAIT_INVENTORY',
  STOCK_RECEIVED = 'STOCK_RECEIVED',
  COMPLETED = 'COMPLETED',
  CANCELLED = 'CANCELLED',
}

export enum RmaMethod {
  CREDIT_NOTE = 'CREDIT_NOTE',
  REFUND = 'REFUND',
  EXCHANGE = 'EXCHANGE',
}

export enum ReturnCondition {
  GOOD = 'GOOD',
  QUARANTINE = 'QUARANTINE',
}

export enum TicketPriority {
  LOW = 'LOW',
  MEDIUM = 'MEDIUM',
  HIGH = 'HIGH',
  URGENT = 'URGENT',
}

export enum TicketStatus {
  NEW = 'NEW',
  OPEN = 'OPEN',
  IN_PROGRESS = 'IN_PROGRESS',
  WAITING_CUSTOMER = 'WAITING_CUSTOMER',
  RESOLVED = 'RESOLVED',
  CLOSED = 'CLOSED',
  CANCELLED = 'CANCELLED',
}

export enum SlaState {
  ON_TRACK = 'ON_TRACK',
  WARNING = 'WARNING',
  BREACHED = 'BREACHED',
  PAUSED = 'PAUSED',
  CLOSED = 'CLOSED',
}

export enum SlaEventType {
  FIRST_RESPONSE_DUE_SET = 'FIRST_RESPONSE_DUE_SET',
  RESPONSE_LOG = 'RESPONSE_LOG',
  PAUSE = 'PAUSE',
  RESUME = 'RESUME',
  WARNING_75 = 'WARNING_75',
  BREACH_100 = 'BREACH_100',
  ESCALATE = 'ESCALATE',
  CLOSE = 'CLOSE',
  REOPEN = 'REOPEN',
}

export enum CsatStatus {
  PENDING = 'PENDING',
  SENT = 'SENT',
  RESPONDED = 'RESPONDED',
  EXPIRED = 'EXPIRED',
  CANCELLED = 'CANCELLED',
}

export enum CsatChannel {
  IN_APP = 'IN_APP',
  EMAIL = 'EMAIL',
  PUBLIC_FORM = 'PUBLIC_FORM',
  PHONE = 'PHONE',
}

export enum ActivityType {
  CALL = 'CALL',
  MEETING = 'MEETING',
  EMAIL = 'EMAIL',
  NOTE = 'NOTE',
  CHECK_IN = 'CHECK_IN',
  STATUS_CHANGE = 'STATUS_CHANGE',
  SYSTEM = 'SYSTEM',
  DIRECT_SALES = 'DIRECT_SALES',
}

export enum CrmEntityType {
  LEAD = 'LEAD',
  ACCOUNT = 'ACCOUNT',
  CONTACT = 'CONTACT',
  OPPORTUNITY = 'OPPORTUNITY',
  QUOTATION = 'QUOTATION',
  SALES_ORDER = 'SALES_ORDER',
  CONTRACT = 'CONTRACT',
  RMA = 'RMA',
  TICKET = 'TICKET',
}

export enum AgingBucket {
  CURRENT = 'CURRENT',
  DAYS_1_30 = 'DAYS_1_30',
  DAYS_31_60 = 'DAYS_31_60',
  DAYS_61_90 = 'DAYS_61_90',
  OVER_90 = 'OVER_90',
}

export enum AssignmentStrategy {
  ROUND_ROBIN = 'ROUND_ROBIN',
  TERRITORY = 'TERRITORY',
}

export enum DuplicateField {
  TAX_CODE = 'TAX_CODE',
  PHONE = 'PHONE',
  EMAIL = 'EMAIL',
}

export enum DuplicateMode {
  WARN = 'WARN',
  BLOCK = 'BLOCK',
}

export enum DuplicateScope {
  LEAD = 'LEAD',
  ACCOUNT = 'ACCOUNT',
  BOTH = 'BOTH',
}

export enum WatermarkMode {
  NONE = 'NONE',
  DRAFT_PENDING_APPROVAL = 'DRAFT_PENDING_APPROVAL',
}

export enum DocumentType {
  QUOTATION = 'QUOTATION',
  SALES_ORDER = 'SALES_ORDER',
  CONTRACT = 'CONTRACT',
  AR_STATEMENT = 'AR_STATEMENT',
  RMA = 'RMA',
  OTHER = 'OTHER',
}

export enum ApprovalDecision {
  SUBMIT = 'SUBMIT',
  APPROVE = 'APPROVE',
  REJECT = 'REJECT',
  REQUEST_CHANGES = 'REQUEST_CHANGES',
  DELEGATE = 'DELEGATE',
  ESCALATE = 'ESCALATE',
}

export enum LineageRelation {
  CONVERTED_TO = 'CONVERTED_TO',
  REVISED_FROM = 'REVISED_FROM',
  QUOTED_TO = 'QUOTED_TO',
  ORDERED_FROM = 'ORDERED_FROM',
  RESERVED_BY = 'RESERVED_BY',
  DELIVERED_BY = 'DELIVERED_BY',
  INVOICED_BY = 'INVOICED_BY',
  PAID_BY = 'PAID_BY',
  RETURNED_BY = 'RETURNED_BY',
  SETTLED_BY = 'SETTLED_BY',
  DOCUMENTED_BY = 'DOCUMENTED_BY',
  TICKET_FOR = 'TICKET_FOR',
  CSAT_FOR = 'CSAT_FOR',
}

/** CRM data scope (Java CRM `DataScope`; distinct from Core IAM `DataScope`). */
export enum CrmDataScope {
  OWN = 'OWN',
  TEAM = 'TEAM',
  BRANCH = 'BRANCH',
  ALL = 'ALL',
}

/** Contact role values (`crm_contacts.role`). */
export enum ContactRole {
  DECISION_MAKER = 'DECISION_MAKER',
  ACCOUNTING = 'ACCOUNTING',
  RECEIVER = 'RECEIVER',
  OTHER = 'OTHER',
}

/** Price list target (`crm_price_lists.applies_to`). */
export enum PriceListAppliesTo {
  CUSTOMER = 'CUSTOMER',
  TIER = 'TIER',
  BRANCH = 'BRANCH',
  STANDARD = 'STANDARD',
}

/** Quotation source type (`crm_quotations.source_type`). */
export enum QuotationSourceType {
  LEAD = 'LEAD',
  OPPORTUNITY = 'OPPORTUNITY',
  CUSTOMER = 'CUSTOMER',
}

/** Account status values (`crm_accounts.status`). */
export enum AccountStatus {
  ACTIVE = 'ACTIVE',
  INACTIVE = 'INACTIVE',
  BLACKLISTED = 'BLACKLISTED',
}

/** Account customer type (`crm_accounts.customer_type`). */
export enum CustomerType {
  B2B = 'B2B',
  B2C = 'B2C',
}

/** Task status values (`crm_tasks.status`, additive to the DES-API table). */
export enum TaskStatus {
  OPEN = 'OPEN',
  IN_PROGRESS = 'IN_PROGRESS',
  DONE = 'DONE',
  CANCELLED = 'CANCELLED',
}

/** Task priority values (`crm_tasks.priority`, additive to the DES-API table). */
export enum TaskPriority {
  LOW = 'LOW',
  MEDIUM = 'MEDIUM',
  HIGH = 'HIGH',
}

/** Lead SLA state filter values (DES-API §5.2). */
export enum LeadSlaState {
  ON_TRACK = 'ON_TRACK',
  WARNING = 'WARNING',
  BREACHED = 'BREACHED',
  RECLAIMED = 'RECLAIMED',
}

/** Payment allocation target (`crm_payment_allocations.allocation_type`). */
export enum PaymentAllocationType {
  ORDER = 'ORDER',
  MILESTONE = 'MILESTONE',
  ON_ACCOUNT = 'ON_ACCOUNT',
}

/** Return settlement status (`crm_return_settlements.status`). */
export enum ReturnSettlementStatus {
  POSTED = 'POSTED',
  REVERSED = 'REVERSED',
}

/** Document output formats (`crm_document_links.format`). */
export enum DocumentFormat {
  PDF = 'PDF',
  DOCX = 'DOCX',
  XLSX = 'XLSX',
  HTML = 'HTML',
}

/** Tabular export formats for AR aging / reports / audit (DES-API §5.9, §5.13). */
export enum ExportFormat {
  XLSX = 'XLSX',
  CSV = 'CSV',
}

/** CRM report tabs (DES-API §5.13). */
export enum ReportCode {
  LEAD_FUNNEL = 'lead-funnel',
  FORECAST = 'forecast',
  WIN_LOSS = 'win-loss',
  SALES_PERFORMANCE = 'sales-performance',
  RECEIVABLES_AGING = 'receivables-aging',
  CSAT = 'csat',
  TICKETS_SLA = 'tickets-sla',
}

/** Tenant settings sections (`?section=` on the settings screen). */
export enum SettingsSection {
  GENERAL = 'general',
  LEAD_ROUTING = 'lead-routing',
  DUPLICATE = 'duplicate',
  SLA = 'sla',
  WORKFLOW = 'workflow',
}

/** Audit drawer tabs (`?auditTab=`). */
export enum AuditTab {
  APPROVAL = 'approval',
  DIFF = 'diff',
  LINEAGE = 'lineage',
}

/** Account address type (`crm_account_addresses.address_type`). */
export enum AddressType {
  BILLING = 'BILLING',
  SHIPPING = 'SHIPPING',
  OTHER = 'OTHER',
}

/** Document/email log status (`crm_email_logs.status`). */
export enum EmailLogStatus {
  QUEUED = 'QUEUED',
  SENT = 'SENT',
  FAILED = 'FAILED',
  BOUNCED = 'BOUNCED',
}

/** Workflow link status (`crm_workflow_links.status`). */
export enum WorkflowLinkStatus {
  OPEN = 'OPEN',
  APPROVED = 'APPROVED',
  REJECTED = 'REJECTED',
  CANCELLED = 'CANCELLED',
  ESCALATED = 'ESCALATED',
}

/** i18n key for one enum value: `enum.crm.<enum_snake>.<value_snake>`. */
export function crmEnumKey(enumSnake: string, value: string | null | undefined): string {
  return `enum.crm.${enumSnake}.${String(value ?? '').toLowerCase()}`;
}
