package com.atelie.ecommerce.api.marketing;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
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
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.atelie.ecommerce.EcommerceApplication;
import com.atelie.ecommerce.TestConstants;
import com.atelie.ecommerce.application.dto.marketing.EmailPreviewRequest;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.marketing.EmailPreviewService;
import com.atelie.ecommerce.application.service.marketing.EmailSampleScenarioCatalog;
import com.atelie.ecommerce.application.service.marketing.RenderedEmail;
import com.atelie.ecommerce.domain.marketing.model.AutomationType;

/** DDT — EmailPreviewController: prévia fiel, cenários e envio de teste (RBAC e destinatário). */
@SpringBootTest(classes = EcommerceApplication.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
class EmailPreviewControllerTest {

    private static final String BASE = "/api/marketing/email-preview";
    private static final String BODY = "{\"automationType\":\"ORDER_CONFIRM\",\"subject\":\"Pedido\","
            + "\"content\":\"<p>Oi</p>\",\"scenarioId\":\"default\",\"recipient\":\"vitima@example.com\"}";

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private EmailPreviewService previewService;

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

    private static RenderedEmail sampleRendered() {
        return new RenderedEmail("Pedido", "<html>ok</html>", "Oi", "https://x/unsubscribe",
                List.of("tracking_url"), 15);
    }

    // ---------------------------------------------------------------------------------
    // RBAC — só ADMIN/EMPLOYEE
    // ---------------------------------------------------------------------------------

    private static Stream<Arguments> provideProtectedRequests() {
        return Stream.of(
                Arguments.of("RBAC01: cenários", get(BASE + "/scenarios/ORDER_CONFIRM")),
                Arguments.of("RBAC02: render", post(BASE + "/render")
                        .contentType(MediaType.APPLICATION_JSON).content(BODY)),
                Arguments.of("RBAC03: send-test", post(BASE + "/send-test")
                        .contentType(MediaType.APPLICATION_JSON).content(BODY)));
    }

    @ParameterizedTest(name = "{0} — cliente recebe 403")
    @MethodSource("provideProtectedRequests")
    void customer_IsForbidden(final String description, final MockHttpServletRequestBuilder request)
            throws Exception {
        mockMvc.perform(request.with(user(customerPrincipal))).andExpect(status().isForbidden());
    }

    @ParameterizedTest(name = "{0} — anônimo recebe 401")
    @MethodSource("provideProtectedRequests")
    void anonymous_IsUnauthorized(final String description, final MockHttpServletRequestBuilder request)
            throws Exception {
        mockMvc.perform(request).andExpect(status().isUnauthorized());
    }

    // ---------------------------------------------------------------------------------
    // Fluxos
    // ---------------------------------------------------------------------------------

    @Test
    @DisplayName("SCN: lista cenários do tipo")
    void scenarios_ReturnsList() throws Exception {
        when(previewService.listScenarios(AutomationType.ORDER_CONFIRM)).thenReturn(
                List.of(new EmailSampleScenarioCatalog.SampleScenario("default", "Pedido padrão")));

        mockMvc.perform(get(BASE + "/scenarios/ORDER_CONFIRM").with(user(employeePrincipal)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("default"))
                .andExpect(jsonPath("$[0].label").value("Pedido padrão"));
    }

    @Test
    @DisplayName("RND: render devolve assunto, html, preheader e pendências")
    void render_ReturnsRenderedEmail() throws Exception {
        when(previewService.preview(any(EmailPreviewRequest.class), eq("admin@test.com")))
                .thenReturn(sampleRendered());

        mockMvc.perform(post(BASE + "/render").with(user(adminPrincipal))
                .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.subject").value("Pedido"))
                .andExpect(jsonPath("$.html").value("<html>ok</html>"))
                .andExpect(jsonPath("$.preheader").value("Oi"))
                .andExpect(jsonPath("$.unfilledPlaceholders[0]").value("tracking_url"))
                .andExpect(jsonPath("$.sizeBytes").value(15));
    }

    @Test
    @DisplayName("TST01: send-test envia só para o e-mail do usuário logado (ignora destinatário do corpo)")
    void sendTest_UsesAuthenticatedEmailOnly() throws Exception {
        when(previewService.sendTest(any(EmailPreviewRequest.class), eq("admin@test.com")))
                .thenReturn(sampleRendered());

        mockMvc.perform(post(BASE + "/send-test").with(user(adminPrincipal))
                .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recipient").value("admin@test.com"));

        verify(previewService).sendTest(any(EmailPreviewRequest.class), eq("admin@test.com"));
        verify(previewService, never()).sendTest(any(EmailPreviewRequest.class), eq("vitima@example.com"));
    }

    @Test
    @DisplayName("VAL01: conteúdo ausente → 422 (padrão do GlobalExceptionHandler)")
    void render_WithoutContent_IsUnprocessable() throws Exception {
        mockMvc.perform(post(BASE + "/render").with(user(adminPrincipal))
                .contentType(MediaType.APPLICATION_JSON).content("{\"subject\":\"x\"}"))
                .andExpect(status().isUnprocessableEntity());
    }
}
