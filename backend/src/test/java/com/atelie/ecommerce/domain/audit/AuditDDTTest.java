package com.atelie.ecommerce.domain.audit;

import com.atelie.ecommerce.domain.audit.model.AuditAction;
import com.atelie.ecommerce.domain.audit.model.AuditLog;
import com.atelie.ecommerce.domain.audit.model.AuditResource;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class AuditDDTTest {

    @Test
    void auditAction_AllValues_Exist() {
        assertNotNull(AuditAction.CREATE);
        assertNotNull(AuditAction.UPDATE);
        assertNotNull(AuditAction.DELETE);
        assertNotNull(AuditAction.LOGIN);
        assertNotNull(AuditAction.LOGOUT);
    }

    @Test
    void auditResource_AllValues_Exist() {
        assertNotNull(AuditResource.PRODUCT);
        assertNotNull(AuditResource.ORDER);
        assertNotNull(AuditResource.CONFIG);
        assertNotNull(AuditResource.USER);
        assertNotNull(AuditResource.TENANT);
        assertNotNull(AuditResource.MARKETING);
    }

    @Test
    void auditLog_Builder_CreatesInstance() {
        UUID id = UUID.randomUUID();
        String resourceId = UUID.randomUUID().toString();
        LocalDateTime timestamp = LocalDateTime.now();

        AuditLog log = AuditLog.builder()
                .id(id)
                .action(AuditAction.CREATE)
                .resource(AuditResource.PRODUCT)
                .resourceId(resourceId)
                .details("Product created")
                .performedByUserId(UUID.randomUUID().toString())
                .performedByUserName("Admin")
                .performedByUserEmail("admin@test.com")
                .tenantId(UUID.randomUUID().toString())
                .timestamp(timestamp)
                .build();

        assertNotNull(log);
        assertEquals(id, log.getId());
        assertEquals(AuditAction.CREATE, log.getAction());
        assertEquals(AuditResource.PRODUCT, log.getResource());
        assertEquals(resourceId, log.getResourceId());
        assertEquals("Product created", log.getDetails());
        assertNotNull(log.getPerformedByUserId());
    }

    @Test
    void auditLog_Getters_ReturnValues() {
        UUID id = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        String resourceId = UUID.randomUUID().toString();
        LocalDateTime timestamp = LocalDateTime.now();

        AuditLog log = AuditLog.builder()
                .id(id)
                .action(AuditAction.UPDATE)
                .resource(AuditResource.ORDER)
                .resourceId(resourceId)
                .details("Order updated")
                .performedByUserId(userId.toString())
                .performedByUserName("Staff")
                .performedByUserEmail("staff@test.com")
                .tenantId(userId.toString())
                .timestamp(timestamp)
                .build();

        assertEquals(id, log.getId());
        assertEquals(AuditAction.UPDATE, log.getAction());
        assertEquals(AuditResource.ORDER, log.getResource());
        assertEquals(resourceId, log.getResourceId());
        assertEquals("Order updated", log.getDetails());
        assertEquals(userId.toString(), log.getPerformedByUserId());
        assertEquals("Staff", log.getPerformedByUserName());
        assertEquals("staff@test.com", log.getPerformedByUserEmail());
        assertEquals(userId.toString(), log.getTenantId());
        assertEquals(timestamp, log.getTimestamp());
    }

    @Test
    void auditLog_DeleteAction_LOGOUTTracksBothUserAndAdmin() {
        AuditLog userLogout = AuditLog.builder()
                .id(UUID.randomUUID())
                .action(AuditAction.LOGOUT)
                .resource(AuditResource.USER)
                .resourceId(UUID.randomUUID().toString())
                .performedByUserId(UUID.randomUUID().toString())
                .performedByUserName("Customer")
                .performedByUserEmail("customer@test.com")
                .build();

        assertEquals(AuditAction.LOGOUT, userLogout.getAction());
        assertEquals(AuditResource.USER, userLogout.getResource());

        AuditLog adminLogout = AuditLog.builder()
                .id(UUID.randomUUID())
                .action(AuditAction.LOGOUT)
                .resource(AuditResource.CONFIG)
                .resourceId("admin-session")
                .performedByUserId(UUID.randomUUID().toString())
                .performedByUserName("Admin")
                .performedByUserEmail("admin@test.com")
                .build();

        assertEquals(AuditAction.LOGOUT, adminLogout.getAction());
    }
}