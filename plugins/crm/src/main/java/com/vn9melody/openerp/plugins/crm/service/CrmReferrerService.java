package com.vn9melody.openerp.plugins.crm.service;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.api.ApiFieldError;
import com.vn9melody.openerp.plugin.sdk.port.EmployeeDirectoryPort.EmployeeIdentityView;
import com.vn9melody.openerp.plugins.crm.api.CrmErrorCode;
import com.vn9melody.openerp.plugins.crm.api.CrmResponseKey;
import com.vn9melody.openerp.plugins.crm.api.CrmSupport;
import com.vn9melody.openerp.plugins.crm.entity.CrmAccount;
import com.vn9melody.openerp.plugins.crm.enums.AccountStatus;
import com.vn9melody.openerp.plugins.crm.enums.ReferrerType;
import com.vn9melody.openerp.plugins.crm.repository.CrmAccountRepository;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Referral validation / display (DES-DB §3.4; DES-API §1.5, §3.2; AC-34).
 * Stores only the referrer information — there is no commission table,
 * formula, voucher or ledger.
 */
@ApplicationScoped
public class CrmReferrerService {

    @Inject CrmContextSupport ctx;
    @Inject CrmDataScopeService dataScope;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmAccountRepository accounts;

    public record ReferrerData(ReferrerType type, UUID employeeId, UUID accountId,
                               String name, String phone, String note) {
        public static ReferrerData none() {
            return new ReferrerData(ReferrerType.NONE, null, null, null, null, null);
        }
    }

    public record ReferrerDisplay(String display, boolean active) {
        public static ReferrerDisplay none() {
            return new ReferrerDisplay(null, true);
        }
    }

    public ReferrerData validate(UUID tenantId, UUID selfAccountId, String typeRaw,
                                 UUID employeeId, UUID accountId, String nameRaw,
                                 String phoneRaw, String noteRaw) {
        ReferrerType type = parseType(typeRaw);
        String name = CrmSupport.trimToNull(nameRaw);
        String phone = CrmSupport.trimToNull(phoneRaw);
        String note = CrmSupport.trimToNull(noteRaw);
        CrmSupport.maxLength(name, 255, "referrer_name");
        CrmSupport.maxLength(phone, 32, "referrer_phone");
        CrmSupport.maxLength(note, 500, "referrer_note");

        return switch (type) {
            case NONE -> {
                if (employeeId != null || accountId != null || name != null || phone != null
                    || note != null) {
                    throw referrerInvalid("referrer_type", "VALIDATION_INVALID", "INVALID_SHAPE");
                }
                yield ReferrerData.none();
            }
            case EMPLOYEE -> validateEmployee(employeeId, accountId, name, phone, note);
            case CUSTOMER -> validateCustomer(tenantId, selfAccountId, employeeId, accountId, name,
                phone, note);
            case OTHER -> validateOther(employeeId, accountId, name, phone, note);
        };
    }

    private ReferrerData validateEmployee(UUID employeeId, UUID accountId, String name,
                                          String phone, String note) {
        if (employeeId == null) {
            throw referrerInvalid("referrer_employee_id", "VALIDATION_REQUIRED", "INVALID_SHAPE");
        }
        if (accountId != null) {
            throw referrerInvalid("referrer_account_id", "VALIDATION_INVALID", "INVALID_SHAPE");
        }
        Optional<EmployeeIdentityView> found = ctx.findEmployee(employeeId);
        if (found.isEmpty()) {
            throw referrerInvalid("referrer_employee_id", CrmErrorCode.CRM_REFERRER_INVALID,
                "NOT_FOUND");
        }
        EmployeeIdentityView employee = found.get();
        if (!"ACTIVE".equalsIgnoreCase(employee.status()) || employee.exitDate() != null) {
            throw referrerInvalid("referrer_employee_id", CrmErrorCode.CRM_REFERRER_INVALID,
                "INACTIVE");
        }
        if (!dataScope.isEmployeeInScope(employeeId)) {
            throw CrmSupport.dataScopeDenied(dataScope.scopeName());
        }
        String snapshotName = name != null ? name : employee.fullName();
        return new ReferrerData(ReferrerType.EMPLOYEE, employeeId, null, snapshotName, phone, note);
    }

    private ReferrerData validateCustomer(UUID tenantId, UUID selfAccountId, UUID employeeId,
                                          UUID accountId, String name, String phone, String note) {
        if (accountId == null) {
            throw referrerInvalid("referrer_account_id", "VALIDATION_REQUIRED", "INVALID_SHAPE");
        }
        if (employeeId != null) {
            throw referrerInvalid("referrer_employee_id", "VALIDATION_INVALID", "INVALID_SHAPE");
        }
        if (selfAccountId != null && selfAccountId.equals(accountId)) {
            Map<String, Object> params = new LinkedHashMap<>();
            params.put(CrmResponseKey.Json.FIELD, "referrer_account_id");
            throw CrmSupport.unprocessableErrors(CrmErrorCode.CRM_REFERRER_SELF_REFERENCE,
                "A customer account cannot refer itself", Map.of(),
                List.of(new ApiFieldError("referrer_account_id",
                    CrmErrorCode.CRM_REFERRER_SELF_REFERENCE, params)));
        }
        CrmAccount account = accounts.find("tenantId = ?1 and id = ?2", tenantId, accountId)
            .firstResult();
        if (account == null) {
            throw referrerInvalid("referrer_account_id", CrmErrorCode.CRM_REFERRER_INVALID,
                "NOT_FOUND");
        }
        if (account.archivedAt != null || account.status != AccountStatus.ACTIVE) {
            throw referrerInvalid("referrer_account_id", CrmErrorCode.CRM_REFERRER_INVALID,
                "INACTIVE");
        }
        if (!dataScope.inScope(account.ownerEmployeeId, account.branchId, account.teamId,
            account.createdBy)) {
            throw CrmSupport.dataScopeDenied(dataScope.scopeName());
        }
        String snapshotName = name != null ? name : account.name;
        return new ReferrerData(ReferrerType.CUSTOMER, null, accountId, snapshotName, phone, note);
    }

    private ReferrerData validateOther(UUID employeeId, UUID accountId, String name,
                                       String phone, String note) {
        if (employeeId != null) {
            throw referrerInvalid("referrer_employee_id", "VALIDATION_INVALID", "INVALID_SHAPE");
        }
        if (accountId != null) {
            throw referrerInvalid("referrer_account_id", "VALIDATION_INVALID", "INVALID_SHAPE");
        }
        if (name == null) {
            throw referrerInvalid("referrer_name", "VALIDATION_REQUIRED", "INVALID_SHAPE");
        }
        return new ReferrerData(ReferrerType.OTHER, null, null, name, phone, note);
    }

    private ReferrerType parseType(String raw) {
        if (raw == null || raw.isBlank()) {
            return ReferrerType.NONE;
        }
        try {
            return ReferrerType.valueOf(raw.trim().toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException e) {
            Map<String, Object> params = new LinkedHashMap<>();
            params.put(CrmResponseKey.Json.ALLOWED,
                Arrays.stream(ReferrerType.values()).map(Enum::name).toList());
            throw CrmSupport.errors(400, CrmErrorCode.CRM_REFERRER_INVALID,
                "Referrer type is invalid", Map.of(CrmResponseKey.Json.FIELD, "referrer_type"),
                List.of(new ApiFieldError("referrer_type", "VALIDATION_INVALID_ENUM", params)));
        }
    }

    public ReferrerDisplay display(UUID tenantId, ReferrerType type, UUID employeeId,
                                   UUID accountId, String snapshotName) {
        if (type == null || type == ReferrerType.NONE) {
            return ReferrerDisplay.none();
        }
        return switch (type) {
            case NONE -> ReferrerDisplay.none();
            case EMPLOYEE -> {
                Optional<EmployeeIdentityView> found = ctx.findEmployee(employeeId);
                if (found.isPresent()) {
                    EmployeeIdentityView employee = found.get();
                    boolean active = "ACTIVE".equalsIgnoreCase(employee.status())
                        && employee.exitDate() == null;
                    String label = CrmContextSupport.identityDisplay(employee);
                    if (!active) {
                        label = snapshotName != null ? snapshotName : label;
                    }
                    yield new ReferrerDisplay(label, active);
                }
                yield new ReferrerDisplay(snapshotName, false);
            }
            case CUSTOMER -> {
                CrmAccount account = accountId == null ? null
                    : accounts.find("tenantId = ?1 and id = ?2", tenantId, accountId).firstResult();
                if (account != null) {
                    boolean active = account.archivedAt == null
                        && account.status == AccountStatus.ACTIVE;
                    String label = account.name;
                    if (account.accountCode != null && !account.accountCode.isBlank()) {
                        label = (label == null || label.isBlank() ? "" : label + " ")
                            + "(" + account.accountCode + ")";
                    }
                    if (!active) {
                        label = snapshotName != null ? snapshotName : label;
                    }
                    yield new ReferrerDisplay(label, active);
                }
                yield new ReferrerDisplay(snapshotName, false);
            }
            case OTHER -> new ReferrerDisplay(snapshotName, true);
        };
    }

    private static ApiException referrerInvalid(String field, String fieldCode, String reason) {
        Map<String, Object> errorParams = new LinkedHashMap<>();
        errorParams.put("reason", reason);
        Map<String, Object> params = new LinkedHashMap<>();
        params.put(CrmResponseKey.Json.FIELD, field);
        params.put("reason", reason);
        return CrmSupport.errors(400, CrmErrorCode.CRM_REFERRER_INVALID,
            "Referrer information is invalid", params,
            List.of(new ApiFieldError(field, fieldCode, errorParams)));
    }
}
