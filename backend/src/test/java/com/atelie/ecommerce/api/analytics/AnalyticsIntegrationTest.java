package com.atelie.ecommerce.api.analytics;

import com.atelie.ecommerce.domain.order.model.OrderStatus;
import com.atelie.ecommerce.infrastructure.persistence.category.CategoryEntity;
import com.atelie.ecommerce.infrastructure.persistence.category.JpaCategoryRepository;
import com.atelie.ecommerce.infrastructure.persistence.order.OrderEntity;
import com.atelie.ecommerce.infrastructure.persistence.order.OrderItemEntity;
import com.atelie.ecommerce.infrastructure.persistence.order.JpaOrderRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;
import com.atelie.ecommerce.infrastructure.persistence.auth.JpaUserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
public class AnalyticsIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JpaProductRepository productRepository;

    @Autowired
    private JpaOrderRepository orderRepository;

    @Autowired
    private JpaCategoryRepository categoryRepository;

    @Autowired
    private JpaUserRepository userRepository;

    private UserEntity testUser;

    @BeforeEach
    void setUp() {
        orderRepository.deleteAll();
        productRepository.deleteAll();
        categoryRepository.deleteAll();
        userRepository.deleteAll();

        testUser = new UserEntity();
        testUser.setEmail("customer@test.com");
        testUser.setName("Customer");
        testUser.setPassword("pass");
        testUser = userRepository.save(testUser);

        createTestData();
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void getDashboardMetrics_ShouldReturnCorrectData() throws Exception {
        mockMvc.perform(get("/api/analytics/dashboard")
                .param("period", "30d"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalOrders", is(2)))
                .andExpect(jsonPath("$.totalSales", is(300.0))) // 100 + 200
                .andExpect(jsonPath("$.activeProducts", is(2)))
                .andExpect(jsonPath("$.topProducts", hasSize(2)))
                .andExpect(jsonPath("$.topProducts[0].name", oneOf("Product A", "Product B")))
                .andExpect(jsonPath("$.salesByDate", not(empty())));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void getRetentionMetrics_ShouldReturnCorrectData() throws Exception {
        mockMvc.perform(get("/api/analytics/retention"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRevenue", is(300.0)))
                .andExpect(jsonPath("$.totalCustomers", is(1)))
                .andExpect(jsonPath("$.returningCustomers", is(1))) // 1 user with 2+ valid orders
                .andExpect(jsonPath("$.returningRate", is(100.0)))
                .andExpect(jsonPath("$.lifetimeValue", is(300.0)));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void getFunnelMetrics_ShouldReturnCorrectData() throws Exception {
        mockMvc.perform(get("/api/analytics/funnel")
                .param("period", "30d"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ordersPaid", is(2))) // PAID and DELIVERED are both counted
                .andExpect(jsonPath("$.ordersCreated", is(3))); // All orders
    }

    private void createTestData() {
        CategoryEntity category = new CategoryEntity();
        category.setName("Category 1");
        category.setId(UUID.randomUUID());
        category = categoryRepository.save(category);

        ProductEntity p1 = createProduct("Product A", category);
        ProductEntity p2 = createProduct("Product B", category);
        createProduct("Inactive Product", category).setActive(false);
        productRepository.save(p1); // Ensure active status update if needed

        // Order 1: Product A (Qty 1) - $100
        createOrder(p1, 1, new BigDecimal("100.00"), OrderStatus.PAID);

        // Order 2: Product B (Qty 2) - $200
        createOrder(p2, 2, new BigDecimal("200.00"), OrderStatus.DELIVERED);

        // Order 3: Pending (Should allow counting pending but not sales)
        createOrder(p1, 1, new BigDecimal("50.00"), OrderStatus.PENDING);
    }

    private ProductEntity createProduct(String name, CategoryEntity category) {
        ProductEntity p = new ProductEntity();
        p.setId(UUID.randomUUID());
        p.setName(name);
        p.setStockQuantity(100);
        p.setPrice(BigDecimal.TEN);
        p.setCategory(category);
        p.setActive(true);
        var mainVariant = p.ensureMainVariant();
        mainVariant.setId(UUID.randomUUID());
        mainVariant.setSku("SKU-" + name.replace(" ", "-").toUpperCase() + "-" + UUID.randomUUID().toString().substring(0, 4));
        return productRepository.save(p);
    }

    private void createOrder(ProductEntity product, int qty, BigDecimal total, OrderStatus status) {
        OrderEntity order = new OrderEntity();
        order.setId(UUID.randomUUID());
        order.setStatus(status);
        order.setTotalAmount(total);
        order.setCreatedAt(OffsetDateTime.now());
        order.setUser(testUser);
        
        OrderItemEntity item = new OrderItemEntity();
        item.setId(UUID.randomUUID());
        item.setOrder(order);
        item.setProduct(product);
        item.setProductName(product.getName());
        item.setQuantity(qty);
        item.setUnitPrice(total.divide(BigDecimal.valueOf(qty)));
        item.setTotalPrice(total);
        item.setDiscount(BigDecimal.ZERO);
        
        order.setItems(java.util.Set.of(item));
        
        orderRepository.save(order);
    }
}
