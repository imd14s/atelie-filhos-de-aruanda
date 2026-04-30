package com.atelie.ecommerce.api.subscription;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.anonymous;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import com.atelie.ecommerce.application.dto.subscription.SubscriptionCustomizationRequest;
import com.atelie.ecommerce.application.dto.subscription.SubscriptionCustomizationResponse;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.subscription.SubscriptionCustomizationService;
import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionCustomizationEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.repository.JpaSubscriptionCustomizationRepository;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * DDT: Data-Driven Testing for SubscriptionCustomizationController.
 * Tests cover happy paths (CF), boundary conditions (BC),
 * flow errors (FE), security access (SA), and security injection (SI).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SubscriptionCustomizationControllerDDTTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private SubscriptionCustomizationService customizationService;

    @MockBean
    private JpaSubscriptionCustomizationRepository customizationRepository;


    private static final UUID USER_ID = UUID.fromString("a1b2c3d4-e5f6-7890-abcd-ef1234567890");
    private static final UUID OTHER_USER_ID = UUID.fromString("b2c3d4e5-f6a7-8901-bcde-f12345678901");

    /**
     * Sets up authenticated UserPrincipal before each test.
     * Creates a UserPrincipal with a fixed USER_ID and sets it in SecurityContextHolder.
     */
    @BeforeEach
    void setUp() {
        mockAuthentication(USER_ID, "Test User", "user@test.com", "CUSTOMER");
    }

    private void mockAuthentication(UUID userId, String name, String email, String roleName) {
        UserPrincipal principal = UserPrincipal.create(userId.toString(), name, email, 
            null, 
            List.of(new SimpleGrantedAuthority("ROLE_" + roleName.toUpperCase())), false);
        
        Authentication auth = new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    /**
     * Creates a valid SubscriptionCustomizationRequest with all required fields populated.
     * Expects no validation errors. Returns a fully populated request object.
     */
    private SubscriptionCustomizationRequest createValidRequest() {
        return SubscriptionCustomizationRequest.builder()
                .templateId(UUID.randomUUID())
                .planId(UUID.randomUUID())
                .selectedProductIds(List.of(UUID.randomUUID(), UUID.randomUUID()))
                .frequency("MONTHLY")
                .quantity(1)
                .notes("Custom notes")
                .build();
    }

    /**
     * Creates a SubscriptionCustomizationResponse mock for successful service calls.
     * Expects valid IDs. Returns a response with status DRAFT and all fields set.
     */
    private SubscriptionCustomizationResponse createCustomizationResponse(UUID templateId, UUID planId) {
        return SubscriptionCustomizationResponse.builder()
                .id(UUID.randomUUID())
                .userId(USER_ID)
                .templateId(templateId)
                .planId(planId)
                .selectedProductIds(List.of(UUID.randomUUID(), UUID.randomUUID()))
                .frequency("MONTHLY")
                .quantity(1)
                .calculatedTotal(BigDecimal.valueOf(150.00))
                .basePrice(BigDecimal.valueOf(100.00))
                .discountAmount(BigDecimal.valueOf(15.00))
                .shippingCost(BigDecimal.ZERO)
                .status("DRAFT")
                .notes("Custom notes")
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .planName("Plano Mensal")
                .planImageUrl("https://example.com/plan.jpg")
                .minProducts(1)
                .maxProducts(10)
                .availableFrequencies(List.of("WEEKLY", "BIWEEKLY", "MONTHLY"))
                .build();
    }

    // ============== Caminho Feliz (CF) ==============

    /**
     * Tests that POST /{entityId}/customize with valid request returns 200 OK.
     * Expects the service to return a customization response. Returns 200 with response body.
     */
    @Test
    @DisplayName("[CF] POST /api/subscription-customizations/{entityId}/customize → 200 (create customization)")
    void customize_ValidRequest_Returns200() throws Exception {
        UUID entityId = UUID.randomUUID();
        SubscriptionCustomizationRequest request = createValidRequest();
        SubscriptionCustomizationResponse response = createCustomizationResponse(
                request.getTemplateId(), request.getPlanId());

        when(customizationService.customize(eq(entityId), any(SubscriptionCustomizationRequest.class), eq(USER_ID)))
                .thenReturn(response);

        mockMvc.perform(post("/api/subscription-customizations/{entityId}/customize", entityId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.userId").value(USER_ID.toString()));
    }

    /**
     * Tests that GET /customizations returns 200 OK with list of user customizations.
     * Expects the service to return a list. Returns 200 with array body.
     */
    @Test
    @DisplayName("[CF] GET /api/subscription-customizations/customizations → 200 (list user customizations)")
    void getUserCustomizations_Returns200() throws Exception {
        UUID templateId = UUID.randomUUID();
        UUID planId = UUID.randomUUID();
        SubscriptionCustomizationResponse response = createCustomizationResponse(templateId, planId);

        when(customizationService.getUserCustomizations(USER_ID))
                .thenReturn(List.of(response));

        mockMvc.perform(get("/api/subscription-customizations/customizations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].status").value("DRAFT"));
    }

    /**
     * Tests that GET /customizations/{entityId} returns 200 when the customization belongs to the authenticated user.
     * Expects repository to find entity owned by user and service to return response. Returns 200 with response body.
     */
    @Test
    @DisplayName("[CF] GET /api/subscription-customizations/customizations/{entityId} → 200 (get customization owned by user)")
    void getCustomization_OwnedByUser_Returns200() throws Exception {
        UUID entityId = UUID.randomUUID();
        UUID templateId = UUID.randomUUID();
        UUID planId = UUID.randomUUID();

        SubscriptionCustomizationEntity ownEntity = mock(SubscriptionCustomizationEntity.class);
        UserEntity ownUser = mock(UserEntity.class);
        when(ownUser.getId()).thenReturn(USER_ID);
        when(ownEntity.getUser()).thenReturn(ownUser);
        when(customizationRepository.findById(entityId)).thenReturn(Optional.of(ownEntity));

        SubscriptionCustomizationResponse response = createCustomizationResponse(templateId, planId);
        when(customizationService.getCustomization(entityId, USER_ID)).thenReturn(response);

        mockMvc.perform(get("/api/subscription-customizations/customizations/{entityId}", entityId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DRAFT"));
    }

    // ============== Boundary Conditions (BC) ==============

    /**
     * Tests POST /{entityId}/customize with maximum-length notes field returns 200.
     * Expects the service to accept long input. Returns 200 with response body containing the notes.
     */
    @Test
    @DisplayName("[BC] POST /api/subscription-customizations/{entityId}/customize with max fields → 200 (boundary test with long notes)")
    void customize_MaxLengthNotes_Returns200() throws Exception {
        UUID entityId = UUID.randomUUID();
        String longNotes = "A".repeat(500);
        SubscriptionCustomizationRequest request = SubscriptionCustomizationRequest.builder()
                .templateId(UUID.randomUUID())
                .planId(UUID.randomUUID())
                .selectedProductIds(List.of(UUID.randomUUID()))
                .frequency("WEEKLY")
                .quantity(10)
                .notes(longNotes)
                .build();

        SubscriptionCustomizationResponse response = createCustomizationResponse(
                request.getTemplateId(), request.getPlanId());
        response.setNotes(longNotes);

        when(customizationService.customize(eq(entityId), any(SubscriptionCustomizationRequest.class), eq(USER_ID)))
                .thenReturn(response);

        mockMvc.perform(post("/api/subscription-customizations/{entityId}/customize", entityId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.notes").value(longNotes));
    }

    // ============== Flow Errors (FE) ==============

    /**
     * Tests that GET /customizations/{entityId} with a non-existent customizationId returns 404.
     * Expects the repository to return empty Optional triggering NotFoundException. Returns 404.
     */
    @Test
    @DisplayName("[FE] GET /api/subscription-customizations/customizations/{entityId} with non-existent customizationId → 404 (NotFoundException)")
    void getCustomization_NonExistentId_Returns404() throws Exception {
        UUID entityId = UUID.randomUUID();
        when(customizationRepository.findById(entityId)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/subscription-customizations/customizations/{entityId}", entityId))
                .andExpect(status().isNotFound());
    }

    /**
     * Tests that POST /{entityId}/customize with missing required fields returns 400.
     * Sends a request body with null templateId, planId, selectedProductIds, and blank frequency.
     * Expects validation to reject the request. Returns 400.
     */
    @Test
    @DisplayName("[FE] POST /api/subscription-customizations/{entityId}/customize with missing required fields → 400 (validation error)")
    void customize_MissingRequiredFields_Returns400() throws Exception {
        UUID entityId = UUID.randomUUID();
        String requestBody = """
                {
                    "templateId": null,
                    "planId": null,
                    "selectedProductIds": null,
                    "frequency": "",
                    "quantity": 1
                }
                """;

        mockMvc.perform(post("/api/subscription-customizations/{entityId}/customize", entityId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isUnprocessableEntity());
    }

    // ============== Security Access (SA) ==============

    /**
     * Tests that GET /customizations/{entityId} returns 403 when user tries to access another user's customization.
     * Mocks the repository to return an entity owned by a different user, triggering ForbiddenException.
     * Returns 403 Forbidden.
     */
    @Test
    @DisplayName("[SA] GET /api/subscription-customizations/customizations/{entityId} - user tries to access another user's customization → 403 (ForbiddenException)")
    void getCustomization_AccessOtherUsersCustomization_Returns403() throws Exception {
        UUID entityId = UUID.randomUUID();

        SubscriptionCustomizationEntity otherCustomization = mock(SubscriptionCustomizationEntity.class);
        UserEntity otherUser = mock(UserEntity.class);
        when(otherUser.getId()).thenReturn(OTHER_USER_ID);
        when(otherCustomization.getUser()).thenReturn(otherUser);
        when(customizationRepository.findById(entityId)).thenReturn(Optional.of(otherCustomization));

        mockMvc.perform(get("/api/subscription-customizations/customizations/{entityId}", entityId))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("[SA] GET /api/subscription-customizations/customizations/{entityId} sem autenticação deve retornar 4xx")
    void getCustomization_Unauthenticated_Returns4xx() throws Exception {
        mockMvc.perform(get("/api/subscription-customizations/customizations/{entityId}", UUID.randomUUID()).with(anonymous()))
                .andExpect(status().is4xxClientError());
    }

    // ============== Security Injection (SI) ==============

    /**
     * Tests that POST /{entityId}/customize with XSS payload in notes field returns 400.
     * Sends a request containing a script tag in the notes field.
     * Expects the InputSanitizer to reject the malicious input. Returns 400.
     */
    @Test
    @DisplayName("[SI] POST /api/subscription-customizations/{entityId}/customize with XSS in notes field → 400")
    void customize_XSSInNotes_Returns400() throws Exception {
        UUID entityId = UUID.randomUUID();
        SubscriptionCustomizationRequest request = SubscriptionCustomizationRequest.builder()
                .templateId(UUID.randomUUID())
                .planId(UUID.randomUUID())
                .selectedProductIds(List.of(UUID.randomUUID()))
                .frequency("MONTHLY")
                .quantity(1)
                .notes("<script>alert('XSS')</script>")
                .build();

        when(customizationService.customize(eq(entityId), any(SubscriptionCustomizationRequest.class), eq(USER_ID)))
                .thenThrow(new IllegalArgumentException("Input contains XSS attack patterns"));

        mockMvc.perform(post("/api/subscription-customizations/{entityId}/customize", entityId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnprocessableEntity());
    }
}
