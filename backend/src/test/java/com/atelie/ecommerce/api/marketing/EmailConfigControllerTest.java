package com.atelie.ecommerce.api.marketing;

import com.atelie.ecommerce.application.service.marketing.EmailConfigService;
import com.atelie.ecommerce.domain.marketing.model.EmailConfig;
import com.atelie.ecommerce.TestConstants;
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
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import java.util.stream.Stream;
import java.util.List;

import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.any;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;

/**
 * DDT Tests for EmailConfigController - Email Configuration Management
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class EmailConfigControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private EmailConfigService emailConfigService;

    private UserPrincipal adminPrincipal;

    @BeforeEach
    void setUp() {
        adminPrincipal = UserPrincipal.create(
            TestConstants.ADMIN_ID, "Admin User", "admin@test.com", "img.png",
            List.of(new SimpleGrantedAuthority("ROLE_ADMIN")), false
        );
    }

    private void mockAuthentication(UserPrincipal principal) {
        Authentication auth = new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    @Test
    @DisplayName("GET /api/marketing/email-settings - Should return email config")
    void getConfig_ShouldReturnConfig() throws Exception {
        EmailConfig config = new EmailConfig();
        when(emailConfigService.getConfig()).thenReturn(config);

        mockMvc.perform(get("/api/marketing/email-settings")
                .with(user(adminPrincipal)))
            .andExpect(status().isOk());

        verify(emailConfigService, times(1)).getConfig();
    }

    @Test
    @DisplayName("GET /api/marketing/email-settings - Should handle null config")
    void getConfig_ShouldHandleNullConfig() throws Exception {
        when(emailConfigService.getConfig()).thenReturn(null);

        mockMvc.perform(get("/api/marketing/email-settings")
                .with(user(adminPrincipal)))
            .andExpect(status().isOk());

        verify(emailConfigService, times(1)).getConfig();
    }

    static Stream<Arguments> saveConfigScenarios() {
        return Stream.of(
            Arguments.of("Happy Path - SMTP config", "smtp.example.com", 587),
            Arguments.of("Edge Case - Custom port", "mail.custom.com", 2525),
            Arguments.of("Edge Case - SSL enabled", "secure.mail.com", 465)
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("saveConfigScenarios")
    @DisplayName("POST /api/marketing/email-settings - DDT scenarios")
    void saveConfig_ShouldSucceed(String description, String host, int port) throws Exception {
        EmailConfig config = new EmailConfig();
        when(emailConfigService.saveConfig(any(EmailConfig.class))).thenReturn(config);

        mockMvc.perform(post("/api/marketing/email-settings")
                .with(user(adminPrincipal))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"smtpHost\":\"" + host + "\",\"smtpPort\":" + port + "}"))
            .andExpect(status().isOk());

        verify(emailConfigService, times(1)).saveConfig(any(EmailConfig.class));
    }

    @Test
    @DisplayName("Security - GET /api/marketing/email-settings - Should deny unauthenticated access")
    void getConfig_ShouldDenyUnauthenticatedAccess() throws Exception {
        SecurityContextHolder.clearContext();

        mockMvc.perform(get("/api/marketing/email-settings"))
            .andExpect(status().isUnauthorized());
    }
}
