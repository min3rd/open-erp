package com.vn9melody.openerp.plugins.employee.service;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.OffboardingResult;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class EmployeeGovernanceClientTest {

    @Test
    void mapsTypedGovernanceResponse() {
        OffboardingResult response = OffboardingResult.newBuilder()
                .setLastOwner(true).setLastAdmin(false).setPlatformRole(true)
                .setOwnerCount(1).setAdminCount(3)
                .addPlatformRoles("SUPER_ADMIN")
                .setCode("OK")
                .build();
        EmployeeGovernanceClient.Decision decision = EmployeeGovernanceClient.fromProto(response);
        Assertions.assertTrue(decision.lastOwner());
        Assertions.assertFalse(decision.lastAdmin());
        Assertions.assertTrue(decision.platformRole());
        Assertions.assertEquals(1, decision.ownerCount());
        Assertions.assertEquals(3, decision.adminCount());
        Assertions.assertEquals(List.of("SUPER_ADMIN"), decision.platformRoles());
    }

    @Test
    void rejectsMissingData() throws Exception {
        ApiException error = Assertions.assertThrows(ApiException.class,
            () -> EmployeeGovernanceClient.fromProto(null));

        Assertions.assertEquals("EMPLOYEE_GOVERNANCE_CHECK_UNAVAILABLE", error.getErrorCode());
    }
}
