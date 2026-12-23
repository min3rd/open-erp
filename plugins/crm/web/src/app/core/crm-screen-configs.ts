import { SelectOption } from '@shared';
import {
  AccountStatus,
  ActivityType,
  CrmEntityType,
  CustomerType,
  LeadStatus,
  OpportunityStatus,
  QuotationStatus,
  ReferrerType,
  TaskPriority,
  TaskStatus,
} from '@shared/enums/crm.enum';
import { CrmColumn, CrmFilterDef, CrmTabDef } from './crm-list-config';
import { CrmFilterBinding } from './crm-working-context.service';
import { isIsoDateOnly } from '@shared';

export type CrmListScreenKey = 'leads' | 'customers' | 'opportunities' | 'quotations' | 'activities';

const ALL_OPTION: SelectOption = { value: '', labelKey: 'COMMON_ALL' };
const SAFE_TOKEN = /^[A-Za-z0-9_.:-]{1,64}$/;

export function enumOptions(values: readonly string[], enumSnake: string): SelectOption[] {
  return [
    ALL_OPTION,
    ...values.map((value) => ({
      value,
      labelKey: `enum.crm.${enumSnake}.${value.toLowerCase()}`,
    })),
  ];
}

const leadStatusOptions = enumOptions(Object.values(LeadStatus), 'lead_status');
const accountStatusOptions = enumOptions(Object.values(AccountStatus), 'account_status');
const customerTypeOptions = enumOptions(Object.values(CustomerType), 'customer_type');
const referrerTypeOptions = enumOptions(Object.values(ReferrerType), 'referrer_type');
const opportunityStatusOptions = enumOptions(Object.values(OpportunityStatus), 'opportunity_status');
const quotationStatusOptions = enumOptions(Object.values(QuotationStatus), 'quotation_status');
const activityTypeOptions = enumOptions(Object.values(ActivityType), 'activity_type');
const entityTypeOptions = enumOptions(Object.values(CrmEntityType), 'crm_entity_type');
const taskStatusOptions = enumOptions(Object.values(TaskStatus), 'task_status');
const taskPriorityOptions = enumOptions(Object.values(TaskPriority), 'task_priority');

function oneOf(values: readonly string[]): (value: string) => boolean {
  return (value: string) => values.includes(value);
}

const isToken = (value: string): boolean => SAFE_TOKEN.test(value);

const LEAD_SORT = ['created_at', 'updated_at', 'lead_code', 'status', 'sla_deadline_at'] as const;
const CUSTOMER_SORT = ['created_at', 'account_code', 'name', 'status', 'tier'] as const;
const OPPORTUNITY_SORT = ['expected_close_date', 'expected_amount', 'weighted_amount', 'created_at'] as const;
const QUOTATION_SORT = ['created_at', 'quotation_no', 'grand_total', 'valid_until'] as const;
const ACTIVITY_SORT = ['happened_at', 'created_at'] as const;
const TASK_SORT = ['due_at', 'created_at'] as const;

export interface CrmScreenConfig {
  screenKey: CrmListScreenKey;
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
}

const COMMON_SIZE = 100;

const LEAD_COLUMNS: CrmColumn[] = [
  { key: 'lead_code', labelKey: 'crm.lead.table.col.code', cellType: 'code', sortable: true, width: '8rem' },
  { key: 'name', labelKey: 'crm.lead.table.col.name' },
  { key: 'company_name', labelKey: 'crm.lead.table.col.company' },
  { key: 'phone', labelKey: 'crm.lead.table.col.phone' },
  { key: 'email', labelKey: 'crm.lead.table.col.email' },
  { key: 'status', labelKey: 'crm.lead.table.col.status', cellType: 'badge', enumPrefix: 'lead_status', width: '7rem' },
  { key: 'source_code', labelKey: 'crm.lead.table.col.source', width: '7rem' },
  { key: 'owner_display', labelKey: 'crm.lead.table.col.owner' },
  { key: 'branch_display', labelKey: 'crm.lead.table.col.branch', valueKeys: ['branch_name', 'branch_display'] },
  { key: 'referrer', labelKey: 'crm.lead.table.col.referrer', cellType: 'referrer', valueKeys: ['referrer_display', 'referrer_name'] },
  { key: 'sla_deadline_at', labelKey: 'crm.lead.table.col.sla_deadline', cellType: 'date', sortable: true, width: '8rem' },
  { key: 'created_at', labelKey: 'crm.lead.table.col.created_at', cellType: 'date', sortable: true, width: '8rem' },
];

const CUSTOMER_COLUMNS: CrmColumn[] = [
  { key: 'account_code', labelKey: 'crm.customer.table.col.code', cellType: 'code', sortable: true, width: '8rem' },
  { key: 'name', labelKey: 'crm.customer.table.col.name', sortable: true },
  { key: 'customer_type', labelKey: 'crm.customer.table.col.type', cellType: 'enum', enumPrefix: 'customer_type', width: '6rem' },
  { key: 'status', labelKey: 'crm.customer.table.col.status', cellType: 'badge', enumPrefix: 'account_status', width: '7rem' },
  { key: 'tax_code', labelKey: 'crm.customer.table.col.tax_code', width: '8rem' },
  { key: 'phone', labelKey: 'crm.customer.table.col.phone' },
  { key: 'email', labelKey: 'crm.customer.table.col.email' },
  { key: 'tier', labelKey: 'crm.customer.table.col.tier', width: '6rem' },
  {
    key: 'credit_limit',
    labelKey: 'crm.customer.table.col.credit_limit',
    cellType: 'number',
    align: 'right',
    width: '8rem',
    unlimitedKey: 'credit_limit_unlimited',
    unlimitedLabelKey: 'crm.customer.credit_unlimited',
    requiresPermission: 'crm:credit-limit:read',
  },
  { key: 'owner_display', labelKey: 'crm.customer.table.col.owner' },
  { key: 'branch_display', labelKey: 'crm.customer.table.col.branch', valueKeys: ['branch_name', 'branch_display'] },
  { key: 'referrer', labelKey: 'crm.customer.table.col.referrer', cellType: 'referrer', valueKeys: ['referrer_display', 'referrer_name'] },
  { key: 'created_at', labelKey: 'crm.customer.table.col.created_at', cellType: 'date', sortable: true, width: '8rem' },
];

const OPPORTUNITY_COLUMNS: CrmColumn[] = [
  { key: 'opportunity_code', labelKey: 'crm.opportunity.table.col.code', cellType: 'code', width: '8rem' },
  { key: 'name', labelKey: 'crm.opportunity.table.col.name' },
  { key: 'account_display', labelKey: 'crm.opportunity.table.col.account' },
  { key: 'stage_name', labelKey: 'crm.opportunity.table.col.stage', width: '9rem' },
  { key: 'expected_amount', labelKey: 'crm.opportunity.table.col.expected_amount', cellType: 'number', align: 'right', sortable: true, width: '8rem' },
  { key: 'probability', labelKey: 'crm.opportunity.table.col.probability', cellType: 'number', align: 'right', width: '6rem' },
  { key: 'weighted_amount', labelKey: 'crm.opportunity.table.col.weighted_amount', cellType: 'number', align: 'right', sortable: true, width: '8rem' },
  { key: 'expected_close_date', labelKey: 'crm.opportunity.table.col.close_date', cellType: 'dateOnly', sortable: true, width: '7rem' },
  { key: 'status', labelKey: 'crm.opportunity.table.col.status', cellType: 'badge', enumPrefix: 'opportunity_status', width: '6rem' },
  { key: 'owner_display', labelKey: 'crm.opportunity.table.col.owner' },
  { key: 'branch_display', labelKey: 'crm.opportunity.table.col.branch', valueKeys: ['branch_name', 'branch_display'] },
  { key: 'created_at', labelKey: 'crm.opportunity.table.col.created_at', cellType: 'date', sortable: true, width: '8rem' },
];

const QUOTATION_COLUMNS: CrmColumn[] = [
  { key: 'quotation_no', labelKey: 'crm.quotation.table.col.no', cellType: 'code', sortable: true, width: '8rem' },
  { key: 'account_display', labelKey: 'crm.quotation.table.col.account' },
  { key: 'status', labelKey: 'crm.quotation.table.col.status', cellType: 'badge', enumPrefix: 'quotation_status', width: '8rem' },
  { key: 'grand_total', labelKey: 'crm.quotation.table.col.grand_total', cellType: 'number', align: 'right', sortable: true, width: '8rem' },
  { key: 'currency_code', labelKey: 'crm.quotation.table.col.currency', width: '5rem' },
  { key: 'valid_until', labelKey: 'crm.quotation.table.col.valid_until', cellType: 'dateOnly', sortable: true, width: '7rem' },
  { key: 'owner_display', labelKey: 'crm.quotation.table.col.owner' },
  { key: 'created_at', labelKey: 'crm.quotation.table.col.created_at', cellType: 'date', sortable: true, width: '8rem' },
];

const ACTIVITY_COLUMNS: CrmColumn[] = [
  { key: 'happened_at', labelKey: 'crm.activity.table.col.happened_at', cellType: 'date', sortable: true, width: '8rem' },
  { key: 'activity_type', labelKey: 'crm.activity.table.col.type', cellType: 'badge', enumPrefix: 'activity_type', width: '7rem' },
  { key: 'subject', labelKey: 'crm.activity.table.col.subject' },
  { key: 'entity_type', labelKey: 'crm.activity.table.col.entity_type', cellType: 'enum', enumPrefix: 'crm_entity_type', width: '7rem' },
  { key: 'entity_display', labelKey: 'crm.activity.table.col.entity', cellType: 'entity' },
  { key: 'owner_display', labelKey: 'crm.activity.table.col.owner' },
  { key: 'content', labelKey: 'crm.activity.table.col.content' },
];

const TASK_COLUMNS: CrmColumn[] = [
  { key: 'title', labelKey: 'crm.task.table.col.title', valueKeys: ['title', 'name', 'subject'] },
  { key: 'status', labelKey: 'crm.task.table.col.status', cellType: 'badge', enumPrefix: 'task_status', width: '7rem' },
  { key: 'priority', labelKey: 'crm.task.table.col.priority', cellType: 'badge', enumPrefix: 'task_priority', width: '6rem' },
  { key: 'due_at', labelKey: 'crm.task.table.col.due_at', cellType: 'date', sortable: true, width: '8rem' },
  { key: 'assignee_display', labelKey: 'crm.task.table.col.assignee' },
  { key: 'entity_type', labelKey: 'crm.task.table.col.entity_type', cellType: 'enum', enumPrefix: 'crm_entity_type', width: '7rem' },
  { key: 'entity_display', labelKey: 'crm.task.table.col.entity', cellType: 'entity' },
  { key: 'created_at', labelKey: 'crm.task.table.col.created_at', cellType: 'date', sortable: true, width: '8rem' },
];

export const CRM_SCREEN_CONFIGS: Record<CrmListScreenKey, CrmScreenConfig> = {
  leads: {
    screenKey: 'leads',
    rootId: 'crm-lead-list-root',
    headerPrefix: 'crm-lead',
    entityPrefix: 'crm-lead',
    titleKey: 'crm.lead.list.title',
    infoTooltipKey: 'crm.lead.list.info',
    createLabelKey: 'crm.lead.header.btn_create',
    createPermission: 'crm:lead:manage',
    primaryActionLabelKey: 'COMMON_VIEW_DETAIL',
    emptyKey: 'crm.lead.list.empty',
    columns: LEAD_COLUMNS,
    filters: [
      { key: 'q', type: 'text', labelKey: 'COMMON_SEARCH', placeholderKey: 'crm.common.search_placeholder', controlId: 'crm-lead-filter-search' },
      { key: 'status', type: 'select', labelKey: 'crm.lead.filter.status', options: leadStatusOptions, controlId: 'crm-lead-filter-status' },
      { key: 'owner', type: 'select', labelKey: 'crm.lead.filter.owner', controlId: 'crm-lead-filter-owner' },
      { key: 'branch', type: 'select', labelKey: 'crm.lead.filter.branch', controlId: 'crm-lead-filter-branch' },
      { key: 'referrer_type', type: 'select', labelKey: 'crm.referrer.field.type', options: referrerTypeOptions, controlId: 'crm-lead-filter-referrer-type' },
    ],
    filterBindings: [
      { urlKey: 'status', contextKey: 'status', validate: oneOf(Object.values(LeadStatus)) },
      { urlKey: 'owner', contextKey: 'owner_employee_id', validate: isToken },
      { urlKey: 'branch', contextKey: 'branch_id', validate: isToken },
      { urlKey: 'referrer_type', contextKey: 'referrer_type', validate: oneOf(Object.values(ReferrerType)) },
    ],
    useContextBranch: true,
    useContextPipeline: false,
    allowView: false,
    tabs: [],
    tabValues: [],
    sortAllowlist: [...LEAD_SORT],
    defaultSort: { field: 'created_at', direction: 'desc' },
    defaultSize: COMMON_SIZE,
  },
  customers: {
    screenKey: 'customers',
    rootId: 'crm-customer-list-root',
    headerPrefix: 'crm-customer',
    entityPrefix: 'crm-customer',
    titleKey: 'crm.customer.list.title',
    infoTooltipKey: 'crm.customer.list.info',
    createLabelKey: 'crm.customer.header.btn_create',
    createPermission: 'crm:account:manage',
    primaryActionLabelKey: 'crm.customer.action.open_360',
    emptyKey: 'crm.customer.list.empty',
    columns: CUSTOMER_COLUMNS,
    filters: [
      { key: 'q', type: 'text', labelKey: 'COMMON_SEARCH', placeholderKey: 'crm.common.search_placeholder', controlId: 'crm-customer-filter-search' },
      { key: 'customer_type', type: 'select', labelKey: 'crm.customer.filter.type', options: customerTypeOptions, controlId: 'crm-customer-filter-type' },
      { key: 'status', type: 'select', labelKey: 'crm.customer.filter.status', options: accountStatusOptions, controlId: 'crm-customer-filter-status' },
      { key: 'owner', type: 'select', labelKey: 'crm.customer.filter.owner', controlId: 'crm-customer-filter-owner' },
      { key: 'branch', type: 'select', labelKey: 'crm.customer.filter.branch', controlId: 'crm-customer-filter-branch' },
      { key: 'referrer_type', type: 'select', labelKey: 'crm.referrer.field.type', options: referrerTypeOptions, controlId: 'crm-customer-filter-referrer-type' },
    ],
    filterBindings: [
      { urlKey: 'customer_type', contextKey: 'customer_type', validate: oneOf(Object.values(CustomerType)) },
      { urlKey: 'status', contextKey: 'status', validate: oneOf(Object.values(AccountStatus)) },
      { urlKey: 'owner', contextKey: 'owner_employee_id', validate: isToken },
      { urlKey: 'branch', contextKey: 'branch_id', validate: isToken },
      { urlKey: 'referrer_type', contextKey: 'referrer_type', validate: oneOf(Object.values(ReferrerType)) },
    ],
    useContextBranch: true,
    useContextPipeline: false,
    allowView: false,
    tabs: [],
    tabValues: [],
    sortAllowlist: [...CUSTOMER_SORT],
    defaultSort: { field: 'created_at', direction: 'desc' },
    defaultSize: COMMON_SIZE,
  },
  opportunities: {
    screenKey: 'opportunities',
    rootId: 'crm-opportunity-list-root',
    headerPrefix: 'crm-opportunity',
    entityPrefix: 'crm-opportunity',
    titleKey: 'crm.opportunity.list.title',
    infoTooltipKey: 'crm.opportunity.list.info',
    createLabelKey: 'crm.opportunity.header.btn_create',
    createPermission: 'crm:opportunity:manage',
    primaryActionLabelKey: 'COMMON_VIEW_DETAIL',
    emptyKey: 'crm.opportunity.list.empty',
    columns: OPPORTUNITY_COLUMNS,
    filters: [
      { key: 'q', type: 'text', labelKey: 'COMMON_SEARCH', placeholderKey: 'crm.common.search_placeholder', controlId: 'crm-opportunity-filter-search' },
      { key: 'pipelineId', type: 'select', labelKey: 'crm.opportunity.filter.pipeline', controlId: 'crm-opportunity-filter-pipeline' },
      { key: 'stage', type: 'select', labelKey: 'crm.opportunity.filter.stage', controlId: 'crm-opportunity-filter-stage' },
      { key: 'status', type: 'select', labelKey: 'crm.opportunity.filter.status', options: opportunityStatusOptions, controlId: 'crm-opportunity-filter-status' },
      { key: 'owner', type: 'select', labelKey: 'crm.opportunity.filter.owner', controlId: 'crm-opportunity-filter-owner' },
      { key: 'branch', type: 'select', labelKey: 'crm.opportunity.filter.branch', controlId: 'crm-opportunity-filter-branch' },
    ],
    filterBindings: [
      { urlKey: 'pipelineId', contextKey: 'pipeline_id', validate: isToken },
      { urlKey: 'stage', contextKey: 'stage_id', validate: isToken },
      { urlKey: 'status', contextKey: 'status', validate: oneOf(Object.values(OpportunityStatus)) },
      { urlKey: 'owner', contextKey: 'owner_employee_id', validate: isToken },
      { urlKey: 'branch', contextKey: 'branch_id', validate: isToken },
    ],
    useContextBranch: true,
    useContextPipeline: true,
    allowView: true,
    tabs: [],
    tabValues: [],
    sortAllowlist: [...OPPORTUNITY_SORT],
    defaultSort: { field: 'expected_close_date', direction: 'asc' },
    defaultSize: COMMON_SIZE,
  },
  quotations: {
    screenKey: 'quotations',
    rootId: 'crm-quotation-list-root',
    headerPrefix: 'crm-quotation',
    entityPrefix: 'crm-quotation',
    titleKey: 'crm.quotation.list.title',
    infoTooltipKey: 'crm.quotation.list.info',
    createLabelKey: 'crm.quotation.header.btn_create',
    createPermission: 'crm:quotation:manage',
    primaryActionLabelKey: 'COMMON_VIEW_DETAIL',
    emptyKey: 'crm.quotation.list.empty',
    columns: QUOTATION_COLUMNS,
    filters: [
      { key: 'q', type: 'text', labelKey: 'COMMON_SEARCH', placeholderKey: 'crm.common.search_placeholder', controlId: 'crm-quotation-filter-search' },
      { key: 'status', type: 'select', labelKey: 'crm.quotation.filter.status', options: quotationStatusOptions, controlId: 'crm-quotation-filter-status' },
      { key: 'account', type: 'entity', labelKey: 'crm.quotation.filter.account', placeholderKey: 'crm.common.search_placeholder', controlId: 'crm-quotation-filter-account' },
      { key: 'owner', type: 'select', labelKey: 'crm.quotation.filter.owner', controlId: 'crm-quotation-filter-owner' },
      { key: 'branch', type: 'select', labelKey: 'crm.quotation.filter.branch', controlId: 'crm-quotation-filter-branch' },
    ],
    filterBindings: [
      { urlKey: 'status', contextKey: 'status', validate: oneOf(Object.values(QuotationStatus)) },
      { urlKey: 'owner', contextKey: 'owner_employee_id', validate: isToken },
      { urlKey: 'branch', contextKey: 'branch_id', validate: isToken },
    ],
    useContextBranch: true,
    useContextPipeline: false,
    allowView: false,
    tabs: [],
    tabValues: [],
    sortAllowlist: [...QUOTATION_SORT],
    defaultSort: { field: 'created_at', direction: 'desc' },
    defaultSize: COMMON_SIZE,
  },
  activities: {
    screenKey: 'activities',
    rootId: 'crm-activity-list-root',
    headerPrefix: 'crm-activity',
    entityPrefix: 'crm-activity',
    titleKey: 'crm.activity.list.title',
    infoTooltipKey: 'crm.activity.list.info',
    createLabelKey: 'crm.activity.header.btn_create',
    createPermission: 'crm:activity:manage',
    primaryActionLabelKey: 'COMMON_VIEW_DETAIL',
    emptyKey: 'crm.activity.list.empty',
    columns: ACTIVITY_COLUMNS,
    filters: [
      { key: 'q', type: 'text', labelKey: 'COMMON_SEARCH', placeholderKey: 'crm.common.search_placeholder', controlId: 'crm-activity-filter-search' },
      { key: 'activityType', type: 'select', labelKey: 'crm.activity.filter.type', options: activityTypeOptions, controlId: 'crm-activity-filter-type' },
      { key: 'entityType', type: 'select', labelKey: 'crm.activity.filter.entity', options: entityTypeOptions, controlId: 'crm-activity-filter-entity' },
      { key: 'assignee', type: 'select', labelKey: 'crm.activity.filter.assignee', controlId: 'crm-activity-filter-assignee' },
      { key: 'from', type: 'date', labelKey: 'crm.activity.filter.from', controlId: 'crm-activity-filter-date' },
      { key: 'to', type: 'date', labelKey: 'crm.activity.filter.to', controlId: 'crm-activity-filter-to' },
    ],
    filterBindings: [
      { urlKey: 'assignee', contextKey: 'owner_employee_id', validate: isToken },
      { urlKey: 'from', contextKey: 'from', validate: isIsoDateOnly },
      { urlKey: 'to', contextKey: 'to', validate: isIsoDateOnly },
    ],
    useContextBranch: false,
    useContextPipeline: false,
    allowView: false,
    tabs: [
      { id: 'activities', labelKey: 'crm.activity.tab.activities' },
      { id: 'tasks', labelKey: 'crm.activity.tab.tasks' },
    ],
    tabValues: ['activities', 'tasks'],
    sortAllowlist: [...ACTIVITY_SORT],
    defaultSort: { field: 'happened_at', direction: 'desc' },
    defaultSize: COMMON_SIZE,
  },
};

export const CRM_TASK_COLUMNS = TASK_COLUMNS;
export const CRM_TASK_SORT = [...TASK_SORT];
export const CRM_TASK_DEFAULT_SORT = { field: 'due_at', direction: 'asc' as const };
export const CRM_TASK_FILTERS: CrmFilterDef[] = [
  { key: 'q', type: 'text', labelKey: 'COMMON_SEARCH', placeholderKey: 'crm.common.search_placeholder', controlId: 'crm-activity-filter-search' },
  { key: 'status', type: 'select', labelKey: 'crm.task.filter.status', options: taskStatusOptions, controlId: 'crm-activity-filter-status' },
  { key: 'priority', type: 'select', labelKey: 'crm.task.filter.priority', options: taskPriorityOptions, controlId: 'crm-activity-filter-priority' },
  { key: 'assignee', type: 'select', labelKey: 'crm.activity.filter.assignee', controlId: 'crm-activity-filter-assignee' },
  { key: 'from', type: 'date', labelKey: 'crm.activity.filter.from', controlId: 'crm-activity-filter-date' },
  { key: 'to', type: 'date', labelKey: 'crm.activity.filter.to', controlId: 'crm-activity-filter-to' },
];
export const CRM_TASK_FILTER_BINDINGS: CrmFilterBinding[] = [
  { urlKey: 'assignee', contextKey: 'owner_employee_id', validate: isToken },
  { urlKey: 'from', contextKey: 'from', validate: isIsoDateOnly },
  { urlKey: 'to', contextKey: 'to', validate: isIsoDateOnly },
];
