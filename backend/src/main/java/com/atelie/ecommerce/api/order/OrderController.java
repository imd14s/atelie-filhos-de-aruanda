package com.atelie.ecommerce.api.order;

import com.atelie.ecommerce.api.order.dto.CreateOrderRequest;
import com.atelie.ecommerce.api.order.dto.OrderResponse;
import com.atelie.ecommerce.api.order.dto.OrderItemResponse;
import com.atelie.ecommerce.application.service.order.OrderService;
import com.atelie.ecommerce.application.service.order.ReverseLogisticsService;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.model.OrderItem;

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

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;
    private final ReverseLogisticsService reverseLogisticsService;

    public OrderController(OrderService orderService, ReverseLogisticsService reverseLogisticsService) {
        this.orderService = orderService;
        this.reverseLogisticsService = reverseLogisticsService;
    }

    @PostMapping
    public ResponseEntity<OrderResponse> createOrder(@Valid @RequestBody CreateOrderRequest request) {
        Order created = orderService.createOrder(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(created));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Page<OrderResponse> getAllOrders(
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return orderService.getAllOrders(pageable).map(this::toResponse);
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<java.util.List<OrderResponse>> getByUser(@PathVariable UUID userId, Authentication authentication) {
        boolean isAdmin = authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        
        String requesterId = null;
        if (authentication != null && authentication.getPrincipal() instanceof UserPrincipal) {
            requesterId = ((UserPrincipal) authentication.getPrincipal()).getId();
        }

        return ResponseEntity.ok(orderService.getUserOrders(userId, requesterId, isAdmin).stream()
                .map(this::toResponse)
                .collect(Collectors.toList()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<OrderResponse> getById(@PathVariable UUID id, Authentication authentication) {
        boolean isAdmin = authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        
        String requesterId = null;
        if (authentication != null && authentication.getPrincipal() instanceof UserPrincipal) {
            requesterId = ((UserPrincipal) authentication.getPrincipal()).getId();
        }

        Order order = orderService.getOrderById(id, requesterId, isAdmin);
        
        return ResponseEntity.ok(toResponse(order));
    }

    @PutMapping("/{id}/approve")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> approveOrder(@PathVariable UUID id) {
        orderService.approveOrder(id);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}/cancel")
    public ResponseEntity<Void> cancelOrder(@PathVariable UUID id, @RequestBody(required = false) String reason, Authentication authentication) {
        boolean isAdmin = authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        
        String requesterId = null;
        if (authentication != null && authentication.getPrincipal() instanceof UserPrincipal) {
            requesterId = ((UserPrincipal) authentication.getPrincipal()).getId();
        }

        orderService.cancelOrder(id, reason != null ? reason : "Cancelado pelo usuário", requesterId, isAdmin);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}/ship")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> markAsShipped(@PathVariable UUID id) {
        orderService.markAsShipped(id);
        return ResponseEntity.ok().build();
    }

    @PutMapping("/{id}/delivered")
    public ResponseEntity<Void> markAsDelivered(@PathVariable UUID id, Authentication authentication) {
        boolean isAdmin = authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        
        String requesterId = null;
        if (authentication != null && authentication.getPrincipal() instanceof UserPrincipal) {
            requesterId = ((UserPrincipal) authentication.getPrincipal()).getId();
        }

        orderService.markAsDelivered(id, requesterId, isAdmin);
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

    private UUID safeUuid(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    // Mapper Simples
    private OrderResponse toResponse(Order order) {
        var items = order.getItems().stream()
                .map(i -> {
                    String productName = i.getProductName();
                    UUID productId = safeUuid(i.getProductId());
                    String imageUrl = i.getProductImage();
                    
                    if (imageUrl == null || imageUrl.isEmpty()) {
                        imageUrl = "/images/default.png";
                    }
 
                    if (imageUrl != null && !imageUrl.startsWith("http") && !imageUrl.startsWith("/") && !imageUrl.equals("/images/default.png")) {
                        imageUrl = "/uploads/" + imageUrl;
                    }
 
                    BigDecimal unitPrice = i.getPrice();
                    BigDecimal totalPrice = (unitPrice != null && i.getQuantity() != null) 
                            ? unitPrice.multiply(BigDecimal.valueOf(i.getQuantity())) 
                            : BigDecimal.ZERO;
 
                    return new OrderItemResponse(
                            productId,
                            productName,
                            i.getQuantity(),
                            unitPrice,
                            totalPrice,
                            imageUrl,
                            safeUuid(i.getProductVariantId()),
                            i.getSku());
                })
                .collect(Collectors.toList());

        String address = order.getShippingStreet() != null
                ? String.format("%s, %s%s - %s, %s - %s, %s",
                        order.getShippingStreet(),
                        order.getShippingNumber(),
                        order.getShippingComplement() != null && !order.getShippingComplement().isEmpty()
                                ? " (" + order.getShippingComplement() + ")"
                                : "",
                        order.getShippingNeighborhood(),
                        order.getShippingCity(),
                        order.getShippingState(),
                        order.getShippingZipCode())
                : null;

        UUID orderId;
        try {
            orderId = order.getId() != null ? UUID.fromString(order.getId().toString()) : UUID.randomUUID();
        } catch (Exception e) {
            orderId = UUID.randomUUID();
        }

        return new OrderResponse(
                orderId,
                order.getStatus(),
                order.getSource(),
                order.getExternalId(),
                order.getCustomerName(),
                order.getTotalAmount(),
                order.getShippingCost(),
                address,
                order.getShippingProvider(),
                order.getShippingServiceId(), // shippingServiceId
                order.getPaymentMethod(),
                null, // paymentStatus
                order.getDiscount() != null ? order.getDiscount() : BigDecimal.ZERO,
                order.getCreatedAt() != null
                        ? order.getCreatedAt()
                        : java.time.OffsetDateTime.now(),
                items,
                order.getInvoiceUrl(),
                order.getLabelUrlMe(),
                order.getLabelUrlCustom(),
                order.getTrackingCode(),
                order.getShippingIdExternal(),
                order.getCancelReason(),
                order.getReverseTrackingCode(),
                order.getCustomerEmail(),
                order.getCustomerDocument(),
                order.getCustomerPhone(),
                order.getInstallments());
    }
}
