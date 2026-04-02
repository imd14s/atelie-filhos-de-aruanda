package com.atelie.ecommerce.api.order;

import com.atelie.ecommerce.api.order.dto.CreateOrderRequest;
import com.atelie.ecommerce.api.order.dto.OrderResponse;
import com.atelie.ecommerce.application.service.order.OrderService;
import com.atelie.ecommerce.application.service.order.ReverseLogisticsService;
import com.atelie.ecommerce.domain.order.model.Order;

import com.atelie.ecommerce.infrastructure.security.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;
    private final ReverseLogisticsService reverseLogisticsService;
    private final com.atelie.ecommerce.api.order.mapper.OrderMapper orderMapper;

    public OrderController(OrderService orderService, 
                           ReverseLogisticsService reverseLogisticsService,
                           com.atelie.ecommerce.api.order.mapper.OrderMapper orderMapper) {
        this.orderService = orderService;
        this.reverseLogisticsService = reverseLogisticsService;
        this.orderMapper = orderMapper;
    }

    @PostMapping
    public ResponseEntity<OrderResponse> createOrder(@Valid @RequestBody CreateOrderRequest request) {
        Order created = orderService.createOrder(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(orderMapper.toResponse(created));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Page<OrderResponse> getAllOrders(
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return orderService.getAllOrders(pageable).map(orderMapper::toResponse);
    }

    @GetMapping("/me")
    public ResponseEntity<java.util.List<OrderResponse>> getMyOrders(Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof UserPrincipal)) {
            throw new AccessDeniedException("Usuário não autenticado.");
        }
        
        UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();
        UUID userId = UUID.fromString(principal.getId());

        return ResponseEntity.ok(orderService.getUserOrders(userId, principal.getId(), false).stream()
                .map(orderMapper::toResponse)
                .collect(Collectors.toList()));
    }

    @GetMapping("/{id}")
    @PreAuthorize("@orderAuthorizer.canAccess(#id, authentication)")
    public ResponseEntity<OrderResponse> getById(@PathVariable UUID id, Authentication authentication) {
        // O OrderAuthorizer já validou o acesso. 
        // Passamos 'true' para isAdmin pois a permissão já foi checada e o Service só precisa carregar o dado.
        Order order = orderService.getOrderById(id, null, true);
        return ResponseEntity.ok(orderMapper.toResponse(order));
    }

    @PutMapping("/{id}/approve")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> approveOrder(@PathVariable UUID id) {
        orderService.approveOrder(id);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}/cancel")
    @PreAuthorize("@orderAuthorizer.canAccess(#id, authentication)")
    public ResponseEntity<Void> cancelOrder(@PathVariable UUID id, @RequestBody(required = false) String reason, Authentication authentication) {
        orderService.cancelOrder(id, reason != null ? reason : "Cancelado pelo usuário", null, true);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}/ship")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> markAsShipped(@PathVariable UUID id) {
        orderService.markAsShipped(id);
        return ResponseEntity.ok().build();
    }

    @PutMapping("/{id}/delivered")
    @PreAuthorize("@orderAuthorizer.canAccess(#id, authentication)")
    public ResponseEntity<Void> markAsDelivered(@PathVariable UUID id, Authentication authentication) {
        orderService.markAsDelivered(id, null, true);
        return ResponseEntity.ok().build();
    }

    @PutMapping("/{id}/out-for-delivery")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> markAsOutForDelivery(@PathVariable UUID id) {
        orderService.markAsOutForDelivery(id);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{id}/reverse-logistics")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> createReverseLabel(@PathVariable UUID id, @RequestParam Integer serviceId) {
        return ResponseEntity.ok(reverseLogisticsService.createReverseLabel(id, serviceId));
    }
}
