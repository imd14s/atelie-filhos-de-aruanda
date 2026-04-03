package com.atelie.ecommerce.api.admin;

import com.atelie.ecommerce.api.admin.dto.AdminOrderSummaryResponse;
import com.atelie.ecommerce.api.admin.mapper.AdminOrderMapper;
import com.atelie.ecommerce.application.service.order.OrderService;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.domain.order.model.Order;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/admin/orders")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminOrderController {

    private final OrderService orderService;
    private final AdminOrderMapper orderMapper;

    @GetMapping
    public ResponseEntity<Page<AdminOrderSummaryResponse>> listOrders(Pageable pageable) {
        return ResponseEntity.ok(orderService.getAllOrders(pageable)
                .map(orderMapper::toSummaryResponse));
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<Void> cancel(
            @PathVariable UUID id, 
            @RequestParam(required = false, defaultValue = "Admin request") String reason, 
            @AuthenticationPrincipal UserPrincipal principal) {
        orderService.cancelOrder(id, reason, principal);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/refund")
    public ResponseEntity<AdminOrderSummaryResponse> refund(
            @PathVariable UUID id, 
            @AuthenticationPrincipal UserPrincipal principal) {
        Order order = orderService.refundOrder(id, principal);
        return ResponseEntity.ok(orderMapper.toSummaryResponse(order));
    }

    @PostMapping("/{id}/shipping-label")
    public ResponseEntity<Void> generateLabel(@PathVariable UUID id) {
        orderService.generateShippingLabel(id);
        return ResponseEntity.ok().build();
    }
}
