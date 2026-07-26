package com.atelie.ecommerce.api.order;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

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

import com.atelie.ecommerce.api.order.mapper.OrderMapper;
import com.atelie.ecommerce.application.dto.order.CreateOrderRequest;
import com.atelie.ecommerce.application.dto.order.OrderResponse;
import com.atelie.ecommerce.application.dto.order.OrderReverseLabelResponse;
import com.atelie.ecommerce.application.dto.order.OrderStatusHistoryItem;
import com.atelie.ecommerce.application.dto.order.OrderStatusUpdateRequest;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.order.OrderService;
import com.atelie.ecommerce.application.service.order.ReverseLogisticsService;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.model.OrderStatus;
import com.atelie.ecommerce.infrastructure.persistence.order.OrderStatusHistoryRepository;

/**
 * Controller for managing customer orders. Aligned with Clean Architecture:
 * delegating business logic to OrderService.
 */
@RestController
@RequestMapping("/api/orders")
public class OrderController {

	private final OrderService orderService;
	private final ReverseLogisticsService reverseLogisticsService;
	private final OrderMapper orderMapper;
	private final OrderStatusHistoryRepository orderStatusHistoryRepository;

	public OrderController(OrderService orderService, ReverseLogisticsService reverseLogisticsService,
			OrderMapper orderMapper, OrderStatusHistoryRepository orderStatusHistoryRepository) {
		this.orderService = orderService;
		this.reverseLogisticsService = reverseLogisticsService;
		this.orderMapper = orderMapper;
		this.orderStatusHistoryRepository = orderStatusHistoryRepository;
	}

	@PostMapping
	@PreAuthorize("isAuthenticated()")
	public ResponseEntity<OrderResponse> createOrder(@Valid @RequestBody CreateOrderRequest request,
			@AuthenticationPrincipal UserPrincipal principal) {
		// Mapeamento explícito do DTO da API para o Record de Domínio (Fonte da
		// Verdade)
		List<com.atelie.ecommerce.domain.order.dto.CreateOrderRequest.OrderItem> items = request.items().stream()
				.map(item -> new com.atelie.ecommerce.domain.order.dto.CreateOrderRequest.OrderItem(item.productId(),
						item.variantId(), item.quantity()))
				.collect(Collectors.toList());

com.atelie.ecommerce.domain.order.dto.CreateOrderRequest domainRequest = com.atelie.ecommerce.domain.order.dto.CreateOrderRequest
    .create(request.source(), request.orderNumber(), request.customerName(), request.customerEmail(), items,
						request.shippingStreet(), request.shippingNumber(), request.shippingComplement(),
						request.shippingNeighborhood(), request.shippingCity(), request.shippingState(),
						request.shippingZipCode(), request.shippingCost(), request.shippingServiceId(),
						request.shippingServiceName(),
						request.shippingProvider(), request.paymentMethod(), request.discount(), request.couponCode(),
						request.userId(), request.utmSource(), request.utmMedium(), request.utmCampaign(),
						request.customerDocument(), request.customerPhone(), request.installments());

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
	public ResponseEntity<Page<OrderResponse>> getMyOrders(@AuthenticationPrincipal UserPrincipal principal,
			@PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
		UUID authenticatedUserId = (principal != null) ? UUID.fromString(principal.getId()) : null;
		return ResponseEntity
				.ok(orderService.getUserOrders(authenticatedUserId, pageable, principal).map(orderMapper::toResponse));
	}

	@GetMapping("/{id}")
	@PreAuthorize("@orderAuthorizer.canAccess(#id, authentication)")
	public ResponseEntity<OrderResponse> getOrder(@PathVariable UUID id,
			@AuthenticationPrincipal UserPrincipal principal) {
		Order order = orderService.getOrderById(id, principal);
		OrderResponse response = orderMapper.toResponse(order);
		List<OrderStatusHistoryItem> history = orderStatusHistoryRepository
				.findByOrderIdOrderByCreatedAtAsc(id).stream()
				.map(entity -> new OrderStatusHistoryItem(entity.getStatus(), entity.getDescription(),
						entity.getCreatedAt()))
				.toList();
		return ResponseEntity.ok(new OrderResponse(response.id(), response.status(), response.source(),
				response.orderNumber(), response.customerName(), response.totalAmount(), response.shippingCost(),
				response.shippingAddress(), response.shippingProvider(), response.shippingServiceId(),
				response.shippingServiceName(), response.paymentMethod(), response.paymentStatus(),
				response.discount(), response.couponCode(), response.createdAt(), response.items(),
				response.invoiceUrl(), response.labelUrlMe(), response.labelUrlCustom(), response.trackingCode(),
				response.shippingIdExternal(), response.cancelReason(), response.reverseTrackingCode(),
				response.customerEmail(), response.customerDocument(), response.customerPhone(),
				response.installments(), response.paidAmount(), response.finalTotal(), history,
				response.estimatedDeliveryDate()));
	}

	@PatchMapping("/{id}/status")
	@PreAuthorize("@orderAuthorizer.canAccess(#id, authentication)")
	public ResponseEntity<Void> updateStatus(@PathVariable UUID id,
			@Valid @RequestBody OrderStatusUpdateRequest request, @AuthenticationPrincipal UserPrincipal principal,
			Authentication authentication) {
		// Authorization Logic for critical status changes
		if (isCriticalStatus(request.getStatus())) {
			if (!isAdmin(authentication)) {
				return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
			}
		}

		switch (request.getStatus()) {
			case CANCELED -> orderService.cancelOrder(id,
					request.getReason() != null ? request.getReason() : "Cancelado", principal);
			case PAID -> orderService.approveOrder(id, principal);
			case SHIPPED -> orderService.markAsShipped(id, principal);
			case DELIVERED -> orderService.markAsDelivered(id, principal);
			case OUT_FOR_DELIVERY -> orderService.markAsOutForDelivery(id, principal);
			case PENDING -> throw new IllegalArgumentException("Cannot manually revert to PENDING.");
		}
		return ResponseEntity.noContent().build();
	}

	@PostMapping("/{id}/reverse-logistics")
	@PreAuthorize("hasRole('ADMIN')")
	public ResponseEntity<OrderReverseLabelResponse> createReverseLabel(@PathVariable UUID id,
			@RequestParam Integer serviceId) {
		return ResponseEntity.ok(reverseLogisticsService.createReverseLabel(id, serviceId));
	}

    private boolean isCriticalStatus(OrderStatus status) {
        return status == OrderStatus.PAID || status == OrderStatus.SHIPPED || status == OrderStatus.OUT_FOR_DELIVERY;
    }

    private boolean isAdmin(Authentication authentication) {
        return authentication != null && authentication.getAuthorities().stream()
            .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"));
    }

}
