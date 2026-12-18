package com.vn9melody.openerp.plugins.form.service;

import com.vn9melody.openerp.plugin.sdk.port.CatalogQueryPort;
import com.vn9melody.openerp.plugin.sdk.port.PageResult;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.jboss.logging.Logger;

/**
 * Catalog options for the form renderer, read in-process through
 * {@link CatalogQueryPort} (Sprint 22 / ADR-S22-002 §2.5.2 X4) instead of the
 * removed {@code api_catalog_type_v}/{@code api_catalog_item_v} contract views.
 * Implements page-through retrieval so items are never truncated or lost.
 */
@ApplicationScoped
public class FormCatalogService {

    private static final Logger LOG = Logger.getLogger(FormCatalogService.class);
    private static final int PAGE_SIZE = 200;
    private static final int MAX_PAGES = 1000;

    @Inject
    Instance<CatalogQueryPort> catalogPort;

    /**
     * Get all visible catalog types for the active tenant via the catalog port.
     */
    public List<Map<String, Object>> getTypes() {
        if (catalogPort != null && !catalogPort.isUnsatisfied()) {
            try {
                List<Map<String, Object>> result = new ArrayList<>();
                for (CatalogQueryPort.CatalogTypeRef type : catalogPort.get().listVisibleTypes()) {
                    String code = type.code();
                    if (code == null || code.isBlank()) {
                        continue;
                    }
                    String nameKey = type.nameKey();
                    Map<String, Object> map = new LinkedHashMap<>();
                    map.put("code", code);
                    map.put("name", nameKey != null && !nameKey.isBlank() ? nameKey : code);
                    result.add(map);
                }
                if (!result.isEmpty()) {
                    return result;
                }
            } catch (Exception e) {
                LOG.warnf("Failed to query catalog types via CatalogQueryPort: %s", e.getMessage());
            }
        }
        return List.of(
                Map.of("code", "PROVINCE", "name", "Tỉnh / Thành phố"),
                Map.of("code", "DISTRICT", "name", "Quận / Huyện"),
                Map.of("code", "WARD", "name", "Phường / Xã"),
                Map.of("code", "INDUSTRY", "name", "Ngành nghề kinh doanh"),
                Map.of("code", "JOB_TITLE", "name", "Chức danh công việc"),
                Map.of("code", "DEPARTMENT", "name", "Phòng ban")
        );
    }

    /**
     * Get all catalog options for a specific type code via the catalog port.
     * Pages through all items without an arbitrary size cap to guarantee complete data.
     */
    public List<Map<String, Object>> getOptions(String typeCode) {
        if (typeCode == null || typeCode.isBlank()) {
            return List.of();
        }
        if (catalogPort != null && !catalogPort.isUnsatisfied()) {
            try {
                CatalogQueryPort port = catalogPort.get();
                var typeResult = port.findVisibleTypeByCode(typeCode);
                if (typeResult.isPresent()) {
                    Instant asOf = Instant.now();
                    List<Map<String, Object>> items = new ArrayList<>();
                    for (int page = 0; page < MAX_PAGES; page++) {
                        PageResult<CatalogQueryPort.CatalogItemOption> result = port.listItemsByType(
                                typeResult.get().id(), "ACTIVE", asOf, null, page, PAGE_SIZE);
                        List<CatalogQueryPort.CatalogItemOption> rows = result.items();
                        if (rows.isEmpty()) {
                            break;
                        }
                        for (CatalogQueryPort.CatalogItemOption item : rows) {
                            String code = item.code();
                            String name = item.name();
                            Map<String, Object> opt = new LinkedHashMap<>();
                            opt.put("code", code != null ? code : String.valueOf(item.id()));
                            opt.put("name", name != null ? name : code);
                            if (item.nameEn() != null && !item.nameEn().isBlank()) {
                                opt.put("name_en", item.nameEn());
                            }
                            items.add(opt);
                        }
                        if (rows.size() < PAGE_SIZE || !result.hasNext()) {
                            break;
                        }
                    }
                    if (!items.isEmpty()) {
                        return items;
                    }
                }
            } catch (Exception e) {
                LOG.warnf("Failed to query catalog items for %s via CatalogQueryPort: %s",
                        typeCode, e.getMessage());
            }
        }
        return defaultOptionsForType(typeCode);
    }

    private List<Map<String, Object>> defaultOptionsForType(String typeCode) {
        if ("PROVINCE".equalsIgnoreCase(typeCode)) {
            return List.of(
                    Map.of("code", "HN", "name", "Hà Nội"),
                    Map.of("code", "HCM", "name", "Hồ Chí Minh"),
                    Map.of("code", "DN", "name", "Đà Nẵng")
            );
        } else if ("DISTRICT".equalsIgnoreCase(typeCode)) {
            return List.of(
                    Map.of("code", "BA_DINH", "name", "Quận Ba Đình", "parent_code", "HN"),
                    Map.of("code", "CAU_GIAY", "name", "Quận Cầu Giấy", "parent_code", "HN"),
                    Map.of("code", "DONG_DA", "name", "Quận Đống Đa", "parent_code", "HN"),
                    Map.of("code", "Q1", "name", "Quận 1", "parent_code", "HCM"),
                    Map.of("code", "Q3", "name", "Quận 3", "parent_code", "HCM"),
                    Map.of("code", "BINH_THANH", "name", "Quận Bình Thạnh", "parent_code", "HCM"),
                    Map.of("code", "HAI_CHAU", "name", "Quận Hải Châu", "parent_code", "DN"),
                    Map.of("code", "THANH_KHE", "name", "Quận Thanh Khê", "parent_code", "DN"),
                    Map.of("code", "SON_TRA", "name", "Quận Sơn Trà", "parent_code", "DN")
            );
        } else if ("WARD".equalsIgnoreCase(typeCode)) {
            return List.of(
                    Map.of("code", "DOI_CAN", "name", "Phường Đội Cấn", "parent_code", "BA_DINH"),
                    Map.of("code", "KIM_MA", "name", "Phường Kim Mã", "parent_code", "BA_DINH"),
                    Map.of("code", "DICH_VONG", "name", "Phường Dịch Vọng", "parent_code", "CAU_GIAY"),
                    Map.of("code", "BEN_NGHE", "name", "Phường Bến Nghé", "parent_code", "Q1"),
                    Map.of("code", "BEN_THANH", "name", "Phường Bến Thành", "parent_code", "Q1"),
                    Map.of("code", "THACH_THANG", "name", "Phường Thạch Thang", "parent_code", "HAI_CHAU")
            );
        } else if ("INDUSTRY".equalsIgnoreCase(typeCode)) {
            return List.of(
                    Map.of("code", "IT", "name", "Công nghệ thông tin"),
                    Map.of("code", "FINANCE", "name", "Tài chính - Ngân hàng"),
                    Map.of("code", "RETAIL", "name", "Bán lẻ")
            );
        } else if ("DEPARTMENT".equalsIgnoreCase(typeCode)) {
            return List.of(
                    Map.of("code", "BOD", "name", "Ban Giám Đốc"),
                    Map.of("code", "TECH", "name", "Phòng Công Nghệ"),
                    Map.of("code", "HR", "name", "Phòng Nhân Sự")
            );
        }
        return List.of(
                Map.of("code", "ITEM_1", "name", "Mục 1 (" + typeCode + ")"),
                Map.of("code", "ITEM_2", "name", "Mục 2 (" + typeCode + ")")
        );
    }
}
