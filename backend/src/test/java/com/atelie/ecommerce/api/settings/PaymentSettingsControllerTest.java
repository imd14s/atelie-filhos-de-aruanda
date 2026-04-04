package com.atelie.ecommerce.api.settings;

import com.atelie.ecommerce.domain.payment.model.PaymentProvider;
import com.atelie.ecommerce.infrastructure.persistence.payment.JpaPaymentProviderRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Collections;
import java.util.Map;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class PaymentSettingsControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private JpaPaymentProviderRepository repository;

    @Test
    @WithMockUser(username = "admin", roles = { "ADMIN" })
    void getAll_ShouldReturnList() throws Exception {
        when(repository.findAll()).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/api/settings/payment"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    @WithMockUser(username = "admin", roles = { "ADMIN" })
    void update_ShouldUpdateProvider() throws Exception {
        UUID id = UUID.randomUUID();
        com.atelie.ecommerce.infrastructure.persistence.payment.entity.PaymentProviderEntity initial = new com.atelie.ecommerce.infrastructure.persistence.payment.entity.PaymentProviderEntity();
        initial.setId(id);
        initial.setName("Initial Payment");
        initial.setEnabled(false);
        initial.setConfig(Map.of("publicKey", "OLD_PK"));

        when(repository.findById(id)).thenReturn(java.util.Optional.of(initial));
        when(repository.save(any(com.atelie.ecommerce.infrastructure.persistence.payment.entity.PaymentProviderEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PaymentProvider provider = new PaymentProvider();
        provider.setId(id);
        provider.setName("Mercado Pago");
        provider.setEnabled(true);
        provider.setConfig(new com.atelie.ecommerce.domain.payment.model.PaymentConfig("PK-123", "AT-123", "WS-123", true));
        provider.setInstallments(new com.atelie.ecommerce.domain.payment.model.InstallmentConfig(true, 12, 0, java.math.BigDecimal.TEN, java.math.BigDecimal.ZERO));

        mockMvc.perform(put("/api/settings/payment/" + id)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(provider))
                .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", is("Mercado Pago")))
                .andExpect(jsonPath("$.config.public_key", is("PK-123")));
    }

    @Test
    @WithMockUser(username = "admin", roles = { "ADMIN" })
    void toggle_ShouldToggleStatus() throws Exception {
        UUID id = UUID.randomUUID();
        com.atelie.ecommerce.infrastructure.persistence.payment.entity.PaymentProviderEntity initial = new com.atelie.ecommerce.infrastructure.persistence.payment.entity.PaymentProviderEntity();
        initial.setId(id);
        initial.setName("Test");
        initial.setEnabled(false);

        when(repository.findById(id)).thenReturn(java.util.Optional.of(initial));
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        com.atelie.ecommerce.api.settings.dto.ToggleStatusRequest request = new com.atelie.ecommerce.api.settings.dto.ToggleStatusRequest(true);

        mockMvc.perform(patch("/api/settings/payment/" + id + "/status")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
                .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled", is(true)));
    }
}
