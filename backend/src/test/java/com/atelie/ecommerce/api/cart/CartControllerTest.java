package com.atelie.ecommerce.api.cart;

import com.atelie.ecommerce.application.service.cart.CartService;
import com.atelie.ecommerce.domain.cart.model.Cart;
import com.atelie.ecommerce.domain.cart.model.CartItem;
import com.atelie.ecommerce.infrastructure.security.UserPrincipal;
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
        userPrincipal = UserPrincipal.create(userId.toString(), "Test", "test@test.com", "img.png", List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")), false);
    }

    private void mockAuthentication(UserPrincipal principal) {
        Authentication auth = new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    @Test
    void getCart_ShouldReturnCart_WhenUserOwnsCart() throws Exception {
        mockAuthentication(userPrincipal);
        
        Cart domainCart = Cart.builder()
                .userId(userId)
                .items(List.of(
                        CartItem.builder()
                                .productId(UUID.randomUUID())
                                .productName("Prod 1")
                                .price(BigDecimal.valueOf(10.0))
                                .quantity(2)
                                .imageUrl("img.png")
                                .build()
                ))
                .build();
        
        when(cartService.getCartByUserId(userId)).thenReturn(domainCart);

        mockMvc.perform(get("/api/cart/" + userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].name").value("Prod 1"))
                .andExpect(jsonPath("$.items[0].quantity").value(2))
                .andExpect(jsonPath("$.items[0].images[0]").value("img.png"));
    }

    @Test
    void syncCart_ShouldSyncSuccessfully() throws Exception {
        mockAuthentication(userPrincipal);
        
        Cart domainCart = Cart.builder().userId(userId).items(new ArrayList<>()).build();
        when(cartService.syncCart(eq(userId), any())).thenReturn(domainCart);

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
    void getCart_ShouldReturnForbidden_WhenUserDoesNotOwnCart() throws Exception {
        UserPrincipal otherPrincipal = UserPrincipal.create(UUID.randomUUID().toString(), "Other", "other@test.com", "other.png", Collections.emptyList(), false);
        mockAuthentication(otherPrincipal);

        mockMvc.perform(get("/api/cart/" + userId))
                .andExpect(status().isForbidden());
    }
}
