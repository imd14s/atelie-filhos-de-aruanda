package com.atelie.ecommerce.api.shipping;

import com.atelie.ecommerce.application.dto.shipping.ShippingQuoteRequest;
import com.atelie.ecommerce.application.dto.shipping.ShippingQuoteResponse;
import com.atelie.ecommerce.application.dto.shipping.ShippingOptionResponse;
import com.atelie.ecommerce.application.service.shipping.ShippingService;
import com.atelie.ecommerce.domain.shipping.model.ShippingQuoteVO;
import com.atelie.ecommerce.domain.shipping.model.ShippingOptionVO;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ShippingControllerDDTTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ShippingService shippingService;

    @Test
    void quote_ValidRequest_ReturnsQuote() throws Exception {
        ShippingQuoteVO vo = new ShippingQuoteVO(
                "MELHOR_ENVIO",
                true,
                false,
                BigDecimal.valueOf(15.00),
                BigDecimal.valueOf(200.00),
                List.of(
                        new ShippingOptionVO("1", "Normal", BigDecimal.valueOf(15.00), 5, false, "normal"),
                        new ShippingOptionVO("2", "Expressa", BigDecimal.valueOf(25.00), 2, false, "expressa")
                )
        );

        when(shippingService.quote(anyString(), any(), any(), any())).thenReturn(vo);

        String requestBody = """
            {
                "cep": "01001000",
                "subtotal": 150.00,
                "items": []
            }
            """;

        mockMvc.perform(post("/api/shipping/quotes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.provider").value("MELHOR_ENVIO"))
                .andExpect(jsonPath("$.eligible").value(true))
                .andExpect(jsonPath("$.shippingCost").value(15.00))
                .andExpect(jsonPath("$.options.length()").value(2));
    }

    @Test
    void quote_WithFreeShipping_ReturnsFreeShipping() throws Exception {
        ShippingQuoteVO vo = new ShippingQuoteVO(
                "MELHOR_ENVIO",
                true,
                true,
                BigDecimal.ZERO,
                BigDecimal.valueOf(200.00),
                List.of()
        );

        when(shippingService.quote(anyString(), any(), any(), any())).thenReturn(vo);

        String requestBody = """
            {
                "cep": "01001000",
                "subtotal": 250.00,
                "items": []
            }
            """;

        mockMvc.perform(post("/api/shipping/quotes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.freeShippingApplied").value(true))
                .andExpect(jsonPath("$.shippingCost").value(0));
    }

    @Test
    void quote_IneligibleAddress_ReturnsIneligible() throws Exception {
        ShippingQuoteVO vo = new ShippingQuoteVO(
                "MELHOR_ENVIO",
                false,
                false,
                null,
                null,
                List.of()
        );

        when(shippingService.quote(anyString(), any(), any(), any())).thenReturn(vo);

        String requestBody = """
            {
                "cep": "00000000",
                "subtotal": 100.00,
                "items": []
            }
            """;

        mockMvc.perform(post("/api/shipping/quotes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.eligible").value(false));
    }

    @Test
    void quote_ForcedProvider_UsesProvider() throws Exception {
        ShippingQuoteVO vo = new ShippingQuoteVO(
                "J3_FLEX",
                true,
                false,
                BigDecimal.valueOf(20.00),
                BigDecimal.valueOf(200.00),
                List.of()
        );

        when(shippingService.quote(anyString(), any(), eq("J3_FLEX"), any())).thenReturn(vo);

        String requestBody = """
            {
                "cep": "01001000",
                "subtotal": 150.00,
                "provider": "J3_FLEX",
                "items": []
            }
            """;

        mockMvc.perform(post("/api/shipping/quotes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.provider").value("J3_FLEX"));
    }
}