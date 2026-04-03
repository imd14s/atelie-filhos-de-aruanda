package com.atelie.ecommerce.api.order;

import com.atelie.ecommerce.api.order.dto.CreateOrderRequest;
import com.atelie.ecommerce.api.order.dto.OrderResponse;
import com.atelie.ecommerce.application.service.order.OrderService;
import com.atelie.ecommerce.application.service.order.ReverseLogisticsService;
import com.atelie.ecommerce.domain.order.model.Order;

import com.atelie.ecommerce.application.security.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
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
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<OrderResponse> createOrder(@Valid @RequestBody CreateOrderRequest request, @AuthenticationPrincipal UserPrincipal principal) {
        Order created = orderService.createOrder(request, principal);
        return ResponseEntity.status(HttpStatus.CREATED).body(orderMapper.toResponse(created));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Page<OrderResponse> getAllOrders(
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return orderService.getAllOrders(pageable).map(orderMapper::toResponse);
    }

    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<java.util.List<OrderResponse>> getMyOrders(@AuthenticationPrincipal UserPrincipal principal) {
        UUID authenticatedUserId = (principal != null) ? UUID.fromString(principal.getId()) : null;

        return ResponseEntity.ok(orderService.getUserOrders(authenticatedUserId, principal.getId(), false).stream()
                .map(orderMapper::toResponse)
                .collect(Collectors.toList()));
    }

    @GetMapping("/{id}")
    @PreAuthorize("@orderAuthorizer.canAccess(#id, authentication)")
    public ResponseEntity<OrderResponse> getOrder(@PathVariable UUID id, @AuthenticationPrincipal UserPrincipal principal) {
        Order order = orderService.getOrderById(id, principal.getId(), false);
        return ResponseEntity.ok(orderMapper.toResponse(order));
    }

    @PatchMapping("/{id}/cancel")
    @PreAuthorize("@orderAuthorizer.canAccess(#id, authentication)")
    public ResponseEntity<Void> cancelOrder(@PathVariable UUID id, @RequestBody(required = false) String reason, @AuthenticationPrincipal UserPrincipal principal) {
        orderService.cancelOrder(id, reason != null ? reason : "Cancelado pelo usuário", principal);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/approve")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> approveOrder(@PathVariable UUID id, @AuthenticationPrincipal UserPrincipal principal) {
        orderService.approveOrder(id, principal);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/ship")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> markAsShipped(@PathVariable UUID id, @AuthenticationPrincipal UserPrincipal principal) {
        orderService.markAsShipped(id, principal);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/delivered")
    @PreAuthorize("@orderAuthorizer.canAccess(#id, authentication)")
    public ResponseEntity<Void> markAsDelivered(@PathVariable UUID id, @AuthenticationPrincipal UserPrincipal principal) {
        orderService.markAsDelivered(id, principal);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/out-for-delivery")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> markAsOutForDelivery(@PathVariable UUID id, @AuthenticationPrincipal UserPrincipal principal) {
        orderService.markAsOutForDelivery(id, principal);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/reverse-logistics")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<com.atelie.ecommerce.api.order.dto.OrderReverseLabelResponse> createReverseLabel(@PathVariable UUID id, @RequestParam Integer serviceId) {
        return ResponseEntity.ok(reverseLogisticsService.createReverseLabel(id, serviceId));
    }
}
