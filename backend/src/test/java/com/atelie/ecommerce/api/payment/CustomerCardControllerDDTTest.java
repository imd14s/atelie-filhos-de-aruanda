package com.atelie.ecommerce.api.payment;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.Collections;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.payment.MercadoPagoCustomerClient;
import com.atelie.ecommerce.application.service.user.UserService;
import com.atelie.ecommerce.domain.auth.model.User;
import com.atelie.ecommerce.domain.payment.model.SavedCard;
import com.atelie.ecommerce.infrastructure.persistence.payment.JpaSavedCardRepository;
import com.atelie.ecommerce.infrastructure.persistence.payment.entity.SavedCardEntity;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * DDT tests for CustomerCardController.
 * Controller requires ROLE_CUSTOMER via @PreAuthorize("hasRole('CUSTOMER')").
 * Uses .with(user(userPrincipal)) to properly authenticate in MockMvc context,
 * since SecurityContextHolder is replaced by JwtAuthFilter on each request.
 * Verifies that only locally tracked cards are returned in listCards, and that
 * saveCard/deleteCard persist/remove records from the local tracking table.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CustomerCardControllerDDTTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private MercadoPagoCustomerClient mpClient;

    @MockBean
    private UserService userService;

    @MockBean
    private JpaSavedCardRepository savedCardRepository;

    private UserPrincipal userPrincipal;
    private User testUser;

    /**
     * Sets up test user with ROLE_CUSTOMER authority.
     * Previous bug: used ROLE_USER which caused 403 because
     * @PreAuthorize("hasRole('CUSTOMER')") checks for ROLE_CUSTOMER.
     */
    @BeforeEach
    void setUp() {
        UUID userId = UUID.randomUUID();
        userPrincipal = UserPrincipal.create(userId.toString(), "Test User", "test@example.com", null,
                List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")), false);

        testUser = User.builder().id(userId).name("Test User").email("test@example.com").build();
    }

    @Test
    void listCards_WithLocallyTrackedCards_ReturnsFilteredCardList() throws Exception {
        when(userService.findByEmail(anyString())).thenReturn(testUser);
        when(mpClient.getOrCreateCustomerId(any(User.class))).thenReturn("cust-123");

        SavedCardEntity localEntity = SavedCardEntity.builder()
                .userId(testUser.getId())
                .gatewayCardId("card-1")
                .lastFourDigits("1234")
                .issuerName("VISA")
                .expirationMonth(12)
                .expirationYear(2025)
                .build();
        when(savedCardRepository.findByUserId(testUser.getId())).thenReturn(List.of(localEntity));

        SavedCard gatewayCard1 = SavedCard.builder().id("card-1").lastFourDigits("1234").issuerName("VISA")
                .expirationMonth(12).expirationYear(2025).build();
        SavedCard gatewayCard2 = SavedCard.builder().id("card-external").lastFourDigits("9999").issuerName("ELO")
                .expirationMonth(3).expirationYear(2030).build();
        when(mpClient.listCards(anyString())).thenReturn(List.of(gatewayCard1, gatewayCard2));

        mockMvc.perform(get("/api/customer/cards")
                .with(user(userPrincipal)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].lastFourDigits").value("1234"));
    }

    @Test
    void listCards_NoCustomerId_ReturnsEmptyList() throws Exception {
        when(userService.findByEmail(anyString())).thenReturn(testUser);
        when(mpClient.getOrCreateCustomerId(any(User.class))).thenReturn(null);

        mockMvc.perform(get("/api/customer/cards")
                .with(user(userPrincipal)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void listCards_WithNoLocalTracking_ReturnsEmptyListEvenWithGatewayCards() throws Exception {
        when(userService.findByEmail(anyString())).thenReturn(testUser);
        when(mpClient.getOrCreateCustomerId(any(User.class))).thenReturn("cust-123");
        when(savedCardRepository.findByUserId(testUser.getId())).thenReturn(Collections.emptyList());

        SavedCard gatewayCard = SavedCard.builder().id("card-external").lastFourDigits("9999").build();
        when(mpClient.listCards(anyString())).thenReturn(List.of(gatewayCard));

        mockMvc.perform(get("/api/customer/cards")
                .with(user(userPrincipal)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void listCards_WithNoGatewayCards_ReturnsEmptyList() throws Exception {
        when(userService.findByEmail(anyString())).thenReturn(testUser);
        when(mpClient.getOrCreateCustomerId(any(User.class))).thenReturn("cust-123");
        when(savedCardRepository.findByUserId(testUser.getId())).thenReturn(Collections.emptyList());
        when(mpClient.listCards(anyString())).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/api/customer/cards")
                .with(user(userPrincipal)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void saveCard_ValidToken_ReturnsSavedCardAndPersistsLocally() throws Exception {
        when(userService.findByEmail(anyString())).thenReturn(testUser);
        when(mpClient.getOrCreateCustomerId(any(User.class))).thenReturn("cust-123");

        SavedCard savedCard = SavedCard.builder().id("card-saved-1").lastFourDigits("5678").issuerName("MASTERCARD")
                .paymentMethodId("master").expirationMonth(6).expirationYear(2026).build();
        when(mpClient.saveCard(anyString(), anyString())).thenReturn(savedCard);
        when(savedCardRepository.save(any(SavedCardEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        String requestBody = """
                {
                  "token": "tok_test_12345678"
                }
                """;

        mockMvc.perform(post("/api/customer/cards")
                .with(user(userPrincipal))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lastFourDigits").value("5678"));

        verify(savedCardRepository, times(1)).save(any(SavedCardEntity.class));
    }

    @Test
    void saveCard_InvalidToken_ReturnsUnprocessableAndDoesNotPersist() throws Exception {
        when(userService.findByEmail(anyString())).thenReturn(testUser);
        when(mpClient.getOrCreateCustomerId(any(User.class))).thenReturn("cust-123");

        SavedCard errorCard = SavedCard.builder().error(true).message("Invalid token").build();
        when(mpClient.saveCard(anyString(), anyString())).thenReturn(errorCard);

        String requestBody = """
                {
                  "token": "tok_invalid"
                }
                """;

        mockMvc.perform(post("/api/customer/cards")
                .with(user(userPrincipal))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.error").value(true));

        verify(savedCardRepository, never()).save(any(SavedCardEntity.class));
    }

    @Test
    void saveCard_MissingToken_ReturnsBadRequest() throws Exception {
        String requestBody = """
                {}
                """;

        mockMvc.perform(post("/api/customer/cards")
                .with(user(userPrincipal))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void deleteCard_ValidCardId_ReturnsNoContentAndRemovesLocalRecord() throws Exception {
        when(userService.findByEmail(anyString())).thenReturn(testUser);
        when(mpClient.getOrCreateCustomerId(any(User.class))).thenReturn("cust-123");
        doNothing().when(mpClient).deleteCard(anyString(), anyString());
        doNothing().when(savedCardRepository).deleteByUserIdAndGatewayCardId(any(UUID.class), anyString());

        mockMvc.perform(delete("/api/customer/cards/card-123")
                .with(user(userPrincipal)))
                .andExpect(status().isNoContent());

        verify(mpClient, times(1)).deleteCard(anyString(), eq("card-123"));
        verify(savedCardRepository, times(1)).deleteByUserIdAndGatewayCardId(eq(testUser.getId()), eq("card-123"));
    }
}
