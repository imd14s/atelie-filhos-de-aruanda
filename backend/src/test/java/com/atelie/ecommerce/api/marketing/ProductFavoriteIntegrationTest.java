package com.atelie.ecommerce.api.marketing;

import com.atelie.ecommerce.api.auth.dto.LoginRequest;
import com.atelie.ecommerce.api.auth.dto.LoginResponse;
import com.atelie.ecommerce.infrastructure.persistence.auth.JpaUserRepository;
import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
public class ProductFavoriteIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JpaUserRepository userRepository;

    @Autowired
    private JpaProductRepository productRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private UserEntity customer;
    private String token;

    @BeforeEach
    void setUp() throws Exception {
        // 1. Create a customer
        customer = new UserEntity("Test Customer", "customer@test.com", passwordEncoder.encode("password"), "CUSTOMER");
        customer.setEmailVerified(true);
        customer.setActive(true);
        userRepository.save(customer);

        // 2. Login to get token
        LoginRequest loginRequest = new LoginRequest("customer@test.com", "password");
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                .header("X-App-ID", "store")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isOk())
                .andReturn();

        jakarta.servlet.http.Cookie cookie = loginResult.getResponse().getCookie("auth_token_customer");
        token = cookie != null ? cookie.getValue() : "";
    }

    @Test
    void getMyFavorites_ShouldWorkWithCorrectOwnership() throws Exception {
        mockMvc.perform(get("/api/favorites/user/" + customer.getId())
                .header("Authorization", "Bearer " + token)
                .header("X-App-ID", "store"))
                .andExpect(status().isOk());
    }

    @Test
    void getOtherUserFavorites_ShouldReturn403() throws Exception {
        UUID otherUserId = UUID.randomUUID();
        mockMvc.perform(get("/api/favorites/user/" + otherUserId)
                .header("Authorization", "Bearer " + token)
                .header("X-App-ID", "store"))
                .andExpect(status().isForbidden());
    }

    @Test
    void toggleFavorite_ShouldWork() throws Exception {
        ProductEntity product = new ProductEntity();
        product.setName("Test Product");
        product.setSlug("test-product-" + UUID.randomUUID());
        product.setPrice(BigDecimal.TEN);
        product.setStockQuantity(10);
        product.setActive(true);
        productRepository.save(product);

        mockMvc.perform(post("/api/favorites/user/" + customer.getId() + "/product/" + product.getId())
                .header("Authorization", "Bearer " + token)
                .header("X-App-ID", "store"))
                .andExpect(status().isOk());
    }
}
