package com.vn9melody.openerp.plugins.crm.service;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.api.ApiFieldError;
import com.vn9melody.openerp.plugins.crm.api.CrmErrorCode;
import com.vn9melody.openerp.plugins.crm.api.CrmResponseKey;
import com.vn9melody.openerp.plugins.crm.api.CrmSupport;
import com.vn9melody.openerp.plugins.crm.dto.CrmCommonDtos.DuplicateCheckResultDto;
import com.vn9melody.openerp.plugins.crm.dto.CrmCommonDtos.DuplicateMatchDto;
import com.vn9melody.openerp.plugins.crm.entity.CrmAccount;
import com.vn9melody.openerp.plugins.crm.entity.CrmContact;
import com.vn9melody.openerp.plugins.crm.entity.CrmDuplicateRule;
import com.vn9melody.openerp.plugins.crm.entity.CrmLead;
import com.vn9melody.openerp.plugins.crm.enums.DuplicateField;
import com.vn9melody.openerp.plugins.crm.enums.DuplicateMode;
import com.vn9melody.openerp.plugins.crm.enums.DuplicateScope;
import com.vn9melody.openerp.plugins.crm.enums.LeadStatus;
import com.vn9melody.openerp.plugins.crm.repository.CrmAccountRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmContactRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmDuplicateRuleRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmLeadRepository;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Duplicate detection and WARN/BLOCK enforcement (AC-03; DES-API §5.2).
 * Rules are tenant-configured per field and scope.
 */
@ApplicationScoped
public class CrmDuplicateService {

    @Inject
    @PersistenceUnit("pu-crm")
    CrmDuplicateRuleRepository rules;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmLeadRepository leads;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmAccountRepository accounts;
    @Inject
    @PersistenceUnit("pu-crm")
    CrmContactRepository contacts;

    public DuplicateCheckResultDto check(UUID tenantId, String phoneRaw, String emailRaw,
                                         String taxRaw, String scopeRaw) {
        DuplicateScope scope = parseScope(scopeRaw);
        List<DuplicateMatchDto> matches = collectMatches(tenantId, phoneRaw, emailRaw, taxRaw,
            null, null);
        List<CrmDuplicateRule> activeRules = activeRules(tenantId);
        boolean block = false;
        for (DuplicateMatchDto match : matches) {
            DuplicateField field = fieldOf(match.field());
            if (field != null && ruleMode(activeRules, field, scope) == DuplicateMode.BLOCK) {
                block = true;
                break;
            }
        }
        String mode = block ? DuplicateMode.BLOCK.name() : DuplicateMode.WARN.name();
        return new DuplicateCheckResultDto(matches, mode, matches.size());
    }

    public List<DuplicateMatchDto> enforce(UUID tenantId, String phoneRaw, String emailRaw,
                                           String taxRaw, DuplicateScope scope,
                                           String selfType, UUID selfId) {
        List<DuplicateMatchDto> matches = collectMatches(tenantId, phoneRaw, emailRaw, taxRaw,
            selfType, selfId);
        if (matches.isEmpty()) {
            return List.of();
        }
        List<CrmDuplicateRule> activeRules = activeRules(tenantId);
        List<DuplicateMatchDto> warnings = new ArrayList<>();
        for (DuplicateMatchDto match : matches) {
            DuplicateField field = fieldOf(match.field());
            if (field == null) {
                continue;
            }
            DuplicateMode mode = ruleMode(activeRules, field, scope);
            if (mode == DuplicateMode.BLOCK) {
                throw blocked(match);
            }
            if (mode == DuplicateMode.WARN) {
                warnings.add(match);
            }
        }
        return List.copyOf(warnings);
    }

    private List<DuplicateMatchDto> collectMatches(UUID tenantId, String phoneRaw, String emailRaw,
                                                   String taxRaw, String selfType, UUID selfId) {
        String phone = CrmSupport.normalizePhone(phoneRaw);
        String email = CrmSupport.normalizeEmail(emailRaw);
        String tax = CrmSupport.normalizeTaxCode(taxRaw);
        if (phone == null && email == null && tax == null) {
            return List.of();
        }
        List<DuplicateMatchDto> matches = new ArrayList<>();

        for (CrmLead lead : openLeads(tenantId)) {
            if (selfType != null && "LEAD".equals(selfType) && lead.id.equals(selfId)) {
                continue;
            }
            if (tax != null && tax.equals(CrmSupport.normalizeTaxCode(lead.taxCode))) {
                matches.add(match("LEAD", lead.id, lead.leadCode, lead.name, "tax_code"));
            }
            if (phone != null && phone.equals(CrmSupport.normalizePhone(lead.phone))) {
                matches.add(match("LEAD", lead.id, lead.leadCode, lead.name, "phone"));
            }
            if (email != null && email.equals(CrmSupport.normalizeEmail(lead.email))) {
                matches.add(match("LEAD", lead.id, lead.leadCode, lead.name, "email"));
            }
        }
        for (CrmAccount account : openAccounts(tenantId)) {
            if (selfType != null && "ACCOUNT".equals(selfType) && account.id.equals(selfId)) {
                continue;
            }
            if (tax != null && tax.equals(CrmSupport.normalizeTaxCode(account.taxCode))) {
                matches.add(match("ACCOUNT", account.id, account.accountCode, account.name, "tax_code"));
            }
            if (phone != null && phone.equals(CrmSupport.normalizePhone(account.phone))) {
                matches.add(match("ACCOUNT", account.id, account.accountCode, account.name, "phone"));
            }
            if (email != null && email.equals(CrmSupport.normalizeEmail(account.email))) {
                matches.add(match("ACCOUNT", account.id, account.accountCode, account.name, "email"));
            }
        }
        for (CrmContact contact : activeContacts(tenantId)) {
            if (selfType != null && "CONTACT".equals(selfType) && contact.id.equals(selfId)) {
                continue;
            }
            if (phone != null && phone.equals(CrmSupport.normalizePhone(contact.phone))) {
                matches.add(match("CONTACT", contact.id, null, contact.fullName, "phone"));
            }
            if (email != null && email.equals(CrmSupport.normalizeEmail(contact.email))) {
                matches.add(match("CONTACT", contact.id, null, contact.fullName, "email"));
            }
        }
        return List.copyOf(matches);
    }

    private List<CrmDuplicateRule> activeRules(UUID tenantId) {
        return rules.find("tenantId = ?1 and isActive = true", tenantId).list();
    }

    private static DuplicateMode ruleMode(List<CrmDuplicateRule> rules, DuplicateField field,
                                          DuplicateScope scope) {
        DuplicateMode result = null;
        for (CrmDuplicateRule rule : rules) {
            if (rule.fieldCode != field) {
                continue;
            }
            if (rule.appliesTo == scope || rule.appliesTo == DuplicateScope.BOTH) {
                if (rule.mode == DuplicateMode.BLOCK) {
                    return DuplicateMode.BLOCK;
                }
                result = rule.mode;
            }
        }
        return result;
    }

    private static DuplicateField fieldOf(String wireField) {
        if (wireField == null) {
            return null;
        }
        return switch (wireField) {
            case "tax_code" -> DuplicateField.TAX_CODE;
            case "phone" -> DuplicateField.PHONE;
            case "email" -> DuplicateField.EMAIL;
            default -> null;
        };
    }

    private List<CrmLead> openLeads(UUID tenantId) {
        List<CrmLead> out = new ArrayList<>();
        for (CrmLead lead : leads.find("tenantId = ?1 and archivedAt is null", tenantId).list()) {
            if (lead.status == LeadStatus.CONVERTED) {
                continue;
            }
            out.add(lead);
        }
        return out;
    }

    private List<CrmAccount> openAccounts(UUID tenantId) {
        return accounts.find("tenantId = ?1 and archivedAt is null", tenantId).list();
    }

    private List<CrmContact> activeContacts(UUID tenantId) {
        return contacts.find("tenantId = ?1 and isActive = true", tenantId).list();
    }

    private static DuplicateMatchDto match(String type, UUID id, String code, String name,
                                           String field) {
        return new DuplicateMatchDto(type, id, code, name, field, type);
    }

    private static DuplicateScope parseScope(String raw) {
        if (raw == null || raw.isBlank()) {
            return DuplicateScope.BOTH;
        }
        try {
            return DuplicateScope.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw CrmSupport.invalidEnum("scope", List.of("LEAD", "ACCOUNT", "BOTH"));
        }
    }

    private static ApiException blocked(DuplicateMatchDto match) {
        Map<String, Object> errorParams = new LinkedHashMap<>();
        errorParams.put(CrmResponseKey.Json.MATCHED_TYPE, match.matchedType());
        Map<String, Object> params = new LinkedHashMap<>();
        params.put(CrmResponseKey.Json.FIELD, match.field());
        params.put(CrmResponseKey.Json.MATCHED_TYPE, match.matchedType());
        return CrmSupport.errors(409, CrmErrorCode.CRM_DUPLICATE_BLOCKED,
            "A duplicate record was found and the rule blocks the operation", params,
            List.of(new ApiFieldError(match.field(), CrmErrorCode.CRM_DUPLICATE_VALUE, errorParams)));
    }
}
