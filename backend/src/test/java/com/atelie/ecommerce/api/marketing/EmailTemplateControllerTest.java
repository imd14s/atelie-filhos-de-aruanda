package com.atelie.ecommerce.api.marketing;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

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
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import com.atelie.ecommerce.EcommerceApplication;
import com.atelie.ecommerce.TestConstants;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.marketing.EmailTemplateService;
import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import com.atelie.ecommerce.domain.marketing.model.EmailTemplate;

/** DDT Tests for EmailTemplateController - Email Template Management */
@SpringBootTest(classes = EcommerceApplication.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
class EmailTemplateControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private EmailTemplateService templateService;

    @MockBean
    private com.atelie.ecommerce.application.service.marketing.CouponService couponService;

    private UserPrincipal adminPrincipal;
    private UserPrincipal employeePrincipal;
    private UserPrincipal customerPrincipal;

    @BeforeEach
    void setUp() {
        adminPrincipal = UserPrincipal.create(TestConstants.ADMIN_ID, "Admin User", "admin@test.com", "img.png",
                List.of(new SimpleGrantedAuthority("ROLE_ADMIN")), false);

        employeePrincipal = UserPrincipal.create(TestConstants.EMPLOYEE_ID, "Employee User", "employee@test.com",
                "img.png", List.of(new SimpleGrantedAuthority("ROLE_EMPLOYEE")), false);

        customerPrincipal = UserPrincipal.create(TestConstants.CUSTOMER_ID, "Customer User", "customer@test.com",
                "img.png", List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")), false);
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
        when(templateService.getAllTemplates(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 10), 0));

        mockMvc.perform(get("/api/marketing/email-templates").with(user(adminPrincipal))).andExpect(status().isOk());

        verify(templateService, times(1)).getAllTemplates(any(Pageable.class));
    }

    @Test
    @DisplayName("GET /api/marketing/email-templates/{id} - Should return template by ID")
    void getById_ShouldReturnTemplate() throws Exception {
        UUID templateId = UUID.randomUUID();

        EmailTemplate template = mock(EmailTemplate.class);
        when(template.getId()).thenReturn(templateId);
        when(templateService.getTemplateById(templateId)).thenReturn(template);

        mockMvc.perform(get("/api/marketing/email-templates/{id}", templateId).with(user(adminPrincipal)))
                .andExpect(status().isOk());

        verify(templateService, times(1)).getTemplateById(templateId);
    }

    static Stream<Arguments> createTemplateScenarios() {
        return Stream.of(Arguments.of("Happy Path - Welcome template", "Bem-vindo!", "Olá {{name}}, bem-vindo!"),
                Arguments.of("Happy Path - Order confirmation", "Pedido Confirmado",
                        "Seu pedido {{order}} foi confirmado."),
                Arguments.of("Edge Case - Minimal template", "Test", "Content"));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("createTemplateScenarios")
    @DisplayName("POST /api/marketing/email-templates - DDT scenarios")
    void create_ShouldSucceed(String description, String subject, String content) throws Exception {
        EmailTemplate template = mock(EmailTemplate.class);
        when(template.getId()).thenReturn(UUID.randomUUID());
        when(templateService.saveTemplate(any(EmailTemplate.class))).thenReturn(template);

        when(template.getTitle()).thenReturn("Test Name");
        when(template.getSubject()).thenReturn(subject);
        when(template.getContent()).thenReturn(content);
        when(template.getAutomationType()).thenReturn(AutomationType.CAMPAIGN);

        mockMvc.perform(post("/api/marketing/email-templates").with(user(adminPrincipal))
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Test Name\",\"subject\":\"" + subject
                        + "\",\"content\":\"" + content + "\",\"automationType\":\"CAMPAIGN\"}"))
                .andExpect(status().isCreated());

        verify(templateService, times(1)).saveTemplate(any(EmailTemplate.class));
    }

    @Test
    @DisplayName("POST /api/marketing/email-templates - Should reject missing required fields on CREATE")
    void create_ShouldRejectMissingRequiredFields() throws Exception {
        mockMvc.perform(post("/api/marketing/email-templates").with(user(adminPrincipal))
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Only Name\"}"))
                .andExpect(status().is4xxClientError());
    }

    @Test
    @DisplayName("PUT /api/marketing/email-templates/{id} - Should update template with full payload")
    void update_ShouldSucceedWithFullPayload() throws Exception {
        UUID templateId = UUID.randomUUID();

        EmailTemplate template = mock(EmailTemplate.class);
        when(template.getId()).thenReturn(templateId);
        when(templateService.updateTemplate(eq(templateId), any(EmailTemplate.class))).thenReturn(template);

        mockMvc.perform(put("/api/marketing/email-templates/{id}", templateId).with(user(adminPrincipal))
                .contentType(MediaType.APPLICATION_JSON).content(
                        "{\"name\":\"Updated Name\",\"subject\":\"Updated\",\"content\":\"Updated content\",\"automationType\":\"CAMPAIGN\"}"))
                .andExpect(status().isOk());

        verify(templateService, times(1)).updateTemplate(eq(templateId), any(EmailTemplate.class));
    }

    @Test
    @DisplayName("PUT /api/marketing/email-templates/{id} - Should accept partial update (only name and active)")
    void update_ShouldAcceptPartialPayload() throws Exception {
        UUID templateId = UUID.randomUUID();

        EmailTemplate template = mock(EmailTemplate.class);
        when(template.getId()).thenReturn(templateId);
        when(templateService.updateTemplate(eq(templateId), any(EmailTemplate.class))).thenReturn(template);

        mockMvc.perform(put("/api/marketing/email-templates/{id}", templateId).with(user(adminPrincipal))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Updated Name Only\",\"active\":true}"))
                .andExpect(status().isOk());

        verify(templateService, times(1)).updateTemplate(eq(templateId), any(EmailTemplate.class));
    }

    @Test
    @DisplayName("PUT /api/marketing/email-templates/{id} - Should accept update without automationType")
    void update_ShouldAcceptWithoutAutomationType() throws Exception {
        UUID templateId = UUID.randomUUID();

        EmailTemplate template = mock(EmailTemplate.class);
        when(template.getId()).thenReturn(templateId);
        when(templateService.updateTemplate(eq(templateId), any(EmailTemplate.class))).thenReturn(template);

        mockMvc.perform(put("/api/marketing/email-templates/{id}", templateId).with(user(adminPrincipal))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Name\",\"subject\":\"Subject\",\"content\":\"Content\"}"))
                .andExpect(status().isOk());

        verify(templateService, times(1)).updateTemplate(eq(templateId), any(EmailTemplate.class));
    }

    @Test
    @DisplayName("DELETE /api/marketing/email-templates/{id} - Should delete template")
    void delete_ShouldSucceed() throws Exception {
        UUID templateId = UUID.randomUUID();

        doNothing().when(templateService).deleteTemplate(templateId);

        mockMvc.perform(delete("/api/marketing/email-templates/{id}", templateId).with(user(adminPrincipal)))
                .andExpect(status().isNoContent());

        verify(templateService, times(1)).deleteTemplate(templateId);
    }

    @Test
    @DisplayName("Security - GET /api/marketing/email-templates - Should deny customer access")
    void listAll_ShouldDenyCustomerAccess() throws Exception {
        mockMvc.perform(get("/api/marketing/email-templates").with(user(customerPrincipal)))
                .andExpect(status().isForbidden());

        verify(templateService, never()).getAllTemplates(any());
    }

    @Test
    @DisplayName("Security - GET /api/marketing/email-templates - Should deny unauthenticated access")
    void listAll_ShouldDenyUnauthenticatedAccess() throws Exception {
        clearAuthentication();

        mockMvc.perform(get("/api/marketing/email-templates")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Integration - Employee can access templates")
    void listAll_EmployeeCanAccess() throws Exception {
        when(templateService.getAllTemplates(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 10), 0));

        mockMvc.perform(get("/api/marketing/email-templates").with(user(employeePrincipal)))
                .andExpect(status().isOk());
    }
}
