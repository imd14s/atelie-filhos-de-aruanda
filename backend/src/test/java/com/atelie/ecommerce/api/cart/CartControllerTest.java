package com.atelie.ecommerce.api.cart;

import com.atelie.ecommerce.application.service.cart.CartService;
import com.atelie.ecommerce.infrastructure.persistence.cart.CartEntity;
import com.atelie.ecommerce.infrastructure.persistence.cart.CartItemEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.security.UserPrincipal;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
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
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import java.math.BigDecimal;
import java.util.*;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CartControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private CartService cartService;

    private UUID userId;
    private UserPrincipal userPrincipal;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        userPrincipal = UserPrincipal.create(userId.toString(), "Test", "test@test.com", "pass", "token", true, List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")), null);
    }

    private void mockAuthentication(UserPrincipal principal) {
        Authentication auth = new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    @Test
    void getCart_ShouldReturnCart_WhenUserOwnsCart() throws Exception {
        mockAuthentication(userPrincipal);
        
        ProductEntity product = new ProductEntity(UUID.randomUUID(), "Prod 1", "D", BigDecimal.valueOf(10.0), null, true);
        product.setImageUrl("img.png");
        
        CartEntity cart = CartEntity.builder()
                .id(UUID.randomUUID())
                .items(new ArrayList<>(List.of(
                        CartItemEntity.builder()
                                .product(product)
                                .quantity(2)
                                .build()
                )))
                .build();
        
        when(cartService.getCartByUserId(userId)).thenReturn(cart);

        mockMvc.perform(get("/api/cart/" + userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].name").value("Prod 1"))
                .andExpect(jsonPath("$.items[0].quantity").value(2));
    }

    @Test
    void getCart_ShouldReturnCart_WhenUserIsAdmin() throws Exception {
        UserPrincipal adminPrincipal = UserPrincipal.create(UUID.randomUUID().toString(), "Admin", "admin@test.com", "pass", "token", true, List.of(new SimpleGrantedAuthority("ROLE_ADMIN")), null);
        mockAuthentication(adminPrincipal);
        
        CartEntity cart = CartEntity.builder().id(UUID.randomUUID()).items(new ArrayList<>()).build();
        when(cartService.getCartByUserId(userId)).thenReturn(cart);

        mockMvc.perform(get("/api/cart/" + userId))
                .andExpect(status().isOk());
    }

    @Test
    void getCart_ShouldReturnForbidden_WhenUserDoesNotOwnCart() throws Exception {
        UserPrincipal otherPrincipal = UserPrincipal.create(UUID.randomUUID().toString(), "Other", "other@test.com", "pass", "token", true, Collections.emptyList(), null);
        mockAuthentication(otherPrincipal);

        mockMvc.perform(get("/api/cart/" + userId))
                .andExpect(status().isForbidden());
    }

    @Test
    void syncCart_ShouldSyncSuccessfully() throws Exception {
        mockAuthentication(userPrincipal);
        
        CartEntity cart = CartEntity.builder().id(UUID.randomUUID()).items(new ArrayList<>()).build();
        when(cartService.syncCart(eq(userId), any())).thenReturn(cart);

        mockMvc.perform(post("/api/cart/" + userId + "/sync")
                .contentType(MediaType.APPLICATION_JSON)
                .content("[{\"id\":\"" + UUID.randomUUID() + "\", \"quantity\":1}]"))
                .andExpect(status().isOk());
    }

    @Test
    void clearCart_ShouldClearSuccessfully() throws Exception {
        mockAuthentication(userPrincipal);

        mockMvc.perform(delete("/api/cart/" + userId))
                .andExpect(status().isNoContent());

        verify(cartService).clearCart(userId);
    }

    @Test
    void getCart_ShouldMapResponseWithVariantImages() throws Exception {
        mockAuthentication(userPrincipal);
        
        UUID variantId = UUID.randomUUID();
        ProductVariantEntity variant = new ProductVariantEntity();
        variant.setId(variantId);
        variant.setImages(new LinkedHashSet<>(List.of("var-img.mp4", "var-img.png")));
        
        ProductEntity product = new ProductEntity(UUID.randomUUID(), "Prod 1", "D", BigDecimal.valueOf(10.0), null, true);
        
        CartEntity cart = CartEntity.builder()
                .id(UUID.randomUUID())
                .items(new ArrayList<>(List.of(
                        CartItemEntity.builder()
                                .product(product)
                                .variant(variant)
                                .quantity(1)
                                .build()
                )))
                .build();
        
        when(cartService.getCartByUserId(userId)).thenReturn(cart);

        mockMvc.perform(get("/api/cart/" + userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].images[0]").value("var-img.png"))
                .andExpect(jsonPath("$.items[0].variantId").value(variantId.toString()));
    }

    @Test
    void getCart_ShouldMapResponseWithVariantImageUrlFallback() throws Exception {
        mockAuthentication(userPrincipal);
        
        ProductVariantEntity variant = new ProductVariantEntity();
        variant.setId(UUID.randomUUID());
        variant.setImageUrl("fallback-var.png");
        
        ProductEntity product = new ProductEntity(UUID.randomUUID(), "P", "D", BigDecimal.ONE, null, true);
        
        CartEntity cart = CartEntity.builder()
                .id(UUID.randomUUID())
                .items(new ArrayList<>(List.of(
                        CartItemEntity.builder()
                                .product(product)
                                .variant(variant)
                                .quantity(1)
                                .build()
                )))
                .build();
        
        when(cartService.getCartByUserId(userId)).thenReturn(cart);

        mockMvc.perform(get("/api/cart/" + userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].images[0]").value("fallback-var.png"));
    }

    @Test
    void getCart_ShouldMapResponseWithProductImageFallback() throws Exception {
        mockAuthentication(userPrincipal);
        
        ProductEntity product = new ProductEntity(UUID.randomUUID(), "P", "D", BigDecimal.ONE, null, true);
        product.setImageUrl("prod-only.png");
        
        CartEntity cart = CartEntity.builder()
                .id(UUID.randomUUID())
                .items(new ArrayList<>(List.of(
                        CartItemEntity.builder()
                                .product(product)
                                .quantity(1)
                                .build()
                )))
                .build();
        
        when(cartService.getCartByUserId(userId)).thenReturn(cart);

        mockMvc.perform(get("/api/cart/" + userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].images[0]").value("prod-only.png"));
    }
}
