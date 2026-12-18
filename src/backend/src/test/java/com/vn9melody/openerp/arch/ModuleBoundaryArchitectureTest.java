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
 * <p>Runs as a plain JUnit 5 test with no database and no Quarkus boot. The 10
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
 *   <li>Every {@code @Entity} in the 10 module packages is registered with
 *       {@code @RegisterEntity} using the owning module's {@link ModuleKey}
 *       value and the unified {@code public} schema (108 entities).</li>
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
    }

    private static final String MODULE_ROOT_PREFIX = "com.vn9melody.openerp.plugins.";
    private static final String ALLOWED_SPI_PREFIX = "com.vn9melody.openerp.plugins.spi.";
    private static final String ALLOWED_SDK_PREFIX = "com.vn9melody.openerp.plugin.sdk.";
    private static final String ALLOWED_CORE_PREFIX = "com.vn9melody.openerp.core.";
    private static final String ALLOWED_MODULES_PREFIX = "com.vn9melody.openerp.modules.";

    /** Entity count per module package after the Sprint 22 unified schema (108 total). */
    private static final Map<String, Integer> EXPECTED_ENTITY_COUNT = Map.of(
            "catalog", 8,
            "organization", 5,
            "employee", 17,
            "form", 4,
            "workflow", 6,
            "attendance", 21,
            "doctpl", 16,
            "inappnotification", 3,
            "office", 3,
            "inventory", 25);

    /**
     * Explicit cross-module allowlist. Empty: Sprint 22 W5 moved every
     * cross-module call to the SDK ports / in-process APIs / outbox, and the
     * compiled module classpath confirms 0 remaining references.
     */
    private static final Map<String, Set<String>> CROSS_MODULE_ALLOWLIST = Map.of();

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

    /** Permission-domain namespace owned by each module (ADR-S22-005). */
    private static final Map<ModuleKey, String> MODULE_PERMISSION_PREFIX = Map.of(
            ModuleKey.CATALOG, "catalog",
            ModuleKey.ORG_STRUCTURE, "organization",
            ModuleKey.EMPLOYEE, "employee",
            ModuleKey.FORM, "form",
            ModuleKey.WORKFLOW, "workflow",
            ModuleKey.ATTENDANCE, "attendance",
            ModuleKey.DOCUMENT_TEMPLATE, "doctpl",
            ModuleKey.IN_APP_NOTIFICATION, "in-app-notification",
            ModuleKey.OFFICE_WEBAPP, "office",
            ModuleKey.INVENTORY, "inventory");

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
    @DisplayName("Module classpath covers exactly the 10 business module packages and no cross-module references")
    void moduleBoundaryNoCrossModuleReferences() {
        assertTrue(moduleClasses.size() > 200,
                "Expected all 10 module libraries on the test classpath, found " + moduleClasses.size() + " classes");
        List<String> violations = new ArrayList<>();
        for (ModuleClass mc : moduleClasses) {
            assertNotNull(mc.moduleKey, "Unknown module package " + mc.packageName);
            Set<String> allowedTargets = CROSS_MODULE_ALLOWLIST.getOrDefault(
                    mc.moduleKey.value(), Set.of());
            for (String entry : mc.utf8) {
                for (Map.Entry<String, ModuleKey> target : MODULE_PACKAGES.entrySet()) {
                    if (target.getValue() == mc.moduleKey) {
                        continue;
                    }
                    String internalPrefix = MODULE_ROOT_PREFIX.replace('.', '/')
                            + target.getKey() + "/";
                    String dottedPrefix = MODULE_ROOT_PREFIX + target.getKey() + ".";
                    boolean referencesTarget = entry.contains(internalPrefix) || entry.contains(dottedPrefix);
                    if (referencesTarget && !allowedTargets.contains(target.getValue().value())) {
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
    @DisplayName("Every module @Entity has @RegisterEntity with owning moduleKey and schema 'public' (108 entities)")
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
                "Entity count per module must match the Sprint 22 unified schema baseline");
        assertEquals(108, entityNames.size(),
                "Expected 108 registered module entities (no leftover view entities)");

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
    @DisplayName("Every module JAX-RS resource package maps to its ModuleKey and all 10 modules expose resources")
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
        for (ModuleKey key : MODULE_PACKAGES.values()) {
            assertTrue(resourceCount.getOrDefault(key, 0) > 0,
                    "No JAX-RS resource mapped to module " + key.value());
        }
        assertEquals(10, resourceCount.size());
    }

    @Test
    @DisplayName("Module @RequirePermission codes and ModuleRegistry permissions are consistent and unique")
    void modulePermissionsMatchRegistry() {
        ModuleRegistry registry = new ModuleRegistry();
        Set<String> allPermissions = registry.allPermissions();
        assertEquals(96, allPermissions.size());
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
        assertEquals(10, MODULE_PERMISSION_PREFIX.size());

        // Cross-check module-to-package map against ModuleKey declarations.
        for (Map.Entry<String, ModuleKey> entry : MODULE_PACKAGES.entrySet()) {
            assertTrue(entry.getValue().packagePrefix().startsWith(MODULE_ROOT_PREFIX + entry.getKey() + "."),
                    "ModuleKey package prefix mismatch for " + entry.getKey());
            assertEquals(entry.getValue(),
                    registry.moduleForPackage(entry.getValue().packagePrefix() + "service").orElse(null));
        }
        assertEquals(10, registry.all().size());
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
