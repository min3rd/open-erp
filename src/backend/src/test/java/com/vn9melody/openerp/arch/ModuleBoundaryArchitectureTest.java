package com.vn9melody.openerp.arch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.core.module.ModuleDescriptor;
import com.vn9melody.openerp.core.module.ModuleKey;
import com.vn9melody.openerp.core.module.ModuleRegistry;
import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.jboss.jandex.AnnotationInstance;
import org.jboss.jandex.AnnotationTarget;
import org.jboss.jandex.AnnotationValue;
import org.jboss.jandex.ClassInfo;
import org.jboss.jandex.DotName;
import org.jboss.jandex.Index;
import org.jboss.jandex.Indexer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Sprint 22 / W10 — modular monolith module-boundary architecture test
 * (ADR-S22-002 §2.5, ADR-S22-003 §4.2, ADR-S22-005, DES-ARCH-S22-001 §2–§4,
 * DES-DB-S22-001 §9.3).
 *
 * <p>Runs as a plain JUnit 5 test with no database and no Quarkus boot. The 11
 * module libraries are discovered on the backend test classpath (the
 * {@code plugin-*-lib} jars or their {@code target/classes} directories),
 * indexed with Jandex (the same library Core's {@code EntityRegistryService}
 * uses) and byte-scanned through the class-file constant pool.</p>
 *
 * <p>Invariants enforced:</p>
 * <ul>
 *   <li>No cross-module class/package reference between any two business
 *       module packages {@code com.vn9melody.openerp.plugins.<a>.*}; only the
 *       SDK ({@code plugin.sdk.*}), persistence SPI
 *       ({@code plugins.spi.*}) and Core packages are shared.</li>
 *   <li>No legacy transport/schema artefacts in compiled module classes:
 *       no {@code PluginDataServiceGrpc}, {@code @GrpcService},
 *       {@code ManagedChannel}, {@code KafkaTemplate},
 *       {@code KafkaConsumer}, {@code producerSchema}, dynamic
 *       {@code tenant_*} schema strings or {@code api_*_v} view SQL
 *       constants.</li>
 *   <li>Every {@code @Entity} in the module packages is registered with
 *       {@code @RegisterEntity} using the owning module's {@link ModuleKey}
 *       value and the unified {@code public} schema. TASK-812 asserts the
 *       complete 11-module baseline: 149 entities (108 + 41 CRM) and 11 module
 *       resource packages (17 CRM JAX-RS resources).</li>
 *   <li>Every module JAX-RS {@code @Path} resource package maps to a
 *       {@link ModuleKey} and every {@code @RequirePermission} code exists in
 *       {@link ModuleRegistry}.</li>
 * </ul>
 */
class ModuleBoundaryArchitectureTest {

    /** Legacy Java package root per business module (matches ModuleKey.packagePrefix()). */
    private static final Map<String, ModuleKey> MODULE_PACKAGES = new LinkedHashMap<>();

    static {
        MODULE_PACKAGES.put("catalog", ModuleKey.CATALOG);
        MODULE_PACKAGES.put("organization", ModuleKey.ORG_STRUCTURE);
        MODULE_PACKAGES.put("employee", ModuleKey.EMPLOYEE);
        MODULE_PACKAGES.put("form", ModuleKey.FORM);
        MODULE_PACKAGES.put("workflow", ModuleKey.WORKFLOW);
        MODULE_PACKAGES.put("attendance", ModuleKey.ATTENDANCE);
        MODULE_PACKAGES.put("doctpl", ModuleKey.DOCUMENT_TEMPLATE);
        MODULE_PACKAGES.put("inappnotification", ModuleKey.IN_APP_NOTIFICATION);
        MODULE_PACKAGES.put("office", ModuleKey.OFFICE_WEBAPP);
        MODULE_PACKAGES.put("inventory", ModuleKey.INVENTORY);
        MODULE_PACKAGES.put("crm", ModuleKey.CRM);
        MODULE_PACKAGES.put("purchasing", ModuleKey.PURCHASING);
        MODULE_PACKAGES.put("accounting", ModuleKey.ACCOUNTING);
    }

    private static final String MODULE_ROOT_PREFIX = "com.vn9melody.openerp.plugins.";
    private static final String ALLOWED_SPI_PREFIX = "com.vn9melody.openerp.plugins.spi.";
    private static final String ALLOWED_SDK_PREFIX = "com.vn9melody.openerp.plugin.sdk.";
    private static final String ALLOWED_CORE_PREFIX = "com.vn9melody.openerp.core.";
    private static final String ALLOWED_MODULES_PREFIX = "com.vn9melody.openerp.modules.";

    /**
     * Entity count per module package after the Sprint 14 CRM addition to the
     * unified schema (11 modules / 149 total = 108 existing + 41 CRM).
     */
    private static final Map<String, Integer> EXPECTED_ENTITY_COUNT = Map.ofEntries(
            Map.entry("catalog", 8),
            Map.entry("organization", 5),
            Map.entry("employee", 17),
            Map.entry("form", 4),
            Map.entry("workflow", 6),
            Map.entry("attendance", 21),
            Map.entry("doctpl", 16),
            Map.entry("inappnotification", 3),
            Map.entry("office", 3),
            Map.entry("inventory", 25),
            Map.entry("crm", 41),
            Map.entry("purchasing", 41),
            Map.entry("accounting", 50));

    /**
     * Explicit cross-module reference allowlist keyed by
     * {@code "<sourceModule> -> <targetModule>"}. Values are fully-qualified
     * published API classes (nested records/types included via {@code $...})
     * that the source module may reference in compiled bytecode. CRM may only
     * reference the published {@code api/} contracts of {@code inventory},
     * {@code form} and {@code document-template}; any reference to an internal
     * package (e.g. {@code plugins.inventory.service},
     * {@code plugins.doctpl.entity}, {@code plugins.form.service}) fails the
     * boundary test. Other module pairs have no cross-module references.
     */
    private static final Map<String, Set<String>> CROSS_MODULE_ALLOWLIST = Map.ofEntries(
            Map.entry("crm -> inventory", Set.of(
                    "com.vn9melody.openerp.plugins.inventory.api.InventoryAvailabilityApi",
                    "com.vn9melody.openerp.plugins.inventory.api.InventoryReservationApi",
                    "com.vn9melody.openerp.plugins.inventory.api.InventoryVoucherApi")),
            Map.entry("crm -> form", Set.of(
                    "com.vn9melody.openerp.plugins.form.api.FormDefinitionQueryApi")),
            Map.entry("crm -> document-template", Set.of(
                    "com.vn9melody.openerp.plugins.doctpl.api.DocumentOutputApi",
                    "com.vn9melody.openerp.plugins.doctpl.api.DocumentEmailApi")),
            Map.entry("purchasing -> inventory", Set.of(
                    "com.vn9melody.openerp.plugins.inventory.api.InventoryPurchasingApi")),
            Map.entry("purchasing -> crm", Set.of(
                    "com.vn9melody.openerp.plugins.crm.api.CrmBackToBackDemandApi")),
            Map.entry("purchasing -> document-template", Set.of(
                    "com.vn9melody.openerp.plugins.doctpl.api.DocumentOutputApi",
                    "com.vn9melody.openerp.plugins.doctpl.api.DocumentEmailApi")),
            Map.entry("purchasing -> form", Set.of(
                    "com.vn9melody.openerp.plugins.form.api.FormDefinitionQueryApi")),
            Map.entry("purchasing -> workflow", Set.of(
                    "com.vn9melody.openerp.plugins.workflow.api.WorkflowPurchasingDefinitions")),
            Map.entry("accounting -> document-template", Set.of(
                    "com.vn9melody.openerp.plugins.doctpl.api.DocumentOutputApi",
                    "com.vn9melody.openerp.plugins.doctpl.api.DocumentEmailApi",
                    "com.vn9melody.openerp.plugins.doctpl.api.AccountingTemplateBootstrapApi")),
            Map.entry("accounting -> form", Set.of(
                    "com.vn9melody.openerp.plugins.form.api.FormDefinitionQueryApi")),
            Map.entry("accounting -> workflow", Set.of(
                    "com.vn9melody.openerp.plugins.workflow.api.WorkflowAccountingDefinitions",
                    "com.vn9melody.openerp.plugins.workflow.api.WorkflowAccountingBootstrapApi")),
            Map.entry("accounting -> crm", Set.of(
                    "com.vn9melody.openerp.plugins.crm.api.CrmAccountingLookupApi")),
            Map.entry("accounting -> purchasing", Set.of(
                    "com.vn9melody.openerp.plugins.purchasing.api.PurchasingAccountingLookupApi")));

    private static final List<String> FORBIDDEN_CLASS_TOKENS = List.of(
            "PluginDataServiceGrpc",
            "ManagedChannel",
            "GrpcService",
            "KafkaTemplate",
            "KafkaConsumer",
            "producerSchema");

    /**
     * Documented legacy-schema literal exceptions (class fully-qualified name ->
     * exact UTF-8 constants). <b>Zero entries in code paths that reach data
     * access.</b> The single entry below is the Sprint 13 governance endpoint
     * {@code GET /api/v1/inventory/governance/plugin-manifest}, which still
     * returns a legacy {@code schema_pattern} response field. It is not used
     * for any database access or schema resolution; changing its JSON payload
     * would alter an existing API contract, so it is tracked for PM/Architect
     * decision in TASK-697 instead of being silently removed by W10.
     */
    private static final Map<String, Set<String>> LEGACY_SCHEMA_LITERAL_EXCEPTIONS = Map.of(
            "com.vn9melody.openerp.plugins.inventory.service.ReportService",
            Set.of("^tenant_[0-9a-f]{8}_inventory$"));

    /** Permission-domain namespace owned by each module (ADR-S22-005; ADR-S14-001). */
    private static final Map<ModuleKey, String> MODULE_PERMISSION_PREFIX = Map.ofEntries(
            Map.entry(ModuleKey.CATALOG, "catalog"),
            Map.entry(ModuleKey.ORG_STRUCTURE, "organization"),
            Map.entry(ModuleKey.EMPLOYEE, "employee"),
            Map.entry(ModuleKey.FORM, "form"),
            Map.entry(ModuleKey.WORKFLOW, "workflow"),
            Map.entry(ModuleKey.ATTENDANCE, "attendance"),
            Map.entry(ModuleKey.DOCUMENT_TEMPLATE, "doctpl"),
            Map.entry(ModuleKey.IN_APP_NOTIFICATION, "in-app-notification"),
            Map.entry(ModuleKey.OFFICE_WEBAPP, "office"),
            Map.entry(ModuleKey.INVENTORY, "inventory"),
            Map.entry(ModuleKey.CRM, "crm"),
            Map.entry(ModuleKey.PURCHASING, "purchasing"),
            Map.entry(ModuleKey.ACCOUNTING, "accounting"));

    private static final Pattern API_VIEW_SQL =
            Pattern.compile("(?<![A-Za-z0-9_])api_[a-z0-9]+(?:_[a-z0-9]+)*_v(?![A-Za-z0-9_])");

    private static final Pattern PERMISSION_CODE =
            Pattern.compile("^[a-z0-9-]+:[a-z0-9-]+:[a-z0-9-]+$");

    private static final DotName ENTITY_ANN = DotName.createSimple("jakarta.persistence.Entity");
    private static final DotName REGISTER_ENTITY_ANN =
            DotName.createSimple("com.vn9melody.openerp.core.registry.RegisterEntity");
    private static final DotName PATH_ANN = DotName.createSimple("jakarta.ws.rs.Path");
    private static final DotName REQUIRE_PERMISSION_ANN =
            DotName.createSimple("com.vn9melody.openerp.plugin.sdk.runtime.RequirePermission");

    private static final class ModuleClass {
        final String className;
        final String packageName;
        final String packageSegment;
        final ModuleKey moduleKey;
        final byte[] bytes;
        final List<String> utf8;

        ModuleClass(String className, byte[] bytes, List<String> utf8) {
            this.className = className;
            this.packageName = className.substring(0, className.lastIndexOf('.'));
            this.packageSegment = packageSegment(packageName);
            this.moduleKey = MODULE_PACKAGES.get(this.packageSegment);
            this.bytes = bytes;
            this.utf8 = utf8;
        }
    }

    private static Index moduleIndex;
    private static List<ModuleClass> moduleClasses;
    private static Map<String, ModuleClass> moduleClassByName;

    @BeforeAll
    static void buildModuleIndex() throws IOException {
        moduleClasses = loadModuleClasses();
        moduleClassByName = new HashMap<>();
        Indexer indexer = new Indexer();
        for (ModuleClass mc : moduleClasses) {
            moduleClassByName.put(mc.className, mc);
            indexer.index(new ByteArrayInputStream(mc.bytes));
        }
        moduleIndex = indexer.complete();

        assertFalse(moduleClasses.isEmpty(), "No module classes found on the backend test classpath");
    }

    @Test
    @DisplayName("Module classpath covers exactly the 11 business module packages and no cross-module references")
    void moduleBoundaryNoCrossModuleReferences() {
        assertTrue(moduleClasses.size() > 200,
                "Expected all 11 module libraries on the test classpath, found " + moduleClasses.size() + " classes");
        List<String> violations = new ArrayList<>();
        for (ModuleClass mc : moduleClasses) {
            assertNotNull(mc.moduleKey, "Unknown module package " + mc.packageName);
            for (String entry : mc.utf8) {
                for (Map.Entry<String, ModuleKey> target : MODULE_PACKAGES.entrySet()) {
                    if (target.getValue() == mc.moduleKey) {
                        continue;
                    }
                    String internalPrefix = MODULE_ROOT_PREFIX.replace('.', '/')
                            + target.getKey() + "/";
                    String dottedPrefix = MODULE_ROOT_PREFIX + target.getKey() + ".";
                    boolean referencesTarget = entry.contains(internalPrefix) || entry.contains(dottedPrefix);
                    if (referencesTarget && !isAllowedCrossModuleReference(
                            mc.moduleKey.value(), target.getValue().value(), entry)) {
                        violations.add(mc.moduleKey.value() + " -> " + target.getValue().value()
                                + " in " + mc.className + " (" + entry + ")");
                    }
                }
            }
        }
        assertTrue(violations.isEmpty(),
                "Cross-module references are forbidden (use plugin.sdk ports/events/api):\n"
                        + String.join("\n", violations));
    }

    @Test
    @DisplayName("CRM cross-module allowlist is reference-specific: published api classes only, internal packages fail")
    void crmCrossModuleAllowlistIsReferenceSpecific() {
        for (String allowed : List.of(
                "com/vn9melody/openerp/plugins/inventory/api/InventoryAvailabilityApi",
                "com/vn9melody/openerp/plugins/inventory/api/InventoryAvailabilityApi$AvailabilityItem",
                "Lcom/vn9melody/openerp/plugins/inventory/api/InventoryReservationApi$ReserveRequest;",
                "com/vn9melody/openerp/plugins/inventory/api/InventoryVoucherApi",
                "com/vn9melody/openerp/plugins/form/api/FormDefinitionQueryApi",
                "com/vn9melody/openerp/plugins/form/api/FormDefinitionQueryApi$FormDefinitionSnapshot",
                "com/vn9melody/openerp/plugins/doctpl/api/DocumentOutputApi",
                "com/vn9melody/openerp/plugins/doctpl/api/DocumentOutputApi$RenderRequest",
                "com/vn9melody/openerp/plugins/doctpl/api/DocumentEmailApi",
                "com/vn9melody/openerp/plugins/doctpl/api/DocumentEmailApi$SendEmailCommand",
                "com.vn9melody.openerp.plugins.inventory.api.InventoryVoucherApi$ReturnInLine")) {
            assertTrue(isAllowedCrossModuleReference("crm", targetModuleOf(allowed), allowed),
                    "Published API reference must be allowed: " + allowed);
        }
        for (String forbidden : List.of(
                "com/vn9melody/openerp/plugins/inventory/service/InventoryPostingService",
                "com/vn9melody/openerp/plugins/inventory/repository/SkuRepository",
                "com/vn9melody/openerp/plugins/inventory/entity/Sku",
                "com/vn9melody/openerp/plugins/doctpl/entity/DocumentOutputSnapshot",
                "com/vn9melody/openerp/plugins/doctpl/service/OutputService",
                "com/vn9melody/openerp/plugins/form/service/FormService",
                "com/vn9melody/openerp/plugins/form/entity/FormDefinition",
                "com/vn9melody/openerp/plugins/workflow/service/WorkflowEngineService",
                "com/vn9melody/openerp/plugins/inventory/api/InventoryAvailabilityApiExtra")) {
            assertFalse(isAllowedCrossModuleReference("crm", targetModuleOf(forbidden), forbidden),
                    "Internal/non-API reference must be rejected: " + forbidden);
        }
        assertFalse(isAllowedCrossModuleReference("inventory", "crm",
                "com/vn9melody/openerp/plugins/crm/api/CrmErrorCode"),
                "Only CRM -> published api references are allowlisted");
    }

    private static String targetModuleOf(String entry) {
        String normalized = entry.replace('/', '.');
        for (Map.Entry<String, ModuleKey> entryKey : MODULE_PACKAGES.entrySet()) {
            if (normalized.contains(MODULE_ROOT_PREFIX + entryKey.getKey() + ".")) {
                return entryKey.getValue().value();
            }
        }
        throw new IllegalArgumentException("Cannot map reference to a module: " + entry);
    }

    /**
     * True when {@code entry} references only an allowlisted published API
     * class of {@code targetModule} (nested types via {@code $...} allowed).
     * The match must stop at a type-token boundary so a similarly named
     * internal class cannot pass.
     */
    static boolean isAllowedCrossModuleReference(String sourceModule, String targetModule,
                                                 String entry) {
        if (sourceModule == null || targetModule == null || entry == null) {
            return false;
        }
        Set<String> allowed = CROSS_MODULE_ALLOWLIST.getOrDefault(
                sourceModule + " -> " + targetModule, Set.of());
        if (allowed.isEmpty()) {
            return false;
        }
        for (String fqn : allowed) {
            if (containsTypeReference(entry, fqn)
                    || containsTypeReference(entry, fqn.replace('.', '/'))) {
                return true;
            }
        }
        return false;
    }

    private static boolean containsTypeReference(String entry, String typeName) {
        int from = 0;
        while (true) {
            int index = entry.indexOf(typeName, from);
            if (index < 0) {
                return false;
            }
            int end = index + typeName.length();
            if (end == entry.length()) {
                return true;
            }
            char next = entry.charAt(end);
            boolean boundary = !(Character.isLetterOrDigit(next) || next == '_' || next == '/');
            if (boundary) {
                return true;
            }
            from = index + 1;
        }
    }

    @Test
    @DisplayName("Compiled module classes contain no legacy gRPC/Kafka/schema/API-view references")
    void moduleClassesHaveNoLegacyTransportOrSchemaConstants() {
        List<String> violations = new ArrayList<>();
        for (ModuleClass mc : moduleClasses) {
            for (String entry : mc.utf8) {
                for (String token : FORBIDDEN_CLASS_TOKENS) {
                    if (entry.contains(token)) {
                        violations.add(mc.moduleKey.value() + " forbidden token '" + token + "' in "
                                + mc.className + " (" + entry + ")");
                    }
                }
                if (isDynamicTenantSchema(entry)
                        && !LEGACY_SCHEMA_LITERAL_EXCEPTIONS
                                .getOrDefault(mc.className, Set.of()).contains(entry)) {
                    violations.add(mc.moduleKey.value() + " dynamic tenant schema literal in "
                            + mc.className + " (" + entry + ")");
                }
                if (API_VIEW_SQL.matcher(entry).find()) {
                    violations.add(mc.moduleKey.value() + " api_*_v view reference in "
                            + mc.className + " (" + entry + ")");
                }
            }
        }
        assertTrue(violations.isEmpty(),
                "Legacy gRPC/Kafka/schema/view artefacts found in compiled module classes:\n"
                        + String.join("\n", violations));
    }

    @Test
    @DisplayName("Every module @Entity has @RegisterEntity with owning moduleKey and schema 'public' (149 entities)")
    void everyModuleEntityRegisteredWithPublicSchema() {
        ModuleRegistry registry = new ModuleRegistry();
        Map<String, Integer> perModule = new LinkedHashMap<>();
        Set<String> entityNames = new HashSet<>();

        for (AnnotationInstance entity : moduleIndex.getAnnotations(ENTITY_ANN)) {
            if (entity.target() == null || entity.target().kind() != AnnotationTarget.Kind.CLASS) {
                continue;
            }
            ClassInfo ci = entity.target().asClass();
            String className = ci.name().toString();
            if (!className.startsWith(MODULE_ROOT_PREFIX)) {
                continue;
            }
            String entityPackage = className.substring(0, className.lastIndexOf('.'));
            String segment = packageSegment(entityPackage);
            ModuleKey key = MODULE_PACKAGES.get(segment);
            assertNotNull(key, "Entity outside a known module package: " + className);
            assertTrue(entityNames.add(className), "Duplicate entity class " + className);

            AnnotationInstance register = ci.annotation(REGISTER_ENTITY_ANN);
            assertNotNull(register,
                    "Missing @RegisterEntity on module @Entity " + className);

            AnnotationValue moduleKeyValue = register.value("moduleKey");
            assertNotNull(moduleKeyValue, "Missing moduleKey on @RegisterEntity for " + className);
            assertEquals(key.value(), moduleKeyValue.asString(),
                    "Wrong moduleKey on " + className);

            AnnotationValue schemaValue = register.value("schema");
            String schema = schemaValue == null ? "public" : schemaValue.asString();
            assertEquals("public", schema, "Entity " + className + " must use unified schema public");

            AnnotationValue tableValue = register.value("table");
            assertNotNull(tableValue, "Missing table on @RegisterEntity for " + className);
            assertFalse(tableValue.asString().isBlank(), "Blank table on @RegisterEntity for " + className);

            assertNotNull(registry.find(key.value()).orElse(null), "Missing registry descriptor for " + key.value());
            perModule.merge(segment, 1, Integer::sum);
        }

        assertEquals(EXPECTED_ENTITY_COUNT, perModule,
                "Entity count per module must match the 13-module unified schema baseline (240 total)");
        assertEquals(41, perModule.get("crm"),
                "TASK-812: CRM must register its 41 @RegisterEntity entities");
        assertEquals(41, perModule.get("purchasing"),
                "TASK-830: Purchasing must register its 41 @RegisterEntity entities");
        assertEquals(50, perModule.get("accounting"),
                "TASK-837: Accounting must register its 50 @RegisterEntity entities");
        assertEquals(240, entityNames.size(),
                "Expected 240 registered module entities (190 existing + 50 Accounting)");

        // Reverse check: every @RegisterEntity in a module package is a real JPA @Entity.
        for (AnnotationInstance register : moduleIndex.getAnnotations(REGISTER_ENTITY_ANN)) {
            if (register.target() == null || register.target().kind() != AnnotationTarget.Kind.CLASS) {
                continue;
            }
            ClassInfo ci = register.target().asClass();
            if (!ci.name().toString().startsWith(MODULE_ROOT_PREFIX)) {
                continue;
            }
            assertNotNull(ci.annotation(ENTITY_ANN),
                    "@RegisterEntity without @Entity in module package: " + ci.name());
        }
    }

    @Test
    @DisplayName("Every module JAX-RS resource package maps to its ModuleKey and all 11 modules expose resources")
    void moduleResourcesMapToModuleKey() {
        ModuleRegistry registry = new ModuleRegistry();
        Map<ModuleKey, Integer> resourceCount = new EnumMap<>(ModuleKey.class);
        for (AnnotationInstance path : moduleIndex.getAnnotations(PATH_ANN)) {
            if (path.target() == null || path.target().kind() != AnnotationTarget.Kind.CLASS) {
                continue;
            }
            ClassInfo ci = path.target().asClass();
            String className = ci.name().toString();
            if (!className.startsWith(MODULE_ROOT_PREFIX)) {
                continue;
            }
            String resourcePackage = className.substring(0, className.lastIndexOf('.'));
            String segment = packageSegment(resourcePackage);
            ModuleKey expected = MODULE_PACKAGES.get(segment);
            assertNotNull(expected, "Resource outside a known module package: " + className);
            ModuleKey mapped = registry.moduleForPackage(resourcePackage).orElse(null);
            assertEquals(expected, mapped, "ModuleAccessFilter package mapping mismatch for " + className);
            assertTrue(resourcePackage.startsWith(expected.packagePrefix()),
                    "Resource package not under ModuleKey prefix: " + className);
            resourceCount.merge(expected, 1, Integer::sum);
        }
        for (Map.Entry<String, ModuleKey> entry : MODULE_PACKAGES.entrySet()) {
            assertTrue(resourceCount.getOrDefault(entry.getValue(), 0) > 0,
                    "No JAX-RS resource mapped to module " + entry.getValue().value());
        }
        assertEquals(17, resourceCount.getOrDefault(ModuleKey.CRM, 0),
                "TASK-812: CRM must expose its 17 JAX-RS resource classes");
        assertEquals(4, resourceCount.getOrDefault(ModuleKey.PURCHASING, 0),
                "TASK-833/834: Purchasing must expose its 4 JAX-RS resource classes");
        assertEquals(7, resourceCount.getOrDefault(ModuleKey.ACCOUNTING, 0),
                "TASK-840/841 + Sprint 17 v2: Accounting must expose its 7 JAX-RS resource classes");
        assertEquals(13, resourceCount.size());
    }

    @Test
    @DisplayName("Module @RequirePermission codes and ModuleRegistry permissions are consistent and unique")
    void modulePermissionsMatchRegistry() {
        ModuleRegistry registry = new ModuleRegistry();
        Set<String> allPermissions = registry.allPermissions();
        assertEquals(256, allPermissions.size());
        for (String permission : allPermissions) {
            assertNotNull(permission);
            assertFalse(permission.isBlank());
            assertTrue(PERMISSION_CODE.matcher(permission).matches(),
                    "Malformed permission code " + permission);
        }

        Set<String> knownPermissions = new HashSet<>(allPermissions);
        List<String> unknown = new ArrayList<>();
        int checked = 0;
        for (AnnotationInstance annotation : moduleIndex.getAnnotations(REQUIRE_PERMISSION_ANN)) {
            AnnotationTarget target = annotation.target();
            String declaringClass;
            if (target.kind() == AnnotationTarget.Kind.CLASS) {
                declaringClass = target.asClass().name().toString();
            } else if (target.kind() == AnnotationTarget.Kind.METHOD) {
                declaringClass = target.asMethod().declaringClass().name().toString();
            } else {
                continue;
            }
            if (!declaringClass.startsWith(MODULE_ROOT_PREFIX)) {
                continue;
            }
            AnnotationValue value = annotation.value("value");
            assertNotNull(value, "Blank @RequirePermission on " + declaringClass);
            checked++;
            if (!knownPermissions.contains(value.asString())) {
                unknown.add(declaringClass + " -> " + value.asString());
            }
        }
        assertTrue(checked > 0, "No @RequirePermission annotations found in module classes");
        assertTrue(unknown.isEmpty(),
                "Module @RequirePermission codes missing from ModuleRegistry:\n" + String.join("\n", unknown));

        // Every permission belongs to its module's namespace (or the Core module-admin namespace).
        for (ModuleDescriptor descriptor : registry.all()) {
            String prefix = MODULE_PERMISSION_PREFIX.get(descriptor.key());
            assertNotNull(prefix, "Missing permission namespace for " + descriptor.key());
            assertFalse(descriptor.permissions().isEmpty(),
                    "Module has no permissions: " + descriptor.key().value());
            for (String permission : descriptor.permissions()) {
                assertTrue(permission.startsWith(prefix + ":"),
                        "Permission " + permission + " outside module namespace " + prefix);
            }
        }
        for (String permission : ModuleRegistry.CORE_PERMISSIONS) {
            assertTrue(permission.startsWith("core:module:"), permission);
        }
        assertEquals(13, MODULE_PERMISSION_PREFIX.size());

        // Cross-check module-to-package map against ModuleKey declarations.
        for (Map.Entry<String, ModuleKey> entry : MODULE_PACKAGES.entrySet()) {
            assertTrue(entry.getValue().packagePrefix().startsWith(MODULE_ROOT_PREFIX + entry.getKey() + "."),
                    "ModuleKey package prefix mismatch for " + entry.getKey());
            assertEquals(entry.getValue(),
                    registry.moduleForPackage(entry.getValue().packagePrefix() + "service").orElse(null));
        }
        assertEquals(13, registry.all().size());
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private static String packageSegment(String packageName) {
        if (packageName == null || !packageName.startsWith(MODULE_ROOT_PREFIX)) {
            return "";
        }
        String rest = packageName.substring(MODULE_ROOT_PREFIX.length());
        int dot = rest.indexOf('.');
        return dot < 0 ? rest : rest.substring(0, dot);
    }

    private static boolean isModuleClass(String className) {
        if (!className.startsWith(MODULE_ROOT_PREFIX) || className.startsWith(ALLOWED_SPI_PREFIX)) {
            return false;
        }
        String segment = packageSegment(className.substring(0, className.lastIndexOf('.')));
        return MODULE_PACKAGES.containsKey(segment);
    }

    private static List<ModuleClass> loadModuleClasses() throws IOException {
        Set<String> classNames = new LinkedHashSet<>();
        String classpath = System.getProperty("surefire.test.class.path");
        if (classpath == null || classpath.isBlank()) {
            classpath = System.getProperty("java.class.path", "");
        }
        for (String entry : classpath.split(Pattern.quote(File.pathSeparator))) {
            if (entry == null || entry.isBlank()) {
                continue;
            }
            Path path = Paths.get(entry);
            if (!Files.exists(path)) {
                continue;
            }
            if (Files.isDirectory(path)) {
                Path root = path.resolve("com/vn9melody/openerp/plugins");
                if (!Files.isDirectory(root)) {
                    continue;
                }
                try (Stream<Path> stream = Files.walk(root)) {
                    stream.filter(Files::isRegularFile)
                            .filter(p -> p.toString().endsWith(".class"))
                            .forEach(p -> {
                                String relative = path.relativize(p).toString()
                                        .replace(File.separatorChar, '/');
                                String className = relative.substring(0,
                                        relative.length() - ".class".length()).replace('/', '.');
                                if (isModuleClass(className)) {
                                    classNames.add(className);
                                }
                            });
                }
            } else if (Files.isRegularFile(path) && path.toString().endsWith(".jar")) {
                try (JarFile jar = new JarFile(path.toFile())) {
                    var entries = jar.entries();
                    while (entries.hasMoreElements()) {
                        JarEntry jarEntry = entries.nextElement();
                        String name = jarEntry.getName();
                        if (jarEntry.isDirectory() || !name.endsWith(".class")
                                || !name.startsWith("com/vn9melody/openerp/plugins/")) {
                            continue;
                        }
                        String className = name.substring(0, name.length() - ".class".length())
                                .replace('/', '.');
                        if (isModuleClass(className)) {
                            classNames.add(className);
                        }
                    }
                }
            }
        }

        ClassLoader classLoader = ModuleBoundaryArchitectureTest.class.getClassLoader();
        List<ModuleClass> result = new ArrayList<>();
        for (String className : classNames) {
            String resource = className.replace('.', '/') + ".class";
            try (InputStream in = classLoader.getResourceAsStream(resource)) {
                if (in == null) {
                    continue;
                }
                byte[] bytes = in.readAllBytes();
                result.add(new ModuleClass(className, bytes, readConstantPoolUtf8(bytes)));
            }
        }
        result.sort((a, b) -> a.className.compareTo(b.className));
        return result;
    }

    /** Minimal class-file constant-pool reader that returns every CONSTANT_Utf8 entry. */
    private static List<String> readConstantPoolUtf8(byte[] classBytes) throws IOException {
        List<String> strings = new ArrayList<>();
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(classBytes))) {
            int magic = in.readInt();
            if (magic != 0xCAFEBABE) {
                throw new IOException("Invalid class file magic");
            }
            in.readUnsignedShort(); // minor
            in.readUnsignedShort(); // major
            int count = in.readUnsignedShort();
            for (int i = 1; i < count; i++) {
                int tag = in.readUnsignedByte();
                switch (tag) {
                    case 1 -> strings.add(in.readUTF());
                    case 3, 4 -> in.skipBytes(4);
                    case 5, 6 -> {
                        in.skipBytes(8);
                        i++;
                    }
                    case 7, 8, 16, 19, 20 -> in.skipBytes(2);
                    case 9, 10, 11, 12, 17, 18 -> in.skipBytes(4);
                    case 15 -> in.skipBytes(3);
                    default -> throw new IOException("Unsupported constant pool tag " + tag);
                }
            }
        }
        return strings;
    }

    /**
     * True when a compiled string constant looks like a per-tenant schema
     * prefix (e.g. {@code tenant_<id8>_<plugin>}) rather than a tenant_id
     * column or response key.
     */
    private static boolean isDynamicTenantSchema(String value) {
        int index = 0;
        while ((index = value.indexOf("tenant_", index)) >= 0) {
            String suffix = value.substring(index + "tenant_".length());
            if (suffix.isEmpty()
                    || Character.isDigit(suffix.charAt(0))
                    || suffix.startsWith("[")
                    || suffix.startsWith("%")
                    || suffix.startsWith("{")
                    || suffix.startsWith("$")
                    || suffix.startsWith("<")) {
                return true;
            }
            index += "tenant_".length();
        }
        return false;
    }
}
