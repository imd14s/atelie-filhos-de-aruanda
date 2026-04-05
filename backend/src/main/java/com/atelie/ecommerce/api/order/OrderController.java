package com.atelie.ecommerce.api.order;
 
import com.atelie.ecommerce.api.order.dto.CreateOrderRequest;
import com.atelie.ecommerce.api.order.dto.OrderResponse;
import com.atelie.ecommerce.api.order.dto.OrderReverseLabelResponse;
import com.atelie.ecommerce.api.order.dto.OrderStatusUpdateRequest;
import com.atelie.ecommerce.api.order.mapper.OrderMapper;
import com.atelie.ecommerce.application.service.order.OrderService;
import com.atelie.ecommerce.application.service.order.ReverseLogisticsService;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.model.OrderStatus;
import com.atelie.ecommerce.application.security.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
 
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
 
@RestController
@RequestMapping("/api/orders")
public class OrderController {
 
    private final OrderService orderService;
    private final ReverseLogisticsService reverseLogisticsService;
    private final OrderMapper orderMapper;
 
    public OrderController(OrderService orderService, 
                           ReverseLogisticsService reverseLogisticsService,
                           OrderMapper orderMapper) {
        this.orderService = orderService;
        this.reverseLogisticsService = reverseLogisticsService;
        this.orderMapper = orderMapper;
    }
 
    @PostMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<OrderResponse> createOrder(@Valid @RequestBody com.atelie.ecommerce.api.order.dto.CreateOrderRequest request, @AuthenticationPrincipal UserPrincipal principal) {
        var items = new java.util.ArrayList<com.atelie.ecommerce.domain.order.dto.CreateOrderRequest.OrderItem>();
        if (request.items() != null) {
            for (var item : request.items()) {
                items.add(new com.atelie.ecommerce.domain.order.dto.CreateOrderRequest.OrderItem(
                    item.productId(), item.variantId(), item.quantity()));
            }
        }
        
        var domainRequest = com.atelie.ecommerce.domain.order.dto.CreateOrderRequest.create(
            request.source(), request.externalId(), request.customerName(), request.customerEmail(),
            items, request.shippingStreet(), request.shippingNumber(), request.shippingComplement(),
            request.shippingNeighborhood(), request.shippingCity(), request.shippingState(),
            request.shippingZipCode(), request.shippingCost(), request.shippingServiceId(),
            request.shippingProvider(), request.paymentMethod(), request.discount(),
            request.couponCode(), request.userId(), request.utmSource(), request.utmMedium(),
            request.utmCampaign(), request.customerDocument(), request.customerPhone(),
            request.installments()
        );
        
        Order created = orderService.createOrder(domainRequest, principal);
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
    public ResponseEntity<List<OrderResponse>> getMyOrders(@AuthenticationPrincipal UserPrincipal principal) {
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
 
    @PatchMapping("/{id}/status")
    @PreAuthorize("@orderAuthorizer.canAccess(#id, authentication)")
    public ResponseEntity<Void> updateStatus(@PathVariable UUID id, @Valid @RequestBody OrderStatusUpdateRequest request, @AuthenticationPrincipal UserPrincipal principal, Authentication authentication) {
        // Regras de Autorização Fina (Somente ADMIN pode mudar para esses estados)
        if (request.getStatus() == OrderStatus.PAID || request.getStatus() == OrderStatus.SHIPPED || request.getStatus() == OrderStatus.OUT_FOR_DELIVERY) {
            boolean isAdmin = false;
            if (principal != null) {
                isAdmin = principal.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
            } else if (authentication != null) {
                isAdmin = authentication.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
            }
            if (!isAdmin) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
            }
        }
 
        switch (request.getStatus()) {
            case CANCELED -> orderService.cancelOrder(id, request.getReason() != null ? request.getReason() : "Cancelado", principal);
            case PAID -> orderService.approveOrder(id, principal);
            case SHIPPED -> orderService.markAsShipped(id, principal);
            case DELIVERED -> orderService.markAsDelivered(id, principal);
            case OUT_FOR_DELIVERY -> orderService.markAsOutForDelivery(id, principal);
            case PENDING -> throw new IllegalArgumentException("Não é possível reverter para status PENDING manualmente");
        }
        return ResponseEntity.noContent().build();
    }
 
    @PostMapping("/{id}/reverse-logistics")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<OrderReverseLabelResponse> createReverseLabel(@PathVariable UUID id, @RequestParam Integer serviceId) {
        return ResponseEntity.ok(reverseLogisticsService.createReverseLabel(id, serviceId));
    }
}
