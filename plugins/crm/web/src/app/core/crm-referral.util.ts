import { ReferrerType } from '@shared/enums/crm.enum';
import { CrmReferralLike } from './crm-display.util';

/** Editable referral state shared by Lead and Customer forms. */
export interface CrmReferrerFormValue {
  referrerType: string;
  referrerEmployeeId: string;
  referrerAccountId: string;
  referrerName: string;
  referrerPhone: string;
  referrerNote: string;
}

/** Explicit 6-field payload (DES-UI §4.4 / DES-API §5.2–5.3). */
export interface CrmReferralPayload {
  referrer_type: string;
  referrer_employee_id: string | null;
  referrer_account_id: string | null;
  referrer_name: string | null;
  referrer_phone: string | null;
  referrer_note: string | null;
}

export interface CrmReferralValidation {
  valid: boolean;
  /** Field-keyed i18n messages (`referrer_type`, `referrer_employee_id`, ...). */
  errors: Record<string, string>;
  payload: CrmReferralPayload;
  firstInvalidField: string | null;
}

export const REFERRER_FIELD_ORDER = [
  'referrer_type',
  'referrer_employee_id',
  'referrer_account_id',
  'referrer_name',
  'referrer_phone',
  'referrer_note',
] as const;

const REFERRER_TYPES = Object.values(ReferrerType) as string[];

export function emptyReferrerFormValue(): CrmReferrerFormValue {
  return {
    referrerType: ReferrerType.NONE,
    referrerEmployeeId: '',
    referrerAccountId: '',
    referrerName: '',
    referrerPhone: '',
    referrerNote: '',
  };
}

export function normalizeReferrerType(value: unknown): string {
  const raw = String(value ?? '').trim().toUpperCase();
  return REFERRER_TYPES.includes(raw) ? raw : ReferrerType.NONE;
}

/** Maps a lead/account record (snake_case) into editable referral state. */
export function referrerFormFromRecord(record: CrmReferralLike | null | undefined): CrmReferrerFormValue {
  if (!record) {
    return emptyReferrerFormValue();
  }
  const type = normalizeReferrerType(record.referrer_type);
  return {
    referrerType: type,
    referrerEmployeeId: type === ReferrerType.EMPLOYEE ? (record.referrer_employee_id ?? '') : '',
    referrerAccountId: type === ReferrerType.CUSTOMER ? (record.referrer_account_id ?? '') : '',
    referrerName: type === ReferrerType.OTHER ? (record.referrer_name ?? '') : '',
    referrerPhone: type === ReferrerType.OTHER ? (record.referrer_phone ?? '') : '',
    referrerNote: type === ReferrerType.OTHER ? (record.referrer_note ?? '') : '',
  };
}

/** Clears the references that do not belong to the newly selected type. */
export function changeReferrerType(value: CrmReferrerFormValue, nextType: string): CrmReferrerFormValue {
  const type = normalizeReferrerType(nextType);
  if (type === value.referrerType) {
    return value;
  }
  return {
    referrerType: type,
    referrerEmployeeId: '',
    referrerAccountId: '',
    referrerName: '',
    referrerPhone: '',
    referrerNote: '',
  };
}

export interface CrmReferralValidationOptions {
  /** Current account id when editing a customer (self-reference guard). */
  selfAccountId?: string | null;
  translate: (key: string) => string;
}

/**
 * Validates the referral block and builds the explicit 6-field payload.
 * Only ONE message per field is produced and the first invalid field is
 * returned so the form can focus it without layout shift.
 */
export function validateCrmReferral(
  value: CrmReferrerFormValue,
  options: CrmReferralValidationOptions,
): CrmReferralValidation {
  const type = normalizeReferrerType(value.referrerType);
  const errors: Record<string, string> = {};
  const invalid = (): string => options.translate('crm.error.referrer_invalid');
  const payload: CrmReferralPayload = {
    referrer_type: type,
    referrer_employee_id: null,
    referrer_account_id: null,
    referrer_name: null,
    referrer_phone: null,
    referrer_note: null,
  };

  if (type === ReferrerType.EMPLOYEE) {
    const employeeId = value.referrerEmployeeId.trim();
    if (!employeeId) {
      errors['referrer_employee_id'] = invalid();
    } else {
      payload.referrer_employee_id = employeeId;
    }
  } else if (type === ReferrerType.CUSTOMER) {
    const accountId = value.referrerAccountId.trim();
    if (!accountId) {
      errors['referrer_account_id'] = invalid();
    } else if (options.selfAccountId && accountId === options.selfAccountId) {
      errors['referrer_account_id'] = options.translate('crm.error.referrer_self_reference');
    } else {
      payload.referrer_account_id = accountId;
    }
  } else if (type === ReferrerType.OTHER) {
    const name = value.referrerName.trim();
    const phone = value.referrerPhone.trim();
    const note = value.referrerNote.trim();
    if (!name) {
      errors['referrer_name'] = invalid();
    } else if (name.length > 255) {
      errors['referrer_name'] = invalid();
    }
    if (phone.length > 32) {
      errors['referrer_phone'] = invalid();
    }
    if (note.length > 500) {
      errors['referrer_note'] = invalid();
    }
    payload.referrer_name = name || null;
    payload.referrer_phone = phone || null;
    payload.referrer_note = note || null;
  }

  const firstInvalidField = REFERRER_FIELD_ORDER.find((field) => Boolean(errors[field])) ?? null;
  return {
    valid: firstInvalidField === null,
    errors,
    payload,
    firstInvalidField,
  };
}
