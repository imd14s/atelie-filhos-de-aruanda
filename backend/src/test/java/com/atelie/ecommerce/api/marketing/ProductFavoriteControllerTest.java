package com.atelie.ecommerce.api.marketing;

import com.atelie.ecommerce.application.dto.marketing.FavoriteRankingDTO;
import com.atelie.ecommerce.application.dto.marketing.FavoriteRequest;
import com.atelie.ecommerce.application.dto.marketing.FavoriteResponseDTO;
import com.atelie.ecommerce.application.service.marketing.ProductFavoriteService;
import com.atelie.ecommerce.domain.marketing.model.ProductFavorite;
import com.atelie.ecommerce.domain.media.MediaGateway;
import com.atelie.ecommerce.domain.media.MediaStorageProvider;
import com.atelie.ecommerce.TestConstants;
import com.atelie.ecommerce.application.security.UserPrincipal;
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
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;

/**
 * DDT Tests for ProductFavoriteController - Product Favorites Management
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProductFavoriteControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ProductFavoriteService favoriteService;

    @MockBean
    private MediaGateway mediaGateway;

    @MockBean
    private MediaStorageProvider mediaStorageProvider;

    private UserPrincipal customerPrincipal;

    @BeforeEach
    void setUp() {
        customerPrincipal = UserPrincipal.create(
            TestConstants.CUSTOMER_ID, "Customer User", "customer@test.com", "img.png",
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
    @DisplayName("GET /api/favorites - Should return user favorites")
    void getMyFavorites_ShouldReturnFavorites() throws Exception {
        when(favoriteService.findByUserId(any(UUID.class))).thenReturn(List.of());

        mockMvc.perform(get("/api/favorites")
                .with(user(customerPrincipal)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$").isArray());

        verify(favoriteService, times(1)).findByUserId(eq(TestConstants.customerUuid()));
    }

    static Stream<Arguments> toggleFavoriteScenarios() {
        return Stream.of(
            Arguments.of("Happy Path - Add favorite", true),
            Arguments.of("Happy Path - Remove favorite", false)
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("toggleFavoriteScenarios")
    @DisplayName("POST /api/favorites - DDT scenarios")
    void toggleFavorite_ShouldWork(String description, boolean isAdd) throws Exception {
        UUID productId = UUID.randomUUID();

        if (isAdd) {
            ProductFavorite favorite = mock(ProductFavorite.class);
            when(favorite.getUserId()).thenReturn(TestConstants.customerUuid());
            when(favorite.getProductId()).thenReturn(productId);
            when(favorite.getVariantId()).thenReturn(UUID.fromString("00000000-0000-0000-0000-000000000001"));
            when(favorite.getProductName()).thenReturn("Test Product");
            when(favorite.getProductImage()).thenReturn("image.png");
            when(favorite.getProductPrice()).thenReturn(BigDecimal.TEN);
            when(favorite.getCreatedAt()).thenReturn(LocalDateTime.now());
            
            when(favoriteService.toggleFavorite(eq(TestConstants.customerUuid()), eq(productId), any())).thenReturn(favorite);
        } else {
            when(favoriteService.toggleFavorite(eq(TestConstants.customerUuid()), eq(productId), any())).thenReturn(null);
        }

        mockMvc.perform(post("/api/favorites")
                .with(user(customerPrincipal))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"productId\":\"" + productId + "\"}"))
            .andExpect(isAdd ? status().isCreated() : status().isNoContent());

        verify(favoriteService, times(1)).toggleFavorite(any(UUID.class), eq(productId), any());
    }

    @Test
    @DisplayName("DELETE /api/favorites/{productId} - Should remove favorite")
    void removeFavorite_ShouldSucceed() throws Exception {
        UUID productId = TestConstants.productUuid();

        doNothing().when(favoriteService).removeFavorite(eq(TestConstants.customerUuid()), eq(productId), any());

        mockMvc.perform(delete("/api/favorites/{productId}", productId)
                .with(user(customerPrincipal)))
            .andExpect(status().isNoContent());

        verify(favoriteService, times(1)).removeFavorite(any(UUID.class), eq(productId), any());
    }

    @Test
    @DisplayName("GET /api/favorites/ranking - Should return ranking")
    void getRanking_ShouldSucceed() throws Exception {
        when(favoriteService.getRanking()).thenReturn(List.of());

        mockMvc.perform(get("/api/favorites/ranking")
                .with(user(customerPrincipal)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$").isArray());

        verify(favoriteService, times(1)).getRanking();
    }

    @Test
    @DisplayName("Security - GET /api/favorites - Should deny unauthenticated access")
    void getMyFavorites_ShouldDenyUnauthenticatedAccess() throws Exception {
        clearAuthentication();

        mockMvc.perform(get("/api/favorites"))
            .andExpect(status().isUnauthorized());

        verify(favoriteService, never()).findByUserId(any());
    }

    @Test
    @DisplayName("Security - POST /api/favorites - Should deny unauthenticated access")
    void toggleFavorite_ShouldDenyUnauthenticatedAccess() throws Exception {
        clearAuthentication();

        mockMvc.perform(post("/api/favorites")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"productId\":\"" + UUID.randomUUID() + "\"}"))
            .andExpect(status().isUnauthorized());

        verify(favoriteService, never()).toggleFavorite(any(), any(), any());
    }

    @Test
    @DisplayName("Security - GET /api/favorites/ranking - Should deny unauthenticated access")
    void getRanking_ShouldDenyUnauthenticatedAccess() throws Exception {
        clearAuthentication();

        mockMvc.perform(get("/api/favorites/ranking"))
            .andExpect(status().isUnauthorized());
    }
}
