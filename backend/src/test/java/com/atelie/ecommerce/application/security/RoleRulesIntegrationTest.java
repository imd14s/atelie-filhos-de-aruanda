package com.atelie.ecommerce.application.security;

import com.atelie.ecommerce.application.service.admin.AdminUserService;
import com.atelie.ecommerce.application.service.cart.CartService;
import com.atelie.ecommerce.application.service.order.OrderService;
import com.atelie.ecommerce.domain.auth.model.Role;
import com.atelie.ecommerce.domain.auth.model.User;
import com.atelie.ecommerce.domain.cart.model.Cart;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;
import java.util.stream.Stream;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 🛡️ Teste de Matriz de Controle de Acesso (RBAC)
 * 
 * Valida se os diferentes papéis (ADMIN, EMPLOYEE, CUSTOMER) possuem 
 * as permissões corretas nos endpoints.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class RoleRulesIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AdminUserService adminUserService;

    @MockBean
    private OrderService orderService;

    @MockBean
    private CartService cartService;

    @MockBean
    private ApplicationEventPublisher eventPublisher;

    private static User createUser(Role role) {
        return User.builder()
                .id(UUID.randomUUID())
                .name("Test " + role.name())
                .email(role.name().toLowerCase() + "@test.com")
                .password("password")
                .role(role)
                .active(true)
                .emailVerified(true)
                .build();
    }

    @DisplayName("DDT: Validação de Matriz de Acesso (RBAC)")
    @ParameterizedTest(name = "{0}: {1} {2} com {3} deve retornar {4}")
    @MethodSource("provideAccessScenarios")
    void accessControl_DDT(String scenario, String method, String url, Role userRole, int expectedStatus) throws Exception {
        
        // Mocking para evitar 500/422
        given(cartService.getCartByUserId(any())).willReturn(Cart.builder().userId(UUID.randomUUID()).build());

        var request = switch (method) {
            case "GET" -> get(url);
            case "POST" -> post(url).contentType(MediaType.APPLICATION_JSON).content("{}");
            case "DELETE" -> delete(url);
            default -> throw new IllegalArgumentException("Method not supported");
        };

        if (userRole != null) {
            request.with(user(UserPrincipal.create(createUser(userRole))));
        }

        mockMvc.perform(request)
                .andExpect(status().is(expectedStatus));
    }

    private static Stream<Arguments> provideAccessScenarios() {
        return Stream.of(
            // --- ADMIN Endpoints (/api/admin/**) ---
            Arguments.of("[CF] Admin acessa refresh cache", "POST", "/api/admin/cache/refresh", Role.ADMIN, 200),
            Arguments.of("[SA] Customer tenta acesso refresh cache", "POST", "/api/admin/cache/refresh", Role.CUSTOMER, 403),
            Arguments.of("[SA] Anônimo tenta acesso refresh cache", "POST", "/api/admin/cache/refresh", null, 401),
            
            // --- Authenticated Resource (/api/cart/**) ---
            Arguments.of("[CF] Customer acessa carrinho", "GET", "/api/cart", Role.CUSTOMER, 200),
            Arguments.of("[SA] Anônimo acessa carrinho", "GET", "/api/cart", null, 401)
        );
    }
}
