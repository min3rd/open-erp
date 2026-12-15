package com.vn9melody.openerp.plugin.sdk.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.protobuf.Descriptors.Descriptor;
import com.google.protobuf.Descriptors.EnumDescriptor;
import com.google.protobuf.Descriptors.FieldDescriptor;
import com.google.protobuf.Descriptors.FileDescriptor;
import com.google.protobuf.Descriptors.ServiceDescriptor;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.CrossPluginV1;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/**
 * Verifies that the single canonical proto is code-complete and that protoc
 * generated typed stubs for every service/rpc in DES-API-S21-001 1.7 section
 * 20.1. Pure descriptor test: no database, no network.
 */
class CrossPluginProtoContractTest {

    private static final FileDescriptor FILE = CrossPluginV1.getDescriptor();

    @Test
    void canonicalProtoIsSingleFileWithExpectedPackage() {
        assertEquals("cross_plugin_v1.proto", FILE.getName());
        assertEquals("openerp.crossplugin.v1", FILE.getPackage());
        assertEquals("com.vn9melody.openerp.plugin.sdk.crossplugin.v1",
                FILE.getOptions().getJavaPackage());
        assertTrue(FILE.getOptions().getJavaMultipleFiles());
    }

    @Test
    void allDesignServicesAndRpcsAreGenerated() {
        Map<String, List<String>> expected = new LinkedHashMap<>();
        expected.put("PluginHealthService", List.of("Ping"));
        expected.put("CrossPluginCommandService", List.of("Enqueue", "GetStatus", "Dispatch"));
        expected.put("CrossPluginOpsService", List.of("Replay"));
        expected.put("WorkflowCommandService", List.of("CreateInstance", "Act"));
        expected.put("WorkflowQueryService", List.of("GetInstance"));
        expected.put("WorkflowOpsService", List.of("ScanSla", "BootstrapTenant"));
        expected.put("EmployeeQueryService", List.of("OffboardingCheck"));
        expected.put("TenantAdminQueryService", List.of("List", "ListActiveTenants"));
        expected.put("ScopeProjectionService", List.of("Upsert", "Delete", "ReplaceClosure", "Rebuild"));
        expected.put("DocumentVerifyService", List.of("Verify"));
        expected.put("NotificationCommandService", List.of("NotifyOnboarding"));
        expected.put("PluginCrossPluginDataService", List.of("GetEmployeeAssignment", "GetFormResponse"));

        assertEquals(List.copyOf(expected.keySet()), serviceNames(FILE));
        int rpcTotal = 0;
        for (Map.Entry<String, List<String>> entry : expected.entrySet()) {
            ServiceDescriptor service = FILE.findServiceByName(entry.getKey());
            assertNotNull(service, "missing service " + entry.getKey());
            assertEquals(entry.getValue(),
                    service.getMethods().stream().map(m -> m.getName()).collect(Collectors.toList()),
                    "rpc mismatch for " + entry.getKey());
            rpcTotal += service.getMethods().size();
        }
        assertEquals(21, rpcTotal);
    }

    @Test
    void enumsAndEventDeliveryOneofAreTyped() {
        assertEquals(List.of("WRITE_STATUS_UNSPECIFIED", "PENDING", "APPLIED", "FAILED", "NOT_FOUND"),
                enumValues("WriteStatus"));
        assertEquals(List.of("TASK_ACTION_UNSPECIFIED", "APPROVE", "REJECT", "DELEGATE", "CLAIM"),
                enumValues("TaskActionKind"));
        assertEquals(List.of("NOTIFY_LEVEL_UNSPECIFIED", "INFO", "WARN"), enumValues("NotifyLevel"));

        Descriptor envelope = FILE.findMessageTypeByName("EventDeliveryEnvelope");
        assertNotNull(envelope);
        assertEquals(1, envelope.getOneofs().size());
        assertEquals("payload", envelope.getOneofs().get(0).getName());
        Set<String> oneofFields = envelope.getOneofs().get(0).getFields().stream()
                .map(FieldDescriptor::getName).collect(Collectors.toSet());
        assertEquals(Set.of("workflow_instance_completed", "form_entity_write_requested",
                "plugin_business_event"), oneofFields);
    }

    @Test
    void noDataPlaneMessageCarriesSqlOrDescriptorStrings() {
        Set<String> forbidden = Set.of("query", "query_id", "sql", "table", "column", "descriptor");
        for (Descriptor message : FILE.getMessageTypes()) {
            for (FieldDescriptor field : message.getFields()) {
                assertFalse(forbidden.contains(field.getName().toLowerCase()),
                        message.getName() + "." + field.getName() + " is a string descriptor field");
            }
        }
    }

    private static List<String> serviceNames(FileDescriptor file) {
        return file.getServices().stream().map(ServiceDescriptor::getName).collect(Collectors.toList());
    }

    private static List<String> enumValues(String name) {
        EnumDescriptor descriptor = FILE.findEnumTypeByName(name);
        assertNotNull(descriptor, "missing enum " + name);
        return descriptor.getValues().stream().map(v -> v.getName()).collect(Collectors.toList());
    }
}
