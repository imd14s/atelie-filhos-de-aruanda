package com.atelie.ecommerce.application.service.order;

import com.atelie.ecommerce.domain.exception.ForbiddenException;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.model.OrderStatus;
import com.atelie.ecommerce.domain.order.repository.OrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;
import java.util.List;
import java.util.stream.Stream;

import com.atelie.ecommerce.application.security.UserPrincipal;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("[SEG-2] Order IDOR Protection DDT Tests")
class OrderOwnershipDDTTest {

    @Mock
    private OrderRepository orderRepository;

    @InjectMocks
    private OrderService orderService;

    private String orderId;
    private String userAId;
    private String userBId;

    @BeforeEach
    void setUp() {
        orderId = UUID.randomUUID().toString();
        userAId = UUID.randomUUID().toString();
        userBId = UUID.randomUUID().toString();
    }

    private Order createTestOrder(String orderId, String userId) {
        Order order = new Order();
        order.setId(orderId);
        order.setUserId(userId);
        order.setStatus(OrderStatus.PAID);
        order.setTotalAmount(BigDecimal.valueOf(150.00));
        order.setCreatedAt(OffsetDateTime.now());
        return order;
    }

    @Test
    @DisplayName("[CF] OWNER - Usuário acessa seu próprio pedido deve retornar 200 OK")
    void ownerAccessingOwnOrder_ShouldSucceed() {
        Order testOrder = createTestOrder(orderId, userAId);
        when(orderRepository.findById(anyString())).thenReturn(Optional.of(testOrder));

        UserPrincipal principal = UserPrincipal.create(userAId, "User A", "a@test.com", null, List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")), false);
        Order result = orderService.getOrderById(UUID.fromString(orderId), principal);

        assertNotNull(result);
        assertEquals(orderId, result.getId());
    }

    @Test
    @DisplayName("[CF] ADMIN - Administrador acessa qualquer pedido deve retornar 200 OK")
    void adminAccessingAnyOrder_ShouldSucceed() {
        Order testOrder = createTestOrder(orderId, userAId);
        when(orderRepository.findById(anyString())).thenReturn(Optional.of(testOrder));

        UserPrincipal admin = UserPrincipal.create(UUID.randomUUID().toString(), "Admin", "admin@test.com", null, List.of(new SimpleGrantedAuthority("ROLE_ADMIN")), false);
        Order result = orderService.getOrderById(UUID.fromString(orderId), admin);

        assertNotNull(result);
    }

    @Test
    @DisplayName("[SA] IDOR - Usuário B tenta acessar pedido do Usuário A deve retornar 403 Forbidden")
    void userBAccessingUserAOrder_ShouldThrowForbidden() {
        Order testOrder = createTestOrder(orderId, userAId);
        when(orderRepository.findById(anyString())).thenReturn(Optional.of(testOrder));

        UserPrincipal principalB = UserPrincipal.create(userBId, "User B", "b@test.com", null, List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")), false);
        assertThrows(ForbiddenException.class, () -> 
            orderService.getOrderById(UUID.fromString(orderId), principalB)
        );
    }

    @Test
    @DisplayName("[FE] NOT_FOUND - Pedido inexistente deve retornar 404")
    void nonExistentOrder_ShouldThrowNotFound() {
        when(orderRepository.findById(anyString())).thenReturn(Optional.empty());

        UserPrincipal principalA = UserPrincipal.create(userAId, "User A", "a@test.com", null, List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")), false);
        assertThrows(NotFoundException.class, () -> 
            orderService.getOrderById(UUID.fromString(orderId), principalA)
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("ownershipScenarios")
    void ownershipScenarios_DDT(OwnershipScenario scenario) {
        Order order = createTestOrder(scenario.orderId, scenario.orderOwnerId);

        when(orderRepository.findById(anyString())).thenReturn(Optional.of(order));

        if (scenario.expectedException != null) {
            UserPrincipal principal = UserPrincipal.create(
                scenario.requesterId == null ? "SYSTEM" : scenario.requesterId,
                "Requester",
                "req@test.com",
                null,
                List.of(new SimpleGrantedAuthority(scenario.isAdmin ? "ROLE_ADMIN" : "ROLE_CUSTOMER")),
                false
            );
            assertThrows(scenario.expectedException, () -> 
                orderService.getOrderById(UUID.fromString(scenario.orderId), principal)
            );
        } else {
            UserPrincipal principal = UserPrincipal.create(
                scenario.requesterId,
                "Requester",
                "req@test.com",
                null,
                List.of(new SimpleGrantedAuthority(scenario.isAdmin ? "ROLE_ADMIN" : "ROLE_CUSTOMER")),
                false
            );
            Order result = orderService.getOrderById(UUID.fromString(scenario.orderId), principal);
            assertNotNull(result);
        }
    }

    private static Stream<Arguments> ownershipScenarios() {
        String userA = UUID.randomUUID().toString();
        String userB = UUID.randomUUID().toString();
        String orderId = UUID.randomUUID().toString();

        return Stream.of(
            Arguments.of(new OwnershipScenario(
                "T01",
                "[CF] Usuário A acessa seu próprio pedido",
                orderId,
                userA,
                userA,
                false,
                null
            )),
            Arguments.of(new OwnershipScenario(
                "T02",
                "[SA] Usuário B tenta acessar pedido do Usuário A",
                orderId,
                userA,
                userB,
                false,
                ForbiddenException.class
            )),
            Arguments.of(new OwnershipScenario(
                "T03",
                "[CF] ADMIN acessa pedido do Usuário A",
                orderId,
                userA,
                UUID.randomUUID().toString(),
                true,
                null
            )),
            Arguments.of(new OwnershipScenario(
                "T04",
                "[SA] Usuário não autenticado (null) tenta acessar",
                orderId,
                userA,
                null,
                false,
                ForbiddenException.class
            )),
            Arguments.of(new OwnershipScenario(
                "T05",
                "[SA] RequesterId diferente do owner (sem ADMIN)",
                orderId,
                userA,
                "different-id",
                false,
                ForbiddenException.class
            ))
        );
    }

    record OwnershipScenario(
        String id,
        String description,
        String orderId,
        String orderOwnerId,
        String requesterId,
        boolean isAdmin,
        Class<? extends Exception> expectedException
    ) {
        @Override
        public String toString() {
            return id + " - " + description;
        }
    }
}
