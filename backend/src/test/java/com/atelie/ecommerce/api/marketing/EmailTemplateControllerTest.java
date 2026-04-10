package com.atelie.ecommerce.api.marketing;

import com.atelie.ecommerce.application.dto.marketing.EmailTemplateRequest;
import com.atelie.ecommerce.application.dto.marketing.EmailTemplateResponse;
import com.atelie.ecommerce.application.service.marketing.EmailTemplateService;
import com.atelie.ecommerce.domain.marketing.model.EmailTemplate;
import com.atelie.ecommerce.application.security.UserPrincipal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.*;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * DDT Tests for EmailTemplateController - Email Template Management
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class EmailTemplateControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private EmailTemplateService templateService;

    private UserPrincipal adminPrincipal;
    private UserPrincipal employeePrincipal;
    private UserPrincipal customerPrincipal;

    @BeforeEach
    void setUp() {
        adminPrincipal = UserPrincipal.create(
            "admin-id", "Admin User", "admin@test.com", "img.png",
            List.of(new SimpleGrantedAuthority("ROLE_ADMIN")), false
        );

        employeePrincipal = UserPrincipal.create(
            "employee-id", "Employee User", "employee@test.com", "img.png",
            List.of(new SimpleGrantedAuthority("ROLE_EMPLOYEE")), false
        );

        customerPrincipal = UserPrincipal.create(
            "customer-id", "Customer User", "customer@test.com", "img.png",
            List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")), false
        );
    }

    private void mockAuthentication(UserPrincipal principal) {
        Authentication auth = new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    private void clearAuthentication() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("GET /api/marketing/email-templates - Should return templates")
    void listAll_ShouldReturnTemplates() throws Exception {
        mockAuthentication(adminPrincipal);

        when(templateService.getAllTemplates(any(Pageable.class)))
            .thenReturn(new PageImpl<>(List.of()));

        mockMvc.perform(get("/api/marketing/email-templates"))
            .andExpect(status().isOk());

        verify(templateService, times(1)).getAllTemplates(any(Pageable.class));
    }

    @Test
    @DisplayName("GET /api/marketing/email-templates/{id} - Should return template by ID")
    void getById_ShouldReturnTemplate() throws Exception {
        mockAuthentication(adminPrincipal);
        UUID templateId = UUID.randomUUID();

        EmailTemplate template = mock(EmailTemplate.class);
        when(template.getId()).thenReturn(templateId);
        when(templateService.getTemplateById(templateId)).thenReturn(template);

        mockMvc.perform(get("/api/marketing/email-templates/{id}", templateId))
            .andExpect(status().isOk());

        verify(templateService, times(1)).getTemplateById(templateId);
    }

    static Stream<Arguments> createTemplateScenarios() {
        return Stream.of(
            Arguments.of("Happy Path - Welcome template", "Bem-vindo!", "Olá {{name}}, bem-vindo!"),
            Arguments.of("Happy Path - Order confirmation", "Pedido Confirmado", "Seu pedido {{order}} foi confirmado."),
            Arguments.of("Edge Case - Minimal template", "Test", "Content")
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("createTemplateScenarios")
    @DisplayName("POST /api/marketing/email-templates - DDT scenarios")
    void create_ShouldSucceed(String description, String subject, String content) throws Exception {
        mockAuthentication(adminPrincipal);

        EmailTemplate template = mock(EmailTemplate.class);
        when(template.getId()).thenReturn(UUID.randomUUID());
        when(templateService.saveTemplate(any(EmailTemplate.class))).thenReturn(template);

        mockMvc.perform(post("/api/marketing/email-templates")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"subject\":\"" + subject + "\",\"content\":\"" + content + "\"}"))
            .andExpect(status().isCreated());

        verify(templateService, times(1)).saveTemplate(any(EmailTemplate.class));
    }

    @Test
    @DisplayName("PUT /api/marketing/email-templates/{id} - Should update template")
    void update_ShouldSucceed() throws Exception {
        mockAuthentication(adminPrincipal);
        UUID templateId = UUID.randomUUID();

        EmailTemplate template = mock(EmailTemplate.class);
        when(template.getId()).thenReturn(templateId);
        when(templateService.saveTemplate(any(EmailTemplate.class))).thenReturn(template);

        mockMvc.perform(put("/api/marketing/email-templates/{id}", templateId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"subject\":\"Updated\",\"content\":\"Updated content\"}"))
            .andExpect(status().isOk());

        verify(templateService, times(1)).saveTemplate(any(EmailTemplate.class));
    }

    @Test
    @DisplayName("DELETE /api/marketing/email-templates/{id} - Should delete template")
    void delete_ShouldSucceed() throws Exception {
        mockAuthentication(adminPrincipal);
        UUID templateId = UUID.randomUUID();

        doNothing().when(templateService).deleteTemplate(templateId);

        mockMvc.perform(delete("/api/marketing/email-templates/{id}", templateId))
            .andExpect(status().isNoContent());

        verify(templateService, times(1)).deleteTemplate(templateId);
    }

    @Test
    @DisplayName("Security - GET /api/marketing/email-templates - Should deny customer access")
    void listAll_ShouldDenyCustomerAccess() throws Exception {
        mockAuthentication(customerPrincipal);

        mockMvc.perform(get("/api/marketing/email-templates"))
            .andExpect(status().isForbidden());

        verify(templateService, never()).getAllTemplates(any());
    }

    @Test
    @DisplayName("Security - GET /api/marketing/email-templates - Should deny unauthenticated access")
    void listAll_ShouldDenyUnauthenticatedAccess() throws Exception {
        clearAuthentication();

        mockMvc.perform(get("/api/marketing/email-templates"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Integration - Employee can access templates")
    void listAll_EmployeeCanAccess() throws Exception {
        mockAuthentication(employeePrincipal);

        when(templateService.getAllTemplates(any(Pageable.class)))
            .thenReturn(new PageImpl<>(List.of()));

        mockMvc.perform(get("/api/marketing/email-templates"))
            .andExpect(status().isOk());
    }
}
