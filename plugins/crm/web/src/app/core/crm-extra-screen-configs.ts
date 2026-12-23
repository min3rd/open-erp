import { SelectOption } from '@shared';
import {
  ConfirmationMode,
  ContractStatus,
  PriceListAppliesTo,
  RmaMethod,
  RmaStatus,
  SalesOrderStatus,
  SlaState,
  TicketPriority,
  TicketStatus,
} from '@shared/enums/crm.enum';
import { CrmColumn, CrmFilterDef, CrmTabDef } from './crm-list-config';
import { CrmFilterBinding } from './crm-working-context.service';
import { enumOptions } from './crm-screen-configs';
import { isIsoDateOnly } from '@shared';

export type CrmExtraScreenKey = 'price-lists' | 'orders' | 'contracts' | 'returns' | 'tickets';

const SAFE_TOKEN = /^[A-Za-z0-9_.:-]{1,64}$/;
const isToken = (value: string): boolean => SAFE_TOKEN.test(value);
const oneOf = (values: readonly string[]) => (value: string): boolean => values.includes(value);

const priceListAppliesOptions = enumOptions(Object.values(PriceListAppliesTo), 'price_list_applies_to');
const orderStatusOptions = enumOptions(Object.values(SalesOrderStatus), 'sales_order_status');
const confirmationModeOptions = enumOptions(Object.values(ConfirmationMode), 'confirmation_mode');
const contractStatusOptions = enumOptions(Object.values(ContractStatus), 'contract_status');
const rmaStatusOptions = enumOptions(Object.values(RmaStatus), 'rma_status');
const rmaMethodOptions = enumOptions(Object.values(RmaMethod), 'rma_method');
const ticketStatusOptions = enumOptions(Object.values(TicketStatus), 'ticket_status');
const ticketPriorityOptions = enumOptions(Object.values(TicketPriority), 'ticket_priority');
const slaStateOptions = enumOptions(Object.values(SlaState), 'sla_state');
const activeOptions: SelectOption[] = [
  { value: '', labelKey: 'COMMON_ALL' },
  { value: 'true', labelKey: 'crm.common.active' },
  { value: 'false', labelKey: 'crm.common.inactive' },
];

export interface CrmExtraScreenConfig {
  screenKey: CrmExtraScreenKey;
  rootId: string;
  headerPrefix: string;
  entityPrefix: string;
  titleKey: string;
  infoTooltipKey: string;
  createLabelKey: string;
  createPermission: string;
  primaryActionLabelKey: string;
  emptyKey: string;
  columns: CrmColumn[];
  filters: CrmFilterDef[];
  filterBindings: CrmFilterBinding[];
  useContextBranch: boolean;
  useContextPipeline: boolean;
  allowView: boolean;
  tabs: CrmTabDef[];
  tabValues: string[];
  sortAllowlist: string[];
  defaultSort: { field: string; direction: 'asc' | 'desc' };
  defaultSize: number;
  createDrawer: string;
  rowDrawer: string;
  entityType?: string;
}

const PRICE_LIST_COLUMNS: CrmColumn[] = [
  { key: 'code', labelKey: 'crm.price_list.table.col.code', cellType: 'code', sortable: true, width: '9rem' },
  { key: 'name', labelKey: 'crm.price_list.table.col.name' },
  { key: 'applies_to', labelKey: 'crm.price_list.table.col.applies_to', cellType: 'badge', enumPrefix: 'price_list_applies_to', width: '8rem' },
  { key: 'tier', labelKey: 'crm.price_list.table.col.tier', width: '6rem' },
  { key: 'currency_code', labelKey: 'crm.price_list.table.col.currency', width: '5rem' },
  { key: 'valid_from', labelKey: 'crm.price_list.table.col.valid_from', cellType: 'dateOnly', sortable: true, width: '7rem' },
  { key: 'valid_to', labelKey: 'crm.price_list.table.col.valid_to', cellType: 'dateOnly', width: '7rem' },
  { key: 'priority', labelKey: 'crm.price_list.table.col.priority', cellType: 'number', align: 'right', sortable: true, width: '5rem' },
  { key: 'is_active', labelKey: 'crm.price_list.table.col.active', cellType: 'bool', width: '6rem' },
  { key: 'created_at', labelKey: 'crm.price_list.table.col.created_at', cellType: 'date', width: '8rem' },
];

const ORDER_COLUMNS: CrmColumn[] = [
  { key: 'order_no', labelKey: 'crm.order.table.col.no', cellType: 'code', sortable: true, width: '8rem' },
  { key: 'account_display', labelKey: 'crm.order.table.col.account' },
  { key: 'status', labelKey: 'crm.order.table.col.status', cellType: 'badge', enumPrefix: 'sales_order_status', width: '9rem' },
  { key: 'confirmation_mode', labelKey: 'crm.order.table.col.confirmation_mode', cellType: 'enum', enumPrefix: 'confirmation_mode', width: '8rem' },
  { key: 'grand_total', labelKey: 'crm.order.table.col.grand_total', cellType: 'number', align: 'right', sortable: true, width: '8rem' },
  { key: 'delivered_amount', labelKey: 'crm.order.table.col.delivered_amount', cellType: 'number', align: 'right', width: '8rem' },
  { key: 'currency_code', labelKey: 'crm.order.table.col.currency', width: '5rem' },
  { key: 'expected_delivery_date', labelKey: 'crm.order.table.col.expected_delivery', cellType: 'dateOnly', sortable: true, width: '7rem' },
  { key: 'owner_display', labelKey: 'crm.order.table.col.owner' },
  { key: 'branch_display', labelKey: 'crm.order.table.col.branch', valueKeys: ['branch_name', 'branch_display'] },
  { key: 'created_at', labelKey: 'crm.order.table.col.created_at', cellType: 'date', sortable: true, width: '8rem' },
];

const CONTRACT_COLUMNS: CrmColumn[] = [
  { key: 'contract_no', labelKey: 'crm.contract.table.col.no', cellType: 'code', sortable: true, width: '8rem' },
  { key: 'account_display', labelKey: 'crm.contract.table.col.account' },
  { key: 'title', labelKey: 'crm.contract.table.col.title' },
  { key: 'status', labelKey: 'crm.contract.table.col.status', cellType: 'badge', enumPrefix: 'contract_status', width: '8rem' },
  { key: 'start_date', labelKey: 'crm.contract.table.col.start_date', cellType: 'dateOnly', width: '7rem' },
  { key: 'end_date', labelKey: 'crm.contract.table.col.end_date', cellType: 'dateOnly', sortable: true, width: '7rem' },
  { key: 'contract_value', labelKey: 'crm.contract.table.col.value', cellType: 'number', align: 'right', sortable: true, width: '8rem' },
  { key: 'currency_code', labelKey: 'crm.contract.table.col.currency', width: '5rem' },
  { key: 'owner_display', labelKey: 'crm.contract.table.col.owner' },
  { key: 'branch_display', labelKey: 'crm.contract.table.col.branch', valueKeys: ['branch_name', 'branch_display'] },
  { key: 'created_at', labelKey: 'crm.contract.table.col.created_at', cellType: 'date', width: '8rem' },
];

const RMA_COLUMNS: CrmColumn[] = [
  { key: 'rma_no', labelKey: 'crm.rma.table.col.no', cellType: 'code', sortable: true, width: '8rem' },
  { key: 'order_no', labelKey: 'crm.rma.table.col.order', valueKeys: ['order_no', 'order_display', 'order_code'] },
  { key: 'account_display', labelKey: 'crm.rma.table.col.account' },
  { key: 'status', labelKey: 'crm.rma.table.col.status', cellType: 'badge', enumPrefix: 'rma_status', sortable: true, width: '9rem' },
  { key: 'method', labelKey: 'crm.rma.table.col.method', cellType: 'enum', enumPrefix: 'rma_method', width: '8rem' },
  { key: 'restocking_fee', labelKey: 'crm.rma.table.col.restocking_fee', cellType: 'number', align: 'right', width: '7rem' },
  { key: 'accepted_return_amount', labelKey: 'crm.rma.table.col.accepted_amount', cellType: 'number', align: 'right', width: '8rem' },
  { key: 'currency_code', labelKey: 'crm.rma.table.col.currency', width: '5rem' },
  { key: 'created_at', labelKey: 'crm.rma.table.col.created_at', cellType: 'date', sortable: true, width: '8rem' },
];

const TICKET_COLUMNS: CrmColumn[] = [
  { key: 'ticket_code', labelKey: 'crm.ticket.table.col.code', cellType: 'code', sortable: true, width: '8rem' },
  { key: 'subject', labelKey: 'crm.ticket.table.col.subject' },
  { key: 'account_display', labelKey: 'crm.ticket.table.col.account' },
  { key: 'priority', labelKey: 'crm.ticket.table.col.priority', cellType: 'badge', enumPrefix: 'ticket_priority', sortable: true, width: '6rem' },
  { key: 'status', labelKey: 'crm.ticket.table.col.status', cellType: 'badge', enumPrefix: 'ticket_status', width: '8rem' },
  { key: 'sla_state', labelKey: 'crm.ticket.table.col.sla_state', cellType: 'badge', enumPrefix: 'sla_state', width: '7rem' },
  { key: 'assignee_display', labelKey: 'crm.ticket.table.col.assignee' },
  { key: 'resolution_due_at', labelKey: 'crm.ticket.table.col.resolution_due', cellType: 'date', sortable: true, width: '8rem' },
  { key: 'created_at', labelKey: 'crm.ticket.table.col.created_at', cellType: 'date', sortable: true, width: '8rem' },
];

export const CRM_EXTRA_SCREEN_CONFIGS: Record<CrmExtraScreenKey, CrmExtraScreenConfig> = {
  'price-lists': {
    screenKey: 'price-lists',
    rootId: 'crm-price-list-root',
    headerPrefix: 'crm-price-list',
    entityPrefix: 'crm-price-list',
    titleKey: 'crm.price_list.list.title',
    infoTooltipKey: 'crm.price_list.list.info',
    createLabelKey: 'crm.price_list.header.btn_create',
    createPermission: 'crm:price-list:manage',
    primaryActionLabelKey: 'COMMON_VIEW_DETAIL',
    emptyKey: 'crm.price_list.list.empty',
    columns: PRICE_LIST_COLUMNS,
    filters: [
      { key: 'q', type: 'text', labelKey: 'COMMON_SEARCH', placeholderKey: 'crm.common.search_placeholder', controlId: 'crm-price-list-filter-search' },
      { key: 'applies_to', type: 'select', labelKey: 'crm.price_list.filter.applies_to', options: priceListAppliesOptions, controlId: 'crm-price-list-filter-applies-to' },
      { key: 'active', type: 'select', labelKey: 'crm.price_list.filter.active', options: activeOptions, controlId: 'crm-price-list-filter-active' },
    ],
    filterBindings: [
      { urlKey: 'applies_to', contextKey: 'applies_to', validate: oneOf(Object.values(PriceListAppliesTo)) },
      { urlKey: 'active', contextKey: 'active', validate: oneOf(['true', 'false']) },
    ],
    useContextBranch: false,
    useContextPipeline: false,
    allowView: false,
    tabs: [],
    tabValues: [],
    sortAllowlist: ['priority', 'code', 'valid_from'],
    defaultSort: { field: 'priority', direction: 'asc' },
    defaultSize: 100,
    createDrawer: 'price-list',
    rowDrawer: 'price-list',
  },
  orders: {
    screenKey: 'orders',
    rootId: 'crm-order-list-root',
    headerPrefix: 'crm-order',
    entityPrefix: 'crm-order',
    titleKey: 'crm.order.list.title',
    infoTooltipKey: 'crm.order.list.info',
    createLabelKey: 'crm.order.header.btn_create',
    createPermission: 'crm:sales-order:manage',
    primaryActionLabelKey: 'COMMON_VIEW_DETAIL',
    emptyKey: 'crm.order.list.empty',
    columns: ORDER_COLUMNS,
    filters: [
      { key: 'q', type: 'text', labelKey: 'COMMON_SEARCH', placeholderKey: 'crm.common.search_placeholder', controlId: 'crm-order-filter-search' },
      { key: 'status', type: 'select', labelKey: 'crm.order.filter.status', options: orderStatusOptions, controlId: 'crm-order-filter-status' },
      { key: 'account', type: 'entity', labelKey: 'crm.order.filter.account', placeholderKey: 'crm.common.search_placeholder', controlId: 'crm-order-filter-account' },
      { key: 'confirmationMode', type: 'select', labelKey: 'crm.order.filter.confirmation_mode', options: confirmationModeOptions, controlId: 'crm-order-filter-confirmation-mode' },
      { key: 'owner', type: 'select', labelKey: 'crm.order.filter.owner', controlId: 'crm-order-filter-owner' },
      { key: 'branch', type: 'select', labelKey: 'crm.order.filter.branch', controlId: 'crm-order-filter-branch' },
    ],
    filterBindings: [
      { urlKey: 'status', contextKey: 'status', validate: oneOf(Object.values(SalesOrderStatus)) },
      { urlKey: 'owner', contextKey: 'owner_employee_id', validate: isToken },
      { urlKey: 'branch', contextKey: 'branch_id', validate: isToken },
    ],
    useContextBranch: true,
    useContextPipeline: false,
    allowView: false,
    tabs: [],
    tabValues: [],
    sortAllowlist: ['created_at', 'order_no', 'grand_total', 'expected_delivery_date'],
    defaultSort: { field: 'created_at', direction: 'desc' },
    defaultSize: 100,
    createDrawer: 'order',
    rowDrawer: 'order',
    entityType: 'SALES_ORDER',
  },
  contracts: {
    screenKey: 'contracts',
    rootId: 'crm-contract-list-root',
    headerPrefix: 'crm-contract',
    entityPrefix: 'crm-contract',
    titleKey: 'crm.contract.list.title',
    infoTooltipKey: 'crm.contract.list.info',
    createLabelKey: 'crm.contract.header.btn_create',
    createPermission: 'crm:contract:manage',
    primaryActionLabelKey: 'COMMON_VIEW_DETAIL',
    emptyKey: 'crm.contract.list.empty',
    columns: CONTRACT_COLUMNS,
    filters: [
      { key: 'q', type: 'text', labelKey: 'COMMON_SEARCH', placeholderKey: 'crm.common.search_placeholder', controlId: 'crm-contract-filter-search' },
      { key: 'status', type: 'select', labelKey: 'crm.contract.filter.status', options: contractStatusOptions, controlId: 'crm-contract-filter-status' },
      { key: 'account', type: 'entity', labelKey: 'crm.contract.filter.account', placeholderKey: 'crm.common.search_placeholder', controlId: 'crm-contract-filter-account' },
      { key: 'owner', type: 'select', labelKey: 'crm.contract.filter.owner', controlId: 'crm-contract-filter-owner' },
      { key: 'branch', type: 'select', labelKey: 'crm.contract.filter.branch', controlId: 'crm-contract-filter-branch' },
    ],
    filterBindings: [
      { urlKey: 'status', contextKey: 'status', validate: oneOf(Object.values(ContractStatus)) },
      { urlKey: 'owner', contextKey: 'owner_employee_id', validate: isToken },
      { urlKey: 'branch', contextKey: 'branch_id', validate: isToken },
    ],
    useContextBranch: true,
    useContextPipeline: false,
    allowView: false,
    tabs: [],
    tabValues: [],
    sortAllowlist: ['created_at', 'contract_no', 'end_date', 'contract_value'],
    defaultSort: { field: 'created_at', direction: 'desc' },
    defaultSize: 100,
    createDrawer: 'contract',
    rowDrawer: 'contract',
    entityType: 'CONTRACT',
  },
  returns: {
    screenKey: 'returns',
    rootId: 'crm-rma-list-root',
    headerPrefix: 'crm-rma',
    entityPrefix: 'crm-rma',
    titleKey: 'crm.rma.list.title',
    infoTooltipKey: 'crm.rma.list.info',
    createLabelKey: 'crm.rma.header.btn_create',
    createPermission: 'crm:rma:manage',
    primaryActionLabelKey: 'COMMON_VIEW_DETAIL',
    emptyKey: 'crm.rma.list.empty',
    columns: RMA_COLUMNS,
    filters: [
      { key: 'q', type: 'text', labelKey: 'COMMON_SEARCH', placeholderKey: 'crm.common.search_placeholder', controlId: 'crm-rma-filter-search' },
      { key: 'status', type: 'select', labelKey: 'crm.rma.filter.status', options: rmaStatusOptions, controlId: 'crm-rma-filter-status' },
      { key: 'account', type: 'entity', labelKey: 'crm.rma.filter.account', placeholderKey: 'crm.common.search_placeholder', controlId: 'crm-rma-filter-account' },
      { key: 'method', type: 'select', labelKey: 'crm.rma.filter.method', options: rmaMethodOptions, controlId: 'crm-rma-filter-method' },
    ],
    filterBindings: [
      { urlKey: 'status', contextKey: 'status', validate: oneOf(Object.values(RmaStatus)) },
      { urlKey: 'method', contextKey: 'method', validate: oneOf(Object.values(RmaMethod)) },
    ],
    useContextBranch: false,
    useContextPipeline: false,
    allowView: false,
    tabs: [],
    tabValues: [],
    sortAllowlist: ['created_at', 'rma_no', 'status'],
    defaultSort: { field: 'created_at', direction: 'desc' },
    defaultSize: 100,
    createDrawer: 'rma',
    rowDrawer: 'rma',
    entityType: 'RMA',
  },
  tickets: {
    screenKey: 'tickets',
    rootId: 'crm-ticket-list-root',
    headerPrefix: 'crm-ticket',
    entityPrefix: 'crm-ticket',
    titleKey: 'crm.ticket.list.title',
    infoTooltipKey: 'crm.ticket.list.info',
    createLabelKey: 'crm.ticket.header.btn_create',
    createPermission: 'crm:ticket:manage',
    primaryActionLabelKey: 'COMMON_VIEW_DETAIL',
    emptyKey: 'crm.ticket.list.empty',
    columns: TICKET_COLUMNS,
    filters: [
      { key: 'q', type: 'text', labelKey: 'COMMON_SEARCH', placeholderKey: 'crm.common.search_placeholder', controlId: 'crm-ticket-filter-search' },
      { key: 'status', type: 'select', labelKey: 'crm.ticket.filter.status', options: ticketStatusOptions, controlId: 'crm-ticket-filter-status' },
      { key: 'priority', type: 'select', labelKey: 'crm.ticket.filter.priority', options: ticketPriorityOptions, controlId: 'crm-ticket-filter-priority' },
      { key: 'slaStatus', type: 'select', labelKey: 'crm.ticket.filter.sla_status', options: slaStateOptions, controlId: 'crm-ticket-filter-sla-status' },
      { key: 'assignee', type: 'select', labelKey: 'crm.ticket.filter.assignee', controlId: 'crm-ticket-filter-assignee' },
      { key: 'branch', type: 'select', labelKey: 'crm.ticket.filter.branch', controlId: 'crm-ticket-filter-branch' },
    ],
    filterBindings: [
      { urlKey: 'status', contextKey: 'status', validate: oneOf(Object.values(TicketStatus)) },
      { urlKey: 'priority', contextKey: 'priority', validate: oneOf(Object.values(TicketPriority)) },
      { urlKey: 'slaStatus', contextKey: 'sla_state', validate: oneOf(Object.values(SlaState)) },
      { urlKey: 'assignee', contextKey: 'owner_employee_id', validate: isToken },
      { urlKey: 'branch', contextKey: 'branch_id', validate: isToken },
    ],
    useContextBranch: true,
    useContextPipeline: false,
    allowView: false,
    tabs: [],
    tabValues: [],
    sortAllowlist: ['created_at', 'ticket_code', 'priority', 'resolution_due_at'],
    defaultSort: { field: 'created_at', direction: 'desc' },
    defaultSize: 100,
    createDrawer: 'ticket',
    rowDrawer: 'ticket',
    entityType: 'TICKET',
  },
};

export { isIsoDateOnly };
