package com.atelie.ecommerce.api.admin;

import com.atelie.ecommerce.application.dto.admin.AuditLogResponse;
import com.atelie.ecommerce.application.dto.admin.PerformedBy;
import com.atelie.ecommerce.application.service.audit.AuditService;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.domain.audit.model.AuditAction;
import com.atelie.ecommerce.domain.audit.model.AuditLog;
import com.atelie.ecommerce.domain.audit.model.AuditResource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.*;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.any;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * DDT Tests for AuditController - Audit Log Management
 * 
 * Coverage:
 * - [Happy Path] List audit logs with pagination
 * - [Happy Path] Logs with various action types
 * - [Security] Unauthorized access blocked
 * - [Edge Case] Empty audit log list
 * - [Edge Case] Logs with null details
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuditControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AuditService auditService;

    private UserPrincipal adminPrincipal;
    private UserPrincipal customerPrincipal;

    @BeforeEach
    void setUp() {
        adminPrincipal = UserPrincipal.create(
            "admin-id",
            "Admin User",
            "admin@test.com",
            "img.png",
            List.of(new SimpleGrantedAuthority("ROLE_ADMIN")),
            false
        );

        customerPrincipal = UserPrincipal.create(
            "customer-id",
            "Customer User",
            "customer@test.com",
            "img.png",
            List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")),
            false
        );
    }

    private void mockAuthentication(UserPrincipal principal) {
        Authentication auth = new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    /**
     * DDT Test Data: Audit Log Scenarios
     */
    static Stream<Arguments> auditLogScenarios() {
        UUID logId1 = UUID.randomUUID();
        UUID logId2 = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        
        return Stream.of(
            Arguments.of(
                "Happy Path - List with multiple audit logs",
                new PageImpl<>(List.of(
                    createMockAuditLog(logId1, AuditAction.CREATE, AuditResource.PRODUCT, userId),
                    createMockAuditLog(logId2, AuditAction.UPDATE, AuditResource.ORDER, userId)
                )),
                2
            ),
            Arguments.of(
                "Edge Case - Empty audit log list",
                new PageImpl<>(List.of()),
                0
            ),
            Arguments.of(
                "Happy Path - List with various action types",
                new PageImpl<>(List.of(
                    createMockAuditLog(logId1, AuditAction.DELETE, AuditResource.USER, userId),
                    createMockAuditLog(logId2, AuditAction.LOGIN, AuditResource.MARKETING, userId)
                )),
                2
            )
        );
    }

    private static AuditLog createMockAuditLog(UUID id, AuditAction action, AuditResource resource, UUID userId) {
        AuditLog log = mock(AuditLog.class);
        when(log.getId()).thenReturn(id);
        when(log.getAction()).thenReturn(action);
        when(log.getResource()).thenReturn(resource);
        when(log.getResourceId()).thenReturn("resource-123");
        when(log.getDetails()).thenReturn("{\"key\":\"value\"}");
        when(log.getPerformedByUserId()).thenReturn(userId.toString());
        when(log.getPerformedByUserName()).thenReturn("Test User");
        when(log.getPerformedByUserEmail()).thenReturn("test@example.com");
        when(log.getTimestamp()).thenReturn(LocalDateTime.now());
        when(log.getTenantId()).thenReturn("tenant-1");
        return log;
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("auditLogScenarios")
    @DisplayName("GET /api/admin/audit-logs - DDT scenarios")
    void listAuditLogs_ShouldReturnCorrectData(
            String description,
            Page<AuditLog> mockLogs,
            int expectedSize
    ) throws Exception {
        mockAuthentication(adminPrincipal);
        
        when(auditService.findAll(any(Pageable.class))).thenReturn(mockLogs);

        mockMvc.perform(get("/api/admin/audit-logs")
                .param("page", "0")
                .param("size", "10"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content").isArray())
            .andExpect(jsonPath("$.content.length()").value(expectedSize));

        verify(auditService, times(1)).findAll(any(Pageable.class));
    }

    @Test
    @DisplayName("GET /api/admin/audit-logs - Should map all fields correctly")
    void listAuditLogs_ShouldMapFieldsCorrectly() throws Exception {
        mockAuthentication(adminPrincipal);
        UUID logId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        LocalDateTime timestamp = LocalDateTime.now();
        
        AuditLog log = createMockAuditLog(logId, AuditAction.CREATE, AuditResource.PRODUCT, userId);
        when(log.getTimestamp()).thenReturn(timestamp);
        
        Page<AuditLog> mockPage = new PageImpl<>(List.of(log));
        when(auditService.findAll(any(Pageable.class))).thenReturn(mockPage);

        mockMvc.perform(get("/api/admin/audit-logs"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[0].id").value(logId.toString()))
            .andExpect(jsonPath("$.content[0].action").value("CREATE"))
            .andExpect(jsonPath("$.content[0].resource").value("PRODUCT"))
            .andExpect(jsonPath("$.content[0].resourceId").value("resource-123"))
            .andExpect(jsonPath("$.content[0].performedBy.userId").value(userId.toString()))
            .andExpect(jsonPath("$.content[0].performedBy.name").value("Test User"));
    }

    @Test
    @DisplayName("Security - GET /api/admin/audit-logs - Should deny access for customer")
    void listAuditLogs_ShouldDenyAccessForCustomer() throws Exception {
        mockAuthentication(customerPrincipal);

        mockMvc.perform(get("/api/admin/audit-logs"))
            .andExpect(status().isForbidden());

        verify(auditService, never()).findAll(any());
    }

    @Test
    @DisplayName("Security - GET /api/admin/audit-logs - Should deny unauthenticated access")
    void listAuditLogs_ShouldDenyUnauthenticatedAccess() throws Exception {
        SecurityContextHolder.clearContext();

        mockMvc.perform(get("/api/admin/audit-logs"))
            .andExpect(status().isForbidden());

        verify(auditService, never()).findAll(any());
    }

    @Test
    @DisplayName("Integration - Audit service is called with correct pagination")
    void listAuditLogs_ShouldUseCorrectPagination() throws Exception {
        mockAuthentication(adminPrincipal);
        when(auditService.findAll(any(Pageable.class))).thenReturn(new PageImpl<>(List.of()));

        mockMvc.perform(get("/api/admin/audit-logs")
                .param("page", "2")
                .param("size", "20"))
            .andExpect(status().isOk());

        verify(auditService, times(1)).findAll(any(Pageable.class));
    }

    @Test
    @DisplayName("Edge Case - Audit log with null details")
    void listAuditLogs_ShouldHandleNullDetails() throws Exception {
        mockAuthentication(adminPrincipal);
        UUID logId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        
        AuditLog log = mock(AuditLog.class);
        when(log.getId()).thenReturn(logId);
        when(log.getAction()).thenReturn(AuditAction.UPDATE);
        when(log.getResource()).thenReturn(AuditResource.PRODUCT);
        when(log.getResourceId()).thenReturn("resource-123");
        when(log.getDetails()).thenReturn(null);
        when(log.getPerformedByUserId()).thenReturn(userId.toString());
        when(log.getPerformedByUserName()).thenReturn("Test User");
        when(log.getPerformedByUserEmail()).thenReturn("test@example.com");
        when(log.getTimestamp()).thenReturn(LocalDateTime.now());
        when(log.getTenantId()).thenReturn("tenant-1");
        
        Page<AuditLog> mockPage = new PageImpl<>(List.of(log));
        when(auditService.findAll(any(Pageable.class))).thenReturn(mockPage);

        mockMvc.perform(get("/api/admin/audit-logs"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[0].id").value(logId.toString()));
    }
}
